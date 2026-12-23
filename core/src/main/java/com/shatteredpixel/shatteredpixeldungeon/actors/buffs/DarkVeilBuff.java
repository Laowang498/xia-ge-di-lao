/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗笼罩（DarkVeil）Buff，持续 10 回合：
 * - 每回合开始时，全场敌对单位 +1 层诅咒（持续跟随剩余时长）；
 * - 带诅咒的单位获得 DarkVeilMalady（最大生命值 -10%）；
 * - 黑暗追踪粒子（NC_VEIL_ORB）：每回合朝 6 格内可见敌方发射黑粒子魔法飞弹；
 * - 真实黑暗（NC_VEIL_DARKNESS）：按档位对诅咒敌人施加失明/虚弱/中毒/灼烧。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.effects.LittleSkullFx;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class DarkVeilBuff extends Buff {

	{
		revivePersists = true;
	}

	public static final float DURATION = 10f;

	private float left = DURATION;
	private int turnCount = 0;
	private boolean littleSkullActivateFx;
	public void markLittleSkullActivation() { littleSkullActivateFx = true; }

	public void setLeft(float duration){ left = duration; }

	public float left(){ return left; }

	{
		type = Buff.buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		left -= TICK;
		turnCount++;
		boolean emitActivation = littleSkullActivateFx;
		littleSkullActivateFx = false;

		for (Mob m : Dungeon.level.mobs){
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;

			//全图敌对单位每回合 +1 层诅咒
			Buff.affect(m, Curse.class).curse(1, Math.max(left, TICK));
			if (emitActivation) LittleSkullFx.curse(Dungeon.hero, m.pos);

			//带诅咒的单位：最大生命值 -10%
			DarkVeilMalady malady = Buff.affect(m, DarkVeilMalady.class);
			malady.refresh();
			malady.reapply();

			//真实黑暗：施加失明/虚弱/中毒/灼烧
			applyTrueDarkness(m);
		}

		//黑暗追踪粒子：每回合朝 6 格内一个可见敌人发射黑粒子魔法飞弹
		launchTrackingOrb();

		if (left <= 0){
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	//真实黑暗（+1失明 / +2+虚弱 / +3每2回合+中毒 / +4每回合组+灼烧）
	private void applyTrueDarkness(Char m){
		if (target == null || !(target instanceof Hero)) return;
		Hero hero = (Hero) target;
		if (!hero.hasTalent(Talent.NC_VEIL_DARKNESS)) return;
		int pts = hero.pointsInTalent(Talent.NC_VEIL_DARKNESS);

		boolean everyOther = (pts >= 3) && (turnCount % 2 == 1);
		boolean thisTurn = (pts >= 3) ? everyOther : true;
		if (!thisTurn) return;

		float debuffDur = (pts >= 3) ? 2f : 1f; //+3/+4：2 回合
		Buff.prolong(m, Daze.class, debuffDur);                                  //失明
		if (pts >= 2) Buff.prolong(m, Weakness.class, debuffDur);                //+虚弱
		if (pts >= 3) Buff.affect(m, Poison.class).set(2f);               //+中毒(2回合)
		if (pts >= 4) Buff.affect(m, Burning.class).reignite(m, 2f);      //+灼烧(2回合)
	}

	//黑暗追踪粒子：6 格内可见敌人随机一个，黑粒子飞弹造成魔法伤害
	private void launchTrackingOrb(){
		if (target == null || !(target instanceof Hero)) return;
		Hero hero = (Hero) target;
		if (!hero.hasTalent(Talent.NC_VEIL_ORB)) return;
		int pts = hero.pointsInTalent(Talent.NC_VEIL_ORB);

		java.util.ArrayList<Mob> candidates = new java.util.ArrayList<>();
		for (Mob m : Dungeon.level.mobs){
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[m.pos]) continue;
			if (Dungeon.level.distance(hero.pos, m.pos) > 6) continue;
			candidates.add(m);
		}
		if (candidates.isEmpty()) return;

		final Mob targetMob = Random.element(candidates);
		final int[] damages = {2, 6, 3, 8, 4, 9, 5, 11}; //档位1~4: min,max
		final int minDmg = damages[(pts-1)*2];
		final int maxDmg = damages[(pts-1)*2+1];

		//特效父节点可能为空（传送/切层瞬间），为空时直接结算伤害
		if (hero.sprite == null || hero.sprite.parent == null){
			if (targetMob.isAlive()){
				targetMob.damage(Random.IntRange(minDmg, maxDmg), NecromancerTalentFuncs.magicSource());
				if (targetMob.sprite != null) targetMob.sprite.centerEmitter().burst(ShadowParticle.CURSE, 6);
			}
			return;
		}

		//黑粒子飞弹特效
		MagicMissile.boltFromChar(hero.sprite.parent,
				MagicMissile.SHADOW,
				hero.sprite,
				targetMob.pos,
				new Callback() {
					@Override
					public void call() {
						if (targetMob.isAlive() && Dungeon.level != null && targetMob.sprite != null){
							targetMob.sprite.centerEmitter().burst(ShadowParticle.CURSE, 6);
							targetMob.damage(Random.IntRange(minDmg, maxDmg), NecromancerTalentFuncs.magicSource());
						}
					}
				});
		CellEmitter.center(hero.pos).burst(ShadowParticle.CURSE, 3);
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.35f, 0.1f, 0.65f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, 1f - (left / DURATION));
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)left);
	}

	private static final String LEFT = "left";
	private static final String TURNS = "turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		bundle.put(TURNS, turnCount);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
		turnCount = bundle.getInt(TURNS);
	}
}
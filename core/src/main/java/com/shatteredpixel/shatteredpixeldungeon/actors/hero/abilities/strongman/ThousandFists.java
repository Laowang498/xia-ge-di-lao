/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【千拳万语】：
 * 选定2格内的一个目标释放，对其及周围1格的所有敌人轮流攻击10次，
 * 每次造成当前攻击力12%的物理伤害，充能消耗 65。
 * 专属天赋：斩杀腿 / 绷带拳 / 穿透拳
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmShieldVie;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.StrongmanSunriseFx;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class ThousandFists extends ArmorAbility {

	{
		baseChargeUse = 65f;
	}

	//最远目标距离（格）
	private static final int MAX_RANGE = 2;

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		if (target == null) return;

		if (hero.rooted){
			PixelScene.shake( 1, 1f );
			GLog.w( Messages.get(this, "rooted") );
			return;
		}

		if (Dungeon.level.distance(hero.pos, target) > MAX_RANGE){
			GLog.w( Messages.get(this, "too_far") );
			return;
		}

		Char targetChar = Actor.findChar(target);
		if (targetChar == null || targetChar.alignment == Char.Alignment.ALLY){
			GLog.w( Messages.get(this, "no_target") );
			return;
		}

		//目标集 = 选定目标 + 周围1格敌人（统一管理）
		ArrayList<Char> targets = new ArrayList<>();
		targets.add(targetChar);
		for (int i : PathFinder.NEIGHBOURS8){
			Char mob = Actor.findChar(targetChar.pos + i);
			if (mob != null && mob != hero && mob.alignment == Char.Alignment.ENEMY){
				targets.add(mob);
			}
		}

		//空目标集不应发生（targetChar 已非空），防御式检查
		if (targets.isEmpty()){
			GLog.w( Messages.get(this, "no_target") );
			return;
		}

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		//高清皮肤演出（非该皮肤空操作）：9 帧千拳万语连击动作
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playHdFists();
		}

		//穿透拳：至少造成的伤害
		int minDmg = 0;
		if (hero.hasTalent(Talent.SM_PIERCE)){
			minDmg = hero.pointsInTalent(Talent.SM_PIERCE);
		}

		//当前攻击力（普通攻击均伤，作为12%基数）
		int attack = hero.damageRoll();
		int hitAmt = Math.max(1, Math.round(attack * 0.12f));

		//斩杀腿参数
		boolean executeLeg = hero.hasTalent(Talent.SM_EXECUTE_LEG);

		//绷带拳参数
		boolean bandage = hero.hasTalent(Talent.SM_BANDAGE);
		int bandagePts = bandage ? hero.pointsInTalent(Talent.SM_BANDAGE) : 0;

		hero.busy();
		// Sunrise has an independent cosmetic animation; only other sprites use the original operate.
		boolean sunrise = hero.sprite instanceof HeroSprite && ((HeroSprite) hero.sprite).startSunriseFists(target);
		if (!sunrise) hero.sprite.operate(hero.pos);
		int[] fxCells = sunrise ? new int[10] : null;
		boolean[] fxHits = sunrise ? new boolean[10] : null;
		int fxCount = 0;
		int source = hero.pos;

		//轮流攻击10次：优先目标，针对每个存活者轮流分配
		int hits = 10;
		for (int round = 0; round < hits; round++){

			//每轮从"优先存活目标"中轮流选一个（先目标后其他固定顺序，跳过已死）
			Char current = null;
			ArrayList<Char> aliveOrder = new ArrayList<>(targets);
			for (int k = 0; k < aliveOrder.size(); k++){
				Char c = aliveOrder.get(k);
				if (c.isAlive()){
					current = c;
					break;
				}
			}
			//用轮流游标避免每次都打第一个
			int cursor = round % Math.max(1, targets.size());
			current = null;
			for (int k = 0; k < targets.size(); k++){
				Char c = targets.get((cursor + k) % targets.size());
				if (c.isAlive()){
					current = c;
					break;
				}
			}

			if (current == null) break; //全部死亡，提前结束

			Char enemy = current;
			// 命中判定：普通攻击基准（静态方法），技能伤害直接结算（无武器特效）
			boolean hit = Char.hit(hero, enemy, false);
			if (sunrise) {
				fxCells[fxCount] = enemy.pos;
				fxHits[fxCount++] = hit || (minDmg > 0 && enemy.isAlive());
			}
			if (hit){
				//伤害 = 12%基数递减敌人防御，穿透拳保证不低于 minDmg
				int dmg = Math.max(minDmg, Math.max(1, hitAmt - enemy.drRoll()));
				enemy.damageFromPhysicalAttack(dmg, hero);
				if (enemy.sprite != null){
					enemy.sprite.flash();
					enemy.sprite.showStatus(CharSprite.NEUTRAL, Integer.toString(dmg));
				}

				//绷带拳：命中叠加护盾并治疗
				if (bandage && hero.isAlive()){
					SmShieldVie vie = Buff.affect(hero, SmShieldVie.class);
					int shieldAmt = bandagePts >= 3 ? (bandagePts == 4 ? 3 : 2) : bandagePts;
					int silentTurns = bandagePts >= 3 ? 4 : 3;
					int falloff = bandagePts >= 3 ? 1 : 2;
					vie.stackShield(shieldAmt, silentTurns, falloff);

					if (bandagePts >= 2 && hero.HP < hero.HT){
						hero.HP++;
						if (hero.sprite != null){
							hero.sprite.showStatus(CharSprite.POSITIVE, "1");
						}
					}
				}
			} else {
				//未命中：穿透拳仍保证至少造成最小伤害
				if (minDmg > 0 && enemy.isAlive()){
					enemy.damageFromPhysicalAttack(minDmg, hero);
					if (enemy.sprite != null){
						enemy.sprite.flash();
						enemy.sprite.showStatus(CharSprite.NEUTRAL, Integer.toString(minDmg));
					}
				}
			}
		}

		//斩杀腿：攻击完毕后对选定目标造成已损生命值%伤害并击退1格
		if (executeLeg && targetChar.isAlive()){
			int pts = hero.pointsInTalent(Talent.SM_EXECUTE_LEG);
			float pct = (pts == 1) ? 0.12f : (pts == 2 ? 0.15f : (pts == 3 ? 0.18f : 0.22f));
			int missing = targetChar.HT - targetChar.HP;
			int exDmg = Math.round(missing * pct);
			targetChar.damageFromPhysicalAttack(exDmg, hero);
			if (targetChar.sprite != null){
				targetChar.sprite.flash();
				targetChar.sprite.showStatus(CharSprite.NEUTRAL, Integer.toString(exDmg));
			}
			GLog.p("斩杀腿：追加 " + exDmg + " 点伤害！");

			//击退1格
			if (targetChar.isAlive() && targetChar.pos != hero.pos
					&& !Char.hasProp(targetChar, Char.Property.IMMOVABLE)
					&& !Char.hasProp(targetChar, Char.Property.BOSS)){
				//目标可能已经移动，用简单方向：仍以当前朝向作短击退
				Ballistica push = new Ballistica(hero.pos, targetChar.pos, Ballistica.MAGIC_BOLT);
				WandOfBlastWave.throwChar(targetChar, push, 1, true, true, this);
			}
		}

		if (sunrise) StrongmanSunriseFx.fists(hero, source, fxCells, fxHits, fxCount);
		PixelScene.shake(1, 0.3f);
		Invisibility.dispel();
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.HEROIC_LEAP;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SM_EXECUTE_LEG, Talent.SM_BANDAGE, Talent.SM_PIERCE, Talent.HEROIC_ENERGY};
	}
}
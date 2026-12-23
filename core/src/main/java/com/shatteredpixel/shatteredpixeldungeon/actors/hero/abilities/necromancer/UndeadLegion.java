/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士装甲主动技【亡灵军团】：
 * 在自身 4 格范围内随机空格召唤 2 个骷髅盟友（1 回合出场动画），存活 30 回合。
 * 专属天赋：精英骷髅（数量/变异/出生护盾）· 吸纳诅咒（按诅咒敌人强化骷髅）·
 *          骨爆（死亡扩散诅咒 + 友军战意）。充能消耗 60。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.effects.LittleSkullFx;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.SummonedSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class UndeadLegion extends ArmorAbility {

	{
		baseChargeUse = 60f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		//收集 4 格范围内所有空格
		ArrayList<Integer> spawnPoints = new ArrayList<>();
		for (int cell = 0; cell < Dungeon.level.length(); cell++){
			if (Dungeon.level.distance(hero.pos, cell) <= 4
					&& (Dungeon.level.passable[cell] || Dungeon.level.avoid[cell])
					&& Actor.findChar(cell) == null){
				spawnPoints.add(cell);
			}
		}

		if (spawnPoints.isEmpty()){
			GLog.w( Messages.get(this, "no_space") );
			return;
		}

		//精英骷髅：+1数量 = 0，+2 = +1，+3 = +2，+4 = +3
		int count = 2;
		int elitePts = hero.pointsInTalent(Talent.NC_LEGION_ELITE);
		if (elitePts >= 2) count += elitePts - 1;

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		Random.shuffle(spawnPoints);
		int spawned = 0;
		for (int cell : spawnPoints){
			if (spawned >= count) break;

			SummonedSkeleton skel = new SummonedSkeleton();
			skel.alignment = Char.Alignment.ALLY;
			skel.state = skel.HUNTING;
			Buff.affect(skel, NecromancerAlly.class);
			Buff.affect(skel, SummonTimer.class);
			GameScene.add(skel);
			SummonTimer timer = skel.buff(SummonTimer.class);
			if (timer != null) timer.setLeft(SummonTimer.DURATION);
			ScrollOfTeleportation.appear(skel, cell);
			LittleSkullFx.legion(hero, cell);

			//精英骷髅：变异概率与出生护盾（须在等级加成前，变异判定决定额外血量倍率）
			skel.applyEliteTalent(hero, elitePts);

			//玩家等级加成：额外血量=等级x3（变异x5）、额外攻击力=等级x0.3~等级
			skel.applyLevelScaling(hero);

			//吸纳诅咒：按全图诅咒敌人/总层数强化骷髅（出生时套用）
			skel.applyAbsorbTalent(hero);

			spawned++;
		}

		GLog.p( Messages.get(this, "active", spawned) );
		hero.sprite.operate(hero.pos);

		Invisibility.dispel();
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ENDURE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.NC_LEGION_ELITE, Talent.NC_LEGION_ABSORB, Talent.NC_LEGION_DEATHCURSE, Talent.HEROIC_ENERGY};
	}
}
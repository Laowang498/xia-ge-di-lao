/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 炸弹工厂：5 阶特殊近战武器。
 *   - 攻击距离 7 格；力量需求 16（首级升级 -1，之后每 3 级 -1，最低 10）
 *   - 伤害区间 15~30（仅用于爆炸结算）：每级 +2 最小 / +8 最大
 *   - 普攻无伤害：点敌人即触发本武器效果——消耗 1 充能在英雄身旁 1 格空格召唤 1 个炸弹小人；
 *     无充能则只挥空（不召唤、不扣充能）；无合法空格则不召唤、不扣充能。
 *   - 充能 4/4：每回合 +1/20 点（受「充能速度」词条与充能/神器充能 BUFF 增幅）；物品格显示 x/4
 *   - 爆炸伤害 = 武器伤害 roll × 炸弹增幅 × 召唤物增幅，可暴击，不穿墙，会被盾牌抵挡（见 BombMinion）
 *   - 来源：营地商人 1500 金币解锁后进入 5 阶武器掉落池；未解锁不进任何池
 *   - 无决斗家武技（NoAbilityWeapon 约定）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BombMinion;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BombFactory extends NoAbilityWeapon {

	/** 充能上限（点数）。 */
	public static final int MAX_CHARGE = 4;
	/** 每回合恢复的充能（1/20 点 → 每 20 回合 +1）。 */
	private static final float CHARGE_PER_TURN = 1f / 20f;

	{
		image = ItemSpriteSheet.BOMB_FACTORY;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1.1f;

		tier = 5;

		RCH = 7;	//攻击距离 7 格
	}

	//充能（初始 4/4；随档持久化）
	public int curCharges = MAX_CHARGE;
	public float partialCharge = 0f;

	//======================================================================
	// 数值
	//======================================================================

	@Override
	public int min(int lvl) {
		return 15 + 2 * Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 30 + 8 * Math.max(0, lvl);
	}

	// 力量需求 16；首次升级 -1，之后每 3 级 -1，最低 10
	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		int req = (lvl <= 0) ? 16 : (16 - 1 - lvl / 3);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	//======================================================================
	// 充能
	//======================================================================

	@Override
	public String status() {
		if (isEquipped(Dungeon.hero)) {
			return curCharges + "/" + MAX_CHARGE;
		}
		return super.status();
	}

	/** 装备时挂上每回合充能追踪器。 */
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, FactoryCharge.class);
		}
	}

	/** 每回合 +1/20 点充能（受充能速度词条 + 充能 BUFF 增幅）。 */
	public void tickTurnCharge() {
		gainCharge(CHARGE_PER_TURN, true);
	}

	/** 增加充能：base 为点数，chargeSpeed=true 时受「充能速度」词条与充能 BUFF 增幅。 */
	public void gainCharge(float base, boolean chargeSpeed) {
		if (curCharges >= MAX_CHARGE) {
			return;
		}
		float gain = base;
		if (chargeSpeed) {
			gain *= AffixStats.chargeMultiplier();
			if (Dungeon.hero != null
					&& (Dungeon.hero.buff(Recharging.class) != null
						|| Dungeon.hero.buff(ArtifactRecharge.class) != null)) {
				gain *= 1.25f;
			}
		}
		partialCharge += gain;
		while (partialCharge >= 1f && curCharges < MAX_CHARGE) {
			curCharges++;
			partialCharge--;
		}
		if (curCharges >= MAX_CHARGE) {
			curCharges = MAX_CHARGE;
			partialCharge = 0f;
		}
		updateQuickslot();
	}

	/** 当前英雄近战是否使用炸弹工厂。 */
	public static BombFactory equippedBombFactory(Hero hero) {
		if (hero != null && hero.belongings != null
				&& hero.belongings.attackingWeapon() instanceof BombFactory) {
			return (BombFactory) hero.belongings.attackingWeapon();
		}
		return null;
	}

	//======================================================================
	// 普攻（= 召唤）
	//======================================================================

	/**
	 * 普通近战攻击时调用（由 Hero.attack 触发，无需命中）：
	 * 普攻无伤害——消耗 1 充能在英雄身旁 1 格空格召唤 1 个炸弹小人（追踪本次攻击的目标）。
	 * 无充能 → 只挥空（不召唤、不扣充能）；无合法空格 → 不召唤、不扣充能。
	 */
	public void onNormalAttack(Hero hero, Char target) {
		if (hero == null || Dungeon.level == null) return;

		if (curCharges <= 0) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}

		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar(c) != null) continue;
			spots.add(c);
		}
		if (spots.isEmpty()) {
			GLog.w(Messages.get(this, "no_space"));
			return;
		}

		curCharges--;
		updateQuickslot();

		GLog.i(Messages.get(this, "summoned"));
		BombMinion.spawn(hero, spots.get(Random.Int(spots.size())), target, this);
	}

	//======================================================================
	// 文本 / 升级页面
	//======================================================================

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "charge_desc", curCharges, MAX_CHARGE);
		return info;
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", RCH);
	}

	//======================================================================
	// 序列化
	//======================================================================

	private static final String CUR_CHARGES    = "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		curCharges = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CUR_CHARGES)));
		partialCharge = Math.max(0f, bundle.getFloat(PARTIAL_CHARGE));
	}

	//======================================================================
	// 每回合充能追踪器
	//======================================================================

	public static class FactoryCharge extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			BombFactory wep = equippedBombFactory(hero);
			//未装备则自动移除
			if (wep == null) {
				detach();
				return true;
			}
			wep.tickTurnCharge();
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.RECHARGING;
		}
	}
}
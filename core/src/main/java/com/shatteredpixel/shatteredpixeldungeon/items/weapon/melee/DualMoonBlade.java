/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 双月刃：由「月刃 + 月刃」合并得到的 3 阶近战武器（等级相加）。
 *   - 基础伤害 4~14、力量需求 13；略快（+10% 攻速），与月刃同数值曲线。
 *   - [双刃] 普通近战命中后，第二刃在「间隔 0.5s」后追加 1 次完整攻击（含攻击特效、实际动画链路）。
 *     未命中则改为防守：下回合可格挡不超过 (8 + 2*等级) 点物理伤害。
 *   - 每级 +2 点格挡值。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DualMoonBlade extends MoonBlade {

	{
		image = ItemSpriteSheet.DUAL_MOON_BLADE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 3;

		DLY = 10f / 11f;
	}

	/** 第二刃追加攻击的间隔（游戏时间单位，与特效 0.5s 同口径）。 */
	public static final float SECOND_BLADE_DELAY = 0.5f;

	//命中计数（供「双华月刃」按每 2 次命中回充能使用）
	protected int hitCount = 0;

	//======================================================================
	// Hero.attack 钩子调用的静态入口
	//======================================================================

	/** 当前英雄普通近战正在使用的双月刃/双华月刃；否则返回 null。 */
	public static DualMoonBlade equippedDualMoonBlade(Hero hero) {
		if (hero == null || hero.belongings == null) {
			return null;
		}
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep instanceof DualMoonBlade) {
			return (DualMoonBlade) wep;
		}
		return null;
	}

	//======================================================================
	// 格挡：未命中 → 转入防守
	//======================================================================

	/** 下回合可格挡的最大物理伤害：8 + 2*等级。 */
	public int blockMax() {
		return blockMax(level());
	}

	public int blockMax(int lvl) {
		return 8 + 2 * Math.max(0, lvl);
	}

	/** 未命中时转入防守：挂上 1 回合的防守 BUFF，下回合按 blockMax 格挡物理伤害。 */
	public void grantGuard(Hero hero) {
		if (hero == null) {
			return;
		}
		Buff.affect(hero, MoonGuard.class, 1f);
		com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.refreshHero();
	}

	@Override
	public int defenseFactor(Char owner) {
		return guarding(owner) ? blockMax() : 0;
	}

	@Override
	public int defenseRoll(Char owner) {
		if (!guarding(owner)) {
			return 0;
		}
		return Random.NormalIntRange(0, blockMax());
	}

	/** 防守状态判定：owner 是英雄、本武器正装备在主手、且持有防守 BUFF。 */
	private boolean guarding(Char owner) {
		if (!(owner instanceof Hero)) {
			return false;
		}
		Hero hero = (Hero) owner;
		return hero.belongings != null
				&& hero.belongings.weapon() == this
				&& hero.buff(MoonGuard.class) != null;
	}

	//======================================================================
	// 双刃：命中/未命中回调、第二刃特效
	//======================================================================

	/** Hero.attack 在每段攻击结算后回调：命中则计入命中数（子类可扩展充能）。 */
	public void onAttackResolved(boolean hit) {
		if (hit && hitCount < Integer.MAX_VALUE) {
			hitCount++;
			onHit();
		}
	}

	/** 命中回调（子类「双华月刃」覆写用于充能）。 */
	protected void onHit() {
		//双月刃本身无额外效果
	}

	/** 第二刃发动前的攻击特效（实际攻击动画由随后执行的完整攻击链负责）。 */
	public void onSecondBlade(Hero hero, Char enemy) {
		if (enemy != null && enemy.sprite != null) {
			enemy.sprite.flash();
			enemy.sprite.burst(0xCCDDFF, 4);
		}
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 1.18f);
	}

	/** 升级页面「能力数值」行：格挡上限随等级变化。 */
	@Override
	public String upgradeAbilityStat(int level) {
		return Messages.get(this, "upgrade_stat", blockMax(level));
	}

	/** 物品描述中的机制行：第二刃追加攻击 + 未命中转入防守的格挡值。 */
	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", blockMax());
	}

	//======================================================================
	// 序列化
	//======================================================================

	private static final String HIT_COUNT = "hit_count";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HIT_COUNT, hitCount);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hitCount = Math.max(0, bundle.getInt(HIT_COUNT));
	}

	//======================================================================
	// 第二刃延迟攻击 BUFF（命中后 0.5s 再结算第二刃，产生可见间隔）
	//======================================================================

	/**
	 * 由 {@link Hero#attack} 在「双刃」第一刃命中后挂上，延迟 {@link #SECOND_BLADE_DELAY} 秒发动：
	 * 条件满足时先播第二刃特效，再走完整攻击链路（{@link Hero#attackSecondBlade}）。
	 * 期间若敌人已死亡/离开该格、英雄已换武器或已阵亡，则自动取消。
	 */
	public static class SecondBladeStrike extends FlavourBuff {

		{
			type = buffType.POSITIVE;
			//与英雄同一时间点时优先于其它单位发动
			actPriority = HERO_PRIO + 1;
		}

		/** 目标所在格（延迟发动时按格重新取单位，避免持有失效引用）。 */
		public int enemyPos = -1;
		public float dmgMulti = 1f;
		public float dmgBonus = 0f;
		public float accMulti = 1f;

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			DualMoonBlade wep = equippedDualMoonBlade(hero);
			Char enemy = (enemyPos >= 0) ? Actor.findChar(enemyPos) : null;
			if (hero != null && wep != null && hero.isAlive()
					&& enemy != null && enemy != hero && enemy.isAlive()) {
				wep.onSecondBlade(hero, enemy);
				boolean hit = hero.attackSecondBlade(enemy, dmgMulti, dmgBonus, accMulti);
				wep.onAttackResolved(hit);
			}
			detach();
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String ENEMY_POS  = "enemy_pos";
		private static final String DMG_MULTI  = "dmg_multi";
		private static final String DMG_BONUS  = "dmg_bonus";
		private static final String ACC_MULTI  = "acc_multi";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ENEMY_POS, enemyPos);
			bundle.put(DMG_MULTI, dmgMulti);
			bundle.put(DMG_BONUS, dmgBonus);
			bundle.put(ACC_MULTI, accMulti);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			enemyPos = bundle.getInt(ENEMY_POS);
			dmgMulti = bundle.getFloat(DMG_MULTI);
			dmgBonus = bundle.getFloat(DMG_BONUS);
			accMulti = bundle.getFloat(ACC_MULTI);
		}
	}

	//======================================================================
	// 防守 BUFF
	//======================================================================

	/** 双月刃「未命中转入防守」：1 回合内按 blockMax 格挡物理伤害。 */
	public static class MoonGuard extends FlavourBuff {

		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.DUEL_GUARD;
		}

		@Override
		public String toString() {
			return Messages.get(this, "name");
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc");
		}
	}
}
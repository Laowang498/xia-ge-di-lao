/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 多历亚剑：2 阶近战武器（2026-11-01 新增）。
 * 基础伤害 1~8、力量需求 13（骑士职业使用时为 10）；
 * 每级 +1 最小 / +2 最大；首次升级 -1 力量需求，此后每 2 次升级再 -1（至少 10）。
 *
 * 特性[越战越勇]：每次普通近战攻击使该武器最大伤害 +1，
 * 直至本次战斗结束；每回合衰减 1 点。基础叠加上限 5，每级 +1。
 *
 * 来源：所有可掉落 2 阶武器的位置。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DorjiaSword extends NoAbilityWeapon {

	public static final int BASE_MIN = 1;
	public static final int BASE_MAX = 8;
	public static final int BASE_STR = 13;
	public static final int KNIGHT_STR = 10;

	/** 基础叠加上限（每级 +1）。 */
	public static final int BASE_MAX_STACKS = 5;

	/** 当前叠加的最大伤害层数（0~叠加上限）。 */
	public int stacks = 0;

	{
		image = ItemSpriteSheet.DORJIA_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.0f;

		tier = 2;
	}

	@Override
	public int min( int lvl ) {
		return BASE_MIN + lvl;
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + 2 * lvl + Math.max(0, stacks);
	}

	/** 指定等级的叠加上限（基础 5，每级 +1）。 */
	public static int maxStacksForLevel( int lvl ) {
		return BASE_MAX_STACKS + Math.max(0, lvl);
	}

	public int maxStacks() {
		return maxStacksForLevel(level());
	}

	//力量需求：13；骑士职业使用该武器时为 10；首次升级 -1，每 2 次升级再 -1（至少 10）
	@Override
	public int STRReq( int lvl ) {
		if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.KNIGHT) {
			return KNIGHT_STR;
		}
		int req = BASE_STR - (lvl >= 1 ? 1 : 0);
		if (lvl >= 2) req -= lvl / 2;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	/** 当前装备（主手/副手）中的多历亚剑；未装备返回 null。 */
	public static DorjiaSword equippedDorjiaSword( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep instanceof DorjiaSword) return (DorjiaSword) wep;
		wep = hero.belongings.secondWep;
		if (wep instanceof DorjiaSword) return (DorjiaSword) wep;
		return null;
	}

	/** 叠加 1 层最大伤害（不超过当前上限）。 */
	public void addStack() {
		if (stacks < maxStacks()) {
			stacks++;
			updateQuickslot();
		}
	}

	public void decayStack() {
		if (stacks > 0) {
			stacks--;
			updateQuickslot();
		}
	}

	public void clearStacks() {
		if (stacks != 0) {
			stacks = 0;
			updateQuickslot();
		}
	}

	@Override
	public int value() {
		return Pricing.unified( this, tier, 1.0f );
	}

	@Override
	public String statsInfo() {
		int cap = maxStacksForLevel(isIdentified() ? level() : 0);
		return Messages.get(this, "stats_desc", cap);
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		stacks = Math.max(0, bundle.getInt(STACKS));
	}

	/**
	 * 越战越勇的衰减追踪：每回合 -1 层；战斗结束（附近无敌意单位）时清空并移除。
	 * 攻击时由 Hero.attack 叠加层数并重新挂上本 Buff。
	 */
	public static class DorjiaFocus extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = false;
		}

		//刚挂上时跳过第一次衰减：Buff 在攻击回合加入 Actor 队列，可能当回合立刻 act，
		//若直接衰减会把本次攻击刚叠上的 1 层立刻扣掉（表现为“攻击不叠层”）。
		private boolean justAttached = true;

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			DorjiaSword sword = equippedDorjiaSword(hero);

			if (sword == null || !StoneDirectionFuncs.inCombat(hero)) {
				if (sword != null) sword.clearStacks();
				detach();
				return true;
			}

			if (justAttached) {
				justAttached = false;
				spend(TICK);
				return true;
			}

			sword.decayStack();
			if (sword.stacks <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight(0.8f, 0.6f, 1f);
		}

		@Override
		public String toString() {
			return Messages.get(this, "name");
		}

		@Override
		public String desc() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			DorjiaSword sword = equippedDorjiaSword(hero);
			return Messages.get(this, "desc", sword != null ? sword.stacks : 0);
		}
	}
}

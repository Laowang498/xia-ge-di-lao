/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SummonTags;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;

/**
 * 登神长阶（近战武器附魔，rare）：
 * 英雄本人用该武器击杀非召唤物时，武器临时 +1 等级（最多 +10），持续 50 回合；
 * 每次击杀刷新全部层数的持续时间。持续时间受奥术戒指与㉚附魔刻印增幅影响。
 *
 * 临时等级写在 Item.ascensionLevelBonus（与「修改现实」的 tempLevelBonus 并列，
 * 两者相加后由 buffedLvl() 统一生效），因此沿用原版临时升级的显示：
 * 物品栏等级数字变蓝，不额外显示层数或剩余回合。
 */
public class Ascension extends Weapon.Enchantment {

	private static final ItemSprite.Glowing GOLD = new ItemSprite.Glowing( 0xFFD700 );

	public static final int MAX_STACKS = 10;
	public static final float BASE_TURNS = 50f;

	//随武器存档
	private int stacks = 0;
	private int turnsLeft = 0;

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		return damage;
	}

	@Override
	public boolean compatibleWith( Weapon wep ) {
		//限近战武器；法师之杖/黑暗权杖不算
		return wep instanceof MeleeWeapon && !AffixRoller.isWandLike( wep );
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return GOLD;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}

	/** Mob.die() 英雄阵营击杀块调用；口径同夜刃。 */
	public static void onEnchantKill( Hero hero, Char victim, Object killCause ) {
		if (hero == null || !hero.isAlive()) return;
		if (killCause != hero && !(killCause instanceof Weapon.Enchantment)) return;
		if (hero.belongings == null) return;
		if (!(hero.belongings.attackingWeapon() instanceof Weapon)) return;
		Weapon wep = (Weapon) hero.belongings.attackingWeapon();
		if (!(wep.enchantment instanceof Ascension)) return;
		if (SummonTags.isSummoned( victim )) return;

		Ascension a = (Ascension) wep.enchantment;
		a.stacks = Math.min( MAX_STACKS, a.stacks + 1 );
		float turns = BASE_TURNS
				* RingOfArcana.enchantPowerMultiplier( hero )
				* AffixStats.enchantBoostWeapon();
		a.turnsLeft = Math.max( 1, Math.round( turns ) );
		wep.ascensionLevelBonus = a.stacks;

		Buff.affect( hero, AscensionTracker.class );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( "stacks", stacks );
		bundle.put( "turns", turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( "stacks" );
		turnsLeft = bundle.getInt( "turns" );
	}

	/**
	 * 每回合递减所有背包内登神武器的剩余回合，并把层数同步到武器的临时等级字段。
	 * 无图标；一旦生成就常驻（武器被丢到地上时计时暂停，捡回后继续）。
	 */
	public static class AscensionTracker extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			if (hero == null || hero.belongings == null) {
				detach();
				return true;
			}

			for (Item it : hero.belongings) {
				if (!(it instanceof Weapon)) continue;
				Weapon w = (Weapon) it;
				if (w.enchantment instanceof Ascension) {
					Ascension a = (Ascension) w.enchantment;
					if (a.stacks > 0) {
						if (a.turnsLeft > 0) a.turnsLeft--;
						if (a.turnsLeft <= 0) a.stacks = 0;
					}
					w.ascensionLevelBonus = a.stacks;
				} else if (w.ascensionLevelBonus != 0) {
					//附魔被替换/清除后不再残留临时等级
					w.ascensionLevelBonus = 0;
				}
			}

			spend( TICK );
			return true;
		}
	}
}

/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.Arrays;
import java.util.HashSet;

/**
 * 夜刃附魔（仅出现在刀/剑/刃类武器上，rare 级）：
 * 1) 攻击首次将敌人血量降到50%以下时，烙上「夜之印记」（一次性）；
 *    敌人回合结束时额外受到 10%（对BOSS为3%）已损生命值的物理伤害，印记随后消失。
 *    必发机制，不吃附魔概率加成（procChanceMultiplier）。
 * 2) 装备夜刃武器的英雄本人击杀敌人（近战/投掷/印记击杀）→ 获得隐身3回合。
 *
 * 挂印判定统一在 Char.attack 伤害结算后的 NightBlade.onAttackSettled() 回调（多段攻击每段独立判定）；
 * 击杀隐身走 Mob.die() 英雄阵营击杀块的 NightBlade.onEnchantKill() 回调（同死亡之刃 onBladeKill 模式）。
 */
public class NightBlade extends Weapon.Enchantment {

	private static final ItemSprite.Glowing DARK_PURPLE = new ItemSprite.Glowing( 0x4B3B8F );

	//刀/剑/刃类武器白名单（类简名；A组原版12把 + B组Mod 26把，仪式匕首/锈蚀小刀/镰刀类排除）
	private static final HashSet<String> BLADE_WEAPONS = new HashSet<>( Arrays.asList(
			//A组·原版
			"Dagger", "Dirk", "Sword", "Shortsword", "WornShortsword", "Longsword",
			"Greatsword", "Rapier", "Katana", "Scimitar", "AssassinsBlade", "RunicBlade",
			//B组·Mod
			"JunWangSword", "SwordOfChange", "TransmutationSword", "DeathBlade",
			"BrokenSwordHilt", "HeroHolySword", "GiantBroadsword", "PirateScimitar",
			"MoonBlade", "DualMoonBlade", "DualHuaMoonBlade", "MalaySword", "ZeldaSword",
			"PlainSword", "FineSteelSword", "FineSteelMachete", "SawtoothBloodSword",
			"TenguMagicSword", "WordSword", "LuckyStarSword", "NinjaScraper",
			"RubyRadiantSword", "DorjiaSword", "GodKingSword", "HolySword", "DarkKnightSword"
	) );

	/** 该武器是否为刀/剑/刃类（夜刃只在这类武器上随机出现）。 */
	public static boolean isBladeWeapon( Weapon wep ) {
		return wep != null && BLADE_WEAPONS.contains( wep.getClass().getSimpleName() );
	}

	@Override
	public boolean compatibleWith( Weapon wep ) {
		return isBladeWeapon( wep );
	}

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//必发机制不吃概率加成：挂印判定统一在 Char.attack 伤害结算后的 onAttackSettled() 回调进行
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return DARK_PURPLE;
	}

	/**
	 * Char.attack 伤害结算后调用：本次攻击首次将敌人血量降到50%以下（严格低于，不含恰好50%）
	 * 且其身上无印记 → 烙上夜之印记。印记存在期间不重复挂；印记结算消失后可再次触发。
	 */
	public static void onAttackSettled( Hero attacker, Char defender ) {
		if (attacker == null || defender == null || !defender.isAlive()) return;
		if (defender.alignment != Char.Alignment.ENEMY) return; //仅敌对单位（假人/友军不触发）
		if (attacker.belongings == null) return;
		if (!(attacker.belongings.attackingWeapon() instanceof Weapon)) return;
		Weapon wep = (Weapon) attacker.belongings.attackingWeapon();
		if (!(wep.enchantment instanceof NightBlade)) return;
		if (defender.buff( NightBladeMark.class ) != null) return;
		if (defender.HP > 0 && defender.HP * 2 < defender.HT) {
			Buff.affect( defender, NightBladeMark.class );
			GLog.i( Messages.get( NightBlade.class, "mark_applied", defender.name() ) );
		}
	}

	/**
	 * Mob.die() 英雄阵营击杀块调用：装备夜刃武器的英雄本人击杀（含近战/投掷/附伤/印记击杀，
	 * killCause 归因口径同死亡之刃）→ 获得隐身3回合（原版隐身，主动攻击立即打破）。
	 */
	public static void onEnchantKill( Hero hero, Char victim, Object killCause ) {
		if (hero == null || !hero.isAlive()) return;
		if (killCause != hero && !(killCause instanceof Weapon.Enchantment)) return;
		if (hero.belongings == null) return;
		if (!(hero.belongings.attackingWeapon() instanceof Weapon)) return;
		Weapon wep = (Weapon) hero.belongings.attackingWeapon();
		if (!(wep.enchantment instanceof NightBlade)) return;
		Buff.affect( hero, Invisibility.class, 3f );
		GLog.i( Messages.get( NightBlade.class, "kill_invis" ) );
	}

	/** 夜之印记：挂在敌人身上，其回合结束时结算 已损生命×10%（BOSS×3%）物理伤害后消失。 */
	public static class NightBladeMark extends Buff {

		{
			type = buffType.NEGATIVE;
		}

		@Override
		public boolean act() {
			if (target.isAlive()) {
				float ratio = Char.hasProp( target, Char.Property.BOSS ) ? 0.03f : 0.10f;
				int dmg = Math.round( (target.HT - target.HP) * ratio );
				if (dmg > 0) {
					//物理伤害归因英雄本人：走普通 damage 管线（无魔法标记、不吃魔法抗性），
					//由印记击杀时 killCause==hero → 正常进入英雄击杀块触发隐身
					Char src = (Dungeon.hero != null && Dungeon.hero.isAlive()) ? Dungeon.hero : null;
					if (src != null) {
						target.damage( dmg, src );
					}
				}
			}
			detach();
			return true;
		}
	}

}

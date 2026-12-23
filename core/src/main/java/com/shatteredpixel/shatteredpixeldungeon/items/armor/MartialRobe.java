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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 空手道护甲基类（空手道布衣 / 跆拳道黑袍）。
 *
 * 共同特性：
 *  1. 力量需求以 1 阶护甲为基准（10 力量，随升级按标准曲线递减）；
 *  2. 穿戴时自觉放下武器并锁定武器槽（不可持武器），卸下护甲后解除；
 *  3. 提供闪避 / 攻速 / 移速的百分比加成与空手基础伤害区间（随等级成长）。
 */
public abstract class MartialRobe extends Armor {

	public MartialRobe( int tier ) {
		super( tier );
	}

	// ==== 数值曲线：由子类提供（基值 + 每级增量，并受各自上限约束）====

	/** 闪避加成，比例值（0.20 表示 +20%） */
	protected abstract float evasionBonus( int lvl );
	/** 攻速加成，比例值 */
	protected abstract float attackSpeedBonus( int lvl );
	/** 移速加成，比例值 */
	protected abstract float moveSpeedBonus( int lvl );
	/** 空手基础伤害区间 {min, max} */
	protected abstract int[] unarmedRange( int lvl );

	// ==== 力量需求：固定 1 阶口径（10 力量，升级递减）====
	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 10 - (int)(Math.sqrt( 8 * lvl + 1 ) - 1) / 2;
		//肌肉记忆合剂：统一走基类 helper（子类不再自行扣减，避免双扣）
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	// ==== 增益钩子 ====
	@Override
	public float evasionFactor( Char owner, float evasion ) {
		evasion = super.evasionFactor( owner, evasion );
		return evasion * (1f + evasionBonus( buffedLvl() ));
	}

	@Override
	public float speedFactor( Char owner, float speed ) {
		speed = super.speedFactor( owner, speed );
		return speed * (1f + moveSpeedBonus( buffedLvl() ));
	}

	@Override
	public float attackDelayFactor( Char owner, float delay ) {
		return delay / (1f + attackSpeedBonus( buffedLvl() ));
	}

	@Override
	public int[] unarmedBaseDamage( int lvl ) {
		return unarmedRange( lvl );
	}

	// ==== 信息页：鉴定后显示当前各项空手增益 ====
	@Override
	public String info() {
		String info = super.info();
		if (levelKnown) {
			int lvl = buffedLvl();
			int[] range = unarmedRange( lvl );
			info += "\n\n" + Messages.get( MartialRobe.class, "stats",
					Math.round( evasionBonus( lvl ) * 100 ),
					Math.round( attackSpeedBonus( lvl ) * 100 ),
					Math.round( moveSpeedBonus( lvl ) * 100 ),
					range[0], range[1] );
		}
		return info;
	}

	// ==== 卸武锁槽 ====
	@Override
	public boolean doEquip( Hero hero ) {

		KindOfWeapon wep = hero.belongings.weapon;
		// 诅咒武器无法主动卸下：此时拒绝穿戴，避免"武器没放下却锁定槽位"的矛盾状态
		if (wep != null && wep.cursed && hero.buff( MagicImmune.class ) == null) {
			GLog.w( Messages.get( MartialRobe.class, "cursed_weapon" ) );
			return false;
		}

		if (!super.doEquip( hero )) {
			return false;
		}

		// 自觉放下武器：collect=true 时背包满则自动掉落地面（见 EquipableItem.doUnequip）
		// 使用 single=false，避免与穿戴本身再叠加一次结束回合
		if (hero.belongings.weapon != null) {
			hero.belongings.weapon.doUnequip( hero, true, false );
		}

		return true;
	}
}
/*
 * 虾哥地牢：滑溜 —— 投掷物专属诅咒。
 *
 * 投掷时有 25% 概率手滑，投掷物未掷出、直接掉落在英雄脚下（回合照常消耗）；
 * 在 MissileWeapon.cast 中弹道动画前拦截。
 * 精灵弓：装备中射击有 25% 概率弓弦打滑、箭未射出（箭为虚拟物品不落地），
 * 在 SpiritArrow.cast 开头拦截；连发（castNoTurnSpend）期间不触发，避免破坏连发。
 * （概率数值不在物品描述中显示，仅存在于代码注释：25%）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Slippery extends Weapon.Enchantment {

	//油腻的暗绿色
	private static final ItemSprite.Glowing OILY = new ItemSprite.Glowing( 0x6B7D3C );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//手滑在 MissileWeapon.cast / SpiritArrow.cast 中拦截，命中时不额外生效
		return damage;
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return OILY;
	}
}

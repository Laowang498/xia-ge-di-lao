/*
 * 虾哥地牢：幽灵穿透 —— 投掷物专属附魔。
 *
 * 投掷物可以无视障碍物（墙体/视线）直接攻击敌人：
 * 仅当落点存在敌对单位且距离不超过 8 格时放行穿墙投掷（在 MissileWeapon.throwPos 中结算）。
 * 精灵弓：箭经 SpiritArrow.hasEnchant 自动共享弓本体的该附魔，同样可穿墙射击。
 * 命中命中时不额外生效（proc 无效果）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class GhostPiercing extends Weapon.Enchantment {

	//幽灵般的苍白微光
	private static final ItemSprite.Glowing PALE = new ItemSprite.Glowing( 0xBFCBD6, 0.6f );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//穿墙在 MissileWeapon.throwPos 中放行，命中时不额外生效
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return PALE;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}
}

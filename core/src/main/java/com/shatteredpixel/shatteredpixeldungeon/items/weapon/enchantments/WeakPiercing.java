/*
 * 虾哥地牢：弱效穿透 —— 投掷物专属附魔。
 *
 * 投掷物可以穿透敌人：命中首个目标后沿投掷直线继续命中，最多 +3 穿透；
 * 穿透的后续每个敌人伤害衰竭 20%（×0.8 / ×0.6 / ×0.4）。
 *
 * 与"词条挑战：穿透"共享同一条直线链（pierceAlong）：
 * 词条穿透次数优先结算（无额外衰减），附魔穿透次数其后结算并携带衰竭。
 * 精灵弓：箭经 SpiritArrow.hasEnchant 自动共享弓本体的该附魔（SpiritArrow.onThrow 中同链结算）。
 * 命中命中时不额外生效（proc 无效果）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class WeakPiercing extends Weapon.Enchantment {

	//青蓝色的穿透之光（区别于索敌附魔的紫色）
	private static final ItemSprite.Glowing CYAN = new ItemSprite.Glowing( 0x33CCFF );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//穿透在 MissileWeapon.pierceAlong 中结算，命中时不额外生效
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return CYAN;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}
}

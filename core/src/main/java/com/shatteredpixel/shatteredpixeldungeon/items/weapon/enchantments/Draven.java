/*
 * 虾哥地牢：德莱文 —— 投掷物专属附魔，限斧类投掷物（ThrownAxeFuncs 注册表）。
 *
 * 斧类投掷物命中敌人时，英雄附近 1 格随机可通行空地生成绿色标记（持续 2 回合，上限 3 格）；
 * 附魔的斧头命中后卡在敌人身上（PinCushion，敌人死亡正常掉落）。
 * 英雄走到标记上时：
 * - 若斧类投掷物卡在敌人身上，将其收回背包；
 * - 否则若背包中有德莱文附魔的斧类投掷物，自动对最近的可攻击敌人再掷出一把（不消耗回合）。
 * 脱战（视野内无敌对单位）时所有标记直接消失。
 * 标记/触发/免费投掷逻辑见 actors/blobs/DravenMark。
 * 命中命中时不额外生效（proc 无效果）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Draven extends Weapon.Enchantment {

	//绿色标记同源的光晕
	private static final ItemSprite.Glowing GREEN = new ItemSprite.Glowing( 0x44DD44 );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//标记生成与卡肉在 MissileWeapon.rangedHit 中结算，命中时不额外生效
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return GREEN;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}
}

/*
 * 高爆铠甲（2026-11-18）
 *
 * 自爆铠甲 + 升级套件进阶形态。
 * 4 阶：抵挡 floor(lvl/2) ~ 4 + 3×lvl，力量 15（+1 级 -1、每 2 级再 -1）。
 * 爆炸基础范围 +1（半径 2）；每次受到攻击伤害额外 +1% 充能；
 * 爆炸后 5 回合内最小抵挡 +1、最大抵挡 +5（刷新不叠加）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class HighExplosiveArmor extends BlastArmor {

	{
		image = ItemSpriteSheet.HIGH_EXPLOSIVE_ARMOR;
	}

	public HighExplosiveArmor() {
		super();
	}

	@Override
	public int blastRadius() {
		return 2;
	}

	@Override
	public boolean highExplosive() {
		return true;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect_high" );
		return info;
	}
}

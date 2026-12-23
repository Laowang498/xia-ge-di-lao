/*
 * 蛮族皮甲（2026-11-18）
 *
 * 2 阶：抵挡 floor(lvl/2) ~ 2 + lvl，力量 12（+1 级 -1）。
 * 近战武器伤害：每次主段 +floor(lvl/2) ~ 2+lvl。
 * 法术增幅总倍率 -0.10（最低 0）；法伤最大值 -2（最低 0），最终魔法伤害最低 1。
 * 获取：弓箭手每日任务随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class BarbarianLeatherArmor extends Armor {

	/** 法术增幅削减比例。 */
	public static final float MAGIC_MULT_PENALTY = 0.10f;
	/** 法伤最大值削减量。 */
	public static final int MAGIC_FLAT_MAX_PENALTY = 2;

	{
		image = ItemSpriteSheet.BARBARIAN_LEATHER_ARMOR;
	}

	public BarbarianLeatherArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 2 + Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return Math.max( 0, lvl )/2;
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 12 - (Math.max( 0, lvl ) >= 1 ? 1 : 0);
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	/** 本次近战主段伤害加值。 */
	public static int meleeDamageBonus( int lvl ) {
		lvl = Math.max( 0, lvl );
		return Random.IntRange( lvl/2, 2 + lvl );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				buffedLvl()/2, 2 + buffedLvl() );
		return info;
	}
}

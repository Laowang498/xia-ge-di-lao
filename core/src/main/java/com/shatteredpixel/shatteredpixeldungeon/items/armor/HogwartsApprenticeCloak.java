/*
 * 霍格莫兹学徒披风（2026-11-18）
 *
 * 2 阶：抵挡 floor(lvl/2) ~ 2 + lvl，力量 12（+1 级 -1）。
 * 法伤：每次魔法伤害 +floor(lvl/3) ~ 2+lvl；若总法术增幅 ≤ 1.10 则按 1.10 结算。
 * 获取：弓箭手每日任务随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class HogwartsApprenticeCloak extends Armor implements MagicBoostFuncs.MagicDamageBonusProvider {

	/** 法术增幅保底倍率。 */
	public static final float MIN_MAGIC_MULT = 1.10f;

	{
		image = ItemSpriteSheet.HOGWARTS_APPRENTICE_CLOAK;
	}

	public HogwartsApprenticeCloak() {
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

	@Override
	public int magicBonusMin() {
		return buffedLvl()/3;
	}

	@Override
	public int magicBonusMax() {
		return 2 + buffedLvl();
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", magicBonusMin(), magicBonusMax() );
		return info;
	}
}

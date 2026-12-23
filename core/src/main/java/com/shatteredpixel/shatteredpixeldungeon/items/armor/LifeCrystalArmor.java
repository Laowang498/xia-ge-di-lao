/*
 * 生命结晶甲（2026-11-18）
 *
 * 3 阶：抵挡 floor(lvl/2) ~ 4 + 2×lvl，力量 14（+1 级 -1、每 2 级再 -1）。
 * 耐久上限 15 + lvl；每次耐久损失：+2 临时生命值（持续 30 回合，可叠加、刷新持续时间）。
 * 营地商店 1000 金币解锁；弓箭手每日任务随机解锁池。
 * 可用升级套件进阶为完美生命结晶甲。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeCrystalVigor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class LifeCrystalArmor extends BreakableMail {

	/** 每次耐久损失提供的临时生命值。 */
	public static final int VIGOR_PER_HIT = 2;

	{
		image = ItemSpriteSheet.LIFE_CRYSTAL_ARMOR;
	}

	public LifeCrystalArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 4 + 2*Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return Math.max( 0, lvl )/2;
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 14 - (lvl >= 1 ? 1 : 0) - lvl/2;
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	@Override
	public int durabilityMax( int lvl ) {
		return 15 + Math.max( 0, lvl ) + affixDurability;
	}

	@Override
	protected void onDurabilityLost( Hero hero, int amount ) {
		if (hero == null || amount <= 0) return;
		LifeCrystalVigor.grant( hero, VIGOR_PER_HIT * amount );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect_detail", VIGOR_PER_HIT );
		return info;
	}
}

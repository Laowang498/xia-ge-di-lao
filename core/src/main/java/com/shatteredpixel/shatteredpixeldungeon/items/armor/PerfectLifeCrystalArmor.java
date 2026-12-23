/*
 * 完美生命结晶甲（2026-11-18）
 *
 * 生命结晶甲 + 升级套件进阶形态。
 * 3 阶：抵挡 floor(lvl/2) ~ 4 + 2×lvl，力量 14（+1 级 -1、每 2 级再 -1）。
 * 耐久上限 15 + lvl；每次耐久损失：永久 +1 最大生命值（本局永久，换甲不消失）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class PerfectLifeCrystalArmor extends BreakableMail {

	{
		image = ItemSpriteSheet.PERFECT_LIFE_CRYSTAL_ARMOR;
	}

	public PerfectLifeCrystalArmor() {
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
		hero.HTBoost += amount;
		hero.updateHT( false );
		hero.HP = Math.min( hero.HT, hero.HP + amount );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect_detail" );
		return info;
	}
}

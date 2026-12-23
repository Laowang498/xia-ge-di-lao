/*
 * 猎人皮甲（2026-11-18）
 *
 * 2 阶：抵挡 1 ~ 2 + 2×lvl，力量 12（+1 级 -1）。
 * 投掷物：每次伤害 +1 ~ 2+floor(lvl/2)、精准 ×1.08、击杀恢复 1+floor(lvl/3) 耐久、返回概率 +10%。
 * 获取：弓箭手每日任务随机解锁（解锁前受 CampMerchant 门控）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class HunterLeatherArmor extends Armor {

	/** 投掷物精准倍率。 */
	public static final float ACCURACY_MULT = 1.08f;
	/** 投掷物返回概率加成（百分点）。 */
	public static final int RETURN_CHANCE_BONUS = 10;

	{
		image = ItemSpriteSheet.HUNTER_LEATHER_ARMOR;
	}

	public HunterLeatherArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 2 + 2*Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return 1;
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 12 - (Math.max( 0, lvl ) >= 1 ? 1 : 0);
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	/** 本次投掷的伤害加值。 */
	public static int throwDamageBonus( int lvl ) {
		lvl = Math.max( 0, lvl );
		return Random.IntRange( 1, 2 + lvl/2 );
	}

	/** 投掷击杀后的耐久恢复量。 */
	public static int throwKillRepair( int lvl ) {
		return 1 + Math.max( 0, lvl )/3;
	}

	/** 投掷击杀恢复耐久（由 MissileWeapon.rangedHit 在目标死亡后调用）。 */
	public static void onThrowKill( MissileWeapon missile, int lvl ) {
		if (missile == null) return;
		missile.restoreDurabilityOnKill( throwKillRepair( lvl ) );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				1, 2 + buffedLvl()/2, throwKillRepair( buffedLvl() ) );
		return info;
	}
}

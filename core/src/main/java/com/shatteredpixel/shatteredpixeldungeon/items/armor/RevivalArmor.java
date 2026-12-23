/*
 * 复苏甲（2026-11-18）
 *
 * 3 阶：抵挡 floor(lvl/2) ~ 3 + 2×lvl，力量 13（+1 级 -1、每 2 级再 -1）。
 * 充能 0~100%，每 3 回合 +1%（受充能速度增幅）；战斗开始时若充满：
 * 消耗全部充能，触发 (50% + 10%×lvl) 阳春草治疗量，移动会中断治疗。
 * 获取：弓箭手每日任务随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorChargeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class RevivalArmor extends Armor implements ChargeableArmor {

	private float charge = 0f;

	private static final String CHARGE = "revival_charge";

	{
		image = ItemSpriteSheet.REVIVAL_ARMOR;
	}

	public RevivalArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 3 + 2*Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return Math.max( 0, lvl )/2;
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 13 - (lvl >= 1 ? 1 : 0) - lvl/2;
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	@Override
	public float charge() {
		return charge;
	}

	@Override
	public void addCharge( float amount ) {
		charge = Math.max( 0f, Math.min( CHARGE_MAX, charge + amount ) );
	}

	@Override
	public void consumeCharge() {
		charge = 0f;
	}

	/** 当前等级下的阳春草治疗量（最大生命的 50% + 10%×lvl）。 */
	public static int healAmount( Hero hero, int lvl ) {
		if (hero == null) return 0;
		return Math.max( 1, Math.round( hero.HT * (0.50f + 0.10f*Math.max( 0, lvl )) ) );
	}

	/** 战斗开始：充能满则消耗并触发一次阳春草治疗（移动失效由 Sungrass.Health 自身实现）。 */
	public static void onCombatStart( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof RevivalArmor)) return;
		RevivalArmor armor = (RevivalArmor) hero.belongings.armor();
		if (!armor.isFullyCharged()) return;
		armor.consumeCharge();
		Buff.affect( hero, Sungrass.Health.class ).boost( healAmount( hero, armor.buffedLvl() ) );
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, ArmorChargeTracker.class );
			Buff.affect( (Hero) ch, CthulhuArmorCombatTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, ArmorChargeTracker.class );
			Buff.affect( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, ArmorChargeTracker.class );
			Buff.detach( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				Math.round( charge ), Math.round( (0.50f + 0.10f*buffedLvl())*100 ) );
		return info;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHARGE, charge );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		charge = bundle.contains( CHARGE ) ? bundle.getFloat( CHARGE ) : 0f;
		charge = Math.max( 0f, Math.min( CHARGE_MAX, charge ) );
	}
}

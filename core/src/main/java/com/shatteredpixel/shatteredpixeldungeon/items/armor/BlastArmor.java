/*
 * 自爆铠甲（2026-11-18）
 *
 * 4 阶：抵挡 floor(lvl/2) ~ 4 + 3×lvl，力量 15（+1 级 -1、每 2 级再 -1）。
 * 充能 0~100%，每 3 回合 +1%（受充能速度增幅）；充能满时受到敌方攻击伤害：
 * 消耗充能，下个英雄回合在半径 1 内对敌人造成 10+2×lvl ~ 20+5×lvl 物理伤害（吃炸弹增幅）。
 * 不伤害英雄/友军/宠物。营地商店 1000 金币 + 弓箭手任务随机解锁；可用升级套件进阶为高爆铠甲。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorChargeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlastArmorAftermath;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlastArmorExplosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class BlastArmor extends Armor implements ChargeableArmor {

	/** 高爆铠甲每次受击额外获得的充能百分比。 */
	public static final float HIGH_EXPLOSIVE_HIT_CHARGE = 1f;

	private float charge = 0f;

	private static final String CHARGE = "blast_charge";

	{
		image = ItemSpriteSheet.BLAST_ARMOR;
	}

	public BlastArmor() {
		super( 4 );
	}

	@Override
	public int DRMax( int lvl ) {
		lvl = Math.max( 0, lvl );
		int bonus = BlastArmorAftermath.active( Dungeon.hero ) ? 5 : 0;
		return 4 + 3*lvl + bonus;
	}

	@Override
	public int DRMin( int lvl ) {
		lvl = Math.max( 0, lvl );
		int bonus = BlastArmorAftermath.active( Dungeon.hero ) ? 1 : 0;
		return lvl/2 + bonus;
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 15 - (lvl >= 1 ? 1 : 0) - lvl/2;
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

	/** 爆炸半径（高爆铠甲 +1）。 */
	public int blastRadius() {
		return 1;
	}

	/** 是否为高爆形态。 */
	public boolean highExplosive() {
		return false;
	}

	/**
	 * 英雄受到敌方攻击伤害后的统一入口（Char.damage 扣血后调用）。
	 * 高爆铠甲先 +1% 充能，再判定是否充满。
	 */
	public static void onHeroAttackDamage( Hero hero, Object src ) {
		if (hero == null || hero.belongings == null) return;
		//只认敌方单位的攻击伤害：排除环境、DOT、陷阱、友军
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY) return;
		if (!(hero.belongings.armor() instanceof BlastArmor)) return;
		BlastArmor armor = (BlastArmor) hero.belongings.armor();

		if (armor.highExplosive()){
			armor.addCharge( HIGH_EXPLOSIVE_HIT_CHARGE );
		}
		if (!armor.isFullyCharged()) return;

		armor.consumeCharge();
		int lvl = armor.buffedLvl();
		BlastArmorExplosion explosion = Buff.affect( hero, BlastArmorExplosion.class );
		explosion.set( 10 + 2*lvl, 20 + 5*lvl, armor.blastRadius(), armor.highExplosive() );
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, ArmorChargeTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, ArmorChargeTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, ArmorChargeTracker.class );
			Buff.detach( hero, BlastArmorExplosion.class );
		}
		return ok;
	}

	/** 升级套件进阶时继承充能。 */
	public void copyChargeFrom( BlastArmor other ) {
		if (other == null) return;
		charge = Math.max( 0f, Math.min( CHARGE_MAX, other.charge ) );
	}

	@Override
	public com.shatteredpixel.shatteredpixeldungeon.items.Item upgrade() {
		super.upgrade();
		if (charge > CHARGE_MAX) charge = CHARGE_MAX;
		return this;
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		info += "\n" + Messages.get( this, "effect",
				Math.round( charge ), 10 + 2*lvl, 20 + 5*lvl, blastRadius() );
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

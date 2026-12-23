/*
 * 亚特兰蒂斯之甲（2026-10-29）
 *
 * 5 阶护甲：+0 抵挡 0~0，力量 16（首次升级 -1，每 2 次升级再 -1）。
 * - 护甲自有能量池：上限 500 + 15×等级，初始 500/500；
 * - 战斗开始：当前能量全部转为等值护盾（原始写入，不吃任何护盾增幅）；
 * - 战斗结束：剩余护盾转回能量（不超过上限）；
 * - 能量恢复：3 回合 +1；每 100% 充能速度 +0.5；Recharging 充能 BUFF +0.25；
 * - 来源：12 挑战击败克苏鲁后从普通克苏鲁池随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AtlantisEnergyTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AtlantisShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class AtlantisArmor extends Armor {

	{
		image = ItemSpriteSheet.ATLANTIS_ARMOR;
	}

	/** 基础恢复节奏：3 回合 +1。 */
	public static final int REGEN_TURNS = 3;

	/** 当前能量（护甲对象持有；换甲/读档保留） */
	private int energy = 500;

	private static final String ENERGY = "atl_energy";

	public AtlantisArmor() {
		super( 5 );
		energy = energyMax( 0 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 0;
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		//16；首次升级 -1，此后每 2 级再 -1（最低 1，避免负数）
		int req = lvl <= 0 ? 16 : Math.max( 1, 15 - lvl / 2 );
		return applyMasteryPotion( req );
	}

	/** 能量/护盾上限 = 500 + 15×等级。 */
	public static int energyMax( int lvl ) {
		return 500 + 15 * Math.max( 0, lvl );
	}

	public int energyMax() {
		return energyMax( buffedLvl() );
	}

	public int energy() {
		return energy;
	}

	/** 增加能量（封顶上限）；返回实际增加量。 */
	public int addEnergy( int amount ) {
		if (amount <= 0) return 0;
		int max = energyMax();
		int before = energy;
		energy = Math.min( max, energy + amount );
		return energy - before;
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	protected String ownStatus() {
		if (!isIdentified()) return super.ownStatus();
		if (Dungeon.hero == null || !isEquipped( Dungeon.hero )) return super.ownStatus();
		//角标空间有限：显示百分比；完整“当前/上限”在 info 的 effect 行
		return Math.round( 100f * energy / energyMax() ) + "%";
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", energy, energyMax() );
		return info;
	}

	/** 每 3 回合恢复量：1 + 0.5×(充能速度倍率-1) + 充能 BUFF 0.25。 */
	public static float energyPer3Turns( Hero hero ) {
		if (hero == null) return 1f;
		float mult = RingOfEnergy.armorChargeMultiplier( hero );
		float per3 = 1f + 0.5f * Math.max( 0f, mult - 1f );
		if (hero.buff( Recharging.class ) != null){
			per3 += 0.25f;
		}
		return per3;
	}

	/** 战斗开始：把当前能量全部展开为护盾（原始写入，不吃增幅）。 */
	public static void onCombatStart( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof AtlantisArmor)) return;
		((AtlantisArmor) hero.belongings.armor()).deployShield( hero );
	}

	private void deployShield( Hero hero ) {
		//异常残留的旧护盾先回收，避免开战时把剩余值吞掉
		if (hero.buff( AtlantisShield.class ) != null){
			recoverShield( hero );
		}
		if (energy <= 0) return;
		int amount = energy;
		energy = 0;
		AtlantisShield.grantRaw( hero, amount );
	}

	/** 战斗结束：剩余护盾转回能量（不超过上限）。 */
	public static void onCombatEnd( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof AtlantisArmor)) return;
		((AtlantisArmor) hero.belongings.armor()).recoverShield( hero );
	}

	private void recoverShield( Hero hero ) {
		AtlantisShield shield = hero.buff( AtlantisShield.class );
		if (shield == null) return;
		int remaining = Math.max( 0, shield.shielding() );
		Buff.detach( hero, AtlantisShield.class );
		if (remaining > 0){
			addEnergy( remaining );
		}
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, AtlantisEnergyTracker.class );
			Buff.affect( (Hero) ch, CthulhuArmorCombatTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, AtlantisEnergyTracker.class );
			Buff.affect( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			recoverShield( hero );
			Buff.detach( hero, AtlantisEnergyTracker.class );
			Buff.detach( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public com.shatteredpixel.shatteredpixeldungeon.items.Item upgrade() {
		super.upgrade();
		if (energy > energyMax()){
			energy = energyMax();
		}
		return this;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ENERGY, energy );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		energy = bundle.contains( ENERGY ) ? bundle.getInt( ENERGY ) : energyMax();
		energy = Math.max( 0, Math.min( energy, energyMax() ) );
	}
}

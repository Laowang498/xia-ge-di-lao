/*
 * 多兰护甲（2026-11-03）
 *
 * 1 阶护甲：+0 抵挡 0~2（每级 +1 最大抵挡值），力量 10。
 * - 百分比充能型：每回合 +1%（受充能速度属性影响，公式沿用亚特兰蒂斯之甲先例：
 *   1 + 0.5×(armorChargeMultiplier-1)，Recharging BUFF 再 +0.25）；
 * - 充满 100% 后，下次受到怪物攻击伤害（isAttackDamageSource 口径）且实际掉血时
 *   消耗全部充能，挂 DoranRegen：每回合恢复 1 点生命，持续 4+等级 回合（至多 16）；
 * - 极度饥饿期间不恢复（Buff 继续倒计时），饥饿期间变为每 2 回合恢复 1 次；
 * - 触发后充能清 0 重新充能；恢复期间不充能；
 * - 开发注释：每级 +1 最大抵挡值、+1 回合持续时间（至多 16）——不进 desc/effect。
 * - 掉落：1~9 层衰减通道（见 Generator.randomArmor）+ T1 池；售价同 1 阶（20 基础）；
 *   不进商店。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DoranRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class DoranArmor extends Armor {

	{
		image = ItemSpriteSheet.DORAN_ARMOR;

		bones = false; //低阶特殊甲：骨堆不掉（同 ClothArmor 口径）
	}

	/** 当前充能百分比（0~100；随物品入档，换甲/读档保留） */
	private float charge = 0f;

	private static final String CHARGE = "doran_charge";

	public DoranArmor() {
		super( 1 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 2 + Math.max( 0, lvl ); //每级 +1 最大抵挡值
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		//10；首次升级 -1，此后每 2 级再 -1（下限 1）；肌肉记忆合剂在原有下限之上再 -2
		int req = lvl <= 0 ? 10 : Math.max( 1, 9 - lvl / 2 );
		return applyMasteryPotion( req );
	}

	//================ 升级页/描述共用成长函数（单一来源） ================

	/** 触发后的恢复持续回合：4 + 等级，至多 16。 */
	public static int regenTurns( int lvl ) {
		return Math.min( 16, 4 + Math.max( 0, lvl ) );
	}

	//================ 充能 ================

	/** 当前充能百分比。 */
	public float charge() {
		return charge;
	}

	/**
	 * 受击触发入口（Char.damage 在 HP 实际扣减后调用，仅英雄、实际掉血、攻击伤害源）：
	 * 充满 100% 时消耗全部充能并挂 DoranRegen（4+等级回合，至多 16）。
	 */
	public static void onDamagedTrigger( Hero hero ) {
		if (hero.belongings == null || !(hero.belongings.armor() instanceof DoranArmor)){
			return;
		}
		DoranArmor armor = (DoranArmor) hero.belongings.armor();
		if (armor.charge() < 100f){
			return;
		}
		armor.consumeCharge();
		DoranRegen regen = Buff.affect( hero, DoranRegen.class );
		regen.trigger( regenTurns( armor.buffedLvl() ) );
		GLog.p( Messages.get( DoranArmor.class, "trigger" ) );
	}

	/** 增加充能（封顶 100），返回实际增量。 */
	public float addCharge( float amount ) {
		if (amount <= 0) return 0f;
		float before = charge;
		charge = Math.min( 100f, charge + amount );
		return charge - before;
	}

	/** 消耗全部充能（触发恢复），返回消耗前的值。 */
	public float consumeCharge() {
		float c = charge;
		charge = 0f;
		return c;
	}

	/** 每回合充能百分比：1 + 0.5×(充能速度倍率-1)，Recharging 再 +0.25（亚特兰蒂斯之甲同口径）。 */
	public static float chargePerTurn( Hero hero ) {
		if (hero == null) return 1f;
		float mult = RingOfEnergy.armorChargeMultiplier( hero );
		float per = 1f + 0.5f * Math.max( 0f, mult - 1f );
		if (hero.buff( Recharging.class ) != null){
			per += 0.25f;
		}
		return per;
	}

	@Override
	public int value() {
		//出售价格和 1 阶护甲一样：按 1 阶统一价（基础 20 金 × 等级系数 × 附魔/词条系数）
		return Pricing.unified( this, 1, 1f );
	}

	@Override
	protected String ownStatus() {
		if (!isIdentified()) return super.ownStatus();
		if (Dungeon.hero == null || !isEquipped( Dungeon.hero )) return super.ownStatus();
		//角标显示充能百分比；完整数值在 info 的 effect 行
		return Math.round( charge ) + "%";
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DoranChargeTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DoranChargeTracker.class );
		}
		return ok;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", regenTurns( buffedLvl() ) );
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
		charge = Math.max( 0f, Math.min( 100f, charge ) );
	}
}

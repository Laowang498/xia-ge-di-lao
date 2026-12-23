/*
 * 水流护甲（2026-11-03）
 *
 * 1 阶护甲：基础抵挡 0~(0+等级)；站在水地块上时 0~(4+2×等级)。
 * - 站在水地块上：移速 +(15%+2%×等级)（至多 35%），挂 Level.terrainSpeedMultiplier；
 * - 常驻饥饿减缓 5%+5%×等级（至多 25%），挂 Hunger.act 乘区（不要求在水上）；
 * - 进阶：作为掉落物落在水地块且处于冰场范围时，下个冰场结算回合自动转化为
 *   寒冰护甲（等级/附魔/刻印/词条/诅咒全保留），见 IceArmorFuncs；
 * - 开发注释：每级 +1 基础最大抵挡值、+2 水上最大抵挡值、+2% 移速、+5% 饥饿减缓
 *   （移速至多 35%、饥饿减缓至多 25%）——不进 desc/effect。
 * - 掉落：1~9 层衰减通道（见 Generator.randomArmor）+ T1 池；售价同 1 阶（20 基础）；
 *   不进商店。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class WaterFlowArmor extends Armor {

	{
		image = ItemSpriteSheet.WATERFLOW_ARMOR;

		bones = false; //低阶特殊甲：骨堆不掉（同 ClothArmor 口径）
	}

	public WaterFlowArmor() {
		super( 1 );
	}

	//================ 升级页/描述共用成长函数（单一来源） ================

	/** 水上最大抵挡 = 4 + 2×等级。 */
	public static int drMaxOnWater( int lvl ) {
		return 4 + 2 * Math.max( 0, lvl );
	}

	/** 水上移速加成百分比 = 15 + 2×等级，至多 35。 */
	public static int speedPct( int lvl ) {
		return Math.min( 35, 15 + 2 * Math.max( 0, lvl ) );
	}

	/** 饥饿减缓百分比 = 5 + 5×等级，至多 25。 */
	public static int hungerSlowPct( int lvl ) {
		return Math.min( 25, 5 + 5 * Math.max( 0, lvl ) );
	}

	//================ 动态抵挡（穿着者站在水上时切换为水上值） ================

	/** 当前穿戴者是否站在水地块上（未装备/无关卡 → false）。 */
	public boolean wornOnWater() {
		if (Dungeon.level == null || Dungeon.hero == null) return false;
		if (!(Dungeon.hero.belongings != null && Dungeon.hero.belongings.armor() == this)) return false;
		int pos = Dungeon.hero.pos;
		if (pos < 0 || pos >= Dungeon.level.water.length) return false;
		return Dungeon.level.water[pos];
	}

	@Override
	public int DRMax( int lvl ) {
		//站水上时面板与实战同步切换为水上值（drRoll/drMaxValue 同源走本入口）
		if (wornOnWater()){
			return drMaxOnWater( lvl );
		}
		return Math.max( 0, lvl ); //基础 0 + 等级（每级 +1）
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

	@Override
	public int value() {
		//出售价格和 1 阶护甲一样：按 1 阶统一价（基础 20 金 × 等级系数 × 附魔/词条系数）
		return Pricing.unified( this, 1, 1f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				drMaxOnWater( buffedLvl() ), speedPct( buffedLvl() ), hungerSlowPct( buffedLvl() ) );
		return info;
	}
}

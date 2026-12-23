/*
 * 寒冰护甲（2026-11-03）
 *
 * 2 阶护甲（用户 2026-11-03 修正）：基础抵挡 0~(3+等级)，力量 10。
 * - 护甲本身不再施加冻伤；只有穿戴者身上实际带有冻伤（Chill）时，后续效果才生效；
 * - 冰甲状态激活时：额外 +(2+等级) 最低防御、+(4+3×等级) 最高防御（动态并入 DRMin/DRMax，
 *   面板与 drRoll/drMaxValue 同源），且每回合恢复 1 点耐久；
 * - 冰甲激活条件（玩家口径 2026-11-03）：穿着本甲 + 身上有冻伤，缺一不可；
 * - 耐久 50+5×等级：受物理伤害 -1（BreakableMail 口径）；20~24 层每 10 回合环境 -1；
 *   冰甲激活时每回合 +1 修复；
 * - 破碎时：以破碎位置（穿戴者）为中心创造周围 1 格（3×3）冰场（IceArmorField，5 回合），
 *   并立刻冻结范围内敌人 2 回合（Frost）；
 * - 进阶来源：水流护甲落在水地块 + 冰场范围自动转化（IceArmorFuncs）；
 * - 开发注释：每级 +1 最大抵挡值、+1 冰甲最低、+3 冰甲最高、+5 耐久上限——不进 desc/effect。
 * - 掉落：仅冰原主题局的 1~9 层衰减通道 + T2 池（冰原门控）；售价同 1 阶（20 基础）；
 *   不进商店。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IceArmorField;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IceArmorTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class IceArmor extends BreakableMail {

	{
		image = ItemSpriteSheet.ICE_ARMOR;

		bones = false; //低阶特殊甲：骨堆不掉（同 ClothArmor 口径）
	}

	public IceArmor() {
		super( 2 );
	}

	//================ 升级页/描述共用成长函数（单一来源） ================

	/** 冰甲状态最低防御加成 = 2 + 等级。 */
	public static int iceMinBonus( int lvl ) {
		return 2 + Math.max( 0, lvl );
	}

	/** 冰甲状态最高防御加成 = 4 + 3×等级。 */
	public static int iceMaxBonus( int lvl ) {
		return 4 + 3 * Math.max( 0, lvl );
	}

	@Override
	public int durabilityMax( int lvl ) {
		//基础耐久50，每级+5；词条"护甲额外耐久"额外 +X
		return 50 + 5 * Math.max( 0, lvl ) + affixDurability;
	}

	//================ 冰甲状态 ================

	/** 当前穿戴者是否穿着本甲。 */
	private boolean wornByHero() {
		return Dungeon.hero != null
				&& Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.armor() == this;
	}

	/**
	 * 冰甲状态是否激活（玩家口径 2026-11-03）：穿着本甲 + 身上实际带有冻伤（Chill）。
	 * 护甲本身不施加冻伤；冻伤被清除/免疫期间冰甲加成与修复都不生效。
	 */
	public boolean isIceStateActive() {
		return wornByHero() && Dungeon.hero.buff( Chill.class ) != null;
	}

	/** 冰甲修复：耐久 +1（不低于 0）。 */
	public void repairTick() {
		if (hits > 0){
			hits--;
		}
	}

	/** 环境损耗：耐久 -1（20~24 层每 10 回合，由 IceArmorTracker 调用；走统一破碎序列）。 */
	public void ambientHit( Hero hero ) {
		applyDurabilityHits( hero, 1 );
	}

	//================ 动态抵挡（冰甲激活时面板与实战同源切换） ================

	@Override
	public int DRMax( int lvl ) {
		int base = 3 + Math.max( 0, lvl ); //每级 +1 最大抵挡值
		if (isIceStateActive()){
			base += iceMaxBonus( lvl );
		}
		return base;
	}

	@Override
	public int DRMin( int lvl ) {
		if (isIceStateActive()){
			return iceMinBonus( lvl ); //冰甲状态最低防御 2 + 等级
		}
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

	//================ 破碎冰场 ================

	@Override
	protected void onBreak( Hero hero ) {
		//以破碎位置为中心创造周围 1 格（3×3）冰场
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level != null){
			for (int dy = -1; dy <= 1; dy++){
				for (int dx = -1; dx <= 1; dx++){
					int c = hero.pos + dy * Dungeon.level.width() + dx;
					if (c >= 0 && c < Dungeon.level.length()){
						cells.add( c );
					}
				}
			}
		}
		IceArmorField field = Buff.affect( hero, IceArmorField.class );
		field.cells = toIntArray( cells );
		field.left = IceArmorField.FIELD_TURNS;

		//立刻冻结范围内敌人 2 回合
		for (int cell : field.cells){
			Char ch = Actor.findChar( cell );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				Buff.prolong( ch, Frost.class, 2f );
			}
		}
		GLog.w( Messages.get( this, "break_field" ) );
	}

	private static int[] toIntArray( ArrayList<Integer> list ) {
		int[] arr = new int[list.size()];
		for (int i = 0; i < list.size(); i++){
			arr[i] = list.get( i );
		}
		return arr;
	}

	//================ 装备生命周期 ================

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, IceArmorTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, IceArmorTracker.class );
		}
		return ok;
	}

	//================ 信息与存档 ================

	@Override
	protected String durabilityInfoLine() {
		//BreakableMail 默认行与本甲冰甲行同键冲突，改用专属键
		return "\n" + Messages.get( this, "dura_effect",
				durabilityLeft(), durabilityMax( buffedLvl() ) );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				iceMinBonus( buffedLvl() ), iceMaxBonus( buffedLvl() ) );
		return info;
	}

}

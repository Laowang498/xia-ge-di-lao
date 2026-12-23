/*
 * 幽魂布甲（2026-11-03）
 *
 * 2 阶布甲：抵挡 0 ~ 3+2×lvl，力量 11（三角数衰减）。
 * - 战斗中首次受到攻击伤害 → 下回合结束时获得 1 回合「无实体」
 *   （EtherealForm：单次最终伤害降低至 1；复用克苏鲁甲同款 BUFF）；
 * - 脱战（连续 4 回合无战斗事件）后重置首次标记；
 * - 生成时携带诅咒概率 45%（基准 30% + 15 个百分点，经 baseCursedChance 钩子）；
 * - 常规掉落：所有掉落 2 阶护甲的地方（Generator.pickArmorClass case 1）；
 *   另在坟墓/黑暗宝箱开启时 10% 概率额外追加（Heap.open）；
 * - 购买价比同阶原版护甲（皮甲）高 15%（value() = vanillaValue×1.15）；
 *   出售价与同阶原版一致（Shopkeeper.playerSellValue → vanillaValue）。
 * 开发注释（不入游戏文案）：每级+2最大抵挡值。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GhostClothArmor extends Armor {

	{
		image = ItemSpriteSheet.GHOST_CLOTH_ARMOR;
	}

	public GhostClothArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 3 + 2 * Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//11；原版三角数衰减（+1/+3/+6/+10 级时 -1）
		int req = Math.max( 1, 11 - (int) ((Math.sqrt( 8 * Math.max( 0, lvl ) + 1 ) - 1) / 2) );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		//购买价比同阶原版护甲（皮甲）高 15%；出售价走 vanillaValue（playerSellValue）
		return Math.max( 1, Math.round( vanillaValue() * 1.15f ) );
	}

	/** 生成时携带诅咒概率 45%（基准 30% + 15 个百分点）。 */
	@Override
	protected float baseCursedChance() {
		return 0.45f;
	}

	@Override
	public String info() {
		return super.info() + "\n" + Messages.get( this, "effect" );
	}
}

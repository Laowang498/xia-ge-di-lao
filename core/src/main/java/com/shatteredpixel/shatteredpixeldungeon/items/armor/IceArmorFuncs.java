/*
 * 冰场结算工具（2026-11-03）
 *
 * 每当任一冰场（形态冰场 FrostField / 寒冰护甲破碎冰场 IceArmorField）做每回合结算时，
 * 调用 {@link #onIceFieldTick}（传入本回合的冰场格集合）：
 *  - 水流护甲进阶：掉落物落在水地块 + 冰场范围 → 自动转化为寒冰护甲
 *    （等级/附魔/刻印/词条/诅咒/鉴定状态全保留），下回合立即生效。
 *
 * 口径：只认冰场（FrostField 系与 IceArmorField），不含雪原天然冰面（用户裁决 Q5）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.List;

public final class IceArmorFuncs {

	private IceArmorFuncs(){
	}

	/**
	 * 冰场每回合结算入口：对本回合冰场格上的掉落物做进阶/激活判定。
	 * @param fieldCells 本回合冰场格集合（FrostField / IceArmorField 的结算格）
	 */
	public static void onIceFieldTick( List<Integer> fieldCells ) {
		if (fieldCells == null || fieldCells.isEmpty() || Dungeon.level == null){
			return;
		}
		for (int cell : fieldCells){
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			Heap heap = Dungeon.level.heaps.get( cell );
			if (heap == null || heap.items == null || heap.items.isEmpty()){
				continue;
			}
			boolean water = Dungeon.level.water[cell];

			for (Item item : new ArrayList<>( heap.items )){
				if (item instanceof WaterFlowArmor){
					if (water){
						transformWaterFlow( heap, (WaterFlowArmor) item );
					}
				}
			}
		}
	}

	/**
	 * 水流护甲 → 寒冰护甲：等级/附魔/刻印/词条/诅咒/鉴定全保留（用户裁决 Q5-A）。
	 * 替换堆内物品并同步堆精灵（同锁链法杖拖拽箱子的 link 口径）。
	 */
	private static void transformWaterFlow( Heap heap, WaterFlowArmor src ) {
		IceArmor ice = new IceArmor();
		ice.level( src.trueLevel() );
		ice.glyph = src.glyph;
		ice.glyphHardened = src.glyphHardened;
		ice.curseInfusionBonus = src.curseInfusionBonus;
		ice.cursed = src.cursed;
		ice.cursedKnown = src.cursedKnown;
		ice.identify();
		//词条挑战：继承水流护甲的既有词条（不变；不重掷）
		if (src.hasAffixes()){
			for (int[] a : src.affixes()){
				ice.addAffix( a[0], a[1] );
			}
		}

		heap.items.remove( src );
		heap.items.add( ice );
		if (heap.sprite != null){
			heap.sprite.link( heap );
		}
		Item.updateQuickslot();

		GLog.p( Messages.get( IceArmorFuncs.class, "transform", ice.name() ) );
	}
}

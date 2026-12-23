/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨冰房（GiantIceRoom）—— 雪原章节专属上锁特殊事件房。
 *
 * 玩家口径（2026-10-18，已批准）：
 *  - 仅雪原地区（1~4 层）；整章只出一次（20% 独立种子判定，由 SnowfieldLevel.giantIceSpawnsOn 决定落在哪一层）；
 *  - 固定 8×8（外框），内部 6×6；正中一整个 4×4 巨冰（合计 150 血），四周留 1 格环道；
 *  - 上锁：沿用原版"普通钥匙房"口径（Door.Type.LOCKED + IronKey，先例 ArmoryRoom）；
 *     RegularPainter 会自动把它登记进 Level.lockedRooms（未开门前房内刷怪/掉落均被挡住）；
 *  - 房外必定额外刷新 1 瓶液火药剂（PotionOfLiquidFlame，玩家口径的"火药水"）；
 *  - 巨冰 16 格各携带 1 件物品；每格另有 25% 概率从 {150~200 金币 / 随机符石 / 3 个随机种子} 池中取 1 项；
 *  - 随机 1 格携带宝箱（普通宝箱；生成期 1% 判定改为水晶宝箱，并在房内补刷 1 把水晶钥匙）；
 *    宝箱**不**在生成期放置，由 GiantIce 在碎裂瞬间掉落（避免玩家站环道隔冰开箱）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantIce;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GiantIceRoom extends SpecialRoom {

	/** 巨冰边长（格）。 */
	private static final int ICE_SIZE = 4;

	/** 每格"额外奖励"的概率。 */
	private static final float EXTRA_CHANCE = 0.25f;

	/** 宝箱升级为水晶宝箱的概率。 */
	private static final float CRYSTAL_CHEST_CHANCE = 0.01f;

	@Override
	public int minWidth() {
		return 8;
	}

	@Override
	public int maxWidth() {
		return 8;
	}

	@Override
	public int minHeight() {
		return 8;
	}

	@Override
	public int maxHeight() {
		return 8;
	}

	@Override
	public void paint( Level level ) {

		//墙 + 内部 6×6 空地
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		//上锁：普通钥匙（铁钥匙）开锁；由 RegularPainter 自动登记 LockedRoom
		entrance().set( Door.Type.LOCKED );

		//房外（同层随机可达格）必刷：普通钥匙 + 液火药剂
		//  走 addItemToSpawn 的既有口径（RegularLevel.create 的落点选择会避开"未开门锁房"内部）
		level.addItemToSpawn( new IronKey( Dungeon.depth ) );
		level.addItemToSpawn( new PotionOfLiquidFlame() );

		//中心 4×4：interior 6×6 的正中 4×4（四周各留 1 格环道）
		int x0 = left + 2;
		int y0 = top + 2;

		int chestIndex = Random.Int( ICE_SIZE * ICE_SIZE );
		boolean crystalChest = Random.Float() < CRYSTAL_CHEST_CHANCE;

		for (int r = 0; r < ICE_SIZE; r++) {
			for (int c = 0; c < ICE_SIZE; c++) {

				int index = r * ICE_SIZE + c;
				int cell = (x0 + c) + (y0 + r) * level.width();

				//每格 1 件物品（作为巨冰内容物：透过冰壳可见，碎裂时掉落）
				Item loot = Generator.random();
				//冰霜沙漠之鹰（2026-11-02）：每格 1% 概率替换为该武器（需已解锁）
				if (com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class)
						&& Random.Float() < 0.01f) {
					loot = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.createForDrop();
				}

				//每格 25% 额外奖励：从 {150~200 金币 / 随机符石 / 3 个随机种子} 池中取 1 项
				//（以普通堆的形式落在同一格；巨冰占格期间玩家站不上来，故同样不可拾取）
				if (Random.Float() < EXTRA_CHANCE) {
					dropExtraLoot( level, cell );
				}

				//生成期不落宝箱堆：只在索引匹配时给该格标记"携带宝箱"
				GiantIce ice = GiantIce.create( index, loot, index == chestIndex, index == chestIndex && crystalChest );
				ice.pos = cell;
				level.mobs.add( ice );
			}
		}

		//水晶宝箱变体：房内补刷 1 把水晶钥匙（放在环道空地，玩家开门后即可拿到）
		if (crystalChest) {
			ArrayList<Integer> ringCells = new ArrayList<>();
			for (int y = top + 1; y <= top + 6; y++) {
				for (int x = left + 1; x <= left + 6; x++) {
					boolean edge = (x == left + 1 || x == left + 6 || y == top + 1 || y == top + 6);
					if (edge) {
						int cell = x + y * level.width();
						if (level.heaps.get( cell ) == null) {
							ringCells.add( cell );
						}
					}
				}
			}
			if (!ringCells.isEmpty()) {
				level.drop( new CrystalKey( Dungeon.depth ), Random.element( ringCells ) );
			}
		}
	}

	/** 每格"额外奖励"池：{150~200 金币 / 随机符石 / 3 个随机种子} 三选一，落在同一格（可堆叠物自然合并）。 */
	private static void dropExtraLoot( Level level, int cell ) {
		switch (Random.Int( 3 )) {
			case 0:
				level.drop( new Gold( Random.IntRange( 150, 200 ) ), cell );
				break;
			case 1:
				Item stone = Generator.random( Generator.Category.STONE );
				if (stone != null) level.drop( stone, cell );
				break;
			default:
				//3 个随机种子
				for (int i = 0; i < 3; i++) {
					Item seed = Generator.random( Generator.Category.SEED );
					if (seed != null) level.drop( seed, cell );
				}
				break;
		}
	}
}

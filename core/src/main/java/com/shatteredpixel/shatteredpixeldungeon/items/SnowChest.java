/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪宝箱（SnowChest）——雪原「残破的雪人」事件房 / 巨冰房共用的宝箱生成器（2026-10-20）。
 *
 * 语义：**不新增 Heap.Type 枚举值**，仍是 Type.CHEST（开启/内容/是否装备箱等既有语义全部沿用），
 *       只额外置 `heap.snowChest = true` 让贴图换成雪色帧。
 *
 * 内容 = 普通宝箱内容（1 件随机物品 + 金币，口径同巨冰房）＋ **额外掉落**（各自独立判定，可同时出现）：
 *   - `Random.Float() < 0.03f` → 冰霜法典 ×1
 *   - `Random.Float() < 0.10f` → 雪球 1~5 个
 *
 * 调用时机：只能在**运行期**调用（本工厂是雪宝箱的唯一入口）：生成期创建的宝箱会被 Mimic 替换/参与水晶判定，
 * 而雪宝箱天然不参与（见 DESIGN §4.7）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Snowball;
import com.watabou.utils.Random;

public class SnowChest {

	/** 额外掉落概率：冰霜法典 3%。 */
	public static final float FROST_CODEX_CHANCE = 0.03f;
	/** 额外掉落概率：雪球 10%。 */
	public static final float SNOWBALL_CHANCE = 0.10f;

	/**
	 * 在指定格生成一个雪宝箱（type=CHEST + snowChest=true），并写入普通宝箱内容与额外掉落。
	 *
	 * @param cell 目标格（越界/实心时由 {@link com.shatteredpixel.shatteredpixeldungeon.levels.Level#drop} 自动迁移到最近的合法空格）
	 * @return 生成的堆（同一个堆，额外掉落已并入其 items）
	 */
	public static Heap drop( int cell ) {
		return drop( Dungeon.level, cell );
	}

	/**
	 * 指定关卡版本：供关卡生成/封房阶段使用（此时 Dungeon.level 可能尚未赋值）。
	 * 内容与随机口径与 {@link #drop(int)} 完全一致。
	 */
	public static Heap drop( com.shatteredpixel.shatteredpixeldungeon.levels.Level level, int cell ) {

		if (level == null) {
			return null;
		}

		//普通宝箱内容：1 件随机物品（口径同巨冰房）
		Heap heap = level.drop( Generator.random(), cell );
		//普通宝箱内容：金币（并入同一堆）
		level.drop( new Gold( Random.IntRange( 80, 160 ) ), cell );

		//额外掉落·沙漠之鹰（2026-11-02）：冰霜沙漠之鹰 5%，需营地/花园已解锁
		if (com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class)
				&& Random.Float() < 0.05f) {
			level.drop( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.createForDrop(), cell );
		}

		//额外掉落 1：冰霜法典 3%
		if (Random.Float() < FROST_CODEX_CHANCE) {
			level.drop( new FrostCodex(), cell );
		}

		//额外掉落 2：雪球 1~5 个（10%）
		if (Random.Float() < SNOWBALL_CHANCE) {
			level.drop( new Snowball().quantity( Random.IntRange( 1, 5 ) ), cell );
		}

		//挑战可能屏蔽首件随机物品（Level.drop 返回不在地图上的占位堆）；
		//此时金币/额外掉落仍会生成真实堆，必须以格上的真实堆为准，否则雪宝箱标记/埋藏会落在占位堆上。
		Heap actual = level.heaps.get( cell );
		if (actual != null) {
			heap = actual;
		}
		heap.type = Heap.Type.CHEST;
		heap.snowChest = true;

		if (heap.sprite != null) {
			heap.sprite.drop( cell );
		}
		return heap;
	}
}

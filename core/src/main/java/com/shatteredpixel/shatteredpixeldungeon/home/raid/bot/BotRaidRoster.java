/*
 * 家园系统：人机进攻方编制（2026-12-10 A2/A3）。
 *
 * 人机不再派家园怪物，而是派「玩家同款兵种」（HomeTroop），按人机战力分 4 档：
 *   档位 → 兵种池 / 兵种等级（1~5）/ 每波数量 / 药水储备（2/4/6/8 瓶）。
 * 纯数据 + 纯函数，不依赖 libGDX，可无头验证。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid.bot;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;

public final class BotRaidRoster {

	private BotRaidRoster(){}

	public static final int TIER_COUNT = 4;

	/** 各档战力下限（含）：0 / 2.5 万 / 5 万 / 7.5 万。 */
	public static final int[] TIER_MIN_POWER = { 0, 25_000, 50_000, 75_000 };

	/** 各档兵种等级（1~5）。 */
	public static final int[] TIER_LEVEL = { 1, 2, 3, 5 };

	/** 各档每波额外单位数（基础 6 + 波次 × 2）。 */
	public static final int[] TIER_EXTRA_UNITS = { 0, 1, 2, 4 };

	/** 各档药水储备总瓶数。 */
	public static final int[] TIER_POTIONS = { 2, 4, 6, 8 };

	/**
	 * 各档兵种池（只含行为可由防御战怪物逻辑承载的兵种：
	 * 不含自爆兵（需引信逻辑）与飞行兵种（需空中寻路））。
	 */
	private static final HomeTroop[][] TIER_POOLS = {
			{ HomeTroop.SOLDIER, HomeTroop.CHEETAH_PATROL, HomeTroop.ARCHER, HomeTroop.RAT },
			{ HomeTroop.SOLDIER, HomeTroop.CHEETAH_PATROL, HomeTroop.ARCHER, HomeTroop.GNOLL_SHIELD,
					HomeTroop.SNAKE, HomeTroop.CRAB },
			{ HomeTroop.SOLDIER, HomeTroop.CHEETAH_PATROL, HomeTroop.ARCHER, HomeTroop.GNOLL_SHIELD,
					HomeTroop.SNAKE, HomeTroop.CRAB, HomeTroop.SKELETON_SHIELD, HomeTroop.SLIME,
					HomeTroop.HERMIT_CRAB },
			{ HomeTroop.SOLDIER, HomeTroop.CHEETAH_PATROL, HomeTroop.ARCHER, HomeTroop.GNOLL_SHIELD,
					HomeTroop.SNAKE, HomeTroop.CRAB, HomeTroop.SKELETON_SHIELD, HomeTroop.SLIME,
					HomeTroop.HERMIT_CRAB, HomeTroop.SPEAR_GOBLIN, HomeTroop.CORROSIVE_SLIME }
	};

	/** 药水投放顺序：冰霜 → 治疗 → 干扰 循环（SIGHT 在防御战无对应效果，人机不储备）。 */
	private static final HomeBattlePotion[] POTION_ORDER = {
			HomeBattlePotion.FROST, HomeBattlePotion.HEALING, HomeBattlePotion.DISRUPTION };

	/** 两次投掷之间的最短间隔（战斗秒）。 */
	public static final float POTION_INTERVAL = 7f;

	/** 人机战力 → 档位下标（0~3）。 */
	public static int tier( int botPower ){
		int tier = 0;
		for (int i = 0; i < TIER_MIN_POWER.length; i++){
			if (botPower >= TIER_MIN_POWER[i]) tier = i;
		}
		return tier;
	}

	/** 人机战力 → 派出兵种等级（1~5）。 */
	public static int level( int botPower ){
		return TIER_LEVEL[tier( botPower )];
	}

	/** 人机战力 → 兵种池（副本，防止外部改动）。 */
	public static HomeTroop[] pool( int botPower ){
		HomeTroop[] src = TIER_POOLS[tier( botPower )];
		return src.clone();
	}

	/** 人机战力 + 波次 → 本波派出数量（基础 6 + 波次 × 2 + 档位加成）。 */
	public static int waveSize( int botPower, int wave ){
		return 6 + Math.max( 1, wave ) * 2 + TIER_EXTRA_UNITS[tier( botPower )];
	}

	/** 人机战力 → 药水储备（按 HomeBattlePotion.ordinal() 下标；SIGHT 恒为 0）。 */
	public static int[] potionStock( int botPower ){
		int[] stock = new int[HomeBattlePotion.values().length];
		int total = TIER_POTIONS[tier( botPower )];
		for (int i = 0; i < total; i++){
			stock[POTION_ORDER[i % POTION_ORDER.length].ordinal()]++;
		}
		return stock;
	}

	/** 库存中第一种还有剩余的药水；全空返回 null。 */
	public static HomeBattlePotion firstAvailable( int[] stock ){
		if (stock == null) return null;
		for (HomeBattlePotion potion : POTION_ORDER){
			if (stock[potion.ordinal()] > 0) return potion;
		}
		return null;
	}

	/** 是否允许本次投掷：距上次投掷已满间隔且仍有库存。 */
	public static boolean canThrow( int[] stock, float sinceLast ){
		return sinceLast >= POTION_INTERVAL && firstAvailable( stock ) != null;
	}
}

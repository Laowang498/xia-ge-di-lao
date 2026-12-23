package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 地牢之奕独立模式：每日首次胜利奖励发放器（2026-12-10）。
 *
 * 每日（按 GardenData.today()）首次通关 50 波时触发：
 *  1) 解锁 1 件任务解锁池中的未解锁装备；
 *  2) 获得 1 个花园奖励箱（75% 普通箱 / 25% 金宝箱）；
 *  3) 在家园生成 1 个 2×2 棋局宝箱（开启后随机获得 1~3 种家园资源，不低于上限 20%）。
 */
public final class DungeonChessDailyRewards {

	private static final float GOLDEN_GARDEN_CHEST_CHANCE = 0.25f;
	private static final int GARDEN_CHEST_DEW = 8;
	private static final int GARDEN_CHEST_SEEDS = 2;
	private static final float GARDEN_ONLY_SEED_CHANCE = 0.08f;

	public static final class Summary {
		public final boolean granted;
		public final String unlockedEquipName;
		public final boolean allEquipsUnlocked;
		public final boolean gardenChestGolden;
		public final String gardenSeedsText;
		public final boolean homeChestPlacedNow;

		Summary( boolean granted, String unlockedEquipName, boolean allEquipsUnlocked,
				boolean gardenChestGolden, String gardenSeedsText, boolean homeChestPlacedNow ){
			this.granted = granted;
			this.unlockedEquipName = unlockedEquipName;
			this.allEquipsUnlocked = allEquipsUnlocked;
			this.gardenChestGolden = gardenChestGolden;
			this.gardenSeedsText = gardenSeedsText;
			this.homeChestPlacedNow = homeChestPlacedNow;
		}
	}

	private DungeonChessDailyRewards(){
	}

	/** 尝试领取今日首胜奖励；若今日已领过，返回 granted=false 的空摘要。 */
	public static Summary grantIfEligible(){
		GardenData.ensureInitialized();
		if (!MetaProgress.tryClaimChessDailyFirstWin()){
			return new Summary( false, null, false, false, "", false );
		}

		// 1) 解锁 1 件任务解锁池的装备
		String unlockedName = null;
		ArrayList<Class<?>> pool = CampMerchant.lockedQuestUnlockPool();
		for (int i = pool.size() - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			Class<?> tmp = pool.get( i );
			pool.set( i, pool.get( j ) );
			pool.set( j, tmp );
		}
		for (Class<?> cls : pool){
			String key = cls.getSimpleName();
			if (MetaProgress.isWeaponUnlocked( key )) continue;
			MetaProgress.unlockWeapon( key );
			unlockedName = Messages.get( cls, "name" );
			break;
		}
		boolean allUnlocked = unlockedName == null;

		// 2) 花园宝箱：75% 普通 / 25% 金宝箱
		StringBuilder picked = new StringBuilder();
		ArrayList<GardenData.Stack> seeds = rollGardenSeeds( picked );
		boolean golden = Random.Float() < GOLDEN_GARDEN_CHEST_CHANCE;
		GardenData.addReward( GARDEN_CHEST_DEW, seeds, golden );

		// 3) 家园 2×2 宝箱（空地优先，可除草；未开家园或暂满时排队待进入家园放置）
		boolean placedNow = HomeData.awardChessRewardChest();

		return new Summary( true, unlockedName, allUnlocked, golden, picked.toString(), placedNow );
	}

	private static ArrayList<GardenData.Stack> rollGardenSeeds( StringBuilder picked ){
		ArrayList<GardenPlant> pool = new ArrayList<>();
		for (GardenPlant p : GardenPlant.values()){
			if (!p.gardenOnly()) pool.add( p );
		}
		ArrayList<GardenData.Stack> seeds = new ArrayList<>();
		for (int i = 0; i < GARDEN_CHEST_SEEDS && !pool.isEmpty(); i++){
			GardenData.Stack st = new GardenData.Stack();
			st.plant = pool.get( Random.Int( pool.size() ) );
			st.count = 1;
			seeds.add( st );
			if (picked.length() > 0) picked.append( "、" );
			picked.append( st.plant.displayName() );
		}
		for (GardenPlant p : GardenPlant.values()){
			if (!p.gardenOnly() || Random.Float() >= GARDEN_ONLY_SEED_CHANCE) continue;
			GardenData.Stack st = new GardenData.Stack();
			st.plant = p;
			st.count = 1;
			seeds.add( st );
			if (picked.length() > 0) picked.append( "、" );
			picked.append( st.plant.displayName() );
		}
		return seeds;
	}
}

package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFilter;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/**
 * 绝命精英挑战（2026-11-04 玩家口径）：
 * · 精英 = 图鉴 RARE 分类里的全部稀有怪（含变种）；自然刷出与挑战替换出的都算；
 * · 刷怪位按 1%（1 层）~ 10%（30 层）替换为稀有怪（入口在 MobSpawner，BOSS 层跳过）；
 * · 击杀精英必定掉金币 15~300（上限随楼层）、50% 掉 1 卷轴 + 1 药水、20% 掉对应楼层武器；
 * · 武器 20% 概率附带 0~5 级强化（每 5 层一档，最高 +5）；精英卷轴池含升级卷轴，权重 0.5；
 * · 同时开启 ≥10 个挑战时，击杀精英在 5 回合内共恢复 10~50 生命（每 5 层一档）。
 * 试炼之地按等效主线深度计算。
 */
public class EliteHooks {

	/** Mob.die 统一挂点（ChallengeFloorHooks 分发）。 */
	public static void onMobDied( Mob dead ){
		if (dead == null || Dungeon.level == null || Dungeon.hero == null) return;
		if (!isElite( dead )) return;

		int depth = contentDepth();
		dropItem( new Gold( goldAmount( depth ) ), dead.pos );

		if (Random.Float() < 0.5f){
			dropItem( randomEliteScroll(), dead.pos );
			dropItem( Generator.random( Generator.Category.POTION ), dead.pos );
		}

		if (Random.Float() < 0.2f){
			MeleeWeapon w = Generator.randomTierWeapon( weaponTier( depth ) - 1 );
			if (Random.Float() < 0.2f){
				w.upgrade( Random.IntRange( 0, bonusLevelCap( depth ) ) );
			}
			dropItem( w, dead.pos );
		}

		if (Dungeon.hero.isAlive() && Challenges.activeChallenges() >= 10){
			int total = healTotal( depth );
			Buff.affect( Dungeon.hero, Healing.class ).setHeal( total, 0f, (total + 4) / 5 );
		}
	}

	/** 图鉴「稀有怪物」分类，含全部变种。 */
	private static boolean isElite( Mob mob ){
		return Bestiary.RARE.entities().contains( mob.getClass() );
	}

	/** 试炼之地 / 战火世界使用等效主线深度，其余用当前楼层。 */
	private static int contentDepth(){
		if (TrialMode.active){
			return TrialMode.contentDepth();
		}
		if (Dungeon.level instanceof WarSideLevel){
			return WarSideLevel.EFFECTIVE_DEPTH;
		}
		return Dungeon.depth;
	}

	/** 15 ~ 上限，上限从 1 层约 25 线性涨到 30 层 300。 */
	private static int goldAmount( int depth ){
		int max = 25 + Math.round( 275f * Math.max( 0, Math.min( 29, depth - 1 ) ) / 29f );
		return Random.IntRange( 15, Math.max( 15, max ) );
	}

	/** 按楼层对应的装备阶：1-4→1、5-9→2、10-14→3、15-19→4、20+→5。 */
	private static int weaponTier( int depth ){
		return Math.min( 5, depth / 5 + 1 );
	}

	/** 强化上限：每 5 层一档，最多 +5（第 1 档只有 +0）。 */
	private static int bonusLevelCap( int depth ){
		int stage = Math.max( 1, Math.min( 6, (depth - 1) / 5 + 1 ) );
		return Math.min( 5, stage - 1 );
	}

	/** 回血总量：10（第 1 档）~ 50（第 6 档）。 */
	private static int healTotal( int depth ){
		int stage = Math.max( 1, Math.min( 6, (depth - 1) / 5 + 1 ) );
		return 10 + (stage - 1) * 8;
	}

	/**
	 * 精英卷轴池：沿用原版卷轴权重，升级卷轴原本权重为 0，这里设为 0.5（额外降低 50%）。
	 * 只改局部副本，不动 Generator 的牌堆状态。
	 */
	private static Item randomEliteScroll(){
		if (Generator.Category.SCROLL.defaultProbs == null){
			return countUpgrade( Generator.random( Generator.Category.SCROLL ) );
		}
		float[] weights = Generator.Category.SCROLL.defaultProbs.clone();
		weights[0] = 0.5f;
		//2026-11-08 玩家口径：升级卷轴每只精英约 1.6%，且每局全局最多 2 张 —— 到上限后池里直接剔除
		if (Dungeon.eliteUpgradeScrollsDropped >= UPGRADE_SCROLL_CAP){
			weights[0] = 0f;
		}
		//2026-11-21 娱乐挑战「零分挑战」：升级卷轴只能由财富戒指产出，精英池一并剔除
		if (Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)){
			weights[0] = 0f;
		}
		//家园白名单：把未勾选的卷轴权重置 0
		HomeFilter.Snapshot filter = HomeFilter.forGeneration();
		boolean[] allowed = filter.allowedMask( Generator.Category.SCROLL );
		if (allowed != null){
			for (int i = 0; i < weights.length && i < allowed.length; i++){
				if (!allowed[i]) weights[i] = 0f;
			}
		}
		int idx = Random.chances( weights );
		if (idx < 0){
			//允许池被特殊权重全部清零：退回标准过滤抽法
			Class<?> cls = Generator.randomClassFiltered( Generator.Category.SCROLL );
			return countUpgrade( ((Item)Reflection.newInstance( cls )).random() );
		}
		return countUpgrade( ((Item)Reflection.newInstance( Generator.Category.SCROLL.classes[idx] )).random() );
	}

	/** 本局精英升级卷轴上限（2026-11-08 玩家口径：全局最多 2 张）。 */
	private static final int UPGRADE_SCROLL_CAP = 2;

	/** 掉了升级卷轴就记账（每局上限用）。 */
	private static Item countUpgrade( Item scroll ){
		if (scroll instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade){
			Dungeon.eliteUpgradeScrollsDropped++;
		}
		return scroll;
	}

	private static void dropItem( Item item, int pos ){
		Dungeon.level.drop( item, pos ).sprite.drop();
	}
}

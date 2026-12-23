/*
 * 虾哥地牢 - 无尽循环统一重置入口（2026-11-16）
 *
 * 背景：无尽循环把 Dungeon.depth 重置回 1，并重新生成全部楼层，但英雄身上的
 * “按楼层号记账”状态（每层一次 / 每层额度 / 每层冷却）仍指向旧循环的同一层号。
 * 第二循环重走该层时，这些机制会误判为“本层已用过”，表现为：
 *   - 回收锻炉进入新楼层不恢复充能、不升级；
 *   - 福星/黑暗收割/挺住/终极刷新/宠物饲料等每层额度不刷新；
 *   - 剑仙「变化之术」冷却按层号计算，循环后回到低层会永久冷却；
 *   - 超级饰品（烈火之心/不朽之心/黑暗护符/应急药瓶）每层一次的效果不再触发。
 *
 * 本类在每个无尽循环开始时统一清空这些“按层记账”，跨层累计值（福星总层数、
 * 黑暗收割总层数、挺住永久生命等）一律保留。
 *
 * 调用点：InterlevelScene.endlessLoop()，在 Dungeon.endlessLoops++ 之后、
 * 生成新第 1 层之前执行（此时英雄仍在，背包/装备可访问）。
 */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetFoodTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmMaxLifeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.DarkHarvestStacks;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarStacks;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.UltimateRefreshTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.RecycleForge;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EmergencyBottle;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperImmortalHeart;

public final class EndlessLoopReset {

	private EndlessLoopReset() {}

	/** 无尽循环开始：清空所有按楼层号记账的局内状态（幂等）。 */
	public static void onLoopStart( Hero hero ){

		//拆弹包“每层至多 1 个”的掉落标记：新循环重建地图后应重新允许掉落
		//（本局全局上限 defuseKitDropped 不重置）
		Dungeon.defuseKitFloorDropped = new boolean[64];

		if (hero == null) return;

		//--------- 英雄 buff：按层额度 / 每层一次 ----------
		LuckyStarStacks lucky = hero.buff( LuckyStarStacks.class );
		if (lucky != null) lucky.onEndlessLoop();

		DarkHarvestStacks harvest = hero.buff( DarkHarvestStacks.class );
		if (harvest != null) harvest.onEndlessLoop();

		SmMaxLifeTracker smLife = hero.buff( SmMaxLifeTracker.class );
		if (smLife != null) smLife.onEndlessLoop();

		UltimateRefreshTracker refresh = hero.buff( UltimateRefreshTracker.class );
		if (refresh != null) refresh.onEndlessLoop();

		PetFoodTracker petFood = hero.buff( PetFoodTracker.class );
		if (petFood != null) petFood.onEndlessLoop();

		//恶魔法师·邪恶碎片：按层上限记账（2026-11-18 改为按楼层键持久化）
		EvilMageFuncs.EvilShardTracker evilShard = hero.buff( EvilMageFuncs.EvilShardTracker.class );
		if (evilShard != null) evilShard.onEndlessLoop();

		SkeletonKey.KeyReplacementTracker keyTracker =
				hero.buff( SkeletonKey.KeyReplacementTracker.class );
		if (keyTracker != null) keyTracker.onEndlessLoop();

		//剑仙「变化之术」：冷却按 readyDepth 与当前层号比较，循环后层号回退会永久冷却。
		//新循环视为冷却结束（跨层冷却本来就是“按楼层推进”，循环重置是同一口径）。
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(
				hero, JianXianTalentFuncs.TransmuteCooldown.class );

		//--------- 英雄物品：每层一次 / 每层额度 ----------
		if (hero.belongings == null) return;
		for (Item item : hero.belongings){
			if (item instanceof RecycleForge){
				((RecycleForge) item).onEndlessLoop();
			} else if (item instanceof SuperFlameHeart){
				((SuperFlameHeart) item).onEndlessLoop();
			} else if (item instanceof SuperImmortalHeart){
				((SuperImmortalHeart) item).onEndlessLoop();
			} else if (item instanceof DarkAmulet){
				((DarkAmulet) item).onEndlessLoop();
			} else if (item instanceof EmergencyBottle){
				((EmergencyBottle) item).onEndlessLoop();
			}
		}
	}
}

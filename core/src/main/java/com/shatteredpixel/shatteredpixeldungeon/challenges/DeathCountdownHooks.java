package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 死亡倒计时挑战（玩家口径 2026-11-03 规则改版）：
 * · **每层倒计时独立**：状态随层存档（Level.deathCountdownTurns/Active/Cleared），
 *   进入楼层（新建/上下楼/读档）由 Dungeon.switchLevel → onLevelEntered 恢复本层进度，
 *   下楼不再重置、回上层也不再继承新层的计时（2026-11-03 修复刷奖励手法）；
 * · 每层首次进入（含 BOSS 层）施加基础倒计时：1 层 300 回合 → 20 层 150 回合线性递减，广袤层 +100；
 * · 击杀本层「初始怪物」每只延长 15 → 25 回合（随层数线性提升），播报剩余回合数；
 * · 原地跳过回合：仅 BOSS 层 +3 回合（普通层等待不再延长）；
 * · 倒计时归 0 → 每回合 2 次致命魔法伤害（魔法免疫可暂时抵消；玩家口径 2026-11-03）；
 * · 倒计时归 0 前击杀楼层所有初始怪（口径同暗星挑战：楼层生成期在场的 ENEMY 非建筑单位，
 *   实时按 ENEMY 过滤 —— 被转化成友方的不算阻挡；次级BOSS不打标、事件房怪物完全不计入，
 *   2026-11-04 玩家口径）→ 立即解除倒计时，并在玩家附近生成一个
 *   黑暗宝箱（复用黑暗护符的生成实现：随机物品 + 50% 金币 + 20% 概率怪物削弱记录）。
 *
 * 清怪判定在 Mob.die 挂点进行：刚死者仍在 level.mobs 中且 alive 尚未被置 false，
 * 因此必须排除刚死者（anyAliveExcluding），否则最后一只怪永远无法触发奖励。
 */
public class DeathCountdownHooks {

	/**
	 * 进入楼层统一入口（唯一调用点：Dungeon.switchLevel）：按该层独立状态恢复倒计时
	 * （首次进入初始化基础回合；返回旧层恢复剩余回合/结算期/已解除，2026-11-03 玩家口径）。
	 */
	public static void onLevelEntered( Level level ){
		//支线层豁免（2026-11-05 玩家口径）：宝库/挖矿/围攻等支线层不触发死亡倒计时——
		//不在支线层初始化/恢复倒计时，并卸下英雄身上的倒计时 Buff（支线内计时与结算伤害全部暂停）；
		//返回主线层（含战火支线）时由下方 syncOnEnter 按该层存档状态原样恢复。
		if (ChallengeFloorHooks.branchExemptFromStarAndCountdown( level )){
			//卸下英雄身上的倒计时 Buff（支线内计时与结算伤害全部暂停）；
			//主线层进度由 Buff 每回合 act() 实时回写本层状态，无需在此补写，
			//返回主线层（含战火支线）时由 syncOnEnter 按该层存档状态无缝恢复。
			Hero hero = Dungeon.hero;
			if (hero != null){
				DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
				//内部受控移除（2026-11-29：Buff.detach 已被覆写为拦截外部净化，支线暂停必须走 forceDetach）
				if (b != null) b.forceDetach();
			}
			return;
		}
		DeathCountdownBuff.syncOnEnter( level );
	}

	/** Mob.die() 调用：击杀敌人延长倒计时；初始怪全部被击杀时解除倒计时并生成黑暗宝箱。 */
	public static void onMobDeath( Mob dead ){
		if (!Dungeon.isChallenged( Challenges.DEATH_COUNTDOWN )) return;
		if (dead == null) return;

		//清怪判定先行：最后一只初始怪死亡 → 解除倒计时 + 黑暗宝箱（本次不再播延长，避免冗余）
		//（刚死者仍在 level.mobs 中且 alive 尚未被置 false，必须排除刚死者，否则最后一只永远无法触发）
		//事件房怪物完全不计入（2026-11-04 玩家口径）：既不算击杀延时，也不阻挡清层奖励
		//
		//2026-11-08 玩家口径（杀完 BOSS / 宠物杀最后一只，倒计时偶尔还在）：
		//· 真 BOSS 死亡即解除 —— BOSS 绝大多数在楼层打标之后才生成，本就不带初始怪标记，
		//  原判据「死者必须带标记」在 BOSS 层永远不成立，只能等它归零；
		//· 其余死亡不再要求死者带标记 —— 宠物/附加伤害杀掉的最后一只可能是后刷单位。
		//  只要本层事件房外再没有存活初始怪，就算清完。
		//次级BOSS（MINIBOSS，如宝库守卫/亡灵女王）和 BOSS 的镜像复制体不算真 BOSS。
		Level level = Dungeon.level;
		boolean realBoss = Char.hasProp( dead, Char.Property.BOSS )
				&& !Char.hasProp( dead, Char.Property.MINIBOSS )
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror( dead );
		if (level != null && !level.deathCountdownCleared
				&& (realBoss || !FloorInitialMark.anyAliveExcludingOutsideEventRooms( dead ))){
			DeathCountdownBuff.dispel();
			GLog.p( Messages.get( DeathCountdownHooks.class, "dispelled" ) );
			if (DarkAmulet.spawnDarkChest()){
				GLog.p( Messages.get( DeathCountdownHooks.class, "chest" ) );
			}
			//找不到空位时放弃生成（不崩溃、不补发），倒计时仍解除
			return;
		}

		//击杀延长倒计时：只有本层生成期在场的「初始怪物」才算，召唤物/后刷单位、事件房怪物不延长
		//（2026-11-03 / 2026-11-04 玩家口径）
		if (FloorInitialMark.isMarked( dead ) && !FloorInitialMark.inEventRoom( dead )){
			int add = DeathCountdownBuff.killExtendTurns();
			int left = DeathCountdownBuff.extendOnKill();
			if (left >= 0){
				GLog.p( Messages.get( DeathCountdownHooks.class, "extended", add, left ) );
			}
		}
	}

	/** 死亡原因标记类：排行榜显示 keys = challenges.darkcountdowncause.name / rankings_desc。 */
	public static class DarkCountdownCause {}
}

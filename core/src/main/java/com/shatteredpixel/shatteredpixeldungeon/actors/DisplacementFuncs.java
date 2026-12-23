/*
 * 统一位移技能拦截接口（2026-11-29 玩家口径）。
 *
 * 被缠绕/束地（Roots，即 Char.rooted=true）的怪物（含 BOSS）无法使用位移类技能。
 * 所有 BOSS/怪物的**自身位移**技能在位移发起/结算处调用 tryDisplace(this) 统一拦截。
 *
 * 【BOSS/怪物位移技能分类注册表】（self-displacement，均需接入 tryDisplace）：
 *  - SnowMountainBigfoot  冲撞（markCharge→resolveCharge 路径位移）、连跳（markLeap→resolveLeap）、
 *                         升空落点（resolveLanding）——缠绕时中止位移并清空相位状态
 *  - RZBBoss              崩山起跳落点（resolveMeteorLanding 的 jump+move）——缠绕时不起跳，原地结算落点伤害
 *  - PerfectMechaBoss     跳跃落点（move(landing,false)）——缠绕时跳过位移，效果原地结算
 *  - TimeLord             瞬移类技能（stepOffSolidCell 为离开非法格的兜底挪位，**不算**位移技能，不拦截）
 *  - Tengu                与分身换位（swap）——缠绕时换位失败，技能落空
 *  - JusticeWarrior       跳跃落点
 *  - JusticeDuelist       瞬移
 *  - DarkWarArmor         跳跃/落点位移
 *  - FlameSlime           跳跃
 *  - HeadCrab             跳跃
 *  - Turkey               瞬移
 *  （注：仅拦截**施法者自身**的位移；拉拽/投掷等移动目标的技能不在此列，被缠绕时仍可使用。）
 *
 * 追击/冲锋等逐格行走位移（move(step,true)）已由 Char.move 的 rooted 检查天然拦截，无需重复处理。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class DisplacementFuncs {

	/** 是否被缠绕/束地（无法使用位移技能）。 */
	public static boolean isBound( Char ch ) {
		return ch != null && (ch.rooted || ch.buff( Roots.class ) != null);
	}

	/**
	 * 位移技能统一入口：施法者被缠绕/束地时拦截本次位移。
	 * @return true = 已拦截（调用方应中止位移部分，按各自口径处理后续技能逻辑：
	 *         位移为前置的改原地结算；位移为本体的中止技能、清空相位状态、稍后重试）。
	 */
	public static boolean tryDisplace( Char mover ) {
		if (!isBound( mover )) return false;
		if (mover.sprite != null) {
			mover.sprite.showStatus( CharSprite.DEFAULT, Messages.get( DisplacementFuncs.class, "blocked" ) );
		}
		if (mover == Dungeon.hero) {
			GLog.w( Messages.get( DisplacementFuncs.class, "blocked_hero" ) );
		}
		return true;
	}
}

/*
 * 新手楼层怪物属性调整（2026-11-05）。
 *
 * 适用范围（必须全部满足，任一不满足则零影响）：
 *  - 新手玩家：MetaProgress.newbieProtectionActive()（前十局合资格结算）；
 *  - 普通主线或试炼（按等效楼层）；
 *  - 非独立玩法模式：观察者/地牢之弈/无尽模式；
 *  - 混沌地牢挑战开启时不生效（玩法模块隔离口径，2026-11-05 批准）。
 *
 * 层数调整明细（与 CONSENSUS 文档一致）：
 *  - 第 1~5 层：所有怪物命中值 -2；BOSS 最大攻击力 -3、生命值 -20%；
 *  - 第 6~9 / 11~14 层：所有怪物最大攻击力 ×0.8、命中值 -4、生命值 ×0.9；本层不生成精英怪；
 *  - 次级BOSS（MINIBOSS）：上述层数内一律按无挑战模式基准结算属性，再额外伤害/生命 ×0.7。
 *
 * 实现口径：
 *  - 生命值：Mob.onAdd 首次入库时一次性缩放 HT 并同步 HP（随存档持久化，读档不重算）；
 *  - 命中值：Char.hitRoll 统一减 newbieAccOffset（覆盖所有覆写 attackSkill 的子类）；
 *  - 伤害：Char.attack 与次级BOSS 直接伤害点统一经 adjustDamage（dmg × newbieDmgMul - newbieDmgFlat，保底 1）。
 */
package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

public class NewbieFloorAdjust {

	//==================== 生效判定 ====================

	/** 属性层总闸门 + 层数区间判定 */
	public static boolean active( int depth ){
		if (!MetaProgress.newbieProtectionActive()) return false;
		// active() 的 depth 参数已是等效深度；MobSpawner 在建池时已映射。
		//混沌地牢挑战：独立玩法模块，新手怪物调整不生效（2026-11-05 批准口径）
		if (Dungeon.isChallenged( Challenges.CHAOS_DUNGEON )) return false;
		return inBracket( depth );
	}

	/** 层数区间：1~5 / 6~9 / 11~14（第 10、15 层为 BOSS 层，不在调整范围） */
	public static boolean inBracket( int depth ){
		return (depth >= 1 && depth <= 5)
				|| (depth >= 6 && depth <= 9)
				|| (depth >= 11 && depth <= 14);
	}

	/** 本层是否禁止生成精英怪（6~9 / 11~14 层，主线和试炼新手期） */
	public static boolean eliteSpawnBlocked( int depth ){
		if (!active( depth )) return false;
		return (depth >= 6 && depth <= 9) || (depth >= 11 && depth <= 14);
	}

	/**
	 * 次级BOSS「无挑战模式基准」是否生效（引导/属性调整覆盖的全部层数）：
	 * 构造期与结算点的困难词条/更强BOSS 加成一律跳过。
	 */
	public static boolean miniBossBaseline(){
		return active( currentDepth() );
	}

	private static int currentDepth(){
		return TrialMode.active ? TrialMode.contentDepth() : Dungeon.depth;
	}

	public static boolean eliteSpawnBlocked(){
		return eliteSpawnBlocked(currentDepth());
	}

	//==================== 生命值缩放（Mob.onAdd 首次入库调用） ====================

	/**
	 * 首次入库一次性调整（与飞升挑战/无尽循环同一乘区块内调用，之后随存档持久化）：
	 * 仅敌方真实怪物生效；BOSS / 次级BOSS / 普通怪分别按 CONSENSUS 数值表处理。
	 */
	public static void applyOnFirstAdd( Mob m ){
		if (m == null) return;
		int depth = currentDepth();
		if (!active( depth )) return;
		if (m.alignment != Char.Alignment.ENEMY) return;
		if (Char.hasProp( m, Char.Property.BUILDING )) return;

		if (Char.hasProp( m, Char.Property.BOSS )){
			//BOSS（第 1~5 层）：最大攻击力 -3、生命值 -20%、命中值 -2
			m.newbieDmgFlat = 3;
			m.newbieAccOffset = 2;
			scaleHT( m, 0.8f );
		} else if (Char.hasProp( m, Char.Property.MINIBOSS )){
			//次级BOSS（全部调整层数）：无挑战基准 + 伤害/生命 -30%、命中值按层减
			m.newbieDmgMul = 0.7f;
			m.newbieAccOffset = depth <= 5 ? 2 : 4;
			scaleHT( m, 0.7f );
		} else if (depth <= 5){
			//第 1~5 层普通怪：仅命中值 -2
			m.newbieAccOffset = 2;
		} else {
			//第 6~9 / 11~14 层普通怪：最大攻击力 ×0.8、命中值 -4、生命值 ×0.9
			m.newbieDmgMul = 0.8f;
			m.newbieAccOffset = 4;
			scaleHT( m, 0.9f );
		}
	}

	/** HT 按比例缩放并同步 HP（保持受伤百分比；下限 1） */
	private static void scaleHT( Mob m, float mul ){
		if (m.HT <= 0) return;
		float percent = m.HP / (float) m.HT;
		m.HT = Math.max( 1, Math.round( m.HT * mul ) );
		m.HP = Math.max( 1, Math.min( m.HT, Math.round( m.HT * percent ) ) );
	}

	//==================== 伤害结算 ====================

	/**
	 * 出站伤害统一结算（普通攻击走 Char.attack；次级BOSS 直接伤害点单独调用）：
	 * dmg × newbieDmgMul - newbieDmgFlat，保底 1。
	 */
	public static float adjustDamage( Mob m, float dmg ){
		if (m == null || dmg <= 0) return dmg;
		if (m.newbieDmgMul == 1f && m.newbieDmgFlat == 0) return dmg;
		return Math.max( 1f, dmg * m.newbieDmgMul - m.newbieDmgFlat );
	}
}

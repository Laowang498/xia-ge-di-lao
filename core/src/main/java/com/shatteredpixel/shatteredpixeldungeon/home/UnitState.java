/*
 * 家园系统：单位行为状态枚举（2026-11-24 单位操作系统重构）。
 *
 * 所有家园单位（士兵、工人）的行为统一收敛到本枚举，
 * 行为对象通过 HomeBehavior 接口实现 enter/update/exit 生命周期；
 * 玩家指令（移动/打断）由 HomeUnitOps 统一分发。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public enum UnitState {

	/** 待机（原地站立）。 */
	IDLE,
	/** 游荡（兵营/圈舍附近随机走动）。 */
	WANDER,
	/** 移动（玩家指令或自动移动）。 */
	MOVE,
	/** 攻击（战斗中）。 */
	ATTACK,
	/** 猎杀牲畜（士兵）。 */
	HUNT,
	/** 携肉返程大本营（士兵）。 */
	RETURN_MEAT,
	/** 前往资源节点（工人）。 */
	GOTO_RESOURCE,
	/** 开采中（工人）。 */
	MINE,
	/** 满载返程（工人）。 */
	RETURN_CARGO,
	/** 卸货中（工人）。 */
	UNLOAD,
	/** 建造（预留，当前无单位建造玩法）。 */
	BUILD,
	/** 死亡（由场景层直接驱动死亡动画，不走行为对象）。 */
	DEATH
}

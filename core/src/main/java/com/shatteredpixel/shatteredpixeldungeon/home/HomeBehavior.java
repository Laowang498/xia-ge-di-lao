/*
 * 家园系统：单位行为接口（2026-11-24 单位操作系统重构）。
 *
 * 单位的每个行为状态实现本接口；行为切换（含玩家指令打断）统一走
 * 「旧行为 exit 清理 → 新行为 enter 初始化」的生命周期，
 * 保证打断时不残留目标点、计时器、攻击硬直等中间状态。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public interface HomeBehavior {

	/** 本行为对应的状态枚举。 */
	UnitState state();

	/** 进入行为：初始化目标、计时等字段。 */
	void enter();

	/** 每帧执行：完成位移、攻击、动画标记等逻辑。 */
	void update( float dt );

	/** 退出行为：清理目标、计时等字段（被玩家指令打断时同样调用）。 */
	void exit();
}

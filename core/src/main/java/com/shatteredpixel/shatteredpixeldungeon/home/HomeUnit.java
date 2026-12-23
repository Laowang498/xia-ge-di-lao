/*
 * 家园系统：可指挥单位接口（2026-11-24 单位操作系统重构）。
 *
 * HomeUnitOps 通过本接口调度单位，避免控制器依赖场景内部类；
 * 家园当前只有士兵实现该接口（工人/牲畜不开放玩家指挥）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public interface HomeUnit {

	/** 是否可被玩家选中（死亡单位不可选）。 */
	boolean selectable();

	/** 单位脚下中心的 x 世界坐标（框选命中与移动散布基准）。 */
	float centerX();

	/** 单位脚下中心的 y 世界坐标。 */
	float centerY();

	/**
	 * 下达移动指令：实现方必须立即打断当前行为
	 * （调用旧行为 exit 清理攻击硬直/猎杀目标等状态）后进入移动行为。
	 */
	void commandMove( float tx, float ty );

	/** 进入选中集合的回调（点亮选中环等）。 */
	void onSelected();

	/** 移出选中集合的回调（熄灭选中环等）。 */
	void onDeselected();
}

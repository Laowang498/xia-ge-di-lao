/*
 * 家园防御事件时间流速（2026-12-10 A4，同日用户决议 ×2→×3）。
 *
 * 防御事件中新增「按住三倍速」按钮：按住期间战斗与单位推进 ×3，松开恢复 ×1。
 * 纯规则，不依赖 libGDX，可无头验证；HomeScene.update() 按本规则换算 dt。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public final class HomeBattleSpeed {

	private HomeBattleSpeed(){}

	/** 正常速度 */
	public static final float NORMAL = 1f;
	/** 按住加速按钮时的速度 */
	public static final float FAST = 3f;

	/**
	 * @param held 是否正按住加速按钮
	 * @param battleActive 防御战是否进行中（平时按住不生效，避免影响家园生产节奏）
	 */
	public static float of( boolean held, boolean battleActive ){
		return held && battleActive ? FAST : NORMAL;
	}
}

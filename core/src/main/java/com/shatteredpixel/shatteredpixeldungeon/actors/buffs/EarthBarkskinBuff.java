/*
 * 元素之石·土元素「地缚根」护甲（用户设定 2026-10-17）：
 *  - 土元素「释放法术」时给英雄挂 1 层地缚根（复用原版 Barkskin 的护甲结算、图标与名称）；
 *  - 护甲等级 = (楼层 + 5) / 2（整数除法；描述只显示实际数值，不显示公式）；
 *  - **移动后立即失效**（原地不动才保留）——本类与原版地缚根的唯一差别。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.Bundle;

/**
 * 移动即失效的地缚根（元素之石·土元素专用）。
 * <p>
 * 继承 {@link Barkskin}：护甲仍走 `Char.drRoll` 里 `Barkskin.currentLevel(this)` 的通道
 * （受到攻击时随机 0~等级），图标/名称与地缚根完全一致；只把"按回合衰减"换成"按移动失效"：
 * 每回合比对目标所在格，一旦位置变化（含走出、被位移/传送/换位）立即卸除。
 */
public class EarthBarkskinBuff extends Barkskin {

	/** 上次记录的目标所在格（-1 = 尚未初始化）。 */
	private int lastPos = -1;

	/** 挂载（level = 护甲等级）。重复释放按地缚根口径取较高者（Barkskin.set 内部判定）。 */
	public static EarthBarkskinBuff grant( Char ch, int level ) {
		if (ch == null) return null;
		EarthBarkskinBuff b = Buff.affect( ch, EarthBarkskinBuff.class );
		b.set( level, 1 );
		b.lastPos = ch.pos;
		return b;
	}

	@Override
	public boolean act() {

		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}

		//移动即失效：位置与上次不同就卸下（不参与原版地缚根的"每 N 回合衰减 1 点"）
		if (lastPos != -1 && target.pos != lastPos) {
			detach();
			return true;
		}

		lastPos = target.pos;
		spend( TICK );
		return true;
	}

	/** 图标不随回合淡出（本 buff 无回合寿命，只有"移动即失效"）。 */
	@Override
	public float iconFadePercent() {
		return 0;
	}

	/** 描述只给实际数值与失效条件（硬编码中文，与元素之石同族文案口径一致，不经 Messages 故无缺文本风险）。 */
	@Override
	public String desc() {
		return "受到攻击时获得 0~" + level() + " 点护甲；\n移动后立即失效。";
	}

	private static final String LAST_POS = "last_pos";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LAST_POS, lastPos );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lastPos = bundle.getInt( LAST_POS );
	}
}

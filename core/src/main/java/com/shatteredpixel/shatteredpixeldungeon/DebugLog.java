/*
 * 检测口日志（2026-11-11）
 *
 * 仅调试版（DebugFlags.ACTIVE = true）输出，正常版零开销零输出。
 * 用途：AI 无法直接操作实机，用户在手机上执行操作后，
 * 通过 `adb logcat -s SPD_DEBUG` 拉取锚点轨迹远程排查。
 *
 * 埋点约定：只加一行调用，不改变任何业务逻辑；detail 携带关键状态数值。
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.Gdx;

public class DebugLog {

	/** logcat 过滤 tag（adb logcat -s SPD_DEBUG）。 */
	public static final String TAG = "SPD_DEBUG";

	/** 检测口锚点：仅调试版输出 logcat。 */
	public static void anchor( String where, String detail ){
		if (!DebugFlags.ACTIVE) return;
		String msg = where + " | " + (detail == null ? "" : detail);
		try {
			Gdx.app.log( TAG, msg );
		} catch (Throwable t){
			// Gdx 未初始化等极端场景静默降级，绝不因检测口影响游戏
		}
	}
}

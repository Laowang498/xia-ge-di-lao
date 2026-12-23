/*
 * 调试版开关（2026-11-11）
 *
 * 仅「调试版」构建（android 包名以 .debug 结尾，见 android/build.gradle 的 debugtools flavor）
 * 在启动时置为 true，正常版永远为 false。
 * 调试专属功能（界面跳转入口、检测口日志等）必须以此开关门禁，不得在正常版生效。
 */

package com.shatteredpixel.shatteredpixeldungeon;

public class DebugFlags {

	/** 调试版标记：由平台启动器（AndroidLauncher）按包名后缀判定后写入。 */
	public static boolean ACTIVE = false;
}

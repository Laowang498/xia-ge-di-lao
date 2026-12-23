/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.watabou.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.utils.Os;
import com.badlogic.gdx.utils.SharedLibraryLoader;
import com.watabou.noosa.Game;

//TODO migrate to platformSupport class
public class DeviceCompat {

	//return APi level on Android, major OS version on iOS, 0 on desktop
	public static int getPlatformVersion(){
		return Gdx.app.getVersion();
	}

	public static boolean isAndroid(){
		return SharedLibraryLoader.os == Os.Android;
	}

	public static boolean isiOS(){
		return SharedLibraryLoader.os == Os.IOS;
	}

	public static boolean isDesktop(){
		return SharedLibraryLoader.os == Os.Windows || SharedLibraryLoader.os == Os.MacOsX || SharedLibraryLoader.os == Os.Linux;
	}

	public static boolean hasHardKeyboard(){
		return Gdx.input.isPeripheralAvailable(Input.Peripheral.HardwareKeyboard);
	}
	
	public static boolean isDebug(){
		return Game.version.contains("INDEV");
	}
	
	// ── 日志直接落盘（玩家口径 2026-10-07）───────────────────────────────
	// 原来手机上靠 AndroidLauncher 起一个 logcat 子进程往文件写，玩家实测「只有崩溃才有日志」
	// —— 新安卓对 App 起 logcat 卡得很死，那条路整个不产出。这里不再依赖任何外部进程：
	// 谁调 log() 谁就直接追加写文件。GLog 和 AIDIAG 全都经过 log()，所以一整局都能回看。
	// 由 AndroidLauncher.setupExternalDebugLog() 在启动时 setLogSink() 打开；桌面端不设，零变化。
	private static java.io.Writer logSink = null;
	private static java.io.File logFile = null;
	private static java.io.File defaultLogFile = null;   //启动时那个全局日志文件（debug.log），会话日志结束后切回它
	private static long logBytes = 0;
	/** 单文件上限，到了就换一份（跨局追加，但不会无限长）。 */
	private static final long LOG_MAX_BYTES = 2 * 1024 * 1024;

	/** 导出日志的回调：Android 启动时接到 exportLogToDownloads()（2026-11-04 起只挂给
	 *  未捕获异常处理器——真崩溃进程将死时自动导出；卡死/自旋看门狗只落盘不导出，
	 *  避免玩家零操作时"下载"目录被自动生成的日志刷屏）。
	 *  返回 = 导出成功后的所见位置（"下载/xxx.log" 或绝对路径）；空串/null = 没写成，
	 *  调用方必须按返回值如实提示，不能再谎报"已导出到下载"。
	 *  （2026-11-09 玩家口径：普通模式等 10 秒点"导出日志"仍然没有文件 —— 原回调只回
	 *   true/false，玩家与排查都看不到真实落点；改为回传真实路径，并让 Android 端多级兜底。） */
	private static java.util.concurrent.Callable<String> logExporter = null;

	public static void setLogExporter( java.util.concurrent.Callable<String> exporter ){
		logExporter = exporter;
	}

	/** 交互式导出：Android 端弹出系统文件选择器（SAF），由玩家选择文件夹/文件名后写入 .txt。
	 *  桌面端/旧逻辑未挂时保持 null，调用方回退到 {@link #exportLog()} 的同步导出。 */
	private static Runnable logExportRequest = null;

	public static void setLogExportRequest( Runnable request ){
		logExportRequest = request;
	}

	public static boolean hasInteractiveLogExport(){
		return logExportRequest != null;
	}

	/** 触发系统文件选择器；返回 false 表示未挂交互式导出，调用方应走同步导出兜底。 */
	public static boolean requestLogExport(){
		Runnable r = logExportRequest;
		if (r == null) return false;
		try {
			r.run();
			return true;
		} catch (Throwable ignored) {
			return false;
		}
	}

	/** 是否支持导出日志：Android 启动时挂了导出回调；桌面端没有，游戏内导出按钮据此不显示。 */
	public static boolean hasLogExporter(){
		return logExporter != null;
	}

	/** 把当前日志复制一份到公共目录（手机"下载"），返回真实落点；失败返回空串。 */
	public static String exportLog(){
		java.util.concurrent.Callable<String> r = logExporter;
		if (r != null){
			try {
				String where = r.call();
				return where == null ? "" : where;
			} catch (Throwable ignored) {}
		}
		return "";
	}

	/** 立即把缓冲区刷到磁盘（导出前调用，确保复制到的是最新内容）。 */
	public static synchronized void flushLog(){
		try {
			if (logSink != null) logSink.flush();
		} catch (Throwable ignored) {}
	}

	/**
	 * 确保日志写入句柄存在（2026-11-09）。
	 * 启动时 setLogSink 若因目录/权限异常失败，整局日志会静默进黑洞，导出只能得到空壳；
	 * 导出按钮点击时先调本方法兜底重开一次默认日志（不切换文件，不影响观察者会话）。
	 * @return 当前是否有可写的日志句柄
	 */
	public static synchronized boolean ensureLogSink(){
		if (logSink != null) return true;
		if (defaultLogFile == null) return false;
		try {
			java.io.File dir = defaultLogFile.getParentFile();
			if (dir != null && !dir.exists()) dir.mkdirs();
			logFile = defaultLogFile;
			logSink = new java.io.BufferedWriter( new java.io.FileWriter( defaultLogFile, true ) );
			logBytes = defaultLogFile.length();
			return true;
		} catch (Throwable t) {
			logSink = null;
			return false;
		}
	}

	/** 当前日志文件的真实路径（桌面端/未开日志时为空串），导出失败时用来告诉玩家去哪找。 */
	public static String currentLogPath(){
		java.io.File f = currentLogFile();
		return f == null ? "" : f.getAbsolutePath();
	}

	/** 当前正在写的日志文件（观察者会话期间是那份会话日志，否则是全局 debug.log）。
	 *  2026-11-09：句柄异常未建立/会话文件已被清理时回退到启动时的默认日志文件，
	 *  避免导出拿到 null 或一个已被删除的路径。 */
	public static java.io.File currentLogFile(){
		if (logFile != null && logFile.isFile()) return logFile;
		if (defaultLogFile != null) return defaultLogFile;
		return logFile;
	}

	/** 打开日志文件（追加模式；超过上限先把旧内容改名成 .old 再重开）。传 null = 关掉。 */
	public static void setLogSink( java.io.File file ) {
		setLogSink( file, true );
	}

	private static void setLogSink( java.io.File file, boolean asDefault ) {
		closeLogSink();
		if (file == null) return;
		try {
			if (file.length() > LOG_MAX_BYTES) {
				java.io.File old = new java.io.File( file.getParentFile(), file.getName() + ".old" );
				if (old.exists()) old.delete();
				//2026-11-08 玩家口径（卡死后导出日志没内容）：换不动**绝不能直接 return** ——
				//那样 logFile/logSink 全留 null，之后整局日志进黑洞，导出只能是空壳。原地清空重开。
				if (!file.renameTo( old )) new java.io.FileWriter( file, false ).close();
			}
			logFile = file;
			logSink = new java.io.BufferedWriter( new java.io.FileWriter( file, true ) );
			logBytes = file.length();
			if (asDefault) defaultLogFile = file;
			log( "DeviceCompat", "===== 日志开始 " + new java.util.Date() + (asDefault ? "" : "（观察者会话）") + " =====" );
		} catch (Exception e) {
			logSink = null;
			//2026-11-09 玩家口径（普通模式导出日志仍然没有文件）：目录不存在/首次创建失败时
			//原先整局日志直接进黑洞（logFile 看似有值、文件却 0 字节），导出只能得到空壳。
			//这里补齐目录并重试一次，失败也保留 logFile 供导出时说明真实路径。
			try {
				java.io.File dir = file.getParentFile();
				if (dir != null && !dir.exists()) dir.mkdirs();
				logFile = file;
				logSink = new java.io.BufferedWriter( new java.io.FileWriter( file, true ) );
				logBytes = file.length();
				if (asDefault) defaultLogFile = file;
			} catch (Exception ignored) {}
		}
	}

	/**
	 * 观察者模式（玩家口径 2026-10-08）：开日志 → 在默认日志同目录下新建/切换到一份「本局专属」日志文件，
	 * 之后的每一行都实时写进它。返回该文件；桌面端（没设过 sink）返回 null，调用方自行忽略。
	 */
	public static java.io.File openSessionLog( String fileName ) {
		if (defaultLogFile == null || fileName == null || fileName.trim().isEmpty()) return null;
		try {
			java.io.File dir = defaultLogFile.getParentFile();
			if (dir == null) return null;
			java.io.File f = new java.io.File( dir, fileName );
			if (!f.exists() && !f.createNewFile()) return null;
			setLogSink( f, false );
			return f;
		} catch (Exception e) {
			return null;
		}
	}

	/** 关日志 → 切回启动时那个全局日志文件（debug.log）。桌面端无事发生。 */
	public static void closeSessionLog() {
		if (defaultLogFile != null) setLogSink( defaultLogFile, true );
	}

	/**
	 * 清理会话日志（玩家口径 2026-11-02）：删除日志目录下文件名以 prefix 开头的文件
	 * （含 2MB 轮转出的 .old），按最后修改时间只保留最新 keepNewest 份；<=0 表示全删。
	 *
	 * 当前正在写的会话日志若命中前缀，先切回默认日志再删 —— 否则 Android 上文件被 unlink 后
	 * 句柄还在写，日志进黑洞且空间不释放。返回实际删除的文件数；桌面端没设 sink 时返回 0。
	 */
	public static synchronized int deleteSessionLogs( String prefix, int keepNewest ) {
		if (defaultLogFile == null || prefix == null || prefix.isEmpty()) return 0;
		java.io.File dir = defaultLogFile.getParentFile();
		if (dir == null) return 0;
		java.io.File[] all = dir.listFiles();
		if (all == null) return 0;

		java.util.ArrayList<java.io.File> matched = new java.util.ArrayList<>();
		for (java.io.File f : all) {
			if (f.isFile() && f.getName().startsWith( prefix )) matched.add( f );
		}
		java.util.Collections.sort( matched, new java.util.Comparator<java.io.File>() {
			@Override
			public int compare( java.io.File a, java.io.File b ) {
				long d = b.lastModified() - a.lastModified();   //新 → 旧
				return d < 0 ? -1 : (d > 0 ? 1 : 0);
			}
		} );

		int keep = Math.max( 0, keepNewest );
		//当前会话日志若落在待删除区（或找不到），先切回默认关句柄；留在保留区的绝不能关。
		if (logFile != null && logFile != defaultLogFile && logFile.getName().startsWith( prefix )) {
			int idx = matched.indexOf( logFile );
			if (idx < 0 || idx >= keep) closeSessionLog();
		}

		int deleted = 0;
		for (int i = keep; i < matched.size(); i++) {
			if (matched.get( i ).delete()) deleted++;
		}
		return deleted;
	}

	public static void closeLogSink() {
		try {
			if (logSink != null) logSink.close();
		} catch (Exception ignored) {}
		logSink = null;
	}

	/** 异常便捷入口：消息 + 堆栈一起写进 logcat 和文件日志。
	 *  Gdx.app.error(tag, msg, t) 只进 logcat，导出的日志里一条都看不到。 */
	public static void log( String tag, String message, Throwable t ){
		java.io.StringWriter sw = new java.io.StringWriter();
		if (t != null) t.printStackTrace( new java.io.PrintWriter( sw ) );
		log( tag, message + "\n" + sw );
	}

	// synchronized：卡死报告是整块多行文本，必须和其它线程的日志行分开写，避免插进报告中间
	public static synchronized void log( String tag, String message ){
		//2026-11-08：Gdx.app 在启动早期/退出后可能为 null，logcat 那一路失败绝不能连累文件日志
		//（日志接口对调用方也必须永不抛异常：它跑在 actor 线程与崩溃路径上）
		try {
			if (Gdx.app != null) Gdx.app.log( tag, message );
		} catch (Throwable ignored) {}

		if (logSink != null) {
			try {
				String line = tag + ": " + message + "\n";
				logSink.write( line );
				logSink.flush();        //崩了也不丢最后几行：AI 一回合也就几行，flush 得起
				logBytes += line.getBytes( java.nio.charset.StandardCharsets.UTF_8 ).length;   //中文一行占 3 字节，按字符数算会晚轮转
				//轮转时把「是不是默认日志」原样传下去，否则轮转出的新文件头会被标成「观察者会话」
				if (logBytes > LOG_MAX_BYTES && logFile != null) setLogSink( logFile, logFile == defaultLogFile );
			} catch (Exception ignored) {}
		}
	}

	//some devices (macOS mainly) report virtual pixels to Shattered, but sometimes we want real pixel precision
	//this returns the number of real pixels per virtual pixel in the X dimension...
	public static float getRealPixelScaleX(){
		return (Gdx.graphics.getBackBufferWidth() / (float)Game.width );
	}

	//...and in the Y dimension
	public static float getRealPixelScaleY(){
		return (Gdx.graphics.getBackBufferHeight() / (float)Game.height );
	}

}

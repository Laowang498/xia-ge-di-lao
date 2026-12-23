/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 卡死/自旋检测的崩溃报告出口（2026-10-26）。
 *
 * 格式与 AndroidLauncher 的未捕获异常处理器一致（==== CRASH @ ... ====），
 * 区别是这里没有真异常，所以额外附上全部线程的堆栈。
 * 60 秒内只写一次：同一故障在 actor 线程/渲染线程反复命中时不刷屏。
 *
 * 【2026-11-04 玩家口径】不再自动 exportLog()：看门狗命中后引擎会自愈、游戏继续跑，
 * 每次命中都往"下载"目录落一份 debug_时间戳.log，玩家没点导出按钮却文件越来越多
 * （实测 25 分钟自动落了 10+ 份）。报告本来就经 DeviceCompat.log 实时落盘进当前日志
 * 文件（逐行 flush，杀进程也不丢），想导出用游戏内的"导出日志"按钮即可；
 * 真崩溃（未捕获异常、进程要死）的自动导出仍由 AndroidLauncher 的异常处理器负责。
 */

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.watabou.utils.DeviceCompat;

import java.util.Map;

public final class CrashDump {

	private static final long DEDUPE_MS = 60000L;
	private static long lastDump = 0L;

	private CrashDump() {}

	/**
	 * @param kind    检测类型（报告里用 detected: 标记，便于过滤）
	 * @param details 当时的现场：actor、time、now、英雄状态等
	 */
	public static void report( String kind, String details ){
		long now = System.currentTimeMillis();
		if (now - lastDump < DEDUPE_MS) return;
		lastDump = now;
		dump( kind, details );
	}

	/** 不走 60 秒去重：玩家手动点「导出日志」时先落一份现场，导出的文件必有内容。 */
	public static void force( String kind, String details ){
		lastDump = System.currentTimeMillis();
		dump( kind, details );
	}

	private static void dump( String kind, String details ){
		try {
			StringBuilder sb = new StringBuilder( 4096 );
			sb.append( "\n==== CRASH @ " ).append( new java.util.Date() )
					.append( " | thread: " ).append( Thread.currentThread().getName() )
					.append( " | detected: " ).append( kind ).append( " ====\n" );
			sb.append( details ).append( '\n' );
			sb.append( "---- all threads ----\n" );
			for (Map.Entry<Thread, StackTraceElement[]> e : Thread.getAllStackTraces().entrySet()){
				sb.append( '"' ).append( e.getKey().getName() ).append( "\" state=" )
						.append( e.getKey().getState() ).append( '\n' );
				for (StackTraceElement el : e.getValue()){
					sb.append( "\tat " ).append( el ).append( '\n' );
				}
			}
			DeviceCompat.log( "CRASH", sb.toString() );
			//2026-11-04：这里不再自动 exportLog()——看门狗自愈后游戏继续跑，自动导出会让
			//"下载"目录在玩家零操作的情况下不断多出 debug_时间戳.log。报告已实时落盘，
			//导出交给游戏内按钮（手动）或未捕获异常处理器（真崩溃）。
		} catch (Throwable ignored) {}
	}
}

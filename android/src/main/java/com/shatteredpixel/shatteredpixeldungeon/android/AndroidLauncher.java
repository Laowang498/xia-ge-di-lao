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

package com.shatteredpixel.shatteredpixeldungeon.android;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.ViewConfiguration;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.badlogic.gdx.backends.android.AndroidAudio;
import com.badlogic.gdx.backends.android.AsynchronousAndroidAudio;
import com.badlogic.gdx.graphics.g2d.freetype.FreeType;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.services.news.News;
import com.shatteredpixel.shatteredpixeldungeon.services.news.NewsImpl;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.UpdateImpl;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;

import java.io.File;

public class AndroidLauncher extends AndroidApplication {
	
	public static AndroidApplication instance;
	
	private static AndroidPlatformSupport support;
	
	@SuppressLint("SetTextI18n")
	@Override
	protected void onCreate (Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		//调试版开关（2026-11-11）：debugtools 变体包名以 .debug 结尾，
		//据此启用调试专属功能（界面跳转、检测口日志）；正常版保持 false。
		com.shatteredpixel.shatteredpixeldungeon.DebugFlags.ACTIVE =
				getPackageName().endsWith(".debug");

		//真机验收专用（仅调试版）：am start --ez jumpHome true 直接进入家园场景，
		//等价于桌面 -Djump.home，方便绕过安全锁屏后的正常开局流程做回归。
		if (com.shatteredpixel.shatteredpixeldungeon.DebugFlags.ACTIVE
				&& getIntent() != null && getIntent().getBooleanExtra("jumpHome", false)){
			System.setProperty("jump.home", "1");
		}
		//仅调试版：am start --ez jumpMine true 直接进入矿洞首层（家园已解锁时）。
		if (com.shatteredpixel.shatteredpixeldungeon.DebugFlags.ACTIVE
				&& getIntent() != null && getIntent().getBooleanExtra("jumpMine", false)){
			System.setProperty("jump.mine", "1");
		}

		setupExternalDebugLog();

		try {
			GdxNativesLoader.load();
			FreeType.initFreeType();
		} catch (Exception e){
			GdxNativesLoader.disableNativesLoading = true;
			AndroidMissingNativesHandler.error = e;
			Intent intent = new Intent(this, AndroidMissingNativesHandler.class);
			startActivity(intent);
			finish();
			//let initialization continue for a moment so that we can set up things libGDX expects to be set up
		}

		//there are some things we only need to set up on first launch
		if (instance == null) {

			instance = this;

			try {
				Game.version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
			} catch (PackageManager.NameNotFoundException e) {
				Game.version = "???";
			}
			try {
				Game.versionCode = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
			} catch (PackageManager.NameNotFoundException e) {
				Game.versionCode = 0;
			}

			//2026-11-08 玩家口径（日志查漏补缺）：开局打一行设备/版本指纹——
			//玩家发回来的日志原先连版本号、机型、分辨率都没有，出问题先得猜环境。
			try {
				android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
				com.watabou.utils.DeviceCompat.log("Device",
						"app v" + Game.version + "(" + Game.versionCode + ")"
								+ " | Android " + Build.VERSION.RELEASE + " API" + Build.VERSION.SDK_INT
								+ " | " + Build.MANUFACTURER + " " + Build.MODEL
								+ " | screen " + dm.widthPixels + "x" + dm.heightPixels + " @" + dm.density
								+ " | locale " + java.util.Locale.getDefault()
								+ " | abi " + (Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?"));
			} catch (Throwable ignored) {}

			Gdx.app = this;

			//we want to try and ID if we were installed by a 3rd party appstore.
			// If so we vary update and news checking a bit.
			String installer;
			try {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R){
					installer = getPackageManager().getInstallSourceInfo(getPackageName()).getInstallingPackageName();
				} else {
					installer = getPackageManager().getInstallerPackageName(getPackageName());
				}
				if (installer == null) installer = "???";
			} catch (Exception e) {
				installer = "???";
			}

			//if we were installed by a known 3rd party appstore that auto-updates, disable update checking
			if (UpdateImpl.supportsUpdates()
					&& !installer.contains("fdroid") && !installer.contains("com.looker.droidify") && !installer.contains("com.uptodown")) {
				Updates.service = UpdateImpl.getUpdateService();
			}

			//F-Droid specifically considers auto news checking to be an 'anti-feature', so default it to false
			if (NewsImpl.supportsNews()) {
				if (installer.contains("fdroid") || installer.contains("com.looker.droidify")){
					SPDSettings.newsDefault = false;
				}
				News.service = NewsImpl.getNewsService();
			}

			FileUtils.setDefaultFileProperties(Files.FileType.Local, "");

			// grab preferences directly using our instance first
			// so that we don't need to rely on Gdx.app, which isn't initialized yet.
			// Note that we use a different prefs name on android for legacy purposes,
			// this is the default prefs filename given to an android app (.xml is automatically added to it)
			SPDSettings.set(instance.getPreferences("ShatteredPixelDungeon"));

		} else {
			instance = this;
		}

		//Shattered still overrides the back gesture behaviour, but we need to do it in a new way
		// (API added in Android 13, functionality enforced in Android 16)
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			//we post this to a runnable so that it's delayed and overrides
			// default GDX back handling, which only sends a key down event
			runnables.add(new Runnable() {
				@Override
				public void run() {
					getOnBackInvokedDispatcher().registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, new OnBackInvokedCallback() {
						@Override
						public void onBackInvoked() {
							KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.BACK, true));
							KeyEvent.addKeyEvent(new KeyEvent(Input.Keys.BACK, false));
						}
					});
				}
			});
		}

		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
		config.depth = 0;

		//we manage this ourselves
		config.useImmersiveMode = false;
		
		config.useCompass = false;
		config.useAccelerometer = false;
		
		if (support == null) support = new AndroidPlatformSupport();
		else                 support.reloadGenerators();
		
		support.updateSystemUI();

		Button.longClick = ViewConfiguration.getLongPressTimeout()/1000f;
		
		initialize(new ShatteredPixelDungeon(support), config);
		
	}

	//将手机运行日志外置写入 <外部存储>/logs/debug.log（首次运行自动创建文件夹），
	//捕获本应用全部日志与崩溃堆栈，便于排查问题。
	private void setupExternalDebugLog(){
		try {
			File extDir = getExternalFilesDir(null);
			if (extDir == null) return;
			final File logDir = new File(extDir, "logs");
			logDir.mkdirs();
			final File logFile = new File(logDir, "debug.log");
			try {
				if (!logFile.exists()) logFile.createNewFile();
			} catch (Exception ignored) {}

			//直接落盘（玩家口径 2026-10-07）：原来这里起一个 logcat 子进程往文件写，玩家实测
			//「只有崩溃才有日志」—— 新安卓对 App 起 logcat 限制很死，那条路整个不产出。
			//现在改成让游戏自己的唯一日志出口 DeviceCompat.log() 直接追加写文件（GLog + AIDIAG
			//全都经过它），不依赖任何外部进程。也不再每次启动删文件：跨局追加、到 2MB 自动换一份
			//（在 DeviceCompat.setLogSink 里轮转），忘了导出也不会丢。
			com.watabou.utils.DeviceCompat.setLogSink(logFile);
			//导出回调（2026-11-04 口径收紧）：只有**真崩溃**（未捕获异常、进程即将死亡）才自动
			//复制到手机"下载"目录——那时玩家没机会再点按钮。卡死/自旋看门狗（CrashDump）已改为
			//只落盘不导出：它命中后引擎自愈、游戏继续跑，自动导出会在玩家零操作时往"下载"
			//目录不断落 debug_时间戳.log（实测 25 分钟 10+ 份）；报告本来就在日志文件里，
			//想导出用游戏内的"导出日志"按钮。
			//必须导当前正在写的文件：观察者会话期间日志在会话文件里，导出全局 debug.log 会得到一份"没有日志"的空壳。
			//2026-11-09 玩家口径（普通模式等 10 秒点"导出日志"仍然没有文件）：回调改为返回真实落点，
			//并让 exportLogToDownloads 走 MediaStore → 公共下载目录 → 应用外部目录 三级兜底；
			//导出前先 flush / 必要时重开日志句柄，保证复制到的是"有内容的最新日志"。
			com.watabou.utils.DeviceCompat.setLogExporter(new java.util.concurrent.Callable<String>() {
				@Override
				public String call() {
					com.watabou.utils.DeviceCompat.ensureLogSink();
					com.watabou.utils.DeviceCompat.flushLog();
					File cur = com.watabou.utils.DeviceCompat.currentLogFile();
					String where = exportLogToDownloads(cur != null ? cur : logFile);
					if (where == null){
						//2026-11-11：同步导出三级兜底全失败时，把诊断摘要复制到剪贴板——
						//Android 11+ 文件管理器进不去 Android/data，剪贴板是玩家唯一能拿到日志路径的通道。
						copyDiagToClipboard(cur != null ? cur : logFile, "同步导出(MediaStore/下载目录/应用目录)全部失败");
						toast("导出失败，诊断已复制到剪贴板，可在任意输入框粘贴发给开发者");
					}
					return where;
				}
			});

			//2026-11-10 玩家口径（手机 10 秒后点"导出日志"仍然找不到 txt）：
			//手动导出改为系统文件选择器（SAF）：玩家自己选文件夹/文件名，应用直接写入 .txt。
			//SAF 不需要存储权限，也不受 Android 11+ 分区存储限制；旧 MediaStore 同步导出
			//在部分 ROM 上静默失败，保留给崩溃自动导出与 SAF 失败时兜底。
			com.watabou.utils.DeviceCompat.setLogExportRequest(new Runnable() {
				@Override
				public void run() {
					if (support == null){
						//2026-11-11：这里原先静默 return——是整条导出链上唯一"点了没有任何反馈"的分支，
						//必须留痕，否则"点击无反应"时无法区分是没走到这里还是别处断了。
						com.watabou.utils.DeviceCompat.log("Export", "SAF skipped: support is null");
						return;
					}
					com.watabou.utils.DeviceCompat.ensureLogSink();
					com.watabou.utils.DeviceCompat.flushLog();
					File cur = com.watabou.utils.DeviceCompat.currentLogFile();
					final File src = cur != null ? cur : logFile;
					runOnUiThread(new Runnable() {
						@Override
						public void run() {
							try {
								//诊断留痕：确认 UI 线程真的跑到了这里（否则是渲染线程→UI线程的投递断了）
								com.watabou.utils.DeviceCompat.log("Export",
										"SAF UI reached log=" + src.getAbsolutePath() + " size=" + src.length());
								final byte[] data = readAllBytes(src);
								if (data.length == 0) throw new java.io.IOException("log empty");
								com.watabou.utils.DeviceCompat.log("Export", "SAF data ready bytes=" + data.length);
								final String name = "虾哥地牢日志_"
										+ new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date())
										+ ".txt";
								support.exportLogData(name, data, new com.watabou.utils.PlatformSupport.MetaTransferCallback() {
									@Override
									protected void onExported(String location) {
										com.watabou.utils.DeviceCompat.log("Export", "SAF export ok " + name);
										toast("日志已导出到你选择的文件夹：" + name);
									}

									@Override
									protected void onImported(byte[] imported) {
										//导出流程不会走到这
									}

									@Override
									protected void onCancelled() {
										com.watabou.utils.DeviceCompat.log("Export", "SAF export cancelled");
										toast("已取消导出");
									}

									@Override
									protected void onFailed() {
										com.watabou.utils.DeviceCompat.log("Export", "SAF export failed, fallback");
										String where = exportLogToDownloads(src);
										if (where != null){
											toast("导出失败，已改存到：" + where);
										} else {
											//2026-11-11：SAF 与三级兜底全失败，诊断摘要进剪贴板
											copyDiagToClipboard(src, "SAF 保存失败，同步兜底也全部失败");
											toast("导出失败，诊断已复制到剪贴板，可在任意输入框粘贴发给开发者");
										}
									}
								});
							} catch (Throwable t) {
								com.watabou.utils.DeviceCompat.log("Export", "SAF export prep failed: " + t);
								String where = exportLogToDownloads(src);
								if (where != null){
									toast("导出失败，已改存到：" + where);
								} else {
									//2026-11-11：SAF 准备阶段（读日志/起弹窗前）就异常且兜底失败，诊断进剪贴板
									copyDiagToClipboard(src, "SAF 准备异常: " + t);
									toast("导出失败，诊断已复制到剪贴板，可在任意输入框粘贴发给开发者");
								}
							}
						}
					});
				}
			});

			//JVM 级未捕获异常处理器：游戏崩溃时必定把崩溃堆栈写入日志，
			//并复制一份到公共"下载"目录，随后弹窗提示玩家日志位置
			Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
				@Override
				public void uncaughtException(Thread thread, Throwable throwable) {
					try {
						//写崩溃堆栈：写到"当前正在写的日志"（观察者会话期间是会话日志），
						//否则堆栈进了全局 debug.log、导出的却是会话日志，玩家又看到一份没有日志的文件
						File crashFile = com.watabou.utils.DeviceCompat.currentLogFile();
						if (crashFile == null) crashFile = logFile;
						java.io.FileOutputStream fos = new java.io.FileOutputStream(crashFile, true);
						java.io.PrintWriter pw = new java.io.PrintWriter(fos);
						pw.println("\n==== CRASH @ " + new java.util.Date() +
								" | thread: " + thread.getName() + " ====");
						throwable.printStackTrace(pw);
						pw.flush(); pw.close();

						//复制一份到公共"下载"目录（Android 10+ 文件管理器可见）
						final String exported = exportLogToDownloads(crashFile);

						//主线程弹 Toast 告知玩家**确实存在**的那个位置（别再拿写死的老包名/下载目录骗人）
						//2026-11-09：exportLogToDownloads 现在回传完整落点（下载/绝对路径），直接展示。
						final String where = exported != null
								? exported
								: crashFile.getAbsolutePath();
						//2026-11-20：崩溃后自动跳转到日志所在目录（尽力而为；跳转失败时 Toast 路径仍是提示）
						final File jumpDir = lastExportDir != null ? lastExportDir : crashFile.getParentFile();
						new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
							@Override
							public void run() {
								try {
									openLogDirectory(jumpDir);
								} catch (Throwable ignored) {}
								try {
									android.widget.Toast.makeText(AndroidLauncher.this,
											"游戏崩溃了！\n日志已保存到：\n" + where,
											android.widget.Toast.LENGTH_LONG).show();
								} catch (Exception ignored) {}
								//给 Toast 足够显示时间后再关闭进程
								new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
									@Override
									public void run() {
										android.os.Process.killProcess(android.os.Process.myPid());
									}
								}, 4000);
							}
						});
					} catch (Exception ignored) {
						android.os.Process.killProcess(android.os.Process.myPid());
					}
				}
			});
		} catch (Exception ignored) {}
	}

	//把日志文件写入公共"下载"目录，便于玩家直接在文件管理器里找到。
	//成功返回真实落点（"手机"下载"文件夹/debug_xxx.log" 或绝对路径），失败返回 null ——
	//调用方必须按返回值如实提示，不能再像以前那样：API<29 直接 return、写入异常也吞掉，
	//Toast/GLog 却照样说"已保存到下载"。
	//2026-11-09 玩家口径（普通模式等 10 秒点"导出日志"仍然没有文件）：单走 MediaStore 在部分
	//ROM/版本上会静默失败，这里改为三级兜底：MediaStore → 公共下载目录直写 → 应用外部目录。
	//2026-11-20：最近一次导出的日志实际所在目录（崩溃后自动跳转用）；导出失败/未导出时为 null
	private File lastExportDir;

	private String exportLogToDownloads(File logFile){
		if (logFile == null) return null;
		lastExportDir = null;
		com.watabou.utils.DeviceCompat.flushLog();

		//2026-11-08 玩家口径（日志查漏补缺）：刚轮转过（当前文件被换新）的那一瞬间导出，会得到一份 0 字节的壳；
		//此时回退到上一份 .old，玩家才拿得到真正的日志。
		if (!logFile.isFile() || logFile.length() == 0) {
			File oldLog = new File(logFile.getParentFile(), logFile.getName() + ".old");
			if (oldLog.isFile() && oldLog.length() > 0) logFile = oldLog;
		}
		//启动早期/轮转失败时句柄可能是空的：重开一次再刷盘，尽量让导出物有内容
		if (!logFile.isFile() || logFile.length() == 0) {
			com.watabou.utils.DeviceCompat.ensureLogSink();
			com.watabou.utils.DeviceCompat.flushLog();
		}
		if (!logFile.isFile() || logFile.length() == 0) return null;

		final String name = "debug_"
				+ new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date())
				+ ".log";

		//① Android 10+：MediaStore。主卷与旧版 external collection 都试一遍
		if (android.os.Build.VERSION.SDK_INT >= 29) {
			if (exportViaMediaStore(logFile, name,
					android.provider.MediaStore.Downloads.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY))
					!= null){
				lastExportDir = android.os.Environment.getExternalStoragePublicDirectory(
						android.os.Environment.DIRECTORY_DOWNLOADS);
				return "手机\"下载\"文件夹/" + name;
			}
			if (exportViaMediaStore(logFile, name, android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI) != null){
				lastExportDir = android.os.Environment.getExternalStoragePublicDirectory(
						android.os.Environment.DIRECTORY_DOWNLOADS);
				return "手机\"下载\"文件夹/" + name;
			}
		}

		//② 直接写公共下载目录（Android 9 及以下，或部分允许旧版存储路径的 ROM）
		try {
			File dir = android.os.Environment.getExternalStoragePublicDirectory(
					android.os.Environment.DIRECTORY_DOWNLOADS);
			if (dir != null) {
				if (!dir.exists()) dir.mkdirs();
				File dest = new File(dir, name);
				if (copyFile(logFile, dest) && dest.length() > 0) {
					lastExportDir = dir;
					return dest.getAbsolutePath();
				}
			}
		} catch (Throwable ignored) {}

		//③ 最后兜底：应用外部私有目录（文件管理器可直接打开 Android/data/<包名>/files/export/）
		try {
			File dir = new File(getExternalFilesDir(null), "export");
			if (!dir.exists()) dir.mkdirs();
			File dest = new File(dir, name);
			if (copyFile(logFile, dest) && dest.length() > 0) {
				lastExportDir = dir;
				return dest.getAbsolutePath();
			}
		} catch (Throwable ignored) {}

		return null;
	}

	//2026-11-20：崩溃后自动拉起文件管理器并定位到日志所在目录（尽力而为）。
	//尝试顺序：① DocumentsUI 目录 URI（系统自带"文件"）；② resource/folder 通用目录 Intent（第三方文件管理器）。
	//两路都失败就静默放弃——此时 Toast 里的路径文字仍是玩家唯一提示，不能因为跳转失败再叠一层报错。
	private void openLogDirectory(File dir){
		if (dir == null) return;
		try {
			//① 系统文件管理器（DocumentsUI）：把目录转成 externalstorage 的 document URI 直接定位
			String docId = toExternalStorageDocId(dir);
			if (docId != null) {
				try {
					android.net.Uri uri = android.provider.DocumentsContract.buildDocumentUri(
							"com.android.externalstorage.documents", docId);
					Intent i = new Intent(Intent.ACTION_VIEW);
					i.setDataAndType(uri, "vnd.android.document/directory");
					i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
					startActivity(i);
					com.watabou.utils.DeviceCompat.log("Crash", "log dir jump via documentsui: " + docId);
					return;
				} catch (Throwable t) {
					com.watabou.utils.DeviceCompat.log("Crash", "documentsui jump failed: " + t);
				}
			}
			//② 第三方文件管理器的通用目录协议（多数管理器支持 resource/folder + file:// URI）
			try {
				Intent i = new Intent(Intent.ACTION_VIEW);
				i.setDataAndType(android.net.Uri.fromFile(dir), "resource/folder");
				i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
				startActivity(i);
				com.watabou.utils.DeviceCompat.log("Crash", "log dir jump via resource/folder: " + dir);
				return;
			} catch (Throwable t) {
				com.watabou.utils.DeviceCompat.log("Crash", "resource/folder jump failed: " + t);
			}
		} catch (Throwable ignored) {}
	}

	/** 把 /storage/emulated/0/xxx 转成 DocumentsUI 的 document id（primary:xxx）；不在主存储下返回 null。 */
	private static String toExternalStorageDocId(File dir){
		try {
			String root = android.os.Environment.getExternalStorageDirectory().getAbsolutePath();
			String path = dir.getCanonicalPath();
			if (!path.startsWith(root)) return null;
			String rel = path.substring(root.length());
			if (rel.startsWith("/")) rel = rel.substring(1);
			if (rel.length() == 0) return "primary:";
			return "primary:" + rel;
		} catch (Throwable t){
			return null;
		}
	}

	/** MediaStore 写入一份日志；成功返回文件名，失败清理半成品返回 null。 */
	private String exportViaMediaStore(File logFile, String name, android.net.Uri collection){
		if (collection == null) return null;
		android.net.Uri uri = null;
		java.io.OutputStream os = null;
		try {
			android.content.ContentValues values = new android.content.ContentValues();
			values.put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name);
			values.put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/plain");
			//有的 ROM 要求 RELATIVE_PATH 带结尾斜杠，否则 insert 返回 null
			values.put(android.provider.MediaStore.Downloads.RELATIVE_PATH,
					android.os.Environment.DIRECTORY_DOWNLOADS + "/");
			values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1);
			uri = getContentResolver().insert(collection, values);
			if (uri == null) return null;
			os = getContentResolver().openOutputStream(uri);
			if (os == null || copyFile(logFile, os) <= 0) {
				throw new java.io.IOException("media store stream unavailable");
			}
			os.flush();
			//清掉 pending，别的文件管理器才能看到
			android.content.ContentValues done = new android.content.ContentValues();
			done.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0);
			getContentResolver().update(uri, done, null, null);
			return name;
		} catch (Throwable ignored) {
			//写失败就别在下载目录留半个空文件，玩家会以为日志没生成
			if (uri != null) {
				try { getContentResolver().delete(uri, null, null); } catch (Throwable ignored2) {}
			}
			return null;
		} finally {
			try { if (os != null) os.close(); } catch (Throwable ignored) {}
		}
	}

	/** 一次性读入日志文件（导出前已 flush，大小上限 2MB 左右）。 */
	private static byte[] readAllBytes(File f) throws java.io.IOException {
		java.io.FileInputStream fis = new java.io.FileInputStream(f);
		try {
			java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream(
					(int)Math.max(1024, Math.min(f.length(), 4 * 1024 * 1024)));
			byte[] buf = new byte[64 * 1024];
			int r;
			while ((r = fis.read(buf)) > 0) bos.write(buf, 0, r);
			return bos.toByteArray();
		} finally {
			try { fis.close(); } catch (Throwable ignored) {}
		}
	}

	/** 主线程 Toast；在渲染线程回调里调用也安全。 */
	private void toast(final String msg){
		new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
			@Override
			public void run() {
				try {
					android.widget.Toast.makeText(AndroidLauncher.this, msg, android.widget.Toast.LENGTH_LONG).show();
				} catch (Throwable ignored) {}
			}
		});
	}

	/** 把导出诊断摘要复制到系统剪贴板（投递到主线程执行，渲染线程回调里调用也安全）。
	 *  背景：Android 11+ 自带文件管理器进不去 Android/data，玩家拿不到 logs/debug.log；
	 *  导出功能一旦坏了，剪贴板是唯一能把"日志在哪/多大/卡在哪级"带出来的通道。 */
	private void copyDiagToClipboard(final File logFile, final String note){
		final String summary = "导出诊断 SDK=" + android.os.Build.VERSION.SDK_INT
				+ " 日志=" + (logFile != null ? logFile.getAbsolutePath() : "null")
				+ " 大小=" + (logFile != null && logFile.isFile() ? logFile.length() : -1)
				+ " 备注=" + note;
		new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
			@Override
			public void run() {
				try {
					android.content.ClipboardManager cm =
							(android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
					if (cm != null){
						cm.setPrimaryClip(android.content.ClipData.newPlainText("logdiag", summary));
					}
				} catch (Throwable ignored) {}
			}
		});
		com.watabou.utils.DeviceCompat.log("Export", "diag copied: " + summary);
	}

	/** 复制日志到输出流；返回实际写入字节数。 */
	private static long copyFile(File src, java.io.OutputStream os) throws java.io.IOException {
		java.io.FileInputStream fis = null;
		try {
			fis = new java.io.FileInputStream(src);
			byte[] buf = new byte[64 * 1024];
			long total = 0;
			int r;
			while ((r = fis.read(buf)) > 0){
				os.write(buf, 0, r);
				total += r;
			}
			return total;
		} finally {
			try { if (fis != null) fis.close(); } catch (Throwable ignored) {}
		}
	}

	/** 复制日志到文件；成功返回 true。 */
	private static boolean copyFile(File src, File dest){
		java.io.FileOutputStream fos = null;
		try {
			fos = new java.io.FileOutputStream(dest, false);
			return copyFile(src, fos) > 0;
		} catch (Throwable t) {
			return false;
		} finally {
			try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
		}
	}

	@Override
	public AndroidAudio createAudio(Context context, AndroidApplicationConfiguration config) {
		return new AsynchronousAndroidAudio(context, config);
	}

	@Override
	protected void onResume() {
		//prevents weird rare cases where the app is running twice
		if (instance != this){
			finishAndRemoveTask();
		}
		super.onResume();
	}

	@SuppressLint("GestureBackNavigation")
	@Override
	public void onBackPressed() {
		//do nothing, game should catch all back presses
	}

	//局外数据导出/导入：SAF 对话框的结果转交平台层处理
	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (support != null) {
			support.onActivityResult(requestCode, resultCode, data);
		}
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		com.shatteredpixel.shatteredpixeldungeon.items.recycling.EquipmentRecycling.onWindowFocusChanged(hasFocus);
		super.onWindowFocusChanged(hasFocus);
		support.updateSystemUI();
	}
	
	@Override
	public void onMultiWindowModeChanged(boolean isInMultiWindowMode) {
		super.onMultiWindowModeChanged(isInMultiWindowMode);
		support.updateSystemUI();
	}
}

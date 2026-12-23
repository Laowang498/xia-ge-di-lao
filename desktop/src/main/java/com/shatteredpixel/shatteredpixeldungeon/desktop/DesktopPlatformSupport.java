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

package com.shatteredpixel.shatteredpixeldungeon.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Os;
import com.badlogic.gdx.utils.SharedLibraryLoader;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.Point;

import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DesktopPlatformSupport extends PlatformSupport {

	//we recall previous window sizes as a workaround to not save maximized size to settings
	//have to do this as updateDisplaySize is called before maximized is set =S
	protected static Point[] previousSizes = null;

	@Override
	public boolean isDesktop() {
		return true;
	}

	@Override
	public void updateDisplaySize() {
		if (previousSizes == null){
			previousSizes = new Point[2];
			previousSizes[1] = SPDSettings.windowResolution();
		} else {
			previousSizes[1] = previousSizes[0];
		}
		previousSizes[0] = new Point(Game.width, Game.height);
		if (!SPDSettings.fullscreen()) {
			SPDSettings.windowResolution( previousSizes[0] );
		}
	}

	private static boolean first = true;

	@Override
	public void updateSystemUI() {
		Gdx.app.postRunnable( new Runnable() {
			@Override
			public void run () {
				//-Dhome.orientation 调试时强制窗口化，否则「全屏」设置会把 720x900 竖屏测试窗吃掉
				if (SPDSettings.fullscreen() && System.getProperty( "home.orientation" ) == null){
					int monitorNum = 0;
					if (!first){
						Graphics.Monitor[] monitors = Gdx.graphics.getMonitors();
						for (int i = 0; i < monitors.length; i++){
							if (((Lwjgl3Graphics.Lwjgl3Monitor)Gdx.graphics.getMonitor()).getMonitorHandle()
									== ((Lwjgl3Graphics.Lwjgl3Monitor)monitors[i]).getMonitorHandle()) {
								monitorNum = i;
							}
						}
					} else {
						monitorNum = SPDSettings.fulLScreenMonitor();
					}

					Graphics.Monitor[] monitors = Gdx.graphics.getMonitors();
					if (monitors.length <= monitorNum) {
						monitorNum = 0;
					}
					Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode(monitors[monitorNum]));
					SPDSettings.fulLScreenMonitor(monitorNum);
				} else {
					Point p = SPDSettings.windowResolution();
					String dbgOri = System.getProperty( "home.orientation", "" );
					if ("portrait".equalsIgnoreCase( dbgOri )) p = new Point( 720, 900 );
					else if ("landscape".equalsIgnoreCase( dbgOri )) p = new Point( 1280, 720 );
					Gdx.graphics.setWindowedMode( p.x, p.y );
				}
				first = false;
			}
		} );
	}
	
	@Override
	public boolean connectedToUnmeteredNetwork() {
		return true; //no easy way to check this in desktop, just assume user doesn't care
	}

	@Override
	public boolean supportsVibration() {
		//only supports vibration via controller
		return ControllerHandler.vibrationSupported();
	}

	/* 系统文本输入框（输入法支持） */

	//Windows / Linux 用 AWT 弹原生输入框；macOS 的 AWT 与 LWJGL 争主线程，风险大，不启用。
	@Override
	public boolean supportsSystemTextInput() {
		return SharedLibraryLoader.os == Os.Windows || SharedLibraryLoader.os == Os.Linux;
	}

	//用反射调用 Swing 实现类：本类因此不在编译期/加载期依赖 java.desktop，
	//万一运行环境裁剪掉了 AWT 也只会在弹框那一步失败并被 try 兜住，不会崩整个游戏。
	@Override
	public String promptSystemTextInput(String title, String message, String initialValue,
	                                    int maxLength, boolean multiline) {
		if (!supportsSystemTextInput()) return null;
		try {
			Class<?> dialogClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.desktop.DesktopTextInputDialog");
			java.lang.reflect.Method show = dialogClass.getMethod("show",
					String.class, String.class, String.class, int.class, boolean.class);
			show.setAccessible(true);
			return (String) show.invoke(null, title, message, initialValue, maxLength, multiline);
		} catch (Throwable t) {
			Game.reportException(t);
			return null;
		}
	}

	/* 局外数据导出 / 导入 */

	@Override
	public boolean supportsMetaTransfer(){
		return true;
	}

	@Override
	public void exportMetaData( String suggestedFileName, byte[] data, MetaTransferCallback callback ){
		String path;
		try {
			//tinyfd 是阻塞式原生调用，且 macOS 要求在主线程调用。
			//本方法由按钮点击直接触发，本来就在渲染线程（= 主线程）上，所以原样调用、不另开线程。
			//对话框期间游戏冻结，与已有的 tinyfd_messageBox 行为一致。
			path = TinyFileDialogs.tinyfd_saveFileDialog( windowTitle(), suggestedFileName, null, null );
		} catch (Throwable t) {
			Game.reportException( t );
			callback.postFailed();
			return;
		}

		if (path == null){
			callback.postCancelled();
			return;
		}

		try {
			OutputStream os = new FileOutputStream( path );
			os.write( data );
			os.flush();
			os.close();
			callback.postExported( path );
		} catch (Exception e) {
			Game.reportException( e );
			callback.postFailed();
		}
	}

	@Override
	public boolean supportsFilePicker(){
		return true;
	}

	@Override
	public String pickFile( String title ){
		//不用 tinyfd：它的原生文件框在 Windows 上没法正常取消，按键/关窗还会把游戏窗口带崩。
		//和输入框一样走反射调用 Swing 实现类，避免本类加载期依赖 java.desktop。
		if (!supportsSystemTextInput()) return null;
		try {
			Class<?> pickerClass = Class.forName("com.shatteredpixel.shatteredpixeldungeon.desktop.DesktopFilePicker");
			java.lang.reflect.Method show = pickerClass.getMethod("show", String.class);
			show.setAccessible(true);
			return (String) show.invoke(null, title);
		} catch (Throwable t) {
			Game.reportException( t );
			return null;
		}
	}

	@Override
	public void importMetaData( MetaTransferCallback callback ){
		String path;
		try {
			path = TinyFileDialogs.tinyfd_openFileDialog( windowTitle(), null, null, null, false );
		} catch (Throwable t) {
			Game.reportException( t );
			callback.postFailed();
			return;
		}

		if (path == null){
			callback.postCancelled();
			return;
		}

		try {
			File f = new File( path );
			byte[] data = new byte[(int)f.length()];
			DataInputStream in = new DataInputStream( new FileInputStream( f ) );
			in.readFully( data );
			in.close();
			callback.postImported( data );
		} catch (Exception e) {
			Game.reportException( e );
			callback.postFailed();
		}
	}

	//对话框标题栏文字：拿不到游戏版本时退化成模组名
	private static String windowTitle(){
		return "虾哥破碎地牢" + (Game.version == null ? "" : " v" + Game.version);
	}

	/* FONT SUPPORT */
	
	//custom pixel font, for use with Latin and Cyrillic languages
	private static FreeTypeFontGenerator basicFontGenerator;
	//droid sans fallback, for asian fonts
	private static FreeTypeFontGenerator asianFontGenerator;
	
	@Override
	public void setupFontGenerators(int pageSize, boolean systemfont) {
		//don't bother doing anything if nothing has changed
		if (fonts != null && this.pageSize == pageSize && this.systemfont == systemfont){
			return;
		}
		this.pageSize = pageSize;
		this.systemfont = systemfont;

		resetGenerators(false);
		fonts = new HashMap<>();

		if (systemfont) {
			basicFontGenerator = asianFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/droid_sans.ttf"));
		} else {
			basicFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/pixel_font.ttf"));
			asianFontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/droid_sans.ttf"));
		}
		
		fonts.put(basicFontGenerator, new HashMap<>());
		fonts.put(asianFontGenerator, new HashMap<>());
		
		packer = new PixmapPacker(pageSize, pageSize, Pixmap.Format.RGBA8888, 1, false);
	}
	
	private static Matcher asianMatcher = Pattern.compile("\\p{InHangul_Syllables}|" +
			"\\p{InCJK_Unified_Ideographs}|\\p{InCJK_Symbols_and_Punctuation}|\\p{InHalfwidth_and_Fullwidth_Forms}|" +
			"\\p{InHiragana}|\\p{InKatakana}").matcher("");

	@Override
	protected FreeTypeFontGenerator getGeneratorForString( String input ){
		if (asianMatcher.reset(input).find()){
			return asianFontGenerator;
		} else {
			return basicFontGenerator;
		}
	}
	
	//splits on newline (for layout), chinese/japanese (for font choice), and '_'/'**'/'~~' (for highlighting/gray)
	private Pattern regularsplitter = Pattern.compile(
			"(?<=\n)|(?=\n)|(?<=_)|(?=_)|(?<=\\*\\*)|(?=\\*\\*)|(?<=~~)|(?=~~)|" +
					"(?<=\\p{InHiragana})|(?=\\p{InHiragana})|" +
					"(?<=\\p{InKatakana})|(?=\\p{InKatakana})|" +
					"(?<=\\p{InCJK_Unified_Ideographs})|(?=\\p{InCJK_Unified_Ideographs})|" +
					"(?<=\\p{InCJK_Symbols_and_Punctuation})|(?=\\p{InCJK_Symbols_and_Punctuation})");
	
	//additionally splits on spaces, so that each word can be laid out individually
	private Pattern regularsplitterMultiline = Pattern.compile(
			"(?<= )|(?= )|(?<=\n)|(?=\n)|(?<=_)|(?=_)|(?<=\\*\\*)|(?=\\*\\*)|(?<=~~)|(?=~~)|" +
					"(?<=\\p{InHiragana})|(?=\\p{InHiragana})|" +
					"(?<=\\p{InKatakana})|(?=\\p{InKatakana})|" +
					"(?<=\\p{InCJK_Unified_Ideographs})|(?=\\p{InCJK_Unified_Ideographs})|" +
					"(?<=\\p{InCJK_Symbols_and_Punctuation})|(?=\\p{InCJK_Symbols_and_Punctuation})");
	
	@Override
	public String[] splitforTextBlock(String text, boolean multiline) {
		if (multiline) {
			return regularsplitterMultiline.split(text);
		} else {
			return regularsplitter.split(text);
		}
	}
}

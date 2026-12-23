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
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.Game;

import java.util.HashMap;

public abstract class PlatformSupport {
	
	public abstract void updateDisplaySize();

	/** 是否电脑（桌面）平台；由 desktop 模块覆盖为 true，Android/iOS 保持 false。 */
	public boolean isDesktop(){
		return false;
	}

	/** 强制横屏开关；桌面/iOS 默认无操作。 */
	public void forceLandscape( boolean force ){
		//does nothing by default
	}

	public boolean supportsFullScreen(){
		return true; //default
	}

	public static final int INSET_ALL = 3; //All insets, from hole punches to nav bars
	public static final int INSET_LRG = 2; //Only big insets, full size notches and nav bars
	public static final int INSET_BLK = 1; //only complete blocker assets like navbars

	public RectF getSafeInsets( int level ){
		return new RectF(
				Gdx.graphics.getSafeInsetLeft(),
				Gdx.graphics.getSafeInsetTop(),
				Gdx.graphics.getSafeInsetRight(),
				Gdx.graphics.getSafeInsetBottom()
		);
	}

	//returns a display cutout (if one is present) in device pixels, or empty if none is present
	public RectF getDisplayCutout(){
		return new RectF();
	}
	
	public abstract void updateSystemUI();

	public abstract boolean connectedToUnmeteredNetwork();

	public abstract boolean supportsVibration();

	public void vibrate( int millis ){
		if (ControllerHandler.isControllerConnected()) {
			ControllerHandler.vibrate(millis);
		} else {
			Gdx.input.vibrate( millis );
		}
	}

	public void setHonorSilentSwitch( boolean value ){
		//does nothing by default
	}

	public boolean openURI( String uri ){
		return Gdx.net.openURI( uri );
	}

	public void setOnscreenKeyboardVisible(boolean value, boolean multiline){
		//by default ignore multiline
		Gdx.input.setOnscreenKeyboardVisible(value, Input.OnscreenKeyboardType.Default);
	}

	//*************************** 系统文本输入框（桌面端输入法支持） ***************************

	/**
	 * 本平台是否支持弹出「系统输入框」。
	 * <p>
	 * 桌面端 GLFW(libGDX LWJGL3) 完全不处理 Windows 输入法：中文/日文/韩文经 IME 上屏时走的是
	 * WM_IME_CHAR，而 GLFW 只消费 WM_CHAR，于是游戏内的 TextField 永远收不到汉字（粘贴却能过，
	 * 因为剪贴板不经输入法）。所以桌面端改用系统（AWT/Swing）输入框来获得输入法能力。
	 */
	public boolean supportsSystemTextInput(){
		return false;
	}

	/**
	 * 弹出系统文本输入框（支持系统输入法，可输入中文等）。
	 * 平台不支持或用户取消时返回 {@code null}。桌面端为**阻塞式**调用，与已有的
	 * {@link #exportMetaData} 文件对话框一致（阻塞期间游戏画面冻结）。
	 */
	public String promptSystemTextInput(String title, String message, String initialValue,
	                                    int maxLength, boolean multiline){
		return null;
	}

	//*************************** 系统文件选择框（桌面端） ***************************

	/** 本平台是否支持弹出系统「选择文件」对话框。 */
	public boolean supportsFilePicker(){
		return false;
	}

	/**
	 * 弹出系统「选择文件」对话框，返回选中文件的绝对路径；取消或平台不支持时返回 null。
	 * 与 {@link #promptSystemTextInput} 一样，桌面端为**阻塞式**调用（对话框期间游戏画面冻结）。
	 */
	public String pickFile( String title ){
		return null;
	}

	//*************************** 局外数据导出 / 导入（平台文件对话框） ***************************

	/**
	 * 导出/导入的结果回调。
	 * <p>
	 * 平台层（Android 的 onActivityResult、桌面的原生对话框）不一定运行在渲染线程上，
	 * 直接改游戏对象会崩，所以四个业务回调声明为 {@code protected}——平台实现只能调
	 * {@code postXxx}，由它统一切回渲染线程。
	 */
	public static abstract class MetaTransferCallback {

		protected abstract void onExported(String location);

		protected abstract void onImported(byte[] data);

		protected abstract void onCancelled();

		protected abstract void onFailed();

		/** 导出成功；location 是给玩家看的位置，拿不到时传 null */
		public final void postExported( final String location ){
			Gdx.app.postRunnable( new Runnable() {
				@Override
				public void run() {
					onExported( location );
				}
			} );
		}

		public final void postImported( final byte[] data ){
			Gdx.app.postRunnable( new Runnable() {
				@Override
				public void run() {
					onImported( data );
				}
			} );
		}

		public final void postCancelled(){
			Gdx.app.postRunnable( new Runnable() {
				@Override
				public void run() {
					onCancelled();
				}
			} );
		}

		public final void postFailed(){
			Gdx.app.postRunnable( new Runnable() {
				@Override
				public void run() {
					onFailed();
				}
			} );
		}
	}

	/** 本平台是否具备"保存到文件 / 选择文件"的能力（iOS 未实现 → 界面上要禁用按钮） */
	public boolean supportsMetaTransfer(){
		return false;
	}

	/**
	 * 弹系统"保存到文件"对话框，把打包好的字节写进去。
	 * 默认实现直接失败；支持该能力的平台各自覆盖。
	 */
	public void exportMetaData( String suggestedFileName, byte[] data, MetaTransferCallback callback ){
		callback.postFailed();
	}

	/** 弹系统"选择文件"对话框读取一个文件，内容经回调交回。默认实现直接失败。 */
	public void importMetaData( MetaTransferCallback callback ){
		callback.postFailed();
	}

	//TODO should consider spinning this into its own class, rather than platform support getting ever bigger
	protected static HashMap<FreeTypeFontGenerator, HashMap<Integer, BitmapFont>> fonts;

	protected int pageSize;
	protected PixmapPacker packer;
	protected boolean systemfont;
	
	public abstract void setupFontGenerators(int pageSize, boolean systemFont );

	protected abstract FreeTypeFontGenerator getGeneratorForString( String input );

	public abstract String[] splitforTextBlock( String text, boolean multiline );

	public void resetGenerators(){
		resetGenerators( true );
	}

	public void resetGenerators( boolean setupAfter ){
		if (fonts != null) {
			for (FreeTypeFontGenerator generator : fonts.keySet()) {
				for (BitmapFont f : fonts.get(generator).values()) {
					if (f != null) f.dispose(); //null 是「这个组合生成失败」的标记，见 getFont 的 catch
				}
				fonts.get(generator).clear();
				generator.dispose();
			}
			fonts.clear();
			if (packer != null) {
				for (PixmapPacker.Page p : packer.getPages()) {
					p.getTexture().dispose();
				}
				packer.dispose();
			}
			fonts = null;
		}
		if (setupAfter) setupFontGenerators(pageSize, systemfont);
	}

	public void reloadGenerators(){
		if (packer != null) {
			for (FreeTypeFontGenerator generator : fonts.keySet()) {
				for (BitmapFont f : fonts.get(generator).values()) {
					if (f != null) f.dispose(); //null 是「这个组合生成失败」的标记，见 getFont 的 catch
				}
				fonts.get(generator).clear();
			}
			if (packer != null) {
				for (PixmapPacker.Page p : packer.getPages()) {
					p.getTexture().dispose();
				}
				packer.dispose();
			}
			packer = new PixmapPacker(pageSize, pageSize, Pixmap.Format.RGBA8888, 1, false);
		}
	}

	//flipped is needed because Shattered's graphics are y-down, while GDX graphics are y-up.
	//this is very confusing, I know.
	public BitmapFont getFont(int size, String text, boolean flipped, boolean border) {
		return getFont(size, text, flipped, border, false);
	}

	/**
	 * forceAsian=true：无视 text 内容，固定用 CJK 生成器。
	 * 以 "一" 作种子即可——各平台的 getGeneratorForString 都会据此返回中文生成器。
	 * 该生成器不可用时回退到按内容选择，不改变原有行为。
	 */
	public BitmapFont getFont(int size, String text, boolean flipped, boolean border, boolean forceAsian) {
		FreeTypeFontGenerator generator = forceAsian ? getGeneratorForString("一") : getGeneratorForString(text);
		if (generator == null || !fonts.containsKey(generator)){
			generator = getGeneratorForString(text);
		}

		if (generator == null){
			return null;
		}

		int key = size;
		if (border) key += Short.MAX_VALUE; //surely we'll never have a size above 32k
		if (flipped) key = -key;
		if (!fonts.get(generator).containsKey(key)) {
			FreeTypeFontGenerator.FreeTypeFontParameter parameters = new FreeTypeFontGenerator.FreeTypeFontParameter();
			parameters.size = size;
			parameters.flip = flipped;
			if (border) {
				parameters.borderWidth = parameters.size / 10f;
			}
			if (size >= 20){
				parameters.renderCount = 2;
			} else {
				parameters.renderCount = 3;
			}
			//2026-11-20 手机版任务板/详情窗文字重影修复：
			//libGDX FreeTypeFontGenerator 在 borderWidth==0 且 renderCount>1 时，会用
			//bitmap.drawPixmap(bitmap, 0, 0) 把字形 pixmap「自拷贝」renderCount-1 次来加粗；
			//该自重叠 blit 在 Android(NEON) 路径下会产生字形重影（同字形两份错位拷贝）。
			//全库只有任务板 QuestBoardSkin.text() 用 border=false（即 borderWidth==0）字体，
			//其他 UI 全部走 border=true 描边分支（不经过自拷贝），因此只有任务板叠影。
			//这里对 border==0 的字体固定 renderCount=1，彻底跳过自拷贝分支；border=true 不受影响。
			if (!border) {
				parameters.renderCount = 1;
			}
			parameters.hinting = FreeTypeFontGenerator.Hinting.None;
			parameters.spaceX = -(int) parameters.borderWidth;
			parameters.incremental = true;
			//⚠️这一行原本是一个单个的非 ASCII 字符，被某次重编码吃成了 U+FFFD（下面 missingGlyph 那行同病）。
			//它只是「种子字符」：incremental=true 下其余字形按需加载，值本身不影响渲染。
			//但必须**至少含一个 ASCII 大写字母**：FreeTypeFontGenerator.generateData 是靠大写字形探测
			//cap 高度的，一个都没有就抛 GdxRuntimeException("No cap character found in font")（2026-10-06/10-11 实测）。
			//(generator,字号) 一旦炸就被下面的 catch 缓存成 null → 该字号整局不画字（按钮塌成 0 高）。
			parameters.characters = "\uFFFD" + "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
			parameters.packer = packer;

			try {
				BitmapFont font = generator.generateFont(parameters);
				font.getData().missingGlyph = font.getData().getGlyph('\uFFFD');
				fonts.get(generator).put(key, font);
			} catch ( Exception e ){
				//把失败本身也缓存起来（null = 这个组合生成不出来）。
				//否则这个 (生成器, 字号) 组合此后每次渲染都重试、每次都再抛一遍：实测一局连刷 81 次
				//完整堆栈、整个 render 停摆到那条日志过期才自愈（AI待修问题.txt 2026-10-06【A】）。
				//调用方本来就判 null（RenderedText.measure:97），行为不变，只是不再重试。
				fonts.get(generator).put(key, null);
				Game.reportException(e);
				return null;
			}
		}

		return fonts.get(generator).get(key);
	}

}

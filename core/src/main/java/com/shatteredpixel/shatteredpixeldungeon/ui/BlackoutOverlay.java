/*
 * 虾哥地牢 - 全屏黑幕（2026-10-25 魅力「榨干」演出）
 *
 * 与 PixelScene.Fader 的区别：Fader 是 1 秒自动淡出，本类是可保持的黑幕 + 输入拦截。
 *
 * 渐隐/兜底口径（2026-10-25 二次审计）：
 *  - 淡入 0.35s：黑幕盖住全部 UI 与世界画面（加在 uiCamera 层最前）。
 *  - 淡出 0.35s：**淡出期间仍然算 active、且 PointerArea 继续拦截**，
 *    直到画面完全恢复正常才解除 —— 避免「屏幕还是黑的但英雄已经能走」的错位。
 *  - generation 计数：show/hide 各自自增，异步淡出回调只在代数未变时才允许收尾，
 *    防止「上一次 hide 的回调」误杀随后 show 出来的新黑幕。
 *  - fadingOut：淡出只允许挂一个 Tween，重复 hide 直接返回，避免两个 AlphaTweener 抢同一对象。
 *  - forceHide：场景重建/读档等无法等 Tween 的路径，立即清逻辑标记并销毁画面，绝不永久黑屏。
 *  - 输入拦截同时由 GameScene.interfaceBlockingHero() 判断 active()，不只依赖 PointerArea。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;

import java.util.concurrent.atomic.AtomicInteger;

public final class BlackoutOverlay {

	private static final BlackoutOverlay INSTANCE = new BlackoutOverlay();

	private ColorBlock screen;
	private PointerArea blocker;
	/** 黑幕是否生效（true 时拦截输入；淡出完成前保持 true）。 */
	private volatile boolean active = false;
	/** 是否正在淡出（防止重复挂 Tween；show 会复位）。 */
	private volatile boolean fadingOut = false;
	/** 每次 show/hide/forceHide 自增：异步回调只在代数未变时才允许收尾。 */
	private final AtomicInteger generation = new AtomicInteger( 0 );

	private BlackoutOverlay(){
		//工具类：禁止实例化
	}

	/** 黑幕是否生效（淡出期间仍为 true，画面完全恢复后才变 false）。 */
	public static boolean active(){
		return INSTANCE.active;
	}

	/** 显示黑幕。可在逻辑线程调用；实际挂载切到渲染线程。 */
	public static void show(){
		final BlackoutOverlay b = INSTANCE;
		b.active = true;
		b.fadingOut = false;
		b.generation.incrementAndGet();
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call(){
				GameScene scene = currentScene();
				if (scene != null) b.attach( scene, true );
			}
		} );
	}

	/**
	 * 关闭黑幕。逻辑上立即开始淡出，但 active 保持到淡出结束，
	 * 保证「画面恢复到正常」与「玩家恢复操作」是同一时刻。
	 */
	public static void hide(){
		final BlackoutOverlay b = INSTANCE;
		//已结束或已在淡出：重复调用直接返回（finish 的 try/finally 会调用两次）
		if (!b.active || b.fadingOut) return;
		final int gen = b.generation.incrementAndGet();
		b.fadingOut = true;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call(){
				if (gen == b.generation.get()) b.fadeOut( gen );
				else b.fadingOut = false; //被新的 show/hide 取代
			}
		} );
	}

	/** 立即清除（不淡出）。用于场景重建/读档等不能再等 Tween 的兜底路径。 */
	public static void forceHide(){
		final BlackoutOverlay b = INSTANCE;
		b.active = false;
		b.fadingOut = false;
		final int gen = b.generation.incrementAndGet();
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call(){
				if (gen == b.generation.get()) b.killRefs( b.screen, b.blocker );
			}
		} );
	}

	/** GameScene.create() 调用：场景重建时重新挂载（横竖屏切换等）。 */
	public static void attachIfNeeded( GameScene scene ){
		if (!INSTANCE.active) return;
		INSTANCE.fadingOut = false;
		INSTANCE.attach( scene, false );
	}

	private static GameScene currentScene(){
		if (Game.scene() instanceof GameScene) return (GameScene) Game.scene();
		return null;
	}

	private void attach( GameScene scene, boolean fadeIn ){
		if (scene == null || PixelScene.uiCamera == null) return;

		//旧场景/旧引用的清理：只清理当前持有的引用，避免误杀已重建的新黑幕
		killRefs( screen, blocker );

		screen = new ColorBlock( PixelScene.uiCamera.width, PixelScene.uiCamera.height, 0xFF000000 );
		screen.camera = PixelScene.uiCamera;
		screen.alpha( fadeIn ? 0f : 1f );
		scene.addToFront( screen );

		blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height );
		blocker.camera = PixelScene.uiCamera;
		blocker.blockLevel = PointerArea.ALWAYS_BLOCK;
		scene.addToFront( blocker );
		//置于指针监听链最前：否则先注册的按钮可能先吃掉点击
		blocker.givePointerPriority();

		if (fadeIn && screen.parent != null){
			screen.parent.add( new AlphaTweener( screen, 1f, 0.35f ) );
		}
	}

	private void fadeOut( final int gen ){
		final ColorBlock oldScreen = screen;
		final PointerArea oldBlocker = blocker;
		if (oldScreen == null || oldBlocker == null || oldScreen.parent == null){
			killRefs( oldScreen, oldBlocker );
			finishFade();
			return;
		}
		//注意：淡出期间 oldBlocker 保持 active —— 屏幕还在黑着的时候不能把点击放进去
		AlphaTweener tw = new AlphaTweener( oldScreen, 0f, 0.35f );
		tw.listener = new Tweener.Listener() {
			@Override
			public void onComplete( Tweener tweener ){
				if (gen == generation.get()){
					killRefs( oldScreen, oldBlocker );
					finishFade();
				} else {
					fadingOut = false;
				}
			}
		};
		oldScreen.parent.add( tw );
	}

	/** 淡出结束：此时画面已恢复正常，才允许玩家操作。 */
	private void finishFade(){
		fadingOut = false;
		active = false;
	}

	/** 只销毁传入的旧引用；若当前引用已换成新的，绝不误杀。 */
	private void killRefs( ColorBlock oldScreen, PointerArea oldBlocker ){
		if (oldScreen != null && oldScreen == screen){
			oldScreen.killAndErase();
			screen = null;
		}
		if (oldBlocker != null && oldBlocker == blocker){
			oldBlocker.killAndErase();
			blocker = null;
		}
	}
}

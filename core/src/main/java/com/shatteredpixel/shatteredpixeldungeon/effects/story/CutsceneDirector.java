/*
 * 天狗剧情（狂热信徒第10层A路线）：剧情演出控制器。
 * 透明全屏模态窗口（noosa 天然吞输入=锁定操作），内置实时时间轴步骤链，
 * 演出不依赖游戏回合推进（纯实时），可重入（每次新建实例重新编排）。
 * 该程序是自由软件，遵循 GNU GPL v3 许可证。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.story;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BerserkEruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class CutsceneDirector extends Window {

	//对白颜色：天狗（黄白）/玩家（蓝白）/正义小队（红橙）
	public static final int COLOR_TENGU	= 0xFFEE88;
	public static final int COLOR_HERO	= 0x99CCFF;
	public static final int COLOR_SQUAD	= 0xFF6644;
	//围攻事件：精灵（浅绿白）/僵尸（灰绿）
	public static final int COLOR_ELF	= 0xAEF0A0;
	public static final int COLOR_ZOMBIE = 0x9FB08A;

	//时间轴步骤：duration 秒；开始时执行 onStart，结束时执行 onEnd（均可为空）
	private static class Step {
		final float duration;
		final Runnable onStart;
		final Runnable onEnd;
		Step( float duration, Runnable onStart, Runnable onEnd ) {
			this.duration = duration;
			this.onStart = onStart;
			this.onEnd = onEnd;
		}
	}

	private final ArrayList<Step> steps = new ArrayList<>();
	private int currentStep = -1;
	private float stepElapsed = 0;
	private boolean finished = false;
	private boolean started = false;
	private Runnable onFinish;
	/** 演出开始的墙钟时刻（毫秒）与总时长上限：兜底防呆，演出异常时不允许永久吞输入。 */
	private long startWallMs = 0L;
	private long deadlineMs = 0L;

	public CutsceneDirector() {
		super( 0, 0 );
		//视觉完全透明：无背景无阴影，仅保留全屏输入拦截（blocker）
		chrome.visible = false;
		shadow.visible = false;
	}

	/** 追加一个时间轴步骤（seconds<=0 时立即执行并进入下一步）。返回 this 支持链式编排。 */
	public CutsceneDirector addStep( float seconds, Runnable onStart, Runnable onEnd ) {
		steps.add( new Step( seconds, onStart, onEnd ) );
		return this;
	}

	/** 设置全部步骤完成后的回调（窗口关闭前执行）。 */
	public CutsceneDirector onFinish( Runnable r ) {
		this.onFinish = r;
		return this;
	}

	/**
	 * 保底：强制收尾演出（供渲染线程看门狗在"演出卡死"时救场）。
	 * 与正常收尾完全同路：跑 onFinish 回调 → hide() 关闭窗口恢复玩家操作；幂等（finished 后直接返回）。
	 */
	public void forceFinish() {
		finish();
	}

	/** 启动时间轴。 */
	public void start() {
		if ( started ) return;
		started = true;
		currentStep = -1;
		stepElapsed = 0;
		finished = false;
		startWallMs = System.currentTimeMillis();
		float total = 0f;
		for (Step s : steps) total += Math.max( 0f, s.duration );
		//总时长 + 8 秒余量：正常演出不可能超过它，超时必是时间轴被卡住
		deadlineMs = startWallMs + (long)( total * 1000f ) + 8000L;
		advance();
	}

	private void advance() {
		currentStep++;
		if ( currentStep >= steps.size() ) {
			finish();
			return;
		}
		stepElapsed = 0;
		Step s = steps.get( currentStep );
		runStepCallback( s.onStart );
		if ( s.duration <= 0 ) {
			runStepCallback( s.onEnd );
			advance();
		}
	}

	/**
	 * 执行步骤回调（异常保护）。
	 * 演出在渲染线程运行，任一步特效失败若直接抛出会冻结整个游戏画面；
	 * 此处捕获异常、上报并继续推进时间轴，保证演出永不卡死。
	 */
	private void runStepCallback( Runnable r ) {
		if ( r == null ) return;
		try {
			r.run();
		} catch (Throwable t) {
			Game.reportException( t );
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("剧情演出步骤执行异常（已跳过该特效）：" + t);
		}
	}

	@Override
	public void update() {
		super.update();
		//时间轴推进由 TimelineDriver（场景特效层 Visual）驱动，见 tickTimeline()
		//墙钟兜底（2026-11-30）：演出窗口已在场景树上，但时间轴驱动丢失/步骤卡住时，
		//本方法仍会每帧被调用；到点强制收尾，避免窗口永久吞掉玩家输入（水晶矿洞卡死）。
		if ( started && !finished && deadlineMs > 0L && System.currentTimeMillis() > deadlineMs ) {
			com.watabou.utils.DeviceCompat.log( "Cutscene", "演出超时 → 强制收尾" );
			finish();
		}
	}

	/**
	 * 时间轴推进（由 TimelineDriver 每帧调用）。
	 * 独立于 Window.update()：即便窗口因平台差异不在场景更新链上，演出仍能推进。
	 */
	public void tickTimeline() {
		if ( finished || !started || currentStep < 0 || currentStep >= steps.size() ) return;
		Step s = steps.get( currentStep );
		stepElapsed += Game.elapsed;
		if ( stepElapsed >= s.duration ) {
			runStepCallback( s.onEnd );
			advance();
		}
	}

	/**
	 * 兜底驱动：以场景特效层 Visual 身份存在，每帧推进演出时间轴。
	 * 挂在 scene.effects（与粒子/ MissileSprite 同层的常更新 Group），不依赖 Window 的更新。
	 * 演出结束后自动销毁。
	 */
	public static class TimelineDriver extends Visual {

		private final CutsceneDirector director;

		public TimelineDriver( CutsceneDirector director ) {
			super( 0, 0, 0, 0 );
			this.director = director;
		}

		@Override
		public void update() {
			if (director == null) { kill(); return; }
			director.tickTimeline();
			if (director.finished) kill();
		}

		@Override
		public void draw() {
			//纯逻辑驱动，无任何绘制
		}
	}

	private void finish() {
		if ( finished ) return;
		finished = true;
		Runnable r = onFinish;
		onFinish = null;
		if ( r != null ) r.run();
		hide(); //关闭窗口 = 恢复玩家操作
	}

	//演出期间不可跳过（返回键/点击窗外均无效）
	@Override
	public void onBackPressed() {
	}

	//==================== 演出元素（静态辅助，供关卡建场流程组合调用） ====================

	/** 头顶浮动对白：在 cell 格上方显示文字。走原版 FloatingText 渲染路径（RenderedTextBlock，支持中文、
	 * 世界坐标对齐、渲染线程安全、状态组回收），约 1 秒后淡出上浮。
	 * 不再使用裸 RenderedText 直接挂特效层（原实现在部分平台无可视化渲染）。 */
	public static void floatText( int cell, String text, int color ) {
		try {
			PointF p = DungeonTilemap.tileCenterToWorld( cell );
			FloatingText.show(
					p.x,
					p.y - DungeonTilemap.SIZE / 2f,
					cell,   //按格子堆叠，同一角色连续台词不会互相覆盖
					text,
					color );
		} catch (Throwable t) {
			//对白特效失败不阻断演出（异常已由步骤级保护兜底，这里双保险）
			Game.reportException( t );
		}
	}

	/** 治疗药水弹道：from 单位向 to 单位投掷红色治疗药水，落地后回调 onLand。 */
	public static void throwHealPotion( final Char from, final Char to, final Callback onLand ) {
		try {
			from.sprite.zap( to.pos );
			((MissileSprite) from.sprite.parent.recycle( MissileSprite.class )).
					reset( from.sprite, to.pos, new PotionOfHealing(), new Callback() {
						@Override
						public void call() {
							if ( onLand != null ) onLand.call();
						}
					} );
		} catch (Throwable t) {
			Game.reportException( t );
			if ( onLand != null ) onLand.call(); //弹道失败也要完成治疗效果
		}
	}

	/** 天狗剧情治疗（药水落地时调用）：HP 立即回满、清除狂暴爆发、治疗粒子与飘字。 */
	public static void storyHeal() {
		Hero hero = Dungeon.hero;
		if ( hero == null ) return;
		int healed = hero.HT - hero.HP;
		hero.HP = hero.HT;
		Buff.detach( hero, BerserkEruption.class );
		if ( healed > 0 ) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
		}
		hero.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
	}

	/** 单格走位（纯视觉，不占回合不触发占格逻辑）：ch 从当前位置移动到相邻格 to。 */
	public static void walkStep( Char ch, int to ) {
		int from = ch.pos;
		if ( from == to ) return;
		ch.pos = to;
		ch.sprite.move( from, to );
	}

	/** 警报陷阱触发视觉+音效（纯演出，不 beckon、不注册真实陷阱）。 */
	public static void alarmFx( int cell ) {
		CellEmitter.center( cell ).start( Speck.factory( Speck.SCREAM ), 0.3f, 3 );
		Sample.INSTANCE.play( Assets.Sounds.ALERT );
	}

	/** 烟雾出场（与原版天狗传送出场一致的视觉+音效）。 */
	public static void smokeAt( int cell ) {
		CellEmitter.get( cell ).burst( Speck.factory( Speck.WOOL ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	/** 视角平移：相机平滑移动到指定格（演出用；intensity 越大越快）。 */
	public static void panCameraTo( int cell, float intensity ) {
		try {
			PointF p = DungeonTilemap.tileCenterToWorld( cell );
			Camera.main.panTo( p, intensity );
		} catch (Throwable t) {
			Game.reportException( t );
		}
	}
}

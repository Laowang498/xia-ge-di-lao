/*
 * 虾哥地牢 - 魅力「榨干」黑屏演出控制器（2026-10-25）
 *
 * 流程：
 *  - 魅魔/前女友/希洛尔谈判成功 → 目标中立 → 全屏黑幕 → 消耗 10-N 回合（N=榨干层数）；
 *  - 每回合回复 10% 最大生命；
 *  - 正常结束：+1 层榨干（500 回合），魅魔消失 / 事件前女友变「女友」；
 *  - 期间实际掉血：立即恢复 UI，+1 层榨干（300 回合），事件前女友恢复敌对。
 *
 * 兜底：
 *  - Marker Buff 随存档；GameScene.create 时若没有活动控制器但 Marker 仍在 → 中止并给 300 回合榨干；
 *  - 切屏/场景重建：active 为静态标记，GameScene.create 重新挂黑幕；
 *  - 换层/死亡/60 秒墙钟超时：统一中止；
 *  - finish 幂等，任何路径都不会留下永久黑屏。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drained;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BlackoutOverlay;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public final class DrainRitual {

	/** 墙钟兜底：超过该时长无条件中止，避免任何线程/场景异常导致永久黑屏。 */
	private static final long TIMEOUT_MS = 60_000L;

	/**
	 * 演出节拍：每回合至少间隔的真实毫秒数。
	 * Actor 队列会尽可能快地连续推进（10 回合往往在一帧内跑完），
	 * 不节流的话黑幕来不及淡入、每回合回血飘字也会挤在一起，玩家根本看不到演出。
	 */
	private static final long TURN_INTERVAL_MS = 320L;

	private static volatile boolean active = false;
	private static RitualActor actor = null;
	private static volatile long startedAt = 0L;
	private static volatile com.shatteredpixel.shatteredpixeldungeon.levels.Level startedLevel = null;
	private static Char source = null;
	private static boolean eventEx = false;
	private static boolean hilo = false;
	private static boolean finishing = false;
	/** 当前线程是否正处在 RitualActor.act 内（用于区分 Actor 线程与渲染线程，避免锁外误改 NPC 队列）。 */
	//不能用 ThreadLocal.withInitial：该方法 Android API 26 才有，低版本实机会 NoSuchMethodError（玩家 2026-10-31 崩溃日志）
	private static final ThreadLocal<Boolean> IN_RITUAL_ACT = new ThreadLocal<Boolean>() {
		@Override
		protected Boolean initialValue() {
			return Boolean.FALSE;
		}
	};

	private DrainRitual(){
		//工具类：禁止实例化
	}

	public static boolean active(){
		return active;
	}

	/**
	 * 开始演出。
	 * @param source 魅魔/前女友/希洛尔（可为 null）
	 * @param eventEx 是否为永野一夏事件中的前女友
	 * @param hilo 是否为希洛尔（无消失/随从逻辑）
	 */
	public static synchronized void begin( Char source, boolean eventEx, boolean hilo ){
		if (active || finishing) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;

		int stacks = hero.buff( Drained.class ) == null ? 0 : hero.buff( Drained.class ).stacks();
		if (stacks >= Drained.MAX_STACKS) return; // 5 层由调用方走 15% 惩罚

		active = true;
		finishing = false;
		startedAt = System.currentTimeMillis();
		startedLevel = Dungeon.level;
		hero.resting = false; //防止演出结束后自动继续休息
		DrainRitual.source = source;
		DrainRitual.eventEx = eventEx;
		DrainRitual.hilo = hilo;

		try {
			if (source instanceof Succubus){
				((Succubus) source).prepareCharmNeutral();
			}

			Marker marker = Buff.affect( hero, Marker.class );
			if (marker != null){
				marker.sourceId = source == null ? -1 : source.id();
				marker.eventEx = eventEx;
				marker.hilo = hilo;
			}

			BlackoutOverlay.show();
			playCharmSounds();

			actor = new RitualActor( hero, Math.max( 1, 10 - stacks ) );
			Actor.add( actor );

			//2026-11-15 修复「魅力属性与魅魔互动后黑屏不结束、必须切屏才恢复」：
			//本方法由**渲染线程**（谈判窗口 onSelect）调用，此时引擎正停在 ready 的英雄身上等输入，
			//Actor.current 恒指向英雄 ⇒ GameScene 的唤醒闸（wakeBlocked = Actor.processing()）恒为真，
			//渲染线程再也不会 notify Actor 线程。只把 RitualActor 塞进队列而不放行这次停车，
			//它永远不会被选中执行 → 黑幕一直挂着，直到切屏触发 onAppPaused 才被强制收掉。
			//hero.next() 与玩家正常操作（CellSelector.handle）完全同口径：清掉 current，
			//渲染线程下一帧就会唤醒 Actor 线程；RitualActor 优先级 1 高于英雄 0，同一时间点先于英雄行动。
			hero.next();
		} catch (Throwable t){
			//启动失败必须完整回滚：active=true 会让界面永久拦截输入
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			abortStart( hero, source );
		}
	}

	/** 开始阶段异常回滚：不应用榨干层数，只恢复目标/黑幕/静态状态。 */
	private static synchronized void abortStart( Hero hero, Char source ){
		active = false;
		finishing = false;
		if (actor != null){
			Actor.remove( actor );
			actor = null;
		}
		if (hero != null){
			Buff.detach( hero, Marker.class );
		}
		if (source instanceof Succubus){
			((Succubus) source).restoreAfterCharmInterrupted();
		}
		DrainRitual.source = null;
		startedLevel = null;
		eventEx = false;
		hilo = false;
		BlackoutOverlay.hide();
	}

	/** 英雄实际掉血：立即打断。 */
	public static synchronized void notifyHeroHpLoss( int amount, Object src ){
		if (!active || amount <= 0) return;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity.DeferedDamage){
			return;
		}
		finish( false );
	}

	public static synchronized void abortOnDeath(){
		if (active) finish( false );
	}

	/**
	 * 切屏/后台/锁屏：立即按「被打断」结算。
	 *
	 * 为什么不在后台继续演完：
	 *  1) 演出依赖渲染线程的淡出回调，后台时回调不执行，状态会悬空；
	 *  2) 本演出让 actor 线程连续运行约 3 秒不停车，而 GameScene.onPause 只等 500ms 就存盘，
	 *     并发写 mobs/buffs 有 ConcurrentModificationException 风险；
	 *  3) 先结算再存盘，玩家切回来时画面必定正常（+1 层、300 回合），不会黑屏卡死。
	 */
	public static synchronized void onAppPaused(){
		if (!active) return;
		//先取源：finish 的 finally 会清空 source
		Char src = source;
		finish( false );
		//切屏打断后马上要存盘，而 deferApply 要等 Actor 线程恢复才执行；
		//目标状态（恢复敌对/锁 NPC）必须现在同步落定，否则读档后魅魔会永久中立。
		//restoreAfterCharmInterrupted 只改 alignment/enemy/state，不增删队列，渲染线程直接调用安全。
		if (src instanceof Succubus){
			try {
				((Succubus) src).restoreAfterCharmInterrupted();
			} catch (Throwable t){
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			}
		}
	}

	/** 魅力互动成功音效（魅魔 / 前女友 / 希洛尔）：先音效1，1 秒后接音效2。 */
	private static void playCharmSounds(){
		Sample.INSTANCE.play( Assets.Sounds.CHARM_SOUND_1 );
		Sample.INSTANCE.playDelayed( Assets.Sounds.CHARM_SOUND_2, 1f );
	}

	/**
	 * 榨干 5 层时的惩罚：直接扣除 15% 最大生命值（绕过护盾/减伤）。
	 * 只有真实死亡（非安卡复活）才解锁「幸福的死去」。
	 */
	public static void applyOverflowPenalty( Hero hero ){
		if (hero == null || !hero.isAlive()) return;
		//5 层也是「互动成功」分支（不走 begin 的黑屏演出），成功音效同样要出
		playCharmSounds();
		int dmg = Math.max( 1, Math.round( hero.HT * 0.15f ) );
		hero.HP -= dmg;
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.NEGATIVE, "-" + dmg );
		}
		if (hero.HP <= 0){
			hero.HP = 0;
			// 有安卡时交给 Hero.die 的复活流程；安卡复活不算「幸福的死去」
			boolean hasAnkh = hero.availableAnkh() != null;
			hero.die( hero.buff( Drained.class ) );
			if (!hero.isAlive() && !hasAnkh){
				com.shatteredpixel.shatteredpixeldungeon.Badges.validateDrainedDeath();
			}
		}
	}

	/** GameScene.create() 时调用：场景重建重挂黑幕；读档残留 Marker 则中止。 */
	public static synchronized void onGameSceneCreated( GameScene scene ){
		Hero currentHero = Dungeon.hero;

		//场景重建兜底 0：演出已结束、只剩淡出中的黑幕（或残留 active）→ 直接清掉。
		//淡出依赖旧场景的 Tween，旧场景被销毁后 Tween 不会回调，active 会永久为 true 把新场景锁死。
		if (!active && BlackoutOverlay.active()){
			BlackoutOverlay.forceHide();
		}

		if (active){
			//兜底 1：新开一局/旧局被替换时，静态 active 可能残留但新英雄身上没有 Marker。
			//此时必须清除黑幕，不能把新局也锁在黑屏里。
			if (currentHero == null || currentHero.buff( Marker.class ) == null){
				active = false;
				finishing = false;
				source = null;
				startedLevel = null;
				if (actor != null){
					Actor.remove( actor );
					actor = null;
				}
				BlackoutOverlay.forceHide();
				return;
			}

			//兜底 2：读档/进程重启会 Actor.clear()，RitualActor 可能已不在队列中。
			//此时若只重挂黑幕而没有 Actor 推进，就会永久黑屏；必须按读档中止处理。
			boolean actorAlive = actor != null && Actor.findById( actor.id() ) == actor;
			if (!actorAlive){
				Marker marker = currentHero.buff( Marker.class );
				active = true;
				finishing = false;
				DrainRitual.source = marker.sourceId >= 0 ? (Char) Actor.findById( marker.sourceId ) : null;
				DrainRitual.eventEx = marker.eventEx;
				DrainRitual.hilo = marker.hilo;
				//旧场景的黑幕引用已经失效，淡出 Tween 不可能回调 → 先立即清除再结算
				BlackoutOverlay.forceHide();
				finish( false );
				return;
			}

			if (BlackoutOverlay.active()){
				BlackoutOverlay.attachIfNeeded( scene );
			} else {
				//逻辑 active 但黑幕被隐藏：重新拉起黑幕，保证演出视觉与输入拦截一致
				BlackoutOverlay.show();
			}
			return;
		}

		if (currentHero == null) return;
		Marker marker = currentHero.buff( Marker.class );
		if (marker == null) return;

		//读档/进程重启：演出已丢失，统一中止并给 300 回合榨干
		active = true;
		finishing = false;
		DrainRitual.source = marker.sourceId >= 0 ? (Char) Actor.findById( marker.sourceId ) : null;
		DrainRitual.eventEx = marker.eventEx;
		DrainRitual.hilo = marker.hilo;
		finish( false );
	}

	private static synchronized void finish( boolean completed ){
		if (!active || finishing) return;
		finishing = true;
		active = false;

		//是否正处在自己的 RitualActor 内：是则可在 Actor 线程立即处理目标消失/随从转换，
		//避免「刚结束就自动存档」时目标状态还没落盘。
		boolean fromOurActor = Boolean.TRUE.equals( IN_RITUAL_ACT.get() );

		if (actor != null){
			Actor.remove( actor );
			actor = null;
		}

		final Char src = DrainRitual.source;
		final boolean wasEventEx = eventEx;
		final boolean wasHilo = hilo;

		try {
			Hero hero = Dungeon.hero;
			if (hero != null){
				Buff.detach( hero, Marker.class );
			}
			BlackoutOverlay.hide();

			//榨干层数立即应用：保证紧接着的自动存档一定包含该效果。
			if (hero != null && hero.isAlive()){
				Drained drained = Buff.affect( hero, Drained.class );
				if (drained != null && hero.buff( Drained.class ) == drained){
					drained.addStack( completed ? Drained.NORMAL_DURATION : Drained.INTERRUPT_DURATION );
				}
			}
		} catch (Throwable t){
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		} finally {
			//目标消失/随从转换：Actor 线程内直接处理；渲染线程（窗口/读档）延迟到 Actor 线程。
			//放在 finally 里，确保上面 Buff 操作异常时目标状态仍能收尾。
			try {
				if (src != null){
					if (fromOurActor){
						applySource( src, completed, wasEventEx, wasHilo );
					} else {
						deferApply( src, completed, wasEventEx, wasHilo );
					}
				}
			} catch (Throwable t){
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
			}

			//任何异常都必须复位静态状态，否则后续演出会被永久拒绝
			DrainRitual.source = null;
			startedLevel = null;
			eventEx = false;
			hilo = false;
			finishing = false;
			//最后再兜底隐藏一次：即使上面的 Buff 操作抛异常，也不能把屏幕留在黑幕里
			BlackoutOverlay.hide();
		}
	}

	/** 5 层惩罚后由窗口调用：只处理魅魔/前女友的消失或随从转换（不叠加榨干层数）。 */
	public static void resolveCharmSource( Char src, boolean completed, boolean eventEx, boolean hilo ){
		deferApply( src, completed, eventEx, hilo );
	}

	/** 在 Actor 线程延迟应用目标消失/随从转换。 */
	private static void deferApply( final Char src, final boolean completed,
			final boolean eventEx, final boolean hilo ){
		if (src == null) return;
		Actor.addDelayed( new Actor(){
			@Override
			protected boolean act(){
				try {
					applySource( src, completed, eventEx, hilo );
				} catch (Throwable t){
					com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
				} finally {
					Actor.remove( this );
				}
				return true;
			}
		}, 0f );
	}

	/** 目标消失/随从转换的实际处理（应在 Actor 线程执行）。 */
	private static void applySource( Char src, boolean completed, boolean eventEx, boolean hilo ){
		if (src == null || !src.isAlive()) return;
		if (completed){
			if (eventEx && src instanceof EinoExGirlfriend){
				((EinoExGirlfriend) src).becomeCharmAlly();
			} else if (!hilo && src instanceof Succubus){
				((Succubus) src).vanishAfterCharm();
			}
		} else if (!hilo && src instanceof Succubus){
			((Succubus) src).restoreAfterCharmInterrupted();
		}
	}

	private static class RitualActor extends Actor {

		private final Hero hero;
		private int remaining;
		/** 上一回合的真实时间（毫秒）；构造时设为本刻，让黑幕先淡入再开始回血。 */
		private long lastTurnAt;

		RitualActor( Hero hero, int turns ){
			this.hero = hero;
			this.remaining = turns;
			this.lastTurnAt = System.currentTimeMillis();
			actPriority = 1; // 高于英雄（0）：每回合先于英雄结算，避免英雄 ready 卡住世界推进
		}

		@Override
		protected boolean act(){
			IN_RITUAL_ACT.set( true );
			try {
				return actInner();
			} finally {
				IN_RITUAL_ACT.set( false );
			}
		}

		private boolean actInner(){
			try {
				if (!active){
					Actor.remove( this );
					return true;
				}
				if (hero == null || !hero.isAlive() || Dungeon.hero != hero
						|| Dungeon.level != startedLevel
						|| System.currentTimeMillis() - startedAt > TIMEOUT_MS){
					finish( false );
					return true;
				}

				//真实时间节拍：Actor 队列会一口气把所有回合结算完（不消耗真实时间），
				//这里在 actor 线程上睡到节奏点，让黑幕淡入与每回合回血飘字真正可见。
				//分段短睡：切屏/中断时能立即结束，不会把线程焊在这里。
				long deadline = System.currentTimeMillis() + Math.max( 0L, TURN_INTERVAL_MS - (System.currentTimeMillis() - lastTurnAt) );
				while (active && System.currentTimeMillis() < deadline){
					try {
						Thread.sleep( 25L );
					} catch (InterruptedException e){
						Thread.currentThread().interrupt();
						finish( false );
						return true;
					}
				}
				if (!active){
					//节拍期间被切屏/死亡/打断结算：本 Actor 已无必要继续
					Actor.remove( this );
					return true;
				}
				lastTurnAt = System.currentTimeMillis();

				// 消耗英雄 1 回合：世界正常推进，玩家操作由 interfaceBlockingHero 拦截
				hero.spendAndNext( 1f );
				// 回合内可能死亡/换层/被打断：必须先复核，否则会把「完成」效果应用到错误场景
				if (!active){
					Actor.remove( this );
					return true;
				}
				if (!hero.isAlive() || Dungeon.hero != hero || Dungeon.level != startedLevel){
					finish( false );
					return true;
				}

				// 每回合回复 10% 最大生命
				int heal = Math.max( 1, Math.round( hero.HT * 0.10f ) );
				if (hero.HP < hero.HT){
					hero.HP = Math.min( hero.HT, hero.HP + heal );
					if (hero.sprite != null){
						hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "+" + heal, FloatingText.HEALING );
					}
				}

				remaining--;
				if (remaining <= 0){
					finish( true );
					return true;
				}

				spend( 1f );
				return true;
			} catch (Throwable t){
				//任何异常都强制中止，绝不让黑幕/输入锁死
				com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
				try {
					finish( false );
				} finally {
					Actor.remove( this );
				}
				return true;
			}
		}
	}

	/** 读档兜底标记：随英雄存档；正常结束时移除。 */
	public static class Marker extends Buff {

		private int sourceId = -1;
		private boolean eventEx = false;
		private boolean hilo = false;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.NONE;
		}

		@Override
		public String name(){
			return "榨干仪式";
		}

		@Override
		public String desc(){
			return "";
		}

		private static final String SOURCE_ID = "drain_source_id";
		private static final String EVENT_EX = "drain_event_ex";
		private static final String HILO = "drain_hilo";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( SOURCE_ID, sourceId );
			bundle.put( EVENT_EX, eventEx );
			bundle.put( HILO, hilo );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			sourceId = bundle.getInt( SOURCE_ID );
			eventEx = bundle.getBoolean( EVENT_EX );
			hilo = bundle.getBoolean( HILO );
		}
	}
}

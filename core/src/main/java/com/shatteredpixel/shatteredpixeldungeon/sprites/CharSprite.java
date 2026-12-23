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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.DarkBlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.EmoIcon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.GlowBlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShieldHalo;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.TorchHalo;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RageParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.CharHealthIndicator;
import com.watabou.glwrap.Matrix;
import com.watabou.glwrap.Vertexbuffer;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.nio.Buffer;
import java.util.HashSet;

public class CharSprite extends MovieClip implements Tweener.Listener, MovieClip.Listener {
	
	// Color constants for floating text
	public static final int DEFAULT		= 0xFFFFFF;
	public static final int POSITIVE	= 0x00FF00;
	public static final int NEGATIVE	= 0xFF0000;
	public static final int WARNING		= 0xFF8800;
	public static final int NEUTRAL		= 0xFFFF00;

	//伤害飘字专用颜色：普通伤害淡红，暴击伤害纯红
	public static final int DMG_NORMAL	= 0xFF6B6B;
	public static final int DMG_CRIT	= 0xFF0000;
	
	public static final float DEFAULT_MOVE_INTERVAL = 0.1f;
	private static float moveInterval = DEFAULT_MOVE_INTERVAL;
	private static final float FLASH_INTERVAL	= 0.05f;

	//the amount the sprite is raised from flat when viewed in a raised perspective
	protected float perspectiveRaise    = 6 / 16f; //6 pixels

	//the width and height of the shadow are a percentage of sprite size
	//offset is the number of pixels the shadow is moved down or up (handy for some animations)
	protected boolean renderShadow  = false;
	protected float shadowWidth     = 1.2f;
	protected float shadowHeight    = 0.25f;
	protected float shadowOffset    = 0.25f;

	/** 血条纵向回调像素数：帧高大于常规 16px 的精灵（如雪原千足虫 24px 帧）用它把血条贴回怪物身上。 */
	public float healthBarOffset    = 0f;

	public boolean visibleOutOfFFOV = false;

	public enum State {
		BURNING, LEVITATING, INVISIBLE, PARALYSED, FROZEN, ILLUMINATED, CHILLED, DARKENED, MARKED, HEALING, SHIELDED, HEARTS, GLOWING, AURA, UNYIELDING, CHARGING, SHADOWSTEP, DARKSHIELD, RAGE
	}
	
	// Remember only internal sprite asset names, so the ledger can safely show
	// a still after the actor dies without constructing an actor or rolling RNG.
	private String ledgerSheet;

	@Override
	public void texture(Object tx) {
		super.texture(tx);
		ledgerSheet = tx instanceof String && ((String) tx).startsWith("sprites/") ? (String) tx : null;
	}

	public String ledgerSheet() { return ledgerSheet; }

	public int[] ledgerCrop() {
		if (texture == null || idle == null || idle.frames == null || idle.frames.length == 0) return null;
		com.watabou.utils.RectF f = idle.frames[0];
		if (f == null) return null;
		return new int[]{Math.round(f.left * texture.width), Math.round(f.top * texture.height),
				Math.round(f.width() * texture.width), Math.round(f.height() * texture.height)};
	}

	protected Animation idle;
	protected Animation run;
	protected Animation attack;
	protected Animation operate;
	protected Animation zap;
	protected Animation die;
	
	protected Callback animCallback;

	//【2026-11-02 卡死根因】attack/operate/zap/read 共用这一个收尾回调槽，后播的动画直接覆盖。
	//被顶掉的那条往往是「动作已结算完、只差结束回合」的回调（读卷轴/喝药/开箱），一丢英雄就停在
	//ready=false、curAction=null，而渲染线程的唤醒闸看的是 processing()（current != null）——
	//闸永远关着，actor 线程睡死，整局冻结到 5 秒看门狗才被强制解开。
	//玩家 2026-11-02 日志里 34 次卡死全是这个签名，其中 22 次 cd=1.0（正好是读卷轴/喝药的耗时）。
	//做法：覆盖前先把没执行的旧回调跑掉。只对英雄生效（怪物侧行为零变化）；
	//补跑期间再被覆盖不再接管，避免连环递归。
	private boolean drainingAnimCallback = false;

	/** 覆盖 animCallback 之前调用：把还没执行的收尾回调立刻跑掉，避免被新动画顶丢。 */
	protected void keepPendingAnimCallback() {
		if (drainingAnimCallback || !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)) return;
		Callback pending = animCallback;
		animCallback = null;
		if (pending == null) return;
		drainingAnimCallback = true;
		try {
			pending.call();
		} catch (Throwable t) {
			com.watabou.noosa.Game.reportException( t );
		} finally {
			drainingAnimCallback = false;
		}
	}

	protected PosTweener motion;
	
	protected Emitter burning;
	protected Emitter chilled;
	protected Emitter marked;
	protected Emitter levitation;
	protected Emitter healing;
	protected Emitter hearts;
	protected Emitter unyielding;
	protected Emitter charging;
	protected Emitter shadowstep;
	protected Emitter darkshield;
	protected Emitter rage;
	
	protected IceBlock iceBlock;
	protected DarkBlock darkBlock;
	protected GlowBlock glowBlock;
	protected TorchHalo light;
	protected ShieldHalo shield;
	private ShieldHalo chessWitchBarrier;
	protected AlphaTweener invisible;
	protected Flare aura;
	
	protected EmoIcon emo;
	protected CharHealthIndicator health;

	private Tweener jumpTweener;
	private Callback jumpCallback;

	protected float flashTime = 0;
	
	protected boolean sleeping = false;

	public Char ch;

	//used to prevent the actor associated with this sprite from acting until movement completes
	public volatile boolean isMoving = false;
	
	public CharSprite() {
		super();
		listener = this;
	}
	
	@Override
	public void play(Animation anim) {
		//Shouldn't interrupt the dieing animation
		if (curAnim == null || curAnim != die) {
			super.play(anim);
		}
	}
	
	//intended to be used for placing a character in the game world
	public void link( Char ch ) {
		linkVisuals( ch );
		
		this.ch = ch;
		ch.sprite = this;
		
		place( ch.pos );
		turnTo( ch.pos, Random.Int( Dungeon.level.length() ) );
		renderShadow = true;
		
		if (ch != Dungeon.hero) {
			if (health == null) {
				health = new CharHealthIndicator(ch);
			} else {
				health.target(ch);
			}
		}

		ch.updateSpriteState();
	}

	@Override
	public void destroy() {
		//愤怒粒子：随精灵销毁一并清除（否则会在原地持续发射不消失）
		if (rage != null){
			rage.on = false;
			rage.killAndErase();
			rage = null;
		}
		super.destroy();
		if (ch != null && ch.sprite == this){
			ch.sprite = null;
		}
	}

	//used for just updating a sprite based on a given character, not linking them or placing in the game
	public void linkVisuals( Char ch ){
		//do nothin by default
	}
	
	public PointF worldToCamera( int cell ) {
		
		final int csize = DungeonTilemap.SIZE;
		
		return new PointF(
			PixelScene.align(Camera.main, ((cell % Dungeon.level.width()) + 0.5f) * csize - width() * 0.5f),
			PixelScene.align(Camera.main, ((cell / Dungeon.level.width()) + 1.0f) * csize - height() - csize * perspectiveRaise)
		);
	}
	
	public void place( int cell ) {
		//闪避特效：定位到新格前先终止闪避动画，避免坐标冲突
		cancelDodgeFx( false );
		point( worldToCamera( cell ) );
	}
	
	public void showStatus( int color, String text, Object... args ) {
		showStatusWithIcon(color, text, FloatingText.NO_ICON, args);
	}

	public void showStatusWithIcon( int color, String text, int icon, Object... args ) {
		showStatusInternal(color, text, icon, false, args);
	}

	//暴击飘字：更红的颜色 + 弹出/弹簧上飘放大/缩小淡出动画
	public void showCritStatusWithIcon( int color, String text, int icon, Object... args ) {
		showStatusInternal(color, text, icon, true, args);
	}

	//伤害飘字：按「伤害显示模式」设置选择动画（默认/暴击沿用原样式，RPG/掉落式走新动画）
	public void showDamageStatusWithIcon( int color, String text, int icon, int dmgValue, boolean crit, Object... args ) {
		int mode = SPDSettings.damageDisplayMode();
		if (mode == 0){
			//默认模式：暴击沿用原有暴击动画，其余为普通飘字
			showStatusInternal(color, text, icon, crit, args);
			return;
		}
		if (visible) {
			if (args.length > 0) {
				text = Messages.format( text, args );
			}
			float x = destinationCenter().x;
			float y = destinationCenter().y - height()/2f;
			int pos = DungeonTilemap.worldToTile(x, y + height(), Dungeon.level.width());
			//RPG 用格子坐标做同格散布计数；掉落式为物理弹跳，无需堆叠
			int key = (mode == 1 && ch != null) ? pos : -1;
			FloatingText.showDamageMode( x, y, key, text, color, icon, true, mode, dmgValue );
		}
	}

	private void showStatusInternal( int color, String text, int icon, boolean crit, Object... args ) {
		if (visible) {
			if (args.length > 0) {
				text = Messages.format( text, args );
			}
			float x = destinationCenter().x;
			float y = destinationCenter().y - height()/2f;
			int pos = DungeonTilemap.worldToTile(x, y + height(), Dungeon.level.width());
			if (ch != null) {
				FloatingText.show( x, y, pos, text, color, icon, true, crit );
			} else {
				FloatingText.show( x, y, -1, text, color, icon, true, crit );
			}
		}
	}
	
	public void idle() {
		//英雄的 attack/operate 靠动画播完收尾；被 idle()（换装/其它演出）打断时补一次收尾，
		//否则英雄停在 ready=false、curAction=null，actor 线程永久等待（BUG 066 死区族）。
		finishInterruptedActionAnim();
		play(idle);
	}

	/** 英雄在 attack/operate 未播完时被 idle() 打断 → 立即补跑该动作的收尾，避免永久 busy。 */
	private void finishInterruptedActionAnim() {
		if (drainingAnimCallback || !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)) return;

		if (animCallback != null) {
			keepPendingAnimCallback();
			return;
		}
		if (curAnim != null && !finished && (curAnim == attack || curAnim == operate)) {
			Animation interrupted = curAnim;
			drainingAnimCallback = true;
			try {
				if (interrupted == operate) {
					ch.onOperateComplete();
				} else {
					ch.onAttackComplete();
				}
			} catch (Throwable t) {
				com.watabou.noosa.Game.reportException(t);
			} finally {
				drainingAnimCallback = false;
			}
		}
	}

	//闪避特效相关字段：正在播放的闪避补间 + 动画起始坐标（用于取消时还原）
	private Tweener dodgeTweener = null;
	private PointF dodgeStart = null;
	//保底：闪避动画开始时的透明度（用于还原）+「透明度曾...被闪避动画改动、尚未还原」标记
	private float dodgeStartAlpha = 1f;
	private boolean dodgeAlphaActive = false;

	/**
	 * 闪避特效：英雄触发「纯闪避」时播放。透明度降到 50%，并向「远离攻击者」的方向挪半格再返回。
	 * 纯表现动画——逻辑格(ch.pos)不变，动画结束精确还原；总时长 0.3s（< 0.5s）；动画进行中再次触发直接忽略（多段闪避只播一个）。
	 * @param attackerPos 攻击者所在格，用于计算「朝后」= 远离攻击者的方向
	 */
	public void playDodgeFx( int attackerPos ) {
		if (!SPDSettings.dodgeAnimation()) return;
		if (ch == null || parent == null || !visible) return;
		if (dodgeTweener != null) return; //动画进行中 → 多段闪避只播一个

		int w = Dungeon.level.width();
		if (w <= 0) return;
		float ax = (attackerPos % w) + 0.5f;
		float ay = (attackerPos / w) + 0.5f;
		float hx = (ch.pos % w) + 0.5f;
		float hy = (ch.pos / w) + 0.5f;
		float dx = hx - ax, dy = hy - ay;
		float len = (float)Math.sqrt( dx * dx + dy * dy );
		if (len < 0.01f) return; //与攻击者同格 → 不播

		float step = DungeonTilemap.SIZE * 0.5f; //半格
		PointF start = point();
		//2026-11-01 修复「移动中闪避 → 贴图停在旧格、逻辑位置已在新格」：
		//走路/跳跃补间进行中时坐标归那条补间管，闪避再逐帧写坐标就是两个补间抢帧；
		//而闪避结束又会「精确还原」到起步坐标（此时起步坐标还在半路上）→ 贴图被拽回旧格。
		//移动中只做透明度表现，坐标完全交给走路/跳跃补间。
		boolean animPos = !isMoving && motion == null && jumpTweener == null;
		PointF back = animPos ? new PointF( start.x + dx / len * step, start.y + dy / len * step ) : start;
		float startAlpha = alpha();
		dodgeStartAlpha = startAlpha;
		dodgeAlphaActive = true;

		dodgeStart = animPos ? start : null; //没接管坐标 → 取消时也不用还原坐标
		DodgeTweener t = new DodgeTweener( this, start, back, startAlpha, Math.min( 0.5f, startAlpha ), 0.3f, animPos );
		t.listener = new Tweener.Listener() {
			@Override
			public void onComplete( Tweener tweener ) {
				//保底：动画正常结束时精确还原透明度（与坐标一样回到起始值）
				alpha( dodgeStartAlpha );
				dodgeAlphaActive = false;
				dodgeTweener = null;
				dodgeStart = null;
			}
		};
		dodgeTweener = t;
		parent.add( t );
	}

	//终止闪避特效并（可选）还原起始坐标，避免与移动/跳跃补间同时改坐标而打架。
	//2026-10-15 修复：无论是否还原坐标，都必须把被闪避动画压低的**透明度还原**——
	//原实现只还原坐标、不还原 alpha，导致"闪避被打断（place/move/jump）后角色一直是半透明"。
	private void cancelDodgeFx( boolean restore ) {
		if (dodgeTweener != null){
			dodgeTweener.killAndErase();
			dodgeTweener = null;
		}
		if (restore && dodgeStart != null) point( dodgeStart );
		//保底：还原透明度（仅在曾...被闪避动画改动过时才动，避免影响其它 alpha 效果）
		if (dodgeAlphaActive){
			alpha( dodgeStartAlpha );
			dodgeAlphaActive = false;
		}
		dodgeStart = null;
	}

	//闪避特效补间：alpha 与坐标按 0→1→0 三角曲线（progress=0.5 时到最远/最透明），结束精确还原
	private static class DodgeTweener extends Tweener {
		private final CharSprite sprite;
		private final PointF start, back;
		private final float startAlpha, midAlpha;
		//是否由本补间驱动坐标：走路/跳跃补间在场时为 false（只改透明度，绝不写坐标）
		private final boolean movePos;
		DodgeTweener( CharSprite sprite, PointF start, PointF back, float startAlpha, float midAlpha, float time, boolean movePos ) {
			super( sprite, time );
			this.sprite = sprite;
			this.start = start;
			this.back = back;
			this.startAlpha = startAlpha;
			this.midAlpha = midAlpha;
			this.movePos = movePos;
		}
		@Override
		protected void updateValues( float progress ) {
			float t = progress < 0.5f ? progress * 2f : (1f - progress) * 2f;
			if (movePos) sprite.point( PointF.inter( start, back, t ) );
			sprite.alpha( startAlpha + (midAlpha - startAlpha) * t );
		}
	}

	public void move( int from, int to ) {
		//闪避特效：移动前终止闪避动画并还原坐标，避免两个补间同时改坐标
		cancelDodgeFx( true );
		turnTo( from , to );

		play( run );
		
		motion = new PosTweener( this, worldToCamera( to ), moveInterval );
		motion.listener = this;
		// The render thread may finish as soon as add() publishes the tweener.
		// Set the waiting flag first, so completion cannot be overwritten afterward.
		isMoving = true;
		parent.add( motion );
		
		if (visible && Dungeon.level.water[from] && !ch.flying) {
			GameScene.ripple( from );
		}

	}
	
	public static void setMoveInterval( float interval){
		moveInterval = interval;
	}
	
	//returns where the center of this sprite will be after it completes any motion in progress
	public PointF destinationCenter(){
		PosTweener motion = this.motion;
		if (motion != null && motion.elapsed >= 0){
			return new PointF(motion.end.x + width()/2f, motion.end.y + height()/2f);
		} else {
			return center();
		}
	}
	
	public void interruptMotion() {
		if (motion != null) {
			motion.stop(false);
		}
	}
	
	public void attack( int cell ) {
		attack( cell, null );
	}
	
	public synchronized void attack( int cell, Callback callback ) {
		keepPendingAnimCallback();
		animCallback = callback;
		turnTo( ch.pos, cell );
		play( attack );
	}
	
	public void operate( int cell ) {
		operate( cell, null );
	}
	
	public synchronized void operate( int cell, Callback callback ) {
		keepPendingAnimCallback();
		animCallback = callback;
		turnTo( ch.pos, cell );
		play( operate );
	}
	
	public void zap( int cell ) {
		zap( cell, null );
	}
	
	public synchronized void zap( int cell, Callback callback ) {
		keepPendingAnimCallback();
		animCallback = callback;
		turnTo( ch.pos, cell );
		play( zap );
	}

	/**
	 * 是否正在播「收尾事件型」动画（attack / operate 且**还没播完**）。
	 *
	 * 供观察者模式的卡死兜底使用（GameScene.update）：挂在身上的非 Move 动作
	 * （Attack / OpenChest / Unlock）靠这两个动画的完成事件收尾——
	 * 只要这两个动画**还在播**，完成事件就一定会来（非循环动画必然播完），兜底应当等它；
	 * 一旦这两个动画**不在播了**（被别的动作覆盖 / idle() 打断 / 残留 animCallback 劫持，
	 * 见 BUG 066 死区1），完成事件就永远回不来，兜底必须立刻解开而不是白冻 8 秒。
	 */
	public boolean awaitingCompletionAnim() {
		return curAnim != null && !finished && (curAnim == attack || curAnim == operate);
	}

	public void turnTo( int from, int to ) {
		int fx = from % Dungeon.level.width();
		int tx = to % Dungeon.level.width();
		if (tx > fx) {
			flipHorizontal = false;
		} else if (tx < fx) {
			flipHorizontal = true;
		}
	}

	public void jump( int from, int to, Callback callback ) {
		float distance = Math.max( 1f, Dungeon.level.trueDistance( from, to ));
		jump( from, to, distance * 2, distance * 0.1f, callback );
	}

	public void jump( int from, int to, float height, float duration,  Callback callback ) {
		//闪避特效：跳跃前终止闪避动画并还原坐标，避免两个补间同时改坐标
		cancelDodgeFx( true );
		jumpCallback = callback;

		jumpTweener = new JumpTweener( this, worldToCamera( to ), height, duration );
		jumpTweener.listener = this;
		parent.add( jumpTweener );

		turnTo( from, to );
	}

	public void die() {
		sleeping = false;
		processStateRemoval( State.PARALYSED );
		play( die );

		hideEmo();
		
		if (health != null){
			health.killAndErase();
		}
	}
	
	public Emitter emitter() {
		Emitter emitter = GameScene.emitter();
		if (emitter != null) emitter.pos( this );
		return emitter;
	}
	
	public Emitter centerEmitter() {
		Emitter emitter = GameScene.emitter();
		if (emitter != null) emitter.pos( center() );
		return emitter;
	}
	
	public Emitter bottomEmitter() {
		Emitter emitter = GameScene.emitter();
		if (emitter != null) emitter.pos( x, y + height, width, 0 );
		return emitter;
	}
	
	public void burst( final int color, int n ) {
		if (visible) {
			Splash.at( center(), color, n );
		}
	}
	
	public void bloodBurstA( PointF from, int damage ) {
		if (visible) {
			PointF c = center();
			int n = (int)Math.min( 9 * Math.sqrt( (double)damage / ch.HT ), 9 );
			Splash.at( c, PointF.angle( from, c ), 3.1415926f / 2, blood(), n );
		}
	}

	public int blood() {
		return 0xFFBB0000;
	}
	
	public void flash() {
		ra = ba = ga = 1f;
		flashTime = FLASH_INTERVAL;
	}

	private final HashSet<State> stateAdditions = new HashSet<>();

	public void add( State state ) {
		//instant as it just changes an animation property that will get read later
		if (state == State.PARALYSED){
			paused = true;
		} else {
			synchronized (State.class) {
				stateRemovals.remove(state);
				stateAdditions.add(state);
			}
		}
	}

	private int auraColor = 0;
	private int auraRays = 0;

	//Aura needs color and ray count data too
	public void aura( int color, int nRays ){
		add(State.AURA);
		auraColor = color;
		auraRays = nRays;
	}

	//认真一拳蓄力粒子的发射间隔，层数越多间隔越短（越浓）
	private float chargeInterval = 0.15f;

	/**
	 * 认真一拳蓄力粒子：stacks>0 时在角色身上持续冒金色光粒，
	 * 层数越多粒子越浓；stacks<=0 时停止。
	 */
	public void seriousCharge( int stacks ){
		if (stacks > 0){
			chargeInterval = Math.max( 0.03f, 0.15f - (stacks - 1) * 0.012f );
			add( State.CHARGING );
		} else {
			remove( State.CHARGING );
		}
	}

	/**
	 * 亡灵术士暗影步武装粒子：armed=true 持续冒紫色漂浮光粒，false 停止。
	 */
	public void setShadowStep( boolean armed ){
		if (armed){
			add( State.SHADOWSTEP );
		} else {
			remove( State.SHADOWSTEP );
		}
	}

	/**
	 * 亡灵术士黑暗之盾武装粒子：armed=true 持续冒黑色漂浮粒子（浓度 0.15 秒/粒），false 停止。
	 */
	public void setDarkShield( boolean armed ){
		if (armed){
			add( State.DARKSHIELD );
		} else {
			remove( State.DARKSHIELD );
		}
	}

	//BOSS词条「愤怒」当前层数（0 = 无粒子）
	private int rageStacks = 0;

	/**
	 * BOSS词条「愤怒」粒子：stacks&gt;0 时在角色身上持续冒红色怒气光粒并向上扩散，
	 * 层数越高粒子越密；stacks&lt;=0 时停止。
	 */
	public void setRageStacks( int stacks ){
		if (stacks < 0) stacks = 0;
		if (stacks == rageStacks) return; //层数未变则不重建 emitter（避免每帧重置发射计时）
		rageStacks = stacks;
		if (stacks > 0){
			add( State.RAGE );
		} else {
			remove( State.RAGE );
		}
	}

	/** 愤怒粒子发射间隔：层数越高间隔越短（越密），最密封顶 0.05 秒/粒。 */
	private static float rageInterval( int stacks ){
		return Math.max( 0.05f, 0.20f - stacks * 0.0075f );
	}

	protected synchronized void processStateAddition( State state ) {
		switch (state) {
			case BURNING:
				if (burning != null) burning.on = false;
				burning = emitter();
				burning.pour(FlameParticle.FACTORY, 0.06f);
				if (visible) {
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				}
				break;
			case LEVITATING:
				if (levitation != null) levitation.on = false;
				levitation = emitter();
				levitation.pour(Speck.factory(Speck.JET), 0.02f);
				break;
			case INVISIBLE:
				if (invisible != null) invisible.killAndErase();
				invisible = new AlphaTweener(this, 0.4f, 0.4f);
				if (parent != null) {
					parent.add(invisible);
				} else
					alpha(0.4f);
				break;
			case PARALYSED:
				paused = true;
				break;
			case FROZEN:
				if (iceBlock != null) iceBlock.killAndErase();
				iceBlock = IceBlock.freeze(this);
				break;
			case ILLUMINATED:
				if (light != null) light.putOut();
				GameScene.effect(light = new TorchHalo(this));
				break;
			case CHILLED:
				if (chilled != null) chilled.on = false;
				chilled = emitter();
				chilled.pour(SnowParticle.FACTORY, 0.1f);
				break;
			case DARKENED:
				if (darkBlock != null) darkBlock.killAndErase();
				darkBlock = DarkBlock.darken(this);
				break;
			case MARKED:
				if (marked != null) marked.on = false;
				marked = emitter();
				marked.pour(ShadowParticle.UP, 0.1f);
				break;
			case HEALING:
				if (healing != null) healing.on = false;
				healing = emitter();
				healing.pour(Speck.factory(Speck.HEALING), 0.5f);
				break;
			case SHIELDED:
				if (shield != null) shield.killAndErase();
				GameScene.effect(shield = new ShieldHalo(this));
				break;
			case HEARTS:
				if (hearts != null) hearts.on = false;
				hearts = emitter();
				hearts.pour(Speck.factory(Speck.HEART), 0.5f);
				break;
			case GLOWING:
				if (glowBlock != null) glowBlock.killAndErase();
				glowBlock = GlowBlock.lighten(this);
				break;
			case AURA:
				if (aura != null)   aura.killAndErase();
				float size = Math.max(width(), height());
				size = Math.max(size+4, 16);
				aura = new Flare(auraRays, size);
				aura.angularSpeed = 90;
				aura.color(auraColor, true);
				aura.visible = visible;

				if (parent != null) {
					aura.show(this, 0);
				}
				break;
			case UNYIELDING:
			if (unyielding != null) unyielding.on = false;
			unyielding = emitter();
			unyielding.pour(Speck.factory(Speck.RED_LIGHT), 0.15f);
			break;
		case CHARGING:
			if (charging != null) charging.on = false;
			charging = emitter();
			charging.pour(Speck.factory(Speck.YELLOW_LIGHT), chargeInterval);
			break;
		case SHADOWSTEP:
			if (shadowstep != null) shadowstep.on = false;
			shadowstep = emitter();
			shadowstep.pour(PurpleParticle.MISSILE, 0.12f);
			break;
		case DARKSHIELD:
			if (darkshield != null) darkshield.on = false;
			darkshield = emitter();
			darkshield.pour(ShadowParticle.CURSE, 0.15f);
			break;
		case RAGE:
			if (rage != null) rage.on = false;
			rage = emitter();
			if (rage != null) rage.pour( RageParticle.UP, rageInterval( rageStacks ) );
			break;
	}
	}

	private final HashSet<State> stateRemovals = new HashSet<>();

	public void remove( State state ) {
		//instant as it just changes an animation property that will get read later
		if (state == State.PARALYSED){
			paused = false;
		} else {
			synchronized (State.class) {
				stateAdditions.remove(state);
				stateRemovals.add(state);
			}
		}
	}

	public void clearAura(){
		remove(State.AURA);
	}

	protected synchronized void processStateRemoval( State state ) {
		switch (state) {
			case BURNING:
				if (burning != null) {
					burning.on = false;
					burning = null;
				}
				break;
			case LEVITATING:
				if (levitation != null) {
					levitation.on = false;
					levitation = null;
				}
				break;
			case INVISIBLE:
				if (invisible != null) {
					invisible.killAndErase();
					invisible = null;
				}
				alpha(1f);
				break;
			case PARALYSED:
				paused = false;
				break;
			case FROZEN:
				if (iceBlock != null) {
					iceBlock.melt();
					iceBlock = null;
				}
				break;
			case ILLUMINATED:
				if (light != null) {
					light.putOut();
					light = null;
				}
				break;
			case CHILLED:
				if (chilled != null) {
					chilled.on = false;
					chilled = null;
				}
				break;
			case DARKENED:
				if (darkBlock != null) {
					darkBlock.lighten();
					darkBlock = null;
				}
				break;
			case MARKED:
				if (marked != null) {
					marked.on = false;
					marked = null;
				}
				break;
			case HEALING:
				if (healing != null) {
					healing.on = false;
					healing = null;
				}
				break;
			case SHIELDED:
				if (shield != null) {
					shield.putOut();
				}
				break;
			case HEARTS:
				if (hearts != null) {
					hearts.on = false;
					hearts = null;
				}
				break;
			case GLOWING:
				if (glowBlock != null){
					glowBlock.darken();
					glowBlock = null;
				}
				break;
			case AURA:
				if (aura != null){
					aura.killAndErase();
					aura = null;
				}
				break;
			case UNYIELDING:
			if (unyielding != null) {
				unyielding.on = false;
				unyielding = null;
			}
			break;
		case CHARGING:
			if (charging != null) {
				charging.on = false;
				charging = null;
			}
			break;
	case SHADOWSTEP:
		if (shadowstep != null) {
			shadowstep.on = false;
			shadowstep = null;
		}
		break;
	case DARKSHIELD:
		if (darkshield != null) {
			darkshield.on = false;
			darkshield = null;
		}
		break;
	case RAGE:
		if (rage != null) {
			rage.on = false;
			rage = null;
		}
		break;
	}
	}
	
	@Override
	public void update() {
		if (com.shatteredpixel.shatteredpixeldungeon.ChessKit.witchBarrier(ch)) {
			if (chessWitchBarrier == null) {
				chessWitchBarrier = new ShieldHalo(this);
				chessWitchBarrier.hardlight(0xD4ABFF);
				GameScene.effect(chessWitchBarrier);
			}
		} else if (chessWitchBarrier != null) {
			chessWitchBarrier.killAndErase();
			chessWitchBarrier = null;
		}
		if (paused && ch != null && curAnim != null && !curAnim.looped && !finished){
			listener.onComplete(curAnim);
			finished = true;
		}
		
		super.update();

		//闪避特效保底（2026-10-15）：补间已不在（被打断 / 回调丢失）但透明度仍被闪避动画压着 → 强制还原。
		//只在"曾...被闪避动画改动过且未还原"时触发，不影响其它任何 alpha 效果。
		if (dodgeTweener == null && dodgeAlphaActive){
			alpha( dodgeStartAlpha );
			dodgeAlphaActive = false;
		}
		
		if (flashTime > 0 && (flashTime -= Game.elapsed) <= 0) {
			resetColor();
		}

		synchronized (State.class) {
			for (State s : stateAdditions) {
				processStateAddition(s);
			}
			stateAdditions.clear();
			for (State s : stateRemovals) {
				processStateRemoval(s);
			}
			stateRemovals.clear();
		}

		if (burning != null) {
			burning.visible = visible;
		}
		if (levitation != null) {
			levitation.visible = visible;
		}
		if (iceBlock != null) {
			iceBlock.visible = visible;
		}
		if (light != null) {
			light.visible = visible;
		}
		if (chilled != null) {
			chilled.visible = visible;
		}
		if (darkBlock != null) {
			darkBlock.visible = visible;
		}
		if (marked != null) {
			marked.visible = visible;
		}
		if (healing != null) {
			healing.visible = visible;
		}
		if (hearts != null) {
			hearts.visible = visible;
		}
		if (shadowstep != null) {
			shadowstep.visible = visible;
		}
		if (rage != null) {
			rage.visible = visible;
		}
		//shield fx updates its own visibility
		if (aura != null) {
			if (aura.parent == null) {
				aura.show(this, 0);
			}
			aura.visible = visible;
			aura.point(center());
		}
		if (glowBlock != null){
			glowBlock.visible =visible;
		}

		if (sleeping) {
			showSleep();
		} else {
			hideSleep();
		}
		synchronized (EmoIcon.class) {
			if (emo != null && emo.alive) {
				emo.visible = visible;
			}
		}
	}
	
	@Override
	public void resetColor() {
		super.resetColor();
		if (invisible != null){
			alpha(0.4f);
		}
	}
	
	public void showSleep() {
		synchronized (EmoIcon.class) {
			if (!(emo instanceof EmoIcon.Sleep)) {
				if (emo != null) {
					emo.killAndErase();
				}
				emo = new EmoIcon.Sleep(this);
				emo.visible = visible;
			}
		}
		idle();
	}
	
	public void hideSleep() {
		synchronized (EmoIcon.class) {
			if (emo instanceof EmoIcon.Sleep) {
				emo.killAndErase();
				emo = null;
			}
		}
	}
	
	public void showAlert() {
		synchronized (EmoIcon.class) {
			if (!(emo instanceof EmoIcon.Alert)) {
				if (emo != null) {
					emo.killAndErase();
				}
				emo = new EmoIcon.Alert(this);
				emo.visible = visible;
			}
		}
	}
	
	public void hideAlert() {
		synchronized (EmoIcon.class) {
			if (emo instanceof EmoIcon.Alert) {
				emo.killAndErase();
				emo = null;
			}
		}
	}

	public void showInvestigate() {
		synchronized (EmoIcon.class) {
			if (!(emo instanceof EmoIcon.Investigate)) {
				if (emo != null) {
					emo.killAndErase();
				}
				emo = new EmoIcon.Investigate(this);
				emo.visible = visible;
			}
		}
	}

	public void hideInvestigate() {
		synchronized (EmoIcon.class) {
			if (emo instanceof EmoIcon.Investigate) {
				emo.killAndErase();
				emo = null;
			}
		}
	}
	
	public void showLost() {
		synchronized (EmoIcon.class) {
			if (!(emo instanceof EmoIcon.Lost)) {
				if (emo != null) {
					emo.killAndErase();
				}
				emo = new EmoIcon.Lost(this);
				emo.visible = visible;
			}
		}
	}
	
	public void hideLost() {
		synchronized (EmoIcon.class) {
			if (emo instanceof EmoIcon.Lost) {
				emo.killAndErase();
				emo = null;
			}
		}
	}

	public void hideEmo(){
		synchronized (EmoIcon.class) {
			if (emo != null) {
				emo.killAndErase();
				emo = null;
			}
		}
	}
	
	@Override
	public void kill() {
		if (chessWitchBarrier != null) {
			chessWitchBarrier.killAndErase();
			chessWitchBarrier = null;
		}
		super.kill();
		
		hideEmo();
		
		for( State s : State.values()){
			processStateRemoval(s);
		}
		
		if (health != null){
			health.killAndErase();
		}
	}

	private float[] shadowMatrix = new float[16];

	@Override
	protected void updateMatrix() {
		super.updateMatrix();
		Matrix.copy(matrix, shadowMatrix);
		Matrix.translate(shadowMatrix,
				(width * (1f - shadowWidth)) / 2f,
				(height * (1f - shadowHeight)) + shadowOffset);
		Matrix.scale(shadowMatrix, shadowWidth, shadowHeight);
	}

	@Override
	public void draw() {
		if (texture == null || (!dirty && buffer == null))
			return;

		if (renderShadow) {
			if (dirty) {
				((Buffer)verticesBuffer).position(0);
				verticesBuffer.put(vertices);
				if (buffer == null)
					buffer = new Vertexbuffer(verticesBuffer);
				else
					buffer.updateVertices(verticesBuffer);
				dirty = false;
			}

			NoosaScript script = script();

			texture.bind();

			script.camera(camera());

			updateMatrix();

			script.uModel.valueM4(shadowMatrix);
			script.lighting(
					0, 0, 0, am * .6f,
					0, 0, 0, aa * .6f);

			script.drawQuad(buffer);
		}

		super.draw();

	}

	@Override
	public void onComplete( Tweener tweener ) {
		if (tweener == jumpTweener) {

			if (visible && Dungeon.level.water[ch.pos] && !ch.flying) {
				GameScene.ripple( ch.pos );
			}
			if (jumpCallback != null) {
				jumpCallback.call();
			}
			GameScene.sortMobSprites();

		} else if (tweener == motion) {

			synchronized (this) {
				isMoving = false;

				motion.killAndErase();
				motion = null;
				try {
					ch.onMotionComplete();
					GameScene.sortMobSprites();
				} finally {
					notifyAll();
				}
			}

		}
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		
		if (animCallback != null) {
			Callback executing = animCallback;
			animCallback = null;
			executing.call();
		} else {
			
			if (anim == attack) {
				
				idle();
				ch.onAttackComplete();
				
			} else if (anim == operate) {
				
				idle();
				ch.onOperateComplete();
				
			}
			
		}
	}

	private static class JumpTweener extends Tweener {

		public CharSprite visual;

		public PointF start;
		public PointF end;

		public float height;

		public JumpTweener( CharSprite visual, PointF pos, float height, float time ) {
			super( visual, time );

			this.visual = visual;
			start = visual.point();
			end = pos;

			this.height = height;
		}

		@Override
		protected void updateValues( float progress ) {
			float hVal = -height * 4 * progress * (1 - progress);
			visual.point( PointF.inter( start, end, progress ).offset( 0, hVal ) );
			visual.shadowOffset = 0.25f - hVal*0.8f;
		}
	}
}

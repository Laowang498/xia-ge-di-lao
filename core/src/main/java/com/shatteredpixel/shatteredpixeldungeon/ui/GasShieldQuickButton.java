/*
 * 罡气护符「摧毁陷阱」主动键
 *
 * 2026-11-16 玩家口径：罡气护符的主动触发键也要像「天赋主动技」一样可自由调整位置。
 * 因此从 ActionIndicator（右上角固定标签）拆出来，改为 Toolbar 内的独立快捷键：
 *   - 20×24 金色像素键，与 TalentQuickButton / PetSkillButton 同款；
 *   - 默认竖排在右下角背包按钮上方（由 Toolbar.layoutTalentButtons 统一排版）；
 *   - 长按 1 秒出现进度条、满 3 秒进入拖动；拖到任意无 UI 处松手固定；
 *     拖回底部工具栏带 = 恢复默认竖排；非法落点回弹；
 *   - 位置随本局存档持久化（同天赋快捷键），新开一局恢复默认。
 *
 * 功能不变：仅护盾存在时显示，点击执行「摧毁陷阱」；护盾炸裂进入冷却后按钮收起，
 * 冷却剩余回合仍由 Buff 图标显示。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShadowStepEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;

public class GasShieldQuickButton extends Button {

	//与天赋快捷键同尺寸（toolbar.png 段落 24 高，宽度同背包键）
	public static final int W = 20;
	public static final int H = 24;

	/** 长按满 3s 进入拖动 */
	private static final float HOLD_TO_DRAG = 3f;
	/** 长按满 1s 出现进度条 */
	private static final float HOLD_BAR_AT = 1f;
	private static final float EDGE_PAD = 2f;
	private static final float BAR_H = 3f;
	private static final float BAR_GAP = 2f;
	private static final int BAR_BG_COLOR = 0x000000B4;
	private static final int INVALID_COLOR = 0xFF4040;

	//金色像素键配色（与 TalentQuickButton / PetSkillButton 完全一致）
	private static final int GOLD_MAIN = 0xC9A227;
	private static final int GOLD_HI   = 0xE8C552;
	private static final int GOLD_LO   = 0x7A5A12;
	private static final int PANEL     = 0xF2E8D0;
	private static final int PANEL_IN  = 0x9C8A5E;
	private static final int BORDER     = 2;

	private ItemSprite icon;
	private ColorBlock[] bgParts;

	/** 长按进度条 / 拖动状态条 */
	private ColorBlock barBg;
	private ColorBlock barFill;

	private PointerEvent held;
	private float holdTime;
	private boolean armed;
	/** 长按结束后的同一次抬手，抑制 Button.onClick 再触发一次技能。 */
	private boolean suppressClick;
	private float grabOffX, grabOffY;
	private float dragStartX, dragStartY;

	//==================== 位置记忆（随本局存档，同 TalentQuickButton）====================

	/** 是否已由玩家自定义位置 */
	private static boolean posSet = false;
	/** 按钮中心点的比例坐标（uiCamera 绝对坐标下） */
	private static float posNx = 0f;
	private static float posNy = 0f;

	private final Signal.Listener<PointerEvent> dragListener = new Signal.Listener<PointerEvent>() {
		@Override
		public boolean onSignal( PointerEvent event ){
			if (event == null) return false;

			if (held == null
					&& event.type == PointerEvent.Type.DOWN
					&& canStartHold()
					&& event.current != null
					&& hotArea.overlapsScreenPoint( (int)event.current.x, (int)event.current.y )){
				startHold( event );
			} else if (event == held
					&& (event.type == PointerEvent.Type.UP || event.type == PointerEvent.Type.CANCEL)){
				endHold( event.type == PointerEvent.Type.UP );
			}
			return false;
		}
	};

	public GasShieldQuickButton(){
		super();
		setSize( W, H );
		visible = false;
		PointerEvent.addPointerListener( dragListener );
	}

	@Override
	protected void createChildren(){
		super.createChildren();

		bgParts = new ColorBlock[]{
				new ColorBlock( 1, 1, GOLD_MAIN ),
				new ColorBlock( 1, 1, GOLD_HI ),
				new ColorBlock( 1, 1, GOLD_HI ),
				new ColorBlock( 1, 1, GOLD_LO ),
				new ColorBlock( 1, 1, GOLD_LO ),
				new ColorBlock( 1, 1, PANEL ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN )
		};
		for (ColorBlock c : bgParts){
			add( c );
		}

		icon = new ItemSprite( ItemSpriteSheet.GANGQI_TALISMAN );
		add( icon );

		barBg = new ColorBlock( 1, 1, BAR_BG_COLOR );
		barBg.visible = false;
		add( barBg );

		barFill = new ColorBlock( 1, 1, 0xFFFFFFFF );
		barFill.visible = false;
		add( barFill );
	}

	@Override
	protected void layout(){
		super.layout();

		width = W;
		height = H;

		bgParts[0].x = x; bgParts[0].y = y; bgParts[0].size( W, H );
		bgParts[1].x = x; bgParts[1].y = y; bgParts[1].size( W, 1 );
		bgParts[2].x = x; bgParts[2].y = y; bgParts[2].size( 1, H );
		bgParts[3].x = x; bgParts[3].y = y + H - 1; bgParts[3].size( W, 1 );
		bgParts[4].x = x + W - 1; bgParts[4].y = y; bgParts[4].size( 1, H );

		float panelX = x + BORDER;
		float panelY = y + BORDER;
		float panelW = W - BORDER * 2f;
		float panelH = H - BORDER * 2f;
		bgParts[5].x = panelX; bgParts[5].y = panelY; bgParts[5].size( panelW, panelH );
		bgParts[6].x = panelX; bgParts[6].y = panelY; bgParts[6].size( panelW, 1 );
		bgParts[7].x = panelX; bgParts[7].y = panelY + panelH - 1; bgParts[7].size( panelW, 1 );
		bgParts[8].x = panelX; bgParts[8].y = panelY; bgParts[8].size( 1, panelH );
		bgParts[9].x = panelX + panelW - 1; bgParts[9].y = panelY; bgParts[9].size( 1, panelH );

		if (icon != null){
			icon.x = x + (W - icon.width()) / 2f;
			icon.y = y + (H - icon.height()) / 2f;
			PixelScene.align( icon );
		}
	}

	@Override
	public void update(){
		super.update();

		Hero hero = Dungeon.hero;
		GangQiTalisman.GasShieldTracker tracker = null;
		if (hero != null && hero.isAlive()){
			tracker = hero.buff( GangQiTalisman.GasShieldTracker.class );
		}

		//与改造前一致：护盾存在且护符在身上时才显示（冷却中收起）
		boolean show = tracker != null && tracker.shieldActive()
				&& GangQiTalisman.installed()
				&& !SpectatorMode.active;

		visible = show;
		if (!show){
			abortHold();
			return;
		}

		tickHold();

		//回合进行中整体压暗，但按钮仍可识别
		boolean ready = hero.ready && !ShadowStepEffect.blocking()
				&& !BlackoutOverlay.active()
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.active();
		float a = ready ? 1f : 0.4f;
		bgAlpha( a );
		icon.alpha( a );
	}

	@Override
	protected void onClick(){
		if (suppressClick){
			suppressClick = false;
			return;
		}
		if (armed) return;		//长按拖动中不触发技能
		//地牢对弈：玩家只能移动，主动技能不可用
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !hero.ready) return;

		GangQiTalisman.GasShieldTracker tracker = hero.buff( GangQiTalisman.GasShieldTracker.class );
		//护符已不在身上 / 护盾已消失 → 直接撤销
		if (tracker == null || !tracker.shieldActive() || !GangQiTalisman.installed()) return;

		tracker.doAction();
	}

	@Override
	protected String hoverText(){
		return Messages.titleCase( Messages.get( GangQiTalisman.class, "action" ) );
	}

	public void alpha( float value ){
		bgAlpha( value );
		if (icon != null) icon.alpha( value );
	}

	private void bgAlpha( float value ){
		if (bgParts == null) return;
		for (ColorBlock c : bgParts) c.alpha( value );
	}

	//==================== 默认位置 / 自定义位置 ====================

	/**
	 * 由 Toolbar 每帧调用：
	 *  - 正在长按/拖动 → 位置归拖动逻辑；
	 *  - 有自定义位置且当前分辨率下合法 → 落位并返回 true；
	 *  - 否则返回 false，交给 Toolbar 排进「背包按钮上方」的默认竖排。
	 */
	public boolean applyCustomPos(){
		if (held != null) return true;
		if (!posSet) return false;

		if (PixelScene.uiCamera == null
				|| PixelScene.uiCamera.width <= 0f || PixelScene.uiCamera.height <= 0f){
			return false;
		}

		float px = Math.round( posNx * PixelScene.uiCamera.width  - W / 2f );
		float py = Math.round( posNy * PixelScene.uiCamera.height - H / 2f );
		if (!isPosValid( px, py )) return false;

		setPos( px, py );
		return true;
	}

	/** 新开一局：清空自定义位置（Dungeon.init 调用） */
	public static void resetPosition(){
		posSet = false;
		posNx  = 0f;
		posNy  = 0f;
	}

	/** 存档写出（Dungeon.saveGameBundle 调用） */
	public static Bundle savePosition(){
		Bundle b = new Bundle();
		b.put( "set", posSet );
		b.put( "nx", posNx );
		b.put( "ny", posNy );
		return b;
	}

	/** 存档读入（Dungeon.restoreFromBundle 调用）；坏值/旧档缺字段一律保持默认。 */
	public static void restorePosition( Bundle bundle ){
		resetPosition();
		if (bundle == null || bundle.isNull()) return;
		if (!bundle.contains( "set" ) || !bundle.getBoolean( "set" )) return;
		float nx = bundle.getFloat( "nx" );
		float ny = bundle.getFloat( "ny" );
		if (nx < 0f || nx > 1f || ny < 0f || ny > 1f) return;
		posSet = true;
		posNx  = nx;
		posNy  = ny;
	}

	//==================== 长按拖动 ====================

	private boolean canStartHold(){
		return visible && active
				&& Dungeon.hero != null && Dungeon.hero.isAlive()
				&& !SpectatorMode.active
				&& Game.scene() instanceof GameScene;
	}

	private void startHold( PointerEvent event ){
		suppressClick = false;
		held = event;
		holdTime = 0f;
		armed = false;
		dragStartX = x;
		dragStartY = y;
		Camera cam = camera();
		if (cam != null && event.current != null){
			PointF p = cam.screenToCamera( (int)event.current.x, (int)event.current.y );
			grabOffX = x - p.x;
			grabOffY = y - p.y;
		} else {
			grabOffX = 0f;
			grabOffY = 0f;
		}
	}

	private void endHold( boolean up ){
		boolean wasArmed = armed;
		float heldFor = holdTime;
		float nx = x, ny = y;

		if (wasArmed && up && held != null && held.current != null){
			Camera cam = camera();
			if (cam != null){
				PointF p = cam.screenToCamera( (int)held.current.x, (int)held.current.y );
				nx = clampX( Math.round( p.x + grabOffX ) );
				ny = clampY( Math.round( p.y + grabOffY ) );
				setPos( nx, ny );
			}
		}

		held = null;
		armed = false;
		holdTime = 0f;
		hideBar();

		if (!wasArmed){
			//长按了 1 秒以上但没进拖动：抬手不再触发技能，避免误消耗护盾
			if (up && heldFor >= HOLD_BAR_AT) suppressClick = true;
			return;
		}
		suppressClick = true;

		if (!up){
			setPos( dragStartX, dragStartY );
			return;
		}

		if (overToolbarBand( nx, ny )){
			clearCustomPos();
		} else if (isPosValid( nx, ny )){
			commitCustomPos( nx, ny );
		} else {
			setPos( dragStartX, dragStartY );
		}
	}

	private void abortHold(){
		held = null;
		armed = false;
		holdTime = 0f;
		hideBar();
	}

	private void tickHold(){
		if (held == null){
			hideBar();
			return;
		}

		holdTime += Game.elapsed;

		if (!armed && holdTime >= HOLD_TO_DRAG){
			armed = true;
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			if (SPDSettings.vibration()) Game.vibrate( 50 );
		}

		if (armed){
			Camera cam = camera();
			if (cam != null && held.current != null){
				PointF p = cam.screenToCamera( (int)held.current.x, (int)held.current.y );
				setPos( clampX( Math.round( p.x + grabOffX ) ), clampY( Math.round( p.y + grabOffY ) ) );
			}
			boolean valid = isPosValid( x, y ) || overToolbarBand( x, y );
			showBar( valid ? GOLD_MAIN : INVALID_COLOR, 1f );
		} else if (holdTime >= HOLD_BAR_AT){
			showBar( GOLD_MAIN, Math.min( 1f, holdTime / HOLD_TO_DRAG ) );
		} else {
			hideBar();
		}
	}

	private boolean isPosValid( float px, float py ){
		if (PixelScene.uiCamera == null) return false;
		float l = px - EDGE_PAD, t = py - EDGE_PAD;
		float r = px + W + EDGE_PAD, b = py + H + EDGE_PAD;
		if (l < 0f || t < 0f || r > PixelScene.uiCamera.width || b > PixelScene.uiCamera.height){
			return false;
		}

		ArrayList<RectF> zones = GameScene.talentForbiddenRects();
		for (RectF z : zones){
			if (r > z.left && l < z.right && b > z.top && t < z.bottom) return false;
		}
		return true;
	}

	private boolean overToolbarBand( float px, float py ){
		RectF band = GameScene.talentToolbarBand();
		if (band == null) return false;
		return px < band.right && px + W > band.left
				&& py < band.bottom && py + H > band.top;
	}

	private float clampX( float px ){
		if (PixelScene.uiCamera == null) return px;
		return Math.max( EDGE_PAD, Math.min( PixelScene.uiCamera.width - W - EDGE_PAD, px ) );
	}

	private float clampY( float py ){
		if (PixelScene.uiCamera == null) return py;
		return Math.max( EDGE_PAD, Math.min( PixelScene.uiCamera.height - H - EDGE_PAD, py ) );
	}

	private void commitCustomPos( float px, float py ){
		if (PixelScene.uiCamera == null
				|| PixelScene.uiCamera.width <= 0f || PixelScene.uiCamera.height <= 0f){
			return;
		}
		posSet = true;
		posNx  = (px + W / 2f) / PixelScene.uiCamera.width;
		posNy  = (py + H / 2f) / PixelScene.uiCamera.height;
		setPos( px, py );
	}

	private void clearCustomPos(){
		posSet = false;
		posNx  = 0f;
		posNy  = 0f;
	}

	private void showBar( int color, float fillFrac ){
		float by = y - BAR_GAP - BAR_H;
		barBg.x = x;
		barBg.y = by;
		barBg.size( W, BAR_H );
		barBg.visible = true;

		barFill.color( color );
		barFill.x = x;
		barFill.y = by;
		barFill.size( Math.max( 0f, W * fillFrac ), BAR_H );
		barFill.visible = true;
	}

	private void hideBar(){
		if (barBg != null) barBg.visible = false;
		if (barFill != null) barFill.visible = false;
	}

	@Override
	public void destroy(){
		PointerEvent.removePointerListener( dragListener );
		super.destroy();
	}
}

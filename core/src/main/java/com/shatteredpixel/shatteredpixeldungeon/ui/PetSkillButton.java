/*
 * 宝可梦模式·宠物主动技能键
 *
 * 2026-11-10 玩家口径：技能键不要出现在左上角，位置/大小/长按拖动全部对齐
 * 「天赋主动技」的 ui/TalentQuickButton：
 *   - 默认竖排堆叠在右下角背包按钮正上方（由 Toolbar.layoutTalentButtons 统一排版）；
 *   - 20×24 金色像素键，与天赋快捷键同款；
 *   - 长按 1 秒出现进度条、满 3 秒进入拖动；拖到任意无 UI 处松手固定；
 *     拖回底部工具栏带 = 恢复默认竖排；非法落点回弹；
 *   - 位置按 uiCamera 比例坐标存进 TamedPartyMemory（槽 0/1 独立），随存档持久化。
 *
 * 功能不变：点选宠物后出现；点击释放对应技能槽；冷却中灰罩 + 剩余回合数。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TamedPartyMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTamedSkill;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;

public class PetSkillButton extends Button {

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

	//金色像素键配色（与 TalentQuickButton 完全一致）
	private static final int GOLD_MAIN = 0xC9A227;
	private static final int GOLD_HI   = 0xE8C552;
	private static final int GOLD_LO   = 0x7A5A12;
	private static final int PANEL     = 0xF2E8D0;
	private static final int PANEL_IN  = 0x9C8A5E;
	private static final int BORDER     = 2;

	/** 冷却灰罩 */
	private static final int SHADE_COLOR = 0x000000B4;

	/** 技能键位置版本：旧版本（<2）保存的位置不再使用，避免沿用旧 UI 的错误落点 */
	private static final int POS_VERSION = 2;

	private final int slot;

	private PetSkillIcon icon;
	private ColorBlock[] bgParts;
	private ColorBlock coolShade;
	private RenderedTextBlock coolText;

	/** 长按进度条 / 拖动状态条 */
	private ColorBlock barBg;
	private ColorBlock barFill;

	private PointerEvent held;
	private float holdTime;
	private boolean armed;
	/** 长按详情/拖动结束后的同一次抬手，抑制 Button.onClick 再释放一次技能。 */
	private boolean suppressClick;
	private boolean valid = true;
	private float grabOffX, grabOffY;
	private float dragStartX, dragStartY;

	private int lastSkill = -1;
	private int lastCd = -1;
	/** 1=可用 / 0=不可用 / -1=冷却中；变化时才重设透明度与灰罩 */
	private int lastUiState = -2;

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

	public PetSkillButton( int slot ){
		super();
		this.slot = slot;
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

		icon = new PetSkillIcon( PokemonMode.SKILL_CHARGE );
		add( icon );

		coolShade = new ColorBlock( 1, 1, SHADE_COLOR );
		coolShade.visible = false;
		add( coolShade );

		coolText = PixelScene.renderTextBlock( 8 );
		coolText.hardlight( 0xFFFFFF );
		coolText.visible = false;
		add( coolText );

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

		coolShade.x = x;
		coolShade.y = y;
		placeCoolText();
	}

	private void placeCoolText(){
		if (coolText != null){
			coolText.setPos(
					PixelScene.align( x + (W - coolText.width()) / 2f ),
					PixelScene.align( y + (H - coolText.height()) / 2f ) );
		}
	}

	@Override
	public void update(){
		super.update();

		TamedMob pet = PokemonMode.skillPet();
		boolean hasSkill = pet != null && pet.skillAt( slot ) != PokemonMode.SKILL_NONE;
		boolean shouldShow = PokemonMode.active && pet != null && pet.isAlive() && hasSkill;

		visible = shouldShow;
		if (!shouldShow){
			abortHold();
			return;
		}

		tickHold();

		int skillId = pet.skillAt( slot );
		if (skillId != lastSkill){
			lastSkill = skillId;
			lastCd = -1;
			icon.setSkill( skillId );
		}

		int cd = Math.max( 0, pet.skillCdAt( slot ) );
		//回合进行中 / 宠物被控制 / 蓝量不足 / 技能已蓄好：按钮置灰且不接受点击
		boolean usable = PokemonMode.canUseSkill( pet, slot );
		int uiState = cd > 0 ? -1 : (usable ? 1 : 0);

		if (uiState != lastUiState || cd != lastCd){
			lastUiState = uiState;
			lastCd = cd;
			if (cd > 0){
				PetSkillDef def = PetSkillDef.of( skillId );
				int maxCd = Math.max( 1, def.cooldown );
				float frac = Math.min( 1f, cd / (float)maxCd );

				coolShade.visible = true;
				coolShade.x = x;
				coolShade.y = y;
				coolShade.size( W, Math.max( 1f, H * frac ) );

				coolText.visible = true;
				coolText.text( cd > 9 ? "9+" : Integer.toString( cd ) );
				placeCoolText();

				icon.hardlight( 0.5f, 0.5f, 0.5f );
				icon.alpha( 0.55f );
				bgAlpha( 0.85f );
			} else {
				coolShade.visible = false;
				coolText.visible = false;
				icon.resetColor();
				float a = usable ? 1f : 0.4f;
				icon.alpha( a );
				bgAlpha( a );
			}
		} else if (cd > 0){
			//冷却中位置可能被 Toolbar/HUD 改变：灰罩和数字跟随
			coolShade.x = x;
			coolShade.y = y;
			placeCoolText();
		}
	}

	@Override
	protected void onClick(){
		if (suppressClick){
			suppressClick = false;
			return;
		}
		if (armed) return;		//长按拖动中不触发技能
		//地牢对弈：玩家只能移动，宠物技能不可用
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
		//不可用时点击给出具体原因，而不是无反馈
		String reason = PokemonMode.skillBlockReason( PokemonMode.skillPet(), slot );
		if (reason != null){
			GLog.w( reason );
			return;
		}
		PokemonMode.castSelectedSkill( slot );
	}

	@Override
	protected String hoverText(){
		TamedMob pet = PokemonMode.skillPet();
		if (pet == null) return "";
		PetSkillDef def = PetSkillDef.of( pet.skillAt( slot ) );
		String base = def.cn + "　蓝 " + def.manaCost + "　冷却 " + def.cooldown + " 回合";
		String reason = PokemonMode.skillBlockReason( pet, slot );
		return reason == null ? base : base + "\n" + reason;
	}

	/** 长按 1 秒但未进入拖动时松手：打开技能详情窗。 */
	private void showSkillDetail(){
		TamedMob pet = PokemonMode.skillPet();
		if (pet == null) return;
		int id = pet.skillAt( slot );
		if (id == PokemonMode.SKILL_NONE) return;

		int cd = pet.skillCdAt( slot );
		String status;
		if (cd > 0){
			status = "冷却中，剩余 " + cd + " 回合";
		} else {
			String reason = PokemonMode.skillBlockReason( pet, slot );
			status = reason == null ? "就绪，可释放" : "当前不可用：" + reason;
		}
		GameScene.show( new WndTamedSkill( id, status ) );
	}

	public void alpha( float value ){
		bgAlpha( value );
		if (icon != null) icon.alpha( value );
	}

	private void bgAlpha( float value ){
		if (bgParts == null) return;
		for (ColorBlock c : bgParts) c.alpha( value );
	}

	// ==================== 默认位置 / 自定义位置 ====================

	/**
	 * 由 Toolbar 每帧调用：
	 *  - 正在长按/拖动 → 位置归拖动逻辑；
	 *  - 有本槽自定义位置且当前分辨率下合法 → 落位并返回 true；
	 *  - 否则返回 false，交给 Toolbar 排进「背包按钮上方」的默认竖排。
	 */
	public boolean applyCustomPos(){
		if (held != null) return true;

		TamedPartyMemory mem = PokemonMode.memory();
		if (mem == null || mem.skillPosVer < POS_VERSION) return false;
		boolean set = slot == 2 ? mem.skillPos3Set : (slot == 1 ? mem.skillPos2Set : mem.skillPosSet);
		if (!set) return false;

		if (PixelScene.uiCamera == null
				|| PixelScene.uiCamera.width <= 0f || PixelScene.uiCamera.height <= 0f){
			return false;
		}

		float nx = slot == 2 ? mem.skillPos3Nx : (slot == 1 ? mem.skillPos2Nx : mem.skillPosNx);
		float ny = slot == 2 ? mem.skillPos3Ny : (slot == 1 ? mem.skillPos2Ny : mem.skillPosNy);
		float px = Math.round( nx * PixelScene.uiCamera.width - W / 2f );
		float py = Math.round( ny * PixelScene.uiCamera.height - H / 2f );
		if (!isPosValid( px, py )) return false;

		setPos( px, py );
		return true;
	}

	// ==================== 长按拖动（照搬 TalentQuickButton） ====================

	private boolean canStartHold(){
		return visible && active
				&& PokemonMode.active
				&& DungeonAlive()
				&& Game.scene() instanceof GameScene;
	}

	private boolean DungeonAlive(){
		return com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.isAlive();
	}

	private void startHold( PointerEvent event ){
		suppressClick = false;
		held = event;
		holdTime = 0f;
		armed = false;
		valid = true;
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
		boolean showDetail = !wasArmed && up && held != null && holdTime >= HOLD_BAR_AT;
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
		valid = true;
		hideBar();

		if (!wasArmed){
			if (showDetail){
				suppressClick = true;
				showSkillDetail();
			}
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
		valid = true;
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
			valid = isPosValid( x, y ) || overToolbarBand( x, y );
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			if (SPDSettings.vibration()) Game.vibrate( 50 );
		}

		if (armed){
			Camera cam = camera();
			if (cam != null && held.current != null){
				PointF p = cam.screenToCamera( (int)held.current.x, (int)held.current.y );
				setPos( clampX( Math.round( p.x + grabOffX ) ), clampY( Math.round( p.y + grabOffY ) ) );
			}
			valid = isPosValid( x, y ) || overToolbarBand( x, y );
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
		TamedPartyMemory mem = PokemonMode.memory();
		if (mem == null) return;

		float nx = (px + W / 2f) / PixelScene.uiCamera.width;
		float ny = (py + H / 2f) / PixelScene.uiCamera.height;
		mem.skillPosVer = POS_VERSION;
		if (slot == 2){
			mem.skillPos3Set = true;
			mem.skillPos3Nx = nx;
			mem.skillPos3Ny = ny;
		} else if (slot == 1){
			mem.skillPos2Set = true;
			mem.skillPos2Nx = nx;
			mem.skillPos2Ny = ny;
		} else {
			mem.skillPosSet = true;
			mem.skillPosNx = nx;
			mem.skillPosNy = ny;
		}
		setPos( px, py );
	}

	private void clearCustomPos(){
		TamedPartyMemory mem = PokemonMode.memory();
		if (mem == null) return;
		if (slot == 2){
			mem.skillPos3Set = false;
			mem.skillPos3Nx = 0f;
			mem.skillPos3Ny = 0f;
		} else if (slot == 1){
			mem.skillPos2Set = false;
			mem.skillPos2Nx = 0f;
			mem.skillPos2Ny = 0f;
		} else {
			mem.skillPosSet = false;
			mem.skillPosNx = 0f;
			mem.skillPosNy = 0f;
		}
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

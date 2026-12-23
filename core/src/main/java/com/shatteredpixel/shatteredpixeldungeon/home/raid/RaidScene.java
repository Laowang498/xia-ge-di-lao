/*
 * 家园进攻系统：进攻场景（阶段 1，不依赖服务器）。
 *
 * 流程：部署（选兵 → 四边 2 格放置）→ 确认开战 → 10 分钟倒计时战斗 → 结算。
 * 中途退出不结算、不上传、不返还次数（服务器接入后由票据体现）；
 * 但与玩家战斗中撤退会保留已经获得的研究星星并入存档（只发星星，不结算其他）。
 *
 * 只读 HomeSnapshot；唯一会写回本地的是「进攻方自己的阵亡部队」「掠夺资源」
 * 与「撤回保留的星星」：前者只在正常结算时执行，星星只在确认撤退时执行。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotHomeCatalog;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitOps;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndHomeUnitInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidDeploy;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndBattlePotions;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidResult;

import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.shatteredpixel.shatteredpixeldungeon.effects.HomeAtmosphere;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;

public class RaidScene extends PixelScene {

	private static final int TILE = 16;
	private static final int MAP_PX = RaidTerrain.TILES * TILE;
	private static final int TEXT = 0xFFFFFF;

	/** 由家园场景设置，进入后清空。 */
	public static HomeSnapshot pending;
	/** 出征前确认的驻军实例，进场后由本场部署持有。 */
	public static List<HomeData.TroopUnit> pendingSelection;
	public static String pendingTicket;
	public static boolean pendingSync;
	public static boolean pendingBlockades;

	private List<HomeData.TroopUnit> selection;
	private String ticket;
	private String raidOwner, raidName;
	private boolean sync;
	private boolean blockadesAllowed;
	private HomeSnapshot snapshot;
	private HomeAtmosphere homeAtmosphere;
	private RaidTerrain terrain;
	private RaidCombat combat;

	private final HomeUnitOps unitOps = new HomeUnitOps();

	private Group buildingLayer, unitLayer, fxLayer, hud, deployZone;
	private ColorBlock selectionBox;
	private WndRaidDeploy deployPanel;
	public static int[] pendingPotions;
	private int[] potionLoadout;
	private HomeBattlePotion aiming;
	private StyledButton potionButton;
	private Group potionPreview;
	private final ColorBlock[] previewCells = new ColorBlock[25];
	private WndBattlePotions potionBag;
	private int aimPointer = -1, aimX, aimY, previewX = -1, previewY = -1;
	private boolean previewValid, expandedViewport;
	private int displayedSettlementEnergy;
	private String displayedDelivery;

	private StyledButton retreatBtn, inspectBtn;
	private boolean inspecting;
	private WndHomeUnitInfo unitInfo;
	private RenderedTextBlock hint, timerLabel, objectiveLabel, starsLabel, toastLabel;
	private float hudBottom;
	private int hintedSelectionCount;
	private float toastT;
	private int objDestroyed = -1, objStars = -1;
	private String objTimer = "";
	private int objTimerSeconds = -1;
	private float objectiveRefreshIn;

	private HomeTroop armed;
	private RectF safe = new RectF();
	private HomeData.TroopUnit pendingSource;
	private final HashSet<HomeData.TroopUnit> deployed = new HashSet<>();

	private boolean battleStarted, settled, leaving, modalOpen;
	private Window raidDialog;
	private RaidHistory.Entry settlementEntry;
	private boolean plunderResourcesEarned;
	private int researchStarsEarned;
	/** 撤回保留星星只发放一次。 */
	private boolean starsRetained;

	private float startX, startY, primaryX, primaryY, secondX, secondY;
	private int primaryPointer = -1, secondPointer = -1;
	private boolean moved, boxSelecting, pinchConsumed;
	private boolean panDrag;
	private float fitZoom, zoomMultiplier = 1f;

	private final InputProcessor gesture = new InputAdapter() {
		@Override
		public boolean touchDown( int screenX, int screenY, int pointer, int button ){
			if (aiming != null){
				if (Game.platform.isDesktop() && button == Input.Buttons.RIGHT){
					cancelAim();
					return true;
				}
				if (aimPointer >= 0) return true;
				if (hitsPotionButton( screenX, screenY )) return false;
				if (!uiHit( screenX, screenY ) && Camera.main.hitTest( screenX, screenY )){
					aimPointer = pointer;
					aimX = screenX;
					aimY = screenY;
				}
				return true;
			}
			if (modalOpen || uiHit( screenX, screenY ) || !Camera.main.hitTest( screenX, screenY )) return false;
			if (button == Input.Buttons.RIGHT) return false;
			if (primaryPointer >= 0){
				if (secondPointer >= 0) return false;
				secondPointer = pointer;
				secondX = screenX;
				secondY = screenY;
				pinchConsumed = true;
				boxSelecting = false;
				selectionBox.visible = false;
				return true;
			}
			primaryPointer = pointer;
			moved = false;
			boxSelecting = false;
			pinchConsumed = false;
			startX = primaryX = screenX;
			startY = primaryY = screenY;
			PointF origin = Camera.main.screenToCamera( screenX, screenY );
			panDrag = inspecting || armed != null
					|| (!Game.platform.isDesktop() && combat.attackerAt( origin.x, origin.y ) == null);
			return true;
		}

		@Override
		public boolean touchDragged( int screenX, int screenY, int pointer ){
			if (aiming != null){
				if (pointer == aimPointer){
					aimX = screenX;
					aimY = screenY;
				}
				return true;
			}
			if (pointer != primaryPointer && pointer != secondPointer) return false;
			if (secondPointer >= 0){
				float before = (float)Math.hypot( primaryX - secondX, primaryY - secondY );
				int oldX = Math.round( (primaryX + secondX) / 2f );
				int oldY = Math.round( (primaryY + secondY) / 2f );
				if (pointer == primaryPointer){
					primaryX = screenX;
					primaryY = screenY;
				} else {
					secondX = screenX;
					secondY = screenY;
				}
				float after = (float)Math.hypot( primaryX - secondX, primaryY - secondY );
				if (before > 2f && after > 2f){
					zoomMap( after / before, oldX, oldY, Math.round( (primaryX + secondX) / 2f ),
							Math.round( (primaryY + secondY) / 2f ) );
				}
				return true;
			}
			int lastX = Math.round( primaryX ), lastY = Math.round( primaryY );
			primaryX = screenX;
			primaryY = screenY;
			if (pinchConsumed) return true;
			float threshold = Math.max( 8f, defaultZoom * 3f );
			if (panDrag){
				moved |= Math.abs( screenX - startX ) > threshold || Math.abs( screenY - startY ) > threshold;
				if (moved) zoomMap( 1f, lastX, lastY, screenX, screenY );
				return true;
			}
			if (!moved && (Math.abs( screenX - startX ) > threshold || Math.abs( screenY - startY ) > threshold)){
				moved = true;
				boxSelecting = true;
			}
			if (boxSelecting){
				updateSelectionBox( screenX, screenY );
			}
			return true;
		}

		@Override
		public boolean touchUp( int screenX, int screenY, int pointer, int button ){
			if (aiming != null && pointer == aimPointer){
				aimPointer = -1;
				if (!Game.platform.isDesktop() && hitsPotionButton( screenX, screenY )){
					cancelAim();
				} else if (!uiHit( screenX, screenY ) && Camera.main.hitTest( screenX, screenY )){
					PointF point = Camera.main.screenToCamera( screenX, screenY );
					tryThrow( (int)Math.floor( point.x / TILE ), (int)Math.floor( point.y / TILE ) );
				}
				return true;
			}
			if (pointer == secondPointer){
				secondPointer = -1;
				return true;
			}
			if (pointer != primaryPointer) return false;
			primaryPointer = secondPointer;
			primaryX = secondX;
			primaryY = secondY;
			secondPointer = -1;
			if (pinchConsumed) return true;
			if (boxSelecting){
				PointF a = Camera.main.screenToCamera( (int)startX, (int)startY );
				PointF b = Camera.main.screenToCamera( screenX, screenY );
				unitOps.boxSelect( a.x, a.y, b.x, b.y );
				selectionBox.visible = false;
				boxSelecting = false;
				return true;
			}
			if (!moved && !uiHit( screenX, screenY ) && Camera.main.hitTest( screenX, screenY )){
				PointF p = Camera.main.screenToCamera( screenX, screenY );
				handleTap( p.x, p.y );
			}
			return true;
		}

		@Override
		public boolean touchCancelled( int screenX, int screenY, int pointer, int button ){
			if (pointer == aimPointer){
				aimPointer = -1;
				return true;
			}
			if (pointer != primaryPointer && pointer != secondPointer) return false;
			resetGesture();
			return true;
		}

		@Override
		public boolean scrolled( float amountX, float amountY ){
			if (combat == null || modalOpen || uiHit( Gdx.input.getX(), Gdx.input.getY() )) return false;
			int x = Gdx.input.getX(), y = Gdx.input.getY();
			zoomMap( (float)Math.pow( 1.25, -amountY ), x, y, x, y );
			return true;
		}
	};

	@Override
	public void create(){
		super.create();

		snapshot = pending;
		pending = null;
		potionLoadout = new int[HomeBattlePotion.values().length];
		if (pendingPotions != null){
			int free = HomePotionBrewing.carryLimit();
			for (HomeBattlePotion potion : HomeBattlePotion.values()){
				int i = potion.ordinal();
				if (i >= pendingPotions.length) break;
				int count = Math.max( 0, Math.min( pendingPotions[i], HomeData.battlePotions().stock( potion ) ) );
				potionLoadout[i] = Math.min( free, count );
				free -= potionLoadout[i];
			}
		}
		pendingPotions = null;
		selection = pendingSelection;
		pendingSelection = null;
		ticket = pendingTicket == null ? "" : pendingTicket;
		pendingTicket = null;
		raidOwner = GardenData.deviceId();
		raidName = RaidProfile.name();
		sync = pendingSync;
		pendingSync = false;
		blockadesAllowed = pendingBlockades;
		pendingBlockades = false;
		if (snapshot == null || RaidNet.online() && !botRaid() && !snapshot.owner.equals( raidOwner )
				&& (!sync || ticket.isEmpty())){
			leave();
			return;
		}

		//刘海 / 手势条：HUD 和部署面板都要躲开，否则被系统栏压住
		safe = getCommonInsets();

		terrain = new RaidTerrain( snapshot.terrain );
		buildTerrain();
		buildDeployZone();

		//统一 Y-sort 世界层：建筑、陷阱与攻防单位按底边 Y 正确遮挡
		com.shatteredpixel.shatteredpixeldungeon.home.HomeYSortGroup worldLayer =
				new com.shatteredpixel.shatteredpixeldungeon.home.HomeYSortGroup();
		add( worldLayer );
		add( homeAtmosphere.windows() );
		buildingLayer = worldLayer;
		unitLayer = worldLayer;
		fxLayer = new Group();
		add( fxLayer );

		combat = new RaidCombat( snapshot, terrain, buildingLayer, unitLayer, fxLayer,
				new RaidCombat.Listener() {
					@Override
					public void onBattleEnd(){
						settle();
					}
				} );
		combat.unitOps = unitOps;
		add( MapAmbience.raid( terrain, combat ) );

		selectionBox = new ColorBlock( 1, 1, 0x3300E000 );
		selectionBox.visible = false;
		add( selectionBox );

		potionPreview = new Group();
		for (int i = 0; i < previewCells.length; i++){
			previewCells[i] = new ColorBlock( TILE, TILE, 0x63FFFFFF );
			potionPreview.add( previewCells[i] );
		}
		potionPreview.visible = false;
		add( potionPreview );
		buildHud();
		buildPotionButton();
		buildDeployPanel();
		refreshDeployUi();
		setupCamera( new PointF( MAP_PX / 2f, MAP_PX / 2f ) );

		Game.inputHandler.addInputProcessor( gesture );
	}

	@Override
	public boolean onResize(){
		if (combat == null) return false;
		if (leaving) return true;
		if (potionBag != null) potionBag.hide();
		cancelAim();
		boolean wasConfirmingRetreat = modalOpen && !settled && unitInfo == null;
		if (unitInfo != null) unitInfo.hide();
		if (raidDialog != null){
			raidDialog.hide();
			raidDialog = null;
		}
		modalOpen = false;
		resetGesture();
		PointF focus = cameraFocus();
		hud.remove();
		hud.destroy();
		deployPanel.remove();
		deployPanel.destroy();

		resizeSceneCameras();
		safe = getCommonInsets();
		objDestroyed = objStars = -1;
		objTimer = "";
		buildHud();
		buildPotionButton();
		buildDeployPanel();
		refreshDeployUi();
		setupCamera( focus );
		refreshTimer();
		if (settled) showSettlement();
		else if (wasConfirmingRetreat) confirmRetreat();
		Camera.updateAll();
		return true;
	}

	@Override
	public boolean onSceneReset(){
		return pending == null && onResize();
	}

	@Override
	public void onPause(){
		resetGesture();
		aimPointer = -1;
		super.onPause();
	}

	private void resetGesture(){
		primaryPointer = secondPointer = -1;
		moved = boxSelecting = pinchConsumed = false;
		if (selectionBox != null) selectionBox.visible = false;
	}

	private PointF cameraFocus(){
		Camera cam = Camera.main;
		return new PointF( cam.scroll.x + cam.width / 2f, cam.scroll.y + cam.height / 2f );
	}

	private void setupCamera( PointF focus ){
		Point topLeft = uiCamera.cameraToScreen( safe.left, hudBottom );
		Point bottomRight = uiCamera.cameraToScreen( uiCamera.width - safe.right, mapBottom() );
		Camera cam = Camera.main;
		cam.fullScreen = false;
		cam.x = Math.max( 0, topLeft.x );
		cam.y = Math.max( 0, topLeft.y );
		int viewWidth = Math.max( 1, Math.min( Game.width, bottomRight.x ) - cam.x );
		int viewHeight = Math.max( 1, Math.min( Game.height, bottomRight.y ) - cam.y );
		fitZoom = Math.min( viewWidth, viewHeight ) / (float)MAP_PX;
		float zoom = fitZoom * zoomMultiplier;
		cam.zoom( zoom );
		cam.resize( (int)Math.ceil( viewWidth / zoom ), (int)Math.ceil( viewHeight / zoom ) );
		cam.setCenterOffset( 0f, 0f );
		cam.snapTo( focus );
		clampMap();
	}

	private void zoomMap( float factor, int fromX, int fromY, int toX, int toY ){
		zoomMultiplier = Math.max( 1f, Math.min( 4f, zoomMultiplier * factor ) );
		if (zoomMultiplier == 1f){
			setupCamera( new PointF( MAP_PX / 2f, MAP_PX / 2f ) );
			return;
		}
		Camera cam = Camera.main;
		PointF anchor = cam.screenToCamera( fromX, fromY );
		cam.zoom( fitZoom * zoomMultiplier );
		PointF movedAnchor = cam.screenToCamera( toX, toY );
		cam.shift( new PointF( anchor.x - movedAnchor.x, anchor.y - movedAnchor.y ) );
		clampMap();
	}

	private void clampMap(){
		Camera cam = Camera.main;
		cam.scroll.x = clampMapAxis( cam.scroll.x, cam.width );
		cam.scroll.y = clampMapAxis( cam.scroll.y, cam.height );
	}

	private static float clampMapAxis( float scroll, int visible ){
		return visible >= MAP_PX ? (MAP_PX - visible) / 2f
				: Math.max( 0f, Math.min( MAP_PX - visible, scroll ) );
	}

	/** 选择兵种后显示四边各两格的部署区域。 */
	private void buildDeployZone(){
		final int band = 2 * TILE;
		final int color = 0x33FF2A2A;
		deployZone = new Group();
		ColorBlock top = new ColorBlock( MAP_PX, band, color );
		ColorBlock bottom = new ColorBlock( MAP_PX, band, color );
		bottom.y = MAP_PX - band;
		ColorBlock left = new ColorBlock( band, MAP_PX, color );
		ColorBlock right = new ColorBlock( band, MAP_PX, color );
		right.x = MAP_PX - band;
		deployZone.add( top );
		deployZone.add( bottom );
		deployZone.add( left );
		deployZone.add( right );
		add( deployZone );
		deployZone.visible = false;
	}

	//*************************** 地形 ***************************

	private void buildTerrain(){
		ColorBlock bg = new ColorBlock( MAP_PX + 400, MAP_PX + 400, 0xFF0B1408 );
		bg.x = -200f;
		bg.y = -200f;
		add( bg );

		SkinnedBlock water = new SkinnedBlock( MAP_PX, MAP_PX, Assets.Environment.WATER_FLOWER );
		water.autoAdjust = true;
		add( water );

		TextureFilm tileFilm = new TextureFilm( Assets.Environment.TILES_FLOWER, TILE, TILE );
		TextureFilm dirtFilm = new TextureFilm( Assets.Environment.TILES_SEWERS, TILE, TILE );
		Tilemap terrainMap = new Tilemap( Assets.Environment.TILES_FLOWER, tileFilm );
		Tilemap dirtMap = new Tilemap( Assets.Environment.TILES_SEWERS, dirtFilm );

		int[] base = new int[RaidTerrain.SIZE];
		int[] dirt = new int[RaidTerrain.SIZE];
		for (int y = 0; y < RaidTerrain.TILES; y++){
			for (int x = 0; x < RaidTerrain.TILES; x++){
				int i = y * RaidTerrain.TILES + x;
				switch (terrain.get( x, y )){
					case TALL_GRASS:
						base[i] = highGrassFrame( x, y );
						dirt[i] = 63;
						break;
					case DIRT:
						base[i] = 63;
						dirt[i] = dirtFrame( x, y );
						break;
					case WATER:
						base[i] = waterFrame( x, y );
						dirt[i] = 63;
						break;
					default:
						base[i] = lawnFrame( x, y );
						dirt[i] = 63;
						break;
				}
			}
		}
		terrainMap.map( base, RaidTerrain.TILES );
		dirtMap.map( dirt, RaidTerrain.TILES );
		add( terrainMap );
		add( dirtMap );
		homeAtmosphere = new HomeAtmosphere( terrain, () -> combat == null ? null : combat.buildings(), water );
		add( homeAtmosphere );
	}

	private static int lawnFrame( int x, int y ){
		int v = Math.abs( (x * 73856093) ^ (y * 19349663) ) % 5;
		switch (v){
			case 0: return DungeonTileSheet.FLOOR;
			case 1: return DungeonTileSheet.GRASS;
			case 2: return DungeonTileSheet.FLOOR_ALT_1;
			case 3: return DungeonTileSheet.GRASS_ALT;
			default: return DungeonTileSheet.FLOOR_ALT_2;
		}
	}

	private static int highGrassFrame( int x, int y ){
		return ((x + y) & 1) == 0
				? DungeonTileSheet.FLAT_HIGH_GRASS
				: DungeonTileSheet.FLAT_HIGH_GRASS_ALT;
	}

	private static int dirtFrame( int x, int y ){
		long h = (x * 83492791L) ^ (y * 2654435761L);
		int v = (int)((h & 0x7FFFFFFFFFFFFFFFL) % 3);
		switch (v){
			case 0: return DungeonTileSheet.FLOOR;
			case 1: return DungeonTileSheet.FLOOR_ALT_1;
			default: return DungeonTileSheet.FLOOR_ALT_2;
		}
	}

	private int waterFrame( int x, int y ){
		int top = stitchType( terrain.get( x, y - 1 ) );
		int right = stitchType( terrain.get( x + 1, y ) );
		int bottom = stitchType( terrain.get( x, y + 1 ) );
		int left = stitchType( terrain.get( x - 1, y ) );
		return DungeonTileSheet.stitchWaterTile( top, right, bottom, left );
	}

	private static int stitchType( com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain.Ground ground ){
		switch (ground){
			case LAWN: return Terrain.GRASS;
			case TALL_GRASS: return Terrain.HIGH_GRASS;
			case DIRT: return Terrain.EMPTY;
			default: return -1;
		}
	}

	//*************************** HUD ***************************

	private void buildHud(){
		hud = new Group();
		hud.camera = uiCamera;
		add( hud );

		float W = uiCamera.width;
		float left = safe.left + 4f, right = W - safe.right - 4f;
		float innerWidth = right - left;
		boolean wide = innerWidth >= 220;
		int resourceColumns = wide ? HomeSnapshot.RES_KEYS.length : innerWidth >= 155 ? 4 : 3;
		int resourceRows = (HomeSnapshot.RES_KEYS.length + resourceColumns - 1) / resourceColumns;
		float toolsY = safe.top + (wide ? 4f : 34f);
		float resourcesY = safe.top + (wide ? 34f : 52f);
		hudBottom = resourcesY + 11f * resourceRows + 3f;
		ColorBlock topBar = new ColorBlock( W, hudBottom - safe.top, 0xF2211A14 );
		topBar.y = safe.top;
		hud.add( topBar );

		RenderedTextBlock title = renderTextBlock( 8 );
		title.hardlight( 0xFFFF44 );
		title.setHightlighting( false );
		title.text( Messages.get( HomeScene.class, "raid_defender", snapshot.displayName() ),
				(int)(innerWidth - (wide ? 116 : 42)) );
		title.setPos( left, 4 + safe.top );
		hud.add( title );

		timerLabel = renderTextBlock( 8 );
		timerLabel.hardlight( 0xFFFFFF );
		hud.add( timerLabel );

		retreatBtn = new StyledButton( Chrome.Type.RED_BUTTON,
				Messages.get( HomeScene.class, "raid_retreat" ), 7 ) {
			@Override
			protected void onClick(){
				confirmRetreat();
			}
		};
		retreatBtn.setRect( right - 38, safe.top + 3, 38, 18 );
		hud.add( retreatBtn );
		inspectBtn = new StyledButton( Chrome.Type.GREY_BUTTON, "", 7 ){
			@Override protected void onClick(){ setInspecting( !inspecting ); }
		};
		inspectBtn.icon( Icons.get( Icons.MAGNIFY ) );
		float toolsRight = wide ? right - 42 : right;
		inspectBtn.setRect( toolsRight - 62, toolsY, 20, 16 );
		inspectBtn.icon().hardlight( inspecting ? 0xFFE183 : 0xFFFFFF );
		hud.add( inspectBtn );
		addZoomButton( "-", 1f / 1.35f, toolsRight - 40, toolsY );
		addZoomButton( "+", 1.35f, toolsRight - 19, toolsY );

		objectiveLabel = renderTextBlock( 7 );
		objectiveLabel.hardlight( 0xE8E8E8 );
		objectiveLabel.maxWidth( (int)Math.max( 1f, innerWidth - (wide ? 110 : 36) ) );
		objectiveLabel.setPos( left, safe.top + 24 );
		hud.add( objectiveLabel );

		starsLabel = renderTextBlock( 6 );
		starsLabel.hardlight( 0xFFD477 );
		starsLabel.setPos( wide ? left + innerWidth / 2f : left, safe.top + (wide ? 24f : 38f) );
		hud.add( starsLabel );

		float resourceWidth = innerWidth / resourceColumns;
		for (int i = 0; i < HomeSnapshot.RES_KEYS.length; i++){
			float x = left + (i % resourceColumns) * resourceWidth;
			float top = resourcesY + (i / resourceColumns) * 11f;
			com.watabou.noosa.Image icon = HomeResourceArt.icon( i, 9f );
			icon.x = x;
			icon.y = top;
			hud.add( icon );
			RenderedTextBlock amount = renderTextBlock( String.valueOf( snapshot.resources[i] ), 6 );
			amount.setPos( x + 10f, top + 1f );
			hud.add( amount );
		}

		hint = renderTextBlock( 7 );
		hint.hardlight( 0xFFD24A );
		hint.maxWidth( (int)(W - safe.left - safe.right - 12) );
		hint.visible = false;
		hud.add( hint );

		toastLabel = renderTextBlock( 7 );
		toastLabel.hardlight( TEXT );
		toastLabel.maxWidth( (int)(W - safe.left - safe.right - 12) );
		toastLabel.visible = false;
		hud.add( toastLabel );

		refreshObjective();
		refreshTimer();
	}

	private void addZoomButton( String label, float factor, float x, float y ){
		StyledButton button = new StyledButton( Chrome.Type.GREY_BUTTON, label, 9 ){
			@Override
			protected void onClick(){
				Camera cam = Camera.main;
				int cx = cam.x + (int)(cam.screenWidth() / 2f);
				int cy = cam.y + (int)(cam.screenHeight() / 2f);
				zoomMap( factor, cx, cy, cx, cy );
			}
		};
		button.setRect( x, y, 19f, 16f );
		hud.add( button );
	}

	private void refreshObjective(){
		int destroyed = combat.destroyedCount();
		int total = combat.totalIntact();
		int stars = RaidResult.stars( destroyed, total );
		if (combat.campDestroyed()) stars = 3;
		//文本块每次 text() 都会重建纹理，只在数值变化时刷新
		if (destroyed == objDestroyed && stars == objStars) return;
		objDestroyed = destroyed;
		objStars = stars;
		objectiveLabel.text( Messages.get( HomeScene.class, "raid_objective", destroyed, total ) );
		starsLabel.text( Messages.get( HomeScene.class, "raid_stars", stars + "/3" ) );
	}

	private void toast( String text ){
		toastLabel.text( text );
		toastLabel.setPos( Math.max( 4, (uiCamera.width - toastLabel.width()) / 2f ),
				hudBottom + 3f );
		toastLabel.visible = true;
		toastT = 2.2f;
	}

	private boolean uiHit( int screenX, int screenY ){
		PointF p = uiCamera.screenToCamera( screenX, screenY );
		return p.y < hudBottom || p.y >= mapBottom() || hitsPotionButton( screenX, screenY );
	}

	private float mapBottom(){
		return expandedViewport ? uiCamera.height - safe.bottom : deployPanel.top() - 20f;
	}

	private void buildPotionButton(){
		potionButton = new StyledButton( Chrome.Type.GREY_BUTTON, "", 6 ){
			private boolean overCancel;

			@Override protected void onClick(){
				if (aiming != null){
					cancelAim();
				} else if (battleStarted && !settled && !modalOpen && WndBattlePotions.total( potionLoadout ) > 0){
					modalOpen = true;
					potionBag = WndBattlePotions.bag( potionLoadout, RaidScene.this::armPotion, () -> {
						potionBag = null;
						modalOpen = false;
					} );
					RaidScene.this.add( potionBag );
				}
			}

			@Override public synchronized void update(){
				super.update();
				boolean next = aiming != null && aimPointer >= 0 && hitsPotionButton( aimX, aimY );
				if (next == overCancel) return;
				overCancel = next;
				if (overCancel) bg.hardlight( 0xFF5149 );
				else bg.resetColor();
			}
		};
		hud.add( potionButton );
		refreshPotionButton();
	}

	private void refreshPotionButton(){
		if (potionButton == null) return;
		int count = WndBattlePotions.total( potionLoadout );
		potionButton.visible = !settled && count > 0;
		potionButton.enable( battleStarted && !settled && count > 0 );
		potionButton.text( Messages.get( HomeScene.class, aiming == null ? "battle_potion_button" : "raid_cancel", count ) );
		float bottom = expandedViewport || deployPanel == null ? uiCamera.height - safe.bottom : deployPanel.top() - 20f;
		potionButton.setRect( uiCamera.width - safe.right - 55f, bottom - 18f, 53f, 17f );
	}

	private boolean hitsPotionButton( int x, int y ){
		if (potionButton == null || !potionButton.visible || !potionButton.active) return false;
		PointF point = uiCamera.screenToCamera( x, y );
		return point.x >= potionButton.left() && point.x < potionButton.right()
				&& point.y >= potionButton.top() && point.y < potionButton.bottom();
	}

	private void armPotion( HomeBattlePotion potion ){
		if (!battleStarted || settled || leaving) return;
		disarm();
		if (inspecting) setInspecting( false );
		unitOps.clearSelection();
		resetGesture();
		aiming = potion;
		previewX = previewY = -1;
		refreshPotionButton();
		updateHint();
	}

	private void cancelAim(){
		if (aiming == null) return;
		aimPointer = -1;
		aiming = null;
		potionPreview.visible = false;
		refreshPotionButton();
		updateHint();
	}

	private void tryThrow( int x, int y ){
		if (!combat.canThrow( aiming, x, y )) return;
		int index = aiming.ordinal();
		if (potionLoadout[index] > 0 && HomeData.battlePotions().use( aiming )){
			potionLoadout[index]--;
			combat.throwPotion( aiming, x, y );
		} else {
			potionLoadout[index] = 0;
		}
		cancelAim();
	}

	private void updateAim( float dt ){
		boolean desktop = Game.platform.isDesktop();
		int x = desktop ? Gdx.input.getX() : aimX;
		int y = desktop ? Gdx.input.getY() : aimY;
		Camera cam = Camera.main;
		boolean validPointer = (desktop || aimPointer >= 0) && !uiHit( x, y ) && cam.hitTest( x, y );
		potionPreview.visible = false;
		if (!validPointer) return;
		if (!desktop){
			float edge = 12f * uiCamera.zoom;
			float step = dt * 150f;
			float dx = edgeMovement( x - cam.x, cam.width * cam.zoom, edge );
			float dy = edgeMovement( y - cam.y, cam.height * cam.zoom, edge );
			if (dx != 0f || dy != 0f){
				cam.shift( new PointF( dx * step, dy * step ) );
				clampMap();
			}
		}
		PointF point = cam.screenToCamera( x, y );
		int cellX = (int)Math.floor( point.x / TILE );
		int cellY = (int)Math.floor( point.y / TILE );
		if (!combat.validPotionCell( cellX, cellY )) return;
		boolean allowed = combat.canThrow( aiming, cellX, cellY );
		potionPreview.visible = true;
		if (cellX == previewX && cellY == previewY && allowed == previewValid) return;
		previewX = cellX;
		previewY = cellY;
		previewValid = allowed;
		int i = 0;
		for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++){
			ColorBlock cell = previewCells[i++];
			cell.visible = aiming.covers( dx, dy ) && combat.validPotionCell( cellX + dx, cellY + dy );
			cell.hardlight( allowed ? aiming.color : 0xF44A4A );
			cell.x = (cellX + dx) * TILE;
			cell.y = (cellY + dy) * TILE;
		}
	}

	private static float edgeMovement( float position, float size, float edge ){
		if (position < edge) return (position - edge) / edge;
		return Math.max( 0f, (position - (size - edge)) / edge );
	}

	//*************************** 部署 ***************************

	private void buildDeployPanel(){
		EnumSet<HomeTroop> rosterTypes = EnumSet.noneOf( HomeTroop.class );
		for (HomeData.TroopUnit unit : deploymentRoster()) rosterTypes.add( unit.troop );
		for (HomeData.TroopUnit unit : deployed) rosterTypes.add( unit.troop );
		ArrayList<HomeTroop> troops = new ArrayList<>();
		for (HomeTroop troop : HomeTroop.TRAINABLE) if (rosterTypes.contains( troop )) troops.add( troop );
		deployPanel = new WndRaidDeploy( this::arm, troops, safe );
		add( deployPanel );
		if (expandedViewport) deployPanel.close( true );
		refreshPotionButton();
	}

	private void refreshDeployUi(){
		int[] remaining = new int[HomeTroop.values().length];
		for (HomeData.TroopUnit u : deploymentRoster()){
			if (!settled && available( u )) remaining[u.troop.ordinal()]++;
		}
		deployPanel.refresh( remaining, popUsed(), HomeData.armyCap(), armed );
		if (battleStarted && !hasReinforcements()) deployPanel.close( false );
		updateHint();
	}

	private List<HomeData.TroopUnit> deploymentRoster(){
		return selection == null ? HomeData.troopUnits() : selection;
	}

	private boolean available( HomeData.TroopUnit unit ){
		return !deployed.contains( unit ) && HomeData.troopUnits().contains( unit );
	}

	private int popUsed(){
		int pop = 0;
		for (HomeData.TroopUnit u : deployed) pop += u.troop.popCost;
		return pop;
	}

	private boolean hasReinforcements(){
		int free = HomeData.armyCap() - popUsed();
		for (HomeData.TroopUnit unit : deploymentRoster()){
			if (unit.troop.popCost <= free && available( unit )) return true;
		}
		return false;
	}

	private void arm( HomeTroop troop ){
		if (settled || leaving || modalOpen || aiming != null || troop == null) return;
		if (troop == armed){
			disarm();
			return;
		}
		if (popUsed() + troop.popCost > HomeData.armyCap()){
			toast( Messages.get( HomeScene.class, "raid_pop_full" ) );
			return;
		}
		HomeData.TroopUnit src = nextSource( troop );
		if (src == null){
			toast( Messages.get( HomeScene.class, "raid_no_units" ) );
			return;
		}
		armed = troop;
		pendingSource = src;
		if (inspecting) setInspecting( false );
		unitOps.clearSelection();
		deployZone.visible = true;
		refreshDeployUi();
	}

	private void disarm(){
		armed = null;
		pendingSource = null;
		deployZone.visible = false;
		refreshDeployUi();
	}

	private void updateHint(){
		hintedSelectionCount = unitOps.selectionCount();
		if (settled){
			hint.visible = false;
			return;
		}
		if (aiming != null){
			hint.text( Messages.get( HomeScene.class, Game.platform.isDesktop()
					? "battle_potion_aim_desktop" : "battle_potion_aim_touch" ) );
		} else if (armed != null){
			String key = armed == HomeTroop.HERMIT_CRAB ? "raid_deploy_inside_hint" : "raid_deploy_hint";
			hint.text( Messages.get( HomeScene.class, key, Messages.get( HomeScene.class, "troop_" + armed.key ) ) );
		} else {
			String key = hintedSelectionCount > 0 ? "raid_manual_tip"
					: battleStarted ? "raid_control_tip" : "raid_first_deploy";
			hint.text( Messages.get( HomeScene.class, key ) );
		}
		hint.setPos( (uiCamera.width + safe.left - safe.right - hint.width()) / 2f,
				expandedViewport ? hudBottom + 3f : deployPanel.top() - 2f - hint.height() );
		hint.visible = true;
	}

	private HomeData.TroopUnit nextSource( HomeTroop troop ){
		for (HomeData.TroopUnit u : deploymentRoster()){
			if (u.troop == troop && available( u )) return u;
		}
		return null;
	}

	private void tryPlace( int cellX, int cellY ){
		if (settled || leaving || armed == null || pendingSource == null) return;
		if (!available( pendingSource ) || popUsed() + armed.popCost > HomeData.armyCap()){
			disarm();
			toast( Messages.get( HomeScene.class, "raid_config_changed" ) );
			return;
		}
		if (!combat.canDeploy( cellX, cellY, armed )){
			toast( Messages.get( HomeScene.class, "raid_bad_cell" ) );
			return;
		}
		combat.addAttacker( armed, pendingSource.level,
				cellX * TILE + 8f, cellY * TILE + 8f, pendingSource );
		deployed.add( pendingSource );
		startBattle();

		pendingSource = nextSource( armed );
		if (popUsed() + armed.popCost > HomeData.armyCap() || pendingSource == null){
			disarm();
		} else {
			refreshDeployUi();
		}
	}

	//*************************** 战斗 ***************************

	private void startBattle(){
		if (battleStarted || combat.attackers().isEmpty()) return;
		battleStarted = true;
		combat.start();
		refreshPotionButton();
		refreshTimer();
	}

	private void settle(){
		if (settled) return;
		if (!raidOwner.equals( GardenData.deviceId() )){
			leave();
			return;
		}
		settled = true;
		if (potionBag != null) potionBag.hide();
		cancelAim();
		refreshPotionButton();
		if (unitInfo != null) unitInfo.hide();
		setInspecting( false );
		disarm();
		unitOps.clearSelection();

		boolean playerRaid = playerRaid();
		RaidResult result = RaidResult.compute( snapshot, combat.destroyedData(),
				combat.campDestroyed(), combat.defenderDeaths(),
				playerRaid && combat.attackResearch.has( HomeTechnology.PLUNDER ) );

		String me = raidName;
		if (me == null || me.isEmpty()) me = GardenData.playerName();
		RaidReport report = RaidReport.of( snapshot, result, me );
		report.brewingDestroyedAt = combat.brewingDestroyedAt();
		if (!RaidNet.online()){
			result.loot[HomeSnapshot.RES_ENERGY] += report.settleLocalBrewing( snapshot, report.brewingDestroyedAt );
		}
		report.totemRepair = playerRaid && result.stars == 3 && result.campDestroyed
				&& combat.attackResearch.has( HomeTechnology.KILLING_TOTEM );
		if (playerRaid && blockadesAllowed && combat.attackResearch.has( HomeTechnology.ERADICATION )){
			report.selectProductionBlockades( snapshot );
		}
		report.triggeredTraps.putAll( combat.triggeredTraps() );
		report.attackerDeaths = new ArrayList<>();
		//进攻方阵亡只在正常结算时永久移除
		for (HomeData.TroopUnit u : combat.fallenAttackers()){
			report.attackerDeaths.add( u.troop.key );
			HomeData.troopUnitDied( u );
		}
		//驻军构成变了：强制重传自己的基地快照，避免别人打到已阵亡的部队
		if (!report.attackerDeaths.isEmpty()) HomeData.markDefenseUpdatePending();
		// Only local/bot battles have a synchronous final result. Online loot is an estimate.
		boolean delayed = playerRaid;
		if (!delayed) for (int i = 0; i < result.loot.length; i++){
			HomeData.awardRaidLoot( i, HomeSnapshot.RES_KEYS[i], result.loot[i] );
		}
		settlementEntry = RaidHistory.recordAttack( report, result.loot );
		//2026-12-10：进攻人机基地同样发战斗星星，单次至多 2 颗（真人 3 星制不变）
		if (botRaid()){
			researchStarsEarned = Math.min( result.stars, BOT_RAID_MAX_STARS );
			HomeData.awardBattleStars( researchStarsEarned );
		}
		if (playerRaid){
			researchStarsEarned = result.stars;
			plunderResourcesEarned = result.stars == 3 && combat.attackResearch.has( HomeTechnology.RESOURCE_PLUNDER );
			RaidSettlements.stage( ticket, report, result.loot, plunderResourcesEarned );
		}
		//战报：防守方下次进家园时合并。在线模式不打自己（搜索失败退回样例基地的情况）
		//战报展示的是「进攻方家园名」（RaidProfile），不是全局玩家名
		if (!RaidNet.online() || !snapshot.owner.equals( GardenData.deviceId() )){
			if (BotHomeCatalog.isBot( snapshot.owner )){
				//人机目标：不投递战报，战利品直接从其本地库存扣除并立即持久化
				BotHomeCatalog.applyPlunder( snapshot.owner, result.loot );
			} else {
				if (!RaidHistory.enqueueReport( report, ticket )){
					RaidSettlements.reject( ticket, "", "BAD_REPORT" );
					RaidNet.notice( "BAD_REPORT" );
				}
			}
		}
		HomeData.saveNow();
		RaidNet.flushReports();

		refreshObjective();
		showSettlement();
	}

	private void showSettlement(){
		if (raidDialog != null) raidDialog.hide();
		modalOpen = true;
		displayedSettlementEnergy = settlementEntry.resource( HomeSnapshot.RES_ENERGY );
		displayedDelivery = settlementEntry.delivery();
		boolean accepted = displayedDelivery.isEmpty() || "waiting".equals( displayedDelivery );
		raidDialog = new WndRaidResult( settlementEntry, false, this::leave, true,
				accepted ? researchStarsEarned : 0, accepted && plunderResourcesEarned );
		add( raidDialog );
	}

	private void confirmRetreat(){
		if (modalOpen || leaving || settled) return;
		modalOpen = true;
		//与玩家战斗中撤回：保留已经获得的星星（只发研究星星，不结算战利品/战报/部队）
		final int keepStars = retainableStars();
		String text = keepStars > 0
				? Messages.get( HomeScene.class, "raid_retreat_keep_stars", keepStars )
				: Messages.get( HomeScene.class, "raid_retreat_confirm" );
		raidDialog = new WndOptions( Messages.get( HomeScene.class, "raid_retreat" ),
				text,
				Messages.get( HomeScene.class, "raid_retreat" ),
				Messages.get( HomeScene.class, "raid_cancel" ) ) {
			@Override
			public void hide(){
				super.hide();
				modalOpen = false;
				raidDialog = null;
			}

			@Override
			protected void onSelect( int index ){
				if (index == 0){
					//弹窗期间战斗仍在继续，按确认瞬间的星级发放
					retainStars( retainableStars() );
					leave();
				}
			}
		};
		add( raidDialog );
	}

	/** 在线匹配真人玩家（有票据、对手不是自己）才算“与玩家战斗”。 */
	/** 进攻人机基地：星星上限 2。 */
	private static final int BOT_RAID_MAX_STARS = 2;

	private boolean botRaid(){
		return snapshot != null && BotHomeCatalog.isBot( snapshot.owner );
	}

	private boolean playerRaid(){
		return RaidNet.online() && ticket != null && !ticket.isEmpty()
				&& !snapshot.owner.isEmpty() && !snapshot.owner.equals( GardenData.deviceId() );
	}

	/** 撤回可保留的星星：与正常结算同口径，且只在已开战、真人战、未发放过时有效。 */
	private int retainableStars(){
		if (!battleStarted || settled || starsRetained || !(playerRaid() || botRaid())) return 0;
		int stars = currentStars();
		return Math.max( 0, Math.min( stars, botRaid() ? BOT_RAID_MAX_STARS : 3 ) );
	}

	/** 当前星级（HUD 与结算同口径：大本营被毁直接 3 星）。 */
	private int currentStars(){
		if (combat == null) return 0;
		int stars = RaidResult.stars( combat.destroyedCount(), combat.totalIntact() );
		return combat.campDestroyed() ? 3 : stars;
	}

	private void retainStars( int stars ){
		if (stars <= 0 || starsRetained) return;
		starsRetained = true;
		HomeData.awardBattleStars( stars );
		HomeData.saveNow();
	}

	private void leave(){
		if (leaving) return;
		leaving = true;
		if (!settled && sync) RaidNet.releaseTicket( raidOwner, ticket );
		ShatteredPixelDungeon.switchScene( HomeScene.class );
	}

	@Override
	public void update(){
		super.update();

		float dt = Game.elapsed;
		if (!expandedViewport && deployPanel != null && !deployPanel.visible){
			expandedViewport = true;
			setupCamera( cameraFocus() );
			refreshPotionButton();
			updateHint();
		}
		if (aiming != null) updateAim( dt );
		if (combat != null) combat.update( dt, this::hasReinforcements );
		if (settled && !leaving && raidDialog instanceof WndRaidResult && settlementEntry != null
				&& (displayedSettlementEnergy != settlementEntry.resource( HomeSnapshot.RES_ENERGY )
					|| !settlementEntry.delivery().equals( displayedDelivery ))) showSettlement();

		if (battleStarted && !settled){
			refreshTimer();
			//目标/星级只按 0.2 秒刷新，避免每帧遍历建筑
			objectiveRefreshIn -= dt;
			if (objectiveRefreshIn <= 0f){
				objectiveRefreshIn = 0.2f;
				refreshObjective();
			}
		}
		if (hint != null && !settled && unitOps.selectionCount() != hintedSelectionCount) updateHint();

		if (toastT > 0f){
			toastT -= dt;
			if (toastT <= 0f) toastLabel.visible = false;
		}
	}

	private void refreshTimer(){
		int seconds = Math.max( 0, (int)Math.ceil( combat.timeLeft() ) );
		if (seconds != objTimerSeconds){
			objTimerSeconds = seconds;
			timerLabel.text( objTimer = String.format( "%d:%02d", seconds / 60, seconds % 60 ) );
		}
		timerLabel.setPos( uiCamera.width - safe.right - timerLabel.width() - 4f, safe.top + 24f );
	}

	@Override
	public void destroy(){
		if (HomeData.conveyors().resumeAfterRaid( System.currentTimeMillis() )) HomeData.saveNow();
		if (gesture != null){
			Game.inputHandler.removeInputProcessor( gesture );
		}
		super.destroy();
	}

	@Override
	public void onBackPressed(){
		if (modalOpen) return;
		if (aiming != null) cancelAim();
		else if (inspecting) setInspecting( false );
		else if (armed != null) disarm();
		else if (unitOps.selectionCount() > 0){
			unitOps.clearSelection();
			updateHint();
		} else confirmRetreat();
	}

	private void handleTap( float wx, float wy ){
		if (wx < 0 || wy < 0 || wx >= MAP_PX || wy >= MAP_PX) return;
		if (inspecting){
			RaidUnit unit = combat.inspectAt( wx, wy );
			if (unit != null) showUnitInfo( unit );
			return;
		}

		if (armed != null && pendingSource != null){
			tryPlace( (int)( wx / TILE ), (int)( wy / TILE ) );
			return;
		}

		RaidUnit u = combat.attackerAt( wx, wy );
		if (u != null){
			unitOps.toggleSelect( u );
			updateHint();
			return;
		}
		RaidUnit enemy = combat.inspectAt( wx, wy );
		if (unitOps.selectionCount() > 0 && enemy != null && !enemy.attacker){
			for (com.shatteredpixel.shatteredpixeldungeon.home.HomeUnit unit : unitOps.selectedUnits()){
				((RaidUnit)unit).commandFocus( enemy );
			}
			return;
		}
		if (unitOps.selectionCount() > 0){
			unitOps.issueMove( wx, wy );
		}
	}

	private void setInspecting( boolean enabled ){
		inspecting = enabled;
		if (enabled && armed != null) disarm();
		inspectBtn.icon().hardlight( enabled ? 0xFFE183 : 0xFFFFFF );
		if (enabled) toast( Messages.get( HomeScene.class, "raid_inspect_tip" ) );
	}

	private void showUnitInfo( RaidUnit unit ){
		modalOpen = true;
		unitInfo = new WndHomeUnitInfo( unit.troop, unit.level,
				Messages.get( HomeScene.class, unit.attacker ? "unit_side_attack" : "unit_side_defense" ),
				unit.source, () -> unit.hp, () -> unit.maxHp, () -> unit.shield, unit.status,
				unit::ammo, unit.isFlyCopy(), unit.ronin == null ? null : unit.ronin::amount, () -> {
					unitInfo = null;
					modalOpen = false;
				} );
		add( unitInfo );
	}

	private void updateSelectionBox( int screenX, int screenY ){
		PointF a = Camera.main.screenToCamera( (int)startX, (int)startY );
		PointF b = Camera.main.screenToCamera( screenX, screenY );
		float left = Math.min( a.x, b.x ), right = Math.max( a.x, b.x );
		float top = Math.min( a.y, b.y ), bottom = Math.max( a.y, b.y );
		selectionBox.x = left;
		selectionBox.y = top;
		selectionBox.size( right - left, bottom - top );
		selectionBox.visible = true;
	}
}

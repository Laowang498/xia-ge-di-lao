/*
 * 家园矿洞首层场景（2026-12-07）。
 *
 * 数据全部来自 HomeMine（固定种子地形 / 矿点 / 怪物 / 探索队 / 洞内建筑），
 * 场景层只持有 RaidCombat 的运行时单位与建筑视图：
 *  - 探索队 = RaidUnit defenders，洞内怪物 = RaidUnit attackers；
 *  - 怪物只在当前视野内显示，已探索地形与矿点保留暗色；
 *  - 建造、开采、返程与全灭都通过 HomeMine 回写并落盘。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuildingArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeConstruction;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMine;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitOps;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidCombat;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidUnit;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;
import com.watabou.input.PointerEvent;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MineScene extends PixelScene {

	private static final int TILE = 16;
	private static final int TILES = HomeMine.SIZE;
	private static final int MAP_PX = TILES * TILE;
	private static final int TRANSPARENT_FRAME = 63;
	private static final int TEXT = 0xFFFFFF;
	private static final HomeMine.Resource[] HUD_RESOURCES = {
			HomeMine.Resource.WOOD, HomeMine.Resource.STONE, HomeMine.Resource.FOOD,
			HomeMine.Resource.IRON, HomeMine.Resource.GOLD
	};
	private static final int[] HUD_ICONS = {0, 1, 2, 4, 5};

	private static float clamp( float v, float min, float max ){
		return Math.max( min, Math.min( max, v ) );
	}

	private HomeMine mine;
	private RaidCombat combat;
	private final HomeUnitOps unitOps = new HomeUnitOps();

	private Group buildingLayer, constructionLayer, unitLayer, fxLayer, fogLayer, oreLayer, dropLayer, hud;
	private final HashMap<Long, RaidUnit> explorerViews = new LinkedHashMap<>();
	private final HashMap<Integer, FoodDropView> dropViews = new LinkedHashMap<>();
	private final HashMap<RaidUnit, HomeMine.Explorer> explorerStates = new LinkedHashMap<>();
	private final HashMap<RaidUnit, HomeMine.Monster> monsterStates = new LinkedHashMap<>();
	private final HashMap<RaidBuilding, HomeMine.MineBuilding> buildingStates = new LinkedHashMap<>();
	private final HashMap<RaidBuilding, MineConstructionFx> constructionFx = new LinkedHashMap<>();
	private final HashMap<Integer, ColorBlock> fogCells = new HashMap<>();
	private final HashMap<Integer, Image> oreViews = new HashMap<>();

	private RenderedTextBlock[] resourceTexts;
	private RenderedTextBlock objectiveLabel, hintLabel, toastLabel;
	private StyledButton buildBtn, moveBtn, exitBtn, zoomOutBtn, zoomInBtn, cancelBuildBtn;
	private float hudBottom, toastT;
	private boolean leaving, modal, defeatShown;

	private HomeBuilding.Type armedBuild;
	private boolean relocating;
	private RaidBuilding relocateTarget;
	private ColorBlock relocateHighlight;
	private MineBuildPanel buildPanel;
	private MineStoragePanel storagePanel;
	private PointerArea mapArea;

	/** 相机：fitZoom 为整图适配缩放，zoomMultiplier 为玩家缩放倍率（1~4）。 */
	private float fitZoom = 1f, zoomMultiplier = 1f;
	private final HashMap<Integer, PointF> pointers = new HashMap<>();
	private float pinchDistance, pinchZoom;
	private float startX, startY, lastX, lastY;
	private boolean moved, pinched, startedOnUi;

	private float fogTimer, syncTimer, hudTimer, saveTimer, haulTimer;

	private RectF safe = new RectF();

	private final InputProcessor gesture = new InputAdapter() {
		@Override
		public boolean touchDown( int screenX, int screenY, int pointer, int button ){
			if (modal || leaving || button == Input.Buttons.RIGHT) return false;
			pointers.put( pointer, new PointF( screenX, screenY ) );
			if (pointers.size() == 1){
				startX = lastX = screenX;
				startY = lastY = screenY;
				moved = false;
				pinched = false;
				startedOnUi = uiHit( screenX, screenY );
			} else if (pointers.size() == 2){
				pinched = true;
				moved = true;
				pinchDistance = pointerDistance();
				pinchZoom = Camera.main.zoom;
			}
			// 不消费 DOWN：让 PointerEvent 继续派发给 HUD 与地图 PointerArea
			return false;
		}

		@Override
		public boolean touchDragged( int screenX, int screenY, int pointer ){
			PointF p = pointers.get( pointer );
			if (p == null) return false;
			p.set( screenX, screenY );
			if (startedOnUi) return false;

			if (pointers.size() >= 2){
				float distance = pointerDistance();
				if (pinchDistance > 0f && distance > 0f){
					float target = clamp( pinchZoom * distance / pinchDistance,
							fitZoom, fitZoom * 4f );
					zoomTo( target, pointerMidpoint() );
				}
				pinched = true;
				return true;
			}

			float dx = screenX - lastX, dy = screenY - lastY;
			if (!moved && Math.hypot( screenX - startX, screenY - startY ) > 12f) moved = true;
			if (moved && zoomMultiplier > 1.001f){
				Camera.main.scroll.x -= dx / Camera.main.zoom;
				Camera.main.scroll.y -= dy / Camera.main.zoom;
				clampMap();
			}
			lastX = screenX;
			lastY = screenY;
			return true;
		}

		@Override
		public boolean touchUp( int screenX, int screenY, int pointer, int button ){
			if (!pointers.containsKey( pointer )) return false;
			pointers.remove( pointer );
			if (pointers.size() == 1){
				PointF rest = pointers.values().iterator().next();
				lastX = rest.x;
				lastY = rest.y;
				pinched = false;
			}
			// 点击交给 mapArea / HUD 的 PointerArea 处理，避免与 UI 事件竞争
			return false;
		}

		@Override
		public boolean touchCancelled( int screenX, int screenY, int pointer, int button ){
			resetGesture();
			return false;
		}
	};

	private void resetGesture(){
		pointers.clear();
		moved = false;
		pinched = false;
		pinchDistance = 0f;
	}

	private float pointerDistance(){
		if (pointers.size() < 2) return 0f;
		java.util.Iterator<PointF> it = pointers.values().iterator();
		PointF a = it.next(), b = it.next();
		return (float)Math.hypot( a.x - b.x, a.y - b.y );
	}

	private PointF pointerMidpoint(){
		java.util.Iterator<PointF> it = pointers.values().iterator();
		PointF a = it.next(), b = it.next();
		return new PointF( (a.x + b.x) / 2f, (a.y + b.y) / 2f );
	}

	@Override
	public void create(){
		super.create();

		//正常从家园进入时已初始化；调试直达（jump.mine）时自行补齐。
		MetaProgress.loadGlobal();
		GardenData.ensureInitialized();
		HomeData.ensureWorld();

		safe = getCommonInsets();

		mine = HomeData.mine();
		if (!mine.unlocked()){
			leaveNow();
			return;
		}
		if (!mine.expedition()) mine.begin( HomeData.troopUnits() );
		if (mine.explorers().isEmpty()){
			mine.returnHome();
			modal = true;
			add( new WndOptions( msg( "mine_no_team_title" ), msg( "mine_no_team_body" ),
					msg( "mine_back" ), msg( "mine_back" ) ) {
				@Override
				protected void onSelect( int index ){
					leaveNow();
				}
			} );
			return;
		}

		buildTerrain();
		oreLayer = new Group();
		add( oreLayer );
		buildOres();

		dropLayer = new Group();
		add( dropLayer );
		buildFoodDrops();

		//统一 Y-sort 世界层：矿洞建筑、探险者与怪物按底边 Y 正确遮挡
		com.shatteredpixel.shatteredpixeldungeon.home.HomeYSortGroup worldLayer =
				new com.shatteredpixel.shatteredpixeldungeon.home.HomeYSortGroup();
		add( worldLayer );
		buildingLayer = worldLayer;
		unitLayer = worldLayer;
		constructionLayer = new Group();
		add( constructionLayer );
		fxLayer = new Group();
		add( fxLayer );
		fogLayer = new Group();
		add( fogLayer );
		buildFog();

		combat = new RaidCombat( mine, buildingLayer, unitLayer, fxLayer );
		combat.unitOps = unitOps;
		for (HomeMine.MineBuilding state : mine.buildings()){
			RaidBuilding rb = combat.addMineBuilding( state );
			buildingStates.put( rb, state );
			addConstructionFx( rb, state );
		}
		for (HomeMine.Explorer state : mine.explorers()){
			HomeData.TroopUnit source = findTroop( state.id );
			if (source == null) continue;
			RaidUnit unit = combat.addMineExplorer( source, state );
			unitOps.register( unit );
			explorerViews.put( state.id, unit );
			explorerStates.put( unit, state );
		}
		for (HomeMine.Monster state : mine.monsters()){
			if (!HomeMine.alive( state )) continue;
			monsterStates.put( combat.addMineEnemy( state ), state );
		}
		combat.evictUnitsFromBlockedCells();
		combat.start();

		buildHud();
		refreshFog();
		setupCamera();

		// 地图点击统一走 PointerArea：HUD 按钮同样走 PointerEvent，
		// 这样高 DPI 设备上不会因自定义 InputProcessor 抢先消费而点不动 UI。
		mapArea = new PointerArea( 0, 0, MAP_PX, MAP_PX ){
			@Override
			protected void onClick( PointerEvent event ){
				if (modal || leaving || moved || pinched || startedOnUi) return;
				int sx = (int)event.current.x, sy = (int)event.current.y;
				if (uiHit( sx, sy )) return;
				PointF p = Camera.main.screenToCamera( sx, sy );
				handleTap( p.x, p.y );
			}
		};
		mapArea.blockLevel = PointerArea.NEVER_BLOCK;
		add( mapArea );

		Game.inputHandler.addInputProcessor( gesture );
	}

	private void buildTerrain(){
		ColorBlock bg = new ColorBlock( MAP_PX + 200, MAP_PX + 200, 0xFF0C0A09 );
		bg.x = -100f;
		bg.y = -100f;
		add( bg );

		TextureFilm film = new TextureFilm( Assets.Environment.TILES_SEWERS, TILE, TILE );
		int[] floor = new int[TILES * TILES];
		int[] wall = new int[TILES * TILES];
		for (int y = 0; y < TILES; y++){
			for (int x = 0; x < TILES; x++){
				int i = y * TILES + x;
				if (mine.wall( x, y )){
					floor[i] = TRANSPARENT_FRAME;
					wall[i] = wallFrame( x, y );
				} else if (x == HomeMine.EXIT_X && y == HomeMine.EXIT_Y){
					floor[i] = DungeonTileSheet.ENTRANCE;
					wall[i] = TRANSPARENT_FRAME;
				} else {
					floor[i] = floorFrame( x, y );
					wall[i] = TRANSPARENT_FRAME;
				}
			}
		}
		Tilemap floorMap = new Tilemap( Assets.Environment.TILES_SEWERS, film );
		floorMap.map( floor, TILES );
		add( floorMap );
		Tilemap wallMap = new Tilemap( Assets.Environment.TILES_SEWERS, film );
		wallMap.map( wall, TILES );
		add( wallMap );
	}

	private static int floorFrame( int x, int y ){
		int v = Math.abs( (x * 73856093) ^ (y * 19349663) ) % 5;
		switch (v){
			case 0: return DungeonTileSheet.FLOOR;
			case 1: return DungeonTileSheet.FLOOR_ALT_1;
			case 2: return DungeonTileSheet.FLOOR_ALT_2;
			case 3: return DungeonTileSheet.FLOOR_SP;
			default: return DungeonTileSheet.FLOOR;
		}
	}

	/** 内部墙体拼接帧（与地牢渲染同一口径）：右侧/右下/左下/左侧开口位。 */
	private int wallFrame( int x, int y ){
		int frame = DungeonTileSheet.WALLS_INTERNAL;
		if (!mine.wall( x + 1, y )) frame += 1;
		if (!mine.wall( x + 1, y + 1 )) frame += 2;
		if (!mine.wall( x - 1, y + 1 )) frame += 4;
		if (!mine.wall( x - 1, y )) frame += 8;
		return frame;
	}

	private void buildOres(){
		for (HomeMine.Ore ore : mine.ores()){
			if (ore.remaining <= 0) continue;
			Image art;
			float scale;
			int fw, fh;
			if (ore.type == HomeMine.OreType.STONE){
				art = new Image( "sprites/elfdefense/deco_rock.png" );
				TextureFilm film = new TextureFilm( "sprites/elfdefense/deco_rock.png", 64, 44 );
				art.frame( film.get( Math.abs( ore.cell * 7 + ore.cell / TILES * 13 ) % 2 ) );
				fw = 64; fh = 44; scale = 24f / 64f;
			} else {
				art = new Image( ore.type == HomeMine.OreType.GOLD
						? "environment/home_gold_ore.png" : "environment/home_iron_ore.png" );
				art.frame( 0, 0, 16, 16 );
				fw = 16; fh = 16; scale = 1f;
			}
			art.texture.filter( Texture.NEAREST, Texture.NEAREST );
			art.scale.set( scale );
			art.x = ore.cell % TILES * TILE + (TILE - fw * scale) / 2f;
			art.y = ore.cell / TILES * TILE + TILE - fh * scale;
			oreLayer.add( art );
			oreViews.put( ore.cell, art );
		}
	}

	/** 采空的矿点立即从场景移除图标（余量已由 HomeMine 持久化）。 */
	private void refreshOres(){
		Iterator<Map.Entry<Integer, Image>> it = oreViews.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<Integer, Image> entry = it.next();
			HomeMine.Ore ore = mine.oreAt( entry.getKey() % TILES, entry.getKey() / TILES );
			if (ore == null || ore.remaining <= 0){
				entry.getValue().killAndErase();
				entry.getValue().destroy();
				it.remove();
			}
		}
	}

	//*************************** 地面食物掉落 ***************************

	private void buildFoodDrops(){
		for (HomeMine.FoodDrop drop : mine.foodDrops()) addFoodDropView( drop );
	}

	private void addFoodDropView( HomeMine.FoodDrop drop ){
		if (dropLayer == null || dropViews.containsKey( drop.index )) return;
		FoodDropView view = new FoodDropView( drop );
		view.visible = mine.visible( drop.x, drop.y );
		dropViews.put( drop.index, view );
		dropLayer.add( view );
	}

	private void refreshFoodDrops(){
		if (dropLayer == null) return;
		HashSet<Integer> alive = new HashSet<>();
		for (HomeMine.FoodDrop drop : mine.foodDrops()){
			alive.add( drop.index );
			FoodDropView view = dropViews.get( drop.index );
			if (view == null){
				addFoodDropView( drop );
				view = dropViews.get( drop.index );
			}
			if (view != null) view.refresh();
		}
		Iterator<Map.Entry<Integer, FoodDropView>> it = dropViews.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<Integer, FoodDropView> entry = it.next();
			if (alive.contains( entry.getKey() )) continue;
			entry.getValue().killAndErase();
			entry.getValue().destroy();
			it.remove();
		}
	}

	private class FoodDropView extends Group {
		private final HomeMine.FoodDrop drop;
		private final Image icon;
		private final RenderedTextBlock label;

		FoodDropView( HomeMine.FoodDrop drop ){
			this.drop = drop;
			icon = HomeResourceArt.icon( HomeSnapshot.RES_FOOD, 14f );
			icon.x = -7f;
			icon.y = -7f;
			add( icon );
			label = renderTextBlock( String.valueOf( drop.amount ), 5 );
			label.hardlight( 0xFFE7B15A );
			label.setPos( -3f, 8f );
			add( label );
			refresh();
		}

		void refresh(){
			icon.x = drop.x - 7f;
			icon.y = drop.y - 7f;
			label.text( String.valueOf( drop.amount ) );
			label.setPos( drop.x - 3f, drop.y + 8f );
		}
	}

	private void buildFog(){
		for (int i = 0; i < TILES * TILES; i++){
			ColorBlock block = new ColorBlock( TILE, TILE, 0xFF000000 );
			block.x = i % TILES * TILE;
			block.y = i / TILES * TILE;
			block.visible = false;
			fogLayer.add( block );
			fogCells.put( i, block );
		}
	}

	private void refreshFog(){
		if (combat == null) return;
		mine.beginVisibility();
		for (RaidUnit unit : combat.explorers()){
			if (unit.dead) continue;
			mine.reveal( unit.x, unit.y, unit.troop.detectRangePx() );
		}
		for (int i = 0; i < TILES * TILES; i++){
			ColorBlock block = fogCells.get( i );
			boolean visible = mine.visible( HomeMine.center( i % TILES ), HomeMine.center( i / TILES ) );
			if (visible){
				block.visible = false;
			} else {
				block.visible = true;
				block.alpha( mine.explored( i ) ? 0.62f : 1f );
			}
		}
		for (Map.Entry<RaidUnit, HomeMine.Monster> entry : monsterStates.entrySet()){
			RaidUnit unit = entry.getKey();
			if (unit.dead){
				unit.visible = false;
				continue;
			}
			unit.visible = mine.visible( unit.x, unit.y );
		}
		//巨型史莱姆分裂体不在 monsterStates 中，也必须跟随迷雾显隐。
		for (RaidUnit unit : combat.attackers()){
			if (monsterStates.containsKey( unit )) continue;
			if (unit.dead){
				unit.visible = false;
				continue;
			}
			unit.visible = mine.visible( unit.x, unit.y );
		}
		for (FoodDropView view : dropViews.values()){
			view.visible = mine.visible( view.drop.x, view.drop.y );
		}
	}

	private void setupCamera(){
		Camera cam = Camera.main;
		cam.fullScreen = false;
		cam.x = 0;
		cam.y = Math.max( 0, uiCamera.cameraToScreen( 0, hudBottom ).y );
		float viewWidth = Math.max( 1, screenWidth() );
		float viewHeight = Math.max( 1, screenHeight() - cam.y );
		fitZoom = Math.min( viewWidth, viewHeight ) / MAP_PX;
		zoomMultiplier = clamp( zoomMultiplier, 1f, 4f );
		float zoom = fitZoom * zoomMultiplier;
		cam.zoom( zoom );
		cam.resize( (int)Math.ceil( viewWidth / zoom ), (int)Math.ceil( viewHeight / zoom ) );
		cam.setCenterOffset( 0f, 0f );
		cam.snapTo( new PointF( MAP_PX / 2f, MAP_PX / 2f ) );
		if (zoomMultiplier <= 1.001f) centerCamera(); else clampMap();
	}

	/** 实际渲染表面（部分高 DPI 机型上小于触摸坐标空间 Game.width/height）。 */
	private static int screenWidth(){ return com.badlogic.gdx.Gdx.graphics.getBackBufferWidth(); }

	private static int screenHeight(){ return com.badlogic.gdx.Gdx.graphics.getBackBufferHeight(); }

	private void zoomTo( float targetZoom, PointF screenFocus ){
		Camera cam = Camera.main;
		float zoom = clamp( targetZoom, fitZoom, fitZoom * 4f );
		zoomMultiplier = zoom / Math.max( 0.0001f, fitZoom );
		PointF world = cam.screenToCamera( (int)screenFocus.x, (int)screenFocus.y );
		cam.zoom( zoom );
		cam.resize( (int)Math.ceil( screenWidth() / zoom ), (int)Math.ceil( (screenHeight() - cam.y) / zoom ) );
		cam.snapTo( world );
		if (zoomMultiplier <= 1.001f) centerCamera(); else clampMap();
	}

	private void centerCamera(){
		Camera cam = Camera.main;
		cam.scroll.x = (MAP_PX - cam.width) / 2f;
		cam.scroll.y = (MAP_PX - cam.height) / 2f;
	}

	private void clampMap(){
		Camera cam = Camera.main;
		cam.scroll.x = cam.width >= MAP_PX ? (MAP_PX - cam.width) / 2f
				: clamp( cam.scroll.x, 0f, MAP_PX - cam.width );
		cam.scroll.y = cam.height >= MAP_PX ? (MAP_PX - cam.height) / 2f
				: clamp( cam.scroll.y, 0f, MAP_PX - cam.height );
	}

	//*************************** HUD ***************************

	private void buildHud(){
		//部分高 DPI 机型上 Gdx 表面宽小于 Game.width（触摸坐标系），
		//UI 相机会被压缩绘制，但命中测试仍按 zoom 计算，导致按钮“看得见点不到”。
		//把 UI 相机的 zoom 校正为 表面宽度/逻辑宽度，使绘制与 PointerArea 命中一致。
		float uiZoom = com.badlogic.gdx.Gdx.graphics.getBackBufferWidth() / Math.max( 1f, uiCamera.width );
		if (uiZoom > 0.1f && Math.abs( uiZoom - uiCamera.zoom ) > 0.01f){
			float w = uiCamera.width, h = uiCamera.height;
			uiCamera.zoom( uiZoom );
			uiCamera.resize( (int)w, (int)h );
		}
		hud = new Group();
		hud.camera = uiCamera;
		add( hud );

		float W = uiCamera.width;
		float left = safe.left + 4f;
		float right = W - safe.right - 4f;
		hudBottom = safe.top + 44f;
		ColorBlock bar = new ColorBlock( W, hudBottom, 0xF2181410 );
		hud.add( bar );

		RenderedTextBlock title = renderTextBlock( 8 );
		title.hardlight( 0xFFD24A );
		title.text( msg( "mine_title" ) );
		title.setPos( left, safe.top + 4f );
		hud.add( title );

		exitBtn = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_exit" ), 7 ){
			@Override
			protected void onClick(){
				confirmExit();
			}
		};
		exitBtn.setRect( right - 38f, safe.top + 3f, 38f, 17f );
		hud.add( exitBtn );

		buildBtn = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_build" ), 7 ){
			@Override
			protected void onClick(){
				openBuildMenu();
			}
		};
		buildBtn.setRect( right - 70f, safe.top + 3f, 30f, 17f );
		hud.add( buildBtn );

		moveBtn = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_move" ), 7 ){
			@Override
			protected void onClick(){
				if (relocating) cancelRelocate( true );
				else startRelocate( null );
			}
		};
		moveBtn.setRect( right - 102f, safe.top + 3f, 30f, 17f );
		hud.add( moveBtn );

		float zoomY = uiCamera.height - safe.bottom - 40f;
		zoomOutBtn = new StyledButton( Chrome.Type.GREY_BUTTON, "-", 9 ){
			@Override
			protected void onClick(){
				zoomTo( Camera.main.zoom / 1.35f, new PointF( screenWidth() / 2f,
						(Camera.main.y + screenHeight()) / 2f ) );
			}
		};
		zoomOutBtn.setRect( right - 44f, zoomY, 20f, 16f );
		hud.add( zoomOutBtn );
		zoomInBtn = new StyledButton( Chrome.Type.GREY_BUTTON, "+", 9 ){
			@Override
			protected void onClick(){
				zoomTo( Camera.main.zoom * 1.35f, new PointF( screenWidth() / 2f,
						(Camera.main.y + screenHeight()) / 2f ) );
			}
		};
		zoomInBtn.setRect( right - 22f, zoomY, 20f, 16f );
		hud.add( zoomInBtn );

		cancelBuildBtn = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_cancel_build" ), 7 ){
			@Override
			protected void onClick(){
				if (relocating){
					cancelRelocate( true );
				} else {
					armedBuild = null;
					refreshHint();
					toast( msg( "mine_build_cancelled" ) );
				}
			}
		};
		cancelBuildBtn.setRect( right - 76f, zoomY - 20f, 74f, 16f );
		cancelBuildBtn.visible = false;
		hud.add( cancelBuildBtn );

		objectiveLabel = renderTextBlock( 7 );
		objectiveLabel.hardlight( 0xE8E8E8 );
		objectiveLabel.setPos( left, safe.top + 18f );
		hud.add( objectiveLabel );

		float resWidth = (right - left) / HUD_RESOURCES.length;
		resourceTexts = new RenderedTextBlock[HUD_RESOURCES.length];
		for (int i = 0; i < HUD_RESOURCES.length; i++){
			float x = left + i * resWidth;
			Image icon = HomeResourceArt.icon( HUD_ICONS[i], 9f );
			icon.x = x;
			icon.y = safe.top + 30f;
			hud.add( icon );
			RenderedTextBlock amount = renderTextBlock( 6 );
			amount.setPos( x + 10f, safe.top + 31f );
			hud.add( amount );
			resourceTexts[i] = amount;
		}

		hintLabel = renderTextBlock( 7 );
		hintLabel.hardlight( 0xFFD24A );
		hintLabel.maxWidth( (int)Math.max( 1f, right - left ) );
		hintLabel.setPos( left, uiCamera.height - safe.bottom - 12f );
		hud.add( hintLabel );

		toastLabel = renderTextBlock( 7 );
		toastLabel.hardlight( TEXT );
		toastLabel.maxWidth( (int)Math.max( 1f, right - left ) );
		toastLabel.visible = false;
		hud.add( toastLabel );

		refreshHud();
		refreshHint();
	}

	private void refreshHud(){
		if (hud == null) return;
		for (int i = 0; i < HUD_RESOURCES.length; i++){
			resourceTexts[i].text( String.valueOf( mine.storageAmount( HUD_RESOURCES[i] ) ) );
		}
		int workings = 0;
		for (HomeMine.MineBuilding building : mine.buildings()){
			if (building.data.type == HomeBuilding.Type.MINE && building.data.operational()) workings++;
		}
		objectiveLabel.text( msg( "mine_objective", mine.remainingOreCount(), mine.livingMonsterCount(), workings ) );
		if (oreLayer != null) refreshOres();
		refreshFoodDrops();
	}

	private void refreshHint(){
		if (hintLabel == null) return;
		if (cancelBuildBtn != null){
			cancelBuildBtn.visible = armedBuild != null || relocating;
			cancelBuildBtn.text( msg( relocating ? "mine_cancel_move" : "mine_cancel_build" ) );
		}
		if (armedBuild != null){
			hintLabel.text( msg( "mine_place_hint", mineBuildingName( armedBuild ),
					armedBuild.w(), armedBuild.h() ) );
		} else if (relocating){
			if (relocateTarget != null && relocateTarget.data != null){
				hintLabel.text( msg( "mine_move_target_hint",
						mineBuildingName( relocateTarget.data.type ),
						relocateTarget.data.w, relocateTarget.data.h ) );
			} else {
				hintLabel.text( msg( "mine_move_select" ) );
			}
		} else {
			hintLabel.text( msg( "mine_hint" ) );
		}
		hintLabel.setPos( safe.left + 4f, uiCamera.height - safe.bottom - 12f );
	}

	/** 矿洞建造类型名：使用 minescene 自有键，避免跨场景取文本失败显示 NO TEXT。 */
	private String mineBuildingName( HomeBuilding.Type type ){
		switch (type){
			case MINE: return msg( "b_mine" );
			case WALL: return msg( "b_wall" );
			case TOWER: return msg( "b_tower" );
			case SPEAR_TOWER: return msg( "b_spear_tower" );
			case CRYSTAL_TOWER: return msg( "b_crystal_tower" );
			case ARCHER_TOWER: return msg( "b_archer_tower" );
			case CANNON_TOWER: return msg( "b_cannon_tower" );
			case WOOD_STORAGE: return msg( "b_wood_storage" );
			case STONE_STORAGE: return msg( "b_stone_storage" );
			case FOOD_STORAGE: return msg( "b_food_storage" );
			default: return type.name();
		}
	}

	private boolean uiHit( int screenX, int screenY ){
		PointF p = uiCamera.screenToCamera( screenX, screenY );
		if (p.y < hudBottom) return true;
		return inside( zoomOutBtn, p ) || inside( zoomInBtn, p ) || inside( cancelBuildBtn, p );
	}

	private boolean inside( StyledButton button, PointF p ){
		return button != null && button.visible && button.active
				&& p.x >= button.left() && p.x < button.right()
				&& p.y >= button.top() && p.y < button.bottom();
	}



	//*************************** 施工进度与动画 ***************************

	private void addConstructionFx( RaidBuilding building, HomeMine.MineBuilding state ){
		if (building == null || state == null || state.data.construction == null) return;
		MineConstructionFx fx = new MineConstructionFx( building, state );
		constructionFx.put( building, fx );
		constructionLayer.add( fx );
	}

	/** 与家园建造同款的锤子动画 + 底部进度条 + 剩余时间。 */
	private class MineConstructionFx extends Group {
		private final RaidBuilding building;
		private final HomeMine.MineBuilding state;
		private final HomeConstruction project;
		private final Image hammer;
		private final ColorBlock bar;
		private final RenderedTextBlock time;
		private final float barX, width;
		private float elapsed;
		private long lastSecond = -1;
		private boolean done;

		MineConstructionFx( RaidBuilding building, HomeMine.MineBuilding state ){
			this.building = building;
			this.state = state;
			this.project = state.data.construction;

			HomeBuilding data = state.data;
			float x = data.x * TILE, y = data.y * TILE;
			float w = data.w * TILE, h = data.h * TILE;

			ColorBlock shade = new ColorBlock( w, h, 0x55000000 );
			shade.x = x;
			shade.y = y;
			add( shade );

			hammer = new Image( "environment/home_work_build.png" );
			hammer.texture.filter( Texture.NEAREST, Texture.NEAREST );
			hammer.x = Math.round( x + w * 0.5f - 27f );
			hammer.y = Math.round( y + h * 0.35f - 22f );
			add( hammer );

			width = Math.min( w - 4f, 56f );
			barX = x + (w - width) / 2f;
			float barY = y + h - 6f;
			ColorBlock background = new ColorBlock( width, 3f, 0xCC16181D );
			background.x = barX;
			background.y = barY;
			add( background );
			bar = new ColorBlock( 0f, 3f, 0xFFE7B15A );
			bar.x = barX;
			bar.y = barY;
			add( bar );

			// 注意：直接 new RenderedTextBlock 时内部 zoom 默认为 0，必须显式设回 1，否则文字缩放为 0 不显示。
			time = new RenderedTextBlock( "", 8 );
			time.zoom( 1f );
			time.hardlight( 0xFFE6A8 );
			add( time );
			update();
		}

		@Override
		public void update(){
			super.update();
			if (done) return;
			elapsed = (elapsed + Game.elapsed) % 1f;
			int frame = Math.min( 11, (int)(elapsed * 12f) );
			int fx = frame % 3 * 54, fy = frame / 3 * 34;
			hammer.frame( hammer.texture.uvRect( fx, fy, fx + 54, fy + 34 ) );

			long now = System.currentTimeMillis();
			long remaining = project.remainingMs( now );
			bar.size( width * project.progress( now ), 3f );
			long seconds = (remaining + 999L) / 1000L;
			if (seconds != lastSecond){
				lastSecond = seconds;
				time.text( formatDuration( remaining ) );
				time.setPos( Math.round( barX + (width - time.width()) / 2f ), bar.y - 10f );
			}
			if (project.complete( now )){
				done = true;
				toast( msg( "mine_build_done", mineBuildingName( state.data.type ) ) );
				dispose();
			}
		}

		void dispose(){
			constructionFx.remove( building );
			killAndErase();
			destroy();
		}
	}

	private static String formatDuration( long ms ){
		long seconds = Math.max( 0L, (ms + 999L) / 1000L );
		return String.format( "%d:%02d", seconds / 60, seconds % 60 );
	}

	//*************************** 矿洞仓库面板 ***************************

	private static int storageIcon( HomeMine.Resource resource ){
		switch (resource){
			case WOOD: return 0;
			case STONE: return 1;
			case FOOD: return 2;
			case IRON: return 4;
			case GOLD: return 5;
			default: return 0;
		}
	}

	private class MineStoragePanel extends Group {
		private final RenderedTextBlock[] values;
		private final float[] rowY;
		private final float textX, textRight;
		private float refreshTimer;

		MineStoragePanel(){
			camera = uiCamera;

			float W = uiCamera.width, H = uiCamera.height;
			ColorBlock scrim = new ColorBlock( W, H, 0xCC000000 );
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			float pw = Math.min( availW - 12f, 290f );
			float ph = Math.min( availH - 12f, 224f );
			float px = align( safe.left + (availW - pw) / 2f );
			float py = align( safe.top + (availH - ph) / 2f );

			ColorBlock panel = new ColorBlock( pw, ph, 0xF018120C );
			panel.x = px;
			panel.y = py;
			add( panel );
			border( panel.x, panel.y, pw, ph, 0xCC3F8F7A );

			RenderedTextBlock title = renderTextBlock( msg( "mine_storage_title" ), 10 );
			title.hardlight( 0xFFD24A );
			title.setPos( px + (pw - title.width()) / 2f, py + 5f );
			add( title );

			RenderedTextBlock body = renderTextBlock( msg( "mine_storage_body" ), 6 );
			body.hardlight( 0xBBBBBB );
			body.maxWidth( (int)Math.max( 1f, pw - 12f ) );
			body.setPos( px + 6f, py + 19f );
			add( body );

			float ix = px + 8f;
			float iw = pw - 16f;
			textX = ix + 14f;
			textRight = ix + iw;
			float y = py + 24f + Math.max( 12f, body.height() ) + 4f;
			HomeMine.Resource[] resources = HomeMine.Resource.values();
			values = new RenderedTextBlock[resources.length];
			rowY = new float[resources.length];
			for (int i = 0; i < resources.length; i++){
				HomeMine.Resource resource = resources[i];
				Image icon = HomeResourceArt.icon( storageIcon( resource ), 10f );
				icon.x = ix;
				icon.y = y + 1f;
				add( icon );

				RenderedTextBlock name = renderTextBlock(
						Messages.get( HomeScene.class, "res_" + resource.key ), 7 );
				name.hardlight( 0xE8E8E8 );
				name.setPos( textX, y );
				add( name );

				values[i] = renderTextBlock( "", 7 );
				values[i].hardlight( 0xFFE6A8 );
				add( values[i] );
				rowY[i] = y;
				y += 18f;
			}

			StyledButton close = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_storage_close" ), 8 ){
				@Override
				protected void onClick(){
					closeStoragePanel();
				}
			};
			close.setRect( px + 8f, py + ph - 24f, 74f, 18f );
			add( close );

			StyledButton exit = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_storage_exit" ), 8 ){
				@Override
				protected void onClick(){
					closeStoragePanel();
					confirmExit();
				}
			};
			exit.setRect( px + pw - 92f, py + ph - 24f, 84f, 18f );
			add( exit );

			refresh();
		}

		private void refresh(){
			HomeMine.Resource[] resources = HomeMine.Resource.values();
			for (int i = 0; i < resources.length; i++){
				values[i].text( msg( "mine_storage_capacity",
						mine.storageAmount( resources[i] ), mine.capacity( resources[i] ) ) );
				values[i].setPos( textRight - values[i].width(), rowY[i] );
			}
		}

		private void border( float x, float y, float w, float h, int color ){
			ColorBlock top = new ColorBlock( w, 1f, color ); top.x = x; top.y = y; add( top );
			ColorBlock bottom = new ColorBlock( w, 1f, color ); bottom.x = x; bottom.y = y + h - 1f; add( bottom );
			ColorBlock left = new ColorBlock( 1f, h, color ); left.x = x; left.y = y; add( left );
			ColorBlock right = new ColorBlock( 1f, h, color ); right.x = x + w - 1f; right.y = y; add( right );
		}

		@Override
		public void update(){
			super.update();
			refreshTimer -= Game.elapsed;
			if (refreshTimer <= 0f){
				refreshTimer = 0.25f;
				refresh();
			}
		}
	}

	//*************************** 建造面板 ***************************

	/** 与家园建造列表同款：建筑贴图图标 + 名称 + 资源消耗，按生产/防御分组。 */
	private class MineBuildPanel extends Group {

		private static final float CARD_H = 34f;
		private static final float SECTION_H = 10f;
		private static final float GAP = 3f;

		MineBuildPanel(){
			camera = uiCamera;

			float W = uiCamera.width, H = uiCamera.height;
			ColorBlock scrim = new ColorBlock( W, H, 0xCC000000 );
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			float pw = Math.min( availW - 12f, 320f );
			float ph = Math.min( availH - 12f, 340f );
			float px = align( safe.left + (availW - pw) / 2f );
			float py = align( safe.top + (availH - ph) / 2f );

			ColorBlock panel = new ColorBlock( pw, ph, 0xF018120C );
			panel.x = px; panel.y = py;
			add( panel );
			border( panel.x, panel.y, pw, ph, 0xCC3F8F7A );

			float ix = px + 6f;
			float iw = pw - 12f;

			RenderedTextBlock title = renderTextBlock( msg( "mine_build_title" ), 10 );
			title.hardlight( 0xFFD24A );
			title.setPos( px + (pw - title.width()) / 2f, py + 5f );
			add( title );

			StyledButton xClose = new StyledButton( Chrome.Type.GREY_BUTTON, "×", 9 ){
				@Override
				protected void onClick(){
					closeBuildPanel();
				}
			};
			xClose.setRect( px + pw - 18f, py + 3f, 15f, 15f );
			add( xClose );

			RenderedTextBlock hint = renderTextBlock( msg( "mine_build_body" ), 6 );
			hint.hardlight( 0xBBBBBB );
			hint.maxWidth( (int)iw );
			hint.setPos( ix, py + 18f );
			add( hint );

			// 窄屏逻辑宽度可能只有一百多，固定两列才能在无滚动的情况下放下 7 项
			int cols = 2;
			float cardW = (iw - GAP * (cols - 1)) / cols;
			float y = py + 26f + Math.max( 12f, hint.height() ) + 2f;

			y = section( ix, iw, y, Messages.get( HomeScene.class, "build_group_produce" ) );
			card( HomeBuilding.Type.MINE, ix, y, cardW, CARD_H );
			y += CARD_H + GAP;

			y = section( ix, iw, y, Messages.get( HomeScene.class, "build_group_defense" ) );
			HomeBuilding.Type[] defense = {
					HomeBuilding.Type.WALL, HomeBuilding.Type.TOWER,
					HomeBuilding.Type.SPEAR_TOWER, HomeBuilding.Type.CRYSTAL_TOWER,
					HomeBuilding.Type.ARCHER_TOWER, HomeBuilding.Type.CANNON_TOWER
			};
			for (int i = 0; i < defense.length; i++){
				float cx = ix + (i % cols) * (cardW + GAP);
				float cy = y + (i / cols) * (CARD_H + GAP);
				card( defense[i], cx, cy, cardW, CARD_H );
			}
			y += ((defense.length + cols - 1) / cols) * (CARD_H + GAP);

			y = section( ix, iw, y, msg( "mine_build_group_storage" ) );
			HomeBuilding.Type[] storage = {
					HomeBuilding.Type.WOOD_STORAGE, HomeBuilding.Type.STONE_STORAGE,
					HomeBuilding.Type.FOOD_STORAGE
			};
			float storageW = (iw - GAP * (storage.length - 1)) / storage.length;
			for (int i = 0; i < storage.length; i++){
				card( storage[i], ix + i * (storageW + GAP), y, storageW, CARD_H, true );
			}

			StyledButton close = new StyledButton( Chrome.Type.GREY_BUTTON, msg( "mine_cancel" ), 8 ){
				@Override
				protected void onClick(){
					closeBuildPanel();
				}
			};
			close.setRect( px + (pw - 90f) / 2f, py + ph - 25f, 90f, 19f );
			add( close );
		}

		private float section( float x, float width, float y, String text ){
			RenderedTextBlock label = renderTextBlock( text, 8 );
			label.hardlight( 0xFFD24A );
			label.setPos( x, y );
			add( label );
			ColorBlock line = new ColorBlock( Math.max( 10f, width - label.width() - 8f ), 1f, 0x883F8F7A );
			line.x = x + label.width() + 4f;
			line.y = y + 5f;
			add( line );
			return y + SECTION_H;
		}

		private void card( final HomeBuilding.Type type, float x, float y, float w, float h ){
			card( type, x, y, w, h, false );
		}

		private void card( final HomeBuilding.Type type, float x, float y, float w, float h, boolean compact ){
			int[] cost = HomeData.buildCost( type );
			boolean afford = mine.canAffordConstruction( cost );
			ColorBlock bg = new ColorBlock( w, h, afford ? 0xCC2E2418 : 0xAA241C14 );
			bg.x = x; bg.y = y;
			add( bg );
			border( x, y, w, h, afford ? 0xCC3F8F7A : 0x88A04444 );

			Image icon = buildingIcon( type );
			if (icon != null){
				float max = compact ? 14f : 18f;
				float sc = Math.min( max / Math.max( 1f, icon.width ), max / Math.max( 1f, icon.height ) );
				icon.scale.set( sc );
				icon.x = x + 2f + (max - icon.width * sc) / 2f;
				icon.y = y + 2f + (max - icon.height * sc) / 2f;
				add( icon );
			}

			float textX = x + (compact ? 17f : 22f);
			RenderedTextBlock name = renderTextBlock( mineBuildingName( type ), compact ? 5 : 6 );
			name.hardlight( afford ? TEXT : 0x999999 );
			name.maxWidth( (int)Math.max( 20f, w - (compact ? 19f : 24f) ) );
			name.setPos( textX, y + 2f );
			add( name );

			if (!compact){
				RenderedTextBlock size = renderTextBlock( msg( "mine_size_fmt", type.w(), type.h() ), 5 );
				size.hardlight( 0x9FC7B8 );
				size.setPos( textX, y + 12f );
				add( size );
			}

			float cx = x + 2f, cy = y + h - 11f;
			for (int r = 0; r < cost.length; r++){
				if (cost[r] <= 0) continue;
				if (cx > textX && cx + 24f > x + w - 2f){
					cx = textX;
					cy += 9f;
				}
				Image mat = HomeResourceArt.icon( r, compact ? 5f : 6f );
				mat.x = cx;
				mat.y = cy;
				if (!afford) mat.alpha( 0.6f );
				add( mat );
				RenderedTextBlock num = renderTextBlock( String.valueOf( cost[r] ), 5 );
				num.hardlight( afford ? 0xDDDDDD : 0xE06060 );
				num.setPos( cx + (compact ? 6f : 7f), cy - 1f );
				add( num );
				cx += compact ? 17f : 20f;
			}

			if (!afford){
				RenderedTextBlock no = renderTextBlock( msg( "mine_build_no_res" ), 5 );
				no.hardlight( 0xE06060 );
				no.setPos( x + w - no.width() - 2f, y + 3f );
				add( no );
			}

			PointerArea area = new PointerArea( x, y, w, h ){
				@Override
				protected void onClick( PointerEvent event ){
					selectBuildType( type );
				}
			};
			add( area );
		}

		private void border( float x, float y, float w, float h, int color ){
			ColorBlock top = new ColorBlock( w, 1f, color ); top.x = x; top.y = y; add( top );
			ColorBlock bottom = new ColorBlock( w, 1f, color ); bottom.x = x; bottom.y = y + h - 1f; add( bottom );
			ColorBlock left = new ColorBlock( 1f, h, color ); left.x = x; left.y = y; add( left );
			ColorBlock right = new ColorBlock( 1f, h, color ); right.x = x + w - 1f; right.y = y; add( right );
		}
	}

	private Image buildingIcon( HomeBuilding.Type type ){
		String tex = HomeBuildingArt.texture( type );
		if (tex == null) return null;
		Image img = new Image( tex );
		if (HomeBuildingArt.highResolution( type )) img.texture.filter( Texture.LINEAR, Texture.LINEAR );
		TextureFilm film = HomeBuildingArt.frameFilm( type );
		if (film != null){
			img.frame( film.get( HomeBuildingArt.levelFrame( type, 1 ) ) );
		} else if (HomeBuildingArt.film( type ) != null){
			img.frame( HomeBuildingArt.film( type ).get( HomeBuildingArt.levelFrame( type, 1 ) ) );
		}
		return img;
	}

	private void toast( String text ){
		if (toastLabel == null) return;
		toastLabel.text( text );
		toastLabel.setPos( Math.max( 4f, (uiCamera.width - toastLabel.width()) / 2f ), hudBottom + 3f );
		toastLabel.visible = true;
		toastT = 2.2f;
	}

	//*************************** 交互 ***************************

	private void handleTap( float wx, float wy ){
		if (wx < 0f || wy < 0f || wx >= MAP_PX || wy >= MAP_PX) return;
		int cx = (int)( wx / TILE ), cy = (int)( wy / TILE );

		if (cx == HomeMine.EXIT_X && cy == HomeMine.EXIT_Y){
			openStorage();
			return;
		}

		if (relocating){
			if (relocateTarget == null){
				RaidBuilding rb = combat.buildingAt( cx, cy );
				if (rb != null && buildingStates.containsKey( rb )){
					selectRelocateBuilding( rb );
				} else {
					toast( msg( "mine_move_select" ) );
				}
			} else {
				tryRelocate( cx, cy );
			}
			return;
		}

		if (armedBuild != null){
			tryBuild( cx, cy );
			return;
		}

		RaidUnit explorer = combat.explorerAt( wx, wy );
		if (explorer != null){
			unitOps.toggleSelect( explorer );
			return;
		}

		RaidUnit enemy = combat.mineEnemyAt( wx, wy );
		if (enemy != null && mine.visible( enemy.x, enemy.y ) && unitOps.selectionCount() > 0){
			for (HomeUnit unit : new ArrayList<>( unitOps.selectedUnits() )){
				if (unit instanceof RaidUnit) ((RaidUnit)unit).commandFocus( enemy );
			}
			return;
		}

		HomeMine.Ore ore = mine.oreAt( cx, cy );
		if (ore != null && ore.remaining > 0){
			assignOre( ore );
			return;
		}

		if (unitOps.selectionCount() > 0){
			unitOps.issueMove( wx, wy );
			return;
		}

		RaidBuilding tappedBuilding = combat.buildingAt( cx, cy );
		if (tappedBuilding != null && buildingStates.containsKey( tappedBuilding )){
			openBuildingAction( tappedBuilding );
		}
	}

	private void assignOre( HomeMine.Ore ore ){
		if (!mine.explored( ore.cell )){
			toast( msg( "mine_ore_hidden" ) );
			return;
		}
		HomeMine.MineBuilding target = null;
		for (HomeMine.MineBuilding building : mine.buildings()){
			if (building.data.type == HomeBuilding.Type.MINE && building.data.operational()
					&& building.assignedOre() < 0){
				target = building;
				break;
			}
		}
		if (target == null){
			toast( msg( "mine_no_mine_building" ) );
			return;
		}
		if (mine.assign( target, ore, System.currentTimeMillis() )){
			toast( msg( "mine_assign_ok", msg( "ore_" + ore.type.resource ) ) );
			refreshHud();
		}
	}

	private void openBuildMenu(){
		if (modal || leaving || buildPanel != null) return;
		if (relocating) cancelRelocate( false );
		modal = true;
		buildPanel = new MineBuildPanel();
		add( buildPanel );
	}

	private void startRelocate( RaidBuilding initial ){
		if (modal || leaving) return;
		armedBuild = null;
		relocating = true;
		relocateTarget = null;
		clearRelocateHighlight();
		if (initial != null && buildingStates.containsKey( initial )){
			selectRelocateBuilding( initial );
		} else {
			refreshHint();
			toast( msg( "mine_move_select" ) );
		}
	}

	private void selectRelocateBuilding( RaidBuilding rb ){
		if (rb == null || rb.data == null || !buildingStates.containsKey( rb )) return;
		relocateTarget = rb;
		clearRelocateHighlight();
		relocateHighlight = new ColorBlock( rb.data.w * TILE, rb.data.h * TILE, 0x66FFD24A );
		relocateHighlight.x = rb.data.x * TILE;
		relocateHighlight.y = rb.data.y * TILE;
		if (fxLayer != null) fxLayer.add( relocateHighlight );
		refreshHint();
		toast( msg( "mine_move_target_hint", mineBuildingName( rb.data.type ), rb.data.w, rb.data.h ) );
	}

	private void cancelRelocate( boolean showToast ){
		relocating = false;
		relocateTarget = null;
		clearRelocateHighlight();
		refreshHint();
		if (showToast) toast( msg( "mine_move_cancelled" ) );
	}

	private void clearRelocateHighlight(){
		if (relocateHighlight != null){
			relocateHighlight.killAndErase();
			relocateHighlight.destroy();
			relocateHighlight = null;
		}
	}

	private void openBuildingAction( final RaidBuilding rb ){
		if (modal || leaving || rb == null || rb.data == null) return;
		modal = true;
		String name = mineBuildingName( rb.data.type );
		add( new WndOptions( name, msg( "mine_move_prompt", name ),
				msg( "mine_move_action" ), msg( "mine_cancel" ) ){
			@Override
			public void hide(){
				super.hide();
				modal = false;
			}

			@Override
			protected void onSelect( int index ){
				if (index == 0){
					modal = false;
					startRelocate( rb );
				}
			}
		} );
	}

	private void tryRelocate( int cx, int cy ){
		if (relocateTarget == null || relocateTarget.data == null || relocateTarget.destroyed){
			cancelRelocate( false );
			return;
		}
		HomeMine.MineBuilding state = buildingStates.get( relocateTarget );
		if (state == null){
			cancelRelocate( false );
			return;
		}
		HomeBuilding data = state.data;
		int tx = cx - data.w / 2;
		int ty = cy - data.h / 2;
		HomeMine.Placement check = mine.relocateCheck( state, tx, ty );
		if (check != HomeMine.Placement.OK && (data.w > 1 || data.h > 1)){
			HomeMine.Placement alt = mine.relocateCheck( state, cx, cy );
			if (alt == HomeMine.Placement.OK){
				tx = cx;
				ty = cy;
				check = alt;
			}
		}
		if (check == HomeMine.Placement.OK){
			int oldX = data.x, oldY = data.y;
			if (mine.relocate( state, tx, ty ) == HomeMine.Placement.OK){
				combat.relocateMineBuilding( relocateTarget, oldX, oldY );
				MineConstructionFx oldFx = constructionFx.remove( relocateTarget );
				if (oldFx != null) oldFx.dispose();
				if (state.data.construction != null) addConstructionFx( relocateTarget, state );
				String name = mineBuildingName( data.type );
				cancelRelocate( false );
				toast( msg( "mine_move_done", name ) );
				refreshHud();
				HomeData.saveNow();
			}
		} else if (check == HomeMine.Placement.OUT_OF_RANGE){
			toast( msg( "mine_move_range" ) );
		} else {
			toast( msg( "mine_move_blocked" ) );
		}
	}

	private void closeBuildPanel(){
		if (buildPanel != null){
			buildPanel.remove();
			buildPanel.destroy();
			buildPanel = null;
		}
		modal = false;
	}

	private void openStorage(){
		if (modal || leaving || storagePanel != null) return;
		modal = true;
		storagePanel = new MineStoragePanel();
		add( storagePanel );
	}

	private void closeStoragePanel(){
		if (storagePanel != null){
			storagePanel.remove();
			storagePanel.destroy();
			storagePanel = null;
		}
		modal = false;
	}

	private void selectBuildType( HomeBuilding.Type type ){
		if (type == null) return;
		int[] cost = HomeData.buildCost( type );
		if (!mine.canAffordConstruction( cost )){
			toast( msg( "mine_build_no_res" ) );
			return;
		}
		armedBuild = type;
		closeBuildPanel();
		refreshHint();
		toast( msg( "mine_place_hint", mineBuildingName( type ), type.w(), type.h() ) );
	}

	private void tryBuild( int cx, int cy ){
		HomeMine.Placement placement = mine.build( armedBuild, cx, cy, System.currentTimeMillis() );
		if (placement == HomeMine.Placement.OK){
			List<HomeMine.MineBuilding> list = mine.buildings();
			HomeMine.MineBuilding state = list.get( list.size() - 1 );
			RaidBuilding rb = combat.addMineBuilding( state );
			buildingStates.put( rb, state );
			addConstructionFx( rb, state );
			toast( msg( "mine_build_ok", mineBuildingName( armedBuild ) ) );
			refreshHud();
			HomeData.saveNow();
		} else if (placement == HomeMine.Placement.NO_RESOURCES){
			toast( msg( "mine_build_no_res" ) );
		} else if (placement == HomeMine.Placement.OUT_OF_RANGE){
			toast( msg( "mine_build_range" ) );
		} else if (placement == HomeMine.Placement.LIMIT_REACHED){
			toast( msg( "mine_build_limit" ) );
		} else {
			toast( msg( "mine_build_blocked" ) );
		}
	}

	private void confirmExit(){
		if (modal || leaving) return;
		modal = true;
		add( new WndOptions( msg( "mine_exit" ), msg( "mine_exit_confirm" ),
				msg( "mine_exit" ), msg( "mine_cancel" ) ){
			@Override
			public void hide(){
				super.hide();
				modal = false;
			}

			@Override
			protected void onSelect( int index ){
				if (index == 0) leave();
			}
		} );
	}

	private void showDefeat(){
		if (defeatShown || leaving) return;
		defeatShown = true;
		if (buildPanel != null) closeBuildPanel();
		if (storagePanel != null) closeStoragePanel();
		modal = true;
		syncState( false );
		mine.returnHome();
		HomeData.saveNow();
		add( new WndOptions( msg( "mine_defeat_title" ), msg( "mine_defeat_body" ),
				msg( "mine_back" ), msg( "mine_back" ) ){
			@Override
			protected void onSelect( int index ){
				leaveNow();
			}
		} );
	}

	private void leave(){
		if (leaving) return;
		leaving = true;
		if (buildPanel != null) closeBuildPanel();
		if (storagePanel != null) closeStoragePanel();
		syncState( false );
		HomeData.settleMineTransport( System.currentTimeMillis() );
		mine.collectCarriedAtStairs();
		mine.leaveExpedition();
		if (mine.explorers().isEmpty()) mine.returnHome();
		HomeData.saveNow();
		ShatteredPixelDungeon.switchScene( HomeScene.class );
	}

	private void leaveNow(){
		if (leaving) return;
		leaving = true;
		ShatteredPixelDungeon.switchScene( HomeScene.class );
	}

	//*************************** 每帧 ***************************

	@Override
	public void update(){
		super.update();
		if (hud == null || leaving) return;

		float dt = Game.elapsed;
		if (combat != null) combat.update( dt );

		haulTimer -= dt;
		if (haulTimer <= 0f){
			haulTimer = 0.15f;
			HomeData.settleMineTransport( System.currentTimeMillis() );
			updateHauling();
		}

		fogTimer -= dt;
		if (fogTimer <= 0f){
			fogTimer = 0.12f;
			refreshFog();
		}
		syncTimer -= dt;
		if (syncTimer <= 0f){
			syncTimer = 0.5f;
			syncState( false );
			checkDefeat();
		}
		hudTimer -= dt;
		if (hudTimer <= 0f){
			hudTimer = 0.4f;
			refreshHud();
		}
		saveTimer -= dt;
		if (saveTimer <= 0f){
			saveTimer = 20f;
			syncState( true );
		}

		if (toastT > 0f){
			toastT -= dt;
			if (toastT <= 0f && toastLabel != null) toastLabel.visible = false;
		}
	}

	/** 矿洞搬运：踩到楼梯先入库，空手走到食物堆上自动拾取。 */
	private void updateHauling(){
		boolean dropsChanged = false;
		for (Map.Entry<RaidUnit, HomeMine.Explorer> entry : explorerStates.entrySet()){
			RaidUnit unit = entry.getKey();
			if (unit.dead) continue;
			HomeMine.Explorer state = entry.getValue();
			int deposited = mine.depositFood( state, unit.x, unit.y );
			if (deposited > 0){
				toast( msg( "mine_food_deposit", deposited ) );
				refreshHud();
			}
			int picked = mine.pickupFood( state, unit.x, unit.y );
			if (picked > 0){
				toast( msg( "mine_food_pickup", picked ) );
				dropsChanged = true;
			}
		}
		if (dropsChanged) refreshFoodDrops();
	}

	private void syncState( boolean save ){
		if (mine == null) return;

		Iterator<Map.Entry<RaidUnit, HomeMine.Explorer>> explorers = explorerStates.entrySet().iterator();
		while (explorers.hasNext()){
			Map.Entry<RaidUnit, HomeMine.Explorer> entry = explorers.next();
			RaidUnit unit = entry.getKey();
			HomeMine.Explorer state = entry.getValue();
			if (unit.dead){
				mine.dropCarriedFood( state, unit.x, unit.y );
				mine.removeExplorer( state.id );
				explorers.remove();
				continue;
			}
			mine.syncExplorer( state.id, unit.x, unit.y, unit.hp, state.carriedFood );
		}

		for (Map.Entry<RaidUnit, HomeMine.Monster> entry : monsterStates.entrySet()){
			RaidUnit unit = entry.getKey();
			HomeMine.Monster state = entry.getValue();
			mine.syncMonster( state, unit.x, unit.y, unit.dead ? 0f : unit.hp, state.awake );
		}

		Iterator<Map.Entry<RaidBuilding, HomeMine.MineBuilding>> buildings = buildingStates.entrySet().iterator();
		while (buildings.hasNext()){
			Map.Entry<RaidBuilding, HomeMine.MineBuilding> entry = buildings.next();
			HomeMine.MineBuilding state = entry.getValue();
			state.hp = entry.getKey().hp;
			if (entry.getKey().destroyed){
				mine.removeBuilding( state );
				MineConstructionFx fx = constructionFx.remove( entry.getKey() );
				if (fx != null) fx.dispose();
				buildings.remove();
			}
		}

		if (save) HomeData.saveNow();
	}

	private void checkDefeat(){
		if (defeatShown || leaving) return;
		for (RaidUnit unit : explorerViews.values()) if (!unit.dead) return;
		showDefeat();
	}

	//*************************** 场景生命周期 ***************************

	@Override
	public boolean onSceneReset(){
		if (mine != null && !leaving) syncState( true );
		return false;
	}

	@Override
	public boolean onResize(){
		if (leaving) return true;
		if (combat == null) return false;
		if (modal) return true;
		safe = getCommonInsets();
		if (hud != null){
			hud.remove();
			hud.destroy();
		}
		buildHud();
		setupCamera();
		Camera.updateAll();
		return true;
	}

	@Override
	public void onPause(){
		resetGesture();
		if (!leaving && mine != null) syncState( true );
		super.onPause();
	}

	@Override
	public void onBackPressed(){
		if (buildPanel != null){
			closeBuildPanel();
			return;
		}
		if (storagePanel != null){
			closeStoragePanel();
			return;
		}
		if (modal) return;
		if (relocating){
			cancelRelocate( true );
			return;
		}
		if (armedBuild != null){
			armedBuild = null;
			refreshHint();
			return;
		}
		confirmExit();
	}

	@Override
	public void destroy(){
		Game.inputHandler.removeInputProcessor( gesture );
		if (unitOps != null) unitOps.clear();
		super.destroy();
	}

	private HomeData.TroopUnit findTroop( long id ){
		for (HomeData.TroopUnit unit : HomeData.troopUnits()){
			if (unit.id == id) return unit;
		}
		return null;
	}

	private static String msg( String key, Object... args ){
		return Messages.get( MineScene.class, key, args );
	}
}

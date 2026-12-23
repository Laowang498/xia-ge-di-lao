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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.shatteredpixel.shatteredpixeldungeon.effects.ThrowAcoustics;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.NewbieGuide;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PotatoFound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Revealed;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.JacobKern;
import com.shatteredpixel.shatteredpixeldungeon.items.JacobKernTombstone;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.AdvancedAtmosphere;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CheckedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.EmoIcon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Ripple;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.NecromancerRemains;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DimensionalSundial;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel.DeathCaveOverlay;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DiscardedItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonWallsTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.FogOfWar;
import com.shatteredpixel.shatteredpixeldungeon.tiles.GridTileMap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RaisedTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.TerrainFeaturesTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.WallBlockingTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.WallOcclusionTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Banner;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.CharHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.CthulhuBossBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.NewbieGuideArrow;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.LootIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ResumeIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.MobShieldBarIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.ProjectileBarrierIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.SquadHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Tag;
import com.shatteredpixel.shatteredpixeldungeon.ui.FloorMarkIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toast;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEndlessChoice;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGame;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.items.recycling.EquipmentRecycling;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoPlant;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTrap;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Blending;
import com.watabou.input.ControllerHandler;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.NoosaScriptNoLighting;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;

public class GameScene extends PixelScene {

	static GameScene scene;

	private SkinnedBlock water;
	private Group waterBackdrop;
	private AdvancedAtmosphere atmosphere;
	private DungeonTerrainTilemap tiles;
	private GridTileMap visualGrid;
	private WallOcclusionTilemap occlusion;
	private TerrainFeaturesTilemap terrainFeatures;
	private RaisedTerrainTilemap raisedTerrain;
	private DungeonWallsTilemap walls;
	private WallBlockingTilemap wallBlocking;
	private FogOfWar fog;
	private HeroSprite hero;

	private MenuPane menu;
	private StatusPane status;

	//空闲导出日志按钮：10 秒内没有任何点击/按键才显示（见 create / update）
	private static final long IDLE_EXPORT_MS = 10000L;
	private long lastActivityMs = System.currentTimeMillis();
	private StyledButton exportLogBtn;
	private Signal.Listener<PointerEvent> activityPointerListener;
	private Signal.Listener<KeyEvent> activityKeyListener;
	//2026-11-11 手机点击"导出日志"无反应根因：点击按钮的 DOWN 会先刷新 lastActivityMs，
	//下一个 update() 帧就把按钮 visible/active 置 false（Button.update 还会同步 hotArea.active
	//= visible），UP 事件到达时 PointerArea.isActive() 已为 false 被直接丢弃，onClick 永远不触发。
	//按下中标志：DOWN→UP 期间强制保持按钮可见，抬起后 onClick 才能正常执行。
	private boolean exportPressInFlight;

	//通用卡死看门狗（2026-11-09）：按真实时间累计"英雄不可操作且没有合法动画/演出"的时长。
	//与 Actor 心跳互补：心跳可能被别的 actor/VFX 持续刷新，而英雄本身永远拿不回 ready。
	private long heroStuckMs = 0L;
	private long lastWatchdogMs = 0L;
	private long heroParkSinceMs = 0L;

	private BossHealthBar boss;
	private com.shatteredpixel.shatteredpixeldungeon.ui.BossIntroBanner bossIntro;

	public static boolean canStartBossIntro() {
		return scene != null && uiCamera != null && !Game.switchingScene();
	}

	private void closeBossIntro() {
		if (bossIntro != null) { bossIntro.end(); bossIntro = null; }
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.cancel();
	}

	private boolean updateBossIntro() {
		if (bossIntro != null && bossIntro.ended()) bossIntro = null;
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.Ticket entry = com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.ticket();
		if (entry == null) return false;
		if (bossIntro == null && !Actor.isExecutingAction()) {
			try {
				if (cellSelector != null) cellSelector.resetKeyHold();
				bossIntro = new com.shatteredpixel.shatteredpixeldungeon.ui.BossIntroBanner(entry);
				addToFront(bossIntro);
			} catch (RuntimeException failure) {
				com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.finish(entry);
				ShatteredPixelDungeon.reportException(failure);
			}
		}
		return com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.blocked();
	}
	private CthulhuBossBar cthulhuBoss;
	private SquadHealthBar squad;

	private GameLog log;

	private static CellSelector cellSelector;

	//新手引导（2026-11-05）：探险者手册指向箭头（点击/拾取/开页后全局永久消失）
	private NewbieGuideArrow newbieGuideArrow;

	private Group terrain;
	private Group customTiles;
	private Group levelVisuals;
	private Group customTerrain;
	private Group levelWallVisuals;
	private Group customWalls;
	private Group ripples;
	private Group traps;
	/** 地面特效层（例如恶魔法师 3×3 魔法阵）：角色之下、陷阱残影之上 */
	private Group floorEffects;
	private Group heaps;
	private Group mobs;
	private Group floorEmitters;
	private Group emitters;
	private Group effects;
	private Group gases;
	private Group spells;
	private Group statuses;
	private Group emoicons;
	private Group overFogEffects;
	private Group checkedCells;
	private Group targetedCells;
	private Group healthIndicators;

	private InventoryPane inventory;
	private static boolean invVisible = true;

	private Toolbar toolbar;
	private Toast prompt;

	private AttackIndicator attack;
	private LootIndicator loot;
	private ActionIndicator action;
	private ResumeIndicator resume;
	private com.shatteredpixel.shatteredpixeldungeon.effects.TimeRewindScreen timeRewindScreen;
	public static void playTimeLordRewind(Char hero,int before,int after) {
		GameScene gs=scene;
		if (gs!=null && gs.timeRewindScreen!=null) gs.timeRewindScreen.play(hero,before,after);
	}
	private com.shatteredpixel.shatteredpixeldungeon.ui.TamedHud tamedHud;

	{
		inGameScene = true;
	}

	@Override
	public void create() {
		
		if (Dungeon.hero == null || Dungeon.level == null){
			ShatteredPixelDungeon.switchNoFade(TitleScene.class);
			return;
		}

		Dungeon.level.playLevelMusic();

		SPDSettings.lastClass(Dungeon.hero.heroClass.ordinal());
		
		super.create();
		Camera.main.zoom( GameMath.gate(minZoom, defaultZoom + SPDSettings.zoom(), maxZoom));
		Camera.main.edgeScroll.set(1);

		//兜底重扫：成就「神王降临」按状态判定，每层进场一次（此时场景已是 GameScene，横幅可正常显示）
		Badges.recheckGodkingSword();

		switch (SPDSettings.cameraFollow()) {
			case 4: default:    Camera.main.setFollowDeadzone(0);      break;
			case 3:             Camera.main.setFollowDeadzone(0.2f);   break;
			case 2:             Camera.main.setFollowDeadzone(0.5f);   break;
			case 1:             Camera.main.setFollowDeadzone(0.9f);   break;
		}

		RectF insets = getCommonInsets();
		//we want to check if large is the same as blocking here
		float largeInsetTop = Game.platform.getSafeInsets(PlatformSupport.INSET_LRG).scale(1f/defaultZoom).top;

		scene = this;

		terrain = new Group();
		add( terrain );

		water = new SkinnedBlock(
			Dungeon.level.width() * DungeonTilemap.SIZE,
			Dungeon.level.height() * DungeonTilemap.SIZE,
			Dungeon.level.waterTex() ){

			@Override
			protected NoosaScript script() {
				return NoosaScriptNoLighting.get();
			}

			@Override
			public void draw() {
				//water has no alpha component, this improves performance
				Blending.disable();
				super.draw();
				Blending.enable();
			}
		};
		water.autoAdjust = true;
		terrain.add( water );

		waterBackdrop = new Group();
		terrain.add( waterBackdrop );

		ripples = new Group();
		terrain.add( ripples );

		DungeonTileSheet.setupVariance(Dungeon.level.map.length, Dungeon.seedCurDepth());
		
		tiles = new DungeonTerrainTilemap();
		terrain.add( tiles );
		atmosphere = AdvancedAtmosphere.create(Dungeon.level);
		if (atmosphere != null) terrain.add(atmosphere);
		add( MapAmbience.dungeon(Dungeon.level) );
		if (!com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active()) {
			add(new ThrowAcoustics(Dungeon.level));
		}

		customTiles = new Group();
		terrain.add(customTiles);

		visualGrid = new GridTileMap();
		terrain.add( visualGrid );

		occlusion = new WallOcclusionTilemap();
		terrain.add( occlusion );

		terrainFeatures = new TerrainFeaturesTilemap(Dungeon.level.plants, Dungeon.level.traps);
		terrain.add(terrainFeatures);

		customTerrain = new Group();
		terrain.add(customTerrain);

		levelVisuals = Dungeon.level.addVisuals();
		add(levelVisuals);

		floorEmitters = new Group();
		add(floorEmitters);

		heaps = new Group();
		add( heaps );
		
		for ( Heap heap : Dungeon.level.heaps.valueList() ) {
			addHeapSprite( heap );
		}

		//玩家自埋陷阱的半透明残影（观察者模式）：地面之上、角色之下，和引擎画陷阱的位置一致
		traps = new Group();
		add( traps );

		//地面特效层：魔法阵等需要压在角色脚下的效果
		floorEffects = new Group();
		add( floorEffects );

		emitters = new Group();
		effects = new Group();
		healthIndicators = new Group();
		emoicons = new Group();
		overFogEffects = new Group();
		
		mobs = new Group();
		add( mobs );

		hero = new HeroSprite();
		hero.place( Dungeon.hero.pos );
		hero.updateArmor();
		mobs.add( hero );
		LegendArmorSound.prepare(Dungeon.hero);
		
		for (Mob mob : Dungeon.level.mobs) {
			addMobSprite( mob );
		}

		//拟态怪：在非 GameScene（炼金界面等）登记的“待显型”在此补生成实体（2026-10-15）
		com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner.flushPendingReveals();

		//时间之钟：镜像分身装饰（非实体、不可被选取；随场景重建重挂）
		com.shatteredpixel.shatteredpixeldungeon.items.TimeClock.refreshMirrorVisual();
		
		raisedTerrain = new RaisedTerrainTilemap();
		add( raisedTerrain );

		walls = new DungeonWallsTilemap();
		add(walls);

		customWalls = new Group();
		add(customWalls);

		levelWallVisuals = Dungeon.level.addWallVisuals();
		add( levelWallVisuals );

		wallBlocking = new WallBlockingTilemap();
		add (wallBlocking);

		add( emitters );
		add( effects );

		gases = new Group();
		add( gases );

		for (Blob blob : Dungeon.level.blobs.values()) {
			blob.emitter = null;
			addBlobSprite( blob );
		}


		fog = new FogOfWar( Dungeon.level.width(), Dungeon.level.height() );
		add( fog );

		spells = new Group();
		add( spells );

		add(overFogEffects);

		checkedCells = new Group();
		add(checkedCells);

		targetedCells = new Group();
		add(targetedCells);
		for (TargetedCell cell : TargetedCell.cells.valueList()){
			cell.reset(cell.pos, cell.time);
			targetedCells.add(cell);
		}

		//set these up later so that they can influence previous tilemaps if needed
		for( CustomTilemap visual : Dungeon.level.customTiles){
			addCustomTile(visual);
		}

		for( CustomTilemap visual : Dungeon.level.customTerrain){
			addCustomTerrain(visual);
		}

		for( CustomTilemap visual : Dungeon.level.customWalls){
			addCustomWall(visual);
		}
		
		statuses = new Group();
		add( statuses );
		
		add( healthIndicators );
		//always appears ontop of other health indicators
		add( new TargetHealthIndicator() );
		//暗星挑战：必须击杀才能下楼的初始怪头顶红色倒三角（事件房内的怪不挡下楼，不标记）
		add( new FloorMarkIndicator() );
		//弹射物屏障的独立实体血条（灰白边框蓝填充，绘制在英雄头顶略高处）
		add( new ProjectileBarrierIndicator() );
		add( new com.shatteredpixel.shatteredpixeldungeon.ui.GasShieldIndicator() );
		//变怪物挑战：鼠守卫盾牌生命条（参照弹射物屏障条实现；双条并存时垂直错开≥8px）
		add( new MobShieldBarIndicator() );
		
		add( emoicons );
		
		add( cellSelector = new CellSelector( tiles ) );

		if (ChessEventLevel.active() && com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()) {
			// 世界坐标，绘制在迷雾和战场标记上方、游戏界面下方。
			add(new com.shatteredpixel.shatteredpixeldungeon.ui.ChessDamageBoard());
		}

		timeRewindScreen = new com.shatteredpixel.shatteredpixeldungeon.effects.TimeRewindScreen(this, uiCamera);
		add(timeRewindScreen);

		int uiSize = SPDSettings.interfaceSize();

		//display cutouts can obstruct various UI elements, so we need to adjust for that sometimes
		float heroPaneExtraWidth = insets.left;
		float menuBarMaxLeft = uiCamera.width-insets.right-MenuPane.WIDTH;
		int hpBarMaxWidth = 50; //default max width
		float[] buffBarRowLimits = new float[9];
		float[] buffBarRowAdjusts = new float[9];

		if (largeInsetTop == 0 && insets.top > 0){
				//smaller non-notch cutouts are of varying size and may obstruct various UI elements
				// some are small hole punches, some are huge dynamic islands
				RectF cutout = Game.platform.getDisplayCutout().scale(1f / defaultZoom);
				//if the cutout is positioned to obstruct the hero portrait in the status pane
				if (cutout.top < 30
						&& cutout.left < 20
						&& cutout.right > 12) {
					heroPaneExtraWidth = Math.max(heroPaneExtraWidth, cutout.right-12);
					//make sure we have space to actually move it though
					heroPaneExtraWidth = Math.min(heroPaneExtraWidth, uiCamera.width - PixelScene.MIN_WIDTH_P);
				}
				//if the cutout is positioned to obstruct the menu bar
				else if (cutout.top < 20
						&& cutout.left < menuBarMaxLeft + MenuPane.WIDTH
						&& cutout.right > menuBarMaxLeft) {
					menuBarMaxLeft = Math.min(menuBarMaxLeft, cutout.left - MenuPane.WIDTH);
					//make sure we have space to actually move it though
					menuBarMaxLeft = Math.max(menuBarMaxLeft, PixelScene.MIN_WIDTH_P-MenuPane.WIDTH);
				}
				//if the cutout is positioned to obstruct the HP bar
				else if (cutout.left < 78
						&& cutout.top < 4
						&& cutout.right > 32) {
					//subtract starting position, but add a bit back due to end of bar
					hpBarMaxWidth = Math.round(cutout.left - 32 + 4);
					hpBarMaxWidth = Math.max(hpBarMaxWidth, 21); //cannot go below 21 (30 effective)
				}
				//if the cutout is positioned to obstruct the buff bar
				if (cutout.left < 84
						&& cutout.top < 10
						&& cutout.right > 32
						&& cutout.bottom > 11) {
					int i = 1;
					int rowTop = 11;
					//in most cases this just obstructs one row, but dynamic island can block more =S
					while (cutout.bottom > rowTop){
						if (i == 1 || cutout.bottom > rowTop+2 ) { //always shorten first row
							//subtract starting position, add a bit back to allow slight overlap
							buffBarRowLimits[i] = cutout.left - 32 + 3;
						} else {
							//if row is only slightly cut off, lower it instead of limiting width
							buffBarRowAdjusts[i] = cutout.bottom - rowTop + 1;
							rowTop += buffBarRowAdjusts[i];
						}
						i++;
						rowTop += 8;
					}
				}
		}

		float screentop = largeInsetTop;
		if (screentop == 0 && uiSize == 0){
			screentop--; //on mobile UI, if we render in fullscreen, clip the top 1px;
		}

		menu = new MenuPane();
		menu.camera = uiCamera;
		menu.setPos( menuBarMaxLeft, screentop);
		add(menu);

		//回撤按钮：右上角设置(菜单)按钮正下方，开关见 设置→游戏（SPDSettings.undoButton）
		//惊天大变（观察者防守）：该模式下不挂这个按钮——回撤读写 Actor.suspended，
		//而这个字段在观察者模式下已被 SpectatorMode 接管（手动暂停用），按下去必然出错。
		if (SPDSettings.undoButton() && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.hero != null && Dungeon.hero.isAlive()){
			com.shatteredpixel.shatteredpixeldungeon.ui.UndoButton undo = new com.shatteredpixel.shatteredpixeldungeon.ui.UndoButton();
			undo.camera = uiCamera;
			undo.setPos( menuBarMaxLeft + com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane.WIDTH - undo.width() + 1, screentop + 20 + 1);
			add(undo);
		}

		//导出日志按钮：回撤按钮正下方。玩家原地 10 秒没有任何点击/按键才出现，
		//一旦有操作（含移动）立即隐藏。仅手机端有日志导出回调，桌面端不挂。
		if (com.watabou.utils.DeviceCompat.hasLogExporter()
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
			StyledButton exportLog = new StyledButton(Chrome.Type.GREY_BUTTON, "导出日志", 6){
				@Override
				protected void onPointerDown() {
					//按下期间保护按钮不被 update() 提前隐藏（见 exportPressInFlight 注释）
					exportPressInFlight = true;
				}
				@Override
				protected void onPointerUp() {
					exportPressInFlight = false;
				}
				@Override
				protected void onClick() {
					//2026-11-08 玩家口径（卡死后导出日志拿不到实际内容）：导出前先强制落一份现场
					//（含全线程栈 + 引擎停摆多久），导出的文件一定不是空壳，也直接能看到卡在哪。
					//2026-11-09 玩家口径（普通模式等 10 秒点导出仍然没有文件）：先确保日志句柄
					//真的建立并落盘，再导出；导出结果按真实路径回显，不再只报"成功/失败"。
					boolean sink = com.watabou.utils.DeviceCompat.ensureLogSink();
					com.watabou.utils.DeviceCompat.flushLog();
					com.shatteredpixel.shatteredpixeldungeon.utils.CrashDump.force("manual-export",
							"sink=" + sink
									+ " stall=" + (System.currentTimeMillis() - com.shatteredpixel.shatteredpixeldungeon.actors.Actor.lastActionTime())
									+ "ms processing=" + com.shatteredpixel.shatteredpixeldungeon.actors.Actor.processing()
									+ " suspended=" + com.shatteredpixel.shatteredpixeldungeon.actors.Actor.suspended
									+ " log=" + com.watabou.utils.DeviceCompat.currentLogPath()
									+ " depth=" + Dungeon.depth);
					//2026-11-10 玩家口径：优先弹出系统文件选择器（SAF），由玩家自己选文件夹/文件名，
					//直接导出 .txt；旧 MediaStore 同步导出在部分手机 ROM 上找不到文件，仅作兜底。
					//2026-11-11 玩家口径（手机点击导出"没有任何反应"）：整段 onClick 用 try-catch 包住，
					//任何异常都不允许静默；所有反馈升级为醒目的 GLog.w（黄色警告），防止玩家没看到。
					try {
						if (com.watabou.utils.DeviceCompat.requestLogExport()){
							com.watabou.utils.DeviceCompat.log("Export", "interactive export requested");
							GLog.w("已请求系统保存窗口：请留意屏幕弹出的文件选择器；几秒内没弹出请再点一次导出日志");
						} else {
							String where = com.watabou.utils.DeviceCompat.exportLog();
							//诊断：把导出结果写进日志本身，下次玩家反馈"没有文件"时能直接看到卡在哪一级
							com.watabou.utils.DeviceCompat.log("Export",
									"manual export → " + (where == null || where.isEmpty()
											? "FAILED log=" + com.watabou.utils.DeviceCompat.currentLogPath()
											: where));
							if (where != null && !where.isEmpty()){
								GLog.w("日志已导出：" + where);
							} else {
								GLog.w("导出失败：诊断信息已复制到剪贴板，可在任意输入框粘贴发给开发者。日志实际在："
										+ com.watabou.utils.DeviceCompat.currentLogPath());
							}
						}
					} catch (Throwable t){
						com.watabou.utils.DeviceCompat.log("Export", "onClick crashed: " + t);
						GLog.w("导出按钮内部出错：" + t);
					}
					visible = active = false;
					lastActivityMs = System.currentTimeMillis();
				}
			};
			exportLog.camera = uiCamera;
			exportLog.setSize( Math.max( 40, exportLog.reqWidth() ), 14 );
			exportLog.setPos( menuBarMaxLeft + com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane.WIDTH - exportLog.width() + 1,
					screentop + 20 + 1 + 16 + 1 );
			exportLog.visible = exportLog.active = false;
			add(exportLog);
			exportLogBtn = exportLog;
		}

		//空闲计时：任何点击/按键都算“有操作”
		lastActivityMs = System.currentTimeMillis();
		if (activityPointerListener == null){
			activityPointerListener = new Signal.Listener<PointerEvent>(){
				@Override
				public boolean onSignal( PointerEvent event ) {
					//拖动/按住移动时引擎派发 null（见 TalentQuickButton.dragListener），必须跳过
					if (event != null && event.type == PointerEvent.Type.DOWN) lastActivityMs = System.currentTimeMillis();
					return false;
				}
			};
			PointerEvent.addPointerListener( activityPointerListener );
		}
		if (activityKeyListener == null){
			activityKeyListener = new Signal.Listener<KeyEvent>(){
				@Override
				public boolean onSignal( KeyEvent event ) {
					if (event.pressed) lastActivityMs = System.currentTimeMillis();
					return false;
				}
			};
			KeyEvent.addKeyListener( activityKeyListener );
		}

		//诊断：进 GameScene 时模式开关到底是不是开的。HUD 不显示、下一回合没反应，
		//先看这一行；如果 active=false，问题在入口没传进来，而不是 HUD 本身。
		com.watabou.utils.DeviceCompat.log("Spectator", "GameScene.create "
				+ com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugState()
				+ " curSlot=" + GamesInProgress.curSlot);


		//惊天大变（观察者防守）：右上角控制条（暂停/继续游戏、下一回合）。非该模式不挂，正常游玩零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
			com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorControls controls =
					new com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorControls();
			controls.camera = uiCamera;
			controls.setPos( menuBarMaxLeft + MenuPane.WIDTH - 52, screentop + 39 );
			add(controls);

			//左上角能量条：紧贴状态栏下沿，正常模式的位置是空的
			com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorEnergy energy =
					new com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorEnergy();
			energy.camera = uiCamera;
			energy.setPos( insets.left + 2, screentop + 40 );
			add(energy);

			//驻守标记驱动器：本组件不画东西，只借 update() 每帧 reconcile 头顶/地面白三角。
			com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorGarrisonOverlay garrison =
					new com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorGarrisonOverlay();
			garrison.camera = uiCamera;
			garrison.setPos( 0, 0 );
			add(garrison);

			//卡死现场面板：贴在能量条正下方，平时隐藏；世界被焊死时把四个闸门值直接写在屏幕上，
			//截一张图就能定罪，不用去捞 logcat。
			//注：能量条本体 40~48 + 受伤蓄能子条 48~52，所以这里从 50 下移到 56 避开子条。
			spectStall = new com.watabou.noosa.BitmapText(PixelScene.pixelFont);
			spectStall.camera = uiCamera;
			spectStall.hardlight(0xFF6666);
			spectStall.scale.set(0.5f);
			spectStall.x = insets.left + 2;
			spectStall.y = screentop + 56;
			spectStall.visible = false;
			add(spectStall);
		}

		float extraRight = uiCamera.width - (menuBarMaxLeft + MenuPane.WIDTH);
		if (extraRight > 0){
			SkinnedBlock bar = new SkinnedBlock(extraRight, 20, TextureCache.createSolid(0x88000000));
			bar.x = uiCamera.width - extraRight;
			bar.camera = uiCamera;
			add(bar);

			PointerArea blocker = new PointerArea(uiCamera.width - extraRight, 0, extraRight, 20);
			blocker.camera = uiCamera;
			add(blocker);
		}

		status = new StatusPane( SPDSettings.interfaceSize() > 0 );
		status.camera = uiCamera;
		StatusPane.heroPaneExtraWidth = heroPaneExtraWidth;
		StatusPane.hpBarMaxWidth = hpBarMaxWidth;
		StatusPane.buffBarRowMaxWidths = buffBarRowLimits;
		StatusPane.buffBarRowAdjusts = buffBarRowAdjusts;
		status.setRect(insets.left, uiSize > 0 ? uiCamera.height-39-insets.bottom : screentop, uiCamera.width - insets.left - insets.right, 0 );
		add(status);

		if (uiSize < 2 && largeInsetTop != 0) {
			SkinnedBlock bar = new SkinnedBlock(uiCamera.width, largeInsetTop, TextureCache.createSolid(0x88000000));
			bar.camera = uiCamera;
			add(bar);

			PointerArea blocker = new PointerArea(0, 0, uiCamera.width, largeInsetTop);
			blocker.camera = uiCamera;
			add(blocker);
		}

		boss = new BossHealthBar();
		boss.camera = uiCamera;
		boss.setPos( (uiCamera.width - boss.width())/2, screentop + (landscape() ? 7 : 26));
		if (buffBarRowLimits[2] != 0){
			//if we potentially have a 3rd buff bar row, lower by 7px
			boss.setPos(boss.left(), boss.top() + 7);
		} else if (buffBarRowAdjusts[2] != 0){
			//
			boss.setPos(boss.left(), boss.top() + buffBarRowAdjusts[2]);
		}
		add(boss);

		//克苏鲁专属BOSS血条（仅对战克苏鲁时显示，原版血条由BossHealthBar自行隐藏）
		//2026-11-05 位置修复：贴图顶部 13px 是骷髅装饰、金框本体从源图 y=13 开始，
		//此前整体钉在原版血条区起点，金框被骷髅垫到顶部 UI 块之外压住提示/日志区（竖屏）。
		//竖屏下整体上移 13*barScale，使金框正好落在原版 BOSS 血条显示区（screentop+26 起）内。
		cthulhuBoss = new CthulhuBossBar();
		cthulhuBoss.camera = uiCamera;
		//2026-11-15：兜底不允许顶到屏幕外（竖屏倍率较小时上移量会超过起点，骷髅被裁掉）
		float cthulhuY = screentop + (landscape() ? 7 : 26) - (landscape() ? 0 : 13 * cthulhuBoss.barScale());
		if (cthulhuY < screentop) cthulhuY = screentop;
		cthulhuBoss.setPos( (uiCamera.width - cthulhuBoss.width())/2, cthulhuY);
		add(cthulhuBoss);

		//天狗剧情：正义小队合计血条（挂在BOSS血条下方，由场上小队单位存在性驱动显示）
		squad = new SquadHealthBar();
		squad.camera = uiCamera;
		squad.setPos( (uiCamera.width - squad.width())/2, boss.top() + boss.height() + 2);
		add(squad);

		resume = new ResumeIndicator();
		resume.camera = uiCamera;
		add( resume );

		action = new ActionIndicator();
		action.camera = uiCamera;
		add( action );

		//宝可梦模式 HUD（仅该模式可见）：左上角宠物血量 + 队伍入口
		tamedHud = new com.shatteredpixel.shatteredpixeldungeon.ui.TamedHud();
		tamedHud.camera = uiCamera;
		tamedHud.setPos( insets.left + 2, (uiSize > 0) ? screentop + 2 : screentop + 41 );
		add( tamedHud );

		//宝可梦模式·宠物主动技能键：由 Toolbar 统一创建并排进「背包按钮上方」的竖排，
		//与天赋主动技使用同一套位置/长按拖动逻辑（不再在这里按屏幕比例硬放）。
		bringToFront( tamedHud );

		loot = new LootIndicator();
		loot.camera = uiCamera;
		add( loot );

		attack = new AttackIndicator();
		attack.camera = uiCamera;
		add( attack );

		log = new GameLog();
		log.camera = uiCamera;
		log.newLine();
		add( log );

		if (uiSize > 0){
			bringToFront(status);
		}

		toolbar = new Toolbar();
		toolbar.camera = uiCamera;
		add( toolbar );

		if (uiSize == 2) {
			inventory = new InventoryPane();
			inventory.camera = uiCamera;
			inventory.setPos(uiCamera.width - inventory.width() - insets.right, uiCamera.height - inventory.height() - insets.bottom);
			add(inventory);

			//惊天大变（观察者防守）：这个面板整块就是英雄的背包+装备，玩家不该看见更不该点。
			//整块隐藏最省事也最彻底（里面的格子/分页按钮全都不再可能被点到）。
			if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
				inventory.visible = inventory.active = false;
			}

			toolbar.setRect( insets.left, uiCamera.height - toolbar.height() - inventory.height() - insets.bottom, uiCamera.width - insets.right, toolbar.height() );
		} else {
			toolbar.setRect( insets.left, uiCamera.height - toolbar.height() - insets.bottom, uiCamera.width - insets.right, toolbar.height() );
		}

		if (insets.bottom > 0){
			SkinnedBlock bar = new SkinnedBlock(uiCamera.width, insets.bottom, TextureCache.createSolid(0x88000000));
			bar.camera = uiCamera;
			bar.y = uiCamera.height - insets.bottom;
			add(bar);

			PointerArea blocker = new PointerArea(0, uiCamera.height - insets.bottom, uiCamera.width, insets.bottom);
			blocker.camera = uiCamera;
			add(blocker);
		}

		layoutTags();

		//地牢之弈（2026-10-29）：隐藏原版英雄状态栏/快捷栏/背包面板，换成棋盘专用 HUD。
		//总闸未开时整块跳过，正常游玩零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()){
			status.visible = status.active = false;
			toolbar.visible = toolbar.active = false;
			if (inventory != null){
				inventory.visible = inventory.active = false;
			}

			com.shatteredpixel.shatteredpixeldungeon.ui.DungeonChessHud chessHud =
					new com.shatteredpixel.shatteredpixeldungeon.ui.DungeonChessHud();
			chessHud.camera = uiCamera;
			chessHud.setRect(0, 0, uiCamera.width, uiCamera.height);
			add(chessHud);
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.hud = chessHud;
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.onGameSceneCreated();
		}

		//死亡洞窟·地牢对弈（branch 10）：金币/波次/商店入口小 HUD。
		//只在 ChessEventLevel 内挂载，其它关卡零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()){
			com.shatteredpixel.shatteredpixeldungeon.ui.ChessEventHud chessEventHud =
					new com.shatteredpixel.shatteredpixeldungeon.ui.ChessEventHud();
			chessEventHud.camera = uiCamera;
			float chessHudY = uiCamera.height - toolbar.height() - insets.bottom - 88;
			chessEventHud.setRect(insets.left + 2, chessHudY, 160, 84);
			add(chessEventHud);

			//读档/重建场景后为已有的 2/3 星棋子补挂头顶星级标签（商店棋子与战斗中的真实怪通用）
			for (Mob m : Dungeon.level.mobs){
				if (m.chessUnit != null){
					m.chessStar = null;
					m.ensureChessStar();
				}
			}

			//水线“开始游戏/进行中”文字 + 商店格刷新/价格提示 + 读档续战
			new com.shatteredpixel.shatteredpixeldungeon.ui.ChessStartIndicator();
			new com.shatteredpixel.shatteredpixeldungeon.ui.ChessShopIndicator();
			//等级/人口/经验：UI 层顶部居中，避免遮挡棋盘与伤害排行榜
			com.shatteredpixel.shatteredpixeldungeon.ui.ChessPopulationIndicator populationHud =
					new com.shatteredpixel.shatteredpixeldungeon.ui.ChessPopulationIndicator();
			populationHud.camera = uiCamera;
			add(populationHud);
			new com.shatteredpixel.shatteredpixeldungeon.ui.ChessBenchIndicator();
			//场景就绪后重投开场剧情：关卡 create() 阶段的投递会被 switchLevel 的 Actor.init 清空，
			//不在这里补投的话 phase 永远停在 STORY（楼梯锁死、商店不开）。
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.onGameSceneCreated();
			//场景就绪后再补齐商店展示怪（读档时 onLevelRestored 还不能 add 实体）；
			//战斗阶段不补（2026-11-24 修切屏：战斗中途切屏重建会把已清空的商店怪刷回战斗场内）
			if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
					!= com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE) {
				com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.ensureShopDisplays();
			}
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattleRunner.ensureRunning();
		}

		//水晶矿洞：读档/重建场景后修复剧情中断、重绑 Boss 死亡回调与血条
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel){
			((com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel) Dungeon.level)
					.recoverAfterRestore();
		}

		//2026-10-25 魅力「榨干」：场景重建时重挂黑幕；读档残留仪式标记则中止
		//（DrainRitual 内部会按 active 状态调用 BlackoutOverlay.attachIfNeeded，此处不要重复挂）
		com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.onGameSceneCreated( this );

		//剑仙「悟性」：补弹上次升级没弹出来的加点（旧版弹窗在本帧栈里创建，失败就永久丢失）
		com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.reofferPendingInsights();

		switch (InterlevelScene.mode) {
			case RESURRECT:
				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				ScrollOfTeleportation.appearVFX( Dungeon.hero );
				SpellSprite.show(Dungeon.hero, SpellSprite.ANKH);
				new Flare( 5, 16 ).color( 0xFFFF00, true ).show( hero, 4f ) ;
				break;
			case RETURN:
				if (Dungeon.level.pit[Dungeon.hero.pos] && !Dungeon.hero.flying){
					//delay this so falling into the chasm processes properly
					ShatteredPixelDungeon.runOnRenderThread(new Callback() {
						@Override
						public void call() {
							LegendArmorSound.returned(Dungeon.hero);
						}
					});
				} else {
					LegendArmorSound.returned(Dungeon.hero);
				}
				break;
			case DESCEND:
			case FALL:
				if (Dungeon.hero.isAlive()) {
					Badges.validateNoKilling();
				}
				break;
			case CONTINUE:
			case ASCEND:
			case RESET:
			case NONE:
				//这些模式无需额外的入场传送视效
				break;
		}

		ArrayList<Item> dropped = Dungeon.droppedItems.get( Dungeon.depth );
		if (dropped != null) {
			for (Item item : dropped) {
				int pos = Dungeon.level.randomRespawnCell( null );
				if (pos == -1) pos = Dungeon.level.entrance();
				if (item instanceof Potion) {
					((Potion) item).shatter(pos);
				} else if (item instanceof Plant.Seed && !Dungeon.isChallenged(Challenges.NO_HERBALISM)) {
					Dungeon.level.plant((Plant.Seed) item, pos);
				} else if (item instanceof Honeypot) {
					Dungeon.level.drop(((Honeypot) item).shatter(null, pos), pos);
				} else {
					Dungeon.level.drop(item, pos);
				}
			}
			Dungeon.droppedItems.remove( Dungeon.depth );
		}

		// 退甲演出可能被重建场景中断。角色、地图和精灵均就绪后，在首次行动前收尾。
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.resumePendingMechaExit(Dungeon.hero);
		Dungeon.hero.next();

		switch (InterlevelScene.mode){
			case FALL: case DESCEND: case CONTINUE:
				Camera.main.snapTo(hero.center().x, hero.center().y - DungeonTilemap.SIZE * (defaultZoom/Camera.main.zoom));
				break;
			case ASCEND:
				Camera.main.snapTo(hero.center().x, hero.center().y + DungeonTilemap.SIZE * (defaultZoom/Camera.main.zoom));
				break;
			default:
				Camera.main.snapTo(hero.center().x, hero.center().y);
		}
		Camera.main.panTo(hero.center(), 2.5f);

		//地牢之弈（2026-10-29）：镜头固定在整个 11×11 地图（9×9 棋盘落在正中），
		//不跟随英雄、也不做入场平移。总闸未开时这一行不会执行。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()) {
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.setupCamera();
		}

		//地牢对弈支线（2026-11-24）：13×16 的整块对弈棋盘一次入镜，避免下方新增的 4 排看不见。
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()) {
			com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.setupCamera();
		}

		//记录"本帧是否为进层/读档抵达"（进层块内部会把 mode 置 NONE；若按置后值判断，
		//下方"场景重建补检"会在同一次 create() 里把进层块刚弹过的窗口再弹一遍 → 同帧重复弹窗、窗口叠加残留）
		boolean arrivedViaInterlevel = InterlevelScene.mode != InterlevelScene.Mode.NONE;

		//传说天赋切屏修复（SPDSettings.legendSwitchFix，默认开启）：
		//场景重建/读档后先按快照原样恢复切屏前正在选择的那一窗（含福星 2500 层额外选择——
		//它没有下方的补弹逻辑，旧版切屏后直接消失），不再重新随机。必须放在进层块与补检之前：
		//下面所有补弹分支都以 WndChooseTalent.anyLegendWindowShown() 为闸门，恢复后不会叠窗。
		WndChooseTalent.restorePendingOffer();

		if (arrivedViaInterlevel) {
			//战火世界支线副本：走进支线入口（主线第19层的残骸楼梯）时，屏幕中央提示"战火世界*支线"
			boolean warSide = Dungeon.branch >= com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel.BRANCH
					&& Dungeon.branch <= com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel.BOSS_BRANCH;
			if (warSide && Dungeon.branch == com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel.BRANCH
					&& InterlevelScene.mode == InterlevelScene.Mode.DESCEND) {
				addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.WarSideEntryBanner( uiCamera.width, uiCamera.height ) );
			}

			//「首次下到更深的楼层」提示：不能用 Statistics.deepestFloor 判定，
			//无尽模式为排行榜保留了旧循环的 26/31，循环后本条件永远不成立（下楼提示/生成器警告都不显示）。
			//统一按 Dungeon.deepestFloorReached 判定，与下方 newFloorDescend 同一口径。
			//2026-11-16：无尽循环（ENDLESS_LOOP）也是一次真正的进层，循环后第 1 层同样应显示到达提示。
			if (Dungeon.depth > Dungeon.deepestFloorReached
					&& (InterlevelScene.mode == InterlevelScene.Mode.DESCEND
							|| InterlevelScene.mode == InterlevelScene.Mode.FALL
							|| InterlevelScene.mode == InterlevelScene.Mode.ENDLESS_LOOP)) {
				GLog.h(Messages.get(this, warSide ? "descend_war_side" : "descend"), Dungeon.depth);
				Sample.INSTANCE.play(Assets.Sounds.DESCEND);
				
				for (Char ch : Actor.chars()){
					if (ch instanceof DriedRose.GhostHero){
						((DriedRose.GhostHero) ch).sayAppeared();
					}
				}

				int spawnersAbove = Statistics.spawnersAlive;
				if (spawnersAbove > 0 && Dungeon.depth <= 25) {
					for (Mob m : Dungeon.level.mobs) {
						if (m instanceof DemonSpawner && ((DemonSpawner) m).spawnRecorded) {
							spawnersAbove--;
						}
					}

					if (spawnersAbove > 0) {
						GLog.newLine();
						if (Dungeon.bossLevel()) {
							GLog.n(Messages.get(this, "spawner_warn_final"));
						} else {
							GLog.n(Messages.get(this, "spawner_warn"));
						}
					}
				}
				
			} else if (InterlevelScene.mode == InterlevelScene.Mode.RESET) {
				GLog.h(Messages.get(this, "warp"));
			} else if (InterlevelScene.mode == InterlevelScene.Mode.RESURRECT) {
				GLog.h(Messages.get(this, "resurrect"), Dungeon.depth);
			} else {
				GLog.h(Messages.get(this, "return"), Dungeon.depth);
			}

			if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel) {
				((com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel) Dungeon.level).announcePrisonRiot();
			}

			//火鸡派对：本层触发事件时提示一次（随档标记，读档/回层不重复）
			if (Dungeon.level.turkeyParty && !Dungeon.level.turkeyPartyAnnounced){
				GLog.w(Messages.get(this, "turkey_party"));
				Dungeon.level.turkeyPartyAnnounced = true;
			}

			if (Dungeon.hero.hasTalent(Talent.ROGUES_FORESIGHT)
					&& Dungeon.level instanceof RegularLevel && Dungeon.branch == 0){
				int reqSecrets = Dungeon.level.feeling == Level.Feeling.SECRETS ? 2 : 1;
				for (Room r : ((RegularLevel) Dungeon.level).rooms()){
					if (r instanceof SecretRoom) reqSecrets--;
				}

				//75%/100% chance, use level's seed so that we get the same result for the same level
				//offset seed slightly to avoid output patterns
				Random.pushGenerator(Dungeon.seedCurDepth()+1);
					if (reqSecrets <= 0 && Random.Int(4) < 2+Dungeon.hero.pointsInTalent(Talent.ROGUES_FORESIGHT)){
						GLog.p(Messages.get(this, "secret_hint"));
					}
				Random.popGenerator();
			}

			boolean unspentTalents;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
				//变怪物挑战：职业天赋禁用，提示改按"怪物天赋剩余点"判断（天赋页已替换）
				unspentTalents = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.unspentPoints(Dungeon.hero) > 0;
			} else {
				unspentTalents = false;
				for (int i = 1; i <= Dungeon.hero.talents.size(); i++){
					if (Dungeon.hero.talentPointsAvailable(i) > 0){
						unspentTalents = true;
						break;
					}
				}
			}
			if (unspentTalents){
				GLog.newLine();
				GLog.w( Messages.get(Dungeon.hero, "unspent") );
				StatusPane.talentBlink = 10f;
				WndHero.lastIdx = 1;
			}

			switch (Dungeon.level.feeling) {
				case CHASM:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.CHASM_FLOOR);
					break;
				case WATER:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.WATER_FLOOR);
					break;
				case GRASS:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.GRASS_FLOOR);
					break;
				case DARK:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.DARK_FLOOR);
					break;
				case LARGE:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.LARGE_FLOOR);
					break;
				case TRAPS:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.TRAPS_FLOOR);
					break;
				case SECRETS:
					GLog.w(Dungeon.level.feeling.desc());
					Notes.add(Notes.Landmark.SECRETS_FLOOR);
					break;
				case INVASION:
					GLog.w(Dungeon.level.feeling.desc());
					break;
				case NONE:
					//无特殊感知：不提示
					break;
			}

			for (Mob mob : Dungeon.level.mobs) {
				if (!mob.buffs(ChampionEnemy.class).isEmpty()) {
					GLog.w(Messages.get(ChampionEnemy.class, "warn"));
				}
			}

			if (Dungeon.hero.buff(AscensionChallenge.class) != null){
				Dungeon.hero.buff(AscensionChallenge.class).saySwitch();
			}

			DimensionalSundial.sundialWarned = true;
			if (DimensionalSundial.spawnMultiplierAtCurrentTime() > 1){
				GLog.w(Messages.get(DimensionalSundial.class, "warning"));
			} else {
				DimensionalSundial.sundialWarned = false;
			}

			//"新楼层"判定：仅真正下楼/跌落，且首次下到比本局历史最深楼层更深的楼层才算。
			//上下楼往返已访问过的楼层、读档(CONTINUE)/复活(RESURRECT)/宝库往返(BRANCH_EXIT/传送)等均不触发，
			//统一约束沉重石板(Wounded)、宠物史莱姆复活、净化冷却/弹射物屏障/燃烧之血等所有进层一次性效果。
			//必须在 mode 置 NONE 前读取原值
			//2026-11-16：ENDLESS_LOOP 必须算“真·新楼层”——无尽循环把 deepestFloorReached 归零、
			//depth 回到 1，若不计入，循环后第 1 层所有新楼层效果（反弹射物护甲回充、天赋每层刷新、
			//宠物复活保底等）都会漏掉，直到下第 2 层才恢复。
			boolean newFloorDescend = (InterlevelScene.mode == InterlevelScene.Mode.DESCEND
					|| InterlevelScene.mode == InterlevelScene.Mode.FALL
					|| InterlevelScene.mode == InterlevelScene.Mode.ENDLESS_LOOP)
					&& Dungeon.depth > Dungeon.deepestFloorReached;
			if (newFloorDescend){
				Dungeon.deepestFloorReached = Dungeon.depth;
				//开局木偶提示（2026-10-19 玩家需求）：第 1 层入口房间生成的木偶，首次进层时用它的口吻
				//提示一次「长按可以带走我」（带走入口是长按 1 秒；短点只会攻击，玩家不易发现）。
				//一次性由 WoodenPuppet.maybeShowTakeHint 负责（随存档持久化，往返楼层不重复）。
				if (Dungeon.depth == 1 && Dungeon.branch == 0){
					for (Mob m : Dungeon.level.mobs){
						if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet){
							((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet) m).maybeShowTakeHint();
						}
					}
				}
				//反弹射物护甲：进入新楼层充能回满
				com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor.refillOnNewFloor( Dungeon.hero );
				//强化石·牧师方向A【备用药水】：每新层保底发放 1 瓶小治疗药水（背包放不下则掉落脚下）
				com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.onNewFloor( Dungeon.hero );
				//强化石·牧师方向B【暗影法球】：进层兜底挂载影球追踪器（读档/复活缺失时补挂；不适用时自毁）
				com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.ensureOrbTracker( Dungeon.hero );
			}

			//弓箭手任务：楼层到达判定（调查任务进度 + 第16层任务弓 / 第17层交付 NPC 生成）。
			//地牢之弈独立模式内部 depth=14，不得推进主线营地每日调查任务或刷任务 NPC。
			if (!com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
					&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()){
				com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onDepthReached( Dungeon.depth );
				com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onNewFloor( Dungeon.depth );
			}

			InterlevelScene.mode = InterlevelScene.Mode.NONE;

			//混沌地牢：传说天赋选择楼层提前为 1/6/11（非混沌保持 2/7/16）
			//试炼之地（2026-11-01 玩家口径）：三次选择改到第 2/5/8 层
			int legendFirstFloor  = legendSelectionFloor( 0 );
			int legendSecondFloor = legendSelectionFloor( 1 );
			int legendThirdFloor  = legendSelectionFloor( 2 );

			//观察者模式：三次传说天赋选择**全不弹**（玩家口径 2026-10-06「该模式下没有传说天赋选择」）。
			//只加这一个条件、并且加在 `legendTalentsEnabled` 那一串里，不动 Dungeon 里的开关 ——
			//那个开关是玩家设置里的选项，改了它会影响普通模式，还要处理存档读写。
			//「全不弹」的取舍：AI 全程零传说天赋，难度更高，但每次变强都只来自它自己的决策，对照实验最干净。
			boolean legendOffered = Dungeon.legendTalentsEnabled && !Dungeon.chessBlocksLegendTalents()
					&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;

			//本帧是否弹过主选择传奇天赋窗（供下方"变怪物挑战"的次序判定）：
			//主选择改为"弹前消费"后，legendMainSelectionDone 在弹窗时即为 true，
			//单看它无法区分"本帧刚弹窗"与"早已消费"，故用本标记。
			boolean legendWindowShownThisFrame = false;
			//本帧是否弹过"花园额外选择"窗（同理，供变形窗次序判定）：
			//普通模式第 1 层只有花园窗（无主选择窗），此前会与变形窗同帧叠加；
			//改为与混沌模式同款——传说类窗先行、变形窗挂起，关闭后补弹（2026-10-13 审计修复）。
			boolean gardenWindowShownThisFrame = false;

			//【诊断·临时】进层瞬间的传说天赋窗决策状态（写 dist\TLDiag.log / 安卓 logs\debug.log）
			logLegendDiag( "enter" );

			//首次进入第 2 层时弹出传奇天赋选择窗口（只弹一次）
			//判定用 legendMainSelectionDone（主选择专用标记）：花园全解锁后第 1 层的额外选择
			//也会把 legendTalentChosen 置 true，不能用它判定——否则第 1 层拿了花园天赋，
			//第 2 层的主选择就被吃掉了（花园天赋不影响传说天赋的选择次数）
			//2026-10-13 审计：消费标记改为"关闭才写"（WndChooseTalent.finish/forfeit），
			//关闭路径已全覆盖（确定/放弃按钮/返回键/点窗外），不再需要弹前消费；
			//这样"窗口打开期间切后台落盘/被杀进程"不会静默吃掉这次选择（重进会补弹同窗）。
			//试炼之地（2026-10-31）：第 2 层也提供一次主传说天赋选择（本模式只有 3 层，
			//按确认口径“试炼之地也有传说天赋选择”放行分支 8；花园/黑龙水晶的额外选择仍仅主线第 1 层）。
			if (legendOffered && legendFloorReached( legendFirstFloor )
					&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
					&& !Dungeon.legendMainSelectionDone){
				//2026-11-22：同层已有其它传说窗在屏（或本帧已弹过）时先挂起，
				//当前窗关闭后由 WndChooseTalent 的补弹链按顺序补弹，避免后面到期的选择被直接略过。
				//若在屏的正是主选择窗自身（切屏重建），不重复排队，避免误触关闭后立即重弹。
				if (legendWindowShownThisFrame
						|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(1))){
					Dungeon.legendPrimaryPending |= 1;
				//混沌召唤吞噬：上一次选择质变后，这一次传说天赋选择被吞掉（不弹窗、不发天赋；仅一次，后续正常）
				} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
					Dungeon.legendMainSelectionDone = true;
				} else {
					//已拥有的天赋（含第 1 层花园额外选择拿到的）不再刷出
					GameScene.show(new WndChooseTalent( primaryExclude(false), true ));
					legendWindowShownThisFrame = true;
				}
			}

			//花园全解锁后：第 1 层额外触发一次传说天赋选择（池子=已解锁的花园天赋）
			//混沌地牢第 1 层本来就有一次选择，需等它关闭后再弹（见 WndChooseTalent.maybeShowPendingLegendSelection）
			//2026-10-13 审计修复：挂起条件改用"本帧是否真弹了主选择窗"（legendWindowShownThisFrame）。
			//旧判定 !legendTalentChosen 只在"选过/放弃过"时才为 true——若主窗已消费却从未触达关闭
			//（弹前消费后存档/场景重建），花园窗会被挂起却永远等不到"主窗关闭"事件 → 花园天赋卡死。
			if (legendOffered && Dungeon.depth == 1 && Dungeon.branch == 0 && !Dungeon.legendGardenOffered
					&& com.shatteredpixel.shatteredpixeldungeon.MetaProgress.allGardenTalentsUnlocked()){
				boolean chaosMainWindowOpen = (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && legendWindowShownThisFrame)
						|| WndChooseTalent.anyLegendWindowShown();
				if (chaosMainWindowOpen){
					Dungeon.legendGardenPending = true;   //等混沌第1层原有一次关闭后再弹
				} else {
					gardenWindowShownThisFrame = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showGardenExtraSelection();
				}
			}

			//黑龙水晶：每局额外一次花园天赋选择。第 1 层在「静秘花园」额外选择之后弹（避免叠窗）；
			//之后才获得水晶时，从当前/下一层起直接补弹（修复：原实现仅第 1 层检查，后获得永远不触发）
			//2026-11-22 修复：不再用 anyLegendWindowShown 直接跳过——同层有花园/主选择到期时先挂起，
			//当前窗关闭后由 maybeShowPendingLegendSelection 按顺序补弹，避免水晶这次额外选择被略过。
			if (legendOffered && Dungeon.branch == 0 && !Dungeon.legendCrystalOffered
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BlackDragonCrystal.held()
					&& (Dungeon.depth > 1
						|| !com.shatteredpixel.shatteredpixeldungeon.MetaProgress.allGardenTalentsUnlocked()
						|| Dungeon.legendGardenOffered
						|| Dungeon.legendGardenPending
						|| gardenWindowShownThisFrame
						|| WndChooseTalent.gardenIsShown())){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showCrystalExtraSelection();
			}

			//进入第 7 层时触发第二次天赋选择（排除已选天赋，只弹一次）
			//2026-10-13 审计：消费标记改由窗口关闭时写（WndChooseTalent.writeConsumeMarker → legendSecondOffered）
			if (legendOffered && legendFloorReached( legendSecondFloor )
					&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
					&& !Dungeon.legendSecondOffered){
				//2026-11-22：被在屏传说窗挡住时挂起，关闭后按顺序补弹
				if (legendWindowShownThisFrame
						|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(2))){
					Dungeon.legendPrimaryPending |= 2;
				//混沌召唤吞噬：本次选择被吞掉（一次性；第 16/11 层的下一次选择正常弹出）
				} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
					Dungeon.legendSecondOffered = true;
				} else {
					ArrayList<LegendTalent> exclude = primaryExclude(true);
					if (exclude.size() < LegendTalent.values().length){
						GameScene.show(new WndChooseTalent(exclude));
						legendWindowShownThisFrame = true;
					}
				}
			}

			//进入第 16 层时触发第三次天赋选择（排除已选天赋，只弹一次）
			//2026-10-13 审计：消费标记改由窗口关闭时写（WndChooseTalent.writeConsumeMarker → legendThirdOffered）
			if (legendOffered && legendFloorReached( legendThirdFloor )
					&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
					&& !Dungeon.legendThirdOffered){
				//2026-11-22：被在屏传说窗挡住时挂起，关闭后按顺序补弹
				if (legendWindowShownThisFrame
						|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(3))){
					Dungeon.legendPrimaryPending |= 4;
				//混沌召唤吞噬：本次选择被吞掉（一次性；其后无传说选择入口时标记自然失效）
				} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
					Dungeon.legendThirdOffered = true;
				} else {
					ArrayList<LegendTalent> exclude = primaryExclude(true);
					if (exclude.size() < LegendTalent.values().length){
						GameScene.show(new WndChooseTalent(exclude, false, true));
						legendWindowShownThisFrame = true;
					}
				}
			}

			//延迟等待（2026-12-02）：下个阶段开始时补弹排期的额外选择（若本帧已有正式选择窗，则关闭后由补弹链处理）
			if (legendOffered && !legendWindowShownThisFrame
					&& !WndChooseTalent.anyLegendWindowShown()
					&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.isDelaySelectionDue()) {
				if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showDelayExtraSelection()) {
					legendWindowShownThisFrame = true;
				}
			}

			//变怪物挑战：进入第1层时弹出初始变形选择（必选；未变形会补弹）。
			//与传说天赋窗次序：混沌地牢第1层会先弹传说窗（上方逻辑），此时挂起、待其关闭后补弹。
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
				if (Dungeon.depth == 1 && Dungeon.branch == 0){
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormState mobState =
							com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.stateOrNull( Dungeon.hero );
					boolean mobInitialDue = (mobState == null || (!mobState.triggeredInitial && !mobState.transformed()));
					if (mobInitialDue){
						//弹前消费后 legendMainSelectionDone 弹窗时即为 true：本帧弹过主选择窗（legendWindowShownThisFrame）
						//同样计入"本层传说窗先行"，变形窗继续挂起等待（保持"先传说后变形"次序）。
						//gardenWindowShownThisFrame：普通模式第1层只有花园窗，同样先行（2026-10-13 审计修复）。
						boolean legendDueThisFloor = (legendOffered && Dungeon.depth == legendFirstFloor
								&& (!Dungeon.legendMainSelectionDone || legendWindowShownThisFrame))
								|| gardenWindowShownThisFrame;
						if (legendDueThisFloor){
							com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.deferInitial( Dungeon.hero );
						} else {
							com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowInitial( Dungeon.hero );
						}
					}
				}
				//进层补检：达标（8/15/30）且未触发的节点窗。
				//2026-10-13 修复：场景重建补检（recheckPendingTalentWindows）改为只在"以 mode==NONE 重建"时执行，
				//进层路径的节点补检改由本处显式调用（原先实际由同帧补检兜底，行为一致）。
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeCheckDueNodeOnFloor( Dungeon.hero );
			}

			//进入 BOSS 楼层时：清晰头脑恢复所有充能法杖（仅真正下楼层，读档不重复回充）
			if (newFloorDescend && Dungeon.bossLevel()){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onBossFloor( Dungeon.hero );
			}

			//天狗剧情：狂热信徒落地第10层弹出剧情选择窗（读档后重弹，详见 PrisonBossLevel.onHeroLand）
			if (Dungeon.level instanceof PrisonBossLevel) {
				((PrisonBossLevel) Dungeon.level).onHeroLand();
			}

			//下水道 BOSS 层：落地补检磨损钥匙（BOSS 异常死亡没掉钥匙的保底，详见 SewerBossLevel.onHeroLand）
			if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) {
				((com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) Dungeon.level).onHeroLand();
			}

			//围攻事件：进入特殊关卡时启动进场剧情（读档回 INTRO 状态可重播；详见 SiegeEventLevel.onHeroLand）
			if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.SiegeEventLevel) {
				((com.shatteredpixel.shatteredpixeldungeon.levels.SiegeEventLevel) Dungeon.level).onHeroLand();
			}

			//进入新楼层（或回到旧楼层）：黑暗收割按楼层独立记账（上下楼往返永不重置）
			if (Dungeon.hero != null && Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.DARK_HARVEST)){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.DarkHarvestStacks dh =
						Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.DarkHarvestStacks.class );
				if (dh != null) dh.onNewFloor( Dungeon.depth );
			}

			//进入新楼层：传奇天赋每层刷新（净化冷却重置 / 弹射物屏障血量刷新）
			if (newFloorDescend && Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onFloorDescend( Dungeon.hero );
			}

			//进入新楼层：强化石·盗贼方向A【忍者】+2 —— 揭示本层所有隐藏陷阱（并挂载盗贼直觉增强）
			if (newFloorDescend && Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.onLevelEnter( Dungeon.hero );
			}

			//宠物保底（每次抵达楼层都执行：下楼/跌落/上楼/读档/复活/支线返回全覆盖）：
			//① 场上有存活宠物 → 登记/刷新成长快照（兼容旧档首次登记）；
			//② 宠物已死亡 → 仅"真正的新楼层"满血复活（保留成长，防上下楼往返刷复活）；
			//③ 宠物非死亡却不在场上（被非 die() 途径静默移除/搬运丢失）→ 直接还原。
			//注意：不可再加 newFloorDescend 门限，否则"宠物被静默抹除后下新楼层不刷新"的BUG依旧。
			if (Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.ensureOnFloor( newFloorDescend );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear.ensureOnFloor( newFloorDescend );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg.ensureOnFloor( newFloorDescend );
				//咕璐璐单实例兜底：清理旧档/重复事件房/回撤等路径留下的多余咕璐璐
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu.ensureSingle();
				if (newFloorDescend) {
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu.reviveOnNewFloor();
				}
				//宠物食人花/大嘴食人花保底还原（2026-11-04）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.ensureOnFloor( newFloorDescend );
				//宝可梦模式（原型 P2）：开局初始宠物（每局一次，随存档持久化；须先于 ensureDeployed）
				com.shatteredpixel.shatteredpixeldungeon.PokemonMode.grantStarterIfNeeded();
				//宝可梦模式（原型 P2）：队伍里有宠物但场上没有 → 重新放出
				com.shatteredpixel.shatteredpixeldungeon.PokemonMode.ensureDeployed();
				//宝可梦模式：每层至少 2 个普通驯兽球（宝箱优先，其余落地）
				com.shatteredpixel.shatteredpixeldungeon.PokemonMode.ensureFloorBalls();
				//随从骑士保底还原（2026-11-04 恶魔与人类事件房）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight.ensureOnFloor( newFloorDescend );
				//BOSS 战助手小恶魔：BOSS 层入口投放（2026-11-04 帮助恶魔线）
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonAssistMemory assistMem =
						Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonAssistMemory.class );
				if (assistMem != null) assistMem.onFloorEnter();
			}

			//进入新楼层：拥有宠物史莱姆（无论死活）时，10%概率在地图随机空格刷新1个宠物饲料
			//（每层最多1个、单局最多3个，与宝箱掉落共用记账）
			if (newFloorDescend && Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.items.PetFood.tryFloorSpawn();
			}

			//进入任意楼层：元素精灵·石巨像跨层跟随（本层无石像则按剩余回合在主角身旁补建；已存在则沿用）
			//2026-10-16 福星系统：全职业的「永久石巨人宠物」同样走本入口（死亡后进入新楼层满血复活）
			if (Dungeon.hero != null && (Dungeon.hero.heroClass == HeroClass.ELEMENTAL_ELF
					|| com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.hasColossusPet())){
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.onFloorEnter( Dungeon.hero );
			}

			//进入任意楼层：机关师·克隆技术 T4「转移」+3 起克隆体跨层跟随（本层已有则沿用）
			if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ENGINEER){
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.CloneTech
						.onFloorEnter( Dungeon.hero );
			}

			//进入任意楼层：福星系统把「本层叠层记账」切到当前楼层
			//（新楼层=全新 200 额度；上下楼往返恢复该层已叠层数，绝不重置——严格门禁）
			if (Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarStacks luckyStacks =
						com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarStacks.of( Dungeon.hero );
				if (luckyStacks != null){
					luckyStacks.onNewFloor( Dungeon.depth );
				}
			}

			//进入新楼层：大力士土豆天赋的本楼层土豆计数清零（仅真正下楼层且楼层变化，读档不重复重置）
			//2026-10-21：改用 isClassOrMeta，蜕变秘卷获得的跨职业天赋同样重置
			if (newFloorDescend && Dungeon.hero != null
					&& Dungeon.hero.isClassOrMeta(HeroClass.STRONGMAN)){
				PotatoFound found = Dungeon.hero.buff( PotatoFound.class );
				if (found != null) found.resetForFloor( Dungeon.depth );
			}

			//进入新楼层：亡灵术士乌鸦视野（标记全图怪物位置）
			//2026-10-21：改用 isClassOrMeta（函数内部再按天赋/子职业精确判定），蜕变获得的天赋同样生效
			if (newFloorDescend && Dungeon.hero != null
					&& Dungeon.hero.isClassOrMeta(HeroClass.NECROMANCER)){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onFloorDescend( Dungeon.hero );
			}
			//进入新楼层：灵魂碎片计数清零（仅亡灵术士本职业的灵魂碎片机制）
			if (newFloorDescend && Dungeon.hero != null
					&& Dungeon.hero.heroClass == HeroClass.NECROMANCER){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulShardFound found2 =
						Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulShardFound.class );
				if (found2 != null) found2.resetForFloor( Dungeon.depth );
			}

			//雅克布*克恩：亡灵术士首次进入第 2 层时，召唤守护骷髅并为当前层随机空格刷新墓碑（装饰）
			if (newFloorDescend && Dungeon.hero != null
					&& Dungeon.hero.heroClass == HeroClass.NECROMANCER
					&& Dungeon.depth == 2 && Dungeon.branch == 0
					&& !Dungeon.necromancerKernSummoned){

				//标记已召唤，防止反复上下楼重复刷新雅克布与墓碑
				Dungeon.necromancerKernSummoned = true;

				//1.召唤雅克布：主角相邻空格优先，无空格则随机重生点兜底
				int kernCell = -1;
				ArrayList<Integer> kernSpots = new ArrayList<>();
				for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
					int c = Dungeon.hero.pos + n;
					if (Dungeon.level.insideMap(c)
							&& (Dungeon.level.passable[c] || Dungeon.level.avoid[c])
							&& Actor.findChar(c) == null){
						kernSpots.add(c);
					}
				}
				if (!kernSpots.isEmpty()){
					kernCell = Random.element(kernSpots);
				} else {
					kernCell = Dungeon.level.randomRespawnCell(Dungeon.hero);
				}

				if (kernCell >= 0){
					JacobKern kern = new JacobKern();
					kern.markAsAlly();
					GameScene.add(kern);
					ScrollOfTeleportation.appear(kern, kernCell);
					GLog.p(Messages.get(JacobKern.class, "summoned"));
				}

				//2.墓碑：入口附近 6 格内随机空格（无空格则随机重生点兜底）
				ArrayList<Integer> tombSpots = new ArrayList<>();
				for (int c = 0; c < Dungeon.level.length(); c++){
					if (Dungeon.level.distance(Dungeon.hero.pos, c) <= 6
							&& (Dungeon.level.passable[c] || Dungeon.level.avoid[c])
							&& Actor.findChar(c) == null
							&& c != Dungeon.hero.pos){
						tombSpots.add(c);
					}
				}
				int tombCell = -1;
				if (!tombSpots.isEmpty()){
					Random.shuffle(tombSpots);
					tombCell = tombSpots.get(0);
				} else {
					tombCell = Dungeon.level.randomRespawnCell(Dungeon.hero);
				}
				if (tombCell >= 0){
					Dungeon.level.drop(new JacobKernTombstone(), tombCell).sprite.drop(tombCell);
				}
			}

			//吸血鬼伯爵：玩家持有「不朽斗篷」时，在第 16~19 层中由种子确定的一层出现（**全局唯一**）。
			//若玩家越过伯爵直接下楼，则伯爵跟到下一层的"出口房间"（入口楼梯所在房间附近；不进入 BOSS 房）。
			if (newFloorDescend && Dungeon.hero != null && Dungeon.hero.isAlive()
					&& Dungeon.branch == 0
					&& Dungeon.depth >= 16 && Dungeon.depth <= 19
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
							.carryingImmortalCloak( Dungeon.hero )){

				//首次出现：本层即种子确定的目标层；
				//跨层跟随：伯爵已出现过、尚未了结，且当前层不是它上次出现的层（玩家越过它下楼了）
				boolean firstSpawn = !Dungeon.vampireCountSpawned
						&& Dungeon.depth == Dungeon.vampireCountFloor();
				boolean following = Dungeon.vampireCountSpawned
						&& !Dungeon.vampireCountResolved
						&& Dungeon.vampireCountDepth != Dungeon.depth;

				if (firstSpawn || following){
					Dungeon.vampireCountSpawned = true;
					Dungeon.vampireCountDepth = Dungeon.depth;
					Dungeon.vampireCountFollowing = following;

					//落点：跟随入场 → 本层入口（上楼楼梯）附近 6 格内的空格；
					//首次出现 → 与本层入口拉开距离的随机重生点（让玩家自然遭遇，而非堵在楼梯口）。
					int cell = -1;
					if (following){
						ArrayList<Integer> spots = new ArrayList<>();
						int entrance = Dungeon.level.entrance();
						for (int c = 0; c < Dungeon.level.length(); c++){
							if (Dungeon.level.distance(entrance, c) <= 6
									&& (Dungeon.level.passable[c] || Dungeon.level.avoid[c])
									&& Actor.findChar(c) == null
									&& c != Dungeon.hero.pos){
								spots.add(c);
							}
						}
						if (!spots.isEmpty()) cell = Random.element(spots);
					}
					if (cell < 0){
						cell = Dungeon.level.randomRespawnCell(Dungeon.hero);
					}

					if (cell >= 0){
						com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VampireCount vc =
								new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VampireCount();
						GameScene.add(vc);
						ScrollOfTeleportation.appear(vc, cell);
						GLog.w(Messages.get(
								com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VampireCount.class, "arrive"));
					}
				}
			}

			//守骸雅克布*克恩：非亡灵术士玩家遇到"亡灵术士的英雄遗骸"时，在遗骸旁生成守骸
			if (newFloorDescend && Dungeon.hero != null
					&& Dungeon.hero.heroClass != HeroClass.NECROMANCER){
				spawnKernGuardByRemains( Dungeon.hero );
			}

			//超能传送石：跨层传送落地后施加 5 回合麻痹
			com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone.applyPendingLandingStun( Dungeon.hero );

		}

		//场景重建补检（2026-10-12 修复）：回撤恢复（UndoManager）等以 mode==NONE 重建 GameScene 时，
		//上方整段"进层块"被跳过 → 未消费的一次性天赋选择窗（第2层主选择/花园额外选择/变形挑战窗）会丢失。
		//这里补弹"尚未消费"的窗口，条件与进层块完全同款；已消费的不会重弹，也不执行任何进层副作用。
		//2026-10-13 修复：判断必须用"进入本帧时的原始 mode"——进层块跑完会把 mode 置 NONE，
		//按置后值判断会让本补检在每次进层时也执行 → 刚弹过的窗口被再弹一遍（变形选择窗确认后残留在屏）。
		if (!arrivedViaInterlevel){
			recheckPendingTalentWindows();
		}

		//Tutorial
		//BUG 修复（2026-11-12）：intro() 局内恒 = Dungeon.rookie（菜鸟融合后整局为 true），
		//任何场景重建（读档/重进）都会把教程期 UI 重新藏起来。改用「本局教程 UI 是否已结束」
		//一次渐进门（Dungeon.introDone，endIntro 置位并随存档持久化）：教程 UI 隐藏只在
		//新手局首次进场景生效，之后所有重建保持完整 UI；非菜鸟局 intro() 短路，行为不变。
		if (MetaProgress.guideArrowDone()) Dungeon.introDone = true;
		if (SPDSettings.intro() && !Dungeon.introDone){

			if (Document.ADVENTURERS_GUIDE.isPageFound(Document.GUIDE_INTRO)){
				GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_INTRO);
			} else if (ControllerHandler.isControllerConnected()) {
				GameLog.wipe();
				GLog.p(Messages.get(GameScene.class, "tutorial_move_controller"));
			} else if (SPDSettings.interfaceSize() == 0) {
				GameLog.wipe();
				GLog.p(Messages.get(GameScene.class, "tutorial_move_mobile"));
			} else {
				GameLog.wipe();
				GLog.p(Messages.get(GameScene.class, "tutorial_move_desktop"));
			}
			toolbar.visible = toolbar.active = false;
			status.visible = status.active = false;
			if (inventory != null) inventory.visible = inventory.active = false;
		}

		if (!SPDSettings.intro() &&
				Rankings.INSTANCE.totalNumber > 0 &&
				!Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_DIEING)){
			GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_DIEING);
		}

		//新手引导（2026-11-05）：探险者手册指向箭头（新手进第 1 层主场景自动生效；
		//点击箭头 / 拾取手册 / 打开手册页 后全局永久消失）
		if (NewbieGuide.arrowPending()){
			Heap guideHeap = NewbieGuide.findGuidebookHeap();
			if (guideHeap != null){
				add( newbieGuideArrow = new NewbieGuideArrow( guideHeap.pos ) );
			}
		}

		//饰品卡待选窗先挂，无尽选择窗再盖到最上层（选「终结」关窗后仍能看到卡）
		TrinketCatalyst cata = Dungeon.hero.belongings.getItem(TrinketCatalyst.class);
		if (cata != null && cata.hasRolledTrinkets()){
			addToFront(new TrinketCatalyst.WndTrinket(cata));
		}
		//无尽模式：到达 26/31 层时弹选择窗（switchLevel 已按「本循环是否处理过」置位）。
		//pending 不在这里清：选择后再清，避免弹窗期间自动存档把标记写没、强退后该层不再提示。
		if (Dungeon.endless && Dungeon.endlessPromptPending
				&& (Dungeon.depth == 26 || Dungeon.depth == 31)){
			addToFront( new WndEndlessChoice() );
		}

		if (!invVisible) toggleInvPane();
		fadeIn();

		//re-show WndResurrect if needed
		if (!Dungeon.hero.isAlive()){
			//check if hero has an unblessed ankh
			Ankh ankh = Dungeon.hero.availableAnkh();
			if (ankh != null && !ankh.isBlessed() && GamesInProgress.gameExists(GamesInProgress.curSlot)) {
				add(new WndResurrect(ankh));
			} else {
				gameOver();
			}
		}

	}

	/**
	 * 【诊断·临时】传说天赋选择窗决策埋点（2026-10-19 加）。
	 * 把进层/重建瞬间与"该弹什么窗"相关的全部状态写一行到设备日志
	 * （桌面：`dist\TLDiag.log`；安卓：`<外部存储>/Android/data/<包名>/files/logs/debug.log`，均含 `LegendTalent:` 前缀）。
	 * 用途：定位"该弹的选择窗没弹"（如混沌地牢第 6 层第二次选择）——对照本行即可看出是哪个条件没满足。
	 * 只读状态、不改任何玩法；排查结束后可连同调用点整段删除。
	 */
	/**
	 * 传说天赋三次选择的楼层。index 0/1/2。
	 * 试炼之地（2026-11-01 玩家口径）：第 2/5/8 层；混沌地牢：1/6/11；主线：2/7/16。
	 */
	public static int legendSelectionFloor( int index ){
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			return new int[]{2, 5, 8}[index];
		}
		if (Dungeon.isChallenged( Challenges.CHAOS_DUNGEON )){
			return new int[]{1, 6, 11}[index];
		}
		return new int[]{2, 7, 16}[index];
	}

	/**
	 * 是否已到达该次选择所在楼层。主线/混沌/试炼统一用 &gt;=：
	 * 旧档或特殊跳层越过选择楼层时，进入任意后续楼层都能补发；
	 * 重复发放由 legendMainSelectionDone/legendSecondOffered/legendThirdOffered 三个消费标记拦截。
	 * 支线只有试炼之地允许传说选择，其它支线不弹。
	 */
	private static boolean legendFloorReached( int floor ){
		if (Dungeon.depth < floor){
			return false;
		}
		if (Dungeon.branch == 0){
			return true;
		}
		return com.shatteredpixel.shatteredpixeldungeon.TrialMode.active;
	}

	/** 第 1/2/3 次传说选择统一排除表：已拥有 +（后两次）仅首次可选的天赋。 */
	public static ArrayList<LegendTalent> primaryExclude( boolean laterSelection ){
		ArrayList<LegendTalent> exclude = new ArrayList<>();
		for (String talentName : Dungeon.chosenLegendTalents){
			LegendTalent lt = LegendTalent.byName( talentName );
			if (lt != null) exclude.add( lt );
		}
		if (laterSelection){
			for (LegendTalent lt : LegendTalent.values()){
				if (lt.onlyFirstSelection()) exclude.add( lt );
			}
		}
		return exclude;
	}

	/**
	 * 补弹被在屏窗口挡住的第 1/2/3 次传说选择（位掩码，按 1→2→4 顺序）。
	 * 由 {@code WndChooseTalent.closeAndResume} 的补弹链调用；每次只弹一个，关闭后继续补下一个。
	 * <p>典型场景：试炼之地一次到达第 7/16 层时第 2/7/16 次选择同时到期，
	 * 或读档恢复的奖励窗挡住了当层主选择。
	 */
	public static void showPendingLegendPrimarySelection(){
		if (Dungeon.chessBlocksLegendTalents()) return;
		int pending = Dungeon.legendPrimaryPending;
		if (pending == 0) return;
		if (Dungeon.hero == null) return;
		if (WndChooseTalent.anyLegendWindowShown()) return;
		boolean legendOffered = Dungeon.legendTalentsEnabled
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
		if (!legendOffered){
			Dungeon.legendPrimaryPending = 0;
			return;
		}
		boolean branchAllowed = (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active);
		if ((pending & 1) != 0){
			Dungeon.legendPrimaryPending &= ~1;
			if (Dungeon.legendMainSelectionDone || !branchAllowed || !legendFloorReached( legendSelectionFloor(0) )){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendMainSelectionDone = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			GameScene.show(new WndChooseTalent( primaryExclude(false), true ));
			return;
		}
		if ((pending & 2) != 0){
			Dungeon.legendPrimaryPending &= ~2;
			if (Dungeon.legendSecondOffered || !branchAllowed || !legendFloorReached( legendSelectionFloor(1) )){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendSecondOffered = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			ArrayList<LegendTalent> exclude = primaryExclude(true);
			if (exclude.size() < LegendTalent.values().length){
				GameScene.show(new WndChooseTalent( exclude ));
			} else {
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
			}
			return;
		}
		if ((pending & 4) != 0){
			Dungeon.legendPrimaryPending &= ~4;
			if (Dungeon.legendThirdOffered || !branchAllowed || !legendFloorReached( legendSelectionFloor(2) )){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendThirdOffered = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
				return;
			}
			ArrayList<LegendTalent> exclude = primaryExclude(true);
			if (exclude.size() < LegendTalent.values().length){
				GameScene.show(new WndChooseTalent( exclude, false, true ));
			} else {
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.maybeShowPendingLegendSelection();
			}
		}
	}

	private static void logLegendDiag( String phase ){
		if (Dungeon.hero == null) return;
		com.watabou.utils.DeviceCompat.log( "LegendTalent",
				"DIAG " + phase + " floor=" + Dungeon.depth + " branch=" + Dungeon.branch
				+ " chaos=" + (Dungeon.isChallenged( Challenges.CHAOS_DUNGEON ) ? 1 : 0)
				+ " enabled=" + (Dungeon.legendTalentsEnabled ? 1 : 0)
				+ " spectator=" + (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active ? 1 : 0)
				+ " mainDone=" + (Dungeon.legendMainSelectionDone ? 1 : 0)
				+ " second=" + (Dungeon.legendSecondOffered ? 1 : 0)
				+ " third=" + (Dungeon.legendThirdOffered ? 1 : 0)
				+ " garden=" + (Dungeon.legendGardenOffered ? 1 : 0)
				+ " gardenPending=" + (Dungeon.legendGardenPending ? 1 : 0)
				+ " grantedFloors=" + Dungeon.legendTalentGrantedFloors
				+ " anyWindow=" + (WndChooseTalent.anyLegendWindowShown() ? 1 : 0) );
	}

	/**
	 * 场景重建补检（2026-10-12 修复）：回撤恢复等以 mode==NONE 重建 GameScene 时，create() 上方
	 * 整段"进层块"被跳过 —— 尚未消费的一次性天赋选择窗会永久丢失（典型：第 1 层选了花园天赋后，
	 * 第 2 层的主选择窗因"回撤恢复场景"从未弹出；变形挑战的初始窗/节点窗同理）。
	 * 只补弹"尚未消费"的窗口（标记为真的不会重弹），且不执行任何进层副作用。
	 */
	private void recheckPendingTalentWindows(){
		if (Dungeon.hero == null){
			return;
		}
		//与进层块同款：观察者/宝可梦模式不弹；开关关闭不弹
		boolean legendOffered = Dungeon.legendTalentsEnabled && !Dungeon.chessBlocksLegendTalents()
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
		//与进层块同款：混沌地牢选择楼层提前为 1/6/11（非混沌保持 2/7/16）
		//试炼之地（2026-11-01 玩家口径）：三次选择改到第 2/5/8 层
		int legendFirstFloor  = legendSelectionFloor( 0 );
		int legendSecondFloor = legendSelectionFloor( 1 );
		int legendThirdFloor  = legendSelectionFloor( 2 );

		//第 1/2 层主选择（未消费则补弹；exclude 已选天赋，与进层块同款）
		//本帧弹窗标记：与进层块同款，供下方变形挑战次序判定（弹前消费后单看 done 标记区分不了"本帧刚弹）
		boolean legendWindowShownThisFrame = false;
		//与进层块同款：本帧是否弹过花园额外选择窗（供变形窗次序判定）
		boolean gardenWindowShownThisFrame = false;

		//【诊断·临时】场景重建补检路径同样埋点
		logLegendDiag( "recheck" );
		if (legendOffered && legendFloorReached( legendFirstFloor )
				&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
				&& !Dungeon.legendMainSelectionDone){
			//2026-11-22：被在屏传说窗挡住时挂起，关闭后按顺序补弹
			if (legendWindowShownThisFrame
					|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(1))){
				Dungeon.legendPrimaryPending |= 1;
			//混沌召唤吞噬：本次选择被吞掉（一次性；与进层块同款）
			} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendMainSelectionDone = true;
			} else {
				//2026-10-13 审计：消费标记改由窗口关闭时写（与进层块同款；未交互被落盘/重建时会补弹本窗）
				GameScene.show(new WndChooseTalent( primaryExclude(false), true ));
				legendWindowShownThisFrame = true;
			}
		}

		//第 1 层花园全解锁额外选择（未弹过则补弹；混沌地牢第 1 层先占位等待次序）
		//2026-10-13 审计修复：挂起条件与进层块同款，改用"本帧是否真弹了主选择窗"（见进层块注释）
		if (legendOffered && Dungeon.depth == 1 && Dungeon.branch == 0 && !Dungeon.legendGardenOffered
				&& com.shatteredpixel.shatteredpixeldungeon.MetaProgress.allGardenTalentsUnlocked()){
			boolean chaosMainWindowOpen = (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && legendWindowShownThisFrame)
					|| WndChooseTalent.anyLegendWindowShown();
			if (chaosMainWindowOpen){
				Dungeon.legendGardenPending = true;
			} else {
				gardenWindowShownThisFrame = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showGardenExtraSelection();
			}
		}

		//黑龙水晶：每局额外一次花园天赋选择（第 1 层在花园额外选择消费后补弹；之后获得的从后续层补弹）
		//2026-11-22 修复：同层多个额外选择到期时不再直接跳过，改为挂起后按顺序补弹（与进层块同款）
		if (legendOffered && Dungeon.branch == 0 && !Dungeon.legendCrystalOffered
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BlackDragonCrystal.held()
				&& (Dungeon.depth > 1
					|| !com.shatteredpixel.shatteredpixeldungeon.MetaProgress.allGardenTalentsUnlocked()
					|| Dungeon.legendGardenOffered
					|| Dungeon.legendGardenPending
					|| gardenWindowShownThisFrame
					|| WndChooseTalent.gardenIsShown())){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showCrystalExtraSelection();
		}

		//第 2/3 次选择（第 7/16 层；与进层块同款：消费标记改由窗口关闭时写）
		if (legendOffered && legendFloorReached( legendSecondFloor )
				&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
				&& !Dungeon.legendSecondOffered){
			//2026-11-22：被在屏传说窗挡住时挂起，关闭后按顺序补弹
			if (legendWindowShownThisFrame
					|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(2))){
				Dungeon.legendPrimaryPending |= 2;
			//混沌召唤吞噬：本次选择被吞掉（一次性；与进层块同款）
			} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendSecondOffered = true;
			} else {
				ArrayList<LegendTalent> exclude = primaryExclude(true);
				if (exclude.size() < LegendTalent.values().length){
					GameScene.show(new WndChooseTalent(exclude));
					legendWindowShownThisFrame = true;
				}
			}
		}
		if (legendOffered && legendFloorReached( legendThirdFloor )
				&& (Dungeon.branch == 0 || com.shatteredpixel.shatteredpixeldungeon.TrialMode.active)
				&& !Dungeon.legendThirdOffered){
			//2026-11-22：被在屏传说窗挡住时挂起，关闭后按顺序补弹
			if (legendWindowShownThisFrame
					|| (WndChooseTalent.anyLegendWindowShown() && !WndChooseTalent.primaryIsShown(3))){
				Dungeon.legendPrimaryPending |= 4;
			//混沌召唤吞噬：本次选择被吞掉（一次性；与进层块同款）
			} else if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.tryConsumeChaosDevourNotice()){
				Dungeon.legendThirdOffered = true;
			} else {
				ArrayList<LegendTalent> exclude = primaryExclude(true);
				if (exclude.size() < LegendTalent.values().length){
					GameScene.show(new WndChooseTalent(exclude, false, true));
					legendWindowShownThisFrame = true;
				}
			}
		}

		//延迟等待（2026-12-02）：场景重建补检时同样补弹排期的额外选择
		if (legendOffered && !legendWindowShownThisFrame
				&& !WndChooseTalent.anyLegendWindowShown()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.isDelaySelectionDue()) {
			if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.showDelayExtraSelection()) {
				legendWindowShownThisFrame = true;
			}
		}

		//变形挑战：初始窗（第 1 层；与主选择窗的次序判定同款）与达标节点窗（任意层）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			if (Dungeon.depth == 1 && Dungeon.branch == 0){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormState mobState =
						com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.stateOrNull( Dungeon.hero );
				boolean mobInitialDue = (mobState == null || (!mobState.triggeredInitial && !mobState.transformed()));
				if (mobInitialDue){
					//与进层块同款：本帧弹过主选择窗/花园窗同样计入本层传说窗先行，变形窗继续挂起等待
					boolean legendDueThisFloor = (legendOffered && Dungeon.depth == legendFirstFloor
							&& (!Dungeon.legendMainSelectionDone || legendWindowShownThisFrame))
							|| gardenWindowShownThisFrame;
					if (legendDueThisFloor){
						com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.deferInitial( Dungeon.hero );
					} else {
						com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowInitial( Dungeon.hero );
					}
				}
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeCheckDueNodeOnFloor( Dungeon.hero );
		}
	}

	//守骸雅克布*克恩：非亡灵术士玩家遇到"亡灵术士的英雄遗骸"时，在遗骸旁 1 格生成守骸。
	//守骸通过 DirectableAlly.defendPos 守株不动、仅反击范围敌、不攻击玩家（盟友）。
	//该名雅克布在 NecromancerRemains 被翻动时转为随从（followHero），不离开本层。
	private static void spawnKernGuardByRemains(Hero hero){
		//已有守骸雅克布则跳过，避免换层回层时重复刷新
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof JacobKern && ((JacobKern)m).isGuarding()){
				return;
			}
		}

		//寻找本层"亡灵术士的英雄遗骸"堆
		int remainsCell = -1;
		for (Heap h : Dungeon.level.heaps.values()){
			if (h.type != Heap.Type.REMAINS) continue;
			for (Item it : h.items){
				if (it instanceof NecromancerRemains){
					remainsCell = h.pos;
					break;
				}
			}
			if (remainsCell != -1) break;
		}
		if (remainsCell == -1) return;

		//在遗骸旁(1格)选空位，无则随机重生点兜底
		int kernCell = -1;
		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = remainsCell + n;
			if (Dungeon.level.insideMap(c)
					&& (Dungeon.level.passable[c] || Dungeon.level.avoid[c])
					&& Actor.findChar(c) == null){
				spots.add(c);
			}
		}
		if (!spots.isEmpty()){
			kernCell = Random.element(spots);
		} else {
			kernCell = Dungeon.level.randomRespawnCell(hero);
		}
		if (kernCell < 0) return;

		JacobKern kern = new JacobKern();
		kern.markAsAlly();
		kern.defendPos(remainsCell);
		GameScene.add(kern);
		ScrollOfTeleportation.appear(kern, kernCell);
		GLog.p(Messages.get(JacobKern.class, "summoned_guard"));
	}

	@Override
	public void destroy() {
		if (timeRewindScreen!=null) timeRewindScreen.clear();
		closeBossIntro();

		if (activityPointerListener != null){
			PointerEvent.removePointerListener( activityPointerListener );
			activityPointerListener = null;
		}
		if (activityKeyListener != null){
			KeyEvent.removeKeyListener( activityKeyListener );
			activityKeyListener = null;
		}

		//tell the actor thread to finish, then wait for it to complete any actions it may be doing.
		if (!waitForActorThread( 4500, true )){
			Throwable t = new Throwable();
			t.setStackTrace(actorThread.getStackTrace());
			throw new RuntimeException("timeout waiting for actor thread! ", t);
		}

		Emitter.freezeEmitters = false;
		
		com.shatteredpixel.shatteredpixeldungeon.effects.MechaShiftFx.stop();
		LegendArmorSound.release();
		scene = null;
		Badges.saveGlobal();
		Journal.saveGlobal();
		
		super.destroy();
	}
	
	public static void endActorThread(){
		if (actorThread != null && actorThread.isAlive()){
			Actor.keepActorThreadAlive = false;
			actorThread.interrupt();
		}
	}

	public boolean waitForActorThread(int msToWait, boolean interrupt){
		if (actorThread == null || !actorThread.isAlive()) {
			return true;
		}
		synchronized (actorThread) {
			if (interrupt) actorThread.interrupt();
			try {
				actorThread.wait(msToWait);
			} catch (InterruptedException e) {
				ShatteredPixelDungeon.reportException(e);
			}
			return !Actor.processing();
		}
	}

	/**
	 * 保底（时间领主看门狗专用）：把停在某个 actor 上的 actor 线程解停车并唤醒。
	 * 与观察者模式 8 秒兜底同款手法：中断会让 Actor.process 清掉 current 并重新选择 actor。
	 * 正常"等你按下一回合"的停车不会命中本方法（调用方判据已排除，见 TimeLord.tickFailsafe）。
	 */
	public static void forceUnparkActorThread() {
		Actor.keepActorThreadAlive = true;
		if (actorThread != null && actorThread.isAlive()) {
			actorThread.interrupt();
		}
		Actor.beat();   // 复位心跳基线：给解停车后的引擎一个干净的计时起点
	}
	
	@Override
	public void onPause() {
		if (timeRewindScreen!=null) timeRewindScreen.clear();
		closeBossIntro();
		ThrowAcoustics.suspend();
		EquipmentRecycling.onAppPaused();
		if (!com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active()) {
			synchronized (this) {
				saveOnPause(false);
			}
			return;
		}

		boolean wasSuspended;
		synchronized (Actor.class) {
			wasSuspended = Actor.suspended;
			Actor.suspended = true;
		}
		try {
			// Stop selecting new chess actions before checking whether a snapshot is safe.
			// Settlement may still need the scene monitor to finish adding or removing sprites.
			if (Actor.isExecutingAction()) waitForActorThread(500, false);
			if (Actor.isExecutingAction()) waitForActorThread(2000, true);
			if (Actor.isExecutingAction()) {
				com.watabou.utils.DeviceCompat.log("Engine",
						"onPause: chess actor thread still running, skip save to protect save files");
				return;
			}
			synchronized (this) {
				saveOnPause(true);
			}
		} finally {
			synchronized (Actor.class) {
				Actor.suspended = wasSuspended;
			}
		}
	}

	/**
	 * 主动退出到主菜单前的安全写盘（2026-12-07 存档修复）。
	 * 棋局战斗期 actor 线程持续推进，直接 Dungeon.saveAll 可能把楼层档写一半；
	 * 这里复用暂停口径：先挂起并等线程停车，再序列化。非棋局仍保持原版直接 saveAll。
	 */
	public static void saveBeforeExit() {
		GameScene scene = ShatteredPixelDungeon.scene() instanceof GameScene
				? (GameScene) ShatteredPixelDungeon.scene() : null;
		if (com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active() && scene != null) {
			boolean wasSuspended;
			synchronized (Actor.class) {
				wasSuspended = Actor.suspended;
				Actor.suspended = true;
			}
			try {
				scene.waitForActorThread(500, false);
				scene.waitForActorThread(2000, true);
				if (Actor.isExecutingAction()) {
					com.watabou.utils.DeviceCompat.log("Engine",
							"saveBeforeExit: chess actor thread still running, skip save to protect save files");
					return;
				}
				Dungeon.saveAll();
			} catch (Throwable t) {
				ShatteredPixelDungeon.reportException(t);
			} finally {
				synchronized (Actor.class) {
					Actor.suspended = wasSuspended;
				}
			}
		} else {
			try {
				Dungeon.saveAll();
			} catch (Throwable t) {
				ShatteredPixelDungeon.reportException(t);
			}
		}
	}

	private void saveOnPause(boolean actorsParked) {
		try {
			//魅力「榨干」黑屏演出：切屏/后台/锁屏立即按「被打断」结算（+1 层、300 回合），
			//保证先落定状态再存盘；玩家切回来时画面必定正常，不会黑屏卡死。
			com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.onAppPaused();
			//防存档崩坏（2026-10-25）：actor 线程还在改 mobs/buffs/heaps 时序列化，会在
			//Bundle 写集合途中抛 ConcurrentModificationException（非 IOException，原 catch 接不住），
			//只写完全局档、没写完楼层档 → 读档深度与层数据不一致（"存档崩坏"）。
			//先等停车；500ms 不够就再中断一次（最多丢一个动作），仍停不下来就放弃本次保存。
			if (!actorsParked && (!Dungeon.hero.ready || (Actor.isExecutingAction()
					&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()))) {
				if (!waitForActorThread(500, false)
						&& !waitForActorThread(2000, true)) {
					com.watabou.utils.DeviceCompat.log("Engine",
							"onPause: actor thread still running, skip save to protect save files");
					return;
				}
			}
			Dungeon.saveAll();
			Badges.saveGlobal();
			Journal.saveGlobal();
			//弓箭手任务：把本层累计的任务进度（击杀计数等）随暂停一并落盘。
			//此前任务进度只置脏、没有任何低层落盘点 → 杀进程/断电会丢进度（表现为"任务状态不更新"）。
			//无脏数据时本调用零写入，不产生额外开销。
			MetaProgress.saveGlobal();
		} catch (Throwable t) {
			//非 IOException（CME/NPE 等）同样不能带病继续写盘
			ShatteredPixelDungeon.reportException(t);
		}
	}

	private static Thread actorThread;
	
	//sometimes UI changes can be prompted by the actor thread.
	// We queue any removed element destruction, rather than destroying them in the actor thread.
	private ArrayList<Gizmo> toDestroy = new ArrayList<>();

	//the actor thread processes at a maximum of 60 times a second
	//this caps the speed of resting for higher refresh rate displays
	private float notifyDelay = 1/60f;

	/** 惊天大变诊断：唤醒守卫的状态每帧都打太吵，按时间压低到 1 秒一行。 */
	private float spectLogT = 0f;

	/** 卡死兜底：守卫「硬堵」已经持续了多少秒，以及屏幕上的那块现场面板。 */
	private float spectStallT = 0f;
	private com.watabou.noosa.BitmapText spectStall;

	public static boolean updateItemDisplays = false;

	public static boolean tagDisappeared = false;
	public static boolean updateTags = false;

	private static float waterOfs = 0;

	@Override
	public synchronized void update() {
		lastOffset = null;

		//回撤两阶段恢复的推进：旧 actor 线程停下后才执行真正的恢复。
		//放在本方法最前（先于任何提前 return）：即使场景处于异常状态也必须能推进，
		//否则 pending 快照永不落地、引擎会一直被挂起。
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.tick();
		//回撤诊断：恢复后状态脉冲日志（非诊断期零开销早退；判定"回合被无限跳过"现场）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.afterRestorePulse();

		if (updateItemDisplays){
			updateItemDisplays = false;
			QuickSlotButton.refresh();
			InventoryPane.refresh();
			if (ActionIndicator.action instanceof MeleeWeapon.Charger) {
				//Champion weapon swap uses items, needs refreshing whenever item displays are updated
				ActionIndicator.refresh();
			}
		}

		if (Dungeon.hero == null || scene == null) {
			return;
		}

		super.update();
		if (updateBossIntro()) {
			heroStuckMs = 0L;
			heroParkSinceMs = 0L;
			return;
		}

		//空闲 10 秒 → 显示导出日志按钮；任何点击/按键都会刷新 lastActivityMs 使其隐藏
		//按下中的按钮不允许被隐藏（exportPressInFlight），否则 DOWN→UP 之间按钮失活，
		//UP 事件被 PointerArea.isActive() 丢弃，onClick 永远不触发（2026-11-11 手机实测根因）
		if (exportLogBtn != null){
			boolean show = Dungeon.hero.isAlive()
					&& (exportPressInFlight
						|| System.currentTimeMillis() - lastActivityMs >= IDLE_EXPORT_MS);
			if (exportLogBtn.visible != show){
				exportLogBtn.visible = exportLogBtn.active = show;
			}
		}

		if (notifyDelay > 0) notifyDelay -= Game.elapsed;

		if (!Emitter.freezeEmitters) {
			waterOfs -= 5f * com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci.visualTimeAccel() * Game.elapsed;
			water.offsetTo( 0, waterOfs );
			waterOfs = water.offsetY(); //re-assign to account for auto adjust
		}

		//惊天大变（观察者防守）：只有该模式下才由本模式掌管 Actor.suspended（手动暂停 = 整个游戏停住）。
		//非该模式一律不碰这个字段，回撤系统(UndoManager)对它的用法不受影响。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
			Actor.suspended = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.suspendActors();
		}

		//Actor.suspended 期间不得启动或唤醒 actor 线程（内存级恢复进行中）
		//惊天大变（观察者防守）：引擎停在 wait() 等输入时 current 仍指向英雄，processing()
		//恒为真 —— 这条守卫便永远不成立、线程再也叫不醒，表现就是「点下一回合没反应」。
		//该模式下改用「是否真在跑一个动作」(isExecutingAction，它与 processing 的区别见
		//Actor 中那段注释)，并且只在 AI 被放行时才唤醒：不放行 = 不叫醒 = 世界冻结，
		//这正是回合制要的效果。非该模式下条件与原样逐字相同，正常游玩零变化。
		//再加一条（2026-10-06 修「AI 互动时每帧都在互动」）：英雄手上还压着一个「等动画完成」的
		//动作时不唤醒。渲染线程每帧都叫醒 actor 线程，而 Hero.act() 见到 curAction != null 会把
		//**同一个动作对象重新派发一遍** —— 开箱 / 开锁 / 攻击的函数体里带着 GLog、音效、镜头抖动，
		//于是动画播完之前的每一帧都重放一次，玩家看到的就是「挖一下响好几声」。压住唤醒 = 只派发一次。
		//
		//两条排除项都是必需的，少一条就把 AI 钉死：
		//  · Move：它是靠 Actor.process 里 sprite.isMoving 那处等待**分步**跑的，每一步都靠唤醒推进；
		//    压住它 AI 寸步难行。（PickUp/LvlTransition 距离目标远时也走 getCloser 同一套，但那时
		//    线程停在 sprite 的 wait() 上，不等这个唤醒，所以只排除 Move 就够。）
		//  · ready == true：英雄空闲待命。玩家按「继续未完动作」标签 resume() 恢复动作时就是
		//    这个状态，压住就再也动不了。
		//非 Move 动作的收尾全部落在动画回调里（onOperateComplete / onAttackComplete 都清 curAction），
		//而那些回调跑在渲染线程上，所以「压住」只持续到动画播完的那一帧，不会漏唤醒。
		boolean chessBattle = com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
				== com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE;
		boolean wakeBlocked = (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active || chessBattle)
				//地牢之弈/地牢对弈战斗：必须每帧唤醒引擎（2026-10-29 / 2026-11-24）。
				//准备阶段由 heroAct 直接冻结，战斗阶段按真实时间节流推进；
				//若照 processing() 停车，棋子的原版 AI 永远等不到下一次 notify。
				? false
				: com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				? (Actor.isExecutingAction()
					|| (Dungeon.hero.curAction != null
						&& !Dungeon.hero.ready
						&& !(Dungeon.hero.curAction instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move))
					|| !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.aiTurnReady()
					//【2026-10-31 天狗一回合甩二十发飞镖】引擎停在**非英雄** actor 上（current 指向它）
					//＝该怪在等自己的攻击动画/飞弹落地回调，和 vanilla 的 processing() 是同一件事。
					//原判据只看 isExecutingAction()（只在 act() 调用期间为真），act() 一返回 false 闸门就放行：
					//渲染线程每帧 notify → 同一只怪每秒被重跑 60 次 act()。远程怪每重跑一次就 new 一颗投掷物
					//（TenguShuriken / 豺狼诡术师飞镖 / 蝎子都是 sprite.attack 里 reset MissileSprite 这条路），
					//每颗落地各结算一次伤害 —— 玩家口径「天狗一瞬间扔出几十个飞镖（一回合内）」以及更早的
					//「诡术师瞬间一串飞镖」都是它。回调（onAttackComplete → next()）会清 current，闸门随之自然放行。
					|| (Actor.currentActor() != null && Actor.currentActor() != Dungeon.hero))
				: Actor.processing();

		//===== 通用引擎停车看门狗（2026-10-25，所有模式生效；2026-11-09 扩面）=====
		//唤醒闸只看 processing()（current != null）。引擎正常等玩家时 current 恒为英雄，玩家一操作
		//就 next() 清掉；但只要 engine 停在**任何一个非英雄 actor** 上、而那个 actor 再也不会调
		//next()（被 remove 的一次性演出 actor、丢了动画完成事件的怪），闸门就永远为真 ——
		//render 线程再也不 notify，整局定格（古神"终局"血字后卡死即此）。
		//Action.remove 已从根上堵住"自移除"，这里再兜一层：心跳停 >5 秒就清 current 并唤醒线程。
		//
		//2026-10-26 补充「彻底卡死」的第二种签名：引擎停在英雄身上，但英雄既没 ready 也没在等一个
		//收得了尾的动作（curAction==null 或非 Move）。正常等玩家输入时 ready 恒为 true，所以心跳
		//停 >5 秒必是卡死。命中后写完整崩溃报告（含全线程栈）并按原流程自动解卡。
		//误判的代价只是多走一个回合，比白冻一局划算。
		//
		//2026-11-09 玩家口径（普通模式卡死无限转圈、看门狗没有生效）：原实现只在 wakeBlocked=true
		//时检查，且英雄判据要求 current 必须停在英雄身上。实测存在三类漏网：
		//  ① Actor.suspended 残留为 true（回撤/切场景异常）—— 唤醒闸永不打开，游戏照常渲染、左边一直转圈；
		//  ② 引擎停在 null/别的 actor 上，但英雄也停在 ready=false（已经无法操作）；
		//  ③ 心跳被别的 actor/演出持续刷新，英雄本身永远 ready=false（心跳判据永远等不到 5 秒）。
		//现在补一条**真实时间**判据（heroStuckMs）：英雄连续 8 秒不可操作、且不在合法等待态，
		//不管引擎心跳如何，强制清动作 + 放回 ready + 唤醒线程；同时把 suspended 残留一并复位。
		long wdNow = System.currentTimeMillis();
		//单帧最多累计 1s：应用暂停/极低帧率恢复时不会一瞬间冲过阈值造成误判
		long wdDelta = lastWatchdogMs == 0L ? 0L : Math.min(1000L, Math.max(0L, wdNow - lastWatchdogMs));
		lastWatchdogMs = wdNow;

		if (Dungeon.hero != null && Dungeon.hero.isAlive() && !Game.switchingScene()) {
			long stall = wdNow - Actor.lastActionTime();
			Actor stalled = Actor.currentActor();
			//cur == null 也算"引擎没有停在英雄身上"：正常模式下唤醒闸会放行，
			//但挂起/中断残留时线程可能再也不会醒来，英雄同样永远拿不回 ready。
			boolean foreignActor = stalled != Dungeon.hero;
			//英雄"卡住"的签名（不要求 current 一定是英雄——引擎停在 null/别的 actor 上，英雄也可能被挂死）：
			boolean heroParked = !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& !Dungeon.hero.ready
					&& (Dungeon.hero.curAction == null
						|| !(Dungeon.hero.curAction instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move)
						//2026-11-08 玩家口径：走路也能卡死（精灵收不了尾、sprite.wait 永不被 notify，
						//右边一直转圈）—— 原判据把 Move 一律排除，这类卡死看门狗永远不响。
						//精灵真的还在迈步才算正常；再兜 20 秒上限，长距离走路也拦不住它。
						|| Dungeon.hero.sprite == null
						|| !Dungeon.hero.sprite.isMoving
						|| stall > 20000L);

			//真实时间兜底：心跳可能被别的 actor/演出持续刷新，而英雄本身一直 ready=false。
			//合法的不可操作状态：等玩家输入、长按休息（resting 期间 ready 恒 false）、观察者/地牢之弈、
			//狂暴自动战斗、瘫痪自动回合、弹窗/黑幕/暗影步过场、正在播 attack/operate 收尾动画、以及正常的走路迈步。
			boolean autoDriven = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
					|| Dungeon.hero.resting
					|| com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.inAnyBerserk(Dungeon.hero)
					|| Dungeon.hero.paralysed > 0
					|| interfaceBlockingHero();
			boolean finishingAnim = Dungeon.hero.sprite != null
					&& Dungeon.hero.sprite.awaitingCompletionAnim();
			boolean walking = Dungeon.hero.curAction instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move
					&& Dungeon.hero.sprite != null && Dungeon.hero.sprite.isMoving;
			if (Dungeon.hero.ready || autoDriven || finishingAnim || walking) {
				heroStuckMs = 0L;
			} else {
				heroStuckMs += wdDelta;
			}

			//===== 快速停车自愈（2026-11-16）=====
			//签名：引擎停在英雄身上、英雄 ready=false、curAction=null，且没有收尾动画/界面阻塞。
			//典型来源：背包/窗口用物品（吃/喝/读）后动画完成事件被抢断，或方向键输入点到不可选取格
			//（handle 未派发动作却把 ready 置 false）。这是纯逻辑停车，不该白冻 5 秒再报 CrashDump。
			//心跳停 >1.2 秒即恢复，只写 Engine 日志；5/8 秒 CrashDump 看门狗继续作为最后兜底。
			boolean parkedNoAction = !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
					&& !Actor.suspended
					&& stalled == Dungeon.hero
					&& !Dungeon.hero.ready
					&& Dungeon.hero.curAction == null
					&& !Dungeon.hero.resting
					&& Dungeon.hero.paralysed == 0
					&& !interfaceBlockingHero()
					&& !walking;
			// Time spent reading a menu or choosing a target is not a stalled action.
			if (!parkedNoAction) {
				heroParkSinceMs = 0L;
			} else {
				if (heroParkSinceMs == 0L || heroParkSinceMs > wdNow) heroParkSinceMs = wdNow;
				// The generic 5 s watchdog must not count that idle time either.
				stall = Math.min(stall, wdNow - heroParkSinceMs);
			}
			long parkHeartbeatDead = stall;
			//收尾动画超过 3 秒仍未播完 = 动画更新/回调已丢（正常 attack/operate 远小于 3 秒），
			//不能再被 finishingAnim 挡住自愈，否则会一直卡到 5 秒 CrashDump。
			boolean stuckFinishingAnim = finishingAnim && parkHeartbeatDead > 3000L;
			parkedNoAction = parkedNoAction && (!finishingAnim || stuckFinishingAnim);
			if (parkedNoAction && parkHeartbeatDead > 1200L) {
				com.watabou.utils.DeviceCompat.log("Engine", "PARK-RECOVER 英雄停车 " + parkHeartbeatDead
						+ "ms（ready=false/cur=null，无收尾动画）→ 恢复 ready 并唤醒引擎"
						+ " processing=" + Actor.processing()
						+ " executing=" + Actor.isExecutingAction()
						+ " pos=" + Dungeon.hero.pos + " depth=" + Dungeon.depth);
				//先复位卡住的动画/位移动画，再解开停车，避免下一轮又等回同一个 sprite
				com.shatteredpixel.shatteredpixeldungeon.utils.SelfHeal.repairStuckMotion(stalled, "park-recover");
				if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.idle();
				Actor.clearCurrent();
				Actor.keepActorThreadAlive = true;
				if (actorThread != null && actorThread.isAlive()) actorThread.interrupt();
				Actor.beat();
				Dungeon.hero.curAction = null;
				Dungeon.hero.ready = true;
				GameScene.ready();
				heroStuckMs = 0L;
				wakeBlocked = false;
			}
			//(1) 挂起标志残留：回撤/切场景异常后 suspended 永久 true，GameScene 不再启动/唤醒线程，
			//    表现正是「渲染照常、左侧 BusyIndicator 一直转、任何操作无效」。10 秒还解不开就强制复位。
			else if (Actor.suspended
					&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					//地牢对弈战斗（2026-11-24 修切屏）：战斗阶段引擎每 40ms 推进一次，
					//心跳停 10 秒必是切屏/挂起残留冻死了引擎（hero.ready 已被 heroAct 置真，
					//heroStuckMs 判据在战斗阶段永远不涨），按心跳兜底强制解卡
					&& (heroStuckMs > 10000L || (chessBattle && stall > 10000L))) {
				com.shatteredpixel.shatteredpixeldungeon.utils.CrashDump.report("engine-suspended",
						"suspended stuck=" + heroStuckMs + "ms → force resume"
								+ " processing=" + Actor.processing()
								+ " executing=" + Actor.isExecutingAction()
								+ " hero[ready=" + Dungeon.hero.ready
								+ ", cur=" + (Dungeon.hero.curAction == null ? "null" : Dungeon.hero.curAction.getClass().getName())
								+ ", para=" + Dungeon.hero.paralysed
								+ ", pos=" + Dungeon.hero.pos
								+ "] depth=" + Dungeon.depth);
				//2026-11-10 自愈：先复位卡住的 sprite.isMoving（动画收尾丢失时线程会永久停在
				//sprite.wait()，只清 current 下一轮还会等回同一个 sprite），再解挂起/唤醒线程。
				com.shatteredpixel.shatteredpixeldungeon.utils.SelfHeal.repairStuckMotion(stalled, "engine-suspended");
				Actor.suspended = false;
				Actor.clearCurrent();
				Actor.keepActorThreadAlive = true;
				if (actorThread != null && actorThread.isAlive()) actorThread.interrupt();
				Actor.beat();
				if (!Dungeon.hero.ready) {
					Dungeon.hero.curAction = null;
					Dungeon.hero.ready = true;
					GameScene.ready();
				}
				heroStuckMs = 0L;
				wakeBlocked = false;
				com.watabou.utils.DeviceCompat.log("Engine", "STALL 引擎挂起残留 10s → 强制解除 suspended 并唤醒线程");
			}
			//(2) 心跳停 >5 秒且引擎/英雄确实卡住；或者心跳被持续刷新、但英雄已连续 8 秒不可操作。
			//注意排除界面阻塞（窗口/选择器/黑幕）：窗口开着时英雄 ready=false 是合法等待，
			//不能当作卡死报 CrashDump（否则玩家开着窗口挂机也会落一份"崩溃"日志）。
			else if (!Actor.suspended
					&& !interfaceBlockingHero()
					&& ((wakeBlocked && stall > 5000L && (foreignActor || heroParked))
						|| (heroStuckMs > 8000L && heroParked)
						//地牢对弈战斗（2026-11-24 修切屏）：正常战斗中引擎心跳恒在（40ms 一推），
						//心跳停 10 秒 = 引擎被冻死（切屏残留/唤醒丢失），强制清 current 并唤醒线程，
						//否则战斗结算后永远停在 BATTLE 阶段，玩家点什么都不响应
						|| (chessBattle && stall > 10000L))) {
				long stuckBeforeReset = heroStuckMs;
				com.shatteredpixel.shatteredpixeldungeon.utils.CrashDump.report("engine-freeze",
						"stall=" + stall + "ms heroStuck=" + stuckBeforeReset + "ms wakeBlocked=" + wakeBlocked
								+ " processing=" + Actor.processing()
								+ " executing=" + Actor.isExecutingAction()
								+ " suspended=" + Actor.suspended
								+ " cur=" + (stalled == null ? "null" : stalled.getClass().getName())
								+ " heroParked=" + heroParked
								+ " hero[ready=" + Dungeon.hero.ready
								+ ", cur=" + (Dungeon.hero.curAction == null ? "null" : Dungeon.hero.curAction.getClass().getName())
								+ ", cd=" + Dungeon.hero.cooldown()
								+ ", resting=" + Dungeon.hero.resting
								+ ", para=" + Dungeon.hero.paralysed
								+ ", pos=" + Dungeon.hero.pos
								+ "] depth=" + Dungeon.depth);
				//2026-11-10 自愈：动画收尾丢失时 isMoving 会永久为 true，先复位再由下方唤醒线程。
				com.shatteredpixel.shatteredpixeldungeon.utils.SelfHeal.repairStuckMotion(stalled, "engine-freeze");
				//复位卡死的 attack/operate 收尾动画：只清 current/ready 而不复位动画，下一轮会继续等同一个 sprite。
				if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.idle();
				Actor.clearCurrent();
				Actor.keepActorThreadAlive = true;
				if (actorThread != null && actorThread.isAlive()) actorThread.interrupt();
				Actor.beat();
				if (heroParked) {
					//英雄停摆：清掉收不了尾的动作并放回 ready，否则下一轮仍会卡在同一处。
					//GameScene.ready() 同时复位点格监听/快捷栏/指示器，保证 UI 立刻可操作。
					Dungeon.hero.curAction = null;
					Dungeon.hero.ready = true;
					GameScene.ready();
				}
				heroStuckMs = 0L;
				wakeBlocked = false;
				com.watabou.utils.DeviceCompat.log("Engine", "STALL " + (heroParked ? "英雄停摆" : "引擎停在非英雄 actor 上") + " " + stall
						+ "ms (heroStuck=" + stuckBeforeReset + "ms) → 清 current 并唤醒 cur="
						+ (stalled == null ? "null" : stalled.getClass().getSimpleName()));
			}
		} else {
			heroStuckMs = 0L;
			heroParkSinceMs = 0L;
		}

		//===== 真实时间节拍（2026-10-25）=====
		//演出延时（古神终局的血字/升柱）过去走 addDelayed = 游戏回合，玩家不动就永远不触发。
		//这里每帧推进真实秒数；有任务到点就放行唤醒闸 —— 引擎此时多半正停在英雄身上等输入，
		//不放行的话投进去的 VFX actor 永远轮不到（这正是"演出开始后整局定格"的成因）。
		if (Actor.tickRealtime()) wakeBlocked = false;

		//诊断：每秒打一行守卫的输入与结论。卡住时直接看 processing/executing 谁真、谁在当 current。
		//⚠️这行跑在**渲染线程**上（update），每行都要 logcat + flush，卡顿排查（2026-10-07）时按 debugLog 关掉。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugLog){
			spectLogT -= Game.elapsed;
			if (spectLogT <= 0f){
				spectLogT = 1f;
				com.watabou.utils.DeviceCompat.log("Spectator", "wake block=" + wakeBlocked
						+ " processing=" + Actor.processing()
						+ " executing=" + Actor.isExecutingAction()
						+ " suspended=" + Actor.suspended
						+ " cur=" + (Actor.currentActor() == null ? "null" : Actor.currentActor().getClass().getSimpleName())
						+ " " + com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugState());
			}
		}

		//卡死兜底（只在观察者模式）：闸门 1/2 是「AI 的动作卡住了、收不了尾」，第三道闸门是正常等玩家按键，
		//所以只认前两道 —— 那样既不会误伤「等你按下一回合」，也不会漏掉真焊死。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && spectStall != null) {
			//「线程停车、身上却还挂着一个非 Move 动作收不了尾」—— 这是"动画完成事件丢失"
			//（BUG 066 死区1）的现场签名，也就是本兜底真正要治的那一类；单独拎出来给瞬时自愈用。
			//（另一道闸门 isExecutingAction 不并进来：那里面含"正在等精灵移动结束"的合法等待，
			// 长位移动画不该被瞬时自愈打断，它有自己的中断恢复路径和 8 秒硬兜底。）
			boolean parkedWithAction = Dungeon.hero.curAction != null
					&& !Dungeon.hero.ready
					&& !(Dungeon.hero.curAction instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move);
			boolean hardBlock = Actor.isExecutingAction() || parkedWithAction;

			if (hardBlock && !Actor.suspended && Dungeon.hero.isAlive()) {
				spectStallT += Game.elapsed;
			} else {
				spectStallT = 0f;
			}

			if (spectStallT > 1.5f) {   //撑过 1.5 秒才上图，正常动作一闪而过就不显示
				spectStall.visible = true;
				spectStall.text("执行=" + Actor.isExecutingAction()
						+ " 动作=" + (Dungeon.hero.curAction == null ? "null" : Dungeon.hero.curAction.getClass().getSimpleName())
						+ " 就绪=" + Dungeon.hero.ready
						+ " 卡=" + (int)spectStallT + "s\n"
						+ com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugState());
				spectStall.measure();
			} else {
				spectStall.visible = false;
			}

			if (spectStallT >= 8f) {    //8 秒还没自己恢复：动手解开，免得玩家只能退出重进
				spectStallT = 0f;
				if (Dungeon.hero.curAction != null
						&& !(Dungeon.hero.curAction instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction.Move)) {
					Dungeon.hero.curAction = null;
					Dungeon.hero.ready = true;
				}
				Actor.keepActorThreadAlive = true;
				if (actorThread != null && actorThread.isAlive()) actorThread.interrupt();
				Actor.beat();
				com.watabou.utils.DeviceCompat.log("Spectator", "STALL 自动解开 executing="
						+ Actor.isExecutingAction() + " cur=" + (Actor.currentActor() == null ? "null" : Actor.currentActor().getClass().getSimpleName()));
			} else if (parkedWithAction) {
				//【2026-10-08 新增·瞬时自愈】玩家报「出现灵壤守卫时有极大概率卡」——
				// 卡的本质还是 BUG 066 死区1：非 Move 动作靠精灵的"动画完成事件"收尾，
				// 事件一丢（被覆盖 / idle() 打断 / 残留 animCallback 劫持）就永远收不了尾，
				// 世界被唤醒闸冻结，只能等上面 8 秒那条硬兜底 —— 白冻一局。
				// 这里加一条**判据精确**的即时解开（两条同真才算完成事件确实回不来了）：
				//   ① 引擎心跳停了 >1.2s：Actor.lastActionTime 每次 act() 都刷新。正常跑图/打斗
				//      每一步每一刀都在 beat；只有「线程真停车 + 没有任何行动」才会死这么久。
				//      （正常等玩家按「下一回合」时 curAction==null，根本进不了 hardBlock 分支。）
				//   ② 精灵身上**没有**正在播的 attack/operate 收尾动画：只要还在播，完成事件
				//      一定会来（非循环动画必然播完），该等它 —— 覆盖慢帧 / 长攻击动画。
				// 命中 → 走与 8 秒块完全相同的解开流程，把「白冻 8 秒」压成一帧。
				long hbDead = System.currentTimeMillis() - Actor.lastActionTime();
				boolean animWait = Dungeon.hero.sprite != null && Dungeon.hero.sprite.awaitingCompletionAnim();
				if (hbDead > 1200L && !animWait) {
					spectStallT = 0f;
					com.watabou.utils.DeviceCompat.log("Spectator", "STALL 瞬时自愈（心跳停"
							+ hbDead + "ms 且无收尾动画）动作="
							+ (Dungeon.hero.curAction == null ? "null" : Dungeon.hero.curAction.getClass().getSimpleName()));
					Dungeon.hero.curAction = null;
					Dungeon.hero.ready = true;
					Actor.keepActorThreadAlive = true;
					if (actorThread != null && actorThread.isAlive()) actorThread.interrupt();
					Actor.beat();
				}
			}
		}

		//===== 时间领主进房保底（2026-10-11，非观察者模式也生效）：=====
		//玩家口径「进入BOSS房间后BOSS长时间无响应、不发起攻击（卡关）」。看门狗跑在渲染线程，
		//引擎被唤醒闸焊死（停在某个 actor 上）时依然有效；判据与动作见 TimeLord.tickFailsafe。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.tickFailsafe( Game.elapsed );

		if (!Actor.suspended && !wakeBlocked && Dungeon.hero.isAlive()) {
			if (actorThread == null || !actorThread.isAlive()) {
				
				actorThread = new Thread() {
					@Override
					public void run() {
						Actor.process();
					}
				};

				//if cpu cores are limited, game should prefer drawing the current frame
				if (Runtime.getRuntime().availableProcessors() == 1) {
					actorThread.setPriority(Thread.NORM_PRIORITY - 1);
				}
				actorThread.setName("SHPD Actor Thread");
				Thread.currentThread().setName("SHPD Render Thread");
				Actor.keepActorThreadAlive = true;
				actorThread.start();
			} else if (chessBattle || notifyDelay <= 0f) {
				// Chess drives real-time turns even when scaled animation time is paused.
				if (chessBattle) notifyDelay = 1/60f;
				else notifyDelay += 1/60f;
				synchronized (actorThread) {
					actorThread.notify();
				}
			}
		}

		if (Dungeon.hero.ready && Dungeon.hero.paralysed == 0) {
			log.newLine();
		}

		if (updateTags){
			tagAttack = attack.active;
			tagLoot = loot.visible;
			tagAction = action.visible;
			tagResume = resume.visible;

			layoutTags();

		} else if (tagAttack != attack.active ||
				tagLoot != loot.visible ||
				tagAction != action.visible ||
				tagResume != resume.visible) {

			boolean tagAppearing = (attack.active && !tagAttack) ||
									(loot.visible && !tagLoot) ||
									(action.visible && !tagAction) ||
									(resume.visible && !tagResume);

			tagAttack = attack.active;
			tagLoot = loot.visible;
			tagAction = action.visible;
			tagResume = resume.visible;

			//if a new tag appears, re-layout tags immediately
			//otherwise, wait until the hero acts, so as to not suddenly change their position
			if (tagAppearing)   layoutTags();
			else                tagDisappeared = true;

		}

		//地牢之弈：战斗中/结算后禁止点格（准备阶段才允许布置）；正常游玩仍按 hero.ready。
		cellSelector.enable(Dungeon.hero.ready
				&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.blocksInput());

		if (!toDestroy.isEmpty()) {
			for (Gizmo g : toDestroy) {
				g.destroy();
			}
			toDestroy.clear();
		}
	}

	private static Point lastOffset = null;

	@Override
	public synchronized Gizmo erase (Gizmo g) {
		Gizmo result = super.erase(g);
		if (result instanceof Window){
			lastOffset = ((Window) result).getOffset();
		}
		return result;
	}

	private boolean tagAttack    = false;
	private boolean tagLoot      = false;
	private boolean tagAction    = false;
	private boolean tagResume    = false;

	public static void layoutTags() {

		updateTags = false;

		if (scene == null) return;

		// The standalone chess camera frames the entire board, including the leaderboard.
		boolean standaloneChess = ChessEventLevel.active()
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone();
		//move the camera center up a bit if we're on full UI and it is taking up lots of space
		if (!standaloneChess && scene.inventory != null && scene.inventory.visible
				&& (uiCamera.width < 460 && uiCamera.height < 300)){
			Camera.main.setCenterOffset(0, Math.min(300-uiCamera.height, 460-uiCamera.width) / Camera.main.zoom);
		} else {
			Camera.main.setCenterOffset(0, 0);
		}
		//Camera.main.panTo(Dungeon.hero.sprite.center(), 5f);

		//adjust spacing for elements based on display cutouts
		// We use ALL here as some elements can be a fair but up the side of the screen
		RectF insets = Game.platform.getSafeInsets( PlatformSupport.INSET_ALL );
		insets = insets.scale(1f / uiCamera.zoom);

		boolean tagsOnLeft = SPDSettings.flipTags();
		float tagWidth = Tag.SIZE + (tagsOnLeft ? insets.left : insets.right);
		float tagLeft = tagsOnLeft ? 0 : uiCamera.width - tagWidth;

		float y = SPDSettings.interfaceSize() == 0 ? scene.toolbar.top()-2 : scene.status.top()-2;
		if (SPDSettings.interfaceSize() == 0){
			if (tagsOnLeft) {
				scene.log.setRect(tagWidth, y, uiCamera.width - tagWidth - insets.right, 0);
			} else {
				scene.log.setRect(insets.left, y, uiCamera.width - tagWidth - insets.left, 0);
			}
		} else {
			if (tagsOnLeft) {
				scene.log.setRect(tagWidth, y, 160 - tagWidth, 0);
			} else {
				scene.log.setRect(insets.left, y, 160 - insets.left, 0);
			}
		}

		float pos = scene.toolbar.top();
		if (tagsOnLeft && SPDSettings.interfaceSize() > 0){
			pos = scene.status.top();
		}

		if (scene.tagAttack){
			scene.attack.setRect( tagLeft, pos - Tag.SIZE, tagWidth, Tag.SIZE );
			scene.attack.flip(tagsOnLeft);
			pos = scene.attack.top();
		}

		if (scene.tagLoot) {
			scene.loot.setRect( tagLeft, pos - Tag.SIZE, tagWidth, Tag.SIZE );
			scene.loot.flip(tagsOnLeft);
			pos = scene.loot.top();
		}

		if (scene.tagAction) {
			scene.action.setRect( tagLeft, pos - Tag.SIZE, tagWidth, Tag.SIZE );
			scene.action.flip(tagsOnLeft);
			pos = scene.action.top();
		}

		if (scene.tagResume) {
			scene.resume.setRect( tagLeft, pos - Tag.SIZE, tagWidth, Tag.SIZE );
			scene.resume.flip(tagsOnLeft);
		}
	}

	//顶部 UI 带（状态栏那一行）的高度：状态栏自身 height 恒为 0（内容由子节点撑开），
	//所以这里用一个保守常量把它盖住，免得天赋按钮被摆到状态栏上
	private static final float TOP_UI_BAND = 40f;

	/** 底部工具栏整条 + 其上方叠出的拾取/物品信息条带（四个指示器就叠在这一段里）；无工具栏时返回 null */
	public static RectF talentToolbarBand() {
		if (scene == null || scene.toolbar == null) return null;
		float raise = Toolbar.TALENT_BTN_RAISE;
		return new RectF(scene.toolbar.left(), scene.toolbar.top() - raise,
				scene.toolbar.right(), scene.toolbar.bottom());
	}

	/**
	 * 天赋按钮自由摆放的「UI 禁区」（uiCamera 坐标）。
	 * 供 ui/TalentQuickButton 拖动落位时做合法性判定：按钮矩形与列表任一项相交即视为非法。
	 * 每次调用按当前可见的 UI 重新计算，调用方持有返回的列表（无 UI/无场景时返回空列表）。
	 */
	public static ArrayList<RectF> talentForbiddenRects() {
		ArrayList<RectF> out = new ArrayList<>();
		if (scene == null || uiCamera == null) return out;

		//1) 底部工具栏整条 + 其上方叠出的拾取/物品信息条带（四个指示器就叠在这一段里）
		RectF band = talentToolbarBand();
		if (band != null) out.add(band);

		//2) 顶部 UI 带：状态栏 + 安全区上边距
		float insetTop = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL).scale(1f / uiCamera.zoom).top;
		out.add(new RectF(0, 0, uiCamera.width, insetTop + TOP_UI_BAND));

		//3) 四个指示器（攻击/拾取/动作/继续）：可见时各自占一格
		if (scene.tagAttack && scene.attack != null) {
			out.add(new RectF(scene.attack.left(), scene.attack.top(), scene.attack.right(), scene.attack.bottom()));
		}
		if (scene.tagLoot && scene.loot != null) {
			out.add(new RectF(scene.loot.left(), scene.loot.top(), scene.loot.right(), scene.loot.bottom()));
		}
		if (scene.tagAction && scene.action != null) {
			out.add(new RectF(scene.action.left(), scene.action.top(), scene.action.right(), scene.action.bottom()));
		}
		if (scene.tagResume && scene.resume != null) {
			out.add(new RectF(scene.resume.left(), scene.resume.top(), scene.resume.right(), scene.resume.bottom()));
		}

		//4) 首领血条 / 小队血条：可见时同样算 UI，不该被按钮压住
		if (scene.boss != null && scene.boss.visible) {
			out.add(new RectF(scene.boss.left(), scene.boss.top(), scene.boss.right(), scene.boss.bottom()));
		}
		if (scene.squad != null && scene.squad.visible) {
			out.add(new RectF(scene.squad.left(), scene.squad.top(), scene.squad.right(), scene.squad.bottom()));
		}

		return out;
	}
	
	@Override
	protected void onBackPressed() {
		//2026-10-25 魅力「榨干」：黑屏演出期间禁止打开游戏菜单/返回操作
		if (com.shatteredpixel.shatteredpixeldungeon.ui.BlackoutOverlay.active()
				|| com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.active()) return;
		if (!cancel()) {
			add( new WndGame() );
		}
	}

	public void addCustomTile( CustomTilemap visual){
		customTiles.add( visual.create() );
		// 矿洞地板不透明，氛围层需在它之后、轨道和脆弱地面之前。
		if (atmosphere != null && visual instanceof DeathCaveOverlay
				&& ((DeathCaveOverlay) visual).isFloor()) {
			customTiles.addToFront(atmosphere);
		}
	}

	public void addCustomTerrain(CustomTilemap visual){
		customTerrain.add( visual.create() );
	}

	public void addCustomWall( CustomTilemap visual){
		customWalls.add( visual.create() );
	}

	/**
	 * 传奇天赋·鼠符咒：雕像复活后重建全部自定义贴图。
	 * 老鼠雕像格（CUSTOM_DECO）已改为普通地面，需要销毁并按新地图重建三层自定义贴图，
	 * 否则旧 Tilemap 数据仍会画出已消失的雕像视觉。
	 */
	public static void refreshCustomTiles() {
		GameScene scene = (GameScene) ShatteredPixelDungeon.scene();
		if (scene == null || Dungeon.level == null) return;
		//销毁并重建：装饰层（雕像本体）/地形层（石像贴图）/墙体层（雕像顶檐）
		if (scene.atmosphere != null && scene.atmosphere.parent == scene.customTiles) {
			scene.customTiles.remove(scene.atmosphere);
			scene.terrain.insertAt(scene.terrain.indexOf(scene.customTiles), scene.atmosphere);
		}
		scene.customTiles.destroy();
		scene.customTiles = new Group();
		//⚠ 不能 terrain.add()：那会把地板/轨道覆盖层追加到 terrainFeatures（植物/陷阱）之后，
		//导致死亡洞窟踩脆弱地块刷新后地板盖住陷阱与部分水体（2026-11-19 修复）。
		//customTiles 在 create() 中的原层级是 tiles 之后、visualGrid 之前，重建后必须插回该位置。
		int tileIndex = scene.terrain.indexOf(scene.visualGrid);
		if (tileIndex < 0) tileIndex = scene.terrain.indexOf(scene.terrainFeatures);
		if (tileIndex >= 0) {
			scene.terrain.insertAt(tileIndex, scene.customTiles);
		} else {
			scene.terrain.add(scene.customTiles);
		}
		for (CustomTilemap visual : Dungeon.level.customTiles) {
			scene.addCustomTile(visual);
		}

		scene.customTerrain.destroy();
		scene.customTerrain = new Group();
		scene.terrain.add(scene.customTerrain);
		for (CustomTilemap visual : Dungeon.level.customTerrain) {
			scene.customTerrain.add( visual.create() );
		}

		scene.customWalls.destroy();
		scene.customWalls = new Group();
		//⚠ 不能 scene.add()：那会把墙体层追加到 UI（状态栏/工具栏）之后，导致地图盖住 UI。
		// 插回原来 customWalls 所在的位置（walls 之后、levelWallVisuals 之前）。
		int wallIndex = scene.indexOf(scene.levelWallVisuals);
		if (wallIndex < 0) wallIndex = scene.indexOf(scene.wallBlocking);
		if (wallIndex >= 0) {
			scene.customWalls.parent = scene;
			scene.members.add(wallIndex, scene.customWalls);
			scene.length++;
		} else {
			scene.add(scene.customWalls);
		}
		for (CustomTilemap visual : Dungeon.level.customWalls) {
			scene.customWalls.add( visual.create() );
		}
	}

	private void addHeapSprite( Heap heap ) {
		ItemSprite sprite = heap.sprite = (ItemSprite)heaps.recycle( ItemSprite.class );
		sprite.revive();
		sprite.link( heap );
		heaps.add( sprite );
	}
	
	private void addDiscardedSprite( Heap heap ) {
		heap.sprite = (DiscardedItemSprite)heaps.recycle( DiscardedItemSprite.class );
		heap.sprite.revive();
		heap.sprite.link( heap );
		heaps.add( heap.sprite );
	}
	
	private void addBlobSprite( final Blob gas ) {
		if (gas.emitter == null) {
			gases.add( new BlobEmitter( gas ) );
		}
	}
	
	/**
	 * 建精灵并把怪挂进 mobs 层。
	 *
	 * ⚠不持场景锁（2026-11-02，绿蟑螂分裂瞬间卡死排查）：这里原来整个方法是 synchronized，
	 * 即「持 scene 锁 → 再拿 mobs 组锁」。渲染线程每帧在 mobs.update()（持组锁）里跑
	 * Tweener/动画回调，回调若再进任何一个 synchronized 场景方法就要 scene 锁 —— 与这条
	 * 相反的持锁顺序同时成立时双方互等，渲染线程被焊死（看门狗也跑在渲染线程上，
	 * 所以连 dump 都写不出来，表现就是分裂那一瞬间整局定格）。
	 * 本方法碰到的共享状态只有 mobs 这个 Group（自身方法已 synchronized）和只读的
	 * heroFOV，根本不需要 scene 锁；与 sortMobSprites 去场景锁是同一条理由。
	 */
	private void addMobSprite( Mob mob ) {
		//坐标兜底（2026-10-31）：坏坐标的怪不再让整局读档崩在 heroFOV[mob.pos]。
		//正常流程不会走到这里（Char.move / Level.restore 已各自拦下并修复坐标）。
		if (mob.pos < 0 || mob.pos >= Dungeon.level.length()) {
			com.watabou.utils.DeviceCompat.log( "MobPos", "skip sprite "
					+ mob.getClass().getSimpleName() + " pos=" + mob.pos );
			return;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& !(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
			mob.ensurePokeProfile();
			mob.ensureWildTraitTicker();
		}
		CharSprite sprite = mob.sprite();
		//惊天大变（观察者防守）：上帝视角下怪物对玩家可见，sees() 非该模式恒 false，原逻辑零变化
		sprite.visible = sprite.visibleOutOfFFOV || Dungeon.level.heroFOV[mob.pos]
				|| (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active() && mob.chessUnit != null)
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(mob.pos)
				|| mob.buff(Revealed.class) != null;
		mobs.add( sprite );
		sprite.link( mob );
		sortMobSprites();
	}

	//ensures that mob sprites are drawn from top to bottom, in case of overlap
	@SuppressWarnings({"rawtypes"})
	public static void sortMobSprites(){
		if (scene != null){
			//只依赖 mobs Group 自身的锁（Group.sort 为 synchronized）。
			//禁止在此加 synchronized(scene)：渲染线程会在 mobs.update()（持 mobs 锁）
			//遍历中经 Tweener 回调进入本方法，若再等 scene 锁，会与 actor 线程
			//GameScene.add→addMobSprite（持 scene 锁等 mobs 锁）形成 ABBA 死锁
			//（表现为观察者模式怪物分裂/召唤瞬间游戏整体冻结）。
			scene.mobs.sort(new Comparator() {
				@Override
				public int compare(Object a, Object b) {
					//elements that aren't visual go to the end of the list
					if (a instanceof Visual && b instanceof Visual) {
						return (int) Math.signum((((Visual) a).y + ((Visual) a).height())
								- (((Visual) b).y + ((Visual) b).height()));
					} else if (a instanceof Visual){
						return -1;
					} else if (b instanceof Visual){
						return 1;
					} else {
						return 0;
					}
				}
			});
		}
	}
	
	private synchronized void prompt( String text ) {
		
		if (prompt != null) {
			prompt.killAndErase();
			toDestroy.add(prompt);
			prompt = null;
		}
		
		if (text != null) {
			Toast.nextTextSize( com.watabou.utils.DeviceCompat.isAndroid() && text.length() > 10 ? 6 : 8 );
			prompt = new Toast( text ) {
				@Override
				protected void onClose() {
					cancel();
				}
			};
			prompt.camera = uiCamera;
			prompt.setPos( (uiCamera.width - prompt.width()) / 2, uiCamera.height - 60 );

			if (inventory != null && inventory.visible && prompt.right() > inventory.left() - 10){
				prompt.setPos(inventory.left() - prompt.width() - 10, prompt.top());
			}

			add( prompt );
		}
	}
	
	private void showBanner( Banner banner ) {
		banner.camera = uiCamera;

		float offset = Camera.main.centerOffset.y;
		banner.x = align( uiCamera, (uiCamera.width - banner.width) / 2 );
		banner.y = align( uiCamera, (uiCamera.height - banner.height) / 2 - 32 - offset );

		addToFront( banner );
	}

	/** 机甲形态剩余5回合：屏幕中央"能量将耗尽"警告（淡红宽横线 + 大字闪烁3次后消失） */
	public static void showMechDepletedWarning(){
		if (scene == null) return;
		scene.addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.MechDepletedWarning( uiCamera.width, uiCamera.height ) );
	}

	/** 12挑战「黑暗降临」：屏幕中央提示横幅（近黑半透明框 + 暗紫大字，由小放大后淡出） */
	public static void showDarknessBanner( String message ){
		GameScene current = scene;
		if (current == null) return;
		// Hero.act 在行动线程触发，横幅的文字排版需要留在渲染线程。
		Game.runOnRenderThread(() -> {
			if (scene != current) return;
			current.addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.DarknessBanner( uiCamera.width, uiCamera.height, message ) );
		});
	}

	/** 变怪物挑战·僵尸来袭：屏幕中央"一大波僵尸即将来袭"横幅（淡灰透明实心框 + 红色大字，由小放大后淡出） */
	public static void showZombieWaveBanner(){
		if (scene == null) return;
		scene.addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.ZombieWaveBanner( uiCamera.width, uiCamera.height ) );
	}

	/** 最终之地：古神死后全屏血字「终局？」（含滴血粒子与输入拦截，约2.9秒后自动消失）。 */
	public static void showFinaleQuestion(){
		if (scene == null) return;
		//演出期间全屏拦截输入：先把背包等窗口关掉，避免窗口按钮被拦截层盖住导致"卡UI"。
		hideAllWindows();
		scene.addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.FinaleQuestionBanner( uiCamera.width, uiCamera.height ) );
	}

	/** 传说天赋「赌徒」/惊喜种子「大奖」：屏幕空间完整演出（中央大字闪烁 + 金币雨 + 金币飞入背包 + 持续入账） */
	public static void showJackpot( int gold ){
		if (scene == null) return;
		scene.addToFront( new com.shatteredpixel.shatteredpixeldungeon.ui.JackpotEffect( uiCamera.width, uiCamera.height, gold ) );
	}
	
	// -------------------------------------------------------
	
	public static void add( Blob gas ) {
		Actor.add( gas );
		if (scene != null) {
			scene.addBlobSprite( gas );
		}
	}
	
	public static void add( Heap heap ) {
		if (scene != null) {
			//heaps that aren't added as part of levelgen don't count for exploration bonus
			heap.autoExplored = true;
			scene.addHeapSprite( heap );
		}
	}
	
	public static void discard( Heap heap ) {
		if (scene != null) {
			scene.addDiscardedSprite( heap );
		}
	}
	
	public static void add( Mob mob ) {
		add( mob, 0);
	}

	public static void addSprite( Mob mob ) {
		if (scene != null) scene.addMobSprite( mob );
	}

	/**
	 * 装饰性精灵（不加入 Actor 队列 / Dungeon.level.mobs，不参与碰撞与选取）：
	 * 时间之钟的镜像分身等纯视觉对象；按角色精灵层同组渲染并参与 y 排序。
	 * 锁语义与 addMobSprite 一致（scene → mobs；sortMobSprites 内不加 scene 锁，无 ABBA）。
	 */
	public static void addDecorationSprite( com.watabou.noosa.MovieClip sprite ) {
		if (scene != null) {
			scene.addDecorationSpriteInternal( sprite );
		}
	}

	private synchronized void addDecorationSpriteInternal( com.watabou.noosa.MovieClip sprite ) {
		mobs.add( sprite );
		sortMobSprites();
	}
	
	public static void add( Mob mob, float delay ) {
		Dungeon.level.mobs.add( mob );
		//mobs added on partial turns wait until next full turn to act
		delay = (float)Math.ceil(Actor.now() + delay) - Actor.now();
		if (scene != null) {
			scene.addMobSprite(mob);
			Actor.addDelayed(mob, delay);
			mob.spendToWhole();
		}
		//召唤物戒指：新召唤物生成时挂上生命光环与脱战恢复（非召唤物零影响）
		com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned( mob );
	}
	
	public static void add( EmoIcon icon ) {
		scene.emoicons.add( icon );
	}
	
	public static void add( CharHealthIndicator indicator ){
		if (scene != null) scene.healthIndicators.add(indicator);
	}

	//木偶头顶伤害数字：加入世界坐标层 statuses（随场景重建由木偶自行重挂）
	public static void add( com.shatteredpixel.shatteredpixeldungeon.ui.PuppetDamageIndicator indicator ){
		if (scene != null) scene.statuses.add( indicator );
	}

	//死亡洞窟·地牢对弈：棋子头顶星级标签（世界坐标层，随场景重建由 GameScene 补挂）
	public static void add( com.shatteredpixel.shatteredpixeldungeon.ui.ChessStarIndicator indicator ){
		if (scene != null) scene.statuses.add( indicator );
	}
	
	public static void add( CustomTilemap t, boolean wall ){
		if (scene == null) return;
		if (wall){
			scene.addCustomWall(t);
		} else {
			scene.addCustomTile(t);
		}
	}
	
	public static void addWaterBackdrop( Gizmo visual ) {
		if (scene != null && scene.waterBackdrop != null && visual != null && visual.parent != scene.waterBackdrop) {
			scene.waterBackdrop.add( visual );
		}
	}

	public static void swapWaterTexture( final String tex ) {
		Game.runOnRenderThread(() -> {
			if (scene != null && scene.water != null && tex != null && Dungeon.level != null) {
				scene.water.texture( tex );
				scene.water.texture.wrap( com.watabou.glwrap.Texture.REPEAT, com.watabou.glwrap.Texture.REPEAT );
				scene.water.size( Dungeon.level.width() * DungeonTilemap.SIZE, Dungeon.level.height() * DungeonTilemap.SIZE );
			}
		});
	}

	public static void effect( Gizmo effect ) {
		if (scene != null) scene.effects.add( effect );
	}

	/** 地面特效层：角色之下（魔法阵等）。 */
	public static void floorEffect( Gizmo effect ) {
		if (scene != null) scene.floorEffects.add( effect );
	}

	/** 半透明陷阱残影专用：进「地面之上、角色之下」那一层（GameScene.traps）。 */
	public static void addTrapGhost( Visual ghost ) {
		if (scene != null) scene.traps.add( ghost );
	}

	public static void effectOverFog( Gizmo effect ) {
		if (scene != null) scene.overFogEffects.add( effect );
	}
	
	public static CheckedCell checkedCell( int pos, int source ){
		if (scene != null) {
			CheckedCell check = (CheckedCell) scene.checkedCells.recycle(CheckedCell.class);
			check.reset(pos, source);
			return check;
		} else {
			return null;
		}
	}

	/**
	 * 范围标记（带颜色）：玩家自己释放的技能用 {@link TargetedCell#COLOR_PLAYER}（绿色），
	 * 敌方（如 BOSS 落石）用 {@link TargetedCell#COLOR_ENEMY}（红色）。（2026-10-19 用户口径）
	 */
	public static TargetedCell targetedCell(int pos, int color, float delay){
		if (scene != null) {
			TargetedCell cell;
			synchronized (TargetedCell.cells) {
				if (TargetedCell.cells.containsKey(pos)) {
					cell = TargetedCell.cells.get(pos);
					cell.reset(pos, Actor.now()+delay, color);
					return cell;
				}
			}
			cell = (TargetedCell) scene.targetedCells.recycle(TargetedCell.class);
			cell.reset(pos, Actor.now()+delay, color);
			return cell;
		} else {
			return null;
		}
	}

	/** 默认红色标记（敌方）。 */
	public static TargetedCell targetedCell(int pos, float delay){
		return targetedCell(pos, TargetedCell.COLOR_ENEMY, delay);
	}

	public static Ripple ripple( int pos ) {
		if (scene != null) {
			Ripple ripple = (Ripple) scene.ripples.recycle(Ripple.class);
			ripple.reset(pos);
			return ripple;
		} else {
			return null;
		}
	}
	
	public static synchronized SpellSprite spellSprite() {
		return (SpellSprite)scene.spells.recycle( SpellSprite.class );
	}
	
	public static synchronized Emitter emitter() {
		if (scene != null) {
			Emitter emitter = (Emitter)scene.emitters.recycle( Emitter.class );
			emitter.revive();
			return emitter;
		} else {
			return null;
		}
	}

	public static synchronized Emitter floorEmitter() {
		if (scene != null) {
			Emitter emitter = (Emitter)scene.floorEmitters.recycle( Emitter.class );
			emitter.revive();
			return emitter;
		} else {
			return null;
		}
	}
	
	public static FloatingText status() {
		return scene != null ? (FloatingText)scene.statuses.recycle( FloatingText.class ) : null;
	}
	
	public static void pickUp( Item item, int pos ) {
		if (scene != null) scene.toolbar.pickup( item, pos );
	}

	public static void pickUpJournal( Item item, int pos ) {
		if (scene != null) scene.menu.pickup( item, pos );
	}

	/** 移除新手引导箭头（NewbieGuide.complete 调用；幂等） */
	public void removeNewbieGuideArrow(){
		if (newbieGuideArrow != null){
			newbieGuideArrow.killAndErase();
			newbieGuideArrow = null;
		}
	}

	public static void flashForDocument( Document doc, String page ){
		if (scene != null) {
			if (doc == Document.ADVENTURERS_GUIDE){
				if (!page.equals(Document.GUIDE_INTRO)) {
					if (SPDSettings.interfaceSize() == 0) {
						GLog.p(Messages.get(Guidebook.class, "hint_mobile"));
					} else {
						GLog.p(Messages.get(Guidebook.class, "hint_desktop", KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(SPDAction.JOURNAL, ControllerHandler.isControllerConnected()))));
					}
				}
				Dungeon.hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(Guidebook.class, "hint_status"));
			}
			scene.menu.flashForPage( doc, page );
		}
	}

	public static void endIntro(){
		if (scene != null){
			//菜鸟模式融合（2026-11-11）：不再写 intro(false)（KEY_INTRO 作废，教程开关由菜鸟模式统一管）
			//BUG 修复（2026-11-12）：教程 UI 已看过的状态固化为本局标记（随存档持久化），
			//否则场景重建会因 intro() 恒真而把 UI 再藏回去（读档后状态栏/工具栏消失）
			Dungeon.introDone = true;
			scene.add(new Tweener(scene, 2f){
				@Override
				protected void updateValues(float progress) {
					if (progress <= 0.5f) {
						scene.status.alpha(2*progress);
						scene.status.visible = scene.status.active = true;
						scene.toolbar.visible = scene.toolbar.active = false;
						if (scene.inventory != null) scene.inventory.visible = scene.inventory.active = false;
					} else {
						scene.status.alpha(1f);
						scene.status.visible = scene.status.active = true;
						scene.toolbar.alpha((progress - 0.5f)*2);
						scene.toolbar.visible = scene.toolbar.active = true;
						if (scene.inventory != null){
							scene.inventory.visible = scene.inventory.active = true;
							scene.inventory.alpha((progress - 0.5f)*2);
						}
					}
				}
			});
			GameLog.wipe();
			if (SPDSettings.interfaceSize() == 0){
				GLog.p(Messages.get(GameScene.class, "tutorial_ui_mobile"));
			} else {
				GLog.p(Messages.get(GameScene.class, "tutorial_ui_desktop",
						KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(SPDAction.HERO_INFO, ControllerHandler.isControllerConnected())),
						KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(SPDAction.INVENTORY, ControllerHandler.isControllerConnected()))));
			}

			//clear hidden doors, it's floor 1 so there are only the entrance ones
			for (int i = 0; i < Dungeon.level.length(); i++){
				if (Dungeon.level.map[i] == Terrain.SECRET_DOOR){
					Dungeon.level.discover(i);
					discoverTile(i, Terrain.SECRET_DOOR);
				}
			}
		}
	}
	
	public static void updateKeyDisplay(){
		if (scene != null && scene.menu != null) scene.menu.updateKeys();
	}

	public static void showlevelUpStars(){
		if (scene != null && scene.status != null) scene.status.showStarParticles();
	}

	public static void updateAvatar(){
		if (scene != null && scene.status != null) scene.status.updateAvatar();
	}

	public static void resetMap() {
		if (scene != null) {
			scene.tiles.map(Dungeon.level.map, Dungeon.level.width() );
			scene.occlusion.map(Dungeon.level.map, Dungeon.level.width() );
			scene.visualGrid.map(Dungeon.level.map, Dungeon.level.width() );
			scene.terrainFeatures.map(Dungeon.level.map, Dungeon.level.width() );
			scene.raisedTerrain.map(Dungeon.level.map, Dungeon.level.width() );
			scene.walls.map(Dungeon.level.map, Dungeon.level.width() );
		}
		updateFog();
	}

	//updates the whole map
	public static void updateMap() {
		if (scene != null) {
			scene.tiles.updateMap();
			scene.occlusion.updateMap();
			scene.visualGrid.updateMap();
			scene.terrainFeatures.updateMap();
			scene.raisedTerrain.updateMap();
			scene.walls.updateMap();
			updateFog();
		}
	}
	
	public static void updateMap( int cell ) {
		//非本层格直接忽略即可（那一格根本不在画面上）。正常游玩 cell 恒属于当前层，零变化。
		if (!cellOnCurrentLevel( cell )) return;
		if (scene != null) {
			scene.tiles.updateMapCell( cell );
			scene.occlusion.updateMapCell( cell );
			scene.visualGrid.updateMapCell( cell );
			scene.terrainFeatures.updateMapCell( cell );
			scene.raisedTerrain.updateMapCell( cell );
			scene.walls.updateMapCell( cell );
			//update adjacent cells too
			updateFog( cell, 1 );
		}
	}

	/** 该格是否属于「当前显示的这一层」—— 场景层更新前的通用边界闸（口径见 updateMap(int)）。 */
	private static boolean cellOnCurrentLevel( int cell ) {
		return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length();
	}

	public static void plantSeed( int cell ) {
		//同上：布置模式预建其它楼层时，建层种下的种子不是本层的格，别去动当前层的植物层（越界）
		if (!cellOnCurrentLevel( cell )) return;
		if (scene != null) {
			scene.terrainFeatures.growPlant( cell );
		}
	}

	public static void discoverTile( int pos, int oldValue ) {
		if (!cellOnCurrentLevel( pos )) return;
		if (scene != null) {
			scene.tiles.discover( pos, oldValue );
		}
	}
	
	public static void showChessOrMobInfo(Mob mob) {
		show(com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active() && mob.chessUnit != null
				? new com.shatteredpixel.shatteredpixeldungeon.windows.WndChessDetails(mob, false)
				: new WndInfoMob(mob));
	}

	public static void show( Window wnd ) {
		if (scene != null) {
			cancel();

			//If a window is already present (or was just present)
			// then inherit the offset it had
			if (scene.inventory != null && scene.inventory.visible){
				Point offsetToInherit = null;
				for (Gizmo g : scene.members){
					if (g instanceof Window) offsetToInherit = ((Window) g).getOffset();
				}
				if (lastOffset != null) {
					offsetToInherit = lastOffset;
				}
				if (offsetToInherit != null && !offsetToInherit.isZero()) {
					wnd.offset(offsetToInherit);
					wnd.boundOffsetWithMargin(3);
				}
			}

			scene.addToFront(wnd);
		}
	}

	public static boolean showingWindow(){
		if (scene == null) return false;

		for (Gizmo g : scene.members){
			if (g instanceof Window) return true;
		}

		return false;
	}

	/**
	 * 强制关闭当前场景所有窗口（背包/物品详情/对话等）。
	 * 用于古神击杀后的全屏演出：演出期间如果背包还开着，全屏拦截层会把窗口按钮一起挡住，
	 * 玩家表现为"点了没反应 / 卡UI"。演出开始前统一关窗，保证演出结束后界面可正常操作。
	 */
	public static void hideAllWindows(){
		if (scene == null) return;
		ArrayList<Window> toHide = new ArrayList<>();
		for (Gizmo g : scene.members){
			if (g instanceof Window && g.active) toHide.add((Window) g);
		}
		for (Window w : toHide){
			w.hide();
		}
	}

	public static boolean interfaceBlockingHero(){
		if (scene == null) return false;

		//2026-10-25 魅力「榨干」黑屏期间：禁止玩家操作（黑幕 PointerArea 之外的逻辑兜底）
		if (com.shatteredpixel.shatteredpixeldungeon.ui.BlackoutOverlay.active()
				|| com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.active()) return true;

		if (showingWindow()) return true;

		if (scene.inventory != null && scene.inventory.isSelecting()){
			return true;
		}

		//暗影步传送过场期间暂停玩家操作（过场结束后自动恢复）
		if (com.shatteredpixel.shatteredpixeldungeon.effects.ShadowStepEffect.blocking()){
			return true;
		}

		return false;
	}

	public static void toggleInvPane(){
		if (scene != null && scene.inventory != null){
			if (scene.inventory.visible){
				scene.inventory.visible = scene.inventory.active = invVisible = false;
				scene.toolbar.setPos(scene.toolbar.left(), uiCamera.height-scene.toolbar.height());
			} else {
				scene.inventory.visible = scene.inventory.active = invVisible = true;
				scene.toolbar.setPos(scene.toolbar.left(), scene.inventory.top()-scene.toolbar.height());
			}
			layoutTags();
		}
	}

	public static void centerNextWndOnInvPane(){
		if (scene != null && scene.inventory != null && scene.inventory.visible){
			lastOffset = new Point((int)scene.inventory.centerX() - uiCamera.width/2,
					(int)scene.inventory.centerY() - uiCamera.height/2);
		}
	}

	public static void nextWndOffset(Point ofs){
		if (scene != null){
			lastOffset = ofs;
		}
	}

	/** 本场景的迷雾/遮挡贴图是否仍与「当前关卡」尺寸匹配。
	 *  回撤跨层恢复（UndoManager.performRestore）会在旧 GameScene 尚未重建时先执行
	 *  Dungeon.switchLevel → observe → updateFog；若恢复层与旧层尺寸不同，
	 *  按新关卡更新旧场景的贴图数组会越界崩溃（BUG 080）。
	 *  尺寸不匹配时跳过更新即可：随后 Game.switchScene(GameScene.class) 会按恢复层
	 *  尺寸重建场景与贴图（迷雾/遮挡的构造都自带一次全图刷新，不会缺更新）。 */
	private static boolean tilemapsMatchLevel(){
		return scene != null && Dungeon.level != null
				&& scene.fog != null && scene.fog.matchesLevel()
				&& scene.wallBlocking != null && scene.wallBlocking.matchesLevel();
	}

	public static void updateFog(){
		if (tilemapsMatchLevel()) {
			scene.fog.updateFog();
			scene.wallBlocking.updateMap();
		}
	}

	public static void updateFog(int x, int y, int w, int h){
		if (tilemapsMatchLevel()) {
			scene.fog.updateFogArea(x, y, w, h);
			scene.wallBlocking.updateArea(x, y, w, h);
		}
	}
	
	public static void updateFog( int cell, int radius ){
		if (tilemapsMatchLevel()) {
			scene.fog.updateFog( cell, radius );
			scene.wallBlocking.updateArea( cell, radius );
		}
	}
	
	public static void afterObserve() {
		if (scene != null) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.sprite != null) {
					if (mob instanceof Mimic && mob.state == mob.PASSIVE && ((Mimic) mob).stealthy() && Dungeon.level.visited[mob.pos]){
						//mimics stay visible in fog of war after being first seen
						//TODO can probably migrate this to Charsprite.visibleOutOfFFOV
						mob.sprite.visible = true;
					} else {
						//惊天大变（观察者防守）：同上，上帝视角下怪物对玩家可见
						mob.sprite.visible = mob.sprite.visibleOutOfFFOV || Dungeon.level.heroFOV[mob.pos]
								|| (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active() && mob.chessUnit != null)
								|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(mob.pos)
								|| com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
										.sniperSees( mob )
								|| mob.buff(Revealed.class) != null;
					}
				}
				if (mob instanceof Ghoul){
					for (Ghoul.GhoulLifeLink link : mob.buffs(Ghoul.GhoulLifeLink.class)){
						link.updateVisibility();
					}
				}
			}
		}
	}

	public static void flash( int color ) {
		flash( color, true);
	}

	public static void flash( int color, boolean lightmode ) {
		if (scene != null) {
			//don't want to do this on the actor thread
			ShatteredPixelDungeon.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					//greater than 0 to account for negative values (which have the first bit set to 1)
					if (scene != null) {
						if (color > 0 && color < 0x01000000) {
							scene.fadeIn(0xFF000000 | color, lightmode);
						} else {
							scene.fadeIn(color, lightmode);
						}
					}
				}
			});
		}
	}

	public static void gameOver() {
		if (scene == null) return;

		Banner gameOver = new Banner( BannerSprites.get( BannerSprites.Type.GAME_OVER ) );
		gameOver.show( 0x000000, 2f );
		scene.showBanner( gameOver );

		StyledButton restart = new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(StartScene.class, "new"), 9){
			@Override
			protected void onClick() {
				GamesInProgress.selectedClass = Dungeon.hero.heroClass;
				//惊天大变（观察者防守）：只认第 99 槽，回模式角色选择重开一局。
				//原版 firstEmpty() 只在 1..10 里找 —— 该模式下会把玩家丢进一个普通存档槽，
				//而且此刻 SpectatorMode.active 还是 true（回主菜单才会复位），
				//等于拿观察者模式去写正常存档。enter() 顺便把上一局的 lost/energy/paused 清掉
				//（这条路径不经过主菜单，TitleScene 的 exit() 复位轮不到；
				// lost 不清的话，下一局 BOSS 死了也不会再判负）。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.enter();
					GamesInProgress.curSlot = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.SAVE_SLOT;
				} else {
					GamesInProgress.curSlot = GamesInProgress.firstEmpty();
				}
				ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
			}

			@Override
			public void update() {
				alpha((float)Math.pow(gameOver.am, 2));
				super.update();
			}
		};
		restart.icon(Icons.get(Icons.ENTER));
		restart.alpha(0);
		restart.camera = uiCamera;
		float offset = Camera.main.centerOffset.y;
		restart.setSize(Math.max(80, restart.reqWidth()), 20);
		restart.setPos(
				align(uiCamera, (restart.camera.width - restart.width()) / 2),
				align(uiCamera, (restart.camera.height - restart.height()) / 2 + 8 - offset));
		scene.add(restart);

		StyledButton menu = new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(WndKeyBindings.class, "menu"), 9){
			@Override
			protected void onClick() {
				GameScene.show(new WndGame());
			}

			@Override
			public void update() {
				alpha((float)Math.pow(gameOver.am, 2));
				super.update();
			}
		};
		menu.icon(Icons.get(Icons.PREFS));
		menu.alpha(0);
		menu.camera = uiCamera;
		menu.setSize(Math.max(80, menu.reqWidth()), 20);
		menu.setPos(
				align(uiCamera, (menu.camera.width - menu.width()) / 2),
				restart.bottom() + 2
		);
		scene.add(menu);
	}
	
	public static void bossSlain() {
		//2026-10-26 兜底：任何 BOSS 死亡后，若下一次 Actor 结算时本层仍处于封锁状态，
		//说明该 BOSS 的 die() 漏了解锁（无尽模式/并行线旧档尤其容易踩到）。
		//放在下一 tick 执行，正常 BOSS 的 die() 会先自行 unseal，这里看到 locked=false 即不动。
		final com.shatteredpixel.shatteredpixeldungeon.levels.Level slainLevel = Dungeon.level;
		if (slainLevel != null && slainLevel.locked){
			Actor.add(new Actor(){
				{
					actPriority = Actor.VFX_PRIO;
				}
				@Override
				protected boolean act() {
					Actor.remove(this);
					if (Dungeon.level == slainLevel && slainLevel.locked){
						slainLevel.unseal();
					}
					return false;
				}
			});
		}
		if (Dungeon.hero.isAlive()) {
			Banner bossSlain = new Banner( BannerSprites.get( BannerSprites.Type.BOSS_SLAIN ) );
			bossSlain.show( 0xFFFFFF, 0.3f, 5f );
			scene.showBanner( bossSlain );
			
			Sample.INSTANCE.play( Assets.Sounds.BOSS );
		}
		//观察者模式：**第 10 层天狗（Tengu）**被击杀 = 防守方（玩家）失败。玩家口径是「只要 BOSS 死了就算」，
		//不论死因（英雄打死／玩家放的怪打死／陷阱致死），所以挂在「所有 BOSS 的 die() 都会喊」的
		//这个共同出口上，而不是英雄的击杀回调上 —— 一处落点覆盖全部死因。
		//玩家口径（2026-10-07）：胜负锚点从第 5 层 BOSS **搬到打死天狗之后** —— 第 5 层粘咕死后不再结算，
		//AI 照常推进、下楼进入第 6 层（破败城市），模式覆盖整个 1~10 层。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && Dungeon.depth == 10) {
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onBossDefeated();
		}
	}
	
	public static void handleCell( int cell ) {
		//2026-10-26 最终之地：中央 3×3 深坑是 CHASM（不可通行），从远处点击时寻路找不到落点，
		//玩家会觉得"深坑很难点"。这里把点击坑内任意格直接变成跳坑确认，确认后立即坠落。
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel
				&& ((com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel) Dungeon.level).isFinalePitCell( cell )
				&& Dungeon.hero != null && Dungeon.hero.isAlive() && !Dungeon.hero.rooted){
			showFinalePitConfirm( cell );
			return;
		}
		cellSelector.select( cell, PointerEvent.LEFT );
	}

	/** 最终之地深坑确认窗：与普通跳崖同文案；确认后不要求先走到坑边，直接坠落。 */
	private static void showFinalePitConfirm( final int cell ){
		show( new WndOptions(
				new Image( Dungeon.level.tilesTex(), 176, 16, 16, 16 ),
				Messages.get( com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.class, "chasm" ),
				Messages.get( com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.class, "jump" ),
				Messages.get( com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.class, "yes" ),
				Messages.get( com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.class, "no" ) ){
			@Override
			protected void onSelect( int index ){
				if (index == 0 && Dungeon.hero != null && Dungeon.hero.isAlive() && !Dungeon.hero.rooted){
					com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall( cell );
				}
			}
		} );
	}
	
	public static void selectCell( CellSelector.Listener listener ) {
		if (cellSelector.listener != null && cellSelector.listener != defaultCellListener){
			cellSelector.listener.onSelect(null);
		}
		cellSelector.listener = listener;
		cellSelector.enabled = Dungeon.hero.ready;
		if (scene != null) {
			scene.prompt(listener.prompt());
		}
	}

	/** 当前选格监听器是否为「默认走格」：宝可梦模式的点宠物/派遣只在这种情况下接管。 */
	public static boolean isDefaultCellListener( CellSelector.Listener listener ){
		return listener == null || listener == defaultCellListener;
	}
	
	public static boolean cancelCellSelector() {
		if (cellSelector.listener != null && cellSelector.listener != defaultCellListener) {
			cellSelector.resetKeyHold();
			cellSelector.cancel();
			return true;
		} else {
			return false;
		}
	}
	
	public static WndBag selectItem( WndBag.ItemSelector listener ) {
		//惊天大变（观察者防守）：这里是「从英雄背包里挑一件物品」的唯一入口——
		//快捷栏点击、快捷栏指派、物品栏面板选物全部走它。在源头掐掉，玩家就碰不到
		//英雄的任何物品（也就不可能替 AI 喝药/用道具）；同时把玩家自己的背包顶上来。
		//非该模式下 active 恒 false，正常工作。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.ui.WndSpectatorBag(false));
			return null;
		}

		cancel();

		if (scene != null) {
			//TODO can the inventory pane work in these cases? bad to fallback to mobile window
			if (scene.inventory != null && scene.inventory.visible && !showingWindow()){
				scene.inventory.setSelector(listener);
				return null;
			} else {
				WndBag wnd = WndBag.getBag( listener );
				show(wnd);
				return wnd;
			}
		}

		return null;
	}

	//logic for preserving inventory selection windows on scene reset (e.g. via auto-rotate)
	private static WndBag.ItemSelector savedSelector;

	@Override
	public synchronized void saveWindows() {
		if (members == null) return;

		super.saveWindows();
		if (scene != null && scene.inventory != null && scene.inventory.getSelector() != null){
			savedSelector = scene.inventory.getSelector();
		} else {
			for (Gizmo g : members.toArray(new Gizmo[0])){
				if (g instanceof WndBag){
					savedSelector = ((WndBag) g).getSelector();
				//also keeps selector active over inventory scroll cancel and upgrade window
				} else if (g instanceof InventoryScroll.WndConfirmCancel){
					savedSelector = ((InventoryScroll.WndConfirmCancel) g).getItemSelector();
				} else if (g instanceof WndUpgrade){
					savedSelector = ((WndUpgrade) g).getItemSelector();
				}
			}
		}
	}

	@Override
	public synchronized void restoreWindows() {
		super.restoreWindows();
		if (savedSelector != null){
			if (scene != null && scene.inventory != null){
				scene.inventory.setSelector(savedSelector);
			} else {
				addToFront(new WndBag(Dungeon.hero.belongings.backpack, savedSelector));
			}
			savedSelector = null;
		}
	}

	public static boolean cancel() {
		cellSelector.resetKeyHold();
		if (Toolbar.cancelChessExamine()) return true;
		if (Dungeon.hero != null && (Dungeon.hero.curAction != null || Dungeon.hero.resting)) {
			
			Dungeon.hero.curAction = null;
			Dungeon.hero.resting = false;
			return true;
			
		} else {
			
			return cancelCellSelector();
			
		}
	}
	
	public static void ready() {
		//地牢之弈（旧版）：监听器按阶段切换（准备阶段=布置，战斗/结算=空监听），不恢复原版点格。
		//独立模式已改为复用对弈事件棋盘，必须走默认监听器才能让 CellSelector 调 onCellTap。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()){
			selectCell( com.shatteredpixel.shatteredpixeldungeon.DungeonChessDeploy.listenerForPhase() );
		} else {
			selectCell( defaultCellListener );
		}
		QuickSlotButton.cancel();
		InventoryPane.cancelTargeting();
		if (scene != null && scene.toolbar != null) scene.toolbar.examining = false;
		if (tagDisappeared) {
			tagDisappeared = false;
			updateTags = true;
		}
	}
	
	public static void checkKeyHold(){
		cellSelector.processKeyHold();
	}
	
	public static void resetKeyHold(){
		cellSelector.resetKeyHold();
	}

	public static void examineCell( Integer cell ) {
		if (cell == null || cell < 0 || cell > Dungeon.level.length()) {
			return;
		}
		//观察者模式（玩家口径 2026-10-07）：这个模式下整张图都对玩家可见（godView 全 true），
		//「查看」再卡 visited/mapped 就等于点哪儿都不弹东西。所以这一道只在正常游玩时生效。
		if (!Dungeon.level.visited[cell] && !Dungeon.level.mapped[cell]
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			return;
		}

		ArrayList<Object> objects = getObjectsAtCell(cell);

		if (objects.isEmpty()) {
			GameScene.show(new WndInfoCell(cell));
		} else if (objects.size() == 1){
			examineObject(objects.get(0));
		} else {
			String[] names = getObjectNames(objects).toArray(new String[0]);

			GameScene.show(new WndOptions(Icons.get(Icons.INFO),
					Messages.get(GameScene.class, "choose_examine"),
					Messages.get(GameScene.class, "multiple_examine"),
					names){
				@Override
				protected void onSelect(int index) {
					examineObject(objects.get(index));
				}
			});

		}
	}

	private static ArrayList<Object> getObjectsAtCell( int cell ){
		ArrayList<Object> objects = new ArrayList<>();

		Char ch = Actor.findChar(cell);
		//拟态怪·假楼梯（2026-11-21）：查看时按普通楼梯描述，不暴露拟态怪本体。
		boolean hiddenStairMimic = ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel) ch).stairForm
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel) ch).disguised;
		if (ch != null && ch != Dungeon.hero && !hiddenStairMimic){
			//BUG 217：观察者模式下放大镜是上帝视角查看工具，镜头能看到的怪（含自然生成/宝箱怪）
			//不应受英雄视野（heroFOV）限制——英雄可能离得很远甚至不在场，自然生成的怪全查不出详情；
			//玩家自己放的怪/陷阱不受影响（原判定本就覆盖）。
			if (Dungeon.level.heroFOV[cell] || Char.hasProp(ch, Char.Property.OBJECT)
					|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
				objects.add(ch);
			}
		}

		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null && (heap.seen || com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active)) objects.add(heap);

		Plant plant = Dungeon.level.plants.get( cell );
		if (plant != null) objects.add(plant);

		if (cell == Dungeon.hero.pos) {
			objects.add(Dungeon.hero);
		}

		Trap trap = Dungeon.level.traps.get( cell );
		if (trap != null && trap.visible) objects.add(trap);

		return objects;
	}

	private static ArrayList<String> getObjectNames( ArrayList<Object> objects ){
		ArrayList<String> names = new ArrayList<>();
		for (Object obj : objects){
			if (obj instanceof Hero)        names.add(((Hero) obj).className().toUpperCase(Locale.ENGLISH));
			else if (obj instanceof Mob)    names.add(Messages.titleCase( ((Mob)obj).name() ));
			else if (obj instanceof Heap)   names.add(Messages.titleCase( ((Heap)obj).title() ));
			else if (obj instanceof Plant)  names.add(Messages.titleCase( ((Plant) obj).name() ));
			else if (obj instanceof Trap)   names.add(Messages.titleCase( ((Trap) obj).name() ));
		}
		return names;
	}

	public static void examineObject(Object o){
		if (o == Dungeon.hero){
			GameScene.show( new WndHero() );
		} else if ( o instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobform.SpiderCocoon ){
			//矿洞蜘蛛·缠丝（2026-12-01）：长按茧 → 进入茧
			final com.shatteredpixel.shatteredpixeldungeon.actors.mobform.SpiderCocoon cocoon =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobform.SpiderCocoon) o;
			GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
					"茧", "这是矿洞蜘蛛用蛛丝缠绕成的茧。\n进入后可以为你抵挡伤害与飞行物；茧破碎后你会钻出，溢出伤害不会作用于你。",
					"进入茧", "取消" ){
				@Override
				protected void onSelect( int index ){
					if (index == 0 && Dungeon.hero != null){
						com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
								.enterCocoon( Dungeon.hero, cocoon );
					}
				}
			} );
		} else if ( o instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriendAlly ){
			//永野一夏彩蛋·友方前女友：描述页两个按钮（跟随 / 驻守标记点）
			GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndEinoPet(
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriendAlly) o ) );
		} else if ( o instanceof Mob && (((Mob) o).isActive()
				//BUG 217：观察者模式放大镜可查 PASSIVE/伪装中的怪（如自然生成的宝箱怪默认伪装）
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) ){
			GameScene.showChessOrMobInfo((Mob) o);
			if (o instanceof Snake && !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_SURPRISE_ATKS)){
				GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_SURPRISE_ATKS);
			}
		} else if ( o instanceof Heap && !((Heap) o).isEmpty() ){
			GameScene.show(new WndInfoItem((Heap)o));
		} else if ( o instanceof Plant ){
			GameScene.show( new WndInfoPlant((Plant) o) );
			//plants can be harmful to trample, so let the player ID just by examine
			Bestiary.setSeen(o.getClass());
		} else if ( o instanceof Trap ){
			GameScene.show( new WndInfoTrap((Trap) o));
			//traps are often harmful to trigger, so let the player ID just by examine
			Bestiary.setSeen(o.getClass());
		} else {
			GameScene.show( new WndMessage( Messages.get(GameScene.class, "dont_know") ) ) ;
		}
	}

	
	private static final CellSelector.Listener defaultCellListener = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			//元素精灵·石巨像：双击石巨像所在格 / 被束缚单位所在格 → 「保护我！」/「冲锋！」
			if (cell != null && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.onGridDoubleTap( Dungeon.hero, cell )) {
				return;
			}
			//变怪物挑战·老鼠支援：双击召唤鼠所在格 → 指挥其前往指定地点防守
			if (cell != null && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onGridDoubleTap( Dungeon.hero, cell )) {
				return;
			}
			//元素精灵·木灵专精：双击腐莓触手所在格 → 触手消散（避免堵路）
			if (cell != null && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril.onGridDoubleTap( Dungeon.hero, cell )) {
				return;
			}
			//宠物史莱姆：双击其所在格 → 切换「等待/跟随」（等待时非战斗状态原地不动，换层仍随行）
			if (cell != null && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.onGridDoubleTap( Dungeon.hero, cell )) {
				return;
			}
			//机关师·沙袋建筑（F2）：双击沙袋所在格 → 快速消散（摧毁，不返还材料）
			if (cell != null && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag.onGridDoubleTap( Dungeon.hero, cell )) {
				return;
			}
			//防误触：开启后单击悬崖格被拦截（需双击才跳崖）
			if (cell != null && com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.onPitTap( cell )) {
				return;
			}
			if (Dungeon.hero.handle( cell )) {
				Dungeon.hero.next();
			}
		}

		@Override
		public void onRightClick(Integer cell) {
			if (cell == null
					|| cell < 0
					|| cell > Dungeon.level.length()
					|| (!Dungeon.level.visited[cell] && !Dungeon.level.mapped[cell])) {
				return;
			}

			ArrayList<Object> objects = getObjectsAtCell(cell);
			ArrayList<String> textLines = getObjectNames(objects);

			//determine title and image
			String title = null;
			Image image = null;
			if (objects.isEmpty()) {
				title = WndInfoCell.cellName(cell);
				image = WndInfoCell.cellImage(cell);
			} else if (objects.size() > 1){
				title = Messages.get(GameScene.class, "multiple");
				image = Icons.get(Icons.INFO);
			} else if (objects.get(0) instanceof Hero) {
				title = textLines.remove(0);
				image = HeroSprite.avatar((Hero) objects.get(0));
			} else if (objects.get(0) instanceof Mob) {
				title = textLines.remove(0);
				image = ((Mob) objects.get(0)).sprite();
			} else if (objects.get(0) instanceof Heap) {
				title = textLines.remove(0);
				image = new ItemSprite((Heap) objects.get(0));
			} else if (objects.get(0) instanceof Plant) {
				title = textLines.remove(0);
				image = TerrainFeaturesTilemap.tile(cell, Dungeon.level.map[cell]);
			} else if (objects.get(0) instanceof Trap) {
				title = textLines.remove(0);
				image = TerrainFeaturesTilemap.tile(cell, Dungeon.level.map[cell]);
			}

			//determine first text line
			if (objects.isEmpty()) {
				textLines.add(0, Messages.get(GameScene.class, "go_here"));
			} else if (objects.get(0) instanceof Hero) {
				textLines.add(0, Messages.get(GameScene.class, "cancel"));
			} else if (objects.get(0) instanceof Mob) {
				if (((Mob) objects.get(0)).alignment != Char.Alignment.ENEMY) {
					textLines.add(0, Messages.get(GameScene.class, "interact"));
				} else {
					textLines.add(0, Messages.get(GameScene.class, "attack"));
				}
			} else if (objects.get(0) instanceof Heap) {
				switch (((Heap) objects.get(0)).type) {
					case HEAP:
						textLines.add(0, Messages.get(GameScene.class, "pick_up"));
						break;
					case FOR_SALE:
						textLines.add(0, Messages.get(GameScene.class, "purchase"));
						break;
					default:
						textLines.add(0, Messages.get(GameScene.class, "interact"));
						break;
				}
			} else if (objects.get(0) instanceof Plant) {
				textLines.add(0, Messages.get(GameScene.class, "trample"));
			} else if (objects.get(0) instanceof Trap) {
				textLines.add(0, Messages.get(GameScene.class, "interact"));
			}

			//final text formatting
			if (objects.size() > 1){
				textLines.add(0, "_" + textLines.remove(0) + ":_ " + textLines.get(0));
				for (int i = 1; i < textLines.size(); i++){
					textLines.add(i, "_" + Messages.get(GameScene.class, "examine") + ":_ " + textLines.remove(i));
				}
			} else {
				textLines.add(0, "_" + textLines.remove(0) + "_");
				textLines.add(1, "_" + Messages.get(GameScene.class, "examine") + "_");
			}

			RightClickMenu menu = new RightClickMenu(image,
					title,
					textLines.toArray(new String[0])){
				@Override
				public void onSelect(int index) {
					if (index == 0){
						handleCell(cell);
					} else {
						if (objects.size() == 0){
							GameScene.show(new WndInfoCell(cell));
						} else {
							examineObject(objects.get(index-1));
						}
					}
				}
			};
			scene.addToFront(menu);
			menu.camera = PixelScene.uiCamera;
			PointF mousePos = PointerEvent.currentHoverPos();
			mousePos = menu.camera.screenToCamera((int)mousePos.x, (int)mousePos.y);
			menu.setPos(mousePos.x-3, mousePos.y-3);

		}

		@Override
		public String prompt() {
			return null;
		}
	};
}

/*
 * 家园场景（第一期）。
 *
 * 入口：花园顶栏右侧的向右箭头。
 * 内容：64×64 大地图、可拖动/缩放相机、中央大本营、初始药水房。
 * 交互：点大本营看信息；点药水房配置药水/卷轴白名单。
 *
 * 场景层只负责渲染、相机、输入和弹窗；全部持久状态在 HomeData（嵌套在花园存档里）。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBalance;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuildingArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeConstruction;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeChessChest;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeCrop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeLivestock;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceNode;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeWorker;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeCropArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeDamage;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeStatus;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFlySplit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFarmPlot;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeExplosionFx;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeConveyors;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionConfig;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeScrollConfig;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleSpeed;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroopRecovery;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleTech;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeRonin;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTrapBattle;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMonsterDef;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBehavior;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitOps;
import com.shatteredpixel.shatteredpixeldungeon.home.UnitState;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionIcons;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePath;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeGarrison;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeVision;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMine;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomePower;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidHistory;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidInbox;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidNet;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidProfile;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidRoster;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidScene;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotHomeCatalog;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotRaidDirector;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotRaidRoster;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndHomeUnitInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidConfig;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidSearch;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndUniversity;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndBattlePotions;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndTrainingGround;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.RenderedText;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.shatteredpixel.shatteredpixeldungeon.effects.HomeAtmosphere;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleDoll;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PointF;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class HomeScene extends PixelScene {

	//******************************** 常量 ********************************

	private static final int TILE = 16;
	private static final int MAP_TILES = HomeData.MAP_TILES;
	private static final float MAP_PX = MAP_TILES * (float)TILE;

	/**
	 * 渲染用地图比可建造区大：竖屏时相机可视范围会超过 64 格，
	 * 只画可建造区会在上下露出黑边。外围多铺一圈纯草地。
	 *
	 * 32 格（512px）余量可覆盖到 1080×2400 缩到极限、或 1440×3120 在 zoom≈2 的情况；
	 * 更小的缩放由 minZoom() 兜底拦住，不会让相机看到渲染区以外。
	 */
	private static final int FIELD_PAD = 32;
	private static final int FIELD_TILES = MAP_TILES + FIELD_PAD * 2;
	private static final float FIELD_PX = FIELD_TILES * (float)TILE;

	private static final float MIN_ZOOM = 0.5f, MAX_ZOOM = 4f;
	private static final float PAD = 4f;
	private static final float TOP_H = 56f;
	private static final float DRAG_THRESHOLD = 6f;

	private static final int PANEL_EDGE = 0xFFC9A24A;
	private static final int TEXT       = 0xFFFFFF;
	private static final int TEXT_DIM   = 0xBFBFBF;
	private static final int GOLD       = 0xFFD24A;
	private static final int SCRIM      = 0xAA000000;
	/** 配置面板标题下方的操作提示行颜色（灰蓝，压住不抢标题） */
	private static final int HINT_COLOR = 0x9AA2AE;
	/**
	 * 已装备/已放置物品的描边高亮色。
	 * 注意：ColorBlock 走 TextureCache.createSolid，颜色必须是 8 位 0xAARRGGBB，
	 * 6 位写法会被解析成 alpha=0 而完全透明（2026-11-20 描边不显示的根因）。
	 */
	private static final int HL_COLOR   = 0xFFFFC84A;
	/** 长按判定时长（秒），与全局 Button.longClick 一致 */
	private static final float LONG_PRESS_TIME = 0.5f;

	private static final String[] RES_KEYS = HomeSnapshot.RES_KEYS;

	//******************************** 运行时 ********************************

	private float W, H;
	/** 手机安全区（刘海/圆角），已换算到 UI 逻辑单位 */
	private RectF safe = new RectF();
	private Group ui;
	private Group farmLayer;
	/** 地面粒子层（踏平草叶），位于所有世界对象之下。 */
	private Group fieldLayer;
	/**
	 * 2026-12-06：世界对象统一 Y-sort 层（建筑 / 资源点 / 材料堆 / 牲畜 / 老鼠 / 工人 / 士兵 / 怪物精灵）。
	 * <p>按「对象底边世界 y」升序绘制：谁在下面谁被挡，贴图向上溢出的部分自然压住后方对象。
	 */
	private YSortLayer ysortLayer;
	private Group defenseLayer;
	private TextureFilm tileFilm;
	/** v12：土地层用洞穴图集的土色地面；透明填充帧让非土地格露出底层。 */
	private TextureFilm dirtFilm;
	/** v12：地形变化后标记，下一帧统一重建一次 Tilemap。 */
	private boolean terrainDirty = true;
	private Tilemap terrainMap;
	private Tilemap dirtMap;
	/** 2026-11-27：地面装饰层（纯视觉，位于地形之上、建筑与单位之下）。 */
	private Tilemap decorMap;
	/** v12：河流水面滚动层（复用繁花世界水贴图）。 */
	private HomeAtmosphere homeAtmosphere;
	private SkinnedBlock waterLayer;
	private float waterOfs = 0f;
	/** 洞穴图集里的全透明帧，用于土地层留空。 */
	private static final int TRANSPARENT_FRAME = 63;
	/** v12：踏平草叶粒子（一次性 burst，autoKill 关闭）。 */
	private Emitter leafEmitter;
	/** v12：踏平后延迟落盘，避免每帧写存档。 */
	private boolean terrainSavePending = false;
	private float terrainSaveTimer = 0f;
	/** v12：高草生长结算间隔（秒）。 */
	private float grassSettleTimer = 60f;
	/** 矿洞入口剧情：每秒检查一次 5 级解锁条件。 */
	private float mineStoryTimer = 1f;
	private boolean mineStoryOpen, mineStoryDismissed;

	private final ArrayList<FarmPlotView> farmViews = new ArrayList<>();
	private final ArrayList<HomeBuildingView> buildingViews = new ArrayList<>();
	private final HomeBuildingView[][] wallViews = new HomeBuildingView[MAP_TILES][MAP_TILES];
	/** 资源节点视图（树 / 石头堆） */
	private final ArrayList<ResourceNodeView> nodeViews = new ArrayList<>();
	/** 地面材料堆视图（2026-11-28 自爆骷髅炸资源点产出） */
	private final ArrayList<DropView> dropViews = new ArrayList<>();
	/** 2026-12-10：地牢之奕每日首胜奖励 2×2 宝箱视图 */
	private final ArrayList<ChessChestView> chessChestViews = new ArrayList<>();
	/** 拾取材料飞向资源栏的图标动画 */
	private final ArrayList<PickupFlyFx> pickupFxs = new ArrayList<>();
	/** 本次按下点中的资源节点 / 材料堆（抬起时判定指令）。 */
	private HomeResourceNode clickNode;
	private HomeData.Drop clickDrop;
	private HomeChessChest clickChessChest;
	/** 矿洞入口地块（大本营 5 级剧情解锁后，最右侧中部楼梯）。 */
	private boolean clickMine;
	private Group conveyorLayer, conveyorMarks;
	private final ArrayList<ConveyorCargo> conveyorCargo = new ArrayList<>();
	private final ArrayList<ColorBlock> conveyorConnectedOutlines = new ArrayList<>();
	private float conveyorPulseT = 0f;
	private enum ConveyorEdit { OFF, PLACE, UPGRADE }
	private ConveyorEdit conveyorEdit = ConveyorEdit.OFF;
	private int conveyorStartX = -1, conveyorStartY;
	private float conveyorTimer;
	/** 牲畜视图（猪 / 牛） */
	private final ArrayList<LivestockView> livestockViews = new ArrayList<>();
	/** 可爱老鼠：场景装饰生物（同屏最多 1 只，2026-11-24） */
	private MouseView mouseView;
	private MovieClip succubusDoll;
	private float dollCheckDelay;
	/** 常驻士兵（跨防御战常驻，2026-11-23 家园革新） */
	private final ArrayList<Soldier> soldiers = new ArrayList<>();
	/**
	 * 训练完成待生成的新兵（兵种 + 下单兵营），由 updateUnits 消费。
	 * <p>2026-11-26：新兵必须回到下单兵营门口，而不是随手挑兵营。
	 */
	private HomePath.DefenseMap garrisonWalkable;
	private int garrisonCursor;
	private float garrisonScanIn;
	private boolean outdoorSpawnPending;
	private TextButton garrisonButton;
	private HomeBuilding garrisonButtonBuilding;
	private int garrisonButtonCount;
	/** 采集工人（矿镐 / 铁斧，每次进入家园按建筑等级重建） */
	private final ArrayList<WorkerView> workers = new ArrayList<>();
	/** 场景级弹丸池：战斗期用于箭矢，非战斗期用于射杀牲畜 */
	private final ArrayList<Projectile> projectiles = new ArrayList<>();
	/** 统一单位操作控制器：选中/取消/框选/移动指令/行为打断的唯一入口。 */
	private final HomeUnitOps unitOps = new HomeUnitOps();
	/** v9：生产建筑面板的实时进度条（逐帧刷新） */
	private HomeBuilding prodBarBuilding;
	private ColorBlock prodBarFg;
	private RenderedTextBlock prodBarText;
	private float prodBarW;

	/** 兵营面板：生产线状态（上方统一生产条，逐帧刷新）。 */
	private static class BarracksLineUi {
		int line;
		RenderedTextBlock text;
		ColorBlock barBg, barFg;
		float barW, x, y;
	}
	/** 兵营面板：待生产单位行。 */
	private static class BarracksQueueUi {
		RenderedTextBlock text;
		float x, y;
	}
	private final ArrayList<BarracksLineUi> barracksLineUis = new ArrayList<>();
	private final ArrayList<BarracksQueueUi> barracksQueueUis = new ArrayList<>();
	private RenderedTextBlock barracksQueueTitle;
	/** 当前打开的兵营面板对应的建筑；null = 未打开。 */
	private HomeBuilding barracksPanelBuilding;
	private RenderedTextBlock barracksArmyText;
	private float barracksArmyCx, barracksArmyY;

	private final RenderedTextBlock[] resourceTexts = new RenderedTextBlock[RES_KEYS.length];
	/** 资源图标中心（屏幕坐标），供离线收益飞行动画定位。 */
	private final float[] resourceIconCx = new float[RES_KEYS.length];
	private final float[] resourceIconCy = new float[RES_KEYS.length];
	private final ColorBlock[] resourceBarFg = new ColorBlock[RES_KEYS.length];
	private final float[] resourceChipW = new float[RES_KEYS.length];
	private final float[] resourceTextMaxW = new float[RES_KEYS.length];
	private final float[] resourceTextLeft = new float[RES_KEYS.length];
	private final float[] resourceChipCy = new float[RES_KEYS.length];
	private ColorBlock powerPillBorder, powerPillBg;
	private ColorBlock defenseBannerBorder, defenseBannerBg;
	private float hudTopBottom = TOP_H + 22f;
	private float hudBottomTop = 0f;
	private float powerCenterX = 0f;
	private float powerCenterY = 0f;
	private float powerMaxW = 0f;
	/** 顶栏当前显示值（数字滚动动画期间与 HomeData 实际值不同）。 */
	private final int[] resourceDisplay = new int[RES_KEYS.length];
	private final int[] resourceRollFrom = new int[RES_KEYS.length];
	private final int[] resourceRollTo = new int[RES_KEYS.length];
	private final float[] resourceRollT = new float[RES_KEYS.length];
	private static final float ROLL_DURATION = 0.5f;
	/** 本次进入家园的离线收益；无收益为 null。 */
	private HomeData.OfflineReport offlineReport;
	/** 离线收益尚未确认：顶栏先显示旧值，确认后再滚动到新值。 */
	private boolean offlinePending;
	/** 离线弹窗与飞行图标。 */
	private Group offlineWindow;
	private Runnable pendingEntryPopup;
	private final ArrayList<GainFlyFx> gainFxs = new ArrayList<>();
	private TextButton buildBtn, defenseBtn, moveBtn, raidBtn, cancelPlaceBtn, bulkRepairBtn;
	/** A4：防御事件「按住二倍速」按钮（占用建造按钮位置，防御期间显示）。 */
	private TextButton speedBtn;
	/** A4：是否正按住加速按钮（按住期间战斗与单位推进 ×2）。 */
	private boolean speedHeld;
	/** A1：人机防御战已回滚，场景视图引用失效，需在恢复时整场重建。 */
	private boolean botAbortRebuild;
	private HomeBuilding repairPanelBuilding;
	private TextButton saveDataBtn;
	private float saveDataPoll;
	private boolean saveDataReady, saveDataBusy;
	private long saveDataMinutes = -1;
	private boolean raidStarting;
	/** 最近一次搜索结果的免费次数与刷新价格（刷新前先本地校验黄金）。 */
	private RenderedTextBlock defenseText;

	private Group buildMenu;
	private HomeBuilding.Type placementType;
	private PlacementPreview placementPreview;

	/** 2026-11-30：城墙拖动连铺状态（仅 WALL 放置模式生效）。 */
	private boolean wallPainting;
	/** 上一次已铺到的格；-1 表示本次拖动还没铺过。 */
	private int wallPaintX = -1, wallPaintY = -1;
	/** 本次拖动是否至少建成一座墙。 */
	private boolean wallPaintPlaced;

	/** 搬迁模式：true 时点击建筑选中，再点击空地落位（2026-11-22）。 */
	private boolean relocating = false;
	/** 已选中的待搬迁建筑；为 null 时处于「选择建筑」阶段。 */
	private HomeBuilding relocateBuilding;
	/** 2026-11-25：待搬迁农田（与建筑二选一）。 */
	private HomeFarmPlot relocatePlot;
	private PlacementPreview relocatePreview;

	//*************************** 范围圈（2026-11-25） ***************************

	/** 世界层：攻击范围圈与单位同层，位于建筑之上、单位之下。 */
	private Group rangeLayer;
	/** 建筑详情打开时显示的防御塔攻击范围圈。 */
	private RangeRing towerRangeRing;
	private HomeBuilding rangeBuilding;

	private Defense defense;

	/** 爆炸特效（2026-11-28 骷髅自爆兵）：独立于防御波次，任何时刻都能播放。 */
	private final ArrayList<HomeExplosionFx> explosions = new ArrayList<>();
	/** 调试用：bombdemo 只播一次。 */
	private boolean bombDemoDone;

	private final Map<Integer, PointF> pointers = new HashMap<>();
	private int primaryPointer = -1;
	private float startX, startY;
	private float lastX, lastY;
	private boolean moved, pinched;
	private HomeBuilding clickTarget;
	private HomeFarmPlot clickPlot;
	/** v9：本次点击命中的士兵 / 牲畜 */
	private Soldier clickSoldier;
	private HomeLivestock clickLivestock;
	private float pinchStartDist, pinchStartZoom;

	//*************************** 单位框选（2026-11-24 重构） ***************************

	/** 框选矩形渲染层。 */
	private SelectionBox selectionBox;
	/** 移动指令目标标记。 */
	private TargetMarker targetMarker;
	/** 本次按压开始的时间（秒），用于手机端长按框选判定。 */
	private long pressAtMs;
	/** 框选进行中（拖拽绘制选框）。 */
	private boolean boxSelecting;
	/** 电脑端右键按住（拖拽平移相机）。 */
	private boolean rightDrag;
	/** 手机端长按触发框选的按住时长（秒）。 */
	private static final long BOX_LONG_PRESS_MS = 250L;
	private static final long BLOCKADE_TAP_LIMIT_MS = 500L;

	private Gesture gesture;

	private Group infoPanel;
	private Group configPanel;
	/** 2026-11-25：正在拖动的建筑详情面板与上一次的屏幕坐标。 */
	private InfoPanel draggingInfoPanel;
	private int infoDragPointer = -1;
	private float infoDragLastX, infoDragLastY;

	private Group toastLayer;
	private ColorBlock toastBgBorder, toastBg;
	private RenderedTextBlock toastText;
	private float toastTimer = 0f;
	/** v7：损坏维修/拆除状态 */
	private float repairCheckTimer = 0f;
	/** 2026-11-25：农田自动收获检查间隔（秒）。 */
	private float farmHarvestTimer = 0f;
	private float productionSaveTimer;
	private boolean productionNeedsSave;
	private RenderedTextBlock powerText;
	private int shownHomePower = -1;
	/** 2026-11-28：每 2 小时刷树轮询（秒）。 */
	private float treeRefreshTimer = 5f;
	private HomeBuilding demolishTarget;
	private float demolishTimer = 0f;
	/** 2026-12-02：施工详情面板的实时进度条与钻石报价（逐帧刷新）。 */
	private HomeBuilding constructionPanelBuilding;
	private HomeFarmPlot constructionPanelPlot;
	private ColorBlock constructionBarFg;
	private RenderedTextBlock constructionBarText;
	private RenderedTextBlock constructionRushText;
	private float constructionBarW;
	private long constructionShownSec = -1L;
	private HomeTutorial tutorial;
	private boolean tutorialSuspended;
	private boolean refreshingRaidInbox;
	private boolean settlementSuspended;

	//******************************** 建场 ********************************

	@Override
	public void create(){
		RaidNet.pauseSettlementPolling();
		super.create();

		MetaProgress.loadGlobal();
		GardenData.ensureInitialized();

		W = uiCamera.width;
		H = uiCamera.height;
		safe = getCommonInsets();

		Music.INSTANCE.play( Assets.Music.GARDEN, true );

		//v12：地形必须先于渲染生成；旧档地形在 loadFrom 迁移时补生成
		HomeData.ensureWorld();
		settleTerrainGrowth();

		RenderedTextBlock loading = renderTextBlock( msg( "raid_inbox_loading" ), 8 );
		loading.camera = uiCamera;
		loading.maxWidth( Math.max( 1, (int)W - 16 ) );
		loading.setPos( (W - loading.width()) / 2, (H - loading.height()) / 2 );
		add( loading );
		RaidInbox.poll( changed -> {
			if (Game.scene() != this) return;
			loading.killAndErase();
			loading.destroy();
			buildHome();
		} );
	}

	private void buildHome(){
		if (HomeData.conveyors().findEntrance()) HomeData.saveNow();
		buildMap();
		conveyorLayer = new Group();
		add( conveyorLayer );
		drawConveyors();
		farmLayer = new Group();
		add( farmLayer );
		buildFarmPlots();
		//v9：资源节点与牲畜在建筑之下，士兵与工人在建筑之上
		fieldLayer = new Group();
		add( fieldLayer );
		//v12：踏平草叶粒子，挂在资源/牲畜层
		leafEmitter = new Emitter();
		leafEmitter.autoKill = false;
		fieldLayer.add( leafEmitter );
		//2026-12-06：世界对象（建筑 / 资源点 / 牲畜 / 单位）统一走 Y-sort，不再按添加顺序绘制
		ysortLayer = new YSortLayer();
		add( ysortLayer );
		add( homeAtmosphere.windows() );
		add( MapAmbience.home() );
		//2026-11-25：攻击范围圈在世界对象之上（保持原先「压在建筑上」的可视效果）
		rangeLayer = new Group();
		add( rangeLayer );
		defenseLayer = new Group();
		add( defenseLayer );
		//2026-11-24 重构：框选矩形与目标标记在单位层之上、UI 层之下
		selectionBox = new SelectionBox();
		add( selectionBox );
		targetMarker = new TargetMarker();
		add( targetMarker );
		unitOps.setMoveListener( targetMarker );
		//v11：离线工人结算（在节点视图构建前消耗节点）
		offlineReport = settleBeforeRaidReceipts();
		drawConveyors();
		if (HomeData.placeRaidResourceRewards() > 0) HomeData.saveNow();
		if (HomeData.placePendingChessChests() > 0) HomeData.saveNow();
		//2026-12-02：离线结算可能移除超限生产建筑，旧地基恢复草坪后需要重绘地形
		markTerrainDirty();
		offlinePending = offlineReport != null && !offlineReport.empty();
		//2026-12-02：先拉云端数值配置（失败沿用缓存/默认值），再同步家园名并发布快照
		HomeBalance.refresh();
		RaidNet.publish();
		//v14：进入家园补 1 批树（距上次满 2 小时才刷），新批次随首次 buildField 一起播放成长
		//2026-12-02：补树会清掉占地内高草，立即重绘地形，避免高草图层压在新资源点下
		if (HomeData.refreshTreesIfDue( System.currentTimeMillis() ) > 0) markTerrainDirty();
		//2026-12-04：进入家园补 1 批铁矿（距上次满 24 小时才刷，上限 4 个）
		if (HomeData.refreshIronNodesIfDue( System.currentTimeMillis() ) > 0) markTerrainDirty();
		//2026-12-06：进入家园补 1 批石头堆（距上次满 8 小时才刷，4~6 个，上限 30 个）
		if (HomeData.refreshStoneNodesIfDue( System.currentTimeMillis() ) > 0) markTerrainDirty();
		buildField( true );
		buildBuildings();
		buildSoldiers();
		//可爱老鼠：按离线小时逐小时判定 15% 出现，持续 5 现实小时（2026-11-24）
		HomeData.settleCuteMouse( System.currentTimeMillis() );
		if (HomeData.isCuteMousePresent()){
			spawnCuteMouse();
		}
		if (MetaProgress.hasSuccubusDoll()){
			succubusDoll = TitleDoll.succubusClip(26f);
			ysortLayer.add(succubusDoll, () -> succubusDoll.y + succubusDoll.height());
			positionDoll();
		}
		buildUi();
		//人机家园：先加载/每日重生成，再串联进家园弹窗（离线收益 → 收件箱 → 人机来袭），避免同屏叠窗
		BotHomeCatalog.onEnterHome( HomePower.ofHome() );
		final List<RaidHistory.Entry> reports = RaidInbox.takePending();
		final Runnable showBotAlert = () -> BotRaidDirector.onEnterHome( HomeScene.this );
		final Runnable showInboxThenBot = () -> {
			if (!reports.isEmpty()){
				add( new WndRaidHistory( reports,
						() -> add( new WndRaidHistory( showBotAlert ) ),
						showBotAlert ) );
			} else {
				showBotAlert.run();
			}
		};
		if (offlineReport != null && !offlineReport.empty()){
			pendingEntryPopup = showInboxThenBot;
			showOfflineReport( offlineReport );
		} else {
			showInboxThenBot.run();
		}
		setupCamera();
		openInitialPanelFromProperty();
		if (HomeData.tutorialStep() < HomeData.TUTORIAL_DONE){
			tutorial = new HomeTutorial();
			ui.add( tutorial );
		}

		gesture = new Gesture();
		Game.inputHandler.addInputProcessor( gesture );
		showRaidDeliveryNotice();
	}

	private void showRaidDeliveryNotice(){
		if (ui == null || toastTimer > 0f || uiOpen() || resourceDetailPanel != null || windowOpen()) return;
		String raidError = RaidNet.takeDeliveryNotice();
		if (raidError != null) toast( msg( "raid_delivery_failed", raidError ) );
	}

	/** 后台 UI 检查入口，避免用屏幕坐标操作去定位建筑或单位面板。 */
	private void openInitialPanelFromProperty(){
		String panel = System.getProperty( "jump.home.panel", "" ).trim().toLowerCase();
		if ("building".equals( panel )){
			for (HomeBuilding hb : HomeData.buildings()){
				if (hb.type == HomeBuilding.Type.CAMP){
					openBuilding( hb );
					return;
				}
			}
		} else if ("unit".equals( panel )){
			//配合 -Djump.home.barrackslevel=3 用临时兵营检查双生产线布局（不写存档）
			String dbgLevel = System.getProperty( "jump.home.barrackslevel", "" ).trim();
			if (!dbgLevel.isEmpty()){
				HomeBuilding probe = new HomeBuilding( HomeBuilding.Type.BARRACKS, 40, 40,
						HomeBuilding.Type.BARRACKS.w(), HomeBuilding.Type.BARRACKS.h() );
				probe.level = Integer.parseInt( dbgLevel );
				openBarracks( probe );
				return;
			}
			for (HomeBuilding hb : HomeData.buildings()){
				if (hb.type == HomeBuilding.Type.BARRACKS){
					openBarracks( hb );
					return;
				}
			}
			//仅用于检查面板布局，不写入家园存档。
			openBarracks( new HomeBuilding( HomeBuilding.Type.BARRACKS, 40, 40,
					HomeBuilding.Type.BARRACKS.w(), HomeBuilding.Type.BARRACKS.h() ) );
		} else if ("potion".equals( panel )){
			openPotionConfig();
		} else if ("scroll".equals( panel )){
			openScrollConfig();
		} else if ("build".equals( panel )){
			openBuildMenu();
		} else if ("tower".equals( panel )){
			//临时 UI 检查入口：不写存档，仅用探针打开炮塔详情面板
			openTowerInfo( new HomeBuilding( HomeBuilding.Type.CANNON_TOWER, 40, 40,
					HomeBuilding.Type.CANNON_TOWER.w(), HomeBuilding.Type.CANNON_TOWER.h() ) );
		}
	}

	private void buildMap(){
		tileFilm = new TextureFilm( Assets.Environment.TILES_FLOWER, TILE, TILE );
		//土地直接复用下水道图集的地面，不新增地形美术
		dirtFilm = new TextureFilm( Assets.Environment.TILES_SEWERS, TILE, TILE );

		//河流水面：复用繁花世界的水贴图，SkinnedBlock 滚动
		waterLayer = new SkinnedBlock( FIELD_PX, FIELD_PX, Assets.Environment.WATER_FLOWER );
		waterLayer.autoAdjust = true;
		waterLayer.x = -FIELD_PAD * TILE;
		waterLayer.y = -FIELD_PAD * TILE;
		add( waterLayer );

		terrainMap = new Tilemap( Assets.Environment.TILES_FLOWER, tileFilm );
		terrainMap.x = -FIELD_PAD * TILE;
		terrainMap.y = -FIELD_PAD * TILE;
		add( terrainMap );

		dirtMap = new Tilemap( Assets.Environment.TILES_SEWERS, dirtFilm );
		dirtMap.x = terrainMap.x;
		dirtMap.y = terrainMap.y;
		add( dirtMap );
		homeAtmosphere = new HomeAtmosphere();
		add( homeAtmosphere );

		//2026-11-27：地面装饰层，单张图集批量绘制，位于地形之上、建筑/单位之下
		SmartTexture decorTex = TextureCache.get( HomeBuildingArt.DECOR );
		decorTex.filter( Texture.NEAREST, Texture.NEAREST );
		decorMap = new Tilemap( decorTex,
				new TextureFilm( decorTex, HomeBuildingArt.DECOR_FRAME, HomeBuildingArt.DECOR_FRAME ) );
		decorMap.x = terrainMap.x;
		decorMap.y = terrainMap.y;
		add( decorMap );

		rebuildTerrain();

		//现有图集里的装饰物（不新增美术资源）；只放在可站立的草坪/土地上
		addDecorationIfFree( 26, 27, DungeonTileSheet.FLAT_STATUE );
		addDecorationIfFree( 38, 27, DungeonTileSheet.FLAT_ALCHEMY_POT );
		addDecorationIfFree( 26, 37, DungeonTileSheet.FLAT_REGION_DECO );
		addDecorationIfFree( 38, 37, DungeonTileSheet.FLAT_REGION_DECO_ALT );
	}

	/** v12：地形重建（踏平/生长/建造后由 update 统一调用一次）。 */
	private void rebuildTerrain(){
		if (terrainMap == null || dirtMap == null) return;
		int[] base = new int[FIELD_TILES * FIELD_TILES];
		int[] dirt = new int[FIELD_TILES * FIELD_TILES];

		for (int fy = 0; fy < FIELD_TILES; fy++){
			for (int fx = 0; fx < FIELD_TILES; fx++){
				int wx = fx - FIELD_PAD;
				int wy = fy - FIELD_PAD;
				int i = fy * FIELD_TILES + fx;

				//外围只做视觉铺垫，不参与机制
				if (wx < 0 || wy < 0 || wx >= MAP_TILES || wy >= MAP_TILES){
					base[i] = ((fx + fy) & 1) == 0
							? DungeonTileSheet.FLAT_HIGH_GRASS
							: DungeonTileSheet.FLAT_HIGH_GRASS_ALT;
					dirt[i] = TRANSPARENT_FRAME;
					continue;
				}

				//矿洞入口：最右侧中部地块，解锁后显示向下楼梯
				if (HomeData.mine().unlocked() && wx == HomeData.conveyors().entranceCenterX()
						&& wy == HomeData.conveyors().entranceCenterY()){
					base[i] = TRANSPARENT_FRAME;
					dirt[i] = DungeonTileSheet.ENTRANCE;
					continue;
				}

				HomeTerrain.Ground ground = HomeTerrain.get( wx, wy );
				switch (ground){
					case TALL_GRASS:
						base[i] = highGrassFrame( wx, wy );
						dirt[i] = TRANSPARENT_FRAME;
						break;
					case DIRT:
						base[i] = TRANSPARENT_FRAME;
						dirt[i] = dirtFrame( wx, wy );
						break;
					case WATER:
						base[i] = waterFrame( wx, wy );
						dirt[i] = TRANSPARENT_FRAME;
						break;
					default:
						base[i] = lawnFrame( wx, wy );
						dirt[i] = TRANSPARENT_FRAME;
						break;
				}
			}
		}

		terrainMap.map( base, FIELD_TILES );
		dirtMap.map( dirt, FIELD_TILES );
		rebuildDecor();
	}

	/** 2026-11-27：按地形与永久占格确定性散布地面装饰；纯视觉，不参与碰撞/建造/视线。 */
	private void rebuildDecor(){
		if (decorMap == null) return;
		int[] decor = new int[FIELD_TILES * FIELD_TILES];
		Arrays.fill( decor, HomeBuildingArt.DECOR_EMPTY );

		boolean[] blocked = structureFootprint();
		int seed = HomeData.worldSeed();

		for (int fy = 0; fy < FIELD_TILES; fy++){
			for (int fx = 0; fx < FIELD_TILES; fx++){
				int wx = fx - FIELD_PAD;
				int wy = fy - FIELD_PAD;
				if (wx < 0 || wy < 0 || wx >= MAP_TILES || wy >= MAP_TILES) continue;
				int frame = decorFrame( wx, wy, blocked[wy * MAP_TILES + wx], seed );
				if (frame >= 0) decor[fy * FIELD_TILES + fx] = frame;
			}
		}
		decorMap.map( decor, FIELD_TILES );
	}

	private int decorFrame( int x, int y, boolean blocked, int seed ){
		if (HomeData.conveyors().overlaps( x, y, 1, 1 )) return -1;
		if (HomeData.mine().unlocked() && x == HomeData.conveyors().entranceCenterX()
				&& y == HomeData.conveyors().entranceCenterY()) return -1;
		HomeTerrain.Ground ground = HomeTerrain.get( x, y );
		int h = decorHash( x, y, seed );
		switch (ground){
			case LAWN:
				if (blocked) return -1;
				return lawnDecorFrame( h % 1000 );
			case DIRT:
				if (blocked) return -1;
				return dirtDecorFrame( h % 1000 );
			case WATER:
				return waterDecorFrame( x, y, h % 1000 );
			default:
				return -1;
		}
	}

	/**
	 * 草坪装饰密度约 11.7%，单格最多一个：
	 * 花簇 3.6%、草丛 3.5%、岩石/蘑菇/灌木/树桩/枯枝 4.6%。
	 */
	private static int lawnDecorFrame( int roll ){
		if (roll < 12) return HomeBuildingArt.DECOR_FLOWER_PINK;
		if (roll < 24) return HomeBuildingArt.DECOR_FLOWER_YELLOW;
		if (roll < 36) return HomeBuildingArt.DECOR_FLOWER_WHITE;
		if (roll < 71) return HomeBuildingArt.DECOR_GRASS_TUFT;
		if (roll < 81) return HomeBuildingArt.DECOR_ROCK_MOSS;
		if (roll < 89) return HomeBuildingArt.DECOR_MUSHROOM_RED;
		if (roll < 96) return HomeBuildingArt.DECOR_MUSHROOM_BROWN;
		if (roll < 104) return HomeBuildingArt.DECOR_BUSH;
		if (roll < 109) return HomeBuildingArt.DECOR_STUMP;
		if (roll < 117) return HomeBuildingArt.DECOR_TWIG;
		return -1;
	}

	/** 土地装饰密度约 7%：碎石 3.5%、裂纹 3.5%。 */
	private static int dirtDecorFrame( int roll ){
		if (roll < 35) return HomeBuildingArt.DECOR_PEBBLES;
		if (roll < 70) return HomeBuildingArt.DECOR_DIRT_CRACK;
		return -1;
	}

	/** 水面：岸边芦苇 7%、任意水面睡莲 5%；两者不叠加。 */
	private static int waterDecorFrame( int x, int y, int roll ){
		boolean shore = shoreAt( x, y );
		if (shore && roll < 70) return HomeBuildingArt.DECOR_REED;
		if (roll < (shore ? 120 : 50)) return HomeBuildingArt.DECOR_LILY;
		return -1;
	}

	/** 四邻中只要有一格不是水面，就视为水岸。 */
	private static boolean shoreAt( int x, int y ){
		return HomeTerrain.get( x - 1, y ) != HomeTerrain.Ground.WATER
				|| HomeTerrain.get( x + 1, y ) != HomeTerrain.Ground.WATER
				|| HomeTerrain.get( x, y - 1 ) != HomeTerrain.Ground.WATER
				|| HomeTerrain.get( x, y + 1 ) != HomeTerrain.Ground.WATER;
	}

	/** 建筑/农田/资源节点占地不铺装饰，避免被建筑压住或半露。 */
	private static boolean[] structureFootprint(){
		boolean[] blocked = new boolean[MAP_TILES * MAP_TILES];
		for (HomeBuilding hb : HomeData.buildings()){
			blockDecor( blocked, hb.x, hb.y, hb.w, hb.h );
		}
		for (HomeFarmPlot plot : HomeData.farmPlots()){
			blockDecor( blocked, plot.x, plot.y, HomeFarmPlot.SIZE, HomeFarmPlot.SIZE );
		}
		for (HomeResourceNode node : HomeData.nodes()){
			blockDecor( blocked, node.x, node.y, node.size(), node.size() );
		}
		return blocked;
	}

	private static void blockDecor( boolean[] blocked, int x, int y, int w, int h ){
		for (int dy = 0; dy < h; dy++){
			for (int dx = 0; dx < w; dx++){
				int cx = x + dx;
				int cy = y + dy;
				if (cx < 0 || cy < 0 || cx >= MAP_TILES || cy >= MAP_TILES) continue;
				blocked[cy * MAP_TILES + cx] = true;
			}
		}
	}

	/** 确定性哈希：同一存档同一格装饰不随刷新变化。 */
	private static int decorHash( int x, int y, int seed ){
		int h = seed ^ (x * 73856093) ^ (y * 19349663);
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return h & 0x7fffffff;
	}

	private void markTerrainDirty(){
		terrainDirty = true;
		garrisonWalkable = null;
	}

	//******************************** 家园矿洞入口 ********************************

	/** 大本营升到 5 级后触发一次地块塌陷剧情；解锁后保留入口。 */
	private void maybeTriggerMineStory(){
		HomeMine mine = HomeData.mine();
		if (mineStoryOpen || mineStoryDismissed || mine.unlocked()) return;
		if (HomeData.campLevel() < 5 || uiOpen() || windowOpen()) return;
		if (defense != null && defense.active) return;
		mineStoryOpen = true;
		add( new WndOptions( msg( "mine_story_title" ), msg( "mine_story_body" ),
				msg( "mine_story_enter" ), msg( "mine_later" ) ){
			@Override
			public void hide(){
				super.hide();
				mineStoryOpen = false;
			}

			@Override
			protected void onSelect( int index ){
				if (index == 0){
					unlockMineEntrance();
				} else {
					mineStoryDismissed = true;
				}
			}
		} );
	}

	private void unlockMineEntrance(){
		HomeMine mine = HomeData.mine();
		int seed = HomeData.worldSeed();
		if (seed == 0){
			HomeData.ensureWorld();
			seed = HomeData.worldSeed();
		}
		mine.unlock( seed == 0 ? 1 : seed );
		retryConveyorEntrance();
		markTerrainDirty();
		HomeData.saveNow();
		focusMineEntrance();
		toast( HomeData.conveyors().smallEntrance() ? msg( "mine_port_small" ) : msg( "mine_story_done" ) );
	}

	/** 镜头移动到家园最右侧中部入口并放大。 */
	private void focusMineEntrance(){
		float wx = HomeData.conveyors().entranceCenterX() * TILE + TILE / 2f;
		float wy = HomeData.conveyors().entranceCenterY() * TILE + TILE / 2f;
		Camera.main.zoom( Math.min( MAX_ZOOM, Math.max( Camera.main.zoom, minZoom() * 1.6f ) ) );
		Camera.main.scroll.x = wx - Camera.main.width / 2f;
		Camera.main.scroll.y = wy - Camera.main.height / 2f;
		clampCamera();
	}

	private boolean mineEntranceAt( float wx, float wy ){
		if (!HomeData.mine().unlocked()) return false;
		int x = (int)Math.floor( wx / TILE ), y = (int)Math.floor( wy / TILE );
		return HomeData.conveyors().entranceAt( x, y )
				|| x == HomeData.conveyors().entranceCenterX() && y == HomeData.conveyors().entranceCenterY();
	}

	private void enterMine(){
		if (defense != null && defense.active){
			toast( msg( "mine_in_defense" ) );
			return;
		}
		HomeMine mine = HomeData.mine();
		if (!mine.unlocked()) return;
		if (mine.expedition() && mine.explorers().isEmpty()) mine.returnHome();
		if (unitOps.selectionCount() > 0) unitOps.clearSelection();
		suspendRaidReceipts();
		HomeData.settleMineTransport( System.currentTimeMillis() );
		HomeData.saveNow();
		ShatteredPixelDungeon.switchScene( MineScene.class );
	}

	private void openConveyorTools(){
		closeBuildMenu();
		String help = msg( "conveyor_help" );
		if (HomeData.conveyors().smallEntrance()) help += "\n" + msg( "mine_port_small" );
		if (HomeData.campLevel() < 5){
			help += "\n" + msg( "training_camp", 5 );
		}
		add( new WndOptions( msg( "conveyor_title" ), help,
				msg( "conveyor_place" ), msg( "conveyor_upgrade" ), msg( "cancel" ) ){
			@Override
			protected void onSelect( int index ){
				if (index == 0 && HomeData.campLevel() < 5){
					toast( msg( "conveyor_result_level" ) );
					return;
				}
				if (index < 2){
					conveyorEdit = index == 0 ? ConveyorEdit.PLACE : ConveyorEdit.UPGRADE;
					conveyorStartX = -1;
					toast( msg( index == 0 ? "conveyor_first" : "conveyor_corner" ) );
				}
			}
		} );
	}

	private void cancelConveyorEdit(){
		conveyorEdit = ConveyorEdit.OFF;
		conveyorStartX = -1;
		drawConveyors();
	}

	private boolean handleConveyorTap( int screenX, int screenY ){
		if (defense != null && defense.active) return false;
		PointF point = Camera.main.screenToCamera( screenX, screenY );
		int x = (int)Math.floor( point.x / TILE ), y = (int)Math.floor( point.y / TILE );
		HomeConveyors belts = HomeData.conveyors();
		if (conveyorEdit == ConveyorEdit.OFF){
			HomeConveyors.Belt belt = belts.at( x, y );
			if (belt == null) return false;
			openConveyor( belt );
			return true;
		}
		if (x < 1 || y < 1 || x >= MAP_TILES - 1 || y >= MAP_TILES - 1) return true;
		if (conveyorStartX < 0){
			conveyorStartX = x;
			conveyorStartY = y;
			drawConveyors();
			toast( msg( conveyorEdit == ConveyorEdit.PLACE ? "conveyor_last" : "conveyor_corner" ) );
			return true;
		}
		int startX = conveyorStartX, startY = conveyorStartY;
		ConveyorEdit edit = conveyorEdit;
		cancelConveyorEdit();
		if (edit == ConveyorEdit.UPGRADE){
			quoteConveyorUpgrade( startX, startY, x, y );
		} else if (startX == x && startY == y){
			chooseConveyorDirection( msg( "conveyor_place" ),
					dir -> applyConveyorEdit( () -> belts.place( x, y, x, y, dir ) ) );
		} else {
			applyConveyorEdit( () -> belts.place( startX, startY, x, y, HomeConveyors.Direction.EAST ) );
		}
		return true;
	}

	private void quoteConveyorUpgrade( int x, int y, int endX, int endY ){
		HomeConveyors.Upgrade quote = HomeData.conveyors().quote( x, y, endX, endY );
		if (quote.count() == 0){
			toast( msg( "conveyor_no_upgrade" ) );
			return;
		}
		add( new WndOptions( msg( "conveyor_upgrade" ),
				msg( "conveyor_upgrade_quote", quote.count(), costText( quote.cost ) ),
				msg( "conveyor_upgrade" ), msg( "cancel" ) ){
			@Override
			protected void onSelect( int index ){
				if (index == 0) applyConveyorEdit( () -> HomeData.conveyors().upgrade( x, y, endX, endY ) );
			}
		} );
	}

	private void openConveyor( HomeConveyors.Belt belt ){
		HomeConveyors belts = HomeData.conveyors();
		String[] speed = {"1", "1.35", "1.65"};
		String title = msg( "conveyor_tier_" + belt.level() );
		String status = msg( "conveyor_status", belt.amount(), belt.capacity(), speed[belt.level() - 1] );
		if (belt.filter() != null){
			int available = belts.pickupAvailable( belt ), stock = belts.pickupStock( belt );
			status += "\n" + msg( "conveyor_pickup", resourceName( belt.filter().key ), available, stock );
			if (available < stock) status += "\n" + msg( "conveyor_return" );
		}
		if (belt.damaged()){
			if (belt.repairing()){
				add( new WndOptions( title, status + "\n" + msg( "conveyor_repairing" ), msg( "cancel" ) ) );
			} else {
				add( new WndOptions( title, status + "\n" + msg( "repair_cost", costText( belts.repairCost( belt ) ) ),
						msg( "repair" ), msg( "conveyor_remove" ), msg( "cancel" ) ){
					@Override
					protected void onSelect( int index ){
						if (index == 0) applyConveyorEdit( () -> belts.repair( belt, System.currentTimeMillis() ) );
						if (index == 1) applyConveyorEdit( () -> belts.remove( belt ) );
					}
				} );
			}
			return;
		}
		add( new WndOptions( title, status, msg( "conveyor_output" ), msg( "conveyor_input" ),
				msg( "conveyor_alternate" ), msg( "conveyor_upgrade" ), msg( "conveyor_remove" ), msg( "cancel" ) ){
			@Override
			protected void onSelect( int index ){
				switch (index){
					case 0: chooseConveyorDirection( msg( "conveyor_output" ),
							dir -> applyConveyorEdit( () -> belts.turn( belt, dir ) ) ); break;
					case 1: chooseConveyorInput( belt ); break;
					case 2: chooseConveyorAlternate( belt ); break;
					case 3: quoteConveyorUpgrade( belt.x, belt.y, belt.x, belt.y ); break;
					case 4: applyConveyorEdit( () -> belts.remove( belt ) ); break;
					default: break;
				}
			}
		} );
	}

	private void chooseConveyorAlternate( HomeConveyors.Belt belt ){
		add( new WndOptions( msg( "conveyor_alternate" ), msg( "conveyor_alternate_help" ),
				msg( "conveyor_alternate" ), msg( "conveyor_disable_alternate" ), msg( "cancel" ) ){
			@Override
			protected void onSelect( int index ){
				if (index == 0) chooseConveyorDirection( msg( "conveyor_alternate" ), dir ->
						applyConveyorEdit( () -> HomeData.conveyors().alternate( belt, dir ) ) );
				if (index == 1) applyConveyorEdit( () -> HomeData.conveyors().alternate( belt, null ) );
			}
		} );
	}

	private void chooseConveyorDirection( String title, java.util.function.Consumer<HomeConveyors.Direction> action ){
		HomeConveyors.Direction[] dirs = HomeConveyors.Direction.values();
		String[] options = {msg( "conveyor_north" ), msg( "conveyor_east" ), msg( "conveyor_south" ),
				msg( "conveyor_west" ), msg( "cancel" )};
		add( new WndOptions( title, msg( "conveyor_direction" ), options ){
			@Override
			protected void onSelect( int index ){
				if (index < dirs.length) action.accept( dirs[index] );
			}
		} );
	}

	private void chooseConveyorInput( HomeConveyors.Belt belt ){
		HomeConveyors belts = HomeData.conveyors();
		add( new WndOptions( msg( "conveyor_input" ), msg( "conveyor_input_help" ),
				msg( "conveyor_input" ), msg( "conveyor_disable_input" ), msg( "cancel" ) ){
			@Override
			protected void onSelect( int index ){
				if (index == 1) applyConveyorEdit( () -> belts.intake( belt, null, null ) );
				if (index == 0) chooseConveyorDirection( msg( "conveyor_input" ), side -> {
					ArrayList<HomeMine.Resource> resources = new ArrayList<>();
					ArrayList<String> labels = new ArrayList<>();
					for (HomeMine.Resource resource : HomeMine.Resource.values()){
						if (belts.intakeAvailable( belt, side, resource )){
							resources.add( resource );
							labels.add( resourceName( resource.key ) );
						}
					}
					if (resources.isEmpty()){
						toast( msg( "conveyor_no_terminal" ) );
						return;
					}
					labels.add( msg( "cancel" ) );
					//修复：匿名 WndOptions 内部直接调用 add() 会落到已关闭销毁的父弹窗上导致 members==null NPE，必须显式挂到 HomeScene
					HomeScene.this.add( new WndOptions( msg( "conveyor_input" ), msg( "conveyor_input_help" ),
							labels.toArray( new String[0] ) ){
						@Override
						protected void onSelect( int selection ){
							if (selection < resources.size()) applyConveyorEdit( () -> belts.intake( belt, side, resources.get( selection ) ) );
						}
					} );
				} );
			}
		} );
	}

	private void applyConveyorEdit( java.util.function.Supplier<HomeConveyors.Result> action ){
		if (defense != null && defense.active) return;
		boolean transferred = HomeData.settleMineTransport( System.currentTimeMillis() ).changed;
		HomeConveyors.Result result = action.get();
		if (transferred || result == HomeConveyors.Result.OK){
			retryConveyorEntrance();
			HomeData.saveNow();
			drawConveyors();
			markTerrainDirty();
			refreshResources();
		}
		if (result != HomeConveyors.Result.OK){
			toast( msg( "conveyor_result_" + result.name().toLowerCase( java.util.Locale.ROOT ) ) );
		}
	}

	private void retryConveyorEntrance(){
		if (HomeData.conveyors().findEntrance()){
			markTerrainDirty();
			drawConveyors();
		}
	}

	private void blastConveyors( float x, float y, float radius ){
		HomeConveyors belts = HomeData.conveyors();
		boolean transferred = HomeData.settleMineTransport( System.currentTimeMillis() ).changed;
		if (belts.blast( x, y, radius ) || transferred){
			HomeData.saveNow();
			drawConveyors();
			refreshResources();
		}
	}

	private void drawConveyors(){
		if (conveyorLayer == null) return;
		if (conveyorMarks != null){
			conveyorLayer.erase( conveyorMarks );
			conveyorMarks.destroy();
		}
		conveyorMarks = new Group();
		conveyorLayer.add( conveyorMarks );
		conveyorCargo.clear();
		conveyorConnectedOutlines.clear();
		HomeConveyors belts = HomeData.conveyors();
		java.util.Set<HomeConveyors.Belt> connected = belts.connectedBelts();
		int cx = belts.entranceCenterX(), cy = belts.entranceCenterY();
		if (!belts.smallEntrance() && belts.entranceAt( cx, cy )){
			int ix = (cx - 1) * TILE, iy = (cy - 1) * TILE;
			conveyorMark( ix, iy, 3 * TILE, 1, 0xAA969387 );
			conveyorMark( ix, iy + 3 * TILE - 1, 3 * TILE, 1, 0xAA969387 );
			conveyorMark( ix, iy, 1, 3 * TILE, 0xAA969387 );
			conveyorMark( ix + 3 * TILE - 1, iy, 1, 3 * TILE, 0xAA969387 );
		}
		for (HomeConveyors.Belt belt : belts.all()){
			int x = belt.x * TILE, y = belt.y * TILE;
			int tint = belt.damaged() ? 0xFF92524B : belt.level() == 1 ? 0xFF88969D
					: belt.level() == 2 ? 0xFFDBAB50 : 0xFF7EDBD8;
			conveyorMark( x + 4, y + 4, 8, 8, 0xFF373735 );
			HomeConveyors.Direction output = belt.direction();
			for (HomeConveyors.Direction side : HomeConveyors.Direction.values()){
				HomeConveyors.Belt neighbor = belts.at( belt.x + side.dx, belt.y + side.dy );
				HomeConveyors.Direction reverse = HomeConveyors.Direction.values()[(side.ordinal() + 2) % 4];
				boolean input = neighbor != null && (neighbor.direction() == reverse || neighbor.alternate() == reverse);
				if (input || side == output || side == belt.source() || side == belt.alternate()){
					float lx = Math.min( x + 6, x + 6 + side.dx * 6 );
					float ly = Math.min( y + 6, y + 6 + side.dy * 6 );
					conveyorMark( lx, ly, 4 + 6 * Math.abs( side.dx ), 4 + 6 * Math.abs( side.dy ), tint );
				}
			}
			conveyorMark( x + 7 + output.dx * 5, y + 7 + output.dy * 5, 2, 2, 0xFFF2EFE1 );
			if (belt.alternate() != null){
				HomeConveyors.Direction side = belt.alternate();
				conveyorMark( x + 7 + side.dx * 5, y + 7 + side.dy * 5, 2, 2, 0xFFABE4BD );
			}
			if (connected.contains( belt )){
				//连通绿色呼吸描边（四边 1px，在 updateConveyorCargo 中按正弦呼吸调 alpha）
				conveyorConnectedOutlines.add( conveyorMark( x, y, TILE, 1, 0xFF4CE87A ) );
				conveyorConnectedOutlines.add( conveyorMark( x, y + TILE - 1, TILE, 1, 0xFF4CE87A ) );
				conveyorConnectedOutlines.add( conveyorMark( x, y + 1, 1, TILE - 2, 0xFF4CE87A ) );
				conveyorConnectedOutlines.add( conveyorMark( x + TILE - 1, y + 1, 1, TILE - 2, 0xFF4CE87A ) );
			}
			if (belt.cargo() != null && belt.amount() > 0){
				int resourceIndex = java.util.Arrays.asList( RES_KEYS ).indexOf( belt.cargo().key );
				if (resourceIndex >= 0) conveyorCargo.add( new ConveyorCargo( belt, resourceIndex ) );
			}
		}
		if (conveyorStartX >= 0){
			conveyorMark( conveyorStartX * TILE, conveyorStartY * TILE, TILE, TILE, 0x6693EEAA );
		}
		updateConveyorCargo();
	}

	private void updateConveyorCargo(){
		long now = System.currentTimeMillis();
		for (ConveyorCargo cargo : conveyorCargo) cargo.update( now );
		if (!conveyorConnectedOutlines.isEmpty()){
			conveyorPulseT += Game.elapsed;
			float alpha = 0.25f + 0.70f * (0.5f + 0.5f * (float)Math.sin( conveyorPulseT * 3.5f ));
			for (ColorBlock edge : conveyorConnectedOutlines){
				edge.alpha( alpha );
			}
		}
	}

	private class ConveyorCargo {
		final HomeConveyors.Belt belt;
		final Image icon;
		HomeConveyors.Direction output;
		long checkDirectionAt;
		final float damagedProgress;

		ConveyorCargo( HomeConveyors.Belt belt, int resourceIndex ){
			this.belt = belt;
			long now = System.currentTimeMillis();
			output = belt.direction();
			damagedProgress = belt.progress( now );
			icon = HomeResourceArt.icon( resourceIndex, 8f );
			conveyorMarks.add( icon );
		}

		void update( long now ){
			float progress = Math.min( 0.92f, belt.damaged() ? damagedProgress : belt.progress( now ) );
			if (belt.alternate() != null && now >= checkDirectionAt){
				output = HomeData.conveyors().cargoDirection( belt, now );
				checkDirectionAt = now + 150;
			}
			HomeConveyors.Direction direction = progress < 0.5f ? belt.entry() : output;
			float distance = Math.abs( progress * 2f - 1f ) * TILE * 0.5f;
			icon.x = belt.x * TILE + TILE * 0.5f - icon.width() * 0.5f + (direction == null ? 0 : direction.dx * distance);
			icon.y = belt.y * TILE + TILE * 0.5f - icon.height() * 0.5f + (direction == null ? 0 : direction.dy * distance);
		}
	}

	private ColorBlock conveyorMark( float x, float y, float w, float h, int color ){
		ColorBlock mark = new ColorBlock( w, h, color );
		mark.x = x;
		mark.y = y;
		conveyorMarks.add( mark );
		return mark;
	}


	/** v12：高草生长结算；格被建筑/资源/单位占用时推迟。 */
	private void settleTerrainGrowth(){
		boolean changed = HomeTerrain.settle( System.currentTimeMillis(), new HomeTerrain.Occupancy(){
			@Override
			public boolean free( int cellX, int cellY ){
				return terrainCellFree( cellX, cellY );
			}
		} );
		if (changed){
			markTerrainDirty();
			HomeData.saveNow();
		}
	}

	/** 生长结算用占格检查：静态对象 + 场景单位。 */
	private boolean terrainCellFree( int x, int y ){
		if (HomeData.conveyors().overlaps( x, y, 1, 1 )) return false;
		for (HomeBuilding hb : HomeData.buildings()){
			if (x >= hb.x && x < hb.x + hb.w && y >= hb.y && y < hb.y + hb.h) return false;
		}
		for (HomeFarmPlot plot : HomeData.farmPlots()){
			int s = HomeFarmPlot.SIZE;
			if (x >= plot.x && x < plot.x + s && y >= plot.y && y < plot.y + s) return false;
		}
		for (HomeResourceNode node : HomeData.nodes()){
			int s = node.size();
			if (x >= node.x && x < node.x + s && y >= node.y && y < node.y + s) return false;
		}
		for (HomeLivestock live : HomeData.livestock()){
			if (live.x == x && live.y == y) return false;
		}
		for (Soldier s : soldiers){
			if (!s.dead && cellX( s.x ) == x && cellY( s.y ) == y) return false;
		}
		for (WorkerView w : workers){
			if (cellX( w.x ) == x && cellY( w.y ) == y) return false;
		}
		for (LivestockView v : livestockViews){
			if (cellX( v.x ) == x && cellY( v.y ) == y) return false;
		}
		if (mouseView != null && !mouseView.done
				&& cellX( mouseView.x ) == x && cellY( mouseView.y ) == y) return false;
		if (defense != null && defense.active){
			for (Monster m : defense.monsters){
				if (!m.dead && cellX( m.x ) == x && cellY( m.y ) == y) return false;
			}
		}
		return true;
	}

	private static int cellX( float wx ){ return (int)Math.floor( wx / TILE ); }
	private static int cellY( float wy ){ return (int)Math.floor( wy / TILE ); }

	/** v12：建筑阻挡移动后，交付/卸货目标改为建筑最近的边缘点。 */
	private static float edgeX( HomeBuilding hb, float wx ){
		return Math.max( hb.worldX(), Math.min( wx, hb.worldX() + hb.worldW() ) );
	}

	private static float edgeY( HomeBuilding hb, float wy ){
		return Math.max( hb.worldY(), Math.min( wy, hb.worldY() + hb.worldH() ) );
	}

	/** v12：所有地面单位（含怪物/牲畜）走过高草都会踏平。 */
	private void trampleUnderUnits(){
		long now = System.currentTimeMillis();
		boolean changed = false;
		for (Soldier s : soldiers){
			if (!s.dead && !s.troop.airborne() && trampleAt( s.x, s.y, now )) changed = true;
		}
		for (WorkerView w : workers){
			if (trampleAt( w.x, w.y, now )) changed = true;
		}
		for (LivestockView v : livestockViews){
			if (trampleAt( v.x, v.y, now )) changed = true;
		}
		if (mouseView != null && !mouseView.done && trampleAt( mouseView.x, mouseView.y, now )){
			changed = true;
		}
		if (defense != null && defense.active){
			for (Monster m : defense.monsters){
				if (!m.dead && trampleAt( m.x, m.y, now )) changed = true;
			}
		}
		if (changed){
			markTerrainDirty();
			terrainSavePending = true;
			terrainSaveTimer = 3f;
		}
	}

	private boolean trampleAt( float wx, float wy, long now ){
		int cx = cellX( wx );
		int cy = cellY( wy );
		if (!HomeTerrain.trample( cx, cy, now )) return false;
		if (leafEmitter != null){
			leafEmitter.pos( cx * TILE + 8f, cy * TILE + 8f );
			leafEmitter.burst( LeafParticle.GENERAL, 4 );
		}
		return true;
	}

	/** 草坪：繁花图集里的带花短草地，5 个变体。 */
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

	/** 土地：洞穴图集地面，3 个变体。 */
	private static int dirtFrame( int x, int y ){
		long h = (x * 83492791L) ^ (y * 2654435761L);
		int v = (int)((h & 0x7FFFFFFFFFFFFFFFL) % 3);
		switch (v){
			case 0: return DungeonTileSheet.FLOOR;
			case 1: return DungeonTileSheet.FLOOR_ALT_1;
			default: return DungeonTileSheet.FLOOR_ALT_2;
		}
	}

	/** 水面：繁花图集自带 16 向水岸拼接；中心透明处由 SkinnedBlock 显示。 */
	private static int waterFrame( int x, int y ){
		int top = stitchType( HomeTerrain.get( x, y - 1 ) );
		int right = stitchType( HomeTerrain.get( x + 1, y ) );
		int bottom = stitchType( HomeTerrain.get( x, y + 1 ) );
		int left = stitchType( HomeTerrain.get( x - 1, y ) );
		return DungeonTileSheet.stitchWaterTile( top, right, bottom, left );
	}

	private static int stitchType( HomeTerrain.Ground ground ){
		switch (ground){
			case LAWN: return Terrain.GRASS;
			case TALL_GRASS: return Terrain.HIGH_GRASS;
			case DIRT: return Terrain.EMPTY;
			default: return -1; //水面相邻：不拼接
		}
	}

	private void addDecorationIfFree( int tileX, int tileY, int frame ){
		HomeTerrain.Ground g = HomeTerrain.get( tileX, tileY );
		if (g != HomeTerrain.Ground.LAWN && g != HomeTerrain.Ground.DIRT) return;
		addDecoration( tileX, tileY, frame );
	}

	private void addDecoration( int tileX, int tileY, int frame ){
		Image img = new Image( Assets.Environment.TILES_FLOWER );
		img.frame( tileFilm.get( frame ) );
		img.x = tileX * TILE;
		img.y = tileY * TILE;
		add( img );
	}

	/** Y-sort 排序键：对象底边的世界 y（y 向下，值越大越靠前）。 */
	private interface YSortKey {
		float y();
	}

	/**
	 * 世界对象 Y-sort 层：每帧按底边 y 升序重排成员，绘制顺序即遮挡顺序。
	 * <p>只在顺序确实变化时才重排（先做一遍 O(n) 有序性检查），避免无谓分配。
	 */
	private class YSortLayer extends Group {

		private final IdentityHashMap<Gizmo, YSortKey> keys = new IdentityHashMap<>();
		private final ArrayList<Gizmo> live = new ArrayList<>();

		synchronized Gizmo add( Gizmo g, YSortKey key ){
			keys.put( g, key );
			return add( g );
		}

		@Override
		public synchronized Gizmo erase( Gizmo g ){
			keys.remove( g );
			return super.erase( g );
		}

		@Override
		public synchronized Gizmo remove( Gizmo g ){
			keys.remove( g );
			return super.remove( g );
		}

		@Override
		public synchronized void clear(){
			keys.clear();
			super.clear();
		}

		@Override
		public synchronized void destroy(){
			keys.clear();
			live.clear();
			super.destroy();
		}

		private float keyOf( Gizmo g ){
			YSortKey key = keys.get( g );
			if (key != null) return key.y();
			return g instanceof Visual ? ((Visual)g).y : 0f;
		}

		/** 每帧调用一次（在 update 末尾、绘制之前）。 */
		synchronized void sortNow(){
			if (members == null) return;
			int n = members.size();
			if (n <= 1) return;

			boolean needSort = false;
			boolean hasHole = false;
			float prev = Float.NEGATIVE_INFINITY;
			for (int i = 0; i < n; i++){
				Gizmo g = members.get( i );
				if (g == null){
					hasHole = true;
					continue;
				}
				float k = keyOf( g );
				if (k < prev) needSort = true;
				prev = k;
			}
			if (!needSort && !hasHole) return;

			live.clear();
			for (int i = 0; i < n; i++){
				Gizmo g = members.get( i );
				if (g != null) live.add( g );
			}
			//稳定排序：键相同时保持原添加顺序，避免每帧来回跳
			live.sort( (a, b) -> Float.compare( keyOf( a ), keyOf( b ) ) );
			members.clear();
			members.addAll( live );
			length = live.size();
		}
	}

	private void buildBuildings(){
		for (HomeBuildingView v : buildingViews){
			v.killAndErase();
			v.destroy();
		}
		buildingViews.clear();
		for (HomeBuildingView[] row : wallViews) Arrays.fill( row, null );
		for (HomeBuilding hb : HomeData.buildings()){
			registerBuildingView( hb );
		}
		for (HomeBuildingView view : buildingViews){
			if (view.building.type == HomeBuilding.Type.WALL) view.refreshWall();
		}
		drawConveyors();
	}

	/** 重建全部建筑视图（人机来袭结算后立即显示损坏裂纹；真人战报由下次进家园重建覆盖）。 */
	public void refreshBuildingViews(){
		buildBuildings();
	}

	/** 人机来袭战败/弃防结算后同步刷新资源栏、建筑损坏裂纹与存活驻军（清除阵亡残留）。 */
	public void refreshAfterBotSettlement(){
		refreshResources();
		refreshBuildingViews();
		buildSoldiers();
	}

	/** 单座建筑增量加视图（拖动连铺城墙时避免整表重建）。 */
	private void addBuildingView( HomeBuilding hb ){
		registerBuildingView( hb );
		if (hb.type == HomeBuilding.Type.WALL) refreshWallNeighborhood( hb.x, hb.y );
	}

	private void registerBuildingView( HomeBuilding hb ){
		HomeBuildingView v = new HomeBuildingView( hb );
		buildingViews.add( v );
		//地面陷阱铺在地面层（低于 ysortLayer），避免压在路过单位身上；立体建筑走 Y-sort
		if (hb.type.trap()){
			fieldLayer.add( v );
		} else {
			ysortLayer.add( v, () -> v.building.worldY() + v.building.worldH() );
		}
		if (hb.type == HomeBuilding.Type.WALL && insideWallGrid( hb.x, hb.y )) wallViews[hb.y][hb.x] = v;
	}

	private boolean insideWallGrid( int x, int y ){
		return x >= 0 && y >= 0 && x < MAP_TILES && y < MAP_TILES;
	}

	private HomeBuildingView wallViewAt( int x, int y ){
		return insideWallGrid( x, y ) ? wallViews[y][x] : null;
	}

	private boolean hasConnectedWall( int x, int y ){
		HomeBuildingView view = wallViewAt( x, y );
		return view != null && view.visible && view.building.operational();
	}

	private int wallConnections( HomeBuilding wall ){
		if (!hasConnectedWall( wall.x, wall.y )) return 0;
		return HomeBuildingArt.wallConnections( wall.x, wall.y, this::hasConnectedWall );
	}

	private void refreshWallAt( int x, int y ){
		HomeBuildingView view = wallViewAt( x, y );
		if (view != null) view.refreshWall();
	}

	private void refreshWallNeighborhood( int x, int y ){
		refreshWallAt( x, y );
		refreshWallAt( x, y - 1 );
		refreshWallAt( x + 1, y );
		refreshWallAt( x, y + 1 );
		refreshWallAt( x - 1, y );
	}

	private void buildFarmPlots(){
		for (FarmPlotView v : farmViews){
			v.killAndErase();
			v.destroy();
		}
		farmViews.clear();
		for (HomeFarmPlot plot : HomeData.farmPlots()){
			FarmPlotView v = new FarmPlotView( plot );
			farmViews.add( v );
			farmLayer.add( v );
		}
	}

	//******************************** 资源节点与牲畜 ********************************

	/** 只重建资源节点视图；animateTrees = 全图树木重新播放成长动画。 */
	private void buildNodeViews( boolean animateTrees ){
		for (ResourceNodeView v : nodeViews){
			v.dispose();
		}
		nodeViews.clear();
		for (HomeResourceNode node : HomeData.nodes()){
			ResourceNodeView v = new ResourceNodeView( node, animateTrees );
			nodeViews.add( v );
			ysortLayer.add( v, () -> v.bottomY );
		}
	}

	/** 重建资源节点与牲畜视图（节点被采空、牲畜被吃掉后调用）。 */
	private void buildField( boolean animateTrees ){
		buildNodeViews( animateTrees );

		//地面材料堆：到期（2 小时）先清掉再重建视图
		HomeData.purgeExpiredDrops( System.currentTimeMillis() );
		for (DropView v : dropViews){
			v.dispose();
		}
		dropViews.clear();
		for (HomeData.Drop d : HomeData.drops()){
			DropView v = new DropView( d );
			dropViews.add( v );
			ysortLayer.add( v, () -> v.drop.y );
		}

		for (ChessChestView v : chessChestViews){
			v.dispose();
		}
		chessChestViews.clear();
		for (HomeChessChest chest : HomeData.chessChests()){
			ChessChestView v = new ChessChestView( chest );
			chessChestViews.add( v );
			ysortLayer.add( v, () -> v.bottomY );
		}

		for (LivestockView v : livestockViews){
			v.dispose();
		}
		livestockViews.clear();
		for (HomeLivestock live : HomeData.livestock()){
			LivestockView v = new LivestockView( live );
			livestockViews.add( v );
			ysortLayer.add( v, () -> v.y );
		}
	}

	/** 命中该世界坐标的资源节点（树/石堆/金矿按占地矩形判定）。 */
	private HomeResourceNode nodeAtWorld( float wx, float wy ){
		for (HomeResourceNode node : HomeData.nodes()){
			if (wx >= node.x * 16f && wx <= (node.x + node.size()) * 16f
					&& wy >= node.y * 16f && wy <= (node.y + node.size()) * 16f){
				return node;
			}
		}
		return null;
	}

	/** 命中该世界坐标的地面材料堆（图标半径约 10px）。 */
	private HomeData.Drop dropAtWorld( float wx, float wy ){
		for (HomeData.Drop d : HomeData.drops()){
			if (Math.hypot( wx - d.x, wy - d.y ) <= 10f){
				return d;
			}
		}
		return null;
	}

	/** 命中该世界坐标的地牢之奕 2×2 宝箱。 */
	private HomeChessChest chessChestAtWorld( float wx, float wy ){
		for (HomeChessChest chest : HomeData.chessChests()){
			if (wx >= chest.x * 16f && wx <= (chest.x + HomeChessChest.SIZE) * 16f
					&& wy >= chest.y * 16f && wy <= (chest.y + HomeChessChest.SIZE) * 16f){
				return chest;
			}
		}
		return null;
	}

	/** 开启地牢之奕每日首胜 2×2 宝箱，发放随机 1~3 种资源并移除视图。 */
	private void openChessChest( HomeChessChest chest ){
		if (chest == null) return;
		if (defense != null && defense.active){
			toast( msg( "defense_running" ) );
			return;
		}
		java.util.List<HomeChessChest.RollEntry> entries = HomeData.openChessChest( chest );
		if (entries == null) return;
		for (int i = chessChestViews.size() - 1; i >= 0; i--){
			ChessChestView v = chessChestViews.get( i );
			if (v.chest == chest){
				v.dispose();
				chessChestViews.remove( i );
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.GOLD );
		refreshResources();
		StringBuilder sb = new StringBuilder();
		sb.append( "开启了地牢之奕胜利宝箱，获得：\n" );
		for (HomeChessChest.RollEntry e : entries){
			sb.append( "\n• " ).append( e.label ).append( " +" ).append( e.gained );
			if (e.gained < e.rolled){
				sb.append( "（抽中 " ).append( e.rolled ).append( "，已达仓库上限）" );
			}
		}
		addToFront( new com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage( sb.toString() ) );
	}

	/**
	 * 点资源点：选中单位里有骷髅自爆兵就下令自爆采集（白色描边标记目标），
	 * 其余选中单位按普通移动走过去；没有自爆兵时等价于移动指令（统一打断入口）。
	 */
	private void orderBombNode( HomeResourceNode node ){
		if (node == null || unitOps.selectionCount() <= 0) return;
		if (defense != null && defense.active){
			toast( msg( "bomb_in_battle" ) );
			return;
		}
		float tx = node.centerWorldX(), ty = node.centerWorldY();
		boolean anyBomber = false;
		for (HomeUnit u : new ArrayList<>( unitOps.selectedUnits() )){
			if (u instanceof Soldier
					&& ((Soldier)u).troop.trait == HomeTroop.Trait.SKELETON_BOMBER){
				((Soldier)u).commandBombNode( node );
				anyBomber = true;
			} else {
				u.commandMove( tx, ty );
			}
		}
		if (anyBomber){
			setBombTargetOutline( node, true );
			toast( msg( "bomb_node_order" ) );
		}
		if (!DeviceCompat.isDesktop()){
			unitOps.clearSelection();
		}
	}

	/** 资源点白色描边开关（按节点实例找视图）。 */
	private void setBombTargetOutline( HomeResourceNode node, boolean on ){
		for (ResourceNodeView v : nodeViews){
			if (v.node == node){
				v.setOutlined( on );
				return;
			}
		}
	}

	/** 若已没有士兵在炸该节点，撤销描边（行为 exit / 结点被采空时调用）。 */
	private void refreshBombOutline( HomeResourceNode node ){
		if (node == null) return;
		for (Soldier s : soldiers){
			if (!s.dead && s.bombTargetNode() == node) return;
		}
		setBombTargetOutline( node, false );
	}

	/** 拾取一堆地面材料：满仓时留在原地并提示。 */
	private void pickupDrop( HomeData.Drop d ){
		if (d == null) return;
		int added = HomeData.gain( d.key, d.amount );
		if (added <= 0){
			toast( msg( "drop_full", msg( "res_" + d.key ) ) );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.CLICK, 0.6f, 1.1f );
		d.amount -= added;
		HomeData.saveNow();
		PickupFlyFx fx = new PickupFlyFx( d.key, d.x, d.y );
		pickupFxs.add( fx );
		ui.add( fx );
		ui.bringToFront( fx );
		if (d.amount <= 0){
			HomeData.removeDrop( d );
			removeDropView( d );
		} else {
			updateDropView( d );
		}
		refreshResources();
	}

	/** 离开家园：自动拾取所有地面材料，装不下的留在原地（下次回来还能捡）。 */
	private void pickupAllDrops(){
		for (HomeData.Drop d : new ArrayList<>( HomeData.drops() )){
			int added = HomeData.gain( d.key, d.amount );
			if (added <= 0) continue;
			d.amount -= added;
			if (d.amount <= 0) HomeData.removeDrop( d );
		}
		HomeData.saveNow();
	}

	private void removeDropView( HomeData.Drop d ){
		for (int i = dropViews.size() - 1; i >= 0; i--){
			DropView v = dropViews.get( i );
			if (v.drop == d){
				v.dispose();
				dropViews.remove( i );
			}
		}
	}

	private void updateDropView( HomeData.Drop d ){
		for (DropView v : dropViews){
			if (v.drop == d){
				v.sync();
				return;
			}
		}
	}

	/** 地面材料堆：到期消失；图标轻微浮动。 */
	private void updateDrops( float dt ){
		if (HomeData.purgeExpiredDrops( System.currentTimeMillis() )){
			for (int i = dropViews.size() - 1; i >= 0; i--){
				DropView v = dropViews.get( i );
				if (!HomeData.drops().contains( v.drop )){
					v.dispose();
					dropViews.remove( i );
				}
			}
			HomeData.saveNow();
		}
		for (DropView v : dropViews) v.update( dt );
		for (int i = pickupFxs.size() - 1; i >= 0; i--){
			PickupFlyFx fx = pickupFxs.get( i );
			fx.step( dt );
			if (fx.done){
				fx.killAndErase();
				fx.destroy();
				pickupFxs.remove( i );
			}
		}
	}

	/** 地面材料堆视图：资源图标 + 数量。 */
	private class DropView extends Group {

		final HomeData.Drop drop;
		final Image icon;
		final RenderedText count;
		float t;

		DropView( HomeData.Drop drop ){
			this.drop = drop;
			icon = new Image( resourceTexture( drop.key ) );
			icon.scale.set( 0.5f );
			add( icon );
			count = new RenderedText( String.valueOf( drop.amount ), 7 );
			add( count );
			sync();
		}

		void update( float dt ){
			t += dt;
			sync();
		}

		void sync(){
			float bob = (float)Math.sin( t * 3f ) * 1.2f;
			icon.x = Math.round( drop.x - icon.width() * 0.25f );
			icon.y = Math.round( drop.y - 8f + bob );
			count.text( String.valueOf( drop.amount ) );
			count.x = Math.round( drop.x - count.width() / 2f );
			count.y = Math.round( drop.y - 20f + bob );
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	/** 2026-12-10：地牢之奕每日首胜家园 2×2 宝箱视图。 */
	private class ChessChestView extends Group {

		final HomeChessChest chest;
		final Image icon;
		final RenderedText tag;
		final float bottomY;
		float t;

		ChessChestView( HomeChessChest chest ){
			this.chest = chest;
			this.bottomY = (chest.y + HomeChessChest.SIZE) * 16f;
			icon = new ItemSprite( ItemSpriteSheet.CHEST );
			float scale = 28f / Math.max( icon.width, icon.height );
			icon.scale.set( scale );
			icon.x = Math.round( chest.centerWorldX() - icon.width() / 2f );
			icon.y = Math.round( chest.centerWorldY() - icon.height() / 2f );
			add( icon );
			tag = new RenderedText( "棋局宝箱", 6 );
			tag.hardlight( 0xFFE680 );
			tag.x = Math.round( chest.centerWorldX() - tag.width() / 2f );
			tag.y = Math.round( chest.y * 16f - 7f );
			add( tag );
		}

		void update( float dt ){
			t += dt;
			float bob = (float)Math.sin( t * 3.2f ) * 1.1f;
			icon.y = Math.round( chest.centerWorldY() - icon.height() / 2f + bob );
			tag.y = Math.round( chest.y * 16f - 7f + bob * 0.6f );
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	/** 拾取材料：世界坐标 → 资源栏图标，落地后滚动数字。 */
	private class PickupFlyFx extends Image {

		final int index;
		final float startX, startY, endX, endY;
		float t;
		boolean landed;
		boolean done;

		PickupFlyFx( String key, float wx, float wy ){
			super( resourceTexture( key ) );
			index = resourceIndex( key );
			origin.set( width / 2f, height / 2f );
			scale.set( 0.5f );
			com.watabou.utils.Point screen = Camera.main.cameraToScreen( wx, wy );
			startX = screen.x - width / 2f;
			startY = screen.y - height / 2f;
			endX = resourceIconCx[index] - width / 2f;
			endY = resourceIconCy[index] - height / 2f;
			x = startX;
			y = startY;
		}

		void step( float dt ){
			if (done) return;
			t += dt;
			float p = Math.min( 1f, t / 0.45f );
			p = 1f - (1f - p) * (1f - p);
			x = startX + (endX - startX) * p;
			y = startY + (endY - startY) * p;
			if (p >= 1f){
				if (!landed){
					landed = true;
					startResourceRoll( index, HomeData.amount( RES_KEYS[index] ) );
				}
				done = true;
			}
		}
	}

	/** 资源键 → 资源栏图标下标（wood/stone/food/diamond/iron/gold）。 */
	private static int resourceIndex( String key ){
		for (int i = 0; i < RES_KEYS.length; i++){
			if (RES_KEYS[i].equals( key )) return i;
		}
		return 0;
	}

	/** 仅挂在绘制层。优先选择营地旁空地，建筑移动后重新选址，不占用地块或单位名额。 */
	private void positionDoll(){
		HomeBuilding camp = HomeData.camp();
		int cx = camp == null ? MAP_TILES / 2 : camp.x + camp.w / 2;
		int cy = camp == null ? MAP_TILES / 2 : camp.y + camp.h + 2;
		for (int r = 0; r < MAP_TILES; r++){
			for (int y = cy-r; y <= cy+r; y++){
				if (y < 2 || y >= MAP_TILES-1) continue;
				int step = Math.abs(y-cy) == r ? 1 : 2*r;
				for (int x = cx-r; x <= cx+r; x += step){
					if (x < 1 || x >= MAP_TILES-1 || !dollSpace(x, y)) continue;
					succubusDoll.x = (x+.5f)*TILE - succubusDoll.width()/2;
					succubusDoll.y = (y+1)*TILE - succubusDoll.height();
					succubusDoll.visible = true;
					return;
				}
			}
		}
		succubusDoll.visible = false;
	}

	private boolean dollSpace(int x, int y){
		HomeTerrain.Ground ground = HomeTerrain.get(x, y);
		return (ground == HomeTerrain.Ground.LAWN || ground == HomeTerrain.Ground.DIRT)
				&& pointClearOfBuildings((x+.5f)*TILE, (y+.5f)*TILE)
				&& terrainCellFree(x, y) && terrainCellFree(x, y-1);
	}

	/** 生成可爱老鼠视图：在地图空地随机取出生点（避开建筑矩形）。 */
	private void spawnCuteMouse(){
		if (mouseView != null) return;
		float px = 0f, py = 0f;
		for (int tries = 0; tries < 20; tries++){
			px = Random.Float( 3, MAP_TILES - 3 ) * TILE;
			py = Random.Float( 3, MAP_TILES - 3 ) * TILE;
			if (pointClearOfBuildings( px, py )) break;
		}
		MouseView mouse = new MouseView( px, py );
		mouseView = mouse;
		ysortLayer.add( mouse, () -> mouse.y );
	}

	/** 出生点是否不落在任何建筑矩形（含 1 格外扩）内 */
	private boolean pointClearOfBuildings( float px, float py ){
		for (HomeBuilding hb : HomeData.buildings()){
			if (px > (hb.x - 1) * TILE && px < (hb.x + hb.w + 1) * TILE
					&& py > (hb.y - 1) * TILE && py < (hb.y + hb.h + 1) * TILE){
				return false;
			}
		}
		return true;
	}

	/** Only units assigned to the map need a scene object. */
	private void buildSoldiers(){
		for (Soldier soldier : soldiers) soldier.dispose();
		soldiers.clear();
		unitOps.clear();
		HomeData.ensureTroopUnitRecords();
		if (HomeData.reconcileGarrisons()) HomeData.saveNow();
		syncOutdoorSoldiers();
	}

	private void syncOutdoorSoldiers(){
		HashSet<HomeData.TroopUnit> outside = new HashSet<>();
		for (Soldier soldier : soldiers) if (!soldier.dead) outside.add( soldier.unit );
		outdoorSpawnPending = false;
		for (HomeData.TroopUnit unit : HomeData.troopUnits()){
			if ("".equals( unit.garrisonId() ) && !outside.contains( unit )
					&& spawnOutdoorSoldier( unit, HomeData.camp() ) == null) outdoorSpawnPending = true;
		}
	}

	private void refreshGarrisons(){
		garrisonWalkable = null;
		if (defense != null && defense.active) return;
		boolean changed = HomeData.reconcileGarrisons();
		if (changed || outdoorSpawnPending) syncOutdoorSoldiers();
		if (changed) HomeData.saveNow();
	}

	private Soldier spawnSoldier( HomeData.TroopUnit unit, HomeBuilding home, float x, float y ){
		Soldier soldier = new Soldier( unit.troop, x, y, unit );
		soldier.homeBuilding = home;
		soldiers.add( soldier );
		unitOps.register( soldier );
		ysortLayer.add( soldier, () -> soldier.y );
		return soldier;
	}

	private Soldier spawnOutdoorSoldier( HomeData.TroopUnit unit, HomeBuilding origin ){
		float x = origin == null ? MAP_PX / 2f : origin.centerWorldX();
		float y = origin == null ? MAP_PX / 2f : origin.centerWorldY();
		int[] cell = origin == null ? null : garrisonExit( origin, unit.troop );
		if (cell == null) cell = outdoorCell( x, y, unit.troop );
		return cell == null ? null : spawnSoldier( unit, origin, cell[0] * TILE + TILE / 2f, cell[1] * TILE + TILE / 2f );
	}

	private int[] garrisonExit( HomeBuilding building, HomeTroop troop ){
		return HomeGarrison.exit( building, building.centerWorldX(), building.centerWorldY(),
				(x, y) -> freeSoldierCell( x, y, troop ) );
	}

	private Soldier deployGarrisonUnit( HomeBuilding building, HomeData.TroopUnit unit, int[] cell ){
		HomeData.leaveGarrison( unit );
		Soldier soldier = spawnSoldier( unit, building, cell[0] * TILE + TILE / 2f, cell[1] * TILE + TILE / 2f );
		HomeData.saveNow();
		return soldier;
	}

	private int[] outdoorCell( float x, float y, HomeTroop troop ){
		int gx = (int)(x / TILE), gy = (int)(y / TILE);
		for (int radius = 0; radius < MAP_TILES; radius++){
			for (int cy = Math.max( 0, gy - radius ); cy <= Math.min( MAP_TILES - 1, gy + radius ); cy++){
				for (int cx = Math.max( 0, gx - radius ); cx <= Math.min( MAP_TILES - 1, gx + radius ); cx++){
					if (Math.max( Math.abs( cx - gx ), Math.abs( cy - gy ) ) == radius && freeSoldierCell( cx, cy, troop )){
						return new int[]{cx, cy};
					}
				}
			}
		}
		return null;
	}

	private boolean freeSoldierCell( int x, int y, HomeTroop troop ){
		if (HomePath.blockedCell( x, y )) return false;
		for (Soldier soldier : soldiers){
			if (!soldier.dead && soldier.troop.airborne() == troop.airborne()
					&& (int)(soldier.x / TILE) == x && (int)(soldier.y / TILE) == y) return false;
		}
		if (!troop.airborne() && defense != null && defense.active){
			for (Monster monster : defense.monsters){
				if (!monster.dead && (int)(monster.x / TILE) == x && (int)(monster.y / TILE) == y) return false;
			}
		}
		return true;
	}

	private void buildUi(){
		ui = new Group();
		ui.camera = uiCamera;
		add( ui );

		float top = PAD + safe.top;
		float right = W - safe.right;
		float availW = W - safe.left - safe.right;
		boolean mobilePortrait = W < H;
		boolean compactHeader = availW < 240f;

		final float BAR_BTN = compactHeader ? 22f : 24f;
		ColorBlock topBar = new ColorBlock( availW, 1f, 0xCC16110B );
		topBar.x = align( safe.left );
		topBar.y = align( safe.top );
		ui.add( topBar );
		ColorBlock topTrim = new ColorBlock( availW, 1f, 0x88C9A24A );
		topTrim.x = align( safe.left );
		ui.add( topTrim );

		//返回键（图标提亮，避免浅绿箭头压在灰底上看不清）
		Image backIcon = Icons.LEFTARROW.get();
		backIcon.brightness( 1.35f );
		IconButton back = new IconButton( backIcon, Chrome.Type.GREY_BUTTON, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				onBackPressed();
			}
		} );
		back.setRect( align( PAD + safe.left ), align( top ), BAR_BTN, BAR_BTN );
		ui.add( back );

		//缩放键（与返回键同尺寸）
		TextButton zoomOut = new TextButton( "-", Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				zoomAt( W / 2f, H / 2f, Camera.main.zoom * 0.8f );
			}
		} );
		zoomOut.setRect( align( right - PAD - BAR_BTN * 2 - 3 ), align( top ), BAR_BTN, BAR_BTN );
		ui.add( zoomOut );

		TextButton zoomIn = new TextButton( "+", Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				zoomAt( W / 2f, H / 2f, Camera.main.zoom * 1.25f );
			}
		} );
		zoomIn.setRect( align( right - PAD - BAR_BTN ), align( top ), BAR_BTN, BAR_BTN );
		ui.add( zoomIn );

		//标题 + 战力徽章：宽屏同排并列，窄屏上下排布，绝不与左右按钮碰撞
		RenderedTextBlock title = renderTextBlock( msg( "title" ), compactHeader ? 10 : 11 );
		title.hardlight( GOLD );
		ui.add( title );

		powerPillBorder = new ColorBlock( 1f, 1f, 0x889A7642 );
		ui.add( powerPillBorder );
		powerPillBg = new ColorBlock( 1f, 1f, 0xDD22190F );
		ui.add( powerPillBg );
		powerText = renderTextBlock( compactHeader ? 7 : 8 );
		powerText.hardlight( 0xFFE38A );
		ui.add( powerText );

		float centerLeft = back.right() + 4f;
		float centerRight = zoomOut.left() - 4f;
		float centerSpan = Math.max( 24f, centerRight - centerLeft );
		shownHomePower = -1;
		powerText.text( msg( "home_power", HomePower.ofHome() ) );
		boolean inlinePower = title.width() + 10f + powerText.width() + 10f <= centerSpan;
		float headerBottom;
		if (inlinePower){
			float pillW = powerText.width() + 10f;
			float groupW = title.width() + 6f + pillW;
			float gx = align( centerLeft + (centerSpan - groupW) / 2f );
			title.setPos( gx, align( top + (BAR_BTN - title.height()) / 2f ) );
			powerMaxW = Math.max( 30f, centerRight - (gx + title.width() + 6f) - 4f );
			powerCenterX = gx + title.width() + 6f + pillW / 2f;
			powerCenterY = top + BAR_BTN / 2f;
			headerBottom = top + BAR_BTN + 3f;
		} else {
			CampPalette.center( title, centerLeft + centerSpan / 2f, top + BAR_BTN / 2f, centerSpan, BAR_BTN );
			powerMaxW = Math.max( 40f, availW - 2 * PAD - 10f );
			powerCenterX = safe.left + availW / 2f;
			float pillTop = Math.max( top + BAR_BTN + 2f, title.bottom() + 2f );
			powerCenterY = pillTop + 7f;
			headerBottom = pillTop + 15f;
		}
		refreshPower();

		//资源条：宽屏 7 列一行，手机竖屏 4+3 双行居中，底部附带储量进度条
		final int RES_N = RES_KEYS.length;
		final int RES_COLS = availW >= 340f ? RES_N : 4;
		final float chipH = RES_COLS < RES_N ? 19f : 18f;
		final float iconScale = availW < 205f ? 0.36f : 0.45f;
		final float iconSlot = HomeResourceArt.CROP_W * iconScale;
		final float textGap = 2f;
		final float rowGap = 2f;
		float resGap = availW < 210f ? 2f : 3f;
		float gridW = availW - 2 * PAD;
		float chipW = (gridW - resGap * (RES_COLS - 1)) / RES_COLS;
		float rowY = align( headerBottom + 2f );
		int rows = (RES_N + RES_COLS - 1) / RES_COLS;
		for (int i = 0; i < RES_N; i++){
			int row = i / RES_COLS;
			int col = i % RES_COLS;
			int rowCount = Math.min( RES_COLS, RES_N - row * RES_COLS );
			float rowTotalW = rowCount * chipW + (rowCount - 1) * resGap;
			float rowStartX = safe.left + PAD + (gridW - rowTotalW) / 2f;
			float cx = align( rowStartX + col * (chipW + resGap) );
			float cy = align( rowY + row * (chipH + rowGap) );
			ColorBlock chipBorder = new ColorBlock( chipW, chipH, 0x779A7642 );
			chipBorder.x = cx; chipBorder.y = cy;
			ui.add( chipBorder );
			ColorBlock chip = new ColorBlock( Math.max( 1f, chipW - 2f ), Math.max( 1f, chipH - 2f ), 0xE01A130C );
			chip.x = cx + 1f; chip.y = cy + 1f;
			ui.add( chip );
			ColorBlock chipGlow = new ColorBlock( Math.max( 1f, chipW - 2f ), 1f, 0x22FFE8B0 );
			chipGlow.x = cx + 1f; chipGlow.y = cy + 1f;
			ui.add( chipGlow );

			float innerTop = cy + 1f;
			float barSpace = HomeData.capacity( RES_KEYS[i] ) == Integer.MAX_VALUE ? 1f : 3f;
			float contentH = chipH - 2f - barSpace;
			Image icon = HomeResourceArt.icon( i, iconSlot );
			icon.texture.filter( Texture.NEAREST, Texture.NEAREST );
			float iconH = icon.height();
			icon.x = cx + 2.5f;
			icon.y = innerTop + (contentH - iconH) / 2f;
			ui.add( icon );
			resourceIconCx[i] = icon.x + iconSlot / 2f;
			resourceIconCy[i] = icon.y + iconH / 2f;

			float tLeft = icon.x + iconSlot + textGap;
			float tMaxW = Math.max( 10f, cx + chipW - 2.5f - tLeft );
			resourceChipW[i] = chipW;
			resourceTextLeft[i] = tLeft;
			resourceTextMaxW[i] = tMaxW;
			resourceChipCy[i] = innerTop + contentH / 2f;

			RenderedTextBlock t = renderTextBlock( 7 );
			t.hardlight( TEXT );
			resourceTexts[i] = t;
			ui.add( t );

			if (HomeData.capacity( RES_KEYS[i] ) != Integer.MAX_VALUE){
				float barW = Math.max( 1f, chipW - 4f );
				ColorBlock barBg = new ColorBlock( barW, 2f, 0xFF100C08 );
				barBg.x = cx + 2f;
				barBg.y = cy + chipH - 3f;
				ui.add( barBg );
				ColorBlock barFg = new ColorBlock( 0f, 2f, 0xFF7BD86B );
				barFg.x = cx + 2f;
				barFg.y = cy + chipH - 3f;
				ui.add( barFg );
				resourceBarFg[i] = barFg;
			} else {
				resourceBarFg[i] = null;
			}

			resourceDisplay[i] = displayAmount( RES_KEYS[i] );
			t.text( String.valueOf( resourceDisplay[i] ) );
			fitResourceChip( i, resourceDisplay[i] );

			//2026-11-25：资源栏点击弹出详情面板
			final int resIndex = i;
			PointerArea resClick = new PointerArea( cx, cy, chipW, chipH ) {
				@Override
				protected void onClick( PointerEvent event ) {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					openResourceDetail( resIndex );
				}
			};
			ui.add( resClick );
		}

		hudTopBottom = align( rowY + rows * chipH + (rows - 1) * rowGap + 4f );
		topBar.size( availW, Math.max( 1f, hudTopBottom - safe.top ) );
		topTrim.y = align( hudTopBottom - 1f );

		//底部操作区：建造 / 防御 / 搬迁 / 进攻 四个按钮并排居中，手机竖屏适当抬高触控热区。
		float btnH = mobilePortrait ? 25f : 22f;
		float barH = btnH + 6f;
		float actionGap = availW < 230f ? 3f : 5f;
		float maxDockW = Math.min( availW - 8f, 340f );
		float actionW = (maxDockW - actionGap * 3f) / 4f;
		hudBottomTop = align( H - safe.bottom - barH );
		float actionY = align( hudBottomTop + (barH - btnH) / 2f );

		//通栏底衬：铺满安全区宽度 + 顶边细金线
		ColorBlock actionBar = new ColorBlock( availW, barH, 0xCC16110B );
		actionBar.x = align( safe.left );
		actionBar.y = hudBottomTop;
		ui.add( actionBar );
		ColorBlock bottomTrim = new ColorBlock( availW, 1f, 0x99C9A24A );
		bottomTrim.x = align( safe.left );
		bottomTrim.y = hudBottomTop;
		ui.add( bottomTrim );

		float barLeft = safe.left + (availW - (actionW * 4f + actionGap * 3f)) / 2f;
		defenseBtn = new TextButton( msg( "defense" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				if (defense != null && defense.active){
					if (defense.bot){
						//A1：人机防御战结束需二次确认，确认后回滚到开战前（不应用战报，仍然进攻）
						confirmBotAbort( false );
					} else {
						defense.stop( false, false );
					}
				} else {
					startDefense();
				}
			}
		} );
		float defenseX = barLeft + actionW + actionGap;
		defenseBtn.setRect( align( defenseX ), actionY, align( actionW ), btnH );
		ui.add( defenseBtn );

		//A4：按住倍速（防御期间占用建造按钮的位置）
		//2026-12-10：多点触控修复——不再用按下/抬起事件驱动（PointerArea 不校验事件 id，
		//手机上按住按钮时第二根手指的 UP/CANCEL 会立刻误判松手），改为 update 每帧轮询触点。
		speedBtn = new TextButton( msg( "defense_speed" ), Chrome.Type.GREY_BUTTON, GOLD, null ) {
			@Override
			protected void onClick(){
				//按住生效，不触发点击动作
			}
		};
		speedBtn.setRect( align( barLeft ), actionY, align( actionW ), btnH );
		speedBtn.visible = false;
		ui.add( speedBtn );

		buildBtn = new TextButton( msg( "build" ), Chrome.Type.GREY_BUTTON, GOLD, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				if (defense != null && defense.active){
					toast( msg( "defense_running" ) );
				} else if (placementType != null){
					cancelPlacement();
				} else {
					openBuildMenu();
				}
			}
		} );
		float buildX = barLeft;
		buildBtn.setRect( align( buildX ), actionY, align( actionW ), btnH );
		ui.add( buildBtn );

		bulkRepairBtn = new TextButton( msg( "repair_all" ), Chrome.Type.GREY_BUTTON, TEXT, this::startBulkRepair );
		ui.add( bulkRepairBtn );

		//搬迁（2026-11-22）：点按钮进入搬迁模式 → 点建筑选中 → 点空地落位
		moveBtn = new TextButton( msg( "move" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				if (defense != null && defense.active){
					toast( msg( "defense_running" ) );
				} else if (placementType != null){
					toast( msg( "cancel_place_first" ) );
				} else if (relocating){
					cancelRelocate();
				} else {
					startRelocate();
				}
			}
		} );
		moveBtn.setRect( align( barLeft + (actionW + actionGap) * 2f ), actionY, align( actionW ), btnH );
		ui.add( moveBtn );

		//进攻（2026-11-29）：阶段 1 用本地家园快照做单机试玩，阶段 2 换成服务器候选
		raidBtn = new TextButton( msg( "raid" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				if (defense != null && defense.active){
					toast( msg( "defense_running" ) );
				} else if (placementType != null || relocating){
					toast( msg( "cancel_place_first" ) );
				} else {
					openRaid();
				}
			}
		} );
		raidBtn.setRect( align( barLeft + (actionW + actionGap) * 3f ), actionY, align( actionW ), btnH );
		ui.add( raidBtn );

		saveDataBtn = new TextButton( msg( "save_data" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable(){
			@Override public void run(){ saveHomeData(); }
		});
		saveDataBtn.visible = saveDataBtn.active = false;
		ui.add( saveDataBtn );
		updateBulkRepairButton();

		cancelPlaceBtn = new TextButton( msg( "cancel_place" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				if (relocating) cancelRelocate(); else cancelPlacement();
			}
		} );
		//取消放置/取消搬迁：与"建造"按钮同位，覆盖显示，避免底栏出现重叠按钮
		cancelPlaceBtn.setRect( align( buildX ), actionY, align( actionW ), btnH );
		cancelPlaceBtn.visible = false;
		cancelPlaceBtn.active = false;
		ui.add( cancelPlaceBtn );

		defenseBannerBorder = new ColorBlock( 1f, 1f, 0xAA9A7642 );
		defenseBannerBorder.visible = false;
		ui.add( defenseBannerBorder );
		defenseBannerBg = new ColorBlock( 1f, 1f, 0xDD1A130C );
		defenseBannerBg.visible = false;
		ui.add( defenseBannerBg );
		defenseText = renderTextBlock( 7 );
		defenseText.hardlight( GOLD );
		defenseText.maxWidth( (int)availW - 20 );
		defenseText.visible = false;
		ui.add( defenseText );

		toastLayer = new Group();
		toastLayer.camera = uiCamera;
		toastLayer.visible = false;
		toastBgBorder = new ColorBlock( 1, 1, 0xCC9A7642 );
		toastLayer.add( toastBgBorder );
		toastBg = new ColorBlock( 1, 1, 0xEE18120B );
		toastLayer.add( toastBg );
		toastText = renderTextBlock( 8 );
		toastText.hardlight( TEXT );
		toastText.maxWidth( (int)availW - 20 );
		toastLayer.add( toastText );
		add( toastLayer );

		refreshResources();
	}

	private int offlineGainFor( String key ){
		if (offlineReport == null) return 0;
		if ("wood".equals( key )) return offlineReport.wood;
		if ("stone".equals( key )) return offlineReport.stone;
		if ("gold".equals( key )) return offlineReport.gold;
		return 0;
	}

	/** 顶栏当前应显示的值：离线收益未确认时显示「新值 − 离线收益」。 */
	private int displayAmount( String key ){
		int actual = HomeData.amount( key );
		if (offlinePending){
			actual = Math.max( 0, actual - offlineGainFor( key ) );
		}
		return actual;
	}

	private void fitResourceChip( int i, int amount ){
		RenderedTextBlock t = resourceTexts[i];
		if (t != null && resourceTextMaxW[i] > 0f){
			t.maxWidth( Integer.MAX_VALUE );
			CampPalette.fit( t, resourceTextMaxW[i], 10f );
			t.setPos( align( resourceTextLeft[i] ), align( resourceChipCy[i] - t.height() / 2f ) );
		}
		ColorBlock barFg = resourceBarFg[i];
		if (barFg != null){
			int cap = HomeData.capacity( RES_KEYS[i] );
			float ratio = cap > 0 && cap != Integer.MAX_VALUE
					? Math.max( 0f, Math.min( 1f, amount / (float)cap ) ) : 0f;
			float fullW = Math.max( 1f, resourceChipW[i] - 4f );
			barFg.size( fullW * ratio, 2f );
			barFg.color( ratio >= 0.9f ? 0xFFF2A43C : 0xFF7BD86B );
		}
	}

	private void refreshResources(){
		for (int i = 0; i < resourceTexts.length; i++){
			if (resourceTexts[i] == null) continue;
			resourceRollTo[i] = HomeData.amount( RES_KEYS[i] );
			if (resourceRollT[i] > 0f) continue;
			resourceDisplay[i] = displayAmount( RES_KEYS[i] );
			resourceTexts[i].text( String.valueOf( resourceDisplay[i] ) );
			fitResourceChip( i, resourceDisplay[i] );
		}
	}

	private void refreshPower(){
		int power = HomePower.ofHome();
		if (powerText != null && power != shownHomePower){
			shownHomePower = power;
			powerText.text( msg( "home_power", power ) );
			if (powerMaxW > 0f){
				powerText.maxWidth( Integer.MAX_VALUE );
				CampPalette.fit( powerText, powerMaxW, 11f );
				float pw = powerText.width() + 10f;
				float ph = Math.max( 12f, powerText.height() + 4f );
				if (powerPillBorder != null){
					powerPillBorder.size( pw, ph );
					powerPillBorder.x = align( powerCenterX - pw / 2f );
					powerPillBorder.y = align( powerCenterY - ph / 2f );
				}
				if (powerPillBg != null){
					powerPillBg.size( Math.max( 1f, pw - 2f ), Math.max( 1f, ph - 2f ) );
					powerPillBg.x = align( powerCenterX - pw / 2f + 1f );
					powerPillBg.y = align( powerCenterY - ph / 2f + 1f );
				}
				powerText.setPos( align( powerCenterX - powerText.width() / 2f ),
						align( powerCenterY - powerText.height() / 2f ) );
			}
		}
	}

	/**
	 * 2026-11-25：顶栏资源实时同步。
	 * <p>此前只在少数事件里调用 refreshResources，花费/入账路径一漏就会让顶栏停在旧值；
	 * 这里每帧对比实际值与显示值，滚动动画之外的差异立即刷新。
	 */
	private void syncResourceTexts(){
		for (int i = 0; i < resourceTexts.length; i++){
			if (resourceTexts[i] == null || resourceRollT[i] > 0f) continue;
			//离线收益图标还在飞行时交给随后的滚动演出，别提前把数字改掉
			if (gainFxPending( i )) continue;
			int v = displayAmount( RES_KEYS[i] );
			if (v != resourceDisplay[i]){
				resourceDisplay[i] = v;
				resourceTexts[i].text( String.valueOf( v ) );
				fitResourceChip( i, v );
			}
		}
	}

	private boolean gainFxPending( int index ){
		for (GainFlyFx fx : gainFxs){
			if (!fx.done && fx.index == index) return true;
		}
		return false;
	}

	private static String resourceName( String key ){
		return msg( "res_" + key );
	}

	/** 资源键 → 图标贴图（携带显示、掉落飘字用）。 */
	static String resourceTexture( String key ){
		if ("stone".equals( key )) return "environment/home_material_stone.png";
		if ("gold".equals( key )) return "environment/home_material_gold.png";
		if ("food".equals( key )) return "environment/home_material_food.png";
		if ("iron".equals( key )) return "environment/home_material_iron.png";
		if ("diamond".equals( key )) return "environment/home_material_diamond.png";
		return "environment/home_material_wood.png";
	}

	public static String buildingName( HomeBuilding.Type type ){
		switch (type){
			case CAMP: return msg( "camp_name" );
			case POTION_ROOM: return msg( "potion_room_name" );
			case BATTLE_POTION_ROOM: return msg( "b_battle_potion_room" );
			case LUMBER: return msg( "b_lumber" );
			case MINE: return msg( "b_mine" );
			case MILL: return msg( "b_mill" );
			case ALCHEMY_FACTORY: return msg( "b_alchemy_factory" );
			case ALCHEMY_STORAGE: return msg( "b_alchemy_storage" );
			case FARM: return msg( "b_farm" );
			case WALL: return msg( "b_wall" );
			case TOWER: return msg( "b_tower" );
			case CRYSTAL_TOWER: return msg( "b_crystal_tower" );
			case SPEAR_TOWER: return msg( "b_spear_tower" );
			case BARRACKS: return msg( "b_barracks" );
			case LIBRARY: return msg( "b_library" );
			case UNIVERSITY: return msg( "b_university" );
			case TRAINING_GROUND: return msg( "b_training_ground" );
			case WOOD_STORAGE: return msg( "b_wood_storage" );
			case STONE_STORAGE: return msg( "b_stone_storage" );
			case FOOD_STORAGE: return msg( "b_food_storage" );
			case ARCHER_TOWER: return msg( "b_archer_tower" );
			case CANNON_TOWER: return msg( "b_cannon_tower" );
			case ALCHEMY: return msg( "b_alchemy" );
			case DART_TRAP: return msg( "b_dart_trap" );
			case TOXIC_TRAP: return msg( "b_toxic_trap" );
			case WARP_TRAP: return msg( "b_warp_trap" );
			default: return "";
		}
	}

	/** 建筑当前等级对应的显示名（水晶塔/投矛塔的 2、3 级有独立名称）。 */
	static String buildingName( HomeBuilding hb ){
		return towerNameAt( hb, hb == null ? 1 : hb.level );
	}

	/** 指定等级下的建筑名；用于详情页的「下一级：xxx」。 */
	static String towerNameAt( HomeBuilding hb, int level ){
		if (hb == null) return "";
		int lv = Math.min( Math.max( 1, level ), 3 );
		if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER){
			return msg( "crystal_tower_l" + lv );
		}
		if (hb.type == HomeBuilding.Type.SPEAR_TOWER){
			return msg( "spear_tower_l" + lv );
		}
		return buildingName( hb.type );
	}

	private static String costText( int[] cost ){
		StringBuilder sb = new StringBuilder();
		String[] names = {msg( "res_wood" ), msg( "res_stone" ), msg( "res_food" ),
				msg( "res_diamond" ), msg( "res_iron" ), msg( "res_gold" ), msg( "battle_potion_energy" )};
		for (int i = 0; i < cost.length; i++){
			if (cost[i] <= 0) continue;
			if (sb.length() > 0) sb.append( " " );
			sb.append( names[i] ).append( cost[i] );
		}
		return sb.length() == 0 ? msg( "free" ) : sb.toString();
	}

	/** 升级消耗 + 工期文案（2026-12-02）；不可升级返回满级文案。 */
	private static String upgradeCostText( HomeBuilding hb ){
		int[] cost = HomeData.upgradeCost( hb );
		if (cost == null) return msg( "upgrade_max" );
		long duration = HomeData.upgradeDurationMs( hb );
		return duration > 0L
				? msg( "upgrade_cost_time", costText( cost ), durationText( duration ) )
				: msg( "upgrade_cost", costText( cost ) );
	}

	/** 建筑描述文案键（2026-11-25）；无描述的建筑返回 null。 */
	private static String buildingDescKey( HomeBuilding.Type type ){
		switch (type){
			case LUMBER: return "b_lumber_desc";
			case MINE: return "b_mine_desc";
			case MILL: return "b_mill_desc";
			case ALCHEMY_FACTORY: return "b_alchemy_factory_desc";
			case ALCHEMY_STORAGE: return "b_alchemy_storage_desc";
			case FARM: return "b_farm_desc";
			case WALL: return "b_wall_desc";
			case TOWER: return "b_tower_desc";
			case CRYSTAL_TOWER: return "b_crystal_tower_desc";
			case SPEAR_TOWER: return "b_spear_tower_desc";
			case BARRACKS: return "b_barracks_desc";
			case LIBRARY: return "b_library_desc";
			case UNIVERSITY: return "b_university_desc";
			case BATTLE_POTION_ROOM: return "b_battle_potion_room_desc";
			case TRAINING_GROUND: return "b_training_ground_desc";
			case WOOD_STORAGE: return "b_wood_storage_desc";
			case STONE_STORAGE: return "b_stone_storage_desc";
			case FOOD_STORAGE: return "b_food_storage_desc";
			case ARCHER_TOWER: return "b_archer_tower_desc";
			case CANNON_TOWER: return "b_cannon_tower_desc";
			case ALCHEMY: return "b_alchemy_desc";
			case DART_TRAP: return "b_dart_trap_desc";
			case TOXIC_TRAP: return "b_toxic_trap_desc";
			case WARP_TRAP: return "b_warp_trap_desc";
			default: return null;
		}
	}

	private void setupCamera(){
		// 初始缩放至少让可建造区填满屏幕；外围多铺的草地保证缩小后也不会露出黑边
		float fill = Math.max( Game.width / MAP_PX, Game.height / MAP_PX );
		float minStart = Math.max( minZoom(), Math.min( MAX_ZOOM, fill ) );

		float zoom = HomeData.hasView() ? HomeData.viewZoom() : minStart;
		// 旧快照/测试存档可能存了过小的缩放：首次进入不展示黑边，之后仍可手动缩小
		zoom = Math.max( zoom, minStart );
		zoom = clamp( zoom, minZoom(), MAX_ZOOM );

		Camera.main.setCenterOffset( 0f, 0f );

		if (!HomeData.hasView()){
			// 首次进入：按建筑群实际范围取景，减少大片空地
			float[] box = buildingClusterBounds();
			if (box != null){
				float clusterW = box[2] - box[0];
				// 让建筑群宽度方向占满屏幕（留 15% 余量），但不超过最大缩放
				float fit = Game.width / Math.max( 1f, clusterW * 1.15f );
				zoom = clamp( Math.max( zoom, fit ), minZoom(), MAX_ZOOM );
			}
		}
		Camera.main.zoom( zoom );

		if (HomeData.hasView()){
			Camera.main.scroll.set( HomeData.viewX(), HomeData.viewY() );
		} else {
			// 视点对准建筑群中心，避免其余建筑偏在一侧
			float[] c = buildingClusterCenter();
			Camera.main.snapTo( c[0], c[1] );
		}
		clampCamera();
	}

	/**
	 * 最小缩放：保证相机可视范围不超过渲染区（可建造区 + 外围草地），
	 * 否则缩小到极限时会在地图外露出黑边。
	 */
	private float minZoom(){
		float fit = Math.max( Game.width / FIELD_PX, Game.height / FIELD_PX );
		return Math.max( MIN_ZOOM, fit );
	}

	/** 建筑与农田地块的包围盒 {minX,minY,maxX,maxY}；没有内容时返回 null。 */
	private float[] buildingClusterBounds(){
		float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
		boolean any = false;
		for (HomeBuilding hb : HomeData.buildings()){
			if (hb == null) continue;
			any = true;
			minX = Math.min( minX, hb.worldX() );
			minY = Math.min( minY, hb.worldY() );
			maxX = Math.max( maxX, hb.worldX() + hb.worldW() );
			maxY = Math.max( maxY, hb.worldY() + hb.worldH() );
		}
		for (HomeFarmPlot plot : HomeData.farmPlots()){
			if (plot == null) continue;
			any = true;
			minX = Math.min( minX, plot.x * (float)TILE );
			minY = Math.min( minY, plot.y * (float)TILE );
			maxX = Math.max( maxX, (plot.x + HomeFarmPlot.SIZE) * (float)TILE );
			maxY = Math.max( maxY, (plot.y + HomeFarmPlot.SIZE) * (float)TILE );
		}
		return any ? new float[]{ minX, minY, maxX, maxY } : null;
	}

	/** 已有建筑的包围盒中心；没有建筑时回落到可建造区中心。 */
	private float[] buildingClusterCenter(){
		float[] b = buildingClusterBounds();
		if (b == null) return new float[]{ MAP_PX / 2f, MAP_PX / 2f };
		return new float[]{ (b[0] + b[2]) / 2f, (b[1] + b[3]) / 2f };
	}

	//******************************** 相机 ********************************

	private void clampCamera(){
		float viewW = Camera.main.width;
		float viewH = Camera.main.height;
		// 允许在渲染区（可建造区 + 外围草地）内滚动
		float minX = -FIELD_PAD * TILE;
		float minY = -FIELD_PAD * TILE;
		float maxX = minX + FIELD_PX - viewW;
		float maxY = minY + FIELD_PX - viewH;
		if (maxX <= minX){
			Camera.main.scroll.x = (minX + minX + FIELD_PX - viewW) / 2f;
		} else {
			Camera.main.scroll.x = clamp( Camera.main.scroll.x, minX, maxX );
		}
		if (maxY <= minY){
			Camera.main.scroll.y = (minY + minY + FIELD_PX - viewH) / 2f;
		} else {
			Camera.main.scroll.y = clamp( Camera.main.scroll.y, minY, maxY );
		}
	}

	private void zoomAt( float screenX, float screenY, float targetZoom ){
		float z = clamp( targetZoom, minZoom(), MAX_ZOOM );
		if (Math.abs( z - Camera.main.zoom ) < 0.001f) return;

		PointF before = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		Camera.main.zoom( z );
		PointF after = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		Camera.main.scroll.x += before.x - after.x;
		Camera.main.scroll.y += before.y - after.y;
		clampCamera();
	}

	//******************************** 交互 ********************************

	private HomeBuilding buildingAt( float screenX, float screenY ){
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		for (HomeBuilding hb : HomeData.buildings()){
			if (hb.containsWorld( p.x, p.y )) return hb;
		}
		return null;
	}

	private HomeFarmPlot farmPlotAt( float screenX, float screenY ){
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		return HomeData.farmPlotAtWorld( p.x, p.y );
	}

	private void tapBlockade( HomeBuilding building ){
		boolean cleared = HomeData.tapProductionBlockade( building, System.currentTimeMillis() );
		for (HomeBuildingView view : buildingViews){
			if (view.building == building) view.updateBlockadeBadge();
		}
		if (cleared){
			syncWorkers();
			toast( msg( "blockade_cleared" ) );
		} else {
			toast( msg( "blockade_progress", building.blockadeProgress(), HomeBuilding.BLOCKADE_TAPS ) );
		}
	}

	private boolean topBarHit( float screenX, float screenY ){
		PointF p = uiCamera.screenToCamera( (int)screenX, (int)screenY );
		return p.x >= 0 && p.x <= W && p.y >= 0 && p.y <= hudTopBottom;
	}

	private boolean bottomBarHit( float screenX, float screenY ){
		PointF p = uiCamera.screenToCamera( (int)screenX, (int)screenY );
		return (bulkRepairBtn != null && bulkRepairBtn.visible && bulkRepairBtn.inside( p.x, p.y ))
				|| (buildBtn != null && buildBtn.visible && buildBtn.inside( p.x, p.y ))
				|| (defenseBtn != null && defenseBtn.visible && defenseBtn.inside( p.x, p.y ))
				|| (moveBtn != null && moveBtn.visible && moveBtn.inside( p.x, p.y ))
				|| (raidBtn != null && raidBtn.visible && raidBtn.inside( p.x, p.y ))
				|| (saveDataBtn != null && saveDataBtn.visible && saveDataBtn.inside( p.x, p.y ))
				|| (cancelPlaceBtn != null && cancelPlaceBtn.visible && cancelPlaceBtn.inside( p.x, p.y ));
	}

	private boolean uiOpen(){
		return infoPanel != null || configPanel != null || buildMenu != null || offlineWindow != null;
	}

	/** 是否有 Window 弹窗（家园名输入、进攻搜索/结算、通用选项框…）正显示着。 */
	private boolean windowOpen(){
		for (Gizmo g : members){
			if (g instanceof Window && g.exists && g.visible) return true;
		}
		return false;
	}

	private void openBuilding( HomeBuilding hb ){
		if (hb == null) return;
		if (defense != null && defense.active){
			toast( msg( "defense_running" ) );
			return;
		}
		if (hb.damaged){
			openRepairInfo( hb );
			return;
		}
		//2026-12-02：施工中的建筑只显示工期与钻石加速，避免误开生产/升级入口
		if (hb.construction != null && ((hb.type != HomeBuilding.Type.UNIVERSITY
				&& hb.type != HomeBuilding.Type.TRAINING_GROUND) || hb.underConstruction())){
			openConstructionInfo( hb );
			return;
		}
		if (hb.type == HomeBuilding.Type.CAMP){
			openCampInfo( hb );
		} else if (hb.type == HomeBuilding.Type.POTION_ROOM){
			openPotionConfig();
		} else if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM){
			closeInfo();
			add( WndBattlePotions.brew( hb, () -> openStructureInfo( hb ), this::refreshResources ) );
		} else if (hb.type == HomeBuilding.Type.LIBRARY){
			openScrollConfig();
		} else if (hb.type == HomeBuilding.Type.UNIVERSITY){
			closeInfo();
			add( new WndUniversity( hb, () -> {
				if (hb.construction != null) openConstructionInfo( hb );
				else openStructureInfo( hb );
			}, this::refreshResources ) );
		} else if (hb.type == HomeBuilding.Type.BARRACKS){
			openBarracks( hb );
		} else if (hb.type == HomeBuilding.Type.TRAINING_GROUND){
			closeInfo();
			add( new WndTrainingGround( hb, () -> {
				if (hb.construction != null) openConstructionInfo( hb );
				else openStructureInfo( hb );
			} ) );
		} else if (hb.type == HomeBuilding.Type.ALCHEMY){
			openAlchemyInfo( hb );
		} else if (hb.produces()){
			openProductionInfo( hb );
		} else if (hb.tower()){
			openTowerInfo( hb );
		} else {
			openStructureInfo( hb );
		}
		if (hb.type == HomeBuilding.Type.CAMP){
			tutorialAction( 0 );
			//2026-12-08：新增「查看星星/任务装备入口」步骤
			tutorialAction( 7 );
		}
		else if (hb.type == HomeBuilding.Type.LUMBER) tutorialAction( 2 );
		else if (hb.type == HomeBuilding.Type.BARRACKS) tutorialAction( 4 );
	}

	private TextButton garrisonButton( HomeBuilding building ){
		garrisonButtonBuilding = building;
		garrisonButtonCount = HomeData.garrisonCount( building );
		return garrisonButton = new TextButton( garrisonLabel( building ), Chrome.Type.GREY_BUTTON, TEXT, () -> {
			closeInfo();
			openGarrisonRoster( building, 0 );
		} );
	}

	private String garrisonLabel( HomeBuilding building ){
		return msg( "garrison_count", HomeData.garrisonCount( building ), HomeGarrison.capacity( building ) );
	}

	private void openGarrisonRoster( HomeBuilding building, int offset ){
		if (!HomeGarrison.available( building ) || !HomeData.buildings().contains( building )) return;
		ArrayList<HomeData.TroopUnit> roster = HomeData.garrisonRoster( building );
		int start = Math.min( offset, Math.max( 0, (roster.size() - 1) / 4 * 4 ) );
		int end = Math.min( roster.size(), start + 4 );
		ArrayList<String> options = new ArrayList<>();
		for (int i = start; i < end; i++){
			HomeData.TroopUnit unit = roster.get( i );
			options.add( msg( "unit_info_title", msg( "troop_" + unit.troop.key ), unit.level ) );
		}
		int previous = start > 0 ? options.size() : -1;
		if (previous >= 0) options.add( msg( "garrison_previous" ) );
		int next = end < roster.size() ? options.size() : -1;
		if (next >= 0) options.add( msg( "garrison_next" ) );
		options.add( msg( "garrison_back" ) );
		add( new WndOptions( garrisonLabel( building ), msg( roster.isEmpty() ? "garrison_empty" : "garrison_choose" ),
				options.toArray( new String[0] ) ) {
			@Override
			protected void onSelect( int index ){
				if (index == previous) openGarrisonRoster( building, start - 4 );
				else if (index == next) openGarrisonRoster( building, start + 4 );
				else if (index < end - start) openGarrisonUnit( building, roster.get( start + index ), start );
				else openBuilding( building );
			}
		} );
	}

	private void openGarrisonUnit( HomeBuilding building, HomeData.TroopUnit unit, int page ){
		add( new WndOptions( msg( "unit_info_title", msg( "troop_" + unit.troop.key ), unit.level ),
				msg( "garrison_choose" ), msg( "garrison_details" ), msg( "garrison_deploy" ), msg( "garrison_back" ) ) {
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					//2026-12-04 修复：WndOptions 关闭时会销毁自身（成员表置空），
					//此处若直接用 add(...) 会加到已销毁的选项窗上并抛空指针，必须加回场景
					HomeScene.this.add( new WndHomeUnitInfo( unit.troop, unit.level, garrisonLabel( building ), unit,
							() -> unit.troop.effHp( unit.level ), () -> unit.troop.effHp( unit.level ),
							() -> unit.troop.effShieldHp( unit.level ), new HomeStatus(),
							() -> openGarrisonRoster( building, page ) ) );
				} else if (index == 1 && (defense == null || !defense.active) && HomeGarrison.available( building )
						&& building.garrisonId().equals( unit.garrisonId() ) && HomeData.troopUnits().contains( unit )){
					int[] cell = garrisonExit( building, unit.troop );
					if (cell == null){
						openGarrisonRoster( building, page );
						toast( msg( "garrison_blocked" ) );
						return;
					}
					unitOps.toggleSelect( deployGarrisonUnit( building, unit, cell ) );
					toast( msg( "home_unit_selected" ) );
				} else openGarrisonRoster( building, page );
			}
		} );
	}

	//*************************** 农田与作物 ***************************

	/** 点击农田：空地选择种植，已种植则查看成长状态（成熟后自动收获）。 */
	private void openFarmPlot( HomeFarmPlot plot ){
		if (plot == null) return;
		if (defense != null && defense.active){
			toast( msg( "defense_running" ) );
			return;
		}
		//2026-12-02：开垦中的田地不可播种，只显示工期
		if (plot.construction != null){
			openFarmConstructionInfo( plot );
			return;
		}
		if (!plot.planted()){
			openFarmPlantPanel( plot );
			return;
		}
		//先结算一次，避免玩家点开时还看到刚成熟的旧状态
		long now = System.currentTimeMillis();
		int gained = HomeData.autoHarvest( now );
		if (gained > 0){
			HomeData.saveNow();
			refreshResources();
			toast( msg( "farm_auto_harvest", gained ) );
		}
		openFarmStatusPanel( plot );
	}

	private void plantCrop( HomeFarmPlot plot, HomeCrop crop ){
		if (plot == null || crop == null) return;
		if (defense != null && defense.active){
			toast( msg( "defense_running" ) );
			return;
		}
		if (!HomeData.plant( plot, crop, System.currentTimeMillis() )){
			toast( msg( "farm_already_planted" ) );
			return;
		}
		tutorialAction( 3 );
		HomeData.saveNow();
		closeInfo();
		openFarmStatusPanel( plot );
		toast( msg( "farm_planted", cropName( crop ) ) );
	}

	private void openFarmPlantPanel( final HomeFarmPlot plot ){
		closeInfo();
		Group panel = new Group();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 16f, 264f );
		float ph = Math.min( 178f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		RenderedTextBlock name = renderTextBlock( msg( "farm_plot_name" ), 11 );
		name.hardlight( GOLD );
		name.setPos( align( ix + (iw - name.width()) / 2f ), align( iy + 2 ) );
		panel.add( name );

		RenderedTextBlock hint = renderTextBlock( msg( "farm_hint_empty" ), 7 );
		hint.hardlight( TEXT_DIM );
		hint.maxWidth( (int)iw );
		hint.setPos( align( ix ), align( iy + 20 ) );
		panel.add( hint );

		float rowY = iy + 38f;
		float btnW = Math.min( 56f, Math.max( 44f, iw * 0.24f ) );
		for (HomeCrop crop : HomeCrop.values()){
			final HomeCrop option = crop;
			RenderedTextBlock cropName = renderTextBlock( cropName( crop ), 9 );
			cropName.hardlight( TEXT );
			cropName.maxWidth( (int)Math.max( 40f, iw - btnW - 8f ) );
			cropName.setPos( align( ix + 2 ), align( rowY ) );
			panel.add( cropName );

			RenderedTextBlock detail = renderTextBlock( msg( "farm_crop_detail",
					(int)(crop.growTimeMs / 60_000L), crop.foodYield ), 7 );
			detail.hardlight( TEXT_DIM );
			detail.maxWidth( (int)Math.max( 40f, iw - btnW - 8f ) );
			detail.setPos( align( ix + 2 ), align( cropName.bottom() + 2f ) );
			panel.add( detail );

			float rowH = Math.max( 26f, detail.bottom() - rowY + 2f );
			TextButton plant = new TextButton( msg( "farm_plant" ), Chrome.Type.RED_BUTTON, TEXT,
					new Runnable() {
						@Override
						public void run(){ plantCrop( plot, option ); }
					} );
			plant.setRect( align( ix + iw - btnW ), align( rowY + (rowH - 20f) / 2f ), align( btnW ), 20f );
			panel.add( plant );

			rowY += rowH + 6f;
		}

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						closeInfo();
					}
				} );
		float neededPh = (rowY - py) + 32f + chrome.marginBottom();
		float newPh = Math.min( availH - 12f, Math.max( ph, neededPh ) );
		if (newPh > ph + 0.5f){
			chrome.size( pw, newPh );
			py = align( safe.top + (availH - newPh) / 2f );
			chrome.y = py;
		}
		layoutPanelButtons( panel, ix, iw, py + newPh - chrome.marginBottom(), close );

		ui.add( panel );
		infoPanel = panel;
	}

	private void openFarmStatusPanel( final HomeFarmPlot plot ){
		tutorialAction( 3 );
		closeInfo();
		if (plot == null || !plot.planted()) return;
		long now = System.currentTimeMillis();

		Group panel = new Group();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 16f, 240f );
		float ph = Math.min( 150f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		RenderedTextBlock name = renderTextBlock( cropName( plot.crop ), 11 );
		name.hardlight( GOLD );
		name.setPos( align( ix + (iw - name.width()) / 2f ), align( iy + 2 ) );
		panel.add( name );

		RenderedTextBlock stage = renderTextBlock( msg( "farm_stage", plot.stage( now ) ), 9 );
		stage.hardlight( TEXT );
		stage.setPos( align( ix + (iw - stage.width()) / 2f ), align( iy + 22 ) );
		panel.add( stage );

		long remain = plot.remainingMs( now );
		RenderedTextBlock time = renderTextBlock( remain > 0
				? msg( "farm_remaining_fmt", remain / 60_000L, (remain / 1000L) % 60L )
				: msg( "farm_ready" ), 8 );
		time.hardlight( remain > 0 ? TEXT_DIM : GOLD );
		time.setPos( align( ix + (iw - time.width()) / 2f ), align( iy + 38 ) );
		panel.add( time );

		RenderedTextBlock yield = renderTextBlock(
				msg( "farm_yield", plot.crop.foodYield ), 7 );
		yield.hardlight( TEXT_DIM );
		yield.maxWidth( (int)iw );
		yield.setPos( align( ix ), align( time.bottom() + 6f ) );
		panel.add( yield );

		RenderedTextBlock hint = renderTextBlock( msg( "farm_growing_hint" ), 7 );
		hint.hardlight( TEXT_DIM );
		hint.maxWidth( (int)iw );
		hint.setPos( align( ix ), align( yield.bottom() + 4f ) );
		panel.add( hint );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						closeInfo();
					}
				} );
		layoutPanelButtons( panel, ix, iw, py + ph - chrome.marginBottom(), close );

		ui.add( panel );
		infoPanel = panel;
	}

	private static String cropName( HomeCrop crop ){
		return crop == null ? "" : msg( "farm_" + crop.key );
	}

	/** 生产建筑详情：名称、等级、耐久、产出速度、待收量、收取与升级。 */
	private void openProductionInfo( final HomeBuilding hb ){
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 196f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		int pending = hb.pending( System.currentTimeMillis() );
		boolean mill = hb.type == HomeBuilding.Type.MILL;
		boolean energy = hb.type == HomeBuilding.Type.ALCHEMY_FACTORY;
		String interval = durationText( hb.currentProductionInterval( System.currentTimeMillis() ) );
		String productionText = mill ? msg( "mill_info", hb.productionRate(), hb.millDailyCap( hb.level ),
				hb.productionCap(), hb.millGrowthPercent( hb.level ) )
				: energy ? msg( "energy_factory_interval", hb.productionRate(), interval )
				: msg( "prod_interval", hb.productionRate(), resourceName( hb.resourceKey() ), interval, pending );
		float y = addInfoText( panel, productionText, 7, TEXT_DIM, ix, contentY, iw, 3f );

		//v9：实时生产进度条（每帧由 updateProgressBar 刷新）
		float barX = align( ix );
		float barY = align( y );
		float barW = align( iw );
		ColorBlock barBorder = new ColorBlock( (int)barW, 8, 0xFF5A4632 );
		barBorder.x = barX; barBorder.y = barY;
		panel.add( barBorder );
		ColorBlock barBg = new ColorBlock( Math.max( 1, (int)barW - 2 ), 6, 0xFF1A1510 );
		barBg.x = barX + 1f; barBg.y = barY + 1f;
		panel.add( barBg );
		ColorBlock barFg = new ColorBlock( 0, 6, 0xFF7BD86B );
		barFg.x = barX + 1f; barFg.y = barY + 1f;
		panel.add( barFg );
		RenderedTextBlock barText = renderTextBlock( "", 7 );
		barText.hardlight( TEXT_DIM );
		barText.maxWidth( (int)iw );
		barText.setPos( barX, barY + 10 );
		panel.add( barText );
		//记录到场景字段，逐帧刷新
		prodBarBuilding = hb;
		prodBarFg = barFg;
		prodBarText = barText;
		prodBarW = Math.max( 1f, barW - 2f );
		refreshProgressBar();
		y = Math.max( barY + 20f, barText.bottom() + 3f );

		//v9：耐久 + 防御减免 + 工人数
		y = addInfoText( panel, energy ? msg( "hp_fmt", hb.defenseHp() ) : msg( "prod_hp_defense",
				hb.defenseHp(), Math.round( hb.defenseRate() * 100f ), hb.workerCount() ),
				7, TEXT_DIM, ix, y, iw, 3f );

		//下一级产出对比：让玩家升级前能看到收益
		boolean prodMax = hb.level >= hb.maxLevel();
		if (!prodMax){
			int next = hb.level + 1;
			String detail = mill ? msg( "mill_next", hb.productionRateAt( next ), hb.millDailyCap( next ),
					hb.productionCapAt( next ), hb.millGrowthPercent( next ) )
					: energy ? msg( "energy_factory_next", hb.productionRateAt( next ) )
					: msg( "prod_next", hb.productionRateAt( next ), resourceName( hb.resourceKey() ), hb.productionCapAt( next ) );
			y = addInfoText( panel, detail, 7, GOLD, ix, y, iw, 3f );
		}

		int[] cost = HomeData.upgradeCost( hb );
		boolean max = hb.level >= hb.maxLevel();
		//2026-11-27：大本营等级闸门——被卡时显示所需大本营等级，按钮置灰禁用
		int campReq = hb.requiredCampLevel( HomeData.campLevel() );
		String upText = max ? msg( "upgrade_max" )
				: campReq > 0 ? msg( "upgrade_need_camp", campReq )
				: upgradeCostText( hb );
		y = addInfoText( panel, upText, 7,
				max || campReq > 0 ? TEXT_DIM : HomeData.canAfford( cost ) ? GOLD : 0xE06060,
				ix, y, iw, 3f );

		TextButton upgrade = new TextButton( max ? msg( "upgrade_max" ) : msg( "upgrade" ),
				Chrome.Type.GREY_BUTTON, max || campReq > 0 ? 0xAAAAAA : TEXT,
				new Runnable() {
					@Override
					public void run(){
						upgradeBuilding( hb );
					}
				} );
		upgrade.active = campReq <= 0;

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );

		if (energy){
			float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 2 ) );
			layoutPanelButtons( panel, ix, iw, footerBottom, upgrade, close );
		} else {
			TextButton collect = new TextButton( msg( "collect" ), Chrome.Type.RED_BUTTON, TEXT,
					() -> collectProduction( hb ) );
			float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 3 ) );
			layoutPanelButtons( panel, ix, iw, footerBottom, collect, upgrade, close );
		}

		ui.add( panel );
		infoPanel = panel;
	}

	/** 刷新生产建筑面板的实时进度条（逐帧调用）。 */
	private void refreshProgressBar(){
		if (prodBarBuilding == null || prodBarFg == null || prodBarText == null) return;
		long now = System.currentTimeMillis();
		if (prodBarBuilding.type == HomeBuilding.Type.MILL){
			float stock = prodBarBuilding.stored;
			int cap = prodBarBuilding.productionCap();
			prodBarFg.size( prodBarW * Math.min( 1f, stock / cap ), 6f );
			prodBarFg.visible = stock > 0;
			prodBarText.text( msg( "mill_stock", (int)stock, cap ) );
			return;
		}
		float p = prodBarBuilding.productionProgress( now );
		prodBarFg.size( prodBarW * p, 6f );
		prodBarFg.visible = p > 0f;
		prodBarText.text( msg( "prod_progress", (int)(p * 100f),
				prodBarBuilding.productionRemainSec( now ) ) );
	}

	private void collectProduction( HomeBuilding hb ){
		int pending = hb.pending( System.currentTimeMillis() );
		int got = HomeData.collect( hb, System.currentTimeMillis() );
		if (got <= 0){
			toast( msg( pending > 0 ? "storage_full" : "production_empty" ) );
			return;
		}
		HomeData.saveNow();
		refreshResources();
		closeInfo();
		openProductionInfo( hb );
		toast( msg( "collect_gain", got, resourceName( hb.resourceKey() ) ) );
	}

	//*************************** 炼金台（2026-11-28） ***************************

	/** 炼金台详情：每小时转化速率、库存、今日是否已收取、升级。 */
	private void openAlchemyInfo( final HomeBuilding hb ){
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 196f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		long now = System.currentTimeMillis();
		if (hb.lastCollectAt > now){
			hb.lastCollectAt = now;
		}
		int pending = hb.alchemyPending( now );
		int can = Math.min( pending, HomeData.gold() );
		boolean harvested = HomeData.alchemyHarvestedToday( hb );

		float y = addInfoText( panel, msg( "alchemy_info",
				hb.alchemyRate(), hb.alchemyRate() ), 7, TEXT_DIM, ix, contentY, iw, 3f );
		y = addInfoText( panel, msg( "alchemy_store", pending, hb.alchemyCap() ),
				7, TEXT_DIM, ix, y, iw, 3f );
		y = addInfoText( panel, msg( "alchemy_gold", HomeData.gold(), can ),
				7, can > 0 ? GOLD : 0xE06060, ix, y, iw, 3f );
		y = addInfoText( panel, msg( "alchemy_hp",
				hb.defenseHp(), Math.round( hb.defenseRate() * 100f ) ),
				7, TEXT_DIM, ix, y, iw, 3f );
		y = addInfoText( panel, msg( harvested ? "alchemy_done" : "alchemy_ready" ),
				7, harvested ? TEXT_DIM : 0x7BD86B, ix, y, iw, 3f );

		int[] cost = HomeData.upgradeCost( hb );
		boolean max = hb.level >= hb.maxLevel();
		int campReq = hb.requiredCampLevel( HomeData.campLevel() );
		String upText = max ? msg( "upgrade_max" )
				: campReq > 0 ? msg( "upgrade_need_camp", campReq )
				: upgradeCostText( hb );
		y = addInfoText( panel, upText, 7,
				max || campReq > 0 ? TEXT_DIM : HomeData.canAfford( cost ) ? GOLD : 0xE06060,
				ix, y, iw, 3f );

		//2026-12-10 修复：按实际换行高度动态撑开面板并重新居中，避免窄屏/矮屏文字与底部收取按钮重叠或被遮挡
		float neededPh = (y - py) + 34f;
		float newPh = Math.min( availH - 12f, Math.max( ph, neededPh ) );
		if (newPh > ph + 0.5f){
			float newPy = align( safe.top + (availH - newPh) / 2f );
			float dy = newPy - py;
			chrome.size( pw, newPh );
			panel.offsetContent( 0f, dy );
			py = newPy;
			ph = newPh;
			y += dy;
		}

		float bw = Math.min( 72f, (iw - 12f) / 3f );
		float by = Math.min( py + ph - 28f, Math.max( y + 2f, py + ph - 32f ) );
		boolean canCollectNow = !harvested && can > 0;
		TextButton collect = new TextButton( msg( "collect" ),
				canCollectNow ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
				canCollectNow ? TEXT : 0xCCCCCC, new Runnable() {
			@Override
			public void run(){
				harvestAlchemy( hb );
			}
		} );
		collect.setRect( align( ix ), align( by ), align( bw ), 20 );
		panel.add( collect );

		TextButton upgrade = new TextButton( max ? msg( "upgrade_max" ) : msg( "upgrade" ),
				Chrome.Type.GREY_BUTTON, max || campReq > 0 ? 0xAAAAAA : TEXT,
				new Runnable() {
					@Override
					public void run(){
						upgradeBuilding( hb );
					}
				} );
		upgrade.setRect( align( ix + bw + 6f ), align( by ), align( bw ), 20 );
		upgrade.active = campReq <= 0;
		panel.add( upgrade );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		close.setRect( align( ix + (bw + 6f) * 2 ), align( by ), align( bw ), 20 );
		panel.add( close );

		collect.givePointerPriority();
		upgrade.givePointerPriority();
		close.givePointerPriority();

		ui.add( panel );
		infoPanel = panel;
	}

	private void harvestAlchemy( HomeBuilding hb ){
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		long now = System.currentTimeMillis();
		if (hb.lastCollectAt > now){
			hb.lastCollectAt = now;
		}
		if (HomeData.alchemyHarvestedToday( hb )){
			toast( msg( "alchemy_done" ) );
			return;
		}
		int pending = hb.alchemyPending( now );
		int got = HomeData.harvestAlchemy( hb, now );
		if (got <= 0){
			toast( msg( pending > 0 ? "alchemy_no_gold" : "alchemy_no_output" ) );
			return;
		}
		HomeData.saveNow();
		MetaProgress.saveGlobal( true );
		refreshResources();
		closeInfo();
		openAlchemyInfo( hb );
		//先重开面板再弹提示，避免新面板覆盖 toastText 导致看不到收获反馈
		toast( msg( "alchemy_gain", got ) );
	}

	/** 通用升级入口：扣资源并进入施工；完工贴图在施工结算时刷新。 */
	private void upgradeBuilding( HomeBuilding hb ){
		HomeData.UpgradeResult result = HomeData.upgrade( hb );
		if (result == HomeData.UpgradeResult.OK){
			HomeData.saveNow();
			buildBuildings();
			refreshResources();
			if (hb.construction != null){
				toast( msg( "construction_upgrade_started", buildingName( hb ),
						durationText( hb.construction.remainingMs( System.currentTimeMillis() ) ) ) );
				openConstructionInfo( hb );
			} else {
				toast( msg( "upgrade_ok", buildingName( hb ) ) );
				closeInfo();
				if (hb.type == HomeBuilding.Type.BARRACKS){
					openBarracks( hb );
				} else if (hb.type == HomeBuilding.Type.ALCHEMY){
					openAlchemyInfo( hb );
				} else if (hb.produces()){
					openProductionInfo( hb );
				} else if (hb.type == HomeBuilding.Type.CAMP){
					openCampInfo( hb );
				} else if (hb.tower()){
					openTowerInfo( hb );
				} else {
					openStructureInfo( hb );
				}
			}
		} else if (result == HomeData.UpgradeResult.UNDER_CONSTRUCTION){
			toast( msg( "construction_busy" ) );
		} else if (result == HomeData.UpgradeResult.MAX_LEVEL){
			toast( msg( "upgrade_max" ) );
		} else if (result == HomeData.UpgradeResult.CAMP_LEVEL_REQUIRED){
			toast( msg( "upgrade_need_camp", hb.requiredCampLevel( HomeData.campLevel() ) ) );
		} else if (result == HomeData.UpgradeResult.NO_RESOURCE){
			toast( msg( "upgrade_no_res" ) );
		} else {
			toast( msg( "coming_soon" ) );
		}
	}

	//*************************** 施工详情（2026-12-02） ***************************

	/** 工期文本：秒 / 分秒 / 时分，向上取整到秒。 */
	static String durationText( long ms ){
		long total = Math.max( 0L, (ms + 999L) / 1000L );
		long h = total / 3600L;
		long m = (total % 3600L) / 60L;
		long s = total % 60L;
		if (h > 0L) return msg( "time_hours", h, m );
		if (m > 0L) return msg( "time_minutes", m, s );
		return msg( "time_seconds", s );
	}

	/** 施工中的建筑详情：进度、剩余时间、钻石立即完成。 */
	private void openConstructionInfo( final HomeBuilding hb ){
		if (hb == null || hb.construction == null) return;
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 196f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, false );
		String state = hb.underConstruction()
				? msg( "construction_state_build" )
				: msg( "construction_state_upgrade", hb.level, Math.min( hb.level + 1, hb.maxLevel() ) );
		float y = addInfoText( panel, state, 8, GOLD, ix, contentY + 2, iw, 4f );

		constructionPanelBuilding = hb;
		constructionPanelPlot = null;
		constructionBarFg = null;
		constructionBarText = null;
		constructionRushText = null;
		constructionShownSec = -1L;

		float barW = align( iw );
		float barY = align( y );
		ColorBlock barBorder = new ColorBlock( (int)barW, 10, 0xFF5A4632 );
		barBorder.x = align( ix ); barBorder.y = barY;
		panel.add( barBorder );
		ColorBlock barBg = new ColorBlock( Math.max( 1, (int)barW - 2 ), 8, 0xFF1A1510 );
		barBg.x = align( ix ) + 1f; barBg.y = barY + 1f;
		panel.add( barBg );
		ColorBlock barFg = new ColorBlock( 0, 8, 0xFFE7B15A );
		barFg.x = align( ix ) + 1f; barFg.y = barY + 1f;
		panel.add( barFg );
		constructionBarFg = barFg;
		constructionBarW = Math.max( 1f, barW - 2f );

		RenderedTextBlock barText = renderTextBlock( "", 7 );
		barText.hardlight( TEXT_DIM );
		barText.setPos( align( ix ), barY + 12f );
		panel.add( barText );
		constructionBarText = barText;

		RenderedTextBlock rushText = renderTextBlock( "", 7 );
		rushText.hardlight( TEXT_DIM );
		rushText.maxWidth( (int)iw );
		rushText.setPos( align( ix ), barY + 27f );
		panel.add( rushText );
		constructionRushText = rushText;

		TextButton rush = new TextButton( msg( "construction_rush" ), Chrome.Type.RED_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){ rushConstruction( hb ); }
				} );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						closeInfo();
					}
				} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, barY + 46f, panelButtonsHeight( iw, 2 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, rush, close );

		ui.add( panel );
		infoPanel = panel;
		refreshConstructionPanel();
	}

	/** 开垦中的田地详情：进度、剩余时间、钻石立即完成。 */
	private void openFarmConstructionInfo( final HomeFarmPlot plot ){
		if (plot == null || plot.construction == null) return;
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 178f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		RenderedTextBlock name = renderTextBlock( msg( "farm_plot_name" ), 11 );
		name.hardlight( GOLD );
		name.setPos( align( ix ), align( iy + 2 ) );
		panel.add( name );

		float y = addInfoText( panel, msg( "construction_state_build" ), 8, GOLD, ix, iy + 20, iw, 4f );

		constructionPanelBuilding = null;
		constructionPanelPlot = plot;
		constructionBarFg = null;
		constructionBarText = null;
		constructionRushText = null;
		constructionShownSec = -1L;

		float barW = align( iw );
		float barY = align( y );
		ColorBlock barBorder = new ColorBlock( (int)barW, 10, 0xFF5A4632 );
		barBorder.x = align( ix ); barBorder.y = barY;
		panel.add( barBorder );
		ColorBlock barBg = new ColorBlock( Math.max( 1, (int)barW - 2 ), 8, 0xFF1A1510 );
		barBg.x = align( ix ) + 1f; barBg.y = barY + 1f;
		panel.add( barBg );
		ColorBlock barFg = new ColorBlock( 0, 8, 0xFFE7B15A );
		barFg.x = align( ix ) + 1f; barFg.y = barY + 1f;
		panel.add( barFg );
		constructionBarFg = barFg;
		constructionBarW = Math.max( 1f, barW - 2f );

		RenderedTextBlock barText = renderTextBlock( "", 7 );
		barText.hardlight( TEXT_DIM );
		barText.setPos( align( ix ), barY + 12f );
		panel.add( barText );
		constructionBarText = barText;

		RenderedTextBlock rushText = renderTextBlock( "", 7 );
		rushText.hardlight( TEXT_DIM );
		rushText.maxWidth( (int)iw );
		rushText.setPos( align( ix ), barY + 27f );
		panel.add( rushText );
		constructionRushText = rushText;

		TextButton rush = new TextButton( msg( "construction_rush" ), Chrome.Type.RED_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){ rushConstruction( plot ); }
				} );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						closeInfo();
					}
				} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, barY + 46f, panelButtonsHeight( iw, 2 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, rush, close );

		ui.add( panel );
		infoPanel = panel;
		refreshConstructionPanel();
	}

	/** 施工面板逐帧刷新：进度条实时走，文字和报价按秒更新。 */
	private void refreshConstructionPanel(){
		if (constructionPanelBuilding == null && constructionPanelPlot == null) return;
		HomeConstruction project = constructionPanelBuilding != null
				? constructionPanelBuilding.construction
				: constructionPanelPlot != null ? constructionPanelPlot.construction : null;
		if (project == null){
			closeInfo();
			return;
		}
		long now = System.currentTimeMillis();
		float p = project.progress( now );
		if (constructionBarFg != null){
			constructionBarFg.size( constructionBarW * p, 8f );
			constructionBarFg.visible = p > 0f;
		}
		long remainSec = (project.remainingMs( now ) + 999L) / 1000L;
		if (remainSec == constructionShownSec) return;
		constructionShownSec = remainSec;
		if (constructionBarText != null){
			constructionBarText.text( msg( "construction_progress_fmt",
					(int)(p * 100f), durationText( project.remainingMs( now ) ) ) );
		}
		if (constructionRushText != null){
			int price = project.rushPrice( now );
			constructionRushText.text( msg( project.hasFixedRushPrice() ? "construction_fixed_rush_price"
					: "construction_rush_price", price, HomeData.diamond() ) );
			constructionRushText.hardlight( HomeData.diamond() >= price ? GOLD : 0xE06060 );
		}
	}

	/** 钻石立即完成建筑工事。 */
	private void rushConstruction( HomeBuilding hb ){
		if (hb == null || hb.construction == null) return;
		int price = HomeData.rushPrice( hb );
		HomeData.RushResult r = HomeData.rushConstruction( hb );
		if (r == HomeData.RushResult.OK){
			HomeData.saveNow();
			buildBuildings();
			refreshResources();
			if (HomeGarrison.capacity( hb ) > 0) refreshGarrisons();
			toast( msg( "construction_rush_ok", price ) );
			closeInfo();
			openBuilding( hb );
		} else if (r == HomeData.RushResult.NO_DIAMOND){
			toast( msg( "construction_no_diamond" ) );
		}
	}

	/** 钻石立即完成农田开垦。 */
	private void rushConstruction( HomeFarmPlot plot ){
		if (plot == null || plot.construction == null) return;
		int price = HomeData.rushPrice( plot );
		HomeData.RushResult r = HomeData.rushConstruction( plot );
		if (r == HomeData.RushResult.OK){
			HomeData.saveNow();
			buildFarmPlots();
			refreshResources();
			toast( msg( "construction_rush_ok", price ) );
			closeInfo();
			openFarmPlot( plot );
		} else if (r == HomeData.RushResult.NO_DIAMOND){
			toast( msg( "construction_no_diamond" ) );
		}
	}

	private void openBarracks( final HomeBuilding hb ){
		openBarracks( hb, false );
	}

	private void openBarracks( final HomeBuilding hb, boolean trainingPage ){
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		boolean compact = !landscape() || availW < 220f;
		//2026-11-28：面板改为按可用空间收缩，不再依赖上下滑动；窄屏用紧凑训练卡
		float pw = Math.min( availW - 12f, 340f );
		float ph = Math.min( availH - 12f, 322f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		RenderedTextBlock army = renderTextBlock( msg( "army_fmt", HomeData.army(), HomeData.armyCap() ), 9 );
		army.hardlight( GOLD );
		army.setPos( align( ix + iw / 4f - army.width() / 2f ), align( contentY + 2 ) );
		panel.add( army );
		barracksArmyText = army;
		barracksArmyCx = ix + iw / 4f;
		barracksArmyY = contentY + 2;
		TextButton roster = garrisonButton( hb );
		roster.setRect( align( ix + iw / 2f ), align( contentY ), align( iw / 2f ), 15 );
		panel.add( roster );

		barracksPanelBuilding = hb;
		barracksLineUis.clear();
		barracksQueueUis.clear();

		float y = contentY + 17f;
		int lineCount = HomeData.barracksLineCount( hb );
		RenderedTextBlock lineTitle = renderTextBlock( lineCount < 2
				? msg( "barracks_line_hint" )
				: msg( "barracks_line_title", lineCount ), 7 );
		lineTitle.hardlight( TEXT_DIM );
		lineTitle.maxWidth( (int)iw );
		lineTitle.setPos( align( ix ), align( y ) );
		panel.add( lineTitle );
		y += 10f;

		//上方统一生产条：每条线一个当前生产状态 + 进度条
		for (int l = 0; l < lineCount; l++){
			BarracksLineUi ui = new BarracksLineUi();
			ui.line = l;
			ui.text = renderTextBlock( "", 7 );
			ui.text.hardlight( TEXT );
			ui.text.maxWidth( (int)iw );
			ui.text.setPos( align( ix ), align( y ) );
			panel.add( ui.text );

			ColorBlock barBorder = new ColorBlock( iw, 7f, 0xFF5A4632 );
			barBorder.x = align( ix );
			barBorder.y = align( y + 9f );
			panel.add( barBorder );

			ColorBlock barBg = new ColorBlock( Math.max( 1f, iw - 2f ), 5f, 0xFF1A1510 );
			barBg.x = align( ix ) + 1f;
			barBg.y = align( y + 10f );
			panel.add( barBg );

			//ColorBlock 颜色是 Noosa 的 ARGB，漏掉 FF 透明度会整条看不见
			ColorBlock barFg = new ColorBlock( Math.max( 1f, iw - 2f ), 5f, 0xFF7BD86B );
			barFg.x = align( ix ) + 1f;
			barFg.y = align( y + 10f );
			panel.add( barFg );

			ui.barBg = barBg;
			ui.barFg = barFg;
			ui.barW = Math.max( 1f, iw - 2f );
			ui.x = ix;
			ui.y = y;
			barracksLineUis.add( ui );
			y += 20f;
		}

		//底部固定：升级信息 + 升级/关闭；训练卡贴在其上，待生产列表填剩余空间
		float btnH = compact ? 22f : 20f;
		float btnY = py + ph - chrome.marginBottom() - btnH;
		float upInfoY = btnY - 12f;
		float cardsBottom = upInfoY - 4f;

		boolean tight = ph < 280f;
		float troopGap = 3f;
		//2026-11-29 手机版修复：训练卡区不得压住「待生产」标题。
		//旧逻辑窄屏取 1 列（6 张卡纵向 159px），卡片区顶穿标题并与待生产文案重叠；
		//改为按可用高度自适应：默认 2 列，放不下升 3 列，再不够压缩卡高，最后贴住标题下沿兜底。
		float cardsTopLimit = y + 2f + 10f;
		float troopButtonH = trainingPage && compact ? 28f : tight ? 22f : compact ? 24f : 26f;
		ArrayList<HomeTroop> page = new ArrayList<>();
		for (HomeTroop troop : HomeTroop.TRAINABLE){
			if (troop.trainingGroundTroop() == trainingPage) page.add( troop );
		}
		int troopCols = 2;
		int troopRows = (page.size() + troopCols - 1) / troopCols;
		float cardsH = troopRows * troopButtonH + (troopRows - 1) * troopGap;
		float cardsY = cardsBottom - cardsH;
		if (cardsY < cardsTopLimit){
			troopCols = 3;
			troopRows = (page.size() + troopCols - 1) / troopCols;
			cardsH = troopRows * troopButtonH + (troopRows - 1) * troopGap;
			cardsY = cardsBottom - cardsH;
		}
		while (cardsY < cardsTopLimit && troopButtonH > 18f){
			troopButtonH -= 2f;
			cardsH = troopRows * troopButtonH + (troopRows - 1) * troopGap;
			cardsY = cardsBottom - cardsH;
		}
		if (cardsY < cardsTopLimit) cardsY = cardsTopLimit;
		//2026-12-10 窄卡修复补充：3 列窄卡尽量用满剩余高度（最多 27px），
		//保证「兵种名一行 + 详情两行」完整落在卡内，避免文字溢出压到下一张卡。
		if (troopCols == 3 && troopButtonH < 27f){
			float grown = Math.min( 27f, (cardsBottom - cardsTopLimit - (troopRows - 1) * troopGap) / troopRows );
			if (grown > troopButtonH){
				troopButtonH = grown;
				cardsH = troopRows * troopButtonH + (troopRows - 1) * troopGap;
				cardsY = Math.max( cardsTopLimit, cardsBottom - cardsH );
			}
		}
		float troopButtonW = (iw - troopGap * (troopCols - 1)) / troopCols;
		for (int i = 0; i < page.size(); i++){
			final HomeTroop troop = page.get( i );
			int row = i / troopCols;
			int col = i % troopCols;
			boolean barracksLocked = hb.level < troop.unlocksAtBarracksLevel;
			UnitTrainButton train = new UnitTrainButton( troop, barracksLocked, troopButtonW < 48f, new Runnable() {
						@Override
						public void run(){ trainTroop( hb, troop ); }
					} );
			train.setRect( align( ix + col * (troopButtonW + troopGap) ),
						align( cardsY + row * (troopButtonH + troopGap) ), troopButtonW, troopButtonH );
			panel.add( train );
		}

		barracksQueueTitle = renderTextBlock( "", 7 );
		barracksQueueTitle.hardlight( TEXT_DIM );
		barracksQueueTitle.maxWidth( (int)iw );
		barracksQueueTitle.setPos( align( ix ), align( y + 2f ) );
		panel.add( barracksQueueTitle );
		float queueY = y + 13f;
		int maxRows = Math.max( 0, (int)((cardsY - queueY) / 12f) );
		maxRows = Math.min( maxRows, 5 );
		for (int i = 0; i < maxRows; i++){
			BarracksQueueUi ui = new BarracksQueueUi();
			ui.text = renderTextBlock( "", 6 );
			ui.text.hardlight( TEXT_DIM );
			ui.text.maxWidth( (int)iw );
			ui.x = ix;
			ui.y = queueY + i * 12f;
			ui.text.setPos( align( ix ), align( ui.y ) );
			panel.add( ui.text );
			barracksQueueUis.add( ui );
		}

		int[] upCost = HomeData.upgradeCost( hb );
		boolean upMax = hb.level >= hb.maxLevel();
		//2026-11-27：大本营等级闸门
		int campReq = hb.requiredCampLevel( HomeData.campLevel() );
		RenderedTextBlock upInfo = renderTextBlock(
				upMax ? msg( "upgrade_max" )
						: campReq > 0 ? msg( "upgrade_need_camp", campReq )
						: upgradeCostText( hb ), 7 );
		upInfo.hardlight( upMax || campReq > 0 ? TEXT_DIM : HomeData.canAfford( upCost ) ? GOLD : 0xE06060 );
		upInfo.maxWidth( (int)iw );
		upInfo.setPos( align( ix ), align( upInfoY ) );
		panel.add( upInfo );

		TextButton upgrade = new TextButton( upMax ? msg( "upgrade_max" ) : msg( "upgrade" ),
				Chrome.Type.GREY_BUTTON, upMax || campReq > 0 ? 0xAAAAAA : TEXT, new Runnable() {
					@Override
					public void run(){ upgradeBuilding( hb ); }
				} );
		//2026-12-10 窄屏修复：竖屏面板 iw≈105px，三等分按钮（≈32px）放不下「可解锁兵种」5 字（≈42px），
		//文字会挤成 2~3 行溢出按钮；改为窄面板两侧按钮收窄、页切换按钮加宽，三键全部单行。
		float side = Math.max( 24f, (iw - 8f) / 5f );
		float bw = compact ? iw - 8f - 2f * side : (iw - 8f) / 3f;
		float sideW = compact ? side : bw;
		upgrade.setRect( align( ix ), align( btnY ), align( sideW ), btnH );
		upgrade.active = campReq <= 0;
		panel.add( upgrade );

		TextButton changePage = new TextButton( msg( trainingPage ? "training_page_basic" : "training_page_unlocks" ),
				Chrome.Type.GREY_BUTTON, TEXT, () -> openBarracks( hb, !trainingPage ) );
		changePage.setRect( align( ix + sideW + 4f ), align( btnY ), align( bw ), btnH );
		panel.add( changePage );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		close.setRect( align( ix + sideW + bw + 8f ), align( btnY ), align( sideW ), btnH );
		panel.add( close );

		ui.add( panel );
		infoPanel = panel;
		refreshBarracksRows();
	}

	/** 逐帧刷新兵营面板：驻军数、每条生产线的当前单位/进度、待生产列表。 */
	private void refreshBarracksRows(){
		if (barracksLineUis.isEmpty() && barracksQueueUis.isEmpty()) return;
		long now = System.currentTimeMillis();
		if (barracksArmyText != null){
			barracksArmyText.text( msg( "army_fmt", HomeData.army(), HomeData.armyCap() ) );
			barracksArmyText.setPos( align( barracksArmyCx - barracksArmyText.width() / 2f ),
					align( barracksArmyY ) );
		}
		HomeBuilding hb = barracksPanelBuilding;
		//调试用的临时兵营不在家园存档里，靠 jump.home.barrackslevel 放行；正常游玩时建筑被拆掉就停止刷新
		if (hb == null || (!HomeData.buildings().contains( hb )
				&& System.getProperty( "jump.home.barrackslevel" ) == null)){
			return;
		}

		ArrayList<HomeData.BarracksOrder> orders = HomeData.barracksOrders( hb );
		boolean[] activeSeen = new boolean[Math.max( 2, barracksLineUis.size() )];

		for (BarracksLineUi ui : barracksLineUis){
			HomeData.BarracksOrder active = null;
			for (HomeData.BarracksOrder o : orders){
				if (o.line == ui.line){
					active = o;
					break;
				}
			}
			if (active == null){
				ui.barBg.visible = false;
				ui.barFg.visible = false;
				ui.text.text( msg( "barracks_line_idle", ui.line + 1 ) );
				ui.text.setPos( align( ui.x ), align( ui.y ) );
				continue;
			}
			activeSeen[ui.line] = true;
			long remain = Math.max( 0L, active.readyAt - now );
			float p = 1f - remain / (float)Math.max( 1L, active.troop.produceMillis );
			p = Math.max( 0f, Math.min( 1f, p ) );
			ui.barBg.visible = true;
			ui.barFg.visible = true;
			ui.barFg.size( ui.barW * p, 5f );
			ui.text.text( msg( "barracks_line_fmt", ui.line + 1,
					msg( "troop_" + active.troop.key ), (int)Math.ceil( remain / 1000f ) ) );
			ui.text.setPos( align( ui.x ), align( ui.y ) );
		}

		//待生产 = 同兵营除每条线当前生产单之外的生产单，按完成时刻排序
		ArrayList<HomeData.BarracksOrder> pending = new ArrayList<>();
		for (HomeData.BarracksOrder o : orders){
			if (o.line >= 0 && o.line < activeSeen.length && activeSeen[o.line]){
				activeSeen[o.line] = false;
				continue;
			}
			pending.add( o );
		}
		if (barracksQueueTitle != null){
			barracksQueueTitle.text( pending.isEmpty()
					? msg( "barracks_pending_empty" )
					: msg( "barracks_pending_title", pending.size() ) );
		}
		for (int i = 0; i < barracksQueueUis.size(); i++){
			BarracksQueueUi ui = barracksQueueUis.get( i );
			boolean show = i < pending.size();
			ui.text.visible = show;
			if (show){
				HomeData.BarracksOrder o = pending.get( i );
				long remain = Math.max( 0L, o.readyAt - now );
				ui.text.text( msg( "barracks_pending_fmt", msg( "troop_" + o.troop.key ),
						o.line + 1, (int)Math.ceil( remain / 1000f ) ) );
				ui.text.setPos( align( ui.x ), align( ui.y ) );
			}
		}
	}

	private void trainTroop( HomeBuilding barracks, HomeTroop troop ){
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		//2026-11-26：把下单兵营一起传给 HomeData，出兵时回到该兵营门口
		HomeData.TrainResult result = HomeData.trainUnit( barracks, troop );
		if (result == HomeData.TrainResult.OK){
			HomeData.saveNow();
			refreshResources();
			//2026-12-10：新单位多货币成本（黄金/铁/木材/食物/能量）汇总提示
			toast( troop.goldCost > 0 || troop.ironCost > 0
					? msg( "train_ok_spent_multi", troopCostSummary( troop ) )
					: msg( "train_ok_spent", Math.max( 1, troop.foodCost ) ) );
			closeInfo();
			openBarracks( barracks, troop.trainingGroundTroop() );
		} else if (result == HomeData.TrainResult.FULL){
			toast( msg( "train_full" ) );
		} else if (result == HomeData.TrainResult.NO_FOOD){
			toast( msg( "train_no_food" ) );
		} else if (result == HomeData.TrainResult.NO_WOOD){
			toast( msg( "train_no_wood" ) );
		} else if (result == HomeData.TrainResult.NO_GOLD){
			toast( msg( "train_no_gold" ) );
		} else if (result == HomeData.TrainResult.NO_IRON){
			toast( msg( "train_no_iron" ) );
		} else if (result == HomeData.TrainResult.NO_CAMP_LEVEL){
			toast( msg( "training_camp", troop.unlocksAtCampLevel ) );
		} else if (result == HomeData.TrainResult.NO_ALCHEMY_ENERGY){
			toast( msg( "train_no_energy" ) );
		} else if (result == HomeData.TrainResult.LOCKED){
			toast( barracks.level < troop.unlocksAtBarracksLevel ? msg( "train_locked", troop.unlocksAtBarracksLevel )
					: troop.trainingGroundLevel > 0 ? msg( "training_building_level", troop.trainingGroundLevel )
					: HomeData.campLevel() < troop.unlocksAtCampLevel ? msg( "training_camp", troop.unlocksAtCampLevel )
					: msg( "training_locked_troop" ) );
		} else {
			toast( msg( "train_no_barracks" ) );
		}
	}

	/** 2026-12-10：多货币成本摘要（粮/金/铁/木/能，只列非零项），用于新单位训练按钮与提示。 */
	private String troopCostSummary( HomeTroop troop ){
		StringBuilder sb = new StringBuilder();
		if (troop.foodCost > 0) sb.append( msg( "cost_food_short", troop.foodCost ) ).append( ' ' );
		if (troop.goldCost > 0) sb.append( msg( "cost_gold_short", troop.goldCost ) ).append( ' ' );
		if (troop.ironCost > 0) sb.append( msg( "cost_iron_short", troop.ironCost ) ).append( ' ' );
		if (troop.woodCost() > 0) sb.append( msg( "cost_wood_short", troop.woodCost() ) ).append( ' ' );
		if (troop.alchemyEnergyCost > 0) sb.append( msg( "cost_energy_short", troop.alchemyEnergyCost ) );
		return sb.toString().trim();
	}

	/** 防御塔专项详情：塔身预览 + 耐久条 + 两列属性 + 说明 + 下一级/升级区。 */
	private void openTowerInfo( final HomeBuilding hb ){
		closeInfo();
		showTowerRange( hb );
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 258f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		RenderedTextBlock hpText = renderTextBlock( msg( "hp_ratio", hb.maxHp(), hb.maxHp() ), 7 );
		hpText.hardlight( TEXT_DIM );
		hpText.setPos( align( ix + (iw - hpText.width()) / 2f ), align( contentY + 2 ) );
		panel.add( hpText );

		float barY = contentY + hpText.height() + 5f;
		ColorBlock hpBorder = new ColorBlock( iw, 10, 0xFF5A4632 );
		hpBorder.x = ix; hpBorder.y = barY;
		panel.add( hpBorder );
		ColorBlock hpBg = new ColorBlock( Math.max( 1f, iw - 2f ), 8, 0xFF1A1510 );
		hpBg.x = ix + 1f; hpBg.y = barY + 1f;
		panel.add( hpBg );
		ColorBlock hpFg = new ColorBlock( Math.max( 1f, iw - 2f ), 6, 0xFF55D66F );
		hpFg.x = ix + 1f; hpFg.y = barY + 2f;
		panel.add( hpFg );

		float y = barY + 14f;
		boolean crystal = hb.type == HomeBuilding.Type.CRYSTAL_TOWER;
		boolean cannon = hb.type == HomeBuilding.Type.CANNON_TOWER;
		String[][] stats;
		if (hb.type == HomeBuilding.Type.TOWER){
			stats = new String[][]{
					{ msg( "stat_damage" ), String.valueOf( hb.towerDamage() ) },
					{ msg( "stat_range" ), msg( "range_fmt", Math.round( hb.towerRange() / TILE ) ) },
					{ msg( "stat_interval" ), msg( "seconds_fmt", hb.towerCooldown() ) },
					{ msg( "stat_type" ), msg( "type_physical" ) }
			};
		} else if (crystal){
			stats = new String[][]{
					{ msg( "stat_damage" ), String.valueOf( hb.crystalLaserDamage() ) },
					{ msg( "stat_range" ), msg( "range_fmt", Math.round( hb.towerRange() / TILE ) ) },
					{ msg( "stat_charge" ), msg( "seconds_fmt", hb.crystalChargeTime() ) },
					{ msg( "stat_laser_time" ), msg( "seconds_fmt", 1.5f ) },
					{ msg( "stat_cooldown" ), msg( "seconds_fmt", hb.crystalCooldown() ) },
					{ msg( "stat_slow" ), msg( "slow_fmt", 10, 30 ) }
			};
		} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
			//2026-11-25：弓箭塔：伤害区间 / 射程 / 攻速 / 弓箭手数量
			stats = new String[][]{
					{ msg( "stat_damage" ), hb.archerDamageMin() + "~" + hb.archerDamageMax() },
					{ msg( "stat_range" ), msg( "range_fmt", Math.round( hb.archerRangeCells() ) ) },
					{ msg( "stat_atk_speed" ), msg( "atk_speed_fmt", 1f / hb.archerInterval() ) },
					{ msg( "stat_archers" ), String.valueOf( hb.archerCount() ) }
			};
		} else if (cannon){
			//2026-11-30：炮塔：伤害 / 射程 / 间隔 / 爆炸 / 中心 / 外围 50%
			stats = new String[][]{
					{ msg( "stat_damage" ), hb.cannonDamageMin() + "~" + hb.cannonDamageMax() },
					{ msg( "stat_range" ), msg( "range_decimal_fmt", hb.cannonRangeCells() ) },
					{ msg( "stat_interval" ), msg( "seconds_fmt", hb.cannonInterval() ) },
					{ msg( "stat_explosion" ), msg( "range_decimal_fmt", hb.cannonSplashRadiusCells() ) },
					{ msg( "stat_center" ), msg( "range_decimal_fmt", hb.cannonCenterRadiusCells() ) },
					{ msg( "stat_splash" ), msg( "splash_fmt", Math.round( hb.cannonSplashRatio() * 100f ) ) }
			};
		} else {
			stats = new String[][]{
					{ msg( "stat_damage" ), hb.spearDamageMin() + "~" + hb.spearDamageMax() },
					{ msg( "stat_range" ), msg( "range_fmt", Math.round( hb.towerRange() / TILE ) ) },
					{ msg( "stat_interval" ), msg( "seconds_fmt", hb.spearInterval() ) },
					{ msg( "stat_type" ), msg( "type_physical" ) }
			};
		}
		y = addInfoStats( panel, ix, iw, y, stats ) + 4f;

		String towerDesc = crystal ? msg( "crystal_tower_desc" )
				: hb.type == HomeBuilding.Type.SPEAR_TOWER ? msg( "spear_tower_desc" )
				: hb.type == HomeBuilding.Type.ARCHER_TOWER ? msg( "archer_tower_desc" )
				: cannon ? msg( "cannon_tower_desc" )
				: msg( "tower_desc" );
		y = addInfoText( panel, towerDesc, 7, TEXT_DIM, ix, y, iw, 4f );

		int[] cost = HomeData.upgradeCost( hb );
		boolean max = hb.level >= hb.maxLevel();
		//2026-11-27：大本营等级闸门
		int campReq = hb.requiredCampLevel( HomeData.campLevel() );
		String nextText = max ? msg( "upgrade_max" )
				: campReq > 0 ? msg( "upgrade_need_camp", campReq )
				: msg( "next_level", towerNameAt( hb, hb.level + 1 ) );
		y = addInfoText( panel, nextText, 8, max || campReq > 0 ? TEXT_DIM : GOLD,
				ix, y, iw, 2f );

		if (!max && campReq <= 0){
			y = addInfoText( panel, upgradeCostText( hb ), 7,
					HomeData.canAfford( cost ) ? TEXT_DIM : 0xE06060, ix, y, iw, 2f );
		}

		TextButton upgrade = new TextButton( max ? msg( "upgrade_max" ) : msg( "upgrade" ),
				max || campReq > 0 || !HomeData.canAfford( cost ) ? Chrome.Type.GREY_BUTTON : Chrome.Type.RED_BUTTON,
				max || campReq > 0 ? 0xAAAAAA : TEXT, new Runnable() {
					@Override
					public void run(){ upgradeBuilding( hb ); }
				} );
		upgrade.active = campReq <= 0;

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 2 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, upgrade, close );

		ui.add( panel );
		infoPanel = panel;
	}

	/** 详情面板左上角的小预览图（生产/城墙/大本营/兵营）。 */
	private void addPanelPreview( Group panel, HomeBuilding hb, float x, float y, float size ){
		String tex = HomeBuildingArt.texture( hb.type );
		if (tex == null) return;
		Image img = new Image( tex );
		if (HomeBuildingArt.highResolution( hb.type )) img.texture.filter( Texture.LINEAR, Texture.LINEAR );
		TextureFilm film = HomeBuildingArt.frameFilm( hb.type );
		if (film != null){
			int frame = hb.type == HomeBuilding.Type.WALL ? HomeBuildingArt.wallFrame( hb.level, wallConnections( hb ) )
					: HomeBuildingArt.levelFrame( hb.type, hb.level );
			img.frame( film.get( frame ) );
		} else if (hb.type == HomeBuilding.Type.TOWER
				|| hb.type == HomeBuilding.Type.CRYSTAL_TOWER
				|| hb.type == HomeBuilding.Type.SPEAR_TOWER
				|| hb.type == HomeBuilding.Type.ARCHER_TOWER
				|| hb.type == HomeBuilding.Type.CANNON_TOWER){
			img.frame( HomeBuildingArt.film( hb.type ).get(
					HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
		}
		float sc = size / Math.max( 1f, Math.max( img.width, img.height ) );
		img.scale.set( sc );
		img.x = align( x + (size - img.width * sc) / 2f );
		img.y = align( y + (size - img.height * sc) / 2f );
		panel.add( img );
	}

	private RenderedTextBlock addConfigTitle( Group panel, HomeBuilding building, String label,
			float x, float y, float width ){
		float iconSpace = building == null ? 0f : 20f;
		RenderedTextBlock title = renderTextBlock( label, 11 );
		title.hardlight( GOLD );
		title.maxWidth( (int)Math.max( 1f, width - iconSpace ) );
		float left = x + (width - title.width() - iconSpace) / 2f;
		if (building != null) addPanelPreview( panel, building, left, y, 16f );
		title.setPos( align( left + iconSpace ), align( y + Math.max( 0f, (16f - title.height()) / 2f ) ) );
		panel.add( title );
		return title;
	}

	/**
	 * v12 T8：统一建筑面板头部。
	 * 左侧 24px 建筑预览，右侧名称 + 等级，右上角拆除；返回内容区起始 y。
	 */
	private float addBuildingHeader( Group panel, HomeBuilding hb, float ix, float iy, float iw,
			String title, boolean withDemolish ){
		ColorBlock headerBg = new ColorBlock( iw, 28f, 0x38000000 );
		headerBg.x = align( ix );
		headerBg.y = align( iy );
		panel.add( headerBg );

		addPanelPreview( panel, hb, ix + 2f, iy + 2f, 24 );

		RenderedTextBlock name = renderTextBlock( title != null ? title : buildingName( hb ), 11 );
		boolean canDemolish = withDemolish && hb.type != HomeBuilding.Type.CAMP;
		float textWidth = iw - 32f;
		boolean demolishBesideTitle = canDemolish && name.width() <= textWidth - 40f;
		name.maxWidth( Math.max( 1, (int)(textWidth - (demolishBesideTitle ? 40f : 0f)) ) );
		name.hardlight( GOLD );
		name.setPos( align( ix + 30 ), align( iy + 2 ) );
		panel.add( name );

		float levelY = Math.max( iy + 16, name.bottom() + 3f );
		RenderedTextBlock lv = renderTextBlock( msg( "level_fmt", hb.level ), 8 );
		lv.maxWidth( Math.max( 1, (int)(textWidth - (canDemolish && !demolishBesideTitle ? 40f : 0f)) ) );
		lv.hardlight( TEXT_DIM );
		lv.setPos( align( ix + 30 ), align( levelY ) );
		panel.add( lv );

		float bottom = Math.max( iy + 31, lv.bottom() + 4f );
		if (canDemolish){
			float buttonY = demolishBesideTitle ? iy + 1f : levelY;
			addDemolishButton( panel, hb, ix, buttonY, iw );
			bottom = Math.max( bottom, buttonY + 20f );
		}
		headerBg.size( iw, Math.max( 28f, bottom - iy - 3f ) );
		addPanelDivider( panel, ix, bottom - 2f, iw );
		return bottom;
	}

	private void addPanelDivider( Group panel, float x, float y, float width ){
		ColorBlock line = new ColorBlock( Math.max( 1f, width - 4f ), 1f, 0xFF75502F );
		line.x = align( x + 2f );
		line.y = align( y );
		panel.add( line );
		for (float rivetX : new float[]{x, x + width - 2f}){
			ColorBlock rivet = new ColorBlock( 2, 2, 0xFFCF9D55 );
			rivet.x = align( rivetX );
			rivet.y = line.y;
			panel.add( rivet );
		}
	}

	/**
	 * 建筑详情顺序排版：按文本实际换行高度累加 y。
	 * <p>2026-12-02：窄屏固定行距会让换行后的文字压到下一行或底部按钮，统一改为顺序排版。
	 * 返回下一行起始 y。
	 */
	private float addInfoText( Group panel, String text, int size, int color,
			float x, float y, float maxWidth, float gap ){
		RenderedTextBlock block = renderTextBlock( text, size );
		block.hardlight( color );
		block.maxWidth( Math.max( 1, (int)maxWidth ) );
		block.setPos( align( x ), align( y ) );
		panel.add( block );
		return y + block.height() + gap;
	}

	/**
	 * 建筑属性表：窄屏单列、宽屏双列。
	 * <p>2026-12-02：标签和数值拆成两个文本块，避免「标签  数值」在同一段里换行错位或被面板边缘裁掉。
	 * 返回表格底部 y。
	 */
	private float panelButtonsHeight( float iw, int count ){
		if (count <= 0) return 0f;
		boolean twoRows = (count == 4 && iw < 230f) || (count == 3 && iw < 165f);
		return twoRows ? 48f : 22f;
	}

	private float fitInfoPanel( InfoPanel panel, NinePatch chrome, float pw, float py, float ph,
			float availH, float contentBottom, float footerH ){
		float neededPh = (contentBottom - py) + footerH + 6f + chrome.marginBottom();
		float newPh = Math.min( availH - 12f, Math.max( ph, neededPh ) );
		if (newPh > ph + 0.5f){
			float newPy = align( safe.top + (availH - newPh) / 2f );
			float dy = newPy - py;
			chrome.size( pw, newPh );
			panel.offsetContent( 0f, dy );
			py = newPy;
			ph = newPh;
		}
		return py + ph - chrome.marginBottom();
	}

	private void layoutPanelButtons( Group panel, float ix, float iw, float bottomEdge, TextButton... buttons ){
		ArrayList<TextButton> list = new ArrayList<>();
		for (TextButton b : buttons){
			if (b != null) list.add( b );
		}
		int n = list.size();
		if (n == 0) return;
		float gap = 4f;
		float btnH = 22f;
		if (n == 4 && iw < 230f){
			float bw = (iw - gap) / 2f;
			float topY = align( bottomEdge - (btnH * 2f + gap) );
			for (int i = 0; i < 4; i++){
				int r = i / 2;
				int c = i % 2;
				list.get( i ).setRect( align( ix + c * (bw + gap) ), align( topY + r * (btnH + gap) ),
						align( bw ), btnH );
				panel.add( list.get( i ) );
			}
			return;
		}
		if (n == 3 && iw < 165f){
			float bw = (iw - gap) / 2f;
			float topY = align( bottomEdge - (btnH * 2f + gap) );
			list.get( 0 ).setRect( align( ix ), topY, align( bw ), btnH );
			panel.add( list.get( 0 ) );
			list.get( 1 ).setRect( align( ix + bw + gap ), topY, align( bw ), btnH );
			panel.add( list.get( 1 ) );
			list.get( 2 ).setRect( align( ix ), align( topY + btnH + gap ), align( iw ), btnH );
			panel.add( list.get( 2 ) );
			return;
		}
		float bw = (iw - gap * (n - 1)) / n;
		float by = align( bottomEdge - btnH );
		for (int i = 0; i < n; i++){
			list.get( i ).setRect( align( ix + i * (bw + gap) ), by, align( bw ), btnH );
			panel.add( list.get( i ) );
		}
	}

	private float addInfoStats( Group panel, float x, float width, float y, String[][] stats ){
		if (stats == null || stats.length == 0) return y;
		boolean twoCols = width >= 210f;
		if (twoCols){
			float cellW = (width - 8f) / 2f;
			int rows = (stats.length + 1) / 2;
			for (int r = 0; r < rows; r++){
				if (r % 2 == 0){
					ColorBlock stripe = new ColorBlock( width, 13f, 0x22000000 );
					stripe.x = align( x );
					stripe.y = align( y + r * 14f - 1f );
					panel.add( stripe );
				}
			}
			for (int i = 0; i < stats.length; i++){
				float cx = x + (i % 2) * (cellW + 8f);
				float cy = y + (i / 2) * 14f;
				addInfoStat( panel, stats[i][0], stats[i][1], cx, cy, cellW );
			}
			return y + rows * 14f;
		}
		float rowH = 12f;
		for (int i = 0; i < stats.length; i++){
			if (i % 2 == 0){
				ColorBlock stripe = new ColorBlock( width, rowH, 0x22000000 );
				stripe.x = align( x );
				stripe.y = align( y + i * rowH - 1f );
				panel.add( stripe );
			}
			addInfoStat( panel, stats[i][0], stats[i][1], x, y + i * rowH, width );
		}
		return y + stats.length * rowH;
	}

	private void addInfoStat( Group panel, String label, String value, float x, float y, float width ){
		RenderedTextBlock l = renderTextBlock( label, 7 );
		l.hardlight( TEXT_DIM );
		l.setPos( align( x ), align( y ) );
		panel.add( l );

		RenderedTextBlock v = renderTextBlock( value, 7 );
		v.hardlight( TEXT );
		float vx = Math.max( x + l.width() + 6f, x + width - v.width() );
		v.setPos( align( vx ), align( y ) );
		panel.add( v );
	}

	/** 详情面板里的塔身预览；参考工程素材缩到面板里用线性过滤。 */
	private Image towerPreviewImage( HomeBuilding hb ){
		if (hb.type == HomeBuilding.Type.TOWER){
			Image img = new Image( HomeBuildingArt.TOWER_BODY );
			img.frame( HomeBuildingArt.towerBodyFilm().get(
					HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
			return img;
		}
		if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER || hb.type == HomeBuilding.Type.SPEAR_TOWER
				|| hb.type == HomeBuilding.Type.CANNON_TOWER){
			Image img = new Image( HomeBuildingArt.texture( hb.type ) );
			img.texture.filter( Texture.LINEAR, Texture.LINEAR );
			img.frame( HomeBuildingArt.film( hb.type ).get(
					HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
			return img;
		}
		return null;
	}

	private String trapStats( HomeBuilding.Type type, int level ){
		if (type == HomeBuilding.Type.DART_TRAP){
			return msg( "trap_dart_stats", HomeTrapBattle.dartMin( level ), HomeTrapBattle.dartMax( level ),
					HomeTrapBattle.DART_RANGE );
		}
		if (type == HomeBuilding.Type.TOXIC_TRAP) return msg( "trap_toxic_stats", HomeTrapBattle.gasDuration( level ) );
		return msg( "trap_warp_stats" );
	}

	private void openStructureInfo( final HomeBuilding hb ){
		closeInfo();
		if (hb != null && hb.tower()) showTowerRange( hb );
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 198f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		String info = hb.type.trap() ? trapStats( hb.type, hb.level ) : msg( "hp_fmt", hb.defenseHp() );
		if (hb.type == HomeBuilding.Type.WALL){
			info = msg( hb.level >= 3 ? "wall_form_stone" : "wall_form_wood" ) + "  " + info;
		} else if (hb.type == HomeBuilding.Type.TOWER){
			info += "  " + msg( "tower_info", hb.towerDamage(),
					Math.round( hb.towerRange() / TILE ) );
		} else if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER){
			info += "  " + msg( "crystal_tower_info", hb.crystalLaserDamage(),
					Math.round( hb.towerRange() / TILE ) );
		} else if (hb.type == HomeBuilding.Type.SPEAR_TOWER){
			info += "  " + msg( "spear_tower_info", hb.spearDamageMin(), hb.spearDamageMax(),
					Math.round( hb.towerRange() / TILE ) );
		} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
			info += "  " + msg( "archer_tower_info", hb.archerDamageMin(), hb.archerDamageMax(),
					Math.round( hb.archerRangeCells() ), hb.archerCount() );
		} else if (hb.type == HomeBuilding.Type.CANNON_TOWER){
			info += "  " + msg( "cannon_tower_info", hb.cannonDamageMin(), hb.cannonDamageMax(),
					hb.cannonRangeCells(), hb.cannonSplashRadiusCells(), hb.cannonCenterRadiusCells() );
		} else if (hb.storage()){
			//2026-11-25：存储装置显示当前上限加成
			info += "  " + msg( "storage_bonus", resourceName( hb.storageKey() ), hb.storageBonus() );
		}
		float y = addInfoText( panel, info, 7, TEXT_DIM, ix, contentY + 6, iw, 4f );
		if (hb.type.trap()){
			y = addInfoText( panel, msg( "trap_ready" ), 7, 0x7BD86B, ix, y, iw, 4f );
		}

		if (hb.tower()){
			String towerDesc = hb.type == HomeBuilding.Type.CRYSTAL_TOWER ? msg( "crystal_tower_desc" )
					: hb.type == HomeBuilding.Type.SPEAR_TOWER ? msg( "spear_tower_desc" )
					: hb.type == HomeBuilding.Type.ARCHER_TOWER ? msg( "archer_tower_desc" )
					: hb.type == HomeBuilding.Type.CANNON_TOWER ? msg( "cannon_tower_desc" )
					: msg( "tower_desc" );
			y = addInfoText( panel, towerDesc, 7, TEXT_DIM, ix, y, iw, 4f );
		}

		int[] cost = HomeData.upgradeCost( hb );
		boolean max = hb.level >= hb.maxLevel();
		//2026-11-27：大本营等级闸门
		int campReq = hb.requiredCampLevel( HomeData.campLevel() );
		String upText = max ? msg( "upgrade_max" )
				: campReq > 0 ? msg( "upgrade_need_camp", campReq )
				: upgradeCostText( hb );
		if (!max && campReq <= 0 && hb.type == HomeBuilding.Type.WALL){
			upText += "  " + msg( "wall_next_hp", 50 + 10 * hb.level );
		}
		if (!max && campReq <= 0 && hb.storage()){
			upText += "  " + msg( "storage_next_bonus", 100 * (hb.level + 1) );
		}
		if (hb.type != HomeBuilding.Type.WARP_TRAP){
			y = addInfoText( panel, upText, 7,
					max || campReq > 0 ? TEXT_DIM : HomeData.canAfford( cost ) ? GOLD : 0xE06060,
					ix, y, iw, 2f );
			if (hb.type.trap() && !max){
				y = addInfoText( panel, msg( "trap_next_stats", trapStats( hb.type, hb.level + 1 ) ),
						7, TEXT_DIM, ix, y, iw, 2f );
			}
		}

		TextButton upgrade = new TextButton( max ? msg( "upgrade_max" ) : msg( "upgrade" ),
				max || campReq > 0 || !HomeData.canAfford( cost ) ? Chrome.Type.GREY_BUTTON : Chrome.Type.RED_BUTTON,
				max || campReq > 0 ? 0xAAAAAA : TEXT, new Runnable() {
					@Override
					public void run(){ upgradeBuilding( hb ); }
				} );
		upgrade.active = campReq <= 0 && (!hb.type.trap() || !max);

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		if (hb.type == HomeBuilding.Type.WARP_TRAP){
			float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 1 ) );
			layoutPanelButtons( panel, ix, iw, footerBottom, close );
		} else {
			float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 2 ) );
			layoutPanelButtons( panel, ix, iw, footerBottom, upgrade, close );
		}

		ui.add( panel );
		infoPanel = panel;
	}

	private void openCampInfo( HomeBuilding hb ){
		closeInfo();
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 196f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, true );

		//家园名与改名/取名入口：放在标题分割线下方同排左右排布，窄屏不与大本营标题重叠
		String homeName = RaidProfile.name();
		boolean named = RaidProfile.valid( homeName );
		float renameW = Math.min( 52f, Math.max( 38f, iw * 0.28f ) );
		RenderedTextBlock homeNameBlock = renderTextBlock( msg( "camp_home_name",
				named ? homeName : msg( "camp_home_unnamed" ) ), 7 );
		homeNameBlock.hardlight( GOLD );
		homeNameBlock.maxWidth( (int)Math.max( 30f, iw - renameW - 6f ) );
		homeNameBlock.setPos( align( ix ), align( contentY + 4f ) );
		panel.add( homeNameBlock );

		TextButton renameBtn = new TextButton( msg( named ? "camp_rename" : "camp_set_name" ),
				Chrome.Type.GREY_BUTTON, GOLD, () -> promptHomeName( () -> {
					if (ShatteredPixelDungeon.scene() == HomeScene.this){
						openCampInfo( hb );
					}
				} ) );
		renameBtn.setRect( align( ix + iw - renameW ), align( contentY + 2f ), align( renameW ), 17f );
		panel.add( renameBtn );

		float y = Math.max( homeNameBlock.bottom(), renameBtn.bottom() ) + 4f;
		y = addInfoText( panel, msg( "camp_desc" ), 7, TEXT_DIM, ix, y, iw, 3f );

		long remain = HomeData.defenseRemainMs();
		String defenseState = remain <= 0L
				? msg( "camp_defense_ready" )
				: msg( "camp_defense_cooldown", remain / 3600000L, (remain / 60000L) % 60L );
		y = addInfoText( panel, msg( "camp_status",
				HomeData.army(), HomeData.armyCap(), defenseState ), 7, TEXT, ix, y, iw, 4f );

		//2026-12-08：战斗星星与任务装备购买入口
		HomeData.QuestUnlockStatus questStatus = HomeData.questUnlockStatus();
		int stars = HomeData.research().stars();
		int remaining = HomeData.questUnlockRemaining();
		String questLine = questStatus == HomeData.QuestUnlockStatus.ALL_UNLOCKED
				? msg( "camp_quest_status_done", stars )
				: msg( "camp_quest_status", stars, HomeData.QUEST_UNLOCK_STAR_COST,
						remaining, HomeData.QUEST_UNLOCK_DAILY_LIMIT );
		y = addInfoText( panel, questLine, 7,
				questStatus == HomeData.QuestUnlockStatus.ALL_UNLOCKED ? TEXT_DIM
						: stars >= HomeData.QUEST_UNLOCK_STAR_COST && remaining > 0 ? GOLD : 0xE06060,
				ix, y, iw, 2f );

		int[] cost = HomeData.upgradeCost( hb );
		boolean max = hb.level >= hb.maxLevel();
		boolean affordable = HomeData.canAfford( cost );
		String price = max ? msg( "upgrade_max" ) : upgradeCostText( hb );
		y = addInfoText( panel, price, 7, max ? TEXT_DIM : affordable ? GOLD : 0xE06060,
				ix, y, iw, 2f );

		TextButton upgrade = new TextButton( msg( max ? "upgrade_max" : "upgrade" ),
				max || !affordable ? Chrome.Type.GREY_BUTTON : Chrome.Type.RED_BUTTON,
				max ? 0xAAAAAA : TEXT, new Runnable() {
					@Override
					public void run(){ upgradeBuilding( hb ); }
				} );
		upgrade.active = !max;
		TextButton roster = garrisonButton( hb );
		TextButton quest = new TextButton( msg( "camp_quest_button" ),
				questStatus == HomeData.QuestUnlockStatus.READY ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
				questStatus == HomeData.QuestUnlockStatus.READY ? TEXT : 0xAAAAAA, new Runnable() {
					@Override
					public void run(){ requestQuestUnlock( hb ); }
				} );
		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 4 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, upgrade, roster, quest, close );

		ui.add( panel );
		infoPanel = panel;
	}

	/** 2026-12-08：花费星星随机解锁一件任务专属护甲。 */
	private void requestQuestUnlock( final HomeBuilding hb ){
		HomeData.QuestUnlockStatus status = HomeData.questUnlockStatus();
		if (status != HomeData.QuestUnlockStatus.READY){
			toast( questUnlockStatusText( status ) );
			return;
		}
		add( new WndOptions( msg( "camp_quest_title" ),
				msg( "camp_quest_confirm", HomeData.QUEST_UNLOCK_STAR_COST,
						HomeData.questUnlockRemaining(), HomeData.QUEST_UNLOCK_DAILY_LIMIT ),
				msg( "camp_quest_ok" ), msg( "camp_quest_cancel" ) ) {
			@Override
			protected void onSelect( int index ){
				if (index != 0) return;
				Class<?> unlocked = HomeData.buyQuestUnlock();
				if (unlocked == null){
					toast( questUnlockStatusText( HomeData.questUnlockStatus() ) );
					return;
				}
				toast( msg( "camp_quest_unlocked", Messages.get( unlocked, "name" ),
						HomeData.questUnlockRemaining(), HomeData.QUEST_UNLOCK_DAILY_LIMIT ) );
				openCampInfo( hb );
			}
		} );
	}

	private String questUnlockStatusText( HomeData.QuestUnlockStatus status ){
		switch (status){
			case NO_STARS:
				return msg( "camp_quest_no_stars", HomeData.QUEST_UNLOCK_STAR_COST );
			case LIMIT_REACHED:
				return msg( "camp_quest_limit", HomeData.QUEST_UNLOCK_DAILY_LIMIT );
			case ALL_UNLOCKED:
				return msg( "camp_quest_empty" );
			default:
				return "";
		}
	}

	/** v7：损坏建筑的维修/拆除面板 */
	private void openRepairInfo( final HomeBuilding hb ){
		closeInfo();
		repairPanelBuilding = hb;
		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 12f, 300f );
		float ph = Math.min( 196f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		float contentY = addBuildingHeader( panel, hb, ix, iy, iw, null, false );

		RenderedTextBlock state = renderTextBlock( msg( "damaged_label" ), 9 );
		state.hardlight( 0xFFE05252 );
		state.setPos( align( ix + (iw - state.width()) / 2f ), align( contentY + 2 ) );
		panel.add( state );

		long now = System.currentTimeMillis();
		int[] cost = HomeData.repairCost( hb );
		float y = addInfoText( panel, msg( "repair_cost", costText( cost ) ), 7,
				HomeData.canAfford( cost ) ? GOLD : 0xE06060, ix, contentY + 22, iw, 4f );

		String repairInfo;
		if (hb.repairEndAt > now){
			long remain = (hb.repairEndAt - now + 999) / 1000;
			repairInfo = msg( "repair_remaining", remain );
		} else {
			repairInfo = msg( "repair_time", HomeData.repairDurationMs( hb ) / 1000 );
		}
		y = addInfoText( panel, repairInfo, 7, TEXT_DIM, ix, y, iw, 2f );

		TextButton repair = new TextButton( msg( "repair" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				HomeData.RepairResult r = HomeData.startRepair( hb );
				if (r == HomeData.RepairResult.OK){
					HomeData.saveNow();
					refreshResources();
					buildBuildings();
					toast( msg( "repair_started" ) );
					closeInfo();
					openRepairInfo( hb );
				} else if (r == HomeData.RepairResult.NO_RESOURCE){
					toast( msg( "repair_no_res" ) );
				} else if (r == HomeData.RepairResult.ALREADY){
					toast( msg( "repair_already" ) );
				}
			}
		} );

		TextButton demolish = new TextButton( msg( "demolish" ), Chrome.Type.GREY_BUTTON, 0xE08A8A, new Runnable() {
			@Override
			public void run(){
				requestDemolish( hb );
			}
		} );

		TextButton close = new TextButton( msg( "info_close" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
			@Override
			public void run(){
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeInfo();
			}
		} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, y, panelButtonsHeight( iw, 3 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, repair, demolish, close );

		ui.add( panel );
		infoPanel = panel;
	}

	/** 两次点击确认拆除（3 秒内） */
	private void requestDemolish( HomeBuilding hb ){
		if (hb == null || hb.type == HomeBuilding.Type.CAMP){
			toast( msg( "demolish_camp" ) );
			return;
		}
		if (hb.type == HomeBuilding.Type.TRAINING_GROUND && HomeData.training().project() != null
				&& HomeData.training().remainingMs( System.currentTimeMillis() ) > 0){
			toast( msg( "training_demolish_busy" ) );
			return;
		}
		int overflow = HomeData.demolitionOverflow( hb );
		if (overflow > 0){
			demolishTarget = null;
			demolishTimer = 0f;
			String key = hb.storageKey();
			toast( msg( "demolish_storage_overflow", HomeData.capacity( key ) - hb.storageBonus(),
					overflow, msg( "res_" + key ) ) );
			return;
		}
		if (demolishTarget == hb && demolishTimer > 0f){
			demolishTarget = null;
			demolishTimer = 0f;
			if (HomeData.demolish( hb )){
				HomeData.saveNow();
				buildBuildings();
				//2026-12-02：拆除后旧占地恢复草坪，重绘地形
				markTerrainDirty();
				if (HomeGarrison.capacity( hb ) > 0) refreshGarrisons();
				refreshResources();
				closeInfo();
				toast( msg( "demolished", buildingName( hb ) ) );
			}
		} else {
			demolishTarget = hb;
			demolishTimer = 3f;
			toast( msg( hb.type == HomeBuilding.Type.UNIVERSITY ? "tech_demolish" : "demolish_confirm",
					buildingName( hb ) ) );
		}
	}

	private void addDemolishButton( Group panel, HomeBuilding hb, float x, float y, float w ){
		if (panel == null || hb == null || hb.type == HomeBuilding.Type.CAMP) return;
		TextButton demolish = new TextButton( msg( "demolish" ), Chrome.Type.GREY_BUTTON, 0xE08A8A, new Runnable() {
			@Override
			public void run(){
				requestDemolish( hb );
			}
		} );
		demolish.setRect( align( x + w - 36 ), align( y ), 34, 16 );
		panel.add( demolish );
	}

	private void updateBulkRepairButton(){
		if (bulkRepairBtn == null) return;
		bulkRepairBtn.visible = HomeData.damagedBuildingCount() > 3;
		bulkRepairBtn.active = bulkRepairBtn.visible && !relocating && placementType == null
				&& (defense == null || !defense.active);
		layoutFloatingActionButtons();
	}

	/** 窄竖屏下防止「一键修复」与「上传家园」浮动按钮横向重叠。 */
	private void layoutFloatingActionButtons(){
		if (bulkRepairBtn == null && saveDataBtn == null) return;
		float availW = W - safe.left - safe.right;
		float right = W - safe.right;
		float baseBottom = hudBottomTop > 0f ? hudBottomTop : (H - safe.bottom - 26f);
		float floatH = W < H ? 22f : 20f;
		float floatY = align( baseBottom - floatH - 4f );
		float saveW = Math.min( availW - 12f, W < H ? Math.min( 118f, availW * 0.56f ) : 114f );
		float repairW = Math.min( 78f, Math.max( 56f, availW * 0.34f ) );

		if (saveDataBtn != null){
			float saveX = W < H
					? (bulkRepairBtn != null && bulkRepairBtn.visible
							? right - PAD - saveW
							: safe.left + (availW - saveW) / 2f)
					: right - PAD - saveW;
			saveDataBtn.setRect( align( saveX ), floatY, align( saveW ), floatH );
		}
		if (bulkRepairBtn != null){
			float repairX = W < H ? safe.left + PAD : Math.max( safe.left + PAD, (availW - Math.min( availW - 12f, 340f )) / 2f + safe.left );
			float repairY = floatY;
			if (saveDataBtn != null && saveDataBtn.visible && repairX + repairW + 4f > saveDataBtn.left()){
				repairY = align( saveDataBtn.top() - floatH - 3f );
			}
			bulkRepairBtn.setRect( align( repairX ), repairY, align( repairW ), floatH );
		}
	}

	private void startBulkRepair(){
		updateBulkRepairButton();
		if (!bulkRepairBtn.active) return;
		int started = HomeData.startBulkRepair();
		if (started > 0){
			HomeData.saveNow();
			buildBuildings();
			refreshResources();
		}
		int waiting = 0;
		for (HomeBuilding building : HomeData.buildings()){
			if (building.damaged && building.repairEndAt == 0) waiting++;
		}
		toast( msg( "repair_all_result", started, waiting ) );
	}

	private void closeInfo(){
		repairPanelBuilding = null;
		garrisonButton = null;
		garrisonButtonBuilding = null;
		//v9：关闭面板时停掉实时进度条
		prodBarBuilding = null;
		prodBarFg = null;
		prodBarText = null;
		barracksLineUis.clear();
		barracksQueueUis.clear();
		barracksQueueTitle = null;
		barracksPanelBuilding = null;
		barracksArmyText = null;
		constructionPanelBuilding = null;
		constructionPanelPlot = null;
		constructionBarFg = null;
		constructionBarText = null;
		constructionRushText = null;
		constructionShownSec = -1L;
		draggingInfoPanel = null;
		infoDragPointer = -1;
		hideTowerRange();
		if (infoPanel == null) return;
		Group p = infoPanel;
		infoPanel = null;
		closeLayer( p );
	}

	/** 打开防御塔详情时，在塔脚下显示攻击范围圈。 */
	private void showTowerRange( HomeBuilding hb ){
		if (hb == null || !hb.tower() || rangeLayer == null) return;
		if (towerRangeRing == null){
			towerRangeRing = new RangeRing();
			rangeLayer.add( towerRangeRing );
		}
		rangeBuilding = hb;
		float radius = hb.type == HomeBuilding.Type.ARCHER_TOWER
				? hb.archerAttackRangePx() : hb.attackRangePx();
		towerRangeRing.setCircle( hb.centerWorldX(), hb.centerWorldY(), radius, 0xFFFFD24A, 0.55f );
		rangeLayer.bringToFront( towerRangeRing );
	}

	private void hideTowerRange(){
		rangeBuilding = null;
		if (towerRangeRing != null) towerRangeRing.visible = false;
	}

	private void openPotionConfig(){
		closeInfo();
		PotionConfigPanel panel = new PotionConfigPanel();
		ui.add( panel );
		configPanel = panel;
		tutorialAction( 5 );
	}

	private void openScrollConfig(){
		closeInfo();
		ScrollConfigPanel panel = new ScrollConfigPanel();
		ui.add( panel );
		configPanel = panel;
		tutorialAction( 6 );
	}

	private void closeConfig(){
		if (configPanel == null) return;
		Group p = configPanel;
		configPanel = null;
		closeLayer( p );
	}

	//******************************** 资源详情面板（2026-11-25） ********************************

	private Group resourceDetailPanel;

	private void openResourceDetail( int index ){
		closeResourceDetail();
		closeInfo();
		closeConfig();
		ResourceDetailPanel panel = new ResourceDetailPanel( index );
		ui.add( panel );
		resourceDetailPanel = panel;
		if (index == 0) tutorialAction( 1 );
	}

	private void closeResourceDetail(){
		if (resourceDetailPanel == null) return;
		Group p = resourceDetailPanel;
		resourceDetailPanel = null;
		closeLayer( p );
	}

	/** 计算某资源每小时被动产出总量（仅wood/stone有被动产出建筑）。 */
	private int hourlyProduce( String key ){
		int total = 0;
		for (HomeBuilding hb : HomeData.buildings()){
			if (hb == null || !hb.operational()) continue;
			if (!key.equals( hb.resourceKey() )) continue;
			//productionRate是每30分钟产出，×2换算每小时
			total += (int)(hb.productionRate() * 3_600_000L / hb.currentProductionInterval( System.currentTimeMillis() ));
		}
		return total;
	}

	//******************************** 建造 ********************************

	private void openBuildMenu(){
		closeInfo();
		closeConfig();
		BuildMenuPanel panel = new BuildMenuPanel();
		ui.add( panel );
		buildMenu = panel;
	}

	private void closeBuildMenu(){
		if (buildMenu == null) return;
		Group p = buildMenu;
		buildMenu = null;
		closeLayer( p );
	}

	private void startPlacement( HomeBuilding.Type type ){
		if (type == HomeBuilding.Type.UNIVERSITY && HomeData.university() != null) return;
		if (type == HomeBuilding.Type.TRAINING_GROUND){
			if (HomeData.trainingGround() != null) return;
			if (HomeData.campLevel() < HomeData.trainingGroundCampLevel()){
				toast( msg( "training_camp", HomeData.trainingGroundCampLevel() ) );
				return;
			}
		}
		if (type == HomeBuilding.Type.LIBRARY && HomeData.library() != null){
			toast( msg( "library_limit" ) );
			return;
		}
		if (type == HomeBuilding.Type.FARM && HomeData.farmCount() >= HomeData.farmLimit()){
			toast( msg( "farm_limit" ) );
			return;
		}
		if (relocating) cancelRelocate();
		closeBuildMenu();
		placementType = type;
		if (placementPreview != null){
			placementPreview.killAndErase();
			placementPreview.destroy();
		}
		placementPreview = new PlacementPreview();
		add( placementPreview );
		if (cancelPlaceBtn != null){
			cancelPlaceBtn.visible = true;
			cancelPlaceBtn.active = true;
			ui.bringToFront( cancelPlaceBtn );
		}
		// 放置期间隐藏"建造"，避免与"取消放置"同位重影
		if (buildBtn != null){
			buildBtn.visible = false;
			buildBtn.active = false;
		}
		toast( msg( "click_to_place", buildingName( type ) ) );
		PointF hover = PointerEvent.currentHoverPos();
		if (hover != null) updatePlacementPreview( hover.x, hover.y );
	}

	private void cancelPlacement(){
		finishWallPainting();
		placementType = null;
		if (placementPreview != null){
			placementPreview.killAndErase();
			placementPreview.destroy();
			placementPreview = null;
		}
		if (cancelPlaceBtn != null){
			cancelPlaceBtn.visible = false;
			cancelPlaceBtn.active = false;
		}
		// 恢复"建造"按钮
		if (buildBtn != null){
			buildBtn.visible = true;
			buildBtn.active = true;
		}
	}

	//*************************** 建筑搬迁（2026-11-22） ***************************

	/** 进入搬迁模式：先点建筑选中，再点空地落位。 */
	private void startRelocate(){
		if (relocating) return;
		cancelPlacement();
		closeInfo();
		closeConfig();
		closeBuildMenu();
		relocating = true;
		relocateBuilding = null;
		relocatePlot = null;
		if (buildBtn != null){
			buildBtn.visible = false;
			buildBtn.active = false;
		}
		if (cancelPlaceBtn != null){
			cancelPlaceBtn.visible = true;
			cancelPlaceBtn.active = true;
			ui.bringToFront( cancelPlaceBtn );
		}
		toast( msg( "relocate_select" ) );
	}

	/** 退出搬迁模式（取消或完成后都走这里）。 */
	private void cancelRelocate(){
		relocating = false;
		relocateBuilding = null;
		relocatePlot = null;
		if (relocatePreview != null){
			relocatePreview.killAndErase();
			relocatePreview.destroy();
			relocatePreview = null;
		}
		if (cancelPlaceBtn != null){
			cancelPlaceBtn.visible = false;
			cancelPlaceBtn.active = false;
		}
		if (buildBtn != null){
			buildBtn.visible = true;
			buildBtn.active = true;
		}
	}

	/** 选中要搬迁的建筑，进入落位预览。 */
	private void selectRelocateBuilding( HomeBuilding hb ){
		if (hb == null) return;
		//大本营与药水房是固定设施，不允许挪动
		if (hb.type == HomeBuilding.Type.CAMP || hb.type == HomeBuilding.Type.POTION_ROOM){
			toast( msg( "relocate_immovable" ) );
			return;
		}
		relocateBuilding = hb;
		relocatePlot = null;
		if (relocatePreview != null){
			relocatePreview.killAndErase();
			relocatePreview.destroy();
		}
		relocatePreview = new PlacementPreview();
		add( relocatePreview );
		toast( msg( "relocate_target", buildingName( hb.type ) ) );
		PointF hover = PointerEvent.currentHoverPos();
		if (hover != null) updateRelocatePreview( hover.x, hover.y );
	}

	/** 2026-11-25：选中要搬迁的农田（作物与成长进度随地块一起移动）。 */
	private void selectRelocatePlot( HomeFarmPlot plot ){
		if (plot == null) return;
		relocatePlot = plot;
		relocateBuilding = null;
		if (relocatePreview != null){
			relocatePreview.killAndErase();
			relocatePreview.destroy();
		}
		relocatePreview = new PlacementPreview();
		add( relocatePreview );
		toast( msg( "relocate_target", msg( "farm_plot_name" ) ) );
		PointF hover = PointerEvent.currentHoverPos();
		if (hover != null) updateRelocatePreview( hover.x, hover.y );
	}

	private void updateRelocatePreview( float screenX, float screenY ){
		if (relocatePreview == null) return;
		if (relocateBuilding == null && relocatePlot == null) return;
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		int x, y;
		if (relocatePlot != null){
			x = (int)(p.x / TILE) - HomeFarmPlot.SIZE / 2;
			y = (int)(p.y / TILE) - HomeFarmPlot.SIZE / 2;
			relocatePreview.refresh( HomeData.relocateCheck( relocatePlot, x, y ) );
		} else {
			x = (int)(p.x / TILE) - relocateBuilding.w / 2;
			y = (int)(p.y / TILE) - relocateBuilding.h / 2;
			relocatePreview.refresh( HomeData.relocateCheck( relocateBuilding, x, y ) );
		}
	}

	private void tryRelocate( float screenX, float screenY ){
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		if (relocatePlot != null){
			int x = (int)(p.x / TILE) - HomeFarmPlot.SIZE / 2;
			int y = (int)(p.y / TILE) - HomeFarmPlot.SIZE / 2;
			HomeData.PlacementResult r = HomeData.relocateCheck( relocatePlot, x, y );
			if (!r.valid){
				if (r.reason == HomeData.PlacementReason.OCCUPIED) toast( msg( "build_occupied" ) );
				else if (r.reason == HomeData.PlacementReason.TALL_GRASS) toast( msg( "build_tall_grass" ) );
				else if (r.reason == HomeData.PlacementReason.WATER) toast( msg( "build_water" ) );
				else toast( msg( "build_bounds" ) );
				return;
			}
			if (!HomeData.relocate( relocatePlot, x, y )){
				toast( msg( "build_bounds" ) );
				return;
			}
			HomeData.saveNow();
			buildFarmPlots();
			markTerrainDirty();
			toast( msg( "relocate_done", msg( "farm_plot_name" ) ) );
			cancelRelocate();
			return;
		}
		if (relocateBuilding == null) return;
		int x = (int)(p.x / TILE) - relocateBuilding.w / 2;
		int y = (int)(p.y / TILE) - relocateBuilding.h / 2;
		HomeData.PlacementResult r = HomeData.relocateCheck( relocateBuilding, x, y );
		if (!r.valid){
			if (r.reason == HomeData.PlacementReason.OCCUPIED) toast( msg( "build_occupied" ) );
			else if (r.reason == HomeData.PlacementReason.TALL_GRASS) toast( msg( "build_tall_grass" ) );
			else if (r.reason == HomeData.PlacementReason.WATER) toast( msg( "build_water" ) );
			else toast( msg( "build_bounds" ) );
			return;
		}
		String name = buildingName( relocateBuilding.type );
		if (!HomeData.relocate( relocateBuilding, x, y )){
			toast( msg( "build_bounds" ) );
			return;
		}
		HomeData.saveNow();
		buildBuildings();
		//v12：新占地变土地地基
		markTerrainDirty();
		toast( msg( "relocate_done", name ) );
		cancelRelocate();
	}

	private void tryPlace( float screenX, float screenY ){
		if (placementType == null) return;
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		int tx = (int)(p.x / TILE);
		int ty = (int)(p.y / TILE);
		int x = tx - placementType.w() / 2;
		int y = ty - placementType.h() / 2;

		HomeData.BuildResult r = HomeData.build( placementType, x, y );
		if (r == HomeData.BuildResult.OK){
			HomeData.saveNow();
			if (placementType == HomeBuilding.Type.FARM){
				buildFarmPlots();
			} else {
				buildBuildings();
			}
			//2026-11-26：新兵营建成后立刻把驻军均分，避免所有单位堆在旧兵营
			refreshResources();
			//v12：新占地变土地地基，刷新地形层
			markTerrainDirty();
			toast( msg( "construction_build_started", buildingName( placementType ),
					durationText( HomeData.buildDurationMs( placementType ) ) ) );
			if (placementType == HomeBuilding.Type.LUMBER) tutorialAction( 2 );
			cancelPlacement();
		} else if (r == HomeData.BuildResult.NO_RESOURCE){
			toast( msg( "build_no_res" ) );
		} else if (r == HomeData.BuildResult.OCCUPIED){
			toast( msg( "build_occupied" ) );
		} else if (r == HomeData.BuildResult.TALL_GRASS){
			toast( msg( "build_tall_grass" ) );
		} else if (r == HomeData.BuildResult.WATER){
			toast( msg( "build_water" ) );
		} else if (r == HomeData.BuildResult.LIMIT_REACHED){
			toast( msg( placementType == HomeBuilding.Type.BARRACKS
					? "barracks_limit"
					: placementType == HomeBuilding.Type.FARM ? "farm_limit"
					: placementType.tower() ? "tower_limit" : "library_limit" ) );
			cancelPlacement();
		} else {
			toast( msg( "build_bounds" ) );
		}
	}

	/**
	 * 2026-11-30：城墙拖动连铺。
	 * <p>按住起点格后拖过的格子依次建墙（每格 5 木），不可建格/木材不足自动跳过继续；
	 * 快速滑动时用 Bresenham 补齐中间格，避免手指跳格漏铺。
	 * @param reportInvalid 仅按下时提示首格失败原因，拖动中静默
	 */
	private void paintWall( float screenX, float screenY, boolean reportInvalid ){
		if (placementType != HomeBuilding.Type.WALL) return;
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		int tx = (int)(p.x / TILE);
		int ty = (int)(p.y / TILE);
		if (tx == wallPaintX && ty == wallPaintY) return;

		int x0 = wallPaintX < 0 ? tx : wallPaintX;
		int y0 = wallPaintY < 0 ? ty : wallPaintY;
		int dx = Math.abs( tx - x0 ), dy = Math.abs( ty - y0 );
		int sx = x0 < tx ? 1 : -1, sy = y0 < ty ? 1 : -1;
		int err = dx - dy;
		int x = x0, y = y0;
		String lastError = null;
		while (true){
			HomeData.BuildResult r = HomeData.build( HomeBuilding.Type.WALL, x, y );
			if (r == HomeData.BuildResult.OK){
				List<HomeBuilding> all = HomeData.buildings();
				addBuildingView( all.get( all.size() - 1 ) );
				wallPaintPlaced = true;
			} else if (r == HomeData.BuildResult.NO_RESOURCE){
				lastError = "build_no_res";
			} else if (r == HomeData.BuildResult.OCCUPIED){
				lastError = "build_occupied";
			} else if (r == HomeData.BuildResult.TALL_GRASS){
				lastError = "build_tall_grass";
			} else if (r == HomeData.BuildResult.WATER){
				lastError = "build_water";
			} else {
				lastError = "build_bounds";
			}
			if (x == tx && y == ty) break;
			int e2 = 2 * err;
			if (e2 > -dy){ err -= dy; x += sx; }
			if (e2 < dx){ err += dx; y += sy; }
		}
		wallPaintX = tx;
		wallPaintY = ty;
		if (reportInvalid && !wallPaintPlaced && lastError != null) toast( msg( lastError ) );
	}

	/** 结束一次城墙拖动：有建成才落盘/刷新地形，并复用「已建造」提示。 */
	private void finishWallPainting(){
		if (!wallPainting) return;
		wallPainting = false;
		if (wallPaintPlaced){
			HomeData.saveNow();
			markTerrainDirty();
			if (placementType != null){
				toast( msg( "construction_build_started", buildingName( placementType ),
						durationText( HomeData.buildDurationMs( placementType ) ) ) );
			}
		}
		wallPaintPlaced = false;
	}

	private void updatePlacementPreview( float screenX, float screenY ){
		if (placementType == null || placementPreview == null) return;
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		int tx = (int)(p.x / TILE);
		int ty = (int)(p.y / TILE);
		int x = tx - placementType.w() / 2;
		int y = ty - placementType.h() / 2;
		placementPreview.refresh( HomeData.placementCheck( placementType, x, y ) );
	}

	private void openRaid(){
		openRaid( false );
	}

	private void openRaid( boolean replaceUnavailableTarget ){
		WndRaidSearch window = new WndRaidSearch( new WndRaidSearch.Listener() {
			@Override public void onSearch( WndRaidSearch window, boolean refresh ) {
				searchRaid( window, refresh );
			}
			@Override public void onPick( WndRaidSearch window, HomeSnapshot target ) {
				showRaidConfig( window, target );
			}
		} );
		add( window );
		if (replaceUnavailableTarget) searchRaid( window, false );
	}

	private void searchRaid( WndRaidSearch window, boolean refresh ){
		if (!window.isOpen() || ShatteredPixelDungeon.scene() != this) return;
		// 搜索只依赖设备和战力。真人开战时由服务端确认注册状态。
		final HomeSnapshot own = HomeSnapshot.capture( RaidProfile.name() );
		RaidNet.uploadBase( own );
		//2026-11-30：没有驻军时不能进入搜索/进攻，避免进去后无法部署
		if (HomeData.troopUnits().isEmpty()){
			toast( msg( "raid_no_units" ) );
			return;
		}
		window.setSearching( true );
		doSearch( window, own, refresh && RaidNet.online() );
	}

	private void updateSaveDataButton(){
		if (saveDataBtn == null) return;
		saveDataPoll -= Game.elapsed;
		boolean busy = RaidNet.uploading();
		if (saveDataPoll <= 0 || busy != saveDataBusy){
			saveDataPoll = 1f;
			long minutes = (RaidNet.uploadRemainingMs() + 59999) / 60000;
			saveDataReady = minutes == 0;
			if (busy != saveDataBusy || minutes != saveDataMinutes){
				saveDataBusy = busy;
				saveDataMinutes = minutes;
				String label = busy ? msg( "save_data_uploading" ) : minutes == 0 ? msg( "save_data" )
						: msg( "save_data_cooldown", minutes / 60, minutes % 60 );
				saveDataBtn.setText( label );
				saveDataBtn.setTextColor( busy || minutes > 0 ? TEXT_DIM : TEXT );
			}
		}
		saveDataBtn.visible = !uiOpen() && resourceDetailPanel == null && !windowOpen()
				&& placementType == null && !relocating && !(defense != null && defense.active);
		saveDataBtn.active = saveDataBtn.visible && !busy && saveDataReady;
		layoutFloatingActionButtons();
	}

	private void saveHomeData(){
		saveHomeData( true );
	}

	private void saveHomeData( boolean allowRecovery ){
		if (RaidNet.uploading() || RaidNet.uploadRemainingMs() > 0) return;
		if (!RaidProfile.valid( RaidProfile.name() )){
			promptHomeName( () -> saveHomeData( false ) );
			return;
		}
		HomeData.saveNow();
		RaidNet.uploadBase( HomeSnapshot.capture( RaidProfile.name() ), new RaidNet.Cb<Void>(){
			@Override public void ok( Void value ){
				if (ShatteredPixelDungeon.scene() != HomeScene.this) return;
				saveDataPoll = 0;
				updateSaveDataButton();
				toast( msg( "save_data_ok" ) );
			}
			@Override public void fail( String error ){
				if (ShatteredPixelDungeon.scene() != HomeScene.this) return;
				saveDataPoll = 0;
				updateSaveDataButton();
				if (allowRecovery && RaidNet.nameConflict( error )){
					if (RaidProfile.valid( RaidProfile.name() )) saveHomeData( false );
					else promptHomeName( () -> saveHomeData( false ) );
				} else toast( msg( "save_data_failed" ) );
			}
		});
		updateSaveDataButton();
	}

	/** 输入窗和提交共用一个状态。后台发布不再申请名字，也不吞掉玩家的点击。 */
	private boolean homeNaming;

	private void promptHomeName( Runnable afterNamed ){
		if (homeNaming) return;
		final String owner = GardenData.deviceId();
		final String current = RaidProfile.name();
		final boolean named = RaidProfile.valid( current );
		// 营地名只预填，缺档时不能拿它在后台触发改名。
		String initial = named ? current : RaidProfile.sanitize( GardenData.playerName() );
		homeNaming = true;
		add( new WndTextInput( msg( "raid_name_title" ), msg( "raid_name_body" ),
				initial, RaidProfile.NAME_MAX, false, msg( "raid_name_ok" ), msg( "raid_cancel" ) ) {
			private boolean submitted;

			@Override public void onSelect( boolean positive, String text ){
				if (submitted) return;
				submitted = true;
				homeNaming = false;
				if (!positive || !owner.equals( GardenData.deviceId() )) return;
				String n = RaidProfile.sanitize( text );
				if (!RaidProfile.valid( n )){
					toast( msg( "raid_name_invalid", RaidProfile.NAME_MIN, RaidProfile.NAME_MAX ) );
					return;
				}
				// 输入期间若后台快照已找回旧名，不把这次首次取名变成一次改名。
				if (!named && RaidProfile.valid( RaidProfile.name() )){
					toast( msg( "raid_name_restored", RaidProfile.name() ) );
					afterNamed.run();
					return;
				}
				if (!RaidNet.online() && named && !n.equals( current )){
					long remain = RaidProfile.renameRemainMs( System.currentTimeMillis() );
					if (remain > 0){
						toast( msg( "raid_name_cooldown", (remain + 86399999L) / 86400000L ) );
						return;
					}
				}
				homeNaming = true;
				RaidNet.claimName( n, new RaidNet.Cb<String>() {
					@Override public void ok( String effectiveName ){
						homeNaming = false;
						if (ShatteredPixelDungeon.scene() != HomeScene.this || !owner.equals( GardenData.deviceId() )) return;
						toast( msg( n.equals( effectiveName ) ? "raid_name_ok_toast" : "raid_name_restored", effectiveName ) );
						afterNamed.run();
					}
					@Override public void fail( String error ){
						homeNaming = false;
						if (ShatteredPixelDungeon.scene() != HomeScene.this || !owner.equals( GardenData.deviceId() )) return;
						if ("TAKEN".equals( error )){
							toast( msg( "raid_name_taken" ) );
						} else if ("RESTORE_NAME".equals( error )){
							toast( msg( "raid_name_restore" ) );
						} else if ("COOLDOWN".equals( error ) && named){
							toast( msg( "raid_name_cooldown_net" ) );
						} else {
							toast( msg( "raid_name_unavailable" ) );
						}
					}
				} );
			}
		} );
	}

	private void doSearch( WndRaidSearch window, HomeSnapshot own, boolean refresh ){
		doSearch( window, own, refresh, false );
	}

	private void doSearch( WndRaidSearch window, HomeSnapshot own, boolean refresh, boolean retriedName ){
		String owner = GardenData.deviceId();
		RaidNet.search( own.power, refresh, window.shownOwners(), HomeData.amount( "gold" ), new RaidNet.Cb<RaidNet.SearchResult>() {
			@Override
			public void ok( final RaidNet.SearchResult result ){
				if (!owner.equals( GardenData.deviceId() )) return;
				boolean windowOpen = window.isOpen() && ShatteredPixelDungeon.scene() == HomeScene.this;
				if (RaidNet.online() && !result.sync){
					if (windowOpen){
						showBotOnlySearchFallback( window, own.power );
						window.showRefreshMessage( "raid_sync_required" );
					}
					return;
				}
				if (refresh && result.candidates.isEmpty()){
					if (windowOpen){
						List<HomeSnapshot> botCandidates = BotHomeCatalog.searchCandidates( own.power, 3 );
						if (!botCandidates.isEmpty()){
							result.candidates.addAll( botCandidates );
							window.showResults( result );
						}
						window.showRefreshMessage( "raid_no_equal_targets" );
					}
					return;
				}
				if (result.chargedGold > 0){
					if (HomeData.amount( "gold" ) < result.chargedGold){
						if (windowOpen) window.showRefreshMessage( "raid_refresh_balance_changed" );
						return;
					}
					HomeData.lose( "gold", result.chargedGold );
					HomeData.saveNow();
				}
				//人机候选：战力最接近的 3 座追加在真人候选之后（真人链路零改动；刷新后同样可见）
				List<HomeSnapshot> botCandidates = BotHomeCatalog.searchCandidates( own.power, 3 );
				if (!botCandidates.isEmpty()) result.candidates.addAll( botCandidates );
				if (windowOpen) window.showResults( result );
			}
			@Override
			public void fail( String error ){
				if (!window.isOpen() || ShatteredPixelDungeon.scene() != HomeScene.this) return;
				if ("UPDATE_REQUIRED".equals( error )){
					showRaidUpdateRequired( window );
					return;
				}
				if (RaidNet.nameConflict( error )){
					window.setSearching( false );
					if (!retriedName && !"NAME_MISMATCH".equals(error)){
						window.setSearching( true );
						doSearch( window, HomeSnapshot.capture( RaidProfile.name() ), refresh, true );
					} else {
						showBotOnlySearchFallback( window, own.power );
						window.showRefreshMessage( "raid_name_unavailable" );
					}
					return;
				}
				if (refresh){
					if ("NO_GOLD".equals( error )){
						window.showRefreshMessage( "raid_refresh_balance_changed" );
						return;
					}
					showBotOnlySearchFallback( window, own.power );
					window.showRefreshMessage( "raid_exact_refresh_unavailable" );
					return;
				}
				showBotOnlySearchFallback( window, own.power );
				if (window.active) toast( "QUOTA".equals( error ) ? msg( "raid_attack_quota" ) : msg( "raid_search_failed" ) );
			}
		} );
	}

	private void showRaidUpdateRequired( WndRaidSearch window ){
		if (!window.isOpen()){
			toast( msg( WndRaidSearch.UPDATE_REQUIRED ) );
			return;
		}
		// 服务端门槛可能在选好对手后提高，清除先前的真人候选。
		showBotOnlySearchFallback( window, HomePower.ofHome() );
		window.showRefreshMessage( WndRaidSearch.UPDATE_REQUIRED );
	}

	/** 真人匹配不可用时仍展示本地人机家园候选，不占联网配额。 */
	private void showBotOnlySearchFallback( WndRaidSearch window, int power ){
		List<HomeSnapshot> botCandidates = BotHomeCatalog.searchCandidates( power, 3 );
		if (botCandidates.isEmpty()){
			window.showResults( null );
			return;
		}
		RaidNet.SearchResult fallback = new RaidNet.SearchResult();
		fallback.attacksLeft = HomeData.RAID_ATTACK_MAX;   //展示时与本地额度取小
		fallback.freeLeft = 0;
		fallback.candidates.addAll( botCandidates );
		window.showResults( fallback );
	}

	private void showRaidConfig( WndRaidSearch search, HomeSnapshot target ){
		if (raidStarting){
			search.active = true;
			return;
		}
		int barracksLevel = 0;
		for (HomeBuilding building : HomeData.buildings()){
			if (building.type == HomeBuilding.Type.BARRACKS && !building.damaged){
				barracksLevel = Math.max( barracksLevel, building.level );
			}
		}
		List<HomeTroop> visible = new ArrayList<>();
		for (HomeTroop troop : HomeTroop.TRAINABLE){
			//2026-12-10：追加兵营兵种的大本营等级门控（DM-200 5 级、老鹰/骷髅热气球 4 级）
			if (troop.unlocksAtBarracksLevel <= barracksLevel && troop.unlocksAtCampLevel <= HomeData.campLevel()){
				visible.add( troop );
			}
		}
		for (HomeData.TroopUnit u : HomeData.troopUnits()){
			if (!visible.contains( u.troop )) visible.add( u.troop );
		}
		if (HomeData.battlePotions().settle( HomeData.battlePotionRoom(), System.currentTimeMillis() )) HomeData.saveNow();
		add( new WndRaidConfig( HomeData.troopUnits(), visible, HomeData.armyCap(),
				(units, potions) -> tryStartRaid( search, target, units, potions, true ), () -> search.active = true ) );
	}

	private void tryStartRaid( WndRaidSearch search, HomeSnapshot target, List<HomeData.TroopUnit> units, int[] potions, boolean allowNameRecovery ){
		if (!RaidRoster.canDeploy( units, HomeData.troopUnits(), HomeData.armyCap() )){
			toast( msg( "raid_config_changed" ) );
			showRaidConfig( search, target );
			return;
		}
		search.active = true;
		//本地进攻额度（真人/人机共用，4 小时 2 次）：用完则不开战
		if (HomeData.raidAttacksLeft( System.currentTimeMillis() ) <= 0){
			toast( msg( "raid_attack_quota" ) );
			return;
		}
		if (raidStarting) return;
		raidStarting = true;
		if (BotHomeCatalog.isBot( target.owner )){
			//人机目标：跳过 RaidNet.beginAttack（不占真人配额），本地 permit 直接进战斗
			raidStarting = false;
			if (ShatteredPixelDungeon.scene() != HomeScene.this) return;
			if (!RaidRoster.canDeploy( units, HomeData.troopUnits(), HomeData.armyCap() )){
				toast( msg( "raid_config_changed" ) );
				return;
			}
			enterRaid( target, units, null, potions );
			return;
		}
		final String owner = GardenData.deviceId();
		RaidNet.beginAttack( target, new RaidNet.Cb<RaidNet.AttackPermit>() {
			@Override
			public void ok( RaidNet.AttackPermit permit ){
				raidStarting = false;
				if (ShatteredPixelDungeon.scene() != HomeScene.this || !owner.equals( GardenData.deviceId() )){
					RaidNet.releaseAttack( owner, permit );
					return;
				}
				if (RaidNet.online() && !permit.sync){
					RaidNet.releaseAttack( owner, permit );
					toast( msg( "raid_sync_required" ) );
					return;
				}
				if (!RaidRoster.canDeploy( units, HomeData.troopUnits(), HomeData.armyCap() )){
					RaidNet.releaseAttack( owner, permit );
					toast( msg( "raid_config_changed" ) );
					return;
				}
				enterRaid( target, units, permit, potions );
			}
			@Override
			public void fail( String error ){
				raidStarting = false;
				if (ShatteredPixelDungeon.scene() != HomeScene.this || !owner.equals( GardenData.deviceId() )) return;
				if ("UPDATE_REQUIRED".equals( error )){
					showRaidUpdateRequired( search );
					return;
				}
				if (RaidNet.nameConflict( error )){
					if (!search.isOpen()) return;
					// Only retry an explicit pre-ticket rejection, never a timeout or a paid attack.
					Runnable resume = () -> {
						if (search.isOpen() && owner.equals(GardenData.deviceId())
								&& ShatteredPixelDungeon.scene() == HomeScene.this) {
							tryStartRaid(search, target, units, potions, false);
						}
					};
					if (allowNameRecovery && error.startsWith("NAME_MISMATCH\t") && RaidProfile.valid(RaidProfile.name())){
						toast( msg( "raid_name_restored", RaidProfile.name() ) );
						resume.run();
					} else if (allowNameRecovery && "NEED_NAME".equals(error)){
						promptHomeName(resume);
					} else {
						search.showRefreshMessage("raid_name_unavailable");
					}
					return;
				}
				if ("TARGET_PROTECTED".equals( error ) || "TARGET_UNAVAILABLE".equals( error )){
					toast( msg( "raid_target_replaced" ) );
					if (search.isOpen()) search.hide();
					openRaid( true );
					return;
				}
				toast( "QUOTA".equals( error ) ? msg( "raid_attack_quota" ) : msg( "raid_net_fallback" ) );
			}
		} );
	}

	private void enterRaid( HomeSnapshot snapshot, List<HomeData.TroopUnit> units, RaidNet.AttackPermit permit, int[] potions ){
		//开战即计一次本地进攻次数（真人/人机统一在这里计数）
		suspendRaidReceipts();
		HomeData.recordRaidAttack( System.currentTimeMillis() );
		HomeData.conveyors().pauseForRaid( System.currentTimeMillis() );
		HomeData.saveNow();
		RaidScene.pending = snapshot;
		RaidScene.pendingSelection = units;
		RaidScene.pendingPotions = potions;
		//人机目标没有在线许可：ticket/blockades 留空，结算时按 owner 前缀走本地分支
		RaidScene.pendingTicket = permit == null ? null : permit.ticket;
		RaidScene.pendingSync = permit != null && permit.sync;
		RaidScene.pendingBlockades = permit != null && permit.blockades;
		ShatteredPixelDungeon.switchScene( RaidScene.class );
	}

	private void startDefense(){
		HomeBuilding camp = HomeData.camp();
		if (camp != null && camp.damaged){
			toast( msg( "defense_camp_damaged" ) );
			return;
		}
		if (!HomeData.defenseAvailable()){
			long remain = HomeData.defenseRemainMs();
			toast( msg( "defense_cooldown_toast", remain / 3600000L, (remain / 60000L) % 60L ) );
			return;
		}
		boolean hasDefense = false;
		for (HomeBuilding hb : HomeData.buildings()){
			if ((hb.tower() && !hb.damaged) || (hb.type.trap() && hb.operational())){
				hasDefense = true;
				break;
			}
		}
		if (!hasDefense && HomeData.army() <= 0){
			toast( msg( "defense_need_defense" ) );
			return;
		}
		cancelPlacement();
		cancelRelocate();
		closeInfo();
		closeConfig();
		closeBuildMenu();
		//2026-11-28：开战打断正在进行的自爆采集（资源点白色描边一并撤销）
		for (Soldier s : soldiers){
			s.cancelBombOrder();
		}
		refreshGarrisons();
		//2026-11-25：改为按结果消耗次数——胜利消耗；2026-11-28：主动结束与失败都不消耗
		HomeData.saveNow();
		RaidNet.pauseSettlementPolling();
		defense = new Defense();
		defense.start();
	}

	/**
	 * 人机来袭迎战入口：Defense 难度按攻守比缩放，结果走回调。
	 * 被动应战不做冷却/防御设施检查（缩放系数由 BotRaidDirector 计算）。
	 *
	 * @param botPower 进攻人机战力（决定派出兵种/等级/数量与药水储备，见 BotRaidRoster）
	 */
	public void startBotDefense( int botPower, float healthScale, float damageScale, Runnable onVictory, Runnable onEnded ){
		if (defense != null) return;
		HomeBuilding camp = HomeData.camp();
		if (camp != null && camp.damaged){
			toast( msg( "defense_camp_damaged" ) );
			return;
		}
		cancelPlacement();
		cancelRelocate();
		closeInfo();
		closeConfig();
		closeBuildMenu();
		for (Soldier s : soldiers){
			s.cancelBombOrder();
		}
		refreshGarrisons();
		HomeData.saveNow();
		RaidNet.pauseSettlementPolling();
		defense = new Defense( healthScale, damageScale, onVictory, onEnded );
		//A1：开战前拍快照；非胜负结束（返回/切后台/主动结束/场景销毁）一律回滚到这一帧
		defense.bot = true;
		defense.botPower = botPower;
		defense.botSnapshot = HomeData.snapshot();
		//开战即落盘「进行中」标记：之后若被清后台/崩溃，下次进家园按中断处理并进入冷却
		HomeData.markBotRaidStarted();
		HomeData.saveNow();
		defense.start();
	}

	/**
	 * A4：防御事件时间流速——按住加速按钮期间 2 倍速，松开恢复 1 倍。
	 * 只在防御战进行中生效，避免平时误触影响家园生产节奏。
	 */
	private float battleSpeed(){
		return HomeBattleSpeed.of( speedHeld, defense != null && defense.active );
	}

	/**
	 * 2026-12-10：多点触控修复——遍历全部触点，任一手指落在加速按钮矩形上即视为按住。
	 * 与 bottomBarHit 同口径：触点屏幕坐标经 uiCamera 换算到 UI 逻辑坐标后做矩形命中。
	 */
	private boolean speedBtnTouched(){
		if (speedBtn == null || !speedBtn.visible || !speedBtn.active) return false;
		for (int i = 0; i < Gdx.input.getMaxPointers(); i++){
			if (!Gdx.input.isTouched( i )) continue;
			PointF p = uiCamera.screenToCamera( Gdx.input.getX( i ), Gdx.input.getY( i ) );
			if (speedBtn.inside( p.x, p.y )) return true;
		}
		return false;
	}

	/**
	 * A1：人机防御战「非胜负结束」二次确认。
	 * 确认后回滚到开战前（不应用战报、不损坏建筑、pending 保留 = 仍然进攻）。
	 *
	 * @param leaving 确认后是否直接离开家园（返回花园）；false = 留在家园但整场重建
	 */
	private void confirmBotAbort( boolean leaving ){
		add( new WndOptions( msg( "bot_abort_title" ), msg( "bot_abort_body" ),
				msg( "bot_abort_confirm" ), msg( "bot_abort_cancel" ) ){
			@Override
			protected void onSelect( int index ){
				if (index != 0) return;
				if (defense != null && defense.active) defense.abort();
				if (leaving){
					ShatteredPixelDungeon.switchScene( GardenScene.class );
				} else {
					//回滚后场景对象引用全部失效：整场重建（重新进家园会再次弹人机来袭）
					ShatteredPixelDungeon.switchScene( HomeScene.class );
				}
			}
		} );
	}

	//******************************** 弹层工具 ********************************

	private void closeLayer( Group g ){
		if (g == null) return;
		g.killAndErase();
		g.destroy();
	}

	private void toast( String msg ){
		if (toastText == null || toastLayer == null) return;
		toastText.maxWidth( Math.max( 60, (int)(W - safe.left - safe.right) - 24 ) );
		toastText.text( msg );
		float pw = toastText.width() + 14f;
		float ph = toastText.height() + 8f;
		float bottom = hudBottomTop > 0f ? hudBottomTop - 4f : H - safe.bottom - 30f;
		if (saveDataBtn != null && saveDataBtn.visible) bottom = Math.min( bottom, saveDataBtn.top() - 4f );
		if (bulkRepairBtn != null && bulkRepairBtn.visible) bottom = Math.min( bottom, bulkRepairBtn.top() - 4f );
		if (tutorial != null && tutorial.visible) bottom = Math.min( bottom, tutorial.cardY - 4f );
		float px = align( safe.left + (W - safe.left - safe.right - pw) / 2f );
		float py = align( bottom - ph );
		if (toastBgBorder != null){
			toastBgBorder.size( pw, ph );
			toastBgBorder.x = px;
			toastBgBorder.y = py;
		}
		if (toastBg != null){
			toastBg.size( Math.max( 1f, pw - 2f ), Math.max( 1f, ph - 2f ) );
			toastBg.x = px + 1f;
			toastBg.y = py + 1f;
		}
		toastText.setPos( align( px + 7f ), align( py + 4f ) );
		toastLayer.visible = true;
		toastTimer = 2.6f;
		bringToFront( toastLayer );
	}

	/** 家园建筑面板 B 套（灵纹羊皮）底板；8px 边距与原 Chrome 窗口接近，内容坐标不需大改。 */
	private NinePatch homePanelChrome(){
		return new NinePatch( Assets.Environment.HOME_UI_PANEL_B, 8 );
	}

	/** 家园战斗音效：同音效 80ms 节流，避免同帧大量重复播放爆音。 */
	private final com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleSound battleSound =
			new com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleSound();

	private void playSfx( String id, float volume, float pitch ){
		Camera camera = Camera.main;
		if (camera != null) battleSound.play( id, camera.scroll.x + camera.width * 0.5f,
				camera.scroll.y + camera.height * 0.5f, volume, pitch );
	}

	//******************************** 离线收益弹窗（v11） ********************************

	/** 展示离线工人收益；无收益不调用。 */
	private void showOfflineReport( HomeData.OfflineReport report ){
		if (report == null || report.empty()) return;
		if (offlineWindow != null) closeLayer( offlineWindow );

		InfoPanel panel = new InfoPanel();
		panel.camera = uiCamera;

		Button blocker = new Button() {
			@Override
			protected void onClick(){}
		};
		blocker.setRect( 0, 0, W, H );
		panel.add( blocker );

		ColorBlock scrim = new ColorBlock( W, H, SCRIM );
		scrim.x = 0; scrim.y = 0;
		panel.add( scrim );

		float availW = W - safe.left - safe.right;
		float availH = H - safe.top - safe.bottom;
		float pw = Math.min( availW - 16f, 280f );
		int rows = (report.wood > 0 ? 1 : 0) + (report.stone > 0 ? 1 : 0)
				+ (report.gold > 0 ? 1 : 0) + (report.food > 0 ? 1 : 0)
				+ (report.iron > 0 ? 1 : 0) + (report.alchemyEnergy > 0 ? 1 : 0)
				+ (report.conveyedToHome > 0 || report.conveyedToMine > 0 ? 1 : 0);
		float ph = Math.min( 96f + rows * 18f, availH - 12f );
		float px = align( safe.left + (availW - pw) / 2f );
		float py = align( safe.top + (availH - ph) / 2f );

		NinePatch chrome = homePanelChrome();
		chrome.x = px; chrome.y = py;
		chrome.size( pw, ph );
		panel.add( chrome );

		float ix = px + chrome.marginLeft();
		float iy = py + chrome.marginTop();
		float iw = pw - chrome.marginHor();

		RenderedTextBlock title = renderTextBlock( msg( "offline_title" ), 11 );
		title.hardlight( GOLD );
		title.setPos( align( ix + (iw - title.width()) / 2f ), align( iy + 2 ) );
		panel.add( title );

		RenderedTextBlock desc = renderTextBlock( msg( "offline_desc" ), 7 );
		desc.hardlight( TEXT_DIM );
		desc.maxWidth( (int)iw );
		desc.setPos( align( ix ), align( Math.max( iy + 18, title.bottom() + 4f ) ) );
		panel.add( desc );

		float rowY = Math.max( iy + 36, desc.bottom() + 6f );
		rowY = addOfflineRow( panel, ix, iw, rowY, 0, report.wood );
		rowY = addOfflineRow( panel, ix, iw, rowY, 1, report.stone );
		rowY = addOfflineRow( panel, ix, iw, rowY, 2, report.food );
		rowY = addOfflineRow( panel, ix, iw, rowY, HomeSnapshot.RES_GOLD, report.gold );
		//2026-12-04：铁矿工离线产出（RES_IRON = 4）
		rowY = addOfflineRow( panel, ix, iw, rowY, HomeSnapshot.RES_IRON, report.iron );
		rowY = addOfflineRow( panel, ix, iw, rowY, HomeSnapshot.RES_ENERGY, report.alchemyEnergy );
		if (report.conveyedToHome > 0 || report.conveyedToMine > 0){
			RenderedTextBlock line = renderTextBlock(
					msg( "conveyor_offline", report.conveyedToHome, report.conveyedToMine ), 7 );
			line.maxWidth( (int)iw );
			line.setPos( align( ix ), align( rowY ) );
			panel.add( line );
			rowY = line.bottom() + 4f;
		}

		TextButton confirm = new TextButton( msg( "offline_confirm" ), Chrome.Type.RED_BUTTON, TEXT,
				new Runnable() {
					@Override
					public void run(){
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						confirmOfflineReport();
					}
				} );
		float footerBottom = fitInfoPanel( panel, chrome, pw, py, ph, availH, rowY, panelButtonsHeight( iw, 1 ) );
		layoutPanelButtons( panel, ix, iw, footerBottom, confirm );

		ui.add( panel );
		ui.bringToFront( panel );
		offlineWindow = panel;
	}

	private float addOfflineRow( Group panel, float ix, float iw, float y, int iconIndex, int amount ){
		if (amount <= 0) return y;
		Image icon = HomeResourceArt.icon( iconIndex, 16f );
		icon.texture.filter( Texture.NEAREST, Texture.NEAREST );
		icon.x = align( ix + 2 );
		icon.y = align( y - 2 );
		panel.add( icon );
		RenderedTextBlock line = renderTextBlock( msg( "offline_row",
				resourceName( RES_KEYS[iconIndex] ), amount ), 8 );
		line.hardlight( TEXT );
		line.maxWidth( (int)Math.max( 40f, iw - 26f ) );
		line.setPos( align( ix + 24 ), align( y ) );
		panel.add( line );
		return Math.max( y + 18f, line.bottom() + 4f );
	}

	/** 确认离线收益：关闭弹窗，图标从中心飞到对应资源槽并滚动数字。 */
	private void confirmOfflineReport(){
		if (offlineWindow != null){
			closeLayer( offlineWindow );
			offlineWindow = null;
		}
		if (offlineReport == null) return;
		offlinePending = false;
		float delay = 0f;
		int[] idx = { 0, 1, 2, 4, 5 };
		int[] gains = { offlineReport.wood, offlineReport.stone, offlineReport.food,
				offlineReport.iron, offlineReport.gold };
		for (int i = 0; i < idx.length; i++){
			if (gains[i] <= 0) continue;
			GainFlyFx fx = new GainFlyFx( idx[i], delay );
			gainFxs.add( fx );
			ui.add( fx );
			ui.bringToFront( fx );
			delay += 0.08f;
		}
		offlineReport = null;
		Runnable next = pendingEntryPopup;
		pendingEntryPopup = null;
		if (next != null) next.run();
	}

	private void startResourceRoll( int index, int target ){
		if (index < 0 || index >= resourceTexts.length || resourceTexts[index] == null) return;
		resourceRollFrom[index] = resourceDisplay[index];
		resourceRollTo[index] = target;
		resourceRollT[index] = ROLL_DURATION;
	}

	private void updateResourceRolls( float dt ){
		for (int i = 0; i < resourceTexts.length; i++){
			if (resourceTexts[i] == null || resourceRollT[i] <= 0f) continue;
			resourceRollT[i] = Math.max( 0f, resourceRollT[i] - dt );
			float p = 1f - resourceRollT[i] / ROLL_DURATION;
			int v = resourceRollFrom[i] + Math.round( (resourceRollTo[i] - resourceRollFrom[i]) * p );
			resourceDisplay[i] = v;
			resourceTexts[i].text( String.valueOf( v ) );
			fitResourceChip( i, v );
			if (resourceRollT[i] <= 0f){
				resourceDisplay[i] = resourceRollTo[i];
				resourceTexts[i].text( String.valueOf( resourceRollTo[i] ) );
				fitResourceChip( i, resourceRollTo[i] );
			}
		}
	}

	private void updateGainFxs( float dt ){
		for (int i = gainFxs.size() - 1; i >= 0; i--){
			GainFlyFx fx = gainFxs.get( i );
			fx.step( dt );
			if (fx.done){
				fx.killAndErase();
				fx.destroy();
				gainFxs.remove( i );
			}
		}
	}

	/** 离线收益图标：中心脉冲 → 飞到资源槽 → 数字滚动。 */
	private class GainFlyFx extends Image {
		final int index;
		float delay;
		float t;
		final float startX, startY, endX, endY;
		final float baseScale;
		boolean arrived;
		boolean done;

		GainFlyFx( int index, float delay ){
			super( HomeResourceArt.icon( index, HomeResourceArt.CROP_W ) );
			this.index = index;
			this.delay = delay;
			baseScale = scale.x;
			origin.set( width / 2f, height / 2f );
			scale.set( baseScale * 1.1f );
			startX = align( W / 2f ) - width / 2f;
			startY = align( H / 2f ) - height / 2f;
			endX = resourceIconCx[index] - width / 2f;
			endY = resourceIconCy[index] - height / 2f;
			x = startX;
			y = startY;
		}

		void step( float dt ){
			if (done) return;
			if (delay > 0f){
				delay -= dt;
				return;
			}
			t += dt;
			//0~0.12 放大；0.12~0.22 缩回；0.22~0.67 飞行
			if (t < 0.12f){
				float p = t / 0.12f;
				scale.set( baseScale * (1.1f + 0.35f * p) );
			} else if (t < 0.22f){
				float p = (t - 0.12f) / 0.10f;
				scale.set( baseScale * (1.45f - 0.45f * p) );
			} else if (t < 0.67f){
				float p = (t - 0.22f) / 0.45f;
				p = 1f - (1f - p) * (1f - p);
				x = startX + (endX - startX) * p;
				y = startY + (endY - startY) * p;
				scale.set( baseScale * (1.0f - 0.5f * p) );
			} else {
				if (!arrived){
					arrived = true;
					startResourceRoll( index, HomeData.amount( RES_KEYS[index] ) );
				}
				done = true;
			}
		}
	}

	private static float clamp( float v, float min, float max ){
		return Math.max( min, Math.min( max, v ) );
	}

	/** 把角度差折算到 -180~180，避免炮台绕远路。 */
	private static float normalAngle( float deg ){
		while (deg > 180f) deg -= 360f;
		while (deg < -180f) deg += 360f;
		return deg;
	}

	/** 实际操作完成后推进；面板关闭和普通“下一步”不算操作完成。 */
	private void tutorialAction( int step ){
		if (tutorial != null && !tutorialSuspended) HomeData.advanceTutorial( step );
	}

	private HomeBuilding tutorialBuilding( HomeBuilding.Type type ){
		for (HomeBuilding b : HomeData.buildings()) if (b.type == type) return b;
		return null;
	}

	/** 非模态操作提示；不拦截目标建筑、地图或工具栏的输入。 */
	private class HomeTutorial extends Group {
		private Group card;
		private final Group ring = new Group();
		private final ColorBlock[] edges = new ColorBlock[4];
		private int shownStep = -1;
		private HomeBuilding focusBuilding;
		private float fx, fy, fw, fh;
		private boolean hasWorldTarget;
		private float cardX, cardY, cardW, cardH;

		HomeTutorial(){
			camera = uiCamera;
			add( ring );
			for (int i=0; i<4; i++){
				edges[i] = new ColorBlock( 1, 1, 0xFFFFD24A );
				ring.add( edges[i] );
			}
		}

		private void outline( float x, float y, float w, float h ){
			ring.visible = true;
			edges[0].x=x; edges[0].y=y; edges[0].size(w,2);
			edges[1].x=x; edges[1].y=y+h-2; edges[1].size(w,2);
			edges[2].x=x; edges[2].y=y; edges[2].size(2,h);
			edges[3].x=x+w-2; edges[3].y=y; edges[3].size(2,h);
		}

		boolean blocksMap( float x, float y ){
			return visible && x >= cardX && x <= cardX + cardW && y >= cardY && y <= cardY + cardH;
		}

		void refresh(){
			int step = HomeData.tutorialStep();
			boolean modal = offlineWindow != null || infoPanel != null || configPanel != null
					|| resourceDetailPanel != null || buildMenu != null || relocating;
			for (Gizmo g : HomeScene.this.members){
				if (g instanceof Window && g.exists) modal = true;
			}
			visible = active = !tutorialSuspended && step < HomeData.TUTORIAL_DONE
					&& !modal && !(defense != null && defense.active);
			if (!visible) return;
			if (shownStep != step || (step == 4 && focusBuilding != tutorialBuilding( HomeBuilding.Type.BARRACKS ))){
				shownStep = step;
				buildCard( step );
			}
			ring.visible = false;
			if (focusBuilding != null){
				fx = focusBuilding.x*TILE; fy = focusBuilding.y*TILE;
				fw = focusBuilding.w*TILE; fh = focusBuilding.h*TILE;
			}
			if (hasWorldTarget){
				com.watabou.utils.Point a = Camera.main.cameraToScreen( fx, fy );
				com.watabou.utils.Point b = Camera.main.cameraToScreen( fx + fw, fy + fh );
				PointF p = uiCamera.screenToCamera( a.x, a.y );
				PointF q = uiCamera.screenToCamera( b.x, b.y );
				outline( p.x, p.y, q.x-p.x, q.y-p.y );
			} else if (step == 1){
				outline( resourceIconCx[0]-10, resourceIconCy[0]-9, 22, 20 );
			} else if ((step == 2 || step == 4) && placementType == null){
				outline( buildBtn.left(), buildBtn.top(), buildBtn.width(), buildBtn.height() );
			}
		}

		private void buildCard( int step ){
			if (card != null) closeLayer( card );
			card = new Group();
			add( card );
			cardW = Math.min( 280f, W - safe.left - safe.right - 12f );
			cardX = align( safe.left + (W - safe.left - safe.right - cardW) / 2f );
			RenderedTextBlock text = renderTextBlock( msg( "home_tutorial_" + step ), 7 );
			text.maxWidth( (int)cardW - 14 );
			cardH = text.height() + 34f;
			float dockTop = hudBottomTop > 0f ? hudBottomTop : H - safe.bottom - 26f;
			cardY = align( dockTop - 27f - cardH );
			ColorBlock border = new ColorBlock( cardW, cardH, 0xCC9A7642 );
			border.x = cardX; border.y = cardY; card.add( border );
			ColorBlock bg = new ColorBlock( Math.max( 1f, cardW - 2f ), Math.max( 1f, cardH - 2f ), 0xEE1B140E );
			bg.x = cardX + 1f; bg.y = cardY + 1f; card.add( bg );
			text.setPos( cardX + 7f, cardY + 5f ); card.add( text );
			TextButton skip = new TextButton( msg( "home_tutorial_skip" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable(){
				@Override public void run(){ HomeData.finishTutorial(); refresh(); }
			});
			skip.setRect( cardX + 5f, cardY + cardH - 23f, 64f, 19f ); card.add( skip );
			if (step == HomeData.TUTORIAL_DONE - 1){
				TextButton finish = new TextButton( msg( "home_tutorial_finish" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable(){
					@Override public void run(){ HomeData.finishTutorial(); refresh(); }
				});
				finish.setRect( cardX + cardW - 73f, cardY + cardH - 23f, 68f, 19f ); card.add( finish );
			}
			focusBuilding = null;
			HomeBuilding.Type target = step == 0 || step == 7 ? HomeBuilding.Type.CAMP
					: step == 2 ? HomeBuilding.Type.LUMBER : step == 4 ? HomeBuilding.Type.BARRACKS
					: step == 5 ? HomeBuilding.Type.POTION_ROOM : step == 6 ? HomeBuilding.Type.LIBRARY : null;
			if (target != null) focusBuilding = tutorialBuilding( target );
			hasWorldTarget = focusBuilding != null;
			if (focusBuilding != null){
				fx = focusBuilding.x*TILE; fy = focusBuilding.y*TILE;
				fw = focusBuilding.w*TILE; fh = focusBuilding.h*TILE;
			} else if (step == 3 && !HomeData.farmPlots().isEmpty()){
				HomeFarmPlot plot = HomeData.farmPlots().get( 0 );
				fx = plot.x*TILE; fy = plot.y*TILE; fw = fh = HomeFarmPlot.SIZE*TILE;
				hasWorldTarget = true;
			}
			if (hasWorldTarget){
				Camera.main.snapTo( fx+fw/2, fy+fh/2 );
				clampCamera();
			}
		}
	}

	//******************************** 生命周期 ********************************

	@Override
	public void update(){
		super.update();
		if (ui == null || refreshingRaidInbox) return;
		if (succubusDoll != null && (dollCheckDelay -= Game.elapsed) <= 0){
			dollCheckDelay = 2f;
			if (!succubusDoll.visible || !dollSpace(cellX(succubusDoll.x + succubusDoll.width()/2),
					cellY(succubusDoll.y + succubusDoll.height() - 1))) positionDoll();
		}
		if (tutorial != null) tutorial.refresh();
		updateSaveDataButton();
		//v12：地形脏标记每帧最多重建一次；水面持续滚动
		if (terrainDirty){
			terrainDirty = false;
			rebuildTerrain();
		}
		if (waterLayer != null){
			waterOfs -= 5f * Game.elapsed;
			waterLayer.offsetTo( 0, waterOfs );
		}
		//v12：踏平延迟落盘 + 每 60 秒高草生长结算
		if (terrainSavePending){
			terrainSaveTimer -= Game.elapsed;
			if (terrainSaveTimer <= 0f){
				terrainSavePending = false;
				HomeData.saveNow();
			}
		}
		grassSettleTimer -= Game.elapsed;
		if (grassSettleTimer <= 0f){
			grassSettleTimer = 60f;
			settleTerrainGrowth();
		}
		//A4：按住倍速期间，防御战与单位推进加速运行（松开恢复）
		//2026-12-10：多点触控修复——每帧轮询全部触点，任一手指落在加速按钮上即视为按住
		speedHeld = (defense != null && defense.active) && speedBtnTouched();
		float battleDt = Game.elapsed * battleSpeed();
		if (defense != null && defense.active){
			defense.update( battleDt );
		}
		//v9：常驻士兵 / 工人 / 牲畜 / 弹丸的统一推进
		updateUnits( battleDt );
		//v14：树木成长动画
		for (ResourceNodeView v : nodeViews) v.update( Game.elapsed );
		for (ChessChestView v : chessChestViews) v.update( Game.elapsed );
		//v14：停留期间每 2 小时刷一批树；30 秒轮询一次，未到时间直接返回
		treeRefreshTimer -= Game.elapsed;
		if (treeRefreshTimer <= 0f){
			treeRefreshTimer = 30f;
			int awarded = defense == null ? (HomeData.placeRaidResourceRewards() + HomeData.placePendingChessChests()) : 0;
			if (awarded > 0){
				markTerrainDirty();
				buildField( true );
				HomeData.saveNow();
			} else if (HomeData.refreshTreesIfDue( System.currentTimeMillis() ) > 0){
				markTerrainDirty();
				buildNodeViews( true );
				//重建视图后补回仍在执行的自爆指令描边
				for (Soldier s : soldiers){
					HomeResourceNode t = s.bombTargetNode();
					if (t != null) setBombTargetOutline( t, true );
				}
			} else if (HomeData.refreshIronNodesIfDue( System.currentTimeMillis() ) > 0){
				//2026-12-04：停留期间每日刷 1 批铁矿（上限 4 个）
				markTerrainDirty();
				buildNodeViews( false );
				for (Soldier s : soldiers){
					HomeResourceNode t = s.bombTargetNode();
					if (t != null) setBombTargetOutline( t, true );
				}
			} else if (HomeData.refreshStoneNodesIfDue( System.currentTimeMillis() ) > 0){
				//2026-12-06：停留期间每 8 小时刷 1 批石头堆（4~6 个，上限 30 个）
				markTerrainDirty();
				buildNodeViews( false );
				for (Soldier s : soldiers){
					HomeResourceNode t = s.bombTargetNode();
					if (t != null) setBombTargetOutline( t, true );
				}
			}
		}
		//2026-11-25：城墙受击白闪计时
		for (HomeBuildingView v : buildingViews) v.updateFlash( Game.elapsed );
		//v9：生产建筑实时进度条
		refreshProgressBar();
		//2026-12-02：施工详情实时进度与钻石报价
		refreshConstructionPanel();
		//v9：兵营实时训练进度
		refreshBarracksRows();
		//v11：顶栏数字滚动 + 离线收益图标飞行
		//2026-11-25：先做一次实时同步，任何资源变化（建造/升级/维修/训练/工人卸货/农田收获）
		//即使调用方漏了 refreshResources 也能立刻反映到顶栏
		syncResourceTexts();
		updateResourceRolls( Game.elapsed );
		updateGainFxs( Game.elapsed );
		//2026-11-24 重构：目标标记脉冲动画
		if (targetMarker != null) targetMarker.updateMarker( Game.elapsed );
		//2026-11-25：详情中的防御塔被拆除/摧毁后收起范围圈
		if (rangeBuilding != null && !HomeData.buildings().contains( rangeBuilding )){
			hideTowerRange();
		}
		if (toastTimer > 0f){
			toastTimer -= Game.elapsed;
			if (toastTimer <= 0f && toastLayer != null) toastLayer.visible = false;
		}
		if (demolishTimer > 0f){
			demolishTimer -= Game.elapsed;
			if (demolishTimer <= 0f) demolishTarget = null;
		}
		updateBulkRepairButton();
		repairCheckTimer -= Game.elapsed;
		if (repairCheckTimer <= 0f){
			repairCheckTimer = 0.5f;
			if (defense == null || !defense.active){
				List<HomeBuilding> done = HomeData.finishRepairs( System.currentTimeMillis() );
				if (!done.isEmpty()){
					HomeData.saveNow();
					buildBuildings();
					if (done.contains( repairPanelBuilding )) openBuilding( repairPanelBuilding );
					toast( done.size() == 1 ? msg( "repair_done", buildingName( done.get( 0 ) ) )
							: msg( "repair_done_many", done.size() ) );
				}
			}
			//2026-12-02：施工完工结算（防御战期间暂停，避免快照与实际等级错位）
			if (defense == null || !defense.active){
				HomeData.ConstructionDone built =
						HomeData.finishConstructions( System.currentTimeMillis() );
				if (built.any()){
					HomeData.saveNow();
					buildBuildings();
					if (!built.plots.isEmpty()) buildFarmPlots();
					refreshResources();
					if (!built.buildings.isEmpty()) refreshGarrisons();
					if (!built.buildings.isEmpty()){
						HomeBuilding last = built.buildings.get( built.buildings.size() - 1 );
						toast( last.level <= 1
								? msg( "construction_done_build", buildingName( last ) )
								: msg( "construction_done_upgrade", buildingName( last ), last.level ) );
					} else {
						toast( msg( "construction_done_farm" ) );
					}
				}
			}
		}
		//2026-11-25：农田自动收获（防御中暂停，避免战斗快照与资源并发修改）
		farmHarvestTimer -= Game.elapsed;
		if (farmHarvestTimer <= 0f){
			farmHarvestTimer = 1f;
			long now = System.currentTimeMillis();
			productionNeedsSave |= HomeData.settleProduction( now );
			if ((defense == null || !defense.active) && HomeData.research().defenseUpdatePending()) RaidNet.publish();
			refreshPower();
			if (defense == null || !defense.active){
				if (!settlementSuspended){
					RaidNet.resumeSettlementPolling();
					RaidNet.retrySettlements();
				}
				if (RaidNet.takeCreditRefresh()) refreshResources();
				int gained = HomeData.autoHarvest( now );
				if (gained > 0){
					HomeData.saveNow();
					refreshResources();
					toast( msg( "farm_auto_harvest", gained ) );
				}
			}
		}
		productionSaveTimer -= Game.elapsed;
		conveyorTimer -= Game.elapsed;
		updateConveyorCargo();
		if (conveyorTimer <= 0f){
			conveyorTimer = 0.25f;
			showRaidDeliveryNotice();
			settleLiveMineTransport( System.currentTimeMillis() );
		}
		if (productionNeedsSave && productionSaveTimer <= 0f){
			productionNeedsSave = false;
			productionSaveTimer = 15f;
			HomeData.saveNow();
		}
		//2026-12-07：大本营 5 级一次性矿洞入口剧情
		mineStoryTimer -= Game.elapsed;
		if (mineStoryTimer <= 0f){
			mineStoryTimer = 1f;
			maybeTriggerMineStory();
		}
		//2026-12-06：所有世界对象位置更新完毕后统一 Y-sort，绘制顺序即遮挡顺序
		if (ysortLayer != null) ysortLayer.sortNow();
	}

	// 旧场景的回执不能提前影响离线运量；回场先落守方战报，再补算，最后重拉攻方回执。
	private void suspendRaidReceipts(){
		settlementSuspended = true;
		RaidNet.pauseSettlementPolling();
	}

	private void settleLiveMineTransport( long now ){
		if (HomeData.settleMineTransport( now ).changed){
			productionNeedsSave = true;
			drawConveyors();
			refreshResources();
		}
	}

	private HomeData.OfflineReport settleBeforeRaidReceipts(){
		long now = System.currentTimeMillis();
		return settlementSuspended ? HomeData.settleOffline( now ) : RaidInbox.settleAndResume( now );
	}

	@Override
	public void onPause(){
		suspendRaidReceipts();
		//A1：人机防御战未分胜负就切后台 → 直接回滚到开战前（不应用战报，仍然进攻），
		//避免下方 saveNow 把战损写进存档；恢复时整场重建
		if (defense != null && defense.active && defense.bot){
			defense.abort();
			botAbortRebuild = true;
		}
		if (ui != null && !refreshingRaidInbox){
			saveView();
			HomeData.markLeftHome( System.currentTimeMillis() );
		}
		GardenData.saveNow();
		super.onPause();
	}

	@Override
	public void onResume(){
		super.onResume();
		if (botAbortRebuild){
			//回滚后场景对象引用全部失效：整场重建（重新进家园会再次弹人机来袭）
			botAbortRebuild = false;
			ShatteredPixelDungeon.switchScene( HomeScene.class );
			return;
		}
		settlementSuspended = false;
		if (ui == null || refreshingRaidInbox || (defense != null && defense.active)) return;
		long now = System.currentTimeMillis();
		if (now - HomeData.lastLeaveAt() < 1_000L){
			settleLiveMineTransport( now );
			RaidNet.resumeSettlementPolling();
			return;
		}
		if (RaidNet.online()){
			refreshingRaidInbox = true;
			RaidInbox.poll( changed -> {
				if (Game.scene() != this) return;
				if (changed){
					ShatteredPixelDungeon.switchScene( HomeScene.class );
				} else {
					refreshingRaidInbox = false;
					settleResumedHome();
				}
			} );
			return;
		}
		settleResumedHome();
	}

	private void settleResumedHome(){
		HomeData.OfflineReport report = settleBeforeRaidReceipts();
		drawConveyors();
		refreshGarrisons();
		syncOutdoorSoldiers();
		buildField( false );
		buildBuildings();
		buildFarmPlots();
		refreshResources();
		if (!report.empty() && offlineWindow == null){
			offlineReport = report;
			offlinePending = true;
			showOfflineReport( report );
		}
	}

	@Override
	public void onBackPressed(){
		if (ui == null || refreshingRaidInbox){
			ShatteredPixelDungeon.switchScene( GardenScene.class );
			return;
		}
		if (offlineWindow != null){
			confirmOfflineReport();
			return;
		}
		if (conveyorEdit != ConveyorEdit.OFF){
			cancelConveyorEdit();
			return;
		}
		if (placementType != null){
			cancelPlacement();
			return;
		}
		if (relocating){
			cancelRelocate();
			return;
		}
		if (buildMenu != null){
			closeBuildMenu();
			return;
		}
		if (configPanel != null){
			closeConfig();
			return;
		}
		if (infoPanel != null){
			closeInfo();
			return;
		}
		if (resourceDetailPanel != null){
			closeResourceDetail();
			return;
		}
		if (tutorial != null && tutorial.visible){
			tutorialSuspended = true;
			tutorial.refresh();
			return;
		}
		if (defense != null && defense.active){
			if (defense.bot){
				//A1：人机防御战中返回 → 二次确认；确认后回滚到开战前（仍然进攻）再离开
				confirmBotAbort( true );
			} else {
				defense.stop( false, false );
			}
			return;
		}
		suspendRaidReceipts();
		saveView();
		//2026-11-28：离开家园自动拾取地上的所有材料（满仓的留在原地，2 小时内回来还能捡）
		pickupAllDrops();
		HomeData.markLeftHome( System.currentTimeMillis() );
		GardenData.saveNow();
		ShatteredPixelDungeon.switchScene( GardenScene.class );
	}

	@Override
	public void destroy(){
		suspendRaidReceipts();
		//A1：人机防御战未分胜负就离开场景 → 先回滚到开战前（否则下方 saveNow 会把战损写进存档）
		if (defense != null && defense.active && defense.bot){
			defense.abort();
		}
		if (ui != null){
			saveView();
			pickupAllDrops();
			if (!refreshingRaidInbox) HomeData.markLeftHome( System.currentTimeMillis() );
		}
		GardenData.saveNow();
		if (defense != null && defense.active){
			defense.stop( false, false );
		}
		if (gesture != null){
			Game.inputHandler.removeInputProcessor( gesture );
			gesture = null;
		}
		for (HomeExplosionFx fx : explosions) fx.destroy();
		explosions.clear();
		super.destroy();
	}

	private void saveView(){
		HomeData.setView( Camera.main.scroll.x, Camera.main.scroll.y, Camera.main.zoom );
	}

	private static String msg( String key, Object... args ){
		return Messages.get( HomeScene.class, key, args );
	}

	/**
	 * 描边（4 块色块拼成矩形边框），用于「已装备/已放置」高亮。
	 * noosa 没有描边 API，用 4 条色块拼。
	 * 厚度默认 2：游戏画面会被缩放显示，1px 描边在实机上几乎看不见。
	 */
	private static void drawOutline( Group target, float x, float y, float w, float h, int color ){
		drawOutline( target, x, y, w, h, color, 2f );
	}

	private static void drawOutline( Group target, float x, float y, float w, float h, int color, float t ){
		if (target == null || w <= t * 2f || h <= t * 2f) return;
		ColorBlock top = new ColorBlock( w, t, color );       top.x = x;             top.y = y + h - t;     target.add( top );
		ColorBlock bottom = new ColorBlock( w, t, color );    bottom.x = x;         bottom.y = y;           target.add( bottom );
		ColorBlock left = new ColorBlock( t, h, color );      left.x = x;           left.y = y;             target.add( left );
		ColorBlock right = new ColorBlock( t, h, color );     right.x = x + w - t;  right.y = y;             target.add( right );
	}

	/**
	 * 弹出药水/卷轴的名称与介绍（复用图鉴详情窗，样式与图鉴一致）。
	 * 配置面板手里只有 Class<?>，不实例化 Item，直接读 Messages 的 name/desc。
	 */
	private void showItemInfo( Class<?> cls, int iconFrame ){
		if (cls == null) return;

		String name = Messages.get( cls, "name" );
		if (name == null || name.isEmpty() || Messages.NO_TEXT_FOUND.equals( name )){
			name = cls.getSimpleName();
		}
		String desc = Messages.get( cls, "desc" );
		if (desc == null || desc.isEmpty() || Messages.NO_TEXT_FOUND.equals( desc )){
			desc = msg( "info_no_desc" );
		}

		ItemSprite sprite = new ItemSprite( iconFrame );
		ShatteredPixelDungeon.scene().addToFront( new WndJournalItem( sprite, name, desc ) );
	}

	//******************************** 单位操作渲染（2026-11-24 重构） ********************************

	/**
	 * 框选矩形：半透明绿色填充 + 1px 描边，按屏幕坐标两点换算世界坐标渲染。
	 * 纯渲染层，不参与点击命中；命中判定统一在 HomeUnitOps.boxSelect。
	 */
	private class SelectionBox extends Group {

		private final ColorBlock fill = new ColorBlock( 1, 1, 0x336FD36F );
		private final ColorBlock edgeL = new ColorBlock( 1, 1, 0xFF6FD36F );
		private final ColorBlock edgeR = new ColorBlock( 1, 1, 0xFF6FD36F );
		private final ColorBlock edgeT = new ColorBlock( 1, 1, 0xFF6FD36F );
		private final ColorBlock edgeB = new ColorBlock( 1, 1, 0xFF6FD36F );

		SelectionBox(){
			add( fill );
			add( edgeL );
			add( edgeR );
			add( edgeT );
			add( edgeB );
			visible = false;
		}

		/** 按屏幕坐标两点设置选框（起点 = 按下点，终点 = 当前拖拽点）。 */
		void setScreenRect( float sx0, float sy0, float sx1, float sy1 ){
			PointF w0 = Camera.main.screenToCamera( (int)sx0, (int)sy0 );
			PointF w1 = Camera.main.screenToCamera( (int)sx1, (int)sy1 );
			float left = Math.min( w0.x, w1.x ), right = Math.max( w0.x, w1.x );
			float top = Math.min( w0.y, w1.y ), bottom = Math.max( w0.y, w1.y );
			float w = right - left, h = bottom - top;
			fill.scale.set( w, h );
			fill.x = left;
			fill.y = top;
			edgeL.scale.set( 1f, h ); edgeL.x = left;        edgeL.y = top;
			edgeR.scale.set( 1f, h ); edgeR.x = right - 1f;  edgeR.y = top;
			edgeT.scale.set( w, 1f ); edgeT.x = left;        edgeT.y = top;
			edgeB.scale.set( w, 1f ); edgeB.x = left;        edgeB.y = bottom - 1f;
			visible = true;
		}

		void hide(){
			visible = false;
		}
	}

	/**
	 * 移动指令目标标记：绿色倒三角（5 层 ColorBlock 像素风堆叠），带脉冲动画。
	 * 程序化绘制，无新美术资源；显示最新一次移动指令的落点，1.5 秒超时隐藏。
	 */
	private class TargetMarker extends Group implements HomeUnitOps.MoveListener {

		private final ColorBlock[] rows;
		/** 2026-11-25：目标格四边白色描边。 */
		private final ColorBlock[] cellBorder;
		private float timer = 0f;
		/** 脉冲动画累计时间（秒）。 */
		private float pulse = 0f;

		TargetMarker(){
			rows = new ColorBlock[5];
			for (int i = 0; i < rows.length; i++){
				rows[i] = new ColorBlock( 1, 1, 0xFF6FD36F );
				add( rows[i] );
			}
			cellBorder = new ColorBlock[4];
			for (int i = 0; i < cellBorder.length; i++){
				cellBorder[i] = new ColorBlock( 1, 1, 0xFFFFFFFF );
				add( cellBorder[i] );
			}
			visible = false;
		}

		@Override
		public void onMoveIssued( float wx, float wy, int count ){
			//三角形标记指向目标格中心上方，目标格四边描白，避免与相邻格单位混淆
			int tileX = (int)Math.floor( wx / TILE );
			int tileY = (int)Math.floor( wy / TILE );
			float cellX = tileX * (float)TILE;
			float cellY = tileY * (float)TILE;
			float centerX = cellX + TILE / 2f;

			float y0 = cellY + 1f;
			for (int i = 0; i < rows.length; i++){
				float w = 10f - i * 2f;
				rows[i].scale.set( w, 1f );
				rows[i].x = Math.round( centerX - w / 2f );
				rows[i].y = Math.round( y0 + i );
			}

			//四边 1px 白框
			cellBorder[0].scale.set( TILE, 1f );
			cellBorder[0].x = cellX; cellBorder[0].y = cellY;
			cellBorder[1].scale.set( TILE, 1f );
			cellBorder[1].x = cellX; cellBorder[1].y = cellY + TILE - 1f;
			cellBorder[2].scale.set( 1f, TILE );
			cellBorder[2].x = cellX; cellBorder[2].y = cellY;
			cellBorder[3].scale.set( 1f, TILE );
			cellBorder[3].x = cellX + TILE - 1f; cellBorder[3].y = cellY;

			timer = 1.5f;
			visible = true;
		}

		/** 脉冲动画与超时隐藏（场景 update 驱动）。 */
		void updateMarker( float dt ){
			if (!visible) return;
			timer -= dt;
			if (timer <= 0f){
				visible = false;
				return;
			}
			pulse += dt;
			//alpha 在 0.6~1.0 之间按 0.8s 周期呼吸
			float phase = (pulse % 0.8f) / 0.8f;
			float alpha = 0.8f - 0.4f * Math.abs( phase - 0.5f ) * 2f + 0.2f;
			for (ColorBlock row : rows) row.alpha( alpha );
			for (ColorBlock border : cellBorder) border.alpha( alpha );
		}
	}

	//******************************** 攻击范围圈（2026-11-25） ********************************

	/**
	 * 防御塔 / 士兵的攻击范围圈。
	 * <p>程序化生成 128×128 白色圆环贴图，按半径缩放并染色；不占用美术资源。
	 */
	private static class RangeRing extends Image {

		private static final int TEX_SIZE = 128;
		private static SmartTexture texture;

		RangeRing(){
			super( ringTexture() );
			alpha( 0.5f );
			visible = false;
		}

		private static SmartTexture ringTexture(){
			if (texture != null) return texture;
			Pixmap pixmap = new Pixmap( TEX_SIZE, TEX_SIZE, Pixmap.Format.RGBA8888 );
			pixmap.setColor( 0f, 0f, 0f, 0f );
			pixmap.fill();
			pixmap.setColor( 1f, 1f, 1f, 1f );
			float center = TEX_SIZE / 2f;
			float outer = center - 1f;
			float inner = outer - 2f;
			for (int y = 0; y < TEX_SIZE; y++){
				for (int x = 0; x < TEX_SIZE; x++){
					float dx = x + 0.5f - center;
					float dy = y + 0.5f - center;
					float d = (float)Math.hypot( dx, dy );
					if (d >= inner && d <= outer){
						pixmap.drawPixel( x, y );
					}
				}
			}
			texture = new SmartTexture( pixmap );
			texture.filter( Texture.LINEAR, Texture.LINEAR );
			//注意：SmartTexture 内部持有 Pixmap 并在首次绑定时上传，不能在这里 dispose
			return texture;
		}

		/** 以 (cx,cy) 为圆心显示半径 radius 的范围圈。 */
		void setCircle( float cx, float cy, float radius, int color, float alpha ){
			float scale = Math.max( 0.02f, radius * 2f / TEX_SIZE );
			this.scale.set( scale );
			x = cx - TEX_SIZE * scale / 2f;
			y = cy - TEX_SIZE * scale / 2f;
			hardlight( color );
			alpha( alpha );
			visible = true;
		}
	}

	//******************************** 可拖动详情面板（2026-11-25） ********************************

	/**
	 * 建筑详情面板容器：全屏 blocker/scrim 固定，其余内容可随标题区拖动。
	 * <p>只用于点击建筑打开的信息面板，不影响药水/卷轴等配置面板。
	 */
	private class InfoPanel extends Group {

		private NinePatch chrome;

		/** 自动记录面板底板，作为标题区拖动的命中范围。 */
		@Override
		public synchronized Gizmo add( Gizmo g ){
			//2026-11-25 玩家口径：建筑详情不再压暗整个背景，只保留拦截点击的透明 blocker
			if (g instanceof ColorBlock){
				ColorBlock cb = (ColorBlock)g;
				if (cb.x == 0f && cb.y == 0f && cb.width() >= W && cb.height() >= H){
					return g;
				}
			}
			Gizmo result = super.add( g );
			if (chrome == null && g instanceof NinePatch){
				chrome = (NinePatch)g;
			}
			return result;
		}

		/** 屏幕坐标是否落在面板标题区（右上角拆除按钮除外）。 */
		boolean headerHit( int screenX, int screenY ){
			if (chrome == null) return false;
			PointF p = uiCamera.screenToCamera( screenX, screenY );
			return p.x >= chrome.x && p.x <= chrome.x + chrome.width()
					&& p.y >= chrome.y && p.y <= chrome.y + 28f
					&& !(p.x > chrome.x + chrome.width() - 42f && p.y < chrome.y + 20f);
		}

		/** 平移除全屏遮罩外的全部内容（按钮/文字需要走各自的布局入口）。 */
		void offsetContent( float dx, float dy ){
			if (members == null) return;
			// 面板可移开以露出地图，始终保留可抓回的标题区域。
			if (chrome != null){
				float visibleHeader = Math.min( chrome.width(), 70f );
				float minX = safe.left + visibleHeader - chrome.width();
				float maxX = W - safe.right - visibleHeader;
				float minY = safe.top;
				float maxY = H - safe.bottom - 22f;
				float newX = clamp( chrome.x + dx, minX, maxX );
				float newY = clamp( chrome.y + dy, minY, maxY );
				dx = newX - chrome.x;
				dy = newY - chrome.y;
			}
			if (Math.abs( dx ) < 0.01f && Math.abs( dy ) < 0.01f) return;
			for (Gizmo g : members){
				if (g == null || !g.exists) continue;
				if (g instanceof Component){
					Component c = (Component)g;
					//blocker / scrim 是全屏尺寸，保持固定
					if (c.width() >= W && c.height() >= H) continue;
					c.setPos( c.left() + dx, c.top() + dy );
				} else if (g instanceof Visual){
					Visual v = (Visual)g;
					//注意 ColorBlock 的 width/height 字段恒为 1，实际尺寸在 scale 里，
					//必须用 width()/height() 才能识别出全屏遮罩并保持固定
					if (v.width() >= W && v.height() >= H) continue;
					v.x += dx;
					v.y += dy;
				}
			}
		}
	}

	//******************************** 手势 ********************************

	private class Gesture implements InputProcessor {

		@Override
		public boolean touchDown( int screenX, int screenY, int pointer, int button ){
			if (refreshingRaidInbox) return true;
			//2026-11-25：建筑详情面板支持按住标题区拖动
			if (pointers.isEmpty() && infoPanel instanceof InfoPanel
					&& ((InfoPanel)infoPanel).headerHit( screenX, screenY )){
				draggingInfoPanel = (InfoPanel)infoPanel;
				infoDragPointer = pointer;
				infoDragLastX = screenX;
				infoDragLastY = screenY;
				return false;
			}
			//任何弹窗在前台都要让路：手势在 multiplexer 第 0 位，吞掉 touchDown 后
			//InputHandler 收不到事件 → PointerArea 不派发 → 弹窗里的按钮全部点不动
			if (uiOpen() || windowOpen()) return false;
			if (tutorial != null){
				PointF p = uiCamera.screenToCamera( screenX, screenY );
				if (tutorial.blocksMap( p.x, p.y )) return false;
			}
			if (topBarHit( screenX, screenY )) return false;
			if (bottomBarHit( screenX, screenY )) return false;

			//2026-11-30：电脑端右键 = 取消放置（左键建造）
			if (placementType != null && button == Input.Buttons.RIGHT){
				cancelPlacement();
				return true;
			}

			pointers.put( pointer, new PointF( screenX, screenY ) );
			//2026-11-30：放置中第二根手指按下 = 取消放置（手机快捷取消）
			if (placementType != null && pointers.size() >= 2){
				pointers.clear();
				cancelPlacement();
				return true;
			}
			if (pointers.size() == 1){
				primaryPointer = pointer;
				startX = lastX = screenX;
				startY = lastY = screenY;
				moved = false;
				pinched = false;
				pressAtMs = Game.realTime;
				boxSelecting = false;
				rightDrag = false;
				if (placementType != null){
					clickTarget = null;
					clickPlot = null;
					updatePlacementPreview( screenX, screenY );
					//2026-11-30：城墙按下即开铺，之后拖动沿轨迹连续放
					if (placementType == HomeBuilding.Type.WALL){
						wallPainting = true;
						wallPaintPlaced = false;
						wallPaintX = wallPaintY = -1;
						paintWall( screenX, screenY, true );
					}
				} else if (relocating){
					//搬迁选择阶段：建筑优先，空地再看农田
					clickTarget = null;
					clickPlot = null;
					if (relocateBuilding == null && relocatePlot == null){
						clickTarget = buildingAt( screenX, screenY );
						if (clickTarget == null) clickPlot = farmPlotAt( screenX, screenY );
					}
					if (relocateBuilding != null || relocatePlot != null){
						updateRelocatePreview( screenX, screenY );
					}
				} else if (button == Input.Buttons.RIGHT){
					//电脑端右键：按住拖拽 = 平移相机；单击 = 取消全部选中
					rightDrag = true;
					clickTarget = null;
					clickPlot = null;
					clickSoldier = null;
					clickLivestock = null;
				} else {
					//v9：命中优先级 士兵 > 牲畜 > 建筑 > 农田 > 空地
					//士兵站在建筑上时也要能点选，所以先判士兵
					HomeBuilding at = buildingAt( screenX, screenY );
					boolean blocked = at != null && at.blockaded();
					clickSoldier = blocked ? null : soldierAt( screenX, screenY );
					clickLivestock = clickSoldier == null ? livestockAtScreen( screenX, screenY ) : null;
					if (blocked) clickLivestock = null;
					clickTarget = clickSoldier == null && clickLivestock == null ? at : null;
					clickPlot = clickSoldier == null && clickLivestock == null && clickTarget == null
							? farmPlotAt( screenX, screenY ) : null;
					if (clickPlot != null) clickTarget = null;
					//2026-11-28：地面材料堆 > 资源节点（树/石堆/金矿）
					PointF wp = Camera.main.screenToCamera( screenX, screenY );
					clickChessChest = clickSoldier == null && clickLivestock == null && clickTarget == null
							? chessChestAtWorld( wp.x, wp.y ) : null;
					clickDrop = clickSoldier == null && clickLivestock == null && clickTarget == null
							&& clickChessChest == null
							? dropAtWorld( wp.x, wp.y ) : null;
					clickNode = clickSoldier == null && clickLivestock == null && clickTarget == null
							&& clickChessChest == null && clickDrop == null && clickPlot == null ? nodeAtWorld( wp.x, wp.y ) : null;
					//矿洞入口优先：楼梯地块不被士兵/资源节点抢焦点
					clickMine = mineEntranceAt( wp.x, wp.y );
					if (clickMine){
						clickSoldier = null;
						clickLivestock = null;
						clickTarget = null;
						clickPlot = null;
						clickChessChest = null;
						clickDrop = null;
						clickNode = null;
					}
				}
			} else if (pointers.size() == 2){
				pinched = true;
				clickTarget = null;
				clickPlot = null;
				clickSoldier = null;
				clickLivestock = null;
				boxSelecting = false;
				selectionBox.hide();
				pinchStartDist = pointerDistance();
				pinchStartZoom = Camera.main.zoom;
			}
			return true;
		}

		@Override
		public boolean touchDragged( int screenX, int screenY, int pointer ){
			//面板拖动优先：消耗拖拽事件，避免同时平移相机
			if (draggingInfoPanel != null && pointer == infoDragPointer){
				PointF a = uiCamera.screenToCamera( (int)infoDragLastX, (int)infoDragLastY );
				PointF b = uiCamera.screenToCamera( screenX, screenY );
				draggingInfoPanel.offsetContent( b.x - a.x, b.y - a.y );
				infoDragLastX = screenX;
				infoDragLastY = screenY;
				return true;
			}
			PointF p = pointers.get( pointer );
			if (p == null) return false;

			if (pointers.size() >= 2){
				p.set( screenX, screenY );
				float dist = pointerDistance();
				if (pinchStartDist > 0f && dist > 0f){
					PointF mid = pointerMidpoint();
					zoomAt( mid.x, mid.y, pinchStartZoom * (dist / pinchStartDist) );
				}
				pinched = true;
				clickTarget = null;
				clickPlot = null;
				clickSoldier = null;
				clickLivestock = null;
				return true;
			}
			if (placementType != null){
				p.set( screenX, screenY );
				updatePlacementPreview( screenX, screenY );
				//2026-11-30：城墙拖动连铺；电脑端鼠标已松开（窗口失焦丢事件）就收尾，避免光标移动继续铺墙
				if (placementType == HomeBuilding.Type.WALL && wallPainting){
					if (DeviceCompat.isDesktop() && !Gdx.input.isButtonPressed( Input.Buttons.LEFT )){
						finishWallPainting();
					} else {
						paintWall( screenX, screenY, false );
					}
				}
				return true;
			}
			if (relocating && (relocateBuilding != null || relocatePlot != null)){
				p.set( screenX, screenY );
				updateRelocatePreview( screenX, screenY );
				return true;
			}

			//电脑端右键拖拽：平移相机（框选只走左键）
			if (rightDrag){
				float rx = screenX - lastX;
				float ry = screenY - lastY;
				Camera.main.scroll.x -= rx / Camera.main.zoom;
				Camera.main.scroll.y -= ry / Camera.main.zoom;
				clampCamera();
				p.set( screenX, screenY );
				lastX = screenX;
				lastY = screenY;
				return true;
			}

			float dx = screenX - startX;
			float dy = screenY - startY;
			if (!moved && (Math.abs( dx ) > DRAG_THRESHOLD || Math.abs( dy ) > DRAG_THRESHOLD)){
				moved = true;
				clickTarget = null;
				clickPlot = null;
				clickSoldier = null;
				clickLivestock = null;
				clickMine = false;
				//框选判定：电脑端左键拖拽即框选；手机端长按(≥0.25s)后拖拽框选，普通拖拽平移
				if (DeviceCompat.isDesktop() || Game.realTime - pressAtMs >= BOX_LONG_PRESS_MS){
					boxSelecting = true;
					selectionBox.setScreenRect( startX, startY, screenX, screenY );
				}
			}
			if (moved){
				if (boxSelecting){
					selectionBox.setScreenRect( startX, startY, screenX, screenY );
				} else {
					float sx = screenX - lastX;
					float sy = screenY - lastY;
					Camera.main.scroll.x -= sx / Camera.main.zoom;
					Camera.main.scroll.y -= sy / Camera.main.zoom;
					clampCamera();
				}
			}
			p.set( screenX, screenY );
			lastX = screenX;
			lastY = screenY;
			return true;
		}

		@Override
		public boolean touchUp( int screenX, int screenY, int pointer, int button ){
			if (draggingInfoPanel != null && pointer == infoDragPointer){
				draggingInfoPanel = null;
				infoDragPointer = -1;
				return false;
			}
			if (!pointers.containsKey( pointer )) return false;

			pointers.remove( pointer );
			if (pointers.size() < 2){
				pinchStartDist = 0f;
			}

			if (pointer == primaryPointer){
				if (boxSelecting){
					//框选结束：世界坐标闭区间命中（中心点入框即选中）
					PointF w0 = Camera.main.screenToCamera( (int)startX, (int)startY );
					PointF w1 = Camera.main.screenToCamera( (int)screenX, (int)screenY );
					int n = unitOps.boxSelect( w0.x, w0.y, w1.x, w1.y );
					if (n > 0) toast( msg( "home_units_selected", n ) );
					selectionBox.hide();
					boxSelecting = false;
				} else if (rightDrag){
					if (!moved && !pinched){
						//电脑端右键单击：取消全部选中
						if (unitOps.selectionCount() > 0){
							unitOps.clearSelection();
							toast( msg( "home_unit_deselected" ) );
						}
					}
					rightDrag = false;
				} else if (!moved && !pinched){
					if (placementType != null){
						//2026-11-30：城墙拖动铺完后松手只收尾，不再补放一座
						if (placementType == HomeBuilding.Type.WALL && wallPainting){
							finishWallPainting();
						} else {
							tryPlace( screenX, screenY );
						}
					} else if (relocating){
						if (relocateBuilding == null && relocatePlot == null){
							if (clickTarget != null) selectRelocateBuilding( clickTarget );
							else if (clickPlot != null) selectRelocatePlot( clickPlot );
							else toast( msg( "relocate_no_building" ) );
						} else {
							tryRelocate( screenX, screenY );
						}
					} else if (handleConveyorTap( screenX, screenY )){
						// Conveyor editing and inspection use map tiles.
					} else if (clickMine){
						enterMine();
					} else if (clickSoldier != null){
						handleSoldierClick( clickSoldier );
					} else if (clickChessChest != null){
						openChessChest( clickChessChest );
					} else if (clickDrop != null){
						pickupDrop( clickDrop );
					} else if (clickNode != null){
						orderBombNode( clickNode );
					} else if (clickLivestock != null){
						orderHunt( clickLivestock );
					} else if (clickPlot != null){
						unitOps.clearSelection();
						openFarmPlot( clickPlot );
					} else if (clickTarget != null){
						if (!orderGarrison( clickTarget )){
							unitOps.clearSelection();
							if (clickTarget.blockaded()){
								if ((defense == null || !defense.active) && clickTarget == buildingAt( screenX, screenY )){
									if (Game.realTime - pressAtMs < BLOCKADE_TAP_LIMIT_MS) tapBlockade( clickTarget );
									else if (clickTarget.damaged) openRepairInfo( clickTarget );
								}
							} else openBuilding( clickTarget );
						}
					} else if (unitOps.selectionCount() > 0){
						//已选中单位时点空地 = 下达移动指令（统一控制器分发，触发行为打断）
						PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
						unitOps.issueMove( p.x, p.y );
						toast( msg( "home_unit_moved" ) );
						//手机版：单位执行移动指令后自动取消选中（电脑端保持选中）
						if (!DeviceCompat.isDesktop()){
							unitOps.clearSelection();
						}
					}
				}
				resetGesture();
			}
			return true;
		}

		@Override
		public boolean touchCancelled( int screenX, int screenY, int pointer, int button ){
			draggingInfoPanel = null;
			infoDragPointer = -1;
			finishWallPainting();
			resetGesture();
			return true;
		}

		@Override
		public boolean mouseMoved( int screenX, int screenY ){
			if (placementType != null){
				updatePlacementPreview( screenX, screenY );
				return true;
			}
			if (relocating && (relocateBuilding != null || relocatePlot != null)){
				updateRelocatePreview( screenX, screenY );
				return true;
			}
			return false;
		}

		@Override
		public boolean scrolled( float amountX, float amountY ){
			if (uiOpen()) return false;
			PointF hover = PointerEvent.currentHoverPos();
			float factor = amountY > 0 ? 0.9f : 1.1f;
			zoomAt( hover.x, hover.y, Camera.main.zoom * factor );
			return true;
		}

		@Override
		public boolean keyDown( int keycode ){ return false; }

		@Override
		public boolean keyUp( int keycode ){ return false; }

		@Override
		public boolean keyTyped( char character ){ return false; }

		private void resetGesture(){
			pointers.clear();
			primaryPointer = -1;
			clickTarget = null;
			clickPlot = null;
			clickSoldier = null;
			clickLivestock = null;
			clickNode = null;
			clickChessChest = null;
			clickDrop = null;
			clickMine = false;
			moved = false;
			pinched = false;
			pinchStartDist = 0f;
			boxSelecting = false;
			rightDrag = false;
			selectionBox.hide();
		}

		private float pointerDistance(){
			if (pointers.size() < 2) return 0f;
			PointF a = null, b = null;
			for (PointF p : pointers.values()){
				if (a == null) a = p;
				else { b = p; break; }
			}
			if (a == null || b == null) return 0f;
			float dx = a.x - b.x, dy = a.y - b.y;
			return (float)Math.sqrt( dx * dx + dy * dy );
		}

		private PointF pointerMidpoint(){
			PointF a = null, b = null;
			for (PointF p : pointers.values()){
				if (a == null) a = p;
				else { b = p; break; }
			}
			if (a == null || b == null) return new PointF( W / 2f, H / 2f );
			return new PointF( (a.x + b.x) / 2f, (a.y + b.y) / 2f );
		}
	}

	//******************************** 建筑视图 ********************************

	private class PlacementPreview extends Group {

		private final ArrayList<ColorBlock> cells = new ArrayList<>();
		private final ArrayList<ColorBlock> edges = new ArrayList<>();
		private final RenderedTextBlock label;

		PlacementPreview(){
			camera = Camera.main;
			label = renderTextBlock( 7 );
			add( label );
		}

		void refresh( HomeData.PlacementResult result ){
			clearBlocks();
			//建造与搬迁共用预览；两者都没激活时不应绘制
			if (result == null || (placementType == null && relocateBuilding == null)) return;
			int fill = result.valid ? 0x6636D66F : 0x66E04444;
			int edge = result.valid ? 0xFF6CFF9A : 0xFFFF6B6B;
			float x = result.x * TILE;
			float y = result.y * TILE;
			float w = result.w * TILE;
			float h = result.h * TILE;
			for (int gy = 0; gy < result.h; gy++){
				for (int gx = 0; gx < result.w; gx++){
					ColorBlock cell = new ColorBlock( TILE - 1, TILE - 1, fill );
					cell.x = x + gx * TILE;
					cell.y = y + gy * TILE;
					cells.add( cell );
					addToBack( cell );
				}
			}
			ColorBlock top = new ColorBlock( w, 2, edge );
			ColorBlock bottom = new ColorBlock( w, 2, edge );
			ColorBlock left = new ColorBlock( 2, h, edge );
			ColorBlock right = new ColorBlock( 2, h, edge );
			top.x = left.x = x; top.y = y; bottom.x = x; bottom.y = y + h - 2;
			right.x = x + w - 2; right.y = y; left.y = y;
			edges.add( top ); edges.add( bottom ); edges.add( left ); edges.add( right );
			for (ColorBlock block : edges) addToBack( block );

			String status;
			if (result.reason == HomeData.PlacementReason.OK) status = msg( "placement_ok" );
			else if (result.reason == HomeData.PlacementReason.OUT_OF_BOUNDS) status = msg( "placement_bounds" );
			else if (result.reason == HomeData.PlacementReason.OCCUPIED) status = msg( "placement_occupied" );
			else if (result.reason == HomeData.PlacementReason.LIMIT_REACHED) status = msg( "placement_limit" );
			else if (result.reason == HomeData.PlacementReason.TALL_GRASS) status = msg( "placement_tall_grass" );
			else if (result.reason == HomeData.PlacementReason.WATER) status = msg( "placement_water" );
			else status = msg( "placement_no_res" );
			label.text( buildingName( result.type ) + " " + result.w + "x" + result.h + " " + status );
			label.hardlight( edge );
			label.setPos( Math.round( x + (w - label.width()) / 2f ), Math.round( y - 12f ) );
			visible = true;
		}

		private void clearBlocks(){
			for (ColorBlock block : cells){ block.killAndErase(); block.destroy(); }
			for (ColorBlock block : edges){ block.killAndErase(); block.destroy(); }
			cells.clear();
			edges.clear();
			label.text( "" );
		}

		@Override
		public void destroy(){
			clearBlocks();
			super.destroy();
		}
	}

	//******************************** 施工动画（2026-12-02） ********************************

	private class ConstructionFx extends Group {
		private final HomeConstruction project;
		private final long repairEnds;
		private final long repairDuration;
		private final Image hammer;
		private final ColorBlock bar;
		private final RenderedTextBlock time;
		private final float barX, width;
		private long lastSecond = -1;
		private float elapsed;

		ConstructionFx( HomeConstruction project, HomeBuilding repair, String kind, float x, float y, float w, float h ){
			this.project = project;
			repairEnds = repair == null ? 0L : repair.repairEndAt;
			repairDuration = repair == null ? 0L : HomeData.repairDurationMs( repair );
			hammer = new Image( "environment/home_work_" + kind + ".png" );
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
			bar = new ColorBlock( 0, 3, 0xFFE7B15A );
			bar.x = barX;
			bar.y = barY;
			add( bar );
			// 直接 new RenderedTextBlock 时内部 zoom 默认为 0，需显式设回 1，否则剩余时间不显示。
			time = new RenderedTextBlock( "", 6 );
			time.zoom( 1f );
			time.hardlight( 0xFFE6A8 );
			add( time );
			update();
		}

		@Override
		public void update(){
			super.update();
			elapsed = (elapsed + Game.elapsed) % 1f;
			int frame = (int)(elapsed * 12f);
			int fx = frame % 3 * 54, fy = frame / 3 * 34;
			hammer.frame( hammer.texture.uvRect( fx, fy, fx + 54, fy + 34 ) );
			long now = System.currentTimeMillis();
			long remaining = project != null ? project.remainingMs( now ) : Math.max( 0L, repairEnds - now );
			float progress = project != null ? project.progress( now )
					: Math.max( 0f, 1f - remaining / (float)repairDuration );
			bar.size( width * progress, 3f );
			long seconds = (remaining + 999L) / 1000L;
			if (seconds != lastSecond){
				lastSecond = seconds;
				time.text( durationText( remaining ) );
				time.setPos( Math.round( barX + (width - time.width()) / 2f ), bar.y - 8f );
			}
		}
	}

	//******************************** 农田视图 ********************************

	private class FarmPlotView extends Group {

		private final HomeFarmPlot plot;
		private final Image[] cells = new Image[HomeFarmPlot.SIZE * HomeFarmPlot.SIZE];
		private final ColorBlock plusH, plusV;
		private int shownStage = -1;
		private boolean shownPlanted = false;

		FarmPlotView( HomeFarmPlot plot ){
			this.plot = plot;
			float x = plot.x * TILE;
			float y = plot.y * TILE;
			float size = HomeFarmPlot.SIZE * TILE;

			ColorBlock soil = new ColorBlock( size, size, 0xFF332014 );
			soil.x = x; soil.y = y;
			add( soil );

			//垄沟：每 8px 一道，空地和作物透明边缘下都能看出翻耕质感
			for (int i = 1; i < HomeFarmPlot.SIZE * 2; i++){
				ColorBlock furrow = new ColorBlock( size, 1, 0xFF241509 );
				furrow.x = x;
				furrow.y = y + i * 8 - 1;
				add( furrow );
			}
			drawOutline( this, x, y, size, size, 0xFF6B4A2E, 1f );

			for (int gy = 0; gy < HomeFarmPlot.SIZE; gy++){
				for (int gx = 0; gx < HomeFarmPlot.SIZE; gx++){
					Image img = new Image( HomeCropArt.WHEAT );
					img.x = x + gx * TILE;
					img.y = y + gy * TILE;
					img.visible = false;
					cells[gy * HomeFarmPlot.SIZE + gx] = img;
					add( img );
				}
			}

			//空地中心的金色十字，提示这里可以点击种植
			plusH = new ColorBlock( 8, 2, 0x99FFD24A );
			plusH.x = x + size / 2f - 4f;
			plusH.y = y + size / 2f - 1f;
			add( plusH );
			plusV = new ColorBlock( 2, 8, 0x99FFD24A );
			plusV.x = x + size / 2f - 1f;
			plusV.y = y + size / 2f - 4f;
			add( plusV );

			refresh();

			//2026-12-02：开垦施工动画
			if (plot.construction != null){
				ColorBlock shade = new ColorBlock( size, size, 0x66000000 );
				shade.x = x; shade.y = y;
				add( shade );
				add( new ConstructionFx( plot.construction, null, "build", x, y, size, size ) );
			}
		}

		@Override
		public void update(){
			super.update();
			refresh();
		}

		/** 只有空地/阶段变化时才重设贴图，避免每帧刷新纹理。 */
		private void refresh(){
			long now = System.currentTimeMillis();
			boolean planted = plot.planted();
			int stage = planted ? plot.stage( now ) : 0;
			if (planted == shownPlanted && stage == shownStage) return;
			shownPlanted = planted;
			shownStage = stage;

			plusH.visible = plusV.visible = !planted;
			for (Image cell : cells){
				if (!planted){
					cell.visible = false;
				} else {
					cell.texture( HomeCropArt.texture( plot.crop ) );
					cell.frame( HomeCropArt.film( plot.crop ).get( Math.max( 0, stage - 1 ) ) );
					cell.visible = true;
				}
			}
		}
	}

	private class HomeBuildingView extends Group {

		private final ColorBlock[] edges = new ColorBlock[4];
		final HomeBuilding building;
		private Image art;
		private Group blockadeBadge;
		private RenderedTextBlock blockadeProgress;
		final TowerVisual towerVisual;
		/** 受击白闪剩余时间（秒）；>0 时贴图覆盖白光，归零后恢复（2026-11-25）。 */
		private float flashT = 0f;

		HomeBuildingView( HomeBuilding hb ){
			building = hb;
			float x = hb.worldX(), y = hb.worldY(), w = hb.worldW(), h = hb.worldH();

			if (hb.type == HomeBuilding.Type.CAMP || hb.type == HomeBuilding.Type.POTION_ROOM
					|| hb.type == HomeBuilding.Type.LIBRARY
					|| hb.type == HomeBuilding.Type.UNIVERSITY){
				art = new Image( HomeBuildingArt.texture( hb.type ) );
				if (hb.type == HomeBuilding.Type.CAMP){
					art.frame( HomeBuildingArt.frameFilm( hb.type ).get(
							HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				}
				art.x = x; art.y = y;
				if (art.width != w || art.height != h){
					art.scale.set( w / art.width, h / art.height );
				}
				add( art );
				towerVisual = null;
			} else if (hb.type == HomeBuilding.Type.TOWER){
				art = new Image( HomeBuildingArt.TOWER_BODY );
				art.frame( HomeBuildingArt.towerBodyFilm().get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				art.x = x;
				// 塔身 40px 高，建筑占格 32px，向上多出 8px 做立体感，底部与建筑格对齐
				art.y = y + h - HomeBuildingArt.TOWER_BODY_H;
				add( art );
				towerVisual = new TowerVisual( hb );
			} else if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER || hb.type == HomeBuilding.Type.SPEAR_TOWER){
				art = new Image( HomeBuildingArt.texture( hb.type ) );
				// 参考工程原图为 480×460 / 200×300，家园里缩到 56px 高显示，线性过滤避免像素噪点
				art.texture.filter( Texture.LINEAR, Texture.LINEAR );
				art.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.referenceTowerScale( hb.type );
				art.scale.set( scale );
				art.x = hb.centerWorldX() - art.width * scale / 2f;
				art.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				add( art );
				towerVisual = new TowerVisual( hb );
			} else if (hb.type == HomeBuilding.Type.BARRACKS){
				//v9：兵营改用精灵保卫战兵营塔身（111×89），按 48px 显示高度缩放并居中
				art = new Image( HomeBuildingArt.texture( hb.type ) );
				art.texture.filter( Texture.LINEAR, Texture.LINEAR );
				art.frame( HomeBuildingArt.frameFilm( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.BARRACKS_DISPLAY_H / HomeBuildingArt.BARRACKS_FRAME_H;
				art.scale.set( scale );
				art.x = hb.centerWorldX() - art.width * scale / 2f;
				art.y = y + h - HomeBuildingArt.BARRACKS_DISPLAY_H;
				add( art );
				towerVisual = null;
			} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
				//2026-11-25：弓箭塔复用精灵保卫战塔身（109×78/帧），按 56px 高显示，塔体中心对齐建筑中心
				art = new Image( HomeBuildingArt.texture( hb.type ) );
				art.texture.filter( Texture.LINEAR, Texture.LINEAR );
				art.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float aScale = HomeBuildingArt.referenceTowerScale( hb.type );
				art.scale.set( aScale );
				art.x = hb.centerWorldX()
						- HomeBuildingArt.ARCHER_TOWER_FRAME_W * aScale * HomeBuildingArt.ARCHER_TOWER_BODY_CX;
				art.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				add( art );
				towerVisual = new TowerVisual( hb );
			} else if (hb.type == HomeBuilding.Type.CANNON_TOWER){
				//2026-11-30：炮塔复用精灵保卫战普通炮塔塔身，按 56px 高显示，底部对齐建筑格
				art = new Image( HomeBuildingArt.CANNON_TOWER );
				art.texture.filter( Texture.LINEAR, Texture.LINEAR );
				art.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float cScale = HomeBuildingArt.referenceTowerScale( hb.type );
				art.scale.set( cScale );
				art.x = hb.centerWorldX() - HomeBuildingArt.CANNON_FRAME_W * cScale / 2f;
				art.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				add( art );
				towerVisual = new TowerVisual( hb );
			} else if (hb.type == HomeBuilding.Type.WALL){
				art = new Image( HomeBuildingArt.WALL );
				HomeBuildingArt.fitWall( art, hb, 0 );
				add( art );
				towerVisual = null;
			} else if (HomeBuildingArt.texture( hb.type ) != null){
				art = new Image( HomeBuildingArt.texture( hb.type ) );
				art.frame( HomeBuildingArt.frameFilm( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				if (HomeBuildingArt.highResolution( hb.type )){
					HomeBuildingArt.fitFootprint( art, hb );
				} else if (hb.type == HomeBuilding.Type.MILL){
					art.texture.filter( Texture.NEAREST, Texture.NEAREST );
					art.x = hb.centerWorldX() - art.width / 2f;
					art.y = y + h - art.height;
				} else if (hb.type == HomeBuilding.Type.ALCHEMY){
					//2026-12-02：占地缩为 1×1，贴图保持 32×32；水平居中、底边贴格底，向上溢出
					art.x = hb.centerWorldX() - art.width / 2f;
					art.y = y + h - art.height;
				} else {
					art.x = x;
					art.y = y;
				}
				add( art );
				towerVisual = null;
			} else {
				ColorBlock shadow = new ColorBlock( w, 4, 0x55000000 );
				shadow.x = x + 2; shadow.y = y + h - 2;
				add( shadow );

				ColorBlock bg = new ColorBlock( w, h, 0xCC1A1208 );
				bg.x = x; bg.y = y;
				add( bg );

				edges[0] = edge( x, y, w, 1 );
				edges[1] = edge( x, y + h - 1, w, 1 );
				edges[2] = edge( x, y, 1, h );
				edges[3] = edge( x + w - 1, y, 1, h );
				for (ColorBlock e : edges) add( e );
				towerVisual = null;
			}

			//v7/2026-12-10：损坏状态表现——整栋贴图压暗（覆盖高塔上溢部分）+ 底座红框 + 裂纹标识
			if (hb.damaged){
				if (art != null){
					art.brightness( 0.55f );
				} else {
					ColorBlock shade = new ColorBlock( w, h, 0x99000000 );
					shade.x = x; shade.y = y;
					add( shade );
				}

				float vx = art != null ? art.x : x;
				float vy = art != null ? art.y : y;
				float vw = art != null ? art.width() : w;
				float vh = art != null ? art.height() : h;
				float sx = Math.max( 3f, Math.min( w, vw ) * 0.28f );
				float cy = vy + vh * 0.55f;
				ColorBlock crackA = new ColorBlock( sx, 2, 0xFFE05252 );
				crackA.x = vx + vw / 2f - sx / 2f;
				crackA.y = cy - 4f;
				add( crackA );
				ColorBlock crackB = new ColorBlock( sx, 2, 0xFFE05252 );
				crackB.x = vx + vw / 2f - sx / 2f;
				crackB.y = cy + 2f;
				add( crackB );

				ColorBlock border = new ColorBlock( w, 1, 0xFFE05252 );
				border.x = x; border.y = y;
				add( border );
				ColorBlock border2 = new ColorBlock( w, 1, 0xFFE05252 );
				border2.x = x; border2.y = y + h - 1;
				add( border2 );
			}

			//2026-12-02：施工动画（新建半透明，升级保留原等级外观）
			if (hb.construction != null){
				if (hb.underConstruction() && art != null) art.alpha( 0.55f );
				add( new ConstructionFx( hb.construction, null, hb.underConstruction() ? "build" : "upgrade", x, y, w, h ) );
			} else if (hb.damaged && hb.repairEndAt > 0L){
				add( new ConstructionFx( null, hb, "repair", x, y, w, h ) );
			}
			if (hb.blockaded()){
				blockadeBadge = new Group();
				add( blockadeBadge );
				float cx = hb.centerWorldX(), top = hb.centerWorldY() - 15;
				ColorBlock back = new ColorBlock( 26, 30, 0xED300E0E );
				back.x = cx - 13;
				back.y = top;
				blockadeBadge.add( back );
				for (int tilt : new int[]{ -45, 45 }){
					ColorBlock stroke = new ColorBlock( 17, 3, 0xFFFF5656 );
					stroke.origin.set( 0.5f, 0.5f );
					stroke.angle = tilt;
					stroke.x = cx - stroke.origin.x;
					stroke.y = top + 8 - stroke.origin.y;
					blockadeBadge.add( stroke );
				}
				blockadeProgress = renderTextBlock( "", 8 );
				blockadeBadge.add( blockadeProgress );
				updateBlockadeBadge();
			}
		}

		void refreshWall(){
			HomeBuildingArt.fitWall( art, building, wallConnections( building ) );
		}

		void updateBlockadeBadge(){
			if (blockadeBadge == null) return;
			blockadeBadge.visible = building.blockaded();
			if (building.blockaded()){
				blockadeProgress.text( building.blockadeProgress() + "/" + HomeBuilding.BLOCKADE_TAPS );
				blockadeProgress.setPos( building.centerWorldX() - blockadeProgress.width() / 2,
						building.centerWorldY() + 3 );
			}
		}

		/** 受击白闪：贴图叠 85% 白色，约 0.09 秒后恢复（程序生成，不占贴图帧）。 */
		void flashHit(){
			if (art == null) return;
			flashT = 0.09f;
			art.tint( 0xFFFFFF, 0.85f );
		}

		/** 由 HomeScene.update 每帧推进白闪计时。 */
		void updateFlash( float dt ){
			if (flashT <= 0f) return;
			flashT -= dt;
			if (flashT <= 0f && art != null){
				art.resetColor();
			}
		}

		private ColorBlock edge( float x, float y, float w, float h ){
			ColorBlock e = new ColorBlock( w, h, PANEL_EDGE );
			e.x = x; e.y = y;
			return e;
		}

		/**
		 * 防御塔的可动部件。
		 * <p>
		 * 基础防御塔 = 塔身（静态贴图）+ 炮台（独立 Image，按目标绕自身中心旋转）；
		 * 破损水晶塔 = 塔身静态 + 蓄力光点 + 激光束；
		 * 投矛塔 = 塔身静态 + 独立投手层（4 帧投掷动画）。
		 */
		private class TowerVisual {

			final HomeBuilding hb;
			Image turret;
			Image thrower;
			Image charge;
			Image beam;

			float angle = -90f;
			float recoil = 0f;
			float mountX, mountY;

			float artX, artY, artW, artH, artScale;
			float tipX, tipY, baseY;

			boolean throwing;
			float throwT;
			boolean throwRight = true;
			float handX, handY;

			/** 弓箭塔：塔顶弓箭手（L1 一个，L2 起两个独立攻击）。 */
			Image[] archers;
			float[] archerShotT;
			float archerAnimT;
			final float[] archerX = new float[2];
			final float[] archerY = new float[2];

			/** 炮塔：35 帧开火动画。 */
			boolean cannonAttacking;
			float cannonAnimT;

			TowerVisual( HomeBuilding hb ){
				this.hb = hb;
				mountX = hb.centerWorldX();
				mountY = hb.worldY() + 2f;

				if (hb.type == HomeBuilding.Type.TOWER){
					turret = new Image( HomeBuildingArt.TOWER_TURRET );
					turret.origin.set( HomeBuildingArt.TOWER_TURRET_SIZE / 2f,
							HomeBuildingArt.TOWER_TURRET_SIZE / 2f );
					add( turret );
					layoutTurret();
				} else if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER){
					layoutReferenceArt();
					charge = new Image( "sprites/elfdefense/proj_ice.png" );
					charge.visible = false;
					add( charge );
					beam = new Image( "sprites/elfdefense/laser.png" );
					beam.origin.set( 0f, 16f );
					beam.visible = false;
					add( beam );
					layoutCrystal();
				} else if (hb.type == HomeBuilding.Type.SPEAR_TOWER){
					layoutReferenceArt();
					thrower = new Image( HomeBuildingArt.SPEAR_UNIT );
					thrower.texture.filter( Texture.LINEAR, Texture.LINEAR );
					thrower.frame( HomeBuildingArt.spearUnitFilm().get(
							HomeBuildingArt.levelFrame( hb.type, hb.level )
									* HomeBuildingArt.SPEAR_UNIT_FRAMES ) );
					add( thrower );
					layoutSpear();
				} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
					layoutReferenceArt();
					// 塔体在帧内的中心并非帧中心，按实测比例修正，保证塔体对准建筑中心
					artX = hb.centerWorldX()
							- HomeBuildingArt.ARCHER_TOWER_FRAME_W * artScale * HomeBuildingArt.ARCHER_TOWER_BODY_CX;
					setupArchers();
				} else if (hb.type == HomeBuilding.Type.CANNON_TOWER){
					layoutReferenceArt();
				}
			}

			//*************************** 弓箭塔 ***************************

			/** 建立塔顶弓箭手（固定 2 个 Image，按等级决定显示 1 或 2 个）。 */
			private void setupArchers(){
				HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
				archers = new Image[2];
				archerShotT = new float[2];
				for (int i = 0; i < 2; i++){
					Image a = new Image( ua.texture );
					a.frame( ua.film().get( ua.idle[0] ) );
					a.scale.set( ua.scale );
					add( a );
					archers[i] = a;
				}
				layoutArchers();
			}

			/** 弓箭手站位：L1 居中 1 个，L2 起左右各 1 个（脚底贴塔顶平台）。 */
			private void layoutArchers(){
				if (archers == null) return;
				HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
				float feetY = artY + 22f * artScale;
				for (int i = 0; i < archers.length; i++){
					Image a = archers[i];
					a.visible = i < hb.archerCount();
					if (!a.visible) continue;
					a.y = feetY - ua.frameH * ua.scale;
					layoutArcherX( i );
				}
			}

			/** 按当前朝向重新计算单个弓箭手的水平位置（翻转后帧内角色镜像，锚点要取反）。 */
			private void layoutArcherX( int i ){
				if (archers == null || i < 0 || i >= archers.length) return;
				Image a = archers[i];
				HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
				int n = hb.archerCount();
				float centerX = hb.centerWorldX();
				float off = 9f;
				float sx = n <= 1 ? centerX : (i == 0 ? centerX - off : centerX + off);
				float anchor = a.flipHorizontal ? ua.frameW - ua.anchorX : ua.anchorX;
				a.x = sx - anchor * ua.scale;
				archerX[i] = sx;
				archerY[i] = artY + 22f * artScale - 10f;
			}

			float archerX( int i ){
				return i >= 0 && i < archerX.length ? archerX[i] : hb.centerWorldX();
			}

			float archerY( int i ){
				return i >= 0 && i < archerY.length ? archerY[i] : hb.centerWorldY();
			}

			/** 弓箭手朝向目标。 */
			void faceArcher( int i, float tx ){
				if (archers == null || i < 0 || i >= archers.length) return;
				boolean left = tx < archerX[i];
				boolean flip = HomeUnitArt.ELF_ARCHER.facesLeft != left;
				if (archers[i].flipHorizontal != flip){
					archers[i].flipHorizontal = flip;
					layoutArcherX( i );
				}
			}

			/** 播放一次拉弓射击动画。 */
			void shootArcher( int i ){
				if (archers == null || i < 0 || i >= archers.length) return;
				archerShotT[i] = HomeUnitArt.ELF_ARCHER.attackDuration();
			}

			private void updateArchers( float dt ){
				if (archers == null) return;
				HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
				archerAnimT += dt;
				for (int i = 0; i < archers.length; i++){
					Image a = archers[i];
					if (!a.visible) continue;
					if (archerShotT[i] > 0f){
						archerShotT[i] = Math.max( 0f, archerShotT[i] - dt );
						float elapsed = ua.attackDuration() - archerShotT[i];
						int step = Math.min( ua.attack.length - 1, (int)(elapsed * ua.attackFps) );
						a.frame( ua.film().get( ua.attack[step] ) );
					} else {
						int step = ((int)(archerAnimT * ua.idleFps + i * 1.7f)) % ua.idle.length;
						a.frame( ua.film().get( ua.idle[step] ) );
					}
				}
			}

			/** 参考工程塔身按固定高度缩放，底部对齐建筑格底边，水平居中。 */
			private void layoutReferenceArt(){
				artH = HomeBuildingArt.TOWER_DISPLAY_H;
				artW = artH * HomeBuildingArt.frameWidth( hb.type ) / HomeBuildingArt.frameHeight( hb.type );
				artX = hb.centerWorldX() - artW / 2f;
				artY = hb.worldY() + hb.worldH() - artH;
				artScale = artH / HomeBuildingArt.frameHeight( hb.type );
			}

			private void layoutCrystal(){
				int idx = Math.min( Math.max( 1, hb.level ), 3 ) - 1;
				tipX = artX + artW * HomeBuildingArt.CRYSTAL_TIP_FX[idx];
				tipY = artY + artH * HomeBuildingArt.CRYSTAL_TIP_FY[idx];
				baseY = artY + artH * HomeBuildingArt.CRYSTAL_BASE_FY[idx];
			}

			private void layoutTurret(){
				if (turret == null) return;
				float rad = (float)Math.toRadians( angle );
				turret.angle = angle;
				turret.x = mountX - HomeBuildingArt.TOWER_TURRET_SIZE / 2f - (float)Math.cos( rad ) * recoil;
				turret.y = mountY - HomeBuildingArt.TOWER_TURRET_SIZE / 2f - (float)Math.sin( rad ) * recoil;
			}

			private void layoutSpear(){
				if (thrower == null) return;
				int idx = Math.min( Math.max( 1, hb.level ), 3 ) - 1;
				int[][] at = {{100, 67}, {99, 56}, {98, 142}};
				float feetX = artX + at[idx][0] * artScale;
				float feetY = artY + at[idx][1] * artScale;
				// 参考工程里投手帧缩放 = 塔身缩放 × 2.56，保证站在塔顶的比例一致
				float usc = artScale * 2.56f;
				float anchorX = throwRight ? 27.5f : 85f - 27.5f;
				thrower.scale.set( usc );
				thrower.flipHorizontal = !throwRight;
				thrower.frame( HomeBuildingArt.spearUnitFilm().get(
						idx * HomeBuildingArt.SPEAR_UNIT_FRAMES ) );
				thrower.x = feetX - anchorX * usc;
				thrower.y = feetY - 52.5f * usc;
				float handOffset = (throwRight ? 41.35f - 27.5f : -(41.35f - 27.5f)) * usc;
				handX = feetX + handOffset;
				handY = feetY - (52.5f - 32.96f) * usc;
			}

			/** 炮台平滑转向：最多 420°/秒，避免瞬间甩头。 */
			void aimAt( float tx, float ty, float dt ){
				if (turret == null) return;
				float desired = (float)Math.toDegrees( Math.atan2( ty - mountY, tx - mountX ) );
				float delta = normalAngle( desired - angle );
				float maxStep = 420f * dt;
				angle = normalAngle( angle + clamp( delta, -maxStep, maxStep ) );
				layoutTurret();
			}

			float aimError( float tx, float ty ){
				float desired = (float)Math.toDegrees( Math.atan2( ty - mountY, tx - mountX ) );
				return Math.abs( normalAngle( desired - angle ) );
			}

			float muzzleX(){
				return mountX + (float)Math.cos( Math.toRadians( angle ) ) * (10f - recoil);
			}

			float muzzleY(){
				return mountY + (float)Math.sin( Math.toRadians( angle ) ) * (10f - recoil);
			}

			void kick(){
				recoil = 3f;
			}

			float crystalTipX(){ return tipX; }
			float crystalTipY(){ return tipY; }
			float crystalBaseY(){ return baseY; }

			/** 蓄力光点：沿水晶中轴从底部升到尖端；progress < 0 关闭。 */
			void setCharge( float progress ){
				if (charge == null) return;
				if (progress < 0f){
					charge.visible = false;
					return;
				}
				float p = clamp( progress, 0f, 1f );
				charge.visible = true;
				charge.scale.set( 0.8f + p * 0.6f );
				charge.x = tipX - charge.width() / 2f;
				charge.y = (baseY + (tipY - baseY) * p) - charge.height() / 2f;
				charge.alpha( 0.55f + 0.45f * p );
				charge.hardlight( 0xFF7CFFE8 );
			}

			void setBeam( float tx, float ty, boolean on ){
				if (beam == null) return;
				beam.visible = on;
				if (!on) return;
				float dx = tx - tipX, dy = ty - tipY;
				float len = Math.max( 1f, (float)Math.hypot( dx, dy ) );
				float sy = 0.65f;
				beam.scale.set( len / 128f, sy );
				// noosa 的旋转支点 = x + origin × scale；要让光束左端中心落在水晶尖端，
				// 必须按缩放后的 origin 反推位置，否则会整体上移/下移。
				beam.x = tipX - beam.origin.x * beam.scale.x;
				beam.y = tipY - beam.origin.y * sy;
				beam.angle = (float)Math.toDegrees( Math.atan2( dy, dx ) );
				beam.alpha( 0.9f );
			}

			/** 投矛塔：开始一次 4 帧投掷动画（12fps，参考工程 SPEAR_THROW_FPS）。 */
			void startThrow( boolean right ){
				if (thrower == null) return;
				throwRight = right;
				throwing = true;
				throwT = 0f;
				layoutSpear();
			}

			/** 炮塔：开始一次 35 帧开火动画（25fps，照搬精灵保卫战普通炮塔）。 */
			void startCannonAttack(){
				if (hb.type != HomeBuilding.Type.CANNON_TOWER) return;
				cannonAttacking = true;
				cannonAnimT = 0f;
			}

			/** 炮塔开火动画推进；播完回到当前外观档的待机帧。 */
			private void updateCannon( float dt ){
				if (!cannonAttacking || art == null) return;
				cannonAnimT += dt;
				int offset = HomeBuildingArt.cannonTierIndex( hb.level )
						* HomeBuildingArt.CANNON_FRAMES_PER_LEVEL;
				int f = (int)(cannonAnimT * HomeBuildingArt.CANNON_ATTACK_FPS);
				if (f < HomeBuildingArt.CANNON_ATTACK_FRAMES){
					art.frame( HomeBuildingArt.film( hb.type ).get(
							offset + 1 + f ) );
				} else {
					cannonAttacking = false;
					art.frame( HomeBuildingArt.film( hb.type ).get( offset ) );
				}
			}

			/** 炮口世界坐标（帧内炮口像素 × 当前缩放）。 */
			float cannonMuzzleX(){
				if (art == null) return hb.centerWorldX();
				float[] m = HomeBuildingArt.cannonMuzzle( hb.level );
				return art.x + m[0] * art.scale.x;
			}

			float cannonMuzzleY(){
				if (art == null) return hb.worldY() + 2f;
				float[] m = HomeBuildingArt.cannonMuzzle( hb.level );
				return art.y + m[1] * art.scale.y;
			}

			/** 战斗开始/结束时复位可动部件，避免残留半截投掷帧或激光。 */
			void resetVisual(){
				throwing = false;
				throwT = 0f;
				cannonAttacking = false;
				cannonAnimT = 0f;
				if (hb.type == HomeBuilding.Type.CANNON_TOWER && art != null){
					art.frame( HomeBuildingArt.film( hb.type ).get(
							HomeBuildingArt.cannonTierIndex( hb.level )
									* HomeBuildingArt.CANNON_FRAMES_PER_LEVEL ) );
				}
				if (thrower != null){
					int idx = Math.min( Math.max( 1, hb.level ), 3 ) - 1;
					thrower.frame( HomeBuildingArt.spearUnitFilm().get(
							idx * HomeBuildingArt.SPEAR_UNIT_FRAMES ) );
				}
				if (archers != null){
					for (int i = 0; i < archers.length; i++){
						archerShotT[i] = 0f;
						if (archers[i].visible){
							archers[i].frame( HomeUnitArt.ELF_ARCHER.film().get( HomeUnitArt.ELF_ARCHER.idle[0] ) );
						}
					}
				}
				setCharge( -1f );
				setBeam( 0f, 0f, false );
			}

			void update( float dt ){
				if (recoil > 0f){
					recoil = Math.max( 0f, recoil - dt * 36f );
					layoutTurret();
				}
				if (throwing && thrower != null){
					throwT += dt;
					int step = (int)(throwT * 12f);
					if (step >= HomeBuildingArt.SPEAR_UNIT_FRAMES){
						throwing = false;
						step = 0;
					}
					int idx = Math.min( Math.max( 1, hb.level ), 3 ) - 1;
					thrower.frame( HomeBuildingArt.spearUnitFilm().get(
							idx * HomeBuildingArt.SPEAR_UNIT_FRAMES + step ) );
				}
				updateArchers( dt );
				updateCannon( dt );
			}
		}
	}

	//******************************** 通用按钮 ********************************

	private class IconButton extends Button {

		private NinePatch bg;
		private final Image icon;
		private final Runnable action;

		IconButton( Image icon, Chrome.Type type, Runnable action ){
			this.icon = icon;
			this.action = action;
			bg = Chrome.get( type );
			addToBack( bg );
			add( icon );
		}

		@Override
		protected void layout(){
			super.layout();
			bg.size( width(), height() );
			bg.x = x; bg.y = y;
			icon.x = Math.round( x + (width() - icon.width) / 2f );
			icon.y = Math.round( y + (height() - icon.height) / 2f );
		}

		@Override
		protected void onPointerDown(){
			bg.brightness( 1.2f );
		}

		@Override
		protected void onPointerUp(){
			bg.resetColor();
		}

		@Override
		protected void onClick(){
			if (action != null) action.run();
		}
	}

	private class TextButton extends Button {

		private NinePatch bg;
		private final RenderedTextBlock label;
		private Runnable action;

		TextButton( String text, Chrome.Type type, int textColor, Runnable action ){
			this.action = action;

			bg = Chrome.get( type );
			addToBack( bg );

			label = renderTextBlock( 8 );
			label.text( text );
			label.hardlight( textColor );
			add( label );
		}

		void setText( String text ){
			label.text( text );
			layout();
		}

		void setTextColor( int color ){
			label.hardlight( color );
		}

		void setChrome( Chrome.Type type ){
			if (bg != null) erase( bg );
			bg = Chrome.get( type );
			addToBack( bg );
			layout();
		}

		void setSelected( boolean selected ){
			setChrome( selected ? Chrome.Type.TAB_SELECTED : Chrome.Type.TAB_UNSELECTED );
			label.hardlight( selected ? GOLD : TEXT );
		}

		@Override
		protected void layout(){
			super.layout();
			bg.size( width(), height() );
			bg.x = x; bg.y = y;
			float maxW = Math.max( 1f, width() - 6f );
			float maxH = Math.max( 1f, height() - 4f );
			label.maxWidth( Integer.MAX_VALUE );
			if (label.width() > maxW * 1.45f && height() >= 20f){
				label.maxWidth( (int)maxW );
			}
			CampPalette.center( label, x + width() / 2f, y + height() / 2f, maxW, maxH );
		}

		@Override
		protected void onPointerDown(){
			bg.brightness( 1.2f );
		}

		@Override
		protected void onPointerUp(){
			bg.resetColor();
		}

		@Override
		protected void onClick(){
			if (action != null) action.run();
		}
	}

	/** 兵营训练卡，图标、数量和食物消耗分层显示，窄屏时不会把信息挤进一行按钮文字。
	 *  2026-12-10：窄卡（手机竖屏 3 列）统一紧凑布局 + 超窄卡降为 5 号字，修复逐字竖排乱码。 */
	private class UnitTrainButton extends Button {

		private final NinePatch bg;
		private final Image icon;
		private final RenderedTextBlock name;
		private final RenderedTextBlock detail;
		private final Runnable action;
		private final HomeTroop troop;
		private final boolean barracksLocked;
		private final boolean campLocked;
		private boolean trainingLocked;

		/**
		 * v13 兵营革新：locked = 兵营等级不足时显示锁定态（置灰 + 需求等级，
		 * 点击提示而非下单）。2026-12-10：追加大本营等级门控（DM-200 5 级、老鹰/骷髅热气球 4 级）。
		 * 2026-12-10 乱码修复：ultraNarrow = 手机竖屏 3 列窄卡（宽约 33px），
		 * 名字/详情降为 5 号字，保证 5 字兵种名与 6 字锁定文案不逐字竖排。
		 */
		UnitTrainButton( HomeTroop troop, boolean barracksLocked, boolean ultraNarrow, Runnable action ){
			this.troop = troop;
			this.barracksLocked = barracksLocked;
			this.campLocked = troop.unlocksAtCampLevel > 0 && HomeData.campLevel() < troop.unlocksAtCampLevel;
			this.action = action;
			bg = Chrome.get( Chrome.Type.RED_BUTTON );
			addToBack( bg );

			HomeUnitArt art = HomeUnitArt.forTroop( troop );
			icon = new Image( art.texture );
			icon.frame( art.film().get( art.idle[0] ) );
			//高分辨率手绘用线性过滤；原版像素素材用 NEAREST 保持清晰
			icon.texture.filter( art.smoothArt() ? Texture.LINEAR : Texture.NEAREST,
					art.smoothArt() ? Texture.LINEAR : Texture.NEAREST );
			icon.scale.set( art.scale * 0.72f );
			add( icon );

			name = renderTextBlock( ultraNarrow ? 5 : 7 );
			name.text( msg( "troop_" + troop.key ) );
			add( name );

			detail = renderTextBlock( ultraNarrow ? 5 : 6 );
			add( detail );
			refreshTrainLabel( !HomeData.training().unlocked( troop ) );
		}

		private void refreshTrainLabel( boolean lockedNow ){
			trainingLocked = lockedNow;
			boolean locked = barracksLocked || trainingLocked || campLocked;
			name.hardlight( locked ? 0x999999 : TEXT );
			detail.text( barracksLocked
					? msg( "train_locked_short", troop.unlocksAtBarracksLevel )
					//2026-12-10：大本营等级不足显示「需 X 级大本营」
					: campLocked ? msg( "train_locked_camp_short", troop.unlocksAtCampLevel )
					: trainingLocked ? troop.unlockStars > 0 && troop.unlockDurationMs == 0
							//2026-12-10：骷髅热气球纯星星解锁提示
							? msg( "training_stars_short", troop.unlockStars )
							: troop.trainingGroundLevel > 0
									? msg( "training_building_level", troop.trainingGroundLevel ) : msg( "training_locked_short" )
					: troop.goldCost > 0
							//2026-12-10：新单位多货币成本摘要（粮/金/铁/木/能）
							? msg( "troop_detail_multi", HomeData.troopCount( troop ), troopCostSummary( troop ) )
							: troop.alchemyEnergyCost > 0 && troop.woodCost() > 0
									? msg( "training_wood_energy_cost", troop.foodCost, troop.woodCost(), troop.alchemyEnergyCost )
							: troop.alchemyEnergyCost > 0 ? msg( "training_energy_cost", troop.foodCost, troop.alchemyEnergyCost )
							: troop.woodCost() > 0
									? msg( "troop_detail_wood", HomeData.troopCount( troop ),
											troop.foodCost, troop.woodCost() )
									: msg( "troop_detail", HomeData.troopCount( troop ), troop.foodCost ) );
			detail.hardlight( locked ? 0xB0B0B0 : 0xFFE5B0 );
		}

		@Override
		public void update(){
			super.update();
			boolean lockedNow = !HomeData.training().unlocked( troop );
			if (trainingLocked != lockedNow){
				refreshTrainLabel( lockedNow );
				layout();
			}
		}

		@Override
		protected void layout(){
			super.layout();
			bg.size( width(), height() );
			bg.x = x; bg.y = y;
			//2026-12-10 乱码修复：窄卡（<72px）统一走紧凑布局。旧条件要求 trainingGroundLevel > 0，
			//导致手机竖屏 3 列普通兵种卡（宽仅约 33px）仍走宽布局：固定给图标留 22px，
			//文本 maxWidth 被压到 12px 下限 → 中文逐字竖排，看起来像乱码。
			if (width() < 72f){
				boolean ultra = width() < 48f;
				name.maxWidth( Math.max( 1, (int)width() - 6 ) );
				name.setPos( Math.round( x + 3f ), Math.round( y + 2f ) );
				float detailsTop = name.bottom() + 1f;
				float iconSize = Math.max( 1f, Math.min( ultra ? 10f : 11f, bottom() - detailsTop - 2f ) );
				float iscale = iconSize / Math.max( 1f, Math.max( icon.width, icon.height ) );
				icon.scale.set( iscale );
				icon.x = Math.round( x + 2f );
				icon.y = Math.round( detailsTop + (iconSize - icon.height() * iscale) / 2f );
				//详情贴图标右侧并尽量用满卡宽：「需要兵营X级」等 6 字文案在超窄卡 2 行内放下
				detail.maxWidth( Math.max( 12, (int)width() - (ultra ? 12 : 14) ) );
				detail.setPos( Math.round( x + (ultra ? 12f : 13f) ),
						Math.round( Math.max( detailsTop, bottom() - detail.height() - 2f ) ) );
				return;
			}
			float iconSize = Math.min( 18f, height() - 6f );
			float iconScale = iconSize / Math.max( 1f, icon.height );
			icon.scale.set( iconScale );
			icon.x = Math.round( x + 3f + (iconSize - icon.width * iconScale) / 2f );
			icon.y = Math.round( y + (height() - icon.height * iconScale) / 2f );
			float textX = x + 22f;
			float textW = Math.max( 12f, width() - 25f );
			name.maxWidth( (int)textW );
			name.setPos( Math.round( textX ), Math.round( y + 3f ) );
			detail.maxWidth( (int)textW );
			detail.setPos( Math.round( textX ), Math.round( y + height() - detail.height() - 3f ) );
		}

		@Override
		protected void onPointerDown(){ bg.brightness( 1.2f ); }

		@Override
		protected void onPointerUp(){ bg.resetColor(); }

		@Override
		protected void onClick(){ if (action != null) action.run(); }
	}

	//******************************** 实时防御 ********************************

	private class Defense {
		final HomeGarrison.Muster<HomeBuilding, HomeData.TroopUnit> reinforcements = new HomeGarrison.Muster<>();
		final com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd crowd =
				new com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd();
		final HomePath.DefenseMap walkableAreas = new HomePath.DefenseMap();
		final int campLevel = HomeData.campLevel();
		final float monsterHealth;
		final float monsterDamage;
		/** 人机来袭模式的结果回调（主动防御为 null，走原有固定奖励流程）。 */
		final Runnable botVictoryAction;
		final Runnable botEndAction;

		/** A1：人机来袭模式标记；botSnapshot = 开战前家园快照（非胜负结束回滚用）。 */
		boolean bot;
		int botPower;
		Bundle botSnapshot;
		/** A2：人机进攻方兵种池与等级（玩家同款兵种，按战力 4 档）。 */
		HomeTroop[] botPool;
		int botLevel;
		/** A3：人机药水储备（按 HomeBattlePotion.ordinal() 下标）与距上次投掷的秒数。 */
		int[] botPotions;
		float botPotionTimer;

		Defense(){
			this( 1f, 1f, null, null );
		}

		/** 人机来袭模式：怪物生命/伤害按攻守比缩放，结果走回调（不占防御冷却、不发固定奖励）。 */
		Defense( float healthScale, float damageScale, Runnable onVictory, Runnable onEnded ){
			botVictoryAction = onVictory;
			botEndAction = onEnded;
			monsterHealth = (1f + (campLevel - 1) * HomeMonsterDef.CAMP_HEALTH_PER_LEVEL) * healthScale;
			monsterDamage = (1f + (campLevel - 1) * HomeMonsterDef.CAMP_DAMAGE_PER_LEVEL) * damageScale;
		}

		static final int TOTAL_WAVES = 5;
		static final float WAVE_BREAK = 4f;

		boolean active;
		int wave = 1;
		int spawnLeft;
		int campMax, campHp;
		float spawnTimer;
		/** >0 表示清完一波后的间歇，倒计时结束进入下一波 */
		float waveBreak;

		/** 本波已生成的重盾手数量（单波上限 3）。 */
		int shieldSpawned;
		/** 本波已生成的腐败老鼠数量（单波上限 1）。 */
		int corruptSpawned;

		final ArrayList<Monster> monsters = new ArrayList<>();
		/** v13 兵营革新：伤害登记表（[PVP-REUSE] 击杀经验分配——"对目标造成过伤害且存活的友方小兵"）。 */
		final HashMap<Monster, ArrayList<Soldier>> damageLog = new HashMap<>();
		/** 场上毒雾（腐败老鼠施放，生命周期独立于施放者）。 */
		final ArrayList<PoisonMist> mists = new ArrayList<>();
		/** 战斗飘字（毒伤等）。 */
		final ArrayList<FloatText> floatTexts = new ArrayList<>();
		final HashMap<HomeBuilding, Integer> hp = new HashMap<>();
		final HashMap<HomeBuilding, Float> towerCd = new HashMap<>();
		final HashMap<HomeBuilding, BuildingHealthBar> buildingBars = new HashMap<>();
		final ArrayList<Flash> flashes = new ArrayList<>();
		/** 破损水晶塔的蓄力/激光状态 */
		final HashMap<HomeBuilding, TowerState> crystalStates = new HashMap<>();
		/** 弓箭塔：每个弓箭手的独立冷却（L1 只用 [0]，L2 起两个都启用）。 */
		final HashMap<HomeBuilding, float[]> archerCds = new HashMap<>();
		/** 炮塔：开火前摇（0.48 秒）状态。 */
		final HashMap<HomeBuilding, CannonState> cannonStates = new HashMap<>();
		/** 炮塔烟尘/火花特效。 */
		final ArrayList<PuffFx> puffs = new ArrayList<>();
		/** A3：人机投出的药水（飞行瓶 + 落地效果）。 */
		final ArrayList<BotPotionThrow> botThrows = new ArrayList<>();
		/** A3：被干扰药水瘫痪的防御塔剩余秒数（>0 期间停火）。 */
		final HashMap<HomeBuilding, Float> towerDisrupt = new HashMap<>();
		HomeTrapBattle traps;
		HomeBattleTech research;
		float battleSeconds;
		boolean lastHero;

		private class CannonState {
			Monster target;
			float releaseT;
			int damage;
		}

		private class TowerState {
			final HomeBattleTech.MagicTower technology = new HomeBattleTech.MagicTower();
			float damageMultiplier;
			boolean charging;
			float chargeT;
			Monster beamTarget;
			float beamT;
			float tickAcc;
			int ticks;
		}

		void start(){
			active = true;
			for (Soldier soldier : soldiers) soldier.ammo = soldier.troop.maxAmmo( soldier.level );
			research = new HomeBattleTech( HomeData.research().technologies() );
			battleSeconds = 0f;
			wave = 1;
			if (bot){
				//A2/A3：人机进攻方 = 玩家同款兵种，按战力档位定兵种池 / 等级 / 数量 / 药水储备
				botPool = BotRaidRoster.pool( botPower );
				botLevel = BotRaidRoster.level( botPower );
				botPotions = BotRaidRoster.potionStock( botPower );
				botPotionTimer = BotRaidRoster.POTION_INTERVAL;
			}
			spawnLeft = waveSize( wave );
			spawnTimer = 0.5f;
			waveBreak = 0f;
			shieldSpawned = 0;
			corruptSpawned = 0;
			HomeBuilding camp = HomeData.camp();
			campMax = campHp = camp != null && !camp.damaged ? camp.defenseHp() : 0;

			hp.clear();
			towerCd.clear();
			buildingBars.clear();
			crystalStates.clear();
			archerCds.clear();
			cannonStates.clear();
			puffs.clear();
			damageLog.clear();
			flashes.clear();
			traps = new HomeTrapBattle( HomeData.buildings(), defenseLayer, HomePath::blockedCell,
					(x, y) -> !HomePath.blockedCell( x, y ) && HomeTerrain.get( x, y ) != HomeTerrain.Ground.WATER,
					trap -> setViewVisible( trap, false ) );
			for (HomeBuilding hb : HomeData.buildings()){
				if (hb.type.trap()) continue;
				int h = hb.damaged ? 0 : research.buildingHp( hb );
				hp.put( hb, h );
				if (hb.tower() && !hb.damaged) towerCd.put( hb, 0f );
				BuildingHealthBar bar = new BuildingHealthBar( hb, research.buildingHp( hb ) );
				buildingBars.put( hb, bar );
				if (h <= 0) bar.set( 0 );
			}
			for (HomeBuildingView v : buildingViews){
				v.visible = true;
				if (v.towerVisual != null) v.towerVisual.resetVisual();
			}

			for (Soldier soldier : soldiers){
				if (soldier.behavior == soldier.garrisonB) soldier.switchBehavior( soldier.wanderB );
			}
			for (HomeBuilding building : HomeData.buildings()){
				//2026-12-10：老鹰/骷髅热气球不参与家园防守（不占驻军容量）
				for (HomeData.TroopUnit unit : HomeData.garrisonRoster( building )){
					if (unit.troop.joinsDefense()) reinforcements.add( building, unit );
				}
			}
			refreshResearchHealth();

			//可爱老鼠：战斗开始时跑出场景外消失（2026-11-24）
			if (mouseView != null){
				mouseView.flee();
			}

			placementType = null;
			if (buildBtn != null){
				buildBtn.visible = false;
				buildBtn.active = false;
			}
			if (cancelPlaceBtn != null){
				cancelPlaceBtn.visible = false;
				cancelPlaceBtn.active = false;
			}
			if (defenseBtn != null) defenseBtn.setText( msg( "defense_stop" ) );
			if (defenseBannerBorder != null) defenseBannerBorder.visible = true;
			if (defenseBannerBg != null) defenseBannerBg.visible = true;
			if (defenseText != null) defenseText.visible = true;
			if (speedBtn != null) speedBtn.visible = true;

			updateText();
			toast( msg( "defense_start" ) );
		}

		/** 每波怪物数量：随波次与大本营等级提升；人机来袭按战力档位（BotRaidRoster）。 */
		int waveSize( int wave ){
			if (bot) return BotRaidRoster.waveSize( botPower, wave );
			return 6 + wave * 2 + campLevel;
		}

		void refreshResearchHealth(){
			int count = 0;
			for (HomeData.TroopUnit unit : HomeData.troopUnits()) if (unit.troop.infantry()) count++;
			lastHero = research.lastHero( count );
			for (Soldier soldier : soldiers) if (!soldier.dead) soldier.refreshResearchHealth();
		}

		private boolean releaseReinforcement( HomeBuilding building, HomeData.TroopUnit unit ){
			if (!HomeData.troopUnits().contains( unit )) return true;
			Soldier soldier;
			if (HomeGarrison.available( building ) && hp.getOrDefault( building, 0 ) > 0){
				int[] cell = garrisonExit( building, unit.troop );
				if (cell == null) return false;
				soldier = spawnSoldier( unit, building, cell[0] * TILE + TILE / 2f, cell[1] * TILE + TILE / 2f );
			} else {
				HomeBuilding nearest = null;
				float nearestDistance = Float.MAX_VALUE;
				int[] exit = null;
				for (HomeBuilding candidate : HomeData.buildings()){
					if (!HomeGarrison.available( candidate ) || hp.getOrDefault( candidate, 0 ) <= 0) continue;
					float distance = Math.abs( candidate.x - building.x ) + Math.abs( candidate.y - building.y );
					if (distance >= nearestDistance) continue;
					int[] candidateExit = garrisonExit( candidate, unit.troop );
					if (candidateExit != null){
						nearest = candidate;
						nearestDistance = distance;
						exit = candidateExit;
					}
				}
				soldier = exit == null ? spawnOutdoorSoldier( unit, building )
						: spawnSoldier( unit, nearest, exit[0] * TILE + TILE / 2f, exit[1] * TILE + TILE / 2f );
			}
			if (soldier == null) return false;
			HomeData.leaveGarrison( unit );
			return true;
		}

		void update( float dt ){
			if (!active) return;
			dt = Math.min( dt, 0.1f );
			battleSeconds += dt;
			if (reinforcements.advance( dt, this::releaseReinforcement )) refreshResearchHealth();
			crowd.begin( dt );
			for (Soldier soldier : soldiers) crowd.add( soldier );
			for (Monster monster : monsters) crowd.add( monster );

			if (waveBreak > 0f){
				waveBreak -= dt;
				if (waveBreak <= 0f){
					wave++;
					spawnLeft = waveSize( wave );
					spawnTimer = 0.5f;
					shieldSpawned = 0;
					corruptSpawned = 0;
					playSfx( Assets.Sounds.ALERT, 0.6f, 1f );
					toast( msg( "defense_next_wave", wave, TOTAL_WAVES ) );
				}
			} else if (spawnLeft > 0){
				spawnTimer -= dt;
				if (spawnTimer <= 0f){
					spawn();
					spawnLeft--;
					spawnTimer = Math.max( 0.6f, 1.5f - wave * 0.1f );
				}
			}

			for (int i = monsters.size() - 1; i >= 0; i--){
				Monster m = monsters.get( i );
				if (m.dead){
					//v13 兵营革新：怪物死亡瞬间发放击杀经验（对目标造成过伤害且存活的友方小兵）
					if (!m.expAwarded){
						m.expAwarded = true;
						awardMonsterKillExp( m );
					}
					if (m.deathTimer <= 0f) m.beginDeath();
					m.updateDeath( dt );
					if (m.deathTimer <= 0f){
						m.destroy();
						damageLog.remove( m );
						monsters.remove( i );
					}
				} else {
					//炮塔预判：记录本帧位移，换算成 px/秒；瞬移/异常值直接归零
					m.prevX = m.x;
					m.prevY = m.y;
					m.update( dt );
					float inv = 1f / Math.max( 0.001f, dt );
					m.velX = (m.x - m.prevX) * inv;
					m.velY = (m.y - m.prevY) * inv;
					if (Math.abs( m.velX ) > 240f) m.velX = 0f;
					if (Math.abs( m.velY ) > 240f) m.velY = 0f;
				}
			}

			//毒雾：独立生命周期，施放者死亡也走完剩余时间
			for (int i = mists.size() - 1; i >= 0; i--){
				PoisonMist mist = mists.get( i );
				if (!mist.update( dt )){
					mist.destroy();
					mists.remove( i );
				}
			}

			//战斗飘字（毒伤等）
			for (int i = floatTexts.size() - 1; i >= 0; i--){
				FloatText ft = floatTexts.get( i );
				if (!ft.update( dt )){
					ft.destroy();
					floatTexts.remove( i );
				}
			}

			//v9：士兵常驻，由场景统一驱动（战斗期索敌，非战斗期游荡 / 接受指挥）

			traps.update( dt, monsters, soldiers );
			updateTowers( dt );
			if (bot) updateBotPotions( dt );

			//炮塔烟尘/火花
			for (int i = puffs.size() - 1; i >= 0; i--){
				PuffFx p = puffs.get( i );
				if (!p.update( dt )){
					p.destroy();
					puffs.remove( i );
				}
			}

			for (int i = flashes.size() - 1; i >= 0; i--){
				Flash f = flashes.get( i );
				if (!f.update( dt )){
					f.destroy();
					flashes.remove( i );
				}
			}

			if (campHp <= 0){
				stop( false, true );
				return;
			}
			updateText();

			if (waveBreak <= 0f && spawnLeft <= 0 && monsters.isEmpty()){
				if (wave < TOTAL_WAVES){
					waveBreak = WAVE_BREAK;
					playSfx( Assets.Sounds.ALERT, 0.5f, 1.1f );
					toast( msg( "defense_wave_clear", wave ) );
				} else {
					stop( true );
				}
			}
		}

		void spawn(){
			int side = Random.Int( 4 );
			float x, y;
			if (side == 0){
				x = Random.Float( 1, MAP_TILES - 1 ) * TILE;
				y = -16f;
			} else if (side == 1){
				x = Random.Float( 1, MAP_TILES - 1 ) * TILE;
				y = MAP_PX + 16f;
			} else if (side == 2){
				x = -16f;
				y = Random.Float( 1, MAP_TILES - 1 ) * TILE;
			} else {
				x = MAP_PX + 16f;
				y = Random.Float( 1, MAP_TILES - 1 ) * TILE;
			}
			//A2：人机进攻方 = 玩家同款兵种（兵种池按战力档位，等级由档位决定）
			if (bot && botPool != null && botPool.length > 0){
				monsters.add( new Monster( this, x, y, botPool[Random.Int( botPool.length )], botLevel ) );
				return;
			}
			//第 1 波保留现状：25% 史莱姆（家园自设生物，数值不动）
			if (wave == 1 && Random.Int( 4 ) == 0){
				monsters.add( new Monster( this, x, y, true, wave ) );
				return;
			}
			//第 2 波起：按 HomeMonsterDef 波次构成表加权抽取，上限类先占名额
			HomeMonsterDef def = HomeMonsterDef.pick( wave, shieldSpawned, corruptSpawned );
			if (def == HomeMonsterDef.SHIELD_BEARER) shieldSpawned++;
			if (def == HomeMonsterDef.CORRUPT_RAT) corruptSpawned++;
			monsters.add( new Monster( this, x, y, def ) );
		}

		//*************************** A3：人机投掷药水 ***************************

		/**
		 * 人机按库存投掷药水：每 BotRaidRoster.POTION_INTERVAL 秒至多一瓶，
		 * 找不到合法目标则不消耗库存、等待下一次判定。
		 */
		void updateBotPotions( float dt ){
			for (int i = botThrows.size() - 1; i >= 0; i--){
				BotPotionThrow thrown = botThrows.get( i );
				if (!thrown.advance( dt )){
					thrown.destroy();
					botThrows.remove( i );
				}
			}
			if (botPotions == null) return;
			botPotionTimer += dt;
			if (!BotRaidRoster.canThrow( botPotions, botPotionTimer )) return;
			HomeBattlePotion potion = BotRaidRoster.firstAvailable( botPotions );
			BotPotionThrow thrown = launchBotPotion( potion );
			if (thrown == null) return;
			botPotions[potion.ordinal()]--;
			botPotionTimer = 0f;
			botThrows.add( thrown );
		}

		/** 选定目标并掷出药水；无合法目标返回 null（不消耗库存）。 */
		private BotPotionThrow launchBotPotion( HomeBattlePotion potion ){
			if (potion == null) return null;
			if (potion == HomeBattlePotion.DISRUPTION){
				HomeBuilding best = null;
				for (HomeBuilding hb : HomeData.buildings()){
					if (!hb.tower() || hb.underConstruction()) continue;
					if (hp.getOrDefault( hb, 0 ) <= 0) continue;
					if (best == null || hb.level > best.level) best = hb;
				}
				if (best == null) return null;
				return new BotPotionThrow( potion, best.x, best.y, best );
			}
			if (potion == HomeBattlePotion.HEALING){
				//治疗：投给受伤最重的人机单位
				Monster best = null;
				float bestRatio = 1f;
				for (Monster m : monsters){
					if (m.dead || m.maxHp <= 0f || m.hp >= m.maxHp) continue;
					float ratio = m.hp / m.maxHp;
					if (ratio < bestRatio){
						bestRatio = ratio;
						best = m;
					}
				}
				if (best == null) return null;
				return new BotPotionThrow( potion, cellX( best.x ), cellY( best.y ), null );
			}
			//冰霜：投给士兵最密集的格
			Soldier best = null;
			int bestCount = 0;
			for (Soldier s : soldiers){
				if (s.dead) continue;
				int count = 0;
				for (Soldier other : soldiers){
					if (other.dead) continue;
					if (Math.abs( other.x - s.x ) <= 24f && Math.abs( other.y - s.y ) <= 24f) count++;
				}
				if (count > bestCount){
					bestCount = count;
					best = s;
				}
			}
			if (best == null) return null;
			return new BotPotionThrow( potion, cellX( best.x ), cellY( best.y ), null );
		}

		private int cellX( float worldX ){ return (int)(worldX / TILE); }

		private int cellY( float worldY ){ return (int)(worldY / TILE); }

		/** A3：人机药水——飞行瓶 + 落地 3×3 效果（冰霜冻结 / 治疗 / 干扰塔）。 */
		private class BotPotionThrow {

			final HomeBattlePotion potion;
			final int cellX, cellY;
			final HomeBuilding tower;
			final float centerX, centerY;
			final ItemSprite bottle;
			Group field;
			float elapsed;
			int ticks;
			boolean landed;

			BotPotionThrow( HomeBattlePotion potion, int cellX, int cellY, HomeBuilding tower ){
				this.potion = potion;
				this.cellX = cellX;
				this.cellY = cellY;
				this.tower = tower;
				centerX = cellX * (float)TILE + TILE / 2f;
				centerY = cellY * (float)TILE + TILE / 2f;
				bottle = new ItemSprite( potion.icon );
				bottle.originToCenter();
				positionBottle();
				defenseLayer.add( bottle );
			}

			private void positionBottle(){
				float fraction = Math.min( 1f, elapsed / potion.fallSeconds );
				bottle.x = centerX - bottle.origin.x;
				bottle.y = centerY - bottle.origin.y - 54f * (1f - fraction * fraction);
				bottle.angle = 540f * fraction;
			}

			/** true = 仍在场；false = 结束（由调用方销毁）。 */
			boolean advance( float dt ){
				elapsed += dt;
				if (!landed){
					positionBottle();
					if (elapsed + 0.00001f < potion.fallSeconds) return true;
					elapsed = Math.max( 0f, elapsed - potion.fallSeconds );
					landed = true;
					bottle.destroy();
					playSfx( Assets.Sounds.SHATTER, 0.8f, 1f );
					if (potion == HomeBattlePotion.DISRUPTION){
						if (tower != null) towerDisrupt.put( tower, 8f );
						return false;
					}
					makeField();
					if (potion == HomeBattlePotion.HEALING) healBots( 6 );
				}
				while (ticks < 4 && elapsed + 0.00001f >= ticks + 1){
					ticks++;
					if (potion == HomeBattlePotion.HEALING){
						healBots( 2 );
					} else {
						frostAll();
					}
				}
				return ticks < 4;
			}

			private boolean covers( float worldX, float worldY ){
				return potion.covers( Defense.this.cellX( worldX ) - cellX, Defense.this.cellY( worldY ) - cellY );
			}

			private void healBots( int amount ){
				for (Monster m : monsters){
					if (m.dead || m.hp >= m.maxHp || !covers( m.x, m.y )) continue;
					m.hp = Math.min( m.maxHp, m.hp + amount );
				}
			}

			/** 冰霜：3×3 内的步兵（双方，同进攻战口径）叠冻伤层，满层冻结。 */
			private void frostAll(){
				for (Soldier s : soldiers){
					if (s.dead || !s.troop.infantry() || s.troop.airborne() || !covers( s.x, s.y )) continue;
					s.status.frostbite( false );
				}
				for (Monster m : monsters){
					if (m.dead || m.troop == null || !m.troop.infantry() || m.troop.airborne() || !covers( m.x, m.y )) continue;
					m.status.frostbite( false );
				}
			}

			private void makeField(){
				field = new Group();
				for (int dy = -1; dy <= 1; dy++){
					for (int dx = -1; dx <= 1; dx++){
						ColorBlock cell = new ColorBlock( 16, 16, 0x38000000 | potion.color );
						cell.x = (cellX + dx) * (float)TILE;
						cell.y = (cellY + dy) * (float)TILE;
						field.add( cell );
					}
				}
				//地面药水范围圈下沉至地面层（低于建筑与单位），避免压在前方建筑屋顶上
				fieldLayer.add( field );
			}

			void destroy(){
				if (bottle.parent != null) bottle.destroy();
				if (field != null && field.parent != null) field.destroy();
			}
		}

		void updateTowers( float dt ){
			for (HomeBuilding hb : HomeData.buildings()){
				if (!hb.tower()) continue;
				//2026-12-02：新建未完工的塔不开火
				if (hb.underConstruction()) continue;
				if (hp.getOrDefault( hb, 0 ) <= 0) continue;

				HomeBuildingView.TowerVisual vis = null;
				for (HomeBuildingView v : buildingViews){
					if (v.building == hb){
						vis = v.towerVisual;
						break;
					}
				}
				if (vis == null) continue;

				// 后坐、投掷帧等可动部件每帧都要推进
				vis.update( dt );

				//A3：被干扰药水瘫痪的塔停火（8 秒）
				Float disrupt = towerDisrupt.get( hb );
				if (disrupt != null && disrupt > 0f){
					towerDisrupt.put( hb, Math.max( 0f, disrupt - dt ) );
					continue;
				}

				if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER){
					updateCrystalTower( hb, vis, dt );
				} else if (hb.type == HomeBuilding.Type.SPEAR_TOWER){
					updateSpearTower( hb, vis, dt );
				} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
					updateArcherTower( hb, vis, dt );
				} else if (hb.type == HomeBuilding.Type.CANNON_TOWER){
					updateCannonTower( hb, vis, dt );
				} else {
					updateBaseTower( hb, vis, dt );
				}
			}
		}

		/** 射程内最近的存活怪物（尊重防御塔的对空能力，避免地面塔误打飞行单位） */
		private Monster nearestTarget( HomeBuilding hb, float range ){
			return nearestTargetAt( hb.centerWorldX(), hb.centerWorldY(), range, hb.type.targetsAir() );
		}

		/** 指定坐标射程内最近的存活怪物（弓箭塔按各自弓箭手位置索敌）。 */
		private Monster nearestTargetAt( float tx, float ty, float range, boolean targetsAir ){
			Monster best = null;
			float bestD = range;
			for (Monster m : monsters){
				if (m.dead) continue;
				if (!targetsAir && m.troop != null && m.troop.airborne()) continue;
				float d = (float)Math.hypot( m.x - tx, m.y - ty );
				if (d <= bestD){
					bestD = d;
					best = m;
				}
			}
			return best;
		}

		/** 基础防御塔：炮台转向目标，对准后开火，弹丸命中结算。 */
		private void updateBaseTower( HomeBuilding hb, HomeBuildingView.TowerVisual vis, float dt ){
			float cd = towerCd.getOrDefault( hb, 0f ) - dt;
			Monster target = nearestTarget( hb, hb.attackRangePx() );
			if (target != null){
				vis.aimAt( target.x, target.y, dt );
				if (cd <= 0f && vis.aimError( target.x, target.y ) <= 12f){
					vis.kick();
					playSfx( Assets.Sounds.ATK_SNIPER, 0.7f, 0.9f + Random.Float() * 0.1f );
					float mx = vis.muzzleX(), my = vis.muzzleY();
					projectiles.add( new Projectile( mx, my, target, hb.towerDamage(), 300f, false, 0xFFFFFFFF ) );
					flashes.add( new Flash( mx, my ) );
					cd = hb.towerCooldown();
				}
			}
			towerCd.put( hb, Math.max( 0f, cd ) );
		}

		/**
		 * 炮塔（2026-11-30）：照搬精灵保卫战普通炮塔。
		 * 冷却 2.8 秒；开火动画第 13 帧（0.48 秒）出弹；固定落点抛物线，落地后范围伤害。
		 */
		private void updateCannonTower( HomeBuilding hb, HomeBuildingView.TowerVisual vis, float dt ){
			CannonState st = cannonStates.get( hb );
			if (st != null){
				st.releaseT -= dt;
				if (st.releaseT <= 0f){
					cannonStates.remove( hb );
					if (st.target != null && !st.target.dead){
						fireCannon( hb, vis, st.target, st.damage );
					}
				}
			}

			float cd = towerCd.getOrDefault( hb, 0f ) - dt;
			if (!cannonStates.containsKey( hb ) && cd <= 0f){
				Monster target = nearestTarget( hb, research.cannonRange( hb.attackRangePx() ) );
				if (target != null){
					int dmgMin = hb.cannonDamageMin();
					int dmgMax = hb.cannonDamageMax();
					CannonState next = new CannonState();
					next.target = target;
					next.releaseT = HomeBuildingArt.CANNON_RELEASE_DELAY;
					next.damage = dmgMin + Random.Int( dmgMax - dmgMin + 1 );
					cannonStates.put( hb, next );
					vis.startCannonAttack();
					cd = hb.cannonInterval();
				}
			}
			towerCd.put( hb, Math.max( 0f, cd ) );
		}

		/** 炮塔出弹：预判目标速度 + 固定落点。 */
		private void fireCannon( HomeBuilding hb, HomeBuildingView.TowerVisual vis, Monster target, int damage ){
			float mx = vis.cannonMuzzleX();
			float my = vis.cannonMuzzleY();
			playSfx( Assets.Sounds.CANNON_SHOT, 0.55f, 1f );
			spawnPuff( mx, my, TILE * 1.1f, 0.16f, 0.5f, 0xFFFFAA44, "sprites/elfdefense/fx_spark.png" );

			float distPx = (float)Math.hypot( target.x - mx, target.y - my );
			float distCells = distPx / TILE;
			float flight = hb.cannonFlightTime( distCells );
			float speed = distPx / Math.max( 0.01f, flight );
			float arcH = hb.cannonArcHeight( distCells ) * TILE;

			//参考口径：目标没动就不加随机误差；动了才在 X 正方向 / Y 负方向各偏一点
			float errX = target.velX == 0f ? 0f : Random.Float( 0f, 0.10f * TILE );
			float errY = target.velY == 0f ? 0f : Random.Float( -0.10f * TILE, 0f );
			float landX = target.x + target.velX * flight + errX;
			float landY = target.y + target.velY * flight + errY;

			projectiles.add( new Projectile( mx, my, target, damage, speed, false, 0xFFFFFFFF,
					arcH, true, landX, landY,
					hb.cannonSplashRadiusCells() * TILE,
					hb.cannonCenterRadiusCells() * TILE,
					hb.cannonSplashRatio() ) );
		}

		/** 炮塔落地爆炸：中心 1 格全额，1~1.8 格 50%。 */
		void cannonExplode( float wx, float wy, int damage ){
			playSfx( Assets.Sounds.CANNON_BOOM, 0.5f, 0.85f );
			explosions.add( new HomeExplosionFx( wx, wy, 1.8f * TILE ) );
			float outer = 1.8f * TILE;
			blastConveyors( wx, wy, outer );
			float inner = 1.0f * TILE;
			for (Monster m : monsters){
				if (m.dead || (m.troop != null && m.troop.airborne())) continue;
				float d = (float)Math.hypot( m.x - wx, m.y - wy );
				if (d > outer) continue;
				int dmg = d <= inner ? damage : Math.max( 1, Math.round( damage * 0.5f ) );
				m.takeDamage( dmg, HomeDamage.EXPLOSION );
			}
		}

		/** 炮塔烟尘/炮口火花。 */
		void spawnPuff( float x, float y, float size, float life, float alpha, int tint, String texture ){
			puffs.add( new PuffFx( x, y, size, life, alpha, tint, texture ) );
		}

		private class PuffFx {
			final Image img;
			final float cx, cy, size, life, alpha;
			float t;

			PuffFx( float x, float y, float size, float life, float alpha, int tint, String texture ){
				this.cx = x;
				this.cy = y;
				this.size = size;
				this.life = Math.max( 0.01f, life );
				this.alpha = alpha;
				img = new Image( texture );
				img.origin.set( img.width / 2f, img.height / 2f );
				float s = size / Math.max( 1f, img.width );
				img.scale.set( s, s );
				img.x = cx - img.width * s / 2f;
				img.y = cy - img.height * s / 2f;
				if (tint != 0xFFFFFFFF) img.hardlight( tint );
				defenseLayer.add( img );
			}

			boolean update( float dt ){
				t += dt;
				float k = Math.min( 1f, t / life );
				float s = size / Math.max( 1f, img.width ) * (0.75f + 0.5f * k);
				img.scale.set( s, s );
				img.x = cx - img.width * s / 2f;
				img.y = cy - img.height * s / 2f;
				img.alpha( Math.max( 0f, alpha * (1f - k) ) );
				return t < life;
			}

			void destroy(){
				img.killAndErase();
				img.destroy();
			}
		}

		/**
		 * 破损水晶塔：冷却 → 蓄力（光点从水晶底部升到尖端）→ 1.5 秒激光。
		 * 激光每 0.2 秒结算一跳，共 8 跳；减速从 10% 逐跳升到 30%，结束后保留 2 秒。
		 */
		private void updateCrystalTower( HomeBuilding hb, HomeBuildingView.TowerVisual vis, float dt ){
			TowerState st = crystalStates.get( hb );
			if (st == null){
				st = new TowerState();
				crystalStates.put( hb, st );
			}

			if (st.beamTarget != null){
				Monster t = st.beamTarget;
				if (t.dead){
					endCrystal( hb, st, vis );
					return;
				}
				st.beamT += dt;
				st.tickAcc += dt;
				while (st.tickAcc >= 0.2f && st.ticks < 8){
					st.tickAcc -= 0.2f;
					float dmg = hb.crystalLaserDamage() * st.damageMultiplier / 8f;
					t.takeDamage( dmg, HomeDamage.MAGIC );
					float pct = 0.10f + 0.20f * Math.min( 1f, st.ticks / 7f );
					t.slow( pct, 0.35f );
					st.ticks++;
					if (t.hp <= 0){
						t.dead = true;
						break;
					}
				}
				vis.setBeam( t.x, t.y - 8f, true );
				if (st.beamT >= 1.5f || st.ticks >= 8 || t.dead){
					if (!t.dead) t.slow( 0.30f, 2f );
					endCrystal( hb, st, vis );
				}
				return;
			}

			if (st.charging){
				st.chargeT -= dt;
				float total = hb.crystalChargeTime();
				vis.setCharge( 1f - Math.max( 0f, st.chargeT ) / total );
				if (st.chargeT <= 0f){
					st.charging = false;
					vis.setCharge( -1f );
					Monster t = nearestTarget( hb, hb.attackRangePx() );
					if (t != null){
						st.beamTarget = t;
						st.damageMultiplier = st.technology.attack( research, t, battleSeconds );
						st.beamT = 0f;
						// 第一跳在激光出现的同一帧结算，保证 1.5 秒内正好 8 跳总伤害
						st.tickAcc = 0.2f;
						st.ticks = 0;
						playSfx( Assets.Sounds.ZAP, 0.7f, 1f );
						playSfx( Assets.Sounds.RAY, 0.5f, 1f );
						vis.setBeam( t.x, t.y - 8f, true );
					} else {
						towerCd.put( hb, 0.5f );
					}
				}
				return;
			}

			float cd = towerCd.getOrDefault( hb, 0f ) - dt;
			vis.setCharge( -1f );
			if (cd <= 0f && nearestTarget( hb, hb.attackRangePx() ) != null){
				st.charging = true;
				st.chargeT = hb.crystalChargeTime();
				playSfx( Assets.Sounds.CHARGEUP, 0.6f, 1f );
				vis.setCharge( 0f );
			}
			towerCd.put( hb, Math.max( 0f, cd ) );
		}

		private void endCrystal( HomeBuilding hb, TowerState st, HomeBuildingView.TowerVisual vis ){
			st.charging = false;
			st.chargeT = 0f;
			st.beamTarget = null;
			st.beamT = 0f;
			st.tickAcc = 0f;
			st.ticks = 0;
			vis.setCharge( -1f );
			vis.setBeam( 0f, 0f, false );
			towerCd.put( hb, hb.crystalCooldown() );
		}

		/** 投矛塔：投手播放 4 帧投掷动画，长矛飞向目标，命中结算。 */
		private void updateSpearTower( HomeBuilding hb, HomeBuildingView.TowerVisual vis, float dt ){
			float cd = towerCd.getOrDefault( hb, 0f ) - dt;
			Monster target = nearestTarget( hb, hb.attackRangePx() );
			if (target != null && cd <= 0f){
				vis.startThrow( target.x >= hb.centerWorldX() );
				playSfx( Assets.Sounds.ATK_CROSSBOW, 0.7f, 0.72f + Random.Float() * 0.08f );
				int dmgMin = hb.spearDamageMin();
				int dmgMax = hb.spearDamageMax();
				int dmg = dmgMin + Random.Int( dmgMax - dmgMin + 1 );
				projectiles.add( new Projectile( vis.handX, vis.handY, target, dmg, 260f, true, 0xFFFFFFFF ) );
				cd = hb.spearInterval();
			}
			towerCd.put( hb, Math.max( 0f, cd ) );
		}

		/**
		 * 弓箭塔（2026-11-25）：L1 塔顶 1 个弓箭手，L2 起 2 个；
		 * 每个弓箭手独立索敌与冷却，射程内各自发射直线箭矢。
		 */
		private void updateArcherTower( HomeBuilding hb, HomeBuildingView.TowerVisual vis, float dt ){
			int count = Math.max( 1, hb.archerCount() );
			float[] cds = archerCds.get( hb );
			if (cds == null){
				cds = new float[]{0f, 0f};
				archerCds.put( hb, cds );
			}
			for (int i = 0; i < count && i < cds.length; i++){
				cds[i] = Math.max( 0f, cds[i] - dt );
				float ax = vis.archerX( i ), ay = vis.archerY( i );
				//索敌从建筑中心按「边缘起算」半径计算，避免塔顶弓箭手高度导致实际射程缩短/上下不对称
				Monster target = nearestTarget( hb, hb.archerAttackRangePx() );
				if (target == null) continue;
				vis.faceArcher( i, target.x );
				if (cds[i] <= 0f){
					int dmg = Random.Int( hb.archerDamageMin(), hb.archerDamageMax() + 1 );
					projectiles.add( new Projectile( ax, ay, target, research.archerDamage( dmg ), 320f, false, 0xFFFFFFFF ) );
					vis.shootArcher( i );
					playSfx( Assets.Sounds.ATK_SPIRITBOW, 0.7f, 0.95f + Random.Float() * 0.12f );
					flashes.add( new Flash( ax, ay ) );
					cds[i] = hb.archerInterval();
				}
			}
		}

		void damage( HomeBuilding hb, int dmg ){
			if (hb == null) return;
			int cur = hp.getOrDefault( hb, 0 );
			if (cur <= 0) return;
			//v9：建筑按 defenseRate 减免伤害（矿场 50%、伐木场 15%）
			int real = Math.max( 0, (int)(dmg * (1f - research.buildingDefense( hb ))) );
			cur = Math.max( 0, cur - real );
			hp.put( hb, cur );
			if (real > 0) playSfx( Assets.Sounds.HIT_CRUSH, 0.5f, 1f );
			//2026-11-25：城墙受击白闪（程序生成，一帧白）
			if (real > 0 && hb.type == HomeBuilding.Type.WALL){
				for (HomeBuildingView v : buildingViews){
					if (v.building == hb){
						v.flashHit();
						break;
					}
				}
			}
			BuildingHealthBar bar = buildingBars.get( hb );
			if (bar != null) bar.set( cur );
			if (hb == HomeData.camp()){
				campHp = Math.max( 0, campHp - real );
			}
			if (cur <= 0){
				cannonStates.remove( hb );
				int before = HomeData.drops().size();
				HomeData.markDamaged( hb );
				if (HomeData.drops().size() > before){
					DropView drop = new DropView( HomeData.drops().get( before ) );
					dropViews.add( drop );
					ysortLayer.add( drop, () -> drop.drop.y );
				}
				setViewVisible( hb, false );
			}
		}

		void stop( boolean victory ){
			stop( victory, !victory );
		}

		/**
		 * A1：人机防御战「非胜负结束」（返回/切后台/主动结束/场景销毁）→ 回滚到开战前快照。
		 * 不应用 pending 战报（仍然进攻）、不损坏建筑、不消耗陷阱、不记阵亡。
		 * 回滚后场景内对象引用全部失效，调用方必须整场重建（switchScene）。
		 */
		void abort(){
			if (!active) return;
			active = false;
			if (traps != null){
				traps.end();
				traps = null;
			}
			for (Monster m : monsters) m.destroy();
			monsters.clear();
			for (PoisonMist mist : mists) mist.destroy();
			mists.clear();
			for (FloatText ft : floatTexts) ft.destroy();
			floatTexts.clear();
			for (Projectile p : projectiles) p.destroy();
			projectiles.clear();
			for (Flash f : flashes) f.destroy();
			flashes.clear();
			for (PuffFx p : puffs) p.destroy();
			puffs.clear();
			for (BotPotionThrow thrown : botThrows) thrown.destroy();
			botThrows.clear();
			for (BuildingHealthBar bar : buildingBars.values()) bar.destroy();
			buildingBars.clear();
			crystalStates.clear();
			archerCds.clear();
			cannonStates.clear();
			towerDisrupt.clear();
			hp.clear();
			towerCd.clear();
			damageLog.clear();

			if (defenseBannerBorder != null) defenseBannerBorder.visible = false;
			if (defenseBannerBg != null) defenseBannerBg.visible = false;
			if (defenseText != null) defenseText.visible = false;
			if (speedBtn != null) speedBtn.visible = false;
			speedHeld = false;
			if (defenseBtn != null) defenseBtn.setText( msg( "defense" ) );
			if (buildBtn != null){
				buildBtn.visible = true;
				buildBtn.active = true;
			}

			Bundle snapshot = botSnapshot;
			botSnapshot = null;
			defense = null;
			if (snapshot != null){
				HomeData.restore( snapshot );
				//2026-12-10：切屏/中途退出 = 本次来袭作废，立即进入冷却（12h）。
				//restore 会把 botRaidDay/botRaidAt/pending 回滚到开战前，必须在 restore 之后
				//标记已结算，否则回家园会因 pending 仍在而立刻重弹「迎战/弃防」。
				//战损仍按 BUG-A1 口径不结算（快照回滚）。
				HomeData.markBotRaidResolved();
				HomeData.saveNow();
			}
		}

		/**
		 * @param victory 是否清空全部波次
		 * @param campDestroyed 是否因大本营被摧毁而失败；主动结束/退出场景传 false，不扣资源、不损坏大本营
		 */
		void stop( boolean victory, boolean campDestroyed ){
			if (!active) return;
			//A1：人机防御战只有「清完 5 波」和「大本营被毁」两种结算，其余一律回滚（不应用战报）
			if (bot && !victory && !campDestroyed){
				abort();
				return;
			}
			active = false;
			if (victory || campDestroyed) HomeData.consumeTraps( traps.triggered() );
			traps.end();
			traps = null;

			for (Monster m : monsters) m.destroy();
			monsters.clear();
			for (PoisonMist mist : mists) mist.destroy();
			mists.clear();
			for (FloatText ft : floatTexts) ft.destroy();
			floatTexts.clear();
			for (Projectile p : projectiles) p.destroy();
			projectiles.clear();
			for (Flash f : flashes) f.destroy();
			flashes.clear();
			crystalStates.clear();
			archerCds.clear();
			cannonStates.clear();
			for (PuffFx p : puffs) p.destroy();
			puffs.clear();
			for (BotPotionThrow thrown : botThrows) thrown.destroy();
			botThrows.clear();
			towerDisrupt.clear();
			for (BuildingHealthBar bar : buildingBars.values()) bar.destroy();
			buildingBars.clear();

			//v7：HP 归零的建筑进入持久损坏状态，战斗结束后仍然保留（永不消失）
			for (HomeBuilding hb : HomeData.buildings()){
				if (!hb.type.trap() && hp.getOrDefault( hb, 0 ) <= 0){
					HomeData.markDamaged( hb );
				}
			}
			hp.clear();
			towerCd.clear();
			damageLog.clear();
			buildBuildings();
			//2026-12-02：一次性陷阱已消耗，旧占地恢复草坪后重绘地形
			markTerrainDirty();

			for (int i = soldiers.size() - 1; i >= 0; i--){
				Soldier soldier = soldiers.get( i );
				if (soldier.flySplit == null) continue;
				soldier.dispose();
				soldiers.remove( i );
			}
			//v9：士兵常驻，战斗结束不清空驻军；阵亡的士兵由玩家重新训练补员
			removeDeadSoldiers();
			for (Soldier s : soldiers){
				s.refreshResearchHealth();
				s.heroHpDebt = 0f;
				s.hp = s.maxHp;
				s.dead = false;
				s.attackHold = 0f;
				s.pendingArrow = null;
				s.burstLeft = 0;
				s.burstTarget = null;
				s.ammo = s.troop.maxAmmo( s.level );
				s.animT = 0f;
				s.deathTimer = 0f;
				s.sprite.alpha( 1f );
				s.hpBg.visible = true;
				s.hpFg.visible = true;
				//2026-11-28：骷髅盾牌兵盾池回满并换回持盾外观
				s.restoreShieldAfterBattle();
				s.ronin.clear();
				//行为状态机复位：战斗结束回游荡（战斗中阵亡回收已另行处理）
				s.switchBehavior( s.wanderB );
			}

			if (defenseBannerBorder != null) defenseBannerBorder.visible = false;
			if (defenseBannerBg != null) defenseBannerBg.visible = false;
			if (defenseText != null) defenseText.visible = false;
			if (buildBtn != null){
				buildBtn.visible = true;
				buildBtn.active = true;
			}
			if (defenseBtn != null) defenseBtn.setText( msg( "defense" ) );
			if (speedBtn != null) speedBtn.visible = false;
			speedHeld = false;

			if (victory){
				if (botVictoryAction != null){
					//人机来袭：先执行夺回/发星回调入账，再刷新顶部资源栏
					botVictoryAction.run();
					refreshResources();
					toast( msg( "bot_defense_win" ) );
				} else {
					//2026-11-25：只有胜利才消耗当日防御次数（失败不消耗，可当天重试）
					HomeData.markDefenseUsed();
					int w = HomeData.gain( "wood", 100 );
					int s = HomeData.gain( "stone", 50 );
					int f = HomeData.gain( "food", 100 );
					HomeData.gain( "diamond", 1 );
					//全部家园物品已解锁时不再发空箱，避免提示与实际奖励不符
					boolean unlockChest = HomeUnlocks.lockedCount() > 0;
					if (unlockChest) GardenData.addUnlockChest( 2 );
					HomeData.saveNow();
					refreshResources();
					toast( msg( unlockChest ? "defense_win_chest" : "defense_win", w, s, f ) );
				}
			} else if (campDestroyed){
				if (botEndAction != null){
					//人机来袭：大本营被毁 → 先应用战报扣除资源/损坏建筑/阵亡驻军，再同步视图
					botEndAction.run();
					refreshAfterBotSettlement();
					toast( msg( "bot_defense_end" ) );
				} else {
					//防御失败：不消耗当日次数；2026-11-25 改为按损坏存储扣资源 + 大本营摧毁再扣 15%
					HomeData.applyDefeatLosses( true );
					refreshResources();
					HomeBuilding camp = HomeData.camp();
					if (camp != null) HomeData.markDamaged( camp );
					HomeData.saveNow();
					refreshResources();
					toast( msg( "defense_lose_loss" ) );
				}
			} else {
				if (botEndAction != null){
					//人机来袭：主动停止 → 先应用战报，再同步资源栏/建筑裂纹/存活驻军
					botEndAction.run();
					refreshAfterBotSettlement();
					toast( msg( "bot_defense_end" ) );
				} else {
					//主动结束/退出场景：不扣资源、不损坏大本营，已损坏建筑保持损坏待维修
					//2026-11-28：主动结束不消耗防御次数（只有打赢才算用掉），避免误点/途中退出白白浪费
					HomeData.saveNow();
					refreshResources();
					toast( msg( "defense_stopped" ) );
				}
			}
			for (Soldier soldier : soldiers) soldier.status.clear();
			defense = null;
			refreshGarrisons();
		}

		void updateText(){
			if (defenseText == null) return;
			defenseText.maxWidth( Math.max( 40, (int)(W - safe.left - safe.right) - 24 ) );
			defenseText.text( msg( "defense_status", wave, TOTAL_WAVES, campHp, campMax,
					spawnLeft + monsters.size() ) );
			float availW = W - safe.left - safe.right;
			float pw = defenseText.width() + 14f;
			float ph = defenseText.height() + 6f;
			float px = align( safe.left + (availW - pw) / 2f );
			float py = align( hudTopBottom + 4f );
			if (defenseBannerBorder != null){
				defenseBannerBorder.size( pw, ph );
				defenseBannerBorder.x = px;
				defenseBannerBorder.y = py;
				ui.bringToFront( defenseBannerBorder );
			}
			if (defenseBannerBg != null){
				defenseBannerBg.size( Math.max( 1f, pw - 2f ), Math.max( 1f, ph - 2f ) );
				defenseBannerBg.x = px + 1f;
				defenseBannerBg.y = py + 1f;
				ui.bringToFront( defenseBannerBg );
			}
			defenseText.setPos( align( px + 7f ), align( py + 3f ) );
			ui.bringToFront( defenseText );
		}

		/**
		 * 士兵受伤（v13 兵营革新组件化结算，[PVP-REUSE] 兵种特性组件）：
		 * 结算顺序 闪避 → 护盾 → 减伤 → 伤害。
		 * @param meleeGround 攻击者是否为近战地面单位（蛇的闪避只对"步兵"判定，远程/箭塔不算）
		 */
		void damageSoldier( Soldier s, float raw, HomeDamage type, boolean meleeGround ){
			damageSoldier( s, raw, type, meleeGround, true );
		}

		private void damageSoldier( Soldier s, float raw, HomeDamage type, boolean meleeGround, boolean attack ){
			if (s == null || s.dead) return;
			if (type.bypassesShield() || type == HomeDamage.MAGIC){
				damageSoldierRaw( s, raw );
				return;
			}
			int dmg = Math.round( raw );
			//1. 闪避：蛇对近战地面单位 50%；蛇周围 1 格无敌方单位时对该类攻击 100%（箭塔分支见下）
			if (type == HomeDamage.PHYSICAL && rollSoldierDodge( s, meleeGround )){
				floatTexts.add( new FloatText( s.x, s.y - 16f, msg( "unit_dodge" ), 0x9BE8FF ) );
				return;
			}
			int d = Math.max( 0, dmg );
			//2a. 骷髅盾牌兵（2026-11-28）：盾在时本体完全免伤。
			//近战伤害全额扣盾；远程弹道只扣 50%（其余被盾减免）；毒/魔法走 damageSoldierRaw 无视盾。
			if (d > 0 && s.shield > 0 && s.troop.trait == HomeTroop.Trait.SHIELD_SKELETON){
				int toShield = meleeGround ? d : Math.max( 1, Math.round( d * 0.5f ) );
				s.shield = Math.max( 0, s.shield - toShield );
				if (s.shield <= 0) s.breakSkeletonShield();
				return;
			}
			//2b. 柴狼的锁定护盾先扣，破碎进 10 秒冷却（瞬态状态不存档）
			if (d > 0 && s.shield > 0){
				int a = Math.min( s.shield, d );
				s.shield -= a;
				d -= a;
				if (s.shield <= 0){
					s.shieldBreakCd = 10f;
					floatTexts.add( new FloatText( s.x, s.y - 18f, msg( "unit_shield_break" ), 0x6FB6FF ) );
				}
			}
			if (d <= 0) return;
			//3. 减伤 + 4. 扣血
			float damage = d * (1f - s.troop.defenseRate);
			int reduction = research.flatReduction( s.troop, false, s.hp, s.maxHp );
			float before = s.hp;
			damageSoldierRaw( s, reduction == 0 ? damage : Math.max( 1f, damage - reduction ) );
			if (attack && active && type == HomeDamage.PHYSICAL && !s.dead && s.hp < before
					&& s.troop == HomeTroop.FLY && s.flySplit == null){
				splitFly( s );
			}
		}

		private void splitFly( Soldier parent ){
			com.watabou.utils.Point cell = HomeFlySplit.freeNeighbor( parent.x, parent.y, MAP_TILES, this::occupiedFlyCell );
			if (cell == null) return;
			Soldier copy = new Soldier( parent.troop, cell.x * TILE + TILE / 2f, cell.y * TILE + TILE / 2f,
					null, parent.level, new HomeFlySplit() );
			copy.maxHp = parent.maxHp;
			copy.hp = parent.hp;
			parent.status.copyBeneficialTo( copy.status );
			copy.sync();
			soldiers.add( copy );
			ysortLayer.add( copy, () -> copy.y );
		}

		private boolean occupiedFlyCell( int x, int y ){
			if (HomePath.blockedCell( x, y )) return true;
			for (Soldier soldier : soldiers){
				if (!soldier.dead && (int)(soldier.x / TILE) == x && (int)(soldier.y / TILE) == y) return true;
			}
			for (Monster monster : monsters){
				if (!monster.dead && (int)(monster.x / TILE) == x && (int)(monster.y / TILE) == y) return true;
			}
			return false;
		}

		/**
		 * 蛇的闪避判定（[PVP-REUSE] 兵种特性组件）：
		 * 近战地面攻击 50% 闪避；蛇周围 1 格（16px）无敌方单位时对该类攻击 100% 闪避。
		 * 箭塔攻击分支：当前防守波次无敌方箭塔（塔→怪通道），接入攻打玩家基地后生效。
		 */
		boolean rollSoldierDodge( Soldier s, boolean meleeGround ){
			if (s == null || s.troop.trait != HomeTroop.Trait.SNAKE_DODGE_POISON) return false;
			boolean noEnemyAdjacent = !enemyAdjacentTo( s.x, s.y );
			if (meleeGround){
				if (noEnemyAdjacent) return true;
				return Random.Float() < 0.5f;
			}
			//远程兵种/箭塔攻击：仅"周围无敌"分支生效（塔攻击预留）
			return false;
		}

		/** 指定点 1 格（16px）内是否存在存活敌方单位。 */
		boolean enemyAdjacentTo( float x, float y ){
			for (Monster m : monsters){
				if (m.dead) continue;
				if ((float)Math.hypot( m.x - x, m.y - y ) <= 16f) return true;
			}
			return false;
		}

		/**
		 * 士兵命中怪物的统一结算入口（[PVP-REUSE] 兵种特性组件）：
		 * 登记击杀参与者 → 蛇的中毒附伤与概率中毒 → 柴狼命中击退 → 扣血。
		 * 近战与远程弹丸命中都走这里，保证经验登记与特性触发口径一致。
		 */
		void soldierHitMonster( Soldier attacker, Monster m, int dmg ){
			if (attacker == null || m == null || m.dead) return;
			recordMonsterHit( m, attacker );

			int poisonDamage = 0;
			//蛇特性：命中步兵（近战地面单位）附加 (1+L)~(3+L) 中毒伤害，35% 概率施加 4 秒中毒（每秒 1 点）
			if (attacker.troop.trait == HomeTroop.Trait.SNAKE_DODGE_POISON && m.isMeleeGroundUnit()){
				int level = attacker.level;
				int bonus = Random.IntRange( attacker.troop.poisonBonusMin( level ),
						attacker.troop.poisonBonusMax( level ) );
				poisonDamage = bonus;
				floatTexts.add( new FloatText( m.x, m.y - 18f, "-" + bonus, 0x66E066 ) );
				if (Random.Float() < 0.35f && !m.status.poisoned()){
					m.applyPoison( 4f, attacker );
					floatTexts.add( new FloatText( m.x, m.y - 26f, msg( "unit_poisoned" ), 0x66E066 ) );
				}
			}
			//柴狼特性：命中敌方兵种单位 50% 概率击退 0.5 格（8px）；命中建筑 +2 护盾的分支在接入敌方建筑后生效
			if (attacker.troop.trait == HomeTroop.Trait.SHIELD_BEARER && Random.Float() < 0.5f){
				knockbackMonster( attacker, m, 8f );
			}
			m.takeDamage( dmg, HomeDamage.PHYSICAL );
			m.takeDamage( poisonDamage, HomeDamage.POISON );
		}

		void recordMonsterHit( Monster monster, Soldier source ){
			if (source.unit == null) return;
			ArrayList<Soldier> participants = damageLog.computeIfAbsent( monster, key -> new ArrayList<>() );
			if (!participants.contains( source )) participants.add( source );
		}

		/** 击退：把怪物沿攻击者反向推开指定距离，逐像素检测建筑阻挡（被墙卡住则停在墙前）。 */
		void knockbackMonster( Soldier attacker, Monster m, float dist ){
			if (attacker == null || m == null || m.dead) return;
			float dx = m.x - attacker.x, dy = m.y - attacker.y;
			float len = (float)Math.hypot( dx, dy );
			if (len < 0.1f) return;
			float nx = m.x, ny = m.y;
			for (float step = 1f; step <= dist; step += 1f){
				float tx = attacker.x + dx / len * (len + step);
				float ty = attacker.y + dy / len * (len + step);
				if (HomePath.blockedWorld( tx, ty )) break;
				nx = tx;
				ny = ty;
			}
			m.x = nx;
			m.y = ny;
			m.sync();
		}

		/**
		 * 怪物死亡经验发放（[PVP-REUSE] 击杀经验分配）：
		 * 收集伤害登记表中"造成过伤害且存活"的友方小兵 → HomeData.applyKillExpXp。
		 * victimLevel 口径：防守波次怪物没有独立等级，按当前波次编号（1~5）折算。
		 * 敌方建筑/塔死亡入口：当前波次无敌方建筑，接入攻打玩家基地后调用
		 * {@code HomeData.applyBuildingExp(参与者, 建筑等级, 是否塔)}（规则已在 HomeData 落地）。
		 */
		void awardMonsterKillExp( Monster m ){
			ArrayList<Soldier> log = damageLog.remove( m );
			if (log == null || log.isEmpty()) return;
			ArrayList<HomeData.TroopUnit> units = new ArrayList<>();
			ArrayList<Soldier> participants = new ArrayList<>();
			for (Soldier s : log){
				if (s == null || s.dead) continue;
				units.add( s.unit );
				participants.add( s );
			}
			if (units.isEmpty()) return;
			HomeData.applyKillExpXp( units, wave );
			for (Soldier s : participants){
				s.onExpGained();
			}
		}

		/**
		 * 士兵直接扣血通道：不享受物理减伤（毒雾等毒属性伤害走这里），
		 * 阵亡结算与 {@link #damageSoldier} 一致。
		 */
		void damageSoldierRaw( Soldier s, float dmg ){
			if (s == null || s.dead || dmg <= 0f) return;
			s.hp = Math.max( 0, s.hp - s.ronin.absorb( dmg ) );
			s.hurt();
			if (s.hp <= 0){
				//阵亡：移出选中集合并终止当前行为（死亡动画由场景层驱动）
				s.status.clear();
				s.dieNow();
			}
		}

		void setViewVisible( HomeBuilding hb, boolean visible ){
			for (HomeBuildingView v : buildingViews){
				if (v.building == hb){
					v.visible = visible;
					if (hb.type == HomeBuilding.Type.WALL) refreshWallNeighborhood( hb.x, hb.y );
					return;
				}
			}
		}
	}

	private class BuildingHealthBar {

		final HomeBuilding building;
		final ColorBlock bg;
		final ColorBlock fg;
		final int max;
		/** 绿条满血时的实际像素宽度；ColorBlock 的 width 就是 scale.x，必须乘比例赋值 */
		final float fgWidth;

		BuildingHealthBar( HomeBuilding building, int maximumHp ){
			this.building = building;
			max = Math.max( 1, maximumHp );
			float width = Math.max( 20f, building.worldW() - 4f );
			bg = new ColorBlock( width, 4, 0xCC080808 );
			fgWidth = width - 2f;
			fg = new ColorBlock( fgWidth, 2, 0xFF55D66F );
			defenseLayer.add( bg );
			defenseLayer.add( fg );
			set( max );
		}

		void set( int current ){
			float x = building.worldX() + 2f;
			float y = building.worldY() - barOffset();
			bg.x = x; bg.y = y;
			fg.x = x + 1f; fg.y = y + 1f;
			float ratio = Math.max( 0f, Math.min( 1f, current / (float)max ) );
			// 关键修复：原来直接把 0~1 的比例写进 scale.x，绿条被缩成不到 1px，
			// 看起来就是“血条只有黑底、没有绿色”。
			fg.scale.x = fgWidth * ratio;
			fg.hardlight( ratio <= 0.33f ? 0xFFE05252
					: ratio <= 0.66f ? 0xFFE0B050 : 0xFF55D66F );
			bg.visible = current > 0;
			fg.visible = current > 0;
		}

		/** 血条放在建筑可视顶部之上：水晶/投矛塔贴图比占地高 24px，基础塔高 8px。 */
		private float barOffset(){
			HomeBuilding.Type type = building.type;
			if (type == HomeBuilding.Type.CRYSTAL_TOWER || type == HomeBuilding.Type.SPEAR_TOWER
					|| type == HomeBuilding.Type.CANNON_TOWER){
				return 28f;
			}
			if (type == HomeBuilding.Type.TOWER){
				return 12f;
			}
			return 6f;
		}

		void destroy(){
			bg.killAndErase(); bg.destroy();
			fg.killAndErase(); fg.destroy();
		}
	}

	/**
	 * 家园防御战怪物（2026-11-24 家园战斗优化）。
	 * <p>数值全部来自 {@link HomeMonsterDef}（史莱姆除外，沿用旧公式，家园自设生物）；
	 * 行为统一挂 {@link HomeBehavior} 状态机（入场游荡 → 行进 → 战斗），
	 * 不保留内联即兴分支；支持远程抛射（投矛哥布林）、护盾（重盾手）与毒雾（腐败老鼠）。
	 */
	private class Monster implements HomeTrapBattle.Unit, com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd.Body {
		@Override public boolean crowdActive(){ return !dead; }
		@Override public boolean crowdAirborne(){ return false; }
		@Override public void crowdShift( float dx, float dy ){
			if (attackHold > 0f || status.paralyzed() || HomePath.blockedWorld( x + dx, y + dy )) return;
			x += dx;
			y += dy;
		}


		/** 近战接触距离（px），与士兵攻击距离余量一致。 */
		static final float MELEE_REACH = 14f;
		/** 毒雾再次施放冷却（秒），从雾完全消散后起算按 8 秒口径，施放时一次记满。 */
		static final float MIST_COOLDOWN = 8f;

		final Defense owner;
		final HomeMonsterDef def;
		/** A2：人机进攻方单位（玩家同款兵种 + 等级）；家园怪物为 null。 */
		final HomeTroop troop;
		final int level;
		float x, y;
		/** 炮塔预判用的上帧坐标与速度（px/秒）。 */
		float prevX, prevY, velX, velY;
		float hp, maxHp;
		float speed;
		/** 史莱姆旧公式固定伤害（def 怪按区间随机，不用此字段）。 */
		float damage;
		float attackCd;
		boolean dead;
		float deathTimer;

		HomeUnitArt art;
		Image sprite;
		ColorBlock hpBg, hpFg;
		/** 护盾条（重盾手进场盾 / 护盾转移，>0 时可见）；与士兵同口径 16×4 底 + 14×2 填充。 */
		ColorBlock shieldBg, shieldFg;
		/** 本体染色（腐败老鼠绿调，其余白色；受击闪红按通道相乘）。 */
		final int baseTint;

		/** 0=待机 1=移动 2=攻击 3=死亡 */
		int state = 0;
		float animT;
		float attackHold;
		float hurtTimer, lungeX, lungeY;
		float attackDirX, attackDirY;
		final HomeStatus status = new HomeStatus();

		/** v13 兵营革新：击杀经验是否已发放（死亡瞬间一次性结算）。 */
		boolean expAwarded;

		//*************************** 中毒（蛇的命中特性，2026-11-27） ***************************


		/** v12：建筑阻挡移动时的 A* 路点（直线可达时不用）。 */
		private final ArrayList<float[]> path = new ArrayList<>();
		private int pathIndex = 0;
		private float pathGoalX = Float.NaN, pathGoalY = Float.NaN;
		private float pathRecompute = 0f;

		//*************************** 护盾（重盾手特性） ***************************

		/** 进场护盾：索敌（战斗）期间存在，脱战消失。 */
		int shieldBase;
		/** 护盾转移获得的临时盾：命中友军 +2 点 / 4 秒，可叠加刷新，到期清零。 */
		int shieldTemp;
		float shieldTempTimer;

		//*************************** 毒雾（腐败老鼠特性） ***************************

		/** 毒雾冷却；<=0 且侦测到士兵时再次施放（进场立即施放一次）。 */
		float mistCd;

		//*************************** 行为状态机 ***************************

		private HomeBehavior behavior;
		private final MonsterWander wanderB = new MonsterWander();
		private final MonsterMarch marchB = new MonsterMarch();
		private final MonsterCombat combatB = new MonsterCombat();

		/** 行为切换：旧行为 exit 清理 → 新行为 enter 初始化（与士兵同一套约定）。 */
		void switchBehavior( HomeBehavior next ){
			if (behavior == next) return;
			if (behavior != null) behavior.exit();
			behavior = next;
			next.enter();
		}

		Monster( Defense owner, float x, float y, HomeMonsterDef def ){
			this.owner = owner;
			this.x = x;
			this.y = y;
			this.def = def;
			this.troop = null;
			this.level = 1;
			maxHp = hp = Math.round( def.hp * owner.monsterHealth );
			speed = def.speedCells * TILE;
			damage = 0f;
			attackCd = 0f;
			baseTint = def.poisonMist ? 0x9FE89F : 0xFFFFFF;
			initView();
			switchBehavior( wanderB );
		}

		/** 史莱姆：家园自设生物，沿用旧公式数值（40+wave*15 / 伤害 8+wave*2）。 */
		Monster( Defense owner, float x, float y, boolean slime, int wave ){
			this.owner = owner;
			this.x = x;
			this.y = y;
			this.def = null;
			this.troop = null;
			this.level = 1;
			maxHp = hp = Math.round( (40 + wave * 15) * owner.monsterHealth );
			speed = 18f + wave * 2f;
			damage = 8f + wave * 2f;
			attackCd = 0f;
			baseTint = 0xFFFFFF;
			initView();
			switchBehavior( wanderB );
		}

		/**
		 * A2：人机进攻方单位——玩家同款兵种（HomeTroop）+ 等级，数值与玩家兵种同口径，
		 * 再乘人机难度缩放（owner.monsterHealth / monsterDamage）。
		 */
		Monster( Defense owner, float x, float y, HomeTroop troop, int level ){
			this.owner = owner;
			this.x = x;
			this.y = y;
			this.def = null;
			this.troop = troop;
			this.level = Math.max( 1, level );
			maxHp = hp = Math.round( troop.effHp( this.level ) * owner.monsterHealth );
			speed = troop.effSpeedPx( this.level );
			damage = 0f;
			attackCd = 0f;
			baseTint = 0xFFFFFF;
			initView();
			switchBehavior( wanderB );
		}

		private void initView(){
			art = troop != null ? HomeUnitArt.forTroop( troop ) : (def == null ? HomeUnitArt.SLIME : artFor( def ));
			sprite = new Image( art.texture );
			//2026-11-28：原版像素素材强制 NEAREST，避免共享贴图被其他界面设成 LINEAR 后放大发糊
			sprite.texture.filter( Texture.NEAREST, Texture.NEAREST );
			sprite.scale.set( art.scale );
			setFrame( art.idle[0] );
			//2026-12-06：怪物本体进 Y-sort（按脚底 y 与建筑 / 士兵互相遮挡），血条盾条仍留在叠加层
			ysortLayer.add( sprite, () -> y );

			//2026-11-28：与士兵统一——16×4 深底 + 14×2 填充，盾条贴在血条下方
			hpBg = new ColorBlock( 16, 4, 0xFF161616 );
			hpFg = new ColorBlock( 14, 2, 0xFFE06060 );
			shieldBg = new ColorBlock( 16, 4, 0xFF161616 );
			shieldFg = new ColorBlock( 14, 2, 0xFF6FB6FF );
			shieldBg.visible = false;
			shieldFg.visible = false;
			defenseLayer.add( hpBg );
			defenseLayer.add( hpFg );
			defenseLayer.add( shieldBg );
			defenseLayer.add( shieldFg );
			sync();
		}

		/** 定义表 → 切帧表（复用主游戏 sprite，无新美术）。 */
		private HomeUnitArt artFor( HomeMonsterDef d ){
			switch (d){
				case GNOLL: return HomeUnitArt.GNOLL;
				case CRAB: return HomeUnitArt.CRAB;
				case SHIELD_BEARER: return HomeUnitArt.GNOLL_SHIELD_BEARER;
				case SNOW_SPEAR_GOBLIN: return HomeUnitArt.SNOW_SPEAR_GOBLIN;
				case CORRUPT_RAT: return HomeUnitArt.RAT;
				default: return HomeUnitArt.RAT;
			}
		}

		void update( float dt ){
			if (dead) return;
			attackCd -= dt;
			hurtTimer -= dt;
			boolean paralyzed = status.paralyzed();
			status.update( dt, (type, amount, source) -> {
				if (owner != null){
					if (source instanceof Soldier) owner.recordMonsterHit( this, (Soldier)source );
					if (type == HomeDamage.POISON) owner.floatTexts.add( new FloatText( x, y - 16f, "-" + Math.round( amount ), 0x66E066 ) );
				}
				takeDamage( amount, type );
				return !dead;
			} );
			if (dead) return;
			if (paralyzed){
				velX = velY = lungeX = lungeY = 0f;
				sync();
				return;
			}
			//临时护盾到期清零
			if (shieldTempTimer > 0f){
				shieldTempTimer -= dt;
				if (shieldTempTimer <= 0f) shieldTemp = 0;
			}
			//毒雾冷却：冷却结束且侦测到士兵时再次施放
			if (def != null && def.poisonMist){
				mistCd -= dt;
				if (mistCd <= 0f && nearestSoldier( detectRangePx() ) != null){
					castMist();
				}
			}
			lungeX = lungeY = 0f;

			// 攻击动画期间不移动也不重复索敌，播完再回行为状态机
			if (attackHold > 0f){
				attackHold -= dt;
				lungeX = attackDirX * 3f;
				lungeY = attackDirY * 3f;
				if (attackHold <= 0f){
					attackHold = 0f;
					state = 0;
					animT = 0f;
					lungeX = lungeY = 0f;
				}
				animate( dt );
				sync();
				return;
			}

			behavior.update( dt );
			animate( dt );
			sync();
		}

		//*************************** 行为实现 ***************************

		/** 入场游荡：边缘进场短促热身；腐败老鼠进场立即施放毒雾。 */
		private class MonsterWander implements HomeBehavior {

			float timer;
			float wx, wy;

			public UnitState state(){ return UnitState.WANDER; }

			public void enter(){
				timer = 0.6f + Random.Float() * 0.6f;
				float a = Random.Float() * (float)Math.PI * 2f;
				float r = 10f + Random.Float() * 16f;
				wx = x + (float)Math.cos( a ) * r;
				wy = y + (float)Math.sin( a ) * r;
				if (def != null && def.poisonMist){
					castMist();
				}
			}

			public void exit(){}

			public void update( float dt ){
				timer -= dt;
				if (moveToward( wx, wy, dt )){
					state = 1;
				} else {
					state = 0;
				}
				if (timer <= 0f){
					switchBehavior( marchB );
				}
			}
		}

		/** 行进：侦测范围内发现士兵即转战斗；否则朝最近建筑贴进拆家。 */
		private class MonsterMarch implements HomeBehavior {

			public UnitState state(){ return UnitState.MOVE; }
			public void enter(){}
			public void exit(){}

			public void update( float dt ){
				Soldier s = nearestSoldier( detectRangePx() );
				if (s != null){
					switchBehavior( combatB );
					return;
				}
				HomeBuilding contact = (troop == null || troop.targetsGround()) ? nearestBuilding() : null;
				if (contact == null){
					//建筑全毁或该兵种不攻击地面建筑：原地待机
					state = 0;
					return;
				}
				float d = distanceToBuilding( contact );
				if (d <= 12f){
					// 城墙/建筑优先阻挡：贴住建筑时先拆建筑，避免穿墙追守卫
					sprite.flipHorizontal = contact.centerWorldX() < x;
					if (attackCd <= 0f){
						owner.damage( contact, rollDamage() );
						attackCd = attackInterval();
						beginAttack( contact.centerWorldX(), contact.centerWorldY() );
					} else {
						state = 0;
					}
				} else {
					float cx = Math.max( contact.worldX(), Math.min( x, contact.worldX() + contact.worldW() ) );
					float cy = Math.max( contact.worldY(), Math.min( y, contact.worldY() + contact.worldH() ) );
					if (moveToward( cx, cy, dt )){
						state = 1;
					} else {
						state = 0;
					}
				}
			}
		}

		/**
		 * 战斗：攻击侦测到的士兵。
		 * 近战怪贴身挥击；远程怪（投矛哥布林）射程内停步抛射、贴身切近战、射程外行进；
		 * 重盾手进入战斗即获得进场护盾，脱战（丢失目标）消失。
		 */
		private class MonsterCombat implements HomeBehavior {

			public UnitState state(){ return UnitState.ATTACK; }

			public void enter(){
				if (troop != null){
					//A2：人机兵种的进场护盾与玩家兵种同口径（持盾骷髅 / 地精盾卫）
					if (troop.trait == HomeTroop.Trait.SHIELD_SKELETON){
						shieldBase = troop.effShieldHp( level );
					} else if (troop.trait == HomeTroop.Trait.SHIELD_BEARER){
						shieldBase = troop.lockShield( false, level );
					}
				} else if (def != null && def.shield > 0){
					shieldBase = def.shield;
				}
			}

			public void exit(){
				//脱战：进场护盾消失（护盾转移的临时盾走独立计时）
				shieldBase = 0;
			}

			public void update( float dt ){
				Soldier s = nearestSoldier( detectRangePx() + 8f );
				if (s == null){
					switchBehavior( marchB );
					return;
				}
				float d = (float)Math.hypot( s.x - x, s.y - y );
				if (d <= MELEE_REACH){
					//贴身：近战（远程怪也切近战口径）
					sprite.flipHorizontal = s.x < x;
					if (attackCd <= 0f){
						//v13：近战地面攻击（供蛇的"对步兵闪避"判定）
						owner.damageSoldier( s, rollDamage(), HomeDamage.PHYSICAL, true );
						playSfx( Assets.Sounds.HIT, 0.7f, 0.85f + Random.Float() * 0.1f );
						attackCd = attackInterval();
						beginAttack( s.x, s.y );
						onHitGrantShield();
					} else {
						state = 0;
					}
				} else if (ranged() && d <= attackRangePx()){
					//射程内停步抛射：弧线弹道，不受单位阻挡（弹道层天然无视重叠）
					sprite.flipHorizontal = s.x < x;
					if (attackCd <= 0f){
						throwSpear( s );
						playSfx( Assets.Sounds.ATK_CROSSBOW, 0.6f, 0.75f + Random.Float() * 0.1f );
						attackCd = attackInterval();
						beginAttack( s.x, s.y );
					} else {
						state = 0;
					}
				} else {
					if (moveToward( s.x, s.y, dt )){
						state = 1;
					} else {
						state = 0;
					}
				}
			}
		}

		//*************************** 特性 ***************************

		/**
		 * 重盾手命中特性：1 格（16px）内友军怪物（含自身）+2 点临时护盾，
		 * 持续 4 秒，可叠加刷新（原版 4 回合按秒适配）。
		 */
		void onHitGrantShield(){
			for (Monster m : owner.monsters){
				if (m.dead) continue;
				if ((float)Math.hypot( m.x - x, m.y - y ) <= 16f){
					m.shieldTemp += 2;
					m.shieldTempTimer = 4f;
				}
			}
		}

		/** 腐败老鼠施放毒雾：雾固定在施放位置，生命周期独立于施放者。 */
		void castMist(){
			owner.mists.add( new PoisonMist( x, y ) );
			//雾总时长（扩散 3s + 满径 5s）+ 冷却 8s，一次记满
			mistCd = PoisonMist.LIFE + MIST_COOLDOWN;
		}

		/** 投矛哥布林抛射：弧线弹道飞向士兵（投矛 1~8），不受单位阻挡。 */
		void throwSpear( Soldier s ){
			float dist = (float)Math.hypot( s.x - x, s.y - y );
			int dmg = troop != null ? rollDamage()
					: Math.round( Random.Int( def.rangedMin, def.rangedMax + 1 ) * owner.monsterDamage );
			projectiles.add( new Projectile( x, y - 10f, s, dmg, 220f, true, 0xFFFFFFFF, 0.35f * dist ) );
		}

		//*************************** 数值辅助 ***************************

		boolean ranged(){ return troop != null ? troop.ranged() : (def != null && def.ranged()); }

		/**
		 * 是否为"步兵单位"（2026-11-27 兵营革新口径，[PVP-REUSE]）：
		 * 敌方近战地面兵种单位（含敌方近战怪），不含远程怪/箭塔。
		 * 当前防守波次所有怪都在地面上，按"是否远程"区分：远程怪 = 投矛哥布林。
		 */
		boolean isMeleeGroundUnit(){
			return !ranged() && (troop == null || !troop.airborne());
		}

		/** 施加中毒：持续 time 秒，每秒 1 点（已在毒上则刷新为剩余时间的较大值）。 */
		void applyPoison( float time, Soldier source ){
			status.apply( HomeStatus.Type.POISON, time, 1f, source );
		}

		float detectRangePx(){ return troop != null ? troop.detectRangePx() : (def != null ? def.detectCells * TILE : 58f); }

		float attackRangePx(){ return troop != null ? troop.attackRangePx() : (ranged() ? def.rangeCells * TILE : 0f); }

		float attackInterval(){ return troop != null ? troop.rollAttackInterval() : (def != null ? def.attackInterval : 1f); }

		/** 伤害随机：人机兵种按玩家兵种等级区间，def 怪按原版区间，史莱姆用旧公式固定值。 */
		int rollDamage(){
			float base;
			if (troop != null){
				base = Random.Int( troop.effMinDamage( level ), troop.effMaxDamage( level ) + 1 );
			} else {
				base = def == null ? damage : Random.Int( def.dmgMin, def.dmgMax + 1 );
			}
			return Math.round( base * owner.monsterDamage );
		}

		//*************************** 表现 ***************************

		/** 开始一次攻击：锁定朝向、前冲，播放主游戏对应的 attack 帧序列。 */
		void beginAttack( float tx, float ty ){
			state = 2;
			attackHold = art.attackDuration();
			animT = 0f;
			float dx = tx - x, dy = ty - y;
			float d = (float)Math.hypot( dx, dy );
			if (d > 0.1f){
				attackDirX = dx / d;
				attackDirY = dy / d;
				lungeX = attackDirX * 3f;
				lungeY = attackDirY * 3f;
			} else {
				attackDirX = attackDirY = 0f;
			}
		}

		void animate( float dt ){
			if (state == 2){
				int step = (int)((art.attackDuration() - attackHold) * art.attackFps);
				step = Math.max( 0, Math.min( step, art.attack.length - 1 ) );
				setFrame( art.attack[step] );
			} else if (state == 1){
				animT += dt;
				int step = ((int)(animT * art.runFps)) % art.run.length;
				setFrame( art.run[step] );
			} else {
				animT += dt;
				int step = ((int)(animT * art.idleFps)) % art.idle.length;
				setFrame( art.idle[step] );
			}
			//本体染色（腐败老鼠绿调）与受击闪红按通道相乘
			float f = hurtTimer > 0f ? 0.5f : 1f;
			int r = (baseTint >> 16) & 0xFF;
			int g = Math.round( ((baseTint >> 8) & 0xFF) * f );
			int b = Math.round( (baseTint & 0xFF) * f );
			sprite.hardlight( (r << 16) | (g << 8) | b );
		}

		void setFrame( int frame ){
			if (art.film().get( frame ) != null){
				sprite.frame( art.film().get( frame ) );
			}
		}

		/**
		 * 统一承伤入口：先扣临时盾（护盾转移），再扣进场盾（重盾手），
		 * 最后扣血；破盾不消失（只是失去减免），血量归零即死亡。
		 */
		void takeDamage( float dmg, HomeDamage type ){
			int d = Math.max( 0, Math.round( dmg ) );
			if (d <= 0 || dead) return;
			if (!type.bypassesShield() && shieldTemp > 0){
				int a = Math.min( shieldTemp, d );
				shieldTemp -= a;
				d -= a;
			}
			if (!type.bypassesShield() && d > 0 && shieldBase > 0){
				int a = Math.min( shieldBase, d );
				shieldBase -= a;
				d -= a;
			}
			if (d > 0){
				hp -= d;
				hurt();
				if (hp <= 0){
					dead = true;
					status.clear();
				}
			}
		}

		@Override public float centerX(){ return x; }
		@Override public float centerY(){ return y; }
		@Override public boolean trapAlive(){ return !dead; }
		@Override public boolean trapEnemy(){ return true; }

		@Override
		public void trapDamage( int amount, HomeDamage type ){
			takeDamage( amount, type );
			if (!dead && type == HomeDamage.POISON) status.markPoisonGasExposure();
		}

		@Override
		public void trapTeleport( float x, float y ){
			this.x = prevX = x;
			this.y = prevY = y;
			velX = velY = 0f;
			attackHold = lungeX = lungeY = 0f;
			sync();
		}

		void hurt(){
			hurtTimer = 0.12f;
		}

		/** 破损水晶塔激光减速；重复命中取更强的减速并刷新持续时间。 */
		void slow( float pct, float time ){
			status.apply( HomeStatus.Type.SLOW, time, pct, null );
		}

		void beginDeath(){
			state = 3;
			playSfx( Assets.Sounds.HIT_STRONG, 0.7f, 0.8f );
			deathTimer = art.dieDuration() + 0.25f;
			hpBg.visible = false;
			hpFg.visible = false;
			shieldBg.visible = false;
			shieldFg.visible = false;
		}

		void updateDeath( float dt ){
			deathTimer -= dt;
			float total = art.dieDuration() + 0.25f;
			float elapsed = total - Math.max( 0f, deathTimer );
			int step = Math.min( (int)(elapsed * art.dieFps), art.die.length - 1 );
			setFrame( art.die[step] );
			if (elapsed > art.dieDuration()){
				sprite.alpha( Math.max( 0f, 1f - (elapsed - art.dieDuration()) / 0.25f ) );
			}
			sync();
		}

		/** 朝目标移动；返回是否真的在移动。建筑阻挡时走 A* 路点。 */
		boolean moveToward( float tx, float ty, float dt ){
			float dx = tx - x, dy = ty - y;
			float len = (float)Math.hypot( dx, dy );
			if (len <= 1f){
				path.clear();
				pathIndex = 0;
				return false;
			}
			float speedPx = speed * status.speedMultiplier();

			if (HomePath.straightClear( x, y, tx, ty )){
				path.clear();
				pathIndex = 0;
				sprite.flipHorizontal = dx < 0;
				x += dx / len * speedPx * dt;
				y += dy / len * speedPx * dt;
				return true;
			}

			pathRecompute -= dt;
			boolean needPath = path.isEmpty() || pathIndex >= path.size()
					|| Math.hypot( tx - pathGoalX, ty - pathGoalY ) > 16f;
			if (needPath && pathRecompute <= 0f){
				path.clear();
				path.addAll( HomePath.findPath( x, y, tx, ty ) );
				pathIndex = 0;
				pathGoalX = tx;
				pathGoalY = ty;
				pathRecompute = 0.35f;
			}

			if (!path.isEmpty() && pathIndex < path.size()){
				float[] wp = path.get( pathIndex );
				float wdx = wp[0] - x, wdy = wp[1] - y;
				float wl = (float)Math.hypot( wdx, wdy );
				if (wl <= 3f){
					pathIndex++;
					if (pathIndex >= path.size()){
						path.clear();
						return false;
					}
					wp = path.get( pathIndex );
					wdx = wp[0] - x;
					wdy = wp[1] - y;
					wl = (float)Math.hypot( wdx, wdy );
				}
				sprite.flipHorizontal = wdx < 0;
				float step = Math.min( wl, speedPx * dt );
				x += wdx / wl * step;
				y += wdy / wl * step;
				return true;
			}

			//寻路失败兜底：保持旧直线行为，避免怪物原地冻结
			sprite.flipHorizontal = dx < 0;
			x += dx / len * speedPx * dt;
			y += dy / len * speedPx * dt;
			return true;
		}

		Soldier nearestSoldier( float maxDist ){
			if (troop != null && !troop.targetsUnits()) return null;
			Soldier best = null;
			float bestDistanceSquared = maxDist * maxDist;
			for (Soldier g : soldiers){
				if (g.dead) continue;
				if (troop != null ? !troop.canTarget( g.troop ) : g.troop.airborne()) continue;
				float dx = g.x - x, dy = g.y - y;
				float distanceSquared = dx * dx + dy * dy;
				if (distanceSquared < bestDistanceSquared
						&& HomeVision.hasMonsterLine( x, y, g.x, g.y, maxDist, owner.walkableAreas )){
					bestDistanceSquared = distanceSquared;
					best = g;
				}
			}
			return best;
		}

		HomeBuilding nearestBuilding(){
			HomeBuilding best = null;
			float bestD = Float.MAX_VALUE;
			for (HomeBuilding hb : HomeData.buildings()){
				if (owner.hp.getOrDefault( hb, 0 ) <= 0) continue;
				float d = distanceToBuilding( hb );
				if (d < bestD){
					bestD = d;
					best = hb;
				}
			}
			return best;
		}

		float distanceToBuilding( HomeBuilding hb ){
			float cx = Math.max( hb.worldX(), Math.min( x, hb.worldX() + hb.worldW() ) );
			float cy = Math.max( hb.worldY(), Math.min( y, hb.worldY() + hb.worldH() ) );
			return (float)Math.hypot( x - cx, y - cy );
		}

		void sync(){
			//按角色内容中心定位（与士兵一致，投矛哥布林宽帧必须用 anchorX）
			float sx = x - art.anchorX * art.scale + lungeX;
			float sy = y - art.frameH * art.scale + lungeY;
			sprite.x = Math.round( sx );
			sprite.y = Math.round( sy );
			hpBg.visible = hpFg.visible = !dead && hp < maxHp;
			hpBg.x = Math.round( x - 8f );
			hpBg.y = Math.round( sy - 14f );
			hpFg.x = hpBg.x + 1f;
			hpFg.y = hpBg.y + 1f;
			hpFg.scale.x = 14f * Math.max( 0f, Math.min( 1f, hp / maxHp ) );
			int shield = shieldBase + shieldTemp;
			boolean showShield = shield > 0 && !dead;
			shieldBg.visible = showShield;
			shieldFg.visible = showShield;
			if (showShield){
				shieldBg.x = hpBg.x;
				shieldBg.y = hpBg.y + 5f;
				shieldFg.x = shieldBg.x + 1f;
				shieldFg.y = shieldBg.y + 1f;
				shieldFg.scale.x = 14f * Math.max( 0f, Math.min( 1f, shield / 12f ) );
			}
		}

		void destroy(){
			sprite.killAndErase();
			sprite.destroy();
			hpBg.killAndErase();
			hpBg.destroy();
			hpFg.killAndErase();
			hpFg.destroy();
			shieldBg.killAndErase();
			shieldBg.destroy();
			shieldFg.killAndErase();
			shieldFg.destroy();
		}
	}

	/**
	 * 腐败老鼠毒雾（2026-11-24 家园战斗优化）。
	 * <p>施放位置固定：3 秒内线性扩散至 2.5 格 → 满径持续 5 秒 → 消散；
	 * 雾内士兵每 0.5 秒受 1 点毒伤（走 {@code damageSoldierRaw} 毒伤通道，不享受物理减伤）；
	 * 对建筑/塔无效；施放者死亡不影响雾的剩余生命周期。
	 */
	private class PoisonMist {

		static final float SPREAD_T = 3f;
		static final float FULL_T = 5f;
		static final float LIFE = SPREAD_T + FULL_T;
		/** 满径半径：2.5 格。 */
		static final float MAX_R = 2.5f * TILE;
		static final float TICK = 0.5f;
		static final int POISON_DMG = 1;

		final float cx, cy;
		float t;
		float tickAcc;
		final Image[] puffs;

		PoisonMist( float cx, float cy ){
			this.cx = cx;
			this.cy = cy;
			t = 0f;
			tickAcc = 0f;
			puffs = new Image[3];
			for (int i = 0; i < puffs.length; i++){
				Image p = new Image( "sprites/elfdefense/fx_boom.png" );
				p.origin.set( p.width / 2f, p.height / 2f );
				//复用爆炸光晕贴图染绿色当雾团，无新美术
				p.hardlight( 0x5ACC3D );
				p.alpha( 0f );
				defenseLayer.add( p );
				puffs[i] = p;
			}
			sync();
		}

		/** 当前半径（px），扩散期线性增长。 */
		float radius(){
			return MAX_R * Math.min( 1f, t / SPREAD_T );
		}

		boolean update( float dt ){
			t += dt;
			tickAcc += dt;
			while (tickAcc >= TICK){
				tickAcc -= TICK;
				if (defense == null) continue;
				for (Soldier s : soldiers){
					if (s.dead) continue;
					if ((float)Math.hypot( s.x - cx, s.y - cy ) <= radius() + 6f){
						s.trapDamage( POISON_DMG, HomeDamage.POISON );
						defense.floatTexts.add( new FloatText( s.x, s.y - 16f, "-" + POISON_DMG, 0x66E066 ) );
					}
				}
			}
			sync();
			return t < LIFE;
		}

		void sync(){
			float r = radius();
			//首尾各 0.8s 淡入淡出
			float fade = Math.max( 0f, Math.min( 1f, Math.min( t / 0.8f, (LIFE - t) / 0.8f ) ) );
			float[] ox = { 0f, -r * 0.45f, r * 0.4f };
			float[] oy = { 0f, -r * 0.3f, r * 0.35f };
			for (int i = 0; i < puffs.length; i++){
				Image p = puffs[i];
				p.x = cx + ox[i] - p.width / 2f;
				p.y = cy + oy[i] - p.height / 2f;
				p.scale.set( Math.max( 0.2f, r / 14f ) * (i == 0 ? 1.15f : 0.85f) );
				p.alpha( 0.30f * fade );
			}
		}

		void destroy(){
			for (Image p : puffs){
				p.killAndErase();
				p.destroy();
			}
		}
	}

	/** 战斗飘字：短生命伤害数字，向上漂移淡出（毒伤绿字等）。 */
	private class FloatText {

		final RenderedText text;
		float life = 0.8f;

		FloatText( float x, float y, String s, int color ){
			text = new RenderedText( s, 7 );
			text.hardlight( color );
			text.x = Math.round( x - text.width() / 2f );
			text.y = Math.round( y );
			defenseLayer.add( text );
		}

		boolean update( float dt ){
			life -= dt;
			text.y -= 14f * dt;
			text.alpha( Math.max( 0f, life / 0.8f ) );
			return life > 0f;
		}

		void destroy(){
			text.killAndErase();
			text.destroy();
		}
	}

	//******************************** 常驻单位（兵营训练） ********************************

	/**
	 * 常驻士兵。
	 * <p>2026-11-23 家园革新：士兵不再只在防御战期间临时生成，而是常驻地图。
	 * 非战斗状态在所属兵营附近游荡，战斗状态自动索敌，玩家还可以点选后下达移动指令。
	 * <p>2026-11-24 单位操作系统重构：行为逻辑收敛为 {@link HomeBehavior} 状态机，
	 * 全部指令（选中/取消/移动/框选/打断）经 {@link HomeUnitOps} 统一分发。
	 * 行为切换（含玩家指令打断）统一走「旧行为 exit 清理 → 新行为 enter」。
	 */
	private class Soldier extends Group implements HomeUnit, HomeTrapBattle.Unit,
			com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd.Body {
		@Override public boolean crowdActive(){ return !dead; }
		@Override public boolean crowdAirborne(){ return troop.airborne(); }
		@Override public void crowdShift( float dx, float dy ){
			float nx = x + dx, ny = y + dy;
			if (attackHold > 0f || status.paralyzed() || nx < 4f || ny < 4f || nx >= MAP_PX - 4f || ny >= MAP_PX - 4f
					|| (!troop.airborne() && HomePath.blockedWorld( nx, ny ))) return;
			x = nx;
			y = ny;
		}

		final HomeTroopRecovery recovery = new HomeTroopRecovery();

		final HomeTroop troop;
		/**
		 * v13 兵营革新：绑定的单位实例（存档里的 key/level/xp）。
		 * 等级/经验以实例为准，本类镜像 level 供折算属性；阵亡时按实例移除存档。
		 */
		final HomeData.TroopUnit unit;
		final HomeFlySplit flySplit;
		int ammo;
		int level;
		float x, y;
		float hp, maxHp;
		boolean dead;
		float deathTimer;

		//*************************** 兵种特性实例状态（[PVP-REUSE]） ***************************

		final HomeRonin ronin = new HomeRonin();

		/**
		 * 护盾值（先扣护盾后扣血）。
		 * 柴狼重盾手：索敌锁定获得的护盾，脱战清空；
		 * 骷髅盾牌兵：常驻盾池，碎后本场失效，战斗结束回满。
		 */
		int shield;
		/** 盾池上限（0 = 无盾池，盾条不显示）；血条下方盾条按它折算比例。 */
		int shieldMax;
		/** 柴狼重盾手：护盾破碎后的冷却（秒），>0 时不重新获得护盾（瞬态状态不存档）。 */
		float shieldBreakCd;
		final HomeStatus status = new HomeStatus();

		/** 所属兵营中心（游荡锚点）。 */
		float homeX, homeY;
		/** 2026-11-25：所属兵营实例；兵营被拆后自动改派到其他兵营。 */
		HomeBuilding homeBuilding;
		long garrisonRetryAt;
		boolean enteredGarrison;

		/** 携带的肉：0 无，1 猪肉，2 牛肉。 */
		int carrying;
		HomeLivestock.Type carryingType;

		/** 玩家指派猎杀的牲畜（由 HuntBehavior 消费，被打断时在 exit 清空）。 */
		HomeLivestock prey;

		/** 游荡目标点；wanderMoving = 是否正在走向目标，false 时原地停留。 */
		float wanderX, wanderY;
		boolean wanderMoving;
		/** 到点后的随机停留计时（秒）。 */
		float wanderPauseTimer;
		/** 游荡卡住计时（秒）：目标不可达/长时间走不到时放弃换点，避免原地抖动。 */
		float wanderStuckTimer;

		/** 贴图表（盾牌兵碎盾后换成无盾骷髅，故非 final）。 */
		HomeUnitArt art;
		final Image sprite;
		/** 2026-11-25：选中时显示的攻击范围圈（跟随单位移动）。 */
		final RangeRing rangeRing;
		final ColorBlock hpBg, hpFg;
		/** 血条下方的盾条（2026-11-28：骷髅盾牌兵/柴狼护盾共用，无盾时隐藏）。 */
		final ColorBlock shieldBg, shieldFg;
		/** 选中高亮环（选中时可见） */
		final Image selectRing;
		/** 携带肉图标 + 数量（2026-11-25）。 */
		final Image carryIcon;
		final RenderedTextBlock carryText;

		/** 当前是否在移动（动画用，由行为每帧标记）。 */
		boolean moving;
		/** 是否在玩家选中集合中（由 HomeUnitOps 回调维护）。 */
		boolean selected;
		float animT;
		float attackHold;
		float attackCd;
		float stationaryTime;
		float hurtTimer, lungeX, lungeY;
		float attackDirX, attackDirY;

		/** 骷髅自爆兵引信进度 0~1：>0 时本体由白渐红（由 BombBehavior 写入，animate 消费）。 */
		float bombGlow;

		/** v12：建筑阻挡移动时的 A* 路点（直线可达时不用）。 */
		private final ArrayList<float[]> path = new ArrayList<>();
		private int pathIndex = 0;
		private float pathGoalX = Float.NaN, pathGoalY = Float.NaN;
		private float pathRecompute = 0f;

		//*************************** 行为状态机 ***************************

		/** 当前行为。 */
		private HomeBehavior behavior;
		private final WanderBehavior wanderB = new WanderBehavior();
		private final MoveBehavior moveB = new MoveBehavior();
		private final GarrisonBehavior garrisonB = new GarrisonBehavior();
		private final CombatBehavior combatB = new CombatBehavior();
		private final HuntBehavior huntB = new HuntBehavior();
		private final DeliverMeatBehavior deliverB = new DeliverMeatBehavior();
		private final BombBehavior bombB = new BombBehavior();
		private final BombNodeBehavior bombNodeB = new BombNodeBehavior();

		/** 行为切换：旧行为 exit 清理 → 新行为 enter 初始化（玩家指令打断同样走这里）。 */
		void switchBehavior( HomeBehavior next ){
			if (behavior == next) return;
			if (behavior != null) behavior.exit();
			clearPath();
			behavior = next;
			next.enter();
		}

		/** 防御战激活时范围内的最近怪物（无战斗则 null）。 */
		private Monster defenseTarget;
		private float defenseRetargetIn;
		private float secondsMoving;
		private Runnable pendingArrow;
		/** DM-200 三连发（瞬态，2026-12-10）：剩余补发子弹数 / 下一发间隔 / 补发目标。 */
		private int burstLeft;
		private float burstTimer;
		private Monster burstTarget;
		private float heroHpDebt;

		Monster combatTarget(){
			if (defense == null || !defense.active){
				defenseTarget = null;
				defenseRetargetIn = 0f;
				return null;
			}
			if (defenseRetargetIn <= 0f || (defenseTarget != null
					&& (defenseTarget.dead || !defense.monsters.contains( defenseTarget )))){
				defenseTarget = nearestReachableMonster();
				defenseRetargetIn = Random.Float( 0.4f, 0.6f );
			}
			return defenseTarget;
		}

		/**
		 * 战斗索敌入口（[PVP-REUSE]）：敌方建筑目标优先（建筑 35 护盾与优先攻击的判定挂这里），
		 * 当前防守波次无敌方建筑 → 退化为普通索敌。接入攻打玩家基地后在此插入建筑扫描。
		 * <p>骷髅自爆兵只索敌建筑（用户口径 2026-11-28），当前没有建筑目标 → 恒 null，遇怪不出手。
		 */
		Monster findCombatTarget(){
			if (!troop.targetsUnits()) return null;
			return combatTarget();
		}

		/**
		 * 骷髅自爆兵的建筑索敌（[PVP-REUSE]）：敌方建筑系统尚未接入，恒返回 null。
		 * 接入攻打玩家基地后在此返回最近的敌方建筑坐标（{x, y}）。
		 */
		float[] buildingTarget(){
			return null;
		}

		Soldier( HomeTroop troop, float x, float y, HomeData.TroopUnit unit ){
			this( troop, x, y, unit != null ? unit : HomeData.registerTroopUnit( troop ), 1, null );
		}

		Soldier( HomeTroop troop, float x, float y, HomeData.TroopUnit unit, int level, HomeFlySplit flySplit ){
			this.troop = troop;
			this.unit = unit;
			this.flySplit = flySplit;
			this.level = unit == null ? level : unit.level;
			ammo = troop.maxAmmo( this.level );
			this.x = x;
			this.y = y;
			this.homeX = x;
			this.homeY = y;
			//按等级折算初始属性（新训单位为 1 级 = 基础值）
			this.maxHp = this.hp = troop.effHp( this.level );
			//骷髅盾牌兵常驻盾池；柴狼的盾由索敌锁定获得，这里只登记盾条显示上限
			this.shield = troop.effShieldHp( this.level );
			this.shieldMax = troop.trait == HomeTroop.Trait.SHIELD_BEARER
					? troop.lockShield( false, this.level ) : troop.effShieldHp( this.level );
			this.shieldBreakCd = 0f;
			this.attackCd = 0f;
			this.behavior = wanderB;

			art = HomeUnitArt.forTroop( troop );

			//攻击范围圈放在单位贴图下方（选中时可见）
			rangeRing = new RangeRing();
			add( rangeRing );

			sprite = new Image( art.texture );
			//原版像素兵种用 NEAREST；精灵保卫战手绘素材保持线性过滤
			sprite.texture.filter( art.smoothArt() ? Texture.LINEAR : Texture.NEAREST,
					art.smoothArt() ? Texture.LINEAR : Texture.NEAREST );
			sprite.scale.set( art.scale );
			setFrame( art.idle[0] );
			sprite.hardlight( 0xFFFFFF );
			add( sprite );

			//2026-11-28：所有单位统一加高加边框的血条 16×4（内 14×2），下面接盾条
			hpBg = new ColorBlock( 16, 4, 0xFF161616 );
			hpFg = new ColorBlock( 14, 2, 0xFF6FD36F );
			shieldBg = new ColorBlock( 16, 4, 0xFF161616 );
			shieldFg = new ColorBlock( 14, 2, 0xFF6FB6FF );
			shieldBg.visible = false;
			shieldFg.visible = false;
			add( hpBg );
			add( hpFg );
			add( shieldBg );
			add( shieldFg );

			//选中高亮环（脚下椭圆环，选中时可见）
			selectRing = new Image( "sprites/home/select_ring.png" );
			selectRing.visible = false;
			add( selectRing );

			//携带肉图标 + 数量（猪=1 / 牛=2）
			carryIcon = new Image( "environment/home_material_food.png" );
			carryIcon.frame( 0, 0, HomeResourceArt.CROP_W, HomeResourceArt.CROP_H );
			carryIcon.scale.set( 0.4f );
			carryIcon.visible = false;
			add( carryIcon );

			carryText = renderTextBlock( "", 8 );
			carryText.hardlight( 0xFFFFFF );
			carryText.visible = false;
			carryText.camera = Camera.main;
			add( carryText );

			sync();
		}

		void update( float dt ){
			if (dead) return;
			if (usesRonin()) ronin.update( dt, hasNearbyAlly() );
			boolean paralyzed = status.paralyzed();
			if (defense != null) status.update( dt, (type, amount, source) -> {
				defense.damageSoldier( this, amount, type, false, false );
				return !dead;
			} );
			if (flySplit != null && defense != null){
				defense.damageSoldierRaw( this, flySplit.decayDamage( dt ) );
			}
			if (dead) return;
			defenseRetargetIn -= dt;
			if (defense != null && defense.active) hp = recovery.update( troop, inWater(), hp, maxHp, dt );
			attackCd -= dt;
			hurtTimer -= dt;
			//柴狼护盾破碎冷却（瞬态状态不存档）
			if (shieldBreakCd > 0f) shieldBreakCd -= dt;
			moving = false;

			//DM-200 三连发（2026-12-10）：首发随攻击动画打出后，剩余子弹按 0.15 秒间隔补发；
			//被麻痹或目标死亡立即终止
			if (burstLeft > 0){
				if (paralyzed || burstTarget == null || burstTarget.dead){
					burstLeft = 0;
					burstTarget = null;
				} else {
					burstTimer -= dt;
					if (burstTimer <= 0f){
						burstTimer = HomeTroop.DM200_BURST_INTERVAL;
						burstLeft--;
						fireDm200Bullet();
					}
				}
			}

			//攻击硬直（挥击动画）为全局覆盖层：玩家指令可通过 commandMove 立即打断
			if (attackHold > 0f){
				secondsMoving = 0f;
				attackHold -= dt;
				if (pendingArrow != null && attackHold <= art.attackDuration() - Math.min( 0.28f, art.attackDuration() * 0.55f )){
					Runnable release = pendingArrow;
					pendingArrow = null;
					release.run();
				}
				lungeX = attackDirX * 2.5f;
				lungeY = attackDirY * 2.5f;
				if (attackHold <= 0f){
					attackHold = 0f;
					lungeX = lungeY = 0f;
				}
				animate( dt );
				sync();
				return;
			}
			lungeX = lungeY = 0f;

			if (!paralyzed) behavior.update( dt );
			if (troop.airborne()) secondsMoving = moving ? Math.min( 1f, secondsMoving + dt ) : 0f;
			if (troop == HomeTroop.ARCHER) stationaryTime = moving ? 0f : stationaryTime + dt;

			animate( dt );
			sync();
		}

		//*************************** 行为实现 ***************************

		/** 空闲游荡：在兵营附近随机走动；防御战激活且侦测到怪物时转战斗。 */
		private class WanderBehavior implements HomeBehavior {

			public UnitState state(){ return UnitState.WANDER; }
			public void enter(){}
			public void exit(){}

			public void update( float dt ){
				if (defense == null || !defense.active) return;
				//骷髅自爆兵：只认敌方建筑，没有建筑就继续游荡
				if (troop.trait == HomeTroop.Trait.SKELETON_BOMBER){
					float[] bt = buildingTarget();
					if (bt != null){
						bombB.tx = bt[0];
						bombB.ty = bt[1];
						switchBehavior( bombB );
						return;
					}
					moving = wander( dt );
					return;
				}
				Monster target = findCombatTarget();
				if (target != null){
					switchBehavior( combatB );
					return;
				}
				moving = wander( dt );
			}
		}

		private void orderGarrison( HomeBuilding building, int[] cell, boolean automatic ){
			attackHold = 0f;
			pendingArrow = null;
			burstLeft = 0;
			burstTarget = null;
			lungeX = lungeY = 0f;
			prey = null;
			switchBehavior( garrisonB );
			clearPath();
			garrisonB.destination = building;
			garrisonB.automatic = automatic;
			garrisonB.targetX = cell[0] * TILE + TILE / 2f;
			garrisonB.targetY = cell[1] * TILE + TILE / 2f;
			garrisonB.buildingX = building.x;
			garrisonB.buildingY = building.y;
			garrisonB.stalled = 0f;
		}

		private class GarrisonBehavior implements HomeBehavior {
			HomeBuilding destination;
			boolean automatic;
			float targetX, targetY, stalled;
			int buildingX, buildingY;

			public UnitState state(){ return UnitState.MOVE; }
			public void enter(){}
			public void exit(){ destination = null; }

			public void update( float dt ){
				if (!HomeGarrison.available( destination ) || !HomeData.buildings().contains( destination )
						|| destination.x != buildingX || destination.y != buildingY || HomePath.blockedWorld( targetX, targetY )){
					cancelReturn();
				} else if (distanceTo( targetX, targetY ) <= 4f){
					enteredGarrison = HomeData.enterGarrison( unit, destination );
					if (!enteredGarrison) cancelReturn();
				} else {
					moving = moveTo( targetX, targetY, dt );
					stalled = moving ? 0f : stalled + dt;
					if (stalled >= 1f) cancelReturn();
				}
			}

			private void cancelReturn(){
				if (!automatic) toast( msg( "garrison_blocked" ) );
				garrisonRetryAt = Game.realTime + 2500L;
				switchBehavior( wanderB );
			}
		}

		/**
		 * 玩家移动指令：直线走向目标点。
		 * 优先级规则（2026-11-27 兵营革新）：命令优先于战斗——行军途中不索敌，
		 * 战斗状态同样可指挥；抵达后恢复自动索敌战斗或游荡。
		 */
		private class MoveBehavior implements HomeBehavior {

			/** 玩家下达的移动目标（世界坐标）。 */
			float orderX, orderY;

			public UnitState state(){ return UnitState.MOVE; }
			public void enter(){}

			public void exit(){
				orderX = 0f;
				orderY = 0f;
			}

			public void update( float dt ){
				if (distanceTo( orderX, orderY ) <= 4f){
					//到达：恢复默认行为（先索敌，侦测不到再游荡）
					if (findCombatTarget() != null){
						switchBehavior( combatB );
					} else {
						switchBehavior( wanderB );
					}
					return;
				}
				//行军途中不索敌（命令优先于战斗）
				moving = moveTo( orderX, orderY, dt );
			}
		}

		/** 战斗：防御战激活期间自动索敌，追击射程外的侦测目标。 */
		private class CombatBehavior implements HomeBehavior {

			public UnitState state(){ return UnitState.ATTACK; }

			public void enter(){
				//[PVP-REUSE] 柴狼索敌锁定：按目标类型一次性获得护盾（建筑35/兵种15，各+2×等级），
				//破碎进 10 秒冷却；当前防守波次无敌方建筑，全部按"兵种目标"口径（建筑分支接入后生效）
				if (troop.trait == HomeTroop.Trait.SHIELD_BEARER && shieldBreakCd <= 0f && shield <= 0){
					Monster target = findCombatTarget();
					if (target != null){
						shield = troop.lockShield( false, level );
					}
				}
			}

			public void exit(){
				//脱战：锁定护盾消失（与怪物重盾手口径一致），破碎冷却继续走表
				shield = 0;
			}

			public void update( float dt ){
				Monster target = findCombatTarget();
				if (target == null){
					//战斗结束：按优先级回到猎杀 / 送货 / 游荡
					if (prey != null){
						switchBehavior( huntB );
					} else if (carrying > 0){
						switchBehavior( deliverB );
					} else {
						switchBehavior( wanderB );
					}
					return;
				}
				float d = distanceTo( target.x, target.y );
				if (d < troop.minAttackRangePx( ammo )){
					withdrawFrom( target.x, target.y, dt );
				} else if (d <= attackRangePx() && (troop.airborne()
						|| HomeVision.hasLine( x, y, target.x, target.y, attackRangePx(), false ))){
					sprite.flipHorizontal = art.facesLeft ? target.x > x : target.x < x;
					if (readyToAttack()){
						attackTarget( target.x, target.y, target, null );
						attackCd = currentAttackInterval();
						beginAttack( target.x, target.y );
					} else {
						moving = false;
					}
				} else {
					moving = moveTo( target.x, target.y, dt );
				}
			}
		}

		/**
		 * 骷髅自爆兵（2026-11-28）：走向敌方建筑，贴身 1 秒渐红后爆炸。
		 * 爆炸 1 格范围造成 10~20 伤害、对建筑额外 +20%，自身阵亡。
		 */
		private class BombBehavior implements HomeBehavior {

			/** 目标点（世界坐标，由游荡索敌写入）。 */
			float tx, ty;
			/** 引信剩余秒数；<0 = 还没贴身。 */
			float fuse = -1f;

			public UnitState state(){ return UnitState.ATTACK; }

			public void enter(){ fuse = -1f; }

			public void exit(){
				fuse = -1f;
				bombGlow = 0f;
			}

			public void update( float dt ){
				if (dead) return;
				if (fuse < 0f){
					if (distanceTo( tx, ty ) <= 10f){
						fuse = troop.bombFuseSeconds();
					} else {
						moving = moveTo( tx, ty, dt );
						return;
					}
				}
				moving = false;
				fuse -= dt;
				bombGlow = 1f - Math.max( 0f, fuse ) / troop.bombFuseSeconds();
				if (fuse <= 0f) selfDestruct();
			}
		}

		/** 猎杀牲畜：走向玩家指派的猎物并攻击，击杀后携肉返程。 */
		/**
		 * 骷髅自爆兵炸资源点（2026-11-28）：走到节点旁 → 渐红 1 秒 → 爆炸，
		 * 1 格内所有资源点按攻击掷点扣减存量并把等量材料掉在地上，自身阵亡。
		 */
		private class BombNodeBehavior implements HomeBehavior {
			HomeResourceNode node;
			float fuse = -1f;

			public UnitState state(){ return UnitState.ATTACK; }
			public void enter(){ fuse = -1f; }

			public void exit(){
				fuse = -1f;
				bombGlow = 0f;
				HomeResourceNode n = node;
				node = null;
				if (n != null) refreshBombOutline( n );
			}

			public void update( float dt ){
				if (dead) return;
				if (node == null || !HomeData.nodes().contains( node )){
					switchBehavior( wanderB );
					return;
				}
				float cx = node.centerWorldX(), cy = node.centerWorldY();
				if (fuse < 0f){
					float dx = cx - x, dy = cy - y;
					float d = (float)Math.hypot( dx, dy );
					float stop = node.size() * 8f + 4f;
					if (d <= stop + 2f){
						fuse = troop.bombFuseSeconds();
					} else {
						moving = moveTo( cx - dx / d * stop, cy - dy / d * stop, dt );
						return;
					}
				}
				moving = false;
				fuse -= dt;
				bombGlow = 1f - Math.max( 0f, fuse ) / troop.bombFuseSeconds();
				if (fuse <= 0f) selfDestructOnNodes();
			}
		}

		private class HuntBehavior implements HomeBehavior {

			public UnitState state(){ return UnitState.HUNT; }
			public void enter(){}

			public void exit(){
				//行为打断：清空猎杀目标
				prey = null;
			}

			public void update( float dt ){
				if (prey == null){
					if (carrying > 0){
						switchBehavior( deliverB );
					} else {
						switchBehavior( wanderB );
					}
					return;
				}
				//防御战优先（prey 保留，战斗结束后回到猎杀）
				if (combatTarget() != null){
					switchBehavior( combatB );
					return;
				}
				//击杀瞬间 attackTarget 会把 prey 置空，坐标必须先缓存，否则下一行解引用崩（2026-11-25 修复）
				float px = prey.centerWorldX(), py = prey.centerWorldY();
				float d = distanceTo( px, py );
				if (d < troop.minAttackRangePx( ammo )){
					withdrawFrom( px, py, dt );
				} else if (d <= attackRangePx()){
					sprite.flipHorizontal = art.facesLeft ? px > x : px < x;
					if (readyToAttack()){
						attackTarget( px, py, null, prey );
						attackCd = currentAttackInterval();
						beginAttack( px, py );
					} else {
						moving = false;
					}
				} else {
					moving = moveTo( prey.centerWorldX(), prey.centerWorldY(), dt );
				}
			}
		}

		/** 携肉返程：走向大本营换食物，交付后回游荡。 */
		private class DeliverMeatBehavior implements HomeBehavior {

			public UnitState state(){ return UnitState.RETURN_MEAT; }
			public void enter(){}
			public void exit(){}

			public void update( float dt ){
				if (combatTarget() != null){
					switchBehavior( combatB );
					return;
				}
				if (carrying <= 0){
					switchBehavior( wanderB );
					return;
				}
				HomeBuilding camp = HomeData.camp();
				if (camp == null){
					carrying = 0;
					carryingType = null;
					switchBehavior( wanderB );
					return;
				}
				float tx = edgeX( camp, x );
				float ty = edgeY( camp, y );
				float d = distanceTo( tx, ty );
				if (d <= 18f){
					int gain = HomeData.gain( "food", carrying == 1 ? 5 : 10 );
					carrying = 0;
					carryingType = null;
					refreshResources();
					if (gain > 0) toast( msg( "home_meat_delivered", gain ) );
					switchBehavior( wanderB );
				} else {
					moving = moveTo( tx, ty, dt );
				}
			}
		}

		//*************************** HomeUnit 接口 ***************************

		/** 是否可接受玩家指令（活着即可，攻击硬直中也允许点选）。 */
		public boolean selectable(){
			return !dead && flySplit == null;
		}

		public float centerX(){
			return x;
		}

		public float centerY(){
			return y;
		}

		@Override public boolean trapAlive(){ return !dead; }
		@Override public boolean trapEnemy(){ return false; }
		@Override public boolean grounded(){ return !troop.airborne(); }

		@Override
		public void trapDamage( int amount, HomeDamage type ){
			defense.damageSoldier( this, amount, type, false, false );
			if (!dead && type == HomeDamage.POISON) status.markPoisonGasExposure();
		}

		@Override
		public void trapTeleport( float x, float y ){
			this.x = x;
			this.y = y;
			clearPath();
			attackHold = lungeX = lungeY = 0f;
			sync();
		}

		/**
		 * 玩家移动指令（行为打断入口）：立即终止攻击硬直 / 猎杀等当前行为，
		 * 清理相关状态后无缝切换到移动行为。
		 */
		public void commandMove( float tx, float ty ){
			if (dead) return;
			attackHold = 0f;
			pendingArrow = null;
			burstLeft = 0;
			burstTarget = null;
			lungeX = lungeY = 0f;
			prey = null;
			wanderMoving = false;
			wanderPauseTimer = 0f;
			wanderStuckTimer = 0f;
			clearPath();
			moveB.orderX = tx;
			moveB.orderY = ty;
			switchBehavior( moveB );
		}

		public void onSelected(){
			selected = true;
			if (behavior == garrisonB && garrisonB.automatic) switchBehavior( wanderB );
		}

		public void onDeselected(){
			selected = false;
		}

		/**
		 * 近战统一走 {@code defense.soldierHitMonster} 结算组件（登记击杀参与者、
		 * 蛇的中毒附伤、柴狼击退后扣血）；远程发射弧线箭矢（抛射，2026-11-24），
		 * 命中后同样进入统一结算组件（弹丸携带攻击者引用）。
		 * 伤害按等级折算（Random.IntRange 区间含两端）。
		 */
		private void withdrawFrom( float tx, float ty, float dt ){
			float angle = (float)Math.atan2( y - ty, x - tx );
			for (int step = 0; step < 5; step++){
				float direction = angle + (step % 2 == 0 ? -1 : 1) * ((step + 1) / 2) * 0.60f;
				float gx = x + 16f * (float)Math.cos( direction );
				float gy = y + 16f * (float)Math.sin( direction );
				if (HomePath.blockedWorld( gx, gy )) continue;
				moving = moveTo( gx, gy, dt );
				return;
			}
			moving = false;
		}

		void attackTarget( float tx, float ty, Monster monster, HomeLivestock livestock ){
			if (troop == HomeTroop.ARCHER || troop == HomeTroop.SPEAR_GOBLIN && ammo > 0){
				pendingArrow = () -> releaseAttack( monster, livestock );
			} else if (troop == HomeTroop.DM200 && monster != null){
				//DM-200 三连发（2026-12-10）：首发随攻击动画打出，剩余 2 发由 update 按 0.15 秒间隔补发
				pendingArrow = () -> releaseAttack( monster, livestock );
				burstTarget = monster;
				burstLeft = HomeTroop.DM200_BURST_SHOTS - 1;
				burstTimer = HomeTroop.DM200_BURST_INTERVAL;
			} else if (troop == HomeTroop.DM200){
				//猎杀牲畜：单发直线子弹
				pendingArrow = () -> releaseAttack( monster, livestock );
			} else {
				releaseAttack( monster, livestock );
			}
		}

		/** DM-200 连发子弹（防守端，2026-12-10）：直线白色弹道，伤害逐发独立结算；目标离开射程则终止。 */
		private void fireDm200Bullet(){
			if (dead || burstTarget == null || burstTarget.dead
					|| distanceTo( burstTarget.x, burstTarget.y ) > attackRangePx() + 8f){
				burstLeft = 0;
				return;
			}
			int dmg = defense != null && defense.active
					? defense.research.rollDamage( troop, level, isLastHero(), false )
					: Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) );
			battleSound.play( Assets.Sounds.ATK_CROSSBOW, x, y, 0.8f, 1.2f );
			projectiles.add( new Projectile( x, y - 12f, this, burstTarget, dmg, 230f, false, 0xFFE8E8E8, 0f ) );
		}

		private void releaseAttack( Monster monster, HomeLivestock livestock ){
			if (!troop.targetsGround() || dead || (monster != null && monster.dead)) return;
			boolean spear = troop == HomeTroop.SPEAR_GOBLIN && ammo > 0;
			if (spear){
				if (monster == null && (livestock == null || livestock.hp <= 0)) return;
				float distance = monster != null ? distanceTo( monster.x, monster.y )
						: distanceTo( livestock.centerWorldX(), livestock.centerWorldY() );
				if (distance < troop.minAttackRangePx( ammo ) || distance > attackRangePx()) return;
				ammo--;
			}
			if (monster != null){
				int dmg = defense != null && defense.active
						? defense.research.rollDamage( troop, level, isLastHero(), false )
						: Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) );
				if (flySplit != null) dmg = HomeFlySplit.attackDamage( dmg );
				if (spear){
					battleSound.play( Assets.Sounds.ATK_CROSSBOW, x, y, 0.9f, 1f );
					float dist = distanceTo( monster.x, monster.y );
					projectiles.add( new Projectile( x, y - 12f, this, monster,
							dmg, 160f, true, 0xFFFFFFFF, 0.28f * dist ) );
				} else if (troop == HomeTroop.CORROSIVE_SLIME){
					projectiles.add( new Projectile( x, y, this, monster, dmg, 140f, true, 0xFF8ED344, 0f ) );
				} else if (troop == HomeTroop.ARCHER){
					//2026-11-25：箭速放慢、箭体放大，保证箭道可见
					battleSound.play( Assets.Sounds.ATK_SPIRITBOW, x, y, 0.9f, 0.95f + Random.Float() * 0.15f );
					float dist = distanceTo( monster.x, monster.y );
					projectiles.add( new Projectile( x, y - 12f, this, monster,
							dmg, 170f, false, 0xFFFFF0C0, 0.28f * dist ) );
				} else if (troop == HomeTroop.DM200){
					//DM-200（2026-12-10）：首发直线白色子弹（后续子弹由连发队列补发）
					battleSound.play( Assets.Sounds.ATK_CROSSBOW, x, y, 0.8f, 1.2f );
					projectiles.add( new Projectile( x, y - 12f, this, monster, dmg, 230f, false, 0xFFE8E8E8, 0f ) );
				} else {
					playSfx( Assets.Sounds.MISS, 0.5f, 1.0f + Random.Float() * 0.1f );
					playSfx( Assets.Sounds.HIT, 0.9f, 1.0f + Random.Float() * 0.1f );
					if (defense != null){
						defense.soldierHitMonster( this, monster, dmg );
					} else {
						monster.takeDamage( dmg, HomeDamage.PHYSICAL );
					}
				}
			} else if (livestock != null){
				if (troop == HomeTroop.ARCHER || spear || troop == HomeTroop.DM200){
					//弓箭手/DM-200（2026-12-10）猎杀牲畜同样走弹道（DM-200：直线子弹）
					boolean dm = troop == HomeTroop.DM200;
					battleSound.play( dm ? Assets.Sounds.ATK_CROSSBOW : Assets.Sounds.ATK_SPIRITBOW,
							x, y, 0.9f, dm ? 1.2f : 0.95f + Random.Float() * 0.15f );
					final HomeLivestock preyRef = livestock;
					final int dmg = Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) );
					float dist = distanceTo( livestock.centerWorldX(), livestock.centerWorldY() );
					projectiles.add( new Projectile( x, y - 12f, livestock,
							new ProjectileImpact(){
								public void hit(){
									hitLivestock( preyRef, dmg );
								}
							}, dmg, dm ? 230f : spear ? 160f : 170f, spear,
							dm ? 0xFFE8E8E8 : spear ? 0xFFFFFFFF : 0xFFFFF0C0, dm ? 0f : 0.28f * dist ) );
				} else {
					playSfx( Assets.Sounds.MISS, 0.5f, 1.0f + Random.Float() * 0.1f );
					hitLivestock( livestock, Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) ) );
				}
			}
		}

		private boolean inWater(){
			return troop == HomeTroop.CRAB && HomeTerrain.get( (int)(x / TILE), (int)(y / TILE) ) == HomeTerrain.Ground.WATER;
		}

		private float currentAttackInterval(){
			return Math.max( 0.2f, troop.rollAttackInterval() / (inWater() ? 1.5f : 1f) );
		}

		/** 牲畜受击结算：击杀后携肉返程。 */
		void hitLivestock( HomeLivestock livestock, int dmg ){
			playSfx( Assets.Sounds.HIT, 0.7f, 0.95f + Random.Float() * 0.1f );
			livestock.hp -= dmg;
			if (livestock.hp <= 0){
				killLivestock( livestock );
				carrying = livestock.type == HomeLivestock.Type.PIG ? 1 : 2;
				carryingType = livestock.type;
				prey = null;
			}
		}

		/** 攻击距离（像素）；近战留一点接触余量，避免贴脸打不到。 */
		float attackRangePx(){
			return troop.ranged() || troop.airborne() || troop.unlockDurationMs > 0
					? troop.attackRangePx( ammo ) : troop.attackRangePx() + 6f;
		}

		private boolean isLastHero(){
			return defense != null && defense.active && defense.lastHero && troop.infantry();
		}

		private int researchedMaxHp(){
			int base = troop.effHp( level );
			return defense != null && defense.active
					? base + defense.research.bonusHp( troop, level, isLastHero(), false ) : base;
		}

		private boolean usesRonin(){
			return defense != null && defense.active && troop.infantry() && defense.research.has( HomeTechnology.RONIN );
		}

		private boolean hasNearbyAlly(){
			for (Soldier ally : soldiers){
				if (ally != this && !ally.dead && HomeRonin.nearby( ally.x - x, ally.y - y )) return true;
			}
			return false;
		}

		void refreshResearchHealth(){
			int nextMax = researchedMaxHp();
			float adjusted = hp + nextMax - maxHp - heroHpDebt;
			heroHpDebt = Math.max( 0f, 1f - adjusted );
			hp = Math.max( 1f, adjusted );
			maxHp = nextMax;
		}

		private boolean readyToAttack(){
			return attackCd <= 0f && (troop != HomeTroop.ARCHER
					|| (!moving && stationaryTime >= HomeTroop.ARCHER_SETTLE_SECONDS));
		}

		/**
		 * 经验到账：同步实例等级并按比例换算属性（[PVP-REUSE] 成长结算的场景侧入口）。
		 * 升级瞬间在头顶飘绿字提示。
		 */
		void onExpGained(){
			if (unit == null || unit.level <= level) return;
			ammo += troop.maxAmmo( unit.level ) - troop.maxAmmo( level );
			level = unit.level;
			refreshGrowth();
			if (defense != null){
				defense.floatTexts.add( new FloatText( x, y - 20f, msg( "unit_level_up" ), 0x9BE87F ) );
			}
		}

		/** 按当前等级重折算属性；升级时当前血量按比例换算，避免升级回血/扣血异常。 */
		void refreshGrowth(){
			int newMax = researchedMaxHp();
			if (maxHp > 0f && newMax != Math.round( maxHp )){
				hp = Math.max( 1f, Math.min( newMax, hp * newMax / maxHp ) );
			}
			maxHp = newMax;
			//盾池随等级涨：已有盾按增量补足，已碎（0）不白送
			int newShieldMax = troop.effShieldHp( level );
			if (newShieldMax > 0 && newShieldMax != shieldMax){
				if (shield > 0) shield = Math.min( newShieldMax, shield + (newShieldMax - shieldMax) );
				shieldMax = newShieldMax;
			}
		}

		/** 运行时换贴图表（盾碎换无盾骷髅）：重建纹理/过滤/缩放，帧号沿用待机帧。 */
		void applyArt( HomeUnitArt next ){
			if (next == null || next == art) return;
			art = next;
			sprite.texture( art.texture );
			sprite.texture.filter( art.smoothArt() ? Texture.LINEAR : Texture.NEAREST,
					art.smoothArt() ? Texture.LINEAR : Texture.NEAREST );
			sprite.scale.set( art.scale );
			setFrame( art.idle[0] );
			sync();
		}

		/** 骷髅盾牌兵盾牌碎裂：换无盾骷髅外观，本场防御战内不再恢复（战斗结束回满）。 */
		void breakSkeletonShield(){
			shield = 0;
			applyArt( HomeUnitArt.SKELETON );
			if (defense != null){
				defense.floatTexts.add( new FloatText( x, y - 18f, msg( "unit_shield_break" ), 0x6FB6FF ) );
			}
			playSfx( Assets.Sounds.SHATTER, 0.8f, 1f );
		}

		/** 战斗结束：骷髅盾牌兵盾池回满并换回持盾外观（柴狼护盾由行为 exit 自行清空）。 */
		void restoreShieldAfterBattle(){
			if (troop.trait != HomeTroop.Trait.SHIELD_SKELETON) return;
			shieldMax = troop.effShieldHp( level );
			shield = shieldMax;
			if (art != HomeUnitArt.SHIELD_SKELETON) applyArt( HomeUnitArt.SHIELD_SKELETON );
		}

		/**
		 * 骷髅自爆兵自爆（2026-11-28）：圆形爆炸特效 + 原版炸弹音效，
		 * 1 格范围对进攻家园的野怪结算伤害，随后自身阵亡。
		 */
		void selfDestruct(){
			float radius = troop.bombRadiusPx();
			int dmg = Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) );
			battleSound.play( Assets.Sounds.BLAST, x, y, 1f, 1f );
			HomeExplosionFx fx = new HomeExplosionFx( x, y, radius, true );
			defenseLayer.add( fx );
			explosions.add( fx );
			blastConveyors( x, y, radius );
			if (defense != null){
				for (Monster m : defense.monsters){
					if (m.dead) continue;
					if ((float)Math.hypot( m.x - x, m.y - y ) <= radius){
						defense.soldierHitMonster( this, m, dmg );
					}
				}
			}
			hp = 0;
			dieNow();
		}

		/** 阵亡统一结算：移出选中集合、终止行为、隐藏血条、按实例从存档移除。 */
		void dieNow(){
			dead = true;
			ronin.clear();
			if (defense != null && defense.active && troop.infantry()) defense.refreshResearchHealth();
			unitOps.unregister( this );
			switchBehavior( wanderB );
			deathTimer = art.dieDuration() + 0.25f;
			hpBg.visible = false;
			hpFg.visible = false;
			shieldBg.visible = false;
			shieldFg.visible = false;
			//v9：阵亡即刻扣减存档里的驻军数；v13：按单位实例同步移除存档
			if (unit != null) HomeData.troopUnitDied( unit );
		}

		/** 玩家指令：前往资源点自爆采集（统一打断入口，2026-11-28）。 */
		void commandBombNode( HomeResourceNode node ){
			if (dead || node == null) return;
			if (troop.trait != HomeTroop.Trait.SKELETON_BOMBER) return;
			attackHold = 0f;
			lungeX = lungeY = 0f;
			prey = null;
			wanderMoving = false;
			if (behavior == bombNodeB){
				//换目标：同一行为不重进 enter，手动清掉旧目标的描边并重置引信
				HomeResourceNode old = bombNodeB.node;
				bombNodeB.node = node;
				bombNodeB.enter();
				if (old != null && old != node) refreshBombOutline( old );
				return;
			}
			bombNodeB.node = node;
			switchBehavior( bombNodeB );
		}

		/** 当前正在炸的资源点（未执行该指令时为 null）。 */
		HomeResourceNode bombTargetNode(){
			return behavior == bombNodeB ? bombNodeB.node : null;
		}

		/** 开战等外部打断：撤销自爆采集，回游荡（描边由行为 exit 清掉）。 */
		void cancelBombOrder(){
			if (behavior == bombNodeB) switchBehavior( wanderB );
		}

		/**
		 * 炸资源点自爆：1 格半径内所有资源点按本次攻击掷点扣减存量，
		 * 等量材料掉在地上；随后自身阵亡（2026-11-28 用户口径）。
		 */
		void selfDestructOnNodes(){
			float radius = troop.bombRadiusPx();
			int dmg = Random.IntRange( troop.effMinDamage( level ), troop.effMaxDamage( level ) );
			battleSound.play( Assets.Sounds.BLAST, x, y, 1f, 1f );
			HomeExplosionFx fx = new HomeExplosionFx( x, y, radius, true );
			defenseLayer.add( fx );
			explosions.add( fx );
			blastConveyors( x, y, radius );
			long now = System.currentTimeMillis();
			boolean changed = false;
			for (HomeResourceNode n : new ArrayList<>( HomeData.nodes() )){
				if (!circleHitsNode( x, y, radius, n )) continue;
				int amount = Math.min( dmg, n.amount );
				//2026-12-04：铁矿开采难度极大，自爆直接固定炸出 2 铁（剩余不足时掉实际剩余）
				if (n.type == HomeResourceNode.Type.IRON) amount = Math.min( 2, n.amount );
				if (amount <= 0) continue;
				String key = n.type == null ? "wood" : n.type.resourceKey;
				HomeData.spawnDrop( key, n.centerWorldX() + Random.Float( -8f, 8f ),
						n.centerWorldY() + Random.Float( -8f, 8f ), amount, now );
				HomeData.harvest( n, amount );
				changed = true;
			}
			if (changed){
				HomeData.saveNow();
				buildField( false );
				//重建视图后补回仍在执行的其他自爆指令的描边
				for (Soldier s : soldiers){
					HomeResourceNode t = s.bombTargetNode();
					if (t != null) setBombTargetOutline( t, true );
				}
			}
			hp = 0;
			dieNow();
		}

		/** 圆形爆炸是否碰到节点占地矩形（树/石堆 2×2，金矿 1×1）。 */
		boolean circleHitsNode( float px, float py, float r, HomeResourceNode n ){
			float left = n.x * 16f, right = (n.x + n.size()) * 16f;
			float bottom = n.y * 16f, top = (n.y + n.size()) * 16f;
			float nx = Math.max( left, Math.min( px, right ) );
			float ny = Math.max( bottom, Math.min( py, top ) );
			return Math.hypot( px - nx, py - ny ) <= r;
		}

		float distanceTo( float tx, float ty ){
			return (float)Math.hypot( tx - x, ty - y );
		}

		/** 清空过期路点（行为切换/新指令时调用，避免继续沿旧路径走）。 */
		void clearPath(){
			path.clear();
			pathIndex = 0;
			pathGoalX = pathGoalY = Float.NaN;
			pathRecompute = 0f;
		}

		/** 朝目标移动；返回是否真的在移动。建筑阻挡时走 A* 路点。 */
		boolean moveTo( float tx, float ty, float dt ){
			if (troop.airborne()){
				tx = clamp( tx, 0.5f, FIELD_PX - 0.5f );
				ty = clamp( ty, 0.5f, FIELD_PX - 0.5f );
			}
			float dx = tx - x, dy = ty - y;
			float len = (float)Math.hypot( dx, dy );
			if (len <= 2f){
				path.clear();
				pathIndex = 0;
				return false;
			}
			//v13 兵营革新：移速按等级折算（每级 +2%，封顶 +30%）
			float speedPx = troop.movingSpeedPx( level, secondsMoving + dt * 0.5f ) * (inWater() ? 1.5f : 1f)
					* HomeBattleTech.speedMultiplier( isLastHero(), false ) * status.speedMultiplier();

			if (troop.airborne() || HomePath.straightClear( x, y, tx, ty )){
				path.clear();
				pathIndex = 0;
				sprite.flipHorizontal = art.facesLeft ? dx > 0 : dx < 0;
				float step = Math.min( len, speedPx * dt );
				x += dx / len * step;
				y += dy / len * step;
				return true;
			}

			pathRecompute -= dt;
			boolean needPath = path.isEmpty() || pathIndex >= path.size()
					|| Math.hypot( tx - pathGoalX, ty - pathGoalY ) > 16f;
			if (needPath && pathRecompute <= 0f){
				path.clear();
				path.addAll( HomePath.findPath( x, y, tx, ty ) );
				pathIndex = 0;
				pathGoalX = tx;
				pathGoalY = ty;
				pathRecompute = 0.35f;
			}

			if (!path.isEmpty() && pathIndex < path.size()){
				float[] wp = path.get( pathIndex );
				float wdx = wp[0] - x, wdy = wp[1] - y;
				float wl = (float)Math.hypot( wdx, wdy );
				if (wl <= 3f){
					pathIndex++;
					if (pathIndex >= path.size()){
						path.clear();
						return false;
					}
					wp = path.get( pathIndex );
					wdx = wp[0] - x;
					wdy = wp[1] - y;
					wl = (float)Math.hypot( wdx, wdy );
				}
				sprite.flipHorizontal = art.facesLeft ? wdx > 0 : wdx < 0;
				float step = Math.min( wl, speedPx * dt );
				x += wdx / wl * step;
				y += wdy / wl * step;
				return true;
			}

			//寻路失败：原地等下一次重算，不再穿墙直线兜底（旧实现会贴着建筑抖动/穿模）
			return false;
		}

		/**
		 * 非战斗时的游荡：走到随机点后原地停留一段随机时间再出发（2026-11-25）。
		 * <p>此前计时器在移动途中也在递减，抵达后往往立即换点，看起来一直在跑。
		 */
		boolean wander( float dt ){
			if (wanderPauseTimer > 0f){
				wanderPauseTimer -= dt;
				return false;
			}
			if (!wanderMoving){
				float hx = homeBuilding != null ? homeBuilding.centerWorldX() : homeX;
				float hy = homeBuilding != null ? homeBuilding.centerWorldY() : homeY;
				float tx = x, ty = y;
				//目标必须落在可行走格：旧实现直接取兵营中心附近随机点，经常落进建筑/水里，
				//寻路失败后走直线兜底，表现为原地反复抖动。
				for (int tries = 0; tries < 4; tries++){
					float a = Random.Float() * (float)Math.PI * 2f;
					float r = 40f + Random.Float() * 32f;
					float[] p = HomePath.walkablePointNear(
							hx + (float)Math.cos( a ) * r, hy + (float)Math.sin( a ) * r );
					tx = p[0];
					ty = p[1];
					if (Math.hypot( tx - x, ty - y ) >= 24f) break;
				}
				wanderX = tx;
				wanderY = ty;
				wanderStuckTimer = 0f;
				wanderMoving = true;
			}
			if (distanceTo( wanderX, wanderY ) <= 6f){
				wanderMoving = false;
				wanderPauseTimer = 2.5f + Random.Float() * 3f;
				return false;
			}
			boolean moved = moveTo( wanderX, wanderY, dt );
			wanderStuckTimer += dt;
			if (wanderStuckTimer > 6f){
				//长时间走不到（被建筑挡住/目标卡角）就换点，别一直贴着墙抖
				wanderMoving = false;
				wanderPauseTimer = 0.6f;
				wanderStuckTimer = 0f;
			}
			return moved;
		}

		void beginAttack( float tx, float ty ){
			//攻击硬直由 attackHold 驱动（animate 按 attackHold 选取攻击帧）
			attackHold = inWater() ? Math.min( art.attackDuration(), attackCd ) : art.attackDuration();
			animT = 0f;
			float dx = tx - x, dy = ty - y;
			float d = (float)Math.hypot( dx, dy );
			if (d > 0.1f){
				attackDirX = dx / d;
				attackDirY = dy / d;
				lungeX = attackDirX * 2.5f;
				lungeY = attackDirY * 2.5f;
			} else {
				attackDirX = attackDirY = 0f;
			}
		}

		void animate( float dt ){
			if (attackHold > 0f){
				int step = (int)((art.attackDuration() - attackHold) * art.attackFps);
				step = Math.max( 0, Math.min( step, art.attack.length - 1 ) );
				setFrame( art.attack[step] );
			} else if (moving){
				animT += dt;
				int step = ((int)(animT * art.runFps)) % art.run.length;
				setFrame( art.run[step] );
			} else {
				animT += dt;
				int step = ((int)(animT * art.idleFps)) % art.idle.length;
				setFrame( art.idle[step] );
			}
			if (bombGlow > 0f){
				//自爆引信：白 → 红（g/b 通道压到 0x50/0x30），覆盖普通受击闪红
				int g = Math.round( 0xFF - (0xFF - 0x50) * Math.min( 1f, bombGlow ) );
				int b = Math.round( 0xFF - (0xFF - 0x30) * Math.min( 1f, bombGlow ) );
				sprite.hardlight( 0xFF0000 | (g << 8) | b );
			} else {
				sprite.hardlight( hurtTimer > 0f ? 0xFF9A9A : 0xFFFFFF );
			}
		}

		void setFrame( int frame ){
			if (art.film().get( frame ) != null){
				sprite.frame( art.film().get( frame ) );
			}
		}

		void hurt(){
			hurtTimer = 0.12f;
		}

		void beginDeath(){
			//从选中集合移除，终止当前行为（死亡动画由场景层直接驱动）
			playSfx( Assets.Sounds.HIT_STRONG, 0.6f, 1.05f );
			unitOps.unregister( this );
			switchBehavior( wanderB );
			deathTimer = art.dieDuration() + 0.25f;
			hpBg.visible = false;
			hpFg.visible = false;
			shieldBg.visible = false;
			shieldFg.visible = false;
		}

		void updateDeath( float dt ){
			deathTimer -= dt;
			float total = art.dieDuration() + 0.25f;
			float elapsed = total - Math.max( 0f, deathTimer );
			int step = Math.min( (int)(elapsed * art.dieFps), art.die.length - 1 );
			setFrame( art.die[step] );
			if (elapsed > art.dieDuration()){
				sprite.alpha( Math.max( 0f, 1f - (elapsed - art.dieDuration()) / 0.25f ) );
			}
			sync();
		}

		private Monster nearestReachableMonster(){
			if (!troop.targetsUnits()) return null;
			Monster best = null;
			float range = troop.detectRangePx();
			float bestD = troop.airborne() || troop.trainingGroundTroop() ? range * range : Float.POSITIVE_INFINITY;
			for (Monster m : defense.monsters){
				if (m.dead) continue;
				if (m.troop != null ? !troop.canTarget( m.troop ) : !troop.targetsGround()) continue;
				float dx = m.x - x, dy = m.y - y;
				float d = dx * dx + dy * dy;
				if (d < bestD && (troop.airborne() || HomeVision.hasLine( x, y, m.x, m.y, attackRangePx(), false )
						|| defense.walkableAreas.reachable( x, y, m.x, m.y ))){
					bestD = d;
					best = m;
				}
			}
			return best;
		}

		void sync(){
			//按角色内容中心定位（弓箭兵帧内留白大，不能用 frameW/2）；
			//翻转时角色在帧内的位置会左右镜像，锚点必须同步取反，否则贴图会偏移约半格
			float anchor = sprite.flipHorizontal ? art.frameW - art.anchorX : art.anchorX;
			sprite.x = Math.round( x - anchor * art.scale + lungeX );
			sprite.y = Math.round( y - art.frameH * art.scale + lungeY );
			if (troop.airborne() && !dead) sprite.y -= 9f;
			//选中时显示攻击范围圈（近战单位最小给 12px，保证能看见）
			if (selected && !dead){
				rangeRing.setCircle( x, y, Math.max( 12f, attackRangePx() ),
						troop.color, 0.5f );
			} else {
				rangeRing.visible = false;
			}
			layoutBars();
			//选中高亮环：脚下
			selectRing.visible = selected && !dead;
			selectRing.x = Math.round( x - 8f );
			selectRing.y = Math.round( y - 8f );

			//携带肉显示：血条上方的小图标 + 数量
			boolean showCarry = carrying > 0 && !dead;
			carryIcon.visible = showCarry;
			carryText.visible = showCarry;
			if (showCarry){
				carryIcon.x = Math.round( x - 11f );
				carryIcon.y = Math.round( sprite.y - 18f );
				carryText.text( String.valueOf( carrying ) );
				carryText.setPos( Math.round( x + 2f ), Math.round( sprite.y - 16f ) );
			}
		}

		/**
		 * 统一血条/盾条布局（2026-11-28）：16×4 深底 + 14×2 填充，盾条贴在血条正下方。
		 * 所有单位（士兵与怪物）共用同一尺寸口径。
		 */
		void layoutBars(){
			hpBg.visible = hpFg.visible = !dead && (defense == null || !defense.active || hp < maxHp);
			hpBg.x = Math.round( x - 8f );
			hpBg.y = Math.round( sprite.y - 14f );
			hpFg.x = hpBg.x + 1f;
			hpFg.y = hpBg.y + 1f;
			hpFg.scale.x = 14f * Math.max( 0f, Math.min( 1f, hp / maxHp ) );

			boolean showShield = shieldMax > 0 && shield > 0 && !dead;
			shieldBg.visible = showShield;
			shieldFg.visible = showShield;
			if (showShield){
				shieldBg.x = hpBg.x;
				shieldBg.y = hpBg.y + 5f;
				shieldFg.x = shieldBg.x + 1f;
				shieldFg.y = shieldBg.y + 1f;
				shieldFg.scale.x = 14f * Math.max( 0f,
						Math.min( 1f, shield / (float)Math.max( 1, shieldMax ) ) );
			}
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	/** 资源节点视图：树 / 石头堆。 */
	private class ResourceNodeView extends Group {

		final HomeResourceNode node;
		final Image art;
		/** 白色描边：被选为自爆目标时显示（2026-11-28）。 */
		final Group outline;
		/** v14：成长动画参数（底边中心固定，按帧改 scale + x/y）。 */
		final float baseScale, baseX, baseY, centerX, bottomY;
		final int frameW, frameH;
		float growT = -1f, growDelay = 0f;

		ResourceNodeView( HomeResourceNode node, boolean animateTrees ){
			this.node = node;
			boolean tree = node.type == HomeResourceNode.Type.TREE;
			boolean gold = node.type == HomeResourceNode.Type.GOLD;
			boolean iron = node.type == HomeResourceNode.Type.IRON;
			String tex;
			int fw, fh;
			float scale;
			if (gold || iron){
				//2026-12-04：铁矿节点复用 MC 原版铁矿石贴图，规格与金矿一致（16×16、NEAREST）
				tex = gold ? "environment/home_gold_ore.png" : "environment/home_iron_ore.png";
				fw = 16; fh = 16;
				scale = 1f;
			} else {
				tex = tree ? "sprites/elfdefense/deco_tree.png" : "sprites/elfdefense/deco_rock.png";
				fw = tree ? 96 : 64;
				fh = tree ? 112 : 44;
				scale = tree ? 40f / 96f : 32f / 64f;
			}
			art = new Image( tex );
			art.texture.filter( gold || iron ? Texture.NEAREST : Texture.LINEAR,
					gold || iron ? Texture.NEAREST : Texture.LINEAR );
			art.scale.set( scale );
			if (gold || iron){
				art.frame( 0, 0, fw, fh );
			} else {
				// 两帧变体按坐标取一帧，避免整片森林完全一样
				TextureFilm film = new TextureFilm( tex, fw, fh );
				art.frame( film.get( Math.abs( node.x * 7 + node.y * 13 ) % 2 ) );
			}
			float w = fw * scale;
			art.x = Math.round( node.x * 16f + (node.size() * 16f - w) / 2f );
			art.y = Math.round( (node.y + node.size()) * 16f - fh * scale );
			add( art );
			outline = new Group();
			drawOutline( outline, node.x * 16f - 1f, node.y * 16f - 1f,
					node.size() * 16f + 2f, node.size() * 16f + 2f, 0xFFFFFFFF, 1.5f );
			outline.visible = false;
			add( outline );

			baseScale = scale;
			baseX = art.x;
			baseY = art.y;
			frameW = fw;
			frameH = fh;
			centerX = node.x * 16f + node.size() * 8f;
			bottomY = (node.y + node.size()) * 16f;
			if (tree && animateTrees){
				growT = 0f;
				//按坐标错开 0~0.21 秒，整片森林不是机械地同一帧弹起
				growDelay = (Math.abs( node.x * 31 + node.y * 17 ) % 8) * 0.03f;
				applyGrowth( 0f );
			}
		}

		/** v14：B 拉伸式成长——先纵向拉高，再瞬间横向展开并回弹。 */
		void update( float dt ){
			if (growT < 0f) return;
			if (growDelay > 0f){
				growDelay -= dt;
				return;
			}
			growT += dt;
			applyGrowth( growT );
		}

		private void applyGrowth( float t ){
			float sx, sy;
			if (t < 0.30f){
				float p = easeOutCubic( t / 0.30f );
				sx = 0.30f;
				sy = 0.08f + (1.12f - 0.08f) * p;
			} else if (t < 0.38f){
				float p = (t - 0.30f) / 0.08f;
				sx = 0.30f + (1.18f - 0.30f) * p;
				sy = 1.12f - 0.10f * p;
			} else if (t < 0.72f){
				float p = easeOutCubic( (t - 0.38f) / 0.34f );
				sx = 1.18f + (1.0f - 1.18f) * p;
				sy = 1.02f + (1.0f - 1.02f) * p;
			} else {
				art.scale.set( baseScale );
				art.x = baseX;
				art.y = baseY;
				growT = -1f;
				return;
			}
			art.scale.set( baseScale * sx, baseScale * sy );
			art.x = centerX - frameW * baseScale * sx / 2f;
			art.y = bottomY - frameH * baseScale * sy;
		}

		private float easeOutCubic( float p ){
			float q = 1f - p;
			return 1f - q * q * q;
		}

		/** 自爆目标描边开关。 */
		void setOutlined( boolean on ){
			outline.visible = on;
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	/** 牲畜视图：猪 / 牛，游荡且可被士兵猎杀。 */
	private class LivestockView extends Group {

		final HomeLivestock live;
		final Image sprite;
		final HomeUnitArt art;
		float x, y;
		float wanderTimer, wanderX, wanderY;
		float animT;

		LivestockView( HomeLivestock live ){
			this.live = live;
			this.x = live.centerWorldX();
			this.y = live.centerWorldY();
			this.wanderX = x;
			this.wanderY = y;
			art = live.type == HomeLivestock.Type.PIG ? HomeUnitArt.PIG : HomeUnitArt.COW;
			sprite = new Image( art.texture );
			sprite.scale.set( art.scale );
			sprite.frame( art.film().get( art.idle[0] ) );
			add( sprite );
			sync();
		}

		void update( float dt ){
			wanderTimer -= dt;
			if (wanderTimer <= 0f){
				wanderTimer = 2.5f + Random.Float() * 3.5f;
				float a = Random.Float() * (float)Math.PI * 2f;
				float r = Random.Float() * 40f;
				wanderX = live.centerWorldX() + (float)Math.cos( a ) * r;
				wanderY = live.centerWorldY() + (float)Math.sin( a ) * r;
			}
			float dx = wanderX - x, dy = wanderY - y;
			float len = (float)Math.hypot( dx, dy );
			boolean moving = false;
			if (len > 2f){
				float step = Math.min( len, 5f * dt );
				float nx = x + dx / len * step;
				float ny = y + dy / len * step;
				//v12：建筑阻挡移动；两轴分开判定，贴墙滑行
				if (!HomePath.blockedWorld( nx, y )) x = nx;
				if (!HomePath.blockedWorld( x, ny )) y = ny;
				sprite.flipHorizontal = dx < 0;
				moving = true;
			}
			animT += dt;
			int[] seq = moving ? art.run : art.idle;
			int step = ((int)(animT * (moving ? art.runFps : art.idleFps))) % seq.length;
			sprite.frame( art.film().get( seq[step] ) );
			sync();
		}

		void sync(){
			sprite.x = Math.round( x - art.frameW * art.scale / 2f );
			sprite.y = Math.round( y - art.frameH * art.scale );
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	/**
	 * 可爱老鼠视图：纯装饰场景生物（2026-11-24）。
	 * <p>随机游荡；战斗开始（Defense.start）或停留满 5 现实小时时跑向最近的
	 * 地图边缘外，出界后消失并清除持久化在场状态。无交互、不参与战斗。
	 */
	private class MouseView extends Group {

		final Image sprite;
		float x, y;
		float wanderTimer, wanderX, wanderY;
		float animT;
		boolean fleeing;
		boolean done;

		/** 游荡速度 / 逃跑速度（px/s） */
		private static final float WANDER_SPEED = 7f;
		private static final float FLEE_SPEED = 48f;

		MouseView( float sx, float sy ){
			x = sx;
			y = sy;
			wanderX = x;
			wanderY = y;
			HomeUnitArt art = HomeUnitArt.CUTE_MOUSE;
			sprite = new Image( art.texture );
			sprite.scale.set( art.scale );
			sprite.frame( art.film().get( art.idle[0] ) );
			add( sprite );
			sync();
		}

		/** 跑出场景：目标为最近的地图边缘外一点 */
		void flee(){
			if (fleeing || done) return;
			fleeing = true;
			float dLeft = x, dRight = MAP_PX - x, dTop = y, dBottom = MAP_PX - y;
			float min = Math.min( Math.min( dLeft, dRight ), Math.min( dTop, dBottom ) );
			if (min == dLeft){
				wanderX = -40f;
				wanderY = y;
			} else if (min == dRight){
				wanderX = MAP_PX + 40f;
				wanderY = y;
			} else if (min == dTop){
				wanderX = x;
				wanderY = -40f;
			} else {
				wanderX = x;
				wanderY = MAP_PX + 40f;
			}
		}

		void update( float dt ){
			if (done) return;
			//停留到期（5 现实小时）→ 与战斗开始同款逃跑
			if (!fleeing && System.currentTimeMillis() >= HomeData.cuteMouseExpireAt()){
				flee();
			}
			if (fleeing){
				moveToward( wanderX, wanderY, FLEE_SPEED * dt );
				//完全跑出地图边缘外 → 消失
				if (x < -40f || x > MAP_PX + 40f || y < -40f || y > MAP_PX + 40f){
					finish();
					return;
				}
			} else {
				wanderTimer -= dt;
				if (wanderTimer <= 0f){
					wanderTimer = 2.5f + Random.Float() * 3.5f;
					float a = Random.Float() * (float)Math.PI * 2f;
					float r = Random.Float() * 48f;
					//游荡目标限制在地图内
					wanderX = clamp( x + (float)Math.cos( a ) * r, TILE, MAP_PX - TILE );
					wanderY = clamp( y + (float)Math.sin( a ) * r, TILE, MAP_PX - TILE );
				}
				moveToward( wanderX, wanderY, WANDER_SPEED * dt );
			}
			animT += dt;
			HomeUnitArt art = HomeUnitArt.CUTE_MOUSE;
			boolean moving = fleeing || Math.abs( wanderX - x ) + Math.abs( wanderY - y ) > 2f;
			int[] seq = moving ? art.run : art.idle;
			int step = ((int)(animT * (moving ? art.runFps : art.idleFps))) % seq.length;
			sprite.frame( art.film().get( seq[step] ) );
			sync();
		}

		private void moveToward( float tx, float ty, float step ){
			float dx = tx - x, dy = ty - y;
			float len = (float)Math.hypot( dx, dy );
			if (len <= 2f) return;
			float mv = Math.min( len, step );
			float nx = x + dx / len * mv;
			float ny = y + dy / len * mv;
			//v12：建筑阻挡移动；两轴分开判定
			if (!HomePath.blockedWorld( nx, y )) x = nx;
			if (!HomePath.blockedWorld( x, ny )) y = ny;
			sprite.flipHorizontal = dx < 0;
		}

		private void finish(){
			done = true;
			HomeData.clearCuteMouse();
			killAndErase();
			destroy();
			mouseView = null;
		}

		private void sync(){
			HomeUnitArt art = HomeUnitArt.CUTE_MOUSE;
			sprite.x = Math.round( x - art.frameW * art.scale / 2f );
			sprite.y = Math.round( y - art.frameH * art.scale );
		}
	}

	/** 采集工人视图：矿镐 / 铁斧，自动开采并在满载后返程卸货。 */
	private class WorkerView extends Group {

		final HomeWorker.Kind kind;
		HomeBuilding home;
		float x, y;
		int carrying;
		/** 本次携带的资源键：wood / stone / gold。 */
		String cargoKey;
		HomeResourceNode target;
		/** 行为状态（2026-11-24 重构：挂接统一 UnitState 枚举；工人为纯自动逻辑，无玩家指令路径） */
		UnitState state = UnitState.IDLE;
		float mineAcc;

		/** 工具本体（镐 / 斧）：只有物品贴图，没有小人 */
		final Image sprite;
		/** 头顶采集物提示（缩小图标 + “+1”） */
		final Image gainIcon;
		RenderedTextBlock gainText;
		/** 携带资源图标 + 数量（2026-11-25）。 */
		final Image carryIcon;
		RenderedTextBlock carryText;
		String carryIconKey;
		/** 挥动动画计时 */
		float animT;
		/** 当前显示的 “+1” 剩余时间 */
		float gainTimer;
		/** 面向：+1 朝右，-1 朝左 */
		float face = 1f;
		/** 节点旁的采集站位 */
		float standX, standY;
		/** 当前头顶图标对应的资源键，避免每帧重建贴图。 */
		String iconKey;
		/** 当前是否正在采集（暂停时停止挥动） */
		boolean swingOn;
		/** 2026-11-25：工人寻路（撞建筑时走 A* 路点，避免永久卡死） */
		final ArrayList<float[]> navPath = new ArrayList<>();
		int navIndex;
		float navRecompute;
		float navGoalX, navGoalY;
		/** 2026-11-25：前往资源节点时的卡死检测（6 秒无进展就放弃目标重选） */
		float gotoStuckTimer;
		float gotoLastDist;
		/** 2026-11-25：走不到的节点短期排除，避免反复选中同一个够不着的节点 */
		HomeResourceNode ignoredNode;
		float ignoreTimer;
		/** 2026-11-30：卡死自愈。连续 8 秒状态/坐标/载货量都毫无变化就判定卡住。 */
		float stallTimer;
		UnitState stallState = UnitState.IDLE;
		float stallX, stallY;
		int stallCarrying;
		/** 连续自愈次数（期间始终没有移动过才会累加，用于升级到强制脱困）。 */
		int stallHeals;

		WorkerView( HomeWorker.Kind kind, HomeBuilding home, float[] spawnPoint ){
			this.kind = kind;
			this.home = home;
			//2026-11-25：建筑占格不可通行，工人出生点必须落在建筑外的可行走格，
			//否则会被 blockedWorld 永久卡在建筑中心（斧头/镐子不动）。
			//2026-11-30：同建筑的多个工人必须错开出生点，否则会完全重叠成一个（多出的工人像凭空消失）。
			float[] spawn = spawnPoint != null
					? spawnPoint
					: HomePath.walkablePointNear( home.centerWorldX(), home.centerWorldY() );
			this.x = spawn[0];
			this.y = spawn[1];

			//工具只有物品贴图（MC 原版镐 / 斧）
			String toolTex = kind == HomeWorker.Kind.MINER ? "sprites/home/pickaxe.png" : "sprites/home/axe.png";
			sprite = new Image( toolTex );
			sprite.scale.set( 1.5f );
			//以握柄末端为旋转轴心，挥动时绕手柄转动，而不是整体平移
			sprite.origin.set( 8f, 14f );
			add( sprite );

			//头顶的采集物小图标（木头 / 石头 / 金锭）
			String gainTex = kind == HomeWorker.Kind.MINER
					? "environment/home_material_stone.png" : "environment/home_material_wood.png";
			gainIcon = new Image( gainTex );
			gainIcon.frame( 0, 0, HomeResourceArt.CROP_W, HomeResourceArt.CROP_H );
			gainIcon.scale.set( 0.5f );
			gainIcon.visible = false;
			iconKey = "stone";
			add( gainIcon );

			gainText = renderTextBlock( "+1", 8 );
			gainText.hardlight( 0xFFFFFF );
			gainText.visible = false;
			//文字要在世界层渲染（与工人同坐标系），所以指定主相机
			gainText.camera = Camera.main;
			add( gainText );

			//携带资源图标 + 数量
			carryIcon = new Image( "environment/home_material_wood.png" );
			carryIcon.frame( 0, 0, HomeResourceArt.CROP_W, HomeResourceArt.CROP_H );
			carryIcon.scale.set( 0.4f );
			carryIcon.visible = false;
			carryIconKey = "wood";
			add( carryIcon );

			carryText = renderTextBlock( "", 8 );
			carryText.hardlight( 0xFFFFFF );
			carryText.visible = false;
			carryText.camera = Camera.main;
			add( carryText );

			sync();
		}

		HomeResourceNode.Type[] nodeTypes(){
			//2026-12-04：矿工新增铁矿目标（与 HomeWorker.nodeTypes 保持一致）
			return kind == HomeWorker.Kind.MINER
					? new HomeResourceNode.Type[]{ HomeResourceNode.Type.ROCK, HomeResourceNode.Type.GOLD, HomeResourceNode.Type.IRON }
					: new HomeResourceNode.Type[]{ HomeResourceNode.Type.TREE };
		}

		HomeResourceNode.Type nodeType(){
			return kind == HomeWorker.Kind.MINER ? HomeResourceNode.Type.ROCK : HomeResourceNode.Type.TREE;
		}

		int carryCap(){
			return kind == HomeWorker.Kind.MINER ? 20 : 40;
		}

		String resourceKey(){
			if (cargoKey != null) return cargoKey;
			return kind == HomeWorker.Kind.MINER ? "stone" : "wood";
		}

		void update( float dt, boolean working ){
			if (home == null || home.damaged){
				//2026-11-25：建筑损坏/维修中只暂停挥动，不清状态；修好后从原状态继续，
				//否则携带中的资源种类会被重新选目标时覆盖，卸货入错资源。
				swingOn = false;
				sync();
				return;
			}
			if (ignoreTimer > 0f){
				ignoreTimer -= dt;
				if (ignoreTimer <= 0f) ignoredNode = null;
			}
			switch (state){
				case IDLE: {
					//身上有货必须先回场卸货，避免旧货被新目标覆盖资源种类
					if (carrying > 0){
						state = UnitState.RETURN_CARGO;
						break;
					}
					if (!working) break;
					target = HomeData.nearestHarvestableNode( nodeTypes(), home.centerWorldX(), home.centerWorldY(),
							ignoreTimer > 0f ? ignoredNode : null );
					if (target != null){
						cargoKey = target.type.resourceKey;
						//站到树/石堆/金矿侧面，工具落点在资源主体上，避免和节点贴图重叠
						pickStand( target );
						gotoLastDist = Float.MAX_VALUE;
						gotoStuckTimer = 0f;
						state = UnitState.GOTO_RESOURCE;
					}
					break;
				}
				case GOTO_RESOURCE: {
					//目标采空、或该资源已满仓（石头满时可改挖金矿）→ 重新挑选目标
					if (target == null || target.exhausted()
							|| HomeData.isFull( target.type.resourceKey )){
						target = null;
						state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
						break;
					}
					float d = (float)Math.hypot( standX - x, standY - y );
					if (d <= 2.5f){
						x = standX;
						y = standY;
						cargoKey = target.type.resourceKey;
						state = UnitState.MINE;
						animT = 0f;
						mineAcc = 0f;
						sprite.flipHorizontal = face < 0f;
					} else {
						moveToward( standX, standY, dt );
						//2026-11-25：6 秒没有接近目标（被建筑/障碍挡住）→ 放弃该节点，
						//回待机重新挑选，避免斧头/镐子永久卡在半路。
						//2026-11-30：只要还在沿 A* 路点走就算有进展——绕建筑时直线距离会先变大，
						//旧判据会把"正在绕路"误判成卡死，导致工人反复放弃可达节点（看起来像卡住）。
						boolean followingPath = !navPath.isEmpty() && navIndex < navPath.size();
						if (followingPath || d < gotoLastDist - 1f){
							gotoLastDist = d;
							gotoStuckTimer = 0f;
						} else if ((gotoStuckTimer += dt) > 6f){
							gotoStuckTimer = 0f;
							//短期排除走不到的节点，换下一个（15 秒后允许重试）
							ignoredNode = target;
							ignoreTimer = 15f;
							target = null;
							state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
						}
					}
					break;
				}
				case MINE: {
					if (!working) break;
					if (target == null || target.exhausted()){
						state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
						break;
					}
					//2026-11-25：仓库满则停止砍伐/开采（离线同样由容量检查停止）
					if (HomeData.isFull( resourceKey() )){
						mineAcc = 0f;
						//清目标回待机：资源腾出后 IDLE 会自动重新挑选并恢复开采；
						//石头满时矿工会改为挑选金矿，不再死守石头堆。
						target = null;
						state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
						break;
					}
					HomeTechnology tool = kind == HomeWorker.Kind.MINER ? HomeTechnology.IRON_PICK : HomeTechnology.IRON_SAW;
					mineAcc += dt * (HomeData.research().completedAt( tool ) > 0L ? 1.10f : 1f);
					//2026-12-04：铁矿开采难度极大——10 次挖掘采 1 铁（普通资源 1 次），科技加速同样生效
					float digNeed = target.type == HomeResourceNode.Type.IRON ? 10f : 1f;
					while (mineAcc >= digNeed){
						if (HomeData.isFull( resourceKey() )){
							mineAcc = 0f;
							break;
						}
						mineAcc -= digNeed;
						carrying++;
						HomeData.harvest( target, 1 );
						//每采到 1 单位：先藏起进度图标，冒出 “+1”
						gainTimer = 0.65f;
						if (target.exhausted()){
							buildField( false );
							break;
						}
					}
					//采空节点也要把已采到的货物送回场（2026-11-25 修复：此前直接回 IDLE 导致资源不入账）
					if (HomeData.isFull( resourceKey() )){
						target = null;
						state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
					} else if (carrying >= carryCap() || target.exhausted()){
						if (carrying > 0) state = UnitState.RETURN_CARGO;
						else state = UnitState.IDLE;
					}
					break;
				}
				case RETURN_CARGO: {
					float tx = edgeX( home, x );
					float ty = edgeY( home, y );
					float d = (float)Math.hypot( tx - x, ty - y );
					if (d <= 10f){
						state = UnitState.UNLOAD;
					} else {
						moveToward( tx, ty, dt );
					}
					break;
				}
				case UNLOAD: {
					int added = HomeData.gain( resourceKey(), carrying );
					carrying -= added;
					//入账后立即刷新顶部资源条，否则要等别的事件才更新（2026-11-25 修复）
					if (added > 0) refreshResources();
					if (carrying <= 0){
						carrying = 0;
						cargoKey = null;
						state = UnitState.IDLE;
					} else if (added <= 0){
						//仓库已满：丢弃本次携带，避免工人永久卡在卸货状态
						carrying = 0;
						cargoKey = null;
						state = UnitState.IDLE;
					}
					break;
				}
				default:
					state = UnitState.IDLE;
			}
			//开采时工具绕握柄做劈砍挥动
			swingOn = state == UnitState.MINE && working;
			if (swingOn) animT += dt;
			//头顶 “+1” 提示倒计时
			if (gainTimer > 0f) gainTimer -= dt;

			//2026-11-30：工人卡死自愈。正常工人在「移动 / 挥动 / 载货变化」之间必定有可见进展，
			//连续 8 秒毫无变化、又不是合法待机（IDLE 且空手无目标）就判卡死并复位状态重试。
			boolean moved = Math.abs( x - stallX ) > 0.5f || Math.abs( y - stallY ) > 0.5f;
			boolean progressed = moved || state != stallState || carrying != stallCarrying || swingOn;
			if (progressed){
				stallTimer = 0f;
				if (moved) stallHeals = 0;
			} else if (state != UnitState.IDLE || carrying > 0 || target != null){
				stallTimer += dt;
				if (stallTimer >= 8f){
					stallTimer = 0f;
					stallHeals++;
					recoverFromStall();
				}
			}
			stallState = state;
			stallX = x;
			stallY = y;
			stallCarrying = carrying;

			sync();
		}

		/**
		 * 2026-11-30：工人卡死自愈。
		 * <p>第一次：清掉目标 / 寻路路点 / 忽略列表，回待机重新挑目标；
		 * 连续第二次仍然原地不动（站位被建筑或地形困死）：携带的资源就地入账，
		 * 并把工人挪到建筑旁最近的可行走格彻底脱困。
		 */
		void recoverFromStall(){
			navPath.clear();
			navIndex = 0;
			navRecompute = 0f;
			gotoStuckTimer = 0f;
			gotoLastDist = Float.MAX_VALUE;
			ignoredNode = null;
			ignoreTimer = 0f;
			mineAcc = 0f;
			target = null;

			com.watabou.utils.DeviceCompat.log( "HomeWorker",
					"工人卡死自愈 heals=" + stallHeals + " state=" + state
							+ " carry=" + carrying + " at " + Math.round( x ) + "," + Math.round( y ) );

			if (stallHeals < 2){
				state = carrying > 0 ? UnitState.RETURN_CARGO : UnitState.IDLE;
				return;
			}

			if (carrying > 0){
				HomeData.gain( resourceKey(), carrying );
				carrying = 0;
				cargoKey = null;
				refreshResources();
			}
			float[] p = HomePath.walkablePointNear( home.centerWorldX(), home.centerWorldY() );
			x = p[0];
			y = p[1];
			stallHeals = 0;
			state = UnitState.IDLE;
		}

		/** 2026-11-25：在节点四侧选一个可站立的采集点（避开建筑占格），并据此确定朝向。 */
		void pickStand( HomeResourceNode node ){
			float ncx = node.centerWorldX();
			float ncy = node.centerWorldY();
			//与原站位一致：左右 13px、下侧 +8px；被建筑挡住时改试其它方向
			float[][] cands = {
					{ ncx - 13f, ncy + 8f },
					{ ncx + 13f, ncy + 8f },
					{ ncx, ncy + 21f },
					{ ncx, ncy - 13f }
			};
			float[] best = null;
			float bestD = Float.MAX_VALUE;
			for (float[] c : cands){
				if (HomePath.blockedWorld( c[0], c[1] )) continue;
				float cd = (float)Math.hypot( c[0] - x, c[1] - y );
				if (cd < bestD){
					bestD = cd;
					best = c;
				}
			}
			if (best == null){
				//四侧都被建筑占住：退回原始左侧站位，仍可能采到
				standX = ncx - 13f;
				standY = ncy + 8f;
			} else {
				standX = best[0];
				standY = best[1];
			}
			face = standX <= ncx ? 1f : -1f;
		}

		/**
		 * 2026-11-25：工人移动。直线可达就走直线，被建筑挡住走 A* 路点；
		 * 若自身所在格被建筑占住（建筑升级/搬迁后压住工人），先允许直接走出去脱困。
		 */
		void moveToward( float tx, float ty, float dt ){
			float dx = tx - x, dy = ty - y;
			float len = (float)Math.hypot( dx, dy );
			if (len <= 0.001f) return;
			final float speed = HomeData.research().completedAt( HomeTechnology.SWIFT_STEPS ) > 0L ? 22f : 20f;
			if (HomePath.blockedWorld( x, y ) || HomePath.straightClear( x, y, tx, ty )){
				navPath.clear();
				navIndex = 0;
				float step = Math.min( len, speed * dt );
				x += dx / len * step;
				y += dy / len * step;
				sprite.flipHorizontal = dx < 0;
				return;
			}
			navRecompute -= dt;
			boolean needPath = navPath.isEmpty() || navIndex >= navPath.size()
					|| Math.hypot( tx - navGoalX, ty - navGoalY ) > 16f;
			if (needPath && navRecompute <= 0f){
				navPath.clear();
				navPath.addAll( HomePath.findPath( x, y, tx, ty ) );
				navIndex = 0;
				navGoalX = tx;
				navGoalY = ty;
				navRecompute = 0.35f;
			}
			if (!navPath.isEmpty() && navIndex < navPath.size()){
				float[] wp = navPath.get( navIndex );
				float wdx = wp[0] - x, wdy = wp[1] - y;
				float wl = (float)Math.hypot( wdx, wdy );
				while (wl <= 3f && navIndex < navPath.size() - 1){
					navIndex++;
					wp = navPath.get( navIndex );
					wdx = wp[0] - x;
					wdy = wp[1] - y;
					wl = (float)Math.hypot( wdx, wdy );
				}
				if (wl > 0.001f){
					float step = Math.min( wl, speed * dt );
					x += wdx / wl * step;
					y += wdy / wl * step;
					sprite.flipHorizontal = wdx < 0;
					return;
				}
			}
			//寻路失败兜底：走直线，避免原地冻结
			float step = Math.min( len, speed * dt );
			x += dx / len * step;
			y += dy / len * step;
			sprite.flipHorizontal = dx < 0;
		}

		void sync(){
			//挥动逻辑：抬斧（慢）→ 顶点停顿 → 劈下（快）→ 底部停顿，绕握柄旋转
			float angle = 0f;
			float press = 0f;
			if (swingOn){
				float t = (animT % 0.6f) / 0.6f;
				float lift;
				if (t < 0.14f) lift = t / 0.14f;
				else if (t < 0.30f) lift = 1f;
				else if (t < 0.44f) lift = 1f - (t - 0.30f) / 0.14f;
				else lift = 0f;
				//face=+1 时斧刃朝右，顺时针劈下；face=-1 时贴图翻转，反向旋转才朝树劈
				angle = face * ( 30f - 62f * lift );
				press = (1f - lift) * 2f * face;
			}
			sprite.angle = angle;
			sprite.x = Math.round( x - 8f + press );
			sprite.y = Math.round( y - 14f );

			//采集进度：头顶资源图标随进度缩小，采满 1 单位时归零并冒出 “+1”
			//头顶图标随目标/携带资源切换：石头 / 木头 / 金锭 / 铁矿（2026-12-04）
			String wantKey = "gold".equals( cargoKey ) ? "gold"
					: "iron".equals( cargoKey ) ? "iron"
					: kind == HomeWorker.Kind.MINER ? "stone" : "wood";
			if (!wantKey.equals( iconKey )){
				String path;
				if ("gold".equals( wantKey )) path = "environment/home_material_gold.png";
				else if ("stone".equals( wantKey )) path = "environment/home_material_stone.png";
				else if ("iron".equals( wantKey )) path = "environment/home_material_iron.png";
				else path = "environment/home_material_wood.png";
				gainIcon.texture( TextureCache.get( path ) );
				gainIcon.frame( 0, 0, HomeResourceArt.CROP_W, HomeResourceArt.CROP_H );
				iconKey = wantKey;
			}
			gainIcon.visible = swingOn;
			float iconScale = 0.55f;
			if (swingOn){
				//2026-12-04：铁矿需 10 次挖掘，进度按 digNeed 归一化，否则图标会一路缩到底
				float digNeed = target != null && target.type == HomeResourceNode.Type.IRON ? 10f : 1f;
				iconScale = 0.55f - 0.40f * Math.max( 0f, Math.min( 1f, mineAcc / digNeed ) );
				gainIcon.scale.set( iconScale );
			}
			gainText.visible = gainTimer > 0f;
			float floatY = gainText.visible ? (0.65f - gainTimer) * 10f : 0f;
			float iconSize = 32f * iconScale;
			gainIcon.x = Math.round( x - iconSize / 2f );
			gainIcon.y = Math.round( y - 40f - floatY );
			gainText.setPos( Math.round( x + iconSize / 2f + 1f ), Math.round( y - 36f - floatY ) );

			//携带资源：头顶小图标 + 数量（采集进度提示上方）
			boolean showCarry = carrying > 0;
			carryIcon.visible = showCarry;
			carryText.visible = showCarry;
			if (showCarry){
				String key = resourceKey();
				if (!key.equals( carryIconKey )){
					carryIcon.texture( TextureCache.get( resourceTexture( key ) ) );
					carryIcon.frame( 0, 0, HomeResourceArt.CROP_W, HomeResourceArt.CROP_H );
					carryIconKey = key;
				}
				carryIcon.x = Math.round( x - 11f );
				carryIcon.y = Math.round( y - 58f );
				carryText.text( String.valueOf( carrying ) );
				carryText.setPos( Math.round( x + 2f ), Math.round( y - 56f ) );
			}
		}

		void dispose(){
			killAndErase();
			destroy();
		}
	}

	//******************************** 单位调度 ********************************

	private void updateGarrisons( float dt ){
		if (defense != null && defense.active) return;
		garrisonScanIn -= dt;
		if (garrisonScanIn > 0f) return;
		garrisonScanIn = 0.25f;
		if (outdoorSpawnPending) syncOutdoorSoldiers();
		if (garrisonButton != null){
			int count = HomeData.garrisonCount( garrisonButtonBuilding );
			if (count != garrisonButtonCount){
				garrisonButtonCount = count;
				garrisonButton.setText( msg( "garrison_count", count, HomeGarrison.capacity( garrisonButtonBuilding ) ) );
			}
		}
		if (soldiers.isEmpty()) return;
		ArrayList<HomeBuilding> destinations = new ArrayList<>();
		for (HomeBuilding building : HomeData.buildings()){
			if (garrisonSpace( building ) > 0) destinations.add( building );
		}
		if (destinations.isEmpty()) return;
		int size = soldiers.size();
		for (int i = 0; i < size; i++){
			garrisonCursor = (garrisonCursor + 1) % size;
			Soldier soldier = soldiers.get( garrisonCursor );
			if (soldier.dead || soldier.unit == null || soldier.selected || soldier.behavior != soldier.wanderB
					|| soldier.garrisonRetryAt > Game.realTime) continue;
			soldier.garrisonRetryAt = Game.realTime + 2500L;
			HomeBuilding best = null;
			int[] bestCell = null;
			float bestDistance = Float.MAX_VALUE;
			for (HomeBuilding building : destinations){
				int[] cell = garrisonEntrance( building, soldier );
				if (cell == null) continue;
				float distance = soldier.distanceTo( cell[0] * TILE + TILE / 2f, cell[1] * TILE + TILE / 2f );
				if (distance < bestDistance){
					best = building;
					bestCell = cell;
					bestDistance = distance;
				}
			}
			if (best != null) soldier.orderGarrison( best, bestCell, true );
			return;
		}
	}

	private int garrisonSpace( HomeBuilding building ){
		if (!HomeGarrison.available( building )) return 0;
		return HomeGarrison.capacity( building ) - HomeData.garrisonCount( building ) - reservedGarrisonPlaces( building );
	}

	private int reservedGarrisonPlaces( HomeBuilding building ){
		int reserved = 0;
		for (Soldier soldier : soldiers){
			if (!soldier.dead && soldier.garrisonB.destination == building) reserved++;
		}
		return reserved;
	}

	private int[] garrisonEntrance( HomeBuilding building, Soldier soldier ){
		if (garrisonWalkable == null) garrisonWalkable = new HomePath.DefenseMap();
		return HomeGarrison.exit( building, soldier.x, soldier.y, (x, y) -> !HomePath.blockedCell( x, y )
				&& (soldier.troop.airborne() || garrisonWalkable.reachable( soldier.x, soldier.y,
						x * TILE + TILE / 2f, y * TILE + TILE / 2f )) );
	}

	/** A building click is an order when a ground soldier is selected. */
	private boolean orderGarrison( HomeBuilding building ){
		if ((defense != null && defense.active) || HomeGarrison.capacity( building ) == 0) return false;
		int ordered = 0, eligible = 0;
		boolean blocked = false;
		for (HomeUnit selected : unitOps.selectedUnits()){
			if (!(selected instanceof Soldier)) continue;
			Soldier soldier = (Soldier)selected;
			if (soldier.dead || soldier.unit == null || soldier.troop.airborne()) continue;
			eligible++;
			if (soldier.garrisonB.destination == building){
				// A repeated order keeps its reserved place.
				soldier.garrisonB.automatic = false;
				ordered++;
				continue;
			}
			if (garrisonSpace( building ) <= 0) continue;
			int[] cell = garrisonEntrance( building, soldier );
			if (cell != null){
				soldier.orderGarrison( building, cell, false );
				ordered++;
			} else blocked = true;
		}
		if (eligible == 0) return false;
		if (!HomeGarrison.available( building )) toast( msg( "garrison_unavailable" ) );
		else if (ordered == 0) toast( msg( blocked ? "garrison_blocked" : "garrison_full" ) );
		else toast( msg( "garrison_ordered", ordered, eligible ) );
		return true;
	}

	/** 清理阵亡士兵（驻军数已在阵亡瞬间扣减，这里只回收视图）。 */
	private void removeDeadSoldiers(){
		for (int i = soldiers.size() - 1; i >= 0; i--){
			Soldier s = soldiers.get( i );
			if (s.dead && s.deathTimer <= 0f){
				unitOps.unregister( s );
				s.dispose();
				soldiers.remove( i );
			}
		}
	}

	/** 2026-11-30：给新工人在建筑附近找一个没被其它工人占住的落脚点（避免完全重叠成一个）。 */
	private float[] freeWorkerSpot( float baseX, float baseY ){
		for (int r = 0; r <= 6; r++){
			for (int dy = -r; dy <= r; dy++){
				for (int dx = -r; dx <= r; dx++){
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					float sx = baseX + dx * TILE;
					float sy = baseY + dy * TILE;
					if (HomePath.blockedWorld( sx, sy )) continue;
					boolean taken = false;
					for (WorkerView w : workers){
						if (Math.hypot( w.x - sx, w.y - sy ) < 12f){ taken = true; break; }
					}
					if (!taken) return new float[]{ sx, sy };
				}
			}
		}
		return new float[]{ baseX, baseY };
	}

	/** 按建筑等级同步采集工人数量。 */
	private void syncWorkers(){
		for (int i = workers.size() - 1; i >= 0; i--){
			WorkerView w = workers.get( i );
			if (w.home == null || !HomeData.buildings().contains( w.home ) || !w.home.operational()){
				w.dispose();
				workers.remove( i );
			}
		}
		for (HomeBuilding hb : HomeData.buildings()){
			if (hb.type != HomeBuilding.Type.MINE && hb.type != HomeBuilding.Type.LUMBER) continue;
			HomeWorker.Kind kind = hb.type == HomeBuilding.Type.MINE
					? HomeWorker.Kind.MINER : HomeWorker.Kind.WOODCUTTER;
			int want = hb.workerCount();
			int have = 0;
			for (WorkerView w : workers){
				if (w.home == hb) have++;
			}
			float[] baseSpawn = HomePath.walkablePointNear( hb.centerWorldX(), hb.centerWorldY() );
			for (int i = have; i < want; i++){
				//2026-11-30：升级后新增的工人必须落在不同格，否则会和已有工人完全重叠，
				//看起来就是"多出的工人凭空消失"（面板工人数 +1，场上仍只有一把斧头/镐子）。
				float[] spot = freeWorkerSpot( baseSpawn[0], baseSpawn[1] );
				WorkerView w = new WorkerView( kind, hb, spot );
				workers.add( w );
				ysortLayer.add( w, () -> w.y );
			}
		}
	}

	/** 每帧推进：士兵、工人、牲畜、弹丸。 */
	private void updateUnits( float dt ){
		//后台检查入口：-Djump.home.bombdemo=1 在首个士兵位置播一次爆炸（不写存档，仅验证特效/音效）
		if (!bombDemoDone && System.getProperty( "jump.home.bombdemo" ) != null){
			bombDemoDone = true;
			HomeBuilding camp = HomeData.camp();
			Soldier soldier = soldiers.isEmpty() ? null : soldiers.get( 0 );
			float x = soldier != null ? soldier.x : camp != null ? camp.centerWorldX() : MAP_PX / 2f;
			float y = soldier != null ? soldier.y : camp != null ? camp.centerWorldY() : MAP_PX / 2f;
			HomeExplosionFx demo = new HomeExplosionFx( x, y,
					HomeTroop.SKELETON_BOMBER.bombRadiusPx() );
			defenseLayer.add( demo );
			explosions.add( demo );
			playSfx( Assets.Sounds.BLAST, 1f, 1f );
		}

		// Formation is recorded in the data layer during training settlement.
		List<HomeData.TrainDone> done = HomeData.tickTraining( System.currentTimeMillis(), this::reservedGarrisonPlaces );
		if (!done.isEmpty()){
			for (HomeData.TrainDone finished : done){
				HomeBuilding building = HomeData.garrisonBuilding( finished.unit.garrisonId() );
				if (building == null){
					if (spawnOutdoorSoldier( finished.unit, finished.barracks ) == null) outdoorSpawnPending = true;
				} else if (defense != null && defense.active){
					defense.reinforcements.add( building, finished.unit );
				}
			}
			if (defense != null && defense.active) defense.refreshResearchHealth();
			HomeData.saveNow();
			refreshResources();
		}
		if ((defense == null || !defense.active) && HomeData.settleTrainingGround( System.currentTimeMillis() )){
			HomeData.saveNow();
		}

		updateGarrisons( dt );
		boolean enteredGarrison = false;
		for (int i = soldiers.size() - 1; i >= 0; i--){
			Soldier s = soldiers.get( i );
			if (s.dead){
				if (s.deathTimer <= 0f) s.beginDeath();
				s.updateDeath( dt );
				if (s.deathTimer <= 0f){
					//驻军数已在阵亡瞬间扣减，这里只回收视图
					unitOps.unregister( s );
					s.dispose();
					soldiers.remove( i );
					if (s.unit != null) HomeData.saveNow();
				}
			} else {
				s.onExpGained();
				s.update( dt );
				if (s.enteredGarrison){
					unitOps.unregister( s );
					s.dispose();
					soldiers.remove( i );
					enteredGarrison = true;
				}
			}
		}
		if (enteredGarrison){
			terrainSavePending = true;
			terrainSaveTimer = 0.35f;
		}

		updateDrops( dt );

		//爆炸特效推进（自爆兵 / 未来建筑爆炸共用）
		for (int i = explosions.size() - 1; i >= 0; i--){
			HomeExplosionFx fx = explosions.get( i );
			fx.update( dt );
			if (fx.done){
				fx.destroy();
				explosions.remove( i );
			}
		}

		syncWorkers();
		boolean working = defense == null || !defense.active;
		for (WorkerView w : workers){
			w.update( dt, working );
		}

		for (LivestockView v : livestockViews){
			v.update( dt );
		}

		if (mouseView != null){
			mouseView.update( dt );
		}

		for (int i = projectiles.size() - 1; i >= 0; i--){
			Projectile p = projectiles.get( i );
			if (!p.update( dt )){
				p.destroy();
				projectiles.remove( i );
			}
		}

		//v12：单位移动后统一踏平脚下高草
		trampleUnderUnits();
	}

	/** 玩家点选到的士兵（屏幕坐标）。 */
	private Soldier soldierAt( float screenX, float screenY ){
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		Soldier best = null;
		float bestD = 18f;
		for (Soldier s : soldiers){
			if (!s.selectable()) continue;
			//以士兵脚下为锚点，向上偏移到身体中心（更符合“点身体”的直觉）
			float d = (float)Math.hypot( s.x - p.x, (s.y - 12f) - p.y );
			if (d < bestD){
				bestD = d;
				best = s;
			}
		}
		return best;
	}

	/**
	 * 点选士兵：跨端统一语义——
	 * 未选中 → 单选替换；已选中 → 打开单位信息面板（等级/经验/成长属性，v13 兵营革新）。
	 * 选中时取消该士兵的猎杀指令（与旧行为一致）。
	 */
	private void handleSoldierClick( Soldier s ){
		boolean wasSelected = unitOps.isSelected( s );
		if (!wasSelected){
			unitOps.toggleSelect( s );
			if (unitOps.isSelected( s )){
				s.prey = null;
				toast( msg( "home_unit_selected" ) );
			}
		} else {
			//再次点选已选中单位：打开单位信息面板（经验条/成长后属性）
			openUnitInfo( s );
		}
	}

	/**
	 * 单位信息面板（v13 兵营革新）：兵种名/等级/经验条/成长后属性 + 兵种特性说明。
	 * 复用建筑详情弹窗的 chrome 布局；数据实时取自绑定的单位实例（经验/等级）。
	 */
	private void openUnitInfo( final Soldier s ){
		closeInfo();
		add( new WndHomeUnitInfo( s.troop, s.level, msg( "unit_side_home" ), s.unit,
				() -> s.hp, () -> s.maxHp, () -> s.shield, s.status, () -> s.ammo, s.flySplit != null,
				s.usesRonin() ? s.ronin::amount : null, null ) );
	}

	/**
	 * 点选牲畜：派士兵猎杀（2026-11-24 家园战斗优化）。
	 * 有选中单位 → 全部选中单位猎杀该牲畜（打断携带/送货行为走 HomeBehavior 统一接口）；
	 * 无选中 → 旧逻辑（最近的空闲士兵）。
	 */
	private void orderHunt( HomeLivestock live ){
		if (unitOps.selectionCount() > 0){
			int ordered = 0;
			for (HomeUnit u : new ArrayList<>( unitOps.selectedUnits() )){
				if (u instanceof Soldier){
					Soldier s = (Soldier) u;
					if (!s.troop.targetsUnits() || !s.troop.targetsGround()) continue;
					//猎杀指令：打断当前行为（旧行为 exit 清理），进入猎杀行为
					s.prey = live;
					s.switchBehavior( s.huntB );
					ordered++;
				}
			}
			if (ordered > 0){
				toast( msg( "home_hunt_ordered" ) );
				//手机版：下达猎杀指令后自动取消选中（电脑端保持选中）
				if (!DeviceCompat.isDesktop()){
					unitOps.clearSelection();
				}
				return;
			}
		}
		Soldier best = null;
		float bestD = Float.MAX_VALUE;
		for (Soldier s : soldiers){
			if (s.dead || !s.troop.targetsUnits() || !s.troop.targetsGround() || s.carrying > 0 || s.prey != null) continue;
			float d = (float)Math.hypot( s.x - live.centerWorldX(), s.y - live.centerWorldY() );
			if (d < bestD){
				bestD = d;
				best = s;
			}
		}
		if (best == null && (defense == null || !defense.active)) best = callGarrisonHunter( live );
		if (best == null){
			toast( msg( "home_no_idle_unit" ) );
			return;
		}
		//猎杀指令：打断当前行为（旧行为 exit 清理），进入猎杀行为
		best.prey = live;
		best.switchBehavior( best.huntB );
		toast( msg( "home_hunt_ordered" ) );
	}

	private Soldier callGarrisonHunter( HomeLivestock live ){
		if (garrisonWalkable == null) garrisonWalkable = new HomePath.DefenseMap();
		HomeBuilding origin = null;
		HomeData.TroopUnit hunter = null;
		int[] exit = null;
		float bestDistance = Float.MAX_VALUE;
		float targetX = live.centerWorldX(), targetY = live.centerWorldY();
		for (HomeBuilding building : HomeData.buildings()){
			if (!HomeGarrison.available( building )) continue;
			for (HomeData.TroopUnit unit : HomeData.garrisonRoster( building )){
				if (!unit.troop.targetsUnits() || !unit.troop.targetsGround()) continue;
				int[] candidate = HomeGarrison.exit( building, targetX, targetY,
						(x, y) -> freeSoldierCell( x, y, unit.troop ) && (unit.troop.airborne()
								|| garrisonWalkable.reachable( x * TILE + TILE / 2f, y * TILE + TILE / 2f, targetX, targetY )) );
				if (candidate == null) continue;
				float distance = Math.abs( candidate[0] * TILE + TILE / 2f - targetX )
						+ Math.abs( candidate[1] * TILE + TILE / 2f - targetY );
				if (distance < bestDistance){
					origin = building;
					hunter = unit;
					exit = candidate;
					bestDistance = distance;
				}
				break;
			}
		}
		return hunter == null ? null : deployGarrisonUnit( origin, hunter, exit );
	}

	/** 玩家点选到的牲畜（屏幕坐标）。 */
	private HomeLivestock livestockAtScreen( float screenX, float screenY ){
		PointF p = Camera.main.screenToCamera( (int)screenX, (int)screenY );
		return HomeData.livestockAt( p.x, p.y );
	}

	/** 牲畜被击杀：移除并刷新视图。 */
	private void killLivestock( HomeLivestock live ){
		HomeData.removeLivestock( live );
		buildField( false );
		HomeData.saveNow();
	}

	/** 弹丸命中回调（牲畜目标用，避免 Projectile 直接依赖 Soldier 状态）。 */
	private interface ProjectileImpact {
		void hit();
	}

	/**
	 * 防御战飞行弹丸：箭矢/长矛/投矛，命中落点才结算伤害。
	 * <p>2026-11-24 家园战斗优化：新增抛射弧线弹道（弓箭兵箭矢、投矛哥布林投矛），
	 * 弧高 = 0.35 × 起点到落点距离，落点全程锁定目标（目标死亡则飞往最后落点落空）；
	 * 抛射与直线弹道均不受单位阻挡（弹道层天然无视重叠单位）。基础炮塔保持直线。
	 */
	private class Projectile {

		Image img;
		float x, y;
		final Monster targetM;
		final Soldier targetS;
		final HomeLivestock targetL;
		final ProjectileImpact impact;
		/** v13 兵营革新：发射者士兵引用（远程命中时把中毒附伤/击退/经验登记带进统一结算组件）。 */
		Soldier attackerM;
		float damage, speed;
		boolean spear;
		/** 弧高（px），0 = 直线弹道。 */
		float arcH;
		float startX, startY;
		/** 弧线进度（0~1），角度跟随瞬时速度矢量用。 */
		float progress;
		/** 已飞行距离（px）。 */
		float traveled;
		/** 锁定落点：目标存活时实时刷新，目标死亡后定格在最后位置。 */
		float lockX, lockY;
		/** 炮塔炮弹：固定落点、不追踪；落地走范围伤害。 */
		boolean cannonShell, fixedLanding;
		float splashOuterPx, splashInnerPx, splashRatio;
		float trailTimer;
		/** 弓箭手的箭矢：参考精灵保卫战，开火即锁定预判落点，飞行中不再追踪。 */
		boolean ballisticArrow;
		boolean corrosionBolt;
		/** 固定飞行时长（秒），仅箭矢使用。 */
		float flightTime;
		/** 开火瞬间的朝向（度），飞行中保持不变。 */
		float aimAngle;
		/** 箭矢命中判定半径（px）：参考精灵保卫战 arrow.hit_distance = 0.45 格。 */
		static final float ARROW_HIT_RADIUS_PX = 0.45f * TILE;

		/** 命中回调（牲畜目标用）。 */
		Projectile( float x, float y, Monster target, float damage, float speed, boolean spear, int tint ){
			this( x, y, target, damage, speed, spear, tint, 0f );
		}

		Projectile( float x, float y, Monster target, float damage, float speed, boolean spear, int tint, float arcHeight ){
			this.x = x;
			this.y = y;
			this.targetM = target;
			this.targetS = null;
			this.targetL = null;
			this.impact = null;
			init( damage, speed, spear, tint, arcHeight );
		}

		/** v13 兵营革新：士兵 → 怪物的箭矢（携带攻击者，命中走统一结算组件）。 */
		Projectile( float x, float y, Soldier attacker, Monster target, float damage, float speed, boolean spear, int tint, float arcHeight ){
			this( x, y, target, damage, speed, spear, tint, arcHeight );
			this.attackerM = attacker;
			corrosionBolt = attacker.troop == HomeTroop.CORROSIVE_SLIME;
			if (corrosionBolt) fixedLanding = true;
			else if (!spear) aimArrow();
		}

		/** 怪物 → 士兵的弹丸（投矛哥布林抛射）。 */
		Projectile( float x, float y, Soldier target, float damage, float speed, boolean spear, int tint, float arcHeight ){
			this.x = x;
			this.y = y;
			this.targetM = null;
			this.targetS = target;
			this.targetL = null;
			this.impact = null;
			init( damage, speed, spear, tint, arcHeight );
		}

		/** 士兵 → 牲畜的箭矢（命中后由回调结算伤害/携肉）。 */
		Projectile( float x, float y, HomeLivestock target, ProjectileImpact impact,
				float damage, float speed, boolean spear, int tint, float arcHeight ){
			this.x = x;
			this.y = y;
			this.targetM = null;
			this.targetS = null;
			this.targetL = target;
			this.impact = impact;
			init( damage, speed, spear, tint, arcHeight );
			if (!spear) aimArrow();
		}

		/**
		 * 参考精灵保卫战箭矢弹道：开火瞬间按目标速度算提前量并锁定落点，
		 * 飞行时长 = 0.30 + 0.10×距离（上限 0.75 秒），
		 * 弧高 = 0.20 + 0.08×距离（上限 0.9 格），箭头朝向固定为开火方向。
		 */
		private void aimArrow(){
			ballisticArrow = true;
			float distPx = (float)Math.hypot( lockX - startX, lockY - startY );
			float distCells = distPx / TILE;
			flightTime = Math.min( 0.75f, 0.30f + 0.10f * distCells );
			float vx = targetM != null ? targetM.velX : 0f;
			float vy = targetM != null ? targetM.velY : 0f;
			if (vx != 0f) lockX += vx * flightTime + Random.Float( 0f, 0.10f * TILE );
			if (vy != 0f) lockY += vy * flightTime + Random.Float( -0.10f * TILE, 0f );
			arcH = Math.min( 0.9f, 0.20f + 0.08f * distCells ) * TILE;
			float aimDist = (float)Math.hypot( lockX - startX, lockY - startY );
			speed = aimDist / flightTime;
			aimAngle = (float)Math.toDegrees( Math.atan2( lockY - startY, lockX - startX ) );
		}

		/** 炮塔炮弹：固定预判落点 + 落地范围伤害。 */
		Projectile( float x, float y, Monster target, float damage, float speed, boolean spear, int tint,
				float arcHeight, boolean cannonShell, float landX, float landY,
				float splashOuterPx, float splashInnerPx, float splashRatio ){
			this.x = x;
			this.y = y;
			this.targetM = target;
			this.targetS = null;
			this.targetL = null;
			this.impact = null;
			this.cannonShell = cannonShell;
			this.fixedLanding = cannonShell;
			this.splashOuterPx = splashOuterPx;
			this.splashInnerPx = splashInnerPx;
			this.splashRatio = splashRatio;
			init( damage, speed, spear, tint, arcHeight );
			lockX = landX;
			lockY = landY;
		}

		private void init( float damage, float speed, boolean spear, int tint, float arcHeight ){
			this.damage = damage;
			this.speed = speed;
			this.spear = spear;
			this.arcH = arcHeight;
			this.startX = x;
			this.startY = y;
			this.progress = 0f;
			this.traveled = 0f;
			lockX = targetX();
			lockY = targetY();

			img = new Image( cannonShell ? HomeBuildingArt.CANNON_PROJECTILE
					: spear ? "sprites/elfdefense/proj_spear.png"
					: "sprites/elfdefense/proj_arrow.png" );
			img.origin.set( img.width / 2f, img.height / 2f );
			// 长矛弹道原图 32×8，在家园小地图里 0.6 倍视觉大小更接近参考游戏；
			// 箭矢放大到 1.25 倍，保证弧线弹道清晰可见（2026-11-25）
			// 炮塔炮弹按参考口径 0.40 格。
			img.scale.set( cannonShell ? 0.40f : spear ? 0.6f : 1.25f );
			if (tint != 0xFFFFFFFF) img.hardlight( tint );
			defenseLayer.add( img );
			sync();
		}

		boolean targetAlive(){
			if (targetM != null) return !targetM.dead;
			if (targetS != null) return !targetS.dead;
			return targetL != null && targetL.alive();
		}

		float targetX(){
			if (targetM != null) return targetM.x;
			if (targetS != null) return targetS.x;
			return targetL.centerWorldX();
		}

		float targetY(){
			if (targetM != null) return targetM.y;
			if (targetS != null) return targetS.y;
			return targetL.centerWorldY();
		}

		boolean update( float dt ){
			if (!fixedLanding && !ballisticArrow && targetAlive()){
				lockX = targetX();
				lockY = targetY();
			}
			if (arcH <= 0f){
				// 直线弹道：追踪锁定落点（目标死亡则飞到最后位置落空）
				float dx = lockX - x, dy = lockY - y;
				float len = (float)Math.hypot( dx, dy );
				float step = speed * dt;
				if (corrosionBolt && len > 0f){
					float distance = Math.min( step + 4f, len );
					int slices = Math.max( 1, (int)Math.ceil( distance / 3f ) );
					for (int i = 1; i <= slices; i++){
						float t = distance * i / (len * slices);
						if (HomePath.blockedWorld( x + dx * t, y + dy * t )) return false;
					}
				}
				if (len <= step + 4f){
					if (cannonShell){
						if (defense != null) defense.cannonExplode( lockX, lockY, Math.round( damage ) );
					} else if (targetAlive()){
						damageTarget();
					}
					return false;
				}
				x += dx / len * step;
				y += dy / len * step;
				sync();
				return true;
			}
			// 抛射弧线：进度按飞行距离推进；炮弹为固定落点，箭矢/投矛实时跟随目标
			float dx = lockX - startX, dy = lockY - startY;
			float len = (float)Math.hypot( dx, dy );
			traveled += speed * dt;
			float p = len > 0f ? Math.min( 1f, traveled / len ) : 1f;
			progress = p;
			x = startX + dx * p;
			y = startY + dy * p - arcH * 4f * p * (1f - p);
			if (cannonShell && defense != null){
				trailTimer += dt;
				if (trailTimer >= 0.055f){
					trailTimer -= 0.055f;
					defense.spawnPuff( x, y, TILE * 0.30f, 0.20f, 0.6f,
							0xFFFFFFFF, HomeBuildingArt.FX_PUFF );
				}
			}
			if (p >= 1f){
				if (cannonShell){
					if (defense != null) defense.cannonExplode( lockX, lockY, Math.round( damage ) );
				} else if (ballisticArrow){
					// 参考精灵保卫战：箭矢只命中落点 0.45 格内的目标，目标走开即射空
					if (targetAlive() && Math.hypot( targetX() - lockX, targetY() - lockY ) <= ARROW_HIT_RADIUS_PX){
						damageTarget();
					}
				} else if (targetAlive()){
					damageTarget();
				}
				return false;
			}
			sync();
			return true;
		}

		void damageTarget(){
			playSfx( Assets.Sounds.HIT_ARROW, 0.8f, 0.95f + Random.Float() * 0.1f );
			if (targetM != null){
				if (corrosionBolt && Math.hypot( targetM.x - lockX, targetM.y - lockY ) > ARROW_HIT_RADIUS_PX) return;
				if (attackerM != null && defense != null){
					//v13 兵营革新：士兵远程命中走统一结算组件（经验登记/蛇毒附伤/柴狼击退）
					defense.soldierHitMonster( attackerM, targetM, Math.round( damage ) );
					if (corrosionBolt && targetM.isMeleeGroundUnit()){
						for (Monster monster : defense.monsters){
							if (!monster.dead && Math.hypot( monster.x - lockX, monster.y - lockY ) <= TILE * 0.5f){
								monster.status.applyCorrosiveSlime( attackerM );
							}
						}
					}
				} else {
					targetM.takeDamage( damage, HomeDamage.PHYSICAL );
				}
			} else if (targetS != null && defense != null){
				//投矛哥布林的矛属于远程攻击，不触发蛇对"步兵"的闪避（meleeGround = false）
				defense.damageSoldier( targetS, damage, HomeDamage.PHYSICAL, false );
			} else if (targetL != null && impact != null){
				impact.hit();
			}
		}

		void sync(){
			if (ballisticArrow){
				// 参考精灵保卫战：箭头朝向按开火方向固定，不随弧线切线摆动
				img.angle = aimAngle;
			} else {
				float vx, vy;
				if (arcH <= 0f){
					vx = lockX - x;
					vy = lockY - y;
				} else {
					// 角度跟随瞬时速度矢量（含弧高分量）
					vx = lockX - startX;
					vy = (lockY - startY) - arcH * 4f * (1f - 2f * progress);
				}
				img.angle = (float)Math.toDegrees( Math.atan2( vy, vx ) );
			}
			// noosa 的旋转支点会随 scale 缩放，居中要减 origin × scale
			img.x = x - img.origin.x * img.scale.x;
			img.y = y - img.origin.y * img.scale.y;
		}

		void destroy(){
			img.killAndErase();
			img.destroy();
		}
	}

	/** 炮口火光：极短的星芒，避免连发时糊成一片。 */
	private class Flash {

		final Image img;
		float life = 0.09f;

		Flash( float x, float y ){
			img = new Image( "sprites/elfdefense/fx_spark.png" );
			img.origin.set( img.width / 2f, img.height / 2f );
			img.scale.set( 0.9f );
			img.hardlight( 0xFFFFD24A );
			img.x = x - img.origin.x * img.scale.x;
			img.y = y - img.origin.y * img.scale.y;
			defenseLayer.add( img );
		}

		boolean update( float dt ){
			life -= dt;
			if (life <= 0f) return false;
			img.alpha( Math.min( 1f, life / 0.09f ) );
			return true;
		}

		void destroy(){
			img.killAndErase();
			img.destroy();
		}
	}

	//******************************** 建造菜单 ********************************

	/** 资源详情面板（2026-11-25）：点击顶栏资源图标弹出，显示当前量/容量/每小时产出/描述。 */
	private class ResourceDetailPanel extends Group {
		private final int resource;
		private final RenderedTextBlock curLine;
		private final float centerX;
		private int shown, shownCap;
		private TextButton claim;

		@Override
		public void update(){
			super.update();
			String key = RES_KEYS[resource];
			int cur = HomeData.amount( key ), cap = HomeData.capacity( key );
			if (shown == cur && shownCap == cap) return;
			shown = cur;
			shownCap = cap;
			curLine.text( cap == Integer.MAX_VALUE ? msg( "res_unlimited", cur ) : msg( "res_current", cur, cap ) );
			curLine.setPos( align( centerX - curLine.width()/2f ), curLine.top() );
			if (claim != null) claim.active = cur < cap;
		}

		ResourceDetailPanel( int index ){
			resource = index;
			camera = uiCamera;

			Button blocker = new Button() {
				@Override
				protected void onClick(){
					closeResourceDetail();
				}
			};
			blocker.setRect( 0, 0, W, H );
			add( blocker );

			ColorBlock scrim = new ColorBlock( W, H, SCRIM );
			scrim.x = 0; scrim.y = 0;
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			float pw = Math.min( availW - 20f, 232f );
			int pendingLoot = HomeData.pendingRaidLoot( index );
			float ph = Math.min( pendingLoot > 0 ? 206f : 170f, availH - 12f );
			float px = align( safe.left + (availW - pw) / 2f );
			float py = align( safe.top + (availH - ph) / 2f );

			NinePatch chrome = homePanelChrome();
			chrome.x = px; chrome.y = py;
			chrome.size( pw, ph );
			add( chrome );

			float ix = px + chrome.marginLeft();
			float iy = py + chrome.marginTop();
			float iw = pw - chrome.marginHor();

			String key = RES_KEYS[index];
			String name = resourceName( key );
			int cur = HomeData.amount( key );
			int cap = HomeData.capacity( key );
			boolean unlimited = cap == Integer.MAX_VALUE;

			//标题：图标 + 资源名
			Image icon = HomeResourceArt.icon( index, 24f );
			icon.x = align( ix + (iw - icon.width()) / 2f );
			icon.y = align( iy + 2f );
			add( icon );

			RenderedTextBlock title = renderTextBlock( name, 12 );
			title.hardlight( GOLD );
			title.setPos( align( ix + (iw - title.width()) / 2f ), align( icon.y + icon.height * 0.75f + 2f ) );
			add( title );

			//当前量 / 容量
			String curText;
			if (unlimited){
				curText = msg( "res_unlimited", cur );
			} else {
				curText = msg( "res_current", cur, cap );
			}
			shown = cur;
			shownCap = cap;
			centerX = ix + iw/2f;
			curLine = renderTextBlock( curText, 9 );
			curLine.hardlight( TEXT );
			curLine.setPos( align( ix + (iw - curLine.width()) / 2f ), align( title.bottom() + 6f ) );
			add( curLine );

			//每小时产出
			int hourly = hourlyProduce( key );
			String prodText = hourly > 0 ? msg( "res_hourly", hourly ) : msg( "res_no_produce" );
			RenderedTextBlock prodLine = renderTextBlock( prodText, 8 );
			prodLine.hardlight( hourly > 0 ? 0x88FF88 : TEXT_DIM );
			prodLine.setPos( align( ix + (iw - prodLine.width()) / 2f ), align( curLine.bottom() + 4f ) );
			add( prodLine );

			//资源描述
			String desc = msg( "res_desc_" + key );
			RenderedTextBlock descBlock = renderTextBlock( desc, 7 );
			descBlock.hardlight( TEXT_DIM );
			descBlock.maxWidth( (int)iw );
			descBlock.setPos( align( ix + (iw - descBlock.width()) / 2f ), align( prodLine.bottom() + 6f ) );
			add( descBlock );

			if (pendingLoot > 0){
				claim = new TextButton( msg( "raid_claim_loot", pendingLoot ),
						Chrome.Type.RED_BUTTON, TEXT, () -> {
					if (HomeData.claimRaidLoot( index, key ) > 0){
						HomeData.saveNow();
						refreshResources();
						openResourceDetail( index );
					}
				} );
				claim.setRect( align( ix ), align( py + ph - chrome.marginBottom() - 48f ), align( iw ), 21 );
				claim.active = cur < cap;
				add( claim );
			}
			TextButton close = new TextButton( msg( "cancel" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeResourceDetail();
				}
			} );
			layoutPanelButtons( this, ix, iw, py + ph - chrome.marginBottom(), close );
		}
	}

	private class BuildMenuPanel extends Group {

		private static final float CARD_H = 54f;
		private static final float SECTION_H = 13f;
		private static final float GAP = 3f;
		private static final float TAB_H = 19f;
		private final float detailH;
		private final int[] CONVEYOR_SINGLE_COST = {5, 5, 0, 0, 2, 0};

		private final float ix, iy, iw, listY, listH, detailY;
		private final int cols;
		private final ArrayList<BuildSection> allSections = new ArrayList<>();
		private int activeTab = 0;
		private BuildEntry selected;
		private Group tabBar;
		private ScrollPane pane;
		private BuildList currentList;
		private Group detailBar;

		private class BuildEntry {
			final HomeBuilding.Type type;
			final boolean conveyor;
			final int[] cost;
			final boolean afford;
			final boolean limitReached;
			final boolean campLocked;
			final int reqCampLevel;
			final String badge;
			final boolean badgeRed;
			final String metaText;
			final String descText;
			final Runnable onConfirm;

			BuildEntry( HomeBuilding.Type type, boolean conveyor, int[] cost, boolean afford,
					boolean limitReached, boolean campLocked, int reqCampLevel,
					String badge, boolean badgeRed, String metaText, String descText, Runnable onConfirm ){
				this.type = type;
				this.conveyor = conveyor;
				this.cost = cost;
				this.afford = afford;
				this.limitReached = limitReached;
				this.campLocked = campLocked;
				this.reqCampLevel = reqCampLevel;
				this.badge = badge;
				this.badgeRed = badgeRed;
				this.metaText = metaText;
				this.descText = descText;
				this.onConfirm = onConfirm;
			}

			String title(){
				return conveyor ? msg( "conveyor_title" ) : HomeScene.buildingName( type );
			}

			boolean unavailable(){
				return limitReached || campLocked;
			}
		}

		private class BuildSection {
			final int tabIndex;
			final String title;
			final ArrayList<BuildEntry> entries;

			BuildSection( int tabIndex, String title, ArrayList<BuildEntry> entries ){
				this.tabIndex = tabIndex;
				this.title = title;
				this.entries = entries;
			}
		}

		BuildMenuPanel(){
			camera = uiCamera;

			Button blocker = new Button() {
				@Override
				protected void onClick(){
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeBuildMenu();
				}
			};
			blocker.setRect( 0, 0, W, H );
			add( blocker );

			ColorBlock scrim = new ColorBlock( W, H, SCRIM );
			scrim.x = 0; scrim.y = 0;
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			float pw = Math.min( availW - 8f, 360f );
			float ph = Math.min( availH - 8f, 440f );
			float px = align( safe.left + (availW - pw) / 2f );
			float py = align( safe.top + (availH - ph) / 2f );

			//吞掉面板内部点击，避免落到背后 scrim 误关窗口
			Button panelCatcher = new Button() {
				@Override protected void onClick(){}
			};
			panelCatcher.setRect( px, py, pw, ph );
			add( panelCatcher );

			NinePatch chrome = homePanelChrome();
			chrome.x = px; chrome.y = py;
			chrome.size( pw, ph );
			add( chrome );

			ix = px + chrome.marginLeft();
			iy = py + chrome.marginTop();
			iw = pw - chrome.marginHor();

			RenderedTextBlock title = renderTextBlock( msg( "build_title" ), 11 );
			title.hardlight( GOLD );
			title.setPos( align( ix + (iw - title.width()) / 2f ), align( iy + 1f ) );
			add( title );

			//右上角紧凑关闭按钮，释放底栏空间给网格与选中详情条
			TextButton closeX = new TextButton( "×", Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeBuildMenu();
				}
			} );
			closeX.setRect( align( ix + iw - 22f ), align( iy - 1f ), 22f, 18f );
			add( closeX );

			//分组构建（运输带正式纳入生产分组卡片）
			addBuildingSection( 1, msg( "build_group_produce" ), true,
					HomeBuilding.Type.LUMBER, HomeBuilding.Type.MINE, HomeBuilding.Type.MILL,
					HomeBuilding.Type.ALCHEMY_FACTORY, HomeBuilding.Type.FARM );
			addBuildingSection( 2, msg( "build_group_defense" ), false,
					HomeBuilding.Type.WALL, HomeBuilding.Type.TOWER, HomeBuilding.Type.CRYSTAL_TOWER,
					HomeBuilding.Type.SPEAR_TOWER, HomeBuilding.Type.ARCHER_TOWER,
					HomeBuilding.Type.CANNON_TOWER );
			addBuildingSection( 2, msg( "build_group_traps", HomeData.trapCount(), HomeData.TRAP_LIMIT ), false,
					HomeBuilding.Type.DART_TRAP, HomeBuilding.Type.TOXIC_TRAP, HomeBuilding.Type.WARP_TRAP );
			addBuildingSection( 3, msg( "build_group_function" ), false,
					HomeBuilding.Type.BARRACKS, HomeBuilding.Type.BATTLE_POTION_ROOM,
					HomeBuilding.Type.TRAINING_GROUND, HomeBuilding.Type.LIBRARY,
					HomeBuilding.Type.UNIVERSITY, HomeBuilding.Type.ALCHEMY );
			addBuildingSection( 4, msg( "build_group_storage" ), false,
					HomeBuilding.Type.WOOD_STORAGE, HomeBuilding.Type.STONE_STORAGE,
					HomeBuilding.Type.FOOD_STORAGE, HomeBuilding.Type.ALCHEMY_STORAGE );

			//手机窄屏 2 列，中屏 3 列，宽横屏 4 列
			cols = iw >= 310f ? 4 : iw >= 195f ? 3 : 2;
			detailH = iw < 210f ? 58f : 50f;
			float tabY = iy + 20f;
			listY = tabY + TAB_H + 4f;
			detailY = py + ph - chrome.marginBottom() - detailH;
			listH = Math.max( 60f, detailY - 4f - listY );

			buildTabs( tabY );
			rebuildGrid();
		}

		private void addBuildingSection( int tabIndex, String sectionTitle, boolean includeConveyor,
				HomeBuilding.Type... types ){
			ArrayList<BuildEntry> entries = new ArrayList<>();
			for (HomeBuilding.Type type : types){
				if (HomeData.buildableTypes().contains( type )){
					entries.add( makeBuildingEntry( type ) );
				}
			}
			if (includeConveyor){
				entries.add( makeConveyorEntry() );
			}
			if (!entries.isEmpty()){
				allSections.add( new BuildSection( tabIndex, sectionTitle, entries ) );
			}
		}

		private BuildEntry makeConveyorEntry(){
			final boolean campLocked = HomeData.campLevel() < 5;
			final boolean afford = HomeData.canAfford( CONVEYOR_SINGLE_COST );
			String badge = msg( "build_camp_short", 5 );
			String meta = "1×1 · " + msg( "training_camp", 5 );
			return new BuildEntry( null, true, CONVEYOR_SINGLE_COST, afford, false, campLocked, 5,
					badge, campLocked, meta, msg( "conveyor_desc" ), () -> {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				openConveyorTools();
			} );
		}

		private BuildEntry makeBuildingEntry( final HomeBuilding.Type type ){
			int[] cost = HomeData.buildCost( type );
			final boolean afford = HomeData.canAfford( cost );

			final boolean barracksLimit = type == HomeBuilding.Type.BARRACKS
					&& HomeData.countType( HomeBuilding.Type.BARRACKS ) >= HomeData.MAX_BARRACKS;
			final boolean farmLimit = type == HomeBuilding.Type.FARM
					&& HomeData.farmCount() >= HomeData.farmLimit();
			final boolean storageLimit = type.storage()
					&& HomeData.countType( type ) >= HomeData.storageLimit( type );
			final boolean libraryLimit = type == HomeBuilding.Type.LIBRARY && HomeData.library() != null;
			final boolean universityLimit = type == HomeBuilding.Type.UNIVERSITY && HomeData.university() != null;
			final boolean potionRoomLimit = type == HomeBuilding.Type.BATTLE_POTION_ROOM && HomeData.battlePotionRoom() != null;
			final boolean trainingGroundLimit = type == HomeBuilding.Type.TRAINING_GROUND && HomeData.trainingGround() != null;
			final boolean cannonLimit = type == HomeBuilding.Type.CANNON_TOWER
					&& HomeData.countType( type ) >= HomeData.cannonTowerLimit();
			final boolean productionLimit = type.produces() && HomeData.countType( type ) >= HomeData.productionLimit( type );
			final boolean trapLimit = type.trap() && HomeData.trapLimitReached( type );
			final boolean limitReached = barracksLimit || farmLimit || storageLimit || libraryLimit || cannonLimit
					|| productionLimit || trapLimit || universityLimit || trainingGroundLimit || potionRoomLimit;

			int reqCamp = 0;
			if (type == HomeBuilding.Type.BATTLE_POTION_ROOM && HomeData.campLevel() < 2) reqCamp = 2;
			else if (type == HomeBuilding.Type.TRAINING_GROUND && HomeData.campLevel() < HomeData.trainingGroundCampLevel()){
				reqCamp = HomeData.trainingGroundCampLevel();
			}
			final int finalReqCamp = reqCamp;
			final boolean campLocked = reqCamp > 0;

			String badge = null;
			boolean badgeRed = limitReached || campLocked;
			if (campLocked){
				badge = msg( "build_camp_short", reqCamp );
			} else if (limitReached){
				badge = msg( "build_limit_short" );
			} else if (type == HomeBuilding.Type.BARRACKS){
				badge = HomeData.countType( type ) + "/" + HomeData.MAX_BARRACKS;
			} else if (type == HomeBuilding.Type.FARM){
				badge = HomeData.farmCount() + "/" + HomeData.farmLimit();
			} else if (type.produces()){
				badge = HomeData.countType( type ) + "/" + HomeData.productionLimit( type );
			} else if (type.storage()){
				badge = HomeData.countType( type ) + "/" + HomeData.storageLimit( type );
			} else if (type.trap()){
				badge = HomeData.countType( type ) + "/" + HomeData.TRAP_TYPE_LIMIT;
			} else if (type == HomeBuilding.Type.LIBRARY || type == HomeBuilding.Type.UNIVERSITY
					|| type == HomeBuilding.Type.BATTLE_POTION_ROOM || type == HomeBuilding.Type.TRAINING_GROUND){
				badge = "0/1";
			} else if (type == HomeBuilding.Type.CANNON_TOWER){
				badge = HomeData.countType( type ) + "/" + HomeData.cannonTowerLimit();
			}

			String footprint = type.w() + "×" + type.h();
			String meta = badge != null ? badge + " · " + footprint : footprint;
			String descKey = buildingDescKey( type );
			String desc = descKey != null ? msg( descKey ) : "";

			return new BuildEntry( type, false, cost, afford, limitReached, campLocked, finalReqCamp,
					badge, badgeRed, meta, desc, () -> {
				if (productionLimit || trapLimit){
					toast( msg( "placement_limit" ) );
					return;
				}
				if (barracksLimit){
					toast( msg( "barracks_limit" ) );
					return;
				}
				if (farmLimit){
					toast( msg( "farm_limit" ) );
					return;
				}
				if (storageLimit){
					toast( msg( "storage_limit" ) );
					return;
				}
				if (libraryLimit || universityLimit || potionRoomLimit || trainingGroundLimit){
					toast( msg( "placement_limit" ) );
					return;
				}
				if (campLocked){
					toast( msg( "training_camp", finalReqCamp ) );
					return;
				}
				if (cannonLimit){
					toast( msg( "cannon_tower_limit" ) );
					return;
				}
				if (!afford){
					toast( msg( "build_no_res" ) );
					return;
				}
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				startPlacement( type );
			} );
		}

		private void buildTabs( float tabY ){
			if (tabBar != null){
				erase( tabBar );
				tabBar.destroy();
			}
			tabBar = new Group();
			add( tabBar );
			String[] labels = {
					msg( "build_tab_all" ), msg( "build_group_produce" ), msg( "build_group_defense" ),
					msg( "build_group_function" ), msg( "build_group_storage" )
			};
			float tabGap = 2f;
			float tabW = (iw - tabGap * (labels.length - 1)) / labels.length;
			for (int i = 0; i < labels.length; i++){
				final int tabIdx = i;
				boolean active = (i == activeTab);
				float tx = align( ix + i * (tabW + tabGap) );
				ColorBlock border = new ColorBlock( tabW, TAB_H, active ? 0xFFE8BE66 : 0xAA5E4A34 );
				border.x = tx; border.y = tabY;
				tabBar.add( border );
				ColorBlock fill = new ColorBlock( Math.max( 1f, tabW - 2f ), Math.max( 1f, TAB_H - 2f ),
						active ? 0xFF6C4C22 : 0xDD2B2117 );
				fill.x = tx + 1f; fill.y = tabY + 1f;
				tabBar.add( fill );

				RenderedTextBlock lbl = renderTextBlock( labels[i], 7 );
				lbl.hardlight( active ? 0xFFF5D6 : 0xB9AA94 );
				CampPalette.center( lbl, tx + tabW / 2f, tabY + TAB_H / 2f, tabW - 4f, TAB_H - 4f );
				tabBar.add( lbl );

				Button hit = new Button() {
					@Override
					protected void onClick(){
						if (activeTab == tabIdx) return;
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						activeTab = tabIdx;
						buildTabs( tabY );
						rebuildGrid();
					}
				};
				hit.setRect( tx, tabY, tabW, TAB_H );
				tabBar.add( hit );
			}
		}

		private void rebuildGrid(){
			if (pane != null){
				erase( pane );
				pane.destroy();
			}
			ArrayList<BuildSection> shown = new ArrayList<>();
			boolean selectedVisible = false;
			BuildEntry firstEntry = null;
			for (BuildSection s : allSections){
				if (activeTab == 0 || s.tabIndex == activeTab){
					shown.add( s );
					for (BuildEntry e : s.entries){
						if (firstEntry == null) firstEntry = e;
						if (e == selected) selectedVisible = true;
					}
				}
			}
			if (!selectedVisible) selected = firstEntry;

			float cardW = (iw - GAP * (cols - 1)) / cols;
			float contentH = 0f;
			for (BuildSection s : shown){
				int rows = (s.entries.size() + cols - 1) / cols;
				contentH += SECTION_H + rows * CARD_H + (rows - 1) * GAP + GAP + 2f;
			}
			contentH = Math.max( contentH, 1f );

			currentList = new BuildList( iw, contentH );
			pane = new ScrollPane( currentList ) {
				@Override
				protected void onTap( float x, float y, float startX, float startY ) {
					if (Math.hypot( x - startX, y - startY ) > 8) return;
					for (BuildCard card : currentList.cards){
						if (card.background.overlapsPoint( startX, startY ) && card.background.overlapsPoint( x, y )){
							if (selected == card.entry){
								card.entry.onConfirm.run();
							} else {
								Sample.INSTANCE.play( Assets.Sounds.CLICK );
								selected = card.entry;
								refreshSelectionHighlight();
								rebuildDetailBar();
							}
							return;
						}
					}
				}
			};
			add( pane );

			float y = 0f;
			for (BuildSection s : shown){
				addSection( currentList, iw, y, s.title );
				y += SECTION_H;
				for (int k = 0; k < s.entries.size(); k++){
					int r = k / cols;
					int c = k % cols;
					float cx = c * (cardW + GAP);
					float cy = y + r * (CARD_H + GAP);
					buildCompactCard( currentList, s.entries.get( k ), cx, cy, cardW, CARD_H );
				}
				int rows = (s.entries.size() + cols - 1) / cols;
				y += rows * CARD_H + (rows - 1) * GAP + GAP + 2f;
			}

			pane.setRect( align( ix ), align( listY ), align( iw ), listH );
			rebuildDetailBar();
		}

		private void refreshSelectionHighlight(){
			if (currentList == null) return;
			for (BuildCard card : currentList.cards){
				boolean isSel = (card.entry == selected);
				card.applyStyle( isSel );
			}
		}

		private void rebuildDetailBar(){
			if (detailBar != null){
				erase( detailBar );
				detailBar.destroy();
			}
			detailBar = new Group();
			add( detailBar );

			ColorBlock border = new ColorBlock( iw, detailH, 0xCCC99B4E );
			border.x = ix; border.y = detailY;
			detailBar.add( border );
			ColorBlock fill = new ColorBlock( Math.max( 1f, iw - 2f ), Math.max( 1f, detailH - 2f ), 0xEE19130D );
			fill.x = ix + 1f; fill.y = detailY + 1f;
			detailBar.add( fill );

			if (selected == null) return;

			//左侧小图托台
			float stageSize = 24f;
			float stageX = ix + 4f;
			float stageY = detailY + (detailH - stageSize) / 2f;
			ColorBlock stage = new ColorBlock( stageSize, stageSize, 0xFF282016 );
			stage.x = stageX; stage.y = stageY;
			detailBar.add( stage );
			Image icon = entryIcon( selected );
			if (icon != null){
				float max = 20f;
				float sc = Math.min( max / Math.max( 1f, icon.width ), max / Math.max( 1f, icon.height ) );
				icon.scale.set( sc );
				icon.x = stageX + (stageSize - icon.width * sc) / 2f;
				icon.y = stageY + (stageSize - icon.height * sc) / 2f;
				detailBar.add( icon );
			}

			float btnW = Math.min( 50f, Math.max( 38f, iw * 0.25f ) );
			float btnH = 22f;
			float btnX = align( ix + iw - btnW - 4f );
			float btnY = align( detailY + detailH - btnH - 4f );

			float textX = stageX + stageSize + 4f;
			float titleW = Math.max( 40f, iw - (textX - ix) - 6f );
			float descW = Math.max( 40f, btnX - textX - 4f );

			RenderedTextBlock nameLine = renderTextBlock( selected.title() + " · " + selected.metaText, 7 );
			nameLine.hardlight( GOLD );
			nameLine.maxWidth( (int)titleW );
			nameLine.setPos( align( textX ), align( detailY + 4f ) );
			detailBar.add( nameLine );

			if (selected.descText != null && !selected.descText.isEmpty()){
				RenderedTextBlock desc = renderTextBlock( selected.descText, 6 );
				desc.hardlight( TEXT_DIM );
				desc.maxWidth( (int)descW );
				desc.setPos( align( textX ), align( nameLine.bottom() + 2f ) );
				detailBar.add( desc );
			}

			//完整材料消耗
			float cx = textX;
			float matY = detailY + detailH - 13f;
			for (int r = 0; r < selected.cost.length; r++){
				if (selected.cost[r] <= 0) continue;
				RenderedTextBlock num = renderTextBlock( String.valueOf( selected.cost[r] ), 6 );
				float itemW = 9f + num.width();
				if (cx + itemW > btnX - 2f) break;
				Image mat = HomeResourceArt.icon( r, 7f );
				mat.x = cx; mat.y = matY;
				if (!selected.afford) mat.alpha( 0.65f );
				detailBar.add( mat );
				num.hardlight( selected.afford ? TEXT : 0xE06060 );
				num.setPos( cx + 8f, matY - 1f );
				detailBar.add( num );
				cx += itemW + 4f;
			}

			boolean ready = !selected.unavailable() && selected.afford;
			TextButton buildBtn = new TextButton( msg( "build" ),
					ready ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
					ready ? TEXT : TEXT_DIM, selected.onConfirm );
			buildBtn.setRect( btnX, btnY, btnW, btnH );
			detailBar.add( buildBtn );
		}

		private void addSection( Group parent, float width, float y, String text ){
			RenderedTextBlock label = renderTextBlock( text, 7 );
			label.hardlight( GOLD );
			label.setPos( 1f, y + 1f );
			parent.add( label );

			ColorBlock line = new ColorBlock( Math.max( 8f, width - label.width() - 8f ), 1f, 0x886E5638 );
			line.x = label.width() + 5f;
			line.y = y + 5f;
			parent.add( line );
		}

		private void buildCompactCard( BuildList list, final BuildEntry entry, float x, float y,
				float w, float h ){
			boolean isSel = (entry == selected);
			final ColorBlock bg = new ColorBlock( w, h, 0xFFFFFFFF );
			bg.x = x; bg.y = y;
			list.add( bg );

			ColorBlock[] borders = new ColorBlock[4];
			borders[0] = new ColorBlock( w, 1f, 0xFFFFFFFF ); borders[0].x = x; borders[0].y = y;
			borders[1] = new ColorBlock( w, 1f, 0xFFFFFFFF ); borders[1].x = x; borders[1].y = y + h - 1f;
			borders[2] = new ColorBlock( 1f, h, 0xFFFFFFFF ); borders[2].x = x; borders[2].y = y;
			borders[3] = new ColorBlock( 1f, h, 0xFFFFFFFF ); borders[3].x = x + w - 1f; borders[3].y = y;
			for (ColorBlock b : borders) list.add( b );

			//精巧小图标暗底托台（水平居中）
			float stageW = Math.min( 26f, w - 8f );
			float stageH = 22f;
			float stageX = x + (w - stageW) / 2f;
			float stageY = y + 4f;
			ColorBlock stageBorder = new ColorBlock( stageW, stageH, 0xFF3D3022 );
			stageBorder.x = stageX; stageBorder.y = stageY;
			list.add( stageBorder );
			ColorBlock stageFill = new ColorBlock( stageW - 2f, stageH - 2f, 0xFF1B150F );
			stageFill.x = stageX + 1f; stageFill.y = stageY + 1f;
			list.add( stageFill );

			Image icon = entryIcon( entry );
			if (icon != null){
				float max = 18f;
				float sc = Math.min( max / Math.max( 1f, icon.width ), max / Math.max( 1f, icon.height ) );
				icon.scale.set( sc );
				icon.x = stageX + (stageW - icon.width * sc) / 2f;
				icon.y = stageY + (stageH - icon.height * sc) / 2f;
				if (entry.unavailable()) icon.alpha( 0.48f );
				list.add( icon );
			}

			//右上角精简角标（数量 / 已满 / 本5）
			if (entry.badge != null && !entry.badge.isEmpty()){
				RenderedTextBlock bText = renderTextBlock( entry.badge, 5 );
				float bw = bText.width() + 4f;
				float bh = bText.height() + 2f;
				float bx = x + w - bw - 2f;
				float by = y + 2f;
				ColorBlock bBg = new ColorBlock( bw, bh, entry.badgeRed ? 0xE66E2626 : 0xD816110C );
				bBg.x = bx; bBg.y = by;
				list.add( bBg );
				bText.hardlight( entry.badgeRed ? 0xFF9C9C : 0xD8C6A2 );
				bText.setPos( bx + 2f, by + 1f );
				list.add( bText );
			}

			//居中建筑名（小号清晰字体）
			RenderedTextBlock name = renderTextBlock( entry.title(), 6 );
			name.maxWidth( (int)Math.max( 20f, w - 4f ) );
			name.setPos( x + (w - name.width()) / 2f, y + 28f );
			list.add( name );

			//底部居中精简造价（最多展示前 2 项主材料，完整材料在底栏显示）
			ArrayList<Integer> resIdx = new ArrayList<>();
			ArrayList<RenderedTextBlock> resNums = new ArrayList<>();
			float totalW = 0f;
			for (int r = 0; r < entry.cost.length && resIdx.size() < 2; r++){
				if (entry.cost[r] <= 0) continue;
				RenderedTextBlock num = renderTextBlock( String.valueOf( entry.cost[r] ), 5 );
				num.hardlight( entry.afford && !entry.unavailable() ? 0xD8CBB4 : 0xDF6666 );
				if (!resIdx.isEmpty()) totalW += 3f;
				totalW += 7f + num.width();
				resIdx.add( r );
				resNums.add( num );
			}
			float cx = x + (w - totalW) / 2f;
			float matY = y + h - 10f;
			for (int i = 0; i < resIdx.size(); i++){
				Image mat = HomeResourceArt.icon( resIdx.get( i ), 6f );
				mat.x = cx; mat.y = matY;
				if (!entry.afford || entry.unavailable()) mat.alpha( 0.6f );
				list.add( mat );
				RenderedTextBlock num = resNums.get( i );
				num.setPos( cx + 7f, matY );
				list.add( num );
				cx += 7f + num.width() + 3f;
			}

			BuildCard card = new BuildCard( bg, borders, name, entry );
			card.applyStyle( isSel );
			list.cards.add( card );
		}

		/** 建造菜单用建筑/运输带图标（1 级外观）。 */
		private Image entryIcon( BuildEntry entry ){
			if (entry == null) return null;
			if (entry.conveyor){
				Image img = new Image( HomeBuildingArt.CONVEYOR_ICON );
				img.texture.filter( Texture.NEAREST, Texture.NEAREST );
				return img;
			}
			return buildingIcon( entry.type );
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

		private class BuildList extends Component {
			final ArrayList<BuildCard> cards = new ArrayList<>();

			BuildList( float w, float h ){
				width = w;
				height = h;
			}
		}

		private class BuildCard {
			final ColorBlock background;
			final ColorBlock[] borders;
			final RenderedTextBlock name;
			final BuildEntry entry;

			BuildCard( ColorBlock background, ColorBlock[] borders, RenderedTextBlock name, BuildEntry entry ) {
				this.background = background;
				this.borders = borders;
				this.name = name;
				this.entry = entry;
			}

			void applyStyle( boolean isSelected ){
				int bgRgb = isSelected ? 0x3E2F1D
						: entry.unavailable() ? 0x211B15 : 0x2E241A;
				float bgAlpha = isSelected ? 0.94f : 0.82f;
				int borderRgb = isSelected ? 0xF5CA64
						: entry.unavailable() ? 0x524232
						: !entry.afford ? 0x9A4242 : 0x8D6A3D;
				float borderAlpha = isSelected ? 1f : entry.unavailable() ? 0.65f : 0.85f;
				background.hardlight( bgRgb );
				background.alpha( bgAlpha );
				for (ColorBlock b : borders){
					b.hardlight( borderRgb );
					b.alpha( borderAlpha );
				}
				name.hardlight( entry.unavailable() ? 0x8A8072 : isSelected ? 0xFFE79E : TEXT );
			}
		}
	}

	//******************************** 药水配置面板 ********************************

	private class PotionConfigPanel extends Group {

		private static final float SLOT = 30f;
		private static final float SLOT_GAP = 4f;
		private static final float ENTRY_H = 22f;

		private final float px, py, pw, ph;
		private final float ix, iy, iw;
		private final float tabY, contentY, contentH;
		//2026-11-20 竖屏适配：窄屏判定 + 自适应格子尺寸（窄屏 21px/5列，宽屏 30px/自适应列数）
		private final boolean narrow;
		private final float slotSize, slotGap;
		private final java.util.EnumMap<HomePotionConfig.Page, String[]> potionDraft =
				new java.util.EnumMap<>( HomePotionConfig.Page.class );
		private int currentTab = 0;
		private TabButton[] tabs;
		private Group content;
		private Image ghost;
		private Class<?> dragCls;
		//2026-11-20：候选列表所在滚动区（手势仲裁锁滚动用）
		private ScrollPane activePane;
		private final ArrayList<SlotRect> slotRects = new ArrayList<>();

		private class TabButton extends TextButton {
			final int tab;
			TabButton( int tab, String label ){
				super( label, Chrome.Type.TAB_UNSELECTED, TEXT_DIM, new Runnable() {
					@Override
					public void run(){
						select( tab );
					}
				} );
				this.tab = tab;
			}
		}

		private class SlotRect {
			final HomePotionConfig.Page page;
			final int index;
			final float x, y;
			SlotRect( HomePotionConfig.Page page, int index, float x, float y ){
				this.page = page; this.index = index; this.x = x; this.y = y;
			}
			boolean contains( float px, float py ){
				return px >= x && px <= x + slotSize && py >= y && py <= y + slotSize;
			}
		}

		PotionConfigPanel(){
			camera = uiCamera;
			HomePotionConfig.Snapshot cur = HomeData.currentPotionSnapshot();
			for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
				potionDraft.put( p, cur.selected( p ).clone() );
			}

			Button blocker = new Button() {
				@Override
				protected void onClick(){}
			};
			blocker.setRect( 0, 0, W, H );
			add( blocker );

			ColorBlock scrim = new ColorBlock( W, H, SCRIM );
			scrim.x = 0; scrim.y = 0;
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			pw = Math.min( availW - 12f, 330f );
			ph = availH - 16f;
			px = align( safe.left + (availW - pw) / 2f );
			py = align( safe.top + (availH - ph) / 2f );

			NinePatch chrome = homePanelChrome();
			chrome.x = px; chrome.y = py;
			chrome.size( pw, ph );
			add( chrome );

			ix = px + chrome.marginLeft();
			iy = py + chrome.marginTop();
			iw = pw - chrome.marginHor();

			//2026-11-20 竖屏适配：窄屏（手机竖屏）用小格子+少列数，宽屏保持原布局
			narrow = iw < 220f;
			slotSize = narrow ? 21f : SLOT;
			slotGap = narrow ? 2f : SLOT_GAP;

			RenderedTextBlock title = addConfigTitle( this, HomeData.potionRoom(),
					msg( "config_title" ), ix, iy + 2f, iw );

			//2026-11-20 标题下方的操作提示行（长按看介绍 / 长按空格放入 / 已装备高亮）
			RenderedTextBlock hint = renderTextBlock( msg( "config_hint" ), narrow ? 6 : 7 );
			hint.hardlight( HINT_COLOR );
			hint.maxWidth( (int)iw );
			hint.setPos( align( ix + (iw - hint.width()) / 2f ), align( Math.max( iy + 18f, title.bottom() ) + 1f ) );
			add( hint );

			tabY = hint.bottom() + 3f;
			float tabW = (iw - 2) / 3f;
			tabs = new TabButton[3];
			String[] labels = { msg( "tab_potion" ), msg( "tab_exotic" ), msg( "tab_elixir_brew" ) };
			for (int i = 0; i < 3; i++){
				TabButton tab = new TabButton( i, labels[i] );
				tab.setRect( align( ix + i * tabW ), tabY, align( tabW - 1 ), 18 );
				tabs[i] = tab;
				add( tab );
			}

			contentY = tabY + 22;
			//2026-11-20 竖屏适配：窄屏按钮改两行（恢复默认|取消 / 确认通栏），宽屏三键同排
			float bottomY = py + ph - chrome.marginBottom() - (narrow ? 46f : 22f);
			contentH = bottomY - 4 - contentY;

			TextButton reset = new TextButton( msg( "reset_default" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					//恢复默认 = 所有页所有格子回到对应原版药水（2026-11-20 用户要求）
					for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
						String[] arr = potionDraft.get( p );
						for (int i = 0; i < arr.length; i++){
							Class<?> base = HomePotionConfig.original( p, i );
							arr[i] = base == null ? "" : base.getSimpleName();
						}
					}
					System.out.println("[POTIONCFG] RESET clicked");
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					rebuild();
				}
			} );
			add( reset );

			TextButton cancel = new TextButton( msg( "cancel" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeConfig();
				}
			} );
			add( cancel );

			TextButton confirm = new TextButton( msg( "confirm" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					confirm();
				}
			} );
			add( confirm );

			if (narrow){
				float hw = (iw - 4) / 2f;
				reset.setRect( align( ix ), align( bottomY ), align( hw ), 20 );
				cancel.setRect( align( ix + hw + 4 ), align( bottomY ), align( hw ), 20 );
				confirm.setRect( align( ix ), align( bottomY + 24 ), align( iw ), 20 );
			} else {
				float bw = (iw - 8) / 3f;
				reset.setRect( align( ix ), align( bottomY ), align( bw ), 20 );
				cancel.setRect( align( ix + bw + 4 ), align( bottomY ), align( bw ), 20 );
				confirm.setRect( align( ix + (bw + 4) * 2 ), align( bottomY ), align( bw ), 20 );
			}

			select( 0 );
		}

		private HomePotionConfig.Page pageForTab( int tab ){
			switch (tab){
				case 1: return HomePotionConfig.Page.EXOTIC;
				case 2: return HomePotionConfig.Page.ELIXIR_BREW;
				default: return HomePotionConfig.Page.POTION;
			}
		}

		private void select( int tab ){
			currentTab = tab;
			for (TabButton t : tabs){
				if (t != null) t.setSelected( t.tab == tab );
			}
			rebuild();
		}

		private void rebuild(){
			if (content != null){
				Group old = content;
				content = null;
				closeLayer( old );
			}
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
				ghost = null;
			}
			dragCls = null;
			activePane = null;
			slotRects.clear();

			content = new Group();
			content.camera = uiCamera;
			add( content );

			buildPotionPage( pageForTab( currentTab ) );
		}

		//******************************** 药水格子页 ********************************

		private void buildPotionPage( HomePotionConfig.Page page ){
			slotRects.clear();
			System.out.println("[POTIONCFG] build page=" + page);
			HomePotionConfig.Snapshot snap = new HomePotionConfig.Snapshot( potionDraft );

			String[] selected = potionDraft.get( page );
			System.out.println("[POTIONCFG] state page=" + page + " active=" + snap.isActive( page )
					+ " sel=" + java.util.Arrays.toString( selected ));
			//2026-11-20 竖屏适配：列数按可用宽度自适应（窄屏 5 列，宽屏最多默认列数）
			int defCols = page == HomePotionConfig.Page.POTION ? 8
					: page == HomePotionConfig.Page.EXOTIC ? 6 : 7;
			int cols = Math.max( 1, Math.min( defCols,
					(int) ((iw + slotGap) / (slotSize + slotGap)) ) );
			int rows = (selected.length + cols - 1) / cols;
			float gridW = cols * slotSize + (cols - 1) * slotGap;
			float gridX = ix + (iw - gridW) / 2f;
			float gridY = contentY + 2f;

			for (int i = 0; i < selected.length; i++){
				int r = i / cols;
				int c = i % cols;
				float sx = gridX + c * (slotSize + slotGap);
				float sy = gridY + r * (slotSize + slotGap);
				buildSlot( page, i, sx, sy, selected[i], snap );
				System.out.println("[POTIONCFG] slot " + i + " " + sx + "," + sy);
			}
			System.out.println("[POTIONCFG] grid ix=" + ix + " iw=" + iw + " contentY=" + contentY
					+ " zoom=" + uiCamera.zoom);

			float statusY = gridY + rows * (slotSize + slotGap) + 1f;
			int filled = 0;
			for (String s : selected) if (s != null && !s.isEmpty()) filled++;

			RenderedTextBlock status;
			if (snap.isActive( page )){
				status = renderTextBlock( msg( "slot_status_active" ), 7 );
				status.hardlight( 0x7BE07B );
			} else if (filled < selected.length){
				status = renderTextBlock( msg( "slot_status_empty",
						selected.length - filled ), 7 );
				status.hardlight( GOLD );
			} else {
				java.util.List<Class<?>> missing = snap.unowned( page );
				StringBuilder names = new StringBuilder();
				for (int i = 0; i < missing.size() && i < 2; i++){
					if (i > 0) names.append( "、" );
					names.append( Messages.get( missing.get( i ), "name" ) );
				}
				if (missing.size() > 2) names.append( "…" );
				status = renderTextBlock( msg( "slot_status_unowned", names.toString() ), 7 );
				status.hardlight( 0xE08A5A );
			}
			status.setPos( align( ix ), align( statusY ) );
			status.maxWidth( (int)iw );
			content.add( status );

			float listY = statusY + Math.max( 14f, status.height() + 2f );
			float listH = contentY + contentH - listY;
			buildCandidates( page, selected, listY, listH );
		}

		private void buildSlot( HomePotionConfig.Page page, int index, float x, float y,
		                        String selectedName, HomePotionConfig.Snapshot snap ){
			slotRects.add( new SlotRect( page, index, x, y ) );

			boolean filled = selectedName != null && !selectedName.isEmpty();
			Class<?> selected = filled ? HomePotionConfig.classFor( selectedName ) : null;
			Class<?> original = HomePotionConfig.original( page, index );

			int border = 0x54545C;
			if (filled){
				boolean owned = HomePotionConfig.canConfigure( page, selected );
				border = owned ? 0x8A7A3A : 0xA04A3A;
			}
			ColorBlock outer = new ColorBlock( slotSize, slotSize, border );
			outer.x = x; outer.y = y;
			content.add( outer );

			ColorBlock inner = new ColorBlock( slotSize - 2, slotSize - 2, 0x17171A );
			inner.x = x + 1; inner.y = y + 1;
			content.add( inner );

			//空格：原版图标淡显，提示该格绑定的药水
			if (original != null){
				Image baseIcon = new Image( Assets.Sprites.ITEMS );
				baseIcon.frame( ItemSpriteSheet.film.get( HomePotionIcons.display( original ) ) );
				baseIcon.scale.set( filled ? 0.75f : (narrow ? 1.1f : 1.35f) );
				baseIcon.alpha( filled ? 0.28f : 0.55f );
				baseIcon.x = x + (slotSize - baseIcon.width * baseIcon.scale.x) / 2f;
				baseIcon.y = y + (slotSize - baseIcon.height * baseIcon.scale.y) / 2f;
				content.add( baseIcon );
			}

			if (filled && selected != null){
				Image icon = new Image( Assets.Sprites.ITEMS );
				icon.frame( ItemSpriteSheet.film.get( HomePotionIcons.display( selected ) ) );
				icon.scale.set( narrow ? 1.2f : 1.35f );
				icon.x = x + (slotSize - icon.width * icon.scale.x) / 2f;
				icon.y = y + (slotSize - icon.height * icon.scale.y) / 2f;
				content.add( icon );
				//2026-11-20 已放置的药水：整个格子加金色描边高亮
				drawOutline( content, x, y, slotSize, slotSize, HL_COLOR );
			}

			final int slotIndex = index;
			final HomePotionConfig.Page slotPage = page;
			PointerArea area = new PointerArea( x, y, slotSize, slotSize ){
				//2026-11-20 长按支持：长按空格=放入该格药水；长按已放置=查看名称与介绍
				private float pressTime = 0f;
				private boolean pressing = false;
				private boolean longFired = false;

				@Override
				protected void onPointerDown( PointerEvent event ){
					pressing = true;
					pressTime = 0f;
					longFired = false;
				}
				@Override
				protected void onPointerUp( PointerEvent event ){
					pressing = false;
				}
				@Override
				public void update(){
					super.update();
					if (pressing && !longFired){
						pressTime += Game.elapsed;
						if (pressTime >= LONG_PRESS_TIME){
							longFired = true;
							onSlotLongPress( slotPage, slotIndex );
						}
					}
				}
				@Override
				protected void onClick( PointerEvent event ){
					if (longFired){
						//长按已触发，本次抬起不再执行短按动作（卸下）
						longFired = false;
						return;
					}
					if (!potionDraft.get( slotPage )[slotIndex].isEmpty()){
						potionDraft.get( slotPage )[slotIndex] = "";
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						rebuild();
					}
				}
			};
			area.blockLevel = PointerArea.ALWAYS_BLOCK;
			content.add( area );
			area.givePointerPriority();
		}

		/**
		 * 长按格子：空格=放入该格对应的药水；已放置=弹出名称与介绍。
		 * 放入受候选表与「已拥有」双重约束，未拥有给出提示。
		 */
		private void onSlotLongPress( HomePotionConfig.Page page, int index ){
			String[] arr = potionDraft.get( page );
			String cur = arr[index];
			if (cur == null || cur.isEmpty()){
				Class<?> base = HomePotionConfig.original( page, index );
				if (base == null) return;
				if (!HomePotionConfig.canConfigure( page, base )){
					toast( msg( "entry_unowned" ) );
					return;
				}
				if (!HomePotionConfig.canPlace( page, index, base )){
					toast( msg( "slot_wrong" ) );
					return;
				}
				arr[index] = base.getSimpleName();
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				rebuild();
			} else {
				Class<?> cls = HomePotionConfig.classFor( cur );
				if (cls != null) showItemInfo( cls, HomePotionIcons.display( cls ) );
			}
		}

		private void buildCandidates( HomePotionConfig.Page page, String[] selected,
		                              float listY, float listH ){
			ArrayList<Class<?>> entries = new ArrayList<>();
			for (int i = 0; i < selected.length; i++){
				for (Class<?> cls : HomePotionConfig.candidates( page, i )){
					if (!entries.contains( cls )) entries.add( cls );
				}
			}

			//2026-11-20 竖屏适配：候选区改为可滚动 ScrollPane（竖屏 2 列 / 宽屏 3 列），
			//窄屏条目压扁到 18px，保证窄屏不再出现文字竖排重叠
			int cols = iw >= 260f ? 3 : 2;
			float gap = 3f;
			float entryW = (iw - gap * (cols - 1)) / cols;
			float entryH = narrow ? 18f : ENTRY_H;
			float font = entryH < 20f ? 6f : 7f;
			int rows = (entries.size() + cols - 1) / cols;
			float listContentH = Math.max( 1, rows ) * entryH;

			CandidateList list = new CandidateList( iw, listContentH );
			//2026-11-20 修复：先建 ScrollPane（滚动控制器先注册），再建候选条目；
			//Signal 为 stackMode（后注册者优先），否则控制器会抢先消费 DOWN 事件导致条目无法点击
			ScrollPane pane = new ScrollPane( list );
			//必须先入组再 setRect：layout() 依赖父级相机，否则 camera() 为 null（2026-11-20 修复）
			content.add( pane );
			pane.setRect( align( ix ), align( listY ), align( iw ),
					Math.max( 24f, listH ) );

			for (int i = 0; i < entries.size(); i++){
				int r = i / cols;
				int c = i % cols;
				float x = c * (entryW + gap);
				float y = r * entryH;
				buildCandidate( list, page, entries.get( i ), selected, x, y, entryW, entryH, font );
			}
			//条目就位后再 layout 一次
			pane.setRect( align( ix ), align( listY ), align( iw ),
					Math.max( 24f, listH ) );

			activePane = pane;
		}

		/** ScrollPane 内容容器（相对坐标布局候选条目）。 */
		private class CandidateList extends Component {
			CandidateList( float w, float h ){
				width = w;
				height = h;
			}
		}

		private void buildCandidate( Group target, HomePotionConfig.Page page, Class<?> cls,
		                             String[] selected,
		                             float x, float y, float w, float h, float font ){
			boolean owned = HomePotionConfig.canConfigure( page, cls );
			boolean equipped = false;
			for (String s : selected){
				if (cls.getSimpleName().equals( s )){
					equipped = true;
					break;
				}
			}

			ColorBlock bg = new ColorBlock( w, h - 1, equipped ? 0x3A2E12 : 0x1E1E22 );
			bg.x = x; bg.y = y;
			target.add( bg );

			Image icon = new Image( Assets.Sprites.ITEMS );
			icon.frame( ItemSpriteSheet.film.get( HomePotionIcons.display( cls ) ) );
			icon.x = x + 3;
			icon.y = y + (h - 16) / 2f;
			if (!owned) icon.alpha( 0.3f );
			target.add( icon );

			RenderedTextBlock name = renderTextBlock( Messages.get( cls, "name" ), (int)font );
			name.hardlight( equipped ? GOLD : owned ? TEXT : 0x777777 );
			name.maxWidth( (int)(w - 24) );
			name.setPos( x + 21, y + Math.max( 2f, (h - name.height()) / 2f ) );
			target.add( name );

			if (equipped){
				//2026-11-20 已装备条目改为金色描边高亮（替代原先右侧金条标记）
				drawOutline( target, x, y, w, h - 1, HL_COLOR );
			}

			final Class<?> clsFinal = cls;
			final HomePotionConfig.Page pageFinal = page;
			PointerArea area = new PointerArea( x, y, w, h ){
				private boolean dragging = false;
				private float moved = 0;
				//2026-11-20 长按查看该药水的名称与介绍
				private float pressTime = 0f;
				private boolean pressing = false;
				private boolean longFired = false;

				@Override
				protected void onPointerDown( PointerEvent event ){
					dragging = false;
					moved = 0;
					pressing = true;
					pressTime = 0f;
					longFired = false;
				}
				@Override
				public void update(){
					super.update();
					if (pressing && !longFired){
						pressTime += Game.elapsed;
						if (pressTime >= LONG_PRESS_TIME){
							longFired = true;
							showItemInfo( clsFinal, HomePotionIcons.display( clsFinal ) );
						}
					}
				}
				@Override
				protected void onDrag( PointerEvent event ){
					if (!HomePotionConfig.canConfigure( pageFinal, clsFinal )) return;
					float dx = event.current.x - event.start.x;
					float dy = event.current.y - event.start.y;
					moved = Math.max( moved, (float) Math.sqrt( dx * dx + dy * dy ) );
					if (!dragging){
						//阈值按UI像素换算：默认缩放下约6格UI像素，避免轻微手抖把点击误判成拖拽
						float threshold = 6f * Math.max( 1f, uiCamera.zoom );
						//手势仲裁（2026-11-20）：只有水平位移明显占优才启动残影拖拽，
						//竖向拖动交给 ScrollPane 滚动列表
						boolean horizontal = Math.abs( dx ) > Math.abs( dy ) * 2f;
						if (!horizontal || dx * dx + dy * dy < threshold * threshold) return;
						dragging = true;
						if (activePane != null) activePane.scrollLocked = true;
						startDrag( clsFinal );
					}
					if (ghost != null){
						PointF p = uiCamera.screenToCamera( (int)event.current.x, (int)event.current.y );
						ghost.x = p.x - ghost.width * ghost.scale.x / 2f;
						ghost.y = p.y - ghost.height * ghost.scale.y / 2f;
					}
				}
				@Override
				protected void onPointerUp( PointerEvent event ){
					if (activePane != null) activePane.scrollLocked = false;
					pressing = false;
					if (longFired){
						//长按已弹出介绍，本次抬起不再执行点击配置
						longFired = false;
						return;
					}
					if (dragging){
						//没拖到任何格子时按点击处理，保证“点一下也能配置”
						if (!finishDrag( event.current.x, event.current.y )){
							equip( pageFinal, clsFinal );
						}
					} else {
						float threshold = 6f * Math.max( 1f, uiCamera.zoom );
						//移动距离很小才视为点击；竖向滑动是滚动手势，不触发配置
						if (moved < threshold){
							equip( pageFinal, clsFinal );
						}
					}
					dragging = false;
				}
			};
			//2026-11-20：候选条目在滚动区内必须 NEVER_BLOCK，否则滚动控制器收不到拖动事件
			area.blockLevel = PointerArea.NEVER_BLOCK;
			target.add( area );
		}

		private void equip( HomePotionConfig.Page page, Class<?> cls ){
			System.out.println("[POTIONCFG] equip " + (cls == null ? "null" : cls.getSimpleName())
					+ " page=" + page + " slot=" + HomePotionConfig.slotOf( page, cls )
					+ " owned=" + HomePotionConfig.isOwned( cls ));
			if (!HomePotionConfig.canConfigure( page, cls )){
				toast( msg( "entry_unowned" ) );
				return;
			}
			int slot = HomePotionConfig.slotOf( page, cls );
			if (slot < 0){
				toast( msg( "slot_wrong" ) );
				return;
			}
			String[] arr = potionDraft.get( page );
			if (arr[slot].equals( cls.getSimpleName() )){
				toast( msg( "already_equipped" ) );
				return;
			}
			//点击候选直接放入/替换该格，不再要求先卸下（2026-11-20 修复“只能卸下”）
			arr[slot] = cls.getSimpleName();
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			rebuild();
		}

		private void startDrag( Class<?> cls ){
			//幂等护栏：避免同一手势里多条目同时抢 ghost（2026-11-20）
			if (dragCls != null) return;
			dragCls = cls;
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
			}
			ghost = new Image( Assets.Sprites.ITEMS );
			ghost.frame( ItemSpriteSheet.film.get( HomePotionIcons.display( cls ) ) );
			ghost.scale.set( 1.6f );
			ghost.alpha( 0.9f );
			ghost.x = W / 2f;
			ghost.y = H / 2f;
			add( ghost );
			bringToFront( ghost );
		}

		/** 返回是否命中了格子（用于未命中时回退成点击） */
		private boolean finishDrag( float screenX, float screenY ){
			Class<?> cls = dragCls;
			dragCls = null;
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
				ghost = null;
			}
			if (cls == null) return false;

			//指针事件是屏幕像素，格子坐标是UI相机坐标，必须换算后再命中判定
			PointF p = uiCamera.screenToCamera( (int)screenX, (int)screenY );
			System.out.println("[POTIONCFG] drop screen=" + screenX + "," + screenY
					+ " ui=" + p.x + "," + p.y + " zoom=" + uiCamera.zoom
					+ " slots=" + slotRects.size());
			HomePotionConfig.Page page = pageForTab( currentTab );
			for (SlotRect r : slotRects){
				if (r.page == page && r.contains( p.x, p.y )){
					if (HomePotionConfig.canPlace( page, r.index, cls )){
						potionDraft.get( page )[r.index] = cls.getSimpleName();
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
					} else {
						toast( msg( "slot_wrong" ) );
					}
					rebuild();
					return true;
				}
			}
			//未命中格子：界面状态无需重建，交由调用方决定是否按点击处理
			return false;
		}

		private void confirm(){
			HomePotionConfig.Snapshot potionSnap = new HomePotionConfig.Snapshot( potionDraft );
			HomeData.applyPotionConfig( potionSnap );
			HomeData.saveNow();
			Sample.INSTANCE.play( Assets.Sounds.CLICK );

			boolean allActive = true;
			for (HomePotionConfig.Page p : HomePotionConfig.Page.values()){
				if (!potionSnap.isActive( p )) allActive = false;
			}
			closeConfig();
			toast( msg( allActive ? "config_saved" : "config_saved_partial" ) );
		}
	}

	//******************************** 卷轴配置面板（图书馆） ********************************

	private class ScrollConfigPanel extends Group {

		private static final float SLOT = 30f;
		private static final float SLOT_GAP = 4f;
		private static final float ENTRY_H = 22f;

		private final float px, py, pw, ph;
		private final float ix, iy, iw;
		private final float contentY, contentH;
		//2026-11-20 竖屏适配：窄屏判定 + 自适应格子尺寸（与药水面板同口径）
		private final boolean narrow;
		private final float slotSize, slotGap;
		private final java.util.EnumMap<HomeScrollConfig.Page, String[]> draft =
				new java.util.EnumMap<>( HomeScrollConfig.Page.class );
		private int currentTab = 0;
		private TabButton[] tabs;
		private Group content;
		private Image ghost;
		private Class<?> dragCls;
			//2026-11-20：候选列表所在滚动区（手势仲裁锁滚动用）
		private ScrollPane activePane;
		private final ArrayList<SlotRect> slotRects = new ArrayList<>();

		private class TabButton extends TextButton {
			final int tab;
			TabButton( int tab, String label ){
				super( label, Chrome.Type.TAB_UNSELECTED, TEXT_DIM, new Runnable() {
					@Override
					public void run(){
						select( tab );
					}
				} );
				this.tab = tab;
			}
		}

		private class SlotRect {
			final HomeScrollConfig.Page page;
			final int index;
			final float x, y;
			SlotRect( HomeScrollConfig.Page page, int index, float x, float y ){
				this.page = page; this.index = index; this.x = x; this.y = y;
			}
			boolean contains( float px, float py ){
				return px >= x && px <= x + slotSize && py >= y && py <= y + slotSize;
			}
		}

		ScrollConfigPanel(){
			camera = uiCamera;
			HomeScrollConfig.Snapshot cur = HomeData.currentScrollSnapshot();
			for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
				draft.put( p, cur.selected( p ).clone() );
			}

			Button blocker = new Button() {
				@Override
				protected void onClick(){}
			};
			blocker.setRect( 0, 0, W, H );
			add( blocker );

			ColorBlock scrim = new ColorBlock( W, H, SCRIM );
			scrim.x = 0; scrim.y = 0;
			add( scrim );

			float availW = W - safe.left - safe.right;
			float availH = H - safe.top - safe.bottom;
			pw = Math.min( availW - 12f, 330f );
			ph = availH - 16f;
			px = align( safe.left + (availW - pw) / 2f );
			py = align( safe.top + (availH - ph) / 2f );

			NinePatch chrome = homePanelChrome();
			chrome.x = px; chrome.y = py;
			chrome.size( pw, ph );
			add( chrome );

			ix = px + chrome.marginLeft();
			iy = py + chrome.marginTop();
			iw = pw - chrome.marginHor();

			//2026-11-20 竖屏适配：窄屏（手机竖屏）用小格子+少列数，宽屏保持原布局
			narrow = iw < 220f;
			slotSize = narrow ? 21f : SLOT;
			slotGap = narrow ? 2f : SLOT_GAP;

			RenderedTextBlock title = addConfigTitle( this, HomeData.library(),
					msg( "scroll_config_title" ), ix, iy + 2f, iw );

			//2026-11-20 标题下方的操作提示行（长按看介绍 / 长按空格放入 / 已装备高亮）
			RenderedTextBlock hint = renderTextBlock( msg( "scroll_config_hint" ), narrow ? 6 : 7 );
			hint.hardlight( HINT_COLOR );
			hint.maxWidth( (int)iw );
			hint.setPos( align( ix + (iw - hint.width()) / 2f ), align( Math.max( iy + 18f, title.bottom() ) + 1f ) );
			add( hint );

			float tabY = hint.bottom() + 3f;
			float tabW = (iw - 1) / 2f;
			tabs = new TabButton[2];
			String[] labels = { msg( "tab_scroll_base" ), msg( "tab_scroll_exotic" ) };
			for (int i = 0; i < 2; i++){
				TabButton tab = new TabButton( i, labels[i] );
				tab.setRect( align( ix + i * tabW ), tabY, align( tabW - 1 ), 18 );
				tabs[i] = tab;
				add( tab );
			}

			contentY = tabY + 22;
			//2026-11-20 竖屏适配：窄屏按钮改两行（恢复默认|取消 / 确认通栏），宽屏三键同排
			float bottomY = py + ph - chrome.marginBottom() - (narrow ? 46f : 22f);
			contentH = bottomY - 4 - contentY;

			TextButton reset = new TextButton( msg( "reset_default" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					//恢复默认 = 所有页所有格子回到对应原版卷轴（2026-11-20 用户要求）
					for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
						String[] arr = draft.get( p );
						for (int i = 0; i < arr.length; i++){
							Class<?> base = HomeScrollConfig.original( p, i );
							arr[i] = base == null ? "" : base.getSimpleName();
						}
					}
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					rebuild();
				}
			} );
			add( reset );

			TextButton cancel = new TextButton( msg( "cancel" ), Chrome.Type.GREY_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeConfig();
				}
			} );
			add( cancel );

			TextButton confirm = new TextButton( msg( "confirm" ), Chrome.Type.RED_BUTTON, TEXT, new Runnable() {
				@Override
				public void run(){
					confirm();
				}
			} );
			add( confirm );

			if (narrow){
				float hw = (iw - 4) / 2f;
				reset.setRect( align( ix ), align( bottomY ), align( hw ), 20 );
				cancel.setRect( align( ix + hw + 4 ), align( bottomY ), align( hw ), 20 );
				confirm.setRect( align( ix ), align( bottomY + 24 ), align( iw ), 20 );
			} else {
				float bw = (iw - 8) / 3f;
				reset.setRect( align( ix ), align( bottomY ), align( bw ), 20 );
				cancel.setRect( align( ix + bw + 4 ), align( bottomY ), align( bw ), 20 );
				confirm.setRect( align( ix + (bw + 4) * 2 ), align( bottomY ), align( bw ), 20 );
			}

			select( 0 );
		}

		private HomeScrollConfig.Page pageForTab( int tab ){
			return tab == 1 ? HomeScrollConfig.Page.EXOTIC : HomeScrollConfig.Page.BASE;
		}

		private void select( int tab ){
			currentTab = tab;
			for (TabButton t : tabs){
				if (t != null) t.setSelected( t.tab == tab );
			}
			rebuild();
		}

		private void rebuild(){
			if (content != null){
				Group old = content;
				content = null;
				closeLayer( old );
			}
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
				ghost = null;
			}
			dragCls = null;
			activePane = null;
			slotRects.clear();

			content = new Group();
			content.camera = uiCamera;
			add( content );

			buildScrollPage( pageForTab( currentTab ) );
		}

		//******************************** 卷轴格子页 ********************************

		private void buildScrollPage( HomeScrollConfig.Page page ){
			slotRects.clear();
			HomeScrollConfig.Snapshot snap = new HomeScrollConfig.Snapshot( draft );

			String[] selected = draft.get( page );
			//2026-11-20 竖屏适配：列数按可用宽度自适应（窄屏 5 列，宽屏最多 6 列）
			int cols = Math.max( 1, Math.min( 6,
					(int) ((iw + slotGap) / (slotSize + slotGap)) ) );
			int rows = (selected.length + cols - 1) / cols;
			float gridW = cols * slotSize + (cols - 1) * slotGap;
			float gridX = ix + (iw - gridW) / 2f;
			float gridY = contentY + 2f;

			for (int i = 0; i < selected.length; i++){
				int r = i / cols;
				int c = i % cols;
				float sx = gridX + c * (slotSize + slotGap);
				float sy = gridY + r * (slotSize + slotGap);
				buildSlot( page, i, sx, sy, selected[i], snap );
			}

			float statusY = gridY + rows * (slotSize + slotGap) + 1f;
			int filled = 0;
			for (String s : selected) if (s != null && !s.isEmpty()) filled++;

			RenderedTextBlock status;
			if (snap.isActive( page )){
				status = renderTextBlock( msg( "slot_status_active" ), 7 );
				status.hardlight( 0x7BE07B );
			} else if (filled < selected.length){
				status = renderTextBlock( msg( "slot_status_empty",
						selected.length - filled ), 7 );
				status.hardlight( GOLD );
			} else {
				java.util.List<Class<?>> missing = snap.unowned( page );
				StringBuilder names = new StringBuilder();
				for (int i = 0; i < missing.size() && i < 2; i++){
					if (i > 0) names.append( "、" );
					names.append( Messages.get( missing.get( i ), "name" ) );
				}
				if (missing.size() > 2) names.append( "…" );
				status = renderTextBlock( msg( "slot_status_unowned", names.toString() ), 7 );
				status.hardlight( 0xE08A5A );
			}
			status.setPos( align( ix ), align( statusY ) );
			status.maxWidth( (int)iw );
			content.add( status );

			float listY = statusY + Math.max( 14f, status.height() + 2f );
			float listH = contentY + contentH - listY;
			buildCandidates( page, selected, listY, listH );
		}

		private void buildSlot( HomeScrollConfig.Page page, int index, float x, float y,
		                        String selectedName, HomeScrollConfig.Snapshot snap ){
			slotRects.add( new SlotRect( page, index, x, y ) );

			boolean filled = selectedName != null && !selectedName.isEmpty();
			Class<?> selected = filled ? HomeScrollConfig.classFor( selectedName ) : null;
			Class<?> original = HomeScrollConfig.original( page, index );

			int border = 0x54545C;
			if (filled){
				boolean owned = HomeScrollConfig.canConfigure( page, selected );
				border = owned ? 0x8A7A3A : 0xA04A3A;
			}
			ColorBlock outer = new ColorBlock( slotSize, slotSize, border );
			outer.x = x; outer.y = y;
			content.add( outer );

			ColorBlock inner = new ColorBlock( slotSize - 2, slotSize - 2, 0x17171A );
			inner.x = x + 1; inner.y = y + 1;
			content.add( inner );

			//空格：原版卷轴图标淡显，提示该格绑定的卷轴
			if (original != null){
				Image baseIcon = new Image( Assets.Sprites.ITEMS );
				baseIcon.frame( ItemSpriteSheet.film.get( scrollIcon( original ) ) );
				baseIcon.scale.set( filled ? 0.75f : (narrow ? 1.1f : 1.35f) );
				baseIcon.alpha( filled ? 0.28f : 0.55f );
				baseIcon.x = x + (slotSize - baseIcon.width * baseIcon.scale.x) / 2f;
				baseIcon.y = y + (slotSize - baseIcon.height * baseIcon.scale.y) / 2f;
				content.add( baseIcon );
			}

			if (filled && selected != null){
				Image icon = new Image( Assets.Sprites.ITEMS );
				icon.frame( ItemSpriteSheet.film.get( scrollIcon( selected ) ) );
				icon.scale.set( narrow ? 1.2f : 1.35f );
				icon.x = x + (slotSize - icon.width * icon.scale.x) / 2f;
				icon.y = y + (slotSize - icon.height * icon.scale.y) / 2f;
				content.add( icon );
				//2026-11-20 已放置的卷轴：整个格子加金色描边高亮
				drawOutline( content, x, y, slotSize, slotSize, HL_COLOR );
			}

			final int slotIndex = index;
			final HomeScrollConfig.Page slotPage = page;
			PointerArea area = new PointerArea( x, y, slotSize, slotSize ){
				//2026-11-20 长按支持：长按空格=放入该格卷轴；长按已放置=查看名称与介绍
				private float pressTime = 0f;
				private boolean pressing = false;
				private boolean longFired = false;

				@Override
				protected void onPointerDown( PointerEvent event ){
					pressing = true;
					pressTime = 0f;
					longFired = false;
				}
				@Override
				protected void onPointerUp( PointerEvent event ){
					pressing = false;
				}
				@Override
				public void update(){
					super.update();
					if (pressing && !longFired){
						pressTime += Game.elapsed;
						if (pressTime >= LONG_PRESS_TIME){
							longFired = true;
							onSlotLongPress( slotPage, slotIndex );
						}
					}
				}
				@Override
				protected void onClick( PointerEvent event ){
					if (longFired){
						//长按已触发，本次抬起不再执行短按动作（卸下）
						longFired = false;
						return;
					}
					if (!draft.get( slotPage )[slotIndex].isEmpty()){
						draft.get( slotPage )[slotIndex] = "";
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						rebuild();
					}
				}
			};
			area.blockLevel = PointerArea.ALWAYS_BLOCK;
			content.add( area );
			area.givePointerPriority();
		}

		/**
		 * 长按格子：空格=放入该格对应的卷轴；已放置=弹出名称与介绍。
		 * 放入受候选表与「已拥有」双重约束，未拥有给出提示。
		 */
		private void onSlotLongPress( HomeScrollConfig.Page page, int index ){
			String[] arr = draft.get( page );
			String cur = arr[index];
			if (cur == null || cur.isEmpty()){
				Class<?> base = HomeScrollConfig.original( page, index );
				if (base == null) return;
				if (!HomeScrollConfig.canConfigure( page, base )){
					toast( msg( "entry_unowned" ) );
					return;
				}
				if (!HomeScrollConfig.canPlace( page, index, base )){
					toast( msg( "scroll_slot_wrong" ) );
					return;
				}
				arr[index] = base.getSimpleName();
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				rebuild();
			} else {
				Class<?> cls = HomeScrollConfig.classFor( cur );
				if (cls != null) showItemInfo( cls, scrollIcon( cls ) );
			}
		}

		private void buildCandidates( HomeScrollConfig.Page page, String[] selected,
		                              float listY, float listH ){
			ArrayList<Class<?>> entries = new ArrayList<>();
			for (int i = 0; i < selected.length; i++){
				for (Class<?> cls : HomeScrollConfig.candidates( page, i )){
					if (!entries.contains( cls )) entries.add( cls );
				}
			}

			//2026-11-20 竖屏适配：候选区改为可滚动 ScrollPane（竖屏 2 列 / 宽屏 3 列），
			//窄屏条目压扁到 18px，保证窄屏不再出现文字竖排重叠
			int cols = iw >= 260f ? 3 : 2;
			float gap = 3f;
			float entryW = (iw - gap * (cols - 1)) / cols;
			float entryH = narrow ? 18f : ENTRY_H;
			float font = entryH < 20f ? 6f : 7f;
			int rows = (entries.size() + cols - 1) / cols;
			float listContentH = Math.max( 1, rows ) * entryH;

			CandidateList list = new CandidateList( iw, listContentH );
			//2026-11-20 修复：必须先建 ScrollPane（其滚动控制器会注册为指针监听器），
			//再建候选条目。Signal 为 stackMode（后注册者优先），若条目先注册，
			//控制器会排在条目前面并抢先消费 DOWN 事件 → 条目收不到点击（无法放置）。
			ScrollPane pane = new ScrollPane( list );
			//必须先入组再 setRect：layout() 依赖父级相机，否则 camera() 为 null（2026-11-20 修复）
			content.add( pane );
			pane.setRect( align( ix ), align( listY ), align( iw ),
					Math.max( 24f, listH ) );

			for (int i = 0; i < entries.size(); i++){
				int r = i / cols;
				int c = i % cols;
				float x = c * (entryW + gap);
				float y = r * entryH;
				buildCandidate( list, page, entries.get( i ), selected, x, y, entryW, entryH, font );
			}
			//条目就位后再 layout 一次（确保内容相机定位与条目坐标一致）
			pane.setRect( align( ix ), align( listY ), align( iw ),
					Math.max( 24f, listH ) );

			activePane = pane;
		}

		/** ScrollPane 内容容器（相对坐标布局候选条目）。 */
		private class CandidateList extends Component {
			CandidateList( float w, float h ){
				width = w;
				height = h;
			}
		}

		private void buildCandidate( Group target, HomeScrollConfig.Page page, Class<?> cls,
		                             String[] selected,
		                             float x, float y, float w, float h, float font ){
			boolean owned = HomeScrollConfig.canConfigure( page, cls );
			boolean equipped = false;
			for (String s : selected){
				if (cls.getSimpleName().equals( s )){
					equipped = true;
					break;
				}
			}

			ColorBlock bg = new ColorBlock( w, h - 1, equipped ? 0x3A2E12 : 0x1E1E22 );
			bg.x = x; bg.y = y;
			target.add( bg );

			Image icon = new Image( Assets.Sprites.ITEMS );
			icon.frame( ItemSpriteSheet.film.get( scrollIcon( cls ) ) );
			icon.x = x + 3;
			icon.y = y + (h - 16) / 2f;
			if (!owned) icon.alpha( 0.3f );
			target.add( icon );

			RenderedTextBlock name = renderTextBlock( Messages.get( cls, "name" ), (int)font );
			name.hardlight( equipped ? GOLD : owned ? TEXT : 0x777777 );
			name.maxWidth( (int)(w - 24) );
			name.setPos( x + 21, y + Math.max( 2f, (h - name.height()) / 2f ) );
			target.add( name );

			if (equipped){
				//2026-11-20 已装备条目改为金色描边高亮（替代原先右侧金条标记）
				drawOutline( target, x, y, w, h - 1, HL_COLOR );
			}

			final Class<?> clsFinal = cls;
			final HomeScrollConfig.Page pageFinal = page;
			PointerArea area = new PointerArea( x, y, w, h ){
				private boolean dragging = false;
				private float moved = 0;
				//2026-11-20 长按查看该卷轴的名称与介绍
				private float pressTime = 0f;
				private boolean pressing = false;
				private boolean longFired = false;

				@Override
				protected void onPointerDown( PointerEvent event ){
					dragging = false;
					moved = 0;
					pressing = true;
					pressTime = 0f;
					longFired = false;
					System.out.println("[SCROLLCFG] down " + clsFinal.getSimpleName()
							+ " owned=" + HomeScrollConfig.isOwned( clsFinal ));
				}
				@Override
				public void update(){
					super.update();
					if (pressing && !longFired){
						pressTime += Game.elapsed;
						if (pressTime >= LONG_PRESS_TIME){
							longFired = true;
							showItemInfo( clsFinal, scrollIcon( clsFinal ) );
						}
					}
				}
				@Override
				protected void onDrag( PointerEvent event ){
					if (!HomeScrollConfig.canConfigure( pageFinal, clsFinal )) return;
					float dx = event.current.x - event.start.x;
					float dy = event.current.y - event.start.y;
					moved = Math.max( moved, (float) Math.sqrt( dx * dx + dy * dy ) );
					if (!dragging){
						//阈值按UI像素换算：默认缩放下约6格UI像素，避免轻微手抖把点击误判成拖拽
						float threshold = 6f * Math.max( 1f, uiCamera.zoom );
						//手势仲裁（2026-11-20）：只有水平位移明显占优才启动残影拖拽，
						//竖向拖动交给 ScrollPane 滚动列表
						boolean horizontal = Math.abs( dx ) > Math.abs( dy ) * 2f;
						if (!horizontal || dx * dx + dy * dy < threshold * threshold) return;
						dragging = true;
						if (activePane != null) activePane.scrollLocked = true;
						startDrag( clsFinal );
					}
					if (ghost != null){
						PointF p = uiCamera.screenToCamera( (int)event.current.x, (int)event.current.y );
						ghost.x = p.x - ghost.width * ghost.scale.x / 2f;
						ghost.y = p.y - ghost.height * ghost.scale.y / 2f;
					}
				}
				@Override
				protected void onPointerUp( PointerEvent event ){
					if (activePane != null) activePane.scrollLocked = false;
					pressing = false;
					System.out.println("[SCROLLCFG] up dragging=" + dragging + " moved=" + moved
							+ " cls=" + clsFinal.getSimpleName());
					if (longFired){
						//长按已弹出介绍，本次抬起不再执行点击配置
						longFired = false;
						return;
					}
					if (dragging){
						//没拖到任何格子时按点击处理，保证“点一下也能配置”
						if (!finishDrag( event.current.x, event.current.y )){
							equip( pageFinal, clsFinal );
						}
					} else {
						float threshold = 6f * Math.max( 1f, uiCamera.zoom );
						//移动距离很小才视为点击；竖向滑动是滚动手势，不触发配置
						if (moved < threshold){
							equip( pageFinal, clsFinal );
						}
					}
					dragging = false;
				}
			};
			//2026-11-20：候选条目在滚动区内必须 NEVER_BLOCK，否则滚动控制器收不到拖动事件
			area.blockLevel = PointerArea.NEVER_BLOCK;
			target.add( area );
		}

		private void equip( HomeScrollConfig.Page page, Class<?> cls ){
			boolean owned = HomeScrollConfig.canConfigure( page, cls );
			int slot = HomeScrollConfig.slotOf( page, cls );
			System.out.println("[SCROLLCFG] equip " + (cls == null ? "null" : cls.getSimpleName())
					+ " page=" + page + " slot=" + slot + " owned=" + owned);
			if (!owned){
				toast( msg( "entry_unowned" ) );
				return;
			}
			if (slot < 0){
				toast( msg( "scroll_slot_wrong" ) );
				return;
			}
			String[] arr = draft.get( page );
			if (arr[slot].equals( cls.getSimpleName() )){
				toast( msg( "scroll_already_equipped" ) );
				return;
			}
			//点击候选直接放入/替换该格，不再要求先卸下（2026-11-20 修复“只能卸下”）
			arr[slot] = cls.getSimpleName();
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			rebuild();
		}

		private void startDrag( Class<?> cls ){
			//幂等护栏：避免同一手势里多条目同时抢 ghost（2026-11-20）
			if (dragCls != null) return;
			dragCls = cls;
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
			}
			ghost = new Image( Assets.Sprites.ITEMS );
			ghost.frame( ItemSpriteSheet.film.get( scrollIcon( cls ) ) );
			ghost.scale.set( 1.6f );
			ghost.alpha( 0.9f );
			ghost.x = W / 2f;
			ghost.y = H / 2f;
			add( ghost );
			bringToFront( ghost );
		}

		/** 返回是否命中了格子（用于未命中时回退成点击） */
		private boolean finishDrag( float screenX, float screenY ){
			Class<?> cls = dragCls;
			dragCls = null;
			if (ghost != null){
				ghost.killAndErase();
				ghost.destroy();
				ghost = null;
			}
			if (cls == null) return false;

			//指针事件是屏幕像素，格子坐标是UI相机坐标，必须换算后再命中判定
			PointF p = uiCamera.screenToCamera( (int)screenX, (int)screenY );
			HomeScrollConfig.Page page = pageForTab( currentTab );
			for (SlotRect r : slotRects){
				if (r.page == page && r.contains( p.x, p.y )){
					if (HomeScrollConfig.canPlace( page, r.index, cls )){
						draft.get( page )[r.index] = cls.getSimpleName();
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
					} else {
						toast( msg( "scroll_slot_wrong" ) );
					}
					rebuild();
					return true;
				}
			}
			//未命中格子：界面状态无需重建，交由调用方决定是否按点击处理
			return false;
		}

		private void confirm(){
			HomeScrollConfig.Snapshot scrollSnap = new HomeScrollConfig.Snapshot( draft );
			HomeData.applyScrollConfig( scrollSnap );
			HomeData.saveNow();
			Sample.INSTANCE.play( Assets.Sounds.CLICK );

			boolean allActive = true;
			for (HomeScrollConfig.Page p : HomeScrollConfig.Page.values()){
				if (!scrollSnap.isActive( p )) allActive = false;
			}
			closeConfig();
			toast( msg( allActive ? "scroll_config_saved" : "scroll_config_saved_partial" ) );
		}

		private int scrollIcon( Class<?> cls ){
			try {
				Item item = (Item)Reflection.newInstance( cls );
				if (item != null){
					//调用方使用主图集 ItemSpriteSheet.film 取帧，必须返回 image（16×16）；
					//item.icon 是 8×8 小图标索引，与主图集不可混用
					return item.image();
				}
			} catch (Exception ignored){}
			return ItemSpriteSheet.SOMETHING;
		}
	}
}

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

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorLoadout;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorTier;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.RainParticle;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenItem;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.garden.ItemTrade;
import com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.garden.MineMobAnim;
import com.shatteredpixel.shatteredpixeldungeon.garden.SeedTrade;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleSkin;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.GardenChrome;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroSkinShop;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;

/**
 * 花园界面（营地 → 右侧箭头进入）。
 * <p>
 * 纯场景，不含 Level / Hero / Actor，也不碰 Dungeon 状态，和 CampScene 一样
 * 每次进入重建、退出即销毁；全部持久状态都在 {@link GardenData}（meta.dat 永久存档）里，
 * 所以跨局、跨存档、关游戏都不丢。
 * <p>
 * 布局全部按屏幕实际尺寸现算：农田是 6×5 块正方形地，地块边长取 16 的整数倍
 * （贴图是 16px 的地砖，整数倍才不糊），地块之间留 GAP 的间距，整块农田居中。
 * <p>
 * <b>物品与交互</b>：快捷栏和背包都是 {@link GardenData} 里的定长格，一格一叠，
 * 种子堆叠、工具恒 1 个（铲子 / 露水壶都是普通条目，可以被搬进搬出）。
 * 交互只有一条规则——<b>点格子拿起或放下，点地块用手里的东西干活</b>：
 * 拿种子→种下、拿水壶→浇水、拿铲子→铲除，不再有各自的「模式」开关。
 * 手里拿着的东西显示在底栏正上方的<b>手持槽</b>里。
 * <p>
 * <b>商人</b>：农田下方站着原版商店老板（shopkeeper.png 序列帧，站立+眨眼+抛金币），
 * 点击弹出种子商店——花营地金币（{@link MetaProgress}）购买种子，
 * 买到的种子从货架飞进背包（背包键鼓一下表示收下）。
 */
public class GardenScene extends PixelScene {

	//******************************** 布局 ********************************

	/** 屏幕边距 */
	private static final int PAD = 4;
	/** 内部沟槽留出像素描边，其余空间归田块和建筑热区。 */
	private static final int GAP = 3;
	/** 地形贴图单格边长（和 DungeonTilemap.SIZE 一致） */
	private static final float TILE = 16f;
	/** 地块贴图：踏过的草地（地面格 / 备用格，交替铺打散重复感） */
	private static final int T_FURROWED     = DungeonTileSheet.FLAT_FURROWED_GRASS;
	private static final int T_FURROWED_ALT = DungeonTileSheet.FLAT_FURROWED_ALT;
	/** 长草的地块：地皮换成高草（和花园装饰用的是同一张图，观感一致） */
	private static final int T_WEED         = DungeonTileSheet.FLAT_HIGH_GRASS;
	private static final int T_WEED_ALT     = DungeonTileSheet.FLAT_HIGH_GRASS_ALT;
	/** 未开发泥土盖的那层暗色：把同一张熟土贴图压成「荒了的硬土」，不新增素材 */
	private static final int SOIL_RAW = 0x8A2A1C10;
	/** 顶栏（返回键 / 露水计数）占的高度 */
	private static final int TOP_H = 22;

	/** 金矿场管理窗·派遣怪格（2026-10-18）：图标基准边长 / 格高 / 格间距（格高要容下图标 + 两行字 + 疲劳条） */
	private static final float MINER_ICON = 32f, MINER_H = 68f, MINER_GAP = 3f;
	/** 派遣怪格里的疲劳条高度 */
	private static final float MINER_BAR_H = 4f;
	/** 疲劳条配色：工作中 绿→黄→红（越累越红）；休息中 青蓝 */
	private static final int MINER_BAR_LOW = 0x8CE04A, MINER_BAR_MID = 0xFFD040,
			MINER_BAR_HIGH = 0xFF5A3C, MINER_BAR_REST = 0x5AB0E0;

	/** 种子图标放大倍率（图集里 16px 一格；飞行动画 / 拖拽浮标等反馈场合用） */
	private static final float ICON_SCALE = 2f;

	//******************************** 配色 ********************************

	//注意：ColorBlock 的 color 是 Noosa 的 ARGB，头一个字节是不透明度；
	//只写 6 位 0xRRGGBB 的话 alpha = 0，画出来是全透明的（这里几个常量必须带 FF）。
	private static final int SOIL      = 0x7A5230;
	/** 浇过水的土地压暗层 */
	private static final int SOIL_WET  = 0xFF24381A;
	private static final int CELL_EDGE = 0x3A2A18;
	private static final int SLOT_BG   = 0x33FFFFFF;
	/** 高亮色：只当 hardlight 的乘数用（hardlight 取 0xRRGGBB），要实心块就 white+hardlight */
	private static final int PICK      = 0xFFE24A;
	private static final int SCRIM     = 0xAA000000;
	private static final int PANEL     = 0xE61A1208;
	/**
	 * 按钮描边：常态 / 选中 的亮度（hardlight 要 0xRRGGBB，不能带透明），
	 * 透明度另用 alpha() 给——这样按下时只是把同一条描边提亮，不重新分配资源。
	 */
	private static final int EDGE_TINT = 0xB9C4A6, EDGE_TINT_ON = 0xFFE24A;
	private static final float EDGE_A = 0.45f, EDGE_A_ON = 1f;
	//模式提示色
	private static final int C_PLANT = PICK, C_WATER = 0x5AB0E0, C_SHOVEL = 0xE06060;
	/** 种子品质名色（档位见 GardenPlant#tier）：普通白 / 精品蓝 / 高级橙 */
	private static final int Q_NORMAL = 0xFFFFFF, Q_FINE = 0x8CC8FF, Q_ELITE = 0xFFA640;


	private static final float GLOW_TIME = 4f;
	private static final float REFRESH   = 1f;
	/** 长按返回键这么久 = 重置新手教程（隐藏入口，不进 UI） */
	private static final float RESET_HOLD = 2f;

	//******************************** 运行时 ********************************

	/** 屏幕逻辑尺寸（Camera.main，在 create() 里取；本类没有继承来的 width/height） */
	private float W, H;

	/** 农田：左上角 + 整块尺寸；plot=单块地边长，tilesPerSide=每边铺几格贴图 */
	private float gridL, gridT, gridW, gridH;
	/** 天空（含远山）铺开后的高度；下面接草地 */
	private float skyH;
	private int plot, tilesPerSide;
	/** 地块里种子/成熟植株的显示倍率：跟地块边长自适应（详见 layoutGeometry） */
	private float plantScale;
	/** 商人（NPC + 热区）所在矩形 */
	private float shopL, shopT, shopW, shopH;
	/** 底部栏 */
	private float barL, barR, barT, barB, slotW, slotH;
	private CampPalette palette;
	private float left, right, safeTop, safeBottom;
	private float navSize, dewWidth, harvestX, harvestY, handX, handY;
	private boolean splitBar, splitHeader, sideLayout;
	/** 手机竖屏（窄而高）：双行头板、2×5 大格底栏、加大按钮 */
	private boolean phone;
	/** 当前主题（MetaProgress.titleSkin），九宫格框体按它取行 */
	private int skinId;

	/** 建筑区（2×2 大方格）矩形；屏太小放不下就不画 */
	private float buildL, buildT, buildW, buildH;
	/** 单个建筑大方格边长，取 16 的整数倍（地砖 16px，非整数倍拼缝会糊） */
	private int buildCell;
	/** 建筑区是否画得下：放不下就整块不画也不接点击，防止压到农田 / 商人 / 底栏 */
	private boolean buildVisible;

	/** 地形贴图图集（16px 一格，和游戏里画地板用的是同一张、同一套切图） */
	private static TextureFilm tiles;

	private final PlotCell[] cells = new PlotCell[GardenData.PLOTS];
	private final QuickCell[] quicks = new QuickCell[GardenData.QUICK_SLOTS];
	private FrameButton bagBtn;
	private Image dewIcon;
	private RenderedTextBlock dewText;
	private NinePatch dewPill;
	private ColorBlock dewBarBg, dewBarFg;
	private float dewBarW;
	/** 雨天倒计时文本（2026-10-08）：下雨时在顶部显示剩余时长 */
	private RenderedTextBlock rainText;
	private float dewTextX, dewTextCy;
	/** 露水条正下方的「导入交易」键 + 它的文案 */
	private FrameButton importBtn;
	private RenderedTextBlock importText;

	/** 一键收获按钮 + 顶部金币计数（本次收获累计，3 秒无新增渐隐） */
	private FrameButton harvestAllBtn;
	private GoldCounter goldCounter;

	/** 手持槽：显示手里拿着的物品（底栏正上方居中），不然搬运过程看不见 */
	private NinePatch handBg;
	private Image handIcon;
	private RenderedTextBlock handCount;

	/** 建筑区组件（三种形态共用，详见 {@link BuildArea}）；屏太小没建出来时为 null */
	private BuildArea buildArea;

	private Group fx;
	private BagPanel bagPanel;
	private Hint hint;
	/** 长按生长中的种子/作物弹出的信息条（名字 + 产出 + 生长速度加成）；同时只会有一个 */
	private SeedPeek seedPeek;
	private Tutorial tutorial;
	/** 点背包里的种子 / 道具弹的小选项框；同时只会有一个（种子框与道具框共用这个字段） */
	private Group seedMenu;
	/** 控制台连点计数（快捷栏第 1 格，间隔 ≤1s 累计，10 次打开；正式包保留的隐藏入口） */
	private int consoleTaps = 0;
	private long consoleTapLast = 0L;
	/** 交易码弹窗（点「和玩家交易」开）；码同时已经进剪贴板了 */
	private TradeDialog tradeDialog;
	/** 点奖励箱弹的小选项框（开启 / 赠送）；同时只会有一个 */
	private ChestMenu chestMenu;
	/** 开箱前问一句的确认框（背包 / 露水袋满时） */
	private ConfirmDialog confirmDialog;

	/** 建筑弹窗（建造选择 / 管理 / 派遣怪）：同一时刻只留一个，新的先把旧的收掉（2026-10-17 B4） */
	private Group buildDialog;

	/** 奖励箱图层：箱子和它的长按热区都在这一层，坐标系是场景坐标 */
	private Group chestLayer;
	/** 箱子图标，下标 = {@link GardenData#chest(int)} 的序号；箱子变少时尾部会拆掉 */
	private final ArrayList<ChestIcon> chestIcons = new ArrayList<>();

	/** 掉在地上的种子堆图层：压在农田上、奖励箱之下 */
	private Group dropLayer;
	/** 掉落物图标，下标 = 地上第几堆；捡走 / 过期后会被重贴 */
	private final ArrayList<DropIcon> dropIcons = new ArrayList<>();

	/** 雨天天赋图层：雨幕 + 离线雨留下的露珠；压在农田上、底栏之下 */
	private Group rainLayer;
	/** 在线下雨时的雨幕；没下雨时 visible = false（不拆，拆了每次下雨都要重建一堆色块） */
	private Rain rain;
	/** 雨天的乌云带：雨停不拆，靠 {@link Clouds#target} 淡出（淡出期间还得画） */
	private Clouds clouds;
	/** 离线雨留在地上的露珠图标，数量跟着 {@link GardenData#rainLeft()} 走 */
	private final ArrayList<RainDew> rainDews = new ArrayList<>();
	/**
	 * 雨声。自己开的流式播放器：noosa 的 {@link Music} 是单例（只服务背景乐），
	 * {@link Sample} 又不能循环、不能停，都没有「一直在响、能随时掐断」这个能力。
	 */
	private com.badlogic.gdx.audio.Music rainAudio;

	/** 雨天 BGM 音量倍率（用户要的「减弱 25%」） */
	private static final float RAIN_MUSIC_DUCK = 0.75f;
	/** 雨声音量倍率：在音效滑条的平方之上再乘一次，别盖过压过之后的 BGM */
	private static final float RAIN_AUDIO_VOL = 0.7f;
	/** 乌云淡入淡出的速度（每秒的 alpha 变化量）→ 约 1.7 秒走完 */
	private static final float CLOUD_FADE = 0.6f;
	/** 乌云每秒左移多少像素（慢悠悠地飘） */
	private static final float CLOUD_SPEED = 9f;

	/** 商人贴图（卖种子时鼓一下用） */
	private MovieClip keeper;
	/** 商人热区（反作弊时和贴图一起隐藏，别留一个看不见还能点的热区） */
	private Button keeperHit;
	private float merchantScale = 1f;
	/** 当前商人单帧边长（原版 14 / 克苏鲁皮肤用亡灵女王 24），飞金币起点与中心计算按它走 */
	private int merchantFrame = 14;
	/** 商人「鼓一下」的剩余时间（秒）；0 = 常态 */
	private float merchantPop = 0f;

	/**
	 * 手上拿着的物品（从快捷栏或背包格拿起、还没放下）；null = 空手。
	 * <p>
	 * 这是本场景唯一的「当前操作」状态：拿的是种子就能种、拿的是水壶就能浇、
	 * 拿的是铲子就能铲。不再有各自的模式开关——那三个字段合并成了这一个。
	 */
	private GardenData.Stack held = null;

	private float refreshAcc = 0f;

	/**
	 * 隐藏测试键（<b>仅桌面版</b>）：按住空格给已种的植物快进成长。
	 * <p>
	 * 现有植物生长时长是 25~30 分钟，所以倍率得往上千给才叫「按住一两秒就好」。
	 * 快进只推 {@code plantedAt}，不碰露水——露水照旧按原定间隔恢复。
	 */
	private static final float GROW_SPEED = 1000f;
	/** 快进时的刷新间隔：压到 20 次/秒，不然一株一秒就熟、中间阶段全看不见 */
	private static final float REFRESH_FAST = 0.05f;
	private Signal.Listener<KeyEvent> growKey;
	private boolean growHeld = false;
	/** 黄金草断登停发提示待显（create 时打卡发现 2 天没来 → update 首帧 tip；tip 依赖 hint 建好） */
	private boolean coinweedIdleStopTip = false;

	//******************************** 建场 ********************************

	@Override
	public void create() {
		super.create();
		add( MapAmbience.garden() );

		W = Camera.main.width;
		H = Camera.main.height;

		MetaProgress.loadGlobal();
		GardenData.ensureInitialized();
		//护符刷量待删档（2026-11-01）：在花园里挂着超时也一样处理，必须在建 UI 之前跑
		GardenData.checkPendingWipe();
		GardenData.processElfTreeDaily();
		//黄金草断登停发（玩家设定 2026-10-09）：2 天没进花园，离线金币作废并重新计时。
		//必须在任何 settleCoinweed（update 首帧结算 / 铲草 / 收菜结清）之前打卡。
		//提示延后到 update：tip 依赖 hint 提示条，此时还没建。
		coinweedIdleStopTip = GardenData.beginVisit( System.currentTimeMillis() );
		Music.INSTANCE.play( Assets.Music.GARDEN, true );

		//版面先算（layoutGeometry 只算数、不建 Gizmo），背景要用到算出来的农田/天空高度
		layoutGeometry();
		buildBackground();
		buildDecor();
		//克苏鲁皮肤：草地上一层缓慢上浮的孢子微光（纯装饰，不拦截点击）
		if (cthulhuSkin()) add( new CthulhuSpores( W, H, skyH ) );

		// Themed beds: header, terrace, cards and thumb dock all use the 5-skin garden chrome.
		patchAdd( GardenChrome.Part.TERRACE, gridL-5, gridT-5, gridW+10, gridH+10 );
		patchAdd( GardenChrome.Part.PANEL, buildL-3, buildT-3, buildW+6, buildH+6 );
		if (!sideLayout && buildVisible){
			float cardR = buildL-slotH-6;
			patchAdd( GardenChrome.Part.PANEL, left-2, buildT-3, cardR-(left-2), buildH+6 );
		}
		patchAdd( GardenChrome.Part.PANEL, barL-4, barT-4, barR-barL+8, Math.min(H-(barT-4),barB-barT+8) );
		patchAdd( GardenChrome.Part.PANEL, left-3, safeTop-2, right-left+6, navSize+(splitHeader?19:2)+4 );

		buildShopSpot();
		buildField();
		buildBuildArea();
		buildDrops();
		buildRain();
		buildChests();
		buildBar();
		buildHandSlot();
		buildDewCounter();
		buildHarvestAll();
		buildBackButton();
		buildTalentBtn();
		buildHomeButton();

		//商人抬到最上面：他在农田下方的草地上，只跟奖励箱、底栏这些有重叠，
		//排在它们前面加的话会被压住（noosa 后 add 的画在上面），所以建完一把提到最后。
		if (keeper != null) bringToFront( keeper );

		fx = new Group();
		add( fx );

		hint = new Hint();
		add( hint );

		//离线时下过雨：进花园先说一句，地上的露珠已经摆好了
		if (GardenData.rainLeft() > 0) {
			tip( "昨天下雨了，地上散落着 " + GardenData.rainLeft() + " 颗露珠，点一下收进水袋" );
		}

		bagPanel = new BagPanel();
		//visible 和 active 必须成对关：Button 的 hotArea 是挂在按钮底下的子节点，
		//它的 isActive() 会一路上看父节点（Gizmo.isActive = active && parent.isActive()），
		//所以只关 visible 的话，背包里那层全屏 blocker 从开局起就是「激活」的——
		//它比底栏按键注册得晚，Signal 又是后注册先派发，于是整屏点击全被它吃掉。
		bagPanel.visible = false;
		bagPanel.active = false;
		add( bagPanel );

		if (GardenData.tutorialSeen()) {
			tip( Messages.get( this, "tip_welcome" ) );
		} else {
			tutorial = new Tutorial();
			add( tutorial );
		}

		//最后加：手势不消费事件，但浮空图标得画在最上层
		add( new DragGesture() );

		//上次掷到、但泡泡还没演完（演到一半切屏 / 被杀进程）的传说天赋：进花园接着演。
		//放在最后 add = 画在最上层，而且它自带整屏点击接管，别的层点不动
		LegendTalent pending = GardenData.pendingTalent();
		if (pending != null) {
			add( new TalentBubble( pending ) );
		}

		//隐藏测试键：手机版没有键盘，连监听都不注册（和 PixelScene 那个 Alt+Enter 全屏键一个套路）
		if (DeviceCompat.isDesktop()) {
			KeyEvent.addKeyListener( growKey = new Signal.Listener<KeyEvent>() {
				@Override
				public boolean onSignal( KeyEvent event ) {
					if (event.code != Input.Keys.SPACE){
						return false;
					}
					growHeld = event.pressed;
					return true;   //吃掉：空格在本场景没有别的用途，别让它再往下传
				}
			});
		}

		refreshAll();
	}

	/**
	 * 背景分三层：天空（含远山）盖住上半屏，草地铺下半屏，农田和底栏后加、压在最上面。
	 * <p>
	 * 草地按 16px 地砖整块平铺（奇偶交替两种贴图，免得看出重复），
	 * 从天空底边开始铺——天空上方那块反正被盖住，不用白建。
	 */
	private void buildBackground() {
		int firstRow = (int)(skyH / TILE);
		int cols = (int)Math.ceil( W / TILE );
		int rows = (int)Math.ceil( H / TILE );


		for (int r = firstRow; r < rows; r++) {
			for (int c = 0; c < cols; c++) {
				Image g = tile( ((r + c) & 1) == 0
						? DungeonTileSheet.GRASS : DungeonTileSheet.GRASS_ALT );
				g.x = c * TILE;
				g.y = r * TILE;

				g.hardlight(palette.grass);
				add( g );
			}
		}

		Image sky = new Image( TitleSkin.gardenSky( MetaProgress.titleSkin() ) );
		sky.scale.set( W / sky.width, skyH / sky.height );
		sky.x = 0;
		sky.y = 0;
		add( sky );
	}

	/**
	 * 草地装饰：在农田和商人位之外的草地上撒一簇簇高草和野花。
	 * <p>
	 * 纯贴图，不参与任何逻辑也不接点击；画在农田/底栏之前，自然压在最下面。
	 * 用固定种子的 LCG 撒点——每次进花园长在同一处。随机撒的话玩家下次进来会以为
	 * 「我种的花呢」，反而像丢了东西。
	 */
	private void buildDecor() {
		//上下都给装饰留出的可用高；屏幕太矮（农田挤满）就干脆不撒
		float span = barT - 8 - skyH - TILE;
		if (span <= 0) return;

		int s = 20261006;
		int placed = 0;
		for (int attempt = 0; attempt < 400 && placed < 28; attempt++) {
			s = s * 1103515245 + 12345;
			float fx = ((s >>> 16) & 0x7FFF) / 32767f;
			s = s * 1103515245 + 12345;
			float fy = ((s >>> 16) & 0x7FFF) / 32767f;

			float x = align( fx * (W - TILE) );
			float y = align( skyH + fy * span );

			//农田和商人热区是要点的，装饰一律让开
			if (overlapsDecor( x, y, gridL - GAP, gridT - GAP, gridW + 2 * GAP, gridH + 2 * GAP )) continue;
			if (overlapsDecor( x, y, shopL - 6, shopT - 6, shopW + 12, shopH + 12 )) continue;
			//建筑区也是要点的（未解锁时它自己就是一片草），别在这儿再撒一簇
			if (buildVisible && overlapsDecor( x, y, buildL - 6, buildT - 6, buildW + 12, buildH + 12 )) continue;

			//约三成野花、七成高草，再各挑一半走备用帧，免得看出是同一张图刷的
			boolean alt = ((s >>> 22) & 1) == 0;
			int t;
			if ((s >>> 20) % 10 < 3) {
				t = alt ? DungeonTileSheet.FLAT_REGION_DECO : DungeonTileSheet.FLAT_REGION_DECO_ALT;
			} else {
				t = alt ? DungeonTileSheet.FLAT_HIGH_GRASS : DungeonTileSheet.FLAT_HIGH_GRASS_ALT;
			}

			Image g = tile( t );
			g.x = x;
			g.y = y;
			g.alpha( 0.9f );
			g.hardlight(palette.grass);
			add( g );
			placed++;
		}
	}

	/** 一个 TILE 见方的装饰贴图会不会压在给定矩形上（撒装饰时避让农田/商人用） */
	private static boolean overlapsDecor( float x, float y, float rx, float ry, float rw, float rh ) {
		return x + TILE > rx && x < rx + rw && y + TILE > ry && y < ry + rh;
	}

	/** Reserve controls first. The field, merchant and all four building slots then
	 * receive disjoint rectangles, even at 135×225 and 240×160. */
	private void layoutGeometry() {
		palette = CampPalette.current();
		skinId = MetaProgress.titleSkin();
		RectF safe = getCommonInsets();
		left = (float)Math.ceil(safe.left)+PAD;
		right = (float)Math.floor(W-safe.right)-PAD;
		safeTop = (float)Math.ceil(safe.top)+3;
		safeBottom = (float)Math.floor(H-safe.bottom)-3;
		float usableW = right-left, usableH = safeBottom-safeTop;
		sideLayout = usableW >= 190 && usableH < usableW * 1.05f;
		phone = !sideLayout && usableW < 300 && usableH >= usableW * 1.3f;
		splitBar = phone || (usableW < 183 && usableH >= 194);
		splitHeader = phone || usableW < 193;
		navSize = phone ? 28 : Math.min(26, Math.max(20,(int)(usableH*.093f)));
		dewWidth = splitHeader ? (phone ? Math.min(124,usableW*.6f) : Math.min(78,usableW*.57f)) : Math.min(92,usableW*.35f);

		// Narrow phones use two rows, never a compressed ten-icon strip.
		int cols = splitBar ? 5 : 10;
		slotW = Math.min(splitBar ? 46 : 36,(int)(usableW/cols));
		slotH = phone ? Math.min(36,(int)(slotW*.8f))
				: Math.min(slotW,Math.max(18,Math.min(34,(int)(usableH*(splitBar?.085f:.12f)))));
		barL = align((left+right-slotW*cols)/2);
		barR = barL+slotW*cols;
		barB = safeBottom;
		barT = barB - (splitBar ? slotH*2+2 : slotH);
		float top = safeTop+navSize+(splitHeader?22:6);
		float available = barT - 6 - top;
		float fieldW = usableW - (sideLayout ? 86 : 0);
		float fieldH = available - (sideLayout ? 0 : 41);
		plot = Math.max(11,(int)Math.min((fieldW-GAP*(GardenData.COLS-1))/GardenData.COLS,
				(fieldH-GAP*(GardenData.ROWS-1))/GardenData.ROWS));
		tilesPerSide = Math.max(1,Math.round(plot/TILE));
		plantScale = Math.min(1.25f,plot/TILE);
		dewBadgeScale = Math.max(.7f,Math.min(1,plot/32f));
		gridW = plot*GardenData.COLS+GAP*(GardenData.COLS-1);
		gridH = plot*GardenData.ROWS+GAP*(GardenData.ROWS-1);
		gridL = align((left+right-gridW)/2);
		float side = gridL-left-7;
		float room = sideLayout ? Math.min(side,gridH*.69f) : Math.min(available-gridH-8,usableW*.43f);
		buildCell = Math.max(12,(int)((room-GAP)/2));
		buildW = buildH = buildCell*2+GAP;
		buildVisible = true;
		if (sideLayout){
			gridT = align(top+(available-gridH)/2);
			buildL = align(gridL+gridW+6+(side-buildW)/2);
			buildT = align(gridT+(gridH-buildH)/2+Math.min(slotH/2,6));
			shopW = shopH = Math.min(58,Math.min(side,gridH*.52f));
			shopL = align(left+(side-shopW)/2);
			shopT = align(gridT+(gridH-shopH-navSize-8)/2);
			harvestX = align(left+(side-navSize)/2);
			harvestY = align(shopT+shopH+7);
			handX = align(buildL+(buildW-slotH)/2);
			handY = Math.max(top-2,buildT-slotH-4);
		} else {
			gridT = align(top+Math.max(0,available-gridH-buildH-8)*.7f);
			buildL = right-buildW;
			buildT = align(gridT+gridH+8);
			shopW = shopH = Math.min(56,Math.min(buildH,usableW-buildW-navSize-slotH-14));
			shopL = left;
			shopT = align(buildT+(buildH-shopH)/2);
			harvestX = align(shopL+shopW+5);
			harvestY = align(buildT+(buildH-navSize)/2);
			handX = align(buildL-slotH-4);
			handY = align(buildT+(buildH-slotH)/2);
		}
		skyH = Math.max(0,gridT-4);
	}

	/** 按当前主题摆一块九宫格装饰底（不接点击，纯视觉） */
	private NinePatch patchAdd( GardenChrome.Part part, float x, float y, float w, float h ){
		NinePatch p = GardenChrome.patch( skinId, part, align( x ), align( y ), Math.round( w ), Math.round( h ) );
		add( p );
		return p;
	}

	/** 弹窗底板：把 ColorBlock 底色隐藏（仍保留坐标供代码使用），换成主题九宫格面板 */
	private void rim( Group g, ColorBlock panel ){
		panel.visible = false;
		g.add( GardenChrome.patch( skinId, GardenChrome.Part.PANEL, panel.x, panel.y, panel.width(), panel.height() ) );
	}

	private float sheetWidth(float limit){ return Math.min(right-left,limit); }
	private float sheetHeight(){ return safeBottom-safeTop-8; }
	private float sheetX(float w){ return align((left+right-w)/2); }
	private float sheetY(float h){ return align(safeTop+Math.max(4,(safeBottom-safeTop-h)/2)); }


	/**
	 * 商人：原版商店老板序列帧（sprites/shopkeeper.png，14×14：站立 5 帧 + 眨眼 4 帧，
	 * idle 循环走完会抛一枚金币粒子，和地牢里那个同一个味道）。
	 * 点击弹出种子商店 {@link ShopDialog}。
	 */
	private void buildShopSpot() {
		final float l = shopL, t = shopT;
		boolean cthulhu = cthulhuSkin();
		//克苏鲁皮肤：商人换亡灵女王模型（24×24 的 0~3 帧待机，约 0.8 格高）
		final String sheet = TitleSkin.merchantSheet( MetaProgress.titleSkin() );
		final int frame = cthulhu ? 24 : 14;
		merchantFrame = frame;

		final float scale = Math.min(3f,Math.max(1f,(float)Math.floor(Math.min(shopW,shopH)/frame)));
		merchantScale = scale;

		TextureFilm film = new TextureFilm( sheet, frame, frame );
		keeper = new MovieClip( sheet );
		MovieClip.Animation idle = new MovieClip.Animation( cthulhu ? 4 : 10, true );
		if (cthulhu) idle.frames( film, 0, 1, 2, 3 );
		else idle.frames( film, 1, 1, 1, 1, 1, 0, 0, 0, 0 );
		keeper.play( idle );
		keeper.scale.set( scale );
		keeper.origin.set( 0, 0 );   //默认就是左上角，显式写清：缩放绕左上角，别被 placeCentered 带偏
		keeper.x = align( l + (shopW - frame * scale) / 2f );
		keeper.y = align( t + shopH - frame * scale );   //贴地站，头顶留白

		//idle 每循环完一轮抛一枚金币（照抄 sprites/ShopkeeperSprite 的抛法）
		keeper.listener = new MovieClip.Listener() {
			@Override
			public void onComplete( MovieClip.Animation anim ) {
				PixelParticle coin = new PixelParticle();
				//起点取商人手部位置（原版 11/6 于 14px 帧；亡灵女王按同比例 25/14 于 24px 帧）
				coin.reset( keeper.x + frame * (cthulhu ? 0.78f : 0.79f) * scale,
						keeper.y + frame * (cthulhu ? 0.44f : 0.43f) * scale,
						0xFFFF00, 1, 0.5f );
				coin.speed.y = -40;
				coin.acc.y = +160;
				GardenScene.this.add( coin );   //粒子自更新、寿命尽自灭，直接挂场景即可
			}
		};
		add( keeper );

		Button hit = new Button() {
			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				//必须挂到场景上：直接 add 会被算进这个 Button（Component 就是 Group），
				//弹窗就排到农田前面去了，会被格子盖住。
				GardenScene.this.add( new ShopDialog() );
			}
		};
		hit.setRect( l, t, shopW, shopH );
		add( hit );
		keeperHit = hit;

		//反作弊期间商人隐藏（2026-10-29）：贴图和热区一起藏，解除后 refreshAll 会再放出来
		boolean hidden = GardenData.cheat();
		keeper.visible = !hidden;
		keeperHit.visible = !hidden;
	}

	private void buildField() {
		for (int i = 0; i < GardenData.PLOTS; i++) {
			int col = i % GardenData.COLS, row = i / GardenData.COLS;
			PlotCell c = new PlotCell( i );
			c.setRect( gridL + col * (plot + GAP), gridT + row * (plot + GAP), plot, plot );
			cells[i] = c;
			add( c );
		}
	}

	/** 建建筑区：版面算过且画得下才建（画不下就整块不建，见 {@link #layoutBuildArea}） */
	private void buildBuildArea() {
		if (!buildVisible) return;
		buildArea = new BuildArea();
		buildArea.setRect( buildL, buildT, buildW, buildH );
		add( buildArea );
	}

	/** 第 slot 个建筑方格的左边缘（slot: 0..3，左上→右下，和 {@link GardenData#BUILD_SLOTS} 一致） */
	private float buildCellLeft( int slot ){ return buildL + (slot % 2) * (buildCell + GAP); }
	/** 第 slot 个建筑方格的上边缘 */
	private float buildCellTop( int slot ){ return buildT + (slot / 2) * (buildCell + GAP); }

	/**
	 * 点建筑区某一格：按「未解锁 / 已解锁未铲碎 / 已铲碎」三种状态分派（形态见 {@link BuildArea}）。
	 * 建筑页 / 建造 / 升级留到后续阶段，本阶段已铲碎时点格子只提示。
	 */
	private void onBuildCellClick( final int slot ) {
		if (!GardenData.buildUnlocked()) {
			// 未解锁：先问一句要不要花营地金币清理（扣钱由界面层负责，数据层只管置位）
			confirm(gardenUi("clear",GardenData.BUILD_CLEAR_PRICE),new Runnable(){
				@Override
				public void run() {
					if (!MetaProgress.withdraw( GardenData.BUILD_CLEAR_PRICE )) {
						tip( "营地金币不足，需要 " + GardenData.BUILD_CLEAR_PRICE + " 枚" );
						return;
					}
					GardenData.unlockBuildArea();
					MetaProgress.saveGlobal( true );
					refreshAll();
					tip( "已清理，把铲子用起来！" );
				}
			} );
			return;
		}

		if (!GardenData.buildBroken()) {
			// 已解锁未铲碎：得手持铲子 / 金铲子才铲得动
			if (held == null || (held.tool != GardenData.Tool.SHOVEL && held.tool != GardenData.Tool.GOLDEN_SHOVEL)) {
				tip( "把铲子用起来！（手持铲子点击草丛）" );
				return;
			}
			boolean golden = held.tool == GardenData.Tool.GOLDEN_SHOVEL;
			boolean broke = GardenData.shovelBuildGrass( golden );
			// 被点的这丛草变白并放大 0.1 秒（独立 fx 层，不动常驻草丛）
			if (fx != null) {
				fx.add( new GrassHitFx( buildCellLeft( slot ), buildCellTop( slot ), buildCell ) );
			}
			refreshAll();
			if (broke) {
				if (fx != null) fx.add( new GrassBreakFx() );   // 破碎并掉落飞出屏幕
				tip( "草丛铲碎了！露出 4 块空地（建筑功能后续开放）" );
			} else {
				tip( "还需 " + GardenData.buildClicksLeft( golden ) + " 下" );
			}
			return;
		}

		// 已铲碎：点空格 → 建造选择窗；手持铲子点土堆 → 挖金币；其余点已建筑格 → 管理窗
		if (GardenData.buildingType( slot ) == GardenData.BUILD_EMPTY) {
			openBuildPicker( slot );
		} else if (GardenData.buildingType( slot ) == GardenData.BUILD_MOUND
				&& held != null
				&& (held.tool == GardenData.Tool.SHOVEL || held.tool == GardenData.Tool.GOLDEN_SHOVEL)) {
			digMound( slot, held.tool == GardenData.Tool.GOLDEN_SHOVEL );
		} else {
			openBuildManage( slot );
		}
	}

	/**
	 * 铲一下土堆（B5，2026-11-03）：数据层结账（含每日上限截断与额外掉落掷骰），
	 * 金币由 {@link CoinFly} 飞入背包键逐枚入账（终点同金矿场收获）。
	 * 音效用金币掉落声；额外掉落只弹提示（进待交付清单，下局开局进背包）。
	 */
	private void digMound( int slot, boolean golden ) {
		GardenData.DigResult r = GardenData.digMound( slot, golden );
		float cx = buildCellLeft( slot ) + buildCell / 2f;
		float cy = buildCellTop( slot ) + buildCell / 2f;
		if (r.gold <= 0) {
			refreshAll();
			tip( r.capped ? "今天的产出已达上限" : "这里暂时挖不出东西" );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.GOLD );
		if (fx != null) {
			// 每 50 金币掉 1 枚（下限 1 枚，与金矿场收获同口径，避免卡顿）
			int coins = Math.max( 1, Math.min( 20, r.gold / 50 ) );
			fx.add( new CoinFly( cx, cy, coins, r.gold, 0f ) );
		} else {
			// 无特效层的兜底：直接入账（正常流程走不到这）
			MetaProgress.deposit( r.gold );
			MetaProgress.saveGlobal( true );
			if (goldCounter != null) goldCounter.add( r.gold );
		}
		refreshAll();
		if (r.bonusKey != null) {
			tip( r.bonusSeed ? "+" + r.gold + " 金，还挖到一颗种子！下局开局进背包"
					: "+" + r.gold + " 金，还挖到一件物品！下局开局进背包" );
		} else if (r.bonusSkipped) {
			tip( "+" + r.gold + " 金" );
		} else {
			tip( "+" + r.gold + " 金" );
		}
	}

	//──────────── 建筑页（B4，2026-10-17）：建造 / 管理 / 派遣怪 ────────────

	/** 方格上的建筑标注（本阶段无美术素材，只用文字；建筑图标等用户审核后再替换） */
	private static String gardenUi(String key,Object... values){
		return Messages.get(GardenScene.class,"ui_"+key,values);
	}

	private static String buildingName(int type){
		switch(type){
			case GardenData.BUILD_DEW_TOWER: return gardenUi("tower");
			case GardenData.BUILD_MOUND: return gardenUi("mound");
			case GardenData.BUILD_GOLD_MINE: return gardenUi("mine");
			case GardenData.BUILD_WAREHOUSE: return gardenUi("storage");
			default: return "";
		}
	}

	private static String buildingLabel(int type,int level){
		String name=buildingName(type);
		return name.isEmpty() ? "" : name+" LV"+level;
	}

	private static String buildingLabel(GardenData.Building b){
		if (b==null) return "";
		return b.isGoldMine() && b.golden ? gardenUi("gold_mine")+" LV"+b.level : buildingLabel(b.type,b.level);
	}

	/** 概率 → 展示文本：0.02 → "2%"，0.003 → "0.3%"（最多保留 1 位小数，整数不带小数点） */
	private static String chancePct( float p ) {
		float pct = p * 100f;
		if (Math.abs( pct - Math.round( pct ) ) < 0.05f){
			return String.valueOf( Math.round( pct ) ) + "%";
		}
		return String.valueOf( Math.round( pct * 10f ) / 10f ) + "%";
	}

	/** 收掉建筑弹窗（同时只会有一个） */
	private void closeBuildDialog() {
		if (buildDialog == null) return;
		closeLayer( buildDialog );
		buildDialog = null;
	}

	/** 换一个建筑弹窗：旧的先收掉再挂新的（动作后的收窗 / 重开由弹窗自己负责） */
	private void showBuildDialog( Group dlg ) {
		closeBuildDialog();
		if (dlg == null) return;
		buildDialog = dlg;
		add( dlg );
	}

	/** 未建筑方格：弹「建造」选择窗 */
	private void openBuildPicker( int slot ) {
		showBuildDialog( new BuildPicker( slot ) );
	}

	/** 已建筑方格：弹「管理」窗 */
	private void openBuildManage( int slot ) {
		showBuildDialog( new BuildManage( slot ) );
	}

	/** 金矿场某一槽：弹「派怪」窗（只列已解锁的观察者怪） */
	private void openDispatchPicker( int slot, int idx ) {
		showBuildDialog( new DispatchPicker( slot, idx ) );
	}

	/**
	 * 建一格：<b>先扣营地金币，扣得动才让数据层建</b>（数据层自己是纯状态变更）。
	 * 数据层失败（理论上点不到：点进来时格子必是空的）就把钱退回去，别扣了钱没房子。
	 */
	private void doBuild( int slot, int type ) {
		int cost = GardenData.buildCost( type );
		if (!MetaProgress.withdraw( cost )) {
			tip( "营地金币不足，需要 " + cost + " 枚" );
			return;
		}
		if (!GardenData.buildBuilding( slot, type )) {
			MetaProgress.deposit( cost );
			MetaProgress.saveGlobal( true );
			tip( "这里已经有建筑了" );
			return;
		}
		MetaProgress.saveGlobal( true );
		closeBuildDialog();
		refreshAll();
		//仓库改的是背包格数：BagPanel 的格子数在构造时定死，必须重建才能看到新增格
		if (type == GardenData.BUILD_WAREHOUSE) rebuildBagPanel();
		tip( "造好了：" + buildingLabel( type, GardenData.buildingLevel( slot ) ) );
	}

	/** 升级一格：满级直接返回；扣钱成功才让数据层升，成功后重开管理窗显示新数值 */
	private void doUpgradeBuilding( int slot ) {
		GardenData.Building b = GardenData.building( slot );
		int cost = GardenData.upgradeCost( b );
		if (cost < 0) {
			tip( "已经满级了" );
			return;
		}
		if (!MetaProgress.withdraw( cost )) {
			tip( "营地金币不足，需要 " + cost + " 枚" );
			return;
		}
		if (!GardenData.upgradeBuilding( slot )) {
			MetaProgress.deposit( cost );
			MetaProgress.saveGlobal( true );
			tip( "升级失败" );
			return;
		}
		MetaProgress.saveGlobal( true );
		refreshAll();
		if (b.isWarehouse()) rebuildBagPanel();
		openBuildManage( slot );
		tip( "升级到 " + buildingLabel( GardenData.building( slot ) ) );
	}

	/** 派一只怪进矿场的 idx 槽：成功后重开管理窗，立刻显示新状态 */
	private void doDispatch( int slot, int idx, SpectatorMonsterItem it ) {
		if (it == null || it.mob == null) return;
		if (!GardenData.dispatchWorker( slot, idx, it.mob.getSimpleName(), it.tier.ordinal() )) {
			tip( "派遣失败" );
			return;
		}
		MetaProgress.saveGlobal( true );
		refreshAll();
		openBuildManage( slot );
		tip( "已派 " + it.name() + " 进槽" + (idx + 1) );
	}

	/**
	 * 收获矿场金币：数据层先结清并把存储清零，金币由 {@link CoinFly} 逐枚入账
	 * （起点 = 该方格中心，终点 = 背包键），顶部 {@link GoldCounter} 跟着报数。
	 */
	private void doCollectMine( int slot ) {
		GardenData.Building b = GardenData.building( slot );
		if (b == null || !b.isGoldMine()) return;
		int got = GardenData.collectMine( slot );
		closeBuildDialog();
		if (got <= 0) {
			refreshAll();
			tip( "矿场里还没有金币" );
			return;
		}
		float cx = buildCellLeft( slot ) + buildCell / 2f;
		float cy = buildCellTop( slot ) + buildCell / 2f;
		// 每 50 金币掉 1 枚（上限 20 枚，和 {@link #doHarvestAll()} 一个口径，避免卡顿）
		int coins = Math.max( 1, Math.min( 20, got / 50 ) );
		refreshAll();     // 先重画（存储已清零），再飞金币
		if (goldCounter != null) goldCounter.begin();
		// 金币已由 GardenData.collectMine 当场入账（2026-11-04 修复中途退出丢钱），
		// 这里的飞行动画只做演出，不再逐枚 deposit
		if (fx != null) fx.add( new CoinFly( cx, cy, coins, got, 0f, false ) );
	}

	/**
	 * 升级套件强化（2026-11-14）：消耗花园背包 1 个升级套件，把矿场强化为金矿场。
	 * 保留等级/存金/在岗怪；此后休息怪自动卸下、空槽按品级自动补怪（优先高品级）。
	 */
	private void doGoldenUpgradeMine( final int slot ) {
		if (GardenData.countGardenItem( GardenItem.UPGRADE_KIT ) <= 0) {
			tip( "花园背包里没有升级套件（花园奖励稀有池可获得）" );
			return;
		}
		confirm(gardenUi("enhance_tip"),
				new Runnable() {
					@Override
					public void run() {
						if (!GardenData.goldenUpgradeMine( slot )) {
							tip( "强化失败：花园背包里没有升级套件" );
							return;
						}
						Sample.INSTANCE.play( Assets.Sounds.ITEM );
						refreshAll();
						tip( "金矿场强化完成！休息怪会自动卸下，空槽按品级自动补怪" );
					}
				} );
	}

	/**
	 * 底栏。整条不再铺半透明色块——每一格自己画原版工具栏底（{@link #toolbarBg}），
	 * 格子紧挨着摆，相邻格的边框拼起来就是原版那条长栏。
	 */
	private void buildBar() {
		//每格的左边缘直接取上一格取整后的右边缘，而不是各自 align( barL + i * slotW )——
		//slotW 是小数（铺满屏宽除下来基本除不尽），各格各自取整会一路累计偏差，
		//格子之间就露出发丝缝，原版那条「无缝长栏」的感觉就没了。
		int cols=splitBar?5:10;
		for (int i=0;i<GardenData.QUICK_SLOTS;i++){
			QuickCell q = new QuickCell(i);
			q.setRect(barL+(i%cols)*slotW,barT+(i/cols)*(slotH+2),slotW,slotH);
			quicks[i]=q;
			add(q);
		}

		//图标由 FrameButton 自己在 layout 里居中，不用再往场景上单摆一个
		bagBtn = new FrameButton( itemIcon( ItemSpriteSheet.BACKPACK, 0, 0 ) ) {
			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				openBag( !bagPanel.visible );
			}
		};
		bagBtn.setRect(barR-slotW,barB-slotH,slotW,slotH);
		bagBtn.useToolbarBg( BG_RIGHT );                                //它是整条栏的右端，要收口
		add( bagBtn );
	}

	/** 手持槽：底栏正上方居中一格，显示手里拿着的物品 */
	private void buildHandSlot() {
		float size = slotH;
		float x=handX, y=handY;

		handBg = GardenChrome.patch( skinId, GardenChrome.Part.SLOT_LIT, x, y, size, size );
		add( handBg );

		handIcon = new Image( Assets.Sprites.ITEMS );
		add( handIcon );

		handCount = renderTextBlock( 7 );
		handCount.hardlight( 0xFFFFFF );
		add( handCount );

		handIcon.visible = false;
		handCount.visible = false;
	}

	/** 刷新手持槽（空手时整格隐藏） */
	private void refreshHand() {
		if (handBg == null) return;

		boolean has = held != null && !held.empty();
		handBg.visible = has;
		handIcon.visible = has;
		handCount.visible = has && (held.plant != null || held.mobSeed != null) && held.count > 1;
		if (!has) return;

		if (held.mobSeed != null) {
			//怪物种子（2026-10-10）：画怪物贴图；没有对应贴图就退回占位图集图标
			if (!applyMobIcon( handIcon, held.mobSeed )) {
				handIcon.texture( Assets.Sprites.ITEMS );
				handIcon.frame( ItemSpriteSheet.film.get( held.sprite() ) );
			}
		} else {
			handIcon.texture( Assets.Sprites.ITEMS );
			handIcon.frame( ItemSpriteSheet.film.get( held.sprite() ) );
		}
		handIcon.scale.set( 1f );
		placeCentered( handIcon, handBg.x + handBg.width() / 2f, handBg.y + handBg.height() / 2f );

		if (handCount.visible) {
			handCount.text( String.valueOf( held.count ) );
			handCount.setPos( align( handBg.x + handBg.width() - handCount.width() - 3 ),
					align( handBg.y + handBg.height() - handCount.height() - 2 ) );
		}
	}

	/** 露水计数：`12/20 · 4:31`（攒满就只显示 `20/20`），倒计时每秒跟着 refreshAll 走 */
	private void buildDewCounter() {
		float bx=right-dewWidth, by=safeTop+(splitHeader?navSize+1:0);
		float bh=splitHeader?16:navSize;
		dewPill = GardenChrome.patch( skinId, GardenChrome.Part.PILL, bx, by, dewWidth, bh );
		add( dewPill );
		dewBarW = Math.max( 1, dewWidth - 6 );
		dewBarBg = new ColorBlock( dewBarW, 2, 0xB0000000 );
		dewBarBg.x = bx + 3;
		dewBarBg.y = by + bh - 3;
		add( dewBarBg );
		dewBarFg = new ColorBlock( dewBarW, 2, 0xFF000000 | (skinId == TitleSkin.CTHULHU ? palette.spark : 0x5AB0E0) );
		dewBarFg.x = dewBarBg.x;
		dewBarFg.y = dewBarBg.y;
		add( dewBarFg );
		dewIcon=itemIcon(ItemSpriteSheet.WATERSKIN,bx+9,by+(bh-2)/2);
		add(dewIcon);
		dewText=renderTextBlock(8);
		dewText.hardlight(0xD4F7FF);
		add(dewText);
		dewTextX=bx+18;
		dewTextCy=by+(bh-2)/2;
		importBtn=new FrameButton(null){
			@Override protected void onClick(){ openGiftPanel(); }
		};
		float from=left+2*(navSize+3);
		float to=splitHeader?right-navSize-3:bx-navSize-6;
		importBtn.setRect(from,safeTop,to-from,navSize);
		add(importBtn);
		importText=label(Messages.get(this,"gift_title"),importBtn,7);
		CampPalette.center(importText,centerX(importBtn),centerY(importBtn),importBtn.width()-3,navSize-4);
		importText.hardlight(palette.text);
		add(importText);

		//雨天倒计时（2026-10-08）：下雨时在顶部居中显示剩余时长（时:分:秒），雨停自动隐藏
		rainText = renderTextBlock( 8 );
		rainText.hardlight( 0xBFE9FF );
		add( rainText );
		rainText.visible = false;
	}

	/** 露水文本：`12/20 · 4:31`；满了就不挂倒计时 */
	private String dewLabel() {
		String s = Messages.get( this, "dew_count", GardenData.dew(), GardenData.dewMax() );
		long n = GardenData.nextDewIn();
		return n < 0 ? s : s + " · " + mmss( n );
	}

	/** 时:分:秒（雨天倒计时用） */
	private static String hhmmss( long ms ) {
		long s = Math.max( 0, ms / 1000L );
		long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
		return (h > 0 ? h + ":" : "") + String.format( "%02d:%02d", m, sec );
	}

	/** 毫秒 → `M:SS`。向上取整——显示 0 秒时其实还没攒好，容易让人白等 */
	private static String mmss( long ms ) {
		long s = (ms + 999) / 1000;
		return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
	}

	/**
	 * 返回键：带底框，热区 28×28（原来 20×20 太难点）。
	 * <p>
	 * 长按 {@link #RESET_HOLD} 秒清掉教程标记——想重看引导的隐藏入口，不占 UI。
	 */
	private void buildBackButton() {
		FrameButton back = new FrameButton( Icons.LEFTARROW.get() ) {
			/** 已经按住多久（秒） */
			private float hold = 0f;

			@Override
			public void update() {
				//Button.longClick 是个 static 字段，改它会全局生效（别的按钮一起遭殃），
				//所以这里自己数时间：按着的时候把 pressTime 喂回 0，基类那 0.5 秒的长按就永远够不着
				if (pressedButton == this) {
					pressTime = 0f;
					if ((hold += Game.elapsed) >= RESET_HOLD) {
						hold = 0f;
						//和基类的长按一样收尾：这次按下算用掉了，松手不会再触发一次返回
						pressedButton = null;
						hotArea.reset();
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						GardenData.resetTutorial();
						tip( Messages.get( GardenScene.this, "tut_reset" ) );
					}
				} else {
					hold = 0f;
				}
				super.update();
			}

			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				onBackPressed();
			}
		};
		back.setRect(left,safeTop,navSize,navSize);
		add( back );
	}

	/** 顶栏第二颗：天赋表（原版天赋图标，28×28 跟返回键同一档大小） */
	private void buildTalentBtn() {
		FrameButton b = new FrameButton( Icons.TALENT.get() ) {
			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				//挂到场景上：add 到自己身上会被算进这个 Button，弹层就排到农田前面、被格子盖住
				GardenScene.this.add( new TalentListDialog() );
			}
		};
		b.setRect(left+navSize+3,safeTop,navSize,navSize);
		add( b );
	}

	/**
	 * 家园入口（2026-11-18）：露水条左侧的向右箭头。
	 * <p>
	 * 放在顶栏而不是屏幕右缘，避免和 pc 宽屏右侧的建筑区重叠。
	 * 极窄屏放不下时退到露水条下方，仍然靠右。
	 */
	private void buildHomeButton() {
		Image arrow = Icons.RIGHTARROW.get();
		arrow.hardlight( 0xFFD24A );

		FrameButton b = new FrameButton( arrow ) {
			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				ShatteredPixelDungeon.switchScene( HomeScene.class );
			}
		};

		b.setRect((splitHeader?right:right-dewWidth-3)-navSize,safeTop,navSize,navSize);
		add( b );
	}

	/**
	 * 切后台 / 熄屏时补一次落盘。
	 * <p>
	 * 平时 persist() 只置脏标记，真写盘由 {@link #onBackPressed} 触发；但进程可能在这期间被杀，
	 * 所以在这个很少发生、又「马上就要走」的时刻强制写一次。
	 * <p>
	 * <b>落盘前必须先 {@link #stowHeld()}</b>：手里的东西不在任何格子里，persist() 不会写它。
	 * 之前只在返回键收手，于是「拿着露水壶 / 铲子 / 种子切出去、安卓在后台杀进程，回来就没了」
	 * ——用户实测的丢件，就是这条。
	 */
	@Override
	public void onPause() {
		stowHeld();
		MetaProgress.saveGlobal( true );
		//雨声是自己开的播放器，安卓切后台时没人替它按暂停（noosa 那套只管 BGM）
		if (rainAudio != null && rainAudio.isPlaying()) rainAudio.pause();
		super.onPause();
	}

	@Override
	public void onBackPressed() {
		// Most garden overlays are Groups, not Windows. Back dismisses only the
		// foremost layer, without spending, harvesting or switching scenes.
		for (int i=members.size()-1; i>=0; i--){
			com.watabou.noosa.Gizmo g=members.get(i);
			if (g==null || !g.visible || !g.active) continue;
			if (g instanceof com.shatteredpixel.shatteredpixeldungeon.ui.Window) return;
			if (g==confirmDialog){ closeConfirm(); return; }
			if (g==chestMenu){ closeChestMenu(); return; }
			if (g==tradeDialog){ closeLayer(tradeDialog); tradeDialog=null; return; }
			if (g==seedMenu){ closeSeedMenu(); return; }
			if (g==seedPeek){ closeSeedPeek(); return; }
			if (g==buildDialog){
				if (g instanceof DispatchPicker) openBuildManage(((DispatchPicker)g).buildingSlot);
				else closeBuildDialog();
				return;
			}
			if (g==bagPanel){ openBag(false); return; }
			if (g instanceof ShopDialog.BuyDialog || g instanceof ShopDialog || g instanceof ConsoleDialog
					|| g instanceof HarvestDialog || g instanceof CountDialog || g instanceof GiftPanel
					|| g instanceof TalentListDialog){
				closeLayer((Group)g);
				refreshAll();
				return;
			}
			// A reward must finish through its own reveal path, not be discarded.
			if (g instanceof ItemBubble || g instanceof TalentBubble || g instanceof MobDropReveal) return;
		}

		//手里还拿着东西就先收回背包，否则它不在任何格子里、不会被 persist 写进存档
		stowHeld();
		//离开前落盘：persist() 只置脏，真正写文件在这里
		MetaProgress.saveGlobal( true );
		ShatteredPixelDungeon.switchScene( CampScene.class );
	}

	/** 把手里的东西收回空格（先找背包、再找快捷栏）；都满了转「临时存储」，绝不静默丢弃 */
	private void stowHeld() {
		if (held == null || held.empty()) {
			held = null;
			return;
		}
		int slot = GardenData.firstEmptyBagSlot();
		if (slot >= 0) {
			GardenData.bagPut( slot, held );
		} else {
			boolean stowed = false;
			for (int i = 0; i < GardenData.QUICK_SLOTS; i++) {
				if (GardenData.quick(i) == null) {
					GardenData.quickPut( i, held );
					stowed = true;
					break;
				}
			}
			//背包与快捷栏全满：以前这里直接把 held 置 null —— 那叠不在任何格子里，
			//persist() 不会写它，玩家一离开花园就永久丢失（实测：拿着东西时又被塞满背包）。
			//改为转存「临时存储」：写进存档（面板暂不显示），下次进花园 read 时自动捞回可见格。
			if (!stowed) {
				GardenData.stowOverflow( held );
			}
		}
		held = null;
	}

	//******************************** 主循环 ********************************

	@Override
	public void update() {
		super.update();

		refreshAcc += Game.elapsed;
		if (refreshAcc >= (growHeld ? REFRESH_FAST : REFRESH)) {
			//隐藏测试键：把这一段积攒的时间按倍率快进给植物。减 1 是因为这段真实时间
			//本来也已经走过了，不减的话实际倍率是 GROW_SPEED+1，跟常量写的对不上。
			//放在这个块里而不是每帧调：fastForward 里的 persist() 是「重新编码整份花园
			//数据」，每帧调就是每秒重建 60 遍全是垃圾；而且这样进度条和快进永远同一拍，
			//不会出现「数据跳了、条还停在上一帧」。
			if (growHeld) {
				GardenData.fastForward( (long)(refreshAcc * 1000f * (GROW_SPEED - 1f)) );
			}
			refreshAcc = 0f;
			//金矿场（B3）：先结算再重画，否则显示的永远是上一拍的金币/在岗状态
			//（幂等；每帧调也只计「上次结算点→现在」的增量）
			GardenData.settleMines( System.currentTimeMillis() );
			refreshAll();
			//雨天：跨 2 小时槽位掷点、在线雨中每 30 秒回露水（幂等，没解锁秒过）
			GardenData.settleRain( System.currentTimeMillis() );
			syncRain();
			//黄金草被动金币：结算点到了就入账（幂等；未成熟 / 没到整点秒过）
			int coinGold = GardenData.settleCoinweed( System.currentTimeMillis() );
			if (coinGold > 0) {
				tip( Messages.get( this, "coinweed_gain", coinGold ) );
			} else if (coinweedIdleStopTip) {
				//断登停发：进花园那一刻离线金币已被重置（beginVisit），给玩家一句说明
				tip( Messages.get( this, "coinweed_idle_stop" ) );
			}
			coinweedIdleStopTip = false;
		}

		if (hint != null) hint.tick( Game.elapsed );

		//商人收种子时「鼓一下」，剩余时间归零就回到常态缩放
		if (merchantPop > 0f){
			merchantPop = Math.max( 0f, merchantPop - Game.elapsed );
			if (keeper != null){
				float k = merchantPop / MERCHANT_POP;
				keeper.scale.set( merchantScale * (1f + 0.25f * (float)Math.sin( k * Math.PI )) );
			}
		}
	}

	@Override
	public void destroy() {
		//离开花园的最后一道闸：不管从哪条路换的场景（返回键走的是 onBackPressed，
		//将来再有人加别的出口也一样），手里拿着的东西都先放回格子再拆场景，否则它只活在内存里。
		stowHeld();
		MetaProgress.saveGlobal( true );
		super.destroy();
		//自己开的雨声播放器得自己收（它是流式的，还占着文件句柄），
		//顺带把被雨天压过的 BGM 音量恢复——不然「下雨时退出去」下一幕就一直是 75%
		if (rainAudio != null) {
			rainAudio.stop();
			rainAudio.dispose();
			rainAudio = null;
		}
		Music.INSTANCE.volume( SPDSettings.musicVol() * SPDSettings.musicVol() / 100f );
		//监听挂在全局 KeyEvent 上，不收掉的话进出花园几次就挂上好几个，
		//表现是「空格越按越快」——和 Button 的 hotArea 一样，是全局注册的东西，得自己摘。
		if (growKey != null) {
			KeyEvent.removeKeyListener( growKey );
			growKey = null;
		}
	}

	//******************************** 交互 ********************************

	/**
	 * 点农田：用手里的东西对它干活。空手就只报状态。
	 * <p>
	 * 手里拿什么决定干什么——种子种下、水壶浇水、铲子铲除，不再有「模式」。
	 */
	private void onPlot( int index ) {
		GardenData.Plot p = GardenData.plot( index );
		if (p == null) return;

		//---- 未开发的泥土地：点它是「买这块地」，不是种地 ----
		if (!GardenData.developed( index )) {
			askDevelop( index );
			return;
		}

		//---- 长草的格子：手里是铲子就铲草，否则只报状态 ----
		if (GardenData.weedy( index )) {
			if (held != null && (held.tool == GardenData.Tool.SHOVEL || held.tool == GardenData.Tool.GOLDEN_SHOVEL)) {
				shovelWeeds( index );
			} else {
				tip( Messages.get( this, "weed_here" ) );
			}
			return;
		}

		//---- 空手：熟了就能收，没熟只报状态 ----
		if (held == null || held.empty()) {
			if (!p.planted()) {
				tip( Messages.get( this, "plot_empty" ) );
			} else {
				long now = System.currentTimeMillis();
				if (GardenData.stage( p, now ) >= 4) {
					openHarvest( index );
				} else {
					int pct = Math.round( GardenData.progress( p, now ) * 100f );
					//怪物种子（2026-10-10 修复）：名字走怪物名，原先按植物取名字会 NPE
					String nm = p.mobSeed != null ? mobSeedName( p.mobSeed ) : p.plant.displayName();
					tip( Messages.get( this, "stage_progress", nm, pct ) );
				}
			}
			return;
		}

		//---- 铲子 / 金铲子 ----
		if (held.tool == GardenData.Tool.SHOVEL || held.tool == GardenData.Tool.GOLDEN_SHOVEL) {
			//2026-11-08 玩家口径：精灵之树可以铲（原来这里一刀拦死），全场至多一棵由 GardenData.plant 保证
			//铲除返还：按商店基准价（不受每日行情浮动）；普通铲 50%（成熟与未成熟一样），金铲铲成熟作物 100%
			int refund = 0;
			//怪物种子（2026-10-10 修复）：铲除不返还（规格：不进商店、铲除不返还）；plant 为 null 原先会 NPE
			if (p.planted() && p.plant != null) {
				boolean golden = held.tool == GardenData.Tool.GOLDEN_SHOVEL;
				boolean mature = GardenData.progress( p, System.currentTimeMillis() ) >= 1f;
				refund = Math.round( p.plant.seedPrice() * (golden && mature ? 1.0f : 0.5f) );
			}
			//黄金草等被动金币：铲掉前先结清。注意 settleCoinweed 自己就入账 + 存过档了，
			//这里不能再把它并进返还里一起 deposit —— 那是把同一笔钱记两遍
			int gold = GardenData.settleCoinweed( System.currentTimeMillis() );
			if (GardenData.shovel( index )) {
				Sample.INSTANCE.play( Assets.Sounds.TRAMPLE );
				fx.add( new Dust( cells[index], SOIL ) );
				if (refund > 0) {
					MetaProgress.deposit( refund );
					MetaProgress.saveGlobal( true );
					tip( Messages.get( this, "shovel_refund", refund ) );
				} else if (gold > 0) {
					//没返还、只有被动金币：报金币那一句（被动那笔在 update 里也会报）
					tip( Messages.get( this, "coinweed_gain", gold ) );
				} else {
					tip( Messages.get( this, "shovel_done" ) );
				}
			} else {
				tip( Messages.get( this, "shovel_empty" ) );
			}
			refreshAll();
			return;
		}

		//---- 露水壶 ----
		if (held.tool == GardenData.Tool.DEW_VIAL) {
			if (!p.planted()) {
				tip( Messages.get( this, "water_no_plant" ) );
			} else if (GardenData.progress( p, System.currentTimeMillis() ) >= 1f) {
				//熟了：浇也白浇，先说清楚，别让玩家以为露水扣了是有效果的
				tip( Messages.get( this, "water_mature" ) );
			} else if (p.waterCount >= GardenData.WATER_MAX) {
				tip( Messages.get( this, "water_full", GardenData.WATER_MAX ) );
			} else if (!GardenData.canWater()) {
				tip( Messages.get( this, "water_no_dew" ) );
			} else if (GardenData.water( index )) {
				Sample.INSTANCE.play( Assets.Sounds.WATER );
				fx.add( new WaterGlow( cells[index] ) );
				tip( Messages.get( this, "watered", p.waterCount, GardenData.WATER_MAX ) );
				//浇完立刻落盘：平时 persist() 只置脏，真写文件要等切后台 / 回营地
				MetaProgress.saveGlobal( true );
			}
			refreshAll();
			return;
		}

		//---- 浇水壶（十字 5 格）/ 金浇水壶（3×3 9 格）：一次给范围里的作物各浇一层 ----
		if (held.tool == GardenData.Tool.WATERING_CAN || held.tool == GardenData.Tool.GOLDEN_WATERING_CAN) {
			waterArea( index, held.tool == GardenData.Tool.GOLDEN_WATERING_CAN );
			return;
		}

		//---- 花园道具（肥料类）：对着一株已种的作物使用 ----
		if (held.item != null) {
			useItemOnPlot( index );
			return;
		}

		//---- 种子 ----
		//反作弊期间土地无法种植（2026-10-29）：先把话说明白，别落成下面那句「没有种子」
		if (GardenData.cheat()) {
			tip( Messages.get( this, "cheat_no_plant" ) );
			return;
		}
		if (p.planted()) {
			tip( Messages.get( this, "plot_occupied" ) );
			return;
		}
		if (GardenData.plant( index, held )) {
			Sample.INSTANCE.play( Assets.Sounds.PLANT );
			//怪物种子（2026-10-10 观察者怪物箱）：名字走怪物名
			String name = held.mobSeed != null ? mobSeedName( held.mobSeed ) : held.plant.displayName();
			//还有剩就继续拿着，方便连种；种完最后一颗自动放手
			if (held.count <= 0) held = null;
			tip( Messages.get( this, "planted", name ) );
			//种下立刻落盘：平时 persist() 只置脏，真写文件要等切后台 / 回营地；
			//安卓在后台被强杀时那次写入就没了，正在种植的种子会凭空少一株（2026-10-20 补齐）
			MetaProgress.saveGlobal( true );
		} else {
			tip( Messages.get( this, "no_seed" ) );
		}
		refreshAll();
	}

	/**
	 * 点未开发的泥土地：问一句要不要花金币把这块地开发出来。
	 * <p>
	 * 价格是「基础价 + 每多开发一块涨一次」，所以每次点都现算一遍（不是点开时锁死的旧价）；
	 * 钱不够就只给一句提示，不弹确认框——省得玩家点进去才发现买不起。
	 */
	private void askDevelop( final int index ) {
		final int price = GardenData.mudPrice();
		if (MetaProgress.bankedGold() < price) {
			tip( Messages.get( this, "mud_no_gold", price ) );
			return;
		}
		confirm( Messages.get( this, "mud_ask", price ), new Runnable() {
			@Override
			public void run() {
				//从弹窗弹出到点确定之间价格不会变（开发动作只有这一处），但钱可能会被别的地方花掉，
				//所以扣款失败就当场作罢，别白送一块地；扣款前也再确认一遍这地还是土，
				//免得出岔子成了「钱扣了地没开」
				if (!GardenData.isMud( index ) || !MetaProgress.withdraw( price )) {
					return;
				}
				if (GardenData.developMud( index )) {
					MetaProgress.saveGlobal( true );
					Sample.INSTANCE.play( Assets.Sounds.PLANT );
					fx.add( new Dust( cells[index], SOIL ) );
					tip( Messages.get( this, "mud_done", GardenData.mudPrice() ) );
					refreshAll();
				}
			}
		} );
	}

	/**
	 * 铲草：草没了，顺带把掉落物送到位。
	 * <p>
	 * 种子先试背包，塞不下就落在这格地上（30 分钟内点得回来）；露水直接进袋，
	 * 露水袋满了那一份就白掉了——和开箱、收箱子码同一个口径。
	 */
	private void shovelWeeds( int index ) {
		ArrayList<GardenData.Stack> found = new ArrayList<>();
		int dew = GardenData.shovelWeeds( index, found );

		Sample.INSTANCE.play( Assets.Sounds.TRAMPLE );
		fx.add( new Dust( cells[index], 0x8CE04A ) );   //草绿色

		boolean dropped = false;
		for (GardenData.Stack st : found) {
			if (GardenData.bagAdd( st )) {
				fx.add( new SeedFly( cells[index].centerX(), cells[index].centerY(),
						new GardenPlant[]{ st.plant }, FlyTo.BAG, 0f ) );
			} else {
				GardenData.dropSeed( index, st.plant, st.count );
				dropped = true;
			}
		}
		if (dew > 0) {
			fx.add( new SeedFly( cells[index].centerX(), cells[index].centerY(),
					dewSprites( dew ), FlyTo.DEW, 0f ) );
		}

		refreshAll();
		if (dropped) {
			tip( Messages.get( this, "weed_dropped" ) );
		} else if (dew > 0 || !found.isEmpty()) {
			tip( Messages.get( this, "weed_done" ) );
		} else {
			tip( Messages.get( this, "weed_nothing" ) );
		}
	}

	/**
	 * 收菜：把熟了的作物展示出来，让玩家选怎么处理它。
	 * <p>
	 * 修复（2026-10-17）：<b>只有点了选项才真正消耗这株作物</b>；
	 * 点旁边取消 = 什么都没发生，作物留在原地、可以再点。
	 * （原逻辑是先 harvest 再弹窗，点旁边取消就只剩消耗、没领到奖励。）
	 */
	private void openHarvest( int index ) {
		//黄金草等被动金币：结算点到了就入账（幂等；update 循环里也会结算并存入）
		int gold = GardenData.settleCoinweed( System.currentTimeMillis() );

		//怪物种子（2026-10-10 观察者怪物箱）：收获直接结算（解锁 / 折算金币），不弹三选一
		GardenData.Plot plot = GardenData.plot( index );
		if (plot != null && plot.mobSeed != null) {
			String msg = GardenData.harvestMobSeedAndSettle( index );
			if (msg == null) {
				return; //进度刚好没过线，当没点
			}
			Sample.INSTANCE.play( Assets.Sounds.PLANT );
			refreshAll();
			tip( gold > 0 ? (Messages.get( this, "coinweed_gain", gold ) + "\n" + msg) : msg );
			return;
		}

		//不再先消耗作物：只读展示，点选项时（HarvestDialog.pick）才真正 harvest
		if (plot == null || plot.plant == null) {
			return;
		}
		//精灵之树是永久功能植物：不能收获/铲除，否则全局唯一的树会被误删
		if (plot.plant == GardenPlant.ELFTREE) {
			tip( Messages.get( this, "elftree_noharvest" ) );
			return;
		}
		if (GardenData.progress( plot, System.currentTimeMillis() ) < 1f) {
			return; //进度刚好没过线，当没点
		}
		Sample.INSTANCE.play( Assets.Sounds.PLANT );
		if (gold > 0) {
			tip( Messages.get( this, "coinweed_gain", gold ) );
		}
		add( new HarvestDialog( plot.plant, index ) );
	}

	/**
	 * 点快捷栏 / 背包格子：空手就把它拿起来，手上有东西就跟这格交换。
	 * 快捷栏和背包用的是同一套规则——搬运物品就这么一条。
	 */
	private void onCell( GardenData.Stack cellStack, boolean quick, int index ) {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );

		GardenData.Stack taken = (cellStack == null || cellStack.empty()) ? null : cellStack;
		if (held == null && taken == null) {
			return; //空格 + 空手，什么也不用做
		}

		if (quick) {
			GardenData.quickPut( index, held );
		} else {
			GardenData.bagPut( index, held );
		}
		held = taken;

		//从背包里拿了东西出来就把背包收掉。背包开着的时候，面板里那层全屏 blocker 是「激活」的，
		//它注册得比地块晚、Signal 又是后注册先派发，于是接下来的每一次点击都被它吃掉——
		//用户报的「点了种子再点地块种不下去」就是这个（教程发的种子是进背包的，必经这一步）。
		if (!quick && held != null) openBag( false );

		if (held != null) {
			tip( Messages.get( this, "item_held", itemName( held ) ) );
		}
		refreshAll();
	}

	/** 花园物品的显示名 */
	private String itemName( GardenData.Stack st ) {
		if (st == null) return "";
		if (st.tool != null) return Messages.get( this, "tool_" + st.tool.id );
		if (st.item != null) return st.item.displayName();
		//怪物种子（2026-10-10 修复）：plant 为 null 的一支原先漏判直接 NPE（玩家实测：点击背包里的怪物崩溃）
		if (st.mobSeed != null) return mobSeedName( st.mobSeed );
		//2026-10-21 兜底：四者全空的脏叠（旧档/异常交换）也不允许 NPE
		return st.plant != null ? st.plant.displayName() : "";
	}

	private void openBag( boolean open ) {
		if (!open) closeSeedMenu();   //背包收了，贴在格子上的小选项框也得跟着收
		bagPanel.visible = open;
		//visible 只管画：PointerArea.isActive() 看的是 active（而且会一路往上看父节点），
		//所以关的时候得把 active 一起关，否则背包那层全屏 blocker 关掉了还在吃点击
		bagPanel.active = open;
		if (bagBtn != null) bagBtn.setOn( open );
		if (open) {
			bagPanel.refresh();
			bringToFront( bagPanel );
		}
		if (tutorial != null && tutorial.visible) {
			bringToFront( tutorial );
		}
	}

	/**
	 * 容量变了（买了花园背包扩容）时重建背包面板。
	 * <p>
	 * BagPanel 的格子数是<b>构造时</b>按 {@link GardenData#bagCapacity()} 定死的，扩容后老面板
	 * 还是原来那一批格子（多出来的 5 格根本不存在）。这里照 {@link #closeLayer(Group)} 的规矩
	 * 先收掉旧面板（只 erase 不 destroy 的话，旧面板那层全屏 blocker 会继续吃点击），再新建一个，
	 * 并把「开着 / 关着」的状态原样还原——别让扩容那一下把背包莫名弹出来或者关掉。
	 */
	private void rebuildBagPanel() {
		boolean wasOpen = bagPanel != null && bagPanel.visible;
		closeLayer( bagPanel );
		bagPanel = new BagPanel();
		bagPanel.visible = wasOpen;
		//visible 只管画：blocker 的 isActive() 看的是 active，关着就得一起关（同 openBag）
		bagPanel.active = wasOpen;
		add( bagPanel );
		if (bagBtn != null) bagBtn.setOn( wasOpen );
		if (wasOpen) {
			bagPanel.refresh();
			bringToFront( bagPanel );
		}
		if (tutorial != null && tutorial.visible) {
			bringToFront( tutorial );
		}
	}

	//******************************** 刷新 ********************************

	private void refreshAll() {
		long now = System.currentTimeMillis();
		//土地改革：解锁后白送的那块地，同一场内也要立刻生效（没解锁 / 已送过就是两个判断）
		GardenData.applyLandReform();
		for (PlotCell c : cells) c.refresh( now );
		//反作弊：场上已经在的商人也得跟着消失（触发点是在花园里收礼，不是重进场景）
		if (keeper != null) keeper.visible = !GardenData.cheat();
		if (keeperHit != null) keeperHit.visible = !GardenData.cheat();
		syncDrops();   //顺带清一遍过期的掉落堆，摆在花园里就看得见它自己消失
		for (QuickCell q : quicks) q.refresh();
		refreshHand();
		if (buildArea != null) buildArea.refresh();
		if (bagPanel != null && bagPanel.visible) bagPanel.refresh();

		if (dewText != null) {
			dewText.text( dewLabel() );
			CampPalette.fit(dewText,dewWidth-22,12);
			dewText.setPos(dewTextX,dewTextCy-dewText.height()/2f);
		}
		if (dewBarFg != null && dewBarW > 0) {
			int max = Math.max( 1, GardenData.dewMax() );
			float ratio = Math.max( 0f, Math.min( 1f, GardenData.dew() / (float)max ) );
			dewBarFg.size( Math.max( 1f, dewBarW * ratio ), 2f );
			dewBarFg.visible = GardenData.dew() > 0;
		}
		if (dewIcon != null) {
			dewIcon.alpha( GardenData.canWater() ? 1f : 0.4f );
		}
		if (rainText != null) {
			long rem = GardenData.rainRemainingMs();
			rainText.visible = rem > 0;
			if (rem > 0) {
				rainText.text( Messages.get( this, "rain_countdown", hhmmss( rem ) ) );
				float room = splitHeader ? right-left-dewWidth-2 : importBtn.width();
				float cx = splitHeader ? left+room/2 : centerX(importBtn);
				float cy = splitHeader ? dewTextCy : safeTop+navSize*.75f;
				CampPalette.center(rainText,cx,cy,room-2,splitHeader?11:8);
			}
			if(!splitHeader) CampPalette.center(importText,centerX(importBtn),safeTop+navSize*(rem>0?.28f:.5f),
					importBtn.width()-3,rem>0?8:navSize-4);
		}
		if (bagBtn != null) {
			bagBtn.setOn( bagPanel != null && bagPanel.visible );
		}
	}

	private void tip( String msg ) {
		if (hint != null) {
			//面板是后加的，画在提示条上面——不把提示条抬到最前，开着商店/背包时
			//「买不起」「装不下」「今日已买满」这些提示全被面板盖住，玩家只看到点了一下没反应
			bringToFront( hint );
			hint.show( msg );
		}
	}

	/**
	 * 教程结束的领种子收尾：发物资 + 播飞行动画。
	 * 面板中心 (sx,sy) 由调用方在收掉引导层之前取好——那时候才知道面板在哪。
	 */
	private void flyTutorialSeeds( float sx, float sy ) {
		if (GardenData.grantTutorialSeeds() <= 0) {
			//背包塞不下（正常不会发生，新档背包是空的），至少别让玩家以为发过了
			tip( Messages.get( this, "tut_seed_full" ) );
			return;
		}
		refreshAll();
		tip( Messages.get( this, "tut_reward" ) );
		fx.add( new SeedFly( sx, sy ) );
	}

	//******************************** 小工具 ********************************

	/**
	 * 建一个「相机已经接好」的滚动面板。
	 * <p>
	 * {@link ScrollPane#layout()} 头一行就调 {@code camera()}，而 {@code camera()} 是顺着父链
	 * 往上找的，找不到就返回 <b>null</b>（{@code Gizmo.camera()} 的 else 分支）。弹层这会儿
	 * 还没 {@code add} 到场景上，父链是断的 —— 于是构造体里那句 {@code setRect} 直接空指针，
	 * 点商人 / 点天赋表都是这个崩法。
	 * <p>
	 * 别处的滚动面板没这毛病是用 <b>Window</b> 装的：Window 自带一台相机，父链一接上就有了。
	 * 这里的弹层都是裸 Group，所以得手动把场景相机（= {@code Camera.main}）挂上去。
	 * 挂的本来就是场景自己那台，画出来的位置和没挂一样。
	 */
	private ScrollPane sceneScroll( Component content ) {
		ScrollPane p = new ScrollPane( content );
		p.camera = camera();
		return p;
	}

	/** 从 items.png 图集取一个物品图标（用 ItemSpriteSheet.film，零额外分配） */
	private static Image itemIcon( int image, float cx, float cy ) {
		Image ic = new Image( Assets.Sprites.ITEMS );
		ic.frame( ItemSpriteSheet.film.get( image ) );
		placeCentered( ic, cx, cy );
		return ic;
	}

	/**
	 * 观察者怪物种子（2026-10-10）：把一张图集图标换画成「怪物贴图第一帧」。
	 * 找不到对应贴图则不改变 icon（返回 false）。noosa 走纹理缓存，重复调用不重复加载。
	 */
	private static boolean applyMobIcon( Image icon, String mobId ) {
		String path = com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.spritePathOf( mobId );
		if (path == null) {
			return false;
		}
		icon.texture( path );
		//第一帧（16 宽、高以贴图为准——拾露小鼠那张只有 15 行）
		icon.frame( 0, 0, Math.min( 16, icon.texture.width ), Math.min( 16, icon.texture.height ) );
		return true;
	}

	/** 怪物种子的显示名（未知条目退回 id 本身） */
	private static String mobSeedName( String mobId ) {
		com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.byId( mobId );
		return d == null ? mobId : d.name;
	}

	/** 地形贴图图集（游戏画地板用的是同一张，16×16 一格） */
	private static TextureFilm film() {
		if (tiles == null) tiles = new TextureFilm( Assets.Environment.TILES_FLOWER, (int)TILE, (int)TILE );
		return tiles;
	}

	/** 一格 16px 的地形贴图（这里用的是花之世界那张图集，花园主题一致） */
	private static Image tile( int image ) {
		Image ic = new Image( Assets.Environment.TILES_FLOWER );
		ic.frame( film().get( image ) );
		return ic;
	}

	/**
	 * 长成的植物模型——原版地牢里长在地图上的那株，就是这张图的第 8 行。
	 * 熟了直接画它，不用另画资源，也跟地牢里的观感一致。
	 */
	private static Image plantModel( GardenPlant p ) {
		//黄金草：直接复用黄金莲（NPC 贴图 sprites/lotus.png 的第 0 帧，19×16）
		if (p.plantImage < 0) {
			Image ic = new Image( Assets.Sprites.LOTUS );
			ic.frame( 0, 0, 19, 16 );
			return ic;
		}
		Image ic = new Image( Assets.Environment.TERRAIN_FEATURES );
		ic.frame( p.plantImage * (int)TILE, 7 * (int)TILE, (int)TILE, (int)TILE );
		return ic;
	}

	private static void placeCentered( Image ic, float cx, float cy ) {
		ic.origin.set( ic.width / 2f, ic.height / 2f );
		ic.x = Math.round( cx - ic.width / 2f );
		ic.y = Math.round( cy - ic.height / 2f );
	}

	//注意 Button 那条线（Group→Component）和 ColorBlock/NinePatch 那条线（Visual→Image）
	//在 noosa 里是分开的两支，除了都叫 Gizmo 没有共同父类，所以裸 Visual 只能自己算中心
	private static float centerX( Component c ) { return c.left() + c.width() / 2f; }
	private static float centerY( Component c ) { return c.top() + c.height() / 2f; }

	/** 商人贴图中心（卖种子的飞行动画落点）；按当前帧边长计算，兼容 14px 原版与 24px 亡灵女王 */
	private float merchantX(){ return keeper == null ? shopL + shopW / 2f : keeper.x + merchantFrame / 2f * merchantScale; }
	private float merchantY(){ return keeper == null ? shopT + shopH / 2f : keeper.y + merchantFrame / 2f * merchantScale; }

	/** 当前是否为克苏鲁主界面皮肤（决定花园天空 / 云层 / 草地 / 商人素材） */
	private static boolean cthulhuSkin(){
		return MetaProgress.titleSkin() == TitleSkin.CTHULHU;
	}

	/** 克苏鲁花园孢子：只在草地范围内缓慢上浮的青色微粒，纯装饰、不拦截点击 */
	private static class CthulhuSpores extends Group {
		private final java.util.ArrayList<ColorBlock> dots = new java.util.ArrayList<>();
		private final java.util.ArrayList<Float> speeds = new java.util.ArrayList<>();
		private final java.util.ArrayList<Float> phases = new java.util.ArrayList<>();
		private final java.util.ArrayList<Float> baseAlpha = new java.util.ArrayList<>();
		private final float areaW, top, bottom;

		CthulhuSpores( float w, float h, float skyBottom ){
			super();
			areaW = w;
			top = skyBottom;
			bottom = h;
			int n = Math.max( 10, Math.min( 26, (int)(w * (h - skyBottom) / 24000f) ) );
			for (int i = 0; i < n; i++){
				float size = Random.Float( 1f, 2.4f );
				ColorBlock p = new ColorBlock( size, size,
						0xFF000000 | (Random.Float() < 0.5f ? 0xB6F0D8 : 0x63E8C8) );
				p.x = Random.Float( 0, w );
				p.y = Random.Float( top, bottom );
				float a = Random.Float( 0.18f, 0.45f );
				p.alpha( a );
				baseAlpha.add( a );
				dots.add( p );
				speeds.add( Random.Float( 2f, 7f ) );
				phases.add( Random.Float( 0, 6.283f ) );
				add( p );
			}
		}

		@Override
		public void update(){
			super.update();
			float t = Game.timeTotal;
			for (int i = 0; i < dots.size(); i++){
				ColorBlock p = dots.get( i );
				p.y -= speeds.get( i ) * Game.elapsed;
				p.x += 1.5f * Game.elapsed * (float)Math.sin( t * 0.5f + phases.get( i ) );
				if (p.y < top - 4){
					p.y = bottom + Random.Float( 0, 8 );
					p.x = Random.Float( 0, areaW );
				}
				p.alpha( baseAlpha.get( i ) * (0.55f + 0.45f * (float)Math.sin( t * 1.4f + phases.get( i ) )) );
			}
		}
	}

	/** 这件工具在快捷栏的「家」（开局就摆着它的那格），手持高亮用；获取型工具没有家 */
	private static int homeSlot( GardenData.Tool t ) {
		if (t == GardenData.Tool.SHOVEL) return GardenData.QUICK_SHOVEL;
		if (t == GardenData.Tool.DEW_VIAL) return GardenData.QUICK_DEW;
		return -1;
	}

	/**
	 * 全屏点击拦截层：ColorBlock 不消费点击，弹层下面按钮/地块照样能被点到。
	 * 在弹层里先放一层这个，弹层才是真模态（后加的子项优先级更高，自己人照样能点）。
	 */
	private static Button blocker( float x, float y, float w, float h ) {
		Button b = new Button() {
			@Override
			protected void onClick() {}
		};
		b.setRect( x, y, w, h );
		return b;
	}

	/**
	 * 收掉一个弹层。<b>必须 killAndErase 和 destroy 两件都做</b>。
	 * <p>
	 * {@code killAndErase()} 只关 exists、从父节点摘下来；而弹层里那层全屏 blocker 的
	 * PointerArea 是走全局 {@code PointerEvent} 信号的（不经 Group 树派发），
	 * 它的 {@code isActive()} 看的是 active、<b>不看 exists</b>——只 erase 不 destroy 的话，
	 * 监听永远挂着、还继续把那一整片的点击吃掉，表现就是「弹窗没了但界面点不动」。
	 * 只有 {@code destroy()} 会走到 {@code PointerEvent.removePointerListener}。
	 * <p>
	 * 顺序也不能反：先 erase 再 destroy。反过来的话 destroy 已经清空了 members，
	 * 对象却还留在父节点的树上，下一帧 update/draw 就炸。
	 */
	private static void closeLayer( Group g ) {
		if (g == null) return;
		g.killAndErase();
		g.destroy();
	}

	/**
	 * 原版工具栏底 interfaces/toolbar.png，三段各取一块（参数照抄 vanilla
	 * {@code ui/Toolbar.java:545-551} 的 frame + border，那边也是这么三段拼一条的）：
	 * <p>
	 * 中段 {@code (88,0,18,24)} 只有上 / 下 / 右边框、<b>没有左边框</b>，所以相邻格贴着摆时，
	 * 每格的右边框正好当分格线，拼出来就是原版那条不断开的长栏。左端要带左描边的
	 * {@code (86,0,20,24)}，右端要带收口暗边的 {@code (106,0,19,24)}——少了这两个端块，
	 * 整条栏的左右两边就是敞口的。
	 * <p>
	 * 九宫格参数按贴图实测像素给：上 2 行（亮高光 + 暗边）、下 2 行（亮边 + 暗底）、暗线那一列
	 * 留 1~2px 作固定边框，中间那块渐变填充才拿去拉伸，所以格子拉多大边框都还是 1~2px。
	 */
	private static final int BG_MID = 0, BG_LEFT = 1, BG_RIGHT = 2;

	private static NinePatch toolbarBg( int cap ) {
		switch (cap) {
			case BG_LEFT:  return new NinePatch( Assets.Interfaces.TOOLBAR,  86, 0, 20, 24, 2, 2, 1, 2 );
			case BG_RIGHT: return new NinePatch( Assets.Interfaces.TOOLBAR, 106, 0, 19, 24, 0, 2, 2, 2 );
			default:       return new NinePatch( Assets.Interfaces.TOOLBAR,  88, 0, 18, 24, 0, 2, 1, 2 );
		}
	}

	//******************************** 带框按钮 ********************************

	/**
	 * 全场景统一样式的按钮：半透明底 + 1px 描边，按下时描边和图标一起提亮变黄。
	 * <p>
	 * 图标由调用者 new 好传进来（图集图标用 {@link #itemIcon}，字形图标用 {@link Icons}），
	 * 传 null 就是纯色块按钮。选中态（背包键在背包打开时）用 {@link #setOn}。
	 */
	private class FrameButton extends Button {

		protected final Image icon;
		/** 常态 / 高亮两层主题九宫格（interfaces/garden_ui_chrome.png），按状态切显隐 */
		protected NinePatch patch, patchLit;
		/** 选中态（背包打开时） */
		private boolean on = false;
		private boolean down = false;
		/** 强调键（底栏背包键）：常态也用高亮框 */
		private boolean accent = false;

		FrameButton( Image icon ) {
			super();   //createChildren() 在 super() 里跑，九宫格那时已经建好
			this.icon = icon;
			if (icon != null) add( icon );
		}

		@Override
		protected void createChildren() {
			super.createChildren();   //Button 的 hotArea 必须由父类建，漏了就不响应点击
			patch = GardenChrome.patch( skinId, GardenChrome.Part.BUTTON );
			add( patch );
			patchLit = GardenChrome.patch( skinId, GardenChrome.Part.BUTTON_LIT );
			patchLit.visible = false;
			add( patchLit );
		}

		/** 把它标成强调键（底栏背包键用）；要在 setRect 之后调 */
		void useToolbarBg( int cap ) {
			accent = true;
			layout();
		}

		/** 图标缩放（收到种子时「鼓一下」）。origin 由 layout 里的 placeCentered 设过，所以是绕中心放大 */
		void popIcon( float s ) {
			if (icon != null) icon.scale.set( s );
		}

		@Override
		protected void layout() {
			super.layout();   //Button 在这里给 hotArea 定尺寸，不调就点不动
			patch.size( width(), height() );
			patch.x = x;
			patch.y = y;
			patchLit.size( width(), height() );
			patchLit.x = x;
			patchLit.y = y;
			if (icon != null) placeCentered( icon, x + width() / 2f, y + height() / 2f );
			paint();
		}

		void setOn( boolean value ) {
			if (on == value) return;
			on = value;
			paint();
		}

		@Override
		protected void onPointerDown() {
			super.onPointerDown();
			down = true;
			paint();
		}

		@Override
		protected void onPointerUp() {
			super.onPointerUp();
			down = false;
			paint();
		}

		/** 按下 / 选中 / 强调 → 换高亮框；layout 之前调也安全 */
		private void paint() {
			if (patch == null) return;
			boolean lit = on || down || accent;
			patch.visible = !lit;
			patchLit.visible = lit;
			patchLit.brightness( down ? 1.35f : (on ? 1.15f : 1f) );
			if (icon != null) icon.alpha( 1f );
		}
	}

	//******************************** 农田格子 ********************************

	private class PlotCell extends Button {

		final int index;
		/** 地块贴图：每边 tilesPerSide 格 16px 的「踏过的草地」拼成一块地 */
		Image[] ground;
		/** 地块描边（比地块大 1px，压在地块下面） */
		ColorBlock edge;
		/** 浇过水的压暗层（土地变略黑） */
		ColorBlock wet;
		/** 未开发泥土的压暗层（压成裸土色） */
		ColorBlock mudTint;
		/** 反作弊的红土层（2026-10-29）：整块地压红，看得见「这块地废了」 */
		ColorBlock cheatTint;
		/** 现在地皮画的是草还是土：只在真变了的时候重贴图，别每秒刷一次都动 */
		boolean grassGround;
		ColorBlock barBg, barFg;
		Image icon;
		/** 右上角的浇水层数角标：露水图标 + 正中间的数字 */
		Image dewIcon;
		RenderedTextBlock dewNum;
		/** 长成后画的植物模型（未熟时隐藏，画的是 icon 那颗种子） */
		Image model;
		/** 黄金草的成熟模型（黄金莲，独立贴图，与 model 二选一显示） */
		Image modelLotus;
		/** 怪物种子的成长 / 成熟模型（2026-10-10 观察者怪物箱；画怪物贴图，与其他三个模型互斥） */
		Image modelMob;
		/** 迅捷蓟加速 buff 的微光点（两粒在植物上方闪烁） */
		ColorBlock[] buffSpark;
		/** 植物基准 y（弹跳 / 微光都在它上面做偏移） */
		float modelBaseY, iconBaseY;
		/** 肥料使用时的植物弹跳计时（<0 = 没在弹） */
		private float bounceT = -1f;

		PlotCell( int index ) {
			this.index = index;
			//相邻格交错用备用贴图，免得 30 块地长得一模一样
			//（放在构造函数体里，createChildren 是 super() 里调的，那时 index 还没赋值）
			for (int i = 0; i < ground.length; i++) {
				int tx = i % tilesPerSide, ty = i / tilesPerSide;
				ground[i].frame( film().get( ((index + tx + ty) & 1) == 0 ? T_FURROWED_ALT : T_FURROWED ) );
			}
		}

		@Override
		protected void createChildren() {
			super.createChildren(); //Button 的 hotArea 必须由父类建，漏了就不响应点击
			//白色底 + hardlight 上色：改颜色不重新分配资源
			edge = new ColorBlock( 1, 1, 0xFFFFFFFF );
			add( edge );

			ground = new Image[tilesPerSide * tilesPerSide];
			for (int i = 0; i < ground.length; i++) {
				ground[i] = tile( T_FURROWED );
				add( ground[i] );
			}

			wet = new ColorBlock( 1, 1, SOIL_WET );
			add( wet );

			mudTint = new ColorBlock( 1, 1, SOIL_RAW );
			add( mudTint );

			cheatTint = new ColorBlock( 1, 1, 0xFF2A12 );   //红土：底色留一点红，不盖掉地块纹理
			cheatTint.alpha( 0.62f );
			cheatTint.visible = false;
			add( cheatTint );

			icon = new Image( Assets.Sprites.ITEMS );
			add( icon );
			model = new Image( Assets.Environment.TERRAIN_FEATURES );
			add( model );
			modelLotus = new Image( Assets.Sprites.LOTUS );
			add( modelLotus );
			modelMob = new Image( Assets.Sprites.ITEMS );
			add( modelMob );
			//三个「成熟 / 成长模型」在 Gizmo 里默认 visible=true，这里必须先全部隐藏：
			//refresh() 的空地 / 怪物种子分支不一定每次都会写它们，漏写一次就会残留上一株的贴图
			//（2026-10-11 修：种怪物种子时左侧残留黄金莲）
			model.visible = false;
			modelLotus.visible = false;
			modelMob.visible = false;
			buffSpark = new ColorBlock[2];
			for (int i = 0; i < buffSpark.length; i++) {
				buffSpark[i] = new ColorBlock( 2, 2, 0xFFFFFFFF );
				buffSpark[i].hardlight( 0xFFFCE0 );
				buffSpark[i].visible = false;
				add( buffSpark[i] );
			}
			barBg = new ColorBlock( 1, 2, 0x88000000 );
			add( barBg );
			barFg = new ColorBlock( 1, 2, 0xFFFFFFFF );
			add( barFg );

			//浇水层数角标：最后 add，画在作物和进度条上面
			dewIcon = new Image( Assets.Sprites.ITEMS );
			dewIcon.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.DEWDROP ) );
			dewIcon.scale.set( dewBadgeScale );
			dewIcon.hardlight( 0x9CC4E0 );   //压暗一档，白字才压得住水滴的亮面
			add( dewIcon );
			dewNum = renderTextBlock( 6 );
			dewNum.hardlight( 0xFFFFFF );
			add( dewNum );
		}

		@Override
		protected void layout() {
			super.layout(); //Button 在这里给 hotArea 定尺寸，不调就点不动
			edge.size( width() + 2, height() + 2 );
			edge.x = x - 1;
			edge.y = y - 1;
			for (int i = 0; i < ground.length; i++) {
				float unit=width()/tilesPerSide;
				ground[i].scale.set(unit/TILE);
				ground[i].x=x+(i%tilesPerSide)*unit;
				ground[i].y=y+(i/tilesPerSide)*unit;
			}
			wet.size( width(), height() );
			wet.alpha( 0.38f );
			wet.x = x;
			wet.y = y;
			mudTint.size( width(), height() );
			mudTint.x = x;
			mudTint.y = y;
			cheatTint.size( width(), height() );
			cheatTint.x = x;
			cheatTint.y = y;
			barBg.size( Math.max( 1, width() - 4 ), 2 );
			barBg.x = x + 2;
			barBg.y = bottom() - 4;
			barFg.size( 1, 2 );
			barFg.x = x + 2;
			barFg.y = bottom() - 4;
			//露水角标贴右上角，1px 内缩，不压到地块边框上
			dewIcon.x = align( right() - dewIcon.width * dewBadgeScale - 1 );
			dewIcon.y = align( top() + 1 );
		}

		@Override
		protected void onClick() {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			onPlot( index );
		}

		/**
		 * 长按「生长中」的作物 / 怪物种子：弹一条信息（种子名 + 可能产出 + 当前生长速度加成）。
		 * <p>
		 * 空地 / 熟了都不拦：空地没什么可看；熟了的普通点击就是收获，别让长按把它吃掉。
		 * 返回 true 时 {@link Button#update()} 会顺手把随后的普通点击抑制掉（clickReady = false）。
		 */
		@Override
		protected boolean onLongClick() {
			GardenData.Plot p = GardenData.plot( index );
			if (p == null || !p.planted()) {
				return false;
			}
			if (GardenData.progress( p, System.currentTimeMillis() ) >= 1f) {
				return false;
			}
			openSeedPeek( index );
			return true;
		}

		void refresh( long now ) {
			GardenData.Plot p = GardenData.plot( index );
			boolean empty = (p == null || !p.planted());
			boolean dev = GardenData.developed( index );
			boolean weed = dev && GardenData.weedy( index );

			//未开发的泥土：压成裸土色，格子里什么都不画（点它是「买这块地」）
			mudTint.visible = !dev;

			//长草：整块地皮换成高草，看上去就是荒了一片；不种东西，得先拿铲子铲
			if (weed != grassGround) {
				for (int i = 0; i < ground.length; i++) {
					int tx = i % tilesPerSide, ty = i / tilesPerSide;
					boolean alt = ((index + tx + ty) & 1) == 0;
					ground[i].frame( film().get(
							alt ? (weed ? T_WEED_ALT : T_FURROWED_ALT) : (weed ? T_WEED : T_FURROWED) ) );
				}
				grassGround = weed;
			}

			//浇过水的土地变略黑
			wet.visible = p != null && p.watered();

			//反作弊：整块地压成红色（2026-10-29）
			cheatTint.visible = GardenData.cheat();

			//地块描边 = 「手里这件东西对这块地能干得成事」的提示色；干不成就不亮，免得误导
			//熟没熟：浇不浇得进去、格子亮不亮、画种子还是画成熟模型，都看这一个判断
			//（progress 对 null 地块返回 0，所以空地上 mature 自然是 false）
			float prog = GardenData.progress( p, now );
			boolean mature = prog >= 1f;
			int ec = CELL_EDGE;
			if (held != null && (held.tool == GardenData.Tool.SHOVEL || held.tool == GardenData.Tool.GOLDEN_SHOVEL)) {
				if (weed || !empty) ec = C_SHOVEL;
			} else if (held != null && held.tool == GardenData.Tool.DEW_VIAL) {
				if (!empty && p.waterCount < GardenData.WATER_MAX && !mature) ec = C_WATER;
			} else if (held != null && (held.tool == GardenData.Tool.WATERING_CAN || held.tool == GardenData.Tool.GOLDEN_WATERING_CAN)) {
				//浇水壶：范围内有可浇的作物就亮（熟了的浇不进去，不算可浇）
				if (!empty && p.waterCount < GardenData.WATER_MAX && !mature) ec = C_WATER;
			} else if (held != null && held.item != null) {
				//肥料类道具：对着已种作物才亮
				if (!empty) ec = C_PLANT;
			} else if (held != null && held.plant != null) {
				//泥土没开发、格子上长着草，都种不下去，别亮
				if (dev && empty && !weed) ec = C_PLANT;
			} else if (!empty && GardenData.progress( p, now ) >= 1f) {
				//空手 + 熟了：亮起来告诉你这格可以收
				ec = PICK;
			}
			edge.hardlight( ec );

			if (empty || weed) {
				icon.visible = false;
				model.visible = false;
				modelLotus.visible = false;
				modelMob.visible = false;
				barBg.visible = false;
				barFg.visible = false;
				dewIcon.visible = false;
				dewNum.visible = false;
				return;
			}

			//熟了直接换成植物模型（跟地牢里长的那株同一张贴图），没熟还画种子
			//倍率用 plantScale（跟地块边长挂钩），不是 UI 场合那个 ICON_SCALE——那档太大，会盖满整块地
			//
			//种子图标 icon 与三个模型（model / modelLotus / modelMob）四者互斥，每支都必须把
			//全部四个显式写一遍——绝不能只写其中几个：漏写的那支会保留上一株的 visible / frame / 位置，
			//表现就是「贴图残留」（2026-10-11 修：某行种了怪物种子后，左侧残留一个黄金莲）。
			icon.visible = false;
			model.visible = false;
			modelLotus.visible = false;
			modelMob.visible = false;
			if (mature && p.mobSeed != null) {
				//怪物种子成熟（2026-10-10 观察者怪物箱）：画怪物贴图（可收获）
				drawMobModel( p, 1f );
			} else if (p.mobSeed != null) {
				//怪物种子成长中：怪物贴图半透明渐亮（看得出种的是什么）
				drawMobModel( p, 0.35f + 0.55f * prog );
			} else if (mature) {
				//黄金草：成熟模型单独用黄金莲贴图（plantImage = -1 作标记）
				if (p.plant.plantImage < 0) {
					modelLotus.visible = true;
					modelLotus.frame( 0, 0, 19, 16 );
					modelLotus.scale.set( plantScale );
					placeCentered( modelLotus, x + width() / 2f, y + height() / 2f );
					modelBaseY = modelLotus.y;
				} else {
					model.visible = true;
					model.frame( p.plant.plantImage * (int)TILE, 7 * (int)TILE, (int)TILE, (int)TILE );
					model.scale.set( plantScale );
					placeCentered( model, x + width() / 2f, y + height() / 2f );
					modelBaseY = model.y;
				}
			} else {
				icon.visible = true;
				icon.frame( ItemSpriteSheet.film.get( p.plant.seedSprite ) );
				icon.scale.set( plantScale );
				placeCentered( icon, x + width() / 2f, y + height() / 2f );
				iconBaseY = icon.y;
				//没熟 = 按进度渐亮
				icon.alpha( 0.45f + 0.55f * prog );
			}
			//buff 微光点：摆在植物上方（闪烁在 update 里做）
			for (int i = 0; i < buffSpark.length; i++) {
				buffSpark[i].x = x + width() / 2f + (i == 0 ? -5f : 4f);
				buffSpark[i].y = (mature ? modelBaseY : iconBaseY) - 4f;
			}

			barBg.visible = !mature;
			barFg.visible = true;
			barFg.size( Math.max( 1, (width() - 4) * prog ), 2 );
			//金 = 成熟，蓝 = 已浇水，绿 = 生长中
			barFg.hardlight( mature ? 0xF0D040 : (p.watered() ? C_WATER : 0x8CE04A) );

			//右上角角标：浇水层数（没浇过就不显示）。数字按图标中心摆——字宽随位数变，得先 setText 再摆
			boolean wet = p.waterCount > 0;
			dewIcon.visible = wet;
			dewNum.visible = wet;
			if (wet) {
				dewNum.text( String.valueOf( p.waterCount ) );
				dewNum.setPos( align( dewIcon.x + (dewIcon.width * dewBadgeScale - dewNum.width()) / 2f ),
						align( dewIcon.y + (dewIcon.height * dewBadgeScale - dewNum.height()) / 2f + 1f ) );
			}
		}

		/** 肥料命中时的植物弹跳（y 轴跳一下再还原） */
		void bounce() {
			bounceT = 0f;
		}

		/** 怪物种子模型（2026-10-10 观察者怪物箱）：怪物贴图第一帧 + 透明度；没对应贴图退回占位图集图标 */
		private void drawMobModel( GardenData.Plot p, float alpha ) {
			modelMob.visible = true;
			if (!applyMobIcon( modelMob, p.mobSeed )) {
				modelMob.texture( Assets.Sprites.ITEMS );
				modelMob.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.SOMETHING ) );
			}
			modelMob.alpha( alpha );
			modelMob.scale.set( plantScale );
			placeCentered( modelMob, x + width() / 2f, y + height() / 2f );
			modelBaseY = modelMob.y;
		}

		@Override
		public void update() {
			super.update();

			//弹跳：0.3 秒内植物 y 轴跳一下
			float dy = 0f;
			if (bounceT >= 0f) {
				bounceT += Game.elapsed;
				if (bounceT >= 0.3f) {
					bounceT = -1f;
				} else {
					dy = -3f * (float)Math.sin( bounceT / 0.3f * Math.PI );
				}
			}
			if (model.visible) model.y = modelBaseY + dy;
			if (modelLotus.visible) modelLotus.y = modelBaseY + dy;
			if (icon.visible) icon.y = iconBaseY + dy;

			//迅捷蓟 buff：植物提亮 + 两粒微光闪烁（发光提示）
			boolean buffed = GardenData.buffed( GardenData.plot( index ) );
			if (buffed) {
				float k = 0.5f + 0.5f * (float)Math.sin( System.currentTimeMillis() % 1200L / 1200f * 6.283f );
				model.brightness( 1.12f + 0.25f * k );
				modelLotus.brightness( 1.12f + 0.25f * k );
				icon.brightness( 1.12f + 0.25f * k );
				for (int i = 0; i < buffSpark.length; i++) {
					buffSpark[i].visible = true;
					buffSpark[i].alpha( 0.35f + 0.55f * k );
					buffSpark[i].y = buffSpark[i].y - 0.02f;   //轻微上浮，refresh 会拉回基准
				}
			} else {
				model.brightness( 1f );
				modelLotus.brightness( 1f );
				icon.brightness( 1f );
				for (ColorBlock s : buffSpark) {
					s.visible = false;
				}
			}
		}
	}

	//******************************** 建筑区 ********************************

	/**
	 * 建筑区组件（2026-10-17）：农田下方靠右的 2×2 大方格区域，三种形态共用一个组件。
	 * <ul>
	 * <li>未解锁：整片高草（和背景装饰同一张贴图，观感就是原图那丛草），点哪都问要不要花钱清理；</li>
	 * <li>已解锁未铲碎：草丛之上浮一句「把铲子用起来！」，手持铲子点一下 = 铲一下；</li>
	 * <li>已铲碎：草丛不见，露出 4 个大方格，点格子现阶段只提示后续开放。</li>
	 * </ul>
	 * 4 个点击格与 {@link GardenData#BUILD_SLOTS} 一一对应，后续接建筑页时直接用下标取建筑。
	 */
	private class BuildArea extends Component {

		/** 覆盖整片区域的草丛贴图（未铲碎时显示） */
		private Image[] grass;
		/** 草丛是「整片区域除下来格子数」铺的，不是整数格，所以每格缩放一点贴死 */
		private float grassScale;
		private int grassNx, grassNy;
		/** 每个大格子的地皮贴图（已铲碎时显示）；下标 = 建筑槽号。注意：不用字段初始化器，
		 *  createChildren 是在 super() 里调的，那时字段初始化器还没跑，必须在这里现分配 */
		private Image[][] floors;
		/** 每个大格子的浅描边 */
		private ColorBlock[] edges;
		/** 每个大格子的点击格；三种状态都靠它接点击 */
		private Button[] hits;
		/** 「把铲子用起来！」提示；已解锁未铲碎时显示 */
		private RenderedTextBlock prompt;
		/** 每个方格的建筑模型（露水塔 / 金矿场，按类型换贴图、按等级 L1~L5 切帧）；空槽/未铲碎不画 */
		private Image[] models;
		/** 金矿场产出进度条（底 + 填充）；下标 = 建筑槽号 */
		private ColorBlock[] barBg, barFill;
		/** 派遣怪状态点（金矿场每槽最多 {@link #DOT_MAX} 只）：工作中亮色 / 休息中灰色；下标 = 槽号 × DOT_MAX + 槽内序 */
		private ColorBlock[] workerDots;
		/** 派遣怪槽位数上限（= {@link GardenData#GOLD_MINE_SLOTS} 的最大值 3） */
		private static final int DOT_MAX = 3;
		private static final int DOT_SIZE = 3;
		/** 产出进度条高度 */
		private static final float BAR_H = 4f;
		/** 状态点颜色：工作中（亮）/ 休息中（灰） */
		private static final int DOT_WORKING = 0xFFE24A, DOT_RESTING = 0x808080;

		@Override
		protected void createChildren() {
			super.createChildren();

			floors = new Image[GardenData.BUILD_SLOTS][];
			edges = new ColorBlock[GardenData.BUILD_SLOTS];
			hits = new Button[GardenData.BUILD_SLOTS];

			// 草丛：整片区域铺高草。铺满整块矩形（含中间的 GAP），看上去就是原图那丛没开发的草
			grassNx = Math.max( 1, Math.round( buildW / TILE ) );
			grassNy = Math.max( 1, Math.round( buildH / TILE ) );
			grassScale = buildW / (grassNx * TILE);
			grass = new Image[grassNx * grassNy];
			for (int r = 0; r < grassNy; r++) {
				for (int c = 0; c < grassNx; c++) {
					Image g = tile( ((r + c) & 1) == 0 ? T_WEED : T_WEED_ALT );
					g.scale.set( grassScale );
					grass[r * grassNx + c] = g;
					add( g );
				}
			}

			// 4 个大方格：先铺描边（比地皮大 1px，压在地皮下当边框），再铺地皮
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				ColorBlock edge = new ColorBlock( 1, 1, 0xFFFFFFFF );
				edge.hardlight( CELL_EDGE );
				edges[i] = edge;
				add( edge );
			}
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				int per = Math.max( 1, buildCell / (int)TILE );
				Image[] fl = new Image[per * per];
				for (int r = 0; r < per; r++) {
					for (int c = 0; c < per; c++) {
						Image t = tile( ((r + c) & 1) == 0 ? T_FURROWED_ALT : T_FURROWED );
						fl[r * per + c] = t;
						add( t );
					}
				}
				floors[i] = fl;
			}

			// 建筑模型 / 进度条 / 状态点：画在地皮之上、点击格之下（点击格后加 = 后派发 = 先吃点击）
			models = new Image[GardenData.BUILD_SLOTS];
			barBg = new ColorBlock[GardenData.BUILD_SLOTS];
			barFill = new ColorBlock[GardenData.BUILD_SLOTS];
			workerDots = new ColorBlock[GardenData.BUILD_SLOTS * DOT_MAX];
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				// 建筑模型：默认藏起来，refresh 里按类型/等级显形
				Image m = new Image( Assets.Sprites.GARDEN_BUILD_DEW_TOWER );
				m.visible = false;
				models[i] = m;
				add( m );

				ColorBlock bg = new ColorBlock( 1, 1, 0xFF3A2A18 );
				barBg[i] = bg;
				add( bg );
				ColorBlock fl = new ColorBlock( 1, 1, 0xFFE0B040 );
				barFill[i] = fl;
				add( fl );
			}
			for (int i = 0; i < workerDots.length; i++) {
				ColorBlock d = new ColorBlock( DOT_SIZE, DOT_SIZE, DOT_WORKING );
				workerDots[i] = d;
				add( d );
			}

			// 4 个点击格（Button）。三种形态都靠它们接点击，行为在 onBuildCellClick 里按状态分派
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				final int slot = i;
				hits[i] = new Button() {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						onBuildCellClick( slot );
					}
				};
				add( hits[i] );
			}

			// 提示文字（挂在草丛之上，靠 layout 摆到区域上方）
			prompt = renderTextBlock( 7 );
			prompt.hardlight( 0xFFFFFF );
			prompt.text(gardenUi("shovel"));
			add( prompt );
		}

		@Override
		protected void layout() {
			super.layout();

			// 草丛：以组件左上角为原点铺满整片区域
			for (int r = 0; r < grassNy; r++) {
				for (int c = 0; c < grassNx; c++) {
					Image g = grass[r * grassNx + c];
					g.x = x + c * TILE * grassScale;
					g.y = y + r * TILE * grassScale;
				}
			}

			// 4 个方格：左上→右下编号（和 buildCellLeft/Top 一致）
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				float cx = x + (i % 2) * (buildCell + GAP);
				float cy = y + (i / 2) * (buildCell + GAP);
				int per = Math.max( 1, buildCell / (int)TILE );
				Image[] fl = floors[i];
				for (int k = 0; k < fl.length; k++) {
					float pitch=buildCell/(float)per;
					fl[k].scale.set(pitch/TILE);
					fl[k].x=cx+(k%per)*pitch;
					fl[k].y=cy+(k/per)*pitch;
				}
				ColorBlock edge = edges[i];
				edge.size( buildCell + 2, buildCell + 2 );
				edge.x = cx - 1;
				edge.y = cy - 1;
				hits[i].setRect( cx, cy, buildCell, buildCell );
			}

			// 建筑模型 / 进度条 / 状态点：都按方格位置摆，具体可见性由 refresh 定
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				float cx = x + (i % 2) * (buildCell + GAP);
				float cy = y + (i / 2) * (buildCell + GAP);
				// 模型源图 32x32，按格子整倍缩放后左上角贴齐方格 → 底边落在方格下沿（对齐地格）
				Image m = models[i];
				m.scale.set( buildCell / 32f );
				m.x = cx;
				m.y = cy;
				float barW = Math.max( 4f, buildCell - 8f );
				float barX = align( cx + (buildCell - barW) / 2f );
				float barY = align( cy + buildCell - BAR_H - 4f );
				barBg[i].size( barW, BAR_H );
				barBg[i].x = barX;
				barBg[i].y = barY;
				barFill[i].size( 1, BAR_H );
				barFill[i].x = barX;
				barFill[i].y = barY;
				for (int k = 0; k < DOT_MAX; k++) {
					ColorBlock d = workerDots[i * DOT_MAX + k];
					d.x = align( cx + buildCell - 4f - (DOT_MAX - k) * (DOT_SIZE + 2f) );
					d.y = align( cy + 3f );
				}
			}

			CampPalette.center(prompt,x+buildW/2,y+buildH/2,buildW-2,10);
		}

		/** 按数据层状态切换三形态（每次状态变化后由 {@link #refreshAll()} 调） */
		void refresh() {
			boolean showFloors = GardenData.buildUnlocked() && GardenData.buildBroken();
			for (Image g : grass) g.visible = !showFloors;
			for (int i = 0; i < floors.length; i++) {
				for (Image t : floors[i]) t.visible = showFloors;
				edges[i].visible = showFloors;
			}
			// 点击格三种状态都留着（不靠 visible 关，否则某一状态会点不动）
			for (Button b : hits) b.visible = true;
			prompt.visible = GardenData.buildUnlocked() && !GardenData.buildBroken();

			// ---- 建筑外观（B4）：模型 / 金矿场产出进度条 / 派遣怪状态点 ----
			long now = System.currentTimeMillis();
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
				int type = GardenData.buildingType( i );
				boolean show = showFloors && type != GardenData.BUILD_EMPTY;
				GardenData.Building b = GardenData.building( i );

				// 建筑模型：已建筑才有；按类型换贴图、按等级 L1~L5 切帧
				Image m = models[i];
				m.visible = show;
				if (show) {
					int lv = Math.max( 1, Math.min( GardenData.BUILD_MAX_LEVEL, GardenData.buildingLevel( i ) ) );
					//仓库素材分辨率更高，按 64px/帧画；其余建筑仍是 32px/帧
					int frameSize = type == GardenData.BUILD_WAREHOUSE ? 64 : 32;
					m.texture( type == GardenData.BUILD_DEW_TOWER
							? Assets.Sprites.GARDEN_BUILD_DEW_TOWER
							: type == GardenData.BUILD_MOUND
									? Assets.Sprites.GARDEN_BUILD_MOUND
									: type == GardenData.BUILD_WAREHOUSE
											? Assets.Sprites.GARDEN_BUILD_WAREHOUSE
											: Assets.Sprites.GARDEN_BUILD_GOLD_MINE );
					m.scale.set( buildCell / (float)frameSize );
					m.frame( (lv - 1) * frameSize, 0, frameSize, frameSize );
					//金矿场（2026-11-14 升级套件强化形态）：金色染色占位（专属模型待美术审核后再替换）
					if (b != null && b.isGoldMine() && b.golden) {
						m.tint( 0xFFD24A, 0.35f );
					} else {
						m.tint( 0xFFFFFF, 0f );
					}
				}

				// 金矿场：产出进度条 + 派遣怪状态点（空槽 / 露水塔都不画）
				boolean mine = show && b != null && b.isGoldMine();
				barBg[i].visible = mine;
				barFill[i].visible = mine;
				if (mine) {
					int cap = Math.max( 1, GardenData.mineStoreCap( b.level ) );
					float ratio = Math.min( 1f, b.stored / (float)cap );
					float full = Math.max( 4f, buildCell - 8f );
					barFill[i].size( Math.max( 1f, full * ratio ), BAR_H );
					barFill[i].x = barBg[i].x;
					barFill[i].y = barBg[i].y;
				}
				for (int k = 0; k < DOT_MAX; k++) {
					ColorBlock d = workerDots[i * DOT_MAX + k];
					GardenData.Worker w = mine ? GardenData.workerAt( i, k ) : null;
					d.visible = w != null;
					if (w != null) {
						// 工作中 = 亮色，休息中 = 灰色块（修好/休息完自动开新一轮，下次刷新就翻回来）
						d.hardlight( w.working( now ) ? DOT_WORKING : DOT_RESTING );
					}
				}
			}
		}
	}

	//******************************** 建筑页弹窗（B4，2026-10-17）********************************

	/** Absolute dialog controls live in a local camera. Its measured height is
	 * independent from the clipped view; the screen blocker stays outside it. */
	private Component sheetBody(Group owner, float width, float height){
		float h=Math.min(sheetHeight(),height);
		float sx=sheetX(width), sy=sheetY(h);
		ColorBlock card=CampPalette.block(owner,sx,sy,width,h,PANEL);
		rim(owner,card);
		Component rows=new Component(){
			@Override public synchronized com.watabou.noosa.Gizmo add(com.watabou.noosa.Gizmo child){
				if(child instanceof Button) ((Button)child).allowScrollDrag();
				return super.add(child);
			}
		};
		rows.setSize(width,height);
		ScrollPane pane=new CampPalette.Shelf(rows);
		pane.camera=GardenScene.this.camera();
		pane.setRect(sx,sy,width,h);
		owner.add(pane);
		return rows;
	}

	/**
	 * 弹层里用的滚动面板：弹层在 add 到场景之前就 setRect，父链是断的 →
	 * {@link ScrollPane} 构造体里那句 {@code camera()} 会返回 null（详见 {@code ShopScroll} 的注释），
	 * 所以手动把场景相机挂上。
	 */
	private class DialogScroll extends CampPalette.Shelf {

		DialogScroll( Component content ) {
			super( content );
			camera = GardenScene.this.camera();
		}
	}

	/**
	 * 「建造」选择窗：未建筑方格点击后弹出，条目<b>每排 2 个</b>（露水塔 / 金矿场）。
	 * <p>
	 * 选中后先扣营地金币（{@link #doBuild}），扣得动才让数据层建——扣钱失败只提示余额不足。
	 */
	private class BuildPicker extends Group {

		private static final float PW = 200f, BTN_H = 20f;

		BuildPicker( final int slot ) {
			super();

			// 全屏拦截 + 压暗：弹窗期间别让下面的方格再收点击
			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			final float pw = sheetWidth( PW );

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text(gardenUi("construct"));

			RenderedTextBlock hint = renderTextBlock( 7 );
			hint.hardlight( 0xBBBBBB );
			hint.text(gardenUi("construct_hint"),(int)pw-16);

			// 两排建造条目（排 1：露水塔/金矿场，排 2：土堆）+ 关闭
			float ph = 8 + title.height() + 3 + hint.height() + 8 + (BTN_H + 3) + (BTN_H + 3) + BTN_H + 8;
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			sheet.add( title );
			y += title.height() + 3;
			hint.setPos( align( px + (pw - hint.width()) / 2f ), y );
			sheet.add( hint );
			y += hint.height() + 8;

			// 每排 2 个：排 1 = 露水塔 / 金矿场，排 2 = 土堆（左半格）
			float half = (pw - 16 - GAP) / 2f;
			sheet.add( option( GardenData.BUILD_DEW_TOWER, slot, px + 8, y, half ) );
			sheet.add( option( GardenData.BUILD_GOLD_MINE, slot, px + 8 + half + GAP, y, half ) );
			y += BTN_H + 3;
			sheet.add( option( GardenData.BUILD_MOUND, slot, px + 8, y, half ) );
			sheet.add( option( GardenData.BUILD_WAREHOUSE, slot, px + 8 + half + GAP, y, half ) );
			y += BTN_H + 3;

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("close"), 7 ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeBuildDialog();
				}
			};
			close.setSize( (int)(pw - 16), (int)BTN_H );
			close.setPos( align( px + 8 ), align( y ) );
			sheet.add( close );
		}

		/** 一个建造条目（价格写在按钮上） */
		private StyledButton option( final int type, final int slot, float bx, float by, float bw ) {
			String label=gardenUi("price",buildingName(type),GardenData.buildCost(type));
			StyledButton b = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, label, 7 ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					doBuild( slot, type );
				}
			};
			b.setSize( (int)bw, (int)BTN_H );
			b.setPos( align( bx ), align( by ) );
			return b;
		}
	}

	/**
	 * 已建筑方格的管理窗：通用（名称 + 等级 / 升级 / 拆除 / 关闭），
	 * 露水塔额外显示当前露水上限加成与「当前露水 / 上限」，
	 * 金矿场额外显示「存储 / 上限」与产出进度条 + <b>派遣怪格</b>（2026-10-18 优化：
	 * 每格是「动画怪物图标 + 名称·品质 + 工作中/休息中 + 疲劳条」），
	 * 土堆额外显示今日产出进度、挖掘规则与额外掉落概率（2026-11-03），
	 * 收获与其余按钮一律排在<b>最下方</b>。
	 * <p>
	 * 动作会改状态（升级 / 拆 / 派怪 / 收获），每次统一重开一遍窗口显示最新数据；
	 * 扣钱一律「先扣成功，再让数据层动」。
	 */
	private class BuildManage extends Group {

		private static final float PW = 220f, BTN_H = 18f;
		/** 派遣怪格：每帧刷新疲劳条 / 状态文字（由本窗的 update 驱动） */
		private final ArrayList<MinerCell> minerCells = new ArrayList<>();

		BuildManage( final int slot ) {
			super();

			GardenData.Building b = GardenData.building( slot );
			if (b == null || !b.built()) {
				// 数据层没建筑（理论上点不到这里）：别画半个窗口
				return;
			}

			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			final float pw = sheetWidth( PW );
			int level = GardenData.buildingLevel( slot );

			// ---- 标题 + 各建筑自己的数值行 ----
			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text( buildingLabel( b ) );

			ArrayList<String> lines = new ArrayList<>();
			lines.add(gardenUi("level",level,GardenData.BUILD_MAX_LEVEL));
			if (b.isDewTower()) {
				lines.add(gardenUi("dew_bonus",GardenData.dewTowerBonus()));
				lines.add(gardenUi("dew",GardenData.dew(),GardenData.dewMax()));
			} else if (b.isGoldMine()) {
				lines.add(gardenUi("stored",b.stored,GardenData.mineStoreCap(level)));
				//2026-11-14 金矿场（升级套件强化形态）能力说明
				if (b.golden) {
					lines.add(gardenUi("automatic"));
				}
			} else if (b.isMound()) {
				lines.add(gardenUi("today",GardenData.moundGoldToday(b),GardenData.moundDailyCap(level)));
				lines.add(gardenUi("dig",GardenData.MOUND_CLICK_GOLD,GardenData.MOUND_CLICK_GOLD_GOLDEN));
				lines.add(gardenUi("per",GardenData.MOUND_ROLL_STEP));
				lines.add(gardenUi("seed_drop",chancePct(GardenData.moundSeedChance(level))));
				lines.add(gardenUi("item_drop",chancePct(GardenData.moundItemChance(level))));
			} else if (b.isWarehouse()) {
				lines.add(gardenUi("extra",GardenData.WAREHOUSE_BAG_BONUS[
						Math.max(1,Math.min(GardenData.BUILD_MAX_LEVEL,level))-1]));
				lines.add(gardenUi("slots",GardenData.bagCapacity()));
			}

			RenderedTextBlock[] info = new RenderedTextBlock[lines.size()];
			float infoH = 0f;
			for (int i = 0; i < info.length; i++) {
				RenderedTextBlock t = renderTextBlock( 7 );
				t.hardlight( 0xDDDDDD );
				t.text( lines.get( i ),(int)pw-16 );
				info[i] = t;
				infoH += t.height() + 1;
			}

			boolean mine = b.isGoldMine();
			int slots = mine ? GardenData.mineSlots( level ) : 0;
			float barH = mine ? 6f : 0f;
			// 派遣怪格：按槽数平分窗宽（1~3 格），整行居中
			int cellW = mine ? Math.max( 24, (int)((pw - 16 - (slots - 1) * MINER_GAP) / slots) ) : 0;
			// 按钮行：升级 / 拆除 / 关闭；金矿场加一行「收获」，普通矿场再加一行「升级套件强化」（2026-11-14）
			int rows = 3 + (mine ? (b.golden ? 1 : 2) : 0);
			float ph = 8 + title.height() + 3 + infoH
					+ (mine ? barH + 6 + MINER_H + 6 : 0)
					+ rows * (BTN_H + 3) - 3 + 8;
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			sheet.add( title );
			y += title.height() + 3;
			for (RenderedTextBlock t : info) {
				t.setPos( align( px + (pw - t.width()) / 2f ), y );
				sheet.add( t );
				y += t.height() + 1;
			}

			if (mine) {
				// 产出进度条：底 + 按 stored/cap 比例的填充
				float barW = pw - 16;
				ColorBlock bg = new ColorBlock( barW, barH, 0xFF3A2A18 );
				bg.x = align( px + 8 );
				bg.y = align( y );
				sheet.add( bg );
				int cap = Math.max( 1, GardenData.mineStoreCap( level ) );
				float ratio = Math.min( 1f, b.stored / (float)cap );
				ColorBlock fl = new ColorBlock( Math.max( 1f, barW * ratio ), barH, 0xFFE0B040 );
				fl.x = bg.x;
				fl.y = bg.y;
				sheet.add( fl );
				y += barH + 6;

				// 派遣怪格（2026-10-18 优化）：横排 1~3 格，每格 = 动画怪物图标 + 名称·品质 +
				// 工作中/休息中（带剩余时间）+ 疲劳条。点格子的行为与原来的「槽N」按钮完全一致：
				// 空闲 → 派怪窗；休息中 → 换怪窗；工作中 → 只提示（不静默顶掉）。
				float rowW = slots * cellW + (slots - 1) * MINER_GAP;
				float cx = px + (pw - rowW) / 2f;
				for (int i = 0; i < slots; i++) {
					MinerCell mc = new MinerCell( slot, i );
					mc.setRect( align( cx ), align( y ), cellW, MINER_H );
					sheet.add( mc );
					minerCells.add( mc );
					cx += cellW + MINER_GAP;
				}
				y += MINER_H + 6;

				// 点击收获：数据层先结清并把 stored 清零，金币由 CoinFly 逐枚入账
				StyledButton harvest = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("collect",b.stored), 7 ) {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						doCollectMine( slot );
					}
				};
				harvest.setSize( (int)(pw - 16), (int)BTN_H );
				harvest.setPos( align( px + 8 ), align( y ) );
				sheet.add( harvest );
				y += BTN_H + 3;

				// 升级套件强化（2026-11-14）：消耗花园背包 1 个升级套件 → 金矿场
				//（保留等级/存金/在岗怪；此后休息怪自动卸下、空槽按品级自动补怪）
				if (!b.golden) {
					StyledButton goldenBtn = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("enhance"), 7 ) {
						@Override
						protected void onClick() {
							Sample.INSTANCE.play( Assets.Sounds.CLICK );
							doGoldenUpgradeMine( slot );
						}
					};
					goldenBtn.setSize( (int)(pw - 16), (int)BTN_H );
					goldenBtn.setPos( align( px + 8 ), align( y ) );
					sheet.add( goldenBtn );
					y += BTN_H + 3;
				}
			}

			// 升级：满级禁用（enable 会连点击一起关掉）；扣钱成功才升
			int up = GardenData.upgradeCost( b );
			StyledButton upgrade = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					up<0 ? gardenUi("max") : gardenUi("upgrade",up),7){
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					doUpgradeBuilding( slot );
				}
			};
			upgrade.enable( up >= 0 );
			upgrade.setSize( (int)(pw - 16), (int)BTN_H );
			upgrade.setPos( align( px + 8 ), align( y ) );
			sheet.add( upgrade );
			y += BTN_H + 3;

			// 拆除：先收窗再确认（confirm 是另一层，收掉这层免得叠着）；确认后连金币与派遣怪一并清掉
			StyledButton demolish = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("remove"), 7 ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeBuildDialog();
					confirm(gardenUi("warning"),new Runnable(){
						@Override
						public void run() {
							if (!GardenData.demolishBuilding( slot )) return;
							MetaProgress.saveGlobal( true );
							refreshAll();
							tip( "已拆除" );
						}
					} );
				}
			};
			demolish.setSize( (int)(pw - 16), (int)BTN_H );
			demolish.setPos( align( px + 8 ), align( y ) );
			sheet.add( demolish );
			y += BTN_H + 3;

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("close"), 7 ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeBuildDialog();
				}
			};
			close.setSize( (int)(pw - 16), (int)BTN_H );
			close.setPos( align( px + 8 ), align( y ) );
			sheet.add( close );
		}

		@Override
		public void update() {
			super.update();
			// 疲劳条与剩余时间每帧跟着走：窗口开着也看得见它在涨 / 退（数据没变就只是重算两个色块）
			for (MinerCell mc : minerCells) {
				mc.tick();
			}
		}
	}

	/**
	 * 金矿场派遣怪格（2026-10-18）：一个槽位 = 图标 + 名称·品质 + 状态 + 疲劳条。
	 * <ul>
	 *   <li><b>图标</b>：该怪 idle 逐帧动画（{@link MineMobAnim}，贴图与帧序取自各 Sprite 类）；
	 *       没有动画数据就回落成「怪物贴图首帧」静态图，绝不崩。</li>
	 *   <li><b>疲劳条</b>：口径 A —— 工作中「已工作/本轮工时」从 0 涨到 100%（绿→黄→红，满即该休息），
	 *       休息中「剩余休息比例」从 100% 退回 0（青蓝）；数据源见
	 *       {@link GardenData#fatigue(GardenData.Worker, long)}。</li>
	 *   <li><b>点击</b>：空闲 → 派怪窗；休息中 → 换怪窗；工作中 → 只提示（与原「槽N」按钮一致）。</li>
	 * </ul>
	 * 子件在 {@code createChildren()} 里一次建全（那是 {@code super()} 里调的，那时 slot/idx 还没赋值，
	 * 所以「画什么」一律留到构造函数体里做，见 {@link PlotCell} 的同款注意）。
	 */
	private class MinerCell extends Button {

		private final int slot, idx;

		private ColorBlock cellBg;
		/** 无动画数据时的静态首帧图标（复用 items.png 那张 Image，靠 frame 换图） */
		private Image icon;
		/** 有动画数据时的 idle 剪辑（构造函数体里后加 = 只压在地皮底色上，不挡文字与疲劳条） */
		private MovieClip anim;
		private RenderedTextBlock plus, name, status;
		private ColorBlock barBg, barFill;

		/** 状态文字节流：0.5 秒一刷（每帧重排文本太浪费），只在内容真的变了才 setText */
		private static final float TEXT_EVERY = 0.5f;
		private float textAccum = 0f;
		private String lastStatus = null;

		MinerCell( int slot, int idx ) {
			super();
			this.slot = slot;
			this.idx = idx;

			GardenData.Worker w = GardenData.workerAt( slot, idx );
			if (w != null) {
				anim = MineMobAnim.idleClip( w.cls );
				if (anim != null) {
					anim.scale.set( MineMobAnim.iconScale( w.cls, MINER_ICON ) );
					add( anim );
				} else {
					// 没有 idle 数据：静态首帧（applyMobIcon 会按简名取怪物贴图；取不到就占位图集图标）
					icon.visible = true;
					if (!applyMobIcon( icon, w.cls )) {
						icon.texture( Assets.Sprites.ITEMS );
						icon.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.SOMETHING ) );
					}
					icon.scale.set( MINER_ICON / 16f );
				}
				int ti = Math.max( 0, Math.min( SpectatorTier.values().length - 1, w.tier ) );
				name.hardlight( SpectatorTier.values()[ti].color );
				name.text( mobSeedName( w.cls ) + "·" + SpectatorTier.values()[ti].label );
				status.visible = true;
				barBg.visible = true;
				barFill.visible = true;
			} else {
				// 空槽：大大的「＋」+ 一行说明（点它是派遣）
				plus.visible = true;
				name.hardlight( 0xBBBBBB );
				name.text(gardenUi("idle"));
			}
			layout();
		}

		@Override
		protected void createChildren() {
			super.createChildren();   //Button 的 hotArea 必须由父类建，漏了就不响应点击

			cellBg = new ColorBlock( 1, 1, 0x55201810 );
			add( cellBg );

			icon = new Image( Assets.Sprites.ITEMS );
			icon.visible = false;
			add( icon );

			plus = renderTextBlock( 12 );
			plus.hardlight( 0x88DD66 );
			plus.text( "+" );
			plus.visible = false;
			add( plus );

			name = renderTextBlock( 6 );
			add( name );

			status = renderTextBlock( 6 );
			status.hardlight( 0xCCCCCC );
			status.visible = false;
			add( status );

			barBg = new ColorBlock( 1, 1, 0xFF3A2A18 );
			barBg.visible = false;
			add( barBg );
			barFill = new ColorBlock( 1, 1, MINER_BAR_LOW );
			barFill.visible = false;
			add( barFill );
		}

		@Override
		protected void layout() {
			super.layout();

			cellBg.size( width(), height() );
			cellBg.x = x;
			cellBg.y = y;

			float cx = x + width() / 2f;
			// 图标带：格顶往下 2px，占 MINER_ICON 见方（缩放绕左上角，所以要手算居中）
			if (anim != null) {
				float w = anim.width * anim.scale.x, h = anim.height * anim.scale.y;
				anim.x = align( cx - w / 2f );
				anim.y = align( y + 2f + (MINER_ICON - h) / 2f );
			} else if (icon.visible) {
				float w = icon.width * icon.scale.x, h = icon.height * icon.scale.y;
				icon.x = align( cx - w / 2f );
				icon.y = align( y + 2f + (MINER_ICON - h) / 2f );
			}
			if (plus.visible) {
				plus.setPos( align( cx - plus.width() / 2f ), align( y + 6f ) );
			}
			CampPalette.fit(name,width()-3,11);
			float nameY = y + 2f + MINER_ICON + 2f;
			name.setPos( align( cx - name.width() / 2f ), align( nameY ) );
			if (status.visible) {
				CampPalette.fit(status,width()-3,13);
				status.setPos( align( cx - status.width() / 2f ), align( nameY + name.height() + 1f ) );
			}

			float barW = Math.max( 8f, width() - 8f );
			barBg.size( barW, MINER_BAR_H );
			barBg.x = align( x + 4f );
			barBg.y = align( bottom() - 3f - MINER_BAR_H );
			barFill.y = barBg.y;
			barFill.x = barBg.x;
			if (barFill.width() > barW) {
				barFill.size( barW, MINER_BAR_H );
			}
		}

		/** 每帧调用（由 {@link BuildManage#update()} 驱动）：刷新疲劳条 + 状态文字 */
		void tick() {
			GardenData.Worker w = GardenData.workerAt( slot, idx );
			if (w == null) {
				return;
			}
			long now = System.currentTimeMillis();

			float fat = GardenData.fatigue( w, now );
			float barW = Math.max( 8f, width() - 8f );
			barFill.size( Math.max( 1f, barW * fat ), MINER_BAR_H );
			barFill.hardlight( w.working( now ) ? fatigueShade( fat ) : MINER_BAR_REST );

			textAccum += Game.elapsed;
			if (textAccum < TEXT_EVERY) {
				return;
			}
			textAccum = 0f;
			String s=gardenUi(w.working(now)?"work":"rest",shortDuration(GardenData.phaseRemainingMs(w,now)));
			if (!s.equals( lastStatus )) {
				lastStatus = s;
				status.text( s );
				CampPalette.fit(status,width()-3,13);
				status.setPos( align( x + width() / 2f - status.width() / 2f ),
						align( y + 2f + MINER_ICON + 2f + name.height() + 1f ) );
			}
		}

		@Override
		protected void onClick() {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			GardenData.Worker cur = GardenData.workerAt( slot, idx );
			if (cur != null && cur.working( System.currentTimeMillis() )) {
				tip( "这只正在工作，休息中才能换怪" );
				return;
			}
			openDispatchPicker( slot, idx );
		}
	}

	/** 疲劳条颜色：0→0.5 绿转黄、0.5→1 黄转红（越累越红） */
	private static int fatigueShade( float f ){
		return f < 0.5f
				? lerpTint( MINER_BAR_LOW, MINER_BAR_MID, f / 0.5f )
				: lerpTint( MINER_BAR_MID, MINER_BAR_HIGH, (f - 0.5f) / 0.5f );
	}

	/** 两色线性混合（只取 0xRRGGBB；hardlight 不吃 alpha） */
	private static int lerpTint( int a, int b, float t ){
		t = Math.max( 0f, Math.min( 1f, t ) );
		int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
		int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
		int r = (int)(ar + (br - ar) * t), g = (int)(ag + (bg - ag) * t), bl = (int)(ab + (bb - ab) * t);
		return (r << 16) | (g << 8) | bl;
	}

	/** 剩余时间短文案：>=1 小时写 "3h12m"，否则 "45m"（格子窄，用紧凑写法） */
	private static String shortDuration( long ms ){
		long m = Math.max( 0L, ms ) / 60000L;
		if (m >= 60){
			return (m / 60) + "h" + (m % 60) + "m";
		}
		return m + "m";
	}

	/**
	 * 派遣怪窗：列出<b>已解锁</b>的观察者怪（未解锁不显示，和配装界面一个口径），
	 * <b>每排 2 个</b>；标签带上 {@link SpectatorTier#label} 并用 {@link SpectatorTier#color} 着色。
	 * 选中即派进矿场的指定槽位（覆盖原怪），派完回管理窗。
	 * <p>
	 * <b>全局同怪唯一</b>（2026-10-18）：同一种怪已经在任何一座金矿场上工了，这里就把那条
	 * 压灰并标「已满1/1」，点了只提示、不派遣（判定排除「正在被替换的那一格」，见
	 * {@link GardenData#monsterDispatched(String, int, int)}）。
	 */
	private class DispatchPicker extends Group {
		private final int buildingSlot;
		private static final float PW = 220f, BTN_H = 18f, CELL_H = 22f;

		DispatchPicker( final int slot, final int idx ) {
			super();

			buildingSlot=slot;
			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			final float pw = sheetWidth( PW );

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text(gardenUi("assign",idx+1));

			// 规则提示：同怪全局唯一，玩家点灰条目时要能立刻明白为什么点不动
			RenderedTextBlock ruleHint = renderTextBlock( 6 );
			ruleHint.hardlight( 0xBBBBBB );
			ruleHint.text(gardenUi("unique"),(int)pw-14);

			// 目录 → 只留已解锁的（列表本身只读，这里不改目录）
			final ArrayList<SpectatorMonsterItem> list = new ArrayList<>();
			for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
				if (it != null && it.mob != null && SpectatorUnlock.isUnlocked( it.mob )) {
					list.add( it );
				}
			}

			float gridW = pw - 16;
			float cellW = Math.max( 24f, (gridW - GAP) / 2f );
			int gridRows = (list.size() + 1) / 2;
			float contentH = Math.max( 34f, gridRows * (CELL_H + 3) - 3 );
			// 列表最长只露到「面板放得下」那么高，多出来的部分滚动看
			float viewH = Math.min( contentH, Math.max( 36f,
					sheetHeight() - 8 - title.height() - 3 - ruleHint.height() - 4 - 6 - BTN_H - 16 ) );

			float ph = 8 + title.height() + 3 + ruleHint.height() + 4 + viewH + 6 + BTN_H + 8;
			float px = sheetX(pw);
			float py = sheetY(ph);

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			add( title );
			y += title.height() + 3;
			ruleHint.setPos( align( px + (pw - ruleHint.width()) / 2f ), y );
			add( ruleHint );
			y += ruleHint.height() + 4;
			final float gridY = y;

			// 顺序照 ShopDialog：滚动面板先建、格子后塞（否则指针被面板的 controller 抢在头里吃掉）
			Component grid = new Component();
			grid.setSize( gridW, contentH );
			DialogScroll scroll = new DialogScroll( grid );
			scroll.setRect( align( px + 8 ), align( gridY ), gridW, viewH );
			add( scroll );
			for (int i = 0; i < list.size(); i++) {
				final SpectatorMonsterItem it = list.get( i );
				// 全局同怪唯一（2026-10-18）：这只（排除正在被替换的那一格）已经在任何金矿场上工了 →
				// 标签压灰 + 角标「已满1/1」，点了只给提示、不派遣。
				final boolean capped = it.mob != null
						&& GardenData.monsterDispatched( it.mob.getSimpleName(), slot, idx );
				String label=it.name()+" "+it.tier.label+(capped?" "+gardenUi("full"):"");
				StyledButton sb = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, label, 7 ) {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						if (capped) {
							tip( "同一种怪物全矿场最多派 1 只（已在别处上工）" );
							return;
						}
						doDispatch( slot, idx, it );
					}
				};
				sb.textColor( capped ? 0x777777 : it.tier.color );
				sb.setSize( (int)cellW, (int)CELL_H );
				sb.allowScrollDrag();
				sb.setPos( (i % 2) * (cellW + GAP), (i / 2) * (CELL_H + 3) );
				grid.add( sb );
			}
			if (list.isEmpty()) {
				// 一只都没解锁：给句话，别让玩家对着空白面板发愣
				RenderedTextBlock empty = renderTextBlock( 7 );
				empty.hardlight( 0xBBBBBB );
				empty.text(gardenUi("empty"),(int)pw-16);
				empty.setPos( align( px + (pw - empty.width()) / 2f ), align( gridY + 8 ) );
				add( empty );
			}
			y = gridY + viewH + 6;

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, gardenUi("back"), 7 ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					openBuildManage( slot );   // 回管理窗
				}
			};
			close.setSize( (int)(pw - 16), (int)BTN_H );
			close.setPos( align( px + 8 ), align( y ) );
			add( close );
		}
	}

	//******************************** 生长中的种子信息（长按） ********************************

	/** 长按生长中的地块：弹出信息条（已有别的就先收掉，同时只留一个） */
	private void openSeedPeek( int index ) {
		GardenData.Plot p = GardenData.plot( index );
		if (p == null || !p.planted()) {
			return;
		}
		if (seedPeek != null) {
			closeSeedPeek();
		}
		seedPeek = new SeedPeek( index );
		//挂在场景上而不是挂进地块：地块自己的 hotArea 会吃掉覆盖在它上面的点击
		add( seedPeek );
	}

	/** 收掉信息条（幂等：先清引用再销毁，避免销毁回调里再触发一次） */
	private void closeSeedPeek() {
		if (seedPeek == null) {
			return;
		}
		SeedPeek g = seedPeek;
		seedPeek = null;
		closeLayer( g );
	}

	/**
	 * 长按生长中的作物 / 怪物种子时弹出的信息条：种子名 / 可能产出 / 当前生长速度加成。
	 * <p>
	 * 纯展示、不拦操作：整层只多盖一层透明层，点哪儿（含面板本身）都收；再兜一个 3 秒自动收，
	 * 免得玩家长按后忘了收、挡住花园。
	 */
	private class SeedPeek extends Group {

		/** 已存活秒数：到 3 秒自动收 */
		private float life = 0f;

		SeedPeek( int index ) {
			super();

			GardenData.Plot p = GardenData.plot( index );
			PlotCell c = cells[index];

			//---- 文案：名字 / 可能产出 / 当前生长速度加成 ----
			ArrayList<String> lines = new ArrayList<>();
			String name = p.mobSeed != null ? mobSeedName( p.mobSeed ) : p.plant.displayName();
			lines.add( Messages.get( GardenScene.class, "peek_name", name ) );
			if (p.mobSeed != null) {
				lines.add( Messages.get( GardenScene.class, "peek_yield_mob" ) );
			} else if (p.plant.pickKind() == GardenPlant.PICK_DEW) {
				lines.add( Messages.get( GardenScene.class, "peek_yield_dew", GardenData.DEWGRASS_PICK_DEW ) );
			} else if (p.plant.pickKind() == GardenPlant.PICK_SEEDS) {
				lines.add( Messages.get( GardenScene.class, "peek_yield_seed", GardenData.SEEDGRASS_PICK_SEEDS ) );
			} else {
				lines.add( Messages.get( GardenScene.class, "peek_yield_plant", p.plant.gold(), GardenData.unlockPityLeft() ) );
			}

			//速度加成：基础倍率（浇水 + 培养基）再叠迅捷蓟 buff（+20%；怪物种子不吃 buff）
			float sp = GardenData.baseSpeed( p );
			boolean buffed = p.mobSeed == null && GardenData.buffed( p );
			if (buffed) {
				sp += GardenData.BUFF_BOOST * GardenData.growthFactor();
			}
			lines.add( Messages.get( GardenScene.class, "peek_speed", Math.round( (sp - 1f) * 100f ) ) );
			if (p.waterCount > 0) {
				lines.add( Messages.get( GardenScene.class, "peek_speed_water", p.waterCount, GardenData.WATER_MAX ) );
			}
			if (buffed) {
				lines.add( Messages.get( GardenScene.class, "peek_speed_buff" ) );
			}

			//---- 排版：宽度按最宽一行算，行距逐行累加 ----
			final int maxTextW = (int)Math.min( right-left - 16, 220f );
			RenderedTextBlock[] blocks = new RenderedTextBlock[lines.size()];
			float maxW = 0f, totalH = 0f;
			for (int i = 0; i < lines.size(); i++) {
				blocks[i] = renderTextBlock( i == 0 ? 8 : 7 );
				blocks[i].hardlight( i == 0 ? 0xFFFFFF : 0xDDDDDD );
				blocks[i].text( lines.get( i ), maxTextW );
				maxW = Math.max( maxW, blocks[i].width() );
				totalH += blocks[i].height() + 2f;
			}
			float pw = sheetWidth( Math.max( 120f, maxW + 16f ) );
			float ph = 8f + totalH + 2f;

			//摆在地块上方；顶不下就翻到下方；再不够就压回屏内
			float px = align( Math.max( left, Math.min( right - pw, centerX( c ) - pw / 2f ) ) );
			float py = align( c.top() - ph - 6f );
			if (py < safeTop) {
				py = align( Math.min( safeBottom - ph, c.bottom() + 6f ) );
			}
			if (py < safeTop) {
				py = safeTop;
			}

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			float ty = py + 6f;
			for (RenderedTextBlock b : blocks) {
				b.setPos( align( px + 8f ), align( ty ) );
				add( b );
				ty += b.height() + 2f;
			}

			//整屏透明拦截层：点哪儿都收（最后 add = 画在最上、最先收到指针）
			Button dismiss = new Button() {
				@Override
				protected void onClick() {
					closeSeedPeek();
				}
			};
			dismiss.setRect( 0, 0, W, H );
			add( dismiss );
		}

		@Override
		public void update() {
			super.update();
			life += Game.elapsed;
			if (life >= 3f) {
				closeSeedPeek();
			}
		}
	}

	//******************************** 快捷栏格子 ********************************

	private class QuickCell extends Button {

		final int index;
		/** 主题九宫格底图（常态 / 高亮） */
		NinePatch bg, bgLit;
		Image icon;
		RenderedTextBlock count;
		/** 按住中：按住时提亮，刷新不能盖掉 */
		private boolean down = false;

		QuickCell( int index ) {
			this.index = index;
		}

		@Override
		protected void createChildren() {
			super.createChildren();
			bg = GardenChrome.patch( skinId, GardenChrome.Part.SLOT );
			add( bg );
			bgLit = GardenChrome.patch( skinId, GardenChrome.Part.SLOT_LIT );
			bgLit.visible = false;
			add( bgLit );
			icon = new Image( Assets.Sprites.ITEMS );
			add( icon );
			count = renderTextBlock( 7 );
			count.hardlight( 0xFFFFFF );
			add( count );
		}

		@Override
		protected void layout() {
			super.layout(); //Button 在这里给 hotArea 定尺寸，不调就点不动
			bg.size( width(), height() );
			bg.x = x;
			bg.y = y;
			bgLit.size( width(), height() );
			bgLit.x = x;
			bgLit.y = y;
		}

		@Override
		protected void onPointerDown() {
			super.onPointerDown();
			down = true;
			bg.visible = false;
			bgLit.visible = true;
			bgLit.brightness( 1.35f );
		}

		@Override
		protected void onPointerUp() {
			super.onPointerUp();
			down = false;
			refresh();               //顺手把底图亮度交还给 refresh 决定
		}

		@Override
		protected void onClick() {
			//隐藏入口（正式包保留）：连点第 1 格 10 次打开花园控制台
			if (index == 0 && consoleTap()) {
				return;
			}
			onCell( GardenData.quick( index ), true, index );
		}

		void refresh() {
			GardenData.Stack st = GardenData.quick( index );
			boolean occupied = st != null && !st.empty();

			//手里拿着这件工具时，它「家」的那格提亮——不然手上有铲子也看不出该放回哪
			boolean lit = held != null && held.tool != null && index == homeSlot( held.tool );
			boolean showLit = down || lit;
			bg.visible = !showLit;
			bgLit.visible = showLit;
			bg.brightness( 1f );
			bgLit.brightness( down ? 1.35f : 1f );

			if (!occupied) {
				icon.visible = false;
				count.visible = false;
				return;
			}

			icon.visible = true;
			if (st.mobSeed != null) {
				//怪物种子（2026-10-10）：画怪物贴图
				if (!applyMobIcon( icon, st.mobSeed )) {
					icon.texture( Assets.Sprites.ITEMS );
					icon.frame( ItemSpriteSheet.film.get( st.sprite() ) );
				}
			} else {
				icon.texture( Assets.Sprites.ITEMS );
				icon.frame( ItemSpriteSheet.film.get( st.sprite() ) );
			}
			icon.alpha( 1f );
			placeCentered( icon, x + width() / 2f, y + height() / 2f );

			//种子堆 / 道具堆 / 怪物种子都显示数量角标（工具恒为 1，不显示）
			count.visible = (st.plant != null || st.item != null || st.mobSeed != null) && st.count > 1;
			if (count.visible) {
				count.text( String.valueOf( st.count ) );
				count.setPos( right() - count.width() - 2, bottom() - count.height() - 2 );
			}
		}
	}

	//******************************** 背包面板 ********************************

	private class BagPanel extends Group {
		final ColorBlock scrim, panel;
		final ArrayList<Slot> slots=new ArrayList<>();
		final RenderedTextBlock pageLabel;
		final int columns, capacity, pageCount, cell;
		private int page;
		private final FrameButton prev, next;

		BagPanel(){
			scrim=CampPalette.block(this,0,0,W,H,SCRIM);
			add(blocker(0,0,W,H));
			float pw=sheetWidth(244);
			columns=phone?5:Math.min(10,Math.max(4,(int)((pw-12)/19)));
			cell=(int)((pw-(phone?16:12))/columns);
			float btnW=phone?22:19, btnH=phone?20:18;
			float headH=btnH+10;
			int rows=Math.max(1,(int)((barT-safeTop-headH-18)/cell));
			rows=Math.min(rows,(GardenData.bagCapacity()+columns-1)/columns);
			capacity=rows*columns;
			pageCount=(GardenData.bagCapacity()+capacity-1)/capacity;
			float ph=rows*cell+headH+10, px=sheetX(pw), py=align(barT-ph-6);
			panel=CampPalette.block(this,px,py,pw,ph,PANEL);
			rim(this,panel);
			RenderedTextBlock label=renderTextBlock(Messages.get(GardenScene.this,"bag_title"),phone?9:8);
			label.hardlight(palette.text);
			float room=pw-(pageCount>1?btnW*3+32:btnW+16);
			CampPalette.center(label,px+room/2+6,py+headH/2,room,12);
			add(label);
			FrameButton close=new FrameButton(Icons.EXIT.get()){
				@Override protected void onClick(){ openBag(false); }
			};
			close.setRect(px+pw-btnW-5,py+5,btnW,btnH);
			add(close);
			pageLabel=renderTextBlock(7);
			pageLabel.hardlight(palette.text);
			add(pageLabel);
			prev=new FrameButton(Icons.LEFTARROW.get()){
				@Override protected void onClick(){ turn(-1); }
			};
			next=new FrameButton(Icons.RIGHTARROW.get()){
				@Override protected void onClick(){ turn(1); }
			};
			next.setRect(close.left()-btnW-3,py+5,btnW,btnH);
			prev.setRect(next.left()-22-btnW,py+5,btnW,btnH);
			add(prev);
			add(next);
			for(int i=0;i<GardenData.bagCapacity();i++){
				Slot s=new Slot(i);
				int local=i%capacity;
				s.setRect(align(px+(pw-columns*cell)/2+(local%columns)*cell),py+headH+(local/columns)*cell,cell-1,cell-1);
				slots.add(s);
				add(s);
			}
			turn(0);
		}

		private void turn(int delta){
			page=Math.max(0,Math.min(pageCount-1,page+delta));
			prev.visible=prev.active=page>0;
			next.visible=next.active=page+1<pageCount;
			pageLabel.visible=pageCount>1;
			pageLabel.text((page+1)+"/"+pageCount);
			CampPalette.center(pageLabel,prev.right()+11,centerY(prev),19,10);
			refresh();
		}

		void refresh(){
			for(Slot s:slots){
				s.visible=s.active=s.index/capacity==page;
				if(s.visible) s.refresh(GardenData.bag(s.index));
			}
		}

		int slotAt(float x,float y){
			for(Slot s:slots) if(s.visible && s.active && s.inside(x,y)) return s.index;
			return -1;
		}

		private class Slot extends Button {

			final int index;
			NinePatch bg;
			Image icon;
			RenderedTextBlock count;

			Slot( int index ) {
				this.index = index;
			}

			@Override
			protected void createChildren() {
				super.createChildren();
				bg = GardenChrome.patch( skinId, GardenChrome.Part.SLOT );
				add( bg );
				icon = new Image( Assets.Sprites.ITEMS );
				add( icon );
				count = renderTextBlock( 7 );
				count.hardlight( 0xFFFFFF );
				add( count );
			}

			@Override
			protected void layout() {
				super.layout(); //Button 在这里给 hotArea 定尺寸，不调就点不动
				bg.size( width(), height() );
				bg.x = x;
				bg.y = y;
			}

			@Override
			protected void onPointerDown() {
				super.onPointerDown();
				bg.brightness( 1.35f );
			}

			@Override
			protected void onPointerUp() {
				super.onPointerUp();
				bg.brightness( 1f );
			}

			@Override
			protected void onClick() {
				GardenData.Stack st = GardenData.bag( index );
				//种子先弹小选项框（种植 / 和玩家交易）；道具弹（使用 / 分享）；工具和其它照旧直接拿起
				if (st != null && st.plant != null && st.count > 0) {
					openSeedMenu( this );
				} else if (st != null && st.item != null && st.count > 0) {
					openItemMenu( this );
				} else {
					onCell( st, false, index );
				}
			}

			void refresh( GardenData.Stack st ) {
				if (st == null || st.empty()) {
					icon.visible = false;
					count.visible = false;
					return;
				}

				icon.visible = true;
				if (st.mobSeed != null) {
					//怪物种子（2026-10-10）：画怪物贴图
					if (!applyMobIcon( icon, st.mobSeed )) {
						icon.texture( Assets.Sprites.ITEMS );
						icon.frame( ItemSpriteSheet.film.get( st.sprite() ) );
					}
				} else {
					icon.texture( Assets.Sprites.ITEMS );
					icon.frame( ItemSpriteSheet.film.get( st.sprite() ) );
				}
				icon.alpha( 1f );
				placeCentered( icon, x + width() / 2f, y + height() / 2f );

				//种子堆 / 道具堆 / 怪物种子都显示数量角标
				count.visible = (st.plant != null || st.item != null || st.mobSeed != null) && st.count > 1;
				if (count.visible) {
					count.text( String.valueOf( st.count ) );
					count.setPos( right() - count.width() - 1, bottom() - count.height() - 1 );
				}
			}
		}
	}

	//******************************** 拖拽 ********************************

	/**
	 * 拖拽手势：从快捷栏 / 背包格按住拖到地块上松手 = 直接放上去。
	 * <p>
	 * 铺满全屏但 {@code blockLevel = NEVER_BLOCK}——它只「旁观」指针事件，一点点击都不拦，
	 * 所以「点一下再点一下」那条老路照旧走各自的 Button，两条路并存。
	 * <p>
	 * 判定是纯位置式的，不需要「移动超过 N 像素才算拖」的阈值：按下落在格子上、
	 * 松手落在地块上才算一次拖拽，而点格子永远是原地松手（格子和地块在屏上不重叠），
	 * 所以点击绝不会被误判成拖拽。
	 */
	private class DragGesture extends PointerArea {

		/** 按下时命中的来源格；-1 = 没按在格子上，这次手势跟拖拽无关 */
		private int srcIndex = -1;
		private boolean srcQuick;
		/** 跟着手指走的浮空图标（挂在场景上而不是挂在格子里，才不会被背包面板盖住） */
		private final Image ghost = new Image( Assets.Sprites.ITEMS );

		DragGesture() {
			super( 0, 0, W, H );
			blockLevel = NEVER_BLOCK;
			ghost.scale.set( ICON_SCALE );
			ghost.visible = false;
			GardenScene.this.add( ghost );
		}

		@Override
		protected void onPointerDown( PointerEvent event ) {
			srcIndex = -1;

			//手势注册得最晚 = 派发得最早，弹层那层 blocker 拦不住它。引导层开着的时候
			//只有引导层自己该被操作，这里得自己让开，不然能从底栏拖出去在引导流程里种地/铲地。
			if (tutorial != null && tutorial.visible) return;

			//种子选项框 / 交易码弹窗开着时同理：它们那层全屏 blocker 也拦不住这个手势
			if ((seedMenu != null && seedMenu.visible) || (tradeDialog != null && tradeDialog.visible)) return;

			PointF p = toScene( event.current.x, event.current.y );

			//背包开着时它压在快捷栏上面，先判背包
			if (bagPanel != null && bagPanel.visible) {
				int i = bagPanel.slotAt( p.x, p.y );
				if (i >= 0) {
					srcQuick = false;
					srcIndex = i;
					return;
				}
			}
			for (int i = 0; i < quicks.length; i++) {
				if (quicks[i].inside( p.x, p.y )) {
					srcQuick = true;
					srcIndex = i;
					return;
				}
			}
		}

		@Override
		protected void onDrag( PointerEvent event ) {
			if (srcIndex < 0) return;
			PointF p = toScene( event.current.x, event.current.y );

			//还在来源格里 = 多半只是手指抖了一下，不算拖拽，也别把浮空图标闪出来
			if (sourceHolds( p.x, p.y )) {
				ghost.visible = false;
				return;
			}
			if (!ghost.visible) {
				GardenData.Stack st = srcStack();
				if (st == null || st.empty()) return;   //空格子拖不出东西
				if (st.mobSeed != null) {
					//怪物种子（2026-10-10）：浮空图标也画怪物贴图
					if (!applyMobIcon( ghost, st.mobSeed )) {
						ghost.texture( Assets.Sprites.ITEMS );
						ghost.frame( ItemSpriteSheet.film.get( st.sprite() ) );
					}
				} else {
					ghost.texture( Assets.Sprites.ITEMS );
					ghost.frame( ItemSpriteSheet.film.get( st.sprite() ) );
				}
				ghost.visible = true;
				bringToFront( ghost );
			}
			//往手指上方偏一点，不然图标被手指盖住
			placeCentered( ghost, p.x, p.y - slotH * 0.7f );
		}

		@Override
		protected void onPointerUp( PointerEvent event ) {
			if (ghost.visible) {
				PointF p = toScene( event.current.x, event.current.y );
				int target = plotAt( p.x, p.y );
				if (target >= 0) {
					//先从来源格拿出来（换手 / 交换走的还是 onCell 这一条），再对地块干活——
					//和「点两下」共用同一套逻辑，两边行为不会分叉
					onCell( srcStack(), srcQuick, srcIndex );
					onPlot( target );
				}
			}
			srcIndex = -1;
			ghost.visible = false;
		}

		private GardenData.Stack srcStack() {
			return srcQuick ? GardenData.quick( srcIndex ) : GardenData.bag( srcIndex );
		}

		/** scene 坐标是否还落在来源格上 */
		private boolean sourceHolds( float x, float y ) {
			if (srcQuick) return quicks[srcIndex].inside( x, y );
			return bagPanel != null && bagPanel.slotAt( x, y ) == srcIndex;
		}

		/** scene 坐标落在哪块地上；没落在任何地块上返回 -1 */
		private int plotAt( float x, float y ) {
			for (int i = 0; i < cells.length; i++) {
				if (cells[i].inside( x, y )) return i;
			}
			return -1;
		}
	}

	/**
	 * 屏幕坐标 → scene 坐标。
	 * <p>
	 * 底栏和地块都是 {@code Button}（Component 那一支），没有 {@code Visual.overlapsScreenPoint}，
	 * 所以拖拽判定统一先换算一次，再拿 {@code Component.inside} 比矩形。
	 */
	private static PointF toScene( float sx, float sy ) {
		return Camera.main.screenToCamera( (int)sx, (int)sy );
	}

	//******************************** 浇水光效 ********************************

	/** 浇水反馈：几个露水光点从格子里升起并淡出，持续 GLOW_TIME 秒 */
	private class WaterGlow extends Group {

		private final Image[] sparks = new Image[5];
		private final float[] vx = new float[sparks.length];
		private final float[] vy = new float[sparks.length];
		private float life = 0f;

		WaterGlow( PlotCell cell ) {
			super();
			float cx = cell.left() + cell.width() / 2f;
			float cy = cell.top() + cell.height() / 2f;
			for (int i = 0; i < sparks.length; i++) {
				Image s = itemIcon( ItemSpriteSheet.DEWDROP,
						cx + Random.Float( -6f, 6f ), cy + Random.Float( -4f, 4f ) );
				s.hardlight( 0xBFE9FF );
				sparks[i] = s;
				add( s );
				vx[i] = Random.Float( -8f, 8f );
				vy[i] = Random.Float( -22f, -12f );
			}
		}

		@Override
		public void update() {
			super.update();
			life += Game.elapsed;
			float a = Math.max( 0f, 1f - life / GLOW_TIME );
			for (int i = 0; i < sparks.length; i++) {
				sparks[i].x += vx[i] * Game.elapsed;
				sparks[i].y += vy[i] * Game.elapsed;
				sparks[i].alpha( a );
			}
			if (life >= GLOW_TIME) {
				killAndErase();
			}
		}
	}

	/** 铲除时的一小撮土，1.2 秒淡出 */
	private class Dust extends Group {

		private final ColorBlock[] bits = new ColorBlock[4];
		private float life = 0f;

		Dust( PlotCell cell, int color ) {
			super();
			float cx = cell.left() + cell.width() / 2f;
			float cy = cell.top() + cell.height() / 2f;
			for (int i = 0; i < bits.length; i++) {
				ColorBlock b = new ColorBlock( 2, 2, 0xFFFFFFFF );
				b.hardlight( color );
				b.x = Math.round( cx + Random.Float( -5f, 5f ) );
				b.y = Math.round( cy + Random.Float( -3f, 3f ) );
				bits[i] = b;
				add( b );
			}
		}

		@Override
		public void update() {
			super.update();
			life += Game.elapsed;
			float a = Math.max( 0f, 1f - life / 1.2f );
			for (ColorBlock b : bits) {
				b.y -= 18f * Game.elapsed;
				b.alpha( a );
			}
			if (life >= 1.2f) {
				killAndErase();
			}
		}
	}

	/**
	 * 铲一下建筑区草丛的反馈：被点的那丛草变白并放大 0.1 秒后复原。
	 * <p>
	 * 独立 fx 层，画的是常驻草丛的一份拷贝——不动常驻草丛本身，播完 {@code killAndErase()} 就消失，
	 * 常驻草丛自然「复原」。
	 */
	private class GrassHitFx extends Group {

		private static final float DUR = 0.1f;

		private final Image[] tiles;
		private final float base;
		private float life = 0f;

		GrassHitFx( float x, float y, float size ) {
			super();
			int n = Math.max( 1, Math.round( size / TILE ) );
			base = size / (n * TILE);
			tiles = new Image[n * n];
			for (int r = 0; r < n; r++) {
				for (int c = 0; c < n; c++) {
					Image g = tile( ((r + c) & 1) == 0 ? T_WEED : T_WEED_ALT );
					g.origin.set( TILE / 2f, TILE / 2f );   //绕单格中心放大，不往右下飘
					g.scale.set( base );
					g.x = x + c * TILE * base;
					g.y = y + r * TILE * base;
					tiles[r * n + c] = g;
					add( g );
				}
			}
		}

		@Override
		public void update() {
			super.update();
			life += Game.elapsed;
			float e = (float)Math.sin( Math.min( 1f, life / DUR ) * Math.PI );   //0→1→0
			for (Image g : tiles) {
				g.scale.set( base * (1f + 0.1f * e) );
				g.brightness( 1f + 3f * e );   //提亮到发白
			}
			if (life >= DUR) {
				killAndErase();
			}
		}
	}

	/** 草丛碎掉的演出：整片草连同土块往四周飞、受重力下落，淡出后收掉（视觉上就是「打出屏幕」） */
	private class GrassBreakFx extends Group {

		private static final float DUR = 1.1f, GRAV = 1200f;

		private final Image[] tiles;
		private final float[] vx, vy;
		private float life = 0f;

		GrassBreakFx() {
			super();
			int nx = Math.max( 1, Math.round( buildW / TILE ) );
			int ny = Math.max( 1, Math.round( buildH / TILE ) );
			float sx = buildW / (nx * TILE);
			float sy = buildH / (ny * TILE);
			tiles = new Image[nx * ny];
			vx = new float[nx * ny];
			vy = new float[nx * ny];
			for (int r = 0; r < ny; r++) {
				for (int c = 0; c < nx; c++) {
					Image g = tile( ((r + c) & 1) == 0 ? T_WEED : T_WEED_ALT );
					g.scale.set( sx, sy );
					g.x = buildL + c * TILE * sx;
					g.y = buildT + r * TILE * sy;
					int i = r * nx + c;
					tiles[i] = g;
					//中间那几块直着往上崩，两侧往左右散，再受重力一起往下掉
					vx[i] = (c - (nx - 1) / 2f) * 26f + Random.Float( -18f, 18f );
					vy[i] = Random.Float( -160f, -60f );
					add( g );
				}
			}
		}

		@Override
		public void update() {
			super.update();
			life += Game.elapsed;
			float a = Math.max( 0f, 1f - life / DUR );
			for (int i = 0; i < tiles.length; i++) {
				vy[i] += GRAV * Game.elapsed;
				tiles[i].x += vx[i] * Game.elapsed;
				tiles[i].y += vy[i] * Game.elapsed;
				tiles[i].alpha( a );
			}
			if (life >= DUR) {
				killAndErase();
			}
		}
	}

	//******************************** 收东西的飞行动画 ********************************

	/** 飞行落点：进背包 / 进露水条 / 飞到商人那儿（装不下、折价卖给商人的那几叠） */
	private enum FlyTo { BAG, DEW, MERCHANT }

	/**
	 * 收东西的飞行动画：几个图标从起点飞到落点，落定那一下按落点给反馈。
	 * <p>
	 * 反馈分三路：进背包 = 背包键鼓一下 + 获得音；进露水条 = 只有获得音（露水计数在别处刷新）；
	 * 飞到商人 = 商人鼓一下 + 成交音。一次收好几叠时用 {@code delay} 错开起飞，看着不乱。
	 * <p>
	 * 写法跟 WaterGlow / Dust 一套：挂进 fx 组，寿命走完 {@code killAndErase()} 就行——
	 * 纯视觉、没有 PointerArea，不用像弹层那样再 destroy（见 {@link #closeLayer}）。
	 */
	private class SeedFly extends Group {

		/** 飞行时长（秒）/ 落定后再停留多久让落点鼓完 */
		private static final float FLY = 0.65f, HOLD = 0.35f;

		private final Image[] seeds;
		private final float[] x0, y0;
		//tx/ty/to 不是 final 了：落到指定坐标那条构造要靠 this(...) 转一手、转完再改落点
		private float tx, ty;
		private FlyTo to;

		/** 起飞前先等一会（秒）；一次收好几叠时错开 */
		private float delay;
		private float life = 0f;
		private boolean landed = false;

		/** 教程发种子用：两颗一起飞进背包 */
		SeedFly( float sx, float sy ) {
			this( sx, sy, GardenData.TUTORIAL_SEEDS, FlyTo.BAG, 0f );
		}

		/** 商店买种子用：飞指定的那几颗（买一颗就传一颗），落进背包 */
		SeedFly( float sx, float sy, GardenPlant[] plants ) {
			this( sx, sy, plants, FlyTo.BAG, 0f );
		}

		/** 收箱子 / 收箱子码用：图标、落点、起飞延迟都自己指定 */
		SeedFly( float sx, float sy, GardenPlant[] plants, FlyTo to, float delay ) {
			this( sx, sy, spriteIds( plants ), to, delay );
		}

		SeedFly( float sx, float sy, int[] sprites, FlyTo to, float delay ) {
			super();
			this.to = to;
			this.delay = Math.max( 0f, delay );

			if (to == FlyTo.MERCHANT) {
				tx = merchantX();
				ty = merchantY();
			} else if (to == FlyTo.DEW) {
				//露水条上那个水壶图标（没建出来就退回露水计数文本的位置）
				tx = dewIcon != null ? dewIcon.x + dewIcon.width / 2f : dewTextX;
				ty = dewIcon != null ? dewIcon.y + dewIcon.height / 2f : dewTextCy;
			} else {
				tx = centerX( bagBtn );
				ty = centerY( bagBtn );
			}

			seeds = new Image[sprites.length];
			x0 = new float[seeds.length];
			y0 = new float[seeds.length];
			for (int i = 0; i < seeds.length; i++) {
				Image ic = itemIcon( sprites[i], 0, 0 );
				ic.origin.set( ic.width / 2f, ic.height / 2f );   //缩放和飞行都绕中心，不然会往右下飘
				ic.scale.set( ICON_SCALE );
				seeds[i] = ic;
				//左右错开，不然叠在一起看着只有一个
				x0[i] = sx + (i - (seeds.length - 1) / 2f) * 14f;
				y0[i] = sy;
				//x0/y0 是「图标中心」，而 Image.x 是缩放前的左上角（视觉中心 = x + width/2，与缩放无关），
				//所以这里和 update 里都要各减半个图 —— 不减的话整条轨迹会往右下偏半个图标
				ic.x = x0[i] - ic.width / 2f;
				ic.y = y0[i] - ic.height / 2f;
				add( ic );
			}
		}

		/**
		 * 掉落演出用（2026-10-10 观察者怪物箱）：图标由调用方建好（怪物贴图，不是图集种子图）。
		 * 其余逻辑与主构造一致：落点由 {@code to} 决定、{@code delay} 错开起飞。
		 */
		SeedFly( float sx, float sy, Image[] icons, FlyTo to, float delay ) {
			super();
			this.to = to;
			this.delay = Math.max( 0f, delay );

			if (to == FlyTo.MERCHANT) {
				tx = merchantX();
				ty = merchantY();
			} else if (to == FlyTo.DEW) {
				tx = dewIcon != null ? dewIcon.x + dewIcon.width / 2f : dewTextX;
				ty = dewIcon != null ? dewIcon.y + dewIcon.height / 2f : dewTextCy;
			} else {
				tx = centerX( bagBtn );
				ty = centerY( bagBtn );
			}

			seeds = icons;
			x0 = new float[seeds.length];
			y0 = new float[seeds.length];
			for (int i = 0; i < seeds.length; i++) {
				Image ic = seeds[i];
				ic.origin.set( ic.width / 2f, ic.height / 2f );   //缩放和飞行都绕中心，不然会往右下飘
				ic.scale.set( ICON_SCALE );
				x0[i] = sx + (i - (seeds.length - 1) / 2f) * 14f;
				y0[i] = sy;
				ic.x = x0[i] - ic.width / 2f;
				ic.y = y0[i] - ic.height / 2f;
				add( ic );
			}
		}

		/**
		 * 落到指定坐标用：转一手再改落点，并把 {@code to} 置空——
		 * 没有落点对象就没有反馈（落定那一下只出获得音，不给任何按钮加反馈）。
		 * 奖励露珠退场时「背包塞不下、落到地上」的那几件走这条：飞背包键是骗人的。
		 */
		SeedFly( float sx, float sy, int[] sprites, float px, float py, float delay ) {
			this( sx, sy, sprites, FlyTo.BAG, delay );
			to = null;
			tx = px;
			ty = py;
		}

		@Override
		public void update() {
			super.update();

			//延时没到就原地停着——图标已经摆好了，看着像排队等起飞
			if (delay > 0f) {
				delay -= Game.elapsed;
				return;
			}
			life += Game.elapsed;

			//smoothstep：起步和落点都不生硬
			float p = Math.min( 1f, life / FLY );
			float e = p * p * (3f - 2f * p);
			for (int i = 0; i < seeds.length; i++) {
				//各抛各的弧：横向位移按 e 走，再叠一段正弦拱高
				float arc = (i == 0 ? -12f : 12f) * (float)Math.sin( e * Math.PI );
				seeds[i].x = x0[i] + (tx - x0[i]) * e - seeds[i].width / 2f;
				seeds[i].y = y0[i] + (ty - y0[i]) * e + arc - seeds[i].height / 2f;
			}

			if (!landed && life >= FLY) {
				landed = true;
				if (to == FlyTo.MERCHANT) {
					//成交：商人鼓一下（缩放由场景 update 收尾）——露水/种子入袋的那两路只出声
					merchantPop = MERCHANT_POP;
					Sample.INSTANCE.play( Assets.Sounds.BUY );
				} else {
					Sample.INSTANCE.play( Assets.Sounds.ITEM );
				}
				//已经到账了，收掉这几颗，剩下的时间只演落点那一下
				for (Image s : seeds) s.visible = false;
			}

			if (landed && to == FlyTo.BAG) {
				float k = Math.min( 1f, (life - FLY) / HOLD );
				bagBtn.popIcon( 1f + 0.45f * (float)Math.sin( k * Math.PI ) );
			}
			if (life >= FLY + HOLD) {
				if (to == FlyTo.BAG) bagBtn.popIcon( 1f );
				killAndErase();
			}
		}
	}

	/** 几个植物 → 它们的种子贴图号（飞行图标用 Int 数组，露水也能走同一条路） */
	private static int[] spriteIds( GardenPlant[] plants ) {
		int[] ids = new int[plants.length];
		for (int i = 0; i < ids.length; i++) {
			ids[i] = plants[i].seedSprite;
		}
		return ids;
	}

	//******************************** 底部提示条 ********************************

	private class Hint extends Group {

		private static final float HOLD = 2.4f;
		private static final float FADE = 0.5f;

		ColorBlock bg;
		RenderedTextBlock text;
		float life = 0f;

		Hint() {
			super();
			bg = new ColorBlock( 1, 1, 0x99000000 );
			add( bg );
			text = renderTextBlock( 7 );
			text.hardlight( 0xFFFFFF );
			add( text );
			visible = false;
		}

		void show( String msg ) {
			text.text(msg,(int)(right-left-12));

			float w = text.width() + 10;
			float h = text.height() + 4;
			float x = sheetX(w);
			// Hints used to obscure the very quick slots they explained.
			float y = Math.max(safeTop,gridT-h-2);

			bg.size( w, h );
			bg.x = x;
			bg.y = y;
			text.setPos( x + 5, y + 2 );

			alphaAll( 1f );
			visible = true;
			life = 0f;
		}

		private void alphaAll( float a ) {
			bg.alpha( a );
			text.alpha( a );
		}

		void tick( float dt ) {
			if (!visible) return;
			life += dt;
			if (life > HOLD) {
				float k = 1f - (life - HOLD) / FADE;
				if (k <= 0f) {
					visible = false;
				} else {
					alphaAll( k );
				}
			}
		}
	}

	//******************************** 首次教程 ********************************

	/**
	 * 首次进入自动分步引导（只跑一次，走完写 tutorial_seen）。
	 * 5 步：农田 → 背包种子 → 露水壶浇水 → 铲子 → 商店预留位。
	 */
	private class Tutorial extends Group {

		private final String[] keys = { "tut_1", "tut_2", "tut_3", "tut_4", "tut_5" };
		private int step = 0;

		final ColorBlock scrim, box;
		RenderedTextBlock text;
		Button next;
		RenderedTextBlock nextLabel;
		ColorBlock[] ring = new ColorBlock[4];

		Tutorial() {
			super();

			scrim = new ColorBlock( W, H, 0x55000000 );
			scrim.x = 0;
			scrim.y = 0;
			add( scrim );
			add( blocker( 0, 0, W, H ) );

			for (int i = 0; i < ring.length; i++) {
				ring[i] = new ColorBlock( 1, 1, 0xFFFFFFFF );
				ring[i].hardlight( PICK );
				add( ring[i] );
			}

			box = new ColorBlock( 1, 1, 0xFC000000 | palette.ink );
			add( box );

			text = renderTextBlock( 8 );
			text.hardlight( 0xFFFFFF );
			add( text );

			next = new Button() {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					step++;
					if (step >= keys.length) {
						finish();
					} else {
						show( step );
					}
				}
			};
			add( next );

			nextLabel = renderTextBlock( 8 );
			nextLabel.hardlight( 0xFFFFFF );
			add( nextLabel );

			show( 0 );
		}

		/**
		 * 最后一步点「开始吧」：收掉引导层，然后发教程奖励。
		 * <p>
		 * 这里绝不能写裸的 {@code killAndErase()}。原来的写法就栽在这：那行代码在匿名 Button 里，
		 * Java 解析到的是按钮自己的 {@code Gizmo.killAndErase()}，引导层根本没被摘掉——
		 * 文字不消失，它那层全屏 blocker 继续把点击全吃掉，整个花园点不动。
		 * 而且 killAndErase 只关 exists，blocker 的 PointerArea 还得靠 destroy 注销，见 {@link #closeLayer}。
		 */
		private void finish() {
			//先读标记再置位：反过来的话「是不是头一回」永远读成 false，种子就发不出去了
			boolean firstRun = !GardenData.tutorialSeen();
			//面板中心要在收起引导层之前取，收掉之后 box 就不在树上了
			float sx = box.x + box.width() / 2f, sy = box.y + box.height() / 2f;

			GardenData.markTutorialSeen();
			closeLayer( this );
			tutorial = null;

			if (firstRun) {
				flyTutorialSeeds( sx, sy );
			}
		}

		private void show( int i ) {			text.text( Messages.get( GardenScene.this, keys[i] ), Math.min((int)(right-left-16),184) );

			final float w = text.width() + 16;
			final float h = text.height() + 26;
			final float bx = sheetX(w);
			final float by = align(Math.max(safeTop,barT-h-6));

			box.size( w, h );
			box.x = bx;
			box.y = by;
			text.setPos( bx + 8, by + 6 );

			nextLabel.text( Messages.get( GardenScene.this, i >= keys.length - 1 ? "tut_done" : "tut_next" ) );
			float nw = nextLabel.width() + 16;
			float nh = 18;
			next.setRect( align( bx + w - nw - 6 ), align( by + h - nh - 5 ), nw, nh );
			nextLabel.setPos( align( centerX( next ) - nextLabel.width() / 2f ),
					align( centerY( next ) - nextLabel.height() / 2f ) );

			highlight( target( i ) );
		}

		private void highlight( float[] r ) {
			if (r == null) {
				for (ColorBlock c : ring) c.visible = false;
				return;
			}
			for (ColorBlock c : ring) c.visible = true;
			float x = r[0], y = r[1], w = r[2], h = r[3];
			ring[0].size( w, 2 ); ring[0].x = x;            ring[0].y = y;
			ring[1].size( w, 2 ); ring[1].x = x;            ring[1].y = y + h - 2;
			ring[2].size( 2, h ); ring[2].x = x;            ring[2].y = y;
			ring[3].size( 2, h ); ring[3].x = x + w - 2;    ring[3].y = y;
		}

		/** 每一步圈哪块区域（步号从 0 起，对应 tut_1..tut_5） */
		private float[] target( int i ) {
			switch (i) {
				case 1:
					return box2( bagBtn );                              //背包（种子在这）
				case 2:
					return box2( quicks[GardenData.QUICK_DEW] );        //露水壶
				case 3:
					return box2( quicks[GardenData.QUICK_SHOVEL] );     //铲子
				default:
					return new float[]{ gridL - 2, gridT - 2, gridW + 4, gridH + 4 };   //农田（最后一步讲收成）
			}
		}

		private float[] box2( Component c ) {
			return new float[]{ c.left() - 2, c.top() - 2, c.width() + 4, c.height() + 4 };
		}
	}

	//******************************** 收成弹窗 ********************************

	/** 收成弹窗最大宽度 / 选项按钮高度 */
	private static final float HARVEST_W = 176f;
	private static final int HARVEST_BTN_H = 20;

	/** 从还没解锁的武器里随机挑一把；能解锁的都解锁完了返回 null */
	private static CampMerchant.Unlock rollLockedWeapon() {
		ArrayList<CampMerchant.Unlock> locked = new ArrayList<>();
		for (CampMerchant.Unlock u : CampMerchant.gardenUnlockPool()) {
			if (!MetaProgress.isWeaponUnlocked( u.key )) {
				locked.add( u );
			}
		}
		if (locked.isEmpty()) return null;
		//按权重抽取（塞尔达之剑/锯刃血剑 10，精钢砍刀 20，其余默认 20）
		float total = 0f;
		for (CampMerchant.Unlock u : locked){
			total += Math.max(1, u.gardenWeight);
		}
		float roll = Random.Float() * total;
		float acc = 0f;
		for (CampMerchant.Unlock u : locked){
			acc += Math.max(1, u.gardenWeight);
			if (roll < acc) return u;
		}
		return locked.get(locked.size() - 1);
	}

	/**
	 * 收成三选一：换成金币 / 领悟新东西 / 带进下一局。
	 * <p>
	 * 三个都会消耗掉这株作物，所以没有「取消」按钮；不想挑就<b>点面板外的空白</b>退出去，
	 * 作物原样留在地里。A 直接进营地余额（营地商人花的就是它）；B 走 10% + 保底解锁一把武器；
	 * C 把这种种子挂进待交付清单，下一局开局自动进背包（{@code CampMerchant.deliverPending}）。
	 */
	private class HarvestDialog extends Group {

		private final GardenPlant crop;
		/** 收获的那一格（种子草掉落 / 迅捷蓟左右邻格要用） */
		private final int plotIndex;

		HarvestDialog( GardenPlant crop, int plotIndex ) {
			super();
			//createChildren 是 super() 里跑的，那时 crop 还没赋值，所以从这里往下才用得上它
			this.crop = crop;
			this.plotIndex = plotIndex;

			add( new ColorBlock( W, H, SCRIM ) );

			final float pw = sheetWidth( HARVEST_W );

			Image icon = plantModel( crop );
			icon.scale.set( ICON_SCALE );
			icon.hardlight( 0xFFFFFF );

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text( Messages.get( GardenScene.class, "harvest_title", crop.displayName() ), (int)pw - 20 );

			RenderedTextBlock hint = renderTextBlock( 7 );
			hint.hardlight( 0xBBBBBB );
			hint.text( Messages.get( GardenScene.class, "harvest_hint" ), (int)pw - 20 );

			float ih=icon.height();
			float ph = 8 + ih + 8 + title.height() + 2 + hint.height() + 8
					+ 3 * (HARVEST_BTN_H + 4) - 4 + 8;
			float px=0, py=0;

			//点面板外面 = 取消：作物照样留在地里，什么都没消耗。
			//注册得比三个按钮早（按钮后加 = 后派发 = 先吃点击），所以点在按钮上走不到这儿。
			final float cpx=sheetX(pw), cpy=sheetY(Math.min(ph,sheetHeight())), cpw=pw, cph=Math.min(ph,sheetHeight());
			add( new PointerArea( 0, 0, W, H ) {
				@Override
				protected void onClick( PointerEvent event ) {
					PointF p = toScene( event.current.x, event.current.y );
					if (p.x >= cpx && p.x <= cpx + cpw && p.y >= cpy && p.y <= cpy + cph) {
						return;   //点在面板上不算：只有空白才算取消
					}
					closeLayer( HarvestDialog.this );
				}
			} );
			Component sheet=sheetBody(this,pw,ph);

			placeCentered( icon, px + pw / 2f, py + 8 + ih / 2f );
			sheet.add( icon );

			float y = py + 8 + ih + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			sheet.add( title );
			y += title.height() + 2;
			hint.setPos( align( px + (pw - hint.width()) / 2f ), y );
			sheet.add( hint );
			y += hint.height() + 8;

			sheet.add( option( Messages.get( GardenScene.class, "harvest_gold", crop.gold() ), 0, px, pw, y ) );
			y += HARVEST_BTN_H + 4;
			//第二个按钮：露水草 / 种子草是「采摘」，其余是「领悟」
			int pickKind = crop.pickKind();
			String opt1;
			if (pickKind == GardenPlant.PICK_DEW) {
				opt1 = Messages.get( GardenScene.class, "harvest_pick_dew", GardenData.DEWGRASS_PICK_DEW );
			} else if (pickKind == GardenPlant.PICK_SEEDS) {
				opt1 = Messages.get( GardenScene.class, "harvest_pick_seed", GardenData.SEEDGRASS_PICK_SEEDS );
			} else {
				opt1 = Messages.get( GardenScene.class, "harvest_unlock", GardenData.unlockPityLeft() );
			}
			sheet.add( option( opt1, 1, px, pw, y ) );
			y += HARVEST_BTN_H + 4;
			//花园独占种（黄金草 / 露水草 / 种子草）没有地牢对应种子，隐藏「带进下一局」
			if (!crop.gardenOnly()) {
				sheet.add( option( Messages.get( GardenScene.class, "harvest_carry" ), 2, px, pw, y ) );
			}
		}

		/** 一个选项按钮。kind：0 换金币 / 1 领悟 / 2 带进下一局 */
		private StyledButton option( String label, final int kind, float px, float pw, float y ) {
			StyledButton b = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, label ) {
				@Override
				protected void onClick() {
					pick( kind );
				}
			};
			b.setSize( (int)(pw - 16), HARVEST_BTN_H );
			b.setPos( align( px + 8 ), align( y ) );
			return b;
		}

		/**
		 * 天赋种子的「领悟」：先按「普通 + 稀有」之和过保底闸，命中了再看是哪一档。
		 * <p>
		 * 掷到就交给露珠泡去演——<b>这株作物已经消耗掉了</b>，所以从这一刻起它必须有个结果：
		 * 所以命中之后先写进 {@link GardenData#setPendingTalent}，玩家点破泡泡才真解锁。
		 * 只有池子真抽干了（所有天赋都解锁过）才退回金币，别白瞎一株作物。
		 */
		private void pickTalent( float common, float rare ) {
			if (!GardenData.rollUnlock( common + rare )) {
				tip( Messages.get( GardenScene.this, "harvest_unlock_fail", GardenData.unlockPityLeft() ) );
				return;
			}
			LegendTalent.Rarity want = (Random.Float() < common / (common + rare))
					? LegendTalent.Rarity.COMMON : LegendTalent.Rarity.RARE;
			LegendTalent t = LegendTalent.rollGarden( want );
			if (t == null) {
				MetaProgress.deposit( crop.gold() );
				tip( Messages.get( GardenScene.this, "harvest_unlock_all" ) );
				return;
			}
			GardenData.setPendingTalent( t );
			GardenScene.this.add( new TalentBubble( t ) );
		}

		private void pick( int kind ) {
			//修复（2026-10-17）：点了选项才真正收割这株作物（点旁边取消时不会走到这里）——
			//原逻辑在 openHarvest 里就先 harvest 了，导致「点旁边 = 作物没了、奖励也没领」。
			if (GardenData.harvest( plotIndex ) == null) {
				//作物已被收走 / 没熟：当无事发生，不发任何奖励
				closeLayer( this );
				refreshAll();
				return;
			}
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			switch (kind) {
				case 0:
					MetaProgress.deposit( crop.gold() );
					tip( Messages.get( GardenScene.this, "harvest_gold_done", crop.displayName(), crop.gold() ) );
					break;
				case 1: {
					int pickK = crop.pickKind();
					if (pickK == GardenPlant.PICK_DEW) {
						//露水草采摘：+8 露水（沿用露水飞行动画）
						int before = GardenData.dew();
						GardenData.addDew( GardenData.DEWGRASS_PICK_DEW );
						int gained = GardenData.dew() - before;
						//露水袋满了就是一点都没进来，别硬飞一颗水滴出来骗人
						if (gained > 0) {
							GardenScene.this.fx.add( new SeedFly( align( W / 2f ), align( H / 2f ),
									dewSprites( gained ), FlyTo.DEW, 0f ) );
						}
						tip( Messages.get( GardenScene.this, "pick_dew_done", crop.displayName(), gained ) );
						break;
					}
					if (pickK == GardenPlant.PICK_SEEDS) {
						//种子草采摘：+2 颗随机普通种子（不含花园独占的「高级种子」）
						pickRandomSeeds();
						break;
					}
					//三种「获得传说天赋」的种子不抽武器：概率表自己带着（普通 / 稀有 / 轮空）
					float[] tc = crop.talentChance();
					if (tc != null) {
						pickTalent( tc[0], tc[1] );
						break;
					}
					//风暴藤：先掷特殊效果（测试期 100%，控制台可切 10%）→ 直接下雨；未中走武器
					if (crop == GardenPlant.STORMVINE && Random.Float() < GardenData.STORMVINE_RAIN_CHANCE) {
						long ms = GardenData.summonRain();
						Sample.INSTANCE.play( Assets.Sounds.WATER );
						GardenScene.this.syncRain();
						tip( Messages.get( GardenScene.this, "stormvine_rain", (int)(ms / 3600_000L) ) );
						break;
					}
					//迅捷蓟：25% 给左右两格已种作物挂加速 buff（不叠加，刷新 1 小时）；未中走武器
					if (crop == GardenPlant.SWIFTTHISTLE && Random.Float() < 0.75f) {
						int buffed = 0;
						int col = plotIndex % GardenData.COLS;
						if (col > 0 && GardenData.buffPlot( plotIndex - 1 )) buffed++;
						if (col < GardenData.COLS - 1 && GardenData.buffPlot( plotIndex + 1 )) buffed++;
						refreshAll();
						tip( Messages.get( GardenScene.this, buffed > 0 ? "swiftthistle_buff" : "swiftthistle_buff_none" ) );
						break;
					}
					//阳春草：武器 10% / 普通道具 15%（1~5 件）/ 稀有道具 5% / 轮空 70%
					//2026-11-08 玩家口径（领悟后不算保底）：拿到普通/稀有道具也算一次出货 → 清零保底；
					//只有轮空才攒保底计数。原先只有武器那条 10% 分支动过计数器。
					if (crop == GardenPlant.SUNGRASS) {
						float r = Random.Float();
						if (r < 0.10f) {
							weaponRoll();
						} else if (r < 0.25f) {
							GardenData.markWeaponHit();
							GardenScene.this.grantItems( false, 1 + Random.Int( 5 ), plotIndex );
						} else if (r < 0.30f) {
							GardenData.markWeaponHit();
							GardenScene.this.grantItems( true, 1, plotIndex );
						} else {
							GardenData.markPityMiss();
							tip( Messages.get( GardenScene.this, "harvest_unlock_fail", GardenData.unlockPityLeft() ) );
						}
						break;
					}
					//腐浆果：普通道具 50%（3~8 件）/ 稀有道具 30% / 武器 20%（直接解锁、清零保底）
					if (crop == GardenPlant.ROTBERRY) {
						float r = Random.Float();
						if (r < 0.50f) {
							GardenScene.this.grantItems( false, 3 + Random.Int( 6 ), plotIndex );
						} else if (r < 0.80f) {
							GardenScene.this.grantItems( true, 1, plotIndex );
						} else {
							weaponDirect();
						}
						break;
					}
					weaponRoll();
					break;
				}
				default:
					MetaProgress.addPendingItem( crop.seedClassName(), 1 );
					tip( Messages.get( GardenScene.this, "harvest_carry_done", crop.displayName() ) );
					break;
			}
			//余额 / 解锁 / 待交付都是跨局数据，跟选种一样必须立刻落盘，不能等脏标记
			MetaProgress.saveGlobal( true );
			//必须 closeLayer 而不是 killAndErase：光摘下来，那层全屏 blocker 还在吃点击
			closeLayer( this );
			refreshAll();
		}

		/** 普通武器领悟：10% + 保底；池子空了折金币（特殊效果不重置保底计数） */
		private void weaponRoll() {
			if (!GardenData.rollUnlock()) {
				tip( Messages.get( GardenScene.this, "harvest_unlock_fail", GardenData.unlockPityLeft() ) );
				return;
			}
			CampMerchant.Unlock w = rollLockedWeapon();
			if (w == null) {
				//能解锁的早全解锁了：保底没处用，按金币还给玩家，别白瞎一株作物
				MetaProgress.deposit( crop.gold() );
				tip( Messages.get( GardenScene.this, "harvest_unlock_all" ) );
			} else {
				MetaProgress.unlockWeapon( w.key );
				tip( Messages.get( GardenScene.this, "harvest_unlock_done", Messages.get( w.cls, "name" ) ) );
			}
		}

		/** 腐浆果武器分支：直接解锁（不再二次判 10%），命中视为出货、清零保底 */
		private void weaponDirect() {
			CampMerchant.Unlock w = rollLockedWeapon();
			if (w == null) {
				MetaProgress.deposit( crop.gold() );
				tip( Messages.get( GardenScene.this, "harvest_unlock_all" ) );
			} else {
				GardenData.markWeaponHit();
				MetaProgress.unlockWeapon( w.key );
				tip( Messages.get( GardenScene.this, "harvest_unlock_done", Messages.get( w.cls, "name" ) ) );
			}
		}

		/** 种子草采摘：+2 颗随机普通种子（排除花园独占的高级种子）；背包塞不下落地上 */
		private void pickRandomSeeds() {
			ArrayList<GardenPlant> pool = new ArrayList<>();
			for (GardenPlant gp : GardenPlant.values()) {
				if (!gp.gardenOnly()) pool.add( gp );
			}
			ArrayList<GardenPlant> bagged = new ArrayList<>();
			for (int i = 0; i < GardenData.SEEDGRASS_PICK_SEEDS; i++) {
				GardenData.Stack st = new GardenData.Stack();
				st.plant = pool.get( Random.Int( pool.size() ) );
				st.count = 1;
				if (GardenData.bagAdd( st )) {
					bagged.add( st.plant );
				} else {
					GardenData.dropStack( plotIndex, st );
				}
			}
			refreshAll();
			//入包的那几颗飞进背包——和露水草采摘同一套：收获面板这会儿还盖着，所以从屏幕中心起飞。
			//（落到地上的那几颗在格子旁边摆着，不飞）
			if (!bagged.isEmpty()) {
				int n = Math.min( 3, bagged.size() );
				int[] sprites = new int[n];
				for (int i = 0; i < n; i++) {
					sprites[i] = bagged.get( i ).seedSprite;
				}
				GardenScene.this.fx.add( new SeedFly( align( W / 2f ), align( H / 2f ), sprites, FlyTo.BAG, 0f ) );
			}
			tip( Messages.get( GardenScene.this, "pick_seed_done", crop.displayName(), bagged.size() ) );
		}
	}

	//******************************** 传说天赋：露珠泡开奖 ********************************

	/** 露珠泡直径 / 上浮时长(秒) / 开壳放大的时长(秒) / 碎光点存活(秒) */
	private static final float BUBBLE_D = 56f, BUBBLE_RISE = 1.5f, BUBBLE_OPEN = 0.45f, SHARD_LIFE = 0.7f;
	/** 到位后轻轻的上下浮动：幅度(px) / 周期(秒) */
	private static final float BUBBLE_BOB = 2.5f, BUBBLE_BOB_T = 2.4f;
	/** 稀有泡敲一下没碎的晃动：时长(秒) / 振幅(px)——0.32s 里走 3 个来回 */
	private static final float SHAKE_DUR = 0.32f, SHAKE_AMP = 5f;
	/** 稀有泡要敲几下才碎：闭区间 [3,5]，随机取 */
	private static final int RARE_TAPS_MIN = 3, RARE_TAPS_MAX = 5;
	/**
	 * 敲击反馈：整颗闪白 0.1 秒 / 放大 0.1 秒 / 缩小 0.05 秒（后两个首尾相接）。
	 * 只有稀有露珠的每一下敲击会走这套，普通的一下直接碎。
	 */
	private static final float TAP_FLASH = 0.1f, TAP_UP = 0.1f, TAP_DOWN = 0.05f;
	/** 敲击放大的幅度（1.18 = 放大到 118%） */
	private static final float TAP_GAIN = 0.18f;
	/** 点破之后的防误触时间（秒）：这段时间里点空白处不退出 */
	private static final float OPEN_GUARD = 0.5f;
	/** 开奖后天赋图的显示宽度（原图 1920×1920，按宽度缩到这么宽） */
	private static final float TALENT_IMG_W = 96f;
	/** 开奖面板 / 天赋表的最大宽度 */
	private static final float TALENT_PANEL_W = 240f, TALENT_LIST_W = 270f;
	/** 点破时露珠切几块飞（每边 {@code SHARD_PIECES} 块，共 n×n 块）/ 另外补几点碎光 */
	private static final int SHARD_PIECES = 3, SHARD_SPARKS = 6;

	/**
	 * 「领悟到传说天赋」的演出：一颗大露珠泡带着这次掷到的天赋从屏幕底下升到正中。
	 * <p>
	 * 三步顺序是需求定死的：<b>上浮</b>（只有 ？？？ 和灰描述，稀有度只从泡的描边颜色透出去）→
	 * 到位后顶部提示「点击露珠」→ <b>点破</b>（露珠当场碎成几块炸飞，天赋图从碎口里放大出现）→
	 * 摆出天赋图和描述，顶部提示改成「点击任意地方退出」，再点一下就退出。
	 * <p>
	 * <b>解锁是在「点破」那一下才落盘的</b>（{@link MetaProgress#unlockTalent} +
	 * {@code saveGlobal(true)}）。掷到的那一刻天赋已经写进 {@link GardenData#setPendingTalent}，
	 * 所以泡泡演到一半切屏 / 被杀进程，回来进花园还会接着演（见 {@code create} 末尾那段补演），
	 * 不会把这次掷出来的天赋吞掉。
	 * <p>
	 * 整屏接管点击：里面那个 {@link PointerArea} 是最后注册的监听，DOWN 一挡下去连底下
	 * 收成弹窗那层 blocker 都收不到事件，天然就是模态的；它必须 {@code add} 成子项——
	 * {@code destroy} 时才会连它一起注销监听（见 {@link #closeLayer}）。
	 */
	private class TalentBubble extends Group {
		private float revealSize=TALENT_IMG_W;

		private final LegendTalent talent;
		/** 描边 / 标题色：稀有橙、普通白 */
		private final int borderColor;
		private final boolean rare;

		/** 升上来的那一坨：泡（描边 + 泡体）+ 下面的 ？？？ 和灰描述 */
		//flash 是敲击那一下叠上来的白泡：只在那 0.1 秒里可见
		private final Image rim, body, flash;
		private final RenderedTextBlock mark, markDesc;
		/** 顶部那一行提示（「点击露珠」→「点击任意地方退出」） */
		private final RenderedTextBlock prompt;

		/** 开奖面板：外框 = 稀有度色，内芯 = 通用面板色；点破之后才建 */
		private ColorBlock frame, panel;
		private Image art;
		private RenderedTextBlock name, desc;
		private float artY;
		/** 点破之后，这个可叠加天赋一共叠了几层（不可叠加的恒为 0，标题后面不加 ×N） */
		private int stack = 0;
		/** 天赋图放大到位了没有——到位才把图片上面的标题 / 描述摆出来 */
		private boolean shown = false;

		/**
		 * 点破那一下炸出去的碎片：露珠切成的 9 块（{@link Image}）+ 几点碎光（{@link ColorBlock}）。
		 * 两种都当 {@link Visual} 一起管——位置、自转、淡出按同一个寿命走，寿命到统一摘掉。
		 */
		private final ArrayList<Visual> shards = new ArrayList<>();
		private final ArrayList<Float> shardVX = new ArrayList<>(), shardVY = new ArrayList<>(), shardSpin = new ArrayList<>();
		private float shardLife = 0f;

		private final float cx, cy;
		private float rise = 0f, open = 0f, bob = 0f;
		/** 到位了没有（没到位点不算）/ 已经点破过 */
		private boolean arrived = false, tapped = false;
		/** 敲碎所需的次数：稀有一次要敲 3~5 下，普通泡 1 下就碎 */
		private final int needTaps;
		private int taps = 0;
		/** 敲击晃动：剩余计时（<0 = 没在晃）/ 这一下随机到的方向（单位向量） */
		private float shakeT = -1f, shakeDX = 0f, shakeDY = 0f;
		/** 敲击动画的计时（秒）；负数 = 没在敲 */
		private float pulseT = -1f;
		/** 最后一下敲完了、等这套动画走完再开奖 */
		private boolean breaking = false;
		/** 点破之后过去了多久（秒）；负数 = 还没破——这 0.5 秒里点空白不算数 */
		private float sinceBreak = -1f;

		TalentBubble( LegendTalent talent ) {
			super();
			this.talent = talent;
			rare = talent.rarity() == LegendTalent.Rarity.RARE;
			//稀有泡的描边走金色（泡的边、开奖面板的外框、碎光点都用它）
			borderColor = rare ? 0xF0D040 : 0xFFFFFF;
			//稀有的得敲好几下：随机 3~5，普通泡 1 下
			needTaps = rare ? Random.Int( RARE_TAPS_MIN, RARE_TAPS_MAX + 1 ) : 1;

			add( new ColorBlock( W, H, SCRIM ) );

			cx = align( W / 2f );
			cy = align( H * 0.42f );

			//泡：同一张露珠贴图叠两层——外层稍大、上稀有度色当描边，内层是泡体
			rim = dewDrop( borderColor, BUBBLE_D );
			body = dewDrop( rare ? 0x9FD0EA : 0xCDEFFF, BUBBLE_D * 0.86f );
			//敲击那一下叠上来的白泡：只在那 0.1 秒里可见（在泡体之上、？？？之下）
			flash = dewDrop( 0xFFFFFF, BUBBLE_D * 0.86f );
			flash.visible = false;
			add( rim );
			add( body );
			add( flash );

			//泡里是这次掷到的天赋，但先只给 ？？？——想知道是什么，点破它
			mark = renderTextBlock( 8 );
			mark.hardlight( 0xDDDDDD );
			mark.text( Messages.get( GardenScene.class, "tal_unknown" ) );
			add( mark );

			markDesc = renderTextBlock( 6 );
			markDesc.hardlight( 0x8A8A8A );
			markDesc.text( Messages.get( GardenScene.class, "tal_unknown_desc" ), (int)sheetWidth( TALENT_PANEL_W ) );
			add( markDesc );

			prompt = renderTextBlock( 7 );
			prompt.hardlight( 0xFFFFFF );
			add( prompt );
			setPrompt( Messages.get( GardenScene.class, "tal_tap" ) );

			add( new PointerArea( 0, 0, W, H ) {
				@Override
				protected void onClick( PointerEvent event ) {
					onTap();
				}
			} );

			Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		}

		/** 一颗放大到 d 直径的露珠（origin 取中心，缩放和摆位都绕中心） */
		private Image dewDrop( int color, float d ) {
			Image ic = itemIcon( ItemSpriteSheet.DEWDROP, 0, 0 );
			ic.hardlight( color );
			ic.origin.set( ic.width / 2f, ic.height / 2f );
			ic.scale.set( d / ic.width );
			return ic;
		}

		private void setPrompt( String s ) {
			prompt.text( s, (int)sheetWidth( TALENT_PANEL_W + 60f ) );
			prompt.setPos( align( (W - prompt.width()) / 2f ), safeTop + TOP_H + 6 );
		}

		@Override
		public void update() {
			super.update();

			//敲击晃动：朝随机方向衰减着来回几下。单独算成偏移量，下面几句位置只多带两个 +，
			//就不用为上浮 / 浮动 / 晃动三种情形各写一遍摆位
			float shakeX = 0f, shakeY = 0f;
			if (!tapped && shakeT >= 0f) {
				shakeT += Game.elapsed;
				if (shakeT >= SHAKE_DUR) {
					shakeT = -1f;
				} else {
					float k = shakeT / SHAKE_DUR;
					float off = SHAKE_AMP * (1f - k) * (float)Math.sin( k * 6f * (float)Math.PI );  //6π = 3 个来回
					shakeX = shakeDX * off;
					shakeY = shakeDY * off;
				}
			}

			float dy;
			if (!arrived) {
				rise = Math.min( 1f, rise + Game.elapsed / BUBBLE_RISE );
				float e = rise * rise * (3f - 2f * rise);           //smoothstep：起步和到位都不生硬
				dy = (H + BUBBLE_D - cy) * (1f - e);                //从屏幕底下升上来
				if (rise >= 1f) {
					arrived = true;
					dy = 0f;
				}
			} else if (!tapped) {
				bob += Game.elapsed;
				dy = BUBBLE_BOB * (float)Math.sin( bob / BUBBLE_BOB_T * 2f * Math.PI );
			} else {
				dy = 0f;
			}
			//敲击反馈：0~0.1 秒放大到 118%、0.1~0.15 秒缩回原样；头 0.1 秒整颗变白
			float pulse = 1f;
			if (pulseT >= 0f) {
				pulseT += Game.elapsed;
				if (pulseT < TAP_UP) {
					pulse = 1f + TAP_GAIN * (pulseT / TAP_UP);
				} else if (pulseT < TAP_UP + TAP_DOWN) {
					pulse = 1f + TAP_GAIN * (1f - (pulseT - TAP_UP) / TAP_DOWN);
				} else {
					pulseT = -1f;
				}
			}
			flash.visible = pulseT >= 0f && pulseT < TAP_FLASH;
			{
				float bs = BUBBLE_D / rim.width;   //泡体放大到 BUBBLE_D 直径时的缩放（dewDrop 里那个）
				rim.scale.set( bs * pulse );
				body.scale.set( bs * 0.86f * pulse );
				flash.scale.set( bs * 0.86f * pulse );
			}
			//这套动画走完了才开奖——挤在同一帧的话白闪根本看不见
			if (breaking && pulseT < 0f) {
				doBreak();
			}

			//点破之后的防误触计时：只有前 0.5 秒要数
			if (sinceBreak >= 0f && sinceBreak < OPEN_GUARD) {
				sinceBreak += Game.elapsed;
			}

			dy += shakeY;

			if (!tapped) {
				placeCentered( rim, cx + shakeX, cy + dy );
				placeCentered( body, cx + shakeX, cy + dy );
				if (flash.visible) {
					placeCentered( flash, cx + shakeX, cy + dy );   //不摆的话那 0.1 秒白泡会闪在左上角
				}
				float ty = cy + dy + BUBBLE_D / 2f - 4f;
				mark.setPos( align( cx + shakeX - mark.width() / 2f ), align( ty ) );
				markDesc.setPos( align( cx + shakeX - markDesc.width() / 2f ), align( ty + mark.height() + 3 ) );
			}

			if (tapped && !shown) {
				open = Math.min( 1f, open + Game.elapsed / BUBBLE_OPEN );
				float k = open * open * (3f - 2f * open);
				placeArt( revealSize / art.width * (0.4f + 0.6f * k) );
				if (open >= 1f) {
					shown = true;
					name.visible = desc.visible = true;
					Sample.INSTANCE.play( rare ? Assets.Sounds.LEVELUP : Assets.Sounds.UNLOCK );
				}
			}

			if (!shards.isEmpty()) {
				shardLife += Game.elapsed;
				float a = Math.max( 0f, 1f - shardLife / SHARD_LIFE );
				for (int i = 0; i < shards.size(); i++) {
					Visual b = shards.get( i );
					b.x += shardVX.get( i ) * Game.elapsed;
					b.y += shardVY.get( i ) * Game.elapsed;
					b.angle += shardSpin.get( i ) * Game.elapsed;   //露珠块翻着飞，碎光自转为 0
					b.alpha( a );
				}
				if (shardLife >= SHARD_LIFE) {
					//寿命到就摘干净：留着也看不见，白占一帧的遍历
					for (Visual b : shards) {
						b.killAndErase();
					}
					shards.clear();
					shardVX.clear();
					shardVY.clear();
					shardSpin.clear();
				}
			}
		}

		private void onTap() {
			//还在往上飘：这一下不算数
			if (!arrived) {
				return;
			}
			//最后那一下正在闪：这一下白闪还没走完，点什么都不认
			if (breaking) {
				return;
			}

			//已经开奖：顶上那句「点击任意地方退出」说的就是这一下——点哪儿都关掉。
			//但刚破开那 0.5 秒不认：防的是「看见泡碎了顺手再点一下」被直接点到外面去，
			//天赋的标题 / 描述都还没看清
			if (tapped) {
				if (sinceBreak < OPEN_GUARD) {
					return;
				}
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				closeLayer( TalentBubble.this );
				refreshAll();   //刚解锁的天赋已经落盘，退出时把花园（解锁数等）重刷一遍
				return;
			}

			//稀有泡得敲好几下才碎：没敲够就闪一下、晃一晃，作数的那一下才走下面的开奖
			taps++;
			if (taps < needTaps) {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				pulseT = 0f;
				startShake();
				return;
			}
			if (rare) {
				//作数的那一下：先把这套动画走完再开奖（见 update 里的 breaking）
				pulseT = 0f;
				breaking = true;
				shakeT = -1f;   //要开奖了就别再晃
				return;
			}
			//普通泡一下直接开，不闪（口径：只有稀有的敲击才有那套动画）
			doBreak();
		}

		/** 真开奖：解锁落盘、泡消失、摆开奖面板、碎光飞散 */
		private void doBreak() {
			breaking = false;
			tapped = true;
			sinceBreak = 0f;
			shakeT = -1f;   //开奖了就别再晃

			//点破那一下才真解锁、才清掉「待展示」标记，两个都立刻落盘——切屏被杀也不会重复发 / 丢
			MetaProgress.unlockTalent( talent.name() );
			//可叠加的那两个：重复抽到就叠一层（层数进 meta.dat）
			stack = talent.isStackable() ? MetaProgress.addTalentStack( talent.name() ) : 0;
			//成就「静秘花园」：花园领悟池全部解锁 → 解锁徽章（达成即落盘，防切屏被杀丢）
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateSecretGarden();
			com.shatteredpixel.shatteredpixeldungeon.Badges.saveGlobal( true );
			//2026-10-13 审计修复：先清内存里的「待展示」标记，再统一一次落盘。
			//旧顺序（saveGlobal → clearPendingTalent 各自落盘）在两次写盘之间被杀的极端情况下，
			//重进花园会重演同一泡泡并再次叠层（同一次出货被结算两次）。
			GardenData.forgetPendingTalent();
			MetaProgress.saveGlobal( true );

			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			rim.visible = body.visible = false;
			flash.visible = false;
			mark.visible = markDesc.visible = false;
			setPrompt( Messages.get( GardenScene.class, "tal_exit" ) );

			buildReveal();
			shatter();
		}

		/** 摆开奖面板：外框 + 内芯 + 天赋图（从 0.4 倍弹到 1 倍）+ 标题 / 描述（放大到位才显示） */
		private void buildReveal() {
			float pw=sheetWidth(TALENT_PANEL_W);

			RenderedTextBlock t = renderTextBlock( 9 );
			t.hardlight( rare ? 0xFFA030 : 0xFFFFFF );
			t.text( talent.title() + (stack > 1 ? " ×" + stack : ""), (int)pw - 16 );
			RenderedTextBlock d = renderTextBlock( 6 );
			d.hardlight( 0xCCCCCC );
			d.text( talent.desc(), (int)pw - 16 );
			name = t;
			desc = d;

			revealSize=Math.min(TALENT_IMG_W,Math.max(26,sheetHeight()-26-t.height()-d.height()));
			CampPalette.fit(d,pw-16,Math.max(16,sheetHeight()-26-t.height()-revealSize));
			float ph = 8 + revealSize + 6 + t.height() + 4 + d.height() + 8;
			float px = sheetX(pw);
			float py = sheetY(ph);

			frame = new ColorBlock( pw + 4, ph + 4, 0xFF000000 | borderColor );
			frame.x = px - 2;
			frame.y = py - 2;
			panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( frame );
			add( panel );

			artY = py + 8 + revealSize / 2f;
			//图还没画的那批天赋拿一颗露珠顶上：布局和放大动画都不用分叉，出图了自动换成真图
			art = talent.hasArt() ? new Image( talent.image() ) : dewDrop( borderColor, revealSize );
			//origin 必须是 (0,0)：noosa 的 Group.draw() 会拿 Visual.isVisible() 逐成员裁剪，
			//而那个判定不认 origin/scale 的补偿，只看原始 x/y。用居中 origin 的话，这张 1920² 图
			//的原始 x 会落到屏幕外（cx-960），整张图直接被判为不可见、画不出来。
			art.origin.set( 0f, 0f );
			add( art );
			placeArt( 0.4f * revealSize / art.width );

			t.setPos( align( px + (pw - t.width()) / 2f ), align( py + 8 + revealSize + 6 ) );
			d.setPos( align( px + (pw - d.width()) / 2f ), align( t.top() + t.height() + 4 ) );
			t.visible = d.visible = false;
			add( t );
			add( d );
		}

		/** 敲一下没碎：朝随机方向轻轻晃几下（方向每次点击都重新随机） */
		private void startShake() {
			float a = Random.Float( 0f, 2f * (float)Math.PI );
			shakeDX = (float)Math.cos( a );
			shakeDY = (float)Math.sin( a );
			shakeT = 0f;
		}

		/**
		 * 把天赋图摆到面板正中：origin 留在 (0,0)，按当前缩放把「左上角」反算回来。
		 * <p>
		 * 这样原始 x/y 始终落在屏内，绕开 {@code Visual.isVisible()} 那套只看原始坐标的裁剪；
		 * 而放大动画（scale 从 0.4 走到 1）依旧是以中心向外撑开，观感和以前一样。
		 */
		private void placeArt( float s ) {
			art.scale.set( s );
			art.x = align( cx - art.width * s / 2f );
			art.y = align( artY - art.height * s / 2f );
		}

		/**
		 * 点破的演出：露珠<b>真碎</b>——把露珠贴图按 3×3 切成 9 块，各按原位摆好，然后朝「从泡心往外」
		 * 的方向翻着飞散、渐隐；中间的天赋图同时从 0.4 倍撑到 1 倍（见 {@link #placeArt}）。
		 * 观感就是「壳碎了，露出里面的图」，而不是原来那样泡瞬间消失、只剩几点小碎光。
		 * <p>
		 * 再补几点碎光给个亮闪：9 块整整齐齐地飞有点规矩，缺一点乱劲。
		 */
		private void shatter() {
			//泡体那张图就是整颗露珠：宽高和缩放都问它，不用去碰图集尺寸
			//（{@code Assets.Sprites.ITEMS} 是路径字符串，没有 width）
			RectF f = ItemSpriteSheet.film.get( ItemSpriteSheet.DEWDROP );
			float k = BUBBLE_D / body.width;   //整颗露珠画成泡（外圈）那么大时的缩放
			int n = SHARD_PIECES;
			float uw = f.width() / n, uh = f.height() / n;

			for (int i = 0; i < n; i++) {
				for (int j = 0; j < n; j++) {
					float u = f.left + uw * i, v = f.top + uh * j;
					Image p = new Image( Assets.Sprites.ITEMS );
					p.frame( new RectF( u, v, u + uw, v + uh ) );
					p.hardlight( (i + j) % 2 == 0 ? 0xCDEFFF : borderColor );   //泡体色 / 描边色交替
					p.origin.set( p.width / 2f, p.height / 2f );                //自转绕自己中心
					p.scale.set( k );
					//块心相对泡心的偏移：块先按原位摆，飞的方向就是「从泡心往外」，这样碎而不散。
					//注意 p.x 要用未缩放的 p.width 反推——origin 取中心时，缩放不改变视觉中心的位置
					//（和 placeCentered 一个道理），屏幕上那块的实际大小是 p.width * k
					float dx = ((i + 0.5f) / n - 0.5f) * body.width * k;
					float dy = ((j + 0.5f) / n - 0.5f) * body.height * k;
					p.x = cx + dx - p.width / 2f;
					p.y = cy + dy - p.height / 2f;
					//正中间那块 dx=dy=0 没有方向，随便挑一个，别原地不动
					float ang = (dx == 0f && dy == 0f)
							? Random.Float( 2f * (float)Math.PI )
							: (float)Math.atan2( dy, dx );
					float sp = Random.Float( 45f, 95f );
					addShard( p, (float)Math.cos( ang ) * sp, (float)Math.sin( ang ) * sp, Random.Float( -420f, 420f ) );
				}
			}

			for (int i = 0; i < SHARD_SPARKS; i++) {
				ColorBlock b = new ColorBlock( 2, 2, 0xFFFFFFFF );
				b.hardlight( i % 3 == 0 ? borderColor : 0xCDEFFF );
				b.x = Math.round( cx );
				b.y = Math.round( cy );
				float ang = i / (float)SHARD_SPARKS * 2f * (float)Math.PI + Random.Float( 0.4f );
				float sp = Random.Float( 55f, 110f );
				addShard( b, (float)Math.cos( ang ) * sp, (float)Math.sin( ang ) * sp, 0f );
			}
		}

		/** 收一块碎片进名单：速度、自转跟着一起存，update 里按下标取用 */
		private void addShard( Visual v, float vx, float vy, float spin ) {
			shards.add( v );
			shardVX.add( vx );
			shardVY.add( vy );
			shardSpin.add( spin );
			add( v );
		}
	}

	/**
	 * 天赋表：一屏放不下就滚动的解锁清单，<b>已解锁的排前面、没解锁的垫底</b>。
	 * <p>
	 * 行里只有名字和描述，不带图标：解锁池会长到十几个，天赋图一张 1920² 就是十几兆显存，
	 * 一屏堆十几张是必炸的。想看大图去层内三选一那张卡（那边一次只放三张）。
	 */
	private class TalentListDialog extends Group {

		private final float pw;

		TalentListDialog() {
			super();
			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			pw = sheetWidth( TALENT_LIST_W );
			final float btnH = 18f;

			ArrayList<LegendTalent> unlocked = LegendTalent.unlockedPool();
			ArrayList<LegendTalent> locked = LegendTalent.lockedPool();

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text( Messages.get( GardenScene.class, "tal_list_title" ), (int)pw - 20 );

			RenderedTextBlock count = renderTextBlock( 7 );
			count.hardlight( 0xF0D040 );
			count.text( Messages.get( GardenScene.class, "tal_list_count",
					unlocked.size(), unlocked.size() + locked.size() ), (int)pw - 20 );

			float rowW = pw - 16;
			//行高不固定（描述有长有短），所以先按内容把行堆出来，再拿总高去定面板
			Component rows = new Component();
			float ry = 0f;
			for (LegendTalent t : unlocked) {
				Component r = talentRow( t, true, rowW );
				r.setPos( 0, ry );
				rows.add( r );
				ry += r.height() + 2;
			}
			for (LegendTalent t : locked) {
				Component r = talentRow( t, false, rowW );
				r.setPos( 0, ry );
				rows.add( r );
				ry += r.height() + 2;
			}
			rows.setSize( rowW, Math.max( 1f, ry ) );

			float chrome = 8 + title.height() + 2 + count.height() + 6 + 8 + btnH + 8;
			float viewH = Math.min( rows.height(), sheetHeight() - chrome );
			float ph = chrome + viewH;
			float px = sheetX(pw);
			float py = sheetY(ph);

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			add( title );
			y += title.height() + 2;
			count.setPos( align( px + (pw - count.width()) / 2f ), y );
			add( count );
			y += count.height() + 6;

			ScrollPane scroll = sceneScroll( rows );   //相机得先接上，见 sceneScroll
			scroll.setRect( align( px + 8 ), align( y ), rowW, viewH );
			add( scroll );
			y += viewH + 8;

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.class, "tal_list_close" ) ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeLayer( TalentListDialog.this );
					refreshAll();
				}
			};
			close.setSize( (int)(pw - 16), (int)btnH );
			close.setPos( align( px + 8 ), align( y ) );
			add( close );
		}

		/**
		 * 一行：名字 + 描述，没有图标（天赋图一张 1920²，一屏十几张必炸显存）。
		 * 没解锁的名字打码、描述换成一句提示；稀有度靠名字颜色区分（橙色 = 稀有）。
		 */
		private Component talentRow( LegendTalent t, boolean unlocked, float rowW ) {
			final float gap = 6f, textW = rowW - gap * 2f;

			final RenderedTextBlock name = renderTextBlock( 7 );
			name.hardlight( unlocked ? (t.rarity() == LegendTalent.Rarity.RARE ? 0xFFA030 : 0xFFFFFF) : 0x777777 );
			//可叠加的解锁后名字后面挂 ×层数，一眼看得出叠了多少
			int st = (unlocked && t.isStackable()) ? MetaProgress.talentStack( t.name() ) : 0;
			name.text( unlocked ? t.title() + (st > 1 ? " ×" + st : "")
							: Messages.get( GardenScene.class, "tal_list_locked" ),
					(int)textW );

			final RenderedTextBlock dsc = renderTextBlock( 6 );
			dsc.hardlight( unlocked ? 0xDDDDD9 : 0xAFBABD );
			dsc.text( unlocked ? t.desc() : Messages.get( GardenScene.class, "tal_list_locked_desc" ),
					(int)textW );

			final float h = name.height() + 3 + dsc.height() + gap;
			final float ty = (h - name.height() - 3 - dsc.height()) / 2f;

			//必须自己覆写 layout()：noosa 的 Group 没有父子坐标偏移，基类 Component.layout() 又是空的，
			//子项位置得按 this.y 自己重排。否则外面那句 setPos(0, ry) 只挪动了这个空壳，
			//名字 / 描述全落在同一个绝对坐标上，整个列表叠成一坨糊字。
			Component row = new Component() {
				@Override
				protected void layout() {
					name.setPos( gap, y + ty );
					dsc.setPos( gap, y + ty + name.height() + 3 );
				}
			};
			row.setSize( rowW, h );   //setSize 里会调一次 layout()，子项位置这才落定
			row.add( name );
			row.add( dsc );
			return row;
		}
	}

	//******************************** 奖励箱 ********************************

	/** 箱子图标缩放 / 上下漂浮的幅度与周期(秒) / 长按多久算「拖」(秒) */
	private static final float CHEST_SCALE = 2.5f, CHEST_BOB = 2.5f, CHEST_BOB_T = 1.8f, CHEST_HOLD = 0.5f;
	/** 商人「鼓一下」持续多久（秒） */
	private static final float MERCHANT_POP = 0.35f;

	/** 建箱子图层：农田之后、底栏之前——箱子盖着农田，底栏盖着箱子 */
	private void buildChests() {
		chestLayer = new Group();
		add( chestLayer );
		syncChests();
		syncChestDrops();   //2026-10-10：上次没处理完的箱子掉落物一起补出来
	}

	/**
	 * 让图标数量和存档里的箱子对齐，并把下标重贴一遍。
	 * <p>
	 * 箱子是「开一个少一个」的：前面的箱子没了，后面全体前移，所以每次都得重贴下标，
	 * 不能只在新建的时候贴一次。
	 */
	private void syncChests() {
		if (chestLayer == null) return;

		//多出来的图标拆掉：erase 只摘不销毁，箱子那层 PointerArea 得靠 destroy 注销
		while (chestIcons.size() > GardenData.chestCount()) {
			ChestIcon c = chestIcons.remove( chestIcons.size() - 1 );
			chestLayer.erase( c );
			c.destroy();
		}
		while (chestIcons.size() < GardenData.chestCount()) {
			ChestIcon c = new ChestIcon();
			chestLayer.add( c );
			chestIcons.add( c );
		}
		for (int i = 0; i < chestIcons.size(); i++) {
			chestIcons.get(i).bind( i );
		}
	}

	/** 箱子的半宽（图标缩放后的），夹取范围用；还没建过箱子时按 16px 贴图估一个 */
	private float chestHalf() {
		return chestIcons.isEmpty() ? 8f * CHEST_SCALE : chestIcons.get(0).half();
	}

	//箱子中心的允许范围：四边留 PAD，上不压天空、下不压底栏。存的是这个范围里的比例坐标，
	//换分辨率 / 换屏幕比例都不会跑到屏幕外面去
	private float chestL() { return PAD + chestHalf(); }
	private float chestR() { return Math.max( chestL(), W - PAD - chestHalf() ); }
	private float chestT() { return skyH + chestHalf(); }
	private float chestB() { return Math.max( chestT(), barT - PAD - chestHalf() ); }

	/**
	 * 花园里摆着的一个奖励箱：图标 + 上下漂浮 + 长按拖动 + 点开菜单。
	 * <p>
	 * 命中判定用的是<b>图标自己的矩形</b>（{@code PointerArea(icon)}），所以热区跟着图标一起飘、
	 * 一起被拖走，不用另算一套坐标。热区是箱子的成员，箱子拆掉时 {@code destroy()} 会连它一起
	 * 注销监听——不然会留下一片「看不见但照样吃点击」的区域（见 {@link #closeLayer}）。
	 */
	private class ChestIcon extends Group {

		/** 存档里的箱子序号；箱子被开掉后前面的下标会前移，由 {@link #bind} 重贴 */
		int index;
		/** 图标中心（场景坐标）：拖动时改的就是它，松手才把比例坐标写回存档 */
		float cx, cy;
		private final Image icon;
		/** 漂浮相位（各自错开，免得一堆箱子齐步走）与「按住了」的放大倍率 */
		private float bob = Random.Float( CHEST_BOB_T );
		private float pop = 1f;

		ChestIcon() {
			super();
			icon = itemIcon( ItemSpriteSheet.CHEST, 0, 0 );
			icon.scale.set( CHEST_SCALE );
			add( icon );

			add( new PointerArea( icon ) {
				/** 已按住的时长（秒）；够 {@link #CHEST_HOLD} 才算拖 */
				private float hold = 0f;
				private boolean dragging = false;
				/** 这次松手算不算「拖过」：算的话紧接着来的 onClick 要吞掉 */
				private boolean suppressClick = false;
				/** 手指到箱子中心的偏移，免得箱子「跳」到手指底下 */
				private float offX, offY;

				{
					blockLevel = ALWAYS_BLOCK;   //点在箱子上就吃掉：别顺带把底下的地也种了
				}

				@Override
				protected void onPointerDown( PointerEvent event ) {
					suppressClick = false;
					hold = 0f;
					dragging = false;
					PointF p = toScene( event.current.x, event.current.y );
					offX = cx - p.x;
					offY = cy - p.y;
					pop = 1.15f;   //按住了：鼓一下
					place();
				}

				@Override
				public void update() {
					super.update();
					//拖动期间箱子一直跟着手指：拖拽事件只在手指移动时才来，所以每帧拿 curEvent 读位置
					if (curEvent == null) return;
					hold += Game.elapsed;
					if (!dragging && hold >= CHEST_HOLD) {
						dragging = true;
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
					}
					if (dragging) {
						PointF p = toScene( curEvent.current.x, curEvent.current.y );
						moveTo( p.x + offX, p.y + offY );
					}
				}

				@Override
				protected void onPointerUp( PointerEvent event ) {
					suppressClick = dragging;   //拖过的不算点击（onClick 紧接着就会来）
					if (dragging) {
						PointF p = toScene( event.current.x, event.current.y );
						moveTo( p.x + offX, p.y + offY );   //松手那一下也算上，最后一点位移别吞掉
						commit();                            //落位写回存档
					}
					dragging = false;
					hold = 0f;
					pop = 1f;
					place();
				}

				@Override
				protected void onClick( PointerEvent event ) {
					if (suppressClick) {
						suppressClick = false;
						return;
					}
					openChestMenu( index );
				}
			} );
		}

		/** 贴上下标，并从存档里读一次位置（比例坐标 → 场景坐标） */
		void bind( int index ) {
			this.index = index;
			GardenData.Chest c = GardenData.chest( index );
			if (c == null) return;
			//金箱子（2026-10-10 观察者怪物箱）/ 解锁宝箱（2026-11-20）：金配色图标
			icon.frame( ItemSpriteSheet.film.get(
					c.golden || c.unlockCount > 0 ? ItemSpriteSheet.GOLDEN_CHEST : ItemSpriteSheet.CHEST ) );
			cx = chestL() + c.nx * (chestR() - chestL());
			cy = chestT() + c.ny * (chestB() - chestT());
			place();
		}

		float half() {
			return icon.width * CHEST_SCALE / 2f;
		}

		/** 挪到 (x,y) 并夹进活动范围；漂浮只影响画出来的位置，不影响 cx/cy */
		private void moveTo( float x, float y ) {
			cx = Math.max( chestL(), Math.min( chestR(), x ) );
			cy = Math.max( chestT(), Math.min( chestB(), y ) );
			place();
		}

		/** 松手落位：比例坐标写回存档 */
		private void commit() {
			float w = chestR() - chestL(), h = chestB() - chestT();
			GardenData.moveChest( index,
					w <= 0f ? 0.5f : (cx - chestL()) / w,
					h <= 0f ? 0.5f : (cy - chestT()) / h );
		}

		/** 按当前 cx/cy + 漂浮相位摆好图标（缩放绕中心，跟 placeCentered 一样） */
		private void place() {
			icon.scale.set( CHEST_SCALE * pop );
			icon.origin.set( icon.width / 2f, icon.height / 2f );
			icon.x = Math.round( cx - icon.width / 2f );
			icon.y = Math.round( cy - icon.height / 2f
					+ (float)Math.sin( bob / CHEST_BOB_T * Math.PI * 2 ) * CHEST_BOB );
		}

		@Override
		public void update() {
			super.update();
			bob += Game.elapsed;
			place();
		}
	}

	// ── 箱子掉落物（2026-10-10 观察者怪物箱）────────────

	/** 掉落图标缩放 / 上下漂浮的幅度与周期(秒)（CHEST_ 前缀：与「地上的种子堆」那套区分） */
	private static final float CHEST_DROP_SCALE = 2.0f, CHEST_DROP_BOB = 2f, CHEST_DROP_BOB_T = 1.6f;

	/** 花园里的箱子掉落物图标（与 GardenData.pendingDrops 对齐） */
	private final ArrayList<ChestDropIcon> chestDropIcons = new ArrayList<>();
	/** 放大演出层（同一时刻只允许一个） */
	private Group dropReveal = null;

	/** 让箱子掉落物图标数量和待处理列表对齐：处理完的拆掉、新出现的补上 */
	private void syncChestDrops() {
		if (chestLayer == null) return;
		for (int i = chestDropIcons.size() - 1; i >= 0; i--) {
			ChestDropIcon ic = chestDropIcons.get( i );
			if (!GardenData.pendingDrops().contains( ic.drop )) {
				chestLayer.erase( ic );
				ic.destroy();
				chestDropIcons.remove( i );
			}
		}
		for (GardenData.PendingDrop pd : GardenData.pendingDrops()) {
			boolean has = false;
			for (ChestDropIcon ic : chestDropIcons) {
				if (ic.drop == pd) { has = true; break; }
			}
			if (!has) {
				ChestDropIcon ic = new ChestDropIcon( pd );
				chestLayer.add( ic );
				chestDropIcons.add( ic );
			}
		}
	}

	/**
	 * 花园里一件待处理的掉落物：小方框 + 黑色描边 + 怪物贴图，点击播放放大演出；
	 * 演出结束后才入账（怪物 → 种子进背包；陷阱 → 直接解锁）。
	 */
	private class ChestDropIcon extends Button {

		final GardenData.PendingDrop drop;
		private final Image icon;
		private final ColorBlock[] frame;   //黑描边（上下左右各 1px）
		private float bob = Random.Float( CHEST_DROP_BOB_T );
		private float cx, cy;

		ChestDropIcon( GardenData.PendingDrop pd ) {
			super();
			this.drop = pd;

			frame = new ColorBlock[4];
			for (int i = 0; i < 4; i++) {
				frame[i] = new ColorBlock( 1, 1, 0x000000FF );
				add( frame[i] );
			}

			icon = new Image( Assets.Sprites.ITEMS );
			if (!applyMobIcon( icon, pd.id )) {
				icon.texture( Assets.Sprites.ITEMS );
				icon.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.SOMETHING ) );
			}
			icon.scale.set( CHEST_DROP_SCALE );
			add( icon );

			//比例坐标 → 场景坐标（与箱子同一套夹取范围）
			cx = chestL() + Math.max( 0f, Math.min( 1f, pd.nx ) ) * (chestR() - chestL());
			cy = chestT() + Math.max( 0f, Math.min( 1f, pd.ny ) ) * (chestB() - chestT());
			place();

			setRect( cx - 16f, cy - 16f, 32f, 32f );   //点击区（比图标略大，好点）
		}

		/** 摆图标与黑框（漂浮只影响画出来的位置） */
		private void place() {
			float half = 16f * CHEST_DROP_SCALE / 2f + 2f;
			float yy = cy + (float)Math.sin( bob / CHEST_DROP_BOB_T * Math.PI * 2 ) * CHEST_DROP_BOB;
			icon.origin.set( icon.width / 2f, icon.height / 2f );
			icon.x = Math.round( cx - icon.width / 2f );
			icon.y = Math.round( yy - icon.height / 2f );
			frame[0].x = Math.round( cx - half ); frame[0].y = Math.round( yy - half );
			frame[0].size( half * 2f, 1 );
			frame[1].x = Math.round( cx - half ); frame[1].y = Math.round( yy + half - 1f );
			frame[1].size( half * 2f, 1 );
			frame[2].x = Math.round( cx - half ); frame[2].y = Math.round( yy - half );
			frame[2].size( 1, half * 2f );
			frame[3].x = Math.round( cx + half - 1f ); frame[3].y = Math.round( yy - half );
			frame[3].size( 1, half * 2f );
		}

		@Override
		public void update() {
			super.update();
			bob += Game.elapsed;
			place();
		}

		@Override
		protected void onClick() {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			openDropReveal( drop );
		}
	}

	/** 点掉落图标：打开放大演出（同一时刻只允许一个） */
	private void openDropReveal( final GardenData.PendingDrop pd ) {
		if (dropReveal != null) return;
		final com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.byId( pd.id );
		if (d == null) {
			//脏数据：直接清掉，别卡住
			GardenData.removePendingDrop( pd );
			syncChestDrops();
			return;
		}
		dropReveal = new MobDropReveal( d, new Runnable() {
			public void run() {
				Group layer = dropReveal;
				dropReveal = null;
				closeLayer( layer );
				settleDrop( pd );
			}
		} );
		add( dropReveal );
	}

	/**
	 * 掉落放大演出（玩家口径 2026-10-10）：怪物贴图放大到屏幕中央，
	 * 名字 + 品级光效（白/绿/蓝/紫），点击任意位置退出。
	 */
	private class MobDropReveal extends Group {

		private static final float BIG_SCALE = 7f;

		private final Image big;
		private final ColorBlock glow;
		private final RenderedTextBlock name, tierText, hint;
		private final float bigCy;
		/** 出现时从小放大的进度（0→1） */
		private float pop = 0f;

		MobDropReveal( final com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d,
		               final Runnable onDone ) {

			//全屏遮罩
			ColorBlock scrim = new ColorBlock( W, H, 0xCC000000 );
			add( scrim );

			bigCy = H / 2f - 16f;

			//品级光晕：怪物贴图后面一块品级色的柔光块
			float gs = 16 * BIG_SCALE + 24f;
			glow = new ColorBlock( gs, gs, 0xFFFFFFFF );
			glow.hardlight( d.tier.color );
			glow.alpha( 0.22f );
			glow.x = Math.round( W / 2f - gs / 2f );
			glow.y = Math.round( bigCy - gs / 2f );
			add( glow );

			//大图（怪物贴图第一帧）
			big = new Image( Assets.Sprites.ITEMS );
			if (!applyMobIcon( big, d.id() )) {
				big.texture( Assets.Sprites.ITEMS );
				big.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.SOMETHING ) );
			}
			big.origin.set( big.width / 2f, big.height / 2f );
			big.x = Math.round( W / 2f - big.width / 2f );
			big.y = Math.round( bigCy - big.height / 2f );
			add( big );

			//名字 + 品级 + 提示
			name = renderTextBlock( 10 );
			name.text( d.name, 140 );
			name.hardlight( 0xFFFFFF );
			name.setPos( align( W / 2f - name.width() / 2f ), align( H / 2f + 44f ) );
			add( name );

			tierText = renderTextBlock( 8 );
			tierText.text( "【" + d.tier.label + "】" + (d.trap ? "陷阱" : "怪物"), 140 );
			tierText.hardlight( d.tier.color );
			tierText.setPos( align( W / 2f - tierText.width() / 2f ), align( name.bottom() + 6f ) );
			add( tierText );

			hint = renderTextBlock( 7 );
			hint.text( "点击任意位置继续", 140 );
			hint.hardlight( 0x888888 );
			hint.setPos( align( W / 2f - hint.width() / 2f ), align( tierText.bottom() + 20f ) );
			add( hint );

			//点击任意位置退出（全屏按钮，后加的子项优先级更高）
			Button anywhere = new Button() {
				@Override
				protected void onClick() {
					onDone.run();
				}
			};
			anywhere.setRect( 0, 0, W, H );
			add( anywhere );

			big.scale.set( BIG_SCALE * 0.3f );
		}

		@Override
		public void update() {
			super.update();
			if (pop < 1f) {
				//出现动画：0.2 秒左右从 30% 弹到 100%
				pop = Math.min( 1f, pop + Game.elapsed * 5f );
				float s = BIG_SCALE * (0.3f + 0.7f * pop);
				big.scale.set( s );
				big.x = Math.round( W / 2f - big.width / 2f );
				big.y = Math.round( bigCy - big.height / 2f );
				glow.alpha( 0.22f * pop );
			}
		}
	}

	/**
	 * 掉落物入账（演出结束后调用）：
	 * 怪物 → 一颗怪物种子进背包（背包满就留在原地，图标不消失，清出空格再点）；
	 * 陷阱 → 直接解锁（2026-11-02：首领强化 / 反能已改成箱子解锁，这两条只能靠这个入口拿到）。
	 */
	private void settleDrop( final GardenData.PendingDrop pd ) {
		com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.byId( pd.id );
		if (d == null) {
			GardenData.removePendingDrop( pd );
			syncChestDrops();
			return;
		}

		if (d.trap) {
			boolean was = com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock.isUnlocked( d.clazz );
			com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock.unlock( d.clazz );
			GardenData.removePendingDrop( pd );
			syncChestDrops();
			//2026-11-02：陷阱解锁现在是真实进度（不再是占位），立刻落盘，
			//免得玩家开箱解锁后没退出花园就被杀，重启后又要重新开箱。
			if (!was) {
				com.shatteredpixel.shatteredpixeldungeon.MetaProgress.saveGlobal( true );
			}
			tip( was ? (d.name + " 已经解锁过了")
					: ("解锁了陷阱：" + d.name + "（" + d.tier.label + "）！") );
			return;
		}

		GardenData.Stack st = new GardenData.Stack();
		st.mobSeed = d.id();
		st.count = 1;
		if (GardenData.bagAdd( st )) {
			GardenData.removePendingDrop( pd );
			syncChestDrops();
			refreshAll();
			//「缩小飞入背包」：用怪物贴图从屏幕中央飞向背包键
			Image ic = new Image( Assets.Sprites.ITEMS );
			if (!applyMobIcon( ic, d.id() )) {
				ic.texture( Assets.Sprites.ITEMS );
				ic.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.SOMETHING ) );
			}
			fx.add( new SeedFly( W / 2f, H / 2f, new Image[]{ ic }, FlyTo.BAG, 0f ) );
			tip( d.name + " 的种子已放进背包（种在花园地块上，成熟后收获解锁）" );
		} else {
			tip( "背包满了：" + d.name + " 的种子先留在原地，清出背包空格再点它" );
		}
	}

	/** 箱子里的东西列成几行（露水一行 + 每样种子一行）；什么都没有给一句「空箱子」 */
	private ArrayList<String> chestLines( int dew, ArrayList<GardenData.Stack> items ) {
		ArrayList<String> lines = new ArrayList<>();
		if (dew > 0) {
			lines.add( Messages.get( this, "chest_line_dew", dew ) );
		}
		if (items != null) {
			for (GardenData.Stack st : items) {
				if (st == null || st.plant == null || st.count <= 0) continue;
				lines.add( Messages.get( this, "chest_line_seed", st.plant.displayName(), st.count ) );
			}
		}
		if (lines.isEmpty()) {
			lines.add( Messages.get( this, "chest_line_empty" ) );
		}
		return lines;
	}

	/** 这几叠种子按「基础价一半」卖掉能换多少金币（口径和 {@link GardenData#depositReward} 一致） */
	private static int soldGold( ArrayList<GardenData.Stack> sell ) {
		int gold = 0;
		for (GardenData.Stack st : sell) {
			gold += st.count * (st.plant.seedPrice() / 2);
		}
		return gold;
	}

	private void openChestMenu( int index ) {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		closeChestMenu();
		if (GardenData.chest( index ) == null) return;
		chestMenu = new ChestMenu( index );
		add( chestMenu );
	}

	private void closeChestMenu() {
		if (chestMenu == null) return;
		closeLayer( chestMenu );
		chestMenu = null;
	}

	/** 弹确认框（同时只会有一个：新的先把旧的收掉） */
	private void confirm( String msg, Runnable onYes ) {
		closeConfirm();
		confirmDialog = new ConfirmDialog( msg, onYes );
		add( confirmDialog );
	}

	private void closeConfirm() {
		if (confirmDialog == null) return;
		closeLayer( confirmDialog );
		confirmDialog = null;
	}

	/**
	 * 开箱：先算出「有哪些东西会白损失」，有才问一句，玩家点头了才真开。
	 * <p>
	 * 两件事会损失：露水袋满了 → 多出来的露水直接没；背包满了 → 装不下的种子按半价卖给商人。
	 * 白给的东西也得玩家自己点头，不能替他做主。
	 */
	private void openChestAt( final int index ) {
		GardenData.Chest c = GardenData.chest( index );
		if (c == null) return;

		final ArrayList<GardenData.Stack> overflow = new ArrayList<>();
		GardenData.splitFitting( c.items, overflow );   //先干跑一遍：这里不动任何东西

		int waste = GardenData.dewWaste( c.dew );
		if (overflow.isEmpty() && waste <= 0) {
			applyChest( index, overflow );   //都装得下：直接开
			return;
		}
		confirm( warnText( waste, overflow ), new Runnable() {
			@Override
			public void run() {
				applyChest( index, overflow );
			}
		} );
	}

	/** 「会损失什么」那几句话拼成一段（露水 / 种子各一条，最后一句问「确定吗」） */
	private String warnText( int dewWaste, ArrayList<GardenData.Stack> sell ) {
		String msg = "";
		if (dewWaste > 0) {
			msg = Messages.get( this, "chest_warn_dew", dewWaste );
		}
		if (!sell.isEmpty()) {
			String line = Messages.get( this, "chest_warn_bag", soldGold( sell ) );
			msg += (msg.isEmpty() ? "" : "\n") + line;
		}
		return msg + (msg.isEmpty() ? "" : "\n") + Messages.get( this, "chest_warn_ask" );
	}

	/**
	 * 真开箱：入账 + 演动画 + 报数。
	 * <p>
	 * 动画分两路：露水（水滴图标）飞进露水条、能装下的种子飞向背包键，
	 * {@code sell} 里那几叠飞向商人——落定那一下商人鼓起来、播成交音。
	 */
	private void applyChest( final int index, ArrayList<GardenData.Stack> sell ) {
		GardenData.Chest c = GardenData.chest( index );
		if (c == null) return;

		//2026-10-10 观察者怪物箱：开箱这一刻掷一次怪物/陷阱掉落（只掷一次；命中的话在花园里留下待处理图标）
		boolean unlockChest = c.unlockCount > 0;
		if (!unlockChest){
			GardenData.rollChestDrop( index );
		}

		//2026-11-20 家园解锁：解锁宝箱按额度解锁；普通/金箱按 5%/25% 独立判定
		int unlockQuota = GardenData.consumeUnlock( index );
		boolean golden = c.golden;
		ArrayList<Class<?>> unlocked = new ArrayList<>();
		if (unlockQuota > 0){
			unlocked.addAll( com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks
					.unlockRandom( unlockQuota ) );
		} else if (Random.Float() < (golden ? 0.25f : 0.05f)){
			unlocked.addAll( com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks
					.unlockRandom( 1 ) );
		}
		if (!unlocked.isEmpty()){
			com.shatteredpixel.shatteredpixeldungeon.home.HomeData.saveNow();
		}

		//先把要飞的东西抄下来：openChest 会把箱子拆了，之后再问它就没有了
		int dew = c.dew;
		ArrayList<GardenData.Stack> fly = new ArrayList<>();
		for (GardenData.Stack st : c.items) {
			if (!sell.contains( st ) && !fly.contains( st )) fly.add( st );
		}
		float sx = chestIcons.get( index ).cx, sy = chestIcons.get( index ).cy;

		int gained = GardenData.openChest( index, sell );
		syncChests();     //箱子可能已经空了、拆掉了
		syncChestDrops();  //刚掷出的掉落物图标补出来
		refreshAll();

		if (dew > 0 && gained > 0) {
			//按实际到账的量给水滴图标；白扔的那部分不飞（它本来就没进袋子）
			fx.add( new SeedFly( sx, sy, dewSprites( gained ), FlyTo.DEW, 0f ) );
		}

		//一叠飞一趟，错开 0.12 秒起飞
		float delay = 0.12f;
		for (GardenData.Stack st : fly) {
			fx.add( new SeedFly( sx, sy, seedIcons( st ), FlyTo.BAG, delay ) );
			delay += 0.12f;
		}
		for (GardenData.Stack st : sell) {
			fx.add( new SeedFly( sx, sy, seedIcons( st ), FlyTo.MERCHANT, delay ) );
			delay += 0.12f;
		}
		reportTake( gained, soldGold( sell ) );

		if (!unlocked.isEmpty()){
			tip( Messages.get( this, "unlock_notice",
					com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks.namesOf( unlocked ) ) );
		}
	}

	/** 一叠种子 → 飞行用的图标数组（最多 3 个，多了会飞出屏幕） */
	private static GardenPlant[] seedIcons( GardenData.Stack st ) {
		int n = Math.max( 1, Math.min( 3, st.count ) );
		GardenPlant[] plants = new GardenPlant[n];
		for (int i = 0; i < n; i++) {
			plants[i] = st.plant;
		}
		return plants;
	}

	/** 到账 n 点露水 → 飞行用的水滴图标数组（同样最多 3 个） */
	private static int[] dewSprites( int n ) {
		int[] sprites = new int[Math.max( 1, Math.min( 3, n) )];
		for (int i = 0; i < sprites.length; i++) {
			sprites[i] = ItemSpriteSheet.DEWDROP;
		}
		return sprites;
	}

	/** 收完报个数：露水 / 金币各报各的，都没有就只说一句「收了」 */
	private void reportTake( int dew, int gold ) {
		if (dew > 0 && gold > 0) {
			tip( Messages.get( this, "chest_opened_both", dew, gold ) );
		} else if (dew > 0) {
			tip( Messages.get( this, "chest_opened_dew", dew ) );
		} else if (gold > 0) {
			tip( Messages.get( this, "chest_opened_gold", gold ) );
		} else {
			tip( Messages.get( this, "chest_opened" ) );
		}
	}

	/**
	 * 赠送箱子：整个箱子（露水 + 所有种子）打包成一串箱子码，箱子当场消失、码进剪贴板。
	 * <p>
	 * 和送种子一个道理，发码这一端也立刻记账：本档从此拒收这串码，
	 * 不然送出去的箱子能靠「导入交易」原样收回来，白赚一个箱子。
	 */
	private void giftChest( int index ) {
		GardenData.Chest c = GardenData.chest( index );
		if (c == null) return;

		//清单要在拆箱子之前列好：兑换码弹窗上要写清送出去的是什么
		ArrayList<String> lines = chestLines( c.dew, c.items );
		String code = chestCode( c );

		GardenData.markTradeCodeUsed( code );
		GardenData.takeChest( index );
		Gdx.app.getClipboard().setContents( code );
		//礼物系统：箱子码是公开码，记一条「我送出去的」（用箱子清单当详情）
		GardenData.addSentRecord( "", joinLines( lines ) );
		syncChests();
		refreshAll();
		Sample.INSTANCE.play( Assets.Sounds.ITEM );

		tip( Messages.get( this, "trade_copied" ) );
		add( tradeDialog = new TradeDialog(
				Messages.get( this, "chest_gift_title" ),
				Messages.get( this, "chest_gift_info" ),
				lines, code ) );
	}

	/** 把一个箱子编成箱子码：露水 + 最多 SLOTS 种种子（花园一共就 12 种，不会截断） */
	private static String chestCode( GardenData.Chest c ) {
		int n = Math.min( SeedTrade.ChestTrade.SLOTS, c.items.size() );
		GardenPlant[] plants = new GardenPlant[n];
		int[] counts = new int[n];
		for (int i = 0; i < n; i++) {
			plants[i] = c.items.get(i).plant;
			counts[i] = c.items.get(i).count;
		}
		return new SeedTrade.ChestTrade( c.dew, plants, counts, GardenData.playerName() ).encode();
	}

	/**
	 * 收下箱子码：露水进露水袋、种子进背包——<b>不摆箱子</b>（礼物是收下就入账的）。
	 * <p>
	 * 装不下 / 露水满了的处理跟开箱完全一样：问一句，点头了才折半价卖给商人。
	 */
	private void receiveChest( final String code, final SeedTrade.ChestTrade t ) {
		if (t.expired()) {
			tip( Messages.get( this, "trade_import_expired" ) );
			return;
		}
		if (GardenData.tradeCodeUsed( code )) {
			tip( Messages.get( this, "trade_import_used" ) );
			return;
		}

		final ArrayList<GardenData.Stack> seeds = new ArrayList<>();
		for (int i = 0; i < t.plants.length; i++) {
			GardenData.Stack st = new GardenData.Stack();
			st.plant = t.plants[i];
			st.count = t.counts[i];
			st.gift = true;   //收到的礼物：不能再转送（2026-11-03）
			seeds.add( st );
		}

		final ArrayList<GardenData.Stack> overflow = new ArrayList<>();
		GardenData.splitFitting( seeds, overflow );

		Runnable go = new Runnable() {
			@Override
			public void run() {
				depositChest( code, t.dew, seeds, overflow, t.name );
			}
		};

		int waste = GardenData.dewWaste( t.dew );
		if (overflow.isEmpty() && waste <= 0) {
			go.run();
			return;
		}
		confirm( warnText( waste, overflow ), go );
	}

	/** 箱子码真正入账：走和开箱同一段逻辑（{@link GardenData#depositReward}），收完把码记成已用 */
	private void depositChest( String code, int dew, ArrayList<GardenData.Stack> seeds,
			ArrayList<GardenData.Stack> sell, String sender ) {
		ArrayList<GardenData.Stack> stay = new ArrayList<>();
		int gained = GardenData.depositReward( dew, seeds, sell, stay );
		GardenData.markTradeCodeUsed( code );   //收下了才算用掉
		//礼物系统：记一条「我收到的礼物」（用箱子清单当详情）
		GardenData.addRecvRecord( sender, joinLines( chestLines( dew, seeds ) ) );

		//从「导入交易」那键起飞，方向看得明白
		float sx = centerX( importBtn ), sy = centerY( importBtn );
		if (gained > 0) {
			fx.add( new SeedFly( sx, sy, dewSprites( gained ), FlyTo.DEW, 0f ) );
		}
		float delay = 0.12f;
		for (GardenData.Stack st : seeds) {
			if (sell.contains( st )) continue;
			fx.add( new SeedFly( sx, sy, seedIcons( st ), FlyTo.BAG, delay ) );
			delay += 0.12f;
		}
		for (GardenData.Stack st : sell) {
			fx.add( new SeedFly( sx, sy, seedIcons( st ), FlyTo.MERCHANT, delay ) );
			delay += 0.12f;
		}

		refreshAll();
		reportTake( gained, soldGold( sell ) );
	}

	/** 点奖励箱弹的小面板：列清里面的东西 + 开启 / 赠送 / 关闭 */
	private class ChestMenu extends Group {

		private static final float PW = 104f, BTN_H = 16f;

		ChestMenu( final int index ) {
			super();
			GardenData.Chest chest = GardenData.chest( index );
			if (chest == null) return;

			//全屏拦截层先放：外面点一下就取消。自己人后加、派发更靠前，照样点得到
			Button outside = new Button() {
				@Override
				protected void onClick() {
					closeChestMenu();
				}
			};
			outside.setRect( 0, 0, W, H );
			add( outside );

			final float pw = sheetWidth( PW );

			RenderedTextBlock title = renderTextBlock( 8 );
			title.hardlight( palette.text );
			title.text( Messages.get( GardenScene.this, "chest_title" ) );

			ArrayList<String> lines = chestLines( chest.dew, chest.items );
			RenderedTextBlock[] body = new RenderedTextBlock[lines.size()];
			for (int i = 0; i < lines.size(); i++) {
				RenderedTextBlock t = renderTextBlock( 7 );
				t.hardlight( 0xF0D040 );
				t.text( lines.get(i), (int)pw - 12 );
				body[i] = t;
			}

			float ph = 6 + title.height() + 3;
			for (RenderedTextBlock t : body) ph += t.height() + 1;
			ph += 5 + 3 * (BTN_H + 3) - 3 + 6;

			//面板贴着箱子摆：默认在箱子上面，上面放不下就掉到下面，再统一夹进屏内
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			float y = py + 6;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			sheet.add( title );
			y += title.height() + 3;
			for (RenderedTextBlock t : body) {
				t.setPos( align( px + (pw - t.width()) / 2f ), y );
				sheet.add( t );
				y += t.height() + 1;
			}
			y += 5;

			sheet.add( menuBtn( Messages.get( GardenScene.this, "chest_open" ), px, pw, y, new Runnable() {
				@Override
				public void run() {
					openChestAt( index );
				}
			} ) );
			y += BTN_H + 3;
			sheet.add( menuBtn( Messages.get( GardenScene.this, "chest_gift" ), px, pw, y, new Runnable() {
				@Override
				public void run() {
					giftChest( index );
				}
			} ) );
			y += BTN_H + 3;
			//关闭只是收面板，收面板这件事 menuBtn 自己已经做了
			sheet.add( menuBtn( Messages.get( GardenScene.this, "chest_close" ), px, pw, y, new Runnable() {
				@Override
				public void run() { }
			} ) );
		}

		/** 面板上的一行键：按下先收掉面板，再跑动作（动作里可能又要弹确认框 / 兑换码） */
		private StyledButton menuBtn( String text, float panelX, float panelW, float y, final Runnable action ) {
			StyledButton b = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, text ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeChestMenu();
					action.run();
				}
			};
			b.setSize( (int)(panelW - 12), (int)BTN_H );
			b.setPos( align( panelX + 6 ), align( y ) );
			return b;
		}
	}

	/** 确认框：一段正文 + 确定 / 取消。只在「有东西会白损失」时才弹 */
	private class ConfirmDialog extends Group {

		private static final float PW = 180f, BTN_H = 18f;

		ConfirmDialog( String msg, final Runnable onYes ) {
			super();

			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			final float pw = sheetWidth( PW );

			RenderedTextBlock body = renderTextBlock( 8 );
			body.hardlight( 0xFFFFFF );
			body.text( msg, (int)pw - 16 );

			float ph = 8 + body.height() + 8 + BTN_H + 8;
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			body.setPos( align( px + (pw - body.width()) / 2f ), py + 8 );
			sheet.add( body );

			final float half = (pw - 24) / 2f;
			StyledButton yes = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.this, "chest_yes" ) ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeConfirm();     //先收框：动作里要飞东西，别被这层遮着
					onYes.run();
				}
			};
			yes.setSize( (int)half, (int)BTN_H );
			yes.setPos( align( px + 8 ), align( py + ph - 8 - BTN_H ) );
			sheet.add( yes );

			StyledButton no = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.this, "chest_no" ) ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeConfirm();
				}
			};
			no.setSize( (int)half, (int)BTN_H );
			no.setPos( align( px + 16 + half ), align( py + ph - 8 - BTN_H ) );
			sheet.add( no );
		}
	}

	//******************************** 地上的种子堆 ********************************

	/** 掉落物图标放大倍率（比飞行那种小一档，别盖住整块地） */
	private static final float DROP_SCALE = 1.25f;

	/**
	 * 浇水层数角标的露水图标倍率（露水贴图 10×9）。
	 * <p>
	 * 跟地块边长走，不是固定值：地块 32px 以上是 1 倍（桌面版原样，那块小牌正好），
	 * 窄屏（手机）地块只有 16px 时缩到 0.7 倍——固定 1 倍的话 10px 的牌会顶掉大半个格子，
	 * 看着就是「手机版太大」。在 {@code create} 里按 {@code plot} 算好。
	 */
	private float dewBadgeScale = 1f;

	/** 建掉落图层：农田之后、奖励箱之前——掉落物压在农田上，箱子压在掉落物上 */
	private void buildDrops() {
		dropLayer = new Group();
		add( dropLayer );
		syncDrops();
	}

	/**
	 * 地上有几堆就画几个图标，并把下标重贴一遍。
	 * <p>
	 * 和奖励箱一样：堆是「捡一个少一个」的，前面的没了后面全体前移，所以下标每次都要重贴，
	 * 不能只在新建的时候贴一次。顺带靠 {@link GardenData#drops()} 把过期的堆清掉。
	 */
	private void syncDrops() {
		if (dropLayer == null) return;

		ArrayList<GardenData.Drop> ds = GardenData.drops();
		while (dropIcons.size() > ds.size()) {
			DropIcon d = dropIcons.remove( dropIcons.size() - 1 );
			dropLayer.erase( d );
			d.destroy();
		}
		while (dropIcons.size() < ds.size()) {
			DropIcon d = new DropIcon();
			dropLayer.add( d );
			dropIcons.add( d );
		}
		for (int i = 0; i < ds.size(); i++) {
			dropIcons.get( i ).bind( i, ds.get( i ) );
		}
	}

	/**
	 * 地上的一堆种子：摆在它掉的那一格的右下角，点一下捡走。
	 * <p>
	 * 刻意不占满整格、也不改地块状态：那格照样能种东西，这堆只是「顺手点一下」的收获。
	 */
	private class DropIcon extends Button {

		/** 堆的序号（存档里的下标），捡走后会被 {@link #bind} 重贴 */
		int index;
		Image icon;
		RenderedTextBlock num;

		DropIcon() {
			super();
			icon = new Image( Assets.Sprites.ITEMS );
			icon.scale.set( DROP_SCALE );
			add( icon );
			num = renderTextBlock( 6 );
			num.hardlight( 0xFFFFFF );
			add( num );
		}

		void bind( int i, GardenData.Drop d ) {
			index = i;
			//种子堆画种子图标、道具堆画道具图标（2026-10-08 起掉落堆也支持道具）
			icon.frame( ItemSpriteSheet.film.get( d.plant != null ? d.plant.seedSprite : d.item.sprite ) );
			num.text( String.valueOf( d.count ) );
			PlotCell c = cells[d.plot];
			float s = 16f * DROP_SCALE;
			//标在格子右下角（x/y 是 protected，跨实例只能走 right()/bottom()）
			setRect( c.right() - s - 1, c.bottom() - s - 1, s, s );
		}

		@Override
		protected void layout() {
			super.layout();
			placeCentered( icon, centerX(), centerY() );
			num.setPos( align( right() - num.width() ), align( bottom() - num.height() ) );
		}

		@Override
		protected void onClick() {
			ArrayList<GardenData.Drop> ds = GardenData.drops();
			if (index < 0 || index >= ds.size()) {
				syncDrops();   //存档变了（别处捡走/过期）：先对齐再说
				return;
			}
			GardenData.Drop d = ds.get( index );
			if (!GardenData.pickDrop( index )) {
				tip( Messages.get( GardenScene.this, "weed_pick_full" ) );
				return;
			}
			//获得音由 SeedFly 落地那一下出，别在这儿先播一遍
			if (d.plant != null) {
				fx.add( new SeedFly( centerX(), centerY(), new GardenPlant[]{ d.plant }, FlyTo.BAG, 0f ) );
			} else {
				fx.add( new SeedFly( centerX(), centerY(), new int[]{ d.item.sprite }, FlyTo.BAG, 0f ) );
			}
			refreshAll();
		}
	}

	//******************************** 雨天（雨天天赋）********************************

	/** 建雨图层：农田之后、奖励箱之前——雨盖在农田上，底栏和面板仍压在雨上 */
	private void buildRain() {
		rainLayer = new Group();
		add( rainLayer );
		//云先建、而且常驻：它在雨幕（暗罩 + 雨丝）之下，这样雨丝是打在云的前面的；
		//雨停了不拆它，让 alpha 自己淡回去（拆了就得给「正在淡出」单开一套状态）
		clouds = new Clouds();
		rainLayer.add( clouds );
		syncRain();
	}

	/** 对齐雨幕的开合与地上露珠的数量（跟每秒的刷新一起走，不值当每帧算） */
	private void syncRain() {
		if (rainLayer == null) return;

		boolean on = GardenData.raining();
		if (on && rain == null) {
			rain = new Rain();
			rainLayer.add( rain );
		}
		//雨停不是「啪」一下藏掉：雨粒落完、暗罩淡回去（见 Rain.setOn / Rain.update）
		if (rain != null) rain.setOn( on );
		if (clouds != null) clouds.target = on ? 1f : 0f;

		//BGM 压到 75%：每秒重设一次，这样中途去设置页改了音量也能跟上
		float musicVol = SPDSettings.musicVol() * SPDSettings.musicVol() / 100f;
		Music.INSTANCE.volume( musicVol * (on ? RAIN_MUSIC_DUCK : 1f) );
		syncRainAudio( on );

		int left = GardenData.rainLeft();
		while (rainDews.size() > left) {
			RainDew d = rainDews.remove( rainDews.size() - 1 );
			rainLayer.erase( d );
			d.destroy();
		}
		while (rainDews.size() < left) {
			RainDew d = new RainDew( rainDews.size() );
			rainLayer.add( d );
			rainDews.add( d );
		}
	}

	/**
	 * 雨声的开与关。
	 * <p>
	 * 只在「正在下雨 + 游戏没被暂停」时响：{@link Music#paused()} 是 BGM 的暂停状态，
	 * 桌面版切出窗口、安卓切后台时它会被置上——跟着它走，雨声就不会在后台一直响
	 * （本场景的 update 在那种时候根本不跑，等不到下一拍去关）。
	 * <p>
	 * 音量和 BGM 一样每次重算（音效滑条改了音量要能跟上），所以这里每拍重设一遍。
	 */
	private void syncRainAudio( boolean raining ) {
		boolean want = raining && !Music.INSTANCE.paused();
		if (want && rainAudio == null) {
			//雨声属于扩展音乐资源包；未安装时不播放（原版没有对应环境音）
			com.badlogic.gdx.files.FileHandle rain = com.watabou.utils.MusicPack.resolve( Assets.Music.RAIN_AMBIENCE );
			if (rain != null) {
				rainAudio = Gdx.audio.newMusic( rain );
				rainAudio.setLooping( true );
			}
		}
		if (rainAudio == null) return;
		rainAudio.setVolume( SPDSettings.SFXVol() * SPDSettings.SFXVol() / 100f * RAIN_AUDIO_VOL );
		if (want) {
			if (!rainAudio.isPlaying()) rainAudio.play();
		} else if (rainAudio.isPlaying()) {
			rainAudio.pause();
		}
	}

	/**
	 * 乌云带：两张横向无缝的云图首尾相接，慢慢往左飘；整体 alpha 跟着 {@link #target} 淡入淡出。
	 * <p>
	 * 云图是 256x64 的一张，靠「同一个 x 处放两张、出左边就绕回右边」平铺，
	 * 所以只要盖住屏幕宽度就能无限滚下去，不必整屏铺满。
	 */
	private class Clouds extends Group {

		/** 目标 alpha：下雨 1、雨停 0（由 syncRain 每拍设置） */
		private float target = 0f;
		private float alpha = 0f;
		private final Image[] tiles;
		private final float tileW;
		private float driftX = 0f;

		Clouds() {
			//云只占上半截天空，压在草线上，看着像从地平线那头压过来
			float cloudH = skyH * 0.5f;
			tileW = cloudH * 4f;   //云图 256x64 = 4:1
			int n = (int)Math.ceil( W / tileW ) + 1;
			tiles = new Image[n];
			for (int i = 0; i < n; i++) {
				Image t = new Image( TitleSkin.gardenClouds( MetaProgress.titleSkin() ) );
				t.scale.set( tileW / t.width, cloudH / t.height );
				t.y = skyH - cloudH;
				t.alpha( 0f );
				tiles[i] = t;
				add( t );
			}
			layoutTiles();
		}

		@Override
		public void update() {
			super.update();
			if (alpha != target) {
				float step = CLOUD_FADE * Game.elapsed;
				alpha = (Math.abs( target - alpha ) <= step) ? target : alpha + Math.signum( target - alpha ) * step;
				for (Image t : tiles) t.alpha( alpha );
			}
			if (alpha <= 0f) return;   //淡完了就彻底不动，省下每帧的位移
			driftX -= CLOUD_SPEED * Game.elapsed;
			if (driftX <= -tileW) driftX += tileW;
			layoutTiles();
		}

		private void layoutTiles() {
			for (int i = 0; i < tiles.length; i++) {
				tiles[i].x = driftX + i * tileW;
			}
		}
	}

	/** 雨幕：一层暗罩 + 两层往下砸的雨（纯视觉，不是 Button，不吃点击） */
	private class Rain extends Group {

		/** 暗罩最终的浓度 */
		private static final float VEIL = 0.30f;
		/** 在屏幕上方这么高一截里生：雨是从「天上」下来的，不是凭空出现在最上一行 */
		private static final float TOP = 30f;
		/** 左右各多留一截：带风的雨会斜着飘进屏幕里，留下的这截就是它的来路 */
		private static final float EDGE = 150f;
		/** 相邻两粒的间隔（秒）：远层密、近层稀 */
		private static final float FAR_GAP = 0.010f;
		private static final float NEAR_GAP = 0.013f;

		private final ColorBlock veil;
		private final Emitter far, near;
		/** 正在下雨吗（由 {@link #setOn} 每拍设置，别直接改 visible——那样雨粒会整批一起消失） */
		private boolean on = false;
		private float veilAlpha = 0f;

		Rain() {
			//变暗：整屏压一层深蓝（天空、农田、地上的东西都在它下面；底栏、面板、奖励箱
			//建在雨图层之后，压在它上面，所以只有场景暗下去，UI 不受影响）
			veil = new ColorBlock( W, H, 0x16203A );
			veil.alpha( 0f );
			add( veil );

			far = makeEmitter( RainParticle.FAR, FAR_GAP );
			near = makeEmitter( RainParticle.NEAR, NEAR_GAP );
		}

		private Emitter makeEmitter( Emitter.Factory factory, float gap ) {
			Emitter e = new Emitter();
			e.pos( -EDGE, -TOP, W + EDGE * 2f, TOP );
			e.autoKill = false;   //雨停时留着，下一场雨接着用（雨粒自己会落完，不必拆）
			e.start( factory, gap, 0 );
			e.on = false;         //开不开由 setOn 说了算
			add( e );
			return e;
		}

		void setOn( boolean value ) {
			on = value;
			//只掐掉「还生不生」——已经在空中的雨粒落完最后一段，收得才自然
			far.on = value;
			near.on = value;
		}

		@Override
		public void update() {
			super.update();
			float target = on ? VEIL : 0f;
			if (veilAlpha != target) {
				float step = VEIL / CLOUD_FADE * Game.elapsed;
				veilAlpha = (Math.abs( target - veilAlpha ) <= step)
					? target : veilAlpha + Math.signum( target - veilAlpha ) * step;
				veil.alpha( veilAlpha );
			}
		}
	}

	/** 离线雨留在地上的一颗露珠：点一下收进水袋（+2 露水） */
	private class RainDew extends Button {

		private final Image icon;

		RainDew( int index ) {
			super();
			icon = new Image( Assets.Sprites.ITEMS );
			icon.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.DEWDROP ) );
			icon.scale.set( 1.4f );
			add( icon );

			//摊在农田上。位置按序号算一组固定的伪随机值——用真随机的话每次 syncRain
			//重建图标都会跳到别的地方；反正摆哪都能点，稳定比好看重要。
			float s = 16f * 1.4f;
			float rx = ((index * 37 + 11) % 100) / 100f;
			float ry = ((index * 61 + 29) % 100) / 100f;
			setRect( gridL + rx * Math.max( 1f, gridW - s ),
					gridT + ry * Math.max( 1f, gridH - s ), s, s );
		}

		@Override
		protected void layout() {
			super.layout();
			placeCentered( icon, centerX(), centerY() );
		}

		@Override
		protected void onClick() {
			if (!GardenData.pickRainDew()) {
				syncRain();   //存档变了（别处捡过）：先对齐
				return;
			}
			Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
			refreshAll();
			syncRain();
		}
	}

	//******************************** 种子交易 ********************************

	/**
	 * 点背包里的种子：先弹小选项框（种植 / 和玩家交易），框贴在种子格上方。
	 * <p>
	 * 只有背包会弹这一下——快捷栏保持「点一下直接拿起」，连种的时候不用多点一次。
	 */
	private void openSeedMenu( BagPanel.Slot slot ) {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		closeSeedMenu();
		seedMenu = new SeedMenu( slot );
		add( seedMenu );
	}

	private void closeSeedMenu() {
		if (seedMenu == null) return;
		closeLayer( seedMenu );
		seedMenu = null;
	}

	/**
	 * 和玩家交易：先问这格种子发给谁，再打包成交易码、码同时写进系统剪贴板。
	 * <p>
	 * 两条路：<b>专属码</b>绑一个收件人玩家码（码 24 字符），别人拿到判无效；
	 * <b>公开码</b>谁拿到都能收（老样子，16 字符）。去重表是按档存的，拦得住「同一台设备的
	 * 第二次」但拦不住转发，所以默认推荐专属码。
	 * <p>
	 * <b>先问再扣</b>：种子是发码那一刻真扣掉的（码里几颗扣几颗），所以问完人家改主意、
	 * 或者填错码取消掉，都还没动背包。
	 */
	private void openTrade( final int index ) {
		final GardenData.Stack st = GardenData.bag( index );
		if (st == null || st.plant == null || st.count <= 0) {
			return;
		}
		if (st.gift) {
			tip( Messages.get( this, "gift_no_regift" ) );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.CLICK );

		//可选数量（2026-10-08）：一格里的种子可以只发一部分；只有一颗直接进下一步
		if (st.count > 1) {
			add( new CountDialog( st.count, Messages.get( this, "seed_share_count" ), new CountCallback() {
				@Override
				public void ok( int n ) {
					startTradeChoice( index, st, n );
				}
			} ) );
		} else {
			startTradeChoice( index, st, 1 );
		}
	}

	private void startTradeChoice( final int index, final GardenData.Stack st, final int count ) {
		add( new WndOptions(
				Messages.get( this, "trade_pick_title" ),
				Messages.get( this, "trade_pick_body" ),
				Messages.get( this, "trade_pick_private" ),
				Messages.get( this, "trade_pick_public" ) ) {
			@Override
			protected void onSelect( int i ) {
				if (i == 0){
					askRecipient( index, st, count );
				} else if (i == 1){
					emitTrade( index, st, count, null );
				}
			}
		} );
	}

	/** 问收件人的玩家码：认了才发码，认不出（取消 / 抄错 / 填成自己）就什么都不做，种子还在 */
	private void askRecipient( final int index, final GardenData.Stack st, final int count ) {
		add( new WndTextInput(
				Messages.get( GardenScene.class, "trade_recipient_title" ),
				Messages.get( GardenScene.class, "trade_recipient_body" ),
				"", SeedTrade.PLAYER_CODE_LENGTH, false,
				Messages.get( GardenScene.class, "trade_recipient_ok" ),
				Messages.get( GardenScene.class, "trade_recipient_cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if (!positive || text == null){
					return;
				}
				String to = text.trim().toUpperCase();
				if (!SeedTrade.isPlayerCode( to )){
					tip( Messages.get( GardenScene.class, "trade_recipient_bad" ) );
					return;
				}
				if (to.equals( GardenData.playerCode() )){
					//发给自己的码自己收不回来（发码即记账），与其白扔不如现在就拦
					tip( Messages.get( GardenScene.class, "trade_recipient_self" ) );
					return;
				}
				emitTrade( index, st, count, to );
			}
		} );
	}

	/**
	 * 真正发码：编码、扣种子、记「这码本档作废」、进剪贴板、弹窗。
	 * <p>
	 * 发码这一端<b>也</b>记账：本档从此拒收这串码。否则扣掉的种子能靠「导入交易」原样收回来。
	 * 代价是种子发出去就收不回，没有反悔这一说。{@code to} 为 null 表示公开码。
	 */
	private void emitTrade( int index, GardenData.Stack st, int count, String to ) {
		SeedTrade trade = new SeedTrade( st.plant, count, GardenData.todayPrice( st.plant ), GardenData.playerName(), to );
		String code = trade.encode();
		//生成即作废（本档）：这一句就是堵刷种子的那道闸
		GardenData.markTradeCodeUsed( code );

		//只扣发出去的那几颗（整格发完才清格）
		st.count -= count;
		GardenData.bagPut( index, st.count > 0 ? st : null );
		//礼物系统：记一条「我送出去的」（公开码 peer 记空串，专属码记对方玩家码）
		GardenData.addSentRecord( to == null ? "" : to,
				Messages.get( this, "gift_detail", st.plant.displayName(), count ) );
		Gdx.app.getClipboard().setContents( code );
		Sample.INSTANCE.play( Assets.Sounds.ITEM );

		if (bagPanel != null) bagPanel.refresh();
		refreshAll();
		tip( Messages.get( this, "trade_copied" ) );
		add( tradeDialog = new TradeDialog(
				Messages.get( this, "trade_title" ),
				Messages.get( this, "trade_info", trade.count, trade.plant.displayName(), trade.price ),
				null, code ) );
	}

	/**
	 * 导入交易：读系统剪贴板里的交易码，解析出来就把种子飞进背包。
	 * <p>
	 * 只读剪贴板、不弹输入框——码本来就是拿来复制的。码只当天有效，跨天判过期；
	 * 导入方免费拿，不扣金币（单机游戏里金币是全档共通的，没法转给发码的人）。
	 * <p>
	 * 一个码本档只能收一次（{@link GardenData#tradeCodeUsed}）。去重表是按档存的，
	 * 所以「只能收一次」管的是同一台设备的第二次；自己发出去的码在发的那一刻就已经进了同一张表，
	 * 所以这里连自己都收不回来（见 {@link #openTrade}）。
	 * <p>
	 * 专属码还要多过一道 {@code SeedTrade#forMe}：收件人对不上就判无效，转发到群里也没用。
	 */
	private void importTrade() {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );

		String clip = Gdx.app.getClipboard().getContents();
		if (clip == null || clip.trim().isEmpty()) {
			tip( Messages.get( this, "trade_import_empty" ) );
			return;
		}

		//去重表按大写存：解码本来就忽略大小写，别让 A 码和 a 码算成两条
		String key = clip.trim().toUpperCase();

		//皮肤宝箱码（72 字符，1.5 分钟有效）：长度与其它码互不重叠，先按它解
		if (key.length() >= 72) {
			com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade skin =
					com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade.decode( key );
			if (skin != null) {
				receiveSkinChest( key, skin );
				return;
			}
		}

		//先按箱子码（48/64 字符）解，再按道具码（32 字符），最后按种子码（16/24 字符）：长度不同，不会互相认错
		SeedTrade.ChestTrade chest = SeedTrade.ChestTrade.decode( key );
		if (chest != null) {
			receiveChest( key, chest );
			return;
		}

		//道具码：花园道具分享（肥料 / 升级套件 / 雷雨符咒 / 刷新卷轴）
		ItemTrade itemTrade = ItemTrade.decode( key );
		if (itemTrade != null) {
			receiveItem( key, itemTrade );
			return;
		}

		SeedTrade t = SeedTrade.decode( key );
		if (t == null) {
			tip( Messages.get( this, "trade_import_bad" ) );
			return;
		}
		if (t.expired()) {
			tip( Messages.get( this, "trade_import_expired" ) );
			return;
		}
		//专属码：只有发码人指定的那个玩家码收得走。别人（哪怕码原样转发到群里）一律判无效——
		//去重表是按档存的，拦不住转发，这道校验才是「一个码一个人」的那道闸
		if (!t.forMe( GardenData.playerCode() )) {
			tip( Messages.get( this, "trade_import_not_mine", GardenData.playerCode() ) );
			return;
		}
		if (GardenData.tradeCodeUsed( key )) {
			tip( Messages.get( this, "trade_import_used" ) );
			return;
		}

		GardenData.Stack st = new GardenData.Stack();
		st.plant = t.plant;
		st.count = t.count;
		st.gift = true;   //收到的礼物：不能再转送（2026-11-03）
		if (!GardenData.bagAdd( st )) {
			tip( Messages.get( this, "shop_bag_full" ) );   //背包满，和商店买不下同一句
			return;
		}
		//收下入包了才算这个码用掉（上面背包满会提前 return，那种情况码还留着）
		GardenData.markTradeCodeUsed( key );
		//礼物系统：记一条「我收到的礼物」（送礼人名字为空就是匿名）
		GardenData.addRecvRecord( t.name,
				Messages.get( this, "gift_detail", t.plant.displayName(), t.count ) );

		//几颗就飞几个图标，但最多 3 个：飞行图标是按 14px 间隔铺开的，多了会飞出屏幕
		int n = Math.min( 3, t.count );
		GardenPlant[] fly = new GardenPlant[n];
		for (int i = 0; i < n; i++) {
			fly[i] = t.plant;
		}
		fx.add( new SeedFly( centerX( importBtn ), centerY( importBtn ), fly ) );

		refreshAll();
		tip( Messages.get( this, "trade_import_done", t.count, t.plant.displayName() ) );
	}

	/** 收下道具码：过期 / 已收 / 背包满三道闸，过了才入包并记账 */
	private void receiveItem( String key, ItemTrade t ) {
		if (t.expired()) {
			tip( Messages.get( this, "trade_import_expired" ) );
			return;
		}
		if (GardenData.tradeCodeUsed( key )) {
			tip( Messages.get( this, "trade_import_used" ) );
			return;
		}

		GardenData.Stack st = new GardenData.Stack();
		st.item = t.item;
		st.count = t.count;
		st.gift = true;   //收到的礼物：不能再转送（2026-11-03）
		if (!GardenData.bagAdd( st )) {
			tip( Messages.get( this, "shop_bag_full" ) );   //背包满，和商店买不下同一句
			return;
		}
		GardenData.markTradeCodeUsed( key );
		//礼物系统：记一条「我收到的礼物」
		GardenData.addRecvRecord( t.name,
				Messages.get( this, "gift_detail", t.item.displayName(), t.count ) );

		Sample.INSTANCE.play( Assets.Sounds.ITEM );
		int n = Math.min( 3, t.count );
		int[] sprites = new int[n];
		for (int i = 0; i < n; i++) {
			sprites[i] = t.item.sprite;
		}
		fx.add( new SeedFly( centerX( importBtn ), centerY( importBtn ), sprites, FlyTo.BAG, 0f ) );

		refreshAll();
		tip( Messages.get( this, "trade_import_item_done", t.count, t.item.displayName() ) );
	}

	/** 给纯色块按钮配一行居中文字（FrameButton 只认图标，文字得自己摆） */
	private RenderedTextBlock label( String text, Component btn, int size ) {
		RenderedTextBlock t = renderTextBlock( size );
		t.hardlight( 0xFFFFFF );
		t.text( text );
		CampPalette.center(t,centerX(btn),centerY(btn),btn.width()-2,btn.height()-2);
		return t;
	}

	//******************************** 礼物系统（2026-10-11）********************************

	/** 打开礼物系统面板：里面是原来的「导入交易」+ 上「我送出去的」/ 下「我收到的礼物」两块记录 */
	private void openGiftPanel() {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		add( new GiftPanel() );
	}

	/** 反作弊解锁（2026-10-29）：输入解锁码，对上就解除（被清的数据不返还） */
	private void openCheatUnlockInput( final Group panel ) {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		add( new WndTextInput(
				Messages.get( GardenScene.class, "cheat_unlock_title" ),
				Messages.get( GardenScene.class, "cheat_unlock_body", GardenData.cheatDevice() ),
				"", 24, false,
				Messages.get( GardenScene.class, "cheat_unlock_ok" ),
				Messages.get( GardenScene.class, "cheat_unlock_cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if (!positive || text == null) {
					return;
				}
				if (GardenData.unlockCheat( text )) {
					tip( Messages.get( GardenScene.class, "cheat_unlocked" ) );
					//解锁后「解锁」那一行就没了，面板得关掉重开才不会留个空位
					closeLayer( panel );
					refreshAll();
				} else {
					tip( Messages.get( GardenScene.class, "cheat_unlock_bad" ) );
				}
			}
		} );
	}

	/** 记录行里时间戳：`MM-dd HH:mm`（本地时区） */
	private static String giftTime( long ms ) {
		Calendar c = GregorianCalendar.getInstance();
		c.setTimeInMillis( ms );
		return String.format( "%02d-%02d %02d:%02d",
				c.get( Calendar.MONTH ) + 1, c.get( Calendar.DAY_OF_MONTH ),
				c.get( Calendar.HOUR_OF_DAY ), c.get( Calendar.MINUTE ) );
	}

	/** 把若干行拼成一句（顿号分隔）；不用 String.join，避开低版本 Android 的 API 限制 */
	private static String joinLines( ArrayList<String> lines ) {
		StringBuilder sb = new StringBuilder();
		for (String s : lines) {
			if (sb.length() > 0) sb.append( "、" );
			sb.append( s );
		}
		return sb.toString();
	}

	/**
	 * 礼物系统面板（面板式）：上半「我送出去的」、中间分割线、下半「我收到的礼物」，两块都能滑。
	 * <p>
	 * 记录只读展示——都存 {@link GardenData}（送出记录里公开码记「公开分享」、专属码记对方玩家码；
	 * 收到记录记送礼人名字，名字为空显示「匿名旅者」）。顶部保留原来的「导入交易」入口。
	 */
	private class GiftPanel extends Group {

		/** 每条记录两行（对方+时间 / 详情）的行高 */
		private static final float ROW_H = 20f;
		private static final float BTN_H = 19f;
		/** 中间分割线颜色（半透白） */
		private static final int DIVIDER = 0x33FFFFFF;

		GiftPanel() {
			super();
			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			float pw = sheetWidth( 246f );
			float ph=Math.min(sheetHeight(),360f);
			float px = sheetX(pw);
			float py = sheetY(ph);

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			float innerW = pw - 16f;
			float y = py + 6;

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text( Messages.get( GardenScene.this, "gift_title" ) );
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			add( title );
			y += title.height() + 4;

			//导入交易（原来的入口）
			StyledButton importB = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.this, "gift_import" ) ) {
				@Override
				protected void onClick() {
					closeLayer( GiftPanel.this );
					importTrade();
				}
			};
			importB.setSize( (int)innerW, (int)BTN_H );
			importB.setPos( align( px + 8 ), align( y ) );
			add( importB );
			y += BTN_H + 4;

			//反作弊解锁（2026-10-29）：只在判定作弊后出现，输入解锁码解除
			if (GardenData.cheat()) {
				StyledButton unlockB = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
						Messages.get( GardenScene.this, "cheat_unlock" ) ) {
					@Override
					protected void onClick() {
						openCheatUnlockInput( GiftPanel.this );
					}
				};
				unlockB.setSize( (int)innerW, (int)BTN_H );
				unlockB.setPos( align( px + 8 ), align( y ) );
				add( unlockB );
				y += BTN_H + 4;
			}

			//两块列表的视图高度：面板固定高度减去顶部已用的部分、两个表头、分割线、底部「关闭」
			float hdrH = 10f;
			float fixed = (y - py)
					+ hdrH + 2                       //「我送出去的」表头 + 间距
					+ 4 + 1 + 6                      //列表下间距 + 分割线 + 间距
					+ hdrH + 2                       //「我收到的礼物」表头 + 间距
					+ 4                              //列表下间距
					+ BTN_H + 8;                     //关闭按钮 + 底边距
			float listH=Math.max(8f,(ph-fixed)/2f);

			//上半：我送出去的
			add( listHeader( Messages.get( GardenScene.this, "gift_sent" ), px, y ) );
			y += hdrH + 2;
			add( recordList( GardenData.sentRecords(), true, px, y, innerW, listH ) );
			y += listH + 4;

			//中间分割线
			ColorBlock divider = new ColorBlock( innerW, 1, DIVIDER );
			divider.x = align( px + 8 );
			divider.y = align( y );
			add( divider );
			y += 1 + 6;

			//下半：我收到的礼物
			add( listHeader( Messages.get( GardenScene.this, "gift_recv" ), px, y ) );
			y += hdrH + 2;
			add( recordList( GardenData.recvRecords(), false, px, y, innerW, listH ) );
			y += listH + 4;

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.this, "gift_close" ) ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					closeLayer( GiftPanel.this );
					refreshAll();
				}
			};
			close.setSize( (int)innerW, (int)BTN_H );
			close.setPos( align( px + 8 ), align( y ) );
			add( close );
		}

		/** 一块列表的表头（金色，左对齐） */
		private RenderedTextBlock listHeader( String text, float px, float y ) {
			RenderedTextBlock h = renderTextBlock( 8 );
			h.hardlight( 0xF0D040 );
			h.text( text );
			h.setPos( align( px + 8 ), align( y ) );
			return h;
		}

		/**
		 * 一块记录列表：套一层滚动面板（{@link GardenScene#sceneScroll} 挂好相机，否则裸 Group 里崩）。
		 * 没有记录就居中显示「还没有记录」。
		 */
		private ScrollPane recordList( ArrayList<GardenData.GiftRecord> recs, boolean sent,
				float px, float y, float w, float viewH ) {
			Component content = new Component();
			content.setSize( w, Math.max( viewH, recs.size() * ROW_H ) );

			if (recs.isEmpty()) {
				RenderedTextBlock empty = renderTextBlock( 7 );
				empty.hardlight( 0x888888 );
				empty.text( Messages.get( GardenScene.this, "gift_empty" ), (int)w - 4 );
				empty.setPos( (w - empty.width()) / 2f, (viewH - empty.height()) / 2f );
				content.add( empty );
			} else {
				for (int i = 0; i < recs.size(); i++) {
					addRow( content, recs.get( i ), sent, i * ROW_H, w );
				}
			}

			ScrollPane sp = sceneScroll( content );
			sp.setRect( align( px + 8 ), align( y ), w, viewH );
			return sp;
		}

		/** 一条记录行：第一行「对方…时间」、第二行详情。坐标相对 content，别用 align（会被相机取整带偏） */
		private void addRow( Component content, GardenData.GiftRecord r, boolean sent, float ry, float w ) {
			String peer;
			if (sent) {
				peer = (r.peer == null || r.peer.isEmpty())
						? Messages.get( GardenScene.this, "gift_public" )
						: Messages.get( GardenScene.this, "gift_sent_to", r.peer );
			} else {
				peer = (r.peer == null || r.peer.isEmpty())
						? Messages.get( GardenScene.this, "gift_anon" )
						: r.peer;
			}

			RenderedTextBlock p = renderTextBlock( 7 );
			p.hardlight( sent ? 0xBFD9FF : 0xFFD24A );
			p.text( peer, (int)Math.max( 20, w - 58 ) );
			p.setPos( 0, ry );
			content.add( p );

			RenderedTextBlock tm = renderTextBlock( 6 );
			tm.hardlight( 0x999999 );
			tm.text( giftTime( r.stamp ) );
			tm.setPos( w - tm.width(), ry + 1 );
			content.add( tm );

			RenderedTextBlock d = renderTextBlock( 7 );
			d.hardlight( 0xFFFFFF );
			d.text( r.text, (int)w );
			d.setPos( 0, ry + 9 );
			content.add( d );
		}
	}

	/** 贴在种子格上方的小选项框：种植 / 和玩家交易 */
	private class SeedMenu extends Group {

		//高度 = 顶部名字行（size 8 约 10px）+ 按钮行（14）+ 上下留白
		private static final float PW = 84f, PH = 39f, BTN_H = 19f;

		SeedMenu( BagPanel.Slot slot ) {
			super();

			final int index = slot.index;

			//全屏拦截层先放：外面点一下就取消。自己人后加、派发更靠前，照样点得到
			Button outside = new Button() {
				@Override
				protected void onClick() {
					closeSeedMenu();
				}
			};
			outside.setRect( 0, 0, W, H );
			add( outside );

			float px = align( Math.max( left, Math.min( right - PW, centerX( slot ) - PW / 2f ) ) );
			float py = align( slot.top() - PH - 2 );        //默认贴在种子格上方（y 是 Component 的 protected，跨类只能用 top()）
			if (py < safeTop) py = align( slot.bottom() + 2 );  //上面放不下就掉到格子下面

			ColorBlock panel = new ColorBlock( PW, PH, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			//顶上先亮出这颗种子叫什么，按品质上色（普通白 / 精品蓝 / 高级橙）
			GardenData.Stack st = GardenData.bag( index );
			if (st != null && st.plant != null) {
				RenderedTextBlock nm = renderTextBlock( 8 );
				nm.hardlight( st.plant.tier() == 2 ? Q_ELITE : (st.plant.tier() == 1 ? Q_FINE : Q_NORMAL) );
				nm.text( st.plant.displayName() );
				CampPalette.center(nm,px+PW/2,py+9,PW-7,10);
				add( nm );
			}

			FrameButton plant = new FrameButton( null ) {
				@Override
				protected void onClick() {
					closeSeedMenu();
					onCell( GardenData.bag( index ), false, index );   //种植 = 原来那条「拿起」流程
				}
			};
			plant.setRect( px + 3, py + 17, 22, BTN_H );
			add( plant );
			add( label( Messages.get( GardenScene.this, "trade_menu_plant" ), plant, 7 ) );

			//收到的礼物不能转送（2026-11-03）：连交易按钮都不画
			GardenData.Stack seedSt = GardenData.bag( index );
			if (seedSt == null || !seedSt.gift) {
				FrameButton trade = new FrameButton( null ) {
					@Override
					protected void onClick() {
						closeSeedMenu();
						openTrade( index );
					}
				};
				trade.setRect( px + 28, py + 17, 52, BTN_H );
				add( trade );
				add( label( Messages.get( GardenScene.this, "trade_menu_trade" ), trade, 7 ) );
			}
		}
	}

	//******************************** 花园道具（2026-10-08）********************************

	/** 点背包里的道具：弹小选项框（使用 / 和玩家分享） */
	private void openItemMenu( BagPanel.Slot slot ) {
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		closeSeedMenu();
		seedMenu = new ItemMenu( slot );
		add( seedMenu );
	}

	/** 贴在道具格上方的小选项框：使用 / 和玩家分享（可分享的才有） */
	private class ItemMenu extends Group {

		private static final float PW = 96f, PH = 39f, BTN_H = 19f;

		ItemMenu( final BagPanel.Slot slot ) {
			super();

			final int index = slot.index;
			final GardenData.Stack st = GardenData.bag( index );
			//收到的礼物不能转送（2026-11-03）：连分享按钮都不画
			final boolean shareable = st != null && st.item != null && st.item.shareable
					&& st.count > 0 && !st.gift
					&& (st.item != GardenItem.SKIN_CHEST || st.skinChestId == null
						|| SkinChestTrade.isShareableSkinId(st.skinChestId));

			Button outside = new Button() {
				@Override
				protected void onClick() {
					closeSeedMenu();
				}
			};
			outside.setRect( 0, 0, W, H );
			add( outside );

			float px = align( Math.max( left, Math.min( right - PW, centerX( slot ) - PW / 2f ) ) );
			float py = align( slot.top() - PH - 2 );
			if (py < safeTop) py = align( slot.bottom() + 2 );

			ColorBlock panel = new ColorBlock( PW, PH, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			//顶上亮出这件道具叫什么（跟种子那个选项框一个口径）：稀有的橙、普通的白
			String label = st == null ? null
					: (st.item != null ? st.item.displayName()
					: (st.tool != null ? Messages.get( GardenScene.this, "tool_" + st.tool.id ) : null));
			if (st != null && st.item == GardenItem.SKIN_CHEST && SkinChestTrade.isKnownSkinId(st.skinChestId)){
				label = Messages.get(WndHeroSkinShop.class, st.skinChestId + "_name");
			}
			if (label != null && !label.isEmpty()) {
				RenderedTextBlock nm = renderTextBlock( 8 );
				nm.hardlight( st.item != null && st.item.rarity == GardenItem.Rarity.RARE ? Q_ELITE : Q_NORMAL );
				nm.text( label, (int)PW - 6 );
				CampPalette.center(nm,px+PW/2,py+9,PW-7,10);
				add( nm );
			}

			FrameButton use = new FrameButton( null ) {
				@Override
				protected void onClick() {
					closeSeedMenu();
					useItem( slot, GardenData.bag( index ) );
				}
			};
			use.setRect( px + 3, py + 17, 22, BTN_H );
			add( use );
			add( label( Messages.get( GardenScene.this, "item_menu_use" ), use, 7 ) );

			if (shareable) {
				FrameButton share = new FrameButton( null ) {
					@Override
					protected void onClick() {
						closeSeedMenu();
						startItemShare( index );
					}
				};
				share.setRect( px + 28, py + 17, 62, BTN_H );
				add( share );
				add( label( Messages.get( GardenScene.this, "item_menu_share" ), share, 7 ) );
			}
		}
	}

	/** 皮肤宝箱：奖池内随机解锁一款未拥有皮肤，全拥有时折算的营地金币（用户口径 2026-11-02） */
	private static final int SKIN_CHEST_GOLD = 1000;

	/**
	 * 使用道具：肥料类进「瞄准植物」状态（拿在手上，点一株用掉）；其余立刻生效。
	 * 使用会消耗 1 个（堆叠道具扣 1，归零清格）。
	 */
	private void useItem( final BagPanel.Slot slot, final GardenData.Stack st ) {
		if (st == null || st.item == null || st.count <= 0) return;

		switch (st.item) {
			case FERTILIZER:
			case SUPER_FERTILIZER:
				//拿在手上进瞄准态：点一株已种作物就用掉；不想用了点背包空格放回去
				//手里有东西先放回肥料腾出的这格（交换语义，口径同 onCell）：
				//直接 held = st 会把手里的浇水壶 / 铲子 / 种子静默覆盖丢失——
				//浇水壶是获取型工具，不在 ENSURED_TOOLS 里，丢了没有自愈，玩家实测就是它没的
				GardenData.bagPut( slot.index, held );
				held = st;
				openBag( false );
				tip( Messages.get( this, "item_aim", st.item.displayName() ) );
				refreshAll();
				break;
			case DEWDROP: {
				int before = GardenData.dew();
				GardenData.addDew( GardenData.DEWDROP_GAIN );
				int gained = GardenData.dew() - before;
				grantConsume( slot, st );
				//露水袋满了就不飞（飞了也是空的），但道具照样消耗——口径同开箱 / 收箱子码
				if (gained > 0) {
					fx.add( new SeedFly( centerX( slot ), centerY( slot ) - 40f, dewSprites( gained ), FlyTo.DEW, 0f ) );
				}
				tip( Messages.get( this, "item_dew_done", gained ) );
				break;
			}
			case THUNDER_SCROLL: {
				long ms = GardenData.summonRain();
				grantConsume( slot, st );
				Sample.INSTANCE.play( Assets.Sounds.WATER );
				tip( Messages.get( this, "item_thunder_done", (int)(ms / 3600_000L) ) );
				syncRain();
				break;
			}
			case REFRESH_SCROLL:
				GardenData.refreshShop();
				grantConsume( slot, st );
				tip( Messages.get( this, "item_refresh_done" ) );
				break;
			case UPGRADE_KIT:
				openUpgradeDialog( slot, st );
				break;
			case CAFFEINE:
				openCaffeineDialog( slot, st );
				break;
			case CHARM: {
				//2026-10-26：护符道具使用 = 护符货币 +1（局外货币，口径同主模式带出 Yendor 护符）
				MetaProgress.loadGlobal();
				MetaProgress.addYendorCharm( 1, "护符道具" );
				MetaProgress.saveGlobal( true );
				grantConsume( slot, st );
				tip( Messages.get( this, "item_charm_done", MetaProgress.yendorCharms() ) );
				break;
			}
			case SKIN_CHEST: {
				// Be sure the dialog still refers to the item currently in the bag.
				if (GardenData.bag( slot.index ) != st) return;
				//指定宝箱只解锁指定皮肤；旧版随机宝箱继续从奖池中随机取未拥有皮肤。
				MetaProgress.loadGlobal();
				String unlockId = st.skinChestId;
				if (unlockId != null && !SkinChestTrade.isKnownSkinId(unlockId)){
					tip(Messages.get(this, "console_skinchest_input_bad"));
					return;
				}
				if (unlockId == null){
					java.util.ArrayList<String> unowned = new java.util.ArrayList<>();
					for (String id : com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade.skinPool()){
						if (!MetaProgress.heroSkinOwned( id )) unowned.add( id );
					}
					if (!unowned.isEmpty()) unlockId = unowned.get( Random.Int( unowned.size() ) );
				}
				String result;
				if (st.skinChestId != null && MetaProgress.heroSkinOwned(unlockId)){
					// Designated chest for an already-owned skin disappears without awarding gold.
					result = Messages.get(this, "console_skinchest_redundant");
				} else if (unlockId == null || MetaProgress.heroSkinOwned( unlockId )) {
					MetaProgress.deposit( SKIN_CHEST_GOLD );
					result = Messages.get( this, "item_skinchest_gold", SKIN_CHEST_GOLD );
				} else {
					MetaProgress.unlockHeroSkin( unlockId );
					result = Messages.get( this, "item_skinchest_ok",
							Messages.get( WndHeroSkinShop.class, unlockId + "_name" ) );
				}
				// bagPut serializes the consumed stack into gardenData; persist it with the reward.
				grantConsume( slot, st );
				MetaProgress.saveGlobal( true );
				tip( result );
				Sample.INSTANCE.play( Assets.Sounds.OPEN );
				break;
			}
			default:
				break;
		}
		refreshAll();
	}

	/** 用掉一个堆叠道具（数量归零清格） */
	private void grantConsume( BagPanel.Slot slot, GardenData.Stack st ) {
		st.count--;
		GardenData.bagPut( slot.index, st.count > 0 ? st : null );
		if (bagPanel != null) bagPanel.refresh();
	}

	/** 肥料 / 虾哥自制肥料：对一株作物使用（+50% / +100% 成长进度） */
	private void useItemOnPlot( int index ) {
		GardenData.Plot p = GardenData.plot( index );
		if (p == null || !p.planted()) {
			tip( Messages.get( this, "item_need_plant" ) );
			return;
		}
		float ratio = held.item == GardenItem.FERTILIZER ? 0.5f : 1.0f;
		if (!GardenData.addProgress( index, ratio )) {
			tip( Messages.get( this, "item_need_plant" ) );
			return;
		}
		String name = held.item.displayName();
		Sample.INSTANCE.play( Assets.Sounds.PLANT );
		fx.add( new FertilizeFx( cells[index], held.item.sprite ) );
		cells[index].bounce();
		held.count--;
		if (held.count <= 0) held = null;
		tip( Messages.get( this, "item_used", name ) );
		refreshAll();
	}

	/**
	 * 浇水壶（十字 5 格）/ 金浇水壶（3×3 9 格）：一次给范围里的已种作物各浇一层。
	 * 每株扣 2 露水，不够的株跳过；金浇水壶每株 10% 概率免露水。
	 */
	private void waterArea( int index, boolean golden ) {
		int col = index % GardenData.COLS, row = index / GardenData.COLS;
		long now = System.currentTimeMillis();
		int watered = 0, skipped = 0;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (!golden && dx != 0 && dy != 0) continue;   //十字不含四角
				int x = col + dx, y = row + dy;
				if (x < 0 || x >= GardenData.COLS || y < 0 || y >= GardenData.ROWS) continue;
				int i = y * GardenData.COLS + x;
				GardenData.Plot p = GardenData.plot( i );
				//熟的不算目标（跟浇满一样，直接跳过，不占「露水不够」那个计数）
				if (p == null || !p.planted() || p.waterCount >= GardenData.WATER_MAX
						|| GardenData.progress( p, now ) >= 1f) continue;
				//免单要先有露水可扣：0 露水时不给「白浇」，否则金壶没水也能浇
				boolean free = golden && GardenData.canWater() && Random.Float() < 0.10f;
				if (!free && !GardenData.canWater()) { skipped++; continue; }
				if (GardenData.water( i, free )) {
					Sample.INSTANCE.play( Assets.Sounds.WATER );
					fx.add( new WaterGlow( cells[i] ) );
					watered++;
				}
			}
		}
		if (watered == 0 && skipped == 0) {
			tip( Messages.get( this, "water_area_none" ) );
		} else if (skipped > 0) {
			tip( Messages.get( this, "water_area_mixed", watered, skipped ) );
		} else {
			tip( Messages.get( this, "water_area_done", watered ) );
		}
		//浇过就立刻落盘（同单格浇水：persist() 只置脏，强杀进程时那一次写入会丢）
		if (watered > 0) {
			MetaProgress.saveGlobal( true );
		}
		refreshAll();
	}

	/** 肥料使用动画：图标飞到作物上方 → 1 秒内下降缩小淡出；同时 3 秒白光（参考幸运掉落） */
	private class FertilizeFx extends Group {

		private final Image icon;
		private final ColorBlock[] glints = new ColorBlock[7];
		private float t = 0f;
		private final float cx, cy;

		FertilizeFx( PlotCell cell, int sprite ) {
			super();
			cx = cell.left() + cell.width() / 2f;
			cy = cell.top() + cell.height() / 2f;
			icon = itemIcon( sprite, cx, cy - 26f );
			add( icon );
			for (int i = 0; i < glints.length; i++) {
				ColorBlock b = new ColorBlock( 2, 2, 0xFFFFFFFF );
				b.hardlight( 0xFFF8D0 );
				b.x = cx + Random.Float( -7f, 7f );
				b.y = cy + Random.Float( -6f, 4f );
				glints[i] = b;
				add( b );
			}
		}

		@Override
		public void update() {
			super.update();
			t += Game.elapsed;
			//0~0.35s：从头顶落到作物位置；0.35~1.35s：缩小淡出
			if (t < 0.35f) {
				icon.y = cy - 26f + (t / 0.35f) * 22f;
			} else {
				float k = Math.min( 1f, (t - 0.35f) / 1.0f );
				icon.y = cy - 4f * k;
				icon.scale.set( 1f - 0.6f * k );
				icon.alpha( 1f - k );
			}
			//白光：前 3 秒呼吸式闪烁上升
			float glow = Math.max( 0f, 1f - t / 3f );
			for (int i = 0; i < glints.length; i++) {
				glints[i].y -= 6f * Game.elapsed;
				glints[i].alpha( glow * (0.4f + 0.6f * (float)Math.abs( Math.sin( t * 6f + i ) )) );
			}
			if (t >= 3f) {
				killAndErase();
			}
		}
	}

	/** 升级套件：选择要升级的工具（铲子 / 浇水壶），逐条显示升级后属性 */
	private void openUpgradeDialog( final BagPanel.Slot slot, final GardenData.Stack st ) {
		final boolean canShovel = GardenData.ownsTool( GardenData.Tool.SHOVEL );
		final boolean canCan = GardenData.ownsTool( GardenData.Tool.WATERING_CAN );
		if (!canShovel && !canCan) {
			tip( Messages.get( this, "upgrade_none" ) );
			return;
		}
		if (canShovel && canCan) {
			add( new WndOptions( Messages.get( this, "upgrade_title" ),
					Messages.get( this, "upgrade_shovel_attr" ) + "\n\n" + Messages.get( this, "upgrade_can_attr" ),
					Messages.get( this, "upgrade_opt_shovel" ), Messages.get( this, "upgrade_opt_can" ) ) {
				@Override
				protected void onSelect( int i ) {
					confirmUpgrade( slot, st, i == 0 ? GardenData.Tool.SHOVEL : GardenData.Tool.WATERING_CAN );
				}
			} );
		} else {
			confirmUpgrade( slot, st, canShovel ? GardenData.Tool.SHOVEL : GardenData.Tool.WATERING_CAN );
		}
	}

	/** 升级确认页：把这条升级的属性逐条列出来（规则：升级页必须显示全部属性） */
	private void confirmUpgrade( final BagPanel.Slot slot, final GardenData.Stack st, final GardenData.Tool from ) {
		String attrs = from == GardenData.Tool.SHOVEL
				? Messages.get( this, "upgrade_shovel_attr" )
				: Messages.get( this, "upgrade_can_attr" );
		add( new WndOptions( Messages.get( this, "upgrade_confirm_title" ), attrs,
				Messages.get( this, "upgrade_confirm_ok" ), Messages.get( this, "count_cancel" ) ) {
			@Override
			protected void onSelect( int i ) {
				if (i == 0) {
					doUpgrade( slot, st, from );
				}
			}
		} );
	}

	private void doUpgrade( BagPanel.Slot slot, GardenData.Stack st, GardenData.Tool from ) {
		GardenData.Tool to = from == GardenData.Tool.SHOVEL
				? GardenData.Tool.GOLDEN_SHOVEL : GardenData.Tool.GOLDEN_WATERING_CAN;
		if (!GardenData.upgradeTool( from, to )) {
			tip( Messages.get( this, "upgrade_none" ) );
			return;
		}
		grantConsume( slot, st );
		Sample.INSTANCE.play( Assets.Sounds.ITEM );
		tip( Messages.get( this, "upgrade_done", Messages.get( this, "tool_" + to.id ) ) );
	}

	/**
	 * 咖啡因：弹「选一个金矿场」窗（列出所有已建金矿场，带名称 + 等级）；
	 * 没有金矿场就提示一句。选中后对该矿场所有怪生效，成功才消耗 1 个道具。
	 */
	private void openCaffeineDialog( final BagPanel.Slot slot, final GardenData.Stack st ) {
		final ArrayList<Integer> mines = new ArrayList<>();
		final ArrayList<String> labels = new ArrayList<>();
		for (int i = 0; i < GardenData.BUILD_SLOTS; i++) {
			if (GardenData.buildingType( i ) == GardenData.BUILD_GOLD_MINE) {
				mines.add( i );
				//金化形态感知标注（2026-11-14）：普通矿场/金矿场都能用咖啡因
				labels.add( buildingLabel( GardenData.building( i ) ) );
			}
		}
		if (mines.isEmpty()) {
			tip( Messages.get( this, "item_caffeine_nomine" ) );
			return;
		}
		add( new WndOptions( Messages.get( this, "item_caffeine" ),
				Messages.get( this, "item_caffeine_pick" ),
				labels.toArray( new String[0] ) ) {
			@Override
			protected void onSelect( int index ) {
				if (index < 0 || index >= mines.size()) return;
				int mine = mines.get( index );
				if (GardenData.useCaffeine( mine )) {
					grantConsume( slot, st );
					tip( Messages.get( GardenScene.this, "item_caffeine_done",
							buildingLabel( GardenData.building( mine ) ) ) );
				} else {
					tip( Messages.get( GardenScene.this, "item_caffeine_fail" ) );
				}
				GardenScene.this.refreshAll();
			}
		} );
	}

	/**
	 * 发放花园道具（阳春草 / 腐浆果的领悟奖励）：逐件随机。
	 * 只有露珠 / 肥料可重复出现，其它每种至多 1 件；背包塞不下的落在收获格地上。
	 */
	private void grantItems( boolean rarePool, int count, int plotIndex ) {
		ArrayList<GardenData.Stack> out = new ArrayList<>();
		ArrayList<Object> pool = new ArrayList<>();
		if (rarePool) {
			for (GardenItem it : GardenItem.RARE_POOL) pool.add( it );
		} else {
			for (GardenItem it : GardenItem.NORMAL_POOL) pool.add( it );
			//浇水壶是工具：没持有过才入池，获得之后就永远不再出现
			if (!GardenData.ownsTool( GardenData.Tool.WATERING_CAN )
					&& !GardenData.ownsTool( GardenData.Tool.GOLDEN_WATERING_CAN )) {
				pool.add( GardenData.Tool.WATERING_CAN );
			}
		}
		if (pool.isEmpty()) {
			return;
		}
		for (int i = 0; i < count; i++) {
			Object pick = pool.get( Random.Int( pool.size() ) );
			GardenData.Stack target = null;
			for (GardenData.Stack s : out) {
				if (pick instanceof GardenItem && s.item == pick) { target = s; break; }
			}
			if (target != null) {
				target.count++;
			} else {
				GardenData.Stack s = new GardenData.Stack();
				if (pick instanceof GardenItem) s.item = (GardenItem) pick;
				else s.tool = (GardenData.Tool) pick;
				s.count = 1;
				out.add( s );
			}
			//不可重复的抽到就出池；露珠 / 肥料留在池里
			if (pick instanceof GardenItem && !((GardenItem) pick).multi) pool.remove( pick );
			if (pick instanceof GardenData.Tool) pool.remove( pick );
		}
		//入包 / 落到地上的才算真拿到：dropStack 只认道具和种子，工具（浇水壶）塞不进去会被它静默丢掉，
		//所以工具塞不下时干脆这次不算抽到（池子里还留着，下次照样能抽）
		ArrayList<GardenData.Stack> granted = new ArrayList<>();
		//同一件到底是「进背包」还是「背包满了落到地上」——退场那一下飞的落点不一样
		ArrayList<Boolean> bagged = new ArrayList<>();
		for (GardenData.Stack s : out) {
			if (GardenData.bagAdd( s )) {
				granted.add( s );
				bagged.add( true );
			} else if (s.item != null) {
				GardenData.dropStack( plotIndex, s );
				granted.add( s );
				bagged.add( false );
			}
		}
		refreshAll();
		if (granted.isEmpty()) {
			//一件都没发出去：这时候不能弹泡，ItemBubble 取 items.get(0) 会空指针
			tip( Messages.get( this, "shop_bag_full" ) );
			return;
		}
		add( new ItemBubble( granted, bagged, plotIndex ) );
	}

	/**
	 * 获得道具的演出：一件道具一颗露珠，从下方浮到屏幕中间散开，各点各破、各显各的名字。
	 * <p>
	 * 稀有的（{@link GardenItem.Rarity#RARE}）是金露珠、要敲 3~5 下，每敲一下闪白 0.1 秒
	 * 并放大 0.1 秒、再缩回 0.05 秒；普通的敲一下就碎。
	 * <p>
	 * 全部点破之后再点一下空白处才退出（点破后 0.5 秒内点空白不算，防连点误触）。
	 * 退出那一下道具才飞向落点：进背包的飞背包键（键鼓一下），背包塞不下落到地上的飞那块地。
	 * <p>
	 * 道具在演出开始前就已经入包（或落地）了，这里只负责「看得见」。
	 */
	private class ItemBubble extends Group {

		/** 奖励图片弹出来的时长（秒） */
		private static final float OPEN = 0.35f;

		private final ArrayList<Dew> dews = new ArrayList<>();
		private final RenderedTextBlock prompt;
		/** 已经点破了几颗；到 dews.size() 才解锁退出 */
		private int opened = 0;
		/** 最近一次点破过去了多久（秒）；负数 = 还没破过 */
		private float sinceBreak = -1f;
		/** 落到地上那几件的落点：就是地上那堆图标的位置（口径同 DropIcon.bind） */
		private final float groundX, groundY;

		ItemBubble( ArrayList<GardenData.Stack> items, ArrayList<Boolean> bagged, int plotIndex ) {
			super();
			add( new ColorBlock( W, H, SCRIM ) );

			groundX = cells[plotIndex].right() - 11f;
			groundY = cells[plotIndex].bottom() - 11f;

			float cx = align( W / 2f ), cy = align( H * 0.46f );
			int n = items.size();

			//一颗就摆正中；多了摊成网：一格 = 露珠 + 缝，一行放不下就换行，
			//两边都放不下就把露珠整体缩小——宁可小也绝不重叠。
			//（重叠不只是难看：叠住的几颗只有最上面那颗吃得到点击，看着就是「点不动」）
			float gap = 16f, nameRoom = 24f;   //nameRoom = 名字（点破之后才显示）占的高度
			float want = n <= 1 ? BUBBLE_D : (n <= 3 ? 50f : 44f);
			float availW = W - 2 * PAD, availH = H - 2 * (PAD + 36f);
			int cols = Math.max( 1, Math.min( n, (int)((availW + gap) / (want + gap)) ) );
			int rows = (n + cols - 1) / cols;
			float d = Math.max( 24f, Math.min( want,
					Math.min( availW / cols - gap, availH / rows - gap - nameRoom ) ) );
			float stepX = d + gap, stepY = d + gap + nameRoom;
			float x0 = cx - (cols * stepX - gap) / 2f + d / 2f;
			float y0 = cy - (rows * stepY - gap - nameRoom) / 2f + d / 2f;
			//名字的宽度上限 = 一格的宽度：名字在自己的格子里换行，不会铺到旁边那颗身上
			int nameW = (int)Math.max( 40f, sheetWidth( d + gap - 2f ) );

			DeviceCompat.log( "GARDEN-DEW", "layout n=" + n + " W=" + W + " H=" + H + " PAD=" + PAD
					+ " cx=" + cx + " cy=" + cy + " d=" + d + " cols=" + cols + " rows=" + rows
					+ " x0=" + x0 + " y0=" + y0 + " availW=" + availW + " availH=" + availH );

			for (int i = 0; i < n; i++) {
				Dew dew = new Dew( items.get( i ), bagged.get( i ),
						x0 + (i % cols) * stepX,
						y0 + (i / cols) * stepY,
						d, nameW, i * 0.1f );
				dews.add( dew );
				add( dew );
				DeviceCompat.log( "GARDEN-DEW", "  dew " + i + " at " + dew.dx + "," + dew.dy + " d=" + d );
			}

			prompt = renderTextBlock( 7 );
			prompt.hardlight( 0xFFFFFF );
			add( prompt );
			setPrompt( Messages.get( GardenScene.this, "tal_tap" ) );

			add( new PointerArea( 0, 0, W, H ) {
				@Override
				protected void onClick( PointerEvent event ) {
					//event.current 是屏幕像素，露珠摆的是场景坐标：不转的话永远点不中
					//（桌面上 zoom 2.5 时差一倍多，手指/鼠标落在露珠上也判定为没打到）
					PointF p = toScene( event.current.x, event.current.y );
					click( p.x, p.y );
				}
			} );
			Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		}

		private void setPrompt( String s ) {
			prompt.text( s, (int)sheetWidth( 260f ) );
			prompt.setPos( align( (W - prompt.width()) / 2f ), safeTop + 6 );
		}

		/** 点哪儿都先过这儿：命中哪颗露珠就敲哪颗，没命中的算点空白 */
		private void click( float x, float y ) {
			DeviceCompat.log( "GARDEN-DEW", "click scene=" + x + "," + y + " n=" + dews.size() );
			//从后往前找：后加的画在上面，万一还是压着了，该由上层那颗先吃这一下
			for (int i = dews.size() - 1; i >= 0; i--) {
				Dew d = dews.get( i );
				//诊断：把这一颗的「判定中心」和「真正画在屏幕上的位置」一起打出来，
				//两者对不上就是坐标换算错了，对得上而还是点不中就是别的问题
				Point sc = Camera.main.cameraToScreen( d.dx, d.dy + d.offY );
				DeviceCompat.log( "GARDEN-DEW", "  try " + i + " hit=" + d.hit( x, y )
						+ " center=" + d.dx + "," + (d.dy + d.offY)
						+ " onScreen=" + sc.x + "," + sc.y + " r=" + (d.d * 0.6f) );
				if (d.hit( x, y )) {
					d.tap();
					return;
				}
			}
			//空白处：全开了才谈得上退出
			if (opened < dews.size()) return;
			//刚破开那 0.5 秒不认——防的是「看见露珠碎了顺手再点一下」被直接点到外面去
			if (sinceBreak >= 0f && sinceBreak < OPEN_GUARD) return;
			exit();
		}

		/** 某一颗破开了：记数、全破了就把顶上那句换成「点击任意地方退出」、重开防误触计时 */
		private void onDewOpened() {
			opened++;
			sinceBreak = 0f;
			if (opened >= dews.size()) {
				setPrompt( Messages.get( GardenScene.this, "tal_exit" ) );
			}
		}

		/**
		 * 退场：先关掉这一层，再放飞。
		 * <p>
		 * 顺序不能反——飞行图标挂在场景的 fx 上，而这一层的整屏暗罩压在 fx 上面，
		 * 留在这层里飞出来的一路都是暗的。
		 */
		private void exit() {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			closeLayer( ItemBubble.this );
			for (int i = 0; i < dews.size(); i++) {
				dews.get( i ).launchFly( i * 0.08f );   //错开起飞，几件一起飞会叠成一坨
			}
		}

		@Override
		public void update() {
			super.update();
			if (sinceBreak >= 0f && sinceBreak < OPEN_GUARD) {
				sinceBreak += Game.elapsed;
			}
		}

		/** 一颗露珠：浮上来 → 挨敲 → 碎了原地显示奖励，退场时从这儿起飞 */
		private class Dew extends Group {

			private final GardenData.Stack stack;
			/** 稀有 = 金露珠、敲 3~5 下；普通敲一下就碎 */
			private final boolean rare;
			/** 这件是进了背包（飞背包键）还是落到地上（飞那块地） */
			private final boolean toBag;
			private final int needTaps;
			private int taps = 0;

			/** 停在哪儿（屏幕坐标，中心）/ 直径 */
			private final float dx, dy, d;
			/** 浮出前的等待（秒）：多颗时错开，一颗一颗冒上来 */
			private float delay;

			private final Image rim, body, flash, art;
			private final RenderedTextBlock name;
			private final ArrayList<Visual> shards = new ArrayList<>();
			private final ArrayList<Float> svx = new ArrayList<>(), svy = new ArrayList<>();

			/** 当前位置相对停靠点的竖向偏移（上浮 / 浮动共用） */
			private float offY = 0f;
			private float rise = 0f, bob = 0f;
			/** 敲击动画的计时（秒）；负数 = 没在敲 */
			private float pulseT = -1f;
			/** 图片弹出的计时（秒）；负数 = 已经弹完 */
			private float openT = -1f;
			private float shardLife = 0f;
			private boolean arrived = false;
			/** 最后一下敲完了、等这套动画走完再碎 */
			private boolean breaking = false;
			private boolean broken = false;
			/** 敲击晃动：剩余计时（<0 = 没在晃）/ 这一下随机到的方向（单位向量） */
			private float shakeT = -1f, shakeDX = 0f, shakeDY = 0f;
			/** 临时诊断：第一次真摆位时打一行日志（排查「叠在一起」用，查完删） */
			private boolean placedLogged = false;

			Dew( GardenData.Stack st, boolean toBag, float dx, float dy, float d, int nameW, float delay ) {
				super();
				this.stack = st;
				this.toBag = toBag;
				this.dx = dx;
				this.dy = dy;
				this.d = d;
				this.delay = delay;
				rare = st.item != null && st.item.rarity == GardenItem.Rarity.RARE;
				needTaps = rare ? Random.Int( RARE_TAPS_MIN, RARE_TAPS_MAX + 1 ) : 1;

				rim = dew( rare ? 0xF0D040 : 0xFFFFFF, d );
				body = dew( rare ? 0x9FD0EA : 0xCDEFFF, d * 0.86f );
				//敲击那一下整颗闪白：叠在泡体上的一层白露珠，只在那 0.1 秒里可见
				flash = dew( 0xFFFFFF, d * 0.86f );
				flash.visible = false;
				//先摆到屏幕底下：delay 还没走完时 update 直接 return，不摆的话这一颗
				//会在左上角（0,0）露一帧脸
				place( rim, dx, H + d );
				place( body, dx, H + d );
				add( rim );
				add( body );
				add( flash );

				//奖励图片：点破之前藏着，点破后就在这颗露珠的位置弹出来
				art = itemIcon( st.sprite(), 0, 0 );
				art.origin.set( art.width / 2f, art.height / 2f );
				art.visible = false;
				add( art );

				name = renderTextBlock( 8 );
				name.hardlight( rare ? Q_ELITE : 0xFFFFFF );
				String label = st.item != null ? st.item.displayName()
						: Messages.get( GardenScene.this, "tool_" + st.tool.id );
				if (st.count > 1) {
					label = label + " ×" + st.count;
				}
				name.text( label, nameW );
				name.visible = false;
				add( name );
			}

			/** 一颗放大到 dd 直径的露珠（origin 取中心） */
			private Image dew( int color, float dd ) {
				Image ic = itemIcon( ItemSpriteSheet.DEWDROP, 0, 0 );
				ic.hardlight( color );
				ic.origin.set( ic.width / 2f, ic.height / 2f );
				ic.scale.set( dd / ic.width );
				return ic;
			}

			/** 摆位：先设好缩放再摆，用带缩放的 width()/height() 才真居中 */
			private void place( Image ic, float cx, float cy ) {
				ic.x = Math.round( cx - ic.width() / 2f );
				ic.y = Math.round( cy - ic.height() / 2f );
			}

			/** 点到这颗露珠身上了没有（判定范围放宽一点，小屏幕上好点） */
			boolean hit( float x, float y ) {
				if (!arrived || broken || breaking) return false;
				float px = dx - x, py = dy + offY - y;
				float r = d * 0.6f;
				return px * px + py * py <= r * r;
			}

			void tap() {
				if (!arrived || broken || breaking) return;
				taps++;
				if (taps < needTaps) {
					//没敲够：闪一下、鼓一下、晃一晃（只有稀有的会走到这儿）
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					pulseT = 0f;
					startShake();
					return;
				}
				if (rare) {
					//作数的那一下：先把这套动画走完再碎（见 update）
					pulseT = 0f;
					breaking = true;
					return;
				}
				//普通的一下直接碎，不闪（口径：只有稀有的敲击才有那套动画）
				shatter();
			}

			/** 敲击晃动：朝随机方向衰减着来回几下 */
			private void startShake() {
				float a = Random.Float( 0f, 2f * (float)Math.PI );
				shakeDX = (float)Math.cos( a );
				shakeDY = (float)Math.sin( a );
				shakeT = 0f;
			}

			/** 真碎：露珠消失、原地弹出奖励图片和名字、碎光飞散 */
			private void shatter() {
				breaking = false;
				broken = true;
				openT = 0f;
				Sample.INSTANCE.play( Assets.Sounds.SHATTER );
				rim.visible = false;
				body.visible = false;
				flash.visible = false;
				//碎光
				for (int i = 0; i < 10; i++) {
					ColorBlock b = new ColorBlock( 2, 2, 0xFFFFFFFF );
					b.hardlight( Random.Float() < 0.5f ? 0xFFFFFF : (rare ? 0xF0D040 : 0xCDEFFF) );
					b.x = dx;
					b.y = dy + offY;
					add( b );
					shards.add( b );
					double ang = Random.Float( 0f, (float)(Math.PI * 2) );
					float sp = Random.Float( 50f, 130f );
					svx.add( (float)Math.cos( ang ) * sp );
					svy.add( (float)Math.sin( ang ) * sp );
				}
				art.visible = true;
				name.visible = true;
				onDewOpened();
			}

			/** 退场：从这颗露珠的位置飞向它真正的落点 */
			void launchFly( float delay ) {
				if (!broken) return;
				int[] sp = { stack.sprite() };
				if (toBag) {
					fx.add( new SeedFly( dx, dy, sp, FlyTo.BAG, delay ) );
				} else {
					fx.add( new SeedFly( dx, dy, sp, groundX, groundY, delay ) );
				}
			}

			@Override
			public void update() {
				super.update();

				//还没轮到这颗浮出来：先等着（这会儿它还在屏幕外，不用摆位）
				if (delay > 0f) {
					delay -= Game.elapsed;
					return;
				}

				if (!arrived) {
					rise = Math.min( 1f, rise + Game.elapsed / BUBBLE_RISE );
					float e = rise * rise * (3f - 2f * rise);      //smoothstep：起步和到位都不生硬
					offY = (H + d - dy) * (1f - e);                //从屏幕底下升上来
					if (rise >= 1f) {
						arrived = true;
						offY = 0f;
					}
				} else if (!broken && !breaking) {
					bob += Game.elapsed;
					offY = BUBBLE_BOB * (float)Math.sin( bob / BUBBLE_BOB_T * 2f * (float)Math.PI );
				} else {
					offY = 0f;
				}

				//敲击晃动（只有挨敲的稀有露珠会走到这儿）
				float shakeX = 0f, shakeY = 0f;
				if (shakeT >= 0f) {
					shakeT += Game.elapsed;
					if (shakeT >= SHAKE_DUR) {
						shakeT = -1f;
					} else {
						float k = shakeT / SHAKE_DUR;
						float amp = SHAKE_AMP * (1f - k) * (float)Math.sin( k * 6f * (float)Math.PI );
						shakeX = shakeDX * amp;
						shakeY = shakeDY * amp;
					}
				}

				//敲击反馈：0~0.1 秒放大到 118%、0.1~0.15 秒缩回原样；头 0.1 秒整颗变白
				float pulse = 1f;
				if (pulseT >= 0f) {
					pulseT += Game.elapsed;
					if (pulseT < TAP_UP) {
						pulse = 1f + TAP_GAIN * (pulseT / TAP_UP);
					} else if (pulseT < TAP_UP + TAP_DOWN) {
						pulse = 1f + TAP_GAIN * (1f - (pulseT - TAP_UP) / TAP_DOWN);
					} else {
						pulseT = -1f;
					}
				}
				flash.visible = pulseT >= 0f && pulseT < TAP_FLASH;
				//这套动画走完了才真碎——挤在同一帧的话白闪根本看不见
				if (breaking && pulseT < 0f) {
					shatter();
				}

				float px = dx + shakeX, py = dy + offY + shakeY;
				if (!broken) {
					float bs = d / rim.width;
					rim.scale.set( bs * pulse );
					body.scale.set( bs * 0.86f * pulse );
					place( rim, px, py );
					place( body, px, py );
					if (!placedLogged) {
						placedLogged = true;
						DeviceCompat.log( "GARDEN-DEW", "  placed px=" + px + " py=" + py
								+ " rim=" + rim.x + "," + rim.y
								+ " size=" + rim.width() + "x" + rim.height()
								+ " scale=" + rim.scale.x + " visible=" + rim.visible );
					}
					if (flash.visible) {
						flash.scale.set( bs * 0.86f * pulse );
						place( flash, px, py );
					}
				}

				//图片弹出来：从半大弹到满，原地（就在这颗露珠的位置）
				if (broken) {
					float k = 1f;
					if (openT >= 0f) {
						openT += Game.elapsed;
						k = Math.min( 1f, openT / OPEN );
						if (openT >= OPEN) openT = -1f;
					}
					float e = k * k * (3f - 2f * k);
					art.scale.set( d * 0.9f / art.width * (0.5f + 0.5f * e) );
					place( art, dx, dy );
					name.setPos( align( dx - name.width() / 2f ), align( dy + d * 0.55f + 2f ) );
				}

				//碎光飞散淡出
				if (!shards.isEmpty()) {
					shardLife += Game.elapsed;
					float a = Math.max( 0f, 1f - shardLife / SHARD_LIFE );
					for (int i = 0; i < shards.size(); i++) {
						Visual b = shards.get( i );
						b.x += svx.get( i ) * Game.elapsed;
						b.y += svy.get( i ) * Game.elapsed;
						b.alpha( a );
					}
					if (shardLife >= SHARD_LIFE) {
						//寿命到就摘干净：留着也看不见，白占一帧的遍历
						for (Visual b : shards) {
							b.killAndErase();
						}
						shards.clear();
						svx.clear();
						svy.clear();
					}
				}
			}
		}
	}

	//******************************** 数量选择 / 分享 ********************************

	private interface CountCallback {
		void ok( int n );
	}

	/** 选择数量的小弹窗（- / + / 确定 / 取消）；分享种子 / 道具用 */
	private class CountDialog extends Group {

		private final float px, pw;
		private int value = 1;
		private final int max;
		private RenderedTextBlock num;
		private float py;

		CountDialog( int max, String title, CountCallback cb ) {
			super();
			this.max = Math.max( 1, max );

			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			pw = sheetWidth( 210f );
			float ph = 96f;
			px = sheetX(pw);
			py = align( (H - ph) / 2f );

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			RenderedTextBlock t = renderTextBlock( 8 );
			t.hardlight( 0xFFFFFF );
			add( t );
			t.text( title, (int)pw - 12 );
			t.setPos( align( px + (pw - t.width()) / 2f ), py + 6 );

			num = renderTextBlock( 9 );
			num.hardlight( 0xFFFF80 );
			add( num );
			updateNum();

			StyledButton minus = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "-" ) {
				@Override
				protected void onClick() {
					if (value > 1) { value--; updateNum(); }
				}
			};
			minus.setSize( 36, 20 );
			minus.setPos( align( px + 12 ), align( py + 40 ) );
			add( minus );

			StyledButton plus = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "+" ) {
				@Override
				protected void onClick() {
					if (value < max) { value++; updateNum(); }
				}
			};
			plus.setSize( 36, 20 );
			plus.setPos( align( px + pw - 48 ), align( py + 40 ) );
			add( plus );

			StyledButton ok = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, Messages.get( GardenScene.this, "count_ok" ) ) {
				@Override
				protected void onClick() {
					int v = value;
					closeLayer( CountDialog.this );
					cb.ok( v );
				}
			};
			ok.setSize( (int)(pw / 2 - 12), 20 );
			ok.setPos( align( px + 8 ), align( py + ph - 28 ) );
			add( ok );

			StyledButton cancel = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, Messages.get( GardenScene.this, "count_cancel" ) ) {
				@Override
				protected void onClick() {
					closeLayer( CountDialog.this );
				}
			};
			cancel.setSize( (int)(pw / 2 - 12), 20 );
			cancel.setPos( align( px + pw / 2 + 4 ), align( py + ph - 28 ) );
			add( cancel );
		}

		private void updateNum() {
			num.text( value + " / " + max );
			num.setPos( align( px + (pw - num.width()) / 2f ), align( py + 20f ) );
		}
	}

	/** 道具分享入口：只有能分享的道具会走到这里；多份的（肥料）先选数量 */
	private void startItemShare( final int index ) {
		final GardenData.Stack st = GardenData.bag( index );
		if (st == null || st.item == null || !st.item.shareable || st.count <= 0) {
			tip( Messages.get( this, "item_share_none" ) );
			return;
		}
		if (st.gift) {
			tip( Messages.get( this, "gift_no_regift" ) );
			return;
		}
		if (st.item == GardenItem.SKIN_CHEST) {
			//皮肤宝箱走专属码（72 字符、1.5 分钟有效），不按数量分享
			emitSkinChestTrade( index, st );
			return;
		}
		if (st.count > 1) {
			add( new CountDialog( st.count, Messages.get( this, "item_share_count" ), new CountCallback() {
				@Override
				public void ok( int n ) {
					emitItemTrade( index, st, n );
				}
			} ) );
		} else {
			emitItemTrade( index, st, 1 );
		}
	}

	/** 发道具分享码：编码、扣数量、记去重、进剪贴板、弹码窗 */
	private void emitItemTrade( int index, GardenData.Stack st, int count ) {
		ItemTrade trade = new ItemTrade( st.item, count, GardenData.playerName() );
		String code = trade.encode();
		GardenData.markTradeCodeUsed( code );

		st.count -= count;
		GardenData.bagPut( index, st.count > 0 ? st : null );
		//礼物系统：道具码是公开码，记一条「我送出去的」
		GardenData.addSentRecord( "", Messages.get( this, "gift_detail", st.item.displayName(), count ) );

		Gdx.app.getClipboard().setContents( code );
		Sample.INSTANCE.play( Assets.Sounds.ITEM );
		if (bagPanel != null) bagPanel.refresh();
		refreshAll();
		tip( Messages.get( this, "item_trade_copied" ) );
		add( tradeDialog = new TradeDialog(
				Messages.get( this, "item_trade_title" ),
				Messages.get( this, "item_trade_info", trade.count, st.item.displayName() ),
				null, code ) );
	}

	/** 发皮肤宝箱分享码：72 字符专属码，1.5 分钟内有效；指定宝箱沿用指定皮肤 id。 */
	private void emitSkinChestTrade( int index, GardenData.Stack st ) {
		if (st.skinChestId != null && !SkinChestTrade.isShareableSkinId(st.skinChestId)){
			tip(Messages.get(this, "item_share_none"));
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade trade =
				new com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade(
						st.skinChestId == null
								? com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade.randomSkinId()
								: st.skinChestId,
						GardenData.playerName() );
		String code = trade.encode();
		if (code == null){
			tip(Messages.get(this, "item_share_none"));
			return;
		}
		GardenData.markTradeCodeUsed( code );

		st.count--;
		GardenData.bagPut( index, st.count > 0 ? st : null );
		GardenData.addSentRecord( "", Messages.get( this, "gift_detail", st.item.displayName(), 1 ) );

		Gdx.app.getClipboard().setContents( code );
		Sample.INSTANCE.play( Assets.Sounds.ITEM );
		if (bagPanel != null) bagPanel.refresh();
		refreshAll();
		String chestLabel = st.skinChestId != null && SkinChestTrade.isKnownSkinId( st.skinChestId )
				? Messages.get( WndHeroSkinShop.class, st.skinChestId + "_name" )
				: st.item.displayName();
		tip( Messages.get( this, "skin_trade_copied" ) );
		add( tradeDialog = new TradeDialog(
				Messages.get( this, "skin_trade_title" ),
				Messages.get( this, "skin_trade_info", 1, chestLabel ),
				null, code ) );
	}

	/** 收皮肤宝箱码：过期 / 已收 / 背包满三道闸 */
	private void receiveSkinChest( String key,
			com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade t ) {
		if (t.expired()) {
			tip( Messages.get( this, "skin_trade_expired" ) );
			return;
		}
		if (GardenData.tradeCodeUsed( key )) {
			tip( Messages.get( this, "trade_import_used" ) );
			return;
		}
		GardenData.Stack st = new GardenData.Stack();
		st.item = GardenItem.SKIN_CHEST;
		st.skinChestId = t.skinId;
		st.count = 1;
		st.gift = true;   //收到的礼物：不能再转送（2026-11-03）
		if (!GardenData.bagAdd( st )) {
			tip( Messages.get( this, "shop_bag_full" ) );
			return;
		}
		GardenData.markTradeCodeUsed( key );
		GardenData.addRecvRecord( t.name,
				Messages.get( this, "gift_detail", GardenItem.SKIN_CHEST.displayName(), 1 ) );
		refreshAll();
		tip( Messages.get( this, "skin_trade_done" ) );
	}

	//******************************** 测试控制台（隐藏入口，正式包保留）********************************
	/**
	 * 控制台连点：同一格、相邻点击间隔 ≤1s 累计，第 10 次打开。
	 * 返回 true 表示这次点击被入口消费（不再走正常的拿起 / 放下）。
	 */
	private boolean consoleTap() {
		long now = System.currentTimeMillis();
		consoleTaps = (now - consoleTapLast <= 1000L) ? consoleTaps + 1 : 1;
		consoleTapLast = now;
		if (consoleTaps >= 10) {
			consoleTaps = 0;
			//二级密码（玩家口径 2026-11-01）：连点十下只到输入框，输对才真的开控制台
			askConsolePassword();
			return true;
		}
		return false;
	}

	/**
	 * 控制台二级密码：输对才打开（{@link GardenData#CONSOLE_CODE}）；
	 * 连错 {@link GardenData#CONSOLE_MAX_FAILS} 次锁 {@link GardenData#CONSOLE_LOCK_MS}。
	 */
	private void askConsolePassword() {
		//2026-11-05 玩家口径：本进程内输对过一次就直接放行，直到重启游戏才再要求输入
		if (GardenData.consoleSessionOk()) {
			openConsole();
			return;
		}
		final long lock = GardenData.consoleLockLeft();
		if (lock > 0) {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			tip( Messages.get( this, "console_locked", lockMinutes( lock ) ) );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
		add( new WndTextInput(
				Messages.get( GardenScene.class, "console_pass_title" ),
				Messages.get( GardenScene.class, "console_pass_body" ),
				"", 16, false,
				Messages.get( GardenScene.class, "console_pass_ok" ),
				Messages.get( GardenScene.class, "console_pass_cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if (!positive) {
					return;
				}
				if (text != null && text.trim().equals( GardenData.CONSOLE_CODE )) {
					GardenData.consolePasswordOk();
					openConsole();
				} else {
					GardenData.consoleWrongPassword();
					long left = GardenData.consoleLockLeft();
					tip( left > 0
							? Messages.get( GardenScene.class, "console_locked", lockMinutes( left ) )
							: Messages.get( GardenScene.class, "console_pass_bad" ) );
				}
			}
		} );
	}

	/** 剩余锁定毫秒 → 分钟数（不足 1 分钟按 1 分钟报） */
	private static int lockMinutes( long ms ) {
		return (int) Math.max( 1, Math.ceil( ms / 60000.0 ) );
	}

	private void openConsole() {
		Sample.INSTANCE.play( Assets.Sounds.OPEN );
		//控制台作弊标记（玩家设定 2026-10-10 修订）：花园控制台是局外调试工具，不再标记任何存档。
		//作弊标记只由游戏内控制台（MenuPane 连点呼出）写入当前局存档（见 Dungeon.consoleCheated）。
		add( new ConsoleDialog() );
	}

	/** 花园控制台：刷种子（每种 +10 / 导入剪贴板码）、全部立即成熟、风暴藤概率切换 */
	private class ConsoleDialog extends Group {

		ConsoleDialog() {
			super();
			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			float pw = sheetWidth( 300f );
			float ph = 208f;
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			RenderedTextBlock t = renderTextBlock( 9 );
			t.hardlight( 0xFFFFFF );
			sheet.add( t );
			t.text( Messages.get( GardenScene.this, "console_title" ), (int)pw - 12 );
			t.setPos( align( px + (pw - t.width()) / 2f ), py + 6 );

			float y = py + 26;
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_add_all" ), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					int added = 0;
					for (GardenPlant gp : GardenPlant.values()) {
						GardenData.Stack st = new GardenData.Stack();
						st.plant = gp;
						st.count = 10;
						if (GardenData.bagAdd( st )) {
							added++;
						} else {
							GardenData.dropStack( 0, st );
						}
					}
					refreshAll();
					tip( Messages.get( GardenScene.this, "console_add_done", added ) );
				}
			} ) );
			y += 26;
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_mature" ), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					int n = GardenData.forceMatureAll();
					refreshAll();
					tip( Messages.get( GardenScene.this, "console_mature_done", n ) );
				}
			} ) );
			y += 26;
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_charm" ), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					//2026-10-26：不再直接改货币，改为发 1 个「护符道具」进花园背包（可自用，也可分享给玩家）
					GardenData.Stack st = new GardenData.Stack();
					st.item = GardenItem.CHARM;
					st.count = 1;
					boolean added = GardenData.bagAdd( st );
					//背包满就掉在花园地上，口径同「刷种子」
					if (!added) GardenData.dropStack( 0, st );
					refreshAll();
					tip( Messages.get( GardenScene.this,
							added ? "console_charm_bag" : "console_charm_full" ) );
				}
			} ) );
			y += 26;
			//皮肤宝箱改为输入编号发放指定皮肤，已有编号保持不变。
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_skinchest" ), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					openSkinChestConsoleInput();
				}
			} ) );
			y += 26;
			sheet.add( consoleBtn( stormvineLabel(), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					GardenData.STORMVINE_RAIN_CHANCE = GardenData.STORMVINE_RAIN_CHANCE >= 1f ? 0.25f : 1.0f;
					closeLayer( ConsoleDialog.this );
					openConsole();
				}
			} ) );
			y += 26;
			//2026-11-05：重置营地商店购买冷却（清固定商品+随机栏已购标记；货架不重掷、金币不动）
			//与「导入兑换码」并排放同一行，避免面板增高在手机横屏溢出
			float halfW = (pw - 16 - 8) / 2f;
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_import" ), px + 8, halfW, y, new Runnable() {
				@Override
				public void run() {
					closeLayer( ConsoleDialog.this );
					importTrade();
				}
			} ) );
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_reset_shop" ), px + 8 + halfW + 8, halfW, y, new Runnable() {
				@Override
				public void run() {
					MetaProgress.resetShopPurchaseCooldown();
					tip( Messages.get( GardenScene.this, "console_reset_shop_done" ) );
				}
			} ) );
			y += 26;
			sheet.add( consoleBtn( Messages.get( GardenScene.this, "console_close" ), px + 8, pw - 16, y, new Runnable() {
				@Override
				public void run() {
					closeLayer( ConsoleDialog.this );
				}
			} ) );
		}

		private String stormvineLabel() {
			boolean on = GardenData.STORMVINE_RAIN_CHANCE >= 1f;
			return Messages.get( GardenScene.this, on ? "console_rain_on" : "console_rain_off" );
		}

		private StyledButton consoleBtn( String labelText, float x, float w, float y, final Runnable run ) {
			StyledButton b = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, labelText ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					run.run();
				}
			};
			b.setSize( (int)w, 22 );
			b.setPos( align( x ), align( y ) );
			return b;
		}
	}

	private static String succubusStatus(){
		return Messages.get(WndHeroSkinShop.class, Badges.elfSuccubusUnlocked() ? "card_owned" : "elf_succubus_lock");
	}

	/** 花园控制台指定皮肤宝箱输入，编号从 1 开始。 */
	private void openSkinChestConsoleInput(){
		StringBuilder options = new StringBuilder();
		for (int i = 1; i <= com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade.skinCount(); i++){
			String id = com.shatteredpixel.shatteredpixeldungeon.garden.SkinChestTrade.skinIdAt( i );
			// The previous entry includes its achievement status; keep the adjacent name on its own line.
			boolean followsStatus = HeroSkin.ELF_SUCCUBUS.equals(SkinChestTrade.skinIdAt(i-1));
			if (i > 1) options.append(i % 2 == 0 && !followsStatus ? "     " : "\n");
			options.append(i).append(". ").append(Messages.get(WndHeroSkinShop.class, id + "_name"));
			if (HeroSkin.ELF_SUCCUBUS.equals(id)) options.append(" · ").append(succubusStatus());
		}
		add( new WndTextInput(
				Messages.get( GardenScene.class, "console_skinchest_input_title" ),
				Messages.get( GardenScene.class, "console_skinchest_input_body", options.toString() ),
				"", 4, false,
				Messages.get( GardenScene.class, "console_pass_ok" ),
				Messages.get( GardenScene.class, "console_pass_cancel" ), 9, 6, 9, CampPalette.windowWidth(220) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if (!positive) return;
				int index;
				try {
					index = Integer.parseInt( text == null ? "" : text.trim() );
				} catch (NumberFormatException e){
					tip( Messages.get( GardenScene.this, "console_skinchest_input_bad" ) );
					return;
				}
				String skinId = SkinChestTrade.skinIdAt(index);
				if (HeroSkin.ELF_SUCCUBUS.equals(skinId)){
					tip(Messages.get(WndHeroSkinShop.class, skinId + "_name") + " · " + succubusStatus());
					return;
				}
				if (!SkinChestTrade.isKnownSkinId(skinId) || HeroSkin.get(skinId) == null){
					tip( Messages.get( GardenScene.this, "console_skinchest_input_bad" ) );
					return;
				}
				GardenData.Stack st = new GardenData.Stack();
				st.item = GardenItem.SKIN_CHEST;
				st.skinChestId = skinId;
				st.count = 1;
				if (!GardenData.bagAdd( st )){
					tip( Messages.get( GardenScene.this, "console_skinchest_input_full" ) );
					return;
				}
				refreshAll();
				tip( Messages.get( GardenScene.this, "console_skinchest_input_done",
						Messages.get( WndHeroSkinShop.class, skinId + "_name" ) ) );
			}
		} );
	}

	/**
	 * 兑换码弹窗：显示码 + 一行金色说明 +（可选）一串白色清单 + 我的码 + 复制 / 关闭。
	 * 码在开窗之前就已经进过剪贴板了。
	 * <p>
	 * 种子交易传的是「几颗什么种、发码人那边当天什么价」；箱子赠送传的是「里面都有什么」——
	 * 送出去之前得让玩家看清送的是什么。
	 * <p>
	 * 底部那行「我的码」是给对方看的：对方拿它当收件人，才发得过来专属码。
	 * 收件人这时候可能还没打开过这个窗，所以被拒的提示里也带一份（见 {@link #importTrade}）。
	 */
	private class TradeDialog extends Group {

		TradeDialog( String titleText, String infoText, ArrayList<String> extra, final String code ) {
			super();

			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			float pw = sheetWidth( 148f );
			float btnH = 19f;

			RenderedTextBlock title = renderTextBlock( 9 );
			title.hardlight( palette.text );
			title.text( titleText, (int)pw - 12 );

			RenderedTextBlock info = renderTextBlock( 7 );
			info.hardlight( 0xF0D040 );
			info.text( infoText, (int)pw - 12 );

			int extraN = extra == null ? 0 : extra.size();
			RenderedTextBlock[] lines = new RenderedTextBlock[extraN];
			for (int i = 0; i < extraN; i++) {
				RenderedTextBlock t = renderTextBlock( 7 );
				t.hardlight( 0xFFFFFF );
				t.text( extra.get(i), (int)pw - 12 );
				lines[i] = t;
			}

			RenderedTextBlock body = renderTextBlock( 8 );
			body.hardlight( 0xFFFFFF );
			body.text( code, (int)pw - 12 );   //码长了会自动折行

			RenderedTextBlock hint = renderTextBlock( 6 );
			hint.hardlight( 0xB9C4A6 );
			hint.text( Messages.get( GardenScene.this, "trade_hint" ), (int)pw - 12 );

			final String mine = GardenData.playerCode();
			RenderedTextBlock myCode = renderTextBlock( 7 );
			myCode.hardlight( 0x8FC7FF );
			myCode.text( Messages.get( GardenScene.this, "trade_my_code", mine ) );

			float ph = 8 + title.height() + 3 + info.height() + 2;
			for (RenderedTextBlock t : lines) ph += t.height() + 1;
			ph += 4 + body.height() + 4 + hint.height() + 6 + btnH + 8 + btnH + 8;
			float px=0, py=0;
			Component sheet=sheetBody(this,pw,ph);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );  sheet.add( title );  y += title.height() + 3;
			info.setPos( align( px + (pw - info.width()) / 2f ), y );    sheet.add( info );   y += info.height() + 2;
			for (RenderedTextBlock t : lines) {
				t.setPos( align( px + (pw - t.width()) / 2f ), y );
				sheet.add( t );
				y += t.height() + 1;
			}
			y += 4;
			body.setPos( align( px + (pw - body.width()) / 2f ), y );    sheet.add( body );   y += body.height() + 4;
			hint.setPos( align( px + (pw - hint.width()) / 2f ), y );    sheet.add( hint );   y += hint.height() + 6;

			//我的码左、复制键右，挤一行，少占一块面板高度
			CampPalette.fit(myCode,pw-59,btnH-2);
			myCode.setPos( align( px + 8 ), align( y + (btnH - myCode.height()) / 2f ) );
			sheet.add( myCode );
			FrameButton copyMine = new FrameButton( null ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					Gdx.app.getClipboard().setContents( mine );
					tip( Messages.get( GardenScene.this, "trade_my_code_copied" ) );
				}
			};
			copyMine.setRect( px + pw - 8 - 40, align( y ), 40, btnH );
			sheet.add( copyMine );
			sheet.add( label( Messages.get( GardenScene.this, "trade_my_code_copy" ), copyMine, 6 ) );
			y += btnH + 8;

			final float half = (pw - 20) / 2f;
			FrameButton copy = new FrameButton( null ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					//剪贴板可能被别的东西顶掉了，这里再复制一次（开窗时已经复制过一遍）
					Gdx.app.getClipboard().setContents( code );
					tip( Messages.get( GardenScene.this, "trade_copied" ) );
				}
			};
			copy.setRect( px + 8, align( y ), half, btnH );
			sheet.add( copy );
			sheet.add( label( Messages.get( GardenScene.this, "trade_copy" ), copy, 7 ) );

			FrameButton close = new FrameButton( null ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					//必须 closeLayer 而不是 killAndErase：光摘下来那层全屏 blocker 还在吃点击
					closeLayer( TradeDialog.this );
					tradeDialog = null;
				}
			};
			close.setRect( px + 12 + half, align( y ), half, btnH );
			sheet.add( close );
			sheet.add( label( Messages.get( GardenScene.this, "trade_close" ), close, 7 ) );
		}
	}

	//******************************** 种子商店 ********************************

	/** 商店面板宽 / 种子格理想边长 / 每行几格 / 一屏露几行 */
	private static final float SHOP_W = 164f, SHOP_CELL = 46f;
	private static final int SHOP_COLS = 3, SHOP_ROWS = 2;

	/**
	 * 种子商店：点商人弹出，花营地金币买种子。
	 * <p>
	 * 价格用 {@link GardenData#todayPrice}（基础售价 × 当天系数），比基础价贵标红、便宜标绿，
	 * 后面括号里是相对基础价的涨跌幅。买下的种子直接进花园背包，
	 * 并播一段从格子飞到背包键的动画。
	 * <p>
	 * 一屏只露 {@link #SHOP_ROWS} 行，其余上下滑：12 种摊成 4 行，面板不用为了「一屏放完」
	 * 把格子压到看不清。
	 */
	/** 价格行：`29(+25%)`；涨跌各一个文案键（% 在文案里得写 %% 才是字面量）。商店格和数量面板共用 */
	private static String priceLine( int today, int base, int diff ) {
		if (diff == 0 || base <= 0) {
			return Messages.get( GardenScene.class, "shop_price_flat", today );
		}
		int pct = Math.round( Math.abs( diff ) * 100f / base );
		return Messages.get( GardenScene.class,
				diff > 0 ? "shop_price_up" : "shop_price_down", today, pct );
	}

	private class ShopDialog extends Group {

		private final float pw;
		/** 金币行自身的纵坐标：买了东西要改写余额，得知道往哪儿摆回去 */
		private float goldY;
		private RenderedTextBlock goldText;
		/** 种子列表；拖着列表松手时用它分辨「刚才是在滚还是在点」 */
		private ShopScroll scroll;
		/** 网格里的每格：买完要按新的每日额度重刷（哪些格子变成「已限购」） */
		private final ArrayList<ShopCell> cells = new ArrayList<>();
		/** 花园背包扩容按钮（2026-10-11）：买过就禁用并显示「已扩容」 */
		private StyledButton bagExpandBtn;

		ShopDialog() {
			super();

			add( new ColorBlock( W, H, SCRIM ) );
			add( blocker( 0, 0, W, H ) );

			pw = sheetWidth( phone ? 226f : SHOP_W );
			//种子草不进商店：它只在打草 / 通关奖励箱里掉（买得到就没意义了），其余 14 种照旧
			final ArrayList<GardenPlant> sellable = new ArrayList<>();
			for (GardenPlant gp : GardenPlant.values()) {
				//种子草不进商店：只在打草 / 通关奖励箱里掉。
				//精灵之树/黄金莲种是围攻事件全局一次性奖励，也绝不能进商店。
				if (gp != GardenPlant.SEEDGRASS
						&& gp != GardenPlant.ELFTREE
						&& gp != GardenPlant.GOLDENLOTUS) {
					sellable.add( gp );
				}
			}
			final GardenPlant[] all = sellable.toArray( new GardenPlant[0] );
			final float btnH = phone ? 22f : 18f;

			RenderedTextBlock title = renderTextBlock( phone ? 10 : 9 );
			title.hardlight( palette.text );
			title.text( Messages.get( GardenScene.class, "shop_title" ), (int)pw - 20 );

			goldText = renderTextBlock( 7 );
			goldText.hardlight( 0xF0D040 );
			goldText.text( Messages.get( GardenScene.class, "shop_gold", MetaProgress.bankedGold() ), (int)pw - 20 );

			//格子边长按「一屏 SHOP_ROWS 行」定：先按理想值，屏幕太矮就整体压（下限 26，再小图标就糊）
			//底部 chrome 里除了「离开」按钮，还多留了「背包扩容」一行（2026-10-11）
			float chrome = 8 + title.height() + 2 + goldText.height() + 6 + 8 + (btnH + 4) + btnH + 8;
			float cellCap = phone ? 64f : SHOP_CELL;
			float cell=Math.max(26,Math.min(cellCap,(int)((pw-16)/SHOP_COLS)));

			int rows = (all.length + SHOP_COLS - 1) / SHOP_COLS;

			float gridW = SHOP_COLS * cell;
			int visibleRows = phone ? 3 : SHOP_ROWS;
			float viewH=Math.min(visibleRows*cell,sheetHeight()-chrome);
			float ph = chrome + viewH;
			float px = sheetX(pw);
			float py = sheetY(ph);

			ColorBlock panel = new ColorBlock( pw, ph, PANEL );
			panel.x = px;
			panel.y = py;
			add( panel );
			rim(this,panel);

			float y = py + 8;
			title.setPos( align( px + (pw - title.width()) / 2f ), y );
			add( title );
			y += title.height() + 2;
			goldY = y;
			goldText.setPos( align( px + (pw - goldText.width()) / 2f ), goldY );
			add( goldText );
			y += goldText.height() + 6;

			//种子摊成一张网格放进滚动面板，面板只露两行高
			Component grid = new Component();
			grid.setSize( gridW, rows * cell );
			//滚动面板得先建、格子后塞：ScrollPane 构造时就注册了指针监听，而指针是后注册的先收到
			//（Signal stackMode）。格子要是先建，就会被面板的 PointerController 抢在头里吃掉按下事件，
			//格子的 hotArea 连按下都收不到 —— 点谁都没反应。跟 SPD 自己的 ScrollPane 用法一个顺序。
			scroll = new ShopScroll( grid );
			for (int i = 0; i < all.length; i++) {
				ShopCell c = new ShopCell( all[i] );
				c.allowScrollDrag();
				c.setRect( (i % SHOP_COLS) * cell, (i / SHOP_COLS) * cell, cell, cell );
				grid.add( c );
				cells.add( c );
			}
			scroll.setRect( align( px + (pw - gridW) / 2f ), align( y ), gridW, viewH );
			add( scroll );
			y += viewH + 8;

			//花园背包扩容（2026-10-11）：一次性购买、全局仅一次；买过就禁用并显示「已扩容」
			bagExpandBtn = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "" ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					askBagExpand();
				}
			};
			bagExpandBtn.setSize( (int)(pw - 16), (int)btnH );
			bagExpandBtn.setPos( align( px + 8 ), align( y ) );
			add( bagExpandBtn );
			y += btnH + 4;
			refreshBagExpandBtn();

			StyledButton close = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
					Messages.get( GardenScene.class, "shop_close" ) ) {
				@Override
				protected void onClick() {
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
					//必须 closeLayer 而不是 killAndErase：光摘下来，那层全屏 blocker 还在吃点击
					closeLayer( ShopDialog.this );
					refreshAll();
				}
			};
			close.setSize( (int)(pw - 16), (int)btnH );
			close.setPos( align( px + 8 ), align( y ) );
			add( close );
		}

		/**
		 * 会滚动的种子列表：顺便记一笔「这次手势有没有拖动过」。
		 * <p>
		 * 格子既要点得到、又得让手指在它上面拖得动列表，所以格的 hotArea 不拦指针（见
		 * {@link ShopCell}）。代价是拖着列表松手时手指底下那格照样会算一次点击——那就买错种子了。
		 * 这里把父类的 PointerController 换成会记账的版本，拖过的手势一律不当点击。
		 */
		private class ShopScroll extends ScrollPane {

			boolean dragged = false;

			ShopScroll( Component content ) {
				super( content );
				//相机得先接上：这个面板在弹层挂到场景上之前就 setRect 了，
				//父链走不通 → camera() 返回 null → 空指针（同 sceneScroll 的注释）
				camera = GardenScene.this.camera();
			}

			@Override
			protected void createChildren() {
				//不调 super：父类那个 controller 要换掉，thumb 得跟着自己补一遍
				controller = new PointerController() {
					@Override
					protected void onPointerDown( PointerEvent event ) {
						dragged = false;   //每次按下重新记
					}

					@Override
					protected void onDrag( PointerEvent event ) {
						super.onDrag( event );
						//手指按下去总有几像素抖动，手指一动就记「拖过」的话，正常点一下也会被吞掉（列表就点不开了）。
						//阈值取父类真正开拖的那个：defaultZoom * 8
						if (PointF.distance( event.current, event.start ) > PixelScene.defaultZoom * 8) {
							dragged = true;
						}
					}
				};
				add( controller );

				thumb = new ColorBlock( 1, 1, THUMB_COLOR );
				thumb.am = THUMB_ALPHA;
				add( thumb );
			}
		}

		/** 改写余额那一行；文字宽度会变，所以得按新宽度重新居中 */
		private void updateGold() {
			goldText.text( Messages.get( GardenScene.class, "shop_gold", MetaProgress.bankedGold() ), (int)pw - 20 );
			float px = sheetX(pw);
			goldText.setPos( align( px + (pw - goldText.width()) / 2f ), goldY );
		}

		/** 买完重刷每一格：额度买到 0 的种子要立刻显示「已限购」 */
		private void refreshCells() {
			for (ShopCell c : cells) {
				c.refresh();
			}
		}

		/**
		 * 背包扩容按钮的状态：买过 → 文案换「已扩容」并禁用（{@code enable(false)} 会连点击一起关掉）；
		 * 没买过 → 显示「扩容 +N 格（价格）」，钱不够就置灰（点了也会给一句提示）。
		 */
		private void refreshBagExpandBtn() {
			if (bagExpandBtn == null) {
				return;
			}
			if (GardenData.bagExpanded()) {
				bagExpandBtn.text( Messages.get( GardenScene.class, "shop_bagexpand_done" ) );
				bagExpandBtn.enable( false );
			} else {
				bagExpandBtn.text( Messages.get( GardenScene.class, "shop_bagexpand_btn",
						GardenData.BAG_EXPAND_SLOTS, GardenData.BAG_EXPAND_PRICE ) );
				bagExpandBtn.enable( MetaProgress.bankedGold() >= GardenData.BAG_EXPAND_PRICE );
			}
		}

		/**
		 * 点「背包扩容」：已买过 / 钱不够都先拦下；够就确认后扣款扩容。
		 * <p>
		 * 严格防重三道：① 点的时候先看 {@link GardenData#bagExpanded()}；② 确认回调里再看一次；
		 * ③ 扣款必须发生在 {@link GardenData#buyBagExpand()} <b>返回 true 之后</b>——
		 * 万一没买到就一分不扣，绝不会出现「钱花了格没加」或者重复扣款。
		 */
		private void askBagExpand() {
			if (GardenData.bagExpanded()) {
				tip( Messages.get( GardenScene.this, "shop_bagexpand_bought" ) );
				return;
			}
			final int price = GardenData.BAG_EXPAND_PRICE;
			if (MetaProgress.bankedGold() < price) {
				tip( Messages.get( GardenScene.this, "shop_no_gold", price ) );
				return;
			}
			confirm( Messages.get( GardenScene.this, "shop_bagexpand_ask", price, GardenData.BAG_EXPAND_SLOTS ),
					new Runnable() {
				@Override
				public void run() {
					//防重：确认框弹到点确认之间，理论上不会被别处买走，这里兜一次底
					if (GardenData.bagExpanded()) {
						return;
					}
					//先真的买到（内部已落盘），再去扣钱——反过来的话买失败就白扣了
					if (!GardenData.buyBagExpand()) {
						return;
					}
					MetaProgress.withdraw( price );
					MetaProgress.saveGlobal( true );
					Sample.INSTANCE.play( Assets.Sounds.PLANT );

					//容量变了必须重建背包面板：BagPanel 的格子数是构造时按容量定死的
					rebuildBagPanel();
					updateGold();
					refreshBagExpandBtn();
					tip( Messages.get( GardenScene.this, "shop_bagexpand_ok",
							GardenData.BAG_EXPAND_SLOTS, GardenData.bagCapacity() ) );
					refreshAll();
				}
			} );
		}

		/**
		 * 点一格种子：先看买不买得起、装不装得下，再弹数量面板。
		 * <p>
		 * 「装得下」跟颗数无关（一叠就是一格），所以在挑数量之前就能判死——
		 * 别让玩家挑完数量才被拒，那纯粹是白点一通。
		 */
		private void openBuy( GardenPlant p ) {
			Sample.INSTANCE.play( Assets.Sounds.CLICK );

			//每日限购（星辰花 2 / 地根草 4 / 其余 8，本地 0 点换日）
			if (GardenData.buyLeft( p ) <= 0) {
				tip( Messages.get( GardenScene.this, "shop_limit_none", p.buyLimit() ) );
				return;
			}

			int unit = Math.max( 1, GardenData.todayPrice( p ) );
			if (MetaProgress.bankedGold() < unit) {
				tip( Messages.get( GardenScene.this, "shop_no_gold", unit ) );
				return;
			}
			if (!GardenData.canAdd( p )) {
				tip( Messages.get( GardenScene.this, "shop_bag_full" ) );
				return;
			}

			GardenScene.this.add( new BuyDialog( p ) );
		}

		/** 商店里的一格种子：图标 + 价格行，点一下买一颗 */
		private class ShopCell extends Button {

			private final GardenPlant plant;
			private NinePatch bg;
			private Image icon;
			private RenderedTextBlock name;
			private RenderedTextBlock price;

			ShopCell( GardenPlant plant ) {
				//createChildren 是 super() 里跑的，那时 plant 还是 null，所以帧/文案只能在这里补
				this.plant = plant;
				icon.frame( ItemSpriteSheet.film.get( plant.seedSprite ) );
				name.text( plant.displayName() );
				refresh();
			}

			/**
			 * 按「今天还剩几颗」刷图标与价格行。买完得重刷一次——
			 * 否则额度买到 0 的那格还挂着正常价格，非关掉商店再开才更新。
			 */
			void refresh() {
				if (GardenData.buyLeft( plant ) <= 0) {
					//今日额度用光：整格压暗、价格行换成「已限购」
					icon.hardlight( 0x666666 );
					name.hardlight( 0x888888 );
					price.text( Messages.get( GardenScene.class, "shop_limit_sold" ) );
					price.hardlight( 0x777777 );
				} else {
					icon.hardlight( 0xFFFFFF );
					name.hardlight( palette.text );
					int today = GardenData.todayPrice( plant );
					int base = plant.seedPrice();
					int diff = today - base;
					price.text( priceLine( today, base, diff ) );
					//贵标红、便宜标绿、一样就金色——扫一眼就知道今天该不该买
					price.hardlight( diff > 0 ? 0xFF6A5A : diff < 0 ? 0x7FE08A : 0xF0D040 );
				}
				//文案换了宽度就变，已经定过位的格子得重新居中（构造期 size 还是 0，交给 layout）
				if (width() > 0) {
					layoutTexts();
				}
			}

			private void layoutTexts() {
				boolean showName = height() >= 48f;
				name.visible = showName;
				CampPalette.fit( price, width() - 6, 8 );
				price.setPos( align( x + (width() - price.width()) / 2f ), bottom() - price.height() - 3 );
				if (showName) {
					CampPalette.fit( name, width() - 6, 8 );
					name.setPos( align( x + (width() - name.width()) / 2f ), price.top() - name.height() - 1 );
				}
			}

			@Override
			protected void createChildren() {
				super.createChildren(); //Button 的 hotArea 必须由父类建，漏了就不响应点击
				//别拦指针：手指落在这格上也得能把列表拖起来（靠 ShopScroll 分辨「拖过没有」）
				hotArea.blockLevel = PointerArea.NEVER_BLOCK;
				bg = GardenChrome.patch( skinId, GardenChrome.Part.SLOT );
				add( bg );
				icon = new Image( Assets.Sprites.ITEMS );   //帧留到构造体里给，那时 plant 才有值
				add( icon );
				name = renderTextBlock( 6 );
				name.hardlight( palette.text );
				add( name );
				price = renderTextBlock( 6 );
				price.hardlight( 0xF0D040 );
				add( price );
			}

			@Override
			protected void layout() {
				super.layout(); //Button 在这里给 hotArea 定尺寸，不调就点不动
				bg.size( width() - 2, height() - 2 );
				bg.x = x + 1;
				bg.y = y + 1;

				layoutTexts();

				float textTop = name.visible ? name.top() : price.top();
				//图标给下面文案让位，在上半格居中（origin 取中心，缩放才不会往右下飘）
				icon.origin.set( icon.width / 2f, icon.height / 2f );
				icon.scale.set( phone ? 1.6f : 1.4f );
				icon.x = Math.round( x + width() / 2f - icon.width / 2f );
				icon.y = Math.round( y + (textTop - y) / 2f - icon.height / 2f );
			}

			@Override
			protected void onClick() {
				if (scroll != null && scroll.dragged) return;   //拖着列表松的手，不算点
				openBuy( plant );
			}
		}

		/**
		 * 挑数量的小面板：−／数值／＋，点数值直接敲数字，确认买整批。
		 * <p>
		 * 上限就是「买得起的颗数」——背包那关跟颗数无关（一叠占一格），进面板前已经确认装得下了，
		 * 所以上限之内点确定必定成交，不会出现扣了钱没收到货。
		 */
		private class BuyDialog extends Group {

			private static final float PW = 150f, BTN_H = 18f, BOX = 26f;
			private final float startY;
			/** 输入框位数：三位够到 999 上限 */
			private static final int MAX_DIGITS = 3;

			private final GardenPlant plant;
			private final int unit;
			private final int max;
			private int qty = 1;

			/** 面板几何：飞行动画要从面板上飞出去，得留着自己算出来的这几个数 */
			private float px, py, pw;
			private float totalY;
			private StyledButton numBtn;
			private RenderedTextBlock totalText;

			BuyDialog( GardenPlant plant ) {
				super();

				this.plant = plant;
				this.unit = Math.max( 1, GardenData.todayPrice( plant ) );
				//上限 = 买得起的颗数 与 今日剩余额度 取小；钱不够一颗时商店那格已经拦住了，这里兜个 1 免得除零
				this.max = Math.max( 1, Math.min( 999, Math.min( MetaProgress.bankedGold() / unit,
						GardenData.buyLeft( plant ) ) ) );

				add( new ColorBlock( W, H, SCRIM ) );
				add( blocker( 0, 0, W, H ) );

				pw = sheetWidth( PW );

				int base = plant.seedPrice();
				int diff = unit - base;

				RenderedTextBlock name = renderTextBlock( 8 );
				name.hardlight( 0xFFFFFF );
				name.text( plant.displayName(), (int)pw - 20 );

				RenderedTextBlock price = renderTextBlock( 7 );
				price.hardlight( diff > 0 ? 0xFF6A5A : diff < 0 ? 0x7FE08A : 0xF0D040 );
				price.text( Messages.get( GardenScene.class, "shop_qty_unit",
						priceLine( unit, base, diff ) ), (int)pw - 20 );

				totalText = renderTextBlock( 7 );
				totalText.hardlight( 0xF0D040 );
				//文案必须在这里就写上：下面算 ph 和 gold 的纵坐标都要用 totalText.height()，
				//空文本的高度是 0——那样 gold 会被贴着 totalText 摆（少算一行），
				//「总价」和「营地金币」就叠成一行糊在一起。初始数量 1，与收尾的 setQty(1) 一致
				totalText.text( Messages.get( GardenScene.class, "shop_qty_total", unit ) );

				//今日额度：数量上限就是它，所以摆在这一行正上方，改数量时看得见
				RenderedTextBlock limit = renderTextBlock( 6 );
				limit.hardlight( 0xBBBBBB );
				limit.text( Messages.get( GardenScene.class, "shop_limit_left",
						GardenData.buyLeft( plant ), plant.buyLimit() ), (int)pw - 20 );

				RenderedTextBlock gold = renderTextBlock( 7 );
				gold.hardlight( 0xBBBBBB );
				gold.text( Messages.get( GardenScene.class, "shop_gold", MetaProgress.bankedGold() ), (int)pw - 20 );

				float ph = 8 + name.height() + 2 + price.height() + 2 + limit.height() + 8 + BOX + 6
						+ totalText.height() + 2 + gold.height() + 8 + BTN_H + 8;
				px=0;
				py=0;
				startY=sheetY(Math.min(ph,sheetHeight()));
				Component sheet=sheetBody(this,pw,ph);

				float y = py + 8;
				sheet.add( name );
				name.setPos( align( px + (pw - name.width()) / 2f ), y );
				y += name.height() + 2;
				sheet.add( price );
				price.setPos( align( px + (pw - price.width()) / 2f ), y );
				y += price.height() + 2;
				sheet.add( limit );
				limit.setPos( align( px + (pw - limit.width()) / 2f ), y );
				y += limit.height() + 8;

				//---- 数量行：− 数值 ＋ ----
				float minusX = align( px + (pw - (BOX * 3 + 8)) / 2f );
				StyledButton minus = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "-" ) {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						setQty( qty - 1 );
					}
				};
				minus.setSize( (int)BOX, (int)BOX );
				minus.setPos( minusX, align( y ) );
				sheet.add( minus );

				numBtn = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "" ) {
					@Override
					protected void onClick() {
						askQty();
					}
				};
				numBtn.setSize( (int)(BOX + 8), (int)BOX );
				numBtn.setPos( align( minus.right() ), align( y ) );
				sheet.add( numBtn );

				StyledButton plus = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR, "+" ) {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						setQty( qty + 1 );
					}
				};
				plus.setSize( (int)BOX, (int)BOX );
				plus.setPos( align( numBtn.right() ), align( y ) );
				sheet.add( plus );

				y += BOX + 6;
				totalY = y;
				sheet.add( totalText );
				y += totalText.height() + 2;
				sheet.add( gold );
				gold.setPos( align( px + (pw - gold.width()) / 2f ), y );
				y += gold.height() + 8;

				//---- 确认 / 取消 ----
				float half = (pw - 16 - 8) / 2f;
				StyledButton buy = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
						Messages.get( GardenScene.class, "shop_qty_buy" ) ) {
					@Override
					protected void onClick() {
						pay();
					}
				};
				buy.setSize( (int)half, (int)BTN_H );
				buy.setPos( align( px + 8 ), align( y ) );
				sheet.add( buy );

				StyledButton cancel = new CampPalette.Action( Chrome.Type.GREY_BUTTON_TR,
						Messages.get( GardenScene.class, "shop_qty_cancel" ) ) {
					@Override
					protected void onClick() {
						Sample.INSTANCE.play( Assets.Sounds.CLICK );
						closeLayer( BuyDialog.this );
					}
				};
				cancel.setSize( (int)half, (int)BTN_H );
				cancel.setPos( align( buy.right() + 8 ), align( y ) );
				sheet.add( cancel );

				setQty( 1 );   //数值/总价文案得等控件建完才能写
			}

			/** 改数量：越界一律静默压回 [1, max]，所以确认时不会碰上「买不起」 */
			private void setQty( int n ) {
				qty = Math.max( 1, Math.min( max, n ) );
				numBtn.text( String.valueOf( qty ) );
				totalText.text( Messages.get( GardenScene.class, "shop_qty_total", unit * qty ) );
				totalText.setPos( align( px + (pw - totalText.width()) / 2f ), totalY );
			}

			/** 点数值直接敲：空/乱输当 1，超上限压到上限——都按「静默改成限制内」办 */
			private void askQty() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				GardenScene.this.add( new WndTextInput(
						Messages.get( GardenScene.class, "shop_qty_input_title" ),
						Messages.get( GardenScene.class, "shop_qty_input_body", max ),
						String.valueOf( qty ), MAX_DIGITS, false,
						Messages.get( GardenScene.class, "shop_qty_buy" ),
						Messages.get( GardenScene.class, "shop_qty_cancel" ) ) {
					@Override
					public void onSelect( boolean positive, String text ) {
						if (!positive || text == null) {
							return;
						}
						int n;
						try {
							n = Integer.parseInt( text.trim() );
						} catch (NumberFormatException e) {
							n = 1;
						}
						setQty( n );
					}
				} );
			}

			/**
			 * 成交：先确认钱够、背包装得下，再扣款发货。
			 * <p>
			 * 顺序要紧——装不下就一分不扣。{@link MetaProgress#withdraw} 只在余额够时才扣，
			 * 但装不下时压根不该走到扣款那一步。
			 */
			private void pay() {
				int price = unit * qty;
				if (MetaProgress.bankedGold() < price) {
					tip( Messages.get( GardenScene.this, "shop_no_gold", price ) );
					return;
				}
				//每日额度：点开面板时就把数量上限压住了，这里兜一次底。
				//必须赶在 bagAdd 之前——不然种子收了、钱也扣了，额度却记不上。
				int left = GardenData.buyLeft( plant );
				if (qty > left) {
					tip( Messages.get( GardenScene.this, "shop_limit_none", plant.buyLimit() ) );
					return;
				}

				GardenData.Stack st = new GardenData.Stack();
				st.plant = plant;
				st.count = qty;
				if (!GardenData.bagAdd( st )) {
					tip( Messages.get( GardenScene.this, "shop_bag_full" ) );
					return;
				}

				GardenData.recordBuy( plant, qty );
				MetaProgress.withdraw( price );
				//余额是跨局数据，跟收获一样必须立刻落盘，不能等脏标记
				MetaProgress.saveGlobal( true );

				//获得音由 SeedFly 落地那一下出（同一声别在这儿先播一遍，不然 0.65 秒里响两次）
				fx.add( new SeedFly( sheetX(pw)+pw/2f, startY+8f, new GardenPlant[]{ plant }, FlyTo.BAG, 0f ) );

				//只收掉这个小面板，商店留着——接着买别的种子
				closeLayer( BuyDialog.this );
				//额度变了：把这一格（以及别的格子）的价格行 / 已限购状态刷成新的
				ShopDialog.this.refreshCells();
				updateGold();
				refreshAll();
			}
		}
	}

	//******************************** 一键收获（金币） ********************************

	/** 建一键收获按钮与金币计数：按钮摆在底栏上方靠左（手持槽居中，不冲突） */
	private void buildHarvestAll() {
		harvestAllBtn = new FrameButton( itemIcon( ItemSpriteSheet.GOLD, 0, 0 ) ) {
			@Override
			protected void onClick() {
				Sample.INSTANCE.play( Assets.Sounds.CLICK );
				openHarvestAll();
			}
		};
		harvestAllBtn.setRect(harvestX,harvestY,navSize,navSize);
		add( harvestAllBtn );

		goldCounter = new GoldCounter();
		goldCounter.visible = false;
		add( goldCounter );
	}

	/** 一键收获：先确认，再把所有成熟植物折成金币 */
	private void openHarvestAll() {
		int total = GardenData.matureGoldTotal();
		if (total <= 0) {
			tip( "没有可收获的成熟植物" );
			return;
		}
		confirm( "一键收获所有成熟植物并转化为金币？\n预计获得 " + total + " 金币", new Runnable() {
			@Override
			public void run() {
				doHarvestAll();
			}
		} );
	}

	/** 一键收获结算：先收走，再逐株播放「金币掉在植物位置 → 延迟飞入背包」 */
	private void doHarvestAll() {
		ArrayList<int[]> detail = GardenData.harvestAllForGold();
		if (detail.isEmpty()) {
			tip( "没有可收获的成熟植物" );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.PLANT );
		refreshAll();
		if (goldCounter != null) goldCounter.begin();

		//每株的飞入依次错开：先掉在植物位置，延迟 0.7~2s 后依次飞入背包
		float delay = 0.7f;
		for (int[] d : detail) {
			int idx = d[0];
			int goldVal = d[1];
			//每 50 金币掉 1 枚（上限 20 枚，避免卡顿）
			int coins = Math.max( 1, Math.min( 20, goldVal / 50 ) );
			fx.add( new CoinFly( cells[idx].centerX(), cells[idx].centerY(), coins, goldVal, delay ) );
			delay = Math.min( 2f, delay + 0.2f );
		}
	}

	/** 一键收获的金币：先在植物位置掉成一堆，延迟后依次飞入背包，落地逐枚入账 */
	private class CoinFly extends Group {
		private static final float FLY = 0.6f, STAGGER = 0.06f;

		private final Image[] coins;
		private final int[] amount;
		private final float[] x0, y0, start;
		private final boolean[] landed;
		private final float tx, ty;
		/** 落地时是否真的把金币存入营地；false = 纯演出（入账已由数据层完成） */
		private final boolean credit;
		private float delay, life = 0f;

		CoinFly( float sx, float sy, int count, int totalGold, float delay ) {
			this( sx, sy, count, totalGold, delay, true );
		}

		CoinFly( float sx, float sy, int count, int totalGold, float delay, boolean credit ) {
			super();
			this.credit = credit;
			this.delay = Math.max( 0f, delay );
			tx = centerX( bagBtn );
			ty = centerY( bagBtn );

			coins = new Image[count];
			amount = new int[count];
			x0 = new float[count];
			y0 = new float[count];
			start = new float[count];
			landed = new boolean[count];

			int base = totalGold / count;
			int rem = totalGold - base * count;
			for (int i = 0; i < count; i++) {
				amount[i] = base + (i == count - 1 ? rem : 0);
				Image ic = itemIcon( ItemSpriteSheet.GOLD, 0, 0 );
				ic.origin.set( ic.width / 2f, ic.height / 2f );
				ic.scale.set( 1.4f );
				coins[i] = ic;
				x0[i] = sx + (i - (count - 1) / 2f) * 8f;
				y0[i] = sy;
				start[i] = i * STAGGER;
				ic.x = x0[i] - ic.width / 2f;
				ic.y = y0[i] - ic.height / 2f;
				add( ic );
			}
		}

		@Override
		public void update() {
			super.update();
			if (delay > 0f) {
				delay -= Game.elapsed;
				return;
			}
			life += Game.elapsed;
			boolean allDone = true;
			for (int i = 0; i < coins.length; i++) {
				float p = (life - start[i]) / FLY;
				if (p < 0f) { allDone = false; continue; }
				if (p >= 1f) {
					if (!landed[i]) {
						landed[i] = true;
						coins[i].visible = false;
						if (credit) MetaProgress.deposit( amount[i] );
						if (goldCounter != null) goldCounter.add( amount[i] );
					}
				} else {
					allDone = false;
					float e = p * p * (3f - 2f * p);
					float arc = (i % 2 == 0 ? -10f : 10f) * (float)Math.sin( e * Math.PI );
					coins[i].x = x0[i] + (tx - x0[i]) * e - coins[i].width / 2f;
					coins[i].y = y0[i] + (ty - y0[i]) * e + arc - coins[i].height / 2f;
				}
			}
			if (allDone) {
				MetaProgress.saveGlobal( true );
				killAndErase();
			}
		}
	}

	/** 顶部金币计数：显示本次一键收获累计入账；每增加一次弹一下；3 秒无新增渐隐 */
	private class GoldCounter extends Group {
		private static final float POP = 0.08f, IDLE_HIDE = 3f;

		private final Image icon;
		private final RenderedTextBlock amountText, deltaText;
		private final float bx, iconCx, iconCy;
		private int total = 0, delta = 0;
		private float pop = 0f, idle = IDLE_HIDE, fa = 0f, flameAcc = 0f;

		GoldCounter() {
			super();
			float bw = 100, bh = 18;
			bx = align( (W - bw) / 2f );
			float by = align( barT - slotH - 6 - bh );
			iconCx = bx + 9;
			iconCy = by + bh / 2f;

			icon = itemIcon( ItemSpriteSheet.GOLD, 0, 0 );
			icon.origin.set( icon.width / 2f, icon.height / 2f );
			icon.x = iconCx - icon.width / 2f;
			icon.y = iconCy - icon.height / 2f;
			add( icon );

			amountText = renderTextBlock( 9 );
			amountText.hardlight( 0x8CE04A );
			add( amountText );

			deltaText = renderTextBlock( 7 );
			deltaText.hardlight( 0x8CE04A );
			add( deltaText );

			relayout();
		}

		void begin() {
			total = 0; delta = 0; pop = 0f; fa = 0f; idle = 0f; flameAcc = 0f;
			visible = true;
			relayout();
			applyAlpha();
		}

		void add( int g ) {
			total += g; delta += g; pop = POP; idle = 0f;
			visible = true;
			relayout();
			applyAlpha();
		}

		private void relayout() {
			amountText.text( String.valueOf( total ) );
			amountText.setPos( align( bx + 18 ), iconCy - amountText.height() / 2f );
			deltaText.text( delta > 0 ? "+" + delta : "" );
			deltaText.setPos( align( bx + 20 + amountText.width() ), iconCy - deltaText.height() / 2f );
		}

		private void applyAlpha() {
			icon.alpha( fa );
			amountText.alpha( fa );
			deltaText.alpha( fa );
		}

		private int tier() {
			return Math.min( 3, total / 500 );
		}

		private float tierScale() {
			return 1f + tier() * 0.08f;
		}

		@Override
		public void update() {
			super.update();

			//弹一下：0.08s 内放大再回落；颜色档越高整体略大
			float s = tierScale();
			if (pop > 0f) {
				pop -= Game.elapsed;
				s *= 1f + 0.5f * Math.max( 0f, pop / POP );
			}
			icon.scale.set( s );
			icon.x = iconCx - icon.width / 2f;
			icon.y = iconCy - icon.height / 2f;

			//3 秒无新增 → 渐隐；有新增时渐显
			if (idle < IDLE_HIDE) {
				idle += Game.elapsed;
				fa = Math.min( 1f, fa + Game.elapsed * 5f );
			} else {
				fa -= Game.elapsed;
				if (fa <= 0f) {
					fa = 0f;
					applyAlpha();
					visible = false;
					return;
				}
			}
			applyAlpha();

			//颜色分档：绿 → 橙 → 红 → 彩虹
			int color;
			switch (tier()) {
				case 0: color = 0x8CE04A; break;
				case 1: color = 0xFFA640; break;
				case 2: color = 0xE06060; break;
				default: color = rainbowColor(); break;
			}
			amountText.hardlight( color );
			deltaText.hardlight( color );

			//彩虹档：火焰粒子
			if (tier() == 3) {
				flameAcc += Game.elapsed;
				if (flameAcc >= 0.05f) {
					flameAcc = 0f;
					PixelParticle flame = new PixelParticle();
					flame.reset( iconCx, iconCy, 0xFF8A2A, 1, 0.45f );
					flame.speed.y = -34f;
					flame.acc.y = 60f;
					GardenScene.this.add( flame );
				}
			}
		}

		private int rainbowColor() {
			float t = (Game.timeTotal * 0.6f) % 1f;
			float h = t * 6f;
			int i = (int)h;
			float f = h - i;
			float q = 1f - f;
			float r, g, b;
			switch (i % 6) {
				case 0: r = 1f; g = f; b = 0f; break;
				case 1: r = q; g = 1f; b = 0f; break;
				case 2: r = 0f; g = 1f; b = f; break;
				case 3: r = 0f; g = q; b = 1f; break;
				case 4: r = f; g = 0f; b = 1f; break;
				default: r = 1f; g = 0f; b = q; break;
			}
			int ri = Math.round( r * 255 ), gi = Math.round( g * 255 ), bi = Math.round( b * 255 );
			return (ri << 16) | (gi << 8) | bi;
		}
	}
}

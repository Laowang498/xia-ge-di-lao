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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.glwrap.Texture;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.AvailableUpdateData;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleDoll;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleElfDefense;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleSkin;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleSkinBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleThrone;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndAnnouncement;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.glwrap.Blending;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.ColorMath;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.RectF;

public class TitleScene extends PixelScene {

	private Image title;
	private Fireball leftFB;
	private Fireball rightFB;
	private Image signs;

	private StyledButton btnPlay;
	private StyledButton btnHome;
	private StyledButton btnCamp;
	private StyledButton btnRankings;
	private StyledButton btnJournal;
	private StyledButton btnData;
	private StyledButton btnChanges;
	private StyledButton btnSettings;
	private StyledButton btnAbout;
	private StyledButton btnOtherModes;

	private BitmapText version;
	/** 版本号原始颜色；检测到有新版本时临时改成红色 */
	private int versionBaseColor;
	/** 当前版本号是否处于“有新版本”的红色状态 */
	private boolean versionAlert;
	private IconButton btnFade;
	private ExitButton btnExit;
	private ColorBlock titlePlate;
	/** 按钮区衬底：经典/A/B/C 为 ColorBlock；皮肤 D 为石板风 NinePatch（两者都支持 size/alpha） */
	private Visual btnPanel;

	// 品牌和群号；只在主界面渲染一次，王座不显示群号。
	private static final String QQ_GROUP = "Q群：1136068033";
	private static final String TITLE_WORDMARK = "interfaces/title_menu/wordmark_gold.png";
	private static final String ENTRY_FRAME = "interfaces/title_menu/entry_frame.png";
	private static final String ENTRY_LABEL = "interfaces/title_menu/entry_label_zh.png";
	private RenderedTextBlock modBrand, contactLine;
	private ColorBlock optimizedDivider;
	private Image customLogo;
	private static SmartTexture throneEye;
	private NinePatch throneEyeBacking;
	private ColorBlock throneCaptionRule;
	private boolean optimizedUI;

	/** 当前主界面皮肤（0 经典 / 1 幽窟晶光 / 2 终焉龙焰 / 3 精灵之森 / 4 克苏鲁王座） */
	private int skin;
	/** 皮肤 D 的王座（石板 + 坐姿 + 青火）；其它皮肤为 null */
	private TitleThrone throne;
	/** 主界面玩偶（12 挑战通关解锁；任意皮肤都显示） */
	private TitleDoll doll, succubusDoll;
	/** 皮肤 D 横屏左右石柱（纯背景装饰，不拦截点击；非横屏/非皮肤 D 为 null） */
	private Image leftPillar, rightPillar;
	/** 石柱基准 y 与浮动计时（1px 上下浮动，避免画面完全静止） */
	private float pillarBaseY, pillarTime;

	/** 互动皮肤（3）隐藏 UI 后的小游戏层；null 表示未进行 */
	private TitleElfDefense elfGame;
	/** 点击空白处恢复 UI 的拦截层；小游戏进行中暂时失效 */
	private PointerArea fadeResetter;
	/** 仅当玩家主动按下「隐藏 UI」后才允许进入小游戏，防止淡入时误触发 */
	private boolean elfGameAllowed;

	@Override
	public void update() {
		super.update();

		//有新版本可用时版本号变红，没有更新则恢复原始颜色
		if (version != null){
			boolean hasUpdate = Updates.updateAvailable();
			if (hasUpdate != versionAlert){
				versionAlert = hasUpdate;
				version.hardlight( hasUpdate ? 0xFF2222 : versionBaseColor );
			}
		}

		//皮肤 D 石柱：左右反向 1px 浮动（取整，像素不糊）
		if (leftPillar != null){
			pillarTime += Game.elapsed;
			float dy = Math.round( (float)Math.sin( pillarTime * 1.2f ) );
			leftPillar.y = pillarBaseY + dy;
			rightPillar.y = pillarBaseY - dy;
		}
	}

	@Override
	public void create() {
		
		super.create();

		//回到主菜单 = 退出惊天大变模式。这是唯一复位点，保证模式绝不会漏进下一次正常游玩。
		SpectatorMode.exit();
		//地牢之弈（2026-10-29）：同样在这里唯一复位，保证模式绝不会漏进下一次正常游玩。
		com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.exit();
		//试炼之地（2026-10-31）：同款唯一复位点。
		com.shatteredpixel.shatteredpixeldungeon.TrialMode.exit();
		//宝可梦模式（原型）：同款唯一复位点。
		com.shatteredpixel.shatteredpixeldungeon.PokemonMode.exit();

		//对局日志保底清理（2026-11-03）：两个模式槽都无存档时，清掉上次删档没删干净的孤儿日志。
		//必须放在 exit() 之后（会话日志已关、句柄安全），bootAutoRun 判定之前（自动跑局开跑前先甩掉旧批残留）。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.cleanupOrphanLogs();

		//加载局外营地数据（幂等：确保营地余额在进入营地前已就绪）
		MetaProgress.loadGlobal();

		//统计埋点：启动时尝试批量上传本地队列（与更新检查同阶段，但受独立开关控制）
		Telemetry.tryUpload();

		//桌面端启动参数（-Dxiangge.autorun=N）：不经过主菜单，直接进观察者模式开跑。
		//必须放在上面那句 SpectatorMode.exit() 之后 —— 否则刚进模式就被复位掉。
		if (SpectatorMode.bootAutoRun()) {
			SpectatorMode.bootAutoRunStart();
			return;
		}

		//临时验收：-Dxiangge.chessdebug=1 直接进入对弈/独立模式
		if (com.shatteredpixel.shatteredpixeldungeon.debug.ChessDebugDriver.ON) {
			boolean standalone = "1".equals(System.getProperty("xiangge.chessdebug.standalone", ""));
			if (standalone) {
				com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.enter();
				GamesInProgress.curSlot = com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.SAVE_SLOT;
			} else {
				GamesInProgress.curSlot = 91;
			}
			GamesInProgress.selectedClass =
					com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR;
			Dungeon.hero = null;
			Dungeon.daily = Dungeon.dailyReplay = false;
			Dungeon.initSeed();
			com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.mode =
					com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.DESCEND;
			com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.fallIntoPit = false;
			com.watabou.noosa.Game.switchScene(
					com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.class);
			return;
		}

		//主界面皮肤：经典走原版视差背景；A/B 走整屏皮肤背景（含暗角与粒子）
		skin = MetaProgress.titleSkin();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_1, Assets.Music.THEME_2},
				new float[]{1, 1},
				false);

		uiCamera.visible = false;
		
		int w = Camera.main.width;
		int h = Camera.main.height;

		RectF insets = getCommonInsets();

		if (skin == TitleSkin.CLASSIC){
			TitleBackground BG = new TitleBackground( w, h );
			add( BG );
		} else {
			add( new TitleSkinBackground( w, h, skin ) );
			//皮肤美化：整屏轻压暗 + 上下渐变压暗，让标题与按钮从背景里"浮"出来
			addScreenShade( w, h );
		}

		//皮肤 D 横屏：左右各一根克苏鲁石柱（背景装饰，纯展示、不拦截点击）
		if (skin == TitleSkin.CTHULHU && landscape()){
			pillarBaseY = insets.top + 2;
			leftPillar = new Image( Assets.Interfaces.TITLE_CTHULHU_PILLAR_L );
			leftPillar.scale.set( 0.25f );
			leftPillar.x = align( insets.left );
			leftPillar.y = pillarBaseY;
			add( leftPillar );

			rightPillar = new Image( Assets.Interfaces.TITLE_CTHULHU_PILLAR_R );
			rightPillar.scale.set( 0.25f );
			rightPillar.x = align( Camera.main.width - insets.right - rightPillar.width() );
			rightPillar.y = pillarBaseY;
			add( rightPillar );
		}

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		//皮肤 D（克苏鲁王座）：不显示 LOGO / 标题衬底 / 辉光 / 火把，改为「石板 + 职业坐姿 + 青火」。
		//topRegion 仍按 LOGO 常量高度（竖屏 100 / 横屏 57）参与按钮区排版，保证王座与按钮不重叠。
		boolean throneSkin = skin == TitleSkin.CTHULHU;
		optimizedUI = SPDSettings.titleUiOptimized();
		float brandX = insets.left + w/2f;
		float logoH = landscape() ? 57 : 100;
		float oldLogoY = insets.top + 2 + (Math.max(logoH-6, h*.45f)-logoH)/2f;
		float brandY = optimizedUI && !landscape() ? insets.top+Math.round(h*.085f)
				: throneSkin || optimizedUI ? insets.top+2 : Math.max(insets.top+2, oldLogoY-22);
		float headingScale = optimizedUI && !landscape() ? Math.max(1f, w/182f) : 1f;
		int brandColor = skin == TitleSkin.CLASSIC ? 0xFFFF00 : TitleSkin.textColor(skin);
		modBrand = titleLabel(optimizedUI && throneSkin ? "克苏鲁王座" : "虾哥改版",
				optimizedUI ? Math.round(10*headingScale) : 9, brandX, brandY,
				optimizedUI ? (throneSkin ? 0xCEF8EE : 0xF7D590) : brandColor);
		if (optimizedUI && throneSkin){
			throneCaptionRule = new ColorBlock(Math.min(136, w*.25f), 1, 0xFFD6B475);
			throneCaptionRule.x = align(brandX-throneCaptionRule.width()/2f);
			throneCaptionRule.y = align(modBrand.bottom()+3);
			add(throneCaptionRule);
		}
		if (!throneSkin){
			contactLine = titleLabel(QQ_GROUP, Math.round(8*headingScale), brandX, modBrand.bottom()+2,
					optimizedUI ? 0xFFE7B9 : brandColor);
		}
		float headerBottom = contactLine == null ? modBrand.bottom() : contactLine.bottom();

		if (!throneSkin){
			title = BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		}
		logoH = throneSkin ? (landscape() ? 57 : 100) : title.height();

		float topRegion = Math.max( logoH - 6, h*0.45f );

		if (throneSkin){
			float centerX = insets.left + w / 2f;
			float slabTopY;
			float seatScale;
			if (landscape()){
				seatScale = GameMath.gate( 0.55f, (topRegion - 2f) / 124f, 1f );
				slabTopY = insets.top + 2;
			} else {
				//竖屏定稿：scale=1 时石板 176 宽居中，坐姿落在虚拟坐标 (45,47)。
				//窄屏（工程最小虚拟宽 135）与矮屏（225）按宽度/高度等比缩小，避免石板被裁或压到按钮区。
				seatScale = Math.min( 1f, Math.min( (w - 4f) / 176f, (topRegion - 4f) / 124f ) );
				float zoneY = insets.top + 2 + (topRegion - 100 * seatScale) / 2f;
				slabTopY = zoneY - 12 * seatScale;
			}
			throne = new TitleThrone( titleHeroClass() );
			add( throne );
			throne.layoutAt( centerX, slabTopY, seatScale );
		} else if (optimizedUI){
			title = null;
			customLogo = new Image(TITLE_WORDMARK);
			float logoScale = Math.min(w*.79f / customLogo.width,
					h*.19f / customLogo.height);
			customLogo.scale.set(logoScale);
			customLogo.x = align(brandX-customLogo.width()/2f);
			customLogo.y = align(headerBottom + (landscape() ? 4 : 8));
			add(customLogo);
		} else {

			title.x = insets.left + (w - title.width()) / 2f;
			title.y = Math.max(headerBottom+1, insets.top + 2 + (topRegion - title.height()) / 2f);

			align(title);

			//标题衬底：加深色半透明底板，避免亮背景吃掉 LOGO 轮廓
			titlePlate = new ColorBlock( 1, 1, 0x33000A08 );
			titlePlate.x = title.x - 16;
			titlePlate.y = title.y - 10;
			titlePlate.size( title.width() + 32, title.height() + 20 );
			add( titlePlate );
			add( title );
			if (landscape()){
				leftFB = placeTorch(title.x + 30, title.y + 35);
				rightFB = placeTorch(title.x + title.width - 30, title.y + 35);
			} else {
				leftFB = placeTorch(title.x + 16, title.y + 70);
				rightFB = placeTorch(title.x + title.width - 16, title.y + 70);
			}

			//皮肤：两侧火把换成对应色焰（A 青焰 / B 赤焰）
			if (skin != TitleSkin.CLASSIC){
				leftFB.tint( TitleSkin.flameColor( skin ), 0.55f );
				rightFB.tint( TitleSkin.flameColor( skin ), 0.55f );
			}

			signs = new Image(BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)){
				private float time = 0;
				@Override
				public void update() {
					super.update();
					am = Math.max(0f, (float)Math.sin( time += Game.elapsed ));
					am = Math.min(am, title.am);
					if (time >= 1.5f*Math.PI) time = 0;
				}
				@Override
				public void draw() {
					Blending.setLightMode();
					super.draw();
					Blending.setNormalMode();
				}
			};
			signs.x = title.x + (title.width() - signs.width())/2f;
			signs.y = title.y;
			//皮肤：只改辉光颜色，LOGO 本体造型与尺寸完全不变
			if (skin != TitleSkin.CLASSIC){
				signs.hardlight( TitleSkin.glowColor( skin ) );
			}
			add( signs );
		}

		//按钮框体：经典=原灰框；皮肤A/B/C/D=各自专属框体
		final Chrome.Type BTN = skin == TitleSkin.CLASSIC
				? Chrome.Type.GREY_BUTTON_TR
				: (skin == TitleSkin.CRYSTAL ? Chrome.Type.SKIN_A_BUTTON
				: (skin == TitleSkin.DRAGON ? Chrome.Type.SKIN_B_BUTTON
				: (skin == TitleSkin.INTERACTIVE ? Chrome.Type.SKIN_C_BUTTON : Chrome.Type.SKIN_D_BUTTON)));

		//按钮区衬底（须在按钮之前加入，保证压在按钮下层）；皮肤 D 换成石板风九宫格衬底
		if (!optimizedUI){
			btnPanel = throneSkin ? new NinePatch(Assets.Interfaces.SKIN_D_PANEL, 0, 0, 40, 40, 12)
					: new ColorBlock(1, 1, 0x4D000A08);
			add(btnPanel);
		}
		if (optimizedUI){
			optimizedDivider = new ColorBlock(1, 1, throneSkin ? 0xFF50A395 : 0xFF89754B);
			add(optimizedDivider);
		}
		
		btnPlay = new TitleButton(BTN, Messages.get(this, "enter")){
			@Override
			protected void onClick() {
				//原来这里写死 curSlot = 1：观察者模式开着的时候，模式的存档在 99 号槽、
				//checkAll() 永远看不到它 → 这个「一个存档都没有」的分支必然命中 → 新局被塞进 1 号槽，
				//模式就这么拿着玩家的存档槽在跑（玩家 2026-10-07 报「该模式的存档和主存档冲突了」）。
				//换成 firstEmpty()：模式开着时它返回 99（见 GamesInProgress.firstEmpty），
				//主存档全空时它照样返回 1 —— 非模式行为逐字节不变。
				if (GamesInProgress.checkAll().size() == 0){
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = GamesInProgress.firstEmpty();
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
				} else {
					ShatteredPixelDungeon.switchNoFade( StartScene.class );
				}
			}

			@Override
			protected boolean onLongClick() {
				//making it easier to start runs quickly while debugging
				if (DeviceCompat.isDebug()) {
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = GamesInProgress.firstEmpty(); //同上：模式开着时=99
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
					return true;
				}
				return super.onLongClick();
			}
		};
		btnPlay.icon(Icons.get(Icons.ENTER));
		applySkinColor(btnPlay);
		add(btnPlay);

		// 直接走原有家园场景的初始化、结算和离开流程，不修改冒险槽位。
		btnHome = new TitleButton(BTN, Messages.get(this, "home")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchScene( HomeScene.class );
			}
		};
		btnHome.icon(Icons.get(Icons.SEED));
		applySkinColor(btnHome);
		add(btnHome);

		btnCamp = new TitleButton(BTN, Messages.get(this, "camp")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchScene( CampScene.class );
			}
		};
		btnCamp.icon(Icons.get(Icons.GOLD));
		applySkinColor(btnCamp);
		add(btnCamp);

		btnRankings = new TitleButton(BTN,Messages.get(this, "rankings")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( RankingsScene.class );
			}
		};
		btnRankings.icon(Icons.get(Icons.RANKINGS));
		applySkinColor(btnRankings);
		add(btnRankings);
		Dungeon.daily = Dungeon.dailyReplay = false;

		btnJournal = new TitleButton(BTN, Messages.get(this, "journal")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( JournalScene.class );
			}
		};
		btnJournal.icon(Icons.get(Icons.JOURNAL));
		applySkinColor(btnJournal);
		add(btnJournal);

		//原「游戏新闻」入口 → 局外数据导入/导出 → 「小工具」页（2026-10-12：数据导入导出 + 种子工具）
		btnData = new TitleButton(BTN, Messages.get(this, "tools")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( MetaBackupScene.class );
			}
		};
		btnData.icon(Icons.get(Icons.DATA));
		applySkinColor(btnData);
		add(btnData);

		btnChanges = new ChangesButton(BTN, Messages.get(this, "changes"));
		btnChanges.icon(Icons.get(Icons.CHANGES));
		applySkinColor(btnChanges);
		add(btnChanges);

		btnSettings = new SettingsButton(BTN, Messages.get(this, "settings"));
		applySkinColor(btnSettings);
		add(btnSettings);

		//板块宽度只够 4 个字一行（横屏 1/4 宽 ≈ 56），7 个字分两行、字号缩到 7，避免压到「其他模式」
		btnAbout = new TitleButton(BTN, "关于/\n赞助虾哥", 7){
			@Override
			protected void onClick() {
				//「关于」与「支持游戏开发」已合并为本入口的二级页（玩家口径 2026-10-13）。
				ShatteredPixelDungeon.switchScene( AboutMenuScene.class );
			}
		};
		btnAbout.icon(Icons.get(Icons.SHPX));
		applySkinColor(btnAbout);
		add(btnAbout);

		// 各独立模式（含宝可梦）统一由其他模式页进入。
		btnOtherModes = new TitleButton(BTN, Messages.get(OtherModesScene.class, "title")){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(OtherModesScene.class);
			}
		};
		applySkinColor(btnOtherModes);
		add(btnOtherModes);
		
		final int BTN_HEIGHT = 20;
		//竖屏「家园」独占一行 → 按 5 行按钮重算间距；横屏仍是 3 行（不加行）
		int GAP = (int)(h - topRegion - (landscape() ? 3 : 5)*BTN_HEIGHT)/3;
		GAP /= landscape() ? 3 : 6;
		GAP = Math.max(GAP, 2);

		float buttonAreaWidth = landscape() ? PixelScene.MIN_WIDTH_L-6 : PixelScene.MIN_WIDTH_P-2;
		float btnAreaLeft = insets.left + (w - buttonAreaWidth) / 2f;
		if (optimizedUI){
			layoutOptimizedMenu(insets, w, h);
			if (throneSkin){
				// 王座位于安全区内、主按钮正上方。以原 176×124 石板为准，不改变坐姿/火焰锚点。
				float ceiling = Math.max(headerBottom + 8, insets.top + menuTouchSize() + 5);
				float floor = btnPlay.top() - 4;
				float scale = Math.min(1.62f, Math.min(w*.80f/176f, (floor-ceiling)/124f));
				throne.layoutAt(brandX, align(floor - 124f*scale), scale);
				((TitleButton)btnPlay).useThronePalette();
			}
		} else if (landscape()) {
			//行1：进入地牢 / 家园 / 营地（三按钮等宽，不新增行，避免竖向溢出）
			float thirdW = (buttonAreaWidth/3f) - 2;
			btnPlay.setRect(btnAreaLeft, insets.top + topRegion+GAP, thirdW, BTN_HEIGHT);
			align(btnPlay);
			btnHome.setRect(btnPlay.right()+2, btnPlay.top(), thirdW, BTN_HEIGHT);
			btnCamp.setRect(btnHome.right()+2, btnPlay.top(), thirdW, BTN_HEIGHT);
			//行2：排行 / 日志 / 工具（三按钮并排）
			btnRankings.setRect(btnPlay.left(), btnPlay.bottom()+ GAP, thirdW, BTN_HEIGHT);
			btnJournal.setRect(btnRankings.right()+2, btnRankings.top(), thirdW, BTN_HEIGHT);
			btnData.setRect(btnJournal.right()+2, btnJournal.top(), thirdW, BTN_HEIGHT);
			//最后一行排 4 个（设置/改动/关于/其他模式），不新增行，避免竖向溢出
			float quarterW = (buttonAreaWidth/4f) - 2;
			btnSettings.setRect(btnRankings.left(), btnRankings.bottom() + GAP, quarterW, BTN_HEIGHT);
			btnChanges.setRect(btnSettings.right()+2, btnSettings.top(), quarterW, BTN_HEIGHT);
			btnAbout.setRect(btnChanges.right()+2, btnSettings.top(), quarterW, BTN_HEIGHT);
			btnOtherModes.setRect(btnAbout.right()+2, btnSettings.top(), quarterW, BTN_HEIGHT);
		} else {
			btnPlay.setRect(btnAreaLeft, insets.top + topRegion+GAP, buttonAreaWidth, BTN_HEIGHT);
			align(btnPlay);
			//行2：家园独占一行，紧跟「进入地牢」正下方
			btnHome.setRect(btnPlay.left(), btnPlay.bottom()+ GAP, btnPlay.width(), BTN_HEIGHT);
			//行3~6：两按钮各半宽
			btnCamp.setRect(btnPlay.left(), btnHome.bottom()+ GAP, (btnPlay.width()/2)-1, BTN_HEIGHT);
			btnRankings.setRect(btnCamp.right()+2, btnCamp.top(), btnCamp.width(), BTN_HEIGHT);
			btnJournal.setRect(btnPlay.left(), btnCamp.bottom()+ GAP, btnCamp.width(), BTN_HEIGHT);
			btnData.setRect(btnJournal.right()+2, btnJournal.top(), btnJournal.width(), BTN_HEIGHT);
			btnChanges.setRect(btnPlay.left(), btnJournal.bottom()+ GAP, btnJournal.width(), BTN_HEIGHT);
			btnSettings.setRect(btnChanges.right()+2, btnChanges.top(), btnChanges.width(), BTN_HEIGHT);
			btnAbout.setRect(btnPlay.left(), btnChanges.bottom()+ GAP, btnChanges.width(), BTN_HEIGHT);
			btnOtherModes.setRect(btnAbout.right()+2, btnAbout.top(), btnAbout.width(), BTN_HEIGHT);
		}

		//按钮区衬底：把整组按钮收进一块半透明暗底板，视觉上更整齐
		if (!optimizedUI){
			StyledButton lastBtn = landscape() ? btnSettings : btnOtherModes;
			btnPanel.x = btnAreaLeft - 9;
			btnPanel.y = btnPlay.top() - 9;
			//ColorBlock 与 NinePatch 都自带 size()，但无共同接口，这里分开派发
			if (btnPanel instanceof NinePatch){
				((NinePatch)btnPanel).size( buttonAreaWidth + 18, (lastBtn.bottom() - btnPlay.top()) + 18 );
			} else {
				((ColorBlock)btnPanel).size( buttonAreaWidth + 18, (lastBtn.bottom() - btnPlay.top()) + 18 );
			}
		}

		//版本名含中文，pixelFont 无中文字形会显示成问号——只显示数字版本号
		version = new BitmapText( "v" + Game.displayVersion(), pixelFont);
		version.measure();
		versionBaseColor = skin == TitleSkin.CLASSIC
				? 0x888888
				: ColorMath.interpolate( 0x000000, TitleSkin.textColor( skin ), 0.75f );
		version.hardlight( versionBaseColor );
		version.x = insets.left + w - version.width() - (DeviceCompat.isDesktop() ? 4 : 8);
		version.y = insets.top + h - version.height() - (DeviceCompat.isDesktop() ? 2 : 4);
		if (optimizedUI){
			version.x = align(insets.left + (w - version.width()) / 2f);
			version.y = align(insets.top + h - version.height() - 4);
		}
		add(version);

		btnFade = new IconButton(optimizedUI && throneSkin ? throneEyeIcon() : Icons.CHEVRON.get()){
			@Override
			protected void onClick() {
				//互动皮肤下再次按下（按「隐藏 UI」按钮）→ 立即中止小游戏并恢复 UI
				if (elfGame != null){
					restoreUiAfterGame();
					return;
				}
				elfGameAllowed = true;
				enable(false);
				parent.add(new Tweener(parent, 0.5f) {
					@Override
					protected void updateValues(float progress) {
						if (!btnFade.active) {
							uiAlpha = 1 - progress;
							updateFade();
						}
					}
				});
			}
		};
		btnFade.icon().originToCenter();
		btnFade.icon().angle = optimizedUI ? 0f : 180f;
		if (skin != TitleSkin.CLASSIC){
			btnFade.icon().hardlight( TitleSkin.textColor( skin ) );
		}
		if (optimizedUI){
			float hit = menuTouchSize();
			btnFade.setRect(insets.left+5, insets.top+4, hit, hit);
			if (throneSkin){
				throneEyeBacking = Chrome.get(Chrome.Type.SKIN_D_BUTTON);
				throneEyeBacking.x = btnFade.left();
				throneEyeBacking.y = btnFade.top();
				throneEyeBacking.size(hit, hit);
				add(throneEyeBacking);
			}
		} else {
			btnFade.setRect(btnAreaLeft + (buttonAreaWidth-16)/2, Camera.main.height - 16 - insets.bottom, 16, 16);
		}
		add(btnFade);

		fadeResetter = new PointerArea(0, 0, Camera.main.width, Camera.main.height){
			@Override
			public boolean onSignal(PointerEvent event) {
				//小游戏进行中不响应「点空白恢复 UI」，只有「显示 UI」按钮可中止
				if (elfGame == null && event != null && event.type == PointerEvent.Type.UP && !btnPlay.active){
					elfGameAllowed = false;
					parent.add(new Tweener(parent, 0.5f) {
						@Override
						protected void updateValues(float progress) {
							uiAlpha = progress;
							updateFade();
							if (progress >= 1){
								btnFade.enable(true);
							}
						}
					});
				}
				return false;
			}
		};
		add(fadeResetter);

		if (DeviceCompat.isDesktop()) {
			btnExit = new ExitButton();
			btnExit.setPos(optimizedUI ? insets.left+w-btnExit.width() : w-btnExit.width(), optimizedUI ? insets.top : 0);
			add( btnExit );
		}

		//主界面玩偶：12 挑战通关解锁；任意皮肤下都显示
		if (MetaProgress.hasSuccubusDoll()){
			// 默认停靠菜单左上方，避免遮住排行榜、日志和底栏。
			succubusDoll = new TitleDoll(true, insets.left + 4, btnPlay.top() - TitleDoll.SUCCUBUS_SIZE - 5);
			add(succubusDoll);
		}
		if (MetaProgress.isDollUnlocked()){
			doll = new TitleDoll();
			add( doll );
		}

		//护符刷量待删档（2026-11-01）：触发满 1 小时还没解除就直接彻底删档，
		//必须在下面读 cheat() 之前跑，否则会先摆出一屏「已作弊」再删
		GardenData.checkPendingWipe();

		//反作弊锁定（2026-10-29）：触发后只留「营地」（花园从营地进），其余入口全部消失，
		//并在按钮区上方常驻红字提示。位置在最后一步算，按钮都摆好了才量得到 btnCamp
		if (GardenData.cheat()){
			StyledButton[] locked = {btnPlay, btnHome, btnRankings, btnJournal, btnData,
					btnChanges, btnSettings, btnAbout, btnOtherModes};
			for (StyledButton btn : locked){
				btn.visible = false;
				btn.enable( false );
			}
			cheatWarn = renderTextBlock( 9 );
			cheatWarn.text( Messages.get( this, "cheat_lock" ) );
			cheatWarn.hardlight( 0xFF4A4A );
			cheatWarn.setPos( align( insets.left + (w - cheatWarn.width()) / 2f ), align( btnCamp.top() - cheatWarn.height() - 4 ) );
			add( cheatWarn );
		}

		Badges.loadGlobal();
		if (Badges.isUnlocked(Badges.Badge.VICTORY) && !SPDSettings.victoryNagged()) {
			SPDSettings.victoryNagged(true);
			add(new WndVictoryCongrats());
		}

		fadeIn();
	}

	private static Image throneEyeIcon(){
		if (throneEye == null){
			String[] pixels = {".....#####.....", "...##.....##...", "..#....#....#..", ".#....###....#.", "#.....###.....#", ".#....###....#.", "..#....#....#..", "...##.....##...", ".....#####....."};
			Pixmap pm = new Pixmap(15, 9, Pixmap.Format.RGBA8888);
			pm.setColor(0xC9F8E5FF);
			for(int y=0; y<pixels.length; y++){
				for(int x=0; x<pixels[y].length(); x++) if(pixels[y].charAt(x)=='#') pm.drawPixel(x,y);
			}
			throneEye = new SmartTexture(pm, Texture.NEAREST, Texture.CLAMP, false);
		}
		return new Image(throneEye);
	}

	private RenderedTextBlock titleLabel(String label, int size, float cx, float y, int color){
		RenderedTextBlock text = renderTextBlock(label, size);
		text.hardlight(color);
		text.setPos(align(cx-text.width()/2f), align(y));
		add(text);
		return text;
	}

	private static float menuTouchSize(){
		return Math.max(20, (float)Math.ceil(48f * Game.density / defaultZoom));
	}

	private void layoutOptimizedMenu(RectF insets, float w, float h){
		float touch = menuTouchSize();
		float center = insets.left+w/2f;
		float span = landscape() ? Math.min(w-10, Math.max(240, w*.65f)) : w-Math.max(10, w*.12f);
		float left = align(center-span/2f);
		float bottom = insets.top+h;
		float gap = Math.max(3, span*.016f), footer = landscape() ? 14 : Math.max(14, h*.065f);
		float utilH = landscape() ? touch : Math.max(touch, h*.094f);
		float tileH = Math.max(touch, landscape() ? 25 : h*.108f);
		float primaryH = Math.max(touch, landscape() ? 26 : h*.086f);
		float contentScale = landscape() ? 1 : Math.max(1, span/185f);
		TitleButton[] items = {(TitleButton)btnRankings, (TitleButton)btnJournal, (TitleButton)btnData,
				(TitleButton)btnChanges, (TitleButton)btnAbout};
		((TitleButton)btnPlay).configure(TitleButton.Style.PRIMARY, Math.round(14*contentScale));
		((TitleButton)btnSettings).configure(TitleButton.Style.ICON, 8);
		((TitleButton)btnHome).configure(TitleButton.Style.TILE, Math.round(10*contentScale));
		((TitleButton)btnCamp).configure(TitleButton.Style.TILE, Math.round(10*contentScale));
		((TitleButton)btnOtherModes).configure(TitleButton.Style.TILE, Math.round(10*contentScale));
		btnOtherModes.icon(Icons.get(Icons.TARGET));
		String language = Messages.lang().code();
		btnAbout.text("zh".equals(language) ? "关于赞助" : language.startsWith("zh") ? "關於贊助" : "About");
		for (TitleButton button : items) button.configure(TitleButton.Style.DOCK, Math.round(7*contentScale));

		float settingsOffset = DeviceCompat.isDesktop() ? 17 : 0;
		btnSettings.setRect(insets.left+w-touch-5-settingsOffset, insets.top+4, touch, touch);
		boolean wrap = (span-4*gap)/5 < touch;
		float utilityY = bottom-footer-utilH-(wrap ? utilH+gap : 0);
		optimizedDivider.x = left;
		optimizedDivider.y = align(utilityY-3);
		optimizedDivider.size(span, 1);
		float tileY = utilityY-tileH-7;
		float tileW = (span-2*gap)/3;
		btnHome.setRect(left, tileY, tileW, tileH);
		btnCamp.setRect(left+tileW+gap, tileY, tileW, tileH);
		btnOtherModes.setRect(left+2*(tileW+gap), tileY, tileW, tileH);
		float playW = span*(landscape() ? .80f : .91f);
		btnPlay.setRect(align(center-playW/2), align(tileY-primaryH-6), playW, primaryH);
		for (int i=0; i<items.length; i++){
			int cols = wrap ? (i<3 ? 3 : 2) : 5;
			float itemW = (span-gap*(cols-1))/cols;
			boolean second = wrap && i>=3;
			items[i].setRect(left+(itemW+gap)*(second ? i-3 : i),
					utilityY+(second ? utilH+gap : 0), itemW, utilH);
		}
	}

	private static class TitleButton extends StyledButton {
		enum Style { PRIMARY, TILE, DOCK, ICON }
		private Style style;
		private Image entryLabel;
		private boolean thronePalette;

		TitleButton(Chrome.Type theme, String name){ super(theme, name); }
		TitleButton(Chrome.Type theme, String name, int size){ super(theme, name, size); }

		void configure(Style style, int size){
			this.style = style;
			String label = text();
			remove(text);
			text = renderTextBlock(style == Style.ICON ? "" : label, size);
			add(text);
			if (style == Style.PRIMARY || style == Style.ICON){
				if (style == Style.PRIMARY) icon(null);
				else text.visible = false;
			}
			if (style == Style.PRIMARY){
				remove(bg);
				bg = new NinePatch(ENTRY_FRAME, 10, 9, 10, 9);
				addToBack(bg);
				if (Messages.lang().code().startsWith("zh")){
					text.visible = false;
					entryLabel = new Image(ENTRY_LABEL);
					add(entryLabel);
				}
			}
			if (style == Style.DOCK) bg.visible = false;
			textColor(style == Style.PRIMARY ? 0xFFF1CF : style == Style.DOCK ? 0xD8E8DC : 0xFFF0BD);
			if (icon != null && style != Style.ICON) icon.resetColor();
		}

		@Override protected void layout(){
			super.layout();
			if (style == null) return;
			if (entryLabel != null){
				float scale = Math.min(width*.62f / entryLabel.width, height*.51f / entryLabel.height);
				entryLabel.scale.set(scale);
				entryLabel.x = align(x+(width-entryLabel.width())/2f);
				entryLabel.y = align(y+(height-entryLabel.height())/2f);
			}
			if ((style == Style.TILE || style == Style.DOCK) && icon != null){
				float target = style == Style.DOCK ? Math.max(10,height*.33f) : Math.max(10,height*.38f);
				icon.scale.set(target/icon.height);
				icon.x = align(x+(width-icon.width())/2f);
				icon.y = align(y+(height-icon.height()-text.height()-2)/2f);
				text.setPos(align(x+(width-text.width())/2f), align(icon.y+icon.height()+2));
			}
		}

		void useThronePalette(){
			thronePalette = true;
			bg.tint(0x98F8D9, .73f);
			textColor(0x14382D);
			if (entryLabel != null) entryLabel.hardlight(0x194C3D);
		}

		@Override protected void onPointerDown(){
			super.onPointerDown();
			if (thronePalette) bg.tint(0xB4FFE8, .84f);
		}

		@Override protected void onPointerUp(){
			super.onPointerUp();
			if (thronePalette) bg.tint(0x98F8D9, .73f);
		}

		@Override public void enable(boolean value){
			super.enable(value);
			if (entryLabel != null){
				entryLabel.alpha(value ? 1f : .3f);
				if (!value){
					bg.resetColor();
					if (thronePalette) bg.tint(0x98F8D9, .73f);
				}
			}
		}

		@Override public void alpha(float value){
			super.alpha(value);
			if (entryLabel != null) entryLabel.alpha(active ? value : Math.min(value, .3f));
		}
	}

	private float uiAlpha;
	/** 反作弊提示红字（非 null = 已触发反作弊，主界面只留营地和这行字） */
	private RenderedTextBlock cheatWarn;

	public void updateFade() {
		float alpha = GameMath.gate(0f, uiAlpha, 1f);

		//皮肤 D 没有 LOGO / 火把，逐项判空（原先直接解引，皮肤 D 会 NPE）
		if (title != null) title.am = alpha;
		if (leftFB != null) leftFB.am = alpha;
		if (rightFB != null) rightFB.am = alpha;
		if (titlePlate != null) titlePlate.alpha(alpha);
		if (customLogo != null) customLogo.alpha(alpha);
		if (optimizedDivider != null) optimizedDivider.alpha(alpha);
		if (throneEyeBacking != null) throneEyeBacking.alpha(alpha);
		if (throneCaptionRule != null) throneCaptionRule.alpha(alpha);
		//signs.am = alpha; handles this itself

		//皮肤 D：王座与按钮区衬底一起淡出
		if (throne != null){
			throne.setUiAlpha( alpha );
			if (btnPanel != null) btnPanel.alpha( alpha );
		}
		//皮肤 D 横屏石柱随 UI 一起淡出
		if (leftPillar != null){
			leftPillar.alpha( alpha );
			rightPillar.alpha( alpha );
		}

		//隐藏 UI 时必须连同「营地」一起淡出并禁用（此前漏了 btnCamp，导致营地按钮残留可点）
		StyledButton[] buttons = {btnPlay, btnHome, btnCamp, btnRankings, btnJournal, btnData,
				btnChanges, btnSettings, btnAbout, btnOtherModes};
		//反作弊锁定：除营地外的按钮在淡入淡出里也不能被顺手 enable 回来
		boolean cheatLock = (cheatWarn != null);
		for (StyledButton btn : buttons){
			if (btn == null) continue;
			boolean locked = cheatLock && btn != btnCamp;
			btn.visible = !locked;
			btn.enable(!locked && alpha != 0);
			btn.alpha(alpha);
		}
		if (cheatWarn != null) cheatWarn.alpha(alpha);

		version.alpha(alpha);
		if (modBrand != null) modBrand.alpha(alpha);
		if (contactLine != null) contactLine.alpha(alpha);
		btnFade.icon().alpha(alpha);
		if (btnExit != null){
			btnExit.enable(alpha != 0);
			btnExit.icon().alpha(alpha);
		}
		if (succubusDoll != null) succubusDoll.setUiAlpha(alpha);
		if (doll != null){
			doll.setUiAlpha(alpha);
		}
		if (fadeResetter != null){
			fadeResetter.active = (elfGame == null);
		}

		//互动皮肤：UI 完全隐藏后进入小游戏；UI 一旦恢复立即中止并清场
		if (skin == TitleSkin.INTERACTIVE && elfGame == null && elfGameAllowed
				&& alpha <= 0.01f && MetaProgress.isSkinUsable( skin )){
			startElfGame();
		} else if (elfGame != null && alpha > 0.01f){
			stopElfGame();
			elfGameAllowed = false;
		}
	}

	/**
	 * 皮肤美化：整屏轻压暗 + 上下渐变压暗（纯代码层，不新增美术资源）。
	 * 背景本身偏亮，标题文字与按钮容易被吃掉，这里用暗层把中间区域"沉"下去。
	 */
	private void addScreenShade( int w, int h ){
		add( new ColorBlock( w, h, 0x1E000604 ) );

		int bands = 9;
		float bandH = Math.max( 3f, h * 0.024f );
		for (int i = 0; i < bands; i++){
			int a = (int)( 0x66 * (1f - i / (float)bands) );
			ColorBlock top = new ColorBlock( w, bandH, (a << 24) | 0x000604 );
			top.y = i * bandH;
			add( top );

			ColorBlock bottom = new ColorBlock( w, bandH, (a << 24) | 0x000604 );
			bottom.y = h - (i + 1) * bandH;
			add( bottom );
		}
	}

	/** 生成小游戏层：精灵术士登场，点地块发射、拖动、5 波与 BOSS */
	private void startElfGame(){
		elfGame = new TitleElfDefense( new TitleElfDefense.Listener(){
			@Override
			public void onElfGameEnd( boolean victory ){
				restoreUiAfterGame();
			}
		});
		add( elfGame );
		elfGame.setShowUiArea( btnFade.left(), btnFade.top(), btnFade.width(), btnFade.height() );
		//小游戏期间「显示 UI」按钮保持可见可点（点一下即中止）
		btnFade.enable( true );
		btnFade.icon().alpha( 1f );
	}

	/** 销毁小游戏层（角色、怪物、弹道随 Group 一起清除） */
	private void stopElfGame(){
		if (elfGame != null){
			elfGame.kill();
			elfGame = null;
		}
	}

	/** 结束/中止小游戏并恢复主界面 UI */
	private void restoreUiAfterGame(){
		stopElfGame();
		elfGameAllowed = false;
		uiAlpha = 1f;
		updateFade();
		btnFade.enable( true );
		btnFade.icon().alpha( 1f );
	}

	/**
	 * 皮肤着色：图标轻度着色、文字主色。
	 * 经典皮肤直接跳过，保证原版观感逐像素不变。
	 */
	private void applySkinColor( StyledButton btn ){
		if (skin == TitleSkin.CLASSIC || btn == null){
			return;
		}
		int color = TitleSkin.textColor( skin );
		if (btn.icon() != null){
			btn.icon().tint( color, 0.65f );
		}
		btn.textColor( color );
	}

	private Fireball placeTorch(float x, float y ) {
		Fireball fb = new Fireball();
		fb.x = x - fb.width()/2f;
		fb.y = y - fb.height();

		align(fb);
		add( fb );
		return fb;
	}

	/**
	 * 王座坐姿 =「击败克苏鲁时的英雄职业」（旧档由排行榜回溯，见 MetaProgress.cthulhuHeroClass）。
	 * 不再取最近存档：击败克苏鲁后该局存档被删除，旧逻辑必然回退战士。
	 * 剑仙没有专属坐姿图 → 回退战士，保证任何情况下都有图可用。
	 */
	private HeroClass titleHeroClass(){
		HeroClass cls = MetaProgress.cthulhuHeroClass();
		if (cls == null || cls == HeroClass.JIANXIAN){
			cls = HeroClass.WARRIOR;
		}
		return cls;
	}

	private static class ChangesButton extends TitleButton {

		public ChangesButton( Chrome.Type type, String label ){
			super(type, label);
			if (SPDSettings.updates()) Updates.checkForUpdate();
		}

		// 本次启动是否已经弹过更新通知（进程内只弹一次，下次启动会再次提醒）
		private static boolean updateNotified = false;

		boolean updateShown = false;

		@Override
		public void update() {
			super.update();

			if (!updateShown && Updates.updateAvailable()){
				updateShown = true;
				text(Messages.get(TitleScene.class, "update"));

				// 每次启动游戏弹一次公告：正文取云端 update.json 的 notes，底部提示去 QQ 群下载
				final AvailableUpdateData update = Updates.updateData();
				if (update != null && !updateNotified){
					updateNotified = true;
					Gdx.app.postRunnable(new Runnable() {
						@Override
						public void run() {
							if (!(ShatteredPixelDungeon.scene() instanceof TitleScene)) return;
							ShatteredPixelDungeon.scene().addToFront(new WndAnnouncement(update));
						}
					});
				}
			}

			if (updateShown){
				textColor(ColorMath.interpolate( 0xFFFFFF, Window.SHPX_COLOR, 0.5f + (float)Math.sin(Game.timeTotal*5)/2f));
			}
		}

		@Override
		protected void onClick() {
			if (Updates.updateAvailable()){
				AvailableUpdateData update = Updates.updateData();

				ShatteredPixelDungeon.scene().addToFront( new WndOptions(
						Icons.get(Icons.CHANGES),
						update.versionName == null ? Messages.get(this,"title") : Messages.get(this,"versioned_title", update.versionName),
						(update.desc == null ? Messages.get(this,"desc") : update.desc)
								+ "\n\n请到 QQ 群下载最新版本。",
						Messages.get(this,"changes"),
						"知道了"
				) {
					@Override
					protected void onSelect(int index) {
						if (index == 0){
							ChangesScene.changesSelected = 0;
							ShatteredPixelDungeon.switchNoFade( ChangesScene.class );
						}
					}
				});

			} else {
				ChangesScene.changesSelected = 0;
				ShatteredPixelDungeon.switchNoFade( ChangesScene.class );
			}
		}

	}

	private static class SettingsButton extends TitleButton {

		public SettingsButton( Chrome.Type type, String label ){
			super(type, label);
			if (Messages.lang().status() == Languages.Status.X_UNFINISH){
				icon(Icons.get(Icons.LANGS));
				icon.hardlight(1.5f, 0, 0);
			} else {
				icon(Icons.get(Icons.PREFS));
			}
		}

		@Override
		public void update() {
			super.update();

			if (Messages.lang().status() == Languages.Status.X_UNFINISH){
				textColor(ColorMath.interpolate( 0xFFFFFF, CharSprite.NEGATIVE, 0.5f + (float)Math.sin(Game.timeTotal*5)/2f));
			}
		}

		@Override
		protected void onClick() {
			if (Messages.lang().status() == Languages.Status.X_UNFINISH){
				WndSettings.last_index = 5;
			}
			ShatteredPixelDungeon.scene().add(new WndSettings());
		}
	}
}

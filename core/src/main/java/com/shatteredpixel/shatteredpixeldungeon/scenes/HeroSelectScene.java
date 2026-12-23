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
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialChallenges;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SelectionAvatar;
import com.badlogic.gdx.Input;
import com.watabou.input.KeyEvent;
import com.watabou.utils.Signal;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChallenges;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndEndless;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.ChibiPosterPack;
import com.watabou.utils.PosterPack;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class HeroSelectScene extends PixelScene {

	private static final float POSTER_ANIMATION_FPS = 20f;

	private Image background;
	private boolean vesperPoster;
	private boolean elfPoster;
	private boolean abyssPoster;
	private boolean chibiPoster;
	private Pixmap chibiFrame;
	static final String ELF_ABYSS_SPLASH = "splashes/skins/elf_abyss_portrait.png";
	static final String WARRIOR_ABYSS_SPLASH = "splashes/skins/warrior_abyss_portrait.png";
	private float beforeElfX, beforeElfY;
	private ArrayList<FileHandle> posterFrames;
	private PosterClip posterClip;
	/** 当前显示的导入海报帧；切帧/切职业时释放旧帧纹理，避免整段序列长期占用显存。 */
	private FileHandle posterShownFrame;
	private int posterFrameIndex;
	private float posterAnimTime;
	private Image fadeLeft, fadeRight;
	private IconButton btnFade; //only on landscape

	//fading UI elements
	private RenderedTextBlock title;
	private RenderedTextBlock hint; //portrait only, top of screen
	private ArrayList<StyledButton> heroBtns = new ArrayList<>();
	private RenderedTextBlock heroName; //only on landscape
	private RenderedTextBlock heroDesc; //only on landscape
	private NinePatch chessBonusBg; //portrait only, DungeonChessMode
	private RenderedTextBlock chessBonusText; //portrait only, DungeonChessMode
	private StyledButton startBtn;
	private IconButton infoButton;
	private IconButton btnOptions;
	private GameOptions optionsPane;
	private IconButton btnExit;

	private ScrollPane heroScroll;
	private Component heroContent;
	private HeroBtn focused;
	private ScrollPane descScroll;
	private Component descContent;
	private float heroListHeight = HeroBtn.HEIGHT;

	private RectF insets;

	private static boolean heroWasRandomized = true;
	private static boolean chalWasRandomized = false;
	/** 剑仙三张选人海报：每次进入选人界面固定随机一张（本次场景内不再变化）。
	 *  用独立 Random，避免消耗游戏随机数影响种子局。 */
	private final int jxSplashIndex = new java.util.Random().nextInt(3);

	@Override
	public void create() {
		super.create();

		Dungeon.hero = null;

		Badges.loadGlobal();
		Journal.loadGlobal();

		insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK).scale(1f/defaultZoom);

		float w = (Camera.main.width - insets.left - insets.right);
		float h = (Camera.main.height - insets.top - insets.bottom);

		background = new Image(TextureCache.createSolid(0xFF2d2f31), 0, 0, 800, 450){
			@Override
			public void update() {
				if (GamesInProgress.selectedClass != null) {
					if (rm > 1f) {
						rm -= Game.elapsed;
						gm = bm = rm;
					} else {
						rm = gm = bm = 1;
					}
				}
			}
		};
		background.scale.set(Camera.main.height/background.height);

		background.x = (Camera.main.width - background.width())/2f;
		background.y = (Camera.main.height - background.height())/2f;
		PixelScene.align(background);
		add(background);

		fadeLeft = new Image(TextureCache.createGradient(0xFF000000, 0xFF000000, 0x00000000));
		fadeLeft.x = background.x-2;
		fadeLeft.scale.set(3, background.height());
		add(fadeLeft);

		fadeRight = new Image(fadeLeft);
		fadeRight.x = background.x + background.width() + 2;
		fadeRight.y = background.y + background.height();
		fadeRight.angle = 180;
		add(fadeRight);

		title = PixelScene.renderTextBlock(Messages.get(this, "title"), 12);
		title.hardlight(Window.TITLE_COLOR);
		PixelScene.align(title);
		add(title);

		startBtn = new StyledButton(Chrome.Type.GREY_BUTTON_TR, ""){
			@Override
			protected void onClick() {
				super.onClick();
				startRun();
			}
		};
		startBtn.icon(Icons.get(Icons.ENTER));
		startBtn.setSize(80, 21);
		startBtn.textColor(Window.TITLE_COLOR);
		add(startBtn);
		startBtn.visible = startBtn.active = false;

		infoButton = new IconButton(Icons.get(Icons.INFO)){
			@Override
			protected void onClick() {
				super.onClick();
				HeroClass cls = GamesInProgress.selectedClass;
				if (cls != null) {
					Window info = com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
							? new WndTitledMessage(Icons.get(Icons.INFO),
									com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.detailTitle(cls),
									com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.heroSelectDesc(cls))
							: new WndHeroInfo(GamesInProgress.selectedClass);
					if (landscape()) {
						info.offset((int)(w / 6), 0);
					}
					ShatteredPixelDungeon.scene().addToFront(info);
				}
			}

			@Override
			protected String hoverText() {
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "hero_info"));
			}
		};
		infoButton.visible = infoButton.active = false;
		infoButton.setSize(20, 21);
		add(infoButton);

		//惊天大变（观察者防守）：该模式只放三个职业，其余连按钮都不建。
		//宝可梦模式（2026-11-10）：只允许战士 / 牧师 / 法师。
		//非该模式下 active 恒 false，列表照原样铺全部职业。
		for (HeroClass cl : (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				? com.shatteredpixel.shatteredpixeldungeon.PokemonMode.classChoices()
				: com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.classChoices())){
			HeroBtn button = new HeroBtn(cl);
			heroBtns.add(button);
		}

		optionsPane = new GameOptions();
		optionsPane.visible = optionsPane.active = false;
		optionsPane.layout();
		add(optionsPane);

		btnOptions = new IconButton(Icons.get(Icons.PREFS)){
			@Override
			protected void onClick() {
				super.onClick();
				optionsPane.visible = !optionsPane.visible;
				if (optionsPane.visible) {
					clampOptionsPane();
					HeroSelectScene.this.bringToFront(optionsPane);
				}
				optionsPane.active = !optionsPane.active;
			}

			@Override
			protected void onPointerDown() {
				super.onPointerDown();
			}

			@Override
			protected void onPointerUp() {
				updateOptionsColor();
			}

			@Override
			protected String hoverText() {
				return Messages.get(HeroSelectScene.class, "options");
			}
		};
		updateOptionsColor();
		btnOptions.visible = false;

		if((TrialMode.active || !SPDSettings.intro())){
			add(btnOptions);
		}

		if (!TrialMode.active && !Badges.isUnlocked(Badges.Badge.VICTORY) && !DeviceCompat.isDebug()){
			Dungeon.challenges = 0;
			SPDSettings.challenges(0);
			SPDSettings.customSeed("");
		}

		if (landscape()){
			float leftArea = rosterWidth(w);
			float uiHeight = Math.min(h - 8, 300);
			background.x += insets.left + leftArea/6f;

			float fadeLeftScale = 47 * (leftArea - background.x)/leftArea;
			fadeLeft.scale = new PointF(3 + Math.max(0, fadeLeftScale), background.height());

			title.setPos(insets.left + (leftArea - title.width())/2f, insets.top + (h-uiHeight)/2f);
			align(title);

			float gridY = title.bottom() + 4;
			float startY = title.top() + uiHeight - 21;
			float gridH = layoutRoster(insets.left, gridY, leftArea, Math.max(40, startY - gridY - 50), false);
			heroName = renderTextBlock(9);
			heroName.setPos(insets.left, gridY + gridH + 8);
			add(heroName);
			heroDesc = renderTextBlock(uiHeight >= 160 ? 6 : 5);
			heroDesc.align(RenderedTextBlock.CENTER_ALIGN);
			descContent = new Component();
			descContent.add(heroDesc);
			float descY = gridY + gridH + 23;
			int descW = (int)leftArea - 8;
			int descH = Math.max(8, (int)(startY - descY - 2));
			descContent.setSize(descW, descH);
			descScroll = new ScrollPane(descContent);
			add(descScroll);
			descScroll.setRect(insets.left + 4, descY, descW, descH);
			descScroll.visible = descScroll.active = false;

			startBtn.text(Messages.titleCase(Messages.get(this, "start")));
			startBtn.setSize(startBtn.reqWidth()+8, 21);
			startBtn.setPos(insets.left + (leftArea - startBtn.width())/2f, title.top() + uiHeight - startBtn.height());
			align(startBtn);

			btnFade = new IconButton(Icons.CHEVRON.get()){
				@Override
				protected void onClick() {
					enable(false);
					parent.add(new Tweener(parent, 0.5f) {
						@Override
						protected void updateValues(float progress) {
							uiAlpha = 1 - progress;
							updateFade();
						}
					});
				}
			};
			btnFade.icon().originToCenter();
			btnFade.icon().angle = 270f;
			btnFade.visible = btnFade.active = false;
			btnFade.setRect(startBtn.left()-20, startBtn.top(), 20, 21);
			align(btnFade);
			add(btnFade);

			btnOptions.setRect(startBtn.right(), startBtn.top(), 20, 21);
			optionsPane.setPos(btnOptions.right(), btnOptions.top() - optionsPane.height() - 2);
			clampOptionsPane();
			align(optionsPane);
		} else {
			background.visible = false;

			if (SPDSettings.heroGridUI()) {
				heroListHeight = layoutRoster(insets.left, insets.top + h, w, Math.max(44, h * .34f), true);
			} else {
				// Respect the existing one-row swipe preference.
				heroListHeight = HeroBtn.HEIGHT;
				int tileW = Math.max(HeroBtn.MIN_WIDTH + 10, (int)(w / heroBtns.size()));
				heroContent = new Component();
				heroContent.setSize(Math.max(w, heroBtns.size() * tileW), heroListHeight);
				float x = (heroContent.width() - heroBtns.size() * tileW)/2f;
				for (StyledButton button : heroBtns){
					heroContent.add(button);
					button.setRect(x, 0, tileW, heroListHeight);
					x += tileW;
				}
				mountRosterScroll(insets.left, insets.top + h - heroListHeight, (int)w, (int)heroListHeight);
			}
			if (insets.bottom > 0){
				SkinnedBlock bar = new SkinnedBlock(Camera.main.width, insets.bottom, TextureCache.createSolid(0xAA000000));
				bar.y = insets.top + h;
				add(bar);
				add(new PointerArea(0, bar.y, Camera.main.width, insets.bottom));
			}
			btnOptions.setRect(insets.left + 16, insets.top + h - heroListHeight - 23, 20, 21);
			optionsPane.setPos(insets.left, insets.top);
			title.setPos(insets.left + (w - title.width()) / 2f, insets.top + h - heroListHeight - title.height() - 4);

			//top-of-screen hint telling players the bottom hero list can be swiped horizontally
			//仅滑动列表需要滑动提示；两排网格无滚动，不显示
			if (!SPDSettings.heroGridUI()) {
				hint = PixelScene.renderTextBlock(6);
				hint.text(Messages.get(this, "hint_swipe"));
				//注意：maxWidth/text 会触发文字重建并清掉已设颜色，渐变必须放在它们之后
				hint.maxWidth((int) (w - 40));
				//渐变色：用红→澄→黄→绿→蓝→紫循环逐字着色，形成彩色渐变提示文字
				hint.setGradientColors(new int[]{0xFFE04444, 0xFFE0792F, 0xFFE0C23A, 0xFF4FC35A, 0xFF3AA8D6, 0xFF8F5BE0});
				hint.align(RenderedTextBlock.CENTER_ALIGN);
				//提示文字往下挪一点距离（相对顶部下移 10px）
				hint.setPos((Camera.main.width - hint.width())/2f, insets.top + 12);
				PixelScene.align(hint);
				add(hint);
			}

			if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) {
				chessBonusBg = Chrome.get(Chrome.Type.TOAST_TR);
				chessBonusBg.alpha(0.85f);
				chessBonusBg.visible = false;
				add(chessBonusBg);

				chessBonusText = PixelScene.renderTextBlock(6);
				chessBonusText.hardlight(0xE8F4FF);
				chessBonusText.visible = false;
				add(chessBonusText);
			}
		}

		btnExit = new ExitButton();
		int ofs = PixelScene.landscape() ? 0 : 4;
		btnExit.setPos( Camera.main.width - btnExit.width() - ofs, ofs );
		add( btnExit );
		btnExit.visible = btnExit.active = (TrialMode.active || !SPDSettings.intro());

		PointerArea fadeResetter = new PointerArea(0, 0, Camera.main.width, Camera.main.height){
			@Override
			public boolean onSignal(PointerEvent event) {
				if (event != null && event.type == PointerEvent.Type.UP){
					if (uiAlpha == 0 && landscape()){
						parent.add(new Tweener(parent, 0.5f) {
							@Override
							protected void updateValues(float progress) {
								uiAlpha = progress;
								updateFade();
							}

							@Override
							protected void onComplete() {
								resetFade();
							}
						});
					} else {
						resetFade();
					}
				}
				return false;
			}
		};
		add(fadeResetter);
		KeyEvent.addKeyListener(rosterKeys);
		resetFade();

		if (GamesInProgress.selectedClass != null){
			setSelectedHero(GamesInProgress.selectedClass);
		}

		if (Badges.isUnlocked(Badges.Badge.VICTORY) && !SPDSettings.victoryNagged()) {
			SPDSettings.victoryNagged(true);
			add(new WndVictoryCongrats());
		}

		fadeIn();

		//自动跑局：固定战神并直接进地牢（等价于点选好战神后那一下「开始」）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.autoRunActive()) {
			if (GamesInProgress.selectedClass != HeroClass.WARRIOR) {
				setSelectedHero( HeroClass.WARRIOR );
			}
			startRun();
		}
	}

	/** 真正进地牢那一段：原来内联在 startBtn.onClick 里，抽出来给自动跑局复用。 */
	private void startRun(){
		if (GamesInProgress.selectedClass == null) return;

		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		Dungeon.initSeed();
		ActionIndicator.clearAction();
		InterlevelScene.mode = InterlevelScene.Mode.DESCEND;

		Game.switchScene( InterlevelScene.class );
	}

	private static int selectedChallenges() {
		return TrialMode.active ? TrialChallenges.selected() : SPDSettings.challenges();
	}

	private void updateOptionsColor(){
		if (!TrialMode.active && !SPDSettings.customSeed().isEmpty()){
			btnOptions.icon().hardlight(1f, 1.5f, 0.67f);
		} else if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& selectedChallenges() != 0){
			btnOptions.icon().hardlight(2f, 1.33f, 0.5f);
		} else {
			btnOptions.icon().resetColor();
		}
	}

	/** 确保选人菜单面板（含挑战按钮）始终落在安全视口内，防止横屏低高度设备顶端裁出屏幕。 */
	private void clampOptionsPane(){
		if (optionsPane == null || insets == null) return;
		optionsPane.layout();
		float minX = insets.left;
		float minY = insets.top;
		float maxX = Math.max(minX, Camera.main.width - insets.right - optionsPane.width());
		float maxY = Math.max(minY, Camera.main.height - insets.bottom - optionsPane.height());
		float nx = Math.max(minX, Math.min(optionsPane.left(), maxX));
		float ny = Math.max(minY, Math.min(optionsPane.top(), maxY));
		optionsPane.setPos(nx, ny);
		align(optionsPane);
	}

	private void setSelectedHero(HeroClass cl){
		//观察者模式（玩家反馈 2026-10-14）：该模式只允许三个职业。
		//「随机英雄」与「从普通模式带进来的残留职业」都会经过这里 —— 非法职业一律回落到
		//允许职业的第一个（战神），从根上杜绝「观察者模式下用别的英雄开局」。
		//地牢之弈（2026-10-29）：同样只允许这三职业（classChoices 已扩展）。
		//宝可梦模式（2026-11-10）：只允许战士 / 牧师 / 法师。
		if (SpectatorMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			HeroClass[] allowedClasses = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
					? com.shatteredpixel.shatteredpixeldungeon.PokemonMode.classChoices()
					: SpectatorMode.classChoices();
			boolean ok = false;
			for (HeroClass c : allowedClasses){
				if (c == cl){ ok = true; break; }
			}
			if (!ok) cl = allowedClasses[0];
		}

		GamesInProgress.selectedClass = cl;
		GamesInProgress.randomizedClass = false;

		FileHandle oldPosterFrame = posterShownFrame;
		posterShownFrame = null;
		closePosterClip();
		posterFrames = null;
		posterFrameIndex = 0;
		posterAnimTime = 0;
		boolean previousVesper = vesperPoster;
		boolean previousElf = elfPoster || abyssPoster || chibiPoster;
		clearChibiFrame();
		chibiPoster = false;
		if (previousElf) {
			background.x = beforeElfX;
			background.y = beforeElfY;
		}
		elfPoster = abyssPoster = false;
		background.scale.set(Camera.main.height / 450f);
		try {
			//loading these big jpgs fails sometimes, so we have a catch for it
			String splash = cl.splashArt();
			HeroSkin equipped = HeroSkin.equippedFor(cl);
			vesperPoster = equipped != null && HeroSkin.MAGE_VESPER.equals(equipped.id);
			elfPoster = cl == HeroClass.ELEMENTAL_ELF && equipped != null && HeroSkin.ELF_SUCCUBUS.equals(equipped.id);
			String abyssSplash = abyssSplashFor(cl, equipped);
			abyssPoster = abyssSplash != null && Gdx.files.internal(abyssSplash).exists();
			String chibiSplash = equipped != null && equipped.heroClass == cl
					? ChibiPosterPack.defaultAsset(equipped.id, !landscape()) : null;
			chibiPoster = chibiSplash != null && Gdx.files.internal(chibiSplash).exists();
			if (chibiPoster) {
				beforeElfX = background.x;
				beforeElfY = background.y;
				splash = chibiSplash;
			} else if (elfPoster || abyssPoster){
				beforeElfX = background.x;
				beforeElfY = background.y;
				splash = abyssPoster ? abyssSplash : Assets.Splashes.ELF_SUCCUBUS;
			} else if (vesperPoster){
				splash = landscape() ? Assets.Splashes.MAGE_VESPER : Assets.Splashes.MAGE_VESPER_PORTRAIT;
			} else if (equipped != null && HeroSkin.JIANXIAN_LEGEND.equals(equipped.id)){
				splash = Assets.Splashes.JIANXIAN_SKIN_LEGEND;
			} else if (cl == HeroClass.JIANXIAN){
				switch (jxSplashIndex){
					case 0:  splash = Assets.Splashes.JIANXIAN_SWORD;   break;
					case 1:  splash = Assets.Splashes.JIANXIAN_PUMPKIN; break;
					default: splash = Assets.Splashes.JIANXIAN_SHRIMP;  break;
				}
			}
			if (cl == HeroClass.CLERIC && equipped != null && "phoebe".equals(equipped.id)) {
				splash = Assets.Splashes.PHOEBE;
			} else if (cl == HeroClass.STRONGMAN && equipped != null && "deepseek_maid".equals(equipped.id)) {
				splash = Assets.Splashes.DEEPSEEK_MAID;
			} else if (cl == HeroClass.HUNTRESS && equipped != null && "huntress_legend".equals(equipped.id)) {
				splash = Assets.Splashes.HUNTRESS_SKIN_LEGEND;
			}
			FileHandle poster = elfPoster || abyssPoster || chibiPoster ? null : PosterPack.resolve(splash);
			if (chibiPoster) {
				showChibiPortrait(equipped.id, splash);
			} else if (poster != null) {
				ArrayList<FileHandle> frames = PosterPack.resolveAnimation(equipped == null ? null : equipped.id);
				if (frames.isEmpty()) {
					try {
						showImportedPoster(poster);
					} catch (RuntimeException failure) {
						if (!vesperPoster && !Assets.Splashes.JIANXIAN_SKIN_LEGEND.equals(splash)) throw failure;
						// 导入图刚被移除或设备解码失败时仍显示已审的像素立绘。
						TextureCache.remove(poster);
						background.texture(splash);
					}
				} else if (Assets.Splashes.HUNTRESS_SKIN_LEGEND.equals(splash)) {
					showImportedPoster(poster);
					int videoFrames = frames.size() - 1;
					posterClip = new PosterClip(frames.subList(0, videoFrames), PosterPack.huntressFrameRate(videoFrames));
				} else {
					//鲸鱼娘旧包的末帧有重影，直接用同一构图的高清立绘收尾。
					if (Assets.Splashes.DEEPSEEK_MAID.equals(splash)) {
						frames.set(frames.size() - 1, poster);
					}
					showImportedPoster(frames.get(0));
					posterFrames = frames;
				}
			} else if (abyssPoster) {
				// Both approved originals must remain entirely inside the UI-safe area.
				try {
					background.texture(splash);
				} catch (RuntimeException unreadable) {
					Game.reportException(unreadable);
					abyssPoster = false;
					background.texture(cl.splashArt());
				}
			} else {
				background.texture(splash);
			}
		} catch (Exception e){
			Game.reportException(e);
			background.texture(TextureCache.createSolid(0xFF2d2f31));
			background.frame(0, 0, 800, 450);
		}
		//新背景已绑定，释放上一张导入海报纹理。
		if (oldPosterFrame != null && !oldPosterFrame.equals(posterShownFrame)) {
			TextureCache.remove(oldPosterFrame);
		}
		background.visible = true;
		float posterLight = abyssPoster || chibiPoster ? 1f : 1.5f;
		background.hardlight(posterLight, posterLight, posterLight);
		if (landscape() && (vesperPoster || previousVesper || previousElf)) updateFade();

		float leftPortion = rosterWidth(Camera.main.width - insets.left - insets.right);

		if (landscape()) {

			heroName.text(Messages.titleCase(cl.title()));
			heroName.hardlight(Window.TITLE_COLOR);
			heroName.setPos(insets.left + (leftPortion - heroName.width() - 20)/2f, heroName.top());
			align(heroName);

			// Constrain description to the left rail. Long localized text scrolls, never widens into the art.
			heroDesc.maxWidth((int)descScroll.width() - 4);
			heroDesc.text(com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
					? com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.heroSelectDesc(cl) : cl.shortDesc());
			heroDesc.setPos((descScroll.width() - heroDesc.width())/2f, 0);
			align(heroDesc);
			descContent.setSize(descScroll.width(), Math.max(descScroll.height(), heroDesc.height()+1));
			descScroll.setRect(descScroll.left(), descScroll.top(), descScroll.width(), descScroll.height());
			descScroll.scrollTo(0, 0);
			descScroll.visible = descScroll.active = true;

			btnFade.visible = btnFade.active = true;

			startBtn.visible = startBtn.active = true;

			infoButton.visible = infoButton.active = true;
			infoButton.setPos(heroName.right(), descScroll.top() - 22);
			align(infoButton);

			btnOptions.visible = btnOptions.active = (TrialMode.active || !SPDSettings.intro());

		} else {
			title.visible = false;

			startBtn.visible = startBtn.active = true;
			startBtn.text(Messages.titleCase(cl.title()));
			startBtn.setSize(startBtn.reqWidth() + 8, 21);

			startBtn.setPos(insets.left + (Camera.main.width - insets.left - insets.right - startBtn.width())/2f,
					Camera.main.height - insets.bottom - heroListHeight - startBtn.height() - 2);
			PixelScene.align(startBtn);

			infoButton.visible = infoButton.active = true;
			infoButton.setPos(startBtn.right(), startBtn.top());

			btnOptions.visible = btnOptions.active = (TrialMode.active || !SPDSettings.intro());
			btnOptions.setPos(startBtn.left()-btnOptions.width(), startBtn.top());

			optionsPane.setPos(insets.left, Math.max(insets.top, startBtn.top() - optionsPane.height() - 2));
			align(optionsPane);

			if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
					&& chessBonusText != null && chessBonusBg != null) {
				float availW = Camera.main.width - insets.left - insets.right - 16;
				chessBonusText.maxWidth((int) Math.max(100, Math.min(200, availW - 10)));
				chessBonusText.text(com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.heroSelectDesc(cl));
				float pad = 5f;
				float bgW = chessBonusText.width() + pad * 2;
				float bgH = chessBonusText.height() + pad * 2;
				float bgX = insets.left + (Camera.main.width - insets.left - insets.right - bgW) / 2f;
				float bgY = Math.max(insets.top + 24, startBtn.top() - bgH - 6);
				chessBonusBg.x = bgX;
				chessBonusBg.y = bgY;
				chessBonusBg.size(bgW, bgH);
				PixelScene.align(chessBonusBg);
				chessBonusText.setPos(bgX + pad, bgY + pad);
				PixelScene.align(chessBonusText);
				chessBonusBg.visible = true;
				chessBonusText.visible = true;
			}
		}

		if (elfPoster || abyssPoster || chibiPoster || previousElf) updateFade();
		updateOptionsColor();
	}

	private float uiAlpha;

	private void showChibiPortrait(String skin, String pixel) {
		try {
			byte[] verified = ChibiPosterPack.readHighRes(skin, !landscape());
			if (verified != null) {
				// Decode only the verified snapshot. No second read of a mutable path.
				chibiFrame = new Pixmap(verified, 0, verified.length);
				SmartTexture hd = TextureCache.get(chibiFrame);
				hd.filter(SmartTexture.LINEAR, SmartTexture.LINEAR);
				background.texture(hd);
				return;
			}
		} catch (RuntimeException decodeFailure) {
			clearChibiFrame();
		}
		background.texture(pixel);
	}

	private void clearChibiFrame() {
		if (chibiFrame != null) {
			TextureCache.remove(chibiFrame);
			chibiFrame = null;
		}
	}

	private void showImportedPoster(FileHandle file) {
		showImportedPosterTexture(TextureCache.get(file));
		if (posterShownFrame != null && !posterShownFrame.equals(file)) {
			TextureCache.remove(posterShownFrame);
		}
		posterShownFrame = file;
	}

	private void showImportedPosterTexture(SmartTexture texture) {
		background.texture(texture);
		float height = Camera.main.height;
		background.scale.set(height * (800f / 450f) / background.width, height / background.height);
	}

	private void closePosterClip() {
		if (posterClip != null) {
			posterClip.close();
			posterClip = null;
		}
	}

	@Override
	public void destroy() {
		KeyEvent.removeKeyListener(rosterKeys);
		clearChibiFrame();
		closePosterClip();
		//离开选角页时释放最后一帧导入海报纹理，避免反复进出累积显存
		if (posterShownFrame != null) {
			TextureCache.remove(posterShownFrame);
			posterShownFrame = null;
		}
		posterFrames = null;
		super.destroy();
	}

	@Override
	public void update() {
		super.update();
		if (posterClip != null) {
			SmartTexture texture = posterClip.update(Game.elapsed);
			if (posterClip.isFinished()) {
				showImportedPoster(posterShownFrame);
				closePosterClip();
			} else if (texture != null && texture != background.texture) {
				showImportedPosterTexture(texture);
			}
		}
		if (posterFrames != null) {
			posterAnimTime += Game.elapsed;
			int lastFrame = posterFrames.size() - 1;
			int frame = Math.min((int)(posterAnimTime * POSTER_ANIMATION_FPS), lastFrame);
			if (frame != posterFrameIndex) {
				showImportedPoster(posterFrames.get(frame));
				posterFrameIndex = frame;
			}
			if (frame == lastFrame) {
				posterFrames = null;
			}
		}
		//菜鸟模式融合（2026-11-11）：不再自动写 intro(false)（KEY_INTRO 作废）；
		//退出按钮可见性跟随菜鸟模式有效状态（菜鸟开启时隐藏，与新手模式设定一致）
		btnExit.visible = btnExit.active = (TrialMode.active || !SPDSettings.intro());
		//do not fade when a window is open
		for (Object v : members){
			if (v instanceof Window) resetFade();
		}
		if (!PixelScene.landscape() && GamesInProgress.selectedClass != null) {
			if (uiAlpha > 0f){
				uiAlpha -= Game.elapsed/4f;
			}
			updateFade();
		}
	}

	static String abyssSplashFor(HeroClass hero, HeroSkin skin) {
		if (skin == null) return null;
		if (hero == HeroClass.ELEMENTAL_ELF && HeroSkin.ELF_ABYSS.equals(skin.id)) return ELF_ABYSS_SPLASH;
		if (hero == HeroClass.WARRIOR && HeroSkin.WARRIOR_ABYSS.equals(skin.id)) return WARRIOR_ABYSS_SPLASH;
		return null;
	}

	// Source pixels are never cropped. Keep the entire original inside the space not taken by UI.
	static float elfFitScale(float width, float height, float sourceWidth, float sourceHeight) {
		return Math.min(Math.max(1f, width - 4f) / sourceWidth, Math.max(1f, height - 4f) / sourceHeight);
	}

	private void fitElfPortrait(float alpha) {
		// 竖屏适配：渊潮灵使、战士克苏鲁皮肤、精灵魅魔皮肤及横向比例的 Q 版海报均等比铺满全屏（cover），
		// 修复 16:9 原画在竖屏被缩成居中横屏画框、上下出现大黑边的问题。
		if (!landscape() && (abyssPoster || elfPoster || (chibiPoster && background.width > background.height))) {
			float fullW = Camera.main.width, fullH = Camera.main.height;
			float s = Math.max(fullW / background.width, fullH / background.height);
			background.scale.set(s);
			float focusX = (abyssPoster && GamesInProgress.selectedClass == HeroClass.WARRIOR) ? 0.42f : 0.5f;
			float targetX = fullW * 0.5f - background.width() * focusX;
			background.x = Math.max(fullW - background.width(), Math.min(0f, targetX));
			background.y = (fullH - background.height()) / 2f;
			fadeLeft.visible = fadeRight.visible = false;
			return;
		}
		float x = insets.left, y = insets.top;
		float w = Camera.main.width - x - insets.right, h = Camera.main.height - y - insets.bottom;
		if (alpha > 0f) {
			if (landscape()) {
				float roster = rosterWidth(w);
				x += roster;
				w -= roster;
				y += 24f;
				h -= 24f;
			} else {
				y += 28f;
				h -= 28f + heroListHeight + 23f;
				if (chessBonusBg != null && chessBonusBg.visible) {
					h = Math.min(h, chessBonusBg.y - 4f - y);
				}
			}
		}
		float s = elfFitScale(w, h, background.width, background.height);
		background.scale.set(s);
		background.x = x + (w - background.width()) / 2f;
		background.y = y + (h - background.height()) / 2f;
		fadeLeft.visible = fadeRight.visible = false;
	}

	private void updateFade(){
		float alpha = GameMath.gate(0f, uiAlpha, 1f);
		title.alpha(alpha);
		if (heroScroll != null) heroScroll.active = alpha > 0;
		for (StyledButton b : heroBtns){
			b.enable(alpha != 0);
			b.alpha(alpha);
		}
		if (heroName != null){
			heroName.alpha(alpha);
			heroDesc.alpha(alpha);
			descScroll.active = descScroll.visible && alpha > 0;
			btnFade.enable(alpha != 0);
			btnFade.icon().alpha(alpha);
		}
		startBtn.enable(alpha != 0);
		startBtn.alpha(alpha);
		btnExit.enable(btnExit.visible && alpha != 0);
		btnExit.icon().alpha(alpha);
		optionsPane.active = optionsPane.visible && alpha != 0;
		optionsPane.alpha(alpha);
		btnOptions.enable(alpha != 0);
		btnOptions.icon().alpha(alpha);
		infoButton.enable(alpha != 0);
		infoButton.icon().alpha(alpha);
		if (hint != null){
			hint.alpha(alpha);
		}
		if (chessBonusBg != null){
			chessBonusBg.alpha(alpha * 0.85f);
		}
		if (chessBonusText != null){
			chessBonusText.alpha(alpha);
		}

		if (elfPoster || abyssPoster || chibiPoster) {
			fitElfPortrait(alpha);
			return;
		}
		if (landscape()){

			int w = (int)(Camera.main.width - insets.left - insets.right);

			background.x = insets.left + (w - background.width())/2f;

			float leftPortion = rosterWidth(w);

			if (vesperPoster) {
				// 横版主体及绯钥位于画布的 35%～90%；4:3 不可照搬半栏右移。
				float artWidth = Math.min(Camera.main.height * (800f / 450f),
						(w - leftPortion * alpha) / 0.56f);
				float artHeight = artWidth * (450f / 800f);
				background.scale.set(artWidth / background.width, artHeight / background.height);
				background.y = (Camera.main.height - artHeight) / 2f;
				float minX = leftPortion * alpha - 0.35f * artWidth;
				float maxX = w - 0.91f * artWidth;
				float centre = (w - artWidth) / 2f + leftPortion * alpha / 6f;
				background.x = insets.left + Math.max(minX, Math.min(maxX, centre));
			} else {
				background.y = (Camera.main.height - background.height()) / 2f;
				background.x += (leftPortion/2f)*alpha;
			}

			float fadeLeftScale = 47 * (leftPortion - (background.x - insets.left))/leftPortion;
			fadeLeft.scale.x = 3 + Math.max(fadeLeftScale, 0)*alpha;
			fadeLeft.x = background.x-4;
			fadeRight.x = background.x + background.width() + 4;
		}

		fadeLeft.x = background.x-5;
		fadeRight.x = background.x + background.width() + 5;

		fadeLeft.visible = background.x > 0 || (alpha > 0 && landscape());
		fadeRight.visible = background.x + background.width() < Camera.main.width;
	}

	private void resetFade(){
		//starts fading after 4 seconds, fades over 4 seconds.
		uiAlpha = 2f;
		updateFade();
	}

	@Override
	protected void onBackPressed() {
		if (btnExit.active){
			ShatteredPixelDungeon.switchScene(TitleScene.class);
		} else {
			super.onBackPressed();
		}
	}


	// A 13-entry roster at 240×160 should be 5+4+4, not seven 13-unit buttons.
	private float rosterWidth(float w) {
		return Math.min(w, Math.max(116, (float)Math.floor(w * .40f)));
	}

	private float layoutRoster(float left, float top, float width, float height, boolean fromBottom) {
		final int count = heroBtns.size();
		final int gap = 2;
		final int min = HeroBtn.MIN_WIDTH;
		final int maxCols = Math.max(1, (int)((width - 4 + gap) / (min + gap)));
		int rows = (count + maxCols - 1) / maxCols;
		int cols = (count + rows - 1) / rows;
		int tileW = Math.min(40, (int)((width - 4 + gap) / cols) - gap);
		int tileH = Math.max(min, Math.min(Math.min(34, tileW + 3), (int)((height + gap) / rows) - gap));
		int contentHeight = rows * (tileH + gap) - gap;
		int visibleHeight = Math.min(contentHeight, (int)height);
		if (fromBottom) top -= visibleHeight;
		boolean overflow = contentHeight > visibleHeight;
		if (overflow) {
			heroContent = new Component();
			heroContent.setSize((int)width, contentHeight);
		}
		int index = 0;
		for (int r = 0; r < rows; r++){
			int size = count / rows + (r < count % rows ? 1 : 0);
			float x = (overflow ? 0 : left) + (width - size * (tileW + gap) + gap) / 2f;
			float y = (overflow ? 0 : top) + r * (tileH + gap);
			for (int col = 0; col < size; col++){
				StyledButton b = heroBtns.get(index++);
				if (overflow) heroContent.add(b); else add(b);
				b.setRect(x, y, tileW, tileH);
				align(b);
				x += tileW + gap;
			}
		}
		if (overflow) mountRosterScroll(left, top, (int)width, visibleHeight);
		return visibleHeight;
	}

	private void mountRosterScroll(float left, float top, int width, int height){
		heroScroll = new ScrollPane(heroContent) {
			@Override
			protected void onTap(float x, float y, float startX, float startY) {
				// A drag, release over a neighbour, disabled UI or a gutter never selects a hero.
				for (StyledButton b : heroBtns){
					if (b.active && b.visible && x >= b.left() && x < b.right() && y >= b.top() && y < b.bottom()
							&& startX >= b.left() && startX < b.right() && startY >= b.top() && startY < b.bottom()){
						((HeroBtn)b).doClick();
						return;
					}
				}
			}
		};
		add(heroScroll);
		heroScroll.setRect(left, top, width, height);
	}

	private void scrollToCard(StyledButton b){
		if (heroScroll == null) return;
		heroScroll.scrollTo(b.centerX() - heroScroll.width()/2f, b.centerY() - heroScroll.height()/2f);
	}

	private final Signal.Listener<KeyEvent> rosterKeys = event -> {
		if (!event.pressed || !active || optionsPane.visible || heroBtns.isEmpty()) return false;
		for (Object child : members) if (child instanceof Window) return false;
		int key = event.code;
		// ControllerHandler offsets D-pad key codes by 1000. Existing pointer emulation stays intact.
		if (key >= Input.Keys.DPAD_UP + 1000 && key <= Input.Keys.DPAD_RIGHT + 1000) key -= 1000;
		boolean confirm = key == Input.Keys.ENTER || key == Input.Keys.BUTTON_A;
		boolean horizontal = key == Input.Keys.LEFT || key == Input.Keys.RIGHT;
		if (!confirm && !horizontal && key != Input.Keys.UP && key != Input.Keys.DOWN) return false;
		resetFade();
		if (focused == null) {
			focused = (HeroBtn)heroBtns.get(0);
			for (StyledButton b : heroBtns) if (((HeroBtn)b).cl == GamesInProgress.selectedClass) focused = (HeroBtn)b;
		}
		if (confirm) {
			focused.doClick();
			return true;
		}
		int step = key == Input.Keys.LEFT || key == Input.Keys.UP ? -1 : 1;
		StyledButton next = null;
		if (!horizontal){
			float score = Float.MAX_VALUE;
			for (StyledButton candidate : heroBtns) {
				float dy = (candidate.top() - focused.top()) * step;
				float d = dy * 1000 + Math.abs(candidate.centerX() - focused.centerX());
				if (dy > 0 && d < score) { score = d; next = candidate; }
			}
		}
		if (next == null) next = heroBtns.get((heroBtns.indexOf(focused) + step + heroBtns.size()) % heroBtns.size());
		focused = (HeroBtn)next;
		scrollToCard(focused);
		return true;
	};

	private class HeroBtn extends StyledButton {

		private HeroClass cl;

		private static final int MIN_WIDTH = 20;
		private static final int HEIGHT = 24;

		HeroBtn ( HeroClass cl ){
			super(Chrome.Type.GREY_BUTTON_TR, "");

			this.cl = cl;

			icon(new SelectionAvatar(cl));
		}

		@Override
		public void update() {
			super.update();
			boolean selected = cl == GamesInProgress.selectedClass;
			boolean locked = !selected && !cl.isUnlocked() && !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
			icon.brightness(selected ? 1f : (locked ? .34f : .85f));
			if (focused == this) bg.hardlight(1.1f, 1.5f, 1.7f);
			else if (selected) bg.hardlight(1.72f, 1.48f, .78f);
			else bg.brightness(locked ? .76f : 1f);
		}

		@Override
		protected void onClick() {
			doClick();
		}

		//ScrollPane 的坐标转发点击也走这里，避免两处逻辑重复
		private void doClick() {
			focused = null;
			super.onClick();

			if( !cl.isUnlocked() && !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active ){
				ShatteredPixelDungeon.scene().addToFront( new WndMessage(cl.unlockMsg()));
			} else if (GamesInProgress.selectedClass == cl) {
				Window w = new WndHeroInfo(cl);
				if (landscape()){
					w.offset(Camera.main.width/6, 0);
				}
				ShatteredPixelDungeon.scene().addToFront(w);
			} else {
				setSelectedHero(cl);
			}
		}

		@Override
		protected void layout() {
			if (icon instanceof SelectionAvatar) ((SelectionAvatar)icon).fit(width - 4, height - 4);
			super.layout();
		}
	}

	private class GameOptions extends Component {

		private NinePatch bg;

		private ArrayList<StyledButton> buttons;
		private ArrayList<ColorBlock> spacers;

		protected StyledButton challengeButton;

		@Override
		protected void createChildren() {

			bg = Chrome.get(Chrome.Type.GREY_BUTTON_TR);
			add(bg);

			buttons = new ArrayList<>();
			spacers = new ArrayList<>();
			StyledButton seedButton = new StyledButton(Chrome.Type.BLANK, Messages.get(HeroSelectScene.class, "custom_seed"), 6){
				@Override
				protected void onClick() {
					//试炼之地（2026-12-02）：本模式强制随机种子，禁止自定义种子入口。
					if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
						ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
								Icons.get(Icons.SEED),
								Messages.get(HeroSelectScene.class, "custom_seed"),
								Messages.get(HeroSelectScene.class, "custom_seed_trial")));
						return;
					}
					if (!Badges.isUnlocked(Badges.Badge.VICTORY) && !DeviceCompat.isDebug()){
						ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
								Icons.get(Icons.SEED),
								Messages.get(HeroSelectScene.class, "custom_seed"),
								Messages.get(HeroSelectScene.class, "custom_seed_nowin")));
						return;
					}

					String existingSeedtext = SPDSettings.customSeed();
					ShatteredPixelDungeon.scene().addToFront( new WndTextInput(Messages.get(HeroSelectScene.class, "custom_seed_title"),
							Messages.get(HeroSelectScene.class, "custom_seed_desc"),
							existingSeedtext,
							20,
							false,
							Messages.get(HeroSelectScene.class, "custom_seed_set"),
							Messages.get(HeroSelectScene.class, "custom_seed_clear")){
						@Override
						public void onSelect(boolean positive, String text) {
							text = DungeonSeed.formatText(text);
							long seed = DungeonSeed.convertFromText(text);

							if (positive && seed != -1){

								for (GamesInProgress.Info info : GamesInProgress.checkAll()){
									if (info.customSeed.isEmpty() && info.seed == seed){
										SPDSettings.customSeed("");
										icon.resetColor();
										ShatteredPixelDungeon.scene().addToFront(new WndMessage(Messages.get(HeroSelectScene.class, "custom_seed_duplicate")));
										return;
									}
								}

								SPDSettings.customSeed(text);
								icon.hardlight(1f, 1.5f, 0.67f);
							} else {
								SPDSettings.customSeed("");
								icon.resetColor();
							}
							updateOptionsColor();
						}
					});
				}
			};
			seedButton.leftJustify = true;
			seedButton.icon(Icons.get(Icons.SEED));
			if (!TrialMode.active && !SPDSettings.customSeed().isEmpty()) seedButton.icon().hardlight(1f, 1.5f, 0.67f);;
			buttons.add(seedButton);
			add(seedButton);

			//宝可梦模式 / 地牢之弈：删除每日挑战入口，避免消耗主线每日挑战次数
			if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
					&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			StyledButton dailyButton = new StyledButton(Chrome.Type.BLANK, Messages.get(HeroSelectScene.class, "daily"), 6){

				private static final long SECOND = 1000;
				private static final long MINUTE = 60 * SECOND;
				private static final long HOUR = 60 * MINUTE;
				private static final long DAY = 24 * HOUR;

				@Override
				protected void onClick() {
					super.onClick();

					//试炼之地（2026-12-02）：每日挑战会绕过 setSelectedHero 的 daily=false，
					//把 daily 标记带进试炼局；这里直接拦掉。
					if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
						ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
								Icons.get(Icons.CALENDAR),
								Messages.get(HeroSelectScene.class, "daily"),
								Messages.get(HeroSelectScene.class, "daily_trial")));
						return;
					}

					if (!Badges.isUnlocked(Badges.Badge.VICTORY) && !DeviceCompat.isDebug()){
						ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
								Icons.get(Icons.CALENDAR),
								Messages.get(HeroSelectScene.class, "daily"),
								Messages.get(HeroSelectScene.class, "daily_nowin")));
						return;
					}

					long diff = (SPDSettings.lastDaily() + DAY) - Game.realTime;
					if (diff > 24*HOUR){
						ShatteredPixelDungeon.scene().addToFront(new WndMessage(Messages.get(HeroSelectScene.class, "daily_unavailable_long", (diff / DAY)+1)));
						return;
					}

					for (GamesInProgress.Info game : GamesInProgress.checkAll()){
						if (game.daily){
							ShatteredPixelDungeon.scene().addToFront(new WndMessage(Messages.get(HeroSelectScene.class, "daily_existing")));
							return;
						}
					}

					Image icon = Icons.get(Icons.CALENDAR);
					if (diff <= 0)  icon.hardlight(0.5f, 1f, 2f);
					else            icon.hardlight(1f, 0.5f, 2f);
					ShatteredPixelDungeon.scene().addToFront(new WndOptions(
							icon,
							Messages.get(HeroSelectScene.class, "daily"),
							diff > 0 ?
								Messages.get(HeroSelectScene.class, "daily_repeat") :
								Messages.get(HeroSelectScene.class, "daily_desc"),
							Messages.get(HeroSelectScene.class, "daily_yes"),
							Messages.get(HeroSelectScene.class, "daily_no")){
						@Override
						protected void onSelect(int index) {
							if (index == 0){
								if (diff <= 0) {
									long time = Game.realTime - (Game.realTime % DAY);

									//earliest possible daily for v4.0 is Apr 01 2026
									//which is 20,544 days after Jan 1 1970
									time = Math.max(time, 20_544 * DAY);

									SPDSettings.lastDaily(time);
									Dungeon.dailyReplay = false;
								} else {
									Dungeon.dailyReplay = true;
								}

								Dungeon.hero = null;
								Dungeon.daily = true;
								Dungeon.initSeed();
								ActionIndicator.clearAction();
								InterlevelScene.mode = InterlevelScene.Mode.DESCEND;

								Game.switchScene( InterlevelScene.class );
							}
						}
					});
				}

				private long timeToUpdate = 0;

				private final SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm:ss", Locale.ROOT);
				{
					dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
				}

				@Override
				public void update() {
					super.update();

					if (Game.realTime > timeToUpdate && visible){
						long diff = (SPDSettings.lastDaily() + DAY) - Game.realTime;

						if (diff > 0){
							if (diff > 30*HOUR){
								text("30:00:00+");
							} else {
								text(dateFormat.format(new Date(diff)));
							}
							timeToUpdate = Game.realTime + SECOND;
						} else {
							text(Messages.get(HeroSelectScene.class, "daily"));
							timeToUpdate = Long.MAX_VALUE;
						}
					}

				}
			};
			dailyButton.leftJustify = true;
			dailyButton.icon(Icons.get(Icons.CALENDAR));
			add(dailyButton);
			buttons.add(dailyButton);
			}

			//宝可梦模式：删除挑战模式入口
			if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			challengeButton = new StyledButton(Chrome.Type.BLANK, Messages.get(WndChallenges.class, "title"), 6){
				@Override
				protected void onClick() {
					if (TrialMode.active){
						ShatteredPixelDungeon.scene().addToFront(
								new WndChallenges(TrialChallenges.selected(), true, false, true) {
							@Override
							public void onBackPressed() {
								super.onBackPressed();
								challengeButton.icon(Icons.get(TrialChallenges.selected() != 0
										? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY));
								updateOptionsColor();
							}
						});
						return;
					}
					//观察者模式（玩家口径 2026-10-28）：原本一个挑战都开不了，现在新增「双重困难」这一项，
					//挑战页只列它（WndChallenges 的 spectatorOnly 构造）。运行时那边仍有一道兜底
					//（Dungeon.init 里只保留 DOUBLE_HARD 这一位），别的挑战不会被子悄悄带进本模式。
					if (SpectatorMode.active){
						//双重困难是独立设置项（普通挑战设置里没这一位，玩家才能在普通模式取消勾选）
						ShatteredPixelDungeon.scene().addToFront(
								new WndChallenges((SPDSettings.doubleHard()
										? com.shatteredpixel.shatteredpixeldungeon.Challenges.DOUBLE_HARD : 0)
										| (SPDSettings.superAI()
										? com.shatteredpixel.shatteredpixeldungeon.Challenges.SUPER_AI : 0), true, true) {
							public void onBackPressed() {
								super.onBackPressed();
								icon(Icons.get(SPDSettings.doubleHard() || SPDSettings.superAI()
										? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY));
								updateOptionsColor();
							}
						});
						return;
					}


					if (!Badges.isUnlocked(Badges.Badge.VICTORY) && !DeviceCompat.isDebug()){
						ShatteredPixelDungeon.scene().addToFront( new WndTitledMessage(
								Icons.get(Icons.CHALLENGE_GREY),
								Messages.get(WndChallenges.class, "title"),
								Messages.get(HeroSelectScene.class, "challenges_nowin")
						));
						return;
					}

					ShatteredPixelDungeon.scene().addToFront(new WndChallenges(SPDSettings.challenges(), true) {
						public void onBackPressed() {
							super.onBackPressed();
							icon(Icons.get(SPDSettings.challenges() > 0
									? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY));
							updateOptionsColor();
						}
					} );
				}
			};
			challengeButton.leftJustify = true;
			challengeButton.icon(Icons.get(
					SpectatorMode.active
						? (SPDSettings.doubleHard() || SPDSettings.superAI() ? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY)
						: (selectedChallenges() > 0
							? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY)));
			add(challengeButton);
			buttons.add(challengeButton);
			}

			int unlockedCount = 0;
			for (HeroClass cls : HeroClass.values()){
				if (cls.isUnlocked()) unlockedCount++;
			}

			//宝可梦模式：无法随机英雄
			if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && unlockedCount >= 2) {
				StyledButton randomButton = new StyledButton(Chrome.Type.BLANK, Messages.get(HeroSelectScene.class, "randomize"), 6) {
					@Override
					protected void onClick() {

						if (Badges.isUnlocked(Badges.Badge.VICTORY) || DeviceCompat.isDebug()){
							ShatteredPixelDungeon.scene().addToFront(new WndRandomize());
						} else {

							HeroClass randomCls;
							do {
								randomCls = Random.oneOf(SpectatorMode.classChoices());
							} while (!randomCls.isUnlocked());
							setSelectedHero(randomCls);
							GamesInProgress.randomizedClass = true;
						}
					}
				};
				randomButton.leftJustify = true;
				randomButton.icon(Icons.SHUFFLE.get());
				buttons.add(randomButton);
				add(randomButton);
			}

			//无尽模式（2026-10-25）：纯文字按钮，点击弹介绍窗，窗内开启/关闭；开关跨局保留
			//宝可梦模式：删除无尽模式入口
			if (!TrialMode.active && !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			StyledButton endlessButton = new StyledButton(Chrome.Type.BLANK, endlessLabel(), 6){
				@Override
				protected void onClick() {
					ShatteredPixelDungeon.scene().addToFront( new WndEndless() );
				}

				@Override
				public void update() {
					super.update();
					String label = endlessLabel();
					if (!text().equals(label)) text( label );
				}
			};
			endlessButton.leftJustify = true;
			buttons.add(endlessButton);
			add(endlessButton);
			}

			//娱乐挑战（2026-11-21）：无尽按钮下方入口；独立开关，不影响普通挑战与分数倍率
			if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			StyledButton funButton = new StyledButton(Chrome.Type.BLANK, funChallengesLabel(), 6){
				@Override
				protected void onClick() {
					ShatteredPixelDungeon.scene().addToFront( new com.shatteredpixel.shatteredpixeldungeon.windows.WndFunChallenges(
							TrialMode.active ? TrialChallenges.fun() : SPDSettings.funChallenges(), true, TrialMode.active ) {
						public void onBackPressed() {
							super.onBackPressed();
							text( funChallengesLabel() );
						}
					} );
				}

				@Override
				public void update() {
					super.update();
					String label = funChallengesLabel();
					if (!text().equals(label)) text( label );
				}
			};
			funButton.leftJustify = true;
			buttons.add(funButton);
			add(funButton);
			}

			for (int i = 1; i < buttons.size(); i++){
				ColorBlock spc = new ColorBlock(1, 1, 0xFF000000);
				add(spc);
				spacers.add(spc);
			}
		}

		/** 无尽按钮文本：开启后追加「已开启」，让玩家在齿轮菜单里一眼看到状态 */
		private String endlessLabel(){
			return Messages.get(HeroSelectScene.class, SPDSettings.endless() ? "endless_on" : "endless");
		}

		/** 娱乐挑战按钮文本：任意一位生效即显示「已开启」（春节窗口外的「新春快乐」不计）。 */
		private String funChallengesLabel(){
			int active = TrialMode.active ? TrialChallenges.fun() : SPDSettings.funChallenges();
			if (!com.shatteredpixel.shatteredpixeldungeon.utils.Holiday.springFestivalActive()){
				active &= ~com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_SPRING;
			}
			return Messages.get(HeroSelectScene.class, active != 0 ? "fun_challenges_on" : "fun_challenges");
		}

		private class WndRandomize extends Window {

			CheckBox chkHero;
			CheckBox chkChals;
			OptionSlider optChals;

			public WndRandomize(){
				super();

				chkHero = new CheckBox(Messages.get(HeroSelectScene.class, "randomize_hero")){
					@Override
					public void checked(boolean value) {
						super.checked(value);
						heroWasRandomized = value;
					}
				};
				chkHero.setRect(0, 0, 120, 16);
				chkHero.checked(heroWasRandomized);
				add(chkHero);

				chkChals = new CheckBox(Messages.get(HeroSelectScene.class, "randomize_chals")){
					@Override
					public void checked(boolean value) {
						super.checked(value);
						optChals.enable(value);
						if (!TrialMode.active) chalWasRandomized = value;
					}
				};
				chkChals.setRect(0, 20, 120, 16);
				add(chkChals);

				int max = TrialMode.active ? TrialChallenges.count() : Challenges.MAX_CHALS;
				optChals = new OptionSlider(Messages.get(HeroSelectScene.class, "randomize_chals_title"), "0", Integer.toString(max), 0, max) {
					@Override
					protected void onChange() {
						//do nothing immediately
					}
				};
				optChals.enable(false);
				optChals.setSelectedValue(Challenges.activeChallenges(selectedChallenges()));
				optChals.setRect(0, 38, 120, 22);
				add(optChals);

				chkChals.checked(!TrialMode.active && chalWasRandomized);

				//观察者模式（玩家口径 2026-10-07）：无法开启任何挑战 —— 「随机挑战」这个入口也一并封掉。
				//先 checked(false) 再 enable(false)：勾上后改灰还会有个勾，得先把它摘掉。
				if (SpectatorMode.active){
					chkChals.checked(false);
					chkChals.enable(false);
				}

				RedButton btnCancel = new RedButton(Messages.get(HeroSelectScene.class, "randomize_cancel")){
					@Override
					protected void onClick() {
						super.onClick();
						hide();
					}
				};
				btnCancel.setRect(61, 64, 60, 16);
				add(btnCancel);

				RedButton btnConfirm = new RedButton(Messages.get(HeroSelectScene.class, "randomize_confirm")){
					@Override
					protected void onClick() {
						super.onClick();
						hide();

						if (chkChals.checked()){
							int chals = optChals.getSelectedValue();
							//2026-11-03：随机池改用 Challenges.MASKS（原 Math.pow(2,i) 在 MAX_CHALS 扩到 18 后
							//会混入观察者专属的 DOUBLE_HARD/SUPER_AI，且漏掉 262144/524288 两个新挑战位）。
							ArrayList<Integer> chalMasks = new ArrayList<>();
							for (int m : TrialMode.active ? TrialChallenges.masks() : Challenges.MASKS){
								chalMasks.add(m);
							}
							Random.shuffle(chalMasks);
							int mask = 0;
							for (int i = 0; i < chals; i++){
								mask += chalMasks.remove(0);
							}
							if (TrialMode.active) TrialChallenges.select(mask);
							else SPDSettings.challenges(mask);
							updateOptionsColor();
							if (challengeButton != null) {
								challengeButton.icon(Icons.get(!SpectatorMode.active && selectedChallenges() > 0 ? Icons.CHALLENGE_COLOR : Icons.CHALLENGE_GREY));
							}
							ShatteredPixelDungeon.scene().addToFront(new WndChallenges(mask, false));
						}

						if (chkHero.checked()){
							HeroClass randomCls;
							do {
								randomCls = Random.oneOf(SpectatorMode.classChoices());
							} while (!randomCls.isUnlocked());
							setSelectedHero(randomCls);
							GamesInProgress.randomizedClass = true;
						} else {
							setSelectedHero(GamesInProgress.selectedClass);
						}
					}
				};
				btnConfirm.setRect(0, 64, 60, 16);
				add(btnConfirm);

				resize(120, (int)btnConfirm.bottom());

			}

		}

		@Override
		protected void layout() {
			super.layout();

			bg.x = x;
			bg.y = y;

			int colWidth = 0;
			for (StyledButton btn : buttons){
				if (colWidth < btn.reqWidth()) colWidth = (int)btn.reqWidth();
			}

			int btnH = 16;
			float availH = (insets != null) ? (Camera.main.height - insets.top - insets.bottom - 4) : Camera.main.height;
			boolean twoCol = landscape() && buttons.size() >= 4
					&& (buttons.size() * btnH + bg.marginVer()) > availH;

			if (!twoCol) {
				int width = colWidth + bg.marginHor();
				int top = (int)y + bg.marginTop() - 1;
				int i = 0;
				for (StyledButton btn : buttons){
					btn.setRect(x + bg.marginLeft(), top, width - bg.marginHor(), btnH);
					top = (int)btn.bottom();
					if (i < spacers.size()) {
						spacers.get(i).visible = true;
						spacers.get(i).size(btn.width(), 1);
						spacers.get(i).x = btn.left();
						spacers.get(i).y = PixelScene.align(btn.bottom()-0.5f);
						i++;
					}
				}
				this.width = width;
				this.height = top + bg.marginBottom() - y - 1;
				bg.size(this.width, this.height);
			} else {
				int rows = (buttons.size() + 1) / 2;
				int gap = 2;
				int width = colWidth * 2 + gap + bg.marginHor();
				int top = (int)y + bg.marginTop() - 1;
				for (int i = 0; i < buttons.size(); i++) {
					int col = i / rows;
					int row = i % rows;
					float bx = x + bg.marginLeft() + col * (colWidth + gap);
					float by = top + row * btnH;
					buttons.get(i).setRect(bx, by, colWidth, btnH);
				}
				for (ColorBlock spc : spacers) spc.visible = false;
				this.width = width;
				this.height = rows * btnH + bg.marginVer() - 1;
				bg.size(this.width, this.height);
			}
		}

		private void alpha( float value ){
			bg.alpha(value);

			for (StyledButton btn : buttons){
				btn.alpha(value);
			}

			for (ColorBlock spc : spacers){
				spc.alpha(value);
			}
		}
	}

}

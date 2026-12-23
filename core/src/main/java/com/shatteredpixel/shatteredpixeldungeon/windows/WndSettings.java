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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder.SeedFinder;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.services.news.News;
import com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.CheckBox;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.utils.AdvancedArtPack;
import com.watabou.input.ControllerHandler;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

public class WndSettings extends WndTabbed {

	private static final int WIDTH_P	    = 122;
	private static final int WIDTH_L	    = 223;

	private static final int SLIDER_HEIGHT	= 21;
	private static final int BTN_HEIGHT	    = 16;
	private static final float GAP          = 1;

	private DisplayTab  display;
	private UITab       ui;
	private GameTab     game;
	private InputTab    input;
	private DataTab     data;
	private AudioTab    audio;
	private LangsTab    langs;
	private SpectatorTab spectator;
	private SeedfinderTab seedfinder;

	public static int last_index = 0;

	public WndSettings() {
		super();

		float height;

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		display = new DisplayTab();
		display.setSize(width, 0);
		height = display.height();
		add( display );

		add( new IconTab(Icons.get(Icons.DISPLAY)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				display.visible = display.active = value;
				if (value) last_index = 0;
			}
		});

		ui = new UITab();
		ui.setSize(width, 0);
		height = Math.max(height, ui.height());
		add( ui );

		add( new IconTab(Icons.get(Icons.PREFS)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				ui.visible = ui.active = value;
				if (value) last_index = 1;
			}
		});

		input = new InputTab();
		input.setSize(width, 0);
		height = Math.max(height, input.height());

		if (DeviceCompat.hasHardKeyboard() || ControllerHandler.isControllerConnected()) {
			add( input );
			Image icon;
			if (ControllerHandler.controllerActive || !DeviceCompat.hasHardKeyboard()){
				icon = Icons.get(Icons.CONTROLLER);
			} else {
				icon = Icons.get(Icons.KEYBOARD);
			}
			add(new IconTab(icon) {
				@Override
				protected void select(boolean value) {
					super.select(value);
					input.visible = input.active = value;
					if (value) last_index = 2;
				}
			});
		}

		data = new DataTab();
		data.setSize(width, 0);
		height = Math.max(height, data.height());
		add( data );

		add( new IconTab(Icons.get(Icons.DATA)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				data.visible = data.active = value;
				if (value) last_index = 3;
			}
		});

		audio = new AudioTab();
		audio.setSize(width, 0);
		height = Math.max(height, audio.height());
		add( audio );

		add( new IconTab(Icons.get(Icons.AUDIO)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				audio.visible = audio.active = value;
				if (value) last_index = 4;
			}
		});

		langs = new LangsTab();
		langs.setSize(width, 0);
		height = Math.max(height, langs.height());
		add( langs );


		IconTab langsTab = new IconTab(Icons.get(Icons.LANGS)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				langs.visible = langs.active = value;
				if (value) last_index = 5;
			}

			@Override
			protected void createChildren() {
				super.createChildren();
				switch(Messages.lang().status()){
					case X_UNFINISH:
						icon.hardlight(1.5f, 0, 0);
						break;
					case __UNREVIEW:
						icon.hardlight(1.5f, 0.75f, 0f);
						break;
					case O_COMPLETE:
						//完整翻译：默认颜色
						break;
				}
			}

		};
		add( langsTab );

		game = new GameTab();
		game.setSize(width, 0);
		height = Math.max(height, game.height());
		add( game );

		add( new IconTab(Icons.get(Icons.CHALLENGE_GREY)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				game.visible = game.active = value;
				if (value) last_index = 6;
			}
		});

		//惊天大变（观察者防守）的专属设置页。始终可见，方便开局前进模式前先设好。
		spectator = new SpectatorTab();
		spectator.setSize(width, 0);
		height = Math.max(height, spectator.height());
		add( spectator );

		add( new IconTab(Icons.get(Icons.TARGET)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				spectator.visible = spectator.active = value;
				if (value) last_index = 7;
			}
		});

		//种子查询器设置（查种 / 种子分析，2026-10-12）
		seedfinder = new SeedfinderTab();
		seedfinder.setSize(width, 0);
		height = Math.max(height, seedfinder.height());
		add( seedfinder );

		add( new IconTab(Icons.get(Icons.SEED)){
			@Override
			protected void select(boolean value) {
				super.select(value);
				seedfinder.visible = seedfinder.active = value;
				if (value) last_index = 8;
			}
		});

		resize(width, (int)Math.ceil(height));

		//窗口尺寸确定后重排显示页滚动区（ScrollPane 布局依赖窗口相机坐标）
		display.layout();
		//游戏设置页同样改为可下滑：窗口尺寸确定后重排一次滚动区
		game.layout();

		layoutTabs();

		//input tab 不可见时页签数=8（显示/界面/数据/音频/语言/游戏/观察者/种子查询器），索引>=3需左移1
		if (tabs.size() == 8 && last_index >= 3){
			select(last_index-1);
		} else if (last_index >= tabs.size()){
			select(0);
		} else {
			select(last_index);
		}

	}

	@Override
	public void hide() {
		super.hide();
		//resets generators because there's no need to retain chars for languages not selected
		ShatteredPixelDungeon.seamlessResetScene(new Game.SceneChangeCallback() {
			@Override
			public void beforeCreate() {
				Game.platform.resetGenerators();
			}
			@Override
			public void afterCreate() {
				//do nothing
			}
		});
	}

	private static class DisplayTab extends Component {

		//显示页内容整体可上下滑动：内容超出可视高度时按住拖动查看
		private Component content;
		private ScrollPane pane;

		RenderedTextBlock title;
		ColorBlock sep1;
		CheckBox chkFullscreen;
		CheckBox chkLandscape;
		ColorBlock sep2;
		OptionSlider optBrightness;
		OptionSlider optVisGrid;
		OptionSlider optFollowIntensity;
		OptionSlider optScreenShake;
		RedButton btnDamageMode;
		CheckBox chkDodgeAnim;
		CheckBox chkBossIntro;
		RenderedTextBlock descBossIntro;
		CheckBox chkSnowfieldAnim;
		RenderedTextBlock descSnowfieldAnim;
		CheckBox lighting;
		CheckBox art;
		RenderedTextBlock artHint;
		boolean artInstalled;

		@Override
		protected void createChildren() {
			content = new Component();
			pane = new ScrollPane(content);
			add(pane);

			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			content.add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			content.add(sep1);

			String fullscreenText = Messages.get(this, "fullscreen");
			if (DeviceCompat.isAndroid()){
				fullscreenText = Messages.get(this, "hide_navigation");
			} else if (DeviceCompat.isiOS()){
				fullscreenText = Messages.get(this, "hide_gesture");
			}
			chkFullscreen = new CheckBox( fullscreenText ) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.fullscreen(checked());
				}
			};
			if (Game.platform.supportsFullScreen()){
				chkFullscreen.checked(SPDSettings.fullscreen());
			} else {
				chkFullscreen.checked(true);
				chkFullscreen.enable(false);
			}
			content.add(chkFullscreen);

			if (DeviceCompat.isAndroid()) {
				chkLandscape = new CheckBox(Messages.get(this, "landscape")) {
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.landscape(checked());
					}
				};
				chkLandscape.checked(SPDSettings.landscape());
				content.add(chkLandscape);
			}

			sep2 = new ColorBlock(1, 1, 0xFF000000);
			content.add(sep2);

			optBrightness = new OptionSlider(Messages.get(this, "brightness"),
					Messages.get(this, "dark"), Messages.get(this, "bright"), -1, 1) {
				@Override
				protected void onChange() {
					SPDSettings.brightness(getSelectedValue());
				}
			};
			optBrightness.setSelectedValue(SPDSettings.brightness());
			content.add(optBrightness);

			optVisGrid = new OptionSlider(Messages.get(this, "visual_grid"),
					Messages.get(this, "off"), Messages.get(this, "high"), -1, 2) {
				@Override
				protected void onChange() {
					SPDSettings.visualGrid(getSelectedValue());
				}
			};
			optVisGrid.setSelectedValue(SPDSettings.visualGrid());
			content.add(optVisGrid);

			optFollowIntensity = new OptionSlider(Messages.get(this, "camera_follow"),
					Messages.get(this, "low"), Messages.get(this, "high"), 1, 4) {
				@Override
				protected void onChange() {
					SPDSettings.cameraFollow(getSelectedValue());
				}
			};
			optFollowIntensity.setSelectedValue(SPDSettings.cameraFollow());
			content.add(optFollowIntensity);

			optScreenShake = new OptionSlider(Messages.get(this, "screenshake"),
					Messages.get(this, "off"), Messages.get(this, "high"), 0, 4) {
				@Override
				protected void onChange() {
					SPDSettings.screenShake(getSelectedValue());
				}
			};
			optScreenShake.setSelectedValue(SPDSettings.screenShake());
			content.add(optScreenShake);

			//伤害显示模式：点击弹出选项卡（默认 / RPG / 掉落式）
			btnDamageMode = new RedButton("") {
				@Override
				protected void onClick() {
					super.onClick();
					ShatteredPixelDungeon.scene().addToFront(new WndOptions(
							Icons.get(Icons.PREFS),
							Messages.get(DisplayTab.class, "damage_display"),
							Messages.get(DisplayTab.class, "damage_display_desc"),
							Messages.get(DisplayTab.class, "damage_display_default"),
							Messages.get(DisplayTab.class, "damage_display_rpg"),
							Messages.get(DisplayTab.class, "damage_display_drop")){
						@Override
						protected void onSelect( int index ) {
							SPDSettings.damageDisplayMode(index);
							updateDamageModeText();
						}
					});
				}
			};
			updateDamageModeText();
			content.add(btnDamageMode);

			//闪避动画（默认开启）：英雄纯闪避时播放「变透明+后挪半步」的程序动画，关闭则不播放
			chkDodgeAnim = new CheckBox( Messages.get(this, "dodge_anim") ) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.dodgeAnimation(checked());
				}
			};
			chkDodgeAnim.checked(SPDSettings.dodgeAnimation());
			content.add(chkDodgeAnim);

			chkBossIntro = new CheckBox(Messages.get(this, "boss_intro_animations")) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.bossIntroAnimations(checked());
					if (!checked()) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.cancel();
				}
			};
			chkBossIntro.checked(SPDSettings.bossIntroAnimations());
			content.add(chkBossIntro);
			descBossIntro = PixelScene.renderTextBlock(Messages.get(this, "boss_intro_animations_desc"), 7);
			descBossIntro.hardlight(0x888888);
			content.add(descBossIntro);

			//雪原动画加速（默认关闭）：开启后雪原系怪物（含BOSS）的攻击动画加快，
			//变怪物挑战里的雪山大脚怪 / 黑暗骑士兽人形态同样生效；不影响伤害与回合
			chkSnowfieldAnim = new CheckBox( Messages.get(this, "snowfield_anim_speed") ) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.snowfieldAnimSpeed(checked());
					refreshMobFormAnim();
				}
			};
			chkSnowfieldAnim.checked(SPDSettings.snowfieldAnimSpeed());
			content.add(chkSnowfieldAnim);

			descSnowfieldAnim = PixelScene.renderTextBlock(Messages.get(this, "snowfield_anim_speed_desc"), 7);
			descSnowfieldAnim.hardlight(0x888888);
			content.add(descSnowfieldAnim);

			lighting = new CheckBox(Messages.get(this, "scene_lighting")) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.sceneLighting(checked());
				}
			};
			lighting.checked(SPDSettings.sceneLighting());
			content.add(lighting);

			artInstalled = AdvancedArtPack.installed();
			art = new CheckBox(Messages.get(this, "advanced_art")) {
				{
					// StyledButton.enable only dims text and icon. The locked row also needs a grey panel.
					if (!artInstalled) {
						remove(bg);
						bg.destroy();
						bg = Chrome.get(Chrome.Type.GREY_BUTTON);
						addToBack(bg);
						icon.tint(0x999999, 1f);
					}
				}

				@Override
				protected void onClick() {
					if (!artInstalled) return;
					super.onClick();
					SPDSettings.advancedArt(checked());
					updateArtHint();
					DisplayTab.this.layout();
				}
			};
			art.checked(artInstalled && SPDSettings.advancedArt());
			content.add(art);
			artHint = PixelScene.renderTextBlock(7);
			content.add(artHint);
			updateArtHint();
		}

		private void updateArtHint() {
			boolean pending = art.checked() != (AdvancedArtPack.activeDirectory() != null)
					|| AdvancedArtPack.replacementPending();
			String key = !artInstalled ? "art_missing" : !pending ? "art_restart"
					: art.checked() ? "art_enable" : "art_disable";
			artHint.text(Messages.get(this, key));
			artHint.hardlight(artInstalled && pending ? TITLE_COLOR : 0x888888);

		}

		//刷新「伤害显示模式」按钮文本（显示当前选中项）
		private void updateDamageModeText(){
			int m = SPDSettings.damageDisplayMode();
			String val = Messages.get(DisplayTab.class,
					m == 1 ? "damage_display_rpg" : (m == 2 ? "damage_display_drop" : "damage_display_default"));
			btnDamageMode.text(Messages.get(DisplayTab.class, "damage_display_cur", val));
		}

		/**
		 * 「动画加速」切换后立即生效：由英雄精灵判断是否为雪原变形或分段攻击皮肤，
		 * 只刷新攻击动画帧间隔（不重建模型、不打断正在播放的动画）。
		 * 只在 GameScene 内处理，避免在标题/结算等界面动残留的 Dungeon.hero。
		 */
		private void refreshMobFormAnim(){
			if (Dungeon.hero == null || !(ShatteredPixelDungeon.scene() instanceof GameScene)){
				return;
			}
			if (Dungeon.hero.sprite instanceof HeroSprite){
				((HeroSprite)Dungeon.hero.sprite).refreshMobAttackAnimSpeed();
			}
		}

		//可视高度上限：屏幕内可用高度（扣除窗口上下边框与底部页签栏）
		static float maxVisibleHeight(){
			return Game.height / (float)PixelScene.defaultZoom - 46;
		}

		@Override
		protected void layout() {

			//内容坐标从 0 开始（滚动区内部坐标系）
			float bottom = 0;

			title.setPos((width - title.width())/2, bottom + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			bottom = sep1.y + 1;

			chkFullscreen.setRect(0, bottom + GAP, width, BTN_HEIGHT);
			bottom = chkFullscreen.bottom();

			if (chkLandscape != null) {
				chkLandscape.setRect(0, bottom + GAP, width, BTN_HEIGHT);
				bottom = chkLandscape.bottom();
			}

			sep2.size(width, 1);
			sep2.y = bottom + GAP;
			bottom = sep2.y + 1;

			if (width > 200){
				optBrightness.setRect(0, bottom + GAP, width/2-GAP/2, SLIDER_HEIGHT);
				optVisGrid.setRect(optBrightness.right() + GAP, optBrightness.top(), width/2-GAP/2, SLIDER_HEIGHT);

				optFollowIntensity.setRect(0, optVisGrid.bottom() + GAP, width/2-GAP/2, SLIDER_HEIGHT);
				optScreenShake.setRect(optFollowIntensity.right() + GAP, optFollowIntensity.top(), width/2-GAP/2, SLIDER_HEIGHT);
			} else {
				optBrightness.setRect(0, bottom + GAP, width, SLIDER_HEIGHT);
				optVisGrid.setRect(0, optBrightness.bottom() + GAP, width, SLIDER_HEIGHT);

				optFollowIntensity.setRect(0, optVisGrid.bottom() + GAP, width, SLIDER_HEIGHT);
				optScreenShake.setRect(0, optFollowIntensity.bottom() + GAP, width, SLIDER_HEIGHT);
			}

			btnDamageMode.setRect(0, optScreenShake.bottom() + GAP, width, BTN_HEIGHT);
			bottom = btnDamageMode.bottom();

			chkDodgeAnim.setRect(0, bottom + GAP, width, BTN_HEIGHT);
			bottom = chkDodgeAnim.bottom();

			chkBossIntro.setRect(0, bottom + GAP, width, BTN_HEIGHT);
			descBossIntro.maxWidth((int)width);
			descBossIntro.setPos(0, chkBossIntro.bottom() + 2*GAP);
			bottom = descBossIntro.bottom();

			chkSnowfieldAnim.setRect(0, bottom + GAP, width, BTN_HEIGHT);
			bottom = chkSnowfieldAnim.bottom();

			descSnowfieldAnim.setPos(0, bottom + 2*GAP);
			descSnowfieldAnim.maxWidth((int)width);
			bottom = descSnowfieldAnim.bottom();

			lighting.setRect(0, bottom + GAP, width, BTN_HEIGHT);
			art.setRect(0, lighting.bottom() + GAP, width, BTN_HEIGHT);
			art.enable(artInstalled);
			artHint.maxWidth((int)width);
			artHint.setPos(0, art.bottom() + GAP);
			bottom = artHint.bottom() + 2*GAP;

			//内容尺寸与可视高度（内容超出可视区时可上下滑动）
			content.setSize(width, bottom);
			float visible = Math.min(bottom, maxVisibleHeight());
			height = visible;

			//滚动区布局依赖窗口相机坐标：挂到窗口后才生效
			//（WndSettings 在窗口尺寸确定后会再调用一次 layout 完成滚动区定位）
			if (camera() != null) {
				pane.setRect(0, 0, width, visible);
			}
		}

	}

	private static class UITab extends Component {

		RenderedTextBlock title;

		ColorBlock sep1;
		OptionSlider optUIMode;
		OptionSlider optUIScale;
		RedButton btnToolbarSettings;
		CheckBox chkFlipTags;
		ColorBlock sep2;
		CheckBox chkTitleUI;
		CheckBox chkHeroGrid;
		RenderedTextBlock descHeroGrid;
		CheckBox chkFont;
		CheckBox chkVibrate;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			//add slider for UI size only if device has enough space to support it
			float wMin = Game.width / PixelScene.MIN_WIDTH_FULL;
			float hMin = Game.height / PixelScene.MIN_HEIGHT_FULL;
			if (Math.min(wMin, hMin) >= 2*Game.density){
				optUIMode = new OptionSlider(
						Messages.get(this, "ui_mode"),
						Messages.get(this, "mobile"),
						Messages.get(this, "full"),
						0,
						2
				) {
					@Override
					protected void onChange() {
						SPDSettings.interfaceSize(getSelectedValue());
						ShatteredPixelDungeon.seamlessResetScene();
					}
				};
				optUIMode.setSelectedValue(SPDSettings.interfaceSize());
				add(optUIMode);
			}

			if ((int)Math.ceil(2* Game.density) < PixelScene.maxDefaultZoom) {
				optUIScale = new OptionSlider(Messages.get(this, "scale"),
						(int)Math.ceil(2* Game.density)+ "X",
						PixelScene.maxDefaultZoom + "X",
						(int)Math.ceil(2* Game.density),
						PixelScene.maxDefaultZoom ) {
					@Override
					protected void onChange() {
						if (getSelectedValue() != SPDSettings.scale()) {
							SPDSettings.scale(getSelectedValue());
							ShatteredPixelDungeon.seamlessResetScene();
						}
					}
				};
				optUIScale.setSelectedValue(PixelScene.defaultZoom);
				add(optUIScale);
			}

			if (SPDSettings.interfaceSize() == 0) {
				btnToolbarSettings = new RedButton(Messages.get(this, "toolbar_settings"), 9){
					@Override
					protected void onClick() {
						ShatteredPixelDungeon.scene().addToFront(new Window(){

							RenderedTextBlock barDesc;
							RedButton btnSplit; RedButton btnGrouped; RedButton btnCentered;
							CheckBox chkQuickSwapper;
							RenderedTextBlock swapperDesc;
							CheckBox chkFlipToolbar;
							CheckBox chkFlipTags;

							{
								barDesc = PixelScene.renderTextBlock(Messages.get(WndSettings.UITab.this, "mode"), 9);
								add(barDesc);

								btnSplit = new RedButton(Messages.get(WndSettings.UITab.this, "split")) {
									@Override
									protected void onClick() {
										textColor(TITLE_COLOR);
										btnGrouped.textColor(WHITE);
										btnCentered.textColor(WHITE);
										SPDSettings.toolbarMode(Toolbar.Mode.SPLIT.name());
										Toolbar.updateLayout();
									}
								};
								if (SPDSettings.toolbarMode().equals(Toolbar.Mode.SPLIT.name())) {
									btnSplit.textColor(TITLE_COLOR);
								}
								add(btnSplit);

								btnGrouped = new RedButton(Messages.get(WndSettings.UITab.this, "group")) {
									@Override
									protected void onClick() {
										btnSplit.textColor(WHITE);
										textColor(TITLE_COLOR);
										btnCentered.textColor(WHITE);
										SPDSettings.toolbarMode(Toolbar.Mode.GROUP.name());
										Toolbar.updateLayout();
									}
								};
								if (SPDSettings.toolbarMode().equals(Toolbar.Mode.GROUP.name())) {
									btnGrouped.textColor(TITLE_COLOR);
								}
								add(btnGrouped);

								btnCentered = new RedButton(Messages.get(WndSettings.UITab.this, "center")) {
									@Override
									protected void onClick() {
										btnSplit.textColor(WHITE);
										btnGrouped.textColor(WHITE);
										textColor(TITLE_COLOR);
										SPDSettings.toolbarMode(Toolbar.Mode.CENTER.name());
										Toolbar.updateLayout();
									}
								};
								if (SPDSettings.toolbarMode().equals(Toolbar.Mode.CENTER.name())) {
									btnCentered.textColor(TITLE_COLOR);
								}
								add(btnCentered);

								chkQuickSwapper = new CheckBox(Messages.get(WndSettings.UITab.this, "quickslot_swapper")) {
									@Override
									protected void onClick() {
										super.onClick();
										SPDSettings.quickSwapper(checked());
										Toolbar.updateLayout();
									}
								};
								chkQuickSwapper.checked(SPDSettings.quickSwapper());
								add(chkQuickSwapper);

								swapperDesc = PixelScene.renderTextBlock(Messages.get(WndSettings.UITab.this, "swapper_desc"), 5);
								swapperDesc.hardlight(0x888888);
								add(swapperDesc);

								chkFlipToolbar = new CheckBox(Messages.get(WndSettings.UITab.this, "flip_toolbar")) {
									@Override
									protected void onClick() {
										super.onClick();
										SPDSettings.flipToolbar(checked());
										Toolbar.updateLayout();
									}
								};
								chkFlipToolbar.checked(SPDSettings.flipToolbar());
								add(chkFlipToolbar);

								chkFlipTags = new CheckBox(Messages.get(WndSettings.UITab.this, "flip_indicators")){
									@Override
									protected void onClick() {
										super.onClick();
										SPDSettings.flipTags(checked());
										GameScene.layoutTags();
									}
								};
								chkFlipTags.checked(SPDSettings.flipTags());
								add(chkFlipTags);

								//layout
								resize(WIDTH_P, 0);

								barDesc.setPos((width - barDesc.width()) / 2f, GAP);
								PixelScene.align(barDesc);

								int btnWidth = (int) (width - 2 * GAP) / 3;
								btnSplit.setRect(0, barDesc.bottom() + GAP, btnWidth, BTN_HEIGHT-2);
								btnGrouped.setRect(btnSplit.right() + GAP, btnSplit.top(), btnWidth, BTN_HEIGHT-2);
								btnCentered.setRect(btnGrouped.right() + GAP, btnSplit.top(), btnWidth, BTN_HEIGHT-2);

								chkQuickSwapper.setRect(0, btnGrouped.bottom() + GAP, width, BTN_HEIGHT);

								swapperDesc.maxWidth(width);
								swapperDesc.setPos(0, chkQuickSwapper.bottom()+1);

								if (width > 200) {
									chkFlipToolbar.setRect(0, swapperDesc.bottom() + GAP, width / 2 - 1, BTN_HEIGHT);
									chkFlipTags.setRect(chkFlipToolbar.right() + GAP, chkFlipToolbar.top(), width / 2 - 1, BTN_HEIGHT);
								} else {
									chkFlipToolbar.setRect(0, swapperDesc.bottom() + GAP, width, BTN_HEIGHT);
									chkFlipTags.setRect(0, chkFlipToolbar.bottom() + GAP, width, BTN_HEIGHT);
								}

								resize(WIDTH_P, (int)chkFlipTags.bottom());

							}
						});
					}
				};
				add(btnToolbarSettings);

			} else {

				chkFlipTags = new CheckBox(Messages.get(this, "flip_indicators")) {
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.flipTags(checked());
						GameScene.layoutTags();
					}
				};
				chkFlipTags.checked(SPDSettings.flipTags());
				add(chkFlipTags);

			}

			chkTitleUI = new CheckBox(Messages.get(this, "title_ui_optimized")){
				@Override protected void onClick(){
					super.onClick();
					SPDSettings.titleUiOptimized(checked());
					if (Game.scene() instanceof TitleScene) ShatteredPixelDungeon.switchNoFade(TitleScene.class);
				}
			};
			chkTitleUI.checked(SPDSettings.titleUiOptimized());
			add(chkTitleUI);

			//人物界面优化（默认勾选）：竖屏选人界面以两排网格显示全部职业，关闭则恢复底部滑动列表
			chkHeroGrid = new CheckBox(Messages.get(this, "hero_grid_ui")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.heroGridUI(checked());
				}
			};
			chkHeroGrid.checked(SPDSettings.heroGridUI());
			add(chkHeroGrid);

			descHeroGrid = PixelScene.renderTextBlock(Messages.get(this, "hero_grid_ui_desc"), 7);
			descHeroGrid.hardlight(0x888888);
			add(descHeroGrid);

			sep2 = new ColorBlock(1, 1, 0xFF000000);
			add(sep2);

			chkFont = new CheckBox(Messages.get(this, "system_font")){
				@Override
				protected void onClick() {
					super.onClick();
					ShatteredPixelDungeon.seamlessResetScene(new Game.SceneChangeCallback() {
						@Override
						public void beforeCreate() {
							SPDSettings.systemFont(checked());
						}

						@Override
						public void afterCreate() {
							//do nothing
						}
					});
				}
			};
			chkFont.checked(SPDSettings.systemFont());
			add(chkFont);

			chkVibrate = new CheckBox(Messages.get(this, "vibration")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.vibration(checked());
					if (checked()){
						Game.vibrate(250);
					}
				}
			};
			chkVibrate.enable(Game.platform.supportsVibration());
			if (chkVibrate.active) {
				chkVibrate.checked(SPDSettings.vibration());
			}
			add(chkVibrate);
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			height = sep1.y + 1;

			if (optUIMode != null && optUIScale != null && width > 200){
				optUIMode.setRect(0, height + GAP, width/2-1, SLIDER_HEIGHT);
				optUIScale.setRect(width/2+1, height + GAP, width/2-1, SLIDER_HEIGHT);
				height = optUIScale.bottom();
			} else {
				if (optUIMode != null) {
					optUIMode.setRect(0, height + GAP, width, SLIDER_HEIGHT);
					height = optUIMode.bottom();
				}

				if (optUIScale != null) {
					optUIScale.setRect(0, height + GAP, width, SLIDER_HEIGHT);
					height = optUIScale.bottom();
				}
			}

			if (btnToolbarSettings != null) {
				btnToolbarSettings.setRect(0, height + GAP, width, BTN_HEIGHT);
				height = btnToolbarSettings.bottom();
			} else {
				chkFlipTags.setRect(0, height + GAP, width, BTN_HEIGHT);
				height = chkFlipTags.bottom();
			}

			chkTitleUI.setRect(0, height + GAP, width, BTN_HEIGHT);
			chkHeroGrid.setRect(0, chkTitleUI.bottom() + GAP, width, BTN_HEIGHT);
			height = chkHeroGrid.bottom();

			descHeroGrid.setPos(0, chkHeroGrid.bottom() + GAP);
			descHeroGrid.maxWidth((int)width);
			height = descHeroGrid.bottom();

			sep2.size(width, 1);
			sep2.y = height + GAP;

			if (width > 200) {
				chkFont.setRect(0, sep2.y + 1 + GAP, width/2-1, BTN_HEIGHT);
				chkVibrate.setRect(chkFont.right()+2, chkFont.top(), width/2-1, BTN_HEIGHT);
				height = chkVibrate.bottom();

			} else {
				chkFont.setRect(0, sep2.y + 1 + GAP, width, BTN_HEIGHT);
				chkVibrate.setRect(0, chkFont.bottom() + GAP, width, BTN_HEIGHT);
				height = chkVibrate.bottom();
			}
		}

	}

	private static class InputTab extends Component{

		RenderedTextBlock title;
		ColorBlock sep1;

		RedButton btnKeyBindings;
		RedButton btnControllerBindings;

		ColorBlock sep2;

		OptionSlider optControlSens;
		OptionSlider optHoldMoveSens;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			if (DeviceCompat.hasHardKeyboard()){

				btnKeyBindings = new RedButton(Messages.get(this, "key_bindings")){
					@Override
					protected void onClick() {
						super.onClick();
						ShatteredPixelDungeon.scene().addToFront(new WndKeyBindings(false));
					}
				};

				add(btnKeyBindings);
			}

			if (ControllerHandler.isControllerConnected()){
				btnControllerBindings = new RedButton(Messages.get(this, "controller_bindings")){
					@Override
					protected void onClick() {
						super.onClick();
						ShatteredPixelDungeon.scene().addToFront(new WndKeyBindings(true));
					}
				};

				add(btnControllerBindings);
			}

			sep2 = new ColorBlock(1, 1, 0xFF000000);
			add(sep2);


			optControlSens = new OptionSlider(
					Messages.get(this, "controller_sensitivity"),
					"1",
					"10",
					1,
					10
			) {
				@Override
				protected void onChange() {
					SPDSettings.controllerPointerSensitivity(getSelectedValue());
				}
			};
			optControlSens.setSelectedValue(SPDSettings.controllerPointerSensitivity());
			add(optControlSens);

			optHoldMoveSens = new OptionSlider(
					Messages.get(this, "movement_sensitivity"),
					Messages.get(this, "off"),
					Messages.get(this, "high"),
					0,
					4
			) {
				@Override
				protected void onChange() {
					SPDSettings.movementHoldSensitivity(getSelectedValue());
				}
			};
			optHoldMoveSens.setSelectedValue(SPDSettings.movementHoldSensitivity());
			add(optHoldMoveSens);
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			height = sep1.y+1;

			if (width > 200 && btnKeyBindings != null && btnControllerBindings != null){
				btnKeyBindings.setRect(0, height + GAP, width/2-1, BTN_HEIGHT);
				btnControllerBindings.setRect(width/2+1, height + GAP, width/2-1, BTN_HEIGHT);
				height = btnControllerBindings.bottom();
			} else {
				if (btnKeyBindings != null) {
					btnKeyBindings.setRect(0, height + GAP, width, BTN_HEIGHT);
					height = btnKeyBindings.bottom();
				}

				if (btnControllerBindings != null) {
					btnControllerBindings.setRect(0, height + GAP, width, BTN_HEIGHT);
					height = btnControllerBindings.bottom();
				}
			}

			sep2.size(width, 1);
			sep2.y = height+ GAP;

			if (width > 200){
				optControlSens.setRect(0, sep2.y + 1 + GAP, width/2-1, SLIDER_HEIGHT);
				optHoldMoveSens.setRect(width/2 + 1, optControlSens.top(), width/2 -1, SLIDER_HEIGHT);
			} else {
				optControlSens.setRect(0, sep2.y + 1 + GAP, width, SLIDER_HEIGHT);
				optHoldMoveSens.setRect(0, optControlSens.bottom() + GAP, width, SLIDER_HEIGHT);
			}

			height = optHoldMoveSens.bottom();

		}
	}

	private static class DataTab extends Component{

		RenderedTextBlock title;
		ColorBlock sep1;
		CheckBox chkNews;
		CheckBox chkUpdates;
		CheckBox chkBetas;
		CheckBox chkWifi;
		CheckBox chkTelemetry;
		/** 「解锁全图鉴」按钮：全部图鉴已收录时为 null（不显示） */
		RedButton btnUnlockCatalog;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			//未点击过时显示：点击后一次性解锁全部图鉴（物品/单位/文献），并永久不再显示
			if (!SPDSettings.catalogUnlockUsed()){
				btnUnlockCatalog = new RedButton(Messages.get(this, "unlock_catalog")){
					@Override
					protected void onClick() {
						super.onClick();
						Catalog.unlockAll();
						Bestiary.unlockAll();
						for (Document doc : Document.values()){
							if (doc.isLoreDoc()){
								for (String page : doc.pageNames()){
									doc.findPage(page);
								}
							}
						}
						Journal.saveGlobal();
						SPDSettings.catalogUnlockUsed(true);
						DataTab.this.remove(btnUnlockCatalog);
						btnUnlockCatalog = null;
						DataTab.this.layout();
					}
				};
				add(btnUnlockCatalog);
			}

			chkNews = new CheckBox(Messages.get(this, "news")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.news(checked());
					News.clearArticles();
				}
			};
			chkNews.checked(SPDSettings.news());
			add(chkNews);

			if (Updates.supportsUpdates() && Updates.supportsUpdatePrompts()) {
				chkUpdates = new CheckBox(Messages.get(this, "updates")) {
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.updates(checked());
						Updates.clearUpdate();
					}
				};
				chkUpdates.checked(SPDSettings.updates());
				add(chkUpdates);

				if (Updates.supportsBetaChannel()){
					chkBetas = new CheckBox(Messages.get(this, "betas")) {
						@Override
						protected void onClick() {
							super.onClick();
							SPDSettings.betas(checked());
							Updates.clearUpdate();
						}
					};
					chkBetas.checked(SPDSettings.betas());
					add(chkBetas);
				}
			}

			if (!DeviceCompat.isDesktop()){
				chkWifi = new CheckBox(Messages.get(this, "wifi")){
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.WiFi(checked());
					}
				};
				chkWifi.checked(SPDSettings.WiFi());
				add(chkWifi);
			}

			//统计埋点开关（默认开启；关闭时清空未上传队列）
			chkTelemetry = new CheckBox(Messages.get(this, "telemetry")){
				@Override
				protected void onClick() {
					super.onClick();
					Telemetry.setEnabled(checked());
				}
			};
			chkTelemetry.checked(SPDSettings.telemetry());
			add(chkTelemetry);
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			float pos;
			if (width > 200 && chkUpdates != null){
				chkNews.setRect(0, sep1.y + 1 + GAP, width/2-1, BTN_HEIGHT);
				chkUpdates.setRect(chkNews.right() + GAP, chkNews.top(), width/2-1, BTN_HEIGHT);
				pos = chkUpdates.bottom();
			} else {
				chkNews.setRect(0, sep1.y + 1 + GAP, width, BTN_HEIGHT);
				pos = chkNews.bottom();
				if (chkUpdates != null) {
					chkUpdates.setRect(0, chkNews.bottom() + GAP, width, BTN_HEIGHT);
					pos = chkUpdates.bottom();
				}
			}

			if (chkBetas != null){
				chkBetas.setRect(0, pos + GAP, width, BTN_HEIGHT);
				pos = chkBetas.bottom();
			}

			if (chkWifi != null){
				chkWifi.setRect(0, pos + GAP, width, BTN_HEIGHT);
				pos = chkWifi.bottom();
			}

			if (chkTelemetry != null){
				chkTelemetry.setRect(0, pos + GAP, width, BTN_HEIGHT);
				pos = chkTelemetry.bottom();
			}

			if (btnUnlockCatalog != null){
				btnUnlockCatalog.setRect(0, pos + GAP, width, BTN_HEIGHT);
				pos = btnUnlockCatalog.bottom();
			}

			height = pos;

		}
	}

	private static class AudioTab extends Component {

		RenderedTextBlock title;
		ColorBlock sep1;
		OptionSlider optMusic;
		CheckBox chkMusicMute;
		ColorBlock sep2;
		OptionSlider optSFX;
		CheckBox chkMuteSFX;
		ColorBlock sep3;
		CheckBox chkIgnoreSilent;
		CheckBox chkMusicBG;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			optMusic = new OptionSlider(Messages.get(this, "music_vol"), "0", "10", 0, 10) {
				@Override
				protected void onChange() {
					SPDSettings.musicVol(getSelectedValue());
				}
			};
			optMusic.setSelectedValue(SPDSettings.musicVol());
			add(optMusic);

			chkMusicMute = new CheckBox(Messages.get(this, "music_mute")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.music(!checked());
				}
			};
			chkMusicMute.checked(!SPDSettings.music());
			add(chkMusicMute);

			sep2 = new ColorBlock(1, 1, 0xFF000000);
			add(sep2);

			optSFX = new OptionSlider(Messages.get(this, "sfx_vol"), "0", "10", 0, 10) {
				@Override
				protected void onChange() {
					SPDSettings.SFXVol(getSelectedValue());
					if (Random.Int(100) == 0){
						Sample.INSTANCE.play(Assets.Sounds.MIMIC);
					} else {
						Sample.INSTANCE.play(Random.oneOf(Assets.Sounds.GOLD,
								Assets.Sounds.HIT,
								Assets.Sounds.ITEM,
								Assets.Sounds.SHATTER,
								Assets.Sounds.EVOKE,
								Assets.Sounds.SECRET));
					}
				}
			};
			optSFX.setSelectedValue(SPDSettings.SFXVol());
			add(optSFX);

			chkMuteSFX = new CheckBox( Messages.get(this, "sfx_mute") ) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.soundFx(!checked());
					Sample.INSTANCE.play( Assets.Sounds.CLICK );
				}
			};
			chkMuteSFX.checked(!SPDSettings.soundFx());
			add( chkMuteSFX );

			if (DeviceCompat.isiOS()){

				sep3 = new ColorBlock(1, 1, 0xFF000000);
				add(sep3);

				chkIgnoreSilent = new CheckBox( Messages.get(this, "ignore_silent") ){
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.ignoreSilentMode(checked());
					}
				};
				chkIgnoreSilent.checked(SPDSettings.ignoreSilentMode());
				add(chkIgnoreSilent);

			} else if (DeviceCompat.isDesktop()){

				sep3 = new ColorBlock(1, 1, 0xFF000000);
				add(sep3);

				chkMusicBG = new CheckBox( Messages.get(this, "music_bg") ){
					@Override
					protected void onClick() {
						super.onClick();
						SPDSettings.playMusicInBackground(checked());
					}
				};
				chkMusicBG.checked(SPDSettings.playMusicInBackground());
				add(chkMusicBG);
			}
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			if (width > 200) {
				optMusic.setRect(0, sep1.y + 1 + GAP, width/2-1, SLIDER_HEIGHT);
				chkMusicMute.setRect(0, optMusic.bottom() + GAP, width/2-1, BTN_HEIGHT);

				sep2.size(width, 1);
				sep2.y = sep1.y; //just have them overlap

				optSFX.setRect(optMusic.right()+2, sep2.y + 1 + GAP, width/2-1, SLIDER_HEIGHT);
				chkMuteSFX.setRect(chkMusicMute.right()+2, optSFX.bottom() + GAP, width/2-1, BTN_HEIGHT);

			} else {
				optMusic.setRect(0, sep1.y + 1 + GAP, width, SLIDER_HEIGHT);
				chkMusicMute.setRect(0, optMusic.bottom() + GAP, width, BTN_HEIGHT);

				sep2.size(width, 1);
				sep2.y = chkMusicMute.bottom() + GAP;

				optSFX.setRect(0, sep2.y + 1 + GAP, width, SLIDER_HEIGHT);
				chkMuteSFX.setRect(0, optSFX.bottom() + GAP, width, BTN_HEIGHT);
			}

			height = chkMuteSFX.bottom();

			if (chkIgnoreSilent != null){
				sep3.size(width, 1);
				sep3.y = chkMuteSFX.bottom() + GAP;

				chkIgnoreSilent.setRect(0, sep3.y + 1 + GAP, width, BTN_HEIGHT);
				height = chkIgnoreSilent.bottom();
			} else if (chkMusicBG != null){
				sep3.size(width, 1);
				sep3.y = chkMuteSFX.bottom() + GAP;

				chkMusicBG.setRect(0, sep3.y + 1 + GAP, width, BTN_HEIGHT);
				height = chkMusicBG.bottom();
			}
		}

	}

	private static class LangsTab extends Component{

		final static int COLS_P = 3;
		final static int COLS_L = 6;

		final static int BTN_HEIGHT = 11;

		RenderedTextBlock title;
		ColorBlock sep1;
		RenderedTextBlock txtLangInfo;
		ColorBlock sep2;
		RedButton[] lanBtns;
		ColorBlock sep3;
		RenderedTextBlock txtTranifex;
		RedButton btnCredits;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			final ArrayList<Languages> langs = new ArrayList<>(Arrays.asList(Languages.values()));

			Languages nativeLang = Languages.matchLocale(Locale.getDefault());
			langs.remove(nativeLang);
			//move the native language to the top.
			langs.add(0, nativeLang);

			final Languages currLang = Messages.lang();

			txtLangInfo = PixelScene.renderTextBlock(6);
			String info = "_" + Messages.titleCase(currLang.nativeName()) + "_ - ";
			if (currLang == Languages.ENGLISH) info += "This is the source language, written by the developer.";
			else if (currLang.status() == Languages.Status.O_COMPLETE) info += Messages.get(this, "completed");
			else if (currLang.status() == Languages.Status.__UNREVIEW) info += Messages.get(this, "unreviewed");
			else if (currLang.status() == Languages.Status.X_UNFINISH) info += Messages.get(this, "unfinished");
			txtLangInfo.text(info);

			if (currLang.status() == Languages.Status.__UNREVIEW) txtLangInfo.setHightlighting(true, CharSprite.WARNING);
			else if (currLang.status() == Languages.Status.X_UNFINISH) txtLangInfo.setHightlighting(true, CharSprite.NEGATIVE);
			add(txtLangInfo);

			sep2 = new ColorBlock(1, 1, 0xFF000000);
			add(sep2);

			lanBtns = new RedButton[langs.size()];
			for (int i = 0; i < langs.size(); i++){
				final int langIndex = i;
				RedButton btn = new RedButton(Messages.titleCase(langs.get(i).nativeName()), 6){
					@Override
					protected void onClick() {
						super.onClick();
						Messages.setup(langs.get(langIndex));
						ShatteredPixelDungeon.seamlessResetScene(new Game.SceneChangeCallback() {
							@Override
							public void beforeCreate() {
								SPDSettings.language(langs.get(langIndex));
								GameLog.wipe();
								Game.platform.resetGenerators();
							}
							@Override
							public void afterCreate() {
								//do nothing
							}
						});
					}
				};
				if (currLang == langs.get(i)){
					btn.textColor(TITLE_COLOR);
				} else {
					switch (langs.get(i).status()) {
						case X_UNFINISH:
							btn.textColor(0x888888);
							break;
						case __UNREVIEW:
							btn.textColor(0xBBBBBB);
							break;
						case O_COMPLETE:
							//完整翻译：默认颜色
							break;
					}
				}
				lanBtns[i] = btn;
				add(btn);
			}

			sep3 = new ColorBlock(1, 1, 0xFF000000);
			add(sep3);

			txtTranifex = PixelScene.renderTextBlock(5);
			txtTranifex.text(Messages.get(this, "transifex"));
			add(txtTranifex);

			if (currLang != Languages.ENGLISH) {
				String credText = Messages.titleCase(Messages.get(this, "credits"));
				btnCredits = new RedButton(credText, credText.length() > 9 ? 6 : 9) {
					@Override
					protected void onClick() {
						super.onClick();
						String[] reviewers = currLang.reviewers();
						String[] translators = currLang.translators();

						int totalCredits = 2*reviewers.length + translators.length;
						int totalTokens = 2*totalCredits; //for spaces

						//additional space for titles, and newline chars
						if (reviewers.length > 0) totalTokens+=6;
						totalTokens +=4;

						String[] entries = new String[totalTokens];
						int index = 0;
						if (reviewers.length > 0){
							entries[0] = "_";
							entries[1] = Messages.titleCase(Messages.get(LangsTab.this, "reviewers"));
							entries[2] = "_";
							entries[3] = "\n";
							index = 4;
							for (int i = 0; i < reviewers.length; i++){
								entries[index] = reviewers[i];
								if (i < reviewers.length-1) entries[index] += ", ";
								entries[index+1] = " ";
								index += 2;
							}
							entries[index] = "\n";
							entries[index+1] = "\n";
							index += 2;
						}

						entries[index] = "_";
						entries[index+1] = Messages.titleCase(Messages.get(LangsTab.this, "translators"));
						entries[index+2] = "_";
						entries[index+3] = "\n";
						index += 4;

						//reviewers are also shown as translators
						for (int i = 0; i < reviewers.length; i++){
							entries[index] = reviewers[i];
							if (i < reviewers.length-1 || translators.length > 0) entries[index] += ", ";
							entries[index+1] = " ";
							index += 2;
						}

						for (int i = 0; i < translators.length; i++){
							entries[index] = translators[i];
							if (i < translators.length-1) entries[index] += ", ";
							entries[index+1] = " ";
							index += 2;
						}

						Window credits = new Window(0, 0, Chrome.get(Chrome.Type.TOAST));

						int w = PixelScene.landscape() ? 120 : 80;
						if (totalCredits >= 25) w *= 1.5f;

						RenderedTextBlock title = PixelScene.renderTextBlock(9);
						title.text(Messages.titleCase(Messages.get(LangsTab.this, "credits")), w);
						title.hardlight(TITLE_COLOR);
						title.setPos((w - title.width()) / 2, 0);
						credits.add(title);

						RenderedTextBlock text = PixelScene.renderTextBlock(7);
						text.maxWidth(w);
						text.tokens(entries);

						text.setPos(0, title.bottom() + 4);
						credits.add(text);

						credits.resize(w, (int) text.bottom() + 2);
						ShatteredPixelDungeon.scene().addToFront(credits);
					}
				};
				add(btnCredits);
			}

		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			txtLangInfo.setPos(0, sep1.y + 1 + GAP);
			txtLangInfo.maxWidth((int)width);

			y = txtLangInfo.bottom() + 2*GAP;
			int x = 0;

			sep2.size(width, 1);
			sep2.y = y;
			y += 2;

			int cols = PixelScene.landscape() ? COLS_L : COLS_P;
			int btnWidth = (int)Math.floor((width - (cols-1)) / cols);
			for (RedButton btn : lanBtns){
				btn.setRect(x, y, btnWidth, BTN_HEIGHT);
				btn.setPos(x, y);
				x += btnWidth+1;
				if (x + btnWidth > width){
					x = 0;
					y += BTN_HEIGHT+1;
				}
			}
			if (x > 0){
				y += BTN_HEIGHT+1;
			}

			sep3.size(width, 1);
			sep3.y = y;
			y += 2;

			if (btnCredits != null){
				btnCredits.setSize(btnCredits.reqWidth() + 2, 16);
				btnCredits.setPos(width - btnCredits.width(), y);

				txtTranifex.setPos(0, y);
				txtTranifex.maxWidth((int)btnCredits.left());

				height = Math.max(btnCredits.bottom(), txtTranifex.bottom());
			} else {
				txtTranifex.setPos(0, y);
				txtTranifex.maxWidth((int)width);

				height = txtTranifex.bottom();
			}

		}
	}

	private static class GameTab extends Component{
		//游戏设置页内容整体可上下滑动（玩家口径 2026-11-10）
		private Component content;
		private ScrollPane pane;

		RenderedTextBlock title;
		ColorBlock sep1;
		CheckBox chkRookie;
		RenderedTextBlock descRookie;
		CheckBox chkLegendTalents;
		RenderedTextBlock descLegend;
		CheckBox chkLegendSwitchFix;
		RenderedTextBlock descLegendSwitchFix;
		RedButton btnLegendCardAnim;
		RenderedTextBlock descLegendCardAnim;
		CheckBox chkUndoButton;
		RenderedTextBlock descUndo;
		CheckBox chkMisclickGuard;
		RenderedTextBlock descMisclick;
		CheckBox chkHarderAffix;
		RenderedTextBlock descHarderAffix;
		CheckBox chkSuperTrinkets;
		RenderedTextBlock descSuperTrinkets;
		CheckBox chkPetAutoSkill;
		RenderedTextBlock descPetAutoSkill;
		CheckBox chkGuideRework;
		RenderedTextBlock descGuideRework;

		@Override
		protected void createChildren() {
			content = new Component();
			pane = new ScrollPane(content);
			add(pane);

			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			content.add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			content.add(sep1);

			//菜鸟模式开关（2026-11-11）：融合原新手模式；新手前3局强制开启、无法取消
			boolean rookieForced = !SPDSettings.rookie() && SPDSettings.rookieActive();
			chkRookie = new CheckBox(Messages.get(this, "rookie_mode")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.rookie(checked());
				}
			};
			chkRookie.checked(SPDSettings.rookie() || rookieForced);
			if (rookieForced){
				chkRookie.enable(false);	//前3局强制期：置灰不可取消
			}
			content.add(chkRookie);

			descRookie = PixelScene.renderTextBlock(
					Messages.get(this, rookieForced ? "rookie_mode_desc_forced" : "rookie_mode_desc"), 7);
			descRookie.hardlight(0x888888);
			content.add(descRookie);

			chkLegendTalents = new CheckBox(Messages.get(this, "legend_talents")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.legendTalents(checked());
				}
			};
			chkLegendTalents.checked(SPDSettings.legendTalents());
			content.add(chkLegendTalents);

			descLegend = PixelScene.renderTextBlock(Messages.get(this, "legend_talents_desc"), 7);
			descLegend.hardlight(0x888888);
			content.add(descLegend);

			//传说天赋切屏修复（2026-11-15，默认勾选）：选择传说天赋时切屏不再让选项消失或重新随机
			chkLegendSwitchFix = new CheckBox(Messages.get(this, "legend_switch_fix")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.legendSwitchFix(checked());
				}
			};
			chkLegendSwitchFix.checked(SPDSettings.legendSwitchFix());
			content.add(chkLegendSwitchFix);

			descLegendSwitchFix = PixelScene.renderTextBlock(Messages.get(this, "legend_switch_fix_desc"), 7);
			descLegendSwitchFix.hardlight(0x888888);
			content.add(descLegendSwitchFix);

			//抽卡动画：A 翻牌 / B 星尘 / C 星轨 / D 原版列表（无动画），默认 B（电脑与手机一致）
			btnLegendCardAnim = new RedButton("") {
				@Override
				protected void onClick() {
					super.onClick();
					ShatteredPixelDungeon.scene().addToFront(new WndOptions(
							Icons.get(Icons.PREFS),
							Messages.get(GameTab.class, "legend_card_anim"),
							Messages.get(GameTab.class, "legend_card_anim_desc"),
							Messages.get(GameTab.class, "legend_card_anim_a"),
							Messages.get(GameTab.class, "legend_card_anim_b"),
							Messages.get(GameTab.class, "legend_card_anim_c"),
							Messages.get(GameTab.class, "legend_card_anim_d")){
						@Override
						protected void onSelect(int index) {
							SPDSettings.legendCardAnim(index);
							updateLegendCardAnimText();
						}
					});
				}
			};
			updateLegendCardAnimText();
			content.add(btnLegendCardAnim);

			descLegendCardAnim = PixelScene.renderTextBlock(Messages.get(this, "legend_card_anim_desc"), 7);
			descLegendCardAnim.hardlight(0x888888);
			content.add(descLegendCardAnim);

			chkUndoButton = new CheckBox(Messages.get(this, "undo_button")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.undoButton(checked());
				}
			};
			chkUndoButton.checked(SPDSettings.undoButton());
			content.add(chkUndoButton);

			descUndo = PixelScene.renderTextBlock(Messages.get(this, "undo_button_desc"), 7);
			descUndo.hardlight(0x888888);
			content.add(descUndo);

			chkMisclickGuard = new CheckBox(Messages.get(this, "misclick_guard")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.misclickGuard(checked());
				}
			};
			chkMisclickGuard.checked(SPDSettings.misclickGuard());
			content.add(chkMisclickGuard);

			descMisclick = PixelScene.renderTextBlock(Messages.get(this, "misclick_guard_desc"), 7);
			descMisclick.hardlight(0x888888);
			content.add(descMisclick);

			//更难的词条挑战（默认勾选）：词条挑战模式下普通/稀有怪按楼层段增幅，详细数值不显示
			chkHarderAffix = new CheckBox(Messages.get(this, "harder_affix_challenge")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.harderAffixChallenge(checked());
				}
			};
			chkHarderAffix.checked(SPDSettings.harderAffixChallenge());
			content.add(chkHarderAffix);

			descHarderAffix = PixelScene.renderTextBlock(Messages.get(this, "harder_affix_challenge_desc"), 7);
			descHarderAffix.hardlight(0x888888);
			content.add(descHarderAffix);

			//超级饰品开关：默认关；未解锁时禁用并显示解锁条件；只影响新局
			boolean superUnlocked = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isSuperTrinketsUnlocked();
			chkSuperTrinkets = new CheckBox(Messages.get(this, "super_trinkets")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.superTrinkets(checked());
				}
			};
			chkSuperTrinkets.checked(SPDSettings.superTrinkets() && superUnlocked);
			chkSuperTrinkets.enable(superUnlocked);
			content.add(chkSuperTrinkets);

			descSuperTrinkets = PixelScene.renderTextBlock(
					Messages.get(this, superUnlocked ? "super_trinkets_desc" : "super_trinkets_locked"), 7);
			descSuperTrinkets.hardlight(0x888888);
			content.add(descSuperTrinkets);

			//宝可梦模式：宠物自动释放技能（默认关 = 仅玩家点击技能键时释放）
			chkPetAutoSkill = new CheckBox(Messages.get(this, "pet_auto_skill")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.petAutoSkill(checked());
				}
			};
			chkPetAutoSkill.checked(SPDSettings.petAutoSkill());
			content.add(chkPetAutoSkill);

			descPetAutoSkill = PixelScene.renderTextBlock(Messages.get(this, "pet_auto_skill_desc"), 7);
			descPetAutoSkill.hardlight(0x888888);
			content.add(descPetAutoSkill);

			//探险者手册改进（2026-11-21，默认勾选）：全屏指南；关闭恢复旧版平铺列表
			chkGuideRework = new CheckBox(Messages.get(this, "guide_rework")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.guideRework(checked());
				}
			};
			chkGuideRework.checked(SPDSettings.guideRework());
			content.add(chkGuideRework);

			descGuideRework = PixelScene.renderTextBlock(Messages.get(this, "guide_rework_desc"), 7);
			descGuideRework.hardlight(0x888888);
			content.add(descGuideRework);
		}

		private void updateLegendCardAnimText(){
			int mode = SPDSettings.legendCardAnim();
			String val = Messages.get(GameTab.class,
					mode == 0 ? "legend_card_anim_a"
							: (mode == 2 ? "legend_card_anim_c"
							: (mode == 3 ? "legend_card_anim_d" : "legend_card_anim_b")));
			btnLegendCardAnim.text(Messages.get(GameTab.class, "legend_card_anim_cur", val));
		}

		@Override
		protected void layout() {
			float bottom = 0;

			title.setPos((width - title.width())/2, bottom + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			chkRookie.setRect(0, sep1.y + 1 + GAP, width, BTN_HEIGHT);

			descRookie.setPos(0, chkRookie.bottom() + 2*GAP);
			descRookie.maxWidth((int)width);

			chkLegendTalents.setRect(0, descRookie.bottom() + 2*GAP, width, BTN_HEIGHT);

			descLegend.setPos(0, chkLegendTalents.bottom() + 2*GAP);
			descLegend.maxWidth((int)width);

			chkLegendSwitchFix.setRect(0, descLegend.bottom() + 2*GAP, width, BTN_HEIGHT);

			descLegendSwitchFix.setPos(0, chkLegendSwitchFix.bottom() + 2*GAP);
			descLegendSwitchFix.maxWidth((int)width);

			btnLegendCardAnim.setRect(0, descLegendSwitchFix.bottom() + 2*GAP, width, BTN_HEIGHT);

			descLegendCardAnim.setPos(0, btnLegendCardAnim.bottom() + 2*GAP);
			descLegendCardAnim.maxWidth((int)width);

			chkUndoButton.setRect(0, descLegendCardAnim.bottom() + 2*GAP, width, BTN_HEIGHT);

			descUndo.setPos(0, chkUndoButton.bottom() + 2*GAP);
			descUndo.maxWidth((int)width);

			chkMisclickGuard.setRect(0, descUndo.bottom() + 2*GAP, width, BTN_HEIGHT);

			descMisclick.setPos(0, chkMisclickGuard.bottom() + 2*GAP);
			descMisclick.maxWidth((int)width);

			chkHarderAffix.setRect(0, descMisclick.bottom() + 2*GAP, width, BTN_HEIGHT);

			descHarderAffix.setPos(0, chkHarderAffix.bottom() + 2*GAP);
			descHarderAffix.maxWidth((int)width);

			chkSuperTrinkets.setRect(0, descHarderAffix.bottom() + 2*GAP, width, BTN_HEIGHT);

			descSuperTrinkets.setPos(0, chkSuperTrinkets.bottom() + 2*GAP);
			descSuperTrinkets.maxWidth((int)width);

			chkPetAutoSkill.setRect(0, descSuperTrinkets.bottom() + 2*GAP, width, BTN_HEIGHT);

			descPetAutoSkill.setPos(0, chkPetAutoSkill.bottom() + 2*GAP);
			descPetAutoSkill.maxWidth((int)width);

			chkGuideRework.setRect(0, descPetAutoSkill.bottom() + 3*GAP, width, BTN_HEIGHT);

			descGuideRework.setPos(0, chkGuideRework.bottom() + 2*GAP);
			descGuideRework.maxWidth((int)width);

			//内容尺寸与可视高度（内容超出可视区时可上下滑动）
			bottom = descGuideRework.bottom() + GAP;
			content.setSize(width, bottom);
			float visible = Math.min(bottom, DisplayTab.maxVisibleHeight());
			height = visible;

			if (camera() != null) {
				pane.setRect(0, 0, width, visible);
			}
		}
	}

	//惊天大变（观察者防守）专属设置页。两项：启用加速 / 自动跑局（自动跑局手机版没有，见下）。
	private static class SpectatorTab extends Component{
		RenderedTextBlock title;
		ColorBlock sep1;
		CheckBox chkAccelerate;
		RenderedTextBlock descAccelerate;
		CheckBox chkAutoRun;
		RenderedTextBlock descAutoRun;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			chkAccelerate = new CheckBox(Messages.get(this, "accelerate")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.spectatorAccelerate(checked());
				}
			};
			chkAccelerate.checked(SPDSettings.spectatorAccelerate());
			add(chkAccelerate);

			descAccelerate = PixelScene.renderTextBlock(Messages.get(this, "accelerate_desc"), 7);
			descAccelerate.hardlight(0x888888);
			add(descAccelerate);

			chkAutoRun = new CheckBox(Messages.get(this, "autorun")){
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.spectatorAutoRun(checked());
				}
			};
			chkAutoRun.checked(SPDSettings.spectatorAutoRun());
			//手机版没有自动跑局（玩家口径 2026-10-11）：勾选框与说明整块不显示
			chkAutoRun.visible = chkAutoRun.active = !DeviceCompat.isAndroid();
			add(chkAutoRun);

			descAutoRun = PixelScene.renderTextBlock(Messages.get(this, "autorun_desc"), 7);
			descAutoRun.hardlight(0x888888);
			descAutoRun.visible = !DeviceCompat.isAndroid();
			add(descAutoRun);
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width())/2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3*GAP;

			chkAccelerate.setRect(0, sep1.y + 1 + GAP, width, BTN_HEIGHT);

			descAccelerate.setPos(0, chkAccelerate.bottom() + 2*GAP);
			descAccelerate.maxWidth((int)width);

			//手机版到此为止（玩家口径 2026-10-11）：不排「自动跑局」，页面高度也收掉
			if (DeviceCompat.isAndroid()){
				height = descAccelerate.bottom() + GAP;
				return;
			}

			chkAutoRun.setRect(0, descAccelerate.bottom() + 3*GAP, width, BTN_HEIGHT);

			descAutoRun.setPos(0, chkAutoRun.bottom() + 2*GAP);
			descAutoRun.maxWidth((int)width);

			height = descAutoRun.bottom() + GAP;
		}
	}

	/**
	 * 种子查询器设置（2026-10-12）。
	 * 结构照参照包《魔绫的像素地牢》WndSettings$SeedfinderTab：最大深度 / 挑战代码 / 查询模式 / 子层搜查模式。
	 * 挑战代码与「英雄选择」共用同一份设置（SPDSettings.challenges，窗口关闭时自动存回）。
	 */
	private static class SeedfinderTab extends Component {

		CheckBox plusBranch;
		RedButton btnChallenges;
		RedButton btnMode;
		OptionSlider numFloors;
		ColorBlock sep1;
		RenderedTextBlock title;

		@Override
		protected void createChildren() {
			title = PixelScene.renderTextBlock(Messages.get(this, "title"), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			numFloors = new OptionSlider(
					Messages.get(this, "floors_slider") + " (" + SPDSettings.seedfinderFloors() + ")",
					"1", "30", 1, 30) {
				@Override
				protected void onChange() {
					SPDSettings.seedfinderFloors(getSelectedValue());
					//刷新标签里的当前值（同参照包口径：重建场景）
					ShatteredPixelDungeon.seamlessResetScene();
				}
			};
			numFloors.setSelectedValue(SPDSettings.seedfinderFloors());
			add(numFloors);

			sep1 = new ColorBlock(1, 1, 0xFF000000);
			add(sep1);

			btnChallenges = new RedButton(Messages.get(this, "challenges")) {
				@Override
				protected void onClick() {
					super.onClick();
					//挑战代码选择：窗口关闭（返回键）时由 WndChallenges 自动存回 SPDSettings.challenges
					ShatteredPixelDungeon.scene().addToFront(new WndChallenges(SPDSettings.challenges(), true) {
						@Override
						public void onBackPressed() {
							super.onBackPressed();
							btnChallenges.textColor(SPDSettings.challenges() == 0 ? 0xFFFFFF : 0xFFFF00);
						}
					});
				}
			};
			btnChallenges.textColor(SPDSettings.challenges() == 0 ? 0xFFFFFF : 0xFFFF00);
			add(btnChallenges);

			btnMode = new RedButton(Messages.get(this, SPDSettings.seedfinderConditionANY() ? "mode_any" : "mode_all")) {
				@Override
				protected void onClick() {
					super.onClick();
					SPDSettings.seedfinderConditionANY(!SPDSettings.seedfinderConditionANY());
					text(Messages.get(SeedfinderTab.class, SPDSettings.seedfinderConditionANY() ? "mode_any" : "mode_all"));
				}
			};
			add(btnMode);

			plusBranch = new CheckBox(Messages.get(this, "plusbranch_search")) {
				@Override
				protected void onClick() {
					super.onClick();
					if (checked()) {
						//先恢复原状，等用户确认；取消则保持不勾选
						checked(!checked());
						ShatteredPixelDungeon.scene().addToFront(new WndOptions(
								Icons.get(Icons.WARNING),
								Messages.get(SeedfinderTab.class, "plusbranch"),
								Messages.get(SeedfinderTab.class, "plusbranch_desc"),
								Messages.get(DisplayTab.class, "okay"),
								Messages.get(DisplayTab.class, "cancel")) {
							@Override
							protected void onSelect(int index) {
								if (index == 0) {
									plusBranch.checked(!plusBranch.checked());
									SPDSettings.seedfinderBranch(plusBranch.checked());
								}
							}
						});
					} else {
						SPDSettings.seedfinderBranch(false);
					}
				}
			};
			plusBranch.checked(SPDSettings.seedfinderBranch());
			add(plusBranch);
		}

		@Override
		protected void layout() {
			title.setPos((width - title.width()) / 2, y + GAP);
			sep1.size(width, 1);
			sep1.y = title.bottom() + 3 * GAP;

			float pos = sep1.y + 1 + GAP;

			numFloors.setRect(0, pos, width, SLIDER_HEIGHT);
			pos = numFloors.bottom() + GAP;

			btnChallenges.setRect(0, pos, (width / 2) - 1, BTN_HEIGHT);
			btnMode.setRect((width / 2) + 1, pos, width / 2, BTN_HEIGHT);
			pos = btnChallenges.bottom() + GAP;

			plusBranch.setRect(0, pos, width, BTN_HEIGHT);
			pos = plusBranch.bottom();

			height = pos;
		}
	}
}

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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder.SeedALRLogScene;
import com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder.SeedDailyLogScene;
import com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder.SeedFindLogScene;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.RectF;

/**
 * 种子工具主页（查种主页）。
 * <p>
 * 结构 1:1 复刻参照包《魔绫的像素地牢》的 scenes.SeedFinderScene：
 * 标题横幅 + 微光标牌 + 六个入口按钮（种子查找 / 种子分析 / 每日挑战 / 物品表 / 源代码致谢 / 设置）
 * + 版本号 + 退出按钮。入口来自「主界面 → 小工具 → 种子工具」。
 */
public class SeedFinderScene extends PixelScene {

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(MetaBackupScene.class);
	}

	@Override
	public void create() {
		super.create();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_1, Assets.Music.THEME_2},
				new float[]{1, 1},
				false);

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;

		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground(w, h);
		add(BG);

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		//标题横幅：与主界面同款（竖屏/横屏两套图）
		Image title = BannerSprites.get(landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		add(title);

		float topRegion = Math.max(title.height - 6, h * 0.45f);

		title.x = insets.left + (w - title.width()) / 2f;
		title.y = insets.top + 2 + (topRegion - title.height()) / 2f;
		align(title);

		//微光标牌（与主界面同款呼吸效果）
		Image signs = new Image(BannerSprites.get(landscape() ? BannerSprites.Type.TITLE_GLOW_LAND : BannerSprites.Type.TITLE_GLOW_PORT)) {
			private float time = 0;

			@Override
			public void update() {
				super.update();
				am = Math.max(0f, (float) Math.sin(time += Game.elapsed));
				if (time >= 1.5f * Math.PI) time = 0;
			}

			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		signs.x = title.x + (title.width() - signs.width()) / 2f;
		signs.y = title.y;
		add(signs);

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;

		StyledButton btnFind = new StyledButton(GREY_TR, Messages.get(this, "scout_seed_button")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(SeedFindLogScene.class);
			}
		};
		btnFind.icon(Icons.get(Icons.ENTER));
		add(btnFind);

		StyledButton btnAnalyze = new StyledButton(GREY_TR, Messages.get(this, "seedfinder_button")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(SeedALRLogScene.class);
			}
		};
		btnAnalyze.icon(Icons.get(Icons.MAGNIFY));
		add(btnAnalyze);

		StyledButton btnDaily = new StyledButton(GREY_TR, Messages.get(this, "scout_daily")) {
			@Override
			protected void onClick() {
				//三期实装（2026-10-13）：展示"今日挑战种子"（日期决定）的完整内容清单
				ShatteredPixelDungeon.switchNoFade(SeedDailyLogScene.class);
			}
		};
		btnDaily.icon(Icons.get(Icons.ENTER));
		add(btnDaily);

		StyledButton btnCatalog = new StyledButton(GREY_TR, Messages.get(this, "item_catalog")) {
			@Override
			protected void onClick() {
				//参照包指向它自己的图鉴；我们指向本作图鉴
				ShatteredPixelDungeon.switchNoFade(JournalScene.class);
			}
		};
		btnCatalog.icon(new ItemSprite(ItemSpriteSheet.POTION_AZURE));
		add(btnCatalog);

		StyledButton btnSource = new StyledButton(GREY_TR, Messages.get(this, "source")) {
			@Override
			protected void onClick() {
				//算法开源出处（参照包同款致谢链接）
				ShatteredPixelDungeon.platform.openURI("https://github.com/Elektrochecker/shpd-toolkit");
			}
		};
		btnSource.icon(Icons.get(Icons.NEWS));
		add(btnSource);

		StyledButton btnSettings = new StyledButton(GREY_TR, Messages.get(TitleScene.class, "settings")) {
			@Override
			protected void onClick() {
				//BUG 修复（2026-10-16）：同 MetaBackupScene——按钮内部裸写 addToFront 会把窗口
				//挂成该按钮的子节点，窗口被同场景里后加入的按钮压住。显式挂到场景上。
				ShatteredPixelDungeon.scene().addToFront(new WndSettings());
			}
		};
		btnSettings.icon(Icons.get(Icons.PREFS));
		add(btnSettings);

		//按钮区：沿用主界面的版面口径（横屏两行各三列；竖屏查找/分析整行 + 两两半宽）
		int BTN_HEIGHT = 20;
		float buttonAreaWidth = landscape() ? PixelScene.MIN_WIDTH_L - 6 : PixelScene.MIN_WIDTH_P - 2;
		float btnAreaLeft = insets.left + (w - buttonAreaWidth) / 2f;
		int GAP = Math.max(2, (int) (h - topRegion - (landscape() ? 2 : 4) * BTN_HEIGHT) / (landscape() ? 2 : 6));

		if (landscape()) {
			float thirdW = (buttonAreaWidth / 3f) - 2;
			btnFind.setRect(btnAreaLeft, insets.top + topRegion + GAP, thirdW, BTN_HEIGHT);
			btnAnalyze.setRect(btnFind.right() + 2, btnFind.top(), thirdW, BTN_HEIGHT);
			btnDaily.setRect(btnAnalyze.right() + 2, btnFind.top(), thirdW, BTN_HEIGHT);
			btnCatalog.setRect(btnFind.left(), btnFind.bottom() + GAP, thirdW, BTN_HEIGHT);
			btnSource.setRect(btnCatalog.right() + 2, btnCatalog.top(), thirdW, BTN_HEIGHT);
			btnSettings.setRect(btnSource.right() + 2, btnCatalog.top(), thirdW, BTN_HEIGHT);
		} else {
			float half = (buttonAreaWidth / 2f) - 1;
			btnFind.setRect(btnAreaLeft, insets.top + topRegion + GAP, buttonAreaWidth, BTN_HEIGHT);
			btnAnalyze.setRect(btnFind.left(), btnFind.bottom() + GAP, buttonAreaWidth, BTN_HEIGHT);
			btnDaily.setRect(btnFind.left(), btnAnalyze.bottom() + GAP, half, BTN_HEIGHT);
			btnCatalog.setRect(btnDaily.right() + 2, btnDaily.top(), half, BTN_HEIGHT);
			btnSource.setRect(btnFind.left(), btnDaily.bottom() + GAP, half, BTN_HEIGHT);
			btnSettings.setRect(btnSource.right() + 2, btnSource.top(), half, BTN_HEIGHT);
		}
		align(btnFind);
		align(btnAnalyze);
		align(btnDaily);
		align(btnCatalog);
		align(btnSource);
		align(btnSettings);

		//版本号：含中文的版本名会显示成问号，只显示数字版本号（同主界面口径）
		BitmapText version = new BitmapText("v" + Game.displayVersion(), pixelFont);
		version.measure();
		version.hardlight(0x888888);
		version.x = insets.left + w - version.width() - 4;
		version.y = insets.top + h - version.height() - 2;
		add(version);

		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(MetaBackupScene.class);
			}
		};
		btnExit.setPos(insets.left + w - btnExit.width(), insets.top);
		add(btnExit);

		fadeIn();
	}
}
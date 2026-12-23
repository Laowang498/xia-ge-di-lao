package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.RectF;

/**
 * 惊天大变（观察者防守）—— 模式主页面（玩家口径 2026-10-10）。
 *
 * 点击主菜单「惊天大变」后进入这里，外观**复刻主菜单**（同背景 / 同 banner / 同火把 / 同辉光 /
 * 同品牌字 / 同版本号），只在 banner 下加一行黄色小字「—— 惊天大变 ——」标识当前页面。
 * 按钮区只放四个（2×2）：
 *   · 进入地牢     → StartScene（存档界面；新游戏 → 配装 → 选职业，流程不变）
 *   · 单位陷阱图鉴 → SpectatorCodexScene（模式专属图鉴）
 *   · 营地         → CampScene（局外营地跨模式共用，经济互通）
 *   · 排行榜       → SpectatorRankingsScene（模式对局记录只统计在这里）
 *
 * 返回键 / 右上角 X → 主菜单 TitleScene（其 create() 会 SpectatorMode.exit() 复位，口径不变）。
 * 本场景绝不调 SpectatorMode.exit() —— 页面内来回切换模式必须保持开启。
 */
public class SpectatorTitleScene extends PixelScene {

	private Image title;
	private Image signs;

	private StyledButton btnDungeon;
	private StyledButton btnCodex;
	private StyledButton btnCamp;
	private StyledButton btnRankings;

	@Override
	public void create() {

		super.create();

		//营地金币余额等局外数据（幂等；与主菜单同一口径）
		MetaProgress.loadGlobal();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_1, Assets.Music.THEME_2},
				new float[]{1, 1},
				false);

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;

		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground( w, h );
		add( BG );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		title = BannerSprites.get( landscape() ? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT);
		add( title );

		float topRegion = Math.max(title.height - 6, h*0.45f);

		title.x = insets.left + (w - title.width()) / 2f;
		title.y = insets.top + 2 + (topRegion - title.height()) / 2f;

		align(title);

		if (landscape()){
			placeTorch(title.x + 30, title.y + 35);
			placeTorch(title.x + title.width - 30, title.y + 35);
		} else {
			placeTorch(title.x + 16, title.y + 70);
			placeTorch(title.x + title.width - 16, title.y + 70);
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
		add( signs );

		//顶部品牌字（与主菜单同一套：双层错位叠加伪粗体）
		String[] brandLines = { "虾哥改版", "有问题加群Q559392574" };
		float brandY = insets.top + 2;
		for (int i = 0; i < brandLines.length; i++) {
			RenderedTextBlock b1 = PixelScene.renderTextBlock(brandLines[i], 9);
			RenderedTextBlock b2 = PixelScene.renderTextBlock(brandLines[i], 9);
			b1.hardlight(0xFFFF00);
			b2.hardlight(0xFFFF00);
			float brandX = insets.left + (w - b1.width()) / 2f;
			b1.setPos(brandX, brandY);
			b2.setPos(brandX + 1, brandY + 1);
			add(b1);
			add(b2);
			brandY += b1.height() + 1;
		}

		//banner 下方：模式标识小字（玩家口径 2026-10-10 Q7）
		RenderedTextBlock modeTag = PixelScene.renderTextBlock( "—— 惊天大变 ——", 9 );
		modeTag.hardlight( 0xFFFF00 );
		modeTag.setPos( insets.left + (w - modeTag.width()) / 2f, title.y + title.height() + 3 );
		align( modeTag );
		add( modeTag );

		//右上角 X：返回主菜单（TitleScene.create() 会 SpectatorMode.exit() 复位，口径不变）。
		//玩家反馈（2026-10-13）：模式主页此前只有系统返回键，缺一个可见的返回入口。
		ExitButton btnExit = new ExitButton();
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		// ---- 四个按钮（2×2），样式与主菜单一致 ----
		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;

		btnDungeon = new StyledButton(GREY_TR, "进入地牢"){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( StartScene.class );
			}
		};
		btnDungeon.icon(Icons.get(Icons.ENTER));
		add(btnDungeon);

		btnCodex = new StyledButton(GREY_TR, "单位陷阱图鉴"){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( SpectatorCodexScene.class );
			}
		};
		btnCodex.icon(Icons.get(Icons.CATALOG));
		add(btnCodex);

		btnCamp = new StyledButton(GREY_TR, "营地"){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( CampScene.class );
			}
		};
		btnCamp.icon(Icons.get(Icons.GOLD));
		add(btnCamp);

		btnRankings = new StyledButton(GREY_TR, "排行榜"){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( SpectatorRankingsScene.class );
			}
		};
		btnRankings.icon(Icons.get(Icons.RANKINGS));
		add(btnRankings);

		final int BTN_HEIGHT = 20;
		float buttonAreaWidth = landscape() ? PixelScene.MIN_WIDTH_L-6 : PixelScene.MIN_WIDTH_P-2;
		float btnAreaLeft = insets.left + (w - buttonAreaWidth) / 2f;
		float colW = (buttonAreaWidth/2f) - 1;
		//两行两列，从 banner 下方留白处开始排
		float row1 = insets.top + topRegion + 6;
		btnDungeon.setRect(btnAreaLeft, row1, colW, BTN_HEIGHT);
		align(btnDungeon);
		btnCodex.setRect(btnDungeon.right()+2, btnDungeon.top(), colW, BTN_HEIGHT);
		btnCamp.setRect(btnDungeon.left(), btnDungeon.bottom()+ 4, colW, BTN_HEIGHT);
		btnRankings.setRect(btnCodex.left(), btnCamp.top(), colW, BTN_HEIGHT);

		//右下角版本号（与主菜单同款：只显示数字版本号）
		BitmapText version = new BitmapText( "v" + Game.displayVersion(), pixelFont);
		version.measure();
		version.hardlight( 0x888888 );
		version.x = insets.left + w - version.width() - 8;
		version.y = insets.top + h - version.height() - 4;
		add( version );

		fadeIn();

		//自动跑局：跳过这一页，直奔「进入地牢」（等价于点那个按钮）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.autoRunActive()) {
			ShatteredPixelDungeon.switchNoFade( StartScene.class );
		}
	}

	@Override
	protected void onBackPressed() {
		//回主菜单；TitleScene.create() 会 SpectatorMode.exit() 复位模式（唯一复位点，口径不变）。
		ShatteredPixelDungeon.switchNoFade( TitleScene.class );
	}

	private Fireball placeTorch(float x, float y ) {
		Fireball fb = new Fireball();
		fb.x = x - fb.width()/2f;
		fb.y = y - fb.height();

		align(fb);
		add( fb );
		return fb;
	}
}

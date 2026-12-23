package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

/**
 * 主菜单「关于」的二级页（玩家口径 2026-10-13）。
 *
 * 改动背景：主菜单原先把「支持游戏开发」与「关于」并列成两个按钮；
 * 现合并为一个「关于」入口，点进本页后再分：
 *   · 关于     → {@link AboutScene}（版权/致谢页）
 *   · 支持开发 → {@link SupporterScene}（原 SupportButton 的去向）
 *
 * 用词沿用主菜单既有文本键（scenes.title_scene.about / support），避免新增文案。
 */
public class AboutMenuScene extends PixelScene {

	private static final int BTN_H = 20;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		ExitButton btnExit = new ExitButton();
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get( TitleScene.class, "about" ), 9 );
		title.hardlight( Window.TITLE_COLOR );
		title.setPos( insets.left + (w - title.width()) / 2f, insets.top + 8 );
		align( title );
		add( title );

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;
		float bw = Math.min( PixelScene.MIN_WIDTH_L - 6, w - 8 );
		float left = insets.left + (w - bw) / 2f;

		StyledButton btnAbout = new StyledButton( GREY_TR, Messages.get( TitleScene.class, "about" ) ){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( AboutScene.class );
			}
		};
		btnAbout.icon( Icons.get( Icons.SHPX ) );
		btnAbout.setRect( left, title.bottom() + 12, bw, BTN_H );
		align( btnAbout );
		add( btnAbout );

		//支持开发：外观与主菜单原来的 SupportButton 一致（金图标 + 标题色）
		StyledButton btnSupport = new StyledButton( GREY_TR, Messages.get( TitleScene.class, "support" ) ){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( SupporterScene.class );
			}
		};
		btnSupport.icon( Icons.get( Icons.GOLD ) );
		btnSupport.textColor( Window.TITLE_COLOR );
		btnSupport.setRect( left, btnAbout.bottom() + 6, bw, BTN_H );
		add( btnSupport );

		//赞助老王：玩家口径 2026-10-30，进入独立赞助页（名单 + 磕头动图）
		StyledButton btnSponsorWang = new StyledButton( GREY_TR, "赞助老王" ){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( SponsorWangScene.class );
			}
		};
		btnSponsorWang.icon( Icons.get( Icons.GOLD ) );
		btnSponsorWang.textColor( Window.TITLE_COLOR );
		btnSponsorWang.setRect( left, btnSupport.bottom() + 6, bw, BTN_H );
		add( btnSponsorWang );

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade( TitleScene.class );
	}
}

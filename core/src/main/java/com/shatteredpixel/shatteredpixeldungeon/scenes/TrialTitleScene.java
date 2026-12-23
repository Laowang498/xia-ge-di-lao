package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

/**
 * 试炼之地主页。
 *
 * 与观察者/地牢之弈的模式主页同一口径：
 *   · 返回主菜单 = TitleScene.create() 复位 TrialMode.active；
 *   · 「开始试炼」进入 StartScene（只列试炼 96 号存档槽）。
 */
public class TrialTitleScene extends PixelScene {

	@Override
	public void create() {
		super.create();

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add(new TitleBackground(w, h));

		w -= (int)(insets.left + insets.right);
		h -= (int)(insets.top + insets.bottom);

		RenderedTextBlock title = PixelScene.renderTextBlock("试炼之地", 16);
		title.hardlight(0xFFFF00);
		title.setPos(insets.left + (w - title.width()) / 2f, insets.top + h * 0.2f);
		align(title);
		add(title);

		RenderedTextBlock sub = PixelScene.renderTextBlock("六章十八层 · 终局克苏鲁", 8);
		sub.hardlight(0xaaaaaa);
		sub.setPos(insets.left + (w - sub.width()) / 2f, title.bottom() + 6);
		add(sub);

		RenderedTextBlock desc = PixelScene.renderTextBlock(
				"每章两层普通层 + 一层首领，最终击败克苏鲁即可通关。\n非BOSS层脱战3回合可获得虾哥祝福。", 7);
		desc.maxWidth((int)(w - 24));
		desc.hardlight(0xcccccc);
		desc.setPos(insets.left + (w - desc.width()) / 2f, sub.bottom() + 10);
		add(desc);

		final int BTN_H = 22;
		float btnW = Math.min(220, w - 24);
		float left = insets.left + (w - btnW) / 2f;
		float top = desc.bottom() + 18;

		StyledButton btnStart = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "开始试炼") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(StartScene.class);
			}
		};
		btnStart.icon(Icons.get(Icons.ENTER));
		btnStart.setRect(left, top, btnW, BTN_H);
		add(btnStart);

		StyledButton btnRankings = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "排行榜") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(TrialRankingsScene.class);
			}
		};
		btnRankings.icon(Icons.get(Icons.RANKINGS));
		btnRankings.setRect(left, btnStart.bottom() + 6, btnW, BTN_H);
		add(btnRankings);

		StyledButton btnBack = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "返回主菜单") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(TitleScene.class);
			}
		};
		btnBack.setRect(left, btnRankings.bottom() + 6, btnW, BTN_H);
		add(btnBack);

		ExitButton btnExit = new ExitButton();
		btnExit.setPos(insets.left + w - btnExit.width(), insets.top);
		add(btnExit);

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}

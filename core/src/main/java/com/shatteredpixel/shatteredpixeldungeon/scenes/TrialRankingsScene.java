package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.TrialRankings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

import java.util.Locale;

/**
 * 试炼之地排行榜界面。
 * 数据来自 TrialRankings（trial_rankings.dat），与主线 Rankings 完全独立。
 */
public class TrialRankingsScene extends PixelScene {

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

		TrialRankings.load();

		RenderedTextBlock title = PixelScene.renderTextBlock("试炼之地排行榜", 14);
		title.hardlight(0xFFFF00);
		title.setPos(insets.left + (w - title.width()) / 2f, insets.top + h * 0.08f);
		align(title);
		add(title);

		RenderedTextBlock totals = PixelScene.renderTextBlock(
				"共 " + TrialRankings.totalNumber + " 局 · 通关 " + TrialRankings.wonNumber + " 局", 7);
		totals.hardlight(0xaaaaaa);
		totals.setPos(insets.left + (w - totals.width()) / 2f, title.bottom() + 4);
		add(totals);

		float left = insets.left + 8;
		float y = totals.bottom() + 8;

		if (TrialRankings.records.isEmpty()) {
			RenderedTextBlock empty = PixelScene.renderTextBlock(
					"还没有试炼记录，先完成一局吧。", 7);
			empty.hardlight(0x999999);
			empty.setPos(insets.left + (w - empty.width()) / 2f, y + 20);
			add(empty);
		} else {
			int count = Math.min(TrialRankings.records.size(), TrialRankings.TABLE_SIZE);
			for (int i = 0; i < count; i++) {
				TrialRankings.Record rec = TrialRankings.records.get(i);
				String text = String.format(Locale.ROOT,
						"%d. %s  %s Lv.%d  %d层  击杀%d  用时%s  %s",
						i + 1,
						rec.win ? "通关" : "阵亡",
						rec.heroClass == null ? HeroClass.WARRIOR.title() : rec.heroClass.title(),
						rec.heroLevel,
						rec.depth,
						rec.kills,
						TrialRankings.formatDuration(rec.duration),
						rec.date);
				RenderedTextBlock row = PixelScene.renderTextBlock(text, 5);
				row.maxWidth((int)(w - 16));
				row.hardlight(rec.win ? 0xFFDD66 : 0xCCCCCC);
				row.setPos(left, y);
				add(row);
				y = row.bottom() + 1;
				RenderedTextBlock home = PixelScene.renderTextBlock(homeResText(rec), 4);
				home.maxWidth((int)(w - 16));
				home.hardlight(0x9AA2AE);
				home.setPos(left + 4, y);
				add(home);
				y = home.bottom() + 2;
			}
		}

		StyledButton btnBack = new StyledButton(Chrome.Type.GREY_BUTTON_TR, "返回试炼主页") {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(TrialTitleScene.class);
			}
		};
		float btnW = Math.min(180, w - 16);
		btnBack.setRect(insets.left + (w - btnW) / 2f, insets.top + h - 24, btnW, 20);
		add(btnBack);

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TrialTitleScene.class);
	}

	private static String homeResText(TrialRankings.Record rec) {
		if (rec == null || rec.homeDropWood < 0 || rec.homeDropStone < 0
				|| rec.homeDropFood < 0 || rec.homeDropIron < 0) {
			return "家园资源 -";
		}
		return "家园资源 木" + rec.homeDropWood + " 石" + rec.homeDropStone
				+ " 食" + rec.homeDropFood + " 铁" + rec.homeDropIron;
	}
}

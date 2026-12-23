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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.SeedFinderScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Archs;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 每日挑战页（种子工具 → 每日挑战）——三期实装（2026-10-13）。
 * <p>
 * 打开即按"今日挑战种子"跑一遍真实生成回放，展示：日期（UTC）+ 挑战代码 + 完整物品清单。
 * 今日种子值 = {@code SPDSettings.lastDaily() + DungeonSeed.TOTAL_SEEDS}——与玩家从英雄选择页
 * 启动每日挑战的口径完全一致（见 {@code Dungeon.initSeed} 的 daily 分支，该值超出"可输种子范围"
 * 正是为了区分于自定义种子）。清单同样按"无传说天赋的基础生成"列出。
 */
public class SeedDailyLogScene extends PixelScene {

	public static Component contentx;
	public static RenderedTextBlock r;
	public static Thread thread;
	public static CreditsBlock txt;
	public ScrollPane list;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;

		Archs archs = new Archs();
		archs.setSize(w, h);
		add(archs);
		add(new ColorBlock(w, h, 0x88000000));

		list = new ScrollPane(new Component());
		add(list);
		contentx = list.content();
		contentx.clear();
		list.setRect(0, 0, w, h);

		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				if (thread != null && thread.isAlive()) {
					thread.interrupt();
				}
				ShatteredPixelDungeon.switchNoFade(SeedFinderScene.class);
				System.gc();
			}
		};
		btnExit.setPos(Camera.main.width - btnExit.width(), 0);
		add(btnExit);

		r = PixelScene.renderTextBlock(Messages.get(SeedFinder.class, "analyzing"), 9);
		r.maxWidth(Camera.main.width - 40);
		r.setPos(20, 20);
		addToFront(r);

		startAnalysis();
		fadeIn();
	}

	private void startAnalysis() {
		thread = new Thread(new Runnable() {
			@Override
			public void run() {
				final long daily = SPDSettings.lastDaily() + DungeonSeed.TOTAL_SEEDS;
				final int challenges = SPDSettings.challenges();
				final int floors = SPDSettings.seedfinderFloors();
				String res;
				try {
					//头部：标题 + 日期（UTC）+ 说明；种子清单内部自带"种子/挑战/逐层清单"
					String header = dailyDateText() + "\n"
							+ Messages.get(SeedDailyLogScene.class, "note") + "\n\n";
					res = header + new SeedFinder().logSeedItemsByValue(daily, floors, challenges);
				} catch (Exception e) {
					com.watabou.utils.DeviceCompat.log("SeedFinder", "Daily analysis failed", e);
					res = Messages.get(SeedFinder.class, "search_error", String.valueOf(e.getMessage()));
				}
				final String finalRes = res;
				Gdx.app.postRunnable(new Runnable() {
					@Override
					public void run() {
						onDone(finalRes);
					}
				});
			}
		});
		thread.setName("SeedFinder-Worker");
		thread.setDaemon(true);
		thread.start();
	}

	/** 今日日期（UTC，yyyy-MM-dd）——由 lastDaily 时间戳格式化。 */
	private static String dailyDateText() {
		DateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
		format.setTimeZone(TimeZone.getTimeZone("UTC"));
		return format.format(new Date(SPDSettings.lastDaily()));
	}

	private void onDone(String res) {
		if (!(ShatteredPixelDungeon.scene() instanceof SeedDailyLogScene)) return;

		if (r != null) {
			r.destroy();
			r = null;
		}
		if (contentx == null || res == null || res.isEmpty()) return;

		txt = new CreditsBlock(true, 0xFFFF, res);
		txt.setRect((Camera.main.width - 120) / 2f, 12, 120, 0);
		contentx.add(txt);
		contentx.setSize((landscape() ? 2 : 1) * 120f, txt.bottom() + 10);
		if (list != null && list.isActive()) {
			list.setRect(0, 0, Camera.main.width, Camera.main.height);
			list.scrollTo(0, 0);
		}
	}

	@Override
	public void destroy() {
		if (thread != null && thread.isAlive()) {
			thread.interrupt();
		}
		contentx = null;
		r = null;
		txt = null;
		super.destroy();
	}

	@Override
	protected void onBackPressed() {
		if (thread != null && thread.isAlive()) {
			thread.interrupt();
		}
		ShatteredPixelDungeon.switchScene(SeedFinderScene.class);
	}

	/** 长文本块（同查种页 CreditsBlock：整页日志在滚动区里居中展示）。 */
	public static class CreditsBlock extends Component {

		public RenderedTextBlock body;
		boolean large;

		public CreditsBlock(boolean large, int highlight, String body) {
			this.large = large;
			this.body = PixelScene.renderTextBlock(body, 6);
			if (highlight != -1) {
				this.body.setHightlighting(true, highlight);
			}
			if (large) {
				this.body.align(RenderedTextBlock.CENTER_ALIGN);
			}
			add(this.body);
		}

		@Override
		protected void layout() {
			super.layout();
			float topY = top();
			if (large) {
				this.body.maxWidth((int) width());
				this.body.setPos(x + (width() - body.width()) / 2f, topY);
			} else {
				topY += 1;
				this.body.maxWidth((int) width());
				this.body.setPos(x, topY);
			}
			height = Math.max(height, (topY + body.height()) - top());
		}
	}
}
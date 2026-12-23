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
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

/**
 * 种子分析器页（种子 → 内容遍历）。
 * <p>
 * 结构 1:1 复刻参照包《魔绫的像素地牢》的 custom.seedfinder.SeedALRLogScene：
 * 打开即弹出输入窗（标题「种子分析器」/ 初始提示行 / 单按钮「以种子查找物品」），
 * 输入种子后后台遍历该种子的全部内容（子层无效），结果显示在黑底滚动文本区。
 * <p>
 * 算法本体在 {@link SeedFinder}：一期为演示数据，二期接入真实生成回放（本页无需改动）。
 */
public class SeedALRLogScene extends PixelScene {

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

		openInput();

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

		fadeIn();
	}

	private void openInput() {
		final String title = Messages.get(SeedALRLogScene.class, "title");
		final String body = Messages.get(SeedALRLogScene.class, "body");
		final String initial = Messages.get(SeedALRLogScene.class, "initial_value");
		final String posTxt = Messages.get(SeedALRLogScene.class, "clear");

		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(title, body, initial, 400, true, posTxt, null) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null && !text.isEmpty() && !text.equals(initial)) {

					final long seed = DungeonSeed.convertFromText(DungeonSeed.formatText(text));

					contentx.clear();

					r = PixelScene.renderTextBlock(Messages.get(SeedFinder.class, "analyzing"), 9);
					r.maxWidth(Camera.main.width - 40);
					r.setPos(20, 20);
					ShatteredPixelDungeon.scene().addToFront(r);

					thread = new Thread(new Runnable() {
						@Override
						public void run() {
							final String res = new SeedFinder().logSeedItems(
									Long.toString(seed),
									SPDSettings.seedfinderFloors(),
									SPDSettings.challenges());
							Gdx.app.postRunnable(new Runnable() {
								@Override
								public void run() {
									onAnalysisDone(res);
								}
							});
						}
					});
					thread.setName("SeedFinder-Worker");
					thread.setDaemon(true);
					thread.start();

				} else {
					//取消 / 没改占位行：回查种主页
					ShatteredPixelDungeon.switchNoFade(SeedFinderScene.class);
				}
			}
		});
	}

	private void onAnalysisDone(String res) {
		if (!(ShatteredPixelDungeon.scene() instanceof SeedALRLogScene)) return;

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

	/** 长文本块（同参照包 CreditsBlock：整页日志在滚动区里居中展示，支持 _高亮_ 语法）。 */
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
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
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

import java.util.Arrays;

/**
 * 查种结果页（物品 → 种子）。
 * <p>
 * 结构 1:1 复刻参照包《魔绫的像素地牢》的 custom.seedfinder.SeedFindLogScene：
 * 黑底滚动文本区 + 弹出输入窗（标题 / 说明 / 上次内容记忆 / 「立刻查种」「格式说明」）；
 * 输入格式：首行 {@code Nfloor end}（N = 查找深度），从第二行起每行一个物品名。
 * 查找在后台线程（"SeedFinder-Worker"）中执行，期间显示“正在查找种子中……”状态行，
 * 命中后弹出「查找完成」窗口（种子代码 / 挑战代码 / 匹配物品层数）。
 * <p>
 * 算法本体在 {@link SeedFinder}：一期为演示数据，二期接入真实生成回放（本页无需改动）。
 */
public class SeedFindLogScene extends PixelScene {

	public static Component content;
	public static RenderedTextBlock r;
	public static String s;
	public static Thread thread;
	public static CreditsBlock txt;
	public ScrollPane list;

	/** 查找进度按钮：停止（查找中）/ 重新查找（停止后） */
	private RedButton btnStop;
	private RedButton btnRetry;
	/** 是否由用户点击"停止"主动中止（区别于离开页面/销毁） */
	private boolean userStopped;
	/** 最近一次查找的输入条件（"继续找下一个"/"重新查找"复用） */
	private String[] lastItems;
	private int lastFloor;

	/** 状态行节流计时（秒） */
	private float lastStatusUpdate = 0;

	public static int safeParseInt(String str, int defaultVal) {
		try {
			return Integer.parseInt(str);
		} catch (NumberFormatException e) {
			return defaultVal;
		}
	}

	public static boolean isSceneActive() {
		return ShatteredPixelDungeon.scene() instanceof SeedFindLogScene;
	}

	@Override
	public void create() {
		super.create();

		float fullWidth = (landscape() ? 2 : 1) * 120f;
		int w = Camera.main.width;
		int h = Camera.main.height;

		Archs archs = new Archs();
		archs.setSize(w, h);
		add(archs);
		add(new ColorBlock(w, h, 0x88000000));

		list = new ScrollPane(new Component());
		add(list);
		content = list.content();
		list.setRect(0, 0, w, h);

		//查找进度按钮（悬浮于滚动区上方）：停止（查找中显示）/ 重新查找（停止后显示）
		btnStop = new RedButton(Messages.get(SeedFindLogScene.class, "stop"), 6) {
			@Override
			protected void onClick() {
				stopCurrentSearch(true);
			}
		};
		btnStop.setRect(Camera.main.width / 2f - 30, 2, 60, 18);
		btnStop.visible = btnStop.active = false;
		add(btnStop);

		btnRetry = new RedButton(Messages.get(SeedFindLogScene.class, "retry"), 6) {
			@Override
			protected void onClick() {
				btnRetry.visible = btnRetry.active = false;
				openInput();
			}
		};
		btnRetry.setRect(Camera.main.width / 2f - 30, 2, 60, 18);
		btnRetry.visible = btnRetry.active = false;
		add(btnRetry);

		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				stopSearchAndCleanup();
				ShatteredPixelDungeon.switchNoFade(SeedFinderScene.class);
				System.gc();
			}
		};
		btnExit.setPos(Camera.main.width - btnExit.width(), 0);
		add(btnExit);

		if (thread != null && thread.isAlive()) {
			// 回到本页（查找仍在后台跑）：恢复已有日志，不重复弹输入窗
			content.clear();
			if (s != null) {
				txt = new CreditsBlock(true, 0xFFFF, s);
				txt.setRect((Camera.main.width - 120) / 2f, 12, 120, 0);
				content.add(txt);
				content.setSize(fullWidth, txt.bottom() + 10);
				list.scrollTo(0, 0);
			}
			if (r == null) {
				r = PixelScene.renderTextBlock(Messages.get(SeedFinder.class, "loading"), 7);
				r.maxWidth(w - 40);
				r.setPos(20, 24);
			}
			addToFront(r);
			btnStop.visible = btnStop.active = true;
			fadeIn();
			return;
		}

		s = null;
		r = null;
		txt = null;
		openInput();
		fadeIn();
	}

	@Override
	public void update() {
		super.update();
		// 查找期间实时刷新状态行（状态文本由工作线程写入；这里只读取并重新排版，节流 0.25s）
		if (r != null && thread != null && thread.isAlive() && Game.elapsed - lastStatusUpdate > 0.25f) {
			lastStatusUpdate = Game.elapsed;
			String status = SeedFinder.statusText;
			if (status == null || status.isEmpty()) {
				status = Messages.get(SeedFinder.class, "loading");
			}
			r.text(status, Camera.main.width - 40);
		}
	}

	private void openInput() {
		final String title = Messages.get(SeedFindLogScene.class, "title");
		final String body = Messages.get(SeedFindLogScene.class, "body");
		final String initial = SPDSettings.seeditemsText();
		final String posTxt = Messages.get(SeedFindLogScene.class, "find");
		final String negTxt = Messages.get(SeedFindLogScene.class, "format");

		//多行长文本输入；本项目 WndTextInput 自带复制/粘贴按钮（参照包另有独立输入窗，功能在此已覆盖）
		ShatteredPixelDungeon.scene().addToFront(new WndTextInput(title, body, initial, 400, true, posTxt, negTxt) {
			@Override
			public void onSelect(boolean positive, String text) {
				if (text == null) text = "";

				//记忆本次输入（同参照包：无论确定还是取消都记住）
				SPDSettings.seeditemsText(text);

				if (!positive) {
					//「格式说明」→ 展示完整说明；关闭说明后重新打开输入窗
					showFormatHelp();
					return;
				}

				int floor;
				boolean floorOption;
				if (!text.contains("floor end")) {
					floor = SPDSettings.seedfinderFloors();
					floorOption = false;
				} else {
					String fl = text.split("floor")[0].trim();
					floor = Math.max(1, Math.min(safeParseInt(fl, 15), 30));
					floorOption = true;
				}

				if (!text.isEmpty() && floorOption) {
					String[] lines = text.split("\n");
					String[] itemList = Arrays.copyOfRange(lines, 1, lines.length);
					startSearch(itemList, floor);
				} else {
					//没有按格式写首行（或输入为空）：恢复默认内容并回到查种主页
					SPDSettings.seeditemsText(Messages.get(SeedFindLogScene.class, "initial_value"));
					ShatteredPixelDungeon.switchScene(SeedFinderScene.class);
				}
			}
		});
	}

	private void showFormatHelp() {
		ShatteredPixelDungeon.scene().addToFront(new WndTitledMessage(
				Icons.get(Icons.INFO),
				Messages.get(SeedFindLogScene.class, "format"),
				Messages.get(SeedFindLogScene.class, "format_help")) {
			@Override
			public void onBackPressed() {
				super.onBackPressed();
				if (isSceneActive() && (thread == null || !thread.isAlive())) {
					//说明关掉后回到输入窗，不打断操作流
					openInput();
				}
			}
		});
	}

	private void startSearch(final String[] itemList, final int floor) {
		startSearch(itemList, floor, -1L);
	}

	/** 查找（可指定起点种子值：>=0 时从该种子起——"继续找下一个"从命中种子 +1 续找）。 */
	private void startSearch(final String[] itemList, final int floor, final long startSeedValue) {
		lastItems = itemList;
		lastFloor = floor;
		userStopped = false;
		if (btnStop != null) btnStop.visible = btnStop.active = true;
		if (btnRetry != null) btnRetry.visible = btnRetry.active = false;

		content.clear();

		r = PixelScene.renderTextBlock(Messages.get(SeedFinder.class, "loading"), 7);
		r.maxWidth(Camera.main.width - 40);
		r.setPos(20, 24);
		addToFront(r);

		list.setRect(0, 0, Camera.main.width, Camera.main.height);
		list.scrollTo(0, 0);

		stopSearchThread();

		thread = new Thread(new Runnable() {
			@Override
			public void run() {
				SeedResult res;
				try {
					res = new SeedFinder().findSeed(itemList, floor, startSeedValue);
				} catch (Exception e) {
					com.watabou.utils.DeviceCompat.log("SeedFinder", "Search failed", e);
					res = new SeedResult(Messages.get(SeedFinder.class, "search_error", String.valueOf(e.getMessage())), "", null, false);
				}
				final SeedResult finalRes = res;
				Gdx.app.postRunnable(new Runnable() {
					@Override
					public void run() {
						onSearchDone(finalRes);
					}
				});
			}
		});
		thread.setName("SeedFinder-Worker");
		thread.setDaemon(true);
		thread.start();
	}

	private void onSearchDone(SeedResult res) {
		if (!isSceneActive()) return;

		if (btnStop != null) btnStop.visible = btnStop.active = false;
		if (r != null) {
			r.destroy();
			r = null;
		}
		if (content == null || res == null) return;

		//用户主动停止：显示进度提示 + "重新查找"按钮（不弹"查找完成"窗口）
		if (userStopped && !res.success) {
			s = Messages.get(SeedFinder.class, "stopped", SeedFinder.lastTriedCount, SeedFinder.lastElapsed)
					+ "\n\n" + Messages.get(SeedFindLogScene.class, "retry_hint");
			txt = new CreditsBlock(true, 0xFFFF, s);
			txt.setRect((Camera.main.width - 120) / 2f, 12, 120, 0);
			content.add(txt);
			content.setSize((landscape() ? 2 : 1) * 120f, txt.bottom() + 10);
			if (list != null && list.isActive()) {
				list.setRect(0, 0, Camera.main.width, Camera.main.height);
				list.scrollTo(0, 0);
			}
			if (btnRetry != null) btnRetry.visible = btnRetry.active = true;
			return;
		}

		s = res.fullLog;
		txt = new CreditsBlock(true, 0xFFFF, s);
		txt.setRect((Camera.main.width - 120) / 2f, 12, 120, 0);
		content.add(txt);
		content.setSize((landscape() ? 2 : 1) * 120f, txt.bottom() + 10);
		if (list != null && list.isActive()) {
			list.setRect(0, 0, Camera.main.width, Camera.main.height);
			list.scrollTo(0, 0);
		}

		if (res.success && res.matchedInfo != null) {
			StringBuilder msg = new StringBuilder();
			msg.append(Messages.get(SeedFindLogScene.class, "found_seed")).append(res.seedStr).append("\n");
			msg.append(Messages.get(SeedFindLogScene.class, "code")).append(SPDSettings.challenges()).append("\n\n");
			msg.append(Messages.get(SeedFindLogScene.class, "match_floor_list")).append("\n");
			for (String info : res.matchedInfo) {
				msg.append("- ").append(info).append("\n");
			}
			msg.append("\n").append(Messages.get(SeedFindLogScene.class, "scroll_full_log"));

			final String seedCode = res.seedStr;
			final long nextSeed = res.seedValue + 1;
			ShatteredPixelDungeon.scene().addToFront(new WndOptions(
					Icons.get(Icons.CATALOG),
					Messages.get(SeedFindLogScene.class, "window_title"),
					msg.toString(),
					Messages.get(SeedFindLogScene.class, "copy_seed"),
					Messages.get(SeedFindLogScene.class, "find_next"),
					Messages.get(SeedFindLogScene.class, "close")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) {
						//复制种子代码到剪贴板（附提示小窗）
						try {
							Gdx.app.getClipboard().setContents(seedCode);
							ShatteredPixelDungeon.scene().addToFront(new WndMessage(
									Messages.get(SeedFindLogScene.class, "copied", seedCode)));
						} catch (Throwable t) {
							com.watabou.utils.DeviceCompat.log("SeedFinder", "copy failed", t);
						}
					} else if (index == 1) {
						//继续找下一个：从命中种子 +1 起续找
						startSearch(lastItems, lastFloor, nextSeed);
					}
				}
			});
		}
	}

	private void stopSearchAndCleanup() {
		stopSearchThread();
		if (r != null) {
			r.destroy();
			r = null;
		}
		txt = null;
		content = null;
		s = null;
	}

	/** 用户点"停止"：中止后台查找（线程自然收尾，由 onSearchDone 展示进度与"重新查找"）。 */
	private void stopCurrentSearch(boolean userInitiated) {
		userStopped = userInitiated;
		SeedFinder.findingStatus = SeedFinder.FINDING.STOP;
		if (thread != null && thread.isAlive()) {
			thread.interrupt();
		}
		//不置 thread=null：onSearchDone 依赖该线程的收尾回调（离开页面场景由 stopSearchThread 清理）
	}

	private static void stopSearchThread() {
		SeedFinder.findingStatus = SeedFinder.FINDING.STOP;
		if (thread != null && thread.isAlive()) {
			thread.interrupt();
		}
		thread = null;
	}

	@Override
	public void destroy() {
		stopSearchAndCleanup();
		super.destroy();
	}

	@Override
	protected void onBackPressed() {
		stopSearchAndCleanup();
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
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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.MetaBackup;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMetaData;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Music;
import com.watabou.gltextures.TextureCache;
import com.watabou.utils.AdvancedArtPack;
import com.watabou.utils.MusicPack;
import com.watabou.utils.ChibiPosterPack;
import com.watabou.utils.PosterPack;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.io.IOException;
import java.util.ArrayList;

/**
 * 局外数据导入 / 导出。
 * <p>
 * 上方是当前局外进度（营地金币、局数、已解锁武器、围攻、6 个成就门控），
 * 下方两个按钮分别弹系统"保存到文件"和"选择文件"对话框。
 * <p>
 * 导入是"取并集合并"，只增不减，不会覆盖本机已有进度。
 */
public class MetaBackupScene extends PixelScene {

	private static final int BTN_HEIGHT = 22;

	/** 导入成功后要重建场景刷新状态面板，重建会把要弹的提示冲掉，所以先暂存在这 */
	private static String pendingMessage = null;

	/** 一次只允许一个系统对话框在飞：Android 上游戏不会因为对话框而暂停，连点会连开两个 */
	private static boolean transferInFlight = false;

	@Override
	public void create() {
		super.create();

		MetaProgress.loadGlobal();

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground(w, h);
		add(BG);

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		//与 NewsScene 保持同样的版面尺度
		int fullWidth = PixelScene.landscape() ? 202 : 100;
		int left = (int)insets.left + (w - fullWidth) / 2;

		ExitButton btnExit = new ExitButton();
		btnExit.setPos(insets.left + w - btnExit.width(), insets.top);
		add(btnExit);

		//图标：主界面图标组里没有"导入/导出"语义的图标，经确认沿用灰色组的"数据"图标
		IconTitle title = new IconTitle(Icons.get(Icons.DATA), Messages.get(this, "title"));
		title.setSize(200, 0);
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f
		);
		align(title);
		add(title);

		float top = 18 + insets.top;

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;

		//存档数据入口（2026-10-14）：原来平铺在页面上的明细行改为点开后到「可滑动窗口」里看，
		//内容含基础数据 + 新加的传说天赋解锁/层数 + 花园存档（只读展示，不改动存档）
		StyledButton btnData = new StyledButton(GREY_TR, Messages.get(this, "data_button")) {
			@Override
			protected void onClick() {
				super.onClick();
				//BUG 修复（2026-10-16）：本分支的 Component extends Group（Button 也是 Group），
				//在按钮内部裸写 addToFront(...) 会被解析成"这个按钮自己"的 addToFront，
				//窗口于是挂成按钮的子节点，按按钮在场景里的层级绘制——排在按钮之后加入的
				//导出/导入/种子工具会被画在窗口之上，表现为窗口标题与内容被压住。
				//显式挂到场景上（与项目其它 30+ 处写法一致）。
				ShatteredPixelDungeon.scene().addToFront(new WndMetaData());
			}
		};
		btnData.icon(Icons.get(Icons.DATA));
		btnData.textColor(Window.TITLE_COLOR);
		add(btnData);
		btnData.setRect(left, top, fullWidth, BTN_HEIGHT);
		align(btnData);
		top = btnData.bottom() + 1;

		RenderedTextBlock hint = PixelScene.renderTextBlock(Messages.get(this, "data_hint"), 7);
		hint.maxWidth(fullWidth);
		hint.setPos(left + (fullWidth - hint.width()) / 2f, top);
		align(hint);
		add(hint);
		top = hint.bottom() + 3;

		StyledButton btnExport = new StyledButton(GREY_TR, Messages.get(this, "export")) {
			@Override
			protected void onClick() {
				super.onClick();
				startExport();
			}
		};
		btnExport.icon(Icons.get(Icons.COPY));
		btnExport.textColor(Window.TITLE_COLOR);
		add(btnExport);

		StyledButton btnImport = new StyledButton(GREY_TR, Messages.get(this, "import")) {
			@Override
			protected void onClick() {
				super.onClick();
				startImport();
			}
		};
		btnImport.icon(Icons.get(Icons.PASTE));
		btnImport.textColor(Window.TITLE_COLOR);
		add(btnImport);

		//种子工具入口：查种主页（种子查找 / 种子分析 / 物品表 / 源代码致谢 / 设置，2026-10-12）
		StyledButton btnSeedTools = new StyledButton(GREY_TR, Messages.get(this, "seedtools")) {
			@Override
			protected void onClick() {
				super.onClick();
				ShatteredPixelDungeon.switchNoFade(SeedFinderScene.class);
			}
		};
		btnSeedTools.icon(Icons.get(Icons.SEED));
		btnSeedTools.textColor(Window.TITLE_COLOR);
		add(btnSeedTools);

		//扩展音乐资源包入口：安装包内不再内置自定义音乐，需要时从这里导入（2026-11-21）
		StyledButton btnMusicPack = new StyledButton(GREY_TR, Messages.get(this, "musicpack")) {
			@Override
			protected void onClick() {
				super.onClick();
				startPackImport(Pack.MUSIC);
			}
		};
		btnMusicPack.icon(Icons.get(Icons.COPY));
		btnMusicPack.textColor(Window.TITLE_COLOR);
		add(btnMusicPack);

		//高清角色海报包：只覆盖已装备皮肤的选人海报与短动画
		StyledButton btnPosterPack = new StyledButton(GREY_TR, Messages.get(this, landscape() ? "poster_short" : "posterpack")) {
			@Override
			protected void onClick() {
				super.onClick();
				openPosters();
			}
		};
		btnPosterPack.icon(Icons.get(Icons.COPY));
		btnPosterPack.textColor(Window.TITLE_COLOR);
		add(btnPosterPack);

		StyledButton btnArt = new StyledButton(GREY_TR, Messages.get(this,
				AdvancedArtPack.installed() ? "art_installed" : "art_import")) {
			@Override
			protected void onClick() {
				super.onClick();
				startPackImport(Pack.ART);
			}
		};
		btnArt.textColor(Window.TITLE_COLOR);
		add(btnArt);

		if (landscape()) {
			//横屏高度紧张（可用区只有 160），三按钮并排省一行（导出 / 导入 / 种子工具）
			float third = (fullWidth - 4) / 3f;
			btnExport.setRect(left, top, third, BTN_HEIGHT);
			btnImport.setRect(btnExport.right() + 2, top, third, BTN_HEIGHT);
			btnSeedTools.setRect(btnImport.right() + 2, top, third, BTN_HEIGHT);
		} else {
			//竖屏：导出 / 导入 并排一行（给种子工具腾出一行，总行数与旧版一致）
			float half = (fullWidth - 2) / 2f;
			btnExport.setRect(left, top, half, BTN_HEIGHT);
			btnImport.setRect(left + fullWidth - half, top, half, BTN_HEIGHT);
			btnSeedTools.setRect(left, btnExport.bottom() + 2, fullWidth, BTN_HEIGHT);
		}
		top = btnSeedTools.bottom() + 2;
		align(btnExport);
		align(btnImport);
		align(btnSeedTools);

		//音乐资源包单独占一行（按钮文字较长，避免三/四等分后截断）
		btnMusicPack.setRect(left, top, fullWidth, BTN_HEIGHT);
		align(btnMusicPack);
		top = btnMusicPack.bottom() + 2;
		btnPosterPack.setRect(left, top, landscape() ? (fullWidth-2)/2f : fullWidth, BTN_HEIGHT);
		if (landscape()) {
			btnArt.setRect(btnPosterPack.right()+2, top, btnPosterPack.width(), BTN_HEIGHT);
		} else {
			btnArt.setRect(left, btnPosterPack.bottom()+2, fullWidth, BTN_HEIGHT);
		}
		align(btnArt);
		align(btnPosterPack);
		top = btnArt.bottom() + 2;

		if (!ShatteredPixelDungeon.platform.supportsMetaTransfer()) {
			btnExport.enable(false);
			btnImport.enable(false);
			btnMusicPack.enable(false);
			btnPosterPack.enable(false);
			btnArt.enable(false);
			top = addStatusRow(top, left, fullWidth, Messages.get(this, "unsupported"));
		}

		top = addStatusRow(top, left, fullWidth, MusicPack.isInstalled()
				? Messages.get(this, "musicpack_status_installed", packSize(MusicPack.installedBytes()))
				: Messages.get(this, "musicpack_status_missing"));
		if (ChibiPosterPack.installed()) {
			addStatusRow(top, left, fullWidth, Messages.get(this,
					PosterPack.isInstalled() ? "chibi_both" : "chibi_only"));
		} else {
			addStatusRow(top, left, fullWidth, PosterPack.isInstalled()
					? Messages.get(this, "posterpack_status_installed", packSize(PosterPack.installedBytes()))
					: Messages.get(this, "posterpack_status_missing"));
		}

		if (pendingMessage != null) {
			String msg = pendingMessage;
			pendingMessage = null;
			addToFront(new WndMessage(msg));
		}
	}

	/** 追加一行状态文本，返回下一行的 y */
	private float addStatusRow(float top, int left, int fullWidth, String text) {
		RenderedTextBlock row = PixelScene.renderTextBlock(text, 7);
		row.maxWidth(fullWidth);
		row.setPos(left + (fullWidth - row.width()) / 2f, top);
		align(row);
		add(row);
		return row.bottom() + 2;
	}

	private void startExport() {
		if (transferInFlight) {
			return;
		}

		final MetaBackupScene scene = this;

		byte[] data;
		try {
			data = MetaBackup.exportData();
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
			showMessage(Messages.get(this, "export_failed"));
			return;
		}

		transferInFlight = true;

		ShatteredPixelDungeon.platform.exportMetaData(
				MetaBackup.suggestedFileName(), data,
				new PlatformSupport.MetaTransferCallback() {
					@Override
					protected void onExported(String location) {
						transferInFlight = false;
						//Android 的 SAF 拿不到可读路径（位置也是玩家自己选的），只有桌面能给具体路径
						showMessage(location == null
								? Messages.get(scene, "export_done")
								: Messages.get(scene, "export_done_at", location));
					}

					@Override
					protected void onImported(byte[] data) {
						//导出流程不会走到这
					}

					@Override
					protected void onCancelled() {
						transferInFlight = false;
					}

					@Override
					protected void onFailed() {
						transferInFlight = false;
						showMessage(Messages.get(scene, "export_failed"));
					}
				});
	}

	private void startImport() {
		if (transferInFlight) {
			return;
		}

		final MetaBackupScene scene = this;

		transferInFlight = true;

		ShatteredPixelDungeon.platform.importMetaData(
				new PlatformSupport.MetaTransferCallback() {
					@Override
					protected void onExported(String location) {
						//导入流程不会走到这
					}

					@Override
					protected void onImported(byte[] data) {
						transferInFlight = false;

						MetaBackup.ImportResult result;
						try {
							result = MetaBackup.importData(data);
						} catch (IOException e) {
							ShatteredPixelDungeon.reportException(e);
							showMessage(Messages.get(scene, "import_failed"));
							return;
						}

						pendingMessage = importSummary(result);
						//合并结果已经在内存态里了，重建场景即可让上方状态面板显示新数值
						ShatteredPixelDungeon.seamlessResetScene();
					}

					@Override
					protected void onCancelled() {
						transferInFlight = false;
					}

					@Override
					protected void onFailed() {
						transferInFlight = false;
						showMessage(Messages.get(scene, "import_failed"));
					}
				});
	}

	private enum Pack { MUSIC, POSTER, ART }

	private void startPackImport(final Pack entry) {
		if (transferInFlight) {
			return;
		}

		final MetaBackupScene scene = this;

		transferInFlight = true;

		ShatteredPixelDungeon.platform.importMetaData(
				new PlatformSupport.MetaTransferCallback() {
					@Override
					protected void onExported(String location) {
						//导入流程不会走到这
					}

					@Override
					protected void onImported(byte[] data) {
						transferInFlight = false;

						Pack detected = detectPackType(data);
						Pack type = detected == null ? entry : detected;
						if (type == Pack.ART) {
							if (AdvancedArtPack.install(data)) {
								pendingMessage = Messages.get(scene, "art_done");
								ShatteredPixelDungeon.seamlessResetScene();
							} else {
								scene.showMessage(Messages.get(scene, "art_invalid"));
							}
						} else if (type == Pack.POSTER) {
							installPosterPack(scene, data);
						} else {
							installMusicPack(scene, data);
						}
					}

					@Override
					protected void onCancelled() {
						transferInFlight = false;
					}

					@Override
					protected void onFailed() {
						transferInFlight = false;
						scene.showMessage(Messages.get(scene,
								entry == Pack.ART ? "art_invalid" : entry == Pack.POSTER ? "posterpack_failed" : "musicpack_failed"));
					}
				});
	}

	private static void installMusicPack(MetaBackupScene scene, byte[] data) {
		MusicPack.Result result = MusicPack.install(data);
		if (result == MusicPack.Result.OK) {
			//清掉旧句柄缓存；返回主界面时 TitleScene 会重新播放标题曲
			Music.INSTANCE.reset();
			pendingMessage = Messages.get(scene, "musicpack_done", MusicPack.trackCount());
			ShatteredPixelDungeon.seamlessResetScene();
		} else if (result == MusicPack.Result.INCOMPLETE) {
			scene.showMessage(Messages.get(scene, "musicpack_incomplete"));
		} else {
			scene.showMessage(Messages.get(scene, "musicpack_invalid"));
		}
	}

	private void openPosters() {
		if (transferInFlight) return;
		if (!ChibiPosterPack.installed()) {
			startPackImport(Pack.POSTER);
			return;
		}
		final MetaBackupScene scene = this;
		addToFront(new WndOptions(Messages.get(this, "poster_short"), Messages.get(this, "chibi_manage"),
				Messages.get(this, "posterpack"), Messages.get(this, "chibi_remove")) {
			@Override protected void onSelect(int index) {
				if (index == 0) startPackImport(Pack.POSTER);
				else if (index == 1) {
					if (ChibiPosterPack.uninstall()) {
						pendingMessage = Messages.get(scene, "chibi_removed");
						ShatteredPixelDungeon.seamlessResetScene();
					} else scene.showMessage(Messages.get(scene, "chibi_failed"));
				}
			}
		});
	}

	private static void installPosterPack(MetaBackupScene scene, byte[] data) {
		if (ChibiPosterPack.recognizes(data)) {
			ChibiPosterPack.InstallResult result = ChibiPosterPack.install(data);
			if (result == ChibiPosterPack.InstallResult.INSTALLED
					|| result == ChibiPosterPack.InstallResult.ALREADY_INSTALLED) {
				pendingMessage = Messages.get(scene, "chibi_done");
				ShatteredPixelDungeon.seamlessResetScene();
			} else {
				scene.showMessage(Messages.get(scene,
						result == ChibiPosterPack.InstallResult.INVALID_ARCHIVE ? "posterpack_invalid" : "posterpack_failed"));
			}
			return;
		}
		PosterPack.Result result = PosterPack.install(data);
		if (result == PosterPack.Result.OK) {
			TextureCache.clear();
			pendingMessage = Messages.get(scene, "posterpack_done");
			ShatteredPixelDungeon.seamlessResetScene();
		} else if (result == PosterPack.Result.INCOMPLETE) {
			scene.showMessage(Messages.get(scene, "posterpack_incomplete"));
		} else {
			scene.showMessage(Messages.get(scene, "posterpack_invalid"));
		}
	}

	/** 专用清单优先，旧包仍以扩展名区分。 */
	private static Pack detectPackType(byte[] data) {
		if (data == null || data.length == 0) {
			return null;
		}
		boolean music = false;
		boolean poster = false;
		try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(
				new java.io.ByteArrayInputStream(data))) {
			java.util.zip.ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				if (entry.isDirectory()) {
					continue;
				}
				String name = entry.getName().replace('\\', '/');
				if (name.contains("__MACOSX/") || name.startsWith(".") || name.contains("/.")) {
					continue;
				}
				//按扩展名识别，兼容「带 music/posters 目录」和「直接压缩目录内容」两种打包方式
				if (name.startsWith(AdvancedArtPack.PREFIX)) return Pack.ART;
				String lower = name.toLowerCase(java.util.Locale.ROOT);
				if (lower.endsWith(".ogg")) {
					music = true;
				} else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")
						|| lower.endsWith(".gif") || lower.endsWith(".png")) {
					poster = true;
				}
			}
		} catch (Exception e) {
			return null;
		}
		return music == poster ? null : poster ? Pack.POSTER : Pack.MUSIC;
	}

	private static String packSize(long bytes) {
		return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024f * 1024f));
	}

	// Occupied slots never prevent the separate global merge (skins, badges, etc.).
	private static String importSummary( MetaBackup.ImportResult result ){
		java.util.ArrayList<String> lines = new java.util.ArrayList<>();
		int globalFiles = result.merged.size() - result.importedSlots.size();
		if (globalFiles > 0) lines.add(Messages.get(MetaBackupScene.class, "import_done", globalFiles));
		if (!result.importedSlots.isEmpty()){
			lines.add(Messages.get(MetaBackupScene.class, "import_done_slots", slotNumbers(result.importedSlots)));
		}
		if (!result.skippedSlots.isEmpty()){
			lines.add(Messages.get(MetaBackupScene.class, "import_all_skipped", slotNumbers(result.skippedSlots)));
		}
		if (!result.ignoredSlots.isEmpty()){
			lines.add(Messages.get(MetaBackupScene.class, "import_ignored", slotNumbers(result.ignoredSlots)));
		}
		return String.join("\n", lines);
	}

	/** game12 → 12；坏名字原样输出，方便定位。用顿号连起来给玩家看。 */
	private static String slotNumbers( java.util.ArrayList<String> slots ){
		StringBuilder sb = new StringBuilder();
		for (String s : slots){
			if (sb.length() > 0) sb.append( "、" );
			sb.append( s.startsWith( "game" ) ? s.substring( 4 ) : s );
		}
		return sb.toString();
	}

	private void showMessage(String text) {
		//导入/导出是系统对话框的异步回调，回调回到 GL 线程时玩家可能已经离开本场景，
		//场景被 destroy() 后 Group.members 为 null，此时 addToFront 会 NPE
		//（Android 实测：debug.log MetaBackupScene.java:325 / Group.addToFront:149 崩溃）。
		//场景还活着就立即弹窗；已经销毁则暂存，下次进入本场景时由 create() 弹出。
		if (members == null || !exists) {
			pendingMessage = text;
			return;
		}
		addToFront(new WndMessage(text));
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
}

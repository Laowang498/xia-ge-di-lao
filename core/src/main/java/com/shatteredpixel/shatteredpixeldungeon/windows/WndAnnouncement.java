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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.AvailableUpdateData;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;

/**
 * 启动更新公告弹窗（虾哥地牢）。
 * 内容来自云端 update.json 的 versionName / notes，只在检测到本机版本低于云端版本时弹出
 * （OssUpdates 已按 versionCode 比较，updateAvailable 成立即代表本机更旧）。
 * 不再保存「已弹过版本」，每次启动检测到新版本都会提醒一次。
 */
public class WndAnnouncement extends Window {

	private static final int WIDTH	= 115;
	private static final int HEIGHT	= 148;

	public WndAnnouncement( AvailableUpdateData update ){

		super();

		resize(WIDTH, HEIGHT);

		ScrollPane pane = new ScrollPane(new Component());
		add(pane);
		pane.setRect(0, 0, WIDTH, HEIGHT);

		Component content = pane.content();

		String versionName = (update.versionName == null || update.versionName.isEmpty())
				? "新版本" : update.versionName;
		IconTitle title = new IconTitle(Icons.CHANGES.get(), "更新公告 · " + versionName);
		title.imIcon.hardlight(0.5f, 1f, 2f);
		title.setRect(0, 0, WIDTH, 0);
		title.setPos(0, 0);
		content.add(title);

		IconButton close = new IconButton(Icons.CLOSE.get()){
			@Override
			protected void onClick() {
				hide();
			}
		};
		close.icon().hardlight(1f, 0.4f, 0.4f);
		close.setRect(WIDTH-15, 1, 15, 15);
		add(close);

		String notes = (update.desc == null || update.desc.isEmpty())
				? "检测到游戏有新版本。" : update.desc;

		RenderedTextBlock body = PixelScene.renderTextBlock(6);
		body.text(notes + "\n\n请到 QQ 群下载最新版本。", WIDTH - 2);
		body.setPos(0, title.bottom() + 4);
		content.add(body);

		content.setRect(0, 0, WIDTH, body.bottom() + 2);
		pane.setRect(0, 0, WIDTH, HEIGHT);
	}

}

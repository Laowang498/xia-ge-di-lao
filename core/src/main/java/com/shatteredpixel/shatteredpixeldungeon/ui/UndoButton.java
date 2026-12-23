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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.BitmapText;

/**
 * 回撤按钮：每到达一个新楼层获得 1 次机会，点击后回到"进入当前层之前"的存档
 * （= 上一层的存档，第 1 层回到开局）；使用后按钮变灰，直到再次到达新楼层。
 * 右上角露出剩余次数角标（0/1）。
 *
 * 防误触：回撤现在需要连点两次才会生效。首次点击只是"预备"并提示，
 * 在 CONFIRM_WINDOW 毫秒内再次点击才真正回撤；超时或按钮不可用则自动复位。
 */
public class UndoButton extends IconButton {

	//连点确认窗口（毫秒）：首次点击后，在该时长内再次点击才会真正回撤
	private static final long CONFIRM_WINDOW = 2000L;

	private BitmapText count;
	private boolean armed = false;      //是否已处于"等待第二次点击"的预备状态
	private long armedAt = 0L;          //首次点击的时间戳（毫秒）

	public UndoButton() {
		super(Icons.get(Icons.REPEAT));

		width = 16;
		height = 16;
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		count = new BitmapText("", PixelScene.pixelFont);
		count.hardlight(0xFFFFFF);
		add(count);
	}

	@Override
	protected void layout() {
		super.layout();

		if (count != null) {
			count.scale.set(PixelScene.align(0.5f));
			count.measure();
			count.x = x + width - count.width() - 1;
			count.y = y - 1;
			PixelScene.align(count);
		}
	}

	@Override
	public void update() {
		super.update();

		//每帧刷新可用状态与次数角标
		int avail = UndoManager.available();
		String txt = avail > 0 ? Integer.toString(avail) : "";
		if (!count.text().equals(txt)) {
			count.text(txt);
			count.measure();
		}
		count.visible = avail > 0;

		//这里不能用 enable()：它会把按钮自身 active 置 false，
		//而 Group.update() 只更新 active==true 的成员，导致本方法此后再也不执行，
		//按钮就永久停在灰色状态。改用 icon 透明度表现置灰，按钮自身始终保持 active。
		boolean usable = UndoManager.canUndo();
		if (icon != null) icon.alpha(usable ? 1.0f : 0.3f);
		hotArea.active = visible && usable;

		//预备状态在按钮不可用、或超出连点窗口后自动复位
		if (armed && (!usable || System.currentTimeMillis() - armedAt > CONFIRM_WINDOW)) {
			disarm();
		}
	}

	@Override
	protected void onClick() {
		if (!UndoManager.canUndo()) return;

		long now = System.currentTimeMillis();
		if (!armed || now - armedAt > CONFIRM_WINDOW) {
			//第一次点击：只进入预备状态，并提示需要再次点击
			armed = true;
			armedAt = now;
			GLog.w(Messages.get(getClass(), "confirm"));
		} else {
			//连点第二次：真正执行回撤
			disarm();
			UndoManager.undo();
		}
	}

	/** 退出预备状态。 */
	private void disarm() {
		armed = false;
		armedAt = 0L;
	}

	@Override
	protected String hoverText() {
		if (armed) return Messages.titleCase(Messages.get(getClass(), "confirm"));
		return Messages.titleCase(Messages.get(getClass(), "undo"));
	}
}
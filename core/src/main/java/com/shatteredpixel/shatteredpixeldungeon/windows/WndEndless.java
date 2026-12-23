/*
 * 虾哥地牢 - 无尽模式开关窗口（2026-10-25）
 * 从角色选择界面齿轮菜单的「无尽」按钮打开：显示介绍与当前状态，提供开启/关闭。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;

public class WndEndless extends WndOptions {

	public WndEndless() {
		super( Icons.get(Icons.PREFS),
				Messages.get(WndEndless.class, "title"),
				Messages.get(WndEndless.class, "desc")
						+ "\n\n" + Messages.get(WndEndless.class,
								SPDSettings.endless() ? "status_on" : "status_off"),
				Messages.get(WndEndless.class, "enable"),
				Messages.get(WndEndless.class, "disable") );
	}

	@Override
	protected void onSelect( int index ) {
		//index 0 = 开启，1 = 关闭
		SPDSettings.endless( index == 0 );
	}
}

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorGarrison;
import com.watabou.noosa.ui.Component;

/**
 * 惊天大变（观察者防守）—— 驻守标记的每帧驱动器。
 *
 * 本组件本身不画任何东西，只借 Component.update() 这个每帧回调，去调
 * {@link SpectatorGarrison#sync()} 做 reconcile（创建/跟随/移除头顶与地面白三角）。
 * 由 GameScene 在 SpectatorMode.active 时挂到 uiCamera；非该模式根本不 new，正常游玩零变化。
 */
public class SpectatorGarrisonOverlay extends Component {

	@Override
	public void update() {
		super.update();
		SpectatorGarrison.sync();
	}
}

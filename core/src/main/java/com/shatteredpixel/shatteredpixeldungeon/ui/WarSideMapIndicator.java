/*
 * 战火支线：屏幕左上角层数提示。
 *
 * 仅在战火支线（WarSideLevel 第1~4关 / WarSideBossLevel 第5关）显示：
 * 「支线地图共5层 / 当前处于N层」。挂在 StatusPane 下方，切层后自动刷新。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

public class WarSideMapIndicator extends Component {

	private NinePatch bg;
	private RenderedTextBlock line1;
	private RenderedTextBlock line2;
	private int lastStage = -1;

	@Override
	protected void createChildren() {
		super.createChildren();

		bg = Chrome.get(Chrome.Type.TAG);
		bg.alpha(0.9f);
		add(bg);

		line1 = PixelScene.renderTextBlock(6);
		line1.hardlight(0xFFFFFF);
		add(line1);

		line2 = PixelScene.renderTextBlock(6);
		line2.hardlight(0xFFFFFF);
		add(line2);
	}

	@Override
	public void update() {
		super.update();

		int stage = WarSideLevel.currentStage();
		if (stage <= 0) {
			//非支线：整块 UI 直接消失（含底框与文字），并清空缓存
			visible = false;
			bg.visible = false;
			line1.visible = false;
			line2.visible = false;
			lastStage = -1;
			return;
		}

		visible = true;
		bg.visible = true;
		line1.visible = true;
		line2.visible = true;

		if (stage != lastStage || width <= 0) {
			lastStage = stage;
			line1.text("支线地图共5层");
			line2.text("当前处于" + stage + "层");
			setSize(Math.max(line1.width(), line2.width()) + bg.marginHor() * 2f + 4,
					line1.height() + line2.height() + bg.marginVer() * 2f + 3);
		}
	}

	@Override
	protected void layout() {
		super.layout();

		bg.x = x;
		bg.y = y;
		bg.size(width, height);

		float tx = x + bg.marginHor() + 2;
		float ty = y + bg.marginVer() + 2;
		line1.setPos(tx, ty);
		PixelScene.align(line1);
		line2.setPos(tx, ty + line1.height() + 1);
		PixelScene.align(line2);
	}
}

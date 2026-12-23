/*
 * 拟态怪显型态精灵：复用宝箱怪贴图（Assets.Sprites.MIMIC），叠加“虚影”半透明。
 * 草丛伪装态完全不绘制（含影子），玩家看到的就是一格普通草丛。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel;

public class MimicDoppelSprite extends MimicSprite {

	/** 显型态的虚影透明度（对齐黑檀宝箱怪的“虚影”表现） */
	private static final float REVEALED_ALPHA = 0.2f;

	private boolean disguised = false;

	public MimicDoppelSprite() {
		super();
	}

	public void setDisguised(boolean disguised) {
		this.disguised = disguised;
		alpha(disguised ? 0f : REVEALED_ALPHA);
	}

	@Override
	public void draw() {
		// 伪装态：连影子一起彻底不绘制
		if (disguised) {
			return;
		}
		super.draw();
	}

	@Override
	public void resetColor() {
		super.resetColor();
		alpha(disguised ? 0f : REVEALED_ALPHA);
	}

	@Override
	public void linkVisuals(Char ch) {
		super.linkVisuals(ch);
		if (ch instanceof MimicDoppel && ((MimicDoppel) ch).disguised) {
			setDisguised(true);
		}
	}
}

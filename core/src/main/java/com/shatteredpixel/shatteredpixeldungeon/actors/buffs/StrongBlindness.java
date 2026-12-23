package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

/**
 * 强失明（黑暗元素专属）：
 * 将目标普通视野限制为以自身为中心的 3×3 格（Chebyshev 距离 ≤ 1）；
 * 不屏蔽灵视（MindVision / MagicalSight）。
 */
public class StrongBlindness extends FlavourBuff {

	public static final float DURATION = 3f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)) {
			if (target == Dungeon.hero) {
				Dungeon.observe();
			}
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		super.detach();
		if (target == Dungeon.hero || target == null) {
			Dungeon.observe();
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.BLINDNESS;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.5f, 0.1f, 0.6f);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns());
	}
}

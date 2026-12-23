package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 鬼灭之刃主动技能「烈火刀法」状态（7 回合）：
 * 攻击伤害的 25% 转为火焰伤害并挂载灼烧；
 * 对已灼烧目标造成火焰伤害时恢复实际火焰伤害的生命值（单次攻击至多 6 + 2×等级）。
 */
public class DemonFlameStance extends FlavourBuff {

	public static final float DURATION = 7f;

	public int maxHealPerHit = 6;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FIRE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.35f, 0.1f);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(), maxHealPerHit);
	}

	private static final String MAX_HEAL = "dfs_max_heal";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(MAX_HEAL, maxHealPerHit);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		maxHealPerHit = bundle.contains(MAX_HEAL) ? bundle.getInt(MAX_HEAL) : 6;
	}
}

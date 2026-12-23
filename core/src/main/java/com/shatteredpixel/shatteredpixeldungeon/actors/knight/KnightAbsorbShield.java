/*
 * 骑士限时护盾：能量吸收破碎护盾 / 圣光之盾如沐春光 / 英灵疗愈共用。
 * 与 Barrier 不同，本护盾有持续时间（Buff.cooldown 到时自动 detach）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class KnightAbsorbShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		// 时间到（由 delay 设定）后直接结束；护盾量归零时由 ShieldBuff.absorbDamage 负责 detach
		detach();
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		// 文案占位符是 %d，dispTurns() 返回 String 会在查看 Buff 时抛
		// IllegalFormatConversionException（实机崩溃），这里显式取整。
		int turns = Math.max(0, (int) Math.ceil(cooldown() + 1f));
		return Messages.get(this, "desc", shielding(), turns);
	}
}

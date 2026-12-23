/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师「公平决斗」计时器：
 * - 公平决斗发起时目标显八方向破绽，本计时器记录 9 回合倒计时
 * - 9 回合内击破全部破绽 → 以目标为中心生成 6×6 治疗圈（DuelHealZone）
 * - 超时未击破或目标死亡 → 挑战失败
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DuelOpeningTracker extends Buff {

	public static final int DURATION = 9;

	//决斗目标（按 id 记录）
	public int targetId = -1;
	//剩余回合
	public int left = DURATION;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	/** 发起公平决斗 */
	public void begin(Char target) {
		targetId = target.id();
		left = DURATION;
	}

	/** 全部破绽击破：以目标位置为中心生成治疗圈 */
	public void succeed(int centerPos) {
		DuelHealZone zone = Buff.affect(target, DuelHealZone.class);
		zone.begin(centerPos);
		GLog.p("公平决斗：全部破绽被击破！剑术治愈了你与同伴！");
		detach();
	}

	@Override
	public boolean act() {
		Actor a = Actor.findById(targetId);
		if (!(a instanceof Char) || !((Char) a).isAlive()) {
			//目标死亡：挑战悄然结束
			detach();
			return true;
		}

		left--;
		if (left <= 0) {
			GLog.w("公平决斗：9 回合内未能击破全部破绽，挑战失败。");
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.CHALLENGE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.15f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - left) / (float) DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String toString() {
		return "公平决斗";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "公平决斗：在 " + left + " 回合内击破目标全部八方向的破绽，"
				+ "即可生成治疗之圈治愈你与同伴。";
	}

	private static final String TARGET_ID = "target_id";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TARGET_ID, targetId);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		targetId = bundle.getInt(TARGET_ID);
		left = bundle.getInt(LEFT);
	}
}

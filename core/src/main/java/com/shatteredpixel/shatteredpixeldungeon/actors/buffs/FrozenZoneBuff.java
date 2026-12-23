/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 寒冰地带（FrozenZoneBuff）：冰霜史莱姆的随身处地状态机（挂在史莱姆自身，由 Actor 引擎每回合驱动一次）。
 * 用户口径（2026-10-18）：
 *   · 发现目标且首次有目标进入自身 ≤2 格时，**下回合**释放环绕自身的 3×3「寒冰地带」，持续 3 回合；
 *   · 地带随自身移动（每回合按当前 pos 重算 3×3）；
 *   · 每回合对范围内敌人施加冻伤（Chill）3 回合；
 *   · 地带内**站在水面**的敌人每回合 35% 概率被冰冻（Frost）2 回合；
 *   · 整个生命周期**只触发一次**。
 * 状态（armed/pending/left）随存档持久化，读档不会重复触发。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.watabou.utils.Bundle;

public class FrozenZoneBuff extends Buff {

	/** 是否已释放过（只触发一次）。 */
	public boolean armed = false;
	/** 已发现目标且满足 ≤2 格——等待下回合释放。 */
	public boolean pending = false;
	/** 地带剩余回合。 */
	public int left = 0;

	@Override
	public boolean act() {
		if (!(target instanceof FrostSlime) || !target.isAlive()) {
			detach();
			return true;
		}
		FrostSlime slime = (FrostSlime) target;

		if (left > 0) {
			// 地带生效中：本回合结算，随后递减
			slime.tickZone();
			left--;
		} else if (pending && !armed) {
			// 下回合释放（只触发一次）
			armed = true;
			pending = false;
			left = slime.chessZoneTurns();
			slime.onZoneStart();
		} else if (!armed) {
			// 触发检测：发现目标且其进入 ≤2 格 → 标记 pending，下回合释放
			if (slime.canArmZone()) {
				pending = true;
			}
		}

		spend( Actor.TICK );
		return true;
	}

	private static final String ARMED = "zone_armed";
	private static final String PENDING = "zone_pending";
	private static final String LEFT = "zone_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMED, armed );
		bundle.put( PENDING, pending );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		armed = bundle.getBoolean( ARMED );
		pending = bundle.getBoolean( PENDING );
		left = bundle.getInt( LEFT );
	}
}

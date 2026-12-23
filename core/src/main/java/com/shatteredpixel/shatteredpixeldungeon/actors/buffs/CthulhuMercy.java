/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·怜悯（2026-10-29）。
 *
 * 恐药异症下 BOSS 触发限伤时不再掉治疗药水，改为在 6 回合内恢复玩家 40% 已损生命。
 * 不叠加：重复触发只刷新持续时间，不回补治疗量。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class CthulhuMercy extends Buff {

	public static final int TURNS = 6;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", turns );
	}

	private float pool = 0f;   //剩余待恢复的生命值
	private int turns = TURNS;

	/** 触发时快照 40% 已损生命，分 6 回合发放。 */
	public void setup( int heal ) {
		pool = Math.max( 0, heal );
		turns = TURNS;
	}

	/** 不叠加：刷新持续时间，保留剩余治疗量。 */
	public void prolong() {
		turns = TURNS;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}

		if (turns > 0) {
			int per = Math.round( pool / turns );
			per = Math.min( per, (int) pool );
			if (per > 0) {
				target.HP = Math.min( target.HT, target.HP + per );
				pool -= per;
				if (target.sprite != null) {
					target.sprite.showStatus( CharSprite.POSITIVE, "+" + per );
				}
			}
			turns--;
		}

		if (turns <= 0 || pool <= 0f) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}

	private static final String KEY_POOL = "pool";
	private static final String KEY_TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( KEY_POOL, pool );
		bundle.put( KEY_TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		pool = bundle.getFloat( KEY_POOL );
		turns = bundle.getInt( KEY_TURNS );
	}
}

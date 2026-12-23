/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff：黑暗行走机器人·吸取的临时最大生命值（挂在行走机器人自身）。
 * 机制：
 *  - bonusHT 记录从目标身上吸取、并临时转化来的最大生命值（HT 与 HP 同步提升，照 ChargeHPBuff）；
 *  - 交战期间持续保留；战斗结束 2 回合后开始"衰竭"：每回合自身临时上限 -2、被吸对象 +2（返还）；
 *  - 一旦进入衰竭状态就不会停止，直至完全归零后本 buff 移除（此时才可再次使用吸取技能）；
 *  - 自身死亡时由 DarkWalkerBot.die 调用 returnAllToVictim 一次性全额返还。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkBot;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class SiphonedVitalityBuff extends Buff {

	/** 已吸取并临时获得的的最大生命值 */
	private int bonusHT = 0;

	/** 是否已进入衰竭状态（一旦进入不再退出） */
	private boolean decaying = false;

	/** 连续脱战回合计数 */
	private int outOfCombat = 0;

	/** 被吸对象（存档按 id 保存） */
	private int victimId = -1;
	private transient Char victim;

	private static final String BONUS = "bonus";
	private static final String DECAYING = "decaying";
	private static final String OUT_OF_COMBAT = "out_of_combat";
	private static final String VICTIM_ID = "victim_id";

	/** 绑定被吸对象 */
	public void setVictim( Char c ) {
		victim = c;
		victimId = (c == null) ? -1 : c.id();
	}

	/** 增加临时最大生命值（HT 与 HP 同步提升） */
	public void addBonus( int amount ) {
		if (amount <= 0) return;
		target.HT += amount;
		target.HP = Math.min( target.HP + amount, target.HT );
		bonusHT += amount;
		spend( TICK );
	}

	public int bonusHT() {
		return bonusHT;
	}

	public boolean decaying() {
		return decaying;
	}

	/** 解析被吸对象（存档恢复后惰性解析） */
	public Char victimChar() {
		if (victim == null && victimId != -1) {
			Actor a = Actor.findById( victimId );
			if (a instanceof Char) victim = (Char) a;
		}
		return victim;
	}

	/** 自身死亡：一次性把剩余吸取值全额返还给被吸对象 */
	public void returnAllToVictim() {
		Char v = victimChar();
		if (v != null && bonusHT > 0) {
			VitalDrain vd = v.buff( VitalDrain.class );
			if (vd != null) vd.release( bonusHT );
		}
		bonusHT = 0;
	}

	@Override
	public boolean act() {

		boolean inCombat = target instanceof DarkBot && ((DarkBot) target).hasCombatTarget();

		if (!decaying) {
			if (inCombat) {
				outOfCombat = 0;
				spend( TICK );
				return true;
			}
			outOfCombat++;
			if (outOfCombat < 2) {
				spend( TICK );
				return true;
			}
			// 战斗结束 2 回合后开始衰竭，且一旦进入不再停止
			decaying = true;
		}

		// 衰竭：自身临时上限 -2，被吸对象最大生命值 +2
		int step = Math.min( 2, bonusHT );
		if (step > 0) {
			target.HT -= step;
			if (target.HP > target.HT) target.HP = target.HT;
			bonusHT -= step;

			Char v = victimChar();
			if (v != null) {
				VitalDrain vd = v.buff( VitalDrain.class );
				if (vd != null) vd.release( step );
			}
		}

		if (bonusHT <= 0) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "吸取的生命";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "临时最大生命值 +" + bonusHT + "，战斗结束后会逐渐衰竭并返还。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonusHT );
		bundle.put( DECAYING, decaying );
		bundle.put( OUT_OF_COMBAT, outOfCombat );
		bundle.put( VICTIM_ID, victimId );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonusHT = bundle.getInt( BONUS );
		decaying = bundle.getBoolean( DECAYING );
		outOfCombat = bundle.getInt( OUT_OF_COMBAT );
		victimId = bundle.getInt( VICTIM_ID );
	}
}
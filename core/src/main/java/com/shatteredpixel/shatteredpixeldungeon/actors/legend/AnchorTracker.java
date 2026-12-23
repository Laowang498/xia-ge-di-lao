/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「船锚」：战斗中第 2 次受到近战攻击伤害时给予护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 船锚：无状态栏图标。统计战斗中受到近战攻击伤害的次数，第 2 次触发一次护盾（脱战重置）。 */
public class AnchorTracker extends Buff {

	/** 触发护盾所需的近战受击次数。 */
	public static final int REQUIRED_HITS = 2;
	/** 护盾基础数值（2026-11-04 调整：实际护盾 = 15 + 英雄等级）。 */
	public static final int SHIELD_BASE = 15;

	private int meleeHits = 0;
	private boolean triggered = false;

	@Override
	public boolean act() {
		Hero hero = (target instanceof Hero) ? (Hero) target : null;
		if (hero == null) {
			detach();
			return true;
		}
		if (!LegendTalentFuncs.inCombat( hero )) {
			//脱战：重置计数，允许下次战斗重新触发
			meleeHits = 0;
			triggered = false;
		}
		spend( TICK );
		return true;
	}

	/** 受到近战攻击伤害后调用（Hero.defenseProc 插桩，仅相邻近战来源且伤害>0）：战斗中第 2 次触发护盾。 */
	public void onMeleeDamageTaken() {
		if (triggered) return;
		meleeHits++;
		if (meleeHits >= REQUIRED_HITS && target instanceof Hero) {
			triggered = true;
			//2026-11-04 调整：护盾数值 = 15 + 英雄等级
			int amount = SHIELD_BASE + ((Hero) target).lvl;
			AnchorShield shield = Buff.affect( (Hero) target, AnchorShield.class );
			shield.setShield( amount );
			GLog.p("船锚：战斗中第 2 次受到近战伤害，获得 " + amount + " 点护盾（持续 3 回合）");
		}
	}

	private static final String MELEE_HITS = "melee_hits";
	private static final String TRIGGERED = "triggered";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MELEE_HITS, meleeHits );
		bundle.put( TRIGGERED, triggered );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		meleeHits = bundle.contains( MELEE_HITS ) ? bundle.getInt( MELEE_HITS ) : 0;
		triggered = bundle.getBoolean( TRIGGERED );
	}
}

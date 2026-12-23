/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 悟心之拳·无为：战斗中每累计 3 次行动，下一次任意行动不消耗时间；每场战斗最多 3 次。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Bundle;

public class MindFistNoAction extends Buff {

	public int actions = 0;
	public boolean freeReady = false;
	public int triggers = 0;
	public int calmTurns = 0;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !MindFistTracker.hasInsight( hero, MindFistTracker.Insight.WUWEI )) {
			spend( TICK );
			return true;
		}
		//脱战 3 回合视为战斗结束：重置本场触发次数
		boolean enemyInSight = false;
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.heroFOV[m.pos]) {
					enemyInSight = true;
					break;
				}
			}
		}
		if (enemyInSight) {
			calmTurns = 0;
		} else if (++calmTurns >= 3) {
			calmTurns = 0;
			actions = 0;
			freeReady = false;
			triggers = 0;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	/** 消耗一次免费行动；返回 true 表示本次行动耗时应为 0。 */
	public static boolean consumeFreeAction( Hero hero ) {
		MindFistNoAction b = hero == null ? null : hero.buff( MindFistNoAction.class );
		if (b == null || !b.freeReady || b.triggers >= 3) return false;
		b.freeReady = false;
		b.triggers++;
		//2026-11-20 玩家口径：触发时要有提示
		if (hero.sprite != null) hero.sprite.showStatus(
				com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "无为" );
		return true;
	}

	/** 记录一次已消耗时间的行动；每 3 次准备一次免费行动。 */
	public static void onActionSpent( Hero hero ) {
		MindFistNoAction b = hero == null ? null : hero.buff( MindFistNoAction.class );
		if (b == null) return;
		b.actions++;
		if (b.actions >= 3) {
			b.actions = 0;
			if (b.triggers < 3) {
				boolean wasReady = b.freeReady;
				b.freeReady = true;
				//2026-11-20 玩家口径：无为就绪时要有提示（只提示一次，避免连续行动刷屏）
				if (!wasReady) {
					if (hero.sprite != null) hero.sprite.showStatus(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "无为·就绪" );
					com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(
							"无为：下一次行动不消耗时间（本场剩余 " + (3 - b.triggers) + " 次）" );
				}
			}
		}
	}

	private static final String ACTIONS = "mind_no_action_actions";
	private static final String FREE = "mind_no_action_free";
	private static final String TRIGGERS = "mind_no_action_triggers";
	private static final String CALM = "mind_no_action_calm";

	@Override public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ACTIONS, actions );
		bundle.put( FREE, freeReady );
		bundle.put( TRIGGERS, triggers );
		bundle.put( CALM, calmTurns );
	}
	@Override public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		actions = bundle.contains( ACTIONS ) ? bundle.getInt( ACTIONS ) : 0;
		freeReady = bundle.contains( FREE ) && bundle.getBoolean( FREE );
		triggers = bundle.contains( TRIGGERS ) ? bundle.getInt( TRIGGERS ) : 0;
		calmTurns = bundle.contains( CALM ) ? bundle.getInt( CALM ) : 0;
	}
}

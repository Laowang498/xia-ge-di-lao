/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 悟心之拳·无我：怪物每行动 6 次进入无法索敌玩家状态 2 回合（BOSS 1 回合）。
 * 玩家/友方直接伤害该怪物时立即结束。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 触发频率：每只怪物行动 6 次触发一次（2026-11-20 由 5 次上调 1 次）。 */
public class MindFistActionCounter extends Buff {

	/** 触发间隔（怪物行动次数）。 */
	public static final int TRIGGER_EVERY = 6;
	/** 无法锁敌持续回合（BOSS 固定 1）。 */
	public static final float NO_SELF_TURNS = 2f;

	public int actions = 0;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	public static void onMobAction( Mob mob ) {
		if (mob == null || mob.alignment != Char.Alignment.ENEMY) return;
		if (Dungeon.hero == null
				|| !MindFistTracker.hasInsight( Dungeon.hero, MindFistTracker.Insight.WUWO )) return;
		//2026-11-20 修复：仅与玩家交战中的怪物计次（正在索敌且锁定玩家本人）。
		//沉睡/游荡/中立/逃跑/正在追击宠物随从的怪物不累计，避免未参战怪物被“无我”；
		//脱离交战时清零旧计数，不带入下一场战斗。
		if (mob.state != mob.HUNTING || mob.enemyTarget() != Dungeon.hero) {
			MindFistActionCounter stale = mob.buff( MindFistActionCounter.class );
			if (stale != null) stale.actions = 0;
			return;
		}
		MindFistActionCounter c = Buff.affect( mob, MindFistActionCounter.class );
		c.actions++;
		if (c.actions >= TRIGGER_EVERY) {
			c.actions = 0;
			float duration = Char.hasProp( mob, Char.Property.BOSS ) ? 1f : NO_SELF_TURNS;
			Buff.affect( mob, MindFistNoSelf.class, duration );
			//2026-11-20 玩家口径：触发时要有提示（怪物头顶飘字 + 战斗日志）
			if (mob.sprite != null && mob.sprite.visible) {
				mob.sprite.showStatus( CharSprite.NEGATIVE, "无我" );
			}
			GLog.i( "无我：" + mob.name() + " 失去了对你的锁定（" + (int)duration + " 回合）" );
		}
	}

	private static final String ACTIONS = "mind_fist_actions";

	@Override public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ACTIONS, actions );
	}
	@Override public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		actions = bundle.contains( ACTIONS ) ? bundle.getInt( ACTIONS ) : 0;
	}
}

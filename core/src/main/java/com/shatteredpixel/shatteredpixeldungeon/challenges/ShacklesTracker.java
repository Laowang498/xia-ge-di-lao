package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 枷锁挑战·闪避追踪（玩家口径 2026-11-03）：
 * 敌方对英雄的攻击被闪避 1 次计 1 次；每累计 10 次，接下来 5 次敌方攻击必定命中（无法闪避）。
 * 必中消耗期间不累计新的闪避次数。
 *
 * 挂在英雄身上的持久 Buff（随存档持久化）；无图标（不新增美术资源），
 * 状态变化通过 GLog 提示（文案键 challenges.shackleshooks.*）。
 */
public class ShacklesTracker extends Buff {

	{
		announced = false;
		type = buffType.NEUTRAL;
	}

	private int dodgeCount = 0;   //已累积闪避次数（0~9）
	private int forcedHits = 0;   //剩余必中攻击次数（0~5）

	public static ShacklesTracker get( Hero hero ){
		return hero != null ? hero.buff( ShacklesTracker.class ) : null;
	}

	/** 英雄闪避了一次敌方攻击（Char.hit 统一落点调用）。 */
	public void onHeroDodged(){
		if (forcedHits > 0) return;   //必中消耗期间不累计
		dodgeCount++;
		if (dodgeCount >= 10){
			dodgeCount = 0;
			forcedHits = 5;
			GLog.n( com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
					ShacklesHooks.class, "dodge_stack" ) );
		}
	}

	/** 必中判定：剩余次数>0 时消耗 1 次（Char.hitRoll 受伤诅咒同位调用）。 */
	public boolean consumeForcedHit(){
		if (forcedHits > 0){
			forcedHits--;
			return true;
		}
		return false;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	private static final String DODGE_COUNT = "dodge_count";
	private static final String FORCED_HITS = "forced_hits";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DODGE_COUNT, dodgeCount );
		bundle.put( FORCED_HITS, forcedHits );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		dodgeCount = bundle.getInt( DODGE_COUNT );
		forcedHits = bundle.getInt( FORCED_HITS );
	}
}

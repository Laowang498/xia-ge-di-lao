package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

/**
 * 枷锁挑战静态挂点（玩家口径 2026-11-03）：
 * 1) 英雄闪避 -20%（Char.hitRoll 乘区链，与其他闪避乘区同源）；
 * 2) 闪避计数 → 5 次必中（ShacklesTracker 持有计数；Char.hit 闪避落点计数、
 *    Char.hitRoll 受伤诅咒同位消耗必中）；
 * 3) 饰品/戒指移速封禁（Hero.speed 中 SuperBoombox / RingOfHaste 乘区归一；
 *    天赋/词条/护甲等非饰品来源不受影响）。
 */
public class ShacklesHooks {

	/** 英雄闪避 -20%（挑战外恒 1f）。 */
	public static float evasionMultiplier( Char defender, float defStat ){
		if (defender instanceof Hero && Dungeon.isChallenged( Challenges.SHACKLES )){
			return defStat * 0.8f;
		}
		return defStat;
	}

	/** 英雄闪避了一次敌方攻击（仅挑战开启时计数）。 */
	public static void onHeroDodged(){
		if (!Dungeon.isChallenged( Challenges.SHACKLES )) return;
		if (Dungeon.hero == null) return;
		ShacklesTracker t = Dungeon.hero.buff( ShacklesTracker.class );
		if (t == null){
			t = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect( Dungeon.hero, ShacklesTracker.class );
		}
		t.onHeroDodged();
	}

	/** 必中判定：ShacklesTracker 剩余必中次数>0 → 消耗 1 次并返回 true。 */
	public static boolean consumeForcedHit( Hero defender ){
		if (!Dungeon.isChallenged( Challenges.SHACKLES )) return false;
		ShacklesTracker t = defender.buff( ShacklesTracker.class );
		return t != null && t.consumeForcedHit();
	}

	/** 饰品/戒指移速乘区闸门：挑战开启时恒 1f（封禁），否则原值返回。 */
	public static float itemSpeedMultiplier( float srcMultiplier ){
		if (Dungeon.isChallenged( Challenges.SHACKLES )) return 1f;
		return srcMultiplier;
	}
}

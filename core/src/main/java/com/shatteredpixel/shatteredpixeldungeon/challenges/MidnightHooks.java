package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 午夜惊魂挑战静态挂点（玩家口径 2026-11-03）：
 * 1) 每行走一格扣 0.1% 最大生命（分数累进；保底 2 点血不致死；瞬移/闪现不走 Hero.move 天然不扣）；
 * 2) 台账（MidnightLedger）记实扣量，楼层切换时全额返还（≤HT）并清零；
 * 3) 休息 200 回合全恢复：复用微型帐篷（TentRestTracker）整套规则，
 *    挑战开启时无需天赋即生效（LegendTalentFuncs 三个入口的门槛同步放宽）；
 * 4) 微型帐篷从传说天赋候选池剔除（LegendTalent.pool）。
 */
public class MidnightHooks {

	/** Hero.move 调用：每行走一格扣 0.1% 最大生命（保底 2 点，不致死）。 */
	public static void onHeroWalkedStep( Hero hero ){
		if (!Dungeon.isChallenged( Challenges.MIDNIGHT_HORROR )) return;
		if (hero == null || hero.HP <= 2) return;

		MidnightLedger ledger = hero.buff( MidnightLedger.class );
		if (ledger == null){
			ledger = Buff.affect( hero, MidnightLedger.class );
		}

		ledger.addAcc( hero.HT * 0.001f );
		int drain = ledger.takeDrain();
		if (drain <= 0) return;

		int actual = Math.min( drain, Math.max( 0, hero.HP - 2 ) );
		if (actual <= 0){
			//保底 2 点：无法扣减时丢弃余量（不欠账，血量恢复后不会一次性补扣）
			ledger.dropFraction();
			return;
		}
		hero.HP -= actual;
		ledger.recordDrain( actual );
	}

	/** 进入新楼层（Level.create 尾段调用）：返还上一楼层因走格扣血积累的台账。 */
	public static void restoreLedgerOnFloorEnter(){
		if (!Dungeon.isChallenged( Challenges.MIDNIGHT_HORROR )) return;
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		MidnightLedger ledger = hero.buff( MidnightLedger.class );
		if (ledger == null || ledger.lost() <= 0) return;

		int restore = Math.min( ledger.lost(), hero.HT - hero.HP );
		if (restore > 0){
			hero.HP += restore;
			GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
					MidnightHooks.class, "ledger_restored", restore ) );
		}
		ledger.settle();
	}
}

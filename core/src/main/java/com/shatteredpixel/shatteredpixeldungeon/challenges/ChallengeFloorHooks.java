package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

/**
 * 2026-11-03 新增挑战（暗星/枷锁/午夜惊魂/死亡倒计时/恐怖陷阱）楼层生成期统一挂点。
 *
 * 唯一调用点：Level.create() 尾段（所有 createMobs/物品/事件生成完毕之后）。
 * restoreFromBundle 不走 create()，因此读档不会重复触发任何钩子；
 * 初始怪标记/倒计时/台账均随各自持有者的 bundle 自动持久化。
 *
 * 各挑战逻辑分置同包 Hooks 类，本类只按挑战位掩码分发。
 */
public class ChallengeFloorHooks {

	/** 楼层生成尾段统一入口。 */
	public static void onFloorCreated( Level level ){
		//2026-12-11：地牢对弈关卡全面隔离外部挑战，跳过所有楼层挑战挂点
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) return;

		//0) 支线层豁免（2026-11-05 玩家口径）：宝库/挖矿/围攻等支线层不触发暗星与死亡倒计时
		//   （不刷初始怪标记、无红三角、无下楼阻挡、无倒计时），战火支线除外（照常触发）。
		boolean starCountdownExempt = branchExemptFromStarAndCountdown( level );

		//0.5) 家园掉落：三模式楼层生成期给初始怪打专用标记（不影响 FloorInitialMark）
		com.shatteredpixel.shatteredpixeldungeon.home.HomeDropHooks.markInitialMobs( level );

		//1) 暗星挑战 / 死亡倒计时：给楼层生成期在场的敌方单位打"初始怪"标记
		if (!starCountdownExempt
				&& (Dungeon.isChallenged( Challenges.DARK_STAR )
					|| Dungeon.isChallenged( Challenges.DEATH_COUNTDOWN ))){
			markInitialMobs( level );
		}

		//1.5) 绝命精英：楼层生成期在场的稀有怪统一史诗级加强（房间/BOSS 房直接放置的稀有怪
		//     不经 Level.createMob，这里补一道；与刷怪池那条路幂等，2026-11-08 玩家口径）
		if (Dungeon.isChallenged( Challenges.ELITE_CHALLENGE )){
			//2026-11-22 玩家口径：10+ 挑战时前 2 层每层至多 1 个精英（含房间预放置的稀有怪）
			boolean capOneElite = Dungeon.depth <= 2 && Challenges.activeChallenges() >= 10;
			int boostedRare = 0;
			for (Mob m : level.mobs.toArray( new Mob[0] )){
				if (m != null
						&& com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.RARE.entities().contains( m.getClass() )){
					if (capOneElite){
						//刷怪池那条路已经加强过的也算占用本层唯一名额
						if (m.eliteBoosted) { boostedRare = 1; continue; }
						if (boostedRare >= 1) continue;
						boostedRare++;
					}
					m.applyEliteBoost();
				}
			}
		}

		//2) 死亡倒计时：倒计时按层独立，改由 Dungeon.switchLevel 进入楼层时统一恢复
		//   （DeathCountdownHooks.onLevelEntered，2026-11-03 玩家口径）

		//3) 午夜惊魂：离开上一楼层时因走格扣血积累的台账返还（T5）
		if (Dungeon.isChallenged( Challenges.MIDNIGHT_HORROR )){
			MidnightHooks.restoreLedgerOnFloorEnter();
		}

		//4) 恐怖陷阱：初始物品堆/宝箱下方埋隐藏陷阱（BOSS 层跳过，T7）
		if (Dungeon.isChallenged( Challenges.TERROR_TRAPS )){
			TerrorTrapsHooks.tryHideTrapsUnderHeaps( level );
			//前 5 层不出现隐藏陷阱：最后统一显型（含房间自带的隐藏陷阱）；
			//支线层豁免（2026-11-22）：所有支线层不执行全显型，避免暴露支线自带的隐藏陷阱
			if (TerrorTrapsHooks.noHiddenTraps() && !TerrorTrapsHooks.sideLevelExempt()){
				TerrorTrapsHooks.revealAllTraps( level );
			}
		}
	}

	/**
	 * 支线层豁免（2026-11-05 玩家口径）：小恶魔宝库 / 挖矿副本 / 围攻事件等支线层（Dungeon.branch != 0）
	 * 不触发暗星挑战与死亡倒计时（不刷初始怪标记、倒计时在支线内暂停、不下楼阻挡）；
	 * 战火支线（WarSideLevel / WarSideBossLevel）除外，照常触发。
	 */
	public static boolean branchExemptFromStarAndCountdown( Level level ){
		if (Dungeon.branch == 0) return false;
		return !(level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel
				|| level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.WarSideBossLevel);
	}

	/** 初始怪快照：ENEMY 阵营、非建筑（BUILDING）、非次级BOSS（MINIBOSS）的真实敌人才打标。 */
	private static void markInitialMobs( Level level ){
		for (Mob mob : level.mobs.toArray( new Mob[0] )){
			if (mob == null || mob.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( mob, Char.Property.BUILDING )) continue;
			//次级BOSS（宝库守卫/亡灵女王等）不参与暗星/死亡倒计时计数（2026-11-04 玩家口径）
			if (Char.hasProp( mob, Char.Property.MINIBOSS )) continue;
			FloorInitialMark.apply( mob );
		}
	}

	/**
	 * Mob.die() 统一死亡挂点（Mob.die 内调用）：按挑战位掩码分发到各挑战的死亡逻辑。
	 * 覆盖近战/投掷/法杖/诅咒/环境致死等全部死亡路径（Mob.die 是唯一死亡汇聚点）。
	 */
	public static void onMobDied( Mob dead ){
		//2026-12-11：地牢对弈棋子与关卡全面隔离外部挑战，跳过所有死亡挑战掉落与暗星/倒计时
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()
				|| (dead != null && dead.chessUnit != null)) return;
		//支线层豁免：宝库/挖矿/围攻等支线内怪物死亡不参与暗星传递链与死亡倒计时清怪判定（战火支线除外）
		boolean starCountdownExempt = branchExemptFromStarAndCountdown( Dungeon.level );
		if (!starCountdownExempt && Dungeon.isChallenged( Challenges.DARK_STAR )){
			DarkStarHooks.onMobDeath( dead );
		}
		if (!starCountdownExempt && Dungeon.isChallenged( Challenges.DEATH_COUNTDOWN )){
			DeathCountdownHooks.onMobDeath( dead );
		}
		if (Dungeon.isChallenged( Challenges.ELITE_CHALLENGE )){
			EliteHooks.onMobDied( dead );
		}
	}
}

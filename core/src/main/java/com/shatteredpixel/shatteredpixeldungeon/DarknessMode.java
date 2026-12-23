package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWalkerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/**
 * 12 挑战及以上·「黑暗降临」（2026-11-01 玩家口径）。
 *
 * 规则：
 *   · 非 BOSS 层逐回合计时（计数存在 Level.darkTurns，随层存档持久化，上下楼不重置）；
 *   · 本层满 900 回合（预警）/ 1000 回合（降临）：中央横幅 + 左下角日志；
 *   · 广袤层（含破败城市/试炼等按广袤规格生成的层）+750 回合；
 *   · 本局未开启传说天赋且未开启超级饰品时，再 +1500 回合（2026-11-02 玩家口径）；
 *   · 降临后本层只刷 5 种黑暗系列怪；
 *   · 之后每 200 回合（stage 由 0 起）+20% 生命 / +10% 攻击 / +20% 防御 / +20% 魔法减免，无限叠加；
 *   · 无尽模式循环重置时层被重建，darkTurns 归 0，天然重置；
 *   · 保底：只有本层真的数到 1000 回合才出黑暗怪，未触发的层（如无尽第 1 层）绝不会出现。
 *
 * 数值统一在 Char.attack / Char.damage 的结算点应用（同 StoneEmpoweredBuff 手法），
 * 不依赖各怪物覆写的 damageRoll()/drRoll()，保证对全部黑暗怪生效、且面板与实战同源。
 */
public class DarknessMode {

	/** 生效门槛：12 个挑战及以上 */
	public static final int CHALLENGE_MIN = 12;
	/** 预警回合 / 触发回合 / 之后每多少回合升一阶 */
	public static final int WARN_TURNS = 900;
	public static final int TRIGGER_TURNS = 1000;
	public static final int STAGE_INTERVAL = 200;
	/** 广袤层额外延迟的回合数 */
	public static final int LARGE_BONUS_TURNS = 750;
	/** 本局未开传说天赋且未开超级饰品时额外延迟的回合数 */
	public static final int NO_META_BONUS_TURNS = 1500;

	public static final float HP_PER_STAGE      = 0.2f;
	public static final float ATTACK_PER_STAGE  = 0.1f;
	public static final float DEFENSE_PER_STAGE = 0.2f;
	public static final float MAGIC_CUT_PER_STAGE = 0.2f;
	/** 魔法减免上限（百分比叠加到 80% 封顶，避免无限叠加后完全免疫） */
	public static final float MAGIC_CUT_CAP = 0.8f;

	@SuppressWarnings("unchecked")
	private static final Class<? extends Mob>[] DARK_POOL = new Class[]{
			DarkWalkerBot.class,   //黑暗行走机器人
			DarkFlyerBot.class,    //黑暗飞行机器人
			DarkMage.class,        //黑暗法师
			DarkWarArmor.class,    //黑暗战甲
			DarkShieldArmor.class  //黑暗持盾战甲
	};

	/** 本局是否开启黑暗降临（12 挑战及以上） */
	public static boolean enabled(){
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) {
			return false;
		}
		return Challenges.activeChallenges() >= CHALLENGE_MIN;
	}

	/** 本层额外延迟的回合数（广袤层 +750；未开传说天赋且未开超级饰品再 +1500）。 */
	public static int bonusTurns( Level level ){
		int bonus = 0;
		//largeLevel：标准 LARGE 层 + 破败城市/试炼等按广袤规格生成的层
		if (level instanceof RegularLevel && ((RegularLevel) level).isLargeLevel()){
			bonus += LARGE_BONUS_TURNS;
		}
		if (!Dungeon.legendTalentsEnabled && !Dungeon.superTrinketsEnabled){
			bonus += NO_META_BONUS_TURNS;
		}
		return bonus;
	}

	public static int warnTurns( Level level ){
		return WARN_TURNS + bonusTurns( level );
	}

	public static int triggerTurns( Level level ){
		return TRIGGER_TURNS + bonusTurns( level );
	}

	/** 该层是否已坠入黑暗（含广袤/未开扩展的延迟） */
	public static boolean isDark( Level level ){
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) return false;
		return level != null && level.darkTurns >= triggerTurns( level );
	}

	/** 当前阶数：0 = 刚触发，之后每 200 回合 +1 */
	public static int stage( Level level ){
		if (level == null || level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) return 0;
		int trigger = triggerTurns( level );
		return level.darkTurns < trigger ? 0 : (level.darkTurns - trigger) / STAGE_INTERVAL;
	}

	public static float hpMul( int stage ){
		return 1f + HP_PER_STAGE * stage;
	}

	public static float attackMul( int stage ){
		return stage <= 0 ? 1f : 1f + ATTACK_PER_STAGE * stage;
	}

	public static float defenseMul( int stage ){
		return stage <= 0 ? 1f : 1f + DEFENSE_PER_STAGE * stage;
	}

	public static float magicCut( int stage ){
		return stage <= 0 ? 0f : Math.min( MAGIC_CUT_CAP, MAGIC_CUT_PER_STAGE * stage );
	}

	/** 英雄行动时调用：每个英雄行动计 1 回合（非 BOSS 层累计并播报提示）。
	 *  2026-11-14 修正：曾改为按 Actor 时间差累计，但 Slow/寒冰/重甲/慢速武器等
	 *  会拉长每次行动的耗时，导致"1000 回合"在玩家感知的行动数上提前触发；
	 *  现恢复为按英雄行动次数计数（Hero.act 的 !ready 门保证每行动只计一次，
	 *  见 Hero.act 内调用点注释），与"停留 1000 回合"的玩家口径一致。 */
	public static void onHeroTurn(){
		if (!enabled() || Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive()){
			return;
		}
		if (Dungeon.bossLevel()) return;

		Level level = Dungeon.level;
		int turns = ++level.darkTurns;
		int warn = warnTurns( level );
		int trigger = triggerTurns( level );

		//用 >= + 存档标记：读档/场景切换错过精确回合时也能补播，且不会重复
		if (turns >= warn && !level.darkWarnAnnounced){
			level.darkWarnAnnounced = true;
			GLog.w( "你感觉被未知的事物盯上了" );
			//同一回合已降临（读旧档等情况）：只播降临横幅，避免两条横幅重叠
			if (turns < trigger) GameScene.showDarknessBanner( "你感觉被未知的事物盯上了" );
		}
		if (turns >= trigger && !level.darkTriggerAnnounced){
			level.darkTriggerAnnounced = true;
			GLog.w( "黑暗已经降临" );
			GameScene.showDarknessBanner( "黑暗已经降临" );
		}
	}

	/** 生成一只黑暗怪（5 种等概率），按当前阶数结算生命上限 */
	public static Mob newDarkMob( int stage ){
		Mob mob = Reflection.newInstance( DARK_POOL[Random.Int( DARK_POOL.length )] );
		if (mob == null) return null;

		mob.darkStage = stage;
		float mul = hpMul( stage );
		if (mul != 1f){
			float percent = mob.HP / (float)mob.HT;
			mob.HT = Math.max( 1, Math.round( mob.HT * mul ) );
			mob.HP = Math.max( 1, Math.round( mob.HT * percent ) );
		}
		return mob;
	}
}

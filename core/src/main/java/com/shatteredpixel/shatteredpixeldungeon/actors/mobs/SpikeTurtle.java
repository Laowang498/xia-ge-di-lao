/*
 * 繁花/战火世界（17~19层）新基础怪：刺龟（SpikeTurtle）。
 * 属性：HP50 / 攻7~25 / 防7~30（缩壳50~100）/ 命中32 / 闪避12 / 经验11。
 * 特性1 缩壳沉睡：初始即沉睡（自定义 DeepSleep：不受视野/负面状态惊扰，受击才醒）。
 *   沉睡时缩壳：防御改为 50~100，并获得 100 点护盾（ArmorShieldBuff，不自然衰减）。
 * 特性2 尖刺反伤：护盾存在期间，反弹受到的 100% 物理伤害（防御减免前的原始值），
 *   结算为真实伤害（无视攻击者护甲；走 trueDamageFloat 通道，天然不被格挡/护甲减免）。
 *   按「单次伤害」结算：一击破盾/一击打死，也照该次伤害值反弹，而不是只反破盾那点。
 *   无尽模式：每层无尽层数 +10%（比例可超 100%）。
 * 特性3 沉睡回血：沉睡期间每回合恢复 10 点生命（不超上限）。
 * 特性4 回睡：苏醒（护盾消失）后计时 5 回合，无论是否在索敌，重新进入沉睡并补满 100 护盾。
 * 掉落：20% 金币 100~200；12% 随机卷轴（两次独立判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpikeTurtleSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SpikeTurtle extends Mob {

	{
		spriteClass = SpikeTurtleSprite.class;

		HP = HT = 50;
		EXP = 11;
		maxLvl = 24; //与同层段（16~19）兄弟单位一致（巨剑守卫24 / 黑暗机器人22）

		//嗜睡：自定义沉睡状态（不受视野/负面状态惊扰，只有受击才醒）
		SLEEPING = new DeepSleep();
		state = SLEEPING;

		//掉落完全自管（金币/卷轴两次独立判定）
		loot = null;
		lootChance = 0f;
	}

	/** 缩壳标记（= 沉睡外观）；与 state 同步维护 */
	private boolean shelled = true;
	/** 苏醒后的计时（护盾消失后经过的回合数）；-1 = 仍在沉睡 */
	private int awakeTurns = -1;

	public boolean isShelled() {
		return shelled;
	}

	public static final int SHELL_SHIELD = 100;
	public static final int RESLEEP_TURNS = 5;
	public static final int SLEEP_REGEN = 10;

	// ---------------- 棋局状态（2026-12-11） ----------------
	public static final int CHESS_RESLEEP_CD = 4;
	public static final int CHESS_SLEEP_GROW_TURNS = 5;
	private boolean chessShellInit = false;
	private int chessSleepCd = 0;
	private int chessSleepGrowTurns = 0;

	public static int chessBaseShield( int star ) {
		return star >= 3 ? 130 : star == 2 ? 80 : 40;
	}

	public static int chessReflectPct( int star ) {
		return star >= 3 ? 75 : star == 2 ? 50 : 30;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			shelled = false;
			awakeTurns = -1;
			chessShellInit = false;
			chessSleepCd = 0;
			chessSleepGrowTurns = 0;
		}
	}

	/** 棋局开战初始化：赋予满额基础龟壳护盾（严格封顶，不无限叠加）。 */
	public void initChessShell() {
		if (chessUnit == null || chessShellInit) return;
		chessShellInit = true;
		shelled = false;
		chessSleepCd = 0;
		chessSleepGrowTurns = 0;
		int cap = chessBaseShield( chessUnit.star );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield sh =
				Buff.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
		sh.setCap( cap );
		sh.setShield( cap );
	}

	// ---------------- 属性 ----------------

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 7, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 32;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 12;
	}

	//缩壳（沉睡）时防御 50~100；常态 7~30（棋局走坦克统一防御/物免）
	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		return super.drRoll() + (shelled
				? Random.NormalIntRange( 50, 100 )
				: Random.NormalIntRange( 7, 30 ));
	}

	// ---------------- 沉睡 / 缩壳 状态机 ----------------

	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend( TICK );
				return true;
			}
			if (!chessShellInit) {
				initChessShell();
			}
			int baseCap = chessBaseShield( chessUnit.star );
			if (chessSleepGrowTurns > 0) {
				shelled = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield sh =
						Buff.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
				sh.setCap( baseCap );
				int gain = (baseCap + CHESS_SLEEP_GROW_TURNS - 1) / CHESS_SLEEP_GROW_TURNS;
				sh.addCappedShield( gain );
				chessSleepGrowTurns--;
				if (chessSleepGrowTurns <= 0 || sh.shielding() >= baseCap) {
					chessSleepGrowTurns = 0;
					shelled = false;
					if (state == SLEEPING || state == PASSIVE) state = HUNTING;
				}
				spend( TICK );
				return true;
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield sh =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
			if (sh == null || sh.shielding() <= 0) {
				if (chessSleepCd > 0) {
					chessSleepCd--;
					if (chessSleepCd <= 0) {
						shelled = true;
						chessSleepGrowTurns = CHESS_SLEEP_GROW_TURNS;
						if (sprite != null && sprite.visible) {
							sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "缩壳沉睡" );
						}
						spend( TICK );
						return true;
					}
				} else {
					chessSleepCd = CHESS_RESLEEP_CD;
				}
			}
			shelled = false;
			return super.act();
		}
		//沉睡：每回合恢复 10 点生命（不超上限）
		if (shelled && HP < HT) {
			HP = Math.min( HT, HP + SLEEP_REGEN );
		}
		//缩壳时确保护盾存在（初次生成/读档补挂）
		if (shelled && buff( ArmorShieldBuff.class ) == null) {
			grantShellShield();
		}

		boolean result = super.act();

		//苏醒（护盾已消失）后计时：5 回合到 → 回睡（无论是否在索敌）。
		//BUG 216：回睡只在"动作完整结束的回合"推进——super.act() 返回 false = 攻击动画等仍在播放
		//（Actor.current 还在本怪上等 onComplete 收尾），此刻 enterShell 改 state 会与动画收尾交错
		//（BUG 141 同窗口的变体：玩家/宠物破盾后的交战回合正好踩中），宁可晚一回合回睡，绝不交错。
		if (result && !shelled && awakeTurns >= 0) {
			awakeTurns++;
			if (awakeTurns >= RESLEEP_TURNS) {
				enterShell();
			}
		}
		return result;
	}

	/** 进入沉睡：缩壳 + 补满 100 点护盾 */
	private void enterShell() {
		shelled = true;
		awakeTurns = -1;
		state = SLEEPING;
		grantShellShield();
	}

	/** 授予/重置缩壳护盾（不自然衰减，直至被打空或苏醒清除） */
	private void grantShellShield() {
		ArmorShieldBuff sb = buff( ArmorShieldBuff.class );
		if (sb == null) {
			sb = Buff.affect( this, ArmorShieldBuff.class );
		}
		sb.setBlock( SHELL_SHIELD, false, 10000f );
	}

	/** 受击苏醒：脱离缩壳、清空剩余护盾，并从此刻开始 5 回合回睡计时 */
	private void wakeUp() {
		if (!shelled) return;
		shelled = false;
		awakeTurns = 0;
		ArmorShieldBuff sb = buff( ArmorShieldBuff.class );
		if (sb != null) sb.detach();
		//被打醒 → 进入正常索敌流程
		if (state == SLEEPING || state == PASSIVE) {
			state = WANDERING;
		}
	}

	// ---------------- 反伤（护盾存在期间，防御减免前的 100% 物理伤害） ----------------

	//本次 defenseProc 记录的攻击者/原始伤害（瞬态，不入存档）
	private transient Char pendingAttacker = null;
	private transient int pendingRaw = 0;
	//反伤重入保护：反射出去的真实伤害若再次触发本怪 damage()，绝不再反射第二次，
	//避免与"英雄投掷兜底 + 攻击者反伤装备"来回反射形成无限递归（瞬态，不入存档）
	private transient boolean reflecting = false;

	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (chessUnit != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield sh =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
			if (sh != null && sh.shielding() > 0 && damage > 0 && attacker != null && isChessOpponent( attacker )) {
				pendingAttacker = attacker;
				pendingRaw = damage;
			}
			return super.defenseProc( attacker, damage );
		}
		//护盾存在期间记录"防御减免前"的原始伤害，供 damage() 里反弹
		if (shelled && shielding() > 0 && damage > 0 && attacker != null && attacker != this
				&& attacker.alignment != alignment) {
			pendingAttacker = attacker;
			pendingRaw = damage;
		}
		return super.defenseProc( attacker, damage );
	}

	/**
	 * 反伤比例：基础 100%（护盾期间的原始伤害全额反弹）。
	 * 无尽模式（玩家口径 2026-11-01）：每层无尽层数再 +10%，可超过 100%。
	 */
	private float reflectRatio() {
		float ratio = 1.0f;
		if (Dungeon.endless) ratio += 0.1f * Dungeon.endlessLoops;
		return ratio;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (chessUnit != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield shBefore =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
			int shieldBefore = shBefore != null ? shBefore.shielding() : 0;
			Char attacker = pendingAttacker;
			int raw = pendingRaw;
			pendingAttacker = null;
			pendingRaw = 0;
			if (attacker == null && shieldBefore > 0 && dmg > 0 && isChessPhysicalDamage( src )) {
				Char cand = src instanceof Char ? (Char) src : lastHitAttacker;
				if (cand != null && isChessOpponent( cand )) {
					attacker = cand;
					raw = dmg;
				}
			}

			super.damage( dmg, src );

			if (shieldBefore > 0 && raw > 0 && attacker != null && attacker.isAlive() && !reflecting) {
				int reflect = Math.max( 1, Math.round( raw * (chessReflectPct( chessUnit.star ) / 100f) ) );
				reflectSpikesChess( attacker, reflect );
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield shAfter =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.TurtleShellShield.class );
			if (shieldBefore > 0 && (shAfter == null || shAfter.shielding() <= 0)) {
				if (chessSleepGrowTurns > 0) {
					chessSleepGrowTurns = 0;
					shelled = false;
					if (isAlive() && (state == SLEEPING || state == PASSIVE)) state = HUNTING;
				}
				if (chessSleepCd <= 0) {
					chessSleepCd = CHESS_RESLEEP_CD;
				}
			}
			return;
		}
		//兜底：尚未行动过就被打（act 未跑过）时，先补上缩壳护盾，保证反伤口径正确
		if (shelled && buff( ArmorShieldBuff.class ) == null) {
			grantShellShield();
		}

		Char attacker = null;
		int raw = 0;

		//近战/投掷（经 attack() 管线）：defenseProc 已记录原始伤害
		if (pendingAttacker != null && pendingRaw > 0
				&& (src == pendingAttacker || src instanceof MissileWeapon)) {
			attacker = pendingAttacker;
			raw = pendingRaw;
		//未记录到的英雄投掷（独立调用路径）：按收到的伤害值兜底反弹
		} else if (shelled && shielding() > 0 && dmg > 0 && ShieldPool.isHeroThrownMissile( src )) {
			attacker = null;
			raw = dmg;
		}
		pendingAttacker = null;
		pendingRaw = 0;

		boolean wasShelled = shelled;
		int shieldBefore = shielding();
		//无敌来源（免疫该来源）时本次伤害未实际结算：不反弹、不惊醒
		boolean applied = src == null || !isInvulnerable( src.getClass() );

		super.damage( dmg, src );

		//护盾存在期间反弹 100% 原始物理伤害（真实伤害，无视攻击者护甲）；反射重入不再反射
		if (applied && wasShelled && shieldBefore > 0 && raw > 0 && !reflecting) {
			Char target = attacker;
			if (target == null && ShieldPool.isHeroThrownMissile( src )) {
				//兜底：英雄投掷 → 反弹给英雄
				target = Dungeon.hero;
			}
			//按比例结算（无尽模式 >100%）；基数是该次命中的伤害值，破盾与否不收窄
			reflectSpikes( target, Math.round( raw * reflectRatio() ) );
		}

		//受到伤害即苏醒：含"被护盾吸收 / 被防御完全挡下（有效伤害为 0）"的命中。
		//必须与被命中时 Mob.damage 把 state 改回 WANDERING 的行为保持一致，否则会出现
		//"睡着却能行动/反击、贴图也还是缩壳"的状态错位。dmg == -1 是引擎"仅触发受击效果"
		//的哨兵（暗杀/连杀处决），并非真实命中，不唤醒；已阵亡则保持沉睡外观（走缩壳排的死亡帧）。
		if (applied && wasShelled && dmg >= 0 && isAlive()) {
			wakeUp();
		}
	}

	/** 反弹：真实伤害通道（trueDamageFloat → 白色飘字 + 绕过护甲） */
	private void reflectSpikes( Char target, int amount ) {
		if (target == null || !target.isAlive() || amount <= 0) return;
		reflecting = true;
		try {
			target.trueDamageFloat = true;
			try {
				target.damage( amount, this );
			} finally {
				target.trueDamageFloat = false;
			}
		} finally {
			reflecting = false;
		}
	}

	/** 棋局反伤：计入伤害统计并走真实伤害通道。 */
	private void reflectSpikesChess( Char target, int amount ) {
		if (target == null || !target.isAlive() || amount <= 0 || !isChessOpponent( target )) return;
		reflecting = true;
		try {
			if (target instanceof Mob) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.recordCombatDamage( this, (Mob) target );
			}
			Char prev = target.lastHitAttacker;
			target.lastHitAttacker = this;
			target.trueDamageFloat = true;
			try {
				target.damage( amount, new ChessSpikeTrueDamage() );
			} finally {
				target.trueDamageFloat = false;
				target.lastHitAttacker = prev == this ? null : prev;
			}
		} finally {
			reflecting = false;
		}
	}

	/** 刺龟棋局反伤来源标记（真实伤害，非物理非魔法，避免被对手物免/护甲再次减免）。 */
	public static class ChessSpikeTrueDamage {}

	// ---------------- 掉落 ----------------

	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		super.rollToDropLoot();

		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		//20% 金币 100~200
		if (Random.Float() < 0.20f) {
			Dungeon.level.drop( new Gold( Random.NormalIntRange( 100, 200 ) ), pos ).sprite.drop();
		}
		//12% 随机卷轴（独立判定）
		if (Random.Float() < 0.12f) {
			Dungeon.level.drop( Generator.random( Generator.Category.SCROLL ), pos ).sprite.drop();
		}
	}

	// ---------------- 存档 ----------------

	private static final String SHELLED = "shelled";
	private static final String AWAKE_TURNS = "awake_turns";
	private static final String CHESS_SHELL_INIT = "chess_shell_init";
	private static final String CHESS_SLEEP_CD = "chess_sleep_cd";
	private static final String CHESS_SLEEP_GROW = "chess_sleep_grow";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHELLED, shelled );
		bundle.put( AWAKE_TURNS, awakeTurns );
		if (chessUnit != null) {
			bundle.put( CHESS_SHELL_INIT, chessShellInit );
			bundle.put( CHESS_SLEEP_CD, chessSleepCd );
			bundle.put( CHESS_SLEEP_GROW, chessSleepGrowTurns );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		shelled = bundle.getBoolean( SHELLED );
		awakeTurns = bundle.getInt( AWAKE_TURNS );
		if (bundle.contains( CHESS_SHELL_INIT )) {
			chessShellInit = bundle.getBoolean( CHESS_SHELL_INIT );
			chessSleepCd = Math.max( 0, bundle.getInt( CHESS_SLEEP_CD ) );
			chessSleepGrowTurns = Math.max( 0, bundle.getInt( CHESS_SLEEP_GROW ) );
		}
	}

	// ---------------- 嗜睡状态 ----------------

	/**
	 * 嗜睡：同伴呼喝（beckon，如虫群智慧挑战/同类警觉）也不会惊醒它——只有受到伤害才会醒。
	 * （Mob.beckon 原本会把非 HUNTING/FLEEING 的状态改为 WANDERING，对沉睡单位即为"被动叫醒"）
	 */
	@Override
	public void beckon( int cell ) {
		//嗜睡：忽略呼喊
	}

	/** 嗜睡：即使看到敌人/身上有负面状态也不醒，只有受到伤害才会惊醒 */
	protected class DeepSleep extends Sleeping {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			spend( TICK );
			return true;
		}
	}
}
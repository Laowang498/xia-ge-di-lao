/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增区域怪物：矮人魔导师（DwarfMagister）
 * 繁花/战火世界 17~19 层基础怪（权重 2/2/2，并入既有基础怪权重池）。
 *
 * 属性：HP70 / 远程 12~20 / 近战 7~20 / 防 0~17 / 魔抗 5~20 / 命中 26 / 闪避 20 / EXP11 / 无掉落。
 * 远近切换：相邻 → 近战；距离 ≥2 且有视线 → 远程魔法飞弹（命中走魔法口径 hit(this,enemy,true)）。
 * 法术标记：远程命中给目标挂 5 回合 MagicMark；仅其攻击命中并造成生命损失后判定，
 *           目标生命 <85% → 消耗并受"已损生命 × 20%"魔法伤害；<25% → 改为 40%。
 * 三连击被动：每 3 次远程攻击后，第 4 次为主飞弹 + 左右各 1 枚（35% 伤害，自动索敌）。
 *   头顶标记按"本次远程攻击期望合计"显示：普通 16（无标记）、强化 ≈27.2（>20 → 铁锤），镰刀阈值 ≥30。
 * 魔抗被动：每次受魔法伤害 roll 5~20 减免；累计 2 次后失效；脱战后 2 回合恢复。
 * 技能：召唤火/冰/电元素之一（同时最多 1 只）；召唤物存活时改为"激素给予"；
 *       召唤物死亡 → 变回召唤并进入 10 回合冷却。冷却 4、初始 2。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HormoneBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagisterSummonMark;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DwarfMagisterSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DwarfMagister extends Mob {

	/** 远程射程 */
	private static final int RANGE = 8;
	/** 棋局常量（2026-12-11） */
	public static final int CHESS_RANGE = 4;
	public static final int CHESS_HORMONE_CD = 3;
	public static final int CHESS_SUMMON_DEATH_CD = 6;
	public static final int CHESS_MAGIC_RESIST_MIN = 1;
	public static final int CHESS_MAGIC_RESIST_MAX = 3;

	public static int[] chessBoltBaseRange( int star ) {
		if (star >= 3) return new int[]{9, 24};
		if (star == 2) return new int[]{7, 18};
		return new int[]{5, 12};
	}

	public static float chessSummonRatio( int star ) {
		return star >= 3 ? 0.90f : star == 2 ? 0.70f : 0.50f;
	}

	public int chessSkillCooldownRemaining() {
		return Math.max( 0, skillCooldown );
	}

	public boolean hasChessSummonAlive() {
		return findSummon() != null;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			skillCooldown = 0; // 用户确认：开局召唤初始冷却 0 回合
			summonAlive = false;
			rangedCount = 0;
			pendingEmpowered = false;
		}
	}
	/** 远程施法耗时 */
	private static final float TIME_TO_ZAP = 1f;

	/** 远程伤害区间 */
	private static final int RANGED_MIN = 12;
	private static final int RANGED_MAX = 20;
	/** 额外飞弹伤害系数 */
	private static final float EXTRA_BOLT_MULT = 0.35f;
	/** 强化攻击周期：每 3 次远程攻击后第 4 次强化 */
	private static final int EMPOWER_CYCLE = 4;

	/** 法术标记阈值与伤害系数 */
	private static final float MARK_MID_HP = 0.85f;
	private static final float MARK_LOW_HP = 0.25f;
	private static final float MARK_MID_PCT = 0.20f;
	private static final float MARK_LOW_PCT = 0.40f;

	/** 魔抗：初始次数 / 每次减免区间 / 脱战恢复回合 */
	private static final int MAGIC_RESIST_CHARGES = 2;
	private static final int MAGIC_RESIST_MIN = 5;
	private static final int MAGIC_RESIST_MAX = 20;
	private static final int MAGIC_RESIST_RESTORE_TURNS = 2;

	/** 技能冷却：常规 4 / 初始 2 / 召唤物死亡 10 */
	private static final int SKILL_CD = 4;
	private static final int SKILL_INITIAL_CD = 2;
	private static final int SUMMON_DEATH_CD = 10;

	/** 召唤者标识：跨存档识别"自己的召唤物" */
	private long ownerId = 0L;

	/** 魔抗剩余次数 */
	private int magicResistLeft = MAGIC_RESIST_CHARGES;
	/** 脱战恢复计数 */
	private int restoreCd = 0;

	/** 技能冷却 */
	private int skillCooldown = SKILL_INITIAL_CD;
	/** 已完成的远程攻击次数 */
	private int rangedCount = 0;
	/** 上一次结算时是否存在存活召唤物 */
	private boolean summonAlive = false;

	/** 本次远程攻击是否为强化攻击（供精灵发额外弹道；瞬时） */
	private transient boolean pendingEmpowered = false;

	{
		spriteClass = DwarfMagisterSprite.class;

		HP = HT = 70;
		defenseSkill = 20;  //闪避

		EXP = 11;
		maxLvl = 26;

		ownerId = Random.Long();
	}

	//*************************** 属性 ***************************

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 7, 20 );  //近战
	}

	/** 远程魔法飞弹伤害 */
	protected int rangedDamageRoll() {
		if (chessUnit != null) {
			int[] base = chessBoltBaseRange( chessUnit.star );
			return Random.NormalIntRange( base[0], base[1] );
		}
		return Random.NormalIntRange( RANGED_MIN, RANGED_MAX );
	}

	@Override
	public int attackSkill( Char target ) {
		return 26;  //命中（远程走魔法口径翻倍）
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		return super.drRoll() + Random.NormalIntRange( 0, 17 );  //防御
	}

	@Override
	public int magicResistRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( CHESS_MAGIC_RESIST_MIN, CHESS_MAGIC_RESIST_MAX );
		}
		return super.magicResistRoll();
	}

	//*************************** 头顶均伤标记 ***************************

	/** 下一次远程攻击是否为强化攻击 */
	public boolean isNextRangedEmpowered() {
		if (chessUnit != null) return false;
		return (rangedCount + 1) % EMPOWER_CYCLE == 0;
	}

	/** 本次远程攻击的期望合计伤害（用于精灵头顶铁锤/镰刀判定）。 */
	public float avgDamage() {
		float base = (RANGED_MIN + RANGED_MAX) / 2f;  //16
		if (isNextRangedEmpowered()) {
			//主飞弹 + 左右各 35% → 16 + 2 * 16 * 0.35 = 27.2
			return base + 2f * base * EXTRA_BOLT_MULT;
		}
		return base;
	}

	/** 是否有存活索敌目标（用于头顶标记显示）。 */
	public boolean hasCombatTarget() {
		return enemy != null && enemy.isAlive();
	}

	/** 供精灵发额外弹道：本次远程攻击是否为强化攻击。 */
	public boolean isPendingEmpowered() {
		return pendingEmpowered;
	}

	//*************************** 远近切换 ***************************

	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack( enemy )) return true;
		int maxRange = chessUnit != null ? CHESS_RANGE + chessExtraReach() : RANGE;
		return Dungeon.level.distance( pos, enemy.pos ) <= maxRange
				&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		//相邻或无视线：近战
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
			pendingEmpowered = false;
			return super.doAttack( enemy );
		}

		pendingEmpowered = isNextRangedEmpowered();

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap( enemy.pos );
			return false;
		} else {
			zap();
			return true;
		}
	}

	/** 远程结算（由精灵弹道回调或直接调用；含回合消耗）。 */
	protected void zap() {
		if (chessUnit != null) {
			spendRangedAttack( TIME_TO_ZAP );
			Invisibility.dispel( this );
			Char enemy = this.enemy;
			if (enemy == null || !enemy.isAlive() || !isChessOpponent( enemy )) {
				pendingEmpowered = false;
				return;
			}
			if (hit( this, enemy, true )) {
				int dmg = rangedDamageRoll();
				dealChessSkillDamage( enemy, dmg, new Warlock.DarkBolt() );
			} else if (enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
			}
			pendingEmpowered = false;
			return;
		}

		spend( TIME_TO_ZAP );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) {
			pendingEmpowered = false;
			return;
		}

		if (hit( this, enemy, true )) {

			int dmg = rangedDamageRoll();
			enemy.damage( dmg, new Warlock.DarkBolt() );  //魔法伤害源

			//法术标记：先按命中后血量判定消耗，再刷新施加
			if (enemy.isAlive()) {
				tryTriggerMark( enemy, enemy.HP );
				if (enemy.isAlive()) {
					Buff.affect( enemy, MagicMark.class ).set( MagicMark.DURATION );
				}
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( "矮人魔导师的魔法飞弹击穿了你的防御……" );
			}

		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}

		//强化攻击：左右各 1 枚 35% 伤害飞弹（自动索敌，独立命中判定）
		if (pendingEmpowered) {
			for (int i = 0; i < 2; i++) {
				if (!enemy.isAlive()) break;
				if (hit( this, enemy, true )) {
					int extra = Math.round( rangedDamageRoll() * EXTRA_BOLT_MULT );
					enemy.damage( extra, new Warlock.DarkBolt() );
					if (enemy == Dungeon.hero && !enemy.isAlive()) {
						Dungeon.fail( this );
						GLog.n( "矮人魔导师的魔法飞弹击穿了你的防御……" );
					}
				}
			}
		}

		pendingEmpowered = false;
		rangedCount++;
	}

	/** 精灵弹道动画结束回调。 */
	public void onZapComplete() {
		zap();
		next();
	}

	//*************************** 法术标记 ***************************

	/**
	 * 判定法术标记消耗：仅在"矮人魔导师的攻击命中并造成生命损失后"由调用方触发。
	 * projectedHP = 该次命中结算后目标的预计生命值。
	 */
	private void tryTriggerMark( Char target, int projectedHP ) {
		MagicMark mark = target.buff( MagicMark.class );
		if (mark == null) return;

		float frac = projectedHP / (float) target.HT;
		float pct;
		if (frac < MARK_LOW_HP) {
			pct = MARK_LOW_PCT;
		} else if (frac < MARK_MID_HP) {
			pct = MARK_MID_PCT;
		} else {
			return;  //尚未到达阈值：保留标记
		}

		int lost = Math.max( 0, target.HT - projectedHP );
		int dmg = Math.round( lost * pct );
		mark.consume();

		if (dmg > 0 && target.isAlive()) {
			target.damage( dmg, new Warlock.DarkBolt() );  //魔法伤害
			if (target == Dungeon.hero && !target.isAlive()) {
				Dungeon.fail( this );
				GLog.n( "矮人魔导师的法术标记在你体内引爆……" );
			}
		}

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, pct > 0.3f ? "标记引爆！" : "标记引燃" );
		}
	}

	//近战命中：attackProc 先于 enemy.damage，故以"命中后推算血量"判定标记
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		if (chessUnit == null && enemy != null && enemy.isAlive() && damage > 0) {
			tryTriggerMark( enemy, Math.max( 0, enemy.HP - damage ) );
		}

		return damage;
	}

	//*************************** 魔抗被动 ***************************

	@Override
	public void damage( int dmg, Object src ) {

		if (chessUnit == null && dmg > 0 && !trueDamageFloat && magicResistLeft > 0
				&& src != null && AntiMagic.RESISTS.contains( src.getClass() )) {

			magicResistLeft--;
			dmg = Math.max( 0, dmg - Random.NormalIntRange( MAGIC_RESIST_MIN, MAGIC_RESIST_MAX ) );

			if (dmg <= 0) {
				//披风完全吸收
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, defenseVerb() );
				}
				return;
			}
		}

		super.damage( dmg, src );
	}

	//*************************** 技能：召唤 / 激素给予 ***************************

	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend( TICK );
				return true;
			}
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			boolean alive = findSummon() != null;
			if (summonAlive && !alive) {
				skillCooldown = chessRepeatCooldown(CHESS_SUMMON_DEATH_CD);
			}
			summonAlive = alive;
			if (skillCooldown > 0 && !silenced) {
				skillCooldown--;
			}
			return super.act();
		}

		boolean inCombat = enemySeen && enemy != null && enemy.isAlive();

		//魔抗：脱战后 2 回合恢复
		if (!inCombat) {
			if (magicResistLeft < MAGIC_RESIST_CHARGES) {
				if (++restoreCd >= MAGIC_RESIST_RESTORE_TURNS) {
					magicResistLeft = MAGIC_RESIST_CHARGES;
					restoreCd = 0;
				}
			} else {
				restoreCd = 0;
			}
		} else {
			restoreCd = 0;
		}

		//技能冷却（沉默 2026-12-01：主动技能冷却停表）
		if (inCombat && skillCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			skillCooldown--;
		}

		//召唤物死亡检测：变回"召唤"并进入 10 回合冷却
		boolean alive = findSummon() != null;
		if (summonAlive && !alive) {
			skillCooldown = SUMMON_DEATH_CD;
		}
		summonAlive = alive;

		return super.act();
	}

	/** 查找归属自己的存活召唤物。 */
	private Mob findSummon() {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs) {
			if (m == this || !m.isAlive()) continue;
			MagisterSummonMark mark = m.buff( MagisterSummonMark.class );
			if (mark != null && mark.ownerId() == ownerId) {
				return m;
			}
		}
		return null;
	}

	/** 技能就绪时使用：有召唤物 → 激素给予；否则 → 召唤。返回 true 表示本回合已消耗。 */
	private boolean tryUseSkill() {
		//沉默（2026-12-01）：召唤/激素属于主动技能，被沉默时封锁
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
		if (skillCooldown > 0) return false;

		Mob summon = findSummon();
		if (chessUnit != null) {
			if (summon != null) {
				// 激素涌动：发射激光恢复召唤物 10 点生命并施加 2 回合激素涌动，冷却 3 回合
				if (sprite != null && sprite.parent != null && summon.sprite != null
						&& (sprite.visible || summon.sprite.visible)) {
					sprite.parent.add( new com.shatteredpixel.shatteredpixeldungeon.effects.Beam.HealthRay(
							sprite.center(), summon.sprite.center() ) );
				}
				summon.healFrom(HormoneBuff.HEAL, this);
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport( this, summon, HormoneBuff.HEAL, true );
				Buff.affect( summon, HormoneBuff.class ).set( HormoneBuff.DURATION );
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.POSITIVE, "激素涌动" );
				}
				skillCooldown = chessCastCooldown(CHESS_HORMONE_CD);
				spend( TICK );
				return true;
			}

			int cell = findChessSummonCell();
			if (cell == -1) return false;
			int[] elemKinds = {20, 33, 34}; // 火焰 / 冰霜 / 电光元素
			int elemKind = elemKinds[Random.Int( elemKinds.length )];
			com.shatteredpixel.shatteredpixeldungeon.ChessUnit su =
					new com.shatteredpixel.shatteredpixeldungeon.ChessUnit( elemKind, 4, chessUnit.side );
			su.star = Math.max( 1, Math.min( 3, chessUnit.star ) );
			su.recomputeStats();
			float ratio = chessSummonRatio( su.star );
			su.maxHp = su.hp = Math.max( 1, Math.round( su.maxHp * ratio ) );
			su.attackMin = Math.max( 1, Math.round( su.attackMin * ratio ) );
			su.attackMax = Math.max( su.attackMin, Math.round( su.attackMax * ratio ) );
			su.attack = su.attackMax;
			su.skillMin = Math.max( 1, Math.round( su.skillMin * ratio ) );
			su.skillMax = Math.max( su.skillMin, Math.round( su.skillMax * ratio ) );
			int golemDolls = chessUnit.kit.count( com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.STONE_GOLEM_DOLL );
			if (golemDolls > 0) {
				float dollMult = 1f + 0.15f * golemDolls;
				su.maxHp = su.hp = Math.max( 1, Math.round( su.maxHp * dollMult ) );
				su.attackMin = Math.max( 1, Math.round( su.attackMin * dollMult ) );
				su.attackMax = Math.max( su.attackMin, Math.round( su.attackMax * dollMult ) );
				su.attack = su.attackMax;
			}
			su.owner = chessUnit;

			Mob elemental = com.shatteredpixel.shatteredpixeldungeon.ChessUnit.createMob( elemKind );
			elemental.makeChessUnit( su );
			elemental.chessSummon = true;
			elemental.chessAffixApplied = true;
			elemental.dueling = dueling;
			elemental.state = elemental.HUNTING;
			elemental.pos = cell;
			GameScene.add( elemental, 0.5f );
			Dungeon.level.occupyCell( elemental );
			Buff.affect( elemental, MagisterSummonMark.class ).setOwner( ownerId );
			if (elemental.sprite != null) {
				elemental.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
			}
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.WARNING, "元素召唤" );
			}
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			skillCooldown = chessCastCooldown(CHESS_HORMONE_CD);
			summonAlive = true;
			spend( TICK );
			return true;
		}

		if (summon != null) {
			//激素给予
			HormoneBuff.applyTo( summon );
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, "激素给予" );
			}
			skillCooldown = SKILL_CD;
			spend( TICK );
			return true;
		}

		//召唤
		int cell = findSummonCell();
		if (cell == -1) return false;

		Mob elemental = randomElemental();
		elemental.pos = cell;
		GameScene.add( elemental );
		Dungeon.level.occupyCell( elemental );
		Buff.affect( elemental, MagisterSummonMark.class ).setOwner( ownerId );

		if (elemental.sprite != null) {
			elemental.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "元素召唤" );
		}
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );

		skillCooldown = SKILL_CD;
		summonAlive = true;
		spend( TICK );
		return true;
	}

	private Mob randomElemental() {
		switch (Random.Int( 3 )) {
			case 0:  return new Elemental.FireElemental();
			case 1:  return new Elemental.FrostElemental();
			default: return new Elemental.ShockElemental();
		}
	}

	/** 在自身周围 1~3 圈内寻找可站空格。 */
	private int findSummonCell() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w;
		int cy = pos / w;

		for (int r = 1; r <= 3; r++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					int nx = cx + dx, ny = cy + dy;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int cell = ny * w + nx;
					if (Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell]
							&& Actor.findChar( cell ) == null) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	/** 棋局召唤落点：仅限棋盘战斗格（避免召到备战席或商店列）。 */
	private int findChessSummonCell() {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w;
		int cy = pos / w;
		for (int r = 1; r <= 3; r++) {
			for (int dy = -r; dy <= r; dy++) {
				for (int dx = -r; dx <= r; dx++) {
					if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
					int nx = cx + dx, ny = cy + dy;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int cell = ny * w + nx;
					if (!com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell( cell )) continue;
					if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && Actor.findChar( cell ) == null) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	//技能介入：敌人可见且技能就绪时优先施法，否则正常行动
	public class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV && enemy != null && enemy.isAlive() && tryUseSkill()) {
				return true;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//*************************** 文案 ***************************

	@Override
	public String name() {
		return "矮人魔导师";
	}

	@Override
	public String description() {
		return "矮人们的大法师，其主导了元素魔物的复活，他能够给你致命的标记\n"
				+ "同时召唤随机元素进行战斗，同时他的披风还对魔法有一定的抗性\n"
				+ "随着魔法伤害的增加他的披风会被进一步的削弱\n"
				+ "唯一的好消息是他近战非常弱";
	}

	//*************************** 持久化 ***************************

	private static final String OWNER_ID     = "owner_id";
	private static final String MAGIC_RESIST = "magic_resist";
	private static final String RESTORE_CD   = "restore_cd";
	private static final String SKILL_CD_KEY = "skill_cd";
	private static final String RANGED_COUNT = "ranged_count";
	private static final String SUMMON_ALIVE = "summon_alive";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNER_ID, ownerId );
		bundle.put( MAGIC_RESIST, magicResistLeft );
		bundle.put( RESTORE_CD, restoreCd );
		bundle.put( SKILL_CD_KEY, skillCooldown );
		bundle.put( RANGED_COUNT, rangedCount );
		bundle.put( SUMMON_ALIVE, summonAlive );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );

		if (bundle.contains( OWNER_ID )) {
			ownerId = bundle.getLong( OWNER_ID );
		}
		if (bundle.contains( MAGIC_RESIST )) {
			magicResistLeft = bundle.getInt( MAGIC_RESIST );
		}
		if (bundle.contains( RESTORE_CD )) {
			restoreCd = bundle.getInt( RESTORE_CD );
		}
		if (bundle.contains( SKILL_CD_KEY )) {
			skillCooldown = bundle.getInt( SKILL_CD_KEY );
		}
		if (bundle.contains( RANGED_COUNT )) {
			rangedCount = bundle.getInt( RANGED_COUNT );
		}
		if (bundle.contains( SUMMON_ALIVE )) {
			summonAlive = bundle.getBoolean( SUMMON_ALIVE );
		}
	}
}
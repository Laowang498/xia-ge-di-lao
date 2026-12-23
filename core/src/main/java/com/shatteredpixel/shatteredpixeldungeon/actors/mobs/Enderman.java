/*
 * 末影人（Enderman）—— 2026-11-20 玩家口径新增稀有怪
 *
 * 数值（玩家原始口径，未做任何调整）：
 *   血量 140 / 攻击 10~40 / 命中 32 / 闪避 45 / 防御 2~3 / 移速 2 / 经验 8
 *
 * 行为要点：
 *   1) 中立：连续 10 回合处于玩家视野内，或受到任意单位伤害 → 转敌对；
 *   2) 远程免疫：受到投掷/弹道（MissileWeapon / 弓）物理攻击时必定闪避（仅冒"闪避"飘字），
 *      并立刻传送到距自身 2~4 格的可通行格；
 *   3) 濒死闪避：单次即将受到 > 自身最大生命值 80%（绝命精英 50%）的物理伤害时，
 *      闪避该伤害并立刻传送一次；每场战斗限 1 次（绝命精英 3 次）；
 *   4) 近战后标记自身周围 2~4 格的可通行格，下回合行为改为传送过去；
 *   5) 传送到玩家看不见的位置后仇恨残留 6 回合（期间可被其它单位转移仇恨）；
 *   6) 绝命精英：获得主动技能「背刺袭击」——玩家 1 格外时标记玩家附近 1 格可通行格，
 *      下回合传送到该格并攻击玩家一次，命中则追加该目标 12% 最大生命值的魔法伤害；
 *      冷却 8 回合，初始冷却 3 回合。
 *
 * 受控/束缚/无法移动时不可传送、不可使用濒死闪避。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.EndermanWaveFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EndermanSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Enderman extends Mob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	// ==================== 数值常量 ====================

	/** 闪现符石首次掉落概率。 */
	public static final float FIRST_STONE_CHANCE = 0.5f;
	/** 每掉落一次，后续概率递减 10%。 */
	public static final float STONE_CHANCE_STEP = 0.1f;
	/** 掉落概率下限。 */
	public static final float MIN_STONE_CHANCE = 0.01f;

	/** 连续被玩家看到多少回合后转为敌对。 */
	public static final int SIGHT_TURNS_TO_HOSTILE = 10;

	/** 传送落点距离范围（格）。 */
	public static final int TELEPORT_MIN_DIST = 2;
	public static final int TELEPORT_MAX_DIST = 4;

	/** 传送到玩家不可见处后，仇恨残留回合数。 */
	public static final int HATE_RESIDUAL_TURNS = 6;

	/** 濒死闪避阈值（占最大生命值比例）：普通 / 绝命精英。 */
	public static final float DODGE_THRESHOLD = 0.8f;
	public static final float DODGE_THRESHOLD_ELITE = 0.5f;

	/** 濒死闪避次数（每场战斗）：普通 / 绝命精英。 */
	public static final int DODGE_CHARGES = 1;
	public static final int DODGE_CHARGES_ELITE = 3;

	/** 主动技能「背刺袭击」冷却回合数 / 初始冷却回合数。 */
	public static final float BACKSTAB_CD = 8f;
	public static final float BACKSTAB_INITIAL_CD = 3f;
	/** 背刺追加的魔法伤害 = 目标最大生命值的比例。 */
	public static final float BACKSTAB_HP_PCT = 0.12f;

	{
		spriteClass = EndermanSprite.class;

		HP = HT = 140;
		defenseSkill = 45;		//闪避 45
		EXP = 8;
		viewDistance = 8;
		baseSpeed = 2;			//移速 2

		//中立怪：默认不索敌、不主动攻击
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	// ==================== 运行时状态 ====================

	/** 连续被玩家看到的回合数（中立判定）。 */
	private int sightTurns = 0;

	/** 濒死闪避剩余次数（每场战斗）。 */
	private int dodgeCharges = DODGE_CHARGES;

	/** 濒死闪避阈值（占最大生命值比例）。 */
	private float dodgeThreshold = DODGE_THRESHOLD;

	/** 仇恨残留剩余回合数（>0 时即便看不见玩家也继续锁定）。 */
	private int hateTurns = 0;

	/** 仇恨目标（残留期间锁定的单位）。 */
	private Char hateTarget = null;

	/** 待传送落点（-1 = 无）。 */
	private int teleportCell = -1;

	/** 近战攻击后标记的传送落点（-1 = 无）。 */
	private int markedCell = -1;

	/** 背刺技能：冷却剩余回合。 */
	private float backstabCd = BACKSTAB_INITIAL_CD;

	/** 背刺技能：标记格（-1 = 无）。 */
	private int backstabCell = -1;

	/** 背刺技能：标记已就绪，下回合传送并攻击。 */
	private boolean backstabArmed = false;

	/** 背刺技能：本次攻击为背刺（等待动画结算）。 */
	private boolean backstabActive = false;

	/** 背刺技能：本次背刺命中（由 attackProc 记录）。 */
	private boolean backstabHit = false;

	// ==================== 基础属性 ====================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 10, 40 );
	}

	@Override
	public int[] displayDamageRange() {
		return new int[]{ 10, 40 };
	}

	@Override
	public int attackSkill( Char target ) {
		return 32;	//命中 32
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 2, 3 );	//防御 2~3
	}

	@Override
	public int[] displayDefenseRange() {
		return new int[]{ 2, 3 };
	}

	// ==================== 中立 → 敌对 ====================

	/**
	 * 中立但可被玩家主动攻击：点击末影人 = 攻击。
	 * 默认 Mob 实现对非敌对阵营返回 true，点击只会"交互/换位"，导致打不到它
	 * （与火鸡/角羊/巨剑守卫同口径）。
	 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	/** 转为敌对（src 为伤害来源或仇恨目标）。 */
	public void becomeHostile( Object src ) {
		if (alignment == Alignment.ENEMY) return;

		alignment = Alignment.ENEMY;
		if (src instanceof Char) {
			aggro( (Char) src );
		}
		state = HUNTING;
		if (sprite != null) sprite.showAlert();
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (!isAlive()) {
			super.damage( dmg, src );
			return;
		}

		if (alignment == Alignment.NEUTRAL) {
			//受到任意单位伤害 → 转敌对
			becomeHostile( src );
		}

		//仇恨残留期间被其它单位攻击 → 仇恨转移
		if (hateTurns > 0 && src instanceof Char && src != hateTarget && src != this) {
			hateTarget = (Char) src;
			hateTurns = HATE_RESIDUAL_TURNS;
		}

		super.damage( dmg, src );
	}

	@Override
	public boolean add( Buff buff ) {
		if (alignment == Alignment.NEUTRAL && buff != null && buff.type == Buff.buffType.NEGATIVE) {
			becomeHostile( null );
		}
		return super.add( buff );
	}

	// ==================== 战斗结算钩子 ====================

	/**
	 * 远程（投掷/弹道）物理攻击免疫：只冒"闪避"飘字，伤害完全归零，
	 * 并立刻传送到距自身 2~4 格的可通行格。
	 */
	@Override
	public boolean trySpecialDodge( Char attacker ) {
		if (!isAlive() || isControlled()) return false;
		if (!isRangedPhysicalAttacker( attacker )) return false;

		scheduleEscapeTeleport();
		return true;
	}

	/**
	 * 濒死闪避：单次即将受到 > 阈值×最大生命值的物理伤害时闪避该伤害并立刻传送一次。
	 * 每场战斗限用次数（普通 1 次 / 绝命精英 3 次）。
	 */
	@Override
	public int defenseProc( Char enemy, int damage ) {
		if (damage > 0 && dodgeCharges > 0 && !isControlled() && enemy != null) {
			if (damage > HT * dodgeThreshold) {
				dodgeCharges--;
				//冒"闪避"飘字 + 免除本次伤害
				if (sprite != null) {
					sprite.showStatus( CharSprite.POSITIVE, defenseVerb() );
				}
				scheduleEscapeTeleport();
				return 0;
			}
		}
		return super.defenseProc( enemy, damage );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		//背刺命中标记（attackProc 只在命中时触发）
		if (backstabActive && enemy != null && enemy.isAlive()) {
			backstabHit = true;
		}
		return damage;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		boolean wasBackstab = backstabActive;
		boolean result = super.doAttack( enemy );
		if (wasBackstab && result) {
			//无精灵分支（伤害已同步结算）：直接补背刺追加伤害
			backstabActive = false;
			if (backstabHit) {
				backstabHit = false;
				applyBackstabBonus( enemy );
			}
		}
		return result;
	}

	@Override
	public void onAttackComplete() {
		boolean wasBackstab = backstabActive;

		//结算本次攻击（attackProc 在此期间记录背刺命中）
		super.onAttackComplete();

		if (wasBackstab) {
			backstabActive = false;
			boolean hit = backstabHit;
			backstabHit = false;
			if (hit) {
				applyBackstabBonus( enemy );
			}
		}

		//近战攻击后：标记自身周围 2~4 格的可通行格，下回合行为改为传送过去
		markedCell = pickApproachCell();
		if (markedCell >= 0) {
			GameScene.targetedCell( markedCell, 1f );
		}
	}

	// ==================== 回合行动 ====================

	@Override
	protected boolean act() {

		if (!isAlive()) return true;

		// ---- 中立：连续被玩家看到超过 10 回合 → 转敌对 ----
		if (alignment == Alignment.NEUTRAL) {
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sightTurns++;
				if (sightTurns > SIGHT_TURNS_TO_HOSTILE) {
					becomeHostile( Dungeon.hero );
				}
			} else {
				sightTurns = 0;
			}
		}

		//沉默（2026-12-01）：背刺袭击属于主动技能；冷却停表，已标记待执行的背刺立即作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			cancelBackstab();
		}

		boolean controlled = isControlled();

		if (!controlled) {
			if (hateTurns > 0) hateTurns--;

			// ---- 紧急传送（远程免疫 / 濒死闪避触发） ----
			if (teleportCell >= 0) {
				int cell = teleportCell;
				teleportCell = -1;
				if (doTeleport( cell )) {
					spend( attackDelay() );
					return true;
				}
			}

			// ---- 背刺袭击（绝命精英） ----
			if (backstabArmed) {
				backstabArmed = false;
				int cell = backstabCell;
				backstabCell = -1;
				if (doTeleport( cell )) {
					Char tgt = Dungeon.hero;
					if (tgt != null && tgt.isAlive() && Dungeon.level.adjacent( pos, tgt.pos )) {
						enemy = tgt;
						target = tgt.pos;
						backstabActive = true;
						return doAttack( tgt );
					}
					spend( attackDelay() );
					return true;
				}
			}

			// ---- 背刺冷却与发动 ----
			if (eliteBoosted && !silenced) {
				if (backstabCd > 0f) {
					backstabCd = Math.max( 0f, backstabCd - TICK );
				} else if (!backstabArmed) {
					tryStartBackstab();
				}
			}

			// ---- 近战标记格：下回合行为改为传送过去 ----
			if (markedCell >= 0) {
				int cell = markedCell;
				markedCell = -1;
				if (doTeleport( cell )) {
					spend( attackDelay() );
					return true;
				}
			}
		}

		// ---- 仇恨残留：继续锁定仇恨目标 ----
		if (hateTurns > 0 && hateTarget != null && hateTarget.isAlive()) {
			enemy = hateTarget;
			target = hateTarget.pos;
		}

		return super.act();
	}

	@Override
	protected Char chooseEnemy() {
		//仇恨残留期间：即便看不见也继续追猎
		if (hateTurns > 0 && hateTarget != null && hateTarget.isAlive()) {
			state = HUNTING;
			return hateTarget;
		}
		return super.chooseEnemy();
	}

	// ==================== 主动技能「背刺袭击」 ====================

	/** 尝试发动背刺袭击（绝命精英专属）。 */
	private void tryStartBackstab() {
		Char tgt = Dungeon.hero;
		if (tgt == null || !tgt.isAlive()) return;
		//「在玩家 1 格外时使用」= 与玩家距离 >= 2 格
		if (Dungeon.level.distance( pos, tgt.pos ) < 2) return;

		int cell = pickBackstabCell( tgt.pos );
		if (cell < 0) return;

		backstabCell = cell;
		backstabArmed = true;
		backstabCd = BACKSTAB_CD;

		//标记 + 紫色粒子
		GameScene.targetedCell( cell, 1f );
		CellEmitter.get( cell ).burst( PurpleParticle.BURST, 10 );
	}

	/** 沉默打断：作废已标记、尚未传送执行的背刺（冷却值保留，不返还）。 */
	private void cancelBackstab() {
		if (!backstabArmed && backstabCell < 0) return;
		backstabArmed = false;
		backstabCell = -1;
	}

	@Override
	public void interruptChargingSkill() {
		cancelBackstab();
	}

	/** 玩家附近 1 格内的可通行格（优先玩家所在格）。 */
	private int pickBackstabCell( int heroPos ) {

		if (canStandOn( heroPos )) return heroPos;
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = heroPos + i;
			if (canStandOn( c )) candidates.add( c );
		}
		if (candidates.isEmpty()) return -1;
		return candidates.get( Random.Int( candidates.size() ) );
	}

	/** 背刺命中后的追加魔法伤害：目标最大生命值的 12%。 */
	private void applyBackstabBonus( Char target ) {
		if (target == null || !target.isAlive()) return;
		int extra = Math.max( 1, Math.round( target.HT * BACKSTAB_HP_PCT ) );
		target.damage( extra, this );
		if (target.sprite != null) {
			target.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "backstab_bonus" ) );
		}
	}

	// ==================== 传送 ====================

	/** 触发紧急传送（远程免疫 / 濒死闪避）：下一次行动立刻传送。 */
	private void scheduleEscapeTeleport() {
		if (teleportCell >= 0) return;
		int cell = pickEscapeCell();
		if (cell >= 0) {
			teleportCell = cell;
		}
	}

	/** 立刻传送到指定格（返回是否真正位移）。 */
	private boolean doTeleport( int cell ) {
		if (!isAlive() || isControlled()) return false;
		if (cell < 0 || !canStandOn( cell )) return false;

		int from = pos;
		ScrollOfTeleportation.appear( this, cell );

		//圆形攻击波：在末影人本体所在格产生
		EndermanWaveFx.show( cell );
		CellEmitter.get( cell ).burst( PurpleParticle.BURST, 6 );

		//传送到玩家看不见的位置 → 仇恨残留 6 回合
		if (Dungeon.level != null && !Dungeon.level.heroFOV[cell]) {
			hateTurns = HATE_RESIDUAL_TURNS;
			if (hateTarget == null && Dungeon.hero != null && Dungeon.hero.isAlive()) {
				hateTarget = Dungeon.hero;
			}
		}

		if (sprite != null && sprite instanceof EndermanSprite) {
			((EndermanSprite) sprite).playTeleport();
		}

		return from != cell;
	}

	/** 传送落点：距自身 2~4 格的可通行格，优先玩家看不见的位置。 */
	private int pickEscapeCell() {
		ArrayList<Integer> all = new ArrayList<>();
		ArrayList<Integer> unseen = new ArrayList<>();

		for (int c = 0; c < Dungeon.level.length(); c++) {
			int d = Dungeon.level.distance( pos, c );
			if (d < TELEPORT_MIN_DIST || d > TELEPORT_MAX_DIST) continue;
			if (!canStandOn( c )) continue;
			all.add( c );
			if (Dungeon.level.heroFOV[c]) continue;
			unseen.add( c );
		}

		ArrayList<Integer> pool = unseen.isEmpty() ? all : unseen;
		if (pool.isEmpty()) return -1;
		return pool.get( Random.Int( pool.size() ) );
	}

	/** 近战标记落点：距自身 2~4 格的可通行格，优先靠近玩家。 */
	private int pickApproachCell() {
		int bestDist = Integer.MAX_VALUE;
		ArrayList<Integer> ties = new ArrayList<>();

		for (int c = 0; c < Dungeon.level.length(); c++) {
			int d = Dungeon.level.distance( pos, c );
			if (d < TELEPORT_MIN_DIST || d > TELEPORT_MAX_DIST) continue;
			if (!canStandOn( c )) continue;
			int toHero = Dungeon.hero != null ? Dungeon.level.distance( c, Dungeon.hero.pos ) : 0;
			if (toHero < bestDist) {
				bestDist = toHero;
				ties.clear();
				ties.add( c );
			} else if (toHero == bestDist) {
				ties.add( c );
			}
		}

		if (ties.isEmpty()) return -1;
		return ties.get( Random.Int( ties.size() ) );
	}

	/** 可站立：可通行 + 非悬崖 + 无单位。 */
	private boolean canStandOn( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.pit[cell]
				&& Actor.findChar( cell ) == null;
	}

	// ==================== 工具 ====================

	/**
	 * 是否为投掷/弹道物理攻击。
	 * 判定口径与「反弹射物护甲」一致：英雄必须处于<b>投掷/射击瞬间</b>（thrownWeapon 非空）
	 * 且投掷物是 MissileWeapon（投掷武器 / 弓箭 / 精灵箭）才算远程；
	 * 仅「装备着投掷武器但用近战砍人」不算远程。
	 */
	private static boolean isRangedPhysicalAttacker( Char attacker ) {
		if (attacker == null) return false;
		if (attacker instanceof Hero) {
			Hero h = (Hero) attacker;
			if (h.belongings == null) return false;
			//投掷/射击瞬间：thrownWeapon 即本次发射的投掷物 / 箭矢
			KindOfWeapon thrown = h.belongings.thrownWeapon;
			return thrown instanceof MissileWeapon;
		}
		return false;
	}

	/** 受控/束缚/无法移动：不可传送、不可使用濒死闪避。 */
	private boolean isControlled() {
		if (buff( Paralysis.class ) != null
				|| buff( Frost.class ) != null || buff( Roots.class ) != null
				|| buff( Sleep.class ) != null || buff( MagicalSleep.class ) != null
				|| buff( Charm.class ) != null || buff( Terror.class ) != null
				|| buff( Vertigo.class ) != null || buff( Daze.class ) != null
				|| buff( Dread.class ) != null) {
			return true;
		}
		return Dungeon.hero != null
				&& Dungeon.hero.buff( Swiftthistle.TimeBubble.class ) != null;
	}

	// ==================== 精英强化 / 掉落 ====================

	@Override
	protected void onEliteBoost() {
		//绝命精英：濒死闪避强化为 3 次、阈值 50%
		dodgeCharges = DODGE_CHARGES_ELITE;
		dodgeThreshold = DODGE_THRESHOLD_ELITE;
		backstabCd = BACKSTAB_INITIAL_CD;
	}

	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		//闪现符石：首次 50%，每次掉落后后续概率 -10%（最低 1%）
		float chance = Math.max( MIN_STONE_CHANCE,
				FIRST_STONE_CHANCE - STONE_CHANCE_STEP * Dungeon.endermanStonesDropped );
		if (Random.Float() < chance) {
			Dungeon.endermanStonesDropped++;
			if (Dungeon.level != null) {
				Dungeon.level.drop( new StoneOfBlink(), pos ).sprite.drop();
			}
		}
	}

	// ==================== 存档 ====================

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( "sightTurns", sightTurns );
		bundle.put( "dodgeCharges", dodgeCharges );
		bundle.put( "dodgeThreshold", dodgeThreshold );
		bundle.put( "hateTurns", hateTurns );
		bundle.put( "hateTargetPos", hateTarget != null ? hateTarget.pos : -1 );
		bundle.put( "teleportCell", teleportCell );
		bundle.put( "markedCell", markedCell );
		bundle.put( "backstabCd", backstabCd );
		bundle.put( "backstabCell", backstabCell );
		bundle.put( "backstabArmed", backstabArmed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		sightTurns = bundle.getInt( "sightTurns" );
		dodgeCharges = bundle.getInt( "dodgeCharges" );
		dodgeThreshold = bundle.getFloat( "dodgeThreshold" );
		hateTurns = bundle.getInt( "hateTurns" );
		teleportCell = bundle.getInt( "teleportCell" );
		markedCell = bundle.getInt( "markedCell" );
		backstabCd = bundle.getFloat( "backstabCd" );
		backstabCell = bundle.getInt( "backstabCell" );
		backstabArmed = bundle.getBoolean( "backstabArmed" );

		int hateTargetPos = bundle.getInt( "hateTargetPos" );
		hateTarget = hateTargetPos >= 0 ? Actor.findChar( hateTargetPos ) : null;
		backstabActive = false;
		backstabHit = false;
	}
}

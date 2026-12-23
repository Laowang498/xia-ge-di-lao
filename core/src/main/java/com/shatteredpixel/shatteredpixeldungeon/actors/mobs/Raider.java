/*
 * 繁花/战火世界（17~19层）新基础怪：劫掠者（Raider）。
 * 属性：HP80 / 攻12~32 / 防0~19 / 命中32 / 闪避20 / 经验11。掉落：10% 随机匕首类武器。
 * 特性1 隐身：与目标距离 ≥3 格（2格外）时进入隐身（Invisibility）；隐身期间每回合恢复 5 点生命。
 * 特性2 锁定突袭：目标进入 3 格 → 锁定（目标格出现十字型标记），下回合无视距离瞬移到目标相邻空格
 *   并自动攻击一次：必定命中，且造成 15% 已损生命值的额外真实伤害；
 *   若目标是召唤物（玩家阵营召唤单位，宠物不算）则改为 50% 最大生命值的真实伤害。
 * 特性3 逃跑：攻击 4 次后 或 血量 <30% → 标记 4 格外的一处空地，下回合瞬移过去并重新隐身。
 * 特性4 控制打断：标记/瞬移期间被束缚、麻痹、眩晕、冰冻等控制 → 取消本次标记行动。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CrossMark;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RaiderSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Raider extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	@Override
	public void advanceChessOpening(int turns) {
		chessStealthCd = Math.max(0, chessStealthCd - turns);
	}

	{
		spriteClass = RaiderSprite.class;

		HP = HT = 80;
		EXP = 11;
		maxLvl = 24; //与同层段（16~19）兄弟单位一致（巨剑守卫24 / 黑暗机器人22）

		//10% 随机匕首类武器
		lootChance = 0.1f;
	}

	/** 隐身触发距离（2 格外 = ≥3 格） */
	public static final int STEALTH_DIST = 3;
	/** 锁定距离（目标进入 3 格） */
	public static final int LOCK_DIST = 3;
	/** 逃跑落点距目标的最小距离 */
	public static final int ESCAPE_DIST = 4;
	/** 突袭额外真伤：15% 已损生命 */
	public static final float EXTRA_TRUE_DMG = 0.15f;
	/** 对召唤物：50% 最大生命真伤 */
	public static final float SUMMON_TRUE_DMG = 0.5f;
	/** 隐身每回合回血 */
	public static final int STEALTH_REGEN = 5;
	/** 攻击多少次后触发逃跑 */
	public static final int ATTACKS_BEFORE_ESCAPE = 4;
	/** 血量低于 30% 触发逃跑 */
	public static final float LOW_HP_ESCAPE = 0.3f;
	/** 逃跑后的冷却回合（避免原地反复瞬移） */
	public static final int ESCAPE_COOLDOWN = 6;

	// ---------------- 棋局常量与状态（2026-12-11） ----------------
	public static final int CHESS_STEALTH_CD = 5;
	public static final int CHESS_STEALTH_TURNS = 2;

	private int chessStealthCd = CHESS_STEALTH_CD;
	private transient int pendingChessAmbushExtra = 0;

	public int chessStealthCooldownRemaining() {
		return Math.max( 0, chessStealthCd );
	}

	public static int chessAmbushBonusPct( int star ) {
		return star >= 3 ? 60 : star == 2 ? 35 : 20;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			chessStealthCd = CHESS_STEALTH_CD;
			attackCount = 0;
			leapTargetId = -1;
			escapePending = false;
			escapeCell = -1;
			stealth = false;
		}
	}

	/** 激活棋局「隐匿」：隐身 2 回合 + 破隐额外增伤标记。 */
	private void activateChessStealth() {
		Buff.prolong( this, Invisibility.class, CHESS_STEALTH_TURNS );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.RaiderAmbush ambush =
				Buff.prolong( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.RaiderAmbush.class,
						CHESS_STEALTH_TURNS );
		if (ambush != null && chessUnit != null) {
			ambush.setStar( chessUnit.star );
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.POSITIVE, "隐匿" );
		}
	}

	/** 独立掷一次棋局敌方防御值（供「隐匿」额外伤害计算两次敌人防御使用）。 */
	public int rollChessEnemyDefense( Char target ) {
		if (target == null) return 0;
		int dr = Math.max( 0, target.drRoll() );
		com.shatteredpixel.shatteredpixeldungeon.ChessKit defKit =
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( target );
		if (defKit != null && target instanceof Mob) {
			dr += defKit.armor( (Mob) target, true );
		}
		com.shatteredpixel.shatteredpixeldungeon.ChessKit atkKit =
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
		if (atkKit != null && atkKit.has( com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.QINGGANG_SWORD )) {
			dr = Math.max( 0, Math.round( dr * 0.5f ) );
		}
		return dr;
	}

	/** 计算「隐匿」破隐额外伤害（原始值按 2 次独立防御掷点逐次扣减）。 */
	public int computeChessAmbushExtra( int rawExtra, Char target ) {
		if (rawExtra <= 0) return 0;
		int d1 = rollChessEnemyDefense( target );
		int d2 = rollChessEnemyDefense( target );
		return Math.max( 0, rawExtra - d1 - d2 );
	}

	//本局累计攻击次数（触发逃跑后清零）
	private int attackCount = 0;
	//锁定目标 id（-1 = 未锁定）；下回合瞬移突袭
	private int leapTargetId = -1;
	//逃跑标记：目标空地
	private boolean escapePending = false;
	private int escapeCell = -1;
	//是否处于隐身
	private boolean stealth = false;
	//逃跑冷却（回合）：瞬移脱战后短时间内不再触发逃跑，避免原地反复瞬移
	private int escapeCooldown = 0;
	//十字标记（瞬态，不入存档；读档后由 act() 重新触发）
	private transient CrossMark mark = null;

	// ---------------- 属性 ----------------

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 12, 32 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 32;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 20;
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		return super.drRoll() + Random.NormalIntRange( 0, 19 );
	}

	@Override
	public void die( Object cause ) {
		removeMark();
		super.die( cause );
	}

	//普通攻击计数（用于逃跑触发）；棋局用于结算破隐双防御额外伤害及 3★ 击杀刷新隐匿
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (chessUnit != null) {
			pendingChessAmbushExtra = 0;
			boolean connected = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
			int extra = pendingChessAmbushExtra;
			pendingChessAmbushExtra = 0;
			if (connected && extra > 0 && enemy != null && enemy.isAlive() && isChessOpponent( enemy )) {
				int hpBefore = enemy.HP;
				if (enemy instanceof Mob) {
					com.shatteredpixel.shatteredpixeldungeon.ChessKit.recordCombatDamage( this, (Mob) enemy );
					com.shatteredpixel.shatteredpixeldungeon.ChessStats.noteRaw(
							(Mob) enemy, extra, com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.PHYSICAL );
				}
				Char prev = enemy.lastHitAttacker;
				enemy.lastHitAttacker = this;
				try {
					enemy.damage( extra, this );
				} finally {
					enemy.lastHitAttacker = prev == this ? null : prev;
				}
				com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
						com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
				if (kit != null) {
					int lost = Math.max( 0, hpBefore - Math.max( 0, enemy.HP ) );
					kit.lifeSteal( this, lost );
				}
			}
			// 3★ 击杀敌人立刻触发隐匿效果（不消耗回合）
			if (connected && chessUnit.star >= 3 && isAlive() && enemy != null && !enemy.isAlive()) {
				activateChessStealth();
			}
			return connected;
		}
		boolean connected = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (connected) attackCount++;
		return connected;
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (chessUnit != null && enemy != null && damage > 0) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.RaiderAmbush ambush =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.RaiderAmbush.class );
			if (ambush != null) {
				float ratio = ambush.bonusRatio();
				ambush.detach();
				Invisibility.dispel( this );
				int rawExtra = Math.max( 1, Math.round( damage * ratio ) );
				pendingChessAmbushExtra = computeChessAmbushExtra( rawExtra, enemy );
			}
		}
		return damage;
	}

	// ---------------- 主循环 ----------------

	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend( TICK );
				return true;
			}
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			if (chessStealthCd > 0 && !silenced) {
				chessStealthCd--;
			}
			if (chessStealthCd <= 0 && !silenced
					&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.RaiderAmbush.class ) == null) {
				chessStealthCd = chessCastCooldown(CHESS_STEALTH_CD);
				activateChessStealth();
				spend( TICK );
				return true;
			}
			return super.act();
		}
		//1) 控制打断：锁定/逃跑标记期间被控制 → 取消本次标记行动
		if ((leapTargetId != -1 || escapePending) && controlled()) {
			cancelMarks();
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "interrupted" ) );
			}
		}

		//1.5) 沉默（2026-12-01）：锁定突袭/逃跑都属于主动技能，预警中的标记立即作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced && (leapTargetId != -1 || escapePending)) {
			cancelMarks();
		}

		//2) 执行锁定突袭（目标失效/无落点时取消并正常消耗一回合，绝不空返回）
		if (leapTargetId != -1) {
			if (!doLeapAttack()) {
				spend( TICK );
			}
			return true;
		}

		//3) 执行逃跑
		if (escapePending) {
			doEscape();
			return true;
		}

		//4) 隐身维护 + 隐身回血
		updateStealth();

		//5) 逃跑冷却递减（沉默：停表）
		if (escapeCooldown > 0 && !silenced) escapeCooldown--;

		//6) 触发新的逃跑 / 锁定
		Char e = enemy;
		if (e != null && e.isAlive() && enemySeen && !silenced) {
			int dist = Dungeon.level.distance( pos, e.pos );

			//逃跑优先：攻击满 4 次，或被贴身压制（≤2格）且血量 <30%；冷却中不再触发
			boolean wantEscape = escapeCooldown <= 0
					&& (attackCount >= ATTACKS_BEFORE_ESCAPE
						|| (HP < HT * LOW_HP_ESCAPE && dist <= 2));
			if (wantEscape) {
				int cell = findEscapeCell( e.pos );
				if (cell != -1) {
					escapePending = true;
					escapeCell = cell;
					placeMark( cell );
				}
			//锁定突袭：发现目标在 3 格内且尚未贴身（贴身改用普通攻击，避免每回合白嫖真伤）
			} else if (dist > 1 && dist <= LOCK_DIST) {
				leapTargetId = e.id();
				placeMark( e.pos );
			}
		}

		return super.act();
	}

	// ---------------- 隐身 ----------------

	private void updateStealth() {
		Char e = enemy;
		boolean shouldHide = (e == null || !e.isAlive()
				|| Dungeon.level.distance( pos, e.pos ) >= STEALTH_DIST);

		if (shouldHide) {
			stealth = true;
			if (buff( Invisibility.class ) == null) {
				Buff.affect( this, Invisibility.class, 5f );
			}
			//隐身期间每回合恢复 5 点生命
			if (HP < HT) {
				HP = Math.min( HT, HP + STEALTH_REGEN );
			}
		} else if (stealth) {
			stealth = false;
			Invisibility.dispel( this );
		}
	}

	// ---------------- 锁定突袭 ----------------

	private boolean doLeapAttack() {
		Char target = findCharById( leapTargetId );
		leapTargetId = -1;
		removeMark();

		if (target == null || !target.isAlive()) return false;

		int cell = findAdjacentCell( target.pos );
		if (cell == -1) return false;

		//无视距离瞬移
		teleportTo( cell );

		//自动攻击一次：必定命中
		if (sprite != null) sprite.attack( target.pos );
		int base = damageRoll();
		int effective = target.defenseProc( this, base );
		if (effective > 0) {
			target.damage( effective, this );
		}
		//出手即现身（与 Mob.doAttack 的隐身解除保持一致）
		Invisibility.dispel( this );
		stealth = false;

		//额外真实伤害
		int extra;
		if (isSummon( target )) {
			extra = Math.round( target.HT * SUMMON_TRUE_DMG );
		} else {
			extra = Math.round( Math.max( 0, target.HT - target.HP ) * EXTRA_TRUE_DMG );
		}
		dealTrueDamage( target, extra );

		attackCount++;
		spend( attackDelay() );
		return true;
	}

	/** 目标相邻的可站立空格（8 邻域）；无则返回 -1 */
	private int findAdjacentCell( int targetPos ) {
		java.util.ArrayList<Integer> candidates = new java.util.ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = targetPos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (Dungeon.level.traps.get( c ) != null) continue;
			candidates.add( c );
		}
		if (candidates.isEmpty()) return -1;
		return Random.element( candidates );
	}

	/** 召唤物判定：玩家阵营的 Mob（宠物不计入 → 按普通目标口径） */
	private boolean isSummon( Char ch ) {
		if (Dungeon.hero == null) return false;
		return ch instanceof Mob
				&& ch.alignment == Dungeon.hero.alignment
				&& !(ch instanceof PetSlime);
	}

	private void dealTrueDamage( Char target, int amount ) {
		if (target == null || !target.isAlive() || amount <= 0) return;
		target.trueDamageFloat = true;
		try {
			target.damage( amount, this );
		} finally {
			target.trueDamageFloat = false;
		}
	}

	// ---------------- 逃跑 ----------------

	private void doEscape() {
		escapePending = false;
		int cell = escapeCell;
		escapeCell = -1;
		removeMark();

		if (cell != -1 && Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
				&& Actor.findChar( cell ) == null) {
			teleportTo( cell );
		}
		//瞬移后重新隐身
		stealth = true;
		Buff.affect( this, Invisibility.class, 5f );
		attackCount = 0;
		escapeCooldown = ESCAPE_COOLDOWN;
		spend( TICK );
	}

	/** 找一处距目标 ≥4 格的空地（优先玩家视野外） */
	private int findEscapeCell( int targetPos ) {
		java.util.ArrayList<Integer> far = new java.util.ArrayList<>();
		java.util.ArrayList<Integer> farHidden = new java.util.ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (Dungeon.level.distance( c, targetPos ) < ESCAPE_DIST) continue;
			far.add( c );
			if (!Dungeon.level.heroFOV[c]) farHidden.add( c );
		}
		if (!farHidden.isEmpty()) return Random.element( farHidden );
		if (!far.isEmpty()) return Random.element( far );
		return -1;
	}

	// ---------------- 瞬移 / 标记 ----------------

	private void teleportTo( int cell ) {
		pos = cell;
		if (sprite != null) {
			sprite.place( pos );
			sprite.visible = Dungeon.level.heroFOV[pos];
		}
	}

	private void placeMark( int cell ) {
		removeMark();
		mark = new CrossMark( cell );
		GameScene.effect( mark );
	}

	private void removeMark() {
		if (mark != null) {
			mark.killAndErase();
			mark = null;
		}
	}

	@Override
	public void interruptChargingSkill() {
		cancelMarks();
	}

	private void cancelMarks() {
		leapTargetId = -1;
		escapePending = false;
		escapeCell = -1;
		removeMark();
	}

	/** 控制类负面状态（束缚/麻痹/眩晕/冰冻/冻伤/迟缓/沉睡） */
	private boolean controlled() {
		return buff( Paralysis.class ) != null
				|| buff( Vertigo.class ) != null
				|| buff( Frost.class ) != null
				|| buff( Chill.class ) != null
				|| buff( Cripple.class ) != null
				|| buff( Slow.class ) != null
				|| buff( Sleep.class ) != null
				|| buff( MagicalSleep.class ) != null;
	}

	private Char findCharById( int id ) {
		if (id == -1) return null;
		for (Char ch : Actor.chars()) {
			if (ch.id() == id) return ch;
		}
		return null;
	}

	// ---------------- 掉落（随机匕首类武器） ----------------

	@Override
	public Item createLoot() {
		if (Random.Float() < 0.5f) {
			return new Dagger().random();
		}
		return new RustedDagger().random();
	}

	// ---------------- 存档 ----------------

	private static final String ATTACK_COUNT = "attack_count";
	private static final String LEAP_TARGET = "leap_target_id";
	private static final String ESCAPE_PENDING = "escape_pending";
	private static final String ESCAPE_CELL = "escape_cell";
	private static final String STEALTH = "stealth";
	private static final String ESCAPE_CD = "escape_cooldown";
	private static final String CHESS_STEALTH_CD_KEY = "chess_stealth_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATTACK_COUNT, attackCount );
		bundle.put( LEAP_TARGET, leapTargetId );
		bundle.put( ESCAPE_PENDING, escapePending );
		bundle.put( ESCAPE_CELL, escapeCell );
		bundle.put( STEALTH, stealth );
		bundle.put( ESCAPE_CD, escapeCooldown );
		if (chessUnit != null) bundle.put( CHESS_STEALTH_CD_KEY, chessStealthCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		attackCount = bundle.getInt( ATTACK_COUNT );
		leapTargetId = bundle.getInt( LEAP_TARGET );
		escapePending = bundle.getBoolean( ESCAPE_PENDING );
		escapeCell = bundle.getInt( ESCAPE_CELL );
		stealth = bundle.getBoolean( STEALTH );
		escapeCooldown = bundle.getInt( ESCAPE_CD );
		if (bundle.contains( CHESS_STEALTH_CD_KEY )) {
			chessStealthCd = Math.max( 0, bundle.getInt( CHESS_STEALTH_CD_KEY ) );
		}
	}
}
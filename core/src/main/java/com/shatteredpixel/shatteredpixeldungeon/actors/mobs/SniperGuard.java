/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增精英远程怪：狙击守卫（SniperGuard）
 * —— 9层专属、全图索敌、无限射程但需直线 LOS、攻击序列 4→5→正常、
 *    攻击后下回合暴露自身周围黑雾、玩家近身逃跑+1回合准备、无近战还击。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Revealed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SniperAimBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SniperGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SniperGuard extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessSnipeCd = Math.max(0, chessSnipeCd - turns);
	}

	{
		spriteClass = SniperGuardSprite.class;

		HP = HT = 20;
		defenseSkill = 9;
		EXP = 8;
		maxLvl = 26;

		//站桩狙击：始终锁定玩家并进入HUNTING
		HUNTING = new SniperHunting();
		state = HUNTING;
	}

	//攻击序列计数（第一下4、第二下5、之后4~12；换目标重置）
	private int attackNum = 0;
	private int lastEnemyID = -1;

	/** 棋局独占主动：狙击最远目标，冷却 10 回合。 */
	private int chessSnipeCd = 0;

	public static final int CHESS_SNIPE_COOLDOWN = 10;
	public int chessSnipeCooldown() { return chessSnipeCd; }

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if ( unit != null ) {
			//2026-12-10 冷却语义统一：无初始冷却的主动技能开局也进入正常冷却
			chessSnipeCd = CHESS_SNIPE_COOLDOWN;
			// 棋局使用普通索敌，避免原版“锁定玩家”的狙击状态机
			HUNTING = new Mob.Hunting();
			state = HUNTING;
		}
	}

	/** 棋局狙击：最远敌人、不消耗完整回合、每格 +10/12/15% 伤害。 */
	private boolean tryChessSnipe() {
		if (Dungeon.level == null || chessUnit == null) return false;
		Char best = null;
		int bestDist = -1;
		for (Char c : Actor.chars()) {
			if (!(c instanceof Mob) || !isChessOpponent(c) || chessLockBlocks(c)) continue;
			//2026-12-09：无敌单位不作为狙击目标
			if (((Mob) c).chessInvulnerable()) continue;
			//2026-12-10 刺客隐匿：1 格以外的隐匿单位不作为狙击目标
			if (((Mob) c).chessStealthVeiled() && Dungeon.level.distance(pos, c.pos) > 1) continue;
			int d = Dungeon.level.distance(pos, c.pos);
			if (d <= 0) continue;
			if (new Ballistica(pos, c.pos, Ballistica.PROJECTILE).collisionPos != c.pos) continue;
			if (d > bestDist) {
				bestDist = d;
				best = c;
			}
		}
		if (best == null) return false;
		chessSnipeCd = chessCastCooldown(CHESS_SNIPE_COOLDOWN);
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(this);
		int base = kit != null ? kit.attackRoll(this, false)
				: Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
		float pct = chessUnit.star >= 3 ? 0.15f : chessUnit.star == 2 ? 0.12f : 0.10f;
		int dmg = Math.max(1, Math.round(base * (1f + pct * bestDist)));
		if (sprite != null && sprite.parent != null) {
			com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
					sprite.parent,
					com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.MAGIC_MISSILE,
					sprite, best.pos, null);
		}
		if (sprite != null) sprite.showStatus(CharSprite.WARNING, "狙击");
		dealChessSkillDamage(best, dmg, this);
		spend(TICK); // 不消耗完整回合
		return true;
	}

	//移动后需1回合准备才能再攻击
	private int prepare = 0;

	//暴露状态：攻击后下回合驱雾；exposing=true 表示当前处于暴露回合
	private boolean willExpose = false;
	private boolean exposing = false;
	private ArrayList<Integer> expCells = new ArrayList<>();
	private ArrayList<Boolean> expWasVisited = new ArrayList<>();
	private ArrayList<Boolean> expWasMapped = new ArrayList<>();

	/** 绝命精英「史诗级加强」（2026-11-06 玩家口径）：最大攻击力 +3，前三次攻击打最大伤害 */
	private int maxDmg() {
		return eliteBoosted ? 15 : 12;
	}

	@Override
	public int damageRoll() {
		int dmg;
		if (eliteBoosted && attackNum < 3) {
			dmg = maxDmg();
		} else if (attackNum == 0) {
			dmg = 4;
		} else if (attackNum == 1) {
			dmg = 5;
		} else {
			dmg = Random.NormalIntRange(4, maxDmg());
		}
		attackNum++;
		return dmg;
	}

	@Override
	public int attackSkill(Char target) {
		return 30;
	}

	//灵视属性面板：damageRoll() 内有 attackNum++ 副作用，必须用纯函数给出区间（4/5/4~12 的包络）
	@Override
	public int[] displayDamageRange() {
		return new int[]{ 4, maxDmg() };
	}

	@Override
	public int drRoll() {
		return 0; //无防护
	}

	@Override
	public int defenseSkill(Char enemy) {
		return 9;
	}

	//无限射程但需直线无阻挡（射击不能被墙挡住）
	@Override
	protected boolean canAttack(Char enemy) {
		return !Dungeon.level.adjacent(pos, enemy.pos)
				&& new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
	}

	//全图索敌：无论墙体，始终锁定玩家（攻击仍受 canAttack 的 LOS 限制）
	//腐化/盟友化（AllyBuff 一族）后交回基类按盟友口径索敌，绝不继续狙击玩家（玩家口径 2026-10-16）
	@Override
	protected Char chooseEnemy() {
		if (alignment != Alignment.ALLY
				&& Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.level.mobs.contains(this)) {
			enemy = Dungeon.hero;
			return Dungeon.hero;
		}
		return super.chooseEnemy();
	}

	//站桩：永不主动靠近
	@Override
	protected boolean getCloser(int target) {
		return false;
	}

	@Override
	protected boolean doAttack(Char enemy) {
		//更换锁定目标时攻击序列重置
		if (lastEnemyID != enemy.id()) {
			attackNum = 0;
			lastEnemyID = enemy.id();
		}
		//本次攻击后，下回合暴露自身位置
		willExpose = true;

		//狙击为远程射击：有可见精灵时播放瞄准动画+弹道，弹道结束后结算
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap(enemy.pos);
			return false;
		} else {
			zap();
			return true;
		}
	}

	//射击结算：远程命中判定 + 攻击序列伤害
	private void zap() {
		spend(attackDelay());

		Invisibility.dispel(this);
		Char enemy = this.enemy;
		//弹道飞行期间目标可能已死亡/丢失，防护后直接结束
		if (enemy == null || !enemy.isAlive()) {
			return;
		}
		if (hit(this, enemy, true)) {
			int dmg = damageRoll();
			enemy.damage(dmg, this);
			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail(this);
				GLog.n(Messages.get(this, "kill"));
			}
			//从玩家视野外开枪时提示被锁定
			if (enemy == Dungeon.hero && !Dungeon.level.heroFOV[pos]) {
				GLog.w(Messages.get(this, "aim_log"));
			}
		} else {
			enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
		}
	}

	//由精灵弹道动画回调
	public void onZapComplete() {
		zap();
		next();
	}

	@Override
	protected boolean act() {
		// 棋局：先尝试独占主动狙击
		if (chessUnit != null && !chessActiveBlocked()) {
			if (chessSnipeCd > 0) {
				chessSnipeCd--;
			} else if (tryChessSnipe()) {
				return true;
			}
		}
		//暴露回合处理（每回合先结算）
		handleExposureTurn();

		//瞄准标记：仅当有直线视野（真正能开枪瞄准）时才在玩家身上显示准心
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			if (enemy == Dungeon.hero && !Dungeon.level.adjacent(pos, Dungeon.hero.pos)
					&& new Ballistica(pos, Dungeon.hero.pos, Ballistica.PROJECTILE).collisionPos == Dungeon.hero.pos) {
				Buff.prolong(Dungeon.hero, SniperAimBuff.class, SniperAimBuff.DURATION);
				if (Dungeon.hero.sprite != null) {
					Dungeon.hero.sprite.emitter().burst(
							SniperAimBuff.CrosshairParticle.FACTORY, 10);
				}
			} else {
				Buff.detach(Dungeon.hero, SniperAimBuff.class);
			}
		}

		return super.act();
	}

	//攻击后下回合驱散自身周围3×3黑雾1回合；结束且玩家未探索则恢复
	private void handleExposureTurn() {
		if (willExpose) {
			willExpose = false;
			applyExposure();
			exposing = true;
		} else if (exposing) {
			exposing = false;
			restoreExposure();
		}
	}

	private void applyExposure() {
		expCells.clear();
		expWasVisited.clear();
		expWasMapped.clear();
		for (int i : PathFinder.NEIGHBOURS9) {
			int c = pos + i;
			if (c >= 0 && c < Dungeon.level.length()) {
				expCells.add(c);
				expWasVisited.add(Dungeon.level.visited[c]);
				expWasMapped.add(Dungeon.level.mapped[c]);
				Dungeon.level.visited[c] = true;
				Dungeon.level.mapped[c] = true;
			}
		}
		//让精灵在未探索区也可见（暴露位置）
		Buff.affect(this, Revealed.class, Buff.TICK);
		if (sprite != null) {
			sprite.visible = true;
		}
		Dungeon.observe();
		//黄字提示玩家狙击守卫位置暴露
		GLog.w(Messages.get(this, "expose_self"));
	}

	private void restoreExposure() {
		for (int n = 0; n < expCells.size(); n++) {
			int c = expCells.get(n);
			Dungeon.level.visited[c] = expWasVisited.get(n);
			Dungeon.level.mapped[c] = expWasMapped.get(n);
		}
		expCells.clear();
		expWasVisited.clear();
		expWasMapped.clear();
		//暴露结束后按玩家视野决定精灵是否可见
		if (sprite != null) {
			sprite.visible = Dungeon.level.heroFOV[pos];
		}
		Dungeon.observe();
	}

	//死亡清理：还原暴露驱散的黑雾、移除玩家身上的瞄准标记
	@Override
	public void die(Object cause) {
		if (exposing || willExpose) {
			willExpose = false;
			exposing = false;
			restoreExposure();
		}
		if (Dungeon.hero != null) {
			Buff.detach(Dungeon.hero, SniperAimBuff.class);
		}
		super.die(cause);
	}

	//自定义狙击索敌逻辑（覆盖原Hunting）
	protected class SniperHunting extends Mob.Hunting {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			enemySeen = enemyInFOV;
			//腐化/盟友化后交回基类 HUNTING（按盟友口径索敌/追击），不再回退锁定玩家狙击
			if (alignment == Alignment.ALLY) {
				return super.act(enemyInFOV, justAlerted);
			}
			if (enemy == null || !enemy.isAlive()) {
				enemy = Dungeon.hero;
			}
			if (enemy == null || !enemy.isAlive() || enemy.invisible > 0) {
				spend(TICK);
				return true;
			}

			int dist = Dungeon.level.distance(pos, enemy.pos);

			//玩家靠近≤2格：停止攻击并逃跑；移动后需1回合准备
			if (dist <= 2) {
				prepare = 1;
				int oldPos = pos;
				if (getFurther(enemy.pos)) {
					spend(1 / speed());
					//必须走 moveSprite：getFurther 只改数据 pos，精灵位置要靠 moveSprite 才更新，
					//否则精灵会滞留旧格（表现为"看不见守卫/点不到它/弹道从旧位置射出"）
					return moveSprite(oldPos, pos);
				} else {
					spend(TICK);
					return true;
				}
			}

			//移动(逃跑)后的1回合准备时间
			if (prepare > 0) {
				prepare--;
				spend(TICK);
				return true;
			}

			//失明（enemySeen=false）时无法远程狙击；被目标魅惑时也不得攻击魅惑来源，否则站桩等待（不追击）
			if (enemySeen && !isCharmedBy(enemy) && canAttack(enemy)) {
				return doAttack(enemy);
			} else {
				spend(TICK);
				return true;
			}
		}
	}

	private static final String ATTACK_NUM   = "attack_num";
	private static final String LAST_ENEMY   = "last_enemy";
	private static final String PREPARE      = "prepare";
	private static final String WILL_EXPOSE  = "will_expose";
	private static final String EXPOSING     = "exposing";
	private static final String EXP_CELLS    = "exp_cells";
	private static final String EXP_VISITED  = "exp_visited";
	private static final String EXP_MAPPED   = "exp_mapped";
	private static final String CHESS_SNIPE_CD = "chess_snipe_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ATTACK_NUM, attackNum);
		bundle.put(LAST_ENEMY, lastEnemyID);
		bundle.put(PREPARE, prepare);
		bundle.put(WILL_EXPOSE, willExpose);
		bundle.put(EXPOSING, exposing);
		int[] cells = new int[expCells.size()];
		boolean[] vis = new boolean[expCells.size()];
		boolean[] mapp = new boolean[expCells.size()];
		for (int i = 0; i < expCells.size(); i++) {
			cells[i] = expCells.get(i);
			vis[i] = expWasVisited.get(i);
			mapp[i] = expWasMapped.get(i);
		}
		bundle.put(EXP_CELLS, cells);
		bundle.put(EXP_VISITED, vis);
		bundle.put(EXP_MAPPED, mapp);
		bundle.put(CHESS_SNIPE_CD, chessSnipeCd);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		attackNum = bundle.getInt(ATTACK_NUM);
		lastEnemyID = bundle.getInt(LAST_ENEMY);
		prepare = bundle.getInt(PREPARE);
		willExpose = bundle.getBoolean(WILL_EXPOSE);
		exposing = bundle.getBoolean(EXPOSING);
		chessSnipeCd = bundle.contains(CHESS_SNIPE_CD) ? bundle.getInt(CHESS_SNIPE_CD) : CHESS_SNIPE_COOLDOWN;
		expCells.clear();
		expWasVisited.clear();
		expWasMapped.clear();
		if (bundle.contains(EXP_CELLS)) {
			int[] cells = bundle.getIntArray(EXP_CELLS);
			boolean[] vis = bundle.getBooleanArray(EXP_VISITED);
			boolean[] mapp = bundle.getBooleanArray(EXP_MAPPED);
			for (int i = 0; i < cells.length; i++) {
				expCells.add(cells[i]);
				expWasVisited.add(vis[i]);
				expWasMapped.add(mapp[i]);
			}
		}
	}
}

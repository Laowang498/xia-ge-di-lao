/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新增稀有怪：蛇王（SnakeKing）
 * —— 仅第4层约10%概率出现（2026-10-30 玩家口径：前 3 层不出现）；体型更大、头戴皇冠；
 *    快速攻速(一回合约攻击两次)、远程喷射毒液(命中1伤+中毒2回合，冷却8回合)；
 *    每受到一次攻击最多召唤一条敌对幻象蛇（同时场上最多 1 条，原版蛇，50回合限时）；
 *    20%概率掉落"异蛇之眼"。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnakeIllusionTimer;
import com.shatteredpixel.shatteredpixeldungeon.items.SnakeEye;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeKingSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SnakeKing extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		poisonCd = Math.max(0, poisonCd - turns * CHESS_ACTIONS_PER_TURN);
	}

	public static final int POISON_CD = 8; //远程毒液冷却(回合)（主游戏口径保持 8）
	/**
	 * 地牢之弈（2026-12-10 用户需求）：棋局毒液喷射基础冷却 1 回合，且冷却改为随攻速变化。
	 * 蛇王基础攻击延迟 0.5（1.0 攻速下每个引擎回合 2 次自身行动），故基础冷却 = 2 次自身行动；
	 * 实际冷却 = max(1, round(基础行动数 ÷ 攻速倍率))，攻速越高冷却越短。
	 */
	public static final int CHESS_POISON_CD = 1;
	/** 蛇王 1.0 攻速下每个引擎回合的自身行动次数（攻击延迟 0.5）。 */
	private static final int CHESS_ACTIONS_PER_TURN = 2;
	private static final float ILLUSION_DURATION = 50f; //幻象蛇限时(回合)
	/** 场上最多同时存在的幻象蛇数量（2026-10-30 玩家口径：受伤最多只召唤 1 条）。 */
	private static final int MAX_ILLUSIONS = 1;

	{
		spriteClass = SnakeKingSprite.class;

		//2026-10-30 玩家口径：蛇王血量 -2（20 → 18）
		HP = HT = 18;
		defenseSkill = 20;
		EXP = 12;
		maxLvl = 26;

		loot = SnakeEye.class;
		lootChance = 0.2f;

		HUNTING = new SnakeKingHunting();
		state = HUNTING;
	}

	//远程毒液冷却计数(每回合-1)
	private int poisonCd = 0;

	public int poisonCooldownRemaining() { return poisonCd; }

	/**
	 * 棋局毒液冷却（单位：自身行动次数），随攻速倍率缩短：
	 * max(1, round(基础回合 × 每回合行动数 ÷ 攻速倍率))。
	 * 攻速倍率取自棋局装备/棋子基础攻速（ChessKit.attackMultiplier），无装备时为 1。
	 */
	public int chessPoisonCooldown() {
		ChessKit kit = ChessKit.of( this );
		float mult = kit == null ? 1f : Math.max( 1f, kit.attackMultiplier( this ) );
		return Math.max( 1, Math.round( CHESS_POISON_CD * CHESS_ACTIONS_PER_TURN / mult ) );
	}

	private boolean standaloneChess() {
		return chessUnit != null && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active());
	}

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			//2026-12-10 冷却语义统一：开局毒液也进入正常冷却（原开局 0 首攻即毒）
			poisonCd = chessPoisonCooldown();
		}
		if (standaloneChess()) {
			HUNTING = new ChessHunting();
			state = HUNTING;
		}
	}

	private class ChessHunting extends Mob.Hunting {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (!chessActiveBlocked() && poisonCd > 0 && enemyInFOV && isChessOpponent(enemy)
					&& !Dungeon.level.adjacent(pos, enemy.pos) && Dungeon.level.distance(pos, enemy.pos) <= 6
					&& canTrulySeeEnemy(enemy)) {
				enemySeen = true;
				spend(TICK);
				return true;
			}
			return super.act(enemyInFOV, justAlerted);
		}
	}

	@Override
	protected boolean canAttack(Char target) {
		if (super.canAttack(target)) return true;
		return standaloneChess() && !chessActiveBlocked() && poisonCd <= 0 && isChessOpponent(target) && target.invisible <= 0
				&& Dungeon.level.distance(pos, target.pos) <= 6 + chessExtraReach() && canTrulySeeEnemy(target)
				&& new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(pos, target.pos,
						com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE).collisionPos == target.pos;
	}

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
		}
		if (enemy != null && Dungeon.level.adjacent(pos, enemy.pos)) {
			return Random.NormalIntRange( 1, 4 ); //近战
		}
		return 1; //远程毒液固定1伤(另附中毒)
	}

	@Override
	public int attackSkill( Char target ) {
		return 10;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	public float attackDelay() {
		return 0.5f; //非常快的攻速：一回合约攻击两次
	}

	@Override
	protected boolean act() {
		if (standaloneChess() && HUNTING instanceof SnakeKingHunting) {
			boolean wasHunting = state == HUNTING;
			HUNTING = new ChessHunting();
			if (wasHunting) state = HUNTING;
		}
		if (poisonCd > 0 && !chessActiveBlocked()) poisonCd--;
		return super.act();
	}

	//近战(相邻)走原版攻击；远程(2~6格)喷射毒液
	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessActiveBlocked() || Dungeon.level.adjacent( pos, enemy.pos )) {
			return super.doAttack( enemy );
		}
		if (standaloneChess()) {
			poisonCd = chessPoisonCooldown();
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
			spend(attackDelay());
			Invisibility.dispel(this);
			final com.shatteredpixel.shatteredpixeldungeon.levels.Level level = Dungeon.level;
			Runnable impact = () -> {
				if (Dungeon.level == level && isAlive() && level.mobs.contains(this) && isChessOpponent(enemy)
						&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
						== com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE) {
					hitWithPoison(enemy);
				}
			};
			if (sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeKingSprite
					&& sprite.parent != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
				((com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeKingSprite) sprite)
						.chessZap(enemy.pos, () -> Actor.scheduleRealtime(0f, impact));
			} else {
				impact.run();
			}
			return true;
		}
		//远程毒液
		poisonCd = POISON_CD;
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap( enemy.pos );
			return false;
		} else {
			zap();
			return true;
		}
	}

	//远程毒液结算：命中1点伤害 + 中毒2回合（2026-10-30 玩家口径：4 → 2 回合）
	private void zap() {
		//困惑之眼：远程毒液同样每次攻击后重掷攻速，并使用强制值（覆盖 SnakeKing 自有的 0.5 攻速）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.onAttack( this );
		spend( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.forcedDelay( this, attackDelay() ) );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) {
			return;
		}
		hitWithPoison(enemy);
	}

	private void hitWithPoison(Char enemy) {
		if (hit( this, enemy, true )) {
			if (chessUnit != null) {
				//棋局（2026-12-09 地牢之弈）：毒液基础 1~3 伤害，受装备额外攻击力加成（含固定与百分比）；中毒 3 回合可叠加
				int dmg = Random.NormalIntRange( 1, 3 );
				ChessKit kit = ChessKit.of( this );
				if (kit != null) {
					ChessKit.Stats s = kit.stats( chessUnit, this, false );
					dmg += s.rollExtraAttackBonus( chessUnit, chessAttackBonus(), chessMaxAttackBonus(), 1f );
				}
				dealChessSkillDamage( enemy, dmg, this, false, 1 );
				if (enemy.isAlive()) {
					Poison poison = Buff.affect( enemy, Poison.class );
					if (poison != null) poison.set(Math.min(9f, Math.max(3f, poison.cooldown() + 3f)));
				}
			} else {
				enemy.damage( 1, this );
				Buff.affect( enemy, Poison.class ).set( 2f );
			}
			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( Messages.get( this, "kill" ) );
			}
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	//由精灵弹道动画回调
	public void onZapComplete() {
		zap();
		next();
	}

	//每受到一次攻击，在后方(距离攻击者最远的一侧)召唤一条幻象蛇；同时最多 MAX_ILLUSIONS 条
	@Override
	public void damage( int dmg, Object src ) {
		super.damage( dmg, src );
		int max = chessUnit != null ? 1 + Math.max(1, chessUnit.star) : MAX_ILLUSIONS;
		if (isAlive() && dmg > 0 && src instanceof Char
				&& liveIllusions() < max) {
			summonIllusion( (Char) src );
		}
	}

	/** 场上仍存活的幻象蛇数量（普通幻象带 SnakeIllusionTimer；棋局召唤按 owner 归属统计）。 */
	private int liveIllusions() {
		int n = 0;
		for (Char ch : Actor.chars()) {
			if (!(ch instanceof Snake) || !ch.isAlive()) continue;
			if (ch.buff( SnakeIllusionTimer.class ) != null) {
				n++;
			} else if (chessUnit != null && ch instanceof Mob
					&& ((Mob) ch).chessUnit != null
					&& ((Mob) ch).chessUnit.owner == chessUnit) {
				n++;
			}
		}
		return n;
	}

	private void summonIllusion( Char attacker ) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = pos + i;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[cell]) continue;
			if (Actor.findChar( cell ) != null) continue;
			cells.add( cell );
		}
		if (cells.isEmpty()) return;

		//选距离攻击者最远的一格作为"后方"
		int best = cells.get( 0 ), bestDist = -1;
		for (int c : cells) {
			int d = Dungeon.level.distance( attacker.pos, c );
			if (d > bestDist) {
				bestDist = d;
				best = c;
			}
		}

		Snake s = new Snake();
		s.pos = best;
		s.state = s.HUNTING;
		if (chessUnit != null) {
			//棋局：幻象蛇并入蛇王阵营，随波末统一清除
			s.inheritChessFrom(this);
			s.dueling = dueling;
		} else if (alignment == Char.Alignment.ALLY){
			//元素精灵「来自森林的伙伴」召唤的盟友蛇王：幻象蛇同为友军，攻击蛇王当前目标
			s.alignment = Char.Alignment.ALLY;
			s.enemy = (enemy != null && enemy.isAlive()) ? enemy : null;
		} else {
			s.enemy = Dungeon.hero;
		}
		s.HP = s.HT;
		GameScene.add( s );
		Dungeon.level.occupyCell( s );
		if (chessUnit != null) {
			s.staggerChessAction( 0.4f );
		} else {
			((SnakeIllusionTimer) Buff.affect( s, SnakeIllusionTimer.class )).turnsLeft = ILLUSION_DURATION;
		}
	}

	//后方空格不足时在攻击者同一侧也可召唤——此处保持不变：始终往后/最远空格

	//自定义索敌：相邻近战 / 2~6格远程(冷却就绪) / 过远或失视则接近
	protected class SnakeKingHunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			if (enemy == null || !enemy.isAlive()) {
				enemy = chooseEnemy();
			}
			if (enemy == null || !enemy.isAlive() || enemy.invisible > 0) {
				spend( TICK );
				return true;
			}

			int dist = Dungeon.level.distance( pos, enemy.pos );

			//被当前目标魅惑：不得攻击魅惑来源（近战/远程皆禁），原地消耗回合
			if (isCharmedBy( enemy )) {
				spend( TICK );
				return true;
			}

			//相邻：近战
			if (dist <= 1) {
				return doAttack( enemy );
			}

			//1格外6格内且可见（未被致盲）：远程，需冷却就绪
			if (dist <= 6 && enemySeen) {
				if (poisonCd <= 0) {
					//【防弹门槛】不信任缓存的 enemySeen：当场重算本怪视野，并要求
					//①目标格真实可见（有遮挡则 false）②未失明 ③目标未隐形 ④仍是当前目标。
					//=> 杜绝「视野缓存滞后（记忆172 已知残留：直接写 losBlocking 的运行期路径不升版本号）」
					//   与「决斗 FOV 短路（enemyInFOV 恒真）」造成的隔墙喷毒/失明喷毒。
					if (canTrulySeeEnemy( enemy )) {
						return doAttack( enemy );
					}
					//视野不实：转为接近（下方靠近分支）
				} else {
					spend( TICK ); //冷却中站桩等待
					return true;
				}
			}

			//过远或失去视野：接近
			int oldPos = pos;
			if (getCloser( enemy.pos )) {
				spend( 1 / speed() );
				//必须走 moveSprite：getCloser 只改数据 pos，精灵位置要靠 moveSprite 才更新，
				//否则精灵滞留出生格（表现为蛇王"移到新地点却看不见/毒液从旧位置喷出"）
				return moveSprite( oldPos, pos );
			} else {
				spend( TICK );
				return true;
			}
		}
	}

	/**
	 * 远程攻击前的「真实视野」判定：当场强制重算本怪 fieldOfView，再按目标格可见性判定。
	 * · 与正常对局的缓存结果逐位一致（有变化时本就会重算），故普通战斗行为零变化；
	 * · 天然免疫缓存滞后、决斗 FOV 短路、以及任何对 enemySeen 的外部注入；
	 * · 失明（Blindness/Shadows）时 updateFieldOfView 只保留贴身 3×3，因此远程必然被拦，
	 *   而贴身近战（dist<=1 分支）不受影响，符合「失明只禁远程」口径。
	 */
	private boolean canTrulySeeEnemy( Char target ) {
		if (target == null || !target.isAlive() || target.invisible > 0) return false;
		if (buff( Blindness.class ) != null) return false;
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) return false;
		if (target.pos < 0 || target.pos >= fieldOfView.length) return false;
		Dungeon.level.updateFieldOfView( this, fieldOfView );
		return fieldOfView[target.pos];
	}

	private static final String POISON_CD_KEY = "poison_cd";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( POISON_CD_KEY, poisonCd );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		super.restoreFromBundle( bundle );
		poisonCd = bundle.getInt( POISON_CD_KEY );
	}
}

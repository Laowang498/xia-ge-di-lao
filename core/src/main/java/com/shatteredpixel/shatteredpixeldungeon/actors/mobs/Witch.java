/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 女巫（Witch）：驼背老妪法系施法怪。
 * - 免疫中毒；远程攻击为魔法伤害。
 * - 初见敌人先行攻击扔出毒瓶；下回合若敌人在2格外饮用速度药水(速度8回合)进入施法模式，
 *   否则进入近战攻击模式。
 * - 战斗循环：血量<50%时饮用治疗药水(限一次)；敌人在2格外使用远程魔法弹(命中施加1层重伤20回合)，
 *   ≤2格使用近战(先靠近)。
 * - 生命低于30%时逃离敌人，直到视野消失；甩掉敌人后逃跑即结束（不再无限逃跑）。
 *   注意：喝治疗药水判定必须排在逃跑判定之前，否则残血时永远喝不到药（见 act 内注释）。
 * - 掉落：10%随机药水 / 20%随机符石 / 20% 1~2 炼金能量。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WitchSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

@SuppressWarnings({"rawtypes"})
public class Witch extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessPoisonCd = Math.max(0, chessPoisonCd - turns);
	}

	{
		spriteClass = WitchSprite.class;

		HP = HT = 42;
		defenseSkill = 10;

		EXP = 5;
		maxLvl = 19;

		lootChance = 0f; //掉落概率由 createLoot 内部控制

		//挂载自定义索敌状态机：默认 Mob.Hunting 只调用 canAttack（女巫覆写为"远程2~5格"），
		//相邻时 canAttack=false 又无法靠近，导致贴身站桩、永不攻击；
		//近战(meleeAttack)/投毒瓶/喝速度/喝治疗/逃跑阶段全部依赖本状态机。
		//（BUG 033 未彻底修复的根因：WitchHunting 实现后漏挂载到 HUNTING）
		HUNTING = new WitchHunting();
	}

	//伤害源标记：区分魔法与物理（供抗性/护甲判定）
	public static class Magic{}

	@Override
	public int damageRoll() {
		//近战 2~13
		return Random.NormalIntRange( 2, 13 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 7 );
	}

	//免疫中毒
	@Override
	public boolean isImmune( Class effect ) {
		if (effect == Poison.class) return true;
		return super.isImmune(effect);
	}

	//远程魔法射程（直线射程5）
	@Override
	protected boolean canAttack( Char enemy ) {
		if (chessSkillsSealed()) return false; // attackOrApproach 仍可近战，不能施放魔法投射
		return !Dungeon.level.adjacent( pos, enemy.pos )
				&& Dungeon.level.distance( pos, enemy.pos ) <= 5
				&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		//远程攻击：先立即消耗1回合行动（杜绝异步回调期间被重复调度导致一回合多次攻击），
		//再播放施法动画+魔弹弹道（纯视觉），伤害由弹道回调结算
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			spend( attackDelay() );
			Invisibility.dispel( this );
			sprite.zap( enemy.pos );
			return false;
		} else {
			zap();
			return true;
		}
	}

	protected void zap() {
		spend( attackDelay() );
		zapDamage();
	}

	//纯伤害结算（不消耗回合，供弹道回调复用）
	private void zapDamage() {
		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) return;

		if (hit( this, enemy, true )) {
			int dmg = damageRollMagical();
			dealChessSkillDamage( enemy, chessSkillDamage(dmg), new Magic() );

			//命中玩家：施加1层重伤20回合（层数可叠加）
			if (enemy == Dungeon.hero && enemy.isAlive()) {
				Buff.affect( enemy, HeavyWound.class ).wound( 1, HeavyWound.DURATION );
			}

			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
				GLog.n( Messages.get( this, "kill" ) );
			}
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	//远程魔法伤害 8~14（2026-11-04：原 5~9，攻击力最小+3、最大+5；投毒瓶与魔法弹共用本伤害）
	private int damageRollMagical() {
		return Random.NormalIntRange( 8, 14 );
	}

	//投掷毒药水中毒时长：15 回合；困难词条挑战（词条挑战+更难开关）20 回合
	private float poisonDuration() {
		boolean harderAffix = Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )
				&& com.shatteredpixel.shatteredpixeldungeon.SPDSettings.harderAffixChallenge();
		return harderAffix ? 20f : 15f;
	}

	//投毒瓶伤害（魔法伤害 8~14 + 中毒 15/20 回合）
	private void throwPoison( Char enemy ) {
		spend( attackDelay() );
		Invisibility.dispel( this );
		if (enemy == null || !enemy.isAlive()) return;
		if (hit( this, enemy, true )) {
			int dmg = damageRollMagical();
			dealChessSkillDamage( enemy, chessSkillDamage(dmg), new Magic() );
			//若不免疫中毒则施加中毒：15回合（困难词条挑战 20 回合）（2026-11-04：原 4 回合）
			if (enemy.isAlive() && !enemy.isImmune( Poison.class )) {
				Buff.affect( enemy, Poison.class ).set( poisonDuration() );
			}
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	public void onZapComplete() {
		//doAttack 已立即消耗行动回合，这里只结算伤害，不再 spend（杜绝重复扣时/连续行动）
		zapDamage();
		next();
	}

	/**
	 * 近战攻击（相邻时）：不走 Mob.doAttack 的“动画完成事件(CharSprite.onComplete 的 anim==attack)
	 * → ch.onAttackComplete()”链路，改用 sprite.attack(cell, callback) 显式回调结算——
	 * 避免动画覆盖/回调残留等竞态导致“贴身站着不动、回合被消耗但无伤害”。
	 */
	private boolean meleeAttack( Char enemy ) {
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.attack( enemy.pos, new Callback() {
				@Override
				public void call() {
					attack( enemy );
					Invisibility.dispel( Witch.this );
					spend( attackDelay() );
					next();
				}
			} );
			return false;
		} else {
			attack( enemy );
			Invisibility.dispel( this );
			spend( attackDelay() );
			return true;
		}
	}

	//=================== 女巫状态机 ===================
	public static final int CHESS_POISON_INITIAL_CD = 5;
	public static final int CHESS_POISON_CD = 15;
	private int chessPoisonCd = CHESS_POISON_INITIAL_CD;
	private int phase = 0;        //0=初见投毒瓶(一次性) → 1=下回合喝速度药水/转近战 → 2=战斗循环
	private boolean usedHeal = false;  //治疗药水(限一次)
	private boolean escaped = false;   //残血逃跑是否已结束（甩掉敌人后置位，血量回到30%以上才重置）

	public int chessPoisonCooldownRemaining() {
		return Math.max( 0, chessPoisonCd );
	}

	/** 棋局主动技能「毒药」：施加 8/12/20 回合中毒；若目标已中毒则立即引爆剩余中毒伤害（中毒伤害，不挂新毒）。 */
	private boolean castChessPoison( Char enemy ) {
		chessPoisonCd = chessRepeatCooldown(CHESS_POISON_CD);
		spend( attackDelay() );
		Invisibility.dispel( this );
		if (enemy == null || !enemy.isAlive() || !isChessOpponent( enemy )) return true;
		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);

		if (sprite != null && enemy.sprite != null && sprite.parent != null) {
			com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
					sprite.parent,
					com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.POISON,
					sprite, enemy.pos, null );
		}
		Sample.INSTANCE.play( Assets.Sounds.SHATTER, 0.7f, 1.1f );

		Poison existing = enemy.buff( Poison.class );
		if (existing != null) {
			int detonateDmg = Math.max( 1, existing.totalIncomingDMG() );
			existing.detach();
			Char prev = enemy.lastHitAttacker;
			enemy.lastHitAttacker = this;
			try {
				enemy.damage( detonateDmg, existing );
			} finally {
				enemy.lastHitAttacker = prev == this ? null : prev;
			}
			if (enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.NEGATIVE, "引爆!" );
				com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.center( enemy.pos )
						.burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle.SPLASH, 8 );
			}
		} else if (!enemy.isImmune( Poison.class )) {
			int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
			float dur = star >= 3 ? 20f : star == 2 ? 12f : 8f;
			Buff.affect( enemy, Poison.class ).set( dur );
			if (enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.NEGATIVE, "中毒" );
			}
		}
		return true;
	}

	protected class WitchHunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			//无有效目标：回游荡（照标准 Hunting 行为，否则挂载后会原地站桩）
			if (enemy == null || !enemy.isAlive()) {
				if (sprite != null) sprite.showLost();
				state = WANDERING;
				target = ((Mob.Wandering)WANDERING).randomDestination();
				spend( TICK );
				return true;
			}
			//目标隐身：原地警戒1回合
			if (enemy.invisible > 0) {
				spend( TICK );
				return true;
			}
			//地牢之奕（2026-12-10）：关闭初见投毒/喝速度/喝治疗/残血逃跑，专注普攻与「毒药」主动技能
			if (chessUnit != null) {
				boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( Witch.this );
				if (dueling && chessPoisonCd > 0 && !silenced) {
					chessPoisonCd--;
				}
				if (dueling && !silenced && chessPoisonCd <= 0 && !isCharmedBy( enemy )
						&& Dungeon.level.distance( pos, enemy.pos ) <= 5
						&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos) {
					return castChessPoison( enemy );
				}
				return attackOrApproach( enemy );
			}
			int dist = Dungeon.level.distance( pos, enemy.pos );

			//血量已回到 30% 以上：解除"已逃脱"标记，允许下一次残血时重新逃跑
			if (HP * 10 >= HT * 3) escaped = false;

			//血量<50%且未喝治疗药水：优先饮用（限一次），结束本回合。
			//必须排在逃跑判定之前：原顺序下血量一旦跌破30%，逃跑分支会先 return，
			//治疗药水永远喝不到 → 血量无法回升 → 永久残血逃跑（本次修复）。
			if (!usedHeal && HP * 2 < HT) {
				usedHeal = true;
				drinkHealPotion();
				spend( TICK );
				return true;
			}

			//生命低于30%：逃跑，直到视野消失；一旦甩掉敌人（脱离视野）即结束逃跑，
			//之后即使重新索敌发现敌人也不再逃跑（escaped 标记，血量回到30%以上才重置），
			//避免"逃跑→游荡→被重新发现→再逃跑"的无限循环。
			if (isAlive() && HP * 10 < HT * 3 && !escaped) {
				int oldPos = pos;
				if (enemyInFOV && getFurther( enemy.pos )) {
					spend( 1 / speed() );
					//必须走 moveSprite：getFurther 只改数据 pos，精灵位置要靠 moveSprite 才更新，
					//否则精灵滞留旧格（表现为女巫"看不见/弹道从旧位置射出"）
					return moveSprite( oldPos, pos );
				} else if (enemyInFOV) {
					spend( TICK );
					return true;
				} else {
					//脱离视野：逃跑结束（escaped 置位，不再因重新索敌而再次逃跑），回游荡
					escaped = true;
					state = WANDERING;
					target = ((Mob.Wandering)WANDERING).randomDestination();
					spend( TICK );
					return true;
				}
			}

			switch (phase) {
				case 0:
					//初见：扔毒瓶（远程魔法+中毒），一次性
					phase = 1;
					//失明时无法远程投毒（enemySeen = enemyInFOV）；被魅惑时不得投毒魅惑来源，直接转战斗循环
					if (enemySeen && !isCharmedBy( enemy ) && canThrowPotion( enemy )) {
						throwPoison( enemy );
						return true;
					}
					//不可远程投毒则直接转战斗循环
					phase = 2;
					return attackOrApproach( enemy );
				case 1:
					//下一回合：敌人在2格外 → 喝速度药水(速度8回合)进入施法模式；否则进入近战模式
					phase = 2;
					if (dist > 2) {
						Buff.affect( Witch.this, Haste.class, 8f );
						if (sprite != null && Dungeon.level.heroFOV[pos]) {
							sprite.emitter().burst( Speck.factory( Speck.UP ), 6 );
						}
						spend( TICK );
						return true;
					} else {
						return attackOrApproach( enemy );
					}
				case 2:
				default:
					return attackOrApproach( enemy );
			}
		}

		private boolean canThrowPotion( Char enemy ) {
			return !Dungeon.level.adjacent( pos, enemy.pos )
					&& Dungeon.level.distance( pos, enemy.pos ) <= 5
					&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
		}

		//战斗循环尾巴：2格外远程魔法（失明时禁用）；≤2格近战先靠近
		private boolean attackOrApproach( Char enemy ) {
			//被当前目标魅惑：不得攻击魅惑来源（近战/远程皆禁），原地消耗回合
			if (isCharmedBy( enemy )) {
				spend( TICK );
				return true;
			}
			int d = Dungeon.level.distance( pos, enemy.pos );
			if (d > 2) {
				//失明状态（enemySeen=false）无法远程攻击，只能摸黑靠近
				if (enemySeen && canAttack( enemy )) {
					return doAttack( enemy );
				} else {
					return moveCloserTo( enemy );
				}
			} else {
				//≤2格：近战；若相邻则攻击（贴身近战不受失明限制），否则靠近
				if (Dungeon.level.adjacent( pos, enemy.pos )) {
					return meleeAttack( enemy );
				} else {
					//距离2格先贴近；被堵住（无法移动）时若可远程则改用魔法弹，避免站桩空转
					int oldPos = pos;
					if (getCloser( enemy.pos )) {
						spend( 1 / speed() );
						return moveSprite( oldPos, pos );
					}
					if (enemySeen && canAttack( enemy )) {
						return doAttack( enemy );
					}
					spend( TICK );
					return true;
				}
			}
		}

		private boolean moveCloserTo( Char enemy ) {
			int oldPos = pos;
			if (getCloser( enemy.pos )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			}
			spend( TICK );
			return true;
		}
	}

	private void drinkHealPotion() {
		int amt = Math.max( 1, Math.round( HT * 0.5f ) );
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.emitter().burst( Speck.factory( Speck.HEALING ), 8 );
			sprite.showStatus( CharSprite.POSITIVE, "+" + amt + "HP" );
		}
		Sample.INSTANCE.play( Assets.Sounds.DRINK );
		int before = HP;
		HP = Math.min( HT, HP + amt );
		com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, HP - before);
	}

	@Override
	public Item createLoot() {
		float r = Random.Float();
		if (r < 0.10f) {
			//10%随机药水
			return Generator.randomUsingDefaults( Generator.Category.POTION );
		} else if (r < 0.30f) {
			//20%随机符石
			return Generator.randomUsingDefaults( Generator.Category.STONE );
		} else if (r < 0.50f) {
			//20% 1~2炼金能量
			return new EnergyCrystal( Random.IntRange( 1, 2 ) );
		}
		return null;
	}

	@Override
	public float lootChance() {
		return 1f; //总是进入 createLoot 判定（由 createLoot 内部决定出什么/不出）
	}

	private static final String PHASE = "phase";
	private static final String USED_HEAL = "used_heal";
	private static final String ESCAPED = "escaped";
	private static final String CHESS_POISON_CD_KEY = "chess_poison_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PHASE, phase );
		bundle.put( USED_HEAL, usedHeal );
		bundle.put( ESCAPED, escaped );
		if (chessUnit != null) bundle.put( CHESS_POISON_CD_KEY, chessPoisonCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( PHASE )) phase = bundle.getInt( PHASE );
		if (bundle.contains( USED_HEAL )) usedHeal = bundle.getBoolean( USED_HEAL );
		if (bundle.contains( ESCAPED )) escaped = bundle.getBoolean( ESCAPED );
		if (bundle.contains( CHESS_POISON_CD_KEY )) chessPoisonCd = bundle.getInt( CHESS_POISON_CD_KEY );
	}
}

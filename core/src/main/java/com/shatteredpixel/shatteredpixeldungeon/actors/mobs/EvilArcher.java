/*
 * 繁花/战火世界（17~19层）新基础怪：邪恶弓箭手（EvilArcher）。
 * 属性：HP72 / 防2~15 / 命中32(近战)·35(远程) / 闪避20 / 经验11。
 * 攻击：远程 11~30（射程6，需直线视线）/ 近战 9~20（相邻）。
 * 特性1 远近切换：敌人远离时射箭（sprite.zap + 弹道结算），靠近（相邻）时近战。
 * 特性2 破甲箭：造成远程伤害时**无视敌人 50% 防御**（含投掷物附带的附加伤害——
 *   本次远程结算整体按"伤害 − drRoll()×50%"计算）。
 * 特性3 治疗药水（1 次）：
 *   - 自身血量 <20% → 自身回合行动时使用药水治疗（回复至满血，等效原版治疗药剂）；
 *   - 否则攻击范围内（射程6 + 视线）有友军 <20% → 下一次行动朝其扔出药水治疗（一次性）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EvilArcherSprite;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.utils.Random;

public class EvilArcher extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessArrowCd = Math.max(0, chessArrowCd - turns);
	}

	{
		spriteClass = EvilArcherSprite.class;

		HP = HT = 72;
		EXP = 11;
		maxLvl = 24; //与同层段（16~19）兄弟单位一致（巨剑守卫24 / 黑暗机器人22）

		//需求未指定掉落
		loot = null;
		lootChance = 0f;
	}

	public static final int RANGE = 6;
	public static final int RANGED_DMG_MIN = 11;
	public static final int RANGED_DMG_MAX = 30;
	public static final int RANGED_ACC = 35;
	/** 治疗药水低血线（20%） */
	public static final float POTION_THRESHOLD = 0.2f;

	// ---------------- 棋局常量与状态（2026-12-11） ----------------
	public static final int CHESS_RANGE = 4;
	public static final int CHESS_LIGHT_ARROW_CD = 8;
	public static final int CHESS_LIGHT_ARROW_PIERCE = 3;
	public static final float CHESS_LIGHT_ARROW_EXTRA_RATIO = 0.30f;
	public static final int CHESS_POTION_TURNS = 5;

	private int chessArrowCd = CHESS_LIGHT_ARROW_CD;

	public int chessLightArrowCooldownRemaining() {
		return Math.max( 0, chessArrowCd );
	}

	public static int[] chessLightArrowBaseRange( int star ) {
		if (star >= 3) return new int[]{10, 25};
		if (star == 2) return new int[]{6, 15};
		return new int[]{5, 12};
	}

	public static int chessPotionTotalHeal( int star ) {
		return star >= 3 ? 50 : star == 2 ? 40 : 30;
	}

	/** 穿透光箭真实伤害标记。 */
	public static class ChessLightArrowTrueDamage {}

	private boolean potionUsed = false;
	/** 已发现待治疗友军（下一次行动投掷） */
	private int healTargetId = -1;

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			chessArrowCd = CHESS_LIGHT_ARROW_CD;
			potionUsed = false;
			healTargetId = -1;
		}
	}

	// ---------------- 属性 ----------------

	//近战 9~20（棋局走棋子攻击力）
	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 9, 20 );
	}

	//近战命中 32（远程命中走 rangedStrike 的 RANGED_ACC）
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
		return super.drRoll() + Random.NormalIntRange( 2, 15 );
	}

	// ---------------- 攻击 ----------------

	//射程 6 且需直线视线（棋局射程 4 + 装备加长）；相邻走近战
	@Override
	protected boolean canAttack( Char enemy ) {
		if (Dungeon.level.adjacent( pos, enemy.pos )) {
			return Dungeon.level.distance( pos, enemy.pos ) <= 1;
		}
		int maxRange = chessUnit != null ? CHESS_RANGE + chessExtraReach() : RANGE;
		return Dungeon.level.distance( pos, enemy.pos ) <= maxRange
				&& new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessUnit != null) {
			// 穿透光箭就绪且未被沉默：消耗本回合朝敌人发射穿透光箭
			if (chessArrowCd <= 0 && !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this )) {
				fireChessLightArrow( enemy );
				return true;
			}
		}
		if (Dungeon.level.adjacent( pos, enemy.pos )) {
			return super.doAttack( enemy );
		}

		// 普攻共用箭矢表现，命中仍分别使用原版半穿甲和棋局装备结算。只让弹道回调结束回合。
		if (sprite != null && sprite.parent != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
			sprite.zap( enemy.pos );
			((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
					.reset( sprite, enemy.pos, new SiegeAllyMob.SiegeArrow(), () -> {
						resolveArrow( enemy );
						next();
					} );
			return false;
		}
		resolveArrow( enemy );
		return true;
	}

	private void resolveArrow( Char enemy ) {
		if (chessUnit != null) chessRangedStrike( enemy );
		else {
			Invisibility.dispel( this );
			rangedStrike( enemy );
		}
		spend( attackDelay() );
	}

	/** 棋局远程普通射箭：按远程命中 35 结算普通物理攻击（吃攻击装与装备特效，无原版 50% 破甲）。 */
	private void chessRangedStrike( Char target ) {
		if (target == null || !target.isAlive() || !isChessOpponent( target )) return;
		Invisibility.dispel( this );
		attack( target, 1f, 0f, RANGED_ACC / (float) attackSkill( target ) );
	}

	/** 棋局主动技能·穿透光箭：穿透目标后继续飞行 3 格（遇墙停），对命中所有敌人造成真实伤害（受 30% 额外攻击力增幅）。 */
	private void fireChessLightArrow( Char primary ) {
		chessArrowCd = chessRepeatCooldown(CHESS_LIGHT_ARROW_CD);
		Invisibility.dispel( this );
		if (Dungeon.level == null || primary == null) {
			spend( attackDelay() );
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		Ballistica ray = new Ballistica( pos, primary.pos, Ballistica.WONT_STOP );
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		boolean passedPrimary = false;
		int afterCount = 0;
		int endCell = primary.pos;
		for (int c : ray.path) {
			if (c == pos) continue;
			if (!Dungeon.level.insideMap( c ) || Dungeon.level.solid[c]) break;
			cells.add( c );
			endCell = c;
			if (c == primary.pos) {
				passedPrimary = true;
			} else if (passedPrimary) {
				afterCount++;
				if (afterCount >= CHESS_LIGHT_ARROW_PIERCE) break;
			}
		}
		if (sprite != null && sprite.parent != null && (sprite.visible || Dungeon.level.heroFOV[endCell])) {
			sprite.zap( endCell );
			sprite.parent.add( new com.shatteredpixel.shatteredpixeldungeon.effects.Beam.LightRay(
					sprite.center(),
					com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.raisedTileCenterToWorld( endCell ) ) );
			com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.RAY, 0.7f );
		}
		int[] base = chessLightArrowBaseRange( chessUnit.star );
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
		com.shatteredpixel.shatteredpixeldungeon.ChessKit.Stats st = kit != null ? kit.stats( chessUnit, this, false ) : null;
		for (int c : cells) {
			Char ch = Actor.findChar( c );
			if (ch == null || ch == this || !ch.isAlive() || !isChessOpponent( ch )) continue;
			if (ch instanceof Mob && ((Mob) ch).chessInvulnerable()) continue;
			int dmg = Random.NormalIntRange( base[0], base[1] );
			if (st != null) {
				dmg += st.rollExtraAttackBonus( chessUnit, chessAttackBonus(), chessMaxAttackBonus(), CHESS_LIGHT_ARROW_EXTRA_RATIO );
			}
			int hpBefore = ch.HP;
			if (ch instanceof Mob) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.recordCombatDamage( this, (Mob) ch );
			}
			Char prev = ch.lastHitAttacker;
			ch.lastHitAttacker = this;
			ch.trueDamageFloat = true;
			try {
				ch.damage( dmg, new ChessLightArrowTrueDamage() );
			} finally {
				ch.trueDamageFloat = false;
				ch.lastHitAttacker = prev == this ? null : prev;
			}
			if (kit != null) {
				int lost = Math.max( 0, hpBefore - Math.max( 0, ch.HP ) );
				kit.lifeSteal( this, lost );
			}
		}
		spend( attackDelay() );
	}

	/**
	 * 远程射击结算：命中 35；伤害 11~30；
	 * 防御结算按「无视目标 50% 防御」——即 伤害 − drRoll()×50%（含附伤，整体口径）。
	 */
	private void rangedStrike( Char enemy ) {
		if (enemy == null || !enemy.isAlive()) return;

		if (hit( this, enemy, RANGED_ACC / (float)attackSkill( enemy ), false )) {
			int dmg = Random.NormalIntRange( RANGED_DMG_MIN, RANGED_DMG_MAX );
			int effective = enemy.defenseProc( this, dmg );
			if (effective >= 0) {
				int dr = Math.round( enemy.drRoll() * 0.5f );
				enemy.damageFromPhysicalAttack( Math.max( 0, effective - dr ), this );
			}
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	// ---------------- 治疗药水 ----------------

	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend( TICK );
				return true;
			}
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			if (chessArrowCd > 0 && !silenced) {
				chessArrowCd--;
			}
			// 棋局治疗药水（每波限 1 次）：自身或射程内友军血量 <20% 时投掷，5 回合持续治疗 30/40/50（受治疗增幅）
			if (!potionUsed && !silenced) {
				Mob target = null;
				if (HP * 5 < HT) {
					target = this;
				} else {
					target = findChessLowAlly();
				}
				if (target != null) {
					potionUsed = true;
					int total = chessPotionTotalHeal( chessUnit.star );
					com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
							com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
					if (kit != null) total = kit.amplifyRecovery( this, total, true );
					if (sprite != null && sprite.parent != null && sprite.visible && target != this) {
						((com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite) sprite.parent
								.recycle( com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite.class ))
								.reset( pos, target.pos, new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing(), null );
					}
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
							target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ChessTimedHeal.class )
							.addHeal(this, total, CHESS_POTION_TURNS);
							com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
					if (target != this) {
						com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport( this, target, total, true );
					}
					if (target.sprite != null && target.sprite.visible) {
						target.sprite.showStatus( CharSprite.POSITIVE, "治疗药水" );
					}
					spend( TICK );
					return true;
				}
			}
			return super.act();
		}
		if (!potionUsed) {
			//已在待投掷状态 → 本次行动扔出
			if (healTargetId != -1) {
				Char target = findCharById( healTargetId );
				healTargetId = -1;
				if (target != null && target.isAlive()) {
					potionUsed = true;
					if (sprite != null) sprite.zap( target.pos );
					heal( target );
					spend( TICK );
					return true;
				}
			}
			//自身危急 → 本回合使用药水
			if (HP < HT * POTION_THRESHOLD) {
				potionUsed = true;
				if (sprite != null) {
					sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "potion_self" ) );
				}
				HP = HT;
				spend( TICK );
				return true;
			}
			//发现低血友军 → 下次行动投掷
			Char low = findLowAlly();
			if (low != null) {
				healTargetId = low.id();
			}
		}
		return super.act();
	}

	/** 射程内 + 视线内、血量低于 20% 的友军（取最低者） */
	private Char findLowAlly() {
		Char best = null;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (!(ch instanceof Mob)) continue;
			if (ch.alignment != alignment) continue;
			if (ch.HP >= ch.HT * POTION_THRESHOLD) continue;
			if (Dungeon.level.distance( pos, ch.pos ) > RANGE) continue;
			if (new Ballistica( pos, ch.pos, Ballistica.PROJECTILE ).collisionPos != ch.pos) continue;
			if (best == null || ch.HP < best.HP) best = ch;
		}
		return best;
	}

	private void heal( Char target ) {
		target.HP = target.HT;
		if (target.sprite != null) {
			target.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "potion_heal" ) );
		}
	}

	private Char findCharById( int id ) {
		if (id == -1) return null;
		for (Char ch : Actor.chars()) {
			if (ch.id() == id) return ch;
		}
		return null;
	}

	// ---------------- 存档 ----------------

	/** 棋局射程内血量低于 20% 的友军（取血量比例最低者）。 */
	private Mob findChessLowAlly() {
		if (Dungeon.level == null) return null;
		int maxRange = CHESS_RANGE + chessExtraReach();
		Mob best = null;
		float bestRatio = 2f;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || m == this || !m.isAlive()) continue;
			if (m.chessUnit == null || m.chessShopDisplay || m.chessIntro || !m.dueling) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell( m.pos )) continue;
			if (m.duelTeam != duelTeam) continue;
			if (m.HP * 5 >= m.HT) continue;
			if (Dungeon.level.distance( pos, m.pos ) > maxRange) continue;
			if (new Ballistica( pos, m.pos, Ballistica.PROJECTILE ).collisionPos != m.pos) continue;
			float r = m.HP / (float) Math.max( 1, m.HT );
			if (r < bestRatio) {
				bestRatio = r;
				best = m;
			}
		}
		return best;
	}

	private static final String POTION_USED = "potion_used";
	private static final String HEAL_TARGET = "heal_target_id";
	private static final String CHESS_ARROW_CD = "chess_arrow_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( POTION_USED, potionUsed );
		bundle.put( HEAL_TARGET, healTargetId );
		if (chessUnit != null) bundle.put( CHESS_ARROW_CD, chessArrowCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		potionUsed = bundle.getBoolean( POTION_USED );
		healTargetId = bundle.getInt( HEAL_TARGET );
		if (bundle.contains( CHESS_ARROW_CD )) {
			chessArrowCd = Math.max( 0, bundle.getInt( CHESS_ARROW_CD ) );
		}
	}
}
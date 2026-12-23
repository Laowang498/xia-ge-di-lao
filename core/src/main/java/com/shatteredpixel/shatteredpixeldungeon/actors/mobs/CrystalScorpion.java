/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 水晶巨蝎（CrystalScorpion）：20~24 层稀有怪（每批刷怪池 8% 替换一条怪位）。
 * 数值：生命100、防御3~15、命中36、闪避20、攻击20~36、经验15、移速1，maxLvl 26。
 * 掉落：10% 小水晶盾牌（强化等级 +2~+10，未鉴定）。
 *
 * 特性1·自适应减免：按伤害来源分桶（火/毒/电/冰/魔法/物理/其他）；
 *   首击记录类型不减免，此后每次同类伤害 +40%（无封顶，≥100% 该类完全免疫）；
 *   受到不同类伤害时切换类型并归零重算。
 * 特性3·回合封顶：自身回合内累计所受伤害不超过 25% 最大生命值（其余无效）；
 *   真实伤害(trueDamageFloat)豁免且不占额度；附带状态效果照常生效（同水晶螃蟹口径）。
 *
 * 攻击方式·近战/远程：相邻 → 近战（20~36，单钳）；
 *   不相邻且弹道可视 → 水晶激光（8~12 魔法伤害、命中30、命中附加寒意3回合）；
 *   弹道被挡 → 近身追击（不放风筝）。伤害结算顺序：自适应乘算 → 回合封顶截断。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalScorpionSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class CrystalScorpion extends Mob {

	{
		spriteClass = CrystalScorpionSprite.class;

		HP = HT = 100;
		defenseSkill = 20;

		EXP = 15;
		maxLvl = 26;

		loot = CrystalShield.class;
		lootChance = 0.1f;
	}

	//命中口径：近战 36 / 水晶激光 30
	private static final int MELEE_ACC = 36;
	private static final int LASER_ACC = 30;
	private transient boolean aimingLaser = false;

	//特性1：自适应减免（当前适应类型 + 已累积减免）
	private String adaptType = null;
	private float adaptReduction = 0f;

	//特性3：回合封顶（自身回合内已累计所受伤害）
	private int roundDamageCap() {
		return Math.round(HT * 0.25f);
	}

	@Override
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		if (trueDamageFloat) return Math.min(bonus, room);
		if (chessUnit == null) bonus = Math.round(bonus * (1f - adaptReduction));
		// The normal portion has already been booked by damage() for the current turn.
		int allowed = Math.max(0, roundDamageCap() - damageTakenThisRound);
		int extra = Math.min(Math.min(room, allowed), bonus);
		damageTakenThisRound += extra;
		return extra;
	}

	private int damageTakenThisRound = 0;

	//词条模式·水晶三连：激光命中计数（战斗中的临时状态，不入存档）
	private transient Char laserCountTarget = null;
	private transient int laserHitCount = 0;
	private transient boolean freezeArmed = false;

	/**
	 * 词条模式·水晶三连：记录一次对同一目标的激光命中。
	 * 累计命中 3 次后进入待触发状态，下一次命中该目标的攻击将冻结它。
	 */
	private void countLaserHit( Char target ) {
		if ( !Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) ) return;
		if ( laserCountTarget == target ) {
			laserHitCount++;
		} else {
			laserCountTarget = target;
			laserHitCount = 1;
			freezeArmed = false;
		}
		if ( laserHitCount >= 3 ) freezeArmed = true;
	}

	/**
	 * 词条模式·水晶三连：激光三连命中同一目标后，下一次命中该目标的攻击触发冻结。
	 * 冻结 1 回合（Paralysis），冻结结束后造成目标 10% 最大生命值的魔法伤害。
	 * 换目标即清零（laserCountTarget 不匹配时直接返回）。
	 * @return 本次是否触发了冻结
	 */
	private boolean tryTriggerFreeze( Char target ) {
		if ( !Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) ) return false;
		if ( !freezeArmed || laserCountTarget != target ) return false;

		freezeArmed = false;
		laserHitCount = 0;

		Buff.affect( target, Paralysis.class, 1f );
		if ( target.buff( CrystalFreezeShatter.class ) == null ) {
			Buff.affect( target, CrystalFreezeShatter.class );
		}
		return true;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 20, 36 );
	}

	@Override
	public int attackSkill( Char target ) {
		return aimingLaser ? LASER_ACC : MELEE_ACC;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 3, 15 );
	}

	/**
	 * 自适应伤害分桶（用户确认口径）：火 / 毒 / 电 / 冰 / 魔法 / 物理 / 其他。
	 * 火=Burning 灼烧；毒=Poison/Corrosion（酸雾经 Corrosion 结算）；
	 * 电=WandOfLightning、冰=WandOfFrost（对齐全能护甲的来源判定）；
	 * 魔法=AntiMagic.RESISTS 集合内来源（法杖/诅咒/魔法弹等）；
	 * 物理=Char 近战 / MissileWeapon 投掷；其余（陷阱、炸弹等）归为其他。
	 * 注意：元素判定必须先于魔法判定——两把法杖本身也在 RESISTS 集合内。
	 */
	private String damageType( Object src ) {
		if ( src == null ) return "other";
		if ( src instanceof Burning ) return "fire";
		if ( src instanceof Poison || src instanceof Corrosion ) return "poison";
		if ( src instanceof WandOfLightning ) return "shock";
		if ( src instanceof WandOfFrost ) return "ice";
		if ( AntiMagic.RESISTS.contains( src.getClass() ) ) return "magic";
		if ( src instanceof Char || src instanceof MissileWeapon ) return "physical";
		return "other";
	}

	/**
	 * 特性1 自适应减免 + 特性3 回合封顶。
	 * 结算顺序：真实伤害豁免 → 自适应乘算减免 → 回合封顶（25%×HT）截断 → 交父类结算。
	 * 仅免疫伤害数值：附带的状态效果在 attackProc/defenseProc 流程附加，天然不受影响。
	 */
	@Override
	public void damage( int dmg, Object src ) {

		if ( dmg > 0 && !trueDamageFloat ) {

			String type = damageType( src );
			//1) 自适应：同类每次 +40%（无封顶）；换类型归零重算（地牢之奕棋子不再具有适应效果）
			if ( chessUnit == null ) {
				if ( type.equals( adaptType ) ) {
					adaptReduction = Math.min( 1f, adaptReduction + 0.4f );
				} else {
					adaptType = type;
					adaptReduction = 0f;
				}
				if ( adaptReduction > 0f ) {
					dmg = Math.round( dmg * (1f - adaptReduction) );
				}
			}

			//1.5) 魔抗：魔法类伤害额外减免 Random(5,20)（下限 0）
			if ( type.equals( "magic" ) ) {
				dmg = Math.max( 0, dmg - Random.NormalIntRange( 5, 20 ) );
			}

			//2) 回合封顶：本回合累计受伤不超过 25% 最大生命值
			int cap = roundDamageCap();
			int allowed = Math.max( 0, cap - damageTakenThisRound );
			boolean truncated = false;
			if ( dmg > allowed ) {
				truncated = true;
				dmg = allowed;
			}
			damageTakenThisRound += dmg;

			if ( dmg <= 0 ) {
				//完全免疫（自适应≥100%）或本回合额度耗尽
				if ( sprite != null ) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
				}
				return;
			}
			if ( truncated && sprite != null ) {
				//封顶截断：结算允许的部分并提示无效
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
		}

		super.damage( dmg, src );
	}

	@Override
	protected boolean act() {
		damageTakenThisRound = 0; //自身回合开始重置封顶额度
		return super.act();
	}

	//词条模式·水晶三连：近战命中同样可作为「第 4 次攻击」触发冻结
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if ( enemy != null && enemy.isAlive() ) {
			tryTriggerFreeze( enemy );
		}
		return damage;
	}

	// ---------------- 近战 / 远程（水晶激光） ----------------

	@Override
	protected boolean canAttack( Char enemy ) {
		if (chessSkillsSealed()) return super.canAttack(enemy);
		if ( chessUnit != null ) {
			//地牢之弈射手定位：激光射程 4 格（装备可额外加长）
			return super.canAttack( enemy )
					|| ( Dungeon.level.distance( pos, enemy.pos ) <= Scorpio.CHESS_RANGE + chessExtraReach()
					&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos );
		}
		return super.canAttack( enemy )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessSkillsSealed()) return super.doAttack(enemy);

		//相邻近战；弹道被挡（不可达目标）同样转近战追击
		if ( Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos ) {

			return super.doAttack( enemy );

		} else {

			if ( sprite != null && (sprite.visible || enemy.sprite.visible) ) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}

	//用于区分近战与远程魔法伤害（注册进 AntiMagic.RESISTS，可被抗魔减免）
	public static class CrystalLaser {}

	public void onZapComplete() {
		zap();
		next();
	}

	private void zap() {
		if ( chessUnit != null ) {
			spendRangedAttack( 1f );
		} else {
			spend( 1f );
		}

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if ( enemy == null || !enemy.isAlive() ) {
			return;
		}

		//命中 30（对目标闪避）走标准命中管线（魔法判定：命中率翻倍）
		aimingLaser = true;
		boolean hitRanged;
		try {
			hitRanged = hit( this, enemy, true );
		} finally {
			aimingLaser = false;
		}

		if ( hitRanged ) {
			if ( chessUnit != null ) {
				//地牢之奕：对非 BOSS 造成 5% 最大生命值魔法伤害，对 BOSS 造成 10~23 / 13~26 / 15~30 魔法伤害
				int dmg = chessLaserDamage( enemy );
				dealChessSkillDamage( enemy, dmg, new CrystalLaser() );
				if ( enemy.isAlive() ) {
					Buff.affect( enemy, Chill.class, 3f );
				}
				return;
			}

			//8~12 魔法伤害：不吃护甲 DR、可被抗魔减免
			//2026-10-27 隐藏设定：并入同一次激光伤害 —— 附带目标最大生命值 5% 的魔法伤害（词条模式 10%）
			float hpPct = Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) ? 0.10f : 0.05f;
			int dmg = Random.NormalIntRange( 8, 12 ) + Math.round( enemy.HT * hpPct );
			int shieldAtHit = enemy.shielding();
			enemy.damage( dmg, new CrystalLaser() );

			//2026-11-01 玩家口径：困难词条挑战下，激光额外造成目标当前护盾 20% 的伤害，
			//这部分只扣护盾、绝不溢出到血量（复用羊角锤的 burnShield）
			if (BossAffixFuncs.harderAffixChallenge() && shieldAtHit > 0 && enemy.isAlive()){
				ShieldBuff.burnShield( enemy, Math.round( shieldAtHit * 0.20f ) );
			}

			if ( enemy.isAlive() ) {
				Buff.affect( enemy, Chill.class, 3f ); //寒意 3 回合（原版 Chill）

				//词条模式·水晶三连：先判定本次是否触发冻结（第 4 次），再记录本次激光命中
				tryTriggerFreeze( enemy );
				countLaserHit( enemy );
			}

			if ( !enemy.isAlive() && enemy == Dungeon.hero ) {
				Badges.validateDeathFromEnemyMagic();
				Dungeon.fail( this );
				GLog.n( Messages.get( this, "laser_kill" ) );
			}
		} else {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	/** 地牢之奕水晶激光伤害：按星级 5~10 / 10~15 / 20~25 基础魔法伤害 + 5% / 10% / 15% 目标最大生命值；BOSS 维持 10~23 / 13~26 / 15~30。 */
	public static int chessLaserMaxHpPct(int star) {
		return star >= 3 ? 15 : star == 2 ? 10 : 5;
	}

	public static int chessLaserBaseMin(int star) {
		return star >= 3 ? 20 : star == 2 ? 10 : 5;
	}

	public static int chessLaserBaseMax(int star) {
		return star >= 3 ? 25 : star == 2 ? 15 : 10;
	}

	private int chessLaserDamage( Char target ) {
		int star = chessUnit != null ? Math.max( 1, chessUnit.star ) : 1;
		boolean isBoss = (target instanceof Mob && ((Mob) target).chessBoss)
				|| Char.hasProp( target, Property.BOSS )
				|| Char.hasProp( target, Property.MINIBOSS );
		if ( isBoss ) {
			if ( star >= 3 ) return Random.NormalIntRange( 15, 30 );
			if ( star == 2 ) return Random.NormalIntRange( 13, 26 );
			return Random.NormalIntRange( 10, 23 );
		}
		int base = Random.NormalIntRange( chessLaserBaseMin( star ), chessLaserBaseMax( star ) );
		return Math.max( 1, base + Math.round( target.HT * (chessLaserMaxHpPct( star ) / 100f) ) );
	}

	// ---------------- 掉落 ----------------

	//10% 小水晶盾牌（强化等级 +2~+10，未鉴定）
	@Override
	public Item createLoot() {
		return new CrystalShield().upgrade( Random.NormalIntRange( 2, 10 ) );
	}

	// ---------------- 存档 ----------------

	private static final String ADAPT_TYPE = "adaptType";
	private static final String ADAPT_REDUCTION = "adaptReduction";
	private static final String TAKEN_THIS_ROUND = "damageTakenThisRound";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if ( adaptType != null ) bundle.put( ADAPT_TYPE, adaptType );
		bundle.put( ADAPT_REDUCTION, adaptReduction );
		bundle.put( TAKEN_THIS_ROUND, damageTakenThisRound );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		adaptType = bundle.contains( ADAPT_TYPE ) ? bundle.getString( ADAPT_TYPE ) : null;
		adaptReduction = bundle.getFloat( ADAPT_REDUCTION );
		damageTakenThisRound = bundle.getInt( TAKEN_THIS_ROUND );
	}

	/**
	 * 词条模式·水晶三连：冻结结束后的延迟结算标记。
	 * 由水晶巨蝎在冻结目标时附加；待冻结（Paralysis）结束后结算目标 10% 最大生命值的魔法伤害并自解。
	 * 至少等待 1 回合，避免目标免疫麻痹时立即结算；伤害来源用 CrystalLaser，与激光同为「魔法伤害」口径。
	 */
	public static class CrystalFreezeShatter extends Buff {

		private float wait = 1f;

		@Override
		public boolean act() {
			wait -= TICK;
			if ( wait <= 0 && target.buff( Paralysis.class ) == null ) {
				int dmg = Math.round( target.HT * 0.1f );
				target.damage( dmg, new CrystalLaser() );
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String WAIT = "wait";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( WAIT, wait );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			wait = bundle.getFloat( WAIT );
		}
	}
}
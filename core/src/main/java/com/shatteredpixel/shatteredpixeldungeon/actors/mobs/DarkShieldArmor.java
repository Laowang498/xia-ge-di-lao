/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗持盾战甲（DarkShieldArmor）
 *
 * 属性：HP200 / 攻20~40 / 防6~25（困难词条固定40）/ 命中60 / 闪避30 / 经验10。
 * 免疫中毒伤害与中毒BUFF。
 *
 * 盾牌：500 血。已索敌且盾未碎时，远程物理投掷伤害减免 50%，盾牌扣除被减免的部分；
 * 魔法飞弹、真实伤害、未索敌的突袭不减免。盾碎后永久失效并切换无盾外观。
 *
 * 攻击命中玩家：沿自身→玩家方向击退 1 格；若落点被墙体阻挡，
 * 追加麻痹 1 回合 + 15% 最大生命值真实伤害。
 *
 * 技能·铜墙铁壁：自身 100 护盾 + 50% 伤害减免 6 回合；
 * 3 格内最近友军获得 50 护盾 + 25% 伤害减免 6 回合。初始冷却 3，之后 12。
 *
 * 技能持续期间每次施放至多反击 1 次（反弹伤害为物理，过攻击者护甲）：
 * 有盾：盾牌吸收远程物理伤害时，反弹「盾牌实际吸收的量」的 100%（即被减免的那 50%）。
 * 无盾：自身受物理攻击时，反弹「伤害减免前的原伤害」的 50%。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BulwarkShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IronWallGuardBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkShieldArmorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DarkShieldArmor extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		ironWallCooldown = Math.max(0, ironWallCooldown - turns);
	}

	public static final int SHIELD_HP = 500;

	private static final int IRON_WALL_INITIAL = 3;
	public static final int IRON_WALL_COOLDOWN = 12;
	private static final int IRON_WALL_RANGE = 3;
	private static final float IRON_WALL_TURNS = 6f;

	private static final float RANGED_REDUCTION = 0.5f;

	{
		spriteClass = DarkShieldArmorSprite.class;

		HP = HT = 200;
		defenseSkill = 30;
		EXP = 10;
		maxLvl = 30;

		immunities.add( Poison.class );

		lootChance = 0f;
	}

	private final ShieldPool shield = new ShieldPool( SHIELD_HP );
	private boolean shatterFx = false;

	private int ironWallCooldown = IRON_WALL_INITIAL;

	//技能·铜墙铁壁·反击：本次施放是否已用掉那 1 次反击
	private boolean reflectUsed = false;

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 20, 40 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 60;
	}

	@Override
	public int drRoll() {
		if (BossAffixFuncs.harderAffixChallenge()) {
			return 40;
		}
		return Random.NormalIntRange( 6, 25 );
	}

	@Override
	public int[] displayDamageRange() {
		return new int[]{ 20, 40 };
	}

	@Override
	public int[] displayDefenseRange() {
		return BossAffixFuncs.harderAffixChallenge() ? new int[]{ 40, 40 } : new int[]{ 6, 25 };
	}

	//=========================== 盾牌 ===========================

	@Override
	public ShieldPool shieldPool() {
		return shield;
	}

	public boolean shieldBroken() {
		return shield.broken();
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (dmg > 0 && !shield.broken() && enemySeen && ShieldPool.rangedMissile( src ) != null) {
			MissileWeapon missile = ShieldPool.rangedMissile( src );

			//开天双刃巨斧：无视投掷物削减——先对盾固定200点；盾存活则本次伤害全额扣盾，盾碎则本次伤害落本体
			if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
				boolean shieldAlive = shield.applyFlatShieldDamage(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
				}
				if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
					Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
				}
				checkShatter();
				if (shieldAlive){
					shield.absorbMelee( dmg, src );
					if (sprite != null) {
						sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
					}
					if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
						Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
					}
					checkShatter();
					return;
				}
				super.damage( dmg, src );
				return;
			}

			//小投斧：盾牌对该武器的削减降低25%（相对口径，2026-11-03）
			float ratio = ShieldPool.adjustRatio( RANGED_REDUCTION, missile );
			int blocked = Math.max( 1, Math.round( dmg * ratio ) );
			shield.absorbRangedRatio( dmg, ratio );

			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();

			//技能·铜墙铁壁·有盾反击：盾牌挨打才算，反弹盾牌实际吸收的量
			reflectTo( src instanceof Char ? (Char) src : null, blocked );

			super.damage( Math.max( 0, dmg - blocked ), src );
			return;
		}

		super.damage( dmg, src );
	}

	private void checkShatter() {
		if (!shield.broken() || shatterFx) {
			return;
		}
		shatterFx = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shield_break" ) );
			if (sprite instanceof DarkShieldArmorSprite) {
				((DarkShieldArmorSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "shield_break_log" ) );
		}
	}

	//=========================== 攻击击退 ===========================

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean hit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (hit && enemy == Dungeon.hero && enemy.isAlive()) {
			knockbackHero( enemy );
		}
		return hit;
	}

	private void knockbackHero( Char hero ) {
		if (hero.rooted) {
			return;
		}
		int w = Dungeon.level.width();
		int hx = hero.pos % w, hy = hero.pos / w;
		int mx = pos % w, my = pos / w;

		int dx = Integer.compare( hx - mx, 0 );
		int dy = Integer.compare( hy - my, 0 );
		if (dx == 0 && dy == 0) {
			return;
		}

		int dest = hero.pos + (dy < 0 ? -w : dy > 0 ? w : 0) + (dx < 0 ? -1 : dx > 0 ? 1 : 0);

		boolean wall = false;
		if (dest >= 0 && dest < Dungeon.level.length()
				&& Dungeon.level.insideMap( dest ) && Dungeon.level.pit[dest]) {
			//悬崖格：不位移，也不按撞墙追加效果（避免把玩家推进深渊）
			return;
		}
		if (dest < 0 || dest >= Dungeon.level.length()
				|| !Dungeon.level.insideMap( dest )
				|| Dungeon.level.solid[dest]
				|| !Dungeon.level.passable[dest]) {
			wall = true;
		} else if (Actor.findChar( dest ) != null) {
			//被其他单位挡住：不位移，也不按撞墙追加效果
			return;
		} else {
			ScrollOfTeleportation.appear( hero, dest );
		}

		if (wall && hero.isAlive()) {
			hero.sprite.showStatus( CharSprite.WARNING, Messages.get( this, "wall_crash" ) );
			Buff.prolong( hero, Paralysis.class, 1f );

			int dmg = Math.max( 1, Math.round( hero.HT * 0.15f ) );
			hero.trueDamageFloat = true;
			try {
				hero.damage( dmg, this );
			} finally {
				hero.trueDamageFloat = false;
			}

			if (!hero.isAlive()) {
				Dungeon.fail( this );
			}
		}
	}

	//=========================== 技能·铜墙铁壁 ===========================

	@Override
	protected boolean act() {
		//盾牌可能被外部效果直接打碎（BoulderFall / 华山力斧 ClawWeapon 等直接调用 shieldPool().shatter()），
		//这些路径不经过 damage() 的远程减免分支，故每回合补一次碎盾检查，确保外观/特效/日志同步。
		checkShatter();

		//沉默（2026-12-01）：铜墙铁壁属于主动技能，沉默期间冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (paralysed == 0 && ironWallCooldown > 0 && !silenced) {
			ironWallCooldown--;
		}

		if (ironWallCooldown <= 0 && canCastIronWall()) {
			castIronWall();
			return true;
		}

		return super.act();
	}

	private boolean canCastIronWall() {
		return paralysed == 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)
				&& state == HUNTING
				&& enemy != null
				&& enemy != this
				&& enemy.isAlive();
	}

	private void castIronWall() {
		ironWallCooldown = chessCastCooldown(IRON_WALL_COOLDOWN);
		reflectUsed = false;
		spend( 1f );

		if (sprite != null) {
			sprite.zap( enemy.pos );
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "skill_cast" ) );
		}
		CellEmitter.get( pos ).burst( ShadowParticle.UP, 6 );
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE, 0.8f, 1f );

		//自身：100 护盾 + 50% 减伤
		BulwarkShieldBuff selfShield = Buff.affect( this, BulwarkShieldBuff.class );
		selfShield.setShieldFor( 100, IRON_WALL_TURNS );
		IronWallGuardBuff selfGuard = Buff.affect( this, IronWallGuardBuff.class, IRON_WALL_TURNS );
		selfGuard.setFactor( 0.5f );

		//3 格内最近友军：50 护盾 + 25% 减伤
		Char ally = nearestAlly();
		if (ally != null) {
			BulwarkShieldBuff allyShield = Buff.affect( ally, BulwarkShieldBuff.class );
			allyShield.setShieldFor( 50, IRON_WALL_TURNS );
			IronWallGuardBuff allyGuard = Buff.affect( ally, IronWallGuardBuff.class, IRON_WALL_TURNS );
			allyGuard.setFactor( 0.75f );

			if (ally.sprite != null) {
				ally.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "ally_buff" ) );
			}
			CellEmitter.get( ally.pos ).burst( ShadowParticle.UP, 4 );
		}
	}

	private Char nearestAlly() {
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.alignment != alignment) {
				continue;
			}
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d <= IRON_WALL_RANGE && d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	//=========================== 技能·铜墙铁壁·反击 ===========================

	@Override
	public int defenseProc( Char enemy, int damage ) {
		int result = super.defenseProc( enemy, damage );

		//技能·铜墙铁壁·无盾反击：盾碎后改为自身挨物理打时反弹「减免前原伤害」的 50%。
		//此处 damage 是「技能 50% 减伤已生效、护甲 DR 未扣」的数值，正好就是原伤害的一半，
		//故直接用它，不再乘 0.5。（DR 在 defenseProc 返回后才由 Char.attack 扣除）
		if (damage > 0 && shield.broken() && enemy != null && enemy.alignment != alignment) {
			reflectTo( enemy, damage );
		}
		return result;
	}

	/** 技能期间的一次性反击判定：技能不在或本次已用过则失败，否则占用名额返回 true。 */
	private boolean tryConsumeReflect() {
		if (reflectUsed || buff( IronWallGuardBuff.class ) == null) {
			return false;
		}
		reflectUsed = true;
		return true;
	}

	/** 反弹物理伤害给攻击者（过攻击者护甲）。amount 为反弹基数，1 次技能只反 1 次。 */
	private void reflectTo( Char attacker, int amount ) {
		if (attacker == null || !attacker.isAlive() || amount <= 0) {
			return;
		}
		if (attacker.alignment == alignment || !tryConsumeReflect()) {
			return;
		}

		int reflected = Math.max( 0, amount - attacker.drRoll() );
		if (reflected <= 0) {
			return;
		}

		attacker.damage( reflected, this );
		if (attacker.sprite != null) {
			attacker.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( reflected ) );
		}
		if (!attacker.isAlive() && attacker == Dungeon.hero) {
			Dungeon.fail( this );
		}
	}

	//=========================== 存档 ===========================

	private static final String IRON_WALL_CD = "iron_wall_cd";
	private static final String SHATTER_FX = "shatter_fx";
	private static final String REFLECT_USED = "reflect_used";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		shield.store( bundle );
		bundle.put( IRON_WALL_CD, ironWallCooldown );
		bundle.put( SHATTER_FX, shatterFx );
		bundle.put( REFLECT_USED, reflectUsed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( "shield_hp" )) {
			shield.restore( bundle );
		}
		ironWallCooldown = bundle.contains( IRON_WALL_CD )
				? bundle.getInt( IRON_WALL_CD ) : IRON_WALL_INITIAL;
		shatterFx = shield.broken() || bundle.getBoolean( SHATTER_FX );
		reflectUsed = bundle.getBoolean( REFLECT_USED );
	}
}

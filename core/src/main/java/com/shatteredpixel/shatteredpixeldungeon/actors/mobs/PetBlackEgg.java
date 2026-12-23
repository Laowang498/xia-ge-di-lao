/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 驯服黑蛋（PetBlackEgg）——宠物雪蛋在祭坛事件死亡后转化的纯战斗型宠物。
 *
 * 数值：等级 0~12；HT = 50 + 等级×4；攻击 (2+等级×0.5)~(15+等级)；
 *       防御 0~(5+等级)；命中 20+等级；闪避 14；攻速 1；脱战 2 回合后每回合 +1 HP。
 * 击杀：目标 EXP×2；回复 50% 最大生命；永久 +2 最大生命。
 * 召唤物戒指：每累计 3 次击杀 +1 最大攻击力（永久）；攻击吸血 20%（仅佩戴时）。
 * 魔抗 5~10：由 MobAffixFuncs.magicResistRoll 统一接入。
 * 技能·暗影斩杀：冷却 220 回合；自动锁定 3 格内非 BOSS/非飞行敌人，
 *       1 回合黑雾化后处决目标并出现在目标原格。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetEggMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BlackEggSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class PetBlackEgg extends DirectableAlly {

	public static final int MAX_LEVEL = 12;
	public static final int BASE_HT = 50;
	public static final int SKILL_COOLDOWN = 220;

	public int petLevel = 0;
	public int petExp = 0;
	/** 击杀永久增加的最大生命。 */
	public int bonusHt = 0;
	/** 召唤物戒指每 3 次击杀永久增加的最大攻击力。 */
	public int bonusMaxAtk = 0;
	/** 累计击杀次数。 */
	public int kills = 0;

	/** 暗影斩杀冷却。 */
	private int cooldown = 0;
	/** >=0 表示技能演出中（剩余回合）。 */
	private int castingTurns = -1;
	private int skillTargetPos = -1;

	/** 连续脱战回合。 */
	private int idleHealTurns = 0;

	{
		spriteClass = BlackEggSprite.class;

		HP = HT = BASE_HT;
		defenseSkill = 14;
		EXP = 0;
		maxLvl = 0;

		alignment = Alignment.ALLY;
		state = WANDERING;
		attacksAutomatically = true;
	}

	//======================== 数值 ========================

	@Override
	public int damageRoll() {
		int min = 2 + (petLevel / 2);              //2 + 等级×0.5（向下取整）
		int max = 15 + petLevel + bonusMaxAtk;     //戒指每 3 杀 +1 最大攻击
		return Random.NormalIntRange( min, Math.max(min, max) );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20 + petLevel;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 5 + petLevel );
	}

	/** 攻速 1（默认攻击间隔）。 */
	@Override
	public float attackDelay() {
		return super.attackDelay();
	}

	/** 当前最大生命按等级公式 + 击杀永久加成。 */
	private int calcHT() {
		return BASE_HT + petLevel * 4 + bonusHt;
	}

	//======================== 攻击 / 击杀奖励 ========================

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		int hpBefore = (enemy != null) ? enemy.HP : 0;
		boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );

		if (enemy != null) {
			int dealt = Math.max( 0, hpBefore - Math.max( 0, enemy.HP ) );
			//召唤物戒指：攻击吸血 20%
			if (dealt > 0 && SummonRing.isWorn()) {
				heal( Math.round( dealt * 0.20f ), false );
			}
			if (!enemy.isAlive()) {
				onKill( enemy );
			}
		}
		return result;
	}

	/** 击杀结算：双倍经验、回 50% 最大生命、永久 +2 最大生命、戒指每 3 杀 +1 最大攻击。 */
	public void onKill( Char enemy ) {
		int gained = 1;
		if (enemy instanceof Mob) {
			int exp = ((Mob) enemy).EXP;
			gained = exp > 0 ? exp * 2 : 1;
		}
		gainExp( gained );

		heal( Math.max( 1, Math.round( HT * 0.5f ) ), true );

		bonusHt += 2;
		HT += 2;
		HP += 2;
		kills++;

		if (SummonRing.isWorn() && kills % 3 == 0) {
			bonusMaxAtk++;
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "atk_up" ) );
			}
		}

		PetSnowEgg.syncMemory( this );
	}

	private void heal( int amount, boolean show ) {
		if (amount <= 0 || HP >= HT) return;
		int healed = Math.min( amount, HT - HP );
		if (healed <= 0) return;
		HP += healed;
		if (show && sprite != null && sprite.visible) {
			sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
		}
	}

	//======================== 成长 ========================

	public int maxExp() {
		return Math.round( (5 + Math.max( 1, petLevel ) * 5) * 0.7f );
	}

	public void gainExp( int amount ) {
		if (amount <= 0) return;
		petExp += amount;
		while (petLevel < MAX_LEVEL && petExp >= maxExp()) {
			petExp -= maxExp();
			petLevel++;
			int oldHT = HT;
			HT = calcHT();
			HP = Math.min( HT, HP + Math.max( 0, HT - oldHT ) );
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "levelup" ) );
			}
		}
		PetSnowEgg.syncMemory( this );
	}

	//======================== 每回合：技能 / 脱战回血 ========================

	@Override
	protected boolean act() {

		if (Dungeon.level == null) {
			diactivate();
			return true;
		}

		if (castingTurns >= 0) {
			castingTurns--;
			if (castingTurns < 0) {
				finishSkill();
			}
			spend( TICK );
			return true;
		}

		if (cooldown > 0) cooldown--;

		if (tryCastSkill()) {
			return true;
		}

		boolean result = super.act();

		boolean inCombat = enemy != null && enemy.isAlive();
		if (inCombat) {
			idleHealTurns = 0;
		} else {
			idleHealTurns++;
			if (idleHealTurns >= 2 && HP < HT) {
				heal( 1, false );
			}
		}

		return result;
	}

	//======================== 暗影斩杀 ========================

	private boolean tryCastSkill() {
		if (cooldown > 0 || castingTurns >= 0) return false;

		Char target = findSkillTarget();
		if (target == null) return false;

		castingTurns = 1;
		skillTargetPos = target.pos;
		cooldown = SKILL_COOLDOWN;

		//自身化为黑雾：不可选中 + 技能动画
		invisible += 1000;
		if (sprite instanceof BlackEggSprite) {
			((BlackEggSprite) sprite).castSkill();
		}
		CellEmitter.get( pos ).burst( ShadowParticle.UP, 20 );

		//目标逐渐变黑
		if (target.sprite != null) {
			target.sprite.alpha( 0.45f );
			target.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "locked" ) );
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "skill" ) );
		}

		spend( TICK );
		return true;
	}

	private Char findSkillTarget() {
		if (Dungeon.level == null || fieldOfView == null) return null;

		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		int bestHP = Integer.MAX_VALUE;

		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.invisible > 0) continue;
			if (ch.alignment != Alignment.ENEMY) continue;
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			if (Dungeon.level.distance( pos, ch.pos ) > 3) continue;
			if (invalidSkillTarget( ch )) continue;

			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist || (d == bestDist && ch.HP < bestHP)) {
				bestDist = d;
				bestHP = ch.HP;
				best = ch;
			}
		}
		return best;
	}

	private boolean invalidSkillTarget( Char ch ) {
		if (ch == null || !ch.isAlive()) return true;
		if (ch.flying) return true;
		if (Char.hasProp( ch, Property.BOSS ) || Char.hasProp( ch, Property.MINIBOSS )) return true;
		return ch.isInvulnerable( getClass() );
	}

	private void finishSkill() {
		Char target = null;
		if (skillTargetPos >= 0 && skillTargetPos < Dungeon.level.length()) {
			target = Actor.findChar( skillTargetPos );
		}

		if (target != null && target.isAlive() && !invalidSkillTarget( target )) {
			if (target.sprite != null) {
				target.sprite.alpha( 1f );
				target.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "execute" ) );
			}
			CellEmitter.get( target.pos ).burst( ShadowParticle.UP, 30 );

			//处决：直接致死（非 BOSS/非飞行；绕过普通护盾与减伤）
			target.HP = 0;
			target.die( this );
			onKill( target );
		}

		//自身出现在目标原格；目标格不可用时留在原地
		int dest = skillTargetPos;
		if (dest >= 0 && dest < Dungeon.level.length()
				&& Dungeon.level.insideMap( dest ) && Dungeon.level.passable[dest]
				&& Actor.findChar( dest ) == null ) {
			pos = dest;
			CellEmitter.get( pos ).burst( ShadowParticle.UP, 16 );
			if (sprite != null) {
				sprite.place( pos );
			}
			Dungeon.level.occupyCell( this );
		}

		invisible = Math.max( 0, invisible - 1000 );
		if (sprite != null) {
			sprite.alpha( 1f );
			sprite.idle();
		}
		castingTurns = -1;
		skillTargetPos = -1;
	}

	/** 技能演出中不可被攻击/选中。 */
	@Override
	public boolean isInvulnerable( Class effect ) {
		return castingTurns >= 0 || super.isInvulnerable( effect );
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (castingTurns >= 0 && sprite != null) {
			sprite.alpha( 0.2f );
		}
	}

	//======================== 死亡 / 记忆 ========================

	@Override
	public void die( Object cause ) {
		boolean altar = SnowEgg.isAltarDeath( this );
		super.die( cause );

		if (Dungeon.hero != null) {
			PetEggMemory mem = Buff.affect( Dungeon.hero, PetEggMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.isBlack = true;
			mem.leftBehind = false;
			PetSnowEgg.capture( this, mem );
		}

		if (altar) {
			//黑蛋宠物再在祭坛死亡：保持黑蛋宠物形态（0 级重生），不额外生成野生黑蛋
			//由进层保底按记忆复活。
		}

		GLog.n( Messages.get( this, "die" ) );
	}

	//======================== 描述 / 存档 ========================

	@Override
	public String description() {
		return Messages.get( this, "desc",
				petLevel, petExp, maxExp(), HP, HT,
				2 + (petLevel / 2), 15 + petLevel + bonusMaxAtk,
				5 + petLevel, 20 + petLevel, kills, bonusMaxAtk,
				cooldown );
	}

	private static final String LEVEL      = "petblackegg_level";
	private static final String EXP_KEY    = "petblackegg_exp";
	private static final String BONUS_HT   = "petblackegg_bonus_ht";
	private static final String BONUS_ATK  = "petblackegg_bonus_atk";
	private static final String KILLS      = "petblackegg_kills";
	private static final String COOLDOWN   = "petblackegg_cooldown";
	private static final String CASTING    = "petblackegg_casting";
	private static final String SKILL_POS  = "petblackegg_skill_pos";
	private static final String IDLE_HEAL  = "petblackegg_idle_heal";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEVEL, petLevel );
		bundle.put( EXP_KEY, petExp );
		bundle.put( BONUS_HT, bonusHt );
		bundle.put( BONUS_ATK, bonusMaxAtk );
		bundle.put( KILLS, kills );
		bundle.put( COOLDOWN, cooldown );
		bundle.put( CASTING, castingTurns );
		bundle.put( SKILL_POS, skillTargetPos );
		bundle.put( IDLE_HEAL, idleHealTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		petLevel = bundle.getInt( LEVEL );
		petExp = bundle.getInt( EXP_KEY );
		bonusHt = bundle.getInt( BONUS_HT );
		bonusMaxAtk = bundle.getInt( BONUS_ATK );
		kills = bundle.getInt( KILLS );
		cooldown = bundle.getInt( COOLDOWN );
		castingTurns = bundle.contains( CASTING ) ? bundle.getInt( CASTING ) : -1;
		skillTargetPos = bundle.contains( SKILL_POS ) ? bundle.getInt( SKILL_POS ) : -1;
		idleHealTurns = bundle.getInt( IDLE_HEAL );

		int savedHP = HP;
		HT = calcHT();
		HP = Math.max( 1, Math.min( savedHP, HT ) );
	}
}

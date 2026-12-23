/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·装甲主动技【石巨像】召唤物：
 * - 生命 = 120 + [玩家最大生命 × 0.3]（召唤时结算）；词条挑战模式下额外 +200；
 * - 普攻 10~25 物理（受「法术增幅」魔法戒指倍率 + 「召唤物攻击增幅」加强；后者由 Char.attack 统一乘算）；
 * - 防御 0~12（词条挑战模式下 2~17，最小+2最大+5）；命中 50；闪避 12；使用砸击攻击（无巨型属性，可正常过门）；
 * - 跟随玩家、跨层跟随、存续 100 回合（剩余回合由英雄侧 ColossusTracker 携带）；
 * - T4 天赋「猛击」：每累计 3 次攻击 → 下次行动标记落石区（ElfColossusFuncs.markSmash）；
 * - T4 天赋「保护我！」：ColossusProtectTeleport 期间每回合瞬移靠近玩家（ElfColossusFuncs.protectStep）；
 * - 佩戴召唤物戒指时：每 3 次攻击获得「18% 最大生命值」护盾，持续 3 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StoneColossusSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class StoneColossus extends Mob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	/** 存续回合（跨层跟随的总额度）。 */
	public static final float LIFE_TURNS = 100f;

	/**
	 * 「永久宠物」口径的存续值（2026-10-16 福星系统 2500 层奖励）：
	 * life ≥ 此值即视为永久宠物——存续不衰减、死亡不清跨层追踪、进入新楼层自动满血复活。
	 * （复用 ElfColossusFuncs 的跨层跟随机制，无需新增独立宠物类）
	 */
	public static final float PET_LIFE = 999999f;

	{
		spriteClass = StoneColossusSprite.class;

		EXP = 0;
		maxLvl = 0;

		properties.add( Property.INORGANIC );
		//不带 LARGE 巨型属性：可正常过门（LARGE 会因非 openSpace 而挡住门口格）

		alignment = Char.Alignment.ALLY;

		HUNTING = new ColossusHunting();
		state = HUNTING;
	}

	/** 剩余存续回合（读档保留；跨层由英雄侧跟踪器携带）。 */
	public float life = LIFE_TURNS;

	/** 累计攻击次数（天赋「猛击」：每 3 次触发落石标记）。 */
	public int attackCount = 0;

	/** 是否为「永久宠物」（福星系统 2500 层奖励）：存续不衰减、死亡不清跨层追踪。 */
	public boolean isPet(){
		return life >= PET_LIFE;
	}

	/** 召唤物戒指护盾计数（每 3 次攻击）。 */
	public int ringAttackCount = 0;

	/** 猛击：已达成 3 次攻击，等待"下次行动"标记落石区。 */
	public boolean pendingSmash = false;

	/** 跨层携带时的静默移除标记（不移除英雄侧追踪）。 */
	public transient boolean keepTrackerOnDie = false;

	/** 在指定格召唤一只石巨像（属性基于玩家最大生命）。 */
	public static StoneColossus spawnAt( Hero hero, int pos, float life ){

		if (Dungeon.level == null || !Dungeon.level.insideMap( pos )) return null;

		StoneColossus c = new StoneColossus();

		int maxHp = 120 + Math.round( (hero != null ? hero.HT : 0) * 0.3f );
		//词条挑战模式：召唤物基础生命值 +200（初次召唤与跨层重生均走此入口）
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )){
			maxHp += 200;
		}
		c.HT = c.HP = Math.max( 1, maxHp );
		c.life = life;

		//精灵召唤物标记（同时被 SummonRingFuncs.isSummon 识别 → 召唤物戒指增幅生效）
		Buff.affect( c, ElementalGuardAlly.class );

		GameScene.add( c );

		//sprite 就绪（正常战斗流程）→ 播放瞬移落位表现；场景载入早期（sprite 未建）→ 直接落位
		if (c.sprite != null){
			ScrollOfTeleportation.appear( c, pos );
		} else {
			c.pos = pos;
			Dungeon.level.occupyCell( c );
		}

		return c;
	}

	// ==================================================================
	// 行动
	// ==================================================================

	@Override
	protected boolean act(){

		//存续计时 + 同步追踪（跨层携带）
		if (isPet()){
			//永久宠物：存续不衰减，也不会自然消亡
			life = PET_LIFE;
		} else {
			life -= TICK;
			if (life <= 0f){
				expire();
				return true;
			}
		}
		ElfColossusFuncs.setTracker( life );

		//天赋「保护我！」：瞬移靠近状态优先占用行动
		if (buff( ElfColossusFuncs.ColossusProtectTeleport.class ) != null){
			ElfColossusFuncs.protectStep( this );
			spend( TICK );
			return true;
		}

		//天赋「猛击」：每 3 次攻击后的"下次行动"标记落石区
		//沉默（2026-12-01）：猛击（标记落石区）属于主动技能；沉默期间不标记，已标记的落石作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced){
			interruptChargingSkill();
		}
		if (!silenced && pendingSmash && ElfColossusFuncs.smashPoints() > 0){
			pendingSmash = false;
			ElfColossusFuncs.markSmash( this );
			spend( TICK );
			return true;
		}

		return super.act();
	}

	private void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 8 );
		}
		die( null );
	}

	@Override
	public void interruptChargingSkill(){
		//沉默瞬间：清掉"待标记猛击"与已落下、尚未结算的落石预警（二者都还没造成伤害）
		pendingSmash = false;
		Buff.detach( this, ElfColossusFuncs.ColossusRockfall.class );
	}

	@Override
	public void die( Object cause ){
		//这不是「跨层搬运」的静默移除；永久宠物死亡时也不清追踪 → 进入新楼层按追踪满血复活
		if (!keepTrackerOnDie && !isPet()){
			ElfColossusFuncs.clearTracker();
		}
		if (sprite != null && sprite.parent != null){
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 8 );
		}
		super.die( cause );
	}

	/** 跨层携带：静默移除（保留追踪，由新楼层重新生成）。 */
	public void vanishForTransfer(){
		keepTrackerOnDie = true;
		die( null );
	}

	// ==================================================================
	// 战斗属性
	// ==================================================================

	@Override
	public int damageRoll(){
		int dmg = Random.NormalIntRange( 10, 25 );
		//「法术增幅」（魔法戒指倍率）只作用于石像的普攻
		float mult = MagicBoostFuncs.magicMultiplier();
		if (mult != 1f){
			dmg = Math.max( 1, Math.round( dmg * mult ) );
		}
		return dmg;
	}

	@Override
	public int attackSkill( Char target ){
		return 50;
	}

	@Override
	public int defenseSkill( Char enemy ){
		return 12;
	}

	@Override
	public int drRoll(){
		//词条挑战模式：基础防御值最小+2最大+5（0~12 → 2~17）
		if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )){
			return super.drRoll() + Random.NormalIntRange( 2, 17 );
		}
		return super.drRoll() + Random.NormalIntRange( 0, 12 );
	}

	@Override
	public int attackProc( Char enemy, int damage ){

		damage = super.attackProc( enemy, damage );

		//天赋「猛击」：累计攻击次数
		attackCount++;
		if (ElfColossusFuncs.smashPoints() > 0 && attackCount % 3 == 0){
			pendingSmash = true;
		}

		//召唤物戒指：每 3 次攻击 → 18% 最大生命值护盾，持续 3 回合
		if (SummonRing.isWorn()){
			ringAttackCount++;
			if (ringAttackCount >= 3){
				ringAttackCount = 0;
				ColossusShieldBuff sh = Buff.affect( this, ColossusShieldBuff.class );
				if (sh != null){
					sh.setShieldFor( Math.max( 1, Math.round( HT * 0.18f ) ), 3f );
				}
			}
		}

		return damage;
	}

	@Override
	public void rollToDropLoot(){
		//召唤物不掉落
	}

	@Override
	public float spawningWeight(){
		return 0;
	}

	/** 跟随玩家的索敌状态：无敌人时朝玩家移动，有敌人时正常战斗。 */
	private class ColossusHunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ){

			//视野内仍有敌人：交给默认索敌状态处理（靠近 + 攻击）
			if (enemyInFOV && enemy != null){
				return super.act( enemyInFOV, justAlerted );
			}

			//无敌人：跟随玩家（保持相邻即停）
			Hero hero = Dungeon.hero;
			if (hero != null && hero.isAlive() && Dungeon.level != null
					&& Dungeon.level.distance( pos, hero.pos ) > 1){
				int oldPos = pos;
				if (getCloser( hero.pos )){
					spend( 1f / speed() );
					return moveSprite( oldPos, pos );
				}
			}

			spend( TICK );
			return true;
		}
	}

	// ==================================================================
	// 存档
	// ==================================================================

	private static final String LIFE = "life";
	private static final String ATTACK_COUNT = "attack_count";
	private static final String RING_ATTACK_COUNT = "ring_attack_count";
	private static final String PENDING_SMASH = "pending_smash";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( ATTACK_COUNT, attackCount );
		bundle.put( RING_ATTACK_COUNT, ringAttackCount );
		bundle.put( PENDING_SMASH, pendingSmash );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		life = bundle.getFloat( LIFE );
		attackCount = bundle.getInt( ATTACK_COUNT );
		ringAttackCount = bundle.getInt( RING_ATTACK_COUNT );
		pendingSmash = bundle.getBoolean( PENDING_SMASH );
		keepTrackerOnDie = false;
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵壤守卫（元素精灵·元素之石「土」扔出时召唤；沿用原版灵壤法杖同名单位贴图 EarthGuardianSprite）：
 * - 属性基于召唤时玩家等级与楼层（不显示）：
 *   血量 20+[等级×4]；攻击 4~10（固定）；防御 0~(6+[楼层×0.5])；
 *   命中 10+楼层数；闪避 5+楼层数×0.5。
 * - 存续 20 回合（到点自动消散；被击杀可提前结束），不跟随玩家下楼。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EarthGuardianSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class EarthGuard extends Mob {

	{
		//沿用原版灵壤法杖召唤的同名单位贴图（EarthGuardianSprite，具体类可实例化）
		spriteClass = EarthGuardianSprite.class;

		EXP = 0;
		maxLvl = 0;

		properties.add(Property.INORGANIC);
	}

	/** 召唤后的存续回合（到点自动消散；被击杀可提前结束）。 */
	public static final float GUARD_LIFE = 20f;

	/** 剩余存续回合（读档需保留）。 */
	public float life = GUARD_LIFE;

	//召唤时按玩家等级/楼层结算并固定（读档需保留）
	public int atkMin = 4;
	public int atkMax = 10;
	public int drMax = 6;
	public int accSkill = 10;
	public int evaSkill = 5;

	/** 在指定格召唤一名灵壤守卫（属性基于玩家等级与当前楼层）。 */
	public static EarthGuard spawnAt( Hero hero, int pos ) {
		EarthGuard guard = new EarthGuard();

		int lvl = hero != null ? hero.lvl : 0;
		int depth = Dungeon.depth;

		guard.HT = guard.HP = 20 + lvl * 4;
		guard.life = GUARD_LIFE;
		//攻击固定 4~10；防御基础 0~6，最大防御额外 +当前楼层数×0.5
		guard.atkMin = 4;
		guard.atkMax = 10;
		guard.drMax = 6 + Math.round( depth * 0.5f );
		guard.accSkill = 10 + depth;
		guard.evaSkill = 5 + Math.round( depth * 0.5f );

		guard.alignment = Char.Alignment.ALLY;
		guard.state = guard.HUNTING;
		Buff.affect( guard, ElementalGuardAlly.class );

		GameScene.add( guard );
		ScrollOfTeleportation.appear( guard, pos );

		return guard;
	}

	@Override
	protected boolean act() {
		//存续到期：消散
		life -= TICK;
		if (life <= 0f){
			expire();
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

	/** 本次攻击是否携带「金元素直接使用」效果（瞬态；供 Char.damage 实际扣血处掉落金币）。 */
	public transient boolean blessedHit = false;

	/**
	 * 元素反应·金命中灵壤守卫：守卫的攻击附带「金元素直接使用」效果（额外物理伤害 + 掉落实际伤害金币，下3次）。
	 * 与英雄的金附着同效，但改由守卫作为伤害源（物理口径）。
	 */
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		//清残留：被完全吸收（实际掉血为0）时不会触发金币回调，避免标记泄漏到下一次攻击
		blessedHit = false;

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MetalStrikeBuff metal =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MetalStrikeBuff.class );
		if (metal != null){
			damage += metal.bonus();
			metal.consumeStack();
			blessedHit = true; //金币在实际扣血处按实际伤害掉落
		}
		return damage;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( atkMin, atkMax );
	}

	@Override
	public int attackSkill( Char target ) {
		return accSkill;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return evaSkill;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, drMax );
	}

	@Override
	public void rollToDropLoot() {
		//召唤物不掉落
	}

	private static final String ATK_MIN = "atk_min";
	private static final String ATK_MAX = "atk_max";
	private static final String DR_MAX = "dr_max";
	private static final String ACC_SKILL = "acc_skill";
	private static final String EVA_SKILL = "eva_skill";
	private static final String LIFE = "life";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATK_MIN, atkMin );
		bundle.put( ATK_MAX, atkMax );
		bundle.put( DR_MAX, drMax );
		bundle.put( ACC_SKILL, accSkill );
		bundle.put( EVA_SKILL, evaSkill );
		bundle.put( LIFE, life );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		atkMin = bundle.getInt( ATK_MIN );
		atkMax = bundle.getInt( ATK_MAX );
		drMax = bundle.getInt( DR_MAX );
		accSkill = bundle.getInt( ACC_SKILL );
		evaSkill = bundle.getInt( EVA_SKILL );
		life = bundle.getFloat( LIFE );
	}
}
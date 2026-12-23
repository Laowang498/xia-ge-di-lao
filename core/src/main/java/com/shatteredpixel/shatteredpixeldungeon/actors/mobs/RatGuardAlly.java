/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋·鼠符咒：鼠王随从召唤的老鼠守卫盟友版（DirectableAlly，吃召唤物增幅）。
 *
 * 数值与原版老鼠守卫（RatGuard）一致：生命 12 / 攻击 1~7 / 防御 0~2 / 命中 12 / 闪避 3，
 * 并保留 12 点盾血格挡池（近战 80% 完全格挡 / 远程投掷物仅 20% 伤害作用于盾）。
 * 玩家设定：命中率与闪避率增加 楼层数×1.2。
 * 玩家设定（2026-10-18）：鼠符咒复活的鼠王，其召唤物至多存在 20 回合——
 * 计时由召唤方（RatKingAlly）挂 TalismanSummonAlly 标记，到期调用 {@link #expire()} 消散。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class RatGuardAlly extends DirectableAlly {

	/** 盾牌血量池（可吸收的总伤害），腐臭老鼠双倍。 */
	protected static final int SHIELD_HP = 12;
	private static final float MELEE_BLOCK_CHANCE = 0.8f;

	{
		spriteClass = RatGuardSprite.class;

		HP = HT = 12;
		defenseSkill = 3;
		EXP = 0;
		maxLvl = 0;
	}

	@Override
	public boolean crossesFloors() {
		//战斗召唤物：不跨层跟随（留在当前层），避免无限累积成随从大军
		return false;
	}

	/** 命中率/闪避率加成：楼层数×1.2（玩家设定）。 */
	protected int depthBonus() {
		return Math.round( Dungeon.depth * 1.2f );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 7 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12 + depthBonus();
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return super.defenseSkill( enemy ) + depthBonus();
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	//======================== 盾牌格挡（与 RatGuard 同口径） ========================

	protected ShieldPool shield = new ShieldPool( SHIELD_HP );

	@Override
	public ShieldPool shieldPool() {
		return shield;
	}

	public boolean shieldBroken() {
		return shield.broken();
	}

	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0 && Random.Float() < MELEE_BLOCK_CHANCE) {
			shield.absorbMelee( damage, attacker );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( RatGuard.class, "def_verb" ) );
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			return 0;
		}
		return super.defenseProc( attacker, damage );
	}

	/** 远程格挡入口（Char.damage 挂点，同 RatGuard）。 */
	public boolean tryBlockRanged( Object src, int dmg ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return false;
		if (!ShieldPool.isRangedPhysicalHit( src )) return false;
		//词条挑战：穿透——带穿透的投掷物无视盾牌完全格挡（2026-11-03 扩展：固有穿透武器竹矛同口径）
		MissileWeapon missile = ShieldPool.rangedMissile( src );
		if (ShieldPool.missilePierceCapable( missile )){
			return false;
		}

		//开天双刃巨斧：无视投掷物削减——先对盾固定200点；盾存活则本次伤害全额扣盾，盾碎则本次伤害落本体
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			boolean shieldAlive = shield.applyFlatShieldDamage(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( RatGuard.class, "def_verb" ) );
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			if (shieldAlive){
				shield.absorbMelee( dmg, src );
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( RatGuard.class, "def_verb" ) );
				}
				if (Dungeon.level.heroFOV[pos]) {
					Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
				}
				checkShatter();
				return true;
			}
			return false;
		}

		shield.absorbRanged( dmg, missile );

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( RatGuard.class, "def_verb" ) );
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
		checkShatter();
		return true;
	}

	private boolean shatterFx = false;

	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( RatGuard.class, "shield_break" ) );
			if (sprite instanceof RatGuardSprite) {
				((RatGuardSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( RatGuard.class, "shield_break_log" ) );
		}
	}

	//======================== 到期消散 ========================

	/**
	 * 存在回合到期：无尸体、无掉落地消散（鼠符咒鼠王召唤物至多存在 20 回合，见 RatKingAlly.SUMMON_LIFESPAN）。
	 * 与 MobAllyRatGuard 的到期口径一致（粒子消散 + die(null)）。
	 */
	public void expire() {
		if (sprite != null && sprite.parent != null) {
			sprite.centerEmitter().burst( MagicMissile.EarthParticle.BURST, 6 );
		}
		die( null );
	}

	//======================== 存档 ========================

	private static final String SHIELD_HP_KEY = "shield_hp";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		shield.store( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( SHIELD_HP_KEY )) {
			shield.restore( bundle );
		}
		shatterFx = shield.broken();
	}
}

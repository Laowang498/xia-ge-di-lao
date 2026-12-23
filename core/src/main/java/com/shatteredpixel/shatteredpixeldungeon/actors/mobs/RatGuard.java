/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 老鼠守卫 —— 观察者模式独占怪物·三层优秀（2026-10-10 批次三，玩家设定）。
 *
 * 持有小盾牌和长矛的老鼠士兵。
 * 属性：生命 12 / 攻击 1~7 / 防御 0~2 / 命中 12 / 闪避 3 / 经验 1 / maxLvl 8。
 *
 * 特性「盾牌」（与其他持盾单位·持盾骷髅同口径，玩家确认）：
 *   - 盾血总量 12 点的格挡池（ShieldPool）；
 *   - 近战 80% 概率完全格挡（全额扣盾血）；远程投掷物仅 20% 伤害作用于盾牌；真实伤害天然不可格挡；
 *   - 盾血归零碎裂 → 格挡永久失效，精灵切换为无盾外观（贴图下排）。
 *
 * 只从观察者模式的配装放置，不加入任何刷怪池；不掉落任何战利品。
 */
public class RatGuard extends Mob {

	/** 盾牌血量池（可吸收的总伤害）。 */
	public static final int SHIELD_HP = 12;

	public static int chessShieldHp( int star ) {
		return star >= 3 ? 65 : star == 2 ? 36 : 18;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			shield.resetMax( chessShieldHp( unit.star ) );
		}
	}
	/** 近战格挡概率。 */
	private static final float MELEE_BLOCK_CHANCE = 0.8f;

	{
		spriteClass = RatGuardSprite.class;

		HP = HT = 12;
		defenseSkill = 3;

		EXP = 1;
		maxLvl = 8;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 7 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	//盾牌血量池（近战80%概率格挡·伤害全额扣盾血 / 远程投掷物仅 20% 伤害作用于盾牌）
	private final ShieldPool shield = new ShieldPool( SHIELD_HP );

	/** 怪物词条·盾牌增幅：暴露盾池供放大（同持盾骷髅）。 */
	@Override
	public ShieldPool shieldPool() {
		return shield;
	}

	public boolean shieldBroken() {
		return shield.broken();
	}

	//近战格挡：defenseProc 由 Char.attack(近战/投掷共用管线)调用，
	//真实伤害(破绽打击/偷袭/专注等)为独立 damage() 调用，天然绕过此钩子，无法被格挡
	@Override
	public int defenseProc( Char attacker, int damage ) {
		//远程投掷（含带穿透的投掷物）走 damage() 的 tryBlockRanged，此处排除，避免被当近战格挡
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0 && Random.Float() < MELEE_BLOCK_CHANCE) {
			shield.absorbMelee( damage, attacker );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			return 0;
		}
		return super.defenseProc( attacker, damage );
	}

	/**
	 * 远程格挡入口：由 Char.damage 调用（同持盾骷髅的挂点）。
	 * 仅格挡投掷武器/箭(MissileWeapon)，魔法类飞弹(法杖/技能等)不格挡。
	 * 投掷物仅 20% 伤害作用于盾牌（含附加伤害），其余被盾牌抗掉。
	 * @return true 表示本次伤害完全由盾牌承受
	 */
	public boolean tryBlockRanged( Object src, int dmg ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return false;
		if (!ShieldPool.isRangedPhysicalHit( src )) return false;
		//词条挑战：穿透——带穿透的投掷物无视盾牌完全格挡（不消耗盾血/不加速破盾）
		//（2026-11-03 扩展：固有穿透武器竹矛同口径）
		MissileWeapon missile = ShieldPool.rangedMissile( src );
		if (ShieldPool.missilePierceCapable( missile )){
			return false;
		}

		//开天双刃巨斧：无视投掷物削减——先对盾固定200点；盾存活则本次伤害全额扣盾，盾碎则本次伤害落本体
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			boolean shieldAlive = shield.applyFlatShieldDamage(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get(this, "def_verb") );
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			if (shieldAlive){
				rangedBlocked = true;
				shield.absorbMelee( dmg, src );
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get(this, "def_verb") );
				}
				if (Dungeon.level.heroFOV[pos]) {
					Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
				}
				checkShatter();
				return true;
			}
			return false;
		}

		rangedBlocked = true;
		shield.absorbRanged( dmg, missile );

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
		checkShatter();
		return true;
	}

	//碎裂判定（盾血归零）：播碎裂提示 + 切无盾外观，格挡永久失效（幂等标记防重复提示）
	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shield_break" ) );
			if (sprite instanceof RatGuardSprite) {
				((RatGuardSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "shield_break_log" ) );
		}
	}

	/** 盾碎演出是否已播过（幂等，同持盾骷髅的 shatterFx）。 */
	private boolean shatterFx = false;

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
		//读档后碎裂状态由 RatGuardSprite.link() 同步外观；碎裂演出标记同步（防重复"盾碎"提示）
		shatterFx = shield.broken();
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原持盾哥布林（SnowShieldGoblin）：雪原层（下水道主题变体）替换「豺狼重盾手」。
 * 美术：与雪原哥布林同体 + 左手圆盾（同一贴图两段：段0 无盾 / 段1 持盾，碎盾切段）。
 *
 * 数值（用户口径）：血量 15 / 盾牌 12 / 攻击 1~7 / 防御 0~5 / 闪避 5 / 命中 12 / 经验 2；
 *   上限与掉落沿用被替换的豺狼重盾手口径（maxLvl 8、50% 金币 20~80、另 10% 随机符石）。
 * 特性（用户口径，沿用工程既有持盾口径 ShieldedGuard / ShieldPool）：
 *   · 近战：**完全格挡**（HP 不掉，本次伤害全额扣盾血）；
 *   · 远程投掷物：**减免 30%**（盾吸收 30%，其余 70% 照常结算）——为本怪独立口径，
 *     不改 ShieldPool 全局 RANGED_RATIO（既有持盾怪仍为 20%）。
 *   · 未索敌(enemySeen=false)不格挡；真实伤害（破绽打击/偷袭等独立 damage 调用）与魔法飞弹天然穿透；
 *     词条"穿透"投掷物无视盾牌；盾血归零 → 碎盾（切无盾外观、格挡永久失效）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowShieldGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SnowShieldGoblin extends SnowGoblin {

	/** 盾牌血量（用户口径：12） */
	public static final int SHIELD_HP = 12;

	public static int chessShieldHp( int star ) {
		return star >= 3 ? 55 : star == 2 ? 30 : 15;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			shield.resetMax( chessShieldHp( unit.star ) );
		}
	}

	/** 远程弹道伤害减免比例（用户口径：30%） */
	private static final float RANGED_REDUCTION = 0.30f;

	private final ShieldPool shield = new ShieldPool( SHIELD_HP );
	private boolean shatterFx = false;

	{
		spriteClass = SnowShieldGoblinSprite.class;

		HP = HT = 15;
		defenseSkill = 5;      //闪避

		EXP = 2;
		maxLvl = 8;            //沿用被替换的豺狼重盾手

		loot = Gold.class;     //50% 金币（数量由 createLoot() 固定 20~80）
		lootChance = 0.5f;
	}

	/** 怪物词条·盾牌增幅：暴露盾池供放大。 */
	@Override
	public ShieldPool shieldPool(){ return shield; }

	public boolean shieldBroken(){ return shield.broken(); }

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 7 );      //攻击力
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;                                 //命中
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 5 );      //防御
	}

	// ---------------- 近战：完全格挡 ----------------

	/**
	 * 近战格挡：defenseProc 由 Char.attack 管线调用，伤害全额扣盾血并归 0（HP 不掉）。
	 * 远程投掷走 damage() 的 30% 减免，此处排除以免被当近战格挡。
	 */
	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0) {
			shield.absorbMelee( damage, attacker );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			//盾击防反：近战伤害被盾牌完全格挡时不会进入 damage()，必须在这里结算
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.shieldBashCounter( this, attacker );
			return 0;
		}
		return super.defenseProc( attacker, damage );
	}

	// ---------------- 远程：减免 30%（盾吸收 30%） ----------------

	@Override
	public void damage( int dmg, Object src ) {
		super.damage( reduceRanged( dmg, src ), src );
	}

	/** 远程弹道物理伤害按 30% 由盾吸收；其余（含魔法飞弹/真实伤害/未索敌）原样返回。 */
	private int reduceRanged( int dmg, Object src ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return dmg;
		if (!ShieldPool.isRangedPhysicalHit( src )) return dmg;
		//词条挑战：带穿透的投掷物无视盾牌（2026-11-03 扩展：固有穿透武器竹矛同口径）
		MissileWeapon missile = ShieldPool.rangedMissile( src );
		if (ShieldPool.missilePierceCapable( missile )){
			return dmg;
		}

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
				return 0;
			}
			return dmg;
		}

		//小投斧：盾牌对该武器的削减降低25%（相对口径，2026-11-03）
		float ratio = ShieldPool.adjustRatio( RANGED_REDUCTION, missile );
		int absorbed = Math.max( 1, Math.round( dmg * ratio ) );
		shield.absorbRangedRatio( dmg, ratio );

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
		checkShatter();
		return Math.max( 0, dmg - absorbed );
	}

	// ---------------- 碎盾 ----------------

	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shield_break" ) );
			if (sprite instanceof SnowShieldGoblinSprite) {
				((SnowShieldGoblinSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "shield_break_log" ) );
		}
	}

	// ---------------- 掉落（沿用豺狼重盾手口径） ----------------

	//金币数量固定 20~80（不随深度）
	@Override
	public Item createLoot() {
		return new Gold( Random.NormalIntRange( 20, 80 ) );
	}

	/** 金币走默认 loot 通道（50%），符石为独立的 10% 判定（两者可同时出现）。 */
	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		if (Dungeon.hero.lvl > maxLvl + 2) return;
		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		if (Random.Float() < 0.1f) {
			Dungeon.level.drop( Generator.random( Generator.Category.STONE ), pos ).sprite.drop();
		}
	}

	// ---------------- 存档 ----------------

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		shield.store( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( "shield_hp" )) {
			shield.restore( bundle );
		}
		shatterFx = shield.broken();
		//碎盾状态读档后由 SnowShieldGoblinSprite.link() 同步外观
	}
}

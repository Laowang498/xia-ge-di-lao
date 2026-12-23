/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 哥布林精英（GoblinElite）：冰原层（SnowfieldLevel）2~4 层替换「蛇王」稀有补位的稀有怪。
 * 属性（用户口径）：HP25 / 盾牌30 / 攻1~6 / 防1~6 / 闪避5 / 命中12 / 经验5；等级上限 8。
 * 特性1（持盾，沿用工程持盾口径 ShieldPool / SnowShieldGoblin）：
 *   · 近战 **100% 完全格挡**：盾未碎、已索敌、伤害>0 时，本次伤害全额扣盾血并归 0（HP 不掉）；
 *   · 远程弹道 **减免 50%**：伤害减半后打到本体，被减掉的一半结算到盾牌上；
 *   · 未索敌不格挡；真实伤害（破绽打击/偷袭等独立 damage 调用）与魔法飞弹天然穿透；
 *     词条「穿透」投掷物无视盾牌；盾血归零 → 碎盾（切无盾外观，格挡永久失效）。
 *   · 2026-10-24 用户裁决：**删除碎盾激怒机制**（原：碎盾后 4 回合最大攻击力 +2）——
 *     碎盾后只失去格挡能力，攻击力不变；EliteRageBuff 类已随之删除。
 * 掉落（用户口径）：10% 掉落 1~2 阶装备 + 10% 掉落 1~2 阶武器（两条独立判定，可同出）。
 * 美术：复用雪原哥布林身形 + 全身钢甲（仅头部露出面部）+ 钢剑；两段式贴图（段0 无盾 / 段1 持盾）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GoblinEliteSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class GoblinElite extends Mob {

	/** 盾牌血量（用户口径：30）。 */
	public static final int SHIELD_HP = 30;

	/** 远程弹道伤害减免比例（用户口径：50%）。 */
	private static final float RANGED_REDUCTION = 0.50f;

	private final ShieldPool shield = new ShieldPool( SHIELD_HP );
	private boolean shatterFx = false;

	{
		spriteClass = GoblinEliteSprite.class;

		HP = HT = 25;
		defenseSkill = 5;      //闪避

		EXP = 5;
		maxLvl = 8;
	}

	/** 怪物词条·盾牌增幅：暴露盾池供放大。 */
	@Override
	public ShieldPool shieldPool() {
		return shield;
	}

	public boolean shieldBroken() {
		return shield.broken();
	}

	/** 棋局：盾值 25/37/49（1/2/3 星），主游戏仍为 30。 */
	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if ( unit != null ) {
			shield.resetMax( 25 + 12 * Math.max( 0, unit.star - 1 ) );
		}
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 6 );      //攻击力（2026-10-24：碎盾激怒已删，破盾不增攻）
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;             //命中
	}

	@Override
	public int drRoll() {
		// 棋局防御由 ChessKit 的基础防御承担，避免与固有 DR 双重计算
		if ( chessUnit != null ) return 0;
		return super.drRoll() + Random.NormalIntRange( 1, 6 );   //防御
	}

	// ---------------- 近战：100% 完全格挡 ----------------

	/**
	 * 近战格挡：defenseProc 仅由 Char.attack（近战流程）调用，伤害全额扣盾血并归 0（HP 不掉）。
	 * 远程投掷走 damage() 的 50% 减免，此处排除以免被当近战格挡。
	 * 真实伤害（破绽打击/偷袭等独立 damage 调用）天然绕过此钩子，无法格挡。
	 */
	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0) {
			shield.absorbMelee( damage, attacker );
			showBlock();
			checkShatter();
			return 0;
		}
		return super.defenseProc( attacker, damage );
	}

	// ---------------- 远程：减免 50% ----------------

	@Override
	public void damage( int dmg, Object src ) {
		super.damage( reduceRanged( dmg, src ), src );
	}

	/** 远程弹道物理伤害减半（被减掉的一半扣盾血）；其余（魔法飞弹/真实伤害/未索敌）原样结算。 */
	private int reduceRanged( int dmg, Object src ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return dmg;
		if (!ShieldPool.isRangedPhysicalHit( src )) return dmg;
		//词条挑战：带穿透的投掷物无视盾牌（2026-11-03 扩展：固有穿透武器竹矛同口径）
		MissileWeapon missile = ShieldPool.rangedMissile( src );
		if (ShieldPool.missilePierceCapable( missile )) {
			return dmg;
		}

		//开天双刃巨斧：无视投掷物削减——先对盾固定200点；盾存活则本次伤害全额扣盾，盾碎则本次伤害落本体
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			boolean shieldAlive = shield.applyFlatShieldDamage(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
			showBlock();
			checkShatter();
			if (shieldAlive){
				shield.absorbMelee( dmg, src );
				showBlock();
				checkShatter();
				return 0;
			}
			return dmg;
		}

		//小投斧：盾牌对该武器的削减降低25%（相对口径，2026-11-03）
		float ratio = ShieldPool.adjustRatio( RANGED_REDUCTION, missile );
		int absorbed = Math.max( 1, Math.round( dmg * ratio ) );
		shield.absorbRangedRatio( dmg, ratio );
		showBlock();
		checkShatter();
		return Math.max( 0, dmg - absorbed );
	}

	private void showBlock() {
		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
	}

	// ---------------- 碎盾 ----------------

	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shield_break" ) );
			if (sprite instanceof GoblinEliteSprite) {
				((GoblinEliteSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "shield_break_log" ) );
		}
	}

	// ---------------- 掉落：10% 1~2 阶装备 + 10% 1~2 阶武器 ----------------

	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();   //财富之戒/幸运附魔等原版支路

		if (Dungeon.hero.lvl > maxLvl + 2) return;
		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		//10% 掉落 1~2 阶随机装备（Armor.random() 自带 30% 诅咒）
		if (Random.Float() < 0.10f) {
			Armor armor = Random.Int( 2 ) == 0 ? new ClothArmor() : new LeatherArmor();
			armor.random();
			Dungeon.level.drop( armor, pos ).sprite.drop();
		}
		//10% 掉落 1~2 阶随机武器
		if (Random.Float() < 0.10f) {
			Item weapon = Generator.random(
					Random.Int( 2 ) == 0 ? Generator.Category.WEP_T1 : Generator.Category.WEP_T2 );
			Dungeon.level.drop( weapon, pos ).sprite.drop();
		}
		//强盗掠刀（2026-11-03）：精英 20% 掉落，每局全局至多 1 把
		if (Dungeon.LimitedDrops.BANDIT_SABER.count == 0 && Random.Float() < 0.20f) {
			Dungeon.level.drop(
					new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BanditSaber().random(),
					pos ).sprite.drop();
			Dungeon.LimitedDrops.BANDIT_SABER.count++;
		}
		//锯齿强盗弯刀（2026-11-03）：精英 10% 掉落，需营地解锁，每局全局至多 1 把
		if (Dungeon.LimitedDrops.SAWTOOTH_BANDIT_SCIMITAR.count == 0
				&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar.class )
				&& Random.Float() < 0.10f) {
			Dungeon.level.drop(
					new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar().random(),
					pos ).sprite.drop();
			Dungeon.LimitedDrops.SAWTOOTH_BANDIT_SCIMITAR.count++;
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
		//碎盾状态读档后由 GoblinEliteSprite.link() 同步外观
	}
}

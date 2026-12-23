/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 持盾监狱守卫：7~9层按概率(20%/40%/60%)把「肌肉监狱守卫」替换为该单位（破败城市不出现）。
 * 属性：HP30 / DR0~8 / 命中13 / 闪避7 / 攻4~10 / 经验7 / maxLvl14 / 不死。
 * 特性1：不再发射锁链拉人（继承 Guard，关闭 chainsEnabled）。
 * 特性2：持巨型塔盾——**盾牌血量 50**：
 *        近战 100% 完全格挡（伤害全额扣盾血）；远程投掷物仅 20% 伤害作用于盾牌（含附加伤害）。
 *        未索敌(enemySeen=false)时不格挡；真实伤害(破绽打击/偷袭等独立 damage 调用)与魔法飞弹天然穿透；
 *        盾血归零 → 碎盾（格挡永久失效、切无盾外观）。
 * 掉落：首杀(本局全局一次) 20% 掉1~3阶 / 5% 掉4阶 / 2% 掉5阶 护甲（三次独立判定，可掉多件）；
 *       其余击杀 8% 掉1~3阶护甲（Armor.random() 自带30%诅咒）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldedGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class ShieldedGuard extends Guard {

	{
		spriteClass = ShieldedGuardSprite.class;

		HP = HT = 30;
		defenseSkill = 7;

		EXP = 7;
		maxLvl = 14;

		//不再锁链拉人，改为持巨型盾牌
		chainsEnabled = false;

		//掉落完全由 rollToDropLoot() 自管（不走默认单件 loot 通道）
		loot = null;
		lootChance = 0f;
	}

	//盾牌血量池（近战全额扣 / 远程仅 20% 扣）
	public static final int SHIELD_HP = 50;
	private final ShieldPool shield = new ShieldPool( SHIELD_HP );

	public static int chessShieldHp( int star ) {
		return star >= 3 ? 140 : star == 2 ? 80 : 40;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			shield.resetMax( chessShieldHp( unit.star ) );
		}
	}

	/** 怪物词条·盾牌增幅：暴露盾池供放大。 */
	@Override
	public ShieldPool shieldPool(){ return shield; }
	private boolean shatterFx = false;

	public boolean shieldBroken(){
		return shield.broken();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 4, 10 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 13;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 8 );
	}

	//伤害入口：先判定远程格挡（投掷物伤害的 20% 作用于盾牌，其余 80% 被盾牌抗掉）
	@Override
	public void damage( int dmg, Object src ) {
		if (tryBlockRanged( src, dmg )) return;
		super.damage( dmg, src );
	}

	//近战格挡：defenseProc 由 Char.attack(近战/投掷共用管线)调用，100% 完全格挡归0（伤害全额扣盾血）；
	//真实伤害(破绽打击/偷袭/专注等)为独立 damage() 调用，天然绕过此钩子无法格挡
	@Override
	public int defenseProc( Char attacker, int damage ) {
		//远程投掷（含带穿透的投掷物）走 damage() 的 tryBlockRanged，此处排除，避免被当近战格挡
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0) {
			shield.absorbMelee( damage, attacker );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get(this, "def_verb") );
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
	 * 远程格挡入口：由 damage() 前置调用。
	 * 仅格挡投掷武器/箭(MissileWeapon)，魔法类飞弹(法杖/技能弹道等)不格挡。
	 * @return true 表示本次伤害完全由盾牌承受（20% 扣盾血，80% 抗掉）
	 */
	public boolean tryBlockRanged( Object src, int dmg ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return false;
		if (!ShieldPool.isRangedPhysicalHit( src )) return false;
		//词条挑战：穿透——带穿透的投掷物无视盾牌完全格挡（格挡计数不增加）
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
		shield.absorbRanged( dmg, missile );

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get(this, "def_verb") );
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
		checkShatter();
		return true;
	}

	//碎裂判定（盾血归零）：播放碎裂特效 + 切无盾外观，格挡永久失效
	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get(this, "shield_break") );
			if (sprite instanceof ShieldedGuardSprite) {
				((ShieldedGuardSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get(this, "shield_break_log") );
		}
	}

	/**
	 * 掉落：首杀 20%/5%/2% 三次独立判定（1~3阶 / 4阶 / 5阶）；其余击杀 8%(仅1~3阶)。
	 * 先调 super 保留财富戒指/幸运附魔等原版额外掉落（主掉落因 loot=null/lootChance=0 为空）。
	 */
	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		super.rollToDropLoot();

		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		boolean first = Dungeon.LimitedDrops.SHIELDED_GUARD_ARM.count == 0;
		if (first) {
			Dungeon.LimitedDrops.SHIELDED_GUARD_ARM.count = 1;
			if (Random.Float() < 0.20f) dropArmor( Random.Int( 0, 3 ) ); //1~3阶
			if (Random.Float() < 0.05f) dropArmor( 3 );                 //4阶
			if (Random.Float() < 0.02f) dropArmor( 4 );                 //5阶
		} else {
			if (Random.Float() < 0.08f) dropArmor( Random.Int( 0, 3 ) ); //8%，仅1~3阶
		}
	}

	//按阶层掉落一件随机护甲（0=1阶布甲 … 4=5阶板甲）；Armor.random() 自带30%诅咒，等级0、无刻印
	private void dropArmor( int tierIdx ) {
		Armor armor = (Armor)Reflection.newInstance( Generator.pickArmorClass( tierIdx ) );
		armor.random();
		Dungeon.level.drop( armor, pos ).sprite.drop();
	}

	private static final String RANGED_BLOCKS = "ranged_blocks";
	private static final String MELEE_BLOCKED = "melee_blocked";
	private static final String SHIELD_BROKEN = "shield_broken";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		shield.store( bundle );
		bundle.put( SHIELD_BROKEN, shield.broken() );
		bundle.put( RANGED_BLOCKS, 0 );
		bundle.put( MELEE_BLOCKED, SHIELD_HP - shield.hp() );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( "shield_hp" )) {
			shield.restore( bundle );
		} else {
			//旧档迁移：近战累计格挡点数 → 盾血
			int meleeBlocked = bundle.getInt( MELEE_BLOCKED );
			boolean shattered = bundle.getBoolean( SHIELD_BROKEN );
			shield.restoreLegacy( meleeBlocked, SHIELD_HP, shattered );
		}
		shatterFx = shield.broken();
		//碎裂状态读档后由 ShieldedGuardSprite.link() 同步外观
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 持盾骷髅：捡了个盾牌的骷髅。
 * 索敌时完全格挡远程投掷武器(魔法飞弹除外)，累计5次后盾牌碎裂；
 * 近战伤害80%概率格挡(真实伤害为独立damage调用，天然无法格挡)，累计格挡20点后碎裂；
 * 盾牌碎裂后模型变回普通骷髅外观，格挡能力永久失效；死亡无自爆。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HexShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ShieldSkeleton extends Skeleton {

	{
		spriteClass = ShieldSkeletonSprite.class;

		HP = HT = 30;
		defenseSkill = 7;

		EXP = 5;
		maxLvl = 10;
	}

	//盾牌血量池（近战80%概率格挡·伤害全额扣盾血 / 远程投掷物仅 20% 伤害作用于盾牌）
	public static final int SHIELD_HP = 20;
	private final ShieldPool shield = new ShieldPool( SHIELD_HP );

	/** 怪物词条·盾牌增幅：暴露盾池供放大。 */
	@Override
	public ShieldPool shieldPool(){ return shield; }
	private boolean shatterFx = false;

	public boolean shieldBroken(){
		return shield.broken();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 7 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 1, 8 );
	}

	//无自爆：覆写关闭骨爆
	@Override
	protected void boneExplosion( Object cause ) {}

	//近战格挡：defenseProc 由 Char.attack(近战/投掷共用管线)调用，
	//真实伤害(破绽打击/偷袭/专注等)为独立 damage() 调用，天然绕过此钩子，无法被格挡
	@Override
	public int defenseProc( Char attacker, int damage ) {
		//远程投掷（含带穿透的投掷物）走 damage() 的 tryBlockRanged，此处排除，避免被当近战格挡
		if (ShieldPool.isRangedPhysicalHit( attacker )) {
			return super.defenseProc( attacker, damage );
		}
		if (!shield.broken() && enemySeen && damage > 0 && Random.Float() < 0.8f) {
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
	 * 远程格挡入口：由 Char.damage 调用。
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
			if (sprite instanceof ShieldSkeletonSprite) {
				((ShieldSkeletonSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get(this, "shield_break_log") );
		}
	}

	//掉落：20% 盾牌武器，70%六边形木盾(3阶)/30%巨型盾牌(4阶)，等级0~+2随楼层微调
	@Override
	public float lootChance() {
		return 0.2f;
	}

	@Override
	public Item createLoot() {
		TrueShield shield = Random.Float() < 0.7f ? new HexShield() : new GiantShield();
		//6~7层上限+1，8层以上上限+2
		int lvlCap = Math.min( 2, Dungeon.depth / 5 );
		if (lvlCap > 0) {
			shield.level( Random.Int( lvlCap + 1 ) );
		}
		return shield;
	}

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
		} else {
			//旧档迁移：近战累计格挡点数 → 盾血
			int meleeBlocked = bundle.getInt( "meleeBlocked" );
			boolean shattered = bundle.getBoolean( "shieldBroken" );
			shield.restoreLegacy( meleeBlocked, SHIELD_HP, shattered );
		}
		shatterFx = shield.broken();
		//碎裂状态读档后由 ShieldSkeletonSprite.link() 同步外观
	}
}

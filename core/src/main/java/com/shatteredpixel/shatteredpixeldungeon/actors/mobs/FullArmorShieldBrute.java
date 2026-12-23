/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全甲持盾暴徒：11~14层稀有怪（每层至多1只，10%概率取代刷怪位）。
 * 属性：HP65 / 攻6~17 / 防7~15 / 命中20 / 闪避8 / 经验10。
 * 特性1（继承全甲暴徒）：受击护盾，但2回合期满后每回合衰减1点。
 * 特性2（持盾）：完全格挡远程投掷武器/箭（魔法类飞弹不格挡），累计6次后盾牌碎裂；
 * 对近战伤害80%概率格挡（真实伤害为独立damage调用天然无法格挡），累计格挡30点后盾牌碎裂；
 * 盾牌碎裂后格挡能力永久失效（伤害护盾特性保留）。
 * 掉落：金币40%；18%掉落4阶随机防具（自带30%诅咒）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FullArmorShieldBruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class FullArmorShieldBrute extends FullArmorBrute {

	{
		spriteClass = FullArmorShieldBruteSprite.class;

		HP = HT = 65;
		defenseSkill = 8;
	}

	//盾牌血量池（近战80%概率格挡·伤害全额扣盾血 / 远程投掷物仅 20% 伤害作用于盾牌）
	public static final int SHIELD_HP = 30;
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
		return Random.NormalIntRange( 6, 17 ) + shieldBoost();
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 7, 15 );
	}

	/**
	 * 绝命精英「史诗级加强」（2026-11-06 玩家口径）：
	 * 盾牌血量 30 → 60（+30）；获得 20% 物理伤害减免（见 damage）。
	 */
	@Override
	protected void onEliteBoost(){
		shield.boostMax( 2f );
	}

	//伤害入口：先判定远程完全格挡（完全格挡时跳过全部后续结算，护盾也不触发——未导致血量减少）
	@Override
	public void damage( int dmg, Object src ) {
		//史诗级加强：20% 物理伤害减免
		if (eliteBoosted && dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource( src )){
			dmg = Math.max( 1, Math.round( dmg * 0.8f ) );
		}
		if (tryBlockRanged( src, dmg )) return;
		super.damage( dmg, src ); //内含全甲暴徒的护盾触发逻辑
	}

	//近战格挡：defenseProc 仅由 Char.attack(近战流程)调用，80%概率完全格挡归0；
	//真实伤害（破绽打击/偷袭/专注等）为独立 damage() 调用，天然绕过此钩子无法格挡；
	//远程投掷走 damage() 的 tryBlockRanged（远程仅20%扣盾），此处必须先排除，避免被当近战随机格挡
	@Override
	public int defenseProc( Char attacker, int damage ) {
		if (!ShieldPool.isRangedPhysicalHit( attacker )
				&& !shield.broken() && enemySeen && damage > 0 && Random.Float() < 0.8f) {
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
	 * 投掷物仅 20% 伤害作用于盾牌（含附加伤害），其余被盾牌抗掉。
	 * @return true 表示本次伤害完全由盾牌承受
	 */
	public boolean tryBlockRanged( Object src, int dmg ) {
		if (shield.broken() || !enemySeen || dmg <= 0) return false;
		if (!ShieldPool.isRangedPhysicalHit( src )) return false;

		MissileWeapon missile = ShieldPool.rangedMissile( src );
		//竹矛：固有穿透的投掷物无视盾牌完全格挡（同词条穿透口径，2026-11-03）
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BambooSpear){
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
			if (sprite instanceof FullArmorShieldBruteSprite) {
				((FullArmorShieldBruteSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get(this, "shield_break_log") );
		}
	}

	//独立防具掉落覆写：18%概率 4阶随机防具（Armor.random()自带30%诅咒）
	@Override
	protected void rollExtraArmorDrop(){
		if (Random.Float() < 0.18f){
			Armor armor = new ScaleArmor();
			armor.random();
			Dungeon.level.drop( armor, pos ).sprite.drop();
		}
	}

	private static final String MELEE_BLOCKED = "melee_blocked";
	private static final String SHIELD_BROKEN = "shield_broken";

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
			int meleeBlocked = bundle.getInt( MELEE_BLOCKED );
			boolean shattered = bundle.getBoolean( SHIELD_BROKEN );
			shield.restoreLegacy( meleeBlocked, SHIELD_HP, shattered );
		}
		shatterFx = shield.broken();
		//碎裂状态读档后由 FullArmorShieldBruteSprite.link() 同步外观
	}
}

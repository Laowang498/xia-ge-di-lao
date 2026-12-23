/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨型双刃斧：5 阶近战武器（刑天专属掉落 + 21~24 层宝箱极低概率，不入常规生成池）。
 * 基础伤害 4~45、力量需求 20（首次升级 -1，每 2 级 -1，至少 10）。
 * 升级成长：
 *   +1~+4 级：每级 +2min/+1max，每 2 级 +1 穿甲（2/2/3/3/4）
 *   +5~+10 级：每级 +1min/+3max，每级 +1 穿甲
 * 附带穿甲（忽视目标部分护甲，见 Char.attack 与 WndHero 属性栏）。
 * [收割弱者]：攻击命中时，对生命低于 5% 的非 BOSS 单位追加 999 点物理伤害（弱效斩杀）。
 * 十分笨重，无法用来偷袭（见 Hero.canSurpriseAttack）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class GiantDoubleAxe extends MeleeWeapon {

	{
		image = ItemSpriteSheet.GIANT_DOUBLE_AXE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.8f; //沉闷的重斧

		tier = 5;
	}

	//武技：原版BattleAxe类「重击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(5+1.5*lvl) damage, roughly +40% base dmg, +50% scaling
		int dmgBoost = augment.damageFactor(5 + Math.round(1.5f*buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + Math.round(1.5f*buffedLvl()) : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.round(1.5f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	//最小伤害：基础 4；前 4 级每级 +2，5 级起每级 +1
	@Override
	public int min(int lvl) {
		return 4 + 2*Math.min(lvl, 4) + Math.max(0, lvl-4);
	}

	//最大伤害：基础 45；前 4 级每级 +1，5 级起每级 +3
	@Override
	public int max(int lvl) {
		return 45 + Math.min(lvl, 4) + 3*Math.max(0, lvl-4);
	}

	//力量需求 20；首次升级 -1，每 2 级 -1（至少 10）
	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) {
			return 20;
		}
		return Math.max(10, 20 - 1 - lvl/2);
	}

	/** 穿甲值：基础 2，每 2 级 +1（1~4 级）；5 级起每级 +1。 */
	public int armorPierce() {
		return armorPierce(level());
	}

	public static int armorPierce(int lvl) {
		if (lvl <= 4) {
			return 2 + lvl/2;
		}
		return lvl;
	}

	/** 当前英雄近战是否使用巨型双刃斧；未装备返回 null。 */
	public static GiantDoubleAxe equippedAxe(Hero hero) {
		if (hero != null && hero.belongings.attackingWeapon() instanceof GiantDoubleAxe) {
			return (GiantDoubleAxe) hero.belongings.attackingWeapon();
		}
		return null;
	}

	/**
	 * [收割弱者] 弱效斩杀：近战命中时，若目标非 BOSS 且生命严格低于 5%，追加 999 点物理伤害。
	 * 由 Hero.attackProc → Weapon.proc 在命中后调用（proc 先于本次伤害结算执行，
	 * 目标已被斩杀则不会再吃到普通伤害，天然避免重复结算）。
	 */
	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (attacker instanceof Hero && defender != null && defender.isAlive()
				&& !defender.properties().contains(Char.Property.BOSS)
				&& defender.HP * 20 < defender.HT) { //严格低于 5% 生命
			defender.damage(999, attacker);
			if (defender.sprite != null) {
				defender.sprite.showStatus(CharSprite.WARNING, Messages.get(this, "exec"));
			}
		}
		return damage;
	}
}
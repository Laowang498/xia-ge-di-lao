/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 福星剑（2026-10-16 新增，福星系统专属）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarStacks;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * 福星剑：1 阶近战武器（纯被动，无主动技能）。
 * <ul>
 *   <li>基础伤害 1~9：min = 1+lvl、max = 9+lvl（每级最小+1、最大+1）；</li>
 *   <li>力量需求固定 10；</li>
 *   <li>命中敌人时触发「爆金币」粒子；</li>
 *   <li>手持该剑击杀敌人计入福星层数（归因见 LegendTalentFuncs.luckyStarOnKill）；
 *       描述末尾动态显示「当前层数：X（下一档位 Y）」；</li>
 *   <li>受传说天赋「福气临门」加伤：min +（2 + 层数×0.02）、max +（5 + 层数×0.04）。</li>
 * </ul>
 * 由种子判定是否在本局生成（{@link Dungeon#luckyStarSwordSpawned()}），每局至多 1 把。
 */
public class LuckyStarSword extends MeleeWeapon {

	{
		image = ItemSpriteSheet.LUCKY_STAR_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 1;
		unique = true;   //每局至多 1 把
		bones = false;
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//描述末尾动态显示层数：当前层数：X（下一档位 Y）
	@Override
	public String desc() {
		String base = super.desc();
		LuckyStarStacks s = (Dungeon.hero == null) ? null : LuckyStarStacks.of(Dungeon.hero);
		int cur = (s == null) ? 0 : s.stacks();
		int next = LuckyStarStacks.nextMilestone(cur);
		if (next > 0) {
			return base + "\n\n当前层数：" + cur + "（下一档位 " + next + "）";
		}
		//已达/超过最高档位（4000）：不再显示"下一档位"，避免出现 "5000/4000" 之类的错误数字
		int top = LuckyStarStacks.MILESTONES[LuckyStarStacks.MILESTONES.length - 1];
		return base + "\n\n当前层数：" + cur + "（已达最高档位 " + top + "）";
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl + fortuneBonusMin();
	}

	@Override
	public int max(int lvl) {
		return 9 + lvl + fortuneBonusMax();
	}

	//力量需求固定 10
	@Override
	public int STRReq(int lvl) {
		return 10;
	}

	//--------------------------------------------------------------
	// 「福气临门」加伤
	//--------------------------------------------------------------

	/** 是否满足「福气临门」加伤条件：已选该天赋 + 手持本剑。 */
	private boolean fortuneArrives(){
		if (Dungeon.hero == null) return false;
		if (!Dungeon.hasLegendTalent(LegendTalent.FORTUNE_ARRIVES)) return false;
		return isEquipped(Dungeon.hero);
	}

	private int currentStacks(){
		LuckyStarStacks s = LuckyStarStacks.of(Dungeon.hero);
		return s == null ? 0 : s.stacks();
	}

	/** 福气临门：最小伤害 +（2 + 层数×0.02）。 */
	public int fortuneBonusMin(){
		if (!fortuneArrives()) return 0;
		return (int)(2f + currentStacks() * 0.02f);
	}

	/** 福气临门：最大伤害 +（5 + 层数×0.04）。 */
	public int fortuneBonusMax(){
		if (!fortuneArrives()) return 0;
		return (int)(5f + currentStacks() * 0.04f);
	}

	//--------------------------------------------------------------
	// 命中：爆金币粒子
	//--------------------------------------------------------------

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (defender != null && defender.isAlive() && attacker == Dungeon.hero
				&& Dungeon.level != null && defender.pos >= 0 && defender.pos < Dungeon.level.length()) {
			CellEmitter.center(defender.pos).burst(Speck.factory(Speck.COIN), 6);
		}

		return damage;
	}

	//--------------------------------------------------------------
	// 掉落：本局种子命中时，1 阶近战掉落改写为福星剑（每局至多 1 把）
	//--------------------------------------------------------------

	/** 单次掉落改写概率（本局种子已命中「福星剑生成」时才参与掷点）。 */
	public static final float DROP_CHANCE = 0.10f;

	/**
	 * 本局种子判定命中且尚未掉落过福星剑时，把本次 1 阶近战掉落按 {@link #DROP_CHANCE} 改写为福星剑。
	 * 未命中/已掉落则原样返回。
	 */
	public static Item maybeDrop(Item rolled){
		if (rolled == null) return null;
		if (rolled instanceof LuckyStarSword) return rolled;
		if (!Dungeon.luckyStarSwordSpawned() || Dungeon.luckyStarSwordDropped()) return rolled;
		if (Random.Float() >= DROP_CHANCE) return rolled;
		Dungeon.markLuckyStarSwordDropped();
		LuckyStarSword sword = new LuckyStarSword();
		sword.cursed = false;
		sword.cursedKnown = true;
		return sword;
	}
}

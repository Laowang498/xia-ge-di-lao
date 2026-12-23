/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨型阔剑：5 阶近战武器（巨剑守卫专属掉落，不入常规生成池）。
 * 基础伤害 8~40、力量需求 18（T5 默认）；每级 +1~4 伤害（min+1/max+4）。
 * 相当慢的武器（DLY 1.5）。
 *
 * [巨力碾压]：对每个目标的第一次攻击，伤害值不会低于这把武器最高伤害的 50%。
 * 每个目标仅一次（按目标 id 去重，随存档保存）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

import java.util.HashSet;

public class GiantBroadsword extends MeleeWeapon {

	//已享受过"首次攻击保底"的目标 id 集合（每个目标仅一次）
	private final HashSet<Integer> firstHitTargets = new HashSet<>();

	{
		image = ItemSpriteSheet.GIANT_BROADSWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 5;
		DLY = 1.5f; //相当慢的武器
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

	//伤害：基础 8~40，每升 1 级 +1~4
	@Override
	public int min(int lvl) {
		return 8 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 40 + 4 * lvl;
	}

	//力量需求：T5 默认 18，无需覆写

	//对每个目标的第一次攻击：伤害不低于最高伤害的 50%
	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		if (defender != null && !firstHitTargets.contains(defender.id())) {
			firstHitTargets.add(defender.id());
			int floor = Math.round(max(buffedLvl()) * 0.5f);
			if (damage < floor) {
				damage = floor;
			}
		}
		return damage;
	}

	private static final String FIRST_HIT_TARGETS = "first_hit_targets";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		int[] ids = new int[firstHitTargets.size()];
		int i = 0;
		for (int id : firstHitTargets) ids[i++] = id;
		bundle.put(FIRST_HIT_TARGETS, ids);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		firstHitTargets.clear();
		int[] ids = bundle.getIntArray(FIRST_HIT_TARGETS);
		if (ids != null) {
			for (int id : ids) firstHitTargets.add(id);
		}
	}
}

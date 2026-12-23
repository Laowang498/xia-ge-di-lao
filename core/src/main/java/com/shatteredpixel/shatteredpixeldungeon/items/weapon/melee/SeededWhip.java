/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 粘种之鞭子：2 阶近战武器（鞭）。
 *   - 伤害区间与藤条鞭子一致
 *   - 力量需求 11（每 2 级 -1，最低 10）
 *   - 攻击范围 2 格
 *   - 每次普攻（无需命中）：12% 概率在目标相邻空格召唤腐莓触手 3 回合；
 *     目标处于水上时概率 +15%（合计 27%）
 *   - 决斗家武技：原版Whip类「狠抽」
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SeededWhip extends MeleeWeapon {

	{
		image = ItemSpriteSheet.SEEDED_WHIP;
		hitSound = Assets.Sounds.WHIP_HIT;
		hitSoundPitch = 1f;

		tier = 2;
		RCH = 2;
	}

	/** 挥击音：鞭子武器音效.mp3 的前段（0~1.0s）。 */
	@Override
	public void playAttackSound() {
		Sample.INSTANCE.play(Assets.Sounds.WHIP_ATTACK, 1f, 1f);
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		if (lvl <= 5) {
			return 15 + 3 * lvl;
		}
		return 30 + 4 * (lvl - 5);
	}

	// 力量需求 11，每 2 级 -1，最低 10（floorDiv：0 级取 12）
	@Override
	public int STRReq(int lvl) {
		return Math.max(10, 11 - Math.floorDiv(lvl - 1, 2));
	}

	//武技：原版Whip类「狠抽」
	@Override
	protected void duelistAbility(Hero hero, Integer target) {

		ArrayList<Char> targets = new ArrayList<>();
		Char closest = null;

		hero.belongings.abilityWeapon = this;
		for (Char ch : Actor.chars()){
			if (ch.alignment == Char.Alignment.ENEMY
					&& !hero.isCharmedBy(ch)
					&& Dungeon.level.heroFOV[ch.pos]
					&& hero.canAttack(ch)){
				targets.add(ch);
				if (closest == null || Dungeon.level.trueDistance(hero.pos, closest.pos) > Dungeon.level.trueDistance(hero.pos, ch.pos)){
					closest = ch;
				}
			}
		}
		hero.belongings.abilityWeapon = null;

		if (targets.isEmpty()) {
			GLog.w(Messages.get(this, "ability_no_target"));
			return;
		}

		playAttackSound();
		Char finalClosest = closest;
		hero.sprite.attack(hero.pos, new Callback() {
			@Override
			public void call() {
				beforeAbilityUsed(hero, finalClosest);
				for (Char ch : targets) {
					//ability does no extra damage
					hero.attack(ch, 1, 0, Char.INFINITE_ACCURACY);
					if (!ch.isAlive()){
						onAbilityKill(hero, ch);
					}
				}
				Invisibility.dispel();
				hero.spendAndNext(hero.attackDelay());
				afterAbilityUsed(hero);
			}
		});
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()), augment.damageFactor(max()));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0), max(0));
		}
	}

	public String upgradeAbilityStat(int level){
		return augment.damageFactor(min(level)) + "-" + augment.damageFactor(max(level));
	}

	/** 当前英雄近战是否使用粘种之鞭子。 */
	public static SeededWhip equippedSeededWhip(Hero hero) {
		if (hero != null && hero.belongings != null
				&& hero.belongings.attackingWeapon() instanceof SeededWhip) {
			return (SeededWhip) hero.belongings.attackingWeapon();
		}
		return null;
	}

	/**
	 * 普通近战攻击时调用（由 Hero.attack 触发，无需命中）：
	 * 12% 概率（目标在水上时 27%）在目标相邻可站立空格召唤腐莓触手。
	 */
	public void onNormalAttack(Hero hero, Char target) {
		if (hero == null || target == null || Dungeon.level == null) return;

		float chance = 0.12f;
		if (Dungeon.level.water[target.pos]) {
			chance += 0.15f;
		}
		if (Random.Float() >= chance) {
			return;
		}

		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = target.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar(c) != null) continue;
			spots.add(c);
		}
		if (spots.isEmpty()) {
			return;
		}

		Tendril.spawn(hero, spots.get(Random.Int(spots.size())), 3f);
	}
}
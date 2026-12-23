/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 藤条鞭子：2 阶近战武器（鞭）。
 *   - 基础伤害 1~15（每级 +1，+3 到 5 级；6 级起每级 +4）
 *   - 力量需求 13（每 2 级 -1，最低 10）
 *   - 攻击范围 3 格
 *   - 距离 ≥2 的目标最终伤害 ×0.75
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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class RattanWhip extends MeleeWeapon {

	{
		image = ItemSpriteSheet.RATTAN_WHIP;
		hitSound = Assets.Sounds.WHIP_HIT;
		hitSoundPitch = 1f;

		tier = 2;
		RCH = 3;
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

	// 力量需求 13，每 2 级 -1，最低 10（floorDiv：0 级取 14）
	@Override
	public int STRReq(int lvl) {
		return Math.max(10, 13 - Math.floorDiv(lvl - 1, 2));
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

	/**
	 * 距离 ≥2 的目标最终伤害 ×0.75（越远越无力）。
	 * 仅在结算英雄普攻时生效（无目标时按原值）。
	 */
	@Override
	public int damageRoll(Char owner) {
		int damage = super.damageRoll(owner);

		if (owner instanceof Hero) {
			Char enemy = ((Hero) owner).attackTarget();
			if (enemy != null && Dungeon.level != null
					&& Dungeon.level.distance(owner.pos, enemy.pos) >= 2) {
				damage = Math.round(damage * 0.75f);
			}
		}

		return Math.max(0, damage);
	}
}
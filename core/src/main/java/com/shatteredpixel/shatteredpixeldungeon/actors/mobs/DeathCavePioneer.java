/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 开拓者（DeathCavePioneer）：死亡洞窟替换豺狼暴徒的重型破土机器人。
 *
 * 属性（用户 2026-11-14 口径）：生命60 / 攻击4~23 / 命中20 / 闪避12 / 防御0~10 / 经验8。
 * 掉落：50% 金币 50~125；10% 随机 3 阶护甲（生成池已排除不参与随机的护甲）。
 * 特性·适应性装甲：战斗受到伤害后 3 回合内提升该伤害类型的防御——
 *   物理：最小防御 6、最大防御翻倍（0~10 → 6~20）；
 *   魔法：最小魔抗 6、最大魔抗 20；
 *   困难词条挑战下改为对应类型 50% 伤害减免。
 *   脱战后 5 回合冷却，冷却期间不再触发。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCavePioneerSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class DeathCavePioneer extends DeathCaveRobot {

	private static final int TYPE_NONE  = 0;
	private static final int TYPE_PHYS  = 1;
	private static final int TYPE_MAGIC = 2;

	/** 当前适应类型 */
	private int adaptType = TYPE_NONE;
	/** 适应剩余回合 */
	private int adaptTurns = 0;
	/** 脱战冷却剩余回合 */
	private int adaptCooldown = 0;
	/** 棋局「装甲适应」：战斗中首次受击锁定的抗性类型（持续整场） */
	private int chessAdaptType = TYPE_NONE;

	private int chessAdaptMax() {
		int star = chessUnit != null ? Math.max(1, Math.min(3, chessUnit.star)) : 1;
		return star >= 3 ? 10 : star == 2 ? 4 : 2;
	}

	public int chessAdaptType() {
		return chessAdaptType;
	}

	{
		spriteClass = DeathCavePioneerSprite.class;

		HP = HT = 60;
		defenseSkill = 12;

		EXP = 8;
		lootChance = 0f;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(4, 23);
	}

	@Override
	public int attackSkill(Char target) {
		return 20;
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			int dr = super.drRoll();
			if (chessAdaptType == TYPE_PHYS) {
				dr += Random.NormalIntRange(1, chessAdaptMax());
			}
			return dr;
		}
		if (adaptTurns > 0 && adaptType == TYPE_PHYS && !harderAffix()) {
			return Random.NormalIntRange(6, 20);
		}
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	@Override
	public int magicResistRoll() {
		if (chessUnit != null) {
			return chessAdaptType == TYPE_MAGIC ? Random.NormalIntRange(1, chessAdaptMax()) : 0;
		}
		if (adaptTurns > 0 && adaptType == TYPE_MAGIC && !harderAffix()) {
			return Random.NormalIntRange(6, 20);
		}
		return 0;
	}

	/** 适应性装甲持续期间免疫过载 */
	@Override
	public void enterOverload() {
		if (adaptTurns > 0) return;
		super.enterOverload();
	}

	@Override
	public void damage(int dmg, Object src) {

		boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());

		// 地牢之奕「装甲适应」：战斗中首次受到伤害时锁定对应抗性（1~2 / 1~4 / 1~10）持续至战斗结束
		if (chessUnit != null) {
			super.damage(dmg, src);
			if (isAlive() && dmg > 0 && chessAdaptType == TYPE_NONE && isCombatDamage(src)) {
				chessAdaptType = magic ? TYPE_MAGIC : TYPE_PHYS;
				if (sprite != null) {
					sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
							magic ? "魔抗适应" : "防御适应");
				}
			}
			return;
		}

		// 困难词条：适应期间对应伤害类型 50% 减免（在防御结算之前）
		if (dmg > 0 && harderAffix() && adaptTurns > 0
				&& adaptType == (magic ? TYPE_MAGIC : TYPE_PHYS)) {
			dmg = Math.max(1, Math.round(dmg * 0.5f));
		}

		super.damage(dmg, src);

		// 受到战斗伤害后建立/刷新适应（冷却期间不触发）
		if (isAlive() && dmg > 0 && adaptCooldown <= 0 && isCombatDamage(src)) {
			adaptType = magic ? TYPE_MAGIC : TYPE_PHYS;
			adaptTurns = 3;
		}
	}

	@Override
	protected boolean act() {

		boolean inCombat = enemy != null && enemy.isAlive() && enemySeen;
		if (!inCombat) {
			//刚脱战：结束适应性并进入 5 回合冷却；之后冷却正常逐回合递减
			if (adaptTurns > 0) {
				adaptTurns = 0;
				adaptCooldown = 5;
			} else if (adaptCooldown > 0) {
				adaptCooldown--;
			}
		} else {
			if (adaptTurns > 0) adaptTurns--;
			if (adaptCooldown > 0) adaptCooldown--;
		}

		return super.act();
	}

	/** 困难词条挑战：词条挑战 + 更难的词条挑战 */
	@Override
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());
		if (chessUnit == null && harderAffix() && adaptTurns > 0
				&& adaptType == (magic ? TYPE_MAGIC : TYPE_PHYS)) bonus = Math.round(bonus * 0.5f);
		return Math.min(room, bonus);
	}

	private static boolean harderAffix() {
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	/** 战斗伤害：近战/投掷/魔法弹；中毒、燃烧、陷阱、环境等不触发适应 */
	private static boolean isCombatDamage(Object src) {
		if (src == null) return false;
		if (src instanceof Char) return true;
		if (src instanceof Item) return true;
		if (src instanceof Buff || src instanceof Blob || src instanceof Trap
				|| src instanceof Hunger) return false;
		return AntiMagic.RESISTS.contains(src.getClass());
	}

	@Override
	public void rollToDropLoot() {

		// 50% 金币 50~125
		if (Random.Float() < 0.5f) {
			Dungeon.level.drop(new Gold(Random.NormalIntRange(50, 125)), pos).sprite.drop();
		}

		// 10% 随机 3 阶护甲（tierIdx=2；pickArmorClass 内部已排除不参与随机的护甲）
		if (Random.Float() < 0.10f) {
			Armor armor = (Armor) Reflection.newInstance(Generator.pickArmorClass(2));
			armor.cursed = false;
			Dungeon.level.drop(armor, pos).sprite.drop();
		}
	}

	// ==================== 存档 ====================

	private static final String ADAPT_TYPE = "adapt_type";
	private static final String ADAPT_TURNS = "adapt_turns";
	private static final String ADAPT_CD = "adapt_cd";
	private static final String CHESS_ADAPT_TYPE = "chess_adapt_type";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ADAPT_TYPE, adaptType);
		bundle.put(ADAPT_TURNS, adaptTurns);
		bundle.put(ADAPT_CD, adaptCooldown);
		if (chessUnit != null) bundle.put(CHESS_ADAPT_TYPE, chessAdaptType);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		adaptType = bundle.getInt(ADAPT_TYPE);
		adaptTurns = bundle.getInt(ADAPT_TURNS);
		adaptCooldown = bundle.getInt(ADAPT_CD);
		chessAdaptType = bundle.contains(CHESS_ADAPT_TYPE) ? bundle.getInt(CHESS_ADAPT_TYPE) : TYPE_NONE;
	}
}

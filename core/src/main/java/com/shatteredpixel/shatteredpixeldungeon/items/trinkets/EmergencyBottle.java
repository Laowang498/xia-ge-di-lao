/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EmergencyHeal;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

/**
 * 应急药瓶（饰品）：
 * 上面写着「非紧急情况不得使用」，看来这是十分贵重的饰品。
 * 每场 BOSS 战开始时，在 4 回合内恢复 15 点生命；每级 +5 恢复量（0~3 级 = 15/20/25/30）。
 * 同一次 BOSS 战只触发一次（按层数记在饰品自身存档字段里）。
 */
public class EmergencyBottle extends Trinket {

	/** 基础总恢复量（0 级）。 */
	public static final int BASE_HEAL = 15;
	/** 每级增加的恢复量。 */
	public static final int HEAL_PER_LEVEL = 5;
	/** 恢复持续回合数。 */
	public static final int HEAL_TURNS = 4;

	private static final String LAST_BOSS_DEPTH = "last_boss_depth";

	{
		image = ItemSpriteSheet.EMERGENCY_BOTTLE;
	}

	/** 已触发过的 BOSS 层数（-1 = 尚未触发；随饰品入档）。 */
	private int lastBossDepth = -1;

	/** 无尽循环（2026-11-16）：层号回退后同一 BOSS 层号应在新循环重新触发一次。 */
	public void onEndlessLoop(){
		lastBossDepth = -1;
	}

	@Override
	protected int upgradeEnergyCost() {
		//与其他饰品一致：6 -> 6(12) -> 8(20) -> 10(30)
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", healAmount(buffedLvl()));
		} else {
			return Messages.get(this, "typical_stats_desc", healAmount(0));
		}
	}

	/** 当前携带该饰品时的总恢复量（未携带 = 0）。 */
	public static int healAmount() {
		return healAmount(trinketLevel(EmergencyBottle.class));
	}

	/** 指定饰品等级的总恢复量（-1 = 未携带）。 */
	public static int healAmount(int level) {
		if (level < 0) {
			return 0;
		}
		return BASE_HEAL + HEAL_PER_LEVEL * level;
	}

	/**
	 * BOSS 战开始（BOSS 首次上血条）时的统一入口，由 BossHealthBar.assignBoss 调用。
	 * 仅当携带应急药瓶、且该层尚未触发过时生效。
	 */
	public static void onBossBattleStart() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) {
			return;
		}
		EmergencyBottle bottle = hero.belongings.getItem(EmergencyBottle.class);
		if (bottle == null) {
			return;
		}
		if (Dungeon.depth <= 0 || bottle.lastBossDepth == Dungeon.depth) {
			return;
		}

		int amount = healAmount(bottle.buffedLvl());
		if (amount <= 0) {
			return;
		}

		bottle.lastBossDepth = Dungeon.depth;
		Buff.affect(hero, EmergencyHeal.class).set(amount, HEAL_TURNS);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LAST_BOSS_DEPTH, lastBossDepth);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		lastBossDepth = bundle.contains(LAST_BOSS_DEPTH) ? bundle.getInt(LAST_BOSS_DEPTH) : -1;
	}
}

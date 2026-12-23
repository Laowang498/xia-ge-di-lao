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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfEarthquake;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 地狱十八层新怪物的共享判定与本局掉落统计工具。
 */
public final class Hell18MobHelper {

	private Hell18MobHelper() {}

	// 本局累计掉落/击杀计数（由 Dungeon.init / storeInBundle / restoreFromBundle 同步）
	public static boolean dkKilled = false;
	public static int dkShieldPotionDrops = 0;

	public static boolean cerberusKilled = false;
	public static int cerberusHealDrops = 0;
	public static int cerberusWeaponDrops = 0;

	public static boolean wraithKnightKilled = false;
	public static boolean heavyWraithKilled = false;
	public static boolean oniKilled = false;
	public static boolean oniBladeDropped = false;
	public static boolean reaperKilled = false;
	public static boolean reaperScytheDropped = false;

	public static void reset() {
		dkKilled = false;
		dkShieldPotionDrops = 0;
		cerberusKilled = false;
		cerberusHealDrops = 0;
		cerberusWeaponDrops = 0;
		wraithKnightKilled = false;
		heavyWraithKilled = false;
		oniKilled = false;
		oniBladeDropped = false;
		reaperKilled = false;
		reaperScytheDropped = false;
	}

	private static final String KEY_DK_KILLED = "hell18_dk_killed";
	private static final String KEY_DK_POT = "hell18_dk_pot";
	private static final String KEY_CERB_KILLED = "hell18_cerb_killed";
	private static final String KEY_CERB_HEAL = "hell18_cerb_heal";
	private static final String KEY_CERB_WPN = "hell18_cerb_wpn";
	private static final String KEY_WK_KILLED = "hell18_wk_killed";
	private static final String KEY_HW_KILLED = "hell18_hw_killed";
	private static final String KEY_ONI_KILLED = "hell18_oni_killed";
	private static final String KEY_ONI_BLADE = "hell18_oni_blade_dropped";
	private static final String KEY_REAPER_KILLED = "hell18_reaper_killed";
	private static final String KEY_REAPER_SCYTHE = "hell18_reaper_scythe_dropped";

	public static void store(Bundle bundle) {
		bundle.put(KEY_DK_KILLED, dkKilled);
		bundle.put(KEY_DK_POT, dkShieldPotionDrops);
		bundle.put(KEY_CERB_KILLED, cerberusKilled);
		bundle.put(KEY_CERB_HEAL, cerberusHealDrops);
		bundle.put(KEY_CERB_WPN, cerberusWeaponDrops);
		bundle.put(KEY_WK_KILLED, wraithKnightKilled);
		bundle.put(KEY_HW_KILLED, heavyWraithKilled);
		bundle.put(KEY_ONI_KILLED, oniKilled);
		bundle.put(KEY_ONI_BLADE, oniBladeDropped);
		bundle.put(KEY_REAPER_KILLED, reaperKilled);
		bundle.put(KEY_REAPER_SCYTHE, reaperScytheDropped);
	}

	public static void restore(Bundle bundle) {
		dkKilled = bundle.contains(KEY_DK_KILLED) && bundle.getBoolean(KEY_DK_KILLED);
		dkShieldPotionDrops = bundle.contains(KEY_DK_POT) ? bundle.getInt(KEY_DK_POT) : 0;
		cerberusKilled = bundle.contains(KEY_CERB_KILLED) && bundle.getBoolean(KEY_CERB_KILLED);
		cerberusHealDrops = bundle.contains(KEY_CERB_HEAL) ? bundle.getInt(KEY_CERB_HEAL) : 0;
		cerberusWeaponDrops = bundle.contains(KEY_CERB_WPN) ? bundle.getInt(KEY_CERB_WPN) : 0;
		wraithKnightKilled = bundle.contains(KEY_WK_KILLED) && bundle.getBoolean(KEY_WK_KILLED);
		heavyWraithKilled = bundle.contains(KEY_HW_KILLED) && bundle.getBoolean(KEY_HW_KILLED);
		oniKilled = bundle.contains(KEY_ONI_KILLED) && bundle.getBoolean(KEY_ONI_KILLED);
		oniBladeDropped = bundle.contains(KEY_ONI_BLADE) && bundle.getBoolean(KEY_ONI_BLADE);
		reaperKilled = bundle.contains(KEY_REAPER_KILLED) && bundle.getBoolean(KEY_REAPER_KILLED);
		reaperScytheDropped = bundle.contains(KEY_REAPER_SCYTHE) && bundle.getBoolean(KEY_REAPER_SCYTHE);
	}

	/** 是否为魔法伤害来源（含法杖、灵爆卷轴、幽冥斩等）。 */
	public static boolean isMagical(Object src) {
		if (src == null) return false;
		return src instanceof Wand
				|| src instanceof ScrollOfPsionicBlast
				|| src instanceof WraithKnight.GhostSlashDamage
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
				|| src instanceof Burning
				|| src instanceof Corrosion
				|| src instanceof Poison
				|| src instanceof Ooze
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking
				|| src instanceof Blazing
				|| src.getClass().getSimpleName().contains("Bolt")
				|| src.getClass().getSimpleName().contains("Magic");
	}

	/** 是否为诅咒/坠落/地形等机制杀。 */
	public static boolean isMechanismKill(Object src) {
		return src instanceof Curse || src instanceof Chasm;
	}

	/** 是否为火焰来源。 */
	public static boolean isFire(Object src) {
		return src instanceof Burning || src instanceof Fire || src instanceof Inferno || src instanceof Blazing;
	}

	/** 是否为毒/火来源。 */
	public static boolean isPoisonOrFire(Object src) {
		return isFire(src) || src instanceof Poison || src instanceof ToxicGas;
	}

	/** 是否为震地卷轴或腐蚀伤害来源。 */
	public static boolean isEarthquakeOrCorrosion(Object src) {
		return src instanceof ScrollOfEarthquake
				|| src instanceof Corrosion
				|| src instanceof CorrosiveGas
				|| src instanceof Ooze;
	}

	/** 气体免疫列表（幽魂骑士/重甲幽魂通用）。 */
	public static final Class<?>[] GAS_IMMUNITIES = new Class<?>[]{
			ToxicGas.class,
			ParalyticGas.class,
			ConfusionGas.class,
			StenchGas.class,
			CorrosiveGas.class,
			Blob.class
	};

	/** 标记幽魂无灵魂免疫灵爆日志（避免刷屏）。 */
	public static void warnNoSoul(String name) {
		GLog.n(name + "没有灵魂，免疫灵爆伤害！");
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 寒霜护甲（FrozenEssenceArmorBuff）：冰霜史莱姆在「困难词条挑战」下释放寒冰地带时，
 * 自身获得的护甲加成（DR +4），持续 8 回合（用户口径 2026-10-18）。
 * 由 FrostSlime.drRoll() 读取（存在即 +4）。隐藏 buff（无图标）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class FrozenEssenceArmorBuff extends FlavourBuff {

	/** 护甲（DR）加成。 */
	public static final int DR_BONUS = 4;

}

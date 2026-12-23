/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 本批新增武器（铁三叉戟 / 海盗弯刀 / 双节棍 / 铁柄双节棍 / 小锤 / 羊角锤）的共同基类。
 * 这批武器不提供决斗家武技：隐藏技能按钮、技能描述与默认动作，
 * 避免出现"点了没反应"的无效武技（见 MeleeWeapon.hasDuelistAbility）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

public abstract class NoAbilityWeapon extends MeleeWeapon {

	//本批武器不提供决斗家武技
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}
}
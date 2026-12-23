/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战："额外耐久"类词条（投掷物额外耐久16 / 护甲额外耐久39）的统一加成入口。
 * 实现者：MissileWeapon、有耐久机制的护甲（BreakableMail / BoulderArmor / OstanHeavyArmor）。
 * 说明：加成在词条掷出/刷新时"烘焙"进物品自身字段（随物品入档），而非每次动态求和。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

public interface AffixDurabilityHolder {

	/** 附加耐久上限 +amount（并按需同步当前耐久/剩余耐久）。 */
	void extendDurabilityByAffix( int amount );

	/** 重掷词条：把耐久加成直接设为 bonus（补足或收回差值，并钳制当前耐久不超上限）。 */
	void setDurabilityAffixBonus( int bonus );

	/** 当前词条耐久加成值（无词条为 0）。 */
	int durabilityAffixBonus();
}
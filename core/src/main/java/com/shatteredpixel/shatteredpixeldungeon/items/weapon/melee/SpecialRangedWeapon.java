/*
 * 虾哥地牢 · 特殊远程武器接口（2026-11-02）
 *
 * 用于沙漠之鹰系这类「近战攻击接口 + 投掷结算口径」的武器：
 *  - AttackPower.scopeOf 返回 THROWN：吃投掷伤害加成与形态投掷乘区，不吃近战专属加伤；
 *  - AffixStats.attackBonus 按 attackBonusFactor() 折算全部攻击力来源；
 *  - MeleeWeapon 详情页的伤害区间按投掷口径显示。
 *
 * 不实现本接口的武器（包括电磁枪/音叉）保持原有行为。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

public interface SpecialRangedWeapon {

	/**
	 * 攻击力增幅折算系数（含武器词条 + 护甲词条 + 奇妙魔弹）。
	 * 1.0 = 全额；0.5 = 只吃一半。
	 */
	float attackBonusFactor();
}
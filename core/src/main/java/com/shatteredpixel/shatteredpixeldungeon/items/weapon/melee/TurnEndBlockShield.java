/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 盾牌「回合结束未造成近战伤害 → 格挡」触发标记接口（2026-11-04 触发逻辑改造）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

/**
 * 实现者需提供 blockValue()（随等级成长的格挡值）；
 * 力量门槛由公共触发逻辑（TrueShield.onHeroTurnEnd）统一用 Weapon.STRReq() 判定。
 * 当前实现者：TrueShield（六边形木盾/巨型盾牌/新增盾牌系）、SmallWoodenShield（普通小木盾）。
 */
public interface TurnEndBlockShield {

	int blockValue();

}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 皇家老鼠守卫精灵（shuaige dilao mod）。
 *
 * 与老鼠守卫精灵完全同构（rat_guard.png 上下两排、每排 15 帧、16x15；上排持盾 / 下排无盾），
 * 唯一差异是贴图：royal_rat_guard.png —— 金盾 + 金头盔（玩家口径 2026-10-12，已审核通过）。
 * 盾牌碎裂后的换排逻辑、读档同步等全部继承自 RatGuardSprite。
 */
package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;

public class RoyalRatGuardSprite extends RatGuardSprite {

	@Override
	protected String guardTexture() {
		return Assets.Sprites.ROYAL_RAT_GUARD;
	}
}
/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 调试棒（控制台专属，编码 11451）
 *
 * 仅用于快速验证流程/击杀 BOSS：
 *  - 基础伤害 9999（最小/最大都固定）；
 *  - 力量需求 0，任何职业都可直接装备；
 *  - 命中率大幅提高，避免调试时因闪避反复空挥；
 *  - 不进入任何生成池/商店，只能通过控制台刷出。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.debug;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DebugStick extends MeleeWeapon {

	{
		image = ItemSpriteSheet.QUARTERSTAFF;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1f;

		tier = 5;
		ACC = 100f;
	}

	@Override
	public int min(int lvl) {
		return 9999;
	}

	@Override
	public int max(int lvl) {
		return 9999;
	}

	@Override
	public int STRReq(int lvl) {
		return 0;
	}
}

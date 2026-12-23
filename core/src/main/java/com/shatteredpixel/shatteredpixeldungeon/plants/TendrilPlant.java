/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 腐莓触手幼苗（元素精灵·木灵专精）：
 * - 由「腐莓触手之种」种下；种下 2 回合后原地变为腐莓触手（持续 20 回合）；
 * - 成熟结算由英雄身上的隐藏跟踪（ElfTalentFuncs.TendrilSprouts）执行；
 * - 未成熟时被踩踏：无效果，仅被踩毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.plants;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class TendrilPlant extends Plant {

	{
		//TODO 暂用腐莓植株贴图占位；待腐莓触手专属美术后替换
		image = 0;
		seedClass = Seed.class;
	}

	@Override
	public void activate( Char ch ) {
		//未成熟的幼苗被踩踏：无附加效果（成熟由跟踪计时结算）
	}

	public static class Seed extends Plant.Seed {
		{
			//TODO 暂用腐莓之种图标占位；待腐莓触手种子专属图标后替换
			image = ItemSpriteSheet.SEED_ROTBERRY;

			plantClass = TendrilPlant.class;
		}
		//种下计时统一由 Level.plant 挂钩（覆盖手种/生长炸弹/击杀绽放/元素增幅等全部路径）
	}
}
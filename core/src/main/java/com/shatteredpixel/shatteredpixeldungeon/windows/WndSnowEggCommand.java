/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物雪蛋的长按指挥窗：跟随 / 探图 / 驻守。
 * 与 WndPetCommand 同姿势（匿名子类 + 静态工厂），避免 WndOptions 构造期 enabled() 读不到字段。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class WndSnowEggCommand {

	private static final String BODY =
			"指挥你的雪蛋：\n"
					+ "· 跟随：跟在你身边，不主动探图\n"
					+ "· 探图：自动寻找并拾取地面物品（背包满时改为跟随）\n"
					+ "· 驻守：留在原地，不移动、不拾取，只驱散黑雾";

	private WndSnowEggCommand() {}

	public static Window create( PetSnowEgg pet ) {
		return new WndOptions( pet.name(), BODY, "跟随", "探图", "驻守" ) {

			@Override
			protected boolean enabled( int index ) {
				return pet != null && pet.isAlive();
			}

			@Override
			protected void onSelect( int index ) {
				if (pet == null || !pet.isAlive()) return;

				switch (index) {
					case 0:
						pet.selectFollow();
						GLog.i( "宠物雪蛋：跟随你。" );
						pet.showPetTag( "跟随" );
						break;
					case 1:
						pet.selectExplore();
						GLog.i( "宠物雪蛋：开始探图拾取。" );
						pet.showPetTag( "探图" );
						break;
					case 2:
						pet.selectGuard();
						GLog.i( "宠物雪蛋：原地驻守。" );
						pet.showPetTag( "驻守" );
						break;
				}
			}
		};
	}
}

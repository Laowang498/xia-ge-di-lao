/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏彩蛋·友方前女友的指挥窗：描述 + 两个按钮「跟随」「驻守标记点」。
 * - 跟随：清除驻守点，立即跟随玩家；
 * - 驻守标记点：进入选格模式，点地图一格指定驻守点（到达后原地待命、只打靠近的敌人）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriendAlly;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class WndEinoPet extends WndOptions {

	private final EinoExGirlfriendAlly pet;

	public WndEinoPet( EinoExGirlfriendAlly pet ) {
		super( Messages.titleCase( pet.name() ),
				Messages.get( WndEinoPet.class, "body" ),
				Messages.get( WndEinoPet.class, "option_follow" ),
				Messages.get( WndEinoPet.class, "option_defend" ) );
		this.pet = pet;
	}

	@Override
	protected void onSelect( int index ) {
		if (pet == null || !pet.isAlive()) return;

		if (index == 0) {
			//跟随：清除驻守点，立即跟玩家
			pet.followHero();
			GLog.i( Messages.get( WndEinoPet.class, "follow_ok" ) );

		} else if (index == 1) {
			//驻守标记点：进入选格模式，点地图一格指定驻守点
			GameScene.selectCell( new CellSelector.Listener() {
				@Override
				public void onSelect( Integer cell ) {
					if (cell == null || pet == null || !pet.isAlive()) return;
					if (cell < 0 || cell >= Dungeon.level.length()
							|| !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
							|| Dungeon.level.avoid[cell]) {
						GLog.w( Messages.get( WndEinoPet.class, "defend_bad" ) );
						return;
					}
					pet.defendPos( cell );
					GLog.i( Messages.get( WndEinoPet.class, "defend_ok" ) );
				}

				@Override
				public String prompt() {
					return Messages.get( WndEinoPet.class, "defend_prompt" );
				}
			} );
		}
	}
}
/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom window.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

/**
 * 随从骑士长按指挥面板（2026-11-04）：
 *   跟随 / 驻守 / 潜行搜寻资源（潜行中为「取消潜行」）。
 * 参照 WndSnowEggCommand 的 WndOptions 模式（文案先中文，硬编码同 SnowEggCommand 惯例）。
 */
public class WndKnightCommand {

	private WndKnightCommand() {}

	public static void show( final BraveKnight knight ) {
		boolean sneaking = knight.mode() == BraveKnight.MODE_SNEAK;

		String[] options = sneaking
				? new String[]{ "跟随", "驻守", "取消潜行" }
				: new String[]{ "跟随", "驻守", "潜行搜寻资源" };

		GameScene.show( new WndOptions(
				knight.name(),
				"指挥你的随从骑士。",
				options ) {
			@Override
			protected void onSelect( int index ) {
				switch (index) {
					case 0:
						knight.setMode( BraveKnight.MODE_FOLLOW );
						knight.showPetTag( "跟随" );
						break;
					case 1:
						knight.setMode( BraveKnight.MODE_GUARD );
						knight.showPetTag( "驻守" );
						break;
					case 2:
						if (knight.mode() == BraveKnight.MODE_SNEAK) {
							knight.setMode( BraveKnight.MODE_FOLLOW );
							knight.showPetTag( "取消潜行" );
						} else {
							knight.setMode( BraveKnight.MODE_SNEAK );
							knight.showPetTag( "潜行搜寻" );
						}
						break;
				}
			}
		} );
	}
}

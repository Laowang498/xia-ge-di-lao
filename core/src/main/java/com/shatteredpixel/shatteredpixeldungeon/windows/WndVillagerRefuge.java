/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom window. Same style as WndQuest (message + OK).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

/** 落难村民·初始对话窗（与悲伤幽灵同款 WndQuest 样式）。 */
public class WndVillagerRefuge extends WndQuest {

	public WndVillagerRefuge( VillagerRefugee villager ) {
		super( villager, Messages.get( VillagerRefugee.class, "quest_start" ) );
	}
}
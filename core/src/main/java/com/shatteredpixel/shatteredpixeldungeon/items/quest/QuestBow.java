/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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

package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 任务弓：弓箭手「取回弓」任务的目标物品。
 * <p>
 * 仅在已接受该任务时于第 16 层随机生成；拾取后任务进度推进为"已取到弓"，
 * 带回第 17 层交给精灵弓箭手即完成交付。
 * 不可装备、不可出售（value=0）、不可丢弃，避免任务物品丢失导致任务无法完成。
 */
public class QuestBow extends Item {

	{
		image = ItemSpriteSheet.SPIRIT_BOW;
		stackable = false;
		unique = true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		if (super.doPickUp( hero, pos )) {
			//弓箭手任务：拾取任务弓 → 推进「取回弓」进度
			QuestManager.onBowRetrieved();
			return true;
		}
		return false;
	}

	@Override
	public void doDrop( Hero hero ) {
		//任务物品不可丢弃（防止丢失后任务无法完成）
		GLog.w( Messages.get( this, "no_drop" ) );
	}
}
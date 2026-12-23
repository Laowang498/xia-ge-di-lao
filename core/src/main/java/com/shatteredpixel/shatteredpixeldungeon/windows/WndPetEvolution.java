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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.items.PetFood;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 宠物史莱姆进化选择窗口：宠物满级且尚未进化时，使用宠物饲料弹出。
 * 仅显示形态名(不含进化数值)；选择后进化 + 消耗 1 个饲料 + 消耗 1 回合；关闭窗口未选择则不消耗。
 */
public class WndPetEvolution extends WndOptions {

	private final PetSlime pet;
	private final PetFood food;

	public WndPetEvolution( PetSlime pet, PetFood food ) {
		super( new ItemSprite( ItemSpriteSheet.PET_FOOD ),
				Messages.get( WndPetEvolution.class, "title" ),
				Messages.get( WndPetEvolution.class, "message" ),
				Messages.get( WndPetEvolution.class, "opt_heal" ),
				Messages.get( WndPetEvolution.class, "opt_metal" ) );
		this.pet = pet;
		this.food = food;
	}

	@Override
	protected void onSelect( int index ) {
		Hero hero = Dungeon.hero;
		if (hero == null || pet == null || !pet.isAlive() || pet.isEvolved()) {
			return;
		}
		int type = (index == 0) ? PetSlime.EVO_HEAL : PetSlime.EVO_METAL;
		if (pet.evolve( type )) {
			//消耗 1 个宠物饲料 + 1 回合
			if (food != null) {
				food.detach( hero.belongings.backpack );
			}
			hero.spendAndNext( 1f );
		}
	}
}

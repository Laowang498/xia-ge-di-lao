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

package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.JacobKern;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/*
 * 亡灵术士的英雄遗骸：
 * 翻动（使用）后获得 1 个灵魂碎片（SoulShard，可被黑暗法杖灌注消耗）。
 * 若本层存在守骸雅克布*克恩，则其转为随从跟随战斗（不离开本层）。
 * 其余掉落物仍走原版遗骸机制（RemainsItem 之外由 Bones 生成的随机骸骨装备）。
 */
public class NecromancerRemains extends RemainsItem {

	{
		image = ItemSpriteSheet.SEAL_SHARD;
	}

	@Override
	protected void doEffect(Hero hero) {
		SoulShard shard = new SoulShard();

		if (shard.collect(hero.belongings.backpack)){
			GLog.p(Messages.get(this, "grant_shard"));
		} else {
			Dungeon.level.drop(shard, hero.pos).sprite.drop();
			GLog.i(Messages.get(this, "dropped"));
		}

		//若本层有守骸雅克布*克恩，将其转为随从
		boolean converted = false;
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof JacobKern && ((JacobKern)m).isGuarding()){
				((JacobKern)m).followHero();
				converted = true;
			}
		}
		if (converted){
			GLog.p(Messages.get(this, "kern_follow"));
		}
	}

}
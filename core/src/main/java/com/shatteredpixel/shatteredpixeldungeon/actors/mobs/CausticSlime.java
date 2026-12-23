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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CausticSlimeSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class CausticSlime extends Slime implements MobDeathEffect {
	
	{
		spriteClass = CausticSlimeSprite.class;
		
		properties.add(Property.ACIDIC);
	}
	
	@Override
	public int attackProc( Char enemy, int damage ) {
		if (Random.Int( 2 ) == 0) {
			Buff.affect( enemy, Ooze.class ).set( Ooze.DURATION );
			enemy.sprite.burst( 0x000000, 5 );
		}
		
		return super.attackProc( enemy, damage );
	}
	
	/**
	 * 观察者防守（玩家口径 2026-11-01）：玩家放的蚀化史莱姆死亡时，对周围 1 格内的敌人
	 * 施加 99 回合腐蚀淤泥。byPlayerTrap 标上，让这笔 DOT 伤害计入观察者的受伤蓄能。
	 * 2026-11-06 玩家口径：绝命精英「史诗级加强」的蚀化史莱姆同样走这条（不计观察者蓄能）。
	 */
	@Override
	public void onDeath( Object cause ) {
		//2026-11-06 玩家口径：绝命精英「史诗级加强」的蚀化史莱姆死亡时同样触发淤泥陷阱（腐蚀淤泥 99 回合）
		if (playerPlaced || eliteBoosted) {
			for (int ofs : PathFinder.NEIGHBOURS9) {
				int c = pos + ofs;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				Char ch = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( c );
				if (ch == null || ch == this || !ch.isAlive()) continue;
				if (ch.alignment == alignment) continue;          //只打敌人（英雄/英雄阵营）
				Ooze ooze = Buff.affect( ch, Ooze.class );
				//只有玩家放置的才计入观察者受伤蓄能
				if (playerPlaced) ooze.byPlayerTrap = true;
				ooze.set( 99f );
				ch.sprite.burst( 0x000000, 5 );
			}
		}
	}

	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero.lvl > maxLvl + 2) return;
		
		super.rollToDropLoot();
		
		//2026-11-13 修复：原版 do-while 在 8 邻格全为 solid 且不可通行时（观察者可把史莱姆
		//放进全封闭格）会无限循环卡死。改为最多尝试 8 次，找不到就落在脚下。
		int ofs = 0;
		for (int i = 0; i < 8; i++){
			int candidate = PathFinder.NEIGHBOURS8[Random.Int(8)];
			if (!Dungeon.level.solid[pos + candidate] || Dungeon.level.passable[pos + candidate]){
				ofs = candidate;
				break;
			}
		}
		Dungeon.level.drop( new GooBlob(), pos + ofs ).sprite.drop( pos );
	}
}

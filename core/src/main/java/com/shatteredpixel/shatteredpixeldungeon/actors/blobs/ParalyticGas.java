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

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

public class ParalyticGas extends Blob {

	public static final int POTION_DURATION = 6;
	private int potionLife = 0;
	
	{
		//acts after mobs, to give them a chance to resist paralysis
		actPriority = MOB_PRIO - 1;
	}

	@Override
	public void markPotionSourced(){
		super.markPotionSourced();
		potionLife = POTION_DURATION;
	}

	@Override
	public boolean act(){
		if (potionSourced() && volume > 0 && potionLife > 0){
			potionLife--;
			if (potionLife <= 0){
				fullyClear();
				return true;
			}
		}
		return super.act();
	}
	
	@Override
	protected void evolve() {
		super.evolve();
		
		Char ch;
		int cell;

		for (int i = area.left; i < area.right; i++) {
			for (int j = area.top; j < area.bottom; j++) {
				cell = i + j * Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar(cell)) != null) {
					//宝可梦模式：玩家投掷药水产生的麻痹气体不伤自己的宠物
					if (potionSourced() && com.shatteredpixel.shatteredpixeldungeon.PokemonMode.potionWard( ch )) continue;
					//女巫子职业被动：雾气庇护期间自己不受麻痹气体影响
					if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchGasWard.blocks(ch)) continue;
					if (!ch.isImmune(this.getClass()))
						Buff.prolong(ch, Paralysis.class, Paralysis.DURATION);
				}
			}
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "potion_life", potionLife );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		potionLife = bundle.contains( "potion_life" ) ? bundle.getInt( "potion_life" )
				: (potionSourced() && volume > 0 ? POTION_DURATION : 0);
		if (potionSourced() && volume > 0 && potionLife <= 0) potionLife = POTION_DURATION;
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		
		emitter.pour( Speck.factory( Speck.PARALYSIS ), 0.4f );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}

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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class ToxicGas extends Blob implements Hero.Doom {

	/**
	 * 「这团毒气是玩家自己埋的毒雾陷阱起的」（2026-10-28 玩家口径：毒雾陷阱的伤害也计入受伤蓄能）。
	 * 由 {@link com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap#activate()} 在
	 * playerLaid 时置位，SpectatorMode.onHeroDamaged 认它。
	 *
	 * 已知上限（per-level blob）：同层的毒气是**一个** Blob 实例，一旦被玩家陷阱点过一次，
	 * 这层之后由怪/引擎起的同类毒气也一起算玩家伤害。观察者模式下毒气基本只有玩家能起，
	 * 这个误差可以接受；真要分清得改成按格记账，等玩家提再说。
	 */
	public boolean byPlayerTrap = false;

	@Override
	protected void evolve() {
		super.evolve();

		int damage = 1 + Dungeon.scalingDepth()/5;

		Char ch;
		int cell;

		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar( cell )) != null) {
					if (!ch.isImmune(this.getClass()) && damages(ch)) {

						ch.damage(damage, this);
					}
				}
			}
		}
	}

	/**
	 * 该单位是否会被本气体造成伤害。
	 * 默认对所有单位生效（保持原版行为与既有子类不变）；
	 * 子类可覆写以限定作用对象（如变怪物·腐臭老鼠的毒雾只伤敌人、不伤友军/中立）。
	 * 女巫子职业被动：雾气庇护期间自己不受毒气伤害。
	 */
	protected boolean damages( Char ch ){
		//宝可梦模式：玩家投掷药水产生的毒雾不伤自己的宠物
		if (potionSourced() && com.shatteredpixel.shatteredpixeldungeon.PokemonMode.potionWard( ch )) return false;
		return !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchGasWard.blocks(ch);
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );

		emitter.pour( Speck.factory( Speck.TOXIC ), 0.4f );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
	
	@Override
	public void onDeath() {
		
		Badges.validateDeathFromGas();
		
		Dungeon.fail( this );
		GLog.n( Messages.get(this, "ondeath") );
	}
}

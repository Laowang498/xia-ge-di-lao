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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class Poison extends Buff implements Hero.Doom, Buff.DOTbuff {
	
	protected float left;

	/**
	 * 「腐蚀僵尸挂的中毒」记号 —— SpectatorMode.onHeroDamaged 靠它把中毒 DOT 算进受伤蓄能
	 * （玩家口径 2026-10-09）。唯一打标记的地方是 AcidZombie.zap 的毒液弹。
	 *
	 * 毒陷阱/毒气 blob/其他怪挂的中毒一律不带这个标记 —— 一分能量都不给，
	 * 不破 2026-10-07「引擎原生陷阱不喂能量」那套口径。
	 *
	 * ponytail: 只记「最近一次是僵尸挂的」—— Poison 是同一个实例被复用/续期的
	 * （Buff.affect 已有就返回旧的），所以僵尸续过的同一坨也算僵尸的。要分得更细就得分来源计数。
	 */
	public boolean byAcidZombie = false;

	/**
	 * 「观察者埋的毒镖陷阱挂的中毒」记号（玩家口径 2026-10-12）——
	 * 毒镖陷阱造成的持续中毒伤害也要计入受伤蓄能（+能量/+上限），
	 * SpectatorMode.onHeroDamaged 靠它识别。
	 *
	 * 唯一打标记的地方是 SpectatorSpawn 放下的 PoisonDartTrap（Trap.playerLaid == true）。
	 * 引擎原生毒镖陷阱（天狗战等）不带这个标记 —— 一分能量都不给，口径同 Ooze.byPlayerTrap。
	 */
	public boolean byPlayerTrap = false;

	private static final String LEFT	= "left";
	private static final String BY_ACID_ZOMBIE	= "byAcidZombie";
	private static final String BY_PLAYER_TRAP	= "byPlayerTrap";

	{
		type = buffType.NEGATIVE;
		announced = true;
	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( BY_ACID_ZOMBIE, byAcidZombie );
		bundle.put( BY_PLAYER_TRAP, byPlayerTrap );

	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
		if (bundle.contains( BY_ACID_ZOMBIE )){
			byAcidZombie = bundle.getBoolean( BY_ACID_ZOMBIE );
		}
		if (bundle.contains( BY_PLAYER_TRAP )){
			byPlayerTrap = bundle.getBoolean( BY_PLAYER_TRAP );
		}
	}
	
	//剩余持续时间（用于恶性传播读取）
	public float left(){
		return left;
	}
	
	public void set( float duration ) {
		this.left = Math.max(chessDuration(target, duration), left);
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	public void extend( float duration ) {
		this.left += chessDuration(target, duration);
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	public void delay( float turns ){
		spend(turns);
	}
	
	@Override
	public int icon() {
		return BuffIndicator.POISON;
	}
	
	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.6f, 0.2f, 0.6f);
	}

	public String iconTextDisplay(){
		return Integer.toString((int) left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns(left));
	}

	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target) && target.sprite != null){
			CellEmitter.center(target.pos).burst( PoisonParticle.SPLASH, 5 );
			return true;
		} else
			return false;
	}

	@Override
	public void detach() {
		target.needsIncomingDOTUpdate = true;
		super.detach();
	}

	@Override
	public boolean act() {
		if (target.isAlive()) {
			
			target.damage( (int)(left / 3) + 1, this );
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci.envTickDelay( TICK ) );
			
			if ((left -= TICK) <= 0) {
				detach();
			}
			target.needsIncomingDOTUpdate = true;
			
		} else {
			
			detach();
			
		}
		
		return true;
	}

	@Override
	public int totalIncomingDMG() {
		int total = 0;
		for (int i = (int)Math.ceil(left); i > 0; i--){
			total += i/3 + 1;
		}
		return total;
	}

	@Override
	public void onDeath() {
		Badges.validateDeathFromPoison();
		
		Dungeon.fail( this );
		GLog.n( Messages.get(this, "ondeath") );
	}
}

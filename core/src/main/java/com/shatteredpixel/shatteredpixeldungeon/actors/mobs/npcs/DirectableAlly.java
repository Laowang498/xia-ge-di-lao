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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

public class DirectableAlly extends NPC {

	{
		alignment = Char.Alignment.ALLY;
		intelligentAlly = true;
		WANDERING = new Wandering();
		HUNTING = new Hunting();
		state = WANDERING;

		//before other mobs
		actPriority = MOB_PRIO + 1;

	}

	protected boolean attacksAutomatically = true;

	//是否可随玩家进入下一楼层（默认 true；雅克布*克恩等特殊盟友覆写为 false 留在当前层）
	protected boolean crossesFloors = true;

	public boolean crossesFloors(){
		return crossesFloors;
	}

	protected int defendingPos = -1;
	protected boolean movingToDefendPos = false;
	//一次性移动（「前往一个地点」）：到达或受阻后自动恢复跟随，不做永久驻守
	protected boolean tempMove = false;

	public void defendPos( int cell ){
		defendingPos = cell;
		movingToDefendPos = true;
		tempMove = false;
		aggro(null);
		state = WANDERING;
	}

	/** 「前往一个地点」：走到指定格子后恢复跟随（非永久驻守）。 */
	public void moveToCell( int cell ){
		defendingPos = cell;
		movingToDefendPos = true;
		tempMove = true;
		aggro(null);
		state = WANDERING;
	}

	public void clearDefensingPos(){
		defendingPos = -1;
		movingToDefendPos = false;
		tempMove = false;
	}

	public void followHero(){
		defendingPos = -1;
		movingToDefendPos = false;
		tempMove = false;
		aggro(null);
		state = WANDERING;
	}

	public void targetChar( Char ch ){
		defendingPos = -1;
		movingToDefendPos = false;
		tempMove = false;
		aggro(ch);
		target = ch.pos;
	}

	/**
	 * 是否处于「战斗状态」：正与某个敌人交战，或视野内存在存活的敌对单位。
	 * 用于「前往一个地点」的禁用判定（战斗中不允许走位）。
	 */
	public boolean inCombat(){
		if (enemy != null && enemy.isAlive()){
			return true;
		}
		if (Dungeon.level == null || fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			return false;
		}
		for (Mob m : Dungeon.level.mobs){
			if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY && fieldOfView[m.pos]){
				return true;
			}
		}
		return false;
	}

	/** 宠物指令反馈标签（头顶飘字）。 */
	public void showPetTag( String text ){
		if (sprite != null && sprite.visible){
			sprite.showStatus( CharSprite.NEUTRAL, text );
		}
	}

	@Override
	public void aggro(Char ch) {
		enemy = ch;
		if (!movingToDefendPos && state != PASSIVE){
			state = HUNTING;
		}
	}

	public void directTocell( int cell ){
		if (!Dungeon.level.heroFOV[cell]
				|| Actor.findChar(cell) == null
				|| (Actor.findChar(cell) != Dungeon.hero && Actor.findChar(cell).alignment != Char.Alignment.ENEMY)){
			defendPos( cell );
			return;
		}

		if (Actor.findChar(cell) == Dungeon.hero){
			followHero();

		} else if (Actor.findChar(cell).alignment == Char.Alignment.ENEMY){
			targetChar(Actor.findChar(cell));

		}
	}

	private static final String DEFEND_POS = "defend_pos";
	private static final String MOVING_TO_DEFEND = "moving_to_defend";
	private static final String TEMP_MOVE = "temp_move";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DEFEND_POS, defendingPos);
		bundle.put(MOVING_TO_DEFEND, movingToDefendPos);
		bundle.put(TEMP_MOVE, tempMove);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(DEFEND_POS)) defendingPos = bundle.getInt(DEFEND_POS);
		movingToDefendPos = bundle.getBoolean(MOVING_TO_DEFEND);
		tempMove = bundle.contains(TEMP_MOVE) && bundle.getBoolean(TEMP_MOVE);
	}

	private class Wandering extends Mob.Wandering {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if ( enemyInFOV
					&& attacksAutomatically
					&& !movingToDefendPos
					&& (defendingPos == -1 || !Dungeon.level.heroFOV[defendingPos] || canAttack(enemy))) {

				enemySeen = true;

				notice();
				alerted = true;
				state = HUNTING;
				target = enemy.pos;

			} else {

				enemySeen = false;

				int oldPos = pos;
				target = defendingPos != -1 ? defendingPos : Dungeon.hero.pos;
				//always move towards the hero when wandering
				if (getCloser( target )) {
					spend( 1 / speed() );
					if (pos == defendingPos) {
						movingToDefendPos = false;
						//「前往一个地点」到达 → 恢复跟随
						if (tempMove) {
							tempMove = false;
							defendingPos = -1;
						}
					}
					return moveSprite( oldPos, pos );
				} else {
					//if it can't move closer to defending pos, then give up
					if (movingToDefendPos){
						movingToDefendPos = false;
						if (tempMove){
							//「前往一个地点」走不到（受阻）→ 放弃并恢复跟随
							tempMove = false;
							defendingPos = -1;
						} else {
							//驻守：走不到指定格 → 就地驻守
							defendingPos = pos;
						}
					}
					spend( TICK );
				}

			}
			return true;
		}

	}

	private class Hunting extends Mob.Hunting {

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (enemyInFOV && defendingPos != -1 && Dungeon.level.heroFOV[defendingPos] && !canAttack(enemy)){
				target = defendingPos;
				state = WANDERING;
				return true;
			}
			return super.act(enemyInFOV, justAlerted);
		}

	}

}

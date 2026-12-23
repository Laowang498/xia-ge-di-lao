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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM200Sprite;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class DM200 extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		ventCooldown = Math.max(0, ventCooldown - turns);
	}

	{
		spriteClass = DM200Sprite.class;

		HP = HT = 80;
		defenseSkill = 12;

		EXP = 9;
		maxLvl = 17;

		loot = Random.oneOf(Generator.Category.WEAPON, Generator.Category.ARMOR);
		lootChance = 0.2f; //initially, see lootChance()

		properties.add(Property.INORGANIC);
		properties.add(Property.LARGE);

		HUNTING = new Hunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 10, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 8);
	}

	@Override
	public float lootChance(){
		//each drop makes future drops 1/3 as likely
		// so loot chance looks like: 1/5, 1/15, 1/45, 1/135, etc.
		return super.lootChance() * (float)Math.pow(1/3f, Dungeon.LimitedDrops.DM200_EQUIP.count);
	}

	public Item createLoot() {
		Dungeon.LimitedDrops.DM200_EQUIP.count++;
		//uses probability tables for dwarf city
		if (loot == Generator.Category.WEAPON){
			return Generator.randomWeapon(4, true);
		} else {
			return Generator.randomArmor(4);
		}
	}

	public static final int CHESS_VENT_INITIAL_CD = 10;
	public static final int CHESS_VENT_CD = 30;
	private int ventCooldown = 0;

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			ventCooldown = CHESS_VENT_INITIAL_CD;
		}
	}

	public int chessVentCooldownRemaining() {
		return Math.max(0, ventCooldown);
	}

	private static final String VENT_COOLDOWN = "vent_cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(VENT_COOLDOWN, ventCooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		ventCooldown = bundle.getInt( VENT_COOLDOWN );
	}

	@Override
	protected boolean act() {
		//沉默（2026-12-01）：毒气喷吐是主动技能，沉默期间冷却停表
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			ventCooldown--;
		}
		return super.act();
	}

	public void onZapComplete(){
		zap();
		next();
	}

	private void zap( ){
		spend( TICK );
		ventCooldown = chessRepeatCooldown(CHESS_VENT_CD);

		//地牢之弈崩溃防护（2026-12-07）：喷吐动画回调期间目标可能已被清空，
		//enemy.pos 会空指针；无目标时只收招。
		if (enemy == null || !enemy.isAlive()) {
			return;
		}

		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		Ballistica trajectory = new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET);

		if (chessUnit != null) {
			int star = Math.max(1, Math.min(3, chessUnit.star));
			int magic = chessUnit.kit != null ? chessUnit.kit.stats(chessUnit, this, false).magicBonus() : 0;
			int dmg = chessGasDamage(star, magic);
			int dur = chessGasDuration(star);
			Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas> type =
					chessUnit.side == com.shatteredpixel.shatteredpixeldungeon.ChessUnit.SIDE_RED
							? RedDM200ToxicGas.class : BlueDM200ToxicGas.class;
			com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas gas =
					Blob.seed(trajectory.collisionPos, 0, type);
			if (gas != null) {
				for (int i : trajectory.subPath(0, trajectory.dist)) {
					gas.seedCell(i, dur, dmg, this);
				}
				gas.seedCell(trajectory.collisionPos, dur, dmg, this);
				GameScene.add(gas);
			}
			return;
		}

		for (int i : trajectory.subPath(0, trajectory.dist)){
			GameScene.add(Blob.seed(i, 20, ToxicGas.class));
		}
		GameScene.add(Blob.seed(trajectory.collisionPos, 100, ToxicGas.class));

	}

	public static int chessGasBaseDamage(int star) {
		return star >= 3 ? 4 : star == 2 ? 2 : 1;
	}

	public static int chessGasDamage(int star, int magic) {
		return chessGasBaseDamage(star) + Math.max(0, magic) / 5;
	}

	public static int chessGasDuration(int star) {
		return star >= 3 ? 7 : star == 2 ? 6 : 5;
	}

	public static class RedDM200ToxicGas extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas.RedChessCorrosiveGas {
		@Override
		public void use(com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter emitter) {
			emitter.pour(com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
					com.shatteredpixel.shatteredpixeldungeon.effects.Speck.TOXIC), 0.4f);
		}
		@Override
		public String tileDesc() {
			return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(ToxicGas.class, "desc");
		}
	}

	public static class BlueDM200ToxicGas extends com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas.BlueChessCorrosiveGas {
		@Override
		public void use(com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter emitter) {
			emitter.pour(com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
					com.shatteredpixel.shatteredpixeldungeon.effects.Speck.TOXIC), 0.4f);
		}
		@Override
		public String tileDesc() {
			return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(ToxicGas.class, "desc");
		}
	}

	protected boolean canVent(int target){
		//沉默（2026-12-01）：禁止主动喷吐，改为靠近/普攻
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
		if (ventCooldown > 0) return false;
		PathFinder.buildDistanceMap(target, BArray.not(Dungeon.level.solid, null), Dungeon.level.distance(pos, target)+1);
		//vent can go around blocking terrain, but not through it
		if (PathFinder.distance[pos] == Integer.MAX_VALUE){
			return false;
		}
		return true;
	}

	private class Hunting extends Mob.Hunting{

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (!enemyInFOV || canAttack(enemy)) {
				return super.act(enemyInFOV, justAlerted);
			} else {

				if (handleRecentAttackers()){
					return act( true, justAlerted );
				}

				enemySeen = true;
				target = enemy.pos;

				int oldPos = pos;

				if (distance(enemy) >= 1 && Random.Int(100/distance(enemy)) == 0 && canVent(target)){
					if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
						sprite.zap( enemy.pos );
						return false;
					} else {
						zap();
						return true;
					}

				} else if (getCloser( target )) {
					spend( 1 / speed() );
					return moveSprite( oldPos,  pos );

				} else if (canVent(target)) {
					if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
						sprite.zap( enemy.pos );
						return false;
					} else {
						zap();
						return true;
					}

				} else {
					//attempt to swap targets if the current one can't be reached or vented at
					return handleUnreachableTarget(enemyInFOV, justAlerted);
				}

			}
		}
	}

}

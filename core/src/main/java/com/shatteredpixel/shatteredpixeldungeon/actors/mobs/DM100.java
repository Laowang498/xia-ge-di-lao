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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM100Sprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DM100 extends Mob {

	private static final float TIME_TO_ZAP	= 1f;
	
	{
		spriteClass = DM100Sprite.class;
		
		HP = HT = 20;
		defenseSkill = 8;
		
		EXP = 6;
		maxLvl = 13;
		
		loot = Generator.Category.SCROLL;
		lootChance = 0.25f;
		
		properties.add(Property.ELECTRIC);
		properties.add(Property.INORGANIC);
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 8 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 11;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 4);
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack(enemy)) return true;
		//沉默（2026-12-01）：闪电弹属于主动施法，被沉默时不得远程施法；改为靠近或近战普攻
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
		return new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
	}
	
	//used so resistances can differentiate between melee and magical attacks
	public static class LightningBolt{}
	
	@Override
	protected boolean doAttack( Char enemy ) {

		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {
			
			return super.doAttack( enemy );
			
		} else {
			
			spendRangedAttack(TIME_TO_ZAP);

			Invisibility.dispel(this);
			if (hit( this, enemy, true )) {
				int dmg = chessArcDamageRoll();
				dmg = Math.round(dmg * AscensionChallenge.statModifier(this));
				dealChessSkillDamage( enemy, dmg, new LightningBolt() );

				//地牢之弈（2026-12-09 用户需求）：3 星电弧连锁——距主目标 1 格内的 1 个敌人受 35% 伤害
				if (chessUnit != null && chessUnit.star >= 3) {
					chainChessArc(enemy, Math.max(1, Math.round(dmg * 0.35f)));
				}

				if (enemy.sprite.visible) {
					enemy.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
					enemy.sprite.flash();
				}
				
				if (enemy == Dungeon.hero) {
					
					PixelScene.shake( 2, 0.3f );
					
					if (!enemy.isAlive()) {
						Badges.validateDeathFromEnemyMagic();
						Dungeon.fail( this );
						GLog.n( Messages.get(this, "zap_kill") );
					}
				}
			} else {
				enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
			}
			
			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				return true;
			}
		}
	}

	/** 地牢之弈（2026-12-09 用户需求）：电弧基础伤害按星级 3~6 / 4~8 / 5~10；非棋局单位保持 3~10。 */
	private int chessArcDamageRoll() {
		if (chessUnit == null) return Random.NormalIntRange(3, 10);
		switch (Math.max(1, chessUnit.star)) {
			case 3: return Random.NormalIntRange(5, 10);
			case 2: return Random.NormalIntRange(4, 8);
			default: return Random.NormalIntRange(3, 6);
		}
	}

	/** 3 星电弧连锁：对距主目标 1 格内的一个敌方棋子造成 35% 电弧伤害（不足取 1）。 */
	private void chainChessArc(Char primary, int damage) {
		ArrayList<Char> targets = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) {
			int cell = primary.pos + i;
			if (!Dungeon.level.insideMap(cell)) continue;
			Char ch = Actor.findChar(cell);
			if (ch == null || ch == this || ch == primary || !ch.isAlive()) continue;
			if (!(ch instanceof Mob) || ((Mob) ch).chessUnit == null) continue;
			if (!isChessOpponent(ch)) continue;
			targets.add(ch);
		}
		if (targets.isEmpty()) return;
		Char chained = targets.get(Random.Int(targets.size()));
		dealChessSkillDamage( chained, damage, new LightningBolt() );
		if (chained.sprite != null && chained.sprite.visible) {
			chained.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
			chained.sprite.flash();
		}
	}

}

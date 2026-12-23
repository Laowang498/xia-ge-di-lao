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
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EyeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Eye extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {
	
	{
		spriteClass = EyeSprite.class;
		
		HP = HT = 100;
		defenseSkill = 20;
		viewDistance = Light.DISTANCE;
		
		EXP = 13;
		maxLvl = 26;
		
		flying = true;

		HUNTING = new Hunting();
		
		loot = new Dewdrop();
		lootChance = 1f;

		properties.add(Property.DEMONIC);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(20, 30);
	}

	@Override
	public int attackSkill( Char target ) {
		return 30;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}
	
	private Ballistica beam;
	private int beamTarget = -1;
	private int beamCooldown;
	public boolean beamCharged;
	/** 本次射线是否已经放出（演出/结算中）：已放出的射线不再被沉默打断。 */
	private boolean beamFiring = false;

	@Override
	protected boolean canAttack( Char enemy ) {

		//沉默（2026-12-01）：死亡凝视属于主动技能；沉默期间取消蓄力，只保留近战普攻
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			cancelCharge();
			return super.canAttack(enemy);
		}

		if (beamCooldown == 0) {
			Ballistica aim = new Ballistica(pos, enemy.pos, Ballistica.STOP_SOLID);

			if (enemy.invisible == 0 && !isCharmedBy(enemy) && fieldOfView[enemy.pos]
					&& (super.canAttack(enemy) || aim.subPath(1, aim.dist).contains(enemy.pos))){
				beam = aim;
				beamTarget = enemy.pos;
				return true;
			} else {
				//if the beam is charged, it has to attack, will aim at previous location of target.
				return beamCharged;
			}
		} else {
			return super.canAttack(enemy);
		}
	}

	@Override
	protected boolean act() {
		//沉默（2026-12-01）：蓄力中的凝视立即作废；冷却停表
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			cancelCharge();
		}
		if (beamCharged && state != HUNTING){
			beamCharged = false;
			sprite.idle();
		}
		if (beam == null && beamTarget != -1) {
			beam = new Ballistica(pos, beamTarget, Ballistica.STOP_SOLID);
			sprite.turnTo(pos, beamTarget);
		}
		if (beamCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this))
			beamCooldown--;
		return super.act();
	}

	/** 取消尚未放出的蓄力（冷却值保留，不返还）。 */
	private void cancelCharge(){
		if (beamFiring) return;
		if (beamCharged && sprite != null) sprite.idle();
		beamCharged = false;
		beam = null;
		beamTarget = -1;
	}

	@Override
	public void interruptChargingSkill(){
		cancelCharge();
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		//沉默（2026-12-01）：被沉默时不得释放死亡凝视，改为近战普攻
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			cancelCharge();
			return super.doAttack(enemy);
		}

		beam = new Ballistica(pos, beamTarget, Ballistica.STOP_SOLID);
		if (beamCooldown > 0 || (!beamCharged && !beam.subPath(1, beam.dist).contains(enemy.pos))) {
			return super.doAttack(enemy);
		} else if (!beamCharged){
			((EyeSprite)sprite).charge( enemy.pos );
			spend( attackDelay()*2f );
			beamCharged = true;
			return true;
		} else {

			spend( attackDelay() );
			beamFiring = true;
			
			if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[beam.collisionPos] ) {
				sprite.zap( beam.collisionPos );
				return false;
			} else {
				sprite.idle();
				deathGaze();
				return true;
			}
		}

	}

	@Override
	public void damage(int dmg, Object src) {
		if (beamCharged) {
			if (chessUnit != null) {
				//地牢之弈：蓄力期间按星级获得 30% / 50% / 70% 伤害减免
				dmg = Math.round( dmg * (100 - chessChargeReductionPct( chessUnit.star )) / 100f );
			} else {
				dmg /= 4;
			}
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		flying = false;
		super.die(cause);
	}
	
	/** 地牢之弈：蓄力期间的伤害减免百分比（1/2/3 星）。 */
	public static int chessChargeReductionPct( int star ) {
		return star >= 3 ? 70 : star == 2 ? 50 : 30;
	}

	/** 地牢之弈：死亡凝视固定伤害区间（1/2/3 星）。 */
	public static int[] chessGazeBaseRange( int star ) {
		if (star >= 3) return new int[]{30, 50};
		if (star == 2) return new int[]{15, 30};
		return new int[]{10, 15};
	}

	/** 地牢之弈：死亡凝视附加的目标当前生命值百分比（1/2/3 星；对首领降低）。 */
	public static int chessGazeCurrentHpPct( int star, boolean boss ) {
		if (star >= 3) return boss ? 10 : 50;
		if (star == 2) return boss ? 5 : 15;
		return boss ? 3 : 5;
	}

	private int chessGazeDamage( Char target ) {
		int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
		boolean boss = (target instanceof Mob && ((Mob) target).chessBoss)
				|| Char.hasProp( target, Property.BOSS )
				|| Char.hasProp( target, Property.MINIBOSS );
		int[] base = chessGazeBaseRange( star );
		return Random.NormalIntRange( base[0], base[1] )
				+ Math.round( target.HP * chessGazeCurrentHpPct( star, boss ) / 100f );
	}

	//used so resistances can differentiate between melee and magical attacks
	public static class DeathGaze{}

	public void deathGaze(){
		beamFiring = false;
		if (!beamCharged || beamCooldown > 0 || beam == null)
			return;

		beamCharged = false;
		beamCooldown = chessCastCooldown(Random.IntRange(4, 6));

		boolean terrainAffected = false;

		Invisibility.dispel(this);
		for (int pos : beam.subPath(1, beam.dist)) {

			if (Dungeon.level.flamable[pos]) {

				Dungeon.level.destroy( pos );
				GameScene.updateMap( pos );
				terrainAffected = true;

			}

			Char ch = Actor.findChar( pos );
			if (ch == null) {
				continue;
			}

			if (hit( this, ch, true )) {
				int dmg;
				//词条模式：死亡凝视射线对玩家造成的魔法伤害 = (当前生命值 + 当前护盾值) 的 90%
				//仅对玩家生效；射线命中其他单位时仍用原公式
				if ( chessUnit != null ) {
					dmg = chessGazeDamage( ch );
				} else if ( Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && ch == Dungeon.hero ) {
					dmg = Math.round( (ch.HP + ch.shielding()) * 0.9f );
				} else {
					dmg = Random.NormalIntRange( 30, 50 );
				}
				dmg = Math.round(dmg * AscensionChallenge.statModifier(this));

				dealChessSkillDamage( ch, chessUnit != null ? dmg : chessSkillDamage(dmg), new DeathGaze() );

				if (Dungeon.level.heroFOV[pos]) {
					ch.sprite.flash();
					CellEmitter.center( pos ).burst( PurpleParticle.BURST, Random.IntRange( 1, 2 ) );
				}

				if (!ch.isAlive() && ch == Dungeon.hero) {
					Badges.validateDeathFromEnemyMagic();
					Dungeon.fail( this );
					GLog.n( Messages.get(this, "deathgaze_kill") );
				}
			} else {
				ch.sprite.showStatus( CharSprite.NEUTRAL,  ch.defenseVerb() );
			}
		}

		if (terrainAffected) {
			Dungeon.observe();
		}

		beam = null;
		beamTarget = -1;
	}

	//generates an average of 1 dew, 0.25 seeds, and 0.25 stones
	@Override
	public Item createLoot() {
		Item loot;
		switch(Random.Int(4)){
			case 0: case 1: default:
				loot = new Dewdrop();
				int ofs;
				do {
					ofs = PathFinder.NEIGHBOURS8[Random.Int(8)];
				} while (Dungeon.level.solid[pos + ofs] && !Dungeon.level.passable[pos + ofs]);
				if (Dungeon.level.heaps.get(pos+ofs) == null) {
					Dungeon.level.drop(new Dewdrop(), pos + ofs).sprite.drop(pos);
				} else {
					Dungeon.level.drop(new Dewdrop(), pos + ofs).sprite.drop(pos + ofs);
				}
				break;
			case 2:
				loot = Generator.randomUsingDefaults(Generator.Category.SEED);
				break;
			case 3:
				loot = Generator.randomUsingDefaults(Generator.Category.STONE);
				break;
		}
		return loot;
	}

	private static final String BEAM_TARGET     = "beamTarget";
	private static final String BEAM_COOLDOWN   = "beamCooldown";
	private static final String BEAM_CHARGED    = "beamCharged";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( BEAM_TARGET, beamTarget);
		bundle.put( BEAM_COOLDOWN, beamCooldown );
		bundle.put( BEAM_CHARGED, beamCharged );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(BEAM_TARGET))
			beamTarget = bundle.getInt(BEAM_TARGET);
		beamCooldown = bundle.getInt(BEAM_COOLDOWN);
		beamCharged = bundle.getBoolean(BEAM_CHARGED);
	}

	{
		resistances.add( WandOfDisintegration.class );
		resistances.add( DeathGaze.class );
		resistances.add( DisintegrationTrap.class );
	}

	private class Hunting extends Mob.Hunting{
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			//even if enemy isn't seen, attack them if the beam is charged
			if (beamCharged && enemy != null && canAttack(enemy)) {
				enemySeen = enemyInFOV;
				return doAttack(enemy);
			}
			return super.act(enemyInFOV, justAlerted);
		}
	}
}

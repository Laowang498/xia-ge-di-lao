/*
 * 虾哥地牢 —— 机关师主动技「移动堡垒」的堡垒单位（2026-11-23）。
 *
 * 口径：部署后持续 15 回合，跟随英雄移动，嘲讽周围敌人。
 * 跟随方式为「离英雄超过 1 格时跳到英雄相邻空格」，不做逐格寻路（ponytail: 足够用，需要动画再改）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TowerSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class MobileFortressAlly extends NPC {

	public static final int DURATION = 15;
	/** 嘲讽半径。 */
	public static final int TAUNT_RANGE = 3;

	private int turns = DURATION;

	{
		spriteClass = TowerSprite.class;

		alignment = Alignment.ALLY;
		properties.add( Property.IMMOVABLE );
		properties.add( Property.INORGANIC );

		state = PASSIVE;
		viewDistance = 4;
	}

	public void initialize(){
		int hp = 60 + Math.max( 0, Dungeon.depth ) * 4;
		//T4-1 加固底盘：生命 +50%
		if (fortTalent( Talent.EN_FORT_HP ) >= 1){
			hp = Math.round( hp * 1.5f );
		}
		HT = HP = hp;
		turns = DURATION;
	}

	private static int fortTalent( Talent talent ){
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent( talent );
	}

	/** T4-2 嘲讽扩大：+1 格。 */
	private static int tauntRange(){
		return TAUNT_RANGE + (fortTalent( Talent.EN_FORT_TAUNT ) >= 2 ? 1 : 0);
	}

	/** T4-2 装甲板：受到伤害减少 30%。 */
	@Override
	public void damage( int dmg, Object src ){
		if (dmg > 0 && fortTalent( Talent.EN_FORT_TAUNT ) >= 2){
			dmg = Math.max( 1, Math.round( dmg * 0.7f ) );
		}
		super.damage( dmg, src );
	}

	@Override
	public String name(){
		return "移动堡垒";
	}

	@Override
	protected boolean act(){
		if (turns <= 0 || !isAlive()){
			die( null );
			return true;
		}
		turns--;

		followHero();
		tauntEnemies();
		counterAttack();
		spend( TICK );
		return true;
	}

	/** 离英雄超过 1 格时，跳到英雄相邻空格。 */
	private void followHero(){
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null){
			return;
		}
		if (Dungeon.level.adjacent( pos, hero.pos )){
			return;
		}
		for (int n : PathFinder.NEIGHBOURS8){
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
					&& !Dungeon.level.pit[cell] && Actor.findChar( cell ) == null){
				move( cell );
				return;
			}
		}
	}

	/** 邻近敌人把仇恨转到堡垒上。 */
	private void tauntEnemies(){
		if (Dungeon.level == null){
			return;
		}
		for (Char c : Actor.chars()){
			if (!(c instanceof Mob)){
				continue;
			}
			Mob mob = (Mob) c;
			if (mob.alignment != Alignment.ENEMY || !mob.isAlive()){
				continue;
			}
			if (mob.fieldOfView == null || !mob.fieldOfView[pos]){
				continue;
			}
			if (Dungeon.level.distance( pos, mob.pos ) <= tauntRange()){
				mob.aggro( this );
			}
		}
	}

	/** T4-3 堡垒反击：每回合对 3 格内敌人造成层数×3 的物理伤害。 */
	private void counterAttack(){
		if (fortTalent( Talent.EN_FORT_COUNTER ) < 3 || Dungeon.level == null){
			return;
		}
		int dmg = Math.max( 1, Dungeon.depth * 3 );
		for (Char c : Actor.chars()){
			if (!(c instanceof Mob) || !c.isAlive() || c.alignment != Alignment.ENEMY){
				continue;
			}
			if (Dungeon.level.distance( pos, c.pos ) <= 3){
				c.damage( dmg, this );
			}
		}
	}

	@Override
	public void die( Object cause ){
		super.die( cause );
		GLog.i( "移动堡垒散架了" );
	}

	private static final String TURNS = "eng_fortress_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}

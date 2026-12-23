/*
 * 家园卷轴：完美克隆的存储状态。
 *
 * 完美克隆持续时间结束后会把剩余生命存入此 buff；附近出现敌人时再次召唤。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class PerfectCloneGuard extends Buff {

	private int hp = 1;
	private int maxHp = 1;

	{
		type = buffType.POSITIVE;
	}

	public static void store( Hero hero, int hp ){
		if (hero == null) return;
		PerfectCloneGuard b = Buff.affect( hero, PerfectCloneGuard.class );
		b.hp = Math.max( 1, hp );
		b.maxHp = Math.max( b.maxHp, hero.HT );
		BuffIndicator.refreshHero();
	}

	public int hp(){
		return hp;
	}

	@Override
	public boolean act(){
		Hero hero = target instanceof Hero ? (Hero)target : null;
		if (hero == null || !hero.isAlive()){
			detach();
			return true;
		}

		//已经存在完美克隆时不再重复召唤
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m instanceof PerfectClone && m.isAlive()){
				detach();
				return true;
			}
		}

		Mob closest = null;
		int visible = hero.visibleEnemies();
		for (int i = 0; i < visible; i++){
			Mob mob = hero.visibleEnemy( i );
			if (mob == null || !mob.isAlive()) continue;
			if (mob.state == mob.PASSIVE || mob.state == mob.WANDERING || mob.state == mob.SLEEPING) continue;
			if (Dungeon.level.distance( hero.pos, mob.pos ) >= 5) continue;
			if (closest == null || Dungeon.level.distance( hero.pos, mob.pos )
					< Dungeon.level.distance( hero.pos, closest.pos )){
				closest = mob;
			}
		}

		if (closest != null){
			int best = -1;
			for (int i : PathFinder.NEIGHBOURS8){
				int cell = hero.pos + i;
				if (!Dungeon.level.insideMap( cell )) continue;
				if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null){
					if (best == -1 || Dungeon.level.distance( cell, closest.pos )
							< Dungeon.level.distance( best, closest.pos )){
						best = cell;
					}
				}
			}
			if (best >= 0){
				PerfectClone clone = new PerfectClone();
				clone.duplicate( hero );
				clone.HP = Math.min( clone.HT, Math.max( 1, hp ) );
				clone.state = clone.HUNTING;
				GameScene.add( clone );
				ScrollOfTeleportation.appear( clone, best );
				detach();
				return true;
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1.6f, 1.2f, 2f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( hp );
	}

	@Override
	public String desc(){
		return "完美克隆的形态被储存在你的影子里，附近出现敌人时会再次现身。\n储存生命：" + hp;
	}

	private static final String HP = "hp";
	private static final String MAX_HP = "max_hp";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( HP, hp );
		bundle.put( MAX_HP, maxHp );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		hp = bundle.getInt( HP );
		maxHp = bundle.getInt( MAX_HP );
	}
}

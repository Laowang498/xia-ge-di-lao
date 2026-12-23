/*
 * 家园药水：沼泽合剂的延迟召唤（3 回合后召唤沼泽巨兽）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SwampBeast;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class SwampBeastSpawnBuff extends Buff {

	public static final int DELAY = 3;

	private int center = -1;
	private int turns = DELAY;

	private transient Level level;

	{
		type = buffType.NEUTRAL;
		announced = true;
	}

	public static void apply( Hero caster, int center ){
		if (caster == null || Dungeon.level == null || !Dungeon.level.insideMap( center )) return;
		SwampBeastSpawnBuff old = caster.buff( SwampBeastSpawnBuff.class );
		if (old != null) old.detach();

		SwampBeastSpawnBuff b = Buff.affect( caster, SwampBeastSpawnBuff.class );
		b.center = center;
		b.turns = DELAY;
		b.level = Dungeon.level;
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act(){
		if (Dungeon.level == null){
			detach();
			return true;
		}
		//读档时 Dungeon.level 在英雄恢复前被置空，此处首次 tick 采纳当前关卡，避免效果被误判为换层
		if (level == null){
			level = Dungeon.level;
		}
		if (Dungeon.level != level){
			detach();
			return true;
		}
		turns--;
		if (turns <= 0){
			spawn();
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	private void spawn(){
		//全场唯一：新召唤顶掉旧的
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m instanceof SwampBeast){
				m.die( null );
			}
		}

		int spawnCell = -1;
		if (Dungeon.level.passable[center] && Actor.findChar( center ) == null){
			spawnCell = center;
		} else {
			for (int i : PathFinder.NEIGHBOURS8){
				int cell = center + i;
				if (!Dungeon.level.insideMap( cell )) continue;
				if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null){
					spawnCell = cell;
					break;
				}
			}
		}
		if (spawnCell < 0) return;

		SwampBeast beast = new SwampBeast();
		beast.swampCenter = center;
		beast.state = beast.HUNTING;
		GameScene.add( beast );
		ScrollOfTeleportation.appear( beast, spawnCell );
	}

	@Override
	public int icon(){
		return BuffIndicator.POISON;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.7f, 1.2f, 0.5f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, turns ) );
	}

	private static final String CENTER = "center";
	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CENTER, center );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		center = bundle.getInt( CENTER );
		turns = bundle.getInt( TURNS );
		//level 为 transient：读档时 Dungeon.level 尚为 null，交给 act() 首次 tick 绑定
	}
}

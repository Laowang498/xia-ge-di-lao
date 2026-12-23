/*
 * 家园卷轴：完美克隆卷轴（替换虹卫秘卷）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PerfectCloneGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ScrollOfPerfectClone extends HomeScroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_PRISIMG;
	}

	@Override
	public void doRead(){
		if (curUser.heroClass == HeroClass.JIANXIAN){
			GLog.i( "剑仙的道体不容克隆。" );
			return;
		}

		detach( curUser.belongings.backpack );

		PerfectClone existing = findClone();
		if (existing != null){
			existing.HP = existing.HT;
			PerfectCloneGuard guard = curUser.buff( PerfectCloneGuard.class );
			if (guard != null) guard.detach();
			GLog.i( "完美克隆恢复了全部生命。" );
		} else {
			int stored = 0;
			PerfectCloneGuard guard = curUser.buff( PerfectCloneGuard.class );
			if (guard != null){
				stored = guard.hp();
				guard.detach();
			}
			if (spawnClone( curUser, stored )){
				GLog.i( "卷轴生成了一个完美的克隆体。" );
			} else {
				GLog.i( "没有空间生成克隆体。" );
			}
		}

		identify();
		Sample.INSTANCE.play( Assets.Sounds.READ );
		readAnimation();
	}

	private static PerfectClone findClone(){
		if (Dungeon.level == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m
				: Dungeon.level.mobs.toArray( new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0] )){
			if (m instanceof PerfectClone && m.isAlive()) return (PerfectClone)m;
		}
		return null;
	}

	public static boolean spawnClone( Hero hero, int storedHp ){
		ArrayList<Integer> points = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS9){
			int p = hero.pos + i;
			if (!Dungeon.level.insideMap( p )) continue;
			if (Actor.findChar( p ) == null && Dungeon.level.passable[p]){
				points.add( p );
			}
		}
		if (points.isEmpty()) return false;

		int cell = Random.element( points );
		PerfectClone clone = new PerfectClone();
		clone.duplicate( hero );
		if (storedHp > 0){
			clone.HP = Math.min( clone.HT, storedHp );
		}
		GameScene.add( clone );
		ScrollOfTeleportation.appear( clone, cell );
		return true;
	}

	@Override
	public Class<? extends Scroll> baseClass(){
		return ScrollOfPrismaticImage.class;
	}

	@Override
	public int configIcon(){
		return icon;
	}

	@Override
	public int value(){
		return isKnown() ? 40 * quantity : super.value();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ ScrollOfPrismaticImage.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = ScrollOfPerfectClone.class;
			outQuantity = 1;
		}
	}
}

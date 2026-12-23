/*
 * 家园卷轴：次级克隆卷轴（替换镜像卷轴）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.LesserClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ScrollOfLesserClone extends HomeScroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_MIRRORIMG;
	}

	@Override
	public void doRead(){
		if (curUser.heroClass == HeroClass.JIANXIAN){
			GLog.i( "剑仙的道体不容克隆。" );
			return;
		}
		if (findClone() != null){
			GLog.i( "你已经有一个克隆体了。" );
			return;
		}

		detach( curUser.belongings.backpack );
		if (spawnClone( curUser )){
			GLog.i( "卷轴生成了一个较弱的克隆体。" );
		} else {
			GLog.i( "没有空间生成克隆体。" );
		}
		identify();
		Sample.INSTANCE.play( Assets.Sounds.READ );
		readAnimation();
	}

	private static LesserClone findClone(){
		if (Dungeon.level == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m
				: Dungeon.level.mobs.toArray( new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob[0] )){
			if (m instanceof LesserClone && m.isAlive()) return (LesserClone)m;
		}
		return null;
	}

	public static boolean spawnClone( Hero hero ){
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
		LesserClone clone = new LesserClone();
		clone.duplicate( hero );
		GameScene.add( clone );
		ScrollOfTeleportation.appear( clone, cell );
		return true;
	}

	@Override
	public Class<? extends Scroll> baseClass(){
		return ScrollOfMirrorImage.class;
	}

	@Override
	public int configIcon(){
		return icon;
	}

	@Override
	public int value(){
		return isKnown() ? 30 * quantity : super.value();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ ScrollOfMirrorImage.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = ScrollOfLesserClone.class;
			outQuantity = 1;
		}
	}
}

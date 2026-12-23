/*
 * 冰爆药水（2026-11-23，家园第四期）：替换冰霜药水。
 *
 * 口径（用户确认）：
 *  - 破裂时对半径 1 的敌人施加 5 回合冻伤（Chill），并产生 1 回合冰霜场（视觉覆盖层）；
 *  - 范围内水面变为冰面（冰原地区的水），并在水面上生成冰块（空内容，不携带物品）；
 *  - 饮用（暴露在空气中）只冻结周围，不冻伤自己。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IceBlastField;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class IceBlastPotion extends HomePotion {

	/** 冻伤回合数（Q9：「5 层冻伤」= 5 回合 Chill） */
	private static final float CHILL_TURNS = 5f;

	{
		stackable = true;
	}

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfFrost.class;
	}

	@Override
	public void shatter( int cell ){
		blast( cell, null );
	}

	@Override
	public void apply( Hero hero ){
		identify();
		//饮用：冻结周围，自身免疫冻伤
		blast( hero.pos, hero );
	}

	private void blast( int cell, Char excluded ){
		if (Dungeon.level.heroFOV[cell]){
			if (!isKnown()) identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS, 1f, 1.2f );
			Splash.at( cell, 0xbfefff, 140 );
		}

		ArrayList<Integer> area = new ArrayList<>();
		PathFinder.buildDistanceMap( cell, BArray.not( Dungeon.level.solid, null ), 2 );
		final float chillTurns = CHILL_TURNS * HomePotionEffects.potionMultiplier();
		for (int i = 0; i < PathFinder.distance.length; i++){
			if (PathFinder.distance[i] >= 2) continue;

			//冻伤：半径 1 的敌人
			Char ch = Actor.findChar( i );
			if (ch != null && ch != excluded && ch.isAlive()
					&& ch.alignment == Char.Alignment.ENEMY){
				Buff.prolong( ch, Chill.class, chillTurns );
			}

			//水面 → 冰面 + 冰块（空内容）
			if (Dungeon.level.map[i] == Terrain.WATER && Dungeon.level.water[i]){
				area.add( i );
			}
		}

		//1 回合冰霜场（冰水视觉覆盖层）
		if (!area.isEmpty() && curUser != null){
			IceBlastField.show( curUser, area );
		}

		//在水面上生成冰块；该格有单位则跳过（避免叠格）
		for (int c : area){
			if (Actor.findChar( c ) != null){
				continue;
			}
			IceBlock block = new IceBlock();
			block.pos = c;
			block.state = block.PASSIVE;
			block.setEmptyContent();
			GameScene.add( block );
		}
	}

	/** 配方（Q8）：冰霜药水 ×1 + 1 能量 → 冰爆药水 ×1。 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfFrost.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = IceBlastPotion.class;
			outQuantity = 1;
		}
	}
}

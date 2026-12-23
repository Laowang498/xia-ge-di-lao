/*
 * 适应性魔药（家园配置）：替换奥术护盾合剂。
 *
 * 饮用：获得适应效果，短时间内降低同类型伤害。
 * 投掷：为半径 1 内友方施加适应效果。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdaptiveResistance;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class AdaptiveBrew extends HomeBrew {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfShielding.class;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_DRINK );
		return actions;
	}

	@Override
	public String defaultAction(){
		return AC_CHOOSE;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		final float mult = HomePotionEffects.potionMultiplier();
		AdaptiveResistance.apply( hero,
				Math.round( AdaptiveResistance.INITIAL_TURNS * mult ),
				Math.round( AdaptiveResistance.MAX_TURNS * mult ) );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
		final float mult = HomePotionEffects.potionMultiplier();
		HomePotionEffects.forEachAlly( cell, 1, ch ->
				AdaptiveResistance.apply( ch,
						Math.round( AdaptiveResistance.INITIAL_TURNS * mult ),
						Math.round( AdaptiveResistance.MAX_TURNS * mult ) ) );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfShielding.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = AdaptiveBrew.class;
			outQuantity = 1;
		}
	}
}

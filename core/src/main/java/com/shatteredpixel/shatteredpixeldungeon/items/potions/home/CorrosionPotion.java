/*
 * 腐蚀药水（家园配置）：替换毒气药剂。
 *
 * 饮用或投掷：施加腐蚀暴露，削弱目标的防御与护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CorrosiveExposure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.watabou.noosa.audio.Sample;

public class CorrosionPotion extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfToxicGas.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		CorrosiveExposure.apply( hero, HomePotionEffects.potionMultiplier() );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS );
		}
		final float mult = HomePotionEffects.potionMultiplier();
		HomePotionEffects.forEachEnemySquare( cell, 2, ch -> CorrosiveExposure.apply( ch, mult ) );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfToxicGas.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = CorrosionPotion.class;
			outQuantity = 1;
		}
	}
}

/*
 * 沼泽药水（家园配置）：替换毒气药剂。
 *
 * 饮用或投掷：在目标格展开沼泽场，持续拖慢敌人并周期性生成毒雾。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.watabou.noosa.audio.Sample;

public class SwampPotion extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfToxicGas.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		SwampFieldBuff.apply( hero, hero.pos, 2, 3, HomePotionEffects.potionMultiplier() );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS );
		}
		SwampFieldBuff.apply( curUser != null ? curUser : Dungeon.hero, cell, 2, 3,
				HomePotionEffects.potionMultiplier() );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfToxicGas.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = SwampPotion.class;
			outQuantity = 1;
		}
	}
}

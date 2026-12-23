/*
 * 麻醉药剂（家园配置）：替换麻痹药剂。
 *
 * 饮用：获得 3 回合困倦，困倦自然结束后进入麻醉。
 * 投掷：生成有限寿命的麻醉气体，使吸入者先困倦再麻醉。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.AnestheticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnestheticDrowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;

public class AnestheticPotion extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfParalyticGas.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		final float mult = HomePotionEffects.potionMultiplier();
		AnestheticDrowsy.apply( hero,
				AnestheticDrowsy.DURATION * mult,
				AnestheticDrowsy.ANESTHESIA_DURATION * mult );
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
		Blob gas = Blob.seed( cell, Math.round( 900 * mult ), AnestheticGas.class );
		gas.markPotionSourced();
		((AnestheticGas) gas).setDurationMult( mult );
		GameScene.add( gas );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfParalyticGas.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = AnestheticPotion.class;
			outQuantity = 1;
		}
	}
}

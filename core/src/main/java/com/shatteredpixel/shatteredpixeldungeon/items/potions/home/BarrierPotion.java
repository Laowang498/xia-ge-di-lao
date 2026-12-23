/*
 * 屏障合剂（家园配置）：替换大地护甲合剂。
 *
 * 饮用：获得限时护盾，并在自身位置展开屏障场。
 * 投掷：为落点友方施加护盾，并在落点展开屏障场。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarrierFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarrierPotionShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.watabou.noosa.audio.Sample;

public class BarrierPotion extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfEarthenArmor.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		final float mult = HomePotionEffects.potionMultiplier();
		BarrierPotionShield.apply( hero, Math.round( hero.HT * 0.5f * mult ) );
		BarrierFieldBuff.apply( hero, hero.pos );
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
				BarrierPotionShield.apply( ch, Math.round( ch.HT * 0.5f * mult ) ) );
		BarrierFieldBuff.apply( curUser != null ? curUser : Dungeon.hero, cell );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfEarthenArmor.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = BarrierPotion.class;
			outQuantity = 1;
		}
	}
}

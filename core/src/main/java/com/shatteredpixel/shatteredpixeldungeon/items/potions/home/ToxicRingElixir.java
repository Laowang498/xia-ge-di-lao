/*
 * 毒圈秘药（家园配置）：替换淤泥魔药。
 *
 * 饮用：获得毒素附魔。
 * 投掷：在落点外圈形成毒圈，圈内敌人持续腐蚀/中毒。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicRingBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew;
import com.watabou.noosa.audio.Sample;

public class ToxicRingElixir extends HomeElixir {

	@Override
	protected Class<? extends Potion> homeBase(){
		return CausticBrew.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		ToxicRingBuff.apply( hero, HomePotionEffects.potionMultiplier() );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS );
		}
		ToxicRingBuff.apply( curUser != null ? curUser : Dungeon.hero,
				HomePotionEffects.potionMultiplier() );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ CausticBrew.class };
			inQuantity = new int[]{ 1 };
			cost = 10;
			output = ToxicRingElixir.class;
			outQuantity = 1;
		}
	}
}

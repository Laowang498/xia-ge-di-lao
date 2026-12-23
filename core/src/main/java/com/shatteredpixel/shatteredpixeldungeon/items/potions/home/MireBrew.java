/*
 * 瓮泥深谭（家园配置）：替换淤泥魔药。
 *
 * 投掷：落点附近敌人受到腐蚀淤泥，并在范围内形成沼泽场。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew;
import com.watabou.noosa.audio.Sample;

public class MireBrew extends HomeBrew {

	private static final float CORROSION_DURATION = 10f;
	private static final int CORROSION_DAMAGE = 2;

	@Override
	protected Class<? extends Potion> homeBase(){
		return CausticBrew.class;
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
		final float mult = HomePotionEffects.potionMultiplier();
		HomePotionEffects.forEachEnemy( cell, 1, ch ->
				Buff.affect( ch, Corrosion.class ).set( CORROSION_DURATION * mult, CORROSION_DAMAGE ) );
		SwampFieldBuff.apply( curUser != null ? curUser : Dungeon.hero, cell, 0, 2, mult );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ CausticBrew.class };
			inQuantity = new int[]{ 1 };
			cost = 15;
			output = MireBrew.class;
			outQuantity = 1;
		}
	}
}

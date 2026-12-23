/*
 * 地狱秘药（家园配置）：替换炼狱魔药。
 *
 * 饮用：清除燃烧，获得火焰附魔。
 * 投掷：生成炼狱火。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LavaFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class InfernalElixir extends HomeElixir {

	@Override
	protected Class<? extends Potion> homeBase(){
		return InfernalBrew.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		//饮用：清除燃烧并获得火焰附魔；范围炼狱火只由投掷（shatter）产生，避免对自身与友军自伤
		Buff.detach( hero, Burning.class );
		Buff.affect( hero, FireImbue.class ).set( FireImbue.DURATION * HomePotionEffects.potionMultiplier() );
		Sample.INSTANCE.play( Assets.Sounds.BURNING );
		if (hero.sprite != null){
			hero.sprite.emitter().burst( FlameParticle.FACTORY, 10 );
		}
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			Sample.INSTANCE.play( Assets.Sounds.GAS );
		}
		detonate( cell );
	}

	private void detonate( int cell ){
		int depth = Dungeon.depth;
		int min = 3 + depth;
		int max = 12 + depth;
		HomePotionEffects.HomeFireSource fire = new HomePotionEffects.HomeFireSource();
		HomePotionEffects.forEachAll( cell, 1, ch ->
				ch.damage( Random.NormalIntRange( min, max ), fire ) );
		LavaFieldBuff.apply( curUser != null ? curUser : Dungeon.hero, cell );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ InfernalBrew.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = InfernalElixir.class;
			outQuantity = 1;
		}
	}
}

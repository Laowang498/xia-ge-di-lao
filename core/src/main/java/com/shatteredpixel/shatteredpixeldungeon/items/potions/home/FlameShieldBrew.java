/*
 * 火焰护盾合剂（家园配置）：替换火龙吐息合剂。
 *
 * 饮用：自身获得 10 回合火焰护盾；
 * 投掷：落点友方获得火焰护盾。
 * 配方：火焰药水 + 8 炼金能量（2026-11-20 用户确认）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlameShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.watabou.noosa.audio.Sample;

public class FlameShieldBrew extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfDragonsBreath.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		FlameShieldBuff.apply( hero,
				Math.round( FlameShieldBuff.DURATION * HomePotionEffects.potionMultiplier() ) );
	}

	@Override
	public void shatter( int cell ){
		splash( cell );
		if (Dungeon.level.heroFOV[cell]){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
		final int turns = Math.round( FlameShieldBuff.DURATION * HomePotionEffects.potionMultiplier() );
		HomePotionEffects.forEachAlly( cell, 1, ch -> FlameShieldBuff.apply( ch, turns ) );
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfLiquidFlame.class };
			inQuantity = new int[]{ 1 };
			cost = 8;
			output = FlameShieldBrew.class;
			outQuantity = 1;
		}
	}
}

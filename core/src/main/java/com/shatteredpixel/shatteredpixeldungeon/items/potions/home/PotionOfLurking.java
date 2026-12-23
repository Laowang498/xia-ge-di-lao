/*
 * 潜伏药水（家园配置）：替换隐身药水。
 *
 * 饮用后获得双倍时长的隐身（基础 40 回合），但主动移动会立刻显形；
 * 若在隐身期间以近战攻击解除隐身，该次近战攻击必定暴击。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LurkingInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class PotionOfLurking extends HomePotion {

	@Override
	protected Class<? extends Potion> homeBase(){
		return PotionOfInvisibility.class;
	}

	@Override
	public void apply( Hero hero ){
		identify();
		float duration = LurkingInvisibility.BASE_DURATION * HomePotionEffects.potionMultiplier();
		LurkingInvisibility inv = Buff.affect( hero, LurkingInvisibility.class, duration );
		inv.setMaxLeft( duration );
		GLog.i( Messages.get( this, "invisible" ) );
		Sample.INSTANCE.play( Assets.Sounds.MELD );
	}

	@Override
	public int value(){
		return isKnown() ? 50 * quantity : super.value();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ PotionOfInvisibility.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = PotionOfLurking.class;
			outQuantity = 1;
		}
	}
}

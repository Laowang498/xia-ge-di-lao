/*
 * 家园卷轴：激励卷轴（替换充能卷轴）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IncentiveScrollBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class ScrollOfIncentive extends HomeScroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_RECHARGE;
	}

	@Override
	public void doRead(){
		detach( curUser.belongings.backpack );
		IncentiveScrollBuff.apply( curUser );
		identify();
		Sample.INSTANCE.play( Assets.Sounds.READ );
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
		GLog.i( "卷轴上的符文开始记录你的战果。" );
		readAnimation();
	}

	@Override
	public Class<? extends Scroll> baseClass(){
		return ScrollOfRecharging.class;
	}

	@Override
	public int configIcon(){
		return icon;
	}

	@Override
	public int value(){
		return isKnown() ? 30 * quantity : super.value();
	}

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			strictInputs = true;
			inputs = new Class[]{ ScrollOfRecharging.class };
			inQuantity = new int[]{ 1 };
			cost = 1;
			output = ScrollOfIncentive.class;
			outQuantity = 1;
		}
	}
}

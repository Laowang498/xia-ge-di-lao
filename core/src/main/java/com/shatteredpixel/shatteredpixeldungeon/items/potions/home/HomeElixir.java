/*
 * 家园药水配置：新秘药公共基类。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

public abstract class HomeElixir extends HomePotion {

	@Override
	public abstract void apply( Hero hero );
}

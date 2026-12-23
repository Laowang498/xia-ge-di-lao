/*
 * 家园药水配置：投掷型新魔药公共基类。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import java.util.ArrayList;

public abstract class HomeBrew extends HomePotion {

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		actions.remove( AC_DRINK );
		return actions;
	}

	@Override
	public String defaultAction(){
		return AC_THROW;
	}

	@Override
	public void doThrow( Hero hero ){
		GameScene.selectCell( thrower );
	}

	@Override
	public abstract void shatter( int cell );
}

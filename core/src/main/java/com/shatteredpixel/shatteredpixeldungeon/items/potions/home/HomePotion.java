/*
 * 家园药水配置：新药水公共基类。
 *
 * 目标：
 *  - 物品栏/快捷栏/图鉴显示新药水专属图标（第四期需求，替代早期“显示原版图标”方案）；
 *  - 炼金台按原版药水计数（见 HomePotionCompat）；
 *  - 随机替换品的鉴定与对应原版隔离；已鉴定后再显示专属图标。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.HomeItemIdentity;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.watabou.utils.Bundle;
import java.util.ArrayList;

public abstract class HomePotion extends Potion implements HomePotionVariant {

	{
		stackable = true;
	}

	/** 对应原版药水类 */
	protected abstract Class<? extends Potion> homeBase();

	@Override
	public final Class<? extends Potion> baseClass(){
		return homeBase();
	}

	@Override
	public int configIcon(){
		return HomePotionIcons.display( getClass() );
	}

	// Only random generation marks a replacement. Recipe previews and fixed items
	// are created directly and must not grant or inherit a random drop's status.
	protected boolean homeDrop;

	@Override
	protected ItemStatusHandler<Potion> identityHandler(){
		return homeHandler;
	}

	@Override
	public Item random(){
		homeDrop = HomeItemIdentity.configured(this);
		refreshAppearance();
		return this;
	}

	@Override
	public void reset(){
		super.reset();
		image = configIcon();
		refreshAppearance();
	}

	@Override
	public void refreshAppearance(){
		if (homeDrop && !anonymous && homeHandler != null && homeHandler.contains(this)){
			image = homeHandler.image(this);
			color = homeHandler.label(this);
		}
	}

	@Override
	public int image(){
		return homeDrop && !anonymous && isKnown() ? configIcon() : super.image();
	}

	@Override
	public boolean isKnown(){
		return !homeDrop || super.isKnown();
	}

	@Override
	public boolean isSimilar( Item other ){
		return super.isSimilar(other) && isKnown() == other.isIdentified();
	}

	@Override
	public Item virtual(){
		HomePotion copy = (HomePotion)super.virtual();
		if (copy != null){
			copy.homeDrop = homeDrop;
			copy.refreshAppearance();
		}
		return copy;
	}

	@Override
	public void storeInBundle( Bundle state ){
		super.storeInBundle(state);
		state.put(HomeItemIdentity.DROP, homeDrop);
	}

	@Override
	public void restoreFromBundle( Bundle state ){
		super.restoreFromBundle(state);
		homeDrop = homeHandler != null ? homeHandler.restoreDrop(this, state)
				: state.getBoolean(HomeItemIdentity.DROP);
		refreshAppearance();
	}

	public ArrayList<Class<? extends Item>> identityGuesses(){
		return homeHandler.guesses(this);
	}

	@Override
	public int value(){
		try {
			Potion base = homeBase().newInstance();
			return Math.round( base.value() * 1.25f ) * quantity;
		} catch (Exception e){
			return 40 * quantity;
		}
	}

	@Override
	public int energyVal(){
		try {
			return homeBase().newInstance().energyVal() * quantity;
		} catch (Exception e){
			return 6 * quantity;
		}
	}
}

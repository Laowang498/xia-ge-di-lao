package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeScrollConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.HomeItemIdentity;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.watabou.utils.Bundle;
import java.util.ArrayList;

/** Home replacements use independent runes; they never enter the original 12-scroll table. */
public abstract class HomeScroll extends Scroll implements HomeScrollVariant {

	// Only random generation marks a replacement. Recipe previews and fixed items
	// are created directly and must not grant or inherit a random drop's status.
	protected boolean homeDrop;

	@Override
	protected ItemStatusHandler<Scroll> identityHandler(){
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
		refreshAppearance();
	}

	@Override
	public void refreshAppearance(){
		if (homeDrop && !anonymous && homeHandler != null && homeHandler.contains(this)){
			image = homeHandler.image(this);
			rune = homeHandler.label(this);
		}
	}

	@Override
	public int image(){
		return homeDrop && !anonymous && isKnown() ? HomeScrollConfig.icon(getClass()) : super.image();
	}

	@Override
	public boolean isSimilar( Item other ){
		return super.isSimilar(other) && isKnown() == other.isIdentified();
	}

	@Override
	public Item virtual(){
		HomeScroll copy = (HomeScroll)super.virtual();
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
}
/*
 * 家园沼泽场专用毒雾。
 *
 * 与原版 ToxicGas 分开存储，拥有明确的有限寿命，沼泽场结束时可以安全清理。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.watabou.utils.Bundle;

public class SwampToxicGas extends ToxicGas {

	public static final int DURATION = 6;

	private int life = 0;

	public void refreshLife(){
		life = DURATION;
	}

	@Override
	public boolean act(){
		if (volume > 0 && life > 0){
			life--;
			if (life <= 0){
				fullyClear();
				return true;
			}
		}
		return super.act();
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "life", life );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		life = bundle.contains( "life" ) ? bundle.getInt( "life" ) : (volume > 0 ? DURATION : 0);
		if (volume > 0 && life <= 0) life = DURATION;
	}
}

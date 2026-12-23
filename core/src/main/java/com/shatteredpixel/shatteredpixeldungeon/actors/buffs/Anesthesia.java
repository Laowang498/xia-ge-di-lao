/*
 * 家园药水：麻醉（Anesthesia）。
 *
 * 与麻痹同属强控：受伤不会提前结束；BOSS 时长在施加时减半。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class Anesthesia extends Paralysis {

	public static Anesthesia apply( Char target, float duration ){
		return Buff.affect( target, Anesthesia.class, duration );
	}

	@Override
	public void processDamage( int damage ){
		//麻醉是强控制，受伤不会提前解除
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc" );
	}
}

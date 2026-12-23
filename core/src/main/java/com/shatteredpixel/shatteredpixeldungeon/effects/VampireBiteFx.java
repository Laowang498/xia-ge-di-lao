/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 鲜血啃咬命中特效：上下两枚白色牙印在目标身上合并（纯表现，不参与数值结算）。
 * 实现方式：两段白色飞溅（Splash）分别落在目标格的上下两侧，视觉上形成"咬合"。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;

public final class VampireBiteFx {

	private VampireBiteFx(){}

	/** 在目标身上播放一次撕咬特效（上下两枚牙印合并）。 */
	public static void show( Char ch ) {
		if (ch == null || Dungeon.level == null) return;
		int w = Dungeon.level.width();
		//目标格与其上一行（同列）各自飞溅一次 → 视觉上为"上下两枚牙齿"
		Splash.at( ch.pos, 0xFFFFFF, 5 );
		int up = ch.pos - w;
		if (up >= 0 && up < Dungeon.level.length() && Dungeon.level.insideMap( up )) {
			Splash.at( up, 0xFFFFFF, 4 );
		}
	}
}

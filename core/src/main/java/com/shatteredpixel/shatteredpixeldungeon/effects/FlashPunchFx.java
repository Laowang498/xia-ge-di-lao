/*
 * 虾哥地牢 · 闪身拳特效（2026-11-20）
 * 贴身反击的金白色冲击星 + 英雄起手光点。
 */
package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

public final class FlashPunchFx {

	private FlashPunchFx(){
		//工具类：禁止实例化
	}

	public static void play( Hero hero, Char target ){
		if (target == null || target.sprite == null) return;
		Wound.hit(target);
		new Flare(8, 20).color(0xFFE08A, true).show(target.sprite, 0.20f);
		CellEmitter.get(target.pos).burst(Speck.factory(Speck.STAR), 4);
		if (hero != null && hero.sprite != null){
			CellEmitter.get(hero.pos).burst(Speck.factory(Speck.LIGHT), 3);
		}
	}
}

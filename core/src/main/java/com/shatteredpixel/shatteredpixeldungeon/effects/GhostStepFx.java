/*
 * 虾哥地牢 · 鬼影步特效（2026-11-20）
 * 闪避时的蓝紫残影爆发，以及加速期间移动留下的残影拖尾。
 */
package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

public final class GhostStepFx {

	private GhostStepFx(){
		//工具类：禁止实例化
	}

	public static void onDodge( Hero hero ){
		if (hero == null || hero.sprite == null) return;
		CellEmitter.get(hero.pos).burst(Speck.factory(Speck.BLUE_LIGHT), 6);
		new Flare(5, 14).color(0x8A7CFF, true).show(hero.sprite, 0.20f);
	}

	public static void onStep( Hero hero ){
		if (hero == null || hero.sprite == null) return;
		CellEmitter.get(hero.pos).burst(Speck.factory(Speck.BLUE_LIGHT), 2);
	}
}

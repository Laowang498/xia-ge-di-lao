/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;

/**
 * 巨型蓄能史莱姆精灵：复用巨型史莱姆贴图（原版slime.png，缩放1.4），染色为黄色。
 * 蓄能阶段变色：常态黄 → 4回合淡红 → 5回合红；4/5回合蓄能中迸发黄色粒子。
 */
public class ChargingGiantSlimeSprite extends GiantSlimeSprite {

	//常态黄（hardlight 叠加色）
	private static final int COLOR_YELLOW   = 0xFFDD44;
	private static final int COLOR_LIGHTRED = 0xFF8A6A6A;
	private static final int COLOR_RED      = 0xFF7A4444;

	public ChargingGiantSlimeSprite() {
		super();
		hardlight( COLOR_YELLOW );
	}

	//按蓄能回合更新染色；4回合起迸发黄色粒子
	public void applyChargeVisual( int turns ) {
		if (turns >= 5) {
			hardlight( COLOR_RED );
		} else if (turns >= 4) {
			hardlight( COLOR_LIGHTRED );
		} else {
			hardlight( COLOR_YELLOW );
		}
		if (turns >= 4) {
			emitter().burst( ElmoParticle.FACTORY, 12 );
		}
	}

	//中断/结算后恢复黄色
	public void clearChargeVisual() {
		hardlight( COLOR_YELLOW );
	}
}

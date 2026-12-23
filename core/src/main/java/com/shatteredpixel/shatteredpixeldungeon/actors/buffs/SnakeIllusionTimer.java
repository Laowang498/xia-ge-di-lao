/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 幻象蛇限时buff：挂在蛇王召唤的幻象蛇上，持续指定回合后将其静默移除
 * （不给经验、不掉落、无死亡演出，直接消失）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

public class SnakeIllusionTimer extends Buff {

	{
		revivePersists = false;
	}

	public float turnsLeft = 50f;

	@Override
	public boolean act() {
		if (turnsLeft > 0 && target.isAlive()) {
			turnsLeft -= TICK;
			spend( TICK );
			if (turnsLeft <= 0) {
				detach();
				removeIllusion();
			}
		} else {
			detach();
		}
		return true;
	}

	//静默移除幻象蛇
	private void removeIllusion() {
		if (target instanceof Mob) {
			Mob m = (Mob) target;
			if (m.isAlive() && Dungeon.level != null && Dungeon.level.mobs.contains( m )) {
				Actor.remove( m );
				Dungeon.level.mobs.remove( m );
				if (m.sprite != null) {
					m.sprite.killAndErase();
				}
				if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
					GameScene.updateFog( m.pos, m.viewDistance );
					Dungeon.observe();
				}
			}
		}
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turnsLeft = bundle.getFloat( TURNS );
	}
}
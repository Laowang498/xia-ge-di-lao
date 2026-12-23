/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·处决死亡原因（T3）。
 *
 * 地球上投仅允许一次十字章复活，深渊和绝望仍直接处决。
 *  - 实现 Hero.Doom，真死分支（Hero.reallyDie）会调用 onDeath() 记录失败原因。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class CthulhuExecution implements Hero.Doom {

	/** 处决来源。 */
	public enum Source {
		EARTH_THROW,
		CHASM_FALL,
		DESPAIR
	}

	private final Source source;

	public CthulhuExecution( Source source ) {
		this.source = source;
	}

	public Source source() {
		return source;
	}

	@Override
	public void onDeath() {
		Dungeon.fail( getClass() );
		GLog.n( Messages.get( getClass(), "ondeath" ) );
	}
}

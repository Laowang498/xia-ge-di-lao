/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·三阶段随机免疫（T3 基础件）。
 *
 * 每个 BOSS 行动回合在「物理 / 魔法 / 状态 / 环境」中随机一类，整类免疫并飘「免疫」；
 * 覆盖上一回合的选择。T3 只做类与挂载，真正生效于三阶段（T6）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class CthulhuRandomImmunity extends Buff {

	public enum Kind {
		PHYSICAL,
		MAGIC,
		STATUS,
		ENV
	}

	private Kind kind = Kind.PHYSICAL;

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	private static final String KIND = "kind";

	public Kind kind() {
		return kind;
	}

	/** 每个 BOSS 回合重掷一类免疫（覆盖上一回合）。 */
	public static void roll( Char boss ) {
		if (boss == null) return;
		CthulhuRandomImmunity imm = Buff.affect( boss, CthulhuRandomImmunity.class );
		imm.kind = Random.element( Kind.values() );
	}

	public boolean matches( Object src ) {
		if (src == null) return false;
		switch (kind) {
			case PHYSICAL:
				return src instanceof Char || src instanceof MissileWeapon;
			case MAGIC:
				return BossAffixFuncs.isMagicDamageSrc( src );
			case STATUS:
				return src instanceof Buff;
			case ENV:
			default:
				return src instanceof Trap
						|| src instanceof Blob
						|| src instanceof CthulhuExecution;
		}
	}

	@Override
	public boolean act() {
		//永续 Buff：由 BOSS 死亡/阶段结束统一移除
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( KIND, kind.name() );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		kind = bundle.contains( KIND )
				? Kind.valueOf( bundle.getString( KIND ) )
				: Kind.PHYSICAL;
	}
}

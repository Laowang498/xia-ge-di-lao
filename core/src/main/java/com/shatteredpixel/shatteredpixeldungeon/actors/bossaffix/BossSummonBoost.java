/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「召唤物增幅」的标记 Buff：挂在被 BOSS 召唤出来的单位身上。
 * - 生命 +100%：挂载时一次性应用到 HP/HT（hpApplied 标记防重复）；
 * - 攻击 +50%：在造成伤害时按倍率乘算（见 BossAffixFuncs）。
 * 不显示图标（沿用 Buff 默认 icon() = NONE）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class BossSummonBoost extends Buff {

	private boolean hpApplied = false;

	public boolean hpApplied(){
		return hpApplied;
	}

	public void markHpApplied(){
		hpApplied = true;
	}

	private static final String HP_APPLIED = "hp_applied";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(HP_APPLIED, hpApplied);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		hpApplied = bundle.getBoolean(HP_APPLIED);
	}
}

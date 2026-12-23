/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「地形杀」：把单位推入悬崖击杀后获得的增幅/减免，随回合衰减。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 地形杀：把单位推入悬崖击杀后获得。
 * 0~50 回合：增幅/减免 50%；50→100 线性降至 12%；100→150 线性降至 0；150 回合后消失。
 */
public class TerrainKillBuff extends Buff {

	/** 触发后经过的回合数（用于计算当前强度与决定是否消失）。 */
	public int turns = 0;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		turns++;
		if (turns >= 150) {
			detach();
			return true;
		}
		//蓝色粒子：强度越高越浓（每 2 回合冒一次，亮度随强度）
		if (target != null && target.sprite != null && target.sprite.parent != null && turns % 2 == 0) {
			target.sprite.centerEmitter().burst( Speck.factory( Speck.LIGHT ), 1 );
		}
		spend( TICK );
		return true;
	}

	/** 当前增幅/减免比例（0~0.5）。 */
	public float bonus() {
		if (turns <= 50) return 0.5f;
		if (turns <= 100) return 0.5f - (0.5f - 0.12f) * ((turns - 50) / 50f);
		if (turns < 150) return 0.12f * (1f - (turns - 100) / 50f);
		return 0f;
	}

	@Override
	public int icon() {
		return BuffIndicator.EARTH_WAKE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.45f, 0.8f, 1.5f );
	}

	@Override
	public String toString() {
		return "地形杀";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		int pct = Math.round( bonus() * 100f );
		return "将单位推入悬崖击杀后获得。当前增幅/减免：" + pct + "%\n50 回合后开始衰减，150 回合后消失。";
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
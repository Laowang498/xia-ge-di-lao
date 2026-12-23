/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 电元素附着（元素精灵·元素之石「电」直接使用）：
 * - 20 回合内，自身攻击命中时附带 2~4 点魔法伤害（独立魔法伤害实例，
 *   受珠光护手与法术增幅影响；更多元素+3 时数值 ×1.5）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;

public class ElectricImbueBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	/** 本次命中的魔法附伤：2~4（更多元素+3 → ×1.5）。 */
	public int damageRoll(){
		int dmg = Random.IntRange( 2, 4 );
		if (Dungeon.hero != null && Dungeon.hero.pointsInTalent( Talent.EF_MORE_ELEMENTS ) >= 3){
			dmg = Math.round( dmg * 1.5f );
		}
		return dmg;
	}

	@Override
	public int icon(){ return BuffIndicator.IMBUE; }

	@Override
	public void tintIcon( Image icon ){ icon.hardlight( 1f, 0.95f, 0.4f ); }

	@Override
	public String desc(){ return Messages.get( this, "desc" ); }
}
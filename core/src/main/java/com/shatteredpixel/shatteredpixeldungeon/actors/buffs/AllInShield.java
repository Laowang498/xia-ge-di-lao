/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 孤注一掷护盾：175 点，持续 150 回合，不衰减，到期整体消失。
 * 与赌约（AllInCurse）同层绑定：换层（Dungeon.depth 变化）时立即解除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class AllInShield extends ArmorShieldBuff {

	/** 护盾值 / 持续回合（用户设定） */
	public static final int  SHIELD_VALUE   = 175;
	public static final float SHIELD_TURNS  = 150f;

	/** 绑定楼层：换层即整体解除（护盾+赌约） */
	private int boundFloor;

	{
		decayStep = 1; //不会被用到（decayAfter=false，到期整体消失）
	}

	public void setup( int floor ){
		boundFloor = floor;
		setBlock( SHIELD_VALUE, false, SHIELD_TURNS );
	}

	@Override
	public boolean act() {
		//换层解除：离开使用楼层时护盾立刻消失（防"用完下楼白嫖盾"）
		if (Dungeon.depth != boundFloor){
			detach();
			return true;
		}
		return super.act();
	}

	//金橙 tint：与紧急护盾（金色）、全甲暴徒（冰蓝）区分，暗示其中的风险
	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.72f, 0.36f );
	}

	@Override
	public String desc(){
		return "孤注一掷提供的护盾（" + shielding() + " 点），持续期内不衰竭。\n"
				+ "注意：本层内你的生命值若因攻击伤害而流失，将立刻受到 999 点物理伤害。\n"
				+ "离开本层时护盾与赌约一同解除。";
	}

	private static final String BOUND_FLOOR = "bound_floor";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BOUND_FLOOR, boundFloor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		boundFloor = bundle.getInt( BOUND_FLOOR );
	}
}

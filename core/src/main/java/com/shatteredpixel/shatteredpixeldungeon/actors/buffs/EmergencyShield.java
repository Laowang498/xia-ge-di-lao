/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 衰竭护盾（紧急救援呼救器）：200 点护盾，持续 4 回合，之后每回合衰减 2 点。
 * 继承 ArmorShieldBuff 的护盾吸收/衰减框架，仅覆盖衰减步长与文案（不影响全甲暴徒/巨剑守卫）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Image;

public class EmergencyShield extends ArmorShieldBuff {

	/** 呼救器护盾：value 点，满值持续 turns 回合，之后每回合衰减 decayStep 点 */
	public void setEmergencyShield( int value, float turns, int decayStep ){
		setBlock( value, true, turns, decayStep );
	}

	//金色 tint 区分普通护盾（全甲暴徒为冰蓝）
	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.86f, 0.45f );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", shielding() );
	}
}
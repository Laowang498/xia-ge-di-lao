/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 猎头蟹·战士变体：生命首次低于 50% 时，以"已损生命值"凝聚的护盾。
 * - 前 3 回合不衰减；第 4 回合起每回合 -2，归零自动移除
 * - 采用原版 ShieldBuff 机制：优先吸收伤害；真实伤害独立通道天然穿透
 * - 挂载期间显示原版 SHIELDED 光环
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class HeadCrabShield extends ShieldBuff {

	/** 不衰减回合数（之后每回合 -2） */
	private int delayTurns = 3;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		if (delayTurns > 0) {
			delayTurns--;
		} else if (shielding() > 0) {
			decShield( 2 );
		}

		if (shielding() <= 0) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}

	@Override
	public void fx( boolean on ) {
		if (on) {
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( ShieldBuff.class ) == null) {
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		//蟹壳暖红调
		icon.hardlight( 1f, 0.55f, 0.4f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public String toString() {
		return "猎头蟹护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "以已损生命凝聚的护盾（" + shielding() + "）。"
				+ (delayTurns > 0 ? " 还有 " + delayTurns + " 回合开始衰竭。" : " 正在衰竭（每回合 -2）。");
	}

	private static final String DELAY_TURNS = "delay_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DELAY_TURNS, delayTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		delayTurns = bundle.getInt( DELAY_TURNS );
	}
}
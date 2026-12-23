/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·元素之石的树肤效果（NatureBarkBuff）：
 * - 释放法术：固定护甲，持续 3 回合 + 每株植物 2 回合；
 * - 扔出：初始护甲随元素等级，每回合+1、每3回合-1（先加后减），
 *   持续 10 回合 + 每株植物 2 回合；第二回合由 BarkAuraExpander 把范围从 1 格扩大到 2 格。
 * 护甲结算与树肤一致（drRoll 中取 0~护甲 的随机值），多来源只取最强。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class NatureBarkBuff extends Buff {

	{
		type = buffType.POSITIVE;
	}

	private int armor = 0;
	private float left = 0f;
	private boolean grow = false;        //扔出版：每回合护甲+1
	private boolean decayEvery3 = false; //扔出版：每3回合护甲-1
	private int counter = 0;

	/** 释放版：固定护甲 + 固定回合。 */
	public void setBark( int armor, float turns ) {
		setBark( armor, turns, false, false );
	}

	/** 完整参数：护甲、剩余回合、是否每回合+1、是否每3回合-1。
	 *  不叠加：护甲/剩余回合取强者；成长与衰减标记取或（多来源合并不产生双重效果）。 */
	public void setBark( int armor, float turns, boolean grow, boolean decayEvery3 ) {
		this.armor = Math.max( this.armor, armor );
		this.left = Math.max( this.left, turns );
		this.grow = this.grow || grow;
		this.decayEvery3 = this.decayEvery3 || decayEvery3;
	}

	public int armor() {
		return armor;
	}

	public float turnsLeft() {
		return left;
	}

	@Override
	public boolean act() {
		if (!target.isAlive()) {
			detach();
			return true;
		}

		if (grow) armor++;
		counter++;
		if (decayEvery3 && counter % 3 == 0) armor = Math.max( 1, armor - 1 );

		left -= TICK;
		if (left <= 0f) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BARKSKIN;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.35f, 1f, 0.45f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( armor );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", armor, dispTurns(left) );
	}

	/** 与树肤一致：多来源只取最强。 */
	public static int currentLevel( Char ch ) {
		int level = 0;
		for (NatureBarkBuff b : ch.buffs(NatureBarkBuff.class)) {
			level = Math.max( level, b.armor );
		}
		return level;
	}

	private static final String ARMOR = "armor";
	private static final String LEFT = "left";
	private static final String GROW = "grow";
	private static final String DECAY_EVERY_3 = "decay_every_3";
	private static final String COUNTER = "counter";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMOR, armor );
		bundle.put( LEFT, left );
		bundle.put( GROW, grow );
		bundle.put( DECAY_EVERY_3, decayEvery3 );
		bundle.put( COUNTER, counter );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		armor = bundle.getInt( ARMOR );
		left = bundle.getFloat( LEFT );
		grow = bundle.getBoolean( GROW );
		decayEvery3 = bundle.getBoolean( DECAY_EVERY_3 );
		counter = bundle.getInt( COUNTER );
	}
}
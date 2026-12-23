/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 「吸血鬼之躯」：始祖不朽斗篷的主动技持续效果。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 吸血鬼之躯：持续 {@link #DURATION} 回合。期间受到的非魔法伤害与火焰伤害转为治疗
 * （转化结算在 {@code Char.damage} 内经 {@link ImmortalCloakFuncs#convertDamageToHeal} 完成）。
 *
 * <p>2026-10-19 修复/新增：
 * <ul>
 *   <li><b>倒计时修复</b>：原来 act() 只 {@code spend(TICK)}（把自身排期往后推 1 回合）却从不自减，
 *       {@code cooldown()} 也因此在 act 内恒为 0 ⇒ 状态<b>永不结束</b>（用户实测"无限持续时间"）。
 *       现改为自带 {@code turnsLeft} 计数：每回合 -1，归零即 detach（同 {@code LifestealFatigue} 口径）。</li>
 *   <li><b>饥饿时不生效</b>：饥饿状态（{@code Hunger.isHungry()}）下立即结束；转化侧另有一道同口径闸门，
 *       保证"释放后中途变饥饿"也不会继续转化（伤害照常结算）。</li>
 * </ul>
 */
public class VampireBodyBuff extends Buff {

	public static final float DURATION = 3f;

	// 剩余回合：挂载时 3，每回合 -1，到 0 结束（随档保存）
	private int turnsLeft = (int) DURATION;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public boolean act() {
		//兜底：卸下/不再装备始祖斗篷时立即结束
		if (!(target instanceof Hero) || !ImmortalCloakFuncs.wearingAncestor( (Hero) target )) {
			detach();
			return true;
		}
		//新口径：饥饿状态下无法生效 → 立即结束（本轮起受到的伤害照常结算）
		if (isHungry( target )) {
			detach();
			return true;
		}
		//倒计时（原实现缺这一步，导致永不结束）
		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
			return true;
		}
		//刷新状态栏图标（剩余回合数随倒计时一起走）
		BuffIndicator.refreshHero();
		spend( TICK );
		return true;
	}

	/** 饥饿状态（与吸血限制同口径：Hunger 存在且达到 HUNGRY 阈值）。 */
	private static boolean isHungry( Char ch ) {
		Hunger h = ch.buff( Hunger.class );
		return h != null && h.isHungry();
	}

	@Override
	public int icon() {
		return BuffIndicator.HEART;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.3f, 0.3f );   //血红：区分其他生命类状态
	}

	@Override
	public float iconFadePercent() {
		//越接近结束越灰（0=刚释放 / 1=即将结束）
		return Math.max( 0f, (DURATION - turnsLeft) / DURATION );
	}

	@Override
	public String iconTextDisplay() {
		//图标右下角显示剩余回合（修复前恒不显示，玩家看不出倒计时）
		return Integer.toString( Math.max( 0, turnsLeft ) );
	}

	@Override
	public String desc() {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
				this, "desc", Math.max( 0, turnsLeft ) );
	}

	private static final String TURNS_LEFT = "turns_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档：此前状态永不结束，故缺键时按"刚释放"给满 3 回合兜底
		turnsLeft = bundle.contains( TURNS_LEFT ) ? bundle.getInt( TURNS_LEFT ) : (int) DURATION;
	}
}

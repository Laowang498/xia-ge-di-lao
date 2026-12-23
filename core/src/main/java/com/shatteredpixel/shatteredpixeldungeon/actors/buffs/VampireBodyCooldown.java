/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 「吸血鬼之躯」冷却计时：500 回合，吸血每回复 20 点生命减少 1 回合。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AncestorImmortalCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 吸血鬼之躯的冷却计时。存在即表示"冷却中"（不可再次释放，且不会自动释放）。
 * <ul>
 *   <li>每回合自然推进 1 点；</li>
 *   <li>吸血回复每累计 20 点，额外推进 1 点（余数累计）。</li>
 * </ul>
 */
public class VampireBodyCooldown extends Buff {

	/** 每累计回复多少点生命减少 1 回合冷却 */
	public static final int HEAL_PER_TURN = 20;

	private float used = 0f;        //已消耗的冷却（回合）
	private float healCredit = 0f;  //吸血治疗的余数累计

	private static final String USED = "used";
	private static final String CREDIT = "credit";

	{
		type = buffType.NEUTRAL;
	}

	/** 冷却总长（以始祖斗篷常量为唯一来源） */
	public static float total() {
		return AncestorImmortalCloak.BODY_COOLDOWN;
	}

	/** 剩余冷却回合（未冷却返回 0） */
	public float remaining() {
		return Math.max( 0f, total() - used );
	}

	/** 开始一次新冷却（重置为满冷却） */
	public static void start( Hero hero ) {
		if (hero == null) return;
		VampireBodyCooldown b = hero.buff( VampireBodyCooldown.class );
		if (b == null) {
			b = Buff.affect( hero, VampireBodyCooldown.class );
		}
		b.used = 0f;
		b.healCredit = 0f;
	}

	/** 查询剩余冷却回合 */
	public static float remaining( Hero hero ) {
		if (hero == null) return 0f;
		VampireBodyCooldown b = hero.buff( VampireBodyCooldown.class );
		return b == null ? 0f : b.remaining();
	}

	/** 吸血治疗量转化为冷却削减（每 20 点减 1 回合，余数累计） */
	public static void addLifestealHeal( Hero hero, int healed ) {
		if (hero == null || healed <= 0) return;
		VampireBodyCooldown b = hero.buff( VampireBodyCooldown.class );
		if (b == null) return;
		b.healCredit += healed;
		while (b.healCredit >= HEAL_PER_TURN) {
			b.healCredit -= HEAL_PER_TURN;
			b.used += 1f;
		}
		if (b.used >= total()) {
			b.detach();
		}
	}

	@Override
	public boolean act() {
		//兜底：未装备始祖斗篷时冷却一并清除
		if (!(target instanceof Hero) || !ImmortalCloakFuncs.wearingAncestor( (Hero) target )) {
			detach();
			return true;
		}
		used += 1f;
		if (used >= total()) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.9f, 0.4f, 0.4f );
	}

	@Override
	public String desc() {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
				this, "desc", (int) Math.ceil( remaining() ) );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USED, used );
		bundle.put( CREDIT, healCredit );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		used = bundle.getFloat( USED );
		healCredit = bundle.getFloat( CREDIT );
	}
}

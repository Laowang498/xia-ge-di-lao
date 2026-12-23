/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「心之钢」：击杀叠层，每满 8 层触发一次额外伤害并永久增加最大生命值。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 心之钢：
 * - 每击杀 1 个单位 +1 层（stacks）；**召唤怪物不叠层**（玩家口径 2026-10-10，
 *   「哪些算召唤怪物」见 actors/mobs/SummonTags —— 内部判定，不对外显示）；
 * - 每满 10 层消耗 10 层、挂起一次「就绪」（pendingProcs）；
 * - 下次近战/投掷命中消耗一次就绪：造成额外物理伤害（2 + 最大生命值×5%），
 *   并把该额外伤害的 50% 永久加到最大生命值（htBonus，见 Hero.updateHT）。
 */
public class HeartsteelBuff extends Buff {

	/** 当前未满 8 的层数（0~7）。 */
	public int stacks = 0;
	/** 已就绪、待下次命中消耗的触发次数。 */
	public int pendingProcs = 0;
	/** 永久增加的最大生命值（由每次触发累加）。 */
	public int htBonus = 0;

	{
		type = buffType.POSITIVE;
		revivePersists = true;
	}

	/** 击杀叠层；每满 8 层转为一次「就绪」。 */
	public void addStack() {
		stacks++;
		while (stacks >= 8) {
			stacks -= 8;
			pendingProcs++;
		}
		BuffIndicator.refreshHero();
	}

	public boolean hasProc() {
		return pendingProcs > 0;
	}

	/** 消耗一次就绪并把 htGain 永久加到最大生命值。 */
	public void consumeProc( int htGain ) {
		if (pendingProcs > 0) pendingProcs--;
		if (htGain > 0) {
			htBonus += htGain;
			if (target instanceof Hero) {
				((Hero) target).updateHT( true );
			}
		}
		BuffIndicator.refreshHero();
	}

	@Override
	public int icon() {
		return BuffIndicator.BONE_PLATING;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.9f, 0.9f, 1.05f );
	}

	@Override
	public String iconTextDisplay() {
		if (pendingProcs > 0) return "!" + stacks;
		return Integer.toString( stacks );
	}

	@Override
	public String toString() {
		return "心之钢";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "已叠 " + stacks + "/8 层"
				+ (pendingProcs > 0 ? "，有 " + pendingProcs + " 次就绪" : "")
				+ "\n永久增加的最大生命值：+" + htBonus;
	}

	private static final String STACKS = "stacks";
	private static final String PENDING = "pending_procs";
	private static final String HT_BONUS = "ht_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
		bundle.put( PENDING, pendingProcs );
		bundle.put( HT_BONUS, htBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stacks = bundle.getInt( STACKS );
		pendingProcs = bundle.getInt( PENDING );
		htBonus = bundle.getInt( HT_BONUS );
	}
}
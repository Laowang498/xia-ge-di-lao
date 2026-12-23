/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 重伤（女巫魔法弹负面效果）：
 * - 层数可叠加（1~10 层），每层使"受到的治疗效果"降低 10%，至多 10 层（即完全无法治疗）。
 * - 持续 20 回合，层数叠加时持续回合取各来源最大值。
 * - 仅当单次治疗量 > 1 时才削减（治疗为 1 或更少时视为微小回复，不衰减）。
 * - 削减范围：吸血、天赋回血、传说天赋回血（统一经 reduceHeal 静态辅助挂钩）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class HeavyWound extends Buff {

	//单层持续回合数（层数叠加时取最大值，不累加）
	public static final float DURATION = 20f;

	//治疗削减至多到 100%（10 层）
	private static final int MAX_LAYERS = 10;

	private int layers = 0;
	private float left = 0f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	//叠加层数（至多10层）；持续回合取最大值
	public void wound(int addLayers, float duration){
		layers = Math.min(MAX_LAYERS, layers + addLayers);
		left = Math.max(left, chessDuration(target, duration));
	}

	/** 施加指定层数，并把剩余回合直接设为 duration（用于技能明确写死回合数的场合）。 */
	public void woundExact(int addLayers, float duration){
		layers = Math.min(MAX_LAYERS, layers + addLayers);
		left = chessDuration(target, duration);
	}

	public int layers(){
		return layers;
	}

	/**
	 * 全局治疗削减辅助：所有"吸血/天赋回血/传说天赋回血"在给 target 加血前都应调用它。
	 * 治疗量 <= 1 时不衰减；否则每层 -10%，至多叠到 100%（返回 0）。
	 */
	public static int reduceHeal(Char target, int heal){
		if (heal <= 1) return heal;
		HeavyWound hw = target.buff(HeavyWound.class);
		if (hw == null) return heal;
		int pct = Math.min(100, hw.layers * 10);
		return Math.max(0, heal - (int)Math.ceil(heal * pct / 100f));
	}

	@Override
	public boolean act() {
		spend( TICK );
		left -= TICK;
		if (left <= 0){
			detach();
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.72f, 0.12f, 0.15f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(layers);
	}

	@Override
	public String toString() {
		return Messages.get(this, "name");
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", layers*10, (int)left);
	}

	private static final String LAYERS = "layers";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LAYERS, layers);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		layers = bundle.getInt(LAYERS);
		left = bundle.getFloat(LEFT);
	}
}
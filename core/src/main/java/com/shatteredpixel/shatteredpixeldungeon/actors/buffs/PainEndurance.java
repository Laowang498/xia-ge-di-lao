/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【挺住】专属天赋【苦痛忍耐】的存储态。
 * 挺住期间储存受到的伤害；挺住结束后进入3回合结算窗口，
 * 窗口内下一次近战攻击造成存储值×百分比额外物理伤害，并依据天赋等级治疗自身。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class PainEndurance extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	//挺住期间累积存储的伤害
	public int storedDmg = 0;

	//结算窗口剩余回合数，>0 表示挺住已结束、进入反击窗口；<=0 表示仍在挺住存储阶段
	public int windowTurns = -1;

	//开始结算窗口（挺住结束时调用）
	public void startWindow(){
		windowTurns = 3;
		//窗口开始瞬间也标记为需要重置，避免残留旧的窗口标记
	}

	public boolean inWindow(){
		return windowTurns > 0;
	}

	//挺住结束时由外部调用，若此前刚开启窗口则不清空，否则保持
	@Override
	public boolean act(){
		if (windowTurns > 0){
			windowTurns--;
			if (windowTurns <= 0){
				//窗口耗尽仍未反击
				storedDmg = 0;
				detach();
				return true;
			}
		} else {
			//仍在挺住存储阶段：检查挺住是否结束，若结束则开启窗口
			if (target.buff(HunkerDownBuff.class) == null){
				windowTurns = 3;
			}
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BLEEDING;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.7f, 0.2f, 0.2f);
	}

	@Override
	public float iconFadePercent() {
		return windowTurns <= 0 ? 0 : (3f - windowTurns) / 3f;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(storedDmg);
	}

	@Override
	public String toString() {
		return "苦痛忍耐";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (inWindow()){
			return "你咽下此前承受的伤痛，蓄势待发。\n\n下一次近战攻击将附加额外伤害。\n\n剩余窗口回合数：" + windowTurns;
		} else {
			return "你正承受着痛苦并默默积蓄力量。\n\n已储存伤害：" + storedDmg;
		}
	}

	private static final String STORED   = "stored";
	private static final String WINDOW   = "window";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STORED, storedDmg);
		bundle.put(WINDOW, windowTurns);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		storedDmg = bundle.getInt(STORED);
		windowTurns = bundle.getInt(WINDOW);
	}
}
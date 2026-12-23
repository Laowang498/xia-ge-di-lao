/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom heavy slate curse buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 受伤（沉重石板诅咒）：持续 6 层楼（每进入一个新楼层减少一层，减完解除）。
 * 期间最大生命值 -15%（Hero.updateHT 系数）、自然恢复效率 -25%（Regeneration 延迟）。
 * 每成功闪避一次攻击，下一次攻击必定无法闪避（forceHit 标记，命中后消耗）。
 * 到期解除后最大生命值恢复原值。
 */
public class Wounded extends Buff {

	{
		revivePersists = true;
	}

	private int floorsLeft = 6;

	/** 标记：上一次攻击被闪避，下次攻击必定命中（命中判定消费一次）。 */
	private boolean forceHit = false;

	private static final String FLOORS_LEFT = "floors_left";
	private static final String FORCE_HIT = "force_hit";

	@Override
	public boolean act() {
		//按楼层数持续，不再按回合计时；只需维持 buff 存活并推进时间
		spend(TICK);
		return true;
	}

	public void setFloors(int floors) {
		floorsLeft = floors;
		spend(TICK);
	}

	/** 进入新楼层时调用：剩余楼层减一，减完解除恢复最大生命值。 */
	public void onNewFloor() {
		floorsLeft--;
		if (floorsLeft <= 0) {
			detach();
		} else {
			spend(TICK);
		}
	}

	/** 标记下次攻击必定命中（闪避成功后由 Char.hit 调用）。 */
	public void markForcedHit() {
		forceHit = true;
	}

	/** 命中判定是否强制命中并消费标记。 */
	public boolean consumeForcedHit() {
		if (forceHit) {
			forceHit = false;
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		super.detach();
		//解除后恢复最大生命值（updateHT 会自动补回差额）
		if (target instanceof Hero) {
			((Hero) target).updateHT(true);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.WOUNDED;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.6f, 0.1f, 0.15f);
	}

	//图标右上角显示剩余楼层的实时倒计时
	@Override
	public String iconTextDisplay() {
		return Integer.toString(floorsLeft);
	}

	@Override
	public String toString() {
		return "受伤";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", floorsLeft);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FLOORS_LEFT, floorsLeft);
		bundle.put(FORCE_HIT, forceHit);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//兼容：旧存档无该键时默认回到 6 层
		floorsLeft = bundle.contains(FLOORS_LEFT) ? bundle.getInt(FLOORS_LEFT) : 6;
		forceHit = bundle.getBoolean(FORCE_HIT);
	}
}

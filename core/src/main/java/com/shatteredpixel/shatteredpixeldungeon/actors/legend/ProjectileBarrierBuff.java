/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 弹射物屏障（传奇天赋）：独立实体，附着在玩家身上。
 * 玩家受到的远程弹道伤害优先由该屏障承担（见 Char.damage 钩子）。
 * 血量 = 20 + 楼层数×3，每次进入新楼层刷新。
 */
public class ProjectileBarrierBuff extends Buff {

	{
		revivePersists = true;
	}

	private int hp = 0;
	private int maxHp = 0;
	/** 罡气护符叠加并入的血量（用于炸裂/楼层刷新时精确移除；0 表示未叠加） */
	private int gasBonus = 0;

	public int hp() {
		return hp;
	}

	public int maxHp() {
		return maxHp;
	}

	/** 罡气护符叠加：把气体护盾血量并入本屏障（同时抬高上限）。 */
	public void addGasHp(int amt) {
		if (amt <= 0) return;
		gasBonus += amt;
		hp += amt;
		maxHp += amt;
		BuffIndicator.refreshHero();
	}

	/** 罡气护符炸裂：从本屏障中移除此前并入的气体血量（hp 不低于 0）。返回是否因此被击碎。 */
	public boolean removeGasHp() {
		int amt = gasBonus;
		gasBonus = 0;
		if (amt <= 0) return hp <= 0;
		hp = Math.max(0, hp - amt);
		maxHp = Math.max(0, maxHp - amt);
		BuffIndicator.refreshHero();
		return hp <= 0;
	}

	/**
	 * 楼层刷新后重新并入指定气体血量：弹射物屏障每层刷新会重置 hp/maxHp（gasBonus 归零），
	 * 这里把罡气护盾的血量补回屏障，保证叠加关系跨层保持。
	 */
	public void resyncGasHp(int amt) {
		if (gasBonus == amt) return;
		if (gasBonus > 0) {
			hp = Math.max(0, hp - gasBonus);
			maxHp = Math.max(0, maxHp - gasBonus);
			gasBonus = 0;
		}
		addGasHp(amt);
	}

	/** 新楼层刷新：血量恢复至 20+楼层数×3；气体加成归零（由罡气护盾在下一回合重新并入）。 */
	public void refreshForFloor(int depth) {
		maxHp = 20 + depth * 3;
		hp = maxHp;
		gasBonus = 0;
		BuffIndicator.refreshHero();
	}

	/**
	 * 尝试吸收 dmg 点伤害，返回吸收后剩余的溢出伤害（屏障不足时大于 0）。
	 */
	public int absorb(int dmg) {
		if (dmg <= 0 || hp <= 0) return dmg;
		int absorbed = Math.min(dmg, hp);
		hp -= absorbed;
		BuffIndicator.refreshHero();
		return dmg - absorbed;
	}

	/** 屏障是否已被击碎（血量耗尽）。 */
	public boolean depleted() {
		return hp <= 0;
	}

	private static final String HP = "hp";
	private static final String MAX_HP = "max_hp";
	private static final String GAS_BONUS = "gas_bonus";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HP, hp);
		bundle.put(MAX_HP, maxHp);
		bundle.put(GAS_BONUS, gasBonus);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hp = bundle.getInt(HP);
		maxHp = bundle.getInt(MAX_HP);
		gasBonus = bundle.getInt(GAS_BONUS);
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		//蓝色屏障
		icon.hardlight(0.3f, 0.6f, 1f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(hp);
	}

	@Override
	public String toString() {
		return "弹射物屏障";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "一道无形的屏障保护着你，优先吸收远程弹道攻击的伤害。\n\n当前屏障：" + hp + "/" + maxHp + "\n每次进入新楼层时屏障恢复至满。";
	}
}

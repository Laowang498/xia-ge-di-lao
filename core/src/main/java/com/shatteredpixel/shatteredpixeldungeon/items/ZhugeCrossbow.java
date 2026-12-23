/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 诸葛连弩：杂物（背包内可用道具，消耗充能、不消耗自身）。
 *   - 使用：进入选点 → 选 1 个目标格 → 依"快捷栏优先"顺序取出背包内投掷类武器，
 *     同一回合内连续发射（前几发不结算回合，最后一发正常结算 → 整轮只消耗 1 回合）：
 *     基础 2 枚，每 3 级 +1 枚（最多 5 枚）；每枚按正常投掷结算（真实消耗弹药）。
 *   - 充能层数：初始 2；上限 2 + min(5, 等级/2)（每 2 级 +1、封顶 +5 → 最大 7）；
 *     恢复 1 层所需回合 40 - 等级×2（最低 10）；每次使用 -1 层；0 层不可使用。
 *   - 可用升级卷轴升级（等级影响充能上限与发射数）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayDeque;
import java.util.ArrayList;

public class ZhugeCrossbow extends Item {

	/** 每 40 回合恢复一层充能（基础值，随等级缩短，见 chargeRegenTurns()） */
	public static final int CHARGE_REGEN_TURNS = 40;
	/** 每级减少的充能回合数（2026-10-28 用户新增） */
	public static final int CHARGE_REGEN_PER_LEVEL = 2;
	/** 充能回合下限（随等级最多缩短到 10 回合） */
	public static final int MIN_CHARGE_REGEN_TURNS = 10;
	/** 初始充能层数 */
	public static final int INITIAL_CHARGES = 2;
	/** 充能上限的等级加成封顶 */
	public static final int MAX_LEVEL_BONUS = 5;

	{
		image = ItemSpriteSheet.ZHUGE_CROSSBOW;

		stackable = false;
		levelKnown = true;
		cursedKnown = true;
		bones = false;

		defaultAction = AC_USE;
	}

	private static final String AC_USE = "USE";

	/** 当前充能层数（物品实例持久化） */
	public int charges = INITIAL_CHARGES;
	/** 距离下一层充能的回合进度 */
	public int chargeProgress = 0;

	// ==================== 数值 ====================

	/** 充能上限：初始 2，每 2 级 +1，加成封顶 +5（最大 7） */
	public int maxCharges() {
		return maxChargesForLevel(level());
	}

	/** 指定等级下的充能上限（升级预览用） */
	public static int maxChargesForLevel(int lv) {
		return INITIAL_CHARGES + Math.min(MAX_LEVEL_BONUS, lv / 2);
	}

	/** 同时发射数：基础 2，每 3 级 +1，最多 5 */
	public int shotCount() {
		return shotCountForLevel(level());
	}

	/** 指定等级下的同时发射数（升级预览用） */
	public static int shotCountForLevel(int lv) {
		return Math.min(5, 2 + Math.max(0, lv) / 3);
	}

	/** 当前恢复 1 层充能所需回合：基础 40，每级 -2，最低 10 */
	public int chargeRegenTurns() {
		return chargeRegenTurnsForLevel(level());
	}

	/** 指定等级下的充能回合（升级预览用） */
	public static int chargeRegenTurnsForLevel(int lv) {
		return Math.max(MIN_CHARGE_REGEN_TURNS, CHARGE_REGEN_TURNS - CHARGE_REGEN_PER_LEVEL * lv);
	}

	@Override
	public int value() {
		return 100 + 22 * level();
	}

	@Override
	public String status() {
		return charges + "/" + maxCharges();
	}

	// ==================== 动作 ====================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_USE.equals(action)) {
			return Messages.get(this, "ac_use");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (AC_USE.equals(action)) {
			use(hero);
		}
	}

	private void use(final Hero hero) {

		if (charges <= 0) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}

		final ArrayList<MissileWeapon> ammo = orderedMissiles(hero);
		if (ammo.isEmpty()) {
			GLog.w(Messages.get(this, "no_ammo"));
			return;
		}

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null) {
					return;
				}

				// 先规划本次要发的弹药（同一堆可连续消耗），再在同一回合内连续发射：
				// 前面几发不结算回合，最后一发正常 spendAndNext(delay) → 整轮只消耗 1 回合
				// （2026-10-28 修复：原实现把后续发延迟到下一回合，变成 2 回合各 1 发）
				ArrayList<MissileWeapon> toFire = planShots( ammo );

				if (toFire.isEmpty()) {
					GLog.w(Messages.get(ZhugeCrossbow.class, "no_ammo"));
					return;
				}

				charges--;
				updateQuickslot();

				for (int i = 0; i < toFire.size(); i++) {
					MissileWeapon weapon = toFire.get(i);
					weapon.castNoTurnSpend = (i < toFire.size() - 1);
					weapon.cast(hero, cell);
					//cast 入口即时快照，投掷后立即复位，避免该物品后续单投时永久免回合
					weapon.castNoTurnSpend = false;
				}

				GLog.i(Messages.get(ZhugeCrossbow.class, "fired", toFire.size()));
			}

			@Override
			public String prompt() {
				return Messages.get(ZhugeCrossbow.class, "prompt");
			}
		});
	}

	/**
	 * 观察者模式AI专用：**同步**连发一次（玩家口径 2026-10-28「AI 会用诸葛连弩」）。
	 *
	 * 为什么不复用 use()：use() 走 GameScene.selectCell 选点 + MissileWeapon.cast 的动画回调，
	 * AI 每帧重新 act 会重复投出、且选点窗在自动跑局里根本没人点（与 Item.aiThrow 同一条教训）。
	 * 这里逐发走 Item.aiThrow（同步 detach+onThrow，不结算回合），回合由调用方 HeroAI 过。
	 * 返回值：true = 真的打了出去（充能已扣）。
	 */
	public boolean aiUse( Hero hero, int cell ) {
		if (hero == null || charges <= 0) return false;
		ArrayList<MissileWeapon> ammo = orderedMissiles( hero );
		ArrayList<MissileWeapon> toFire = planShots( ammo );
		if (toFire.isEmpty()) return false;

		charges--;
		updateQuickslot();

		for (MissileWeapon wep : toFire) {
			wep.aiThrow( hero, cell );
		}
		GLog.i( Messages.get( ZhugeCrossbow.class, "fired", toFire.size() ) );
		return true;
	}

	/** 本次连发实际用哪几发（同一堆可连续消耗）。use() 与 aiUse() 共用这一份口径。 */
	private ArrayList<MissileWeapon> planShots( ArrayList<MissileWeapon> ammo ) {
		ArrayList<MissileWeapon> toFire = new ArrayList<>();
		int idx = 0;
		while (toFire.size() < shotCount() && idx < ammo.size()) {
			MissileWeapon wep = ammo.get( idx );
			if (wep.quantity() > 0) {
				toFire.add( wep );
				if (wep.quantity() <= 1) idx++; // 这一堆只剩 1 件：下一发换下一堆
			} else {
				idx++;
			}
		}
		return toFire;
	}

	// ==================== 弹药收集 ====================

	/** 背包（含嵌套背包）内的投掷类武器，按"快捷栏顺序优先、其余按背包顺序"排列。 */
	private static ArrayList<MissileWeapon> orderedMissiles(Hero hero) {
		ArrayList<MissileWeapon> inBag = new ArrayList<>();
		ArrayDeque<Bag> queue = new ArrayDeque<>();
		queue.add(hero.belongings.backpack);
		while (!queue.isEmpty()) {
			Bag b = queue.poll();
			for (Item it : b.items) {
				if (it instanceof MissileWeapon) {
					inBag.add((MissileWeapon) it);
				} else if (it instanceof Bag) {
					queue.add((Bag) it);
				}
			}
		}

		ArrayList<MissileWeapon> ordered = new ArrayList<>();
		for (int s = 0; s < QuickSlot.SIZE; s++) {
			Item it = Dungeon.quickslot.getItem(s);
			if (it instanceof MissileWeapon && inBag.contains(it) && !ordered.contains(it)) {
				ordered.add((MissileWeapon) it);
			}
		}
		for (MissileWeapon w : inBag) {
			if (!ordered.contains(w)) {
				ordered.add(w);
			}
		}
		return ordered;
	}

	// ==================== 充能恢复 ====================

	/** 由 Charger 每回合调用：达到 chargeRegenTurns() 回合恢复 1 层充能。 */
	public void tickCharge() {
		if (charges >= maxCharges()) {
			chargeProgress = 0;
			return;
		}
		chargeProgress++;
		if (chargeProgress >= chargeRegenTurns()) {
			chargeProgress = 0;
			charges = Math.min(maxCharges(), charges + 1);
			updateQuickslot();
		}
	}

	/**
	 * 充能钩子：挂在英雄身上，逐回合扫描背包（含嵌套背包）为诸葛连弩回充能。
	 * revivePersists + attachTo 去重，避免复活/读档重复挂载导致回充翻倍。
	 */
	public static class Charger extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean attachTo(Char target) {
			if (target.buff(Charger.class) != null && target.buff(Charger.class) != this) {
				return false;
			}
			return super.attachTo(target);
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			ArrayList<ZhugeCrossbow> list = collect(((Hero) target).belongings.backpack);
			if (list.isEmpty()) {
				detach();
				return true;
			}
			for (ZhugeCrossbow z : list) {
				z.tickCharge();
			}
			spend(TICK);
			return true;
		}

		private static ArrayList<ZhugeCrossbow> collect(Bag rootBag) {
			ArrayList<ZhugeCrossbow> out = new ArrayList<>();
			ArrayDeque<Bag> queue = new ArrayDeque<>();
			queue.add(rootBag);
			while (!queue.isEmpty()) {
				Bag b = queue.poll();
				for (Item it : b.items) {
					if (it instanceof ZhugeCrossbow) {
						out.add((ZhugeCrossbow) it);
					} else if (it instanceof Bag) {
						queue.add((Bag) it);
					}
				}
			}
			return out;
		}
	}

	@Override
	public boolean collect(Bag container) {
		boolean result = super.collect(container);
		if (result && Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, Charger.class);
		}
		return result;
	}

	// ==================== 升级 ====================

	@Override
	public boolean isUpgradable() {
		return true;
	}

	@Override
	public Item upgrade() {
		super.upgrade();
		//升级即回满充能
		charges = maxCharges();
		chargeProgress = 0;
		updateQuickslot();
		return this;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	// ==================== 序列化 ====================

	private static final String CHARGES = "zhuge_charges";
	private static final String PROGRESS = "zhuge_progress";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
		bundle.put(PROGRESS, chargeProgress);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = Math.max(0, Math.min(maxCharges(), bundle.getInt(CHARGES)));
		chargeProgress = Math.max(0, bundle.getInt(PROGRESS));
		//读档后补挂充能钩子
		if (Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, Charger.class);
		}
	}

	@Override
	public void reset() {
		super.reset();
		charges = INITIAL_CHARGES;
		chargeProgress = 0;
	}
}
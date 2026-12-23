/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拆弹包（2026-11-05 新增消耗品）：
 * - 单件 3 次可用次数，耗尽即消失；不可堆叠。
 * - 使用后拆除 1 格（八方向）内一个已显型且未触发的陷阱：
 *     普通陷阱 -1 次、耗时 3 回合；高级陷阱（洞穴 11 层及以后）-3 次、耗时 8 回合。
 * - 来源：普通楼层自然刷新 1.2%、土堆 1%、普通箱子 10%、
 *     陷阱事件房（MuscleGuardRoom）5%、该房内的普通箱子额外 +5%。
 * - 每层所有来源合计至多 1 个；本局全局至多 3 个（恐怖陷阱挑战：概率全部 +5 个百分点，上限 5 个）。
 * - 描述不写来源。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.challenges.TerrorTrapsHooks;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DefuseKit extends Item {

	{
		image = ItemSpriteSheet.DEFUSE_KIT;

		stackable = false;

		defaultAction = AC_USE;

		bones = false;
	}

	public static final String AC_USE = "USE";

	/** 单件可用次数。 */
	public static final int MAX_CHARGES = 3;

	/** 高级陷阱起始层（洞穴 11 层及以后）。 */
	public static final int ADVANCED_DEPTH = 11;

	/** 普通楼层自然刷新概率。 */
	public static final float FLOOR_SPAWN_CHANCE = 0.012f;
	/** 土堆额外掉落概率。 */
	public static final float DIRT_MOUND_CHANCE = 0.01f;
	/** 普通箱子额外掉落概率。 */
	public static final float NORMAL_CHEST_CHANCE = 0.10f;
	/** 陷阱事件房内的普通箱子额外提升（百分点）。 */
	public static final float TRAP_ROOM_CHEST_BONUS = 0.05f;
	/** 陷阱事件房生成时房内地面额外掉落概率。 */
	public static final float TRAP_ROOM_FLOOR_CHANCE = 0.05f;
	/** 恐怖陷阱挑战：所有来源概率提升（百分点）。 */
	public static final float TERROR_BONUS = 0.05f;

	/** 本局全局上限（正常 / 恐怖陷阱）。 */
	public static final int MAX_PER_RUN = 3;
	public static final int MAX_PER_RUN_TERROR = 5;

	public int charges = MAX_CHARGES;

	//======================================================================
	// 陷阱口径
	//======================================================================

	/** 当前楼层是否属于高级陷阱区间。 */
	public static boolean isAdvancedTrap() {
		return Dungeon.depth >= ADVANCED_DEPTH;
	}

	/** 拆除当前楼层陷阱需要的可用次数。 */
	public static int chargeCost() {
		return isAdvancedTrap() ? 3 : 1;
	}

	/** 拆除当前楼层陷阱需要的回合数。 */
	public static int disarmTurns() {
		return isAdvancedTrap() ? 8 : 3;
	}

	/** 取指定格上可拆除的陷阱（需已显型且处于激活态）。 */
	public static Trap trapAt(int cell) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return null;
		Trap t = Dungeon.level.traps.get(cell);
		return (t != null && t.active && t.visible) ? t : null;
	}

	//======================================================================
	// 使用
	//======================================================================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (!AC_USE.equals(action)) return;

		curUser = hero;

		if (charges <= 0) {
			GLog.w(Messages.get(this, "depleted"));
			return;
		}

		GameScene.selectCell(targeter);
	}

	public CellSelector.Listener targeter = new CellSelector.Listener() {

		@Override
		public void onSelect(Integer target) {

			if (target == null) return;

			if (Dungeon.level.distance(target, curUser.pos) != 1) {
				GLog.w(Messages.get(DefuseKit.class, "out_of_range"));
				return;
			}

			Trap trap = trapAt(target);
			if (trap == null) {
				GLog.w(Messages.get(DefuseKit.class, "no_trap"));
				return;
			}

			final int cost = chargeCost();
			if (charges < cost) {
				GLog.w(Messages.get(DefuseKit.class, "not_enough_charge", cost));
				return;
			}

			final Trap t = trap;
			final int turns = disarmTurns();
			final boolean advanced = isAdvancedTrap();

			curUser.busy();
			curUser.sprite.operate(target, new Callback() {
				@Override
				public void call() {
					t.disarm();
					Sample.INSTANCE.play(Assets.Sounds.UNLOCK);

					charges -= cost;
					Catalog.countUse(DefuseKit.class);

					GLog.p(Messages.get(DefuseKit.class,
							advanced ? "disarmed_advanced" : "disarmed", t.name()));

					if (charges <= 0) {
						GLog.w(Messages.get(DefuseKit.class, "depleted"));
						detach(curUser.belongings.backpack);
					} else {
						updateQuickslot();
					}

					curUser.spendAndNext(turns);
					curUser.sprite.idle();
				}
			});
		}

		@Override
		public String prompt() {
			return Messages.get(DefuseKit.class, "prompt");
		}
	};

	//======================================================================
	// 掉落
	//======================================================================

	/** 本局全局上限（恐怖陷阱挑战提升到 5）。 */
	public static int globalCap() {
		return TerrorTrapsHooks.active() ? MAX_PER_RUN_TERROR : MAX_PER_RUN;
	}

	public static boolean canDropMore() {
		return Dungeon.defuseKitDropped < globalCap();
	}

	private static int floorIndex() {
		return Math.max(0, Math.min(Dungeon.depth, Dungeon.defuseKitFloorDropped.length - 1));
	}

	/** 本层是否还没出过（每层所有来源合计至多 1 个）。 */
	public static boolean canDropOnFloor() {
		return !Dungeon.defuseKitFloorDropped[floorIndex()];
	}

	private static float withTerror(float base) {
		return base + (TerrorTrapsHooks.active() ? TERROR_BONUS : 0f);
	}

	/**
	 * 所有来源的统一出口：检查全局上限与“每层至多一个”，命中则记账并返回新物品；
	 * 不可产出时返回 null（调用方回退到原奖励）。
	 */
	public static DefuseKit tryCreateForDrop() {
		if (!canDropMore() || !canDropOnFloor()) return null;
		Dungeon.defuseKitDropped++;
		Dungeon.defuseKitFloorDropped[floorIndex()] = true;
		return new DefuseKit();
	}

	public static DefuseKit rollFloorDrop() {
		if (Random.Float() >= withTerror(FLOOR_SPAWN_CHANCE)) return null;
		return tryCreateForDrop();
	}

	public static DefuseKit rollDirtMoundDrop() {
		if (Random.Float() >= withTerror(DIRT_MOUND_CHANCE)) return null;
		return tryCreateForDrop();
	}

	public static DefuseKit rollChestDrop(boolean inTrapRoom) {
		float chance = NORMAL_CHEST_CHANCE + (inTrapRoom ? TRAP_ROOM_CHEST_BONUS : 0f);
		if (Random.Float() >= withTerror(chance)) return null;
		return tryCreateForDrop();
	}

	public static DefuseKit rollTrapRoomDrop() {
		if (Random.Float() >= withTerror(TRAP_ROOM_FLOOR_CHANCE)) return null;
		return tryCreateForDrop();
	}

	//======================================================================
	// 文本 / 序列化
	//======================================================================

	@Override
	public String info() {
		return super.info() + "\n\n"
				+ Messages.get(this, "charges_desc", charges, MAX_CHARGES);
	}

	@Override
	public String status() {
		return charges + "/" + MAX_CHARGES;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		//满耐久售价 100；每消耗一次耐久按剩余次数等比例下降。
		return Math.max( 0, 100 * Math.max( 0, charges ) / MAX_CHARGES );
	}

	private static final String CHARGES = "charges";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.contains(CHARGES) ? bundle.getInt(CHARGES) : MAX_CHARGES;
	}
}

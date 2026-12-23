/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拆包神器（2026-11-05 新增神器）：
 * - 初始 3 点充能、拆除范围 1 格、存储上限 1、放置范围 1 格。
 * - 前 3 级每级 +1 充能上限、+1 放置范围、+1 存储上限（4~5 级不再增长），至多 5 级。
 * - 每成功拆除 3 次提升 1 级。
 * - 拆除口径与拆弹包一致：普通陷阱 -1 充能/3 回合，高级陷阱 -3 充能/8 回合。
 * - 拆下的陷阱按拆除先后依次存入（最早拆除的排在最上方）；存储已满时新拆的陷阱直接丢弃，
 *   但充能照扣、升级计数照加。布置不耗充能，耗时 2 回合。
 * - 每 120 回合恢复 1 点充能（受充能速度词条与充能 BUFF 增幅）。
 * - 来源：与其他神器相同的掉落池；炼金台：拆弹包 + 水爆魔药 + 升级套件 + 20 能量。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

@SuppressWarnings({"unchecked", "rawtypes"})
public class DefuseArtifact extends Artifact {

	{
		image = ItemSpriteSheet.DEFUSE_ARTIFACT;

		levelCap = 5;

		charge = 3;
		chargeCap = 3;

		defaultAction = AC_DISARM;
	}

	public static final String AC_DISARM = "DISARM";
	public static final String AC_PLACE = "PLACE";

	/** 存储的陷阱类（按拆除先后，最早的在最前）。 */
	private ArrayList<Class<? extends Trap>> stored = new ArrayList<>();

	/** 每成功拆除多少次升 1 级。 */
	private static final int USES_PER_LEVEL = 3;

	//======================================================================
	// 数值
	//======================================================================

	/** 放置范围：1 + 前 3 级每级 +1。 */
	public int placeRange() {
		return 1 + Math.min(level(), 3);
	}

	/** 存储上限：1 + 前 3 级每级 +1。 */
	public int storeCap() {
		return 1 + Math.min(level(), 3);
	}

	/** 升级时同步充能上限（4~5 级不再增长）。 */
	@Override
	public Item upgrade() {
		chargeCap = 3 + Math.min(level() + 1, 3);
		return super.upgrade();
	}

	//======================================================================
	// 行动按钮
	//======================================================================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)
				&& !cursed
				&& hero.buff(MagicImmune.class) == null) {
			actions.add(AC_DISARM);
			if (!stored.isEmpty()) {
				actions.add(AC_PLACE);
			}
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (hero.buff(MagicImmune.class) != null) return;

		if (AC_DISARM.equals(action)) {

			curUser = hero;

			if (!isEquipped(hero)) {
				GLog.i(Messages.get(Artifact.class, "need_to_equip"));
			} else if (cursed) {
				GLog.w(Messages.get(this, "cursed"));
			} else {
				GameScene.selectCell(disarmTargeter);
			}

		} else if (AC_PLACE.equals(action)) {

			curUser = hero;

			if (!isEquipped(hero)) {
				GLog.i(Messages.get(Artifact.class, "need_to_equip"));
			} else if (cursed) {
				GLog.w(Messages.get(this, "cursed"));
			} else if (stored.isEmpty()) {
				GLog.w(Messages.get(this, "nothing_stored"));
			} else {
				GameScene.selectCell(placeTargeter);
			}

		}
	}

	//======================================================================
	// 拆除
	//======================================================================

	public CellSelector.Listener disarmTargeter = new CellSelector.Listener() {

		@Override
		public void onSelect(Integer target) {

			if (target == null) return;

			if (Dungeon.level.distance(target, curUser.pos) != 1) {
				GLog.w(Messages.get(DefuseArtifact.class, "out_of_range"));
				return;
			}

			Trap trap = DefuseKit.trapAt(target);
			if (trap == null) {
				GLog.w(Messages.get(DefuseArtifact.class, "no_trap"));
				return;
			}

			final int cost = DefuseKit.chargeCost();
			if (charge < cost) {
				GLog.w(Messages.get(DefuseArtifact.class, "not_enough_charge", cost));
				return;
			}

			final Trap t = trap;
			final int turns = DefuseKit.disarmTurns();
			final boolean advanced = DefuseKit.isAdvancedTrap();

			curUser.busy();
			curUser.sprite.operate(target, new Callback() {
				@Override
				public void call() {
					t.disarm();
					Sample.INSTANCE.play(Assets.Sounds.UNLOCK);

					charge -= cost;

					String trapName = t.name();
					if (stored.size() < storeCap()) {
						stored.add((Class<? extends Trap>) t.getClass());
						GLog.p(Messages.get(DefuseArtifact.this,
								advanced ? "disarmed_stored_advanced" : "disarmed_stored", trapName));
					} else {
						GLog.p(Messages.get(DefuseArtifact.this,
								advanced ? "disarmed_advanced" : "disarmed", trapName));
						GLog.w(Messages.get(DefuseArtifact.this, "storage_full", trapName));
					}

					gainExp();

					Talent.onArtifactUsed(Dungeon.hero);
					updateQuickslot();

					curUser.spendAndNext(turns);
					curUser.sprite.idle();
				}
			});
		}

		@Override
		public String prompt() {
			return Messages.get(DefuseArtifact.class, "prompt_disarm");
		}
	};

	/** 成功拆除一次：每 3 次升 1 级。 */
	private void gainExp() {
		if (level() >= levelCap) return;

		exp++;
		if (exp >= USES_PER_LEVEL) {
			exp -= USES_PER_LEVEL;
			upgrade();
			GLog.p(Messages.get(this, "levelup"));
			Catalog.countUse(DefuseArtifact.class);
		}
	}

	//======================================================================
	// 布置
	//======================================================================

	/** 允许布置陷阱的普通地面（与关卡生成时的陷阱落点口径一致）。 */
	private static boolean isPlaceableFloor(int terrain) {
		return terrain == Terrain.EMPTY || terrain == Terrain.GRASS
				|| terrain == Terrain.EMBERS || terrain == Terrain.EMPTY_SP
				|| terrain == Terrain.EMPTY_DECO || terrain == Terrain.HIGH_GRASS
				|| terrain == Terrain.FURROWED_GRASS || terrain == Terrain.WATER;
	}

	public CellSelector.Listener placeTargeter = new CellSelector.Listener() {

		@Override
		public void onSelect(Integer target) {

			if (target == null) return;

			if (stored.isEmpty()) {
				GLog.w(Messages.get(DefuseArtifact.class, "nothing_stored"));
				return;
			}

			if (Dungeon.level.distance(target, curUser.pos) > placeRange()) {
				GLog.w(Messages.get(DefuseArtifact.class, "place_out_of_range"));
				return;
			}

			//空地块：普通可站立地面、无角色、无已有陷阱（地上物品/植物不影响）
			//白名单避免把门/楼梯/出入口等关键地形改写成陷阱
			if (!isPlaceableFloor(Dungeon.level.map[target])
					|| Actor.findChar(target) != null
					|| Dungeon.level.traps.get(target) != null) {
				GLog.w(Messages.get(DefuseArtifact.class, "place_invalid"));
				return;
			}

			final Class<? extends Trap> trapClass = stored.remove(0);
			final int cell = target;

			Level.set(cell, Terrain.TRAP);

			Trap t = Reflection.newInstance(trapClass);
			t.pos = cell;
			t.reclaimed = true;   //不属于关卡原生陷阱，威力走当前缩放深度
			t.visible = true;
			t.active = true;
			//对怪物不可见：敌方怪物寻路不再绕开该格，会直接踩上去触发（英雄仍能看见）
			t.hiddenFromMobs = true;
			Dungeon.level.setTrap(t, cell);

			Bestiary.countEncounter(trapClass);
			Sample.INSTANCE.play(Assets.Sounds.EVOKE);
			GLog.p(Messages.get(DefuseArtifact.class, "placed", t.name()));
			updateQuickslot();

			curUser.spendAndNext(2f);
		}

		@Override
		public String prompt() {
			return Messages.get(DefuseArtifact.class, "prompt_place");
		}
	};

	//======================================================================
	// 充能
	//======================================================================

	@Override
	protected ArtifactBuff passiveBuff() {
		return new defuseRecharge();
	}

	@Override
	public void charge(Hero target, float amount) {
		if (charge < chargeCapWithAffix()
				&& !cursed
				&& target.buff(MagicImmune.class) == null) {
			partialCharge += 0.25f * amount;
			while (partialCharge >= 1) {
				partialCharge--;
				charge++;
			}
			if (charge >= chargeCapWithAffix()) {
				partialCharge = 0;
			}
			updateQuickslot();
		}
	}

	public class defuseRecharge extends ArtifactBuff {

		@Override
		public boolean act() {

			if (charge < chargeCapWithAffix()
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& Regeneration.regenOn()) {
				//每 120 回合恢复 1 点；受充能速度词条与充能 BUFF 增幅
				float chargeGain = 1 / 120f;
				chargeGain *= AffixStats.chargeMultiplier();
				if (target.buff(Recharging.class) != null
						|| target.buff(ArtifactRecharge.class) != null) {
					chargeGain *= 1.25f;
				}
				partialCharge += chargeGain;

				while (partialCharge >= 1) {
					partialCharge--;
					charge++;

					if (charge == chargeCapWithAffix()) {
						partialCharge = 0;
					}
				}
			}

			updateQuickslot();

			spend(TICK);

			return true;
		}
	}

	//======================================================================
	// 文本 / 序列化
	//======================================================================

	@Override
	public String info() {
		String info = super.info();

		StringBuilder list = new StringBuilder();
		int idx = 1;
		for (Class<? extends Trap> c : stored) {
			if (list.length() > 0) list.append('\n');
			list.append(idx++).append(". ").append(Messages.get(c, "name"));
		}
		if (list.length() == 0) {
			list.append(Messages.get(this, "stored_none"));
		}

		info += "\n\n" + Messages.get(this, "stats_desc",
				charge, chargeCapWithAffix(), list.toString(),
				placeRange(), storeCap());

		return info;
	}

	private static final String STORED = "stored_traps";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STORED, stored.toArray(new Class[0]));
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stored = new ArrayList<>();
		if (bundle.contains(STORED) && bundle.getClassArray(STORED) != null) {
			for (Class<?> c : bundle.getClassArray(STORED)) {
				if (Trap.class.isAssignableFrom(c)) {
					stored.add((Class<? extends Trap>) c);
				}
			}
		}
	}

	//======================================================================
	// 炼金合成：拆弹包 + 水爆魔药 + 升级套件（20 能量）
	//======================================================================

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ DefuseKit.class, AquaBrew.class, UpgradeKit.class };
			inQuantity = new int[]{ 1, 1, 1 };

			cost = 20;

			output = DefuseArtifact.class;
			outQuantity = 1;
		}
	}
}

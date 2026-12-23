/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 电羊回旋角：5 阶投掷武器（回旋镖式）。
 *   - 基础伤害 3~15（每级 +1 / +4），力量需求 17（首级 -1，之后每 3 级 -1，最低 14）
 *   - 掷出 5 回合后旋回原位置（照 HeavyBoomerang.CircleBack）
 *   - 远程更精准、近距更差（沿用 MissileWeapon.adjacentAccFactor 默认行为）
 *   - 百分比充能 0~100：仅当物品在英雄背包（含嵌套背包）中才充能，+1%/回合；
 *     有充能 BUFF（Recharging/ArtifactRecharge）时每 2 回合额外 +1%；满充能时每回合 +1 点耐久
 *   - 满充能命中：额外 5~10 电流伤害（每级 +1/+2），并对 X 范围（4 个斜角邻格）造成同等电流伤害
 *     （电流同样会伤到自身：范围包含英雄时照打，与英雄圣剑相反）
 *   - 每使用 23 次损坏一件；每级 +2 点耐久
 *   - 来源限制：仅电羊掉落 / 传说天赋·变化（Generator.MIS_T5 登记但权重 0）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;

public class ElectricHorn extends MissileWeapon {

	// 充能上限（百分比）
	public static final int MAX_CHARGE = 100;
	// 回旋等待回合（照重型回旋镖）
	private static final int RETURN_TURNS = 5;
	// 基础可用次数（每使用 23 次损坏一件）
	private static final int BASE_USES = 23;

	{
		image = ItemSpriteSheet.ELECTRIC_HORN;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1.1f;

		tier = 5;
		sticky = false;     // 不粘在敌人身上：命中后回旋
		baseUses = BASE_USES;
	}

	// 充能状态：存于物品实例（随档持久化）
	public int charge = 0;
	public float partial = 0f;

	// ==================== 数值 ====================

	// 基础伤害 3~15，每级 +1 最小 / +4 最大
	@Override
	public int min(int lvl) {
		return 3 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 15 + 4 * lvl;
	}

	// 满充能附加电流伤害：5~10，每级 +1 最小 / +2 最大
	public int lightMin(int lvl) {
		return 5 + lvl;
	}

	public int lightMax(int lvl) {
		return 10 + 2 * lvl;
	}

	// 力量需求 17；首次升级 -1，之后每 3 级 -1，最低 14
	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) {
			return 17;
		}
		return Math.max(14, 17 - 1 - lvl / 3);
	}

	// 每级 +2 点耐久：可用次数 = (23 + 2*等级) * 1.5^等级
	@Override
	public float durabilityPerUse(int level) {
		float saved = baseUses;
		baseUses = BASE_USES + 2 * level;
		try {
			return super.durabilityPerUse(level);
		} finally {
			baseUses = saved;
		}
	}

	// 回旋镖式：单件
	@Override
	public int defaultQuantity() {
		return 1;
	}

	public boolean fullyCharged() {
		return charge >= MAX_CHARGE;
	}

	// 物品格显示当前充能值（参考时光沙漏）
	@Override
	public String status() {
		return charge + "%";
	}

	// ==================== 充能 ====================

	/**
	 * 背包内每回合充能：+1%/回合；有充能 BUFF 时每 2 回合额外 +1%（平均 1.5%/回合）。
	 * 已满充能时改为每回合恢复 1 点耐久。
	 */
	public void tickCharge(boolean rechargingBuff) {
		if (fullyCharged()) {
			repair(1f);
			updateQuickslot();
			return;
		}
		partial += rechargingBuff ? 1.5f : 1f;
		while (partial >= 1f && charge < MAX_CHARGE) {
			partial -= 1f;
			charge++;
		}
		if (charge >= MAX_CHARGE) {
			charge = MAX_CHARGE;
			partial = 0f;
		}
		updateQuickslot();
	}

	// ==================== 命中效果 ====================

	@Override
	public int proc(Char attacker, Char defender, int damage) {

		int result = super.proc(attacker, defender, damage);

		if (attacker == Dungeon.hero && fullyCharged() && defender != null && defender.isAlive()) {

			int elec = Random.NormalIntRange(lightMin(level()), lightMax(level()));

			if (elec > 0) {
				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

				// 主目标：额外电流伤害
				defender.damage(elec, this);
				if (defender.sprite != null) {
					defender.sprite.centerEmitter().burst(SparkParticle.FACTORY, 5);
					defender.sprite.flash();
				}

				// X 范围（4 个斜角邻格）：同等电流伤害
				// 注意：不排除英雄 —— 需求明确"电流伤害同样会对自身造成伤害"
				Point p = Dungeon.level.cellToPoint(defender.pos);
				for (int dy = -1; dy <= 1; dy += 2) {
					for (int dx = -1; dx <= 1; dx += 2) {
						int x = p.x + dx;
						int y = p.y + dy;
						if (x < 0 || x >= Dungeon.level.width()
								|| y < 0 || y >= Dungeon.level.height()) {
							continue;
						}
						int c = Dungeon.level.pointToCell(new Point(x, y));
						Char ch = Actor.findChar(c);
						if (ch == null || ch == defender || !ch.isAlive()) {
							continue;
						}
						ch.damage(elec, this);
						if (ch.sprite != null) {
							ch.sprite.centerEmitter().burst(SparkParticle.FACTORY, 4);
							ch.sprite.flash();
						}
					}
				}
			}
		}

		return result;
	}

	// ==================== 回旋 ====================

	@Override
	protected void rangedHit(Char enemy, int cell) {
		decrementDurability();
		if (durability > 0) {
			Buff.append(Dungeon.hero, CircleBack.class)
					.setup(this, cell, Dungeon.hero.pos, Dungeon.depth, Dungeon.branch);
		}
	}

	@Override
	protected void rangedMiss(int cell) {
		parent = null;
		Buff.append(Dungeon.hero, CircleBack.class)
				.setup(this, cell, Dungeon.hero.pos, Dungeon.depth, Dungeon.branch);
	}

	/**
	 * 回旋 Buff：照 HeavyBoomerang.CircleBack（掷出后 5 回合飞回原位置）。
	 */
	public static class CircleBack extends Buff {

		{
			revivePersists = true;
		}

		private ElectricHorn horn;
		private int thrownPos;
		private int returnPos;
		private int returnDepth;
		private int returnBranch;

		private int left;

		public void setup(ElectricHorn horn, int thrownPos, int returnPos, int returnDepth, int returnBranch) {
			this.horn = horn;
			this.thrownPos = thrownPos;
			this.returnPos = returnPos;
			this.returnDepth = returnDepth;
			this.returnBranch = returnBranch;
			left = RETURN_TURNS;
		}

		public int returnPos() {
			return returnPos;
		}

		public ElectricHorn cancel() {
			detach();
			return horn;
		}

		public int activeDepth() {
			return returnDepth;
		}

		@Override
		public boolean act() {
			if (returnDepth == Dungeon.depth && returnBranch == Dungeon.branch) {
				left--;
				if (left <= 0) {
					final Char returnTarget = Actor.findChar(returnPos);
					final Char buffTarget = this.target;
					MissileSprite visual = ((MissileSprite) Dungeon.hero.sprite.parent.recycle(MissileSprite.class));
					visual.reset(thrownPos,
							returnPos,
							horn,
							new Callback() {
								@Override
								public void call() {
									detach();
									if (returnTarget == buffTarget) {
										if (!horn.spawnedForEffect) {
											if (!(buffTarget instanceof Hero) || !horn.doPickUp((Hero) buffTarget)) {
												Dungeon.level.drop(horn, returnPos).sprite.drop();
											}
										}
									} else if (returnTarget != null) {
										if (((Hero) buffTarget).shoot(returnTarget, horn)) {
											horn.decrementDurability();
										}
										if (!horn.spawnedForEffect && horn.durability > 0) {
											Dungeon.level.drop(horn, returnPos).sprite.drop();
										}
									} else if (!horn.spawnedForEffect) {
										Dungeon.level.drop(horn, returnPos).sprite.drop();
									}
									CircleBack.this.next();
								}
							});
					visual.alpha(0f);
					float duration = Dungeon.level.trueDistance(thrownPos, returnPos) / 20f;
					buffTarget.sprite.parent.add(new AlphaTweener(visual, 1f, duration));
					return false;
				}
			}
			spend(TICK);
			return true;
		}

		private static final String HORN = "horn";
		private static final String THROWN_POS = "thrown_pos";
		private static final String RETURN_POS = "return_pos";
		private static final String RETURN_DEPTH = "return_depth";
		private static final String RETURN_BRANCH = "return_branch";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(HORN, horn);
			bundle.put(THROWN_POS, thrownPos);
			bundle.put(RETURN_POS, returnPos);
			bundle.put(RETURN_DEPTH, returnDepth);
			bundle.put(RETURN_BRANCH, returnBranch);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			horn = (ElectricHorn) bundle.get(HORN);
			thrownPos = bundle.getInt(THROWN_POS);
			returnPos = bundle.getInt(RETURN_POS);
			returnDepth = bundle.getInt(RETURN_DEPTH);
			returnBranch = bundle.contains(RETURN_BRANCH) ? bundle.getInt(RETURN_BRANCH) : 0;
		}
	}

	// ==================== 充能钩子（英雄侧逐回合扫描背包） ====================

	/**
	 * 充能钩子：挂在英雄身上，逐回合扫描背包（含嵌套背包）为电羊回旋角充能。
	 * 投掷出去的副本不在背包中，因此天然不充能。
	 */
	public static class Charger extends Buff {

		{
			revivePersists = true;
		}

		/**
		 * 防重复挂载：读档时"物品 restoreFromBundle 补挂"与"英雄 buff 恢复"可能先后各挂一次，
		 * 若同一英雄存在两个 Charger 会导致充能翻倍。
		 */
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

			ArrayList<ElectricHorn> horns = collectHorns(((Hero) target).belongings.backpack);
			if (horns.isEmpty()) {
				detach();
				return true;
			}

			boolean recharging = target.buff(Recharging.class) != null
					|| target.buff(ArtifactRecharge.class) != null;
			for (ElectricHorn h : horns) {
				h.tickCharge(recharging);
			}

			spend(TICK);
			return true;
		}

		/** 迭代（非递归）遍历背包及所有嵌套背包，收集电羊回旋角 */
		private static ArrayList<ElectricHorn> collectHorns(Bag rootBag) {
			ArrayList<ElectricHorn> out = new ArrayList<>();
			ArrayDeque<Bag> queue = new ArrayDeque<>();
			queue.add(rootBag);
			while (!queue.isEmpty()) {
				Bag b = queue.poll();
				for (Item it : b.items) {
					if (it instanceof ElectricHorn) {
						out.add((ElectricHorn) it);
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

	// ==================== 堆叠 ====================

	@Override
	public Item split(int amount) {
		Item it = super.split(amount);
		if (it instanceof ElectricHorn) {
			((ElectricHorn) it).charge = charge;
			((ElectricHorn) it).partial = partial;
		}
		return it;
	}

	@Override
	public Item merge(Item other) {
		super.merge(other);
		if (other instanceof ElectricHorn) {
			// 合并时充能取较高者（该武器来源唯一，合并场景罕见）
			if (((ElectricHorn) other).charge > charge) {
				charge = ((ElectricHorn) other).charge;
			}
		}
		return this;
	}

	// ==================== 文案 ====================

	@Override
	public String info() {
		String info = super.info();
		//仅显示满充能命中效果（电流伤害数值随等级变化）；充能机制说明不再展示
		info += "\n\n" + Messages.get(this, "charge_desc", lightMin(level()), lightMax(level()));
		return info;
	}

	// ==================== 序列化 ====================

	private static final String CHARGE = "charge";
	private static final String PARTIAL = "partial";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, charge);
		bundle.put(PARTIAL, partial);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charge = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CHARGE)));
		partial = Math.max(0f, bundle.getFloat(PARTIAL));
		// 读档后补挂充能钩子（背包内已有该武器时）
		if (Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, Charger.class);
		}
	}

	@Override
	public void reset() {
		super.reset();
		charge = 0;
		partial = 0f;
	}

	// 狂热信徒等职业并无特殊处理：这里保留统一入口，避免遗漏 setID 相关行为
	@Override
	public boolean isUpgradable() {
		return true;
	}
}

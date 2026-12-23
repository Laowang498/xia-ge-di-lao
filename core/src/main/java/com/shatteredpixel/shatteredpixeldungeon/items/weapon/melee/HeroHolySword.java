/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 英雄圣剑：4 阶近战武器（炼金合成专属，不入常规掉落库）。
 * 基础伤害 7~32、力量需求 16（每 2 级 -1，最低 10）；每级 +1min/+2max；电流每级 +1min/+4max（基础 6~9）。
 *
 * [释放闪电]：消耗 1 层充能 + 1 回合，朝 6 格内可见格直接命中：
 *   T0 中心格造成电流伤害；1 回合后十字方向扩展 1 格；再 1 回合后扩展至 2 格，每次均造成伤害。
 *   持有该武器时，释放的电流不会对自身造成伤害。
 * 充能：2 层，每 40 回合恢复 1 层（受能量之戒、再充能等充能增益加成）。
 * 合成：破损剑柄 + 破损刃（9 能量，等级继承两者之和，合成后无诅咒、始终已鉴定）。
 */
public class HeroHolySword extends MeleeWeapon {

	public static final String AC_LIGHTNING = "LIGHTNING";

	//充能：2 层，每 40 回合恢复 1 层
	public int maxCharges = 2;
	public int curCharges = 2;
	public float partialCharge = 0f;

	{
		image = ItemSpriteSheet.HERO_HOLY_SWORD;
		tier = 4;
		unique = true;
		bones = false;
		usesTargeting = true;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	@Override
	public int min(int lvl) {
		return 7 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 32 + 2 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		//2级起每2级降低1点力量需求（lvl/2：+1级-0、+2级-1、+3级-1、+4级-2…），最低10
		return Math.max(10, 16 - Math.max(0, lvl/2));
	}

	//电流伤害：基础 6~9，每级 +1min/+4max
	public int lightMin(int lvl) {
		return 6 + lvl;
	}

	public int lightMax(int lvl) {
		return 9 + 4 * lvl;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_LIGHTNING);
		return actions;
	}

	//默认动作=释放闪电：使圣剑可放入快捷栏（快捷栏要求 defaultAction() != null），点击快捷栏直接进入选格
	@Override
	public String defaultAction() {
		return AC_LIGHTNING;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_LIGHTNING)) {
			curUser = hero;
			curItem = this;
			GameScene.selectCell(zapper);
		}
	}

	//充能层数显示在物品格状态位（法杖惯例：当前/最大，如 "2/2"）
	@Override
	public String status() {
		return curCharges + "/" + maxCharges;
	}

	@Override
	public boolean collect(Bag container) {
		if (super.collect(container)) {
			//拾取后开始充能（充能 Buff 自身会在失去该武器时自动移除）
			if (container.owner instanceof Hero) {
				Buff.affect((Hero) container.owner, SwordCharger.class);
			}
			return true;
		}
		return false;
	}

	//装备/读档时补挂充能追踪（与神王之剑/锈蚀小刀/嬗变之剑一致）。
	//旧存档里的圣剑（充能功能上线前获得）不会经过 collect，必须靠此处重新开始充能。
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, SwordCharger.class);
		}
	}

	protected CellSelector.Listener zapper = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof HeroHolySword) {
				((HeroHolySword) curItem).castLightning(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(HeroHolySword.class, "prompt");
		}
	};

	/**
	 * 释放闪电：校验目标（6 格内可见格）→ 消耗 1 层充能 → zap 动画播完后在回调内结算伤害 + 消耗 1 回合 → 调度后续扩展。
	 * 采用与法杖/投掷物一致的标准施法流程（sprite.zap 带回调），动画回调链有明确兜底，避免精灵卡帧与渲染线程异常。
	 */
	public void castLightning(final Hero hero, final int target) {
		if (curCharges < 1) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}
		if (target == hero.pos
				|| Dungeon.level.distance(hero.pos, target) > 6
				|| !Dungeon.level.heroFOV[target]) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		curCharges--;
		hero.busy();
		updateQuickslot();

		hero.sprite.zap(target, new Callback() {
			@Override
			public void call() {
				Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

				//T0：闪电从持有者射向目标格，中心格直接命中
				ArrayList<Lightning.Arc> arcs = new ArrayList<>();
				zapCell(target, arcs, hero.sprite.center());
				if (hero.sprite.parent != null) {
					hero.sprite.parent.addToFront(new Lightning(arcs, null));
				}

				//施放瞬间快照十字扩展范围（距离1/2）内的敌人，后续阶段按引用结算：
				//敌人移动/换位后依然被命中，避免扩展阶段打在敌人已离开的格子上
				ArrayList<Char> targets1 = new ArrayList<>();
				ArrayList<Char> targets2 = new ArrayList<>();
				snapshotCrossEnemies(target, 1, targets1);
				snapshotCrossEnemies(target, 2, targets2);

				//1 回合后十字扩展 1 格，再 1 回合后扩展至 2 格（set 内已延迟调度）
				Buff.affect(hero, HolySwordStrike.class).set(target, Dungeon.depth, targets1, targets2);

				hero.sprite.idle();
				hero.spendAndNext(1f);
			}
		});
	}

	/** 快照指定格十字距离（不含中心）内的敌人，用于后续扩展阶段按引用结算伤害。 */
	private void snapshotCrossEnemies(int center, int range, ArrayList<Char> targets) {
		Point p = Dungeon.level.cellToPoint(center);
		int[][] offsets = {{range, 0}, {-range, 0}, {0, range}, {0, -range}};
		for (int[] o : offsets) {
			int x = p.x + o[0];
			int y = p.y + o[1];
			if (x < 0 || y < 0
					|| x >= Dungeon.level.width() || y >= Dungeon.level.height()) {
				continue;
			}
			Char ch = Actor.findChar(Dungeon.level.pointToCell(new Point(x, y)));
			if (ch != null && ch != Dungeon.hero) {
				targets.add(ch);
			}
		}
	}

	/**
	 * 对指定格结算电流伤害与电光特效。
	 * @param arcs 本次闪电组的弧线集合（可为 null 表示不画弧线）
	 * @param from 弧线起点（可为 null）
	 */
	private void zapCell(int cell, ArrayList<Lightning.Arc> arcs, PointF from) {
		if (arcs != null && from != null) {
			arcs.add(new Lightning.Arc(from, DungeonTilemap.raisedTileCenterToWorld(cell)));
		}
		CellEmitter.center(cell).burst(SparkParticle.FACTORY, 3);
		Char ch = Actor.findChar(cell);
		if (ch != null && ch != Dungeon.hero) {
			//持有该武器时，释放的电流不会对自身造成伤害
			//伤害源用 Electricity（电流），使飘字正确显示为"电流"而非默认物理
			ch.damage(Random.NormalIntRange(lightMin(level()), lightMax(level())), new Electricity());
			if (ch.sprite != null) {
				ch.sprite.emitter().burst(SparkParticle.FACTORY, 3);
			}
		}
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "lightning_desc",
				curCharges, maxCharges, lightMin(level()), lightMax(level()));
		return info;
	}

	//售价：75 + (深度-1)×7 + 15×等级，封顶 180（与其他两件破损武器一致）
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.6f );
	}

	private static final String CUR_CHARGES = "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧存档（充能功能上线前）没有这两个键：缺失时按满充能处理，避免读档后圣剑变成 0 充能
		curCharges = bundle.contains(CUR_CHARGES)
				? Math.max(0, Math.min(maxCharges, bundle.getInt(CUR_CHARGES)))
				: maxCharges;
		partialCharge = bundle.contains(PARTIAL_CHARGE)
				? Math.max(0, bundle.getFloat(PARTIAL_CHARGE))
				: 0f;
	}

	/**
	 * 闪电扩展调度（挂在英雄身上）：
	 * 施放后第 1 回合 → 十字 4 格（距中心 1 格）；第 2 回合 → 十字 4 格（距中心 2 格）。
	 * 每阶段命中两类目标并去重：①扩展瞬间正站在十字格上的敌人（与弧线视觉一致）；
	 * ②施放瞬间处于十字范围内的敌人引用（敌人移动/换位后依然命中）。换层或失去圣剑时自动终止。
	 */
	public static class HolySwordStrike extends Buff {

		private int targetCell;
		private int depth;
		private int stage = 0;

		//施放瞬间十字扩展范围（距离1/距离2）内捕获的敌人引用
		private ArrayList<Char> targets1 = new ArrayList<>();
		private ArrayList<Char> targets2 = new ArrayList<>();

		public void set(int cell, int depth, ArrayList<Char> t1, ArrayList<Char> t2) {
			this.targetCell = cell;
			this.depth = depth;
			this.targets1 = t1;
			this.targets2 = t2;
			this.stage = 0;
			//第 1 阶段在 1 回合后触发（设计：1 回合后十字扩展 1 格，再 1 回合后扩展至 2 格）
			timeToNow();
			spend(TICK);
		}

		@Override
		public boolean act() {
			HeroHolySword sword = Dungeon.hero.belongings.getItem(HeroHolySword.class);
			if (depth != Dungeon.depth || sword == null) {
				detach();
				return true;
			}

			stage++;
			int range = stage; //第 1 阶段扩展至十字 1 格，第 2 阶段扩展至十字 2 格

			//本阶段闪电的实际范围（累积）：中心格 + 十字方向 1..range 的所有格。
			//每扩展一次，就对"当前范围内"的所有敌人各结算一次伤害
			//（中心敌人 T0/T1/T2 共 3 次；距中心 1 格 2 次；距中心 2 格 1 次）
			ArrayList<Integer> inRange = new ArrayList<>();
			inRange.add(targetCell);
			PointF center = DungeonTilemap.raisedTileCenterToWorld(targetCell);
			Point p = Dungeon.level.cellToPoint(targetCell);

			//视觉：只对本次新扩展出的最外圈画弧线（保留"逐层扩展"的表现）
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			for (int d = 1; d <= range; d++) {
				int[][] offsets = {{d, 0}, {-d, 0}, {0, d}, {0, -d}};
				for (int[] o : offsets) {
					int x = p.x + o[0];
					int y = p.y + o[1];
					if (x < 0 || y < 0
							|| x >= Dungeon.level.width() || y >= Dungeon.level.height()) {
						continue;
					}
					int cell = Dungeon.level.pointToCell(new Point(x, y));
					inRange.add(cell);
					if (d == range) {
						arcs.add(new Lightning.Arc(center, DungeonTilemap.raisedTileCenterToWorld(cell)));
						CellEmitter.center(cell).burst(SparkParticle.FACTORY, 3);
					}
				}
			}
			//闪电特效改到渲染线程挂载，避免演员线程与渲染循环并发修改场景图
			final ArrayList<Lightning.Arc> toShow = arcs;
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					if (Dungeon.hero.sprite.parent != null) {
						Dungeon.hero.sprite.parent.addToFront(new Lightning(toShow, null));
					}
				}
			});
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

			//本阶段结算目标（同一次扩展内同一敌人只结算一次伤害，去重）：
			// ① 当前闪电范围内各格上的敌人（累积范围结算）
			// ② 施放瞬间处于该范围内的敌人引用（敌人移动/换位后依然命中）
			HashSet<Char> hit = new HashSet<>();
			for (int cell : inRange) {
				zapEnemy(Actor.findChar(cell), hit, sword);
			}
			for (Char ch : targets1) {
				zapEnemy(ch, hit, sword);
			}
			if (range >= 2) {
				for (Char ch : targets2) {
					zapEnemy(ch, hit, sword);
				}
			}

			if (stage >= 2) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		/** 对单个敌人结算一次电流伤害（含特效）；无效目标或本阶段已结算过则跳过。 */
		private void zapEnemy(Char ch, HashSet<Char> hit, HeroHolySword sword) {
			if (ch == null || !ch.isAlive() || ch == Dungeon.hero || hit.contains(ch)) {
				return;
			}
			hit.add(ch);
			//电流伤害源用 Electricity，飘字正确显示为"电流"（而非默认物理）
			ch.damage(Random.NormalIntRange(sword.lightMin(sword.level()), sword.lightMax(sword.level())), new Electricity());
			if (ch.sprite != null) {
				ch.sprite.emitter().burst(SparkParticle.FACTORY, 3);
			}
		}
	}

	/**
	 * 圣剑充能（挂在英雄身上）：每 40 回合恢复 1 层充能，
	 * 受能量之戒与再充能（充能 BUFF）加成；失去该武器时自动移除。
	 */
	public static class SwordCharger extends Buff {

		private static final float TURNS_PER_CHARGE = 40f;
		private static final float CHARGE_BUFF_BONUS = 0.25f;

		@Override
		public boolean act() {
			HeroHolySword sword = Dungeon.hero.belongings.getItem(HeroHolySword.class);
			if (sword == null) {
				detach();
				return true;
			}

			if (sword.curCharges < sword.maxCharges) {
				float gain = (1f / TURNS_PER_CHARGE) * RingOfEnergy.wandChargeMultiplier(target);
				for (Recharging bonus : target.buffs(Recharging.class)) {
					if (bonus != null && bonus.remainder() > 0f) {
						gain += CHARGE_BUFF_BONUS * bonus.remainder();
					}
				}
				sword.partialCharge += gain;
				while (sword.partialCharge >= 1 && sword.curCharges < sword.maxCharges) {
					sword.partialCharge--;
					sword.curCharges++;
					Item.updateQuickslot();
				}
				if (sword.curCharges >= sword.maxCharges) {
					sword.partialCharge = 0;
				}
			}

			spend(TICK);
			return true;
		}
	}

	/**
	 * 炼金配方：破损剑柄 + 破损刃 → 英雄圣剑。
	 * 9 能量；两件任意状态（未鉴定/诅咒也可）均可入锅；
	 * 继承两把武器等级之和；合成后无诅咒、始终已鉴定。
	 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 2) {
				return false;
			}
			boolean hilt = false;
			boolean blade = false;
			for (Item i : ingredients) {
				if (i instanceof BrokenSwordHilt) {
					hilt = true;
				} else if (i instanceof BrokenBlade) {
					blade = true;
				} else {
					return false;
				}
			}
			return hilt && blade;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 9;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item result = sampleOutput(ingredients);
			//词条挑战：实际合成出的英雄圣剑附带随机词条（预览走 sampleOutput，不掷点、不显示词条）
			AffixRoller.tryAffix(result);
			for (Item i : ingredients) {
				i.quantity(0);
			}
			return result;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			HeroHolySword sword = new HeroHolySword();
			int lvl = 0;
			for (Item i : ingredients) {
				lvl += Math.max(0, i.level());
			}
			sword.level(lvl);
			sword.cursed = false;
			sword.cursedKnown = true;
			sword.levelKnown = true;
			return sword;
		}
	}
}

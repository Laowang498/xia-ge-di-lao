/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 铁铲：2 阶近战工具武器。
 * - 2~7 点伤害（每级 +0~1：max 每级+1、min 每 2 级+1），力量需求 14（首次升级-1，此后 13）
 * - 比较慢（DLY 1.4）
 * - 可挖掘土堆（3 回合，见 DirtMound.digOpen / Hero.actOpenChest）
 * - 手持该武器与墓碑互动时 75% 概率不会生成鬼魂
 * - [挖掘]按钮（装备中显示）：挖出身边 1 格（8 方向相邻、不含脚下）的植物，
 *   植物被直接铲除并原地掉落其种子版本（普通铁铲 4 回合、金铲 1 回合）；
 *   腐莓（任务植株）与无味果丛不可挖；腐莓触手幼苗可挖（挖掉=直接死亡→腐莓触手之种）
 * - 用升级套件升级为金铁铲（golden）：挖掘 1 回合、挖掘墓碑必定不生成鬼魂、伤害提升 3~5；
 *   金铲「挖掘」以选格为中心一次挖掘 3×3 范围内的植物与死亡洞窟轨道（2026-11-29）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class IronShovel extends MeleeWeapon {

	{
		image = ItemSpriteSheet.IRON_SHOVEL;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1.1f;

		tier = 2;

		DLY = 1.4f;    //比较慢的武器

		bones = true;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//主动动作：挖掘植物（将其变为种子版本）
	public static final String AC_DIG = "DIG";

	//挖掘植物回合数：普通铁铲 4 回合、金铲（升级套件）1 回合
	private static final float DIG_TURNS = 4f;
	private static final float DIG_TURNS_GOLDEN = 1f;

	//仅装备中显示「挖掘」按钮（不装备无法挖掘）
	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_DIG);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接进入挖掘选格；实际可用性由 execute()/digPlant() 校验装备状态。
		return AC_DIG;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_DIG)) {
			if (!isEquipped(hero)) {
				GLog.w(Messages.get(this, "need_equip"));
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(digSelector);
		}
	}

	//选格：选择身边 1 格（8 方向相邻、不含脚下）的植物进行挖掘
	protected CellSelector.Listener digSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof IronShovel) {
				((IronShovel) curItem).digPlant(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(IronShovel.class, "prompt");
		}
	};

	/**
	 * 挖掘植物：判定范围 = 身边 1 格（8 方向相邻，不含脚下格）→ 目标格必须有植物 →
	 * 腐莓（任务植株）与无味果丛不可挖；其余植物直接铲除（不触发其效果、不计遭遇），
	 * 原地掉落其种子版本；普通铁铲 4 回合、金铲 1 回合。
	 * 触手幼苗（TendrilPlant）挖掉 = 直接死亡 → 腐莓触手之种，成熟计时随之作废；
	 * 已成熟的召唤物触手是 Mob 不是植物，不受影响（点其格提示无植物）。
	 */
	public void digPlant(Hero hero, int cell) {

		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			return;
		}
		//判定范围：仅"身边 1 格"相邻格（不含脚下格，不含 2 格及以外）
		if (!Dungeon.level.adjacent(hero.pos, cell)) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}

		//机关师装置：可被任意铲子挖回
		if (com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerDevicePlacement
				.retrieve(hero, cell)) {
			return;
		}

		//金铲（升级套件升级）：以选格为中心一次挖掘 3×3 范围内的可挖目标（植物 + 死亡洞窟轨道）
		if (golden) {
			digArea(hero, cell);
			return;
		}

		//死亡洞窟：装备铁铲可以拆下矿车轨道，原地掉落可重新放置的轨道物品
		if (Dungeon.level instanceof DeathCavesLevel
				&& ((DeathCavesLevel) Dungeon.level).hasRail(cell)) {
			if (!((DeathCavesLevel) Dungeon.level).digRail(cell)) {
				GLog.w(Messages.get(this, "no_plant"));
				return;
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
			hero.sprite.operate(cell);
			GLog.p(Messages.get(this, "rail_done"));
			hero.spendAndNext(golden ? 1f : 2f);
			return;
		}

		//超级饰品·超*陷阱元件：铲子可挖观察者已解锁的陷阱
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism.digTrap(hero, cell)) {
			hero.spendAndNext(golden ? DIG_TURNS_GOLDEN : DIG_TURNS);
			return;
		}
		Plant plant = Dungeon.level.plants.get(cell);
		if (plant == null) {
			GLog.w(Messages.get(this, "no_plant"));
			return;
		}
		//腐莓（任务植株）与无味果丛（无正式种子产出）无法挖掘
		if (plant instanceof Rotberry || plant instanceof BlandfruitBush) {
			GLog.w(Messages.get(this, "cannot_dig"));
			return;
		}

		//种子版本先取出（铲除后植物不再在 level.plants 中）
		Plant.Seed seed = plant.seedVersion();

		//直接铲除：不触发植物的 activate 效果
		Dungeon.level.uproot(cell);
		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.get(cell).burst(LeafParticle.GENERAL, 6);
		}
		if (seed != null) {
			Dungeon.level.drop(seed, cell).sprite.drop();
			GLog.p(Messages.get(this, "dig_done", seed.name()));
		}

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
		hero.sprite.operate(cell);
		hero.spendAndNext(golden ? DIG_TURNS_GOLDEN : DIG_TURNS);
	}

	//金铁铲形态（升级套件赋予，随档持久化）
	public boolean golden = false;

	/**
	 * 金铲 3×3 挖掘（2026-11-29 玩家口径）：以选格为中心，一次挖掘 3×3 范围内的全部可挖目标：
	 * 植物（腐莓/无味果丛等不可挖目标照旧跳过）+ 死亡洞窟矿车轨道；
	 * 机关师装置/超*陷阱元件不参与范围挖掘，仅在选格本身按原逻辑生效。
	 * 整个范围统一消耗金铲挖掘回合（1 回合）；范围内无可挖目标则提示并不消耗回合。
	 */
	private void digArea(Hero hero, int cell) {
		Level level = Dungeon.level;
		int cx = cell % level.width();
		int cy = cell / level.width();
		int rails = 0, plants = 0;
		Plant.Seed firstSeed = null;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= level.width() || y >= level.height()) continue;
				int c = x + y * level.width();

				//死亡洞窟矿车轨道：范围内每条轨道都拆下并原地掉落轨道物品
				if (level instanceof DeathCavesLevel
						&& ((DeathCavesLevel) level).hasRail(c)
						&& ((DeathCavesLevel) level).digRail(c)) {
					rails++;
					continue;
				}

				//植物：直接铲除并原地掉落种子版本（腐莓/无味果丛不可挖）
				Plant plant = level.plants.get(c);
				if (plant == null || plant instanceof Rotberry || plant instanceof BlandfruitBush) continue;
				Plant.Seed seed = plant.seedVersion();
				level.uproot(c);
				if (level.heroFOV[c]) {
					CellEmitter.get(c).burst(LeafParticle.GENERAL, 6);
				}
				if (seed != null) {
					level.drop(seed, c).sprite.drop();
					if (firstSeed == null) firstSeed = seed;
				}
				plants++;
			}
		}

		if (rails == 0 && plants == 0) {
			GLog.w(Messages.get(this, "no_plant"));
			return;
		}

		Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
		hero.sprite.operate(cell);
		if (rails > 0) GLog.p(Messages.get(this, "rail_done"));
		if (plants > 0 && firstSeed != null) {
			GLog.p(Messages.get(this, "dig_area", plants, firstSeed.name()));
		}
		hero.spendAndNext(DIG_TURNS_GOLDEN);
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		int base = 2 + lvl / 2;    //每 2 级 +1 下限（≈每级 +0~1）
		return golden ? base + 3 : base;   //金铲伤害提升 3
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		int base = 7 + lvl;        //每级 +1 上限（≈每级 +0~1）
		return golden ? base + 5 : base;   //金铲伤害提升 5
	}

	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		//首次升级降低 1 点力量需求（14 → 13），之后不变
		if (lvl >= 1) return Math.max(10, 13);
		return 14;
	}

	@Override
	public String name() {
		if (golden){
			return Messages.get(this, "golden_name");
		}
		return super.name();
	}

	@Override
	public String info() {
		String info = super.info();
		if (golden){
			info += "\n\n" + Messages.get(this, "gold_desc");
		} else {
			info += "\n\n" + Messages.get(this, "shovel_desc");
		}
		return info;
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GOLDEN, golden);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		golden = bundle.getBoolean(GOLDEN);
		if (golden){
			image = ItemSpriteSheet.GOLDEN_SHOVEL;
		}
	}
}
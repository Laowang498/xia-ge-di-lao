/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent effect dispatch (swift steps / dark harvest / aerie).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AftershockCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BerserkerHeartRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GhostPossess;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GourmetHungerCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Wounded;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.talisman.RatTalisman;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMystery;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseTalent;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StoneColossus;
import com.shatteredpixel.shatteredpixeldungeon.items.PetFood;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LuckyStarSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndLuckyStar;

import java.util.ArrayList;
import java.util.EnumSet;

/**
 * 传奇天赋效果统一调度：
 * 迅捷步伐 / 黑暗收割 / 艾黎。仅作用于 Dungeon.hero。
 */
public final class LegendTalentFuncs {

	/** 空无之拳：当前是否处于英雄完整近战攻击窗口（由 Char.attack 包裹），供 Char.damage 区分近战/非近战。 */
	public static boolean voidFistMeleeWindow = false;

	private LegendTalentFuncs() {
	}

	/**
	 * 传奇天赋·混沌召唤：选中即质变——移除该天赋并获得 2 个随机天赋（质变*前缀，效果与同名天赋一致）。
	 * 抽取池排除：已拥有天赋 + 混沌召唤自身 + **全部花园天赋（含已解锁）**（玩家口径「不会随机到花园里的天赋」）。
	 * 幂等：只有当前确实拥有混沌召唤时才执行（防止重复调用多给天赋）。
	 * 调用点：① 天赋选择窗口选中混沌召唤时（onTalentChosen）；② 旧档已持有者在图鉴/已选天赋区点击时。
	 */
	public static void mutateChaosSummon() {
		Hero hero = Dungeon.hero;
		if (hero == null || !Dungeon.hasLegendTalent(LegendTalent.CHAOS_SUMMON)) {
			return;
		}
		//防重入 + 全局消费守卫：质变进行中、或本局已质变过，一律拒绝（2026-10-13 多选漏洞修复）。
		//混沌召唤"选中即质变"会把它从集合移除，"集合是否包含"挡不住重复触达；消费标记才是权威闸门。
		if (mutatingChaos || Dungeon.isChaosSummonConsumed()) {
			return;
		}
		mutatingChaos = true;
		try {
			//1. 消费标记（永久退池）+ 移除混沌召唤自身
			Dungeon.consumeChaosSummon();
			Dungeon.removeLegendTalent(LegendTalent.CHAOS_SUMMON);
			//1.5 标记"下一次传说天赋选择被吞噬"（一次性；各选择入口消费时底部提示，之后正常弹出）
			Dungeon.markChaosDevourPending();
			//2. 抽取 2 个随机天赋：排除所有已拥有天赋、混沌召唤与全部花园天赋
			ArrayList<LegendTalent> exclude = new ArrayList<>();
			for (String talentName : Dungeon.chosenLegendTalents) {
				LegendTalent lt = LegendTalent.byName(talentName);
				if (lt != null) exclude.add(lt);
			}
			exclude.add(LegendTalent.CHAOS_SUMMON);
			//延迟等待不是可拥有的天赋，混沌召唤质变不应把它加入已拥有集合
			exclude.add(LegendTalent.DELAY_WAIT);
			ArrayList<LegendTalent> granted = LegendTalent.randomPool(2, exclude, true);
			//3. 经统一发放闸门加入已选集合（质变豁免每层上限）并标记质变，立即生效（含"立刻获得"类效果）
			for (LegendTalent t : granted) {
				if (Dungeon.grantLegendTalent(t, true, "MUTATE")) {
					Dungeon.mutatedLegendTalents.add(t.name());
					onTalentChosen(hero, t);
					GLog.p("混沌召唤：质变获得 " + t.title());
				}
			}
			if (granted.isEmpty()) {
				GLog.w("混沌召唤：天赋池已空，未获得新天赋（混沌召唤已质变消失）");
			} else if (granted.size() < 2) {
				GLog.w("混沌召唤：天赋池不足，仅获得 " + granted.size() + " 个质变天赋");
			}
		} finally {
			mutatingChaos = false;
		}
	}

	/** 质变进行中标记（防重入）：onTalentChosen 链内若再次触达质变入口，直接拒绝。 */
	private static boolean mutatingChaos = false;

	/**
	 * 传奇天赋·混沌召唤：吞噬"下一次传说天赋选择"。
	 * <p>质变时已置位待吞噬标记；本方法在下一个选择入口被调用：
	 * 命中则消费标记（一次性，保证再下一次选择正常弹出）并在底部日志提示
	 * "混沌召唤吞噬了你的传说天赋"，返回 true 表示本次选择应被吞掉（不弹窗、不发放天赋）。
	 * <p>调用方负责把对应选择机会标记为已用掉，避免同一入口反复尝试。
	 */
	public static boolean tryConsumeChaosDevourNotice() {
		if (!Dungeon.consumeChaosDevourPending()) return false;
		GLog.w("混沌召唤吞噬了你的传说天赋");
		return true;
	}

	/**
	 * 传奇天赋·鼠符咒：雕像随从始终驱散自身 2 格范围的黑雾（每回合由随从 act 调用）。
	 * 语义：把周围 2 格标记为已探索（mapped），保持地图揭示状态并刷新迷雾渲染。
	 */
	public static void revealFogAround2( Char ch ) {
		if (ch == null || !ch.isAlive() || Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = ch.pos % w, cy = ch.pos / w;
		boolean changed = false;
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				//近似圆形 2 格半径（圆外四角不揭示）
				if (dx * dx + dy * dy > 5) continue;
				int cell = x + y * w;
				if (!Dungeon.level.mapped[cell]) {
					Dungeon.level.mapped[cell] = true;
					changed = true;
				}
			}
		}
		if (changed) {
			GameScene.updateFog( ch.pos, 2 );
		}
	}

	/** 机甲变身：变身时长倍率（选中该天赋 -> 2 倍；守卫机器人 100->200、终结者 130->260）。 */
	public static float legendMorphDurationFactor(Hero hero) {
		return (hero != null && Dungeon.hasLegendTalent(LegendTalent.MECH_MORPH)) ? 2f : 1f;
	}

	/** 机甲变身：随机发放 1 个机械核心（普通机械核心 / 终结者机械核心各 50%）。 */
	private static void grantRandomMechCore(Hero hero) {
		com.shatteredpixel.shatteredpixeldungeon.items.Item core;
		if (com.watabou.utils.Random.Int(2) == 0) {
			core = new com.shatteredpixel.shatteredpixeldungeon.items.consumables.MechCore();
			GLog.p("机甲变身：获得 1 个机械核心");
		} else {
			com.shatteredpixel.shatteredpixeldungeon.items.consumables.TerminatorCore tc =
					new com.shatteredpixel.shatteredpixeldungeon.items.consumables.TerminatorCore();
			tc.setLevel(0);
			core = tc;
			GLog.p("机甲变身：获得 1 个终结者机械核心");
		}
		if (!core.collect()) {
			Dungeon.level.drop(core, hero.pos).sprite.drop();
			GLog.w("机甲变身：背包已满，核心掉落在你脚下");
		}
	}

	/** 天赋被选中时挂载对应状态图标 buff（保证选择后立即显示状态图标）。 */
	public static void onTalentChosen(Hero hero, LegendTalent t) {
		onTalentChosen( hero, t, false );
	}

	/**
	 * 天赋被选中时挂载对应状态图标 buff（带羊刀变体标记）。
	 * @param goatVariant 仅对连打生效：true=羊刀变体（三选一槽位掷点结果，见 WndChooseTalent）
	 */
	public static void onTalentChosen(Hero hero, LegendTalent t, boolean goatVariant) {
		if (t == LegendTalent.DELAY_WAIT) {
			//控制台/调试发放口径：直接结算延迟等待（正式选择窗在 WndChooseTalent.finish 特判处理）
			applyDelayWait(hero);
		} else if (t == LegendTalent.BRIGHT_SWORD) {
			//亮剑：选取瞬间按当前近战攻击距离锁定「已损失距离」，之后换装不重算（玩家口径 Q3）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark mark =
					Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark.class);
			if (mark != null) {
				mark.capture(hero);
				GLog.p("亮剑：已损失 " + mark.lostReach() + " 点攻击距离，攻击距离固定为 1");
			}
		} else if (t == LegendTalent.SWIFT_STEPS) {
			Buff.affect(hero, SwiftStepsCharge.class);
		} else if (t == LegendTalent.MOVE_CASH) {
			//万能的钱：挂载战斗开始护盾追踪器
			Buff.affect(hero, MoveCashTracker.class);
			GLog.p("万能的钱：每移动 1 格 +1 金币；战斗开始时获得 金币×0.013 的护盾");
		} else if (t == LegendTalent.DARK_HARVEST) {
			//黑暗收割：创建层数栈并立即绑定当前楼层（天赋为楼层中途获得，防止记账错位到 key=0 被上下楼重置）
			DarkHarvestStacks dhStacks = Buff.affect(hero, DarkHarvestStacks.class);
			dhStacks.onNewFloor(Dungeon.depth);
		} else if (t == LegendTalent.AERIE) {
			Buff.affect(hero, Aerie.class);
		} else if (t == LegendTalent.CLEAR_MIND) {
			Buff.affect(hero, ClearMindKills.class);
		} else if (t == LegendTalent.FORGE) {
			Buff.affect(hero, ForgeBuff.class);
			ScrollOfUpgrade su = new ScrollOfUpgrade();
			su.identify();
			if (su.collect()) {
				GLog.p("锻造器：立即获得 1 升级卷轴");
			} else {
				//背包满时掉落在地面，与 onBossKilled 的兜底保持一致
				Dungeon.level.drop( su, hero.pos ).sprite.drop();
				GLog.w("锻造器：背包已满，升级卷轴掉落在地面");
			}
		} else if (t == LegendTalent.COMBO_STRIKE) {
			ComboStrikeBuff combo = Buff.affect(hero, ComboStrikeBuff.class);
			combo.variant = goatVariant ? ComboStrikeBuff.VARIANT_GOAT : ComboStrikeBuff.VARIANT_COMBO;
			if (combo.isGoatBlade()) {
				GLog.p("羊刀：攻击命中额外附带 1~3 点魔法伤害；每命中 4 次，下次攻击附带 2 次攻击特效");
			} else {
				GLog.p("连打：对同一目标近战命中 6 次后，造成 3+其最大生命值 4% 的物理伤害（BOSS 0.5%）并使其受到的所有伤害提高 12%");
			}
		} else if (t == LegendTalent.SILVER_FORGE) {
			Buff.affect(hero, SilverForgeBuff.class);
		} else if (t == LegendTalent.RELIC_BOX) {
			grantRelicBox(hero);
		} else if (t == LegendTalent.GREED) {
			greedCurse(hero);
		} else if (t == LegendTalent.MECH_MORPH) {
			grantRandomMechCore(hero);
		} else if (t == LegendTalent.CHANGE) {
			onChangeTaken(hero);
		} else if (t == LegendTalent.HEAVY_SLATE) {
			onHeavySlateTaken(hero);
		} else if (t == LegendTalent.DWARF_KING_TREASURE) {
			grantDwarfKingTreasure(hero);
		} else if (t == LegendTalent.CRACKED_CLOCK) {
			Buff.affect(hero, CrackedClockBuff.class);
		} else if (t == LegendTalent.ETERNAL_FLAME) {
			//2026-11-21 方案A：不再战斗中自燃；立即清除已有灼烧，之后由 Burning 免疫拦截
			Buff.detach(hero, Burning.class);
		} else if (t == LegendTalent.ENLIGHTENED_TREASURE) {
			//无即时效果：每个新楼层由 RegularLevel 生成金宝箱与守护石象
		} else if (t == LegendTalent.MYSTERY_TREASURE) {
			grantMysteryChests(hero);
		} else if (t == LegendTalent.PURIFY) {
			//无即时效果：受到负面状态/状态伤害时触发（见 Char.add / Char.damage 钩子）
		} else if (t == LegendTalent.PROJECTILE_BARRIER) {
			ProjectileBarrierBuff barrier = Buff.affect(hero, ProjectileBarrierBuff.class);
			barrier.refreshForFloor(Dungeon.depth);
			GLog.p("弹射物屏障：屏障已生成（" + barrier.hp() + "/" + barrier.maxHp() + "）");
		} else if (t == LegendTalent.DISCOUNT_CARD) {
			//折扣卡：无即时效果，商人的"刷新商品"永久免费（见 Shopkeeper.refreshShop）
			GLog.p("折扣卡：在商人处刷新商品免费；出售物品价格提高 50%");
		} else if (t == LegendTalent.WRATH) {
			//愤怒：挂载常驻状态图标（增伤结算见 onRageDamage）
			Buff.affect(hero, RageBuff.class);
			GLog.p("愤怒：血量每损失 10%，伤害提升 5%");
		} else if (t == LegendTalent.BURNING_BLOOD) {
			GLog.p("燃烧之血：到达新楼层时，血脉燃烧恢复生命");
		} else if (t == LegendTalent.GOURMET) {
			//美食家：挂载常驻饥饿度蓄力状态图标（累积见 Hunger.affectHunger）
			Buff.affect(hero, GourmetHungerCharge.class);
			GLog.p("美食家：恢复饥饿度开始累积，满 800 后下次攻击触发饕餮一击");
		} else if (t == LegendTalent.AFTERSHOCK) {
			//余震：挂载常驻蓄力状态图标（蓄力见 Hero.defenseProc）
			Buff.affect(hero, AftershockCharge.class);
			GLog.p("余震：受到近战攻击开始蓄力，跳过回合可提前释放");
		} else if (t == LegendTalent.BERSERKER_HEART) {
			//狂徒之心：挂载常驻回复状态图标（自然恢复已屏蔽，见 Regeneration.act）
			Buff.affect(hero, BerserkerHeartRegen.class);
			GLog.p("狂徒之心：不再自然恢复血量，改为按生命值档位缓慢回复");
		} else if (t == LegendTalent.MYSTERY_SCROLL) {
			//神秘卷轴：直接解锁全部原版卷轴的鉴定，不要求背包中已有实例。
			identifyAllScrolls();
			Scroll sample = randomScroll(true);
			for (int i = 0; i < 4; i++){
				Scroll scroll = (Scroll) Reflection.newInstance(sample.getClass());
				scroll.identify();
				if (!scroll.collect()){
					Dungeon.level.drop(scroll, hero.pos).sprite.drop(hero.pos);
				}
			}
			GLog.p("神秘卷轴：获得 4 个相同的" + sample.name() + "（已鉴定）");
		} else if (t == LegendTalent.MINI_TENT) {
			//微型帐篷：原地连续跳过 200 回合且未受单位伤害后恢复所有生命值
			Buff.affect(hero, TentRestTracker.class);
			GLog.p("微型帐篷：原地连续跳过 200 回合且未受到伤害，即可恢复所有生命值");
		} else if (t == LegendTalent.MINI_FORGE) {
			//微型锻炉：立即进入"选择 2 件可升级且等级<5 的装备各 +1 级"流程
			//（延迟一帧发起，避开天赋选择窗关闭同帧）
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					startMiniForge(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.CAGE) {
			//牢笼：记录首次命中英雄的敌方单位（效果见 onEnemyAttackHitHero）
			Buff.affect(hero, CageTracker.class);
			GLog.p("牢笼：非 BOSS 敌方单位首次命中你时，将被缠绕 4 回合");
		} else if (t == LegendTalent.DM100_EYE) {
			//DM-100之眼：无即时效果（远程命中后触发电弧，见 onRangedHit）
		} else if (t == LegendTalent.RUINED_CURSE) {
			//破败之咒：无即时效果（近战/投掷命中后追加伤害，见 onHit）
		} else if (t == LegendTalent.LIFE_SPRING) {
			//生命之泉：无即时效果（生命值低于 25% 时自动触发，见 onHeroDamaged）
		} else if (t == LegendTalent.RECYCLE_TREASURE) {
			//变废为宝：立即进入"选择 3 件武器/装备销毁"流程
			//（延迟一帧发起，避开天赋选择窗关闭同帧）
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					startRecycleTreasure(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.GIANTIZE) {
			//巨人化：对当前存活宠物立即 +30 最大生命值与生命值（此后 HT 计算恒含 +30）
			int boosted = 0;
			if (Dungeon.level != null) {
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof PetSlime && m.isAlive()) {
						m.HT += 30;
						m.HP = Math.min(m.HT, m.HP + 30);
						if (m.sprite != null) {
							m.sprite.showStatus(CharSprite.POSITIVE, "+30");
						}
						boosted++;
					}
				}
			}
			if (boosted > 0) {
				GLog.p("巨人化：你的宠物获得 30 点最大生命值、25% 伤害增幅与 50% 攻速加成");
			} else {
				GLog.p("巨人化：你的宠物复活/出现后将获得 30 点最大生命值、25% 伤害增幅与 50% 攻速加成");
			}
		} else if (t == LegendTalent.GIANT_SLAYER) {
			//巨人杀手：被动（移速见 Hero.speed，增伤见 Char.attack），无即时道具
			GLog.p("巨人杀手：移速 +25%；武器攻击对最大生命值高于你的敌人增伤、低于你的减伤");
		} else if (t == LegendTalent.CAKE_ALERT) {
			//当心蛋糕：选择当层立刻生成 1~3 个，并挂 400 回合刷新计时
			Buff.affect(hero, CakeAlertTracker.class);
			spawnCakes(Random.IntRange(1, 3));
			GLog.p("当心蛋糕：地图上出现了蛋糕，任何单位经过都会吃掉它");
		} else if (t == LegendTalent.BACK_TO_BASICS) {
			//回归基本功：禁护甲主动技/4~5阶装备（强制卸下），并获得伤害/治疗/护盾 +35%
			Buff.affect(hero, BackToBasics.class);
			forceUnequipRestrictedGear(hero);
			GLog.p("回归基本功：无法使用护甲主动技与 4~5 阶武器/防具；伤害/治疗/护盾 +35%");
		} else if (t == LegendTalent.PEARL_GAUNTLET) {
			//珠光护手：魔法伤害可暴击（150%），暴击率 25% + 所有背包内每级法杖 4%（上限 100%）
			Buff.affect(hero, PearlGauntlet.class);
			GLog.p("珠光护手：魔法伤害可暴击（150%）；暴击率 25% + 所有背包内每级法杖 4%（上限 100%）");
		} else if (t == LegendTalent.BONE_PLATING) {
			//骸骨镀层：下 3 次物理攻击伤害 -（2+楼层数×0.3），抵挡 3 次后 70 回合冷却
			Buff.affect(hero, BonePlating.class);
			GLog.p("骸骨镀层：下 3 次受到的物理伤害 -" + bonePlatingReduction() + " 点，抵挡 3 次后进入 70 回合冷却");
		} else if (t == LegendTalent.WATER_OF_LIFE) {
			//生命之水：水袋上限 +20（Waterskin.maxVolume）；满袋净化；击杀掉露水
			Buff.affect(hero, WaterOfLife.class);
			GLog.p("生命之水：水袋上限 +20；水袋满时可使用\"净化\"");
		} else if (t == LegendTalent.TRUE_SIGHT) {
			//灵视：敌人始终显示详细属性（Level.heroMindVisionActive 汇总该来源）
			Buff.affect(hero, TrueSight.class);
			GLog.p("灵视：敌人始终对你显示详细属性");
		} else if (t == LegendTalent.ENLIGHTENMENT_CODEX) {
			//启迪圣典：延迟一帧弹二选一窗（蜕变秘卷 / 指定层天赋点 +1），避开选择窗关闭同帧
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					showEnlightenmentChoice(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.FIRST_STRIKE) {
			//先攻：攻击命中敌人时标记（伤害 +15% 持续 3 回合，到期结算金币）
			Buff.affect(hero, FirstStrike.class);
			GLog.p("先攻：攻击命中敌人时标记目标，3 回合内其受到你的伤害 +15%");
		} else if (t == LegendTalent.WISE_CONSUMPTION) {
			//明智消费：无即时效果（购买结算见 WndTradeItem.buy；商品池见 ShopRoom.generateItems）
			GLog.p("明智消费：商店购买时获得经验，商店有概率出现 1~3 级的武器/防具");
		} else if (t == LegendTalent.LEVEL_UP_TIME) {
			//升级咯：立刻提升 1 级（上限提升至 50，见 Hero.maxLevel；经验+2 见 Hero.earnExp）
			hero.grantLevels(1);
			GLog.p("升级咯：立刻提升 1 级（等级上限提升至 50）");
		} else if (t == LegendTalent.CHAOS_SUMMON) {
			//混沌召唤：选中即质变（玩家口径 2026-10-11：没有"清除"按钮，点中即生效）。
			//此处混沌召唤已由 chooseLegendTalent 记入集合，mutateChaosSummon 内部先移除自身再抽 2 个。
			mutateChaosSummon();
		} else if (t == LegendTalent.ULTIMATE_REFRESH) {
			//终极刷新：无即时效果（装甲主动技释放后重置冷却，见 ArmorAbility.activateAndMaybeRefresh）
			GLog.p("终极刷新：装甲主动技释放后立刻重置冷却（每层 1 次）");
		} else if (t == LegendTalent.RAT_TALISMAN) {
			//鼠符咒：获得 1 个鼠符咒道具（背包满时落地）
			RatTalisman talisman = new RatTalisman();
			talisman.quantity(1);
			if (talisman.collect()) {
				GLog.p("鼠符咒：获得 1 个鼠符咒，使用它选择一个雕像，将其复活为你的随从");
			} else {
				Dungeon.level.drop(talisman, hero.pos).sprite.drop();
				GLog.w("鼠符咒：背包已满，鼠符咒掉落在地面");
			}
		} else if (t == LegendTalent.EARTH_WAKE) {
			//大地苏醒：挂载常驻标记/引爆状态（位移插桩见 EarthWakeTracker.onHeroDisplaced）
			Buff.affect(hero, EarthWakeTracker.class);
			GLog.p("大地苏醒：位移/传送/瞬移时将标记路径，下回合在路径上引发爆炸");
		} else if (t == LegendTalent.ALL_PURPOSE_SCROLL) {
			//全能卷轴：直接解锁全部原版卷轴的鉴定，并获得 2 个随机卷轴（不含升级卷轴）。
			identifyAllScrolls();
			for (int i = 0; i < 2; i++){
				Scroll scroll = randomScroll(false);
				scroll.identify();
				if (!scroll.collect()){
					Dungeon.level.drop(scroll, hero.pos).sprite.drop(hero.pos);
				}
				GLog.p("全能卷轴：获得 1 个" + scroll.name());
			}
			GLog.p("全能卷轴：使用升级卷轴升级物品时，同时将其鉴定并驱邪");
		} else if (t == LegendTalent.RUBBER_ARM) {
			//橡胶手臂：无即时效果（投掷命中后挂载加成，见 Hero.shoot）
			GLog.p("橡胶手臂：投掷武器命中敌人后，接下来 2 次近战攻击 +1 距离和 50% 命中率");
		} else if (t == LegendTalent.OPEN_FIRE) {
			//开火：挂载常驻状态 buff（初始就绪 -> 状态栏立即显示；冷却见 OpenFireCooldown）
			Buff.affect(hero, OpenFireCooldown.class);
			GLog.p("开火：每 30 回合，下次投掷/远程攻击额外造成 3~(8+等级×0.4) 点物理伤害，50% 概率爆炸（爆炸伤害受炸弹增幅词条加成，冷却受充能速度属性减少）");
		} else if (t == LegendTalent.CHERRY_BOMB) {
			//樱桃炸弹：无即时效果（炸弹爆炸留弹 & 楼层保底炸弹 & 踩草掉炸弹）
			GLog.p("樱桃炸弹：你扔出的炸弹爆炸时会再留下一个相同类型的炸弹（50% 伤害）");
		} else if (t == LegendTalent.REGROWING_SEED) {
			grantRegrowingSeeds( hero );
		} else if (t == LegendTalent.SACRIFICE) {
			//牺牲：无即时效果（受伤时转移伤害/宠物替死，见 Hero.damage 钩子）
			GLog.p("牺牲：生命值低于 50% 时，你受到的 20% 伤害转移给宠物承担");
		} else if (t == LegendTalent.SEED_EATER) {
			//食用种子：无即时效果（种子多出「食用」按钮，见 Plant.Seed.actions）
			GLog.p("食用种子：种子可以吃掉了（恢复 100 饱食度并触发该种子的效果）；种子掉率 +5%");
		} else if (t == LegendTalent.SEED_CRIT) {
			//种子暴击：无即时效果（+35% 计入玩家属性暴击，见 playerCritChance；植物暴击见 onLegendDamageHook）
			GLog.p("种子暴击：暴击率 +35%；敌人触发你的植物时，植物伤害也可以暴击");
		} else if (t == LegendTalent.MAN_EATER) {
			//食人花：立刻获得 1 只随机宠物食人花（无空格时登记记忆，稍后自动出现）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.spawnTalentPet();
		} else if (t == LegendTalent.POCKET_MONEY) {
			//私房钱：无即时效果（每局开局按叠加层数发金币，见 grantPocketMoney）
			GLog.p("私房钱：每局开局获得 20 金币（可叠加）");
		} else if (t == LegendTalent.ENERGY_REPAY) {
			GLog.p("大道至简：每消耗 40 点炼金能量，使随机原版武器或防具添加 3 个词条");
		} else if (t == LegendTalent.SURPRISE_SEED) {
			//惊喜种子：无即时效果（每用掉 10 颗种子抽一次奖，见 onSeedUsed）
			GLog.p("惊喜种子：每用掉 10 颗种子抽一次奖，每触发 2 次该天赋升 1 级（本局计数）");
		} else if (t == LegendTalent.PLANT_SHARE) {
			//植物分担：无即时效果（受伤前由植物/草丛顶替，见 onHeroPreDamage）
			GLog.p("植物分担：受到伤害时，1 格内的植物或草丛会替你挡下至多 50+等级 点伤害");
		} else if (t == LegendTalent.ROOT_CONNECT) {
			//根系连接（2026-11-04 重做）：无即时效果（受伤前判断是否站在草坪上，见 plantGuard）
			GLog.p("根系连接：你处在草坪中时，防御 +30%");
		} else if (t == LegendTalent.ROOT_SENSE) {
			//扎根（原根系感知）：无即时效果（回合开始累积最大防御，见 onRootedTurn / Hero.drRoll）
			GLog.p("扎根：原地不动时每回合最大防御 +1，主动跳过回合改为 +2，至多提升至 3+等级×0.35 点；移动时失效");
		} else if (t == LegendTalent.DEW_MISSILE) {
			//露珠飞弹：无即时效果（水袋多出「发射」按钮，见 Waterskin）
			GLog.p("露珠飞弹：水袋新增「发射」，消耗 1 露水射击敌人，命中后 3 回合内持续受到魔法伤害");
			//2026-10-30 玩家口径：荒芜之地挑战下，选取该天赋时直接把水袋充满
			if (Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM)){
				int added = com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.fillWater(hero);
				if (added > 0){
					GLog.p("露珠飞弹：荒芜之地，水袋已直接充满 (+" + added + ")");
				}
			}
		} else if (t == LegendTalent.DEW_ARTIFACT) {
			//露珠神器：无即时效果（水袋多出「吸取」与「祝福」，水袋上限 +20，见 Waterskin）
			GLog.p("露珠神器：水袋新增「吸取」与「祝福」，水袋上限 +20");
		} else if (t == LegendTalent.GAMBLER) {
			//赌徒：50% 概率获得 9999 金币（受金币增幅影响后走完整「大奖」演出），50% 概率空手而归
			if (Random.Float() < 0.5f){
				playJackpot( AffixStats.applyGoldGain( 9999 ) );
			} else {
				GLog.p("赌徒：运气不佳，这次什么也没有……");
			}
		} else if (t == LegendTalent.HEALTH_CAPITAL) {
			//健康资本：常驻挂载（临时最大生命值/战斗衰减），无即时效果
			Buff.affect(hero, HealthCapitalBuff.class);
			GLog.p("健康资本：满血时近战伤害 +10%、受伤 -5%；自然回血溢出会转为临时最大生命值（至多 +10+等级 点）");
		} else if (t == LegendTalent.ANCHOR) {
			//船锚：常驻挂载，战斗中第 2 次受到近战攻击伤害时给护盾
			Buff.affect(hero, AnchorTracker.class);
			GLog.p("船锚：战斗中第 2 次受到近战伤害时获得 " + (15 + hero.lvl) + " 点护盾（3 回合）");
		} else if (t == LegendTalent.VAMPIRIC_FANG) {
			//吸血之牙（2026-11-04 新增）：常驻挂载（击杀回血冷却/每层次数状态）
			Buff.affect(hero, VampiricFangState.class);
			GLog.p("吸血之牙：击杀怪物恢复 3+等级×0.4 点生命值（冷却 30 回合，当前楼层每层至多 " + vampiricFangUsesPerFloor() + " 次）；治疗药水效果 -25%");
		} else if (t == LegendTalent.CRIT_ON_CRIT) {
			//暴上加暴（2026-11-04 新增）：常驻挂载（命中叠暴击率层数，离开楼层清零）
			Buff.affect(hero, CritStackBuff.class);
			GLog.p("暴上加暴：每次攻击命中怪物叠加 1% 暴击率，超过 100% 的溢出按 1:1 转为暴击倍率（至多 +25%）（离开楼层清零）");
		} else if (t == LegendTalent.BLOOD_ORB) {
			//血球（2026-11-04 新增）：常驻挂载（每层掉落计数）
			Buff.affect(hero, BloodOrbState.class);
			GLog.p("血球：击杀怪物掉落血色露珠，拾取后在 3 回合内恢复 5+8%已损生命值（每层至多 5 个）");
		} else if (t == LegendTalent.DRINK_BLOOD_SWORD) {
			//饮血剑（2026-11-04 新增）：常驻挂载（战斗计数）；第三参变体标记复用——50% 概率血宴变种
			BloodDrinkSwordState bs = Buff.affect(hero, BloodDrinkSwordState.class);
			bs.variant = goatVariant;
			if (bs.variant) {
				GLog.p("饮血剑·血宴变种：治疗药水效能减半；接下来选择 1~2 件武器附魔吸血 15% 词条（吸血溢出转护盾）");
				//延迟一帧弹武器选择窗，避开天赋选择窗关闭同帧（同荆棘护甲口径）
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						startBloodSwordWeaponSelect(Dungeon.hero);
					}
				});
			} else {
				GLog.p("饮血剑：进入新楼层的前 4 场战斗，每场战斗的首次攻击恢复 2+[10%最小攻击力] 的血量，满血转护盾");
			}
		} else if (t == LegendTalent.VOID_CHEST) {
			GLog.p("虚空宝箱：敌人死于虚空时，在你附近生成黑暗宝箱，每层至多 2 个");
		} else if (t == LegendTalent.TERRAIN_KILL) {
			//地形杀：无即时效果（推落击杀时触发，见 Chasm.mobFall）
			GLog.p("地形杀：将单位推入悬崖击杀后，恢复 25 点血量并获得增伤/减伤");
		} else if (t == LegendTalent.HEARTSTEEL) {
			//心之钢：常驻挂载层数图标
			Buff.affect(hero, HeartsteelBuff.class);
			GLog.p("心之钢：击杀叠层，每 8 层下次近战/投掷命中造成额外伤害并永久增加最大生命值");
		} else if (t == LegendTalent.THORNS_ARMOR) {
			//荆棘护甲：延迟一帧弹二选一窗，避开选择窗关闭同帧
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					startThornsArmor(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.GREAT_MAGE_HAT) {
			//大魔法师之帽：延迟一帧进入选甲流程（有护甲->选择窗；无护甲->自动发放三阶护甲），力量固定随即生效
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					startGreatMageHat(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.XINHUA_DICTIONARY) {
			//新华字典（词条模式专属）：立即获得 1 本新华字典；击杀终结机器人额外 1 本（一次性，见 onBossKilled）
			XinhuaDictionary dict = new XinhuaDictionary();
			dict.quantity(1);
			if (dict.collect()){
				GLog.p("新华字典：获得 1 本新华字典");
			} else {
				Dungeon.level.drop(dict, hero.pos).sprite.drop();
				GLog.w("新华字典：背包已满，新华字典掉落在地面");
			}
			Buff.affect(hero, XinhuaDictBossBonus.class);
			GLog.p("新华字典：击杀终结机器人时额外获得 1 本（仅一次）");
		} else if (t == LegendTalent.AFFIX_ADD) {
			//词缀添加（词条模式专属）：延迟一帧进入"选择 1 件可加词缀物品"流程，避开选择窗关闭同帧
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					startAffixAdd(Dungeon.hero);
				}
			});
		} else if (t == LegendTalent.REALITY_ALTER) {
			//修改现实（词条模式专属，仅第2次选择）：战斗中把手中无等级近战武器的等级临时提升（见 RealityAlterTracker）
			Buff.affect(hero, RealityAlterTracker.class);
			GLog.p("修改现实：战斗中，你手中无等级的近战武器等级临时提升为背包中最高等级近战武器的等级（成长型武器不计入）");
		} else if (t == LegendTalent.LUCKY_STAR) {
			//福星（2026-10-16）：创建福星层数栈并立即绑定当前楼层（防中途获得天赋时记账错位，同黑暗收割口径）
			LuckyStarStacks stacks = Buff.affect(hero, LuckyStarStacks.class);
			stacks.onNewFloor(Dungeon.depth);
			GLog.p("福星：击杀敌人叠加福星层数，每 100/500/1500/2500 层可选择继续或收菜，4000 层自动收菜");
		} else if (t == LegendTalent.RAISE_STAKES) {
			//加码：立刻叠加 100 层福星层数（受每层上限约束；同时把每层上限提升至 280）
			LuckyStarStacks stacks = Buff.affect(hero, LuckyStarStacks.class);
			stacks.onNewFloor(Dungeon.depth);
			int added = stacks.addLayers(100);
			GLog.p("加码：福星层数 +" + added + "，每层上限提升至 " + LuckyStarStacks.MAX_FLOOR_STACKS_RAISE
					+ "（共 " + stacks.stacks() + "）");
			maybeShowLuckyStarWindow(hero, stacks);
		} else if (t == LegendTalent.FORTUNE_ARRIVES) {
			//福气临门（2026-10-16）：无即时效果（加伤结算在 LuckyStarSword.min()/max()）
			GLog.p("福气临门：手持福星剑时，最小/最大伤害随福星层数提升");
		} else if (t == LegendTalent.DOUBLE_TROUBLE) {
			//双重麻烦（2026-11-01）：无即时效果（加成结算在 KindOfWeapon.min()/max() 与 Armor.DRMin()/DRMax()）
			GLog.p("双重麻烦：背包里有与已装备武器/防具相同的装备时，这两件装备同时提升攻击力/抵挡值");
		} else if (t == LegendTalent.RETURN_TO_ORIGIN) {
			//回本溯源（2026-11-09）：第 2/3 次选择时延迟一帧弹出选装备窗（避开天赋选择窗关闭同帧）
			if (isSecondOrThirdTalentSelection()) {
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						startReturnToOriginSelect(Dungeon.hero);
					}
				});
				GLog.p("回本溯源：请选择 1 件 3 阶及以下的装备（1~2 阶 +3 级，3 阶 +2 级）");
			} else {
				GLog.p("回本溯源：进入新楼层时，随机使一件已装备的3阶及以下非成长类武器或护甲提升1级");
			}
		} else if (t == LegendTalent.PANLONG_DECREE) {
			//盘龙决（2026-11-09）：非决斗家也需要充能条，这里统一挂载 Charger（初始 2 层）
			Buff.affect(hero, MeleeWeapon.Charger.class);
			GLog.p("盘龙决：装备没有武技的近战武器时，该武器获得武技「盘龙决」（初始充能 2 层）");
		} else if (t == LegendTalent.SOLO_LEVELING) {
			//我独自升级（2026-11-19）：第 1 次选择选武器；第 3 次选择清除背包武器
			boolean firstSelection = Dungeon.depth == (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) ? 1 : 2);
			if (firstSelection) {
				SoloLevelingTracker tracker = SoloLevelingTracker.create(hero, SoloLevelingTracker.Mode.FIRST);
				GLog.p("我独自升级：请选择 1 件近战武器或特殊武器");
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						com.shatteredpixel.shatteredpixeldungeon.windows.WndSoloLevelingWeapon.show(Dungeon.hero);
					}
				});
			} else {
				SoloLevelingTracker tracker = SoloLevelingTracker.create(hero, SoloLevelingTracker.Mode.THIRD);
				tracker.weapon = null;
				tracker.clearBackpackWeapons(hero);
				GLog.p("我独自升级：背包中的近战/特殊武器已清除，每 3 件使武器槽武器 +1 级");
			}
		} else if (t == LegendTalent.KARATE_SPIRIT) {
			//空手道精神（2026-11-19）：连续无武器楼层计数已在 onFloorDescend/装备钩子维护
			KarateSpiritTracker.ensure(hero);
			GLog.p("空手道精神：空手伤害 +15%，获得主动技能「饥渴难耐」「给我砸」（秘术冲拳现在可被选中）");
		} else if (t == LegendTalent.MIND_FIST) {
			//悟心之拳（2026-11-19）：延迟一帧弹出 4 选 1 领悟窗
			MindFistTracker tracker = Buff.affect(hero, MindFistTracker.class);
			GLog.p("悟心之拳：请选择 1 项领悟");
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					showMindFistInsightSelection(Dungeon.hero);
				}
			});
		}
	}

	/**
	 * 传说天赋「赌徒」/惊喜种子「大奖」的完整演出入口。
	 * 金币数额需由调用方先经金币增幅词条结算（AffixStats.applyGoldGain）后传入，
	 * 地牢内由演出分批入账，炼金等没有地牢演出的场景直接入账。
	 */
	public static void playJackpot( int goldAmount ){
		if (goldAmount <= 0) return;
		if (Game.scene() instanceof GameScene) {
			GameScene.flash( 0xFFFFFF );
			com.watabou.noosa.Camera.main.shake( 6f, 0.4f );
			GameScene.showJackpot( goldAmount );
		} else {
			Dungeon.gold += goldAmount;
		}
		GLog.p( "大奖！！！" + goldAmount + " 金币！" );
	}

	/** 统一受伤钩子：英雄受到敌方单位攻击并实际掉血后触发（陷阱/毒/流血/坠落等非单位来源不触发）。
	 *  承载：余震触发、生命之泉检查、帐篷计数重置。 */
	public static void onHeroDamaged(Hero hero, int effectiveDamage, Object src) {
		if (hero == null || !hero.isAlive() || effectiveDamage <= 0) return;
		//触发限定：伤害来源必须是敌方单位（陷阱/毒/流血/坠落/饥饿等不触发）
		if (!(src instanceof Char) || src == hero) return;
		if (((Char) src).alignment != Char.Alignment.ENEMY) return;

		//余震：进入待释放状态（防御提升 50%，下回合反击）
		if (Dungeon.hasLegendTalent(LegendTalent.AFTERSHOCK)) {
			AftershockCharge aftershock = hero.buff(AftershockCharge.class);
			if (aftershock != null) aftershock.onDamaged();
		}

		//微型帐篷：受到单位伤害，休息计数清零（午夜惊魂挑战下同样生效）
		if (Dungeon.hasLegendTalent(LegendTalent.MINI_TENT)
				|| Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.MIDNIGHT_HORROR)) {
			TentRestTracker tent = hero.buff(TentRestTracker.class);
			if (tent != null) tent.onDamaged();
		}

		//生命之泉：生命值低于 25% 时自动触发饮用生命药水效果（冷却 2 个新楼层）
		//护盾拦截（濒死反击护盾封锁治疗）时不触发、不进冷却
		if (Dungeon.hasLegendTalent(LegendTalent.LIFE_SPRING)
				&& hero.HP * 4 < hero.HT
				&& hero.buff(LifeSpringCooldown.class) == null
				&& !DyingCounterShield.healingBlocked(hero)) {
			PotionOfHealing.cure(hero);
			//2026-10-30 玩家口径：恐药/荒芜挑战下生命之泉仍可治疗，但只恢复原本一半数值（不走药水的恐药惩罚）
			if (Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HEALING)
					|| Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM)) {
				int healAmt = Math.round((0.8f * hero.HT + 14) * 0.5f);
				healAmt = Math.round(healAmt * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionMultiplier());
				Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing.class)
						.setHeal(healAmt, 0.25f, 0, true);
			} else {
				PotionOfHealing.heal(hero);
			}
			Buff.affect(hero, LifeSpringCooldown.class).reset();
			GLog.p("生命之泉：生命值过低，自动触发饮用生命药水效果");
		}
	}

	/** 英雄跳过/休息 1 回合：微型帐篷计数 +1（等待走 Hero.rest，长按休息走 Hero.act 的 resting 分支）。 */
	public static void onHeroRestTurn(Hero hero) {
		if (hero == null) return;
		//午夜惊魂挑战（2026-11-03）：挑战开启时微型帐篷效果全局生效，无需天赋（首次休整时自动挂载同一追踪器）
		boolean byChallenge = Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.MIDNIGHT_HORROR);
		if (!Dungeon.hasLegendTalent(LegendTalent.MINI_TENT) && !byChallenge) return;
		TentRestTracker tent = hero.buff(TentRestTracker.class);
		if (tent == null && byChallenge && !Dungeon.hasLegendTalent(LegendTalent.MINI_TENT)){
			tent = Buff.affect(hero, TentRestTracker.class);
		}
		if (tent != null) tent.onRestTurn();
	}

	/** 饥饿伤害钩子：极度饥饿掉血会打断微型帐篷计数（非单位来源，不走 onHeroDamaged）。 */
	public static void onStarvationDamage(Hero hero) {
		if (hero == null) return;
		//午夜惊魂挑战（2026-11-03）：挑战开启时同样被打断（规则与微型帐篷一致）
		if (!Dungeon.hasLegendTalent(LegendTalent.MINI_TENT)
				&& !Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.MIDNIGHT_HORROR)) return;
		TentRestTracker tent = hero.buff(TentRestTracker.class);
		if (tent != null && tent.restTurns() > 0) {
			tent.onDamaged();
			GLog.n("饥饿伤害打断了帐篷休整");
		}
	}

	/**
	 * 牢笼：非 BOSS 敌方单位首次攻击命中英雄时，将其禁锢 7 回合（2026-11-14 用户口径：4->7）。
	 * 禁锢期间：无法移动（缠绕）、防御值归零（Mob.defenseSkill 钩子）、无法释放主动技能
	 * （Char.attack 非相邻攻击拦截）；若其在禁锢期间死亡，剩余效果转移到 4 格内最近可见的
	 * 非 BOSS 敌人身上（见 cageTransferOnDeath）。每个单位仅触发一次。
	 */
	public static void onEnemyAttackHitHero(Char enemy, Hero hero) {
		if (enemy == null || hero == null) return;
		if (!(enemy instanceof Mob) || enemy.alignment != Char.Alignment.ENEMY) return;
		if (Char.hasProp(enemy, Char.Property.BOSS)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.CAGE)) return;
		CageTracker tracker = hero.buff(CageTracker.class);
		if (tracker == null || !tracker.isFirstHit(enemy.id())) return;
		tracker.markHit(enemy.id());
		//Roots.attachTo 对飞行单位返回 false（无法缠绕地面禁锢），affect 可能返回 null，必须判空
		CageBuff cage = Buff.affect(enemy, CageBuff.class, CAGE_TURNS);
		if (cage != null) {
			cage.turnsLeft = CAGE_TURNS;
			GLog.p("牢笼：命中你的敌人被牢笼禁锢 " + CAGE_TURNS + " 回合（无法移动、防御归零、无法释放主动技能）");
		}
	}

	/** 牢笼：禁锢持续回合数（2026-11-14 用户口径：4 -> 7）。 */
	public static final int CAGE_TURNS = 7;

	/** 牢笼：禁锢转移的搜索半径（格）。 */
	public static final int CAGE_TRANSFER_RANGE = 4;

	/**
	 * 牢笼缠绕 buff（2026-11-14 重做）：继承原版缠绕（无法移动），并附带牢笼特有效果：
	 * 防御值归零、无法释放主动技能（非相邻攻击取消）、死亡时剩余效果转移。
	 * turnsLeft 记录剩余禁锢回合（死亡转移的时长口径），随 buff 存档持久化。
	 */
	public static class CageBuff extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots {

		/** 剩余禁锢回合（死亡转移用）。 */
		public int turnsLeft = 0;

		@Override
		public boolean act() {
			turnsLeft = Math.max( 0, turnsLeft - 1 );
			return super.act();
		}

		private static final String TURNS_LEFT = "cage_turns_left";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS_LEFT, turnsLeft );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turnsLeft = bundle.getInt( TURNS_LEFT );
		}

		@Override
		public String toString() {
			return "牢笼";
		}

		@Override
		public String desc() {
			return "被牢笼缠绕禁锢：无法移动，防御值归零，无法释放主动技能。";
		}
	}

	/**
	 * 牢笼：被缠绕的单位死亡时，把剩余禁锢效果转移到 4 格内最近可见的非 BOSS 敌人身上
	 * （2026-11-14 用户口径）。由 Mob.die 统一挂点调用。转移效果与原牢笼一致
	 * （剩余缠绕 + 防御归零 + 无法释放主动技能）。
	 */
	public static void cageTransferOnDeath( Mob dead ) {
		if (dead == null || Dungeon.level == null) return;
		if (dead.alignment != Char.Alignment.ENEMY) return;
		CageBuff cage = dead.buff( CageBuff.class );
		if (cage == null || cage.turnsLeft <= 0) return;

		int left = cage.turnsLeft;
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || m == dead || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( m, Char.Property.BOSS )) continue;
			if (Char.hasProp( m, Char.Property.BUILDING )) continue;
			//可见性：英雄视野内（Dungeon.level.heroFOV 为英雄视野数组）
			if (Dungeon.level.heroFOV == null
					|| m.pos < 0 || m.pos >= Dungeon.level.heroFOV.length
					|| !Dungeon.level.heroFOV[m.pos]) continue;
			int d = Dungeon.level.distance( dead.pos, m.pos );
			if (d <= CAGE_TRANSFER_RANGE && d < bestDist) {
				best = m;
				bestDist = d;
			}
		}
		if (best == null) return;

		CageBuff nc = Buff.affect( best, CageBuff.class, left );
		nc.turnsLeft = left;
		GLog.p( "牢笼：禁锢效果转移到了附近的敌人身上（剩余 " + left + " 回合）" );
	}

	/** "立刻获得"经验的来源标记类：Hero.earnExp 对其不应用词条经验增幅（供 grantLevels 使用）。 */
	public static class LevelGrantExp{}

	// ==================== 变化：随机嬗变背包与装备栏中的装备 ====================

	/** 背包与装备栏中可嬗变装备的数量（用于判断"变化"天赋是否可刷新）。 */
	public static int countTransmutableEquipment() {
		return collectTransmutable().size();
	}

	/** 收集背包与装备栏中所有可嬗变的装备。 */
	private static ArrayList<Item> collectTransmutable() {
		ArrayList<Item> list = new ArrayList<>();
		if (Dungeon.hero == null) return list;
		Belongings b = Dungeon.hero.belongings;
		for (Item it : b.backpack.items) {
			if (isTransmutable(it)) list.add(it);
		}
		if (b.weapon != null && isTransmutable(b.weapon)) list.add(b.weapon);
		if (b.secondWep != null && isTransmutable(b.secondWep)) list.add(b.secondWep);
		if (b.armor != null && isTransmutable(b.armor)) list.add(b.armor);
		if (b.artifact != null && isTransmutable(b.artifact)) list.add(b.artifact);
		if (b.ring != null && isTransmutable(b.ring)) list.add(b.ring);
		if (b.misc != null && isTransmutable(b.misc)) list.add(b.misc);
		return list;
	}

	// ==================== 传说天赋出现条件：宠物 / 装备统计 / 帐篷 ====================

	/** 是否有宠物：拥有过（含待复活记忆）或场上有存活宠物。 */
	public static boolean hasPet() {
		if (Dungeon.hero == null) return false;
		if (Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeMemory.class) != null){
			return true;
		}
		if (Dungeon.level != null){
			for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
				if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime && m.isAlive()){
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * 该职业是否自带"主动释放的天赋技"（亡灵术士/狂热信徒/决斗家/元素精灵/剑仙）——秘术冲拳的出现条件。
	 * 只看职业，不看是否已经点出对应天赋（2026-10-30 口径）。
	 */
	public static boolean classHasActiveTalent() {
		if (Dungeon.hero == null) return false;
		//空手道精神：传说天赋自带两个主动技能 ⇒ 不是该职业也能刷出「秘术冲拳」（2026-11-20）
		if (Dungeon.hasLegendTalent( LegendTalent.KARATE_SPIRIT )) return true;
		HeroClass c = Dungeon.hero.heroClass;
		return c == HeroClass.NECROMANCER
				|| c == HeroClass.ZEALOT
				|| c == HeroClass.DUELIST
				|| c == HeroClass.ELEMENTAL_ELF
				|| c == HeroClass.JIANXIAN
				//机关师·机甲驾驶员（2026-11-27）：机甲技能视作天赋主动技，职业恒定可刷出秘术冲拳
				|| (c == HeroClass.ENGINEER
					&& Dungeon.hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ENGINEER_MECHANIC)
				//强化石·战士方向A【持盾勇士】：即兴投掷被改造为主动技「不灭之盾」⇒ 秘术冲拳可刷出（斩将先锋/未选方向不出）
				|| (c == HeroClass.WARRIOR
					&& Dungeon.hero.stoneDirection == com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.DIR_A);
	}

	// ==================== 秘术冲拳：命中削减主动技能剩余冷却 ====================

	//同一回合内的触发计数（"1回合多段"时后续每次递减 5 个百分点）
	private static int rushTurn = Integer.MIN_VALUE;
	private static int rushCountThisTurn = 0;

	/**
	 * 秘术冲拳：每次命中减少英雄拥有的每个主动技能 12% 的"剩余"冷却。
	 * 同一回合内重复触发时，后续每次递减 5 个百分点：12% -> 7% -> 2% -> 0（第 4 次起不再削减）。
	 */
	public static void arcaneRushOnHit( Hero hero ) {
		//2026-11-20 玩家口径：空手道精神只负责"让秘术冲拳能出现/可触发"，不再自带秘术冲拳效果。
		//只有真正选了「秘术冲拳」的英雄才削减冷却。
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.ARCANE_RUSH )) return;

		int now = (int)Actor.now();
		if (now != rushTurn) {
			rushTurn = now;
			rushCountThisTurn = 0;
		}
		float pct = 0.12f - 0.05f * rushCountThisTurn;
		rushCountThisTurn++;
		if (pct <= 0f) return;

		reduceAllActiveCooldowns( hero, pct );
	}

	/** 按"剩余冷却的百分比"削减英雄拥有的所有主动技能冷却。 */
	private static void reduceAllActiveCooldowns( Hero hero, float pct ) {
		if (hero == null || pct <= 0f) return;

		//暗影步（亡灵术士）：整数剩余冷却
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep ss =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep.class );
		if (ss != null && ss.cooldownTurns() > 0) {
			int reduce = Math.max( 1, Math.round( ss.cooldownTurns() * pct ) );
			ss.reduceCooldown( reduce );
		}

		//快速转移（狂热信徒）
		com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkCooldown blink =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkCooldown.class );
		reduceFlavourCooldown( blink, pct );

		//防守反击·格挡（剑术大师）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff parry =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff.class );
		reduceFlavourCooldown( parry, pct );

		//精灵飞行（元素精灵）
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ElfFlightCooldown flight =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ElfFlightCooldown.class );
		reduceFlavourCooldown( flight, pct );

		//剑仙主动技：净心 / 踏空斩 / 剑阵 / 踏剑而行（都是 FlavourBuff 回合冷却）
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.CalmMindCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.StepSlashCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.FormationCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.RideSwordCooldown.class ), pct );

		//强化石·战士方向A【持盾勇士】：不灭之盾（即兴投掷被改造的主动技）
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent
				.ImmortalShieldCooldown.class ), pct );

		//恶魔法师·邪恶碎片：3×3 魔法阵冷却
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mage
				.EvilMageFuncs.MagicCircleCooldown.class ), pct );

		//空手道精神·饥渴难耐 / 给我砸（2026-11-20：空手道精神不再自带秘术冲拳，
		//但选了「秘术冲拳」后这两个主动技也纳入削减范围）
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend
				.KarateSkills.KarateThirstCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend
				.KarateSkills.KarateSlamCooldown.class ), pct );

		//机关师·机甲驾驶员（2026-11-27 更新）：相位斩 / 集束火箭 / 毁灭弹幕 / 假·地球上投 / 轨道炮。
		//机甲变身冷却 450 回合免疫秘术冲拳百分比削减（用户确认口径）；冰霜法典仍可削减。
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
				.MechaSkills.PhaseSlashCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
				.MechaSkills.OrbitalCannonCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
				.MechaSkills.ClusterRocketCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
				.MechaSkills.DoomBarrageCooldown.class ), pct );
		reduceFlavourCooldown( hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
				.MechaSkills.EarthThrowCooldown.class ), pct );

		//变怪物挑战（2026-12-01 修复）：怪物技能书的主动技能冷却同样受秘术冲拳削减；
		//非本挑战/未变形时 MobFormTracker 内建门槛直接返回。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
				.reduceAllCooldowns( hero, pct );
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
				.reduceCooldowns( hero, pct );
	}

	/** 通用：削减 FlavourBuff 型冷却的剩余回合（按比例），减到 0 立即移除。 */
	private static void reduceFlavourCooldown( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff cd, float pct ) {
		if (cd == null) return;
		float left = cd.visualcooldown();
		if (left <= 0f) return;
		cd.reduceCooldownBy( left * pct );
	}

	/**
	 * 冰霜法典：把英雄当前"正在冷却"的每个主动技能剩余冷却各减少 turns 回合（减到 0 立即结束）。
	 * 与 reduceAllActiveCooldowns（按剩余百分比）不同，这里按固定回合数削减；找不到实例直接跳过。
	 */
	public static void reduceAllActiveCooldownsBy( Hero hero, int turns ) {
		if (hero == null || turns <= 0) return;

		//暗影步（亡灵术士）：整数剩余冷却
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep ss =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep.class );
		if (ss != null && ss.cooldownTurns() > 0) {
			ss.reduceCooldown( Math.min( turns, ss.cooldownTurns() ) );
		}

		//快速转移（狂热信徒）
		com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkCooldown blink =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkCooldown.class );
		if (blink != null) {
			float left = blink.visualcooldown();
			if (left > 0f) blink.reduceCooldownBy( Math.min( turns, left ) );
		}

		//防守反击·格挡（剑术大师）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff parry =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff.class );
		if (parry != null) {
			float left = parry.visualcooldown();
			if (left > 0f) {
				float cut = Math.min( turns, left );
				parry.reduceCooldownBy( cut );
				//图标渐隐以 totalCooldown 为分母，同步削减保持比例一致（不计入玩法，仅表现）
				parry.totalCooldown = Math.max( 1f, parry.totalCooldown - cut );
			}
		}

		//精灵飞行（元素精灵）
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ElfFlightCooldown flight =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.ElfFlightCooldown.class );
		if (flight != null) {
			float left = flight.visualcooldown();
			if (left > 0f) flight.reduceCooldownBy( Math.min( turns, left ) );
		}

		//强化石·战士方向A【持盾勇士】：不灭之盾（即兴投掷被改造的主动技）
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ImmortalShieldCooldown shield =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.ImmortalShieldCooldown.class );
		if (shield != null) {
			float left = shield.visualcooldown();
			if (left > 0f) shield.reduceCooldownBy( Math.min( turns, left ) );
		}

		//恶魔法师·邪恶碎片：3×3 魔法阵冷却
		com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.MagicCircleCooldown circle =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mage
						.EvilMageFuncs.MagicCircleCooldown.class );
		if (circle != null) {
			float left = circle.visualcooldown();
			if (left > 0f) circle.reduceCooldownBy( Math.min( turns, left ) );
		}

		//机关师·机甲驾驶员（2026-11-27）：机甲变身 + 四项机甲技能冷却
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.TransformCooldown mechaCd =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.TransformCooldown.class );
		if (mechaCd != null) {
			float left = mechaCd.visualcooldown();
			if (left > 0f) mechaCd.reduceCooldownBy( Math.min( turns, left ) );
		}
		reduceMechaSkillCooldownsBy( hero, turns );

		//变怪物挑战（2026-12-01）：冰霜法典的固定回合削减同样作用于怪物技能书主动技能。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
				.reduceAllCooldownsBy( hero, turns );
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
				.reduceCooldownsBy( hero, turns );
	}

	/** 机甲技能冷却的固定回合数削减（冰霜法典口径；秘术冲拳百分比削减走 reduceAllActiveCooldowns）。 */
	private static void reduceMechaSkillCooldownsBy( Hero hero, int turns ) {
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.PhaseSlashCooldown phase =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.PhaseSlashCooldown.class );
		if (phase != null) {
			float left = phase.visualcooldown();
			if (left > 0f) phase.reduceCooldownBy( Math.min( turns, left ) );
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.ClusterRocketCooldown rocket =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.ClusterRocketCooldown.class );
		if (rocket != null) {
			float left = rocket.visualcooldown();
			if (left > 0f) rocket.reduceCooldownBy( Math.min( turns, left ) );
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.DoomBarrageCooldown doom =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.DoomBarrageCooldown.class );
		if (doom != null) {
			float left = doom.visualcooldown();
			if (left > 0f) doom.reduceCooldownBy( Math.min( turns, left ) );
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.EarthThrowCooldown throwCd =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.EarthThrowCooldown.class );
		if (throwCd != null) {
			float left = throwCd.visualcooldown();
			if (left > 0f) throwCd.reduceCooldownBy( Math.min( turns, left ) );
		}
		//轨道炮（2026-11-27 机甲装甲主动技体系：机甲技能，冰霜法典可削减）
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.OrbitalCannonCooldown orbital =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.OrbitalCannonCooldown.class );
		if (orbital != null) {
			float left = orbital.visualcooldown();
			if (left > 0f) orbital.reduceCooldownBy( Math.min( turns, left ) );
		}
	}

	/** 背包与装备栏中的全部物品（用于天赋出现条件的装备统计）。 */
	private static ArrayList<Item> collectOwnedEquipment() {
		ArrayList<Item> list = new ArrayList<>();
		if (Dungeon.hero == null) return list;
		Belongings b = Dungeon.hero.belongings;
		for (Item it : b.backpack.items) list.add(it);
		if (b.weapon != null) list.add(b.weapon);
		if (b.secondWep != null) list.add(b.secondWep);
		if (b.armor != null) list.add(b.armor);
		if (b.artifact != null) list.add(b.artifact);
		if (b.ring != null) list.add(b.ring);
		if (b.misc != null) list.add(b.misc);
		return list;
	}

	/** 可升级且等级低于 5 的装备数量（微型锻炉天赋出现条件：不足 2 件不出现）。 */
	public static int countUpgradableUnder5() {
		int count = 0;
		for (Item it : collectOwnedEquipment()) {
			if (it.isUpgradable() && it.level() < 5) count++;
		}
		return count;
	}

	/** 可销毁的武器/护甲数量（变废为宝天赋出现条件：不足 3 件不出现）。 */
	public static int countDestroyable() {
		int count = 0;
		for (Item it : collectOwnedEquipment()) {
			//与变废为宝选择器的可选范围保持一致（近战/投掷/护甲且可升级）
			if (isDestroyable(it)) count++;
		}
		return count;
	}

	/** 帐篷休整满：恢复全部生命值；被濒死反击护盾封锁治疗时返回 false（推迟治疗）。 */
	public static boolean tryTentFullHeal(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero) {
		if (hero == null) return true;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield.healingBlocked(hero)){
			return false;
		}
		int healed = hero.HT - hero.HP;
		if (healed > 0){
			hero.HP = hero.HT;
			if (hero.sprite != null){
				hero.sprite.showStatus(
						com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + healed);
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p("帐篷休整完成：生命值已完全恢复");
		//微型帐篷（2026-11-14 新增）：休整完成后尝试发起武器升级选择（每局至多 3 次，见 Dungeon.tentUpgradeUsesLeft）
		offerTentWeaponUpgrade(hero);
		return true;
	}

	// -------- 微型帐篷：休整完成后选择武器提升 1 级（2026-11-14 新增） --------

	/** 微型帐篷武器升级条件：4 阶以下（阶数 ≤4）且 2 级以下（升级等级 ≤2）的近战武器。 */
	private static boolean tentUpgradeSelectable( Item item ) {
		return item instanceof MeleeWeapon
				&& ((MeleeWeapon) item).tier <= 4
				&& item.level() <= 2;
	}

	/** 微型帐篷：休整完成回满血后，若本局剩余次数>0 且存在可选武器，弹选择窗为 1 件武器 +1 级。 */
	public static void offerTentWeaponUpgrade( Hero hero ) {
		if (hero == null || !hero.isAlive()) return;
		if (Dungeon.tentUpgradeUsesLeft <= 0) return;

		//无可选武器时直接跳过（不弹窗，不消耗次数）
		boolean hasCandidate = false;
		for (Item it : hero.belongings.backpack.items) {
			if (tentUpgradeSelectable( it )) { hasCandidate = true; break; }
		}
		if (!hasCandidate
				&& tentUpgradeSelectable( hero.belongings.weapon )) {
			hasCandidate = true;
		}
		if (!hasCandidate
				&& hero.belongings.secondWep != null
				&& tentUpgradeSelectable( hero.belongings.secondWep )) {
			hasCandidate = true;
		}
		if (!hasCandidate) return;

		//延迟一帧弹窗，避开休整结算同帧（同荆棘护甲/饮血剑口径）
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.selectItem( new TentWeaponUpgradeSelector( Dungeon.hero ) );
			}
		} );
	}

	/** 微型帐篷武器选择器：单选 1 件符合条件的武器，选中即结算 +1 级；取消不消耗次数。 */
	private static class TentWeaponUpgradeSelector extends WndBag.ItemSelector {

		private final Hero hero;

		TentWeaponUpgradeSelector( Hero hero ) {
			this.hero = hero;
		}

		@Override
		public String textPrompt() {
			return "微型帐篷：选择 1 件 4 阶以下且 2 级以下的武器提升 1 级（本局剩余 "
					+ Dungeon.tentUpgradeUsesLeft + " 次）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return tentUpgradeSelectable( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) return; //取消：放弃，不消耗次数
			completeTentWeaponUpgrade( hero, item );
		}
	}

	/** 微型帐篷武器升级结算：条件复验 + 次数扣减 + 升级（好附魔保留，同微型锻炉口径）。 */
	private static void completeTentWeaponUpgrade( Hero hero, Item item ) {
		if (hero == null || !hero.belongings.contains( item )) return;
		if (!tentUpgradeSelectable( item )) return;
		if (Dungeon.tentUpgradeUsesLeft <= 0) return;

		Dungeon.tentUpgradeUsesLeft--;
		Weapon w = (Weapon) item;
		if (w.hasGoodEnchant()) {
			w.upgrade( true );
		} else {
			w.upgrade();
		}
		Item.updateQuickslot();
		GLog.p( "微型帐篷：已为 " + w.name() + " 提升 1 级（本局剩余 " + Dungeon.tentUpgradeUsesLeft + " 次）" );
	}

	private static boolean isTransmutable(Item item) {
		if (item instanceof MagesStaff) return false; //法师专属法杖不参与
		//仪式匕首/黑暗法杖：职业任务专属装备，禁止被"变化"嬗变（用户设定 2026-10-13）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff) return false;
		if (item instanceof MeleeWeapon) return true;
		if (item instanceof MissileWeapon) return !(item instanceof Dart);
		if (item instanceof Armor) return true;
		//融合戒指（巨魔锻造师"戒指融合"的合成产物）：不可嬗变（新增设定 2026-10-15）
		if (item instanceof Ring) return !com.shatteredpixel.shatteredpixeldungeon.items.rings.FusionRing.isFused((Ring) item);
		if (item instanceof Artifact) return !item.unique;
		if (item instanceof Trinket) return true;
		if (item instanceof Wand) return true;
		return false;
	}

	/** 随机抽取一个卷轴（已实例化）；allowUpgrade=false 时排除升级卷轴。 */
	private static Scroll randomScroll(boolean allowUpgrade) {
		ArrayList<Class<?>> pool = new ArrayList<>();
		for (Class<?> cl : Generator.Category.SCROLL.classes) {
			if (!allowUpgrade && cl == ScrollOfUpgrade.class) continue;
			pool.add(cl);
		}
		return (Scroll) Reflection.newInstance(pool.get(Random.Int(pool.size())));
	}

	/** 直接把所有原版卷轴类写入鉴定表，覆盖没有实例在背包中的卷轴。 */
	private static void identifyAllScrolls() {
		int knownBefore = Scroll.getKnown().size();
		for (Class<?> cl : Generator.Category.SCROLL.classes) {
			Scroll scroll = (Scroll) Reflection.newInstance(cl);
			scroll.identify();
		}
		int gained = Math.max(0, Scroll.getKnown().size() - knownBefore);
		GLog.p("卷轴鉴定：已解锁 " + gained + " 种卷轴");
	}

	/** 再生种子选中效果：先给 3 个随机种子，再把背包内所有种子堆数量翻倍。 */
	private static void grantRegrowingSeeds( Hero hero ) {
		if (hero == null) return;
		for (int i = 0; i < 3; i++) {
			Item seed = Generator.random( Generator.Category.SEED );
			if (seed == null) continue;
			if (!seed.collect( hero.belongings.backpack )) {
				Dungeon.level.drop( seed, hero.pos ).sprite.drop( hero.pos );
			}
		}
		for (Item item : hero.belongings.backpack.items) {
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed) {
				item.quantity( item.quantity() * 2 );
			}
		}
		GLog.p("再生种子：随机获得 3 个种子，背包内种子数量已翻倍");
	}

	/** 触发"变化"：随机嬗变 2 件装备（仅 1 件时只变 1 件），按当前阶段扣除最大生命值。 */
	private static void onChangeTaken(Hero hero) {
		ArrayList<Item> pool = collectTransmutable();
		if (pool.isEmpty()) return; //池已保证至少 1 件，此处仅防御

		//阶段：第 1 章(1~5层)=1、第 2 章(6~10层)=2、第 11 层及以后=3
		//（天赋在第 2/7/16 层选择，分别对应三个阶段）
		int phase = Math.min(3, Math.max(1, (Dungeon.depth - 1) / 5 + 1));
		int maxTier = phase + 2; //嬗变结果上限：3/4/5 阶

		int count = Math.min(pool.size(), 2);
		StringBuilder msg = new StringBuilder();
		for (int i = 0; i < count; i++) {
			Item it = pool.remove(Random.Int(pool.size()));
			String oldName = it.name();
			Item result = transmuteItem(it, maxTier);
			String newName = (result != null) ? result.name() : oldName;
			if (result != null && result != it) {
				//力量需求调整为你当前的力量值，保证嬗变后的装备可正常使用
				applyTransmuteSTR(result, hero);
				replaceItem(hero, it, result);
			}
			msg.append(oldName).append("->").append(newName).append("，");
		}
		if (msg.length() > 0) msg.setLength(msg.length() - 1);

		//扣除最大生命值：按阶段固定 5/10/15（可用装备仅 1 件时同样按阶段扣除）
		int loss = phase * 5;
		hero.HTBoost -= loss;
		hero.updateHT(false);

		GLog.p("装备产生了神奇的变化" + msg + "，你失去了 " + loss + " 点最大生命值");
	}

	/** 嬗变结果的力量需求对齐当前英雄力量值（武器/护甲专用）。 */
	private static void applyTransmuteSTR(Item item, Hero hero) {
		if (item instanceof Weapon) {
			((Weapon) item).forcedSTR = hero.STR();
		} else if (item instanceof Armor) {
			((Armor) item).forcedSTR = hero.STR();
		}
	}

	/** 种子固定的嬗变：同类装备间转换（武器->武器、护甲->护甲等），结果由地图种子决定，同一局固定。 */
	private static Item transmuteItem(Item item, int maxTier) {
		Random.pushGenerator(Dungeon.seed ^ item.getClass().hashCode());
		try {
			if (item instanceof MeleeWeapon) {
				return changeMelee((MeleeWeapon) item, maxTier);
			} else if (item instanceof MissileWeapon) {
				return changeMissile((MissileWeapon) item, maxTier);
			} else if (item instanceof Armor) {
				return changeArmor((Armor) item, maxTier);
			} else if (item instanceof Ring) {
				return changeRing((Ring) item);
			} else if (item instanceof Artifact) {
				return changeArtifact((Artifact) item);
			} else if (item instanceof Trinket) {
				return changeTrinket((Trinket) item);
			} else if (item instanceof Wand) {
				return changeWand((Wand) item);
			}
			return null;
		} finally {
			Random.popGenerator();
		}
	}

	//近战武器：随机另一把近战武器（不超过 maxTier 阶），保留升级/附魔/诅咒状态
	private static MeleeWeapon changeMelee(MeleeWeapon w, int maxTier) {
		MeleeWeapon n;
		do {
			ArrayList<Class<?>> pool = allMeleeClasses(w.getClass(), maxTier);
			if (pool.isEmpty()) return null;
			n = (MeleeWeapon) Reflection.newInstance(pool.get(Random.Int(pool.size())));
		} while (Challenges.isItemBlocked(n));
		copyWeaponState(w, n);
		return n;
	}

	//投掷武器：随机另一把投掷武器（不超过 maxTier 阶）
	private static MissileWeapon changeMissile(MissileWeapon w, int maxTier) {
		MissileWeapon n;
		do {
			ArrayList<Class<?>> pool = allMissileClasses(w.getClass(), maxTier);
			if (pool.isEmpty()) return null;
			n = (MissileWeapon) Reflection.newInstance(pool.get(Random.Int(pool.size())));
		} while (Challenges.isItemBlocked(n) || (n instanceof TippedDart && !(w instanceof TippedDart)));
		copyWeaponState(w, n);
		if (w.isUpgradable()) {
			//按100基准换算已损耐久并钳制：原武器带"投掷物额外耐久"时不会溢出到新武器上限之外
			((MissileWeapon) n).damage(Math.max(0f, 100f - w.durabilityLeft()));
			((MissileWeapon) n).repair(0f);
		}
		return n;
	}

	private static ArrayList<Class<?>> allMeleeClasses(Class<?> exclude, int maxTier) {
		ArrayList<Class<?>> all = new ArrayList<>();
		for (int tier = 0; tier < Math.min(maxTier, Generator.wepTiers.length); tier++) {
			Generator.Category c = Generator.wepTiers[tier];
			for (Class<?> cl : c.classes) {
				if (MeleeWeapon.class.isAssignableFrom(cl)
						&& cl != exclude
						&& cl != MagesStaff.class) {
					all.add(cl);
				}
			}
		}
		return all;
	}

	private static ArrayList<Class<?>> allMissileClasses(Class<?> exclude, int maxTier) {
		ArrayList<Class<?>> all = new ArrayList<>();
		for (int tier = 0; tier < Math.min(maxTier, Generator.misTiers.length); tier++) {
			Generator.Category c = Generator.misTiers[tier];
			for (Class<?> cl : c.classes) {
				if (MissileWeapon.class.isAssignableFrom(cl)
						&& cl != exclude
						&& cl != Dart.class
						&& cl != TippedDart.class) {
					all.add(cl);
				}
			}
		}
		return all;
	}

	//护甲：随机另一件护甲（不超过 maxTier 阶），保留等级/符文/诅咒状态
	//先等权随机阶层（1~maxTier），再从该阶层"普通+自定义"池按权重选择（空手道双甲权重降低，见 Generator.pickArmorClass），排除同类；
	//连续100次未命中（该阶层池仅剩同类或被挑战禁用）则放弃变化，防止死循环
	private static Armor changeArmor(Armor a, int maxTier) {
		//始祖不朽斗篷：不可变化（玩家口径 2026-10-17「也不会被嬗变」）。
		//它已融入血脉、无法脱下，被"变化"掉会造成装备槽语义混乱，故直接返回原甲。
		if (a instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.AncestorImmortalCloak) {
			return a;
		}
		for (int i = 0; i < 100; i++) {
			Armor n = (Armor) Reflection.newInstance( Generator.pickArmorClass( Random.Int( Math.min(maxTier, 5) ) ) );
			if (Challenges.isItemBlocked(n) || n.getClass() == a.getClass()) continue;
			n.level(a.trueLevel());
			n.levelKnown = a.levelKnown;
			n.cursedKnown = a.cursedKnown;
			n.cursed = a.cursed;
			n.glyph = a.glyph;
			return n;
		}
		return a;
	}

	//戒指：随机另一枚戒指，保留等级/诅咒状态
	private static Ring changeRing(Ring r) {
		Ring n;
		do {
			n = (Ring) Generator.randomUsingDefaults(Generator.Category.RING);
		} while (Challenges.isItemBlocked(n) || n.getClass() == r.getClass());
		n.level(r.trueLevel());
		n.levelKnown = r.levelKnown;
		n.cursedKnown = r.cursedKnown;
		n.cursed = r.cursed;
		return n;
	}

	//神器：随机另一个神器，保留升级/诅咒状态
	private static Artifact changeArtifact(Artifact a) {
		Artifact n;
		do {
			n = Generator.randomArtifact();
		} while (n != null && (Challenges.isItemBlocked(n) || n.getClass() == a.getClass()));
		if (n == null) return null;
		n.cursedKnown = a.cursedKnown;
		n.cursed = a.cursed;
		n.levelKnown = a.levelKnown;
		n.transferUpgrade(a.visiblyUpgraded());
		return n;
	}

	//饰品：随机另一个饰品，保留等级/诅咒状态
	private static Trinket changeTrinket(Trinket t) {
		Trinket n;
		do {
			n = (Trinket) Generator.random(Generator.Category.TRINKET);
		} while (Challenges.isItemBlocked(n) || n.getClass() == t.getClass());
		n.level(t.trueLevel());
		n.levelKnown = t.levelKnown;
		n.cursedKnown = t.cursedKnown;
		n.cursed = t.cursed;
		return n;
	}

	//法杖：随机另一根法杖，保留升级/充能/诅咒状态
	private static Wand changeWand(Wand w) {
		Wand n;
		do {
			n = (Wand) Generator.randomUsingDefaults(Generator.Category.WAND);
		} while (Challenges.isItemBlocked(n) || n.getClass() == w.getClass());
		n.level(w.trueLevel());
		n.levelKnown = w.levelKnown;
		n.curChargeKnown = w.curChargeKnown;
		n.cursedKnown = w.cursedKnown;
		n.cursed = w.cursed;
		n.curseInfusionBonus = w.curseInfusionBonus;
		n.resinBonus = w.resinBonus;
		n.curCharges = w.curCharges;
		n.updateLevel();
		return n;
	}

	//复制近战/投掷武器的升级、附魔、诅咒等状态到新武器
	private static void copyWeaponState(Weapon w, Weapon n) {
		n.level(0);
		n.quantity(w.quantity());
		//嬗变等级继承：成长之矛只继承一半等级（向下取整，新增设定 2026-10-11），其余武器全额
		int level = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear.transmuteInheritedLevel( w );
		if (level > 0) {
			n.upgrade(level);
		} else if (level < 0) {
			n.degrade(-level);
		}
		n.enchantment = w.enchantment;
		n.curseInfusionBonus = w.curseInfusionBonus;
		n.masteryPotionBonus = w.masteryPotionBonus;
		n.levelKnown = w.levelKnown;
		n.cursedKnown = w.cursedKnown;
		n.cursed = w.cursed;
		n.augment = w.augment;
		n.enchantHardened = w.enchantHardened;
	}

	/** 用新物品替换旧物品（支持背包与已装备两种位置，参考原版变化卷轴）。 */
	private static void replaceItem(Hero hero, Item oldItem, Item newItem) {
		if (oldItem.isEquipped(hero)) {
			int slot = Dungeon.quickslot.getSlot(oldItem);
			oldItem.cursed = false; //允许脱下
			if (oldItem instanceof KindOfWeapon && hero.belongings.secondWep == oldItem) {
				((EquipableItem) oldItem).doUnequip(hero, false);
				((KindOfWeapon) newItem).equipSecondary(hero);
			} else {
				((EquipableItem) oldItem).doUnequip(hero, false);
				((EquipableItem) newItem).doEquip(hero);
			}
			hero.spend(-hero.cooldown()); //取消换装耗时
			if (slot != -1 && newItem.defaultAction() != null
					&& !Dungeon.quickslot.isNonePlaceholder(slot)
					&& hero.belongings.contains(newItem)) {
				Dungeon.quickslot.setSlot(slot, newItem);
			}
		} else {
			if (oldItem instanceof MissileWeapon && !(oldItem instanceof TippedDart)) {
				oldItem.detachAll(hero.belongings.backpack);
			} else {
				oldItem.detach(hero.belongings.backpack);
			}
			if (!newItem.collect()) {
				Dungeon.level.drop(newItem, hero.pos).sprite.drop();
			}
		}
	}

	// ==================== 沉重石板：受伤诅咒 + 发放装备 ====================

	/** 触发"沉重石板"：背负受伤诅咒 6 层楼，随机获得 1 个 3 阶武器与 1 个 2 阶投掷武器。 */
	private static void onHeavySlateTaken(Hero hero) {
		Buff.affect(hero, Wounded.class).setFloors(6);
		hero.updateHT(false); //受伤诅咒立即生效：最大生命值 -15%

		//武器奖励：只在三阶武器池(WEP_T3)中随机
		Weapon w1 = (Weapon) Generator.randomUsingDefaults(Generator.Category.WEP_T3);
		Weapon w2 = (Weapon) Generator.randomUsingDefaults(Generator.Category.MIS_T2);
		int curStr = hero.STR();
		if (w1 != null) w1.forcedSTR = curStr;
		if (w2 != null) w2.forcedSTR = curStr;

		if (w1 != null && !w1.collect()) {
			Dungeon.level.drop(w1, hero.pos).sprite.drop();
		}
		if (w2 != null && !w2.collect()) {
			Dungeon.level.drop(w2, hero.pos).sprite.drop();
		}

		GLog.p("沉重石板：你背负了受伤的诅咒（持续 6 层楼），并获得一件 3 阶武器与一件 2 阶投掷武器，其力量需求已调整为你当前的力量");
	}

	/** 偷袭：背袭（含沉睡）时追加真实伤害（白字）。base 为本次攻击造成的有效伤害。 */
	public static void ambushOnHit(Char attacker, Char defender, int base) {
		//建筑单位（冰块等静态建筑）不吃偷袭特效：追加伤害会被冰块固定扣血重映射成多敲一下（玩家口径 2026-10-24）
		if (defender != null && Char.hasProp(defender, Char.Property.BUILDING)) return;
		if (attacker == Dungeon.hero && defender.isAlive() && Dungeon.hasLegendTalent(LegendTalent.AMBUSH)
				&& defender instanceof Mob && ((Mob) defender).surprisedBy( attacker )) {
			boolean sleeping = defender.buff(Sleep.class) != null || defender.buff(MagicalSleep.class) != null;
			int extra = Math.max( sleeping ? 3 : 2, Math.round( base * (sleeping ? 0.5f : 0.3f) ) );
			//伤害由 damage() 自带飘字，此处不再手动 showStatus，避免同屏双数字
			defender.damage( extra, attacker );
			GLog.p( sleeping ? "偷袭（沉睡）：额外真实伤害 " + extra : "偷袭：额外真实伤害 " + extra );
		}
	}

	/** 连打/羊刀防重入标记：传说天赋追加的魔法伤害（羊刀/冰冻破碎）结算期间为 true，
	 *  comboOnAttack 据此跳过计数——否则每次攻击的追伤会被多计 1 层命中（不存档）。 */
	public static boolean inLegendBonusDamage = false;

	/** 连打：同一目标近战命中 6 次触发一次伤害与易伤，切换目标清零。
	 *  羊刀变体（效果替换）：只做全局命中计数与「2 次攻击特效」就绪，
	 *  不参与连打的同一目标 6 层计数（2026-11-11 玩家口径：连打与羊刀两套效果不得混合）。 */
	public static int comboOnAttack(Hero hero, Char enemy, int damage) {
		//建筑单位（冰块等）不算连打/羊刀命中：打冰块不叠连击数、不触发羊刀就绪（玩家口径 2026-10-24）
		if (enemy != null && Char.hasProp(enemy, Char.Property.BUILDING)) return damage;
		if (inLegendBonusDamage) return damage; //天赋追伤不算命中次数
		if (enemy == null || !enemy.isAlive()) return damage;
		ComboStrikeBuff c = Buff.affect(hero, ComboStrikeBuff.class);
		if (c.isGoatBlade()) {
			//羊刀：全局累计命中数（不分目标），每 4 次使下次攻击附带 2 次攻击特效；不叠加连打 6 层计数
			c.hits++;
			if (c.hits % 4 == 0) {
				c.pendingDoubleProc = true;
				GLog.p( "羊刀：命中 " + c.hits + " 次，下次攻击附带 2 次攻击特效" );
			}
			return damage;
		}
		addComboHit(enemy, c);
		return damage;
	}

	/** 连打命中计数：同一目标每累计 6 次命中标记一次待结算（在本段伤害结算后执行，避免打断本次攻击）。 */
	private static void addComboHit(Char enemy, ComboStrikeBuff c) {
		if (c.target != enemy.id()) {
			c.target = enemy.id();
			c.targetHits = 0;
		}
		c.targetHits++;
		if (c.targetHits % 6 == 0) {
			c.pendingTrigger = true;
			c.pendingHitCount = c.targetHits;
		}
	}

	/** 连打结算：由 Char.attack 在本次攻击伤害结算后调用（目标已死亡则跳过）。 */
	public static void comboAfterHit(Char attacker, Char enemy) {
		if (attacker != Dungeon.hero || enemy == null) return;
		ComboStrikeBuff c = Dungeon.hero.buff(ComboStrikeBuff.class);
		if (c == null || !c.pendingTrigger || c.target != enemy.id()) return;
		c.pendingTrigger = false;
		triggerComboStrike(enemy, c.pendingHitCount);
	}

	/** 连打触发：3+目标最大生命值 4%（BOSS 0.5%）物理伤害 + 12% 全来源易伤。 */
	private static void triggerComboStrike(Char enemy, int hitCount) {
		if (enemy == null || !enemy.isAlive()) return;
		boolean boss = Char.hasProp(enemy, Char.Property.BOSS);
		int dmg = 3 + Math.round(enemy.HT * (boss ? 0.005f : 0.04f));
		inLegendBonusDamage = true;
		try {
			enemy.damageFromPhysicalAttack(dmg, new ComboStrikeDamage());
		} finally {
			inLegendBonusDamage = false;
		}
		if (enemy.isAlive()) {
			Buff.affect(enemy, ComboVulnerable.class).refreshDuration();
		}
		if (enemy.sprite != null) {
			enemy.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
		}
		GLog.p("连打：命中同一目标 " + hitCount + " 次，造成 " + dmg + " 点物理伤害，其受到的所有伤害提高 12%");
	}

	/**
	 * 羊刀（连打变体）：英雄每次攻击命中额外附带 1~3 点魔法伤害。
	 * 由 Char.attack 的英雄命中钩子调用（攻击特效段，suppressAttackProc 时不触发）。
	 */
	public static void goatBladeOnHit(Char attacker, Char enemy) {
		//建筑单位（冰块等）不吃羊刀追伤：额外魔法伤害会被冰块固定扣血重映射成多敲一下（玩家口径 2026-10-24）
		if (enemy != null && Char.hasProp(enemy, Char.Property.BUILDING)) return;
		if (!(attacker instanceof Hero) || attacker != Dungeon.hero) return;
		if (enemy == null || !enemy.isAlive()) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.COMBO_STRIKE)) return;
		ComboStrikeBuff c = Dungeon.hero.buff(ComboStrikeBuff.class);
		if (c == null || !c.isGoatBlade()) return;
		int dmg = Random.NormalIntRange(1, 3);
		inLegendBonusDamage = true;
		try {
			enemy.damage( dmg, new LegendMagic() );
		} finally {
			inLegendBonusDamage = false;
		}
		GLog.p("羊刀：附带 " + dmg + " 点魔法伤害");
	}

	//*************************** 连打·羊刀变体的显示口径 ***************************

	/**
	 * 羊刀变体显示名：连打选中变体（goat=true）时显示「羊刀」，其余显示天赋本名。
	 * <p>三选一窗口内的槽位显示与"已选天赋"列表共用此口径，避免两处文案分叉。
	 */
	public static String slotTitle( LegendTalent t, boolean goat ){
		if (t == LegendTalent.COMBO_STRIKE && goat) return "羊刀";
		//饮血剑（2026-11-04）：50% 概率血宴变种，槽位显示变种名（同羊刀口径）
		if (t == LegendTalent.DRINK_BLOOD_SWORD && goat) return "饮血剑·血宴";
		return t.title();
	}

	/** 羊刀变体显示描述：连打选中变体（goat=true）时给羊刀文案，其余给天赋本描述。 */
	public static String slotDesc( LegendTalent t, boolean goat ){
		if (t == LegendTalent.COMBO_STRIKE && goat){
			return "攻击额外附带 1~3 点魔法伤害\n攻击每命中 4 次，下次攻击命中附带 2 次攻击特效";
		}
		//饮血剑·血宴变种（2026-11-04）：基础效果之上追加变种效果
		if (t == LegendTalent.DRINK_BLOOD_SWORD && goat){
			return t.desc() + "\n血宴变种：治疗药水效能减半\n选择 1~2 件武器附魔吸血 15% 词条\n吸血溢出治疗转化为护盾（至多 10% 最大生命值）";
		}
		return t.desc();
	}

	/** 当前英雄身上的连打是否为羊刀变体（无 Buff / 非羊刀 -> false）。 */
	public static boolean isGoatBladeChosen(){
		if (Dungeon.hero == null) return false;
		ComboStrikeBuff c = Dungeon.hero.buff( ComboStrikeBuff.class );
		return c != null && c.isGoatBlade();
	}

	/**
	 * 已选天赋的显示名（列表 / 详情统一入口）。
	 * <p>存档只记枚举名（{@code Dungeon.chosenLegendTalents} 存 COMBO_STRIKE），羊刀变体挂在
	 * {@link ComboStrikeBuff#variant} 上；若各处直接取 {@code t.title()}，选了羊刀之后
	 * 「已选天赋」列表与日志图鉴仍会显示「连打」（显示错误）。
	 */
	public static String displayTitle( LegendTalent t ){
		return slotTitle( t, isGoatBladeChosen() );
	}

	/** 已选天赋的显示描述（与 {@link #displayTitle} 配套，详情窗口用）。 */
	public static String displayDesc( LegendTalent t ){
		return slotDesc( t, isGoatBladeChosen() );
	}

	/** 击败 BOSS 结算：锻造器（额外升级卷轴）+ 新华字典（击杀终结机器人额外 1 本）。在 Mob.die 中调用。 */
	public static void onBossKilled(Mob boss) {
		if (boss == null || Dungeon.hero == null) return;
		if (!Char.hasProp(boss, Char.Property.BOSS)) return;

		//锻造器：击败 BOSS 后额外获得 1 升级卷轴，随后该天赋失效
		if (Dungeon.hasLegendTalent(LegendTalent.FORGE)) {
			ForgeBuff forge = Dungeon.hero.buff(ForgeBuff.class);
			if (forge != null) {
				ScrollOfUpgrade su = new ScrollOfUpgrade();
				su.identify();
				if (su.collect()){
					GLog.p("锻造器：击败 BOSS，额外获得 1 升级卷轴");
				} else {
					Dungeon.level.drop( su, boss.pos ).sprite.drop();
					GLog.w("锻造器：背包已满，升级卷轴掉落在地面");
				}
				forge.detach();
				GLog.p("锻造器：天赋已失效");
			}
		}

		//新华字典（词条模式专属）：击杀终结机器人额外获得 1 本，随后该加成失效（每局仅一次）
		if (boss instanceof RZBBoss && Dungeon.hasLegendTalent(LegendTalent.XINHUA_DICTIONARY)) {
			XinhuaDictBossBonus bonus = Dungeon.hero.buff(XinhuaDictBossBonus.class);
			if (bonus != null) {
				XinhuaDictionary dict = new XinhuaDictionary();
				dict.quantity(1);
				if (dict.collect()){
					GLog.p("新华字典：击杀终结机器人，额外获得 1 本新华字典");
				} else {
					Dungeon.level.drop(dict, boss.pos).sprite.drop();
					GLog.w("新华字典：背包已满，新华字典掉落在地面");
				}
				bonus.detach();
				GLog.p("新华字典：终结机器人加成已失效（每局仅一次）");
			}
		}
	}

	/** 破隐打击：以近战攻击结束隐身时，该次攻击造成 50% 额外伤害，25% 概率施加流血 6 回合。 */
	public static int onStealthBreakBonus(Hero hero, Char enemy, int dmg) {
		if (hero == null || enemy == null || !enemy.isAlive() || hero.invisible <= 0) return dmg;
		//建筑单位（冰块等）不吃破隐打击（玩家口径 2026-10-24）
		if (Char.hasProp(enemy, Char.Property.BUILDING)) return dmg;
		if (hero.belongings.attackingWeapon() instanceof MissileWeapon) return dmg;
		if (!Dungeon.hasLegendTalent(LegendTalent.STEALTH_BREAK)) return dmg;
		int bonus = Math.round( dmg * 0.5f );
		dmg += bonus;
		if (Random.Int(4) == 0){
			Buff.affect( enemy, Bleeding.class ).set( 6f );
			GLog.p("破隐打击：隐身近战造成 " + bonus + " 额外伤害，敌人流血 6 回合");
		} else {
			GLog.p("破隐打击：隐身近战造成 " + bonus + " 额外伤害");
		}
		return dmg;
	}

	/** 偷窃手套：触发伏击时，25% 概率偷窃单位物品（80% 金币 / 15% 掉落物 / 5% 黄金钥匙+上锁宝箱）；
	 *  且每次伏击判定成立额外眩晕非 BOSS 敌人 1 回合（与偷窃概率独立判定）。
	 *  例外：事件防线单位（肌肉监狱守卫 EventMuscleGuard）不生效——不眩晕、不偷窃
	 *  （该单位无掉落/无击杀/免疫负面，偷窃只会白拿金币与钥匙宝箱）。 */
	public static void ambushSteal(Char attacker, Char defender) {
		if (attacker != Dungeon.hero || defender == null || !defender.isAlive()) return;
		if (!(defender instanceof Mob)) return;
		//事件房·肌肉监狱守卫（堵门障碍物）：偷窃手套不生效
		if (defender instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard) return;
		//建筑单位（冰块/巨冰/冰冻食人鱼雕像/黑曜石柱等 BuildingUnit）：偷窃手套不生效——
		//冰块内容物在生成期已确定，"偷"会绕过打碎流程无伤白拿（如冰冻的肉）；眩晕日志也不该出现（玩家口径 2026-10-24）
		if (Char.hasProp(defender, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.STEAL_GLOVES)) return;
		if (!((Mob) defender).surprisedBy( attacker )) return;
		//偷窃手套：伏击判定成立时，非 BOSS 敌人眩晕 1 回合（每次伏击都触发，与 25% 偷窃判定独立）
		Mob m = (Mob) defender;
		if (!m.properties().contains(Char.Property.BOSS)){
			Buff.prolong( defender, Daze.class, 1f );
			GLog.p("偷窃手套：伏击得手，" + defender.name() + " 被打晕了（眩晕 1 回合）");
		}
		if (Random.Int(4) != 0) return; //25%
		int roll = Random.Int(100);
		if (roll < 80){
			//80%：偷窃 1~70 金币（词条挑战：金币增幅）
			int gold = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain( Random.IntRange( 1, 70 ) );
			Dungeon.gold += gold;
			GLog.p("偷窃手套：你偷到了大宝贝！！（获得 " + gold + " 金币）");
		} else if (roll < 95){
			//15%：偷窃其掉落物
			Item loot = m.createLoot();
			if (loot != null){
				//标记已偷取：阻止怪物死亡时 rollToDropLoot 再次掉落
				Buff.affect(m, MasterThievesArmband.StolenTracker.class).setItemStolen(true);
				if (loot.collect()){
					GLog.p("偷窃手套：你偷到了大宝贝！！（获得「" + loot.title() + "」）");
				} else {
					Dungeon.level.drop( loot, attacker.pos ).sprite.drop();
					GLog.p("偷窃手套：你偷到了大宝贝！！（背包已满，「" + loot.title() + "」掉落在地面）");
				}
			}
		} else {
			//5%：偷窃黄金钥匙，并在随机空格刷新上锁宝箱
			grantGoldenKeyAndChest();
		}
	}

	/** 偷窃手套：获得本层黄金钥匙，并在随机空格刷新 1 个上锁宝箱。
	 *  钥匙只进入 Journal 钥匙栏（Notes），不占背包；开箱时由 Hero 用 Notes.remove 消耗。 */
	private static void grantGoldenKeyAndChest() {
		Notes.add( new GoldenKey( Dungeon.depth ) );
		GameScene.updateKeyDisplay();
		int cell = randomEmptyCell();
		if (cell >= 0){
			Heap h = Dungeon.level.drop( Generator.randomUsingDefaults(), cell );
			h.type = Heap.Type.LOCKED_CHEST;
			if (h.sprite != null) h.sprite.link(); //刷新堆精灵为"上锁金宝箱"贴图，否则仍显示物品图标
		}
		GLog.p("偷窃手套：你偷到了大宝贝！！（黄金钥匙 + 上锁宝箱）");
	}

	/** 随机一个可通行、无角色、无物品堆的空格；无合适位置返回 -1。 */
	private static int randomEmptyCell() {
		int[] candidates = new int[ Dungeon.level.length() ];
		int count = 0;
		for (int i = 0; i < Dungeon.level.length(); i++){
			if (Dungeon.level.passable[i] && Actor.findChar(i) == null && Dungeon.level.heaps.get(i) == null){
				candidates[count++] = i;
			}
		}
		if (count == 0) return -1;
		return candidates[ Random.Int( count ) ];
	}

	/** 神秘人的宝藏：选择后立刻在周围空格刷新 2 个金宝箱，并给 2 把金钥匙进钥匙栏（不占背包）。 */
	private static void grantMysteryChests(Hero hero) {
		int placed = 0;
		int tries = 0;
		while (placed < 2 && tries++ < 200){
			int cell = randomEmptyCellNear(hero.pos, 6);
			if (cell < 0) break;

			//标准金宝箱：2 个随机物品 + 20~50 金币
			Item a = Generator.random();
			if (a != null) Dungeon.level.drop(a, cell);
			Item b = Generator.random();
			if (b != null) Dungeon.level.drop(b, cell);
			Dungeon.level.drop(new Gold(Random.IntRange(20, 50)), cell);

			Heap h = Dungeon.level.heaps.get(cell);
			if (h != null){
				h.type = Heap.Type.LOCKED_CHEST;
				h.sprite.link(); //刷新堆精灵为"上锁金宝箱"贴图，否则仍显示物品图标
			}
			placed++;
		}

		//对应数量的金钥匙直接进钥匙栏（Notes），不进背包，开箱即消耗
		for (int i = 0; i < placed; i++){
			Notes.add(new GoldenKey(Dungeon.depth));
		}
		GameScene.updateKeyDisplay();

		if (placed > 0){
			GLog.p("神秘人的宝藏：你周围出现了 " + placed + " 个金宝箱与金钥匙！");
		}
	}

	/** 在指定格附近寻找可通行、无角色、无物品堆的空格；无合适位置返回 -1。 */
	private static int randomEmptyCellNear(int center, int radius) {
		int[] candidates = new int[ 512 ];
		int count = 0;
		int cx = center % Dungeon.level.width();
		int cy = center / Dungeon.level.width();
		for (int dx = -radius; dx <= radius && count < candidates.length; dx++){
			for (int dy = -radius; dy <= radius && count < candidates.length; dy++){
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || x >= Dungeon.level.width() || y < 0 || y >= Dungeon.level.height()) continue;
				if (Math.abs(dx) + Math.abs(dy) == 0) continue;
				int cell = x + y * Dungeon.level.width();
				if (Dungeon.level.passable[cell] && Actor.findChar(cell) == null && Dungeon.level.heaps.get(cell) == null){
					candidates[count++] = cell;
				}
			}
		}
		if (count == 0) return -1;
		return candidates[ Random.Int( count ) ];
	}

	/** 鬼魂操控：击杀任意单位时，50% 概率将其重新唤起并强化为你战斗，持续 180 回合。
	 *  强化：5 点生命；攻击 = 4~11 + 楼层成长（最低加成 楼层×0.2，最高 楼层×1.2）；
	 *  闪避额外 +楼层×2；死亡时恐惧击杀者 6 回合。
	 *  召唤物增幅对该鬼魂生效（已挂 NecromancerAlly，见 SummonRingFuncs.isSummon）。
	 *  限时召唤物不离开楼层。 */
	public static void onGhostKilled(Hero hero, Mob mob, Object cause) {
		if (hero == null || mob == null || hero.heroClass != HeroClass.NECROMANCER) return;
		//建筑单位（冰块/雕像等静态建筑）不是"单位"：打碎冰块不该唤起鬼魂（玩家口径 2026-10-24）
		if (Char.hasProp(mob, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.GHOST_POSSESS)) return;
		//仅英雄击杀触发（近战/远程/法杖/诅咒）；被击杀单位不限（含鬼魂与任意敌人）
		if (!(cause == hero || cause instanceof Weapon || cause instanceof Weapon.Enchantment
				|| cause instanceof Wand || cause instanceof Curse || cause instanceof LegendMagic)) return;
		if (Random.Int(2) != 0) return; //50%
		Wraith ghost = (mob instanceof TormentedSpirit) ? new TormentedSpirit() : new Wraith();
		//必须先按楼层调属性：否则 level=0（Wraith 字段默认值），attackSkill/defenseSkill 全是 0，
		//既打不动也闪不开（Wraith.spawn 里每个自然生成的鬼魂都调了这一句，这里漏了）。
		ghost.adjustStats( Dungeon.scalingDepth() );
		ghost.HP = ghost.HT = 5;
		ghost.alignment = Char.Alignment.ALLY;
		ghost.state = ghost.HUNTING;
		Buff.affect( ghost, NecromancerAlly.class );
		Buff.affect( ghost, SummonTimer.class ).setLeft( 180f );
		//强化标记：攻击随楼层成长、闪避+楼层×2、死亡恐惧击杀者6回合（见 Wraith.damageRoll/defenseSkill/die）
		Buff.affect( ghost, GhostPossess.class );
		GameScene.add( ghost );
		ScrollOfTeleportation.appear( ghost, mob.pos );
		GLog.p("鬼魂操控：鬼魂被强化并重新唤起为你战斗，持续 180 回合");
	}

	/** 进入 BOSS 楼层时：清晰头脑恢复所有充能法杖。 */
	public static void onBossFloor(Hero hero) {
		if (Dungeon.hasLegendTalent(LegendTalent.CLEAR_MIND)){
			for (com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w : hero.belongings.getAllItems(com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.class)){
				int missing = Math.max(1, w.maxCharges - w.curCharges);
				w.gainCharge( missing );
			}
			GLog.p("清晰头脑：恢复所有充能法杖");
		}
	}

	/** 食用食物时：丰盛地牢恢复 5+3%已损生命值 点血量和 1 层装备武器充能（魔杖/武技）（2026-11-04 调整）。 */
	public static void onFoodEaten(Hero hero) {
		if (Dungeon.hasLegendTalent(LegendTalent.BOUNTIFUL)){
			//传奇天赋：濒死反击护盾存在期间无法获得治疗
			if (hero.HP > 0 && !DyingCounterShield.healingBlocked(hero)){
				int lost = hero.HT - hero.HP;
				int heal = Math.min( 5 + Math.round( lost * 0.03f ), lost );
				if (heal > 0){
					hero.heal( heal );
					GLog.p("丰盛地牢：食用食物恢复 " + heal + " 点血量");
				}
			}
			boolean charged = false;
			//魔杖充能：仅武器栏是法师之杖时
			if (hero.belongings.weapon instanceof MagesStaff){
				((MagesStaff) hero.belongings.weapon).gainCharge( 1f );
				charged = true;
			}
			//武技充能：仅决斗者/冠军装备近战武器时存在 Charger buff
			MeleeWeapon.Charger charger = hero.buff( MeleeWeapon.Charger.class );
			if (charger != null){
				charger.gainCharge( 1f );
				charged = true;
			}
			if (charged){
				GLog.p("丰盛地牢：食用食物恢复 2 点血量和 1 层装备武器充能");
			} else {
				GLog.p("丰盛地牢：食用食物恢复 2 点血量");
			}
		}
	}

	/** 英雄移动一格时：迅捷步伐蓄能。 */
	public static void onMove(Hero hero) {
		if (Dungeon.hasLegendTalent(LegendTalent.SWIFT_STEPS)) {
			Buff.affect(hero, SwiftStepsCharge.class).gain();
		}
		//万能的钱：旧档补挂战斗追踪器（新档在选中天赋时挂载）
		if (Dungeon.hasLegendTalent(LegendTalent.MOVE_CASH)
				&& hero.buff(MoveCashTracker.class) == null) {
			Buff.affect(hero, MoveCashTracker.class);
		}
	}

	/**
	 * 英雄发起一次攻击时（近战/投掷/法杖，无论命中与否）：迅捷步伐按攻击特效系数叠加。
	 * 2026-11-14 用户口径：叠加值基于攻击特效是否完整——完整段 +10 层，
	 * 不完整段按系数缩放（如 50% 攻击特效段 +5 层），无特效段（0%）不叠加。
	 * （该机制不写入天赋描述文本，仅在改动公告中说明。）
	 */
	public static void onAttack(Hero hero) {
		if (Dungeon.hasLegendTalent(LegendTalent.SWIFT_STEPS)) {
			int stacks = Math.round( 10f * hero.procScale() );
			if (stacks > 0) {
				Buff.affect(hero, SwiftStepsCharge.class).gainStacks(stacks);
			}
		}
		//橡胶手臂：近战攻击消耗 1 层加成（投掷/弓射不消耗）。
		//beginMeleeAttack 在命中判定之前调用，因此本次攻击仍能读到 activeThisAttack 加成。
		if (Dungeon.hasLegendTalent(LegendTalent.RUBBER_ARM)
				&& !(hero.belongings.attackingWeapon() instanceof MissileWeapon)) {
			RubberArmBuff ra = hero.buff(RubberArmBuff.class);
			if (ra != null) ra.beginMeleeAttack();
		}
	}

	// ==================== 橡胶手臂 / 开火 / 牺牲 ====================

	/** 投掷武器（含弓箭）命中敌人后：橡胶手臂叠加 2 层加成；开火触发远程额外伤害。 */
	public static void onThrownWeaponHit(Hero hero, Char enemy) {
		if (hero == null || enemy == null) return;
		//建筑单位（雪原冰块等）不吃远程攻击特效（玩家口径 2026-10-18）：橡胶手臂不会从打冰块叠层、
		//开火不会对冰块打出额外伤害与爆炸（其冷却也不该被冰块消耗）。
		if (Char.hasProp(enemy, Char.Property.BUILDING)) return;

		//橡胶手臂：投掷命中敌人后，接下来 2 次近战攻击 +1 距离、+50% 命中率
		if (Dungeon.hasLegendTalent(LegendTalent.RUBBER_ARM)) {
			Buff.affect(hero, RubberArmBuff.class).gain();
		}

		//开火：冷却就绪时，本次投掷/远程命中额外造成 3~(8+等级×0.4) 点物理伤害，50% 概率附带爆炸
		if (Dungeon.hasLegendTalent(LegendTalent.OPEN_FIRE)) {
			triggerOpenFire(hero, enemy, false);
		}

		//心之钢：投掷武器命中同样可消耗就绪触发额外伤害
		heartsteelOnHit(hero, enemy);
	}

	/**
	 * 开火触发判定：冷却就绪时造成 3~(8+⌊等级×0.4⌋) 点额外物理伤害并进入冷却；
	 * 50% 概率产生爆炸：以目标为中心 3×3 范围内的其他敌人各受本次开火伤害的 50%（向下取整，至少 1），
	 * 该爆炸伤害受「炸弹增幅」词条加成（× (1+X/100)，用户设定 2026-10-22）。
	 * @param energyCannon 本次攻击是否由盈能火炮打出——是则额外返还 20% 充能并造成 2~5 点额外伤害（隐藏属性）。
	 */
	public static void triggerOpenFire(Hero hero, Char enemy, boolean energyCannon) {
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		//建筑单位（冰块等）不吃开火：额外伤害/爆炸与冷却消耗都不该被冰块触发（盈能火炮直连本入口，此处统一收口）（玩家口径 2026-10-24）
		if (Char.hasProp(enemy, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.OPEN_FIRE)) return;
		//冷却中不触发、也不消耗（buff 常驻，left<=0 表示就绪）
		OpenFireCooldown cooldown = hero.buff(OpenFireCooldown.class);
		if (cooldown != null && !cooldown.isReady()) return;

		int maxDmg = 8 + Math.round(hero.lvl * 0.4f);
		int dmg = Random.NormalIntRange(3, maxDmg);
		enemy.damageFromPhysicalAttack(dmg, hero);

		String log = "开火：造成 " + dmg + " 点额外物理伤害";

		//50% 概率爆炸：以目标为中心 3×3（1 格范围）内的其他敌人受到本次开火伤害的 50%
		if (Random.Int(2) == 0 && Dungeon.level != null){
			int splash = Math.max(1, Math.round((dmg / 2) * AffixStats.bombMultiplier()));
			int width = Dungeon.level.width();
			int height = Dungeon.level.height();
			int cx = enemy.pos % width;
			int cy = enemy.pos / width;
			int hitCount = 0;
			boolean terrainAffected = false;

			//爆炸中央特效（只在英雄视野内播放，避免隔着战争迷雾闪屏）
			if (Dungeon.level.heroFOV[enemy.pos]) {
				CellEmitter.center( enemy.pos ).burst( BlastParticle.FACTORY, 12 );
			}

			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					int nx = cx + dx;
					int ny = cy + dy;
					if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
					int c = ny * width + nx;

					//爆炸环境结算：与炸弹一致（融雪 / 烧毁易燃地形 / 炸开土堆 / 炸断矿车轨道），
					//但绝不调用 Heap.explode() —— 开火的爆炸不会摧毁地面物品（玩家口径 2026-11-21）
					SnowfieldLevel.meltAt( c );
					if (Dungeon.level.heroFOV[c]) {
						CellEmitter.get( c ).burst( SmokeParticle.FACTORY, 4 );
					}
					if (Dungeon.level.flamable[c]) {
						Dungeon.level.destroy( c );
						GameScene.updateMap( c );
						terrainAffected = true;
					}
					Heap heap = Dungeon.level.heaps.get( c );
					if (heap != null && heap.type == Heap.Type.DIRT_MOUND) {
						DirtMound.blastOpen( heap );
					}
					if (Dungeon.level instanceof DeathCavesLevel) {
						((DeathCavesLevel) Dungeon.level).blastRail( c );
					}

					Char ch = Actor.findChar(c);
					if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY && ch != enemy) {
						ch.damage(splash, hero);
						hitCount++;
					}
				}
			}
			if (terrainAffected) {
				Dungeon.observe();
			}
			if (hitCount > 0){
				if (enemy.sprite != null) enemy.sprite.emitter().burst( SparkParticle.FACTORY, 6 );
				log += "；爆炸波及 " + hitCount + " 个敌人（各 " + splash + " 点）";
			}
		}

		//隐藏属性：盈能火炮触发时，返还 20% 充能并额外造成 2~5 点伤害
		if (energyCannon) {
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon cannon =
					hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon
							? (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon) hero.belongings.attackingWeapon()
							: (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon)
									equippedEnergyCannon(hero);
			if (cannon != null) {
				cannon.returnChargePercent(20);
				int bonus = Random.NormalIntRange(2, 5);
				if (enemy.isAlive()) enemy.damage(bonus, hero);
				log += "；盈能火炮返还 20% 充能并造成 " + bonus + " 点额外伤害";
			}
		}

		Buff.affect(hero, OpenFireCooldown.class).reset();
		GLog.p(log);
	}

	/** 取英雄装备槽中的盈能火炮（盈能火炮是近战武器，攻击时通常已在 attackingWeapon）。 */
	private static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon equippedEnergyCannon(Hero hero) {
		if (hero == null) return null;
		if (hero.belongings.weapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon) {
			return (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon) hero.belongings.weapon();
		}
		return null;
	}

	/** 是否有存活的宠物（牺牲天赋用）。 */
	public static PetSlime nearestLivingPet() {
		if (Dungeon.hero == null || Dungeon.level == null) return null;
		PetSlime nearest = null;
		int best = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof PetSlime && m.isAlive()) {
				int d = Dungeon.level.distance(Dungeon.hero.pos, m.pos);
				if (d < best) {
					best = d;
					nearest = (PetSlime) m;
				}
			}
		}
		return nearest;
	}

	/**
	 * 牺牲·伤害转移：英雄生命值低于 50% 时，把本次伤害的 20% 转移给最近的存活宠物承担。
	 * 返回英雄实际需要承担的伤害（转出部分已从返回值中扣除；无宠物/未触发时原样返回）。
	 * 在 Hero.damage 的 {@code super.damage} 之前调用。
	 */
	public static int onHeroPreDamage(Hero hero, int dmg, Object src) {
		if (hero == null || dmg <= 0) return dmg;

		//植物分担 / 根系连接：先让植物那一层结算（可能直接把伤害吃光）
		dmg = plantGuard( hero, dmg, src );
		if (dmg <= 0) return 0;

		if (!Dungeon.hasLegendTalent(LegendTalent.SACRIFICE)) return dmg;
		if (hero.HP * 2 >= hero.HT) return dmg; // 未低于 50%
		PetSlime pet = nearestLivingPet();
		if (pet == null) return dmg;

		int transfer = Math.max(1, Math.round(dmg * 0.2f));
		if (transfer >= dmg) transfer = dmg - 1; // 至少给英雄留 1 点
		if (transfer <= 0) return dmg;

		pet.damage(transfer, src);
		GLog.p("牺牲：将 " + transfer + " 点伤害转移给宠物承担");
		return dmg - transfer;
	}

	/**
	 * 牺牲·宠物替死：英雄受到伤害导致生命值从 12% 以上跌破 12% 时，
	 * 1 个存活宠物死亡、英雄恢复 10 点生命值。
	 * 在 Hero.damage 计算出 effectiveDamage 之后调用（preHpTotal 为受伤前的 HP+护盾）。
	 */
	public static void onHeroLowHpSacrifice(Hero hero, int preHpTotal, Object src) {
		if (hero == null || !hero.isAlive() || hero.HT <= 0) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.SACRIFICE)) return;
		//仅在"本次受伤前 >=12% 且受伤后 <12%"这一跨越点触发（避免持续低血量时反复牺牲宠物）
		if (!(preHpTotal >= hero.HT * 0.12f && hero.HP < hero.HT * 0.12f)) return;
		PetSlime pet = nearestLivingPet();
		if (pet == null) return;

		pet.die(src);
		hero.HP = Math.min(hero.HT, hero.HP + 10);
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, "+10");
		}
		GLog.p("牺牲：1 个宠物替你倒下，你恢复了 10 点生命值");
	}

	/** 任意攻击（近战）命中后：迅捷触发 + 黑暗收割 + 破败之咒。 */
	public static void onHit(Char attacker, Char defender) {
		//建筑单位（雪原冰块 / 冰冻食人鱼雕像 / 巨冰等，BuildingUnit 打上 Property.BUILDING）不吃任何攻击特效
		//（玩家口径 2026-10-18）：心之钢「就绪」会被打冰块白白消耗、破败之咒会追加 8% 当前生命伤害等；
		//冰块不是敌人，这里统一早退（黑暗收割/迅捷本就有各自的阵营判定，一并收口）。
		if (Char.hasProp(defender, Char.Property.BUILDING)) return;
		swiftOnHit(attacker, defender);
		darkHarvestOnHit(attacker, defender);
		ruinedCurseOnHit(attacker, defender);
		heartsteelOnHit(attacker, defender);
		//空手道精神·饥渴难耐：下两次空手攻击追加伤害（2026-11-19）
		if (attacker instanceof Hero && defender.alignment == Char.Alignment.ENEMY) {
			KarateSkills.onUnarmedHit( (Hero) attacker, defender );
		}
	}

	/** 破败之咒：近战/投掷命中后追加目标当前生命值 8%（BOSS 3%）的物理伤害。 */
	private static void ruinedCurseOnHit(Char attacker, Char defender) {
		if (attacker != Dungeon.hero || defender == null || !defender.isAlive()) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.RUINED_CURSE)) return;
		float pct = Char.hasProp(defender, Char.Property.BOSS) ? 0.03f : 0.08f;
		int extra = Math.max(1, Math.round(defender.HP * pct));
		//正常护甲结算：与普通物理攻击一致，先扣除目标防御力（保留最低 1 点）
		extra = Math.max(1, extra - defender.drRoll());
		defender.damageFromPhysicalAttack(extra, attacker);
		//不加 GLog，防止高频命中刷屏
	}

	/** 远程/法杖命中后：AERIE、彗星、远射手、DM-100之眼、冰川增幅追加效果（迅捷/黑暗收割已由 attack 的近战 onHit 覆盖，避免重复触发）。
	 *  仅对**敌对**目标生效：法杖命中友军/中立（如用哨卫法杖升级/治疗哨卫、或误伤友军）不应触发这些追加伤害，
	 *  否则艾黎等会把哨卫/友军"自己人"打死。 */
	public static void onRangedHit(Char attacker, Char defender) {
		if (defender == null || defender.alignment != Char.Alignment.ENEMY) return;
		onAerieRangedHit(attacker, defender);
		onCometRangedHit(attacker, defender);
		onLongshotRangedHit(attacker, defender);
		onDM100EyeRangedHit(attacker, defender);
	}

	/** DM-100之眼：远程命中后向目标发射电流（二次命中判定=当前命中率），冷却 15 回合。 */
	private static void onDM100EyeRangedHit(Char attacker, Char defender) {
		if (attacker != Dungeon.hero || defender == null || !defender.isAlive()) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.DM100_EYE)) return;
		if (Dungeon.hero.buff(DM100EyeCooldown.class) != null) return; //冷却中

		//二次命中判定：与英雄当前命中率一致
		boolean landed = Char.hit(attacker, defender, false);
		if (landed) {
			int lvl = Math.max(1, Dungeon.hero.lvl);
			int dmg = Random.NormalIntRange(Math.round(2 + lvl * 0.5f), 5 + lvl);
			defender.damage(dmg, new DM100.LightningBolt());
			if (defender.sprite != null && defender.sprite.parent != null) {
				defender.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
				defender.sprite.flash();
			}
			GLog.p("DM-100之眼：电流命中，造成 " + dmg + " 点电流伤害");
		} else {
			if (defender.sprite != null && defender.sprite.parent != null) {
				defender.sprite.showStatus(CharSprite.NEUTRAL, defender.defenseVerb());
			}
			GLog.i("DM-100之眼：电流未命中");
		}
		//无论命中与否都进入冷却
		Buff.affect(Dungeon.hero, DM100EyeCooldown.class).reset();
	}

	/** 远射手：远程命中时，每相距 1 格追加 1 点物理伤害。 */
	private static void onLongshotRangedHit(Char attacker, Char defender) {
		if (attacker == Dungeon.hero && defender.isAlive() && Dungeon.hasLegendTalent(LegendTalent.LONGSHOT)){
			int dist = Dungeon.level.distance(attacker.pos, defender.pos);
			if (dist > 0){
				defender.damageFromPhysicalAttack( dist, attacker );
				GLog.p("远射手：距离 " + dist + " 格，追加 " + dist + " 点伤害");
			}
		}
	}

	/** 仅艾黎：远程命中追加 1 点魔法伤害与光效（Hero.shoot 投掷/弓命中时调用，迅捷/收割已由 attack 覆盖）。 */
	public static void onAerieRangedHit(Char attacker, Char defender) {
		if (attacker == Dungeon.hero && defender.isAlive() && Dungeon.hasLegendTalent(LegendTalent.AERIE)) {
			aerieRangedProc(attacker, defender);
		}
	}

	private static void aerieRangedProc(Char attacker, Char defender) {
		Buff.affect(Dungeon.hero, Aerie.class);
		int dmg = Random.NormalIntRange( 1, 2 );
		defender.damage( dmg, new LegendMagic() );
		defender.sprite.emitter().burst( Speck.factory( Speck.LIGHT ), 4 );
		GLog.p("艾黎：远程命中追加 " + dmg + " 点魔法伤害");
	}

	/** 彗星：远程命中后造成 2+等级 魔法伤害，冷却 18 回合。 */
	private static void onCometRangedHit(Char attacker, Char defender) {
		if (attacker == Dungeon.hero && defender.isAlive() && Dungeon.hasLegendTalent(LegendTalent.COMET)
				&& Dungeon.hero.buff(CometCooldown.class) == null){
			int dmg = 2 + ((Hero)attacker).lvl;
			defender.damage( dmg, new LegendMagic() );
			Buff.affect( Dungeon.hero, CometCooldown.class );
			defender.sprite.emitter().burst( Speck.factory( Speck.STAR ), 4 );
			GLog.p("彗星：造成 " + dmg + " 点魔法伤害（冷却 18 回合）");
		}
	}

	private static void swiftOnHit(Char attacker, Char defender) {
		if (attacker == Dungeon.hero && defender.isAlive() && Dungeon.hasLegendTalent(LegendTalent.SWIFT_STEPS)) {
			SwiftStepsCharge charge = Buff.affect(Dungeon.hero, SwiftStepsCharge.class);
			if (charge.isReady()) {
				charge.reset();
				Buff.affect( Dungeon.hero, Haste.class, 15f );
				int heal = Math.max( 2, (int)((Dungeon.hero.HT - Dungeon.hero.HP) * 0.06f) );
				//传奇天赋：濒死反击护盾存在期间无法获得治疗
				if (!DyingCounterShield.healingBlocked(Dungeon.hero)){
					Dungeon.hero.heal( heal );
					Dungeon.hero.sprite.showStatus( CharSprite.POSITIVE, Integer.toString( heal ) );
					GLog.p("迅捷步伐：触发迅捷，恢复 " + heal + " 点生命");
				}
			}
		}
	}

	private static void darkHarvestOnHit(Char attacker, Char defender) {
		if (attacker == Dungeon.hero){
			onHeroAlignedDarkHarvest( Dungeon.hero, defender );
		}
	}

	/**
	 * 黑暗收割：英雄阵营攻击结算后判定（目标低于半血时追加伤害，若致死则层数 +1）。
	 * 由英雄本体近战 / DarkWand 命中 / 亡灵召唤物命中统一调用。
	 */
	public static void onHeroAlignedDarkHarvest(Hero hero, Char defender) {
		if (hero == null || defender == null || !defender.isAlive()) return;
		//仅结算敌对目标，避免激光波及友军时误触发/误伤
		if (defender.alignment != Char.Alignment.ENEMY) return;
		if (defender.HP * 2 < defender.HT
				&& Dungeon.hasLegendTalent(LegendTalent.DARK_HARVEST)) {
			DarkHarvestStacks stacks = Buff.affect(hero, DarkHarvestStacks.class);
			//每个单位只触发一次
			if (stacks.alreadyProcced( defender.id() )) return;
			stacks.markProcced( defender.id() );

			//伤害 = 3(基础) + 总层数/3（向下取整）
			int bonus = 3 + stacks.stacks() / 3;
			defender.damage( bonus, hero );
			GLog.p("黑暗收割：追加 " + bonus + " 点伤害（总层数 " + stacks.stacks() + "）");
			if (!defender.isAlive()) {
				if (stacks.addLayer()) {
					GLog.p("黑暗收割：击杀敌人，层数 +1（本层 " + stacks.floorStacks() + "/" + DarkHarvestStacks.MAX_FLOOR_STACKS + "）");
					if (stacks.floorFull()) {
						GLog.w("黑暗收割：本楼层已叠满 " + DarkHarvestStacks.MAX_FLOOR_STACKS + " 层，进入下一楼层前无法继续叠加");
					}
				} else {
					GLog.w("黑暗收割：本楼层已叠满 " + DarkHarvestStacks.MAX_FLOOR_STACKS + " 层，无法继续叠加");
				}
			}
		}
	}

	/**
	 * 英雄阵营击杀统一记账：金币掠夺者（掉金币）+ 清晰头脑（击杀计数）。
	 * 由英雄本体近战 / DarkWand 命中致死 / 亡灵召唤物击杀统一调用。
	 * 调用时需保证 victim 已死亡（isAlive() == false）。
	 */
	public static void onHeroAlignedKill(Hero hero, Char victim) {
		if (hero == null || victim == null || victim.isAlive()) return;
		//仅统计敌对目标，避免盟友/中立单位死亡被计为击杀
		if (victim.alignment != Char.Alignment.ENEMY) return;

		//金币掠夺者（击杀敌人 50% 概率掉落 5~100 金币）
		if (Dungeon.hasLegendTalent(LegendTalent.GOLD_LOOTER)){
			if (Random.Int(2) == 0){
				int goldAmt = Random.NormalIntRange(5, 100);
				Dungeon.level.drop(new Gold(goldAmt), victim.pos).sprite.drop();
				GLog.p("金币掠夺者：掉落 " + goldAmt + " 金币");
			}
		}

		//清晰头脑（每击杀 5 个单位获得 20 回合原版充能，不叠加）
		if (Dungeon.hasLegendTalent(LegendTalent.CLEAR_MIND)){
			ClearMindKills kills = Buff.affect(hero, ClearMindKills.class);
			if (kills.addKill()){
				Buff.affect(hero, Recharging.class, 20f);
				GLog.p("清晰头脑：击杀5个，获得充能（20回合）");
			}
		}

		//黑暗收割（2026-10-24 优化）：直接击杀敌人（秒杀）也叠加 1 层——前提是未达到每层上限。
		//判定口径：该单位从未被黑暗收割追加标记过（markProcced）= 本次击杀不是追加伤害造成的；
		//追加伤害致死的单位已在 onHeroAlignedDarkHarvest 中记账，此处跳过防止双倍叠层。
		//调用点为引擎「英雄阵营击杀」统一口径（Mob.die，近战/武器/法杖/诅咒都算），与黑暗收割生效范围一致。
		if (Dungeon.hasLegendTalent(LegendTalent.DARK_HARVEST)) {
			DarkHarvestStacks stacks = Buff.affect(hero, DarkHarvestStacks.class);
			if (!stacks.alreadyProcced( victim.id() )) {
				stacks.markProcced( victim.id() );
				if (stacks.addLayer()) {
					GLog.p("黑暗收割：直接击杀敌人，层数 +1（本层 " + stacks.floorStacks() + "/" + DarkHarvestStacks.MAX_FLOOR_STACKS + "）");
					if (stacks.floorFull()) {
						GLog.w("黑暗收割：本楼层已叠满 " + DarkHarvestStacks.MAX_FLOOR_STACKS + " 层，进入下一楼层前无法继续叠加");
					}
				}
			}
		}

		//永恒燃烧（2026-11-21 方案A：移除「余烬恢复」，不再按敌人剩余灼烧回血）

		//美食家（击杀非鬼魂/非首领敌人：15% 神秘的肉 + 15% 破碎蜂蜜罐，两个概率独立判定；
		//每触发一次掉落，双概率在 50 回合内降至 1%）
		if (Dungeon.hasLegendTalent(LegendTalent.GOURMET)
				&& !(victim instanceof Wraith)
				&& !victim.properties().contains(Char.Property.BOSS)){
			GourmetHungerCharge gourmet = Buff.affect(hero, GourmetHungerCharge.class);
			boolean dropped = false;
			if (Random.Int(100) < gourmet.dropChance()){
				Item meat = new MysteryMeat();
				if (!meat.collect()){
					Dungeon.level.drop(meat, victim.pos).sprite.drop();
				}
				dropped = true;
			}
			if (Random.Int(100) < gourmet.dropChance()){
				Item pot = new Honeypot.ShatteredPot();
				if (!pot.collect()){
					Dungeon.level.drop(pot, victim.pos).sprite.drop();
				}
				dropped = true;
			}
			if (dropped){
				gourmet.startDecay();
				GLog.p("美食家：从战利品中分出了食材（接下来 50 回合内掉落概率降低）");
			}
		}

		//生命之水（2026-11-04 调整：击杀敌人 50% 掉露水；敌人在水格死亡时提升至 100%）
		if (Dungeon.hasLegendTalent(LegendTalent.WATER_OF_LIFE)){
			int chance = 50;
			if (Dungeon.level != null && victim.pos >= 0 && victim.pos < Dungeon.level.length()
					&& Dungeon.level.water[victim.pos]) {
				chance = 100;
			}
			if (Random.Int(100) < chance) {
				//2026-10-30 玩家口径：荒芜之地挑战下不掉落露水，改为直接注入水袋
				if (Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.NO_HERBALISM)){
					int added = com.shatteredpixel.shatteredpixeldungeon.items.Waterskin
							.addWaterDirect( Dungeon.hero, 1 );
					if (added > 0){
						GLog.p("生命之水：荒芜之地无法掉落露水，直接注入水袋 +" + added);
					}
				} else {
					Dewdrop dew = new Dewdrop();
					Dungeon.level.drop(dew, victim.pos).sprite.drop();
					GLog.p("生命之水：掉落 1 滴露水");
				}
			}
		}

		//心之钢：每次击杀叠 1 层（召唤怪物除外 —— 玩家口径 2026-10-10，见 heartsteelOnKill / SummonTags）
		heartsteelOnKill( hero, victim );

		//吸血之牙（2026-11-04 新增）：击杀怪物恢复 3+等级×0.4 血量（召唤怪物不触发，同心之钢口径）
		if (Dungeon.hasLegendTalent(LegendTalent.VAMPIRIC_FANG)
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SummonTags.isSummoned( victim )) {
			vampiricFangOnKill( hero );
		}

		//血球（2026-11-04 新增）：击杀怪物掉落血色露珠（召唤怪物不触发，同心之钢口径）
		if (Dungeon.hasLegendTalent(LegendTalent.BLOOD_ORB)) {
			bloodOrbOnKill( hero, victim );
		}

		//福星系统：击杀非召唤物敌人叠福星层数（2026-10-16；覆盖普攻/附伤/词条技能击杀）
		luckyStarOnKill( hero, victim );
	}

	// ==================== 第十五期：花园天赋效果 ====================

	/** 是否处于战斗：存在敌对且正在索敌英雄的存活单位。 */
	public static boolean inCombat( Hero hero ) {
		if (hero == null || Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.enemyTarget() == hero) {
				return true;
			}
		}
		return false;
	}

	// -------- 健康资本 --------

	/**
	 * 健康资本：自然回血溢出 -> 临时最大生命值（至多 +10+等级）。
	 * 由 {@code Regeneration.act} 在回血被上限截断后调用。
	 */
	public static void onNaturalRegenOverflow( Hero hero, int overflow ) {
		if (hero == null || overflow <= 0) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.HEALTH_CAPITAL )) return;
		HealthCapitalBuff b = Buff.affect( hero, HealthCapitalBuff.class );
		int add = b.addOverflow( overflow );
		if (add > 0 && hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "临时+" + add );
		}
	}

	/** 健康资本：满血时近战伤害 +10%（在 Char.attackProc 中调用）。 */
	public static int healthCapitalMelee( Char attacker, int dmg ) {
		if (attacker != Dungeon.hero || !(attacker instanceof Hero)) return dmg;
		Hero hero = (Hero) attacker;
		if (!Dungeon.hasLegendTalent( LegendTalent.HEALTH_CAPITAL )) return dmg;
		if (hero.HP < hero.HT) return dmg;   //非满血不生效
		return Math.round( dmg * 1.10f );
	}

	/**
	 * 英雄作为受伤方时的额外减免（在 Char.damage 中调用）：
	 * 健康资本（满血 -5%）+ 地形杀（按当前强度减免）。
	 */
	public static int heroDamageTaken( Hero hero, int dmg ) {
		if (hero == null || dmg <= 0) return dmg;
		if (Dungeon.hasLegendTalent( LegendTalent.HEALTH_CAPITAL ) && hero.HP >= hero.HT) {
			dmg = Math.round( dmg * 0.95f );
		}
		float b = terrainKillBonus( hero );
		if (b > 0f) {
			dmg = Math.round( dmg * (1f - b) );
		}
		return Math.max( 1, dmg );
	}

	// -------- 地形杀 --------

	/** 地形杀：把敌对单位推入悬崖击杀后触发（由 Chasm.mobFall 调用）。 */
	public static void onMobFellIntoChasm( Mob mob ) {
		Hero hero = Dungeon.hero;
		if (hero == null || mob == null) return;
		if (mob.alignment != Char.Alignment.ENEMY) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.TERRAIN_KILL )) return;
		//恢复 25 点血量（不超过上限）
	if (hero.HP < hero.HT) {
		//词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
		int heal = Math.max(1, Math.round(25f * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
		heal = Math.min(heal, hero.HT - hero.HP);
		hero.HP += heal;
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
		TerrainKillBuff tk = Buff.affect( hero, TerrainKillBuff.class );
		tk.turns = 0;   //重新触发：计时与强度回到 50%
		GLog.p("地形杀：你将单位推入悬崖击杀，恢复 25 点血量并获得 50% 增伤/减伤");
	}

	/** 地形杀当前增幅/减免比例（0~0.5，无则 0）。 */
	public static float terrainKillBonus( Hero hero ) {
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.TERRAIN_KILL )) return 0f;
		TerrainKillBuff tk = hero.buff( TerrainKillBuff.class );
		return tk == null ? 0f : tk.bonus();
	}

	/** 虚空宝箱：敌方单位死于虚空时，每层最多在英雄附近生成 2 个黑暗宝箱。 */
	public static void onEnemyVoidDeath( Mob mob ) {
		if (mob == null || Dungeon.hero == null
				|| mob.alignment != Char.Alignment.ENEMY
				|| !Dungeon.hasLegendTalent( LegendTalent.VOID_CHEST )) return;
		int floor = Dungeon.branch * 100 + Dungeon.depth;
		if (voidChestFloor != floor) {
			voidChestFloor = floor;
			voidChestCount = 0;
		}
		if (voidChestCount >= 2) return;
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.spawnDarkChest()) {
			voidChestCount++;
			GLog.p("虚空宝箱：敌人坠入虚空，黑暗宝箱已在你附近生成");
		}
	}

	// -------- 心之钢 --------

	/** 心之钢：击杀叠 1 层。召唤怪物不叠层（玩家口径 2026-10-10，判定见 SummonTags，内部口径不显示）。 */
	public static void heartsteelOnKill( Hero hero, Char victim ) {
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.HEARTSTEEL )) return;
		//召唤怪物（BOSS/陷阱/词条召唤、蛇王幻象、古神巨手等）-> 不叠层；就绪触发的额外伤害照常（不受影响）。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SummonTags.isSummoned( victim )) return;
		Buff.affect( hero, HeartsteelBuff.class ).addStack();
	}

	/** 心之钢：近战/投掷命中时，若有就绪则造成额外伤害并永久 +50% 额外伤害到最大生命值。 */
	public static void heartsteelOnHit( Char attacker, Char defender ) {
		if (attacker != Dungeon.hero || !(attacker instanceof Hero)) return;
		if (defender == null || !defender.isAlive()) return;
		//只对真正敌对怪物触发：训练木偶/便携木偶等 NEUTRAL 假人、建筑单位（冰块等）一律不触发
		//（与不灭之心 SuperImmortalHeart 口径一致）
		if (defender.alignment != Char.Alignment.ENEMY
				|| Char.hasProp(defender, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.HEARTSTEEL )) return;
		Hero hero = (Hero) attacker;
		HeartsteelBuff b = hero.buff( HeartsteelBuff.class );
		if (b == null || !b.hasProc()) return;
		int bonus = 2 + Math.round( hero.HT * 0.05f );
		//与「破败之咒」一致：额外物理伤害先扣目标防御力（保留最低 1 点）
		bonus = Math.max( 1, bonus - defender.drRoll() );
		int hpBefore = defender.HP;
		defender.damageFromPhysicalAttack( bonus, hero );
		//最大生命值只按本次心之钢额外伤害（bonus）计算：死神附魔的处决在 damage() 内直接扣掉目标剩余生命，
		//同样计入 HP 差；若不封顶，处决击杀会把目标整条剩余血量当成心之钢伤害 → 永久生命飙升。
		int actual = Math.min( bonus, Math.max( 0, hpBefore - defender.HP ) );
		int htGain = Math.round( actual * 0.5f );
		b.consumeProc( htGain );
		if (actual > 0) {
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "钢+" + actual );
			GLog.p("心之钢：造成 " + actual + " 点额外物理伤害，最大生命值 +" + htGain );
		} else {
			GLog.p("心之钢：额外伤害被目标防御完全挡下，最大生命值未增加" );
		}
	}

	// -------- 荆棘护甲 --------

	/** 荆棘护甲：选择 1~2 件已鉴定无诅咒的护甲附魔荆棘刻印（覆盖原刻印）。
	 *  2026-11-04 新增兜底：若背包+装备栏护甲合计 ≤1 件，不弹选择窗，
	 *  改为挂「待附魔」Buff——接下来获得的 2 件护甲自动附魔荆棘刻印（见 onArmorCollected）。 */
	public static void startThornsArmor( Hero hero ) {
		if (hero == null) return;
		if (countHeroArmors( hero ) <= 1) {
			ThornsArmorPending p = Buff.affect( hero, ThornsArmorPending.class );
			p.setCharges( 2 );
			GLog.p("荆棘护甲：当前背包与装备栏的护甲不足 2 件，接下来获得的 2 件护甲将自动附魔荆棘刻印");
			return;
		}
		//延迟到渲染线程再弹选择窗，避开天赋选择窗关闭同帧
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				showThornsArmorWindow( hero, new ArrayList<Item>() );
			}
		} );
	}

	/** 荆棘护甲：英雄背包 + 装备栏的护甲总数（其他袋子装不下护甲，只扫主背包）。 */
	private static int countHeroArmors( Hero hero ) {
		int n = 0;
		if (hero.belongings.armor != null) n++;
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof Armor) n++;
		}
		return n;
	}

	/** 弹出荆棘护甲选择界面（沿用背包选择窗，底部带「确定」按钮；可选 1~2 件）。 */
	private static void showThornsArmorWindow( Hero hero, ArrayList<Item> picked ) {
		if (hero == null || Dungeon.hero != hero) return;
		GameScene.show( new ThornsBagWindow( hero, new ThornsArmorSelector( hero, picked ) ) );
	}

	/** 荆棘护甲：可选 1~2 件已鉴定无诅咒护甲；点「确定」结算（只选 1 件也允许）。 */
	private static class ThornsArmorSelector extends WndBag.ItemSelector {

		private final Hero hero;
		private final ArrayList<Item> picked;

		ThornsArmorSelector( Hero hero, ArrayList<Item> picked ) {
			this.hero = hero;
			this.picked = picked;
		}

		@Override
		public String textPrompt() {
			return "荆棘护甲：选择护甲（已选 " + picked.size() + "/2，选 1~2 件后点「确定」）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return item instanceof Armor && !picked.contains( item )
					&& item.isIdentified() && !item.cursed;
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) {
				//BUG 211：取消不再静默作废——InventoryPane 选择模式下"点击面板外/按任意键"
				//都会以 onSelect(null) 结束选择且无任何提示，天赋机会直接蒸发（玩家实测"选了护甲却没附魔"）。
				//改为弹确认窗：误触可继续选，确认放弃才作废（onTalentChosen 每局只触发一次，无法重来）。
				Game.runOnRenderThread( new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndOptions( "荆棘护甲",
								"要放弃本次附魔选择吗？（放弃后天赋效果作废）",
								"继续选择护甲",
								"放弃" ) {
							@Override
							protected void onSelect( int index ) {
								super.onSelect( index );
								if (index == 0) {
									Game.runOnRenderThread( new Callback() {
										@Override
										public void call() {
											showThornsArmorWindow( hero, picked );
										}
									} );
								} else {
									GLog.w("荆棘护甲：选择已放弃，本次天赋效果作废");
								}
							}
						} );
					}
				} );
				return;
			}
			if (!hero.belongings.contains( item )) return;
			if (picked.contains( item )) return;   //同一件不能重复计入
			picked.add( item );
			//重开选择窗刷新可选项与计数；选 1 件或 2 件都由玩家点「确定」结算
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					showThornsArmorWindow( hero, picked );
				}
			} );
		}
	}

	/**
	 * 荆棘护甲选择窗：沿用 WndBag（背包选择窗）外观与格位，
	 * 底部追加一个「确定」按钮——玩家选 1 或 2 件护甲后点它结算。
	 * 只做"多一个按钮"，不改背包窗自身的任何行为。
	 */
	private static class ThornsBagWindow extends WndBag {

		private final Hero hero;
		private final ThornsArmorSelector sel;

		ThornsBagWindow( Hero hero, ThornsArmorSelector selector ) {
			super( hero.belongings.backpack, selector );
			this.hero = hero;
			this.sel = selector;

			RedButton confirm = new RedButton( "确定" ) {
				@Override
				protected void onClick() {
					if (sel.picked.isEmpty()) {
						GLog.w("荆棘护甲：请至少选择 1 件护甲，再点确定");
						return;
					}
					completeThornsArmor( hero, sel.picked );
					hide();
					GameScene.ready();
				}
			};
			confirm.setRect( 0, height + 1, width, 16 );
			add( confirm );
			//把窗口加高以容纳按钮，并把背包标签页重新排到按钮下方
			resize( width, (int)confirm.bottom() + 2 );
			layoutTabs();
		}

		@Override
		protected void onClick( Tab tab ) {
			//WndBag 默认切标签会新建一个"无确定按钮"的普通背包窗，按钮就丢了。
			//这里改为重开带「确定」按钮的荆棘窗（护甲都在主背包，切标签只是看别处）。
			hide();
			GameScene.show( new ThornsBagWindow( hero, sel ) );
		}
	}

	/** 荆棘护甲结算：为选中的护甲附魔荆棘刻印（覆盖原刻印）。 */
	private static void completeThornsArmor( Hero hero, ArrayList<Item> picked ) {
		//BUG 211：原逻辑一件失效就整体作废（无提示）——改为逐件校验，失效件跳过并警告
		ArrayList<Item> valid = new ArrayList<>();
		for (Item it : picked) {
			if (hero.belongings.contains( it )) {
				valid.add( it );
			} else {
				GLog.w("荆棘护甲：一件选中的护甲已不在身上，跳过");
			}
		}
		if (valid.isEmpty()) {
			GLog.w("荆棘护甲：选中的护甲均已不在身上，本次天赋效果作废");
			return;
		}
		for (Item it : valid) {
			if (it instanceof Armor) {
				Armor a = (Armor) it;
				a.inscribe( new Thorns() );
				a.cursed = false;
				a.cursedKnown = true;
			}
		}
		GLog.p("荆棘护甲：已为 " + valid.size() + " 件护甲附魔荆棘刻印");
	}

	/**
	 * 荆棘护甲·待附魔（2026-11-04 新增）：选取天赋时护甲不足 2 件的兜底。
	 * 剩余 charges 层；每获得 1 件护甲（Item.collect 调用 onArmorCollected）自动附魔
	 * 荆棘刻印并扣 1 层，扣完自动移除。存档持久化。
	 */
	public static class ThornsArmorPending extends Buff {

		public int charges = 0;

		{
			revivePersists = true;
		}

		public void setCharges( int n ) {
			charges = Math.max( 0, n );
		}

		@Override
		public boolean act() {
			if (charges <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String CHARGES = "thorns_pending_charges";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			charges = bundle.getInt( CHARGES );
			if (charges <= 0 && target != null) detach();
		}
	}

	/**
	 * 荆棘护甲：英雄获得护甲入包时（{@code Item.collect} 调用）——
	 * 若存在「待附魔」Buff，则自动为该护甲附魔荆棘刻印（覆盖原刻印、清除诅咒，与手动选择口径一致）。
	 */
	public static void onArmorCollected( Item item ) {
		if (!(item instanceof Armor)) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		ThornsArmorPending p = hero.buff( ThornsArmorPending.class );
		if (p == null || p.charges <= 0) return;
		Armor a = (Armor) item;
		a.inscribe( new Thorns() );
		a.cursed = false;
		a.cursedKnown = true;
		p.charges--;
		if (p.charges <= 0) p.detach();
		GLog.p("荆棘护甲：获得的护甲已自动附魔荆棘刻印" + (p.charges > 0 ? "（还剩 " + p.charges + " 件）" : "（次数已用完）"));
	}

	/**
	 * 荆棘护甲·荆棘刻印反弹：护甲带荆棘刻印时，受到近战/远程物理攻击伤害必反弹 25% 魔法伤害。
	 * 反弹比例受「附魔刻印效果增幅」词条（30号）增强，上限 80%；
	 * 计算基准为防御/伤害减免前的伤害（护甲刻印 proc 的入参即为该值）。
	 * 反弹伤害为魔法伤害（LegendMagic 源）-> 走对敌伤害统一钩子，可触发珠光护手魔法暴击。
	 * 直接 damage() 调用不走攻击/防御链路，不会递归二次反弹。
	 * 由 {@code Thorns} 刻印 proc 调用。
	 */
	public static void thornsArmorReflect( Armor armor, Char attacker, Char defender, int damage ) {
		if (armor == null || attacker == null || defender == null || attacker == defender) return;
		if (damage <= 0 || !attacker.isAlive()) return;
		//只对敌对目标反弹（与荆棘流血判定口径一致，不对友军/中立反弹）
		if (attacker.alignment == defender.alignment) return;
		//反弹比例：25% × 附魔刻印效果增幅（护甲+神器合计），上限 80%
		float reflectPct = Math.min(
				0.25f * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.enchantBoostArmor(),
				0.80f );
		int reflectDmg = Math.max( 1, Math.round( damage * reflectPct ) );
		attacker.damage( reflectDmg, new LegendMagic() );
		GLog.p("荆棘护甲：反弹 " + reflectDmg + " 点魔法伤害");
	}

	// -------------------- 大魔法师之帽 --------------------

	/** 大魔法师之帽：力量固定值。 */
	public static final int GREAT_MAGE_HAT_FIXED_STR = 10;

	/** 大魔法师之帽：每 1 点溢出力量提供的法术增幅（百分比）。 */
	public static final int GREAT_MAGE_HAT_AMP_PER_POINT = 12;

	/** 大魔法师之帽：当前溢出力量（= 原始力量 - 10，最低 0）；未持有天赋或无英雄时返回 0。 */
	public static int greatMageHatOverflow() {
		Hero hero = Dungeon.hero;
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.GREAT_MAGE_HAT )) return 0;
		return Math.max( 0, hero.rawSTR() - GREAT_MAGE_HAT_FIXED_STR );
	}

	/** 大魔法师之帽：当前法术增幅加成（%）= 溢出力量 × 12。 */
	public static int greatMageHatAmpPercent() {
		return greatMageHatOverflow() * GREAT_MAGE_HAT_AMP_PER_POINT;
	}

	/** 身上（主背包+各类收纳袋+装备栏）是否有法杖：普通法杖/法师之杖/黑暗权杖（同珠光护手统计口径）。 */
	public static boolean heroHasStaff() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return false;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (isStaffItem( it )) return true;
			}
		}
		//装备栏（主手与副手）：装备中的法杖不在背包里，需单独统计
		return isStaffItem( hero.belongings.weapon ) || isStaffItem( hero.belongings.secondWep );
	}

	/** 法杖判定：普通法杖/法师之杖/黑暗权杖（与 wandLevelBonus 的统计对象一致）。 */
	private static boolean isStaffItem( Item it ) {
		return it instanceof Wand || it instanceof MagesStaff || it instanceof DarkStaff;
	}

	/** 悟心之拳·无心：是否已领悟并处于生效状态（供 Terror 免疫判定；完整实现见 MindFistTracker）。 */
	public static boolean heroHasWuxin( Hero hero ) {
		return com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.hasInsight(
				hero, com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.Insight.WUXIN );
	}

	// ==================== 悟心之拳：升级领悟 / 空无之拳 ====================

	/** 英雄升级：检查 10/20/30/40 级追加领悟。 */
	public static void onHeroLevelUp( Hero hero ) {
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.MIND_FIST )) return;
		MindFistTracker t = MindFistTracker.get( hero );
		if (t == null || t.disabled) return;
		for (int lv : new int[]{ 10, 20, 30, 40 }) {
			if (hero.lvl >= lv && !t.grantedLevels.contains( lv )) {
				t.grantedLevels.add( lv );
				//2026-11-20 修复：升级结算跑在 actor 线程（击杀/持续伤害链路），
				//窗口必须在渲染线程创建，否则会与渲染线程并发、窗口画不出来且拦截层挡住操作。
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						showMindFistInsightSelection( Dungeon.hero );
					}
				});
				return;
			}
		}
	}

	/** 楼层生成：给初始怪打空无之拳标记（仅在已领悟全部 4 项时）。 */
	public static void onFloorCreatedForMindFist( com.shatteredpixel.shatteredpixeldungeon.levels.Level level ) {
		if (level == null || Dungeon.hero == null || !Dungeon.hasLegendTalent( LegendTalent.MIND_FIST )) return;
		MindFistTracker t = MindFistTracker.get( Dungeon.hero );
		if (t == null || t.disabled || t.insights.size() < 4) return;
		//新楼层创建时先把上一层的击杀标记暂存，供 onFloorDescend 判定后再清空
		if (t.floorDepth >= 0 && t.floorDepth != Dungeon.depth) {
			t.prevFloorInitialKilled = t.floorInitialKilled;
		}
		t.floorInitialKilled = false;
		t.floorDepth = Dungeon.depth;
		markMindFistInitialMobs( level );
	}

	/** 给当前楼层初始怪打标记（中途领悟第 4 项时补打）。 */
	public static void markMindFistInitialMobs( com.shatteredpixel.shatteredpixeldungeon.levels.Level level ) {
		if (level == null) return;
		for (Mob m : level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( m, Char.Property.BUILDING )) continue;
			if (Char.hasProp( m, Char.Property.MINIBOSS )) continue;
			Buff.affect( m, VoidFistMark.class );
		}
	}

	/** 初始怪死亡：记录本层已击杀初始怪，空无之拳解锁条件失败。 */
	public static void onMobDiedForVoidFist( Mob dead ) {
		if (dead == null || Dungeon.hero == null) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.MIND_FIST )) return;
		if (dead.buff( VoidFistMark.class ) == null) return;
		MindFistTracker t = MindFistTracker.get( Dungeon.hero );
		if (t != null) t.floorInitialKilled = true;
	}

	/** 无躁：空手时额外 +25% 暴击率。 */
	public static float mindFistCritBonus() {
		Hero hero = Dungeon.hero;
		if (hero == null) return 0f;
		if (!MindFistTracker.hasInsight( hero, MindFistTracker.Insight.WUZAO )) return 0f;
		if (!com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed( hero )) return 0f;
		return 0.25f;
	}

	/** 大魔法师之帽：发起选甲流程——有护甲弹选择窗；无护甲自动发一件三阶护甲（力量需求改10）。 */
	private static void startGreatMageHat( Hero hero ) {
		if (hero == null || Dungeon.hero != hero) return;
		if (!hasAnyArmor( hero )) {
			//无护甲兜底：随机三阶护甲（0级、未诅咒、已鉴定、掷词条），力量需求改为10
			Armor armor = Generator.randomTierArmor( 2 );
			if (armor != null) {
				armor.forcedSTR = GREAT_MAGE_HAT_FIXED_STR;
				if (armor.collect()) {
					GLog.p("大魔法师之帽：你没有护甲，已为你提供一件三阶护甲「" + armor.name() + "」，其力量需求已变为 10");
				} else {
					Dungeon.level.drop( armor, hero.pos ).sprite.drop( hero.pos );
					GLog.w("大魔法师之帽：背包已满，三阶护甲掉落在地面（其力量需求已变为 10）");
				}
			}
			return;
		}
		GameScene.selectItem( new GreatMageHatSelector( hero ) );
	}

	/** 是否有任意护甲（主背包+各类收纳袋+装备栏）。 */
	private static boolean hasAnyArmor( Hero hero ) {
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (it instanceof Armor) return true;
			}
		}
		return hero.belongings.armor != null;
	}

	/** 大魔法师之帽选甲：单选即刻结算；取消弹确认窗（防误触作废，荆棘护甲 BUG 211 口径）。 */
	private static class GreatMageHatSelector extends WndBag.ItemSelector {

		private final Hero hero;

		GreatMageHatSelector( Hero hero ) {
			this.hero = hero;
		}

		@Override
		public String textPrompt() {
			return "大魔法师之帽：选择 1 个护甲，其力量需求将永久变为 10";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return item instanceof Armor;
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) {
				//取消：弹确认窗，误触可继续选（天赋每局只触发一次，无法重来）
				Game.runOnRenderThread( new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndOptions( "大魔法师之帽",
								"要放弃本次选择吗？（放弃后本次不会调整任何护甲）",
								"继续选择护甲",
								"放弃" ) {
							@Override
							protected void onSelect( int index ) {
								super.onSelect( index );
								if (index == 0) {
									Game.runOnRenderThread( new Callback() {
										@Override
										public void call() {
											if (Dungeon.hero == hero) {
												GameScene.selectItem( new GreatMageHatSelector( hero ) );
											}
										}
									} );
								} else {
									GLog.w("大魔法师之帽：未选择护甲，本次不调整任何护甲（力量固定与法术增幅照常生效）");
								}
							}
						} );
					}
				} );
				return;
			}
			if (!(item instanceof Armor) || !hero.belongings.contains( item )) return;
			Armor armor = (Armor) item;
			armor.forcedSTR = GREAT_MAGE_HAT_FIXED_STR;
			GLog.p("大魔法师之帽：「" + armor.name() + "」的力量需求已永久变为 10");
		}
	}

	/** 白银锻炉：下次打开的宝箱为空。在 Heap.open 中调用，返回是否触发。 */
	public static boolean trySilverForgeEmptyChest(Hero hero, Heap chest) {
		SilverForgeBuff forge = hero.buff( SilverForgeBuff.class );
		if (forge != null && forge.chestPending){
			chest.items.clear();
			forge.chestPending = false;
			GLog.p("白银锻炉：宝箱是空的");
			return true;
		}
		return false;
	}

	/** 白银锻炉：获得装备时等级 +1（最多 3 次，每件装备只加成一次，防掉落重拾重复触发）。 */
	public static void trySilverForgeUpgrade(Hero hero, Item item) {
		if (hero == null || item == null || item.silverForgeBonus) return;
		if (!(item instanceof Weapon) && !(item instanceof Armor)
				&& !(item instanceof Ring) && !(item instanceof MissileWeapon)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.SILVER_FORGE)) return;
		SilverForgeBuff forge = hero.buff( SilverForgeBuff.class );
		if (forge != null && forge.charges > 0){
			item.upgrade();
			item.silverForgeBonus = true;
			forge.charges--;
			BuffIndicator.refreshHero();
			GLog.p("白银锻炉：装备等级 +1（剩余 " + forge.charges + " 次）");
		}
	}

	/** 遗物宝盒：发放 2 件随机装备（阶数随章节提升，无诅咒无附魔）和 2 瓶随机药水。 */
	private static void grantRelicBox(Hero hero) {
		//章节：每 5 层一章，阶数 = 章 + 1；1~5 层 1~2 阶，6~10 层 2~3 阶，11~15 层 3~4 阶，16 层起 4~5 阶
		int low = Math.min( 3, Dungeon.depth / 5 );
		int high = Math.min( 4, low + 1 );
		for (int i = 0; i < 2; i++){
			Item equip = randomRelicBoxEquip( low, high );
			if (equip == null) continue;
			equip.cursed = false;
			equip.cursedKnown = true;
			if (equip instanceof Weapon){
				((Weapon) equip).enchant( null );
			} else if (equip instanceof Armor){
				((Armor) equip).inscribe( null );
			}
			//若已选白银锻炉，遗物宝盒发放的装备同样消耗其 +1 次数
			trySilverForgeUpgrade( hero, equip );
			grantItem( hero, equip );
		}
		for (int i = 0; i < 2; i++){
			Item potion = Generator.randomUsingDefaults( Generator.Category.POTION );
			grantItem( hero, potion );
		}
		GLog.p("遗物宝盒：获得 2 件随机装备和 2 瓶随机药水");
	}

	/** 随机生成 1 件装备（武器/防具/戒指/投掷物），阶数 0~4。 */
	private static Item randomRelicBoxEquip() {
		return randomRelicBoxEquip( 0, 4 );
	}

	/** 随机生成 1 件装备（武器/防具/戒指/投掷物），阶数在 [lowTier, highTier] 内随机（0 基索引）。 */
	private static Item randomRelicBoxEquip(int lowTier, int highTier) {
		switch (Random.Int( 4 )){
			case 0: default:
				return Generator.randomTierWeapon( Random.IntRange( lowTier, highTier ) );
			case 1:
				return Generator.randomTierArmor( Random.IntRange( lowTier, highTier ) );
			case 2:
				return Generator.randomUsingDefaults( Generator.Category.RING );
			case 3:
				return Generator.randomUsingDefaults( Generator.misTiers[ Random.IntRange( lowTier, highTier ) ] );
		}
	}

	/** 发放物品：背包已满则掉落在英雄周围。 */
	private static void grantItem(Hero hero, Item item) {
		if (!item.collect()){
			Heap heap = Dungeon.level.drop( item, hero.pos );
			// 炼金时物品堆已存入楼层，返回地牢后才会创建精灵。
			if (heap.sprite != null) heap.sprite.drop( hero.pos );
			GLog.w("背包已满，物品掉落在地面");
		}
	}

	@SuppressWarnings({"unchecked"})
	/** 贪婪：随机一个武器/防具被附魔随机诅咒（优先已装备），并获得 2000 金币和 100 炼金能量。 */
	private static void greedCurse(Hero hero) {
		ArrayList<Item> candidates = new ArrayList<>();
		//优先已装备的武器/防具
		if (hero.belongings.weapon instanceof Weapon
				&& !(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick)){
			candidates.add( (Weapon) hero.belongings.weapon );
		}
		if (hero.belongings.armor != null){
			candidates.add( hero.belongings.armor );
		}
		//其次背包中的武器/防具
		for (Item it : hero.belongings.backpack.items){
			if ((it instanceof Weapon || it instanceof Armor)
					&& !(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick)){
				candidates.add( it );
			}
		}
		if (!candidates.isEmpty()){
			Item target = candidates.get( Random.Int( candidates.size() ) );
			if (target instanceof Weapon){
				((Weapon) target).enchant( Weapon.Enchantment.randomCurseFor( (Weapon) target ) );
				target.cursed = true;
				GLog.w("贪婪：武器「" + target.title() + "」被附魔随机诅咒");
			} else if (target instanceof Armor){
				((Armor) target).inscribe( Armor.Glyph.randomCurse() );
				target.cursed = true;
				GLog.w("贪婪：防具「" + target.title() + "」被附魔随机诅咒");
			}
		} else {
			GLog.w("贪婪：没有可附魔的武器或防具");
		}
		//词条挑战：金币增幅
		int greedGold = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain( 2000 );
		Dungeon.gold += greedGold;
		Dungeon.energy += 100;
		GLog.p("贪婪：获得 " + greedGold + " 金币和 100 炼金能量");
	}

	/** 矮人王的宝藏：发放 250 金币、50 炼金能量、1 张驱邪卷轴、1 张升级卷轴与 2 瓶随机药水。 */
	private static void grantDwarfKingTreasure(Hero hero) {
		//词条挑战：金币增幅
		Dungeon.gold += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain( 250 );
		Dungeon.energy += 50;

		ScrollOfRemoveCurse uncurse = new ScrollOfRemoveCurse();
		uncurse.identify();
		grantItem(hero, uncurse);

		ScrollOfUpgrade upgrade = new ScrollOfUpgrade();
		upgrade.identify();
		grantItem(hero, upgrade);

		for (int i = 0; i < 2; i++){
			grantItem(hero, Generator.randomUsingDefaults( Generator.Category.POTION ));
		}
		GLog.p("矮人王的宝藏：获得 250 金币、50 炼金能量、1 张驱邪卷轴、1 张升级卷轴和 2 瓶随机药水");
	}

	/** 破碎时钟：首次攻击每个敌人（无论命中与否）不消耗回合。由 Char.attack 在攻击前调用。 */
	public static void crackedClockOnAttack(Hero hero, Char enemy) {
		if (hero == null || enemy == null) return;
		//建筑单位（冰块等）不触发破碎时钟：首次免费攻击特性不该被冰块占用/消耗（玩家口径 2026-10-24）
		if (Char.hasProp(enemy, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.CRACKED_CLOCK)) return;
		CrackedClockBuff clock = Buff.affect(hero, CrackedClockBuff.class);
		if (clock.isFirstAttackOn(enemy.id())){
			clock.markAttacked(enemy.id());
			clock.armFreeAttack();
		}
	}

	/** 永恒燃烧：对攻击命中附带灼烧 7 回合（除法杖远程飞弹外，近战/投掷/符石等命中均触发）。由 Char.attack 命中后调用。 */
	public static void eternalFlameOnHit(Char attacker, Char defender) {
		if (attacker != Dungeon.hero || defender == null || !defender.isAlive()) return;
		//建筑单位（冰块等）不吃永恒燃烧：Buff 虽挂不上（BuildingUnit 拒绝一切 Buff），但日志会误报"目标被点燃"（玩家口径 2026-10-24）
		if (Char.hasProp(defender, Char.Property.BUILDING)) return;
		if (!Dungeon.hasLegendTalent(LegendTalent.ETERNAL_FLAME)) return;
		if (defender.buff(Burning.class) == null){
			Buff.affect(defender, Burning.class).reignite(defender, 7f);
			GLog.p("永恒燃烧：目标被点燃（灼烧 7 回合）");
		}
	}

	/**
	 * 进入新楼层：净化冷却重置 + 弹射物屏障血量刷新（仅真正下楼层时由 GameScene 调用）。
	 */
	public static void onFloorDescend(Hero hero) {
		if (hero == null) return;

		//悟心之拳·空无之拳（2026-11-19）：上一层未击杀初始怪 + 4 领悟 + 50 级 → 解锁
		MindFistTracker mf = MindFistTracker.get( hero );
		if (mf != null) {
			if (!mf.disabled && !mf.voidFistUnlocked && mf.insights.size() >= 4
					&& hero.lvl >= 50 && mf.floorDepth >= 0 && !mf.prevFloorInitialKilled) {
				mf.voidFistUnlocked = true;
				GLog.p( "空无之拳：心拳已至空无之境，你的非近战伤害无法再伤敌" );
			}
			mf.prevFloorInitialKilled = false;
			mf.floorInitialKilled = false;
			mf.floorDepth = Dungeon.depth;
		}

		//空手道精神（2026-11-19）：连续未装备武器的楼层计数
		KarateSpiritTracker.onFloorEntered( hero );

		//回本溯源（2026-11-09，2026-11-15 改为 50% 概率）：进入新楼层，随机一件已装备的3阶及以下非成长类武器或护甲 +1 级
		if (Dungeon.hasLegendTalent(LegendTalent.RETURN_TO_ORIGIN) && Random.Float() < 0.5f) {
			upgradeEquippedForReturnToOrigin(hero);
		}

		//净化：冷却重置（每层可再次触发）
		if (Dungeon.hasLegendTalent(LegendTalent.PURIFY)) {
			Buff.detach(hero, PurifyCooldownBuff.class);
		}

		//生命之泉：冷却按新楼层递减（经过 2 个新楼层后冷却完毕）
		if (Dungeon.hasLegendTalent(LegendTalent.LIFE_SPRING)) {
			LifeSpringCooldown springCd = hero.buff(LifeSpringCooldown.class);
			if (springCd != null) {
				springCd.onNewFloor();
			}
		}

		//弹射物屏障：血量刷新至 20+楼层数×3（屏障破碎后也会在新楼层重新生成）
		if (Dungeon.hasLegendTalent(LegendTalent.PROJECTILE_BARRIER)) {
			ProjectileBarrierBuff barrier = Buff.affect(hero, ProjectileBarrierBuff.class);
			boolean wasBroken = barrier.depleted() || barrier.maxHp() <= 0;
			barrier.refreshForFloor(Dungeon.depth);
			if (wasBroken) {
				GLog.p("弹射物屏障：新楼层，屏障恢复至 " + barrier.maxHp());
			}
		}

		//燃烧之血（战士专属）：到达新楼层恢复 6+15%已损生命值
		//（仅真正下楼 DECEND/坠落 FALL 时由 GameScene 调用，上楼/读档不会触发，无法反复上楼刷）
		if (hero.heroClass == HeroClass.WARRIOR
				&& Dungeon.hasLegendTalent(LegendTalent.BURNING_BLOOD)) {
			int lost = hero.HT - hero.HP;
			if (lost > 0) {
				int heal = Math.min(6 + (int) (lost * 0.15f), lost);
				if (heal > 0) {
					hero.heal( heal );
					hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
					GLog.p("燃烧之血：血脉燃烧，恢复 " + heal + " 点生命值");
				}
			}
		}

		//受伤（沉重石板诅咒）：改为按楼层持续，每进入一个新楼层减少一层，减完解除
		Wounded wounded = hero.buff(Wounded.class);
		if (wounded != null) {
			wounded.onNewFloor();
		}

		//吸血之牙（2026-11-04）：每层使用次数重置（冷却保留）
		if (Dungeon.hasLegendTalent(LegendTalent.VAMPIRIC_FANG)) {
			Buff.affect(hero, VampiricFangState.class).onNewFloor();
		}
		//暴上加暴（2026-11-04）：离开楼层清空叠加的暴击率
		Buff.detach(hero, CritStackBuff.class);
		//血球（2026-11-04）：每层掉落计数重置
		if (Dungeon.hasLegendTalent(LegendTalent.BLOOD_ORB)) {
			Buff.affect(hero, BloodOrbState.class).onNewFloor();
		}
		//饮血剑（2026-11-04）：每层战斗计数重置
		if (Dungeon.hasLegendTalent(LegendTalent.DRINK_BLOOD_SWORD)) {
			Buff.affect(hero, BloodDrinkSwordState.class).onNewFloor();
		}

		//当心蛋糕（2026-11-10）：每个新楼层生成 1~3 个（含 BOSS 层），并确保刷新计时器在身
		if (Dungeon.hasLegendTalent(LegendTalent.CAKE_ALERT)) {
			Buff.affect(hero, CakeAlertTracker.class);
			spawnCakes(Random.IntRange(1, 3));
		}

		//大地苏醒：清除未引爆标记（作废）；冷却回合保留
		EarthWakeTracker.onFloorDescend(hero);

		//灵视：进入下一个非BOSS楼层时，将距离入口最近的至多 8 个敌人生命值设为 1 并整层标记位置（一次性）
		triggerTrueSightFloorEffect(hero);

		//濒死反击（2026-12-02）：冷却按「真·新楼层」递减，经过 5 个新楼层后恢复可用
		if (Dungeon.legendDyingCounterCooldown > 0) {
			Dungeon.legendDyingCounterCooldown--;
			if (Dungeon.legendDyingCounterCooldown <= 0) {
				Dungeon.legendDyingCounterUsed = false;
				GLog.p("濒死反击：冷却完毕，可以再次抵挡致死伤害");
			}
		}
	}

	/**
	 * 灵视·楼层效果（一次性）：选定灵视后进入的第一个非BOSS楼层，
	 * 将距离入口（英雄进入位置）最近的至多 8 个敌对单位当前生命值设为 1，
	 * 并挂 TrueSightMark 使 Level.updateFieldOfView 整层持续显示其位置。
	 * BOSS 楼层跳过（pending 保持，等下一个非BOSS楼层）。
	 */
	private static void triggerTrueSightFloorEffect(Hero hero) {
		TrueSight sight = hero.buff(TrueSight.class);
		if (sight == null || !sight.isPendingFloorEffect()) return;
		if (Dungeon.bossLevel() || Dungeon.level == null) return; //BOSS 楼层跳过

		ArrayList<Mob> candidates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			//地牢对弈棋子不走这套全局压血：它们的目标是对方棋子，被压成 1 血会直接破坏对弈数值
			if (m.chessUnit != null) continue;
			if (m.alignment == Char.Alignment.ENEMY && m.isAlive()
					&& !Char.hasProp(m, Char.Property.BOSS)
					&& !Char.hasProp(m, Char.Property.OBJECT)) {
				//灵视削弱每个单位限一次：已经带「 weakened 」标记的单位不再进入候选
				TrueSightMark old = m.buff(TrueSightMark.class);
				if (old != null && old.weakened()) continue;
				candidates.add(m);
			}
		}
		//按与入口（英雄进入位置）的距离升序，取最近的至多 8 个
		candidates.sort((a, b) -> Integer.compare(
				Dungeon.level.distance(hero.pos, a.pos),
				Dungeon.level.distance(hero.pos, b.pos)));
		int count = Math.min(8, candidates.size());
		for (int i = 0; i < count; i++) {
			Mob m = candidates.get(i);
			//最大生命值 -10%（每单位仅结算一次，不叠加）
			m.HT = Math.max(1, Math.round(m.HT * 0.9f));
			m.HP = 1;
			TrueSightMark mark = Buff.affect(m, TrueSightMark.class);
			mark.markWeakened();
		}
		//灵视（2026-11-09 调整）：触发时显型该层所有仍处于隐藏状态的陷阱
		int revealedTraps = 0;
		for (Trap t : Dungeon.level.traps.valueList()) {
			if (t != null && t.active && !t.visible) {
				t.reveal();
				revealedTraps++;
			}
		}
		sight.markFloorEffectTriggered();
		if (count > 0) {
			GLog.p("灵视：本层 " + count + " 个敌人的生命值被削弱至 1、最大生命值 -10%、造成的伤害 -10%，其位置已在地图上标记"
					+ (revealedTraps > 0 ? "；同时显型了 " + revealedTraps + " 个陷阱" : ""));
		} else if (revealedTraps > 0) {
			GLog.p("灵视：本层已显型 " + revealedTraps + " 个陷阱");
		}
	}

	/**
	 * 愤怒（战士专属）：每损失 10% 生命值提升 5% 伤害。
	 * 覆盖英雄造成的所有对敌伤害（近战/投掷/法杖/技能/法术等），由 Char.damage 对敌结算时调用。
	 * 排除：召唤物等其他角色造成的伤害、状态伤害(DOT)、陷阱伤害。
	 */
	public static int onRageDamage(Char victim, int dmg, Object src) {
		if (dmg <= 0 || Dungeon.hero == null) {
			return dmg;
		}
		//只作用于对敌伤害（英雄自身/盟友受到的伤害不放大）
		if (victim == null || victim.alignment != Char.Alignment.ENEMY) {
			return dmg;
		}
		//判定伤害来源是否属于英雄本体：英雄直接攻击(Hero) / 法杖、技能、法术、物品等
		//（目标为敌人时，此类非角色来源必然来自英雄方）；排除召唤物(其他Char)、状态伤害(Buff)、陷阱(Trap)
		boolean fromHero;
		if (src == Dungeon.hero) {
			fromHero = true;
		} else if (src instanceof Char) {
			fromHero = false;
		} else if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource) {
			//火焰打击(50)：火焰元素源是 Burning 子类（属 DOTbuff），须先于 DOT 排除判定，按"英雄本人造成"享受伤害增幅·愤怒
			fromHero = true;
		} else if (src instanceof Buff.DOTbuff || src instanceof Trap) {
			fromHero = false;
		} else {
			fromHero = true;
		}
		if (!fromHero) {
			return dmg;
		}
		//数值统一取自 DamageAmpStats：
		// · 传奇天赋·愤怒（WRATH，战士专属：每损失 10% 生命 +5%）
		// · 词条·愤怒（65 防具技能词条：每损失 5% 生命 +值%；不限职业/天赋）
		// · 机关师专精代价（建筑学博士 -25% / 机甲驾驶员 -35% 本体伤害）
		//各自独立乘区、可叠加。
		float wrath = DamageAmpStats.wrathBonus( Dungeon.hero );
		float anger = DamageAmpStats.affixAngerBonus( Dungeon.hero );
		//奇变偶不变（饰品）：战斗奇数回合减幅、偶数回合增幅（作用于全部对敌伤害）
		float oddEven = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddEvenTracker
				.damageFactor( Dungeon.hero );
		float bodyPenalty = DamageAmpStats.subclassBodyPenalty( Dungeon.hero );
		if (wrath <= 0f && anger <= 0f && oddEven == 1f && bodyPenalty <= 0f) {
			return dmg;
		}
		return Math.round(dmg * (1f + wrath) * (1f + anger) * oddEven * (1f - bodyPenalty));
	}

	/**
	 * 净化：受到负面状态/状态伤害时触发净化屏障（20 回合，冷却 500）。
	 * 触发同时清除身上已有负面状态。返回是否成功触发。
	 * @param justAdded 当前正在被附加的负面 buff（由 Char.add 传入）。
	 *                   该 buff 刚进入列表、其调用方可能仍持有引用，必须跳过不去 detach，
	 *                   否则会破坏调用方后续流程（NPE/卡死）。
	 */
	public static boolean onPurifyTrigger(Hero hero, Buff justAdded) {
		if (hero == null || !Dungeon.hasLegendTalent(LegendTalent.PURIFY)) return false;
		if (purifying) return hero.buff(PurifyBarrierBuff.class) != null; //防重入
		purifying = true;
		try {
			if (hero.buff(PurifyBarrierBuff.class) != null) return false; //屏障已激活
			if (hero.buff(PurifyCooldownBuff.class) != null) return false; //冷却中

			Buff.affect(hero, PurifyBarrierBuff.class);
			Buff.affect(hero, PurifyCooldownBuff.class);

			//立即净化：清除身上已有负面状态（跳过当前正在附加的那一个）
			int cleansed = 0;
			for (Buff b : hero.buffs().toArray(new Buff[0])) {
				if (b.type == Buff.buffType.NEGATIVE && b != justAdded
						//不朽之渴：斗篷自带的渴血计时不属于可净化负面状态
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)
						//死亡挑战倒计时不可被净化（2026-11-29 玩家口径）
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff)) {
					b.detach();
					cleansed++;
				}
			}
			BuffIndicator.refreshHero();
			GLog.p("净化：净化屏障激活（20 回合），已净化 " + cleansed + " 个负面状态");
			return true;
		} finally {
			purifying = false;
		}
	}

	private static boolean purifying = false;

	/**
	 * 净化：状态伤害(DOT)处理。
	 * 屏障激活期间 DOT 伤害归零；未激活时受 DOT 伤害触发屏障（本次伤害一并被净化）。
	 */
	public static int onPurifyDot(Hero hero, int dmg, Object src) {
		if (hero == null || dmg <= 0 || !(src instanceof Buff.DOTbuff)) return dmg;
		if (!Dungeon.hasLegendTalent(LegendTalent.PURIFY)) return dmg;
		if (hero.buff(PurifyBarrierBuff.class) != null) {
			return 0; //屏障期间状态伤害无效
		}
		if (onPurifyTrigger(hero, null)) {
			return 0; //受状态伤害触发屏障，本次伤害被净化
		}
		return dmg;
	}

	/**
	 * 弹射物屏障：玩家受到远程弹道伤害时，优先由屏障承担。
	 * 返回吸收后剩余的溢出伤害（屏障完全吸收返回 0）。
	 */
	public static int onProjectileBarrierBlock(Hero hero, int dmg, Object src) {
		if (hero == null || dmg <= 0) return dmg;
		if (!Dungeon.hasLegendTalent(LegendTalent.PROJECTILE_BARRIER)) return dmg;
		if (!isRangedAttack(src, hero)) return dmg;
		ProjectileBarrierBuff barrier = hero.buff(ProjectileBarrierBuff.class);
		if (barrier == null || barrier.depleted()) return dmg;

		int overflow = barrier.absorb(dmg);
		int absorbed = dmg - overflow;
		if (barrier.depleted()) {
			barrier.detach();
			GLog.w("弹射物屏障：屏障被击碎");
		} else {
			GLog.p("弹射物屏障：吸收 " + absorbed + " 点远程伤害（剩余 " + barrier.hp() + "/" + barrier.maxHp() + "）");
		}
		return overflow;
	}

	/**
	 * 远程弹道攻击判定：法杖 / 投掷武器 / 陷阱 / AntiMagic 注册的远程魔法弹 / 距离>1 格的远程攻击。
	 */
	private static boolean isRangedAttack(Object src, Char hero) {
		if (src instanceof Wand || src instanceof MissileWeapon || src instanceof Trap) return true;
		if (src != null && AntiMagic.RESISTS.contains(src.getClass())) return true;
		if (src instanceof Char && hero != null && Dungeon.level != null
				&& hero.pos >= 0 && hero.pos < Dungeon.level.length()) {
			Char attacker = (Char) src;
			return !Dungeon.level.adjacent(attacker.pos, hero.pos);
		}
		return false;
	}

	/**
	 * 传奇天赋魔法伤害标记：作为 Char.damage 的伤害源传入，
	 * 使彗星/艾黎的追加伤害按魔法伤害结算与显示（可被反魔法符文/奥术护甲减免）。
	 * 已注册到 AntiMagic.RESISTS（同原版萨满 EarthenBolt、术士 DarkBolt 的做法）。
	 */
	public static class LegendMagic{}

	/** 连打触发的物理伤害来源（用于避免连打易伤放大自身触发的伤害、避免重复计数）。 */
	public static class ComboStrikeDamage {}

	// ==================== 回本溯源 / 盘龙决（2026-11-09） ====================

	/**
	 * 背包（不含装备位）中 3 阶以下的武器/防具件数。
	 * 用于回本溯源 / 盘龙决的刷新权重回补，背包口径与「修改现实」一致（getBags）。
	 */
	public static int backpackTierBelow3GearCount() {
		Hero hero = Dungeon.hero;
		if (hero == null) return 0;
		int count = 0;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				int tier = gearTier(it);
				if (tier > 0 && tier < 3) count++;
			}
		}
		return count;
	}

	/**
	 * 携带的近战武器中，3 阶及以下且可升级（非成长类）的等级之和。
	 * 盘龙决伤害的「总等级」口径。
	 */
	public static int carriedTierLe3WeaponLevelSum() {
		Hero hero = Dungeon.hero;
		if (hero == null) return 0;
		int sum = 0;
		for (Item it : hero.belongings) {
			if (it instanceof MeleeWeapon && it.isUpgradable()) {
				int tier = ((MeleeWeapon) it).tier;
				if (tier > 0 && tier <= 3) sum += it.level();
			}
		}
		return sum;
	}

	private static int gearTier(Item it) {
		if (it instanceof MeleeWeapon) return ((MeleeWeapon) it).tier;
		if (it instanceof MissileWeapon) return ((MissileWeapon) it).tier;
		if (it instanceof Armor) return ((Armor) it).tier;
		return -1;
	}

	/** 第 2 次（普通 7 / 混沌 6）或第 3 次（普通 16 / 混沌 11）天赋选择。 */
	private static boolean isSecondOrThirdTalentSelection() {
		boolean chaos = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON);
		return Dungeon.depth == (chaos ? 6 : 7) || Dungeon.depth == (chaos ? 11 : 16);
	}

	/** 新楼层仅随机升级一件已装备、三阶及以下的非成长装备。 */
	private static void upgradeEquippedForReturnToOrigin(Hero hero) {
		ArrayList<Item> eligible = new ArrayList<>();
		Item[] equipped = {hero.belongings.weapon(), hero.belongings.secondWep(), hero.belongings.armor()};
		for (Item item : equipped) {
			if (item != null && !eligible.contains(item) && returnToOriginEligible(item)) {
				eligible.add(item);
			}
		}
		if (!eligible.isEmpty()) {
			Item item = Random.element(eligible);
			upgradeItemPreserving(item, 1);
			GLog.p("回本溯源：随机使已装备的「" + item.name() + "」提升 1 级");
		}
	}

	/**
	 * 回本溯源口径（2026-11-15 用户要求）：3 阶及以下、可升级，但排除
	 * 法师初始法杖（MagesStaff）、亡灵术士初始法杖（黑暗权杖 DarkStaff）、成长型武器
	 * （成长之矛 / 塞尔达之剑 / 神王之剑；其余“不可用升级卷轴升级者”由 isUpgradable 统一排除）。
	 * 2026-11-18：可被【升级套件】进阶的武器/护甲同样排除（隐藏规则，不写入描述与选择提示）。
	 */
	private static boolean returnToOriginEligible(Item item) {
		if (item == null || !item.isUpgradable()) return false;
		if (item instanceof MagesStaff || item instanceof DarkStaff) return false;
		if (item instanceof GrowthSpear || item instanceof ZeldaSword || item instanceof GodKingSword) return false;
		if (UpgradeKit.canUpgrade(item)) return false;
		int tier = gearTier(item);
		return tier > 0 && tier <= 3;
	}

	private static void startReturnToOriginSelect(Hero hero) {
		if (hero == null) return;
		GameScene.selectItem(new ReturnToOriginSelector(hero));
	}

	/** 回本溯源选中时的单选：3 阶及以下装备，1~2 阶 +3，3 阶 +2。 */
	private static class ReturnToOriginSelector extends WndBag.ItemSelector {

		private final Hero hero;

		ReturnToOriginSelector(Hero hero) {
			this.hero = hero;
		}

		@Override
		public String textPrompt() {
			return "回本溯源：选择 1 件 3 阶及以下的装备（法师之杖、黑暗权杖与成长型武器除外；1~2阶 +3级，3阶 +2级）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return returnToOriginEligible(item);
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) return; //取消：不结算
			if (!hero.belongings.contains(item)) return;
			int levels = gearTier(item) <= 2 ? 3 : 2;
			upgradeItemPreserving(item, levels);
			GLog.p("回本溯源：" + item.name() + " 提升 " + levels + " 级");
		}
	}

	/** 升 N 级：好附魔/刻印在升级过程中保留（同微型锻炉口径）。 */
	private static void upgradeItemPreserving(Item item, int levels) {
		for (int i = 0; i < levels; i++) {
			if (item instanceof Weapon && ((Weapon) item).hasGoodEnchant()) {
				((Weapon) item).upgrade(true);
			} else if (item instanceof Armor && ((Armor) item).hasGoodGlyph()) {
				((Armor) item).upgrade(true);
			} else {
				item.upgrade();
			}
		}
	}

	// ==================== 微型锻炉：连续选择 2 件可升级装备各 +1 级 ====================

	/** 微型锻炉：发起"选择 2 件可升级且等级<5 的装备"流程。 */
	private static void startMiniForge(Hero hero) {
		if (hero == null) return;
		GameScene.selectItem(new MiniForgeSelector(hero, new ArrayList<Item>()));
	}

	/** 微型锻炉两连选：不可重复，结算前校验全部仍在背包，否则整体作废。 */
	private static class MiniForgeSelector extends WndBag.ItemSelector {

		private final Hero hero;
		private final ArrayList<Item> picked;

		MiniForgeSelector(Hero hero, ArrayList<Item> picked) {
			this.hero = hero;
			this.picked = picked;
		}

		@Override
		public String textPrompt() {
			return "微型锻炉：选择可升级且等级<5的装备（" + picked.size() + "/2）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item != null && !picked.contains(item) && item.isUpgradable() && item.level() < 5;
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) return; //取消：放弃，不结算
			if (!hero.belongings.contains(item)) return; //已不在背包/装备栏
			picked.add(item);
			if (picked.size() < 2) {
				final ArrayList<Item> next = picked;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.selectItem(new MiniForgeSelector(hero, next));
					}
				});
			} else {
				completeMiniForge(hero, picked);
			}
		}
	}

	/** 微型锻炉结算：各 +1 级（好附魔/刻印保留）。 */
	private static void completeMiniForge(Hero hero, ArrayList<Item> picked) {
		//结算前校验全部仍在背包，否则整体作废
		for (Item it : picked) {
			if (!hero.belongings.contains(it)) return;
		}
		for (Item it : picked) {
			if (it instanceof Weapon && ((Weapon) it).hasGoodEnchant()) {
				((Weapon) it).upgrade(true);
			} else if (it instanceof Armor && ((Armor) it).hasGoodGlyph()) {
				((Armor) it).upgrade(true);
			} else {
				it.upgrade();
			}
		}
		GLog.p("微型锻炉：已为 " + picked.size() + " 件装备各提升 1 级");
	}

	// ==================== 词缀添加：选择 1 件可加词缀物品 -> 上限永久 -1 -> 随机加词条 ====================

	/** 词缀添加：发起"选择 1 件可添加词缀的物品"流程。 */
	private static void startAffixAdd(Hero hero) {
		if (hero == null) return;
		GameScene.selectItem(new AffixAddSelector());
	}

	/** 词缀添加选物：武器/护甲/法杖/神器（已鉴定）。选中后上限永久 -1，再随机加 min(2, 减后上限) 条词条。 */
	private static class AffixAddSelector extends WndBag.ItemSelector {

		@Override
		public String textPrompt() {
			return "词缀添加：选择 1 件可添加词缀的物品";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return XinhuaDictionary.isApplicable(item) && item.isIdentified();
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || !XinhuaDictionary.isApplicable(item) || !item.isIdentified()) return;
			//词缀数上限永久 -1
			item.increaseAffixCapPenalty();
			int cap = AffixRoller.maxCountFor(item);
			int add = (cap <= 1) ? 1 : 2;
			TrollCraftsman.addRandomAffixes(item, add);
			Item.updateQuickslot();
			GLog.p("词缀添加：词缀数上限 -1，随机添加 " + add + " 个词缀");
		}
	}

	// ==================== 我独自升级：3 件武器候选 ====================

	/** 生成 3 件互不重复的近战/特殊武器候选（当前楼层可掉落阶数，无诅咒，已鉴定）。 */
	public static ArrayList<Item> soloLevelingCandidates() {
		ArrayList<Item> result = new ArrayList<>();
		int floorSet = Math.min( 4, Math.max( 0, Dungeon.depth / 5 ) );
		for (int tries = 0; tries < 120 && result.size() < 3; tries++) {
			MeleeWeapon w = Generator.randomWeapon( floorSet, false );
			if (w == null || !w.isUpgradable()) continue;
			boolean dup = false;
			for (Item it : result) {
				if (it.getClass() == w.getClass()) {
					dup = true;
					break;
				}
			}
			if (dup) continue;
			w.cursed = false;
			w.cursedKnown = true;
			w.level( 0 );
			w.identify( false );
			result.add( w );
		}
		return result;
	}

	// ==================== 悟心之拳：领悟选择 ====================

	/** 弹出剩余领悟 4/3/2/1 选 1 窗（强制选择，不提供取消）。 */
	public static void showMindFistInsightSelection( Hero hero ) {
		if (hero == null || !Dungeon.hasLegendTalent( LegendTalent.MIND_FIST )) return;
		MindFistTracker t = MindFistTracker.get( hero );
		if (t == null || t.disabled) return;

		final ArrayList<MindFistTracker.Insight> remaining = new ArrayList<>();
		for (MindFistTracker.Insight i : MindFistTracker.Insight.values()) {
			if (!t.insights.contains( i )) remaining.add( i );
		}
		if (remaining.isEmpty()) return;

		String[] options = new String[remaining.size()];
		for (int i = 0; i < remaining.size(); i++) {
			options[i] = MindFistTracker.title( remaining.get( i ) );
		}

		//2026-11-20 修复：这里原先把英雄精灵当图标传给 WndOptions（首参是 Image，不是"关联精灵"）。
		//IconTitle 会把 hero.sprite 从场景重新挂到窗口下，窗口一关就随窗口 destroy →
		//CharSprite.destroy() 把 ch.sprite 置 null：英雄模型消失，之后每次移动都在
		//Hero.getCloser 的 sprite.move 上 NPE，动作收不了尾 → 整局卡死。
		GameScene.show( new WndOptions( "悟心之拳", "选择 1 项领悟", options ) {
			@Override
			protected void onSelect( int index ) {
				if (index < 0 || index >= remaining.size()) return;
				MindFistTracker tracker = MindFistTracker.get( hero );
				if (tracker == null || tracker.disabled) return;
				MindFistTracker.Insight picked = remaining.get( index );
				if (!tracker.insights.add( picked )) return;
				if (picked == MindFistTracker.Insight.WUWEI) {
					Buff.affect( hero, MindFistNoAction.class );
				}
				GLog.p( "悟心之拳：领悟「" + MindFistTracker.title( picked ) + "」" );
				//全部 4 项领悟完成：给当前楼层初始怪补打空无之拳标记
				if (tracker.insights.size() >= 4 && Dungeon.level != null) {
					tracker.floorInitialKilled = false;
					tracker.floorDepth = Dungeon.depth;
					markMindFistInitialMobs( Dungeon.level );
				}
			}
		} );
	}

	// ==================== 变废为宝：连续选择 3 件武器/装备销毁 ====================

	/** 变废为宝：发起"选择 3 件武器/装备销毁"流程。 */
	private static void startRecycleTreasure(Hero hero) {
		if (hero == null) return;
		GameScene.selectItem(new RecycleTreasureSelector(hero, new ArrayList<Item>()));
	}

	/** 变废为宝三连选：不可重复，结算前校验全部仍在背包，否则整体作废。 */
	private static class RecycleTreasureSelector extends WndBag.ItemSelector {

		private final Hero hero;
		private final ArrayList<Item> picked;

		RecycleTreasureSelector(Hero hero, ArrayList<Item> picked) {
			this.hero = hero;
			this.picked = picked;
		}

		@Override
		public String textPrompt() {
			return "变废为宝：选择要销毁的武器/装备（" + picked.size() + "/3）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item != null && !picked.contains(item) && isDestroyable(item);
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) return; //取消：放弃，不结算
			if (!hero.belongings.contains(item)) return;
			picked.add(item);
			if (picked.size() < 3) {
				final ArrayList<Item> next = picked;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.selectItem(new RecycleTreasureSelector(hero, next));
					}
				});
			} else {
				completeRecycleTreasure(hero, picked);
			}
		}
	}

	/** 可销毁：可升级的近战武器/投掷武器/护甲。 */
	private static boolean isDestroyable(Item item) {
		return (item instanceof MeleeWeapon || item instanceof MissileWeapon || item instanceof Armor)
				&& item.isUpgradable();
	}

	/** 变废为宝结算：销毁三件，阶数之和≥9 时获得 2 个已鉴定升级卷轴。 */
	private static void completeRecycleTreasure(Hero hero, ArrayList<Item> picked) {
		//结算前校验全部仍在背包，否则整体作废
		for (Item it : picked) {
			if (!hero.belongings.contains(it)) return;
		}

		int tierSum = 0;
		for (Item it : picked) {
			tierSum += itemTier(it);
			//装备中的先卸下；护甲破损封印单独掉落（回收锻炉先例）
			if (it.isEquipped(hero)) {
				((EquipableItem) it).doUnequip(hero, false);
			}
			it.detachAll(hero.belongings.backpack);
			if (it instanceof Armor) {
				BrokenSeal seal = ((Armor) it).checkSeal();
				if (seal != null) {
					Dungeon.level.drop(seal, hero.pos).sprite.drop();
				}
			}
		}

		if (tierSum >= 9) {
			for (int i = 0; i < 2; i++) {
				ScrollOfUpgrade su = new ScrollOfUpgrade();
				su.identify();
				if (!su.collect()) {
					Dungeon.level.drop(su, hero.pos).sprite.drop(hero.pos);
				}
			}
			GLog.p("变废为宝：三件装备阶数之和 " + tierSum + "（≥9），获得 2 个升级卷轴");
		} else {
			GLog.w("变废为宝：三件装备阶数之和 " + tierSum + "（不足 9），未获得升级卷轴");
		}
	}

	/** 物品阶级（tier）：武器/护甲按各自阶数。 */
	private static int itemTier(Item item) {
		if (item instanceof MeleeWeapon) return ((MeleeWeapon) item).tier;
		if (item instanceof MissileWeapon) return ((MissileWeapon) item).tier;
		if (item instanceof Armor) return ((Armor) item).tier;
		return 0;
	}

	// ==================== 第十二期辅助方法 ====================

	/** 回归基本功：强制卸下已装备的 4~5 阶近战武器/护甲（投掷武器/法杖不限）。背包满则掉落原地。 */
	public static void forceUnequipRestrictedGear(Hero hero) {
		if (hero == null || hero.belongings == null) return;
		//主手武器
		if (hero.belongings.weapon() != null && isRestrictedGear(hero.belongings.weapon())) {
			Item w = hero.belongings.weapon();
			((EquipableItem) w).doUnequip(hero, false);
			if (!w.collect()) {
				Dungeon.level.drop(w, hero.pos).sprite.drop();
				GLog.w("回归基本功：背包已满，" + w.title() + " 掉落在地面");
			} else {
				GLog.p("回归基本功：卸下 " + w.title());
			}
		}
		//副手武器
		if (hero.belongings.secondWep() != null && isRestrictedGear(hero.belongings.secondWep())) {
			Item w = hero.belongings.secondWep();
			((EquipableItem) w).doUnequip(hero, false);
			if (!w.collect()) {
				Dungeon.level.drop(w, hero.pos).sprite.drop();
				GLog.w("回归基本功：背包已满，" + w.title() + " 掉落在地面");
			} else {
				GLog.p("回归基本功：卸下 " + w.title());
			}
		}
		//护甲
		if (hero.belongings.armor != null && isRestrictedGear(hero.belongings.armor)) {
			Item a = hero.belongings.armor;
			((EquipableItem) a).doUnequip(hero, false);
			if (!a.collect()) {
				Dungeon.level.drop(a, hero.pos).sprite.drop();
				GLog.w("回归基本功：背包已满，" + a.title() + " 掉落在地面");
			} else {
				GLog.p("回归基本功：卸下 " + a.title());
			}
		}
	}

	/** 是否为回归基本功限制的装备：4~5 阶近战武器/护甲（投掷武器、法杖不限）。 */
	public static boolean isRestrictedGear(Item item) {
		if (item == null) return false;
		if (item instanceof MagesStaff) return false; //法杖无阶数
		if (item instanceof MissileWeapon) return false; //投掷武器不限
		if (item instanceof MeleeWeapon) return ((MeleeWeapon) item).tier >= 4;
		if (item instanceof Armor) return ((Armor) item).tier >= 4;
		return false;
	}

	// ==================== 花园全解锁 -> 第 1 层额外传说天赋选择 ====================

	/** 花园全解锁后第 1 层额外传说天赋选择：池子 = 已解锁的花园天赋。
	 *  @return 是否真的弹出了选择窗（false = 未弹：场景不符/窗已在屏/池空；池空时已写消费标记并补弹挂起的变形窗） */
	public static boolean showGardenExtraSelection() {
		if (Dungeon.chessBlocksLegendTalents()) return false;
		if (Dungeon.hero == null) return false;
		//防御性前置判定（2026-10-13 审计）：只在"第 1 层 + 主线分支 + 花园满解锁"适用，
		//防跨档残留的挂起标记在错误楼层误弹（不消费标记，仅继续补弹挂起的变形窗）
		if (Dungeon.depth != 1 || Dungeon.branch != 0
				|| !com.shatteredpixel.shatteredpixeldungeon.MetaProgress.allGardenTalentsUnlocked()){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowPendingInitial( Dungeon.hero );
			return false;
		}
		//防重入（2026-10-13 审计）：延迟回调（maybeShowPendingLegendSelection）执行时若本窗已在屏，
		//不再叠第二个花园窗（双窗会让同一次"额外选择"被拿两次）
		if (WndChooseTalent.gardenIsShown()) return false;
		//混沌召唤：质变后留下的"下一次传说天赋选择被吞噬"标记，同样作用于花园额外选择（一次性）。
		//写消费标记 + 补弹挂起的变形窗：本次不弹窗、不发放天赋，保证再下一次选择正常
		if (tryConsumeChaosDevourNotice()) {
			Dungeon.legendGardenOffered = true;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowPendingInitial( Dungeon.hero );
			return false;
		}
		ArrayList<LegendTalent> pool = LegendTalent.unlockedPool();
		//局外天赋（基础培养基/土地改革/雨天/土豆）不进选择池；延迟等待只属于三次正式选择
		pool.removeIf( LegendTalent::isGardenOnly );
		pool.remove( LegendTalent.DELAY_WAIT );
		//池空（理论上不可达：满解锁时池必非空；防御性处理）：视同已消费，并补弹挂起的变形选择窗。
		//若不消费标记，进层/补检会反复尝试；而挂起链（maybeShowPendingLegendSelection）在"没弹窗"
		//时不会再有"窗口关闭事件"，会导致变形窗的补弹被永久跳过（2026-10-13 审计修复）。
		if (pool.isEmpty()) {
			Dungeon.legendGardenOffered = true;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowPendingInitial( Dungeon.hero );
			return false;
		}
		ArrayList<LegendTalent> exclude = new ArrayList<>();
		for (String n : Dungeon.chosenLegendTalents) {
			LegendTalent lt = LegendTalent.byName( n );
			if (lt != null) exclude.add( lt );
		}
		//消费标记改为"关闭才写"（WndChooseTalent.writeConsumeMarker -> legendGardenOffered，2026-10-13 审计）：
		//未交互被落盘/场景重建时不再吞掉这次花园额外选择
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;
		GameScene.show( new WndChooseTalent( exclude, pool, true ) );
		return true;
	}

	/**
	 * 黑龙水晶：每局额外一次花园天赋选择（独立消费标记，可与「静秘花园」额外选择叠加）。
	 * 第 1 层持有则第 1 层触发；之后获得则从后续层起触发（进层检查分支内调用）。
	 */
	public static boolean showCrystalExtraSelection() {
		if (Dungeon.chessBlocksLegendTalents()) return false;
		if (Dungeon.hero == null) return false;
		//宝可梦模式：传说天赋选择整体禁用
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) {
			Dungeon.legendCrystalPending = false;
			return false;
		}
		if (Dungeon.depth < 1 || Dungeon.branch != 0) {
			Dungeon.legendCrystalPending = false;
			return false;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BlackDragonCrystal.held()
				|| Dungeon.legendCrystalOffered) {
			Dungeon.legendCrystalPending = false;
			return false;
		}
		//2026-11-22 修复：已有传说窗在屏时不再直接丢弃本次水晶选择，
		//而是挂起，等当前窗关闭后由 maybeShowPendingLegendSelection 按顺序补弹
		//（典型：第 1 层「静秘花园」额外选择与黑龙水晶额外选择同时到期）。
		if (WndChooseTalent.anyLegendWindowShown()) {
			Dungeon.legendCrystalPending = true;
			return false;
		}

		ArrayList<LegendTalent> pool = LegendTalent.unlockedPool();
		pool.removeIf(LegendTalent::isGardenOnly);
		pool.remove(LegendTalent.DELAY_WAIT);
		if (pool.isEmpty()) {
			//无可选天赋：视同已消费，避免每次进层反复尝试
			Dungeon.legendCrystalOffered = true;
			Dungeon.legendCrystalPending = false;
			return false;
		}
		ArrayList<LegendTalent> exclude = new ArrayList<>();
		for (String n : Dungeon.chosenLegendTalents) {
			LegendTalent lt = LegendTalent.byName(n);
			if (lt != null) exclude.add(lt);
		}
		Dungeon.legendCrystalPending = false;
		GameScene.show(new WndChooseTalent(exclude, pool, false, false, true));
		return true;
	}

	/**
	 * 统一补弹链：任何传说天赋选择窗关闭后调用，按优先级依次补弹挂起的额外选择：
	 * 花园额外选择 → 黑龙水晶额外选择 → 奖励性额外选择（福星 2500 层）→ 变怪物挑战初始选择。
	 * <p>2026-11-22：原实现只处理花园一个挂起位，导致「花园 + 黑龙水晶」或「主选择 + 花园 + 水晶」
	 * 同层到期时，后到期的选择被直接略过（要等下一次进层/重建才可能补回）。
	 */
	public static void maybeShowPendingLegendSelection() {
		if (Dungeon.chessBlocksLegendTalents()) return;
		//⓪正式选择（第 1/2/3 次）：被在屏窗口挡住时挂起，按 主→第二→第三 顺序补弹。
		//典型：试炼之地一次到达第 7/16 层时多次选择同时到期；读档恢复的奖励窗挡住当层主选择。
		if (Dungeon.legendPrimaryPending != 0) {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.showPendingLegendPrimarySelection();
				}
			});
			return;
		}
		//①花园额外选择（混沌地牢第 1 层主选择关闭后 / 其它窗占用时挂起）
		if (Dungeon.legendGardenPending && !Dungeon.legendGardenOffered) {
			Dungeon.legendGardenPending = false;
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					if (Dungeon.hero == null) {
						//场景切换间隙（极窄）：恢复挂起标记，等下次窗口关闭/进层补弹，避免挂起链断掉（2026-10-13 审计）
						Dungeon.legendGardenPending = true;
						return;
					}
					showGardenExtraSelection();
				}
			});
			//花园窗弹出后：它关闭时会再次走本方法，届时再补弹后续挂起项
			return;
		}
		//②黑龙水晶额外选择：此前被其它传说窗挡住，按顺序补弹
		if (Dungeon.legendCrystalPending && !Dungeon.legendCrystalOffered) {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					showCrystalExtraSelection();
				}
			});
			return;
		}
		//③奖励性额外选择（福星 2500 层）：多个奖励排队时逐个弹出
		if (Dungeon.legendBonusPending > 0) {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					showQueuedBonusSelection();
				}
			});
			return;
		}
		//③.5延迟等待排期的额外选择：与正式选择同层到期时，待正式选择关闭后补弹
		if (Dungeon.legendDelayPending > 0 && isDelaySelectionDue()) {
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					showDelayExtraSelection();
				}
			});
			return;
		}
		//④变怪物挑战：初始变形选择若因本层传说窗挂起（混沌第1层），待所有传说窗关闭后补弹
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.maybeShowPendingInitial( Dungeon.hero );
			}
		});
	}

	/**
	 * 从奖励性额外选择队列中取一次并弹出（无窗时）。
	 * 若执行时又出现别的传说窗，则保留计数，等当前窗关闭后由补弹链再次调用。
	 */
	public static void showQueuedBonusSelection() {
		if (Dungeon.chessBlocksLegendTalents()) return;
		if (Dungeon.legendBonusPending <= 0) return;
		if (Dungeon.hero == null) return;
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) {
			Dungeon.legendBonusPending = 0;
			return;
		}
		if (WndChooseTalent.anyLegendWindowShown()) return;
		Dungeon.legendBonusPending--;
		ArrayList<LegendTalent> exclude = new ArrayList<>();
		for (String n : Dungeon.chosenLegendTalents) {
			LegendTalent lt = LegendTalent.byName( n );
			if (lt != null) exclude.add( lt );
		}
		exclude.add( LegendTalent.DELAY_WAIT ); //奖励性额外选择不提供「延迟等待」
		GameScene.show( new WndChooseTalent( exclude, null, false, true ) );
	}

	/** 启迪圣典：弹二选一窗（蜕变秘卷 / 选层天赋点 +1）。 */
	public static void showEnlightenmentChoice(Hero hero) {
		if (hero == null) return;
		GameScene.show(new WndOptions(
				"启迪圣典",
				"请选择你的赐福：",
				"获得 1 张蜕变秘卷",
				"使第 1~3 层中的一层天赋点 +1（可突破该层上限）"
		) {
			@Override
			protected void onSelect(int index) {
				super.onSelect(index);
				if (index == 0) {
					//A：获得 1 张已鉴定蜕变秘卷
					EnlightenmentCodex codex = Buff.affect(hero, EnlightenmentCodex.class);
					codex.setTier(0);
					ScrollOfMetamorphosis scroll = new ScrollOfMetamorphosis();
					scroll.identify();
					if (!scroll.collect()) {
						Dungeon.level.drop(scroll, hero.pos).sprite.drop();
						GLog.w("启迪圣典：背包已满，蜕变秘卷掉落在地面");
					} else {
						GLog.p("启迪圣典：获得 1 张蜕变秘卷");
					}
				} else if (index == 1) {
					//B：延迟一帧弹第二层选 tier 1/2/3
					Game.runOnRenderThread(new Callback() {
						@Override
						public void call() {
							showEnlightenmentTierChoice(hero);
						}
					});
				}
			}
		});
	}

	/** 启迪圣典第二层：选择哪一层 +1 天赋点。 */
	private static void showEnlightenmentTierChoice(Hero hero) {
		GameScene.show(new WndOptions(
				"启迪圣典",
				"请选择 +1 天赋点的层级：",
				"第 1 层", "第 2 层", "第 3 层"
		) {
			@Override
			protected void onSelect(int index) {
				super.onSelect(index);
				int tier = index + 1; //1~3
				if (tier < 1 || tier > 3) return;
				EnlightenmentCodex codex = Buff.affect(hero, EnlightenmentCodex.class);
				codex.setTier(tier);
				GLog.p("启迪圣典：第 " + tier + " 层天赋点 +1（可突破该层上限）");
			}
		});
	}

	/** 统一护盾增幅：(基础值 + 固定加成) × (1 + 百分比加成)，四舍五入；仅英雄本人。 */
	public static int ampShield(Hero hero, int baseShield) {
		if (hero == null || baseShield <= 0) return baseShield;
		int fixedBonus = 0;
		float pctBonus = 0f;
		if (Dungeon.hasLegendTalent(LegendTalent.AERIE)) fixedBonus += 3;
		if (Dungeon.hasLegendTalent(LegendTalent.BACK_TO_BASICS)) pctBonus += 0.35f;
		if (fixedBonus == 0 && pctBonus == 0f) return baseShield;
		return Math.round((baseShield + fixedBonus) * (1f + pctBonus));
	}

	/** 统一治疗增幅：(基础值 + 固定加成) × (1 + 百分比加成)，四舍五入；仅英雄本人。 */
	public static int ampHeal(Hero hero, int baseHeal) {
		if (hero == null || baseHeal <= 0) return baseHeal;
		int fixedBonus = 0;
		float pctBonus = 0f;
		if (Dungeon.hasLegendTalent(LegendTalent.AERIE)) fixedBonus += 3;
		if (Dungeon.hasLegendTalent(LegendTalent.BACK_TO_BASICS)) pctBonus += 0.35f;
		if (fixedBonus == 0 && pctBonus == 0f) return baseHeal;
		return Math.round((baseHeal + fixedBonus) * (1f + pctBonus));
	}

	// ==================== 第十二期对敌伤害统一钩子 ====================

	/** 牢笼追加真实伤害标记源（防止递归）。 */
	public static class CageExtraDamage {}

	/**
	 * 对敌伤害统一钩子：回归基本功 +35%、珠光护手魔法暴击、先攻标记 +15%、牢笼 30% 真实伤害追加。
	 * 由 Char.damage 在 onRageDamage 同段调用（仅当 attacker==Dungeon.hero 且 defender.alignment=ENEMY 时生效）。
	 */
	public static int onLegendDamageHook(Char victim, int dmg, Object src) {
		if (victim == null || victim.alignment != Char.Alignment.ENEMY) return dmg;
		if (Dungeon.hero == null) return dmg;
		//防递归：牢笼追加的真实伤害不再触发本钩子
		if (src instanceof CageExtraDamage) return dmg;

		//判定伤害来源是否属于英雄本体
		boolean fromHero;
		if (src == Dungeon.hero) fromHero = true;
		else if (src instanceof Char) fromHero = false;
		//火焰打击(50)：火焰元素源是 Burning 子类（属 DOTbuff），须先于 DOT 排除判定，按"英雄本人造成"处理
		else if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource) fromHero = true;
		else if (src instanceof Buff.DOTbuff || src instanceof Trap || src instanceof Chasm) fromHero = false;
		else fromHero = true;
		if (!fromHero) return dmg;

		Hero hero = Dungeon.hero;

		//传奇天赋·亮剑：攻击距离固定为 1，无法对 2 格外的单位造成任何伤害
		//（含近战/投掷/弓/法杖/法术/灼烧等一切英雄对敌伤害；玩家口径 Q1）
		//2026-11-10 调整：投掷药水铺出的伤害源（毒气/电流/风暴云）不受此距离归零限制
		if (hero != null
				&& Dungeon.hasLegendTalent(LegendTalent.BRIGHT_SWORD)
				&& Dungeon.level != null
				&& !(src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob) src).potionSourced())
				&& Dungeon.level.distance(hero.pos, victim.pos) >= 2) {
			return 0;
		}

		//回归基本功：+35% 伤害（与其它相乘叠加）——数值统一取自 DamageAmpStats
		float basics = DamageAmpStats.backToBasicsBonus( hero );
		if (basics > 0f) {
			dmg = Math.round(dmg * (1f + basics));
		}

		//变怪物挑战·矿洞蜘蛛·蛛网之下+2（2026-12-01）：网内低血且伤害增幅不足 15% 时 +15%
		float spiderAmp = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.spiderUnderWebDamageAmp( hero );
		if (spiderAmp > 1f){
			dmg = Math.round( dmg * spiderAmp );
		}

		//地形杀：按当前强度（0~50%）提升对敌伤害
		float tkAmp = terrainKillBonus( hero );
		if (tkAmp > 0f) {
			dmg = Math.round(dmg * (1f + tkAmp));
		}

		//珠光护手 / 珠光魔杖：魔法伤害可暴击
		//（有珠光护手时取珠光护手暴击率，珠光魔杖只提供暴击伤害；无珠光护手时由珠光魔杖提供暴击率）
		if (isMagicDamage(src)) {
			float critChance = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.magicCritChance( hero );
			if (critChance > 0f && Random.Float() < critChance) {
				float critMult = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.magicCritMultiplier( hero );
				dmg = Math.round(dmg * critMult);
				if (victim.sprite != null) {
					victim.sprite.showStatus(CharSprite.POSITIVE, "暴击!");
					//法术暴击特效：尺寸随本次伤害放大（0.6~1.5 格，1000 伤害封顶）
					com.shatteredpixel.shatteredpixeldungeon.effects.CritFx.show( victim, dmg, true );
				}
				GLog.p( com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.magicCritLogText() );
			}
		}

		//种子暴击：敌人触发英雄种下的植物时，植物伤害也能暴击（倍率取玩家暴击倍率）
		//植物 activate 里是 ch.damage(..., this)，所以 src 就是那株植物，正好在这里认出来
		if (Dungeon.hasLegendTalent(LegendTalent.SEED_CRIT)
				&& src instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant) {
			if (Random.Float() < SEED_CRIT_CHANCE) {
				dmg = Math.round( dmg * playerCritMultiplier( hero ) );
				if (victim.sprite != null) {
					victim.sprite.showStatus( CharSprite.POSITIVE, "暴击!" );
				}
				GLog.p( "种子暴击：植物暴击！" );
			}
		}

		//先攻：标记目标 +15% 伤害，3 回合后结算金币
		if (Dungeon.hasLegendTalent(LegendTalent.FIRST_STRIKE)) {
			FirstStrike fs = hero.buff(FirstStrike.class);
			FirstStrikeMark mark = victim.buff(FirstStrikeMark.class);
			if (mark == null && fs != null && fs.ready()) {
				//挂上标记 + 进入冷却
				mark = Buff.affect(victim, FirstStrikeMark.class);
				fs.startCooldown();
			}
			if (mark != null) {
				int amplified = Math.round(dmg * 1.15f);
				mark.addHeroDamage(amplified);
				dmg = amplified;
			}
		}

		//牢笼追加：对 Roots/Paralysis/Frost 状态目标追加 30% 真实伤害（独立 damage 调用、不再过护甲）
		if (Dungeon.hasLegendTalent(LegendTalent.CAGE)
				&& (victim.buff(Roots.class) != null
				|| victim.buff(Paralysis.class) != null
				|| victim.buff(Frost.class) != null)) {
			int extra = Math.max(1, Math.round(dmg * 0.3f));
			//真实伤害：直接扣血，避开护甲/护盾逻辑；用 CageExtraDamage 标记源防递归
			victim.HP -= extra;
			if (victim.sprite != null) {
				victim.sprite.showStatus(CharSprite.POSITIVE, Integer.toString(extra));
			}
			if (!victim.isAlive()) {
				victim.die(CageExtraDamage.class);
			}
			GLog.p("牢笼：追加 " + extra + " 点真实伤害");
		}

		return dmg;
	}

	/** 珠光护手：判定是否为魔法伤害源。 */
	private static boolean isMagicDamage(Object src) {
		//死亡弹幕魔弹：暴击由 EvilMageFuncs 手动按 1.3 倍结算，避免在此重复暴击
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic) return false;
		//电磁枪（2026-10-27）：链伤害的伤害源是英雄本人（attackSegment 里 src=hero），口径按魔法伤害算
		if (src == Dungeon.hero && Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun) return true;
		if (src instanceof Wand) return true;
		if (src instanceof LegendMagic) return true;
		if (src != null && AntiMagic.RESISTS.contains(src.getClass())) return true;
		//词条战斗词条（火焰打击/冰冻斩击/毁灭陨石/激光打击/圣剑打击）走"受法术增幅"通道 -> 亦吃珠光护手魔法暴击
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixMagicStrike) return true;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource) return true;
		return false;
	}

	/**
	 * 珠光护手：所有背包（主背包 + 各种收纳袋）与装备栏内全部法杖类物品的等级之和。
	 * 注意必须用 getBags() 递归到收纳袋，不能只看主背包（belongings.backpack）。
	 */
	public static int wandLevelBonus(Hero hero) {
		if (hero == null || hero.belongings == null) return 0;
		int total = 0;
		//所有背包：主背包 + 各类收纳袋
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				total += staffLevel( it );
			}
		}
		//装备栏（主手与副手）：装备中的法杖不在背包里，需单独统计
		total += staffLevel( hero.belongings.weapon );
		total += staffLevel( hero.belongings.secondWep );
		return total;
	}

	/**
	 * 法杖类物品的强化等级（普通法杖 {@link Wand} / 法师之杖 {@link MagesStaff} / 黑暗权杖 {@link DarkStaff}）；
	 * 其余物品返回 0。
	 * 注意：法杖（Wand）通常放在背包里，必须在这里统计，否则"背包中每级法杖 +4% 暴击率"不会生效。
	 */
	private static int staffLevel(Item it) {
		if (it instanceof Wand) return ((Wand) it).buffedLvl();
		if (it instanceof MagesStaff) return ((MagesStaff) it).buffedLvl();
		if (it instanceof DarkStaff) return ((DarkStaff) it).buffedLvl();
		return 0;
	}

	/** 珠光护手：当前魔法暴击率（25% + 全部法杖总等级 × 4%，上限 100%）。 */
	public static float pearlGauntletCritChance(Hero hero) {
		return Math.min( 1f, 0.25f + wandLevelBonus( hero ) * 0.04f );
	}

	/** 珠光护手：当前暴击率百分比整数（描述栏实时显示用，如 25/100）。 */
	public static int pearlGauntletCritPercent(Hero hero) {
		return Math.round( pearlGauntletCritChance( hero ) * 100f );
	}

	/** 折扣卡（传说天赋）：是否持有。 */
	public static boolean hasDiscountCard() {
		return Dungeon.hasLegendTalent( LegendTalent.DISCOUNT_CARD );
	}

	/**
	 * 折扣卡：把一笔"代价"按 5 折折算（持有折扣卡时 -50%，四舍五入，至少 1）。
	 * 神秘商人/巨魔锻造师的全部代价（活血、金币）都走这里，保证口径统一。
	 */
	public static int discountCost( int baseCost ) {
		if (baseCost <= 0) return 0;
		if (!hasDiscountCard()) return baseCost;
		return Math.max( 1, Math.round( baseCost * 0.5f ) );
	}

	/**
	 * 折扣卡：把一笔"按比例"的代价按 5 折折算（持有折扣卡时 -50%）。
	 * 与 discountCost 同口径，供神秘商人「以最大生命值上限支付」的选项使用。
	 */
	public static float discountPct( float basePct ) {
		if (basePct <= 0f) return 0f;
		if (!hasDiscountCard()) return basePct;
		return basePct * 0.5f;
	}

	/**
	 * 技能类伤害的「珠光护手」暴击通用入口（物理类技能显式吃珠光护手暴击，倍率固定 ×1.5）。
	 * 返回处理后的伤害；未解锁珠光护手/未命中暴击时原样返回。
	 * 现有调用：石巨像技能（applyColossusSkillCrit）、盗贼刺客「暗影斩」（分身斩击/终结斩）。
	 */
	public static int applyPearlSkillCrit( Char victim, int dmg ){
		if (victim == null || dmg <= 0) return dmg;
		if (!Dungeon.hasLegendTalent( LegendTalent.PEARL_GAUNTLET )) return dmg;
		Hero hero = Dungeon.hero;
		if (hero == null) return dmg;
		if (Random.Float() < pearlGauntletCritChance( hero )) {
			dmg = Math.round( dmg * 1.5f );
			if (victim.sprite != null) {
				victim.sprite.showStatus( CharSprite.POSITIVE, "暴击!" );
			}
			GLog.p( "珠光护手：暴击！" );
		}
		return dmg;
	}

	/**
	 * 石巨像技能暴击：其技能为**物理伤害**，但按需求**允许被「珠光护手」暴击**。
	 * 因不属魔法口径（不走 Char.damage 的魔法钩子），这里提供显式调用入口。
	 * 返回处理后的伤害；未解锁珠光护手/未命中暴击时原样返回。
	 */
	public static int applyColossusSkillCrit( Char victim, int dmg ) {
		return applyPearlSkillCrit( victim, dmg );
	}

	//*************************** 第二十二期：福星系统（2026-10-16） ***************************

	/** 英雄是否手持（本体为）福星剑。 */
	public static boolean heroHoldsLuckyStarSword() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.belongings != null
				&& hero.belongings.weapon() instanceof LuckyStarSword;
	}

	/** 福星系统是否生效：已选「福星」天赋，或手持福星剑。 */
	public static boolean luckyStarActive( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		return Dungeon.hasLegendTalent( LegendTalent.LUCKY_STAR )
				|| hero.belongings.weapon() instanceof LuckyStarSword;
	}

	/**
	 * 福星：击杀非召唤物敌人叠层（基础 +3；击杀瞬间 HP≤40% 额外 +5；持有「加码」时每次击杀额外 +2、
	 * HP≤25% 再额外 +5）+ 里程碑弹窗。
	 * 由 {@link #onHeroAlignedKill} 在敌对目标死亡后调用——覆盖普攻/附伤/词条技能等一切击杀来源。
	 */
	public static void luckyStarOnKill( Hero hero, Char victim ) {
		if (hero == null || victim == null) return;
		if (victim.alignment != Char.Alignment.ENEMY) return;
		if (!luckyStarActive( hero )) return;
		//召唤物（含尸尘幽魂 DustWraith）击杀不叠层，与「心之钢」同口径
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SummonTags.isSummoned( victim )) return;

		LuckyStarStacks s = Buff.affect( hero, LuckyStarStacks.class );
		boolean raiseStakes = Dungeon.hasLegendTalent( LegendTalent.RAISE_STAKES );
		int amount = 3;
		//击杀瞬间血量达到/低于 40% 最大生命值：额外 +5
		if (hero.HP <= hero.HT * 0.40f) amount += 5;
		//「加码」：每次击杀额外 +2；击杀瞬间血量达到/低于 25% 最大生命值：再额外 +5
		if (raiseStakes) {
			amount += 2;
			if (hero.HP <= hero.HT * 0.25f) amount += 5;
		}

		int added = s.addLayers( amount );
		int cap = LuckyStarStacks.maxFloorStacks();
		if (added <= 0) {
			GLog.w( "福星：本楼层已叠满 " + cap + " 层，进入新楼层前无法继续叠加" );
			return;
		}
		GLog.p( "福星：层数 +" + added + "（共 " + s.stacks() + "，本层 "
				+ s.floorStacks() + "/" + cap + "）" );
		maybeShowLuckyStarWindow( hero, s );
	}

	/** 叠层后：若存在「已达标且未领取、且未弹过窗」的档位（取最高档）则弹「继续/收菜」窗；
	 *  最高档（4000 层）自动收菜，不弹任何界面。 */
	public static void maybeShowLuckyStarWindow( Hero hero, LuckyStarStacks s ) {
		if (hero == null || s == null) return;
		int tier = s.popupTier();
		if (tier < 0) return;
		s.markNotified( tier );
		final int showTier = tier;
		//4000 层（最高档）：自动收菜，无需任何界面（同帧击杀结算后于渲染线程发奖）
		if (showTier >= LuckyStarStacks.MILESTONES[LuckyStarStacks.MILESTONES.length - 1]) {
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					if (Dungeon.hero == null) return;
					harvestLuckyStar( Dungeon.hero );
				}
			} );
			return;
		}
		//延迟到渲染线程弹窗，避开击杀结算同帧
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				if (Dungeon.hero == null) return;
				GameScene.show( new WndLuckyStar( Dungeon.hero, showTier ) );
			}
		} );
	}

	/**
	 * 收菜（由 {@link WndLuckyStar} 调用）：领取**当前所达档位**（已达标未领取的最高档）的奖励并清零层数。
	 * 口径修正于 2026-10-20：旧实现取「最低未领档」，导致 500 层收菜只发 100 层档的奖励。
	 */
	public static void harvestLuckyStar( Hero hero ) {
		if (hero == null) return;
		LuckyStarStacks s = LuckyStarStacks.of( hero );
		if (s == null) return;
		int tier = s.harvest();
		if (tier < 0) {
			GLog.w( "福星：当前没有可领取的档位" );
			return;
		}
		GLog.p( "福星：收菜成功，领取 " + tier + " 层档位的奖励（福星层数已清零）" );
		grantLuckyStarMilestone( hero, tier );
	}

	/** 按档位发放奖励（收菜时调用；2026-11-05 改版：可反复收菜，同一档位可多次领取）。 */
	public static void grantLuckyStarMilestone( Hero hero, int tier ) {
		if (hero == null) return;
		switch (tier) {
			case 100:  grantLucky100( hero );  break;
			case 500:  grantLucky500( hero );  break;
			case 1500: grantLucky1500( hero ); break;
			case 2500: grantLucky2500( hero ); break;
			case 4000: grantLucky4000( hero ); break;
			default: break;
		}
	}

	// -------- 发奖通用工具 --------

	/** 发放一件奖励物品：无诅咒、立刻鉴定；背包满则掉落在英雄脚下。 */
	public static void grantLuckyItem( Item item ) {
		if (item == null) return;
		item.cursed = false;
		item.cursedKnown = true;
		item.identify();
		Hero hero = Dungeon.hero;
		if (hero == null || !item.collect()) {
			if (hero != null && Dungeon.level != null) {
				Dungeon.level.drop( item, hero.pos ).sprite.drop( hero.pos );
			}
		}
	}

	/** 发放金币（受金币增幅词条影响）。 */
	private static void luckyGold( int amount ) {
		if (amount <= 0) return;
		int g = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain( amount );
		Dungeon.gold += g;
		GLog.p( "福星：获得 " + g + " 金币" );
	}

	/** 恢复 X% 最大生命值（不超过上限，不溢出）。 */
	private static void luckyHealPercent( Hero hero, float pct ) {
		if (hero == null) return;
		int heal = Math.max( 1, Math.round( hero.HT * pct ) );
		heal = Math.min( heal, hero.HT - hero.HP );
		if (heal > 0) {
			hero.heal( heal );
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
	}

	/** 使当前以英雄为目标的敌人麻痹 N 回合（BOSS 也生效）。 */
	private static void luckyStunTargeting( Hero hero, float turns ) {
		if (hero == null || Dungeon.level == null) return;
		for (Mob m : Dungeon.level.mobs) {
			if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY && m.enemyTarget() == hero) {
				Buff.affect( m, Paralysis.class, turns );
			}
		}
	}

	/** 随机 n 个互不重复的指定类别物品（池不足则按池大小给）。 */
	private static ArrayList<Item> luckyDistinctFrom( Generator.Category cat, int n ) {
		ArrayList<Item> out = new ArrayList<>();
		ArrayList<Class<?>> classes = new ArrayList<>();
		for (Class<?> c : cat.classes) {
			classes.add( c );
		}
		for (int i = 0; i < n && !classes.isEmpty(); i++) {
			Class<?> c = classes.remove( Random.Int( classes.size() ) );
			Item it = ((Item) Reflection.newInstance( c )).random();
			if (it != null) out.add( it );
		}
		return out;
	}

	/** 背包（含收纳袋）与装备栏中的全部物品（"提升至3级"奖励用）。 */
	private static ArrayList<Item> luckyOwnedEquipment( Hero hero ) {
		ArrayList<Item> out = new ArrayList<>();
		if (hero == null || hero.belongings == null) return out;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				out.add( it );
			}
		}
		if (hero.belongings.weapon() != null) out.add( hero.belongings.weapon() );
		if (hero.belongings.secondWep != null) out.add( hero.belongings.secondWep );
		if (hero.belongings.armor != null) out.add( hero.belongings.armor );
		return out;
	}

	/** 给物品强制添加 count 条随机词条（种类不重复；不受"词条挑战是否开启"限制）。 */
	private static void forceAffixes( Item item, int count ) {
		if (item == null || count <= 0) return;
		EnumSet<Affix> pool = AffixRoller.poolFor( item );
		if (pool == null || pool.isEmpty()) return;
		int tier = Math.max( 1, AffixRoller.tierOf( item ) );
		ArrayList<Affix> candidates = new ArrayList<>( pool );
		AffixRoller.prepareCandidates( item, candidates );
		for (int i = 0; i < count && !candidates.isEmpty(); i++) {
			Affix a = candidates.remove( Random.Int( candidates.size() ) );
			item.addAffix( a.id(), AffixRoller.rollValue( a, tier ) );
		}
	}

	// -------- 各档位奖励 --------

	/** 100 层：50% 100~350 金币；50% 1 个符石 + 1 颗种子。 */
	private static void grantLucky100( Hero hero ) {
		if (Random.Int(2) == 0) {
			luckyGold( Random.NormalIntRange( 100, 350 ) );
		} else {
			grantLuckyItem( Generator.random( Generator.Category.STONE ) );
			grantLuckyItem( Generator.random( Generator.Category.SEED ) );
			GLog.p( "福星·100层：获得 1 个符石与 1 颗种子" );
		}
	}

	/** 500 层：五档（20% / 25% / 20% / 25% / 10%）。 */
	private static void grantLucky500( Hero hero ) {
		int roll = Random.Int( 100 );
		if (roll < 20) {
			//20%：随机 1 件 3 级的 3 阶武器/防具
			if (Random.Int(2) == 0) {
				MeleeWeapon w = Generator.randomTierWeapon( 2 );
				if (w != null) grantLuckyItem( w.level( 3 ) );
			} else {
				Armor a = Generator.randomTierArmor( 2 );
				if (a != null) grantLuckyItem( a.level( 3 ) );
			}
			GLog.p( "福星·500层：获得 1 件 3 阶 3 级装备" );
		} else if (roll < 45) {
			//25%：1 个 3 级神器 + 2 个随机符石
			Artifact art = Generator.randomArtifact();
			if (art != null) {
				grantLuckyItem( art.level( 3 ) );
			} else {
				grantLuckyItem( Generator.random( Generator.Category.RING ) );
			}
			grantLuckyItem( Generator.random( Generator.Category.STONE ) );
			grantLuckyItem( Generator.random( Generator.Category.STONE ) );
			GLog.p( "福星·500层：获得 1 个 3 级神器与 2 个符石" );
		} else if (roll < 65) {
			//20%：4 个随机药水 + 4 个随机卷轴 + 2 瓶治疗药水
			for (int i = 0; i < 4; i++) grantLuckyItem( Generator.random( Generator.Category.POTION ) );
			for (int i = 0; i < 4; i++) grantLuckyItem( Generator.random( Generator.Category.SCROLL ) );
			for (int i = 0; i < 2; i++) grantLuckyItem( new PotionOfHealing() );
			GLog.p( "福星·500层：获得 4 瓶药水、4 张卷轴与 2 瓶治疗药水" );
		} else if (roll < 90) {
			//25%：1000 金币 + 3 颗不同的种子 + 2 个口粮
			luckyGold( 1000 );
			for (Item seed : luckyDistinctFrom( Generator.Category.SEED, 3 )) {
				grantLuckyItem( seed );
			}
			grantLuckyItem( new Food() );
			grantLuckyItem( new Food() );
			GLog.p( "福星·500层：获得 1000 金币、3 颗种子与 2 个口粮" );
		} else {
			//10%：背包与装备栏中所有 4 阶以下、等级小于 3 的武器/防具提升至 3 级（词条未满附 1 词条）
			grantLucky500UpgradeAll( hero );
		}
	}

	/** 500 层 10% 档：把背包与装备栏中 4 阶以下（tier≤3）且等级<3 的武器/防具提升至 3 级。 */
	private static void grantLucky500UpgradeAll( Hero hero ) {
		int count = 0;
		for (Item it : luckyOwnedEquipment( hero )) {
			if (!(it instanceof MeleeWeapon || it instanceof MissileWeapon || it instanceof Armor)) continue;
			if (it instanceof Ring || it instanceof Wand || it instanceof Artifact) continue;
			if (AffixRoller.tierOf( it ) > 3) continue;   //4 阶以下 = tier ≤ 3
			if (it.level() >= 3) continue;
			it.level( 3 );
			it.identify();
			//词条未满：随机附带 1 个词条
			if (AffixRoller.maxCountFor( it ) > it.affixes().size()) {
				forceAffixes( it, 1 );
			}
			count++;
		}
		GLog.p( "福星·500层：背包与装备栏中 " + count + " 件 4 阶以下的装备提升至 3 级" );
	}

	/** 1500 层：固定 700 金币 + 恢复 25% 最大生命值 + 1 个口粮；另有五档之一。 */
	private static void grantLucky1500( Hero hero ) {
		luckyGold( 700 );
		luckyHealPercent( hero, 0.25f );
		grantLuckyItem( new Food() );

		switch (Random.Int( 5 )) {
			case 0: //1 个升级套件 + 3 张升级卷轴
				grantLuckyItem( new UpgradeKit() );
				for (int i = 0; i < 3; i++) grantLuckyItem( new ScrollOfUpgrade() );
				GLog.p( "福星·1500层：获得 1 个升级套件与 3 张升级卷轴" );
				break;
			case 1: //无宠物 -> 满级宠物史莱姆；否则 15 个宠物饲料 + 1 个 2 级召唤物戒指
				if (!hasPet() && !hasColossusPet()) {
					grantMaxLevelPetSlime( hero );
					GLog.p( "福星·1500层：获得满级宠物史莱姆" );
				} else {
					for (int i = 0; i < 15; i++) grantLuckyItem( new PetFood() );
					SummonRing ring = new SummonRing();
					ring.level( 2 );
					grantLuckyItem( ring );
					GLog.p( "福星·1500层：获得 15 个宠物饲料与 1 个 2 级召唤物戒指" );
				}
				break;
			case 2: //随机 1 件 3 级的 4 阶武器/防具，力量需求改为当前力量值
				if (Random.Int(2) == 0) {
					MeleeWeapon w = Generator.randomTierWeapon( 3 );
					if (w != null) {
						w.forcedSTR = hero.STR();
						grantLuckyItem( w.level( 3 ) );
					}
				} else {
					Armor a = Generator.randomTierArmor( 3 );
					if (a != null) {
						a.forcedSTR = hero.STR();
						grantLuckyItem( a.level( 3 ) );
					}
				}
				GLog.p( "福星·1500层：获得 1 件 4 阶 3 级装备，力量需求已改为你当前的力量" );
				break;
			case 3: //3 个 4 阶投掷物 + 1 个诸葛连弩 + 5 个炸弹 + 5 个随机食物
				for (int i = 0; i < 3; i++) grantLuckyItem( Generator.randomUsingDefaults( Generator.Category.MIS_T4 ) );
				grantLuckyItem( new ZhugeCrossbow() );
				for (int i = 0; i < 5; i++) grantLuckyItem( new Bomb() );
				for (int i = 0; i < 5; i++) grantLuckyItem( Generator.random( Generator.Category.FOOD ) );
				GLog.p( "福星·1500层：获得 3 个 4 阶投掷物、诸葛连弩、5 个炸弹与 5 份食物" );
				break;
			default: //5 个不同的戒指 + 700 金币
				for (Item r : luckyDistinctFrom( Generator.Category.RING, 5 )) {
					grantLuckyItem( r );
				}
				luckyGold( 700 );
				GLog.p( "福星·1500层：获得 5 个不同的戒指与 700 金币" );
				break;
		}
	}

	/** 2500 层：固定奖励 + 四档之一。 */
	private static void grantLucky2500( Hero hero ) {
		luckyGold( 1000 );
		luckyHealPercent( hero, 0.50f );
		grantLuckyItem( new Food() );
		luckyStunTargeting( hero, 4f );
		GLog.p( "福星·2500层：获得 1000 金币，恢复 50% 最大生命值，并使索敌你的敌人麻痹 4 回合" );

		switch (Random.Int( 4 )) {
			case 0: //永久的石巨人宠物
				grantPermanentColossusPet( hero );
				break;
			case 1: //3 张升级卷轴 + 1 次额外的传说天赋 3 选 1（豁免每层上限）
				for (int i = 0; i < 3; i++) grantLuckyItem( new ScrollOfUpgrade() );
				grantExtraLegendTalentSelection( hero );
				GLog.p( "福星·2500层：获得 3 张升级卷轴，并获得 1 次额外的传说天赋选择" );
				break;
			case 2: //1 阶 3 级神王之剑 + 2 本新华字典 + 1 件随机 4 阶 3 级护甲
				GodKingSword gk = new GodKingSword();
				gk.form = 1;
				gk.syncForm();
				grantLuckyItem( gk.level( 3 ) );
				for (int i = 0; i < 2; i++) grantLuckyItem( new XinhuaDictionary() );
				Armor armor = Generator.randomTierArmor( 3 );
				if (armor != null) grantLuckyItem( armor.level( 3 ) );
				GLog.p( "福星·2500层：获得神王之剑、2 本新华字典与 1 件 4 阶护甲" );
				break;
			default: //随机 10 级神器 + 随机 5 级戒指
				Artifact art = Generator.randomArtifact();
				if (art != null) {
					grantLuckyItem( art.level( 10 ) );
				} else {
					grantLuckyItem( Generator.random( Generator.Category.RING ).level( 5 ) );
				}
				grantLuckyItem( Generator.randomUsingDefaults( Generator.Category.RING ).level( 5 ) );
				GLog.p( "福星·2500层：获得 1 件 10 级神器与 1 个 5 级戒指" );
				break;
		}
	}

	/** 4000 层：固定奖励 + 50%「15 级圣剑」/ 50%「3000 护盾 + 每回合 +1 最大生命值」。 */
	private static void grantLucky4000( Hero hero ) {
		luckyGold( 9999 );
		luckyHealPercent( hero, 1.0f );
		for (int i = 0; i < 100; i++) grantLuckyItem( new Food() );
		luckyStunTargeting( hero, 4f );
		Dungeon.energy += 999;
		GLog.p( "福星·4000层：获得 9999 金币、100 个口粮、999 炼金能量，恢复全部生命值并使索敌你的敌人麻痹 4 回合" );

		if (Random.Int(2) == 0) {
			//50%：15 级炽天使之剑 / 15 级裁决神圣之剑（自带 6 词条）
			if (Random.Int(2) == 0) {
				GodKingSword gk = new GodKingSword();
				gk.form = GodKingSword.MAX_FORM;
				gk.syncForm();
				gk.level( 15 );
				forceAffixes( gk, 6 );
				grantLuckyItem( gk );
				GLog.p( "福星·4000层：获得 15 级炽天使之剑（自带 6 词条）" );
			} else {
				HolySword hs = new HolySword();
				hs.form = 3;   //3 = 三阶·裁决
				hs.syncForm();
				hs.level( 15 );
				forceAffixes( hs, 6 );
				grantLuckyItem( hs );
				GLog.p( "福星·4000层：获得 15 级裁决神圣之剑（自带 6 词条）" );
			}
		} else {
			//50%：3000 点护盾（每回合衰减 1），并每回合永久 +1 最大生命值（至多 +3000）
			LuckyStarBlessing b = Buff.affect( hero, LuckyStarBlessing.class );
			if (b != null) {
				b.htBonus = 0;
				b.setShield( LuckyStarBlessing.SHIELD_MAX );
			}
			GLog.p( "福星·4000层：获得 3000 点护盾（每回合衰减 1），并每回合永久增加 1 点最大生命值（至多 +3000）" );
		}
	}

	// -------- 2500 层：永久石巨人宠物 / 额外传说天赋选择 --------

	/** 是否已拥有「永久石巨人宠物」（在场或追踪在役）。 */
	public static boolean hasColossusPet() {
		if (Dungeon.hero == null) return false;
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.ColossusTracker t =
				Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.ColossusTracker.class );
		return t != null && t.active && t.life >= StoneColossus.PET_LIFE;
	}

	/** 2500 层：获得一只永久石巨人宠物（无限存续；死亡后进入新楼层满血复活）。 */
	private static void grantPermanentColossusPet( Hero hero ) {
		if (hero == null || Dungeon.level == null) return;
		//先挂跨层追踪：即便本层没有落点，进入下一楼层时也会自动补建（见 ElfColossusFuncs.onFloorEnter）
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.setTracker( StoneColossus.PET_LIFE );
		int spot = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.freeCellNear( hero.pos );
		StoneColossus c = (spot >= 0) ? StoneColossus.spawnAt( hero, spot, StoneColossus.PET_LIFE ) : null;
		if (c != null) {
			GLog.p( "福星·2500层：石巨人成为了你的永久宠物（死亡后进入新楼层复活）" );
		} else {
			GLog.w( "福星·2500层：石巨人将在下一楼层出现" );
		}
	}

	/** 2500 层：额外一次「传说天赋 3 选 1」（豁免每层上限；2026-11-05 反复收菜改版后可随档位重复获得）。 */
	private static void grantExtraLegendTalentSelection( Hero hero ) {
		if (hero == null) return;
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return;
		//2026-11-22：奖励性额外选择也进入统一队列。若当前已有传说窗在屏，先计数，
		//等该窗关闭后由 maybeShowPendingLegendSelection 逐个补弹，避免两个选择窗叠加、
		//以及后开的窗覆盖前一个窗的切屏快照。
		Dungeon.legendBonusPending++;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				showQueuedBonusSelection();
			}
		} );
	}

	/**
	 * 1500 层：获得满级宠物史莱姆。
	 * 借「死亡记忆 -> 本层复活」通道直接生成本层实体（满血、满级成长）；
	 * 本层没有可放置格时保留死亡记忆，进入新楼层自动出现。
	 */
	private static void grantMaxLevelPetSlime( Hero hero ) {
		if (hero == null) return;
		PetSlimeMemory mem = Buff.affect( hero, PetSlimeMemory.class );
		mem.owned = true;
		mem.dead = true;
		mem.leftBehind = false;
		mem.level = PetSlime.MAX_LEVEL;
		mem.exp = 0;
		mem.bonusAtk = 0;
		mem.attackCount = 0;
		mem.evolution = PetSlime.EVO_NONE;
		if (!PetSlime.reviveAt( Integer.MAX_VALUE )) {
			GLog.w( "福星·1500层：附近没有可放置宠物的空格，宠物将在下一楼层出现" );
		}
	}

	//*************************** 第十五期：花园「领悟」的天赋 ***************************
	//
	//基础培养基 / 土地改革 / 雨天是局外天赋，效果全在花园那边（GardenData），这里一条代码都没有；
	//其余几个都在本文件或它们各自的钩子里。本局计数统一走 resetRunState()（Dungeon.init 调）。

	/** 私房钱：每层叠加开局发多少金币 */
	public static final int POCKET_MONEY_PER_STACK = 20;
	/** 种子暴击：暴击率与倍率（倍率沿用珠光护手那套 ×1.5） */
	public static final float SEED_CRIT_CHANCE = 0.35f, SEED_CRIT_MULT = 1.5f;
	/** 惊喜种子：用掉这么多个种子抽一次奖 */
	public static final int SURPRISE_SEED_PER = 10;
	/** 惊喜种子：抽奖等级每次触发攒 2 次升 1 级，强化上限 +5 */
	public static final int SURPRISE_SEED_LEVEL_UP = 2, SURPRISE_SEED_MAX_LV = 5;
	/** 惊喜种子：奖励表权重——装备 / 金币 / 炼金能量 / 神器或戒指 / 大奖 */
	private static final int[] SURPRISE_WEIGHTS = { 20, 50, 20, 5, 5 };
	/** 根系连接（2026-11-04 重做）：你处在草坪中时受到的伤害 -30%（原「周围每株植物 -15% / 植物触发回血」已删除） */
	public static final float ROOT_CONNECT_GRASS_DEF = 0.30f;
	/** 根系感知：敌人踩草后给的视野持续多少回合 */
	public static final float ROOT_SENSE_VISION = 10f;

	//******** 扎根（2026-10-30 替换原「根系感知」） ********

	/**
	 * 扎根：原地不动每回合累积「最大防御」加成，移动清零；主动跳过回合该回合改 +2（取代 +1）。
	 * 上限 = round(3 + 等级 × 0.35)；上限与 drRoll 同步生效（见 Hero.drRoll / drMaxValue）。
	 */
	public static class RootedBonus extends Buff {
		public int bonus = 0;
		/** 上次结算时的英雄位置（-1 = 尚未对齐） */
		public int lastPos = -1;
		/** 本回合 onRootedTurn 实际加了几点（跳过回合判定时用来替换成 +2，不存档） */
		public transient int gainedThisTurn = 0;

		{
			revivePersists = true;
		}

		private static final String BONUS = "rooted_bonus";
		private static final String LAST_POS = "rooted_last_pos";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( BONUS, bonus );
			bundle.put( LAST_POS, lastPos );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			bonus = bundle.getInt( BONUS );
			lastPos = bundle.contains( LAST_POS ) ? bundle.getInt( LAST_POS ) : -1;
		}
	}

	/** 扎根上限：round(3 + 等级 × 0.35)。 */
	public static int rootedCap( Hero hero ) {
		return Math.max( 0, Math.round( 3f + Math.max( 0, hero.lvl ) * 0.35f ) );
	}

	/** 当前扎根提供的最大防御加成（未点天赋/未累积为 0）。 */
	public static int rootedDrBonus( Hero hero ) {
		if ( hero == null || !Dungeon.hasLegendTalent( LegendTalent.ROOT_SENSE ) ) return 0;
		RootedBonus b = hero.buff( RootedBonus.class );
		return b == null ? 0 : Math.max( 0, b.bonus );
	}

	/** 英雄回合开始（Hero.act 调用）：原地不动 +1，移动清零并重新累积。 */
	public static void onRootedTurn( Hero hero ) {
		if ( hero == null || !hero.isAlive() ) return;
		if ( !Dungeon.hasLegendTalent( LegendTalent.ROOT_SENSE ) ) {
			RootedBonus old = hero.buff( RootedBonus.class );
			if ( old != null ) old.detach();
			return;
		}
		RootedBonus b = Buff.affect( hero, RootedBonus.class );
		if ( b == null ) return;
		int cap = rootedCap( hero );
		boolean firstAlign = b.lastPos < 0;
		boolean moved = !firstAlign && hero.pos != b.lastPos;
		b.lastPos = hero.pos;
		b.gainedThisTurn = 0;
		if ( moved ) {
			//移动：加成失效，从 0 重新累积
			b.bonus = 0;
		} else {
			int before = b.bonus;
			b.bonus = Math.min( cap, b.bonus + 1 );
			b.gainedThisTurn = b.bonus - before;
		}
	}

	/**
	 * 主动跳过回合（Hero.rest(false)，玩家口径 2026-10-31）：该回合固定 +2，取代回合开始那次 +1。
	 * 已加过 +1 就补 1 点，本回合没加（刚移动过）就直接 +2。
	 */
	public static void onRootedSkipTurn( Hero hero ) {
		if ( hero == null || !hero.isAlive() ) return;
		if ( !Dungeon.hasLegendTalent( LegendTalent.ROOT_SENSE ) ) return;
		RootedBonus b = hero.buff( RootedBonus.class );
		if ( b == null ) return;
		b.bonus = Math.min( rootedCap( hero ), b.bonus - b.gainedThisTurn + 2 );
		b.gainedThisTurn = 2;
		b.lastPos = hero.pos;
	}

	/** 种子暴击：叠进玩家「属性里的暴击」的那 +35% */
	public static float seedCritBonusChance() {
		return Dungeon.hasLegendTalent( LegendTalent.SEED_CRIT ) ? SEED_CRIT_CHANCE : 0f;
	}

	/**
	 * 玩家「属性里的暴击」暴击率（0~1）：武器词条暴击率 + 传奇天赋·种子暴击 +35%，上限 100%。
	 * 属性面板（WndHero）、普攻暴击判定（Char.attack）、词条技能暴击（血色斩击）一律走这里，
	 * 保证种子暴击是"增加在属性暴击上"，而不是另立一套独立暴击。
	 */
	public static float playerCritChance( Item attacking ){
		return Math.min(1f, rawPlayerCritChance(attacking));
	}

	/** 普攻及面板使用同一未截断的总和。强制暴击不提供可转换的暴击率。 */
	public static float rawPlayerCritChance( Item attacking ){
		float chance = AffixStats.rawCritChance(attacking);
		if (TyrantBladeTrinket.appliesTo(attacking)) chance += TyrantBladeTrinket.critChanceBonus();
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return Math.max(0f, chance);
		chance += seedCritBonusChance() + critStackChance(hero)
				+ MobTalentFuncs.darkHammerCritChanceBonus(hero)
				+ com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.insightCritChanceBonus(hero)
				+ mindFistCritBonus() + SpectatorMode.superAICritBonus()
				+ GemEffects.weaponCritBonus(attacking) + SpiritBlade.critBonus(hero, attacking);
		if (attacking == null && RingOfForce.fightingUnarmed(hero)) {
			chance += Math.max(0f, GemEffects.whiteUnarmedLifestealAndCrit(hero));
		}
		if (MobTalentFuncs.isSniperThrownItem(attacking)) chance += MobTalentFuncs.sniperBonusCritChance(hero);
		return Math.max(0f, chance);
	}

	/** 无暴君之刃时，只转换英灵和暴上加暴各自造成的溢出。 */
	public static float attackCritOverflow(Item attacking) {
		if (TyrantBladeTrinket.installed() && TyrantBladeTrinket.appliesTo(attacking)) {
			return TyrantBladeTrinket.overflowCritChance(attacking);
		}
		float stack = critStackChance(Dungeon.hero);
		float spirit = SpiritBlade.critBonus(Dungeon.hero, attacking);
		if (stack <= 0f && spirit <= 0f) return 0f;
		float excess = Math.max(0f, rawPlayerCritChance(attacking) - 1f);
		return Math.min(spirit, Math.max(0f, excess - stack))
				+ Math.min(CRIT_STACK_OVERFLOW_CAP, Math.min(stack, excess));
	}

	/** 玩家当前暴击倍率（武器词条 CRIT_MULT，没词条就是 1.5） */
	private static float playerCritMultiplier( Hero hero ) {
		Item w = hero.belongings.attackingWeapon();
		if (w == null) return SEED_CRIT_MULT;
		return Math.max( 1f, AffixStats.critMultiplier( w ) );
	}

	//本局计数（Dungeon.init 里清零）
	private static int surpriseSeedsUsed = 0;
	private static int surpriseRolls = 0;
	private static int simplicityEnergy = 0;
	private static int voidChestFloor = -1;
	private static int voidChestCount = 0;

	/** 新一局开始：本局计数清零（惊喜种子的用种数、抽奖触发次数） */
	public static void resetRunState() {
		surpriseSeedsUsed = 0;
		surpriseRolls = 0;
		simplicityEnergy = 0;
		voidChestFloor = -1;
		voidChestCount = 0;
	}

	/** 私房钱：开局按叠加层数发金币（每层 20）。在 Dungeon 新局初始化里调用。 */
	public static void grantPocketMoney( Hero hero ) {
		if (hero == null) return;
		int stacks = MetaProgress.talentStack( LegendTalent.POCKET_MONEY.name() );
		if (stacks <= 0) return;
		int gold = POCKET_MONEY_PER_STACK * stacks;
		Dungeon.gold += gold;
		GLog.p( "私房钱：开局获得 " + gold + " 金币（×" + stacks + "）" );
	}

	//******** 食用种子（照搬精灵的素食之胃）********

	/** 食用种子：传奇天赋给的食用权（精灵本来就有，两边不叠加） */
	public static boolean canEatSeed( Hero hero ) {
		return Dungeon.hasLegendTalent( LegendTalent.SEED_EATER );
	}

	/** 食用种子的结算：回 100 点饥饿度（种子本身的效果由调用方按 plantClass 触发） */
	public static void onSeedEaten( Hero hero ) {
		if (hero == null) return;
		Buff.affect( hero, Hunger.class ).satisfy( 100f );
		GLog.i( "食用种子：恢复 100 点饥饿度" );
	}

	//******** 食人花 ********

	/** 种子掉率乘数（HighGrass.trample 调用）：食用种子 +5% / 食人花 +10% */
	public static float seedDropMultiplier() {
		float m = 1f;
		if (Dungeon.hasLegendTalent( LegendTalent.SEED_EATER )) m *= 1.05f;
		if (Dungeon.hasLegendTalent( LegendTalent.MAN_EATER ))  m *= 1.10f;
		return m;
	}

	//******** 惊喜种子 ********

	/** 用掉一个种子（快捷入口，等价于 onSeedsUsed(hero, 1)）。 */
	public static void onSeedUsed( Hero hero ) {
		onSeedsUsed( hero, 1 );
	}

	/**
	 * 用掉 n 颗种子；每 {@link #SURPRISE_SEED_PER} 颗抽一次奖。
	 * 所有「种子真正被消耗」的途径都应走这里：种植、食用、炼金釜合成、转化为炼金能量、
	 * 种子涂镖、自然凉鞋吸收、回收卷轴等；单纯丢弃/扔地上/卖给商店不计数。
	 */
	public static void onSeedsUsed( Hero hero, int n ) {
		if (hero == null || n <= 0) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.SURPRISE_SEED )) return;
		for (int i = 0; i < n; i++){
			surpriseSeedsUsed++;
			if (surpriseSeedsUsed % SURPRISE_SEED_PER != 0) continue;
			surpriseRolls++;
			rollSurpriseReward( hero );
		}
	}

	/** 惊喜种子的等级：每触发 2 次 +1 级（计数每局清零，所以等级也只在本局里涨） */
	public static int surpriseLevel() {
		return surpriseRolls / SURPRISE_SEED_LEVEL_UP;
	}

	/** 惊喜种子：抽一次奖。权重见 {@link #SURPRISE_WEIGHTS} */
	private static void rollSurpriseReward( Hero hero ) {
		int total = 0;
		for (int w : SURPRISE_WEIGHTS) total += w;
		int r = Random.Int( total );
		int idx = 0;
		while (idx < SURPRISE_WEIGHTS.length - 1 && r >= SURPRISE_WEIGHTS[idx]) {
			r -= SURPRISE_WEIGHTS[idx];
			idx++;
		}

		switch (idx) {
			case 0: {
				//20%：一件自带词条的武器/防具
				Item equip = randomRelicBoxEquip();
				if (equip == null) {
					Dungeon.gold += AffixStats.applyGoldGain( 100 );
					GLog.p( "惊喜种子：抽奖落空，补偿 100 金币" );
					return;
				}
				equip.cursed = false;
				equip.cursedKnown = true;
				//等级 = 强化等级：固定 50% 概率带上，上限 +5
				int lv = Math.min( SURPRISE_SEED_MAX_LV, surpriseLevel() );
				if (lv > 0 && Random.Float() < 0.5f) {
					equip.upgrade( lv );
				}
				//「带词条」= 强制掷词条
				AffixRoller.tryAffix( equip, true );
				grantItem( hero, equip );
				GLog.p( "惊喜种子：抽到一件装备" + (equip.level() > 0 ? "（+" + equip.level() + "）" : "") + "！" );
				break;
			}
			case 1: {
				//50%：10~300 金币
				int gold = AffixStats.applyGoldGain( Random.IntRange( 10, 300 ) );
				Dungeon.gold += gold;
				GLog.p( "惊喜种子：抽到 " + gold + " 金币" );
				break;
			}
			case 2: {
				//20%：1~10 炼金能量
				int energy = Random.IntRange( 1, 10 );
				Dungeon.energy += energy;
				GLog.p( "惊喜种子：抽到 " + energy + " 炼金能量" );
				break;
			}
			case 3: {
				//5%：神器或戒指
				Item rare = Generator.randomUsingDefaults( Random.Int( 2 ) == 0
						? Generator.Category.ARTIFACT : Generator.Category.RING );
				rare.cursed = false;
				rare.cursedKnown = true;
				grantItem( hero, rare );
				GLog.p( "惊喜种子：抽到「" + rare.title() + "」！" );
				break;
			}
			default: {
				//5%：大奖——1500 金币（受金币增幅影响）+ 完整「大奖」演出
				playJackpot( AffixStats.applyGoldGain( 1500 ) );
				break;
			}
		}
	}

	//******** 大道至简 ********

	/** 消耗炼金能量的统一入口，累计满 40 点就为随机原版武器/防具追加 3 个词条。 */
	public static void onEnergySpent( Hero hero, int amount ) {
		if (hero == null || amount <= 0 || !hero.isAlive()
				|| !Dungeon.hasLegendTalent( LegendTalent.ENERGY_REPAY )) return;
		simplicityEnergy += amount;
		while (simplicityEnergy >= 40) {
			simplicityEnergy -= 40;
			Item target = randomOriginalGear( hero );
			if (target != null) {
				int before = target.affixes() == null ? 0 : target.affixes().size();
				AffixRoller.appendRandomAffixes( target, 3 );
				int added = (target.affixes() == null ? 0 : target.affixes().size()) - before;
				GLog.p( "大道至简：" + target.name() + " 获得 " + added + " 个词条" );
			} else {
				GLog.w( "大道至简：背包中没有还能添加词条的原版武器或防具" );
			}
		}
	}

	private static Item randomOriginalGear( Hero hero ) {
		ArrayList<Item> candidates = new ArrayList<>();
		for (Item item : hero.belongings.backpack.items) {
			if ((item instanceof Weapon || item instanceof Armor) && !item.unique
					&& canAddAffix( item )) candidates.add(item);
		}
		if (hero.belongings.weapon() != null && !hero.belongings.weapon().unique
				&& canAddAffix( hero.belongings.weapon() )) {
			candidates.add(hero.belongings.weapon());
		}
		if (hero.belongings.armor() != null && !hero.belongings.armor().unique
				&& canAddAffix( hero.belongings.armor() )) {
			candidates.add(hero.belongings.armor());
		}
		return candidates.isEmpty() ? null : candidates.get(Random.Int(candidates.size()));
	}

	/** 该装备是否还有空余词条位（避免选到已满词条的装备后白消耗一次触发）。 */
	private static boolean canAddAffix( Item item ) {
		int current = item.affixes() == null ? 0 : item.affixes().size();
		return current < AffixRoller.maxCountFor( item );
	}

	//******** 第二十五期：吸血之牙 / 暴上加暴 / 血球 / 饮血剑（2026-11-04） ********

	/** 吸血之牙：击杀回血后的冷却回合数。 */
	public static final int VAMPIRIC_FANG_COOLDOWN = 30;

	/** 吸血之牙：当前楼层每层至多触发次数（3+楼层数×0.3，四舍五入）。 */
	public static int vampiricFangUsesPerFloor() {
		return Math.max(1, Math.round(3f + Math.max(0, Dungeon.depth) * 0.3f));
	}
	/** 饮血剑：每层前 N 场战斗首攻回血。 */
	public static final int BLOOD_SWORD_BATTLES_PER_FLOOR = 4;
	/** 饮血剑·变种：吸血词条数值（%）。 */
	public static final int BLOOD_SWORD_VARIANT_LIFESTEAL = 15;

	/**
	 * 治疗药水效果倍率（隐藏口径，2026-11-04）：
	 * 吸血之牙 -25%、饮血剑·血宴变种 -50%（同时拥有则叠乘 0.375）。
	 * 由 PotionOfHealing.heal 调用（力量药水与合剂等其他药水不受影响）。
	 */
	public static float healingPotionMult( Hero hero ) {
		float m = 1f;
		if (hero != null && Dungeon.hasLegendTalent( LegendTalent.VAMPIRIC_FANG )) {
			m *= 0.75f;
		}
		BloodDrinkSwordState bs = (hero == null) ? null : hero.buff( BloodDrinkSwordState.class );
		if (bs != null && bs.variant) {
			m *= 0.5f;
		}
		return m;
	}

	/**
	 * 吸血之牙（2026-11-14 用户口径）：喝下治疗药水时重置本层次数（所有治疗药水类——
	 * 治疗药水 / 小瓶治疗药水，由各自 apply 调用；力量药水与合剂等其他药水不受影响）。
	 */
	public static void vampiricFangResetOnPotion( Hero hero ) {
		if (hero == null || hero != Dungeon.hero || !hero.isAlive()) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.VAMPIRIC_FANG )) return;
		VampiricFangState s = hero.buff( VampiricFangState.class );
		if (s == null || s.floorUses <= 0) return;
		s.floorUses = 0;
		GLog.p( "吸血之牙：治疗药水重置了本层次数（可再撕咬 " + vampiricFangUsesPerFloor() + " 次）" );
	}

	/** 吸血之牙：击杀怪物恢复 3+等级×0.4 血量（受治疗增幅；冷却 30 回合、每层上限随楼层成长）。 */
	private static void vampiricFangOnKill( Hero hero ) {
		VampiricFangState s = Buff.affect( hero, VampiricFangState.class );
		if (s.cooldown > 0 || s.floorUses >= vampiricFangUsesPerFloor()) return;
		int heal = Math.round( 3f + Math.max( 0, hero.lvl ) * 0.4f );
		heal = ampHeal( hero, heal );   //受治疗增幅（统一口径，同击杀回血词条）
		if (heal <= 0) return;
		s.cooldown = VAMPIRIC_FANG_COOLDOWN;
		s.floorUses++;
		int healed = Math.min( hero.HT - hero.HP, heal );
		if (healed > 0 && !DyingCounterShield.healingBlocked( hero )) {
			hero.heal( heal );
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
		}
		GLog.p("吸血之牙：撕咬猎物恢复 " + healed + " 点生命值（本层 " + s.floorUses + "/" + vampiricFangUsesPerFloor() + "）");
	}

	/** 暴上加暴：当前叠加的暴击率（0~1；层数 × 1%）。非英雄/未点天赋返回 0。 */
	public static float critStackChance( Char attacker ) {
		if (!(attacker instanceof Hero) || attacker != Dungeon.hero) return 0f;
		if (!Dungeon.hasLegendTalent( LegendTalent.CRIT_ON_CRIT )) return 0f;
		CritStackBuff b = ((Hero) attacker).buff( CritStackBuff.class );
		return b == null ? 0f : Math.max( 0, b.stacks ) * 0.01f;
	}

	/**
	 * 暴上加暴：溢出暴击率转化的暴击倍率总量封顶（2026-11-05 玩家口径）。
	 * 超过 100% 的溢出暴击率按 1:1 转为暴击倍率，本天赋转化获得的倍率至多 +25%
	 * （约 25 层后溢出不再增值）。封顶仅作用于本天赋自身，不影响其他溢出转暴伤来源
	 * （如剑仙「无尽之刃」的 1:1 无上限转化）。
	 */
	public static final float CRIT_STACK_OVERFLOW_CAP = 0.25f;

	/**
	 * 暴上加暴：攻击命中怪物叠 1% 暴击率（属于攻击特效，仅带特效段触发；
	 * 多段攻击特效可多次叠加）。建筑单位（冰块等）不叠（同心之钢口径）。
	 * 由 Char.attack 命中段调用（!noProcs）。
	 */
	public static void critStackOnHit( Char attacker, Char defender ) {
		if (!(attacker instanceof Hero) || attacker != Dungeon.hero) return;
		if (defender == null || !defender.isAlive()) return;
		if (Char.hasProp( defender, Char.Property.BUILDING )) return;
		if (defender.alignment != Char.Alignment.ENEMY) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.CRIT_ON_CRIT )) return;
		Buff.affect( (Hero) attacker, CritStackBuff.class ).addStack();
	}

	/** 血球：击杀怪物掉落血色露珠（每层至多 5 个）。 */
	private static void bloodOrbOnKill( Hero hero, Char victim ) {
		BloodOrbState s = Buff.affect( hero, BloodOrbState.class );
		if (s.droppedThisFloor >= BloodOrbState.MAX_PER_FLOOR) return;
		s.droppedThisFloor++;
		com.shatteredpixel.shatteredpixeldungeon.items.BloodDew dew = new com.shatteredpixel.shatteredpixeldungeon.items.BloodDew();
		Dungeon.level.drop( dew, victim.pos ).sprite.drop();
		GLog.p("血球：怪物掉落了一颗血色露珠（本层 " + s.droppedThisFloor + "/" + BloodOrbState.MAX_PER_FLOOR + "）");
	}

	/** 血色露珠拾取（BloodDew.doPickUp 调用）：3 回合内共恢复 5+8%已损生命值（受治疗增幅，可叠加预算）。 */
	public static void onBloodDewPicked( Hero hero ) {
		if (hero == null || !hero.isAlive()) return;
		int lost = Math.max( 0, hero.HT - hero.HP );
		int total = Math.round( 5f + lost * 0.08f );
		total = ampHeal( hero, total );   //受治疗增幅
		if (total <= 0) return;
		BloodOrbHeal b = Buff.affect( hero, BloodOrbHeal.class );
		b.remaining += total;
		b.turns = 3;
		b.perTurn = Math.max( 1, (int) Math.ceil( b.remaining / 3f ) );
		GLog.p("血球：血色露珠将在 3 回合内恢复你 " + b.remaining + " 点生命值");
	}

	/**
	 * 饮血剑：每层前 4 场战斗，每场战斗的首次攻击恢复 2+[10%最小攻击力] 血量
	 * （受治疗增幅；属于攻击特效，仅带特效段触发，多段攻击特效可多次触发本效果）；
	 * 触发时血量已满则转化为护盾，持续到战斗结束。
	 * 由 Char.attack 命中段调用（!noProcs）。
	 */
	public static void bloodDrinkSwordOnHit( Char attacker, Char defender ) {
		if (!(attacker instanceof Hero) || attacker != Dungeon.hero) return;
		if (defender == null || !defender.isAlive()) return;
		if (Char.hasProp( defender, Char.Property.BUILDING )) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.DRINK_BLOOD_SWORD )) return;
		Hero hero = (Hero) attacker;
		BloodDrinkSwordState s = hero.buff( BloodDrinkSwordState.class );
		if (s == null) return;
		if (!inCombat( hero )) return;
		if (s.battlesThisFloor < 1 || s.battlesThisFloor > BLOOD_SWORD_BATTLES_PER_FLOOR) return;
		if (s.healedThisBattle) return;
		s.healedThisBattle = true;
		KindOfWeapon w = hero.belongings.weapon();
		int minAtk = (w == null) ? 0 : Math.max( 0, w.min() );
		int heal = Math.round( 2f + minAtk * 0.10f );
		heal = ampHeal( hero, heal );   //受治疗增幅
		if (heal <= 0) return;
		if (hero.HP >= hero.HT) {
			//血量已满：转化为护盾，持续到战斗结束
			Buff.affect( hero, BloodDrinkShield.class ).incShield( heal );
			GLog.p("饮血剑：血量已满，本次吸血转化为 " + heal + " 点护盾（战斗结束时消散）");
		} else {
			int healed = Math.min( hero.HT - hero.HP, heal );
			if (healed > 0 && !DyingCounterShield.healingBlocked( hero )) {
				hero.heal( heal );
				if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
				GLog.p("饮血剑：首次攻击恢复 " + healed + " 点生命值");
			}
		}
	}

	/**
	 * 饮血剑·血宴变种：吸血溢出治疗转化为护盾（至多 10% 最大生命值）。
	 * 由 LifestealFatigue.heal 在吸血溢出时调用，返回未转化的剩余溢出量
	 * （剩余部分照旧交给蓄血袋等既有溢出通道）。
	 */
	public static int bloodSwordOverflowToShield( Hero hero, int overflow ) {
		if (hero == null || overflow <= 0) return overflow;
		BloodDrinkSwordState s = hero.buff( BloodDrinkSwordState.class );
		if (s == null || !s.variant) return overflow;
		int cap = Math.round( hero.HT * 0.10f );
		int cur = 0;
		Barrier bar = hero.buff( Barrier.class );
		if (bar != null) cur = bar.shielding();
		int add = Math.min( overflow, Math.max( 0, cap - cur ) );
		if (add > 0) {
			Buff.affect( hero, Barrier.class ).incShield( add );
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "盾+" + add );
			GLog.p("饮血剑：吸血溢出转化为 " + add + " 点护盾");
		}
		return overflow - add;
	}

	/** 吸血之牙状态：冷却计时 + 每层已用次数（进新楼层重置次数）。 */
	public static class VampiricFangState extends Buff {
		public int cooldown = 0;
		public int floorUses = 0;
		{ revivePersists = true; }
		@Override
		public boolean act() {
			if (cooldown > 0) cooldown--;
			spend( TICK );
			return true;
		}
		public void onNewFloor() { floorUses = 0; }
		private static final String COOLDOWN = "vf_cooldown";
		private static final String FLOOR_USES = "vf_floor_uses";
		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( COOLDOWN, cooldown );
			bundle.put( FLOOR_USES, floorUses );
		}
		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			cooldown = bundle.getInt( COOLDOWN );
			floorUses = bundle.getInt( FLOOR_USES );
		}
	}

	/** 暴上加暴层数：每次攻击命中怪物 +1；离开楼层清零（存档持久化，仅本层有意义）。 */
	public static class CritStackBuff extends Buff {
		public int stacks = 0;
		{ revivePersists = true; }
		@Override
		public boolean act() {
			spend( TICK );
			return true;
		}
		public void addStack() { stacks++; }
		private static final String STACKS = "coc_stacks";
		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( STACKS, stacks );
		}
		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			stacks = bundle.getInt( STACKS );
		}
	}

	/** 血球状态：本层已掉落血色露珠数（进新楼层重置）。 */
	public static class BloodOrbState extends Buff {
		public static final int MAX_PER_FLOOR = 5;
		public int droppedThisFloor = 0;
		{ revivePersists = true; }
		@Override
		public boolean act() {
			spend( TICK );
			return true;
		}
		public void onNewFloor() { droppedThisFloor = 0; }
		private static final String DROPPED = "bo_dropped";
		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DROPPED, droppedThisFloor );
		}
		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			droppedThisFloor = bundle.getInt( DROPPED );
		}
	}

	/** 血球治疗：3 回合内共恢复 remaining 点（拾取时按 5+8%已损 计算总量，可叠加）。 */
	public static class BloodOrbHeal extends Buff {
		public int remaining = 0;
		public int perTurn = 0;
		public int turns = 0;
		{ type = buffType.POSITIVE; }
		@Override
		public boolean act() {
			if (target instanceof Hero && remaining > 0 && turns > 0) {
				Hero hero = (Hero) target;
				if (!DyingCounterShield.healingBlocked( hero )) {
					int lost = Math.max( 0, hero.HT - hero.HP );
					int heal = Math.min( Math.min( perTurn, remaining ), lost );
					if (heal > 0) {
						hero.heal( heal );
						remaining -= heal;
						if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
				turns--;
			}
			if (remaining <= 0 || turns <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}
		@Override
		public String toString() { return "血球"; }
		@Override
		public String desc() { return "血色露珠的滋养：3 回合内共恢复 " + remaining + " 点生命值。"; }
		private static final String REMAINING = "boh_remaining";
		private static final String PER_TURN = "boh_per_turn";
		private static final String TURNS = "boh_turns";
		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( REMAINING, remaining );
			bundle.put( PER_TURN, perTurn );
			bundle.put( TURNS, turns );
		}
		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			remaining = bundle.getInt( REMAINING );
			perTurn = bundle.getInt( PER_TURN );
			turns = bundle.getInt( TURNS );
		}
	}

	/** 饮血剑状态：是否血宴变种 + 本层战斗计数 + 本场战斗是否已触发首攻回血。 */
	public static class BloodDrinkSwordState extends Buff {
		public boolean variant = false;
		public int battlesThisFloor = 0;
		public boolean inCombatLast = false;
		public boolean healedThisBattle = false;
		{ revivePersists = true; }
		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			boolean combat = inCombat( hero );
			if (combat && !inCombatLast) {
				//新一场战斗开始
				battlesThisFloor++;
				healedThisBattle = false;
			}
			inCombatLast = combat;
			spend( TICK );
			return true;
		}
		public void onNewFloor() {
			battlesThisFloor = 0;
			inCombatLast = false;
			healedThisBattle = false;
		}
		private static final String VARIANT = "bds_variant";
		private static final String BATTLES = "bds_battles";
		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( VARIANT, variant );
			bundle.put( BATTLES, battlesThisFloor );
		}
		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			variant = bundle.getBoolean( VARIANT );
			battlesThisFloor = bundle.getInt( BATTLES );
		}
	}

	/** 饮血剑护盾：满血转化的护盾，持续到战斗结束（脱战即消散）。 */
	public static class BloodDrinkShield extends ShieldBuff {
		{ type = buffType.POSITIVE; }
		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !inCombat( (Hero) target ) || shielding() <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}
		@Override
		public String toString() { return "饮血剑护盾"; }
		@Override
		public String desc() { return "饮血剑转化的护盾（" + shielding() + "），战斗结束时消散。"; }
	}

	// -------- 饮血剑·血宴变种：选择武器附魔吸血词条 --------

	/** 饮血剑·血宴变种：进入武器选择流程（可选 1~2 件，延迟一帧弹窗同荆棘护甲口径）。 */
	public static void startBloodSwordWeaponSelect( Hero hero ) {
		if (hero == null) return;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new BloodSwordBagWindow( hero, new ArrayList<Item>() ) );
			}
		} );
	}

	/** 饮血剑·血宴变种：武器选择器（可选 1~2 件武器，点「确定」结算）。 */
	private static class BloodSwordSelector extends WndBag.ItemSelector {

		private final Hero hero;
		private final ArrayList<Item> picked;

		BloodSwordSelector( Hero hero, ArrayList<Item> picked ) {
			this.hero = hero;
			this.picked = picked;
		}

		@Override
		public String textPrompt() {
			return "饮血剑·血宴：选择武器（已选 " + picked.size() + "/2，选 1~2 件后点「确定」）";
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)
					&& !picked.contains( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) return;
			if (!hero.belongings.contains( item )) return;
			if (picked.contains( item )) return;
			picked.add( item );
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new BloodSwordBagWindow( hero, picked ) );
				}
			} );
		}
	}

	/** 饮血剑·血宴变种：带「确定」按钮的武器选择窗（外观与荆棘护甲窗一致）。 */
	private static class BloodSwordBagWindow extends WndBag {

		private final Hero hero;
		private final BloodSwordSelector sel;

		BloodSwordBagWindow( Hero hero, ArrayList<Item> picked ) {
			super( hero.belongings.backpack, new BloodSwordSelector( hero, picked ) );
			this.hero = hero;
			this.sel = (BloodSwordSelector) getSelector();
			RedButton confirm = new RedButton( "确定" ) {
				@Override
				protected void onClick() {
					if (sel.picked.isEmpty()) {
						GLog.w("饮血剑·血宴：请至少选择 1 件武器，再点确定");
						return;
					}
					completeBloodSwordWeapons( hero, sel.picked );
					hide();
					GameScene.ready();
				}
			};
			confirm.setRect( 0, height + 1, width, 16 );
			add( confirm );
			resize( width, (int)confirm.bottom() + 2 );
			layoutTabs();
		}

		@Override
		protected void onClick( Tab tab ) {
			//切标签重开带「确定」按钮的窗（同荆棘护甲窗口径）
			hide();
			GameScene.show( new BloodSwordBagWindow( hero, new ArrayList<Item>( sel.picked ) ) );
		}
	}

	/** 饮血剑·血宴变种结算：为选中武器附魔吸血 15% 词条（已有吸血词条则覆盖其数值）。 */
	private static void completeBloodSwordWeapons( Hero hero, ArrayList<Item> picked ) {
		ArrayList<Item> valid = new ArrayList<>();
		for (Item it : picked) {
			if (hero.belongings.contains( it ) && it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) {
				valid.add( it );
			}
		}
		if (valid.isEmpty()) {
			GLog.w("饮血剑·血宴：选中的武器均不在身上，附魔作废");
			return;
		}
		for (Item it : valid) {
			//已有吸血词条则先移除（覆盖数值口径），再写入固定 15%
			if (it.hasAffixes() && it.affixes() != null) {
				it.affixes().removeIf( a -> a.length >= 1 && a[0] == Affix.LIFESTEAL.id() );
			}
			it.addAffix( Affix.LIFESTEAL.id(), BLOOD_SWORD_VARIANT_LIFESTEAL );
		}
		GLog.p("饮血剑·血宴：已为 " + valid.size() + " 件武器附魔吸血 " + BLOOD_SWORD_VARIANT_LIFESTEAL + "% 词条");
	}

	//******** 植物分担 / 根系连接 / 根系感知 ********

	/** 植物分担的减伤上限：50 + 英雄等级。 */
	public static final int PLANT_SHARE_BASE = 50;

	/**
	 * 植物分担 / 根系连接：英雄挨打前的两道植物防线。
	 * <p>
	 * 植物分担——1 范围内有植物或草丛就消耗掉它，挡下至多 50+[等级] 点伤害，超出的照常承受。
	 * 优先消耗植物，没有植物再消耗草丛。
	 * 根系连接（2026-11-04 重做）——你处在草坪中（普通草/犁沟草/高草）时，受到的伤害 -30%。
	 */
	private static int plantGuard( Hero hero, int dmg, Object src ) {
		if (dmg <= 0 || Dungeon.level == null) return dmg;

		if (Dungeon.hasLegendTalent( LegendTalent.PLANT_SHARE )) {
			int block = PLANT_SHARE_BASE + hero.lvl;
			com.shatteredpixel.shatteredpixeldungeon.plants.Plant shield = findPlant( hero.pos, 1 );
			if (shield != null) {
				GLog.p( "植物分担：植物替你挡下了 " + Math.min( dmg, block ) + " 点伤害" );
				shield.trigger();
				return Math.max( 0, dmg - block );
			}
			int grass = findGrass( hero.pos, 1 );
			if (grass != -1) {
				GLog.p( "植物分担：草丛替你挡下了 " + Math.min( dmg, block ) + " 点伤害" );
				Dungeon.level.set( grass, Terrain.GRASS );
				return Math.max( 0, dmg - block );
			}
		}

		if (Dungeon.hasLegendTalent( LegendTalent.ROOT_CONNECT ) && isOnGrass( hero )) {
			dmg = Math.max( 0, Math.round( dmg * (1f - ROOT_CONNECT_GRASS_DEF) ) );
		}

		return dmg;
	}

	/** 根系连接：英雄当前格是否为草坪（普通草 / 犁沟草 / 高草都算） */
	private static boolean isOnGrass( Hero hero ) {
		if (hero == null || Dungeon.level == null || hero.pos < 0) return false;
		int t = Dungeon.level.map[hero.pos];
		return t == Terrain.GRASS || t == Terrain.FURROWED_GRASS || t == Terrain.HIGH_GRASS;
	}

	/**
	 * 根系感知：敌人踩踏草丛时，英雄获得该敌人的视野若干回合。
	 * HighGrass.trample 里调用（只有敌人踩才给，英雄自己踩不算）。
	 * 标记挂在敌人身上，由 Level.updateFieldOfView 认标记放行（同灵视标记那套）。
	 */
	public static void onEnemyTrampledGrass( Char ch ) {
		//2026-10-30：根系感知已被「扎根」替换，旧「踩草给视野」效果停用（枚举名保留用于旧档）
		if (true) return;
		if (ch == null || ch == Dungeon.hero) return;
		if (ch.alignment != Char.Alignment.ENEMY) return;
		if (!Dungeon.hasLegendTalent( LegendTalent.ROOT_SENSE )) return;
		RootSenseMark mark = ch.buff( RootSenseMark.class );
		if (mark == null) {
			mark = Buff.affect( ch, RootSenseMark.class );
		}
		mark.set( ROOT_SENSE_VISION );
		Dungeon.observe();
		GLog.i( "根系感知：感知到踩草的敌人，持续 " + (int)ROOT_SENSE_VISION + " 回合" );
	}

	/** 范围 radius 内最近的一株植物（没有返回 null） */
	private static com.shatteredpixel.shatteredpixeldungeon.plants.Plant findPlant( int pos, int radius ) {
		if (Dungeon.level == null) return null;
		for (com.shatteredpixel.shatteredpixeldungeon.plants.Plant p
				: Dungeon.level.plants.valueList()) {
			if (p != null && Dungeon.level.distance( pos, p.pos ) <= radius) {
				return p;
			}
		}
		return null;
	}

	/** 范围 radius 内最近的草丛格子（高草/犁沟草），没有返回 -1 */
	private static int findGrass( int pos, int radius ) {
		if (Dungeon.level == null) return -1;
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int i = 0; i < Dungeon.level.length(); i++) {
			int t = Dungeon.level.map[i];
			if (t != Terrain.HIGH_GRASS && t != Terrain.FURROWED_GRASS) continue;
			int d = Dungeon.level.distance( pos, i );
			if (d <= radius && d < bestD) {
				bestD = d;
				best = i;
			}
		}
		return best;
	}

	//*************************** 第二十四期：双重麻烦（2026-11-01） ***************************

	/** 双重麻烦：最小攻击力/抵挡值加成 = (int)(1 + 当前楼层 × 0.3)，向下取整。 */
	public static int doubleTroubleBonusMin() {
		return (int)(1f + Math.max(0, Dungeon.depth) * 0.3f);
	}

	/** 双重麻烦：最大攻击力/抵挡值加成 = (int)(2 + 当前楼层 × 0.5)，向下取整。 */
	public static int doubleTroubleBonusMax() {
		return (int)(2f + Math.max(0, Dungeon.depth) * 0.5f);
	}

	/**
	 * 传说天赋「双重麻烦」：该件装备是否属于"已装备同款 + 背包同款"这一对。
	 * <p>
	 * 判定为同一类物品（getClass 相同，忽略等级/附魔/刻印/词条）；
	 * 背包（含收纳袋）与副手武器槽都算"背包"；多件同款不叠加（每件只加一次，加成本身是固定值）。
	 * 装备本体与背包副本查询都返回 true——所以两件都会获得加成（换手后同样生效）。
	 */
	public static boolean doubleTroublePaired( Item item ) {
		if (item == null) return false;
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return false;
		if (!Dungeon.hasLegendTalent( LegendTalent.DOUBLE_TROUBLE )) return false;

		Belongings b = hero.belongings;
		Item equipped;
		if (item instanceof Armor) {
			equipped = b.armor();
		} else if (item instanceof KindOfWeapon) {
			equipped = b.weapon();
		} else {
			return false;
		}
		if (equipped == null || equipped.getClass() != item.getClass()) return false;

		//背包与收纳袋里的同款（getBags 不含装备栏，查询背包内那件时会命中它自己）
		for (Bag bag : b.getBags()) {
			for (Item it : bag.items) {
				if (it.getClass() == equipped.getClass()) return true;
			}
		}
		//副手武器槽视为背包
		return b.secondWep() != null && b.secondWep().getClass() == equipped.getClass();
	}

	// ==================== 第二十七期：巨人杀手 / 当心蛋糕（2026-11-10） ====================

	/**
	 * 巨人杀手：仅武器攻击（近战/投掷/弓）对敌对怪物按【双方最大生命值差】增/减伤。
	 * Δ = 敌人最大生命 − 你最大生命：
	 *   Δ ≥ +1200 -> +18%（封顶）；Δ ≥ 0 -> +1% + 17% × Δ/1200；Δ &lt; 0 -> −1% − 9% × min(1, |Δ|/50)（封底 −10%）。
	 * 空手（含法杖近战）不吃；建筑、友军、非怪物单位不吃。
	 * 由 Char.attack 在 dmg*dmgMulti 之后调用（近战与投掷/弓都走该入口）。
	 */
	public static float giantSlayerDamageMultiplier( Hero hero, Char target ) {
		if ( hero == null || target == null ) return 1f;
		if ( !Dungeon.hasLegendTalent( LegendTalent.GIANT_SLAYER ) ) return 1f;
		if ( !(target instanceof Mob) || target.alignment != Char.Alignment.ENEMY ) return 1f;
		if ( Char.hasProp( target, Char.Property.BUILDING ) ) return 1f;
		//仅武器攻击：空手/法杖近战（attackingWeapon 不是 KindOfWeapon）不吃
		Item wep = hero.belongings == null ? null : hero.belongings.attackingWeapon();
		if ( !(wep instanceof KindOfWeapon) ) return 1f;
		if ( com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed( hero ) ) return 1f;

		int diff = target.HT - hero.HT;
		if ( diff >= 1200 ) return 1.18f;
		if ( diff >= 0 ) return 1f + 0.01f + 0.17f * diff / 1200f;
		return 1f - ( 0.01f + 0.09f * Math.min( 1f, -diff / 50f ) );
	}

	/** 当心蛋糕：统计当前楼层地面上的蛋糕数量。 */
	public static int countCakesOnLevel() {
		if ( Dungeon.level == null ) return 0;
		int count = 0;
		for ( Heap h : Dungeon.level.heaps.valueList() ) {
			if ( h == null || h.isEmpty() ) continue;
			for ( Item it : h.items ) {
				if ( it instanceof com.shatteredpixel.shatteredpixeldungeon.items.Cake ) count++;
			}
		}
		return count;
	}

	/**
	 * 当心蛋糕：在当前楼层随机生成 count 个蛋糕。
	 * 避开水面/深渊/楼梯与出入口/未开启的锁房/已有物品堆/单位所在格/英雄脚下。
	 */
	public static void spawnCakes( int count ) {
		if ( Dungeon.level == null || count <= 0 ) return;
		for ( int i = 0; i < count; i++ ) {
			int cell = findCakeCell();
			if ( cell < 0 ) return;
			Heap heap = Dungeon.level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.Cake(), cell );
			heap.type = Heap.Type.HEAP;
			if ( heap.sprite != null ) heap.sprite.drop( cell );
		}
	}

	private static int findCakeCell() {
		for ( int tries = 0; tries < 80; tries++ ) {
			int cell = Random.Int( Dungeon.level.length() );
			if ( cell < 0 || cell >= Dungeon.level.length() ) continue;
			if ( !Dungeon.level.passable[cell] || Dungeon.level.avoid[cell] ) continue;
			if ( Dungeon.level.water[cell] ) continue;
			int terrain = Dungeon.level.map[cell];
			if ( terrain == Terrain.ENTRANCE || terrain == Terrain.EXIT
					|| terrain == Terrain.LOCKED_EXIT || terrain == Terrain.UNLOCKED_EXIT ) continue;
			if ( Dungeon.level.isInUnopenedLockedRoom( cell ) ) continue;
			if ( Actor.findChar( cell ) != null ) continue;
			if ( Dungeon.level.heaps.get( cell ) != null ) continue;
			if ( Dungeon.hero != null && Dungeon.hero.pos == cell ) continue;
			return cell;
		}
		return -1;
	}

	/** 当心蛋糕：单位踏入蛋糕格即吃掉（Char.move 调用，覆盖英雄/怪物/友方召唤物）。 */
	public static void onCharStepOnCake( Char ch, int cell ) {
		if ( ch == null || Dungeon.level == null ) return;
		if ( !Dungeon.hasLegendTalent( LegendTalent.CAKE_ALERT ) ) return;
		Heap heap = Dungeon.level.heaps.get( cell );
		if ( heap == null || heap.isEmpty() ) return;
		Item cake = null;
		for ( Item it : heap.items ) {
			if ( it instanceof com.shatteredpixel.shatteredpixeldungeon.items.Cake ) {
				cake = it;
				break;
			}
		}
		if ( cake == null ) return;
		heap.remove( cake );

		if ( ch instanceof Hero ) {
			cakeEatenByHero( (Hero) ch );
		} else {
			cakeEatenByMob( ch );
		}
	}

	/** 当心蛋糕：英雄吃掉（10% + 额外 5% 已损治疗、25~50 金币、150 饱食度）。 */
	public static void cakeEatenByHero( Hero hero ) {
		if ( hero == null || !hero.isAlive() ) return;
		int lost = Math.max( 0, hero.HT - hero.HP );
		int heal = ampHeal( hero, Math.round( lost * 0.15f ) );
		if ( heal > 0 ) {
			hero.heal( heal );
			if ( hero.sprite != null ) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
		int gold = Random.IntRange( 25, 50 );
		Dungeon.gold += gold;
		com.shatteredpixel.shatteredpixeldungeon.Statistics.goldCollected += gold;
		Buff.affect( hero, Hunger.class ).satisfy( 150 );
		GLog.p( "当心蛋糕：恢复 " + heal + " 点生命值，获得 " + gold + " 金币，饱食度 +150" );
	}

	/**
	 * 当心蛋糕：非英雄单位吃掉。
	 * 所有单位恢复 10% 已损生命值；敌对怪物额外永久 +10 最大生命值（可叠加），友方只回血。
	 */
	public static void cakeEatenByMob( Char ch ) {
		if ( ch == null || !ch.isAlive() ) return;
		int lost = Math.max( 0, ch.HT - ch.HP );
		int heal = Math.round( lost * 0.10f );
		if ( heal > 0 ) {
			ch.HP = Math.min( ch.HT, ch.HP + heal );
			if ( ch.sprite != null ) ch.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		}
		if ( ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY
				&& !Char.hasProp( ch, Char.Property.BUILDING ) ) {
			ch.HT += 10;
			ch.HP = Math.min( ch.HT, ch.HP + 10 );
			if ( ch.sprite != null ) ch.sprite.showStatus( CharSprite.POSITIVE, "+10" );
		}
	}

	/** 当心蛋糕：本层蛋糕全部被吃掉后，每 400 回合在当前楼层刷新 1 个（随存档持久化）。 */
	public static class CakeAlertTracker extends Buff {
		private static final int RESPAWN_TURNS = 400;
		private int turnsSinceCleared = 0;
		{ revivePersists = true; }

		@Override
		public boolean act() {
			if ( !Dungeon.hasLegendTalent( LegendTalent.CAKE_ALERT ) || Dungeon.level == null ) {
				detach();
				return true;
			}
			if ( countCakesOnLevel() == 0 ) {
				turnsSinceCleared++;
				if ( turnsSinceCleared >= RESPAWN_TURNS ) {
					turnsSinceCleared = 0;
					spawnCakes( 1 );
					GLog.i( "当心蛋糕：地图上刷新了一个蛋糕" );
				}
			} else {
				turnsSinceCleared = 0;
			}
			spend( TICK );
			return true;
		}

		private static final String TURNS = "cat_turns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS, turnsSinceCleared );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turnsSinceCleared = bundle.getInt( TURNS );
		}
	}

	// ==================== 2026-12-02：延迟等待 / 动态数值 ====================

	/** 当前传说天赋选择阶段：1/2/3。主线 2/7/16，混沌 1/6/11，试炼 2/5/8。 */
	public static int currentLegendStage() {
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
			return Dungeon.depth >= 8 ? 3 : Dungeon.depth >= 5 ? 2 : 1;
		}
		if (Dungeon.isChallenged(Challenges.CHAOS_DUNGEON)) {
			return Dungeon.depth >= 11 ? 3 : Dungeon.depth >= 6 ? 2 : 1;
		}
		return Dungeon.depth >= 16 ? 3 : Dungeon.depth >= 7 ? 2 : 1;
	}

	/** 骸骨镀层：当前楼层实际减伤（2+楼层数×0.3，四舍五入）。 */
	public static int bonePlatingReduction() {
		return Math.max(0, Math.round(2f + Math.max(0, Dungeon.depth) * 0.3f));
	}

	/**
	 * 延迟等待：发放药水/金币；第一/二次选择把机会排期到下个阶段，第三次选择随机升级 1 件装备。
	 * 注意：本方法不写入已拥有天赋集合，调用方负责消费本次选择机会。
	 */
	public static void applyDelayWait(Hero hero) {
		if (hero == null) return;
		int stage = currentLegendStage();
		int gold = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain(200 + stage * 100);
		Dungeon.gold += gold;
		com.shatteredpixel.shatteredpixeldungeon.Statistics.goldCollected += gold;

		PotionOfSmallHealing potion = new PotionOfSmallHealing();
		potion.identify();
		if (potion.collect()) {
			GLog.p("延迟等待：获得 1 瓶小型治疗药水与 " + gold + " 金币");
		} else {
			Dungeon.level.drop(potion, hero.pos).sprite.drop(hero.pos);
			GLog.w("延迟等待：背包已满，小型治疗药水掉落在地面；获得 " + gold + " 金币");
		}

		if (stage >= 3) {
			if (!upgradeRandomDelayItem(hero)) {
				ScrollOfUpgrade scroll = new ScrollOfUpgrade();
				scroll.identify();
				if (!scroll.collect()) {
					Dungeon.level.drop(scroll, hero.pos).sprite.drop(hero.pos);
				}
				GLog.p("延迟等待：没有可升级的武器/护甲/神器，改为获得 1 张升级卷轴");
			}
		} else {
			Dungeon.legendDelayPending++;
			int due = stage + 1;
			if (Dungeon.legendDelayDueStage <= 0 || due < Dungeon.legendDelayDueStage) {
				Dungeon.legendDelayDueStage = due;
			}
			GLog.p("延迟等待：本次选择机会已移动到下个阶段开始时");
		}
	}

	/** 延迟等待：随机升级 1 件可升级的武器/护甲/神器。返回是否有目标。 */
	private static boolean upgradeRandomDelayItem(Hero hero) {
		ArrayList<Item> eligible = new ArrayList<>();
		for (Item it : collectOwnedEquipment()) {
			if (delayUpgradeEligible(it)) eligible.add(it);
		}
		if (eligible.isEmpty()) return false;
		Item item = Random.element(eligible);
		if (item instanceof Artifact) {
			((Artifact) item).upgradeOneVisibleLevelByTalent();
		} else {
			upgradeItemPreserving(item, 1);
		}
		GLog.p("延迟等待：随机使「" + item.name() + "」提升 1 级");
		return true;
	}

	/** 延迟等待的可升级目标：武器/护甲按 isUpgradable；神器按可见等级 0~10。 */
	private static boolean delayUpgradeEligible(Item item) {
		if (item == null) return false;
		if (item instanceof Artifact) {
			return ((Artifact) item).canUpgradeOneVisibleLevelByTalent();
		}
		return (item instanceof Weapon || item instanceof Armor) && item.isUpgradable();
	}

	/** 延迟选择机会是否已到期（下个阶段开始时；按下一次传说选择楼层判定）。 */
	public static boolean isDelaySelectionDue() {
		if (Dungeon.legendDelayPending <= 0 || Dungeon.legendDelayDueStage <= 0) return false;
		if (Dungeon.branch != 0 && !com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) return false;
		int dueFloor = com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene
				.legendSelectionFloor(Dungeon.legendDelayDueStage - 1);
		return Dungeon.depth >= dueFloor;
	}

	/** 补弹一次「延迟等待」排期的额外选择；返回是否真的弹出。 */
	public static boolean showDelayExtraSelection() {
		if (Dungeon.chessBlocksLegendTalents()) return false;
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return false;
		if (!Dungeon.legendTalentsEnabled
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) {
			return false;
		}
		if (!isDelaySelectionDue()) return false;
		if (WndChooseTalent.anyLegendWindowShown()) return false;
		ArrayList<LegendTalent> exclude = com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene
				.primaryExclude(true);
		//延迟选择本身不能再继续延迟，避免无限套娃
		exclude.add(LegendTalent.DELAY_WAIT);
		if (exclude.size() >= LegendTalent.values().length) return false;
		GameScene.show(WndChooseTalent.delayedSelection(exclude));
		return true;
	}

	/** 延迟选择机会被消费一次（选中或放弃时由窗口调用）。 */
	public static void consumeDelayPending() {
		if (Dungeon.legendDelayPending > 0) {
			Dungeon.legendDelayPending--;
		}
		if (Dungeon.legendDelayPending <= 0) {
			Dungeon.legendDelayPending = 0;
			Dungeon.legendDelayDueStage = 0;
		}
	}
}

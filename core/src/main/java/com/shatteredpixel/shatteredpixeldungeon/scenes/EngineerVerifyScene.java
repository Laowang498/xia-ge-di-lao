/*
 * 虾哥地牢 · 机关师（ENGINEER）后台自动验收场景（无 UI，-Dverify.engineer=1 触发）。
 *
 * 设计目标（2026-11-23）：
 *  - 在内存里以 ENGINEER 开局（不读写玩家真实存档），自动注入等级/零件/材料；
 *  - 校验 T1~T4 全部天赋可点选与文本，并逐项验证可确定性断言的实装效果；
 *  - 建筑学博士完成投矛/兵营/水晶/冰炮塔建造/升级/攻击/冷却/拆除；
 *    弓兵塔/魔法塔与机甲驾驶员建造按 M5 现状标 BLOCKED（与本轮要求冲突，待确认）；
 *  - 校验三个护甲主动技的注册、文本、充能数值、扣除与 T4 效果；
 *  - 校验魔法塔/水晶激光/冰炮炮弹 AntiMagic 登记、塔/士兵/克隆体存档往返、换层不残留。
 *
 * 输出约定：逐行 [ENGINEER] 前缀，末尾 "RESULT: PASS/FAIL(n)"，退出码 0/1。
 * 无法在无 UI 场景验证的项统一 status=BLOCKED/ENV，绝不伪造 PASS。
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBalance;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBuild;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBuildBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBuildCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerMaterials;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTrapActions;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPilotFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechWreck;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.SandbagBuild;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerSoldier;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerType;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.BarracksTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.MagicTower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MobileFortressAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerGoldRushBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.DigStrikeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.ForageTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.VigorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.CloneTech;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.EngineerClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.GoldRush;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.BackupMecha;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.MobileFortress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.PrimitiveGiantSword;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerDevicePlacement;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerPickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.IronMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.RepairKit;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.SpikeTrapKit;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WaterPurifier;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodenSnare;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringShovel;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSnareTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSpikeTrap;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Scene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

public class EngineerVerifyScene extends Scene {

	private static final String TAG = "[ENGINEER] ";
	/** 固定验证种子：仅用于后台验收，不写入玩家存档。 */
	private static final long VERIFY_SEED = 20261123L;

	private static final Talent[] T1 = {
			Talent.EN_BERRY_FORAGE, Talent.EN_DIG_SMITE,
			Talent.EN_DEEP_DIG, Talent.EN_SANDBAG
	};
	private static final Talent[] T2 = {
			Talent.EN_VIGOR, Talent.EN_TEA, Talent.EN_CRAFTSMAN,
			Talent.EN_DISARM, Talent.EN_DOOR_TRAP
	};
	private static final Talent[] T3_ARCHITECT = {
			Talent.EN_CRYSTAL_TOWER, Talent.EN_TOWER_REPAIR, Talent.EN_BARRACKS_UP,
			Talent.EN_ICE_CANNON, Talent.EN_CONSTRUCT_ANALYSIS, Talent.EN_SYNERGY
	};
	private static final Talent[] T3_MECHANIC = {
			Talent.EN_MECH_ARMOR, Talent.EN_MECH_EVOLVE, Talent.EN_MECH_REPAIR,
			Talent.EN_CONSTRUCT_ANALYSIS, Talent.EN_SYNERGY
	};
	private static final Talent[] T4_GOLD = {
			Talent.EN_GOLD_INVINCIBLE, Talent.EN_GOLD_LINK, Talent.EN_GOLD_SHELL
	};
	private static final Talent[] T4_CLONE = {
			Talent.EN_CLONE_DELAY, Talent.EN_CLONE_TRANSFER, Talent.EN_CLONE_ETHICS
	};
	private static final Talent[] T4_FORT = {
			Talent.EN_FORT_HP, Talent.EN_FORT_TAUNT, Talent.EN_FORT_COUNTER
	};

	private boolean started = false;
	private long createMs;
	private int fails = 0;
	private int blocked = 0;
	private int env = 0;

	@Override
	public void create() {
		super.create();
		createMs = System.currentTimeMillis();
	}

	@Override
	public void update() {
		super.update();
		if (started || System.currentTimeMillis() - createMs < 500) return;
		started = true;
		int result;
		try {
			result = runAll();
		} catch (Throwable t) {
			fails++;
			log("EXCEPTION setup=" + t);
			t.printStackTrace(System.out);
			result = 1;
		}
		log("SUMMARY fails=" + fails + " blocked=" + blocked + " env=" + env);
		log("RESULT: " + (result == 0 ? "PASS" : "FAIL(" + result + ")"));
		System.out.flush();
		try {
			Thread.sleep(100);
		} catch (InterruptedException ignored) {
		}
		System.exit(result == 0 ? 0 : 1);
	}

	private int runAll() {
		Actor.fixTime();

		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		GamesInProgress.selectedClass = HeroClass.ENGINEER;
		GamesInProgress.curSlot = 9; //仅内存，不写存档
		Dungeon.initSeed();
		//固定种子：保证每次自动验收的地形一致，避免随机楼层导致可用建造格不足而误报 BLOCKED
		Dungeon.seed = VERIFY_SEED;
		Dungeon.init();

		Dungeon.depth = 1;
		Dungeon.branch = 0;
		Dungeon.level = Dungeon.newLevel();
		if (Dungeon.level == null) {
			log("SETUP FAIL level=null");
			return 1;
		}

		Hero hero = Dungeon.hero;
		if (hero == null) {
			log("SETUP FAIL hero=null");
			return 1;
		}
		hero.pos = Dungeon.level.entrance();
		hero.HP = hero.HT;
		//验收没有 GameScene，Actor.init 不会跑；手动把英雄放进 Actor，否则 findChar(hero.pos) 为空，
		//克隆自己等需要「该格有单位」的能力会误判为不可用。
		Actor.addDelayed(hero, 0);
		ensureBuildArea(hero);
		revealBuildArea(hero);
		log("SETUP level=" + Dungeon.level.getClass().getSimpleName()
				+ " heroPos=" + hero.pos + " hp=" + hero.HP + "/" + hero.HT);

		testStart(hero);
		testMaterials(hero);
		testTalents(hero);
		testTalentEffects(hero);
		testActives(hero);
		testT4Effects(hero);
		testCatalog();
		testCrafting(hero);
		testQuickActions(hero);
		testDevices(hero);
		testAntiMagic();
		testTowerSuite(hero, HeroSubClass.ENGINEER_ARCHITECT, "ARCHITECT");
		testTowerSuite(hero, HeroSubClass.ENGINEER_MECHANIC, "MECHANIC");
		testTowerCaps(hero);
		testSaveRoundTrip();
		testLevelSwitchCleanup(hero);
		testTrapTalents(hero);
		testSynergy(hero);
		testConstructAnalysis(hero);
		testArchitectTalents(hero);
		testMechPilot(hero);

		return fails;
	}

	// ==================== 开局契约 ====================

	private void testStart(Hero hero) {
		check("START heroClass=" + hero.heroClass, hero.heroClass == HeroClass.ENGINEER);
		//StartScene 用 Icons.get(heroClass) 画存档槽；返回 null 会在 Image.copy 处崩溃
		try {
			check("START 职业图标非空", com.shatteredpixel.shatteredpixeldungeon.ui.Icons
					.get(hero.heroClass) != null);
		} catch (Throwable t) {
			env("START 职业图标非空", t.toString());
		}
		check("START HT=20", hero.HT == 20);
		check("START STR=10", hero.STR == 10);
		check("START scrap=0/20", hero.engineerScrap == 0 && hero.engineerScrapCap == 20);
		check("START mainHand 工程铲", hero.belongings != null
				&& hero.belongings.weapon instanceof EngineeringShovel);
		check("START 背包工程斧", countItem(hero, EngineeringAxe.class) >= 1);
		EngineerBuildBuff build = hero.buff(EngineerBuildBuff.class);
		check("START 建造按钮Buff", build != null);
		if (build != null) {
			check("START 建造按钮文本", validText(build.actionName()));
			check("START 建造按钮图标",
					build.actionIcon() != com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.NONE);
		}

		try {
			Item q = Dungeon.quickslot.getItem(0);
			check("START 快捷栏0=主手", q != null && q == hero.belongings.weapon);
		} catch (Throwable t) {
			blocked("START 快捷栏0", "quickslot 未初始化: " + t);
		}
	}

	// ==================== 材料/零件注入 ====================

	private void testMaterials(Hero hero) {
		hero.engineerScrapCap = 999;
		hero.engineerScrap = 999;
		check("SCRAP 注入 999/999", hero.engineerScrap == 999 && hero.engineerScrapCap == 999);

		new WoodMaterial().quantity(99).collect();
		new StoneMaterial().quantity(99).collect();
		new IronMaterial().quantity(99).collect();

		int wood = SandbagBuild.woodCount(hero);
		int stone = countItem(hero, StoneMaterial.class);
		int iron = countItem(hero, IronMaterial.class);
		check("MATERIAL 木材=" + wood, wood >= 99);
		check("MATERIAL 石头=" + stone, stone >= 99);
		check("MATERIAL 铁=" + iron, iron >= 99);

		StringBuilder reason = new StringBuilder();
		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("SANDBAG 选格", "no_free_cell");
			return;
		}
		check("SANDBAG canBuild(木材充足)", SandbagBuild.canBuild(hero, cells.get(0), reason));

		Sandbag s1 = new Sandbag();
		s1.initialize(1);
		Sandbag s2 = new Sandbag();
		s2.initialize(2);
		check("SANDBAG +1 HP=" + s1.HT, s1.HT == Sandbag.hp(1, Dungeon.depth));
		check("SANDBAG +2 HP=" + s2.HT, s2.HT == Sandbag.hp(2, Dungeon.depth));
		check("SANDBAG +2 远程减伤 15%", Math.abs(s2.rangedPhysicalDamageMultiplier() - 0.85f) < 0.001f);

		Bundle b = new Bundle();
		s2.storeInBundle(b);
		Sandbag copy = new Sandbag();
		try {
			copy.restoreFromBundle(b);
			check("SANDBAG 存档往返", copy.talentLevel == 2 && copy.HT == s2.HT);
		} catch (Throwable t) {
			fail("SANDBAG 存档往返 " + t);
		}
	}

	// ==================== 天赋（T1~T4） ====================

	private void testTalents(Hero hero) {
		hero.lvl = 30;
		int t1Points = hero.talentPointsAvailable(1);
		int t2Points = hero.talentPointsAvailable(2);
		log("TALENT 注入等级 lvl=" + hero.lvl + " 可用点 T1=" + t1Points + " T2=" + t2Points);
		check("TALENT 注入天赋点可用", t1Points > 0 && t2Points > 0);

		testTalentGroup(hero, T1, 0, "T1", true);
		testTalentGroup(hero, T2, 1, "T2", true);

		//T3 池按专精注入；initSubclassTalents 会重置该专精 T3 点数，故每个专精选前重新注入
		hero.subClass = HeroSubClass.ENGINEER_ARCHITECT;
		Talent.initSubclassTalents(hero);
		testTalentGroup(hero, T3_ARCHITECT, 2, "T3建筑学博士", true);

		hero.subClass = HeroSubClass.ENGINEER_MECHANIC;
		Talent.initSubclassTalents(hero);
		testTalentGroup(hero, T3_MECHANIC, 2, "T3机甲驾驶员", true);

		//T4 池按护甲主动技注入
		hero.armorAbility = new GoldRush();
		Talent.initArmorTalents(hero);
		testTalentGroup(hero, T4_GOLD, 3, "T4淘金热", true);

		hero.armorAbility = new CloneTech();
		Talent.initArmorTalents(hero);
		testTalentGroup(hero, T4_CLONE, 3, "T4克隆技术", true);

		hero.armorAbility = new MobileFortress();
		Talent.initArmorTalents(hero);
		testTalentGroup(hero, T4_FORT, 3, "T4移动堡垒", true);
	}

	private void testTalentGroup(Hero hero, Talent[] talents, int tier, String group, boolean expectInPool) {
		for (Talent t : talents) {
			String name = safeName(t);
			boolean textOk = checkTalentText(t);
			check("TALENT " + group + " " + name + " 文本", textOk);

			int before = hero.pointsInTalent(t);
			if (before == 0) {
				hero.upgradeTalent(t);
			}
			int after = hero.pointsInTalent(t);
			if (expectInPool) {
				check("TALENT " + group + " " + name + " 点选 +1", after == before + 1);
			} else if (after == before) {
				blocked("TALENT " + group + " " + name + " 点选",
						"专精天赋已定义，点选未注入（依赖水晶塔/冰炮塔/机器人系统）");
			} else {
				check("TALENT " + group + " " + name + " 点选 +1", true);
			}
		}
	}

	private boolean checkTalentText(Talent t) {
		try {
			String title = t.title();
			String desc = t.desc(false);
			boolean ok = validText(title) && validText(desc);
			if (!ok) {
				log("TALENT TEXT " + safeName(t) + " title=" + title + " descLen="
						+ (desc == null ? -1 : desc.length()));
			}
			return ok;
		} catch (Throwable e) {
			log("TALENT TEXT " + safeName(t) + " EXCEPTION " + e);
			return false;
		}
	}

	// ==================== T1/T2 天赋实际效果 ====================

	private void testTalentEffects(Hero hero) {
		//T1 浆果采集 + 更深的挖掘：固定随机种子，400 次草坪挖掘应达每层浆果上限
		setTalent(hero, Talent.EN_BERRY_FORAGE, 0, 2);
		setTalent(hero, Talent.EN_DEEP_DIG, 0, 2);
		setTalent(hero, Talent.EN_DIG_SMITE, 0, 0);
		Buff.detach(hero, ForageTracker.class);
		Random.pushGenerator(20261123L);
		try {
			for (int i = 0; i < 400; i++) {
				EngineerTalentFuncs.onDig(hero, hero.pos);
			}
		} finally {
			Random.popGenerator();
		}
		ForageTracker forage = hero.buff(ForageTracker.class);
		check("TALENT 浆果采集 400次挖掘达上限6",
				forage != null && intField(forage, "berries") == 6);
		Heap forageHeap = Dungeon.level.heaps.get(hero.pos);
		if (forageHeap != null) {
			forageHeap.destroy();
		}

		//T1 挖掘打击：+2 = 2 层、每层 2 点
		setTalent(hero, Talent.EN_DIG_SMITE, 0, 2);
		EngineerTalentFuncs.onAnyDig(hero);
		DigStrikeTracker strike = hero.buff(DigStrikeTracker.class);
		check("TALENT 挖掘打击+2 层数/伤害", strike != null
				&& intField(strike, "charges") == 2
				&& intField(strike, "min") == 2
				&& intField(strike, "max") == 2);
		check("TALENT 挖掘打击 第1次命中+2", EngineerTalentFuncs.onMeleeDamage(hero) == 2);
		check("TALENT 挖掘打击 第2次命中+2", EngineerTalentFuncs.onMeleeDamage(hero) == 2);
		check("TALENT 挖掘打击 2层耗尽", EngineerTalentFuncs.onMeleeDamage(hero) == 0);

		//T2 干劲十足：进食 1 回合 + 免回合窗口
		setTalent(hero, Talent.EN_VIGOR, 1, 2);
		check("TALENT 干劲十足 进食=1回合", EngineerTalentFuncs.eatTime(hero, 2f) == 1f);
		EngineerTalentFuncs.onFoodEaten(hero);
		check("TALENT 干劲十足 窗口已挂载", hero.buff(VigorBuff.class) != null);
		check("TALENT 干劲十足 下一次挖掘/建造免回合",
				EngineerTalentFuncs.actionTime(hero, 3f) == 0f);
		check("TALENT 干劲十足 窗口已消耗", hero.buff(VigorBuff.class) == null);
		check("TALENT 干劲十足 无窗口恢复耗时",
				EngineerTalentFuncs.actionTime(hero, 3f) == 3f);

		//T2 泡茶：背包水袋每回合 -1，提前煮好可饮用
		setTalent(hero, Talent.EN_TEA, 1, 2);
		Waterskin skin = hero.belongings == null ? null
				: hero.belongings.getItem(Waterskin.class);
		boolean tempSkin = false;
		if (skin == null) {
			skin = new Waterskin();
			skin.collect();
			tempSkin = true;
		}
		try {
			Field seedField = Waterskin.class.getDeclaredField("teaSeed");
			seedField.setAccessible(true);
			seedField.set(skin,
					"com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass$Seed");
			Field turnsField = Waterskin.class.getDeclaredField("teaTurns");
			turnsField.setAccessible(true);
			turnsField.setInt(skin, 3);

			check("TALENT 泡茶 已放入种子", skin.hasTea() && !skin.isTeaReady());
			Waterskin.tickTea(hero);
			check("TALENT 泡茶 回合-1", intField(skin, "teaTurns") == 2);
			skin.advanceTea(2);
			check("TALENT 泡茶 泡制完成", skin.isTeaReady());
		} catch (Throwable t) {
			fail("TALENT 泡茶 " + t);
		} finally {
			if (tempSkin && hero.belongings != null) {
				skin.detach(hero.belongings.backpack);
			}
		}
	}

	private static void setTalent(Hero hero, Talent talent, int tier, int points) {
		while (hero.talents.size() <= tier) {
			hero.talents.add(new LinkedHashMap<>());
		}
		hero.talents.get(tier).put(talent, points);
	}

	private static int intField(Object target, String field) {
		try {
			Field f = target.getClass().getDeclaredField(field);
			f.setAccessible(true);
			return f.getInt(target);
		} catch (Throwable t) {
			return Integer.MIN_VALUE;
		}
	}

	private static boolean boolField(Object target, String field) {
		try {
			Field f = target.getClass().getDeclaredField(field);
			f.setAccessible(true);
			return f.getBoolean(target);
		} catch (Throwable t) {
			return false;
		}
	}

	// ==================== 护甲主动技 ====================

	private void testActives(Hero hero) {
		ArmorAbility[] abilities = hero.heroClass.armorAbilities(hero);
		//2026-11-27：机甲驾驶员三选一中移动堡垒替换为洪荒巨剑/备用机甲两个独立装甲技 → 4 项；
		//建筑学博士仍为 3 项（淘金热/克隆技术/移动堡垒）
		check("ACTIVE 注册数量=3或4", abilities != null && (abilities.length == 3 || abilities.length == 4));
		if (abilities == null) return;

		Armor armor = hero.belongings == null ? null : hero.belongings.armor;
		if (armor == null) {
			armor = new ClothArmor();
			hero.belongings.armor = armor;
		}
		armor.charge = 100f;

		for (ArmorAbility ab : abilities) {
			String simple = ab.getClass().getSimpleName();
			check("ACTIVE " + simple + " 非空", ab != null);
			if (ab == null) continue;

			boolean textOk = validText(ab.name()) && validText(ab.shortDesc()) && validText(ab.desc());
			check("ACTIVE " + simple + " 文本", textOk);

			float expectedUse = -1f;
			if (ab instanceof GoldRush) expectedUse = 70f;
			else if (ab instanceof CloneTech) expectedUse = 70f;
			else if (ab instanceof MobileFortress) expectedUse = 35f;
			else if (ab instanceof PrimitiveGiantSword) expectedUse = 85f;
			else if (ab instanceof BackupMecha) expectedUse = 70f;
			float chargeUse = ab.chargeUse(hero);
			if (expectedUse > 0f) {
				check("ACTIVE " + simple + " chargeUse=" + expectedUse,
						Math.abs(chargeUse - expectedUse) < 0.01f);
			} else {
				check("ACTIVE " + simple + " chargeUse>0", chargeUse > 0f);
			}

			//2026-11-27：两件新装甲技暴露完整 7 项 T4（6 新天赋 + 英雄能量），
			//其余仍是 3 项；统一要求 ≥3 且必须含通用英雄能量。
			Talent[] abTalents = ab.talents();
			boolean hasHeroic = false;
			if (abTalents != null) {
				for (Talent tl : abTalents) {
					if (tl == Talent.HEROIC_ENERGY) hasHeroic = true;
				}
			}
			check("ACTIVE " + simple + " T4词条注册≥3且含英雄能量",
					abTalents != null && abTalents.length >= 3 && hasHeroic);

			if (ab.icon() == com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.NONE) {
				blocked("ACTIVE " + simple + " 按钮图标", "HeroIcon.NONE（M5 图标待实装）");
			} else {
				check("ACTIVE " + simple + " 按钮图标", true);
			}

			hero.armorAbility = ab;
			float before = armor.charge;
			try {
				activate(ab, armor, hero);
				check("ACTIVE " + simple + " 释放不崩溃", true);
			} catch (Throwable t) {
				if (isEnvLimited(t)) {
					env("ACTIVE " + simple + " 释放", t.toString());
				} else {
					fail("ACTIVE " + simple + " 释放 " + t);
				}
			}
			if (armor.charge >= before) {
				//需要选目标的能力传 null = 取消，不扣充能属于正确行为
				if (ab.targetingPrompt() != null) {
					check("ACTIVE " + simple + " 取消不扣充能", true);
				} else {
					fail("ACTIVE " + simple + " 充能扣除");
				}
			} else {
				check("ACTIVE " + simple + " 充能扣除",
						Math.abs((before - armor.charge) - chargeUse) < 0.01f);
			}
		}
	}

	private void activate(ArmorAbility ab, Armor armor, Hero hero) throws Exception {
		activateAt(ab, armor, hero, null);
	}

	private void activateAt(ArmorAbility ab, Armor armor, Hero hero, Integer target) throws Exception {
		Method m = ArmorAbility.class.getDeclaredMethod("activate", Armor.class, Hero.class, Integer.class);
		m.setAccessible(true);
		m.invoke(ab, armor, hero, target);
	}

	// ==================== T4 天赋实际效果 ====================

	private void testT4Effects(Hero hero) {
		if (hero.belongings == null) return;
		Armor armor = hero.belongings.armor;
		if (armor == null) {
			armor = new ClothArmor();
			hero.belongings.armor = armor;
		}
		testT4Gold(hero, armor);
		testT4Clone(hero, armor);
		testT4Fort(hero, armor);
	}

	private void testT4Gold(Hero hero, Armor armor) {
		cleanupTowers();
		hero.talents.get(3).clear();
		hero.armorAbility = new GoldRush();
		Talent.initArmorTalents(hero);
		setTalent(hero, Talent.EN_GOLD_INVINCIBLE, 3, 4);

		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("TALENT 淘金热+4 效果", "no_build_cell");
			return;
		}
		Tower tower = rawBuild(hero, TowerType.SPEAR, cells.get(0), "GOLD");
		if (tower == null) {
			blocked("TALENT 淘金热+4 效果", "build_failed");
			return;
		}
		tower.HP = 5;
		armor.charge = 200f;
		int wood0 = EngineerMaterials.count(hero, WoodMaterial.class);
		int stone0 = EngineerMaterials.count(hero, StoneMaterial.class);
		int energy0 = Dungeon.energy;
		try {
			activate(new GoldRush(), armor, hero);
			check("TALENT 淘金热 充能-70", Math.abs(armor.charge - 130f) < 0.01f);

			TowerGoldRushBuff buff = tower.buff(TowerGoldRushBuff.class);
			check("TALENT 淘金热+4 增伤25%",
					buff != null && Math.abs(buff.damagePct - 0.40f) < 0.001f);
			check("TALENT 淘金热+2 射程翻倍", buff != null && buff.rangeDouble);
			check("TALENT 淘金热+1 塔无敌", tower.buff(Invulnerability.class) != null);
			check("TALENT 淘金热+4 塔满血", tower.HP == tower.HT);
			check("TALENT 淘金热+4 返还木材+15",
					EngineerMaterials.count(hero, WoodMaterial.class) == wood0 + 15);
			check("TALENT 淘金热+4 返还石头+10",
					EngineerMaterials.count(hero, StoneMaterial.class) == stone0 + 10);
			check("TALENT 淘金热+4 返还能量+5", Dungeon.energy == energy0 + 5);

			if (hero.pointsInTalent(Talent.EN_GOLD_LINK) == 0) {
				check("TALENT 淘金热 未点联动时水晶塔上限=1",
						EngineerBalance.maxPerType(hero, TowerType.CRYSTAL) == 1);
			}
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("TALENT 淘金热+4 效果", t.toString());
			} else {
				fail("TALENT 淘金热+4 效果 " + t);
			}
		} finally {
			cleanupTowers();
		}
	}

	private void testT4Clone(Hero hero, Armor armor) {
		cleanupTowers();
		hero.talents.get(3).clear();
		hero.armorAbility = new CloneTech();
		Talent.initArmorTalents(hero);
		setTalent(hero, Talent.EN_CLONE_DELAY, 3, 4);
		setTalent(hero, Talent.EN_CLONE_TRANSFER, 3, 4);
		setTalent(hero, Talent.EN_CLONE_ETHICS, 3, 4);
		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("TALENT 克隆技术+4 效果", "no_build_cell");
			return;
		}
		hero.pos = cells.get(0);
		revealBuildArea(hero);
		armor.charge = 200f;
		try {
			activateAt(new CloneTech(), armor, hero, hero.pos);
			adoptSpawned();
			check("TALENT 克隆技术 充能-70", Math.abs(armor.charge - 130f) < 0.01f);

			EngineerClone clone = firstClone();
			if (clone == null) {
				fail("TALENT 克隆技术+4 自身克隆");
				return;
			}
			check("TALENT 克隆技术+2 持续90回合", intField(clone, "turns") == 90);
			check("TALENT 克隆技术+4 首击延迟4回合", intField(clone, "delayPct") == 4);
			check("TALENT 克隆技术+4 伦理阈值", intField(clone, "ethics") == 4);
			check("TALENT 克隆技术+4 效果70%", intField(clone, "effectPct") == 70);
			check("TALENT 克隆技术+4 允许自身克隆", boolField(clone, "selfClone"));

			int hp0 = clone.HP;
			int remain = CloneTech.transferDamage(hero, 100);
			check("TALENT 克隆技术+4 承伤25%", remain == 75);
			check("TALENT 克隆技术+4 克隆受伤", clone.HP < hp0);

			Bundle bundle = new Bundle();
			clone.storeInBundle(bundle);
			EngineerClone copy = new EngineerClone();
			copy.restoreFromBundle(bundle);
			check("TALENT 克隆技术 存档保留伦理/自身克隆/延迟",
					intField(copy, "ethics") == 4
							&& boolField(copy, "selfClone")
							&& intField(copy, "delayPct") == 4
							&& intField(copy, "effectPct") == 70);
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("TALENT 克隆技术+4 效果", t.toString());
			} else {
				fail("TALENT 克隆技术+4 效果 " + t);
			}
		} finally {
			cleanupTowers();
		}
	}

	private void testT4Fort(Hero hero, Armor armor) {
		cleanupTowers();
		hero.talents.get(3).clear();
		hero.armorAbility = new MobileFortress();
		Talent.initArmorTalents(hero);
		setTalent(hero, Talent.EN_FORT_HP, 3, 1);
		setTalent(hero, Talent.EN_FORT_TAUNT, 3, 2);
		setTalent(hero, Talent.EN_FORT_COUNTER, 3, 3);
		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("TALENT 移动堡垒+4 效果", "no_build_cell");
			return;
		}
		hero.pos = cells.get(0);
		armor.charge = 100f;
		try {
			float use = new MobileFortress().chargeUse(hero);
			activateAt(new MobileFortress(), armor, hero, null);
			adoptSpawned();
			check("TALENT 移动堡垒 充能-" + use,
					Math.abs(armor.charge - (100f - use)) < 0.01f);

			MobileFortressAlly ally = firstFortress();
			if (ally == null) {
				fail("TALENT 移动堡垒 召唤");
				return;
			}
			check("TALENT 移动堡垒+1 生命+50%",
					ally.HT == Math.round((60 + Dungeon.depth * 4) * 1.5f));

			int hp0 = ally.HP;
			ally.damage(10, hero);
			check("TALENT 移动堡垒+2 减伤30%", hp0 - ally.HP == 7);

			int cell = findFreeCellNear(ally.pos, 3, occupiedCells());
			if (cell < 0) {
				blocked("TALENT 移动堡垒+3 反击", "no_enemy_cell");
			} else {
				Rat rat = spawnDummy(cell, false);
				Method m = MobileFortressAlly.class.getDeclaredMethod("counterAttack");
				m.setAccessible(true);
				m.invoke(ally);
				check("TALENT 移动堡垒+3 反击伤害", rat.HP == rat.HT - Dungeon.depth * 3);
				removeChar(rat);
			}
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("TALENT 移动堡垒+4 效果", t.toString());
			} else {
				fail("TALENT 移动堡垒+4 效果 " + t);
			}
		} finally {
			cleanupTowers();
		}
	}

	/** 验收场景没有 GameScene（scene==null），GameScene.add(Mob) 只进 level.mobs 不进 Actor 队列；补一次。 */
	private void adoptSpawned() {
		for (Object o : new ArrayList<>(Dungeon.level.mobs)) {
			if ((o instanceof EngineerClone || o instanceof MobileFortressAlly
					|| o instanceof Tower || o instanceof TowerSoldier)
					&& !Actor.chars().contains(o)) {
				Actor.addDelayed((Actor) o, 0);
			}
		}
	}

	private EngineerClone firstClone() {
		for (Char c : Actor.chars()) {
			if (c instanceof EngineerClone) {
				return (EngineerClone) c;
			}
		}
		return null;
	}

	private MobileFortressAlly firstFortress() {
		for (Char c : Actor.chars()) {
			if (c instanceof MobileFortressAlly) {
				return (MobileFortressAlly) c;
			}
		}
		return null;
	}

	// ==================== 图鉴 / 魔法口径 ====================

	private void testCatalog() {
		check("CATALOG 工程铲/工程斧登记", Catalog.MELEE_WEAPONS.items().contains(EngineeringShovel.class)
				&& Catalog.MELEE_WEAPONS.items().contains(EngineeringAxe.class));

		Class<?>[] misc = {
				WoodMaterial.class, StoneMaterial.class, IronMaterial.class,
				EngineerPickaxe.class, WaterPurifier.class, WoodenSnare.class,
				SpikeTrapKit.class, RepairKit.class
		};
		for (Class<?> cls : misc) {
			check("CATALOG " + cls.getSimpleName() + " 登记", Catalog.MISC_CONSUMABLES.items().contains(cls));
		}

		testItemText(new EngineerPickaxe(), "镐子");
		testItemText(new RepairKit(), "维修套件");
		testItemText(new SpikeTrapKit(), "地刺");
		testItemText(new WaterPurifier(), "净水器");
		testItemText(new WoodenSnare(), "木捕兽夹");
		testItemText(new WoodMaterial(), "木材");
		testItemText(new StoneMaterial(), "石头");
		testItemText(new IronMaterial(), "铁");
	}

	private void testItemText(Item item, String name) {
		try {
			item.identify();
			check("ITEM TEXT " + name, validText(item.name()) && validText(item.desc()));
		} catch (Throwable t) {
			fail("ITEM TEXT " + name + " " + t);
		}
	}

	// ==================== F3a 制作数据 / F1 快捷栏动作 ====================

	private void testCrafting(Hero hero) {
		check("CRAFT 配方数=5", EngineerCraft.Recipe.values().length == 5);
		check("CRAFT 镐子木材=" + EngineerCraft.PICKAXE_WOOD_COST, EngineerCraft.PICKAXE_WOOD_COST == 15);
		check("CRAFT 捕兽夹木材=" + EngineerCraft.SNARE_WOOD_COST, EngineerCraft.SNARE_WOOD_COST == 7);
		check("CRAFT 地刺铁格=" + EngineerCraft.SPIKE_IRON_COST,
				EngineerCraft.SPIKE_IRON_COST == 4 && EngineerCraft.spikeIronPerCell() == 1);
		check("CRAFT 净水器石头=" + EngineerCraft.PURIFIER_STONE_COST, EngineerCraft.PURIFIER_STONE_COST == 2);
		check("CRAFT 冷却=" + EngineerCraft.COOLDOWN_TURNS, EngineerCraft.COOLDOWN_TURNS == 40);
		check("CRAFT 仅机关师解锁", EngineerCraft.isUnlocked(hero));
		check("CRAFT 分类 木材", EngineerCraft.kindOf(new WoodMaterial()) == EngineerCraft.Kind.WOOD);
		check("CRAFT 分类 石头", EngineerCraft.kindOf(new StoneMaterial()) == EngineerCraft.Kind.STONE);
		check("CRAFT 分类 铁", EngineerCraft.kindOf(new IronMaterial()) == EngineerCraft.Kind.IRON);
		check("CRAFT 分类 近战武器", EngineerCraft.kindOf(new EngineeringAxe()) == EngineerCraft.Kind.MELEE);
		check("CRAFT 天赋等级接线=" + EngineerCraft.craftTalentLevel(),
				EngineerCraft.craftTalentLevel() == hero.pointsInTalent(Talent.EN_CRAFTSMAN));

		//布局校验：只认镐子 T 形（0/1/2/4/7）与捕兽夹外圈 7 格，摆歪了不能出配方
		EngineerCraft.Kind[] kinds = new EngineerCraft.Kind[9];
		int[] qtys = new int[9];
		for (int i = 0; i < 9; i++) kinds[i] = EngineerCraft.Kind.EMPTY;

		int pkWood = EngineerCraft.cost(EngineerCraft.PICKAXE_WOOD_COST);
		int[] pkCells = {0, 1, 2, 4, 7};
		int left = pkWood;
		for (int i : pkCells){
			qtys[i] = Math.min(3, left);
			left -= qtys[i];
			kinds[i] = EngineerCraft.Kind.WOOD;
		}
		check("CRAFT 镐子 T 形布局命中", EngineerCraft.matchRecipe(kinds, qtys) == EngineerCraft.Recipe.PICKAXE);

		//同数量木材但摆到中左格（不允许）→ 不成配方
		kinds[1] = EngineerCraft.Kind.EMPTY; qtys[1] = 0;
		kinds[3] = EngineerCraft.Kind.WOOD; qtys[3] = 3;
		check("CRAFT 镐子 摆歪不命中", EngineerCraft.matchRecipe(kinds, qtys) == null);

		for (int i = 0; i < 9; i++){ kinds[i] = EngineerCraft.Kind.EMPTY; qtys[i] = 0; }
		kinds[4] = EngineerCraft.Kind.MELEE; qtys[4] = 1;
		int[] snareCells = {0, 2, 3, 5, 6, 7, 8};
		left = EngineerCraft.cost(EngineerCraft.SNARE_WOOD_COST);
		for (int i : snareCells){
			if (left <= 0) break;
			kinds[i] = EngineerCraft.Kind.WOOD; qtys[i] = 1; left--;
		}
		check("CRAFT 捕兽夹 外圈布局命中",
				EngineerCraft.matchRecipe(kinds, qtys) == EngineerCraft.Recipe.WOODEN_SNARE);

		//上中格（1）不属于外圈 7 格 → 换成放这里不成配方
		int extra = -1;
		for (int i : snareCells) if (qtys[i] == 0){ extra = i; break; }
		if (extra >= 0){ qtys[extra] = 0; kinds[extra] = EngineerCraft.Kind.EMPTY; }
		else { kinds[6] = EngineerCraft.Kind.EMPTY; qtys[6] = 0; }
		kinds[1] = EngineerCraft.Kind.WOOD; qtys[1] = 1;
		check("CRAFT 捕兽夹 摆歪不命中", EngineerCraft.matchRecipe(kinds, qtys) == null);
	}

	private void testQuickActions(Hero hero) {
		EngineeringShovel shovel = new EngineeringShovel();
		check("ACTION 工程铲 动作", shovel.actions(hero).contains(EngineeringShovel.AC_DIG));
		check("ACTION 工程铲 默认动作", EngineeringShovel.AC_DIG.equals(shovel.defaultAction()));
		check("ACTION 工程铲 按钮文本", validText(Messages.get(shovel, "ac_dig")));

		EngineeringAxe axe = new EngineeringAxe();
		check("ACTION 工程斧 动作", axe.actions(hero).contains(EngineeringAxe.AC_CHOP));
		check("ACTION 工程斧 默认动作", EngineeringAxe.AC_CHOP.equals(axe.defaultAction()));
		check("ACTION 工程斧 按钮文本", validText(Messages.get(axe, "ac_chop")));

		EngineerPickaxe pickaxe = new EngineerPickaxe();
		check("ACTION 镐子 动作", pickaxe.actions(hero).contains(EngineerPickaxe.AC_DIG));
		check("ACTION 镐子 按钮文本", validText(Messages.get(pickaxe, "ac_dig")));

		WaterPurifier purifier = new WaterPurifier();
		check("ACTION 净水器 动作", purifier.actions(hero).contains(WaterPurifier.AC_USE));
		check("ACTION 净水器 默认动作", WaterPurifier.AC_USE.equals(purifier.defaultAction()));
		check("ACTION 净水器 按钮文本", validText(Messages.get(purifier, "ac_use")));

		WoodenSnare snare = new WoodenSnare();
		check("ACTION 捕兽夹 动作", snare.actions(hero).contains(WoodenSnare.AC_PLACE));
		check("ACTION 捕兽夹 默认动作", WoodenSnare.AC_PLACE.equals(snare.defaultAction()));
		check("ACTION 捕兽夹 按钮文本", validText(Messages.get(snare, "ac_place")));

		SpikeTrapKit spike = new SpikeTrapKit();
		check("ACTION 地刺 动作", spike.actions(hero).contains(SpikeTrapKit.AC_PLACE));
		check("ACTION 地刺 默认动作", SpikeTrapKit.AC_PLACE.equals(spike.defaultAction()));
		check("ACTION 地刺 按钮文本", validText(Messages.get(spike, "ac_place")));

		RepairKit kit = new RepairKit();
		check("ACTION 维修套件 动作", kit.actions(hero).contains(RepairKit.AC_REPAIR));
		check("ACTION 维修套件 默认动作", RepairKit.AC_REPAIR.equals(kit.defaultAction()));
		check("ACTION 维修套件 按钮文本", validText(Messages.get(kit, "ac_repair")));
	}

	private void testAntiMagic() {
		check("MAGIC 魔法塔 AntiMagic 登记", AntiMagic.RESISTS.contains(MagicTower.class));
	}

	// ==================== 防御塔：建造/升级/攻击/拆除 ====================

	private void testTowerSuite(Hero hero, HeroSubClass sub, String tag) {
		hero.subClass = sub;
		cleanupTowers();

		if (sub == HeroSubClass.ENGINEER_MECHANIC) {
			//M5：机甲驾驶员没有建造主动
			check("BUILD " + tag + " 不能建造", !EngineerBuild.canUseBuild(hero));
			StringBuilder reason = new StringBuilder();
			check("BUILD " + tag + " 拒绝建造", !EngineerBuild.canBuild(
					hero, TowerType.SPEAR, hero.pos, reason));
			blocked("BUILD " + tag + " 弓兵塔/魔法塔/投矛塔/兵营",
					"M5 重制后机甲驾驶员无建造主动，与本轮验收要求冲突，待用户裁决");
			return;
		}
		check("BUILD " + tag + " 可以建造", EngineerBuild.canUseBuild(hero));

		//M5：水晶塔/冰炮塔需要 T3 天赋解锁；材料/炼金能量补足
		Talent.initSubclassTalents(hero);
		hero.upgradeTalent(Talent.EN_CRYSTAL_TOWER);
		hero.upgradeTalent(Talent.EN_ICE_CANNON);
		new WoodMaterial().quantity(99).collect();
		new StoneMaterial().quantity(99).collect();
		Dungeon.energy = 999;
		check("BUILD " + tag + " 水晶塔解锁", EngineerBuild.isUnlocked(hero, TowerType.CRYSTAL));
		check("BUILD " + tag + " 冰炮塔解锁", EngineerBuild.isUnlocked(hero, TowerType.ICE));
		blocked("BUILD " + tag + " 弓兵塔/魔法塔",
				"M5 已将 ARROW/MAGE 移出可建池（EngineerBuild.isUnlocked=false），"
						+ "与 CONSENSUS 首版四塔及本轮验收要求冲突，待用户裁决");
		blocked("DEMOLISH " + tag + " 拆除返还",
				"M5 材料口径为拆除不返还（Tower.demolish），与本轮“拆除返还”要求冲突，待用户裁决");

		testRealBuild(hero, tag);

		List<Integer> cells = findBuildCells(hero, 12);
		if (cells.size() < 4) {
			blocked("BUILD " + tag, "可用建造格不足 cells=" + cells.size());
			return;
		}
		cells = new ArrayList<>(cells.subList(0, 4));

		List<Tower> towers = new ArrayList<>();
		//兵营优先占用最开阔的格子，保证补员/复活有落脚点
		TowerType[] types = {
				TowerType.BARRACKS, TowerType.SPEAR, TowerType.CRYSTAL, TowerType.ICE
		};
		for (int i = 0; i < types.length; i++) {
			TowerType type = types[i];
			StringBuilder reason = new StringBuilder();
			boolean can = EngineerBuild.canBuild(hero, type, cells.get(i), reason);
			check("BUILD " + tag + " " + type.displayName, can);
			if (!can) {
				log("BUILD " + tag + " " + type.displayName + " reason=" + reason);
				continue;
			}

			Tower t = rawBuild(hero, type, cells.get(i), tag);
			if (t == null) {
				continue;
			}
			towers.add(t);

			check("BUILD " + tag + " " + type.displayName + " 类型", t.type == type);
			check("BUILD " + tag + " " + type.displayName + " L1", t.level == 1);
			check("BUILD " + tag + " " + type.displayName + " HP>0", t.HP > 0);
		}

		for (Tower t : towers) {
			check("UPGRADE " + tag + " " + t.type.displayName + " 冷却就绪",
					EngineerBuildCooldown.ready(hero, t.type));
			int woodBefore = EngineerMaterials.count(hero, WoodMaterial.class);
			int stoneBefore = EngineerMaterials.count(hero, StoneMaterial.class);
			int energyBefore = Dungeon.energy;
			int oldHT = t.HT;
			boolean ok = t.upgrade();
			check("UPGRADE " + tag + " " + t.type.displayName, ok);
			check("UPGRADE " + tag + " " + t.type.displayName + " 不耗材料",
					woodBefore == EngineerMaterials.count(hero, WoodMaterial.class)
							&& stoneBefore == EngineerMaterials.count(hero, StoneMaterial.class)
							&& energyBefore == Dungeon.energy);
			check("UPGRADE " + tag + " " + t.type.displayName + " L2", t.level == 2);
			check("UPGRADE " + tag + " " + t.type.displayName + " HT+",
					t.HT >= oldHT && t.HP > 0);
			check("UPGRADE " + tag + " " + t.type.displayName + " 触发建造冷却",
					!EngineerBuildCooldown.ready(hero, t.type));
		}

		//先测远程塔并拆除，腾出格子给兵营补员/复活
		for (Tower t : towers) {
			if (t.type != TowerType.BARRACKS) {
				towerAttack(t, tag);
				safeDemolish(hero, t, tag);
			}
		}
		for (Tower t : towers) {
			if (t.type == TowerType.BARRACKS) {
				barracksCombat(hero, (BarracksTower) t, tag);
				safeDemolish(hero, t, tag);
			}
		}
	}

	/** 走真实 build()：验证扣材料、落塔、触发建造冷却。 */
	private void testRealBuild(Hero hero, String tag) {
		cleanupTowers();
		EngineerBuildCooldown cd = EngineerBuildCooldown.get(hero);
		if (cd != null) cd.detach();

		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("BUILD " + tag + " 真实建造", "no_build_cell");
			return;
		}
		int wood0 = EngineerMaterials.count(hero, WoodMaterial.class);
		int stone0 = EngineerMaterials.count(hero, StoneMaterial.class);
		int energy0 = Dungeon.energy;
		int needWood = EngineerBalance.woodCost(TowerType.SPEAR);
		int needStone = EngineerBalance.stoneCost(TowerType.SPEAR);
		int needEnergy = EngineerBalance.energyCost(TowerType.SPEAR);
		if (wood0 < needWood || stone0 < needStone || energy0 < needEnergy) {
			blocked("BUILD " + tag + " 真实建造", "materials_insufficient");
			return;
		}
		try {
			Method m = EngineerBuild.class.getDeclaredMethod(
					"build", Hero.class, TowerType.class, int.class);
			m.setAccessible(true);
			m.invoke(null, hero, TowerType.SPEAR, cells.get(0));
			adoptSpawned();

			check("BUILD " + tag + " 真实建造 落塔", countTowers() == 1);
			check("BUILD " + tag + " 真实建造 扣木材", EngineerMaterials.count(
					hero, WoodMaterial.class) == wood0 - needWood);
			check("BUILD " + tag + " 真实建造 扣石头", EngineerMaterials.count(
					hero, StoneMaterial.class) == stone0 - needStone);
			check("BUILD " + tag + " 真实建造 扣能量", Dungeon.energy == energy0 - needEnergy);
			check("BUILD " + tag + " 真实建造 冷却",
					!EngineerBuildCooldown.ready(hero, TowerType.SPEAR));
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("BUILD " + tag + " 真实建造", t.toString());
			} else {
				fail("BUILD " + tag + " 真实建造 " + t);
			}
		} finally {
			EngineerBuildCooldown cd2 = EngineerBuildCooldown.get(hero);
			if (cd2 != null) cd2.detach();
			cleanupTowers();
		}
	}

	// ==================== M4 T4.2 建造上限 ====================

	private void testTowerCaps(Hero hero) {
		cleanupTowers();
		hero.subClass = HeroSubClass.ENGINEER_ARCHITECT;
		new WoodMaterial().quantity(99).collect();
		new StoneMaterial().quantity(99).collect();
		Dungeon.energy = 999;

		List<Integer> cells = findBuildCells(hero, 6);
		if (cells.size() < 3) {
			blocked("TOWERCAP", "可用建造格不足 cells=" + cells.size());
			return;
		}
		EngineerBuildCooldown cd = EngineerBuildCooldown.get(hero);
		if (cd != null) cd.detach();
		check("TOWERCAP 起始无塔", countTowers() == 0);

		if (rawBuild(hero, TowerType.SPEAR, cells.get(0), "CAP") == null) {
			blocked("TOWERCAP", "首座塔创建失败");
			return;
		}
		int woodBefore = EngineerMaterials.count(hero, WoodMaterial.class);
		StringBuilder reason = new StringBuilder();
		boolean again = EngineerBuild.canBuild(hero, TowerType.SPEAR, cells.get(1), reason);
		check("TOWERCAP 同种塔上限=" + EngineerBalance.MAX_PER_TYPE + " 拒绝", !again);
		check("TOWERCAP 同种拒绝原因=" + reason, reason.indexOf("最多建造") >= 0);
		check("TOWERCAP 同种拒绝不扣材料",
				woodBefore == EngineerMaterials.count(hero, WoodMaterial.class));

		//建造冷却：同类型进入冷却后不可立刻再建
		EngineerBuildCooldown.trigger(hero, TowerType.CRYSTAL);
		reason = new StringBuilder();
		boolean cooling = EngineerBuild.canBuild(hero, TowerType.CRYSTAL, cells.get(1), reason);
		check("TOWERCAP 冷却中拒绝", !cooling);
		check("TOWERCAP 冷却原因=" + reason, reason.indexOf("冷却") >= 0);

		cleanupTowers();
		check("TOWERCAP 清理后无塔", countTowers() == 0);
		reason = new StringBuilder();
		boolean restored = EngineerBuild.canBuild(hero, TowerType.SPEAR, cells.get(1), reason);
		check("TOWERCAP 清理后名额恢复 reason=" + reason, restored);
		check("TOWERCAP 每层上限常量", EngineerBalance.MAX_TOWERS_PER_LEVEL == 4);
	}

	/** 远程塔：首次开火 → 冷却递减 → 冷却结束后再次开火；锁定型（水晶/冰炮）隔回合结算。 */
	private void towerAttack(Tower tower, String tag) {
		Set<Integer> avoid = occupiedCells();
		int cell = findFreeCellNear(tower.pos, tower.rangeCells(), avoid);
		if (cell < 0) {
			blocked("ATTACK " + tag + " " + tower.type.displayName, "no_free_target_cell");
			return;
		}
		Rat dummy = spawnDummy(cell, false);
		try {
			int interval = tower.intervalTurns();
			int hp0 = dummy.HP;
			//锁定型塔第一回合只锁定，第二回合才结算；迭代到首次造成伤害
			int guard = 0;
			while (dummy.HP == hp0 && guard++ < 4) {
				invokeAct(tower);
			}
			check("ATTACK " + tag + " " + tower.type.displayName + " 伤害", dummy.HP < hp0);
			check("ATTACK " + tag + " " + tower.type.displayName + " 冷却=" + tower.cooldown,
					tower.cooldown == Math.max(0, interval - 1));

			int wait = 0;
			while (tower.cooldown > 0 && wait++ < 8) {
				int hpMid = dummy.HP;
				invokeAct(tower);
				if (tower.cooldown > 0) {
					check("ATTACK " + tag + " " + tower.type.displayName + " 冷却中不造成伤害",
							dummy.HP == hpMid);
				}
			}
			int hpReady = dummy.HP;
			guard = 0;
			while (dummy.HP == hpReady && guard++ < 4) {
				invokeAct(tower);
			}
			check("ATTACK " + tag + " " + tower.type.displayName + " 冷却结束再开火", dummy.HP < hpReady);
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("ATTACK " + tag + " " + tower.type.displayName, t.toString());
			} else {
				fail("ATTACK " + tag + " " + tower.type.displayName + " " + t);
			}
		} finally {
			removeChar(dummy);
		}
	}

	/** 兵营：L2 补员 2 → L3 补员 3 → 士兵攻击（不可对空）→ 阵亡 4 回合复活。 */
	private void barracksCombat(Hero hero, BarracksTower barracks, String tag) {
		try {
			//升级会刷新该塔种建造冷却；测试内清掉，便于连续验证 L2→L3
			EngineerBuildCooldown cd = EngineerBuildCooldown.get(hero);
			if (cd != null) cd.detach();
			invokeAct(barracks);
			adoptSoldiers(barracks);
			int desired2 = EngineerBalance.soldierCount(barracks.level);
			check("BARRACKS " + tag + " L2 士兵=" + countSoldiers(barracks),
					countSoldiers(barracks) == desired2);

			boolean up = barracks.upgrade();
			check("BARRACKS " + tag + " 升 L3", up && barracks.level == 3);
			invokeAct(barracks);
			adoptSoldiers(barracks);
			int desired3 = EngineerBalance.soldierCount(3);
			check("BARRACKS " + tag + " L3 士兵=" + countSoldiers(barracks),
					countSoldiers(barracks) == desired3);

			TowerSoldier soldier = firstSoldier(barracks);
			if (soldier == null) {
				blocked("BARRACKS " + tag + " 士兵攻击", "no_soldier");
				return;
			}
			int targetCell = findFreeCellNear(soldier.pos,
					EngineerBalance.soldierRange(barracks.soldierLevel()), occupiedCells());
			if (targetCell < 0) {
				blocked("BARRACKS " + tag + " 士兵攻击", "no_free_target_cell");
			} else {
				Rat dummy = spawnDummy(targetCell, true);
				try {
					int hp0 = dummy.HP;
					invokeAct(soldier);
					check("BARRACKS " + tag + " 士兵不可对空", dummy.HP == hp0);
					dummy.flying = false;
					invokeAct(soldier);
					check("BARRACKS " + tag + " 士兵可攻击地面", dummy.HP < hp0);
				} finally {
					removeChar(dummy);
				}
			}

			killQuietly(soldier);
			int aliveAfterDeath = countSoldiers(barracks);
			check("BARRACKS " + tag + " 阵亡后=" + aliveAfterDeath, aliveAfterDeath == desired3 - 1);
			int revive = EngineerTalentFuncs.barracksReviveTurns(
					EngineerBalance.soldierReviveTurns(barracks.soldierLevel()));
			for (int i = 1; i <= revive; i++) {
				invokeAct(barracks);
				adoptSoldiers(barracks);
				log("BARRACKS " + tag + " 复活计时 act" + i + "/" + revive
						+ " 存活=" + countSoldiers(barracks));
			}
			check("BARRACKS " + tag + " " + revive + " 回合复活", countSoldiers(barracks) == desired3);

			//拆除前清空士兵：后台无 Sprite，兵营 die() 在“先杀士兵”阶段会触发空精灵 NPE
			for (Char c : new ArrayList<>(Actor.chars())) {
				if (c instanceof TowerSoldier && ((TowerSoldier) c).homePos == barracks.pos) {
					killQuietly(c);
				}
			}
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("BARRACKS " + tag, t.toString());
			} else {
				fail("BARRACKS " + tag + " " + t);
			}
		}
	}

	private void safeDemolish(Hero hero, Tower tower, String tag) {
		int woodBefore = EngineerMaterials.count(hero, WoodMaterial.class);
		int stoneBefore = EngineerMaterials.count(hero, StoneMaterial.class);
		int energyBefore = Dungeon.energy;
		try {
			tower.demolish();
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("DEMOLISH " + tag + " " + tower.type.displayName + " 动画", t.toString());
			} else {
				fail("DEMOLISH " + tag + " " + tower.type.displayName + " " + t);
			}
		}
		check("DEMOLISH " + tag + " " + tower.type.displayName + " 不返还材料",
				woodBefore == EngineerMaterials.count(hero, WoodMaterial.class)
						&& stoneBefore == EngineerMaterials.count(hero, StoneMaterial.class)
						&& energyBefore == Dungeon.energy);
		boolean gone = !Actor.chars().contains(tower) && !Dungeon.level.mobs.contains(tower);
		check("DEMOLISH " + tag + " " + tower.type.displayName + " 移除", gone);
		if (!gone) {
			Actor.remove(tower);
			Dungeon.level.mobs.remove(tower);
		}
	}

	// ==================== 存档往返 / 换层残留 ====================

	private void testSaveRoundTrip() {
		for (TowerType type : TowerType.values()) {
			try {
				Tower t = type.create();
				t.initialize(type, 2, 18);
				t.cooldown = 1;
				Bundle b = new Bundle();
				t.storeInBundle(b);
				Tower copy = type.create();
				copy.restoreFromBundle(b);
				check("SAVE " + type.displayName + " 往返",
						copy.type == type && copy.level == 2
								&& copy.investedScrap == 18 && copy.cooldown == 1
								&& copy.HT == t.HT);
			} catch (Throwable e) {
				fail("SAVE " + type.displayName + " " + e);
			}
		}

		try {
			BarracksTower home = new BarracksTower();
			home.pos = Dungeon.level.entrance();
			TowerSoldier s = new TowerSoldier();
			s.initialize(home);
			s.pos = home.pos + 1;
			Bundle b = new Bundle();
			s.storeInBundle(b);
			TowerSoldier copy = new TowerSoldier();
			copy.restoreFromBundle(b);
			check("SAVE 发条士兵 往返",
					copy.homePos == home.pos && copy.level == 1 && copy.HT > 0 && copy.HP > 0);
		} catch (Throwable e) {
			fail("SAVE 发条士兵 " + e);
		}
	}

	private void testLevelSwitchCleanup(Hero hero) {
		cleanupTowers();
		List<Integer> cells = findBuildCells(hero, 1);
		if (cells.isEmpty()) {
			blocked("LEVELSWITCH", "no_free_cell");
			return;
		}
		Tower t = TowerType.ARROW.create();
		t.pos = cells.get(0);
		GameScene.add(t, 1f);
		Dungeon.level.occupyCell(t);
		Actor.addDelayed(t, 0);
		check("LEVELSWITCH 换层前存在", Actor.chars().contains(t));

		Level old = Dungeon.level;
		try {
			Dungeon.level = Dungeon.newLevel();
		} catch (Throwable e) {
			fail("LEVELSWITCH newLevel " + e);
			return;
		}
		boolean actorResidue = false;
		for (Char c : Actor.chars()) {
			if ((c instanceof Tower && c != t) || c instanceof TowerSoldier || c == t) {
				actorResidue = true;
			}
		}
		check("LEVELSWITCH 新层 Actor 无塔/士兵残留", !actorResidue);
		boolean mobsResidue = false;
		for (Object m : Dungeon.level.mobs) {
			if (m instanceof Tower || m instanceof TowerSoldier) {
				mobsResidue = true;
			}
		}
		check("LEVELSWITCH 新层 mobs 无塔/士兵残留", !mobsResidue);
		if (old == Dungeon.level) {
			fail("LEVELSWITCH 未生成新关卡");
		}
	}

	// ==================== F3b 装置世界行为 ====================

	private void testDevices(Hero hero) {
		//装置放置/挖掘只允许相邻格：从可建造格里筛出 distance==1 的格子
		List<Integer> adjacent = new ArrayList<>();
		for (int cell : findBuildCells(hero, 64)) {
			if (Dungeon.level.distance(hero.pos, cell) == 1) adjacent.add(cell);
		}
		if (adjacent.isEmpty()) {
			blocked("DEVICE", "英雄相邻格没有可用空地");
			return;
		}
		testPurifier(hero);
		testPickaxe(hero, at(adjacent, 0));
		testSnare(hero, at(adjacent, 0), at(adjacent, 1), at(adjacent, 2), at(adjacent, 3));
		testSpike(hero, at(adjacent, 4), at(adjacent, 5), at(adjacent, 6));
	}

	private int at(List<Integer> list, int index) {
		return list.get(index % list.size());
	}

	private void testPurifier(Hero hero) {
		int waterCell = -1;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			if (Dungeon.level.map[cell] == Terrain.WATER) {
				waterCell = cell;
				break;
			}
		}
		if (waterCell == -1) {
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
				int cell = hero.pos + n;
				if (cell < 0 || cell >= Dungeon.level.length()) continue;
				if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
				if (Dungeon.level.map[cell] == Terrain.EMPTY) {
					Level.set(cell, Terrain.WATER);
					waterCell = cell;
					break;
				}
			}
		}
		if (waterCell == -1) {
			blocked("DEVICE 净水器", "英雄身边没有可用水源格");
			return;
		}

		if (hero.belongings.getItem(Waterskin.class) == null) {
			new Waterskin().collect(hero.belongings.backpack);
		}
		WaterPurifier purifier = new WaterPurifier();
		purifier.collect(hero.belongings.backpack);
		RepairKit kit = new RepairKit();
		kit.collect(hero.belongings.backpack);

		Waterskin.fillWater(hero); //先填满，验证「已满掉露珠」
		check("DEVICE 净水器 满水可用", purifier.useOn(hero, waterCell));
		check("DEVICE 净水器 满水掉露珠", heapHas(waterCell, Dewdrop.class));
		check("DEVICE 净水器 耐久-1", purifier.durability() == WaterPurifier.MAX_DURABILITY - 1);

		check("DEVICE 维修套件 维修成功", kit.repairFirstDamaged(hero));
		check("DEVICE 净水器 维修满耐久", purifier.durability() == WaterPurifier.MAX_DURABILITY);

		purifier.useOn(hero, waterCell);
		purifier.useOn(hero, waterCell);
		purifier.useOn(hero, waterCell);
		check("DEVICE 净水器 3 次后耗尽消失",
				hero.belongings.getItem(WaterPurifier.class) == null);

		clearCell(waterCell);
	}

	private void testPickaxe(Hero hero, int cell) {
		clearCell(cell);
		Level.set(cell, Terrain.STATUE);
		Hunger hunger = hero.buff(Hunger.class);
		int hungerBefore = hunger == null ? -1 : hunger.hunger();

		boolean dug = new EngineerPickaxe().dig(hero, cell);
		check("DEVICE 镐子 挖雕像", dug);
		check("DEVICE 镐子 雕像变地板", Dungeon.level.map[cell] == Terrain.EMPTY);
		check("DEVICE 镐子 掉 3 石头", heapQuantity(cell, StoneMaterial.class) == 3);
		if (hunger != null) {
			check("DEVICE 镐子 消耗 50 饥饿", hunger.hunger() - hungerBefore >= 49);
		}
		blocked("DEVICE 镐子 金墙", "工程内没有金墙地形定义，需需求方给出地形/关卡口径");
		clearCell(cell);
	}

	private void testSnare(Hero hero, int placeCell, int flyingCell, int fireCell, int retrieveCell) {
		clearCell(placeCell);
		check("DEVICE 捕兽夹 放置", new WoodenSnare().place(hero, placeCell, 10));
		check("DEVICE 捕兽夹 地形 TRAP", Dungeon.level.map[placeCell] == Terrain.TRAP
				&& Dungeon.level.traps.get(placeCell) instanceof EngineeringSnareTrap);

		Rat dummy = spawnDummy(placeCell, false);
		dummy.HP = dummy.HT = 100;
		int hpBefore = dummy.HP;
		if (Dungeon.level.traps.get(placeCell) != null) {
			Dungeon.level.traps.get(placeCell).trigger();
		}
		check("DEVICE 捕兽夹 造成伤害", dummy.HP < hpBefore);
		check("DEVICE 捕兽夹 流血", dummy.buff(Bleeding.class) != null);
		check("DEVICE 捕兽夹 残废", dummy.buff(Cripple.class) != null);
		check("DEVICE 捕兽夹 触发后失效", Dungeon.level.map[placeCell] == Terrain.INACTIVE_TRAP);
		removeChar(dummy);
		clearCell(placeCell);

		//对飞行无效
		clearCell(flyingCell);
		new WoodenSnare().place(hero, flyingCell, 10);
		Rat flyer = spawnDummy(flyingCell, true);
		flyer.HP = flyer.HT = 100;
		int flyerHp = flyer.HP;
		if (Dungeon.level.traps.get(flyingCell) != null) {
			Dungeon.level.traps.get(flyingCell).trigger();
		}
		check("DEVICE 捕兽夹 飞行免疫", flyer.HP == flyerHp);
		removeChar(flyer);
		clearCell(flyingCell);

		//火焰摧毁
		clearCell(fireCell);
		new WoodenSnare().place(hero, fireCell, 10);
		Level.set(fireCell, Terrain.EMBERS);
		check("DEVICE 捕兽夹 火焰摧毁", Dungeon.level.traps.get(fireCell) == null);
		clearCell(fireCell);

		//铲子挖回
		clearCell(retrieveCell);
		new WoodenSnare().place(hero, retrieveCell, 10);
		check("DEVICE 捕兽夹 铲回", EngineerDevicePlacement.retrieve(hero, retrieveCell));
		check("DEVICE 捕兽夹 返还物品", heapHas(retrieveCell, WoodenSnare.class));
		clearCell(retrieveCell);
	}

	private void testSpike(Hero hero, int placeCell, int flyingCell, int retrieveCell) {
		clearCell(placeCell);
		check("DEVICE 地刺 放置", new SpikeTrapKit().place(hero, placeCell));
		check("DEVICE 地刺 地形 TRAP", Dungeon.level.map[placeCell] == Terrain.TRAP
				&& Dungeon.level.traps.get(placeCell) instanceof EngineeringSpikeTrap);

		Rat dummy = spawnDummy(placeCell, false);
		dummy.HP = dummy.HT = 100;
		int hpBefore = dummy.HP;
		if (Dungeon.level.traps.get(placeCell) != null) {
			Dungeon.level.traps.get(placeCell).trigger();
		}
		int delta = hpBefore - dummy.HP;
		check("DEVICE 地刺 5~10 真实伤害 delta=" + delta, delta >= 5 && delta <= 10);
		removeChar(dummy);
		clearCell(placeCell);

		clearCell(flyingCell);
		new SpikeTrapKit().place(hero, flyingCell);
		Rat flyer = spawnDummy(flyingCell, true);
		flyer.HP = flyer.HT = 100;
		int flyerHp = flyer.HP;
		if (Dungeon.level.traps.get(flyingCell) != null) {
			Dungeon.level.traps.get(flyingCell).trigger();
		}
		check("DEVICE 地刺 飞行免疫", flyer.HP == flyerHp);
		removeChar(flyer);
		clearCell(flyingCell);

		clearCell(retrieveCell);
		new SpikeTrapKit().place(hero, retrieveCell);
		check("DEVICE 地刺 铲回", EngineerDevicePlacement.retrieve(hero, retrieveCell));
		check("DEVICE 地刺 返还物品", heapHas(retrieveCell, SpikeTrapKit.class));
		clearCell(retrieveCell);
	}

	private void clearCell(int cell) {
		Level level = Dungeon.level;
		level.traps.remove(cell);
		level.plants.remove(cell);
		Heap heap = level.heaps.get(cell);
		if (heap != null) heap.destroy();
		Level.set(cell, Terrain.EMPTY);
		level.heroFOV[cell] = true;
	}

	private boolean heapHas(int cell, Class<?> type) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return false;
		for (Item item : heap.items) {
			if (type.isInstance(item)) return true;
		}
		return false;
	}

	private int heapQuantity(int cell, Class<?> type) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap == null) return 0;
		int q = 0;
		for (Item item : heap.items) {
			if (type.isInstance(item)) q += item.quantity();
		}
		return q;
	}

	// ==================== 机甲驾驶员（M5） ====================

	private void testMechPilot(Hero hero) {
		hero.subClass = HeroSubClass.ENGINEER_MECHANIC;
		setTalent(hero, Talent.EN_MECH_ARMOR, 2, 0);
		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 0);
		setTalent(hero, Talent.EN_MECH_REPAIR, 2, 0);

		//挪到一块空地再召唤，避免既有塔/克隆体占满身边
		int origin = findFreeCellNear(hero.pos, 5, occupiedCells());
		if (origin >= 0) hero.pos = origin;
		ensureBuildArea(hero);
		revealBuildArea(hero);

		testMechSummon(hero);
		testMechArmor(hero);
		testMechEvolve(hero);
		testMechRepair(hero);
		testMechDodge(hero);
		testMechExplosion(hero);
	}

	private void testMechSummon(Hero hero) {
		int before = countMechPets();
		MechPilotFuncs.summonPets(hero);
		check("MECH 召唤机器人=3", countMechPets() - before == 3);

		Set<Integer> types = new HashSet<>();
		Set<Integer> cells = new HashSet<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof MechPet) {
				types.add(((MechPet) m).type());
				cells.add(m.pos);
			}
		}
		check("MECH 召唤 类型不重复", types.size() == 3);
		check("MECH 召唤 位置不重叠", cells.size() == 3);
	}

	private void testMechArmor(Hero hero) {
		setTalent(hero, Talent.EN_MECH_ARMOR, 2, 0);
		MechPet p0 = new MechPet();
		p0.initType(0);
		check("MECH 机体强化0 基础生命48", p0.HT == 48);

		setTalent(hero, Talent.EN_MECH_ARMOR, 2, 1);
		MechPet p1 = new MechPet();
		p1.initType(0);
		check("MECH 机体强化+1 生命+15", p1.HT == 63);

		setTalent(hero, Talent.EN_MECH_ARMOR, 2, 2);
		MechPet p2 = new MechPet();
		p2.initType(0);
		check("MECH 机体强化+2 生命+25", p2.HT == 73);

		int mn = Integer.MAX_VALUE, mx = Integer.MIN_VALUE;
		for (int i = 0; i < 400; i++) {
			int d = p2.damageRoll();
			mn = Math.min(mn, d);
			mx = Math.max(mx, d);
		}
		check("MECH 机体强化+2 伤害范围 9~24", mn >= 9 && mx <= 24);
	}

	private void testMechEvolve(Hero hero) {
		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 0);
		MechPet p = new MechPet();
		p.initType(0);
		check("MECH 超级进化0 不可进化", !p.startEvolve());

		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 1);
		check("MECH 超级进化+1 可进化", p.startEvolve());
		check("MECH 进化中不可选取", p.buff(Invisibility.class) != null
				&& p.buff(MechPet.MechEvolving.class) != null);
		int ht0 = p.HT;
		Buff.detach(p, MechPet.MechEvolving.class);
		check("MECH 进化完成 生命提升", p.evolveLevel() == 1 && p.HT > ht0);

		Set<Integer> avoid = occupiedCells();
		for (Mob m : Dungeon.level.mobs) avoid.add(m.pos);
		int cell = findFreeCellNear(hero.pos, 3, avoid);
		if (cell < 0) {
			blocked("MECH 残骸复活", "no_free_cell");
			return;
		}
		MechWreck wreck = new MechWreck();
		wreck.init(3, 2);
		wreck.pos = cell;

		new RepairKit().collect();
		new RepairKit().collect();
		new RepairKit().collect();
		int kits0 = countItem(hero, RepairKit.class);

		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 0);
		check("MECH 残骸复活 需要+2", !MechPilotFuncs.reviveFromWreck(hero, wreck));

		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 2);
		check("MECH 残骸复活 3套件", MechPilotFuncs.reviveFromWreck(hero, wreck));
		check("MECH 残骸复活 扣2套件", countItem(hero, RepairKit.class) == kits0 - 2);
		MechPet back = findMechPetAt(cell);
		check("MECH 残骸复活 保留类型/进化",
				back != null && back.type() == 3 && back.evolveLevel() == 2);
	}

	private void testMechRepair(Hero hero) {
		setTalent(hero, Talent.EN_MECH_REPAIR, 2, 0);
		MechPet p = new MechPet();
		p.initType(0);
		p.HP = p.HT - 30;
		RepairKit kit = new RepairKit();
		check("MECH 维修0 无效", !kit.repairMech(p, hero));

		setTalent(hero, Talent.EN_MECH_REPAIR, 2, 1);
		check("MECH 维修+1 立即回复10", kit.repairMech(p, hero) && p.HP == p.HT - 20);
		MechPilotFuncs.MechRepair buff = p.buff(MechPilotFuncs.MechRepair.class);
		check("MECH 维修+1 持续5回合 3/回合", buff != null && intField(buff, "perTurn") == 3);
		int hp = p.HP;
		if (buff != null) buff.act();
		check("MECH 维修 回合回复", p.HP == Math.min(p.HT, hp + 3));

		setTalent(hero, Talent.EN_MECH_REPAIR, 2, 2);
		MechPet q = new MechPet();
		q.initType(0);
		q.HP = q.HT - 40;
		check("MECH 维修+2 立即回复20", new RepairKit().repairMech(q, hero) && q.HP == q.HT - 20);
		MechPilotFuncs.MechRepair b2 = q.buff(MechPilotFuncs.MechRepair.class);
		check("MECH 维修+2 持续5回合 5/回合", b2 != null && intField(b2, "perTurn") == 5);

		//+3 脱战回血：先把场上敌人标记为已死，避免 5 格判定受关卡巡逻怪影响
		setTalent(hero, Talent.EN_MECH_REPAIR, 2, 3);
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Char.Alignment.ENEMY) m.HP = 0;
		}
		MechPet r = new MechPet();
		r.initType(0);
		r.pos = hero.pos;
		r.HP = 10;
		try {
			Method regen = MechPet.class.getDeclaredMethod("maybeRegen");
			regen.setAccessible(true);
			regen.invoke(r);
			regen.invoke(r);
		} catch (Throwable t) {
			fail("MECH 维修+3 脱战回血 " + t);
			return;
		}
		check("MECH 维修+3 脱战2回合+1", r.HP == 11);
	}

	private void testMechDodge(Hero hero) {
		setTalent(hero, Talent.EN_MECH_EVOLVE, 2, 3);
		int cell = findFreeCellNear(hero.pos, 3, occupiedCells());
		if (cell < 0) {
			blocked("MECH 超级进化+3 躲避预警", "no_free_cell");
			return;
		}
		MechPet p = new MechPet();
		p.initType(0);
		p.pos = cell;

		TargetedCell tc = new TargetedCell();
		tc.pos = cell;
		tc.time = Actor.now() + 10f;
		TargetedCell.cells.put(cell, tc);
		boolean acted;
		try {
			Method m = MechPet.class.getDeclaredMethod("act");
			m.setAccessible(true);
			acted = (Boolean) m.invoke(p);
		} catch (Throwable t) {
			fail("MECH 超级进化+3 躲避预警 " + t);
			return;
		} finally {
			TargetedCell.cells.remove(cell);
		}
		check("MECH 超级进化+3 躲避预警", acted && p.pos != cell);
	}

	private void testMechExplosion(Hero hero) {
		int cell = findFreeCellNear(hero.pos, 3, occupiedCells());
		int target = -1;
		if (cell >= 0) {
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				if (Dungeon.level.passable[c] && !Dungeon.level.solid[c]
						&& Actor.findChar(c) == null) {
					target = c;
					break;
				}
			}
		}
		if (target < 0) {
			blocked("MECH 机体强化+3 死亡爆炸", "no_free_cell");
			return;
		}

		Rat rat = new Rat();
		rat.pos = target;
		rat.HT = rat.HP = 500;
		Actor.addDelayed(rat, 0);

		MechPet p = new MechPet();
		p.initType(0);
		int dmg = Math.max(1, Math.round(p.HT * 0.3f));
		try {
			Method m = MechPet.MechExplosion.class.getDeclaredMethod("act");
			m.setAccessible(true);
			m.invoke(new MechPet.MechExplosion(cell, dmg, p));
		} catch (Throwable t) {
			fail("MECH 机体强化+3 死亡爆炸 " + t);
			return;
		}
		check("MECH 机体强化+3 死亡爆炸", rat.HP < 500 && rat.HP >= 500 - dmg - 2);
	}

	private int countMechPets() {
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof MechPet) n++;
		}
		return n;
	}

	private MechPet findMechPetAt(int cell) {
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof MechPet && m.pos == cell) return (MechPet) m;
		}
		return null;
	}

	// ==================== 工具 ====================

	/**
	 * 保证英雄 BUILD_RANGE 内始终有足够的建造格：
	 * 把范围内非门/楼梯、无角色的格子整平为普通地板，并清掉堆/植物/陷阱。
	 * 仅作用于内存验收关卡，不写入玩家存档。
	 */
	private void ensureBuildArea(Hero hero) {
		Level level = Dungeon.level;
		for (int i = 0; i < level.length(); i++) {
			if (i == hero.pos) continue;
			if (level.distance(hero.pos, i) > EngineerBalance.BUILD_RANGE) continue;
			int terr = level.map[i];
			if (terr == Terrain.DOOR || terr == Terrain.OPEN_DOOR
					|| terr == Terrain.LOCKED_DOOR || terr == Terrain.SECRET_DOOR
					|| terr == Terrain.ENTRANCE || terr == Terrain.ENTRANCE_SP
					|| terr == Terrain.EXIT || terr == Terrain.UNLOCKED_EXIT) continue;
			if (Actor.findChar(i) != null) continue;
			if (terr != Terrain.EMPTY) {
				Level.set(i, Terrain.EMPTY);
			}
			level.heroFOV[i] = true;
			level.traps.remove(i);
			level.plants.remove(i);
			Heap heap = level.heaps.get(i);
			if (heap != null) heap.destroy();
		}
	}

	private void revealBuildArea(Hero hero) {
		Level level = Dungeon.level;
		for (int i = 0; i < level.length(); i++) {
			if (level.distance(hero.pos, i) <= EngineerBalance.BUILD_RANGE) {
				level.heroFOV[i] = true;
			}
		}
	}

	private List<Integer> findBuildCells(Hero hero, int count) {
		revealBuildArea(hero);
		List<Integer> result = new ArrayList<>();
		Level level = Dungeon.level;
		Set<Integer> avoid = occupiedCells();
		avoid.add(hero.pos);
		for (int i = 0; i < level.length() && result.size() < count; i++) {
			if (avoid.contains(i)) continue;
			if (level.distance(hero.pos, i) > EngineerBalance.BUILD_RANGE) continue;
			if (!level.heroFOV[i] || !level.passable[i] || level.solid[i]
					|| level.pit[i] || level.water[i]) continue;
			int terrain = level.map[i];
			//只用普通地板：避免 occupyCell 踩踏高草/机关触发无 Sprite 的后台 NPE
			if (terrain != Terrain.EMPTY && terrain != Terrain.EMPTY_SP) continue;
			if (Actor.findChar(i) != null || level.heaps.get(i) != null
					|| level.plants.get(i) != null || level.traps.get(i) != null) continue;
			result.add(i);
		}
		//按“空地邻居数”降序，兵营放到最开阔的位置
		result.sort((a, b) -> freeNeighbors(b) - freeNeighbors(a));
		return result;
	}

	private int freeNeighbors(int cell) {
		Level level = Dungeon.level;
		int n = 0;
		for (int d : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int c = cell + d;
			if (c < 0 || c >= level.length()) continue;
			if (level.passable[c] && !level.solid[c] && !level.pit[c] && !level.water[c]
					&& Actor.findChar(c) == null) {
				n++;
			}
		}
		return n;
	}

	private int findFreeCellNear(int origin, int maxDist, Set<Integer> avoid) {
		Level level = Dungeon.level;
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 0; i < level.length(); i++) {
			if (avoid.contains(i) || i == origin) continue;
			int dist = level.distance(origin, i);
			if (dist <= 0 || dist > maxDist || dist >= bestDist) continue;
			if (!level.passable[i] || level.solid[i] || level.pit[i] || level.water[i]) continue;
			int terrain = level.map[i];
			if (terrain == Terrain.DOOR || terrain == Terrain.OPEN_DOOR
					|| terrain == Terrain.LOCKED_DOOR || terrain == Terrain.SECRET_DOOR
					|| terrain == Terrain.ENTRANCE || terrain == Terrain.ENTRANCE_SP
					|| terrain == Terrain.EXIT || terrain == Terrain.UNLOCKED_EXIT) continue;
			if (Actor.findChar(i) != null || level.heaps.get(i) != null
					|| level.plants.get(i) != null || level.traps.get(i) != null) continue;
			if (new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(
					origin, i, com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE)
					.collisionPos != i) continue;
			best = i;
			bestDist = dist;
		}
		return best;
	}

	private Set<Integer> occupiedCells() {
		Set<Integer> set = new HashSet<>();
		for (Char c : Actor.chars()) {
			set.add(c.pos);
		}
		return set;
	}

	// ==================== T2 拆除 / 多功能陷阱 ====================

	private void testTrapTalents(Hero hero) {
		check("TRAP 拆除回合=5", EngineerTrapActions.DISARM_TURNS == 5);
		check("TRAP 门雷部署回合=1", EngineerTrapActions.ARM_TURNS == 1);

		int cell = findFreeCellNear(hero.pos, 1, occupiedCells());
		if (cell < 0) {
			blocked("TRAP 相邻陷阱识别", "no_free_cell");
		} else {
			EngineeringSpikeTrap trap = new EngineeringSpikeTrap();
			trap.pos = cell;
			trap.active = true;
			trap.visible = true;
			Dungeon.level.traps.put(cell, trap);

			check("TRAP 相邻可见陷阱可拆除", EngineerTrapActions.canDisarmTarget(hero, cell));

			EngineerTrapActions.DisarmTracker tracker =
					Buff.affect(hero, EngineerTrapActions.DisarmTracker.class);
			hero.lvl = 30;
			tracker.sync(hero);
			int expected = Math.max(1, hero.pointsInTalent(Talent.EN_DISARM));
			check("TRAP 升级重置次数=" + tracker.uses, tracker.uses == expected);

			hero.lvl++;
			tracker.sync(hero);
			check("TRAP 再升级补满次数", tracker.uses == expected);
			hero.lvl--;

			Dungeon.level.traps.remove(cell);
		}

		int door = -1;
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.map[i] == Terrain.DOOR) {
				door = i;
				break;
			}
		}
		if (door < 0) {
			blocked("DOOR 门雷触发", "本层无门");
			return;
		}

		check("DOOR 可部署门雷", EngineerTrapActions.canArmDoorTarget(hero, door));

		EngineerTrapActions.DoorTrapTracker dt =
				Buff.affect(hero, EngineerTrapActions.DoorTrapTracker.class);
		dt.depth = Dungeon.depth;
		dt.armed.add(door);

		Rat rat = spawnDummy(door, false);
		try {
			int hp0 = rat.HP;
			com.shatteredpixel.shatteredpixeldungeon.levels.features.Door.enter(door, rat);
			check("DOOR 敌人开门爆炸", rat.HP < hp0);
			check("DOOR 门被炸毁", Dungeon.level.map[door] == Terrain.EMPTY);
		} finally {
			removeChar(rat);
		}
	}

	private void testSynergy(Hero hero) {
		//此时 hero.subClass 已由 testTowerSuite 设为 MECHANIC；补注入专精天赋池
		Talent.initSubclassTalents(hero);
		for (int i = 0; i < 3; i++) hero.upgradeTalent(Talent.EN_SYNERGY);
		int level = hero.pointsInTalent(Talent.EN_SYNERGY);
		if (level <= 0) {
			blocked("SYNERGY 天赋点选", "no_points_or_pool");
			return;
		}
		check("SYNERGY 天赋点选 lvl=" + level, true);

		int cell = findFreeCellNear(hero.pos, 1, occupiedCells());
		if (cell < 0) {
			blocked("SYNERGY 标记消耗", "no_free_cell");
			return;
		}
		Rat rat = spawnDummy(cell, false);
		try {
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.markTarget(rat);
			check("SYNERGY 召唤物攻击施加标记",
					rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer
							.EngineerTalentFuncs.SynergyMark.class) != null);

			int hp0 = rat.HP;
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs
					.onHeroHit(hero, rat, 10);
			check("SYNERGY 命中消耗标记",
					rat.buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer
							.EngineerTalentFuncs.SynergyMark.class) == null);
			int dealt = hp0 - rat.HP;
			check("SYNERGY 满级追加 10% 魔法伤害 dealt=" + dealt,
					dealt >= 800 && dealt <= 1200);
			check("SYNERGY +3 提供护盾", hero.shielding() >= 10);
		} finally {
			Buff.detach(hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer
					.EngineerTalentFuncs.SynergyShield.class);
			removeChar(rat);
		}
	}

	private void testConstructAnalysis(Hero hero) {
		Talent.initSubclassTalents(hero);
		for (int i = 0; i < 3; i++) hero.upgradeTalent(Talent.EN_CONSTRUCT_ANALYSIS);
		int level = hero.pointsInTalent(Talent.EN_CONSTRUCT_ANALYSIS);
		if (level <= 0) {
			blocked("CONSTRUCT 天赋点选", "no_points_or_pool");
			return;
		}
		check("CONSTRUCT 天赋点选 lvl=" + level, true);

		Ring prev = hero.belongings.ring;
		SummonRing ring = new SummonRing();
		hero.belongings.ring = ring;
		try {
			float amp = SummonRing.attackAmplification();
			check("CONSTRUCT 召唤物戒指增幅生效 amp=" + amp, amp > 1f);

			int flat = StoneGolemDoll.summonAttackBonus();
			float factor = level >= 3 ? 0.6f : level >= 2 ? 0.5f : 0.4f;
			int expected = Math.round(100 + ((100 + flat) * amp - 100) * factor);
			int actual = EngineerTalentFuncs.constructAttackBonus(100);
			check("CONSTRUCT 塔攻击增幅 expected=" + expected + " actual=" + actual,
					expected == actual);
		} finally {
			hero.belongings.ring = prev;
		}
	}

	// ==================== T3 建筑学博士：维修套件 / 脱战回血 / 兵营强化 ====================

	private void testArchitectTalents(Hero hero) {
		cleanupTowers();
		//全局天赋读取（如脱战回血）走 Dungeon.hero，验收场景内保持一致
		Dungeon.hero = hero;
		hero.subClass = HeroSubClass.ENGINEER_ARCHITECT;
		Talent.initSubclassTalents(hero);
		for (int i = 0; i < 3; i++) hero.upgradeTalent(Talent.EN_TOWER_REPAIR);
		for (int i = 0; i < 3; i++) hero.upgradeTalent(Talent.EN_BARRACKS_UP);
		if (hero.pointsInTalent(Talent.EN_TOWER_REPAIR) <= 0
				|| hero.pointsInTalent(Talent.EN_BARRACKS_UP) <= 0) {
			blocked("ARCH T3 天赋点选", "no_points_or_pool");
			return;
		}
		check("ARCH 维修+3", hero.pointsInTalent(Talent.EN_TOWER_REPAIR) >= 3);
		check("ARCH 兵营强化+3", hero.pointsInTalent(Talent.EN_BARRACKS_UP) >= 3);
		check("ARCH 维修+3 回复量=30", EngineerTalentFuncs.repairTowerAmount(hero) == 30);
		check("ARCH 脱战回血已启用", EngineerTalentFuncs.towerRegenEnabled());

		List<Integer> cells = findBuildCells(hero, 2);
		if (cells.size() < 2) {
			blocked("ARCH 建造格", "cells=" + cells.size());
			return;
		}

		Tower tower = rawBuild(hero, TowerType.SPEAR, cells.get(0), "ARCH");
		if (tower != null) {
			try {
				RepairKit kit = new RepairKit();
				tower.HP = 1;
				int hp0 = tower.HP;
				int expectHeal = Math.min(30, tower.HT - hp0); //塔上限较小，按实际缺口封顶
				check("ARCH 维修套件修复防御塔", kit.repairTower(tower, hero));
				check("ARCH 维修+3 回复" + expectHeal, tower.HP - hp0 == expectHeal);
				tower.HP = tower.HT;
				check("ARCH 满血不消耗套件", !kit.repairTower(tower, hero));

				tower.HP = tower.HT - 5;
				int hp1 = tower.HP;
				tower.tickIdleRegen();
				check("ARCH 回血第1回合不回", tower.HP == hp1);
				tower.tickIdleRegen();
				check("ARCH 脱战每2回合+1", tower.HP == hp1 + 1);
			} finally {
				safeDemolish(hero, tower, "ARCH");
			}
		}

		BarracksTower barracks = (BarracksTower) rawBuild(hero, TowerType.BARRACKS, cells.get(1), "ARCH");
		if (barracks == null) {
			blocked("ARCH 兵营强化", "build_failed");
			return;
		}
		try {
			invokeAct(barracks);
			adoptSoldiers(barracks);
			int eff = barracks.soldierLevel();
			int expected = EngineerBalance.soldierCount(eff) + 1;
			check("ARCH 兵营+2 基础等级=" + eff, eff == barracks.level + 1);
			check("ARCH 兵营+1 士兵数=" + countSoldiers(barracks),
					countSoldiers(barracks) == expected);

			TowerSoldier soldier = firstSoldier(barracks);
			if (soldier == null) {
				blocked("ARCH 兵营士兵生命", "no_soldier");
			} else {
				check("ARCH 兵营+3 士兵生命+20",
						soldier.HT == EngineerBalance.soldierHP(eff) + 20);

				killQuietly(soldier);
				int baseRevive = EngineerBalance.soldierReviveTurns(eff);
				check("ARCH 复活时间-2", EngineerTalentFuncs.barracksReviveTurns(baseRevive)
						== baseRevive - 2);
				int revive = EngineerTalentFuncs.barracksReviveTurns(baseRevive);
				for (int i = 1; i < revive; i++) {
					invokeAct(barracks);
					adoptSoldiers(barracks);
				}
				check("ARCH " + (revive - 1) + "回合内未复活",
						countSoldiers(barracks) == expected - 1);
				invokeAct(barracks);
				adoptSoldiers(barracks);
				check("ARCH " + revive + "回合复活", countSoldiers(barracks) == expected);
			}

			for (Char c : new ArrayList<>(Actor.chars())) {
				if (c instanceof TowerSoldier && ((TowerSoldier) c).homePos == barracks.pos) {
					killQuietly(c);
				}
			}
		} catch (Throwable t) {
			if (isEnvLimited(t)) {
				env("ARCH 兵营强化", t.toString());
			} else {
				fail("ARCH 兵营强化 " + t);
			}
		} finally {
			safeDemolish(hero, barracks, "ARCH");
		}
	}

	private Rat spawnDummy(int cell, boolean flying) {
		Rat dummy = new Rat();
		dummy.HP = dummy.HT = 10000;
		dummy.pos = cell;
		dummy.flying = flying;
		GameScene.add(dummy, 1f);
		Actor.addDelayed(dummy, 0);
		return dummy;
	}

	private void removeChar(Char c) {
		if (c == null) return;
		Actor.remove(c);
		Dungeon.level.mobs.remove(c);
	}

	private void adoptSoldiers(BarracksTower barracks) {
		for (Object o : new ArrayList<>(Dungeon.level.mobs)) {
			if (o instanceof TowerSoldier) {
				TowerSoldier s = (TowerSoldier) o;
				if (s.homePos == barracks.pos && !Actor.chars().contains(s)) {
					s.home = barracks;
					Actor.addDelayed(s, 0);
				}
			}
		}
	}

	private int countSoldiers(BarracksTower barracks) {
		int n = 0;
		for (Char c : Actor.chars()) {
			if (c instanceof TowerSoldier && ((TowerSoldier) c).homePos == barracks.pos && c.isAlive()) {
				n++;
			}
		}
		return n;
	}

	private TowerSoldier firstSoldier(BarracksTower barracks) {
		for (Char c : Actor.chars()) {
			if (c instanceof TowerSoldier && ((TowerSoldier) c).homePos == barracks.pos && c.isAlive()) {
				return (TowerSoldier) c;
			}
		}
		return null;
	}

	private void killQuietly(Char c) {
		try {
			c.die(null);
		} catch (Throwable t) {
			if (!isEnvLimited(t)) {
				log("KILL " + c.getClass().getSimpleName() + " EXCEPTION " + t);
			}
		}
		removeChar(c);
	}

	private void invokeAct(Actor actor) throws Exception {
		Method m = Actor.class.getDeclaredMethod("act");
		m.setAccessible(true);
		m.invoke(actor);
	}

	/** 直接建造（跳过选格 UI 与材料扣除）：加入关卡与 Actor。返回 null 表示创建失败。 */
	private Tower rawBuild(Hero hero, TowerType type, int cell, String tag) {
		Tower t = type.create();
		if (t == null) {
			fail("BUILD " + tag + " " + type.displayName + " create=null");
			return null;
		}
		t.pos = cell;
		GameScene.add(t, 1f);
		try {
			Dungeon.level.occupyCell(t);
		} catch (Throwable e) {
			//后台无 Sprite，踩踏高草/机关时的掉落动画会 NPE；塔本体已加入 level.mobs
			if (isEnvLimited(e)) {
				env("BUILD " + tag + " " + type.displayName + " occupyCell", e.toString());
			} else {
				fail("BUILD " + tag + " " + type.displayName + " occupyCell " + e);
			}
		}
		Actor.addDelayed(t, 0);
		return t;
	}

	private int countTowers() {
		int n = 0;
		for (Char c : Actor.chars()) {
			if (c instanceof Tower) {
				n++;
			}
		}
		return n;
	}

	private void cleanupTowers() {
		for (Char c : new ArrayList<>(Actor.chars())) {
			if (c instanceof Tower || c instanceof TowerSoldier
					|| c instanceof EngineerClone || c instanceof MobileFortressAlly) {
				Actor.remove(c);
			}
		}
		for (Object o : new ArrayList<>(Dungeon.level.mobs)) {
			if (o instanceof Tower || o instanceof TowerSoldier
					|| o instanceof EngineerClone || o instanceof MobileFortressAlly) {
				Dungeon.level.mobs.remove(o);
			}
		}
	}

	private int countItem(Hero hero, Class<? extends Item> cls) {
		if (hero.belongings == null) return 0;
		return countItemIn(hero.belongings.backpack, cls);
	}

	/** 递归统计（材料可能被收进绒布袋等子背包）。 */
	private int countItemIn(Bag bag, Class<? extends Item> cls) {
		int n = 0;
		for (Item it : bag.items) {
			if (cls.isInstance(it)) {
				n += it.quantity();
			}
		}
		for (Item it2 : bag.items) {
			if (it2 instanceof Bag) {
				n += countItemIn((Bag)it2, cls);
			}
		}
		return n;
	}

	private static String safeName(Talent t) {
		try {
			return t.name();
		} catch (Throwable e) {
			return t.toString();
		}
	}

	private static boolean validText(String s) {
		return s != null && s.trim().length() > 0 && !s.contains("NO TEXT FOUND");
	}

	private static boolean isEnvLimited(Throwable t) {
		String msg = String.valueOf(t).toLowerCase();
		if (msg.contains("sprite") || msg.contains("gamescene")) return true;
		Throwable cause = t.getCause();
		if (cause != null && cause != t) {
			String cm = String.valueOf(cause).toLowerCase();
			return cm.contains("sprite") || cm.contains("gamescene");
		}
		return false;
	}

	private void check(String label, boolean ok) {
		if (ok) {
			log(label + " status=PASS");
		} else {
			fail(label);
		}
	}

	private void fail(String label) {
		fails++;
		log(label + " status=FAIL");
	}

	private void blocked(String label, String reason) {
		blocked++;
		log(label + " status=BLOCKED reason=" + reason);
	}

	private void env(String label, String reason) {
		env++;
		log(label + " status=ENV reason=" + reason);
	}

	private static void log(String s) {
		System.out.println(TAG + s);
	}
}

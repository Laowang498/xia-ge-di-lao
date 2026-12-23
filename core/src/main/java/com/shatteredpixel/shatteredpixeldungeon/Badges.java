/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KarateRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.RemainsItem;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

public class Badges {

	public enum BadgeType {
		HIDDEN, //internal badges used for data tracking
		LOCAL,  //unlocked on a per-run basis and added to overall player profile
		GLOBAL, //unlocked for the save profile only, usually over multiple runs
		JOURNAL //profile-based and also tied to the journal, which means they even unlock in seeded runs
	}

	public enum Badge {
		MASTERY_WARRIOR,
		MASTERY_MAGE,
		MASTERY_ROGUE,
		MASTERY_HUNTRESS,
		MASTERY_DUELIST,
		MASTERY_CLERIC,
		MASTERY_STRONGMAN,
	MASTERY_NECROMANCER,
	MASTERY_ZEALOT,
	MASTERY_ELEMENTAL_ELF,
	MASTERY_KNIGHT,
	FOUND_RATMOGRIFY,
		//剑仙职业精通（追加在自动序号末尾，保持既有徽章序号不变）
		MASTERY_JIANXIAN,
		//机关师职业精通（徽章按名字存档，追加在末尾不影响旧档）
		MASTERY_ENGINEER,

		//bronze
		UNLOCK_MAGE                 ( 1 ),
		UNLOCK_ROGUE                ( 2 ),
		UNLOCK_HUNTRESS             ( 3 ),
		UNLOCK_DUELIST              ( 4 ),
		UNLOCK_CLERIC               ( 5 ),
		UNLOCK_STRONGMAN            ( 25 ),
		UNLOCK_NECROMANCER           ( 26 ),
		UNLOCK_ZEALOT                ( 27 ),
		UNLOCK_ELEMENTAL_ELF         ( 28 ),
		UNLOCK_KNIGHT                ( 29 ),
		//剑仙：营地隐士处 30000 金币或 5 护符解锁
		UNLOCK_JIANXIAN              ( 30 ),
		//机关师：首版默认解锁，徽章编号预留（后续调整解锁条件时启用）
		UNLOCK_ENGINEER              ( 31 ),
		MONSTERS_SLAIN_1            ( 6 ),
		MONSTERS_SLAIN_2            ( 7 ),
		GOLD_COLLECTED_1            ( 8 ),
		GOLD_COLLECTED_2            ( 9 ),
		ITEM_LEVEL_1                ( 10 ),
		LEVEL_REACHED_1             ( 11 ),
		STRENGTH_ATTAINED_1         ( 12 ),
		FOOD_EATEN_1                ( 13 ),
		ITEMS_CRAFTED_1             ( 14 ),
		BOSS_SLAIN_1                ( 15 ),
		CATALOG_ONE_EQUIPMENT       ( 16, BadgeType.JOURNAL ),
		DEATH_FROM_FIRE             ( 17 ),
		DEATH_FROM_POISON           ( 18 ),
		DEATH_FROM_GAS              ( 19 ),
		DEATH_FROM_HUNGER           ( 20 ),
		DEATH_FROM_FALLING          ( 21 ),
		RESEARCHER_1                ( 22, BadgeType.JOURNAL ),
		GAMES_PLAYED_1              ( 23, BadgeType.GLOBAL ),
		HIGH_SCORE_1                ( 24 ),

		//silver
		NO_MONSTERS_SLAIN           ( 32 ),
		BOSS_SLAIN_REMAINS          ( 33 ),
		MONSTERS_SLAIN_3            ( 34 ),
		MONSTERS_SLAIN_4            ( 35 ),
		GOLD_COLLECTED_3            ( 36 ),
		GOLD_COLLECTED_4            ( 37 ),
		ITEM_LEVEL_2                ( 38 ),
		ITEM_LEVEL_3                ( 39 ),
		LEVEL_REACHED_2             ( 40 ),
		LEVEL_REACHED_3             ( 41 ),
		STRENGTH_ATTAINED_2         ( 42 ),
		STRENGTH_ATTAINED_3         ( 43 ),
		FOOD_EATEN_2                ( 44 ),
		FOOD_EATEN_3                ( 45 ),
		ITEMS_CRAFTED_2             ( 46 ),
		ITEMS_CRAFTED_3             ( 47 ),
		BOSS_SLAIN_2                ( 48 ),
		BOSS_SLAIN_3                ( 49 ),
		CATALOG_POTIONS_SCROLLS     ( 50 ),
		DEATH_FROM_ENEMY_MAGIC      ( 51 ),
		DEATH_FROM_FRIENDLY_MAGIC   ( 52 ),
		DEATH_FROM_SACRIFICE        ( 53 ),
		BOSS_SLAIN_1_WARRIOR,
		BOSS_SLAIN_1_MAGE,
		BOSS_SLAIN_1_ROGUE,
		BOSS_SLAIN_1_HUNTRESS,
		BOSS_SLAIN_1_DUELIST,
		BOSS_SLAIN_1_CLERIC,
		//自定义职业一层BOSS击杀（隐藏跟踪徽章；用于「千面手」全职业判定）
		BOSS_SLAIN_1_STRONGMAN,
		BOSS_SLAIN_1_NECROMANCER,
		BOSS_SLAIN_1_ZEALOT,
		BOSS_SLAIN_1_ELEMENTAL_ELF,
		BOSS_SLAIN_1_ALL_CLASSES    ( 54, BadgeType.GLOBAL ),
		RESEARCHER_2                ( 55, BadgeType.JOURNAL ),
		GAMES_PLAYED_2              ( 56, BadgeType.GLOBAL ),
		HIGH_SCORE_2                ( 57 ),

		//gold
		ENEMY_HAZARDS               ( 64 ),
		PIRANHAS                    ( 65 ),
		GRIM_WEAPON                 ( 66 ),
		BAG_BOUGHT_VELVET_POUCH,
		BAG_BOUGHT_SCROLL_HOLDER,
		BAG_BOUGHT_POTION_BANDOLIER,
		BAG_BOUGHT_MAGICAL_HOLSTER,
		ALL_BAGS_BOUGHT             ( 67 ),
		MASTERY_COMBO               ( 68 ),
		MONSTERS_SLAIN_5            ( 69 ),
		GOLD_COLLECTED_5            ( 70 ),
		ITEM_LEVEL_4                ( 71 ),
		LEVEL_REACHED_4             ( 72 ),
		STRENGTH_ATTAINED_4         ( 73 ),
		STRENGTH_ATTAINED_5         ( 74 ),
		FOOD_EATEN_4                ( 75 ),
		FOOD_EATEN_5                ( 76 ),
		ITEMS_CRAFTED_4             ( 77 ),
		ITEMS_CRAFTED_5             ( 78 ),
		BOSS_SLAIN_4                ( 79 ),
		ALL_RARE_ENEMIES            ( 80, BadgeType.JOURNAL ), //no longer all, just 10 as of v3.1
		DEATH_FROM_GRIM_TRAP        ( 81 ), //also disintegration traps
		VICTORY                     ( 82 ),
		BOSS_CHALLENGE_1            ( 83 ),
		BOSS_CHALLENGE_2            ( 84 ),
		RESEARCHER_3                ( 85, BadgeType.JOURNAL ),
		GAMES_PLAYED_3              ( 86, BadgeType.GLOBAL ),
		HIGH_SCORE_3                ( 87 ),

		//platinum
		MANY_BUFFS                  ( 96 ),
		ITEM_LEVEL_5                ( 97 ),
		LEVEL_REACHED_5             ( 98 ),
		HAPPY_END                   ( 99 ),
		VICTORY_RANDOM              ( 100 ),
		HAPPY_END_REMAINS           ( 101 ),
		RODNEY                      ( 102, BadgeType.JOURNAL ),
		VICTORY_WARRIOR,
		VICTORY_MAGE,
		VICTORY_ROGUE,
		VICTORY_HUNTRESS,
		VICTORY_DUELIST,
		VICTORY_CLERIC,
		//自定义职业通关（隐藏跟踪徽章，无独立图像；用于「全能宗师」全职业判定）
		VICTORY_STRONGMAN,
		VICTORY_NECROMANCER,
		VICTORY_ZEALOT,
		VICTORY_ELEMENTAL_ELF,
		VICTORY_ALL_CLASSES         ( 103, BadgeType.GLOBAL ),
		DEATH_FROM_ALL              ( 104, BadgeType.GLOBAL ),
		BOSS_SLAIN_3_GLADIATOR,
		BOSS_SLAIN_3_BERSERKER,
		BOSS_SLAIN_3_WARLOCK,
		BOSS_SLAIN_3_BATTLEMAGE,
		BOSS_SLAIN_3_FREERUNNER,
		BOSS_SLAIN_3_ASSASSIN,
		BOSS_SLAIN_3_SNIPER,
		BOSS_SLAIN_3_WARDEN,
		BOSS_SLAIN_3_CHAMPION,
		BOSS_SLAIN_3_MONK,
		BOSS_SLAIN_3_PRIEST,
		BOSS_SLAIN_3_PALADIN,
		//自定义子职业三层BOSS击杀（隐藏跟踪徽章；用于「万事通」全子职业判定）
		BOSS_SLAIN_3_ONE_PUNCH,
		BOSS_SLAIN_3_BOXER,
		BOSS_SLAIN_3_SWORD_MASTER,
		BOSS_SLAIN_3_NECROMANCER_WITCH,
		BOSS_SLAIN_3_NECROMANCER_VIKJA,
		BOSS_SLAIN_3_TENGU,
		BOSS_SLAIN_3_BLOOD_MADMAN,
		BOSS_SLAIN_3_WOOD_SPIRIT,
		BOSS_SLAIN_3_ELEMENT_MASTER,
		BOSS_SLAIN_3_RAGE_WARRIOR,
		BOSS_SLAIN_3_ALL_SUBCLASSES ( 105, BadgeType.GLOBAL ),
		BOSS_CHALLENGE_3            ( 106 ),
		BOSS_CHALLENGE_4            ( 107 ),
		RESEARCHER_4                ( 108, BadgeType.JOURNAL ),
		GAMES_PLAYED_4              ( 109, BadgeType.GLOBAL ),
		HIGH_SCORE_4                ( 110 ),
		CHAMPION_1                  ( 111 ),

		//diamond
		PACIFIST_ASCENT             ( 120 ),
		TAKING_THE_MICK             ( 121 ), //This might be the most obscure game reference I've made
		BOSS_CHALLENGE_5            ( 122 ),
		RESEARCHER_5                ( 123, BadgeType.JOURNAL ),
		GAMES_PLAYED_5              ( 124, BadgeType.GLOBAL ),
		HIGH_SCORE_5                ( 125 ),
		CHAMPION_2                  ( 126 ),
		CHAMPION_3                  ( 127 ),

		//自定义成就（本 mod 新增）：救世主 —— 完成一次围攻事件
		SAVIOR                      ( 112, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就解锁武器系统）
		/** 惊人词缀：随身存在一件 6 词缀且全部为红色（≥80%）的装备 */
		AMAZING_AFFIX               ( 128, BadgeType.GLOBAL ),
		/** 精灵救世主：围攻事件中所有友方单位全部存活 */
		ELF_SAVIOR                  ( 129, BadgeType.GLOBAL ),
		/** 新华字典：开启词条挑战并通关 */
		XINHUA_DICT                 ( 130, BadgeType.GLOBAL ),
		/** 空手道：单局空手击杀 50 个敌方单位 */
		KARATE                      ( 131, BadgeType.GLOBAL ),
		/** 我爱读书：跨局累积使用（阅读）100 个卷轴 */
		READING_LOVER               ( 132, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就第二期，2026-10-05）
		/** 神王降临：一局内获得炽天使之剑（神王之剑第 5 阶） */
		GODKING_DESCENT             ( 133, BadgeType.GLOBAL ),
		/** 挖坟掘墓：跨局与 44 个墓碑、44 个土堆互动 */
		GRAVE_ROBBER                ( 134, BadgeType.GLOBAL ),
		/** 王的后代：一局内携带满级宠物史莱姆通关 */
		KING_DESCENDANT             ( 135, BadgeType.GLOBAL ),
		/** 百词斩：词条挑战通关时持有物合计携带至少 42 种不同词条类型 */
		HUNDRED_AFFIX               ( 136, BadgeType.GLOBAL ),
		/** 极限反击：仅剩 1 滴血时击杀 BOSS */
		LAST_STAND                  ( 137, BadgeType.GLOBAL ),
		/** 鉴查百剑：跨局累积拾取所有剑类武器（解锁奖励：传奇剑袋） */
		SWORD_COLLECTOR             ( 138, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·观察者防守模式，2026-10-12）
		/** 顶级指挥官：观察者模式下用怪物击杀 AI 玩家 */
		SPECTATOR_COMMANDER         ( 139, BadgeType.GLOBAL ),
		/** 超绝战损：观察者模式一层之内对 AI 造成 40 点战损 */
		MASSIVE_DAMAGE              ( 140, BadgeType.GLOBAL ),
		/** 速战速决：观察者模式前 5 层内击杀 AI（解锁：放置的怪 50% 概率速度 2 回合） */
		SPEEDY_VICTORY              ( 141, BadgeType.GLOBAL ),
		/** 陷阱大师：观察者模式只用陷阱赢得胜利（解锁：强化飞镖陷阱、毒镖陷阱） */
		TRAP_MASTER                 ( 142, BadgeType.GLOBAL ),
		/** 怪物大师：观察者模式仅用怪物通关（解锁：1 个金宝箱） */
		MONSTER_MASTER              ( 143, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就第四期，2026-10-12）
		/** 大道至简：不获得任何传说天赋通关（解锁：罡气护符饰品） */
		GREAT_SIMPLICITY            ( 144, BadgeType.GLOBAL ),
		/** 大富翁：营地金币达到 10 万 */
		RICH_MAN                    ( 145, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就解锁怪物形态，2026-10-14）
		/** 怪物之王：通关变怪物挑战（解锁：黄金守卫老鼠、鼠王） */
		MONSTER_KING               ( 146, BadgeType.GLOBAL ),
		/** 怪物潜能：变怪物挑战下累积击杀每一种BOSS（解锁：能量史莱姆） */
		MONSTER_POTENTIAL          ( 147, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就第五期，2026-10-16）
		/** 过激忘词：装备栏全程不装备任何词条物品并击败第 5 层 BOSS（解锁：开局初始武器/护甲 +1 词条） */
		FORGET_WORD                ( 148, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·成就第六期，2026-10-18）
		/** 绝世天骄：跨局累计选取 50 次传说天赋（解锁：传说天赋选择窗每个天赋可刷新 2 次） */
		PEERLESS_GENIUS            ( 149, BadgeType.GLOBAL ),
		/** 静秘花园：解锁花园领悟池里的全部天赋（解锁：开局第 1 层额外一次传说天赋选择） */
		SECRET_GARDEN              ( 150, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·2026-10-25 魅力系统）
		/** 幸福的死去：被「榨干」的 15% 最大生命惩罚致死 */
		DRAINED_DEATH              ( 151, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·2026-10-27 克苏鲁终局）
		/** 我即是神：击败克苏鲁 */
		GOD_OF_ME                  ( 152, BadgeType.GLOBAL ),
		/** 终焉霸神：在十二挑战下击败克苏鲁（解锁：全部未解锁物品） */
		FINAL_OVERLORD             ( 153, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·2026-11-04 克苏鲁终局）
		/** 地牢之王：在十八挑战及以上且不开启传说天赋与超级饰品时击败克苏鲁（奖励：全部皮肤 + 10000营地金币 + 20护符） */
		DUNGEON_KING               ( 154, BadgeType.GLOBAL ),

		//自定义成就（本 mod 新增·2026-11-04 全BOSS猎杀）
		/** 百战屠神：跨局累积击杀每一个BOSS（含次级BOSS，奖励：解锁超级饰品；已解锁则一次性 10000 营地金币） */
		BOSS_HUNTER                ( 155, BadgeType.GLOBAL ),
		/** 超越天堂：击杀第五阶段 BOSS 普奇/天堂制造（含试炼之地；解锁怪物挑战高阶池「普奇」） */
		BEYOND_HEAVEN              ( 156, BadgeType.GLOBAL ),
		LUST_IS_VOID               ( 151, BadgeType.GLOBAL );

		public boolean meta;

		public int image;
		public BadgeType type;

		Badge(){
			this(-1, BadgeType.HIDDEN);
		}

		Badge( int image ) {
			this( image, BadgeType.LOCAL );
		}

		Badge( int image, BadgeType type ) {
			this.image = image;
			this.type = type;
		}

		public String title(){
			return Messages.get(this, name()+".title");
		}

		public String desc(){
			return Messages.get(this, name()+".desc");
		}
	}
	
	private static HashSet<Badge> global;
	private static HashSet<Badge> local = new HashSet<>();
	
	private static boolean saveNeeded = false;

	//==================== 观察者模式成就门禁（2026-10-12 玩家设定）====================
	//玩家口径：观察者模式下 AI 做的行为不会解锁成就 —— 该模式局内，除下面这 5 个专属成就外，
	//一切普通成就（含跨局计数类）都不解锁、不弹窗、不累计；5 个专属成就正常解锁。
	//实现分两层：unlock()/displayBadge() 是总闸（覆盖所有解锁路径），
	//另对会写跨局计数 / MetaProgress 开关的方法各加一道早退（防止"不解锁但奖励照发"）。

	/** 观察者模式专属成就（只有这几个允许在观察者模式局内解锁）。 */
	private static final HashSet<Badge> SPECTATOR_BADGES = new HashSet<>( java.util.Arrays.asList(
			Badge.SPECTATOR_COMMANDER, Badge.MASSIVE_DAMAGE, Badge.SPEEDY_VICTORY,
			Badge.TRAP_MASTER, Badge.MONSTER_MASTER ) );

	/** 当前这局是不是"观察者模式 / 独立地牢之弈"（普通主线成就的一切入口都要问它）。 */
	private static boolean spectatorBlocked() {
		return com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active;
	}

	/** 该成就此刻是否允许解锁：非受限模式恒允许；观察者模式只放行 5 个专属成就；独立地牢之弈一律拦截。 */
	private static boolean spectatorAllows( Badge badge ) {
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return false;
		return !spectatorBlocked() || SPECTATOR_BADGES.contains( badge );
	}

	// ── 菜鸟模式成就闸（2026-11-11 玩家口径）────────────────────────────────
	/**
	 * 菜鸟模式仅可解锁「人物成就」白名单：职业解锁（UNLOCK_*）+ 职业精通（MASTERY_*）。
	 * 其余成就（击杀/金币/等级/BOSS/死亡/图鉴/局数/高分等）不解锁、不弹提示。
	 * 与观察者模式拦截同款：unlock() 与 displayBadge() 双闸。
	 */
	private static final HashSet<Badge> ROOKIE_HERO_BADGES = new HashSet<>();
	static {
		for (Badge b : Badge.values()){
			if (b.name().startsWith( "UNLOCK_" ) || b.name().startsWith( "MASTERY_" )){
				ROOKIE_HERO_BADGES.add( b );
			}
		}
	}

	/** 该成就此刻是否允许解锁：非菜鸟模式恒允许；菜鸟模式只放行人物成就白名单。 */
	private static boolean rookieAllows( Badge badge ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.Dungeon.rookie) return true;
		return badge != null && ROOKIE_HERO_BADGES.contains( badge );
	}

	// ── 娱乐挑战成就闸（2026-11-21 玩家口径）────────────────────────────────
	/**
	 * 娱乐局「无法在游戏中解锁任何东西」，但保留人物相关成就（职业解锁/精通），
	 * 与菜鸟模式白名单完全一致；地牢之王/终焉霸神等战斗成就一律不解锁、不弹提示。
	 */
	private static boolean funAllows( Badge badge ) {
		if (!com.shatteredpixel.shatteredpixeldungeon.Dungeon.funMode) return true;
		return badge != null && ROOKIE_HERO_BADGES.contains( badge );
	}

	//跨局累计的力量药水饮用次数（用于解锁大力士）
	private static int strongmanUnlockCount = 0;
	private static final String STRONGMAN_UNLOCK_COUNT = "strongman_unlock_count";

	//跨局累计阅读卷轴次数（用于解锁「我爱读书」；真实阅读计数，复制/匿名法术不计）
	private static int scrollsReadCount = 0;
	private static final String SCROLLS_READ_COUNT = "scrolls_read_count";

	//成就「绝世天骄」跨局累计选取传说天赋次数（每次经 Dungeon.grantLegendTalent 成功发放 +1）
	private static int legendarySelectedCount = 0;
	private static final String LEGENDARY_SELECTED_COUNT = "legendary_selected_count";
	/** 成就「绝世天骄」所需选取次数 */
	public static final int PEERLESS_GENIUS_TARGET = 50;

	//成就「挖坟掘墓」跨局累计互动次数（墓碑、土堆各自计数）
	private static int tombstonesDug = 0;
	private static final String TOMBSTONES_DUG = "tombstones_dug";
	private static int dirtMoundsDug = 0;
	private static final String DIRT_MOUNDS_DUG = "dirt_mounds_dug";
	/** 成就「挖坟掘墓」所需互动次数（墓碑与土堆各自达到） */
	public static final int GRAVE_ROBBER_TARGET = 44;

	//成就「鉴查百剑」跨局累积拾取的剑类武器（按职业类名去重，随存档保存）
	private static HashSet<String> swordsCollected = new HashSet<>();
	private static final String SWORDS_COLLECTED = "swords_collected";
	/**
	 * 成就「鉴查百剑」目标剑列表（按类简名；含 神王之剑；不含 破损剑柄/手里剑）。
	 * 用「是否已全部收集」判定，避免数量统计偏差导致无法完成。
	 */
	private static final HashSet<String> SWORD_COLLECTOR_TARGETS = new HashSet<>( java.util.Arrays.asList(
			"Greatsword", "Longsword", "Shortsword", "Rapier", "Sword", "WornShortsword",
			"SwordOfChange", "TransmutationSword", "HeroHolySword", "GiantBroadsword",
			"MalaySword", "ZeldaSword", "PlainSword", "FineSteelSword", "SawtoothBloodSword",
			"TenguMagicSword", "WordSword", "GodKingSword" ) );

	//成就「百战屠神」跨局累积击杀的 BOSS（按类简名去重，随存档保存）
	private static HashSet<String> bossesSlain = new HashSet<>();
	private static final String BOSSES_SLAIN = "bosses_slain";

	// One guardian per mainline run/loop. Replaying a save or importing it twice must not advance progress.
	private static final int LUST_TARGET = 8;
	private static final String LUST_WINS = "lust_wins";
	private static final HashSet<String> lustWins = new HashSet<>();

	/**
	 * 成就「百战屠神」目标 BOSS 列表（按类简名，共 10 个；2026-11-04 玩家修订口径）：
	 * **只统计拥有 BOSS 标签（Property.BOSS）的 BOSS**——主线 5 + Yog 之拳 + 替代 4；
	 * **不含**事件/任务 BOSS（真菌核心/地相术士/宝库元素/水晶尖塔）、**不含克苏鲁**、
	 * **不含**次级BOSS（MINIBOSS 标签）与 BOSS_MINION 召唤物、词条挑战镜像分身。
	 */
	private static final HashSet<String> BOSS_HUNTER_TARGETS = new HashSet<>( java.util.Arrays.asList(
			//—— 主线 BOSS（5）——
			"Goo", "Tengu", "DM300", "DwarfKing", "YogDzewa",
			//—— Yog 之拳（Yog 战内拳臂，五种属性变体同父类计 1）——
			"YogFist",
			//—— 主线替代 BOSS（4）——
			"SuperGiantSlime", "SnowMountainBigfoot", "RZBBoss", "TimeLord" ) );

	public static void reset() {
		local.clear();
		loadGlobal();
	}
	
	public static final String BADGES_FILE	= "badges.dat";
	private static final String BADGES		= "badges";
	
	private static final HashSet<String> removedBadges = new HashSet<>();
	static{
		//used only for save conversion since v2.5.0, actually removed in v4.0.0
		removedBadges.add("ALL_WEAPONS_IDENTIFIED");
		removedBadges.add("ALL_ARMOR_IDENTIFIED");
		removedBadges.add("ALL_WANDS_IDENTIFIED");
		removedBadges.add("ALL_RINGS_IDENTIFIED");
		removedBadges.add("ALL_ARTIFACTS_IDENTIFIED");
		removedBadges.add("ALL_POTIONS_IDENTIFIED");
		removedBadges.add("ALL_SCROLLS_IDENTIFIED");
		removedBadges.add("ALL_ITEMS_IDENTIFIED");
	}

	private static final HashMap<String, String> renamedBadges = new HashMap<>();
	static{
		//no renamed badges currently
	}

	public static HashSet<Badge> restore( Bundle bundle ) {
		HashSet<Badge> badges = new HashSet<>();
		if (bundle == null) return badges;
		
		String[] names = bundle.getStringArray( BADGES );
		if (names == null) return badges;

		for (int i=0; i < names.length; i++) {
			try {
				if (renamedBadges.containsKey(names[i])){
					names[i] = renamedBadges.get(names[i]);
				}
				if (!removedBadges.contains(names[i])){
					badges.add( Badge.valueOf( names[i] ) );
				}
			} catch (Exception e) {
				ShatteredPixelDungeon.reportException(e);
			}
		}

		addReplacedBadges(badges);
	
		return badges;
	}
	
	public static void store( Bundle bundle, HashSet<Badge> badges ) {
		addReplacedBadges(badges);

		int count = 0;
		String names[] = new String[badges.size()];
		
		for (Badge badge:badges) {
			names[count++] = badge.name();
		}
		bundle.put( BADGES, names );
	}
	
	public static void loadLocal( Bundle bundle ) {
		local = restore( bundle );
	}
	
	public static void saveLocal( Bundle bundle ) {
		store( bundle, local );
	}
	
	public static void loadGlobal() {
		if (global == null) {
			lustWins.clear();
			try {
				Bundle bundle = FileUtils.bundleFromFile( BADGES_FILE );
				global = restore( bundle );
				strongmanUnlockCount = bundle.getInt( STRONGMAN_UNLOCK_COUNT );
				scrollsReadCount = bundle.getInt( SCROLLS_READ_COUNT );
				legendarySelectedCount = bundle.getInt( LEGENDARY_SELECTED_COUNT );
				tombstonesDug = bundle.getInt( TOMBSTONES_DUG );
				dirtMoundsDug = bundle.getInt( DIRT_MOUNDS_DUG );
				swordsCollected = parseSwordSet( bundle.getString( SWORDS_COLLECTED ) );
				bossesSlain = parseBossSet( bundle.getString( BOSSES_SLAIN ) );
				mergeLustWins( bundle );
			} catch (IOException e) {
				global = new HashSet<>();
			}
		}
	}

	public static void saveGlobal(){
		saveGlobal(false);
	}

	public static void saveGlobal(boolean force) {
		//落盘前先按状态重扫成就：换层/死亡结算/切后台都会走到这里，漏掉的触发点由此补齐
		recheckGodkingSword();
		//花园全解锁 / 选取次数达标 / 百剑集齐：兜底重扫（覆盖事件触发点遗漏、旧档补发）
		recheckSecretGarden();
		recheckPeerlessGenius();
		recheckSwordCollector();
		writeGlobal( force );
	}

	private static void writeGlobal( boolean force ){
		if (saveNeeded || force) {
			
			Bundle bundle = new Bundle();
			store( bundle, global );
			if (strongmanUnlockCount > 0){
				bundle.put( STRONGMAN_UNLOCK_COUNT, strongmanUnlockCount );
			}
			if (scrollsReadCount > 0){
				bundle.put( SCROLLS_READ_COUNT, scrollsReadCount );
			}
			if (legendarySelectedCount > 0){
				bundle.put( LEGENDARY_SELECTED_COUNT, legendarySelectedCount );
			}
			if (tombstonesDug > 0){
				bundle.put( TOMBSTONES_DUG, tombstonesDug );
			}
			if (dirtMoundsDug > 0){
				bundle.put( DIRT_MOUNDS_DUG, dirtMoundsDug );
			}
			if (!swordsCollected.isEmpty()){
				bundle.put( SWORDS_COLLECTED, joinSwordSet( swordsCollected ) );
			}
			if (!bossesSlain.isEmpty()){
				bundle.put( BOSSES_SLAIN, joinBossSet( bossesSlain ) );
			}
			if (!lustWins.isEmpty()){
				bundle.put( LUST_WINS, lustWins.toArray( new String[0] ) );
			}
			
			try {
				FileUtils.bundleToFile(BADGES_FILE, bundle);
				saveNeeded = false;
			} catch (IOException e) {
				ShatteredPixelDungeon.reportException(e);
			}
		}
	}

	//*************************** 局外数据导入：取并集合并 ***************************

	/**
	 * 把外来 Bundle（别人导出的 badges.dat）合并进本机成就，只增不减。
	 * <p>
	 * 成就集合取并集；力量药水 / 卷轴两个跨局累计计数器取较大值。
	 * 先 loadGlobal 保证本机态已加载（也防 saveGlobal 拿空集覆盖存档）。
	 */
	public static void mergeGlobal( Bundle foreign ){
		if (foreign == null){
			return;
		}
		loadGlobal();

		HashSet<Badge> incoming = restore( foreign );
		if (global.addAll( incoming )){
			saveNeeded = true;
		}

		int strongman = foreign.getInt( STRONGMAN_UNLOCK_COUNT );
		if (strongman > strongmanUnlockCount){
			strongmanUnlockCount = strongman;
			saveNeeded = true;
		}

		int scrolls = foreign.getInt( SCROLLS_READ_COUNT );
		if (scrolls > scrollsReadCount){
			scrollsReadCount = scrolls;
			saveNeeded = true;
		}

		int legendarySelected = foreign.getInt( LEGENDARY_SELECTED_COUNT );
		if (legendarySelected > legendarySelectedCount){
			legendarySelectedCount = legendarySelected;
			saveNeeded = true;
		}

		int tombs = foreign.getInt( TOMBSTONES_DUG );
		if (tombs > tombstonesDug){
			tombstonesDug = tombs;
			saveNeeded = true;
		}

		int mounds = foreign.getInt( DIRT_MOUNDS_DUG );
		if (mounds > dirtMoundsDug){
			dirtMoundsDug = mounds;
			saveNeeded = true;
		}

		//剑类收集：取并集
		HashSet<String> foreignSwords = parseSwordSet( foreign.getString( SWORDS_COLLECTED ) );
		if (swordsCollected.addAll( foreignSwords )){
			saveNeeded = true;
		}

		//BOSS 击杀记录：取并集
		HashSet<String> foreignBosses = parseBossSet( foreign.getString( BOSSES_SLAIN ) );
		if (bossesSlain.addAll( foreignBosses )){
			saveNeeded = true;
		}
		if (mergeLustWins( foreign )) saveNeeded = true;

		//导入的徽章同样要派发内容开关（此处不走 unlock()，只能按徽章统一回填）
		syncMetaUnlocks();
	}

	//==================== 成就「鉴查百剑」====================

	/**
	 * 剑类收集集合的序列化/反序列化（类名以逗号分隔）。
	 * <p>
	 * 只保留 {@link #SWORD_COLLECTOR_TARGETS} 里的剑：旧档按「武器名含『剑』」入册，
	 * 混进过君王之剑、福星剑等非目标剑，导致进度显示 18/18 实际还差两把（2026-10-27）。
	 */
	private static HashSet<String> parseSwordSet( String raw ){
		HashSet<String> set = new HashSet<>();
		if (raw == null || raw.isEmpty()) return set;
		for (String s : raw.split(",")){
			s = s.trim();
			if (!s.isEmpty() && SWORD_COLLECTOR_TARGETS.contains(s)) set.add(s);
		}
		return set;
	}

	private static String joinSwordSet( HashSet<String> set ){
		StringBuilder sb = new StringBuilder();
		for (String s : set){
			if (sb.length() > 0) sb.append(",");
			sb.append(s);
		}
		return sb.toString();
	}

	/**
	 * 当前已收集剑类数量（供成就界面显示进度）。
	 * <p>
	 * 与目标清单取交集：进度的分母就是目标清单，分子也必须同口径，
	 * 否则集合里混进一把非目标剑就会出现「18/18 却还差两把」。
	 */
	public static int swordsCollectedCount(){
		loadGlobal();
		int n = 0;
		for (String s : swordsCollected){
			if (SWORD_COLLECTOR_TARGETS.contains(s)) n++;
		}
		return n;
	}

	/** 「鉴查百剑」目标总数（18 把，供成就界面/未解锁弹窗显示 "X/Y" 进度）。 */
	public static int swordsTargetCount(){
		return SWORD_COLLECTOR_TARGETS.size();
	}

	/**
	 * 某把剑是否已计入「鉴查百剑」进度（按类简名判定，与 {@link #countSwordPickup} 同口径）。
	 * 未解锁弹窗按此过滤，只列尚未收集的剑。
	 */
	public static boolean isSwordCollected( Class<?> swordClass ){
		if (swordClass == null) return false;
		loadGlobal();
		return swordsCollected.contains( swordClass.getSimpleName() );
	}

	/**
	 * 拾取物品时调用：若为剑类则计入「鉴查百剑」进度；集齐后解锁并授予传奇剑袋。
	 * 由 Item.doPickUp 在成功收入背包后调用（跨局累积、按类名去重）。
	 */
	public static void countSwordPickup( Item item ){
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 捡剑不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (item == null) return;

		loadGlobal();
		if (isUnlocked( Badge.SWORD_COLLECTOR )) return;

		//只认目标清单里的 18 把（按类名，不看本地化武器名）：
		//既不会混进非目标剑把进度冲成 18/18，也不会因为语言/改名而漏记
		String swordId = item.getClass().getSimpleName();
		if (!SWORD_COLLECTOR_TARGETS.contains( swordId )) return;

		if (swordsCollected.add( swordId )){
			saveNeeded = true;
			if (swordsCollected.containsAll( SWORD_COLLECTOR_TARGETS )){
				unlockSwordCollector();
			}
		}
	}

	/**
	 * 「鉴查百剑」兜底重扫（幂等）：先按背包补记漏掉的剑，再判断是否已集齐、集齐则补发徽章。
	 * <p>
	 * 补记的意义：{@link #countSwordPickup} 只挂在「从地上捡起」（Item.doPickUp），
	 * 而福星奖励、初始武器、合成/给予等直接入包的剑不会经过它，漏记的那把永远补不回来。
	 * 作弊局 / 观察者局不补记（与拾取口径一致）。
	 * <p>
	 * 由 {@link #saveGlobal()} 与成就界面（BadgesGrid）构建时调用。
	 */
	public static void recheckSwordCollector(){
		loadGlobal();
		if (isUnlocked( Badge.SWORD_COLLECTOR )) return;

		if (!Dungeon.consoleCheated && !spectatorBlocked()
				&& Dungeon.hero != null && Dungeon.hero.belongings != null){
			for (Item item : Dungeon.hero.belongings){
				if (item == null) continue;
				String swordId = item.getClass().getSimpleName();
				if (SWORD_COLLECTOR_TARGETS.contains( swordId ) && swordsCollected.add( swordId )){
					saveNeeded = true;
				}
			}
		}

		if (swordsCollected.containsAll( SWORD_COLLECTOR_TARGETS )){
			unlockSwordCollector();
		}
	}

	private static void unlockSwordCollector(){
		displayBadge( Badge.SWORD_COLLECTOR );
		//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局/观察者局 displayBadge 早退时不发奖励
		if (!isUnlocked( Badge.SWORD_COLLECTOR )) {
			return;
		}
		MetaProgress.unlockLegendarySwordBag();
		//解锁奖励：立即赠予一件传奇剑袋（背包满则掉落在地）
		//剑仙自带悬浮剑体系、无法使用剑袋，不给它生成（见 LegendarySwordBag.doEquip）
		if (Dungeon.hero != null && Dungeon.hero.belongings != null
				&& !Dungeon.hero.isClassOrMeta(
						com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN)){
			Item bag = new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag().random();
			bag.identify( false );
			if (!bag.collect()){
				Dungeon.level.drop( bag, Dungeon.hero.pos ).sprite.drop();
			}
			GLog.p( Messages.get( Badges.class, "sword_collector_reward", Messages.get( bag, "name" ) ) );
		}
	}

	public static int totalUnlocked(boolean global){
		if (global) return Badges.global.size();
		else        return Badges.local.size();
	}

	/** One receipt for each real Hu Yin victory, no cross-slot double counting. */
	private static boolean mergeLustWins( Bundle bundle ){
		if (!bundle.contains( LUST_WINS )) return false;
		String[] receipts = bundle.getStringArray( LUST_WINS );
		if (receipts == null) return false;
		int before = lustWins.size();
		for (String receipt : receipts){
			if (lustWins.size() >= LUST_TARGET) break;
			if (receipt != null && receipt.matches( "(?:0|[1-9a-f][0-9a-f]{0,15}):(?:0|[1-9][0-9]{0,9})" )){
				lustWins.add( receipt );
			}
		}
		if (lustWins.size() >= LUST_TARGET) global.add( Badge.LUST_IS_VOID );
		return before != lustWins.size();
	}

	/** Only called by HallsBossLevel once the real guardian has been removed. */
	public static void countHuYinVictory( boolean alliedElfPresent ){
		if (Dungeon.depth != 25 || Dungeon.branch != 0 || Dungeon.consoleCheated
				|| TrialMode.active || PokemonMode.active
				|| !Dungeon.customSeedText.isEmpty() || !spectatorAllows( Badge.LUST_IS_VOID )
				|| !rookieAllows( Badge.LUST_IS_VOID ) || !funAllows( Badge.LUST_IS_VOID )) return;
		loadGlobal();
		if (isUnlocked( Badge.LUST_IS_VOID )) return;
		String receipt = Long.toHexString( Dungeon.seed ) + ":" + Dungeon.endlessLoops;
		if (!lustWins.add( receipt )) return;
		saveNeeded = true;
		if (alliedElfPresent || lustWins.size() >= LUST_TARGET){
			displayBadge( Badge.LUST_IS_VOID );
		}
		writeGlobal( false );
	}

	/** The badge itself is the entitlement; no duplicate flag or currency charge. */
	public static boolean elfSuccubusUnlocked(){
		loadGlobal();
		return isUnlocked( Badge.LUST_IS_VOID );
	}

	//==================== 成就「百战屠神」（2026-11-04）====================

	/** BOSS 击杀集合的序列化/反序列化（类名以逗号分隔，只保留目标清单内的条目）。 */
	private static HashSet<String> parseBossSet( String raw ){
		HashSet<String> set = new HashSet<>();
		if (raw == null || raw.isEmpty()) return set;
		for (String s : raw.split(",")){
			s = s.trim();
			if (!s.isEmpty() && BOSS_HUNTER_TARGETS.contains(s)) set.add(s);
		}
		return set;
	}

	private static String joinBossSet( HashSet<String> set ){
		StringBuilder sb = new StringBuilder();
		for (String s : set){
			if (sb.length() > 0) sb.append(",");
			sb.append(s);
		}
		return sb.toString();
	}

	/** 已击杀 BOSS 数量（与目标清单取交集，进度分母即目标清单）。 */
	public static int bossesSlainCount(){
		loadGlobal();
		int n = 0;
		for (String s : bossesSlain){
			if (BOSS_HUNTER_TARGETS.contains(s)) n++;
		}
		return n;
	}

	/** 「百战屠神」目标总数（10 个，供成就界面/未击杀弹窗显示 "X/Y" 进度）。 */
	public static int bossesTargetCount(){
		return BOSS_HUNTER_TARGETS.size();
	}

	/** 某 BOSS 是否已计入「百战屠神」进度（按类简名；未击杀弹窗按此过滤）。 */
	public static boolean isBossSlain( Class<?> bossClass ){
		if (bossClass == null) return false;
		loadGlobal();
		return bossesSlain.contains( bossClass.getSimpleName() );
	}

	/**
	 * 击杀对象 → 目标清单 id：先按自身类简名精确匹配；未命中且该单位带 BOSS 标签时，
	 * 沿父类链向上找（覆盖 YogFist 的五种属性拳变体 → 合并计为 YogFist）。
	 * 只认 BOSS 标签（Property.BOSS，玩家 2026-11-04 修订口径）：
	 * MINIBOSS 次级BOSS、BOSS_MINION 召唤物（幼虫/仆从等）都在第一道门槛排除。
	 */
	private static String bossHunterId( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		if (!Char.hasProp( mob, Char.Property.BOSS )){
			return null;
		}
		Class<?> c = mob.getClass();
		while (c != null && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob.class.isAssignableFrom( c )){
			String n = c.getSimpleName();
			if (BOSS_HUNTER_TARGETS.contains( n )) return n;
			c = c.getSuperclass();
		}
		return null;
	}

	/**
	 * 成就「百战屠神」：英雄阵营击杀 BOSS 标签单位时调用（Mob.die 英雄击杀口径内）。
	 * 只统计目标清单内的 10 个 BOSS（不含事件BOSS/克苏鲁/次级BOSS）；
	 * 控制台作弊局 / 观察者局 / 词条挑战镜像分身不计数；跨局累积、按目标类去重。
	 */
	public static void countBossSlain( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 击杀 BOSS 不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (mob == null) return;
		//词条挑战镜像分裂分身不算（与「怪物潜能」同口径）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror( mob )) return;

		String bossId = bossHunterId( mob );
		if (bossId == null) return;

		loadGlobal();
		if (isUnlocked( Badge.BOSS_HUNTER )) return;

		if (bossesSlain.add( bossId )){
			saveNeeded = true;
			if (bossesSlain.containsAll( BOSS_HUNTER_TARGETS )){
				unlockBossHunter();
			}
		}
	}

	/** 「百战屠神」集齐 → 解锁徽章；奖励以「徽章真正解锁成功」为准（BUG 255 范式）。 */
	private static void unlockBossHunter(){
		displayBadge( Badge.BOSS_HUNTER );
		if (isUnlocked( Badge.BOSS_HUNTER )){
			MetaProgress.grantBossHunterRewardOnce();
		}
	}

	/** 成就「救世主」：完成一次围攻事件（跨局永久，由 MetaProgress 记录） */
	public static void validateSavior() {
		if (MetaProgress.siegeCompleted()) {
			displayBadge( Badge.SAVIOR );
		}
	}

	/** 成就「惊人词缀」：随身（背包/装备）存在一件 6 词缀且全部为红色（≥80%）的装备 */
	public static void validateAmazingAffix() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || isUnlocked( Badge.AMAZING_AFFIX )) {
			return;
		}
		for (Item item : Dungeon.hero.belongings) {
			if (item == null) {
				continue;
			}
			ArrayList<int[]> affixes = item.affixes();
			//6 条及以上即可（2026-10-27 玩家口径）：词条上限能开到 7，恰好 6 条的旧写法会把
			//7 条全红的装备排除在外，反而更难达成
			if (affixes == null || affixes.size() < 6) {
				continue;
			}
			boolean allRed = true;
			for (int[] a : affixes) {
				Affix affix = Affix.byId( a[0] );
				if (affix == null || affix.colorTag( a[1] ) != 'r') {
					allRed = false;
					break;
				}
			}
			if (allRed) {
				displayBadge( Badge.AMAZING_AFFIX );
				return;
			}
		}
	}

	/** 成就「精灵救世主」：围攻事件中所有友方单位全部存活（由 SiegeEventLevel 在胜利时传入） */
	public static void validateElfSavior( boolean allAlliesSurvived ) {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (allAlliesSurvived) {
			displayBadge( Badge.ELF_SAVIOR );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.ELF_SAVIOR )) {
				//奖励：下一局起生效（每层 3% 跟随单位 + 商店随机 1 件免费）
				MetaProgress.unlockSaviorReward();
			}
		}
	}

	/** 成就「新华字典」：开启词条挑战并通关（胜利结算时调用） */
	public static void validateXinhuaDict() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		displayBadge( Badge.XINHUA_DICT );
		//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
		if (isUnlocked( Badge.XINHUA_DICT )) {
			MetaProgress.unlockXinhuaDict();
			//奖励：一并解锁「词缀之剑」（D2：词缀之剑由新华字典成就解锁）
			MetaProgress.unlockWordSword();
		}
	}

	/** 成就「空手道」：本局空手近战击杀达 50 个敌方单位 */
	public static void validateKarate() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (Statistics.unarmedKills >= 50) {
			displayBadge( Badge.KARATE );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.KARATE )) {
				MetaProgress.unlockKarate();
			}
		}
	}

	/**
	 * 成就「我爱读书」：跨局累积使用（阅读）100 个卷轴。
	 * 由 Scroll.readAnimation 在「真实阅读」时调用（匿名法术、宗典复制等抑制路径不计数）。
	 * 达成后解锁「超级卷轴」（解锁后击杀天狗 20% 概率掉落，见 Tengu.die）。
	 */
	public static void countScrollRead() {
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 读卷轴不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.READING_LOVER )) {
			return;
		}
		scrollsReadCount++;
		saveNeeded = true;
		if (scrollsReadCount >= 100) {
			displayBadge( Badge.READING_LOVER );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.READING_LOVER )) {
				MetaProgress.unlockSuperScroll();
			}
		}
	}

	//==================== 成就「绝世天骄」「静秘花园」（2026-10-18 成就第六期）====================

	/**
	 * 成就「绝世天骄」：跨局累计选取 50 次传说天赋。
	 * 由 {@code Dungeon.grantLegendTalent} 在每次成功发放传说天赋时调用
	 * （层内三选一 / 花园额外选择 / 混沌召唤质变 / 福星奖励选择 都经该统一闸门）。
	 * 奖励：解锁后传说天赋选择窗每个天赋可刷新 2 次。
	 */
	public static void countLegendarySelected() {
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 的行为不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.PEERLESS_GENIUS )) {
			return;
		}
		legendarySelectedCount++;
		saveNeeded = true;
		if (legendarySelectedCount >= PEERLESS_GENIUS_TARGET) {
			displayBadge( Badge.PEERLESS_GENIUS );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.PEERLESS_GENIUS )) {
				MetaProgress.unlockPeerlessGenius();
			}
		}
	}

	/** 成就「绝世天骄」兜底重扫：计数已达标（含旧档）但徽章尚未解锁时补发（幂等）。 */
	public static void recheckPeerlessGenius() {
		loadGlobal();
		if (isUnlocked( Badge.PEERLESS_GENIUS )) {
			return;
		}
		if (legendarySelectedCount >= PEERLESS_GENIUS_TARGET) {
			displayBadge( Badge.PEERLESS_GENIUS );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.PEERLESS_GENIUS )) {
				MetaProgress.unlockPeerlessGenius();
			}
		}
	}

	/**
	 * 成就「静秘花园」：花园领悟池（GARDEN_POOL）里的天赋全部解锁。
	 * 奖励「开局第 1 层额外一次传说天赋选择」由 {@code MetaProgress.allGardenTalentsUnlocked()}
	 * 直接驱动（已实装），本方法只负责解锁徽章本身。
	 * 由 GardenScene 解锁天赋时调用；saveGlobal 亦有兜底重扫。
	 */
	public static void validateSecretGarden() {
		//观察者模式：AI 的行为不解锁成就（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.SECRET_GARDEN )) {
			return;
		}
		if (MetaProgress.allGardenTalentsUnlocked()) {
			displayBadge( Badge.SECRET_GARDEN );
		}
	}

	/** 成就「静秘花园」兜底重扫（同 validateSecretGarden，幂等）。 */
	public static void recheckSecretGarden() {
		validateSecretGarden();
	}

	/** 旧档补发：徽章已解锁但 meta 里的「绝世天骄」开关未置位时补齐（幂等）。 */
	public static void syncPeerlessGeniusUnlock() {
		loadGlobal();
		if (global.contains( Badge.PEERLESS_GENIUS ) || local.contains( Badge.PEERLESS_GENIUS )) {
			MetaProgress.unlockPeerlessGenius();
		}
	}

	//==================== 成就第二期（2026-10-05）====================

	/**
	 * 是否为「琉光卡」成就：这几枚的徽章框是琉光渐变 + 星闪，
	 * 界面上会以更高频率触发星闪（见 BadgesGrid / WndBadge）。
	 */
	public static boolean isLustreCard( Badge badge ){
		return badge == Badge.GOD_OF_ME || badge == Badge.FINAL_OVERLORD || badge == Badge.DUNGEON_KING;
	}

	/** 超级困难成就：达成时播放专属史诗音效。 */
	public static boolean isEpic( Badge badge ) {
		if (badge == null) {
			return false;
		}
		switch (badge) {
			case GODKING_DESCENT:
			case GRAVE_ROBBER:
			case KING_DESCENDANT:
			case HUNDRED_AFFIX:
			case LAST_STAND:
			case GOD_OF_ME:
			case FINAL_OVERLORD:
			case DUNGEON_KING:
			case BOSS_HUNTER:
				return true;
			default:
				return false;
		}
	}

	/** 成就「神王降临」：一局内神王之剑进阶到第 5 阶（炽天使之剑）。奖励：用神王之剑击杀 BOSS 自动升阶。 */
	public static void validateGodkingDescent() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (isUnlocked( Badge.GODKING_DESCENT )) {
			return;
		}
		displayBadge( Badge.GODKING_DESCENT );
		//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
		if (isUnlocked( Badge.GODKING_DESCENT )) {
			MetaProgress.unlockGodkingDescent();
		}
	}

	/**
	 * 「神王降临」兜底重扫：不依赖"升级套件把剑升到 5 阶"那一瞬间的事件触发，
	 * 直接按状态判定（背包/装备栏里存在 5 阶神王之剑）→ 解锁。
	 * 覆盖两种情况：1) 剑以别的方式变成 5 阶；2) 解锁后没来得及落盘，重开存档时剑还是 5 阶，
	 * 但 4→5 的那一刻已经过去，事件触发永远不会再来（这是玩家反馈"拿到炽天使之剑却没成就"的成因）。
	 */
	public static void recheckGodkingSword() {
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) {
			return;
		}
		loadGlobal();
		if (isUnlocked( Badge.GODKING_DESCENT )) {
			return;
		}
		for (Item item : Dungeon.hero.belongings) {
			if (item instanceof GodKingSword && ((GodKingSword) item).form >= GodKingSword.MAX_FORM) {
				validateGodkingDescent();
				return;
			}
		}
	}

	/** 成就「挖坟掘墓」：与墓碑互动一次（跨局累计）。 */
	public static void countTombstone() {
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 翻墓碑不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.GRAVE_ROBBER )) {
			return;
		}
		tombstonesDug++;
		saveNeeded = true;
		checkGraveRobber();
	}

	/** 成就「挖坟掘墓」：与土堆互动一次（跨局累计）。 */
	public static void countDirtMound() {
		//控制台作弊局：行为不计入累积型成就
		if (Dungeon.consoleCheated) return;
		//观察者模式：AI 挖土堆不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.GRAVE_ROBBER )) {
			return;
		}
		dirtMoundsDug++;
		saveNeeded = true;
		checkGraveRobber();
	}

	/** 墓碑与土堆互动次数均达标 → 解锁「挖坟掘墓」。奖励：坟墓与土堆各多 roll 一次奖励。 */
	private static void checkGraveRobber() {
		if (tombstonesDug >= GRAVE_ROBBER_TARGET && dirtMoundsDug >= GRAVE_ROBBER_TARGET) {
			displayBadge( Badge.GRAVE_ROBBER );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.GRAVE_ROBBER )) {
				MetaProgress.unlockGraveRobber();
			}
		}
	}

	/** 成就「王的后代」：通关时拥有满级宠物史莱姆（等级 ≥ MAX_LEVEL；存活或待复活记忆均可）。 */
	public static void validateKingDescendant() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (Dungeon.hero == null) {
			return;
		}
		int petLevel = 0;
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetSlime && ch.isAlive()) {
				petLevel = Math.max( petLevel, ((PetSlime) ch).petLevel );
			}
		}
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem != null && mem.owned) {
			petLevel = Math.max( petLevel, mem.level );
		}
		if (petLevel >= PetSlime.MAX_LEVEL) {
			displayBadge( Badge.KING_DESCENDANT );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.KING_DESCENDANT )) {
				MetaProgress.unlockKingDescendant();
			}
		}
	}

	/** 成就「极限反击」：仅剩 1 滴血时击杀 BOSS（无解锁效果，仅记录）。 */
	public static void validateLastStand() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) {
			return;
		}
		if (Dungeon.hero.HP == 1) {
			displayBadge( Badge.LAST_STAND );
		}
	}

	/**
	 * 成就「百词斩」：词条挑战通关时，持有物（背包 + 装备栏）合计携带
	 * 至少 42 种不同词条类型即达成。
	 * 奖励：词条默认上限 6（神器 4），神秘商人改为解锁第 7（神器 5）。
	 */
	public static void validateHundredAffix() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		if (Dungeon.hero == null) {
			return;
		}

		EnumSet<Affix> have = EnumSet.noneOf( Affix.class );
		for (Item item : Dungeon.hero.belongings) {
			if (item == null) {
				continue;
			}
			ArrayList<int[]> affixes = item.affixes();
			if (affixes == null) {
				continue;
			}
			for (int[] a : affixes) {
				Affix affix = Affix.byId( a[0] );
				if (affix != null) {
					have.add( affix );
				}
			}
		}

		if (have.size() >= 42) {
			displayBadge( Badge.HUNDRED_AFFIX );
			//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
			if (isUnlocked( Badge.HUNDRED_AFFIX )) {
				MetaProgress.unlockHundredAffix();
			}
		}
	}

	//==================== 成就第三期（观察者防守模式，2026-10-12）====================
	//玩家口径：观察者模式下 AI 做的行为不解锁普通成就；这 5 个专属成就正常解锁。
	//「玩家部署」口径：玩家放的怪（Mob.playerPlaced）与玩家放的陷阱（Trap.playerLaid，含其挂的 DOT）。
	//5 个成就的判定现场全部在 SpectatorMode（受伤追踪 / 终局结算），这里只做「记账 + 发奖励」。

	/** 成就「顶级指挥官」：观察者模式下用怪物击杀 AI 玩家（AI 最后一击来自玩家放置的怪物）。 */
	public static void validateSpectatorCommander() {
		displayBadge( Badge.SPECTATOR_COMMANDER );
	}

	/** 成就「超绝战损」：观察者模式一层之内对 AI 累计造成 40 点战损（换层清零）。 */
	public static void validateMassiveDamage() {
		displayBadge( Badge.MASSIVE_DAMAGE );
	}

	/** 成就「速战速决」：观察者模式前 5 层内击杀 AI。解锁：放置的怪生成时 50% 概率速度 2 回合。 */
	public static void validateSpeedyVictory() {
		//对齐 validateMonsterMaster 的写法（BUG 255 修复）：奖励发放必须绑定「徽章真正解锁成功」。
		//displayBadge/unlock 在作弊局、自定义种子局会早退 —— 原先无条件 unlockSpeedyVictory()
		//会造成「徽章没亮、奖励照发」，与「作弊局不解锁任何成就」的设定不一致。
		if (Dungeon.consoleCheated) return;
		loadGlobal();
		if (isUnlocked( Badge.SPEEDY_VICTORY )) return;
		displayBadge( Badge.SPEEDY_VICTORY );
		if (isUnlocked( Badge.SPEEDY_VICTORY )) {
			MetaProgress.unlockSpeedyVictory();
		}
	}

	/** 成就「陷阱大师」：观察者模式只用陷阱赢得胜利。解锁：强化飞镖陷阱、毒镖陷阱（仅成就解锁）。 */
	public static void validateTrapMaster() {
		//同 validateSpeedyVictory：奖励发放必须以「徽章真正解锁」为准（BUG 255 修复）
		if (Dungeon.consoleCheated) return;
		loadGlobal();
		if (isUnlocked( Badge.TRAP_MASTER )) return;
		displayBadge( Badge.TRAP_MASTER );
		if (isUnlocked( Badge.TRAP_MASTER )) {
			MetaProgress.unlockTrapMaster();
		}
	}

	/**
	 * 成就「怪物大师」：观察者模式仅用怪物通关。解锁：1 个金宝箱（不重复获得）。
	 * 返回本次是否「真正第一次解锁」——调用方（SpectatorMode.grantMonsterMasterChest）据此发放金宝箱；
	 * 金宝箱的「已发放」标记由 SpectatorMode 侧写 MetaProgress（不在这里写，两件事分开）。
	 */
	public static boolean validateMonsterMaster() {
		if (Dungeon.consoleCheated) return false;
		loadGlobal();
		if (isUnlocked( Badge.MONSTER_MASTER )) return false;
		displayBadge( Badge.MONSTER_MASTER );
		return isUnlocked( Badge.MONSTER_MASTER );   //displayBadge → unlock 真正写入了才算解锁成功
	}

	//==================== 成就第四期（2026-10-12）====================

	/**
	 * 成就「大道至简」：通关（{@link Dungeon#win}）时本局从未获得过任何传说天赋。
	 * 判据 = {@code Dungeon.legendTalentChosen == false}（选择/花园领悟/变化质变都会置 true，
	 * 中途获得后再用混沌召唤移除也不会回落 → 只要"获得过"就算失败）。
	 * 解锁：罡气护符饰品（进入饰品池，仅炼金/嬗变等饰品产出途径）。
	 */
	public static void validateGreatSimplicity() {
		//观察者模式：AI 的行为不解锁成就、也不发奖励
		if (spectatorBlocked()) return;
		if (Dungeon.consoleCheated) return;
		loadGlobal();
		if (isUnlocked( Badge.GREAT_SIMPLICITY )) return;
		if (Dungeon.legendTalentChosen) return;   //获得过任何传说天赋 → 不达标
		displayBadge( Badge.GREAT_SIMPLICITY );
		//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
		if (isUnlocked( Badge.GREAT_SIMPLICITY )) {
			MetaProgress.unlockGasTalisman();
		}
	}

	/**
	 * 成就「大富翁」：营地金币达到 10 万（进营地时判定；个别一次解锁，花掉不清除）。
	 */
	public static void validateRichMan() {
		//观察者模式：AI 的行为不解锁成就
		if (spectatorBlocked()) return;
		loadGlobal();
		if (isUnlocked( Badge.RICH_MAN )) return;
		if (MetaProgress.bankedGold() < 100000) return;
		displayBadge( Badge.RICH_MAN );
	}

	/**
	 * 成就解锁提示：返回该成就解锁的物品/效果清单（供成就弹窗 WndBadge 在描述下方显示）。
	 * 前缀/分隔符与效果型条目走 misc 文案；物品类走物品自身 name（自动本地化）。无解锁内容返回 null。
	 */
	public static String unlockInfo( Badge badge ) {
		if (badge == null) {
			return null;
		}
		String prefix = Messages.get( Badges.class, "unlock_prefix" );
		String sep = Messages.get( Badges.class, "unlock_sep" );
		switch (badge) {
			case KARATE:
				return prefix + Messages.get( KarateRobe.class, "name" ) + sep + Messages.get( TaekwondoRobe.class, "name" );
			case XINHUA_DICT:
				return prefix + Messages.get( WordSword.class, "name" ) + sep + Messages.get( XinhuaDictionary.class, "name" );
			case SAVIOR:
				return prefix + Messages.get( Badges.class, "unlock_savior" );
			case ELF_SAVIOR:
				return prefix + Messages.get( Badges.class, "unlock_elf_savior" );
			case ALL_BAGS_BOUGHT:
				return prefix + Messages.get( Badges.class, "unlock_backpacker" );
			case READING_LOVER:
				return prefix + Messages.get( SuperScroll.class, "name" );
			case GODKING_DESCENT:
				return prefix + Messages.get( Badges.class, "unlock_godking" );
			case GRAVE_ROBBER:
				return prefix + Messages.get( Badges.class, "unlock_grave" );
			case KING_DESCENDANT:
				return prefix + Messages.get( Badges.class, "unlock_king" );
			case HUNDRED_AFFIX:
				return prefix + Messages.get( Badges.class, "unlock_hundred" );
			case SWORD_COLLECTOR:
				return prefix + Messages.get( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag.class, "name" );
			case SPEEDY_VICTORY:
				return prefix + Messages.get( Badges.class, "unlock_speedy" );
			case TRAP_MASTER:
				return prefix + Messages.get( Badges.class, "unlock_trap_master" );
			case MONSTER_MASTER:
				return prefix + Messages.get( Badges.class, "unlock_monster_master" );
			case GREAT_SIMPLICITY:
				return prefix + Messages.get( com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman.class, "name" );
			case MONSTER_KING:
				return prefix + Messages.get( Badges.class, "unlock_monster_king" );
			case MONSTER_POTENTIAL:
				return prefix + Messages.get( Badges.class, "unlock_monster_potential" );
			case FORGET_WORD:
				return prefix + Messages.get( Badges.class, "unlock_forget_word" );
			case PEERLESS_GENIUS:
				return prefix + Messages.get( Badges.class, "unlock_peerless_genius" );
			case SECRET_GARDEN:
				return prefix + Messages.get( Badges.class, "unlock_secret_garden" );
			case FINAL_OVERLORD:
				return prefix + Messages.get( Badges.class, "unlock_final_overlord" );
			case DUNGEON_KING:
				return prefix + Messages.get( Badges.class, "unlock_dungeon_king" );
			case BOSS_HUNTER:
				return prefix + Messages.get( Badges.class, "unlock_boss_hunter" );
			case LUST_IS_VOID:
				return prefix + Messages.get( Badges.class, "unlock_lust_is_void" );
			case BEYOND_HEAVEN:
				return prefix + Messages.get( Badges.class, "unlock_beyond_heaven" );
			default:
				return null;
		}
	}

	public static void validateMonstersSlain() {
		Badge badge = null;
		
		if (!local.contains( Badge.MONSTERS_SLAIN_1 ) && Statistics.enemiesSlain >= 10) {
			badge = Badge.MONSTERS_SLAIN_1;
			local.add( badge );
		}
		if (!local.contains( Badge.MONSTERS_SLAIN_2 ) && Statistics.enemiesSlain >= 50) {
			if (badge != null) unlock(badge);
			badge = Badge.MONSTERS_SLAIN_2;
			local.add( badge );
		}
		if (!local.contains( Badge.MONSTERS_SLAIN_3 ) && Statistics.enemiesSlain >= 100) {
			if (badge != null) unlock(badge);
			badge = Badge.MONSTERS_SLAIN_3;
			local.add( badge );
		}
		if (!local.contains( Badge.MONSTERS_SLAIN_4 ) && Statistics.enemiesSlain >= 250) {
			if (badge != null) unlock(badge);
			badge = Badge.MONSTERS_SLAIN_4;
			local.add( badge );
		}
		if (!local.contains( Badge.MONSTERS_SLAIN_5 ) && Statistics.enemiesSlain >= 500) {
			if (badge != null) unlock(badge);
			badge = Badge.MONSTERS_SLAIN_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateGoldCollected() {
		Badge badge = null;
		
		if (!local.contains( Badge.GOLD_COLLECTED_1 ) && Statistics.goldCollected >= 250) {
			badge = Badge.GOLD_COLLECTED_1;
			local.add( badge );
		}
		if (!local.contains( Badge.GOLD_COLLECTED_2 ) && Statistics.goldCollected >= 1000) {
			if (badge != null) unlock(badge);
			badge = Badge.GOLD_COLLECTED_2;
			local.add( badge );
		}
		if (!local.contains( Badge.GOLD_COLLECTED_3 ) && Statistics.goldCollected >= 2500) {
			if (badge != null) unlock(badge);
			badge = Badge.GOLD_COLLECTED_3;
			local.add( badge );
		}
		if (!local.contains( Badge.GOLD_COLLECTED_4 ) && Statistics.goldCollected >= 7500) {
			if (badge != null) unlock(badge);
			badge = Badge.GOLD_COLLECTED_4;
			local.add( badge );
		}
		if (!local.contains( Badge.GOLD_COLLECTED_5 ) && Statistics.goldCollected >= 15_000) {
			if (badge != null) unlock(badge);
			badge = Badge.GOLD_COLLECTED_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateLevelReached() {
		Badge badge = null;
		
		if (!local.contains( Badge.LEVEL_REACHED_1 ) && Dungeon.hero.lvl >= 6) {
			badge = Badge.LEVEL_REACHED_1;
			local.add( badge );
		}
		if (!local.contains( Badge.LEVEL_REACHED_2 ) && Dungeon.hero.lvl >= 12) {
			if (badge != null) unlock(badge);
			badge = Badge.LEVEL_REACHED_2;
			local.add( badge );
		}
		if (!local.contains( Badge.LEVEL_REACHED_3 ) && Dungeon.hero.lvl >= 18) {
			if (badge != null) unlock(badge);
			badge = Badge.LEVEL_REACHED_3;
			local.add( badge );
		}
		if (!local.contains( Badge.LEVEL_REACHED_4 ) && Dungeon.hero.lvl >= 24) {
			if (badge != null) unlock(badge);
			badge = Badge.LEVEL_REACHED_4;
			local.add( badge );
		}
		if (!local.contains( Badge.LEVEL_REACHED_5 ) && Dungeon.hero.lvl >= 30) {
			if (badge != null) unlock(badge);
			badge = Badge.LEVEL_REACHED_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateStrengthAttained() {
		Badge badge = null;
		
		if (!local.contains( Badge.STRENGTH_ATTAINED_1 ) && Dungeon.hero.STR >= 12) {
			badge = Badge.STRENGTH_ATTAINED_1;
			local.add( badge );
		}
		if (!local.contains( Badge.STRENGTH_ATTAINED_2 ) && Dungeon.hero.STR >= 14) {
			if (badge != null) unlock(badge);
			badge = Badge.STRENGTH_ATTAINED_2;
			local.add( badge );
		}
		if (!local.contains( Badge.STRENGTH_ATTAINED_3 ) && Dungeon.hero.STR >= 16) {
			if (badge != null) unlock(badge);
			badge = Badge.STRENGTH_ATTAINED_3;
			local.add( badge );
		}
		if (!local.contains( Badge.STRENGTH_ATTAINED_4 ) && Dungeon.hero.STR >= 18) {
			if (badge != null) unlock(badge);
			badge = Badge.STRENGTH_ATTAINED_4;
			local.add( badge );
		}
		if (!local.contains( Badge.STRENGTH_ATTAINED_5 ) && Dungeon.hero.STR >= 20) {
			if (badge != null) unlock(badge);
			badge = Badge.STRENGTH_ATTAINED_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateFoodEaten() {
		Badge badge = null;
		
		if (!local.contains( Badge.FOOD_EATEN_1 ) && Statistics.foodEaten >= 10) {
			badge = Badge.FOOD_EATEN_1;
			local.add( badge );
		}
		if (!local.contains( Badge.FOOD_EATEN_2 ) && Statistics.foodEaten >= 20) {
			if (badge != null) unlock(badge);
			badge = Badge.FOOD_EATEN_2;
			local.add( badge );
		}
		if (!local.contains( Badge.FOOD_EATEN_3 ) && Statistics.foodEaten >= 30) {
			if (badge != null) unlock(badge);
			badge = Badge.FOOD_EATEN_3;
			local.add( badge );
		}
		if (!local.contains( Badge.FOOD_EATEN_4 ) && Statistics.foodEaten >= 40) {
			if (badge != null) unlock(badge);
			badge = Badge.FOOD_EATEN_4;
			local.add( badge );
		}
		if (!local.contains( Badge.FOOD_EATEN_5 ) && Statistics.foodEaten >= 50) {
			if (badge != null) unlock(badge);
			badge = Badge.FOOD_EATEN_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateItemsCrafted() {
		Badge badge = null;
		
		if (!local.contains( Badge.ITEMS_CRAFTED_1 ) && Statistics.itemsCrafted >= 3) {
			badge = Badge.ITEMS_CRAFTED_1;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEMS_CRAFTED_2 ) && Statistics.itemsCrafted >= 8) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEMS_CRAFTED_2;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEMS_CRAFTED_3 ) && Statistics.itemsCrafted >= 15) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEMS_CRAFTED_3;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEMS_CRAFTED_4 ) && Statistics.itemsCrafted >= 24) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEMS_CRAFTED_4;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEMS_CRAFTED_5 ) && Statistics.itemsCrafted >= 35) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEMS_CRAFTED_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}

	public static void validateHazardAssists() {
		if (!local.contains( Badge.ENEMY_HAZARDS ) && Statistics.hazardAssistedKills >= 10) {
			local.add( Badge.ENEMY_HAZARDS );
			displayBadge( Badge.ENEMY_HAZARDS );
		}
	}
	
	public static void validatePiranhasKilled() {
		Badge badge = null;
		
		if (!local.contains( Badge.PIRANHAS ) && Statistics.piranhasKilled >= 6) {
			badge = Badge.PIRANHAS;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateItemLevelAquired( Item item ) {
		
		// This method should be called:
		// 1) When an item is obtained (Item.collect)
		// 2) When an item is upgraded (ScrollOfUpgrade, ScrollOfWeaponUpgrade, ShortSword, WandOfMagicMissile)
		// 3) When an item is identified

		// Note that artifacts should never trigger this badge as they are alternatively upgraded
		if (!item.levelKnown || item instanceof Artifact) {
			return;
		}

		if (item instanceof MeleeWeapon){
			validateDuelistUnlock();
		}
		
		Badge badge = null;
		if (!local.contains( Badge.ITEM_LEVEL_1 ) && item.level() >= 3) {
			badge = Badge.ITEM_LEVEL_1;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEM_LEVEL_2 ) && item.level() >= 6) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEM_LEVEL_2;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEM_LEVEL_3 ) && item.level() >= 9) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEM_LEVEL_3;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEM_LEVEL_4 ) && item.level() >= 12) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEM_LEVEL_4;
			local.add( badge );
		}
		if (!local.contains( Badge.ITEM_LEVEL_5 ) && item.level() >= 15) {
			if (badge != null) unlock(badge);
			badge = Badge.ITEM_LEVEL_5;
			local.add( badge );
		}
		
		displayBadge( badge );
	}
	
	public static void validateAllBagsBought( Item bag ) {
		//观察者模式：AI 的行为不解锁成就、也不发奖励（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		
		Badge badge = null;
		if (bag instanceof VelvetPouch) {
			badge = Badge.BAG_BOUGHT_VELVET_POUCH;
		} else if (bag instanceof ScrollHolder) {
			badge = Badge.BAG_BOUGHT_SCROLL_HOLDER;
		} else if (bag instanceof PotionBandolier) {
			badge = Badge.BAG_BOUGHT_POTION_BANDOLIER;
		} else if (bag instanceof MagicalHolster) {
			badge = Badge.BAG_BOUGHT_MAGICAL_HOLSTER;
		}
		
		if (badge != null) {
			
			local.add( badge );
			
			if (!local.contains( Badge.ALL_BAGS_BOUGHT ) &&
				local.contains( Badge.BAG_BOUGHT_VELVET_POUCH ) &&
				local.contains( Badge.BAG_BOUGHT_SCROLL_HOLDER ) &&
				local.contains( Badge.BAG_BOUGHT_POTION_BANDOLIER ) &&
				local.contains( Badge.BAG_BOUGHT_MAGICAL_HOLSTER )) {
						
					badge = Badge.ALL_BAGS_BOUGHT;
					local.add( badge );
					displayBadge( badge );
					//奖励发放以「徽章真正解锁成功」为准（BUG 255 范式）：种子局/作弊局 displayBadge 早退时不发奖励
					if (isUnlocked( Badge.ALL_BAGS_BOUGHT )) {
						//成就「背包客」：解锁后主背包与所有已获得背包容量 +1 排（跨局永久）
						MetaProgress.unlockBackpacker();
					}
			}
		}
	}

	//several badges all tie into catalog completion
	public static void validateCatalogBadges(){

		int totalSeen = 0;
		int totalThings = 0;

		for (Catalog cat : Catalog.values()){
			totalSeen += cat.totalSeen();
			totalThings += cat.totalItems();
		}

		for (Bestiary cat : Bestiary.values()){
			totalSeen += cat.totalSeen();
			totalThings += cat.totalEntities();
		}

		for (Document doc : Document.values()){
			if (!doc.isLoreDoc()) {
				for (String page : doc.pageNames()){
					if (doc.isPageFound(page)) totalSeen++;
					totalThings++;
				}
			}
		}

		//overall unlock badges
		Badge badge = null;
		if (totalSeen >= 40) {
			badge = Badge.RESEARCHER_1;
		}
		if (totalSeen >= 80) {
			unlock(badge);
			badge = Badge.RESEARCHER_2;
		}
		if (totalSeen >= 160) {
			unlock(badge);
			badge = Badge.RESEARCHER_3;
		}
		if (totalSeen >= 320) {
			unlock(badge);
			badge = Badge.RESEARCHER_4;
		}
		if (totalSeen == totalThings) {
			unlock(badge);
			badge = Badge.RESEARCHER_5;
		}
		displayBadge( badge );

		//specific task badges

		boolean qualified = true;
		for (Catalog cat : Catalog.equipmentCatalogs) {
			if (cat != Catalog.ENCHANTMENTS && cat != Catalog.GLYPHS) {
				if (cat.totalSeen() == 0) {
					qualified = false;
					break;
				}
			}
		}
		if (qualified) {
			displayBadge(Badge.CATALOG_ONE_EQUIPMENT);
		}

		//doesn't actually use catalogs, but triggers at the same time effectively
		if (!local.contains(Badge.CATALOG_POTIONS_SCROLLS)
				&& Potion.allKnown() && Scroll.allKnown()
				&& Dungeon.hero != null && Dungeon.hero.isAlive()){
			local.add(Badge.CATALOG_POTIONS_SCROLLS);
			displayBadge(Badge.CATALOG_POTIONS_SCROLLS);
		}

		if (Bestiary.RARE.totalSeen() >= 10){
			displayBadge(Badge.ALL_RARE_ENEMIES);
		}

		if (Document.HALLS_KING.isPageRead(Document.KING_ATTRITION)){
			displayBadge(Badge.RODNEY);
		}

	}
	
	/** 2026-10-25 魅力系统：被「榨干」5 层的 15% 最大生命惩罚致死（安卡复活不算）。 */
	public static void validateDrainedDeath() {
		Badge badge = Badge.DRAINED_DEATH;
		local.add( badge );
		displayBadge( badge );
	}

	public static void validateDeathFromFire() {
		Badge badge = Badge.DEATH_FROM_FIRE;
		local.add( badge );
		displayBadge( badge );
		
		validateDeathFromAll();
	}
	
	public static void validateDeathFromPoison() {
		Badge badge = Badge.DEATH_FROM_POISON;
		local.add( badge );
		displayBadge( badge );
		
		validateDeathFromAll();
	}
	
	public static void validateDeathFromGas() {
		Badge badge = Badge.DEATH_FROM_GAS;
		local.add( badge );
		displayBadge( badge );
		
		validateDeathFromAll();
	}
	
	public static void validateDeathFromHunger() {
		Badge badge = Badge.DEATH_FROM_HUNGER;
		local.add( badge );
		displayBadge( badge );
		
		validateDeathFromAll();
	}

	public static void validateDeathFromFalling() {
		Badge badge = Badge.DEATH_FROM_FALLING;
		local.add( badge );
		displayBadge( badge );

		validateDeathFromAll();
	}

	public static void validateDeathFromEnemyMagic() {
		Badge badge = Badge.DEATH_FROM_ENEMY_MAGIC;
		local.add( badge );
		displayBadge( badge );

		validateDeathFromAll();
	}
	
	public static void validateDeathFromFriendlyMagic() {
		Badge badge = Badge.DEATH_FROM_FRIENDLY_MAGIC;
		local.add( badge );
		displayBadge( badge );

		validateDeathFromAll();
	}

	public static void validateDeathFromSacrifice() {
		Badge badge = Badge.DEATH_FROM_SACRIFICE;
		local.add( badge );
		displayBadge( badge );

		validateDeathFromAll();
	}

	public static void validateDeathFromGrimOrDisintTrap() {
		Badge badge = Badge.DEATH_FROM_GRIM_TRAP;
		local.add( badge );
		displayBadge( badge );

		validateDeathFromAll();
	}
	
	private static void validateDeathFromAll() {
		if (isUnlocked( Badge.DEATH_FROM_FIRE ) &&
				isUnlocked( Badge.DEATH_FROM_POISON ) &&
				isUnlocked( Badge.DEATH_FROM_GAS ) &&
				isUnlocked( Badge.DEATH_FROM_HUNGER) &&
				isUnlocked( Badge.DEATH_FROM_FALLING) &&
				isUnlocked( Badge.DEATH_FROM_ENEMY_MAGIC) &&
				isUnlocked( Badge.DEATH_FROM_FRIENDLY_MAGIC) &&
				isUnlocked( Badge.DEATH_FROM_SACRIFICE) &&
				isUnlocked( Badge.DEATH_FROM_GRIM_TRAP)) {

			Badge badge = Badge.DEATH_FROM_ALL;
			if (!isUnlocked( badge )) {
				displayBadge( badge );
			}
		}
	}

	private static LinkedHashMap<HeroClass, Badge> firstBossClassBadges = new LinkedHashMap<>();
	static {
		firstBossClassBadges.put(HeroClass.WARRIOR, Badge.BOSS_SLAIN_1_WARRIOR);
		firstBossClassBadges.put(HeroClass.MAGE, Badge.BOSS_SLAIN_1_MAGE);
		firstBossClassBadges.put(HeroClass.ROGUE, Badge.BOSS_SLAIN_1_ROGUE);
		firstBossClassBadges.put(HeroClass.HUNTRESS, Badge.BOSS_SLAIN_1_HUNTRESS);
		firstBossClassBadges.put(HeroClass.DUELIST, Badge.BOSS_SLAIN_1_DUELIST);
		firstBossClassBadges.put(HeroClass.CLERIC, Badge.BOSS_SLAIN_1_CLERIC);
		//自定义职业（本 mod 新增）：一层BOSS击杀隐藏跟踪徽章
		firstBossClassBadges.put(HeroClass.STRONGMAN, Badge.BOSS_SLAIN_1_STRONGMAN);
		firstBossClassBadges.put(HeroClass.NECROMANCER, Badge.BOSS_SLAIN_1_NECROMANCER);
		firstBossClassBadges.put(HeroClass.ZEALOT, Badge.BOSS_SLAIN_1_ZEALOT);
		firstBossClassBadges.put(HeroClass.ELEMENTAL_ELF, Badge.BOSS_SLAIN_1_ELEMENTAL_ELF);
	}

	private static LinkedHashMap<HeroClass, Badge> victoryClassBadges = new LinkedHashMap<>();
	static {
		victoryClassBadges.put(HeroClass.WARRIOR, Badge.VICTORY_WARRIOR);
		victoryClassBadges.put(HeroClass.MAGE, Badge.VICTORY_MAGE);
		victoryClassBadges.put(HeroClass.ROGUE, Badge.VICTORY_ROGUE);
		victoryClassBadges.put(HeroClass.HUNTRESS, Badge.VICTORY_HUNTRESS);
		victoryClassBadges.put(HeroClass.DUELIST, Badge.VICTORY_DUELIST);
		victoryClassBadges.put(HeroClass.CLERIC, Badge.VICTORY_CLERIC);
		//自定义职业（本 mod 新增）：通关隐藏跟踪徽章
		victoryClassBadges.put(HeroClass.STRONGMAN, Badge.VICTORY_STRONGMAN);
		victoryClassBadges.put(HeroClass.NECROMANCER, Badge.VICTORY_NECROMANCER);
		victoryClassBadges.put(HeroClass.ZEALOT, Badge.VICTORY_ZEALOT);
		victoryClassBadges.put(HeroClass.ELEMENTAL_ELF, Badge.VICTORY_ELEMENTAL_ELF);
	}

	private static LinkedHashMap<HeroSubClass, Badge> thirdBossSubclassBadges = new LinkedHashMap<>();
	static {
		thirdBossSubclassBadges.put(HeroSubClass.BERSERKER, Badge.BOSS_SLAIN_3_BERSERKER);
		thirdBossSubclassBadges.put(HeroSubClass.GLADIATOR, Badge.BOSS_SLAIN_3_GLADIATOR);
		thirdBossSubclassBadges.put(HeroSubClass.BATTLEMAGE, Badge.BOSS_SLAIN_3_BATTLEMAGE);
		thirdBossSubclassBadges.put(HeroSubClass.WARLOCK, Badge.BOSS_SLAIN_3_WARLOCK);
		thirdBossSubclassBadges.put(HeroSubClass.ASSASSIN, Badge.BOSS_SLAIN_3_ASSASSIN);
		thirdBossSubclassBadges.put(HeroSubClass.FREERUNNER, Badge.BOSS_SLAIN_3_FREERUNNER);
		thirdBossSubclassBadges.put(HeroSubClass.SNIPER, Badge.BOSS_SLAIN_3_SNIPER);
		thirdBossSubclassBadges.put(HeroSubClass.WARDEN, Badge.BOSS_SLAIN_3_WARDEN);
		thirdBossSubclassBadges.put(HeroSubClass.CHAMPION, Badge.BOSS_SLAIN_3_CHAMPION);
		thirdBossSubclassBadges.put(HeroSubClass.MONK, Badge.BOSS_SLAIN_3_MONK);
		thirdBossSubclassBadges.put(HeroSubClass.PRIEST, Badge.BOSS_SLAIN_3_PRIEST);
		thirdBossSubclassBadges.put(HeroSubClass.PALADIN, Badge.BOSS_SLAIN_3_PALADIN);
		//自定义子职业（本 mod 新增）：三层BOSS击杀隐藏跟踪徽章
		thirdBossSubclassBadges.put(HeroSubClass.ONE_PUNCH, Badge.BOSS_SLAIN_3_ONE_PUNCH);
		thirdBossSubclassBadges.put(HeroSubClass.BOXER, Badge.BOSS_SLAIN_3_BOXER);
		thirdBossSubclassBadges.put(HeroSubClass.SWORD_MASTER, Badge.BOSS_SLAIN_3_SWORD_MASTER);
		thirdBossSubclassBadges.put(HeroSubClass.NECROMANCER_WITCH, Badge.BOSS_SLAIN_3_NECROMANCER_WITCH);
		thirdBossSubclassBadges.put(HeroSubClass.NECROMANCER_VIKJA, Badge.BOSS_SLAIN_3_NECROMANCER_VIKJA);
		thirdBossSubclassBadges.put(HeroSubClass.TENGU, Badge.BOSS_SLAIN_3_TENGU);
		thirdBossSubclassBadges.put(HeroSubClass.BLOOD_MADMAN, Badge.BOSS_SLAIN_3_BLOOD_MADMAN);
		thirdBossSubclassBadges.put(HeroSubClass.WOOD_SPIRIT, Badge.BOSS_SLAIN_3_WOOD_SPIRIT);
		thirdBossSubclassBadges.put(HeroSubClass.ELEMENT_MASTER, Badge.BOSS_SLAIN_3_ELEMENT_MASTER);
		thirdBossSubclassBadges.put(HeroSubClass.RAGE_WARRIOR, Badge.BOSS_SLAIN_3_RAGE_WARRIOR);
	}
	
	public static void validateBossSlain() {
		//成就第二期：BOSS 击杀事件（与具体深度无关，务必在下方 switch/return 之前执行）
		validateLastStand();                 //极限反击：1 血击杀 BOSS
		validateForgetWord();                //过激忘词：第 5 层 BOSS 前装备栏全程无词条物品
		GodKingSword.onBossKilled();         //神王降临：解锁后用神王之剑击杀 BOSS 自动升阶

		//击杀 BOSS 带回遗物：与英雄职业/子职业无关，必须放在下方"职业专属徽章取不到就 return"之前，
		//否则自定义职业（大力士/亡灵/狂热/元素精灵）击杀 BOSS 时会漏发该徽章。
		if (Statistics.qualifiedForBossRemainsBadge && Dungeon.hero.belongings.getItem(RemainsItem.class) != null){
			local.add( Badge.BOSS_SLAIN_REMAINS );
			displayBadge( Badge.BOSS_SLAIN_REMAINS );
		}

		Badge badge = null;
		switch (Dungeon.depth) {
		case 5:
			badge = Badge.BOSS_SLAIN_1;
			break;
		case 10:
			badge = Badge.BOSS_SLAIN_2;
			break;
		case 15:
			badge = Badge.BOSS_SLAIN_3;
			break;
		case 20:
			badge = Badge.BOSS_SLAIN_4;
			break;
		}
		
		if (badge != null) {
			local.add( badge );
			displayBadge( badge );
			
			if (badge == Badge.BOSS_SLAIN_1) {
				Badge classBadge = firstBossClassBadges.get(Dungeon.hero.heroClass);
				//自定义职业也有对应隐藏跟踪徽章；取不到时不早退，保证「千面手」判定不依赖职业
				if (classBadge != null){
					local.add( classBadge );
					unlock(classBadge);
				}

				//千面手：任意职业击杀一层BOSS都会复核全职业进度（含自定义职业）
				boolean allUnlocked = true;
				for (Badge b : firstBossClassBadges.values()){
					if (!isUnlocked(b)){
						allUnlocked = false;
						break;
					}
				}
				if (allUnlocked) {
					Badge allBadge = Badge.BOSS_SLAIN_1_ALL_CLASSES;
					if (!isUnlocked( allBadge )) {
						displayBadge( allBadge );
					}
				}
			} else if (badge == Badge.BOSS_SLAIN_3) {

				Badge subBadge = thirdBossSubclassBadges.get(Dungeon.hero.subClass);
				//自定义子职业也有对应隐藏跟踪徽章；取不到（如未选子职业）时不早退，保证「万事通」判定不依赖子职业
				if (subBadge != null){
					local.add( subBadge );
					unlock(subBadge);
				}

				//万事通：任意子职业击杀三层BOSS都会复核全子职业进度（含自定义子职业）
				boolean allUnlocked = true;
				for (Badge b : thirdBossSubclassBadges.values()){
					if (!isUnlocked(b)){
						allUnlocked = false;
						break;
					}
				}
				if (allUnlocked) {
					Badge allBadge = Badge.BOSS_SLAIN_3_ALL_SUBCLASSES;
					if (!isUnlocked( allBadge )) {
						displayBadge( allBadge );
					}
				}
			}

		}
	}

	public static void validateBossChallengeCompleted(){
		Badge badge = null;
		switch (Dungeon.depth) {
			case 5:
				badge = Badge.BOSS_CHALLENGE_1;
				break;
			case 10:
				badge = Badge.BOSS_CHALLENGE_2;
				break;
			case 15:
				badge = Badge.BOSS_CHALLENGE_3;
				break;
			case 20:
				badge = Badge.BOSS_CHALLENGE_4;
				break;
			case 25:
				badge = Badge.BOSS_CHALLENGE_5;
				break;
		}

		if (badge != null) {
			local.add(badge);
			displayBadge(badge);
		}
	}
	
	// ==================== 自定义成就·成就解锁怪物形态（2026-10-14） ====================

	/** 主线 BOSS 类简名（成就「怪物潜能」的原版口径，同时是深度槽位数 5）。 */
	public static final String[] MOB_FORM_MAIN_BOSSES = { "Goo", "Tengu", "DM300", "DwarfKing", "YogDzewa" };

	/**
	 * 主线 BOSS → 深度槽位。成就按「槽位」计数：同一深度刷出原版还是替代 BOSS 都只算一次
	 * （2026-10-27 玩家口径：替代 BOSS 不再让进度卡住）。非主线 BOSS 返回 null。
	 */
	public static String mobFormBossSlot( String simpleName ){
		if (simpleName == null) return null;
		switch (simpleName){
			case "Goo":
			case "SuperGiantSlime":		//D5 有 50% 概率替代 Goo
			case "SnowMountainBigfoot":	//雪原局 D5
				return "D5";
			case "Tengu":
				return "D10";
			case "DM300":
			case "RZBBoss":				//D15 替代
				return "D15";
			case "DwarfKing":
			case "TimeLord":			//D20 替代
				return "D20";
			case "YogDzewa":
			case "HuYin":
				return "D25";
			default:
				return null;
		}
	}

	/**
	 * 变怪物挑战：击杀主线 BOSS 时调用（Mob.die 的"英雄阵营击杀"口径内）。
	 * 硬门槛：本挑战激活 && 非观察者模式（D14）；按 5 个深度槽位计入（替代 BOSS 同槽）；
	 * 跨局累积（MetaProgress）；集齐 5 个槽位后解锁成就「怪物潜能」。
	 */
	public static void onMobFormBossKilled( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		if (mob == null || !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			return;
		}
		//镜像分裂出来的分身不算（与同处 Mob.die 的 MobForm.onMobKilledByHero 同口径）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror( mob )){
			return;
		}
		if (spectatorBlocked()){
			return;	//观察者模式不计数
		}
		String slot = mobFormBossSlot( mob.getClass().getSimpleName() );
		if (slot == null){
			return;
		}
		MetaProgress.recordMobFormBossKill( slot );
		validateMonsterPotential();
	}

	/** 成就「怪物潜能」：集齐主线 5 BOSS 击杀（跨局）时解锁。 */
	public static void validateMonsterPotential(){
		if (spectatorBlocked()){
			return;
		}
		if (isUnlocked( Badge.MONSTER_POTENTIAL )){
			MetaProgress.unlockMonsterPotential();
			return;
		}
		if (MetaProgress.mobFormBossesSlain().size() >= MOB_FORM_MAIN_BOSSES.length){
			displayBadge( Badge.MONSTER_POTENTIAL );
			if (isUnlocked( Badge.MONSTER_POTENTIAL )){
				MetaProgress.unlockMonsterPotential();
			}
		}
	}

	/** 成就「怪物之王」：变怪物挑战通关时调用（validateVictory 内）。 */
	public static void validateMonsterKing(){
		if (spectatorBlocked()
				|| !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			return;
		}
		if (isUnlocked( Badge.MONSTER_KING )){
			MetaProgress.unlockMonsterKing();
			return;
		}
		displayBadge( Badge.MONSTER_KING );
		if (isUnlocked( Badge.MONSTER_KING )){
			MetaProgress.unlockMonsterKing();
		}
	}

	//==================== 成就「过激忘词」（2026-10-16）====================

	/**
	 * 标记本局「过激忘词」判定作废：装备栏出现（或已装备后被加上）带词条的物品。
	 * 打点见 Item.addAffix（已装备时被加词条）与 Talent.onItemEquipped（装备了已带词条的物品）。
	 */
	public static void markForgetWordDirty(){
		Statistics.forgetWordClean = false;
	}

	/**
	 * 成就「过激忘词」：**开启词条挑战**的前提下，从开局到击败第 5 层 BOSS（天狗）为止，
	 * 装备栏从未装备过任何带词条的物品。
	 * 奖励：解锁后每局开局，初始武器或护甲随机一件获得 1 条词条（女猎手随机到武器时改给弓）。
	 */
	public static void validateForgetWord(){
		//观察者模式：AI 的行为不解锁成就、也不发奖励
		if (spectatorBlocked()) return;
		//限定：词条挑战必须开启（否则本局根本不会出现词条物品，判定无意义）
		if (!Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE )) return;
		//仅第一阶段 BOSS（第 5 层）判定
		if (Dungeon.depth != 5) return;
		if (Statistics.forgetWordClean == false) return;
		displayBadge( Badge.FORGET_WORD );
		if (isUnlocked( Badge.FORGET_WORD )){
			MetaProgress.unlockForgetWord();
		}
	}

	public static void validateMastery() {
		Badge badge = null;
		switch (Dungeon.hero.heroClass) {
			case WARRIOR:
				badge = Badge.MASTERY_WARRIOR;
				break;
			case MAGE:
				badge = Badge.MASTERY_MAGE;
				break;
			case ROGUE:
				badge = Badge.MASTERY_ROGUE;
				break;
			case HUNTRESS:
				badge = Badge.MASTERY_HUNTRESS;
				break;
			case DUELIST:
				badge = Badge.MASTERY_DUELIST;
				break;
			case CLERIC:
				badge = Badge.MASTERY_CLERIC;
				break;
			case STRONGMAN:
				badge = Badge.MASTERY_STRONGMAN;
				break;
			case NECROMANCER:
				badge = Badge.MASTERY_NECROMANCER;
				break;
			case ZEALOT:
				badge = Badge.MASTERY_ZEALOT;
				break;
			case ELEMENTAL_ELF:
				badge = Badge.MASTERY_ELEMENTAL_ELF;
				break;
			case KNIGHT:
				badge = Badge.MASTERY_KNIGHT;
				break;
			case JIANXIAN:
				badge = Badge.MASTERY_JIANXIAN;
				break;
			case ENGINEER:
				badge = Badge.MASTERY_ENGINEER;
				break;
		}
		
		unlock(badge);
	}

	public static void validateRatmogrify(){
		unlock(Badge.FOUND_RATMOGRIFY);
	}
	
	public static void validateMageUnlock(){
		if (Statistics.upgradesUsed >= 1 && !isUnlocked(Badge.UNLOCK_MAGE)){
			displayBadge( Badge.UNLOCK_MAGE );
		}
	}
	
	public static void validateRogueUnlock(){
		if (Statistics.sneakAttacks >= 10 && !isUnlocked(Badge.UNLOCK_ROGUE)){
			displayBadge( Badge.UNLOCK_ROGUE );
		}
	}
	
	public static void validateHuntressUnlock(){
		if (Statistics.thrownAttacks >= 10 && !isUnlocked(Badge.UNLOCK_HUNTRESS)){
			displayBadge( Badge.UNLOCK_HUNTRESS );
		}
	}

	public static void validateDuelistUnlock(){
		if (!isUnlocked(Badge.UNLOCK_DUELIST) && Dungeon.hero != null
				// 机甲爪是变身临时装备，力量需求始终等于当前力量，不能用于解锁决斗家。
				&& !(Dungeon.hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MechaClaw)
				&& Dungeon.hero.belongings.weapon instanceof MeleeWeapon
				&& ((MeleeWeapon) Dungeon.hero.belongings.weapon).tier >= 2
				&& ((MeleeWeapon) Dungeon.hero.belongings.weapon).STRReq() <= Dungeon.hero.STR()){

			if (Dungeon.hero.belongings.weapon.isIdentified() &&
					((MeleeWeapon) Dungeon.hero.belongings.weapon).STRReq() <= Dungeon.hero.STR()) {
				displayBadge(Badge.UNLOCK_DUELIST);

			} else if (!Dungeon.hero.belongings.weapon.isIdentified() &&
					((MeleeWeapon) Dungeon.hero.belongings.weapon).STRReq(0) <= Dungeon.hero.STR()){
				displayBadge(Badge.UNLOCK_DUELIST);
			}
		}
	}

	public static void validateClericUnlock(){
		if (!isUnlocked(Badge.UNLOCK_CLERIC)){
			displayBadge( Badge.UNLOCK_CLERIC );
		}
	}

	//大力士解锁：跨局累计饮用5瓶力量药水
	public static void validateStrongmanUnlock(){
		//观察者模式：AI 喝药水不累计（玩家设定 2026-10-12）
		if (spectatorBlocked()) return;
		strongmanUnlockCount++;
		saveNeeded = true;
		if (strongmanUnlockCount >= 5 && !isUnlocked(Badge.UNLOCK_STRONGMAN)){
			displayBadge( Badge.UNLOCK_STRONGMAN );
		}
	}

	//亡灵术士解锁：单局内对一个单位身上同时具备≥3种不同负面效果
	public static void validateNecromancerUnlock(){
		if (!isUnlocked(Badge.UNLOCK_NECROMANCER)){
			displayBadge( Badge.UNLOCK_NECROMANCER );
		}
	}

	//狂热信徒解锁：击杀天狗（6F Boss Tengu）后永久解锁
	public static void validateZealotUnlock(){
		if (!isUnlocked(Badge.UNLOCK_ZEALOT)){
			displayBadge( Badge.UNLOCK_ZEALOT );
		}
	}

	//元素精灵解锁：完成围攻事件（跨局永久，与「救世主」成就同源）后永久解锁
	public static void validateElfUnlock(){
		if (!isUnlocked(Badge.UNLOCK_ELEMENTAL_ELF)){
			displayBadge( Badge.UNLOCK_ELEMENTAL_ELF );
		}
	}

	//骑士解锁：完成村民护送事件后永久解锁
	public static void validateKnightUnlock(){
		if (!isUnlocked(Badge.UNLOCK_KNIGHT)){
			displayBadge( Badge.UNLOCK_KNIGHT );
		}
	}

	//剑仙解锁：营地隐士处花费 3 护符购买后永久解锁
	//2026-11-01 修复「买完提示已解锁、重进又变回未解锁」：
	//营地购买是**局外**行为，不能走 displayBadge()/unlock() 那条带早退的通道 ——
	//那里的三道闸门（控制台作弊局 Dungeon.consoleCheated、自定义种子 Dungeon.customSeedText、
	//观察者模式）全是**上一局留下的运行态**，回到营地后并不会清空，
	//于是会出现「护符扣了 + 弹出已解锁提示，但徽章根本没点亮」。
	//这里直接点亮全局徽章并立即落盘，不再受那三个标记影响。
	public static void validateJianXianUnlock(){
		loadGlobal();
		if (!isUnlocked(Badge.UNLOCK_JIANXIAN)){
			global.add( Badge.UNLOCK_JIANXIAN );
			saveNeeded = true;
			applyBadgeEffects( Badge.UNLOCK_JIANXIAN );
			PixelScene.showBadge( Badge.UNLOCK_JIANXIAN );
		}
		//立刻写 badges.dat：不依赖切场景/切后台那次保存，杀进程也不会丢
		saveGlobal( true );
	}
	
	public static void validateMasteryCombo( int n ) {
		if (!local.contains( Badge.MASTERY_COMBO ) && n == 10) {
			Badge badge = Badge.MASTERY_COMBO;
			local.add( badge );
			displayBadge( badge );
		}
	}
	
	//==================== 克苏鲁终局成就（2026-10-27）====================

	/**
	 * 克苏鲁被击败时调用（仅第 30 层「已封印的 BOSS 战」，见 Cthulhu.die）。
	 * <ul>
	 *   <li>「我即是神」：击败克苏鲁；</li>
	 *   <li>「终焉霸神」：开启至少 12 个挑战（含 13 个全开）时击败克苏鲁，
	 *       奖励由 {@link #applyBadgeEffects} 在徽章真正解锁时派发（防作弊/种子局）。</li>
	 *   <li>「地牢之王」：开启至少 18 个挑战、且本局未开启传说天赋与超级饰品时击败克苏鲁，
	 *       奖励同上由 {@link #applyBadgeEffects} 派发（2026-11-04）。</li>
	 * </ul>
	 */
	public static void validateCthulhuSlain(){
		if (spectatorBlocked()) return;
		if (!isUnlocked( Badge.GOD_OF_ME )) {
			displayBadge( Badge.GOD_OF_ME );
		}
		//超级饰品总开关：正常模式击败克苏鲁即永久解锁（观察者模式已在上面拦截）
		MetaProgress.unlockSuperTrinkets();
		//皮肤D王座坐姿：记录本次击败克苏鲁的英雄职业（放在解锁之后，
		//让 skin_d_unlocked 与 skin_d_hero_class 在同一次落盘中写入）。
		//门槛与 unlock()/displayBadge() 一致：控制台作弊局、种子局不记录，避免改写王座。
		if (!Dungeon.consoleCheated && Dungeon.customSeedText.isEmpty() && Dungeon.hero != null){
			MetaProgress.recordCthulhuHero( Dungeon.hero.heroClass );
		}
		if (Challenges.activeChallenges() >= 12 && !isUnlocked( Badge.FINAL_OVERLORD )) {
			displayBadge( Badge.FINAL_OVERLORD );
		}
		//「地牢之王」：18 挑战及以上 + 本局未开启传说天赋 / 超级饰品（Dungeon.*Enabled 为本局开局快照）
		if (Challenges.activeChallenges() >= 18
				&& !Dungeon.legendTalentsEnabled && !Dungeon.superTrinketsEnabled
				&& !isUnlocked( Badge.DUNGEON_KING )) {
			displayBadge( Badge.DUNGEON_KING );
		}
	}

	public static void validateVictory() {

		Badge badge = Badge.VICTORY;
		local.add( badge );
		displayBadge( badge );

		//technically player can also not spend talent points if they want for some reason
		if (Statistics.qualifiedForRandomVictoryBadge
				&& Dungeon.hero.subClass != null
				&& Dungeon.hero.armorAbility != null){
			badge = Badge.VICTORY_RANDOM;
			local.add( badge );
			displayBadge( badge );
		}

		badge = victoryClassBadges.get(Dungeon.hero.heroClass);
		//自定义职业也有对应通关徽章（隐藏跟踪）；取不到时不再早退，保证"全职业"判定不依赖职业
		if (badge != null) {
			local.add( badge );
			unlock(badge);
		}

		//全能宗师：任意职业通关都会复核全职业进度（含自定义职业）
		boolean allUnlocked = true;
		for (Badge b : victoryClassBadges.values()){
			if (!isUnlocked(b)){
				allUnlocked = false;
				break;
			}
		}
		if (allUnlocked){
			Badge allBadge = Badge.VICTORY_ALL_CLASSES;
			if (!isUnlocked( allBadge )){
				displayBadge( allBadge );
			}
		}

		//成就「怪物之王」：变怪物挑战通关（D4）
		validateMonsterKing();
	}

	public static void validateTakingTheMick(Object cause){
		if ((cause == Dungeon.hero || cause instanceof Explosive.ExplosiveCurseBomb)
				&& Dungeon.hero.belongings.attackingWeapon() instanceof Pickaxe
				&& Dungeon.hero.belongings.attackingWeapon().level() >= 20){
			local.add( Badge.TAKING_THE_MICK );
			displayBadge(Badge.TAKING_THE_MICK);
		}
	}

	public static void validateNoKilling() {
		if (!local.contains( Badge.NO_MONSTERS_SLAIN ) && Statistics.completedWithNoKilling) {
			Badge badge = Badge.NO_MONSTERS_SLAIN;
			local.add( badge );
			displayBadge( badge );
			Statistics.completedWithNoKilling = false;
		}
	}
	
	public static void validateGrimWeapon() {
		if (!local.contains( Badge.GRIM_WEAPON )) {
			Badge badge = Badge.GRIM_WEAPON;
			local.add( badge );
			displayBadge( badge );
		}
	}

	public static void validateManyBuffs(){
		if (!local.contains( Badge.MANY_BUFFS )) {
			Badge badge = Badge.MANY_BUFFS;
			local.add( badge );
			displayBadge( badge );
		}
	}
	
	public static void validateGamesPlayed() {
		Badge badge = null;
		if (Rankings.INSTANCE.totalNumber >= 10 || Rankings.INSTANCE.wonNumber >= 1) {
			badge = Badge.GAMES_PLAYED_1;
		}
		if (Rankings.INSTANCE.totalNumber >= 25 || Rankings.INSTANCE.wonNumber >= 3) {
			unlock(badge);
			badge = Badge.GAMES_PLAYED_2;
		}
		if (Rankings.INSTANCE.totalNumber >= 50 || Rankings.INSTANCE.wonNumber >= 5) {
			unlock(badge);
			badge = Badge.GAMES_PLAYED_3;
		}
		if (Rankings.INSTANCE.totalNumber >= 200 || Rankings.INSTANCE.wonNumber >= 10) {
			unlock(badge);
			badge = Badge.GAMES_PLAYED_4;
		}
		if (Rankings.INSTANCE.totalNumber >= 1000 || Rankings.INSTANCE.wonNumber >= 25) {
			unlock(badge);
			badge = Badge.GAMES_PLAYED_5;
		}
		
		displayBadge( badge );
	}

	public static void validateHighScore( int score ){
		Badge badge = null;
		if (score >= 5000) {
			badge = Badge.HIGH_SCORE_1;
			local.add( badge );
		}
		if (score >= 25_000) {
			unlock(badge);
			badge = Badge.HIGH_SCORE_2;
			local.add( badge );
		}
		if (score >= 100_000) {
			unlock(badge);
			badge = Badge.HIGH_SCORE_3;
			local.add( badge );
		}
		if (score >= 250_000) {
			unlock(badge);
			badge = Badge.HIGH_SCORE_4;
			local.add( badge );
		}
		if (score >= 1_000_000) {
			unlock(badge);
			badge = Badge.HIGH_SCORE_5;
			local.add( badge );
		}

		displayBadge( badge );
	}
	
	public static void validateHappyEnd() {
		local.add( Badge.HAPPY_END );
		displayBadge( Badge.HAPPY_END );

		if( Dungeon.hero.belongings.getItem(RemainsItem.class) != null ){
			local.add( Badge.HAPPY_END_REMAINS );
			displayBadge( Badge.HAPPY_END_REMAINS );
		}

		if (AscensionChallenge.qualifiedForPacifist()) {
			local.add( Badge.PACIFIST_ASCENT );
			displayBadge( Badge.PACIFIST_ASCENT );
		}
	}

	public static void validateChampion( int challenges ) {
		if (challenges == 0) return;
		Badge badge = null;
		if (challenges >= 1) {
			badge = Badge.CHAMPION_1;
		}
		if (challenges >= 3){
			unlock(badge);
			badge = Badge.CHAMPION_2;
		}
		if (challenges >= 6){
			unlock(badge);
			badge = Badge.CHAMPION_3;
		}
		local.add(badge);
		displayBadge( badge );
	}
	
	private static void displayBadge( Badge badge ) {

		if (badge == null || (badge.type != BadgeType.JOURNAL && !Dungeon.customSeedText.isEmpty())) {
			return;
		}
		//控制台作弊局（玩家设定 2026-10-09）：不解锁也不弹成就提示，避免"弹了成就但成就面板不亮"的误导
		if (Dungeon.consoleCheated) {
			return;
		}
		//观察者模式（玩家设定 2026-10-12）：AI 的行为不解锁、也不弹普通成就；只放行 5 个专属成就
		if (!spectatorAllows( badge )) {
			return;
		}
		//菜鸟模式（玩家设定 2026-11-11）：只放行人物成就，其余不解锁、不弹成就提示
		if (!rookieAllows( badge )) {
			return;
		}
		//娱乐挑战（玩家设定 2026-11-21）：同上，只放行人物成就
		if (!funAllows( badge )) {
			return;
		}
		
		if (isUnlocked( badge )) {
			
			if (badge.type == BadgeType.LOCAL) {
				GLog.h( Messages.get(Badges.class, "endorsed", badge.title()) );
				GLog.newLine();
			}
			
		} else {
			
			unlock(badge);
			
			GLog.h( Messages.get(Badges.class, "new", badge.title() + " (" + badge.desc() + ")") );
			GLog.newLine();
			PixelScene.showBadge( badge );
		}
	}
	
	public static boolean isUnlocked( Badge badge ) {
		return global.contains( badge );
	}

	//==================== 「本局已无法解锁」判定（2026-10-17）====================

	/**
	 * 该成就在本局（当前存档、当前这一局）是否**已被证明不可能解锁**。
	 * <p>
	 * 仅供成就图鉴「局内 · 全局页」打叉显示使用：只对下表白名单徽章返回 true，
	 * 判定不了的一律 false（宁缺勿错）。判定**完全取自当前运行态**（种子 / 已开启挑战 / 模式），
	 * 不写任何存档字段、不入 badges.dat / meta.dat ⇒ 换存档 / 换局后自然重算，无残留。
	 * <p>
	 * 只在局内（{@link Dungeon#hero} 非空、局在进行中）调用有意义；主菜单 / 结算界面不调用。
	 */
	public static boolean isRunUnobtainable( Badge badge ) {
		if (badge == null) return false;
		loadGlobal();
		//已解锁的徽章永不打叉
		if (isUnlocked( badge )) return false;

		//控制台作弊局：所有成就本局都不解锁（unlock() 总闸在此早退）
		if (Dungeon.consoleCheated) return true;
		//观察者模式：除 5 个专属成就外，一切普通成就本局都不解锁
		if (spectatorBlocked()) return !SPECTATOR_BADGES.contains( badge );

		switch (badge) {
			//—— 围攻事件：本局必定没有入口（含主题不命中 / 已完成过且种子未中 25%）——
			case SAVIOR:
			case ELF_SAVIOR:
				return !RuinedCityLevel.siegeEventPossibleThisRun();

			//—— 词条挑战未开启：一切词条类成就都不可能 ——
			case AMAZING_AFFIX:
			case XINHUA_DICT:
			case HUNDRED_AFFIX:
			case FORGET_WORD:
				return !Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );

			//—— 变怪物挑战未开启 ——
			case MONSTER_KING:
			case MONSTER_POTENTIAL:
				return !Dungeon.isChallenged( Challenges.MOB_FORM );

			//—— 观察者模式专属：普通局不可能解锁（走到这里必不是观察者局）——
			case SPECTATOR_COMMANDER:
			case MASSIVE_DAMAGE:
			case SPEEDY_VICTORY:
			case TRAP_MASTER:
			case MONSTER_MASTER:
				return true;

			//—— 挑战数量：本局挑战数固定于开局，低于阈值即不可能 ——
			case CHAMPION_1:
				return Challenges.activeChallenges() < 1;
			case CHAMPION_2:
				return Challenges.activeChallenges() < 3;
			case CHAMPION_3:
				return Challenges.activeChallenges() < 6;

			//—— 终焉霸神：本局挑战数低于十二即不可能 ——
			case FINAL_OVERLORD:
				return Challenges.activeChallenges() < 12;

			//—— 地牢之王：本局挑战数不足十八，或开启了传说天赋 / 超级饰品即不可能 ——
			case DUNGEON_KING:
				return Challenges.activeChallenges() < 18
						|| Dungeon.legendTalentsEnabled || Dungeon.superTrinketsEnabled;

			default:
				return false;
		}
	}

	/**
	 * 旧档补发辅助：若已解锁「背包客」徽章但元进度扩容开关尚未置位，则补发。
	 * <p>
	 * 旧档（改动前已达成「背包客」）没有 meta.dat 里的扩容开关，只能凭徽章补发。
	 * 判据只看 {@code global}（badges.dat，成就图鉴口径）——首次调用时可能尚未加载，故先 {@link #loadGlobal()}。
	 * <p>
	 * 2026-10-20 口径修正：原先还认 {@code local}（本局存档口径，种子局/作弊局里 LOCAL 类徽章只落这里），
	 * 那会让「徽章在图鉴里没亮、扩容却已生效」，与「种子局/作弊局不产生任何解锁效果」的设定冲突；
	 * 现在发放一律以 {@code global} 为准（与 validateAllBagsBought 的 isUnlocked 判定同口径）。
	 * <p>
	 * 幂等；由 MetaProgress.isBackpackerUnlocked() 在查询前调用。
	 */
	public static void syncBackpackerUnlock() {
		loadGlobal();
		if (global.contains( Badge.ALL_BAGS_BOUGHT )) {
			MetaProgress.unlockBackpacker();
		}
	}

	/**
	 * 旧档补发辅助：若已解锁「新华字典」徽章但 meta 里的解锁开关尚未置位，则补发。
	 * <p>
	 * BUG 修复（2026-10-10）：通关流程曾先 settleRun 强制落盘、后置位解锁开关且再无落盘，
	 * 导致"徽章已完成、词缀之剑/新华字典未解锁"。本同步凭徽章补置两个开关（幂等），
	 * 修复改动前已损坏的存档；由 MetaProgress.isXinhuaDictUnlocked() 在查询前调用。
	 */
	public static void syncXinhuaDictUnlock() {
		loadGlobal();
		if (global.contains( Badge.XINHUA_DICT ) || local.contains( Badge.XINHUA_DICT )) {
			MetaProgress.unlockXinhuaDict();
			//奖励：一并解锁「词缀之剑」（D2：词缀之剑由新华字典成就解锁，同 validateXinhuaDict 口径）
			MetaProgress.unlockWordSword();
		}
	}

	/**
	 * 旧档补发辅助：若已解锁「百词斩」徽章但 meta 里的词条上限开关尚未置位，则补发。
	 * <p>
	 * BUG 修复（2026-10-17）：与 2026-10-10「新华字典/背包客」同型——徽章已落盘、而 meta 开关
	 * 未落盘（或未载入），表现为"成就已完成、词条上限仍停在 5"：整局不再出现 6 词条物品，
	 * 锻造师给 4 词条武器加词条时只加 1 条（`room = 上限 - 已有数` 被算成 1）。
	 * 本同步凭徽章补置开关（幂等），修复改动前已损坏的存档；由 MetaProgress.isHundredAffixUnlocked() 查询前调用。
	 */
	public static void syncHundredAffixUnlock() {
		loadGlobal();
		if (global.contains( Badge.HUNDRED_AFFIX ) || local.contains( Badge.HUNDRED_AFFIX )) {
			MetaProgress.unlockHundredAffix();
		}
	}

	/**
	 * 旧档补发辅助：变怪物挑战的两个「成就解锁形态」（小能量史莱姆 / 鼠王）。
	 * <p>
	 * BUG 修复（2026-10-26）：与「新华字典/背包客/百词斩/绝世天骄」同型——徽章已落盘、而
	 * MetaProgress 的解锁开关未落盘。这两个开关此前只会在「变怪物下击杀主线 BOSS」
	 * （validateMonsterPotential）和「变怪物通关」（validateMonsterKing）那一刻置位，没有任何
	 * 查询期兜底，于是表现为：成就已解锁，但 8 级低级池永远抽不到小能量史莱姆、15 级中级池永远
	 * 抽不到鼠王。本同步凭徽章补置开关（幂等），由 MetaProgress.isMonsterPotentialUnlocked() /
	 * isMonsterKingUnlocked() 在查询前调用。
	 */
	public static void syncMobFormUnlock() {
		loadGlobal();
		if (global.contains( Badge.MONSTER_POTENTIAL ) || local.contains( Badge.MONSTER_POTENTIAL )) {
			MetaProgress.unlockMonsterPotential();
		}
		if (global.contains( Badge.MONSTER_KING ) || local.contains( Badge.MONSTER_KING )) {
			MetaProgress.unlockMonsterKing();
		}
		if (global.contains( Badge.BEYOND_HEAVEN ) || local.contains( Badge.BEYOND_HEAVEN )) {
			MetaProgress.unlockBeyondHeaven();
		}
	}

	/** 成就「超越天堂」：任意常规局（含试炼之地）击杀第五阶段 BOSS 普奇/天堂制造即解锁。 */
	public static void validateBeyondHeaven() {
		if (!Dungeon.customSeedText.isEmpty() || !spectatorAllows( Badge.BEYOND_HEAVEN )
				|| !rookieAllows( Badge.BEYOND_HEAVEN ) || !funAllows( Badge.BEYOND_HEAVEN )) return;
		if (!isUnlocked( Badge.BEYOND_HEAVEN )) {
			displayBadge( Badge.BEYOND_HEAVEN );
		}
		if (isUnlocked( Badge.BEYOND_HEAVEN )) {
			MetaProgress.unlockBeyondHeaven();
		}
	}

	/**
	 * 徽章 → 内容开关：该成就解锁后应当生效的 MetaProgress 开关，全部集中在这里。
	 * <p>
	 * 由 {@link #unlock(Badge)} 在真正解锁的那一刻派发（unlock 是所有解锁路径的总闸），
	 * 启动时再由 {@link #syncMetaUnlocks()} 按徽章回填一遍 —— 这样「徽章亮着 ⇒ 效果一定生效」，
	 * 不必再给每个成就单独写 sync，也不会因为某条解锁路径漏写开关而永久失效。
	 * <p>
	 * 注意：MONSTER_MASTER 故意不在这里。它是「怪物大师金宝箱已发放」的一次性记账，
	 * 不是内容开关；若从徽章回填，旧档会重复发奖。
	 */
	private static void applyBadgeEffects( Badge badge ){
		switch (badge){
			case ELF_SAVIOR:        MetaProgress.unlockSaviorReward(); break;
			case XINHUA_DICT:       MetaProgress.unlockXinhuaDict();
			                        MetaProgress.unlockWordSword(); break;
			case KARATE:            MetaProgress.unlockKarate(); break;
			case READING_LOVER:     MetaProgress.unlockSuperScroll(); break;
			case PEERLESS_GENIUS:   MetaProgress.unlockPeerlessGenius(); break;
			case GODKING_DESCENT:   MetaProgress.unlockGodkingDescent(); break;
			case GRAVE_ROBBER:      MetaProgress.unlockGraveRobber(); break;
			case KING_DESCENDANT:   MetaProgress.unlockKingDescendant(); break;
			case HUNDRED_AFFIX:     MetaProgress.unlockHundredAffix(); break;
			case SWORD_COLLECTOR:   MetaProgress.unlockLegendarySwordBag(); break;
			case SPEEDY_VICTORY:    MetaProgress.unlockSpeedyVictory(); break;
			case TRAP_MASTER:       MetaProgress.unlockTrapMaster(); break;
			case MONSTER_KING:      MetaProgress.unlockMonsterKing(); break;
			case MONSTER_POTENTIAL: MetaProgress.unlockMonsterPotential(); break;
			case BEYOND_HEAVEN:     MetaProgress.unlockBeyondHeaven(); break;
			case FORGET_WORD:       MetaProgress.unlockForgetWord(); break;
			case GREAT_SIMPLICITY:  MetaProgress.unlockGasTalisman(); break;
			case ALL_BAGS_BOUGHT:   MetaProgress.unlockBackpacker(); break;
			//「我即是神」击败克苏鲁 → 解锁主界面皮肤D（克苏鲁王座）
			case GOD_OF_ME:         MetaProgress.unlockSkinD(); break;
			case FINAL_OVERLORD:    unlockAllCthulhuRewards(); break;
			//「地牢之王」：解锁全部皮肤 + 一次性 10000 营地金币 + 20 护符 + 解锁世间的一切
			case DUNGEON_KING:      unlockDungeonKingRewards();
			                        unlockWorldEverything(); break;
			//「百战屠神」：解锁超级饰品；已解锁则一次性 10000 营地金币（互斥，标记保护）
			case BOSS_HUNTER:       MetaProgress.grantBossHunterRewardOnce(); break;
			default: break;
		}
	}

	/**
	 * 「终焉霸神」奖励：解锁所有未解锁的物品。
	 * <p>
	 * 包含两部分（玩家 2026-10-27 口径 A+B）：
	 * ① 图鉴全解锁（物品图鉴 + 怪物图鉴）；
	 * ② 营地/花园全部「门控物品」立即解锁（等同逐件买下，永久写入 meta.dat）。
	 * 幂等；由 {@link #applyBadgeEffects} 在徽章真正解锁时派发，启动时随 syncMetaUnlocks 回填。
	 */
	private static void unlockAllCthulhuRewards(){
		Catalog.unlockAll();
		Bestiary.unlockAll();
		CampMerchant.unlockAllGated();
	}

	/**
	 * 「地牢之王」奖励：解锁所有皮肤 + 10000 营地金币 + 20 护符。
	 * <p>
	 * 皮肤解锁本身幂等（重复置位无副作用）；营地金币 / 护符是<b>货币</b>，
	 * 而 {@link #applyBadgeEffects} 会在启动时随 {@link #syncMetaUnlocks()} 按徽章重放 ——
	 * 没有一次性标记就会每次启动重复发钱。发放的一次性由
	 * {@code MetaProgress.unlockDungeonKingRewards()} 内部的持久化标记保证。
	 */
	private static void unlockDungeonKingRewards(){
		MetaProgress.unlockDungeonKingRewards();
	}

	/**
	 * 「地牢之王」·解锁世间的一切（2026-11-04 玩家口径）：
	 * ① 解锁所有玩家可见成就（GLOBAL + JOURNAL；HIDDEN 为隐藏跟踪徽章、LOCAL 为局内记录，均不算"成就"）。
	 *    各成就的解锁奖励随 applyBadgeEffects 联动生效；
	 * ② 解锁全部图鉴 + 营地/花园全部门控武器装备（复用「终焉霸神」的全物品解锁）；
	 * ③ 解锁全部花园传说天赋（requiresGardenUnlock() 全集，见 MetaProgress.unlockAllGardenTalents）。
	 * 全部幂等；由 {@link #applyBadgeEffects} 在徽章真正解锁时派发，启动时随 syncMetaUnlocks 回填。
	 */
	private static void unlockWorldEverything(){
		for (Badge b : Badge.values()){
			if (b.type == BadgeType.GLOBAL || b.type == BadgeType.JOURNAL){
				unlock( b );
			}
		}
		unlockAllCthulhuRewards();
		MetaProgress.unlockAllGardenTalents();
	}

	/**
	 * 启动兜底：按已解锁徽章回填全部内容开关（幂等、只增不减）。
	 * <p>
	 * 徽章（badges.dat）与开关（meta.dat）是两份文件，任一落盘失败都会造成
	 * 「成就已解锁但效果不生效」。这里以徽章为唯一真值统一回填，修复已损坏的旧档。
	 * 由 {@link MetaProgress#loadGlobal()} 在读完 meta.dat 后调用，导入成就后也调用一次。
	 */
	public static void syncMetaUnlocks(){
		loadGlobal();
		for (Badge badge : new HashSet<>(global)){
			applyBadgeEffects( badge );
		}
	}

	public static HashSet<Badge> allUnlocked(){
		loadGlobal();
		return new HashSet<>(global);
	}

	/**
	 * 是不是「本作新增」的成就（存档数据明细窗核对用，2026-10-16）。
	 * <p>
	 * 判据沿用本 mod 一直以来的编号约定：upstream 的成就图集下标到 127（CHAMPION_3）为止，
	 * 128 起的都是本作新增的（见 {@link Badge#image}）。
	 * 用下标判定而不是逐个列名字，是为了以后再加成就时不必回来补这里——
	 * 漏一个就等于那个成就在「存档数据」里看不见，也就没法核对它有没有被导出。
	 */
	public static boolean isAchievementOfThisMod( Badge badge ){
		return badge != null && badge.type == BadgeType.GLOBAL && badge.image >= 128;
	}
	
	public static void disown( Badge badge ) {
		loadGlobal();
		global.remove( badge );
		if (badge == Badge.LUST_IS_VOID) lustWins.clear();
		saveNeeded = true;
	}
	
	public static void unlock( Badge badge ){
		//控制台作弊局（玩家设定 2026-10-09）：使用过花园控制台的局一律不解锁任何成就
		if (Dungeon.consoleCheated) return;
		//观察者模式（玩家设定 2026-10-12）：AI 的行为不解锁普通成就，只放行 5 个专属成就
		if (!spectatorAllows( badge )) return;
		//菜鸟模式（玩家设定 2026-11-11）：只放行人物成就（职业解锁/精通），其余一律不解锁
		if (!rookieAllows( badge )) return;
		//娱乐挑战（玩家设定 2026-11-21）：只放行人物成就（职业解锁/精通），其余一律不解锁
		if (!funAllows( badge )) return;
		if (!isUnlocked(badge) && (badge.type == BadgeType.JOURNAL || Dungeon.customSeedText.isEmpty())){
			global.add( badge );
			saveNeeded = true;
			//徽章是唯一真值：解锁瞬间就派发内容开关，杜绝「徽章已解锁、效果不生效」
			applyBadgeEffects( badge );
		}
	}

	public static List<Badge> filterReplacedBadges( boolean global ) {

		ArrayList<Badge> badges = new ArrayList<>(global ? Badges.global : Badges.local);

		Iterator<Badge> iterator = badges.iterator();
		while (iterator.hasNext()) {
			Badge badge = iterator.next();
			if ((!global && badge.type != BadgeType.LOCAL) || badge.type == BadgeType.HIDDEN) {
				iterator.remove();
			}
		}

		Collections.sort(badges);

		return filterReplacedBadges(badges);

	}

	//only show the highest unlocked and the lowest locked
	private static final Badge[][] tierBadgeReplacements = new Badge[][]{
			{Badge.MONSTERS_SLAIN_1, Badge.MONSTERS_SLAIN_2, Badge.MONSTERS_SLAIN_3, Badge.MONSTERS_SLAIN_4, Badge.MONSTERS_SLAIN_5},
			{Badge.GOLD_COLLECTED_1, Badge.GOLD_COLLECTED_2, Badge.GOLD_COLLECTED_3, Badge.GOLD_COLLECTED_4, Badge.GOLD_COLLECTED_5},
			{Badge.ITEM_LEVEL_1, Badge.ITEM_LEVEL_2, Badge.ITEM_LEVEL_3, Badge.ITEM_LEVEL_4, Badge.ITEM_LEVEL_5},
			{Badge.LEVEL_REACHED_1, Badge.LEVEL_REACHED_2, Badge.LEVEL_REACHED_3, Badge.LEVEL_REACHED_4, Badge.LEVEL_REACHED_5},
			{Badge.STRENGTH_ATTAINED_1, Badge.STRENGTH_ATTAINED_2, Badge.STRENGTH_ATTAINED_3, Badge.STRENGTH_ATTAINED_4, Badge.STRENGTH_ATTAINED_5},
			{Badge.FOOD_EATEN_1, Badge.FOOD_EATEN_2, Badge.FOOD_EATEN_3, Badge.FOOD_EATEN_4, Badge.FOOD_EATEN_5},
			{Badge.ITEMS_CRAFTED_1, Badge.ITEMS_CRAFTED_2, Badge.ITEMS_CRAFTED_3, Badge.ITEMS_CRAFTED_4, Badge.ITEMS_CRAFTED_5},
			{Badge.BOSS_SLAIN_1, Badge.BOSS_SLAIN_2, Badge.BOSS_SLAIN_3, Badge.BOSS_SLAIN_4},
			{Badge.RESEARCHER_1, Badge.RESEARCHER_2, Badge.RESEARCHER_3, Badge.RESEARCHER_4, Badge.RESEARCHER_5},
			{Badge.HIGH_SCORE_1, Badge.HIGH_SCORE_2, Badge.HIGH_SCORE_3, Badge.HIGH_SCORE_4, Badge.HIGH_SCORE_5},
			{Badge.GAMES_PLAYED_1, Badge.GAMES_PLAYED_2, Badge.GAMES_PLAYED_3, Badge.GAMES_PLAYED_4, Badge.GAMES_PLAYED_5},
			{Badge.CHAMPION_1, Badge.CHAMPION_2, Badge.CHAMPION_3}
	};

	//don't show the later badge if the earlier one isn't unlocked
	//we aren't too aggressive with this, mainly just want to prevent boss spoilers,
	// and all diamond tier badges must have a gold/plat prerequisite
	private static final Badge[][] prerequisiteBadges = new Badge[][]{
			{Badge.BOSS_SLAIN_1, Badge.BOSS_CHALLENGE_1},
			{Badge.BOSS_SLAIN_2, Badge.BOSS_CHALLENGE_2},
			{Badge.BOSS_SLAIN_3, Badge.BOSS_CHALLENGE_3},
			{Badge.BOSS_SLAIN_4, Badge.BOSS_CHALLENGE_4},
			{Badge.VICTORY,      Badge.BOSS_CHALLENGE_5},
			{Badge.HAPPY_END,    Badge.PACIFIST_ASCENT},
			{Badge.VICTORY,      Badge.TAKING_THE_MICK}
	};

	//If the summary badge is unlocked, don't show the component badges
	private static final Badge[][] summaryBadgeReplacements = new Badge[][]{
			{Badge.DEATH_FROM_FIRE, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_GAS, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_HUNGER, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_POISON, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_FALLING, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_ENEMY_MAGIC, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_FRIENDLY_MAGIC, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_SACRIFICE, Badge.DEATH_FROM_ALL},
			{Badge.DEATH_FROM_GRIM_TRAP, Badge.DEATH_FROM_ALL}
	};
	
	public static List<Badge> filterReplacedBadges( List<Badge> badges ) {

		for (Badge[] tierReplace : tierBadgeReplacements){
			leaveBest( badges, tierReplace );
		}

		for (Badge[] metaReplace : summaryBadgeReplacements){
			leaveBest( badges, metaReplace );
		}
		
		return badges;
	}
	
	private static void leaveBest( Collection<Badge> list, Badge...badges ) {
		for (int i=badges.length-1; i > 0; i--) {
			if (list.contains( badges[i])) {
				for (int j=0; j < i; j++) {
					list.remove( badges[j] );
				}
				break;
			}
		}
	}

	public static List<Badge> filterBadgesWithoutPrerequisites(List<Badges.Badge> badges ) {

		for (Badge[] prereqReplace : prerequisiteBadges){
			leaveWorst( badges, prereqReplace );
		}

		for (Badge[] tierReplace : tierBadgeReplacements){
			leaveWorst( badges, tierReplace );
		}

		Collections.sort( badges );

		return badges;
	}

	private static void leaveWorst( Collection<Badge> list, Badge...badges ) {
		for (int i=0; i < badges.length; i++) {
			if (list.contains( badges[i])) {
				for (int j=i+1; j < badges.length; j++) {
					list.remove( badges[j] );
				}
				break;
			}
		}
	}

	public static Collection<Badge> addReplacedBadges(Collection<Badges.Badge> badges ) {

		for (Badge[] tierReplace : tierBadgeReplacements){
			addLower( badges, tierReplace );
		}

		for (Badge[] metaReplace : summaryBadgeReplacements){
			addLower( badges, metaReplace );
		}

		return badges;
	}

	private static void addLower( Collection<Badge> list, Badge...badges ) {
		for (int i=badges.length-1; i > 0; i--) {
			if (list.contains( badges[i])) {
				for (int j=0; j < i; j++) {
					list.add( badges[j] );
				}
				break;
			}
		}
	}

	//used for badges with completion progress that would otherwise be hard to track
	public static String showCompletionProgress( Badge badge ){
		if (isUnlocked(badge)) return null;

		String result = "\n";

		//「鉴查百剑」：额外显示"已收集 X/18"进度（用户 2026-10-19 口径）
		if (badge == Badge.SWORD_COLLECTOR){
			result += "\n" + Messages.get( Badges.class, "sword_collector_progress",
					swordsCollectedCount(), swordsTargetCount() );
			return result;
		}

		//「百战屠神」：额外显示"已击杀 X/29"进度（与鉴查百剑同款，2026-11-04 口径）
		if (badge == Badge.BOSS_HUNTER){
			result += "\n" + Messages.get( Badges.class, "boss_hunter_progress",
					bossesSlainCount(), bossesTargetCount() );
			return result;
		}

		if (badge == Badge.LUST_IS_VOID){
			return result + "\n" + Messages.get( Badges.class, "lust_is_void_progress", lustWins.size(), LUST_TARGET );
		}

		if (badge == Badge.BOSS_SLAIN_1_ALL_CLASSES){
			for (HeroClass cls : HeroClass.values()){
				result += "\n";
				if (isUnlocked(firstBossClassBadges.get(cls)))  result += "_" + Messages.titleCase(cls.title()) + "_";
				else                                            result += Messages.titleCase(cls.title());
			}

			return result;

		} else if (badge == Badge.VICTORY_ALL_CLASSES) {

			for (HeroClass cls : HeroClass.values()){
				result += "\n";
				if (isUnlocked(victoryClassBadges.get(cls)))    result += "_" + Messages.titleCase(cls.title()) + "_";
				else                                            result += Messages.titleCase(cls.title());
			}

			return result;

		} else if (badge == Badge.BOSS_SLAIN_3_ALL_SUBCLASSES){

			for (HeroSubClass cls : HeroSubClass.values()){
				if (cls == HeroSubClass.NONE) continue;
				//无专属徽章的子职业（如恶魔法师）不参与「万事通」描述，避免显示永远无法点亮的条目
				if (!thirdBossSubclassBadges.containsKey(cls)) continue;
				result += "\n";
				if (isUnlocked(thirdBossSubclassBadges.get(cls)))   result += "_" + Messages.titleCase(cls.title()) + "_";
				else                                                result += Messages.titleCase(cls.title()) ;
			}

			return result;
		}

		return null;
	}
}

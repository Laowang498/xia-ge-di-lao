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

import com.watabou.utils.Bundle;
import com.watabou.utils.SparseArray;

import java.util.Arrays;
import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class Statistics {

	public static int goldCollected;
	public static int deepestFloor;
	public static int highestAscent;
	public static int enemiesSlain;
	public static int foodEaten;
	public static int itemsCrafted;
	public static int piranhasKilled;
	public static int hazardAssistedKills;
	public static int ankhsUsed;
	/** 成就「空手道」：本局英雄空手近战击杀的敌方单位数（不含召唤物/友军） */
	public static int unarmedKills;
	/** 硬甲尖刺僵尸本局击杀数（治疗药水掉落判定：首杀40%，后续20%） */
	public static int hardSpikeKills;
	/** 硬甲尖刺僵尸本局已掉落的治疗药水数（全局至多掉落2个） */
	public static int hardSpikePotionDrops;
	/** 死亡洞窟·基础矿洞机器人本局击杀数（首杀16.67%，后续2%） */
	public static int deathCaveBotKills;
	/** 死亡洞窟·基础矿洞机器人本局已掉落的治疗药水数（本局至多2个） */
	public static int deathCaveBotPotionDrops;
	/** 死亡洞窟·集束火箭-蹦蹦本局击杀数（首杀60%，后续15%） */
	public static int deathCaveRocketBotKills;
	/** 死亡洞窟·反魔巨石机器人本局击杀数。 */
	public static int deathCaveAntiMagicKills;
	/** 死亡洞窟精英本局已掉落的法术结晶数（全局至多2个）。 */
	public static int deathCaveCrystalDrops;
	/** 死亡洞窟精英本局已掉落的普通药剂/秘药数（全局至多2个）。 */
	public static int deathCavePotionDrops;
	/** DZ-101 本局击杀数。 */
	public static int deathCaveDZ101Kills;
	/** DZ-101 本局已掉落的治疗药水数（全局至多3个）。 */
	public static int deathCaveDZ101PotionDrops;
	/** 巨石破碎者本局击杀数。 */
	public static int deathCaveStoneBreakerKills;
	/** 巨石破碎者本局已掉落的巨石法杖数（全局至多1个）。 */
	public static int deathCaveBoulderWandDrops;
	/** 巨石破碎者本局已掉落的护盾合剂数（全局至多2个）。 */
	public static int deathCaveShieldPotionDrops;
	/** 死亡洞窟·蕴魔机器人本局击杀数（首杀30%，后续3%掉落卷轴/法术结晶）。 */
	public static int deathCaveMagicBotKills;
	/** 死亡洞窟·蕴魔机器人已掉落过的法杖种类（按 Generator.Category.WAND.classes 下标置位，每种至多1把）。 */
	public static int deathCaveMagicBotWandMask;
	//tracks every item type 'seen' this run (i.e. would be added to catalogs)
	public static HashSet<Class> itemTypesDiscovered = new HashSet<>();

	//These are used for score calculation
	// some are built incrementally, most are assigned when full score is calculated
	public static int progressScore;
	public static int heldItemValue;
	public static int treasureScore;
	public static SparseArray<Float> floorsExplored = new SparseArray<>();
	public static int exploreScore;
	public static int[] bossScores = new int[5];
	public static int totalBossScore;
	public static int[] questScores = new int[5];
	public static int totalQuestScore;
	public static float winMultiplier;
	public static float chalMultiplier;
	public static int totalScore;

	//used for hero unlock badges
	public static int upgradesUsed;
	public static int sneakAttacks;
	public static int thrownAttacks;

	public static int spawnersAlive;
	
	public static float duration;
	
	public static boolean qualifiedForNoKilling = false;
	public static boolean completedWithNoKilling = false;
	public static boolean qualifiedForBossRemainsBadge = false;
	public static boolean qualifiedForBossChallengeBadge = false;
	public static boolean qualifiedForRandomVictoryBadge = false;

	public static boolean vaultInjureWarned = false;
	
	public static boolean amuletObtained = false;
	public static boolean gameWon = false;
	public static boolean ascended = false;
	
	public static void reset() {
		
		goldCollected	= 0;
		deepestFloor	= 0;
		highestAscent	= 0;
		enemiesSlain	= 0;
		foodEaten		= 0;
		itemsCrafted    = 0;
		piranhasKilled	= 0;
		hazardAssistedKills = 0;
		ankhsUsed		= 0;
		unarmedKills	= 0;
		hardSpikeKills	= 0;
		hardSpikePotionDrops = 0;
		deathCaveBotKills = 0;
		deathCaveBotPotionDrops = 0;
		deathCaveRocketBotKills = 0;
		deathCaveAntiMagicKills = 0;
		deathCaveCrystalDrops = 0;
		deathCavePotionDrops = 0;
		deathCaveDZ101Kills = 0;
		deathCaveDZ101PotionDrops = 0;
		deathCaveStoneBreakerKills = 0;
		deathCaveBoulderWandDrops = 0;
		deathCaveShieldPotionDrops = 0;
		deathCaveMagicBotKills = 0;
		deathCaveMagicBotWandMask = 0;
		itemTypesDiscovered.clear();

		progressScore   = 0;
		heldItemValue   = 0;
		treasureScore   = 0;
		floorsExplored  = new SparseArray<>();
		exploreScore    = 0;
		bossScores      = new int[5];
		totalBossScore  = 0;
		questScores     = new int[5];
		totalQuestScore = 0;
		winMultiplier   = 1;
		chalMultiplier  = 1;
		totalScore      = 0;
		
		upgradesUsed    = 0;
		sneakAttacks    = 0;
		thrownAttacks   = 0;

		spawnersAlive   = 0;
		
		duration	    = 0;
		
		qualifiedForNoKilling = false;
		qualifiedForBossRemainsBadge = false;
		qualifiedForBossChallengeBadge = false;
		qualifiedForRandomVictoryBadge = GamesInProgress.randomizedClass;

		vaultInjureWarned = false;
		
		amuletObtained = false;
		gameWon = false;
		ascended = false;
		forgetWordClean = true;
		flameWorldConverted = false;
		flowerWarTheme = FLOWER_WAR_UNDETERMINED;
		timeLordTheme = TIMELORD_UNDETERMINED;
		timeLordRevived = false;
		timeLordEquip = null;
		
	}
	
	private static final String GOLD		= "score";
	private static final String DEEPEST		= "maxDepth";
	private static final String HIGHEST		= "maxAscent";
	private static final String SLAIN		= "enemiesSlain";
	private static final String FOOD		= "foodEaten";
	private static final String ALCHEMY		= "potionsCooked";
	private static final String PIRANHAS	= "priranhas";
	private static final String HAZARD_ASSISTS	= "hazard_assists";
	private static final String ANKHS		= "ankhsUsed";
	private static final String UNARMED_KILLS	= "unarmed_kills";
	private static final String HARD_SPIKE_KILLS	= "hard_spike_kills";
	private static final String HARD_SPIKE_DROPS	= "hard_spike_drops";
	private static final String DEATH_CAVE_BOT_KILLS	= "death_cave_bot_kills";
	private static final String DEATH_CAVE_BOT_DROPS	= "death_cave_bot_drops";
	private static final String DEATH_CAVE_ROCKET_KILLS	= "death_cave_rocket_kills";
	private static final String DEATH_CAVE_ANTIMAGIC_KILLS = "death_cave_antimagic_kills";
	private static final String DEATH_CAVE_CRYSTAL_DROPS = "death_cave_crystal_drops";
	private static final String DEATH_CAVE_POTION_DROPS = "death_cave_potion_drops";
	private static final String DEATH_CAVE_DZ101_KILLS = "death_cave_dz101_kills";
	private static final String DEATH_CAVE_DZ101_DROPS = "death_cave_dz101_drops";
	private static final String DEATH_CAVE_STONE_KILLS = "death_cave_stone_kills";
	private static final String DEATH_CAVE_BOULDER_DROPS = "death_cave_boulder_drops";
	private static final String DEATH_CAVE_SHIELD_DROPS = "death_cave_shield_drops";
	private static final String DEATH_CAVE_MAGICBOT_KILLS = "death_cave_magicbot_kills";
	private static final String DEATH_CAVE_MAGICBOT_WAND_MASK = "death_cave_magicbot_wand_mask";

	private static final String PROG_SCORE	    = "prog_score";
	private static final String ITEM_VAL	    = "item_val";
	private static final String TRES_SCORE      = "tres_score";
	private static final String FLR_EXPL        = "flr_expl_";
	private static final String EXPL_SCORE      = "expl_score";
	private static final String BOSS_SCORES		= "boss_scores";
	private static final String TOT_BOSS		= "tot_boss";
	private static final String QUEST_SCORES	= "quest_scores";
	private static final String TOT_QUEST		= "tot_quest";
	private static final String WIN_MULT		= "win_mult";
	private static final String CHAL_MULT		= "chal_mult";
	private static final String TOTAL_SCORE		= "total_score";
	
	private static final String UPGRADES	= "upgradesUsed";
	private static final String SNEAKS		= "sneakAttacks";
	private static final String THROWN		= "thrownAssists";

	public static final String ITEM_TYPES_DISCOVERED    = "item_types_discovered";

	private static final String SPAWNERS	= "spawnersAlive";
	
	private static final String DURATION	= "duration";

	private static final String NO_KILLING_QUALIFIED	= "qualifiedForNoKilling";
	private static final String BOSS_REMAINS_QUALIFIED	= "qualifiedForBossRemainsBadge";
	private static final String BOSS_CHALLENGE_QUALIFIED= "qualifiedForBossChallengeBadge";
	private static final String RANDOM_VICTORY_QUALIFIED= "qualifiedForRandomVictory";
	
	private static final String AMULET          = "amuletObtained";
	private static final String WON		        = "won";
	private static final String ASCENDED		= "ascended";

	//繁花战火世界：第18层火焰转化是否已完成（同局内永久生效，防止离开再回来时演出重播）
	public static boolean flameWorldConverted = false;
	private static final String FLAME_WORLD_CONVERTED = "flame_world_converted";

	//繁花战火世界：本存档第16~19层是否替换为新主题。
	//三态：0=未判定 / 1=替换 / -1=不替换。首次生成16层时确定并写入存档，
	//此后本存档16~19层保持一致（读档、上下楼往返、复活均同）。
	public static int flowerWarTheme = 0;
	public static final int FLOWER_WAR_UNDETERMINED = 0;
	public static final int FLOWER_WAR_NEW_MAP      = 1;
	public static final int FLOWER_WAR_ORIGINAL     = -1;
	private static final String FLOWER_WAR_THEME = "flower_war_theme";

	//时间领主（第20层50%替换矮人国王）：三态种子判定。0=未判定/1=命中/-1=未命中。
	//到达第7层时（Dungeon.recordTimeLordRun）确定并写档，整局恒定。
	public static int timeLordTheme = 0;
	public static final int TIMELORD_UNDETERMINED = 0;
	public static final int TIMELORD_PRESENT      = 1;
	public static final int TIMELORD_ABSENT       = -1;
	private static final String TIMELORD_THEME = "time_lord_theme";

	//时间领主复活特性「每局限一次」标志
	public static boolean timeLordRevived = false;
	private static final String TIMELORD_REVIVED = "time_lord_revived";

	//时间领主技能3快照：「第6层刚下楼时」的武器+护甲（Bundle: weapon/armor）
	public static Bundle timeLordEquip = null;
	private static final String TIMELORD_EQUIP = "time_lord_equip";

	//时间领主掉落物（时光之沙 + 时间之钟 / 时光沙漏永恒化）：本次击杀是否已发放（兜底防重复；玩家口径 2026-10-12）
	public static boolean timeLordSpoilsGiven = false;
	private static final String TIMELORD_SPOILS = "time_lord_spoils";

	//成就「过激忘词」：本局至今装备栏是否「从未出现过带词条物品」（true = 干净）。
	//装备时已带词条、或给已装备的物品加词条 → 置 false（同一局内不可恢复）。
	public static boolean forgetWordClean = true;
	private static final String FORGET_WORD_CLEAN = "forget_word_clean";
	
	public static void storeInBundle( Bundle bundle ) {
		bundle.put( GOLD,		goldCollected );
		bundle.put( DEEPEST,	deepestFloor );
		bundle.put( HIGHEST,	highestAscent );
		bundle.put( SLAIN,		enemiesSlain );
		bundle.put( FOOD,		foodEaten );
		bundle.put( ALCHEMY,    itemsCrafted );
		bundle.put( PIRANHAS,	piranhasKilled );
		bundle.put( HAZARD_ASSISTS, hazardAssistedKills);
		bundle.put( ANKHS,		ankhsUsed );
		bundle.put( UNARMED_KILLS, unarmedKills );
		bundle.put( HARD_SPIKE_KILLS, hardSpikeKills );
		bundle.put( HARD_SPIKE_DROPS, hardSpikePotionDrops );
		bundle.put( DEATH_CAVE_BOT_KILLS, deathCaveBotKills );
		bundle.put( DEATH_CAVE_BOT_DROPS, deathCaveBotPotionDrops );
		bundle.put( DEATH_CAVE_ROCKET_KILLS, deathCaveRocketBotKills );
		bundle.put( DEATH_CAVE_ANTIMAGIC_KILLS, deathCaveAntiMagicKills );
		bundle.put( DEATH_CAVE_CRYSTAL_DROPS, deathCaveCrystalDrops );
		bundle.put( DEATH_CAVE_POTION_DROPS, deathCavePotionDrops );
		bundle.put( DEATH_CAVE_DZ101_KILLS, deathCaveDZ101Kills );
		bundle.put( DEATH_CAVE_DZ101_DROPS, deathCaveDZ101PotionDrops );
		bundle.put( DEATH_CAVE_STONE_KILLS, deathCaveStoneBreakerKills );
		bundle.put( DEATH_CAVE_BOULDER_DROPS, deathCaveBoulderWandDrops );
		bundle.put( DEATH_CAVE_SHIELD_DROPS, deathCaveShieldPotionDrops );
		bundle.put( DEATH_CAVE_MAGICBOT_KILLS, deathCaveMagicBotKills );
		bundle.put( DEATH_CAVE_MAGICBOT_WAND_MASK, deathCaveMagicBotWandMask );
		bundle.put( ITEM_TYPES_DISCOVERED, itemTypesDiscovered.toArray(new Class<?>[0]) );

		bundle.put( PROG_SCORE,  progressScore );
		bundle.put( ITEM_VAL,    heldItemValue );
		bundle.put( TRES_SCORE,  treasureScore );
		//探索率口径扩到第31层（最终之地）：1~31
		for (int i = 1; i < 32; i++){
			if (floorsExplored.containsKey(i)){
				bundle.put( FLR_EXPL+i, floorsExplored.get(i) );
			}
		}
		bundle.put( EXPL_SCORE,  exploreScore );
		bundle.put( BOSS_SCORES, bossScores );
		bundle.put( TOT_BOSS,    totalBossScore );
		bundle.put( QUEST_SCORES,questScores );
		bundle.put( TOT_QUEST,   totalQuestScore );
		bundle.put( WIN_MULT,    winMultiplier );
		bundle.put( CHAL_MULT,   chalMultiplier );
		bundle.put( TOTAL_SCORE, totalScore );
		
		bundle.put( UPGRADES,   upgradesUsed );
		bundle.put( SNEAKS,		sneakAttacks );
		bundle.put( THROWN,     thrownAttacks);

		bundle.put( SPAWNERS,	spawnersAlive );
		
		bundle.put( DURATION,	duration );

		bundle.put(NO_KILLING_QUALIFIED, qualifiedForNoKilling);
		bundle.put(BOSS_REMAINS_QUALIFIED, qualifiedForBossRemainsBadge);
		bundle.put(BOSS_CHALLENGE_QUALIFIED, qualifiedForBossChallengeBadge);
		bundle.put(RANDOM_VICTORY_QUALIFIED, qualifiedForRandomVictoryBadge);
		
		bundle.put( AMULET,		amuletObtained );
		bundle.put( WON,        gameWon );
		bundle.put( ASCENDED,   ascended );
		bundle.put( FLAME_WORLD_CONVERTED, flameWorldConverted );
		bundle.put( FLOWER_WAR_THEME, flowerWarTheme );
		bundle.put( TIMELORD_THEME, timeLordTheme );
		bundle.put( TIMELORD_REVIVED, timeLordRevived );
		bundle.put( TIMELORD_SPOILS, timeLordSpoilsGiven );
		bundle.put( FORGET_WORD_CLEAN, forgetWordClean );
		if (timeLordEquip != null) bundle.put( TIMELORD_EQUIP, timeLordEquip );
	}
	
	public static void restoreFromBundle( Bundle bundle ) {
		goldCollected	= bundle.getInt( GOLD );
		deepestFloor	= bundle.getInt( DEEPEST );
		highestAscent   = bundle.getInt( HIGHEST );
		enemiesSlain	= bundle.getInt( SLAIN );
		foodEaten		= bundle.getInt( FOOD );
		itemsCrafted    = bundle.getInt( ALCHEMY );
		piranhasKilled	= bundle.getInt( PIRANHAS );
		hazardAssistedKills = bundle.getInt( HAZARD_ASSISTS );
		ankhsUsed		= bundle.getInt( ANKHS );
		unarmedKills	= bundle.getInt( UNARMED_KILLS );
		//旧存档无此二键 → getInt 返回 0，语义正确（本局尚无击杀/掉落）
		hardSpikeKills	= bundle.getInt( HARD_SPIKE_KILLS );
		hardSpikePotionDrops = bundle.getInt( HARD_SPIKE_DROPS );
		deathCaveBotKills = bundle.getInt( DEATH_CAVE_BOT_KILLS );
		deathCaveBotPotionDrops = bundle.getInt( DEATH_CAVE_BOT_DROPS );
		deathCaveRocketBotKills = bundle.getInt( DEATH_CAVE_ROCKET_KILLS );
		deathCaveAntiMagicKills = bundle.getInt( DEATH_CAVE_ANTIMAGIC_KILLS );
		deathCaveCrystalDrops = bundle.getInt( DEATH_CAVE_CRYSTAL_DROPS );
		deathCavePotionDrops = bundle.getInt( DEATH_CAVE_POTION_DROPS );
		deathCaveDZ101Kills = bundle.getInt( DEATH_CAVE_DZ101_KILLS );
		deathCaveDZ101PotionDrops = bundle.getInt( DEATH_CAVE_DZ101_DROPS );
		deathCaveStoneBreakerKills = bundle.getInt( DEATH_CAVE_STONE_KILLS );
		deathCaveBoulderWandDrops = bundle.getInt( DEATH_CAVE_BOULDER_DROPS );
		deathCaveShieldPotionDrops = bundle.getInt( DEATH_CAVE_SHIELD_DROPS );
		deathCaveMagicBotKills = bundle.getInt( DEATH_CAVE_MAGICBOT_KILLS );
		deathCaveMagicBotWandMask = bundle.getInt( DEATH_CAVE_MAGICBOT_WAND_MASK );

		if (bundle.contains( ITEM_TYPES_DISCOVERED )) {
			itemTypesDiscovered = new HashSet<>(Arrays.asList(bundle.getClassArray(ITEM_TYPES_DISCOVERED)));
		} else {
			itemTypesDiscovered.clear();
		}

		progressScore   = bundle.getInt( PROG_SCORE );
		heldItemValue   = bundle.getInt( ITEM_VAL );
		treasureScore   = bundle.getInt( TRES_SCORE );
		floorsExplored.clear();
		//探索率口径扩到第31层（最终之地）：1~31
		for (int i = 1; i < 32; i++){
			if (bundle.contains( FLR_EXPL+i )) {
				floorsExplored.put(i, bundle.getFloat(FLR_EXPL + i));
			}
		}
		exploreScore    = bundle.getInt( EXPL_SCORE );
		if (bundle.contains( BOSS_SCORES )) bossScores = bundle.getIntArray( BOSS_SCORES );
		else                                bossScores = new int[5];
		totalBossScore  = bundle.getInt( TOT_BOSS );
		if (bundle.contains( QUEST_SCORES ))questScores = bundle.getIntArray( QUEST_SCORES );
		else                                questScores = new int[5];
		totalQuestScore = bundle.getInt( TOT_QUEST );
		winMultiplier   = bundle.getFloat( WIN_MULT );
		chalMultiplier  = bundle.getFloat( CHAL_MULT );
		totalScore      = bundle.getInt( TOTAL_SCORE );
		
		upgradesUsed    = bundle.getInt( UPGRADES );
		sneakAttacks    = bundle.getInt( SNEAKS );
		thrownAttacks   = bundle.getInt( THROWN );

		spawnersAlive   = bundle.getInt( SPAWNERS );
		
		duration		= bundle.getFloat( DURATION );

		qualifiedForNoKilling = bundle.getBoolean( NO_KILLING_QUALIFIED );
		qualifiedForBossRemainsBadge = bundle.getBoolean( BOSS_REMAINS_QUALIFIED );
		qualifiedForBossChallengeBadge = bundle.getBoolean( BOSS_CHALLENGE_QUALIFIED );
		qualifiedForRandomVictoryBadge = bundle.getBoolean( RANDOM_VICTORY_QUALIFIED );
		
		amuletObtained	= bundle.getBoolean( AMULET );
		gameWon         = bundle.getBoolean( WON );
		ascended        = bundle.getBoolean( ASCENDED );
		if (bundle.contains( FLAME_WORLD_CONVERTED )) flameWorldConverted = bundle.getBoolean( FLAME_WORLD_CONVERTED );
		else                                          flameWorldConverted = false;
		if (bundle.contains( FLOWER_WAR_THEME ))      flowerWarTheme = bundle.getInt( FLOWER_WAR_THEME );
		else                                          flowerWarTheme = FLOWER_WAR_UNDETERMINED;
		if (bundle.contains( TIMELORD_THEME ))        timeLordTheme = bundle.getInt( TIMELORD_THEME );
		else                                          timeLordTheme = TIMELORD_UNDETERMINED;
		if (bundle.contains( TIMELORD_REVIVED ))      timeLordRevived = bundle.getBoolean( TIMELORD_REVIVED );
		else                                          timeLordRevived = false;
		if (bundle.contains( TIMELORD_SPOILS ))       timeLordSpoilsGiven = bundle.getBoolean( TIMELORD_SPOILS );
		else                                          timeLordSpoilsGiven = false;
		//成就「过激忘词」：旧档无此键 → 默认 true（保守，不误判为已违规）
		if (bundle.contains( FORGET_WORD_CLEAN ))     forgetWordClean = bundle.getBoolean( FORGET_WORD_CLEAN );
		else                                          forgetWordClean = true;
		if (bundle.contains( TIMELORD_EQUIP ))        timeLordEquip = bundle.getBundle( TIMELORD_EQUIP );
		else                                          timeLordEquip = null;
	}
	
	public static void preview( GamesInProgress.Info info, Bundle bundle ){
		info.goldCollected  = bundle.getInt( GOLD );
		info.maxDepth       = bundle.getInt( DEEPEST );
	}

}

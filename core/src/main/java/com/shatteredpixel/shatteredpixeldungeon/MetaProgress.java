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

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

/**
 * 局外营地全局数据层：跨局永久保存的营地数据。
 * <p>
 * 存储于独立文件 meta.dat，与 settings.xml（设置）和局内存档物理隔离，
 * 避免"重置设置"或删除局内进度时丢失营地数据。
 * <p>
 * 实现范式完全对齐 {@link com.shatteredpixel.shatteredpixeldungeon.journal.Journal}：
 * loaded 幂等标志 + saveNeeded 脏标记 + FileUtils 读写。
 */
public class MetaProgress {

	/** 局外数据文件名 */
	public static final String META_FILE = "meta.dat";

	/** 写盘前留档：每次写 meta.dat 之前，先把原文件复制到这里（保留上一版，便于人工回滚） */
	public static final String META_FILE_BAK = "meta.dat.bak";

	/** 读到损坏档时，把无法解析的原始字节留档到这里（只在首次写盘前留一次，便于人工恢复） */
	public static final String META_FILE_CORRUPT = "meta.dat.corrupt";

	/** 本次加载命中的是「文件存在但无法解析」的损坏档（与新档区分开）；留档后复位 */
	private static boolean loadCorrupted = false;

	/** 寄存上限系数：单次可寄存上限 = 当前深度 × 该系数（二期调整只需改此常量） */
	public static final int BANK_COEFFICIENT = 30;

	/** 金币转化：每 100 局内金币 → 30 营地金币 */
	public static final int CONVERT_UNIT_GOLD = 100;
	/** 金币转化：每单位转化的营地金币数 */
	public static final int CONVERT_RATE_GOLD = 30;
	/** 金币转化：死亡结算时每局至多参与转化的局内金币数（旧上限，仅失败结算沿用） */
	public static final int CONVERT_MAX_GOLD  = 1100;
	/** 胜利结算：无挑战时单局至多到账的营地金币（仍按 CONVERT_UNIT_GOLD:CONVERT_RATE_GOLD 折算） */
	public static final int CONVERT_WIN_MAX_CAMP_GOLD = 1000;
	/** 胜利结算：每多开启 1 个挑战，营地金币上限额外增加的数量 */
	public static final int CONVERT_WIN_CAMP_GOLD_PER_CHALLENGE = 250;
	/** 胜利结算：每开启 1 个挑战额外直给的营地金币（玩家口径 2026-11-01；不折算、不吃上限） */
	public static final int WIN_CAMP_GOLD_FLAT_PER_CHALLENGE = 400;
	/** 击败克苏鲁（终焉之地）通关：每开启 1 个挑战再额外直给的营地金币（玩家口径 2026-11-01） */
	public static final int CTHULHU_WIN_CAMP_GOLD_PER_CHALLENGE = 100;

	private static final String BANKED_GOLD = "banked_gold";
	/** 护符货币：主模式正常带出 Yendor 护符获得。 */
	private static final String YENDOR_CHARMS = "yendor_charms";
	/** 护符收支流水（2026-10-26）：只记最近 CHARM_LOG_MAX 条，随 meta.dat 一起导出/导入 */
	private static final String CHARM_LOG = "charm_log";
	/** 已购买的人物皮肤 id 列表（营地隐士处购买，跨局永久） */
	private static final String HERO_SKINS_OWNED = "hero_skins_owned";
	private static final String ABYSS_RECEIPTS = "abyss_skin_receipts";
	private static final LinkedHashSet<String> abyssReceipts = new LinkedHashSet<>();
	/** 各职业当前装备的人物皮肤，条目形如 "WARRIOR|ironmask_warden" */
	private static final String HERO_SKIN_EQUIPPED = "hero_skin_equipped";
	private static final String SIEGE_COMPLETED = "siege_completed";
	/** 雪原「残破的雪人」事件房：全局首次是否已出现（跨存档永久；决定首次 100% / 之后 20%） */
	private static final String SNOWMAN_EVENT_SEEN = "snowman_event_seen";
	/** 死亡洞窟咕璐璐囚禁房：全局首次是否已出现。 */
	private static final String GULULU_EVENT_SEEN = "gululu_event_seen";
	/** 雪原主题连局计数：连续开出雪原主题的局数（跨存档永久；决定新局冰原概率衰减，旧档缺键 = 0） */
	private static final String SNOWFIELD_STREAK = "snowfield_streak";
	/** 黑暗骑士兽人：全局首次击杀是否已发生（跨存档永久；决定黑暗骑士之甲首次 100% / 之后 30%） */
	private static final String DARK_KNIGHT_ARMOR_DROPPED = "dark_knight_armor_dropped";
	private static final String QUEST_DATA = "quest_data";
	/** 花园系统状态（由 garden 包自行序列化/反序列化，此处仅负责存取） */
	private static final String GARDEN_DATA = "garden_data";
	/** 营地商人购买：待交付到下一局开局背包的清单（元素格式 "类简名:件数"） */
	private static final String PENDING_ITEMS = "pending_items";
	/** 营地商人解锁：已永久解锁的武器类简名 */
	private static final String UNLOCKED_WEAPONS = "unlocked_weapons";
	/** 克苏鲁池：已永久解锁的护甲类简名（2026-10-29 新增五件克苏鲁系护甲） */
	private static final String UNLOCKED_ARMORS = "unlocked_armors";
	/** 「终焉霸神」旧档补发：普通池全解锁 + 高级池随机一件，只做一次 */
	private static final String CTHULHU_ARMOR_BACKFILL_DONE = "cthulhu_armor_backfill_done";
	/** 花园「领悟」解锁：已永久解锁的传说天赋枚举名（未解锁的天赋不进层内三选一池） */
	private static final String UNLOCKED_TALENTS = "unlocked_talents";
	/** 可叠加天赋的层数（元素格式 "枚举名:层数"）：解锁之后还能在花园反复抽到、一层层叠上去 */
	private static final String TALENT_STACKS = "talent_stacks";
	/** 观察者模式解锁：已通过花园种出的怪物/陷阱类简名（2026-10-10 观察者怪物箱与解锁） */
	private static final String UNLOCKED_SPECTATOR = "unlocked_spectator";
	/**
	 * 观察者传说陷阱撤回标记（2026-11-02 玩家口径）：
	 * 首领强化 / 反能曾由默认白名单自动解锁，改为箱子掉落解锁后只做一次「从解锁表里移除」，
	 * 免得每次启动都把玩家后来真正开箱解锁的条目再撤回。
	 */
	private static final String SPECTATOR_LEGENDARY_TRAPS_RELOCKED = "spectator_legendary_traps_relocked";
	/** 待交付清单条目的分隔符（类简名与件数之间） */
	private static final String PENDING_SEP = ":";

	//******** 营地商人二期：随机商品栏 + 已完成局数 ********

	/** 已完成局数（死亡或胜利结算各 +1）：驱动随机栏"完成一局后刷新" */
	private static final String RUNS_FINISHED = "runs_finished";
	//新手引导（2026-11-05）：箭头引导是否已全局永久完成 / 手册滑动教学是否已全局永久完成
	private static final String GUIDE_ARROW_DONE = "guide_arrow_done";
	private static final String GUIDE_SCROLL_DONE = "guide_scroll_done";
	/** 随机栏当前内容对应的局数戳：与 RUNS_FINISHED 不同时说明需要重掷 */
	private static final String SHOP_STAMP = "shop_stamp";
	/** 随机栏上次重掷的时间戳（毫秒）：用于"每过 N 小时自动刷新" */
	private static final String SHOP_TIME = "shop_time";

	/** 随机栏自动刷新间隔（小时）：除"完成一局"外，每过该时长也重掷一次 */
	public static final int SHOP_REFRESH_HOURS = 2;
	/** 随机栏自动刷新间隔（毫秒） */
	public static final long SHOP_REFRESH_MILLIS = SHOP_REFRESH_HOURS * 60L * 60L * 1000L;
	/** 随机栏内容（每条编码 "typeKey|concreteClass|quantity|sold"） */
	private static final String SHOP_SLOTS = "shop_slots";
	/** 本刷新周期内已购买的固定商品（类简名；与随机栏同周期清空） */
	private static final String SHOP_GOODS_SOLD = "shop_goods_sold";
	/** 随机栏条目分隔符 */
	public static final String SLOT_SEP = "|";

	//******** 成就解锁门控：内容刷新/生效的跨局开关 ********

	/** 成就「词缀之剑」解锁开关：解锁后 BOSS 层 3% 掉落词缀之剑 */
	private static final String WORD_SWORD_UNLOCKED = "word_sword_unlocked";
	/** 成就「新华字典」解锁开关：解锁后非 BOSS 层 2% 刷新新华字典 */
	private static final String XINHUA_DICT_UNLOCKED = "xinhua_dict_unlocked";
	/** 成就「空手道」解锁开关：解锁后空手道布衣/跆拳道黑袍进入内容池 */
	private static final String KARATE_UNLOCKED = "karate_unlocked";
	/** 成就「精灵救世主」奖励解锁开关：解锁后每层 3% 生成事件跟随单位、商店随机 1 件免费 */
	private static final String SAVIOR_REWARD_UNLOCKED = "savior_reward_unlocked";
	/** 成就「背包客」解锁开关：解锁后主背包与所有已获得背包容量 +1 排（跨局永久） */
	private static final String BACKPACKER_UNLOCKED = "backpacker_unlocked";

	/** 成就「我爱读书」→「超级卷轴」解锁开关（解锁后击杀天狗 20% 概率掉落） */
	private static final String SUPER_SCROLL_UNLOCKED = "super_scroll_unlocked";

	//******** 成就解锁门控·第二期（2026-10-05）********

	/** 成就「神王降临」：解锁后用神王之剑击杀 BOSS 自动升阶 */
	private static final String GODKING_DESCENT_UNLOCKED = "godking_descent_unlocked";
	/** 成就「挖坟掘墓」：解锁后坟墓与土堆各多 roll 一次奖励 */
	private static final String GRAVE_ROBBER_UNLOCKED = "grave_robber_unlocked";
	/** 成就「王的后代」：解锁后宠物饲料可直接复活死亡宠物史莱姆 */
	private static final String KING_DESCENDANT_UNLOCKED = "king_descendant_unlocked";
	/** 成就「百词斩」：解锁后词条默认上限 6（神器 4），商人解锁第 7（神器 5） */
	private static final String HUNDRED_AFFIX_UNLOCKED = "hundred_affix_unlocked";

	/** 成就「鉴查百剑」→「传奇剑袋」解锁开关（解锁后经 4 条途径产出） */
	private static final String LEGENDARY_SWORD_BAG_UNLOCKED = "legendary_sword_bag_unlocked";

	/** 2026-12-10 地牢之奕独立模式：累计胜场、最高波次、上次领取每日首胜奖励的日期 */
	private static final String CHESS_STANDALONE_WINS = "chess_standalone_wins";
	private static final String CHESS_STANDALONE_BEST_WAVE = "chess_standalone_best_wave";
	private static final String CHESS_DAILY_WIN_DAY = "chess_daily_win_day";
	private static final String CHESS_STANDALONE_RUNS = "chess_standalone_runs";

	//******** 成就解锁门控·第三期（观察者防守模式，2026-10-12）********

	/** 成就「速战速决」：解锁后玩家放置的怪物生成时 50% 概率获得速度 2 回合 */
	private static final String SPEEDY_VICTORY_UNLOCKED = "speedy_victory_unlocked";
	/** 成就「陷阱大师」：解锁强化飞镖陷阱、毒镖陷阱（两个陷阱仅此途径解锁，不进箱子掉落池） */
	private static final String TRAP_MASTER_UNLOCKED = "trap_master_unlocked";
	/** 成就「怪物大师」：金宝箱已发放标记（成就只解锁一次；此为双保险，防重复发箱） */
	private static final String MONSTER_MASTER_UNLOCKED = "monster_master_unlocked";

	//******** 成就解锁门控·第五期（成就解锁怪物形态，2026-10-14）********

	/** 成就「怪物之王」解锁开关 */
	private static final String MONSTER_KING_UNLOCKED = "monster_king_unlocked";
	/** 成就「怪物潜能」解锁开关 */
	private static final String MONSTER_POTENTIAL_UNLOCKED = "monster_potential_unlocked";
	/** 成就「超越天堂」解锁开关（击杀普奇/天堂制造解锁怪物挑战高阶池「普奇」） */
	private static final String BEYOND_HEAVEN_UNLOCKED = "beyond_heaven_unlocked";

	//成就「过激忘词」奖励：解锁后每局开局，初始武器或护甲随机一件 +1 条词条（女猎手为弓）
	private static final String FORGET_WORD_UNLOCKED = "forget_word_unlocked";
	/** 成就「怪物潜能」跨局已击杀的主线 BOSS 类简名集合 */
	private static final String MOB_FORM_BOSSES_SLAIN = "mob_form_bosses_slain";

	//******** 主界面皮肤系统（2026-10-27）********

	/** 当前使用的主界面皮肤：0=经典 / 1=幽窟晶光 / 2=终焉龙焰 */
	private static final String TITLE_SKIN = "title_skin";
	/** 皮肤A（幽窟晶光）是否已解锁：≥9 挑战通关 */
	private static final String SKIN_A_UNLOCKED = "skin_a_unlocked";
	/** 皮肤B（终焉龙焰）是否已解锁：12 挑战通关 */
	private static final String SKIN_B_UNLOCKED = "skin_b_unlocked";
	/** 皮肤D（克苏鲁王座）是否已解锁：击败克苏鲁（GOD_OF_ME 徽章） */
	private static final String SKIN_D_UNLOCKED = "skin_d_unlocked";
	/** 击败克苏鲁时的英雄职业（枚举名）：王座坐姿用；旧档缺键 = 空，按排行榜追溯 */
	private static final String SKIN_D_HERO_CLASS = "skin_d_hero_class";
	private static final String SKIN_D_SUCCUBUS = "skin_d_succubus";
	public static final String SUCCUBUS_DOLL = "succubus_doll";
	private static final String SUCCUBUS_X = "succubus_doll_x";
	private static final String SUCCUBUS_Y = "succubus_doll_y";
	/** 主界面玩偶是否已解锁：12 挑战通关（与皮肤B同时） */
	private static final String DOLL_UNLOCKED = "doll_unlocked";
	/** 成就「地牢之王」货币奖励（10000营地金币+20护符）是否已发放：一次性标记，防 syncMetaUnlocks 重放重复发钱（2026-11-04） */
	private static final String DUNGEON_KING_REWARDS_DONE = "dungeon_king_rewards_done";
	/** 成就「百战屠神」奖励是否已结算：一次性标记，防 syncMetaUnlocks 重放（解锁超级饰品 或 一次性10000营地金币）（2026-11-04） */
	private static final String BOSS_HUNTER_REWARD_DONE = "boss_hunter_reward_done";

	//******** 超级饰品系统（2026-10-29）********

	/** 超级饰品总开关是否已解锁：正常模式击败克苏鲁（GOD_OF_ME） */
	private static final String SUPER_TRINKETS_UNLOCKED = "super_trinkets_unlocked";
	/** 精灵之树已随机解锁的超级饰品类全名（超*3） */
	private static final String TREE_SUPER_TRINKETS = "tree_super_trinkets";
	/** 精灵之树上次每日解锁的本地天数（epoch day） */
	private static final String TREE_SUPER_LAST_DAY = "tree_super_last_day";
	/** 是否已用不灭之心向精灵首领换过精灵之树种（全局仅一次） */
	private static final String ELF_TREE_SEED_GIVEN = "elf_tree_seed_given";
	/** 精灵之树成熟时是否已触发「5 个随机种子 + 解锁专属事件房」（全局仅一次） */
	private static final String ELF_TREE_EVENT_UNLOCKED = "elf_tree_event_unlocked";
	/** 历史最高「通关时开启的挑战数」：用于皮肤窗展示与老玩家追溯 */
	private static final String BEST_WON_CHALLENGES = "best_won_challenges";
	/** 玩偶相对坐标（0~1，相对可移动区域；-1 = 未设置，使用默认右下角） */
	private static final String DOLL_REL_X = "doll_rel_x";
	private static final String DOLL_REL_Y = "doll_rel_y";

	/** 皮肤A解锁阈值 */
	public static final int SKIN_A_CHALLENGE_REQ = 9;
	/** 皮肤B / 玩偶解锁阈值 */
	public static final int SKIN_B_CHALLENGE_REQ = 12;

	//******** 成就解锁门控·第六期（2026-10-18）********

	/** 成就「绝世天骄」解锁开关：解锁后传说天赋选择窗每个天赋可刷新 2 次（默认 1 次） */
	private static final String PEERLESS_GENIUS_UNLOCKED = "peerless_genius_unlocked";


	private static boolean loaded = false;
	private static boolean saveNeeded = false;


	/** 营地金币余额（跨局永久） */
	private static int bankedGold = 0;

	/** 护符货币（跨局永久；旧档缺键 = 0） */
	private static int yendorCharms = 0;

	/** 护符收支流水：每条 "时间戳|±数量|来源"，时间戳定长 13 位所以字典序 = 时间序 */
	private static final ArrayList<String> charmLog = new ArrayList<>();

	/** 已购买的人物皮肤 id（跨局永久；旧档缺键 = 空） */
	private static final ArrayList<String> heroSkinsOwned = new ArrayList<>();
	/** 各职业当前装备的皮肤，条目 "职业名|皮肤id"（跨局永久；旧档缺键 = 未装备） */
	private static final ArrayList<String> heroSkinEquipped = new ArrayList<>();
	/**
	 * 流水最多留多少条（多了丢最早的，免得 meta.dat 无限长）。
	 * 2026-11-01 从 40 抬到 200：护符刷量的历史判定要在整份流水里找 10 分钟窗口，
	 * 40 条一刷就滚掉，等于查不到历史。
	 */
	private static final int CHARM_LOG_MAX = 200;

	/** 护符刷量判定窗口：滚动 10 分钟 */
	public static final long CHARM_BURST_WINDOW = 10L * 60L * 1000L;
	/** 护符刷量判定阈值：窗口内获得超过它就触发反作弊（玩家口径 2026-11-01） */
	public static final int CHARM_BURST_LIMIT = 15;
	/** 导入进来的流水条目来源前缀：这类「获得」不计入刷量口径（玩家口径：花园导入的不算） */
	public static final String CHARM_IMPORT_TAG = "导入·";
	/** 「护符道具」来源：使用护符道具换来的护符同样不计入口径（玩家口径 2026-11-01：控制台/道具刷的也不算） */
	public static final String CHARM_ITEM_SOURCE = "护符道具";
	/**
	 * 成就奖励来源标记：一次性成就奖励（地牢之王 20 护符等）不是刷量，
	 * 不计入 10 分钟窗口统计 —— 否则正常解锁「地牢之王」就会被判作弊并删档（2026-11-06 玩家报）。
	 */
	public static final String CHARM_ACHIEVEMENT_TAG = "成就奖励";

	/** 围攻事件是否已完成（跨局永久）：决定营地弓箭手是否出现、第9层围攻通道是否改为概率出现 */
	private static boolean siegeCompleted = false;

	/** 雪原「残破的雪人」事件房：全局首次是否已出现（跨局永久；旧档缺键 = false） */
	private static boolean snowmanEventSeen = false;
	private static boolean gululuEventSeen = false;

	/** 雪原主题连局计数（跨局永久；新局命中雪原 +1，未命中清零；旧档缺键 = 0） */
	private static int snowfieldStreak = 0;

	/** 黑暗骑士兽人：全局首次击杀是否已发生（跨局永久；旧档缺键 = false，不追溯旧击杀） */
	private static boolean darkKnightArmorDropped = false;

	/** 成就「词缀之剑」是否已解锁（跨局永久；门控 BOSS 层掉落） */
	private static boolean wordSwordUnlocked = false;

	/** 成就「新华字典」是否已解锁（跨局永久；门控非 BOSS 层刷新） */
	private static boolean xinhuaDictUnlocked = false;

	/** 成就「空手道」是否已解锁（跨局永久；门控双甲内容） */
	private static boolean karateUnlocked = false;

	/** 成就「精灵救世主」奖励是否已解锁（跨局永久；门控跟随单位 + 商店免费） */
	private static boolean saviorRewardUnlocked = false;

	/** 成就「背包客」是否已解锁（跨局永久；门控背包容量 +1 排） */
	private static boolean backpackerUnlocked = false;

	private static boolean superScrollUnlocked = false;

	//成就解锁门控·第二期
	private static boolean godkingDescentUnlocked = false;
	private static boolean graveRobberUnlocked = false;
	private static boolean kingDescendantUnlocked = false;
	private static boolean hundredAffixUnlocked = false;
	/** 成就「鉴查百剑」是否已解锁（跨局永久；门控传奇剑袋 4 条产出途径） */
	private static boolean legendarySwordBagUnlocked = false;

	/** 2026-12-10 地牢之奕独立模式永久记录 */
	private static int chessStandaloneWins = 0;
	private static int chessStandaloneBestWave = 0;
	private static int chessDailyWinDay = -1;
	private static int chessStandaloneRuns = 0;

	//成就解锁门控·第三期（观察者防守模式）
	/** 成就「速战速决」是否已解锁（跨局永久；门控"放置怪物 50% 速度 2 回合"） */
	private static boolean speedyVictoryUnlocked = false;
	/** 成就「陷阱大师」是否已解锁（跨局永久；门控两个仅成就解锁的陷阱） */
	private static boolean trapMasterUnlocked = false;
	/** 成就「怪物大师」金宝箱是否已发放（跨局永久；防重复发放） */
	private static boolean monsterMasterUnlocked = false;

	//成就解锁门控·第五期（成就解锁怪物形态，2026-10-14）
	/** 成就「怪物之王」是否已解锁（跨局永久；门控黄金老鼠守卫进化 + 鼠王进池） */
	private static boolean monsterKingUnlocked = false;
	/** 成就「怪物潜能」是否已解锁（跨局永久；门控小能量史莱姆进池） */
	private static boolean monsterPotentialUnlocked = false;
	private static boolean beyondHeavenUnlocked = false;
	private static boolean forgetWordUnlocked = false;
	/** 成就「绝世天骄」是否已解锁（跨局永久；门控传说天赋选择窗刷新次数 1→2） */
	private static boolean peerlessGeniusUnlocked = false;
	/** 成就「怪物潜能」跨局已击杀的主线 BOSS 类简名 */
	private static LinkedHashSet<String> mobFormBossesSlain = new LinkedHashSet<>();

	//******** 主界面皮肤系统（2026-10-27）********
	/** 当前主界面皮肤（0/1/2/3/4） */
	private static int titleSkin = 0;
	/** 皮肤A是否已解锁 */
	private static boolean skinAUnlocked = false;
	/** 皮肤B是否已解锁 */
	private static boolean skinBUnlocked = false;
	/** 皮肤D（克苏鲁王座）是否已解锁 */
	private static boolean skinDUnlocked = false;
	/** 击败克苏鲁时的英雄职业（枚举名；"" = 旧档未记录，按排行榜追溯） */
	private static String skinDHeroClass = "";
	private static boolean skinDSuccubus, succubusDoll;
	private static float succubusX = -1f, succubusY = -1f;
	/** 主界面玩偶是否已解锁 */
	private static boolean dollUnlocked = false;
	/** 成就「地牢之王」货币奖励是否已发放过（一次性标记，只防重复发钱，不影响皮肤解锁的幂等重放） */
	private static boolean dungeonKingRewardsDone = false;
	/** 成就「百战屠神」奖励是否已结算过（一次性标记：解锁超级饰品 与 发金币互斥，二者只走其一） */
	private static boolean bossHunterRewardDone = false;
	/** 超级饰品总开关是否已解锁 */
	private static boolean superTrinketsUnlocked = false;
	/** 精灵之树已随机解锁的超级饰品类全名 */
	private static final LinkedHashSet<String> treeSuperTrinkets = new LinkedHashSet<>();
	/** 精灵之树上次每日解锁的本地天数；-1 = 从未解锁 */
	private static long treeSuperLastDay = -1;
	/** 不灭之心换树种子是否已完成（全局一次） */
	private static boolean elfTreeSeedGiven = false;
	/** 精灵之树成熟事件是否已触发（全局一次） */
	private static boolean elfTreeEventUnlocked = false;
	/** 历史最高通关挑战数（0~12） */
	private static int bestWonChallenges = 0;
	/** 玩偶相对坐标；-1 = 未设置 */
	private static float dollRelX = -1f;
	private static float dollRelY = -1f;

	//******** 成就解锁门控·第四期（2026-10-12）********

	/** 成就「大道至简」：解锁后「罡气护符」饰品进入饰品池（仅炼金/嬗变等饰品产出途径） */
	private static final String GAS_TALISMAN_UNLOCKED = "gas_talisman_unlocked";
	private static boolean gasTalismanUnlocked = false;

	/** 任务系统状态（由 quests 包自行序列化/反序列化，此处仅负责存取） */
	private static Bundle questData = new Bundle();

	/** 花园系统状态（由 garden 包自行序列化/反序列化，此处仅负责存取） */
	private static Bundle gardenData = new Bundle();

	/** 待交付清单：营地购买后累加，下一局开局发放一次后立即清空（避免反复生效） */
	private static LinkedHashMap<String,Integer> pendingItems = new LinkedHashMap<>();

	/** 已解锁武器：解锁后永久生效（死亡笔记恢复原掉落权重等） */
	private static LinkedHashSet<String> unlockedWeapons = new LinkedHashSet<>();

	/** 克苏鲁池：已永久解锁的护甲类简名（未解锁不进图鉴掉落池） */
	private static LinkedHashSet<String> unlockedArmors = new LinkedHashSet<>();
	/** 「终焉霸神」旧档补发是否已执行（防每次启动重抽高级池） */
	private static boolean cthulhuArmorBackfillDone = false;

	/** 已解锁传说天赋：存枚举常量名（不是序号，改枚举顺序不错位） */
	private static LinkedHashSet<String> unlockedTalents = new LinkedHashSet<>();

	/** 观察者模式已解锁的怪物/陷阱（类简名；2026-10-10 观察者怪物箱与解锁） */
	private static LinkedHashSet<String> unlockedSpectator = new LinkedHashSet<>();

	/** 两个传说陷阱是否已完成「撤回默认解锁」的一次性迁移（2026-11-02） */
	private static boolean spectatorLegendaryTrapsRelocked = false;

	/** 可叠加天赋的层数：枚举名 → 层数（私房钱 / 能量代还这类"可重复获得"的天赋靠它记账） */
	private static LinkedHashMap<String,Integer> talentStacks = new LinkedHashMap<>();

	/** 已完成局数（死亡/胜利结算各 +1） */
	private static int runsFinished = 0;

	//新手引导（2026-11-05）：全局永久标记（旧档无此键 → false，老档玩家已有新手保护口径兜底）
	private static boolean guideArrowDone = false;
	private static boolean guideScrollDone = false;

	/** 随机栏内容对应的局数戳 */
	private static int shopStamp = -1;

	/** 随机栏上次重掷的时间戳（毫秒）；0 = 未知（旧档），此时只按局数戳判定 */
	private static long shopTime = 0;

	/** 随机栏内容（编码字符串） */
	private static ArrayList<String> shopSlots = new ArrayList<>();

	/** 本刷新周期内已购买的固定商品（类简名） */
	private static LinkedHashSet<String> shopGoodsSold = new LinkedHashSet<>();

	/**
	 * 幂等加载：重复调用无副作用。
	 * 文件不存在或损坏时视为新档（bankedGold = 0），不抛异常，保证旧档兼容。
	 */
	public static void loadGlobal(){
		if (loaded){
			return;
		}

		Bundle bundle;
		if (FileUtils.fileExists( META_FILE )){
			//文件存在（非空）：解析失败即视为「损坏档」，与"新档"区分开
			try {
				bundle = FileUtils.bundleFromFile( META_FILE );
			} catch (IOException e){
				loadCorrupted = true;
				ShatteredPixelDungeon.reportException( e );
				bundle = new Bundle();
			}
		} else {
			//文件不存在或为空：正常新档
			bundle = new Bundle();
		}

		bankedGold = bundle.contains( BANKED_GOLD ) ? bundle.getInt( BANKED_GOLD ) : 0;
		yendorCharms = bundle.contains( YENDOR_CHARMS ) ? Math.max( 0, bundle.getInt( YENDOR_CHARMS ) ) : 0;
		//护符流水（旧档无此键 → 空）
		charmLog.clear();
		if (bundle.contains( CHARM_LOG )){
			for (String entry : bundle.getStringArray( CHARM_LOG )){
				if (entry != null && !entry.isEmpty() && charmLog.size() < CHARM_LOG_MAX){
					charmLog.add( entry );
				}
			}
		}
		//人物皮肤：已购买列表与各职业装备状态（旧档无键 → 空，不崩溃）
		abyssReceipts.clear();
		mergeAbyssReceipts(bundle);
		heroSkinsOwned.clear();
		if (bundle.contains( HERO_SKINS_OWNED )){
			for (String id : bundle.getStringArray( HERO_SKINS_OWNED )){
				if (id != null && !id.isEmpty() && !heroSkinsOwned.contains( id )){
					heroSkinsOwned.add( id );
				}
			}
		}
		heroSkinEquipped.clear();
		if (bundle.contains( HERO_SKIN_EQUIPPED )){
			for (String entry : bundle.getStringArray( HERO_SKIN_EQUIPPED )){
				if (entry != null && !entry.isEmpty() && !heroSkinEquipped.contains( entry )){
					heroSkinEquipped.add( entry );
				}
			}
		}
		siegeCompleted = bundle.contains( SIEGE_COMPLETED ) && bundle.getBoolean( SIEGE_COMPLETED );
		snowmanEventSeen = bundle.contains( SNOWMAN_EVENT_SEEN ) && bundle.getBoolean( SNOWMAN_EVENT_SEEN );
		gululuEventSeen = bundle.contains( GULULU_EVENT_SEEN ) && bundle.getBoolean( GULULU_EVENT_SEEN );
		demonHumanEventSeen = bundle.contains( DEMON_HUMAN_EVENT_SEEN ) && bundle.getBoolean( DEMON_HUMAN_EVENT_SEEN );
		//雪原连局计数（旧档无此键 → 0；脏数据 clamp 到 >= 0，避免负数把概率指数放大）
		snowfieldStreak = bundle.contains( SNOWFIELD_STREAK ) ? Math.max( 0, bundle.getInt( SNOWFIELD_STREAK ) ) : 0;
		darkKnightArmorDropped = bundle.contains( DARK_KNIGHT_ARMOR_DROPPED ) && bundle.getBoolean( DARK_KNIGHT_ARMOR_DROPPED );

		//成就解锁门控（旧档无此键 → 默认 false，不崩溃）
		wordSwordUnlocked = bundle.contains( WORD_SWORD_UNLOCKED ) && bundle.getBoolean( WORD_SWORD_UNLOCKED );
		xinhuaDictUnlocked = bundle.contains( XINHUA_DICT_UNLOCKED ) && bundle.getBoolean( XINHUA_DICT_UNLOCKED );
		karateUnlocked = bundle.contains( KARATE_UNLOCKED ) && bundle.getBoolean( KARATE_UNLOCKED );
		saviorRewardUnlocked = bundle.contains( SAVIOR_REWARD_UNLOCKED ) && bundle.getBoolean( SAVIOR_REWARD_UNLOCKED );
		backpackerUnlocked = bundle.contains( BACKPACKER_UNLOCKED ) && bundle.getBoolean( BACKPACKER_UNLOCKED );
		superScrollUnlocked = bundle.contains( SUPER_SCROLL_UNLOCKED ) && bundle.getBoolean( SUPER_SCROLL_UNLOCKED );
		godkingDescentUnlocked = bundle.contains( GODKING_DESCENT_UNLOCKED ) && bundle.getBoolean( GODKING_DESCENT_UNLOCKED );
		graveRobberUnlocked = bundle.contains( GRAVE_ROBBER_UNLOCKED ) && bundle.getBoolean( GRAVE_ROBBER_UNLOCKED );
		kingDescendantUnlocked = bundle.contains( KING_DESCENDANT_UNLOCKED ) && bundle.getBoolean( KING_DESCENDANT_UNLOCKED );
		hundredAffixUnlocked = bundle.contains( HUNDRED_AFFIX_UNLOCKED ) && bundle.getBoolean( HUNDRED_AFFIX_UNLOCKED );
		legendarySwordBagUnlocked = bundle.contains( LEGENDARY_SWORD_BAG_UNLOCKED ) && bundle.getBoolean( LEGENDARY_SWORD_BAG_UNLOCKED );
		speedyVictoryUnlocked = bundle.contains( SPEEDY_VICTORY_UNLOCKED ) && bundle.getBoolean( SPEEDY_VICTORY_UNLOCKED );
		trapMasterUnlocked = bundle.contains( TRAP_MASTER_UNLOCKED ) && bundle.getBoolean( TRAP_MASTER_UNLOCKED );
		monsterMasterUnlocked = bundle.contains( MONSTER_MASTER_UNLOCKED ) && bundle.getBoolean( MONSTER_MASTER_UNLOCKED );
		monsterKingUnlocked = bundle.contains( MONSTER_KING_UNLOCKED ) && bundle.getBoolean( MONSTER_KING_UNLOCKED );
		monsterPotentialUnlocked = bundle.contains( MONSTER_POTENTIAL_UNLOCKED ) && bundle.getBoolean( MONSTER_POTENTIAL_UNLOCKED );
		beyondHeavenUnlocked = bundle.contains( BEYOND_HEAVEN_UNLOCKED ) && bundle.getBoolean( BEYOND_HEAVEN_UNLOCKED );
		forgetWordUnlocked = bundle.contains( FORGET_WORD_UNLOCKED ) && bundle.getBoolean( FORGET_WORD_UNLOCKED );
		chessStandaloneWins = bundle.contains( CHESS_STANDALONE_WINS )
				? Math.max( 0, bundle.getInt( CHESS_STANDALONE_WINS ) ) : 0;
		chessStandaloneBestWave = bundle.contains( CHESS_STANDALONE_BEST_WAVE )
				? Math.max( 0, bundle.getInt( CHESS_STANDALONE_BEST_WAVE ) ) : 0;
		chessDailyWinDay = bundle.contains( CHESS_DAILY_WIN_DAY )
				? bundle.getInt( CHESS_DAILY_WIN_DAY ) : -1;
		chessStandaloneRuns = bundle.contains( CHESS_STANDALONE_RUNS )
				? Math.max( 0, bundle.getInt( CHESS_STANDALONE_RUNS ) ) : 0;
		peerlessGeniusUnlocked = bundle.contains( PEERLESS_GENIUS_UNLOCKED ) && bundle.getBoolean( PEERLESS_GENIUS_UNLOCKED );
		mobFormBossesSlain.clear();
		if (bundle.contains( MOB_FORM_BOSSES_SLAIN )){
			//旧档存的是 BOSS 类名：统一归一成深度槽位（同槽位只算一次），替代 BOSS 与原版等价
			for (String name : bundle.getStringArray( MOB_FORM_BOSSES_SLAIN )){
				String slot = Badges.mobFormBossSlot( name );
				mobFormBossesSlain.add( slot != null ? slot : name );
			}
		}
		gasTalismanUnlocked = bundle.contains( GAS_TALISMAN_UNLOCKED ) && bundle.getBoolean( GAS_TALISMAN_UNLOCKED );

		//主界面皮肤系统（旧档无这些键 → 经典皮肤 / 未解锁 / 默认位置）
		titleSkin = bundle.contains( TITLE_SKIN ) ? bundle.getInt( TITLE_SKIN ) : 0;
		if (titleSkin < 0 || titleSkin > 4) titleSkin = 0;
		skinAUnlocked = bundle.contains( SKIN_A_UNLOCKED ) && bundle.getBoolean( SKIN_A_UNLOCKED );
		skinBUnlocked = bundle.contains( SKIN_B_UNLOCKED ) && bundle.getBoolean( SKIN_B_UNLOCKED );
		skinDUnlocked = bundle.contains( SKIN_D_UNLOCKED ) && bundle.getBoolean( SKIN_D_UNLOCKED );
		//王座坐姿职业：旧档缺键 = 空，读完徽章后按排行榜追溯回填
		skinDHeroClass = bundle.contains( SKIN_D_HERO_CLASS ) ? bundle.getString( SKIN_D_HERO_CLASS ) : "";
		if (skinDHeroClass == null) skinDHeroClass = "";
		skinDSuccubus = bundle.getBoolean(SKIN_D_SUCCUBUS) && HeroClass.ELEMENTAL_ELF.name().equals(skinDHeroClass);
		succubusDoll = bundle.getBoolean(SUCCUBUS_DOLL);
		succubusX = dollCoordinate(bundle, SUCCUBUS_X);
		succubusY = dollCoordinate(bundle, SUCCUBUS_Y);
		dollUnlocked = bundle.contains( DOLL_UNLOCKED ) && bundle.getBoolean( DOLL_UNLOCKED );
		dungeonKingRewardsDone = bundle.contains( DUNGEON_KING_REWARDS_DONE ) && bundle.getBoolean( DUNGEON_KING_REWARDS_DONE );
		bossHunterRewardDone = bundle.contains( BOSS_HUNTER_REWARD_DONE ) && bundle.getBoolean( BOSS_HUNTER_REWARD_DONE );
		superTrinketsUnlocked = bundle.contains( SUPER_TRINKETS_UNLOCKED ) && bundle.getBoolean( SUPER_TRINKETS_UNLOCKED );
		treeSuperTrinkets.clear();
		if (bundle.contains( TREE_SUPER_TRINKETS )) {
			treeSuperTrinkets.addAll(Arrays.asList(bundle.getStringArray( TREE_SUPER_TRINKETS )));
		}
		treeSuperLastDay = bundle.contains( TREE_SUPER_LAST_DAY ) ? bundle.getLong( TREE_SUPER_LAST_DAY ) : -1L;
		elfTreeSeedGiven = bundle.contains( ELF_TREE_SEED_GIVEN ) && bundle.getBoolean( ELF_TREE_SEED_GIVEN );
		elfTreeEventUnlocked = bundle.contains( ELF_TREE_EVENT_UNLOCKED ) && bundle.getBoolean( ELF_TREE_EVENT_UNLOCKED );
		bestWonChallenges = bundle.contains( BEST_WON_CHALLENGES ) ? bundle.getInt( BEST_WON_CHALLENGES ) : 0;
		if (bestWonChallenges < 0) bestWonChallenges = 0;
		if (bestWonChallenges > Challenges.MAX_CHALS) bestWonChallenges = Challenges.MAX_CHALS;
		dollRelX = bundle.contains( DOLL_REL_X ) ? bundle.getFloat( DOLL_REL_X ) : -1f;
		dollRelY = bundle.contains( DOLL_REL_Y ) ? bundle.getFloat( DOLL_REL_Y ) : -1f;

		questData = bundle.contains( QUEST_DATA ) ? bundle.getBundle( QUEST_DATA ) : new Bundle();
		gardenData = bundle.contains( GARDEN_DATA ) ? bundle.getBundle( GARDEN_DATA ) : new Bundle();

		//记一笔「这次启动」：花园靠「两次启动隔了多久」决定要不要长草（见 GardenData.noteLaunch）
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.noteLaunch();

		//待交付清单（旧档无此键 → 空；脏数据条目跳过，不阻断加载）
		pendingItems.clear();
		if (bundle.contains( PENDING_ITEMS )){
			for (String entry : bundle.getStringArray( PENDING_ITEMS )){
				if (entry == null) continue;
				int sep = entry.lastIndexOf( PENDING_SEP );
				if (sep <= 0 || sep >= entry.length()-1) continue;
				try {
					pendingItems.put( entry.substring(0, sep), Integer.parseInt( entry.substring(sep+1) ) );
				} catch (NumberFormatException e){
					//旧档/异常数据：忽略该条
				}
			}
		}

		//已解锁武器（旧档无此键 → 空）
		unlockedWeapons.clear();
		if (bundle.contains( UNLOCKED_WEAPONS )){
			unlockedWeapons.addAll( Arrays.asList( bundle.getStringArray( UNLOCKED_WEAPONS ) ) );
		}

		//克苏鲁池解锁护甲（旧档无此键 → 空）
		unlockedArmors.clear();
		if (bundle.contains( UNLOCKED_ARMORS )){
			for (String armor : bundle.getStringArray( UNLOCKED_ARMORS )){
				if (armor != null && !armor.isEmpty()){
					unlockedArmors.add( armor );
				}
			}
		}
		cthulhuArmorBackfillDone = bundle.contains( CTHULHU_ARMOR_BACKFILL_DONE )
				&& bundle.getBoolean( CTHULHU_ARMOR_BACKFILL_DONE );

		//已解锁传说天赋（旧档无此键 → 空：老玩家要重新在花园领悟）
		unlockedTalents.clear();
		if (bundle.contains( UNLOCKED_TALENTS )){
			unlockedTalents.addAll( Arrays.asList( bundle.getStringArray( UNLOCKED_TALENTS ) ) );
		}

		//观察者模式解锁（旧档无此键 → 空：白名单由 SpectatorUnlock.ensureDefaults 补）
		unlockedSpectator.clear();
		if (bundle.contains( UNLOCKED_SPECTATOR )){
			unlockedSpectator.addAll( Arrays.asList( bundle.getStringArray( UNLOCKED_SPECTATOR ) ) );
		}
		spectatorLegendaryTrapsRelocked = bundle.contains( SPECTATOR_LEGENDARY_TRAPS_RELOCKED )
				&& bundle.getBoolean( SPECTATOR_LEGENDARY_TRAPS_RELOCKED );

		//可叠加天赋层数（旧档无此键 → 空）
		talentStacks.clear();
		if (bundle.contains( TALENT_STACKS )){
			for (String entry : bundle.getStringArray( TALENT_STACKS )){
				int sep = entry == null ? -1 : entry.lastIndexOf( PENDING_SEP );
				if (sep <= 0){
					continue;
				}
				try {
					talentStacks.put( entry.substring( 0, sep ), Integer.parseInt( entry.substring( sep + 1 ) ) );
				} catch (NumberFormatException ignored){}
			}
		}

		//已完成局数 / 随机栏（旧档无此键 → 0 / -1 / 0 / 空）
		runsFinished = bundle.contains( RUNS_FINISHED ) ? bundle.getInt( RUNS_FINISHED ) : 0;
		//新手引导全局标记（旧档无此键 → false）
		guideArrowDone = bundle.contains( GUIDE_ARROW_DONE ) && bundle.getBoolean( GUIDE_ARROW_DONE );
		guideScrollDone = bundle.contains( GUIDE_SCROLL_DONE ) && bundle.getBoolean( GUIDE_SCROLL_DONE );
		shopStamp = bundle.contains( SHOP_STAMP ) ? bundle.getInt( SHOP_STAMP ) : -1;
		shopTime = bundle.contains( SHOP_TIME ) ? bundle.getLong( SHOP_TIME ) : 0;
		shopSlots.clear();
		if (bundle.contains( SHOP_SLOTS )){
			for (String entry : bundle.getStringArray( SHOP_SLOTS )){
				if (entry != null && !entry.isEmpty()){
					shopSlots.add( entry );
				}
			}
		}
		//本周期已购固定商品（旧档无此键 → 空：可再买一次）
		shopGoodsSold.clear();
		if (bundle.contains( SHOP_GOODS_SOLD )){
			shopGoodsSold.addAll( Arrays.asList( bundle.getStringArray( SHOP_GOODS_SOLD ) ) );
		}


		loaded = true;
		if (NewbieProtection.loadGlobal(bundle, runsFinished)) saveNeeded = true;

		//成就解锁效果统一兜底（2026-10-27）：以徽章为唯一真值回填全部内容开关。
		//徽章（badges.dat）与开关（meta.dat）是两份文件，任一落盘失败都会造成
		//「成就已解锁但效果不生效」；这里在读完 meta.dat 后补齐，旧档也一并修复。
		Badges.syncMetaUnlocks();

		//超级饰品旧档补解锁（2026-10-29）：以「我即是神」徽章为唯一真值。
		//此前已击杀克苏鲁但 meta.dat 没有新开关键的老档，读档后直接补上，不必再杀一次。
		if (!superTrinketsUnlocked && Badges.isUnlocked( Badges.Badge.GOD_OF_ME )){
			superTrinketsUnlocked = true;
			saveNeeded = true;
		}

		//「终焉霸神」旧档补发（2026-10-29）：只对加载时已拥有该成就的玩家执行一次，
		//普通池全解锁 + 高级池随机一件解锁；新达成者由 CthulhuArmorPool.onCthulhuSlain 处理。
		com.shatteredpixel.shatteredpixeldungeon.items.armor.CthulhuArmorPool
				.backfillExistingAchieverIfNeeded();

		//主界面皮肤：老玩家按排行榜历史战绩追溯解锁（幂等；读盘失败时静默跳过）
		backfillTitleSkinUnlocks();

		//皮肤D王座坐姿：旧档没有记录时，从排行榜里找出击败克苏鲁的那局回填职业（幂等）
		backfillSkinDHeroClass();
	}

	/** 本次加载是否读到了损坏档（文件存在但无法解析）：供诊断/提示使用。 */
	public static boolean loadCorrupted(){
		return loadCorrupted;
	}

	public static void saveGlobal(){
		saveGlobal(false);
	}

	public static boolean hasPendingSave(){
		return saveNeeded;
	}

	/**
	 * force = false 时仅在存在脏数据时写盘；force = true 时强制写盘。
	 * 写入失败仅上报异常，不阻断游戏流程（脏标记保留，下次重试）。
	 */
	public static void saveGlobal(boolean force){
		if (!force && !saveNeeded){
			return;
		}

		Bundle bundle = new Bundle();
		bundle.put( BANKED_GOLD, bankedGold );
		bundle.put( YENDOR_CHARMS, yendorCharms );
		bundle.put( CHARM_LOG, charmLog.toArray( new String[0] ) );
		bundle.put( HERO_SKINS_OWNED, heroSkinsOwned.toArray( new String[0] ) );
		bundle.put( ABYSS_RECEIPTS, abyssReceipts.toArray( new String[0] ) );
		bundle.put( HERO_SKIN_EQUIPPED, heroSkinEquipped.toArray( new String[0] ) );
		bundle.put( SIEGE_COMPLETED, siegeCompleted );
		bundle.put( SNOWMAN_EVENT_SEEN, snowmanEventSeen );
		bundle.put( GULULU_EVENT_SEEN, gululuEventSeen );
		bundle.put( DEMON_HUMAN_EVENT_SEEN, demonHumanEventSeen );
		bundle.put( SNOWFIELD_STREAK, snowfieldStreak );
		bundle.put( DARK_KNIGHT_ARMOR_DROPPED, darkKnightArmorDropped );
		bundle.put( WORD_SWORD_UNLOCKED, wordSwordUnlocked );
		bundle.put( XINHUA_DICT_UNLOCKED, xinhuaDictUnlocked );
		bundle.put( KARATE_UNLOCKED, karateUnlocked );
		bundle.put( SAVIOR_REWARD_UNLOCKED, saviorRewardUnlocked );
		bundle.put( BACKPACKER_UNLOCKED, backpackerUnlocked );
		bundle.put( SUPER_SCROLL_UNLOCKED, superScrollUnlocked );
		bundle.put( GODKING_DESCENT_UNLOCKED, godkingDescentUnlocked );
		bundle.put( GRAVE_ROBBER_UNLOCKED, graveRobberUnlocked );
		bundle.put( KING_DESCENDANT_UNLOCKED, kingDescendantUnlocked );
		bundle.put( HUNDRED_AFFIX_UNLOCKED, hundredAffixUnlocked );
		bundle.put( LEGENDARY_SWORD_BAG_UNLOCKED, legendarySwordBagUnlocked );
		bundle.put( SPEEDY_VICTORY_UNLOCKED, speedyVictoryUnlocked );
		bundle.put( TRAP_MASTER_UNLOCKED, trapMasterUnlocked );
		bundle.put( MONSTER_MASTER_UNLOCKED, monsterMasterUnlocked );
		bundle.put( MONSTER_KING_UNLOCKED, monsterKingUnlocked );
		bundle.put( MONSTER_POTENTIAL_UNLOCKED, monsterPotentialUnlocked );
		bundle.put( BEYOND_HEAVEN_UNLOCKED, beyondHeavenUnlocked );
		bundle.put( FORGET_WORD_UNLOCKED, forgetWordUnlocked );
		bundle.put( CHESS_STANDALONE_WINS, chessStandaloneWins );
		bundle.put( CHESS_STANDALONE_BEST_WAVE, chessStandaloneBestWave );
		bundle.put( CHESS_DAILY_WIN_DAY, chessDailyWinDay );
		bundle.put( CHESS_STANDALONE_RUNS, chessStandaloneRuns );
		bundle.put( PEERLESS_GENIUS_UNLOCKED, peerlessGeniusUnlocked );
		bundle.put( MOB_FORM_BOSSES_SLAIN, mobFormBossesSlain.toArray(new String[0]) );
		bundle.put( GAS_TALISMAN_UNLOCKED, gasTalismanUnlocked );

		//主界面皮肤系统
		bundle.put( TITLE_SKIN, titleSkin );
		bundle.put( SKIN_A_UNLOCKED, skinAUnlocked );
		bundle.put( SKIN_B_UNLOCKED, skinBUnlocked );
		bundle.put( SKIN_D_UNLOCKED, skinDUnlocked );
		bundle.put( SKIN_D_HERO_CLASS, skinDHeroClass );
		bundle.put(SKIN_D_SUCCUBUS, skinDSuccubus);
		bundle.put(SUCCUBUS_DOLL, succubusDoll);
		bundle.put(SUCCUBUS_X, succubusX);
		bundle.put(SUCCUBUS_Y, succubusY);
		bundle.put( DOLL_UNLOCKED, dollUnlocked );
		bundle.put( DUNGEON_KING_REWARDS_DONE, dungeonKingRewardsDone );
		bundle.put( BOSS_HUNTER_REWARD_DONE, bossHunterRewardDone );
		bundle.put( SUPER_TRINKETS_UNLOCKED, superTrinketsUnlocked );
		bundle.put( TREE_SUPER_TRINKETS, treeSuperTrinkets.toArray(new String[0]) );
		bundle.put( TREE_SUPER_LAST_DAY, treeSuperLastDay );
		bundle.put( ELF_TREE_SEED_GIVEN, elfTreeSeedGiven );
		bundle.put( ELF_TREE_EVENT_UNLOCKED, elfTreeEventUnlocked );
		bundle.put( BEST_WON_CHALLENGES, bestWonChallenges );
		bundle.put( DOLL_REL_X, dollRelX );
		bundle.put( DOLL_REL_Y, dollRelY );

		bundle.put( QUEST_DATA, questData );
		bundle.put( GARDEN_DATA, gardenData );

		//待交付清单编码为 "类简名:件数" 字符串数组
		String[] pending = new String[pendingItems.size()];
		int idx = 0;
		for (java.util.Map.Entry<String,Integer> e : pendingItems.entrySet()){
			pending[idx++] = e.getKey() + PENDING_SEP + e.getValue();
		}
		bundle.put( PENDING_ITEMS, pending );
		bundle.put( UNLOCKED_WEAPONS, unlockedWeapons.toArray(new String[0]) );
		bundle.put( UNLOCKED_ARMORS, unlockedArmors.toArray(new String[0]) );
		bundle.put( CTHULHU_ARMOR_BACKFILL_DONE, cthulhuArmorBackfillDone );
		bundle.put( UNLOCKED_TALENTS, unlockedTalents.toArray(new String[0]) );
		bundle.put( UNLOCKED_SPECTATOR, unlockedSpectator.toArray(new String[0]) );
		bundle.put( SPECTATOR_LEGENDARY_TRAPS_RELOCKED, spectatorLegendaryTrapsRelocked );

		//可叠加天赋层数同样编码为 "枚举名:层数"
		String[] stacks = new String[talentStacks.size()];
		idx = 0;
		for (java.util.Map.Entry<String,Integer> e : talentStacks.entrySet()){
			stacks[idx++] = e.getKey() + PENDING_SEP + e.getValue();
		}
		bundle.put( TALENT_STACKS, stacks );

		bundle.put( RUNS_FINISHED, runsFinished );
		NewbieProtection.storeGlobal(bundle);
		//新手引导全局标记
		bundle.put( GUIDE_ARROW_DONE, guideArrowDone );
		bundle.put( GUIDE_SCROLL_DONE, guideScrollDone );
		bundle.put( SHOP_STAMP, shopStamp );
		bundle.put( SHOP_TIME, shopTime );
		bundle.put( SHOP_SLOTS, shopSlots.toArray(new String[0]) );
		bundle.put( SHOP_GOODS_SOLD, shopGoodsSold.toArray(new String[0]) );


		//写盘前留档（P1 存档保护）：先保住磁盘上的原始字节，再落新档
		backupBeforeWrite();

		try {
			FileUtils.bundleToFile( META_FILE, bundle );
			saveNeeded = false;
			loadCorrupted = false;
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
		}
	}

	/**
	 * 写盘前留档（P1 存档保护）：
	 * <ul>
	 *   <li>常规：把当前 meta.dat 原样复制为 meta.dat.bak（保留上一版，便于人工回滚）；</li>
	 *   <li>命中损坏档：把无法解析的原始字节另存为 meta.dat.corrupt（只留一次）并复位标志，
	 *       避免"损坏档被静默当成新档写掉"后再也找不回原始数据。</li>
	 * </ul>
	 * 留档失败只上报异常，不阻断主流程。
	 */
	private static void backupBeforeWrite(){
		try {
			FileHandle src = FileUtils.getFileHandle( META_FILE );
			if (!src.exists() || src.length() <= 0){
				return;
			}
			if (loadCorrupted){
				FileUtils.getFileHandle( META_FILE_CORRUPT ).writeBytes( src.readBytes(), false );
				loadCorrupted = false;
			} else {
				FileUtils.getFileHandle( META_FILE_BAK ).writeBytes( src.readBytes(), false );
			}
		} catch (Exception e){
			ShatteredPixelDungeon.reportException( e );
		}
	}

	/** Only call on a decoded copy, never on the live local save. */
	public static void filterPortableMeta( Bundle copy ){
		if (copy.contains(GARDEN_DATA)){
			Bundle garden = copy.getBundle(GARDEN_DATA);
			if (garden.isNull()) copy.remove(GARDEN_DATA);
			else copy.put(GARDEN_DATA, GardenData.portableGarden(garden));
		}
		// A malformed list must not abort an otherwise recoverable backup mid-merge.
		for (String key : new String[]{ CHARM_LOG, HERO_SKINS_OWNED, HERO_SKIN_EQUIPPED, ABYSS_RECEIPTS,
				MOB_FORM_BOSSES_SLAIN, TREE_SUPER_TRINKETS, PENDING_ITEMS, UNLOCKED_WEAPONS, UNLOCKED_ARMORS,
				UNLOCKED_TALENTS, UNLOCKED_SPECTATOR, TALENT_STACKS }){
			if (copy.contains(key) && copy.getStringArray(key) == null) copy.remove(key);
		}
	}

	//*************************** 局外数据导入：取并集合并 ***************************

	/**
	 * 把外来 Bundle（别人导出的 meta.dat）合并进本机营地数据，一律"只增不减"。
	 * <p>
	 * 合并规则：
	 * <ul>
	 *   <li>金币 / 已完成局数 → 取较大值</li>
	 *   <li>围攻完成 + 6 个成就解锁开关 → 逻辑或</li>
	 *   <li>已解锁武器 → 取并集</li>
	 *   <li>待交付清单 → 同名取较大件数（不累加，防止反复导入刷物品）</li>
	 *   <li>任务数据 {@code quest_data}、商店随机栏 {@code shop_*} → 保留本机不合并</li>
	 * </ul>
	 * 先 loadGlobal 保证本机态已加载：saveGlobal 写的是内存态，
	 * 没加载就写等于拿默认值覆盖存档。
	 */
	public static void mergeGlobal( Bundle foreign ){
		if (foreign == null){
			return;
		}
		loadGlobal();

		boolean changed = false;

		//金币：取较大值
		if (foreign.contains( BANKED_GOLD )){
			int other = foreign.getInt( BANKED_GOLD );
			if (other > bankedGold){
				bankedGold = other;
				changed = true;
			}
		}

		//护符：与营地金币同口径，备份合并时取较大值
		if (foreign.contains( YENDOR_CHARMS )){
			int other = Math.max( 0, foreign.getInt( YENDOR_CHARMS ) );
			if (other > yendorCharms){
				yendorCharms = other;
				changed = true;
			}
		}

		//护符收支流水：整条去重取并集，按时间戳排序后留最近 CHARM_LOG_MAX 条
		//（余额取较大值，所以两边的流水都对不上账时，至少能看出各自是怎么来的）
		//2026-11-01：外来的条目一律打上「导入·」前缀 —— 导入进来的护符不计入刷量口径，
		//不打标就会拿别人那边的正常流水把本机判成刷护符
		if (foreign.contains( CHARM_LOG )){
			ArrayList<String> all = new ArrayList<>( charmLog );
			for (String entry : foreign.getStringArray( CHARM_LOG )){
				if (entry == null || entry.isEmpty()){
					continue;
				}
				String tagged = tagImported( entry );
				if (!all.contains( tagged )){
					all.add( tagged );
				}
			}
			if (all.size() > charmLog.size()){
				java.util.Collections.sort( all );
				charmLog.clear();
				for (int i = Math.max( 0, all.size() - CHARM_LOG_MAX ); i < all.size(); i++){
					charmLog.add( all.get( i ) );
				}
				changed = true;
			}
		}

		//人物皮肤：已购买取并集；装备状态按职业合并（同职业冲突保留本地）
		if (mergeAbyssReceipts(foreign)) changed = true;
		if (foreign.contains( HERO_SKINS_OWNED )){
			for (String id : foreign.getStringArray( HERO_SKINS_OWNED )){
				if (id != null && !id.isEmpty() && !heroSkinsOwned.contains( id )){
					heroSkinsOwned.add( id );
					changed = true;
				}
			}
		}
		if (foreign.contains( HERO_SKIN_EQUIPPED )){
			for (String entry : foreign.getStringArray( HERO_SKIN_EQUIPPED )){
				if (entry == null || entry.isEmpty() || entry.indexOf( '|' ) < 0){
					continue;
				}
				String classTag = entry.substring( 0, entry.indexOf( '|' ) );
				if (equippedSkinEntry( classTag ) == null){
					heroSkinEquipped.add( entry );
					changed = true;
				}
			}
		}

		//布尔开关：取"或"（只可能 false → true）
		if (mergeUnlock( foreign, SIEGE_COMPLETED, siegeCompleted )){ siegeCompleted = true; changed = true; }
		if (mergeUnlock( foreign, SNOWMAN_EVENT_SEEN, snowmanEventSeen )){ snowmanEventSeen = true; changed = true; }
		if (mergeUnlock( foreign, GULULU_EVENT_SEEN, gululuEventSeen )){ gululuEventSeen = true; changed = true; }
		if (mergeUnlock( foreign, DEMON_HUMAN_EVENT_SEEN, demonHumanEventSeen )){ demonHumanEventSeen = true; changed = true; }
		//雪原连局计数：取较大值（"连续命中"是单调资源，与已完成局数同一类）
		if (foreign.contains( SNOWFIELD_STREAK )){
			int other = Math.max( 0, foreign.getInt( SNOWFIELD_STREAK ) );
			if (other > snowfieldStreak){
				snowfieldStreak = other;
				changed = true;
			}
		}
		if (mergeUnlock( foreign, DARK_KNIGHT_ARMOR_DROPPED, darkKnightArmorDropped )){ darkKnightArmorDropped = true; changed = true; }
		if (mergeUnlock( foreign, WORD_SWORD_UNLOCKED, wordSwordUnlocked )){ wordSwordUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, XINHUA_DICT_UNLOCKED, xinhuaDictUnlocked )){ xinhuaDictUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, KARATE_UNLOCKED, karateUnlocked )){ karateUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, SAVIOR_REWARD_UNLOCKED, saviorRewardUnlocked )){ saviorRewardUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, BACKPACKER_UNLOCKED, backpackerUnlocked )){ backpackerUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, SUPER_SCROLL_UNLOCKED, superScrollUnlocked )){ superScrollUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, GODKING_DESCENT_UNLOCKED, godkingDescentUnlocked )){ godkingDescentUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, GRAVE_ROBBER_UNLOCKED, graveRobberUnlocked )){ graveRobberUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, KING_DESCENDANT_UNLOCKED, kingDescendantUnlocked )){ kingDescendantUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, HUNDRED_AFFIX_UNLOCKED, hundredAffixUnlocked )){ hundredAffixUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, LEGENDARY_SWORD_BAG_UNLOCKED, legendarySwordBagUnlocked )){ legendarySwordBagUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, SPEEDY_VICTORY_UNLOCKED, speedyVictoryUnlocked )){ speedyVictoryUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, TRAP_MASTER_UNLOCKED, trapMasterUnlocked )){ trapMasterUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, MONSTER_MASTER_UNLOCKED, monsterMasterUnlocked )){ monsterMasterUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, MONSTER_KING_UNLOCKED, monsterKingUnlocked )){ monsterKingUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, MONSTER_POTENTIAL_UNLOCKED, monsterPotentialUnlocked )){ monsterPotentialUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, BEYOND_HEAVEN_UNLOCKED, beyondHeavenUnlocked )){ beyondHeavenUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, FORGET_WORD_UNLOCKED, forgetWordUnlocked )){ forgetWordUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, PEERLESS_GENIUS_UNLOCKED, peerlessGeniusUnlocked )){ peerlessGeniusUnlocked = true; changed = true; }
		if (foreign.contains( CHESS_STANDALONE_WINS )){
			int fw = Math.max( 0, foreign.getInt( CHESS_STANDALONE_WINS ) );
			if (fw > chessStandaloneWins){ chessStandaloneWins = fw; changed = true; }
		}
		if (foreign.contains( CHESS_STANDALONE_RUNS )){
			int runs = foreign.getInt( CHESS_STANDALONE_RUNS );
			if (runs > chessStandaloneRuns){ chessStandaloneRuns = runs; changed = true; }
		}
		if (foreign.contains( CHESS_STANDALONE_BEST_WAVE )){
			int fb = Math.max( 0, foreign.getInt( CHESS_STANDALONE_BEST_WAVE ) );
			if (fb > chessStandaloneBestWave){ chessStandaloneBestWave = fb; changed = true; }
		}
		if (foreign.contains( CHESS_DAILY_WIN_DAY )){
			int fd = foreign.getInt( CHESS_DAILY_WIN_DAY );
			if (fd > chessDailyWinDay){ chessDailyWinDay = fd; changed = true; }
		}
		if (foreign.contains( MOB_FORM_BOSSES_SLAIN )){
			for (String b : foreign.getStringArray( MOB_FORM_BOSSES_SLAIN )){
				if (b == null || b.isEmpty()) continue;
				String slot = Badges.mobFormBossSlot( b );
				if (mobFormBossesSlain.add( slot != null ? slot : b )){ changed = true; }
			}
		}
		if (mergeUnlock( foreign, GAS_TALISMAN_UNLOCKED, gasTalismanUnlocked )){ gasTalismanUnlocked = true; changed = true; }

		//主界面皮肤：解锁取「或」；最高挑战数取较大值；
		//皮肤偏好与玩偶位置保留本机（属个人设置，不是进度），本机未设置位置时才采用外来。
		if (mergeUnlock( foreign, SKIN_A_UNLOCKED, skinAUnlocked )){ skinAUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, SKIN_B_UNLOCKED, skinBUnlocked )){ skinBUnlocked = true; changed = true; }
		if (mergeUnlock( foreign, SKIN_D_UNLOCKED, skinDUnlocked )){ skinDUnlocked = true; changed = true; }
		//王座坐姿职业：属个人展示数据，本机未记录时才采用外来；已有记录保留本机
		if (skinDHeroClass.isEmpty() && foreign.contains( SKIN_D_HERO_CLASS )){
			String otherHero = foreign.getString( SKIN_D_HERO_CLASS );
			if (parseHeroClass( otherHero ) != null){
				skinDHeroClass = otherHero;
				skinDSuccubus = foreign.getBoolean(SKIN_D_SUCCUBUS) && HeroClass.ELEMENTAL_ELF.name().equals(otherHero);
				changed = true;
			}
		}
		if (mergeUnlock(foreign, SUCCUBUS_DOLL, succubusDoll)){
			succubusDoll = true;
			changed = true;
		}
		if (succubusDoll && (succubusX < 0 || succubusY < 0)
				&& dollCoordinate(foreign, SUCCUBUS_X) >= 0 && dollCoordinate(foreign, SUCCUBUS_Y) >= 0){
			succubusX = dollCoordinate(foreign, SUCCUBUS_X);
			succubusY = dollCoordinate(foreign, SUCCUBUS_Y);
			changed = true;
		}
		if (mergeUnlock( foreign, DOLL_UNLOCKED, dollUnlocked )){ dollUnlocked = true; changed = true; }
		//「地牢之王」货币奖励标记：取「或」。徽章并集后由 syncMetaUnlocks 凭徽章补发，
		//标记本身只是防本机重复发放；若外来已发过而本机徽章也并入了，同样不该再发。
		if (mergeUnlock( foreign, DUNGEON_KING_REWARDS_DONE, dungeonKingRewardsDone )){ dungeonKingRewardsDone = true; changed = true; }
		if (mergeUnlock( foreign, BOSS_HUNTER_REWARD_DONE, bossHunterRewardDone )){ bossHunterRewardDone = true; changed = true; }
		if (mergeUnlock( foreign, SUPER_TRINKETS_UNLOCKED, superTrinketsUnlocked )){ superTrinketsUnlocked = true; changed = true; }
		if (foreign.contains( TREE_SUPER_TRINKETS )){
			for (String s : foreign.getStringArray( TREE_SUPER_TRINKETS )){
				if (s != null && !s.isEmpty() && treeSuperTrinkets.add(s)) changed = true;
			}
		}
		if (foreign.contains( TREE_SUPER_LAST_DAY )){
			long otherDay = foreign.getLong( TREE_SUPER_LAST_DAY );
			if (otherDay > treeSuperLastDay){ treeSuperLastDay = otherDay; changed = true; }
		}
		if (mergeUnlock( foreign, ELF_TREE_SEED_GIVEN, elfTreeSeedGiven )){ elfTreeSeedGiven = true; changed = true; }
		if (mergeUnlock( foreign, ELF_TREE_EVENT_UNLOCKED, elfTreeEventUnlocked )){ elfTreeEventUnlocked = true; changed = true; }
		if (foreign.contains( BEST_WON_CHALLENGES )){
			int other = foreign.getInt( BEST_WON_CHALLENGES );
			if (other > bestWonChallenges){
				bestWonChallenges = Math.min( Challenges.MAX_CHALS, other );
				changed = true;
			}
		}
		if (foreign.contains( DOLL_REL_X ) && foreign.contains( DOLL_REL_Y )
				&& (dollRelX < 0 || dollRelY < 0)){
			dollRelX = clampRel( foreign.getFloat( DOLL_REL_X ) );
			dollRelY = clampRel( foreign.getFloat( DOLL_REL_Y ) );
			changed = true;
		}

		//待交付清单：同名取较大件数（不累加，防止反复导入刷物品）
		if (foreign.contains( PENDING_ITEMS )){
			for (String entry : foreign.getStringArray( PENDING_ITEMS )){
				if (entry == null) continue;
				int sep = entry.lastIndexOf( PENDING_SEP );
				if (sep <= 0 || sep >= entry.length() - 1) continue;
				try {
					int count = Integer.parseInt( entry.substring( sep + 1 ) );
					String name = entry.substring( 0, sep );
					if (count > pendingCount( name )){
						pendingItems.put( name, count );
						changed = true;
					}
				} catch (NumberFormatException e){
					//旧档/异常数据：忽略该条
				}
			}
		}

		//已解锁武器：取并集
		if (foreign.contains( UNLOCKED_WEAPONS )){
			for (String weapon : foreign.getStringArray( UNLOCKED_WEAPONS )){
				if (weapon != null && !weapon.isEmpty() && unlockedWeapons.add( weapon )){
					changed = true;
				}
			}
		}

		//克苏鲁池护甲：取并集；补发标记取「或」
		if (foreign.contains( UNLOCKED_ARMORS )){
			for (String armor : foreign.getStringArray( UNLOCKED_ARMORS )){
				if (armor != null && !armor.isEmpty() && unlockedArmors.add( armor )){
					changed = true;
				}
			}
		}
		if (mergeUnlock( foreign, CTHULHU_ARMOR_BACKFILL_DONE, cthulhuArmorBackfillDone )){
			cthulhuArmorBackfillDone = true;
			changed = true;
		}

		//已解锁传说天赋：取并集
		if (foreign.contains( UNLOCKED_TALENTS )){
			for (String talent : foreign.getStringArray( UNLOCKED_TALENTS )){
				if (talent != null && !talent.isEmpty() && unlockedTalents.add( talent )){
					changed = true;
				}
			}
		}

		// 旧包未撤销过白名单，不能用它证明两种陷阱已开箱。新版则保留真实解锁。
		if (foreign.contains( UNLOCKED_SPECTATOR )){
			boolean migrated = foreign.getBoolean( SPECTATOR_LEGENDARY_TRAPS_RELOCKED );
			if (migrated && !spectatorLegendaryTrapsRelocked){
				// 本地迁移必须先于并集，否则首次进入观察者模式又会撤销刚导入的解锁。
				migrateSpectatorTraps();
				changed = true;
			}
			for (String s : foreign.getStringArray( UNLOCKED_SPECTATOR )){
				if (s == null || s.isEmpty()) continue;
				if (!migrated && isRelockedLegendaryTrap( s )) continue;
				if (unlockedSpectator.add( s )){
					changed = true;
				}
			}
		}

		//可叠加天赋层数：逐条取较大值（叠层是"只增不减"的资源，和金币同一类）
		if (foreign.contains( TALENT_STACKS )){
			for (String entry : foreign.getStringArray( TALENT_STACKS )){
				int sep = entry == null ? -1 : entry.lastIndexOf( PENDING_SEP );
				if (sep <= 0){
					continue;
				}
				try {
					String key = entry.substring( 0, sep );
					int other = Integer.parseInt( entry.substring( sep + 1 ) );
					Integer mine = talentStacks.get( key );
					if (mine == null || other > mine){
						talentStacks.put( key, other );
						changed = true;
					}
				} catch (NumberFormatException ignored){}
			}
		}

		changed |= NewbieProtection.mergeGlobal(foreign, foreign.getInt(RUNS_FINISHED));

		//已完成局数：取较大值
		if (foreign.contains( RUNS_FINISHED )){
			int other = foreign.getInt( RUNS_FINISHED );
			if (other > runsFinished){
				runsFinished = other;
				changed = true;
			}
		}


		// 仍按普通花园进度和时间线选择；旧包即使混有家园数据，也不替换本机家园。
		if (foreign.contains( GARDEN_DATA ) && GardenData.mergePortableGarden( foreign.getBundle( GARDEN_DATA ) )){
			changed = true;
		}

		//quest_data（任务状态）与 shop_*（当前随机栏）有意不处理，保留本机：
		//两边各跑过不同任务、本机随机栏按更大局数刷新，合并语义不明确，取本机最稳。

		if (changed){
			saveNeeded = true;
		}
	}

	/** 布尔开关取"或"：返回本机是否发生了变化（只可能 false → true） */
	private static boolean mergeUnlock( Bundle foreign, String key, boolean current ){
		return !current && foreign.contains( key ) && foreign.getBoolean( key );
	}

	/** 营地金币余额 */
	public static int bankedGold(){
		return bankedGold;
	}

	/** 增加营地余额；amount <= 0 时直接返回（防御） */
	public static void deposit( int amount ){
		if (amount <= 0){
			return;
		}
		bankedGold += amount;
		saveNeeded = true;
	}

	/** 当前护符数量。 */
	public static int yendorCharms(){
		return yendorCharms;
	}

	//================ 人物皮肤（营地隐士处购买） ================

	private static boolean mergeAbyssReceipts(Bundle bundle) {
		boolean changed = false;
		if (bundle.contains(ABYSS_RECEIPTS)) {
			for (String id : bundle.getStringArray(ABYSS_RECEIPTS)) {
				if (id != null && !id.isEmpty() && abyssReceipts.add(id)) changed = true;
			}
		}
		return changed;
	}

	/** Called only on final-phase death while the genuine arena is still sealed. */
	public static synchronized String claimCthulhuSkin() {
		if (Dungeon.hero == null || Dungeon.level == null || !Dungeon.level.locked
				|| Dungeon.consoleCheated || Dungeon.daily || Dungeon.dailyReplay
				|| Dungeon.customSeedText == null || !Dungeon.customSeedText.isEmpty()
				|| Dungeon.rookie || Dungeon.funMode || Dungeon.funChallenges != 0
				|| SpectatorMode.active || PokemonMode.active || DungeonChessMode.active) {
			return null;
		}
		final boolean trial = TrialMode.active;
		if (trial) {
			if (Dungeon.branch != TrialMode.TRIAL_BRANCH || Dungeon.depth != TrialMode.FINAL_FLOOR
					|| !(Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.TrialFinaleBossLevel)) return null;
		} else if (Dungeon.branch != 0 || Dungeon.depth != 30
				|| Dungeon.level.getClass() != com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel.class) {
			return null;
		}
		int mask = trial ? TrialChallenges.filter(Dungeon.challenges) : Dungeon.challenges;
		if (Challenges.activeChallenges(mask) < 15) return null;
		loadGlobal();
		// One receipt per original run, not per boss instance or endless loop.
		String receipt = (trial ? "T:" : "M:") + Long.toHexString(Dungeon.seed);
		if (abyssReceipts.contains(receipt)) return null;
		ArrayList<String> pool = new ArrayList<>(3);
		for (String id : new String[]{HeroSkin.WARRIOR_ABYSS, HeroSkin.ELF_ABYSS}) {
			if (HeroSkin.get(id) != null && !heroSkinOwned(id)) pool.add(id);
		}
		if (!succubusDoll) pool.add(SUCCUBUS_DOLL);
		if (pool.isEmpty()) return null;
		// Independent, repeatable draw; never advance loot or combat RNG.
		java.util.Random draw = new java.util.Random(Dungeon.seed ^ (trial ? 0x452821E638D01377L : 0x243F6A8885A308D3L));
		String id = pool.get(draw.nextInt(pool.size()));
		abyssReceipts.add(receipt);
		if (SUCCUBUS_DOLL.equals(id)) {
			succubusDoll = true;
			saveNeeded = true;
		} else {
			unlockHeroSkin(id);
		}
		saveGlobal(true);
		return id;
	}

	/** 是否已购买某套人物皮肤 */
	public static boolean heroSkinOwned( String skinId ){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin.ELF_SUCCUBUS.equals(skinId)){
			// 独立的成就资格：旧档/云端普通皮肤记录不能代替徽章。
			return Badges.elfSuccubusUnlocked();
		}
		return skinId != null && heroSkinsOwned.contains( skinId );
	}

	/** 记录一次购买（幂等，重复调用不会重复写档） */
	public static void unlockHeroSkin( String skinId ){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin.ELF_SUCCUBUS.equals(skinId)) return;
		if (skinId == null || skinId.isEmpty() || heroSkinsOwned.contains( skinId )){
			return;
		}
		heroSkinsOwned.add( skinId );
		saveNeeded = true;
	}

	/** 某职业当前有效的装备皮肤；旧备份中的残缺记录不赋予所有权。 */
	public static String equippedHeroSkin( String classTag ){
		if (classTag == null || classTag.isEmpty()) return null;
		String prefix = classTag + "|";
		for (String entry : heroSkinEquipped){
			if (entry.startsWith( prefix )){
				String skinId = entry.substring( prefix.length() );
				if (canEquipHeroSkin( classTag, skinId )) return skinId;
			}
		}
		return null;
	}

	private static boolean canEquipHeroSkin( String classTag, String skinId ){
		HeroSkin skin = HeroSkin.get( skinId );
		return skin != null && skin.heroClass.name().equals( classTag ) && heroSkinOwned( skinId );
	}

	/** 装备已拥有且属于该职业的皮肤；不更改购买与成就记录。 */
	public static void equipHeroSkin( String classTag, String skinId ){
		if (!canEquipHeroSkin( classTag, skinId )) return;
		String entry = classTag + "|" + skinId;
		if (entry.equals( equippedSkinEntry( classTag ) )) return;
		removeEquippedSkinEntries( classTag );
		heroSkinEquipped.add( entry );
		saveNeeded = true;
	}

	/** 卸下某职业当前装备的皮肤；同时清除本职业的失效残留条目。 */
	public static void unequipHeroSkin( String classTag ){
		if (removeEquippedSkinEntries( classTag )) saveNeeded = true;
	}

	private static boolean removeEquippedSkinEntries( String classTag ){
		if (classTag == null || classTag.isEmpty()) return false;
		String prefix = classTag + "|";
		boolean removed = false;
		for (java.util.Iterator<String> it = heroSkinEquipped.iterator(); it.hasNext(); ){
			if (it.next().startsWith( prefix )){
				it.remove();
				removed = true;
			}
		}
		return removed;
	}

	/** 取该职业的装备条目（"职业名|皮肤id"），无则 null */
	private static String equippedSkinEntry( String classTag ){
		if (classTag == null || classTag.isEmpty()){
			return null;
		}
		for (String entry : heroSkinEquipped){
			if (entry.startsWith( classTag + "|" )){
				return entry;
			}
		}
		return null;
	}

	/**
	 * 胜利结算的护符数量；旧通关底档和克苏鲁加成不变：
	 * 底档按挑战数——12+ → 3，9~11 → 2，其余 → 1；
	 * 击败克苏鲁（终焉之地通关）额外——9+ → +2，3~8 → +1，其余不加。
	 */
	public static int victoryCharmAmount( boolean cthulhuWin ){
		//无尽模式（2026-11-01 玩家口径）：只有第一个循环能获得护符，后续循环连通关结算也不再发放
		if (Dungeon.endless && Dungeon.endlessLoops >= 2) return 0;
		return victoryCharmAmount( Challenges.activeChallenges(), cthulhuWin );
	}

	/** 同上，挑战数显式传入（自检用）。 */
	public static int victoryCharmAmount( int challenges, boolean cthulhuWin ){
		//娱乐挑战（玩家口径 2026-11-21）：至多 2 个 —— 通关 1 个，击败克苏鲁 +1 个（同菜鸟口径）
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.funMode){
			return cthulhuWin ? 2 : 1;
		}
		//菜鸟模式（玩家口径 2026-11-11）：与挑战数无关 —— 通关 1 个，击败克苏鲁 +1 个
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.rookie){
			return cthulhuWin ? 2 : 1;
		}
		int amount = challenges >= 12 ? 3 : challenges >= 9 ? 2 : 1;
		if (cthulhuWin){
			amount += challenges >= 9 ? 2 : challenges >= 3 ? 1 : 0;
		}
		if (!Dungeon.endless && !Dungeon.consoleCheated && !Dungeon.daily && !Dungeon.dailyReplay
				&& Dungeon.customSeedText != null && Dungeon.customSeedText.isEmpty()
				&& Dungeon.funChallenges == 0 && !DungeonChessMode.active && !TrialMode.active
				&& !SpectatorMode.active && !PokemonMode.active) {
			amount += formalChallengeCharmBonus(challenges, Dungeon.legendTalentsEnabled, Dungeon.superTrinketsEnabled);
		}
		return amount;
	}

	/** 正式主线额外护符：挑战档只取一档，双关闭奖励独立。 */
	static int formalChallengeCharmBonus(int challenges, boolean legendEnabled, boolean trinketsEnabled){
		int tier = challenges >= 18 ? 4 : challenges >= 12 ? 2 : challenges >= 6 ? 1 : 0;
		return tier + (challenges >= 12 && !legendEnabled && !trinketsEnabled ? 1 : 0);
	}

	/** 增加护符；amount <= 0 时忽略。 */
	public static void addYendorCharm( int amount ){
		addYendorCharm( amount, "" );
	}

	/**
	 * 增加护符并记一笔流水。
	 * @param reason 来源（空串 = 未标注），只进流水，不影响数值
	 */
	public static void addYendorCharm( int amount, String reason ){
		if (amount <= 0) return;
		yendorCharms += amount;
		logCharm( amount, reason );
		saveNeeded = true;
		//护符刷量反作弊（玩家口径 2026-11-01）：每收一笔立刻算一遍 10 分钟窗口
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.checkCharmCheat();
	}

	/** 支出护符；不足返回 false 且不扣。 */
	public static boolean spendYendorCharm( int amount ){
		return spendYendorCharm( amount, "" );
	}

	/** 支出护符并记一笔流水；不足返回 false 且不扣。 */
	public static boolean spendYendorCharm( int amount, String reason ){
		if (amount <= 0 || yendorCharms < amount) return false;
		yendorCharms -= amount;
		logCharm( -amount, reason );
		saveNeeded = true;
		return true;
	}

	/** 记一条护符流水："时间戳|±数量|来源"；超过上限丢最早的那条。 */
	private static void logCharm( int delta, String reason ){
		charmLog.add( System.currentTimeMillis() + "|" + (delta > 0 ? "+" : "-")
				+ Math.abs( delta ) + "|" + (reason == null ? "" : reason) );
		while (charmLog.size() > CHARM_LOG_MAX){
			charmLog.remove( 0 );
		}
	}

	/** 护符收支流水副本（旧的在前，最近的在末尾）。 */
	public static ArrayList<String> charmLog(){
		loadGlobal();
		return new ArrayList<>( charmLog );
	}

	/**
	 * 刷量口径的最大值：任意 {@link #CHARM_BURST_WINDOW} 窗口内「获得」的护符总数。
	 * <p>
	 * 只数正数条目；来源带 {@link #CHARM_IMPORT_TAG} 的（导入进来的流水）不算。
	 * 不调 {@code loadGlobal()}：调用点（收护符 / 读档末尾）都已经在加载过的状态下。
	 */
	public static int charmBurstCount(){
		int best = 0;
		for (int i = 0; i < charmLog.size(); i++){
			long from = charmStamp( charmLog.get( i ) );
			if (from <= 0) continue;
			int sum = 0;
			//流水旧的在前：从 i 往后都是更晚的，越过窗口就断
			for (int j = i; j < charmLog.size(); j++){
				String entry = charmLog.get( j );
				long ts = charmStamp( entry );
				if (ts - from > CHARM_BURST_WINDOW) break;
				sum += charmGain( entry );
			}
			best = Math.max( best, sum );
		}
		return best;
	}

	/** 流水条目的时间戳（毫秒）；解析不出返回 0 */
	private static long charmStamp( String entry ){
		int bar = entry.indexOf( '|' );
		if (bar <= 0) return 0;
		try {
			return Long.parseLong( entry.substring( 0, bar ) );
		} catch (NumberFormatException e){
			return 0;
		}
	}

	/** 给流水条目打「导入」标："ts|±n|来源" → "ts|±n|导入·来源"（已经打过的不重复加） */
	private static String tagImported( String entry ){
		int first = entry.indexOf( '|' );
		int second = first < 0 ? -1 : entry.indexOf( '|', first + 1 );
		if (second < 0){
			return entry;
		}
		String reason = entry.substring( second + 1 );
		if (reason.startsWith( CHARM_IMPORT_TAG )){
			return entry;
		}
		return entry.substring( 0, second + 1 ) + CHARM_IMPORT_TAG + reason;
	}

	/** 流水条目的「获得」数量（支出 / 导入 / 解析不出都算 0） */
	private static int charmGain( String entry ){
		int first = entry.indexOf( '|' );
		int second = first < 0 ? -1 : entry.indexOf( '|', first + 1 );
		if (second < 0) return 0;
		String reason = entry.substring( second + 1 );
		if (reason.startsWith( CHARM_IMPORT_TAG )) return 0;      //导入的不算
		if (reason.startsWith( CHARM_ITEM_SOURCE )) return 0;     //护符道具换来的不算
		if (reason.contains( CHARM_ACHIEVEMENT_TAG )) return 0;   //一次性成就奖励不算（地牢之王 20 护符）
		String delta = entry.substring( first + 1, second );
		if (delta.isEmpty() || delta.charAt( 0 ) != '+') return 0;   //只有"+"算获得
		try {
			return Integer.parseInt( delta.substring( 1 ) );
		} catch (NumberFormatException e){
			return 0;
		}
	}

	/** 支出营地金币；余额不足或 amount <= 0 时返回 false 且不扣款（营地商人购买/解锁用） */
	public static boolean withdraw( int amount ){
		if (amount <= 0 || bankedGold < amount){
			return false;
		}
		bankedGold -= amount;
		saveNeeded = true;
		return true;
	}

	/**
	 * 作弊彻底删档（2026-11-01 护符刷量）：在 {@link #resetCheatProgress()} 基础上，
	 * 把护符余额与收支流水也一并清零（那条路只清解锁/商店/金币）。
	 */
	public static void wipeAllForCheat(){
		yendorCharms = 0;
		charmLog.clear();
		resetCheatProgress();   //内部已 saveGlobal(true)
	}

	/**
	 * 反作弊（2026-10-29 历史礼物刷量）：回滚全部解锁与商店、金币清零。
	 * <p>
	 * 解锁回滚 = 武器 / 防具 / 局外天赋 / 观察者怪四张解锁表清空（全部改回未解锁）；
	 * 商店还原 = 货架重掷（shop_stamp 归 -1）+ 清掉已售清单；金币直接清零。
	 */
	public static void resetCheatProgress(){
		unlockedWeapons.clear();
		unlockedArmors.clear();
		unlockedTalents.clear();
		unlockedSpectator.clear();
		shopStamp = -1;
		shopTime = 0;
		shopSlots.clear();
		shopGoodsSold.clear();
		bankedGold = 0;
		saveGlobal( true );
	}

	/** 围攻事件是否已完成（跨局永久） */
	public static boolean siegeCompleted(){
		return siegeCompleted;
	}

	/** 标记围攻事件已完成（幂等；首次置位时置脏） */
	public static void markSiegeCompleted(){
		if (!siegeCompleted){
			siegeCompleted = true;
			saveNeeded = true;
		}
	}

	/** 雪原「残破的雪人」事件房是否已经全局出现过（跨局永久；旧档缺键 = false） */
	public static boolean snowmanEventSeen(){
		return snowmanEventSeen;
	}

	/** 标记雪人事件房已出现（幂等；首次置位时置脏） */
	public static void markSnowmanEventSeen(){
		if (!snowmanEventSeen){
			snowmanEventSeen = true;
			saveNeeded = true;
		}
	}

	/**
	 * 无副作用还原「雪人事件已见过」标记（查种器等生成回放工具用）。
	 * 回放中事件房 paint 会 markSnowmanEventSeen 置脏；还原后落盘写回的是还原值，
	 * 玩家的"全局首次必现"特权不会被回放消耗。
	 */
	public static void restoreSnowmanEventSeen( boolean seen ){
		snowmanEventSeen = seen;
	}

	/** 死亡洞窟咕璐璐囚禁房是否已经全局出现过。 */
	public static boolean gululuEventSeen(){
		return gululuEventSeen;
	}

	/** 标记咕璐璐事件房已经出现。 */
	public static void markGululuEventSeen(){
		if (!gululuEventSeen){
			gululuEventSeen = true;
			saveNeeded = true;
		}
	}

	/** 「恶魔与人类」事件房是否已经全局出现过（跨局永久；旧档缺键 = false；2026-11-04） */
	private static final String DEMON_HUMAN_EVENT_SEEN = "demon_human_event_seen";
	private static boolean demonHumanEventSeen = false;

	/** 全局首次（未见过）→ 事件房必现；见过后走正常概率。 */
	public static boolean demonHumanEventSeen(){
		return demonHumanEventSeen;
	}

	/** 标记「恶魔与人类」事件房已出现（幂等；首次置位时置脏） */
	public static void markDemonHumanEventSeen(){
		if (!demonHumanEventSeen){
			demonHumanEventSeen = true;
			saveNeeded = true;
		}
	}

	/** 无副作用还原「恶魔与人类事件已见过」标记（查种器等生成回放工具用，口径同 restoreSnowmanEventSeen）。 */
	public static void restoreDemonHumanEventSeen( boolean seen ){
		demonHumanEventSeen = seen;
	}

	/** 雪原主题连局计数：连续开出雪原主题的局数（跨局永久；旧档缺键 = 0） */
	public static int snowfieldStreak(){
		return snowfieldStreak;
	}

	/** 设置雪原连局计数（clamp 到 >= 0；值变化时置脏，等待后续 saveGlobal 落盘） */
	public static void setSnowfieldStreak( int streak ){
		streak = Math.max( 0, streak );
		if (streak != snowfieldStreak){
			snowfieldStreak = streak;
			saveNeeded = true;
		}
	}

	/** 黑暗骑士兽人全局首杀是否已经发生过（跨局永久；旧档缺键 = false，不追溯） */
	public static boolean darkKnightArmorDropped(){
		return darkKnightArmorDropped;
	}

	/** 标记黑暗骑士兽人全局首杀已发生（幂等；首次置位时置脏） */
	public static void markDarkKnightArmorDropped(){
		if (!darkKnightArmorDropped){
			darkKnightArmorDropped = true;
			saveNeeded = true;
		}
	}

	//*************************** 成就解锁门控：内容开关 ***************************

	/** 成就「词缀之剑」是否已解锁 */
	public static boolean isWordSwordUnlocked(){
		return wordSwordUnlocked;
	}

	/** 解锁「词缀之剑」（幂等；首次置位时置脏） */
	public static void unlockWordSword(){
		if (!wordSwordUnlocked){
			wordSwordUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「新华字典」是否已解锁（查询前先做旧档补发同步） */
	public static boolean isXinhuaDictUnlocked(){
		//BUG 修复（2026-10-10）：通关时解锁开关曾因落盘顺序缺陷丢失（徽章已存、开关未存），
		//重进游戏后"成就已完成但词缀之剑/新华字典未解锁"。这里凭已解锁徽章自动补发，修复已损坏的存档。
		Badges.syncXinhuaDictUnlock();
		return xinhuaDictUnlocked;
	}

	/** 解锁「新华字典」（幂等；首次置位时置脏） */
	public static void unlockXinhuaDict(){
		if (!xinhuaDictUnlocked){
			xinhuaDictUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「空手道」是否已解锁 */
	public static boolean isKarateUnlocked(){
		return karateUnlocked;
	}

	/** 解锁「空手道」（幂等；首次置位时置脏） */
	public static void unlockKarate(){
		if (!karateUnlocked){
			karateUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「精灵救世主」奖励是否已解锁 */
	public static boolean isSaviorRewardUnlocked(){
		return saviorRewardUnlocked;
	}

	/** 解锁「精灵救世主」奖励（幂等；首次置位时置脏） */
	public static void unlockSaviorReward(){
		if (!saviorRewardUnlocked){
			saviorRewardUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「背包客」是否已解锁（查询前先做旧档补发同步） */
	public static boolean isBackpackerUnlocked(){
		//旧档补发：改动前已达成「背包客」的存档，在首次查询容量时自动补齐扩容开关
		Badges.syncBackpackerUnlock();
		return backpackerUnlocked;
	}

	/** 解锁「背包客」（幂等；首次置位时置脏） */
	public static void unlockBackpacker(){
		if (!backpackerUnlocked){
			backpackerUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「我爱读书」奖励「超级卷轴」是否已解锁 */
	public static boolean isSuperScrollUnlocked(){
		return superScrollUnlocked;
	}

	/** 解锁「超级卷轴」（幂等；首次置位时置脏。解锁后击杀天狗 20% 概率掉落） */
	public static void unlockSuperScroll(){
		if (!superScrollUnlocked){
			superScrollUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「鉴查百剑」奖励「传奇剑袋」是否已解锁（门控 4 条产出途径） */
	public static boolean isLegendarySwordBagUnlocked(){
		return legendarySwordBagUnlocked;
	}

	/** 解锁「传奇剑袋」（幂等；首次置位时置脏） */
	public static void unlockLegendarySwordBag(){
		if (!legendarySwordBagUnlocked){
			legendarySwordBagUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「神王降临」是否已解锁（跨局永久） */
	public static boolean isGodkingDescentUnlocked(){
		return godkingDescentUnlocked;
	}

	/** 2026-12-10 地牢之奕独立模式：累计通关次数。 */
	public static int chessStandaloneWins(){
		return chessStandaloneWins;
	}

	/** 2026-12-10 地牢之奕独立模式：历史最高波次。 */
	public static int chessStandaloneBestWave(){
		return chessStandaloneBestWave;
	}

	/** 地牢之奕独立模式：累计已结算局数（胜+负）。 */
	public static int chessStandaloneRuns(){
		return chessStandaloneRuns;
	}

	/** 今日地牢之奕每日首胜奖励是否已领取。 */
	public static boolean isChessDailyFirstWinClaimedToday(){
		return chessDailyWinDay == com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.today();
	}

	/** 记录一局地牢之奕独立模式结果（更新最高波次与累计胜场并立即落盘）。 */
	public static void recordChessStandaloneRun( int wave, boolean won ){
		if (wave > chessStandaloneBestWave) chessStandaloneBestWave = wave;
		if (won) chessStandaloneWins++;
		chessStandaloneRuns++;
		saveNeeded = true;
		saveGlobal();
	}

	/** 尝试占用今日地牢之奕首胜奖励资格：今日首次返回 true 并立即落盘，否则返回 false。 */
	public static boolean tryClaimChessDailyFirstWin(){
		int today = com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.today();
		if (chessDailyWinDay == today) return false;
		chessDailyWinDay = today;
		saveNeeded = true;
		saveGlobal();
		return true;
	}

	/** 解锁「神王降临」（幂等；首次置位时置脏） */
	public static void unlockGodkingDescent(){
		if (!godkingDescentUnlocked){
			godkingDescentUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「挖坟掘墓」是否已解锁（跨局永久） */
	public static boolean isGraveRobberUnlocked(){
		return graveRobberUnlocked;
	}

	/** 解锁「挖坟掘墓」（幂等；首次置位时置脏） */
	public static void unlockGraveRobber(){
		if (!graveRobberUnlocked){
			graveRobberUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「王的后代」是否已解锁（跨局永久） */
	public static boolean isKingDescendantUnlocked(){
		return kingDescendantUnlocked;
	}

	/** 解锁「王的后代」（幂等；首次置位时置脏） */
	public static void unlockKingDescendant(){
		if (!kingDescendantUnlocked){
			kingDescendantUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「百词斩」是否已解锁（跨局永久）；查询前先做旧档补发同步 */
	public static boolean isHundredAffixUnlocked(){
		//旧档补发（2026-10-17）：凭已解锁的「百词斩」徽章补齐词条上限开关
		//（与 isXinhuaDictUnlocked / isBackpackerUnlocked 同款兜底；否则徽章已解锁而上限仍为 5）
		Badges.syncHundredAffixUnlock();
		return hundredAffixUnlocked;
	}

	/** 只供玩法查询；徽章展示、旧档同步与备份仍按解锁状态处理。 */
	public static boolean isHundredAffixActive(){
		return isHundredAffixUnlocked() && SPDSettings.hundredAffixEffect();
	}

	/** 解锁「百词斩」（幂等；首次置位时置脏） */
	public static void unlockHundredAffix(){
		if (!hundredAffixUnlocked){
			hundredAffixUnlocked = true;
			saveNeeded = true;
		}
	}

	//******** 成就解锁门控·第六期（2026-10-18）********

	/** 成就「绝世天骄」是否已解锁（跨局永久）；查询前先做旧档补发同步 */
	public static boolean isPeerlessGeniusUnlocked(){
		//旧档补发：凭已解锁的「绝世天骄」徽章补齐刷新次数开关（与百词斩/字典同款兜底）
		Badges.syncPeerlessGeniusUnlock();
		return peerlessGeniusUnlocked;
	}

	/** 解锁「绝世天骄」（幂等；首次置位时置脏） */
	public static void unlockPeerlessGenius(){
		if (!peerlessGeniusUnlocked){
			peerlessGeniusUnlocked = true;
			saveNeeded = true;
		}
	}

	//******** 成就解锁门控·第三期（观察者防守模式，2026-10-12）********

	/** 成就「速战速决」是否已解锁（门控：放置的怪生成时 50% 概率速度 2 回合） */
	public static boolean isSpeedyVictoryUnlocked(){
		return speedyVictoryUnlocked;
	}

	/** 解锁「速战速决」（幂等；首次置位时置脏） */
	public static void unlockSpeedyVictory(){
		if (!speedyVictoryUnlocked){
			speedyVictoryUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「陷阱大师」是否已解锁（门控：强化飞镖陷阱、毒镖陷阱可选可放） */
	public static boolean isTrapMasterUnlocked(){
		return trapMasterUnlocked;
	}

	/** 解锁「陷阱大师」（幂等；首次置位时置脏） */
	public static void unlockTrapMaster(){
		if (!trapMasterUnlocked){
			trapMasterUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「怪物大师」金宝箱是否已发放（防重复获得；查询前不需要 loadGlobal，调用方在解锁现场） */
	public static boolean isMonsterMasterUnlocked(){
		return monsterMasterUnlocked;
	}

	/** 标记「怪物大师」金宝箱已发放（幂等；首次置位时置脏） */
	public static void unlockMonsterMaster(){
		if (!monsterMasterUnlocked){
			monsterMasterUnlocked = true;
			saveNeeded = true;
		}
	}

	//******** 成就解锁门控·第五期（成就解锁怪物形态，2026-10-14）********

	/** 成就「怪物之王」是否已解锁（门控黄金老鼠守卫进化 + 鼠王进池）；查询前先做旧档补发同步 */
	public static boolean isMonsterKingUnlocked(){
		loadGlobal();
		//旧档补发（2026-10-26）：凭已解锁徽章补齐开关——与新华字典/背包客/百词斩/绝世天骄同款兜底。
		//否则徽章已解锁而开关未落盘时，中级池永远抽不到鼠王。
		Badges.syncMobFormUnlock();
		return monsterKingUnlocked;
	}

	/** 解锁「怪物之王」（幂等；首次置位时置脏） */
	public static void unlockMonsterKing(){
		if (!monsterKingUnlocked){
			monsterKingUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「怪物潜能」是否已解锁（门控小能量史莱姆进池）；查询前先做旧档补发同步 */
	public static boolean isMonsterPotentialUnlocked(){
		loadGlobal();
		//旧档补发（2026-10-26）：凭已解锁徽章补齐开关，修复"成就已解锁但 8 级低级池永远抽不到
		//小能量史莱姆"（开关只在变怪物击杀主线 BOSS 那一刻置位，没有查询期兜底）。
		Badges.syncMobFormUnlock();
		return monsterPotentialUnlocked;
	}

	/** 解锁「怪物潜能」（幂等；首次置位时置脏） */
	public static void unlockMonsterPotential(){
		if (!monsterPotentialUnlocked){
			monsterPotentialUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「超越天堂」是否已解锁（门控怪物挑战高阶池普奇）；查询前先做旧档补发同步 */
	public static boolean isBeyondHeavenUnlocked(){
		loadGlobal();
		Badges.syncMobFormUnlock();
		return beyondHeavenUnlocked;
	}

	/** 解锁「超越天堂」（幂等；首次置位时置脏） */
	public static void unlockBeyondHeaven(){
		if (!beyondHeavenUnlocked){
			beyondHeavenUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 成就「过激忘词」奖励是否已解锁（门控开局初始武器/护甲的 +1 词条） */
	public static boolean isForgetWordUnlocked(){
		loadGlobal();
		return forgetWordUnlocked;
	}

	/** 解锁「过激忘词」奖励（幂等；首次置位时置脏） */
	public static void unlockForgetWord(){
		if (!forgetWordUnlocked){
			forgetWordUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 记录变怪物挑战下击杀的主线 BOSS（去重；首次新增置脏） */
	public static void recordMobFormBossKill( String simpleName ){
		loadGlobal();
		if (simpleName == null || simpleName.isEmpty()){
			return;
		}
		if (mobFormBossesSlain.add( simpleName )){
			saveNeeded = true;
		}
	}

	/** 已击杀的主线 BOSS 集合（只读副本） */
	public static LinkedHashSet<String> mobFormBossesSlain(){
		loadGlobal();
		return new LinkedHashSet<>( mobFormBossesSlain );
	}

	//******** 成就解锁门控·第四期（2026-10-12）********

	/** 成就「大道至简」是否已解锁（门控：罡气护符饰品进入饰品池） */
	public static boolean isGasTalismanUnlocked(){
		loadGlobal();
		return gasTalismanUnlocked;
	}

	/** 解锁「大道至简」（幂等；首次置位时置脏） */
	public static void unlockGasTalisman(){
		if (!gasTalismanUnlocked){
			gasTalismanUnlocked = true;
			saveNeeded = true;
		}
	}

	/** 任务系统状态数据（由 quests 包读写的原始 Bundle，永不为 null） */
	public static Bundle questData(){
		return questData;
	}

	/** 任务状态发生变化时置脏，等待后续 saveGlobal 落盘 */
	public static void markQuestDataDirty(){
		saveNeeded = true;
	}

	/** 花园状态数据（由 garden 包读写的原始 Bundle，永不为 null） */
	public static Bundle gardenData(){
		return gardenData;
	}

	/** 花园状态发生变化时置脏，等待后续 saveGlobal 落盘 */
	public static void markGardenDataDirty(){
		saveNeeded = true;
	}

	//*************************** 营地商人：购买待交付清单 ***************************

	/** 累加一件待交付物品（count <= 0 时忽略）；置脏等待落盘 */
	public static void addPendingItem( String classSimpleName, int count ){
		if (classSimpleName == null || classSimpleName.isEmpty() || count <= 0){
			return;
		}
		pendingItems.put( classSimpleName, pendingCount(classSimpleName) + count );
		saveNeeded = true;
	}

	/** 指定物品的待交付件数（无记录返回 0） */
	public static int pendingCount( String classSimpleName ){
		Integer n = pendingItems.get( classSimpleName );
		return n == null ? 0 : n;
	}

	/** 待交付清单只读快照（副本，外部修改不影响内部状态） */
	public static LinkedHashMap<String,Integer> pendingItems(){
		return new LinkedHashMap<>( pendingItems );
	}

	/** 清空待交付清单（新局发放完毕后调用）并置脏 */
	public static void clearPendingItems(){
		if (!pendingItems.isEmpty()){
			pendingItems.clear();
			saveNeeded = true;
		}
	}

	//*************************** 营地商人：武器解锁 ***************************

	/** 指定武器是否已解锁（未解锁武器不进随机掉落池） */
	public static boolean isWeaponUnlocked( String classSimpleName ){
		return classSimpleName != null && unlockedWeapons.contains( classSimpleName );
	}

	/** 永久解锁指定武器（幂等；首次解锁置脏） */
	public static void unlockWeapon( String classSimpleName ){
		if (classSimpleName == null || classSimpleName.isEmpty()){
			return;
		}
		if (unlockedWeapons.add( classSimpleName )){
			saveNeeded = true;
		}
	}

	/** 已解锁武器数量（数据导入/导出界面展示用） */
	public static int unlockedWeaponCount(){
		return unlockedWeapons.size();
	}

	//*************************** 克苏鲁池：护甲解锁 ***************************

	/** 指定护甲是否已从克苏鲁池永久解锁（未解锁不进对应掉落池） */
	public static boolean isArmorUnlocked( String classSimpleName ){
		if (classSimpleName == null || classSimpleName.isEmpty()){
			return false;
		}
		loadGlobal();
		return unlockedArmors.contains( classSimpleName );
	}

	/** 永久解锁指定护甲；返回是否为本次新增（幂等） */
	public static boolean unlockArmor( String classSimpleName ){
		if (classSimpleName == null || classSimpleName.isEmpty()){
			return false;
		}
		loadGlobal();
		if (unlockedArmors.add( classSimpleName )){
			saveNeeded = true;
			return true;
		}
		return false;
	}

	/** 已解锁克苏鲁池护甲数量（数据导入/导出/调试展示用） */
	public static int unlockedArmorCount(){
		loadGlobal();
		return unlockedArmors.size();
	}

	/** 「终焉霸神」旧档补发是否已执行 */
	public static boolean isCthulhuArmorBackfillDone(){
		loadGlobal();
		return cthulhuArmorBackfillDone;
	}

	/** 标记「终焉霸神」旧档补发已执行（幂等） */
	public static void markCthulhuArmorBackfillDone(){
		loadGlobal();
		if (!cthulhuArmorBackfillDone){
			cthulhuArmorBackfillDone = true;
			saveNeeded = true;
		}
	}

	//*************************** 花园「领悟」：传说天赋解锁 ***************************

	/** 指定传说天赋是否已在花园解锁过（未解锁的不进层内三选一池） */
	public static boolean isTalentUnlocked( String enumName ){
		return enumName != null && unlockedTalents.contains( enumName );
	}

	/** 永久解锁指定传说天赋（幂等；首次解锁置脏） */
	public static void unlockTalent( String enumName ){
		if (enumName == null || enumName.isEmpty()){
			return;
		}
		if (unlockedTalents.add( enumName )){
			saveNeeded = true;
		}
	}

	/** 已解锁传说天赋数量（花园已解锁表/数据导入导出用） */
	public static int unlockedTalentCount(){
		return unlockedTalents.size();
	}

	//*************************** 观察者模式：怪物/陷阱解锁（2026-10-10 观察者怪物箱与解锁） ***************************

	/** 指定观察者怪物/陷阱是否已解锁（未解锁的在配装界面灰显、不可选） */
	public static boolean isSpectatorUnlocked( String classSimpleName ){
		return classSimpleName != null && unlockedSpectator.contains( classSimpleName );
	}

	/** 永久解锁指定观察者怪物/陷阱（幂等；首次解锁置脏） */
	public static void unlockSpectator( String classSimpleName ){
		if (classSimpleName == null || classSimpleName.isEmpty()){
			return;
		}
		if (unlockedSpectator.add( classSimpleName )){
			saveNeeded = true;
		}
	}

	/** 已解锁的观察者怪物/陷阱数量（调试/界面展示用） */
	public static int spectatorUnlockCount(){
		return unlockedSpectator.size();
	}

	/** 是不是那两个已改为「箱子解锁」的传说陷阱（首领强化 / 反能）。 */
	private static boolean isRelockedLegendaryTrap( String simpleName ){
		return "BossBoostTrap".equals( simpleName ) || "AntiEnergyTrap".equals( simpleName );
	}

	/**
	 * 一次性撤回「首领强化陷阱 / 反能陷阱」的默认解锁（2026-11-02 玩家口径）。
	 * 两条传说陷阱原先在 SpectatorUnlock 的默认白名单里，老档的 unlocked_spectator 已经带着它们；
	 * 只从白名单里删掉不会让老档重新变回未解锁，这里把它们从全局解锁表移除一次，
	 * 之后只能靠金箱开出 → 花园点击掉落直接解锁。
	 * 幂等（迁移标记写进 meta.dat）；返回本次是否真的移除了条目。
	 */
	public static boolean relockSpectatorLegendaryTrapsOnce(){
		loadGlobal();
		if (spectatorLegendaryTrapsRelocked){
			return false;
		}
		boolean removed = migrateSpectatorTraps();
		//迁移标记必须马上落盘：否则下次启动会再执行一次撤回，把玩家后来开箱真正解锁的条目又清掉
		saveGlobal( true );
		return removed;
	}

	private static boolean migrateSpectatorTraps(){
		spectatorLegendaryTrapsRelocked = true;
		saveNeeded = true;
		boolean removed = unlockedSpectator.remove( "BossBoostTrap" );
		removed |= unlockedSpectator.remove( "AntiEnergyTrap" );
		return removed;
	}

	/**
	 * 花园领悟池（GARDEN_POOL）里的天赋是否已全部解锁。
	 * 用于「全部解锁后，第 1 层额外触发一次花园天赋选择」的判定。
	 */
	public static boolean allGardenTalentsUnlocked(){
		for (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t
				: com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values()){
			if (t.requiresGardenUnlock() && !isTalentUnlocked( t.name() )){
				return false;
			}
		}
		return true;
	}

	//******** 可叠加天赋：层数记账 ********

	/** 指定可叠加天赋的层数；没叠过返回 0 */
	public static int talentStack( String enumName ){
		Integer n = (enumName == null) ? null : talentStacks.get( enumName );
		return n == null ? 0 : n;
	}

	/** 叠一层（花园抽到重复的天赋时调用），返回叠完之后的层数，并置脏 */
	public static int addTalentStack( String enumName ){
		if (enumName == null || enumName.isEmpty()){
			return 0;
		}
		int n = talentStack( enumName ) + 1;
		talentStacks.put( enumName, n );
		saveNeeded = true;
		return n;
	}

	//*************************** 营地商人二期：随机栏与局数 ***************************

	/** 已完成局数（死亡/胜利结算各 +1） */
	public static int runsFinished(){
		return runsFinished;
	}

	/** 完成一局：局数 +1 并置脏（结算时调用，驱动随机栏下次进营地重掷） */
	public static void notifyRunFinished(){
		runsFinished++;
		saveNeeded = true;
	}

	//******** 新手保护机制（2026-10-15）********

	/** 手册及家园旧门槛 */
	static final int NEW_ACCOUNT_RUNS = 3;
	public static final int NEWBIE_PROTECTED_RUNS = NewbieProtection.LIMIT;

	/** 引导与家园袭击门槛保持旧口径，不受战斗保护期影响。 */
	public static boolean earlyAccount(){
		return runsFinished < NEW_ACCOUNT_RUNS;
	}

	/**
	 * 本局隐藏保护：主线和试炼共享前 10 次低挑战结算：
	 *  - 不出现蛇王（常规补位 / 混沌地牢池 / 稀有池）；
	 *  - 神圣之剑·一阶与神王之剑·一阶的产出概率相对提升 15%。
	 */
	public static boolean newbieProtectionActive(){
		return NewbieProtection.active();
	}

	static void settleNewbieRun(){
		if (NewbieProtection.settle()) {
			saveNeeded = true;
			if (TrialMode.active) saveGlobal(true);
		}
	}

	//******** 新手引导（2026-11-05）********

	/** 探险者手册箭头引导是否已全局永久完成（点击/拾取/开页 任一路径都会置位） */
	public static boolean guideArrowDone(){
		return guideArrowDone;
	}

	/** 置位箭头引导完成并标记脏（由 NewbieGuide.complete 调用） */
	public static void markGuideArrowDone(){
		guideArrowDone = true;
		saveNeeded = true;
	}

	/** 手册「往下滑动」教学是否已全局永久完成（首次滑到底置位） */
	public static boolean guideScrollDone(){
		return guideScrollDone;
	}

	/** 置位滑动教学完成并标记脏（由 WndDocumentPage 滑到底时调用） */
	public static void markGuideScrollDone(){
		guideScrollDone = true;
		saveNeeded = true;
	}


	/** 当前随机栏是否仍在有效期内（既按最新局数重掷过、又未超过自动刷新间隔） */
	public static boolean shopRolled(){
		if (shopStamp != runsFinished || shopSlots.isEmpty()){
			return false;
		}
		//时间维度：旧档无时间戳（shopTime==0）时只按局数戳判定，不做时间淘汰，避免误刷
		if (shopTime > 0 && System.currentTimeMillis() - shopTime >= SHOP_REFRESH_MILLIS){
			return false;
		}
		return true;
	}

	/** 随机栏内容只读快照（副本） */
	public static ArrayList<String> shopSlots(){
		return new ArrayList<>( shopSlots );
	}

	/** 写入重掷结果：内容 + 局数戳（= 当前已完成局数）+ 重掷时间戳；同时开启新的固定商品购买周期 */
	public static void saveShopRoll( ArrayList<String> slots ){
		shopSlots.clear();
		if (slots != null){
			shopSlots.addAll( slots );
		}
		shopGoodsSold.clear();
		shopStamp = runsFinished;
		shopTime = System.currentTimeMillis();
		saveNeeded = true;
	}

	/** 本周期内该固定商品是否已购买 */
	public static boolean isGoodSold( String classSimpleName ){
		return classSimpleName != null && shopGoodsSold.contains( classSimpleName );
	}

	/** 标记固定商品本周期已购买（幂等；置脏） */
	public static void markGoodSold( String classSimpleName ){
		if (classSimpleName == null || classSimpleName.isEmpty()){
			return;
		}
		if (shopGoodsSold.add( classSimpleName )){
			saveNeeded = true;
		}
	}

	private static String[] splitSlot( int idx ){
		if (idx < 0 || idx >= shopSlots.size()){
			return null;
		}
		String[] parts = shopSlots.get( idx ).split( "\\" + SLOT_SEP, -1 );
		return parts.length >= 4 ? parts : null;
	}

	/** 指定随机栏是否已购买（越界/脏数据返回 false） */
	public static boolean isSlotSold( int idx ){
		String[] parts = splitSlot( idx );
		return parts != null && "1".equals( parts[3] );
	}

	/** 标记指定随机栏已购买（幂等；置脏） */
	public static void markSlotSold( int idx ){
		String[] parts = splitSlot( idx );
		if (parts == null || "1".equals( parts[3] )){
			return;
		}
		parts[3] = "1";
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < parts.length; i++){
			if (i > 0) sb.append( SLOT_SEP );
			sb.append( parts[i] );
		}
		shopSlots.set( idx, sb.toString() );
		saveNeeded = true;
	}

	/**
	 * 重置营地商店购买冷却（花园控制台用，2026-11-05）：
	 * 清固定商品"本周期已购"标记 + 清随机栏已购位——本周期内所有商品可立即再次购买。
	 * 不重掷货架（shopStamp 不动，随机栏商品保持原样）、不动营地金币与待交付清单。
	 */
	public static void resetShopPurchaseCooldown(){
		shopGoodsSold.clear();
		for (int i = 0; i < shopSlots.size(); i++){
			String[] parts = splitSlot( i );
			if (parts == null || !"1".equals( parts[3] )){
				continue;
			}
			parts[3] = "0";
			StringBuilder sb = new StringBuilder();
			for (int j = 0; j < parts.length; j++){
				if (j > 0) sb.append( SLOT_SEP );
				sb.append( parts[j] );
			}
			shopSlots.set( i, sb.toString() );
		}
		saveGlobal( true );
	}

	//*************************** 主界面皮肤系统（2026-10-27） ***************************

	/** 玩偶相对坐标钳制到 0~1（脏数据防御） */
	private static float clampRel( float value ){
		if (Float.isNaN( value )) return 0f;
		return Math.max( 0f, Math.min( 1f, value ) );
	}

	/** 当前使用的主界面皮肤（0=经典 / 1=幽窟晶光 / 2=终焉龙焰 / 3=精灵之森 / 4=克苏鲁王座） */
	public static int titleSkin(){
		loadGlobal();
		return titleSkin;
	}

	/** 切换主界面皮肤：越界参数钳制；未解锁的皮肤不允许切换（返回 false）。 */
	public static boolean setTitleSkin( int skin ){
		loadGlobal();
		if (skin < 0 || skin > 4 || !isSkinUsable( skin )){
			return false;
		}
		if (skin != titleSkin){
			titleSkin = skin;
			saveNeeded = true;
			saveGlobal();
		}
		return true;
	}

	/** 指定皮肤当前是否可用（经典恒可用；A/B/C 需要已解锁；C 与 B 同为 12 挑战阈值；D 需击败克苏鲁） */
	public static boolean isSkinUsable( int skin ){
		loadGlobal();
		switch (skin){
			case 1: return skinAUnlocked;
			case 2: return skinBUnlocked;
			case 3: return skinBUnlocked;
			case 4: return skinDUnlocked;
			default: return skin >= 0;
		}
	}

	/** 皮肤D（克苏鲁王座）是否已解锁 */
	public static boolean isSkinDUnlocked(){
		loadGlobal();
		return skinDUnlocked;
	}

	/**
	 * 解锁皮肤D（克苏鲁王座）：由徽章 GOD_OF_ME 派发（见 Badges.applyBadgeEffects）。
	 * 幂等；只置脏不直接落盘，由赛季/结算统一 saveGlobal。
	 */
	public static void unlockSkinD(){
		loadGlobal();
		if (!skinDUnlocked){
			skinDUnlocked = true;
			saveNeeded = true;
		}
	}

	//==================== 成就「地牢之王」奖励（2026-11-04）====================

	/** 「地牢之王」营地金币奖励数额 */
	public static final int DUNGEON_KING_GOLD_REWARD = 10_000;
	/** 「地牢之王」护符奖励数额 */
	public static final int DUNGEON_KING_CHARM_REWARD = 20;

	/**
	 * 成就「地牢之王」奖励：解锁所有皮肤（人物皮肤 + 主界面皮肤A/B/D + 玩偶），
	 * 并一次性发放 {@link #DUNGEON_KING_GOLD_REWARD} 营地金币 + {@link #DUNGEON_KING_CHARM_REWARD} 护符。
	 * <p>
	 * 皮肤解锁本身幂等（重复调用无副作用）；营地金币 / 护符是<b>货币</b>，而本方法会随
	 * Badges.applyBadgeEffects 在启动 syncMetaUnlocks 时按徽章重放 —— 没有一次性标记就会
	 * 每次启动重复发钱。故货币部分由 {@code dungeonKingRewardsDone} 持久化标记保护（meta.dat）。
	 */
	public static void unlockDungeonKingRewards(){
		loadGlobal();
		//① 解锁所有人物皮肤（营地隐士在售的全部皮肤，幂等）
		for (com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin skin :
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin.all()){
			unlockHeroSkin( skin.id );
		}
		//② 解锁主界面皮肤A（幽窟晶光）/ B（终焉龙焰）/ D（克苏鲁王座）+ 玩偶（幂等）
		if (!skinAUnlocked){
			skinAUnlocked = true;
			saveNeeded = true;
		}
		if (!skinBUnlocked){
			skinBUnlocked = true;
			saveNeeded = true;
		}
		unlockSkinD();
		if (!dollUnlocked){
			dollUnlocked = true;
			saveNeeded = true;
		}
		//③ 货币奖励：只发一次（标记持久化，随 meta.dat 落盘/合并）
		if (!dungeonKingRewardsDone){
			dungeonKingRewardsDone = true;
			saveNeeded = true;
			deposit( DUNGEON_KING_GOLD_REWARD );
			addYendorCharm( DUNGEON_KING_CHARM_REWARD, "地牢之王成就奖励" );
		}
	}

	//==================== 成就「百战屠神」奖励（2026-11-04）====================

	/** 「百战屠神」的替代金币奖励数额（超级饰品已解锁时） */
	public static final int BOSS_HUNTER_GOLD_REWARD = 10_000;

	/**
	 * 成就「百战屠神」奖励：解锁超级饰品；若超级饰品已解锁，则一次性发放
	 * {@link #BOSS_HUNTER_GOLD_REWARD} 营地金币。
	 * <p>
	 * 二者互斥、只走其一，由 {@code bossHunterRewardDone} 持久化一次性标记保护 ——
	 * 本方法会随 Badges.applyBadgeEffects 在启动 syncMetaUnlocks 时按徽章重放，
	 * 没有标记就会每次启动重复结算（重复发钱/重复置位）。
	 */
	public static void grantBossHunterRewardOnce(){
		loadGlobal();
		if (bossHunterRewardDone){
			return;
		}
		bossHunterRewardDone = true;
		saveNeeded = true;
		if (!superTrinketsUnlocked){
			unlockSuperTrinkets();
		} else {
			deposit( BOSS_HUNTER_GOLD_REWARD );
		}
	}

	//==================== 「地牢之王」·解锁世间的一切（2026-11-04）====================

	/**
	 * 解锁全部花园传说天赋（{@code LegendTalent.requiresGardenUnlock()} 全集，
	 * 与「静秘花园」成就同一口径）。「地牢之王」·解锁世间的一部分；幂等。
	 */
	public static void unlockAllGardenTalents(){
		loadGlobal();
		for (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t
				: com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values()){
			if (t.requiresGardenUnlock()){
				unlockTalent( t.name() );
			}
		}
	}

	//==================== 超级饰品系统（2026-10-29）====================

	public static boolean isSuperTrinketsUnlocked(){
		loadGlobal();
		return superTrinketsUnlocked;
	}

	/** 正常模式击败克苏鲁（GOD_OF_ME）时解锁超级饰品总开关。 */
	public static void unlockSuperTrinkets(){
		loadGlobal();
		if (!superTrinketsUnlocked){
			superTrinketsUnlocked = true;
			saveNeeded = true;
		}
	}

	public static boolean isTreeSuperTrinketUnlocked(String className){
		loadGlobal();
		return treeSuperTrinkets.contains(className);
	}

	public static void unlockTreeSuperTrinket(String className){
		loadGlobal();
		if (className != null && treeSuperTrinkets.add(className)){
			saveNeeded = true;
		}
	}

	public static long treeSuperLastUnlockDay(){
		loadGlobal();
		return treeSuperLastDay;
	}

	public static void setTreeSuperLastUnlockDay(long day){
		loadGlobal();
		if (treeSuperLastDay != day){
			treeSuperLastDay = day;
			saveNeeded = true;
		}
	}

	/** 不灭之心换精灵之树种是否已完成（全局一次）。 */
	public static boolean isElfTreeSeedGiven(){
		loadGlobal();
		return elfTreeSeedGiven;
	}

	/**
	 * 标记「不灭之心已交给精灵首领」并立即落盘。
	 * 返回 true 表示本次是第一次，调用方负责实际发放树种；返回 false 时不要发奖。
	 */
	public static boolean tryMarkElfTreeSeedGiven(){
		loadGlobal();
		if (elfTreeSeedGiven){
			return false;
		}
		elfTreeSeedGiven = true;
		saveNeeded = true;
		saveGlobal(true);
		return true;
	}

	/** 精灵之树成熟专属事件房是否已解锁（全局一次）。 */
	public static boolean isElfTreeEventUnlocked(){
		loadGlobal();
		return elfTreeEventUnlocked;
	}

	/**
	 * 标记「精灵之树成熟事件已触发」并立即落盘。
	 * 返回 true 表示本次是第一次，调用方负责发放 5 个随机花园种子。
	 */
	public static boolean tryUnlockElfTreeEvent(){
		loadGlobal();
		if (elfTreeEventUnlocked){
			return false;
		}
		elfTreeEventUnlocked = true;
		saveNeeded = true;
		saveGlobal(true);
		return true;
	}

	/**
	 * 记录「击败克苏鲁时的英雄职业」：王座坐姿按它换图，而不是按最近存档猜。
	 * <p>
	 * 只应在真正能解锁徽章的局调用（非控制台作弊 / 非种子局 / 非观察者模式），
	 * 与 Badges.unlock/displayBadge 的门槛保持一致，避免作弊局改写王座。
	 * 幂等；职业或魅魔造型变化时立即落盘，防止击杀后未走到结算就退出导致记录丢失。
	 */
	public static void recordCthulhuHero( HeroClass heroClass ){
		loadGlobal();
		if (heroClass == null){
			return;
		}
		String name = heroClass.name();
		boolean succubus = heroClass == HeroClass.ELEMENTAL_ELF
				&& HeroSkin.equippedFor(heroClass) == HeroSkin.get(HeroSkin.ELF_SUCCUBUS);
		if (!name.equals( skinDHeroClass ) || skinDSuccubus != succubus){
			skinDHeroClass = name;
			skinDSuccubus = succubus;
			saveNeeded = true;
			saveGlobal();
		}
	}

	/**
	 * 王座坐姿职业：优先取「击败克苏鲁时记录的职业」。
	 * 旧档没有该记录时，从排行榜里找出击败克苏鲁的那局回填；都取不到才回退战士。
	 */
	public static HeroClass cthulhuHeroClass(){
		loadGlobal();
		HeroClass cls = skinDUnlocked ? parseHeroClass( skinDHeroClass ) : null;
		if (cls == null && skinDUnlocked){
			cls = backfillSkinDHeroClass();
		}
		return cls != null ? cls : HeroClass.WARRIOR;
	}

	public static boolean hasSuccubusThrone(){
		loadGlobal();
		return skinDUnlocked && skinDSuccubus;
	}

	public static boolean hasSuccubusDoll(){
		loadGlobal();
		return succubusDoll;
	}

	private static float dollCoordinate(Bundle bundle, String key){
		float value = bundle.contains(key) ? bundle.getFloat(key) : -1f;
		return value >= 0 ? clampRel(value) : -1f;
	}

	public static float succubusDollX(){
		loadGlobal();
		return succubusX;
	}

	public static float succubusDollY(){
		loadGlobal();
		return succubusY;
	}

	public static void setSuccubusDollPos(float x, float y){
		loadGlobal();
		if (!succubusDoll) return;
		succubusX = clampRel(x);
		succubusY = clampRel(y);
		saveNeeded = true;
		saveGlobal();
	}

	/** 枚举名 → HeroClass；空/脏数据返回 null（不抛异常） */
	private static HeroClass parseHeroClass( String name ){
		if (name == null || name.isEmpty()){
			return null;
		}
		try {
			return HeroClass.valueOf( name );
		} catch (IllegalArgumentException e){
			return null;
		}
	}

	/** 皮肤A（幽窟晶光）是否已解锁 */
	public static boolean isSkinAUnlocked(){
		loadGlobal();
		return skinAUnlocked;
	}

	/** 皮肤B（终焉龙焰）是否已解锁 */
	public static boolean isSkinBUnlocked(){
		loadGlobal();
		return skinBUnlocked;
	}

	/** 主界面玩偶是否已解锁 */
	public static boolean isDollUnlocked(){
		loadGlobal();
		return dollUnlocked;
	}

	/** 历史最高通关挑战数（用于皮肤窗展示） */
	public static int bestWonChallenges(){
		loadGlobal();
		return bestWonChallenges;
	}

	/**
	 * 胜利结算：记录本局通关时开启的挑战数，并按阈值解锁皮肤A / 皮肤B + 玩偶。
	 * 幂等：同一战绩重复调用不会产生副作用；仅首次解锁/刷新纪录时置脏。
	 * @param challengeMask 本局挑战位掩码（即 Dungeon.challenges）
	 */
	public static void recordVictory( int challengeMask ){
		loadGlobal();
		int count = Challenges.activeChallenges( challengeMask );
		count = Math.max( 0, Math.min( Challenges.MAX_CHALS, count ) );

		boolean dirty = false;
		if (count > bestWonChallenges){
			bestWonChallenges = count;
			dirty = true;
		}
		if (count >= SKIN_A_CHALLENGE_REQ && !skinAUnlocked){
			skinAUnlocked = true;
			dirty = true;
		}
		if (count >= SKIN_B_CHALLENGE_REQ && !skinBUnlocked){
			skinBUnlocked = true;
			dirty = true;
		}
		if (count >= SKIN_B_CHALLENGE_REQ && !dollUnlocked){
			dollUnlocked = true;
			dirty = true;
		}
		if (dirty){
			saveNeeded = true;
			saveGlobal();
		}
	}

	/**
	 * 老玩家追溯：扫描排行榜历史战绩（win=true 且 gameData 含 challenges 位掩码），
	 * 取历史最高挑战数并补齐对应解锁。幂等；排行榜读盘失败时静默跳过，不阻断启动。
	 */
	public static void backfillTitleSkinUnlocks(){
		try {
			Rankings.INSTANCE.load();
			if (Rankings.INSTANCE.records == null){
				return;
			}
			int best = bestWonChallenges;
			for (Rankings.Record rec : Rankings.INSTANCE.records){
				if (rec == null || !rec.win || rec.gameData == null){
					continue;
				}
				if (!rec.gameData.contains( Rankings.CHALLENGES )){
					continue;
				}
				int count = Challenges.activeChallenges( rec.gameData.getInt( Rankings.CHALLENGES ) );
				if (count > best){
					best = count;
				}
			}
			best = Math.max( 0, Math.min( Challenges.MAX_CHALS, best ) );

			boolean dirty = false;
			if (best > bestWonChallenges){
				bestWonChallenges = best;
				dirty = true;
			}
			if (bestWonChallenges >= SKIN_A_CHALLENGE_REQ && !skinAUnlocked){
				skinAUnlocked = true;
				dirty = true;
			}
			if (bestWonChallenges >= SKIN_B_CHALLENGE_REQ && !skinBUnlocked){
				skinBUnlocked = true;
				dirty = true;
			}
			if (bestWonChallenges >= SKIN_B_CHALLENGE_REQ && !dollUnlocked){
				dollUnlocked = true;
				dirty = true;
			}
			if (dirty){
				saveNeeded = true;
				saveGlobal();
			}
		} catch (Exception e){
			//排行榜缺失/损坏：视觉奖励回填失败不应影响启动
		}
	}

	/**
	 * 旧档追溯：皮肤D已解锁但 meta 里没有职业记录时，扫描排行榜里「击败克苏鲁」的那局，
	 * 用该局记录的职业回填王座坐姿。
	 * <p>
	 * 判定口径：该局走到终焉之门（第31层）并胜利（cause = FinaleGate.class）；
	 * 只到第30层、尚未击杀克苏鲁的局不会命中。多局命中时取日期最近的一局。
	 * 幂等；排行榜缺失/损坏时静默返回 null，不阻断启动。
	 */
	private static HeroClass backfillSkinDHeroClass(){
		HeroClass existing = parseHeroClass( skinDHeroClass );
		if (existing != null || !skinDUnlocked){
			return existing;
		}
		try {
			Rankings.INSTANCE.load();
			if (Rankings.INSTANCE.records == null){
				return null;
			}
			Rankings.Record latest = null;
			for (Rankings.Record rec : Rankings.INSTANCE.records){
				if (rec == null || !rec.win || !defeatedCthulhu( rec )){
					continue;
				}
				if (latest == null || isLaterRecord( rec, latest )){
					latest = rec;
				}
			}
			if (latest == null || latest.heroClass == null){
				return null;
			}
			skinDHeroClass = latest.heroClass.name();
			saveNeeded = true;
			saveGlobal();
			return latest.heroClass;
		} catch (Exception e){
			//排行榜缺失/损坏：旧档追溯失败不应影响启动
			return null;
		}
	}

	/** 该排行榜记录是否代表「击败克苏鲁并走完终焉结局」 */
	private static boolean defeatedCthulhu( Rankings.Record rec ){
		//终焉真结局：死亡原因固定是 FinaleGate.class（见 FinaleEndingScene.finishEnding）。
		//按类名比较，避免 MetaProgress 在标题界面首次加载时去初始化怪物类。
		return rec.depth >= 31
				&& rec.cause != null
				&& "FinaleGate".equals( rec.cause.getSimpleName() );
	}

	/** 排行榜多局命中时取更晚的一局：日期晚者优先，同日按分数高者优先 */
	private static boolean isLaterRecord( Rankings.Record candidate, Rankings.Record current ){
		if (candidate.date != null && current.date != null){
			int cmp = candidate.date.compareTo( current.date );
			if (cmp != 0){
				return cmp > 0;
			}
		} else if (candidate.date != null){
			return true;
		} else if (current.date != null){
			return false;
		}
		return candidate.score >= current.score;
	}

	/** 玩偶相对坐标 X（0~1；-1 = 未设置） */
	public static float dollRelX(){
		loadGlobal();
		return dollRelX;
	}

	/** 玩偶相对坐标 Y（0~1；-1 = 未设置） */
	public static float dollRelY(){
		loadGlobal();
		return dollRelY;
	}

	/** 写入玩偶相对坐标（自动钳制 0~1；值变化时置脏） */
	public static void setDollRelPos( float relX, float relY ){
		loadGlobal();
		float x = clampRel( relX );
		float y = clampRel( relY );
		if (Math.abs( x - dollRelX ) > 0.0001f || Math.abs( y - dollRelY ) > 0.0001f){
			dollRelX = x;
			dollRelY = y;
			saveNeeded = true;
			saveGlobal();
		}
	}
}

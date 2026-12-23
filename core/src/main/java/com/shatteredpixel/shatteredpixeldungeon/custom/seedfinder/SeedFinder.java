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

package com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SiegeEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 查种器（种子查找 + 种子分析）——二期：真实生成回放（2026-10-13 接入）。
 * <p>
 * 架构参照《魔绫的像素地牢》的 custom.seedfinder.SeedFinder；算法源头是开源项目
 * https://github.com/Elektrochecker/shpd-toolkit （GPL-3.0，与本站同许可）。
 * <p>
 * <b>工作原理</b>：把候选种子的种子值写入 {@code Dungeon.seed} 后调用 {@code Dungeon.newLevel()}
 * 重放各层生成（{@code Level.create()} 内部按 {@code Dungeon.seedCurDepth()} 播种随机，
 * 生成结果与玩家用同种子进入该层一致），遍历层内物品堆（含雕像/装甲雕像/模仿怪身上
 * 尚未掉落战利品）逐项匹配目标物品；命中后输出该种子的完整物品清单（按类别整理）。
 * <p>
 * <b>安全口径</b>（刻意避开一切磁盘副作用，均与"游戏内开局"路径的副作用分离）：
 * ① 查种专用初始化 {@link #initRunForSeed} 不走 {@code Dungeon.init()}——后者会分发营地商人
 *    待交付物品并写全局档（{@code MetaProgress.saveGlobal}），查种若走那条路会吞掉玩家的
 *    待交付物品；本实现只做"生成所必需"的状态重置；
 * ② 图鉴/成就：生成链路与 {@code item.identify(false)}（byHero=false）都不会写物品图鉴
 *    （Catalog/Bestiary 只在玩家实际交互/拾取时记录），Journal.saveNeeded 不会被本流程置位；
 * ③ 查种结束仅恢复 {@code GamesInProgress.selectedClass}；Dungeon 的其余内存态由玩家随后
 *    的"开新局/读档"重新初始化，与查种前的主界面状态一致。
 * <p>
 * <b>局限</b>（与参照包同款，已在查种格式说明中对玩家标注）：按"无传说天赋、无局外增益"的
 * 基础状态生成——查到的楼层物品是"该种子裸开局下去会看到的最初物品"。
 */
public class SeedFinder {

	public enum FINDING { CONTINUE, STOP }

	public enum Condition { ANY, ALL }

	/** 查找线程的运行状态：离开界面 / 开始新一次查找时置 STOP，查找循环随即退出。 */
	public static volatile FINDING findingStatus = FINDING.STOP;

	/** 查找参数（与设置页联动）。 */
	public static class Options {
		public static Condition condition = Condition.ALL;
		public static int floors = 15;
		public static long seed = 0;
		public static boolean checkBranches = false;
		public static final int[] BRANCH_IDS = {1, 2, 3};
	}

	/** 供界面实时回显的状态行（"正在查找…… + 已尝试种子数 + 耗时"）。 */
	public static volatile String statusText = "";
	/** 最近一次查找的进度快照（"停止"时用于提示"已尝试 N 个种子 / 耗时"）。 */
	public static volatile long lastTriedCount = 0;
	public static volatile String lastElapsed = "";

	private long startTime;

	public void startTimer() {
		startTime = System.currentTimeMillis();
	}

	public String getElapsedTime() {
		long ms = System.currentTimeMillis() - startTime;
		long s = ms / 1000;
		if (s < 60) return (ms / 100) / 10f + "s";
		return (s / 60) + "m" + (s % 60) + "s";
	}

	// ==================== 查种（物品 → 种子） ====================

	/** 清洗后的目标物品列表（去空、去重，保持输入顺序）。 */
	private ArrayList<String> itemList;
	/** 命中摘要（"物品 → 第N层"）。 */
	private final ArrayList<String> matchedFloorInfo = new ArrayList<>();

	/** 查种前的环境快照（仅 GamesInProgress.selectedClass，结束后恢复）。 */
	private boolean envSaved;
	private HeroClass savedSelectedClass;
	/** 查种前的全局事件标记快照（雪人/恶魔人类事件房 paint 会写全局档，回放前逐种子还原）。 */
	private boolean savedSnowmanEventSeen;
	private boolean savedDemonHumanEventSeen;

	/** 本次查种是否启用"子层搜查模式"（设置项，initRunForSeed 时读取；查种与分析共用）。 */
	private boolean scanBranches;
	/** 本次查种的"16 层主题种子判定"（复刻 Dungeon.flowerWarCity 的 50% 口径）——战火支线扫描条件。 */
	private boolean searchFlowerWar;

	/** 目标物品名中可选的等级后缀：名称+N（如 板甲+3）。 */
	private static final Pattern LEVEL_SUFFIX = Pattern.compile("^(.*?)\\+([0-9]{1,2})$");

	/** 种子清单中不展示的杂物（货币/露珠/钥匙/任务专用物）。 */
	private static final List<Class<?>> LOG_BLACKLIST = Arrays.<Class<?>>asList(
			Gold.class, Dewdrop.class, IronKey.class, GoldenKey.class, CrystalKey.class,
			EnergyCrystal.class, CorpseDust.class, Embers.class, CeremonialCandle.class, Pickaxe.class);

	/**
	 * 查种：从随机起点顺序遍历种子空间，逐个重放地牢生成并匹配目标物品。
	 * 命中即返回（含该种子完整清单）；被中断（离开界面/取消）时返回空结果。
	 */
	public SeedResult findSeed(String[] wanted, int floor) {
		return findSeed(wanted, floor, -1L);
	}

	/**
	 * 查种（指定起点）：{@code startSeedValue < 0} 时使用随机起点；
	 * 否则从该种子值开始顺序推进（供"继续找下一个"从上次命中种子 +1 续找）。
	 */
	public SeedResult findSeed(String[] wanted, int floor, long startSeedValue) {
		findingStatus = FINDING.CONTINUE;
		Options.floors = floor;
		Options.condition = SPDSettings.seedfinderConditionANY() ? Condition.ANY : Condition.ALL;
		Options.checkBranches = SPDSettings.seedfinderBranch();
		startTimer();
		matchedFloorInfo.clear();
		itemList = cleanList(wanted);
		SeedResult empty = new SeedResult("", "", new ArrayList<String>(), false);
		if (itemList.isEmpty()) {
			findingStatus = FINDING.STOP;
			return empty;
		}
		int challenges = SPDSettings.challenges();
		saveEnv();
		try {
			long startSeed = (startSeedValue >= 0 && startSeedValue < DungeonSeed.TOTAL_SEEDS)
					? startSeedValue
					: Random.Long(DungeonSeed.TOTAL_SEEDS);
			for (long i = 0; i < DungeonSeed.TOTAL_SEEDS; i++) {
				if (findingStatus != FINDING.CONTINUE || Thread.currentThread().isInterrupted()) {
					break;
				}
				long seedValue = (startSeed + i) % DungeonSeed.TOTAL_SEEDS;
				String seedCode = DungeonSeed.convertToCode(seedValue);
				statusText = Messages.get(SeedFinder.class, "searching", seedCode, i, getElapsedTime());
				lastTriedCount = i + 1;
				lastElapsed = getElapsedTime();
				matchedFloorInfo.clear();
				boolean hit;
				try {
					hit = testSeed(seedValue, floor, challenges);
				} catch (Throwable t) {
					//单个种子生成异常：跳过继续（不让一颗坏种子终止整次查找）
					hit = false;
				}
				if (hit) {
					//命中：重放该种子输出完整物品清单
					String log = logSeedItemsInternal(seedValue, floor, challenges);
					ArrayList<String> info = new ArrayList<>(matchedFloorInfo);
					SeedResult res = new SeedResult(log, seedCode, info, true);
					res.seedValue = seedValue;
					findingStatus = FINDING.STOP;
					return res;
				}
			}
		} finally {
			restoreEnv();
		}
		findingStatus = FINDING.STOP;
		return empty;
	}

	/** 单种子试探：初始化后逐层生成、逐堆匹配（含可选子层扫描）；满足 ANY（任一命中）或 ALL（全部命中）即返回。 */
	private boolean testSeed(long seedValue, int floors, int challenges) {
		initRunForSeed(seedValue, challenges);
		boolean[] itemsFound = new boolean[itemList.size()];
		for (int d = 0; d < floors; d++) {
			if (findingStatus != FINDING.CONTINUE || Thread.currentThread().isInterrupted()) {
				return false;
			}
			Random.resetGenerators();
			Dungeon.branch = 0;
			int recordDepth = Dungeon.depth;
			Level l = Dungeon.newLevel();
			if (l != null && !(l instanceof DeadEndLevel)) {
				if (matchLevel(itemsFound, l, recordDepth, null)) {
					return true;
				}
			}
			//子层搜查模式：额外扫描该层的支线（矿区/金库/围攻/战火支线），命中同样计入
			if (scanBranches) {
				for (SubLevel sub : sublevelsFor(recordDepth)) {
					Level sl = newSubLevel(sub.depth, sub.branch);
					if (sl != null && !(sl instanceof DeadEndLevel)) {
						if (matchLevel(itemsFound, sl, sub.depth, sub.name())) {
							return true;
						}
					}
				}
			}
			Dungeon.depth = recordDepth + 1;
		}
		return (Options.condition == Condition.ANY) ? anyTrue(itemsFound) : areAllTrue(itemsFound);
	}

	/** 匹配单层的全部物品（含主线任务奖励）；返回是否已满足命中条件（ANY 任一 / ALL 全部）。 */
	private boolean matchLevel(boolean[] itemsFound, Level l, int recordDepth, String subName) {
		ArrayList<Heap> heaps = new ArrayList<>(l.heaps.valueList());
		heaps.addAll(getMobDrops(l));
		for (Heap h : heaps) {
			for (Item item : h.items) {
				item.identify(false);	//byHero=false：查种不写物品图鉴
				for (int j = 0; j < itemList.size(); j++) {
					if (itemsFound[j]) continue;
					if (matches(itemList.get(j), item)) {
						recordFound(itemsFound, j, recordDepth, subName);
						if (Options.condition == Condition.ANY || areAllTrue(itemsFound)) {
							return true;
						}
					}
				}
			}
		}
		//任务奖励物品（幽灵护甲/武器、魔杖制造者两把魔杖、小鬼奖励）只在主线生成，子层不重复匹配
		if (subName == null) {
			matchQuest(itemsFound, recordDepth, Ghost.Quest.armor, Ghost.Quest.weapon,
					Wandmaker.Quest.wand1, Wandmaker.Quest.wand2, Imp.Quest.reward);
			if (Options.condition == Condition.ANY ? anyTrue(itemsFound) : areAllTrue(itemsFound)) {
				return true;
			}
		}
		return false;
	}

	/** 任务奖励物品匹配（幽灵护甲+武器 / 魔杖制造者两把魔杖备选 / 小鬼任务奖励）。 */
	private void matchQuest(boolean[] itemsFound, int recordDepth, Item... candidates) {
		for (Item item : candidates) {
			if (item == null) continue;
			item.identify(false);
			for (int j = 0; j < itemList.size(); j++) {
				if (itemsFound[j]) continue;
				if (matches(itemList.get(j), item)) {
					recordFound(itemsFound, j, recordDepth, null);
				}
			}
		}
	}

	/** 记录一条命中（子层命中时附子层名）。 */
	private void recordFound(boolean[] itemsFound, int j, int depth, String subName) {
		itemsFound[j] = true;
		if (subName == null) {
			matchedFloorInfo.add(Messages.get(SeedFinder.class, "matched_at", cleanWant(itemList.get(j)), depth));
		} else {
			matchedFloorInfo.add(Messages.get(SeedFinder.class, "matched_at_sub", cleanWant(itemList.get(j)), depth, subName));
		}
	}

	/** 子层扫描项：depth×branch 与显示名（"子层搜查模式"使用）。 */
	private static class SubLevel {
		final int depth;
		final int branch;
		private final String name;

		SubLevel(int depth, int branch, String name) {
			this.depth = depth;
			this.branch = branch;
			this.name = name;
		}

		String name() {
			return name;
		}
	}

	/**
	 * 该层在"子层搜查模式"下需要额外扫描的支线清单。
	 * <p>
	 * 支线体系（与 Dungeon.newLevel / 各关卡 build 对齐）：
	 * 矿区=分支1·11~14层；金库=分支1·16~19层；围攻=分支2·第9层（仅破败城市主题的种子）；
	 * 战火支线第1~4关=分支3~6·第19层、BOSS骨架=分支7·第5层（均仅"16层为战火世界主题"的种子）。
	 */
	private ArrayList<SubLevel> sublevelsFor(int depth) {
		ArrayList<SubLevel> list = new ArrayList<>();
		if (depth >= 11 && depth <= 14) {
			list.add(new SubLevel(depth, 1, Messages.get(SeedFinder.class, "branch_mining")));
		}
		if (depth >= 16 && depth <= 19) {
			list.add(new SubLevel(depth, 1, Messages.get(SeedFinder.class, "branch_vault")));
		}
		//围攻事件：仅"6~9 层为破败城市主题"的种子存在入口（ruinedCityPrison 为纯种子判定、无副作用）
		if (depth == 9 && Dungeon.ruinedCityPrison()) {
			list.add(new SubLevel(depth, SiegeEventLevel.BRANCH, Messages.get(SeedFinder.class, "branch_siege")));
		}
		//战火支线：仅"16 层为战火世界主题"的种子存在入口（searchFlowerWar 为复刻的种子判定）
		if (searchFlowerWar) {
			if (depth == WarSideLevel.EFFECTIVE_DEPTH) {
				for (int b = WarSideLevel.BRANCH; b < WarSideLevel.BOSS_BRANCH; b++) {
					list.add(new SubLevel(depth, b, Messages.get(SeedFinder.class, "branch_war_stage",
							b - WarSideLevel.BRANCH + 1)));
				}
			}
			if (depth == WarSideLevel.BOSS_DEPTH) {
				list.add(new SubLevel(depth, WarSideLevel.BOSS_BRANCH, Messages.get(SeedFinder.class, "branch_war_boss")));
			}
		}
		return list;
	}

	/** 生成一个子层：设置 branch/depth 后 newLevel，随后恢复"主线记账"的 depth/branch。 */
	private Level newSubLevel(int depth, int branch) {
		Random.resetGenerators();
		Dungeon.branch = branch;
		Dungeon.depth = depth;
		Level l = Dungeon.newLevel();
		//支线 build 可能把 Dungeon.depth 归一到它自己的等效层（如 WarSideLevel → 19 层）；恢复主线记账
		Dungeon.depth = depth;
		Dungeon.branch = 0;
		return l;
	}

	/**
	 * 单个目标匹配。
	 * 语法：{@code 名称} 模糊（去空白后子串包含）｜{@code "名称"} 精确（引号，完全相等）｜
	 * 两者均可追加 {@code +N} 等级后缀（如 板甲+3 / "板甲+3"）。
	 * 大小写、连续空白不敏感；物品名中 title() 自带的 +N 显示后缀会被剥离后再比对。
	 */
	private static boolean matches(String want, Item item) {
		if (want == null || item == null) return false;
		String w = want.trim();
		boolean precise = w.length() > 1 && w.startsWith("\"") && w.endsWith("\"");
		String base = precise ? w.substring(1, w.length() - 1).trim() : w;
		int wantLevel = -1;
		Matcher m = LEVEL_SUFFIX.matcher(base);
		if (m.matches()) {
			base = m.group(1).trim();
			try {
				wantLevel = Integer.parseInt(m.group(2));
			} catch (NumberFormatException ignored) {
				//保持 -1：按无等级后缀处理
			}
		}
		if (base.isEmpty()) return false;
		if (wantLevel >= 0 && item.level() != wantLevel) return false;
		String itemName = item.title().toLowerCase();
		Matcher im = LEVEL_SUFFIX.matcher(itemName);
		String itemBase = im.matches() ? im.group(1).trim() : itemName;
		String normItem = itemBase.replaceAll("\\s+", " ");
		String normBase = base.toLowerCase().replaceAll("\\s+", " ");
		if (precise) {
			return normItem.equals(normBase);
		}
		return normItem.contains(normBase);
	}

	/** 展示用的目标名（去引号、去首尾空白）。 */
	private static String cleanWant(String want) {
		String s = want == null ? "" : want.trim();
		if (s.length() > 1 && s.startsWith("\"") && s.endsWith("\"")) {
			s = s.substring(1, s.length() - 1).trim();
		}
		return s;
	}

	/** 目标列表清洗：trim、去空、去重（忽略大小写）。 */
	private static ArrayList<String> cleanList(String[] wanted) {
		ArrayList<String> list = new ArrayList<>();
		if (wanted == null) return list;
		for (String w : wanted) {
			if (w == null) continue;
			String s = w.trim();
			if (s.isEmpty()) continue;
			boolean dup = false;
			for (String exist : list) {
				if (exist.equalsIgnoreCase(s)) {
					dup = true;
					break;
				}
			}
			if (!dup) list.add(s);
		}
		return list;
	}

	// ==================== 种子分析（种子 → 全量清单） ====================

	/**
	 * 种子分析：真实重放该种子的逐层生成，输出完整物品清单。
	 * 入参 seedStr 可为种子代码（@@@-@@@-@@@）、纯数字或任意文本（与开局"自定义种子"同口径）。
	 */
	public String logSeedItems(String seedStr, int floors, int challenges) {
		long seedValue;
		try {
			seedValue = DungeonSeed.convertFromText(DungeonSeed.formatText(seedStr == null ? "" : seedStr));
			if (seedValue < 0) seedValue = 0;
		} catch (Throwable t) {
			return Messages.get(SeedFinder.class, "search_error", String.valueOf(t.getMessage()));
		}
		return logSeedItemsByValue(seedValue, floors, challenges);
	}

	/**
	 * 种子分析（直接传种子值）：真实重放该种子的逐层生成（含可选子层扫描），输出完整物品清单。
	 * 入参支持超出"可输种子范围"的值——每日挑战种子 = 日期时间戳 + TOTAL_SEEDS（供每日挑战页使用）。
	 */
	public String logSeedItemsByValue(long seedValue, int floors, int challenges) {
		findingStatus = FINDING.CONTINUE;
		Options.floors = floors;
		startTimer();
		saveEnv();
		try {
			String result = logSeedItemsInternal(seedValue, floors, challenges);
			findingStatus = FINDING.STOP;
			return result;
		} catch (Throwable t) {
			findingStatus = FINDING.STOP;
			return Messages.get(SeedFinder.class, "search_error", String.valueOf(t.getMessage()));
		} finally {
			restoreEnv();
		}
	}

	/** 真实重放：按 seedValue 逐层生成（主线 + 可选子层）并按类别汇总输出。 */
	private String logSeedItemsInternal(long seedValue, int floors, int challenges) {
		initRunForSeed(seedValue, challenges);
		StringBuilder result = new StringBuilder();
		//每日挑战种子（日期时间戳 + TOTAL_SEEDS）超出"可输种子范围"，不能折算为种子代码
		String code = (seedValue >= 0 && seedValue < DungeonSeed.TOTAL_SEEDS)
				? DungeonSeed.convertToCode(seedValue)
				: Messages.get(SeedFinder.class, "daily_code");
		result.append(Messages.get(SeedFinder.class, "seed_code")).append(code)
				.append(" (").append(seedValue).append(")\n");
		result.append(Messages.get(SeedFinder.class, "challenges_code")).append(challenges).append("\n\n");

		for (int d = 0; d < floors; d++) {
			if (findingStatus != FINDING.CONTINUE || Thread.currentThread().isInterrupted()) {
				break;
			}
			Random.resetGenerators();
			Dungeon.branch = 0;
			int recordDepth = Dungeon.depth;
			Level l = Dungeon.newLevel();
			if (l != null && !(l instanceof DeadEndLevel)) {
				appendLevelItems(result, l, recordDepth, null);
			}
			//子层搜查模式：额外输出该层支线（矿区/金库/围攻/战火支线）的完整清单
			if (scanBranches) {
				for (SubLevel sub : sublevelsFor(recordDepth)) {
					Level sl = newSubLevel(sub.depth, sub.branch);
					if (sl != null && !(sl instanceof DeadEndLevel)) {
						appendLevelItems(result, sl, sub.depth, sub.name());
					}
				}
			}
			Dungeon.depth = recordDepth + 1;
		}
		return result.toString();
	}

	/** 输出单层的分类物品清单（子层时附"子层名"标题；任务奖励仅主线输出）。 */
	private void appendLevelItems(StringBuilder result, Level l, int recordDepth, String subName) {
		if (subName == null) {
			result.append(Messages.get(SeedFinder.class, "floor_header", recordDepth)).append("\n\n");
		} else {
			result.append(Messages.get(SeedFinder.class, "floor_header_sub", recordDepth, subName)).append("\n\n");
		}
		ArrayList<Heap> heaps = new ArrayList<>(l.heaps.valueList());
		heaps.addAll(getMobDrops(l));

		ArrayList<Item> scrolls = new ArrayList<>();
		ArrayList<Item> potions = new ArrayList<>();
		ArrayList<Item> equipment = new ArrayList<>();
		ArrayList<Item> rings = new ArrayList<>();
		ArrayList<Item> artifacts = new ArrayList<>();
		ArrayList<Item> wands = new ArrayList<>();
		ArrayList<Item> forSales = new ArrayList<>();
		ArrayList<Item> others = new ArrayList<>();

		for (Heap h : heaps) {
			for (Item item : h.items) {
				item.identify(false);	//byHero=false：查种不写物品图鉴
				if (h.type == Heap.Type.FOR_SALE) {
					forSales.add(item);
				} else if (LOG_BLACKLIST.contains(item.getClass())) {
					//金币/露珠/钥匙/任务专用物等不列
				} else if (item instanceof Scroll) {
					scrolls.add(item);
				} else if (item instanceof Potion) {
					potions.add(item);
				} else if (item instanceof MeleeWeapon || item instanceof Armor) {
					equipment.add(item);
				} else if (item instanceof Ring) {
					rings.add(item);
				} else if (item instanceof Artifact) {
					artifacts.add(item);
				} else if (item instanceof Wand) {
					wands.add(item);
				} else {
					others.add(item);
				}
			}
		}

		appendItems(result, "scrolls", scrolls);
		appendItems(result, "potions", potions);
		appendItems(result, "equipment", equipment);
		appendItems(result, "rings", rings);
		appendItems(result, "artifacts", artifacts);
		appendItems(result, "wands", wands);
		appendItems(result, "for_sales", forSales);

		//任务奖励（幽灵：护甲+武器；魔杖制造者：两把魔杖备选；小鬼：奖励）——仅主线层输出
		if (subName == null) {
			if (Ghost.Quest.armor != null || Ghost.Quest.weapon != null) {
				ArrayList<Item> quest = new ArrayList<>();
				if (Ghost.Quest.armor != null) quest.add(Ghost.Quest.armor.identify(false));
				if (Ghost.Quest.weapon != null) quest.add(Ghost.Quest.weapon.identify(false));
				appendItems(result, "quest_ghost", quest);
			}
			if (Wandmaker.Quest.wand1 != null) {
				ArrayList<Item> quest = new ArrayList<>();
				quest.add(Wandmaker.Quest.wand1.identify(false));
				if (Wandmaker.Quest.wand2 != null) quest.add(Wandmaker.Quest.wand2.identify(false));
				appendItems(result, "quest_wandmaker", quest);
			}
			if (Imp.Quest.reward != null) {
				ArrayList<Item> quest = new ArrayList<>();
				quest.add(Imp.Quest.reward.identify(false));
				appendItems(result, "quest_imp", quest);
			}
		}

		appendItems(result, "others", others);
	}

	/** 附加一组物品：标题 + 每行一项（诅咒前缀 + 名称；title() 自带 +N 等级后缀）。 */
	private void appendItems(StringBuilder sb, String captionKey, ArrayList<Item> items) {
		if (items.isEmpty()) return;
		sb.append("【").append(Messages.get(SeedFinder.class, captionKey)).append("】\n");
		for (Item i : items) {
			sb.append("- ");
			if (i.cursed) {
				sb.append(Messages.get(SeedFinder.class, "cursed")).append(" ");
			}
			sb.append(i.title().toLowerCase()).append("\n");
		}
		sb.append("\n");
	}

	/**
	 * 收集"怪物身上尚未掉落的战利品"（以伪堆承载，仅供遍历匹配）：
	 * 普通雕像=手中武器；装甲雕像=护甲+武器；模仿怪=藏匿物品。
	 */
	private ArrayList<Heap> getMobDrops(Level l) {
		ArrayList<Heap> heaps = new ArrayList<>();
		if (l == null || l.mobs == null) return heaps;
		for (Mob m : l.mobs) {
			if (m instanceof Statue && !(m instanceof ArmoredStatue)) {
				Weapon w = ((Statue) m).weapon();
				if (w != null) {
					Heap h = new Heap();
					h.items = new LinkedList<>();
					h.items.add(w.identify(false));
					h.type = Heap.Type.HEAP;
					heaps.add(h);
				}
			} else if (m instanceof ArmoredStatue) {
				Heap h = new Heap();
				h.items = new LinkedList<>();
				Armor a = ((ArmoredStatue) m).armor();
				if (a != null) h.items.add(a.identify(false));
				Weapon w = ((Statue) m).weapon();
				if (w != null) h.items.add(w.identify(false));
				if (!h.items.isEmpty()) {
					h.type = Heap.Type.HEAP;
					heaps.add(h);
				}
			} else if (m instanceof Mimic) {
				ArrayList<Item> items = ((Mimic) m).items;
				if (items != null && !items.isEmpty()) {
					Heap h = new Heap();
					h.items = new LinkedList<>();
					for (Item item : items) {
						h.items.add(item.identify(false));
					}
					h.type = Heap.Type.HEAP;
					heaps.add(h);
				}
			}
		}
		return heaps;
	}

	// ==================== 查种沙箱 ====================

	/** 进入查种前保存环境（GamesInProgress.selectedClass 可能为 null，用完后原样恢复）。 */
	private void saveEnv() {
		if (!envSaved) {
			savedSelectedClass = GamesInProgress.selectedClass;
			GamesInProgress.selectedClass = HeroClass.WARRIOR;
			//事件房 paint 会置位全局"已见过"标记（MetaProgress.saveNeeded），回放期间逐种子还原，
			//避免查种烧掉玩家的"全局首次必现"特权
			savedSnowmanEventSeen = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.snowmanEventSeen();
			savedDemonHumanEventSeen = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.demonHumanEventSeen();
			envSaved = true;
		}
	}

	/** 退出查种后恢复环境。 */
	private void restoreEnv() {
		if (envSaved) {
			GamesInProgress.selectedClass = savedSelectedClass;
			com.shatteredpixel.shatteredpixeldungeon.MetaProgress.restoreSnowmanEventSeen(savedSnowmanEventSeen);
			com.shatteredpixel.shatteredpixeldungeon.MetaProgress.restoreDemonHumanEventSeen(savedDemonHumanEventSeen);
			envSaved = false;
		}
	}

	/**
	 * 查种专用初始化：只做"地牢生成所必需"的状态重置，复刻 {@code Dungeon.init()} 的生成相关
	 * 部分，并刻意剔除全部磁盘副作用（营地商人待交付分发/全局档写入/成就重置/回撤清理等）。
	 * 必须在查种线程（后台线程）调用；期间不要进行其它游戏内操作。
	 */
	private void initRunForSeed(long seedValue, int challenges) {
		Random.resetGenerators();

		Dungeon.initialVersion = Dungeon.version = Game.versionCode;
		Dungeon.challenges = challenges;
		Dungeon.consoleCheated = false;
		Dungeon.mobsToChampion = 1;

		Actor.clear();
		Actor.resetNextID();

		Dungeon.seed = seedValue;
		Dungeon.customSeedText = "";
		Dungeon.daily = false;
		Dungeon.dailyReplay = false;

		//与 Dungeon.init() 同款：用 seed+1 预先决定物品外观（药水颜色/卷轴符文/戒指宝石），
		//保证"查种看到的外观"与"同种子开局"一致
		Random.pushGenerator(seedValue + 1);
			Scroll.initLabels();
			Potion.initColors();
			Ring.initGems();
			Gem.initGems();

			SpecialRoom.initForRun();
			SecretRoom.initForRun();

			Generator.fullReset();
		Random.resetGenerators();

		Statistics.reset();
		Notes.reset();

		//查种口径（三期）：子层搜查模式开关 + 16 层主题种子判定。
		//⚠️ 不调用 Dungeon.flowerWarCity()：它对"尚未到达过 16 层的玩家"会写 SPDSettings.flowerWarFirst
		//（消耗"首次必定新地图"特权，属落盘副作用）——这里直接复刻其 50% 种子判定，
		//并把结果预置进 Statistics.flowerWarTheme（纯内存），使主线 16~19 层生成走与真实一致的分支。
		scanBranches = SPDSettings.seedfinderBranch();
		Random.pushGenerator(seedValue);
		searchFlowerWar = Random.Int(2) == 0;
		Random.popGenerator();
		Statistics.flowerWarTheme = searchFlowerWar
				? Statistics.FLOWER_WAR_NEW_MAP
				: Statistics.FLOWER_WAR_ORIGINAL;

		//楼层生成状态（只保留生成相关；runSettled 为 private 且与生成无关，不触碰）
		Dungeon.stoneFloor = 0;
		Dungeon.stonePure = false;
		Dungeon.stonePlaced = false;
		Dungeon.affixSixthUnlocked = false;
		Dungeon.affixSeventhUnlocked = false;
		Dungeon.purpleChestRolled = false;
		Dungeon.superScrollCrystalDropped = false;

		//本局唯一定时掉落/生成标记：查种每颗候选种子都要按“新局”状态重放。
		//否则上一颗候选命中福星剑后会把 luckyStarSwordDropped 置 true，
		//后续所有候选种子都不会再生成福星剑，表现为“查种器永远查不到福星剑”。
		Dungeon.luckyStarSwordDropped = false;
		Dungeon.immortalCloakChecked = false;
		Dungeon.immortalCloakDropped = false;
		Dungeon.vampireCountSpawned = false;
		Dungeon.vampireCountResolved = false;
		Dungeon.vampireCountDepth = -1;
		Dungeon.vampireCountFollowing = false;
		Dungeon.damoclesSpawned = false;

		//2026-11-05 对齐 Dungeon.init() 的"新局复位"：以下字段均为并行开发线后续新增的
		//"本局一次"生成状态，漏复位会继承玩家上一局残留 → 同种子分析结果漂移（查种器混乱根因）
		//全局唯一/限次掉落计数（金火药/不死之甲每局限量，残留会压掉后续候选种子的掉落）
		Dungeon.goldenGunpowderDropped = 0;
		Dungeon.defuseKitDropped = 0;
		Dungeon.defuseKitFloorDropped = new boolean[64];
		Dungeon.undyingArmorDropped = 0;
		//拟态怪全局配额：与 Dungeon.init() 同款（主随机流掷 0~2，放 init 末尾）
		Dungeon.mimicDoppelQuota = Random.Int(3);
		Dungeon.mimicDoppelPlaced = 0;
		//魅力互动标记（希洛尔/巨魔锻造师/神秘商人）：新局一律清零
		Dungeon.charmHiloUsed = false;
		Dungeon.charmTrollAffixUsed = false;
		Dungeon.charmMysteriousBossUsed = false;
		Dungeon.charmBossPreviewDepth = -1;
		Dungeon.charmBossPreviewAffixIds = null;
		//黑暗法师每局首杀掉落/困难词条自救；惊喜种子用种数/抽奖次数
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage.resetRunState();
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.resetRunState();
		//传奇天赋混沌吞噬/天赋已发放楼层
		Dungeon.chaosDevourPending = false;
		Dungeon.legendTalentGrantedFloors.clear();
		//查种口径"无传说天赋、无局外增益"：两个总闸也一并关掉（生成分支按裸开局走）
		Dungeon.legendTalentsEnabled = false;
		Dungeon.superTrinketsEnabled = false;
		//初始房间隐藏金币拾取标记
		Dungeon.hiddenGoldPicked = false;

		//雪原主题：按"裸开局"基线（连局计数=0，50%）复刻 rollSnowfield 的种子判定——
		//⚠️ 绝不能调用 rollSnowfieldForNewRun()：它写 MetaProgress.setSnowfieldStreak（落盘副作用）。
		//残留的 snowfieldThisRun 会让回放把 1~4 层全部按雪原生成（查种器地图主题混乱的根因）
		Dungeon.snowfieldThisRun = Dungeon.snowfieldRollForFinder(seedValue, 0);
		Dungeon.snowmanEventThisRun = Dungeon.snowfieldThisRun
				&& com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel.snowmanEventWillOccurThisRun();
		//事件房 paint 会写全局"已见过"标记：每颗候选种子回放前还原为查种前的快照，
		//保证各候选种子判定口径一致（首次必现特权不被回放消耗）
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.restoreSnowmanEventSeen(savedSnowmanEventSeen);
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.restoreDemonHumanEventSeen(savedDemonHumanEventSeen);

		Dungeon.depth = 1;
		Dungeon.branch = 0;
		Dungeon.generatedLevels.clear();

		Dungeon.gold = 0;
		Dungeon.energy = 0;

		//传说天赋：查种按"无天赋的基础生成"跑（与玩家代入前的最初生成一致）
		Dungeon.legendTalentChosen = false;
		Dungeon.legendMainSelectionDone = false;
		Dungeon.chosenLegendTalent = -1;
		Dungeon.chosenLegendTalents.clear();
		Dungeon.mutatedLegendTalents.clear();
		Dungeon.chaosSummonConsumed = false;
		Dungeon.legendSecondOffered = false;
		Dungeon.legendThirdOffered = false;
		Dungeon.legendGardenOffered = false;
		Dungeon.legendGardenPending = false;
		Dungeon.legendCrystalOffered = false;
		Dungeon.legendDyingCounterUsed = false;
		Dungeon.legendDyingCounterCooldown = 0;
		Dungeon.legendDelayPending = 0;
		Dungeon.legendDelayDueStage = 0;
		Dungeon.lastFloorGrantsDepth = 0;
		Dungeon.deepestFloorReached = 0;
		Dungeon.necromancerKernSummoned = false;
		Dungeon.chargingSlimeChance = 0.20f;
		Dungeon.giantHeartsDropped = 0;

		//无尽静态字段会参与 seedForDepth 的循环盐；查种必须按"无循环"的普通种子跑
		Dungeon.endless = false;
		Dungeon.endlessLoops = 0;

		Dungeon.droppedItems = new SparseArray<>();
		Dungeon.LimitedDrops.reset();
		Dungeon.chapters = new HashSet<>();

		//任务状态（影响任务物品的生成：幽灵护甲/武器、魔杖制造者魔杖、小鬼奖励等）
		Ghost.Quest.reset();
		Wandmaker.Quest.reset();
		Blacksmith.Quest.reset();
		Imp.Quest.reset();
		VillagerRefugee.Quest.reset();
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.reset();
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman.Quest.reset();

		//查种用英雄（部分生成逻辑按英雄职业分支，如"英雄遗骸的职业专属掉落"）
		Dungeon.hero = new Hero();
		Dungeon.hero.live();
		GamesInProgress.selectedClass.initHero(Dungeon.hero);
	}

	// ==================== 小工具 ====================

	private static boolean areAllTrue(boolean[] array) {
		for (boolean b : array) {
			if (!b) return false;
		}
		return true;
	}

	private static boolean anyTrue(boolean[] array) {
		for (boolean b : array) {
			if (b) return true;
		}
		return false;
	}
}
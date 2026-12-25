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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrowSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CurveView;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineSense;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFilter;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionConfig;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeScrollConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FlameTransitionLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FlowerWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Hell18Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleDepthsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SiegeEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.watabou.noosa.Game;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.SparseArray;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.TimeZone;

public class Dungeon {

	//enum of items which have limited spawns, records how many have spawned
	//could all be their own separate numbers, but this allows iterating, much nicer for bundling/initializing.
	public static enum LimitedDrops {
		//limited world drops
		STRENGTH_POTIONS,
		UPGRADE_SCROLLS,
		ARCANE_STYLI,
		ENCH_STONE,
		INT_STONE,
		TRINKET_CATA,
		LAB_ROOM, //actually a room, but logic is the same

		//Health potion sources
		//enemies
		SWARM_HP,
		NECRO_HP,
		BAT_HP,
		WARLOCK_HP,
		//Demon spawners are already limited in their spawnrate, no need to limit their health drops
		//alchemy
		COOKING_HP,
		BLANDFRUIT_SEED,

		//Other limited enemy drops
		SLIME_WEP,
		SKELE_WEP,
		THEIF_MISC,
		GUARD_ARM,
		SHIELDED_GUARD_ARM, //持盾监狱守卫：首杀掉落一次判定（之后降为8%）
		EVIL_DWARF_BERSERK, //邪恶矮人战士：狂暴药水首杀50%（之后10%）
		FLAME_SLIME_POTION, //火焰史莱姆：火焰药水首杀50%（之后20%）
		SHAMAN_WAND,
		DM200_EQUIP,
		GOLEM_EQUIP,

		//containers
		VELVET_POUCH,
		SCROLL_HOLDER,
		POTION_BANDOLIER,
		MAGICAL_HOLSTER,
		FOOD_BAG,
		//收纳袋（2026-11-20）：每种每局最多获得 1 个；在袋子首次被英雄获得时置位
		TRINKET_POUCH,
		RING_POUCH,

		//lore documents
		LORE_SEWERS,
		LORE_PRISON,
		LORE_CAVES,
		LORE_CITY,
		LORE_HALLS,

		//雪原千足虫（雪原层替换蝇群）：治疗药水首杀 20%（之后每次 10%，全局至多 3 瓶）
		//追加式（枚举按 name() 存入 Bundle，追加不影响旧档）
		SNOW_CENTIPEDE_HP,
		//回声蝙蝠：每局玩家阵营首杀 50% 掉落治疗药水（一次性）
		ECHO_BAT_HP,
		//单手镰刀（2026-11-03）：2 阶掉落全局唯一
		ONE_HAND_SICKLE,
		//强盗掠刀（强盗 20%）/ 锯齿强盗弯刀（精英 10%）：每局各至多 1 把
		BANDIT_SABER,
		//死亡笔记（2026-11-05）：全局每局至多出现 1 把
		DEATH_NOTE,
		SAWTOOTH_BANDIT_SCIMITAR,
		FIRST_PURPLE_CHEST_GEM,
		RARE_GEM_KILLS;

		public int count = 0;

		//for items which can only be dropped once, should directly access count otherwise.
		public boolean dropped(){
			return count != 0;
		}
		public void drop(){
			count = 1;
		}

		public static void reset(){
			for (LimitedDrops lim : values()){
				lim.count = 0;
			}
		}

		public static void store( Bundle bundle ){
			for (LimitedDrops lim : values()){
				bundle.put(lim.name(), lim.count);
			}
		}

		public static void restore( Bundle bundle ){
			for (LimitedDrops lim : values()){
				if (bundle.contains(lim.name())){
					lim.count = bundle.getInt(lim.name());
				} else {
					lim.count = 0;
				}
				
			}
		}

	}

	public static int challenges;
	public static float mobsToChampion;

	//无尽模式（2026-10-25）：本局是否开启、已完成循环数、当前层是否有待弹的选择窗。
	//惩罚乘区在循环时按最终属性判定并永久累积：movePenalty ≤ 1（越小越慢），atkPenalty ≥ 1（越大攻击间隔越长）。
	public static boolean endless = false;
	public static int endlessLoops = 0;
	public static boolean endlessPromptPending = false;
	//已处理过选择窗的标记（循环数*100+层号）：同一循环的同一层只弹一次；读档也不会重复弹。
	//-2 表示本局还未处理过任何一次。
	public static int endlessPromptHandled = -2;
	public static float endlessMovePenalty = 1f;
	public static float endlessAtkPenalty = 1f;

	public static Hero hero;
	public static Level level;

	public static QuickSlot quickslot = new QuickSlot();
	
	public static int depth;
	//determines path the hero is on. Current uses:
	// 0 is the default path
	// 1 is for quest sub-floors
	public static int branch;

	//keeps track of what levels the game should try to load instead of creating fresh
	public static ArrayList<Integer> generatedLevels = new ArrayList<>();

	public static int gold;
	public static int energy;

	// 传奇天赋系统：已选天赋(-1=未选) 与 是否已弹出过选择窗口
	// 仅在选择时设置，用于判断 "首次进入第2层" 是否弹窗及当前生效天赋
	public static boolean legendTalentChosen = false;
	// 第一次主选择（第 2 层；混沌地牢为第 1 层）是否已用掉（选完或放弃都算）。
	// 与 legendTalentChosen 分开：花园全解锁后第 1 层的「额外选择」选了天赋也会把
	// legendTalentChosen 置 true（hasLegendTalent 依赖它），但不应占用主选择次数——
	// 之前两者混用一个标记，导致第 1 层拿了花园天赋后第 2 层不再弹主选择。
	public static boolean legendMainSelectionDone = false;
	public static int chosenLegendTalent = -1;
	// 所有已生效的传奇天赋枚举名集合（支持第2层与第7层叠加选择）。
	// 注意：必须用稳定的枚举名（而非 ordinal）做标识——枚举中途插入新天赋会让 ordinal 整体错位，
	// 导致"已选天赋"排除失效、同一天赋被重复选择。
	public static HashSet<String> chosenLegendTalents = new HashSet<>();

	// 传奇天赋·混沌召唤：经"质变"获得的天赋枚举名集合（显示名前加"质变*"前缀，效果与同名天赋一致）。
	public static HashSet<String> mutatedLegendTalents = new HashSet<>();

	// 传奇天赋·混沌召唤：是否已消费（质变后置位）。混沌召唤"选中即质变"会把它从 chosenLegendTalents
	// 移除，若只靠"集合是否包含"做去重校验，"已拥有"检查会永久失效——它会被反复刷出、反复质变。
	// 本标记让混沌召唤全局限一次：质变后永久退池、不可再选（2026-10-13 多选漏洞修复）。
	public static boolean chaosSummonConsumed = false;

	// 传奇天赋·混沌召唤：待吞噬"下一次传说天赋选择"的一次性标记。
	// 混沌召唤选中即质变（立刻获得 2 个质变天赋）后置位；下一次本应弹出传说天赋选择窗时，
	// 该次选择被吞噬（不弹窗、不发放天赋），底部日志提示"混沌召唤吞噬了你的传说天赋"。
	// 标记消费后即清零，保证再下一次选择正常弹出（避免永久锁死）。
	public static boolean chaosDevourPending = false;

	//本局是否启用传奇天赋：仅影响新建存档(init时按全局设置读取)；读旧档时缺省视为启用，已创建的存档不受影响
	public static boolean legendTalentsEnabled = true;

	/** 超级饰品开关的本局快照：新局开始时读取设置；中途切换不影响本局。 */
	public static boolean superTrinketsEnabled = false;

	// 第7层是否已弹出过第二次天赋选择（只弹一次）
	public static boolean legendSecondOffered = false;
	public static boolean legendThirdOffered = false;

	// 花园全解锁后第 1 层的额外天赋选择：是否已弹出过 / 是否待弹（混沌地牢需等第 1 层原有选择关闭后再弹）
	public static boolean legendGardenOffered = false;
	public static boolean legendGardenPending = false;
	/** 黑龙水晶每局额外一次花园天赋选择是否已消费 */
	public static boolean legendCrystalOffered = false;
	// 黑龙水晶额外选择到期时若已有传说窗在屏：先挂起，当前窗关闭后按顺序补弹。
	// 本进程内一次性状态，不入档；读档后由楼层检查重新计算。
	public static boolean legendCrystalPending = false;
	// 福星 2500 层等奖励性额外选择在已有传说窗时的排队次数：窗口关闭后逐个补弹，
	// 避免两个选择窗叠在一起、以及切屏快照被后开的窗覆盖。本进程内状态，不入档。
	public static int legendBonusPending = 0;
	// 同层多个「第 1/2/3 次」传说选择同时到期时，被在屏窗口挡住的待弹位（位掩码）：
	// 1=主选择、2=第二次、4=第三次。当前窗关闭后由补弹链按顺序补弹。本进程内状态，不入档。
	public static int legendPrimaryPending = 0;

	// 传说天赋切屏修复（2026-11-15，开关 SPDSettings.legendSwitchFix 默认开启）：
	// 选择窗的切屏快照（序列化字符串；null/空 = 无）。窗口创建/刷新时写入、消费或新局时清空；
	// 随存档持久化，读档后由 GameScene.create → WndChooseTalent.restorePendingOffer 原样恢复，
	// 避免切屏/场景重建/重启后重新随机（刷新）或福星 2500 层额外选择直接消失。
	// 关闭设置时不写不读，行为与旧版完全一致。
	// volatile：渲染线程（窗口创建/刷新）写，Actor 线程的自动存档 / 场景重建路径读。
	public static volatile String legendPendingOffer = null;

	// 传说天赋·每层硬上限（保留给未来非选择窗发放路径）：记录"已在哪些层发放过（非豁免）传说天赋"的层号集合。
	// 当前所有选择窗（主/第二/第三/花园/水晶/福星奖励/延迟等待）都豁免此上限：
	// 每个窗口都有独立机会标记，重复发放由 WndChooseTalent.isOfferOpen + grantLegendTalent 去重拦截；
	// 旧档/试炼补发时多个正式机会可能同层到期，硬上限会吞掉后到期的选择（漏发）。
	// 必须跨存档持久化（含回撤快照）——否则切屏/读档/回撤即可绕过每层上限重复领取。
	public static HashSet<Integer> legendTalentGrantedFloors = new HashSet<>();

	// 濒死反击天赋：一局一次标记（true=已使用，保留兼容旧存档）；实际可用性看冷却
	public static boolean legendDyingCounterUsed = false;
	// 濒死反击天赋：剩余冷却的新楼层数（0=可用；触发后置 5，每个真·新楼层递减 1）
	public static int legendDyingCounterCooldown = 0;

	// 延迟等待（2026-12-02）：待补弹的额外传说天赋选择次数与到期阶段（1/2/3）
	public static int legendDelayPending = 0;
	public static int legendDelayDueStage = 0;

	// 亡灵术士进层一次性效果（乌鸦视野首次进入 / 药水大师 +2 刷新药水）上次已生效的楼层。
	// 仅当到达不同的新楼层时才再次触发，防止重复上下楼反复刷药水/反复虚弱。
	public static int lastFloorGrantsDepth = 0;

	// 本局已到达过的最深楼层（"新楼层"判定基准）：
	// "新楼层" = 首次下到比该值更深的楼层；上下楼往返已访问过的楼层不再触发，
	// 统一约束沉重石板(Wounded)、宠物史莱姆复活、净化冷却等所有进层一次性效果。
	public static int deepestFloorReached = 0;

	// 亡灵术士是否已在本局第2层召唤过守护骷髅雅克布*克恩（只召唤一次，防止反复上下楼重复刷新）
	public static boolean necromancerKernSummoned = false;

	//巨型蓄能史莱姆全局出现概率（初始20%，每出现一只-3%，最低10%）
	public static float chargingSlimeChance = 0.20f;

	//巨人僵尸/红眼巨人僵尸已掉落的巨人之心总数（全局存档上限2个）
	public static int giantHeartsDropped = 0;

	//黄金火药：本局所有来源（自然刷新 + 紫宝箱/土堆/普通箱子）合计已产出数量（上限 2）
	public static int goldenGunpowderDropped = 0;

	//绝命精英：本局精英掉落升级卷轴的数量（2026-11-08 玩家口径：每局全局最多 2 张）
	public static int eliteUpgradeScrollsDropped = 0;

	//拆弹包：本局所有来源合计已产出数量（上限 3，恐怖陷阱 5）；每层所有来源至多 1 个
	public static int defuseKitDropped = 0;
	public static boolean[] defuseKitFloorDropped = new boolean[64];

	//不死之甲：本局所有来源（常规掉落/商店/亡灵女王房/装甲僵尸携带）合计已产出数量（全局上限 2）
	public static int undyingArmorDropped = 0;

	//微型帐篷（2026-11-14 新增）：本局剩余武器升级次数（休整完成时消耗 1 次，全局上限 3）
	public static final int TENT_UPGRADE_USES_PER_RUN = 3;
	public static int tentUpgradeUsesLeft = TENT_UPGRADE_USES_PER_RUN;

	//拟态怪全局配额：新局按种子随机 0~2 只；mimicDoppelPlaced 为已放置数（放置即消耗）
	public static int mimicDoppelQuota = 0;
	public static int mimicDoppelPlaced = 0;

	//末影人（2026-11-20 新增稀有怪）：闪现符石本局已掉落次数，用于递减掉落概率（50%→40%→…→1%）
	public static int endermanStonesDropped = 0;

	//特异强化石：整局唯一的出现层号（0=未决定，会在最早一层生成时补决定；-1=本局不出现）、
	//版本（true=纯净 / false=混沌）、是否已放置（防止读档/重进本层重复生成）
	public static int stoneFloor = 0;
	public static boolean stonePure = false;
	public static boolean stonePlaced = false;

	//词条挑战·负数模式：神秘商人解锁后，本局武器/投掷物/防具词条上限 5→6，且词条可能为负
	public static boolean affixSixthUnlocked = false;

	//成就「百词斩」解锁后：神秘商人改为解锁"第 7 个词条"（神器第 5），本局生效
	public static boolean affixSeventhUnlocked = false;

	//2026-10-25 魅力互动·整局一次性标记（随存档）
	public static boolean charmHiloUsed = false;            //繁花世界·希洛尔
	public static boolean charmTrollAffixUsed = false;      //巨魔锻造师·无词条武器加 1 词条
	public static boolean charmMysteriousBossUsed = false;  //神秘商人·未来 BOSS 预告
	//神秘商人的 BOSS 词条预掷结果：depth 与 ids 一起存；BOSS 生成时优先消费
	public static int charmBossPreviewDepth = -1;
	public static int[] charmBossPreviewAffixIds = null;
	
	//特殊事件·瞬移宝箱：本局是否已进行过刷新判定（首次判定层 12%，其后各层 4%）
	public static boolean purpleChestRolled = false;

	//次级BOSS库房·水晶宝箱：本局是否已额外掉落过超级卷轴（**全局唯一**：10% 判定，命中置位后不再出；
	//判定发生在关卡生成期，RNG 随种子固定，故结果"根据种子决定"，重进同层结果一致）
	public static boolean superScrollCrystalDropped = false;

	//福星系统·福星剑：本局是否已掉落过福星剑（每局至多 1 把）。
	//是否"本局会生成福星剑"由种子一次性判定（见 luckyStarSwordSpawned，无需存档字段）；
	//"是否已掉落"是本局运行时状态，需入档（防读档后重复掉落）。
	public static boolean luckyStarSwordDropped = false;

	//不朽斗篷：是否掉落由种子一次性判定（5%，见 immortalCloakSpawned()，无需存档字段）；
	//"是否已判定过"与"是否已掉落"为本局运行时状态，需入档（防读档/重进本层后再次判定或重复掉落）。
	public static boolean immortalCloakChecked = false;
	public static boolean immortalCloakDropped = false;

	//吸血鬼伯爵：目标层（16~19 之一，同种子恒定，见 vampireCountFloor()）；
	//是否已出现（**全局唯一**）、已出现所在层（用于"玩家越过它下楼 → 跟到下一层"）、是否已了结（击杀/取走斗篷）
	public static boolean vampireCountSpawned = false;
	public static boolean vampireCountResolved = false;
	public static int vampireCountDepth = -1;
	public static boolean vampireCountFollowing = false;

	//达克摩斯之剑：本局是否已生成（全局唯一）。祭坛房 15% 额外生成，生成成功即置位；
	//读档后必须保持，否则重进本层会再生成一把。
	public static boolean damoclesSpawned = false;

	//法典：空即是无（2026-11-20）：本局是否已掉落（每局最多 1 本；读档保持）
	public static boolean emptinessCodexDropped = false;

	//雪原主题：本局下水道章节（1~4 层 / 第 5 层 BOSS）是否为雪原风格（**本局唯一**）。
	//开新局时由 rollSnowfieldForNewRun() 一次性掷定并写入存档键 snowfield_run；
	//读档只恢复该值、绝不重掷（否则同局上下楼会变脸，且跨局连局计数会被重复增减）。
	public static boolean snowfieldThisRun = false;

	/** 本局是否会生成「残破的雪人」事件房（开新局时预演一次并随档持久化，供雪蛋刷新判定）。 */
	public static boolean snowmanEventThisRun = false;
	//死亡洞窟主题：11~14层主线 50% 替换，开局一次判定并随存档恢复。
	public static boolean deathCaveThisRun = false;
	/** 第 25 层「七宗罪——色欲」替代古神的生成开关。 */
	public static final boolean HUYIN_FINAL_BOSS_ENABLED = true;
	public static final boolean PUCCI_FINAL_BOSS_ENABLED = true;
	/** 第五阶段龙泉驿巨龙开关。正式美术仍在占位阶段，玩法开关先固定开启。 */
	public static final boolean LONGQUANYI_DRAGON_FINAL_BOSS_ENABLED = true;
	public static final int HALLS_BOSS_YOG = 0;
	public static final int HALLS_BOSS_HUYIN = 1;
	public static final int HALLS_BOSS_PUCCI = 2;
	public static final int HALLS_BOSS_DRAGON = 3;
	private static int hallsBossThisRun = HALLS_BOSS_YOG;
	private static boolean huYinThisRun;
	private static boolean hallsAltarSpent;

	//死亡洞窟第18层咕璐璐双事件进度（随本局存档，不跨局继承）。
	//0=未定，1=水晶矿洞，2=地牢对弈。
	public static int deathCaveGululuEventType = 0;
	public static boolean deathCaveGululuQuestAccepted = false;
	public static boolean deathCaveGululuRewardClaimed = false;
	public static boolean deathCaveGululuPetGranted = false;
	public static boolean deathCaveGululuEventDone = false;

	public static HashSet<Integer> chapters;

	public static SparseArray<ArrayList<Item>> droppedItems;

	//first variable is only assigned when game is started, second is updated every time game is saved
	public static int initialVersion;
	public static int version;

	public static boolean daily;
	public static boolean dailyReplay;

	public static String customSeedText = "";
	public static long seed;
	public static long lastPlayed;

	/**
	 * 控制台作弊局（玩家设定 2026-10-10 修订）：只有「在本局游戏内打开过控制台」的那一个存档才是作弊局——
	 * ①无法解锁任何成就；②行为不计入累积型成就的累积（见 Badges 各 count/unlock 的 gate）；
	 * ③楼层图标（MenuPane.depthIcon）染红提示。标记在 MenuPane 呼出控制台时写入本局并立即随存档持久化
	 * （键 console_cheated）；旧档无此键 = false。花园控制台为局外工具，不再影响任何存档（修复：
	 * 原实现从花园全局标记快照，导致开过一次控制台后所有新开存档全部变成作弊局）。
	 */
	public static boolean consoleCheated;

	/**
	 * 本局是否捡过初始房间的隐藏金币（{@link com.shatteredpixel.shatteredpixeldungeon.items.InitialGold}，玩家口径 2026-11-01）。
	 * <p>
	 * 捡过就封死这局的营地金币收益：胜利/死亡结算一分不带出，商店也不能寄存（见 {@link #convertRunGold}、
	 * Shopkeeper#depositGold）。随本局存档持久化（键 hidden_gold_picked）；旧档无此键 = false。
	 */
	public static boolean hiddenGoldPicked;

	/** 本局是否已在首个含锻造/回收站的炼金房生成宝石摘除器（纯新增键，旧档缺键 = false） */
	public static boolean spawnedFirstForgeRemover;

	// ── 菜鸟模式（2026-11-11）────────────────────────────────────────────────
	/**
	 * 菜鸟模式局内快照（玩家口径 2026-11-11）：本局是否处于菜鸟模式。
	 * 新局由 Dungeon.init 按「设置开启 或 前3局强制」写入；随本局存档持久化（键 rookie），
	 * 旧档无此键 = false。局中一切判定（成就闸/护符/金币折扣/挑战上限）只读本快照。
	 */
	public static boolean rookie;

	// ── 娱乐挑战（2026-11-21）────────────────────────────────────────────────
	/**
	 * 娱乐挑战局内快照（独立位掩码，取值见 Challenges.FUN_*）。
	 * 新局由 Dungeon.init 按设置写入并剥离不适用模式；随本局存档持久化（键 fun_challenges），
	 * 旧档缺键 = 0。局中一切判定只读本快照。
	 */
	public static int funChallenges;

	/**
	 * 本局是否为娱乐局（任意一位娱乐挑战开启）。
	 * 开启后：不解锁任何东西、护符至多 2、精灵任务失效、营地金币 -35%、排行榜不计分。
	 */
	public static boolean funMode;

	/**
	 * 家园药水/卷轴配置的本局快照。
	 * <p>
	 * 新开局时从当前家园配置生成；读档时从存档恢复。旧存档没有该快照 = 全部启用。
	 * 局外（营地/标题，hero == null）生成时改读家园当前配置，见 {@link HomeFilter#forGeneration()}。
	 */
	public static HomeFilter.Snapshot homeFilter;

	/**
	 * 家园药水配置的本局快照（v5）。
	 * 新开局从家园格子配置生成；读档从存档恢复；旧档缺键 = null = 不替换。
	 */
	public static HomePotionConfig.Snapshot homePotionSnapshot;

	/**
	 * 家园卷轴配置的本局快照（v6，图书馆）。
	 * 新开局从家园格子配置生成；读档从存档恢复；旧档缺键 = null = 不替换。
	 */
	public static HomeScrollConfig.Snapshot homeScrollSnapshot;

	/**
	 * 本局新手教程 UI 是否已结束（BUG 修复 2026-11-12）：菜鸟局里 GameScene 曾把
	 * 状态栏/工具栏的隐藏条件绑在 SPDSettings.intro()（局内恒 = rookie，整局为 true）上，
	 * 导致任何场景重建（读档/重进）都会把 UI 重新藏起来且难以恢复。
	 * 现在隐藏只在「未看过教程 UI」时生效：endIntro() 置位本标记，随本局存档持久化
	 * （键 intro_done）；旧档无此键 = false（老菜鸟存档下次进场景会补一次教程恢复流程，幂等安全）。
	 */
	public static boolean introDone;

	/**
	 * 本局已收集的营地金币总数（玩家口径 2026-11-11，排行榜展示用）：
	 * 商店老板寄存 + 通关/死亡结算入账之和（菜鸟模式按 75 折扣后口径计入）。
	 * 随本局存档持久化（键 camp_gold_gained），防读档丢失；旧档无此键 = 0。
	 */
	public static int campGoldGained;
	/** 结算后给排行榜读取的快照，防止某些胜利过场清理局内状态后显示 0。 */
	public static int settledCampGoldGained;

	/** 本局通过地牢怪物掉落获得的家园资源（排行榜展示用，2026-11-25）。 */
	public static int homeDropWood, homeDropStone, homeDropFood, homeDropIron;

	/** 菜鸟模式营地金币折扣：入账 ×0.75 向下取整；娱乐挑战 ×0.65（与菜鸟取更严格者，不叠乘）；其余原值。 */
	public static int rookieGoldDiscount( int amount ){
		if (funMode) return (int)(amount * 0.65f);
		return rookie ? (int)(amount * 0.75f) : amount;
	}

	/** 菜鸟模式营地金币入账：折扣后金额入账并计入本局营地金币收集数（排行榜展示用）。 */
	public static void depositRunCampGold( int amount ){
		int discounted = rookieGoldDiscount( amount );
		if (discounted <= 0) return;
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.deposit( discounted );
		campGoldGained += discounted;
	}


	//we initialize the seed separately so that things like interlevelscene can access it early
	public static void initSeed(){
		//试炼之地（2026-10-31）/ 地牢之弈：强制随机种子，忽略每日与自定义种子。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			customSeedText = "";
			seed = DungeonSeed.randomSeed();
			return;
		}
		if (daily) {
			//Ensures that daily seeds are not in the range of user-enterable seeds
			seed = SPDSettings.lastDaily() + DungeonSeed.TOTAL_SEEDS;
			DateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
			format.setTimeZone(TimeZone.getTimeZone("UTC"));
			customSeedText = format.format(new Date(SPDSettings.lastDaily()));
		} else if (!SPDSettings.customSeed().isEmpty()){
			customSeedText = SPDSettings.customSeed();
			seed = DungeonSeed.convertFromText(customSeedText);
		} else {
			customSeedText = "";
			seed = DungeonSeed.randomSeed();
		}
	}
	
	public static void init() {

		//新局先清掉上一局的家园白名单快照，避免开局早期生成误用旧快照
		homeFilter = null;
		homePotionSnapshot = null;
		homeScrollSnapshot = null;

		initialVersion = version = Game.versionCode;
		//观察者模式（玩家口径 2026-10-28）：原本一律无挑战；现在只放行「双重困难」这一位
		//（观察者挑战页唯一可勾的项），其余挑战位一律剥掉。
		//双重困难走**独立设置项**（SPDSettings.doubleHard），普通挑战设置里再也没有这一位，
		//玩家在普通模式取消勾选才真的取消得掉（旧版混存在 challenges 里，普通页看不到也点不掉）。
		challenges = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				//宝可梦模式（2026-11-10）：删除挑战模式，强制 0。
				? 0
				: com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				//地牢之弈（2026-10-29）：棋盘不吃任何挑战，强制 0。
				? 0
				: com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				? (((SPDSettings.doubleHard() || com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.bootDoubleHard())
					? com.shatteredpixel.shatteredpixeldungeon.Challenges.DOUBLE_HARD : 0)
					| (SPDSettings.superAI() ? com.shatteredpixel.shatteredpixeldungeon.Challenges.SUPER_AI : 0))
				//普通模式：老存档的 challenges 里可能还残留这一位（challenges() 已经剥过一道，这里再兜一层）
				: TrialMode.active ? TrialChallenges.selected()
				: (SPDSettings.challenges() & ~Challenges.DOUBLE_HARD);
		//试炼之地 / 地牢之弈：每日挑战标记强制关闭（选角页的每日入口也会被拦截）
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			daily = false;
			dailyReplay = false;
		}
		//非地牢之弈开新局时清掉可能残留的对弈静态状态
		if (!com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.setStandalone( false );
			com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.reset();
		}
		//菜鸟模式（2026-11-11）：仅主线普通局生效——观察者（rookieActive 内部排除）、宝可梦、
		//地牢之弈、试炼、自定义种子局一律不吃；快照进局，局中改设置不影响当局
		rookie = !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				&& customSeedText.isEmpty()
				&& SPDSettings.rookieActive();
		//教程 UI 结束标记（2026-11-12）：新局一律从「未看过教程」开始
		introDone = false;
		campGoldGained = 0;
		settledCampGoldGained = 0;
		homeDropWood = homeDropStone = homeDropFood = homeDropIron = 0;
		//菜鸟模式挑战上限：总挑战数 ≤ 7，超出按 MASKS 顺序剥离（与 WndChallenges 存回口径一致）
		if (rookie && com.shatteredpixel.shatteredpixeldungeon.Challenges.activeChallenges( challenges ) > com.shatteredpixel.shatteredpixeldungeon.Challenges.ROOKIE_MAX_CHALLENGES){
			int kept = 0;
			int masked = 0;
			for (int m : com.shatteredpixel.shatteredpixeldungeon.Challenges.MASKS){
				if ((challenges & m) != 0 && kept < com.shatteredpixel.shatteredpixeldungeon.Challenges.ROOKIE_MAX_CHALLENGES){
					masked |= m;
					kept++;
				}
			}
			challenges = masked;
		}
		//无尽模式（2026-10-25）：只影响新开的局；观察者 强制关闭，其余模式可与挑战/每日/种子同开
		endless = SPDSettings.endless()
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.TrialMode.active;
		//无尽模式（2026-11-14 新增设定）：开启无尽进入游戏时，本局自动开启困难词条挑战——
		//① 自动置入「词条挑战」挑战位（随存档持久化，BOSS词条/怪物词条/词条天赋全部生效）；
		//② 「更难的词条挑战」层面在本局内自动视为开启（见 BossAffixFuncs.harderAffixChallenge 的无尽豁免），
		//   不依赖设置页勾选。放在菜鸟上限剥离之后：自动开启优先，菜鸟+无尽同开时词条位不回剥。
		if (endless) {
			challenges |= com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE;
		}
		//娱乐挑战（2026-11-21）：独立快照，不写入 challenges 位，因此不影响 1.25^n 倍率与菜鸟 7 项上限。
		//观察者/宝可梦/地牢之弈/试炼/自定义种子局一律不吃（与无尽模式同口径）；
		//「新春快乐」仅在春节窗口（除夕~正月十五）内生效，窗口外新局自动剥离该位。
		funChallenges = TrialMode.active ? TrialChallenges.fun() : SPDSettings.funChallenges()
				& com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_ALL;
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			funChallenges = 0;
		} else if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active || !customSeedText.isEmpty()){
			//2026-12-01 玩家口径：零分赌徒允许与自定义种子 / 试炼之地同时开启
			//（这两种局此前被整段清零，导致开局没有财富戒指）。其余娱乐挑战仍按原口径排除。
			funChallenges &= com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_ZERO_SCORE;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.utils.Holiday.springFestivalActive()){
			funChallenges &= ~com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_SPRING;
		}
		funMode = funChallenges != 0;
		//宝可梦模式：每日挑战一并删除
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			daily = false;
			dailyReplay = false;
		}
		endlessLoops = 0;
		endlessPromptPending = false;
		endlessPromptHandled = -2;
		endlessMovePenalty = 1f;
		endlessAtkPenalty = 1f;
		//魅力互动：新局一律清零
		charmHiloUsed = false;
		charmTrollAffixUsed = false;
		charmMysteriousBossUsed = false;
		charmBossPreviewDepth = -1;
		charmBossPreviewAffixIds = null;
		//黑暗法师：每局首杀掉落 / 困难词条自救，新局一律清零
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage.resetRunState();
		//控制台作弊标记：不再从花园档案快照（修复：曾导致开过一次控制台后所有新存档均为作弊局）。
		//新局一律干净；只有在本局游戏内打开过控制台（MenuPane）才会标记为作弊局并随该存档持久化。
		consoleCheated = false;
		//初始房间隐藏金币：新局一律重置（见 hiddenGoldPicked）
		hiddenGoldPicked = false;
		spawnedFirstForgeRemover = false;
		mobsToChampion = 1;

		Actor.clear();
		Actor.resetNextID();

		//回撤：开新局，清空上一局遗留的快照栈（避免把上一局状态撤进本局）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.clear();

		//天赋主动技能键的自定义摆放位置：新局一律回到默认竖排（不继承上一局；读档那条路由 restoreFromBundle 覆盖）
		com.shatteredpixel.shatteredpixeldungeon.ui.TalentQuickButton.resetPositions();
		//罡气护符主动键的自定义摆放位置：同样新局重置
		com.shatteredpixel.shatteredpixeldungeon.ui.GasShieldQuickButton.resetPosition();

		//offset seed slightly to avoid output patterns
		Random.pushGenerator( seed+1 );

			Scroll.initLabels();
			Potion.initColors();
			Ring.initGems();
			com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.initGems();

			SpecialRoom.initForRun();
			SecretRoom.initForRun();

			Generator.fullReset();

		Random.resetGenerators();
		
		Statistics.reset();
		Notes.reset();

		//新局兜底：清空拟态怪待显型队列与“假楼梯落到初始口”标记，
		//避免上一局在坠落途中结束/被杀进程后污染新档第 1 层。
		com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner.clearPendingReveals();
		com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.fallToEntrance = false;

		//新局开始：复位结算标记（本局的失败/胜利结算只生效一次）
		runSettled = false;

		//新局开始：复位特异强化石的世界生成状态（层号将在最早一层生成时决定）
		stoneFloor = 0;
		stonePure = false;
		stonePlaced = false;

		//新局开始：复位词条第6条/负数解锁状态
		affixSixthUnlocked = false;
		affixSeventhUnlocked = false;

		//新局开始：复位瞬移宝箱刷新判定状态
		purpleChestRolled = false;

		//新局开始：复位水晶宝箱超级卷轴掉落判定状态
		superScrollCrystalDropped = false;

		//新局开始：复位福星剑掉落判定状态
		luckyStarSwordDropped = false;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hell18MobHelper.reset();

		//新局开始：复位不朽斗篷判定状态与吸血鬼伯爵出现状态
		immortalCloakChecked = false;
		immortalCloakDropped = false;
		vampireCountSpawned = false;
		vampireCountResolved = false;
		vampireCountDepth = -1;
		vampireCountFollowing = false;

		//新局开始：达克摩斯之剑唯一性复位
		damoclesSpawned = false;

		//新局开始：法典：空即是无掉落唯一性复位
		emptinessCodexDropped = false;

		quickslot.reset();
		QuickSlotButton.reset();
		Toolbar.swappedQuickslots = false;
		
		depth = 1;
		branch = 0;
		//试炼之地（2026-10-31）：整局走独立 branch，关卡/存档与主线、其它支线完全分开。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			com.shatteredpixel.shatteredpixeldungeon.TrialMode.resetRunState();
			branch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
		}
		NewbieProtection.start();
		generatedLevels.clear();
		hallsAltarSpent = false;

		gold = 0;
		energy = 0;

		legendTalentChosen = false;
		legendMainSelectionDone = false;
		chosenLegendTalent = -1;
		chosenLegendTalents.clear();
		mutatedLegendTalents.clear();
		chaosSummonConsumed = false;
		chaosDevourPending = false;
		legendSecondOffered = false;
		legendThirdOffered = false;
		legendGardenOffered = false;
		legendGardenPending = false;
		legendCrystalOffered = false;
		legendCrystalPending = false;
		legendBonusPending = 0;
		legendPrimaryPending = 0;
		legendPendingOffer = null;
		legendTalentGrantedFloors.clear();
		legendDyingCounterUsed = false;
		legendDyingCounterCooldown = 0;
		legendDelayPending = 0;
		legendDelayDueStage = 0;
		lastFloorGrantsDepth = 0;
		deepestFloorReached = 0;
		//新一批天赋的本局计数（惊喜种子的用种数/抽奖次数）跟着一起清零
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.resetRunState();

		//新建存档是否启用传奇天赋：读取全局设置(默认关闭)
		legendTalentsEnabled = SPDSettings.legendTalents();
		//超级饰品：新局快照；未解锁时强制关闭，中途切换不改变本局
		superTrinketsEnabled = MetaProgress.isSuperTrinketsUnlocked() && SPDSettings.superTrinkets();
		necromancerKernSummoned = false;
		chargingSlimeChance = 0.20f;
		giantHeartsDropped = 0;
		goldenGunpowderDropped = 0;
		eliteUpgradeScrollsDropped = 0;
		defuseKitDropped = 0;
		defuseKitFloorDropped = new boolean[64];
		undyingArmorDropped = 0;

		//微型帐篷（2026-11-14 新增）：本局剩余武器升级次数（休整完成时消耗 1 次，全局上限 3）
		tentUpgradeUsesLeft = TENT_UPGRADE_USES_PER_RUN;

		//末影人（2026-11-20 新增稀有怪）：闪现符石本局掉落计数归零
		endermanStonesDropped = 0;

		droppedItems = new SparseArray<>();

		LimitedDrops.reset();
		
		chapters = new HashSet<>();
		
		Ghost.Quest.reset();
		Wandmaker.Quest.reset();
		Blacksmith.Quest.reset();
		Imp.Quest.reset();

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee.Quest.reset();
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.reset();
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman.Quest.reset();

		hero = new Hero();
		hero.live();
		
		Badges.reset();
		
		GamesInProgress.selectedClass.initHero( hero );

		//统计埋点：新开一局记录职业（模式局与自定义种子局在 Telemetry 内部排除）
		Telemetry.recordClass( hero.heroClass );

		//宝可梦模式（原型）：开局发放 5 个驯兽球
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			com.shatteredpixel.shatteredpixeldungeon.items.Pokeball balls =
					new com.shatteredpixel.shatteredpixeldungeon.items.Pokeball();
			balls.quantity( 5 );
			balls.identify();
			balls.collect();
		}

		//地牢之弈：英雄固定 500 血（不受职业/天赋影响）。总闸未开时完全跳过。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) {
			hero.HT = hero.HP = com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.HERO_MAX_HP;
		}

		//营地商人「购买初始物品」：待交付清单发放到本局开局背包（发放一次后立即清空，避免反复生效）
		MetaProgress.loadGlobal();
		//家园系统：新开局把当前家园配置快照进本局（只影响本局随机生成，旧存档读档走 restoreGame）
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.ensureInitialized();
		homeFilter = HomeFilter.snapshotForNewRun();
		homePotionSnapshot = HomePotionConfig.snapshotForNewRun();
		homeScrollSnapshot = HomeScrollConfig.snapshotForNewRun();
		//试炼之地（2026-10-31）：不消费营地待交付清单 —— 那是玩家为**主线**购买的物资，
		//若在试炼局发放会被一次性清空，等于把主线的东西消耗在模式局里。
		//观察者模式（玩家口径 2026-11-01）：同理跳过 —— 那一局的英雄是 AI，营地买的东西
		//发给它等于凭空烧掉，玩家打完观察者模式主线物资就没了。
		if (!com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.deliverPending( hero );
		}

		//传奇天赋·私房钱：开局按叠加层数发金币（每层 20）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.grantPocketMoney( hero );

		//拟态怪：新局按种子随机全局配额 0~2 只（放在 init 末尾，避免扰动既有随机流）
		mimicDoppelQuota = Random.Int(3);
		mimicDoppelPlaced = 0;

		//雪原主题：本局是否雪原（跨局概率衰减）。**只在全新开局掷这一次**，结果随存档键 snowfield_run 持久化；
		//读档走 restoreGame 直接恢复该键，绝不重掷、也不再次增减连局计数。
		rollSnowfieldForNewRun();
		rollDeathCaveForNewRun();
		if (HUYIN_FINAL_BOSS_ENABLED && PUCCI_FINAL_BOSS_ENABLED && LONGQUANYI_DRAGON_FINAL_BOSS_ENABLED
				&& !SpectatorMode.active && !PokemonMode.active && !DungeonChessMode.active) {
			hallsBossThisRun = rollHallsBoss(seed);
		} else if (HUYIN_FINAL_BOSS_ENABLED && !SpectatorMode.active
				&& !PokemonMode.active && !DungeonChessMode.active && rollHuYin(seed)) {
			hallsBossThisRun = HALLS_BOSS_HUYIN;
		} else {
			hallsBossThisRun = HALLS_BOSS_YOG;
		}
		huYinThisRun = (hallsBossThisRun == HALLS_BOSS_HUYIN);
	}

	public static int rollHallsBoss(long runSeed) {
		Random.pushGenerator(runSeed ^ 0xD25B05537BC91FADL);
		try {
			return Random.Int(4);
		} finally {
			Random.popGenerator();
		}
	}

	static boolean rollHuYin(long runSeed) {
		return rollHallsBoss(runSeed) == HALLS_BOSS_HUYIN;
	}

	public static boolean huYinInHalls() {
		//开关关闭时，旧存档里已保存的 huYinThisRun=true 也不会生成胡银，统一回到古神。
		return HUYIN_FINAL_BOSS_ENABLED && hallsBossThisRun == HALLS_BOSS_HUYIN;
	}

	public static boolean pucciInHalls() {
		return PUCCI_FINAL_BOSS_ENABLED && hallsBossThisRun == HALLS_BOSS_PUCCI;
	}

	public static boolean dragonInHalls() {
		return LONGQUANYI_DRAGON_FINAL_BOSS_ENABLED && hallsBossThisRun == HALLS_BOSS_DRAGON;
	}

	public static int hallsBossType() {
		return hallsBossThisRun;
	}

	public static boolean hallsAltarAvailable() {
		boolean beforeBoss = TrialMode.active
				? branch == TrialMode.TRIAL_BRANCH && depth == 14
				: branch == 0 && depth == 24;
		return beforeBoss && level instanceof HallsLevel && !DungeonChessMode.active
				&& !SpectatorMode.active && !PokemonMode.active && !hallsAltarSpent
				&& !levelHasBeenGenerated(depth + 1, branch)
				&& HUYIN_FINAL_BOSS_ENABLED && PUCCI_FINAL_BOSS_ENABLED
				&& LONGQUANYI_DRAGON_FINAL_BOSS_ENABLED;
	}

	/** Called only on a confirmed, paid offering. Both alternatives have equal weight. */
	public static void rerollHallsBoss() {
		if (!hallsAltarAvailable()) return;
		setHallsBoss((hallsBossThisRun + 1 + Random.Int(3)) % 4);
		hallsAltarSpent = true;
	}

	public static void setHallsBossForTest(int bossType) {
		setHallsBoss(bossType);
	}

	private static void setHallsBoss(int bossType) {
		hallsBossThisRun = bossType;
		huYinThisRun = (bossType == HALLS_BOSS_HUYIN);
	}

	/** 死亡洞窟主题：独立种子流 50%，仅新局判定一次。 */
	public static void rollDeathCaveForNewRun(){
		//新局：清空矿洞蜘蛛桥格静态镜像（变怪物挑战，2026-12-01）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.resetStaticBridge();
		deathCaveGululuEventType = 0;
		deathCaveGululuQuestAccepted = false;
		deathCaveGululuRewardClaimed = false;
		deathCaveGululuPetGranted = false;
		deathCaveGululuEventDone = false;
		//2026-11-14 恢复投放：死亡洞窟专属机器人已完成，重新启用 11~14 层主题替换。
		//存档键 death_cave_run 读写保留——进行中的旧存档按原主题恢复。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			deathCaveThisRun = false;
			return;
		}
		Random.pushGenerator( seed + 771771L );
		deathCaveThisRun = Random.Int(2) == 0;
		Random.popGenerator();
	}

	/** 无尽循环怪物成长倍率：每次循环复利叠加，做上限钳制避免 int 溢出。 */
	public static float endlessHpMul(){
		return (float)Math.min(1e9, Math.pow(1.5, endlessLoops));
	}

	public static float endlessDmgMul(){
		return (float)Math.min(1e6, Math.pow(1.2, endlessLoops));
	}

	public static float endlessAccMul(){
		return (float)Math.min(1e6, Math.pow(1.25, endlessLoops));
	}

	public static float endlessEvaMul(){
		return (float)Math.min(1e6, Math.pow(1.15, endlessLoops));
	}

	/**
	 * 循环重置时执行一次：移速/攻速超过 300% 就把对应属性永久削减 20%。
	 * <p>必须在 GameScene 内（点击「继续」的当下）调用——Hero.speed() 会触碰 sprite；
	 * 且 attackDelay() 顶部有「下一次攻击免费」的消费分支，存在这类状态时本轮跳过，避免误消耗。
	 */
	public static void applyEndlessPlayerPenalty(){
		if (!endless || hero == null) return;

		if (hero.speed() > 3f){
			endlessMovePenalty *= 0.8f;
		}

		boolean freeAttack = hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.CrackedClockBuff.class) != null
				|| hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlitzTracker.class) != null
				|| hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.LethalMomentumTracker.class) != null
				|| com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.isFreeAttackArmed();
		if (!freeAttack){
			float delay = hero.attackDelay();
			if (delay > 0f && delay < 1f/3f){
				endlessAtkPenalty *= 1.25f;
			}
		}
	}

	/**
	 * 「继续」发放 1 枚局外护符；沿用 AmuletScene 口径：作弊局与自定义种子局不发。
	 * 2026-11-01 玩家口径：无尽模式只有第一个循环发护符，后续循环不再发（endlessLoops 此时已 +1）。
	 */
	public static void grantEndlessCharm(){
		if (consoleCheated || !customSeedText.isEmpty()) return;
		if (endlessLoops > 1) return;
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.loadGlobal();
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.addYendorCharm(1, "继续游戏");
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.saveGlobal(true);
	}

	public static boolean isChallenged( int mask ) {
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) {
			return false;
		}
		return (challenges & mask) != 0;
	}

	public static boolean chessBlocksLegendTalents() {
		return DungeonChessMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active();
	}

	/* 判断当前生效的传奇天赋是否为指定天赋 */
	public static boolean hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t ) {
		//宝可梦模式：传说天赋整体禁用（效果不生效、选择窗不弹）
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;
		return legendTalentChosen && chosenLegendTalents.contains( t.name() );
	}

	/* 记录一个已选中的传奇天赋（支持多次选择叠加生效） */
	public static void chooseLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t ) {
		//宝可梦模式：禁止获得传说天赋
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active || chessBlocksLegendTalents()) return;
		legendTalentChosen = true;
		chosenLegendTalent = t.ordinal();
		chosenLegendTalents.add( t.name() );
	}

	/* 判断某个天赋是否还没被选择（第7层排除已选天赋） */
	public static boolean canChooseLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t ) {
		if (t == null) return false;
		//混沌召唤：质变后永久不可再选。它"选中即质变"时会把自己从 chosenLegendTalents 移除，
		//只查"集合是否包含"会永久失效（BUG-20261013-06 的放大器），必须叠加独立消费标记。
		if (t == com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.CHAOS_SUMMON
				&& chaosSummonConsumed){
			return false;
		}
		return !chosenLegendTalents.contains( t.name() );
	}

	/** 本层是否还允许发放（非豁免）传说天赋——每层硬上限 1 次。 */
	public static boolean legendFloorGrantAllowed( boolean exemptFromFloorLimit ) {
		return exemptFromFloorLimit || !legendTalentGrantedFloors.contains( depth );
	}

	/**
	 * 传说天赋·唯一发放闸门：幂等 + 每层硬上限校验。
	 * <p>所有"通过选择窗 / 质变"发放传说天赋的路径都必须经此方法，禁止直接操作集合。
	 * @param t 要发放的天赋
	 * @param exemptFromFloorLimit true = 豁免每层上限（花园额外选择·植物池 / 混沌召唤质变）
	 * @return 是否真的发放（false = 已拥有/已消费，或本层已发放过且未豁免）
	 */
	public static boolean grantLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t, boolean exemptFromFloorLimit ) {
		return grantLegendTalent( t, exemptFromFloorLimit, "UNKNOWN" );
	}

	/**
	 * 传说天赋·唯一发放闸门（带来源）。
	 * @param source 选择来源：MAIN/SECOND/THIRD/GARDEN/CRYSTAL/BONUS/MUTATE/CONSOLE，仅用于统计埋点
	 */
	public static boolean grantLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t, boolean exemptFromFloorLimit, String source ) {
		if (t == null || chessBlocksLegendTalents()) return false;
		if (!canChooseLegendTalent( t )){
			logLegend("grant rejected (already owned/consumed): " + t.name());
			return false;
		}
		if (!legendFloorGrantAllowed( exemptFromFloorLimit )){
			logLegend("grant rejected (floor " + depth + " already granted, one-per-floor limit): " + t.name());
			return false;
		}
		chooseLegendTalent( t );
		if (!exemptFromFloorLimit){
			legendTalentGrantedFloors.add( depth );
		}
		//统计埋点：记录成功选中的传说天赋（控制台来源在 Telemetry 内部忽略）
		Telemetry.recordTalent( t, source, hero != null ? hero.heroClass : null, depth );
		//成就「绝世天骄」：跨局累计选取传说天赋次数（唯一发放闸门，涵盖三选一/花园额外/混沌质变/福星奖励）
		Badges.countLegendarySelected();
		logLegend("grant OK: " + t.name() + " floor=" + depth + " exempt=" + exemptFromFloorLimit);
		return true;
	}

	/** 传说天赋状态变更日志埋点（logcat / 桌面日志文件；不进游戏内日志，不影响玩家）。 */
	private static void logLegend( String msg ) {
		com.watabou.utils.DeviceCompat.log( "LegendTalent", msg );
	}

	/* 传奇天赋·混沌召唤：从已选集合中移除一个天赋（其选择次数/主选择标记不回退）。 */
	public static void removeLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t ) {
		chosenLegendTalents.remove( t.name() );
		mutatedLegendTalents.remove( t.name() );
		//2026-11-08 修复：标志位必须跟集合同步。此前删光后 legendTalentChosen 仍为 true，
		//hasLegendTalent 直接返回 false，但「本局是否获得过传说天赋」的判据
		//（成就大道至简 / 克苏鲁 / 尤格 / 专家模式）读的是它，会误判成"拿到过"。
		legendTalentChosen = !chosenLegendTalents.isEmpty();
	}

	/* 传奇天赋·混沌召唤：该天赋是否经"质变"获得（显示名加"质变*"前缀）。 */
	public static boolean isLegendTalentMutated( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent t ) {
		return mutatedLegendTalents.contains( t.name() );
	}

	/* 传奇天赋·混沌召唤：是否已消费（质变后置位；全局限一次，防重复质变刷天赋）。 */
	public static boolean isChaosSummonConsumed() {
		return chaosSummonConsumed;
	}

	/* 传奇天赋·混沌召唤：标记为已消费（质变流程入口调用，幂等）。 */
	public static void consumeChaosSummon() {
		chaosSummonConsumed = true;
	}

	/* 传奇天赋·混沌召唤：是否有一次待吞噬的"下一次传说天赋选择"。 */
	public static boolean isChaosDevourPending() {
		return chaosDevourPending;
	}

	/* 传奇天赋·混沌召唤：置位"下一次传说天赋选择将被吞噬"（质变时调用，幂等）。 */
	public static void markChaosDevourPending() {
		chaosDevourPending = true;
	}

	/* 传奇天赋·混沌召唤：消费"待吞噬"标记；返回 true 表示本次选择应被吞噬（一次性，消费后清零）。 */
	public static boolean consumeChaosDevourPending() {
		if (!chaosDevourPending) return false;
		chaosDevourPending = false;
		return true;
	}

	public static boolean levelHasBeenGenerated(int depth, int branch){
		return generatedLevels.contains(depth + 1000*branch);
	}
	
	private static Level selectLevel() {
		Level level = null;
		if (branch == 0) {
			switch (depth) {
				case 1:
				case 2:
				case 3:
				case 4:
					//雪原主题：第 1 层按种子判定（50%，开局定好），命中则下水道 1~4 层
					//全部为雪原风格（仅地图元素/音乐/移速改变，怪物/布局/机制沿用 SewerLevel）
					level = snowfieldSewers() ? new SnowfieldLevel() : new SewerLevel();
					break;
				case 5:
					//雪原种子局：第5层改为雪原BOSS层（雪山大脚怪）；未命中仍是原版 Goo
					level = snowfieldSewers() ? new SnowfieldBossLevel() : new SewerBossLevel();
					break;
				case 6:
				case 7:
				case 8:
				case 9:
					//破败城市主题：第6层按种子判定（50%，开局定好），命中则监狱章节 6~9 层
					//全部为废墟城市风格（仅地图元素与背景音乐改变，怪物/布局/机制沿用 PrisonLevel）
					level = ruinedCityPrison() ? new RuinedCityLevel() : new PrisonLevel();
					break;
				case 10:
					level = new PrisonBossLevel();
					break;
				case 11:
				case 12:
				case 13:
				case 14:
					level = deathCaveThisRun ? new DeathCavesLevel() : new CavesLevel();
					break;
				case 15:
					level = new CavesBossLevel();
					break;
				case 16:
				case 17:
					//繁花世界主题：第16层按种子判定（50%，开局定好），命中则城市章节16~19层
					//整体替换为新主题（16~17=繁花世界，18~19=战火世界，第20层BOSS不变）
					level = flowerWarCity() ? new FlowerWorldLevel() : new CityLevel();
					break;
				case 18:
					// 第三阶段的死亡洞窟标记不能覆盖第四阶段的城市或转场。
					level = flowerWarCity() ? new FlameTransitionLevel() : new CityLevel();
					break;
				case 19:
					level = flowerWarCity() ? new WarWorldLevel() : new CityLevel();
					break;
				case 20:
					level = new CityBossLevel();
					break;
				case 21:
				case 22:
				case 23:
				case 24:
					//地狱十八层主题：第 21~24 层按独立种子 50% 判定替换原版恶魔大厅；第 25 层 BOSS 不变
					level = hell18Halls() ? new Hell18Level() : new HallsLevel();
					break;
				case 25:
					level = new HallsBossLevel();
					break;
				case 26:
					level = new LastLevel();
					break;
				case 27:
				case 28:
				case 29:
					//最终之地常规楼层（第27~29层）：由第25层古神层的中央坍塌坑跳入第27层，
					//27→28→29 走楼梯，第29层楼梯通向第30层BOSS层。
					level = new FinaleDepthsLevel();
					break;
				case 30:
					//最终之地BOSS层（占位古神）：古神死亡后出口开放，通向第31层真结局。
					level = new FinaleBossLevel();
					break;
				case 31:
					//最终之地终点层（FinaleLevel）：第30层楼梯到达，或古神层坍塌后直达（旧路径兼容）。
					level = new FinaleLevel();
					break;
				default:
					level = new DeadEndLevel();
			}
		} else if (branch == 1) {
			switch (depth) {
				case 11:
				case 12:
				case 13:
				case 14:
					level = new MiningLevel();
					break;
				case 16:
				case 17:
				case 18:
				case 19:
					level = new VaultLevel();
					break;
				default:
					level = new DeadEndLevel();
			}
		} else if (branch == SiegeEventLevel.BRANCH) {
			//围攻事件（破败城市第9层左侧小路尽头的特殊关卡）
			level = new SiegeEventLevel();
		} else if (branch >= WarSideLevel.BRANCH && branch <= WarSideLevel.BOSS_BRANCH) {
			//战火世界支线副本：第1~4关 = (depth 19, branch 3~6) 战火外观普通关；
			//第5关 = (depth 5, branch 7) BOSS 关骨架（本次无 BOSS 本体）。
			//按 branch 分发：depth 记的是"主线等效层"，第1~4关同为19，靠 branch 区分关卡序号。
			level = (branch == WarSideLevel.BOSS_BRANCH) ? new WarSideBossLevel() : new WarSideLevel();
		} else if (branch == com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel.BRANCH) {
			//死亡洞窟双事件·水晶矿洞（depth 固定 14，branch 9）
			level = new com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel();
		} else if (branch == com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.BRANCH) {
			//死亡洞窟双事件·地牢对弈（depth 固定 14，branch 10）
			level = new com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel();
		} else {
			level = new DeadEndLevel();
		}
		return level;
	}

	public static Level newLevel() {
		Dungeon.level = null;
		Actor.clear();

		Level level = selectLevel();


		//地牢之弈：整局只有一张 9×9 棋盘关（总闸 DungeonChessMode.active 未开时恒为 false，
		//正常游玩 / 观察者 零变化）。位置必须在上面 switch 之后、create() 之前，
		//否则会被"按深度选类"的 else 链覆盖。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !(level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.ChessStandaloneLevel)) {
			level = new com.shatteredpixel.shatteredpixeldungeon.levels.ChessStandaloneLevel();
		}

		//试炼之地（2026-10-31）：18 层压缩路线，全部复用主线现成关卡类。
		//总闸未开或处于非试炼分支时不覆盖，主线/支线/观察者/地牢之弈零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				&& branch == com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH) {
			level = com.shatteredpixel.shatteredpixeldungeon.TrialMode.newLevel(depth);
		}

		//宝可梦模式·开放地图（2026-11-21）：新局且"开放地图局"标记为 true 时，
		//普通层（1~30 内非 BOSS）生成 64×64 开放地图；BOSS 层 5/10/15/20/25/30 继续走上面的
		//原版 switch，不改 BOSS 关卡类。旧档无标记时完全走原逻辑。
		//位置必须在 switch 与地牢之弈/试炼覆盖之后、create() 之前，否则会被"按深度选类"的 else 链覆盖。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.openMapRun()
				&& branch == 0
				&& com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute.isOpenDepth(depth)) {
			level = new com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel(
					com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute.stageOf(depth));
		}

		//dead end levels get cleared, don't count as generated
		if (!(level instanceof DeadEndLevel)){
			//this assumes that we will never have a depth value outside the range 0 to 999
			// or -500 to 499, etc.
			if (!generatedLevels.contains(depth + 1000*branch)) {
				generatedLevels.add(depth + 1000 * branch);
			}

			if (depth > Statistics.deepestFloor && branch == 0) {
				Statistics.deepestFloor = depth;

				if (Statistics.qualifiedForNoKilling) {
					Statistics.completedWithNoKilling = true;
				} else {
					Statistics.completedWithNoKilling = false;
				}
			}
		}

		Statistics.qualifiedForBossRemainsBadge = false;
		
			level.create();
			if (branch == 0) Statistics.qualifiedForNoKilling = !bossLevel();

		//宝可梦模式·开放地图（2026-11-21）：BOSS 层生成后，把上行入口 REGULAR_ENTRANCE 的
		//destDepth 重映射到本阶段起始层（5n-4），使 BOSS 上行回到同一张开放地图，
		//而不是生成 5n-1 的重复地图。只改入口；30 层出口/终局与 BOSS 本体不改。
		if (level != null
				&& com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.openMapRun()
				&& branch == 0
				&& com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute.isBossDepth(depth)) {
			LevelTransition bossEntrance = level.getTransition(LevelTransition.Type.REGULAR_ENTRANCE);
			if (bossEntrance != null) {
				bossEntrance.destDepth = com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute.stageStartDepth(
						com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute.stageOf(depth));
				bossEntrance.destBranch = branch;
			}
		}

		//【2026-10-26 修复（无尽模式天狗层"没有生成钥匙 / 捡了也开不了门"）】
		//骷髅钥匙(SkeletonKey)的 KeyReplacementTracker 按 depth 记录"本层需要几把钥匙"，
		//该记录常驻、不随地图重建清零。无尽循环会删档重新生成旧楼层，
		//于是上一轮算出的需求数（门已被骷髅钥匙开掉时通常是 0）被套到新地图上，
		//新生成的铁钥匙一捡就被当成"多余钥匙"删除 ⇒ 天狗大门再也开不了。
		//新建关卡 = 新地图，需求必须重新统计（-1 = 下次开锁/拾取时按当前地图重算）。
		if (branch == 0 && hero != null
				&& hero.buff( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.KeyReplacementTracker.class ) != null){
			hero.buff( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey.KeyReplacementTracker.class ).clearDepth();
		}
		Statistics.qualifiedForBossChallengeBadge = false;
		
		
		return level;
	}
	
	public static void resetLevel() {
		
		Actor.clear();
		
		level.reset();
		switchLevel( level, level.entrance() );
	}

	public static long seedCurDepth(){
		return seedForDepth(depth, branch);
	}

	public static long seedForDepth(int depth, int branch){
		int lookAhead = depth;
		lookAhead += 30*branch; //Assumes depth is always 1-30, and branch is always 0 or higher

		//无尽循环：每轮混入循环数，重新生成的地图/房间/怪物才是新的；
		//普通局与旧档 endlessLoops=0，种子与原来完全一致
		long runSeed = seed;
		if (endless && endlessLoops > 0){
			runSeed ^= endlessLoops * 0x9E3779B97F4A7C15L;
		}

		Random.pushGenerator( runSeed );

			for (int i = 0; i < lookAhead; i ++) {
				Random.Long(); //we don't care about these values, just need to go through them
			}
			long result = Random.Long();

		Random.popGenerator();
		return result;
	}

	//破败城市主题：监狱章节（6~9层）是否变为废墟城市风格。
	//基于种子的确定性计算：新游戏开局即定，50%概率；同一存档/同一种子结果恒定，
	//读档、上下楼往返均一致；无需新增存档字段，旧档天然兼容。
	public static boolean ruinedCityPrison() {
		//宝可梦模式：不生成僵尸层（破败城市），监狱章节固定原版主题。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;
		//观察者模式（惊天大变）第二阶段：6~9 层**固定**为破败城市主题，不受种子 50% 影响。
		//玩家口径 2026-10-07：「第二阶段始终为破败城市主题」。
		//只在该模式下生效；正常游玩照旧走下面的 50% 种子判定，一字不变。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return true;
		Random.pushGenerator( seed );
		boolean result = Random.Int(2) == 0;
		Random.popGenerator();
		return result;
	}

	/** 地狱十八层主题判定的独立种子偏移（避免与其他主题判定同源相关）。 */
	private static final long HELL_18_SEED_OFFSET = 181818L;

	/**
	 * 地狱十八层主题：第五阶段（21~24层）是否替换为黑曜熔岩主题。
	 * 基于种子的确定性 50% 判定：同一存档/同一种子结果恒定，读档与上下楼一致；无需新增存档字段。
	 */
	public static boolean hell18Halls() {
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) {
			return false;
		}
		Random.pushGenerator( seed + HELL_18_SEED_OFFSET );
		boolean result = Random.Int(2) == 0;
		Random.popGenerator();
		return result;
	}

	/** 雪原主题判定的独立种子偏移（与其他主题判定错开随机流；先例：RuinedCityLevel.SIEGE_PASSAGE_SEED_OFFSET=510061L）。 */
	private static final long SNOWFIELD_SEED_OFFSET = 660660L;

	/**
	 * 开新局时掷定「本局是否雪原主题」——**只在 {@link #init()} 里调用一次**。
	 * <p>跨局概率衰减（玩家口径 2026-10-23）：连续开出雪原越多次，后续越难再开出——
	 * chance = 0.5 × 0.8^(max(0, streak-2))：前两局仍是 50%，之后每多连一局打八折（40%、32%…）。
	 * <p>命中 → 连局计数 +1；未命中 → 清零（下次重新从 50% 起）。
	 * <p>判定走独立随机流 seed+SNOWFIELD_SEED_OFFSET（与原 50% 种子判定同一条流），
	 * 因此同一种子在同一 streak 下结果恒定；**读档绝不调用本方法**，否则会重掷并重复增减 streak。
	 */
	public static void rollSnowfieldForNewRun(){
		//观察者模式：本局固定不开雪原（见 snowfieldSewers 的恒 false），也不参与连局计数，
		//避免在特殊模式里"白刷"连局数、把正常模式的衰减概率改坏。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				
				//试炼之地（2026-10-31）/ 地牢之弈：同样固定不雪原、不参与连局计数，避免改坏主线雪原概率。
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			snowfieldThisRun = false;
			snowmanEventThisRun = false;
			return;
		}

		int streak = MetaProgress.snowfieldStreak();
		boolean result = rollSnowfield( streak );

		snowfieldThisRun = result;
		snowmanEventThisRun = result && com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel.snowmanEventWillOccurThisRun();
		MetaProgress.setSnowfieldStreak( result ? streak + 1 : 0 );
	}

	/**
	 * 新局过场预演：新局第一次进 {@link com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene}
	 * 时 {@link #init()} 还没执行，{@link #snowfieldThisRun} 仍是上一局的值，会导致
	 * 「实际是雪原、过场却显示下水道海报与介绍」。
	 * <p>本方法用与 {@link #rollSnowfieldForNewRun()} 完全相同的种子流与概率算出结果，
	 * 但<b>不写字段、不增减连局计数</b>；随后 init() 里正式掷出的结果必然与预演一致。
	 */
	public static boolean previewSnowfieldForNewRun(){
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			return false;
		}
		return rollSnowfield( MetaProgress.snowfieldStreak() );
	}

	/** 雪原本局判定（独立随机流，同种子同 streak 结果恒定）。 */
	private static boolean rollSnowfield( int streak ){
		float chance = 0.5f * (float)Math.pow( 0.8, Math.max( 0, streak - 2 ) );
		Random.pushGenerator( seed + SNOWFIELD_SEED_OFFSET );
		boolean result = Random.Float() < chance;
		Random.popGenerator();
		return result;
	}

	/**
	 * 查种器等生成回放工具用：按给定种子值与连局计数复刻 {@link #rollSnowfield} 的判定，
	 * 纯计算无副作用——不写字段、不动 {@code MetaProgress} 连局计数。
	 * 查种器按"裸开局"基线传 streak=0（50%），结果与真实新局完全同口径。
	 */
	public static boolean snowfieldRollForFinder( long seedValue, int streak ){
		float chance = 0.5f * (float)Math.pow( 0.8, Math.max( 0, streak - 2 ) );
		Random.pushGenerator( seedValue + SNOWFIELD_SEED_OFFSET );
		boolean result = Random.Float() < chance;
		Random.popGenerator();
		return result;
	}

	/** 旧档兼容：用改动前的原 50% 种子判定算出雪原本局标记（只在读档缺 snowfield_run 键时回填）。 */
	private static boolean legacySnowfieldRoll() {
		Random.pushGenerator( seed + SNOWFIELD_SEED_OFFSET );
		boolean result = Random.Int( 2 ) == 0;
		Random.popGenerator();
		return result;
	}

	/** 雪原主题：下水道章节（1~4层）是否变为雪原风格。
	 *  取值来自本局开新局时掷定的 {@link #snowfieldThisRun}（读档原样恢复，不再重掷），
	 *  保证同一局内所有层/过场文案口径一致。*/
	public static boolean snowfieldSewers() {
		//观察者模式（惊天大变）：1~4 层**恒为原版下水道**，不受本局判定影响（玩家口径 2026-10-18）。
		//与 ruinedCityPrison()（该模式下 6~9 层固定破败城市）对称：雪原内容——冰面/冰块/巨冰房/
		//冰冻食人鱼雕像房/雪原怪（MobSpawner 按 SnowfieldLevel 判定）与过场背景、介绍页文案
		//（InterlevelScene 读本方法）都挂在 SnowfieldLevel 上，改这一处即全部不出现。
		//只在该模式下生效；正常游玩走上面的本局判定。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return false;
		return snowfieldThisRun;
	}

	// ==================== 福星系统·福星剑 ====================

	/** 福星剑在本局生成的概率（种子判定）。 */
	public static final float LUCKY_STAR_SWORD_SPAWN_CHANCE = 0.25f;

	/** 不朽斗篷在本局掉落的概率（种子判定）。 */
	public static final float IMMORTAL_CLOAK_SPAWN_CHANCE = 0.05f;

	/**
	 * 不朽斗篷是否在本局掉落（按种子一次性判定，5%）。
	 * <p>与 luckyStarSwordSpawned 同口径：新局开局即定，同一存档/同一种子结果恒定，读档与上下楼往返一致；
	 * "是否已判定过/是否已掉落"另由 {@link #immortalCloakChecked}/{@link #immortalCloakDropped} 记录并入档。
	 */
	public static boolean immortalCloakSpawned() {
		Random.pushGenerator( seed );
		//错开既有种子判定的随机流（避免与福星剑等判定结果同源相关）
		Random.Int(2);
		Random.Int(2);
		boolean result = Random.Float() < IMMORTAL_CLOAK_SPAWN_CHANCE;
		Random.popGenerator();
		return result;
	}

	/** 吸血鬼伯爵在本局的出现层：第 16~19 层中的一层（种子判定，同种子恒定）。 */
	public static int vampireCountFloor() {
		Random.pushGenerator( seed );
		Random.Int(2);
		Random.Int(2);
		Random.Int(2);
		int floor = 16 + Random.Int( 4 );
		Random.popGenerator();
		return floor;
	}

	/**
	 * 福星剑是否在本局生成（按种子一次性判定，25%）。
	 * <p>同 ruinedCityPrison 口径：新局开局即定，同一存档/同一种子结果恒定，
	 * 读档与上下楼往返均一致；无需新增存档字段，旧档天然兼容。
	 * <p>与该判定互斥：本局生成福星剑时，「福星」天赋不进池（见 LegendTalent.isAvailableToCurrentHero）。
	 */
	public static boolean luckyStarSwordSpawned() {
		Random.pushGenerator( seed );
		//先消耗一次抽取，与 ruinedCityPrison() 的随机流错开（避免两者结果同源相关）
		Random.Int(2);
		boolean result = Random.Float() < LUCKY_STAR_SWORD_SPAWN_CHANCE;
		Random.popGenerator();
		return result;
	}

	/** 本局是否已掉落过福星剑（每局至多 1 把；已掉落则不再改写掉落）。 */
	public static boolean luckyStarSwordDropped() {
		return luckyStarSwordDropped;
	}

	/** 标记本局已掉落福星剑。 */
	public static void markLuckyStarSwordDropped() {
		luckyStarSwordDropped = true;
	}

	//繁花世界/战火世界主题：矮人城市章节（16~19层）是否替换为新主题。
	//规则：玩家（本设备）第一次真正到达第16层时必定进入新地图(100%)；之后所有存档恢复50%种子判定。
	//判定结果写入当前存档（Statistics.flowerWarTheme，三态），保证同一存档16~19层一致
	//（读档、上下楼往返、复活均同）；与破败城市判定相互独立。
	public static boolean flowerWarCity() {
		//宝可梦模式：不生成繁花/战火世界，16~19 层固定原版城市主题；
		//也不消耗「首次到达第16层必定进入新地图」的全局标记。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;

		//本存档已判定过：直接沿用，保证16~19层一致
		if (Statistics.flowerWarTheme != Statistics.FLOWER_WAR_UNDETERMINED) {
			return Statistics.flowerWarTheme == Statistics.FLOWER_WAR_NEW_MAP;
		}

		boolean result;
		if (!SPDSettings.flowerWarFirst()) {
			//玩家首次到达第16层：必定进入新地图，并标记"已首次进入"
			result = true;
			SPDSettings.flowerWarFirst( true );
		} else {
			//后续存档：50%种子判定（同种子恒定）
			Random.pushGenerator( seed );
			result = Random.Int(2) == 0;
			Random.popGenerator();
		}

		Statistics.flowerWarTheme = result
				? Statistics.FLOWER_WAR_NEW_MAP
				: Statistics.FLOWER_WAR_ORIGINAL;
		return result;
	}

	/**
	 * 只读预览本局第 4 阶段是否为繁花/战火世界，供图鉴展示使用。
	 * 不写 Statistics.flowerWarTheme，也不消耗「首次到达第 16 层必定进入新地图」的全局标记，
	 * 避免玩家在到达第 16 层前打开日志就提前改写本局/跨局判定。
	 */
	public static boolean previewFlowerWarCity() {
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;
		if (Statistics.flowerWarTheme != Statistics.FLOWER_WAR_UNDETERMINED) {
			return Statistics.flowerWarTheme == Statistics.FLOWER_WAR_NEW_MAP;
		}
		if (!SPDSettings.flowerWarFirst()) {
			return true;
		}
		Random.pushGenerator( seed );
		boolean result = Random.Int(2) == 0;
		Random.popGenerator();
		return result;
	}
	
	//时间领主（第20层50%替换矮人国王）：种子三态判定（同 flowerWarCity 的确定性口径）。
	//未判定时按种子即时判定并写档；正常游玩在到达第7层时已判定（recordTimeLordRun）。
	public static boolean timeLordBoss() {
		if (Statistics.timeLordTheme == Statistics.TIMELORD_UNDETERMINED) {
			Random.pushGenerator( seed );
			boolean r = Random.Int(2) == 0;
			Random.popGenerator();
			Statistics.timeLordTheme = r ? Statistics.TIMELORD_PRESENT : Statistics.TIMELORD_ABSENT;
		}
		return Statistics.timeLordTheme == Statistics.TIMELORD_PRESENT;
	}

	/**
	 * 到达第7层（首次真正下楼）时调用：按种子判定本局是否刷「时间领主」；
	 * 命中则同时记录"第6层刚下楼时"的武器+护甲快照（供技能3「时间回溯」使用）。
	 * 幂等：已判定过直接返回，因此"再次回到7层/读档"不会重掷或覆盖快照。
	 */
	public static void recordTimeLordRun() {
		if (Statistics.timeLordTheme != Statistics.TIMELORD_UNDETERMINED) return;
		Random.pushGenerator( seed );
		boolean r = Random.Int(2) == 0;
		Random.popGenerator();
		Statistics.timeLordTheme = r ? Statistics.TIMELORD_PRESENT : Statistics.TIMELORD_ABSENT;
		if (!r) return;
		try {
			if (hero != null && hero.belongings != null) {
				Bundle b = new Bundle();
				//机甲/终结者形态的默认武器是变身临时武器，不能进回溯快照（否则时间领主会把它当装备复制/换出）
				if (hero.belongings.weapon != null
						&& !(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DM300Launcher)
						&& !(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TerminatorDrill)) {
					b.put( "weapon", hero.belongings.weapon );
				}
				if (hero.belongings.armor != null) b.put( "armor", hero.belongings.armor );
				Statistics.timeLordEquip = b;
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	public static boolean shopOnLevel() {
		//2026-11-01 试炼之地：商店改到每个阶段的开始层（4/7/10/13/16）。
		//原来的 6/11/16 里第 6 层是 BOSS 层（不生成普通房间），试炼实际只剩 11、16 有商店。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
			return depth == 4 || depth == 7 || depth == 10 || depth == 13 || depth == 16;
		}
		return depth == 6 || depth == 11 || depth == 16;
	}
	
	public static boolean bossLevel() {
		return bossLevel( depth );
	}
	
	public static boolean bossLevel( int depth ) {
		//试炼之地：每 3 层的第 3 层是 BOSS（3/6/9/12/15/18）。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
			return com.shatteredpixel.shatteredpixeldungeon.TrialMode.isBossFloor(depth);
		}
		//第30层为最终之地克苏鲁BOSS层。
		return depth == 5 || depth == 10 || depth == 15 || depth == 20 || depth == 25 || depth == 30;
	}

	//value used for scaling of damage values and other effects.
	//is usually the dungeon depth, but can be set to 26 when ascending
	public static int scalingDepth(){
		//试炼之地：层号是连续的 1~18，伤害缩放按等效主线深度算。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			return com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth();
		}
		if (Dungeon.hero != null && Dungeon.hero.buff(AscensionChallenge.class) != null){
			return 26;
		} else {
			return depth;
		}
	}

	public static boolean interfloorTeleportAllowed(){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.sealedAt(Dungeon.hero)!=null) return false;
		//2026-11-16 无尽模式：旧循环捡到的护符会一直留在背包，不能让新循环全程禁用跨层传送
		if (Dungeon.level.locked
				|| Dungeon.level instanceof MiningLevel || Dungeon.level instanceof VaultLevel
				|| Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel
				|| (!endless && Dungeon.hero != null && Dungeon.hero.belongings.getItem(Amulet.class) != null)){
			return false;
		}
		return true;
	}
	
	public static void switchLevel( final Level level, int pos ) {

		//娱乐挑战「真·混沌地牢」（2026-11-21）：每到新楼层，背包/装备与当前楼层地面物品随机换同类。
		//只在「已有旧楼层」时触发：新局首层与读档进入不会重掷，避免读档刷物品。
		if (Dungeon.level != null && Dungeon.level != level
				&& !(level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel)
				&& Challenges.funEnabled(Challenges.FUN_CHAOS)){
			com.shatteredpixel.shatteredpixeldungeon.challenges.FunChaosHooks.onLevelEntered( level );
		}

		//Position of -2 specifically means trying to place the hero the exit
		if (pos == -2){
			LevelTransition t = level.getTransition(LevelTransition.Type.REGULAR_EXIT);
			if (t != null) pos = t.cell();
		}

		//Place hero at the entrance if they are out of the map (often used for pos = -1)
		// or if they are in invalid terrain terrain (except in the mining level, where that happens normally)
		if (pos < 0 || pos >= level.length() || level.invalidHeroPos(pos)){
			pos = level.getTransition(null).cell();
		}
		
		PathFinder.setMapSize(level.width(), level.height());

		//问答房：楼层访问序号 +1（回到原层时序号不同 → 中途离开，答题进度作废）。
		//读档进入（旧层为 null）不算离开：把新层里正在答题的 NPC 序号对齐到当前值，
		//否则手机切后台被系统杀进程、重进读档会把答题进度当成"中途离开"抹掉。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.QuestionMark
				.onLevelSwitch( Dungeon.level == null, level );

		Dungeon.level = level;
		hero.pos = pos;

		//鼠王财产（2026-10-12）：玩家到过第二阶段（第 6 层）后，再返回本房间所在层 →
		//房内怪物/宝箱/掉落全部清空并解锁开门（内部按警报陷阱定位本房间；幂等）
		com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom.clearIfExpired( level );

		//鼠王财产：回到仍有未完成警报波次的楼层时补挂波次计时器（Ticker 离开本层会自行脱离；
		//幂等：无待推进警报时内部直接跳过。2026-10-12 修复：此前无补挂入口，折返后第 2/3 波永不刷新）
		com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.RatKingPropertyRoom.ensureAlarmTicker( level );

		if (hero.buff(AscensionChallenge.class) != null){
			hero.buff(AscensionChallenge.class).onLevelSwitch();
		}

		Mob.restoreAllies( level, pos );
		if (hallsAltarAvailable()) com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.HallsAltar.place((HallsLevel) level);

		//死亡洞窟·地牢对弈：宠物随层进入后立即冻结，停在原地不追随、不参战
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) {
			((com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) level).freezePets();
		}

		Actor.init();

		//死亡倒计时挑战（玩家口径 2026-11-03）：每个楼层的倒计时独立 ——
		//进入楼层（新建/上楼/下楼/读档）时按该层存档的剩余回合恢复，而不是每次下楼都重置。
		//修复「下楼重置 → 回上一层清怪领奖励 → 再下楼无倒计时」的刷奖励手法。
		if (hero != null && isChallenged( Challenges.DEATH_COUNTDOWN )){
			com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownHooks.onLevelEntered( level );
		} else if (hero != null && level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel) {
			com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff.detachFromHero();
		}


		level.addRespawner();
		
		for(Mob m : level.mobs){
			if (m.pos == hero.pos && !Char.hasProp(m, Char.Property.IMMOVABLE)){
				//displace mob
				for(int i : PathFinder.NEIGHBOURS8){
					if (Actor.findChar(m.pos+i) == null && level.passable[m.pos + i]){
						m.pos += i;
						break;
					}
				}
			}
		}
		
		//观察者模式·双重困难（2026-10-28）：入场统一收口 —— 本层没有镜像就在主 AI 旁边生成，
		//已有镜像（读档 / 回到旧层）就复用并校正位置。主 AI 下楼 → 镜像强制跟随下楼就是靠这里。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.ensureMirror( level, hero );

		Light light = hero.buff( Light.class );
		hero.viewDistance = light == null ? level.viewDistance : Math.max( Light.DISTANCE, level.viewDistance );
		
		hero.curAction = hero.lastAction = null;

		observe();
		//无尽模式：本次循环首次进入 26/31 层才置待弹；同层已处理过（选了继续/终结）不再重复弹。
		//离开目标层时清掉「已处理」标记——下次再到达会重新询问（读档在目标层时不经过这里，仍按存档标记防重复）。
		if (endless && branch == 0 && (depth == 26 || depth == 31)){
			endlessPromptPending = endlessPromptHandled != (endlessLoops * 100 + depth);
		} else {
			endlessPromptPending = false;
			endlessPromptHandled = -2;
		}
		//时间领主：首次真正到达第7层时按种子判定并记录装备快照（幂等）
		if ((branch == 0 && depth == 7) || (TrialMode.active && branch == TrialMode.TRIAL_BRANCH
				&& TrialMode.contentDepth() == 7)) recordTimeLordRun();
		//时间之钟/永恒沙漏：真正上下楼后记录镜像分身（读档/复活不算"上下楼"，不记录）
		if (isRealFloorTransition()) {
			com.shatteredpixel.shatteredpixeldungeon.items.TimeClock.onFloorSwitched( hero );
			if (hero != null) {
				com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.onEnterNewFloor( hero );
			}
		}
		if (hero != null) {
			com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.ensureTrackers( hero );
		}
		try {
			saveAll();
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
			/*This only catches IO errors. Yes, this means things can go wrong, and they can go wrong catastrophically.
			But when they do the user will get a nice 'report this issue' dialogue, and I can fix the bug.*/
		}
	}

	/**
	 * 本次 switchLevel 是否"真正换层"（时间之钟镜像分身的记录口径，玩家 2026-10-12）：
	 * 下楼/上楼/坠落/回返（传送信标等）/楼层重置 = 真；读档(CONTINUE)/复活(RESURRECT) = 假。
	 */
	private static boolean isRealFloorTransition() {
		com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode m =
				com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.mode;
		return m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.DESCEND
				|| m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.ASCEND
				|| m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.FALL
				|| m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.RETURN
				|| m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.RESET
				|| m == com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.Mode.ENDLESS_LOOP;
	}

	public static void dropToChasm( Item item ) {
		int depth = Dungeon.depth + 1;
		ArrayList<Item> dropped = Dungeon.droppedItems.get( depth );
		if (dropped == null) {
			Dungeon.droppedItems.put( depth, dropped = new ArrayList<>() );
		}
		dropped.add( item );
	}

	public static boolean posNeeded() {
		//2 POS each floor set
		int posLeftThisSet = 2 - (LimitedDrops.STRENGTH_POTIONS.count - (depth / 5) * 2);
		if (posLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);

		//pos drops every two floors, (numbers 1-2, and 3-4) with a 50% chance for the earlier one each time.
		int targetPOSLeft = 2 - floorThisSet/2;
		if (floorThisSet % 2 == 1 && Random.Int(2) == 0) targetPOSLeft --;

		if (targetPOSLeft < posLeftThisSet) return true;
		else return false;

	}
	
	public static boolean souNeeded() {
		int souLeftThisSet;
		//3 SOU each floor set
		souLeftThisSet = 3 - (LimitedDrops.UPGRADE_SCROLLS.count - (depth / 5) * 3);
		if (souLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);
		//chance is floors left / scrolls left
		return Random.Int(5 - floorThisSet) < souLeftThisSet;
	}
	
	public static boolean asNeeded() {
		//1 AS each floor set
		int asLeftThisSet = 1 - (LimitedDrops.ARCANE_STYLI.count - (depth / 5));
		if (asLeftThisSet <= 0) return false;

		int floorThisSet = (depth % 5);
		//chance is floors left / scrolls left
		return Random.Int(5 - floorThisSet) < asLeftThisSet;
	}

	public static boolean enchStoneNeeded(){
		//1 enchantment stone, spawns on chapter 2 or 3
		if (!LimitedDrops.ENCH_STONE.dropped()){
			int region = 1+depth/5;
			if (region > 1){
				int floorsVisited = depth - 5;
				if (floorsVisited > 4) floorsVisited--; //skip floor 10
				return Random.Int(9-floorsVisited) == 0; //1/8 chance each floor
			}
		}
		return false;
	}

	public static boolean intStoneNeeded(){
		//one stone on floors 1-3
		return depth < 5 && !LimitedDrops.INT_STONE.dropped() && Random.Int(4-depth) == 0;
	}

	public static boolean trinketCataNeeded(){
		//one trinket catalyst on floors 1-3
		return depth < 5 && !LimitedDrops.TRINKET_CATA.dropped() && Random.Int(4-depth) == 0;
	}

	public static boolean labRoomNeeded(){
		//战火地带（18~19层）不刷新炼金房（LaboratoryRoom）
		if (depth >= 18 && Statistics.flowerWarTheme == Statistics.FLOWER_WAR_NEW_MAP) return false;
		//one laboratory each floor set, in floor 3 or 4, 1/2 chance each floor
		int region = 1+depth/5;
		if (region > LimitedDrops.LAB_ROOM.count){
			int floorThisRegion = depth%5;
			if (floorThisRegion >= 4 || (floorThisRegion == 3 && Random.Int(2) == 0)){
				return true;
			}
		}
		return false;
	}

	private static final String INIT_VER	= "init_ver";
	public  static final String VERSION		= "version";
	private static final String SEED		= "seed";
	private static final String CUSTOM_SEED	= "custom_seed";
	private static final String DAILY	    = "daily";
	private static final String DAILY_REPLAY= "daily_replay";
	private static final String LAST_PLAYED = "last_played";
	private static final String CHALLENGES	= "challenges";
	private static final String TRIAL_CHALLENGES = "trial_challenges";

	// Older trials cannot inherit a main-menu mask, even if an old snapshot contains one.
	private static int readChallenges( Bundle bundle ) {
		if (bundle.getInt( BRANCH ) == TrialMode.TRIAL_BRANCH) {
			return bundle.contains( TRIAL_CHALLENGES )
					? TrialChallenges.filter( bundle.getInt( TRIAL_CHALLENGES ) ) : 0;
		}
		return bundle.getInt( CHALLENGES );
	}
	private static final String CONSOLE_CHEATED = "console_cheated";
	/** 本局是否捡过初始房间的隐藏金币（纯新增键，旧档缺键 = false） */
	private static final String HIDDEN_GOLD_PICKED = "hidden_gold_picked";
	/** 本局是否已在首个锻造台房刷出宝石摘除器（纯新增键，旧档缺键 = false） */
	private static final String SPAWNED_FIRST_FORGE_REMOVER = "spawned_first_forge_remover";
	//菜鸟模式（2026-11-11）：纯新增键，旧档缺键按 false / 0 兼容
	private static final String ROOKIE				= "rookie";
	//娱乐挑战（2026-11-21）：纯新增键，旧档缺键 = 0（无娱乐挑战）
	private static final String FUN_CHALLENGES		= "fun_challenges";
	/** 新手教程 UI 是否已结束（纯新增键 2026-11-12，旧档缺键 = false） */
	private static final String INTRO_DONE			= "intro_done";
	private static final String CAMP_GOLD_GAINED	= "camp_gold_gained";
	private static final String HOME_DROP_WOOD      = "home_drop_wood";
	private static final String HOME_DROP_STONE     = "home_drop_stone";
	private static final String HOME_DROP_FOOD      = "home_drop_food";
	private static final String HOME_DROP_IRON      = "home_drop_iron";
	//无尽模式（2026-10-25）：纯新增键，旧档缺键按 false/0/false/1/1 兼容
	private static final String ENDLESS				= "endless";
	private static final String ENDLESS_LOOPS		= "endless_loops";
	private static final String ENDLESS_PROMPT		= "endless_prompt";
	private static final String ENDLESS_PROMPT_HANDLED	= "endless_prompt_handled";
	private static final String ENDLESS_MOVE_PENALTY	= "endless_move_penalty";
	private static final String ENDLESS_ATK_PENALTY	= "endless_atk_penalty";
	private static final String DEATH_CAVE_RUN		= "death_cave_run";
	private static final String HU_YIN_RUN = "hu_yin_run";
	private static final String HALLS_BOSS_RUN = "halls_boss_run";
	private static final String DEATH_GULULU_EVENT_TYPE	= "death_gululu_event_type";
	private static final String DEATH_GULULU_QUEST_ACCEPTED	= "death_gululu_quest_accepted";
	private static final String DEATH_GULULU_REWARD_CLAIMED	= "death_gululu_reward_claimed";
	private static final String DEATH_GULULU_PET_GRANTED	= "death_gululu_pet_granted";
	private static final String DEATH_GULULU_EVENT_DONE	= "death_gululu_event_done";
	private static final String MOBS_TO_CHAMPION	= "mobs_to_champion";
	private static final String HERO		= "hero";
	private static final String DEPTH		= "depth";
	private static final String BRANCH		= "branch";
	private static final String GENERATED_LEVELS    = "generated_levels";
	private static final String GOLD		= "gold";
	private static final String ENERGY		= "energy";
	private static final String LEGEND_TALENT_CHOSEN = "legend_talent_chosen";
	// 第一次主选择是否已用掉（旧档无此键：读档时按 legendTalentChosen 兜底，行为与旧版一致）
	private static final String LEGEND_MAIN_SELECTION_DONE = "legend_main_selection_done";
	private static final String LEGEND_TALENTS_ENABLED = "legend_talents_enabled";
	private static final String SUPER_TRINKETS_ENABLED = "super_trinkets_enabled";
	private static final String LEGEND_TALENT_ID    = "legend_talent_id";
	// 所有已选天赋的枚举名集合（String 化供 Bundle 存储）。用稳定的枚举名，避免枚举顺序变化导致错位。
	private static final String LEGEND_TALENTS_NAMES = "legend_talents_names";
	// 传奇天赋·混沌召唤：经"质变"获得的天赋枚举名集合（旧档无此键：缺省为空集，行为不变）
	private static final String LEGEND_MUTATED_TALENTS = "legend_mutated_talents";
	// 传奇天赋·混沌召唤是否已消费（质变后永久退池；旧档无此键：缺省 false，兼容旧行为）
	private static final String LEGEND_CHAOS_CONSUMED = "legend_chaos_consumed";
	// 传奇天赋·混沌召唤：是否有一次待吞噬的"下一次传说天赋选择"（旧档无此键：缺省 false）
	private static final String LEGEND_CHAOS_DEVOUR_PENDING = "legend_chaos_devour_pending";
	// 旧格式（已废弃，仅读档兼容）：所有已选天赋 ordinal 集合
	private static final String LEGEND_TALENTS_LIST = "legend_talents_list";
	private static final String LEGEND_SECOND_OFFERED = "legend_second_offered";
	private static final String LEGEND_THIRD_OFFERED  = "legend_third_offered";
	private static final String LEGEND_GARDEN_OFFERED = "legend_garden_offered";
	private static final String LEGEND_CRYSTAL_OFFERED = "legend_crystal_offered";
	// 传说天赋切屏修复：选择窗切屏快照（旧档无此键：缺省 null，行为不变）
	private static final String LEGEND_PENDING_OFFER = "legend_pending_offer";
	// 传说天赋·每层硬上限记录（已在哪些层发放过非豁免天赋；旧档无此键：缺省空集）
	private static final String LEGEND_GRANTED_FLOORS = "legend_granted_floors";
	private static final String LEGEND_DYING_USED   = "legend_dying_counter_used";
	//濒死反击冷却（2026-12-02）：旧档无此键时按「已使用=冷却5」兼容
	private static final String LEGEND_DYING_COOLDOWN = "legend_dying_counter_cooldown";
	//延迟等待（2026-12-02）：待补弹次数与到期阶段；旧档缺省 0
	private static final String LEGEND_DELAY_PENDING = "legend_delay_pending";
	private static final String LEGEND_DELAY_DUE_STAGE = "legend_delay_due_stage";
	private static final String LAST_FLOOR_GRANTS_DEPTH = "last_floor_grants_depth";
	private static final String DEEPEST_FLOOR_REACHED = "deepest_floor_reached";
	private static final String NECROMANCER_KERN_SUMMONED = "necromancer_kern_summoned";
	private static final String CHARGING_SLIME_CHANCE = "charging_slime_chance";
		private static final String GIANT_HEARTS_DROPPED = "giant_hearts_dropped";
	private static final String GOLDEN_GUNPOWDER_DROPPED = "golden_gunpowder_dropped";
	private static final String ELITE_UPGRADE_SCROLLS_DROPPED = "elite_upgrade_scrolls_dropped";
	private static final String DEFUSE_KIT_DROPPED = "defuse_kit_dropped";
	private static final String DEFUSE_KIT_FLOORS = "defuse_kit_floors";
	private static final String UNDYING_ARMOR_DROPPED = "undying_armor_dropped";
	private static final String TENT_UPGRADE_USES_LEFT = "tent_upgrade_uses_left";
		private static final String MIMIC_DOPPEL_QUOTA  = "mimic_doppel_quota";
		private static final String MIMIC_DOPPEL_PLACED = "mimic_doppel_placed";
	private static final String STONE_FLOOR   = "stone_floor";
	private static final String ENDERMAN_STONES_DROPPED = "enderman_stones_dropped";
	private static final String STONE_PURE    = "stone_pure";
	private static final String STONE_PLACED  = "stone_placed";
	private static final String AFFIX_SIXTH_UNLOCKED = "affix_sixth_unlocked";
	private static final String AFFIX_SEVENTH_UNLOCKED = "affix_seventh_unlocked";
	//2026-10-25 魅力互动（纯新增键；旧档缺键 = false/-1/null）
	private static final String CHARM_HILO_USED = "charm_hilo_used";
	private static final String CHARM_TROLL_AFFIX_USED = "charm_troll_affix_used";
	private static final String CHARM_MYSTERIOUS_BOSS_USED = "charm_mysterious_boss_used";
	private static final String CHARM_BOSS_PREVIEW_DEPTH = "charm_boss_preview_depth";
	private static final String CHARM_BOSS_PREVIEW_AFFIX_IDS = "charm_boss_preview_affix_ids";
	private static final String PURPLE_CHEST_ROLLED = "purple_chest_rolled";
	//水晶宝箱超级卷轴掉落（本局唯一）
	private static final String SUPER_SCROLL_CRYSTAL_DROPPED = "super_scroll_crystal_dropped";
	//福星系统·福星剑是否已掉落（本局唯一）
	private static final String LUCKY_STAR_SWORD_DROPPED = "lucky_star_sword_dropped";
	private static final String IMMORTAL_CLOAK_CHECKED = "immortal_cloak_checked";
	private static final String IMMORTAL_CLOAK_DROPPED = "immortal_cloak_dropped";
	private static final String VAMPIRE_COUNT_SPAWNED = "vampire_count_spawned";
	private static final String VAMPIRE_COUNT_RESOLVED = "vampire_count_resolved";
	private static final String VAMPIRE_COUNT_DEPTH = "vampire_count_depth";
	private static final String VAMPIRE_COUNT_FOLLOWING = "vampire_count_following";
	//达克摩斯之剑：本局是否已生成（全局唯一，随档持久化，防读档重复生成）
	private static final String DAMOCLES_SPAWNED = "damocles_spawned";
	private static final String EMPTINESS_CODEX_DROPPED = "emptiness_codex_dropped";
	//雪原主题：本局是否为雪原（开新局一次性掷定；旧档缺键 = 用原 50% 种子判定回填）
	private static final String SNOWFIELD_RUN = "snowfield_run";
	//本局是否会生成残破的雪人事件房（开新局预演；旧档缺键 = false）
	private static final String SNOWMAN_EVENT_RUN = "snowman_event_run";
	//天赋主动技能键的「玩家自定义位置」（2026-10-14 新增）：见 ui/TalentQuickButton.savePositions/restorePositions
	private static final String TALENT_BTN_POS = "talent_btn_pos";
	//罡气护符主动键的「玩家自定义位置」（2026-11-16 新增）：见 ui/GasShieldQuickButton.savePosition/restorePosition
	private static final String GAS_BTN_POS = "gas_shield_btn_pos";
	//地牢之弈独立模式：本局是否已经结算完（终局标记，模式入口清理终局存档用）
	private static final String CHESS_RUN_FINISHED = "chess_run_finished";
	private static final String DROPPED     = "dropped%d";
	private static final String LEVEL		= "level";
	private static final String LIMDROPS    = "limited_drops";
	private static final String CHAPTERS	= "chapters";
	private static final String QUESTS		= "quests";
	private static final String BADGES		= "badges";
	
	/** 构建一段完整的游戏全局存档数据（不落盘），供正常存档/回撤快照复用。 */
	public static Bundle saveGameBundle() {
		Bundle bundle = new Bundle();

			bundle.put( INIT_VER, initialVersion );
			bundle.put( VERSION, version = Game.versionCode );
			bundle.put( SEED, seed );
			bundle.put( CUSTOM_SEED, customSeedText );
			bundle.put( DAILY, daily );
			bundle.put( DAILY_REPLAY, dailyReplay );
			bundle.put( LAST_PLAYED, lastPlayed = Game.realTime);
			bundle.put( CHALLENGES, challenges );
			NewbieProtection.storeRun(bundle);
			if (runSettled) bundle.put("run_settled", true);
			if (branch == TrialMode.TRIAL_BRANCH) {
				bundle.put( TRIAL_CHALLENGES, TrialChallenges.filter( challenges ) );
			}
			bundle.put( CONSOLE_CHEATED, consoleCheated );
			bundle.put( HIDDEN_GOLD_PICKED, hiddenGoldPicked );
			bundle.put( SPAWNED_FIRST_FORGE_REMOVER, spawnedFirstForgeRemover );
			//菜鸟模式（2026-11-11）：局内快照与本局营地金币收集数随存档持久化
			bundle.put( ROOKIE, rookie );
			//娱乐挑战（2026-11-21）：局内快照随存档持久化（独立位掩码）
			bundle.put( FUN_CHALLENGES, funChallenges );
			//家园系统（2026-11-18）：本局药水/卷轴白名单快照随存档持久化
			if (homeFilter != null) homeFilter.write( bundle );
			if (homePotionSnapshot != null) homePotionSnapshot.write( bundle );
			if (homeScrollSnapshot != null) homeScrollSnapshot.write( bundle );
			//教程 UI 结束标记（2026-11-12）：防止读档/重建场景把教程期隐藏的 UI 再藏回去
			bundle.put( INTRO_DONE, introDone );
			bundle.put( CAMP_GOLD_GAINED, campGoldGained );
			bundle.put( HOME_DROP_WOOD, homeDropWood );
			bundle.put( HOME_DROP_STONE, homeDropStone );
			bundle.put( HOME_DROP_FOOD, homeDropFood );
			bundle.put( HOME_DROP_IRON, homeDropIron );
			bundle.put( ENDLESS, endless );
			bundle.put( ENDLESS_LOOPS, endlessLoops );
			bundle.put( ENDLESS_PROMPT, endlessPromptPending );
			bundle.put( ENDLESS_PROMPT_HANDLED, endlessPromptHandled );
			bundle.put( ENDLESS_MOVE_PENALTY, endlessMovePenalty );
			bundle.put( ENDLESS_ATK_PENALTY, endlessAtkPenalty );
			bundle.put( MOBS_TO_CHAMPION, mobsToChampion );
			bundle.put( HERO, hero );
			bundle.put( DEPTH, depth );
			bundle.put( BRANCH, branch );
			//地牢之弈：进行中的 50 波棋局按原版存档续档；终局（胜利/失败）则打标记，
			//下次从模式入口进入时由 DungeonChessMode.pruneStaleSave 清掉，避免占住唯一位。
			if (DungeonChessMode.active) bundle.put("chess_preview_wave", DungeonChessEventController.wave());
		bundle.put( CHESS_RUN_FINISHED,
					com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.runFinished() );

			bundle.put( GOLD, gold );
			bundle.put( ENERGY, energy );

			bundle.put( LEGEND_TALENT_CHOSEN, legendTalentChosen );
			bundle.put( LEGEND_MAIN_SELECTION_DONE, legendMainSelectionDone );
			bundle.put( LEGEND_TALENTS_ENABLED, legendTalentsEnabled );
		bundle.put( SUPER_TRINKETS_ENABLED, superTrinketsEnabled );
			bundle.put( LEGEND_TALENT_ID, chosenLegendTalent );
			StringBuilder sb = new StringBuilder();
			for (String talentName : chosenLegendTalents){
				if (sb.length() > 0) sb.append(',');
				sb.append(talentName);
			}
			bundle.put( LEGEND_TALENTS_NAMES, sb.toString() );
			StringBuilder msb = new StringBuilder();
			for (String talentName : mutatedLegendTalents){
				if (msb.length() > 0) msb.append(',');
				msb.append(talentName);
			}
			bundle.put( LEGEND_MUTATED_TALENTS, msb.toString() );
			bundle.put( LEGEND_CHAOS_CONSUMED, chaosSummonConsumed );
			bundle.put( LEGEND_CHAOS_DEVOUR_PENDING, chaosDevourPending );
			bundle.put( LEGEND_SECOND_OFFERED, legendSecondOffered );
			bundle.put( LEGEND_THIRD_OFFERED, legendThirdOffered );
			bundle.put( LEGEND_GARDEN_OFFERED, legendGardenOffered );
			bundle.put( LEGEND_CRYSTAL_OFFERED, legendCrystalOffered );
			//传说天赋切屏修复：正在选择中的那一窗快照（null/空串都表示没有）
			bundle.put( LEGEND_PENDING_OFFER, legendPendingOffer == null ? "" : legendPendingOffer );
			StringBuilder gfsb = new StringBuilder();
			for (int f : legendTalentGrantedFloors){
				if (gfsb.length() > 0) gfsb.append(',');
				gfsb.append(f);
			}
			bundle.put( LEGEND_GRANTED_FLOORS, gfsb.toString() );
			bundle.put( LEGEND_DYING_USED, legendDyingCounterUsed );
			bundle.put( LEGEND_DYING_COOLDOWN, legendDyingCounterCooldown );
			bundle.put( LEGEND_DELAY_PENDING, legendDelayPending );
			bundle.put( LEGEND_DELAY_DUE_STAGE, legendDelayDueStage );
			bundle.put( LAST_FLOOR_GRANTS_DEPTH, lastFloorGrantsDepth );
			bundle.put( DEEPEST_FLOOR_REACHED, deepestFloorReached );
			bundle.put( NECROMANCER_KERN_SUMMONED, necromancerKernSummoned );
			bundle.put( CHARGING_SLIME_CHANCE, chargingSlimeChance );
			bundle.put( GIANT_HEARTS_DROPPED, giantHeartsDropped );
			bundle.put( GOLDEN_GUNPOWDER_DROPPED, goldenGunpowderDropped );
			bundle.put( ELITE_UPGRADE_SCROLLS_DROPPED, eliteUpgradeScrollsDropped );
			bundle.put( DEFUSE_KIT_DROPPED, defuseKitDropped );
			bundle.put( DEFUSE_KIT_FLOORS, defuseKitFloorDropped );
			bundle.put( UNDYING_ARMOR_DROPPED, undyingArmorDropped );
			bundle.put( TENT_UPGRADE_USES_LEFT, tentUpgradeUsesLeft );
			bundle.put( MIMIC_DOPPEL_QUOTA, mimicDoppelQuota );
			bundle.put( MIMIC_DOPPEL_PLACED, mimicDoppelPlaced );
			bundle.put( ENDERMAN_STONES_DROPPED, endermanStonesDropped );
			bundle.put( STONE_FLOOR, stoneFloor );
			bundle.put( STONE_PURE, stonePure );
			bundle.put( STONE_PLACED, stonePlaced );
			bundle.put( AFFIX_SIXTH_UNLOCKED, affixSixthUnlocked );
			bundle.put( AFFIX_SEVENTH_UNLOCKED, affixSeventhUnlocked );
			bundle.put( CHARM_HILO_USED, charmHiloUsed );
			bundle.put( CHARM_TROLL_AFFIX_USED, charmTrollAffixUsed );
			bundle.put( CHARM_MYSTERIOUS_BOSS_USED, charmMysteriousBossUsed );
			bundle.put( CHARM_BOSS_PREVIEW_DEPTH, charmBossPreviewDepth );
			if (charmBossPreviewAffixIds != null) bundle.put( CHARM_BOSS_PREVIEW_AFFIX_IDS, charmBossPreviewAffixIds );
			bundle.put( PURPLE_CHEST_ROLLED, purpleChestRolled );
			bundle.put( SUPER_SCROLL_CRYSTAL_DROPPED, superScrollCrystalDropped );
			bundle.put( LUCKY_STAR_SWORD_DROPPED, luckyStarSwordDropped );
			bundle.put( IMMORTAL_CLOAK_CHECKED, immortalCloakChecked );
			bundle.put( IMMORTAL_CLOAK_DROPPED, immortalCloakDropped );
			bundle.put( VAMPIRE_COUNT_SPAWNED, vampireCountSpawned );
			bundle.put( VAMPIRE_COUNT_RESOLVED, vampireCountResolved );
			bundle.put( VAMPIRE_COUNT_DEPTH, vampireCountDepth );
			bundle.put( VAMPIRE_COUNT_FOLLOWING, vampireCountFollowing );
			bundle.put( DAMOCLES_SPAWNED, damoclesSpawned );
			bundle.put( EMPTINESS_CODEX_DROPPED, emptinessCodexDropped );
			bundle.put( SNOWFIELD_RUN, snowfieldThisRun );
			bundle.put( SNOWMAN_EVENT_RUN, snowmanEventThisRun );
			bundle.put( DEATH_CAVE_RUN, deathCaveThisRun );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hell18MobHelper.store( bundle );
			bundle.put( HU_YIN_RUN, huYinThisRun );
			bundle.put( HALLS_BOSS_RUN, hallsBossThisRun );
			bundle.put( "halls_altar_spent", hallsAltarSpent );
			bundle.put( DEATH_GULULU_EVENT_TYPE, deathCaveGululuEventType );
			bundle.put( DEATH_GULULU_QUEST_ACCEPTED, deathCaveGululuQuestAccepted );
			bundle.put( DEATH_GULULU_REWARD_CLAIMED, deathCaveGululuRewardClaimed );
			bundle.put( DEATH_GULULU_PET_GRANTED, deathCaveGululuPetGranted );
			bundle.put( DEATH_GULULU_EVENT_DONE, deathCaveGululuEventDone );

			for (int d : droppedItems.keyArray()) {
				bundle.put(Messages.format(DROPPED, d), droppedItems.get(d));
			}

			quickslot.storePlaceholders( bundle );

			Bundle limDrops = new Bundle();
			LimitedDrops.store( limDrops );
			bundle.put ( LIMDROPS, limDrops );
			
			int count = 0;
			int ids[] = new int[chapters.size()];
			for (Integer id : chapters) {
				ids[count++] = id;
			}
			bundle.put( CHAPTERS, ids );
			
			Bundle quests = new Bundle();
			Ghost		.Quest.storeInBundle( quests );
			Wandmaker	.Quest.storeInBundle( quests );
			Blacksmith	.Quest.storeInBundle( quests );
			Imp			.Quest.storeInBundle( quests );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee.Quest.storeInBundle( quests );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.storeInBundle( quests );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman.Quest.storeInBundle( quests );
			bundle.put( QUESTS, quests );
			
			SpecialRoom.storeRoomsInBundle( bundle );
			SecretRoom.storeRoomsInBundle( bundle );
			
			Statistics.storeInBundle( bundle );
			Notes.storeInBundle( bundle );
			Generator.storeInBundle( bundle );

			int[] bundleArr = new int[generatedLevels.size()];
			for (int i = 0; i < generatedLevels.size(); i++){
				bundleArr[i] = generatedLevels.get(i);
			}
			bundle.put( GENERATED_LEVELS, bundleArr);
			
			Scroll.save( bundle );
			Potion.save( bundle );
			Ring.save( bundle );
			com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.save( bundle );

			Actor.storeNextID( bundle );
			
			Bundle badges = new Bundle();
			Badges.saveLocal( badges );
			bundle.put( BADGES, badges );

			//观察者防守（玩家口径 2026-10-07）：能量/上限跟着存档走，退出重进不再被 reset() 归零。
			//非该模式下 SpectatorMode.storeInBundle 直接 return，正常存档零变化。
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.storeInBundle( bundle );

			//天赋主动技能键的自定义摆放位置：跟着本局存档走（新开一局由 init() 清空）
			bundle.put( TALENT_BTN_POS, com.shatteredpixel.shatteredpixeldungeon.ui.TalentQuickButton.savePositions() );
			//罡气护符主动键的自定义摆放位置：同样跟着本局存档走
			bundle.put( GAS_BTN_POS, com.shatteredpixel.shatteredpixeldungeon.ui.GasShieldQuickButton.savePosition() );

			return bundle;
		}

		public static void saveGame( int save ) {
			try {
				writeGame(save);
			} catch (IOException e) {
				GamesInProgress.setUnknown( save );
				ShatteredPixelDungeon.reportException(e);
			}
		}

	private static void writeGame(int save) throws IOException {
		FileUtils.bundleToFile(GamesInProgress.gameFile(save), saveGameBundle());
	}
	
	public static void saveLevel( int save ) throws IOException {
		Bundle bundle = new Bundle();
		bundle.put( LEVEL, level );
		
		FileUtils.bundleToFile(GamesInProgress.depthFile( save, depth, branch ), bundle);
	}
	
	/** 回撤等内存级恢复置位：跳过本次 saveAll 的写盘（内存整理照常执行）。
	 *  磁盘存档由后续暂停/切关/行动等正常时机的 saveAll 写入，避免恢复路径上多做
	 *  一次全局+关卡的完整序列化与文件写入（回撤卡顿的主因）。 */
	public static boolean skipNextSaveAll = false;

	public static void saveAll() throws IOException {
		saveAll(false);
	}

	/** A visible fusion result must be backed by a persisted roll, even after a rewind. */
	public static void saveRecyclingAttempt() throws IOException {
		saveAll(true);
	}

	private static void saveAll(boolean forceWrite) throws IOException {
		if (hero != null && (hero.isAlive() || WndResurrect.instance != null)) {
			
			Actor.fixTime();
			updateLevelExplored();

			if (skipNextSaveAll){
				skipNextSaveAll = false;
				if (!forceWrite) return;
			}

			//防存档崩坏（2026-10-25）：先写楼层档、后写全局档。
			//原顺序若 level 写入失败，会留下"新全局档 + 旧/缺失楼层档"（深度已前进），
			//读档即崩；反过来失败只是多写一个楼层文件，全局档仍指向旧深度，可安全回退。
			//宝可梦模式：寄居蟹借走的玩家护甲必须在写档/换层前归还，避免装备锁在旧层。
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff.returnAll();
			saveLevel( GamesInProgress.curSlot );
			if (forceWrite) writeGame(GamesInProgress.curSlot);
			else saveGame(GamesInProgress.curSlot);

			GamesInProgress.set( GamesInProgress.curSlot );
			
		}
	}
	
	public static void loadGame( int save ) throws IOException {
		loadGame( save, true );
	}
	
	public static void loadGame( int save, boolean fullLoad ) throws IOException {
		
		Bundle bundle = FileUtils.bundleFromFile( GamesInProgress.gameFile( save ) );

		//回撤：从磁盘读档后快照栈作废（栈内快照可能比磁盘档更新，撤回去会得到错乱状态）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.clear();

		restoreGame( bundle, fullLoad );
	}

	/** 从内存中的完整存档数据恢复游戏状态（与 loadGame 核心一致），供读档/回撤复用。 */
	public static void restoreGame( Bundle bundle, boolean fullLoad ) {

		//读档前清空矿洞蜘蛛桥格静态镜像（2026-12-01）：旧局/非变怪局不残留可通行悬崖；
		//若本档有桥，MobFormTracker.restoreFromBundle 会重建。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.resetStaticBridge();

		initialVersion = bundle.getInt( INIT_VER );
		version = bundle.getInt( VERSION );

		seed = bundle.contains( SEED ) ? bundle.getLong( SEED ) : DungeonSeed.randomSeed();
		customSeedText = bundle.getString( CUSTOM_SEED );
		daily = bundle.getBoolean( DAILY );
		dailyReplay = bundle.getBoolean( DAILY_REPLAY );

		Actor.clear();
		Actor.restoreNextID( bundle );

		quickslot.reset();
		QuickSlotButton.reset();
		Toolbar.swappedQuickslots = false;

		Dungeon.challenges = readChallenges( bundle );
		//无尽模式：旧档缺键 = 未开启 / 0 循环 / 无待弹窗 / 无削减
		Dungeon.endless = bundle.contains( ENDLESS ) && bundle.getBoolean( ENDLESS );
		Dungeon.endlessLoops = bundle.contains( ENDLESS_LOOPS ) ? bundle.getInt( ENDLESS_LOOPS ) : 0;
		Dungeon.endlessPromptPending = bundle.contains( ENDLESS_PROMPT ) && bundle.getBoolean( ENDLESS_PROMPT );
		Dungeon.endlessPromptHandled = bundle.contains( ENDLESS_PROMPT_HANDLED ) ? bundle.getInt( ENDLESS_PROMPT_HANDLED ) : -2;
		Dungeon.endlessMovePenalty = bundle.contains( ENDLESS_MOVE_PENALTY ) ? bundle.getFloat( ENDLESS_MOVE_PENALTY ) : 1f;
		Dungeon.endlessAtkPenalty = bundle.contains( ENDLESS_ATK_PENALTY ) ? bundle.getFloat( ENDLESS_ATK_PENALTY ) : 1f;
		//旧档无此键 = false（控制台作弊标记是纯新增键）
		Dungeon.consoleCheated = bundle.contains( CONSOLE_CHEATED ) && bundle.getBoolean( CONSOLE_CHEATED );
		//初始房间隐藏金币（纯新增键，旧档缺键 = 没捡过）
		Dungeon.hiddenGoldPicked = bundle.contains( HIDDEN_GOLD_PICKED ) && bundle.getBoolean( HIDDEN_GOLD_PICKED );
		Dungeon.spawnedFirstForgeRemover = bundle.contains( SPAWNED_FIRST_FORGE_REMOVER ) && bundle.getBoolean( SPAWNED_FIRST_FORGE_REMOVER );
		//菜鸟模式（2026-11-11）：局内快照与本局营地金币收集数（纯新增键，旧档缺键 = false / 0）
		Dungeon.rookie = bundle.contains( ROOKIE ) && bundle.getBoolean( ROOKIE );
		//娱乐挑战（2026-11-21）：旧档缺键 = 0；读档后由快照重算 funMode
		Dungeon.funChallenges = bundle.contains( FUN_CHALLENGES ) ? (bundle.getInt( FUN_CHALLENGES ) & com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_ALL) : 0;
		Dungeon.funMode = Dungeon.funChallenges != 0;
		//家园系统（2026-11-18）：本局白名单快照；旧档缺键 = 全部启用
		Dungeon.homeFilter = HomeFilter.Snapshot.read( bundle );
		//家园药水格子快照（v5，纯新增键；旧档缺键 = 全空 = 不替换）
		Dungeon.homePotionSnapshot = HomePotionConfig.Snapshot.read( bundle );
		//家园卷轴格子快照（v6，纯新增键；旧档缺键 = 全空 = 不替换）
		Dungeon.homeScrollSnapshot = HomeScrollConfig.Snapshot.read( bundle );
		//教程 UI 结束标记（纯新增键 2026-11-12，旧档缺键 = false）
		Dungeon.introDone = bundle.contains( INTRO_DONE ) && bundle.getBoolean( INTRO_DONE );
		Dungeon.campGoldGained = bundle.contains( CAMP_GOLD_GAINED ) ? bundle.getInt( CAMP_GOLD_GAINED ) : 0;
		Dungeon.homeDropWood = bundle.contains( HOME_DROP_WOOD ) ? bundle.getInt( HOME_DROP_WOOD ) : 0;
		Dungeon.homeDropStone = bundle.contains( HOME_DROP_STONE ) ? bundle.getInt( HOME_DROP_STONE ) : 0;
		Dungeon.homeDropFood = bundle.contains( HOME_DROP_FOOD ) ? bundle.getInt( HOME_DROP_FOOD ) : 0;
		Dungeon.homeDropIron = bundle.contains( HOME_DROP_IRON ) ? bundle.getInt( HOME_DROP_IRON ) : 0;
		//污染清理（玩家设定 2026-10-10）：旧实现的标记来源只有「花园全局标记快照」这一条
		//（游戏内控制台在 1111 及之前的版本从不写标记），所以凡 version < 1112 的存档带 true 均为污染，
		//统一清除——否则这些「正常模式」的局读档后仍无成就、通关也拿不到 VICTORY（选种子仍被拦）。
		//1112 起的存档保留标记原样（游戏内开控制台的标记是合法作弊局）。
		if (Dungeon.consoleCheated && version < 1112) {
			Dungeon.consoleCheated = false;
		}
		Dungeon.mobsToChampion = bundle.getFloat( MOBS_TO_CHAMPION );
		
		Dungeon.level = null;
		Dungeon.depth = -1;
		
		Scroll.restore( bundle );
		Potion.restore( bundle );
		Ring.restore( bundle );
		com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.restore( bundle );

		quickslot.restorePlaceholders( bundle );
		
		if (fullLoad) {
			
			LimitedDrops.restore( bundle.getBundle(LIMDROPS) );

			chapters = new HashSet<>();
			int ids[] = bundle.getIntArray( CHAPTERS );
			if (ids != null) {
				for (int id : ids) {
					chapters.add( id );
				}
			}
			
			Bundle quests = bundle.getBundle( QUESTS );
			if (!quests.isNull()) {
				Ghost.Quest.restoreFromBundle( quests );
				Wandmaker.Quest.restoreFromBundle( quests );
				Blacksmith.Quest.restoreFromBundle( quests );
				Imp.Quest.restoreFromBundle( quests );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee.Quest.restoreFromBundle( quests );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.restoreFromBundle( quests );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman.Quest.restoreFromBundle( quests );
			} else {
				Ghost.Quest.reset();
				Wandmaker.Quest.reset();
				Blacksmith.Quest.reset();
				Imp.Quest.reset();
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee.Quest.reset();
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.Quest.reset();
			}
			
			SpecialRoom.restoreRoomsFromBundle(bundle);
			SecretRoom.restoreRoomsFromBundle(bundle);

			generatedLevels.clear();
			for (int i : bundle.getIntArray(GENERATED_LEVELS)){
				generatedLevels.add(i);
			}

			droppedItems = new SparseArray<>();
			for (int i=1; i <= 26; i++) {

				//dropped items
				ArrayList<Item> items = new ArrayList<>();
				if (bundle.contains(Messages.format( DROPPED, i )))
					for (Bundlable b : bundle.getCollection( Messages.format( DROPPED, i ) ) ) {
						items.add( (Item)b );
					}
				if (!items.isEmpty()) {
					droppedItems.put( i, items );
				}

			}
		}
		
		Bundle badges = bundle.getBundle(BADGES);
		if (!badges.isNull()) {
			Badges.loadLocal( badges );
		} else {
			Badges.reset();
		}
		
		Notes.restoreFromBundle( bundle );
		
		hero = null;
		hero = (Hero)bundle.get( HERO );
		
		depth = bundle.getInt( DEPTH );
		branch = bundle.getInt( BRANCH );
		runSettled = bundle.getBoolean("run_settled");
		NewbieProtection.restoreRun(bundle);

		gold = bundle.getInt( GOLD );
		energy = bundle.getInt( ENERGY );

		legendTalentChosen = bundle.getBoolean( LEGEND_TALENT_CHOSEN );
		//旧档无此键：按 legendTalentChosen 兜底——旧档里它为 true 就视为主选择已用（选过或放弃过），不再补弹第 2 层
		legendMainSelectionDone = bundle.contains( LEGEND_MAIN_SELECTION_DONE ) ? bundle.getBoolean( LEGEND_MAIN_SELECTION_DONE ) : legendTalentChosen;
		//旧档无此键：缺省视为启用，已创建存档不受影响
		legendTalentsEnabled = bundle.contains( LEGEND_TALENTS_ENABLED ) ? bundle.getBoolean( LEGEND_TALENTS_ENABLED ) : true;
		superTrinketsEnabled = bundle.contains( SUPER_TRINKETS_ENABLED ) && bundle.getBoolean( SUPER_TRINKETS_ENABLED );
		chosenLegendTalent = bundle.contains( LEGEND_TALENT_ID ) ? bundle.getInt( LEGEND_TALENT_ID ) : -1;
		chosenLegendTalents.clear();
		if (bundle.contains( LEGEND_TALENTS_NAMES )){
			//新格式：枚举名，稳定不受枚举顺序影响
			String names = bundle.getString( LEGEND_TALENTS_NAMES );
			if (!names.isEmpty()){
				for (String s : names.split(",")){
					String n = s.trim();
					if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.byName( n ) != null){
						chosenLegendTalents.add( n );
					}
				}
			}
		} else if (bundle.contains( LEGEND_TALENTS_LIST )){
			//旧格式兼容：ordinal，按当前枚举顺序尽力还原（若枚举顺序已变化可能错位，属旧存档限制）
			String list = bundle.getString( LEGEND_TALENTS_LIST );
			if (!list.isEmpty()){
				for (String s : list.split(",")){
					try {
						int ord = Integer.parseInt(s.trim());
						if (ord >= 0 && ord < com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values().length){
							chosenLegendTalents.add( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values()[ord].name() );
						}
					} catch (NumberFormatException ignored) {}
				}
			}
		} else if (chosenLegendTalent != -1
				&& chosenLegendTalent < com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values().length){
			//兼容最旧存档：只有单个天赋 ordinal
			chosenLegendTalents.add( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.values()[chosenLegendTalent].name() );
		}
		//传奇天赋·混沌召唤：质变天赋名集合（旧档无此键：缺省为空集）
		mutatedLegendTalents.clear();
		if (bundle.contains( LEGEND_MUTATED_TALENTS )){
			String mutated = bundle.getString( LEGEND_MUTATED_TALENTS );
			if (!mutated.isEmpty()){
				for (String s : mutated.split(",")){
					String n = s.trim();
					if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.byName( n ) != null){
						mutatedLegendTalents.add( n );
					}
				}
			}
		}
		//旧档无此键：缺省 false（宽松兼容——旧档里"已质变过"的混沌召唤仍可能再刷到一次，质变后即正确消费）
		chaosSummonConsumed = bundle.contains( LEGEND_CHAOS_CONSUMED ) && bundle.getBoolean( LEGEND_CHAOS_CONSUMED );
		//旧档无此键：缺省 false（不会有跨档残留的吞噬）
		chaosDevourPending = bundle.contains( LEGEND_CHAOS_DEVOUR_PENDING ) && bundle.getBoolean( LEGEND_CHAOS_DEVOUR_PENDING );
		legendSecondOffered = bundle.getBoolean( LEGEND_SECOND_OFFERED );
		legendThirdOffered = bundle.getBoolean( LEGEND_THIRD_OFFERED );
		legendGardenOffered = bundle.getBoolean( LEGEND_GARDEN_OFFERED );
		legendCrystalOffered = bundle.contains( LEGEND_CRYSTAL_OFFERED ) && bundle.getBoolean( LEGEND_CRYSTAL_OFFERED );
		//传说天赋切屏修复：旧档无此键 / 空串 → 无快照（行为不变）
		legendPendingOffer = bundle.contains( LEGEND_PENDING_OFFER ) ? bundle.getString( LEGEND_PENDING_OFFER ) : null;
		if (legendPendingOffer != null && legendPendingOffer.isEmpty()){
			legendPendingOffer = null;
		}
		//传说天赋·每层硬上限记录（旧档无此键：缺省空集，兼容旧行为）
		legendTalentGrantedFloors.clear();
		if (bundle.contains( LEGEND_GRANTED_FLOORS )){
			String gf = bundle.getString( LEGEND_GRANTED_FLOORS );
			if (!gf.isEmpty()){
				for (String s : gf.split(",")){
					try { legendTalentGrantedFloors.add( Integer.parseInt( s.trim() ) ); }
					catch (NumberFormatException ignored) {}
				}
			}
		}
		//挂起标记是"本进程内的一次性待弹"语义（不入档）：读档必须复位，避免跨档残留
		//让花园额外选择在错误楼层误弹（2026-10-13 审计）
		legendGardenPending = false;
		legendCrystalPending = false;
		legendBonusPending = 0;
		legendPrimaryPending = 0;
		legendDyingCounterUsed = bundle.getBoolean( LEGEND_DYING_USED );
		//旧档无冷却键：已使用过视为「已进入 5 个新楼层冷却」，未使用过即可用
		legendDyingCounterCooldown = bundle.contains( LEGEND_DYING_COOLDOWN )
				? bundle.getInt( LEGEND_DYING_COOLDOWN )
				: (legendDyingCounterUsed ? 5 : 0);
		legendDelayPending = bundle.contains( LEGEND_DELAY_PENDING ) ? bundle.getInt( LEGEND_DELAY_PENDING ) : 0;
		legendDelayDueStage = bundle.contains( LEGEND_DELAY_DUE_STAGE )
				? bundle.getInt( LEGEND_DELAY_DUE_STAGE )
				: (legendDelayPending > 0 ? 2 : 0);
		lastFloorGrantsDepth = bundle.contains( LAST_FLOOR_GRANTS_DEPTH ) ? bundle.getInt( LAST_FLOOR_GRANTS_DEPTH ) : 0;
		//旧档无此键：默认当前深度（本局已到达过的最深楼层至少是当前层）
		deepestFloorReached = bundle.contains( DEEPEST_FLOOR_REACHED ) ? bundle.getInt( DEEPEST_FLOOR_REACHED ) : depth;
		necromancerKernSummoned = bundle.getBoolean( NECROMANCER_KERN_SUMMONED );
		chargingSlimeChance = bundle.contains( CHARGING_SLIME_CHANCE ) ? bundle.getFloat( CHARGING_SLIME_CHANCE ) : 0.20f;
		giantHeartsDropped = bundle.contains( GIANT_HEARTS_DROPPED ) ? bundle.getInt( GIANT_HEARTS_DROPPED ) : 0;
		//黄金火药：旧档无此键默认 0（本局后续仍可正常产出）
		goldenGunpowderDropped = bundle.contains( GOLDEN_GUNPOWDER_DROPPED ) ? bundle.getInt( GOLDEN_GUNPOWDER_DROPPED ) : 0;
		eliteUpgradeScrollsDropped = bundle.contains( ELITE_UPGRADE_SCROLLS_DROPPED ) ? bundle.getInt( ELITE_UPGRADE_SCROLLS_DROPPED ) : 0;
		//拆弹包：旧档无键默认 0 / 全未出过
		defuseKitDropped = bundle.contains( DEFUSE_KIT_DROPPED ) ? bundle.getInt( DEFUSE_KIT_DROPPED ) : 0;
		defuseKitFloorDropped = bundle.contains( DEFUSE_KIT_FLOORS ) ? bundle.getBooleanArray( DEFUSE_KIT_FLOORS ) : new boolean[64];
		if (defuseKitFloorDropped == null || defuseKitFloorDropped.length < 64){
			boolean[] fitted = new boolean[64];
			if (defuseKitFloorDropped != null){
				System.arraycopy(defuseKitFloorDropped, 0, fitted, 0, defuseKitFloorDropped.length);
			}
			defuseKitFloorDropped = fitted;
		}
		//不死之甲：旧档无此键默认 0（旧档后续仍可正常产出，全局上限 2）
		undyingArmorDropped = bundle.contains( UNDYING_ARMOR_DROPPED ) ? bundle.getInt( UNDYING_ARMOR_DROPPED ) : 0;
		//末影人闪现符石掉落计数：旧档无此键默认 0（旧档后续仍可正常产出）
		endermanStonesDropped = bundle.contains( ENDERMAN_STONES_DROPPED ) ? bundle.getInt( ENDERMAN_STONES_DROPPED ) : 0;
		//微型帐篷：旧档无此键默认满次数（旧档玩家同样享有 3 次武器升级）
		tentUpgradeUsesLeft = bundle.contains( TENT_UPGRADE_USES_LEFT ) ? bundle.getInt( TENT_UPGRADE_USES_LEFT ) : TENT_UPGRADE_USES_PER_RUN;
		//旧档无这两键：默认 0（不刷拟态怪），向后兼容
		mimicDoppelQuota = bundle.contains( MIMIC_DOPPEL_QUOTA ) ? bundle.getInt( MIMIC_DOPPEL_QUOTA ) : 0;
		mimicDoppelPlaced = bundle.contains( MIMIC_DOPPEL_PLACED ) ? bundle.getInt( MIMIC_DOPPEL_PLACED ) : 0;
		//旧档无这三键：stoneFloor=0 表示"未决定"，会在下一次楼层生成时补决定（已过 16 层则本局不再出现）
		stoneFloor = bundle.contains( STONE_FLOOR ) ? bundle.getInt( STONE_FLOOR ) : 0;
		stonePure = bundle.contains( STONE_PURE ) && bundle.getBoolean( STONE_PURE );
		stonePlaced = bundle.contains( STONE_PLACED ) && bundle.getBoolean( STONE_PLACED );
		//旧档无此键：默认未解锁
		affixSixthUnlocked = bundle.contains( AFFIX_SIXTH_UNLOCKED ) && bundle.getBoolean( AFFIX_SIXTH_UNLOCKED );
		affixSeventhUnlocked = bundle.contains( AFFIX_SEVENTH_UNLOCKED ) && bundle.getBoolean( AFFIX_SEVENTH_UNLOCKED );
		//2026-10-25 魅力互动：旧档缺键 = 未使用/未预掷
		charmHiloUsed = bundle.contains( CHARM_HILO_USED ) && bundle.getBoolean( CHARM_HILO_USED );
		charmTrollAffixUsed = bundle.contains( CHARM_TROLL_AFFIX_USED ) && bundle.getBoolean( CHARM_TROLL_AFFIX_USED );
		charmMysteriousBossUsed = bundle.contains( CHARM_MYSTERIOUS_BOSS_USED ) && bundle.getBoolean( CHARM_MYSTERIOUS_BOSS_USED );
		charmBossPreviewDepth = bundle.contains( CHARM_BOSS_PREVIEW_DEPTH ) ? bundle.getInt( CHARM_BOSS_PREVIEW_DEPTH ) : -1;
		charmBossPreviewAffixIds = bundle.contains( CHARM_BOSS_PREVIEW_AFFIX_IDS ) ? bundle.getIntArray( CHARM_BOSS_PREVIEW_AFFIX_IDS ) : null;
		//旧档无此键：默认未判定（本局首次判定层按 12% 处理）
		purpleChestRolled = bundle.contains( PURPLE_CHEST_ROLLED ) && bundle.getBoolean( PURPLE_CHEST_ROLLED );
		//旧档无此键：默认未掉落过（false）；仅有玩家真正吃到过水晶宝箱超级卷轴才会为 true
		superScrollCrystalDropped = bundle.contains( SUPER_SCROLL_CRYSTAL_DROPPED ) && bundle.getBoolean( SUPER_SCROLL_CRYSTAL_DROPPED );
		//旧档无此键：默认未掉落过（false）
		luckyStarSwordDropped = bundle.contains( LUCKY_STAR_SWORD_DROPPED ) && bundle.getBoolean( LUCKY_STAR_SWORD_DROPPED );
		//旧档无这些键：默认未判定/未掉落/伯爵未出现/未跟随
		immortalCloakChecked = bundle.contains( IMMORTAL_CLOAK_CHECKED ) && bundle.getBoolean( IMMORTAL_CLOAK_CHECKED );
		immortalCloakDropped = bundle.contains( IMMORTAL_CLOAK_DROPPED ) && bundle.getBoolean( IMMORTAL_CLOAK_DROPPED );
		vampireCountSpawned = bundle.contains( VAMPIRE_COUNT_SPAWNED ) && bundle.getBoolean( VAMPIRE_COUNT_SPAWNED );
		vampireCountResolved = bundle.contains( VAMPIRE_COUNT_RESOLVED ) && bundle.getBoolean( VAMPIRE_COUNT_RESOLVED );
		vampireCountDepth = bundle.contains( VAMPIRE_COUNT_DEPTH ) ? bundle.getInt( VAMPIRE_COUNT_DEPTH ) : -1;
		vampireCountFollowing = bundle.contains( VAMPIRE_COUNT_FOLLOWING ) && bundle.getBoolean( VAMPIRE_COUNT_FOLLOWING );
		//旧档无此键 → 默认未生成（旧档本来没有该事件）
		damoclesSpawned = bundle.contains( DAMOCLES_SPAWNED ) && bundle.getBoolean( DAMOCLES_SPAWNED );
		emptinessCodexDropped = bundle.contains( EMPTINESS_CODEX_DROPPED ) && bundle.getBoolean( EMPTINESS_CODEX_DROPPED );
		//雪原主题：读档只恢复、不重掷。旧档无此键 → 用改动前的原 50% 种子判定回填，保证行为不突变
		//（seed 在上方已恢复，legacySnowfieldRoll 依赖它；此处也不触碰跨局连局计数）。
		snowfieldThisRun = bundle.contains( SNOWFIELD_RUN ) ? bundle.getBoolean( SNOWFIELD_RUN ) : legacySnowfieldRoll();
		snowmanEventThisRun = bundle.contains( SNOWMAN_EVENT_RUN ) && bundle.getBoolean( SNOWMAN_EVENT_RUN );
		deathCaveThisRun = bundle.contains( DEATH_CAVE_RUN ) && bundle.getBoolean( DEATH_CAVE_RUN );
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hell18MobHelper.restore( bundle );
		huYinThisRun = bundle.getBoolean( HU_YIN_RUN );
		hallsAltarSpent = bundle.getBoolean("halls_altar_spent");
		hallsBossThisRun = bundle.contains( HALLS_BOSS_RUN )
				? bundle.getInt( HALLS_BOSS_RUN )
				: (huYinThisRun ? HALLS_BOSS_HUYIN : HALLS_BOSS_YOG);
		deathCaveGululuEventType = bundle.contains( DEATH_GULULU_EVENT_TYPE ) ? bundle.getInt( DEATH_GULULU_EVENT_TYPE ) : 0;
		deathCaveGululuQuestAccepted = bundle.contains( DEATH_GULULU_QUEST_ACCEPTED ) && bundle.getBoolean( DEATH_GULULU_QUEST_ACCEPTED );
		deathCaveGululuRewardClaimed = bundle.contains( DEATH_GULULU_REWARD_CLAIMED ) && bundle.getBoolean( DEATH_GULULU_REWARD_CLAIMED );
		deathCaveGululuPetGranted = bundle.contains( DEATH_GULULU_PET_GRANTED ) && bundle.getBoolean( DEATH_GULULU_PET_GRANTED );
		deathCaveGululuEventDone = bundle.contains( DEATH_GULULU_EVENT_DONE ) && bundle.getBoolean( DEATH_GULULU_EVENT_DONE );

		Statistics.restoreFromBundle( bundle );
		Generator.restoreFromBundle( bundle );

		//观察者防守（玩家口径 2026-10-07）：把能量/上限读回来。老档/非该模式内部直接 return。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.restoreFromBundle( bundle );

		//天赋主动技能键的自定义摆放位置：老档没有这段 → 内部保持默认（与改动前行为一致）
		com.shatteredpixel.shatteredpixeldungeon.ui.TalentQuickButton.restorePositions(
				bundle.getBundle( TALENT_BTN_POS ) );

		//罡气护符主动键的自定义摆放位置：老档没有这段 → 保持默认
		com.shatteredpixel.shatteredpixeldungeon.ui.GasShieldQuickButton.restorePosition(
				bundle.getBundle( GAS_BTN_POS ) );

	}
	
	private static Level restoreLevel(Bundle save) {
		// A legacy F18 was saved as a full DeathCavesLevel. Read its original
		// layout directly into the correct city class, without rolling a new map.
		if (branch == 0 && depth == 18 && save.contains(LEVEL)) {
			Bundle data = save.getBundle(LEVEL);
			if (data.contains("__className") && data.getClass("__className") == DeathCavesLevel.class) {
				Level city = selectLevel();
				city.restoreFromBundle(data);
				city.customTiles.removeIf(t -> t instanceof DeathCavesLevel.DeathCaveOverlay);
				city.customWalls.removeIf(t -> t instanceof DeathCavesLevel.DeathCaveWallOverlay);
				city.mobs.removeIf(m -> m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMinecart);
				if (hero != null) Buff.detach(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveRideLock.class);
				return city;
			}
		}
		return (Level) save.get(LEVEL);
	}

	public static Level loadLevel( int save ) throws IOException {
		
		Dungeon.level = null;
		Actor.clear();

		Bundle bundle = FileUtils.bundleFromFile( GamesInProgress.depthFile( save, depth, branch ));

		Level level = restoreLevel(bundle);

		if (level == null){
			throw new IOException();
		} else {
			return level;
		}
	}
	
	public static void deleteGame( int save, boolean deleteLevels ) {

		//2026-11-30 统计口径（玩家要求）：开了就删的局不算开局。
		//删掉的正是"还没真正开局"的那一局时，丢弃暂存的开局事件；真正开局过的局
		//（下过第 2 层/选过天赋/已死亡/已通关）早已入队，这里不会误删。
		if (save == com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry.pendingClassSlot()) {
			com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry.discardClass();
		}

		if (deleteLevels) {
			String folder = GamesInProgress.gameFolder(save);
			for (String file : FileUtils.filesInDir(folder)){
				if (file.contains("depth")){
					FileUtils.deleteFile(folder + "/" + file);
				}
			}
		}

		FileUtils.overwriteFile(GamesInProgress.gameFile(save), 1);
		
		GamesInProgress.delete( save );

		//观察者模式：删掉第 99 槽存档 = 旧局作废，必须同步清掉能量进度（内存字段 + 本地镜像）。
		//否则「主菜单进模式时读回的 capBonus」会一直留着，新局凭空继承旧局的天花板
		//（玩家 2026-10-10 报：删掉 36 上限的旧档、开新档却自带 36 上限）。见 SpectatorMode.clearProgress。
		if (save == com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.SAVE_SLOT) {
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.clearProgress();
		}

		//对局日志随存档删除（玩家口径 2026-11-02）：观察者/试炼的模式存档删掉时，
		//一并清掉「观察者日志_*」。自动跑局调试例外 —— 否则每局结束都会抹掉刚生成的日志，
		//10 局汇总分析就全没了。
		boolean modeSave = save == com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.SAVE_SLOT
				|| save == com.shatteredpixel.shatteredpixeldungeon.TrialMode.SAVE_SLOT;
		if (modeSave && !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.autoRunActive()) {
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.clearSessionLogs();
		}
	}
	
	public static void preview( GamesInProgress.Info info, Bundle bundle ) {
		info.depth = bundle.getInt( DEPTH );
		info.version = bundle.getInt( VERSION );
		info.challenges = readChallenges( bundle );
		info.seed = bundle.getLong( SEED );
		info.customSeed = bundle.getString( CUSTOM_SEED );
		info.daily = bundle.getBoolean( DAILY );
		info.dailyReplay = bundle.getBoolean( DAILY_REPLAY );
		info.lastPlayed = bundle.getLong( LAST_PLAYED );

		Hero.preview( info, bundle.getBundle( HERO ) );
		Statistics.preview( info, bundle );
	}
	
	public static void fail( Object cause ) {
		if (WndResurrect.instance == null) {
			updateLevelExplored();
			Statistics.gameWon = false;
			//统计埋点：玩家死亡（本局失败）。删档/放弃不会走 fail()，因此不计入通关率
			Telemetry.recordDeath( cause );
			//统计埋点：克苏鲁30层内任意死亡
			Telemetry.recordCthulhuDeath( cause );
			//试炼之地（2026-10-31）：模式局不结算营地金币、不累计局数、也不进主排行榜 ——
			//否则会让模式局影响主线经济与排行。总闸未开时完全走原逻辑。
			if (!com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
				//局外营地：一局结束（死亡）→ 结算金币转化 + 局数 +1（驱动营地随机商品栏重掷）
				settleRun( false );
				//观察者模式（玩家口径 2026-10-10）：该模式的对局记录只统计在模式排行榜
				//（SpectatorMode.finishEnding 写 SpectatorRankings），不再进主排行榜。
				if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
						
						&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) {
					Rankings.INSTANCE.submit( false, cause );
				}
				//宝可梦模式：只写模式专属排行榜（独立文件，不进主排行）
				if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
					com.shatteredpixel.shatteredpixeldungeon.PokemonRankings.record( false );
				}
			} else {
				//试炼之地：只写独立的试炼排行榜，不进主线排行/营地结算。
				com.shatteredpixel.shatteredpixeldungeon.TrialMode.recordRun( false );
			}
		}
	}
	
	public static void win( Object cause ) {

		updateLevelExplored();
		Statistics.gameWon = true;

		//局外营地：一局结束（胜利）→ 结算金币转化 + 局数 +1（驱动营地随机商品栏重掷）
		//cause == FinaleGate.class 即「击败克苏鲁（终焉之地）通关」，多发一笔挑战加成
		settleRun( true, cause == com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FinaleGate.class );

		//通关奖励：花园露水 +10 和护符处选中的种子，装成同一个箱子摆进花园（进花园点开才入账）
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.grantWinChest();

		hero.belongings.identify();
		//统计埋点：通关快照（护符/克苏鲁结局都记录）
		Telemetry.recordWin( cause );

		//成就「王的后代」：携带满级宠物史莱姆通关
		Badges.validateKingDescendant();

		//成就「大道至简」：本局从未获得过任何传说天赋通关（解锁：罡气护符饰品）
		Badges.validateGreatSimplicity();

		//成就「新华字典」：开启词条挑战并通关（胜利结算）
		if (isChallenged( Challenges.AFFIX_CHALLENGE )) {
			Badges.validateXinhuaDict();
			//成就「百词斩」：词条挑战通关时持有物合计携带至少 42 种不同词条类型
			Badges.validateHundredAffix();
		}

		//宝可梦模式：对局记录只进模式专属排行榜；其它模式保持原逻辑
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			com.shatteredpixel.shatteredpixeldungeon.PokemonRankings.record( true );
		} else {
			Rankings.INSTANCE.submit( true, cause );
		}

		//主界面皮肤解锁：按本局开启的挑战数解锁（≥9 → 幽窟晶光；12 → 终焉龙焰 + 玩偶）。
		//统一挂在这里，原版胜利与终焉真结局两条路径都会经过，避免漏挂某一分支。
		//娱乐挑战（2026-11-21）：本局不解锁任何局外内容（皮肤/玩偶等），与成就闸口径一致。
		if (!funMode){
			MetaProgress.recordVictory( challenges );
		}

		//BUG 修复（2026-10-10）：settleRun 的强制落盘发生在上方成就解锁开关置位之前，
		//且此后 meta.dat 再无落盘 → 退出游戏后"新华字典/词缀之剑"解锁开关丢失（徽章却已保存）。
		//这里在全部解锁置位后统一强制落盘。
		MetaProgress.saveGlobal( true );
	}

	/** 本局是否已结算（金币转化 + 局数 +1）：保证同一局只结算一次，新局在 init() 中复位 */
	private static boolean runSettled = false;

	/**
	 * 局外营地：一局结算（金币转化 + 已完成局数 +1 + 落盘）。
	 * 幂等：同一局重复调用不会重复转化金币或重复累计局数。
	 * public（2026-10-10）：观察者模式判胜也走这里（SpectatorMode.finishEnding 调用，Q4 口径）。
	 * @param victory true = 胜利结算（使用挑战加成后的营地金币上限）；false = 死亡结算（沿用旧上限）
	 */
	public static void settleRun( boolean victory ){
		settleRun( victory, false );
	}

	/**
	 * 同上，{@code cthulhuWin} = 本局是不是击败克苏鲁（终焉之地）通关。
	 * 只有那条路额外发 100×挑战数 营地金币（玩家口径 2026-11-01）。
	 */
	public static void settleRun( boolean victory, boolean cthulhuWin ){
		if (runSettled){
			return;
		}
		runSettled = true;
		convertRunGold( victory, cthulhuWin );
		settledCampGoldGained = campGoldGained;
		MetaProgress.notifyRunFinished();
		MetaProgress.settleNewbieRun();
		MetaProgress.saveGlobal( true );
	}

	/**
	 * 局外营地：局内金币结算。
	 * 每 CONVERT_UNIT_GOLD 局内金币转化 CONVERT_RATE_GOLD 营地金币（不足一个转化单位的零头不转化）；
	 * 胜利时最终到账的营地金币上限 = CONVERT_WIN_MAX_CAMP_GOLD + CONVERT_WIN_CAMP_GOLD_PER_CHALLENGE × 挑战数；
	 * 死亡时沿用旧上限（最多 CONVERT_MAX_GOLD 局内金币参与转化）。结算后清空局内金币。
	 */
	private static void convertRunGold( boolean victory, boolean cthulhuWin ){
		//捡过初始房间的隐藏金币（玩家口径 2026-11-01）：本局一分营地金币都不给 ——
		//胜利/死亡结算都作废（含下面挑战加成与克苏鲁奖励），局内金币照常清零
		if (hiddenGoldPicked){
			gold = 0;
			return;
		}
		int challenges = Challenges.activeChallenges();
		if (victory){
			int capCampGold = MetaProgress.CONVERT_WIN_MAX_CAMP_GOLD
					+ MetaProgress.CONVERT_WIN_CAMP_GOLD_PER_CHALLENGE * challenges;
			int campGold = gold / MetaProgress.CONVERT_UNIT_GOLD * MetaProgress.CONVERT_RATE_GOLD;
			//菜鸟模式（2026-11-11）：所有营地金币入账走 depositRunCampGold —— 统一 ×0.75 折扣并计入本局收集数
			depositRunCampGold( Math.min( campGold, capCampGold ) );
			//新增（玩家口径 2026-11-01）：每个挑战额外直给 400 营地金币，不受折算比例与上限影响
			depositRunCampGold( MetaProgress.WIN_CAMP_GOLD_FLAT_PER_CHALLENGE * challenges );
			//击败克苏鲁（终焉之地）通关：再额外 100 × 挑战数
			if (cthulhuWin){
				depositRunCampGold( MetaProgress.CTHULHU_WIN_CAMP_GOLD_PER_CHALLENGE * challenges );
			}
			//24k纯金宝石：携其逃离/通关地牢额外获得营地金币
			int pureGoldBonus = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.pureGoldEscapeBonus( hero );
			if (pureGoldBonus > 0){
				depositRunCampGold( pureGoldBonus );
			}
		} else {
			int convertible = Math.min( gold, MetaProgress.CONVERT_MAX_GOLD );
			if (convertible > 0){
				depositRunCampGold( convertible / MetaProgress.CONVERT_UNIT_GOLD * MetaProgress.CONVERT_RATE_GOLD );
			}
		}
		gold = 0;
	}

	public static void updateLevelExplored(){
		//最终之地（31层）是固定地图而非 RegularLevel：按 FinaleLevel 自身的可通行格访问率计入统计
		if (branch == 0 && (level instanceof RegularLevel || level instanceof FinaleLevel) && !Dungeon.bossLevel()){
			float explored = level.levelExplorePercent(depth);
			//无尽循环：同层会重新生成，新地图的探索率可能低于首轮；取历史最高值，保证探索分只增不减
			if (Statistics.floorsExplored.containsKey(depth)){
				explored = Math.max(explored, Statistics.floorsExplored.get(depth));
			}
			Statistics.floorsExplored.put( depth, explored );
		}
	}

	//default to recomputing based on max hero vision, in case vision just shrank/grew
	public static void observe(){
		int dist = Math.max(Dungeon.hero.viewDistance, 8);
		dist *= 1f + 0.25f*Dungeon.hero.pointsInTalent(Talent.FARSIGHT);

		if (Dungeon.hero.buff(MagicalSight.class) != null){
			dist = Math.max( dist, MagicalSight.DISTANCE );
		}

		//大白鲨锯齿匕首·鲨鱼突袭：潜伏期间视野固定 1 格
		if (Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger.SharkAmbush.class) != null){
			dist = 1;
		}

		observe( dist+1 );
	}
	
	public static void observe( int dist ) {

		if (level == null) {
			return;
		}

		//2026-11-30 统计口径（玩家要求）：开了就删的局不算开局。
		//真正下到第 2 层就视为"开始玩了"，把延迟的开局事件入队（每局只生效一次，空操作很廉价）。
		if (depth >= 2) {
			com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry.flushClass();
		}
		
		level.updateFieldOfView(hero, level.heroFOV);

		//强化石·牧师方向B【月光照耀】：状态存续期间揭示全图（类似探地卷轴；无该状态时零影响）
		com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.onObserve( hero, level );

		int x = hero.pos % level.width();
		int y = hero.pos / level.width();
	
		//left, right, top, bottom
		int l = Math.max( 0, x - dist );
		int r = Math.min( x + dist, level.width() - 1 );
		int t = Math.max( 0, y - dist );
		int b = Math.min( y + dist, level.height() - 1 );
	
		int width = r - l + 1;
		int height = b - t + 1;
		
		int pos = l + t * level.width();
	
		for (int i = t; i <= b; i++) {
			BArray.or( level.visited, level.heroFOV, pos, width, level.visited );
			pos+=level.width();
		}

		//always visit adjacent tiles, even if they aren't seen
		for (int i : PathFinder.NEIGHBOURS9){
			level.visited[hero.pos+i] = true;
		}
	
		GameScene.updateFog(l, t, width, height);

		if (hero.buff(MindVision.class) != null || hero.buff(DivineSense.DivineSenseTracker.class) != null){
			for (Mob m : level.mobs.toArray(new Mob[0])){
				if (m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL && ((Mimic) m).stealthy()){
					continue;
				}
				if (Char.hasProp(m, Char.Property.OBJECT)){
					continue;
				}

				fogAroundHere( level, m.pos );
			}
		}

		//物品位置除雾：Awareness（感知）与 CrowSight（乌鸦视野+2）链路逐行相同，
		//合并为一次遍历（原两段重复，两个 buff 并存时同一 heap 会被处理两次）
		if (hero.buff(Awareness.class) != null || hero.buff(CrowSight.class) != null){
			for (Heap h : level.heaps.valueList()){
				fogAroundHere( level, h.pos );
			}
		}

		//乌鸦视野（亡灵术士）：被 CurveView 标记的怪物——与 MindVision 相同的除雾链路，
		//把怪物周围格子写入 visited[] 并刷新迷雾。此前仅写 heroMindFov 只会让怪物
		//精灵浮在黑雾上（浮空图标），黑雾本身不会消失
		for (Mob m : level.mobs.toArray(new Mob[0])){
			if (!m.isAlive() || m.buff(CurveView.class) == null){
				continue;
			}
			if (m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL && ((Mimic) m).stealthy()){
				continue;
			}
			if (Char.hasProp(m, Char.Property.OBJECT)){
				continue;
			}

			fogAroundHere( level, m.pos );
		}

		for (TalismanOfForesight.CharAwareness c : hero.buffs(TalismanOfForesight.CharAwareness.class)){
			Char ch = (Char) Actor.findById(c.charID);
			if (ch == null || !ch.isAlive() || Char.hasProp(ch, Char.Property.OBJECT)) continue;
			fogAroundHere( level, ch.pos );
		}

		for (TalismanOfForesight.HeapAwareness h : hero.buffs(TalismanOfForesight.HeapAwareness.class)){
			if (Dungeon.depth != h.depth || Dungeon.branch != h.branch) continue;
			fogAroundHere( level, h.pos );
		}

		for (RevealedArea a : hero.buffs(RevealedArea.class)){
			if (Dungeon.depth != a.depth || Dungeon.branch != a.branch) continue;
			fogAroundHere( level, a.pos );
		}

		for (Char ch : Actor.chars()){
			if (ch instanceof WandOfWarding.Ward
					|| ch instanceof WandOfRegrowth.Lotus
					|| ch instanceof SpiritHawk.HawkAlly
					|| ch.buff(PowerOfMany.PowerBuff.class) != null){
				if (!level.insideMap( ch.pos )) continue;
				x = ch.pos % level.width();
				y = ch.pos / level.width();

				//left, right, top, bottom
				dist = ch.viewDistance+1;
				l = Math.max( 0, x - dist );
				r = Math.min( x + dist, level.width() - 1 );
				t = Math.max( 0, y - dist );
				b = Math.min( y + dist, level.height() - 1 );

				width = r - l + 1;
				height = b - t + 1;

				pos = l + t * level.width();

				for (int i = t; i <= b; i++) {
					BArray.or( level.visited, level.heroFOV, pos, width, level.visited );
					pos+=level.width();
				}
				GameScene.updateFog(ch.pos, dist);
			}
		}

		GameScene.afterObserve();
	}

	/** 把 p 及其上下左右各 3 格写入 visited 并刷新迷雾。
	 *  坐标非法（历史移动缺陷/读档残留）直接跳过——不自修复坐标，只当它不在场，
	 *  否则 p-1-width 为负会让 BArray.or 越界（换层 observe 阶段无兜底）。 */
	private static void fogAroundHere( Level level, int p ) {
		if (p < 0 || p >= level.length()) return;
		BArray.or( level.visited, level.heroFOV, p - 1 - level.width(), 3, level.visited );
		BArray.or( level.visited, level.heroFOV, p - 1, 3, level.visited );
		BArray.or( level.visited, level.heroFOV, p - 1 + level.width(), 3, level.visited );
		GameScene.updateFog(p, 2);
	}

	//we store this to avoid having to re-allocate the array with each pathfind
	private static boolean[] passable;

	private static void setupPassable(){
		if (passable == null || passable.length != Dungeon.level.length())
			passable = new boolean[Dungeon.level.length()];
		else
			BArray.setFalse(passable);
	}

	public static boolean[] findPassable(Char ch, boolean[] pass, boolean[] vis, boolean chars){
		return findPassable(ch, pass, vis, chars, chars);
	}

	public static boolean[] findPassable(Char ch, boolean[] pass, boolean[] vis, boolean chars, boolean considerLarge){
		setupPassable();
		if (ch.flying || ch.buff( Amok.class ) != null) {
			BArray.or( pass, Dungeon.level.avoid, passable );
		} else {
			System.arraycopy( pass, 0, passable, 0, Dungeon.level.length() );
		}

		if (considerLarge && Char.hasProp(ch, Char.Property.LARGE)){
			BArray.and( passable, Dungeon.level.openSpace, passable );
		}

		ch.modifyPassable(passable);

		if (chars) {
			for (Char c : Actor.chars()) {
				//无碰撞体积单位（如初始房间事件NPC）不阻挡寻路，允许穿过其所在格，避免堵路
				//机关师·沙袋建筑（F2）：飞行单位无视沙袋，寻路层面对其放行
				if (vis[c.pos] && !Char.hasProp(c, Char.Property.NO_COLLISION)
						&& !(ch.flying && c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag)) {
					passable[c.pos] = false;
				}
			}
		}

		return passable;
	}

	public static PathFinder.Path findPath(Char ch, int to, boolean[] pass, boolean[] vis, boolean chars) {

		return PathFinder.find( ch.pos, to, findPassable(ch, pass, vis, chars) );

	}
	
	public static int findStep(Char ch, int to, boolean[] pass, boolean[] visible, boolean chars ) {

		if (Dungeon.level.adjacent( ch.pos, to )) {
			return Actor.findChar( to ) == null && pass[to] ? to : -1;
		}

		return PathFinder.getStep( ch.pos, to, findPassable(ch, pass, visible, chars) );

	}

	public static int flee( Char ch, int from, boolean[] pass, boolean[] visible, boolean chars ) {
		boolean[] passable = findPassable(ch, pass, visible, false, true);
		passable[ch.pos] = true;

		//chars affected by terror have a shorter lookahead and can't approach the fear source
		boolean canApproachFromPos = ch.buff(Terror.class) == null && ch.buff(Dread.class) == null;
		int step = PathFinder.getStepBack( ch.pos, from, canApproachFromPos ? 8 : 4, passable, canApproachFromPos );

		//only consider chars impassable if our retreat step runs into them
		while (step != -1 && Actor.findChar(step) != null && chars){
			passable[step] = false;
			step = PathFinder.getStepBack( ch.pos, from, canApproachFromPos ? 8 : 4, passable, canApproachFromPos );
		}
		return step;

	}

}

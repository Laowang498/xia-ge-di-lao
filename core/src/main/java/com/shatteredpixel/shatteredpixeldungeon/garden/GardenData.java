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

package com.shatteredpixel.shatteredpixeldungeon.garden;

import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorLoadout;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 花园系统数据层：露水、30 格农田、9 格快捷栏、定长背包格、奖励箱、教程标记。
 * <p>
 * <b>持久化</b>：全部塞进 {@link MetaProgress} 的永久存档 meta.dat（与局内存档完全隔离），
 * 因此花园跨局、跨存档、关掉游戏后依然存在。沿用 questData 那套「读写共享 Bundle +
 * 置脏等落盘」的既有做法，不新开存档文件。
 * <p>
 * <b>成长按真实时间推进</b>：只存时间戳，进度每次读取时按当前时间现算，
 * 所以关掉游戏的这段时间植物照常生长，也不需要任何后台计时器。
 * <p>
 * <b>物品模型</b>：快捷栏和背包都是<b>定长格</b>（{@code Stack[]}），索引即格子序号，空格为 null。
 * 一格一叠，种子按数量堆叠、工具恒为 1 个。格子内容可以任意搬运（拿起 / 放下 / 交换），
 * 规则由界面层决定，这一层只提供读写。
 */
public class GardenData {

	public static final int COLS = 6;
	public static final int ROWS = 5;
	public static final int PLOTS = COLS * ROWS;

	/** 快捷栏格数；末格按习惯画得窄一点（见 GardenScene.SHOVEL_RATIO） */
	public static final int QUICK_SLOTS = 9;
	/** 露水壶的初始位置（紧挨铲子）——只是开局摆放位置，之后可以被搬走 */
	public static final int QUICK_DEW = 7;
	/** 铲子的初始位置（末格）——同上，不是硬绑定 */
	public static final int QUICK_SHOVEL = QUICK_SLOTS - 1;

	/** 每浇一层水消耗的露水（每层都一样，好算） */
	public static final int WATER_COST = 2;
	/** 一株作物最多浇几层 */
	public static final int WATER_MAX = 3;
	/** 每层浇水让整段成长快 0.4 倍——总速度 = 1 + 0.4×层数（满层 2.2 倍；2026-10-08 由 2.8 倍下调） */
	public static final float WATER_BOOST = 0.4f;

	//******** 2026-10-08 花园新内容：常量 ********

	/** 迅捷蓟 buff：生长速度 +20%，与浇水按加法叠加（总速度 = 1 + 0.4×层数 + 0.2×buff） */
	public static final float BUFF_BOOST = 0.2f;
	/** 迅捷蓟 buff 持续时长（1 小时） */
	public static final long BUFF_MS = 60 * 60 * 1000L;
	/** 黄金草被动金币的离线累计上限（24 小时，超过即停，进花园结算后恢复） */
	public static final long GOLD_CAP_MS = 24 * 60 * 60 * 1000L;
	/**
	 * 黄金草「断登停发」门槛（玩家设定 2026-10-09）：玩家连续这么久（2 天）没进花园，
	 * 黄金草的被动金币就停止生成——离线期间的金币一概不给，进花园时把结算点重置为当下重新计时。
	 */
	public static final long COINWEED_IDLE_LIMIT_MS = 2 * 24 * 60 * 60 * 1000L;
	/** 露水草「采摘」获得的露水 */
	public static final int DEWGRASS_PICK_DEW = 8;
	/** 花园道具「露珠」直接使用获得的露水 */
	public static final int DEWDROP_GAIN = 10;
	/** 种子草「采摘」获得的随机种子数 */
	public static final int SEEDGRASS_PICK_SEEDS = 2;
	/** 道具雨的时长范围（小时，含端点）：风暴藤 / 雷雨符咒 */
	public static final int RAIN_HOURS_MIN = 3, RAIN_HOURS_MAX = 5;
	/**
	 * 风暴藤触发雨天的概率：<b>0.25</b>（2026-10-08 玩家定的正式值，控制台可切到 1.0 试雨天）。
	 * 早先文档写的是 0.10，玩家改口要 25%，以这里的值为准。
	 */
	public static float STORMVINE_RAIN_CHANCE = 0.25f;

	/** 领悟出货率 */
	public static final float UNLOCK_CHANCE = 0.1f;
	/** 领悟保底：连着这么多次没出货，下次必出（全花园共用计数） */
	public static final int UNLOCK_PITY = 10;

	/** 露水上限：攒满就不再累积，胜利时也是补到这个数 */
	public static final int DEW_MAX = 40;
	/** 新档初始露水（给一半，让玩家一进花园就能试浇水） */
	public static final int INITIAL_DEW = DEW_MAX / 2;
	/** 每隔这么久自然恢复 1 点露水 */
	public static final long DEW_INTERVAL_MS = 10 * 60 * 1000L;
	/**
	 * 教程走完发的两颗种子：长得最快的两种各 1 颗。
	 * <p>
	 * 种子奖励放在教程结束（而不是开档静默发），是为了让「获得种子」这件事有个交代——
	 * 玩家看得见飞进背包的动画，才知道背包里那两颗是哪来的。
	 */
	public static final GardenPlant[] TUTORIAL_SEEDS = { GardenPlant.MAGEROYAL, GardenPlant.SUNGRASS };

	/** 花园里同时最多摆几个奖励箱；到顶后新奖励并进已有的箱子，不丢 */
	public static final int CHEST_MAX = 20;
	/** 普通通关那一箱给多少露水（原版是判胜时补满，现在固定这个数、装进箱子） */
	public static final int WIN_CHEST_DEW = 10;

	/** 最后这么几排是未开发泥土地（新档才有，老档默认全开发） */
	public static final int MUD_ROWS = 2;
	/** 未开发泥土地的第一格下标：之前的格子开局就能种 */
	public static final int MUD_FROM = PLOTS - COLS * MUD_ROWS;
	/** 开发一块泥土地的基础价；每多开发一块，下一块再贵这么多 */
	public static final int MUD_PRICE = 200;
	/** 泥土格数（位图有效位）与全开发时的位图 */
	private static final int MUD_BITS = PLOTS - MUD_FROM;
	private static final int MUD_ALL  = (1 << MUD_BITS) - 1;

	private static final long DAY_MS = 24 * 60 * 60 * 1000L;

	/** 离线每满一天长几格草 */
	public static final int WEED_PER_DAY = 2;
	/** 铲草掉落：种子和露水各判一次，可能同时出 */
	public static final float WEED_SEED_CHANCE = 0.05f, WEED_DEW_CHANCE = 0.10f;
	/** 铲草掉的露水点数 */
	public static final int WEED_DEW = 2;
	/** 掉在地上的种子多久不捡就没了（现实时间，关游戏也在走）；同时最多堆几堆 */
	public static final long DROP_TTL_MS = 30 * 60 * 1000L;
	public static final int DROP_MAX = 30;

	//******** 局外专属天赋（基础培养基 / 土地改革 / 雨天）********

	/** 基础培养基：花园里所有作物的成长速度倍率（+15%） */
	public static final float MEDIUM_GROWTH_BOOST = 1.15f;

	/** 雨天：每 2 小时掷一次、中了下 5 分钟、一天最多下过一次 */
	public static final long RAIN_SLOT_MS = 2 * 60 * 60 * 1000L;
	public static final float RAIN_CHANCE = 0.25f;
	public static final long RAIN_MS = 5 * 60 * 1000L;
	/** 下雨时每 30 秒回 1 露水 */
	public static final long RAIN_DEW_MS = 30 * 1000L;
	/** 离线期间下完的雨：进花园时地上留 2~5 颗露珠，点一颗 +2 露水 */
	public static final int RAIN_DROP_MIN = 2, RAIN_DROP_MAX = 5, RAIN_DROP_DEW = 2;

	/**
	 * 存档格式版本。
	 * <p>
	 * 改动持久化字段时 +1，并在 {@link #migrate(int)} 里补一段升级。
	 * v1：无版本号（露水是纯计数、无时间戳，露水壶是裸 "dewvial" 标记）。
	 * v2：露水改成时间戳累积；露水壶 / 铲子改成 "tool:xxx" 条目，快捷栏 9 格。
	 * v3：地块第 3 段由「浇水时间戳」改成「浇水层数」（旧档靠数值量级自辨，见 decodePlot）；
	 * 新增领悟保底计数。
	 * v4（2026-10-08 花园新内容）：地块追加 buffUntil / goldAt 两段；雨新增独立结束时间
	 * rain_until（支持 3~5 小时雨与叠加）；新增道具堆前缀与刷新卷轴计数。
	 * v5（2026-10-10 观察者怪物箱与解锁）：地块 / 背包 / 箱子里新增「怪物种子」（mob:<简名>:<数量>，
	 * 地块第 1 段为 "mob:<简名>"）；奖励箱新增 golden 金箱标记与 dropRolled 掉落已掷标记；
	 * 新增待处理掉落列表 pending_drops。旧字段全部向后兼容，无需数据转换。
	 * v6（2026-10-11 礼物系统）：新增玩家名字 player_name（营地昵称框，6 个字上限）与
	 * 送出 / 收到礼物记录 gift_sent / gift_recv。旧字段全部向后兼容，老档缺键 = 没名字、无记录，无需数据转换。
	 * v7（2026-11-18 家园系统）：新增家园键 home_*（家园建筑、配置白名单、相机位置），
	 * 由 {@link com.shatteredpixel.shatteredpixeldungeon.home.HomeData} 读写；纯新增键，无数据转换。
	 */
	private static final int VERSION = 7;

	private static final String VER          = "ver";
	private static final String DEW          = "dew";
	private static final String DEW_AT       = "dew_at";
	private static final String TUTORIAL     = "tutorial_seen";
	private static final String INITED       = "inited";
	private static final String PLOTS_KEY    = "plots";
	private static final String QUICK_KEY    = "quick";
	private static final String BAG_KEY      = "bag";
	/** 花园背包扩容是否已购买（2026-10-11 新增）：纯新增键，老档缺键 = 没买过 */
	private static final String BAG_EXPANDED_KEY = "bag_expanded";

	/** 花园背包扩容：额外 +5 格，售价 5000 营地金币（商店一次性购买，全局仅一次） */
	public static final int BAG_EXPAND_SLOTS = 5;
	public static final int BAG_EXPAND_PRICE = 5000;

	private static final String UNLOCK_TRIES = "unlock_tries";
	/** 掷到但还没展示的天赋（枚举名）；老档没有这个键就是 null */
	private static final String PENDING_TALENT = "pending_talent";
	private static final String TRADE_USED   = "trade_used";
	/** 玩家盐：让「当天种子行情」按档各不相同（见 {@link #priceFactor}） */
	private static final String PLAYER_SALT  = "player_salt";
	/** 玩家名字（2026-10-11 礼物系统）：营地昵称框里设的那个，同时充当玩家 ID；纯新增键，老档缺键 = 空 */
	private static final String NAME_KEY     = "player_name";
	/** 送出的礼物记录（v6）：每条 "时间|对方|详情"，最新在最前；纯新增键 */
	private static final String SENT_KEY     = "gift_sent";
	/** 收到的礼物记录（v6）：每条 "时间|送礼人|详情"，最新在最前；纯新增键 */
	private static final String RECV_KEY     = "gift_recv";

	//---- 反作弊（2026-10-29 礼物刷量检测）：纯新增键，老档缺键 = 没触发过 ----
	/** 是否已判定作弊（触发后：植物清除 / 土地变红 / 商人隐藏 / 禁止种植） */
	private static final String CHEAT_KEY     = "cheat";
	/** 触发时记下的设备码（本机 UUID，见 {@link #deviceId}） */
	private static final String CHEAT_DEV_KEY = "cheat_dev";
	/** 触发时刻（毫秒） */
	private static final String CHEAT_TIME_KEY = "cheat_time";
	/** 本机设备码：首次读档生成的 UUID，常驻 meta.dat */
	private static final String DEVICE_KEY    = "device_id";
	/** 控制台密码连错次数（2026-11-01）：纯新增键，老档缺键 = 0 */
	private static final String CONSOLE_FAILS_KEY = "console_fails";
	/** 控制台密码锁定到什么时候（毫秒；0 / 过期 = 没锁） */
	private static final String CONSOLE_LOCK_KEY  = "console_lock_at";
	/** 护符刷量触发后的删档时刻（毫秒；0 = 没有待删档） */
	private static final String CHEAT_WIPE_KEY    = "cheat_wipe_at";

	/** 判定阈值：24 小时内收到（礼物）的种子/道具总数超过它就判作弊（露水不算） */
	public static final int CHEAT_LIMIT = 70;
	/** 判定窗口：滚动 24 小时 */
	private static final long CHEAT_WINDOW = 24L * 60L * 60L * 1000L;
	/** 解除作弊的解锁码（在礼物系统导入处输入） */
	public static final String CHEAT_UNLOCK_CODE = "laowangzuishuai";
	/** 花园控制台二级密码（玩家口径 2026-11-01）：连点 10 次后还要输对才真的打开 */
	public static final String CONSOLE_CODE = "559392574";
	/** 控制台密码连错这么多次就锁一段时间 */
	public static final int CONSOLE_MAX_FAILS = 3;
	/** 连错 {@link #CONSOLE_MAX_FAILS} 次后的锁定时长：10 分钟 */
	public static final long CONSOLE_LOCK_MS = 10L * 60L * 1000L;
	/**
	 * 护符刷量反作弊（玩家口径 2026-11-01）：触发后给玩家 1 小时输入解除指令，
	 * 到点还没解除就彻底删档（见 {@link #checkPendingWipe()}）。
	 */
	public static final long CHEAT_WIPE_MS = 60L * 60L * 1000L;
	/** 礼物详情里的「名称 + 数量」：「露水 ×10、太阳草 ×3」按段配对，中英文两种写法都认 */
	private static final Pattern COUNT_RE = Pattern.compile( "([^\\n、,]*)[×x](\\d+)" );
	/** 露水那一段（「露水 ×10」/「Dew x10」）不计入作弊口径 */
	private static final Pattern DEW_RE   = Pattern.compile( "(?i)露水|dew" );
	/** 商店每日限购：计数所属的日期（{@link #today()} 口径）和「按种子下标存的今日已购颗数」 */
	private static final String BOUGHT_DAY   = "bought_day";
	private static final String BOUGHT_KEY   = "bought";
	//奖励箱和「护符处选中的种子」都是纯新增键：老档没有就是空，不用抬版本号迁移
	private static final String CHEST_KEY    = "chests";
	private static final String WIN_SEED_KEY = "win_seeds";
	/** 待处理的箱子掉落物（2026-10-10 观察者怪物箱）："简名|nx|ny"，处理一件删一件 */
	private static final String PENDING_DROPS_KEY = "pending_drops";
	//泥土开发 / 长草 / 地上掉的种子：同样都是纯新增键。
	//老档缺键的默认值必须是「两排全开发、没有草、地上空的」——等于老档完全保持原样。
	private static final String MUD_KEY      = "mud";
	private static final String WEED_KEY     = "weeds";
	private static final String DROP_KEY     = "drops";
	/** 上次进花园的时刻（毫秒）；0 = 旧档还没记过（首次不惩罚）。黄金草断登停发用，见 {@link #beginVisit} */
	private static final String LAST_VISIT_KEY = "last_visit";
	/**
	 * 「上次启动游戏」的时间戳，和攒下来的离线时长（毫秒）。长草靠这两个算。
	 * <p>
	 * 这两个键<b>不由 {@link #persist()} 写</b>，而是启动时在 {@link #noteLaunch()} 里直接落
	 * Bundle：它记的是「进程外」发生的事，玩家没进过花园也得记，否则「一天没打开游戏」无从算起。
	 */
	private static final String LAUNCH_AT    = "launch_at";
	private static final String OFFLINE_MS   = "offline_ms";

	//局外天赋（基础培养基 / 土地改革 / 雨天）的存档键：同样都是纯新增键，老档缺键 = 没解锁
	/** 土地改革是否已经白送过一块地（一次性，送过就不再送） */
	private static final String LAND_REFORM_DONE = "land_reform";
	/** 雨天结算到第几个 2 小时槽位（0 = 还没结算过，第一次不追溯） */
	private static final String RAIN_SLOT_KEY = "rain_slot";
	/** 上一次下雨是哪一天（{@link #today()} 口径）：一天至多下一次 */
	private static final String RAIN_DAY_KEY  = "rain_day";
	/** 本场雨的起始时间戳；0 = 现在没在下雨 */
	private static final String RAIN_AT_KEY   = "rain_at";
	/** 本场雨里已经发过几滴露水（按 30 秒一步算） */
	private static final String RAIN_GIVEN_KEY = "rain_given";
	/** 离线雨没捡的露珠还剩几颗；> 0 时进花园提示「昨天下雨了」 */
	private static final String RAIN_LEFT_KEY = "rain_left";
	/** v4 起：雨的绝对结束时间（支持 3~5 小时雨与叠加；旧档只有 5 分钟雨的 rain_at） */
	private static final String RAIN_UNTIL_KEY = "rain_until";
	/** 刷新卷轴：当日行情重掷计数（本地 0 点归零；只影响价格、不影响每日限购） */
	private static final String SHOP_REFRESH_DAY = "shop_refresh_day";
	private static final String SHOP_REFRESH_KEY = "shop_refresh";

	private static final String TAG_SEED = "seed";
	private static final String TAG_TOOL = "tool";
	/** 道具堆前缀（2026-10-08 新增）：{@code item:<道具id>:<数量>} */
	private static final String TAG_ITEM = "item";
	/** 怪物种子前缀（2026-10-10 新增）：{@code mob:<怪物类简名>:<数量>} */
	private static final String TAG_MOB = "mob";
	/** 旧存档里露水壶的写法（v1 只有这一种工具），只用于升级读取 */
	private static final String LEGACY_DEW = "dewvial";
	private static final char   SEP      = ':';
	/** 礼物标记段的字面值：编码为「…:<数量>:1」 */
	private static final String GIFT_TAG = "1";

	/** 花园里的工具；{@link #id} 进存档，{@link #sprite} 是 items.png 里的图集下标 */
	public enum Tool {
		SHOVEL( "shovel", ItemSpriteSheet.IRON_SHOVEL ),
		GOLDEN_SHOVEL( "gold_shovel", ItemSpriteSheet.GOLDEN_SHOVEL ),
		DEW_VIAL( "dew", ItemSpriteSheet.WATERSKIN ),
		WATERING_CAN( "can", ItemSpriteSheet.GARDEN_CAN ),
		GOLDEN_WATERING_CAN( "gold_can", ItemSpriteSheet.GARDEN_GOLD_CAN );

		public final String id;
		public final int sprite;

		Tool( String id, int sprite ){
			this.id = id;
			this.sprite = sprite;
		}

		static Tool byId( String id ){
			for (Tool t : values()){
				if (t.id.equals( id )){
					return t;
				}
			}
			return null;
		}
	}

	/** 开局保底自愈只保证这两件（浇水壶 / 金铲等是获取型工具，丢了不再自动补） */
	public static final Tool[] ENSURED_TOOLS = { Tool.SHOVEL, Tool.DEW_VIAL };

	/** 一格农田的状态 */
	public static class Plot {
		public GardenPlant plant;     // null = 空地（或怪物种子，见 mobSeed）
		/** 怪物种子（观察者模式的怪；存类简名。与 plant 互斥，2026-10-10 新增） */
		public String mobSeed;
		public long plantedAt;        // 种下的时间戳（ms）
		public int waterCount;        // 浇水层数 0..WATER_MAX
		public long buffUntil;        // 迅捷蓟加速 buff 截止时间（0 = 无，2026-10-08 新增）
		public long goldAt;           // 黄金草被动金币结算点（0 = 未开始，2026-10-08 新增）

		public boolean planted(){ return plant != null || mobSeed != null; }
		public boolean watered(){ return waterCount > 0; }
		/** 这格种的是怪物种子吗（观者者怪物箱掉落体系，2026-10-10） */
		public boolean isMobSeed(){ return mobSeed != null; }

		public void clear(){
			plant = null;
			mobSeed = null;
			plantedAt = 0;
			waterCount = 0;
			buffUntil = 0;
			goldAt = 0;
		}
	}

	/** 一叠花园物品：种子堆（plant）、工具（tool，恒 1 个）、道具堆（item）或怪物种子（mobSeed），四者互斥 */
	public static class Stack {
		public GardenPlant plant;     // 非 null = 种子堆
		public Tool tool;             // 非 null = 工具（与 plant/item 互斥）
		public GardenItem item;       // 非 null = 道具堆（2026-10-08 新增）
		/** 指定皮肤宝箱的皮肤 id；null = 旧版随机宝箱。 */
		public String skinChestId;
		/** 非 null = 怪物种子（观察者模式的怪，存类简名；2026-10-10 新增）；可与同种并叠 */
		public String mobSeed;
		public int count;             // 堆叠数量；工具恒为 1
		/**
		 * 收到的礼物（2026-11-03 玩家设定）：这批东西是别人送的，<b>不能再作为礼物送出</b>。
		 * 与普通堆永不并叠（bagAdd 按本标记分堆），避免「礼物并进自己的存货 → 整堆被禁送」
		 * 或「整堆都能转送」两种错误；种植/使用不受限。
		 */
		public boolean gift;

		public boolean isTool(){ return tool != null; }
		public boolean isItem(){ return item != null; }
		public boolean isMobSeed(){ return mobSeed != null; }
		public boolean empty(){ return plant == null && tool == null && item == null && mobSeed == null; }

		/** 图标在 items.png 图集里的下标 */
		public int sprite(){
			if (tool != null) return tool.sprite;
			if (item != null) return item.sprite;
			if (mobSeed != null) return 0;   //怪物种子没有图集图标：界面层改用怪物贴图（见 GardenScene）
			return plant == null ? 0 : plant.seedSprite;
		}

		String encode(){
			if (tool != null){
				return TAG_TOOL + SEP + tool.id;
			}
			if (item != null){
				if (count <= 0) return "";
				String skinId = item == GardenItem.SKIN_CHEST && SkinChestTrade.isKnownSkinId( skinChestId )
						? SEP + skinChestId : "";
				return TAG_ITEM + SEP + item.id + SEP + count + skinId + giftSuffix();
			}
			if (mobSeed != null){
				if (count <= 0) return "";
				return TAG_MOB + SEP + mobSeed + SEP + count + giftSuffix();
			}
			if (plant == null || count <= 0){
				return "";
			}
			return TAG_SEED + SEP + plant.id + SEP + count + giftSuffix();
		}

		/** 礼物标记后缀：普通堆空串（与老档编码完全一致），礼物堆多一段「:1」 */
		private String giftSuffix(){
			return gift ? SEP + GIFT_TAG : "";
		}

		/** 解码；空串或脏数据一律返回 null，不抛异常 */
		static Stack decode( String s ){
			if (s == null || s.isEmpty()){
				return null;
			}
			//v1 存档：露水壶是唯一工具，只有裸标记
			if (LEGACY_DEW.equals( s )){
				return tool( Tool.DEW_VIAL );
			}
			String[] parts = s.split( String.valueOf( SEP ) );
			if (parts.length == 2 && TAG_TOOL.equals( parts[0] )){
				Tool t = Tool.byId( parts[1] );
				return t == null ? null : tool( t );
			}
			//第四段可选：「1」= 收到的礼物；皮肤宝箱第四段也可为指定皮肤 id。
			boolean giftFlag = false;
			String skinChestId = null;
			if (parts.length == 4){
				if ("1".equals( parts[3] )){
					giftFlag = true;
				} else if (TAG_ITEM.equals( parts[0] ) && "skinchest".equals( parts[1 ] )
						&& SkinChestTrade.isKnownSkinId( parts[3] )){
					skinChestId = parts[3];
				} else {
					return null;
				}
			} else if (parts.length == 5){
				if (!TAG_ITEM.equals( parts[0] ) || !"skinchest".equals( parts[1] )
						|| !SkinChestTrade.isKnownSkinId( parts[3] ) || !"1".equals( parts[4] )){
					return null;
				}
				skinChestId = parts[3];
				giftFlag = true;
			} else if (parts.length != 3){
				return null;
			}
			int n;
			try {
				n = Integer.parseInt( parts[2] );
			} catch (NumberFormatException e){
				return null;
			}
			if (n <= 0){
				return null;
			}
			if (TAG_ITEM.equals( parts[0] )){
				GardenItem it = GardenItem.byId( parts[1] );
				if (it == null){
					return null;
				}
				Stack st = new Stack();
				st.item = it;
				st.count = n;
				st.skinChestId = it == GardenItem.SKIN_CHEST ? skinChestId : null;
				st.gift = giftFlag;
				return st;
			}
			if (TAG_MOB.equals( parts[0] )){
				//怪物种子（观察者模式）：mob:<类简名>:<数量>
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.isDisabledMobId( parts[1] )){
					return null;
				}
				Stack st = new Stack();
				st.mobSeed = parts[1];
				st.count = n;
				st.gift = giftFlag;
				return st;
			}
			if (!TAG_SEED.equals( parts[0] )){
				return null;
			}
			GardenPlant p = GardenPlant.byId( parts[1] );
			if (p == null){
				return null;
			}
			Stack st = new Stack();
			st.plant = p;
			st.count = n;
			st.gift = giftFlag;
			return st;
		}
	}

	/**
	 * 一个待开的奖励箱：露水 + 若干叠种子。
	 * <p>
	 * <b>位置存的是相对屏幕的比例</b>（0~1）而不是像素：换设备、转屏之后按比例映射回去，
	 * 箱子还在原来那块地方；界面层负责把它夹进可视区（免得解析度一变就跑到屏幕外）。
	 * 生成时定死并存档，之后每次进花园都在原处——不会「箱子自己跑了」。
	 */
	public static class Chest {
		public int dew;
		public final ArrayList<Stack> items = new ArrayList<>();
		public float nx, ny;
		/** 金箱子（2026-10-10 观察者怪物箱）：掉落实体判定用金箱概率；普通箱子 = false。 */
		public boolean golden = false;
		/** 掉落是否已掷过（2026-10-10）：开箱时掷一次；掷出空也要记住，别反复掷。 */
		public boolean dropRolled = false;
		/** v7（2026-11-20）：开箱时随机解锁家园药水/卷轴的数量；0 = 普通奖励箱。 */
		public int unlockCount = 0;

		public boolean empty(){
			return dew <= 0 && items.isEmpty() && unlockCount <= 0;
		}

		/** 物品种类数（露水也算一种）；「塞进最少的那箱」按这个比 */
		public int kinds(){
			return items.size() + (dew > 0 ? 1 : 0) + (unlockCount > 0 ? 1 : 0);
		}

		/** 并进一叠种子（同种合并） */
		public void put( Stack st ){
			if (st == null || st.plant == null || st.count <= 0){
				return;
			}
			for (Stack s : items){
				if (s.plant == st.plant){
					s.count += st.count;
					return;
				}
			}
			items.add( st );
		}

		/** 明码：nx|ny|dew|golden|dropRolled|unlockCount|种子叠,种子叠…（旧档 4/6 段兼容） */
		String encode(){
			StringBuilder sb = new StringBuilder();
			sb.append( nx ).append( '|' ).append( ny ).append( '|' ).append( dew )
					.append( '|' ).append( golden ? 1 : 0 ).append( '|' ).append( dropRolled ? 1 : 0 )
					.append( '|' ).append( unlockCount ).append( '|' );
			for (int i = 0; i < items.size(); i++){
				if (i > 0){
					sb.append( ',' );
				}
				sb.append( items.get( i ).encode() );
			}
			return sb.toString();
		}

		/** 解码；脏数据返回 null（不抛异常）。旧档 4/6 段兼容读。 */
		static Chest decode( String s ){
			if (s == null || s.isEmpty()){
				return null;
			}
			String[] head = s.split( "\\|", -1 );
			if (head.length != 4 && head.length != 6 && head.length != 7){
				return null;
			}
			Chest c = new Chest();
			try {
				c.nx = Float.parseFloat( head[0] );
				c.ny = Float.parseFloat( head[1] );
				c.dew = Integer.parseInt( head[2] );
			} catch (NumberFormatException e){
				return null;
			}
			String itemsPart;
			if (head.length >= 6){
				c.golden = "1".equals( head[3] );
				c.dropRolled = "1".equals( head[4] );
				if (head.length == 7){
					try {
						c.unlockCount = Math.max( 0, Integer.parseInt( head[5] ) );
					} catch (NumberFormatException ignored){}
					itemsPart = head[6];
				} else {
					itemsPart = head[5];
				}
			} else {
				itemsPart = head[3];
			}
			if (itemsPart.isEmpty()){
				return c;
			}
			for (String part : itemsPart.split( "," )){
				c.put( Stack.decode( part ) );
			}
			return c;
		}
	}

	/**
	 * 掉在花园地上的一堆种子：背包塞不下才落地，点一下捡走，超过 {@link #DROP_TTL_MS} 没捡就没了。
	 * <p>
	 * 计时用的是掉落时的时间戳，不靠任何后台计时器：关游戏、切屏都照走，读档时按时间戳判过期，
	 * 所以「超过 30 分钟不拾取消失」不需要后台线程，也不会因为切屏刷新而复活。
	 */
	public static class Drop {
		public int plot;              //落在哪一格（就地画在那一格上）
		public GardenPlant plant;     //种子堆（与 item 互斥）
		public GardenItem item;       //道具堆（2026-10-08 新增）
		public int count;
		public long at;               //掉下来的时间戳

		String encode(){
			if (plant != null){
				return plot + SEP + plant.id + SEP + count + SEP + at;
			}
			if (item != null){
				//5 段写法：plot|item|<道具id>|count|at（旧档 4 段 = 种子写法，兼容读）
				return plot + SEP + TAG_ITEM + SEP + item.id + SEP + count + SEP + at;
			}
			return "";
		}

		/** 解码；脏数据返回 null（不抛异常） */
		static Drop decode( String s ){
			if (s == null || s.isEmpty()){
				return null;
			}
			String[] parts = s.split( String.valueOf( SEP ) );
			try {
				Drop d = new Drop();
				d.plot = Integer.parseInt( parts[0] );
				if (d.plot < 0 || d.plot >= PLOTS){
					return null;
				}
				int idxCount, idxAt;
				if (parts.length == 5 && TAG_ITEM.equals( parts[1] )){
					d.item = GardenItem.byId( parts[2] );
					if (d.item == null){
						return null;
					}
					idxCount = 3;
					idxAt = 4;
				} else if (parts.length == 4){
					d.plant = GardenPlant.byId( parts[1] );
					if (d.plant == null){
						return null;
					}
					idxCount = 2;
					idxAt = 3;
				} else {
					return null;
				}
				d.count = Integer.parseInt( parts[idxCount] );
				d.at = Long.parseLong( parts[idxAt] );
				if (d.count <= 0){
					return null;
				}
				return d;
			} catch (NumberFormatException e){
				return null;
			}
		}
	}

	//*************************** 运行时状态 ***************************

	private static boolean inited = false;

	private static int dew = 0;
	/** 上一次「露水计时起点」的时间戳；每攒够一滴就往后推一个间隔，攒满则直接对齐到当前时间 */
	private static long dewAt = 0;
	/** 上次进花园的时刻（毫秒）；0 = 旧档还没记过（首次不惩罚）。黄金草断登停发用，见 {@link #beginVisit} */
	private static long lastVisitAt = 0;
	private static boolean tutorialSeen = false;
	/** 领悟保底计数：连着没出货的次数，出货即清零；全花园共用 */
	private static int unlockTries = 0;
	/**
	 * 掷到、但玩家还没点破露珠泡的天赋（即还没 {@link MetaProgress#unlockTalent}）。
	 * <p>
	 * 存在的唯一目的是防切屏丢失：泡泡演到一半进程被杀，回来进花园还得接着演，
	 * 不能把这次掷出来的天赋吞掉。落地时机是「点破泡泡」那一下，所以正常流程里它很快就归 null。
	 */
	private static LegendTalent pendingTalent = null;
	private static final Plot[] plots = newPlots();
	private static final Stack[] quick = new Stack[QUICK_SLOTS];
	/** 背包格：容量随「背包客」成就变化，在 {@link #ensureInitialized()} 里按当前容量开 */
	private static Stack[] bag = new Stack[0];
	/** 花园背包扩容是否已购买（全局仅一次）；true 时 {@link #bagCapacity()} 额外 +{@link #BAG_EXPAND_SLOTS} */
	private static boolean bagExpanded = false;
	/**
	 * 本档已经收过 / 已经发出去过的交易码；两种都靠它堵住第二次收。
	 * <p>
	 * 表项是「码{@link #SEP}记下时的整点」（码只用字母表内的字符，不含 {@link #SEP}），
	 * 按真实时间过期回收（见 {@link #pruneTradeCodes()}）——
	 * 不能像以前那样跨天整批清空，码现在能活 24 小时，跨天清会让同一个码第二天再收一次。
	 */
	private static final ArrayList<String> tradeCodes = new ArrayList<>();
	/**
	 * 本档专属的随机盐：种子行情按它错开，所以同一天不同玩家的价格不一样。
	 * <p>
	 * 只在第一次读档时生成一次（老档也补一个），之后固定不动——不然每次进花园价格都在跳。
	 * 0 表示「还没定」，见 {@link #ensureInitialized()}。
	 */
	private static long playerSalt = 0;
	/**
	 * 玩家名字（2026-10-11 礼物系统）：营地昵称框里设的那个，同时充当玩家 ID，随分享码一起发出去。
	 * 空串 = 没设（收方显示成「匿名旅者」；用户口径：没设名字也允许发）。
	 */
	private static String playerName = "";
	/** 送出 / 收到的礼物记录（v6），最新在最前，各上限 {@link #GIFT_LOG_MAX} 条 */
	private static final ArrayList<GiftRecord> sentRecords = new ArrayList<>();
	private static final ArrayList<GiftRecord> recvRecords = new ArrayList<>();

	//---- 反作弊（2026-10-29）：状态见 {@link #cheat()} ----
	/** 是否已判定作弊 */
	private static boolean cheat = false;
	/** 触发时记下的设备码（空 = 没触发过） */
	private static String cheatDevice = "";
	/** 触发时刻（毫秒） */
	private static long cheatTime = 0;
	/** 护符刷量触发的删档时刻（毫秒，0 = 没有待删档） */
	private static long cheatWipeAt = 0;
	/** 控制台密码连错次数 / 锁定截止时刻（毫秒，0 = 没锁） */
	private static int consoleFails = 0;
	private static long consoleLockAt = 0;
	/** 本机设备码：首次读档生成一次，之后固定 */
	private static String deviceId = "";
	/** 商店限购计数所属的日期（{@link #today()} 口径），配 {@link #bought} 一起看 */
	private static int boughtDay = 0;
	/**
	 * 今天每种种子在商店买了几颗，下标就是 {@link GardenPlant#ordinal()}。
	 * <p>
	 * 「只活一天」的数据，所以按下标存，没跟枚举名走——真要挪枚举顺序，最坏也就是当天
	 * 限购数串一天，第二天自己归零；不值得为它多一层名字解析。
	 */
	private static final int[] bought = new int[GardenPlant.values().length];
	/** 花园里的待开奖励箱 */
	private static final ArrayList<Chest> chests = new ArrayList<>();

	/**
	 * 待处理的箱子掉落物（2026-10-10 观察者怪物箱）：
	 * 开箱掷出的怪物/陷阱先在这里等玩家点击演出（花园里显示为小方框图标），处理完才移除。
	 * 存「类简名 + 花园里的位置比例」；中途退出游戏也不会丢。
	 */
	public static class PendingDrop {
		public String id;      //怪物/陷阱类简名
		public float nx, ny;   //花园里的位置比例
	}
	private static final ArrayList<PendingDrop> pendingDrops = new ArrayList<>();

	/**
	 * 一条礼物记录（2026-10-11 礼物系统）。
	 * <p>
	 * {@link #peer} 是「对方」：送出时是收件人 8 字符玩家码（公开分享为空串），收到时是送礼人名字
	 * （空串 = 匿名，展示成「匿名旅者」）。{@link #text} 是详情（如「太阳草 x3」），在写入时就按当前
	 * 语言拼好存下来，纯展示用。{@link #peer} 里不含分隔符（玩家码是字母表内的字符，没设名字就是空串）。
	 */
	public static class GiftRecord {
		public long stamp;     //记录时刻（毫秒）
		public String peer;    //对方：送出=收件人码或空串(公开)；收到=送礼人名字或空串(匿名)
		public String text;    //详情（如「太阳草 x3」）

		String encode(){
			return stamp + "|" + peer + "|" + text;
		}

		static GiftRecord decode( String s ){
			if (s == null || s.isEmpty()){
				return null;
			}
			//split 限 3 段：text 里允许出现 '|'，peer 里不会有
			String[] parts = s.split( "\\|", 3 );
			if (parts.length < 3){
				return null;
			}
			try {
				GiftRecord r = new GiftRecord();
				r.stamp = Long.parseLong( parts[0] );
				r.peer = parts[1];
				r.text = parts[2];
				return r;
			} catch (NumberFormatException e){
				return null;
			}
		}
	}
	/** 送出 / 收到记录各留多少条（超出从头裁掉，只留最新的） */
	private static final int GIFT_LOG_MAX = 50;
	/** 玩家名字的字数上限（用户口径：6 个字） */
	public static final int NAME_MAX = 6;
	/** 已开发的泥土格位图：第 i 位对应下标 {@code MUD_FROM + i}，1 = 已开发 */
	private static int mud = 0;
	/** 长草的格子位图：按地块下标置位，只有「已开发、空着」的格子会置上 */
	private static int weeds = 0;
	/** 掉在花园地上还没被捡走的种子堆 */
	private static final ArrayList<Drop> drops = new ArrayList<>();

	/** 土地改革已经白送过一块地了没（一次性） */
	private static boolean landReformDone = false;
	/** 雨天的进度：天赋雨结算到的 2 小时槽位 / 上次下雨的日期 / 本场雨起点 / 本场已发露水步数 / 待捡露珠数 */
	private static long rainSlot = 0;
	private static int rainDay = 0;
	/** 本场雨的起始时间戳（按 30 秒步进发露水用；0 = 本场雨已结束） */
	private static long rainAt = 0;
	/**
	 * 雨的绝对结束时间（v4 起；0 = 没在下雨）。
	 * <p>
	 * 天赋雨 = 5 分钟；风暴藤 / 雷雨符咒 = 3~5 小时随机；重复触发在同一结束时间上叠加时长。
	 */
	private static long rainUntil = 0;
	private static int rainGiven = 0;
	private static int rainLeft = 0;
	/** 刷新卷轴：行情重掷计数所属日期与次数（本地 0 点归零） */
	private static int shopRefreshDay = 0;
	private static int shopRefresh = 0;
	/**
	 * 护符处选中的种子：先暂存，判胜时和露水一起装进同一个箱子。
	 * 顺序上选种在前、判胜在后（护符 → 选种 → 按退出才判胜），中间只能存一道；
	 * 存成存档字段而不是内存变量——中间被杀进程也还在，重走一遍判胜照样发得出去。
	 */
	private static final ArrayList<Stack> winSeeds = new ArrayList<>();

	//*************************** 建筑区（2026-10-17）***************************

	/** 建筑区的大方格数量（2×2 四个） */
	public static final int BUILD_SLOTS = 4;
	/** 清理整片草丛、解锁建筑区所需营地金币 */
	public static final int BUILD_CLEAR_PRICE = 3000;
	/** 普通铲子铲碎草丛所需点击次数 */
	public static final int BUILD_SHOVEL_CLICKS = 40;
	/** 金铲子铲碎草丛所需点击次数 */
	public static final int BUILD_SHOVEL_CLICKS_GOLD = 15;

	private static final String BUILD_UNLOCKED_KEY = "build_unlocked";
	private static final String BUILD_CLICKS_KEY   = "build_clicks";
	private static final String BUILD_BROKEN_KEY   = "build_broken";
	private static final String BUILD_AREA_KEY     = "build_area";

	/** 建筑区是否已付费解锁（解锁后草丛才可铲） */
	private static boolean buildUnlocked = false;
	/** 已铲草丛的次数（累计；达到当前铲子所需次数即破碎） */
	private static int buildClicks = 0;
	/** 草丛是否已铲碎（破碎后露出 4 个大方格） */
	private static boolean buildBroken = false;
	/** 4 个大方格的建筑状态 */
	private static final Building[] buildArea = newBuildArea();

	//---- 建筑类型 ----
	public static final int BUILD_EMPTY    = 0;
	public static final int BUILD_DEW_TOWER = 1;
	public static final int BUILD_GOLD_MINE = 2;
	/** 土堆（B5，2026-11-03）：铲子挖营地金币，攒 5 金掷随机种子 / 商店物品 */
	public static final int BUILD_MOUND     = 3;
	/** 仓库（2026-11-03）：每级提高花园背包容量 */
	public static final int BUILD_WAREHOUSE = 4;
	/** 所有建筑统一 5 级（建造即 LV1） */
	public static final int BUILD_MAX_LEVEL = 5;

	//---- 露水塔（B2）----
	public static final int DEW_TOWER_BUILD_COST = 300;
	/** LV2..LV5 的升级价 */
	public static final int[] DEW_TOWER_UPGRADE_COST = { 150, 300, 450, 550 };
	/** 每级增加的露水上限 */
	public static final int DEW_TOWER_DEW_PER_LEVEL = 10;

	//---- 金矿场（B3）----
	public static final int GOLD_MINE_BUILD_COST = 2000;
	public static final int[] GOLD_MINE_UPGRADE_COST = { 700, 900, 1200, 2000 };
	/** LV1..LV5 的存储上限 */
	public static final int[] GOLD_MINE_STORE = { 800, 1000, 1500, 2000, 2500 };
	/** LV1..LV5 的可派遣人数 */
	public static final int[] GOLD_MINE_SLOTS = { 1, 2, 2, 3, 3 };
	/** 每只怪每小时基础产出（每级 +1；2026-11-14 基础值 4→6，全等级 +2） */
	public static final int GOLD_MINE_BASE_PER_HOUR = 6;
	/** 品质(0..4=普通/优秀/精品/史诗/传说) → 产出周期（分钟）：55/50/45/40/30 */
	public static final int[] TIER_PERIOD_MIN = { 55, 50, 45, 40, 30 };
	/** 品质 → 单次工作上限（小时）：4/5/6/7/8 */
	public static final int[] TIER_WORK_HOURS = { 4, 5, 6, 7, 8 };
	/** 休息时长（统一 12 小时） */
	public static final long WORKER_REST_MS = 12 * 60 * 60 * 1000L;
	/** 咖啡因：持续工作时长（24 小时） */
	public static final long CAFFEINE_MS = 24 * 60 * 60 * 1000L;

	//---- 土堆（B5，2026-11-03）----
	/** 土堆建造价 */
	public static final int MOUND_BUILD_COST = 750;
	/** 土堆 LV2..LV5 的升级价 */
	public static final int[] MOUND_UPGRADE_COST = { 300, 450, 650, 950 };
	/** 土堆 LV1..LV5 的每日金币上限（本地 0 点重置，口径同 {@link #today()}） */
	public static final int[] MOUND_DAILY_CAP = { 250, 300, 450, 550, 1000 };
	/** 土堆 LV1..LV5 每攒满 {@link #MOUND_ROLL_STEP} 金掷出随机种子的概率 */
	public static final float[] MOUND_SEED_CHANCE = { 0.02f, 0.03f, 0.04f, 0.05f, 0.06f };
	/** 土堆 LV1..LV5 每攒满 {@link #MOUND_ROLL_STEP} 金掷出随机商店物品的概率 */
	public static final float[] MOUND_ITEM_CHANCE = { 0.003f, 0.005f, 0.007f, 0.01f, 0.012f };
	/** 普通铲子每次点击掉落金币 */
	public static final int MOUND_CLICK_GOLD = 2;
	/** 金铲子每次点击掉落金币 */
	public static final int MOUND_CLICK_GOLD_GOLDEN = 5;
	/** 每掉落这么多金币掷一次额外掉落（种子 / 商店物品） */
	public static final int MOUND_ROLL_STEP = 5;

	//---- 仓库（2026-11-03）----
	/** 仓库建造价 */
	public static final int WAREHOUSE_BUILD_COST = 500;
	/** 仓库 LV2..LV5 的升级价 */
	public static final int[] WAREHOUSE_UPGRADE_COST = { 500, 1000, 1500, 2000 };
	/** 仓库 LV1..LV5 提供的花园背包格数（与一次性扩容叠加） */
	public static final int[] WAREHOUSE_BAG_BONUS = { 5, 10, 15, 20, 25 };

	/**
	 * 一个建筑方格的状态。
	 * type：{@link #BUILD_EMPTY}/{@link #BUILD_DEW_TOWER}/{@link #BUILD_GOLD_MINE}/{@link #BUILD_MOUND}；level 建造后 1..5。
	 */
	public static class Building {
		public int type = BUILD_EMPTY;
		public int level = 0;
		/** 金矿场：已累计、未领取的金币 */
		public int stored = 0;
		/** 金矿场：上次结算时间戳（真实 ms） */
		public long tickAt = 0;
		/** 金矿场：派遣怪数组（长度 = 该级人数；空格为 null） */
		public Worker[] workers;
		/** 金矿场：是否已用升级套件强化为金矿场（2026-11-14；等级/存金/在岗怪全保留） */
		public boolean golden = false;
		/**
		 * 金矿场：被自动卸下、仍在休息期的怪（2026-11-14）。
		 * 自动补怪会跳过名单内未到期的怪（休息到期自动移出名单）；
		 * 手动派遣不受名单限制（玩家自己决定）。
		 */
		public final java.util.ArrayList<Worker> resting = new java.util.ArrayList<>();
		/** 土堆：今日已产出金币（本地 0 点重置，见 {@link #moundDay}） */
		public int moundGold = 0;
		/** 土堆：moundGold 所属的日期戳（{@link #today()} 口径；跨日后首次挖掘清零重计） */
		public int moundDay = 0;
		/** 土堆：今天已产出过饰品的日期戳（2026-11-28：每个土堆每天最多产出 1 次饰品） */
		public int moundTrinketDay = 0;

		public boolean built(){ return type != BUILD_EMPTY; }
		public boolean isDewTower(){ return type == BUILD_DEW_TOWER; }
		public boolean isGoldMine(){ return type == BUILD_GOLD_MINE; }
		public boolean isMound(){ return type == BUILD_MOUND; }
		public boolean isWarehouse(){ return type == BUILD_WAREHOUSE; }
	}

	/** 金矿场里的派遣怪（B3）。工时/休息按时间戳现算，咖啡因改 workEndsAt。 */
	public static class Worker {
		/** 观察者怪类简名（{@code SpectatorUnlock} 口径） */
		public String cls;
		/** 品质：0..4 = 普通/优秀/精品/史诗/传说（{@link SpectatorTier} 序） */
		public int tier = 0;
		/** 本轮到点时刻；> now 即在岗 */
		public long workEndsAt = 0;
		/** 本轮休息结束时刻（到点自动开新一轮） */
		public long restEndsAt = 0;
		/**
		 * 本轮工作的起始时刻（2026-10-18 疲劳条用）。
		 * <p>
		 * 0 = 旧档没记（读档回落成「按品质标称工时反推」）；派遣 / 休息到点自动开新轮 / 咖啡因
		 * 三处都会写它，所以新档的本轮工时（含咖啡因那 24 小时）都能精确还原。
		 */
		public long workStartedAt = 0;

		public boolean working( long now ){ return workEndsAt > now; }
	}

	//*************************** 加载 / 落盘 ***************************

	/**
	 * 幂等初始化：只在首次调用时解码存档。
	 * 全新档案（meta 里没有花园键）会发放初始露水 + 露水壶 + 铲子 + 2 个种子。
	 * 必须在 MetaProgress.loadGlobal() 之后调用。
	 */
	public static void ensureInitialized(){
		if (inited){
			return;
		}
		inited = true;
		loadFrom( MetaProgress.gardenData(), false );
	}

	/**
	 * 按给定 Bundle 解码整份花园状态（<b>不含</b> inited 判定，由调用方负责）。
	 * <p>
	 * 抽出这一层是为了两个入口共用同一段解码，避免两套逻辑走偏：
	 * <ul>
	 *   <li>{@link #ensureInitialized()}：启动时读本机 meta.dat 里的花园键；</li>
	 *   <li>{@link #adoptBundle(Bundle)}：导入存档时改用外来的花园键（见 MetaProgress.mergeGlobal）。</li>
	 * </ul>
	 * 键名 / 类型 / 默认值与原实现完全一致，老档缺键的路径也不变。
	 */
	private static void loadFrom( Bundle b, boolean keepHome ){

		//家园状态嵌套在花园 Bundle 里；先解码（缺键 = 默认布局 + 全部启用）
		if (!keepHome) HomeData.loadFrom( b );

		//玩家盐：老档第一次读到这儿时补一个（新档走下面那条 persist 一起落盘）。
		//|1 只是保证非 0——0 是「还没定」的哨兵，真要落一个 0 进去，下次读档又会重新生成
		boolean newSalt = false;
		playerSalt = b.getLong( PLAYER_SALT );
		if (playerSalt == 0){
			playerSalt = new java.util.Random().nextLong() | 1L;
			newSalt = true;
		}

		//设备码（2026-10-29 反作弊）：首次读到就生成一次，之后固定；新档也走这里
		boolean newDevice = false;
		deviceId = b.contains( DEVICE_KEY ) ? b.getString( DEVICE_KEY ) : "";
		if (deviceId == null || deviceId.isEmpty()){
			deviceId = UUID.randomUUID().toString();
			b.put( DEVICE_KEY, deviceId );
			newDevice = true;
		}

		long now = System.currentTimeMillis();

		if (!b.getBoolean( INITED )){
			//全新花园：发初始物资后立刻落盘（种子不发——那是教程走完的奖励）
			dew = INITIAL_DEW;
			dewAt = now;
			bag = new Stack[bagCapacity()];
			quick[QUICK_DEW] = tool( Tool.DEW_VIAL );
			quick[QUICK_SHOVEL] = tool( Tool.SHOVEL );
			persist();
			return;
		}

		int ver = b.getInt( VER );
		dew = b.getInt( DEW );
		//旧档没有计时起点（v1 的露水是纯计数），按「从现在开始攒」处理，不倒补
		dewAt = b.contains( DEW_AT ) ? b.getLong( DEW_AT ) : now;
		if (ver < VERSION){
			migrate( ver, now );
		}
		tutorialSeen = b.getBoolean( TUTORIAL );
		//v3 之前没有这个键，缺了就是 0，不用特意迁移
		unlockTries = b.getInt( UNLOCK_TRIES );
		//掷到但还没展示的天赋：老档 / 正常档都没有这个键，byName 对脏名字也返回 null
		pendingTalent = LegendTalent.byName( b.contains( PENDING_TALENT ) ? b.getString( PENDING_TALENT ) : null );
		//交易码去重清单同理：老档没有这个键就是空的，不用迁移
		//（老档里的裸码没有时间戳，第一次清理就被当过期丢掉——那批码按旧规则早就作废了）
		if (b.contains( TRADE_USED )){
			for (String c : b.getStringArray( TRADE_USED )){
				tradeCodes.add( c );
			}
		}
		//商店限购计数：同样是新增键，老档缺了就是 0 颗、日期 0（第一次取数时自动对齐到今天）
		boughtDay = b.getInt( BOUGHT_DAY );
		if (b.contains( BOUGHT_KEY )){
			int[] saved = b.getIntArray( BOUGHT_KEY );
			for (int i = 0; i < Math.min( bought.length, saved.length ); i++){
				bought[i] = saved[i];
			}
		}
		//奖励箱 / 选种暂存：同样是新增键，老档没有就是空
		if (b.contains( CHEST_KEY )){
			for (String s : b.getStringArray( CHEST_KEY )){
				Chest c = Chest.decode( s );
				if (c != null && !c.empty()){
					chests.add( c );
				}
			}
		}
		decodeStacks( b.contains( WIN_SEED_KEY ) ? b.getStringArray( WIN_SEED_KEY ) : null, winSeeds );

		//待处理的箱子掉落物（2026-10-10）：同样是新增键，老档没有就是空；脏数据跳过
		if (b.contains( PENDING_DROPS_KEY )){
			for (String s : b.getStringArray( PENDING_DROPS_KEY )){
				if (s == null || s.isEmpty()){
					continue;
				}
				String[] parts = s.split( "\\|" );
				if (parts.length != 3 || parts[0].isEmpty()){
					continue;
				}
				try {
					PendingDrop pd = new PendingDrop();
					pd.id = parts[0];
					pd.nx = Float.parseFloat( parts[1] );
					pd.ny = Float.parseFloat( parts[2] );
					pendingDrops.add( pd );
				} catch (NumberFormatException ignored){}
			}
		}

		//花园背包扩容（2026-10-11）：纯新增键，老档缺键 = 没买过；必须赶在下面开数组之前读，
		//否则 bagCapacity() 少算那 +5，扩容买过也白买
		bagExpanded = b.getBoolean( BAG_EXPANDED_KEY );

		//礼物系统（v6）：玩家名字 + 送出/收到记录。纯新增键，老档缺键 = 没名字、无记录
		playerName = b.contains( NAME_KEY ) ? b.getString( NAME_KEY ) : "";
		loadGiftRecords( b.contains( SENT_KEY ) ? b.getStringArray( SENT_KEY ) : null, sentRecords );
		loadGiftRecords( b.contains( RECV_KEY ) ? b.getStringArray( RECV_KEY ) : null, recvRecords );

		//反作弊（2026-10-29）：纯新增键；老档缺键 = 没触发过、没设备码（下面补一个）
		cheat = b.getBoolean( CHEAT_KEY );
		cheatDevice = b.contains( CHEAT_DEV_KEY ) ? b.getString( CHEAT_DEV_KEY ) : "";
		cheatTime = b.getLong( CHEAT_TIME_KEY );
		//控制台二级密码 / 护符刷量删档时刻（2026-11-01）：纯新增键，老档缺键 = 没锁、没待删档
		cheatWipeAt = b.getLong( CHEAT_WIPE_KEY );
		consoleFails = b.getInt( CONSOLE_FAILS_KEY );
		consoleLockAt = b.getLong( CONSOLE_LOCK_KEY );

		//背包格数不能因为容量变小就截断：按「当前容量」和「存档里存了多少格」取大的那个开数组，
		//下面的读循环才丢不掉后半截道具，下次落盘也不会把它们抹掉（历史丢件的根因之一）。
		String[] savedBag = b.contains( BAG_KEY ) ? b.getStringArray( BAG_KEY ) : new String[0];
		bag = new Stack[Math.max( bagCapacity(), savedBag.length )];

		for (int i = 0; i < PLOTS; i++){
			plots[i] = new Plot();
		}
		if (b.contains( PLOTS_KEY )){
			String[] encoded = b.getStringArray( PLOTS_KEY );
			for (int i = 0; i < Math.min( PLOTS, encoded.length ); i++){
				plots[i] = decodePlot( encoded[i] );
			}
		}

		if (b.contains( QUICK_KEY )){
			String[] encoded = b.getStringArray( QUICK_KEY );
			for (int i = 0; i < Math.min( QUICK_SLOTS, encoded.length ); i++){
				quick[i] = Stack.decode( encoded[i] );
			}
			//v1 存档只有 8 格快捷栏、没有铲子条目：升级时补一把
			if (encoded.length < QUICK_SLOTS){
				quick[QUICK_SHOVEL] = tool( Tool.SHOVEL );
			}
		}

		if (savedBag.length > 0){
			//v1 存档是紧凑列表（无空格），按顺序落到前几格，语义等价
			for (int i = 0; i < Math.min( bag.length, savedBag.length ); i++){
				Stack st = Stack.decode( savedBag[i] );
				if (st != null && !st.empty()){
					bag[i] = st;
				}
			}
		}
		//读完了先把死格里的东西捞回来：上面那行放开数组长度是为了「容量变小也别截断」，
		//代价是尾部多出一截界面不画的格子，掉进去的东西玩家眼里就是凭空没了（详见 rescueDeadBagSlots）
		rescueDeadBagSlots();

		//泥土：老档没有这个键就是「两排全开发」，等于老档一点没变；新档走上面那条早退分支，mud 保持 0
		mud = b.contains( MUD_KEY ) ? (b.getInt( MUD_KEY ) & MUD_ALL ) : MUD_ALL;
		weeds = b.getInt( WEED_KEY ) & (MUD_ALL << MUD_FROM);
		//上次进花园：纯新增键，老档缺键 = 0（还没记过，首次进花园不触发断登停发）
		lastVisitAt = b.contains( LAST_VISIT_KEY ) ? b.getLong( LAST_VISIT_KEY ) : 0;

		//建筑区（2026-10-17）：纯新增键，老档缺键 = 未解锁 / 未铲 / 空格
		buildUnlocked = b.getBoolean( BUILD_UNLOCKED_KEY );
		buildClicks   = b.getInt( BUILD_CLICKS_KEY );
		buildBroken   = b.getBoolean( BUILD_BROKEN_KEY );
		if (b.contains( BUILD_AREA_KEY )){
			String[] ba = b.getStringArray( BUILD_AREA_KEY );
			for (int i = 0; i < Math.min( BUILD_SLOTS, ba.length ); i++){
				buildArea[i] = decodeBuilding( ba[i] );
			}
		}
		//仓库加成要在建筑区解码之后才算得出来；背包数组此前按旧容量开，这里补长（旧内容原样保留）
		growBagToCapacity();

		//局外天赋的进度（老档缺键 = 没解锁，保持原样）
		landReformDone = b.getBoolean( LAND_REFORM_DONE );
		rainSlot = b.getLong( RAIN_SLOT_KEY );
		rainDay = b.getInt( RAIN_DAY_KEY );
		rainAt = b.getLong( RAIN_AT_KEY );
		rainGiven = b.getInt( RAIN_GIVEN_KEY );
		rainLeft = b.getInt( RAIN_LEFT_KEY );
		//v4 起雨有独立的结束时间（支持 3~5 小时与叠加）；旧档只有 5 分钟的 rain_at，还在下则折算
		if (ver < 4){
			if (rainAt > 0 && now < rainAt + RAIN_MS){
				rainUntil = rainAt + RAIN_MS;
			} else {
				rainAt = 0;
				rainUntil = 0;
				rainGiven = 0;
			}
		} else {
			rainUntil = b.getLong( RAIN_UNTIL_KEY );
		}
		//刷新卷轴计数：纯新增键，老档缺省为 0
		shopRefreshDay = b.getInt( SHOP_REFRESH_DAY );
		shopRefresh = b.getInt( SHOP_REFRESH_KEY );
		if (b.contains( DROP_KEY )){
			for (String s : b.getStringArray( DROP_KEY )){
				Drop d = Drop.decode( s );
				if (d != null){
					drops.add( d );
				}
			}
		}

		//离线时长换草：整天换掉、零头留着继续攒（离线 3 天零 20 小时只长 6 格，那 20 小时不浪费）
		long off = b.contains( OFFLINE_MS ) ? b.getLong( OFFLINE_MS ) : 0L;
		long days = off / DAY_MS;
		if (days > 0){
			b.put( OFFLINE_MS, off - days * DAY_MS );
			growWeeds( (int)Math.min( days * WEED_PER_DAY, PLOTS ) );
		}

		//进花园就算「打理过」：超时的种子堆在这儿清掉，别留着占地方
		pruneDrops();

		//补的盐或首次生成的设备码得立刻落盘：否则重启后再次随机生成会破坏档内绑定与服务器家园身份
		if (newSalt || newDevice){
			persist();
		}

		ensureTools();

		//局外天赋的结算：土地改革补的那块地先开出来，再补算离线期间的雨
		applyLandReform();
		settleRain( now );

		//反作弊（2026-10-29）：历史记录里查到短时间大量收礼就按重档处理。
		//必须是最后一句：它会整份清空花园存档再重建，后面再跑别的结算就白算了
		checkHistoryCheat();
	}

	// HomeData also writes into garden_data (including non-home_* keys). Only transfer
	// fields owned by the garden; future HomeData fields remain local by default.
	private static final java.util.List<String> PORTABLE_KEYS = java.util.Arrays.asList(
			VER, INITED, DEW, DEW_AT, TUTORIAL, PLOTS_KEY, QUICK_KEY, BAG_KEY, BAG_EXPANDED_KEY,
			UNLOCK_TRIES, PENDING_TALENT, TRADE_USED, PLAYER_SALT, NAME_KEY, SENT_KEY, RECV_KEY,
			// device_id is also the raid owner; neither it nor its audit copy (cheat_dev) can migrate.
			CHEAT_KEY, CHEAT_TIME_KEY, CHEAT_WIPE_KEY, CONSOLE_FAILS_KEY,
			CONSOLE_LOCK_KEY, BOUGHT_DAY, BOUGHT_KEY, CHEST_KEY, WIN_SEED_KEY, PENDING_DROPS_KEY,
			MUD_KEY, WEED_KEY, DROP_KEY, LAST_VISIT_KEY, LAUNCH_AT, OFFLINE_MS, LAND_REFORM_DONE,
			RAIN_SLOT_KEY, RAIN_DAY_KEY, RAIN_AT_KEY, RAIN_GIVEN_KEY, RAIN_LEFT_KEY, RAIN_UNTIL_KEY,
			SHOP_REFRESH_DAY, SHOP_REFRESH_KEY, BUILD_UNLOCKED_KEY, BUILD_CLICKS_KEY, BUILD_BROKEN_KEY, BUILD_AREA_KEY );

	public static Bundle portableGarden( Bundle source ){
		Bundle result = new Bundle();
		result.replaceFields( source, PORTABLE_KEYS );
		return result;
	}

	/** Adopt just the portable fields. Keep the local home, even for pre-filter ZIPs. */
	public static boolean mergePortableGarden( Bundle incoming ){
		if (!isInitialized(incoming)) return false;
		Bundle local = MetaProgress.gardenData();
		if (hasProgress(portableGarden(local)) && timelineOf(incoming) <= timelineOf(local)) return false;
		// Reject invalid array shapes before changing local state.
		for (String key : new String[]{ TRADE_USED, CHEST_KEY, WIN_SEED_KEY, PENDING_DROPS_KEY,
				SENT_KEY, RECV_KEY, BAG_KEY, PLOTS_KEY, QUICK_KEY, BUILD_AREA_KEY, DROP_KEY }){
			if (incoming.contains(key) && incoming.getStringArray(key) == null) return false;
		}
		if (incoming.contains(BOUGHT_KEY) && incoming.getIntArray(BOUGHT_KEY) == null) return false;
		ensureInitialized(); // cold import: load local home and used trade codes first
		local.replaceFields( incoming, PORTABLE_KEYS );
		adoptBundle( local, true, true );
		return true;
	}

	/** 本地整份重置（含家园）；手动导入只走 mergePortableGarden。 */
	public static void adoptBundle( Bundle b ){
		adoptBundle( b, true );
	}

	/**
	 * 同上，{@code keepTradeCodes} 决定要不要保住本机的分享码去重表。
	 * <p>
	 * 导入备份时必须保住（true）：去重表是「这个码本档收过」的唯一凭据，跟着花园存档一起
	 * 被旧备份回滚 = 同一个码可以反复兑换（护符刷取漏洞的根因，2026-11-01）。
	 * 作弊删档走 false —— 那种场合本来就要整份清空。
	 */
	public static void adoptBundle( Bundle b, boolean keepTradeCodes ){
		adoptBundle( b, keepTradeCodes, false );
	}

	private static void adoptBundle( Bundle b, boolean keepTradeCodes, boolean keepHome ){
		//先去重表快照：clearRuntimeState 会把它清掉，导入后要并回来
		ArrayList<String> kept = keepTradeCodes ? new ArrayList<>( tradeCodes ) : new ArrayList<String>();
		//必须先置位：loadFrom 里的 persist() 在未初始化时会直接返回，那样这份数据就写不进去了
		inited = true;
		clearRuntimeState();
		loadFrom( b == null ? new Bundle() : b, keepHome );
		if (!kept.isEmpty()){
			for (String c : kept){
				if (!tradeCodes.contains( c )){
					tradeCodes.add( c );
				}
			}
		}
		persist();
	}

	/**
	 * 花园数据的时间线（毫秒），导入时用来判断「哪一份更新」：
	 * 优先「上次进花园」的 last_visit（persist 写入），缺省回落到启动时刻 launch_at（noteLaunch 写入）；
	 * 两者都没有 = 从没进过花园，记 0。
	 */
	public static long timelineOf( Bundle garden ){
		if (garden == null){
			return 0;
		}
		if (garden.contains( LAST_VISIT_KEY )){
			return garden.getLong( LAST_VISIT_KEY );
		}
		if (garden.contains( LAUNCH_AT )){
			return garden.getLong( LAUNCH_AT );
		}
		return 0;
	}

	/** 这份花园数据是否已经初始化过（meta 里写过 inited=true） */
	public static boolean isInitialized( Bundle garden ){
		return garden != null && !garden.isNull() && garden.getBoolean( INITED );
	}

	/**
	 * 这份花园数据里有没有「玩家挣来的」进度（导入时判断要不要采用外来那份用）。
	 * <p>
	 * 2026-10-26：只按时间线比新旧会误判 —— 新机器进过一次花园，last_visit 就是"现在"，
	 * 比任何备份都新，于是备份里的建筑解锁/地块/作物整份被丢弃。这里给「空花园」一个硬指标：
	 * 开发过地块（mud 位）、解锁过建筑区、有作物/工具/奖励箱/昵称，任一成立就算有进度。
	 */
	public static boolean hasProgress( Bundle garden ){
		if (!isInitialized( garden )){
			return false;
		}
		//家园配置也算玩家进度（2026-11-18）：只改过药水白名单、没种过地的存档不能被当成空花园
		if (HomeData.hasProgress( garden )) return true;
		if ((garden.getInt( MUD_KEY ) & MUD_ALL) != 0) return true;
		if (garden.getBoolean( BUILD_UNLOCKED_KEY )) return true;
		if (garden.contains( NAME_KEY ) && garden.getString( NAME_KEY ) != null
				&& !garden.getString( NAME_KEY ).isEmpty()) return true;
		//种植中 / 有奖励箱：这两个键存的是编码数组，非空即算。
		//背包与快捷栏刻意不看：新花园一开局就发铲子/露水壶/初始种子，永远非空。
		for (String key : new String[]{ PLOTS_KEY, CHEST_KEY }){
			if (garden.contains( key )){
				String[] arr = garden.getStringArray( key );
				if (arr != null){
					for (String s : arr){
						if (s != null && !s.isEmpty()) return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * 清空全部运行时容器与标量，让 {@link #loadFrom} 能在一张白纸上重新解码（导入用）。
	 * <p>
	 * 只碰内存态，不碰 Bundle；{@code inited} 由 {@link #adoptBundle} 自己管，这里不动。
	 */
	private static void clearRuntimeState(){
		dew = 0;
		dewAt = 0;
		lastVisitAt = 0;
		tutorialSeen = false;
		unlockTries = 0;
		pendingTalent = null;
		playerSalt = 0;
		playerName = "";
		bagExpanded = false;
		boughtDay = 0;
		mud = 0;
		weeds = 0;
		landReformDone = false;
		rainSlot = 0;
		rainDay = 0;
		rainAt = 0;
		rainUntil = 0;
		rainGiven = 0;
		rainLeft = 0;
		shopRefreshDay = 0;
		shopRefresh = 0;
		buildUnlocked = false;
		buildClicks = 0;
		buildBroken = false;

		bag = new Stack[0];
		for (int i = 0; i < PLOTS; i++){
			plots[i] = new Plot();
		}
		for (int i = 0; i < QUICK_SLOTS; i++){
			quick[i] = null;
		}
		for (int i = 0; i < bought.length; i++){
			bought[i] = 0;
		}
		for (int i = 0; i < BUILD_SLOTS; i++){
			buildArea[i] = new Building();
		}
		tradeCodes.clear();
		chests.clear();
		pendingDrops.clear();
		drops.clear();
		winSeeds.clear();
		sentRecords.clear();
		recvRecords.clear();
	}

	private static void persist(){
		//没初始化就落盘会写下 INITED=true 的半成品（比如通关时玩家从没进过花园），直接从根上堵掉
		if (!inited){
			return;
		}
		//落盘的 (dew, dewAt) 必须自洽：先结清累积，免得存下一个旧起点下次读档重复算一遍
		settleDew( System.currentTimeMillis() );

		Bundle b = MetaProgress.gardenData();
		b.put( INITED, true );
		b.put( VER, VERSION );
		b.put( DEW, dew );
		b.put( DEW_AT, dewAt );
		b.put( TUTORIAL, tutorialSeen );
		b.put( UNLOCK_TRIES, unlockTries );
		b.put( PENDING_TALENT, pendingTalent == null ? "" : pendingTalent.name() );
		b.put( TRADE_USED, tradeCodes.toArray( new String[0] ) );
		b.put( PLAYER_SALT, playerSalt );
		b.put( BOUGHT_DAY, boughtDay );
		b.put( BOUGHT_KEY, bought );

		String[] ch = new String[chests.size()];
		for (int i = 0; i < chests.size(); i++){
			ch[i] = chests.get( i ).encode();
		}
		b.put( CHEST_KEY, ch );
		b.put( WIN_SEED_KEY, encodeStacks( winSeeds ) );

		//待处理的箱子掉落物（2026-10-10）："简名|nx|ny"
		String[] pdArr = new String[pendingDrops.size()];
		for (int i = 0; i < pendingDrops.size(); i++){
			PendingDrop pd = pendingDrops.get( i );
			pdArr[i] = pd.id + "|" + pd.nx + "|" + pd.ny;
		}
		b.put( PENDING_DROPS_KEY, pdArr );

		//泥土开发 / 长草 / 地上掉的种子堆。刻意不碰 LAUNCH_AT 和 OFFLINE_MS：那两个键是启动时
		//直接落 Bundle 的（见 noteLaunch），这一层没有对应的内存字段，写回去反而会拿旧值盖掉新的。
		b.put( MUD_KEY, mud );
		b.put( WEED_KEY, weeds );
		b.put( LAST_VISIT_KEY, lastVisitAt );

		//建筑区（2026-10-17）
		b.put( BUILD_UNLOCKED_KEY, buildUnlocked );
		b.put( BUILD_CLICKS_KEY, buildClicks );
		b.put( BUILD_BROKEN_KEY, buildBroken );
		String[] ba = new String[BUILD_SLOTS];
		for (int i = 0; i < BUILD_SLOTS; i++){
			ba[i] = encodeBuilding( buildArea[i] );
		}
		b.put( BUILD_AREA_KEY, ba );
		String[] dr = new String[drops.size()];
		for (int i = 0; i < drops.size(); i++){
			dr[i] = drops.get( i ).encode();
		}
		b.put( DROP_KEY, dr );

		//局外天赋的进度
		b.put( LAND_REFORM_DONE, landReformDone );
		b.put( RAIN_SLOT_KEY, rainSlot );
		b.put( RAIN_DAY_KEY, rainDay );
		b.put( RAIN_AT_KEY, rainAt );
		b.put( RAIN_GIVEN_KEY, rainGiven );
		b.put( RAIN_LEFT_KEY, rainLeft );
		b.put( RAIN_UNTIL_KEY, rainUntil );
		b.put( SHOP_REFRESH_DAY, shopRefreshDay );
		b.put( SHOP_REFRESH_KEY, shopRefresh );
		//反作弊状态与设备码（2026-10-29）
		b.put( CHEAT_KEY, cheat );
		b.put( CHEAT_DEV_KEY, cheatDevice );
		b.put( CHEAT_TIME_KEY, cheatTime );
		b.put( CHEAT_WIPE_KEY, cheatWipeAt );
		b.put( CONSOLE_FAILS_KEY, consoleFails );
		b.put( CONSOLE_LOCK_KEY, consoleLockAt );
		b.put( DEVICE_KEY, deviceId );

		String[] p = new String[PLOTS];
		for (int i = 0; i < PLOTS; i++){
			p[i] = encodePlot( plots[i] );
		}
		b.put( PLOTS_KEY, p );

		String[] q = new String[QUICK_SLOTS];
		for (int i = 0; i < QUICK_SLOTS; i++){
			q[i] = quick[i] == null ? "" : quick[i].encode();
		}
		b.put( QUICK_KEY, q );

		String[] g = new String[bag.length];
		for (int i = 0; i < bag.length; i++){
			g[i] = bag[i] == null ? "" : bag[i].encode();
		}
		b.put( BAG_KEY, g );

		b.put( BAG_EXPANDED_KEY, bagExpanded );

		//礼物系统（v6）：玩家名字 + 送出/收到记录
		b.put( NAME_KEY, playerName );
		b.put( SENT_KEY, encodeGiftRecords( sentRecords ) );
		b.put( RECV_KEY, encodeGiftRecords( recvRecords ) );

		//家园系统（v7）：建筑、配置白名单、相机位置
		HomeData.persistTo( b );

		MetaProgress.markGardenDataDirty();
	}

	/**
	 * 立即落盘：{@link #persist()} 只置脏，这里再强制写 meta.dat。
	 * 供家园配置确认、离开家园等需要「马上生效」的场合使用。
	 */
	public static void saveNow(){
		persist();
		MetaProgress.saveGlobal( true );
	}

	//*************************** 局外专属天赋（基础培养基 / 土地改革 / 雨天）***************************

	/** 基础培养基：花园里所有作物的成长倍率；没解锁就是 1（原速） */
	public static float growthFactor(){
		return MetaProgress.isTalentUnlocked( LegendTalent.BASIC_MEDIUM.name() ) ? MEDIUM_GROWTH_BOOST : 1f;
	}

	/**
	 * 土地改革：解锁后白送一块地，<b>一次性</b>。
	 * 送过 / 压根没解锁都返回 false；地已经全开完了也顺手标记成「送过」，免得每次进花园白扫一遍。
	 */
	public static boolean applyLandReform(){
		if (landReformDone || !MetaProgress.isTalentUnlocked( LegendTalent.LAND_REFORM.name() )){
			return false;
		}
		for (int i = MUD_FROM; i < PLOTS; i++){
			if (developed( i )){
				continue;
			}
			mud |= 1 << (i - MUD_FROM);
			weeds &= ~(1 << i);
			landReformDone = true;
			persist();
			return true;
		}
		landReformDone = true;
		persist();
		return false;
	}

	/**
	 * 雨天结算（每帧可调，幂等）：
	 * <ul>
	 *   <li>雨中的露水：每 30 秒 +1（雨停即止）——天赋雨 / 风暴藤 / 雷雨符咒 共用；</li>
	 *   <li>天赋「雨天」的 2 小时槽位掷（每天至多一场 5 分钟的雨，仅解锁后）。</li>
	 * </ul>
	 * 整场雨都落在离线期间的话，按原口径只在花园地上留 2~5 颗露珠（{@link #rainLeft()}），
	 * 进花园才提示「昨天下雨了」，点一颗 +2 露水。
	 */
	public static void settleRain( long now ){

		boolean dirty = false;

		//雨中的露水：每 30 秒 1 滴，雨停就不再涨
		if (rainUntil > 0){
			long until = Math.min( now, rainUntil );
			int steps = (int)((until - rainAt) / RAIN_DEW_MS);
			if (steps > rainGiven){
				int gain = steps - rainGiven;
				rainGiven = steps;
				//addDew 自己会落盘，这里不用再管 dirty
				addDew( gain );
				return;
			}
			if (now >= rainUntil){
				rainAt = 0;
				rainUntil = 0;
				rainGiven = 0;
				dirty = true;
			}
		}

		//天赋雨：每跨过一个 2 小时槽位掷一次 25%，一天至多一场
		if (MetaProgress.isTalentUnlocked( LegendTalent.RAINY_DAY.name() )){
			long slot = now / RAIN_SLOT_MS;
			if (rainSlot <= 0){
				//槽位 0 = 第一次跑：锚点定在当下，不追溯以前的槽（否则老档一进来就白掷十几把）
				rainSlot = slot;
				persist();
				return;
			}
			//跨过的槽位逐个掷。离线很久时隔了好几天，这里只能按「今天」判重，
			//所以最多补出一场雨 + 一颗「昨天下雨了」的提示，不会一次补出一串雨。
			while (rainSlot < slot){
				rainSlot++;
				if (today() != rainDay && Random.Float() < RAIN_CHANCE){
					rainDay = today();
					startRain( rainSlot * RAIN_SLOT_MS, RAIN_MS, now );
					dirty = true;
				}
			}
		}

		if (dirty){
			persist();
		}
	}

	/**
	 * 触发一场由道具 / 种子带来的雨（风暴藤、雷雨符咒）：时长 3~5 小时随机。
	 * <p>
	 * 不需要「雨天」天赋；已在雨中则时长叠加。返回本次添加的时长（毫秒），供提示文案用。
	 */
	public static long summonRain(){
		long hours = RAIN_HOURS_MIN + Random.Int( RAIN_HOURS_MAX - RAIN_HOURS_MIN + 1 );
		long duration = hours * 60 * 60 * 1000L;
		long now = System.currentTimeMillis();
		startRain( now, duration, now );
		persist();
		return duration;
	}

	/**
	 * 开一场雨：瞬间把所有已种作物浇满，并记录起止时间。
	 * <p>
	 * {@code startAt} 早于 now 时（天赋雨补结算）走离线口径；已在雨中则在同一结束时间上叠加时长。
	 */
	private static void startRain( long startAt, long durationMs, long now ){
		for (int i = 0; i < PLOTS; i++){
			if (plots[i].planted()){
				plots[i].waterCount = WATER_MAX;
			}
		}
		if (now < rainUntil){
			//已在雨中：叠加时长（不重置已发露水步数）
			rainUntil += durationMs;
			return;
		}
		if (now >= startAt + durationMs){
			//整场雨都下在离线期间：不留雨幕，只留几颗露珠
			rainAt = 0;
			rainUntil = 0;
			rainGiven = 0;
			rainLeft = Random.Int( RAIN_DROP_MIN, RAIN_DROP_MAX + 1 );
		} else {
			rainAt = startAt;
			rainUntil = startAt + durationMs;
			rainGiven = 0;
		}
	}

	/** 现在正在下雨吗（雨幕动画和顶栏提示用） */
	public static boolean raining(){
		return rainUntil > System.currentTimeMillis();
	}

	/** 雨的剩余时长（毫秒）；没下雨返回 0（顶部实时倒计时用） */
	public static long rainRemainingMs(){
		long now = System.currentTimeMillis();
		return rainUntil > now ? rainUntil - now : 0;
	}

	/** 离线雨留在花园地上的露珠还有几颗；> 0 时进花园提示「昨天下雨了」 */
	public static int rainLeft(){
		return rainLeft;
	}

	/** 捡一颗雨露珠：+2 露水；没得捡返回 false */
	public static boolean pickRainDew(){
		if (rainLeft <= 0){
			return false;
		}
		rainLeft--;
		persist();
		addDew( RAIN_DROP_DEW );
		return true;
	}

	//*************************** 露水 ***************************

	/**
	 * 露水自然恢复：每 {@link #DEW_INTERVAL_MS} 攒 1 点，攒满 {@link #dewMax()} 为止。
	 * <p>
	 * 和植物成长同一套做法——只记时间戳，读的时候现算，所以关掉游戏的那段时间照常攒。
	 * <b>分工</b>：{@link #dewNow()} 纯读不改状态（界面每帧都会调它）；
	 * {@link #settleDew} 把累积量并进 {@link #dew} 并推进 {@link #dewAt}，
	 * 只在真正要动露水数值（花钱 / 落盘）之前调用。
	 */
	public static int dew(){
		return dewNow();
	}

	/** 露水上限 = 基础 {@link #DEW_MAX}(40) + 露水塔加成（多座累加，每级 {@link #DEW_TOWER_DEW_PER_LEVEL}）。 */
	public static int dewMax(){
		return DEW_MAX + dewTowerBonus();
	}

	/** 距离下一滴露水还有多少毫秒；已满返回 -1 */
	public static long nextDewIn(){
		if (dewNow() >= dewMax()){
			return -1;
		}
		long elapsed = (System.currentTimeMillis() - dewAt) % DEW_INTERVAL_MS;
		return DEW_INTERVAL_MS - elapsed;
	}

	/** 加露水（<=0 忽略）；返回是否真的变了 */
	public static boolean addDew( int amount ){
		if (amount <= 0){
			return false;
		}
		settleDew( System.currentTimeMillis() );
		if (dew >= dewMax()){
			return false;
		}
		dew = Math.min( dewMax(), dew + amount );
		persist();
		return true;
	}

	/** 直接补满（通关结算用） */
	public static void fillDew(){
		//通关时玩家可能压根没进过花园，先保证存档已经建好，否则这滴露水会白补
		ensureInitialized();
		settleDew( System.currentTimeMillis() );
		dew = dewMax();
		dewAt = System.currentTimeMillis();
		persist();
	}

	public static boolean canWater(){
		return dewNow() >= WATER_COST;
	}

	/** 当前实际露水（含还没并进 {@link #dew} 的累积量）；纯读 */
	private static int dewNow(){
		if (dew >= dewMax() || dewAt <= 0){
			return dew;
		}
		long n = (System.currentTimeMillis() - dewAt) / DEW_INTERVAL_MS;
		if (n <= 0){
			return dew;
		}
		return (int)Math.min( dewMax(), dew + n );
	}

	/** 把累积量并进 dew、推进 dewAt；攒满就对齐到当前时间，不计溢出 */
	private static void settleDew( long now ){
		if (dewAt <= 0 || dew >= dewMax()){
			dewAt = now;
			return;
		}
		long n = (now - dewAt) / DEW_INTERVAL_MS;
		if (n <= 0){
			return;
		}
		dew = (int)Math.min( dewMax(), dew + n );
		dewAt = dew >= dewMax() ? now : dewAt + n * DEW_INTERVAL_MS;
	}

	//*************************** 每日行情 ***************************

	/**
	 * 花园的「今天」：本地日期的 年×1000 + 当年第几天。同一天恒定，本地 0 点换日。
	 * <p>
	 * 商店价浮动和交易码的有效期都用这一个口径，两边不会各算各的。
	 */
	public static int today(){
		Calendar c = GregorianCalendar.getInstance();
		return c.get( Calendar.YEAR ) * 1000 + c.get( Calendar.DAY_OF_YEAR );
	}

	/**
	 * 精灵之树每日解锁（2026-10-29）：有成熟 ELF_TREE 时，每天从未解锁的
	 * 超*三件中随机解锁 1 件；树首次成熟且尚未有任何树解锁饰品时，
	 * 额外一次性发放 5 个随机花园种子并解锁专属事件房。由 GardenScene.create() 调用。
	 */
	public static void processElfTreeDaily(){
		if (!inited) return;
		long now = System.currentTimeMillis();
		boolean mature = false;
		for (Plot p : plots){
			if (p.plant == GardenPlant.ELFTREE && p.planted() && progress(p, now) >= 1f){
				mature = true;
				break;
			}
		}
		if (!mature) return;

		//树首次成熟且没有任何树解锁饰品：发 5 个随机花园种子 + 解锁专属事件房。
		//放在「当日已解锁」判断之前，避免当天先因别的成熟树解锁后漏发这一份奖励。
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.treeUnlockedCount() == 0
				&& MetaProgress.tryUnlockElfTreeEvent()){
			GardenPlant[] pool = GardenPlant.values();
			for (int i = 0; i < 5; i++){
				GardenPlant seed;
				do {
					seed = pool[Random.Int( pool.length )];
				} while (seed == GardenPlant.ELFTREE || seed == GardenPlant.GOLDENLOTUS);
				grantSeed( seed, 1 );
			}
		}

		long day = today();
		if (MetaProgress.treeSuperLastUnlockDay() >= day) return;
		Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinket> c =
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.unlockOneFromTree();
		if (c != null){
			MetaProgress.setTreeSuperLastUnlockDay(day);
			persist();
		}
	}

	/**
	 * 本档的「玩家码」：8 个字符，给对方看，对方才发得过来专属交易码（见 {@code SeedTrade#recipient}）。
	 * 由 {@link #playerSalt} 派生，所以同一档恒定，删档重来才会变。
	 */
	public static String playerCode(){
		return SeedTrade.playerCode( playerSalt );
	}

	//*************************** 礼物系统（2026-10-11）***************************

	/**
	 * 玩家名字（昵称）：营地昵称框里设的那个，同时充当玩家 ID，随所有分享码一起发出去。
	 * 空串 = 没设（用户口径：没设名字也允许发，收方显示成「匿名旅者」）。
	 */
	public static String playerName(){
		ensureInitialized();
		return playerName;
	}

	/** 本机设备码（家园进攻系统的服务器身份；重装/换机会变，已接受）。 */
	public static String deviceId(){
		ensureInitialized();
		return deviceId == null ? "" : deviceId;
	}

	/** 设置玩家名字：去掉分隔符/控制字符，限 {@link #NAME_MAX} 个字后落盘 */
	public static void setPlayerName( String name ){
		ensureInitialized();
		playerName = sanitizeName( name );
		persist();
	}

	/** 规范化名字：先 trim，再逐「字」（码点）取，丢掉 {@code '|'} 与控制字符，最多 {@link #NAME_MAX} 个字 */
	private static String sanitizeName( String name ){
		if (name == null){
			return "";
		}
		String src = name.trim();
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (int i = 0; i < src.length() && count < NAME_MAX; ){
			int cp = src.codePointAt( i );
			i += Character.charCount( cp );
			if (cp == '|' || Character.isISOControl( cp )){
				continue;
			}
			sb.appendCodePoint( cp );
			count++;
		}
		return sb.toString();
	}

	/**
	 * 记一条「我送出去的」：{@code peer} 是收件人 8 字符玩家码，公开分享传空串；
	 * {@code text} 是详情（如「太阳草 x3」），由调用方按当前语言拼好。最新在最前，超出上限从头裁掉。
	 */
	public static void addSentRecord( String peer, String text ){
		addGiftRecord( sentRecords, peer, text );
	}

	/**
	 * 记一条「我收到的礼物」：{@code peer} 是送礼人名字（空串 = 匿名）；
	 * {@code text} 是详情（如「太阳草 x3」）。最新在最前，超出上限从头裁掉。
	 */
	public static void addRecvRecord( String peer, String text ){
		addGiftRecord( recvRecords, peer, text );
		//反作弊（2026-10-29）：收一笔立刻算一遍，24 小时内累积超过阈值就判作弊。
		//放在这里而不是各个导入入口：种子码 / 道具码 / 箱子码三条路都走这个方法，一处管住三条
		checkGiftCheat();
	}

	//*************************** 反作弊（2026-10-29 礼物刷量）***************************

	/**
	 * 是否已判定作弊。为 true 时：种植的植物已清除、土地显示为红、商人隐藏、土地无法种植、
	 * 主界面只留「营地」；在礼物系统导入处输入 {@link #CHEAT_UNLOCK_CODE} 才能解除。
	 */
	public static boolean cheat(){
		ensureInitialized();
		return cheat;
	}

	/** 触发时记下的设备码（空 = 没触发过） */
	public static String cheatDevice(){
		ensureInitialized();
		return cheatDevice;
	}

	/**
	 * 最近 24 小时内收到的种子/道具总数（露水不算）：每一条记录当窗口起点各算一遍，取最大。
	 * <p>
	 * 不调 {@code ensureInitialized()}：两个调用点（收礼后 / 读档末尾）都已经在初始化过的状态下。
	 */
	public static int giftBurstCount(){
		int best = 0;
		for (int i = 0; i < recvRecords.size(); i++){
			long from = recvRecords.get(i).stamp;
			int sum = 0;
			//记录是最新在最前：从 i 往后都是更早的，越过 24 小时就断
			for (int j = i; j < recvRecords.size(); j++){
				GiftRecord r = recvRecords.get(j);
				if (from - r.stamp > CHEAT_WINDOW) break;
				sum += countIn( r.text );
			}
			best = Math.max( best, sum );
		}
		return best;
	}

	/** 礼物详情里种子/道具的「×N」合计（中文 × / 英文 x 都认；解析不出就是 0）。露水那一段不计数 */
	private static int countIn( String text ){
		if (text == null) return 0;
		Matcher m = COUNT_RE.matcher( text );
		int sum = 0;
		while (m.find()){
			if (DEW_RE.matcher( m.group(1) ).find()) continue;   //露水不算进 70 的口径
			try {
				sum += Integer.parseInt( m.group(2) );
			} catch (NumberFormatException ignored){}
		}
		return sum;
	}

	/** 收礼后算一次：越线就走第一档惩罚，返回当前是否作弊 */
	public static boolean checkGiftCheat(){
		if (!cheat && giftBurstCount() > CHEAT_LIMIT){
			applyCheat();
		}
		return cheat;
	}

	/**
	 * 护符刷量（玩家口径 2026-11-01）：10 分钟内获得超过 15 个（导入的不算）就触发反作弊。
	 * 和礼物刷量共用第一档惩罚，但多一道宽限：{@link #CHEAT_WIPE_MS} 内没输入解除指令就彻底删档。
	 * @return 当前是否作弊
	 */
	public static boolean checkCharmCheat(){
		ensureInitialized();   //触发时要能落盘（未初始化时 persist 直接返回，作弊标记会丢）
		if (!cheat && MetaProgress.charmBurstCount() > MetaProgress.CHARM_BURST_LIMIT){
			applyCharmCheat();
		}
		return cheat;
	}

	/** 护符刷量触发：第一档惩罚 + 记下 1 小时后的删档时刻 */
	private static void applyCharmCheat(){
		applyCheat();
		cheatWipeAt = cheatTime + CHEAT_WIPE_MS;
		persist();
		MetaProgress.saveGlobal( true );
	}

	/**
	 * 待删档检查（护符刷量专用）：离触发满 1 小时还没解除 → 彻底删档。
	 * <p>
	 * 调用点：读档末尾（{@link #checkHistoryCheat()}）和标题页创建时。计时靠系统时钟，
	 * 程序没开也照走，下次启动补算。
	 * @return 本次是否执行了删档
	 */
	public static boolean checkPendingWipe(){
		ensureInitialized();
		if (!cheat || cheatWipeAt <= 0 || System.currentTimeMillis() < cheatWipeAt){
			return false;
		}
		wipeAllForCheat();
		return true;
	}

	/**
	 * 彻底删档（玩家口径 2026-11-01）：
	 * ① 删掉全部主存档槽（游戏内进度）；② 花园整份清空并强制清掉分享码去重表（新花园）；
	 * ③ 局外数据清零（护符 / 营地金币 / 全部解锁 / 商店）。
	 */
	private static void wipeAllForCheat(){
		//① 删主存档槽：只碰 game1..gameN，观察者 的独立目录不动
		for (int slot = 1; slot <= GamesInProgress.MAX_SLOTS; slot++){
			if (GamesInProgress.gameExists( slot )){
				FileUtils.deleteDir( GamesInProgress.gameFolder( slot ) );
				GamesInProgress.setUnknown( slot );
			}
		}
		//② 花园整份清空：adoptBundle 走「全新花园」那条路；去重表这次也一并清掉
		cheatWipeAt = 0;
		adoptBundle( new Bundle(), false );
		//③ 局外数据：护符、营地金币、解锁、商店一起归零
		MetaProgress.wipeAllForCheat();
	}

	/** 解锁：码对上就解除作弊（植物/土地/商人恢复，数据不返还），返回是否解除 */
	public static boolean unlockCheat( String code ){
		ensureInitialized();
		if (!cheat || code == null || !code.trim().equalsIgnoreCase( CHEAT_UNLOCK_CODE )){
			return false;
		}
		cheat = false;
		cheatWipeAt = 0;   //解除即取消待删档
		persist();
		MetaProgress.saveGlobal( true );
		return true;
	}

	//---- 花园控制台二级密码（玩家口径 2026-11-01）----

	/** 控制台密码还锁着多久（毫秒）；0 = 没锁，可以输 */
	public static long consoleLockLeft(){
		ensureInitialized();
		long left = consoleLockAt - System.currentTimeMillis();
		return left > 0 ? left : 0;
	}

	/** 密码输错一次：满 {@link #CONSOLE_MAX_FAILS} 次就锁 {@link #CONSOLE_LOCK_MS} */
	public static void consoleWrongPassword(){
		ensureInitialized();
		consoleFails++;
		if (consoleFails >= CONSOLE_MAX_FAILS){
			consoleFails = 0;
			consoleLockAt = System.currentTimeMillis() + CONSOLE_LOCK_MS;
		}
		persist();
	}

	/** 密码输对：清掉连错计数与锁定，并记录"本进程已输对"（本次游戏启动内不再要求输入） */
	public static void consolePasswordOk(){
		ensureInitialized();
		consoleFails = 0;
		consoleLockAt = 0;
		consoleSessionOk = true;
		persist();
	}

	/**
	 * 控制台密码会话免输标记（2026-11-05 玩家口径）：
	 * 输对一次后，本次游戏启动（进程生命周期）内再开控制台不再弹密码框；
	 * 纯内存静态量、不落盘——重启游戏自动回到"需要输密码"状态。
	 */
	private static boolean consoleSessionOk = false;

	/** 本进程内密码是否已经输对过（true = 直接放行控制台） */
	public static boolean consoleSessionOk(){
		return consoleSessionOk;
	}

	/**
	 * 第一档惩罚：清掉所有已种植物（含怪物种子）、清空背包与快捷栏里的种子/道具（工具留着）、
	 * 地上的掉落与护符选种一并清掉，然后土地变红、商人隐藏、禁止种植。
	 */
	private static void applyCheat(){
		if (cheat) return;
		cheat = true;
		cheatDevice = deviceId;
		cheatTime = System.currentTimeMillis();
		for (int i = 0; i < PLOTS; i++){
			plots[i].clear();
		}
		for (int i = 0; i < bag.length; i++){
			bag[i] = null;
		}
		for (int i = 0; i < QUICK_SLOTS; i++){
			if (quick[i] != null && !quick[i].isTool()){
				quick[i] = null;
			}
		}
		drops.clear();
		winSeeds.clear();
		persist();
		MetaProgress.saveGlobal( true );
	}

	/**
	 * 历史档判定（读档时跑一次）：礼物记录里只要有「24 小时内收到 > 70」的一段就算作弊，
	 * 并按重档处理 —— 第一档惩罚之外，整份花园存档清掉（给回新花园的初始物资）、
	 * 全部解锁回滚、商店还原、营地金币清零。
	 */
	private static void checkHistoryCheat(){
		//护符刷量（2026-11-01）：历史流水里只要存在「10 分钟内 > 15 个」的窗口（导入的不算）就触发，
		//和当场触发同一档（第一档 + 1 小时删档宽限），不是礼物那条立刻重档
		checkCharmCheat();
		//待删档到点（上次触发后满 1 小时还没解除）：直接彻底删档，后面什么都不用算了
		if (checkPendingWipe()){
			return;
		}
		if (cheat || giftBurstCount() <= CHEAT_LIMIT){
			return;
		}
		applyCheat();
		//整份花园存档清掉：adoptBundle 走「全新花园」那条路，发回初始露水 + 露水壶 + 铲子。
		//它会顺手重新生成设备码（空 Bundle 里没有这个键），所以先存后还，设备码不能换
		String dev = deviceId;
		adoptBundle( new Bundle() );
		deviceId = dev;
		persist();
		MetaProgress.resetCheatProgress();
	}

	/** 送出的礼物记录（最新在最前）：只读用途，界面直接遍历 */
	public static ArrayList<GiftRecord> sentRecords(){
		ensureInitialized();
		return sentRecords;
	}

	/** 收到的礼物记录（最新在最前）：只读用途，界面直接遍历 */
	public static ArrayList<GiftRecord> recvRecords(){
		ensureInitialized();
		return recvRecords;
	}

	private static void addGiftRecord( ArrayList<GiftRecord> list, String peer, String text ){
		ensureInitialized();
		GiftRecord r = new GiftRecord();
		r.stamp = System.currentTimeMillis();
		r.peer = peer == null ? "" : peer;
		r.text = text == null ? "" : text;
		list.add( 0, r );
		while (list.size() > GIFT_LOG_MAX){
			list.remove( list.size() - 1 );
		}
		persist();
	}

	private static void loadGiftRecords( String[] saved, ArrayList<GiftRecord> out ){
		if (saved == null){
			return;
		}
		for (String s : saved){
			GiftRecord r = GiftRecord.decode( s );
			if (r != null){
				out.add( r );
			}
		}
	}

	private static String[] encodeGiftRecords( ArrayList<GiftRecord> list ){
		String[] arr = new String[list.size()];
		for (int i = 0; i < list.size(); i++){
			arr[i] = list.get( i ).encode();
		}
		return arr;
	}

	/**
	 * 某一种种子今天的行情系数：0.5~1.5。
	 * <p>
	 * 由「种子 + 日期 + 本档玩家盐」推出来，不存档也稳定——同一天里重进花园、重开 App
	 * 都是同一个价，过了本地 0 点自动换一批，而不同玩家的同一批价格互不相同。
	 * <p>
	 * 种子<b>必须先打散再喂给 Random</b>：{@code java.util.Random} 是 48 位线性同余，
	 * 种子只差 1 时第一次 {@code nextFloat()} 只差 93/2^24 ≈ 0.0006%，12 种种子又正好是连号下标，
	 * 于是挤在同一个数上（实测 2026-10-07 十二种全是 0.807，跨 0 回绕的日子会分成两簇，
	 * 看着就是「价格几乎不波动、每种都差不多」）。乘一个黄金比例大奇数把相邻下标拆到高位去，
	 * 「可复现」这一点不变，还是同一个数推同一个价。
	 * <p>
	 * 玩家盐<b>在乘完之后才异或</b>：打散那一步管的是「同一档里 12 种别挤在一起」，
	 * 盐管的是「同一档别跟别人一样」，两件事互不干扰。
	 */
	public static float priceFactor( GardenPlant p ){
		pruneShopRefresh();
		long seed = (((today() * 100L + shopRefresh) * 1000L + p.ordinal()) * 0x9E3779B97F4A7C15L) ^ playerSalt;
		return 0.5f + new java.util.Random( seed ).nextFloat();
	}

	/** 刷新卷轴：跨天（昨天刷的次数今天重新算）就把计数清零 */
	private static void pruneShopRefresh(){
		int t = today();
		if (shopRefreshDay != t){
			shopRefreshDay = t;
			shopRefresh = 0;
		}
	}

	/**
	 * 刷新卷轴效果：立刻重掷当日行情价格（{@link #shopRefresh} 参与 {@link #priceFactor} 的种子）。
	 * <p>
	 * <b>不</b>重置每日限购（bought 数组不动），也不影响交易码里已经写死的报价。
	 */
	public static void refreshShop(){
		pruneShopRefresh();
		shopRefresh++;
		persist();
	}

	/** 商店今天卖给玩家的价：基础售价 × 当天系数（下限 1，别出现 0 元） */
	public static int todayPrice( GardenPlant p ){
		return Math.max( 1, Math.round( p.seedPrice() * priceFactor( p ) ) );
	}

	//*************************** 交易码去重 ***************************

	/**
	 * 这个交易码本档收过了吗？——「一个码只能收一次」就靠这里。
	 * <p>
	 * 清单里的码按真实时间过期（发码后 {@code SeedTrade.LIFE_HOURS} 小时），不是「跨天清空」：
	 * 码现在能活 24 小时，要是还在本地 0 点整批清掉，23:00 用过的码第二天 00:10 就能再收一次。
	 */
	public static boolean tradeCodeUsed( String code ){
		pruneTradeCodes();
		return findTradeCode( code ) >= 0;
	}

	/**
	 * 把码记进本档去重表，从此这个码本档不能再收。
	 * <p>
	 * 收下入包之后调一次（背包满没收下就别调，那种情况码还得留着）；
	 * 发码时也调一次——生成即作废，否则自己发出去的码能原样导回来，一份变两份。
	 */
	public static void markTradeCodeUsed( String code ){
		pruneTradeCodes();
		if (findTradeCode( code ) < 0){
			tradeCodes.add( code + SEP + SeedTrade.nowHour() );
			persist();
		}
	}

	/** 在表里找这个码，返回下标；没有返回 -1（表项是「码 + {@link #SEP} + 记下时的整点」） */
	private static int findTradeCode( String code ){
		for (int i = 0; i < tradeCodes.size(); i++){
			if (tradeCodes.get( i ).startsWith( code + SEP )){
				return i;
			}
		}
		return -1;
	}

	/**
	 * 把已经不可能再用上的表项删掉：码本身过期了就没人能再拿它来对账。
	 * <p>
	 * 表项格式是「码 + {@link #SEP} + 记下时的整点」；老存档里的裸码（没有分隔符）一律当过期清掉——
	 * 那批码是按旧规则（当天有效）发的，早就作废了。
	 */
	private static void pruneTradeCodes(){
		int now = SeedTrade.nowHour();
		for (int i = tradeCodes.size() - 1; i >= 0; i--){
			String entry = tradeCodes.get( i );
			int at = entry.lastIndexOf( SEP );
			boolean dead = true;
			if (at > 0){
				try {
					dead = now - Integer.parseInt( entry.substring( at + 1 ) ) > SeedTrade.LIFE_HOURS;
				} catch (NumberFormatException e) {
					dead = true;   //解析不了的表项留着没用，别让它永远出不去
				}
			}
			if (dead){
				tradeCodes.remove( i );
			}
		}
	}

	//*************************** 商店每日限购 ***************************

	/** 今天这种种子还剩几颗额度（限购数 - 今日已购）。跨天在这里自动归零，调用方不用管 */
	public static int buyLeft( GardenPlant p ){
		pruneBought();
		return Math.max( 0, p.buyLimit() - bought[p.ordinal()] );
	}

	/**
	 * 记一笔成交（商店那边成交后调一次）。
	 * <p>
	 * 超额不记账、返回 {@code false}：调用方本该在点开数量面板时就把额度卡住，
	 * 这里只是兜底，返回 false 时外面得把货和钱都退回去。
	 */
	public static boolean recordBuy( GardenPlant p, int n ){
		if (n <= 0){
			return false;
		}
		pruneBought();
		if (n > p.buyLimit() - bought[p.ordinal()]){
			return false;
		}
		bought[p.ordinal()] += n;
		persist();
		return true;
	}

	/** 跨天（昨天买的额度今天重新算）就把计数清零 */
	private static void pruneBought(){
		int t = today();
		if (boughtDay != t){
			boughtDay = t;
			java.util.Arrays.fill( bought, 0 );
		}
	}

	//*************************** 奖励箱 ***************************

	/** 花园里现在摆着几个箱子 */
	public static int chestCount(){
		return chests.size();
	}

	/** 第几个箱子；越界返回 null */
	public static Chest chest( int index ){
		if (index < 0 || index >= chests.size()){
			return null;
		}
		return chests.get( index );
	}

	/**
	 * 发一份奖励：装成一个箱子摆进花园。
	 * <p>
	 * 没到 {@link #CHEST_MAX} 就新开一个（位置随机、生成即存档）；到顶了就并进「物品种类最少」
	 * 的那箱——奖励只是摊到已有的箱子里，不会丢。
	 */
	public static void addReward( int dew, ArrayList<Stack> seeds ){
		addReward( dew, seeds, false );
	}

	/**
	 * 发一份奖励：装成一个箱子摆进花园（{@code golden = true} 为金箱子，观察者通关掷箱型用）。
	 * <p>
	 * 没到 {@link #CHEST_MAX} 就新开一个（位置随机、生成即存档）；到顶了就并进「物品种类最少」
	 * 的那箱——奖励只是摊到已有的箱子里，不会丢。
	 */
	public static void addReward( int dew, ArrayList<Stack> seeds, boolean golden ){
		Chest target;
		if (chests.size() < CHEST_MAX){
			target = new Chest();
			//只撒在中间那片：上下留边，免得生出来就压在天空或底栏上（界面层还会再夹一次）
			target.nx = 0.10f + Random.Float() * 0.80f;
			target.ny = 0.22f + Random.Float() * 0.50f;
			target.golden = golden;   //金箱标记只在「新开箱子」时生效；并入旧箱时不改旧箱的标记
			chests.add( target );
		} else {
			target = chests.get( 0 );
			for (Chest c : chests){
				if (c.kinds() < target.kinds()){
					target = c;
				}
			}
		}
		target.dew += Math.max( 0, dew );
		if (seeds != null){
			for (Stack st : seeds){
				target.put( st );
			}
		}
		persist();
	}

	/** 拿走某个箱子并返回它（开箱 / 赠送都走这里，箱子随之消失）；越界返回 null */
	public static Chest takeChest( int index ){
		if (index < 0 || index >= chests.size()){
			return null;
		}
		Chest c = chests.remove( index );
		persist();
		return c;
	}

	/**
	 * v7（2026-11-20）：发放一个“解锁宝箱”，开箱时随机解锁 count 个家园新药水/卷轴。
	 * 复用奖励箱系统与金箱外观，不新增图集。
	 */
	public static void addUnlockChest( int count ){
		if (count <= 0) return;
		Chest target;
		if (chests.size() < CHEST_MAX){
			target = new Chest();
			target.nx = 0.10f + Random.Float() * 0.80f;
			target.ny = 0.22f + Random.Float() * 0.50f;
			target.golden = true;
			target.unlockCount = count;
			chests.add( target );
		} else {
			target = chests.get( 0 );
			for (Chest c : chests){
				if (c.kinds() < target.kinds()){
					target = c;
				}
			}
			target.unlockCount += count;
			target.golden = true;
		}
		persist();
	}

	/** 取走某个箱子的解锁额度（开箱时调用；返回 0 = 普通箱） */
	public static int consumeUnlock( int index ){
		Chest c = chest( index );
		if (c == null || c.unlockCount <= 0) return 0;
		int n = c.unlockCount;
		c.unlockCount = 0;
		persist();
		return n;
	}

	// ── 待处理的箱子掉落物（2026-10-10 观察者怪物箱）────────────

	/** 花园里还没处理的掉落物列表（界面层直接读） */
	public static ArrayList<PendingDrop> pendingDrops(){
		return pendingDrops;
	}

	/**
	 * 开箱掷一次掉落（只掷一次；掷出空也置位，不能反复掷）。
	 * 命中就把掉落物记进待处理列表（花园里显示小方框图标等玩家点击处理）。
	 * 返回掷出的掉落（null = 没中 / 已经掷过），界面拿去演出。
	 */
	public static com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop rollChestDrop( int index ){
		Chest c = chest( index );
		if (c == null || c.dropRolled){
			return null;
		}
		c.dropRolled = true;
		com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.roll( c.golden );
		if (d != null){
			PendingDrop pd = new PendingDrop();
			pd.id = d.id();
			//掉在箱子附近一点（比例坐标；界面层还会夹一次可视区）
			pd.nx = Math.max( 0.06f, Math.min( 0.94f, c.nx + (Random.Float() - 0.5f) * 0.12f ) );
			pd.ny = Math.max( 0.18f, Math.min( 0.74f, c.ny + (Random.Float() - 0.5f) * 0.12f ) );
			pendingDrops.add( pd );
		}
		persist();
		return d;
	}

	/** 处理完一件掉落物（演出结束入账后） */
	public static void removePendingDrop( PendingDrop pd ){
		if (pd == null){
			return;
		}
		pendingDrops.remove( pd );
		persist();
	}

	/** 拖动落位：记新的比例坐标 */
	public static void moveChest( int index, float nx, float ny ){
		Chest c = chest( index );
		if (c == null){
			return;
		}
		c.nx = nx;
		c.ny = ny;
		persist();
	}

	/**
	 * 干跑一遍「这些种子叠进不进得了背包」：装不下的原样放进 {@code overflow}。
	 * 判据跟 {@link #bagAdd} 对齐——同种能并进已有的就不占新格，其余各占一个空格。
	 */
	public static void splitFitting( ArrayList<Stack> seeds, ArrayList<Stack> overflow ){
		int free = 0;
		for (Stack st : bag){
			if (st == null){
				free++;
			}
		}
		ArrayList<GardenPlant> placed = new ArrayList<>();
		for (Stack st : seeds){
			if (st == null || st.plant == null || st.count <= 0){
				continue;
			}
			if (placed.contains( st.plant )){
				continue;      //会并进刚放下的那叠
			}
			boolean merge = false;
			for (Stack b : bag){
				if (b != null && b.plant == st.plant && b.gift == st.gift){
					merge = true;
					break;
				}
			}
			if (merge){
				continue;      //背包里本来就有同种同标记（普通/礼物分开算），白并
			}
			if (free > 0){
				free--;
				placed.add( st.plant );
				continue;
			}
			overflow.add( st );
		}
	}

	/** 这批露水有多少会白扔（露水条只剩这么点地方）；一点都不会扔返回 0 */
	public static int dewWaste( int amount ){
		int room = dewMax() - dewNow();
		return Math.max( 0, Math.min( amount, amount - room ) );
	}

	/**
	 * 收一份奖励入账：露水补进露水条（满了的自然浪费）、种子进背包；{@code sell} 里那几叠
	 * 按「基础价一半」折成营地金币，其余装不下的原样记进 {@code stay}（调用方拿它决定箱子留不留）。
	 * <p>
	 * 开箱和收箱子码共用这一段：两边都是「别人给的一包东西要落到我账上」，规则不该分叉。
	 * 返回实际到账的露水，界面拿去报数。
	 */
	public static int depositReward( int dew, ArrayList<Stack> seeds, ArrayList<Stack> sell, ArrayList<Stack> stay ){
		int before = dewNow();
		if (dew > 0){
			addDew( dew );
		}
		int gained = dewNow() - before;

		int gold = 0;
		if (seeds != null){
			for (Stack st : seeds){
				if (st == null || st.plant == null || st.count <= 0){
					continue;
				}
				if (sell != null && sell.contains( st )){
					gold += st.count * (st.plant.seedPrice() / 2);   //确定过要卖的，不再试背包
				} else if (!bagAdd( st )){
					stay.add( st );
				}
			}
		}
		if (gold > 0){
			MetaProgress.deposit( gold );
			MetaProgress.saveGlobal( true );
		}
		return gained;
	}

	/**
	 * 开箱：露水 / 种子都走 {@link #depositReward}。
	 * <p>
	 * 顺序是「先入账、最后才拆箱子」：哪一步真出了岔子，东西留在箱子里，不会凭空消失。
	 * 返回实际到账的露水。
	 */
	public static int openChest( int index, ArrayList<Stack> sell ){
		Chest c = chest( index );
		if (c == null){
			return 0;
		}
		ArrayList<Stack> stay = new ArrayList<>();
		int gained = depositReward( c.dew, c.items, sell, stay );

		if (stay.isEmpty()){
			takeChest( index );     //空了才拆箱子
		} else {
			//还有没放下的：东西留着，箱子也留着，别为了「收干净」把物品弄丢
			c.items.clear();
			c.items.addAll( stay );
			c.dew = 0;
			persist();
		}
		return gained;
	}

	//*************************** 通关那一箱 ***************************

	/** 护符处选中的种子：先暂存，等 {@link #grantWinChest()} 时和露水一起装箱 */
	public static void stageWinSeeds( ArrayList<Stack> seeds ){
		winSeeds.clear();
		if (seeds != null){
			winSeeds.addAll( seeds );
		}
		persist();
	}

	/**
	 * 判胜：露水 {@link #WIN_CHEST_DEW} + 护符处选中的种子，装成同一个箱子。
	 * 没走过选种流程（比如 SewerLevel 那条直胜调试）时暂存清单是空的，就只装露水。
	 */
	public static void grantWinChest(){
		ensureInitialized();
		ArrayList<Stack> seeds = new ArrayList<>( winSeeds );
		winSeeds.clear();
		addReward( WIN_CHEST_DEW, seeds );   //内部 persist，顺手把清空后的暂存清单写进去
	}

	//*************************** 泥土开发 / 长草 / 地上掉落物 ***************************

	/**
	 * 启动时记一笔：把「这次启动离上次启动隔了多久」累加进离线时长，供花园长草用。
	 * <p>
	 * 由 {@link MetaProgress#loadGlobal()} 调用；那个方法本身是幂等的（进程里只跑一次），
	 * 所以一局里反复开新档不会把中间的几分钟也当成离线攒起来。
	 * <p>
	 * 真正「离线多久 → 长几格草」留到进花园时才结算（见 {@link #ensureInitialized()}）：
	 * 玩家可能开了游戏却没进花园，草要留到下次进去再长，否则这段时间就白离线了。
	 */
	public static void noteLaunch(){
		long now = System.currentTimeMillis();
		Bundle b = MetaProgress.gardenData();
		long last = b.contains( LAUNCH_AT ) ? b.getLong( LAUNCH_AT ) : 0L;
		if (last > 0 && now > last){
			long off = b.contains( OFFLINE_MS ) ? b.getLong( OFFLINE_MS ) : 0L;
			b.put( OFFLINE_MS, off + (now - last) );
		}
		b.put( LAUNCH_AT, now );
		MetaProgress.markGardenDataDirty();
	}

	/** 是不是最后两排那块未开发的泥土地 */
	public static boolean isMud( int index ){
		return index >= MUD_FROM && index < PLOTS;
	}

	/** 这块地开发好了没（前几排开局就算开发好了，只有泥土格要看位图） */
	public static boolean developed( int index ){
		return !isMud( index ) || (mud & (1 << (index - MUD_FROM))) != 0;
	}

	/** 下一块泥土地的开发价：基础价 + 每多开发一块涨一次 */
	public static int mudPrice(){
		return MUD_PRICE * (Integer.bitCount( mud & MUD_ALL ) + 1);
	}

	/**
	 * 开发一块泥土地（扣钱由界面层负责，这一层只管状态）；成功返回 true。
	 * <p>
	 * 顺手把那格上的草清掉：万一以后有别的路子让泥土格长了草，别留下「已开发却还带草」的状态。
	 */
	public static boolean developMud( int index ){
		if (!isMud( index ) || developed( index )){
			return false;
		}
		mud |= 1 << (index - MUD_FROM);
		weeds &= ~(1 << index);
		persist();
		return true;
	}

	//*************************** 建筑区（2026-10-17）***************************

	private static Building[] newBuildArea(){
		Building[] a = new Building[BUILD_SLOTS];
		for (int i = 0; i < BUILD_SLOTS; i++){
			a[i] = new Building();
		}
		return a;
	}

	/** 建筑区是否已付费解锁。 */
	public static boolean buildUnlocked(){
		return buildUnlocked;
	}

	/** 草丛是否已铲碎（露出 4 个大方格）。 */
	public static boolean buildBroken(){
		return buildBroken;
	}

	/** 已铲草丛的次数。 */
	public static int buildClicks(){
		return buildClicks;
	}

	/** 铲碎草丛所需次数（金铲子按金铲口径）。 */
	public static int buildClicksNeeded( boolean golden ){
		return golden ? BUILD_SHOVEL_CLICKS_GOLD : BUILD_SHOVEL_CLICKS;
	}

	/** 铲碎草丛还差几次（已破碎返回 0；供 UI 显示剩余）。 */
	public static int buildClicksLeft( boolean golden ){
		if (buildBroken){
			return 0;
		}
		return Math.max( 0, buildClicksNeeded( golden ) - buildClicks );
	}

	/** 付费解锁建筑区（扣钱由界面层负责）。已解锁返回 false。 */
	public static boolean unlockBuildArea(){
		if (buildUnlocked){
			return false;
		}
		buildUnlocked = true;
		persist();
		return true;
	}

	/**
	 * 铲草丛一下：计数 +1，达到当前铲子所需次数即破碎（返回 true）。
	 * 未解锁 / 已破碎一律返回 false（调用方据此不播演出）。
	 */
	public static boolean shovelBuildGrass( boolean golden ){
		if (!buildUnlocked || buildBroken){
			return false;
		}
		buildClicks++;
		if (buildClicks >= buildClicksNeeded( golden )){
			buildClicks = buildClicksNeeded( golden );
			buildBroken = true;
		}
		persist();
		return buildBroken;
	}

	/** 取一个建筑方格（越界返回 null）。 */
	public static Building building( int slot ){
		if (slot < 0 || slot >= BUILD_SLOTS){
			return null;
		}
		return buildArea[slot];
	}

	//*************************** 建筑通用 / 数值（B2/B3）***************************

	/** 取第 slot 格建筑类型（越界返回空）。 */
	public static int buildingType( int slot ){
		Building b = building( slot );
		return b == null ? BUILD_EMPTY : b.type;
	}

	/** 取第 slot 格建筑等级（空格返回 0）。 */
	public static int buildingLevel( int slot ){
		Building b = building( slot );
		return b == null ? 0 : b.level;
	}

	/** 露水塔带来的额外露水上限（多座累加，每级 +10）。 */
	public static int dewTowerBonus(){
		int sum = 0;
		for (Building b : buildArea){
			if (b != null && b.isDewTower()){
				sum += DEW_TOWER_DEW_PER_LEVEL * b.level;
			}
		}
		return sum;
	}

	/** 仓库带来的额外背包格数（多座累加，按各座等级取 {@link #WAREHOUSE_BAG_BONUS}）。 */
	public static int warehouseBagBonus(){
		int sum = 0;
		for (Building b : buildArea){
			if (b != null && b.isWarehouse()){
				int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, b.level ) );
				sum += WAREHOUSE_BAG_BONUS[ lv - 1 ];
			}
		}
		return sum;
	}

	/** 建造价（按类型）。 */
	public static int buildCost( int type ){
		if (type == BUILD_DEW_TOWER) return DEW_TOWER_BUILD_COST;
		if (type == BUILD_MOUND)     return MOUND_BUILD_COST;
		if (type == BUILD_WAREHOUSE) return WAREHOUSE_BUILD_COST;
		return GOLD_MINE_BUILD_COST;
	}

	/** 升到「下一级」的价（空格 / 已满级返回 -1）。 */
	public static int upgradeCost( Building b ){
		if (b == null || !b.built() || b.level >= BUILD_MAX_LEVEL){
			return -1;
		}
		int[] table = b.isDewTower() ? DEW_TOWER_UPGRADE_COST
				: b.isMound() ? MOUND_UPGRADE_COST
				: b.isWarehouse() ? WAREHOUSE_UPGRADE_COST
				: GOLD_MINE_UPGRADE_COST;
		return table[ b.level - 1 ];
	}

	/** 建一格：空格且类型合法才成功（扣钱由界面层负责）。 */
	public static boolean buildBuilding( int slot, int type ){
		Building b = building( slot );
		if (b == null || b.built()){
			return false;
		}
		if (type != BUILD_DEW_TOWER && type != BUILD_GOLD_MINE && type != BUILD_MOUND
				&& type != BUILD_WAREHOUSE){
			return false;
		}
		b.type = type;
		b.level = 1;
		b.stored = 0;
		b.tickAt = System.currentTimeMillis();
		b.golden = false;
		b.resting.clear();
		b.moundGold = 0;
		b.moundDay = 0;
		b.moundTrinketDay = 0;
		b.workers = b.isGoldMine() ? new Worker[ mineSlots( 1 ) ] : null;
		growBagToCapacity();
		persist();
		return true;
	}

	/** 升一格（空格 / 满级返回 false）。金矿场升级会按新人数重排派遣怪数组。 */
	public static boolean upgradeBuilding( int slot ){
		Building b = building( slot );
		if (upgradeCost( b ) < 0){
			return false;
		}
		b.level++;
		if (b.isGoldMine()){
			Worker[] old = b.workers;
			b.workers = new Worker[ mineSlots( b.level ) ];
			if (old != null){
				for (int i = 0; i < Math.min( old.length, b.workers.length ); i++){
					b.workers[i] = old[i];
				}
			}
		}
		growBagToCapacity();
		persist();
		return true;
	}

	/** 拆一格：连金币与派遣怪一并清掉（露水塔的露水上限随之减少；返还由界面层决定）。 */
	public static boolean demolishBuilding( int slot ){
		Building b = building( slot );
		if (b == null || !b.built()){
			return false;
		}
		b.type = BUILD_EMPTY;
		b.level = 0;
		b.stored = 0;
		b.tickAt = 0;
		b.moundGold = 0;
		b.moundDay = 0;
		b.moundTrinketDay = 0;
		b.workers = null;
		//拆仓库会让容量变小：尾部落到可见范围外的物品先捞回可见空格（没空位就等下次读档再捞）
		rescueDeadBagSlots();
		persist();
		return true;
	}

	/** 金矿场该级的可派遣人数。 */
	public static int mineSlots( int level ){
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, level ) );
		return GOLD_MINE_SLOTS[ lv - 1 ];
	}

	/** 金矿场该级的存储上限。 */
	public static int mineStoreCap( int level ){
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, level ) );
		return GOLD_MINE_STORE[ lv - 1 ];
	}

	/** 单只怪每小时产出（基础速度 4 + 每级 1，再乘品质周期折算）；仅用于显示/预估。 */
	public static float mineGoldPerHour( int level, int tier ){
		int base = GOLD_MINE_BASE_PER_HOUR + (Math.max( 1, level ) - 1);
		int period = TIER_PERIOD_MIN[ Math.max( 0, Math.min( 4, tier ) ) ];
		return base * (60f / period);
	}

	/**
	 * 派一只怪进 idx 槽（覆盖原怪）；工时按品质自动起算。
	 * <p>
	 * <b>全局同怪唯一</b>（玩家口径 2026-10-18）：同一种怪（同 {@code cls}）在<b>所有</b>金矿场合计
	 * 最多 1 只——A 矿上了史莱姆，B 矿就不能再上。判定会把「这一格原本那只」排除掉
	 * （否则原地换成同名怪会被自己挡住），所以在位怪同名时这次派遣是允许的。
	 */
	public static boolean dispatchWorker( int slot, int idx, String cls, int tier ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine()){
			return false;
		}
		if (cls == null || cls.isEmpty()){
			return false;
		}
		if (b.workers == null){
			b.workers = new Worker[ mineSlots( b.level ) ];
		}
		if (idx < 0 || idx >= b.workers.length){
			return false;
		}
		// 全局唯一兜底：别处（含本矿场其它槽）已经有同名怪就拒绝
		if (monsterDispatched( cls, slot, idx )){
			return false;
		}
		int t = Math.max( 0, Math.min( 4, tier ) );
		Worker w = new Worker();
		w.cls = cls;
		w.tier = t;
		long now = System.currentTimeMillis();
		w.workStartedAt = now;
		w.workEndsAt = now + TIER_WORK_HOURS[t] * 60L * 60L * 1000L;
		w.restEndsAt = w.workEndsAt + WORKER_REST_MS;
		b.workers[idx] = w;
		persist();
		return true;
	}

	/**
	 * 这种怪是不是已经「上工」了（全局同怪唯一，2026-10-18）。
	 * <p>
	 * 扫描<b>所有</b>金矿场（不只这一座）的派遣怪；{@code exceptSlot/exceptIdx} 那一格会被排除
	 * ——那是「正准备被替换掉的那只」，不能拿它把自己的换人请求挡回去。
	 */
	public static boolean monsterDispatched( String cls, int exceptSlot, int exceptIdx ){
		if (cls == null || cls.isEmpty()){
			return false;
		}
		for (int s = 0; s < BUILD_SLOTS; s++){
			Building b = buildArea[s];
			if (b == null || !b.isGoldMine() || b.workers == null){
				continue;
			}
			for (int i = 0; i < b.workers.length; i++){
				if (s == exceptSlot && i == exceptIdx){
					continue;
				}
				Worker w = b.workers[i];
				if (w != null && cls.equals( w.cls )){
					return true;
				}
			}
		}
		return false;
	}

	/** 撤掉 idx 槽的怪。 */
	public static boolean clearWorker( int slot, int idx ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine() || b.workers == null || idx < 0 || idx >= b.workers.length){
			return false;
		}
		b.workers[idx] = null;
		persist();
		return true;
	}

	/** 取 idx 槽的怪（无则 null）。 */
	public static Worker workerAt( int slot, int idx ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine() || b.workers == null || idx < 0 || idx >= b.workers.length){
			return null;
		}
		return b.workers[idx];
	}

	// ---- 疲劳（2026-10-18 金矿场派遣界面）----

	/**
	 * 本轮的工作时长（毫秒）：新档按记录的起点精确算（咖啡因那 24 小时也算得对）；
	 * 旧档没起点（{@code workStartedAt == 0}）就回落成品质的标称工时。
	 */
	public static long workDurationMs( Worker w ){
		if (w == null){
			return 0;
		}
		if (w.workStartedAt > 0 && w.workEndsAt > w.workStartedAt){
			return w.workEndsAt - w.workStartedAt;
		}
		int t = Math.max( 0, Math.min( 4, w.tier ) );
		return TIER_WORK_HOURS[t] * 60L * 60L * 1000L;
	}

	/**
	 * 疲劳度 0~1（玩家口径 A，2026-10-18）：
	 * <ul>
	 *   <li><b>工作中</b>：已工作 / 本轮工时 → 0 涨到 1（满 = 累趴下、该休息了）；</li>
	 *   <li><b>休息中</b>：剩余休息比例 → 1 退回 0（体力恢复）；</li>
	 *   <li>其它（本轮已结束，下一帧 {@link #settleMines} 会把它卸下槽位）：0。</li>
	 * </ul>
	 */
	public static float fatigue( Worker w, long now ){
		if (w == null){
			return 0f;
		}
		if (w.working( now )){
			long dur = workDurationMs( w );
			if (dur <= 0){
				return 1f;
			}
			long start = w.workStartedAt > 0 ? w.workStartedAt : w.workEndsAt - dur;
			return clamp01( (now - start) / (float)dur );
		}
		if (w.restEndsAt > now){
			return clamp01( (w.restEndsAt - now) / (float)WORKER_REST_MS );
		}
		return 0f;
	}

	/** 当前阶段还剩多久（工作中 = 剩工时；休息中 = 剩休息；其它 0） */
	public static long phaseRemainingMs( Worker w, long now ){
		if (w == null){
			return 0L;
		}
		if (w.working( now )){
			return Math.max( 0L, w.workEndsAt - now );
		}
		if (w.restEndsAt > now){
			return Math.max( 0L, w.restEndsAt - now );
		}
		return 0L;
	}

	private static float clamp01( float v ){
		return v < 0f ? 0f : (v > 1f ? 1f : v);
	}

	/** 咖啡因：该矿场所有怪回满精力、并持续工作 24 小时（结束后进 12 小时休息）。 */
	public static boolean useCaffeine( int slot ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine() || b.workers == null){
			return false;
		}
		long now = System.currentTimeMillis();
		boolean any = false;
		for (Worker w : b.workers){
			if (w == null){
				continue;
			}
			w.workStartedAt = now;   //咖啡因这一轮是 24 小时，起点要记下来，疲劳条才算得对
			w.workEndsAt = now + CAFFEINE_MS;
			w.restEndsAt = w.workEndsAt + WORKER_REST_MS;
			any = true;
		}
		if (any){
			persist();
		}
		return any;
	}

	/**
	 * 结算所有金矿场（真实时间）：按每只怪与本段时间的交集累计产出（不超过存储上限）；
	 * 本轮工时走完（开始休息）的怪<b>直接卸下槽位</b>。
	 * <p>
	 * 幂等：只算「上次结算点 tickAt → now」这一段增量；只改内存 + 打脏标记，避免每帧整包落盘。
	 * 2026-11-06 修复「矿场经常不涨钱」：原按「结算这一刻是否在岗」整段计入，
	 * 中途转休息的怪整段归零（休息 12h > 工时 4~8h，是最常见的情况）。
	 * <p>
	 * 2026-11-14 金矿场（升级套件强化形态）：卸下的休息怪进休息名单（休息到期才可被自动补回）；
	 * 空槽自动从已解锁观察者怪里按品级从高到低补怪开工（全局同怪唯一口径不变）。
	 */
	public static void settleMines( long now ){
		boolean dirty = false;
		for (int s = 0; s < buildArea.length; s++){
			Building b = buildArea[s];
			if (b == null || !b.isGoldMine()){
				continue;
			}
			if (b.tickAt <= 0){
				b.tickAt = now;
				continue;
			}
			long since = b.tickAt;
			b.tickAt = now;
			dirty = true;
			int cap = mineStoreCap( b.level );
			double add = 0;
			if (b.workers != null){
				for (int i = 0; i < b.workers.length; i++){
					Worker w = b.workers[i];
					if (w == null){
						continue;
					}
					if (w.workEndsAt > 0){
						//本段与本轮工作窗口的交集：中途转休息的怪也算上已干的活
						long start = Math.max( since,
								w.workStartedAt > 0 ? w.workStartedAt : w.workEndsAt - workDurationMs( w ) );
						long end = Math.min( now, w.workEndsAt );
						if (end > start){
							int base = GOLD_MINE_BASE_PER_HOUR + (Math.max( 1, b.level ) - 1);
							int periodMin = TIER_PERIOD_MIN[ Math.max( 0, Math.min( 4, w.tier ) ) ];
							add += (double)base * (end - start) / (periodMin * 60000.0);
						}
						//开始休息 → 卸下槽位（金矿场：进休息名单，休息到期才可被自动补回）
						if (now >= w.workEndsAt){
							if (b.golden && w.cls != null && !w.cls.isEmpty()){
								Worker r = new Worker();
								r.cls = w.cls;
								r.tier = Math.max( 0, Math.min( 4, w.tier ) );
								r.restEndsAt = w.restEndsAt;
								b.resting.add( r );
							}
							b.workers[i] = null;
						}
					}
				}
			}
			if (add > 0 && b.stored < cap){
				b.stored = (int)Math.min( cap, b.stored + add );
			}
			if (b.golden){
				autoFillMine( s, b, now );
			}
		}
		if (dirty){
			MetaProgress.markGardenDataDirty();
		}
	}

	/**
	 * 金矿场自动补怪（2026-11-14）：休息到期的怪移出名单；空槽从已解锁观察者怪里
	 * 按品级从高到低补 1 只立即开工（同品级按目录顺序；全局同怪唯一口径不变；
	 * 休息名单内的怪跳过，到期后重新可用；没有候选就留空槽）。
	 */
	private static void autoFillMine( int slot, Building b, long now ){
		//休息到期 → 移出名单（重新可被自动补上）
		for (int i = b.resting.size() - 1; i >= 0; i--){
			if (b.resting.get( i ).restEndsAt <= now){
				b.resting.remove( i );
			}
		}
		if (b.workers == null){
			return;
		}
		boolean filled = false;
		for (int i = 0; i < b.workers.length; i++){
			if (b.workers[i] != null){
				continue;
			}
			String[] best = null;   // [cls, tierOrdinal]
			int bestTier = -1;
			for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()){
				if (it == null || it.mob == null || !SpectatorUnlock.isUnlocked( it.mob )){
					continue;
				}
				String cls = it.mob.getSimpleName();
				int tier = it.tier == null ? 0 : it.tier.ordinal();
				//全局同怪唯一：别处（含本矿场其它槽）已上工的怪不能再补
				if (monsterDispatched( cls, slot, i )){
					continue;
				}
				//休息名单内未到期的怪跳过（到期已经移出名单）
				boolean restingNow = false;
				for (Worker r : b.resting){
					if (r != null && cls.equals( r.cls )){
						restingNow = true;
						break;
					}
				}
				if (restingNow){
					continue;
				}
				//优先高品级（同品级取目录顺序靠前的）
				if (tier > bestTier){
					bestTier = tier;
					best = new String[]{ cls, Integer.toString( tier ) };
				}
			}
			if (best == null){
				break;   //没有可用候选，剩下的空槽留着
			}
			if (dispatchWorker( slot, i, best[0], Integer.parseInt( best[1] ) )){
				filled = true;
			} else {
				break;   //派遣被拒（理论不会发生）：避免死循环
			}
		}
		if (filled){
			persist();
		}
	}

	/** 花园背包里某个花园道具的总量。 */
	public static int countGardenItem( GardenItem it ){
		if (it == null){
			return 0;
		}
		int n = 0;
		for (int i = 0; i < reachableBagSlots(); i++){
			Stack st = bag[i];
			if (st != null && st.item == it){
				n += st.count;
			}
		}
		return n;
	}

	/** 从花园背包消耗 n 个花园道具（不足返回 false 且不动背包）。 */
	public static boolean consumeGardenItem( GardenItem it, int n ){
		if (it == null || n <= 0 || countGardenItem( it ) < n){
			return false;
		}
		int left = n;
		for (int i = 0; i < reachableBagSlots() && left > 0; i++){
			Stack st = bag[i];
			if (st == null || st.item != it){
				continue;
			}
			int take = Math.min( left, st.count );
			st.count -= take;
			left -= take;
			if (st.count <= 0){
				bag[i] = null;
			}
		}
		persist();
		return true;
	}

	/**
	 * 升级套件强化：把矿场升级为金矿场（2026-11-14）。
	 * 消耗花园背包 1 个升级套件；保留等级/存金/在岗怪，只换名并启用自动卸下/自动补怪。
	 * 已是金矿场 / 不是矿场 / 套件不足 → false。
	 */
	public static boolean goldenUpgradeMine( int slot ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine() || b.golden){
			return false;
		}
		if (!consumeGardenItem( GardenItem.UPGRADE_KIT, 1 )){
			return false;
		}
		b.golden = true;
		persist();
		return true;
	}

	/**
	 * 领取矿场金币：先结清，再把 stored 全数取出并<b>立即入账</b>（返回取到的数额，动画只做演出）。
	 * <p>
	 * 2026-11-04 修复「矿场金币莫名消失」：原先 stored 先清零落盘、金币由界面飞行动画逐枚
	 * deposit，动画持续 1~2 秒；期间切后台 / 退出花园 / 杀进程，钱已经从矿场扣掉却没能进营地，
	 * 凭空蒸发。现在数据层当场入账并落盘，动画不再负责入账。
	 */
	public static int collectMine( int slot ){
		Building b = building( slot );
		if (b == null || !b.isGoldMine()){
			return 0;
		}
		long now = System.currentTimeMillis();
		settleMines( now );
		int got = b.stored;
		b.stored = 0;
		b.tickAt = now;
		persist();
		if (got > 0){
			MetaProgress.deposit( got );
			MetaProgress.saveGlobal( true );
		}
		return got;
	}

	//*************************** 土堆（B5，2026-11-03）***************************

	/** 土堆一次挖掘的结果（数据层只算账，演出由界面层负责）。 */
	public static class DigResult {
		/** 本次实际掉落金币（0 = 今日已达上限 / 非土堆格） */
		public int gold;
		/** 今日金币已达上限（gold=0 时为 true；界面据此提示） */
		public boolean capped;
		/** 额外掉落：进待交付清单的物品键（种子为全限定类名；null = 无额外掉落） */
		public String bonusKey;
		/** 额外掉落是否为随机花园植物种子 */
		public boolean bonusSeed;
		/** 物品掉落是否因「该物品待交付清单已有 1 个」而落空（仅提示用） */
		public boolean bonusSkipped;
	}

	/**
	 * 铲子挖一下土堆（扣钱无、点击无冷却；每日上限满后完全无产出）。
	 * <p>
	 * 口径（2026-11-03 玩家确认）：
	 * <ul>
	 *   <li>每次点击掉 {@link #MOUND_CLICK_GOLD} 金（金铲子 {@link #MOUND_CLICK_GOLD_GOLDEN} 金），
	 *       超出当日上限的部分截断；金币入账营地余额由界面层的飞币动画完成；</li>
	 *   <li>当日累计金币每跨越一个 {@link #MOUND_ROLL_STEP} 的倍数掷一次额外掉落：
	 *       先掷种子（{@link #MOUND_SEED_CHANCE}），未中再掷物品（{@link #MOUND_ITEM_CHANCE}）；
	 *       种子 = 随机一种花园植物的地牢种子（排除花园独占种）；物品 = 营地商店全物品池随机一种，
	 *       该物品待交付清单已有 1 个时本次落空；</li>
	 *   <li>每座土堆每天最多产出 1 次饰品（{@link Building#moundTrinketDay}），当天再掷到饰品按落空处理；</li>
	 *   <li>多座土堆各自独立计产（每格有自己的 moundGold/moundDay）；</li>
	 *   <li>跨日（本地 0 点，{@link #today()} 口径）首次挖掘自动清零重计。</li>
	 * </ul>
	 */
	public static DigResult digMound( int slot, boolean golden ){
		Building b = building( slot );
		DigResult r = new DigResult();
		if (b == null || !b.isMound()){
			return r;
		}
		//跨日重置：只在真正挖掘时落账，显示用 moundGoldToday() 不写档
		int day = today();
		if (b.moundDay != day){
			b.moundDay = day;
			b.moundGold = 0;
		}
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, b.level ) ) - 1;
		int cap = MOUND_DAILY_CAP[ lv ];
		if (b.moundGold >= cap){
			r.capped = true;
			persist();
			return r;
		}
		int per = golden ? MOUND_CLICK_GOLD_GOLDEN : MOUND_CLICK_GOLD;
		r.gold = Math.min( per, cap - b.moundGold );
		int before = b.moundGold / MOUND_ROLL_STEP;
		b.moundGold += r.gold;
		int after = b.moundGold / MOUND_ROLL_STEP;
		persist();
		//单次点击增量 ≤ MOUND_ROLL_STEP，至多跨越 1 个档位，掷一次即可
		if (after > before){
			if (Random.Float() < MOUND_SEED_CHANCE[ lv ]){
				String seedKey = rollMoundSeed();
				if (seedKey != null){
					r.bonusKey = seedKey;
					r.bonusSeed = true;
					MetaProgress.addPendingItem( seedKey, 1 );
				}
			} else if (Random.Float() < MOUND_ITEM_CHANCE[ lv ]){
				Class<? extends Item> cls = rollMoundItem();
				boolean trinket = cls != null && Trinket.class.isAssignableFrom( cls );
				//每个土堆每天最多产出 1 次饰品（2026-11-28 用户口径）：当天已出过则本次落空
				if (cls != null && (!trinket || b.moundTrinketDay != day)){
					String itemKey = cls.getSimpleName();
					r.bonusKey = itemKey;
					MetaProgress.addPendingItem( itemKey, 1 );
					if (trinket){
						b.moundTrinketDay = day;
						persist();
					}
				} else {
					r.bonusSkipped = true;
				}
			}
		}
		return r;
	}

	/** 土堆额外掉落：随机一种花园植物的地牢种子（排除花园独占种），返回待交付键；池空返回 null。 */
	private static String rollMoundSeed(){
		ArrayList<GardenPlant> pool = new ArrayList<>();
		for (GardenPlant p : GardenPlant.values()){
			if (p.seedClassName() != null){
				pool.add( p );
			}
		}
		if (pool.isEmpty()){
			return null;
		}
		return pool.get( Random.Int( pool.size() ) ).seedClassName();
	}

	/** 土堆额外掉落：营地商店全物品池随机一类；该物品待交付清单已有 1 个时返回 null（落空）。 */
	private static Class<? extends Item> rollMoundItem(){
		Class<? extends Item> cls = CampMerchant.randomShopItemClass();
		if (cls == null){
			return null;
		}
		if (MetaProgress.pendingCount( cls.getSimpleName() ) >= 1){
			return null;
		}
		return cls;
	}

	/** 土堆今日已产出金币（跨日按 0 显示；落账清零由下一次 {@link #digMound} 完成）。 */
	public static int moundGoldToday( Building b ){
		if (b == null || !b.isMound()){
			return 0;
		}
		return b.moundDay == today() ? b.moundGold : 0;
	}

	/** 土堆该级的每日金币上限。 */
	public static int moundDailyCap( int level ){
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, level ) );
		return MOUND_DAILY_CAP[ lv - 1 ];
	}

	/** 土堆该级每 5 金掷出随机种子的概率。 */
	public static float moundSeedChance( int level ){
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, level ) );
		return MOUND_SEED_CHANCE[ lv - 1 ];
	}

	/** 土堆该级每 5 金掷出随机商店物品的概率。 */
	public static float moundItemChance( int level ){
		int lv = Math.max( 1, Math.min( BUILD_MAX_LEVEL, level ) );
		return MOUND_ITEM_CHANCE[ lv - 1 ];
	}

	private static String encodeBuilding( Building b ){
		if (b == null || b.type == BUILD_EMPTY){
			return "";
		}
		StringBuilder sb = new StringBuilder();
		sb.append( b.type ).append( '|' ).append( b.level )
				.append( '|' ).append( b.stored ).append( '|' ).append( b.tickAt );
		if (b.isMound()){
			//土堆：第 5/6 段 = 今日已产出金币 / 日期戳（2026-11-03 追加）；第 7 段 = 饰品日期戳（2026-11-28）
			sb.append( '|' ).append( b.moundGold ).append( '|' ).append( b.moundDay )
					.append( '|' ).append( b.moundTrinketDay );
		}
		if (b.isGoldMine()){
			//金矿场：第 5 段 = 派遣怪；第 6 段 = 金矿场标记（2026-11-14）；第 7 段 = 休息名单
			sb.append( '|' );
			if (b.workers != null){
				for (int i = 0; i < b.workers.length; i++){
					if (i > 0){
						sb.append( ';' );
					}
					Worker w = b.workers[i];
					if (w != null && w.cls != null && !w.cls.isEmpty()){
						//第 5 段 workStartedAt 是 2026-10-18 追加的（疲劳条）：老档没这段，读回来是 0
						sb.append( w.cls ).append( ':' ).append( w.tier )
								.append( ':' ).append( w.workEndsAt ).append( ':' ).append( w.restEndsAt )
								.append( ':' ).append( w.workStartedAt );
					}
				}
			}
			sb.append( '|' ).append( b.golden ? 1 : 0 ).append( '|' );
			for (int i = 0; i < b.resting.size(); i++){
				if (i > 0){
					sb.append( ';' );
				}
				Worker r = b.resting.get( i );
				sb.append( r.cls ).append( ':' ).append( r.tier ).append( ':' ).append( r.restEndsAt );
			}
		}
		return sb.toString();
	}

	private static Building decodeBuilding( String s ){
		Building b = new Building();
		if (s == null || s.isEmpty()){
			return b;
		}
		String[] p = s.split( "\\|", -1 );
		try {
			b.type = Integer.parseInt( p[0] );
			b.level = p.length > 1 ? Integer.parseInt( p[1] ) : 1;
			b.stored = p.length > 2 && !p[2].isEmpty() ? Integer.parseInt( p[2] ) : 0;
			b.tickAt = p.length > 3 && !p[3].isEmpty() ? Long.parseLong( p[3] ) : 0L;
		} catch (NumberFormatException ignored){}
		if (b.type == BUILD_EMPTY){
			b.level = 0;
			b.stored = 0;
			b.tickAt = 0;
			b.workers = null;
			return b;
		}
		if (b.type == BUILD_MOUND){
			//土堆：第 5/6 段 = 今日已产出金币 / 日期戳（老档无土堆，缺省 0 即可）
			try {
				b.moundGold = p.length > 4 && !p[4].isEmpty() ? Integer.parseInt( p[4] ) : 0;
				b.moundDay  = p.length > 5 && !p[5].isEmpty() ? Integer.parseInt( p[5] ) : 0;
				b.moundTrinketDay = p.length > 6 && !p[6].isEmpty() ? Integer.parseInt( p[6] ) : 0;
			} catch (NumberFormatException ignored){}
			return b;
		}
		if (b.type == BUILD_GOLD_MINE){
			int n = mineSlots( b.level );
			b.workers = new Worker[n];
			if (p.length > 4 && !p[4].isEmpty()){
				String[] ws = p[4].split( ";", -1 );
				for (int i = 0; i < Math.min( n, ws.length ); i++){
					String t = ws[i];
					if (t == null || t.isEmpty()){
						continue;
					}
					String[] wf = t.split( ":", -1 );
					if (wf.length < 1 || wf[0].isEmpty()){
						continue;
					}
					Worker w = new Worker();
					w.cls = wf[0];
					try {
						w.tier = wf.length > 1 && !wf[1].isEmpty() ? Integer.parseInt( wf[1] ) : 0;
						w.workEndsAt = wf.length > 2 && !wf[2].isEmpty() ? Long.parseLong( wf[2] ) : 0L;
						w.restEndsAt = wf.length > 3 && !wf[3].isEmpty() ? Long.parseLong( wf[3] ) : 0L;
						//第 5 段（2026-10-18 疲劳条）：老档只有 4 段 → 缺省 0，按品质标称工时回落
						w.workStartedAt = wf.length > 4 && !wf[4].isEmpty() ? Long.parseLong( wf[4] ) : 0L;
					} catch (NumberFormatException ignored){}
					b.workers[i] = w;
				}
			}
			//第 6/7 段（2026-11-14 金矿场强化）：金矿场标记 / 休息名单；老档缺段 → 缺省 false / 空
			b.golden = p.length > 5 && "1".equals( p[5] );
			if (p.length > 6 && !p[6].isEmpty()){
				String[] rs = p[6].split( ";", -1 );
				for (String t : rs){
					if (t == null || t.isEmpty()){
						continue;
					}
					String[] rf = t.split( ":", -1 );
					if (rf.length < 1 || rf[0].isEmpty()){
						continue;
					}
					Worker r = new Worker();
					r.cls = rf[0];
					try {
						r.tier = rf.length > 1 && !rf[1].isEmpty() ? Integer.parseInt( rf[1] ) : 0;
						r.restEndsAt = rf.length > 2 && !rf[2].isEmpty() ? Long.parseLong( rf[2] ) : 0L;
					} catch (NumberFormatException ignored){}
					b.resting.add( r );
				}
			}
		}
		return b;
	}

	/** 这格长草了没：长草的格子不能种，得先用铲子铲 */
	public static boolean weedy( int index ){
		return index >= 0 && index < PLOTS && (weeds & (1 << index)) != 0;
	}

	/**
	 * 随机会 n 格长草：只在「已开发、空着、本来就没草」的格子上长，可选格不够就少长几格。
	 * <p>
	 * 已种着东西的格子不长草——不然作物和草叠在一起，界面和存档都得再分一层状态。
	 */
	private static void growWeeds( int n ){
		ArrayList<Integer> empty = new ArrayList<>();
		for (int i = 0; i < PLOTS; i++){
			if (developed( i ) && !plots[i].planted() && !weedy( i )){
				empty.add( i );
			}
		}
		n = Math.min( n, empty.size() );
		for (int k = 0; k < n; k++){
			weeds |= 1 << empty.remove( Random.Int( empty.size() ) );
		}
		if (n > 0){
			persist();
		}
	}

	/**
	 * 铲掉一格草：草没了，然后按概率掉东西（种子 5%、露水 10%，各判一次）。
	 * <p>
	 * 返回实际到账的露水（露水袋满了就是 0）；掉出来的种子塞进 {@code out}，
	 * 由界面层决定进背包还是落在地上——这一层不碰背包以外的表现。
	 */
	public static int shovelWeeds( int index, ArrayList<Stack> out ){
		if (!weedy( index )){
			return 0;
		}
		weeds &= ~(1 << index);
		persist();

		if (out != null && Random.Float() < WEED_SEED_CHANCE){
			GardenPlant[] all = GardenPlant.values();
			Stack st = new Stack();
			st.plant = all[Random.Int( all.length )];
			st.count = 1;
			out.add( st );
		}

		int gained = 0;
		if (Random.Float() < WEED_DEW_CHANCE){
			int before = dewNow();
			addDew( WEED_DEW );          //露水袋满了就白掉，和开箱一个口径
			gained = dewNow() - before;
		}
		return gained;
	}

	/** 地上还没被捡走的种子堆（顺带清一遍过期的） */
	public static ArrayList<Drop> drops(){
		pruneDrops();
		return drops;
	}

	public static int dropCount(){
		return drops.size();
	}

	/** 掉一堆种子在某一格上；同一格同种合并，超过上限就丢最老的那堆 */
	public static void dropSeed( int plot, GardenPlant plant, int count ){
		if (plant == null || count <= 0){
			return;
		}
		long now = System.currentTimeMillis();
		for (Drop d : drops){
			if (d.plot == plot && d.plant == plant){
				d.count += count;
				d.at = now;      //并进来就重新计时，免得「刚捡不到的一堆」跟着老时间戳一起没了
				persist();
				return;
			}
		}
		Drop d = new Drop();
		d.plot = Math.max( 0, Math.min( PLOTS - 1, plot ) );
		d.plant = plant;
		d.count = count;
		d.at = now;
		drops.add( d );
		while (drops.size() > DROP_MAX){
			drops.remove( 0 );
		}
		persist();
	}

	/** 掉一堆道具在某一格上（背包塞不下时用）；同一格同种合并 */
	public static void dropItem( int plot, GardenItem item, int count ){
		if (item == null || count <= 0){
			return;
		}
		long now = System.currentTimeMillis();
		for (Drop d : drops){
			if (d.plot == plot && d.item == item){
				d.count += count;
				d.at = now;
				persist();
				return;
			}
		}
		Drop d = new Drop();
		d.plot = Math.max( 0, Math.min( PLOTS - 1, plot ) );
		d.item = item;
		d.count = count;
		d.at = now;
		drops.add( d );
		while (drops.size() > DROP_MAX){
			drops.remove( 0 );
		}
		persist();
	}

	/** 掉一叠（种子 / 道具）在某一格上（发放奖励、背包塞不下时的统一入口） */
	public static void dropStack( int plot, Stack st ){
		if (st == null){
			return;
		}
		if (st.plant != null){
			dropSeed( plot, st.plant, st.count );
		} else if (st.item != null){
			dropItem( plot, st.item, st.count );
		}
	}

	/** 捡走第 i 堆（背包塞不下返回 false，东西还在地上） */
	public static boolean pickDrop( int i ){
		if (i < 0 || i >= drops.size()){
			return false;
		}
		Drop d = drops.get( i );
		Stack st = new Stack();
		st.plant = d.plant;
		st.item = d.item;
		st.count = d.count;
		if (!bagAdd( st )){
			return false;
		}
		drops.remove( i );
		persist();
		return true;
	}

	/** 清掉超时的堆；真清了才落盘。界面的每秒刷新会调它，所以摆在花园里就看得见它消失 */
	public static void pruneDrops(){
		long now = System.currentTimeMillis();
		boolean changed = false;
		for (int i = drops.size() - 1; i >= 0; i--){
			if (now - drops.get( i ).at >= DROP_TTL_MS){
				drops.remove( i );
				changed = true;
			}
		}
		if (changed){
			persist();
		}
	}

	//*************************** 农田 ***************************

	public static Plot plot( int index ){
		if (index < 0 || index >= PLOTS){
			return null;
		}
		return plots[index];
	}

	/**
	 * 种下：从手里那叠种子里扣掉 1 颗（格子必须为空）。
	 * 直接改 stack.count，所以「手上还剩几颗」会自动跟着变；数量归零由界面层负责丢掉空叠。
	 * 2026-10-10：同时支持怪物种子（{@link Stack#mobSeed}）。
	 */
	public static boolean plant( int index, Stack stack ){
		Plot p = plot( index );
		//泥土没开发、格子上长着草，都种不下去；界面层也会拦一道，这里是兜底
		//反作弊期间土地无法种植（2026-10-29）
		if (cheat || p == null || p.planted() || !developed( index ) || weedy( index )){
			return false;
		}
		if (stack == null || stack.count <= 0){
			return false;
		}
		if (stack.mobSeed != null){
			stack.count--;
			p.mobSeed = stack.mobSeed;
			p.plantedAt = System.currentTimeMillis();
			p.waterCount = 0;
			persist();
			return true;
		}
		if (stack.plant == null){
			return false;
		}
		stack.count--;
		p.plant = stack.plant;
		p.plantedAt = System.currentTimeMillis();
		p.waterCount = 0;
		//2026-11-08 玩家口径：精灵之树全场至多一棵——种下第二棵时，旧的那棵自行枯萎
		if (stack.plant == GardenPlant.ELFTREE){
			for (Plot o : plots){
				if (o != null && o != p && o.plant == GardenPlant.ELFTREE){
					o.clear();
				}
			}
		}
		persist();
		return true;
	}

	/** 浇水：没浇满 + 露水够；成功返回 true。浇一层扣一次 {@link #WATER_COST} */
	public static boolean water( int index ){
		return water( index, false );
	}

	/**
	 * 浇水（{@code free = true} 时不扣露水——金浇水壶每株 10% 免单走这一条）。
	 * 返回是否真的浇上了一层。
	 */
	public static boolean water( int index, boolean free ){
		Plot p = plot( index );
		long now = System.currentTimeMillis();
		//先结清自然恢复再扣，否则「满露水时浇水」会先扣掉再被旧时间戳补回来
		settleDew( now );
		if (!free && dew < WATER_COST){
			return false;
		}
		//熟的也是浇不进去的一种：progress 已经封顶在 1，浇水对成长毫无作用，扣的就是白扣的露水
		if (p == null || !p.planted() || p.waterCount >= WATER_MAX || progress( p, now ) >= 1f){
			return false;
		}
		if (!free){
			dew -= WATER_COST;
		}
		p.waterCount++;
		persist();
		return true;
	}

	/**
	 * 把所有已种地块的「种下时间」往前推 ms 毫秒 = 全体植物一起快进成长。
	 * <p>
	 * 成长进度是 {@code (now - plantedAt) × 浇水倍率 / 总时长} 现算的（见 {@link #progress}），
	 * 阶段、地块进度条、成熟判定、收获全是从它派生的，所以只动 plantedAt 这一处就够了，
	 * 不用碰成长公式，也不会出现「进度条跳了但阶段没跳」这种两份状态。
	 * <p>
	 * 桌面版花园界面的隐藏测试键（按住空格）调用它，<b>会写进存档</b>——
	 * 就是把成长时间真的提前了，不是只改显示。
	 */
	public static void fastForward( long ms ){
		if (ms <= 0){
			return;
		}
		for (Plot p : plots){
			if (p.planted()){
				p.plantedAt -= ms;
			}
		}
		persist();
	}

	/**
	 * 收获：熟了才收得走。返回被收走的作物（调用方拿去结算），空地 / 没熟返回 null。
	 * 收完地块直接清空，可以立刻重种。
	 * 怪物种子不走这里（见 {@link #harvestMobSeed}）——plant 为 null 时一律返回 null，别静默清格。
	 */
	public static GardenPlant harvest( int index ){
		Plot p = plot( index );
		if (p == null || p.plant == null || progress( p, System.currentTimeMillis() ) < 1f){
			return null;
		}
		GardenPlant crop = p.plant;
		p.clear();
		persist();
		return crop;
	}

	/**
	 * 收获怪物种子（2026-10-10 观察者怪物箱）：熟了才收得走。
	 * 返回被收走的怪物类简名（调用方拿去解锁 / 折算金币）；空地 / 没熟 / 不是怪物种子返回 null。
	 */
	public static String harvestMobSeed( int index ){
		Plot p = plot( index );
		if (p == null || p.mobSeed == null || progress( p, System.currentTimeMillis() ) < 1f){
			return null;
		}
		String id = p.mobSeed;
		p.clear();
		persist();
		return id;
	}

	/**
	 * 收获怪物种子并结算（2026-10-10 观察者怪物箱）：
	 * 未解锁 → 解锁该怪物（配装界面从此可选）；已解锁 → 折算营地金币（普通50/优秀150/精品400/史诗1000）。
	 * 返回给玩家看的提示串；没熟 / 不是怪物种子返回 null。
	 */
	public static String harvestMobSeedAndSettle( int index ){
		String id = harvestMobSeed( index );
		if (id == null){
			return null;
		}
		com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.byId( id );
		String msg;
		if (d == null){
			msg = "收获了一颗怪物种子（未知条目：" + id + "）";
		} else if (com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock.isUnlocked( id )){
			int gold = com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.duplicateGold( d.tier );
			MetaProgress.deposit( gold );
			msg = d.name + " 已经解锁过了，折算成 " + gold + " 营地金币";
		} else {
			com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock.unlock( d.clazz );
			msg = "解锁了 " + d.name + "（" + d.tier.label + "），可以在观察者配装界面配置了";
		}
		//2026-10-21：收获结算后立刻强制落盘。
		//harvestMobSeed() 已 persist()（清空地格进内存包）并置脏，但真正写文件要等 saveGlobal；
		//原先只有「重复收获折金币」分支显式落盘，「首次解锁」分支只置脏 —— 在花园里收获后
		//直接杀进程（未退出花园/未触发任何 saveGlobal）会让本次解锁与地格清空一起回滚。
		MetaProgress.saveGlobal( true );
		return msg;
	}

	/**
	 * 一键收获的可折算金币作物判定：成熟且不是「采摘型」的露水草 / 种子草。
	 * （黄金草可以卖，算在内；露水草/种子草的价值在采摘上，不计。）
	 */
	private static boolean oneKeySellable( Plot p, long now ){
		if (p == null || p.plant == null || !p.planted() || progress( p, now ) < 1f){
			return false;   //怪物种子（plant 为 null）不参与一键折算
		}
		GardenPlant crop = p.plant;
		//精灵之树是永久功能植物，不参与一键收获/折算
		if (crop == GardenPlant.ELFTREE) return false;
		return crop != GardenPlant.DEWGRASS && crop != GardenPlant.SEEDGRASS;
	}

	/** 一键收获预计到账的金币总额（不改变任何状态，供确认窗显示）。 */
	public static int matureGoldTotal(){
		long now = System.currentTimeMillis();
		int total = 0;
		for (Plot p : plots){
			if (oneKeySellable( p, now )){
				total += p.plant.gold();
			}
		}
		return total;
	}

	/**
	 * 一键收获：把成熟且可折算金币的作物收走，返回每个地块的 [下标, 金币] 明细。
	 * 供花园界面播放「金币掉在植物位置 → 飞入背包」的动画逐笔结算。
	 */
	public static ArrayList<int[]> harvestAllForGold(){
		ArrayList<int[]> out = new ArrayList<>();
		long now = System.currentTimeMillis();
		for (int i = 0; i < plots.length; i++){
			Plot p = plots[i];
			if (oneKeySellable( p, now )){
				out.add( new int[]{ i, p.plant.gold() } );
				p.clear();
			}
		}
		if (!out.isEmpty()){
			persist();
		}
		return out;
	}

	/**
	 * 掷一次「领悟」：{@link #UNLOCK_CHANCE} 出货；连着 {@link #UNLOCK_PITY} 次没出则这次必出。
	 * 计数全花园共用，出货即清零。返回这次是否出货。
	 */
	public static boolean rollUnlock(){
		return rollUnlock( UNLOCK_CHANCE );
	}

	/**
	 * 同上，只是出货率由调用方给——三种「获得传说天赋」的种子各有各的普通/稀有概率，
	 * 出货率就是两者之和（总和之外的那部分就是轮空）。保底逻辑一视同仁。
	 */
	public static boolean rollUnlock( float chance ){
		unlockTries++;
		boolean hit = unlockTries >= UNLOCK_PITY || Random.Float() < chance;
		if (hit){
			unlockTries = 0;
		}
		persist();
		return hit;
	}

	/** 出货后清零保底（腐浆果武器分支 / 阳春草的普通·稀有道具分支都算一次出货） */
	public static void markWeaponHit(){
		unlockTries = 0;
		persist();
	}

	/** 轮空：没出货，保底计数 +1（阳春草 70% 轮空走这条，否则保底永远攒不起来） */
	public static void markPityMiss(){
		unlockTries++;
		persist();
	}

	/** 掷到但还没展示的天赋；null = 没有待展示的（正常情况） */
	public static LegendTalent pendingTalent(){
		return pendingTalent;
	}

	/** 记下掷到的天赋并立刻落盘：泡泡还没演，切屏丢了也要能接着演 */
	public static void setPendingTalent( LegendTalent t ){
		pendingTalent = t;
		persist();
	}

	/** 展示完了（玩家点破了泡泡，天赋已经真解锁）——清掉标记并落盘 */
	public static void clearPendingTalent(){
		if (pendingTalent == null){
			return;
		}
		pendingTalent = null;
		persist();
	}

	/**
	 * 只清内存里的「待展示」标记（不落盘）：供 doBreak 与"解锁+叠层"合并为一次落盘。
	 * 旧顺序（先 saveGlobal 落盘解锁+叠层、再 clearPendingTalent 各自落盘）在两次写盘之间
	 * 崩溃时，重进花园会按旧 pendingTalent 重演同一泡泡并再次叠层（同一次出货结算两次）
	 * ——2026-10-13 审计修复。
	 */
	public static void forgetPendingTalent(){
		pendingTalent = null;
	}

	/** 距离下次保底还差几次（界面提示用） */
	public static int unlockPityLeft(){
		return Math.max( 0, UNLOCK_PITY - unlockTries );
	}

	/** 铲除：格子里的作物直接铲掉（不返还种子）；成功返回 true */
	public static boolean shovel( int index ){
		Plot p = plot( index );
		if (p == null || !p.planted()){
			return false;
		}
		p.clear();
		persist();
		return true;
	}

	/**
	 * 成长进度 0~1（按当前时间现算）。
	 * <p>
	 * 浇水算「全局提速」：整段成长按 {@code 1 + 0.4×层数} 倍速走；迅捷蓟 buff 在其
	 * 1 小时窗口内再按<b>加法</b>叠加 {@code +0.2}（窗口外不计）。
	 * <p>
	 * 两种加速都只与时间有关、对时间单调，反复读档不会来回跳。
	 */
	public static float progress( Plot p, long now ){
		if (p == null || !p.planted()){
			return 0f;
		}
		//怪物种子（2026-10-10）：只吃浇水加速、封顶 2 倍；不吃培养基、不吃迅捷蓟 buff
		if (p.mobSeed != null){
			long totalM = mobGrowthMillis( p );
			if (totalM <= 0){
				return 1f;
			}
			long plainM = now - p.plantedAt;
			if (plainM < 0){
				plainM = 0;
			}
			double eff = plainM * (double)mobSpeed( p );
			return Math.min( 1f, (float)(eff / (double)totalM) );
		}
		long total = p.plant.growthMillis();
		if (total <= 0){
			return 1f;
		}
		float baseSpeed = (1f + WATER_BOOST * p.waterCount) * growthFactor();
		long plain = now - p.plantedAt;
		if (plain < 0){
			plain = 0;
		}
		double effective = plain * (double)baseSpeed;
		if (p.buffUntil > p.plantedAt){
			//buff 窗口 = [buffUntil - BUFF_MS, buffUntil]；只把与成长区间重叠的那段按 +0.2 提速
			long overlapFrom = Math.max( p.plantedAt, p.buffUntil - BUFF_MS );
			long overlapTo = Math.min( now, p.buffUntil );
			long overlap = overlapTo - overlapFrom;
			if (overlap > 0){
				effective += overlap * (BUFF_BOOST * growthFactor());
			}
		}
		if (effective < 0){
			effective = 0;
		}
		return Math.min( 1f, (float)(effective / (double)total) );
	}

	/** 怪物种子的成长速度：只受浇水（露水）加速，封顶 2.0 倍（玩家口径 2026-10-10）。 */
	public static float mobSpeed( Plot p ){
		if (p == null){
			return 1f;
		}
		return Math.max( 0.01f, Math.min( 2f, 1f + WATER_BOOST * p.waterCount ) );
	}

	/** 怪物种子的总成长时长（毫秒）；不是怪物种子返回 0。 */
	public static long mobGrowthMillis( Plot p ){
		if (p == null || p.mobSeed == null){
			return 0;
		}
		com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.Drop d =
				com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.byId( p.mobSeed );
		return com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.growthMinutes( d ) * 60_000L;
	}

	/** 当前基础上的成长速度倍率（浇水 + 培养基，不含限时 buff）——肥料折算 / 黄金草成熟点用 */
	public static float baseSpeed( Plot p ){
		if (p == null){
			return 1f;
		}
		if (p.mobSeed != null){
			return mobSpeed( p );
		}
		return Math.max( 0.01f, (1f + WATER_BOOST * p.waterCount) * growthFactor() );
	}

	/** 迅捷蓟 buff：给某格作物挂 / 刷新 1 小时的 +20% 加速（空格或没种返回 false） */
	public static boolean buffPlot( int index ){
		Plot p = plot( index );
		if (p == null || !p.planted()){
			return false;
		}
		//不叠加（速度仍是 +0.2）：重复触发只把 1 小时时长刷新到现在起算
		p.buffUntil = System.currentTimeMillis() + BUFF_MS;
		persist();
		return true;
	}

	/** 这格作物的加速 buff 还在生效吗（发光渲染 / 状态显示用） */
	public static boolean buffed( Plot p ){
		return p != null && p.buffUntil > System.currentTimeMillis();
	}

	/**
	 * 给一株作物补成长进度（肥料 +0.5 / 虾哥自制肥料 +1.0）。
	 * <p>
	 * 按当前（浇水+培养基）倍率把 plantedAt 往回折算，保证 progress 精确增加 ratio；
	 * 补到或超过 1 就是成熟。返回是否成功。
	 */
	public static boolean addProgress( int index, float ratio ){
		Plot p = plot( index );
		if (p == null || !p.planted() || ratio <= 0){
			return false;
		}
		//怪物种子：肥料只有 5% 的效果（玩家口径 2026-10-10；普通肥料 +2.5%、虾哥肥料 +5%）
		if (p.mobSeed != null){
			ratio *= 0.05f;
		}
		long total = p.mobSeed != null ? mobGrowthMillis( p ) : p.plant.growthMillis();
		p.plantedAt -= (long)(total * ratio / baseSpeed( p ));
		persist();
		return true;
	}

	/** 立即成熟全部已种作物（测试控制台用）；返回提前催熟的株数 */
	public static int forceMatureAll(){
		long now = System.currentTimeMillis();
		int n = 0;
		for (Plot p : plots){
			if (p.planted() && progress( p, now ) < 1f){
				long total = p.mobSeed != null ? mobGrowthMillis( p ) : p.plant.growthMillis();
				p.plantedAt = now - (long)(total / baseSpeed( p )) - 1000L;
				n++;
			}
		}
		if (n > 0){
			persist();
		}
		return n;
	}

	/**
	 * 进花园打卡（GardenScene.create 调用，必须在任何 {@link #settleCoinweed} 之前）。
	 * <p>
	 * 玩家距上次进花园满 {@link #COINWEED_IDLE_LIMIT_MS}（2 天）→ 黄金草离线金币停止生成：
	 * 本次离线金币一概不发，所有黄金草的结算点（{@code goldAt}）重置为当下，从现在重新开始攒。
	 * 旧档没有访问记录（{@code lastVisitAt == 0}）不惩罚。
	 *
	 * @return 是否触发了「断登停发」（供进花园时给玩家一句提示）
	 */
	public static boolean beginVisit( long now ){
		boolean idleStop = lastVisitAt > 0 && (now - lastVisitAt) >= COINWEED_IDLE_LIMIT_MS;
		lastVisitAt = now;
		if (idleStop){
			//重置结算点 = 停发：之后无论从哪条路结算（在线 tick / 铲草结清 / 收菜结清），离线币都是 0
			for (Plot p : plots){
				if (p.plant != null && p.planted() && p.plant.passiveGoldPerHour > 0){
					p.goldAt = now;
				}
			}
		}
		//lastVisitAt（以及停发时的重置结果）落盘，否则「上次进花园」永远算不准
		persist();
		return idleStop;
	}

	/**
	 * 黄金草被动结算：成熟且未收获的黄金草每满 1 小时 +2 营地金币。
	 * <p>
	 * 离线累计上限 {@link #GOLD_CAP_MS}（24 小时）——超过即停（这部分直接丢弃），
	 * 进花园结算后从当前时刻重新计。返回本次到账的金币。
	 */
	public static int settleCoinweed( long now ){
		int gold = 0;
		boolean dirty = false;
		for (Plot p : plots){
			if (p.plant == null || !p.planted() || p.plant.passiveGoldPerHour <= 0){
				continue;   //怪物种子（plant 为 null）没有被动金币
			}
			long matureAt = p.plantedAt + (long)(p.plant.growthMillis() / baseSpeed( p ));
			long start = p.goldAt > 0 ? Math.max( p.goldAt, matureAt ) : matureAt;
			if (now <= start){
				continue;
			}
			long elapsed = now - start;
			long capped = Math.min( elapsed, GOLD_CAP_MS );
			long hours = capped / 3600_000L;
			if (hours > 0){
				gold += (int)(hours * p.plant.passiveGoldPerHour);
				//超过一天：截断、从回来时刻重新计；否则保留不足一小时的零头
				p.goldAt = elapsed >= GOLD_CAP_MS ? now : start + hours * 3600_000L;
				dirty = true;
			}
		}
		if (gold > 0){
			MetaProgress.deposit( gold );
			MetaProgress.saveGlobal( true );
		}
		if (dirty){
			persist();
		}
		return gold;
	}

	/** 把背包 / 快捷栏里的某件工具替换成升级形态（升级套件用）；成功返回 true */
	public static boolean upgradeTool( Tool from, Tool to ){
		for (Stack st : quick){
			if (st != null && st.tool == from){
				st.tool = to;
				normalizeShovel();     //升级后可能还残留别的铲子（历史重复档）→ 立刻归一到 1 把（2026-10-20）
				persist();
				return true;
			}
		}
		for (Stack st : bag){
			if (st != null && st.tool == from){
				st.tool = to;
				normalizeShovel();
				persist();
				return true;
			}
		}
		return false;
	}

	/** 快捷栏 + 背包里有没有这件工具（公开版；奖励池按「是否已持有浇水壶」过滤用） */
	public static boolean ownsTool( Tool t ){
		return hasTool( t );
	}

	/** 生长阶段：0 空地 / 1 幼苗 / 2 成长 / 3 将熟 / 4 成熟 */
	public static int stage( Plot p, long now ){
		if (p == null || !p.planted()){
			return 0;
		}
		float progress = progress( p, now );
		if (progress >= 1f){
			return 4;
		}
		if (progress < 0.34f){
			return 1;
		}
		if (progress < 0.67f){
			return 2;
		}
		return 3;
	}

	//*************************** 快捷栏 / 背包（都是定长格，读写方式一样）***************************

	/** 快捷栏某一格；越界返回 null */
	public static Stack quick( int index ){
		if (index < 0 || index >= QUICK_SLOTS){
			return null;
		}
		return quick[index];
	}

	/** 覆盖快捷栏某一格，返回被挤出来的旧物品（空格返回 null） */
	public static Stack quickPut( int index, Stack stack ){
		if (index < 0 || index >= QUICK_SLOTS){
			return stack;
		}
		Stack old = quick[index];
		quick[index] = (stack == null || stack.empty()) ? null : stack;
		persist();
		return old;
	}

	/**
	 * 背包格数 = 玩家背包容量（主背包基础 25 格，解锁「背包客」成就 +1 排 = +5 格）
	 * + 花园背包扩容（买过再加 {@link #BAG_EXPAND_SLOTS} 格）。
	 * 前半截直接问原版 Bag 要，避免在这里重复维护容量公式。
	 */
	public static int bagCapacity(){
		return new Bag().capacity() + (bagExpanded ? BAG_EXPAND_SLOTS : 0) + warehouseBagBonus();
	}

	/** 把背包数组扩到当前容量（旧格内容与下标原样保留；容量没变就什么都不做）。 */
	private static void growBagToCapacity(){
		int cap = bagCapacity();
		if (bag.length < cap){
			Stack[] grown = new Stack[cap];
			System.arraycopy( bag, 0, grown, 0, bag.length );
			bag = grown;
		}
	}

	/** 花园背包扩容买了没：商店那个按钮的显示 / 禁用状态靠它 */
	public static boolean bagExpanded(){
		return bagExpanded;
	}

	/**
	 * 购买花园背包扩容：额外 +{@link #BAG_EXPAND_SLOTS} 格，<b>全局仅一次</b>。
	 * <p>
	 * 严格防重：已买过直接返回 false、什么都不动（界面层据此提示「已购买」）。
	 * 成功时把 bag 数组原地扩到新容量（旧格内容与下标原样保留，只是尾部多出空格），并立刻落盘——
	 * 这一步必须落盘，否则下次读档 {@code bagExpanded} 回到 false，花的钱就白花了。
	 * <p>
	 * 本方法自身不碰金币：扣款由调用方在确认「真的买到」之后再做，避免出现「钱扣了格没加」。
	 */
	public static boolean buyBagExpand(){
		if (bagExpanded){
			return false;
		}
		bagExpanded = true;
		growBagToCapacity();
		persist();
		return true;
	}

	/** 背包某一格；越界返回 null */
	public static Stack bag( int index ){
		if (index < 0 || index >= bag.length){
			return null;
		}
		return bag[index];
	}

	/** 覆盖背包某一格，返回被挤出来的旧物品（空格返回 null） */
	public static Stack bagPut( int index, Stack stack ){
		if (index < 0 || index >= bag.length){
			return stack;
		}
		Stack old = bag[index];
		bag[index] = (stack == null || stack.empty()) ? null : stack;
		persist();
		return old;
	}

	/** 直接发放花园种子（精灵首领奖励等）：先并叠到已有堆，否则找第一个空格。 */
	public static boolean grantSeed( GardenPlant plant, int count ){
		ensureInitialized();
		if (plant == null || count <= 0) return false;
		for (int i = 0; i < reachableBagSlots(); i++){
			Stack s = bag[i];
			if (s != null && s.plant == plant && !s.gift){
				s.count += count;
				persist();
				return true;
			}
		}
		for (int i = 0; i < reachableBagSlots(); i++){
			if (bag[i] == null){
				Stack s = new Stack();
				s.plant = plant;
				s.count = count;
				bag[i] = s;
				persist();
				return true;
			}
		}
		return false;
	}

	/**
	 * 背包里界面画得出来的格数。
	 * <p>
	 * 数组长度可能比它长：{@link #ensureInitialized()} 为了不截断老档，按「当前容量」和
	 * 「存档里存了多少格」取大的那个开数组，于是容量变小过的档案尾部会多出一截<b>面板根本不画</b>的死格。
	 */
	public static int reachableBagSlots(){
		return Math.min( bag.length, bagCapacity() );
	}

	/**
	 * 背包里第一个<b>看得见</b>的空格下标；满了返回 -1。
	 * <p>
	 * 只扫到 {@link #reachableBagSlots()}：死格（下标 ≥ 它）里塞东西等于把东西扔进黑洞——
	 * 面板不画那一格，玩家永远看不见，而 {@link #hasTool()}、{@link #bagAdd()} 又都以为它在，
	 * 连工具自愈都不会再触发。历史上的「旧档丢露水壶」就是这么丢的。
	 */
	public static int firstEmptyBagSlot(){
		for (int i = 0, n = reachableBagSlots(); i < n; i++){
			if (bag[i] == null){
				return i;
			}
		}
		return -1;
	}

	/**
	 * 临时存储：把一叠塞进「死格」（下标 ≥ {@link #reachableBagSlots()}）。
	 * <p>
	 * 用途只有一个：兜住「背包和快捷栏都满时还拿在手里」的那一叠（见 GardenScene.stowHeld）。
	 * 以前这种情况直接置 null —— 那叠不在任何格子里，persist() 不会写它，玩家一离开花园就永久丢失。
	 * 死格虽然面板不画，但会照常写进存档；下次读档 {@link #rescueDeadBagSlots()} 会把它捞回可见格
	 * （只要那时有空位）。宁可玩家暂时看不到，也绝不静默销毁。
	 * <p>
	 * 有死格就直接放；一个死格都没有就把数组加长一格（新格必在尾部 = 死格）。
	 * 返回 true 表示已妥善存入（必定成功，除非这叠是空的）。
	 */
	public static boolean stowOverflow( Stack st ){
		if (st == null || st.empty()){
			return false;
		}
		if (bag.length == 0){
			bag = new Stack[bagCapacity()];
		}
		for (int i = reachableBagSlots(), n = bag.length; i < n; i++){
			if (bag[i] == null){
				bag[i] = st;
				persist();
				return true;
			}
		}
		Stack[] grown = new Stack[bag.length + 1];
		System.arraycopy( bag, 0, grown, 0, bag.length );
		grown[bag.length] = st;
		bag = grown;
		persist();
		return true;
	}

	/**
	 * 背包还收得下这种种子吗——只判「收不收得下」，不动背包。
	 * <p>
	 * 判据和 {@link #bagAdd} 对齐：有同种的那一叠就能并，否则得有空格。
	 * 和颗数无关（一叠是一格），所以商店挑数量之前问这一句就够了。
	 */
	public static boolean canAdd( GardenPlant p ){
		if (p == null){
			return false;
		}
		for (Stack st : bag){
			if (st != null && st.plant == p){
				return true;
			}
		}
		return firstEmptyBagSlot() >= 0;
	}

	/** 往背包里塞一叠（先找同类合并，再找空格）；塞不下返回 false */
	public static boolean bagAdd( Stack stack ){
		if (stack == null || stack.empty()){
			return false;
		}
		//礼物堆与普通堆永不互相并叠（2026-11-03）：否则礼物一进包就和自己的存货混成一堆，
		//要么整堆被禁送、要么礼物被白白转送出去。种植/使用照常，用完自然消失。
		if (stack.plant != null){
			for (Stack st : bag){
				if (st != null && st.plant == stack.plant && st.gift == stack.gift){
					st.count += stack.count;
					persist();
					return true;
				}
			}
		}
		if (stack.mobSeed != null){
			//怪物种子：同种并叠
			for (Stack st : bag){
				if (st != null && stack.mobSeed.equals( st.mobSeed ) && st.gift == stack.gift){
					st.count += stack.count;
					persist();
					return true;
				}
			}
		}
		if (stack.item != null){
			for (Stack st : bag){
				if (st != null && st.item == stack.item && st.gift == stack.gift
						&& (stack.item != GardenItem.SKIN_CHEST
								|| java.util.Objects.equals( st.skinChestId, stack.skinChestId ))){
					st.count += stack.count;
					persist();
					return true;
				}
			}
		}
		int slot = firstEmptyBagSlot();
		if (slot < 0){
			return false;
		}
		bag[slot] = stack;
		persist();
		return true;
	}

	//*************************** 教程 ***************************
	public static boolean tutorialSeen(){
		return tutorialSeen;
	}

	public static void markTutorialSeen(){
		if (!tutorialSeen){
			tutorialSeen = true;
			persist();
		}
	}

	/**
	 * 教程走完的奖励：{@link #TUTORIAL_SEEDS} 里每种各 1 颗。
	 * 返回真正塞进背包的颗数（背包满是 0）——调用方据此决定放不放飞行动画。
	 * <p>
	 * 只负责发，不管发几次：只有首次通关教程才该调它（见 GardenScene 里
	 * 「先读一眼 tutorialSeen 再置位」的写法）。否则重置教程成了刷种子的后门。
	 */
	public static int grantTutorialSeeds(){
		int given = 0;
		for (GardenPlant p : TUTORIAL_SEEDS){
			Stack s = new Stack();
			s.plant = p;
			s.count = 1;
			if (bagAdd( s )){
				given++;
			}
		}
		return given;
	}

	/** 重跑教程：只清「看过了」标记，不补发种子（奖励只在首次通关给） */
	public static void resetTutorial(){
		tutorialSeen = false;
		persist();
	}

	//*************************** 内部工具 ***************************

	/**
	 * 旧档升级。以后每加一版就在末尾多接一个 {@code if (from < N)}，不要改上面的分支。
	 * <p>
	 * 字段层面的兼容（v1 的裸 "dewvial" 标记、8 格快捷栏、紧凑背包数组）由
	 * {@link Stack#decode} 和 {@link #ensureInitialized()} 里的读循环就地处理，
	 * 这里只负责「读循环兜不住」的部分。
	 */
	private static void migrate( int from, long now ){
		if (from < 2){
			//v1 的露水是纯计数、没有计时起点：从现在开始攒，不倒补
			dewAt = now;
		}
	}

	/**
	 * 保底：铲子必须有（且**严格只留 1 把** —— 玩家 2026-10-20 要求）、露水壶必须有。
	 * <p>
	 * 读档时统一补一次——工具没有任何别的获取途径，丢了就是永远丢（切后台被杀进程、
	 * 格数变化都真的弄丢过）。缺的<b>必定</b>补回它「家」那一格：家格被别的东西占着就把那样东西挪走
	 * （先背包空格、再快捷栏空格），挪得动才动手；实在一个空格都没有，这次先不补，下次读档再试。
	 * <p>
	 * 铲子另加一条硬规矩（见 {@link #normalizeShovel()}）：普通铲和金铲算**同一件工具**，全局只留 1 把，
	 * 多出来的直接删。旧版这里只认 {@code Tool.SHOVEL}，而升级套件会把普通铲就地改写成金铲，
	 * 于是升级后 {@code hasTool(SHOVEL)==false} → 每次读档都补回一把普通铲 → 反复升级能刷出无限多把
	 * 铲子（就是玩家报的「花园可能获得多个铲子」）。
	 */
	private static void ensureTools(){
		boolean changed = false;
		changed |= normalizeShovel();     //铲子族归一：0 补 1 / 1 不动 / ≥2 只留一把（金铲优先），多余直接删
		for (Tool t : ENSURED_TOOLS){
			if (t == Tool.SHOVEL){
				continue;                 //铲子已由 normalizeShovel 处理，不再走这套通用保底
			}
			if (hasTool( t )){
				continue;
			}
			int home = QUICK_DEW;
			Stack displaced = quick[home];
			quick[home] = tool( t );
			if (displaced != null && !stowStack( displaced )){
				//挪不动占位的东西：原样放回去，这次先不动它，等下次读档
				quick[home] = displaced;
				continue;
			}
			changed = true;
		}
		if (changed){
			persist();
		}
	}

	/** 普通铲 / 金铲同属「一件铲子工具」：金铲只是普通铲的升级形态 */
	private static boolean isShovel( Tool t ){
		return t == Tool.SHOVEL || t == Tool.GOLDEN_SHOVEL;
	}

	/**
	 * 铲子族归一（玩家 2026-10-20：「把铲子的数量严格规定为1，多余的铲子直接删除」）。
	 * <ul>
	 *   <li>0 把：按家格补一把普通铲（占位物先挪走，挪不动就这次不补）</li>
	 *   <li>1 把：不动</li>
	 *   <li>≥2 把：保留「金铲优先」的那一把，其余条目直接置 null 删除</li>
	 * </ul>
	 * @return 是否改动了存档（改了要 persist）
	 */
	private static boolean normalizeShovel(){
		ArrayList<Stack> found = new ArrayList<>();
		for (Stack st : quick){
			if (st != null && st.tool != null && isShovel( st.tool )) found.add( st );
		}
		for (Stack st : bag){
			if (st != null && st.tool != null && isShovel( st.tool )) found.add( st );
		}
		if (found.isEmpty()){
			int home = QUICK_SHOVEL;
			Stack displaced = quick[home];
			quick[home] = tool( Tool.SHOVEL );
			if (displaced != null && !stowStack( displaced )){
				//挪不动占位的东西：原样放回去，这次先不动它，等下次读档
				quick[home] = displaced;
				return false;
			}
			return true;
		}
		if (found.size() == 1){
			return false;                 //已经严格 1 把，不动
		}
		Stack keep = found.get( 0 );
		for (Stack st : found){
			if (st.tool == Tool.GOLDEN_SHOVEL){   //金铲优先保留
				keep = st;
				break;
			}
		}
		boolean removed = false;
		for (int i = 0; i < quick.length; i++){
			Stack st = quick[i];
			if (st != null && st != keep && st.tool != null && isShovel( st.tool )){
				quick[i] = null;          //多余的铲子直接删除（不进回收站）
				removed = true;
			}
		}
		for (int i = 0; i < bag.length; i++){
			Stack st = bag[i];
			if (st != null && st != keep && st.tool != null && isShovel( st.tool )){
				bag[i] = null;
				removed = true;
			}
		}
		return removed;
	}

	/** 把一叠塞回背包空格 / 快捷栏空格（只看看得见的格子）；都没空返回 false */
	private static boolean stowStack( Stack st ){
		int slot = firstEmptyBagSlot();
		if (slot >= 0){
			bag[slot] = st;
			return true;
		}
		for (int i = 0; i < QUICK_SLOTS; i++){
			if (quick[i] == null){
				quick[i] = st;
				return true;
			}
		}
		return false;
	}

	/**
	 * 把死格（下标 ≥ {@link #reachableBagSlots()}，面板不画的那一截）里的东西捞回看得见的格子。
	 * <p>
	 * 捞法跟 {@link #bagAdd()} 一个口径：同种种子先并叠，否则找看得见的空格；看得见的格子也满了就原地留着——
	 * 宁可玩家暂时看不到，也不能顺手删掉他的东西。老档里已经掉进死格的露水壶就靠这一段找回来。
	 */
	private static void rescueDeadBagSlots(){
		int reach = reachableBagSlots();
		for (int i = reach; i < bag.length; i++){
			Stack st = bag[i];
			if (st == null){
				continue;
			}
			if (st.plant != null){
				for (int j = 0; j < reach; j++){
					if (bag[j] != null && bag[j].plant == st.plant){
						bag[j].count += st.count;
						bag[i] = null;
						break;
					}
				}
				if (bag[i] == null){
					continue;
				}
			}
			for (int j = 0; j < reach; j++){
				if (bag[j] == null){
					bag[j] = st;
					bag[i] = null;
					break;
				}
			}
		}
	}

	/** 快捷栏 + 背包里有没有这件工具 */
	private static boolean hasTool( Tool t ){
		for (Stack st : quick){
			if (st != null && st.tool == t){
				return true;
			}
		}
		for (Stack st : bag){
			if (st != null && st.tool == t){
				return true;
			}
		}
		return false;
	}

	private static String[] encodeStacks( ArrayList<Stack> list ){
		String[] out = new String[list.size()];
		for (int i = 0; i < out.length; i++){
			out[i] = list.get( i ).encode();
		}
		return out;
	}

	/** 解码一串格子；null / 脏数据直接跳过（不抛异常） */
	private static void decodeStacks( String[] src, ArrayList<Stack> dst ){
		if (src == null){
			return;
		}
		for (String s : src){
			Stack st = Stack.decode( s );
			if (st != null && !st.empty()){
				dst.add( st );
			}
		}
	}

	private static Plot[] newPlots(){
		Plot[] arr = new Plot[PLOTS];
		for (int i = 0; i < PLOTS; i++){
			arr[i] = new Plot();
		}
		return arr;
	}

	/** 造一个工具条目（数量恒为 1） */
	private static Stack tool( Tool t ){
		Stack st = new Stack();
		st.tool = t;
		st.count = 1;
		return st;
	}

	private static String encodePlot( Plot p ){
		if (p == null || !p.planted()){
			return "";
		}
		//5 段（v4 起）：id|plantedAt|waterCount|buffUntil|goldAt；旧档 3 段在 decode 里兼容
		//怪物种子（v5 起）：第 1 段写 "mob:<简名>"（自身的冒号由解码端按前缀剥掉）
		String head = p.mobSeed != null ? (TAG_MOB + SEP + p.mobSeed) : p.plant.id;
		return head + SEP + p.plantedAt + SEP + p.waterCount + SEP + p.buffUntil + SEP + p.goldAt;
	}

	private static Plot decodePlot( String s ){
		Plot p = new Plot();
		if (s == null || s.isEmpty()){
			return p;
		}
		String[] parts = s.split( String.valueOf( SEP ) );
		//怪物种子（v5）：mob:<简名>|<plantedAt>|<waterCount>|<buffUntil>|<goldAt> → 6 段
		if (parts.length == 6 && TAG_MOB.equals( parts[0] )){
			try {
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop.isDisabledMobId( parts[1] )){
					return new Plot();
				}
				p.mobSeed = parts[1];
				p.plantedAt = Long.parseLong( parts[2] );
				long w = Long.parseLong( parts[3] );
				p.waterCount = w > WATER_MAX ? 1 : (int)Math.max( 0, w );
				p.buffUntil = Long.parseLong( parts[4] );
				p.goldAt = Long.parseLong( parts[5] );
			} catch (NumberFormatException e){
				return new Plot();
			}
			return p;
		}
		if (parts.length != 3 && parts.length != 5){
			return p;
		}
		GardenPlant species = GardenPlant.byId( parts[0] );
		if (species == null){
			return p;
		}
		try {
			p.plant = species;
			p.plantedAt = Long.parseLong( parts[1] );
			//v2 的第 3 段是浇水时间戳（毫秒，量级 1e12），v3 起是层数（0~3）。
			//按 long 读再靠量级自辨，旧档的「浇过一次」自然折算成 1 层，不用抬版本号专门迁移。
			long w = Long.parseLong( parts[2] );
			p.waterCount = w > WATER_MAX ? 1 : (int)Math.max( 0, w );
			if (parts.length == 5){
				//v4 新增：buff 截止时间 / 黄金草结算点；旧档缺失默认 0
				p.buffUntil = Long.parseLong( parts[3] );
				p.goldAt = Long.parseLong( parts[4] );
			}
		} catch (NumberFormatException e){
			return new Plot();
		}
		return p;
	}
}

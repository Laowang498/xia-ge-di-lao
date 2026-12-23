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

import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;

public class Challenges {

	//Some of these internal IDs are outdated and don't represent what these challenges do
	public static final int NO_FOOD				= 1;
	public static final int NO_ARMOR			= 2;
	public static final int NO_HEALING			= 4;
	public static final int NO_HERBALISM		= 8;
	public static final int SWARM_INTELLIGENCE	= 16;
	public static final int DARKNESS			= 32;
	public static final int NO_SCROLLS		    = 64;
	public static final int CHAMPION_ENEMIES	= 128;
	public static final int STRONGER_BOSSES 	= 256;
	//混沌地牢：所有普通怪无视楼层随机出现 + 每个怪物50%概率掉落随机物品
	public static final int CHAOS_DUNGEON		= 512;
	//词条挑战：地牢内生成的装备/武器/投掷物按阶数概率附带随机词条（见 items/affix）
	public static final int AFFIX_CHALLENGE		= 1024;
	//变怪物挑战：玩家变身为怪物通关，职业天赋替换为怪物天赋，击杀夺取灵魂（见 actors/mobform）
	public static final int MOB_FORM			= 2048;
	//怪物群挑战：怪物攻破了精灵的堡垒，数量随楼层暴涨（3层 +10% → 21层 +200%），刷新变慢（-15% → -35%）
	public static final int MONSTER_HORDE		= 4096;
	//观察者模式专属挑战（2026-10-28 玩家口径）：双重困难 —— 出现两个 AI，击败两个才算胜利。
	//⚠️ 这一位**刻意不进** NAME_IDS / MASKS：普通模式的挑战页只遍历这两张表，
	//   所以正常游玩永远看不到、也点不到它；只有观察者模式的挑战页（WndChallenges spectatorOnly）
	//   会单独渲染它。activeChallenges 也因此不会把它算进"挑战数量"。
	public static final int DOUBLE_HARD			= 8192;
	//观察者模式专属挑战（2026-10-31 玩家口径）：超级AI —— AI 开局双倍血量+20%攻击，
	//战士/法师/盗贼另有职业强化。同 DOUBLE_HARD：刻意不进 NAME_IDS / MASKS，只有观察者挑战页能开。
	public static final int SUPER_AI			= 16384;
	//暗星挑战（2026-11-03 玩家口径）：必须清完楼层初始怪才能下楼；初始怪死亡传递 8% 最大生命/1 攻击给最近的剩余初始怪；
	//玩家召唤物死亡传递 10% 最大生命/1 攻击给其余召唤物（战斗结束后 6 回合）。
	public static final int DARK_STAR			= 32768;
	//枷锁（2026-11-03 玩家口径）：闪避 -20%；每累积闪避 10 次，下 5 次敌方攻击必中；封禁饰品/戒指移速。
	public static final int SHACKLES			= 65536;
	//午夜惊魂（2026-11-03 玩家口径）：每走一格扣 0.1% 最大生命（保底 2 点），楼层切换返还；休息 200 回合满血；
	//微型帐篷不再进传说天赋池。
	public static final int MIDNIGHT_HORROR		= 131072;
	//死亡倒计时（2026-11-03 玩家口径）：每层开始 200 回合倒计时，归 0 死亡；倒计时内清完初始怪 → 黑暗宝箱。
	public static final int DEATH_COUNTDOWN		= 262144;
	//恐怖陷阱（2026-11-03 玩家口径）：陷阱数量 +10%→+200%（14 层封顶）；跨阶段陷阱（降幅 70%→10%，14 层最小）；
	//初始物品/宝箱下 10%~70% 概率隐藏陷阱；BOSS 层不生效。
	public static final int TERROR_TRAPS		= 524288;
	//「我是谁？」（2026-11-03 玩家口径：每 5 层随机变成其他角色）—— 本期暂缓实现，仅预留位掩码，不进 NAME_IDS/MASKS。
	public static final int WHO_AM_I			= 1048576;
	//绝命精英（2026-11-04 玩家口径）：刷怪位按楼层概率替换为图鉴稀有怪；
	//击杀精英必定掉金币，另有卷轴/药水/武器与强化等级掉落；开启 10+ 挑战时击杀回血。
	public static final int ELITE_CHALLENGE		= 2097152;

	// ── 娱乐挑战（2026-11-21 玩家口径）──────────────────────────────────────
	//独立于 NAME_IDS/MASKS：不进普通挑战页、不计入 activeChallenges、不受菜鸟 7 项上限影响。
	//开启任意一位即进入「娱乐局」全局限制（见 Dungeon.funMode）。
	/** 零分挑战：开局自带财富戒指；升级卷轴只由财富戒指产出；财富戒指效能提升。 */
	public static final int FUN_ZERO_SCORE		= 4194304;
	/** 真·混沌地牢：换层时背包/装备与旧楼层地面物品随机变为同类物品。 */
	public static final int FUN_CHAOS			= 8388608;
	/** 董卓地牢：开局 10000 最大生命；命中敌人损失血量时自扣等量血量；饥饿 5% 最大生命、速度 +15%。 */
	public static final int FUN_DONGZHUO		= 16777216;
	/** 新春快乐：仅春节窗口可开；击杀 25% 掉红包，地图 10% 刷 1~3 个红包。 */
	public static final int FUN_SPRING			= 33554432;

	/** 娱乐挑战全部有效位。 */
	public static final int FUN_ALL				= FUN_ZERO_SCORE | FUN_CHAOS | FUN_DONGZHUO | FUN_SPRING;

	//2026-11-04：位掩码扩到 22 位（新增绝命精英），MAX_VALUE 仅用于 SPDSettings 读写钳制。
	//2026-11-21：再扩到 26 位（娱乐挑战 4 位，独立存储，不进普通挑战计数）。
	public static final int MAX_VALUE           = 67108863;
	//2026-11-04：普通挑战 18 → 19（与 MASKS 数量保持一致）。
	public static final int MAX_CHALS           = 19;

	//菜鸟模式（2026-11-11 玩家口径）：同时开启的挑战总数上限；选满后其余挑战条置灰不可点
	public static final int ROOKIE_MAX_CHALLENGES = 7;

	public static final String[] NAME_IDS = {
			"champion_enemies",
			"stronger_bosses",
			"no_food",
			"no_armor",
			"no_healing",
			"no_herbalism",
			"swarm_intelligence",
			"darkness",
			"no_scrolls",
			"chaos_dungeon",
			"affix_challenge",
			"mob_form",
			"monster_horde",
			"dark_star",
			"shackles",
			"midnight_horror",
			"death_countdown",
			"terror_traps",
			"elite_challenge"
	};

	public static final int[] MASKS = {
			CHAMPION_ENEMIES, STRONGER_BOSSES, NO_FOOD, NO_ARMOR, NO_HEALING, NO_HERBALISM, SWARM_INTELLIGENCE, DARKNESS, NO_SCROLLS, CHAOS_DUNGEON, AFFIX_CHALLENGE, MOB_FORM, MONSTER_HORDE,
			DARK_STAR, SHACKLES, MIDNIGHT_HORROR, DEATH_COUNTDOWN, TERROR_TRAPS, ELITE_CHALLENGE
	};

	// ── 娱乐挑战（2026-11-21）：独立展示表 ──────────────────────────────────
	/** 娱乐挑战页的文案键（与 FUN_MASKS 一一对应）。 */
	public static final String[] FUN_NAME_IDS = {
			"fun_zero_score",
			"fun_chaos",
			"fun_dongzhuo",
			"fun_spring"
	};

	public static final int[] FUN_MASKS = {
			FUN_ZERO_SCORE, FUN_CHAOS, FUN_DONGZHUO, FUN_SPRING
	};

	/** 本局是否开启某位娱乐挑战（读 Dungeon 局内快照，局中改设置不生效）。 */
	public static boolean funEnabled( int mask ){
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) {
			return false;
		}
		return (Dungeon.funChallenges & mask) != 0;
	}

	/** 怪物群挑战：第3层起 0→1 的线性进度（第3层 0，第21层 1，封顶） */
	private static float hordeRamp( int depth ){
		if (depth < 3) return 0f;
		return Math.min( 1f, (depth - 3) / 18f );
	}

	/** 怪物群挑战：同层怪物数量倍率（第3层 +10% → 第21层 +200%） */
	public static float hordeMobMultiplier( int depth ){
		if (depth < 3) return 1f;
		return 1f + 0.10f + 1.90f * hordeRamp( depth );
	}

	/** 怪物群挑战：刷新间隔倍率（第3层 +15% → 第21层 +35%，间隔越长刷新越慢） */
	public static float hordeRespawnMultiplier( int depth ){
		if (depth < 3) return 1f;
		return 1f + 0.15f + 0.20f * hordeRamp( depth );
	}

	public static int activeChallenges(){
		return activeChallenges(Dungeon.challenges);
	}

	public static int activeChallenges(int mask){
		int chCount = 0;
		for (int ch : Challenges.MASKS){
			if ((mask & ch) != 0) chCount++;
		}
		return chCount;
	}

	public static boolean isItemBlocked( Item item ){

		if (Dungeon.isChallenged(NO_HERBALISM) && item instanceof Dewdrop){
			return true;
		}

		return false;

	}

}
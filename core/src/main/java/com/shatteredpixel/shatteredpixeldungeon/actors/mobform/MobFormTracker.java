/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 变怪物挑战——形态追踪器（隐藏 Buff，每英雄回合 tick）。
 *
 * 脱战口径（Q10.8 统一）：连续 N 回合无战斗事件 = 脱战；
 * 战斗事件 = 英雄命中敌人 / 受到敌方伤害 / 闪避敌方攻击（与强化石·脱战判定同源调用点）。
 *
 * 职责：
 *  ① 战斗状态 sinceCombat（供巨蛇被动脱战恢复、后续蛇行/快速飞行/灵巧之蛇等读取）；
 *  ② 巨蛇被动：本场战斗每闪避一次 -2 点闪避（最多 -15），脱战 2 回合后恢复；
 *  ③ 老鼠守卫盾：盾池 = 15+等级；近战/投掷（相邻单位）攻击按池吸收；
 *     远程弹道伤害只减伤 50%（不耗池，CONSENSUS 10.3）；池空破碎 → 50+等级×4 回合后重获（10.4）；
 *  ④ 蝇群：永久飞行同步（hero.flying）；
 *  ⑤ 粘咕：免疫腐蚀淤泥/中毒（Buff.immunities 动态声明，随形态即时生效）。
 *
 * 挂载：变形时（MobForm.transformTo → onTransform）＋每英雄回合 ensure 兜底（Hero.act）；
 * 非本挑战/未变形一律自毁，非本挑战运行时零影响。
 */
@SuppressWarnings({"rawtypes"})
public class MobFormTracker extends Buff {

	// ———— 战斗状态 ————
	/** 连续无战斗事件回合数（达到各被动/天赋的"脱战N回合"阈值即视为脱战）。 */
	private int sinceCombat = 0;
	/** 瞬态：本回合内是否发生战斗事件（不参与存档）。 */
	private transient boolean eventThisTurn = false;
	/** 瞬态：本回合待结算闪避次数（不参与存档）。 */
	private transient int dodgePending = 0;
	/** 巨蛇：本场战斗（连续战斗期内）闪避次数。 */
	private int dodgeThisCombat = 0;

	// ———— 老鼠守卫盾 ————
	private boolean shieldInit = false;
	private int shieldPool = 0;
	private boolean shieldBroken = false;
	/** 破盾后剩余重获回合。 */
	private int shieldRecharge = 0;

	// ———— 天赋状态（T14 起） ————
	/** 永久最大生命加成（超爱吃甜等；变形保留）。 */
	private int bonusHT = 0;
	/** 灵巧之蛇：攻速层数（0~10；战斗中每闪避+1层，脱战2回合后每回合-1）。 */
	private int nimbleStacks = 0;
	private transient int nimblePending = 0;
	/** 细菌毒素：命中计数（每5次→下次命中附加中毒）。 */
	private int toxinHits = 0;
	private boolean toxinCharged = false;
	/** 主动技能冷却（天赋名 → 剩余回合；0/缺省=就绪）。 */
	private LinkedHashMap<String,Integer> cooldowns = new LinkedHashMap<>();
	/** 老鼠支援：召唤剩余回合（>0=持续中；到期全体消散并开始冷却）。 */
	private int summonLeft = 0;
	/** 老鼠支援：本次召唤档位（+1→冷却125；+2→冷却100）。 */
	private int summonLv = 0;
	/** 通用召唤计时（按天赋名 → 剩余回合；随存档持久；不随变形清空，保证召唤物按时消散）。 */
	private LinkedHashMap<String,Integer> summonTimers = new LinkedHashMap<>();
	/** 通用计数状态（补全批次天赋效果用；键=稳定字符串，随存档持久；变形时清空）。 */
	private LinkedHashMap<String,Integer> counters = new LinkedHashMap<>();

	/** 是否处于"战斗中"（连续≥5回合无战斗事件=战斗结束；用于坚韧/强化外壳的战斗开始/结束判定）。 */
	private boolean inFight = false;

	/** 骷髅被动达成标记（背包曾≥3把飞斧 → 「格挡」永久变为「德莱文」；跨变形保留，不回退）。 */
	private boolean dravenUnlocked = false;

	/**
	 * 冰霜史莱姆形态被动「战斗开始自动开启冰场」是否已在本局使用过（2026-10-30 玩家口径：全局一次）。
	 * 与 counters 不同：**不随变形清空**，换形态再换回来、读档、复活都保持 → 每局（每追踪器）只自动触发一次。
	 */
	private boolean frostFieldPassiveUsed = false;

	// ———— 开拓者机器人（2026-11-15 新形态 · 中阶池） ————
	/** 非电场电流累计次数（达到3次触发过载）。 */
	private int pioneerElectricHits = 0;
	/** 过载冷却剩余回合（进入过载时重置为20）。 */
	private int pioneerOverloadCd = 0;
	/** 适应性类型：0=无 / 1=物理防御 / 2=魔法抗性。 */
	private int pioneerAdaptType = 0;
	/** 适应性数值（1~4 / 1~6；本场战斗首次受伤时掷点）。 */
	private int pioneerAdaptValue = 0;

	// ———— 蕴魔机器人（2026-12-01 · 中阶池） ————
	/** 当前魔法光球数量（0~2）。 */
	private int robotOrbCount = 0;
	/** 距下一颗光球的累计回合（每 10 回合 +1；过载/充能时加速）。 */
	private int robotOrbTimer = 0;
	/** 过载结束后的锁定回合（20）。 */
	private int robotOverloadCd = 0;
	/** 非电场电流累计次数（达到 3 次进入过载）。 */
	private int robotElectricHits = 0;
	/** 法杖回收累计：光球最小伤害加成（跨变形保留）。 */
	private int robotWandMinBonus = 0;
	/** 法杖回收累计：光球最大伤害加成（跨变形保留）。 */
	private int robotWandMaxBonus = 0;
	/** 魔法汲取累计法伤（跨变形保留）。 */
	private int robotMagicPower = 0;
	/** 魔法屏障本场战斗是否已触发。 */
	private boolean robotBarrierUsed = false;

	// ———— 矿洞蜘蛛（2026-12-01 · 中阶池） ————
	/** 自己生成的蜘蛛网：cell → 剩余回合（用于「强化束缚 / 蛛网之下」归属判定）。 */
	private LinkedHashMap<Integer,Integer> spiderWebs = new LinkedHashMap<>();
	/** 蜘网铺路：桥格 → 1（原本为深渊/不可通行）；用于结束/读档时复原。 */
	private LinkedHashMap<Integer,Integer> spiderBridge = new LinkedHashMap<>();
	/** 蜘网铺路剩余回合。 */
	private int spiderBridgeLeft = 0;
	/** 蜘网铺路所在楼层（换层即失效）。 */
	private int spiderBridgeDepth = -1;

	/** 桥格静态镜像（供 Level.updateCellFlags / occupyCell / Char.speed 高频只读）。 */
	private static final HashSet<Integer> BRIDGE_CELLS = new HashSet<>();

	{
		//整局成长/进度都在本追踪器里（永久最大生命、灵巧层数、毒素计数、主动技冷却、
		//召唤计时、按形态的通用计数）。进宝库与安卡复活会走 Hero.live() 清除非持久 buff，
		//不加这一行会全部重置：召唤物永不消散、冷却白刷、永久最大生命丢失。
		revivePersists = true;
	}

	// ==================== 静态入口（核心文件调用；全部内建硬门槛） ====================

	/** 每英雄回合兜底挂载（变形/读档/复活后缺失时补挂；非本挑战/未变形直接跳过）。 */
	public static void ensure( Hero hero ){
		if (hero == null || !MobForm.isTransformed( hero )){
			return;
		}
		Buff.affect( hero, MobFormTracker.class );
	}

	/** 变换形态时调用：重置形态专属状态（盾池/闪避衰减），即时同步飞行并清理粘咕免疫的既有状态。 */
	public static void onTransform( Hero hero, MobKind kind ){
		if (hero == null){
			return;
		}
		MobFormTracker t = Buff.affect( hero, MobFormTracker.class );
		t.dodgeThisCombat = 0;
		t.dodgePending = 0;
		t.shieldInit = false;
		t.shieldBroken = false;
		t.shieldRecharge = 0;
		//换树：旧形态主动技能冷却全部作废
		t.cooldowns.clear();
		//换树：旧形态天赋的通用计数状态清空
		t.counters.clear();
		//矮人武僧：换形态时移除"持续到战斗结束"的蓄能护盾（2026-10-15）
		Buff.detach( hero, MobTalentFuncs.MonkCombatShield.class );
		//换树：战斗追踪与形态专属状态一并复位（坚韧/强化外壳/缩壳/锁链鞭打/进食狂暴）
		t.inFight = false;
		//换树：开拓者机器人的电流累计/过载冷却/适应性一并复位
		t.pioneerElectricHits = 0;
		t.pioneerOverloadCd = 0;
		t.pioneerAdaptType = 0;
		t.pioneerAdaptValue = 0;
		//换树：蕴魔机器人（2026-12-01）的光球/过载/屏障状态复位（法杖回收/法伤累计跨形态保留）
		t.robotOrbCount = 0;
		t.robotOrbTimer = 0;
		t.robotOverloadCd = 0;
		t.robotElectricHits = 0;
		t.robotBarrierUsed = false;
		Buff.detach( hero, MobTalentFuncs.RobotOverload.class );
		Buff.detach( hero, MobTalentFuncs.RobotBombardTracker.class );
		try {
			com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.removeRing();
			com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.removeMark();
		} catch (Throwable ignored){
		}
		//换树：矿洞蜘蛛（2026-12-01）自己生成的网与蜘网铺路桥全部清理并复原地形
		t.spiderWebs.clear();
		clearSpiderBridge( hero );
		MobTalentFuncs.onTransformCleanup( hero );
		//蝇群：变形即时进入飞行（离开飞行形态时若无法术漂浮则同步解除）
		syncFlying( hero );
		//粘咕：变形即时净化身上已有的腐蚀淤泥/中毒
		if (kind == MobKind.GOO){
			Buff.detach( hero, Ooze.class );
			Buff.detach( hero, Poison.class );
		}
		//小能量史莱姆：变形即时挂载能量值（0~20，状态栏可见；离开该形态由 MobEnergy.act 自毁）
		if (kind == MobKind.SMALL_ENERGY_SLIME){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEnergy.class );
		}
		//蛇王：离开该形态时清理蛇群召唤物与蜕皮禁锢
		if (kind != MobKind.SNAKE_KING){
			MobTalentFuncs.expireSnakeSwarms();
			Buff.detach( hero, MoltPose.class );
		}
		//狙击守卫：进入形态时记录当前楼层（避免刚变形态就误判为“新地图”）；
		//若在战斗中变形，则立刻初始化本场投掷计数器（首投/穿墙可用）。
		if (kind == MobKind.SNIPER_GUARD){
			MobTalentFuncs.initSniperFloor( hero );
			if (inFightOf( hero )){
				MobTalentFuncs.ensureSniperCombat( hero );
			}
		}
	}

	/** 战斗事件：英雄命中敌人 / 受到敌方伤害（由 Hero 既有战斗判定同源处调用）。 */
	public static void markCombatEvent( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.eventThisTurn = true;
		}
	}

	/** 闪避敌方攻击（由 Char/Hero 既有闪避钩子调用）：战斗事件 + 巨蛇衰减计数 + 灵巧之蛇蓄层。 */
	public static void markDodge( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.eventThisTurn = true;
			t.dodgePending++;
			//灵巧之蛇：闪避蓄层（上限10，结算在 act）
			if (MobTalentFuncs.levelOf( hero, MobTalent.SNAKE_NIMBLE ) > 0){
				t.nimblePending++;
			}
		}
	}

	/** 巨蛇被动：当前闪避衰减值（每闪避 -2，最多 -15）。 */
	public static int snakeDecay( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return 0;
		}
		return Math.min( 15, t.dodgeThisCombat * 2 );
	}

	/** 灵巧之蛇：当前攻速层数（0~10）。 */
	public static int nimbleStacks( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.nimbleStacks;
	}

	/** 脱战计数（连续无战斗事件回合数；供蛇行/快速飞行等"脱战N回合"判断）。 */
	public static int sinceCombatOf( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.sinceCombat;
	}

	/** 是否处于"战斗中"（连续≥5回合无战斗事件=脱战；供重盾类天赋/被动读取）。 */
	public static boolean inFightOf( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.inFight;
	}

	/** 永久最大生命加成（超爱吃甜等）。 */
	public static int bonusHT( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.bonusHT;
	}

	/** 骷髅被动是否已达成（跨变形保留的持久标记）。 */
	public static boolean dravenUnlocked( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.dravenUnlocked;
	}

	/** 置位骷髅被动达成标记（首次达成时调用；之后永久保留）。 */
	public static void setDravenUnlocked( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.dravenUnlocked = true;
		}
	}

	/** 冰霜史莱姆被动冰场是否已在本局自动触发过（跨形态切换保留）。 */
	public static boolean frostFieldPassiveUsed( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.frostFieldPassiveUsed;
	}

	/** 置位冰霜史莱姆被动冰场的「全局已用」标记（本局不再自动触发）。 */
	public static void setFrostFieldPassiveUsed( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.frostFieldPassiveUsed = true;
		}
	}

	// ———— 开拓者机器人：电流累计 / 过载冷却 / 适应性 ————

	/** 非电场电流累计次数。 */
	public static int pioneerElectricHits( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.pioneerElectricHits;
	}

	/** 累加一次非电场电流伤害，返回累计值。 */
	public static int addPioneerElectricHit( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return 0;
		}
		t.pioneerElectricHits++;
		return t.pioneerElectricHits;
	}

	/** 清空电流累计（进入过载/换形态时）。 */
	public static void resetPioneerElectricHits( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.pioneerElectricHits = 0;
		}
	}

	/** 过载冷却剩余回合（0=就绪）。 */
	public static int pioneerOverloadCooldown( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.pioneerOverloadCd );
	}

	/** 设置过载冷却（进入过载时置20）。 */
	public static void setPioneerOverloadCooldown( Hero hero, int turns ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.pioneerOverloadCd = Math.max( 0, turns );
		}
	}

	/** 适应性类型：0=无 / 1=物理防御 / 2=魔法抗性。 */
	public static int pioneerAdaptType( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.pioneerAdaptType;
	}

	/** 适应性数值（0=未触发）。 */
	public static int pioneerAdaptValue( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.pioneerAdaptValue;
	}

	/** 记录本场战斗的适应性类型与数值。 */
	public static void setPioneerAdapt( Hero hero, int type, int value ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.pioneerAdaptType = type;
			t.pioneerAdaptValue = Math.max( 0, value );
		}
	}

	/** 脱战/换形态：清除适应性。 */
	public static void resetPioneerAdapt( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.pioneerAdaptType = 0;
			t.pioneerAdaptValue = 0;
		}
	}

	/** 永久最大生命加成并同步 HT/HP（变形后的 HT 重算会自动带上本加成）。 */
	public static void addBonusHT( Hero hero, int amount ){
		MobFormTracker t = tracker( hero );
		if (t == null || amount <= 0){
			return;
		}
		t.bonusHT += amount;
		hero.updateHT( false );
		hero.HP = Math.min( hero.HT, hero.HP + amount );
	}

	// ==================== 蕴魔机器人（2026-12-01 · 中阶池） ====================

	/** 当前魔法光球数量（0~2）。 */
	public static int robotOrbCount( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, Math.min( 2, t.robotOrbCount ) );
	}

	/** 设置魔法光球数量（0~2）。 */
	public static void setRobotOrbCount( Hero hero, int count ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.robotOrbCount = Math.max( 0, Math.min( 2, count ) );
		}
	}

	/** 产球计时（返回当前值）。 */
	public static int robotOrbTimer( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.robotOrbTimer );
	}

	/** 设置产球计时。 */
	public static void setRobotOrbTimer( Hero hero, int turns ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.robotOrbTimer = Math.max( 0, turns );
		}
	}

	/** 过载结束后的锁定剩余回合（0=可再次触发）。 */
	public static int robotOverloadCooldown( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.robotOverloadCd );
	}

	/** 设置过载锁定回合（进入过载结束时置 20）。 */
	public static void setRobotOverloadCooldown( Hero hero, int turns ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.robotOverloadCd = Math.max( 0, turns );
		}
	}

	/** 非电场电流累计次数。 */
	public static int robotElectricHits( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : t.robotElectricHits;
	}

	/** 累加一次非电场电流伤害，返回累计值。 */
	public static int addRobotElectricHit( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return 0;
		}
		t.robotElectricHits++;
		return t.robotElectricHits;
	}

	/** 清空电流累计。 */
	public static void resetRobotElectricHits( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.robotElectricHits = 0;
		}
	}

	/** 法杖回收：光球最小伤害累计加成（跨变形保留）。 */
	public static int robotWandMinBonus( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.robotWandMinBonus );
	}

	/** 法杖回收：光球最大伤害累计加成（跨变形保留）。 */
	public static int robotWandMaxBonus( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.robotWandMaxBonus );
	}

	/** 法杖回收：累加光球 min/max 加成。 */
	public static void addRobotWandBonus( Hero hero, int min, int max ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return;
		}
		t.robotWandMinBonus = Math.max( 0, t.robotWandMinBonus + Math.max( 0, min ) );
		t.robotWandMaxBonus = Math.max( 0, t.robotWandMaxBonus + Math.max( 0, max ) );
	}

	/** 魔法汲取：累计法伤（跨变形保留）。 */
	public static int robotMagicPower( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.robotMagicPower );
	}

	/** 魔法汲取：累加法伤。 */
	public static void addRobotMagicPower( Hero hero, int amount ){
		MobFormTracker t = tracker( hero );
		if (t != null && amount > 0){
			t.robotMagicPower += amount;
		}
	}

	/** 魔法屏障：本场战斗是否已触发。 */
	public static boolean robotBarrierUsed( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.robotBarrierUsed;
	}

	/** 魔法屏障：标记本场战斗已触发。 */
	public static void setRobotBarrierUsed( Hero hero, boolean used ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.robotBarrierUsed = used;
		}
	}

	// ==================== 矿洞蜘蛛（2026-12-01 · 中阶池） ====================

	/** 记录一个自己生成的蜘蛛网（cell → 剩余回合）。 */
	public static void addSpiderWeb( Hero hero, int cell, int turns ){
		MobFormTracker t = tracker( hero );
		if (t != null && cell >= 0){
			t.spiderWebs.put( cell, Math.max( 1, turns ) );
		}
	}

	/** 某格是否为自己生成的蜘蛛网（剩余回合 > 0）。 */
	public static boolean isOwnSpiderWeb( Hero hero, int cell ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return false;
		}
		Integer left = t.spiderWebs.get( cell );
		return left != null && left > 0;
	}

	/** 自己生成的蜘蛛网剩余回合（0=无）。 */
	public static int spiderWebLeft( Hero hero, int cell ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return 0;
		}
		Integer left = t.spiderWebs.get( cell );
		return left == null ? 0 : Math.max( 0, left );
	}

	/** 自己生成的蜘蛛网逐回合递减并清理过期项。 */
	public static void tickSpiderWebs( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null || t.spiderWebs.isEmpty()){
			return;
		}
		Iterator<Map.Entry<Integer,Integer>> it = t.spiderWebs.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<Integer,Integer> e = it.next();
			int left = e.getValue() - 1;
			if (left <= 0){
				it.remove();
			} else {
				e.setValue( left );
			}
		}
	}

	/** 清空自己生成的蜘蛛网（变形/换层）。 */
	public static void clearSpiderWebs( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.spiderWebs.clear();
		}
	}

	/** 蜘网铺路剩余回合（0=无桥）。 */
	public static int spiderBridgeLeft( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.spiderBridgeLeft );
	}

	/**
	 * 开启蜘网铺路桥：记录路径格、持续回合与楼层，并让桥格可通行。
	 * @param cells 路径格（含起点/终点，可含悬崖）
	 */
	public static void startSpiderBridge( Hero hero, java.util.List<Integer> cells, int turns ){
		MobFormTracker t = tracker( hero );
		if (t == null || cells == null || cells.isEmpty()){
			return;
		}
		//先清掉旧桥（复原旧桥格）
		java.util.ArrayList<Integer> old = new java.util.ArrayList<>( t.spiderBridge.keySet() );
		clearSpiderBridgeOnly( t );
		restoreBridgeFlags( old );
		for (int cell : cells){
			if (cell < 0){
				continue;
			}
			int flag = 0;
			if (Dungeon.level != null && cell < Dungeon.level.length()){
				//记录原本是否为深渊/不可通行（用于结束时复原）
				if (Dungeon.level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM
						|| Dungeon.level.pit[cell]
						|| !Dungeon.level.passable[cell]){
					flag = 1;
				}
			}
			t.spiderBridge.put( cell, flag );
		}
		t.spiderBridgeLeft = Math.max( 1, turns );
		t.spiderBridgeDepth = Dungeon.depth;
		rebuildBridgeCells( t );
		applyBridgeFlags();
	}

	/** 桥是否处于持续中（当前楼层）。 */
	public static boolean spiderBridgeActive( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.spiderBridgeLeft > 0 && t.spiderBridgeDepth == Dungeon.depth;
	}

	/** 该格是否为蜘蛛桥（供 Level/Char 高频只读；网被火焰烧毁后自动失效）。 */
	public static boolean isSpiderBridgeCell( int cell ){
		if (!BRIDGE_CELLS.contains( cell )){
			return false;
		}
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()){
			return false;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
				.volumeAt( cell, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) > 0;
	}

	/** 桥格上的敌人移速 -50%（供 Char.speed）。 */
	public static boolean spiderBridgeSlows( Char ch ){
		return ch != null
				&& ch.alignment == Char.Alignment.ENEMY
				&& isSpiderBridgeCell( ch.pos );
	}

	/** 蜘网铺路逐回合递减；到期复原桥格（若英雄仍在深渊格上则坠落）。 */
	public static void tickSpiderBridge( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null || t.spiderBridgeLeft <= 0){
			return;
		}
		//火焰烧毁的桥格立即失效（悬崖格若英雄正站在上面则坠落）
		if (Dungeon.level != null && !t.spiderBridge.isEmpty()){
			java.util.ArrayList<Integer> burned = new java.util.ArrayList<>();
			for (int c : t.spiderBridge.keySet()){
				if (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
						.volumeAt( c, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) <= 0){
					burned.add( c );
				}
			}
			if (!burned.isEmpty()){
				boolean heroOnBurnedChasm = false;
				for (int c : burned){
					t.spiderBridge.remove( c );
					BRIDGE_CELLS.remove( c );
					Dungeon.level.updateCellFlags( c );
					if (hero.pos == c && !hero.flying
							&& (Dungeon.level.map[c] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM
								|| Dungeon.level.pit[c])){
						heroOnBurnedChasm = true;
					}
				}
				if (heroOnBurnedChasm){
					com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall( hero.pos );
					return;
				}
			}
		}
		//换层即失效并复原
		if (t.spiderBridgeDepth != Dungeon.depth){
			java.util.ArrayList<Integer> old = new java.util.ArrayList<>( t.spiderBridge.keySet() );
			clearSpiderBridgeOnly( t );
			restoreBridgeFlags( old );
			return;
		}
		if (--t.spiderBridgeLeft > 0){
			return;
		}
		//到期：先复原桥格，再处理站在深渊上的英雄
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>( t.spiderBridge.keySet() );
		clearSpiderBridgeOnly( t );
		restoreBridgeFlags( cells );
		if (Dungeon.level != null && hero.pos >= 0 && !hero.flying && cells.contains( hero.pos )
				&& (Dungeon.level.map[hero.pos] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM
					|| Dungeon.level.pit[hero.pos])){
			com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall( hero.pos );
		}
	}

	/** 清空桥数据（不改 Level flags；调用方需 rebuild+apply）。 */
	private static void clearSpiderBridgeOnly( MobFormTracker t ){
		t.spiderBridge.clear();
		t.spiderBridgeLeft = 0;
		t.spiderBridgeDepth = -1;
	}

	/**
	 * 换层前清理（Level.beforeTransition 调用）：复原旧楼桥格并清空自己生成的网记录，
	 * 避免旧楼层 cell 下标在新楼层生成期被误判为桥格。
	 */
	public static void onLevelExit( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			BRIDGE_CELLS.clear();
			return;
		}
		t.spiderWebs.clear();
		clearSpiderBridge( hero );
	}

	/** 新局/流程切换：清空静态桥格镜像（Dungeon.init 调用）。 */
	public static void resetStaticBridge(){
		BRIDGE_CELLS.clear();
	}

	/** 桥状态清空（变形/换层/离开形态）。 */
	public static void clearSpiderBridge( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return;
		}
		java.util.ArrayList<Integer> old = new java.util.ArrayList<>( t.spiderBridge.keySet() );
		clearSpiderBridgeOnly( t );
		restoreBridgeFlags( old );
	}

	/** 由 buff 实例重建静态桥格集合。 */
	private static void rebuildBridgeCells( MobFormTracker t ){
		BRIDGE_CELLS.clear();
		if (t != null){
			BRIDGE_CELLS.addAll( t.spiderBridge.keySet() );
		}
	}

	/** 复原旧桥格的 passable（先清静态集合，再逐格重建 flags；Web 的 solid 由 Blob 重新写入）。 */
	private static void restoreBridgeFlags( java.util.Collection<Integer> old ){
		BRIDGE_CELLS.clear();
		if (Dungeon.level == null || old == null){
			return;
		}
		for (int cell : old){
			if (cell >= 0 && cell < Dungeon.level.length()){
				Dungeon.level.updateCellFlags( cell );
			}
		}
	}

	/**
	 * 应用桥格的临时可通行标记：桥格 passable=true、visited/mapped=true，
	 * 让英雄可以连续寻路通过；结束时空调用 updateCellFlags 复原。
	 */
	private static void applyBridgeFlags(){
		if (Dungeon.level == null){
			return;
		}
		for (int cell : BRIDGE_CELLS){
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			Dungeon.level.passable[cell] = true;
			Dungeon.level.visited[cell] = true;
			Dungeon.level.mapped[cell] = true;
			Dungeon.level.updateCellFlags( cell );
		}
	}

	/** 细菌毒素：命中计数（返回 true 表示本次命中应附加中毒）。 */
	public static boolean toxinChargedOnHit( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return false;
		}
		if (t.toxinCharged){
			t.toxinCharged = false;
			return true;
		}
		t.toxinHits++;
		if (t.toxinHits >= 5){
			t.toxinHits = 0;
			t.toxinCharged = true;
		}
		return false;
	}

	/** 主动技能冷却剩余回合（0=就绪）。 */
	public static int cooldownOf( Hero hero, MobTalent talent ){
		MobFormTracker t = tracker( hero );
		if (t == null || talent == null){
			return 0;
		}
		Integer v = t.cooldowns.get( talent.name() );
		return v == null ? 0 : Math.max( 0, v );
	}

	/** 设置主动技能冷却（回合）。 */
	public static void setCooldown( Hero hero, MobTalent talent, int turns ){
		MobFormTracker t = tracker( hero );
		if (t == null || talent == null){
			return;
		}
		t.cooldowns.put( talent.name(), Math.max( 0, turns ) );
	}

	/** 清空主动技能冷却（变形换树时调用）。 */
	public static void clearCooldowns( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t != null){
			t.cooldowns.clear();
		}
	}

	/**
	 * 秘术冲拳（2026-12-01 修复）：按「剩余冷却的百分比」削减怪物技能书的全部主动技能冷却。
	 * 每个技能至少削减 1 回合；减到 0 立即移除（就绪）。非本挑战/未变形零影响。
	 */
	public static void reduceAllCooldowns( Hero hero, float pct ){
		MobFormTracker t = tracker( hero );
		if (t == null || pct <= 0f || t.cooldowns.isEmpty()){
			return;
		}
		Iterator<Map.Entry<String,Integer>> it = t.cooldowns.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<String,Integer> e = it.next();
			int left = e.getValue();
			if (left <= 0){
				it.remove();
				continue;
			}
			int now = left - Math.max( 1, Math.round( left * pct ) );
			if (now <= 0){
				it.remove();
			} else {
				e.setValue( now );
			}
		}
	}

	/**
	 * 冰霜法典（2026-12-01）：按固定回合数削减怪物技能书的全部主动技能冷却。
	 * 与秘术冲拳的百分比口径区分；减到 0 立即移除（就绪）。
	 */
	public static void reduceAllCooldownsBy( Hero hero, int turns ){
		MobFormTracker t = tracker( hero );
		if (t == null || turns <= 0 || t.cooldowns.isEmpty()){
			return;
		}
		Iterator<Map.Entry<String,Integer>> it = t.cooldowns.entrySet().iterator();
		while (it.hasNext()){
			Map.Entry<String,Integer> e = it.next();
			int left = e.getValue();
			if (left <= 0){
				it.remove();
				continue;
			}
			int now = left - Math.min( turns, left );
			if (now <= 0){
				it.remove();
			} else {
				e.setValue( now );
			}
		}
	}

	// ———— 通用计数状态（补全批次天赋用；只读/写入均须已变形） ————

	/** 读取计数（未变形/不存在=0）。 */
	public static int counter( Hero hero, String key ){
		MobFormTracker t = tracker( hero );
		if (t == null || key == null){
			return 0;
		}
		Integer v = t.counters.get( key );
		return v == null ? 0 : v;
	}

	/** 写入计数。 */
	public static void setCounter( Hero hero, String key, int value ){
		MobFormTracker t = tracker( hero );
		if (t == null || key == null){
			return;
		}
		t.counters.put( key, value );
	}

	/** 累加计数并返回新值。 */
	public static int addCounter( Hero hero, String key, int delta ){
		MobFormTracker t = tracker( hero );
		if (t == null || key == null){
			return 0;
		}
		int v = counter( hero, key ) + delta;
		t.counters.put( key, v );
		return v;
	}

	/** 老鼠支援：召唤剩余回合（0=无召唤进行中）。 */
	public static int summonLeft( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t == null ? 0 : Math.max( 0, t.summonLeft );
	}

	/** 老鼠支援：开始召唤计时（持续时间到后才开始冷却）。 */
	public static void startSummon( Hero hero, int turns, int lv ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return;
		}
		t.summonLeft = Math.max( 0, turns );
		t.summonLv = lv;
	}

	/** 老鼠支援：减少召唤剩余回合（保留至少 1 回合，避免提前归零后不再触发消散）。 */
	public static void reduceSummonLeft( Hero hero, int amount ){
		MobFormTracker t = tracker( hero );
		if (t == null || amount <= 0 || t.summonLeft <= 0){
			return;
		}
		t.summonLeft = Math.max( 1, t.summonLeft - amount );
	}

	/** 通用召唤计时：读取某天赋的召唤剩余回合（0=无召唤进行中）。 */
	public static int summonTimer( Hero hero, MobTalent talent ){
		MobFormTracker t = tracker( hero );
		if (t == null || talent == null){
			return 0;
		}
		Integer v = t.summonTimers.get( talent.name() );
		return v == null ? 0 : Math.max( 0, v );
	}

	/** 通用召唤计时：设置某天赋的召唤剩余回合。 */
	public static void setSummonTimer( Hero hero, MobTalent talent, int turns ){
		MobFormTracker t = tracker( hero );
		if (t == null || talent == null){
			return;
		}
		t.summonTimers.put( talent.name(), Math.max( 0, turns ) );
	}

	/** 老鼠守卫盾：受击结算（返回穿透到生命值的剩余伤害）。 */
	public static int guardAbsorb( Hero hero, int dmg, Object src ){
		MobFormTracker t = tracker( hero );
		if (t == null || dmg <= 0){
			return dmg;
		}
		//受攻击即战斗事件（盾全额挡下时不会走到 Hero.damage 尾部的战斗事件标记，这里先记）
		t.eventThisTurn = true;
		if (t.shieldBroken){
			return dmg;
		}
		if (!t.shieldInit){
			t.shieldPool = maxShield( hero );
			t.shieldInit = true;
		}
		//远程弹道：只减伤 50%（CONSENSUS 10.3：非全额格挡、不消耗盾池）
		if (MobFormHooks.isRangedProjectile( src, hero )){
			return dmg / 2;
		}
		//近战/投掷（相邻单位接触攻击）：按盾池吸收
		if (src instanceof Char){
			int absorbed = Math.min( t.shieldPool, dmg );
			if (absorbed <= 0){
				return dmg;
			}
			t.shieldPool -= absorbed;
			if (t.shieldPool <= 0){
				t.shieldBroken = true;
				t.shieldRecharge = 50 + hero.lvl * 4;
				GLog.w( "你的盾牌被击碎了！（" + t.shieldRecharge + " 回合后重新获得）" );
			}
			//鼠守卫·防守转化：按实际格挡量累计（硬门槛在实现内）；盾破时在累计完成后统一结算
			MobTalentFuncs.onShieldAbsorb( hero, absorbed );
			if (t.shieldBroken){
				MobTalentFuncs.onShieldBreak( hero );
			}
			return dmg - absorbed;
		}
		return dmg;
	}

	/** 盾池上限 = 15 + 英雄等级 + 天赋「强化盾牌」加值（+5/+10） + 天赋「叹息之盾」加值（+10/+20）。 */
	public static int maxShield( Hero hero ){
		return 15 + (hero == null ? 0 : hero.lvl)
				+ (hero == null ? 0 : MobTalentFuncs.guardShieldBonus( hero ))
				+ (hero == null ? 0 : MobTalentFuncs.guardSighShieldBonus( hero ));
	}

	/**
	 * 鼠守卫盾是否处于破碎状态（供模型/头像切换无盾外观：场景 sprite 与左下角头像轮询此值）。
	 * 非变身/非鼠守卫形态恒 false（其他形态不会消耗盾池）。
	 */
	public static boolean shieldDown( Hero hero ){
		MobFormTracker t = tracker( hero );
		return t != null && t.shieldBroken;
	}

	/**
	 * 当前盾池值（供头顶盾条 UI 显示）：未初始化（尚未受击）视为满盾，
	 * 破盾充能期为 0；非鼠守卫形态返回 0（UI 侧还需形态判定）。
	 */
	public static int shieldPoolOf( Hero hero ){
		MobFormTracker t = tracker( hero );
		if (t == null){
			return 0;
		}
		if (t.shieldBroken){
			return 0;
		}
		return t.shieldInit ? t.shieldPool : maxShield( hero );
	}

	/** 取追踪器；非本挑战/未变形返回 null（只读路径，不产生副作用）。 */
	private static MobFormTracker tracker( Hero hero ){
		if (hero == null || !MobForm.isTransformed( hero )){
			return null;
		}
		return hero.buff( MobFormTracker.class );
	}

	/** 永久飞行同步（读 MobFormHooks.permanentFlying）：蝇群置 flying；离开飞行形态时只在无浮空 Buff 时解除。 */
	private static void syncFlying( Hero hero ){
		if (hero == null){
			return;
		}
		if (MobFormHooks.permanentFlying( hero )){
			hero.flying = true;
		} else if (hero.flying && hero.buff( Levitation.class ) == null){
			hero.flying = false;
		}
	}

	// ==================== Buff 本体 ====================

	@Override
	public boolean act(){
		Hero hero = target instanceof Hero ? (Hero) target : null;
		//自检兜底：非英雄/死亡/非本挑战/未变形 → 清掉本追踪器设的飞行后自毁
		if (hero == null || !hero.isAlive() || !MobForm.isTransformed( hero )){
			syncFlying( hero );
			detach();
			return true;
		}

		MobKind kind = MobForm.currentKind( hero );

		//战斗事件 → 脱战计数清零；否则累计
		if (eventThisTurn){
			eventThisTurn = false;
			sinceCombat = 0;
			//战斗开始：脱战状态下发生首个战斗事件（坚韧/强化外壳触发点）
			if (!inFight){
				inFight = true;
				MobTalentFuncs.onCombatStart( hero );
			}
		} else if (sinceCombat < 5){
			sinceCombat++;
		}
		//战斗结束：连续 5 回合无战斗事件（玩家 2026-10-13 裁定）
		if (inFight && sinceCombat >= 5){
			inFight = false;
			MobTalentFuncs.onCombatEnd( hero );
		}

		//闪避结算（本回合的闪避事件统一计入本场战斗计数）
		while (dodgePending > 0){
			dodgePending--;
			dodgeThisCombat++;
		}

		//巨蛇被动：脱战 2 回合后恢复闪避衰减
		if ((kind == MobKind.SNAKE || kind == MobKind.SNAKE_KING)
				&& sinceCombat >= 2 && dodgeThisCombat > 0){
			dodgeThisCombat = 0;
		}

		//灵巧之蛇：闪避蓄层（上限10）；脱战2回合后每回合衰减1层
		while (nimblePending > 0){
			nimblePending--;
			if (nimbleStacks < 10){
				nimbleStacks++;
			}
		}
		if (sinceCombat >= 2 && nimbleStacks > 0){
			nimbleStacks--;
		}

		//主动技能冷却递减
		if (!cooldowns.isEmpty()){
			Iterator<Map.Entry<String,Integer>> it = cooldowns.entrySet().iterator();
			while (it.hasNext()){
				Map.Entry<String,Integer> e = it.next();
				int left = e.getValue() - 1;
				if (left <= 0){
					it.remove();
				} else {
					e.setValue( left );
				}
			}
		}

		//开拓者机器人：过载冷却递减 + 进入电场立即过载（冷却中不触发）
		if (kind == MobKind.PIONEER_ROBOT){
			if (pioneerOverloadCd > 0){
				pioneerOverloadCd--;
			}
			if (pioneerOverloadCd <= 0
					&& !MobTalentFuncs.pioneerOverloaded( hero )
					&& com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs
							.electricAt( hero.pos )){
				MobTalentFuncs.triggerPioneerOverload( hero, true );
			}
		}

		//蕴魔机器人（2026-12-01 新形态）：光球/过载/充电/魔法屏障
		if (kind == MobKind.MAGIC_ROBOT){
			MobTalentFuncs.onTrackerTickMagicBot( hero );
		}
		//矿洞蜘蛛（2026-12-01 新形态）：自己生成的网 / 蜘网铺路桥
		if (kind == MobKind.MINE_SPIDER){
			MobTalentFuncs.onTrackerTickMineSpider( hero );
		}

		//天赋补全：周期结算（蟹·坚硬外壳 / 史莱姆·复生+2 / 粘咕·水之滋润与粘液增生绿露珠时效）
		MobTalentFuncs.onTrackerTickCrab( hero );
		//巨钳螃蟹（2026-10-26 新怪）：康住冷却递减 + 钳住不相邻处理
		MobTalentFuncs.onTrackerTickGreatCrab( hero, inFight );
		MobTalentFuncs.onTrackerTickSlime( hero );
		MobTalentFuncs.onTrackerTickGoo( hero );
		//寄居蟹·水生生物：水上周期回血（脱战翻倍）
		MobTalentFuncs.onTrackerTickHermit( hero, inFight );
		//监狱守卫·贪婪进食+2：2回合内恢复6%最大生命
		MobTalentFuncs.onTrackerTickPrison( hero );
		//腐臭老鼠·被动毒雾每8回合重复 / 强健体魄+2 分次回血
		MobTalentFuncs.onTrackerTickFetid( hero );
		//豺狼重盾手·燃盾打击计时 / 燃尽核心被动冷却
		MobTalentFuncs.onTrackerTickShieldbearer( hero );
		//硬甲尖刺僵尸·硬化累积 + 带刺玫瑰进层判定（中阶池 · 2026-10-14）
		MobTalentFuncs.onTrackerTickSpike( hero, inFight );
		//DM-300·蓄能闪电累计（中阶池 · 2026-10-14）
		MobTalentFuncs.onTrackerTickDm( hero );
		//新增形态（黄金老鼠守卫 / 小能量史莱姆 / 鼠王）周期结算（2026-10-14）
		MobTalentFuncs.onTrackerTickNewForms( hero );
		//僵尸来袭（2026-10-15 新怪）：每4回合触发一波增援 + 召唤单位持续计时
		MobTalentFuncs.onTrackerTickZombieRaid( hero );
		//矮人武僧（2026-10-15 新怪）：腾空踢落点结算
		MobTalentFuncs.onTrackerTickMonk( hero );
		//雪原哥布林（2026-10-18 新怪）：冲锋（朝敌移动延长速度）
		MobTalentFuncs.onTrackerTickGoblinCharge( hero );
		//雪原哥布林·有备无患：复制体计时（到期/换形态即移除）
		MobTalentFuncs.onTrackerTickSpearCopy( hero );
		//雪山大脚怪·千年血脉（2026-10-19 新形态）：血量<50% 触发、跨 2 楼层冷却
		MobTalentFuncs.onTrackerTickAncientBlood( hero, inFight );
		//小能量史莱姆：能量值兜底挂载（变形/读档后缺失时；离开该形态由 MobEnergy.act 自毁）
		if (kind == MobKind.SMALL_ENERGY_SLIME){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEnergy.class );
		}

		//老鼠守卫：破盾重获（50+等级×4 回合）
		if (shieldBroken && --shieldRecharge <= 0){
			shieldBroken = false;
			shieldInit = true;
			shieldPool = maxShield( hero );
			GLog.i( "你的盾牌已重新获得" );
		}

		//老鼠支援：召唤持续计时；到期全体消散并开始冷却（持续时间到后才开始冷却）
		if (summonLeft > 0 && --summonLeft <= 0){
			MobTalentFuncs.expireSummonedRats();
			GLog.i( "老鼠支援：召唤鼠已消散" );
			setCooldown( hero, MobTalent.RAT_SUPPORT, (summonLv >= 2) ? 100 : 125 );
		}

		//主动技能装置兜底补发（读档/失去背包后缺失时；背包满则下次再试）
		MobForm.ensureSkillItem( hero );
		//雪山大脚怪（2026-10-19）：臻冰之棒兜底（不可卸下/不可消除 → 每回合重申）
		MobForm.ensureHailIceRod( hero );

		//蝇群：永久飞行同步（浮空法术/坠落等外部改写后兜底纠正）
		syncFlying( hero );
		//狙击守卫：进入新楼层额外刷新小份口粮（每层一次）
		MobTalentFuncs.onSniperFloorTick( hero );

		spend( TICK );
		return true;
	}

	/** 粘咕形态：免疫腐蚀淤泥（Ooze）与中毒（Poison）；超巨型史莱姆形态：免疫毒雾（ToxicGas，
	 *  复用 SuperGiantSlime"自产毒雾不伤自身"口径——否则毒雾主动技会伤到自己）。随形态切换即时生效。 */
	@Override
	public HashSet<Class> immunities(){
		HashSet<Class> set = super.immunities();
		if (target instanceof Hero){
			MobKind kind = MobForm.currentKind( (Hero) target );
			if (kind == MobKind.GOO){
				set.add( Ooze.class );
				set.add( Poison.class );
			} else if (kind == MobKind.SUPER_SLIME){
				set.add( ToxicGas.class );
			} else if (kind == MobKind.FETID_RAT){
				//腐臭老鼠：自身释放的毒雾不伤自身（被动/主动毒雾均免疫）
				set.add( ToxicGas.class );
			}
			//史莱姆王·毒伤：免疫中毒（天赋；硬门槛在实现内）
			if (MobTalentFuncs.kingPoisonImmune( (Hero) target )){
				set.add( Poison.class );
			}
			//僵尸·行尸走肉：免疫中毒BUFF（天赋；硬门槛在实现内）
			if (MobTalentFuncs.zombiePoisonImmune( (Hero) target )){
				set.add( Poison.class );
			}
			//开拓者机器人·铁头：免疫中毒BUFF（+2 的中毒伤害免疫由伤害钩子结算）
			if (MobTalentFuncs.pioneerIronHeadPoisonBuffImmune( (Hero) target )){
				set.add( Poison.class );
			}
			//雪原哥布林·棉衣：+1 免疫冰冻（Frost）；+2 另免疫冰面减速（Chill 冻伤，硬门槛在实现内）
			if (MobTalentFuncs.goblinFreezeImmune( (Hero) target )){
				set.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class );
			}
			if (MobTalentFuncs.goblinChillImmune( (Hero) target )){
				set.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class );
			}
			//冰霜史莱姆 / 雪山大脚怪（2026-10-19 新形态）被动：免疫冻伤（Chill）+ 冰冻（Frost）
			//（"在冰面上不会减速"即免疫 Chill 移速惩罚，已由本免疫覆盖）
			if (kind == MobKind.FROST_SLIME || kind == MobKind.SNOW_MOUNTAIN_BIGFOOT){
				set.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class );
				set.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class );
			}
			//矿洞蜘蛛（2026-12-01 新形态）被动：可以在网中穿行而不被禁锢（免疫 Web 缠绕）
			if (kind == MobKind.MINE_SPIDER){
				set.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class );
			}
		}
		return set;
	}

	// ==================== 存档 ====================

	private static final String SINCE_COMBAT	= "sinceCombat";
	private static final String DODGE_COMBAT	= "dodgeThisCombat";
	private static final String SHIELD_INIT		= "shieldInit";
	private static final String SHIELD_POOL		= "shieldPool";
	private static final String SHIELD_BROKEN	= "shieldBroken";
	private static final String SHIELD_RECHARGE	= "shieldRecharge";
	private static final String BONUS_HT		= "bonusHT";
	private static final String NIMBLE_STACKS	= "nimbleStacks";
	private static final String TOXIN_HITS		= "toxinHits";
	private static final String TOXIN_CHARGED	= "toxinCharged";
	private static final String COOLDOWNS		= "cooldowns";
	private static final String SUMMON_LEFT		= "summonLeft";
	private static final String SUMMON_LV		= "summonLv";
	private static final String SUMMON_TIMERS	= "summonTimers";
	private static final String COUNTERS		= "counters";
	private static final String IN_FIGHT		= "inFight";
	private static final String DRAVEN_UNLOCK	= "dravenUnlocked";
	private static final String FROST_FIELD_PASSIVE_USED = "frostFieldPassiveUsed";
	private static final String PIONEER_HITS			= "pioneerHits";
	private static final String PIONEER_OVERLOAD_CD		= "pioneerOverloadCd";
	private static final String PIONEER_ADAPT_TYPE		= "pioneerAdaptType";
	private static final String PIONEER_ADAPT_VALUE		= "pioneerAdaptValue";
	private static final String ROBOT_ORBS				= "robotOrbs";
	private static final String ROBOT_ORB_TIMER			= "robotOrbTimer";
	private static final String ROBOT_OVERLOAD_CD		= "robotOverloadCd";
	private static final String ROBOT_ELECTRIC_HITS		= "robotElectricHits";
	private static final String ROBOT_WAND_MIN			= "robotWandMin";
	private static final String ROBOT_WAND_MAX			= "robotWandMax";
	private static final String ROBOT_MAGIC_POWER		= "robotMagicPower";
	private static final String ROBOT_BARRIER_USED		= "robotBarrierUsed";
	private static final String SPIDER_WEBS				= "spiderWebs";
	private static final String SPIDER_BRIDGE			= "spiderBridge";
	private static final String SPIDER_BRIDGE_LEFT		= "spiderBridgeLeft";
	private static final String SPIDER_BRIDGE_DEPTH		= "spiderBridgeDepth";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( SINCE_COMBAT, sinceCombat );
		bundle.put( DODGE_COMBAT, dodgeThisCombat );
		bundle.put( SHIELD_INIT, shieldInit );
		bundle.put( SHIELD_POOL, shieldPool );
		bundle.put( SHIELD_BROKEN, shieldBroken );
		bundle.put( SHIELD_RECHARGE, shieldRecharge );
		bundle.put( BONUS_HT, bonusHT );
		bundle.put( NIMBLE_STACKS, nimbleStacks );
		bundle.put( TOXIN_HITS, toxinHits );
		bundle.put( TOXIN_CHARGED, toxinCharged );

		Bundle cd = new Bundle();
		for (String key : cooldowns.keySet()){
			cd.put( key, cooldowns.get( key ) );
		}
		bundle.put( COOLDOWNS, cd );
		bundle.put( SUMMON_LEFT, summonLeft );
		bundle.put( SUMMON_LV, summonLv );

		Bundle st = new Bundle();
		for (String key : summonTimers.keySet()){
			st.put( key, summonTimers.get( key ) );
		}
		bundle.put( SUMMON_TIMERS, st );

		Bundle cs = new Bundle();
		for (String key : counters.keySet()){
			cs.put( key, counters.get( key ) );
		}
		bundle.put( COUNTERS, cs );
		bundle.put( IN_FIGHT, inFight );
		bundle.put( DRAVEN_UNLOCK, dravenUnlocked );
		bundle.put( FROST_FIELD_PASSIVE_USED, frostFieldPassiveUsed );
		bundle.put( PIONEER_HITS, pioneerElectricHits );
		bundle.put( PIONEER_OVERLOAD_CD, pioneerOverloadCd );
		bundle.put( PIONEER_ADAPT_TYPE, pioneerAdaptType );
		bundle.put( PIONEER_ADAPT_VALUE, pioneerAdaptValue );

		//蕴魔机器人（2026-12-01）
		bundle.put( ROBOT_ORBS, robotOrbCount );
		bundle.put( ROBOT_ORB_TIMER, robotOrbTimer );
		bundle.put( ROBOT_OVERLOAD_CD, robotOverloadCd );
		bundle.put( ROBOT_ELECTRIC_HITS, robotElectricHits );
		bundle.put( ROBOT_WAND_MIN, robotWandMinBonus );
		bundle.put( ROBOT_WAND_MAX, robotWandMaxBonus );
		bundle.put( ROBOT_MAGIC_POWER, robotMagicPower );
		bundle.put( ROBOT_BARRIER_USED, robotBarrierUsed );

		//矿洞蜘蛛（2026-12-01）
		Bundle webs = new Bundle();
		for (Integer cell : spiderWebs.keySet()){
			webs.put( Integer.toString( cell ), spiderWebs.get( cell ) );
		}
		bundle.put( SPIDER_WEBS, webs );
		Bundle bridge = new Bundle();
		for (Integer cell : spiderBridge.keySet()){
			bridge.put( Integer.toString( cell ), spiderBridge.get( cell ) );
		}
		bundle.put( SPIDER_BRIDGE, bridge );
		bundle.put( SPIDER_BRIDGE_LEFT, spiderBridgeLeft );
		bundle.put( SPIDER_BRIDGE_DEPTH, spiderBridgeDepth );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		sinceCombat = bundle.getInt( SINCE_COMBAT );
		dodgeThisCombat = bundle.getInt( DODGE_COMBAT );
		shieldInit = bundle.getBoolean( SHIELD_INIT );
		shieldPool = bundle.getInt( SHIELD_POOL );
		shieldBroken = bundle.getBoolean( SHIELD_BROKEN );
		shieldRecharge = bundle.getInt( SHIELD_RECHARGE );
		if (bundle.contains( BONUS_HT )){
			bonusHT = bundle.getInt( BONUS_HT );
		}
		if (bundle.contains( NIMBLE_STACKS )){
			nimbleStacks = bundle.getInt( NIMBLE_STACKS );
		}
		if (bundle.contains( TOXIN_HITS )){
			toxinHits = bundle.getInt( TOXIN_HITS );
		}
		if (bundle.contains( TOXIN_CHARGED )){
			toxinCharged = bundle.getBoolean( TOXIN_CHARGED );
		}
		if (bundle.contains( COOLDOWNS )){
			Bundle cd = bundle.getBundle( COOLDOWNS );
			for (String key : cd.getKeys()){
				cooldowns.put( key, cd.getInt( key ) );
			}
		}
		if (bundle.contains( SUMMON_LEFT )){
			summonLeft = bundle.getInt( SUMMON_LEFT );
		}
		if (bundle.contains( SUMMON_LV )){
			summonLv = bundle.getInt( SUMMON_LV );
		}
		if (bundle.contains( SUMMON_TIMERS )){
			Bundle st = bundle.getBundle( SUMMON_TIMERS );
			for (String key : st.getKeys()){
				summonTimers.put( key, st.getInt( key ) );
			}
		}
		if (bundle.contains( COUNTERS )){
			Bundle cs = bundle.getBundle( COUNTERS );
			for (String key : cs.getKeys()){
				counters.put( key, cs.getInt( key ) );
			}
		}
		if (bundle.contains( IN_FIGHT )){
			inFight = bundle.getBoolean( IN_FIGHT );
		}
		if (bundle.contains( DRAVEN_UNLOCK )){
			dravenUnlocked = bundle.getBoolean( DRAVEN_UNLOCK );
		}
		if (bundle.contains( FROST_FIELD_PASSIVE_USED )){
			frostFieldPassiveUsed = bundle.getBoolean( FROST_FIELD_PASSIVE_USED );
		} else {
			//旧档迁移：2026-10-30 上一版把「已用」记在 counters（换形态会清空）；
			//同形态旧档读到该计数时提升为全局标记，避免读档后被动再自动触发一次。
			Integer old = counters.get( FROST_FIELD_PASSIVE_USED );
			if (old != null && old > 0){
				frostFieldPassiveUsed = true;
			}
		}
		if (bundle.contains( PIONEER_HITS )){
			pioneerElectricHits = bundle.getInt( PIONEER_HITS );
		}
		if (bundle.contains( PIONEER_OVERLOAD_CD )){
			pioneerOverloadCd = bundle.getInt( PIONEER_OVERLOAD_CD );
		}
		if (bundle.contains( PIONEER_ADAPT_TYPE )){
			pioneerAdaptType = bundle.getInt( PIONEER_ADAPT_TYPE );
		}
		if (bundle.contains( PIONEER_ADAPT_VALUE )){
			pioneerAdaptValue = bundle.getInt( PIONEER_ADAPT_VALUE );
		}

		//蕴魔机器人（2026-12-01）
		if (bundle.contains( ROBOT_ORBS )){
			robotOrbCount = bundle.getInt( ROBOT_ORBS );
		}
		if (bundle.contains( ROBOT_ORB_TIMER )){
			robotOrbTimer = bundle.getInt( ROBOT_ORB_TIMER );
		}
		if (bundle.contains( ROBOT_OVERLOAD_CD )){
			robotOverloadCd = bundle.getInt( ROBOT_OVERLOAD_CD );
		}
		if (bundle.contains( ROBOT_ELECTRIC_HITS )){
			robotElectricHits = bundle.getInt( ROBOT_ELECTRIC_HITS );
		}
		if (bundle.contains( ROBOT_WAND_MIN )){
			robotWandMinBonus = bundle.getInt( ROBOT_WAND_MIN );
		}
		if (bundle.contains( ROBOT_WAND_MAX )){
			robotWandMaxBonus = bundle.getInt( ROBOT_WAND_MAX );
		}
		if (bundle.contains( ROBOT_MAGIC_POWER )){
			robotMagicPower = bundle.getInt( ROBOT_MAGIC_POWER );
		}
		if (bundle.contains( ROBOT_BARRIER_USED )){
			robotBarrierUsed = bundle.getBoolean( ROBOT_BARRIER_USED );
		}

		//矿洞蜘蛛（2026-12-01）
		if (bundle.contains( SPIDER_WEBS )){
			Bundle webs = bundle.getBundle( SPIDER_WEBS );
			for (String key : webs.getKeys()){
				try {
					spiderWebs.put( Integer.parseInt( key ), webs.getInt( key ) );
				} catch (NumberFormatException ignored){
				}
			}
		}
		if (bundle.contains( SPIDER_BRIDGE )){
			Bundle bridge = bundle.getBundle( SPIDER_BRIDGE );
			for (String key : bridge.getKeys()){
				try {
					spiderBridge.put( Integer.parseInt( key ), bridge.getInt( key ) );
				} catch (NumberFormatException ignored){
				}
			}
		}
		if (bundle.contains( SPIDER_BRIDGE_LEFT )){
			spiderBridgeLeft = bundle.getInt( SPIDER_BRIDGE_LEFT );
		}
		if (bundle.contains( SPIDER_BRIDGE_DEPTH )){
			spiderBridgeDepth = bundle.getInt( SPIDER_BRIDGE_DEPTH );
		}
		//读档恢复桥格：重建静态集合并应用临时可通行（楼层不一致时由 tick 清理）
		rebuildBridgeCells( this );
		if (spiderBridgeLeft > 0){
			applyBridgeFlags();
		}
	}
}
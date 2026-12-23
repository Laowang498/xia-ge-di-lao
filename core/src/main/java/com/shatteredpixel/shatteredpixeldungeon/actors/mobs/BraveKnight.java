/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KnightMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BraveKnightSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 勇敢的小骑士（"恶魔与人类"事件房，2026-11-04 用户口径）。
 * 数值：HP150 / 攻击15~35（对亡灵/恶魔 +20%）/ 防御(DR)8~15 / 攻速移速1 / 命中50 / 闪避30。
 *
 * 特性·不死守护（致死保护）：1 回合内受到的伤害至多将其生命降为 1，其余伤害无效；
 *   保护真正生效（有伤害被截断）后进入 3 回合冷却，冷却期间正常受伤。
 *
 * 特性·战场自救：血量低于 20% 时使用自身背包的治疗药水（复用 PotionOfHealing.heal）；
 *   无治疗药水则改喝隐身药水避险（消耗回合）。自救在自身回合优先执行。
 *
 * 携带（事件房战斗与随从态共用）：8 治疗药水 / 3 隐身药水 / 3 浮空药水 / 5 闪现符石。
 *   隐身药水在下层时补充至 3。
 *
 * 随从态（帮助骑士击败恶魔后）：
 *  - 继承 DirectableAlly：跟随/驻守/跨层（crossesFloors），长按弹出指挥面板（WndKnightCommand）；
 *  - 驱散自身半径 2 的黑雾；
 *  - 附加指令「潜行搜寻资源」：喝隐身药水（30 回合）离开玩家寻找地面资源，
 *    拾取视为玩家拾取（doPickUp 入玩家背包）；隐身结束自动续喝，每层至多 3 瓶，可随时取消；
 *  - 获得时立即写入 KnightMemory 持久化，静默丢失时多层保底还原（死亡不还原）。
 *
 * BOSS 战智能（浮空/闪现躲避）与克苏鲁专项钩子见 T10。
 *
 * 事件房内死亡的骑士不掉落战利品（Q7）。
 */
public class BraveKnight extends DirectableAlly {

	//随从指令模式
	public static final int MODE_FOLLOW = 0;
	public static final int MODE_GUARD  = 1;
	public static final int MODE_SNEAK  = 2; // 潜行搜寻资源

	/** 潜行隐身时长（回合）与每层上限。 */
	public static final float SNEAK_DURATION = 30f;
	public static final int SNEAK_MAX_PER_FLOOR = 3;

	{
		spriteClass = BraveKnightSprite.class;

		HP = HT = 150;
		defenseSkill = 30; // 闪避 30

		EXP = 15;
		maxLvl = 25;

		//事件房对峙初始为 PASSIVE（DemonHumanRoom.paint 覆盖），决斗/随从后由编排控制

		loot = null; // 事件房口径：不掉战利品

		//随从跨层跟随
		crossesFloors = true;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 15, 35 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 50;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 8, 15 ); // 防御 8~15
	}

	/**
	 * 对亡灵/恶魔单位攻击力 +20%（攻击力口径：作用在伤害 roll 倍率上，先于防御减免）。
	 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		float multi = dmgMulti;
		if (enemy != null && (Char.hasProp( enemy, Property.UNDEAD ) || Char.hasProp( enemy, Property.DEMONIC ))) {
			multi *= 1.2f;
		}
		return super.attack( enemy, multi, dmgBonus, accMulti );
	}

	//===================== 事件房编排（恶魔与人类，2026-11-04） =====================

	//事件角色：0 非事件单位 / 1 决斗对峙 / 2 被帮助方 / 3 被玩家攻击（对玩家敌对）
	public static final int ROLE_NONE = 0;
	public static final int ROLE_DUEL = 1;
	public static final int ROLE_ASSISTED = 2;
	public static final int ROLE_HOSTILE = 3;

	protected int eventRole = ROLE_NONE;
	protected boolean introShown = false;   // 开场对话是否已触发
	protected boolean duelBegun = false;    // 决斗是否已正式开始（对话/介入后）
	protected boolean allyConverted = false;// 是否已随从化

	protected int boundsLeft, boundsTop, boundsRight, boundsBottom;

	private static final String EVENT_ROLE = "event_role";
	private static final String INTRO_SHOWN = "intro_shown";
	private static final String DUEL_BEGUN = "duel_begun";
	private static final String ALLY_CONVERTED = "ally_converted";
	private static final String BOUNDS = "duel_bounds";

	public void setEventRole( int role ) {
		this.eventRole = role;
	}

	public void setDuelBounds( int left, int top, int right, int bottom ) {
		this.boundsLeft = left;
		this.boundsTop = top;
		this.boundsRight = right;
		this.boundsBottom = bottom;
	}

	/** 玩家是否在本事件房内。 */
	public boolean heroInDuelBounds() {
		if (Dungeon.level == null) return false;
		int w = Dungeon.level.width();
		int x = Dungeon.hero.pos % w, y = Dungeon.hero.pos / w;
		return x >= boundsLeft && x <= boundsRight && y >= boundsTop && y <= boundsBottom;
	}

	/** 找到场上的决斗对手恶魔（事件相关且存活）。 */
	private DemonImp findDemon() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof DemonImp && ch.isAlive() && ((DemonImp) ch).eventRole > DemonImp.ROLE_NONE) {
				return (DemonImp) ch;
			}
		}
		return null;
	}

	@Override
	protected Char chooseEnemy() {
		if (eventRole == ROLE_ASSISTED) {
			//被帮（ALLY）：自动索敌恶魔/残余敌对单位
			return super.chooseEnemy();
		}
		if (eventRole == ROLE_DUEL || eventRole == ROLE_HOSTILE) {
			if (!duelBegun) return null; //对峙期不动手
			//保持现有目标（玩家介入时 enemy=hero）
			if (enemy != null && enemy.isAlive() && Actor.chars().contains( enemy )) {
				return enemy;
			}
			return findDemon();
		}
		return super.chooseEnemy();
	}

	/** 帮助方胜利：恶魔全灭 → 随从化。 */
	public void becomeAlly() {
		if (allyConverted) return;
		allyConverted = true;
		eventRole = ROLE_NONE;
		alignment = Char.Alignment.ALLY;
		intelligentAlly = true;   // 跨层保留 + 智能盟友
		enemy = null;
		state = WANDERING;
		mode = MODE_FOLLOW;
		//项目硬约束：获得时立即写入持久化记忆，多层保底还原
		KnightMemory.markOwned( this );
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(
				com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( this, "become_ally" ) );
	}

	/** 是否已为玩家随从。 */
	public boolean isMinion() {
		return allyConverted;
	}

	/** 仅随从态可跨层（事件决斗期保持在本层，不被 holdAllies 带走）。 */
	@Override
	public boolean crossesFloors() {
		return allyConverted;
	}

	public int mode() {
		return mode;
	}

	public void setMode( int newMode ) {
		mode = newMode;
		enemy = null;
		clearDefensingPos();
		state = WANDERING;
	}

	//===================== 跨层 / 潜行搜寻 =====================

	private int mode = MODE_FOLLOW;
	private int lastFloorKey = Integer.MIN_VALUE;
	private int sneakUsedThisFloor = 0;

	private static final String MODE_KEY = "knight_mode";
	private static final String FLOOR_KEY = "knight_floor_key";
	private static final String SNEAK_USED = "knight_sneak_used";

	private static int floorKey() {
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	private void checkFloorChange() {
		int key = floorKey();
		if (lastFloorKey == Integer.MIN_VALUE) {
			lastFloorKey = key; //首次（读档/生成）
		} else if (key != lastFloorKey) {
			lastFloorKey = key;
			sneakUsedThisFloor = 0;
			replenishOnDescend(); //下层补充隐身药水至 3
		}
	}

	/** 驱散自身半径 2 的黑雾（圆形近似）。 */
	private void revealFogAround2() {
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w, cy = pos / w;
		boolean changed = false;
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				if (dx * dx + dy * dy > 5) continue; //半径 2 圆形近似
				int cell = x + y * w;
				if (!Dungeon.level.mapped[ cell ]) {
					Dungeon.level.mapped[ cell ] = true;
					changed = true;
				}
			}
		}
		if (changed) {
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog( pos, 2 );
		}
	}

	/** 潜行搜寻：隐身 → 寻路拾取 → 隐身结束续喝（份额内）。 */
	private boolean sneakAct() {
		//未隐身 → 续喝（每层份额内）
		if (buff( Invisibility.class ) == null) {
			if (sneakUsedThisFloor < SNEAK_MAX_PER_FLOOR && drinkInvisibility( SNEAK_DURATION )) {
				sneakUsedThisFloor++;
			} else {
				//份额用尽：退出潜行，回跟随
				mode = MODE_FOLLOW;
				sneakUsedThisFloor = SNEAK_MAX_PER_FLOOR;
				showPetTag( com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( this, "sneak_end" ) );
				return false; //交给状态机（跟随）
			}
		}

		//拾取脚下资源（视为玩家拾取）
		if (tryPickupHere()) {
			spend( TICK );
			return true;
		}

		//找最近的地面资源
		int target = findLoot();
		if (target != -1) {
			int old = pos;
			if (stepToward( target )) {
				spend( 1f / speed() );
				return moveSprite( old, pos );
			}
			mode = MODE_FOLLOW; //不可达：退出潜行
			return false;
		}

		//无资源：跟随玩家
		return false;
	}

	/** 脚下物品 → 入玩家背包（参照 PetSnowEgg：doPickUp 视为玩家拾取）。 */
	private boolean tryPickupHere() {
		if (Dungeon.level == null || Dungeon.level.heaps == null || Dungeon.hero == null) return false;
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap == null || heap.type != Heap.Type.HEAP) return false;
		if (Dungeon.level.isInUnopenedLockedRoom( pos )) return false;

		boolean picked = false;
		while (!heap.items.isEmpty()) {
			Item item = heap.pickUp();
			if (item == null) break;
			if (!item.doPickUp( Dungeon.hero, pos )) {
				Dungeon.level.drop( item, pos ).sprite.drop();
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.NEUTRAL,
							com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( this, "bag_full" ) );
				}
				break;
			}
			picked = true;
		}
		return picked;
	}

	/** 最近的 HEAP 类地面资源格（不可达返回 -1）。 */
	private int findLoot() {
		if (Dungeon.level == null) return -1;
		PathFinder.buildDistanceMap( pos, Dungeon.level.passable );
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		if (Dungeon.level.heaps != null) {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap == null || heap.type != Heap.Type.HEAP) continue;
				if (heap.pos < 0 || heap.pos >= Dungeon.level.length()) continue;
				if (heap.pos == pos) continue;
				if (Dungeon.level.isInUnopenedLockedRoom( heap.pos )) continue;
				int d = PathFinder.distance[ heap.pos ];
				if (d < bestDist) {
					bestDist = d;
					best = heap.pos;
				}
			}
		}
		return bestDist != Integer.MAX_VALUE ? best : -1;
	}

	private boolean stepToward( int target ) {
		if (rooted || target == pos || fieldOfView == null) return false;
		int step = Dungeon.findStep( this, target, Dungeon.level.passable, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		return true;
	}

	//===================== 保底还原（KnightMemory，防静默丢失） =====================

	/** 场上是否存在存活的随从骑士。 */
	private static boolean hasLivingMinion() {
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof BraveKnight && m.isAlive() && ((BraveKnight) m).allyConverted) return true;
			}
		}
		for (Char ch : Actor.chars()) {
			if (ch instanceof BraveKnight && ch.isAlive() && ((BraveKnight) ch).allyConverted) return true;
		}
		return false;
	}

	private static boolean onDungeonFloor() {
		return Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.level != null && Dungeon.depth > 0 && Dungeon.hero.pos >= 0;
	}

	/** 进层保底（GameScene 每层调用）：非死亡却不在场上 → 还原到玩家旁。 */
	public static void ensureOnFloor( boolean newFloorDescend ) {
		if (!onDungeonFloor()) return;
		KnightMemory mem = Dungeon.hero.buff( KnightMemory.class );
		if (mem == null || !mem.owned || mem.dead) return;
		if (hasLivingMinion()) {
			mem.lastFloorKey = floorKey();
			return;
		}
		if (mem.leftBehind) return;
		if (spawnRestored( mem )) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
					com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( BraveKnight.class, "restore" ) );
		}
	}

	/** 每回合看门狗（KnightMemory.act 调用）：本层登记过却静默消失 → 立即还原。 */
	public static void watchdogSweep() {
		if (!onDungeonFloor()) return;
		KnightMemory mem = Dungeon.hero.buff( KnightMemory.class );
		if (mem == null || !mem.owned || mem.dead || mem.leftBehind) return;
		if (mem.lastFloorKey != floorKey()) return;
		if (hasLivingMinion()) return;
		spawnRestored( mem );
	}

	/** 换层时标记"刻意留下"（branch 切换等场景不还原）。 */
	public static void noteLeftBehindOnTransition() {
		if (Dungeon.hero == null) return;
		KnightMemory mem = Dungeon.hero.buff( KnightMemory.class );
		if (mem != null && mem.owned) mem.leftBehind = true;
	}

	private static boolean spawnRestored( KnightMemory mem ) {
		if (Dungeon.level == null || Dungeon.hero == null || hasLivingMinion()) return false;

		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = Dungeon.hero.pos + n;
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.passable[ c ] && !Dungeon.level.avoid[ c ]
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return false;

		BraveKnight knight = new BraveKnight();
		knight.allyConverted = true;
		knight.intelligentAlly = true;
		knight.alignment = Char.Alignment.ALLY;
		knight.mode = MODE_FOLLOW;
		//快照还原（静默丢失场景：以记忆中的状态为准）
		knight.HP = mem.snapshotHP;
		knight.HT = mem.snapshotHT;
		knight.healingPotions = mem.snapshotHealing;
		knight.invisibilityPotions = mem.snapshotInvis;
		knight.levitationPotions = mem.snapshotLevit;
		knight.blinkStones = mem.snapshotBlink;
		knight.lastFloorKey = floorKey();

		knight.pos = Random.element( spots );
		GameScene.add( knight );
		Dungeon.level.occupyCell( knight );
		mem.lastFloorKey = floorKey();
		return true;
	}

	//===================== 特性：不死守护（致死保护） =====================

	private int lastStandCD = 0; // 保护冷却（回合）

	private static final String LAST_STAND_CD = "last_stand_cd";

	@Override
	public void damage( int dmg, Object src ) {
		//事件房：玩家介入联动（D14）
		if (eventRole > ROLE_NONE && src == Dungeon.hero) {
			DemonHumanEvent.onHeroAttack( this, findDemon(), this );
		}

		if (dmg > 0 && HP > 0 && lastStandCD <= 0) {
			int allowed = HP - 1; // 还可承受而不降至 1 以下的伤害
			if (dmg > allowed) {
				//保护生效：本回合至多降到 1，其余无效
				dmg = Math.max( 0, allowed );
				lastStandCD = 3;
				if (sprite.visible) {
					sprite.showStatusWithIcon( CharSprite.POSITIVE,
							Messages.get( this, "last_stand" ), FloatingText.SHIELDING );
					sprite.emitter().burst( Speck.factory( Speck.LIGHT ), 6 );
				}
			}
		}
		super.damage( dmg, src );
	}

	@Override
	protected boolean act() {
		if (lastStandCD > 0) lastStandCD--;

		//跨层检测：新楼层补隐身药水、重置潜行份额
		checkFloorChange();

		//事件编排：对话触发 / 胜负结算
		if (eventRole > ROLE_NONE) {
			DemonImp demon = findDemon();
			if (eventRole == ROLE_DUEL && !introShown && demon != null) {
				DemonHumanEvent.tryTriggerIntro( this, demon );
			}
			DemonHumanEvent.checkOutcome( this, demon );
		}

		//战场自救：优先于一切行动（含对峙期——对峙期被误伤到残血同样要喝药，
		//【2026-11-05 修复】原实现对峙期分支提前 return，导致骑士残血也不使用道具）
		if (selfRescue()) {
			spend( TICK );
			return true;
		}

		//事件期状态管理
		if (eventRole > ROLE_NONE && !allyConverted) {
			if (!duelBegun) {
				//对峙期：站桩不动（等对话/介入）
				state = PASSIVE;
				spend( TICK );
				return true;
			} else if (state == PASSIVE) {
				state = HUNTING; //决斗开始唤醒
			}
		}

		//随从态：驱雾 + BOSS 战智能 + 潜行搜寻模式
		if (allyConverted) {
			revealFogAround2();
			checkCthulhuIntro();
			if (bossAoeAvoid()) {
				return true;
			}
			if (mode == MODE_SNEAK && sneakAct()) {
				return true;
			}
		}

		return super.act();
	}

	//===================== BOSS 战智能（T10） =====================

	private boolean cthulhuLogShown = false;

	private static final String CTHULHU_LOG = "cthulhu_log";

	/**
	 * BOSS 技能范围躲避：处于危险预警格时依次尝试——
	 *  1) 走位到相邻安全格（正常移动耗时）；
	 *  2) 喝浮空药水（不消耗回合）；
	 *  3) 闪现符石位移到范围外。
	 * 返回 true 表示本回合动作已被占用。
	 */
	private boolean bossAoeAvoid() {
		if (Dungeon.level == null || !Dungeon.bossLevel()) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonBossAssist.isDangerousCell( pos )) {
			return false; //不在危险格：正常行动
		}

		//1) 走位：相邻安全空格
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (!Dungeon.level.passable[ c ] || Dungeon.level.avoid[ c ]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonBossAssist.isDangerousCell( c )) continue;
			int old = pos;
			move( c );
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}

		//2) 浮空（不消耗回合）
		if (levitationPotions > 0 && buff( Levitation.class ) == null) {
			drinkLevitation( 0 );
			spend( TICK );
			return true;
		}

		//3) 闪现符石：位移到范围外最近安全格
		int safe = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonBossAssist.findSafeCell( pos, 6 );
		if (safe != -1 && useBlinkStone( safe )) {
			spend( TICK );
			return true;
		}

		return false; //全部手段不可用：硬抗
	}

	/**
	 * 克苏鲁二阶段开始（Cthulhu.beginPhaseTransition 调用）：
	 * 场上的随从骑士喝下浮空药水（浮空时间翻倍 = 40 回合）。
	 */
	public static void onCthulhuPhaseTwo() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof BraveKnight && ch.isAlive() && ((BraveKnight) ch).isMinion()) {
				((BraveKnight) ch).drinkLevitation( Levitation.DURATION * 2 );
			}
		}
	}

	/** 首次与克苏鲁战斗时的日志（本局一次）。 */
	private void checkCthulhuIntro() {
		if (cthulhuLogShown || !isMinion()) return;
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel) {
			cthulhuLogShown = true;
			GLog.n( Messages.get( this, "cthulhu_intro" ) );
		}
	}

	/**
	 * 战场自救：HP<20% 时喝治疗药水；无治疗药水则喝隐身药水。
	 * 返回 true 表示本回合被自救占用。
	 */
	private boolean selfRescue() {
		if (HP <= 0 || HP >= HT * 0.2f) return false;

		if (healingPotions > 0) {
			healingPotions--;
			PotionOfHealing.heal( this ); //标准治疗（持续恢复，0.8*HT+14）
			if (sprite.visible) {
				sprite.emitter().burst( Speck.factory( Speck.HEALING ), 6 );
				GLog.i( Messages.get( this, "drink_healing" ) );
			}
			return true;

		} else if (invisibilityPotions > 0) {
			invisibilityPotions--;
			Buff.affect( this, Invisibility.class, Invisibility.DURATION );
			if (sprite.visible) {
				sprite.emitter().burst( Speck.factory( Speck.LIGHT ), 6 );
				GLog.i( Messages.get( this, "drink_invisibility" ) );
			}
			return true;
		}
		return false;
	}

	//===================== 携带物资 =====================

	private int healingPotions      = 8;
	private int invisibilityPotions = 3;
	private int levitationPotions   = 3;
	private int blinkStones         = 5;

	private static final String P_HEALING = "healing_potions";
	private static final String P_INVIS   = "invisibility_potions";
	private static final String P_LEVIT   = "levitation_potions";
	private static final String P_BLINK   = "blink_stones";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LAST_STAND_CD, lastStandCD );
		bundle.put( P_HEALING, healingPotions );
		bundle.put( P_INVIS, invisibilityPotions );
		bundle.put( P_LEVIT, levitationPotions );
		bundle.put( P_BLINK, blinkStones );
		bundle.put( EVENT_ROLE, eventRole );
		bundle.put( INTRO_SHOWN, introShown );
		bundle.put( DUEL_BEGUN, duelBegun );
		bundle.put( ALLY_CONVERTED, allyConverted );
		int[] b = { boundsLeft, boundsTop, boundsRight, boundsBottom };
		bundle.put( BOUNDS, b );
		bundle.put( MODE_KEY, mode );
		bundle.put( FLOOR_KEY, lastFloorKey );
		bundle.put( SNEAK_USED, sneakUsedThisFloor );
		bundle.put( CTHULHU_LOG, cthulhuLogShown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lastStandCD = bundle.getInt( LAST_STAND_CD );
		healingPotions = bundle.getInt( P_HEALING );
		invisibilityPotions = bundle.getInt( P_INVIS );
		levitationPotions = bundle.getInt( P_LEVIT );
		blinkStones = bundle.getInt( P_BLINK );
		eventRole = bundle.getInt( EVENT_ROLE );
		introShown = bundle.getBoolean( INTRO_SHOWN );
		duelBegun = bundle.getBoolean( DUEL_BEGUN );
		allyConverted = bundle.getBoolean( ALLY_CONVERTED );
		if (bundle.contains( BOUNDS )) {
			int[] b = bundle.getIntArray( BOUNDS );
			if (b != null && b.length == 4) {
				boundsLeft = b[0]; boundsTop = b[1]; boundsRight = b[2]; boundsBottom = b[3];
			}
		}
		mode = bundle.contains( MODE_KEY ) ? bundle.getInt( MODE_KEY ) : MODE_FOLLOW;
		lastFloorKey = bundle.contains( FLOOR_KEY ) ? bundle.getInt( FLOOR_KEY ) : Integer.MIN_VALUE;
		sneakUsedThisFloor = bundle.contains( SNEAK_USED ) ? bundle.getInt( SNEAK_USED ) : 0;
		cthulhuLogShown = bundle.contains( CTHULHU_LOG ) && bundle.getBoolean( CTHULHU_LOG );
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		//随从死亡：写入记忆（不复活，仅留档防异常还原）
		if (allyConverted && Dungeon.hero != null) {
			KnightMemory mem = Buff.affect( Dungeon.hero, KnightMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.leftBehind = false;
		}
	}

	//===================== 供随从化 / BOSS 战智能调用的接口 =====================

	public int healingPotions()      { return healingPotions; }
	public int invisibilityPotions() { return invisibilityPotions; }
	public int levitationPotions()   { return levitationPotions; }
	public int blinkStones()         { return blinkStones; }

	/** 下层补充隐身药水至 3 瓶。 */
	public void replenishOnDescend() {
		if (invisibilityPotions < 3) invisibilityPotions = 3;
	}

	/** 喝下浮空药水（BOSS 技能躲避 / 克苏鲁二阶段专项）。duration<=0 时用标准时长。 */
	public void drinkLevitation( float duration ) {
		if (levitationPotions <= 0) return;
		levitationPotions--;
		float dur = duration > 0 ? duration : Levitation.DURATION;
		Buff.affect( this, Levitation.class, dur );
		if (sprite.visible) {
			sprite.emitter().burst( Speck.factory( Speck.JET ), 5 );
		}
	}

	/** 喝下隐身药水（外部触发：潜行搜寻等），返回是否成功。 */
	public boolean drinkInvisibility( float duration ) {
		if (invisibilityPotions <= 0) return false;
		invisibilityPotions--;
		Buff.affect( this, Invisibility.class, duration > 0 ? duration : Invisibility.DURATION );
		if (sprite.visible) {
			sprite.emitter().burst( Speck.factory( Speck.LIGHT ), 5 );
		}
		return true;
	}

	/** 闪现符石：位移到指定格（BOSS 技能无法躲避时的应急手段）。 */
	public boolean useBlinkStone( int targetCell ) {
		if (blinkStones <= 0) return false;
		if (!Dungeon.level.passable[ targetCell ] || Actor.findChar( targetCell ) != null) return false;
		blinkStones--;
		com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( pos ).burst( Speck.factory( Speck.WOOL ), 6 );
		pos = targetCell;
		Dungeon.level.occupyCell( this );
		if (sprite != null) {
			sprite.place( pos );
		}
		Dungeon.observe();
		return true;
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 鼠王财产（RatKingPropertyRoom）—— 下水道阶段专属事件房（用户设定 2026-10-12）。
 *
 * 触发：仅下水道阶段（1~4 层）额外生成，固定 20%，独立判定、不占用原有事件房概率池
 *      （接入点同肌肉监狱守卫房 MuscleGuardRoom：RegularLevel.initRooms 直接追加）。
 *
 * 布局（严格按图纸，canonical 坐标系 = 门在西墙）：
 *   内部 7×7（房间外框 9×9）。图纸内部 6 列×7 行按"门侧留 1 列空白"落位，并随门实际朝向整体旋转，
 *   保证方位关系与图纸一致：
 *     - 门：西墙、与"宝箱排"同排（图纸第 4 行）；
 *     - 黄金宝箱：门正对面的墙边、与门同排；
 *     - 皇家老鼠守卫 ×2：宝箱上下各一名（同在对面墙一排）；
 *     - 警报陷阱：远端角落（图纸为第 5 列第 7 行 → 对面墙前一列、最远端一排）。
 *
 * 内容：门为锁门（铁钥匙开，钥匙放门外可达格防死锁）；两名皇家守卫随机一名携黄金宝箱钥匙；
 *      黄金宝箱（上锁宝箱）内：常规 1 件（1 级、无诅咒、25% 词条；不含金币）+ 必定额外 1 件 + 15% 鼠符咒；
 *      房内固定散布 4 堆金币（总 250~650）/ 1~2 随机药水 / 15% 升级卷轴 / 50% 普通箱子 / 50% 神秘的肉 2~5。
 *
 * 警报：陷阱任何单位踩上都会触发（可见陷阱 Terrain.TRAP 对软踩同样触发）；
 *      第 1 波立即刷新 2~3 个本层随机怪 + 2 名皇家守卫；随后每 20 回合各 1 波（共 3 波），
 *      第 2 波起每波守卫 +10 最大生命、+1~2 攻击（按波次累加）。
 *
 * 清空：玩家到过第二阶段（第 6 层）后再返回本房间所在层 → 房内怪物/宝箱/掉落全部清空，门解锁，陷阱移除。
 */
package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RatVaultAlarmTicker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.talisman.RatTalisman;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RatVaultAlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class RatKingPropertyRoom extends SpecialRoom {

	//事件房出现概率（每个符合条件的楼层），独立于原有事件房概率池（用户 2026-10-13 设定：正常 10%）
	private static final float SPAWN_CHANCE = 0.10f;

	//门所在格 + 由房间中心指向门外的方向（paint 时记下，铁钥匙推迟到整层画完再投放）
	private int doorCell = -1;
	private int outX, outY;

	//图纸纵深：0 = 门侧 … 5 = 对面墙（内部 7 列中靠对面墙的 6 列，门侧留 1 列空白）
	private static final int AXIS_FAR = 5;
	//警报陷阱在图纸中位于"门排 +3"、对面墙前一列
	private static final int TRAP_PERP_REL = 3;

	/** 触发规则：仅下水道阶段（1~4 层）额外生成，固定 10%（测试用第 1 层必刷已于 2026-10-13 移除）。
	 *  用户设定（2026-10-12 追加）：**观察者模式不出现本事件房**。 */
	public static boolean shouldSpawn() {
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return false;
		if (Dungeon.bossLevel( Dungeon.depth ) || Dungeon.shopOnLevel()) return false;
		if (Dungeon.depth < 1 || Dungeon.depth > 4) return false;
		return Random.Float() < SPAWN_CHANCE;
	}

	@Override
	public int minWidth() { return 9; }
	@Override
	public int maxWidth() { return 9; }
	@Override
	public int minHeight() { return 9; }
	@Override
	public int maxHeight() { return 9; }

	@Override
	public void paint( Level level ) {

		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		Door entrance = entrance();

		//上锁门：自动接入锁房系统（门未开时房内禁止交互）
		entrance.set( Door.Type.LOCKED );

		//门外放一把本房间专属铁钥匙（防死锁；照库房惯例放门外可达格）。
		//真正的投放在整层画完后再做（RegularLevel.build() 末尾调 placeKeyOutside）：
		//房间绘制顺序是打乱的，门口外的走廊要等它的连接房绘制时才铺地，本房间先画时门外还是墙。
		int cx = center().x, cy = center().y;
		doorCell = entrance.x + entrance.y * level.width();
		outX = Integer.signum( entrance.x - cx );
		outY = Integer.signum( entrance.y - cy );
		if (outX == 0 && outY == 0) outX = 1;

		//门的方位 → 图纸整体旋转（保证"门—宝箱正对、两名守卫夹箱、陷阱在远端角"与图纸一致）
		int side;        //0=西 1=北 2=东 3=南
		int doorPerp;    //门在墙上的"垂直轴"坐标（0~6）
		if (entrance.x == left)       { side = 0; doorPerp = entrance.y - (top + 1); }
		else if (entrance.x == right) { side = 2; doorPerp = entrance.y - (top + 1); }
		else if (entrance.y == top)   { side = 1; doorPerp = entrance.x - (left + 1); }
		else                          { side = 3; doorPerp = entrance.x - (left + 1); }
		doorPerp = Math.max( 0, Math.min( 6, doorPerp ) );

		//宝箱排 = 与门同排（图纸第 4 行）；夹到 1~5，保证宝箱左右各留 1 格给两名守卫。
		//（2026-10-12 修：此前门贴角时"守卫=门排±1"会被夹到与宝箱同格 —— 宝箱被压在守卫身下，
		//  看起来"守卫没有在宝箱两侧"）
		int chestPerp  = Math.max( 1, Math.min( 5, doorPerp ) );
		int chestCell  = mapCell( level, side, chestPerp, AXIS_FAR, 0 );
		int guardACell = mapCell( level, side, chestPerp, AXIS_FAR, -1 );
		int guardBCell = mapCell( level, side, chestPerp, AXIS_FAR, +1 );
		//警报陷阱 = 图纸"门排 +3"、对面墙前一列（与宝箱/守卫不同列，天然不重叠）
		int trapCell   = mapCell( level, side, Math.min( chestPerp + TRAP_PERP_REL, 6 ), AXIS_FAR - 1, 0 );

		//两名皇家老鼠守卫：随机一名携带黄金宝箱钥匙
		RoyalRatGuard guardA = new RoyalRatGuard();
		guardA.pos = guardACell;
		level.mobs.add( guardA );

		RoyalRatGuard guardB = new RoyalRatGuard();
		guardB.pos = guardBCell;
		level.mobs.add( guardB );

		(Random.Int( 2 ) == 0 ? guardA : guardB).setHoldsKey( true );

		//黄金宝箱（上锁宝箱）：常规 1 件 + 必定额外 1 件 + 15% 鼠符咒
		Heap chest = level.drop( chestItem(), chestCell );
		chest.type = Heap.Type.LOCKED_CHEST;
		//空手道具·法典：鼠王宝库黄金箱专用标记（1.5% 掉率）
		chest.ratVaultChest = true;
		chest.items.add( chestItem() );
		if (Random.Float() < 0.15f) {
			chest.items.add( new RatTalisman() );
		}

		//忍者刮刀：黄金宝箱 5% 概率额外掉落（不占用原本的 2 件掉落物池）；
		//规格与箱内其余物品一致——1 级、无诅咒、25% 随机词条
		if (Random.Float() < 0.05f) {
			Item scraper = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NinjaScraper();
			scraper.cursed = false;
			scraper.cursedKnown = true;
			if (scraper.isUpgradable() && scraper.level() < 1) {
				scraper.level( 1 );
			}
			if (Random.Float() < 0.25f) {
				AffixRoller.tryAffix( scraper, true );
			}
			chest.items.add( scraper );
		}

		//戒指收纳袋（2026-11-20）：鼠王宝库黄金宝箱 4% 额外追加（不占用原掉落池；每局最多 1 个）
		if (!Dungeon.LimitedDrops.RING_POUCH.dropped()
				&& Dungeon.hero != null
				&& Dungeon.hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch.class) == null
				&& Random.Float() < 0.04f) {
			chest.items.add( new com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch() );
		}

		//警报陷阱（可见：图纸红色区域即其覆盖格）
		level.setTrap( new RatVaultAlarmTrap().reveal(), trapCell );
		Painter.set( level, trapCell, Terrain.TRAP );

		//房内固定掉落
		placeRoomLoot( level, chestCell, guardACell, guardBCell, trapCell );
	}

	/**
	 * 图纸坐标 → 房间内实际格。
	 * @param side      门所在墙（0=西 1=北 2=东 3=南）
	 * @param doorPerp  门在墙上的垂直轴坐标（0~6）
	 * @param axis      纵深：0=门侧 … 5=对面墙
	 * @param perpRel   相对门排的垂直偏移（宝箱 0、守卫 ±1、陷阱 +3）
	 */
	private int mapCell( Level level, int side, int doorPerp, int axis, int perpRel ) {
		int perp = Math.max( 0, Math.min( 6, doorPerp + perpRel ) );
		int ix, iy;
		switch (side) {
			case 0:  ix = axis + 1;  iy = perp;       break;   //门在西：纵深向东，垂直向南
			case 1:  ix = 6 - perp;  iy = axis + 1;   break;   //门在北：纵深向南，垂直轴取镜像（原南端 → 西）
			case 2:  ix = 5 - axis;  iy = perp;       break;   //门在东
			default: ix = perp;      iy = 5 - axis;   break;   //门在南
		}
		return (left + 1 + ix) + (top + 1 + iy) * level.width();
	}

	/** 黄金宝箱产出物：可升级物品固定 1 级、无诅咒、25% 随机词条（常规掉落不含金币；默认权重路径）。 */
	private static Item chestItem() {
		Item it = Generator.randomUsingDefaults();

		//无诅咒
		it.cursed = false;
		it.cursedKnown = true;

		//可升级物品固定 1 级
		if (it.isUpgradable() && it.level() < 1) {
			it.level( 1 );
		}

		//25% 附带 1 个随机词条
		if (Random.Float() < 0.25f) {
			AffixRoller.tryAffix( it, true );
		}
		return it;
	}

	/** 房内固定掉落：4 堆金币（总 250~650）/ 1~2 随机药水 / 15% 升级卷轴 / 50% 普通箱子 / 50% 神秘的肉 2~5。 */
	private void placeRoomLoot( Level level, int... occupied ) {

		ArrayList<Integer> free = new ArrayList<>();
		for (int i = left + 1; i <= right - 1; i++) {
			for (int j = top + 1; j <= bottom - 1; j++) {
				int c = i + j * level.width();
				//生成期：必须用 map 实时地形判定（passable 要等 buildFlagMaps 才重建）
				if (level.map[c] != Terrain.EMPTY) continue;
				boolean occ = false;
				for (int o : occupied) {
					if (c == o) { occ = true; break; }
				}
				if (!occ) free.add( c );
			}
		}

		//4 堆金币，总价值 250~650（随机分散；余数并入最后一堆）
		int total = Random.IntRange( 250, 650 );
		int per = total / 4;
		int last = total - per * 3;
		for (int i = 0; i < 4; i++) {
			int c = takeFree( free );
			if (c == -1) break;
			level.drop( new Gold( i == 3 ? last : per ), c );
		}

		//1~2 瓶随机药水
		int potions = Random.IntRange( 1, 2 );
		for (int i = 0; i < potions; i++) {
			int c = takeFree( free );
			if (c == -1) break;
			level.drop( Generator.random( Generator.Category.POTION ), c );
		}

		//15% 升级卷轴
		if (Random.Float() < 0.15f) {
			int c = takeFree( free );
			if (c != -1) level.drop( new ScrollOfUpgrade(), c );
		}

		//50% 普通箱子（1 个）
		if (Random.Float() < 0.50f) {
			int c = takeFree( free );
			if (c != -1) level.drop( Generator.random(), c ).type = Heap.Type.CHEST;
		}

		//50% 神秘的肉 2~5 个
		if (Random.Float() < 0.50f) {
			int meats = Random.IntRange( 2, 5 );
			for (int i = 0; i < meats; i++) {
				int c = takeFree( free );
				if (c == -1) break;
				level.drop( new MysteryMeat(), c );
			}
		}

		//宝石系统：25% 概率刷新随机宝石（高级宝石权重更低），最多 2 个
		if (Random.Float() < 0.25f) {
			int gems = Random.IntRange( 1, 2 );
			for (int i = 0; i < gems; i++) {
				int c = takeFree( free );
				if (c == -1) break;
				level.drop( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.randomGem(), c );
			}
		}
	}

	private int takeFree( ArrayList<Integer> free ) {
		if (free.isEmpty()) return -1;
		return free.remove( Random.Int( free.size() ) );
	}

	/**
	 * 门外（房间外可达格）放一把本房间专属铁钥匙：照库房（VaultGuardRoom）防死锁惯例。
	 * 由 RegularLevel.build() 在整层房间全部绘制完后调用 —— 那时门外走廊的地形才是最终形态。
	 */
	public void placeKeyOutside( Level level ) {
		if (doorCell == -1) return;
		int w = level.width();
		int keyCell = -1;
		for (int step = 1; step <= 3 && keyCell == -1; step++) {
			int c = doorCell + outX * step + outY * step * w;
			if (isKeyCell( level, c )) keyCell = c;
		}
		if (keyCell == -1) {
			//兜底：全图离门最近的房间外可走格（绝不退回随机落地，那会把钥匙扔进锁着的房内）
			int best = Integer.MAX_VALUE;
			int dx = doorCell % w, dy = doorCell / w;
			for (int c = 0; c < level.length(); c++) {
				if (!isKeyCell( level, c )) continue;
				int d = Math.abs( c % w - dx ) + Math.abs( c / w - dy );
				if (d < best) { best = d; keyCell = c; }
			}
		}
		if (keyCell == -1) return;
		level.drop( new IronKey( Dungeon.depth ), keyCell );
	}

	/** 钥匙可落格：地图内、本房间外的可走格（passable[] 要到 buildFlagMaps 才重建，这里看 Terrain.flags）。 */
	private boolean isKeyCell( Level level, int c ) {
		if (!level.insideMap( c )) return false;
		int x = c % level.width(), y = c / level.width();
		if (x >= left && x <= right && y >= top && y <= bottom) return false;
		return (Terrain.flags[level.map[c]] & Terrain.PASSABLE) != 0;
	}

	//==================== 警报（陷阱 / 守卫 / 计时器共用入口） ====================

	/** 本层警报陷阱所在格（-1 = 本层没有本房间）。 */
	public static int findAlarmTrapCell( Level level ) {
		RatVaultAlarmTrap trap = findAlarmTrap( level );
		return trap == null ? -1 : trap.pos;
	}

	/**
	 * 英雄是否已进入本事件房的有效触发区域（房间边界内，含门口格）。
	 * 守卫的"发现玩家/靠近敌对"判定必须先过这一关（2026-10-12 修复）：
	 * 此前只看切比雪夫距离（忽略墙体），玩家站在房外贴墙/隔壁走廊经过时，
	 * 与守卫的距离也可能 ≤3，导致警报在玩家进门前就被触发。
	 * 本层没有本房间（陷阱不存在）/边界异常时返回 true —— 不限制，保持原行为。
	 */
	public static boolean isHeroInsideRoom( Level level ) {
		if (level == null || Dungeon.hero == null) return false;
		int trapPos = findAlarmTrapCell( level );
		if (trapPos == -1) return true;
		Level.LockedRoom bounds = findRoomBounds( level, trapPos );
		if (bounds == null) return true;
		return bounds.containsCell( Dungeon.hero.pos, level.width() );
	}

	/** 本层警报是否已响。 */
	public static boolean isAlarmFired( Level level ) {
		RatVaultAlarmTrap trap = findAlarmTrap( level );
		return trap != null && trap.alarmFired;
	}

	/** 是否还有未刷完的波次（计时 buff 是否继续滴答）。 */
	public static boolean isAlarmPending( Level level ) {
		RatVaultAlarmTrap trap = findAlarmTrap( level );
		return trap != null && trap.alarmFired && trap.wavesTriggered < 3;
	}

	private static RatVaultAlarmTrap findAlarmTrap( Level level ) {
		if (level == null || level.traps == null) return null;
		for (Trap t : level.traps.valueList()) {
			if (t instanceof RatVaultAlarmTrap) return (RatVaultAlarmTrap) t;
		}
		return null;
	}

	/**
	 * 警报激活（幂等）：第 1 波立即刷新（2~3 本层随机怪 + 2 名皇家守卫）、
	 * 计时器接管后续 2 波、场内守卫立刻敌对、报警表现。
	 */
	public static void activateAlarm( Level level, int trapPos ) {
		RatVaultAlarmTrap trap = findAlarmTrap( level );
		if (trap == null || trap.alarmFired) return;

		trap.alarmFired = true;
		trap.wavesTriggered = 1;
		trap.turnsLeft = 20;

		//报警表现（照 AlarmTrap）
		Sample.INSTANCE.play( Assets.Sounds.ALERT );
		if (level.heroFOV != null && trapPos >= 0 && trapPos < level.heroFOV.length && level.heroFOV[trapPos]) {
			CellEmitter.center( trapPos ).start( Speck.factory( Speck.SCREAM ), 0.3f, 3 );
		}

		//第 1 波
		int n = Random.IntRange( 2, 3 );
		for (int i = 0; i < n; i++) {
			spawnFloorMob( level, trapPos );
		}
		spawnRoyalGuards( level, trapPos, 1 );

		//警报 = 有人闯入：场内已有守卫全部立刻敌对
		for (Mob m : level.mobs) {
			if (m instanceof RoyalRatGuard) ((RoyalRatGuard) m).alertHostile();
		}

		//波次计时器（挂英雄身上；英雄不在场则无需计时）
		if (Dungeon.hero != null) {
			Buff.affect( Dungeon.hero, RatVaultAlarmTicker.class );
		}
	}

	/** 计时器每回合调用：推进当前层的警报波次（第 2/3 波，各 2 名守卫）。 */
	public static void tickAlarm( Level level ) {
		RatVaultAlarmTrap trap = findAlarmTrap( level );
		if (trap == null || !trap.alarmFired) return;
		if (trap.wavesTriggered >= 3) return;

		trap.turnsLeft--;
		if (trap.turnsLeft <= 0) {
			spawnRoyalGuards( level, trap.pos, trap.wavesTriggered + 1 );
			trap.wavesTriggered++;
			trap.turnsLeft = 20;
		}
	}

	/**
	 * 回到该层时补挂波次计时器（换层钩子统一调用，幂等）。
	 * 2026-10-12 修复：计时器按设计在"离开本层"时自行脱离，但此前没有任何重新挂载入口
	 * （activateAlarm 有 alarmFired 幂等保护，不会再走一次）→ 离开后折返时第 2/3 波永不刷新，
	 * 与"回到该层继续"的设计口径矛盾。现由 Dungeon.switchLevel 每次进入关卡时补挂。
	 */
	public static void ensureAlarmTicker( Level level ) {
		if ( Dungeon.hero == null ) return;
		if ( !isAlarmPending( level ) ) return;
		Buff.affect( Dungeon.hero, RatVaultAlarmTicker.class );
	}

	/**
	 * 首次敌对：派离警报陷阱更近的一名守卫先去踩陷阱激活警报。
	 * 幂等：警报已响 / 已有守卫在去陷阱的路上 → 直接跳过。
	 */
	public static void dispatchTrapWalker( RoyalRatGuard src ) {
		Level level = Dungeon.level;
		if (level == null) return;
		if (isAlarmFired( level )) return;

		for (Mob m : level.mobs) {
			if (m instanceof RoyalRatGuard && ((RoyalRatGuard) m).isWalkingToTrap()) return;
		}

		int trapCell = findAlarmTrapCell( level );
		if (trapCell == -1) return;

		RoyalRatGuard best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob m : level.mobs) {
			if (m instanceof RoyalRatGuard) {
				int d = level.distance( m.pos, trapCell );
				if (d < bestD) {
					bestD = d;
					best = (RoyalRatGuard) m;
				}
			}
		}
		if (best != null) best.startWalkToTrap();
	}

	//==================== 刷怪 ====================

	/** 第 wave 波：2 名皇家守卫（wave≥2 时按波次强化），房内优先落位。 */
	private static void spawnRoyalGuards( Level level, int trapPos, int wave ) {
		for (int i = 0; i < 2; i++) {
			RoyalRatGuard g = new RoyalRatGuard();
			g.applyReinforcement( wave );
			int cell = reinforcementCell( level, trapPos, g );
			//找不到落点只跳过这一名守卫（原先 return 会把同波第 2 名也一并吞掉；2026-10-12 修复）
			if (cell == -1) continue;
			g.pos = cell;
			GameScene.add( g );
			g.alertHostile();
		}
	}

	/** 警报第 1 波：当前楼层随机怪物 1 只。 */
	private static void spawnFloorMob( Level level, int trapPos ) {
		try {
			ArrayList<Class<? extends Mob>> pool = MobSpawner.getMobRotation( Dungeon.depth, level );
			if (pool == null || pool.isEmpty()) return;
			Mob m = Reflection.newInstance( pool.get( Random.Int( pool.size() ) ) );
			int cell = reinforcementCell( level, trapPos, m );
			if (cell == -1) return;
			m.pos = cell;
			GameScene.add( m );
		} catch (Exception e) {
			ShatteredPixelDungeon.reportException( e );
		}
	}

	/** 增援落点（用户口径 2026-10-12 追加）：警报召唤的怪物**不在房间内生成**，
	 *  而是在房间外的地图随机位置生成。 */
	private static int reinforcementCell( Level level, int trapPos, Char spawn ) {
		int w = level.width();
		Level.LockedRoom bounds = findRoomBounds( level, trapPos );

		//优先：引擎自带的"随机远处空格"（避开英雄视野/占用格/未开门锁房），但必须在房间外
		for (int i = 0; i < 24; i++) {
			int c = level.randomRespawnCell( spawn );
			if (c == -1) break;
			if (bounds == null || !bounds.containsCell( c, w )) return c;
		}

		//兜底：全图随机空格（房间外）
		ArrayList<Integer> free = new ArrayList<>();
		for (int c = 0; c < level.length(); c++) {
			if (bounds != null && bounds.containsCell( c, w )) continue;
			if (level.passable[c] && !level.solid[c] && Actor.findChar( c ) == null) {
				free.add( c );
			}
		}
		if (!free.isEmpty()) return free.get( Random.Int( free.size() ) );
		return -1;
	}

	private static Level.LockedRoom findRoomBounds( Level level, int trapPos ) {
		if (level.lockedRooms == null) return null;
		for (Level.LockedRoom lr : level.lockedRooms) {
			if (lr.containsCell( trapPos, level.width() )) return lr;
		}
		return null;
	}

	//==================== 清空（到过第 6 层后返回） ====================

	/**
	 * 清空：玩家在本轮内到过第二阶段（第 6 层，Dungeon.deepestFloorReached ≥ 6）后，
	 * 再返回本房间所在层 → 房内所有怪物、宝箱及掉落物品全部清空消失；门解锁；警报陷阱一并移除。
	 * 以警报陷阱作为本房间的持久标记（随层存档）：清空后标记消失 → 天然幂等。
	 * 挂点：Dungeon.switchLevel（上下楼/坠落/读档进入关卡时统一调用）。
	 *
	 * 2026-11-16 无尽模式修复：原用 Statistics.deepestFloor（全历史最深，跨循环不重置），
	 * 第二循环刚进 1~4 层就满足 ≥6，房间生成后立刻被清空（玩家看到“皇家老鼠守卫房间没有人”）。
	 * 改为 Dungeon.deepestFloorReached：该值随无尽循环归零，语义为“本轮内到过第 6 层”。
	 */
	public static void clearIfExpired( Level level ) {
		if (level == null || Dungeon.deepestFloorReached < 6) return;

		RatVaultAlarmTrap trap = findAlarmTrap( level );
		if (trap == null) return;

		Level.LockedRoom bounds = findRoomBounds( level, trap.pos );
		if (bounds == null) return;

		int w = level.width();

		//清房内怪物（ALLY 阵营的随行盟友/宠物除外：它们不是"房内财产"，被顺手抹掉会凭空消失且不留死亡记录）
		for (Mob m : new ArrayList<>( level.mobs )) {
			if (m.alignment == Char.Alignment.ALLY) continue;
			if (bounds.containsCell( m.pos, w )) {
				level.mobs.remove( m );
				if (m.sprite != null) m.sprite.killAndErase();
				m.destroy();
			}
		}

		//清房内掉落堆（含黄金宝箱）
		for (Heap h : new ArrayList<>( level.heaps.valueList() )) {
			if (bounds.containsCell( h.pos, w )) {
				level.heaps.remove( h.pos );
				if (h.sprite != null) h.sprite.kill();
			}
		}

		//解锁房门
		if (bounds.doorCell >= 0 && bounds.doorCell < level.length()
				&& level.map[bounds.doorCell] == Terrain.LOCKED_DOOR) {
			Level.set( bounds.doorCell, Terrain.DOOR );
			GameScene.updateMap( bounds.doorCell );
		}

		//移除警报陷阱（清空后无意义；同时作为"已清空"的持久标记）
		level.traps.remove( trap.pos );
		Level.set( trap.pos, Terrain.EMPTY );
		GameScene.updateMap( trap.pos );
	}
}
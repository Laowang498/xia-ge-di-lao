/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物雪蛋（PetSnowEgg）——雪球驯服后的白色雪蛋。
 *
 * - 不参与战斗、不攻击任何单位；敌人靠近时移速 2 逃跑。
 * - 默认探图：寻找最近的可拾取地面物品（Heap.Type.HEAP，排除商店货架/锁房），
 *   走到物品格后通过 doPickUp 直接放入玩家背包；背包满则改为跟随，腾出空间后自动恢复探图。
 * - 始终驱散自身半径 3 的迷雾，且精灵在视野外也强制可见（visibleOutOfFFOV）。
 * - 长按菜单：跟随 / 探图 / 驻守。
 * - 祭坛死亡 → 原地生成驯服黑蛋（PetBlackEgg，受召唤物增幅）。
 * - 普通死亡 → 记忆标记 dead，进入新楼层满血复活。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetEggMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowEggSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class PetSnowEgg extends DirectableAlly {

	public static final int MODE_FOLLOW = 0;
	public static final int MODE_EXPLORE = 1;
	public static final int MODE_GUARD = 2;

	/** 逃跑后保留威胁目标的回合数。 */
	private static final int FLEE_SETTLE_TURNS = 3;

	/** 默认驯服后立即探图。 */
	private int mode = MODE_EXPLORE;
	private boolean pausedByFullBag = false;
	private Char fleeThreat;
	private int fleeSettleTurns = 0;
	private int exploreTarget = -1;

	{
		spriteClass = SnowEggSprite.class;

		HP = HT = 50;
		defenseSkill = 4;
		EXP = 0;
		maxLvl = 0;

		alignment = Alignment.ALLY;
		state = WANDERING;
		attacksAutomatically = false;

		//不参与战斗，但仍是可跨层的指挥型盟友
		crossesFloors = true;
	}

	@Override
	public int damageRoll() {
		return 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return 0;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	/** 逃跑时移速 2；平时 1。 */
	@Override
	public float speed() {
		return super.speed() * (fleeThreat != null && fleeThreat.isAlive() ? 2f : 1f);
	}

	@Override
	public void aggro( Char ch ) {
		if (ch == null) return;
		fleeThreat = ch;
		fleeSettleTurns = FLEE_SETTLE_TURNS;
		state = WANDERING;
		enemy = null;
	}

	//======================== 指令模式 ========================

	public int mode() {
		return mode;
	}

	public void setMode( int newMode ) {
		mode = newMode;
		exploreTarget = -1;
		pausedByFullBag = false;
		clearDefensingPos();
		enemy = null;
		state = WANDERING;
		fleeThreat = null;
		fleeSettleTurns = 0;
		syncMemory( this );
	}

	public void selectFollow() {
		setMode( MODE_FOLLOW );
	}

	public void selectExplore() {
		setMode( MODE_EXPLORE );
	}

	public void selectGuard() {
		setMode( MODE_GUARD );
	}

	//======================== 每回合 ========================

	@Override
	protected boolean act() {

		if (Dungeon.level == null) {
			diactivate();
			return true;
		}

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//玩家可见该单位的位置：即使它跑出英雄视野，精灵也保持可见
		if (sprite != null) {
			sprite.visibleOutOfFFOV = true;
		}

		revealFogAround3();

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		//1) 威胁检测与逃跑（不参与战斗）
		Char threat = findThreat();
		if (threat != null) {
			fleeThreat = threat;
			fleeSettleTurns = FLEE_SETTLE_TURNS;
		} else if (fleeThreat != null && !fleeThreat.isAlive()) {
			fleeThreat = null;
		}
		if (fleeThreat != null) {
			if (fleeSettleTurns > 0) fleeSettleTurns--;
			if (moveAwayFrom( fleeThreat.pos )) {
				return true;
			}
			if (fleeSettleTurns <= 0) {
				fleeThreat = null;
			}
		}

		//2) 驻守：原地不动、不拾取（受攻击仍会逃跑）
		if (mode == MODE_GUARD) {
			spend( TICK );
			return true;
		}

		//3) 探图：拾取当前格物品 → 背包满则跟随 → 找下一个目标
		if (mode == MODE_EXPLORE) {
			if (tryPickupHere()) {
				spend( TICK );
				return true;
			}
			if (pausedByFullBag) {
				if (bagHasSpace()) {
					pausedByFullBag = false;
				} else {
					return followStep();
				}
			}

			int target = findExploreTarget();
			if (target != -1) {
				int old = pos;
				if (stepToward( target )) {
					spend( 1f / speed() );
					return moveSprite( old, pos );
				}
				exploreTarget = -1;
			}
		}

		//4) 跟随 / 探图找不到目标：回到玩家身边
		return followStep();
	}

	private boolean followStep() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) {
			spend( TICK );
			return true;
		}
		if (Dungeon.level.distance( pos, Dungeon.hero.pos ) <= 1) {
			spend( TICK );
			return true;
		}
		int old = pos;
		if (getCloser( Dungeon.hero.pos )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		spend( TICK );
		return true;
	}

	private boolean moveAwayFrom( int targetPos ) {
		int old = pos;
		if (targetPos != -1 && getFurther( targetPos )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		//被堵住时随机走一步，仍然不反击
		int dest = Dungeon.level.randomDestination( this );
		if (dest != -1 && getCloser( dest )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		return false;
	}

	private Char findThreat() {
		if (fieldOfView == null || Dungeon.level == null) return null;
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.invisible > 0) continue;
			if (ch.alignment != Alignment.ENEMY) continue;
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	//======================== 驱散 3 格迷雾 ========================

	private void revealFogAround3() {
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w;
		int cy = pos / w;
		boolean changed = false;
		for (int dy = -3; dy <= 3; dy++) {
			for (int dx = -3; dx <= 3; dx++) {
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				//圆形近似半径 3（四角不揭示）
				if (dx * dx + dy * dy > 10) continue;
				int cell = x + y * w;
				if (!Dungeon.level.mapped[cell]) {
					Dungeon.level.mapped[cell] = true;
					changed = true;
				}
			}
		}
		if (changed) {
			GameScene.updateFog( pos, 3 );
		}
	}

	//======================== 探图 / 拾取 ========================

	private boolean bagHasSpace() {
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return false;
		return Dungeon.hero.belongings.backpack.items.size()
				< Dungeon.hero.belongings.backpack.capacity();
	}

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
				pausedByFullBag = true;
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "bag_full" ) );
				}
				break;
			}
			picked = true;
		}
		return picked;
	}

	private int findExploreTarget() {
		if (Dungeon.level == null) return -1;

		PathFinder.buildDistanceMap( pos, Dungeon.level.passable );

		//1) 最近的可行走地面物品
		int bestHeap = -1;
		int bestHeapDist = Integer.MAX_VALUE;
		if (Dungeon.level.heaps != null) {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap == null || heap.type != Heap.Type.HEAP) continue;
				if (heap.pos < 0 || heap.pos >= Dungeon.level.length()) continue;
				if (Dungeon.level.isInUnopenedLockedRoom( heap.pos )) continue;
				if (heap.pos == pos) continue;
				int d = PathFinder.distance[heap.pos];
				if (d < bestHeapDist) {
					bestHeapDist = d;
					bestHeap = heap.pos;
				}
			}
		}
		if (bestHeap != -1 && bestHeapDist != Integer.MAX_VALUE) {
			exploreTarget = bestHeap;
			return bestHeap;
		}

		//2) 没有物品：朝最近的未探索可达格走
		int bestCell = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (cell == pos) continue;
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) continue;
			if (Dungeon.level.visited[cell]) continue;
			if (Dungeon.level.isInUnopenedLockedRoom( cell )) continue;
			int d = PathFinder.distance[cell];
			if (d < bestDist) {
				bestDist = d;
				bestCell = cell;
			}
		}
		exploreTarget = bestCell;
		return bestCell;
	}

	private boolean stepToward( int target ) {
		if (rooted || target == pos) return false;
		int step = Dungeon.findStep( this, target, Dungeon.level.passable, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		return true;
	}

	//======================== 死亡 / 祭坛转化 ========================

	@Override
	public void die( Object cause ) {
		boolean altar = SnowEgg.isAltarDeath( this );
		super.die( cause );

		if (altar && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			PetBlackEgg black = new PetBlackEgg();
			black.pos = pos;
			GameScene.add( black );
			Dungeon.level.occupyCell( black );

			PetEggMemory mem = Buff.affect( Dungeon.hero, PetEggMemory.class );
			mem.owned = true;
			mem.dead = false;
			mem.isBlack = true;
			mem.level = 0;
			mem.exp = 0;
			mem.bonusHt = 0;
			mem.bonusMaxAtk = 0;
			mem.kills = 0;
			mem.mode = MODE_FOLLOW;
			mem.leftBehind = false;
			mem.lastFloorKey = floorKey();
			capture( black, mem );

			GLog.p( Messages.get( this, "become_black" ) );
			return;
		}

		if (Dungeon.hero != null) {
			PetEggMemory mem = Buff.affect( Dungeon.hero, PetEggMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.isBlack = false;
			mem.mode = mode;
			mem.leftBehind = false;
			capture( this, mem );
		}
		GLog.n( Messages.get( this, "die" ) );
	}

	//======================== 记忆 / 进层保底 ========================

	private static int floorKey() {
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	private static boolean hasLivingEggPet() {
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs) {
				if ((m instanceof PetSnowEgg || m instanceof PetBlackEgg) && m.isAlive()) return true;
			}
		}
		for (Char ch : Actor.chars()) {
			if ((ch instanceof PetSnowEgg || ch instanceof PetBlackEgg) && ch.isAlive()) return true;
		}
		return false;
	}

	private static boolean onDungeonFloor() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return false;
		if (Dungeon.depth <= 0 || Dungeon.hero.pos < 0) return false;
		return com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
	}

	public static void markOwned( Char pet ) {
		if (Dungeon.hero == null) return;
		PetEggMemory mem = Buff.affect( Dungeon.hero, PetEggMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.lastFloorKey = floorKey();
		capture( pet, mem );
	}

	public static void syncMemory( Char pet ) {
		if (Dungeon.hero == null) return;
		PetEggMemory mem = Dungeon.hero.buff( PetEggMemory.class );
		if (mem != null) {
			mem.owned = true;
			capture( pet, mem );
		}
	}

	public static void capture( Char pet, PetEggMemory mem ) {
		if (pet instanceof PetSnowEgg) {
			mem.isBlack = false;
			mem.mode = ((PetSnowEgg) pet).mode;
		} else if (pet instanceof PetBlackEgg) {
			PetBlackEgg black = (PetBlackEgg) pet;
			mem.isBlack = true;
			mem.level = black.petLevel;
			mem.exp = black.petExp;
			mem.bonusHt = black.bonusHt;
			mem.bonusMaxAtk = black.bonusMaxAtk;
			mem.kills = black.kills;
		}
	}

	/**
	 * 进层保底（GameScene 每层调用）：
	 * 1) 场上有存活雪蛋系宠物 → 登记/刷新快照；
	 * 2) 已死亡 → 仅在真正的新楼层复活；
	 * 3) 非死亡却不在场上 → 直接还原（覆盖非 die() 途径的静默丢失）。
	 */
	public static void ensureOnFloor( boolean newFloorDescend ) {
		if (!onDungeonFloor()) return;
		PetEggMemory mem = Dungeon.hero.buff( PetEggMemory.class );

		if (hasLivingEggPet()) {
			if (mem == null) mem = Buff.affect( Dungeon.hero, PetEggMemory.class );
			mem.owned = true;
			mem.dead = false;
			mem.leftBehind = false;
			mem.lastFloorKey = floorKey();
			for (Char ch : Actor.chars()) {
				if (ch instanceof PetSnowEgg || ch instanceof PetBlackEgg) {
					capture( ch, mem );
				}
			}
			return;
		}

		if (mem == null || !mem.owned) return;

		if (mem.dead) {
			if (newFloorDescend && spawnRevived( mem )) {
				GLog.p( Messages.get( PetSnowEgg.class, "revive" ) );
			}
			return;
		}

		if (mem.leftBehind) return;

		if (spawnRevived( mem )) {
			GLog.w( Messages.get( PetSnowEgg.class, "restore" ) );
		}
	}

	public static void watchdogSweep() {
		if (!onDungeonFloor()) return;
		PetEggMemory mem = Dungeon.hero.buff( PetEggMemory.class );
		if (mem == null || !mem.owned || mem.dead || mem.leftBehind) return;
		if (mem.lastFloorKey != floorKey()) return;
		if (hasLivingEggPet()) return;
		if (spawnRevived( mem )) {
			GLog.w( Messages.get( PetSnowEgg.class, "restore" ) );
		}
	}

	public static void noteLeftBehindOnTransition() {
		if (Dungeon.hero == null) return;
		PetEggMemory mem = Dungeon.hero.buff( PetEggMemory.class );
		if (mem != null && mem.owned) mem.leftBehind = true;
	}

	private static boolean spawnRevived( PetEggMemory mem ) {
		if (Dungeon.level == null || Dungeon.hero == null) return false;
		if (hasLivingEggPet()) return false;

		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = Dungeon.hero.pos + n;
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.passable[c] && !Dungeon.level.avoid[c]
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return false;

		int cell = Random.element( spots );
		Char pet;
		if (mem.isBlack) {
			PetBlackEgg black = new PetBlackEgg();
			black.petLevel = mem.level;
			black.petExp = mem.exp;
			black.bonusHt = mem.bonusHt;
			black.bonusMaxAtk = mem.bonusMaxAtk;
			black.kills = mem.kills;
			black.HT = PetBlackEgg.BASE_HT + black.petLevel * 4 + black.bonusHt;
			black.HP = black.HT;
			pet = black;
		} else {
			PetSnowEgg white = new PetSnowEgg();
			white.mode = mem.mode;
			pet = white;
		}

		pet.pos = cell;
		mem.dead = false;              //先乐观清标记；放置瞬间死亡会被 die() 重新置 true
		GameScene.add( (Mob) pet );
		Dungeon.level.occupyCell( pet );
		if (mem.dead) return false;

		mem.owned = true;
		mem.lastFloorKey = floorKey();
		return true;
	}

	//======================== 描述 / 存档 ========================

	@Override
	public String description() {
		String modeName = mode == MODE_EXPLORE ? Messages.get( this, "mode_explore" )
				: mode == MODE_GUARD ? Messages.get( this, "mode_guard" )
				: Messages.get( this, "mode_follow" );
		return Messages.get( this, "desc", HP, HT, modeName,
				pausedByFullBag ? Messages.get( this, "bag_full_state" ) : Messages.get( this, "bag_ok_state" ) );
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite != null) {
			sprite.visibleOutOfFFOV = true;
		}
	}

	private static final String MODE_KEY = "pet_snow_egg_mode";
	private static final String PAUSED_KEY = "pet_snow_egg_paused";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MODE_KEY, mode );
		bundle.put( PAUSED_KEY, pausedByFullBag );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		mode = bundle.contains( MODE_KEY ) ? bundle.getInt( MODE_KEY ) : MODE_EXPLORE;
		pausedByFullBag = bundle.contains( PAUSED_KEY ) && bundle.getBoolean( PAUSED_KEY );
		if (sprite != null) sprite.visibleOutOfFFOV = true;
	}
}

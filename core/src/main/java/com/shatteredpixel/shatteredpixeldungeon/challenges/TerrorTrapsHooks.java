package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;

/**
 * 恐怖陷阱挑战（玩家口径 2026-11-03）：
 *
 * 1) 陷阱数量：+10%（第 1 层）→ +200%（第 14 层起封顶）线性递增（scaleCount）；
 *    密度上限由"每 5 格 1 陷阱"放宽到"每 3 格 1 陷阱"（RegularPainter.paintTraps 内），
 *    否则 +200% 会被原上限压住触顶失效。
 * 2) 隐藏陷阱占比同步增加：显现概率系数 1.0 → 0.5（第 1 层 → 第 14 层线性）。
 * 3) 跨阶段陷阱：更深区域的标准陷阱类注入当前楼层陷阱池；每个注入类的权重 =
 *    名义权重 1 ×（1 − 降幅），降幅 70%（第 1 层）→ 10%（第 14 层线性递减后保持）。
 *    仅用标准五区（下水道/监狱/洞穴/城市/神殿）陷阱类，特殊机制层（雪原等）专属陷阱不参与。
 * 4) 初始物品堆/宝箱下方 10% → 70%（第 14 层封顶）概率埋 1 个隐藏随机陷阱
 *    （池 = 当前阶段 ∪ 更深阶段；排除商店货架 FOR_SALE / 宝箱怪 MIMIC / 墓碑 TOMB / 土堆）。
 * 5) BOSS 层全跳过（数量/注入/隐阱均不生效）。
 * 6) 前 5 层不出现隐藏陷阱：数量照常，但所有陷阱强制显型（玩家口径 2026-11-03）。
 */
public class TerrorTrapsHooks {

	/** 挑战是否生效。 */
	public static boolean active(){
		return Dungeon.isChallenged( Challenges.TERROR_TRAPS );
	}

	/**
	 * 支线层豁免（2026-11-22 玩家口径）：所有支线层（宝库/挖矿/围攻/战火支线等，Dungeon.branch != 0）
	 * 不触发恐怖陷阱（数量增幅/跨阶段注入/隐藏陷阱/密度放宽/全显型均不生效）。
	 *
	 * 注意：楼层生成期 Dungeon.level 尚未赋值（newLevel 先置 null，switchLevel 末尾才赋值），
	 * 因此不能用 Dungeon.level 判定（旧实现因此恒为 false，导致支线层仍然吃到恐怖陷阱增幅）。
	 * Dungeon.branch 在 create() 之前就已确定，这里直接用它；试炼之地（TRIAL_BRANCH）整局复用
	 * 主线关卡、属于独立模式而非支线，仍需正常触发挑战。
	 */
	public static boolean sideLevelExempt(){
		return Dungeon.branch != 0
				&& Dungeon.branch != com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
	}

	//========================= 线性进度（1 层 0 → 14 层 1 封顶） =========================

	/** 有效深度：试炼之地按等效主线深度映射，避免章节错位。 */
	private static int effectiveDepth(){
		return com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				? com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth()
				: Dungeon.depth;
	}

	/** 第 1 层 0 → 第 14 层 1（封顶）。 */
	private static float ramp(){
		int d = Math.max( 1, effectiveDepth() );
		return Math.min( 1f, (d - 1) / 13f );
	}

	/** 楼层 → 区域阶段（0 下水道 1-5 / 1 监狱 6-10 / 2 洞穴 11-15 / 3 城市 16-20 / 4 神殿 21-25）。 */
	private static int stageOf( int depth ){
		return Math.min( 4, Math.max( 0, (depth - 1) / 5 ) );
	}

	//========================= 陷阱数量 / 隐阱占比 =========================

	/** 陷阱数量缩放：×（1 + 10% → +200%）；支线层豁免（2026-11-14）。 */
	public static int scaleCount( int base ){
		if (sideLevelExempt()) return base;
		return Math.round( base * (1f + 0.10f + 1.90f * ramp()) );
	}

	/** 密度上限分母：挑战下 5 → 3（保证 +200% 可生效）；支线层豁免保持原版 5。 */
	public static int densityDivisor(){
		return sideLevelExempt() ? 5 : 3;
	}

	/** 显现概率系数：1.0（第 1 层）→ 0.5（第 14 层封顶）——隐藏陷阱占比随楼层提升；支线层豁免（2026-11-14）。 */
	public static float revealedChanceFactor(){
		if (sideLevelExempt()) return 1f;
		return 1f - 0.5f * ramp();
	}

	/** 前 5 层不出现隐藏陷阱（玩家口径 2026-11-03）：所有陷阱强制显型。 */
	public static boolean noHiddenTraps(){
		return active() && effectiveDepth() <= 5;
	}

	/** 把所有隐藏陷阱显型（前 5 层兜底：覆盖房间自带陷阱等非 painter 来源）。 */
	public static void revealAllTraps( Level level ){
		if (level == null) return;
		for (Trap trap : level.traps.valueList()){
			if (trap == null || trap.visible) continue;
			int pos = trap.pos;
			if (pos < 0 || pos >= level.map.length) continue;
			trap.reveal();
			if (level.map[pos] == Terrain.SECRET_TRAP){
				level.map[pos] = Terrain.TRAP;
			}
		}
	}

	//========================= 跨阶段陷阱池 =========================

	/** 标准五区陷阱池（与各 Level.trapClasses() 保持同源；BOSS 层与特殊层专属陷阱不参与）。 */
	@SuppressWarnings({"rawtypes"})
	private static final Class[][] STAGE_POOLS = {
			//下水道 1-5
			{ com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap.class },
			//监狱 6-10
			{ com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap.class },
			//洞穴 11-15
			{ com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap.class },
			//城市 16-20
			{ com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap.class,
			  com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap.class },
			//神殿 21-25
			{ com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap.class }
	};

	/** 跨阶段降幅：70%（第 1 层）→ 10%（第 14 层线性递减后保持）。 */
	public static float crossStageReduction(){
		return 0.70f - 0.60f * ramp();
	}

	/** 指定类是否已在池中。 */
	private static boolean contains( Class<?>[] classes, Class<?> c ){
		for (Class<?> k : classes){
			if (k == c) return true;
		}
		return false;
	}

	/**
	 * 跨阶段池注入：把更深阶段、且当前池没有的陷阱类追加进池。
	 * 返回 Object[]{Class[], float[]}（扩展后的池），无可注入内容时返回 null。
	 */
	@SuppressWarnings("unchecked")
	public static Object[] augmentPool( Class<?>[] classes, float[] chances ){
		if (!active()) return null;
		//支线层豁免（2026-11-14）：小恶魔宝库等支线层不注入跨阶段陷阱
		if (sideLevelExempt()) return null;
		int stage = stageOf( effectiveDepth() );

		ArrayList<Class<?>> extra = new ArrayList<>();
		for (int s = stage + 1; s < STAGE_POOLS.length; s++){
			for (Class<?> c : STAGE_POOLS[s]){
				if (!contains( classes, c ) && !extra.contains( c )) extra.add( c );
			}
		}
		if (extra.isEmpty()) return null;

		float weight = 1f * (1f - crossStageReduction());
		Class<?>[] nC = new Class[classes.length + extra.size()];
		float[] nW = new float[chances.length + extra.size()];
		System.arraycopy( classes, 0, nC, 0, classes.length );
		System.arraycopy( chances, 0, nW, 0, chances.length );
		for (int i = 0; i < extra.size(); i++){
			nC[classes.length + i] = extra.get( i );
			nW[chances.length + i] = weight;
		}
		return new Object[]{ nC, nW };
	}

	/** 隐阱随机池：当前阶段 ∪ 更深阶段（物品堆下埋阱用）。 */
	private static Class<?>[] randomTrapPool(){
		int stage = stageOf( effectiveDepth() );
		ArrayList<Class<?>> pool = new ArrayList<>();
		for (int s = stage; s < STAGE_POOLS.length; s++){
			for (Class<?> c : STAGE_POOLS[s]){
				if (!pool.contains( c )) pool.add( c );
			}
		}
		return pool.toArray( new Class<?>[0] );
	}

	//========================= 物品堆/宝箱隐阱 =========================

	/** 允许埋阱的堆类型：普通物品堆 + 宝箱/上锁金箱/水晶箱 + 骸骨堆（排除商店货架/宝箱怪墓碑/土堆/紫箱）。 */
	private static boolean trappableHeap( Heap heap ){
		Heap.Type t = heap.type;
		return t == Heap.Type.HEAP
				|| t == Heap.Type.CHEST
				|| t == Heap.Type.LOCKED_CHEST
				|| t == Heap.Type.CRYSTAL_CHEST
				|| t == Heap.Type.SKELETON
				|| t == Heap.Type.REMAINS;
	}

	/** 楼层生成尾段（Level.create 调用）：初始物品堆/宝箱下方按深度概率埋隐藏随机陷阱；支线层豁免（2026-11-14）。 */
	public static void tryHideTrapsUnderHeaps( Level level ){
		if (!active()) return;
		//支线层豁免（2026-11-14）：小恶魔宝库等支线层不在物品堆/宝箱下埋隐藏陷阱
		if (sideLevelExempt()) return;
		if (Dungeon.bossLevel()) return;
		//前 5 层不出现隐藏陷阱：不往物品堆/宝箱下埋
		if (noHiddenTraps()) return;
		if (level == null) return;

		float chance = 0.10f + 0.60f * ramp();   //10%（1 层）→ 70%（14 层封顶）
		Class<?>[] pool = randomTrapPool();
		if (pool.length == 0) return;

		//keyArray 快照遍历（本项目 SparseArray 无 keyAt/valueAt/size）：只改 trap 表与地图，无并发修改问题
		SparseArray<Heap> heaps = level.heaps;
		if (heaps == null) return;
		for (int pos : heaps.keyArray()){
			Heap heap = heaps.get( pos );
			if (heap == null || !trappableHeap( heap )) continue;
			if (Random.Float() >= chance) continue;

			@SuppressWarnings("unchecked")
			Class<? extends Trap> trapClass = (Class<? extends Trap>) pool[Random.Int( pool.length )];
			Trap trap = Reflection.newInstance( trapClass );
			trap.hide();
			level.setTrap( trap, pos );
			//必须走 Level.set：它除了写 map，还会 updateCellFlags 重建 secret[]/passable[] 等。
			//只写 level.map 会让 secret[pos] 保持 false，而 Hero 搜索陷阱判的是 Dungeon.level.secret[curr]，
			//这些埋在物品堆下的隐藏陷阱就永远搜不出来（2026-11-04 修复）。
			Level.set( pos, Terrain.SECRET_TRAP, level );
		}
	}
}

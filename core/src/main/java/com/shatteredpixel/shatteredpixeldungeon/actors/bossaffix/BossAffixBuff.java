/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条承载 Buff：挂在 BOSS 身上，记录其随机到的 3 条词条 id，
 * 以及部分词条所需的运行时状态（适应类型/减免、精英守卫是否已生成）。
 * 不显示图标（沿用 Buff 默认 icon() = NONE），仅在 BOSS「查看描述」中呈现。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.watabou.utils.Bundle;

import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class BossAffixBuff extends Buff {

	private int[] ids = new int[0];

	// 精英守卫：是否已生成（防止 assignBoss 多次触发重复生成）
	private boolean guardsSpawned = false;

	// 适应：当前适应的伤害类型 + 已累积减免（同类每次 +0.4，换类归零）
	private String adaptType = null;
	private float adaptReduction = 0f;
	// 适应：本段适应已持续过的 BOSS 回合数
	// （新设定 2026-10-18：效果"最多持续 4 回合，4 回合后恢复正常"，计时只在 BOSS 回合推进，
	//   同类受击的累加**不会**刷新计时，因此窗口绝不会被延长）
	private int adaptTurns = 0;

	// 能量护盾：开局永续护盾是否已发放（防止战斗开始多次发放）
	private boolean shieldInitialized = false;

	// 毒雾弥漫：战斗开始后开始计时；poisonTurn 为全局回合计数
	private boolean poisonFogStarted = false;
	private int poisonTurn = 0;

	// 陷阱大师：是否已布置陷阱
	private boolean trapsSpawned = false;

	// 陷阱大师：本词条实际放置的陷阱格，以及各格布置前的原地形（BOSS 死亡时清除陷阱并还原地形）
	private int[] trapCells = new int[0];
	private int[] trapTerrains = new int[0];

	// 镜像分裂：是否已分裂（仅一次）
	private boolean mirrorSplit = false;

	// 水银/落石/增援：战斗是否已开始（首次上血条置位）与战斗回合计数（每 BOSS 行动回合 +1）
	private boolean battleStarted = false;
	private int battleTurn = 0;

	// 落石：已触发次数（每第 3 次为强化形态）
	private int rockfallTriggers = 0;

	// 增援：已成功刷出的波数（至多 5 波）
	private int reinforceWaves = 0;

	public int[] ids(){
		return ids;
	}

	public void setIds(int[] ids){
		this.ids = ids != null ? ids : new int[0];
	}

	/** 是否带有指定词条。 */
	public boolean has(int affixId){
		for (int id : ids){
			if (id == affixId) return true;
		}
		return false;
	}

	public boolean has(BossAffix affix){
		return affix != null && has(affix.id());
	}

	public boolean guardsSpawned(){
		return guardsSpawned;
	}

	public void markGuardsSpawned(){
		guardsSpawned = true;
	}

	public String adaptType(){
		return adaptType;
	}

	public void setAdaptType(String type){
		this.adaptType = type;
	}

	public float adaptReduction(){
		return adaptReduction;
	}

	public void setAdaptReduction(float reduction){
		this.adaptReduction = reduction;
	}

	/** 适应：本段适应已持续的 BOSS 回合数（0 = 尚未开始计时）。 */
	public int adaptTurns(){
		return adaptTurns;
	}

	public void setAdaptTurns(int turns){
		this.adaptTurns = turns;
	}

	public boolean shieldInitialized(){
		return shieldInitialized;
	}

	public void markShieldInitialized(){
		shieldInitialized = true;
	}

	/** 开始在 BOSS 回合中计时毒雾（poisonTurn 归零，从下一回合起为 1）。 */
	public void markPoisonFogStarted(){
		poisonFogStarted = true;
		poisonTurn = 0;
	}

	public boolean poisonFogStarted(){
		return poisonFogStarted;
	}

	public int poisonTurn(){
		return poisonTurn;
	}

	public boolean trapsSpawned(){
		return trapsSpawned;
	}

	public void markTrapsSpawned(){
		trapsSpawned = true;
	}

	/** 陷阱大师：已布置的陷阱格。 */
	public int[] trapCells(){
		return trapCells;
	}

	/** 陷阱大师：各陷阱格的原地形（与 trapCells 一一对应）。 */
	public int[] trapTerrains(){
		return trapTerrains;
	}

	public void setTrapCells(int[] cells, int[] terrains){
		trapCells = cells != null ? cells : new int[0];
		trapTerrains = terrains != null ? terrains : new int[0];
	}

	public void clearTrapCells(){
		trapCells = new int[0];
		trapTerrains = new int[0];
	}

	public boolean mirrorSplit(){
		return mirrorSplit;
	}

	public void markMirrorSplit(){
		mirrorSplit = true;
	}

	/** 战斗是否已开始（首次上血条置位；幂等，读档后保持）。 */
	public boolean battleStarted(){
		return battleStarted;
	}

	/** 标记战斗开始（仅在未开始时置位；battleTurn 归零）。 */
	public void markBattleStarted(){
		if (!battleStarted){
			battleStarted = true;
			battleTurn = 0;
		}
	}

	/** 战斗回合计数（战斗开始后每 BOSS 行动回合 +1；0 = 尚未推进）。 */
	public int battleTurn(){
		return battleTurn;
	}

	/** 落石已触发次数。 */
	public int rockfallTriggers(){
		return rockfallTriggers;
	}

	/** 落石触发计数 +1，返回本次是第几次触发（1 起）。 */
	public int incrementRockfallTriggers(){
		return ++rockfallTriggers;
	}

	/** 增援已成功刷出的波数。 */
	public int reinforceWaves(){
		return reinforceWaves;
	}

	public void incrementReinforceWaves(){
		reinforceWaves++;
	}

	/** 每回合计时（毒雾弥漫 + 水银/落石/增援共用的战斗回合计数）。 */
	@Override
	public boolean act(){
		if (poisonFogStarted){
			poisonTurn++;
			// 2026-10-15：释放间隔再延长 4 回合（10 → 14）；首触仍在第 4 回合不变。
			if (poisonTurn == 4 || (poisonTurn > 4 && (poisonTurn - 4) % 14 == 0)){
				BossAffixFuncs.poisonFogTick(target, poisonTurn);
			}
		}
		if (battleStarted){
			battleTurn++;
			BossAffixFuncs.onBossBattleTurn(target, battleTurn);
		}
		//愤怒粒子：每回合按当前生效层数（含寒意中断）刷新密度
		BossAffixFuncs.refreshRageVisual(target);
		spend(TICK);
		return true;
	}

	/**
	 * 愤怒粒子：附着/读档重新挂接（updateSpriteState）时刷新表现；卸载时清除。
	 */
	@Override
	public void fx(boolean on){
		if (on){
			BossAffixFuncs.refreshRageVisual(target);
		} else if (target != null && target.sprite != null){
			target.sprite.setRageStacks(0);
		}
	}

	/** 毒雾弥漫：获得中毒类免疫（毒气/中毒/腐蚀）。 */
	@Override
	public HashSet<Class> immunities(){
		HashSet<Class> set = super.immunities();
		if (has(BossAffix.POISON_FOG)){
			set.add(ToxicGas.class);
			set.add(Poison.class);
			set.add(Corrosion.class);
		}
		return set;
	}

	private static final String IDS = "ids";
	private static final String GUARDS = "guards";
	private static final String ADAPT_TYPE = "adapt_type";
	private static final String ADAPT_RED = "adapt_red";
	private static final String ADAPT_TURNS = "adapt_turns";
	private static final String SHIELD_INIT = "shield_init";
	private static final String FOG_STARTED = "fog_started";
	private static final String POISON_TURN = "poison_turn";
	private static final String TRAPS_DONE = "traps_done";
	private static final String TRAP_CELLS = "trap_cells";
	private static final String TRAP_TERRS = "trap_terrs";
	private static final String MIRROR_DONE = "mirror_done";
	private static final String BATTLE_STARTED = "battle_started";
	private static final String BATTLE_TURN = "battle_turn";
	private static final String ROCKFALL_TRIG = "rockfall_trig";
	private static final String REINF_WAVES = "reinf_waves";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(IDS, ids);
		bundle.put(GUARDS, guardsSpawned);
		if (adaptType != null) bundle.put(ADAPT_TYPE, adaptType);
		bundle.put(ADAPT_RED, adaptReduction);
		bundle.put(ADAPT_TURNS, adaptTurns);
		bundle.put(SHIELD_INIT, shieldInitialized);
		bundle.put(FOG_STARTED, poisonFogStarted);
		bundle.put(POISON_TURN, poisonTurn);
		bundle.put(TRAPS_DONE, trapsSpawned);
		bundle.put(TRAP_CELLS, trapCells);
		bundle.put(TRAP_TERRS, trapTerrains);
		bundle.put(MIRROR_DONE, mirrorSplit);
		bundle.put(BATTLE_STARTED, battleStarted);
		bundle.put(BATTLE_TURN, battleTurn);
		bundle.put(ROCKFALL_TRIG, rockfallTriggers);
		bundle.put(REINF_WAVES, reinforceWaves);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		ids = bundle.contains(IDS) ? bundle.getIntArray(IDS) : new int[0];
		guardsSpawned = bundle.getBoolean(GUARDS);
		adaptType = bundle.contains(ADAPT_TYPE) ? bundle.getString(ADAPT_TYPE) : null;
		adaptReduction = bundle.getFloat(ADAPT_RED);
		//旧档兜底：无本字段时视为"未开始计时"（不改动旧档行为）
		adaptTurns = bundle.contains(ADAPT_TURNS) ? bundle.getInt(ADAPT_TURNS) : 0;
		shieldInitialized = bundle.contains(SHIELD_INIT) && bundle.getBoolean(SHIELD_INIT);
		poisonFogStarted = bundle.contains(FOG_STARTED) && bundle.getBoolean(FOG_STARTED);
		poisonTurn = bundle.contains(POISON_TURN) ? bundle.getInt(POISON_TURN) : 0;
		trapsSpawned = bundle.contains(TRAPS_DONE) && bundle.getBoolean(TRAPS_DONE);
		trapCells = bundle.contains(TRAP_CELLS) ? bundle.getIntArray(TRAP_CELLS) : new int[0];
		trapTerrains = bundle.contains(TRAP_TERRS) ? bundle.getIntArray(TRAP_TERRS) : new int[0];
		mirrorSplit = bundle.contains(MIRROR_DONE) && bundle.getBoolean(MIRROR_DONE);
		battleStarted = bundle.contains(BATTLE_STARTED) && bundle.getBoolean(BATTLE_STARTED);
		battleTurn = bundle.contains(BATTLE_TURN) ? bundle.getInt(BATTLE_TURN) : 0;
		rockfallTriggers = bundle.contains(ROCKFALL_TRIG) ? bundle.getInt(ROCKFALL_TRIG) : 0;
		reinforceWaves = bundle.contains(REINF_WAVES) ? bundle.getInt(REINF_WAVES) : 0;
	}
}

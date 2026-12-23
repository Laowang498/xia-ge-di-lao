/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物熊：由野生小熊被"投喂神秘的肉/烤肉/熟肉"25% 概率驯服而来（原地变身）。
 * - 继承 DirectableAlly（=召唤物）：受召唤物增幅影响（SummonRingFuncs.isSummon 对 DirectableAlly 恒 true）；
 *   玩家双击可令其前往指定区域驻守（defendPos）。
 * - 基础数据（1级）= 野生小熊：HP50 / 攻击 2~8 / 命中 11 / 闪避 4 / 移速 1（宠物不再用 0.5）。
 * - 成长（上限15级）：每级 +5 最大生命、+1~3 攻击力；玩家获得经验时宠物获得一半(至少1)。
 *   升级经验：1→2 级需 22；2 级起按宠物史莱姆公式（玩家同级所需×70%）。
 * - 脱战 5 回合后每回合恢复 2% 最大生命（至少1点）。
 * - 被动防御：进入战斗起前 3 回合 = 4~10+等级；之后衰竭为 2~5+等级×0.5（脱战重置）。
 * - 灼烧：自身带灼烧时额外获得恐惧并寻找水格灭火（与野生熊一致）。
 * - 死亡：成长快照存入 PetBearMemory，玩家进入新楼层时满血复活。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetBearMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PetBearSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class PetBear extends DirectableAlly {

	public static final int MAX_LEVEL = 15;
	/** 1 级基础最大生命值（= 野生小熊 HP）。 */
	public static final int BASE_HT = 50;
	/** 每级增加的最大生命值。 */
	public static final int HT_PER_LEVEL = 5;
	/** 1→2 级所需经验。 */
	public static final int FIRST_LEVEL_EXP = 22;

	public int petLevel = 1;
	private int petExp = 0;
	private int bonusAtk = 0;

	/** 连续脱战回合计数（≥5 后每回合回血）。 */
	private int idleHealTurns = 0;
	/** 当前战斗已持续回合数（用于防御被动）。 */
	private int combatTurns = 0;

	{
		spriteClass = PetBearSprite.class;

		HP = HT = BASE_HT;
		defenseSkill = 4;
		EXP = 0;             //宠物不提供经验
		alignment = Alignment.ALLY;
		state = WANDERING;
	}

	//======================== 数值 ========================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2 + bonusAtk, 8 + bonusAtk );
	}

	@Override
	public int attackSkill( Char target ) {
		return 11;
	}

	/**
	 * 防御被动：进入战斗起前 3 回合 = 4~10+等级；之后衰竭为 2~5+等级×0.5。
	 * 脱战（combatTurns==0）按衰竭档处理。
	 */
	@Override
	public int drRoll() {
		int half = petLevel / 2;
		if (combatTurns >= 1 && combatTurns <= 3) {
			return Random.NormalIntRange( 4 + petLevel, 10 + petLevel );
		}
		return Random.NormalIntRange( 2 + half, 5 + half );
	}

	//======================== 每回合：灼烧找水 + 脱战回血 ========================

	@Override
	protected boolean act() {

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		//灼烧：额外恐惧（持续刷新）并寻找水格灭火（宠物同样生效）
		if (buff( Burning.class ) != null) {
			Buff.affect( this, Terror.class, Terror.DURATION );
			int water = nearestWaterCell();
			if (water != -1 && pos != water) {
				int old = pos;
				int step = Dungeon.findStep( this, water, Dungeon.level.passable, fieldOfView, true );
				if (step != -1) {
					move( step );
					spend( 1f / speed() );
					return moveSprite( old, pos );
				}
			}
		}

		boolean result = super.act();

		//战斗回合计数 + 脱战回血
		boolean inCombat = (enemy != null && enemy.isAlive());
		if (inCombat) {
			combatTurns++;
			idleHealTurns = 0;
		} else {
			combatTurns = 0;
			idleHealTurns++;
			if (idleHealTurns >= 5 && HP < HT) {
				int heal = Math.max( 1, Math.round( HT * 0.02f ) );
				int healed = Math.min( heal, HT - HP );
				HP += healed;
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
				}
			}
		}

		return result;
	}

	/** 最近的水格（可站立、无单位）。 */
	private int nearestWaterCell() {
		Level level = Dungeon.level;
		if (level == null) return -1;
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!level.water[cell] || !level.passable[cell] || level.solid[cell]) continue;
			if (Actor.findChar( cell ) != null) continue;
			int d = level.distance( pos, cell );
			if (d < bestD) {
				bestD = d;
				best = cell;
			}
		}
		return best;
	}

	//======================== 成长 ========================

	/**
	 * 被主人投喂肉（2026-10-10 新增）：吃掉并回复 20% 最大生命（至少 1 点，与野生小熊口径一致）。
	 * 满血也照吃（不返还），只是不回血；命中冒黑烟 + 爱心，回复时飘绿字并日志提示。
	 * 由 Food.tryFeedBear 在肉落点 1 格内发现宠物熊时调用；肉已被吃掉，不落地。
	 */
	public void feedMeat() {
		if (sprite != null) {
			sprite.centerEmitter().start( Speck.factory( Speck.SMOKE ), 0.05f, 10 );
			sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 6 );
		}
		if (HP < HT) {
			int heal = Math.max( 1, Math.round( HT * 0.20f ) );
			int healed = Math.min( heal, HT - HP );
			HP += healed;
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
			GLog.p( Messages.get( this, "feed_heal", healed ) );
		} else {
			GLog.i( Messages.get( this, "feed_full" ) );
		}
	}

	/** 升级所需经验：1→2 级为 22；2 级起按宠物史莱姆公式（玩家同级所需×70%）。 */
	public int maxExp() {
		if (petLevel <= 1) return FIRST_LEVEL_EXP;
		return Math.round( (5 + petLevel * 5) * 0.7f );
	}

	/** 获得经验并处理连续升级。 */
	public void gainExp( int amount ) {
		petExp += amount;
		while (petLevel < MAX_LEVEL && petExp >= maxExp()) {
			petExp -= maxExp();
			petLevel++;
			HT += HT_PER_LEVEL;
			HP = Math.min( HT, HP + HT_PER_LEVEL );
			bonusAtk += Random.NormalIntRange( 1, 3 );
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "levelup" ) );
			}
		}
		//同步成长快照：宠物在本层突然消失时按最新成长还原
		syncMemoryIfOwned();
	}

	/** 若玩家已登记过本宠物，则刷新成长快照（供死亡/消失后还原）。 */
	private void syncMemoryIfOwned() {
		if (Dungeon.hero == null) return;
		PetBearMemory mem = Dungeon.hero.buff( PetBearMemory.class );
		if (mem != null) captureSnapshot( this, mem );
	}

	/** 玩家获得经验时，宠物熊获得一半（至少 1 点）。 */
	public static void gainExpFromHero( int heroExp ) {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetBear) {
				((PetBear) ch).gainExp( Math.max( 1, heroExp / 2 ) );
			}
		}
	}

	//======================== 复活 / 保底还原 ========================

	@Override
	public void die( Object cause ) {
		//死亡瞬间把成长快照存入英雄身上的静默追踪buff，进入新楼层时满血复活
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			PetBearMemory mem = Buff.affect( Dungeon.hero, PetBearMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.leftBehind = false;
			captureSnapshot( this, mem );
		}
		GLog.n( Messages.get( this, "die" ) );
		super.die( cause );
	}

	// ---- 保底：宠物"消失"后必定能还原（硬编码兜底，不依赖死因）----

	/** 当前楼层键（层号 + 1000*支线号），用于区分"本层失踪"与"跨层未跟随"。 */
	private static int floorKey() {
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	/** 是否存在存活的宠物熊实例。 */
	private static boolean hasLivingPet() {
		if (Dungeon.level != null){
			for (Mob m : Dungeon.level.mobs){
				if (m instanceof PetBear && m.isAlive()) return true;
			}
		}
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetBear && ch.isAlive()) return true;
		}
		return false;
	}

	/** 是否处于可安全生成宠物的地牢场景（避免在换层/营地/结算等上下文误生成）。 */
	private static boolean onDungeonFloor() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return false;
		if (Dungeon.depth <= 0 || Dungeon.hero.pos < 0) return false;
		return com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
	}

	/** 记录"玩家已拥有宠物熊"：获得宠物的瞬间就把成长快照写入玩家身上的静默记忆buff（随存档持久化）。 */
	public static void markOwned( PetBear pet ) {
		if (Dungeon.hero == null) return;
		PetBearMemory mem = Buff.affect( Dungeon.hero, PetBearMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.lastFloorKey = floorKey();
		captureSnapshot( pet, mem );
	}

	/** 把宠物的当前成长写入记忆快照（死亡/消失后据此还原）。 */
	private static void captureSnapshot( PetBear pet, PetBearMemory mem ) {
		mem.level = pet.petLevel;
		mem.exp = pet.petExp;
		mem.bonusAtk = pet.bonusAtk;
	}

	/**
	 * 进层保底（每次抵达楼层时由 GameScene 调用：下楼/跌落/上楼/读档/复活/支线返回全覆盖）：
	 * 1) 场上有存活宠物 → 登记/刷新成长快照（兼容旧档首次登记），并清除死亡/未跟随标记；
	 * 2) 宠物已死亡 → 仅在"真正的新楼层"满血复活（沿用既有口径，防上下楼往返刷复活）；
	 * 3) 宠物非死亡却不在场上 → 直接还原（满血）。
	 */
	public static void ensureOnFloor( boolean newFloorDescend ) {
		if (!onDungeonFloor()) return;
		PetBearMemory mem = Dungeon.hero.buff( PetBearMemory.class );

		if (hasLivingPet()){
			if (mem == null) mem = Buff.affect( Dungeon.hero, PetBearMemory.class );
			mem.owned = true;
			mem.dead = false;
			mem.leftBehind = false;
			mem.lastFloorKey = floorKey();
			for (Char ch : Actor.chars()){
				if (ch instanceof PetBear && ch.isAlive()){
					captureSnapshot( (PetBear) ch, mem );
				}
			}
			return;
		}

		if (mem == null || !mem.owned) return;

		if (mem.dead){
			//已死亡：只在真正的新楼层复活（既有设计口径：不随上下楼往返刷复活）
			if (newFloorDescend && spawnRevived( mem )){
				GLog.p( Messages.get( PetBear.class, "revive" ) );
			}
			return;
		}

		//本次换层刻意不带跨层盟友（16~20层支线 branch 切换）：宠物仍在原层存档里，不算丢失
		if (mem.leftBehind) return;

		//非死亡却不在场上 = 被非 die() 途径清掉了 → 直接还原
		if (spawnRevived( mem )){
			GLog.w( Messages.get( PetBear.class, "restore" ) );
		}
	}

	/**
	 * 本层巡检（由 PetBearMemory.act 每3个心跳调用一次）：仅处理"最后一次被看见就在本层、如今却不在场上"的失踪。
	 */
	public static void watchdogSweep() {
		if (!onDungeonFloor()) return;
		PetBearMemory mem = Dungeon.hero.buff( PetBearMemory.class );
		if (mem == null || !mem.owned || mem.dead || mem.leftBehind) return;
		if (mem.lastFloorKey != floorKey()) return;
		if (hasLivingPet()) return;
		if (spawnRevived( mem )){
			GLog.w( Messages.get( PetBear.class, "restore" ) );
		}
	}

	/** 本次换层刻意不带跨层盟友（16~20层 branch 切换）时标记：宠物留在原层，避免保底还原误判为丢失。 */
	public static void noteLeftBehindOnTransition() {
		if (Dungeon.hero == null) return;
		PetBearMemory mem = Dungeon.hero.buff( PetBearMemory.class );
		if (mem != null && mem.owned) mem.leftBehind = true;
	}

	/** 在英雄相邻空格生成一只按记忆成长的宠物熊（满血）；当前层已有存活宠物熊则不重复生成。 */
	private static boolean spawnRevived( PetBearMemory mem ) {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetBear && ch.isAlive()) {
				return false;
			}
		}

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

		PetBear pet = new PetBear();
		pet.petLevel = mem.level;
		pet.petExp = mem.exp;
		pet.bonusAtk = mem.bonusAtk;
		pet.HT = BASE_HT + HT_PER_LEVEL * Math.max( 0, pet.petLevel - 1 );
		pet.HP = pet.HT;
		pet.pos = Random.element( spots );

		//乐观清除死亡标记：若放置瞬间致死，die() 会重新置回，据此判断是否真的复活成功
		mem.dead = false;

		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		if (mem.dead) {
			//放置瞬间即致死：保留死亡标记，下次换层再尝试
			return false;
		}
		//还原成功：登记拥有状态与本层在场记录（供本层巡检/后续进层保底继续兜底）
		mem.owned = true;
		mem.lastFloorKey = floorKey();
		return true;
	}

	//======================== 面板 / 存档 ========================

	/** 玩家完全可见其属性：等级 / 经验 / 血量 / 攻击 / 防御被动。 */
	@Override
	public String description() {
		return Messages.get( this, "desc",
				petLevel, HP, HT, bonusAtk, 2 + bonusAtk, 8 + bonusAtk,
				petExp, maxExp(), 4 + petLevel, 10 + petLevel, 2 + petLevel / 2, 5 + petLevel / 2 );
	}

	private static final String PET_LEVEL   = "petbear_level";
	private static final String PET_EXP     = "petbear_exp";
	private static final String BONUS_ATK   = "petbear_bonus_atk";
	private static final String IDLE_HEAL   = "petbear_idle_heal";
	private static final String COMBAT_TURN = "petbear_combat_turn";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PET_LEVEL, petLevel );
		bundle.put( PET_EXP, petExp );
		bundle.put( BONUS_ATK, bonusAtk );
		bundle.put( IDLE_HEAL, idleHealTurns );
		bundle.put( COMBAT_TURN, combatTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		petLevel   = bundle.contains( PET_LEVEL ) ? bundle.getInt( PET_LEVEL ) : 1;
		petExp     = bundle.contains( PET_EXP ) ? bundle.getInt( PET_EXP ) : 0;
		bonusAtk   = bundle.contains( BONUS_ATK ) ? bundle.getInt( BONUS_ATK ) : 0;
		idleHealTurns = bundle.contains( IDLE_HEAL ) ? bundle.getInt( IDLE_HEAL ) : 0;
		combatTurns   = bundle.contains( COMBAT_TURN ) ? bundle.getInt( COMBAT_TURN ) : 0;
	}
}
/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 特异强化石·世界生成：
 * 整局唯一，纯净/混沌二选一，必定出现在前 16 层的随机 1 层（排除 BOSS 层 5/10/15）随机位置。
 * 层号与版本在最早的一层生成时决定并持久化（Dungeon.stoneFloor / stonePure / stonePlaced），
 * 防止读档重掷；落地类型（30% 地面 / 70% 附着怪物）在该层生成时才决定。
 *
 * 注意：本类在 Level.create() 阶段被调用，此时 Dungeon.level 尚未赋值、GameScene 尚未创建，
 * 因此只能使用 level.drop(...)（不可用 Dungeon.level.drop(...).sprite.drop(...)，否则 NPE）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class SpecialStoneSpawner {

	private SpecialStoneSpawner(){
		//工具类：禁止实例化
	}

	/** 出现层号上限（前 16 层），BOSS 层（5 的倍数）不参与 */
	public static final int MAX_FLOOR = 16;

	/**
	 * 在 Level.create() 末尾（createItems() 之前）调用。
	 * 负责：①首次决定层号与版本并持久化；②到达目标层时放置（30% 地面 / 70% 附着怪物）。
	 */
	public static void onLevelCreated( Level level ){
		if (level == null || Dungeon.branch != 0 || Dungeon.depth <= 0){
			return;
		}
		//宝可梦模式：不生成强化石与混沌强化石（2026-11-10）
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			return;
		}
		//地牢之弈：棋盘上不生成特异强化石（2026-10-29）。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active){
			return;
		}

		ensureDecided();

		if (Dungeon.bossLevel()){
			return;
		}
		if (Dungeon.stoneFloor < 0 || Dungeon.stonePlaced || Dungeon.depth != Dungeon.stoneFloor){
			return;
		}

		Dungeon.stonePlaced = true;

		//30% 地面掉落 / 70% 附着随机非 BOSS 怪物（无可用怪物时退化为地面掉落）
		//观察者防守：本模式一律地面掉落，不附着怪物 —— 携带强化石的怪不获得强化。
		//理由：AI 英雄打不打哪只怪不是玩家能控制的，「这层最硬的那只身上带着石」会让
		//整层强度变得不可预期；直接掉地上，玩家自己决定什么时候去捡。
		//前 2 层（1~2 层）：同样一律地面掉落，不出现携带强化石的单位（玩家设定 2026-10-13）。
		Mob target = (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active || Dungeon.depth <= 2)
				? null
				: (Random.Float() < 0.30f ? null : pickMob( level ));
		if (target != null){
			StoneEmpoweredBuff.empower( target, Dungeon.stonePure );
		} else {
			dropOnGround( level );
		}
	}

	/** 决定"是否出现 + 哪一版 + 哪一层"：仅一次，随后由存档持久化（旧档在本层补决定） */
	private static void ensureDecided(){
		if (Dungeon.stoneFloor != 0){
			return;
		}

		//候选层：当前层 ~ 16 层，排除 BOSS 层（5/10/15）
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int f = Math.max( 1, Dungeon.depth ); f <= MAX_FLOOR; f++){
			if (f % 5 != 0){
				candidates.add( f );
			}
		}

		if (candidates.isEmpty()){
			//已过 16 层（旧档补决定）：本局不再出现
			Dungeon.stoneFloor = -1;
			return;
		}

		Dungeon.stoneFloor = candidates.get( Random.Int( candidates.size() ) );
		Dungeon.stonePure = Random.Int( 2 ) == 0;
	}

	/** 随机挑选一只可被强化的怪物（敌方阵营、非宝箱怪、非纯障碍物/固定结构） */
	private static Mob pickMob( Level level ){
		ArrayList<Mob> pool = new ArrayList<>();
		for (Mob m : level.mobs){
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (m instanceof Mimic) continue;
			//不可移动的纯障碍物/固定结构：如事件房挡门的"肌肉监狱守卫"（EventMuscleGuard，
			//虽为敌方阵营，但不参与正常战斗、无掉落、伤害免疫），不作为强化石附着目标。
			//强化石只应附着真正的敌人。
			if (Char.hasProp( m, Char.Property.IMMOVABLE )) continue;
			pool.add( m );
		}
		if (pool.isEmpty()){
			return null;
		}
		return pool.get( Random.Int( pool.size() ) );
	}

	/** 在随机空地生成地面掉落（create 阶段：不带 sprite.drop） */
	private static void dropOnGround( Level level ){
		for (int i = 0; i < 200; i++){
			int cell = Random.Int( level.length() );
			if (level.map[cell] != Terrain.EMPTY) continue;
			if (!level.passable[cell] || level.avoid[cell]) continue;
			if (level.heaps.get( cell ) != null) continue;
			if (Actor.findChar( cell ) != null) continue;

			Item stone = Dungeon.stonePure ? new SpecialStone() : new ChaosSpecialStone();
			level.drop( stone, cell );
			return;
		}
	}
}
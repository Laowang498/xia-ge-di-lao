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
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.List;

/**
 * 变怪物挑战——选择池与候选抽取（CONSENSUS D1/D2/D6 + Q7）。
 *
 * 初始选择：初始池固定 3 只，不管有没有击杀过都出现（D6）。
 * 节点选择（8/15/30）：
 *   低级池(8级)/中级池(15级)：2026-10-21 用户拍板——取消灵魂门槛与击杀筛选，
 *     从该池全部可选怪物中随机抽 ≤3（成就形态仍需解锁、雪原限定形态仅雪原局）。
 *   高级池(30级)：保持原规则——本局已夺 ≥2 个高阶灵魂才弹，候选为本局已击杀的高阶怪物。
 *   高阶灵魂不足时保留机会，夺魂或进层时补检。雪原局有大脚怪候选时豁免门槛。
 */
public class MobFormPool {

	private MobFormPool(){}

	/** 节点等级 → 池（8=低级 / 15=中级 / 30=高阶；其他=null）。 */
	public static MobKind.Pool poolForNode( int lvl ){
		switch (lvl){
			case 8:		return MobKind.Pool.LOW;
			case 15:	return MobKind.Pool.MID;
			case 30:	return MobKind.Pool.HIGH;
			default:	return null;
		}
	}

	/** 本局是否为雪原主题（局级种子判定，与当前楼层无关；异常/未就绪按"非雪原"兜底）。 */
	private static boolean snowfield(){
		try {
			return Dungeon.snowfieldSewers();
		} catch (Throwable e){
			return false;
		}
	}

	/** 本局是否具有死亡洞窟地图（2026-12-01 蕴魔机器人进池门槛；异常/未就绪按"无"兜底）。 */
	private static boolean deathCaveRun(){
		try {
			return Dungeon.deathCaveThisRun;
		} catch (Throwable e){
			return false;
		}
	}

	/** 初始池刷出「小能量史莱姆」的概率（2026-10-30 用户拍板·B 方案；仅成就「怪物潜能」解锁后生效）。 */
	public static final float INITIAL_ENERGY_SLIME_CHANCE = 0.25f;

	/**
	 * 初始选择候选（2026-10-18 用户拍板）：
	 *  非雪原局：初始池固定 3 只（老鼠/下水道巨蛇/老鼠守卫），**顺序不变、不随机**；
	 *  雪原局：初始池 5 只（原 3 只 ＋ 雪原哥布林·木棒/长矛）**随机抽 3**。
	 * 2026-10-30 用户拍板（B 方案）：解锁成就「怪物潜能」后，上述 3 只里有
	 * {@link #INITIAL_ENERGY_SLIME_CHANCE} 的概率被「小能量史莱姆」替换掉随机一槽
	 * （未触发时完全保持原行为，未解锁时永不出现；雪原局同样适用）。
	 */
	public static List<MobKind> initialCandidates(){
		List<MobKind> base = new ArrayList<>();
		List<MobKind> snow = new ArrayList<>();
		for (MobKind k : MobKind.ofPool( MobKind.Pool.INITIAL )){
			if (k.snowOnly){
				snow.add( k );
			} else {
				base.add( k );
			}
		}
		if (!snowfield()){
			return maybeSlimeInInitial( base );	//非雪原局：原样返回（不 shuffle、顺序不变）
		}
		List<MobKind> pool = new ArrayList<>( base );
		pool.addAll( snow );
		Random.shuffle( pool );
		return maybeSlimeInInitial( new ArrayList<>( pool.subList( 0, Math.min( 3, pool.size() ) ) ) );
	}

	/**
	 * 初始候选的「小能量史莱姆」替换（2026-10-30 玩家口径 B 方案）。
	 *  1. 前提：成就「怪物潜能」已解锁（跨局 MetaProgress）；未解锁直接原样返回；
	 *  2. 掷 {@link #INITIAL_ENERGY_SLIME_CHANCE}，未命中直接原样返回；
	 *  3. 命中则把 3 只候选里**随机一槽**替换为小能量史莱姆，槽位数仍为 3（其余两只位置不变）。
	 * 返回新表，不修改传入表（调用方可能持有固定池常量）。
	 */
	private static List<MobKind> maybeSlimeInInitial( List<MobKind> initial ){
		if (initial == null || initial.isEmpty()){
			return initial;
		}
		MobKind slime = MobKind.SMALL_ENERGY_SLIME;
		//防御性：万一池规则以后把它也放进 INITIAL，就不再重复替换
		if (initial.contains( slime )){
			return initial;
		}
		if (!isUnlockAchieved( MobKind.Unlock.MONSTER_POTENTIAL )){
			return initial;
		}
		if (Random.Float() >= INITIAL_ENERGY_SLIME_CHANCE){
			return initial;
		}
		List<MobKind> out = new ArrayList<>( initial );
		out.set( Random.Int( out.size() ), slime );
		return out;
	}

	/**
	 * 节点候选：
	 *  - 低级池(8级)/中级池(15级)：从该池全部可选怪物中随机抽 ≤3，不再要求先击败/夺魂；
	 *    成就解锁形态仍需对应成就，雪原限定形态仅在雪原局进池。
	 *  - 高级池(30级)：保持原规则——需本局已夺 ≥2 个高阶灵魂才弹，候选为本局已击杀的高阶怪物；
	 *    雪原局的大脚怪（snowOnly）不参与夺魂，故无视灵魂门槛直接进候选。
	 */
	public static List<MobKind> nodeCandidates( MobFormState s, int lvl ){
		List<MobKind> result = new ArrayList<>();
		MobKind.Pool p = poolForNode( lvl );
		if (s == null || p == null){
			return result;
		}
		if (p != MobKind.Pool.HIGH){
			//低级/中级池（2026-10-21 新设定）：全池随机抽取，不看本局击杀与灵魂
			for (MobKind k : MobKind.ofPool( p )){
				if (k.snowOnly && !snowfield()){
					continue;
				}
				//死亡洞窟局限定形态（2026-12-01 蕴魔机器人）：本局无死亡洞窟地图则不进池
				if (k.deathCaveOnly && !deathCaveRun()){
					continue;
				}
				//成就解锁形态仍需成就达成后才进池
				if (k.unlock != MobKind.Unlock.NONE && !isUnlockAchieved( k.unlock )){
					continue;
				}
				//击杀门槛（2026-10-26 巨钳螃蟹）：本局必须先夺魂一次才进候选
				if (k.requiresKill && !s.souls.contains( k.mobClass.getSimpleName() )){
					continue;
				}
				result.add( k );
			}
			Random.shuffle( result );
			if (result.size() > 3){
				return new ArrayList<>( result.subList( 0, 3 ) );
			}
			return result;
		}

		// —— 高级池：以下为原逻辑（灵魂门槛 + 已击杀筛选） ——
		//雪原局限定形态（雪山大脚怪）——不参与夺魂，故不受"≥2 灵魂"门槛约束
		List<MobKind> snowExtra = new ArrayList<>();
		if (snowfield()){
			for (MobKind k : MobKind.ofPool( p )){
				if (k.snowOnly){
					snowExtra.add( k );
				}
			}
		}
		//2026-10-15 新机制：必须已吸取该池至少 2 个灵魂才会弹出选择界面
		//（用户裁定由原 3 个下调为**严格 2 个**）；有雪原限定或成就解锁候选时不适用该门槛。
		boolean hasUnlockedHigh = false;
		for (MobKind k : MobKind.ofPool( p )){
			if (k.unlock != MobKind.Unlock.NONE && isUnlockAchieved( k.unlock )){
				hasUnlockedHigh = true;
				break;
			}
		}
		if (soulCount( s, p ) < 2 && snowExtra.isEmpty() && !hasUnlockedHigh){
			return result;
		}
		for (MobKind k : MobKind.ofPool( p )){
			//灵魂按类简名记录（混沌地牢换怪不影响判定）；snowOnly 形态不参与灵魂匹配
			if (k.soulDriven() && s.souls.contains( k.mobClass.getSimpleName() )){
				result.add( k );
			}
		}
		//成就解锁形态（D6-A）：解锁后作为额外候选加入对应池，无需本局击杀
		for (MobKind k : MobKind.ofPool( p )){
			if (k.unlock != MobKind.Unlock.NONE && isUnlockAchieved( k.unlock ) && !result.contains( k )){
				result.add( k );
			}
		}
		//雪原局限定形态追加（去重）
		for (MobKind k : snowExtra){
			if (!result.contains( k )){
				result.add( k );
			}
		}
		//同池无重复怪 → 天然去重；多者随机抽 3
		Random.shuffle( result );
		if (result.size() > 3){
			return new ArrayList<>( result.subList( 0, 3 ) );
		}
		return result;
	}

	/** 本局已夺取的该池灵魂数量（按被击杀怪物的类简名计；成就解锁/snowOnly 形态不参与计数）。 */
	public static int soulCount( MobFormState s, MobKind.Pool p ){
		if (s == null || p == null){
			return 0;
		}
		int n = 0;
		for (MobKind k : MobKind.ofPool( p )){
			if (k.soulDriven() && s.souls.contains( k.mobClass.getSimpleName() )){
				n++;
			}
		}
		return n;
	}

	/** 池内「可被击杀夺取灵魂」的怪物数（排除成就解锁形态与雪原限定形态）。 */
	private static int killableCount( MobKind.Pool p ){
		int n = 0;
		for (MobKind k : MobKind.ofPool( p )){
			if (k.soulDriven()){
				n++;
			}
		}
		return n;
	}

	/** 解锁来源是否已达成（读跨局 MetaProgress）。 */
	private static boolean isUnlockAchieved( MobKind.Unlock u ){
		switch (u){
			case MONSTER_KING:		return MetaProgress.isMonsterKingUnlocked();
			case MONSTER_POTENTIAL:	return MetaProgress.isMonsterPotentialUnlocked();
			case BEYOND_HEAVEN:		return MetaProgress.isBeyondHeavenUnlocked();
			default:				return false;
		}
	}
}

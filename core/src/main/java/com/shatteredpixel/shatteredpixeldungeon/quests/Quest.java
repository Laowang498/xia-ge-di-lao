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

package com.shatteredpixel.shatteredpixeldungeon.quests;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;

/**
 * 弓箭手任务：模板定义与任务池。
 * <p>
 * 玩家在营地与弓箭手对话接取任务，完成后回营地提交领取局外金币奖励。
 * 每天展示 {@link #DAILY_COUNT} 个任务（从 {@link #POOL} 中按日期种子确定性抽取）。
 */
public class Quest {

	/** 任务类别 */
	public enum Category {
		KILL,        // 击杀任务
		FETCH,       // 拾取/上交任务
		ESCORT,      // 护送任务
		INVESTIGATE, // 调查任务
		RESCUE       // 救援任务（2026-11-18 机器人拯救者：拯救咕璐璐）
	}

	/** 任务模板定义 */
	public static class Def {

		public final int id;
		public final Category category;
		public final int reward;
		public final int stars;

		/** KILL: 目标怪物类数组；其余类别为 null */
		public final Class<?>[] targets;

		/**
		 * 需求参数，按类别解释：
		 * KILL        —— 各目标所需击杀数量（与 targets 一一对应）
		 * FETCH       —— {取物楼层, 交付楼层}
		 * ESCORT      —— {需要完成的护送次数}
		 * INVESTIGATE —— {目标楼层}
		 * RESCUE      —— {需要完成的救援次数}
		 */
		public final int[] counts;

		/** 领取时随机解锁的未解锁装备数量（2026-11-18 弓箭手任务）。 */
		public final int unlockCount;

		/** 领取时是否发放 1 个营地花园宝箱（10 露水 + 3 随机种子）。 */
		public final boolean campChest;

		/** 无可解锁装备时的兜底营地金币。 */
		public final int fallbackGold;

		Def( int id, Category category, int reward, int stars, Class<?>[] targets, int[] counts ){
			this( id, category, reward, stars, targets, counts, 0, false, 0 );
		}

		Def( int id, Category category, int reward, int stars, Class<?>[] targets, int[] counts,
				int unlockCount, boolean campChest, int fallbackGold ){
			this.id = id;
			this.category = category;
			this.reward = reward;
			this.stars = stars;
			this.targets = targets;
			this.counts = counts;
			this.unlockCount = unlockCount;
			this.campChest = campChest;
			this.fallbackGold = fallbackGold;
		}

		/** 需求项数量：KILL 可有多项，其余为 1 项 */
		public int requirementCount(){
			return counts.length;
		}
	}

	/** 每天展示的任务数量（面板固定显示数量，不可翻页） */
	public static final int DAILY_COUNT = 6;

	/** 同时可接受的任务上限 */
	public static final int MAX_ACCEPTED = 3;

	/** 任务池：12 个模板 */
	public static final Def[] POOL = new Def[]{
			new Def(0,  Category.KILL, 100, 1, new Class<?>[]{Zombie.class, ZombieDog.class}, new int[]{10, 5}),
			new Def(1,  Category.KILL, 100, 1, new Class<?>[]{Snake.class},                 new int[]{20}),
			new Def(2,  Category.KILL, 80,  1, new Class<?>[]{Rat.class},                   new int[]{15}),
			new Def(3,  Category.KILL, 150, 2, new Class<?>[]{Skeleton.class},              new int[]{12}),
			new Def(4,  Category.KILL, 120, 1, new Class<?>[]{Slime.class},                 new int[]{15}),
			new Def(5,  Category.KILL, 120, 1, new Class<?>[]{Gnoll.class},                 new int[]{12}),
			new Def(6,  Category.KILL, 180, 2, new Class<?>[]{Guard.class},                 new int[]{10}),
			//取回弓：先在第16层取到弓，再到第17层交付（counts 为两项需求各需 1 次；实际楼层见 QuestManager.BOW_FLOOR / DELIVERY_FLOOR）
			new Def(7,  Category.FETCH,       200, 2, null, new int[]{1, 1}),
			//护送村民：完成 1 次护送（金币奖励 450，用户设定 2026-10-15）
			new Def(8,  Category.ESCORT,      450, 2, null, new int[]{1}),
			//调查任务：到达指定楼层
			new Def(9,  Category.INVESTIGATE, 150, 2, null, new int[]{10}),
			new Def(10, Category.INVESTIGATE, 300, 3, null, new int[]{15}),
			new Def(11, Category.INVESTIGATE, 500, 3, null, new int[]{20}),
			//机器人拯救者（2026-11-18）：拯救咕璐璐 1 次；随机解锁 1 件装备，无目标时 300 金币 + 1 个花园宝箱
			new Def(12, Category.RESCUE,        0, 3, null, new int[]{1}, 1, true, 300),
			//最终之地调查（2026-11-18）：击杀黑暗法师 3 次；400 金币 + 解锁 2 件装备 + 1 个花园宝箱
			new Def(13, Category.KILL,        400, 5, new Class<?>[]{DarkMage.class}, new int[]{3}, 2, true, 0),
	};

	/** 按 id 查找模板；不存在返回 null */
	public static Def def( int id ){
		for (Def d : POOL){
			if (d.id == id){
				return d;
			}
		}
		return null;
	}
}
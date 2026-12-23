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

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.HashSet;

@SuppressWarnings({"unchecked"})
/**
 * 陷阱饰品（TrapConjurer）：
 * 每经过 {@link #triggerInterval(int)} 回合（基础 300，饰品每级 -40），下一个进入英雄视野的敌人脚下会凭空出现一个随机陷阱并立即触发。
 * <p>
 * - 挂在英雄身上的 {@link TrapConjurerTracker} 负责计数与"新发现敌人"判定（每回合 +1，换层清空已发现集合；
 *   饰品移出背包时自动卸载、效果立即终止）；
 * - 计数满且发现新敌人时，从陷阱池（全部陷阱类，排除即死/解离/掉坑三类）随机取一个放置在敌人脚下；
 * - 放置后立即 {@code trigger()}，因此对 BOSS 也生效（仅取 ENEMY 阵营）。
 */
public class TrapConjurer extends Trinket {

	{
		image = ItemSpriteSheet.TRAP_CONJURER;
	}

	/** 触发间隔基础值：+0 级时每 300 回合，下个发现的敌人触发一次 */
	public static final int TRIGGER_INTERVAL = 300;

	/** 每级减少的触发间隔回合数（+1=260 / +2=220 / +3=180） */
	public static final int INTERVAL_REDUCTION_PER_LEVEL = 40;

	/** 触发间隔（回合）：基础 300，饰品每级 -40（负等级按 0 处理，即基础值）。 */
	public static int triggerInterval( int trinketLevel ){
		return TRIGGER_INTERVAL - INTERVAL_REDUCTION_PER_LEVEL * Math.max( 0, trinketLevel );
	}

	/** 当前携带的陷阱饰品的触发间隔（未携带时返回基础值，供计数 Buff 调用）。 */
	public static int currentTriggerInterval(){
		return triggerInterval( trinketLevel( TrapConjurer.class ) );
	}

	@Override
	protected int upgradeEnergyCost() {
		//6 -> 6(12) -> 8(20) -> 10(30)
		return 6+2*level();
	}

	@Override
	public String statsDesc() {
		if (isIdentified()){
			//当前等级下的实际触发间隔（随等级减少，描述数值同步）
			return Messages.get(this, "stats_desc", triggerInterval( buffedLvl() ));
		} else {
			return Messages.get(this, "typical_stats_desc", TRIGGER_INTERVAL);
		}
	}

	/** 英雄是否随身携带了该饰品（用于挂载计数 Buff） */
	public static boolean installed(){
		return trinketLevel( TrapConjurer.class ) != -1;
	}

	/**
	 * 陷阱池：全部可自持触发的陷阱类，排除三类特殊陷阱——
	 * GrimTrap（即死）、DisintegrationTrap（解离）、PitfallTrap（掉坑）。
	 */
	private static final Class<? extends Trap>[] TRAP_POOL = new Class[]{
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap.class,
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap.class
	};

	/**
	 * 在指定格子凭空生成一个随机陷阱并立即触发。
	 * 池为空或实例化失败时返回 false（调用方不重置计数，下回合重试）。
	 */
	private static boolean conjureAt( int pos ){

		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()){
			return false;
		}

		//修复：楼梯/出入口格上不得凭空生成陷阱 —— 落在楼梯上会把楼梯覆盖，破坏楼层通行。
		if (!canConjureOn( pos )){
			return false;
		}

		Class<? extends Trap> cls = TRAP_POOL[ Random.Int( TRAP_POOL.length ) ];
		Trap trap = Reflection.newInstance( cls );
		if (trap == null){
			GLog.w( Messages.get( TrapConjurer.class, "trap_fail" ) );
			return false;
		}

		Dungeon.level.setTrap( trap, pos );
		trap.reveal();
		trap.trigger();

		GLog.i( Messages.get( TrapConjurer.class, "trap_spawn",
				Messages.titleCase( trap.name() ) ) );
		return true;
	}

	/**
	 * 该格是否允许凭空生成陷阱：楼梯/出入口（含常规层与分支层的 entrance / exit / 地表）一律排除。
	 * 这些格一旦被陷阱覆盖，玩家就找不到/点不到上下楼，属严重破坏。
	 */
	private static boolean canConjureOn( int pos ){
		Level level = Dungeon.level;
		//楼梯/出入口都登记为 transition（含分支口与地表），这是最稳妥的判据
		if (level.getTransition( pos ) != null){
			return false;
		}
		//兜底：即便该格没登记 transition，楼梯地形本身也不允许生成
		switch (level.map[pos]){
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
			case Terrain.EXIT:
			case Terrain.LOCKED_EXIT:
			case Terrain.UNLOCKED_EXIT:
				return false;
		}
		return true;
	}

	/**
	 * 计数 Buff：挂在英雄身上，每回合 +1；累积到当前触发间隔（基础 300，随饰品等级 -40/级）后，
	 * 一旦发现新进入视野的敌人，即在该敌人脚下生成随机陷阱并触发，随后计数归零。
	 * 饰品不在背包时（被丢弃/投出/移出）立即自卸载——效果随饰品存在而存在。
	 */
	public static class TrapConjurerTracker extends Buff {

		{
			//复活/宝库往返时保留计数与已发现集合，避免刷新计数白嫖
			revivePersists = true;
		}

		/** 已累积回合数 */
		private int turns = 0;

		/** 本层已"发现"过的敌人 id（换层清空，避免 id 复用误判） */
		private final HashSet<Integer> discovered = new HashSet<>();

		/** 上一回合所在层，用于识别换层 */
		private int lastDepth = -1;
		private int lastBranch = -1;

		@Override
		public boolean act() {

			if (target == null || !target.isAlive()){
				detach();
				return true;
			}

			//饰品已被丢弃/移出背包 → 立即卸载计数 Buff，效果终止
			//（修复：扔掉饰品后仍每 300 回合继续凭空生成陷阱；重新携带时由 Regeneration 重新挂载，计数从头累积）
			if (!TrapConjurer.installed()){
				detach();
				return true;
			}

			Level level = Dungeon.level;
			if (level == null){
				spend( 1f );
				return true;
			}

			//换层：清空已发现集合（新一层的敌人重新计为"未发现"）
			if (lastDepth != Dungeon.depth || lastBranch != Dungeon.branch){
				lastDepth = Dungeon.depth;
				lastBranch = Dungeon.branch;
				discovered.clear();
			}

			turns++;

			//扫描当前视野内的 ENEMY 单位，找出本回合新发现的敌人
			Char newlyFound = null;
			for (Char ch : Actor.chars()){
				if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
					continue;
				}
				int p = ch.pos;
				if (p < 0 || p >= level.length() || !level.heroFOV[p]){
					continue;
				}
				if (discovered.add( ch.id() )){
					//首个新发现的敌人即为目标
					if (newlyFound == null){
						newlyFound = ch;
					}
				}
			}

			//计数未满：只累积，不放置（阈值随饰品等级减少：300/260/220/180）
			if (turns < currentTriggerInterval()){
				spend( 1f );
				return true;
			}

			//计数已满：等待下一个新发现的敌人
			if (newlyFound != null && newlyFound.isAlive()
					&& newlyFound.pos >= 0 && newlyFound.pos < level.length()
					&& level.heroFOV[newlyFound.pos]){
				if (conjureAt( newlyFound.pos )){
					turns = 0;
				}
			}

			spend( 1f );
			return true;
		}

		private static final String TURNS = "turns";
		private static final String DISCOVERED = "discovered";
		private static final String LAST_DEPTH = "last_depth";
		private static final String LAST_BRANCH = "last_branch";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
			int[] ids = new int[discovered.size()];
			int i = 0;
			for (int id : discovered){
				ids[i++] = id;
			}
			bundle.put( DISCOVERED, ids );
			bundle.put( LAST_DEPTH, lastDepth );
			bundle.put( LAST_BRANCH, lastBranch );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turns = bundle.getInt( TURNS );
			discovered.clear();
			if (bundle.contains( DISCOVERED )){
				for (int id : bundle.getIntArray( DISCOVERED )){
					discovered.add( id );
				}
			}
			lastDepth = bundle.getInt( LAST_DEPTH );
			lastBranch = bundle.getInt( LAST_BRANCH );
		}
	}
}
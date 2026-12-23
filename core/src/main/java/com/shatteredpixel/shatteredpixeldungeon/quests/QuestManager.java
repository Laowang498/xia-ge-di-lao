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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.BowDeliveryArcher;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.QuestBow;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * 弓箭手任务：状态管理与进度追踪。
 * <p>
 * 所有状态持久化在 {@link MetaProgress#questData()} 的 Bundle 中（随 meta.dat 跨局永久保存），
 * 结构：day（当日日期）、daily（当日 9 个任务 id）、accepted（已接任务 id）、
 * progress（已接任务的进度平铺数组，每任务占 {@link #STRIDE} 个槽位）。
 * <p>
 * 进度跨局累计：玩家死亡不清零。
 */
public class QuestManager {

	private static final String DAY          = "day";
	private static final String DAILY        = "daily";
	private static final String ACCEPTED     = "accepted";
	private static final String PROGRESS     = "progress";
	/**
	 * 当日「已领取奖励」的任务 id。
	 * <p>
	 * 任务有两态之外必须多这一态：只靠 ACCEPTED 的话，提交会把任务从"已接取"移除、
	 * 但它仍在 DAILY 列表里 ⇒ 立刻又变回"可接取"。调查类（抵达第 10/15/20 层）在更深楼层
	 * 接取即立即达标，于是「接取→提交→再接取」可以无限领金币（从根源修的正是这条链路）。
	 * 跨天后清空（每天的任务可重新完成并领取）。
	 */
	private static final String CLAIMED      = "claimed";
	/** 上次手动刷新的真实时间（毫秒）；用于刷新冷却，跨重启保留 */
	private static final String LAST_REFRESH = "lastRefresh";

	/** 每个任务在进度数组中占用的槽位数（支持最多 4 项需求） */
	private static final int STRIDE = 4;

	/** 手动刷新冷却：1 小时 */
	public static final long REFRESH_COOLDOWN_MS = 60L * 60L * 1000L;

	/** 「取回弓」任务：任务弓所在楼层 */
	public static final int BOW_FLOOR = 16;

	/** 「取回弓」任务：交付 NPC 所在楼层 */
	public static final int DELIVERY_FLOOR = 17;

	// ==================== 完成流程出口（正常游戏走默认实现；无头自测可替换） ====================

	/**
	 * 落盘出口：默认强制写 meta.dat（与调用方同线程、同步落盘：任务状态是不可逆的跨局数据，
	 * 接取/达成/提交都必须立刻写盘；同线程也避免与进度写入并发导致的 Bundle 并发修改）
	 */
	static Runnable persistAction = () -> MetaProgress.saveGlobal( true );

	/** 达成提示出口：默认在局内打一条日志；营地/标题等场景静默，由任务面板展示状态 */
	static Consumer<Quest.Def> readyNoticeAction = QuestManager::defaultReadyNotice;

	/** 当前可续局的最深楼层：无进行中的局（未开局/已结算/角色死亡）返回 0 */
	static IntSupplier runDepthProvider = () -> (Dungeon.hero != null && Dungeon.hero.isAlive())
			? Math.max( Dungeon.depth, Dungeon.deepestFloorReached ) : 0;

	// ==================== 每日任务 ====================

	/** 当日日期（YYYYMMDD） */
	public static int today(){
		Calendar cal = GregorianCalendar.getInstance();
		return cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH);
	}

	/**
	 * 当日展示的 {@link Quest#DAILY_COUNT} 个任务 id。
	 * 以"当日日期"作为随机种子确定性抽取：同一天内多次进入营地结果一致，跨天自动刷新。
	 * 手动刷新会把重随结果直接写入 DAILY 并把 DAY 置为今日，因此当日不再被覆盖。
	 */
	public static int[] dailyIds(){
		Bundle data = MetaProgress.questData();
		int day = today();

		if (!data.contains(DAY) || data.getInt(DAY) != day || !data.contains(DAILY)){
			//跨天：清空"当日已领取"标记 —— 新的一天任务重新可完成、可领取
			//（仅在 DAY 已存在且不等于今日时才算跨天；DAY 缺失只是"当日列表还没生成过"，不清标记）
			if (data.contains(DAY) && data.getInt(DAY) != day){
				data.remove(CLAIMED);
			}
			Random.pushGenerator(day);
			ArrayList<Integer> pool = new ArrayList<>();
			for (Quest.Def d : Quest.POOL){
				pool.add(d.id);
			}
			int count = Math.min(Quest.DAILY_COUNT, pool.size());
			int[] ids = new int[count];
			for (int i = 0; i < count; i++){
				ids[i] = pool.remove(Random.Int(pool.size()));
			}
			//每日保底（2026-11-18）：6 个任务中至少出现 12（机器人拯救者）/13（最终之地调查）之一
			if (!containsGuaranteedQuest( ids ) && ids.length > 0){
				ids[ids.length - 1] = Random.Int( 2 ) == 0 ? 12 : 13;
			}
			Random.popGenerator();

			data.put(DAY, day);
			data.put(DAILY, ids);
			MetaProgress.markQuestDataDirty();
		}

		return data.getIntArray(DAILY);
	}

	/** 当日任务是否已被接取过 */
	public static boolean isDailyAccepted( int id ){
		return isAccepted(id);
	}

	/**
	 * 面板可见任务列表：已接取任务按接取顺序置顶，其余空位由当日未接取任务填充，
	 * 总数固定为 {@link Quest#DAILY_COUNT}（已接取必定显示）。
	 */
	public static int[] visibleIds(){
		int[] accepted = acceptedIds();
		ArrayList<Integer> list = new ArrayList<>();
		for (int id : accepted){
			list.add(id);
		}
		for (int id : dailyIds()){
			if (list.size() >= Quest.DAILY_COUNT){
				break;
			}
			if (!list.contains(id)){
				list.add(id);
			}
		}
		//兜底：极端情况下（当日任务与已接取高度重叠）用任务池补足，避免面板出现空缺
		for (Quest.Def d : Quest.POOL){
			if (list.size() >= Quest.DAILY_COUNT){
				break;
			}
			if (!list.contains(d.id)){
				list.add(d.id);
			}
		}

		int[] result = new int[list.size()];
		for (int i = 0; i < result.length; i++){
			result[i] = list.get(i);
		}
		return result;
	}

	// ==================== 手动刷新 ====================

	/** 刷新冷却剩余毫秒；0 表示可刷新 */
	public static long refreshCooldownRemainMs(){
		Bundle data = MetaProgress.questData();
		if (!data.contains(LAST_REFRESH)){
			return 0;
		}
		long last = data.getLong(LAST_REFRESH);
		long remain = REFRESH_COOLDOWN_MS - (System.currentTimeMillis() - last);
		return remain > 0 ? remain : 0;
	}

	/** 当前是否可刷新（冷却已结束） */
	public static boolean canRefresh(){
		return refreshCooldownRemainMs() <= 0;
	}

	/**
	 * 手动刷新：仅重随"未接取"任务，已接取任务保留且进度不变。
	 * 重随结果直接写入 DAILY（并把 DAY 置为今日，避免被当日确定性抽取覆盖），
	 * 同时记录冷却时间并立即落盘 —— 防止杀进程回档刷任务/刷冷却。
	 * 冷却中返回 false 且不改动任何状态。
	 */
	public static boolean refreshUnaccepted(){
		if (!canRefresh()){
			return false;
		}

		Bundle data = MetaProgress.questData();
		int[] accepted = acceptedIds();
		int[] claimed = claimedIds();

		//跨天（DAY 已存在且尚未置为今日）：先清空"当日已领取"标记，与 dailyIds() 口径一致
		if (data.contains(DAY) && data.getInt(DAY) != today()){
			data.remove(CLAIMED);
			claimed = new int[0];
		}

		//候选池：排除已接取任务与当日已领取任务（已领取的不能再刷出来重新接取）
		ArrayList<Integer> pool = new ArrayList<>();
		for (Quest.Def d : Quest.POOL){
			boolean hold = false;
			for (int a : accepted){
				if (a == d.id){
					hold = true;
					break;
				}
			}
			for (int c : claimed){
				if (c == d.id){
					hold = true;
					break;
				}
			}
			if (!hold){
				pool.add(d.id);
			}
		}

		int need = Quest.DAILY_COUNT - accepted.length - claimed.length;
		if (need > pool.size()){
			need = pool.size();
		}
		if (need < 0){
			need = 0;
		}

		Random.pushGenerator(System.nanoTime());
		ArrayList<Integer> drawn = new ArrayList<>();
		for (int i = 0; i < need; i++){
			drawn.add(pool.remove(Random.Int(pool.size())));
		}
		Random.popGenerator();

		//手动刷新同样保持每日保底：已接取/已领取/重随结果中都没有 12/13 时补一个
		if (!containsGuaranteedQuest( accepted ) && !containsGuaranteedQuest( claimed )
				&& !containsGuaranteedQuest( toArray( drawn ) )){
			ArrayList<Integer> candidates = new ArrayList<>();
			if (!containsId( accepted, 12 ) && !containsId( claimed, 12 )) candidates.add( 12 );
			if (!containsId( accepted, 13 ) && !containsId( claimed, 13 )) candidates.add( 13 );
			if (!candidates.isEmpty()){
				int pick = candidates.get( Random.Int( candidates.size() ) );
				if (!drawn.isEmpty()){
					drawn.set( drawn.size() - 1, pick );
				} else {
					drawn.add( pick );
				}
			}
		}

		//已接取 + 当日已领取 + 重随结果：已领取项保留在 DAILY 里（面板仍以"已领取"灰显），
		//避免面板因缺项回退到任务池补足、从而多刷出可领取任务
		int[] newDaily = new int[accepted.length + claimed.length + drawn.size()];
		System.arraycopy(accepted, 0, newDaily, 0, accepted.length);
		System.arraycopy(claimed, 0, newDaily, accepted.length, claimed.length);
		for (int i = 0; i < drawn.size(); i++){
			newDaily[accepted.length + claimed.length + i] = drawn.get(i);
		}

		data.put(DAY, today());
		data.put(DAILY, newDaily);
		data.put(LAST_REFRESH, System.currentTimeMillis());
		MetaProgress.markQuestDataDirty();
		persistAction.run();
		return true;
	}

	// ==================== 已接任务 ====================

	public static int[] acceptedIds(){
		Bundle data = MetaProgress.questData();
		return data.contains(ACCEPTED) ? data.getIntArray(ACCEPTED) : new int[0];
	}

	public static boolean isAccepted( int id ){
		for (int i : acceptedIds()){
			if (i == id){
				return true;
			}
		}
		return false;
	}

	/** 当日已领取奖励的任务 id（提交成功即记录；跨天清空） */
	public static int[] claimedIds(){
		Bundle data = MetaProgress.questData();
		return data.contains(CLAIMED) ? data.getIntArray(CLAIMED) : new int[0];
	}

	/** 该任务当日是否已领取过奖励（已领取的任务不可再接取、不可再提交） */
	public static boolean isClaimed( int id ){
		for (int i : claimedIds()){
			if (i == id){
				return true;
			}
		}
		return false;
	}

	/** 记录任务已领取（只改内存并置脏；落盘由调用方统一执行） */
	private static void addClaimed( int id ){
		if (isClaimed(id)){
			return;
		}
		int[] old = claimedIds();
		int[] next = new int[old.length + 1];
		System.arraycopy(old, 0, next, 0, old.length);
		next[old.length] = id;
		MetaProgress.questData().put(CLAIMED, next);
		MetaProgress.markQuestDataDirty();
	}

	public static int acceptedCount(){
		return acceptedIds().length;
	}

	public static boolean canAccept(){
		return acceptedCount() < Quest.MAX_ACCEPTED;
	}

	/** 接受任务；已达上限、重复接受、当日已领取或模板不存在时返回 false */
	public static boolean accept( int id ){
		Quest.Def d = Quest.def(id);
		if (d == null || isAccepted(id) || isClaimed(id) || !canAccept()){
			return false;
		}

		Bundle data = MetaProgress.questData();

		int[] ids = acceptedIds();
		int[] newIds = new int[ids.length + 1];
		System.arraycopy(ids, 0, newIds, 0, ids.length);
		newIds[ids.length] = id;
		data.put(ACCEPTED, newIds);

		//追加该任务的进度槽位（全 0）
		int[] prog = progressArray();
		int[] newProg = new int[prog.length + STRIDE];
		System.arraycopy(prog, 0, newProg, 0, prog.length);
		data.put(PROGRESS, newProg);

		MetaProgress.markQuestDataDirty();

		//接取即判定：本局已经达标则立即完成（修复「完成任务后必须读档重进才刷新状态」）
		syncWithCurrentRun();

		//接取是不可逆的状态变更：立即落盘，避免杀进程丢失已接取
		persistAction.run();
		return true;
	}

	/** 放弃任务（进度一并丢弃）；立即落盘 */
	public static void abandon( int id ){
		removeAccepted( id );
		persistAction.run();
	}

	/** 移除已接任务与其进度槽位（只改内存并置脏；是否落盘由调用方决定） */
	private static void removeAccepted( int id ){
		int[] ids = acceptedIds();
		int index = acceptedIndex(id);
		if (index < 0){
			return;
		}

		Bundle data = MetaProgress.questData();
		int[] prog = progressArray();
		int[] newIds = new int[ids.length - 1];
		int[] newProg = new int[Math.max(0, prog.length - STRIDE)];

		int w = 0;
		for (int i = 0; i < ids.length; i++){
			if (i == index){
				continue;
			}
			newIds[w] = ids[i];
			System.arraycopy(prog, i * STRIDE, newProg, w * STRIDE, STRIDE);
			w++;
		}

		data.put(ACCEPTED, newIds);
		data.put(PROGRESS, newProg);
		MetaProgress.markQuestDataDirty();
	}

	/** 读取某项需求的进度 */
	public static int progress( int id, int requirement ){
		int index = acceptedIndex(id);
		if (index < 0 || requirement < 0 || requirement >= STRIDE){
			return 0;
		}
		int[] prog = progressArray();
		int idx = index * STRIDE + requirement;
		return idx < prog.length ? prog[idx] : 0;
	}

	/** 全部需求是否已达成（可提交） */
	public static boolean isReady( int id ){
		Quest.Def d = Quest.def(id);
		if (d == null || !isAccepted(id)){
			return false;
		}
		for (int i = 0; i < d.requirementCount(); i++){
			if (progress(id, i) < d.counts[i]){
				return false;
			}
		}
		return true;
	}

	/** 提交任务：发放局外金币奖励并移除该任务（当日每个任务至多领取一次） */
	public static boolean claim( int id ){
		if (!isReady(id)){
			return false;
		}
		Quest.Def d = Quest.def(id);
		if (d == null){
			return false;
		}
		//当日已领取过：直接拒绝（防止"提交→重新接取→再提交"无限刷金币）
		if (isClaimed(id)){
			return false;
		}

		MetaProgress.deposit(d.reward);
		grantQuestExtras(d);
		//先标记"已领取"并移除任务（置脏），再统一强落盘：保证"加金币""任务已领取"同时写入 meta.dat。
		//若顺序颠倒（先落盘再移除），领取后立刻退出时任务状态会丢失 → 重启后任务仍在 → 可重复领取同一奖励。
		addClaimed(id);
		removeAccepted(id);
		persistAction.run();
		return true;
	}

	/**
	 * 一键领取：领取所有"已接取且已完成"的任务奖励。
	 * 先汇总奖励、再统一移除任务，最后一次性强落盘 —— 避免逐个 saveGlobal 多次写盘，
	 * 也避免"先落盘后移除"导致的重复领取（同 claim 的顺序教训）。
	 * 返回每个已领取任务的奖励（按领取顺序），供调用方逐个播放金币飞入特效；
	 * 无可领取任务时返回长度为 0 的数组且不做任何改动。
	 */
	public static int[] claimAll(){
		int[] accepted = acceptedIds();
		ArrayList<Integer> readyIds = new ArrayList<>();
		ArrayList<Integer> rewards = new ArrayList<>();
		int total = 0;

		for (int id : accepted){
			//当日已领取过的不再计入（与 claim() 同口径，防止重复领奖）
			if (!isReady(id) || isClaimed(id)){
				continue;
			}
			Quest.Def d = Quest.def(id);
			if (d == null){
				continue;
			}
			readyIds.add(id);
			rewards.add(d.reward);
			total += d.reward;
		}

		if (readyIds.isEmpty()){
			return new int[0];
		}

		MetaProgress.deposit(total);
		for (int id : readyIds){
			Quest.Def d = Quest.def(id);
			if (d != null) grantQuestExtras(d);
			addClaimed(id);
			removeAccepted(id);
		}
		persistAction.run();

		int[] result = new int[rewards.size()];
		for (int i = 0; i < result.length; i++){
			result[i] = rewards.get(i);
		}
		return result;
	}

	// ==================== 事件挂钩 ====================

	/** 击杀怪物：推进所有进行中的击杀任务（由 Mob.die 调用，仅敌方单位会被统计） */
	public static void onMobKilled( Mob mob ){
		if (mob == null || acceptedCount() == 0){
			return;
		}

		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			Quest.Def d = Quest.def(ids[i]);
			if (d == null || d.category != Quest.Category.KILL || isReady(ids[i])){
				continue;
			}
			for (int j = 0; j < d.targets.length; j++){
				if (d.targets[j].isInstance(mob)){
					advance( i, j, progress(ids[i], j) + 1 );
				}
			}
		}
	}

	/** 到达楼层：推进调查任务（到达即达成） */
	public static void onDepthReached( int depth ){
		if (acceptedCount() == 0){
			return;
		}

		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			Quest.Def d = Quest.def(ids[i]);
			if (d == null || d.category != Quest.Category.INVESTIGATE || isReady(ids[i])){
				continue;
			}
			if (depth >= d.counts[0]){
				advance( i, 0, d.counts[0] );
			}
		}
	}

	/** 完成一次村民护送 */
	public static void onEscortCompleted(){
		advanceSingle(Quest.Category.ESCORT);
	}

	/** 拯救一次咕璐璐（笼中救援路径；2026-11-27 起任务 12 改为「完成咕璐璐的任务」，此事件不再计入） */
	public static void onGululuRescued(){
		//任务 12 需求变更：不再计入救援事件，仅完成咕璐璐的任务（死亡洞窟事件）计入
	}

	/** 完成一次咕璐璐的任务（2026-11-27 机器人拯救者新口径：死亡洞窟咕璐璐事件完成） */
	public static void onGululuEventCompleted(){
		advanceSingle(Quest.Category.RESCUE);
	}

	/** 拾取任务弓 */
	public static void onBowRetrieved(){
		advanceFetch(0);
	}

	/** 交付任务弓 */
	public static void onBowDelivered(){
		advanceFetch(1);
	}

	/** 当前是否有进行中的"取回弓"任务（用于决定是否在第16层生成任务弓、第17层生成交付 NPC） */
	public static boolean hasActiveBowQuest(){
		for (int id : acceptedIds()){
			Quest.Def d = Quest.def(id);
			if (d != null && d.category == Quest.Category.FETCH && !isReady(id)){
				return true;
			}
		}
		return false;
	}

	/** 当前进行中的"取回弓"任务是否需要生成任务弓（尚未取到弓） */
	public static boolean needsBowSpawn(){
		for (int id : acceptedIds()){
			Quest.Def d = Quest.def(id);
			if (d != null && d.category == Quest.Category.FETCH
					&& !isReady(id) && progress(id, 0) < d.counts[0]){
				return true;
			}
		}
		return false;
	}

	/**
	 * 当前进行中的"取回弓"任务是否需要生成交付 NPC。
	 * 只要任务未完成交付即生成（不要求已取到弓）——未携带弓时 NPC 会给出提示，符合"第17层必定出现"的设计。
	 */
	public static boolean needsBowDelivery(){
		for (int id : acceptedIds()){
			Quest.Def d = Quest.def(id);
			if (d != null && d.category == Quest.Category.FETCH
					&& !isReady(id)
					&& progress(id, 1) < d.counts[1]){
				return true;
			}
		}
		return false;
	}

	// ==================== 新楼层生成 ====================

	/**
	 * 楼层到达生成钩子（每次进层调用）：
	 * 第16层生成任务弓、第17层生成交付 NPC；
	 * 均带"关卡内是否已存在"检查，往返进层不会重复生成。
	 */
	public static void onNewFloor( int depth ){
		//娱乐挑战：精灵任务整体失效，不再生成任务弓与交付 NPC
		if (Dungeon.funMode){
			return;
		}
		if (!hasActiveBowQuest()){
			return;
		}
		if (depth == BOW_FLOOR && needsBowSpawn() && !hasQuestBowOnLevel()){
			spawnQuestBow();
		} else if (depth == DELIVERY_FLOOR && needsBowDelivery() && !hasDeliveryNpc()){
			spawnDeliveryArcher();
		}
	}

	/** 当前关卡地面上是否已有任务弓（防往返重复生成） */
	private static boolean hasQuestBowOnLevel(){
		if (Dungeon.level == null){
			return false;
		}
		for (Heap h : Dungeon.level.heaps.valueList()){
			for (Item i : h.items){
				if (i instanceof QuestBow){
					return true;
				}
			}
		}
		return false;
	}

	/** 当前关卡是否已有交付 NPC（防往返重复生成） */
	private static boolean hasDeliveryNpc(){
		if (Dungeon.level == null){
			return false;
		}
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof BowDeliveryArcher){
				return true;
			}
		}
		return false;
	}

	/**
	 * 第16层生成任务弓：从"入口可达"的空格中随机挑选（BFS 保证可达）。
	 * 修复：原先用 randomRespawnCell（30 次随机尝试，避开视野但无可达性保证），
	 * 有概率返回 -1 或选中与入口不连通的格子，导致任务弓"不刷新"或刷进到不了的区域。
	 */
	private static void spawnQuestBow(){
		if (Dungeon.level == null){
			return;
		}
		Level level = Dungeon.level;
		//连通性集合：可通行 + 非未开锁房
		boolean[] conn = new boolean[level.length()];
		for (int i = 0; i < level.length(); i++){
			conn[i] = level.passable[i] && !level.isInUnopenedLockedRoom( i );
		}
		PathFinder.buildDistanceMap( level.entrance(), conn );
		ArrayList<Integer> ok = new ArrayList<>();
		for (int i = 0; i < level.length(); i++){
			if (conn[i] && PathFinder.distance[i] < Integer.MAX_VALUE && isFreeCell( i )){
				ok.add( i );
			}
		}
		if (ok.isEmpty()){
			return;
		}
		int pos = ok.get( Random.Int( ok.size() ) );
		Dungeon.level.drop( new QuestBow(), pos ).sprite.drop( pos );
	}

	/** 第17层入口附近生成交付 NPC（精灵弓箭手） */
	private static void spawnDeliveryArcher(){
		if (Dungeon.level == null){
			return;
		}
		int pos = findFreeCellNear( Dungeon.level.entrance() );
		if (pos < 0){
			return;
		}
		BowDeliveryArcher npc = new BowDeliveryArcher();
		GameScene.add( npc );
		ScrollOfTeleportation.appear( npc, pos );
	}

	/** 从指定格向外找最近的"入口可达"空格（BFS 路距最短；无单位、无物品堆、非楼梯格） */
	private static int findFreeCellNear( int origin ){
		if (isFreeCell( origin )){
			return origin;
		}
		Level level = Dungeon.level;
		//连通性集合：可通行 + 非未开锁房
		boolean[] conn = new boolean[level.length()];
		for (int i = 0; i < level.length(); i++){
			conn[i] = level.passable[i] && !level.isInUnopenedLockedRoom( i );
		}
		PathFinder.buildDistanceMap( origin, conn );
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i = 0; i < level.length(); i++){
			if (!conn[i] || PathFinder.distance[i] >= bestDist || !isFreeCell( i )){
				continue;
			}
			bestDist = PathFinder.distance[i];
			best = i;
		}
		return best;
	}

	private static boolean isFreeCell( int cell ){
		if (cell < 0 || cell >= Dungeon.level.length()
				|| !Dungeon.level.passable[cell]
				|| Actor.findChar( cell ) != null
				|| Dungeon.level.heaps.get( cell ) != null){
			return false;
		}
		//楼梯格不驻留（入口/出口/特殊入口/BOSS门）：防止 NPC 挡住上下楼要道（用户设定 2026-10-13）
		int t = Dungeon.level.map[cell];
		return t != Terrain.ENTRANCE && t != Terrain.ENTRANCE_SP && t != Terrain.EXIT
				&& t != Terrain.LOCKED_EXIT && t != Terrain.UNLOCKED_EXIT;
	}

	// ==================== 内部 ====================

	/** 最近一次任务领取的解锁结果（供 UI/聊天栏展示，取走即清空）。 */
	private static String lastUnlockNotice = "";

	public static String popUnlockNotice(){
		String s = lastUnlockNotice;
		lastUnlockNotice = "";
		return s;
	}

	/** 任务额外奖励：随机解锁装备 + 花园宝箱 + 无可解锁目标时的兜底金币（2026-11-18）。 */
	private static void grantQuestExtras( Quest.Def d ){
		if (d == null) return;
		StringBuilder notice = new StringBuilder();
		int unlocked = 0;

		if (d.unlockCount > 0){
			ArrayList<Class<?>> pool = CampMerchant.lockedQuestUnlockPool();
			//洗牌（避免总按固定顺序解锁）
			for (int i = pool.size() - 1; i > 0; i--){
				int j = Random.Int( i + 1 );
				Class<?> tmp = pool.get( i );
				pool.set( i, pool.get( j ) );
				pool.set( j, tmp );
			}

			int n = Math.min( d.unlockCount, pool.size() );
			for (int i = 0; i < n; i++){
				Class<?> cls = pool.get( i );
				String key = cls.getSimpleName();
				if (MetaProgress.isWeaponUnlocked( key )) continue;
				MetaProgress.unlockWeapon( key );
				if (notice.length() > 0) notice.append( "、" );
				notice.append( Messages.get( cls, "name" ) );
				unlocked++;
			}

			//没有任何可解锁目标：按约定提供兜底营地金币（id 12 为 300）
			if (unlocked < d.unlockCount && d.fallbackGold > 0){
				MetaProgress.deposit( d.fallbackGold );
				notice.append( "（无未解锁装备，" ).append( d.fallbackGold ).append( " 营地金币）" );
			}
		}

		if (d.campChest){
			grantCampChest();
			if (notice.length() > 0) notice.append( "、" );
			notice.append( Messages.get( Quest.class, "reward_camp_chest" ) );
		}

		//v7（2026-11-20）：营地 5 星任务完成时，有概率在花园刷一个解锁药水/卷轴的宝箱
		if (d.stars >= 5 && Random.Float() < 0.5f){
			com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.addUnlockChest( 1 );
			if (notice.length() > 0) notice.append( "、" );
			notice.append( Messages.get( Quest.class, "reward_unlock_chest" ) );
		}

		if (notice.length() > 0){
			lastUnlockNotice = Messages.get( Quest.class, "unlock_notice", notice.toString() );
			GLog.p( lastUnlockNotice );
		}
	}

	/**
	 * BOSS 击杀解锁奖励（完美机甲专属管线）：与任务奖励同池（CampMerchant.lockedQuestUnlockPool），
	 * 随机解锁 1 件未解锁装备；无可解锁目标时无兜底（CONSENSUS A11）。
	 * 调用时机：非作弊局且（12+挑战 或 50% 掷点命中），由 PerfectMechaBoss.die() 触发。
	 */
	public static void grantBossUnlockReward(){
		ArrayList<Class<?>> pool = CampMerchant.lockedQuestUnlockPool();
		//洗牌（与任务解锁同一随机口径）
		for (int i = pool.size() - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			Class<?> tmp = pool.get( i );
			pool.set( i, pool.get( j ) );
			pool.set( j, tmp );
		}
		for (Class<?> cls : pool){
			String key = cls.getSimpleName();
			if (MetaProgress.isWeaponUnlocked( key )) continue;
			MetaProgress.unlockWeapon( key );
			String msg = Messages.get( Quest.class, "unlock_notice", Messages.get( cls, "name" ) );
			GLog.p( msg );
			return;
		}
		//无可解锁目标：无兜底，静默结束（A11）
	}

	/** 营地花园宝箱：10 露水 + 3 个随机种子。 */
	private static void grantCampChest(){
		ArrayList<com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.Stack> seeds = new ArrayList<>();
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant[] plants =
				com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant.values();
		for (int i = 0; i < 3; i++){
			com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.Stack stack =
					new com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.Stack();
			stack.plant = plants[Random.Int( plants.length )];
			stack.count = 1;
			seeds.add( stack );
		}
		com.shatteredpixel.shatteredpixeldungeon.garden.GardenData.addReward( 10, seeds );
	}

	private static boolean containsGuaranteedQuest( int[] ids ){
		return containsId( ids, 12 ) || containsId( ids, 13 );
	}

	private static boolean containsId( int[] ids, int id ){
		if (ids == null) return false;
		for (int i : ids){
			if (i == id) return true;
		}
		return false;
	}

	private static int[] toArray( ArrayList<Integer> list ){
		int[] out = new int[list.size()];
		for (int i = 0; i < out.length; i++){
			out[i] = list.get( i );
		}
		return out;
	}

	/** 按类别推进单项进度（每发生一次事件 +1），全部走统一完成管线 */
	private static void advanceSingle( Quest.Category category ){
		if (acceptedCount() == 0){
			return;
		}
		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			Quest.Def d = Quest.def(ids[i]);
			if (d == null || d.category != category || isReady(ids[i])){
				continue;
			}
			advance( i, 0, progress(ids[i], 0) + 1 );
		}
	}

	private static void advanceFetch( int requirement ){
		if (acceptedCount() == 0){
			return;
		}
		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			Quest.Def d = Quest.def(ids[i]);
			if (d == null || d.category != Quest.Category.FETCH || isReady(ids[i])){
				continue;
			}
			//FETCH 需按顺序推进：必须先取到弓，才能交付
			if (requirement > 0 && progress(ids[i], 0) < d.counts[0]){
				continue;
			}
			advance( i, requirement, progress(ids[i], requirement) + 1 );
		}
	}

	private static int acceptedIndex( int id ){
		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			if (ids[i] == id){
				return i;
			}
		}
		return -1;
	}

	private static int[] progressArray(){
		Bundle data = MetaProgress.questData();
		return data.contains(PROGRESS) ? data.getIntArray(PROGRESS) : new int[0];
	}

	// ==================== 统一完成管线 ====================

	/**
	 * 全部任务的进度推进与完成判定统一入口（四类任务共用）。
	 * <p>
	 * 写入成功 → 置脏；若该任务由此「首次达成」→ 触发完成流程
	 * （{@link #finishQuest}：局内提示 + 立即落盘）。
	 * 只增不减：回退值、越界索引、已达标后的重复事件都会被忽略。
	 *
	 * @return 进度是否发生变化
	 */
	private static boolean advance( int acceptedIdx, int requirement, int value ){
		int[] ids = acceptedIds();
		if (acceptedIdx < 0 || acceptedIdx >= ids.length){
			return false;
		}
		int id = ids[acceptedIdx];
		boolean wasReady = isReady(id);

		if (!writeProgress( acceptedIdx, requirement, value )){
			return false;
		}
		MetaProgress.markQuestDataDirty();

		if (!wasReady && isReady(id)){
			finishQuest( id );
		}
		return true;
	}

	/**
	 * 写入单项进度：按模板需求钳制上限、只增不减。
	 * 越界、模板缺失或无变化时返回 false（调用方据此跳过置脏与完成判定）。
	 */
	private static boolean writeProgress( int acceptedIdx, int requirement, int value ){
		int[] ids = acceptedIds();
		if (acceptedIdx < 0 || acceptedIdx >= ids.length){
			return false;
		}
		Quest.Def d = Quest.def(ids[acceptedIdx]);
		if (d == null || requirement < 0 || requirement >= d.requirementCount()){
			return false;
		}

		int cap = d.counts[requirement];
		if (value > cap) value = cap;
		if (value < 0) value = 0;

		int[] prog = progressArray();
		int idx = acceptedIdx * STRIDE + requirement;
		if (idx < 0 || idx >= prog.length || prog[idx] >= value){
			return false;
		}
		prog[idx] = value;
		MetaProgress.questData().put(PROGRESS, prog);
		return true;
	}

	/** 任务完成流程：局内提示 + 立即落盘（每个任务至多触发一次，开销可忽略） */
	private static void finishQuest( int id ){
		Quest.Def d = Quest.def(id);
		if (d == null){
			return;
		}
		readyNoticeAction.accept( d );
		persistAction.run();
	}

	/** 默认达成提示：仅在局内（GameScene）打一条日志；其它场景由任务面板展示状态 */
	private static void defaultReadyNotice( final Quest.Def d ){
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call(){
				if (ShatteredPixelDungeon.scene() instanceof GameScene){
					GLog.p( Messages.get( Quest.class, "ready_notice",
							Messages.get( Quest.class, "name_" + d.id ) ) );
				}
			}
		});
	}

	/**
	 * 接取任务后与「当前可续局」补对判定（核心修复）。
	 * <p>
	 * 此前完成判定只发生在关卡场景重建时（进层/读档），
	 * 「本局已到过目标层之后才接任务」会永远停在未完成、必须读档重进才刷新。
	 * 现在接取瞬间就用本局已达最深楼层补判定；无进行中的局则不做任何判定。
	 */
	static void syncWithCurrentRun(){
		int reached = runDepthProvider.getAsInt();
		if (reached <= 0){
			return;
		}
		int[] ids = acceptedIds();
		for (int i = 0; i < ids.length; i++){
			Quest.Def d = Quest.def(ids[i]);
			if (d == null || d.category != Quest.Category.INVESTIGATE || isReady(ids[i])){
				continue;
			}
			if (reached >= d.counts[0]){
				advance( i, 0, d.counts[0] );
			}
		}
	}

	// ==================== 无头自测支持（QuestSystemSelfTest 专用；正常游戏流程不调用） ====================

	/** 清空全部任务状态（模拟"全新进程、无任务数据"） */
	static void resetStateForTest(){
		Bundle data = MetaProgress.questData();
		data.remove(DAY);
		data.remove(DAILY);
		data.remove(ACCEPTED);
		data.remove(PROGRESS);
		data.remove(CLAIMED);
		data.remove(LAST_REFRESH);
	}

	/** 无头自测：伪造"当日日期"，用于验证跨天清空"已领取"标记 */
	static void setDayForTest( int day ){
		MetaProgress.questData().put(DAY, day);
	}

	/** 导出任务状态副本（模拟"已落盘到 meta.dat 的内容"） */
	static Bundle saveStateForTest(){
		Bundle data = MetaProgress.questData();
		Bundle copy = new Bundle();
		if (data.contains(DAY))          copy.put(DAY, data.getInt(DAY));
		if (data.contains(DAILY))        copy.put(DAILY, data.getIntArray(DAILY).clone());
		if (data.contains(ACCEPTED))     copy.put(ACCEPTED, data.getIntArray(ACCEPTED).clone());
		if (data.contains(PROGRESS))     copy.put(PROGRESS, data.getIntArray(PROGRESS).clone());
		if (data.contains(CLAIMED))      copy.put(CLAIMED, data.getIntArray(CLAIMED).clone());
		if (data.contains(LAST_REFRESH)) copy.put(LAST_REFRESH, data.getLong(LAST_REFRESH));
		return copy;
	}

	/** 用给定副本覆盖任务状态（模拟"重启后从 meta.dat 读回"）；src 为 null 时等于清空 */
	static void loadStateForTest( Bundle src ){
		resetStateForTest();
		if (src == null){
			return;
		}
		Bundle data = MetaProgress.questData();
		if (src.contains(DAY))          data.put(DAY, src.getInt(DAY));
		if (src.contains(DAILY))        data.put(DAILY, src.getIntArray(DAILY).clone());
		if (src.contains(ACCEPTED))     data.put(ACCEPTED, src.getIntArray(ACCEPTED).clone());
		if (src.contains(PROGRESS))     data.put(PROGRESS, src.getIntArray(PROGRESS).clone());
		if (src.contains(CLAIMED))      data.put(CLAIMED, src.getIntArray(CLAIMED).clone());
		if (src.contains(LAST_REFRESH)) data.put(LAST_REFRESH, src.getLong(LAST_REFRESH));
	}
}
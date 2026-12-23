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

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * 弓箭手任务系统 · 无头自测（不启动游戏、不读写真实存档）。
 * <p>
 * 覆盖：四类任务（击杀/取物/护送/调查）的完成判定、接取即判定（本轮核心修复）、
 * 中途退出与"重启读档"后的状态一致性、提交奖励与防重复领取、每日刷新与面板列表一致性、
 * 空档/越界等边界。退出码：全部通过 0，存在失败 1。
 * <p>
 * 运行：{@code gradlew :desktop:questSelfTest}（见 desktop/build.gradle）。
 */
public class QuestSystemSelfTest {

	// ==================== 微型断言框架 ====================

	private static int passed = 0;
	private static int failed = 0;
	private static final ArrayList<String> failures = new ArrayList<>();
	private static String caseName = "";

	/** 本用例内的落盘次数与达成提示记录（替换 QuestManager 的两个出口） */
	private static int saveCalls = 0;
	private static final ArrayList<Integer> noticedIds = new ArrayList<>();

	private interface Scenario { void run(); }

	private static void runCase( String name, Scenario s ){
		caseName = name;
		QuestManager.resetStateForTest();
		QuestManager.runDepthProvider = () -> 0;
		QuestManager.persistAction = () -> saveCalls++;
		QuestManager.readyNoticeAction = d -> noticedIds.add(d.id);
		saveCalls = 0;
		noticedIds.clear();
		try {
			s.run();
		} catch (Throwable t){
			failed++;
			failures.add(name + " → 抛出异常: " + t);
			System.out.println("  [FAIL] " + name + " → 抛出异常: " + t);
			t.printStackTrace(System.out);
		}
	}

	private static void check( String what, boolean condition ){
		if (condition){
			passed++;
			System.out.println("  [PASS] " + caseName + " | " + what);
		} else {
			failed++;
			failures.add(caseName + " | " + what);
			System.out.println("  [FAIL] " + caseName + " | " + what);
		}
	}

	/** 模拟"杀进程重启后从 meta.dat 读回"：导出副本 → 清空 → 载回 */
	private static void simulateRestart(){
		Bundle disk = QuestManager.saveStateForTest();
		QuestManager.loadStateForTest( null );
		QuestManager.loadStateForTest( disk );
	}

	// ==================== 用例 ====================

	public static void main( String[] args ){
		System.out.println("=== 弓箭手任务系统 · 无头自测 ===");

		testInvestigate();
		testKill();
		testEscort();
		testFetch();
		testClaimAndRewards();
		testClaimedPerCategory();
		testAcceptAbandonLimits();
		testDailyAndBoard();
		testEdgeCases();

		System.out.println();
		System.out.println("=== 结果：通过 " + passed + " / 失败 " + failed + " ===");
		for (String f : failures){
			System.out.println("失败项: " + f);
		}
		System.exit(failed == 0 ? 0 : 1);
	}

	// ---------- 调查类（深入探索/抵达洞穴/深入险境）——本轮核心修复 ----------

	private static void testInvestigate(){
		runCase("A1 无进行中的局：接取不立即完成，但接取立即落盘", () -> {
			int before = saveCalls;
			check("accept 返回成功", QuestManager.accept(10));
			check("不立即完成（进度 0/15）", !QuestManager.isReady(10) && QuestManager.progress(10, 0) == 0);
			check("接取立即落盘", saveCalls == before + 1);
			check("无达成提示", noticedIds.isEmpty());
		});

		runCase("A2★ 本局已到20层后接取：立即判定完成（原BUG场景）", () -> {
			QuestManager.runDepthProvider = () -> 20;   // 手里是20层存档
			int before = saveCalls;

			check("accept(10 抵达洞穴/15层) 成功", QuestManager.accept(10));
			check("立即完成 15/15", QuestManager.isReady(10) && QuestManager.progress(10, 0) == 15);
			check("触发达成流程（提示+落盘）", noticedIds.contains(10) && saveCalls > before);

			int noticed = noticedIds.size();
			check("accept(11 深入险境/20层) 立即完成", QuestManager.accept(11) && QuestManager.isReady(11));
			// id9 需要10层，但接取上限为 3，当前已接 2 个，仍可接
			check("accept(9 深入探索/10层) 立即完成", QuestManager.accept(9) && QuestManager.isReady(9));
			check("三次达成各提示一次", noticedIds.size() == noticed + 2);
			check("不再需要读档/进层就已是完成态", QuestManager.isReady(9) && QuestManager.isReady(10) && QuestManager.isReady(11));
		});

		runCase("A3 本局层数不足：进层到达后立即完成，且只提示一次", () -> {
			QuestManager.runDepthProvider = () -> 14;
			check("accept(10) 不立即完成", QuestManager.accept(10) && !QuestManager.isReady(10));

			QuestManager.onDepthReached(14);
			check("到达14层（未达标）不完成", !QuestManager.isReady(10));

			int noticed = noticedIds.size();
			int saves = saveCalls;
			QuestManager.onDepthReached(15);
			check("到达15层立即完成", QuestManager.isReady(10) && QuestManager.progress(10, 0) == 15);
			check("达成提示触发一次", noticedIds.size() == noticed + 1);
			check("达成立即落盘", saveCalls > saves);

			int noticed2 = noticedIds.size();
			int saves2 = saveCalls;
			QuestManager.onDepthReached(20);
			check("更深楼层不重复提示", noticedIds.size() == noticed2);
			check("更深楼层不重复落盘（进度已满）", saveCalls == saves2);
		});

		runCase("A4 完成后杀进程重启：完成状态仍在（存档加载场景）", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(10);
			check("完成后为可提交", QuestManager.isReady(10));

			simulateRestart();
			check("重启后仍为可提交", QuestManager.isReady(10));
			check("重启后进度仍为 15/15", QuestManager.progress(10, 0) == 15);
		});

		runCase("A5 接取后杀进程重启：已接取不丢失", () -> {
			QuestManager.accept(10);   // 无进行中的局 → 未完成
			simulateRestart();
			check("重启后仍是已接取", QuestManager.isAccepted(10));
			check("重启后仍未完成", !QuestManager.isReady(10));
		});
	}

	// ---------- 击杀类 ----------

	private static void testKill(){
		runCase("B1 击杀类：达到数量立即完成，超额不越界、不重复提示", () -> {
			check("accept(2 清理恶鼠/15只) 成功", QuestManager.accept(2));
			int saves = saveCalls;
			for (int i = 0; i < 14; i++){
				QuestManager.onMobKilled( new Rat() );
			}
			check("14只时未完成且进度正确", !QuestManager.isReady(2) && QuestManager.progress(2, 0) == 14);
			check("未完成期间不落盘（由暂停/营地批量落盘）", saveCalls == saves);

			int noticed = noticedIds.size();
			QuestManager.onMobKilled( new Rat() );
			check("第15只立即完成", QuestManager.isReady(2) && QuestManager.progress(2, 0) == 15);
			check("达成提示一次", noticedIds.size() == noticed + 1);
			check("达成立即落盘", saveCalls > saves);

			QuestManager.onMobKilled( new Rat() );
			QuestManager.onMobKilled( new Rat() );
			check("超额击杀不越界（仍为15/15）", QuestManager.progress(2, 0) == 15);
			check("不重复提示", noticedIds.size() == noticed + 1);
		});

		runCase("B2 击杀类·多目标：各目标独立累计，全部满足才完成", () -> {
			check("accept(0 僵尸10只+僵尸狗5只) 成功", QuestManager.accept(0));
			for (int i = 0; i < 10; i++){
				QuestManager.onMobKilled( new Zombie() );
			}
			check("僵尸 10/10、狗 0/5，未完成",
					QuestManager.progress(0, 0) == 10 && QuestManager.progress(0, 1) == 0 && !QuestManager.isReady(0));
			for (int i = 0; i < 5; i++){
				QuestManager.onMobKilled( new ZombieDog() );
			}
			check("狗 5/5 后完成", QuestManager.progress(0, 1) == 5 && QuestManager.isReady(0));
		});

		runCase("B3 击杀类：非目标怪物不影响进度", () -> {
			QuestManager.accept(2);   // 只统计恶鼠
			QuestManager.onMobKilled( new Snake() );
			QuestManager.onMobKilled( new Skeleton() );
			check("进度仍为 0/15", QuestManager.progress(2, 0) == 0 && !QuestManager.isReady(2));
		});

		runCase("B4 击杀类：部分进度经重启读档后保留", () -> {
			QuestManager.accept(2);
			QuestManager.onMobKilled( new Rat() );
			QuestManager.onMobKilled( new Rat() );
			QuestManager.onMobKilled( new Rat() );
			check("内存进度 3/15", QuestManager.progress(2, 0) == 3);

			simulateRestart();
			check("读档后进度仍 3/15", QuestManager.progress(2, 0) == 3 && QuestManager.isAccepted(2));
		});

		runCase("B5 击杀类：其余模板接入同一管线（蛇/骷髅/史莱姆/豺狼人/卫兵）", () -> {
			check("accept(1 蛇)", QuestManager.accept(1));
			for (int i = 0; i < 20; i++){
				QuestManager.onMobKilled( new Snake() );
			}
			check("蛇 20/20 完成", QuestManager.isReady(1));

			QuestManager.abandon(1);
			check("accept(3 骷髅)", QuestManager.accept(3));
			for (int i = 0; i < 12; i++){
				QuestManager.onMobKilled( new Skeleton() );
			}
			check("骷髅 12/12 完成", QuestManager.isReady(3));

			QuestManager.abandon(3);
			check("accept(4 史莱姆)", QuestManager.accept(4));
			for (int i = 0; i < 15; i++){
				QuestManager.onMobKilled( new Slime() );
			}
			check("史莱姆 15/15 完成", QuestManager.isReady(4));

			QuestManager.abandon(4);
			check("accept(5 豺狼人)", QuestManager.accept(5));
			for (int i = 0; i < 12; i++){
				QuestManager.onMobKilled( new Gnoll() );
			}
			check("豺狼人 12/12 完成", QuestManager.isReady(5));

			QuestManager.abandon(5);
			check("accept(6 卫兵)", QuestManager.accept(6));
			for (int i = 0; i < 10; i++){
				QuestManager.onMobKilled( new Guard() );
			}
			check("卫兵 10/10 完成", QuestManager.isReady(6));
		});
	}

	// ---------- 护送类 ----------

	private static void testEscort(){
		runCase("C1 护送类：完成一次护送即达成，重复事件不越界", () -> {
			check("accept(8 护送村民) 成功", QuestManager.accept(8));
			int noticed = noticedIds.size();
			QuestManager.onEscortCompleted();
			check("护送一次即完成", QuestManager.isReady(8) && QuestManager.progress(8, 0) == 1);
			check("达成提示一次", noticedIds.size() == noticed + 1);

			QuestManager.onEscortCompleted();
			check("再次护送不越界（仍 1/1）", QuestManager.progress(8, 0) == 1);
			check("不重复提示", noticedIds.size() == noticed + 1);
		});

		runCase("C2 护送类：未接取时完成护送无副作用", () -> {
			int saves = saveCalls;
			QuestManager.onEscortCompleted();
			check("无任何落盘", saveCalls == saves);
			check("无任何提示", noticedIds.isEmpty());
			check("任务列表仍为空", QuestManager.acceptedIds().length == 0);
		});
	}

	// ---------- 取回弓类 ----------

	private static void testFetch(){
		runCase("D1 取回弓：先取弓才能交付，两步齐备才完成", () -> {
			check("accept(7) 成功", QuestManager.accept(7));
			check("生成判定：需要生成弓与交付NPC", QuestManager.hasActiveBowQuest()
					&& QuestManager.needsBowSpawn() && QuestManager.needsBowDelivery());

			QuestManager.onBowDelivered();   // 顺序错误：未取弓先交付
			check("未取弓时交付不推进（仍 0/1）", QuestManager.progress(7, 1) == 0 && !QuestManager.isReady(7));

			QuestManager.onBowRetrieved();
			check("取弓后 1/1，且不再需要生成弓", QuestManager.progress(7, 0) == 1
					&& !QuestManager.needsBowSpawn() && QuestManager.needsBowDelivery());

			int noticed = noticedIds.size();
			QuestManager.onBowDelivered();
			check("交付后完成", QuestManager.isReady(7) && QuestManager.progress(7, 1) == 1);
			check("达成提示一次", noticedIds.size() == noticed + 1);
			check("完成后不再需要生成NPC", !QuestManager.hasActiveBowQuest() && !QuestManager.needsBowDelivery());
		});

		runCase("D2 取回弓：未接取时取弓/交付无副作用", () -> {
			int saves = saveCalls;
			QuestManager.onBowRetrieved();
			QuestManager.onBowDelivered();
			check("无任何落盘", saveCalls == saves);
			check("无任何提示", noticedIds.isEmpty());
		});
	}

	// ---------- 提交与奖励 ----------

	private static void testClaimAndRewards(){
		runCase("E1 提交奖励：金币到账、任务移除、不可重复领取", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(10);
			check("完成后可提交", QuestManager.isReady(10));

			int gold = MetaProgress.bankedGold();
			Quest.Def d = Quest.def(10);
			check("claim 成功", QuestManager.claim(10));
			check("金币增加 " + d.reward, MetaProgress.bankedGold() == gold + d.reward);
			check("任务已移除", !QuestManager.isAccepted(10));
			check("落盘发生", saveCalls > 0);

			int gold2 = MetaProgress.bankedGold();
			check("再次 claim 被拒绝", !QuestManager.claim(10));
			check("金币不再增加", MetaProgress.bankedGold() == gold2);
		});

		runCase("E2 一键领取：多任务奖励一次性到账并全部移除", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(9);
			QuestManager.accept(10);
			QuestManager.accept(11);
			check("三个任务均已完成", QuestManager.isReady(9) && QuestManager.isReady(10) && QuestManager.isReady(11));

			int gold = MetaProgress.bankedGold();
			int expect = Quest.def(9).reward + Quest.def(10).reward + Quest.def(11).reward;
			int[] rewards = QuestManager.claimAll();
			check("返回 3 笔奖励", rewards.length == 3);
			check("总额到账 (" + expect + ")", MetaProgress.bankedGold() == gold + expect);
			check("三个任务全部移除", QuestManager.acceptedIds().length == 0);

			check("无待领取时返回空数组", QuestManager.claimAll().length == 0);
		});

		runCase("E3 提交限制：未完成的任务不能提交", () -> {
			QuestManager.accept(2);
			int gold = MetaProgress.bankedGold();
			check("claim 未完成任务返回 false", !QuestManager.claim(2));
			check("金币不变", MetaProgress.bankedGold() == gold);
			check("任务仍保留", QuestManager.isAccepted(2));
		});

		runCase("E4★ 提交后不可重新接取（无限刷金币 BUG·回归）", () -> {
			QuestManager.runDepthProvider = () -> 20;
			check("accept(11 深入险境/20层) 立即完成", QuestManager.accept(11) && QuestManager.isReady(11));

			int gold = MetaProgress.bankedGold();
			check("首次提交成功", QuestManager.claim(11));
			check("金币到账一次", MetaProgress.bankedGold() == gold + Quest.def(11).reward);
			check("已领取标记生效", QuestManager.isClaimed(11));

			//原 BUG 路径：提交后任务仍在当日列表里 → 可再次接取 → 立即达标 → 再次提交，无限刷金币
			check("重新接取被拒绝（原BUG路径已封）", !QuestManager.accept(11));
			check("再次提交被拒绝", !QuestManager.claim(11));
			check("金币不再增加", MetaProgress.bankedGold() == gold + Quest.def(11).reward);

			simulateRestart();
			check("重启后已领取标记仍在", QuestManager.isClaimed(11));
			check("重启后仍不可接取", !QuestManager.accept(11));
			check("重启后金币未增加", MetaProgress.bankedGold() == gold + Quest.def(11).reward);
		});

		runCase("E5★ 跨天：已领取标记清空，任务重新可领", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(11);
			QuestManager.claim(11);
			check("当日已领取", QuestManager.isClaimed(11));

			QuestManager.setDayForTest( 1 );      // 伪造为"昨天" → 触发跨天重随
			QuestManager.dailyIds();
			check("跨天后标记清空", !QuestManager.isClaimed(11));
			check("跨天后可重新接取并立即完成", QuestManager.accept(11) && QuestManager.isReady(11));
		});

		runCase("E6★ 一键领取同样不重复发放已领取任务", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(9);
			QuestManager.accept(10);
			int gold = MetaProgress.bankedGold();
			int expect = Quest.def(9).reward + Quest.def(10).reward;
			check("首次一键领取 2 笔", QuestManager.claimAll().length == 2
					&& MetaProgress.bankedGold() == gold + expect);

			check("重新接取被拒绝", !QuestManager.accept(9) && !QuestManager.accept(10));
			check("再次一键领取为空", QuestManager.claimAll().length == 0);
			check("金币不变", MetaProgress.bankedGold() == gold + expect);
		});

		runCase("E7★ 刷新不会把已领取任务刷回来", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(11);
			QuestManager.claim(11);
			QuestManager.refreshUnaccepted();
			check("刷新后仍不可接取已领取任务", !QuestManager.accept(11));
			check("已领取标记保留", QuestManager.isClaimed(11));
		});
	}

	// ---------- 各类任务的"已领取"终态（无限刷金币·全类别回归） ----------

	private static void testClaimedPerCategory(){
		runCase("I1 击杀类：提交后不可再接取/重复提交，事件也不再推进", () -> {
			QuestManager.accept(2);                 // 清理恶鼠 15 只
			for (int i = 0; i < 15; i++){
				QuestManager.onMobKilled( new Rat() );
			}
			check("击杀达成", QuestManager.isReady(2));

			int gold = MetaProgress.bankedGold();
			check("首次提交成功", QuestManager.claim(2) && MetaProgress.bankedGold() == gold + Quest.def(2).reward);
			check("已领取标记生效", QuestManager.isClaimed(2));
			check("不可再接取", !QuestManager.accept(2));
			check("不可重复提交", !QuestManager.claim(2));
			check("金币不再增加", MetaProgress.bankedGold() == gold + Quest.def(2).reward);

			//已领取任务不在 accepted 里 → 击杀事件不应再写进度
			QuestManager.onMobKilled( new Rat() );
			check("击杀事件不再推进该任务进度", QuestManager.progress(2, 0) == 0);

			simulateRestart();
			check("重启后仍不可接取", !QuestManager.accept(2) && QuestManager.isClaimed(2));
		});

		runCase("I2 护送类：提交后不可再接取/重复提交（奖励 450）", () -> {
			QuestManager.accept(8);
			QuestManager.onEscortCompleted();
			check("护送达成", QuestManager.isReady(8));

			int gold = MetaProgress.bankedGold();
			check("首次提交成功", QuestManager.claim(8) && MetaProgress.bankedGold() == gold + Quest.def(8).reward);
			check("不可再接取", !QuestManager.accept(8));
			check("不可重复提交", !QuestManager.claim(8));

			QuestManager.onEscortCompleted();
			check("再次护送不产生奖励", MetaProgress.bankedGold() == gold + Quest.def(8).reward);
			check("进度不残留", QuestManager.progress(8, 0) == 0);
		});

		runCase("I3 取回弓类：提交后不可再接取，且不再生成弓/交付NPC", () -> {
			QuestManager.accept(7);
			QuestManager.onBowRetrieved();
			QuestManager.onBowDelivered();
			check("取弓+交付达成", QuestManager.isReady(7));

			int gold = MetaProgress.bankedGold();
			check("首次提交成功", QuestManager.claim(7) && MetaProgress.bankedGold() == gold + Quest.def(7).reward);
			check("不可再接取", !QuestManager.accept(7));
			check("不可重复提交", !QuestManager.claim(7));
			check("已领取后不再需要生成弓", !QuestManager.hasActiveBowQuest() && !QuestManager.needsBowSpawn());
			check("已领取后不再需要生成交付NPC", !QuestManager.needsBowDelivery());

			QuestManager.onBowRetrieved();
			QuestManager.onBowDelivered();
			check("再次取弓/交付不给钱", MetaProgress.bankedGold() == gold + Quest.def(7).reward);
		});

		runCase("I4 跨天：各类已领取标记一并清空，可重新接取（进度归零）", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(2);
			for (int i = 0; i < 15; i++){
				QuestManager.onMobKilled( new Rat() );
			}
			QuestManager.accept(8);
			QuestManager.onEscortCompleted();
			check("两个任务均达成", QuestManager.isReady(2) && QuestManager.isReady(8));

			int gold = MetaProgress.bankedGold();
			int expected = Quest.def(2).reward + Quest.def(8).reward;
			int[] r = QuestManager.claimAll();
			check("一键领取 2 笔", r.length == 2 && MetaProgress.bankedGold() == gold + expected);
			check("均标记已领取", QuestManager.isClaimed(2) && QuestManager.isClaimed(8));

			QuestManager.setDayForTest( 1 );
			QuestManager.dailyIds();
			check("跨天后标记清空", !QuestManager.isClaimed(2) && !QuestManager.isClaimed(8));
			check("跨天后可重新接取", QuestManager.accept(2) && QuestManager.accept(8));
			check("重新接取后进度归零（需重新完成）",
					QuestManager.progress(2, 0) == 0 && QuestManager.progress(8, 0) == 0);
		});
	}

	// ---------- 接取/放弃/上限 ----------

	private static void testAcceptAbandonLimits(){
		runCase("F1 接取上限：最多 3 个", () -> {
			check("第1个", QuestManager.accept(0));
			check("第2个", QuestManager.accept(1));
			check("第3个", QuestManager.accept(2));
			check("第4个被拒绝", !QuestManager.accept(3));
			check("已接数量为 3", QuestManager.acceptedCount() == 3);
		});

		runCase("F2 放弃任务：进度一并清空且立即落盘", () -> {
			QuestManager.accept(1);
			QuestManager.onMobKilled( new Snake() );
			QuestManager.onMobKilled( new Snake() );
			check("放弃前进度 2/20", QuestManager.progress(1, 0) == 2);

			int saves = saveCalls;
			QuestManager.abandon(1);
			check("放弃后未接取", !QuestManager.isAccepted(1));
			check("放弃立即落盘", saveCalls > saves);

			check("重新接取后进度归零", QuestManager.accept(1) && QuestManager.progress(1, 0) == 0);
		});

		runCase("F3 重复接取：直接拒绝且不改变状态", () -> {
			QuestManager.accept(2);
			int saves = saveCalls;
			check("重复接取返回 false", !QuestManager.accept(2));
			check("不产生额外落盘", saveCalls == saves);
			check("已接数量仍为 1", QuestManager.acceptedCount() == 1);
		});

		runCase("F4 进度槽位与已接列表一致：放弃中间项后其余进度不错位", () -> {
			QuestManager.accept(1);   // 蛇 20
			QuestManager.accept(3);   // 骷髅 12
			QuestManager.onMobKilled( new Snake() );
			QuestManager.onMobKilled( new Snake() );
			QuestManager.onMobKilled( new Snake() );
			QuestManager.onMobKilled( new Skeleton() );
			check("放弃前：蛇3 骷髅1", QuestManager.progress(1, 0) == 3 && QuestManager.progress(3, 0) == 1);

			QuestManager.abandon(1);
			check("放弃蛇任务后：骷髅进度仍为 1", QuestManager.progress(3, 0) == 1 && QuestManager.isAccepted(3) && !QuestManager.isAccepted(1));
			QuestManager.onMobKilled( new Skeleton() );
			check("继续击杀骷髅累计到 2", QuestManager.progress(3, 0) == 2);
		});
	}

	// ---------- 每日刷新与面板列表 ----------

	private static void testDailyAndBoard(){
		runCase("G1 面板列表：固定条数、已接取置顶且不重复", () -> {
			QuestManager.accept(7);
			QuestManager.accept(10);
			int[] visible = QuestManager.visibleIds();
			check("列表长度为 " + Quest.DAILY_COUNT, visible.length == Quest.DAILY_COUNT);
			check("已接任务置顶", visible[0] == 7 && visible[1] == 10);
			boolean dup = false;
			for (int i = 0; i < visible.length; i++){
				for (int j = i + 1; j < visible.length; j++){
					if (visible[i] == visible[j]) dup = true;
				}
			}
			check("列表中无重复", !dup);
		});

		runCase("G2 每日列表：同日结果稳定，跨天随机源不同但结构合法", () -> {
			int[] a = QuestManager.dailyIds();
			int[] b = QuestManager.dailyIds();
			boolean same = a.length == b.length;
			for (int i = 0; same && i < a.length; i++){
				same = a[i] == b[i];
			}
			check("同日两次调用结果一致", same);
			check("抽取数量为 " + Quest.DAILY_COUNT, a.length == Quest.DAILY_COUNT);
		});

		runCase("G3 手动刷新：保留已接任务、冷却生效、结果落盘", () -> {
			QuestManager.accept(4);
			int saves = saveCalls;
			check("首次刷新成功", QuestManager.refreshUnaccepted());
			check("刷新后已接任务仍保留", QuestManager.isAccepted(4));
			check("刷新落盘", saveCalls > saves);
			check("冷却中二次刷新被拒绝", !QuestManager.refreshUnaccepted());
			check("冷却剩余时间 > 0", QuestManager.refreshCooldownRemainMs() > 0);
		});
	}

	// ---------- 边界与兼容 ----------

	private static void testEdgeCases(){
		runCase("H1 空档（全新安装）：各接口安全返回", () -> {
			QuestManager.loadStateForTest( null );
			check("无已接任务", QuestManager.acceptedIds().length == 0);
			check("未接取任务 isReady 为 false", !QuestManager.isReady(10));
			check("claim 空任务返回 false", !QuestManager.claim(10));
			int saves = saveCalls;
			QuestManager.onDepthReached(20);
			QuestManager.onMobKilled( new Rat() );
			check("无任务时事件不落盘", saveCalls == saves);
		});

		runCase("H2 越界与异常入参：不崩溃、返回安全值", () -> {
			check("进度查询：非法任务 id", QuestManager.progress(999, 0) == 0);
			check("进度查询：非法需求下标", QuestManager.progress(10, -1) == 0 && QuestManager.progress(10, 99) == 0);
			check("isReady：非法任务 id", !QuestManager.isReady(999));
			check("accept：非法任务 id", !QuestManager.accept(999));
			QuestManager.abandon(999);
			check("abandon 非法任务：列表不变", QuestManager.acceptedIds().length == 0);
			QuestManager.onMobKilled( null );
			QuestManager.onDepthReached( -3 );
			check("非法入参后状态仍为空", QuestManager.acceptedIds().length == 0);
		});

		runCase("H3 完成状态跨重启读档后仍为完成（调查+击杀混合）", () -> {
			QuestManager.runDepthProvider = () -> 20;
			QuestManager.accept(10);           // 立即完成
			QuestManager.runDepthProvider = () -> 0;
			QuestManager.accept(2);            // 击杀任务
			for (int i = 0; i < 15; i++){
				QuestManager.onMobKilled( new Rat() );
			}
			check("两个任务均完成", QuestManager.isReady(10) && QuestManager.isReady(2));

			simulateRestart();
			check("重启后 调查任务仍完成", QuestManager.isReady(10));
			check("重启后 击杀任务仍完成", QuestManager.isReady(2));

			int gold = MetaProgress.bankedGold();
			int[] rewards = QuestManager.claimAll();
			check("重启后仍可一次性领取 2 笔", rewards.length == 2
					&& MetaProgress.bankedGold() == gold + Quest.def(10).reward + Quest.def(2).reward);
		});
	}
}
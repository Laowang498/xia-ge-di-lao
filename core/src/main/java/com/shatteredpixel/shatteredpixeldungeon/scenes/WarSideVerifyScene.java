/*
 * 战火支线副本·后台自动验证场景（无 UI，系统属性 -Dverify.warside=1 触发）。
 *
 * 用途（2026-10-10）：后台验证第19层战火世界支线入口与支线 1~5 关地形生成，以及
 * 控制台作弊标记修复（新局默认干净，不再从花园档案快照）。
 * 全程只在内存生成关卡：不读写任何存档文件、不进入正常游戏流程、无需任何鼠标键盘输入；
 * 跑完打印 PASS/FAIL 后直接退出进程。
 *
 * 启动：java -Dverify.warside=1 -jar xxx.jar > log.txt 2>&1
 * 输出逐行带 [VERIFY] 前缀（全 ASCII，规避控制台编码问题），最后一行为 VERIFY RESULT: PASS/FAIL。
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.noosa.Scene;

import java.util.HashSet;

public class WarSideVerifyScene extends Scene {

	@Override
	public void create() {
		super.create();
		Thread t = new Thread(new Runnable() {
			@Override
			public void run() {
				int fails = 0;
				try {
					fails = verify();
				} catch (Throwable e) {
					log("VERIFY EXCEPTION: " + e);
					e.printStackTrace(System.out);
					fails++;
				}
				log("VERIFY RESULT: " + (fails == 0 ? "PASS" : "FAIL(" + fails + ")"));
				System.exit(fails == 0 ? 0 : 1);
			}
		}, "war-side-verify");
		t.setDaemon(true);
		t.start();
	}

	private static void log(String s) {
		System.out.println("[VERIFY] " + s);
	}

	private int verify() {

		Actor.fixTime();

		// ---------- 1. 挑一个命中战火世界的种子并生成第19层（branch 0） ----------
		Level main19 = null;
		int attempt = 0;
		for (; attempt < 24; attempt++) {
			Dungeon.hero = null;
			Dungeon.daily = Dungeon.dailyReplay = false;
			GamesInProgress.selectedClass = HeroClass.ROGUE;
			GamesInProgress.curSlot = 8;            // 仅内存级验证，不读写存档文件
			Dungeon.initSeed();
			Dungeon.init();
			if (attempt == 0) {
				//控制台修复验证：新局初始化后作弊标记必须为 false（不再从花园档案快照）
				if (Dungeon.consoleCheated) {
					log("FAIL: new run consoleCheated=true (expected false)");
				} else {
					log("PASS: new run consoleCheated=false");
				}
			}
			if (!Dungeon.flowerWarCity()) {
				continue;                            // 未命中战火世界，换种子重试（对应 V9 的对照面）
			}
			Dungeon.depth = 19;
			Dungeon.branch = 0;
			main19 = Dungeon.newLevel();
			if (main19 instanceof WarWorldLevel) {
				break;
			}
		}
		int fails = 0;
		if (!(main19 instanceof WarWorldLevel)) {
			log("FAIL: no war-world 19F generated in 24 attempts");
			return 1;
		}
		log("PASS: 19F is WarWorldLevel (attempt " + (attempt + 1) + ") tiles=" + main19.tilesTex());

		// ---------- 2. 第19层：支线入口 + 原下楼楼梯 + 残骸环 ----------
		LevelTransition side = null;
		LevelTransition mainExit = null;
		for (LevelTransition tr : main19.transitions) {
			if (tr.type == LevelTransition.Type.BRANCH_EXIT && tr.destBranch == WarSideLevel.BRANCH) {
				side = tr;
			} else if (tr.type == LevelTransition.Type.REGULAR_EXIT && tr.destDepth == 20) {
				mainExit = tr;
			}
		}
		if (side == null) {
			log("FAIL: 19F side entrance (BRANCH_EXIT -> branch 3) missing");
			fails++;
		} else {
			log("PASS: 19F side entrance cell=" + side.cell()
					+ " map=" + main19.map[side.cell()] + " (EXIT=" + Terrain.EXIT + ")");
			int w = main19.width(), h = main19.height();
			int cx = side.cell() % w, cy = side.cell() / w;
			int deco = 0;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					if (dx == 0 && dy == 0) continue;
					int x = cx + dx, y = cy + dy;
					if (x < 0 || x >= w || y < 0 || y >= h) continue;
					if (main19.map[x + y * w] == Terrain.EMPTY_DECO) deco++;
				}
			}
			if (deco > 0) {
				log("PASS: 19F side entrance debris ring count=" + deco);
			} else {
				log("WARN: 19F side entrance debris ring empty (no passable floor around)");
			}
		}
		if (mainExit == null) {
			log("FAIL: 19F main exit to 20F missing");
			fails++;
		} else {
			log("PASS: 19F main exit to 20F exists cell=" + mainExit.cell());
		}

		// ---------- 3. 支线第1~4关（branch 3~6, depth 19） ----------
		for (int b = WarSideLevel.BRANCH; b < WarSideLevel.BOSS_BRANCH; b++) {
			Dungeon.depth = WarSideLevel.EFFECTIVE_DEPTH;
			Dungeon.branch = b;
			Level lv = Dungeon.newLevel();
			int stage = b - WarSideLevel.BRANCH + 1;
			log("STAGE " + stage + " class=" + lv.getClass().getSimpleName() + " tiles=" + lv.tilesTex());

			if (!(lv instanceof WarSideLevel)) {
				log("FAIL: stage " + stage + " is not WarSideLevel");
				fails++;
				continue;
			}
			if (!lv.tilesTex().equals(Assets.Environment.TILES_WAR)) {
				log("FAIL: stage " + stage + " tiles not war");
				fails++;
			}

			//上楼楼梯
			LevelTransition up = findTransitionOn(lv, Terrain.ENTRANCE, Terrain.ENTRANCE_SP);
			LevelTransition down = findTransitionOn(lv, Terrain.EXIT);
			if (stage == 1) {
				if (!checkDest(up, "stage" + stage + " up", 19, 0, LevelTransition.Type.BRANCH_EXIT)) fails++;
			} else {
				if (!checkDest(up, "stage" + stage + " up", 19, b - 1, LevelTransition.Type.REGULAR_EXIT)) fails++;
			}
			//下楼楼梯
			if (stage < WarSideLevel.LAST_STAGE) {
				if (!checkDest(down, "stage" + stage + " down", 19, b + 1, LevelTransition.Type.REGULAR_ENTRANCE)) fails++;
			} else {
				if (!checkDest(down, "stage" + stage + " down", WarSideLevel.BOSS_DEPTH, WarSideLevel.BOSS_BRANCH, LevelTransition.Type.REGULAR_ENTRANCE)) fails++;
			}

			//怪物：必须来自第19层战火池，不得出现下水道怪
			HashSet<String> names = new HashSet<>();
			for (Mob m : lv.mobs) {
				names.add(m.getClass().getSimpleName());
			}
			log("STAGE " + stage + " mobCount=" + lv.mobs.size() + " mobLimit=" + lv.mobLimit() + " mobs=" + names);
			if (lv.mobs.isEmpty()) {
				log("FAIL: stage " + stage + " has no mobs");
				fails++;
			}
			for (String n : names) {
				if (n.equals("Rat") || n.equals("Gnoll") || n.equals("Crab") || n.equals("Snake")
						|| n.equals("Sewer Crab") || n.equals("Frogcat") || n.equals("Guard")) {
					log("FAIL: stage " + stage + " sewer mob leaked: " + n);
					fails++;
				}
			}
		}

		// ---------- 4. 第5关 BOSS 骨架（branch 7, depth 5） ----------
		Dungeon.depth = WarSideLevel.BOSS_DEPTH;
		Dungeon.branch = WarSideLevel.BOSS_BRANCH;
		Level boss = Dungeon.newLevel();
		log("STAGE 5 class=" + boss.getClass().getSimpleName() + " tiles=" + boss.tilesTex()
				+ " size=" + boss.width() + "x" + boss.height());
		if (!(boss instanceof WarSideBossLevel)) {
			log("FAIL: stage 5 is not WarSideBossLevel");
			fails++;
		}
		if (!checkDest(findTransitionOn(boss, Terrain.ENTRANCE, Terrain.ENTRANCE_SP),
				"stage5 up", WarSideLevel.EFFECTIVE_DEPTH, WarSideLevel.BOSS_BRANCH - 1, LevelTransition.Type.REGULAR_EXIT)) {
			fails++;
		}
		if (!boss.mobs.isEmpty()) {
			log("FAIL: stage 5 should be empty arena, mobs=" + boss.mobs.size());
			fails++;
		} else {
			log("PASS: stage 5 empty arena (no mobs)");
		}

		return fails;
	}

	/** 在指定地形格上找过渡（与 WarSideLevel 自身定位逻辑一致） */
	private static LevelTransition findTransitionOn(Level lv, int... terrains) {
		for (LevelTransition t : lv.transitions) {
			int c = t.cell();
			if (c >= 0 && c < lv.length()) {
				for (int ter : terrains) {
					if (lv.map[c] == ter) {
						return t;
					}
				}
			}
		}
		return null;
	}

	private static boolean checkDest(LevelTransition t, String label, int depth, int branch, LevelTransition.Type destType) {
		if (t == null) {
			log("FAIL: " + label + " transition missing");
			return false;
		}
		boolean ok = t.destDepth == depth && t.destBranch == branch && t.destType == destType;
		if (ok) {
			log("PASS: " + label + " -> (" + t.destDepth + "," + t.destBranch + "," + t.destType + ")");
		} else {
			log("FAIL: " + label + " expected (" + depth + "," + branch + "," + destType + ") but got ("
					+ t.destDepth + "," + t.destBranch + "," + t.destType + ")");
		}
		return ok;
	}
}

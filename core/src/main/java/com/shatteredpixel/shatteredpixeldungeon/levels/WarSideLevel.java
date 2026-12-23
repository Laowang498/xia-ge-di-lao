/*
 * 战火世界支线副本——普通关（第1~4关）。
 *
 * 入口：主线战火世界命中时的第19层，额外刷出的"残骸楼梯"（WarWorldLevel.addWarSideEntrance）。
 * 本类沿用战火世界外观（tiles_war / WAR 音乐 / 战火房间过滤），仅作为支线推进用的普通楼层。
 *
 * 关卡编码：第1~4关 = (depth 19, branch 3~6)；第5关（BOSS关）= (depth 20, branch 7)。
 * 与围攻事件（branch 2 / depth 9）同惯例：depth 记"主线第几层"，branch 记"第几条支路"。
 *
 * ★depth 必须填 19（主线等效层），不能按"关卡序号 1~4"填：
 *   全项目的生成参数都把 Dungeon.depth 当"章节区号"用——StandardRoom/EntranceRoom/ExitRoom/
 *   ConnectionRoom 的 chances[depth] 房间池、Generator 的 depth/5 装备阶数、TrapsRoom 的陷阱池、
 *   Dungeon.labRoomNeeded() 的炼金房、CityPainter/RegularPainter 的装饰与暗门概率、第19层精英变体怪等。
 *   填 1~4 会让整套生成退回第一区（下水道）档位：入口房/普通房变管道房与水池房、掉落退回 tier 0、
 *   支线里还会刷出炼金房与新手教程页。
 *
 * 过渡（全部显式写死：默认构造按 Dungeon.depth±1 算，depth=19 下会指到主线 20/18 层）：
 *   - 第1关：上楼 BRANCH_ENTRANCE → (19, 0, BRANCH_EXIT)，回到第19层残骸楼梯；
 *   - 第2~4关：上楼 REGULAR_ENTRANCE → (19, branch-1, REGULAR_EXIT)，回到上一关；
 *   - 第1~3关：下楼 REGULAR_EXIT → (19, branch+1, REGULAR_ENTRANCE)，推进到下一关；
 *   - 第4关：下楼 REGULAR_EXIT → (20, 7, REGULAR_ENTRANCE)，进入第5关（BOSS关）。
 *
 * 出怪：复用主线第19层（战火世界）的怪物池与权重，见 MobSpawner.getMobRotation 内的 WarSideLevel 钩子。
 */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.Random;

public class WarSideLevel extends WarWorldLevel {

	/** 支线第1关的分支编号；第1~4关 = branch 3~6 */
	public static final int BRANCH = 3;

	/** 普通关的关数（第1~4关）；第5关为 BOSS 关 */
	public static final int LAST_STAGE = 4;

	/** 第5关（BOSS关）的分支编号 = 7 */
	public static final int BOSS_BRANCH = BRANCH + LAST_STAGE;

	/** 第5关（BOSS关）的 depth：取 20，让 Dungeon.bossLevel() 成立；通关后中央楼梯通往主线第21层 */
	public static final int BOSS_DEPTH = 20;

	/** 支线普通关的 depth = 主线等效层（战火世界第19层） */
	public static final int EFFECTIVE_DEPTH = 19;

	/** 返回主线时对应的楼层（战火世界第19层） */
	public static final int MAIN_WAR_DEPTH = 19;

	/** 本关序号：1~4 */
	private int stage() {
		return Dungeon.branch - BRANCH + 1;
	}

	/** 玩家当前所在的战火支线关数（1~5，5 为 BOSS 关）；不在支线时返回 0。 */
	public static int currentStage() {
		if (Dungeon.level instanceof WarSideLevel) {
			return Dungeon.branch - BRANCH + 1;
		}
		if (Dungeon.level instanceof WarSideBossLevel) {
			return LAST_STAGE + 1;
		}
		return 0;
	}

	@Override
	protected boolean build() {
		//旧档迁移：改编码前生成的旧关卡存档里，楼梯的 destDepth 还是"1~4"这套旧坐标，
		//玩家在旧档里继续往下走会按旧坐标生成出 depth=2/3/4 的支线层（房间池/掉落退回下水道档位）。
		//关卡号只认 branch，这里把 depth 归一到等效层，保证旧档里继续推进也走战火世界档位。
		if (Dungeon.depth != EFFECTIVE_DEPTH) {
			Dungeon.depth = EFFECTIVE_DEPTH;
		}

		if (!super.build()) {
			return false;
		}

		int stage = stage();

		//上楼楼梯：第1关回主线第19层残骸楼梯；第2~4关回上一关
		LevelTransition up = findUpTransition();
		if (up != null) {
			if (stage == 1) {
				up.type = LevelTransition.Type.BRANCH_ENTRANCE;
				up.destDepth = MAIN_WAR_DEPTH;
				up.destBranch = 0;
				up.destType = LevelTransition.Type.BRANCH_EXIT;
			} else {
				up.type = LevelTransition.Type.REGULAR_ENTRANCE;
				up.destDepth = EFFECTIVE_DEPTH;
				up.destBranch = Dungeon.branch - 1;
				up.destType = LevelTransition.Type.REGULAR_EXIT;
			}
		}

		//下楼楼梯：第1~3关推进到下一关；第4关进入第5关 Boss 骨架
		LevelTransition down = findDownTransition();
		if (down != null) {
			down.type = LevelTransition.Type.REGULAR_EXIT;
			down.destType = LevelTransition.Type.REGULAR_ENTRANCE;
			if (stage < LAST_STAGE) {
				down.destDepth = EFFECTIVE_DEPTH;
				down.destBranch = Dungeon.branch + 1;
			} else {
				down.destDepth = BOSS_DEPTH;
				down.destBranch = BOSS_BRANCH;
			}
		}

		return true;
	}

	/** 定位上楼楼梯（ENTRANCE/ENTRANCE_SP 所在格的过渡）；找不到时退回任意入口型过渡 */
	private LevelTransition findUpTransition() {
		for (LevelTransition t : transitions) {
			int c = t.cell();
			if (c >= 0 && c < length()
					&& (map[c] == Terrain.ENTRANCE || map[c] == Terrain.ENTRANCE_SP)) {
				return t;
			}
		}
		return getTransition(null);
	}

	/** 定位下楼楼梯（EXIT 所在格的过渡） */
	private LevelTransition findDownTransition() {
		for (LevelTransition t : transitions) {
			int c = t.cell();
			if (c >= 0 && c < length() && map[c] == Terrain.EXIT) {
				return t;
			}
		}
		return null;
	}

	/**
	 * 出怪上限：按主线第19层的等效公式。
	 * 本类 depth 已是19，RegularLevel 的公式本可算出同样结果；这里仍写死一份，
	 * 避免以后有人改动本类的 depth 编码时刷怪量跟着变形。
	 */
	@Override
	public int mobLimit() {
		int mobs = 3 + EFFECTIVE_DEPTH % 5 + Random.Int(3);
		if (largeLevel()) {
			mobs = (int) Math.ceil(mobs * 1.33f);
		}
		return mobs;
	}
}

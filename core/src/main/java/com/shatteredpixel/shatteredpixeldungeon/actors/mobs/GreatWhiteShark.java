/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大白鲨：巨型食人鱼（Piranha）的稀有变种。
 *   - 双倍血量、125% 伤害，其余特性沿用食人鱼（只能在水里、离水即死、免疫）；
 *   - 水下潜行时只露出背鳍（idle/run 帧），攻击时竖直跃出水面啃咬；
 *   - 可跳跃到 3 格以内的水域（中间隔 1~2 格陆地，不穿墙/门/生物）；
 *   - 必定掉落 1 个大白鲨之牙 + 3 个神秘的肉。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.GreatWhiteSharkTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GreatWhiteSharkSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Random;

public class GreatWhiteShark extends Piranha {

	/** 跳跃最大距离（切比雪夫距离） */
	public static final int JUMP_RANGE = 3;

	/** 本回合是否刚执行过跳跃（用于跳过 moveSprite 的普通移动动画） */
	private boolean jumpedThisTurn = false;

	{
		spriteClass = GreatWhiteSharkSprite.class;

		// 固定掉落，不使用默认 loot 流程
		loot = null;
		lootChance = 0f;
	}

	public GreatWhiteShark() {
		super();
		// 双倍血量
		HP = HT = 2 * (10 + Dungeon.depth * 5);
	}

	@Override
	protected boolean act() {
		// 每回合开始时清掉上一回合的跳跃标记（防止异常路径残留导致移动动画丢失）
		jumpedThisTurn = false;
		return super.act();
	}

	@Override
	protected boolean moveSprite(int from, int to) {
		if (jumpedThisTurn) {
			// 跳跃动画已由 sprite.jump 播放，跳过普通 move/place，避免补间被覆盖
			jumpedThisTurn = false;
			return true;
		}
		return super.moveSprite(from, to);
	}

	@Override
	public int damageRoll() {
		// 25% 额外攻击力
		return Math.round(super.damageRoll() * 1.25f);
	}

	/** 是否可以从当前位置跳向目标（Piranha 状态类用于判断是否继续保持追击）。 */
	public boolean canJumpToward(int target) {
		return findJumpCell(target) != -1;
	}

	@Override
	protected boolean getCloser(int target) {
		if (rooted) {
			return false;
		}

		// 先按正常水域寻路
		int step = Dungeon.findStep(this, target, BArray.and(Dungeon.level.water, Dungeon.level.passable, null), fieldOfView, true);
		if (step != -1) {
			move(step);
			return true;
		}

		// 无法游过去时尝试跳跃
		return tryJump(target, false);
	}

	@Override
	protected boolean getFurther(int target) {
		if (rooted) {
			return false;
		}
		int step = Dungeon.flee(this, target, BArray.and(Dungeon.level.water, Dungeon.level.passable, null), fieldOfView, true);
		if (step != -1) {
			move(step);
			return true;
		}
		return tryJump(target, true);
	}

	/**
	 * 执行一次跳跃。整体包 try/catch：万一建精灵/补间/水花特效抛异常，
	 * 也不会让 Actor.process 把本回合当作失败而进入异常自旋（对照绿蟑螂分裂的防御写法）。
	 */
	private boolean tryJump(int target, boolean flee) {
		int jump = findJumpCell(target, flee);
		if (jump == -1) {
			return false;
		}
		try {
			int from = pos;
			if (sprite != null) {
				sprite.jump(from, jump, 1.6f, 0.25f, null);
			}
			pos = jump;
			Dungeon.level.occupyCell(this);
			Dungeon.observe();
			Sample.INSTANCE.play(Assets.Sounds.WATER, 0.6f);
			GameScene.ripple(jump);
			jumpedThisTurn = true;
			return true;
		} catch (Exception e) {
			com.watabou.noosa.Game.reportException(e);
			return false;
		}
	}

	/**
	 * 找跳跃落点：8 方向直线、距离 2~3 的水格；
	 * 中间格必须可通行且不是门/墙/生物；落点必须没有生物。
	 * 追击时选离目标更近的，逃跑时选更远的。
	 */
	private int findJumpCell(int target) {
		return findJumpCell(target, false);
	}

	private int findJumpCell(int target, boolean flee) {
		int w = Dungeon.level.width();
		int cx = pos % w;
		int cy = pos / w;
		int curDist = Dungeon.level.distance(pos, target);
		int best = -1;
		int bestDist = flee ? curDist : curDist;

		for (int dy = -JUMP_RANGE; dy <= JUMP_RANGE; dy++) {
			for (int dx = -JUMP_RANGE; dx <= JUMP_RANGE; dx++) {
				int d = Math.max(Math.abs(dx), Math.abs(dy));
				if (d < 2 || d > JUMP_RANGE) continue;
				// 只允许 8 方向直线
				if (dx != 0 && dy != 0 && Math.abs(dx) != Math.abs(dy)) continue;

				int nx = cx + dx;
				int ny = cy + dy;
				if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) continue;
				int cell = ny * w + nx;
				if (!Dungeon.level.insideMap(cell)) continue;
				if (!Dungeon.level.water[cell] || !Dungeon.level.passable[cell]) continue;
				if (Actor.findChar(cell) != null) continue;

				// 中间格检查：不能穿墙/门/生物
				boolean clear = true;
				int sx = Integer.signum(dx);
				int sy = Integer.signum(dy);
				for (int s = 1; s < d; s++) {
					int ic = (cy + sy * s) * w + (cx + sx * s);
					if (!Dungeon.level.insideMap(ic) || !Dungeon.level.passable[ic]) {
						clear = false;
						break;
					}
					int t = Dungeon.level.map[ic];
					if (t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.LOCKED_DOOR
							|| t == Terrain.SECRET_DOOR || t == Terrain.CRYSTAL_DOOR) {
						clear = false;
						break;
					}
					if (Actor.findChar(ic) != null) {
						clear = false;
						break;
					}
				}
				if (!clear) continue;

				int nd = Dungeon.level.distance(cell, target);
				if (flee) {
					if (nd > bestDist) {
						bestDist = nd;
						best = cell;
					}
				} else {
					if (nd < bestDist) {
						bestDist = nd;
						best = cell;
					}
				}
			}
		}
		return best;
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		if (Dungeon.level != null) {
			// 必定掉落：1 大白鲨之牙 + 3 神秘的肉
			Dungeon.level.drop(new GreatWhiteSharkTooth(), pos).sprite.drop();
			for (int i = 0; i < 3; i++) {
				Dungeon.level.drop(new MysteryMeat(), pos).sprite.drop();
			}
		}
	}

	@Override
	public float spawningWeight() {
		return 0;
	}
}

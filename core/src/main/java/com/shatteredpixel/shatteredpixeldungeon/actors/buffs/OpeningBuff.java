/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 破绽（决斗家天赋「破绽打击」/ 剑姬的遗物 / 剑术大师公平决斗）：
 * - 挂在敌怪身上的负面 BUFF，记录破绽方向（0~7，相对敌怪，支持多方向掩码）与剩余回合数
 * - 每回合递减，清零自动移除
 * - 生效期间在敌怪朝破绽的每一侧实时显示线性光条（OpeningGlow，随精灵跟随）
 * - 公平决斗（剑术大师）一次显八方向破绽，逐个击破
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.OpeningGlow;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class OpeningBuff extends Buff {

	//破绽默认持续回合数（技能搜索揭露）
	public static final int SEARCH_DURATION = 10;
	//遗物自动揭露持续回合数
	public static final int RELIC_DURATION = 5;
	//公平决斗八方向破绽持续回合数
	public static final int DUEL_DURATION = 9;

	//8 方向向量：0=N, 1=NE, 2=E, 3=SE, 4=S, 5=SW, 6=W, 7=NW（x 向右/y 向下）
	public static final int[][] DIRV = {
			{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}
	};

	//方向掩码（支持多方向破绽：公平决斗八方向）
	private boolean[] dirs = new boolean[8];
	//剩余回合数
	public int left = 0;

	//实时光条（每个方向一条；scene 不存在时暂不创建，act 中兜底重建）
	private final ArrayList<OpeningGlow> glows = new ArrayList<>();

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public boolean act() {
		//实时光条丢失时兜底重建（读档/场景切换后 fx 未能创建的情况）
		if (glows.isEmpty()) {
			startGlows();
		}

		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	/** 施加单方向破绽：turns 回合后消失，dir 为相对敌怪的方向。 */
	public void set(int turns, int dir) {
		left = turns;
		for (int i = 0; i < 8; i++) {
			dirs[i] = (i == dir);
		}
		startGlows();
	}

	/** 施加八方向破绽（剑术大师公平决斗）。 */
	public void setAll(int turns) {
		left = turns;
		for (int i = 0; i < 8; i++) {
			dirs[i] = true;
		}
		startGlows();
	}

	/** 指定方向是否有破绽 */
	public boolean hasDir(int dir) {
		return dir >= 0 && dir < 8 && dirs[dir];
	}

	/** 剩余破绽方向数 */
	public int remaining() {
		int n = 0;
		for (boolean dir : dirs) {
			if (dir) n++;
		}
		return n;
	}

	/**
	 * 击破指定方向的破绽。
	 * 返回击破后剩余方向数（0 表示全部击破，此时 buff 自动移除）。
	 */
	public int breakDir(int dir) {
		if (dir >= 0 && dir < 8) {
			dirs[dir] = false;
		}
		int n = remaining();
		if (n <= 0) {
			detach();
		} else {
			startGlows();
		}
		return n;
	}

	/** 随机选取未被地形阻挡的方向（如上下是墙则只刷前后）；全部被阻挡时退回任意方向。 */
	public static int randomDirection(Char ch) {
		if (ch != null && Dungeon.level != null) {
			ArrayList<Integer> open = new ArrayList<>();
			//必须按坐标校验：ch.pos + dx + dy*width 在左右贴边时会环绕到邻行的错误格，
			//导致把"被墙挡住的方向"误判为可破绽方向
			int w = Dungeon.level.width(), h = Dungeon.level.height();
			int sx = ch.pos % w, sy = ch.pos / w;
			for (int i = 0; i < 8; i++) {
				int nx = sx + DIRV[i][0], ny = sy + DIRV[i][1];
				if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
				int cell = ny * w + nx;
				if (!Dungeon.level.solid[cell]) {
					open.add(i);
				}
			}
			if (!open.isEmpty()) return open.get(Random.Int(open.size()));
		}
		return Random.Int(8);
	}

	/**
	 * 剑姬的遗物专用：随机选取「可通行且有空格」的相邻方向。
	 * 英雄本人所在格视为可用（可直接从该侧攻击）；目标自身不参与选取。
	 * 无任何合法方向时返回 -1（本次不揭露该敌人）。
	 */
	public static int randomRelicDirection(Char ch) {
		if (ch != null && Dungeon.level != null) {
			ArrayList<Integer> open = new ArrayList<>();
			int w = Dungeon.level.width(), h = Dungeon.level.height();
			int sx = ch.pos % w, sy = ch.pos / w;
			for (int i = 0; i < 8; i++) {
				int nx = sx + DIRV[i][0], ny = sy + DIRV[i][1];
				if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
				int cell = ny * w + nx;
				//必须可通行（排除墙/岩浆/深坑等不可站立地形）
				if (!Dungeon.level.passable[cell]) continue;
				//必须有空格：除目标自身与英雄本人外，不允许其他单位占据
				Char occupant = Actor.findChar(cell);
				if (occupant != null && occupant != ch && occupant != Dungeon.hero) continue;
				open.add(i);
			}
			if (!open.isEmpty()) return open.get(Random.Int(open.size()));
		}
		return -1;
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			startGlows();
		} else {
			stopGlows();
		}
	}

	@Override
	public void detach() {
		stopGlows();
		super.detach();
	}

	private void startGlows() {
		stopGlows();
		if (target != null && target.isAlive() && target.sprite != null) {
			for (int i = 0; i < 8; i++) {
				if (!dirs[i]) continue;
				OpeningGlow g = new OpeningGlow(target, i);
				GameScene.effect(g);
				//scene 不存在时 effect() 不会挂载，此时丢弃引用，待 act 兜底重建
				if (g.parent != null) glows.add(g);
			}
		}
	}

	private void stopGlows() {
		for (OpeningGlow g : glows) {
			if (g != null) g.killAndErase();
		}
		glows.clear();
	}

	@Override
	public int icon() {
		return BuffIndicator.OPENING;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.15f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (left / (float) Math.max(1, SEARCH_DURATION)));
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String desc() {
		int n = remaining();
		if (n > 1) {
			return "目标暴露了 " + n + " 处破绽（剩余 " + left + " 回合），从对应方向攻击可将其击破。";
		}
		return "目标暴露了破绽（剩余 " + left + " 回合），从对应方向攻击可将其击破。";
	}

	private static final String LEFT   = "left";
	private static final String DIRMASK = "dirmask";
	private static final String DIRECTION = "direction"; //旧存档兼容

	private int dirMask() {
		int mask = 0;
		for (int i = 0; i < 8; i++) {
			if (dirs[i]) mask |= (1 << i);
		}
		return mask;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		bundle.put(DIRMASK, dirMask());
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
		int mask = bundle.getInt(DIRMASK);
		if (mask == 0) {
			//旧存档兼容：仅有单方向 direction 字段
			int dir = bundle.getInt(DIRECTION);
			if (dir >= 0 && dir < 8) dirs[dir] = true;
		} else {
			for (int i = 0; i < 8; i++) {
				dirs[i] = (mask & (1 << i)) != 0;
			}
		}
	}
}

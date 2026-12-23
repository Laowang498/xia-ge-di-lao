package com.shatteredpixel.shatteredpixeldungeon.mechanics;

import java.util.LinkedHashSet;
import java.util.Set;

/** 黄昏三连斩的格子与剑锋轨迹。纯几何计算，伤害和表现共用同一个选点。 */
public final class AatroxSlashGeometry {

	public final int stage, source, target, width;
	public final Set<Integer> cells = new LinkedHashSet<>();
	public final Set<Integer> critCells = new LinkedHashSet<>();
	private final int height;

	public AatroxSlashGeometry(int stage, int source, int target, int width, int height) {
		this.stage = stage;
		this.source = source;
		this.target = target;
		this.width = width;
		this.height = height;
		int x = source % width, y = source / width;
		int tx = target % width, ty = target / width;
		int dx = Integer.signum(tx - x), dy = Integer.signum(ty - y);
		if (stage == 1) {
			//有限 Bresenham 线段；Ballistica.path 还包含目标之后直到地图边缘的格子。
			int ax = Math.abs(tx - x), ay = Math.abs(ty - y), err = ax - ay;
			while (x != tx || y != ty) {
				int e = 2 * err;
				if (e > -ay) { err -= ay; x += dx; }
				if (e < ax) { err += ax; y += dy; }
				add(x, y, x == tx && y == ty);
			}
		} else if (stage == 2) {
			for (int k = -1; k <= 1; k++) {
				add(x + dx - dy * k, y + dy + dx * k, false);
				//以实际选中格为暴击排中心，不把 (2,1) 等选点偷偷吸附成 (2,2)。
				add(tx - dy * k, ty + dx * k, true);
			}
		} else if (stage == 3) {
			for (int oy = -1; oy <= 1; oy++) {
				for (int ox = -1; ox <= 1; ox++) {
					add(tx + ox, ty + oy, ox == 0 && oy == 0);
				}
			}
		}
	}

	private void add(int x, int y, boolean crit) {
		if (x < 0 || x >= width || y < 0 || y >= height) return;
		int cell = y * width + x;
		if (cell == source) return;
		cells.add(cell);
		if (crit) critCells.add(cell);
	}

	/** 以实际格子计算扫过时刻；地图边缘裁掉侧格后，其余格子的时序不能前移。 */
	public float impactProgress(int cell) {
		if (stage != 2) return .65f;
		int dx = Integer.signum(target % width - source % width);
		int dy = Integer.signum(target / width - source / width);
		float k = ((cell % width - target % width) * -dy
				+ (cell / width - target / width) * dx) / (float) (dx * dx + dy * dy);
		return .25f + .225f * (k + 1);
	}

	/** 屏幕坐标，y 向下。剑柄端与剑尖分别锚定，禁止围绕整张图集中心旋转。 */
	public static final class Pose {
		public final float gripX, gripY, tipX, tipY, angle, length;
		Pose(float gx, float gy, float tx, float ty) {
			gripX = gx; gripY = gy; tipX = tx; tipY = ty;
			angle = (float) Math.toDegrees(Math.atan2(ty - gy, tx - gx));
			length = (float) Math.hypot(tx - gx, ty - gy);
		}
	}

	public Pose pose(float progress, float tileSize) {
		float gx = (source % width + .5f) * tileSize;
		float gy = (source / width + .5f) * tileSize;
		float tx = (target % width + .5f) * tileSize;
		float ty = (target / width + .5f) * tileSize;
		if (stage == 1) {
			float t = ease(clamp((progress - .25f) / .4f));
			double a = Math.atan2(ty - gy, tx - gx) - Math.toRadians(155) * (1 - t);
			float radius = (float) Math.hypot(tx - gx, ty - gy);
			return new Pose(gx, gy, gx + (float) Math.cos(a) * radius,
					gy + (float) Math.sin(a) * radius);
		} else if (stage == 2) {
			float k = -1 + 2 * clamp((progress - .25f) / .45f);
			int dx = Integer.signum(target % width - source % width);
			int dy = Integer.signum(target / width - source / width);
			return new Pose(gx, gy, tx - dy * k * tileSize, ty + dx * k * tileSize);
		} else {
			//挥落后始终竖直插地，与目标在玩家哪个方向无关。
			float t = ease(clamp((progress - .35f) / .15f));
			if (progress < .5f) {
				return new Pose(lerp(gx, tx, t), lerp(gy - 8, ty - 56, t),
						lerp(gx - 16, tx, t), lerp(gy - 38, ty - 12, t));
			}
			float tipY = ty - 12 * (1 - ease(clamp((progress - .5f) / .15f)));
			return new Pose(tx, tipY - 44, tx, tipY);
		}
	}

	private static float clamp(float value) { return Math.max(0, Math.min(1, value)); }
	private static float ease(float t) { return 1 - (1 - t) * (1 - t); }
	private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
}

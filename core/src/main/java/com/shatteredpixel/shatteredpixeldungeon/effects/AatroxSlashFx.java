package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.AatroxSlashGeometry;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

import java.util.ArrayList;

/**
 * 黄昏三连斩：按命中地块驱动剑柄、剑锋和冲击波，避免整张 144px 图旋转造成偏移。
 * 复用原图集中未增亮的剑身；轨迹由引擎绘制，不再播放带矩形亮底的旧动画帧。
 * 标记先画、剑身后画，随动画按实际秒数淡出，不进入持久化的 TargetedCell 集合。
 */
public class AatroxSlashFx extends Group {

	private static final float TILE = DungeonTilemap.SIZE;
	//第二段第 1 号帧（从 0 起）：未旋转的 66×20 剑身，柄端(3,10)，剑尖(64,10)。
	private static final int SWORD_LEFT = 144 + 73, SWORD_TOP = 62;
	private static final float GRIP_X = 3, GRIP_Y = 10, BLADE_LENGTH = 61;
	private final AatroxSlashGeometry slash;
	private Image sword;
	private final ArrayList<ColorBlock> marks = new ArrayList<>();
	private final ColorBlock[] trail = new ColorBlock[32];
	private final ArrayList<ColorBlock> sparks = new ArrayList<>();
	private final float duration;
	private float elapsed;

	private AatroxSlashFx(AatroxSlashGeometry slash) {
		this.slash = slash;
		duration = slash.stage == 3 ? 1.25f : slash.stage == 2 ? .75f : .95f;
		for (int cell : slash.cells) {
			ColorBlock mark = new ColorBlock(TILE - 2, TILE - 2,
					slash.critCells.contains(cell) ? 0xFFFF3030 : 0xFFFF99CC);
			mark.x = cell % slash.width * TILE + 1;
			mark.y = cell / slash.width * TILE + 1;
			add(mark);
			marks.add(mark);
		}
		for (int i = 0; i < trail.length; i++) {
			trail[i] = line(i % 3 == 0 ? 0xFFFFF0C8 : 0xFFFF7848);
			add(trail[i]);
		}
		for (int ignored : slash.critCells) {
			for (int i = 0; i < 8; i++) {
				ColorBlock spark = line(i % 2 == 0 ? 0xFFFFD740 : 0xFFFFF0C8);
				add(spark);
				sparks.add(spark);
			}
		}
		//纹理尚未进入 TextureCache 时，裁剪构造器会对 null texture 解引用；
		//缺图时保留轨迹与命中标记，跳过剑身，避免特效崩溃渲染线程。
		try {
			sword = new Image(Assets.Sprites.AATROX_SLASH2, SWORD_LEFT, SWORD_TOP, 66, 20);
			sword.origin.set(GRIP_X, GRIP_Y);
			add(sword);
		} catch (Throwable t) {
			sword = null;
			Game.reportException(t);
		}
		render(0);
	}

	private static ColorBlock line(int color) {
		ColorBlock line = new ColorBlock(1, 1, color);
		line.origin.set(0, .5f);
		return line;
	}

	private static void segment(ColorBlock line, float x1, float y1, float x2, float y2,
			float thickness, float alpha) {
		line.x = x1;
		line.y = y1 - .5f;
		line.scale.set((float) Math.hypot(x2 - x1, y2 - y1), thickness);
		//noosa 的矩阵在屏幕 y 向下时正角顺时针，不应给 atan2 取负。
		line.angle = (float) Math.toDegrees(Math.atan2(y2 - y1, x2 - x1));
		line.alpha(alpha);
		line.visible = alpha > 0;
	}

	@Override
	public void update() {
		super.update();
		elapsed += Game.elapsed;
		if (elapsed >= duration) {
			killAndErase();
			destroy();
		} else {
			render(elapsed / duration);
		}
	}

	private void render(float p) {
		float fade = Math.min(1, (1 - p) / .25f);
		int markIndex = 0;
		for (int cell : slash.cells) {
			marks.get(markIndex++).alpha((slash.critCells.contains(cell) ? .3f : .16f) * fade);
		}
		AatroxSlashGeometry.Pose pose = slash.pose(p, TILE);
		if (sword != null) {
			sword.x = pose.gripX - GRIP_X;
			sword.y = pose.gripY - GRIP_Y;
			sword.scale.set(pose.length / BLADE_LENGTH, .7f);
			sword.angle = pose.angle;
			sword.alpha(fade);
		}

		float tx = (slash.target % slash.width + .5f) * TILE;
		float ty = (slash.target / slash.width + .5f) * TILE;
		for (int i = 0; i < trail.length; i++) {
			if (slash.stage == 3 && p >= .65f) {
				float t = Math.min(1, (p - .65f) / .3f);
				float radius = 4 + 20 * t;
				double a = i * Math.PI * 2 / trail.length, b = (i + 1) * Math.PI * 2 / trail.length;
				segment(trail[i], tx + (float) Math.cos(a) * radius, ty + (float) Math.sin(a) * radius,
						tx + (float) Math.cos(b) * radius, ty + (float) Math.sin(b) * radius, 1.2f, fade);
			} else {
				float start = slash.stage == 3 ? .35f : .25f;
				float end = slash.stage == 2 ? .7f : .65f;
				float until = Math.max(start, Math.min(end, p));
				float a = start + (until - start) * i / trail.length;
				float b = start + (until - start) * (i + 1) / trail.length;
				AatroxSlashGeometry.Pose from = slash.pose(a, TILE), to = slash.pose(b, TILE);
				segment(trail[i], from.tipX, from.tipY, to.tipX, to.tipY, 1.2f,
						p > start ? (.25f + .6f * i / trail.length) * fade : 0);
			}
		}
		int index = 0;
		for (int cell : slash.critCells) {
			float impact = slash.impactProgress(cell);
			float t = (p - impact) / .28f;
			float cx = (cell % slash.width + .5f) * TILE;
			float cy = (cell / slash.width + .5f) * TILE;
			for (int ray = 0; ray < 8; ray++) {
				double a = ray * Math.PI / 4;
				float radius = 2 + Math.max(0, t) * 8;
				segment(sparks.get(index++), cx + (float) Math.cos(a) * radius, cy + (float) Math.sin(a) * radius,
						cx + (float) Math.cos(a) * (radius + 3), cy + (float) Math.sin(a) * (radius + 3),
						1, t >= 0 && t <= 1 ? (1 - t) * fade : 0);
			}
		}
	}

	public static void show(Char ch, AatroxSlashGeometry slash) {
		if (ch == null || ch.sprite == null || ch.sprite.parent == null) return;
		ch.sprite.parent.add(new AatroxSlashFx(slash));
	}
}

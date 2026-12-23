package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkElemental;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.PointF;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.Callback;

/**
 * 地狱十八层新增精英/武器轻量占位程序特效：
 * - 死神镰刀周围一圈猩红/幽暗挥击环；
 * - 黑暗元素「深渊恐惧」血红眼睛闪现与画面污染晕染。
 */
public final class Hell18Vfx {

	private Hell18Vfx() {}

	private static GameScene currentGameScene() {
		return Game.scene() instanceof GameScene ? (GameScene) Game.scene() : null;
	}

	public static void reaperSweep(int cell, CharSprite caster) {
		GameScene scene = currentGameScene();
		if (scene == null || Dungeon.level == null || !Dungeon.level.heroFOV[cell]) return;
		Game.runOnRenderThread(() -> {
			if (scene == currentGameScene()) GameScene.effect(new ReaperSweep(cell, caster));
		});
	}

	private static final class ReaperSweep extends Group {
		private static final float DURATION = 0.44f;
		private final ColorBlock[] trail = new ColorBlock[28];
		private final ItemSprite blade = new ItemSprite(ItemSpriteSheet.WAR_SCYTHE);
		private final PointF center;
		private final CharSprite caster;
		private float elapsed;

		ReaperSweep(int cell, CharSprite caster) {
			center = DungeonTilemap.tileCenterToWorld(cell);
			this.caster = caster;
			for (int i = trail.length - 1; i >= 0; i--) {
				float weight = 1f - i / (float) trail.length;
				trail[i] = new ColorBlock(1 + 2 * weight, 2, 0xFFDF1236);
				trail[i].origin.set(trail[i].width / 2, 1);
				trail[i].alpha(weight * 0.9f);
				add(trail[i]);
			}
			blade.origin.set(blade.width / 2, blade.height / 2);
			add(blade);
			visible = false;
		}

		@Override public void update() {
			if (!visible && caster != null && caster.isMoving) return;
			visible = true;
			super.update();
			float turns = elapsed / DURATION;
			elapsed += Game.elapsed;
			if (turns > 1.35f) {
				killAndErase();
				return;
			}
			blade.visible = turns <= 1 || turns - Game.elapsed / DURATION < 1;
			orbit(blade, Math.min(1, turns), 0);
			for (int i = 0; i < trail.length; i++) {
				float t = turns - i / 80f;
				trail[i].visible = t >= 0 && t <= 1;
				if (trail[i].visible) orbit(trail[i], t, -45);
			}
		}

		private void orbit(com.watabou.noosa.Visual part, float t, float offset) {
			float angle = 360 * t - 90;
			double rad = Math.toRadians(angle);
			part.x = center.x + 18 * (float) Math.cos(rad) - part.origin.x;
			part.y = center.y + 18 * (float) Math.sin(rad) - part.origin.y;
			part.angle = angle + 45 + offset;
		}
	}

	/** 死神镰刀 360° 暗影绯红新月收割环（审核通过正式特效）。 */
	public static void scytheSweep(final int centerCell, final int color) {
		GameScene scene = currentGameScene();
		if (scene == null || Dungeon.level == null || !Dungeon.level.heroFOV[centerCell]) return;
		ShatteredPixelDungeon.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene sc = currentGameScene();
				if (sc == null || sc != scene) return;
				GameScene.effect(new ScytheRingFx(centerCell, color));
			}
		});
	}

	/** 幽默三连飞镖 [瞬斩] 打击特效（审核通过正式特效：青白残影疾冲 + 绯红十字爆裂 + 落点微光）。 */
	public static void swiftStrike(final int fromCell, final int toCell, final int[] hitCells) {
		GameScene scene = currentGameScene();
		if (scene == null || Dungeon.level == null) return;
		ShatteredPixelDungeon.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene sc = currentGameScene();
				if (sc == null || sc != scene) return;
				GameScene.effect(new SwiftStrikeFx(fromCell, toCell, hitCells));
			}
		});
	}

	private static final class ScytheRingFx extends Group {
		private static final float DURATION = 0.36f;
		private static final int SEGMENTS = 28;
		private final ColorBlock[] outer = new ColorBlock[SEGMENTS];
		private final ColorBlock[] mid = new ColorBlock[SEGMENTS];
		private final ColorBlock[] edge = new ColorBlock[SEGMENTS];
		private final ColorBlock glint = new ColorBlock(4, 4, 0xFFFFF0F0);
		private final PointF center;
		private final int baseColor;
		private float elapsed = 0f;

		ScytheRingFx(int cell, int color) {
			center = DungeonTilemap.tileCenterToWorld(cell);
			baseColor = color;
			for (int i = 0; i < SEGMENTS; i++) {
				outer[i] = new ColorBlock(5, 3, 0xFF5F0C18);
				outer[i].origin.set(2.5f, 1.5f);
				add(outer[i]);
				mid[i] = new ColorBlock(4, 2, baseColor);
				mid[i].origin.set(2f, 1f);
				add(mid[i]);
				edge[i] = new ColorBlock(3, 1, 0xFFFFD2D7);
				edge[i].origin.set(1.5f, 0.5f);
				add(edge[i]);
			}
			glint.origin.set(2f, 2f);
			add(glint);
		}

		@Override
		public void update() {
			super.update();
			elapsed += Game.elapsed;
			float p = elapsed / DURATION;
			if (p >= 1f) {
				killAndErase();
				return;
			}
			float radius = 18f + (p > 0.6f ? (p - 0.6f) * 8f : 0f);
			float headDeg = -90f + 360f * Math.min(1f, p * 1.45f);
			float spanDeg = Math.min(360f, 100f + 320f * p);
			float fade = p < 0.6f ? 1f : Math.max(0f, 1f - (p - 0.6f) / 0.4f);

			for (int i = 0; i < SEGMENTS; i++) {
				float frac = i / (float) SEGMENTS;
				float angDeg = headDeg - spanDeg * (1f - frac);
				double rad = Math.toRadians(angDeg);
				float x = center.x + (float) Math.cos(rad) * radius;
				float y = center.y + (float) Math.sin(rad) * radius;
				float segAlpha = fade * (0.25f + 0.75f * frac);

				outer[i].x = x - outer[i].origin.x;
				outer[i].y = y - outer[i].origin.y;
				outer[i].angle = angDeg + 90f;
				outer[i].alpha(segAlpha * 0.85f);

				mid[i].x = x - mid[i].origin.x;
				mid[i].y = y - mid[i].origin.y;
				mid[i].angle = angDeg + 90f;
				mid[i].alpha(segAlpha);

				edge[i].visible = frac > 0.72f || p > 0.65f;
				edge[i].x = x - edge[i].origin.x;
				edge[i].y = y - edge[i].origin.y;
				edge[i].angle = angDeg + 90f;
				edge[i].alpha(p > 0.65f ? fade * 0.65f : segAlpha);
			}
			double hRad = Math.toRadians(headDeg);
			glint.visible = p < 0.7f;
			glint.x = center.x + (float) Math.cos(hRad) * radius - glint.origin.x;
			glint.y = center.y + (float) Math.sin(hRad) * radius - glint.origin.y;
			glint.alpha(fade);
		}
	}

	private static final class SwiftStrikeFx extends Group {
		private static final float DURATION = 0.30f;
		private final ColorBlock cyanBeam;
		private final ColorBlock whiteCore;
		private final ColorBlock startGlow = new ColorBlock(10, 10, 0xAA64F0FF);
		private final ColorBlock endGlow = new ColorBlock(10, 10, 0xAA64EBFF);
		private final java.util.ArrayList<ColorBlock> crossMarks = new java.util.ArrayList<>();
		private float elapsed = 0f;

		SwiftStrikeFx(int fromCell, int toCell, int[] hitCells) {
			PointF p0 = DungeonTilemap.tileCenterToWorld(fromCell);
			PointF p1 = DungeonTilemap.tileCenterToWorld(toCell);
			float dx = p1.x - p0.x;
			float dy = p1.y - p0.y;
			float len = (float) Math.sqrt(dx * dx + dy * dy);
			float angle = (float) Math.toDegrees(Math.atan2(dy, dx));

			cyanBeam = new ColorBlock(Math.max(8f, len), 5f, 0xCC3CDCFF);
			cyanBeam.origin.set(0f, 2.5f);
			cyanBeam.x = p0.x;
			cyanBeam.y = p0.y - 2.5f;
			cyanBeam.angle = angle;
			add(cyanBeam);

			whiteCore = new ColorBlock(Math.max(8f, len), 2f, 0xFFFFFFFF);
			whiteCore.origin.set(0f, 1f);
			whiteCore.x = p0.x;
			whiteCore.y = p0.y - 1f;
			whiteCore.angle = angle;
			add(whiteCore);

			startGlow.origin.set(5f, 5f);
			startGlow.x = p0.x - 5f;
			startGlow.y = p0.y - 5f;
			add(startGlow);

			endGlow.origin.set(5f, 5f);
			endGlow.x = p1.x - 5f;
			endGlow.y = p1.y - 5f;
			add(endGlow);

			if (hitCells != null) {
				for (int hc : hitCells) {
					PointF cp = DungeonTilemap.tileCenterToWorld(hc);
					ColorBlock c1 = new ColorBlock(18f, 3f, 0xEEFF5A6E);
					c1.origin.set(9f, 1.5f);
					c1.x = cp.x - 9f;
					c1.y = cp.y - 1.5f;
					c1.angle = 45f;
					add(c1);
					crossMarks.add(c1);

					ColorBlock c2 = new ColorBlock(18f, 2f, 0xFFFFFFFF);
					c2.origin.set(9f, 1f);
					c2.x = cp.x - 9f;
					c2.y = cp.y - 1f;
					c2.angle = -45f;
					add(c2);
					crossMarks.add(c2);
				}
			}
		}

		@Override
		public void update() {
			super.update();
			elapsed += Game.elapsed;
			float p = elapsed / DURATION;
			if (p >= 1f) {
				killAndErase();
				return;
			}
			float beamAlpha = p < 0.35f ? 1f : Math.max(0f, 1f - (p - 0.35f) / 0.65f);
			cyanBeam.alpha(beamAlpha * 0.9f);
			whiteCore.alpha(beamAlpha);
			startGlow.alpha(Math.max(0f, 1f - p * 2.2f));
			endGlow.alpha(p < 0.3f ? p / 0.3f : Math.max(0f, 1f - (p - 0.3f) / 0.7f));
			float crossAlpha = p < 0.15f ? p / 0.15f : Math.max(0f, 1f - (p - 0.15f) / 0.85f);
			for (ColorBlock cb : crossMarks) {
				cb.alpha(crossAlpha);
			}
		}
	}

	/** 黑暗元素「深渊恐惧」：屏幕中央闪现血红双目占位覆盖。 */
	public static void showAbyssEyes() {
		if (currentGameScene() == null) return;
		ShatteredPixelDungeon.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene sc = currentGameScene();
				if (sc == null || PixelScene.uiCamera == null) return;
				Group layer = new Group();
				float sw = PixelScene.uiCamera.width;
				float sh = PixelScene.uiCamera.height;

				java.util.ArrayList<ColorBlock> blocks = new java.util.ArrayList<>();

				ColorBlock tint = new ColorBlock(sw, sh, 0x99300008);
				tint.x = 0;
				tint.y = 0;
				tint.camera = PixelScene.uiCamera;
				layer.add(tint);
				blocks.add(tint);

				float eyeW = Math.max(20f, sw * 0.14f);
				float eyeH = Math.max(10f, sh * 0.045f);
				float cy = sh * 0.42f;
				float gap = eyeW * 0.7f;

				for (int side : new int[]{-1, 1}) {
					float ex = sw * 0.5f + side * (gap * 0.5f + eyeW * 0.5f) - eyeW * 0.5f;
					ColorBlock outer = new ColorBlock(eyeW, eyeH, 0xFFFF1818);
					outer.x = ex;
					outer.y = cy;
					outer.camera = PixelScene.uiCamera;
					layer.add(outer);
					blocks.add(outer);

					ColorBlock pupil = new ColorBlock(eyeW * 0.22f, eyeH * 0.9f, 0xFF100000);
					pupil.x = ex + eyeW * 0.39f;
					pupil.y = cy + eyeH * 0.05f;
					pupil.camera = PixelScene.uiCamera;
					layer.add(pupil);
					blocks.add(pupil);
				}

				sc.add(new FadeGroup(layer, blocks, 0.95f));
			}
		});
	}

	/** 黑暗元素接近时的轻微画面污染暗闪（强度随距离衰减）。 */
	public static void pulsePollution(final float strength) {
		if (strength <= 0.02f || currentGameScene() == null) return;
		final float clamped = Math.min(0.45f, strength);
		final int alpha = Math.max(8, Math.min(110, Math.round(clamped * 180f)));
		GameScene.flash((alpha << 24) | 0x1A0024, false);
	}

	private static class FadeAndKill extends Group {
		private final ColorBlock block;
		private float time;
		private final float maxTime;

		FadeAndKill(ColorBlock block, float duration) {
			this.block = block;
			this.maxTime = duration;
			this.time = duration;
			add(block);
		}

		@Override
		public void update() {
			super.update();
			time -= Game.elapsed;
			if (time <= 0) {
				killAndErase();
			} else {
				block.am = Math.max(0f, time / maxTime);
			}
		}
	}

	private static class FadeGroup extends Group {
		private final java.util.ArrayList<ColorBlock> blocks;
		private float time;
		private final float maxTime;

		FadeGroup(Group content, java.util.ArrayList<ColorBlock> blocks, float duration) {
			this.blocks = blocks;
			this.time = duration;
			this.maxTime = duration;
			add(content);
		}

		@Override
		public void update() {
			super.update();
			time -= Game.elapsed;
			if (time <= 0) {
				killAndErase();
			} else {
				float a = Math.max(0f, time / maxTime);
				for (int i = 0; i < blocks.size(); i++) {
					blocks.get(i).am = a;
				}
			}
		}
	}

	/** 供外部查询是否存在活跃黑暗元素，防止无引用 warning。 */
	public static boolean isDarkElemental(Object o) {
		return o instanceof DarkElemental;
	}
}

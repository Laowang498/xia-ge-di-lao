package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.utils.PointF;

/**
 * 普奇二阶段「天堂制造」星空地面、背景日月轮换与扫场太阳光线特效：
 * - 背景层（{@link #backdrop()}）插在 water 与 terrain tiles 之间，仅从水体/星空处隐约透出，
 *   自然被中央平台与墙体遮挡；太阳与月亮沿天穹弧线自左向右东升西落并随时间加速越转越快；
 * - 场景上层绘制中央平台星空流光，并随太阳东升西落自左向右扫出斜向阳光光束（夜晚转为微弱月辉）。
 */
public class PucciStarryArena extends Group {

	private static final int ROOM_LEFT = 12;
	private static final int ROOM_RIGHT = 20;
	private static final int ROOM_TOP = 8;
	private static final int ROOM_BOTTOM = 16;

	private static final float SUN_WINDOW = 0.56f;
	private static final float MOON_START = 0.46f;
	private static final float MOON_WINDOW = 0.56f;

	private final SkinnedBlock starryPlatform;
	private final Group backdropGroup;
	private final Image sunHalo;
	private final Image sun;
	private final Image moonHalo;
	private final Image moon;

	private final Image mainShaft;
	private final Image subShaftLeft;
	private final Image subShaftRight;

	private SmartTexture haloTex;
	private SmartTexture shaftTex;

	private boolean active;
	private float fadeIn;
	private float scrollOfs = 0f;
	// 初始落在太阳升起过半前段，既能立即看到隐约太阳也能看到清晰扫场光线
	private float celestialCycle = 0.14f;

	public PucciStarryArena(boolean initiallyActive) {
		active = initiallyActive;
		fadeIn = initiallyActive ? 1f : 0f;

		float px = ROOM_LEFT * DungeonTilemap.SIZE;
		float py = (ROOM_TOP + 2) * DungeonTilemap.SIZE;
		float pw = (ROOM_RIGHT - ROOM_LEFT + 1) * DungeonTilemap.SIZE;
		float ph = (ROOM_BOTTOM - (ROOM_TOP + 2) + 1) * DungeonTilemap.SIZE;

		starryPlatform = new SkinnedBlock(pw, ph, Assets.Environment.WATER_STARRY);
		starryPlatform.autoAdjust = true;
		starryPlatform.x = px;
		starryPlatform.y = py;
		starryPlatform.alpha(initiallyActive ? 0.46f : 0f);
		starryPlatform.visible = initiallyActive;
		add(starryPlatform);

		haloTex = createRadialHaloTexture(64);
		shaftTex = createSunShaftTexture(64);

		// 地图背景层：放在 GameScene.water 之上、TerrainTilemap 之下
		backdropGroup = new Group();
		backdropGroup.visible = initiallyActive;

		sunHalo = new Image(haloTex);
		sunHalo.origin.set(32f, 32f);
		sunHalo.scale.set(2.35f, 2.35f);
		sunHalo.hardlight(1.0f, 0.86f, 0.48f);
		backdropGroup.add(sunHalo);

		sun = new Image(Assets.Effects.PUCCI_SUN);
		sun.origin.set(sun.width * 0.5f, sun.height * 0.5f);
		sun.scale.set(1.85f, 1.85f);
		backdropGroup.add(sun);

		moonHalo = new Image(haloTex);
		moonHalo.origin.set(32f, 32f);
		moonHalo.scale.set(2.15f, 2.15f);
		moonHalo.hardlight(0.62f, 0.80f, 1.0f);
		backdropGroup.add(moonHalo);

		moon = new Image(Assets.Effects.PUCCI_MOON);
		moon.origin.set(moon.width * 0.5f, moon.height * 0.5f);
		moon.scale.set(1.80f, 1.80f);
		backdropGroup.add(moon);

		// 前景扫场光束（加色混合），表现太阳东升西落时光线自左向右拂过战场
		mainShaft = new AdditiveShaftImage(shaftTex, 86f, 340f);
		subShaftLeft = new AdditiveShaftImage(shaftTex, 44f, 320f);
		subShaftRight = new AdditiveShaftImage(shaftTex, 38f, 310f);
		mainShaft.visible = initiallyActive;
		subShaftLeft.visible = initiallyActive;
		subShaftRight.visible = initiallyActive;
		add(mainShaft);
		add(subShaftLeft);
		add(subShaftRight);

		applyVisualState();
	}

	/** 供 GameScene 挂载到 water 与地形砖之间的地图背景组（含隐约日月轮换）。 */
	public Group backdrop() {
		return backdropGroup;
	}

	/** 二阶段进化高潮触发：显形星空材质、背景日月轮换与扫场光线。 */
	public void triggerWave(int originCell) {
		active = true;
		celestialCycle = 0.10f;
		if (starryPlatform != null) starryPlatform.visible = true;
		if (backdropGroup != null) backdropGroup.visible = true;
		if (mainShaft != null) mainShaft.visible = true;
		if (subShaftLeft != null) subShaftLeft.visible = true;
		if (subShaftRight != null) subShaftRight.visible = true;
		applyVisualState();
	}

	@Override
	public void update() {
		super.update();
		if (!active) return;

		float dt = Game.elapsed;
		float accel = Pucci.visualTimeAccel();

		if (fadeIn < 1f) {
			fadeIn = Math.min(1f, fadeIn + dt * 1.15f);
		}

		scrollOfs -= 5f * accel * dt;
		if (starryPlatform != null) {
			starryPlatform.offsetTo(scrollOfs * 0.35f, scrollOfs);
			scrollOfs = starryPlatform.offsetY();
			starryPlatform.alpha(0.46f * fadeIn);
		}

		// 日月东升西落周期随时间加速不断加快
		celestialCycle = (celestialCycle + 0.115f * accel * dt) % 1f;
		if (sun != null) {
			sun.angle += 12f * accel * dt;
		}
		applyVisualState();
	}

	private void applyVisualState() {
		if (!active) return;

		float sunProg = arcProgress(celestialCycle, 0f, SUN_WINDOW);
		float moonProg = arcProgress(celestialCycle, MOON_START, MOON_WINDOW);

		updateBody(sun, sunHalo, sunProg, 0.34f, 0.24f);
		updateBody(moon, moonHalo, moonProg, 0.32f, 0.20f);

		if (sunProg >= 0f) {
			// 白昼：太阳从左向右移动，温暖阳光光柱逐渐自左向右扫过地图
			float sinEnv = (float) Math.sin(sunProg * Math.PI);
			float sweepX = (6.5f + sunProg * 20.0f) * DungeonTilemap.SIZE;
			float sweepY = 12.2f * DungeonTilemap.SIZE;
			float tilt = -26f + sunProg * 52f;
			positionShaft(mainShaft, sweepX, sweepY, tilt, 1.0f, 0.90f, 0.58f, 0.27f * sinEnv * fadeIn);
			positionShaft(subShaftLeft, sweepX - 38f, sweepY - 12f, tilt - 4f, 1.0f, 0.94f, 0.72f, 0.17f * sinEnv * fadeIn);
			positionShaft(subShaftRight, sweepX + 34f, sweepY + 10f, tilt + 4f, 1.0f, 0.85f, 0.48f, 0.14f * sinEnv * fadeIn);
		} else if (moonProg >= 0f) {
			// 夜晚：月亮接替自左向右运行，伴随一层很轻的清冷月辉扫过
			float sinEnv = (float) Math.sin(moonProg * Math.PI);
			float sweepX = (6.5f + moonProg * 20.0f) * DungeonTilemap.SIZE;
			float sweepY = 12.2f * DungeonTilemap.SIZE;
			float tilt = -22f + moonProg * 44f;
			positionShaft(mainShaft, sweepX, sweepY, tilt, 0.62f, 0.78f, 1.0f, 0.10f * sinEnv * fadeIn);
			positionShaft(subShaftLeft, sweepX - 30f, sweepY, tilt - 3f, 0.72f, 0.86f, 1.0f, 0.06f * sinEnv * fadeIn);
			subShaftRight.visible = false;
		} else {
			mainShaft.visible = false;
			subShaftLeft.visible = false;
			subShaftRight.visible = false;
		}
	}

	private void updateBody(Image body, Image halo, float prog, float maxBodyAlpha, float maxHaloAlpha) {
		if (body == null || halo == null) return;
		if (prog < 0f) {
			body.visible = false;
			halo.visible = false;
			return;
		}
		float env = (float) Math.sin(prog * Math.PI);
		float arcX = (6.0f + prog * 21.0f) * DungeonTilemap.SIZE;
		float arcY = (11.5f - env * 6.8f) * DungeonTilemap.SIZE;

		body.visible = env > 0.02f;
		halo.visible = body.visible;
		body.x = arcX - body.width * 0.5f;
		body.y = arcY - body.height * 0.5f;
		body.alpha(maxBodyAlpha * env * fadeIn);

		halo.x = arcX - halo.width * 0.5f;
		halo.y = arcY - halo.height * 0.5f;
		halo.alpha(maxHaloAlpha * env * fadeIn);
	}

	private static void positionShaft(Image shaft, float cx, float cy, float angleDeg,
	                                  float r, float g, float b, float alpha) {
		if (shaft == null) return;
		shaft.visible = alpha > 0.008f;
		if (!shaft.visible) return;
		shaft.angle = angleDeg;
		shaft.x = cx - shaft.width * 0.5f;
		shaft.y = cy - shaft.height * 0.5f;
		shaft.hardlight(r, g, b);
		shaft.alpha(alpha);
	}

	private static float arcProgress(float cycle, float start, float window) {
		float delta = cycle - start;
		if (delta < 0f) delta += 1f;
		if (delta >= 0f && delta <= window) {
			return delta / window;
		}
		return -1f;
	}

	@Override
	public void destroy() {
		super.destroy();
		if (backdropGroup != null) {
			backdropGroup.killAndErase();
			backdropGroup.destroy();
		}
		if (haloTex != null) {
			haloTex.delete();
			haloTex = null;
		}
		if (shaftTex != null) {
			shaftTex.delete();
			shaftTex = null;
		}
	}

	private static SmartTexture createRadialHaloTexture(int size) {
		Pixmap pix = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		float half = (size - 1) * 0.5f;
		for (int py = 0; py < size; py++) {
			for (int px = 0; px < size; px++) {
				float dx = (px - half) / half;
				float dy = (py - half) / half;
				float dist = (float) Math.sqrt(dx * dx + dy * dy);
				float a = dist >= 1f ? 0f : (float) Math.pow(1f - dist, 2.2);
				pix.setColor(1f, 1f, 1f, a);
				pix.drawPixel(px, py);
			}
		}
		return new SmartTexture(pix);
	}

	private static SmartTexture createSunShaftTexture(int size) {
		Pixmap pix = new Pixmap(size, size, Pixmap.Format.RGBA8888);
		float half = (size - 1) * 0.5f;
		for (int py = 0; py < size; py++) {
			float ny = Math.abs(py - half) / half;
			float vFade = ny >= 1f ? 0f : (float) Math.pow(1f - ny, 1.35);
			for (int px = 0; px < size; px++) {
				float nx = Math.abs(px - half) / half;
				float hBell = nx >= 1f ? 0f : (float) Math.pow(1f - nx, 1.8);
				float core = nx >= 0.45f ? 0f : (float) Math.pow(1f - nx / 0.45f, 2.0) * 0.45f;
				float a = Math.min(1f, (hBell * 0.72f + core) * vFade);
				pix.setColor(1f, 1f, 1f, a);
				pix.drawPixel(px, py);
			}
		}
		return new SmartTexture(pix);
	}

	private static final class AdditiveShaftImage extends Image {
		AdditiveShaftImage(SmartTexture tex, float worldW, float worldH) {
			super(tex);
			origin.set(tex.width * 0.5f, tex.height * 0.5f);
			scale.set(worldW / tex.width, worldH / tex.height);
		}

		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}
}

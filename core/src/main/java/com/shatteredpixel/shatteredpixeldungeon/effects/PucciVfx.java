package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.MusicPack;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

/**
 * 第五阶段 BOSS「普奇 / 天堂制造」pixelfx 序列帧特效播放器。
 * 所有帧尺寸、帧数与锚点均对应 tools/pixelfx 导出的 JSON 元数据。
 */
public final class PucciVfx {

	private static int cachedPackGen = -1;

	private PucciVfx() {}

	/**
	 * 播放普奇技能音效：优先从外置扩展音乐包 {@code sounds/} 动态加载，
	 * 未安装资源包或缺少对应条目时无缝回退至游戏内置音效。
	 */
	public static void playPackSound(String packAsset, String fallbackAsset, float volume, float pitch) {
		try {
			int gen = MusicPack.generation();
			if (gen != cachedPackGen) {
				cachedPackGen = gen;
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_GRAVITY_CAST);
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_GRAVITY_SLAM);
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_METEOR_FALL);
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_METEOR_IMPACT);
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_ASCEND);
				Sample.INSTANCE.unload(Assets.Sounds.PUCCI_MIH_SLASH);
			}
			FileHandle packed = MusicPack.resolveSound(packAsset);
			if (packed != null && packed.exists() && packed.length() > 0) {
				try {
					if (Sample.INSTANCE.loadOptional(packAsset, packed)) {
						Sample.INSTANCE.play(packAsset, volume, pitch);
						return;
					}
				} catch (RuntimeException ignored) {
					// 扩展包文件无法解码或无音频后端时回退内置音效
				}
			}
			if (fallbackAsset != null) {
				Sample.INSTANCE.play(fallbackAsset, volume, pitch);
			}
		} catch (RuntimeException ignored) {
			// 无音频后端时不阻断战斗逻辑
		}
	}

	/** 重力砸击：272×204，43 帧，30 fps，pivot (136, 168)。 */
	public static void playGravitySlam(final int cell) {
		playAtCell(Assets.Effects.PUCCI_GRAVITY_SLAM, 272, 204, 43, 30, 136f, 168f, 0.36f, cell, 0f);
	}

	/** 陨石坠落：272×232，103 帧，30 fps，pivot (148, 200)。 */
	public static void playMeteor(final int cell) {
		playAtCell(Assets.Effects.PUCCI_METEOR, 272, 232, 103, 30, 148f, 200f, 0.56f, cell, 0f);
	}

	/** 一→二阶段升华破茧：336×336，67 帧，30 fps，pivot (168, 210)。 */
	public static void playHeavenAscension(final int cell) {
		playAtCell(Assets.Effects.PUCCI_HEAVEN_ASCENSION, 336, 336, 67, 30, 168f, 210f, 0.52f, cell, 0f);
	}

	/** 天堂制造加速斩击：160×128，18 帧，30 fps，pivot (56, 96)。 */
	public static void playMihSlash(final int fromCell, final int toCell) {
		if (Dungeon.level == null || toCell < 0 || toCell >= Dungeon.level.length()) return;
		float angleDeg = 0f;
		if (fromCell >= 0 && fromCell < Dungeon.level.length() && fromCell != toCell) {
			PointF a = DungeonTilemap.tileCenterToWorld(fromCell);
			PointF b = DungeonTilemap.tileCenterToWorld(toCell);
			angleDeg = (float) Math.toDegrees(Math.atan2(b.y - a.y, b.x - a.x));
		}
		playAtCell(Assets.Effects.PUCCI_MIH_SLASH, 160, 128, 18, 30, 56f, 96f, 0.42f, toCell, angleDeg);
	}

	private static void playAtCell(final String asset, final int fw, final int fh,
	                               final int count, final int fps,
	                               final float pivotX, final float pivotY,
	                               final float scale, final int cell, final float angleDeg) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;
		Game.runOnRenderThread(() -> {
			if (Dungeon.level == null) return;
			PointF center = DungeonTilemap.tileCenterToWorld(cell);
			PointF foot = new PointF(center.x, center.y + DungeonTilemap.SIZE * 0.4f);
			SheetFx fx = new SheetFx(asset, fw, fh, count, fps, pivotX, pivotY, scale, foot, angleDeg);
			GameScene.effect(fx);
		});
	}

	private static final class SheetFx extends MovieClip {

		private float remaining;

		SheetFx(String asset, int fw, int fh, int count, int fps,
		        float pivotX, float pivotY, float renderScale, PointF anchor, float angleDeg) {
			super(asset);
			TextureFilm film = new TextureFilm(texture, fw, fh);
			RectF[] rects = new RectF[count];
			for (int i = 0; i < count; i++) {
				rects[i] = film.get(i);
			}
			Animation anim = new Animation(fps, false).frames(rects);
			scale.set(renderScale, renderScale);
			origin.set(pivotX, pivotY);
			angle = angleDeg;
			x = anchor.x - pivotX;
			y = anchor.y - pivotY;
			remaining = count / (float) fps + 0.05f;
			play(anim, true);
		}

		@Override
		public void update() {
			super.update();
			remaining -= Game.elapsed;
			if (finished || remaining <= 0f) {
				killAndErase();
			}
		}
	}
}

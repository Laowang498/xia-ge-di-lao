/*
 * 机甲驾驶员·洪荒巨剑专属演出（2026-11-27，候选特效：用户审核对象）。
 *
 * 演出编排（纯表现，伤害在施法瞬间已结算）：
 *  1. 起跳（0~0.25s）：英雄原地跳起（cosmetic jump）；
 *  2. 变剑蓄力（0.25~2.25s）：英雄头顶出现金色巨剑，每 0.5s 增大一档，共 4 档
 *     （伤害越高剑越大的口径：档位由伤害区间归一化决定，演出不改变数值）；
 *  3. 下劈（2.25s）：金色能量束沿路径劈下，路径格迸发火花，播放斩击音效；
 *     同时地面伤害范围标记爆闪 + 金色冲击环 + 镜头震动；
 *  4. 2.9s 后自动销毁。
 *
 * 地面伤害范围标记（2026-11-27 新增，用户口径要求）：
 *   落点直线路径左右各 2 格（总宽 5 格）在蓄力期间就显示在地面层（角色之下）——
 *   中心线亮金、两侧各排淡金（50% 伤害的视觉提示），下劈瞬间统一爆闪淡出。
 *
 * 全部运行时 Pixmap 代码绘制（金白能量风），无外部素材。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class PrimitiveSwordFx extends Group {

	//巨剑 4 档：单帧 64×128，5 帧（最后一帧为劈落瞬间的增亮版）
	private static final int SW = 64;
	private static final int SH = 128;
	private static final int SWORD_FRAMES = 5;

	//能量束：320×64（横向，按路径长度缩放）
	private static final int BW = 320;
	private static final int BH = 64;

	private static SmartTexture swordSheet;
	private static TextureFilm swordFilm;
	private static SmartTexture beamTexture;

	private float t = 0;
	private boolean startedSlash = false;
	private boolean done = false;

	private final MovieClip sword;
	private final Image beam;
	private final ArrayList<Integer> bandCells;
	private final PointF heroC;
	private final PointF targetC;
	private final float angleDeg;
	private final float beamLen;

	public static void show(Hero hero, int targetCell,
	                        ArrayList<Integer> centerCells, ArrayList<Integer> sideCells){
		if (hero == null || Dungeon.level == null) return;
		Group parent = (hero.sprite != null && hero.sprite.parent != null)
				? hero.sprite.parent : null;
		if (parent == null) return;

		//起跳演出（原地 hop，不移动）
		try {
			hero.sprite.jump(hero.pos, hero.pos, 0.08f, 0.22f, null);
		} catch (Throwable ignored){
		}

		ArrayList<Integer> cells = new ArrayList<>(centerCells);
		if (sideCells != null) cells.addAll(sideCells);
		PrimitiveSwordFx fx = new PrimitiveSwordFx(hero, targetCell, cells);
		parent.add(fx);

		//地面伤害范围标记：放在 floorEffects 层（角色之下），与剑体演出同一时间轴
		GameScene.floorEffect(new MarkFx(centerCells, sideCells));
	}

	private PrimitiveSwordFx(Hero hero, int targetCell, ArrayList<Integer> cells){
		bandCells = cells;
		heroC = DungeonTilemap.raisedTileCenterToWorld(hero.pos);
		this.targetC = DungeonTilemap.raisedTileCenterToWorld(targetCell);

		float vx = targetC.x - heroC.x;
		float vy = targetC.y - heroC.y;
		angleDeg = (float) Math.toDegrees(Math.atan2(vy, vx));
		beamLen = Math.max(48f, (float) Math.sqrt(vx * vx + vy * vy) + 48f);

		//巨剑（0.25s 后出现，逐档变大）
		sword = new MovieClip(swordSheet());
		if (swordFilm == null){
			swordFilm = new TextureFilm(swordSheet(), SW, SH);
		}
		sword.frame(swordFilm.get(0));
		sword.visible = false;
		sword.x = heroC.x - SW / 2f;
		sword.y = heroC.y - SH - 8f; //头顶上方
		add(sword);

		//能量束（下劈瞬间出现）
		beam = new Image(beamSheet());
		beam.visible = false;
		beam.x = heroC.x - BW / 2f;
		beam.y = heroC.y - BH / 2f;
		//以英雄→落点为轴：中心点 = 英雄与落点连线中点向远处延伸
		PointF mid = new PointF((heroC.x + targetC.x) / 2f, (heroC.y + targetC.y) / 2f);
		beam.x = mid.x - BW / 2f;
		beam.y = mid.y - BH / 2f;
		beam.scale.x = beamLen / BW;
		beam.angle = angleDeg;
		add(beam);
	}

	@Override
	public void update(){
		super.update();
		if (done) return;
		t += Game.elapsed;

		if (t >= 0.25f && !sword.visible){
			sword.visible = true;
		}

		//4 档蓄力放大（0.25 / 0.75 / 1.25 / 1.75s 各升一档）
		int stage = 0;
		if (t >= 1.75f) stage = 3;
		else if (t >= 1.25f) stage = 2;
		else if (t >= 0.75f) stage = 1;
		if (sword.visible && t < 2.25f){
			sword.frame(swordFilm.get(stage));
		}

		//下劈：巨剑朝落点俯冲 0.15s（放大档缩小 + 淡出）→ 能量束 + 火花 + 音效
		if (t >= 2.25f && !startedSlash){
			startedSlash = true;
			//剑体从英雄头顶压向落点方向 35%，并缩到 3/4，读作「砸下去」
			sword.x = heroC.x + (targetC.x - heroC.x) * 0.35f - SW / 2f;
			sword.y = heroC.y + (targetC.y - heroC.y) * 0.35f - SH - 8f + 24f;
			sword.frame(swordFilm.get(SWORD_FRAMES - 1));
			beam.visible = true;
			beam.alpha(1f);
			for (int cell : bandCells){
				if (cell < 0 || cell >= Dungeon.level.length()) continue;
				com.watabou.noosa.particles.Emitter emitter = CellEmitter.get(cell);
				emitter.burst(SparkParticle.FACTORY, 10);
			}
			com.watabou.noosa.audio.Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 0.8f);
		}

		//能量束淡出 + 剑体俯冲收尾
		if (startedSlash){
			float a = 1f - (t - 2.25f) / 0.6f;
			beam.alpha(Math.max(0f, a));

			float u = Math.min(1f, (t - 2.25f) / 0.15f);
			sword.scale.set(1f - 0.25f * u);
			sword.alpha(1f - u);
			if (u >= 1f) sword.visible = false;
		}

		if (t >= 2.9f){
			done = true;
			killAndErase();
		}
	}

	/** 巨剑图集：5 帧，逐档加长的金白巨剑（白核 + 金边 + 深色描边 + 护手/握柄）。 */
	private static SmartTexture swordSheet(){
		if (swordSheet == null){
			Pixmap pixmap = new Pixmap(SW * SWORD_FRAMES, SH, Pixmap.Format.RGBA8888);
			int cx = SW / 2;
			int[] bladeLens = { 58, 72, 86, 98, 98 };

			for (int f = 0; f < SWORD_FRAMES; f++){
				int len = bladeLens[f];
				int tipY = 14;                      //剑尖
				int guardY = tipY + len;            //护手位置
				float bright = (f == SWORD_FRAMES - 1) ? 1f : 0.85f + f * 0.05f;

				//剑身：菱形（宽 12），白核 + 金边 + 深描边
				int halfW = 6;
				for (int y = tipY; y <= guardY; y++){
					float u = (y - tipY) / (float) Math.max(1, len);
					//菱形轮廓：中间最宽，两端收窄
					int half = Math.max(1, Math.round(halfW * (1f - Math.abs(u - 0.45f) * 1.6f)));
					for (int x = cx - half; x <= cx + half; x++){
						int px = f * SW + x;
						float edge = Math.abs(x - cx) / (float) half;
						if (edge > 0.85f){
							pixmap.setColor(0.18f, 0.14f, 0.08f, 1f);   //描边
							pixmap.drawPixel(px, y);
						} else if (edge > 0.55f){
							pixmap.setColor(0.95f * bright, 0.80f * bright, 0.32f * bright, 1f); //金边
							pixmap.drawPixel(px, y);
						} else {
							pixmap.setColor(1f, 0.98f, 0.92f * bright, 1f); //白核
							pixmap.drawPixel(px, y);
						}
					}
					//中缝能量线
					pixmap.setColor(1f, 1f, 1f, 0.9f);
					pixmap.drawPixel(f * SW + cx, y);
				}

				//护手：横条（宽 26、高 5）
				for (int x = cx - 13; x <= cx + 13; x++){
					for (int y = guardY; y < guardY + 5; y++){
						int px = f * SW + x;
						pixmap.setColor(0.85f * bright, 0.68f * bright, 0.25f * bright, 1f);
						pixmap.drawPixel(px, y);
						if (x == cx - 13 || x == cx + 13){
							pixmap.setColor(0.18f, 0.14f, 0.08f, 1f);
							pixmap.drawPixel(px, y);
						}
					}
				}

				//握柄：竖条（宽 4、长 16）+ 柄尾
				for (int y = guardY + 5; y < guardY + 21; y++){
					for (int x = cx - 2; x <= cx + 2; x++){
						pixmap.setColor(0.35f, 0.24f, 0.14f, 1f);
						pixmap.drawPixel(f * SW + x, y);
					}
				}

				//最后一帧：剑周增亮光晕（下劈瞬间）
				if (f == SWORD_FRAMES - 1){
					for (int k = 2; k <= 6; k++){
						pixmap.setColor(1f, 0.9f, 0.5f, 0.35f - k * 0.045f);
						for (int x = cx - halfW - k; x <= cx + halfW + k; x++){
							pixmap.drawPixel(f * SW + x, tipY + k);
							pixmap.drawPixel(f * SW + x, guardY - k);
						}
					}
				}
			}
			swordSheet = new SmartTexture(pixmap);
		}
		return swordSheet;
	}

	/** 能量束贴图：横向金白光束（白核 + 金沿 + 淡出边缘），按路径长度横向缩放。 */
	private static SmartTexture beamSheet(){
		if (beamTexture == null){
			Pixmap pixmap = new Pixmap(BW, BH, Pixmap.Format.RGBA8888);
			int cy = BH / 2;
			for (int x = 0; x < BW; x++){
				float u = x / (float) (BW - 1);
				//纵向厚度：中段厚、两端收窄（羽化）
				int half = Math.round(12f * (float) Math.sin(Math.PI * Math.min(1f, u * 1.15f)))
						+ 2;
				for (int y = cy - half; y <= cy + half; y++){
					float e = Math.abs(y - cy) / (float) Math.max(1, half);
					if (e > 0.8f){
						pixmap.setColor(0.95f, 0.78f, 0.30f, 0.25f);   //外沿淡金
					} else if (e > 0.45f){
						pixmap.setColor(0.98f, 0.86f, 0.45f, 0.75f);   //金层
					} else {
						pixmap.setColor(1f, 1f, 0.95f, 1f);            //白核
					}
					pixmap.drawPixel(x, y);
				}
			}
			beamTexture = new SmartTexture(pixmap);
		}
		return beamTexture;
	}

	//------------------------------------------------------------------
	// 地面伤害范围标记：蓄力期间显示，下劈瞬间爆闪 + 冲击环 + 震动
	//------------------------------------------------------------------
	static class MarkFx extends Group {

		private static final float CHARGE_END = 2.25f;  //与剑体下劈同一时刻
		private static final float FLASH = 0.12f;
		private static final float FADE = 0.45f;
		private static final int TSIZE = 16;
		private static final int RSIZE = 64;
		private static final int RRADIUS = 28;

		private static SmartTexture markTex;
		private static SmartTexture ringTex;

		private final ArrayList<Image> marks = new ArrayList<>();
		private final ArrayList<Float> baseAlpha = new ArrayList<>();
		private final Image ring;
		private float t = 0;
		private boolean slammed = false;

		MarkFx(ArrayList<Integer> centerCells, ArrayList<Integer> sideCells){
			//中心线亮金（全额伤害）；两侧各 2 排淡金（50% 伤害）
			for (int c : centerCells) addMark(c, 0.65f);
			if (sideCells != null){
				for (int c : sideCells) addMark(c, 0.30f);
			}

			PointF focus = new PointF(0, 0);
			if (!marks.isEmpty()){
				Image mid = marks.get(marks.size() / 2);
				focus.set(mid.x + TSIZE / 2f, mid.y + TSIZE / 2f);
			}
			ring = new Image(ringSheet());
			ring.origin.set(RSIZE / 2f, RSIZE / 2f);
			ring.x = focus.x - RSIZE / 2f;
			ring.y = focus.y - RSIZE / 2f;
			ring.visible = false;
			add(ring);
		}

		private void addMark(int cell, float alpha){
			if (cell < 0 || cell >= Dungeon.level.length()) return;
			if (Dungeon.level.solid[cell]) return;
			PointF p = DungeonTilemap.tileCenterToWorld(cell);
			Image img = new Image(markSheet());
			img.x = p.x - TSIZE / 2f;
			img.y = p.y - TSIZE / 2f;
			img.alpha(alpha);
			marks.add(img);
			baseAlpha.add(alpha);
			add(img);
		}

		@Override
		public void update(){
			super.update();

			t += Game.elapsed;

			if (t < CHARGE_END){
				//蓄力期间呼吸闪烁
				float pulse = 0.55f + 0.45f * (float) Math.sin(t * 9f);
				for (int i = 0; i < marks.size(); i++){
					marks.get(i).alpha(baseAlpha.get(i) * (0.55f + 0.45f * pulse));
				}
			} else if (!slammed){
				//下劈瞬间：标记爆闪 + 冲击环 + 震动
				slammed = true;
				ring.visible = true;
				for (int i = 0; i < marks.size(); i++){
					marks.get(i).alpha(Math.min(1f, baseAlpha.get(i) * 2.2f));
				}
				Camera.main.shake(7f, 0.3f);
			}

			if (slammed){
				float u = t - CHARGE_END;
				if (u > FLASH){
					float f = Math.min(1f, (u - FLASH) / FADE);
					for (int i = 0; i < marks.size(); i++){
						marks.get(i).alpha(Math.min(1f, baseAlpha.get(i) * 2.2f) * (1f - f));
					}
				}
				float ur = Math.min(1f, u / (FLASH + FADE));
				ring.scale.set(0.25f + ur * 6f);
				ring.alpha(0.9f * (1f - ur));
			}

			if (t >= CHARGE_END + FLASH + FADE){
				killAndErase();
			}
		}

		/** 单格标记：金色边框 + 对角斜纹，内部半透明。 */
		private static SmartTexture markSheet(){
			if (markTex == null){
				Pixmap pixmap = new Pixmap(TSIZE, TSIZE, Pixmap.Format.RGBA8888);
				for (int y = 0; y < TSIZE; y++){
					for (int x = 0; x < TSIZE; x++){
						boolean edge = x == 0 || y == 0 || x == TSIZE - 1 || y == TSIZE - 1;
						if (edge){
							pixmap.setColor(1f, 0.84f, 0.35f, 0.95f);
							pixmap.drawPixel(x, y);
						} else if ((x + y) % 5 == 0){
							pixmap.setColor(1f, 0.78f, 0.25f, 0.55f);
							pixmap.drawPixel(x, y);
						}
					}
				}
				markTex = new SmartTexture(pixmap);
			}
			return markTex;
		}

		/** 冲击环：金色细环。 */
		private static SmartTexture ringSheet(){
			if (ringTex == null){
				Pixmap pixmap = new Pixmap(RSIZE, RSIZE, Pixmap.Format.RGBA8888);
				int c = RSIZE / 2;
				for (int y = 0; y < RSIZE; y++){
					for (int x = 0; x < RSIZE; x++){
						float d = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c));
						if (d > RRADIUS) continue;
						float u = d / RRADIUS;
						if (u > 0.82f){
							pixmap.setColor(0.55f, 0.36f, 0.08f, (u - 0.82f) / 0.18f); //描边
							pixmap.drawPixel(x, y);
						} else if (u > 0.62f){
							pixmap.setColor(1f, 0.82f, 0.34f, 0.9f);                    //金环
							pixmap.drawPixel(x, y);
						} else if (u > 0.5f){
							pixmap.setColor(1f, 0.97f, 0.82f, 0.6f);                    //白金内缘
							pixmap.drawPixel(x, y);
						}
					}
				}
				ringTex = new SmartTexture(pixmap);
			}
			return ringTex;
		}
	}
}

/*
 * 机甲驾驶员·轨道炮激光爆破特效（2026-11-27 重做版，候选特效：用户审核对象）。
 *
 * 用户口径：天上降下激光，然后产生巨大爆破。
 * 演出编排：
 *   1. 下落（0~0.14s）：区域中心一道 3 格宽的巨型主光束自高空落下（视觉焦点），
 *      区域四角各一道细光束（少量光束，避免逐格密排糊成一堵白墙）；
 *   2. 落点爆破（0.16s）：中心白热闪光 + 青白冲击环急速扩散、四周粒子爆开、
 *      镜头震动、播放一次 BLAST（不再每格各播一次，避免叠音）；
 *   3. 收束（0.2~0.55s）：光束淡出，冲击环继续扩散淡出，0.7s 整体销毁。
 * 纯表现，伤害由 OrbitalStrikeTracker.orbitalStrike 独立结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class OrbitalLaserFx extends Group {

	private static final int BW = 16;      //激光束贴图宽
	private static final int BH = 256;     //激光束贴图高（高空）
	private static final int ISIZE = 128;  //落点爆破贴图尺寸

	private static final float FALL_TIME = 0.14f;
	private static final float IMPACT_TIME = 0.16f;
	private static final float FADE_TIME = 0.35f;
	private static final float LIFE = 0.75f;

	private static SmartTexture beamSheet;
	private static SmartTexture impactSheet;

	private final ArrayList<Image> beams = new ArrayList<>();
	private final ArrayList<Float> beamAlphas = new ArrayList<>();
	private final ArrayList<Integer> hitCells = new ArrayList<>();
	private final Image mainBeam;
	private final Image impact;
	private final float impactMaxScale;
	private final int centerCell;

	private float t = 0;
	private boolean blasted = false;

	/** 在标记区域播放一轮激光爆破（OrbitalStrikeTracker.orbitalStrike 调用）。 */
	public static void show(MechaSkills.OrbitalStrikeTracker tracker){
		if (tracker == null) return;
		show(tracker.regionCells, tracker.lvl >= 3 ? 2 : 1);
	}

	/**
	 * 通用入口（2026-12-01）：变怪物挑战·蕴魔机器人「轰击」复用同一套激光演出。
	 * @param regionCells 3×3 区域格
	 * @param r 区域半径（1=3×3；2=5×5，仅用于四角细光束位置）
	 */
	public static void show(java.util.List<Integer> regionCells, int r){
		if (regionCells == null || regionCells.isEmpty() || Dungeon.level == null) return;
		GameScene.effect(new OrbitalLaserFx(regionCells, r));
		Sample.INSTANCE.play(Assets.Sounds.RAY, 1f, 1.4f);
	}

	/** 区域几何中心（regionCells 首元素只是扫描起点，不一定是中心）。 */
	private static int centroid(java.util.List<Integer> regionCells){
		int w = Dungeon.level.width();
		float sx = 0, sy = 0;
		for (int c : regionCells){
			sx += c % w;
			sy += c / w;
		}
		int tx = Math.round(sx / regionCells.size());
		int ty = Math.round(sy / regionCells.size());

		int best = regionCells.get(0);
		float bestD = Float.MAX_VALUE;
		for (int c : regionCells){
			float dx = (c % w) - tx, dy = (c / w) - ty;
			float d = dx * dx + dy * dy;
			if (d < bestD){
				bestD = d;
				best = c;
			}
		}
		return best;
	}

	private OrbitalLaserFx(java.util.List<Integer> regionCells, int r){
		super();

		this.centerCell = centroid(regionCells);

		int w = Dungeon.level.width();
		int cx0 = centerCell % w;
		int cy0 = centerCell / w;

		//只保留少量光束：中心巨型主光束 + 区域四角细光束。
		//（早期版本每格一道，3×3/5×5 相邻列会粘成一堵白墙，视觉很劣质）
		for (int c : regionCells){
			if (c < 0 || c >= Dungeon.level.length()) continue;
			hitCells.add(c);

			int dx = (c % w) - cx0;
			int dy = (c / w) - cy0;
			if (Math.abs(dx) != r || Math.abs(dy) != r) continue;

			float cx = (c % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
			float cy = (c / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;

			Image b = new Image(beamSheet());
			b.x = cx - BW / 2f;
			b.y = cy - BH;
			b.origin.set(BW / 2f, BH);      //原点 = 落点
			b.scale.set(0.6f, 0.001f);
			b.alpha(0.45f);
			beams.add(b);
			beamAlphas.add(0.45f);
			add(b);
		}

		//中心巨型主光束（视觉焦点，3 格宽）
		float cx = (centerCell % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
		float cy = (centerCell / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
		mainBeam = new Image(beamSheet());
		mainBeam.x = cx - BW / 2f;
		mainBeam.y = cy - BH;
		mainBeam.origin.set(BW / 2f, BH);
		mainBeam.scale.set(3f, 0.001f);
		add(mainBeam);

		//落点爆破（闪光 + 青白冲击环一体贴图），落在最上层
		impact = new Image(impactSheet());
		impact.origin.set(ISIZE / 2f, ISIZE / 2f);
		impact.x = cx - ISIZE / 2f;
		impact.y = cy - ISIZE / 2f;
		impact.visible = false;
		add(impact);

		int spanPx = (2 * r + 4) * DungeonTilemap.SIZE;
		impactMaxScale = spanPx / (float) ISIZE;
	}

	@Override
	public void update(){
		super.update();

		t += Game.elapsed;

		//1) 下落：光束自高空展开
		if (t < IMPACT_TIME){
			float u = Math.min(1f, t / FALL_TIME);
			for (Image b : beams){
				b.scale.y = Math.max(0.001f, u);
			}
			mainBeam.scale.y = Math.max(0.001f, u);
		}

		//2) 落点爆破（只触发一次）
		if (!blasted && t >= IMPACT_TIME){
			blasted = true;
			impact.visible = true;

			for (int c : hitCells){
				CellEmitter.center(c).burst(BlastParticle.FACTORY, 12);
				CellEmitter.get(c).burst(SmokeParticle.FACTORY, 6);
				CellEmitter.get(c).burst(SparkParticle.FACTORY, 6);
			}
			CellEmitter.center(centerCell).burst(BlastParticle.FACTORY, 40);
			CellEmitter.center(centerCell).burst(SparkParticle.FACTORY, 24);

			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			Camera.main.shake(5f, 0.3f);
		}

		//3) 收束：光束淡出 + 冲击环扩散
		if (blasted){
			float u = Math.min(1f, (t - IMPACT_TIME) / (FADE_TIME + 0.2f));
			float fade = Math.max(0f, 1f - (t - IMPACT_TIME) / FADE_TIME);
			for (int i = 0; i < beams.size(); i++){
				beams.get(i).alpha(beamAlphas.get(i) * fade);
			}
			mainBeam.alpha(fade);

			impact.scale.set(0.2f + (float) Math.sqrt(u) * impactMaxScale);
			impact.alpha(1f - u);
		}

		if (t >= LIFE){
			killAndErase();
		}
	}

	/** 激光束贴图：白核 + 青蓝边，底端（落点）稍宽，顶端收窄。 */
	private static SmartTexture beamSheet(){
		if (beamSheet == null){
			Pixmap pixmap = new Pixmap(BW, BH, Pixmap.Format.RGBA8888);
			int cx = BW / 2;
			for (int y = 0; y < BH; y++){
				float u = y / (float) BH;
				int half = Math.max(2, Math.round(6f * (1f - u * 0.6f)));
				for (int x = cx - half; x <= cx + half; x++){
					float e = Math.abs(x - cx) / (float) half;
					if (e > 0.75f){
						pixmap.setColor(0.35f, 0.75f, 1f, 0.5f);      //青蓝外沿
					} else if (e > 0.4f){
						pixmap.setColor(0.65f, 0.9f, 1f, 0.85f);      //浅青中层
					} else {
						pixmap.setColor(1f, 1f, 1f, 1f);              //白核
					}
					pixmap.drawPixel(x, y);
				}
			}
			//底端落点增亮（准星亮斑）
			for (int x = cx - 7; x <= cx + 7; x++){
				for (int y = BH - 6; y < BH; y++){
					float d = Math.abs(x - cx) / 7f;
					if (d <= 1f){
						pixmap.setColor(1f, 1f, 1f, 0.8f * (1f - d));
						pixmap.drawPixel(x, y);
					}
				}
			}
			beamSheet = new SmartTexture(pixmap);
		}
		return beamSheet;
	}

	/** 落点爆破贴图：白热核心 + 青白冲击环 + 青蓝外焰（径向渐变）。 */
	private static SmartTexture impactSheet(){
		if (impactSheet == null){
			Pixmap pixmap = new Pixmap(ISIZE, ISIZE, Pixmap.Format.RGBA8888);
			int c = ISIZE / 2;
			for (int y = 0; y < ISIZE; y++){
				for (int x = 0; x < ISIZE; x++){
					float d = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c)) / (ISIZE / 2f);
					if (d > 1f) continue;
					if (d < 0.26f){
						pixmap.setColor(1f, 1f, 1f, 1f - d * 2f);                    //白热核心
					} else if (d < 0.48f){
						pixmap.setColor(0.80f, 0.97f, 1f, (0.48f - d) / 0.22f * 0.9f); //浅青内焰
					} else if (d < 0.58f){
						//环内空隙
					} else if (d < 0.72f){
						pixmap.setColor(0.55f, 0.92f, 1f, 0.95f);                    //青白冲击环
					} else if (d < 0.86f){
						pixmap.setColor(0.24f, 0.66f, 0.98f, 0.75f * (0.86f - d) / 0.14f); //青蓝外圈
					}
					pixmap.drawPixel(x, y);
				}
			}
			impactSheet = new SmartTexture(pixmap);
		}
		return impactSheet;
	}
}

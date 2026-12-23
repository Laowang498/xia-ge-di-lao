/*
 * 机甲驾驶员·自爆爆炸特效（2026-11-27 重做版，候选特效：用户审核对象）。
 *
 * 演出分五层（全部运行时 Pixmap 代码绘制，无外部素材）：
 *   1. 白热闪光：爆炸瞬间的白色核心，快速膨胀淡出；
 *   2. 双层冲击环：金白内环（快）+ 橙红外环（慢、更大）扩散；
 *   3. 火球余烬：橙红火团缓慢扩散后淡出；
 *   4. 二层小爆点：0.16s / 0.34s 在波及圈内随机格补爆；
 *   5. Blast/Smoke/Spark 粒子 + 镜头震动。
 * 与 MechaSelfDestructAlly 的「机甲逐渐变红」组合成完整演出。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechaSelfDestructFx extends Group {

	private static final int RSIZE = 128;   //冲击环贴图尺寸
	private static final int RRADIUS = 56;  //贴图环半径
	private static final int CSIZE = 64;    //闪光/火球贴图尺寸
	private static final float LIFE = 0.9f;

	private static SmartTexture ringTexture;
	private static SmartTexture glowTexture;

	private final int cell;
	private final int radiusCells;
	private final float maxR;       //波及半径（像素）

	private final Image flash;      //白热闪光
	private final Image ringInner;  //金白内环
	private final Image ringOuter;  //橙红外环
	private final Image fireball;   //橙红火团
	private final ArrayList<Integer> blastCells = new ArrayList<>();

	private float t = 0f;
	private int secondaryWave = 0;

	/** cell=爆炸中心格；radiusCells=波及半径（格），决定环的最大扩散尺寸。 */
	public static void show(int cell, int radiusCells){
		if (Dungeon.level == null) return;

		GameScene.effect(new MechaSelfDestructFx(cell, radiusCells));

		//中心爆裂粒子
		CellEmitter.center(cell).burst(BlastParticle.FACTORY, 50);
		CellEmitter.center(cell).burst(SmokeParticle.FACTORY, 30);
		CellEmitter.center(cell).burst(SparkParticle.FACTORY, 26);

		//外圈 8 邻格闪爆
		for (int i : PathFinder.NEIGHBOURS9){
			int c = cell + i;
			if (c >= 0 && c < Dungeon.level.length()){
				CellEmitter.get(c).burst(BlastParticle.FACTORY, 6);
			}
		}

		//镜头震动：范围越大震得越狠
		Camera.main.shake(6f + radiusCells * 0.5f, 0.35f);
	}

	private MechaSelfDestructFx(int cell, int radiusCells){
		super();

		this.cell = cell;
		this.radiusCells = radiusCells;
		this.maxR = (radiusCells + 0.5f) * DungeonTilemap.SIZE;

		int w = Dungeon.level.width();
		float cx = (cell % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
		float cy = (cell / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;

		//波及圈内的可爆炸格（供二层小爆点使用）
		for (int c = 0; c < Dungeon.level.length(); c++){
			if (Dungeon.level.solid[c]) continue;
			if (Dungeon.level.distance(cell, c) <= radiusCells && c != cell){
				blastCells.add(c);
			}
		}

		flash = centered(glowSheet(), cx, cy);
		ringInner = centered(ringSheet(), cx, cy);
		ringOuter = centered(ringSheet(), cx, cy);
		fireball = centered(glowSheet(), cx, cy);

		ringOuter.tint(0xFF6A28, 0.85f);   //橙红外环
		fireball.tint(0xFF8A30, 0.9f);     //橙红火团

		ringInner.visible = false;
		ringOuter.visible = false;
		fireball.visible = false;

		add(flash);
		add(fireball);
		add(ringInner);
		add(ringOuter);
	}

	private static Image centered(SmartTexture tex, float cx, float cy){
		Image img = new Image(tex);
		img.origin.set(tex.width / 2f, tex.height / 2f);
		img.x = cx - tex.width / 2f;
		img.y = cy - tex.height / 2f;
		return img;
	}

	@Override
	public void update(){
		super.update();

		t += Game.elapsed;

		//1) 白热闪光：0~0.18s，快速膨胀淡出
		float uFlash = Math.min(1f, t / 0.18f);
		flash.scale.set(0.15f + uFlash * (maxR / CSIZE * 2f)); //贴图半径=CSIZE/2
		flash.alpha(1f - uFlash * uFlash);

		//2) 内环：0.04~0.5s
		if (t >= 0.04f && !ringInner.visible){
			ringInner.visible = true;
		}
		if (ringInner.visible){
			float u = Math.min(1f, (t - 0.04f) / 0.46f);
			ringInner.scale.set(0.12f + u * (maxR * 0.95f / RRADIUS));
			ringInner.alpha(0.95f * (1f - u) * (1f - u * 0.3f));
		}

		//3) 外环：0.08~0.78s，扩散更远
		if (t >= 0.08f && !ringOuter.visible){
			ringOuter.visible = true;
		}
		if (ringOuter.visible){
			float u = Math.min(1f, (t - 0.08f) / 0.7f);
			ringOuter.scale.set(0.12f + u * (maxR * 1.3f / RRADIUS));
			ringOuter.alpha(0.75f * (1f - u));
		}

		//4) 火球余烬：0.06~0.8s，缓慢扩散后淡出
		if (t >= 0.06f && !fireball.visible){
			fireball.visible = true;
		}
		if (fireball.visible){
			float u = Math.min(1f, (t - 0.06f) / 0.74f);
			fireball.scale.set(0.2f + (float) Math.sqrt(u) * (maxR * 1.1f / CSIZE));
			fireball.alpha(0.55f * (1f - u));
		}

		//5) 二层小爆点：0.16s / 0.34s 各补 4~6 格
		if (secondaryWave < 2 && t >= 0.16f + secondaryWave * 0.18f && !blastCells.isEmpty()){
			secondaryWave++;
			int n = 4 + Random.Int(3);
			for (int i = 0; i < n && !blastCells.isEmpty(); i++){
				int c = blastCells.remove(Random.Int(blastCells.size()));
				CellEmitter.center(c).burst(BlastParticle.FACTORY, 8);
				CellEmitter.get(c).burst(SmokeParticle.FACTORY, 4);
			}
		}

		if (t >= LIFE){
			killAndErase();
		}
	}

	/** 冲击环贴图：白金色环，透明中心。 */
	private static SmartTexture ringSheet(){
		if (ringTexture == null){
			Pixmap pixmap = new Pixmap(RSIZE, RSIZE, Pixmap.Format.RGBA8888);
			int c = RSIZE / 2;
			for (int y = 0; y < RSIZE; y++){
				for (int x = 0; x < RSIZE; x++){
					float d = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c));
					if (d > RRADIUS) continue;
					float u = d / RRADIUS;
					if (u > 0.86f){
						pixmap.setColor(0.62f, 0.20f, 0.06f, (u - 0.86f) / 0.14f * 0.75f); //深橙描边
						pixmap.drawPixel(x, y);
					} else if (u > 0.66f){
						pixmap.setColor(1f, 0.55f, 0.16f, 0.9f);                          //橙
						pixmap.drawPixel(x, y);
					} else if (u > 0.48f){
						pixmap.setColor(1f, 0.82f, 0.38f, 0.95f);                         //金
						pixmap.drawPixel(x, y);
					} else if (u > 0.36f){
						pixmap.setColor(1f, 0.97f, 0.82f, (0.48f - u) / 0.12f);           //白金内缘
						pixmap.drawPixel(x, y);
					}
					//内圈透明
				}
			}
			ringTexture = new SmartTexture(pixmap);
		}
		return ringTexture;
	}

	/** 闪光/火球贴图：中心白热 → 金 → 透明（径向渐变圆）。 */
	private static SmartTexture glowSheet(){
		if (glowTexture == null){
			Pixmap pixmap = new Pixmap(CSIZE, CSIZE, Pixmap.Format.RGBA8888);
			int c = CSIZE / 2;
			for (int y = 0; y < CSIZE; y++){
				for (int x = 0; x < CSIZE; x++){
					float d = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c)) / (CSIZE / 2f);
					if (d > 1f) continue;
					float a = 1f - d;
					if (d < 0.32f){
						pixmap.setColor(1f, 1f, 0.95f, a);                              //白热核心
					} else if (d < 0.62f){
						pixmap.setColor(1f, 0.86f, 0.42f, a * 0.95f);                   //金
					} else {
						pixmap.setColor(1f, 0.45f, 0.12f, a * 0.75f);                   //橙红外焰
					}
					pixmap.drawPixel(x, y);
				}
			}
			glowTexture = new SmartTexture(pixmap);
		}
		return glowTexture;
	}
}

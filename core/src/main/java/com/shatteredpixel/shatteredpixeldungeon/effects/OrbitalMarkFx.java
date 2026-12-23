/*
 * 机甲驾驶员·轨道炮区域标记视觉（2026-11-27，候选特效：用户审核对象）。
 *
 * 机制参照 MechOrbRing 单例同步：OrbitalStrikeTracker 每回合/读档时调 sync(tracker)，
 * 在标记区域每格绘制半透明标记（中心 3×3 全额 = 亮红，外圈 50% = 淡红——用户口径
 * 「标记颜色更淡」）；爆破次数用尽/变身结束（clearAll detach tracker）时清除。
 * 纯表现，不参与数值结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

import java.util.ArrayList;

public class OrbitalMarkFx extends Group {

	private static final int SIZE = 16;

	private static OrbitalMarkFx instance;
	private static SmartTexture markSheet;
	private static TextureFilm markFilm;    //帧 0 = 亮红（全额）；帧 1 = 淡红（50%）
	/** 是否绑定到机甲轨道炮 tracker（true=每帧检查 tracker 消失自动清理；false=由调用方显式 removeMark）。 */
	private static boolean boundToMecha = true;

	private final Image[] marks;
	private final ArrayList<Integer> region = new ArrayList<>();
	private final ArrayList<Integer> full = new ArrayList<>();

	private OrbitalMarkFx(){
		//标记贴图（一次性生成两张 16×16：亮红 / 淡红）
		if (markSheet == null){
			com.badlogic.gdx.graphics.Pixmap pixmap =
					new com.badlogic.gdx.graphics.Pixmap(SIZE * 2, SIZE, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
			//帧 0：亮红（全额）
			for (int y = 0; y < SIZE; y++){
				for (int x = 0; x < SIZE; x++){
					boolean border = (x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1);
					if (border){
						pixmap.setColor(1f, 0.35f, 0.25f, 0.95f);
					} else {
						pixmap.setColor(1f, 0.30f, 0.20f, 0.30f);
					}
					pixmap.drawPixel(x, y);
				}
			}
			//帧 1：淡红（50%）
			for (int y = 0; y < SIZE; y++){
				for (int x = 0; x < SIZE; x++){
					boolean border = (x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1);
					if (border){
						pixmap.setColor(1f, 0.55f, 0.45f, 0.55f);
					} else {
						pixmap.setColor(1f, 0.50f, 0.40f, 0.14f);
					}
					pixmap.drawPixel(SIZE + x, y);
				}
			}
			markSheet = new SmartTexture(pixmap);
			markFilm = new TextureFilm(markSheet, SIZE, SIZE);
		}

		marks = new Image[Dungeon.level.length()];
		for (int i = 0; i < marks.length; i++){
			marks[i] = null;
		}
	}

	/** 由 OrbitalStrikeTracker.setup / 读档恢复时调用（每回合爆破后自动按 tracker 状态刷新）。 */
	public static void sync(MechaSkills.OrbitalStrikeTracker tracker){
		if (tracker == null || Dungeon.level == null){
			removeMark();
			return;
		}
		syncCellsInternal(tracker.regionCells, tracker.fullCells, true);
	}

	/**
	 * 通用标记（2026-12-01）：变怪物挑战·蕴魔机器人「轰击」的 3×3 落点标记。
	 * 与机甲轨道炮共用贴图与刷新逻辑；清理由调用方显式 {@link #removeMark()}。
	 */
	public static void syncCells(java.util.List<Integer> regionCells, java.util.List<Integer> fullCells){
		syncCellsInternal(regionCells, fullCells, false);
	}

	private static void syncCellsInternal(java.util.List<Integer> regionCells, java.util.List<Integer> fullCells,
			boolean mechaBound){
		if (regionCells == null || regionCells.isEmpty() || Dungeon.level == null){
			removeMark();
			return;
		}
		boundToMecha = mechaBound;
		com.watabou.noosa.Group anchor = HeroAnchor.get();
		if (anchor == null){
			removeMark();
			return;
		}
		//场景重建（换层/读档/死亡重开）后旧实例已脱离父节点：必须重建，
		//否则标记会被加到已销毁的组里，界面整局都不再显示（2026-12-01 复查修复）
		if (instance == null || instance.parent == null){
			removeMark();
			instance = new OrbitalMarkFx();
			anchor.add(instance);
		}
		instance.region.clear();
		instance.full.clear();
		instance.region.addAll(regionCells);
		if (fullCells != null){
			instance.full.addAll(fullCells);
		}
		instance.refresh();
	}

	/** 每回合爆破后 / tracker detach 时清除。 */
	public static void removeMark(){
		if (instance != null){
			instance.killAndErase();
			instance = null;
		}
	}

	private void refresh(){
		//回收旧标记
		for (int i = 0; i < marks.length; i++){
			if (marks[i] != null){
				marks[i].killAndErase();
				marks[i] = null;
			}
		}
		//重建标记
		for (int cell : region){
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Image mark = new Image(markSheet);
			mark.frame(markFilm.get(full.contains(cell) ? 0 : 1));
			int w = Dungeon.level.width();
			mark.x = (cell % w) * DungeonTilemap.SIZE;
			mark.y = (cell / w) * DungeonTilemap.SIZE;
			marks[cell] = mark;
			add(mark);
		}
	}

	@Override
	public void update(){
		super.update();
		//tracker 消失（次数用尽/变身结束/死亡）→ 清除标记
		//（通用标记 boundToMecha=false 时由调用方 removeMark；英雄死亡/场景清理兜底）
		if (!boundToMecha){
			if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
				removeMark();
			}
			return;
		}
		MechaSkills.OrbitalStrikeTracker tracker = null;
		if (Dungeon.hero != null){
			tracker = Dungeon.hero.buff(MechaSkills.OrbitalStrikeTracker.class);
		}
		if (tracker == null || region.isEmpty()){
			removeMark();
		}
	}

	/** 场景锚点：取英雄 sprite 的父层（与 MechOrbRing 同口径，保证层级正确）。 */
	private static final class HeroAnchor {
		static com.watabou.noosa.Group get(){
			if (Dungeon.hero == null || Dungeon.hero.sprite == null) return null;
			return Dungeon.hero.sprite.parent;
		}
	}
}

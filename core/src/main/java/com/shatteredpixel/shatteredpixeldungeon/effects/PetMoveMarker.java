/*
 * 宝可梦模式·宠物移动落点标记
 *
 * 玩家点地命令宠物前往某个格子时：
 *   - 该格显示白色描边；
 *   - 格子正上方显示一个白色/金色三角标记，轻微上下浮动；
 *   - 宠物抵达、被改为跟随/指定目标、换宠、死亡或收起时自动淡出消失。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class PetMoveMarker extends Group {

	private static final int COLOR_LINE = 0xFFFFFFFF;
	private static final int COLOR_TRI  = 0xFFFFF27A;

	private static PetMoveMarker current;

	private TamedMob pet;
	private int cell;

	private ColorBlock[] lines = new ColorBlock[4];
	private Image triangle;

	private float baseTriY;
	private float time = 0f;
	private float fadeIn = 0f;
	private float fadeOut = -1f;

	public static void show( TamedMob pet, int cell ){
		clear( null );
		if (pet == null || pet.sprite == null || pet.sprite.parent == null) return;

		PetMoveMarker marker = new PetMoveMarker( pet, cell );
		pet.sprite.parent.add( marker );
		current = marker;
	}

	/** 每回合保底：读档/场景重建后把仍在执行的移动标记补回来。 */
	public static void ensure( TamedMob pet, int cell ){
		if (current != null && current.pet == pet && current.cell == cell) return;
		show( pet, cell );
	}

	/** pet 为 null 时清掉任意标记。 */
	public static void clear( TamedMob pet ){
		if (current != null && (pet == null || current.pet == pet)){
			current.killAndErase();
			current = null;
		}
	}

	private PetMoveMarker( TamedMob pet, int cell ){
		this.pet = pet;
		this.cell = cell;

		PointF p = DungeonTilemap.tileToWorld( cell );
		float size = DungeonTilemap.SIZE;

		//白色格子描边（1px 四条边）
		lines[0] = new ColorBlock( size, 1, COLOR_LINE );
		lines[0].x = p.x; lines[0].y = p.y;
		lines[1] = new ColorBlock( size, 1, COLOR_LINE );
		lines[1].x = p.x; lines[1].y = p.y + size - 1;
		lines[2] = new ColorBlock( 1, size, COLOR_LINE );
		lines[2].x = p.x; lines[2].y = p.y;
		lines[3] = new ColorBlock( 1, size, COLOR_LINE );
		lines[3].x = p.x + size - 1; lines[3].y = p.y;
		for (ColorBlock line : lines){
			line.alpha( 0f );
			add( line );
		}

		//三角标记：用现有的向上箭头图标，旋转 180° 指向落点
		triangle = Icons.get( Icons.CHEVRON );
		triangle.hardlight( COLOR_TRI );
		triangle.origin.set( triangle.width() / 2f, triangle.height() / 2f );
		triangle.angle = 180f;
		triangle.x = p.x + (size - triangle.width()) / 2f;
		baseTriY = p.y - triangle.height() - 2f;
		triangle.y = baseTriY;
		triangle.alpha( 0f );
		add( triangle );
	}

	@Override
	public void update(){
		super.update();

		time += Game.elapsed;

		boolean active = pet != null && pet.isAlive()
				&& pet.sprite != null && pet.sprite.parent != null
				&& pet.isMovingToDestination()
				&& pet.destinationCell() == cell
				&& pet.pos != cell;

		if (active){
			fadeOut = -1f;
			fadeIn = Math.min( 1f, fadeIn + Game.elapsed * 8f );
		} else {
			if (fadeOut < 0f) fadeOut = 0f;
			fadeOut += Game.elapsed;
		}

		float alpha = fadeIn;
		if (fadeOut >= 0f){
			alpha *= Math.max( 0f, 1f - fadeOut / 0.25f );
		}

		for (ColorBlock line : lines){
			if (line != null) line.alpha( alpha );
		}
		if (triangle != null){
			triangle.alpha( alpha );
			triangle.y = baseTriY + (float)Math.sin( time * 4f ) * 1.5f;
		}

		if (fadeOut >= 0.25f){
			clear( pet );
		}
	}
}

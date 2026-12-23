/*
 * 虾哥地牢 · 机关师：投矛塔精灵。
 *
 * tower_spear.png 200×300/帧，3 个等级各 1 帧静态塔身（等级偏移 lv-1）。
 * 投手单独一层：spear_unit.png 85×55/帧，每级 4 帧（0 待机、1 蓄力、2 掷出、3 收势）。
 * 投手 Image 挂在 MobSprite 所在的 mobs 层，按塔身脚底锚点（参考工程 SPEAR_AT）
 * 每帧跟随定位；zap() 时播一遍 4 帧再回待机。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;

public class SpearTowerSprite extends ElfTowerSprite {

	private static final String UNIT_FILE = "sprites/elfdefense/spear_unit.png";
	/** 投手帧（85×55）里的脚底中心与身体高度，取自参考工程实测值。 */
	private static final float UNIT_FEET_X = 27.5f;
	private static final float UNIT_FEET_Y = 52.5f;
	private static final float UNIT_BODY_H = 42.5f;
	/** 投手视觉高度严格按用户标注：塔身帧 300px 对应框高 91px ≈ 0.49 格。 */
	private static final float UNIT_VISUAL_HEIGHT = DungeonTilemap.SIZE * 0.49f;
	/** 每级塔身帧里投手的脚底像素位置：按标注框底边（L1 y=91）重算，并保持三级偏移一致。 */
	private static final int[][] UNIT_AT = { { 98, 91 }, { 98, 80 }, { 98, 166 } };
	private static final int UNIT_FRAMES = 4;
	private static final float THROW_FPS = 12f;

	private TextureFilm unitFrames;
	private Image unit;
	private int unitLevel = 1;
	private boolean throwing = false;
	private float throwTime = 0f;

	public SpearTowerSprite(){
		super( "sprites/elfdefense/tower_spear.png", 200, 300, 0, 1f );
	}

	@Override
	public void link( Char ch ){
		super.link( ch );
		ensureUnit();
		positionUnit();
	}

	@Override
	public void update(){
		super.update();

		if (unit == null){
			ensureUnit();
			if (unit == null){
				return;
			}
		}

		if (ch != null && !throwing){
			int lv = clampedLevel( ch );
			if (lv != unitLevel){
				unitLevel = lv;
				unit.frame( unitFrames.get( unitOffset( unitLevel ) ) );
			}
		}

		if (throwing){
			throwTime += Game.elapsed;
			int step = (int)(throwTime * THROW_FPS);
			if (step >= UNIT_FRAMES){
				throwing = false;
				throwTime = 0f;
				unit.frame( unitFrames.get( unitOffset( unitLevel ) ) );
			} else {
				unit.frame( unitFrames.get( unitOffset( unitLevel ) + step ) );
			}
		}

		positionUnit();
		unit.visible = visible && (ch == null || ch.isAlive());
		unit.am = am;
		unit.aa = aa;
	}

	@Override
	public synchronized void zap( int cell, Callback callback ){
		super.zap( cell, callback );
		if (unit != null){
			throwing = true;
			throwTime = 0f;
		}
	}

	@Override
	public void onComplete( Animation anim ){
		super.onComplete( anim );
		//塔身静态：死亡时直接收起投手层，避免它单独留在原地
		if (anim == die){
			killUnit();
		}
	}

	@Override
	public void kill(){
		killUnit();
		super.kill();
	}

	@Override
	public void destroy(){
		killUnit();
		super.destroy();
	}

	private void ensureUnit(){
		if (unit != null || parent == null || ch == null){
			return;
		}
		unitFrames = new TextureFilm( UNIT_FILE, 85, 55 );

		unit = new Image( UNIT_FILE );
		unit.texture.filter( Texture.LINEAR, Texture.LINEAR );
		float s = UNIT_VISUAL_HEIGHT / UNIT_BODY_H;
		unit.scale.set( s, s );

		unitLevel = clampedLevel( ch );
		unit.frame( unitFrames.get( unitOffset( unitLevel ) ) );
		unit.visible = visible;

		parent.add( unit );
	}

	/** 投手层每帧跟随塔身左上角；脚底锚点按塔身帧像素 × 塔身缩放。 */
	private void positionUnit(){
		if (unit == null){
			return;
		}
		int lv = Math.max( 1, Math.min( 3, unitLevel ) );
		float towerScale = scale.x;
		float unitScale = unit.scale.x;
		unit.x = x + UNIT_AT[lv - 1][0] * towerScale - UNIT_FEET_X * unitScale;
		unit.y = y + UNIT_AT[lv - 1][1] * towerScale - UNIT_FEET_Y * unitScale;
	}

	private int unitOffset( int level ){
		return (Math.max( 1, Math.min( 3, level )) - 1) * UNIT_FRAMES;
	}

	private void killUnit(){
		if (unit != null){
			unit.killAndErase();
			unit = null;
		}
		throwing = false;
		throwTime = 0f;
	}
}

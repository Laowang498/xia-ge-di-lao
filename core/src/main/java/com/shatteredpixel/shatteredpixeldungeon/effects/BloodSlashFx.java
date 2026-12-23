/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条「血色斩击」(62) 命中特效：穿透的血色刀光（玩家提供素材 攻击剑刃.png，48x28 = 3 帧 16x28）。
 * 按用户要求**原样使用、不翻转**。纯表现，播放完毕自行销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class BloodSlashFx extends MovieClip {

	private static final int FW = 16;
	private static final int FH = 28;
	private static final int FPS = 14;

	private static TextureFilm film;
	private static Animation anim;
	private PointF travelStart;
	private PointF travelDelta;
	private float travelDuration;
	private float travelStartTime;

	public BloodSlashFx(){
		super( Assets.Sprites.BLOOD_SLASH );
		if (film == null){
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2 );
		}
		play( anim, true );
	}

	@Override
	public void update(){
		super.update();
		if (travelStart != null) {
			float p = (Game.timeTotal - travelStartTime) / travelDuration;
			if (p >= 1f) {
				killAndErase();
				return;
			}
			x = travelStart.x + travelDelta.x * p - FW / 2f;
			y = travelStart.y + travelDelta.y * p - FH / 2f;
			return;
		}
		if (finished){
			killAndErase();
		}
	}

	/** 在目标单位所在格播放一次血色刀光。 */
	public static void show( Char ch ){
		if (ch == null || Dungeon.hero == null || Dungeon.level == null) return;
		Group parent = (ch.sprite != null && ch.sprite.parent != null)
				? ch.sprite.parent
				: (Dungeon.hero.sprite != null ? Dungeon.hero.sprite.parent : null);
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( ch.pos );
		BloodSlashFx fx = new BloodSlashFx();
		fx.x = c.x - FW / 2f;
		fx.y = c.y - FH / 2f;
		parent.add( fx );
	}

	/**
	 * BOSS「血色斩」用的大型刀光：可指定放大倍率与朝向。
	 * 以格中心为旋转/缩放锚点，angle 为度（0 = 原图竖直刀光）。
	 */
	public static void show( int cell, float scale, float angleDeg ){
		if (Dungeon.hero == null || Dungeon.level == null) return;
		Group parent = (Dungeon.hero.sprite != null) ? Dungeon.hero.sprite.parent : null;
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( cell );
		BloodSlashFx fx = new BloodSlashFx();
		fx.origin.set( FW / 2f, FH / 2f );
		fx.x = c.x - FW / 2f;
		fx.y = c.y - FH / 2f;
		fx.scale.set( scale );
		fx.angle = angleDeg;
		parent.add( fx );
	}

	/** 从起点格向目标格发射大型血色刀光，纯表现，不改变伤害结算。 */
	public static void show( int fromCell, int toCell, float scale ){
		if (Dungeon.hero == null || Dungeon.level == null || fromCell == toCell) return;
		Group parent = (Dungeon.hero.sprite != null) ? Dungeon.hero.sprite.parent : null;
		if (parent == null) return;

		PointF from = DungeonTilemap.raisedTileCenterToWorld( fromCell );
		PointF to = DungeonTilemap.raisedTileCenterToWorld( toCell );
		float dx = to.x - from.x;
		float dy = to.y - from.y;
		float dist = (float)Math.sqrt( dx * dx + dy * dy );
		if (dist <= 0f) return;

		BloodSlashFx fx = new BloodSlashFx();
		fx.travelStart = from;
		fx.travelDelta = new PointF( dx, dy );
		fx.travelDuration = Math.max( 0.12f, dist / 220f );
		fx.travelStartTime = Game.timeTotal;
		fx.origin.set( FW / 2f, FH / 2f );
		fx.scale.set( scale );
		fx.angle = (float)Math.toDegrees( Math.atan2( dy, dx ) ) + 90f;
		fx.play( anim, true );
		fx.x = from.x - FW / 2f;
		fx.y = from.y - FH / 2f;
		parent.add( fx );
	}
}

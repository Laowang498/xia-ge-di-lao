/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条「圣剑打击」(61) 命中特效：炽天使之剑（剑锋朝下）自天而落 → 落地十字爆闪 + 粒子飘散。
 * 素材 32x32/帧、14 帧横排（见 icon_gen/gen_new_affix_effects.py）。纯表现，播放完毕自行销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class HolySwordFx extends MovieClip {

	private static final int FW = 32;
	private static final int FH = 32;
	private static final int FPS = 22;
	private static final float GROUND = 27f;   //图集内剑尖落点（像素）——用于把爆闪对齐地块中心

	private static TextureFilm film;
	private static Animation anim;

	public HolySwordFx(){
		super( Assets.Sprites.HOLY_SWORD );
		if (film == null){
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film,
					0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13 );
		}
		play( anim, true );
	}

	@Override
	public void update(){
		super.update();
		if (finished){
			killAndErase();
		}
	}

	/** 在目标单位所在格播放一次；找不到可用父节点时静默跳过。 */
	public static void show( Char ch ){
		if (ch == null) return;
		Group parent = (ch.sprite != null) ? ch.sprite.parent : null;
		showAtCell( ch.pos, parent );
	}

	/** 在指定地块播放（十字范围重复用）。 */
	public static void showAt( int cell ){
		showAtCell( cell, null, 1f );
	}

	/** 在指定地块播放，并指定体积缩放（「裁决之光」逐格前进时每格 +5%）。 */
	public static void showAt( int cell, float scale ){
		showAtCell( cell, null, scale );
	}

	/** 本图集剑落地的时刻（第 6 帧起是十字爆闪；22fps）——外部大招按它对齐伤害结算 */
	public static final float LAND_TIME = 6f / FPS;

	/** 图集总时长（14 帧，落点之后还有爆闪 + 粒子飘散） */
	public static final float TOTAL_TIME = 14f / FPS;

	/**
	 * 放大版光剑（德玛西亚「巨型光剑从天而降」用）：按「剑尖 = 地块中心」对齐，
	 * 缩放从左上角展开，所以 y 要减去 GROUND*scale，否则放大后剑尖会落到地面以下。
	 *
	 * @return 放好的特效（播放完自行销毁）；没有可用父节点时返回 null
	 */
	public static HolySwordFx spawnAt( int cell, float scale, Group parent ){
		if (parent == null || Dungeon.level == null) return null;
		PointF c = DungeonTilemap.raisedTileCenterToWorld( cell );
		HolySwordFx fx = new HolySwordFx();
		fx.scale.set( scale );
		fx.x = c.x - FW * scale / 2f;
		fx.y = c.y - GROUND * scale;
		parent.add( fx );
		return fx;
	}

	private static void showAtCell( int cell, Group preferParent ){
		showAtCell( cell, preferParent, 1f );
	}

	private static void showAtCell( int cell, Group preferParent, float scale ){
		if (Dungeon.hero == null || Dungeon.level == null) return;
		Group parent = preferParent;
		if (parent == null && Dungeon.hero.sprite != null){
			parent = Dungeon.hero.sprite.parent;
		}
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( cell );
		HolySwordFx fx = new HolySwordFx();
		float w = FW * scale;
		fx.x = c.x - w / 2f;
		fx.y = c.y - GROUND;
		if (scale != 1f){
			fx.scale.set( scale, scale );
		}
		parent.add( fx );
	}
}

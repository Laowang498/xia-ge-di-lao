/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木板精灵（观察者模式·精品陷阱「木板」）：直接借用障碍房那道木栅栏的贴图。
 *
 * 玩家口径 2026-10-31：「模型参考障碍房的障碍」→ 有栅栏房、用火药药水烧掉的那道木栅栏
 * 就是 Terrain.BARRICADE，它的贴图不在怪物图集里，而在 environment/terrain_features.png 上：
 * TerrainFeaturesTilemap.getTileVisual 对 `tile == Terrain.BARRICADE` 返回 `base + 6`，
 * base = 128 + 16*stage（stage 0~4 各有一套美术）。这里固定用 stage 0 那一帧（128+6），
 * 不随楼层换美术 —— 木板是玩家放的陷阱，不该因为楼层不同长得不一样。
 *
 * 结构照抄 IceBlockSprite：全部动画共用同一帧（静止），die 也必须给，否则
 * Char.die → CharSprite.die → play(die) 会空指针。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class WoodenPlankSprite extends MobSprite {

	/** terrain_features.png（16 列 16 行、每格 16x16）里木栅栏的帧下标：第 8 行第 6 列。 */
	public static final int BARRICADE_FRAME = 128 + 6;

	public WoodenPlankSprite() {
		super();

		texture( Assets.Environment.TERRAIN_FEATURES );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, true );
		idle.frames( frames, BARRICADE_FRAME );

		//木板不动、不攻击：仍给出同帧动画，避免任何播放路径取到 null
		run = new Animation( 1, true );
		run.frames( frames, BARRICADE_FRAME );

		attack = new Animation( 1, false );
		attack.frames( frames, BARRICADE_FRAME );

		die = new Animation( 1, false );
		die.frames( frames, BARRICADE_FRAME );

		play( idle );
	}
}

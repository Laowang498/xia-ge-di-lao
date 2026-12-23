/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

/**
 * 食人花精灵（紫色，Plant3 第3排取帧）。
 * 贴图布局：64×64/帧；第1行 idle 4帧(0-3) + attack 7帧(4-10)；第2行 death 10帧(11-20)。
 * 大嘴食人花换贴图复用同布局（BigMouthPlantSprite）。
 */
public class PiranhaPlantSprite extends MobSprite {

	public PiranhaPlantSprite() {
		this( Assets.Sprites.PIRANHA_PLANT );
	}

	protected PiranhaPlantSprite( String texture ) {
		super();

		texture( texture );

		TextureFilm frames = new TextureFilm( texture, 64, 64 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		//植物移动不迈步：移动复用待机动画
		run = new Animation( 6, true );
		run.frames( frames, 0, 1, 2, 3 );

		attack = new Animation( 15, false );
		attack.frames( frames, 4, 5, 6, 7, 8, 9, 10 );

		die = new Animation( 8, false );
		die.frames( frames, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 );

		play( idle );

		//2026-11-04 二次调整：帧素材 64×64，花体内容仅约 32×39（帧内底部 y=51）。
		//scale 0.4 后内容高约 15.6px，与玩家(约16px)同大；
		//落格锚点在 worldToCamera 覆写中按 scale+内容底边补偿（否则按未缩放 height 计算会悬空）。
		scale.set( 0.4f, 0.4f );
	}

	/** 花体内容底部在 64×64 帧内的 y 像素（实测 bbox：食人花/大嘴 均为 51）。 */
	private static final float CONTENT_BOTTOM = 51f;

	//2026-11-04 BUG修复：CharSprite.worldToCamera 用未缩放 height() 做底边对齐，
	//scale 缩放的精灵会被抬高而"悬空"。这里按 缩放后内容底边 重算锚点。
	@Override
	public PointF worldToCamera( int cell ) {
		final int csize = DungeonTilemap.SIZE;
		return new PointF(
				PixelScene.align( Camera.main,
						((cell % Dungeon.level.width()) + 0.5f) * csize - width() * 0.5f ),
				PixelScene.align( Camera.main,
						((cell / Dungeon.level.width()) + 1.0f) * csize
								- CONTENT_BOTTOM * scale.y - csize * perspectiveRaise )
		);
	}

	@Override
	public int blood() {
		return 0xFF4C7A2B;   //草绿色汁液
	}
}

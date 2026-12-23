/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 水晶巨蝎精灵（CrystalScorpionSprite）：贴图 crystal_scorpion.png（187x17，17x17，11 帧）。
 * 结构骨架取自游戏原版巨蝎（scorpio.png 第 0 行帧 0~10），逐像素重映射为
 * 水晶螃蟹家族冰蓝色板 + 顶部冰棱高光（生成脚本 docs/水晶巨蝎/gen_crystal_scorpion.py）。
 * 帧布局完全沿用原版巨蝎：待机 0,1,2 / 攻击 3,4 / 移动 5,6 / 死亡 7,8,9,10。
 *
 * 远程（水晶激光）表现：播放攻击动画 + 从身体中心向目标发射冰蓝光束
 * （Beam.LightRay + RAY 音效）；伤害在动画播完后由回调结算
 * （同酸液僵尸/水晶灵簇模式：避免在 doAttack 同帧调用 next() 造成双排程）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class CrystalScorpionSprite extends MobSprite {

	public CrystalScorpionSprite() {
		super();

		texture( Assets.Sprites.CRYSTAL_SCORPION );

		TextureFilm frames = new TextureFilm( texture, 17, 17 );

		idle = new Animation( 12, true );
		idle.frames( frames, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 1, 2, 1, 2 );

		run = new Animation( 8, true );
		run.frames( frames, 5, 5, 6, 6 );

		attack = new Animation( 15, false );
		attack.frames( frames, 0, 3, 4 );

		zap = attack.clone();

		die = new Animation( 12, false );
		die.frames( frames, 0, 7, 8, 9, 10 );

		play( idle );
	}

	//水晶生物体液：冰蓝色（与水晶螃蟹一致，保持家族统一）
	@Override
	public int blood() {
		return 0xFFA8E0FC;
	}

	//水晶激光：光束即时发射（视觉），伤害在攻击动画播完后回调结算
	@Override
	public void zap( int cell ) {

		Beam ray = new Beam.LightRay( center(), DungeonTilemap.raisedTileCenterToWorld( cell ) );
		ray.hardlight( blood() & 0x00FFFFFF );
		parent.add( ray );
		Sample.INSTANCE.play( Assets.Sounds.RAY );

		super.zap( cell, new Callback() {
			@Override
			public void call() {
				((CrystalScorpion)ch).onZapComplete();
			}
		} );
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}
}
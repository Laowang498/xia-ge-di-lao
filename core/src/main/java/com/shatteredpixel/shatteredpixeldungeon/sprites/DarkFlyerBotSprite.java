/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗飞行机器人精灵（DarkFlyerBotSprite）：贴图 dark_flyer_bot.png（480x20，16x20，30 帧）。
 * 帧布局：0-6 悬浮（素材为匀速上升，播放时乒乓形成上下漂浮）/ 7-12 移动（推进器光晕）/
 *          13-22 攻击（能量弧张大）/ 23-29 死亡（解体，取素材偶数帧）。
 * 帧高 20 且底部留 3 行空白 —— 与原版蝠/蝇群一致的"悬浮留白"，重排时保留了上升位移。
 * 远程表现：攻击动画 + 枪口火光（bot_flash.png 帧 7-13）+ 火焰粒子弹道；
 *          集群导弹 = 主弹（满伤）+ 左右两侧格各一枚（50% 伤害），三枚各自独立结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.effects.BotMuzzleFlash;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class DarkFlyerBotSprite extends DarkBotSprite {

	public DarkFlyerBotSprite() {
		super();

		texture( Assets.Sprites.DARK_FLYER_BOT );

		TextureFilm frames = new TextureFilm( texture, 16, 20 );

		//悬浮起伏：7 帧上升 + 乒乓回落
		idle = new Animation( 20, true );
		idle.frames( frames, 0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1 );

		run = new Animation( 12, true );
		run.frames( frames, 7, 8, 9, 10, 11, 12 );

		attack = new Animation( 20, false );
		attack.frames( frames, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22 );

		zap = attack.clone();

		die = new Animation( 12, false );
		die.frames( frames, 23, 24, 25, 26, 27, 28, 29 );

		play( idle );
	}

	//普通单发：攻击动画 + 枪口火光 + 火焰粒子弹道（到达后回调结算）
	@Override
	public void zap( int cell ) {

		super.zap( cell );

		BotMuzzleFlash.show( center(), cell, BotMuzzleFlash.FLYER );

		MagicMissile.boltFromChar( parent, MagicMissile.FIRE, this, cell, new Callback() {
			@Override
			public void call() {
				((DarkFlyerBot)ch).onZapComplete();
			}
		} );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	/**
	 * 集群导弹：主弹（自身→目标，落地回调结算满伤 + 5 回合灼烧）
	 * + 左右两侧格各一枚（50% 伤害 + 2 回合灼烧，落地各自回调）。
	 * 侧格越界（地图边缘）时退回自身格；侧格为墙/被占仅影响视觉，不影响结算。
	 */
	public void clusterZap( int cell ) {

		super.zap( cell );

		BotMuzzleFlash.show( center(), cell, BotMuzzleFlash.FLYER );

		//主弹
		MagicMissile.boltFromChar( parent, MagicMissile.FIRE, this, cell, new Callback() {
			@Override
			public void call() {
				((DarkFlyerBot)ch).onClusterZapComplete();
			}
		} );

		//侧弹：左右两侧格
		int w = Dungeon.level.width();
		int left  = (ch.pos % w > 0)     ? ch.pos - 1 : ch.pos;
		int right = (ch.pos % w < w - 1) ? ch.pos + 1 : ch.pos;
		boltFromCell( left,  cell );
		boltFromCell( right, cell );

		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	//从任意格发射火焰粒子弹（起点=该格瓦片中心；用于集群导弹的左右侧弹）
	private void boltFromCell( int fromCell, int toCell ) {
		if (parent == null) return;
		MagicMissile missile = (MagicMissile)parent.recycle( MagicMissile.class );
		missile.reset( MagicMissile.FIRE,
				DungeonTilemap.raisedTileCenterToWorld( fromCell ),
				DungeonTilemap.raisedTileCenterToWorld( toCell ),
				new Callback() {
					@Override
					public void call() {
						((DarkFlyerBot)ch).onSideBoltResolved();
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
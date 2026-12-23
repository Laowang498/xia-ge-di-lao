/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗机器人枪口火光（一次性特效，素材来自用户提供的 flash_walk / flash_air 表）
 * 帧布局：bot_flash.png 16x8 x 14 帧 —— 0~6 = 黑暗行走机器人；7~13 = 黑暗飞行机器人。
 * 播放一遍即自毁；由 DarkBotSprite 在开火时以"机体中心朝目标偏移 5px"的位置播放。
 * 注意：新增美术资源必须原样使用、不得重绘（本次仅做帧幅重排与居中）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class BotMuzzleFlash extends MovieClip {

	public static final int WALKER = 0;
	public static final int FLYER  = 1;

	private static final int FW = 16;
	private static final int FH = 8;

	private static TextureFilm film;
	private static Animation walkerAnim;
	private static Animation flyerAnim;

	public BotMuzzleFlash() {
		super( Assets.Sprites.BOT_FLASH );

		if (film == null) {
			film = new TextureFilm( texture, FW, FH );
			walkerAnim = new Animation( 20, false ).frames( film, 0, 1, 2, 3, 4, 5, 6 );
			flyerAnim  = new Animation( 20, false ).frames( film, 7, 8, 9, 10, 11, 12, 13 );
		}
	}

	/**
	 * @param centerX/centerY 机体中心（可已朝目标偏移）
	 * @param variant  WALKER / FLYER
	 * @param flip     目标在左侧时水平翻转，使火光朝向目标
	 */
	public void reset( float centerX, float centerY, int variant, boolean flip ) {
		play( variant == FLYER ? flyerAnim : walkerAnim, true );
		flipHorizontal = flip;
		x = centerX - FW / 2f;
		y = centerY - FH / 2f;
		visible = true;
	}

	@Override
	public void update() {
		super.update();
		if (finished) {
			killAndErase();
		}
	}

	/**
	 * 在"机体中心朝目标方向偏移 5px"处播放枪口火光（目标在左侧时水平翻转）。
	 * 供 DarkWalkerBotSprite / DarkFlyerBotSprite 共用。
	 */
	public static void show( PointF origin, int cell, int variant ) {
		if (origin == null) return;

		PointF to = DungeonTilemap.raisedTileCenterToWorld( cell );
		float dx = to.x - origin.x;
		float dy = to.y - origin.y;
		float len = (float)Math.max( 1f, Math.sqrt( dx * dx + dy * dy ) );

		BotMuzzleFlash flash = new BotMuzzleFlash();
		flash.reset( origin.x + dx / len * 5f, origin.y + dy / len * 5f, variant, dx < 0 );
		GameScene.effect( flash );
	}
}
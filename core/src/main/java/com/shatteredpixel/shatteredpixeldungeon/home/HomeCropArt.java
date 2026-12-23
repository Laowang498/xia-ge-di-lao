/*
 * 家园作物贴图。
 *
 * 每种作物一张 48×16 横排帧表，3 帧对应 3 个成长阶段；
 * 场景层按地块逐格铺 16×16 帧，不在这里做合成。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.noosa.TextureFilm;

public final class HomeCropArt {

	private HomeCropArt(){}

	public static final int FRAME = 16;

	public static final String WHEAT  = "environment/home_crop_wheat.png";
	public static final String POTATO = "environment/home_crop_potato.png";

	private static TextureFilm wheatFilm, potatoFilm;

	public static String texture( HomeCrop crop ){
		if (crop == null) return null;
		switch (crop){
			case WHEAT: return WHEAT;
			case POTATO: return POTATO;
			default: return null;
		}
	}

	/** 阶段帧表：frame 0~2 对应种植后的第 1~3 阶段。 */
	public static TextureFilm film( HomeCrop crop ){
		if (crop == null) return null;
		switch (crop){
			case WHEAT:
				if (wheatFilm == null) wheatFilm = new TextureFilm( WHEAT, FRAME, FRAME );
				return wheatFilm;
			case POTATO:
				if (potatoFilm == null) potatoFilm = new TextureFilm( POTATO, FRAME, FRAME );
				return potatoFilm;
			default:
				return null;
		}
	}
}

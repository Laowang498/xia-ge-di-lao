/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏精灵（祭坛束缚事件房 NPC）。
 * 素材：sprites/eino_pink_hair.png（文件名为历史遗留，内容已替换为「红兜帽」角色：
 *   以用户提供的参考图（10×15 像素母本，块边长 16px）逐格还原，居中放进 16×16 帧，单排 16 帧：
 *   0-3 呼吸 idle（微幅上浮）
 *   4-7 行走帧（整体上浮 + 腰部以下小幅横移）
 *   8-11 行走帧（4-7 的镜像）
 *   12-15 互动（上浮 + 张嘴，说话时播放）
 *   生成脚本：docs/永野一夏新模型/gen_eino_sprite.py（可复现/微调）
 * 说明：本工程怪物精灵统一靠 flipHorizontal 表达左右；这里按需求额外用「左右各一套行走帧」，
 *      通过覆写 play(Animation) 在移动时按朝向选用（turnTo 先于 play(run) 调用，故朝向实时准确）。
 *      参考图只有正面姿势，故两侧行走帧为合成（无法还原侧/背视角）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class EinoPinkHairSprite extends MobSprite {

	/** 受击闪红时长（秒）；CharSprite.FLASH_INTERVAL 为 private，此处取同量级值。 */
	private static final float RED_FLASH_TIME = 0.06f;

	private Animation runLeft;
	private Animation runRight;

	public EinoPinkHairSprite() {
		super();

		texture( Assets.Sprites.EINO_PINK_HAIR );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		//0-3 呼吸（站立 + 1px 下沉两帧 + 站立）
		idle = new Animation( 6, true );
		idle.frames( frames, 0, 1, 2, 3 );

		//4-7 朝左行走 / 8-11 朝右行走
		//【2026-10-06 修正】用户实测左右反了：源表这两段的实际朝向与标注相反，这里对调帧集
		runLeft = new Animation( 12, true );
		runLeft.frames( frames, 8, 9, 10, 11 );
		runRight = new Animation( 12, true );
		runRight.frames( frames, 4, 5, 6, 7 );

		//12-15 互动（正面，非循环）
		attack = new Animation( 6, false );
		attack.frames( frames, 12, 13, 14, 15 );

		//默认 run 取右行；实际播放时由 play() 按朝向替换
		run = runRight;
		operate = attack.clone();
		die = idle.clone();

		play( idle );
	}

	/**
	 * 行走时按朝向选择左右行走帧集；其余动画（idle/互动/死亡）原样播放。
	 * 只在 anim == run 时替换，避免影响其它动画链路。
	 */
	@Override
	public void play( Animation anim ) {
		if ( anim == run ) {
			anim = flipHorizontal ? runLeft : runRight;
		}
		super.play( anim );
	}

	/**
	 * 受击闪红：默认 flash() 为白色叠加（ra=ga=ba=1），这里改为红色叠加。
	 * update() 会在 flashTime 到期时 resetColor()，无需额外回收。
	 */
	@Override
	public void flash() {
		ra = 1f;
		ga = 0f;
		ba = 0f;
		flashTime = RED_FLASH_TIME;
	}

	@Override
	public int blood() {
		return 0xFFBB4466;
	}
}
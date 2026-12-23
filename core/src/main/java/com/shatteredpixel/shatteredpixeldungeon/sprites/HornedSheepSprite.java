/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 角羊精灵：贴图 256x16，16x16/帧，共 16 帧。
 *   0-3   待机 idle（呼吸感，播放顺序 0,1,0,2）
 *   4-7   移动 run
 *   8-11  攻击 attack（后仰 -> 前冲 -> 角挑命中 -> 收势）
 *   12-15 死亡 die（塌陷 -> 跪倒 -> 伏地 -> 残骸）
 * 带电状态（角发光 + 电流环绕）由 HornedSheep 在每回合发射火花粒子表现，不额外增帧。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.watabou.noosa.TextureFilm;

public class HornedSheepSprite extends MobSprite {

	public HornedSheepSprite() {
		super();

		texture( Assets.Sprites.HORNED_SHEEP );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1, 0, 2 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10, 11 );

		//远程闪电链复用攻击帧（同狙击守卫/蛇王口径）。
		//修复（2026-10-16）：此前本精灵**没有 zap 动画**，HornedSheep.doAttack 远程分支
		//`sprite.zap(); return false;` 实际走 MovieClip.play(null) → 动画完成事件永不存在，
		//actor 线程停在本怪上（"电羊远程攻击必定卡死"）。补 zap 帧 + 完成回调即恢复收尾链。
		zap = attack.clone();

		die = new Animation( 10, false );
		die.frames( frames, 12, 13, 14, 15 );

		play( idle );
	}

	//zap 动画播完：回待机并通知本怪结算这一发闪电链（应收尾 onZapComplete）
	@Override
	public void onComplete( Animation anim ) {
		if (anim == zap) {
			idle();
			if (ch instanceof HornedSheep) {
				((HornedSheep) ch).onZapComplete();
			}
		}
		super.onComplete( anim );
	}

	// 羊毛色血
	@Override
	public int blood() {
		return 0xFFC9C1A8;
	}
}

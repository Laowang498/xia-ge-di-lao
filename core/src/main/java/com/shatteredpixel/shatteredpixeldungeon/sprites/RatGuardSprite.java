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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.watabou.noosa.TextureFilm;

/**
 * 老鼠守卫精灵：rat_guard.png 上下两排（每排 15 帧、16x15，RatSprite 帧结构）。
 *   上排（帧 0~14）= 持盾（小圆盾 + 竖直立矛）；下排（帧 15~29）= 无盾（盾碎后外观）。
 * 盾牌碎裂后运行时切换到下排（换排做法同持盾监狱守卫 / 持盾骷髅的换图套路）。
 */
public class RatGuardSprite extends MobSprite {

	private boolean broken = false;

	/** 贴图资源（子类可覆写：如皇家老鼠守卫使用金盾+金头盔变体贴图）。 */
	protected String guardTexture() {
		return Assets.Sprites.RAT_GUARD;
	}

	public RatGuardSprite() {
		super();

		texture( guardTexture() );

		buildGuardAnimations( 0 );

		play( idle );
	}

	//按 RatSprite 帧布局构建动画（帧宽16、帧高15）；c = 排偏移（0=上排持盾，15=下排无盾）
	private void buildGuardAnimations( int c ) {
		TextureFilm frames = new TextureFilm( texture, 16, 15 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0 + c, 0 + c, 0 + c, 1 + c );

		run = new Animation( 10, true );
		run.frames( frames, 6 + c, 7 + c, 8 + c, 9 + c, 10 + c );

		attack = new Animation( 15, false );
		attack.frames( frames, 2 + c, 3 + c, 4 + c, 5 + c, 0 + c );

		die = new Animation( 10, false );
		die.frames( frames, 11 + c, 12 + c, 13 + c, 14 + c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：盾已碎则静默切换为无盾排（无特效）
		if (ch instanceof RatGuard && ((RatGuard) ch).shieldBroken()) {
			swapToBroken();
		}
	}

	//盾牌碎裂：切无盾排（碎裂音效与飘字由 RatGuard.checkShatter 负责，这里只换外观）
	public void breakShield() {
		swapToBroken();
	}

	//运行时切换到下排（无盾），并保持当前播放的动画
	private void swapToBroken() {
		if (broken) {
			return;
		}
		broken = true;

		//记录切换前正在播放的动画类型（rebuild 后新动画对象引用不同，需按类型重新 play）
		boolean wasRun = (curAnim == run);
		boolean wasAttack = (curAnim == attack);
		boolean wasDie = (curAnim == die);

		buildGuardAnimations( 15 );

		//必须播放新建的同类型动画对象：若直接 play(curAnim)（旧引用）会命中
		//MovieClip 的同动画早退保护，不重设 frame，导致整张 sprite 图（上下两排）同显
		if (wasRun) {
			play( run );
		} else if (wasAttack) {
			play( attack );
		} else if (wasDie) {
			play( die );
		} else {
			play( idle );
		}
	}
}

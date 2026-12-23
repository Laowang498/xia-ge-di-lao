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
import com.watabou.noosa.TextureFilm;

/**
 * 丛林之心精灵（Plant2 后两排侧视帧，蓝绿花体）。
 * 帧布局 704×256，64×64/帧：
 *   第1排 朝右 idle 0-3 + attack 4-10
 *   第2排 朝右 death 11-20
 *   第3排 朝左 idle 22-25 + attack 26-32
 *   第4排 朝左 death 33-42
 * 左右各一套帧按朝向切换，flipHorizontal 恒为 false，避免侧视帧被二次镜像。
 */
public class JungleHeartSprite extends PiranhaPlantSprite {

	private Animation idleLeft, idleRight;
	private Animation attackLeft, attackRight;
	private Animation dieLeft, dieRight;

	/** 当前是否朝左（由 turnTo 更新）。 */
	private boolean faceLeft = false;

	public JungleHeartSprite() {
		super( Assets.Sprites.JUNGLE_HEART );

		TextureFilm frames = new TextureFilm( texture, 64, 64 );

		idleRight = new Animation( 6, true );
		idleRight.frames( frames, 0, 1, 2, 3 );
		attackRight = new Animation( 15, false );
		attackRight.frames( frames, 4, 5, 6, 7, 8, 9, 10 );
		dieRight = new Animation( 8, false );
		dieRight.frames( frames, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 );

		idleLeft = new Animation( 6, true );
		idleLeft.frames( frames, 22, 23, 24, 25 );
		attackLeft = new Animation( 15, false );
		attackLeft.frames( frames, 26, 27, 28, 29, 30, 31, 32 );
		dieLeft = new Animation( 8, false );
		dieLeft.frames( frames, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42 );

		// 引擎按对象引用识别 attack/operate 收尾，因此保留固定的动画对象，只替换帧数组
		idle = new Animation( 6, true ).frames( idleRight.frames );
		run = new Animation( 6, true ).frames( idleRight.frames );
		attack = new Animation( 15, false ).frames( attackRight.frames );
		// 远程豌豆复用攻击帧作为 zap 出手动画
		zap = new Animation( 15, false ).frames( attackRight.frames );
		die = new Animation( 8, false ).frames( dieRight.frames );

		play( idle );
	}

	@Override
	public void play( Animation anim ) {
		//2026-11-20 BUG修复：父类构造期会调用 play(idle)，此时子类左右帧集尚未初始化，
		//直接访问 idleLeft/idleRight 会空指针（图鉴打开怪精灵时崩溃）。帧集就绪前不替换帧。
		if (idleRight == null) {
			super.play( anim );
			return;
		}
		if (anim == idle || anim == run) {
			idle.frames = faceLeft ? idleLeft.frames : idleRight.frames;
			run.frames = faceLeft ? idleLeft.frames : idleRight.frames;
		} else if (anim == attack) {
			attack.frames = faceLeft ? attackLeft.frames : attackRight.frames;
		} else if (anim == zap) {
			zap.frames = faceLeft ? attackLeft.frames : attackRight.frames;
		} else if (anim == die) {
			die.frames = faceLeft ? dieLeft.frames : dieRight.frames;
		}
		super.play( anim );
	}

	/** 豌豆的 zap 是独立动画：回调结算完后必须回待机，否则会停在最后一帧攻击动作。 */
	@Override
	public void onComplete( Animation anim ) {
		super.onComplete( anim );
		if (anim == zap && curAnim == anim && Dungeon.hero != null) {
			idle();
		}
	}

	/**
	 * 朝向只切换帧集，不设置 flipHorizontal。
	 * 若当前正在待机/移动，立即替换帧数组，下一帧即可看到正确朝向。
	 */
	@Override
	public void turnTo( int from, int to ) {
		if (Dungeon.level == null) return;
		int fx = from % Dungeon.level.width();
		int tx = to % Dungeon.level.width();
		if (tx < fx) {
			faceLeft = true;
		} else if (tx > fx) {
			faceLeft = false;
		}
		flipHorizontal = false;

		if (curAnim == idle || curAnim == run) {
			idle.frames = faceLeft ? idleLeft.frames : idleRight.frames;
			run.frames = faceLeft ? idleLeft.frames : idleRight.frames;
		}
	}
}

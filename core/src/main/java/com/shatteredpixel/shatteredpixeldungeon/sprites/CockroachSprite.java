package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.TextureFilm;

/**
 * 蟑螂精灵（观察者模式独占）。
 *
 * 贴图 cockroach.png：240x16，帧格 16x16 → 15 帧（帧结构见生成脚本）：
 *   idle 0,1,0,2 / attack 3,4,5 / run 6~10 / die 11~14
 *
 * BUG 修复（2026-10-10）：贴图原生朝左（触角在左），与引擎默认"精灵原生朝右"相反，
 * 导致移动贴图与实际移动方向恒相反 —— 重写 turnTo 反转翻转判定。
 */
public class CockroachSprite extends MobSprite {

	public CockroachSprite() {
		this( Assets.Sprites.COCKROACH );
	}

	/** 子类/变体共用：换一张同帧结构的贴图。 */
	protected CockroachSprite( String texturePath ) {
		super();

		texture( texturePath );

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 4, true );
		idle.frames( frames, 0, 1, 0, 2 );

		run = new Animation( 10, true );
		run.frames( frames, 6, 7, 8, 9, 10 );

		attack = new Animation( 15, false );
		attack.frames( frames, 3, 4, 5, 0 );

		die = new Animation( 10, false );
		die.frames( frames, 11, 12, 13, 14 );

		play( idle );
	}

	/**
	 * 贴图原生朝左（与 CharSprite.turnTo 的"朝右"约定相反）：
	 * 向右移动 → 翻转贴图；向左移动 → 不翻转；竖直移动保持当前朝向不变。
	 */
	@Override
	public void turnTo( int from, int to ) {
		if (Dungeon.level == null) return;
		int fx = from % Dungeon.level.width();
		int tx = to % Dungeon.level.width();
		if (tx > fx) {
			flipHorizontal = true;
		} else if (tx < fx) {
			flipHorizontal = false;
		}
	}
}
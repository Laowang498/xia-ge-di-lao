/*
 * 矿洞蜘蛛·缠丝（2026-12-01）：茧精灵。
 * 贴图 sprites/spider_cocoon.png，16×16 ×2 帧：0=完好、1=破裂。
 * 静态装饰单位，不做行走/攻击；血量低于 50% 时切到破裂帧。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class SpiderCocoonSprite extends MobSprite {

	private Animation intact;
	private Animation cracked;

	public SpiderCocoonSprite() {
		super();

		perspectiveRaise = 0f;
		renderShadow = false;

		texture( Assets.Sprites.SPIDER_COCOON );
		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		intact = new Animation( 1, true );
		intact.frames( frames, 0 );

		cracked = new Animation( 1, true );
		cracked.frames( frames, 1 );

		idle = intact;
		run = intact;
		attack = intact;
		die = cracked;

		play( intact );
	}

	/** 茧血量低于一半时显示破裂帧。 */
	public void setCracked( boolean value ){
		play( value ? cracked : intact );
	}
}

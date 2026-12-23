/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 刑天精灵：336x24 贴图，24x24/帧，共 14 帧（全部面朝右）。
 *   0-3 待机（扛肩持斧）  4-7 移动  8-10 攻击（抬斧→高举→劈下）  11-13 死亡（垂斧→跪倒→躺地）
 * 支持：
 * - 白光刀刃：满 6 刀（bladeGlow）后持续泛出白色火花，提示下一刀为真实伤害
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.XingTian;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Random;

public class XingTianSprite extends MobSprite {

	public XingTianSprite() {
		super();

		texture( Assets.Sprites.XINGTIAN );

		TextureFilm frames = new TextureFilm( texture, 24, 24 );

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 10, false );
		attack.frames( frames, 8, 9, 10 );

		die = new Animation( 10, false );
		die.frames( frames, 11, 12, 13 );

		play( idle );
	}

	@Override
	public int blood() {
		return 0xFF9A6A34; //古铜色血雾
	}

	@Override
	public void update() {
		super.update();

		//特性2表现：刀刃积蓄白光（满6刀）时，持续泛出白色火花
		if (visible && ch != null && ch.isAlive()
				&& ch instanceof XingTian
				&& ((XingTian) ch).bladeGlow()
				&& Random.Int( 4 ) == 0) {
			emitter().burst( SparkParticle.FACTORY, 1 );
		}
	}
}
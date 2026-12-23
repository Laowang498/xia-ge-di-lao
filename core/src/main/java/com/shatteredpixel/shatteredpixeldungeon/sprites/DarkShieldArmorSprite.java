/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗持盾战甲精灵（48x48，20 帧）
 * 帧布局与黑暗战甲一致；盾碎后运行时切到无盾的 dark_war_armor 图集。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class DarkShieldArmorSprite extends MobSprite {

	private final Animation shatter = new Animation( 12, false );
	private boolean unshielded, pendingBreak;

	public DarkShieldArmorSprite() {
		super();

		texture( Assets.Sprites.DARK_SHIELD_ARMOR );
		buildAnimations();

		shadowWidth = 0.35f;

		play( idle );
	}

	private void buildAnimations() {
		TextureFilm frames = hdFilm(48, 48, 3);

		idle = new Animation( 5, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 12, false );
		attack.frames( frames, 8, 9, 10, 11 );

		zap = new Animation( 12, false );
		zap.frames( frames, 8, 9, 10, 11 );

		die = new Animation( 10, false );
		die.frames( frames, 16, 17, 18, 19, 19 );
		shatter.frames( frames, 12, 13, 14, 15 );
	}

	@Override
	public void linkVisuals( Char owner ) {
		if (owner instanceof DarkShieldArmor && ((DarkShieldArmor) owner).shieldBroken()) {
			useSword();
			play( idle, true );
		}
	}

	private void useSword() {
		// 两张图集布局相同，保留动画对象以免丢失攻击回调。
		unshielded = true;
		pendingBreak = false;
		texture( Assets.Sprites.DARK_WAR_ARMOR );
	}

	public synchronized void breakShield() {
		if (unshielded || curAnim == shatter || curAnim == die) return;
		if (curAnim == attack || curAnim == operate) {
			pendingBreak = true;
			return;
		}
		play( shatter );
		if (ch != null && parent != null && Dungeon.level != null && Dungeon.level.heroFOV[ch.pos]) {
			com.watabou.noosa.particles.Emitter emitter = emitter();
			if (emitter != null) emitter.burst( Speck.factory( Speck.BONE ), 8 );
		}
	}

	@Override
	public void play( Animation anim ) {
		if (curAnim != null && curAnim == shatter && anim != shatter && !unshielded) useSword();
		super.play( anim );
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		if (anim == shatter || anim == zap) idle();
		else super.onComplete( anim );
		if (pendingBreak && curAnim == idle) {
			pendingBreak = false;
			breakShield();
		}
	}
}


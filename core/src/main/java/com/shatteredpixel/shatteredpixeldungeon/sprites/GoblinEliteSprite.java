/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 哥布林精英精灵（GoblinEliteSprite）：贴图 goblin_elite.png（2100×26，42×26/帧，单行 50 帧 = 两段各 25 帧）。
 *   段偏移 0  = 无盾本体（碎盾后，双手持剑）
 *   段偏移 25 = 持盾本体（左手铁质小圆盾）
 * 碎盾后切为无盾段（帧 0-24），沿用 SnowShieldGoblinSprite 的「同贴图帧段切换」范式。
 * 每段帧序：idle 0-5 / run 6-13 / attack 14-19 / die 20-24。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoblinElite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class GoblinEliteSprite extends MobSprite {

	/** 持盾段起始帧号（0-24 为无盾段，25-49 为持盾段） */
	public static final int SHIELDED_OFFSET = 25;

	public GoblinEliteSprite() {
		super();

		texture( Assets.Sprites.GOBLIN_ELITE );

		buildAnimations( SHIELDED_OFFSET );

		//帧宽 42px（美术本体约 21px）：缩小阴影宽度百分比，脚下阴影维持约 20px
		shadowWidth = 0.48f;

		play( idle );
	}

	/** 按段偏移 c 重建四态动画：0 = 无盾段，25 = 持盾段。 */
	private void buildAnimations( int c ) {
		TextureFilm frames = new TextureFilm( texture, 42, 26 );

		idle = new Animation( 6, true );
		idle.frames( frames, 0+c, 1+c, 2+c, 3+c, 4+c, 5+c );

		run = new Animation( 10, true );
		run.frames( frames, 6+c, 7+c, 8+c, 9+c, 10+c, 11+c, 12+c, 13+c );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 14+c, 15+c, 16+c, 17+c, 18+c, 19+c );

		die = new Animation( 10, false );
		die.frames( frames, 20+c, 21+c, 22+c, 23+c, 24+c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：已碎盾则静默切为无盾段（无特效）
		if (ch instanceof GoblinElite && ((GoblinElite) ch).shieldBroken()) {
			breakShield();
		}
	}

	/** 碎盾：切为无盾段 + 骨屑碎裂特效。 */
	public void breakShield() {
		Animation cur = curAnim;
		//重建动画对象后不能继续播放旧的 attack 实例：CharSprite.onComplete
		//通过对象身份判断 attack，旧实例播放完不会调用 GoblinElite.onAttackComplete，
		//最终把 Actor.current 永久卡在哥布林身上（日志中的 engine-freeze）。
		boolean wasAttack = cur == attack;
		boolean wasRun = cur == run;
		boolean wasDie = cur == die;

		buildAnimations( 0 );

		play( wasAttack ? attack : wasRun ? run : wasDie ? die : idle );

		if (ch != null && Dungeon.level != null && Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 8 );
		}
	}
}

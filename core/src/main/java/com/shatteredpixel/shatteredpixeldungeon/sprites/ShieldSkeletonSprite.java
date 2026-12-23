/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 持盾骷髅精灵：初始使用持盾贴图(shield_skeleton.png，帧布局同原版骷髅)，
 * 盾牌碎裂后运行时切换回原版骷髅贴图(HeroSprite.updateArmor 同款换纹理套路)。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class ShieldSkeletonSprite extends MobSprite {

	private boolean broken = false;

	public ShieldSkeletonSprite() {
		super();

		texture( Assets.Sprites.SHIELD_SKELETON );

		buildSkeletonAnimations( 0 );

		play( idle );
	}

	//按 SkeletonSprite 帧布局构建动画(帧宽12、帧高15)
	private void buildSkeletonAnimations( int c ) {
		TextureFilm frames = new TextureFilm( texture, 12, 15 );

		idle = new Animation( 12, true );
		idle.frames( frames, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 0+c, 1+c, 2+c, 3+c );

		run = new Animation( 15, true );
		run.frames( frames, 4+c, 5+c, 6+c, 7+c, 8+c, 9+c );

		attack = new Animation( 15, false );
		attack.frames( frames, 14+c, 15+c, 16+c );

		die = new Animation( 12, false );
		die.frames( frames, 10+c, 11+c, 12+c, 13+c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：已碎裂则静默切换为原版骷髅贴图(无特效)
		if (ch instanceof ShieldSkeleton && ((ShieldSkeleton) ch).shieldBroken()) {
			swapToSkeleton();
		}
	}

	//盾牌碎裂：换回原版骷髅贴图 + 碎裂特效
	public void breakShield() {
		swapToSkeleton();
		if (ch != null && Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 8 );
		}
	}

	//运行时换回原版骷髅纹理，并保持当前播放的动画类型
	private void swapToSkeleton() {
		if (broken) {
			return;
		}
		broken = true;

		//记录切换前正在播放的动画类型（rebuild 后新动画对象引用不同，需按类型重新 play）
		boolean wasRun = (curAnim == run);
		boolean wasAttack = (curAnim == attack);
		boolean wasDie = (curAnim == die);

		texture( Assets.Sprites.SKELETON );

		buildSkeletonAnimations( 0 );

		//必须播放新建的同类型动画对象：texture() 会把 frame 重置为整张贴图，
		//若直接 play(curAnim)（旧引用）会命中 MovieClip 的同动画早退保护、不重设 frame，
		//导致整张 sprite 图被压缩显示（盾牌破碎时贴图错误）；同 BUG 见 RatGuardSprite。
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

	@Override
	public void die() {
		super.die();
		if (Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 6 );
		}
	}

	@Override
	public int blood() {
		return 0xFFcccccc;
	}
}

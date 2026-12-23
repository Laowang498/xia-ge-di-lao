/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨型冰块精灵（GiantIceSprite）—— 冰原「巨冰房」中心 4×4 巨冰的单格精灵。
 *
 * 结构与 IceBlockSprite 完全一致（16×16 单帧静止 + 半透明冰壳 + 透过冰壳可见的内容物），
 * 唯一区别：贴图换成 64×64 的 giant_ice.png，每格只画**自己那一块**象限帧（0~15）。
 *
 * 为什么象限序号要等到 linkVisuals 才用得上：
 *  CharSprite 由 spriteClass.newInstance() 反射创建，构造期拿不到 Char 实例，
 *  故构造期先按第 0 帧建好动画（保证 die 永不为 null），link 时再按 GiantIce.cellIndex() 重建帧组。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantIce;
import com.watabou.noosa.TextureFilm;

public class GiantIceSprite extends IceBlockSprite {

	public GiantIceSprite() {
		super();

		texture( Assets.Sprites.GIANT_ICE );
		setFrames( 0 );          // 兜底：link 之前也有一组合法帧组
		play( idle );
	}

	/** 按象限序号重建四种动画（冰块不动，故四个动画指向同一帧）。 */
	private void setFrames( int index ) {
		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 1, true );
		idle.frames( frames, index );

		run = new Animation( 1, true );
		run.frames( frames, index );

		attack = new Animation( 1, false );
		attack.frames( frames, index );

		die = new Animation( 1, false );
		die.frames( frames, index );
	}

	/**
	 * 由 CharSprite.link() 调用（**先**于 this.ch 赋值，所以只能用入参 ch）。
	 * 先走父类逻辑（建立"内容物子精灵"），再按本格象限序号切换帧组。
	 */
	@Override
	public void linkVisuals( Char ch ) {
		super.linkVisuals( ch );

		if (ch instanceof GiantIce) {
			setFrames( ((GiantIce) ch).cellIndex() );
			play( idle );
		}
	}
}

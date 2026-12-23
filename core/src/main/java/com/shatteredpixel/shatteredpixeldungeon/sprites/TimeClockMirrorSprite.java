/*
 * 时间之钟：镜像分身（装饰品，非实体）。
 *
 * 基于 MirrorSprite（英雄外观复制，含元素精灵翅膀适配），半透明显示；
 * 不加入 Actor / Dungeon.level.mobs —— 怪物无法选取（非 Actor）、不影响碰撞与寻路。
 * 与其它角色精灵同组渲染（GameScene.addDecorationSprite），但按"当前视野(FOV)"控制可见性，
 * 与普通怪物精灵的可见性口径一致。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;

public class TimeClockMirrorSprite extends MirrorSprite {

	/** 分身所在格（用于 FOV 可见性判定）。 */
	private int cell = -1;

	public TimeClockMirrorSprite() {
		super();
		alpha( 0.45f );   //半透明镜像质感
	}

	/** 放到指定格并记录格号（供每帧 FOV 判定）。 */
	public void placeAt( int cell ) {
		this.cell = cell;
		place( cell );
	}

	public int mirrorCell() {
		return cell;
	}

	@Override
	public void update() {
		super.update();
		if (Dungeon.level != null && cell >= 0 && cell < Dungeon.level.heroFOV.length) {
			visible = Dungeon.level.heroFOV[cell];
		}
	}
}
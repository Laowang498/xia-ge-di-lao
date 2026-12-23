/*
 * 黑钥匙：次级BOSS库房专用钥匙。
 * 仅用于开启"黑锁门"（VaultGuardRoom 的门，视觉复用普通锁门 LOCKED_DOOR）。
 * 铁钥匙无法打开黑锁门，必须使用本黑钥匙（Hero 解锁处按 Level.blackLockedDoors 区分）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.keys;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BlackKey extends Key {

	{
		//TODO 黑钥匙专属图标待美术，暂用铁钥匙贴图占位
		image = ItemSpriteSheet.IRON_KEY;
	}

	public BlackKey() {
		this( 0 );
	}

	public BlackKey( int depth ) {
		super();
		this.depth = depth;
	}

}
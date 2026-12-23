/*
 * 虾哥地牢 · 机关师：冰炮塔精灵。
 *
 * tower_ice_cannon.png 240×240/帧；每级 1 待机 + 13 攻击，等级偏移 (lv-1)×14，
 * 与参考工程 ElfDefenseAssets（ICE_CANNON_IDLE=0 / ICE_CANNON_ATTACK=13）一致。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

public class IceCannonTowerSprite extends ElfTowerSprite {

	public IceCannonTowerSprite(){
		super( "sprites/elfdefense/tower_ice_cannon.png", 240, 240, 13, 16f );
	}
}

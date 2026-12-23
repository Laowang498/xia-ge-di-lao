/*
 * 虾哥地牢 · 机关师：兵营精灵。
 *
 * tower_barracks.png 111×89/帧；每级 1 待机 + 7 攻击，等级偏移 (lv-1)×8。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

public class BarracksTowerSprite extends ElfTowerSprite {

	public BarracksTowerSprite(){
		super( "sprites/elfdefense/tower_barracks.png", 111, 89, 7, 12f );
	}
}

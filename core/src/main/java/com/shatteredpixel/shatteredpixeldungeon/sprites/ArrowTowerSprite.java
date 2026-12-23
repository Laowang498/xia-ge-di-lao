/*
 * 虾哥地牢 · 机关师：弓兵塔精灵。
 *
 * tower_arrow.png 109×78/帧；每级 1 待机 + 8 攻击，等级偏移 (lv-1)×9。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

public class ArrowTowerSprite extends ElfTowerSprite {

	public ArrowTowerSprite(){
		super( "sprites/elfdefense/tower_arrow.png", 109, 78, 8, 16f );
	}
}

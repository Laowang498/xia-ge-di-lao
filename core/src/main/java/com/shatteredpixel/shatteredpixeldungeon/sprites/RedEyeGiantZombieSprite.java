/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom sprite.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

/**
 * 红眼巨人僵尸精灵：与 GiantZombieSprite 帧布局完全一致(480x24，24x24/帧，20帧)，
 * 仅贴图不同(giant_zombie_red.png，双眼闪烁红光、武器表面暗红锈迹)。
 */
public class RedEyeGiantZombieSprite extends GiantZombieSprite {

    public RedEyeGiantZombieSprite() {
        super( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.GIANT_ZOMBIE_RED );
    }
}

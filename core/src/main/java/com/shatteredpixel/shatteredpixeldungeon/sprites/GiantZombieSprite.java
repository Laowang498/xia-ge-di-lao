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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;

/**
 * 巨人僵尸精灵：480x24 贴图，24x24/帧，共20帧。
 *   0-3 待机  4-7 移动  8-9 蓄力(循环)  10-11 砸落  12-15 扔僵尸  16-19 死亡
 * 支持：
 * - 警示粒子：warnCells() 对标记格倾泻落石式下坠粒子(参考 DelayedRockFall)，
 *   triggerWarn() 在砸落时爆发，clearWarn() 清除
 * - 蓄力动画：playCharge() 循环播放蓄力帧(标记期间)
 * - 投掷动画：playThrow() 播放扔僵尸帧，播完自动回待机
 */
public class GiantZombieSprite extends MobSprite {

    //CharSprite 未定义的额外动画(蓄力/扔僵尸)
    protected Animation charge;
    protected Animation throwAnim;

    private ArrayList<Emitter> warnEmitters = new ArrayList<>();

    public GiantZombieSprite() {
        this( Assets.Sprites.GIANT_ZOMBIE );
    }

    protected GiantZombieSprite( String textureName ) {
        super();

        texture( textureName );

        TextureFilm frames = new TextureFilm( texture, 24, 24 );

        idle = new Animation( 3, true );
        idle.frames( frames, 0, 1, 2, 3 );

        run = new Animation( 10, true );
        run.frames( frames, 4, 5, 6, 7 );

        charge = new Animation( 8, true );
        charge.frames( frames, 8, 9 );

        attack = new Animation( 12, false );
        attack.frames( frames, 10, 11 );

        throwAnim = new Animation( 10, false );
        throwAnim.frames( frames, 12, 13, 14, 15 );

        die = new Animation( 10, false );
        die.frames( frames, 16, 17, 18, 19 );

        play( idle );
    }

    @Override
    public int blood() {
        return 0xFF8A7A4A;
    }

    //蓄力动画(标记期间循环)
    public void playCharge() {
        play( charge );
    }

    //扔僵尸动画(非循环, 播完回待机)
    public void playThrow() {
        play( throwAnim );
    }

    //对标记格倾泻落石式警示粒子(攻击预告)
    public void warnCells( Iterable<Integer> cells ) {
        WarnFx.pourRock( warnEmitters, cells, EarthParticle.FALLING, 0.1f );
    }

    public void clearWarn() {
        WarnFx.clear( warnEmitters );
    }

    //警示格爆发(砸落时)
    public void triggerWarn() {
        WarnFx.burst( warnEmitters, EarthParticle.FACTORY, 8 );
    }

    @Override
    public void onComplete( Animation anim ) {
        if (anim == throwAnim) {
            //投掷动画播完回待机
            idle();
        } else {
            super.onComplete( anim );
        }
    }

    @Override
    public void kill() {
        clearWarn();
        super.kill();
    }
}

/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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

package com.shatteredpixel.shatteredpixeldungeon.garden;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;

/**
 * 金矿场派遣界面——怪物 idle 动画表（2026-10-18）。
 *
 * 用途：管理窗里每个「怪物格」的图标要**动起来**（与地牢内一致）。
 * 帧宽/帧高、fps、帧序**逐字取自各怪物 Sprite 类**（每个 case 都写了出处），
 * 贴图路径复用 {@link SpectatorDrop#spritePathOf(String)}（观察者目录 29 种怪已全覆盖）。
 *
 * 纯代码数据，**不新增美术资源**；没有数据的条目返回 null，调用方回落成静态首帧图。
 *
 * 采用与 {@code MobFormModels.idleClip} 同一套做法（贴图 + TextureFilm + 循环 Animation），
 * 不实例化 Mob / CharSprite，因此不会带进任何游戏内状态。
 */
public class MineMobAnim {

	private MineMobAnim(){}

	/** 一种怪的 idle 规格：帧宽 / 帧高 / fps / 帧序。 */
	private static class Spec {
		final int w, h, fps;
		final int[] frames;
		Spec( int w, int h, int fps, int[] frames ){
			this.w = w; this.h = h; this.fps = fps; this.frames = frames;
		}
	}

	/** 该怪有没有 idle 动画数据（贴图另由 {@link SpectatorDrop#spritePathOf} 保证）。 */
	public static boolean hasAnim( String cls ){
		return spec( cls ) != null;
	}

	/**
	 * 循环播放该怪 idle 的动画剪辑；没有数据 / 没有贴图返回 null
	 * （调用方改用「静态首帧图」回落，绝不崩）。
	 */
	public static MovieClip idleClip( String cls ){
		Spec s = spec( cls );
		if (s == null){
			return null;
		}
		String tex = SpectatorDrop.spritePathOf( cls );
		if (tex == null){
			return null;
		}
		MovieClip clip = new MovieClip( tex );
		TextureFilm film = new TextureFilm( tex, s.w, s.h );
		MovieClip.Animation idle = new MovieClip.Animation( s.fps, true );
		Object[] frames = new Object[s.frames.length];
		for (int i = 0; i < frames.length; i++){
			frames[i] = s.frames[i];
		}
		idle.frames( film, frames );
		clip.play( idle );
		return clip;
	}

	/**
	 * 图标缩放：把帧的最大边缩到 {@code px} 像素（同一排的怪物视觉大小才整齐）。
	 * 多个怪共用一张贴图（史莱姆一族）时按各自帧规格算，所以超巨/巨型史莱姆和大僵尸不会被压成一样大。
	 */
	public static float iconScale( String cls, float px ){
		Spec s = spec( cls );
		int max = (s == null) ? 16 : Math.max( s.w, s.h );
		return px / Math.max( 1, max );
	}

	/**
	 * idle 规格表。取值出处（fps 与帧序均逐字对照，不做推断）：
	 * <ul>
	 *   <li>RatSprite / AlbinoSprite / DewRatSprite / RatGuardSprite（guardTexture 上排 c=0）</li>
	 *   <li>SnakeSprite / SwarmSprite / CockroachSprite</li>
	 *   <li>SlimeSprite（EnergySlime / CorrodingSlime / GiantSlime 同帧同图；CausticSlime 偏移 c=9）</li>
	 *   <li>SmallEnergySlimeSprite / GnollSprite / GnollShieldBearerSprite / HermitCrabSprite(c=16)</li>
	 *   <li>ZombieSprite / ZombieDogSprite / BoomZombieSprite / AcidZombieSprite / HeavyZombieSprite</li>
	 *   <li>GiantZombieSprite(24×24) / SkeletonSprite（AlteredSkeleton 沿用；ShieldSkeleton 换图）</li>
	 *   <li>GuardSprite(MuscleGuard) / HardSpikeZombieSprite / DM100Sprite(16×14, fps1)</li>
	 * </ul>
	 */
	private static Spec spec( String cls ){
		if (cls == null){
			return null;
		}
		switch (cls){
			case "Rat":              return new Spec( 16, 15, 2,  new int[]{ 0, 0, 0, 1 } );
			case "Albino":           //AlbinoSprite 用 rat.png 第二排（帧 +16）
				return new Spec( 16, 15, 2, new int[]{ 16, 16, 16, 17 } );
			case "DewRat":           return new Spec( 16, 15, 2,  new int[]{ 0, 0, 0, 1 } );
			case "RatGuard":         return new Spec( 16, 15, 2,  new int[]{ 0, 0, 0, 1 } );
			case "Snake":            //15 帧吐信前摇 + 10 帧 + 收尾
				return new Spec( 12, 11, 10, new int[]{
						0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
						1, 1, 1, 1, 1, 1, 1, 1, 1, 1,
						2, 3, 2, 1, 1 } );
			case "Swarm":            return new Spec( 16, 16, 15, new int[]{ 0, 1, 2, 3, 4, 5 } );
			case "Cockroach":        return new Spec( 16, 16, 4,  new int[]{ 0, 1, 0, 2 } );
			case "Gnoll":            return new Spec( 12, 15, 2,  new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 } );
			case "GnollShieldBearer":return new Spec( 12, 15, 2,  new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 } );
			case "MuscleGuard":      //GuardSprite
				return new Spec( 12, 16, 2, new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 } );
			case "HermitCrab":       //crab.png 第二排 c=16
				return new Spec( 16, 16, 5, new int[]{ 16, 17, 16, 18 } );
			case "Slime":
			case "EnergySlime":
			case "CorrodingSlime":
			case "GiantSlime":       return new Spec( 14, 12, 3,  new int[]{ 0, 1, 1, 0 } );
			case "SmallEnergySlime": return new Spec( 14, 12, 3,  new int[]{ 0, 1, 1, 0 } );
			case "CausticSlime":     //c=9：贴图里第二组史莱姆（黑色）
				return new Spec( 14, 12, 3, new int[]{ 9, 10, 10, 9 } );
			case "Zombie":
			case "ZombieDog":        return new Spec( 16, 16, 3,  new int[]{ 0, 1, 0, 0, 1, 1 } );
			case "BoomZombie":       return new Spec( 16, 16, 4,  new int[]{ 0, 1, 0, 0, 1, 1 } );
			case "AcidZombie":       return new Spec( 16, 16, 3,  new int[]{ 0, 1, 2, 3 } );
			case "GiantZombie":      return new Spec( 24, 24, 3,  new int[]{ 0, 1, 2, 3 } );
			case "HeavyZombie":      return new Spec( 16, 16, 3,  new int[]{ 0, 1, 0, 0, 1, 1 } );
			case "Skeleton":
			case "AlteredSkeleton":
			case "ShieldSkeleton":   return new Spec( 12, 15, 12, new int[]{
						0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3 } );
			case "HardSpikeZombie":  return new Spec( 16, 16, 3,  new int[]{ 0, 1, 2, 3 } );
			case "DM100":            return new Spec( 16, 14, 1,  new int[]{ 0, 1 } );
			default:                 return null;
		}
	}
}

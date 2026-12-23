/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpriteFit;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;

/**
 * 变怪物挑战——怪物模型/动画注册表（"确保模型正确"的唯一数据源）。
 *
 * idle 数据逐字取自各怪物 Sprite 类的 idle 定义（fps 与帧序一致）：
 *   Rat/RatGuard fps2、Snake fps10、Swarm fps15、Crab fps5、Slime fps3、Goo fps10、SuperGiantSlime fps3(2x缩放)。
 * T07（HeroSprite 变身分支）将在此追加 run/attack/die 数据。
 */
public class MobFormModels {

	private MobFormModels(){}

	/** 纹理资源路径。 */
	public static String texture( MobKind kind ){
		switch (kind){
			case RAT:			return Assets.Sprites.RAT;
			case SNAKE:			return Assets.Sprites.SNAKE;
			case RAT_GUARD:		return Assets.Sprites.RAT_GUARD;
			case GOLD_RAT_GUARD:	return Assets.Sprites.ROYAL_RAT_GUARD;
			case SWARM:			return Assets.Sprites.SWARM;
			case CRAB:			return Assets.Sprites.CRAB;
			case GREAT_CRAB:	return Assets.Sprites.CRAB;	//巨钳螃蟹：GreatCrabSprite 复用 crab.png（帧 +32 偏移）
			case SLIME:			return Assets.Sprites.SLIME;
			case GOO:			return Assets.Sprites.GOO;
			case SUPER_SLIME:	return Assets.Sprites.SUPER_SLIME;
			case PRISON_GUARD:	return Assets.Sprites.GUARD;
			case HERMIT_CRAB:	return Assets.Sprites.CRAB;
			case FETID_RAT:				return Assets.Sprites.RAT;			//FetidRatSprite：复用 rat.png（帧 +32 偏移）
			case GNOLL_SHIELD_BEARER:	return Assets.Sprites.GNOLL_SHIELD_BEARER;
			case HARD_SPIKE_ZOMBIE:		return Assets.Sprites.HARD_SPIKE_ZOMBIE;
			case DM300:					return Assets.Sprites.DM100;	//2026-10-25 DM-300→DM-100：复用 dm100.png
			case SNAKE_KING:			return Assets.Sprites.SNAKE_KING;	//蛇王（16×16）
			case SNIPER_GUARD:			return Assets.Sprites.SNIPER_GUARD;	//狙击守卫（12×16）
			case ZOMBIE:				return Assets.Sprites.ZOMBIE;
			case SKELETON:				return Assets.Sprites.SKELETON;
			case DWARF_MONK:			return Assets.Sprites.MONK;
			case RAT_KING:				return Assets.Sprites.RATKING;
			case SMALL_ENERGY_SLIME:	return Assets.Sprites.SMALL_ENERGY_SLIME;
			case DARK_KNIGHT_ORC:		return Assets.Sprites.DARK_ORC_SQUIRE;	//黑暗骑士兽人：复用黑暗兽人小骑士贴图
			case SNOW_GOBLIN_SLING:		//雪原哥布林·投石：复用雪原哥布林贴图
			case SNOW_GOBLIN_CLUB:		return Assets.Sprites.SNOW_GOBLIN;
			case SNOW_GOBLIN_SPEAR:		return Assets.Sprites.SNOW_SPEAR_GOBLIN;	//投矛哥布林贴图（细木柄长矛）
			case FROST_SLIME:			return Assets.Sprites.FROST_SLIME;			//冰霜史莱姆贴图（55×21）
			case SNOW_MOUNTAIN_BIGFOOT:	return Assets.Sprites.SNOW_MOUNTAIN_BIGFOOT;	//雪山大脚怪贴图（67×29）
			case PIONEER_ROBOT:			return Assets.Sprites.DEATH_CAVE_PIONEER;	//开拓者机器人：复用死亡洞窟开拓者（16×32）
			case VAMPIRE_BAT:			return Assets.Sprites.BAT;					//吸血蝙蝠：复用原版蝙蝠（15×15）
			case MAGIC_ROBOT:			return Assets.Sprites.DEATH_CAVE_MAGIC_BOT;	//蕴魔机器人：死亡洞窟蕴魔机器人（16×32）
			case MINE_SPIDER:			return Assets.Sprites.SPINNER;				//矿洞蜘蛛：原版喷网蜘蛛（16×16）
			case PUCCI:					return Assets.Sprites.PUCCI;				//普奇（72×72）
			case MADE_IN_HEAVEN:		return Assets.Sprites.MADE_IN_HEAVEN;		//天堂制造（84×84）
			default:			return Assets.Sprites.RAT;
		}
	}

	/** 帧宽（TextureFilm 规格，与各 Sprite 类一致）。 */
	public static int filmW( MobKind kind ){
		switch (kind){
			case RAT:			return 16;
			case SNAKE:			return 12;
			case RAT_GUARD:		return 16;
			case GOLD_RAT_GUARD:	return 16;
			case SWARM:			return 16;
			case CRAB:			return 16;
			case GREAT_CRAB:	return 16;	//GreatCrabSprite: TextureFilm(16,16)
			case SLIME:			return 14;
			case GOO:			return 20;
			case SUPER_SLIME:	return 14;
			case PRISON_GUARD:	return 12;
			case HERMIT_CRAB:	return 16;
			case FETID_RAT:				return 16;
			case GNOLL_SHIELD_BEARER:	return 12;
			case HARD_SPIKE_ZOMBIE:		return 16;
			case DM300:					return 16;	//DM100Sprite: TextureFilm(16,14)
			case SNAKE_KING:			return 16;	//SnakeKingSprite: TextureFilm(16,16)
			case SNIPER_GUARD:			return 12;	//SniperGuardSprite: TextureFilm(12,16)
			case ZOMBIE:				return 16;
			case SKELETON:				return 12;
			case DWARF_MONK:			return 15;
			case RAT_KING:				return 16;
			case SMALL_ENERGY_SLIME:	return 14;
			case DARK_KNIGHT_ORC:		return 56;	//DarkOrcSquireSprite: TextureFilm(56,32)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite: TextureFilm(41,25)
			case SNOW_GOBLIN_CLUB:		return 41;
			case SNOW_GOBLIN_SPEAR:		return 43;	//SnowSpearGoblinSprite: TextureFilm(43,26)
			case FROST_SLIME:			return 55;	//FrostSlimeSprite: TextureFilm(55,21)
			case SNOW_MOUNTAIN_BIGFOOT:	return 67;	//SnowMountainBigfootSprite: FRAME_W=67
			case PIONEER_ROBOT:			return 16;	//DeathCavePioneerSprite: TextureFilm(16,32)
			case VAMPIRE_BAT:			return 15;	//BatSprite: TextureFilm(15,15)
			case MAGIC_ROBOT:			return 16;	//DeathCaveMagicBotSprite: TextureFilm(16,32)
			case MINE_SPIDER:			return 16;	//SpinnerSprite: TextureFilm(16,16)
			case PUCCI:					return 72;	//PucciSprite Phase 1: 72x72
			case MADE_IN_HEAVEN:		return 84;	//PucciSprite Phase 2: 84x84
			default:			return 16;
		}
	}

	/** 帧高。 */
	public static int filmH( MobKind kind ){
		switch (kind){
			case RAT:			return 15;
			case SNAKE:			return 11;
			case RAT_GUARD:		return 15;
			case GOLD_RAT_GUARD:	return 15;
			case SWARM:			return 16;
			case CRAB:			return 16;
			case GREAT_CRAB:	return 16;	//GreatCrabSprite: TextureFilm(16,16)
			case SLIME:			return 12;
			case GOO:			return 14;
			case SUPER_SLIME:	return 18;
			case PRISON_GUARD:	return 16;
			case HERMIT_CRAB:	return 16;
			case FETID_RAT:				return 15;
			case GNOLL_SHIELD_BEARER:	return 15;
			case HARD_SPIKE_ZOMBIE:		return 16;
			case DM300:					return 14;	//DM100Sprite: TextureFilm(16,14)
			case SNAKE_KING:			return 16;	//SnakeKingSprite: TextureFilm(16,16)
			case SNIPER_GUARD:			return 16;	//SniperGuardSprite: TextureFilm(12,16)
			case ZOMBIE:				return 16;
			case SKELETON:				return 15;
			case DWARF_MONK:			return 14;
			case RAT_KING:				return 16;
			case SMALL_ENERGY_SLIME:	return 12;
			case DARK_KNIGHT_ORC:		return 32;	//DarkOrcSquireSprite: TextureFilm(56,32)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite: TextureFilm(41,25)
			case SNOW_GOBLIN_CLUB:		return 25;
			case SNOW_GOBLIN_SPEAR:		return 26;	//SnowSpearGoblinSprite: TextureFilm(43,26)
			case FROST_SLIME:			return 21;	//FrostSlimeSprite: TextureFilm(55,21)
			case SNOW_MOUNTAIN_BIGFOOT:	return 29;	//SnowMountainBigfootSprite: FRAME_H=29
			case PIONEER_ROBOT:			return 32;	//DeathCavePioneerSprite: TextureFilm(16,32)
			case VAMPIRE_BAT:			return 15;	//BatSprite: TextureFilm(15,15)
			case MAGIC_ROBOT:			return 32;	//DeathCaveMagicBotSprite: TextureFilm(16,32)
			case MINE_SPIDER:			return 16;	//SpinnerSprite: TextureFilm(16,16)
			case PUCCI:					return 72;	//PucciSprite Phase 1: 72x72
			case MADE_IN_HEAVEN:		return 84;	//PucciSprite Phase 2: 84x84
			default:			return 15;
		}
	}

	/** 怪物自身的显示缩放（超巨型史莱姆=2.0，其余=1.0）。 */
	public static float displayScale( MobKind kind ){
		if (kind == MobKind.SUPER_SLIME) return 2f;
		if (kind == MobKind.PUCCI) return 0.46f;
		if (kind == MobKind.MADE_IN_HEAVEN) return 0.48f;
		return 1f;
	}

	/** idle 播放速度（fps）。 */
	public static int idleFps( MobKind kind ){
		switch (kind){
			case RAT:			return 2;
			case SNAKE:			return 10;
			case RAT_GUARD:		return 2;
			case GOLD_RAT_GUARD:	return 2;
			case SWARM:			return 15;
			case CRAB:			return 5;
			case GREAT_CRAB:	return 5;	//GreatCrabSprite: idle(5) 0,1,0,2（+32）
			case SLIME:			return 3;
			case GOO:			return 10;
			case SUPER_SLIME:	return 3;
			case PRISON_GUARD:	return 2;
			case HERMIT_CRAB:	return 5;
			case FETID_RAT:				return 2;	//FetidRatSprite: idle(2)
			case GNOLL_SHIELD_BEARER:	return 2;	//GnollShieldBearerSprite: idle(2)
			case HARD_SPIKE_ZOMBIE:		return 3;	//HardSpikeZombieSprite: idle(3)
			case DM300:					return 1;	//DM100Sprite: idle(1)
			case SNAKE_KING:			return 10;	//SnakeKingSprite: idle(10)
			case SNIPER_GUARD:			return 2;	//SniperGuardSprite: idle(2)
			case ZOMBIE:				return 3;	//ZombieSprite: idle(3)
			case SKELETON:				return 12;	//SkeletonSprite: idle(12)
			case DWARF_MONK:			return 6;	//MonkSprite: idle(6)
			case RAT_KING:				return 2;	//RatKingSprite: idle(2)
			case SMALL_ENERGY_SLIME:	return 3;	//SmallEnergySlimeSprite: idle(3)
			case DARK_KNIGHT_ORC:		return 6;	//DarkOrcSquireSprite: idle(6)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: idle(6)
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:		return 6;
			case FROST_SLIME:			return 6;	//FrostSlimeSprite: idle(6) 0,1,2,3
			case SNOW_MOUNTAIN_BIGFOOT:	return 8;	//SnowMountainBigfootSprite: idle(8) 0,1,2,3
			case PIONEER_ROBOT:			return 4;	//DeathCavePioneerSprite: idle(4) 0,1,2,3
			case VAMPIRE_BAT:			return 8;	//BatSprite: idle(8) 0,1
			case MAGIC_ROBOT:			return 4;	//DeathCaveMagicBotSprite: idle(4) 0,1,2,3
			case MINE_SPIDER:			return 10;	//SpinnerSprite: idle(10) 0,0,0,0,0,1,0,1
			case PUCCI:					return 6;
			case MADE_IN_HEAVEN:		return 8;
			default:			return 5;
		}
	}

	/** idle 帧序（逐字取自 Sprite 类）。 */
	public static int[] idleFrames( MobKind kind ){
		switch (kind){
			case RAT:			//RatSprite: idle(2) 0,0,0,1
			case RAT_GUARD:		//RatGuardSprite: idle(2) 0,0,0,1（持盾行 c=0）
			case GOLD_RAT_GUARD:	//RoyalRatGuardSprite: 同 RatGuard 布局（金盾贴图）
				return new int[]{ 0, 0, 0, 1 };
			case SNAKE:			//SnakeSprite: idle(10) 0×15, 1×10, 2,3,2,1,1
				return new int[]{ 0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,
						1,1,1,1,1,1,1,1,1,1,
						2,3,2,1,1 };
			case SWARM:			//SwarmSprite: idle(15) 0,1,2,3,4,5
				return new int[]{ 0, 1, 2, 3, 4, 5 };
			case CRAB:			//CrabSprite: idle(5) 0,1,0,2
				return new int[]{ 0, 1, 0, 2 };
			case GREAT_CRAB:	//GreatCrabSprite: idle(5) 32,33,32,34（crab.png +32）
				return new int[]{ 32, 33, 32, 34 };
			case SLIME:			//SlimeSprite: idle(3) 0,1,1,0
			case SUPER_SLIME:	//SuperGiantSlimeSprite: idle(3) 0,1,1,0
				return new int[]{ 0, 1, 1, 0 };
			case GOO:			//GooSprite: idle(10) 2,1,0,0,1
				return new int[]{ 2, 1, 0, 0, 1 };
			case PRISON_GUARD:	//GuardSprite: idle(2) 0,0,0,1,0,0,1,1
				return new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 };
			case HERMIT_CRAB:	//HermitCrabSprite: idle(5) 16,17,16,18（贴图第二排 +16 偏移）
				return new int[]{ 16, 17, 16, 18 };
			case FETID_RAT:				//FetidRatSprite: idle(2) 32,32,32,33（复用 rat.png 第二区）
				return new int[]{ 32, 32, 32, 33 };
			case GNOLL_SHIELD_BEARER:	//GnollShieldBearerSprite: idle(2) 0,0,0,1,0,0,1,1
				return new int[]{ 0, 0, 0, 1, 0, 0, 1, 1 };
			case HARD_SPIKE_ZOMBIE:		//HardSpikeZombieSprite: idle(3) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case DM300:					//DM100Sprite: idle(1) 0,1
				return new int[]{ 0, 1 };
			case SNAKE_KING:			//SnakeKingSprite: idle(10) 0×11, 1×4, 2,3,2,1,1
				return new int[]{ 0,0,0,0,0,0,0,0,0,0,0, 1,1,1,1, 2,3,2,1,1 };
			case SNIPER_GUARD:			//SniperGuardSprite: idle(2) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case ZOMBIE:				//ZombieSprite: idle(3) 0,1,0,0,1,1
				return new int[]{ 0, 1, 0, 0, 1, 1 };
			case SKELETON:				//SkeletonSprite: idle(12) 0×13,1,2,3
				return new int[]{ 0,0,0,0,0,0,0,0,0,0,0,0,0, 1, 2, 3 };
			case DWARF_MONK:			//MonkSprite: idle(6) 1,0,1,2
				return new int[]{ 1, 0, 1, 2 };
			case RAT_KING:				//RatKingSprite: idle(2) c+0,c+0,c+0,c+1（c=0）
				return new int[]{ 0, 0, 0, 1 };
			case SMALL_ENERGY_SLIME:	//SmallEnergySlimeSprite: idle(3) 0,1,1,0
				return new int[]{ 0, 1, 1, 0 };
			case DARK_KNIGHT_ORC:		//DarkOrcSquireSprite: idle(6) 0,1,2,3,4,5
				return new int[]{ 0, 1, 2, 3, 4, 5 };
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: idle(6) 0..5
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:
				return new int[]{ 0, 1, 2, 3, 4, 5 };
			case FROST_SLIME:			//FrostSlimeSprite: idle(6) 0,1,2,3
			case SNOW_MOUNTAIN_BIGFOOT:	//SnowMountainBigfootSprite: idle(8) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case PIONEER_ROBOT:			//DeathCavePioneerSprite: idle(4) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case VAMPIRE_BAT:			//BatSprite: idle(8) 0,1
				return new int[]{ 0, 1 };
			case MAGIC_ROBOT:			//DeathCaveMagicBotSprite: idle(4) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case MINE_SPIDER:			//SpinnerSprite: idle(10) 0,0,0,0,0,1,0,1
				return new int[]{ 0, 0, 0, 0, 0, 1, 0, 1 };
			case PUCCI:
			case MADE_IN_HEAVEN:
				return new int[]{ 0, 1, 2, 3 };
			default:
				return new int[]{ 0 };
		}
	}

	/** 选择窗用：循环播放 idle 的动画剪辑（CampScene.npcClip 同款做法）。 */
	public static MovieClip idleClip( MobKind kind ){
		String tex = texture( kind );
		MovieClip clip = new MovieClip( tex );
		TextureFilm film = new TextureFilm( tex, filmW(kind), filmH(kind) );
		MovieClip.Animation idle = new MovieClip.Animation( idleFps(kind), true );
		idle.frames( film, box( idleFrames(kind), 0 ) );
		clip.play( idle );
		return clip;
	}

	/**
	 * 左下角头像（StatusPane / HeroSprite.avatar 的变身分支）：怪物贴图的 idle 首帧。
	 * 统一缩放到 16×16 内（与原版英雄头像框尺度一致）；非本挑战/未变形由调用方判定。
	 */
	public static Image avatar( MobKind kind ){
		return avatar( kind, 0 );
	}

	/** 头像重载：rowOffset 为贴图排偏移（鼠守卫破盾取下排首帧，见 shieldRowOffset）。 */
	public static Image avatar( MobKind kind, int rowOffset ){
		if (kind == null){
			return null;
		}
		String tex = texture( kind );
		Image img = new Image( tex );
		TextureFilm film = new TextureFilm( tex, filmW(kind), filmH(kind) );
		img.frame( film.get( idleFrames(kind)[0] + rowOffset ) );
		//头像适配：大帧精灵（雪原哥布林 41×25、投矛哥布林 43×26、黑暗兽人小骑士 56×32 等）按**美术包围盒**
		//裁整后等比缩进 16×16（与原版英雄头像框一致）；否则整帧缩进 16 后美术只剩几条像素、四周全是留白，
		//头像又小又偏（玩家反馈"变怪物挑战里左下角人物图显示不正常"）。
		//常规 16×15/16×16 精灵不受影响（SpriteFit 内直接返回，口径与原版一致）。
		SpriteFit.fit( img, 16f );
		return img;
	}

	/**
	 * 无盾排帧偏移（同 RatGuardSprite 贴图布局）：rat_guard.png 上下两排，
	 * 上排（帧 0~14）持盾、下排（帧 15~29）无盾。仅鼠守卫为 15，其余怪物 0。
	 */
	public static int shieldRowOffset( MobKind kind ){
		return (kind == MobKind.RAT_GUARD || kind == MobKind.GOLD_RAT_GUARD) ? 15 : 0;
	}

	// ———————— run/attack/die（逐字取自各 Sprite 类；HeroSprite 变身分支用） ————————

	/** run 播放速度（fps）。 */
	public static int runFps( MobKind kind ){
		switch (kind){
			case RAT:			return 10;
			case SNAKE:			return 8;
			case RAT_GUARD:		return 10;
			case SWARM:			return 15;
			case CRAB:			return 15;
			case GREAT_CRAB:	return 10;	//GreatCrabSprite: run(10) 35,36,37,38
			case SLIME:			return 10;
			case GOO:			return 15;
			case SUPER_SLIME:	return 10;
			case PRISON_GUARD:	return 15;
			case HERMIT_CRAB:	return 10;
			case FETID_RAT:				return 10;	//FetidRatSprite: run(10)
			case GNOLL_SHIELD_BEARER:	return 12;	//GnollShieldBearerSprite: run(12)
			case HARD_SPIKE_ZOMBIE:		return 12;	//HardSpikeZombieSprite: run(12)
			case DM300:					return 12;	//DM100Sprite: run(12)
			case SNAKE_KING:			return 8;	//SnakeKingSprite: run(8)
			case SNIPER_GUARD:			return 15;	//SniperGuardSprite: run(15)
			case ZOMBIE:				return 12;	//ZombieSprite: run(12)
			case SKELETON:				return 15;	//SkeletonSprite: run(15)
			case DWARF_MONK:			return 15;	//MonkSprite: run(15)
			case DARK_KNIGHT_ORC:		return 14;	//DarkOrcSquireSprite: run(14)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: run(10)
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:		return 10;
			case FROST_SLIME:			return 10;	//FrostSlimeSprite: run(10)
			case SNOW_MOUNTAIN_BIGFOOT:	return 10;	//SnowMountainBigfootSprite: run(10)
			case PIONEER_ROBOT:			return 8;	//DeathCavePioneerSprite: run(8)
			case VAMPIRE_BAT:			return 12;	//BatSprite: run(12)
			case MAGIC_ROBOT:			return 8;	//DeathCaveMagicBotSprite: run(8) 4..11
			case MINE_SPIDER:			return 15;	//SpinnerSprite: run(15) 0,2,0,3
			case PUCCI:					return 10;
			case MADE_IN_HEAVEN:		return 14;
			default:			return 10;
		}
	}

	/** run 帧序。 */
	public static int[] runFrames( MobKind kind ){
		switch (kind){
			case RAT:			//RatSprite: run(10) 6,7,8,9,10
			case RAT_GUARD:		//RatGuardSprite: run(10) 6,7,8,9,10（c=0）
			case GOLD_RAT_GUARD:	//RoyalRatGuardSprite: 同 RatGuard（金盾贴图）
				return new int[]{ 6, 7, 8, 9, 10 };
			case SNAKE:			//SnakeSprite: run(8) 4,5,6,7
				return new int[]{ 4, 5, 6, 7 };
			case SWARM:			//SwarmSprite: run(15) 0,1,2,3,4,5
				return new int[]{ 0, 1, 2, 3, 4, 5 };
			case CRAB:			//CrabSprite: run(15) 3,4,5,6
				return new int[]{ 3, 4, 5, 6 };
			case GREAT_CRAB:	//GreatCrabSprite: run(10) 35,36,37,38（+32）
				return new int[]{ 35, 36, 37, 38 };
			case SLIME:			//SlimeSprite: run(10) 0,2,3,3,2,0
			case SUPER_SLIME:	//SuperGiantSlimeSprite: run(10) 0,2,3,3,2,0
				return new int[]{ 0, 2, 3, 3, 2, 0 };
			case GOO:			//GooSprite: run(15) 3,2,1,2
				return new int[]{ 3, 2, 1, 2 };
			case PRISON_GUARD:	//GuardSprite: run(15) 2,3,4,5,6,7
				return new int[]{ 2, 3, 4, 5, 6, 7 };
			case HERMIT_CRAB:	//HermitCrabSprite: run(10) 19,20,21,22（+16）
				return new int[]{ 19, 20, 21, 22 };
			case FETID_RAT:				//FetidRatSprite: run(10) 38,39,40,41,42（+32）
				return new int[]{ 38, 39, 40, 41, 42 };
			case GNOLL_SHIELD_BEARER:	//GnollShieldBearerSprite: run(12) 4,5,6,7
				return new int[]{ 4, 5, 6, 7 };
			case HARD_SPIKE_ZOMBIE:		//HardSpikeZombieSprite: run(12) 4,5,6,5
				return new int[]{ 4, 5, 6, 5 };
			case DM300:					//DM100Sprite: run(12) 6,7,8,9
				return new int[]{ 6, 7, 8, 9 };
			case SNAKE_KING:			//SnakeKingSprite: run(8) 4,5,6,7
				return new int[]{ 4, 5, 6, 7 };
			case SNIPER_GUARD:			//SniperGuardSprite: run(15) 4,5,6,7,8,9
				return new int[]{ 4, 5, 6, 7, 8, 9 };
			case ZOMBIE:				//ZombieSprite: run(12) 4,5,6,5
				return new int[]{ 4, 5, 6, 5 };
			case SKELETON:				//SkeletonSprite: run(15) 4,5,6,7,8,9
				return new int[]{ 4, 5, 6, 7, 8, 9 };
			case DWARF_MONK:			//MonkSprite: run(15) 11,12,13,14,15,16
				return new int[]{ 11, 12, 13, 14, 15, 16 };
			case DARK_KNIGHT_ORC:		//DarkOrcSquireSprite: run(14) 11..18
				return new int[]{ 11, 12, 13, 14, 15, 16, 17, 18 };
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: run(10) 6..13
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:
				return new int[]{ 6, 7, 8, 9, 10, 11, 12, 13 };
			case FROST_SLIME:			//FrostSlimeSprite: run(10) 4..9
				return new int[]{ 4, 5, 6, 7, 8, 9 };
			case SNOW_MOUNTAIN_BIGFOOT:	//SnowMountainBigfootSprite: run(10) 4..11
				return new int[]{ 4, 5, 6, 7, 8, 9, 10, 11 };
			case PIONEER_ROBOT:			//DeathCavePioneerSprite: run(8) 4..11
				return new int[]{ 4, 5, 6, 7, 8, 9, 10, 11 };
			case VAMPIRE_BAT:			//BatSprite: run(12) 0,1
				return new int[]{ 0, 1 };
			case MAGIC_ROBOT:			//DeathCaveMagicBotSprite: run(8) 4..11
				return new int[]{ 4, 5, 6, 7, 8, 9, 10, 11 };
			case MINE_SPIDER:			//SpinnerSprite: run(15) 0,2,0,3
				return new int[]{ 0, 2, 0, 3 };
			case PUCCI:
			case MADE_IN_HEAVEN:
				return new int[]{ 4, 5, 6, 7 };
			case RAT_KING:				//RatKingSprite: run(10) 2,3,4,5,6（c=0）
				return new int[]{ 2, 3, 4, 5, 6 };
			case SMALL_ENERGY_SLIME:	//SmallEnergySlimeSprite: run(10) 0,2,3,3,2,0
				return new int[]{ 0, 2, 3, 3, 2, 0 };
			default:
				return new int[]{ 0 };
		}
	}

	/** attack 播放速度（fps）。 */
	public static int attackFps( MobKind kind ){
		switch (kind){
			case RAT:			return 15;
			case SNAKE:			return 15;
			case RAT_GUARD:		return 15;
			case SWARM:			return 20;
			case CRAB:			return 12;
			case GREAT_CRAB:	return 12;	//GreatCrabSprite: attack(12) 39,40,41
			case SLIME:			return 15;
			case GOO:			return 10;
			case SUPER_SLIME:	return 15;
			case PRISON_GUARD:	return 12;
			case HERMIT_CRAB:	return 12;
			case FETID_RAT:				return 15;	//FetidRatSprite: attack(15)
			case GNOLL_SHIELD_BEARER:	return 12;	//GnollShieldBearerSprite: attack(12)
			case HARD_SPIKE_ZOMBIE:		return 10;	//HardSpikeZombieSprite: attack(10)
			case DM300:					return 12;	//DM100Sprite: attack(12)
			case SNAKE_KING:			return 15;	//SnakeKingSprite: attack(15)
			case SNIPER_GUARD:			return 18;	//SniperGuardSprite: attack(18)
			case ZOMBIE:				return 10;	//ZombieSprite: attack(10)
			case SKELETON:				return 15;	//SkeletonSprite: attack(15)
			case DWARF_MONK:			return 12;	//MonkSprite: attack(12)
			//「动画加速」设置：变怪物挑战里黑暗骑士兽人/雪山大脚怪的英雄形态攻击动画同样 ×2
			//（只改播放帧率，伤害、回合与其它动画不变；与雪原怪物精灵同口径）
			case DARK_KNIGHT_ORC:		return SPDSettings.snowfieldAttackAnimFPS( 16 );	//DarkOrcSquireSprite: attack(16)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: attack(12)
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:		return 12;
			case FROST_SLIME:			return 12;	//FrostSlimeSprite: attack(12)
			case SNOW_MOUNTAIN_BIGFOOT:	return SPDSettings.snowfieldAttackAnimFPS( 12 );	//SnowMountainBigfootSprite: attack(12)
			case PIONEER_ROBOT:			return 12;	//DeathCavePioneerSprite: attack(12)
			case VAMPIRE_BAT:			return 12;	//BatSprite: attack(12)
			case MAGIC_ROBOT:			return 8;	//DeathCaveMagicBotSprite: attack(8) 0..3（远程单位无专属攻击帧）
			case MINE_SPIDER:			return 12;	//SpinnerSprite: attack(12) 0,4,5,0
			case PUCCI:					return 12;
			case MADE_IN_HEAVEN:		return 14;
			default:			return 15;
		}
	}

	/** attack 帧序。 */
	public static int[] attackFrames( MobKind kind ){
		switch (kind){
			case RAT:			//RatSprite: attack(15) 2,3,4,5,0
			case RAT_GUARD:		//RatGuardSprite: attack(15) 2,3,4,5,0（c=0）
			case GOLD_RAT_GUARD:	//RoyalRatGuardSprite: 同 RatGuard（金盾贴图）
				return new int[]{ 2, 3, 4, 5, 0 };
			case SNAKE:			//SnakeSprite: attack(15) 8,9,10,9,0
				return new int[]{ 8, 9, 10, 9, 0 };
			case SWARM:			//SwarmSprite: attack(20) 6,7,8,9
				return new int[]{ 6, 7, 8, 9 };
			case CRAB:			//CrabSprite: attack(12) 7,8,9
				return new int[]{ 7, 8, 9 };
			case GREAT_CRAB:	//GreatCrabSprite: attack(12) 39,40,41（+32）
				return new int[]{ 39, 40, 41 };
			case SLIME:			//SlimeSprite: attack(15) 2,3,4,6,5
			case SUPER_SLIME:	//SuperGiantSlimeSprite: attack(15) 2,3,4,6,5
				return new int[]{ 2, 3, 4, 6, 5 };
			case GOO:			//GooSprite: attack(10) 8,9,10
				return new int[]{ 8, 9, 10 };
			case PRISON_GUARD:	//GuardSprite: attack(12) 8,9,10
				return new int[]{ 8, 9, 10 };
			case HERMIT_CRAB:	//HermitCrabSprite: attack(12) 23,24,25（+16）
				return new int[]{ 23, 24, 25 };
			case FETID_RAT:				//FetidRatSprite: attack(15) 34,35,36,37,32（+32）
				return new int[]{ 34, 35, 36, 37, 32 };
			case GNOLL_SHIELD_BEARER:	//GnollShieldBearerSprite: attack(12) 2,3,0
				return new int[]{ 2, 3, 0 };
			case HARD_SPIKE_ZOMBIE:		//HardSpikeZombieSprite: attack(10) 8,9,10,11
				return new int[]{ 8, 9, 10, 11 };
			case DM300:					//DM100Sprite: attack(12) 2,3,4,0
				return new int[]{ 2, 3, 4, 0 };
			case SNAKE_KING:			//SnakeKingSprite: attack(15) 8,9,10,9,0
				return new int[]{ 8, 9, 10, 9, 0 };
			case SNIPER_GUARD:			//SniperGuardSprite: attack(18) 14,15,16
				return new int[]{ 14, 15, 16 };
			case ZOMBIE:				//ZombieSprite: attack(10) 8,9,10,0
				return new int[]{ 8, 9, 10, 0 };
			case SKELETON:				//SkeletonSprite: attack(15) 14,15,16
				return new int[]{ 14, 15, 16 };
			case DWARF_MONK:			//MonkSprite: attack(12) 3,4,3,4
				return new int[]{ 3, 4, 3, 4 };
			case DARK_KNIGHT_ORC:		//DarkOrcSquireSprite: attack(16) 22..32
				return new int[]{ 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32 };
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: attack(12) 14..19
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:
				return new int[]{ 14, 15, 16, 17, 18, 19 };
			case FROST_SLIME:			//FrostSlimeSprite: attack(12) 10..17
				return new int[]{ 10, 11, 12, 13, 14, 15, 16, 17 };
			case SNOW_MOUNTAIN_BIGFOOT:	//SnowMountainBigfootSprite: attack(12) 12..19
				return new int[]{ 12, 13, 14, 15, 16, 17, 18, 19 };
			case PIONEER_ROBOT:			//DeathCavePioneerSprite: attack(12) 12,13,14,15
				return new int[]{ 12, 13, 14, 15 };
			case VAMPIRE_BAT:			//BatSprite: attack(12) 2,3,0,1
				return new int[]{ 2, 3, 0, 1 };
			case MAGIC_ROBOT:			//DeathCaveMagicBotSprite: attack(8) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case MINE_SPIDER:			//SpinnerSprite: attack(12) 0,4,5,0
				return new int[]{ 0, 4, 5, 0 };
			case PUCCI:
			case MADE_IN_HEAVEN:
				return new int[]{ 8, 9, 10, 11 };
			case RAT_KING:				//RatKingSprite: attack(15) c+0（c=0）
				return new int[]{ 0 };
			case SMALL_ENERGY_SLIME:	//SmallEnergySlimeSprite: attack(15) 2,3,4,6,5
				return new int[]{ 2, 3, 4, 6, 5 };
			default:
				return new int[]{ 0 };
		}
	}

	/** die 播放速度（fps）。 */
	public static int dieFps( MobKind kind ){
		switch (kind){
			case RAT:			return 10;
			case SNAKE:			return 10;
			case RAT_GUARD:		return 10;
			case SWARM:			return 15;
			case CRAB:			return 12;
			case GREAT_CRAB:	return 12;	//GreatCrabSprite: die(12) 42,43,44,45
			case SLIME:			return 10;
			case GOO:			return 10;
			case SUPER_SLIME:	return 10;
			case PRISON_GUARD:	return 8;
			case HERMIT_CRAB:	return 12;
			case FETID_RAT:				return 10;	//FetidRatSprite: die(10)
			case GNOLL_SHIELD_BEARER:	return 12;	//GnollShieldBearerSprite: die(12)
			case HARD_SPIKE_ZOMBIE:		return 10;	//HardSpikeZombieSprite: die(10)
			case DM300:					return 12;	//DM100Sprite: die(12)
			case SNAKE_KING:			return 10;	//SnakeKingSprite: die(10)
			case SNIPER_GUARD:			return 12;	//SniperGuardSprite: die(12)
			case ZOMBIE:				return 10;	//ZombieSprite: die(10)
			case SKELETON:				return 12;	//SkeletonSprite: die(12)
			case DWARF_MONK:			return 15;	//MonkSprite: die(15)
			case DARK_KNIGHT_ORC:		return 12;	//DarkOrcSquireSprite: die(12)
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: die(10)
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:		return 10;
			case FROST_SLIME:			return 10;	//FrostSlimeSprite: die(10)
			case SNOW_MOUNTAIN_BIGFOOT:	return 10;	//SnowMountainBigfootSprite: die(10)
			case PIONEER_ROBOT:			return 10;	//DeathCavePioneerSprite: die(10) 复用 0..3
			case VAMPIRE_BAT:			return 12;	//BatSprite: die(12)
			case MAGIC_ROBOT:			return 10;	//DeathCaveMagicBotSprite: die(10) 0..3
			case MINE_SPIDER:			return 12;	//SpinnerSprite: die(12) 6..9
			case PUCCI:
			case MADE_IN_HEAVEN:		return 8;
			default:			return 10;
		}
	}

	/** die 帧序。 */
	public static int[] dieFrames( MobKind kind ){
		switch (kind){
			case RAT:			//RatSprite: die(10) 11,12,13,14
			case RAT_GUARD:		//RatGuardSprite: die(10) 11,12,13,14（c=0）
			case GOLD_RAT_GUARD:	//RoyalRatGuardSprite: 同 RatGuard（金盾贴图）
				return new int[]{ 11, 12, 13, 14 };
			case SNAKE:			//SnakeSprite: die(10) 11,12,13
				return new int[]{ 11, 12, 13 };
			case SWARM:			//SwarmSprite: die(15) 10,11,12,13,14
				return new int[]{ 10, 11, 12, 13, 14 };
			case CRAB:			//CrabSprite: die(12) 10,11,12,13
				return new int[]{ 10, 11, 12, 13 };
			case GREAT_CRAB:	//GreatCrabSprite: die(12) 42,43,44,45（+32）
				return new int[]{ 42, 43, 44, 45 };
			case SLIME:			//SlimeSprite: die(10) 0,5,6,7
			case SUPER_SLIME:	//SuperGiantSlimeSprite: die(10) 0,5,6,7
				return new int[]{ 0, 5, 6, 7 };
			case GOO:			//GooSprite: die(10) 5,6,7
				return new int[]{ 5, 6, 7 };
			case PRISON_GUARD:	//GuardSprite: die(8) 11,12,13,14
				return new int[]{ 11, 12, 13, 14 };
			case HERMIT_CRAB:	//HermitCrabSprite: die(12) 26,27,28,29（+16）
				return new int[]{ 26, 27, 28, 29 };
			case FETID_RAT:				//FetidRatSprite: die(10) 43,44,45,46（+32）
				return new int[]{ 43, 44, 45, 46 };
			case GNOLL_SHIELD_BEARER:	//GnollShieldBearerSprite: die(12) 8,9,10
				return new int[]{ 8, 9, 10 };
			case HARD_SPIKE_ZOMBIE:		//HardSpikeZombieSprite: die(10) 12,13,14,15
				return new int[]{ 12, 13, 14, 15 };
			case DM300:					//DM100Sprite: die(12) 10,11,12,13,14,15
				return new int[]{ 10, 11, 12, 13, 14, 15 };
			case SNAKE_KING:			//SnakeKingSprite: die(10) 11,12,13
				return new int[]{ 11, 12, 13 };
			case SNIPER_GUARD:			//SniperGuardSprite: die(12) 10,11,12,13
				return new int[]{ 10, 11, 12, 13 };
			case ZOMBIE:				//ZombieSprite: die(10) 12,13,14,15
				return new int[]{ 12, 13, 14, 15 };
			case SKELETON:				//SkeletonSprite: die(12) 10,11,12,13
				return new int[]{ 10, 11, 12, 13 };
			case DWARF_MONK:			//MonkSprite: die(15) 1,7,8,8,9,10
				return new int[]{ 1, 7, 8, 8, 9, 10 };
			case DARK_KNIGHT_ORC:		//DarkOrcSquireSprite: die(12) 44..51
				return new int[]{ 44, 45, 46, 47, 48, 49, 50, 51 };
			case SNOW_GOBLIN_SLING:		//SnowGoblinSprite/SnowSpearGoblinSprite: die(10) 20..24
			case SNOW_GOBLIN_CLUB:
			case SNOW_GOBLIN_SPEAR:
				return new int[]{ 20, 21, 22, 23, 24 };
			case FROST_SLIME:			//FrostSlimeSprite: die(10) 18..25
				return new int[]{ 18, 19, 20, 21, 22, 23, 24, 25 };
			case SNOW_MOUNTAIN_BIGFOOT:	//SnowMountainBigfootSprite: die(10) 20..24
				return new int[]{ 20, 21, 22, 23, 24 };
			case PIONEER_ROBOT:			//DeathCavePioneerSprite: die(10) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case VAMPIRE_BAT:			//BatSprite: die(12) 4,5,6
				return new int[]{ 4, 5, 6 };
			case MAGIC_ROBOT:			//DeathCaveMagicBotSprite: die(10) 0,1,2,3
				return new int[]{ 0, 1, 2, 3 };
			case MINE_SPIDER:			//SpinnerSprite: die(12) 6,7,8,9
				return new int[]{ 6, 7, 8, 9 };
			case PUCCI:
				return new int[]{ 16, 17, 18, 19 };
			case MADE_IN_HEAVEN:
				return new int[]{ 12, 13, 14, 15 };
			case RAT_KING:				//RatKingSprite: die(10) c+0（c=0）
				return new int[]{ 0 };
			case SMALL_ENERGY_SLIME:	//SmallEnergySlimeSprite: die(10) 0,5,6,7
				return new int[]{ 0, 5, 6, 7 };
			default:
				return new int[]{ 0 };
		}
	}

	/**
	 * 构建动画（HeroSprite 变身分支用；hero 的 Animation 即 MovieClip.Animation）。
	 * type：0=idle(循环) 1=run(循环) 2=attack(单次) 3=die(单次)。
	 */
	public static MovieClip.Animation heroAnim( MobKind kind, int type, TextureFilm film ){
		return heroAnim( kind, type, film, 0 );
	}

	/**
	 * 构建动画（HeroSprite 变身分支用）。
	 * type：0=idle(循环) 1=run(循环) 2=attack(单次) 3=die(单次)。
	 * rowOffset：贴图排偏移（鼠守卫破盾时 +15 切换无盾排，见 shieldRowOffset）。
	 */
	public static MovieClip.Animation heroAnim( MobKind kind, int type, TextureFilm film, int rowOffset ){
		int fps;
		int[] frames;
		boolean looped;
		switch (type){
			case 1:		fps = runFps(kind);		frames = runFrames(kind);	looped = true;	break;
			case 2:		fps = attackFps(kind);	frames = attackFrames(kind);looped = false;	break;
			case 3:		fps = dieFps(kind);		frames = dieFrames(kind);	looped = false;	break;
			default:	fps = idleFps(kind);	frames = idleFrames(kind);	looped = true;	break;
		}
		MovieClip.Animation anim = new MovieClip.Animation( fps, looped );
		anim.frames( film, box( frames, rowOffset ) );
		return anim;
	}

	/** int[] → Object[]（Animation.frames 需要 Object... 逐帧索引），并统一加贴图排偏移。 */
	private static Object[] box( int[] a, int rowOffset ){
		Object[] o = new Object[a.length];
		for (int i = 0; i < a.length; i++){
			o[i] = a[i] + rowOffset;
		}
		return o;
	}
}
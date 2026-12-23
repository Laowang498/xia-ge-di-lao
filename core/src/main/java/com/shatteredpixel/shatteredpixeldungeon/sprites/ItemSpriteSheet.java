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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class ItemSpriteSheet {

	public static final int SIZE = 16;

	// Trainer-mode item art approved on 2026-11-12; appended row preserves existing sprite IDs.
	public static final int POKEMON_CALMING_BAIT = 656;
	public static final int POKEMON_GENTLE_POWDER = 657;
	public static final int POKEMON_RELAY_BERRY = 658;
	public static final int POKEMON_NURSING_KIT = 659;
	public static final int POKEMON_COMMAND_BATON = 660;
	public static final int POKEMON_RESONANCE_FORK = 661;
	public static final int POKEMON_RELAY_FLAG = 662;
	public static final int POKEMON_TAMING_HOOK = 663;
	public static final int POKEMON_RELAY_MANTLE = 664;
	public static final int POKEMON_TIDAL_SCALE_ARMOR = 665;
	public static final int POKEMON_THORNSHELL_VEST = 666;
	public static final int POKEMON_RESCUE_TRAINING_SUIT = 667;
	public static final int POKEMON_BINDING_BALL = 668;
	public static final int POKEMON_DUSK_BALL = 669;


	private static final int TX_WIDTH = 256;
	private static final int TX_HEIGHT = 800;   // 第49~50行：宝石系统 27 种宝石 + 宝石拆卸器（768→800）
	                                            //2026-11-19 家园药水配置：追加第44行9个已审核图标（688→704），保留原图全部像素
	                                            //2026-11-18 护甲与弓箭手任务：追加一行10件已审核护甲，保留原图全部像素
	                                            //2026-11-12 宝可梦模式：追加一行14件已审核物品，保留原图全部像素
	                                            //2026-10-16 福星剑：图集由 528 扩至 544（再 1 行 16 槽）
	                                            //2026-10-22 飓风/巨石法杖：图集由 544 扩至 560（再 1 行 16 槽）
	                                            //2026-10-26 应急药瓶饰品：图集由 560 扩至 576（再 1 行 16 槽）
	                                            //2026-10-29 超级饰品 22 件：图集由 576 扩至 608（再 2 行 32 槽）
	                                            //2026-11-01 新增四武器（双头槊/红宝石璀璨之剑/多历亚剑/肉棒含4阶段）：608 扩至 624（再 1 行 16 槽）
	                                            //2026-11-03 僵尸线四甲（幽魂布甲/救主之甲/僵尸之甲/不死之甲）：624 扩至 640（再 1 行 16 槽）
	                                            //2026-11-03 新增六把镰刀/弯刀：640 扩至 656（再 1 行 16 槽）

	private static final int WIDTH = TX_WIDTH / SIZE;

	public static final int SKINNING_CLEAVER = xy(1, 47);
	public static final int TRIANGULAR_DAGGER = xy(2, 47);
	public static final int HOMESTEAD_GUARD_SWORD = xy(3, 47);
	public static final int SERPENT_SPEAR = xy(4, 47);
	public static final int GOLDEN_SERPENT_SPEAR = xy(5, 47);
	public static final int QINGGANG_SWORD = xy(6, 47);
	public static final int BITTER_LYRE = xy(7, 47);
	public static final int SIGHING_LYRE = xy(8, 47);
	public static final int PROUD_LYRE = xy(9, 47);
	public static final int LAST_LYRE = xy(10, 47);
	public static final int CHESS_TAUNT_LEATHER = xy(11, 47);
	public static final int CHESS_THORN_ARMOR = xy(12, 47);
	public static final int CHESS_HUNTER_LEATHER = xy(13, 47);
	public static final int CHESS_REFORGER = xy(15, 47);
	public static final int CHESS_NEGATRON_CLOAK = xy(1, 48);
	public static final int CHESS_IMMORTAL_HEART = xy(2, 48);
	public static final int CHESS_SHIELD_CONVERTER = xy(3, 48);
	public static final int CHESS_BROKEN_QUICKSILVER = xy(4, 48);
	public static final int CHESS_TITAN = xy(5, 48);
	public static final int CHESS_BLUE_BUFF = xy(6, 48);
	public static final int CHESS_QUICKSILVER = xy(7, 48);
	public static final int CHESS_GIANT_SLAYER = xy(8, 48);
	public static final int CHESS_JEWELED_GAUNTLET = xy(9, 48);
	public static final int CHESS_ICEVEIN_ARMOR = xy(10, 48);

	public static TextureFilm film = new TextureFilm( TX_WIDTH, TX_HEIGHT, SIZE, SIZE );

	static {
		assignItemRect(CHESS_TAUNT_LEATHER, 16, 16);
		assignItemRect(CHESS_THORN_ARMOR, 16, 16);
		assignItemRect(CHESS_HUNTER_LEATHER, 16, 16);
		assignItemRect(CHESS_REFORGER, 16, 16);
		assignItemRect(CHESS_NEGATRON_CLOAK, 16, 16);
		assignItemRect(CHESS_IMMORTAL_HEART, 16, 16);
		assignItemRect(CHESS_SHIELD_CONVERTER, 16, 16);
		assignItemRect(CHESS_BROKEN_QUICKSILVER, 16, 16);
		assignItemRect(CHESS_TITAN, 16, 16);
		assignItemRect(CHESS_BLUE_BUFF, 16, 16);
		assignItemRect(CHESS_QUICKSILVER, 16, 16);
		assignItemRect(CHESS_GIANT_SLAYER, 16, 16);
		assignItemRect(CHESS_JEWELED_GAUNTLET, 16, 16);
		assignItemRect(CHESS_ICEVEIN_ARMOR, 16, 16);
	}

	private static int xy(int x, int y){
		x -= 1; y -= 1;
		return x + WIDTH*y;
	}

	private static void assignItemRect( int item, int width, int height ){
		int x = (item % WIDTH) * SIZE;
		int y = (item / WIDTH) * SIZE;
		film.add( item, x, y, x+width, y+height);
	}

	private static final int PLACEHOLDERS   =                               xy(1, 1);   //18 slots
	//SOMETHING is the default item sprite at position 0. May show up ingame if there are bugs.
	public static final int SOMETHING       = PLACEHOLDERS+0;
	public static final int WEAPON_HOLDER   = PLACEHOLDERS+1;
	public static final int ARMOR_HOLDER    = PLACEHOLDERS+2;
	public static final int MISSILE_HOLDER  = PLACEHOLDERS+3;
	public static final int WAND_HOLDER     = PLACEHOLDERS+4;
	public static final int RING_HOLDER     = PLACEHOLDERS+5;
	public static final int ARTIFACT_HOLDER = PLACEHOLDERS+6;
	public static final int TRINKET_HOLDER  = PLACEHOLDERS+7;
	public static final int FOOD_HOLDER     = PLACEHOLDERS+8;
	public static final int BOMB_HOLDER     = PLACEHOLDERS+9;
	public static final int POTION_HOLDER   = PLACEHOLDERS+10;
	public static final int SEED_HOLDER     = PLACEHOLDERS+11;
	public static final int SCROLL_HOLDER   = PLACEHOLDERS+12;
	public static final int STONE_HOLDER    = PLACEHOLDERS+13;
	public static final int ELIXIR_HOLDER   = PLACEHOLDERS+14;
	public static final int SPELL_HOLDER    = PLACEHOLDERS+15;
	public static final int MOB_HOLDER      = PLACEHOLDERS+16;
	public static final int DOCUMENT_HOLDER = PLACEHOLDERS+17;
	static{
		assignItemRect(SOMETHING,       8,  13);
		assignItemRect(WEAPON_HOLDER,   14, 14);
		assignItemRect(ARMOR_HOLDER,    14, 12);
		assignItemRect(MISSILE_HOLDER,  15, 15);
		assignItemRect(WAND_HOLDER,     14, 14);
		assignItemRect(RING_HOLDER,     8,  10);
		assignItemRect(ARTIFACT_HOLDER, 15, 15);
		assignItemRect(TRINKET_HOLDER,  16, 11);
		assignItemRect(FOOD_HOLDER,     15, 11);
		assignItemRect(BOMB_HOLDER,     10, 13);
		assignItemRect(POTION_HOLDER,   12, 14);
		assignItemRect(SEED_HOLDER,     10, 10);
		assignItemRect(SCROLL_HOLDER,   15, 14);
		assignItemRect(STONE_HOLDER,    14, 12);
		assignItemRect(ELIXIR_HOLDER,   12, 14);
		assignItemRect(SPELL_HOLDER,    8,  16);
		assignItemRect(MOB_HOLDER,      15, 14);
		assignItemRect(DOCUMENT_HOLDER, 10, 11);
	}

	private static final int UNCOLLECTIBLE  =                               xy(3, 2);   //14 slots
	public static final int GOLD            = UNCOLLECTIBLE+0;
	public static final int ENERGY          = UNCOLLECTIBLE+1;

	public static final int DEWDROP         = UNCOLLECTIBLE+3;
	public static final int PETAL           = UNCOLLECTIBLE+4;
	public static final int SANDBAG         = UNCOLLECTIBLE+5;
	public static final int SPIRIT_ARROW    = UNCOLLECTIBLE+6;
	
	public static final int TENGU_BOMB      = UNCOLLECTIBLE+8;
	public static final int TENGU_SHOCKER   = UNCOLLECTIBLE+9;
	public static final int GEO_BOULDER     = UNCOLLECTIBLE+10;
	/** 血色露珠（2026-11-05 修复：原 xy(9,39) 与音叉武器撞槽，改用空槽 xy(13,40)=像素(192,624) 的血红露珠贴图）。 */
	public static final int BLOOD_DEW       =                              xy(13, 40);
	static{
		assignItemRect(GOLD,        15, 13);
		assignItemRect(ENERGY,      16, 16);

		assignItemRect(DEWDROP,     10,  9);
		assignItemRect(PETAL,        8,  8);
		assignItemRect(SANDBAG,     10, 10);
		assignItemRect(SPIRIT_ARROW,11, 11);

		assignItemRect(TENGU_BOMB,      10, 10);
		assignItemRect(TENGU_SHOCKER,   10, 10);
		assignItemRect(GEO_BOULDER,     16, 15);
		assignItemRect(BLOOD_DEW,    10,  9);
	}

	private static final int CONTAINERS     =                               xy(1, 3);   //16 slots
	public static final int BONES           = CONTAINERS+0;
	public static final int REMAINS         = CONTAINERS+1;
	public static final int TOMB            = CONTAINERS+2;
	public static final int GRAVE           = CONTAINERS+3;
	public static final int CHEST           = CONTAINERS+4;
	public static final int LOCKED_CHEST    = CONTAINERS+5;
	public static final int CRYSTAL_CHEST   = CONTAINERS+6;
	public static final int EBONY_CHEST     = CONTAINERS+7;
	public static final int ASSASSIN_LIGHT  = CONTAINERS+8;   //刺客轻甲（2阶）
	static{
		assignItemRect(BONES,           14, 11);
		assignItemRect(REMAINS,         14, 11);
		assignItemRect(TOMB,            14, 15);
		assignItemRect(GRAVE,           14, 15);
		assignItemRect(CHEST,           16, 14);
		assignItemRect(LOCKED_CHEST,    16, 14);
		assignItemRect(CRYSTAL_CHEST,   16, 14);
		assignItemRect(EBONY_CHEST,     16, 14);
		assignItemRect(ASSASSIN_LIGHT, 16, 16);
	}

	private static final int MISC_CONSUMABLE =                              xy(1, 4);   //32 slots
	public static final int ANKH            = MISC_CONSUMABLE +0;
	public static final int STYLUS          = MISC_CONSUMABLE +1;
	public static final int SEAL            = MISC_CONSUMABLE +2;
	public static final int TORCH           = MISC_CONSUMABLE +3;
	public static final int BEACON          = MISC_CONSUMABLE +4;
	public static final int HONEYPOT        = MISC_CONSUMABLE +5;
	public static final int SHATTPOT        = MISC_CONSUMABLE +6;
	public static final int IRON_KEY        = MISC_CONSUMABLE +7;
	public static final int GOLDEN_KEY      = MISC_CONSUMABLE +8;
	public static final int CRYSTAL_KEY     = MISC_CONSUMABLE +9;
	public static final int WORN_KEY        = MISC_CONSUMABLE +10;
	public static final int MASK            = MISC_CONSUMABLE +11;
	public static final int CROWN           = MISC_CONSUMABLE +12;
	public static final int AMULET          = MISC_CONSUMABLE +13;
	public static final int MASTERY         = MISC_CONSUMABLE +14;
	public static final int KIT             = MISC_CONSUMABLE +15;
	public static final int SEAL_SHARD      = MISC_CONSUMABLE +16;
	public static final int BROKEN_STAFF    = MISC_CONSUMABLE +17;
	public static final int CLOAK_SCRAP     = MISC_CONSUMABLE +18;
	public static final int BOW_FRAGMENT    = MISC_CONSUMABLE +19;
	public static final int BROKEN_HILT     = MISC_CONSUMABLE +20;
	public static final int TORN_PAGE       = MISC_CONSUMABLE +21;
	public static final int TRINKET_CATA    = MISC_CONSUMABLE +22;
	public static final int SNAKE_EYE       = MISC_CONSUMABLE +23;
	public static final int BLOOD_CHAKRAM   = MISC_CONSUMABLE +24;   //血滴子
	public static final int SECT_ARTIFACT   = MISC_CONSUMABLE +25;   //宗门神器
	public static final int SECT_NOTE       = MISC_CONSUMABLE +26;   //残破的宗门笔记
	public static final int EINO_PANTY      = MISC_CONSUMABLE +27;   //永野一夏的胖次（祭坛束缚事件房奖励）

	static{
		assignItemRect(ANKH,            10, 16);
		assignItemRect(STYLUS,          12, 13);
		
		assignItemRect(SEAL,            13, 13);
		assignItemRect(TORCH,           12, 15);
		assignItemRect(BEACON,          16, 15);
		
		assignItemRect(HONEYPOT,        14, 12);
		assignItemRect(SHATTPOT,        14, 12);
		assignItemRect(IRON_KEY,        8,  14);
		assignItemRect(GOLDEN_KEY,      8,  14);
		assignItemRect(CRYSTAL_KEY,     8,  14);
		assignItemRect(WORN_KEY,        8,  14);
		assignItemRect(MASK,            11,  9);
		assignItemRect(CROWN,           13,  7);
		assignItemRect(AMULET,          16, 16);
		assignItemRect(MASTERY,         13, 16);
		assignItemRect(KIT,             16, 15);

		assignItemRect(SEAL_SHARD,      12, 12);
		assignItemRect(BROKEN_STAFF,    14, 10);
		assignItemRect(CLOAK_SCRAP,      9,  9);
		assignItemRect(BOW_FRAGMENT,    12,  9);
		assignItemRect(BROKEN_HILT,      9,  9);
		assignItemRect(TORN_PAGE,       11, 13);

		assignItemRect(TRINKET_CATA,    12, 11);
		assignItemRect(SNAKE_EYE,       16, 16);
		assignItemRect(BLOOD_CHAKRAM,   16, 16);
		assignItemRect(SECT_ARTIFACT,   16, 16);
		assignItemRect(SECT_NOTE,       16, 16);
		assignItemRect(EINO_PANTY,      16, 16);
	}
	
	private static final int BOMBS          =                               xy(1, 6);   //16 slots
	public static final int BOMB            = BOMBS+0;
	public static final int DBL_BOMB        = BOMBS+1;
	public static final int FIRE_BOMB       = BOMBS+2;
	public static final int FROST_BOMB      = BOMBS+3;
	public static final int REGROWTH_BOMB   = BOMBS+4;
	public static final int SMOKE_BOMB      = BOMBS+5;
	public static final int FLASHBANG       = BOMBS+6;
	public static final int HOLY_BOMB       = BOMBS+7;
	public static final int WOOLY_BOMB      = BOMBS+8;
	public static final int NOISEMAKER      = BOMBS+9;
	public static final int ARCANE_BOMB     = BOMBS+10;
	public static final int SHRAPNEL_BOMB   = BOMBS+11;
	
	static{
		assignItemRect(BOMB,            10, 13);
		assignItemRect(DBL_BOMB,        14, 13);
		assignItemRect(FIRE_BOMB,       13, 12);
		assignItemRect(FROST_BOMB,      13, 12);
		assignItemRect(REGROWTH_BOMB,   13, 12);
		assignItemRect(SMOKE_BOMB,      13, 12);
		assignItemRect(FLASHBANG,       10, 13);
		assignItemRect(HOLY_BOMB,       10, 13);
		assignItemRect(WOOLY_BOMB,      10, 13);
		assignItemRect(NOISEMAKER,      10, 13);
		assignItemRect(ARCANE_BOMB,     10, 13);
		assignItemRect(SHRAPNEL_BOMB,   10, 13);
	}

	private static final int WEP_TIER1      =                               xy(1, 7);   //8 slots
	public static final int WORN_SHORTSWORD = WEP_TIER1+0;
	public static final int CUDGEL          = WEP_TIER1+1;
	public static final int GLOVES          = WEP_TIER1+2;
	public static final int RAPIER          = WEP_TIER1+3;
	public static final int DAGGER          = WEP_TIER1+4;
	public static final int MAGES_STAFF     = WEP_TIER1+5;
	public static final int DARK_STAFF      = WEP_TIER1+6;
	static{
		assignItemRect(WORN_SHORTSWORD, 13, 13);
		assignItemRect(CUDGEL,          15, 15);
		assignItemRect(GLOVES,          12, 16);
		assignItemRect(RAPIER,          16, 16);
		assignItemRect(DAGGER,          12, 13);
		assignItemRect(MAGES_STAFF,     15, 16);
		assignItemRect(DARK_STAFF,      16, 16);
	}

	private static final int WEP_TIER2      =                               xy(9, 7);   //8 slots
	public static final int SHORTSWORD      = WEP_TIER2+0;
	public static final int HAND_AXE        = WEP_TIER2+1;
	public static final int SPEAR           = WEP_TIER2+2;
	public static final int QUARTERSTAFF    = WEP_TIER2+3;
	public static final int DIRK            = WEP_TIER2+4;
	public static final int SICKLE          = WEP_TIER2+5;
	static{
		assignItemRect(SHORTSWORD,      13, 13);
		assignItemRect(HAND_AXE,        12, 14);
		assignItemRect(SPEAR,           16, 16);
		assignItemRect(QUARTERSTAFF,    16, 16);
		assignItemRect(DIRK,            13, 14);
		assignItemRect(SICKLE,          15, 15);
	}

	private static final int WEP_TIER3      =                               xy(1, 8);   //8 slots
	public static final int SWORD           = WEP_TIER3+0;
	public static final int MACE            = WEP_TIER3+1;
	public static final int SCIMITAR        = WEP_TIER3+2;
	public static final int ROUND_SHIELD    = WEP_TIER3+3;
	public static final int SAI             = WEP_TIER3+4;
	public static final int WHIP            = WEP_TIER3+5;
	//天狗系列武器：WEP_TIER3 池尾 2 个空闲槽（xy(7,8)/xy(8,8)），全项目无其它常量引用
	public static final int TENGU_MAGIC_SWORD = WEP_TIER3+6;   //天狗的魔术剑（1阶近战）
	public static final int HEAVY_HAMMER      = WEP_TIER3+7;   //重锤（5阶近战）
	static{
		assignItemRect(SWORD,           14, 14);
		assignItemRect(MACE,            15, 15);
		assignItemRect(SCIMITAR,        13, 16);
		assignItemRect(ROUND_SHIELD,    16, 16);
		assignItemRect(SAI,             16, 16);
		assignItemRect(WHIP,            14, 14);
		assignItemRect(TENGU_MAGIC_SWORD, 16, 16);
		assignItemRect(HEAVY_HAMMER,      16, 16);
	}

	private static final int WEP_TIER4      =                               xy(9, 8);   //8 slots
	public static final int LONGSWORD       = WEP_TIER4+0;
	public static final int BATTLE_AXE      = WEP_TIER4+1;
	public static final int FLAIL           = WEP_TIER4+2;
	public static final int RUNIC_BLADE     = WEP_TIER4+3;
	public static final int ASSASSINS_BLADE = WEP_TIER4+4;
	public static final int CROSSBOW        = WEP_TIER4+5;
	public static final int KATANA          = WEP_TIER4+6;
	static{
		assignItemRect(LONGSWORD,       15, 15);
		assignItemRect(BATTLE_AXE,      16, 16);
		assignItemRect(FLAIL,           14, 14);
		assignItemRect(RUNIC_BLADE,     14, 14);
		assignItemRect(ASSASSINS_BLADE, 14, 15);
		assignItemRect(CROSSBOW,        15, 15);
		assignItemRect(KATANA,          15, 16);
	}

	private static final int WEP_TIER5      =                               xy(1, 9);   //8 slots
	public static final int GREATSWORD      = WEP_TIER5+0;
	public static final int WAR_HAMMER      = WEP_TIER5+1;
	public static final int GLAIVE          = WEP_TIER5+2;
	public static final int GREATAXE        = WEP_TIER5+3;
	public static final int GREATSHIELD     = WEP_TIER5+4;
	public static final int GAUNTLETS       = WEP_TIER5+5;
	public static final int WAR_SCYTHE      = WEP_TIER5+6;
	public static final int RITUAL_DAGGER   = WEP_TIER5+7;
	static{
		assignItemRect(GREATSWORD,  16, 16);
		assignItemRect(WAR_HAMMER,  16, 16);
		assignItemRect(GLAIVE,      16, 16);
		assignItemRect(GREATAXE,    12, 16);
		assignItemRect(GREATSHIELD, 12, 16);
		assignItemRect(GAUNTLETS,   13, 15);
		assignItemRect(WAR_SCYTHE,  14, 15);
		assignItemRect(RITUAL_DAGGER, 16, 16);
	}

	private static final int TIER_FREE_ALT =                              xy(9, 9);   //8 free slots
	public static final int CHANGING_SWORD  = TIER_FREE_ALT+0;   //变化之剑
	public static final int CHANGING_ARMOR  = TIER_FREE_ALT+1;   //变化之甲
	public static final int TRANSMUTE_SWORD = TIER_FREE_ALT+2;   //嬗变之剑
	public static final int GROWTH_SPEAR    = TIER_FREE_ALT+3;   //成长之矛
	public static final int HEX_SHIELD      = TIER_FREE_ALT+4;   //六边形木盾
	public static final int GIANT_SHIELD    = TIER_FREE_ALT+5;   //巨型盾牌
	public static final int SLIME_ARMOR     = TIER_FREE_ALT+6;   //史莱姆护甲
	public static final int RUSTED_DAGGER   = TIER_FREE_ALT+7;   //锈蚀小刀
	static{
		assignItemRect(CHANGING_SWORD,  16, 16);
		assignItemRect(CHANGING_ARMOR,  16, 16);
		assignItemRect(TRANSMUTE_SWORD, 16, 16);
		assignItemRect(GROWTH_SPEAR,    16, 16);
		assignItemRect(HEX_SHIELD,      16, 16);
		assignItemRect(GIANT_SHIELD,    16, 16);
		assignItemRect(SLIME_ARMOR,     16, 16);
		assignItemRect(RUSTED_DAGGER,   16, 15);
	}

	private static final int SHOVEL_SLOTS =                              xy(15, 11);  //2 free slots
	public static final int IRON_SHOVEL    = SHOVEL_SLOTS+0;   //铁铲
	public static final int GOLDEN_SHOVEL  = SHOVEL_SLOTS+1;   //金铁铲（铁铲升级套件形态）
	static{
		assignItemRect(IRON_SHOVEL,    16, 16);
		assignItemRect(GOLDEN_SHOVEL,  16, 16);
	}

	//死亡洞窟：可拾取/放置的矿车轨道（图标取自 rails.png 直轨帧，占用图集末尾空槽）
	private static final int DEATH_CAVE_RAIL_SLOT =                      xy(15, 42);
	public static final int DEATH_CAVE_RAIL = DEATH_CAVE_RAIL_SLOT+0;
	static{
		assignItemRect(DEATH_CAVE_RAIL, 16, 16);
	}

	private static final int T5_CUSTOM   =                                xy(16, 8);  //1 free slot（修复：原xy(15,8)与KATANA=WEP_TIER4+6冲突）
	public static final int DEATH_BLADE  = T5_CUSTOM+0;   //死亡之刃
	static{
		assignItemRect(DEATH_BLADE, 16, 16);
	}

	private static final int T5_CUSTOM2  =                                xy(16, 7);  //1 free slot（实测空槽，位于死亡之刃图标上方）
	public static final int GIANT_BROADSWORD = T5_CUSTOM2+0;   //巨型阔剑
	static{
		assignItemRect(GIANT_BROADSWORD, 16, 16);
	}

	private static final int MISSILE_WEP    =                               xy(1, 10);  //16 slots. 3 per tier + bow
	public static final int SPIRIT_BOW      = MISSILE_WEP+0;
	
	public static final int THROWING_SPIKE  = MISSILE_WEP+1;
	public static final int THROWING_KNIFE  = MISSILE_WEP+2;
	public static final int THROWING_STONE  = MISSILE_WEP+3;
	
	public static final int FISHING_SPEAR   = MISSILE_WEP+4;
	public static final int SHURIKEN        = MISSILE_WEP+5;
	public static final int THROWING_CLUB   = MISSILE_WEP+6;
	
	public static final int THROWING_SPEAR  = MISSILE_WEP+7;
	public static final int BOLAS           = MISSILE_WEP+8;
	public static final int KUNAI           = MISSILE_WEP+9;
	
	public static final int JAVELIN         = MISSILE_WEP+10;
	public static final int TOMAHAWK        = MISSILE_WEP+11;
	public static final int BOOMERANG       = MISSILE_WEP+12;
	
	public static final int TRIDENT         = MISSILE_WEP+13;
	public static final int THROWING_HAMMER = MISSILE_WEP+14;
	public static final int FORCE_CUBE      = MISSILE_WEP+15;
	
	static{
		assignItemRect(SPIRIT_BOW,      16, 16);
		
		assignItemRect(THROWING_SPIKE,  11, 10);
		assignItemRect(THROWING_KNIFE,  12, 13);
		assignItemRect(THROWING_STONE,  12, 10);
		
		assignItemRect(FISHING_SPEAR,   11, 11);
		assignItemRect(SHURIKEN,        12, 12);
		assignItemRect(THROWING_CLUB,   12, 12);
		
		assignItemRect(THROWING_SPEAR,  13, 13);
		assignItemRect(BOLAS,           15, 14);
		assignItemRect(KUNAI,           15, 15);
		
		assignItemRect(JAVELIN,         16, 16);
		assignItemRect(TOMAHAWK,        13, 13);
		assignItemRect(BOOMERANG,       14, 14);
		
		assignItemRect(TRIDENT,         16, 16);
		assignItemRect(THROWING_HAMMER, 12, 12);
		assignItemRect(FORCE_CUBE,      11, 12);
	}
	
	public static final int DARTS    =                                      xy(1, 11);  //16 slots
	public static final int DART            = DARTS+0;
	public static final int ROT_DART        = DARTS+1;
	public static final int INCENDIARY_DART = DARTS+2;
	public static final int ADRENALINE_DART = DARTS+3;
	public static final int HEALING_DART    = DARTS+4;
	public static final int CHILLING_DART   = DARTS+5;
	public static final int SHOCKING_DART   = DARTS+6;
	public static final int POISON_DART     = DARTS+7;
	public static final int CLEANSING_DART  = DARTS+8;
	public static final int PARALYTIC_DART  = DARTS+9;
	public static final int HOLY_DART       = DARTS+10;
	public static final int DISPLACING_DART = DARTS+11;
	public static final int BLINDING_DART   = DARTS+12;
	public static final int BROKEN_BLADE    = DARTS+13;   //破损刃（投掷物行尾部空槽，rect已由下方循环统一分配15×15）
	static {
		for (int i = DARTS; i < DARTS+16; i++)
			assignItemRect(i, 15, 15);
	}
	
	private static final int ARMOR          =                               xy(1, 12);  //16 slots
	public static final int ARMOR_CLOTH     = ARMOR+0;
	public static final int ARMOR_LEATHER   = ARMOR+1;
	public static final int ARMOR_MAIL      = ARMOR+2;
	public static final int ARMOR_SCALE     = ARMOR+3;
	public static final int ARMOR_PLATE     = ARMOR+4;
	public static final int ARMOR_WARRIOR   = ARMOR+5;
	public static final int ARMOR_MAGE      = ARMOR+6;
	public static final int ARMOR_ROGUE     = ARMOR+7;
	public static final int ARMOR_HUNTRESS  = ARMOR+8;
	public static final int ARMOR_DUELIST   = ARMOR+9;
	public static final int ARMOR_CLERIC    = ARMOR+10;
	public static final int CRYSTAL_SHIELD  = ARMOR+11;   //小水晶盾牌（护甲行尾部空槽）
	public static final int LION_HELMET     = ARMOR+13;   //白银狮子头（4阶，护甲行col13）
	public static final int RATTAN_ARMOR    = ARMOR+14;   //藤甲（4阶，护甲行col14）
	public static final int KNIGHT_PLATE    = ARMOR+15;   //板甲（3阶，护甲行col15）
	public static final int ENERGY_CHEST    = CONTAINERS+9;   //能量胸甲（5阶，容器行col9空槽）
	public static final int WITCH_CLOAK     = CONTAINERS+10;  //魔女斗篷（5阶，容器行col10空槽）
	public static final int FRAGILE_MAIL    = CONTAINERS+11;  //易碎锁链甲（2阶，容器行col11空槽）
	public static final int INTACT_MAIL     = CONTAINERS+12;  //完整锁链甲（2阶，容器行col12空槽）
	public static final int BLOOD_TYRANT    = CONTAINERS+13;  //霸王血铠（4阶，容器行col13空槽）
	public static final int BOULDER_ARMOR   = CONTAINERS+14;  //巨石之甲（5阶，容器行col14空槽）
	public static final int DIAMOND_ARMOR   = CONTAINERS+15;  //钻石甲（5阶，容器行col15空槽）

	//不朽斗篷（4阶）/始祖不朽斗篷（5阶，进化形态）：items.png 第34行空槽 xy(2,34)/xy(3,34)
	//（由 tools/_find_free_item_slots.py 复核：未被任何常量声明、PNG 也全空；写入前再次断言 0/256）
	public static final int IMMORTAL_CLOAK  = xy(2, 34);      //不朽斗篷（4阶）
	public static final int ANCESTOR_CLOAK  = xy(3, 34);      //始祖不朽斗篷（5阶，继承者形态）

	//剑仙职业护甲：items.png 第34行 col15 空槽（tools/_find_free_item_slots.py 复核为空）
	public static final int JIANXIAN_ARMOR  = xy(15, 34);     //剑仙甲

	//三件新护甲：row5(像素y64) col13/14/15 连续空槽成组
	private static final int NEW_ARMORS     =                               xy(14, 5);   //3 slots
	public static final int FIRE_AURA_ARMOR       = NEW_ARMORS+0;  //赤炎小甲（2阶）
	public static final int PROJECTILE_GUARD_ARMOR = NEW_ARMORS+1;  //反弹射物护甲（3阶）
	public static final int PRISMATIC_ARMOR        = NEW_ARMORS+2;  //全能护甲（5阶）
	static{
		assignItemRect(FIRE_AURA_ARMOR,        16, 16);
		assignItemRect(PROJECTILE_GUARD_ARMOR, 16, 16);
		assignItemRect(PRISMATIC_ARMOR,        16, 16);
	}
	static{
		assignItemRect(CRYSTAL_SHIELD, 16, 16);
		assignItemRect(LION_HELMET,    16, 16);
		assignItemRect(RATTAN_ARMOR,   16, 16);
		assignItemRect(KNIGHT_PLATE,   16, 16);
		assignItemRect(ENERGY_CHEST,   16, 16);
		assignItemRect(WITCH_CLOAK,    16, 16);
		assignItemRect(FRAGILE_MAIL,   16, 16);
		assignItemRect(INTACT_MAIL,    16, 16);
		assignItemRect(BLOOD_TYRANT,   16, 16);
		assignItemRect(BOULDER_ARMOR,  16, 16);
		assignItemRect(DIAMOND_ARMOR,  16, 16);
		assignItemRect(IMMORTAL_CLOAK, 16, 16);
		assignItemRect(ANCESTOR_CLOAK, 16, 16);
		assignItemRect(JIANXIAN_ARMOR, 16, 16);
		assignItemRect(ARMOR_CLOTH,     15, 12);
		assignItemRect(ARMOR_LEATHER,   14, 13);
		assignItemRect(ARMOR_MAIL,      14, 12);
		assignItemRect(ARMOR_SCALE,     14, 11);
		assignItemRect(ARMOR_PLATE,     12, 12);
		assignItemRect(ARMOR_WARRIOR,   12, 12);
		assignItemRect(ARMOR_MAGE,      15, 15);
		assignItemRect(ARMOR_ROGUE,     14, 12);
		assignItemRect(ARMOR_HUNTRESS,  13, 15);
		assignItemRect(ARMOR_DUELIST,   12, 13);
		assignItemRect(ARMOR_CLERIC,    13, 14);
	}

	                                                                                    //16 free slots
	//破损剑系列/维护套装：护甲行与法杖行之间的空行（16空槽）
	private static final int BROKEN_SWORDS  =                               xy(1, 13);
	public static final int BROKEN_HILT_WEP = BROKEN_SWORDS+0;   //破损剑柄
	public static final int HERO_HOLY_SWORD = BROKEN_SWORDS+1;   //英雄圣剑
	public static final int MAINTENANCE_KIT = BROKEN_SWORDS+2;   //维护套装
	public static final int SILVER_SPEAR    = BROKEN_SWORDS+3;   //银尖枪
	public static final int GOLD_SPEAR      = BROKEN_SWORDS+4;   //金尖枪（银尖枪升级套件形态）
	public static final int UPGRADE_KIT     = BROKEN_SWORDS+5;   //升级套件
	public static final int BOUNCY_SLIME    = BROKEN_SWORDS+6;   //弹力粘液球（2阶投掷武器）
	public static final int WOOD_SPIRIT     = BROKEN_SWORDS+7;   //木灵（5阶投掷武器）
	public static final int GIANT_HEART       = BROKEN_SWORDS+8;   //巨人之心（巨人僵尸掉落食物）
	public static final int COOKED_GIANT_HEART = BROKEN_SWORDS+9;   //熟巨人之心（炼金煮熟版）
	public static final int GIANT_DOUBLE_AXE   = BROKEN_SWORDS+10;  //巨型双刃斧（5阶近战武器）
	public static final int GOLD_FLAIL        = BROKEN_SWORDS+11;  //金链枷（链枷升级套件形态）
	public static final int GOLD_SCIMITAR     = BROKEN_SWORDS+12;  //金弯刀（弯刀升级套件形态）
	public static final int GOLD_KNIGHT_PLATE = BROKEN_SWORDS+13;  //金板甲（板甲升级套件形态）
	public static final int GODKING_SWORD_1    = BROKEN_SWORDS+14;  //神王之剑一阶（tier2）
	public static final int GODKING_SWORD_2    = BROKEN_SWORDS+15;  //神王之剑二阶（tier3）

	//强化石行（独立一行，避免与破损剑系列冲突）
	private static final int SPECIAL_STONES    = xy(13, 15);
	public static final int SPECIAL_STONE        = SPECIAL_STONES+0;  //特异强化石（纯净）
	public static final int CHAOS_SPECIAL_STONE  = SPECIAL_STONES+1;  //混沌特异强化石
	public static final int ALL_IN_GAMBLE        = SPECIAL_STONES+2;  //孤注一掷（消耗品）
	static{
		assignItemRect(BROKEN_HILT_WEP, 16, 16);
		assignItemRect(HERO_HOLY_SWORD, 16, 16);
		assignItemRect(MAINTENANCE_KIT, 16, 16);
		assignItemRect(SILVER_SPEAR,    16, 16);
		assignItemRect(GOLD_SPEAR,      16, 16);
		assignItemRect(UPGRADE_KIT,     16, 16);
		assignItemRect(BOUNCY_SLIME,    15, 15);
		assignItemRect(WOOD_SPIRIT,     15, 15);
		assignItemRect(GIANT_HEART,       16, 16);
		assignItemRect(COOKED_GIANT_HEART, 16, 16);
		assignItemRect(GIANT_DOUBLE_AXE,   16, 16);
		assignItemRect(GOLD_FLAIL,        14, 14);
		assignItemRect(GOLD_SCIMITAR,     13, 16);
		assignItemRect(GOLD_KNIGHT_PLATE, 16, 16);
		assignItemRect(GODKING_SWORD_1, 16, 16);
		assignItemRect(GODKING_SWORD_2, 16, 16);
		assignItemRect(SPECIAL_STONE, 16, 16);
		assignItemRect(CHAOS_SPECIAL_STONE, 16, 16);
		assignItemRect(ALL_IN_GAMBLE, 16, 16);
	}

	//神王之剑三~五阶 + 火刃弹道贴图：神器区(32槽)尾部空槽 xy(13..16,17)（实测全空）
	private static final int GODKING_SLOTS  =                               xy(13, 17);  //4 slots
	public static final int GODKING_SWORD_3 = GODKING_SLOTS+0;   //神王之剑三阶（tier4）
	public static final int GODKING_SWORD_4 = GODKING_SLOTS+1;   //神王之剑四阶（tier4）
	public static final int GODKING_SWORD_5 = GODKING_SLOTS+2;   //炽天使之剑五阶（tier5）
	public static final int FIRE_BLADE      = GODKING_SLOTS+3;   //火刃弹道（投射物贴图）
	static{
		assignItemRect(GODKING_SWORD_3, 16, 16);
		assignItemRect(GODKING_SWORD_4, 16, 16);
		assignItemRect(GODKING_SWORD_5, 16, 16);
		assignItemRect(FIRE_BLADE,      16, 16);
	}

	//营地商人商品：items.png 底部空槽 xy(15,31)/xy(16,31)（实测全空，见 tools/write_merchant_items_icons.py）
	private static final int CAMP_GOODS_SLOTS =                             xy(15, 31);  //2 slots
	public static final int ASSIST_CALLER    = CAMP_GOODS_SLOTS+0;  //协助请求器（召唤村民与弓箭手）
	public static final int EMERGENCY_CALLER = CAMP_GOODS_SLOTS+1;  //紧急救援呼救器
	static{
		assignItemRect(ASSIST_CALLER,    16, 16);
		assignItemRect(EMERGENCY_CALLER, 16, 16);
	}

	//新增武器（铁三叉戟/海盗弯刀/双节棍/铁柄双节棍/小锤/羊角锤）：第19行（像素y=288）xy(2,19) 起 8 格
	private static final int NEW_WEAPONS       =                            xy(2, 19);
	public static final int IRON_TRIDENT         = NEW_WEAPONS+0;   //铁三叉戟（2阶近战·可投掷）
	public static final int GOLD_TRIDENT         = NEW_WEAPONS+1;   //金三叉戟（升级套件金化形态）
	public static final int PIRATE_SCIMITAR      = NEW_WEAPONS+2;   //海盗弯刀（2阶近战）
	public static final int GOLD_PIRATE_SCIMITAR = NEW_WEAPONS+3;   //金海盗弯刀（升级套件金化形态）
	public static final int NUNCHAKU             = NEW_WEAPONS+4;   //双节棍（2阶近战）
	public static final int IRON_NUNCHAKU        = NEW_WEAPONS+5;   //铁柄双节棍（3阶近战）
	public static final int SMALL_HAMMER         = NEW_WEAPONS+6;   //小锤（2阶近战）
	public static final int CLAW_HAMMER          = NEW_WEAPONS+7;   //羊角锤（3阶近战）
	static{
		assignItemRect(IRON_TRIDENT,         16, 16);
		assignItemRect(GOLD_TRIDENT,         16, 16);
		assignItemRect(PIRATE_SCIMITAR,      14, 14);
		assignItemRect(GOLD_PIRATE_SCIMITAR, 14, 14);
		assignItemRect(NUNCHAKU,             16, 16);
		assignItemRect(IRON_NUNCHAKU,        16, 16);
		assignItemRect(SMALL_HAMMER,         14, 14);
		assignItemRect(CLAW_HAMMER,          16, 14);
	}

	//电羊回旋角（5阶投掷武器）：主类 xy() 为 1-based，xy(13,6) = slot92 = items.png 像素 (192,80)
	//（原写成 xy(12,5) 实读 slot75=(176,64)，该区为空白 → 背包/图鉴均不显示图标）
	private static final int HORN_ICON_SLOT  =                              xy(13, 6);
	public static final int ELECTRIC_HORN   = HORN_ICON_SLOT+0;   //电羊回旋角
	static{
		assignItemRect(ELECTRIC_HORN,   16, 16);
	}

	//盈能火炮 / 诸葛连弩 / 能量子弹：第30行空槽 xy(12~14,30) = items.png 像素 (176~208,464)
	//（scripts/tools/free_slots_diff_cannon.py 精确比对"已声明常量 + 全透明"后实测空闲；写入前再次断言 0/256）
	private static final int CANNON_SERIES_SLOTS =                          xy(12, 30);
	public static final int ENERGY_CANNON   = CANNON_SERIES_SLOTS+0;  //盈能火炮（5阶近战·带射程）
	public static final int ZHUGE_CROSSBOW  = CANNON_SERIES_SLOTS+1;  //诸葛连弩（杂物）
	public static final int CANNON_BULLET   = CANNON_SERIES_SLOTS+2;  //能量子弹（弹道视觉载体）
	static{
		assignItemRect(ENERGY_CANNON,   16, 16);
		assignItemRect(ZHUGE_CROSSBOW,  16, 16);
		assignItemRect(CANNON_BULLET,   16, 16);
	}

	//新增四件武器图标：第20/22/32行末尾空槽（实测"未声明且全透明"，写入前再次断言 0/256）
	private static final int NEW_WEAPONS_ROW20 =                            xy(15, 20);
	public static final int RATTAN_WHIP         = NEW_WEAPONS_ROW20+0;  //藤条鞭子（2阶近战·鞭）
	public static final int SEEDED_WHIP         = NEW_WEAPONS_ROW20+1;  //粘种之鞭子（2阶近战·鞭）
	private static final int NEW_WEAPONS_ROW22 =                            xy(15, 22);
	public static final int ENERGIZED_WARHAMMER = NEW_WEAPONS_ROW22+0;  //盈能战锤（4阶近战）
	public static final int LIGHTNING_WARHAMMER = NEW_WEAPONS_ROW22+1;  //闪电盈能战锤（电场转变形态）
	private static final int NEW_WEAPONS_ROW32 =                            xy(15, 32);
	public static final int IRON_THROWING_KNIFE = NEW_WEAPONS_ROW32+0;  //铁飞刀（3阶投掷·未附魔）
	public static final int KNIFE_TIPPED        = NEW_WEAPONS_ROW32+1;  //铁飞刀附魔形态（淤腐/毒液飞刃共用）
	static{
		assignItemRect(RATTAN_WHIP,         14, 14);
		assignItemRect(SEEDED_WHIP,         14, 14);
		assignItemRect(ENERGIZED_WARHAMMER, 16, 16);
		assignItemRect(LIGHTNING_WARHAMMER, 16, 16);
		assignItemRect(IRON_THROWING_KNIFE, 15, 15);
		assignItemRect(KNIFE_TIPPED,        16, 15);
	}

	//忍者飞刀 / 月刃武器链：第23/26/27行空槽（实测"未声明且全透明"，写入前断言 0/256）
	private static final int NINJA_KNIFE_SLOT      =                        xy(13, 23);
	public static final int NINJA_THROWING_KNIFE   = NINJA_KNIFE_SLOT;    //忍者飞刀（4阶投掷）
	private static final int MOON_BLADE_SLOT       =                        xy(7, 26);
	public static final int MOON_BLADE             = MOON_BLADE_SLOT+0;   //月刃（3阶近战）
	public static final int DUAL_MOON_BLADE        = MOON_BLADE_SLOT+1;   //双月刃（月刃合并形态·3阶）
	private static final int DUAL_HUA_MOON_SLOT    =                        xy(16, 27);
	public static final int DUAL_HUA_MOON_BLADE    = DUAL_HUA_MOON_SLOT;  //双华月刃（5阶近战·充能）
	static{
		assignItemRect(NINJA_THROWING_KNIFE, 16, 16);
		assignItemRect(MOON_BLADE,           16, 16);
		assignItemRect(DUAL_MOON_BLADE,      16, 16);
		assignItemRect(DUAL_HUA_MOON_BLADE,  16, 16);
	}

	//小木盾（1阶近战武器）：第19行新增武器区尾部空槽 xy(11,19) = items.png 像素 (160,288)（实测空闲槽）
	private static final int SMALL_SHIELD_SLOT =                            xy(11, 19);
	public static final int SMALL_WOODEN_SHIELD = SMALL_SHIELD_SLOT;  //普通小木盾
	static{
		assignItemRect(SMALL_WOODEN_SHIELD, 16, 16);
	}

	//新增三武器（普通铁琥/多爪铁琥/华山力斧）：图集扩行后第33行（0基行32）xy(1,33)+0..+2 = items.png 像素 (0~32,512)
	private static final int NEW_WEAPONS_ROW33 =                            xy(1, 33);
	public static final int IRON_CLAW          = NEW_WEAPONS_ROW33+0;  //普通铁琥（2阶近战·爪）
	public static final int MULTI_CLAW         = NEW_WEAPONS_ROW33+1;  //多爪铁琥（3阶近战·爪）
	public static final int HUASHAN_AXE        = NEW_WEAPONS_ROW33+2;  //华山力斧（5阶近战·斧）
	static{
		assignItemRect(IRON_CLAW,   16, 16);
		assignItemRect(MULTI_CLAW,  16, 16);
		assignItemRect(HUASHAN_AXE, 16, 16);
	}

	//新增四件武器（抚慰之爪/钻石巨锤/普通长矛/倒勾长矛）：第33行末尾空槽 xy(14,33)~(16,33) 与 xy(16,21)
	//（tools 实测“无常量声明 + 全透明”，写入前再次断言 0/256）
	private static final int NEW_WEAPONS_ROW33_TAIL =                       xy(14, 33);  //3 slots
	public static final int SOOTHING_CLAW       = NEW_WEAPONS_ROW33_TAIL+0;  //抚慰之爪（3阶近战·爪）
	public static final int DIAMOND_GREAT_HAMMER = NEW_WEAPONS_ROW33_TAIL+1;//钻石巨锤（5阶近战·锤）
	public static final int PLAIN_SPEAR         = NEW_WEAPONS_ROW33_TAIL+2;  //普通长矛（1阶近战·矛）
	private static final int NEW_WEAPONS_COL16_ROW21 =                      xy(16, 21);  //1 slot
	public static final int BARBED_SPEAR        = NEW_WEAPONS_COL16_ROW21;   //倒勾长矛（2阶近战·矛）
	static{
		assignItemRect(SOOTHING_CLAW,        16, 16);
		assignItemRect(DIAMOND_GREAT_HAMMER,  16, 16);
		assignItemRect(PLAIN_SPEAR,           16, 16);
		assignItemRect(BARBED_SPEAR,          16, 16);
	}

	//新增两把法杖（飓风法杖/巨石法杖）：图集扩至 560 后第 35 行起始两槽 xy(1,35) = items.png 像素 (0,544)
	private static final int NEW_WANDS_ROW35 =                               xy(1, 35);  //2 slots
	public static final int HURRICANE_WAND      = NEW_WANDS_ROW35+0;         //飓风法杖
	public static final int BOULDER_WAND       = NEW_WANDS_ROW35+1;          //巨石法杖
	static{
		assignItemRect(HURRICANE_WAND, 16, 16);
		assignItemRect(BOULDER_WAND,   16, 16);
	}

	//金箱子（观察者通关奖励箱·金版）：第33行 xy(5,33) = items.png 像素 (64,512)（实测空闲槽；形状同 CHEST、金配色）
	public static final int GOLDEN_CHEST       =                              xy(5, 33);
	static{
		assignItemRect(GOLDEN_CHEST, 16, 14);
	}
	//大力士皮肤「深海女仆」初始武器铁盆：第36行第16列（xy 是 1 基 -> 实际像素 (15*16, 35*16)，16x16）
	public static final int BASIN_STEEL       =                              xy(16, 36);
	static{
		assignItemRect(BASIN_STEEL, 16, 16);
	}

	//炸弹工厂（5阶特殊近战·充能召唤）：第33行 xy(6,33) = items.png 像素 (80,512)
	//（tools/write_bombfactory_icon.py 实测"无常量声明 + 全透明"后写入；内容 15x15）
	public static final int BOMB_FACTORY       =                              xy(6, 33);
	static{
		assignItemRect(BOMB_FACTORY, 15, 15);
	}

	//时间之钟 / 破损的时间之钟（时间领主掉落物）：第33行 xy(7,33)、xy(8,33) = items.png 像素 (96,512)、(112,512)
	//（tools/write_timeclock_icons.py 实测"无常量声明 + 全透明"后写入；各 16x16）
	private static final int TIMECLOCK_SLOTS   =                            xy(7, 33);
	public static final int TIME_CLOCK         = TIMECLOCK_SLOTS+0;  //时间之钟
	public static final int BROKEN_TIME_CLOCK  = TIMECLOCK_SLOTS+1;  //破损的时间之钟
	static{
		assignItemRect(TIME_CLOCK,        16, 16);
		assignItemRect(BROKEN_TIME_CLOCK, 16, 16);
	}

	//福星剑（1阶特殊近战·纯被动，福星系统专属）：图集扩行后第34行 xy(1,34) = items.png 像素 (0,528)
	//（36~53行已满，新增一行；写入前断言该区域全透明）
	private static final int LUCKY_STAR_SLOT   =                            xy(1, 34);
	public static final int LUCKY_STAR_SWORD  = LUCKY_STAR_SLOT;
	static{
		assignItemRect(LUCKY_STAR_SWORD, 16, 16);
	}

	//新增三件投掷武器（竹矛/小投斧/开天双刃巨斧）：第40行空槽 xy(6~8,40) = items.png 像素 (80~112,624)
	//（0基 row39 col5/6/7，本图集 40 行，row35 col3/4/5 已被占用故改用末行；写入前断言 0/256；来源 16x16 Weapons RPG Icons\普通武器.png）
	private static final int NEW_MISSILES_ROW39 =                            xy(6, 40);  //3 slots
	public static final int BAMBOO_SPEAR        = NEW_MISSILES_ROW39+0;  //竹矛（2阶投掷）
	public static final int SMALL_THROWING_AXE  = NEW_MISSILES_ROW39+1;  //小投斧（3阶投掷）
	public static final int SKY_SPLITTER_AXE    = NEW_MISSILES_ROW39+2;  //开天双刃巨斧（5阶投掷）
	static{
		assignItemRect(BAMBOO_SPEAR,       16, 16);
		assignItemRect(SMALL_THROWING_AXE, 15, 12);
		assignItemRect(SKY_SPLITTER_AXE,   16, 16);
	}

	//忍者刮刀（2阶近战·鼠王宝库金宝箱/商店专属）：第34行空槽 xy(4,34) = items.png 像素 (48,528)
	//（写入前断言该区域全透明：xy(2,34)/xy(3,34) 已被不朽斗篷/始祖不朽斗篷占用，xy(4,34) 起实测全空）
	public static final int NINJA_SCRAPER = xy(4, 34);
	static{
		assignItemRect(NINJA_SCRAPER, 16, 16);
	}

	//黑暗之剑（变怪物挑战·黑暗骑士兽人专属武器，同一物品三阶）：第34行空槽 xy(5~7,34) = items.png 像素 (64~96,528)
	//（写入前断言该区域全透明：xy(1~4,34) 已被福星剑/不朽斗篷/始祖不朽斗篷/忍者刮刀占用；来源 图片\大量武器图片\629c6ec6f46e6ff5\SwordSet 第8排 6/7/8，原色直贴）
	private static final int DARK_SWORD_SLOTS =                            xy(5, 34);
	public static final int DARK_SWORD_FORM1  = DARK_SWORD_SLOTS+0;  //黑暗之剑·一阶
	public static final int DARK_SWORD_FORM2  = DARK_SWORD_SLOTS+1;  //黑暗之剑·二阶
	public static final int DARK_SWORD_CHARLIE= DARK_SWORD_SLOTS+2;  //查理轻取者·三阶
	static{
		assignItemRect(DARK_SWORD_FORM1,  16, 16);
		assignItemRect(DARK_SWORD_FORM2,  16, 16);
		assignItemRect(DARK_SWORD_CHARLIE,16, 16);
	}

	//木棒（3阶近战·棒；变怪物挑战·雪原哥布林形态被动武器）：第34行空槽 xy(8,34) = items.png 像素 (128,544)
	//（tools/draw_wooden_club_icon.py 实测该区域 0/256 全透明；手工像素绘制，暗色描边 + 亮木高光）
	public static final int WOODEN_CLUB = xy(8, 34);
	static{
		assignItemRect(WOODEN_CLUB, 16, 16);
	}

	//新增六把镰刀/弯刀（2026-11-03）：图集扩行后第 41 行 xy(1,41)~(6,41) = items.png 像素 (0~80,640)
	//（tools/write_6sickles_icons.py 写入前断言新行全透明；来源 16x16 Weapons RPG Icons 普通武器/钻石武器）
	private static final int NEW_SICKLES_ROW41 =                         xy(1, 41);
	public static final int BANDIT_SABER        = NEW_SICKLES_ROW41+0;  //强盗掠刀（3阶近战）
	public static final int SAWTOOTH_BANDIT_SCIMITAR = NEW_SICKLES_ROW41+1; //锯齿强盗弯刀（4阶近战）
	public static final int ONE_HAND_SICKLE     = NEW_SICKLES_ROW41+2;  //单手镰刀（2阶近战）
	public static final int MULTI_TOOTH_SICKLE  = NEW_SICKLES_ROW41+3;  //多齿镰刀（3阶近战）
	public static final int SHADOW_SICKLE       = NEW_SICKLES_ROW41+4;  //暗影镰刀（4阶近战·黑紫）
	public static final int DIAMOND_SICKLE      = NEW_SICKLES_ROW41+5;  //钻石镰刀（4阶近战）
	static{
		assignItemRect(BANDIT_SABER,             16, 16);
		assignItemRect(SAWTOOTH_BANDIT_SCIMITAR, 16, 16);
		assignItemRect(ONE_HAND_SICKLE,          16, 16);
		assignItemRect(MULTI_TOOTH_SICKLE,       16, 16);
		assignItemRect(SHADOW_SICKLE,            16, 16);
		assignItemRect(DIAMOND_SICKLE,           16, 16);
	}

	//新增三武器（噬血剑/不完整的海神三叉戟/海神三叉戟）：第41行空槽 xy(7~9,41) = items.png 像素 (96~128,640)
	//（0基 row40 col6/7/8，scan 实测全空；写入前断言 0/256；来源 Fantasy Swords pack Slice16 红染 + 钻石武器.png c23r3/c23r4）
	private static final int NEW_WEAPONS_ROW41_B =                          xy(7, 41);  //3 slots
	public static final int BLOODTHIRST_SWORD   = NEW_WEAPONS_ROW41_B+0;  //噬血剑（5阶近战）
	public static final int INCOMPLETE_TRIDENT  = NEW_WEAPONS_ROW41_B+1;  //不完整的海神三叉戟（4阶近战+投掷）
	public static final int POSEIDON_TRIDENT    = NEW_WEAPONS_ROW41_B+2;  //海神三叉戟（5阶近战+投掷）
	static{
		assignItemRect(BLOODTHIRST_SWORD,  12, 12);
		assignItemRect(INCOMPLETE_TRIDENT, 16, 16);
		assignItemRect(POSEIDON_TRIDENT,   16, 16);
	}

	//拆弹包 / 拆包神器（2026-11-05）：第41行空槽 xy(10,41)/xy(11,41) = items.png 像素 (144,640)/(160,640)
	//（写入前实测该两格 0/256 全透明；来源 素材候选\拆弹包.png / 拆包神器.png，已居中裁成 16x16）
	private static final int DEFUSE_SLOTS     =                            xy(10, 41);
	public static final int DEFUSE_KIT        = DEFUSE_SLOTS+0;  //拆弹包
	public static final int DEFUSE_ARTIFACT   = DEFUSE_SLOTS+1;  //拆包神器
	static{
		assignItemRect(DEFUSE_KIT,      16, 16);
		assignItemRect(DEFUSE_ARTIFACT, 16, 16);
	}

	//臻冰之棒（5阶近战·棒；变怪物挑战·雪山大脚怪形态专属武器，自带寒霜附魔）：第34行空槽 xy(10,34) = items.png 像素 (144,528)
	//（2026-10-19 实测该槽 0/256 全透明：xy(1~8,34) 已被福星剑/不朽斗篷/始祖不朽斗篷/忍者刮刀/黑暗之剑×3/木棒占用）
	public static final int HAIL_ICE_ROD = xy(10, 34);
	static{
		assignItemRect(HAIL_ICE_ROD, 16, 16);
	}

	//君王之剑（剑仙初始主剑·10 阶段进阶外观）：第 35 行空槽 xy(3,35)~xy(12,35) = items.png 像素 (32,544)~(176,544)
	//（写入前 PIL 实测该 10 格全部 0 个非透明像素；xy(1,35)/xy(2,35) 已被飓风法杖/巨石法杖占用；
	//  来源 图片\大量武器图片\629c6ec6f46e6ff5\SwordSet 倒数第二排，原色直贴，10 格均为原生 16×16 无需 rect）
	private static final int JUNWANG_SWORD_STAGES =                          xy(3, 35);
	public static final int JUNWANG_SWORD_S1  = JUNWANG_SWORD_STAGES+0;   //阶段1（+0 级）
	public static final int JUNWANG_SWORD_S2  = JUNWANG_SWORD_STAGES+1;   //阶段2（+1 级）
	public static final int JUNWANG_SWORD_S3  = JUNWANG_SWORD_STAGES+2;   //阶段3（+2 级）
	public static final int JUNWANG_SWORD_S4  = JUNWANG_SWORD_STAGES+3;   //阶段4（+3 级）
	public static final int JUNWANG_SWORD_S5  = JUNWANG_SWORD_STAGES+4;   //阶段5（+4 级）
	public static final int JUNWANG_SWORD_S6  = JUNWANG_SWORD_STAGES+5;   //阶段6（+5 级）
	public static final int JUNWANG_SWORD_S7  = JUNWANG_SWORD_STAGES+6;   //阶段7（+6 级）
	public static final int JUNWANG_SWORD_S8  = JUNWANG_SWORD_STAGES+7;   //阶段8（+7 级）
	public static final int JUNWANG_SWORD_S9  = JUNWANG_SWORD_STAGES+8;   //阶段9（+8 级）
	public static final int JUNWANG_SWORD_S10 = JUNWANG_SWORD_STAGES+9;   //阶段10（+9 级及以上）

	//生日彩蛋·大虾/熟大虾：第 35 行尾部空槽 xy(13,35)/xy(14,35) = items.png 像素 (192,544)/(208,544)
	//（写入前 PIL 实测 0 个非透明像素，且源码无常量声明；内容由手工像素稿写入，16x16 紧贴槽位左上）
	private static final int BIRTHDAY_SHRIMP_SLOTS =                          xy(13, 35);  //2 slots
	public static final int BIG_SHRIMP         = BIRTHDAY_SHRIMP_SLOTS+0;  //大虾（生）
	public static final int COOKED_BIG_SHRIMP  = BIRTHDAY_SHRIMP_SLOTS+1;  //熟大虾
	static{
		assignItemRect(BIG_SHRIMP,        16, 16);
		assignItemRect(COOKED_BIG_SHRIMP, 16, 16);
	}

	//魔法斗篷三件套：第29行（节日食物行）尾部空槽 xy(12~14,29) = items.png 像素 (176~208,448)（实测空闲槽）
	private static final int MAGIC_CLOAK_SLOTS =                            xy(12, 29);
	public static final int SMALL_MAGIC_CLOAK  = MAGIC_CLOAK_SLOTS+0;  //小魔法斗篷（2阶）
	public static final int STAR_NIGHT_CLOAK   = MAGIC_CLOAK_SLOTS+1;  //星夜斗篷（4阶）
	public static final int COSMIC_CLOAK       = MAGIC_CLOAK_SLOTS+2;  //宇宙斗篷（5阶）
	static{
		assignItemRect(SMALL_MAGIC_CLOAK,  16, 16);
		assignItemRect(STAR_NIGHT_CLOAK,   16, 16);
		assignItemRect(COSMIC_CLOAK,       16, 16);
	}

	//强化灵能弓（围攻事件胜利奖励）：xy(13,12) = slot188 = items.png 像素 (192,176)（实测空闲槽）
	private static final int SIEGE_REWARD_SLOT =                            xy(13, 12);
	public static final int ENHANCED_SPIRIT_BOW = SIEGE_REWARD_SLOT;  //强化灵能弓

	//强化石·女猎手艺术家：大狙（灵能弓的艺术家方向显示图标）
	//注意 xy() 为 1 基换算：xy(9,40) → items.png 0基格 (8,39)，图标实际写在该格（125px，基线该格为空）
	public static final int BIG_SNIPER = xy(9, 40);
	static{
		assignItemRect(ENHANCED_SPIRIT_BOW, 16, 16);
		assignItemRect(BIG_SNIPER, 16, 16);
	}

	//大白鲨系列（2026-11-10）：第40行尾部空槽 xy(15,40)/xy(16,40)、第41行空槽 xy(13,41)
	//（写入前 PIL 实测 0 个非透明像素；牙齿/匕首/技能图标均为手工像素 16x16）
	private static final int SHARK_ICON_SLOTS = xy(15, 40);
	public static final int GREAT_WHITE_SHARK_TOOTH  = SHARK_ICON_SLOTS+0;  //大白鲨之牙
	public static final int GREAT_WHITE_SHARK_DAGGER = SHARK_ICON_SLOTS+1;  //大白鲨锯齿匕首
	public static final int SHARK_RUSH_ICON          = xy(13, 41);          //鲨鱼突袭技能图标
	static{
		assignItemRect(GREAT_WHITE_SHARK_TOOTH,  16, 16);
		assignItemRect(GREAT_WHITE_SHARK_DAGGER, 16, 16);
		assignItemRect(SHARK_RUSH_ICON,          16, 16);
	}

	//亚托克斯之剑（2026-11-11）：第41行尾部空槽 xy(14,41)（写入前 PIL 实测 0 个非透明像素；
	//素材来自 SwordSet 400 帧序列第15排第9列，玩家已定稿）
	public static final int AATROX_SWORD = xy(14, 41);
	static{
		assignItemRect(AATROX_SWORD, 16, 16);
	}

	//新增三件铠甲：第21行（像素y=320）xy(13,21) 起 3 格（异卷轴行尾部空槽，实测全空）
	private static final int NEW_ARMORS_ROW21  =                             xy(13, 21);
	public static final int OSTAN_HEAVY_ARMOR      = NEW_ARMORS_ROW21+0;  //奥斯坦重甲（5阶）
	public static final int MEDIEVAL_KNIGHT_ARMOR  = NEW_ARMORS_ROW21+1;  //中世纪骑士铠甲（3阶）
	public static final int PALADIN_ARMOR          = NEW_ARMORS_ROW21+2;  //圣骑士铠甲（4阶）
	static{
		assignItemRect(OSTAN_HEAVY_ARMOR,     16, 16);
		assignItemRect(MEDIEVAL_KNIGHT_ARMOR, 16, 16);
		assignItemRect(PALADIN_ARMOR,         16, 16);
	}

	//小镰刀/马来剑（2阶近战，含金化形态）：第19行尾部空槽 xy(13,19) = items.png 像素 (192,288)（实测空闲槽）
	private static final int SICKLE_MALAY_SLOTS =                           xy(13, 19);
	public static final int SMALL_SICKLE      = SICKLE_MALAY_SLOTS+0;  //小镰刀（2阶近战）
	public static final int GOLD_SMALL_SICKLE = SICKLE_MALAY_SLOTS+1;  //金小镰刀（升级套件金化形态）
	public static final int MALAY_SWORD       = SICKLE_MALAY_SLOTS+2;  //马来剑（2阶近战）
	public static final int GOLD_MALAY_SWORD  = SICKLE_MALAY_SLOTS+3;  //金马来剑（升级套件金化形态）
	static{
		assignItemRect(SMALL_SICKLE,      16, 14);
		assignItemRect(GOLD_SMALL_SICKLE, 16, 14);
		assignItemRect(MALAY_SWORD,       16, 16);
		assignItemRect(GOLD_MALAY_SWORD,  16, 16);
	}

	private static final int WANDS              =                           xy(1, 14);  //16 slots
	public static final int WAND_MAGIC_MISSILE  = WANDS+0;
	public static final int WAND_FIREBOLT       = WANDS+1;
	public static final int WAND_FROST          = WANDS+2;
	public static final int WAND_LIGHTNING      = WANDS+3;
	public static final int WAND_DISINTEGRATION = WANDS+4;
	public static final int WAND_PRISMATIC_LIGHT= WANDS+5;
	public static final int WAND_CORROSION      = WANDS+6;
	public static final int WAND_LIVING_EARTH   = WANDS+7;
	public static final int WAND_BLAST_WAVE     = WANDS+8;
	public static final int WAND_CORRUPTION     = WANDS+9;
	public static final int WAND_WARDING        = WANDS+10;
	public static final int WAND_REGROWTH       = WANDS+11;
	public static final int WAND_TRANSFUSION    = WANDS+12;
	public static final int WAND_CHAIN          = WANDS+13;
	public static final int WAND_DEATH_NOTE     = WANDS+14;
	public static final int WAND_UNDEAD_LANTERN = WANDS+15;  //亡灵灯笼（亡灵女王掉落）
	static {
		for (int i = WANDS; i < WANDS+16; i++)
			assignItemRect(i, 14, 14);
	}

	private static final int RINGS          =                               xy(1, 15);  //16 slots
	public static final int RING_GARNET     = RINGS+0;
	public static final int RING_RUBY       = RINGS+1;
	public static final int RING_TOPAZ      = RINGS+2;
	public static final int RING_EMERALD    = RINGS+3;
	public static final int RING_ONYX       = RINGS+4;
	public static final int RING_OPAL       = RINGS+5;
	public static final int RING_TOURMALINE = RINGS+6;
	public static final int RING_SAPPHIRE   = RINGS+7;
	public static final int RING_AMETHYST   = RINGS+8;
	public static final int RING_QUARTZ     = RINGS+9;
	public static final int RING_AGATE      = RINGS+10;
	public static final int RING_DIAMOND    = RINGS+11;
	public static final int RING_MOONSTONE  = RINGS+15;  //月光石（第13种宝石外观，魔法戒指用；items.png 像素240,224）
	public static final int RING_STARSTONE  = xy(13, 25);  //星辉石（第14种宝石外观，召唤物戒指用；items.png 像素192,384）
	static {
		for (int i = RINGS; i < RINGS+16; i++)
			assignItemRect(i, 8, 10);
		assignItemRect(RING_STARSTONE, 8, 10);
	}

	private static final int ARTIFACTS          =                            xy(1, 16);  //32 slots
	public static final int ARTIFACT_CLOAK      = ARTIFACTS+0;
	public static final int ARTIFACT_ARMBAND    = ARTIFACTS+1;
	public static final int ARTIFACT_CAPE       = ARTIFACTS+2;
	public static final int ARTIFACT_TALISMAN   = ARTIFACTS+3;
	public static final int ARTIFACT_HOURGLASS  = ARTIFACTS+4;
	public static final int ARTIFACT_TOOLKIT    = ARTIFACTS+5;
	public static final int ARTIFACT_SPELLBOOK  = ARTIFACTS+6;
	public static final int ARTIFACT_BEACON     = ARTIFACTS+7;
	public static final int ARTIFACT_CHAINS     = ARTIFACTS+8;
	public static final int ARTIFACT_HORN1      = ARTIFACTS+9;
	public static final int ARTIFACT_HORN2      = ARTIFACTS+10;
	public static final int ARTIFACT_HORN3      = ARTIFACTS+11;
	public static final int ARTIFACT_HORN4      = ARTIFACTS+12;
	public static final int ARTIFACT_CHALICE1   = ARTIFACTS+13;
	public static final int ARTIFACT_CHALICE2   = ARTIFACTS+14;
	public static final int ARTIFACT_CHALICE3   = ARTIFACTS+15;
	public static final int ARTIFACT_SANDALS    = ARTIFACTS+16;
	public static final int ARTIFACT_SHOES      = ARTIFACTS+17;
	public static final int ARTIFACT_BOOTS      = ARTIFACTS+18;
	public static final int ARTIFACT_GREAVES    = ARTIFACTS+19;
	public static final int ARTIFACT_ROSE1      = ARTIFACTS+20;
	public static final int ARTIFACT_ROSE2      = ARTIFACTS+21;
	public static final int ARTIFACT_ROSE3      = ARTIFACTS+22;
	public static final int ARTIFACT_TOME       = ARTIFACTS+23;
	public static final int ARTIFACT_KEY        = ARTIFACTS+24;
	public static final int ARTIFACT_CRYSTAL_BALL = ARTIFACTS+25;
	public static final int ARTIFACT_FENCERS_RELIC = ARTIFACTS+26;
	public static final int ARTIFACT_RECYCLE_FORGE = ARTIFACTS+27;
	public static final int ARTIFACT_CAPTIVE_HAND = xy(14, 47);
	static{
		assignItemRect(ARTIFACT_CLOAK,      9,  15);
		assignItemRect(ARTIFACT_ARMBAND,    16, 13);
		assignItemRect(ARTIFACT_CAPE,       16, 14);
		assignItemRect(ARTIFACT_TALISMAN,   15, 13);
		assignItemRect(ARTIFACT_HOURGLASS,  13, 16);
		assignItemRect(ARTIFACT_TOOLKIT,    15, 13);
		assignItemRect(ARTIFACT_SPELLBOOK,  13, 16);
		assignItemRect(ARTIFACT_BEACON,     16, 16);
		assignItemRect(ARTIFACT_CHAINS,     16, 16);
		assignItemRect(ARTIFACT_HORN1,      15, 15);
		assignItemRect(ARTIFACT_HORN2,      15, 15);
		assignItemRect(ARTIFACT_HORN3,      15, 15);
		assignItemRect(ARTIFACT_HORN4,      15, 15);
		assignItemRect(ARTIFACT_CHALICE1,   12, 15);
		assignItemRect(ARTIFACT_CHALICE2,   12, 15);
		assignItemRect(ARTIFACT_CHALICE3,   12, 15);
		assignItemRect(ARTIFACT_SANDALS,    16, 6 );
		assignItemRect(ARTIFACT_SHOES,      16, 6 );
		assignItemRect(ARTIFACT_BOOTS,      16, 9 );
		assignItemRect(ARTIFACT_GREAVES,    16, 14);
		assignItemRect(ARTIFACT_ROSE1,      14, 14);
		assignItemRect(ARTIFACT_ROSE2,      14, 14);
		assignItemRect(ARTIFACT_ROSE3,      14, 14);
		assignItemRect(ARTIFACT_TOME,       14, 16);
		assignItemRect(ARTIFACT_KEY,        8,  16);
		assignItemRect(ARTIFACT_CRYSTAL_BALL, 16, 16);
		assignItemRect(ARTIFACT_FENCERS_RELIC, 16, 16);
		assignItemRect(ARTIFACT_RECYCLE_FORGE, 16, 16);
		assignItemRect(ARTIFACT_CAPTIVE_HAND, 16, 16);
	}

	private static final int TRINKETS        =                               xy(1, 18);  //32 slots
	public static final int RAT_SKULL       = TRINKETS+0;
	public static final int PARCHMENT_SCRAP = TRINKETS+1;
	public static final int PETRIFIED_SEED  = TRINKETS+2;
	public static final int EXOTIC_CRYSTALS = TRINKETS+3;
	public static final int MOSSY_CLUMP     = TRINKETS+4;
	public static final int SUNDIAL         = TRINKETS+5;
	public static final int CLOVER          = TRINKETS+6;
	public static final int TRAP_MECHANISM  = TRINKETS+7;
	public static final int MIMIC_TOOTH     = TRINKETS+8;
	public static final int WONDROUS_RESIN  = TRINKETS+9;
	public static final int EYE_OF_NEWT     = TRINKETS+10;
	public static final int SALT_CUBE       = TRINKETS+11;
	public static final int BLOOD_VIAL      = TRINKETS+12;
	public static final int OBLIVION_SHARD  = TRINKETS+13;
	public static final int CHAOTIC_CENSER  = TRINKETS+14;
	public static final int FERRET_TUFT     = TRINKETS+15;
	public static final int SPYGLASS        = TRINKETS+16;
	public static final int TRAP_CONJURER   = TRINKETS+25;
	//天狗的发条靴：+26 被并行任务占用后改用 +27（xy(12,19) 像素 176,288，写入前已复核为空）
	public static final int CLOCKWORK_BOOTS = TRINKETS+27;
	static{
		assignItemRect(RAT_SKULL,       16, 11);
		assignItemRect(PARCHMENT_SCRAP, 10, 14);
		assignItemRect(PETRIFIED_SEED,   9,  9);
		assignItemRect(EXOTIC_CRYSTALS, 15, 13);
		assignItemRect(MOSSY_CLUMP,     12, 11);
		assignItemRect(SUNDIAL,         16, 12);
		assignItemRect(CLOVER,          11, 15);
		assignItemRect(TRAP_MECHANISM,  13, 15);
		assignItemRect(MIMIC_TOOTH,     8,  15);
		assignItemRect(WONDROUS_RESIN,  12, 11);
		assignItemRect(EYE_OF_NEWT,     12, 12);
		assignItemRect(SALT_CUBE,       12, 13);
		assignItemRect(BLOOD_VIAL,      6,  15);
		assignItemRect(OBLIVION_SHARD,  7,  14);
		assignItemRect(CHAOTIC_CENSER,  13, 15);
		assignItemRect(FERRET_TUFT,     16, 15);
		assignItemRect(SPYGLASS,        15, 15);
		assignItemRect(TRAP_CONJURER,   16, 16);
		assignItemRect(CLOCKWORK_BOOTS, 16, 16);
	}

	private static final int SCROLLS        =                               xy(1, 20);  //16 slots
	public static final int SCROLL_KAUNAN   = SCROLLS+0;
	public static final int SCROLL_SOWILO   = SCROLLS+1;
	public static final int SCROLL_LAGUZ    = SCROLLS+2;
	public static final int SCROLL_YNGVI    = SCROLLS+3;
	public static final int SCROLL_GYFU     = SCROLLS+4;
	public static final int SCROLL_RAIDO    = SCROLLS+5;
	public static final int SCROLL_ISAZ     = SCROLLS+6;
	public static final int SCROLL_MANNAZ   = SCROLLS+7;
	public static final int SCROLL_NAUDIZ   = SCROLLS+8;
	public static final int SCROLL_BERKANAN = SCROLLS+9;
	public static final int SCROLL_ODAL     = SCROLLS+10;
	public static final int SCROLL_TIWAZ    = SCROLLS+11;

	public static final int ARCANE_RESIN    = SCROLLS+13;
	static {
		for (int i = SCROLLS; i < SCROLLS+16; i++)
			assignItemRect(i, 15, 14);
		assignItemRect(ARCANE_RESIN   , 12, 11);
	}
	
	private static final int EXOTIC_SCROLLS =                               xy(1, 21);  //16 slots
	public static final int EXOTIC_KAUNAN   = EXOTIC_SCROLLS+0;
	public static final int EXOTIC_SOWILO   = EXOTIC_SCROLLS+1;
	public static final int EXOTIC_LAGUZ    = EXOTIC_SCROLLS+2;
	public static final int EXOTIC_YNGVI    = EXOTIC_SCROLLS+3;
	public static final int EXOTIC_GYFU     = EXOTIC_SCROLLS+4;
	public static final int EXOTIC_RAIDO    = EXOTIC_SCROLLS+5;
	public static final int EXOTIC_ISAZ     = EXOTIC_SCROLLS+6;
	public static final int EXOTIC_MANNAZ   = EXOTIC_SCROLLS+7;
	public static final int EXOTIC_NAUDIZ   = EXOTIC_SCROLLS+8;
	public static final int EXOTIC_BERKANAN = EXOTIC_SCROLLS+9;
	public static final int EXOTIC_ODAL     = EXOTIC_SCROLLS+10;
	public static final int EXOTIC_TIWAZ    = EXOTIC_SCROLLS+11;
	static {
		for (int i = EXOTIC_SCROLLS; i < EXOTIC_SCROLLS+16; i++)
			assignItemRect(i, 15, 14);
	}
	
	private static final int STONES             =                           xy(1, 22);  //16 slots
	public static final int STONE_AGGRESSION    = STONES+0;
	public static final int STONE_AUGMENTATION  = STONES+1;
	public static final int STONE_FEAR          = STONES+2;
	public static final int STONE_BLAST         = STONES+3;
	public static final int STONE_BLINK         = STONES+4;
	public static final int STONE_CLAIRVOYANCE  = STONES+5;
	public static final int STONE_SLEEP         = STONES+6;
	public static final int STONE_DETECT        = STONES+7;
	public static final int STONE_ENCHANT       = STONES+8;
	public static final int STONE_FLOCK         = STONES+9;
	public static final int STONE_INTUITION     = STONES+10;
	public static final int STONE_SHOCK         = STONES+11;
	static {
		for (int i = STONES; i < STONES+16; i++)
			assignItemRect(i, 14, 12);
	}

	//魔法板甲/魔法金板甲：第22行（石头行）尾部空槽 xy(13,22)/xy(14,22)（STONES+12/+13，实测空闲槽；
	//本块须位于 STONES 的 16 格 rect 循环之后，避免 16x16 尺寸被该循环的 14x12 覆盖）
	private static final int MAGIC_PLATE_SLOTS =                            xy(13, 22);  //2 slots
	public static final int MAGIC_PLATE      = MAGIC_PLATE_SLOTS+0;  //魔法板甲（3阶）
	public static final int GOLD_MAGIC_PLATE = MAGIC_PLATE_SLOTS+1;  //魔法金板甲（升级套件金化形态）
	static{
		assignItemRect(MAGIC_PLATE,      16, 16);
		assignItemRect(GOLD_MAGIC_PLATE, 16, 16);
	}

	//家园药水配置（2026-11-19）：第44行 9 个已审核图标；索引 688~696
	private static final int HOME_POTIONS_ROW =                            xy(1, 44);  //16 slots
	public static final int HOME_POTION_CORROSION   = HOME_POTIONS_ROW+0;  //腐蚀药水
	public static final int HOME_POTION_SWAMP       = HOME_POTIONS_ROW+1;  //沼泽药水
	public static final int HOME_POTION_ANESTHETIC  = HOME_POTIONS_ROW+2;  //麻醉药剂
	public static final int HOME_POTION_BARRIER     = HOME_POTIONS_ROW+3;  //屏障药水
	public static final int HOME_POTION_HELL        = HOME_POTIONS_ROW+4;  //地狱秘药
	public static final int HOME_POTION_TOXIC_RING  = HOME_POTIONS_ROW+5;  //毒圈秘药
	public static final int HOME_POTION_MIRE        = HOME_POTIONS_ROW+6;  //瓮泥深谭
	public static final int HOME_POTION_ADAPTIVE    = HOME_POTIONS_ROW+7;  //适应性魔药
	public static final int HOME_POTION_BERSERK_FIX = HOME_POTIONS_ROW+8;  //狂暴药剂修复图标
	public static final int HOME_POTION_DEW         = HOME_POTIONS_ROW+9;  //露水魔药（2026-11-23）
	public static final int HOME_POTION_ICE_BLAST   = HOME_POTIONS_ROW+10; //冰爆药水（2026-11-23）
	public static final int HOME_POTION_FLAME_SHIELD= HOME_POTIONS_ROW+11; //火焰护盾合剂（2026-11-23）
	public static final int HOME_POTION_SWAMP_BREW  = HOME_POTIONS_ROW+12; //沼泽合剂（2026-11-23）
	static {
		for (int i = HOME_POTIONS_ROW; i < HOME_POTIONS_ROW+13; i++)
			assignItemRect(i, 12, 14);
		assignItemRect(HOME_POTION_BARRIER, 12, 13);
	}

	//家园卷轴配置（2026-11-23）：第45行第1槽，钻地卷轴主图标
	private static final int HOME_SCROLLS_ROW =                             xy(1, 45);  //16 slots
	public static final int SCROLL_DIGGING  = HOME_SCROLLS_ROW+0;
	static {
		assignItemRect(SCROLL_DIGGING, 15, 14);
	}

	//机关师材料（2026-11-23）：第46行 xy(1,46)~(3,46) = 像素 (0/16/32,720)
	//木材/石头复用家园图标 32→16；铁锭复用 Minecraft 铁锭 16x16
	public static final int WOOD_MATERIAL_ICON  = xy(1, 46);
	public static final int STONE_MATERIAL_ICON = xy(2, 46);
	public static final int IRON_MATERIAL_ICON  = xy(3, 46);
	public static final int RECYCLING_LOW_MATERIAL  = xy(4, 46);
	public static final int RECYCLING_MID_MATERIAL  = xy(5, 46);
	public static final int RECYCLING_HIGH_MATERIAL = xy(6, 46);
	public static final int RECYCLING_ENCHANT_ESSENCE = xy(7, 46);
	public static final int RECYCLING_LOW_ESSENCE  = xy(8, 46);
	public static final int RECYCLING_MID_ESSENCE  = xy(9, 46);
	public static final int RECYCLING_HIGH_ESSENCE = xy(10, 46);
	static {
		assignItemRect(WOOD_MATERIAL_ICON, 16, 16);
		assignItemRect(STONE_MATERIAL_ICON, 16, 16);
		assignItemRect(IRON_MATERIAL_ICON, 16, 16);
		for (int i = RECYCLING_LOW_MATERIAL; i <= RECYCLING_HIGH_ESSENCE; i++) {
			assignItemRect(i, 16, 16);
		}
	}

	private static final int POTIONS        =                               xy(1, 23);  //16 slots
	public static final int POTION_CRIMSON  = POTIONS+0;
	public static final int POTION_AMBER    = POTIONS+1;
	public static final int POTION_GOLDEN   = POTIONS+2;
	public static final int POTION_JADE     = POTIONS+3;
	public static final int POTION_TURQUOISE= POTIONS+4;
	public static final int POTION_AZURE    = POTIONS+5;
	public static final int POTION_INDIGO   = POTIONS+6;
	public static final int POTION_MAGENTA  = POTIONS+7;
	public static final int POTION_BISTRE   = POTIONS+8;
	public static final int POTION_CHARCOAL = POTIONS+9;
	public static final int POTION_SILVER   = POTIONS+10;
	public static final int POTION_IVORY    = POTIONS+11;

	public static final int POTION_BERSERK  = HOME_POTION_BERSERK_FIX;   //狂暴药剂（2026-11-19 迁出与忍者飞刀共用的 364 槽）
	public static final int LIQUID_METAL    = POTIONS+13;
	public static final int POTION_SMALL_HEAL = POTIONS+14;  //小型治疗药水（治疗药水瓶同款造型缩小版）
	static {
		for (int i = POTIONS; i < POTIONS+16; i++){
			//第13格（364）是忍者飞刀；旧循环会把它的 16x16 裁剪框覆盖成 12x14
			if (i == NINJA_THROWING_KNIFE) continue;
			assignItemRect(i, 12, 14);
		}
		assignItemRect(LIQUID_METAL,    8, 15);
	}
	
	private static final int EXOTIC_POTIONS =                               xy(1, 24);  //16 slots
	public static final int EXOTIC_CRIMSON  = EXOTIC_POTIONS+0;
	public static final int EXOTIC_AMBER    = EXOTIC_POTIONS+1;
	public static final int EXOTIC_GOLDEN   = EXOTIC_POTIONS+2;
	public static final int EXOTIC_JADE     = EXOTIC_POTIONS+3;
	public static final int EXOTIC_TURQUOISE= EXOTIC_POTIONS+4;
	public static final int EXOTIC_AZURE    = EXOTIC_POTIONS+5;
	public static final int EXOTIC_INDIGO   = EXOTIC_POTIONS+6;
	public static final int EXOTIC_MAGENTA  = EXOTIC_POTIONS+7;
	public static final int EXOTIC_BISTRE   = EXOTIC_POTIONS+8;
	public static final int EXOTIC_CHARCOAL = EXOTIC_POTIONS+9;
	public static final int EXOTIC_SILVER   = EXOTIC_POTIONS+10;
	public static final int EXOTIC_IVORY    = EXOTIC_POTIONS+11;
	static {
		for (int i = EXOTIC_POTIONS; i < EXOTIC_POTIONS+16; i++)
			assignItemRect(i, 12, 13);
	}

	private static final int SEEDS              =                           xy(1, 25);  //16 slots
	public static final int SEED_ROTBERRY       = SEEDS+0;
	public static final int SEED_FIREBLOOM      = SEEDS+1;
	public static final int SEED_SWIFTTHISTLE   = SEEDS+2;
	public static final int SEED_SUNGRASS       = SEEDS+3;
	public static final int SEED_ICECAP         = SEEDS+4;
	public static final int SEED_STORMVINE      = SEEDS+5;
	public static final int SEED_SORROWMOSS     = SEEDS+6;
	public static final int SEED_MAGEROYAL = SEEDS+7;
	public static final int SEED_EARTHROOT      = SEEDS+8;
	public static final int SEED_STARFLOWER     = SEEDS+9;
	public static final int SEED_FADELEAF       = SEEDS+10;
	public static final int SEED_BLINDWEED      = SEEDS+11;
	static{
		for (int i = SEEDS; i < SEEDS+16; i++)
			assignItemRect(i, 10, 10);
	}
	
	private static final int BREWS          =                               xy(1, 26);  //8 slots
	public static final int BREW_INFERNAL   = BREWS+0;
	public static final int BREW_BLIZZARD   = BREWS+1;
	public static final int BREW_SHOCKING   = BREWS+2;
	public static final int BREW_CAUSTIC    = BREWS+3;
	public static final int BREW_AQUA       = BREWS+4;
	public static final int BREW_UNSTABLE   = BREWS+5;
	
	private static final int ELIXIRS        =                               xy(9, 26);  //8 slots
	public static final int ELIXIR_HONEY    = ELIXIRS+0;
	public static final int ELIXIR_AQUA     = ELIXIRS+1;
	public static final int ELIXIR_MIGHT    = ELIXIRS+2;
	public static final int ELIXIR_DRAGON   = ELIXIRS+3;
	public static final int ELIXIR_TOXIC    = ELIXIRS+4;
	public static final int ELIXIR_ICY      = ELIXIRS+5;
	public static final int ELIXIR_ARCANE   = ELIXIRS+6;
	public static final int ELIXIR_FEATHER  = ELIXIRS+7;
	static{
		for (int i = BREWS; i < BREWS+16; i++)
			assignItemRect(i, 12, 14);

		assignItemRect(BREW_INFERNAL,   11, 13);
		assignItemRect(BREW_BLIZZARD,   11, 13);
		assignItemRect(BREW_UNSTABLE,   11, 13);
		assignItemRect(BREW_AQUA,        9, 11);
	}
	
	private static final int SPELLS         =                               xy(1, 27);  //16 slots
	public static final int WILD_ENERGY     = SPELLS+0;
	public static final int PHASE_SHIFT     = SPELLS+1;
	public static final int TELE_GRAB       = SPELLS+2;
	public static final int UNSTABLE_SPELL  = SPELLS+3;
	public static final int CURSE_INFUSE    = SPELLS+4;
	public static final int MAGIC_INFUSE    = SPELLS+5;
	public static final int ALCHEMIZE       = SPELLS+6;
	public static final int RECYCLE         = SPELLS+7;
	public static final int RECLAIM_TRAP    = SPELLS+8;
	public static final int RETURN_BEACON   = SPELLS+9;
	public static final int SUMMON_ELE      = SPELLS+10;
	public static final int SUMMON_ELE_FIRE = SPELLS+11;
	public static final int SUMMON_ELE_FROST= SPELLS+12;
	public static final int SUMMON_ELE_SHOCK= SPELLS+13;
	public static final int SUMMON_ELE_CHAOS= SPELLS+14;

	static{
		assignItemRect(WILD_ENERGY,     6, 15);
		assignItemRect(PHASE_SHIFT,     12, 10);
		assignItemRect(TELE_GRAB,       10, 10);
		assignItemRect(UNSTABLE_SPELL,  12, 13);

		assignItemRect(CURSE_INFUSE,    10, 16);
		assignItemRect(MAGIC_INFUSE,    10, 14);
		assignItemRect(ALCHEMIZE,       12, 12);
		assignItemRect(RECYCLE,         12, 13);

		assignItemRect(RECLAIM_TRAP,    14, 11);
		assignItemRect(RETURN_BEACON,    8, 16);
		assignItemRect(SUMMON_ELE,       8, 16);
		assignItemRect(SUMMON_ELE_FIRE,  8, 16);
		assignItemRect(SUMMON_ELE_FROST, 8, 16);
		assignItemRect(SUMMON_ELE_SHOCK, 8, 16);
		assignItemRect(SUMMON_ELE_CHAOS, 8, 16);
	}
	
	//火鸡派对：生火鸡肉/熟火鸡肉/火鸡大餐（图标裁自素材图集，作者 VIERGACHT；slot 93/94/95 实测空槽）
	private static final int TURKEY_FOOD_SLOTS =                            xy(14, 6);  //3 slots
	public static final int RAW_TURKEY_MEAT    = TURKEY_FOOD_SLOTS+0;
	public static final int COOKED_TURKEY_MEAT = TURKEY_FOOD_SLOTS+1;
	public static final int TURKEY_FEAST       = TURKEY_FOOD_SLOTS+2;
	static{
		assignItemRect(RAW_TURKEY_MEAT,    16, 12);
		assignItemRect(COOKED_TURKEY_MEAT, 16, 12);
		assignItemRect(TURKEY_FEAST,       16, 12);
	}

	private static final int FOOD       =                                   xy(1, 28);  //16 slots
	public static final int MEAT            = FOOD+0;
	public static final int STEAK           = FOOD+1;
	public static final int STEWED          = FOOD+2;
	public static final int OVERPRICED      = FOOD+3;
	public static final int CARPACCIO       = FOOD+4;
	public static final int RATION          = FOOD+5;
	public static final int PASTY           = FOOD+6;
	public static final int MEAT_PIE        = FOOD+7;
	public static final int BLANDFRUIT      = FOOD+8;
	public static final int BLAND_CHUNKS    = FOOD+9;
	public static final int BERRY           = FOOD+10;
	public static final int PHANTOM_MEAT    = FOOD+11;
	public static final int SUPPLY_RATION   = FOOD+12;
	public static final int POTATO          = FOOD+13;
	public static final int HONEY_PIE      = FOOD+14;   //蜂蜜馅饼
	public static final int HONEY_BEEF     = FOOD+15;   //蜜汁牛肉
	/** 当心蛋糕（2026-11-10）：传说天赋专属地面道具，使用第 40 行尾部空槽 xy(14,40)=像素(208,624)。 */
	public static final int CAKE           = xy(14, 40);   //14x13
	static{
		assignItemRect(MEAT,            15, 11);
		assignItemRect(STEAK,           15, 11);
		assignItemRect(STEWED,          15, 11);
		assignItemRect(OVERPRICED,      14, 11);
		assignItemRect(CARPACCIO,       15, 11);
		assignItemRect(RATION,          16, 12);
		assignItemRect(PASTY,           16, 11);
		assignItemRect(MEAT_PIE,        16, 12);
		assignItemRect(BLANDFRUIT,      9,  12);
		assignItemRect(BLAND_CHUNKS,    14, 6);
		assignItemRect(BERRY,           9,  11);
		assignItemRect(PHANTOM_MEAT,    15, 11);
		assignItemRect(SUPPLY_RATION,   16, 12);
		assignItemRect(POTATO,          10, 8);
		assignItemRect(HONEY_PIE,      16, 11);
		assignItemRect(HONEY_BEEF,     16, 10);
		assignItemRect(CAKE,           14, 13);
	}

	private static final int HOLIDAY_FOOD   =                               xy(1, 29);  //16 slots
	public static final int STEAMED_FISH    = HOLIDAY_FOOD+0;
	public static final int FISH_LEFTOVER   = HOLIDAY_FOOD+1;
	public static final int CHOC_AMULET     = HOLIDAY_FOOD+2;
	public static final int EASTER_EGG      = HOLIDAY_FOOD+3;
	public static final int RAINBOW_POTION  = HOLIDAY_FOOD+4;
	public static final int SHATTERED_CAKE  = HOLIDAY_FOOD+5;
	public static final int PUMPKIN_PIE     = HOLIDAY_FOOD+6;
	public static final int VANILLA_CAKE    = HOLIDAY_FOOD+7;
	public static final int CANDY_CANE      = HOLIDAY_FOOD+8;
	public static final int SPARKLING_POTION= HOLIDAY_FOOD+9;
	public static final int FEAST          = HOLIDAY_FOOD+10;  //盛宴套餐
	static{
		assignItemRect(STEAMED_FISH,    16, 12);
		assignItemRect(FISH_LEFTOVER,   16, 12);
		assignItemRect(CHOC_AMULET,     16, 16);
		assignItemRect(EASTER_EGG,      12, 14);
		assignItemRect(RAINBOW_POTION,  12, 14);
		assignItemRect(SHATTERED_CAKE,  14, 13);
		assignItemRect(PUMPKIN_PIE,     16, 12);
		assignItemRect(VANILLA_CAKE,    14, 13);
		assignItemRect(FEAST,           16, 12);
		assignItemRect(CANDY_CANE,      13, 16);
		assignItemRect(SPARKLING_POTION, 7, 16);
	}

	private static final int QUEST  =                                       xy(1, 30);  //16 slots
	public static final int DUST    = QUEST+1;
	public static final int CANDLE  = QUEST+2;
	public static final int EMBER   = QUEST+3;
	public static final int PICKAXE = QUEST+4;
	public static final int ORE     = QUEST+5;
	public static final int TOKEN   = QUEST+6;
	public static final int BLOB    = QUEST+7;
	public static final int SHARD   = QUEST+8;
	public static final int ESCAPE  = QUEST+9;
	public static final int STATUE  = QUEST+10;
	static{
		assignItemRect(DUST,    12, 11);
		assignItemRect(CANDLE,  12, 12);
		assignItemRect(EMBER,   12, 11);
		assignItemRect(PICKAXE, 14, 14);
		assignItemRect(ORE,     15, 15);
		assignItemRect(TOKEN,   12, 12);
		assignItemRect(BLOB,    10,  9);
		assignItemRect(SHARD,    8, 10);
		assignItemRect(ESCAPE,   8, 16);
		assignItemRect(STATUE,  10, 16);
	}

	private static final int BAGS       =                                   xy(1, 31);  //16 slots
	public static final int WATERSKIN   = BAGS+0;
	public static final int BACKPACK    = BAGS+1;
	public static final int POUCH       = BAGS+2;
	public static final int HOLDER      = BAGS+3;
	public static final int BANDOLIER   = BAGS+4;
	public static final int HOLSTER     = BAGS+5;
	public static final int VIAL        = BAGS+6;
	static{
		assignItemRect(WATERSKIN,   16, 14);
		assignItemRect(BACKPACK,    16, 16);
		assignItemRect(POUCH,       14, 15);
		assignItemRect(HOLDER,      16, 16);
		assignItemRect(BANDOLIER,   15, 16);
		assignItemRect(HOLSTER,     15, 16);
		assignItemRect(VIAL,        12, 12);
	}

	private static final int DOCUMENTS  =                                   xy(1, 32);  //16 slots
	public static final int GUIDE_PAGE  = DOCUMENTS+0;
	public static final int ALCH_PAGE   = DOCUMENTS+1;
	public static final int SEWER_PAGE  = DOCUMENTS+2;
	public static final int PRISON_PAGE = DOCUMENTS+3;
	public static final int CAVES_PAGE  = DOCUMENTS+4;
	public static final int CITY_PAGE   = DOCUMENTS+5;
	public static final int HALLS_PAGE  = DOCUMENTS+6;
	static{
		assignItemRect(GUIDE_PAGE,  10, 11);
		assignItemRect(ALCH_PAGE,   10, 11);
		assignItemRect(SEWER_PAGE,  10, 11);
		assignItemRect(PRISON_PAGE, 10, 11);
		assignItemRect(CAVES_PAGE,  10, 11);
		assignItemRect(CITY_PAGE,   10, 11);
		assignItemRect(HALLS_PAGE,  10, 11);
	}

	//元素精灵专属物品（items.png 第31行第8~9格，原为空闲槽）
	private static final int ELEMENTAL_ITEMS =                              xy(8, 31);  //2 slots
	public static final int ELEMENTAL_STONE  = ELEMENTAL_ITEMS+0;   //元素之石
	public static final int ELEMENTAL_WAND   = ELEMENTAL_ITEMS+1;   //元素法杖
	static{
		assignItemRect(ELEMENTAL_STONE, 16, 16);
		assignItemRect(ELEMENTAL_WAND,  16, 16);
	}

	//精灵长矛系列（items.png 第31行第10~11格，紧邻元素精灵专属物品，实测为空闲槽）
	private static final int SPIRIT_SPEAR_SLOTS =                           xy(10, 31);  //2 slots
	public static final int SPIRIT_SPEAR    = SPIRIT_SPEAR_SLOTS+0;  //精灵长矛（3阶近战·可投掷）
	public static final int TREE_SPEAR      = SPIRIT_SPEAR_SLOTS+1;  //神树长矛（升级套件升级形态）
	static{
		assignItemRect(SPIRIT_SPEAR, 16, 16);
		assignItemRect(TREE_SPEAR,   16, 16);
	}

	//元素精灵遗骸物品（items.png 第31行第12格，紧邻精灵长矛系列，实测为空闲槽）
	public static final int BROKEN_ELEMENTAL_STONE = xy(12, 31);  //破损的元素之石（精灵专属遗骸）
	static{
		assignItemRect(BROKEN_ELEMENTAL_STONE, 16, 16);
	}

	//超能传送石（items.png 第31行第13~14格 xy(13,31)/xy(14,31) 像素(192,480)/(208,480)）
	//（紧邻破损的元素之石之后，扫描实测 PNG 全空且未声明，见 tools/write_super_teleport_stone_icons.py）
	public static final int SUPER_TELEPORT_STONE        = xy(13, 31);  //超能传送石（充能型神器）
	public static final int BROKEN_SUPER_TELEPORT_STONE = xy(14, 31);  //破损的超能传送石（消耗品）
	static{
		assignItemRect(SUPER_TELEPORT_STONE,        16, 16);
		assignItemRect(BROKEN_SUPER_TELEPORT_STONE, 16, 16);
	}

	//传送锁链法杖（仅炼金合成）：items.png 底部空槽 xy(8,32) 像素(112,496)（扫描实测空闲槽）
	public static final int WAND_TELEPORT_CHAIN = xy(8, 32);
	//全知之眼（异蛇之眼投入觉察之泉进化）：items.png 底部空槽 xy(9,32) 像素(128,496)（扫描实测空闲槽）
	public static final int ARTIFACT_OMNISCIENT_EYE = xy(9, 32);
	//传奇剑袋（成就「鉴查百剑」解锁奖励的神器）：items.png 第33行第4格 xy(4,33) 像素(48,512)（扫描实测空闲槽）
	public static final int ARTIFACT_SWORD_BAG = xy(4, 33);
	static{
		assignItemRect(WAND_TELEPORT_CHAIN,       16, 16);
		assignItemRect(ARTIFACT_OMNISCIENT_EYE,   16, 16);
		assignItemRect(ARTIFACT_SWORD_BAG,        16, 16);
	}

	//成就解锁物品：items.png 第32行尾部空槽 xy(10~13,32) 像素(144~208,496)（扫描实测 4 格全空且未声明）
	private static final int ACHIEVE_ITEMS = xy(10, 32);  //4 slots
	public static final int WORD_SWORD     = ACHIEVE_ITEMS+0;  //词缀之剑（6阶近战）
	public static final int XINHUA_DICT    = ACHIEVE_ITEMS+1;  //新华字典（消耗品）
	public static final int KARATE_ROBE    = ACHIEVE_ITEMS+2;  //空手道布衣（1阶护甲）
	public static final int TAEKWONDO_ROBE = ACHIEVE_ITEMS+3;  //跆拳道黑袍（5阶护甲）
	static{
		assignItemRect(WORD_SWORD,     16, 16);
		assignItemRect(XINHUA_DICT,    16, 16);
		assignItemRect(KARATE_ROBE,    16, 16);
		assignItemRect(TAEKWONDO_ROBE, 16, 16);
	}

	//超级卷轴（成就「我爱读书」解锁·天狗掉落）：items.png 第32行尾部空槽 xy(14,32) 像素(208,496)
	//（写入前经 tools/write_super_scroll_art.py 实测 0 像素，见 _图标审核/超级卷轴与我爱读书图标预览.png）
	public static final int SUPER_SCROLL = xy(14, 32);
	static{
		assignItemRect(SUPER_SCROLL, 16, 16);
	}

	//罡气护符（成就「大道至简」解锁的饰品）：items.png 第33行(0基行32)尾部空槽 xy(9,33) 像素(128,512)
	//（扫描实测 PNG 全空且未被任何常量声明；由 docs/大道至简大富翁与罡气护符/gen_art.py 写入，槽外零改动校验通过）
	public static final int GANGQI_TALISMAN = xy(9, 33);
	static{
		assignItemRect(GANGQI_TALISMAN, 16, 16);
	}

	//鼠符咒（传说天赋「鼠符咒」发放的道具）：items.png 第33行尾部空槽 xy(10,33) 像素(144,512)
	//（扫描实测 PNG 全空且未被任何常量声明；由 docs/鼠符咒显示修复/gen_rat_talisman_icon.py --install A 写入，
	//  黑八角符牌+银鼠，槽外零改动校验通过）
	public static final int RAT_TALISMAN = xy(10, 33);
	static{
		assignItemRect(RAT_TALISMAN, 16, 16);
	}

	//冰雪结晶（雪原BOSS「雪山大脚怪」必掉；贴敷武器获得「寒霜附魔」，可拆下）：
	//items.png 第34行(0基行33)空槽 xy(9,34) 像素(128,528)
	//（脚本扫描实测：本行 0 基列 8~15 全空且未被任何常量声明）
	public static final int SNOW_CRYSTAL = xy(9, 34);
	static{
		assignItemRect(SNOW_CRYSTAL, 16, 16);
	}

	//新增饰品三件（虾哥面罩 / 振奋草 / 奇妙的魔弹）：items.png 尾部实测空槽
	//xy(16,34)=像素(240,528)、xy(15,35)=像素(224,544)、xy(16,35)=像素(240,544)
	//（写入前用 PIL 逐格统计非透明像素数，三格均为 0，且未被任何常量声明）
	public static final int SHRIMP_MASK      = xy(16, 34);
	public static final int VIGOR_GRASS      = xy(15, 35);
	public static final int ODD_MAGIC_BULLET = xy(16, 35);
	//2026-10-26 应急药瓶饰品：图集扩至 576 后第 36 行首槽 xy(1,36) = 像素 (0,560)
	public static final int EMERGENCY_BOTTLE = xy(1, 36);
	//电磁枪 / 粉色电磁枪：第36行空槽 xy(2,36)=像素(16,560)、xy(3,36)=像素(32,560)
	//（2026-10-27 PIL 实测：该行 cols 2~16 全透明，且未被任何常量声明）
	public static final int ELECTROMAGNETIC_GUN      = xy(2, 36);
	public static final int PINK_ELECTROMAGNETIC_GUN = xy(3, 36);
	public static final int AGGREGATE_RAILGUN       = xy(4, 36);
	//2026-10-29 虚弱/易伤药水：第36行空槽 xy(5,36)=像素(64,560)、xy(6,36)=像素(80,560)
	public static final int POTION_WEAKNESS_SPRITE      = xy(5, 36);
	public static final int POTION_VULNERABILITY_SPRITE = xy(6, 36);
	static{
		assignItemRect(SHRIMP_MASK,      16, 16);
		assignItemRect(VIGOR_GRASS,      16, 16);
		assignItemRect(ODD_MAGIC_BULLET, 16, 16);
		assignItemRect(EMERGENCY_BOTTLE, 16, 16);
		assignItemRect(ELECTROMAGNETIC_GUN,      16, 16);
		assignItemRect(PINK_ELECTROMAGNETIC_GUN, 16, 16);
		assignItemRect(AGGREGATE_RAILGUN,        16, 16);
		assignItemRect(POTION_WEAKNESS_SPRITE,      12, 14);
		assignItemRect(POTION_VULNERABILITY_SPRITE, 12, 14);
	}

	//粘液球/宠物饲料：节日食物行尾部空槽 xy(15,29)/xy(16,29) 像素(224,448)/(240,448)
	//（原定 BROKEN_SWORDS+11/+12 被金化装备占用、+14/+15 被神王之剑占用；
	//  本处经 tools/_find_free_item_slots.py 复核：既未被任何常量声明、PNG 也全空）
	private static final int SLIME_PETFOOD_SLOTS =                         xy(15, 29);  //2 slots
	public static final int SLIME_BALL       = SLIME_PETFOOD_SLOTS+0;  //粘液球（材料）
	public static final int PET_FOOD         = SLIME_PETFOOD_SLOTS+1;  //宠物饲料（消耗品）
	static{
		assignItemRect(SLIME_BALL, 16, 16);
		assignItemRect(PET_FOOD,   16, 16);
	}

	//宝可梦模式·驯兽球（2026-11-10）：图集第41行尾部空槽 xy(12,41) = 像素(176,640)
	//写图前已断言该 16×16 区域 0 非透明像素；红白球体/黑色中带/中心按钮。
	//预览：docs/宝可梦模式/pokeball_preview.png
	private static final int POKEBALL_SLOT = xy(12, 41);
	public static final int POKEBALL = POKEBALL_SLOT;
	static{
		assignItemRect(POKEBALL, 16, 16);
	}

	//土堆装饰（Heap.Type.DIRT_MOUND，墓碑式互动装饰）：quest行首空槽 xy(1,30) 像素(0,464)
	//（QUEST+0 未被任何常量声明、PNG 实测 0 像素；复用已审核的 dirt_mound.png 贴图）
	public static final int DIRT_MOUND = xy(1, 30);
	static{
		assignItemRect(DIRT_MOUND, 16, 16);
	}

	//瞬移宝箱（Heap.Type.PURPLE_CHEST）：与土堆同行的尾部空闲槽 xy(15,30)/xy(16,30) 像素(224,464)/(240,464)
	//（由 tools/free_slots_diff_cannon.py 复核：PNG 全空且无任何常量引用）
	private static final int PURPLE_CHEST_SLOTS =                          xy(15, 30);  //2 slots
	public static final int PURPLE_CHEST        = PURPLE_CHEST_SLOTS+0;  //淡紫色宝箱
	public static final int PURPLE_CHEST_FROZEN = PURPLE_CHEST_SLOTS+1;  //冰冻淡紫色宝箱
	static{
		assignItemRect(PURPLE_CHEST,        16, 14);
		assignItemRect(PURPLE_CHEST_FROZEN, 16, 14);
	}

	//神圣之剑（传说武器，3形态：一阶/二阶/三阶；三阶「裁决」「圣光」共用三阶图标）
	//items.png 第33行尾部空槽 xy(11,33)=像素(160,512) / xy(12,33)=(176,512) / xy(13,33)=(192,512)
	//（由 tools/_find_free_item_slots.py 复核：既未被任何常量声明、PNG 也全空；来源 剑类素材 Sword-Pack-1 第二排1/2/3列）
	private static final int HOLY_SWORD_SLOTS =                            xy(11, 33);  //3 slots
	public static final int HOLY_SWORD_1 = HOLY_SWORD_SLOTS+0;  //神圣之剑一阶（tier2）
	public static final int HOLY_SWORD_2 = HOLY_SWORD_SLOTS+1;  //神圣之剑二阶（tier4）
	public static final int HOLY_SWORD_3 = HOLY_SWORD_SLOTS+2;  //神圣之剑三阶·裁决/圣光（tier5）
	static{
		assignItemRect(HOLY_SWORD_1, 16, 16);
		assignItemRect(HOLY_SWORD_2, 16, 16);
		assignItemRect(HOLY_SWORD_3, 16, 16);
	}

	//花园剑系武器（塞尔达之剑/一把普通的剑/精钢剑/精钢砍刀/锯刃血剑）+ 绿色光刃弹道
	//槽位取自 tools/_find_free_item_slots.py 复核结果：PNG 全空且未被任何常量声明的孤立槽
	//（异卷轴/种子行尾部；本静态块在文件末尾，晚于行内批量 assignItemRect 执行，故尺寸以此为准）
	//剑系 5 格贴图已由 tools/rotate_garden_swords.py 从源素材重新导入并逆时针旋转 90°（仅旋转、不改贴图），
	//剑尖朝上、剑柄朝下，居中于 16x16 格；故 rect 统一取 16x16，与其余剑系（MALAY_SWORD/IRON_TRIDENT/SPIRIT_SPEAR 等）同一口径。
	public static final int ZELDA_SWORD          = xy(13, 24);
	public static final int PLAIN_SWORD          = xy(15, 24);
	public static final int FINE_STEEL_SWORD     = xy(16, 24);
	public static final int FINE_STEEL_MACHETE   = xy(14, 25);
	public static final int SAWTOOTH_BLOOD_SWORD = xy(15, 25);
	public static final int GREEN_LIGHT_BLADE    = xy(16, 25);
	static{
		assignItemRect(ZELDA_SWORD,          16, 16);
		assignItemRect(PLAIN_SWORD,          16, 16);
		assignItemRect(FINE_STEEL_SWORD,     16, 16);
		assignItemRect(FINE_STEEL_MACHETE,   16, 16);
		assignItemRect(SAWTOOTH_BLOOD_SWORD, 16, 16);
		assignItemRect(GREEN_LIGHT_BLADE,    16, 12);
	}

	//花园新内容（2026-10-08）：花园道具与专属种子图标
	//槽位取自 tools/_scan_garden_art_slots.py 实测空槽；由 tools/install_garden_icons.py 写入（槽外零改动校验通过）
	//注意：install_garden_icons.py 里的 (col,row) 是 0 基的格子坐标，而 xy(x,y) 是 1 基（内部 x-1,y-1），
	//所以这里必须比脚本里的数字各 +1。原来照着脚本原样抄，全部落回上一格 —— 画出来的是
	//隔壁那件老东西的贴图（还被这里的 assignItemRect 改了裁剪框），而 SCROLL/STONE/ELIXIR/
	//MISSILE/FOOD_HOLDER、MASK、FLASHBANG、生火鸡肉、发条靴 的图标框也被顺带改小了
	public static final int GARDEN_FERTILIZER       = xy(14, 2);   //肥料（麻袋）
	public static final int GARDEN_SUPER_FERTILIZER = xy(16, 2);   //虾哥自制肥料（绿袋）
	public static final int GARDEN_CAN              = xy(15, 2);   //浇水壶
	public static final int GARDEN_GOLD_CAN         = xy(5, 2);    //金浇水壶
	public static final int GARDEN_THUNDER_SCROLL   = xy(10, 2);   //雷雨符咒
	public static final int GARDEN_REFRESH_SCROLL   = xy(13, 5);   //刷新卷轴
	public static final int SEED_GOLDGRASS          = xy(8, 7);    //黄金草种子
	public static final int SEED_DEWGRASS           = xy(15, 7);   //露水草种子
	public static final int SEED_SEEDGRASS          = xy(13, 20);  //种子草种子
	static{
		assignItemRect(GARDEN_FERTILIZER,       12, 14);
		assignItemRect(GARDEN_SUPER_FERTILIZER, 12, 15);
		assignItemRect(GARDEN_CAN,              13, 12);
		assignItemRect(GARDEN_GOLD_CAN,         13, 12);
		assignItemRect(GARDEN_THUNDER_SCROLL,   15, 14);
		assignItemRect(GARDEN_REFRESH_SCROLL,   15, 14);
		assignItemRect(SEED_GOLDGRASS,          10, 10);
		assignItemRect(SEED_DEWGRASS,           10, 10);
		assignItemRect(SEED_SEEDGRASS,          10, 10);
	}

	//全能词典（新华字典 + 超级卷轴 炼金合成的消耗品）：items.png 第23行尾部空槽 xy(16,23) 像素(240,352)
	//（由 tools/_find_free_item_slots.py 复核：既未被任何常量声明、PNG 也全空；
	//  图标由 tools/_draw_omnipotent_icon.py 写入，风格与新华字典同族、封面深蓝 + 金色四芒星徽记）
	public static final int OMNIPOTENT_DICT = xy(16, 23);
	static{
		assignItemRect(OMNIPOTENT_DICT, 16, 16);
	}

	//雪人事件房三件套（2026-10-20）：第34行(0基行33)末尾空槽 xy(11,34)/xy(12,34)/xy(13,34)
	//  = items.png 像素 (160,528)/(176,528)/(192,528)
	//（写入前断言该区域全透明：xy(1~10,34) 已被福星剑/不朽斗篷/始祖不朽斗篷/忍者刮刀/黑暗之剑×3/木棒/冰雪结晶/臻冰之棒占用）
	//图标由 tools/snowman_event_art.py 生成并写入（16×16，RGBA 直存）
	private static final int SNOWMAN_EVENT_SLOTS =                        xy(11, 34);  //3 slots
	public static final int SNOWBALL_SLOT    = SNOWMAN_EVENT_SLOTS+0;  //雪球（投掷物）
	public static final int FROST_CODEX_SLOT = SNOWMAN_EVENT_SLOTS+1;  //冰霜法典（消耗品）
	public static final int SNOW_CHEST       = SNOWMAN_EVENT_SLOTS+2;  //雪宝箱（雪色宝箱堆）
	static{
		assignItemRect(SNOWBALL_SLOT,    16, 16);
		assignItemRect(FROST_CODEX_SLOT, 16, 16);
		assignItemRect(SNOW_CHEST,       16, 14);
	}

	//黑暗骑士之甲（2026-10-20）：第34行末尾空槽 xy(14,34) = 像素(208,528)
	//（写入前已断言该格全透明且源码无常量指向）
	public static final int DARK_KNIGHT_ARMOR = xy(14, 34);
	static{
		assignItemRect(DARK_KNIGHT_ARMOR, 16, 16);
	}

	//神秘胶囊（2026-10-29）：第36行 x7~x12（槽 566~571）；图标紧裁 9×13
	private static final int CAPSULES = xy(7, 36); //6 slots
	public static final int CAPSULE_GREEN = CAPSULES+0;
	public static final int CAPSULE_BLUE  = CAPSULES+1;
	public static final int CAPSULE_GRAY  = CAPSULES+2;
	public static final int CAPSULE_RED   = CAPSULES+3;
	public static final int CAPSULE_LIME  = CAPSULES+4;
	public static final int CAPSULE_BLACK = CAPSULES+5;
	static {
		assignItemRect(CAPSULE_GREEN, 9, 13);
		assignItemRect(CAPSULE_BLUE,  9, 13);
		assignItemRect(CAPSULE_GRAY,  9, 13);
		assignItemRect(CAPSULE_RED,   9, 13);
		assignItemRect(CAPSULE_LIME,  9, 13);
		assignItemRect(CAPSULE_BLACK, 9, 13);
	}

	//超级饰品 22 件（2026-10-29）：items.png 扩至 608 后第 37~38 行
	//第 37 行 16 格 + 第 38 行 6 格，按 22 件顺序连续放置；写入脚本见 _图标审核\超级饰品\write_icons.py
	private static final int SUPER_TRINKETS =                              xy(1, 37);  //22 slots
	public static final int SUPER_BLOOD_BUN       = SUPER_TRINKETS+0;   //人血馒头
	public static final int SUPER_DARK_CURSE      = SUPER_TRINKETS+1;   //黑暗诅咒
	public static final int SUPER_BOOMBOX         = SUPER_TRINKETS+2;   //音响
	public static final int SUPER_LUDEN_ECHO      = SUPER_TRINKETS+3;   //卢登的回响
	public static final int SUPER_BLOOD_BAG       = SUPER_TRINKETS+4;   //蓄血袋
	public static final int SUPER_GREEDY_FORK     = SUPER_TRINKETS+5;   //贪婪刀叉
	public static final int SUPER_FLAME_HEART     = SUPER_TRINKETS+6;   //烈火之心
	public static final int SUPER_IMMORTAL_HEART  = SUPER_TRINKETS+7;   //不灭之心
	public static final int SUPER_ELF_STONE       = SUPER_TRINKETS+8;   //精灵魔法石
	public static final int SUPER_BOSS_CHEST      = SUPER_TRINKETS+9;   //BOSS宝箱
	public static final int SUPER_BANDAGE         = SUPER_TRINKETS+10;  //无用战斗绷带
	public static final int SUPER_CHANGE_TRINKET  = SUPER_TRINKETS+11;  //变化饰品
	public static final int SUPER_AUTO_FEEDER     = SUPER_TRINKETS+12;  //自动喂食机
	public static final int SUPER_ENMA_HEART      = SUPER_TRINKETS+13;  //阎魔之心
	public static final int SUPER_WHIRL_TRAP      = SUPER_TRINKETS+14;  //超级旋风无敌逆天陷阱元件
	public static final int SUPER_EYE_OF_NEWT     = SUPER_TRINKETS+15;  //超*蝾螈魔眼
	public static final int SUPER_VIAL_OF_BLOOD   = SUPER_TRINKETS+16;  //超*凝血试管
	public static final int SUPER_TRAP_MECHANISM  = SUPER_TRINKETS+17;  //超*陷阱元件
	public static final int DARK_AMULET           = SUPER_TRINKETS+18;  //黑暗护符
	public static final int CTHULHU_EYE_TRINKET   = SUPER_TRINKETS+19;  //克苏鲁之眼
	public static final int BLOOD_SHIELD_TRINKET  = SUPER_TRINKETS+20;  //染煞之血
	public static final int BLACK_DRAGON_CRYSTAL  = SUPER_TRINKETS+21;  //不可思议的黑龙水晶
	static{
		for (int i = 0; i < 22; i++) assignItemRect(SUPER_TRINKETS+i, 16, 16);
	}

	//克苏鲁护甲线（2026-10-29 并行任务）：第 38 行剩余空槽 xy(7~11,38)
	//图标待美术审核后补写；先给合法槽位保证编译/存档不越界。
	public static final int ATLANTIS_ARMOR       = xy(7, 38);
	public static final int BROKEN_CTHULHU_ARMOR = xy(8, 38);
	public static final int KOMORODO_ARMOR       = xy(9, 38);
	public static final int OMNI_GEM_ADAPT_ARMOR = xy(10, 38);
	public static final int SOUL_CLOAK_ARMOR     = xy(11, 38);
	static{
		assignItemRect(ATLANTIS_ARMOR,       16, 16);
		assignItemRect(BROKEN_CTHULHU_ARMOR, 16, 16);
		assignItemRect(KOMORODO_ARMOR,       16, 16);
		assignItemRect(OMNI_GEM_ADAPT_ARMOR, 16, 16);
		assignItemRect(SOUL_CLOAK_ARMOR,     16, 16);
	}

	//三件一阶护甲（2026-11-03）：第 38 行尾部空槽 xy(14~16,38) = 像素(208,592)/(224,592)/(240,592)
	//（写入前 PIL 实测三格 0 个非透明像素，且源码无常量指向；多兰/水流/寒冰从左到右）
	public static final int DORAN_ARMOR     = xy(14, 38);
	public static final int WATERFLOW_ARMOR = xy(15, 38);
	public static final int ICE_ARMOR       = xy(16, 38);
	static{
		assignItemRect(DORAN_ARMOR,     16, 16);
		assignItemRect(WATERFLOW_ARMOR, 16, 16);
		assignItemRect(ICE_ARMOR,       16, 16);
	}

	//黄金火药（2026-10-31）：第36行尾部空槽 xy(13,36) = 像素(192,560)
	//（写入前 PIL 实测该格 0 个非透明像素，且源码无常量指向）
	public static final int GOLDEN_GUNPOWDER = xy(13, 36);

	//石巨人玩偶 / 超*石巨人玩偶（2026-10-31）：第38行尾部空槽
	//普通 xy(12,38) = 像素(176,592)；超级 xy(13,38) = 像素(192,592)
	//（写入前 PIL 实测两格 0 个非透明像素，且源码无常量指向）
	public static final int STONE_GOLEM_DOLL       = xy(12, 38);
	public static final int SUPER_STONE_GOLEM_DOLL = xy(13, 38);

	//闪电炸弹 / 雷暴炸弹（2026-10-31）：第36行尾部空槽
	//闪电 xy(14,36) = 像素(208,560)；雷暴 xy(15,36) = 像素(224,560)
	//（写入前 PIL 实测两格 0 个非透明像素，且源码无常量指向）
	private static final int ELECTRIC_BOMB_SLOTS = xy(14, 36); //2 slots
	public static final int LIGHTNING_BOMB    = ELECTRIC_BOMB_SLOTS + 0;
	public static final int THUNDERSTORM_BOMB = ELECTRIC_BOMB_SLOTS + 1;
	static{
		assignItemRect(GOLDEN_GUNPOWDER,       16, 16);
		assignItemRect(STONE_GOLEM_DOLL,       16, 16);
		assignItemRect(SUPER_STONE_GOLEM_DOLL, 16, 16);
		assignItemRect(LIGHTNING_BOMB,         16, 16);
		assignItemRect(THUNDERSTORM_BOMB,      16, 16);
	}

	//新增四武器（2026-11-01）：图集扩至 624 后第 39 行 xy(1,39)~(8,39) = 像素 (0~112, 608)
	//双头槊 / 红宝石璀璨之剑 / 多历亚剑 / 肉棒（本体 + 4 个被咬阶段），均紧裁后贴到 16×16 左上角
	private static final int NEW_WEAPONS_4 =                               xy(1, 39); //8 slots
	public static final int DOUBLE_HEADED_SPEAR = NEW_WEAPONS_4+0;   //双头槊
	public static final int RUBY_RADIANT_SWORD  = NEW_WEAPONS_4+1;   //红宝石璀璨之剑
	public static final int DORJIA_SWORD        = NEW_WEAPONS_4+2;   //多历亚剑
	public static final int MEAT_STICK          = NEW_WEAPONS_4+3;   //肉棒（完整）
	public static final int MEAT_STICK_1        = NEW_WEAPONS_4+4;   //肉棒（被咬1次）
	public static final int MEAT_STICK_2        = NEW_WEAPONS_4+5;   //肉棒（被咬2次）
	public static final int MEAT_STICK_3        = NEW_WEAPONS_4+6;   //肉棒（被咬3次）
	public static final int MEAT_STICK_4        = NEW_WEAPONS_4+7;   //肉棒（被咬4次）
	static{
		for (int i = 0; i < 8; i++) assignItemRect(NEW_WEAPONS_4+i, 16, 16);
	}

	//僵尸线四甲（2026-11-03）：图集扩至 640 后第 40 行 xy(1,40)~(4,40) = 像素 (0~48, 624)
	//幽魂布甲 / 救主之甲 / 僵尸之甲 / 不死之甲
	public static final int GHOST_CLOTH_ARMOR = xy(1, 40);
	public static final int SAVIOR_ARMOR      = xy(2, 40);
	public static final int ZOMBIE_ARMOR      = xy(3, 40);
	public static final int UNDYING_ARMOR     = xy(4, 40);
	//救主之甲「燃尽」状态图标（正常图降亮度 40%）：xy(5,40) = 像素 (64, 624)
	public static final int SAVIOR_ARMOR_DARK = xy(5, 40);
	static{
		assignItemRect(GHOST_CLOTH_ARMOR, 16, 16);
		assignItemRect(SAVIOR_ARMOR,      16, 16);
		assignItemRect(ZOMBIE_ARMOR,      16, 16);
		assignItemRect(UNDYING_ARMOR,     16, 16);
		assignItemRect(SAVIOR_ARMOR_DARK, 16, 16);
	}

	//音叉系武器（2026-11-01）：第39行尾部空槽 xy(9,39)~(11,39) = 像素 (128~160,608)
	//音叉（4阶）/ 高能音叉 / 毁灭共振音叉；三形态共用同一类，图标随 form 切换
	private static final int TUNING_FORK_SLOTS =                           xy(9, 39); //3 slots
	public static final int TUNING_FORK              = TUNING_FORK_SLOTS+0; //音叉
	public static final int HIGH_ENERGY_TUNING_FORK  = TUNING_FORK_SLOTS+1; //高能音叉
	public static final int DESTRUCTION_TUNING_FORK  = TUNING_FORK_SLOTS+2; //毁灭共振音叉
	static{
		for (int i = 0; i < 3; i++) assignItemRect(TUNING_FORK_SLOTS+i, 16, 16);
	}

	//盾牌系新增（2026-11-04）：第40行空槽 xy(11,40)/xy(12,40) = 像素 (160~176,624)
	//圆形小单手盾（2阶近战）/ 巨像之盾（5阶近战）；写入前断言全透明，RGBA 直存，
	//圆盾内容紧裁 14x14 贴格子左上角，巨像之盾满格 16x16
	public static final int SMALL_ROUND_SHIELD = xy(11, 40);   //圆形小单手盾
	public static final int COLOSSUS_SHIELD    = xy(12, 40);   //巨像之盾
	static{
		assignItemRect(SMALL_ROUND_SHIELD, 14, 14);
		assignItemRect(COLOSSUS_SHIELD,    16, 16);
	}

	//沙漠之鹰系武器（2026-11-02）：第39行尾部空槽 xy(12,39)~(14,39) = 像素 (176~208,608)
	//冰霜沙漠之鹰 / 火焰沙漠之鹰 / 双元素之鹰
	private static final int DESERT_EAGLE_SLOTS =                           xy(12, 39); //3 slots
	public static final int FROST_DESERT_EAGLE = DESERT_EAGLE_SLOTS+0;   //冰霜沙漠之鹰
	public static final int FLAME_DESERT_EAGLE = DESERT_EAGLE_SLOTS+1;   //火焰沙漠之鹰
	public static final int DUAL_ELEMENT_EAGLE = DESERT_EAGLE_SLOTS+2;   //双元素之鹰
	static{
		for (int i = 0; i < 3; i++) assignItemRect(DESERT_EAGLE_SLOTS+i, 16, 16);
	}

	//新增两武器（2026-11-03）：第39行尾部空槽 xy(15,39)~(16,39) = 像素 (224~240,608)
	//（写入前实测两格全透明；宝塔铁棒=普通武器表第4列倒数第4排，投击者之刃=金武器表第5列第2个，均16x16满格）
	private static final int NEW_WEAPONS_2_1103 =                           xy(15, 39); //2 slots
	public static final int PAGODA_ROD = NEW_WEAPONS_2_1103+0;           //宝塔铁棒
	public static final int TFT_BLADE  = NEW_WEAPONS_2_1103+1;           //投击者之刃
	static{
		assignItemRect(PAGODA_ROD, 16, 16);
		assignItemRect(TFT_BLADE,  16, 16);
	}

	//粘咕重锤（4阶近战·第5层BOSS粘咕 50% 专属掉落）：第41行空槽 xy(15,41) = 像素 (224,640)
	//写入前 PIL 实测 0 个非透明像素，且源码无其它常量指向该槽
	private static final int GOO_HAMMER_SLOT =                              xy(15, 41);
	public static final int GOO_HAMMER = GOO_HAMMER_SLOT;
	static{
		assignItemRect(GOO_HAMMER, 16, 16);
	}

	//十件新护甲（2026-11-18）：图集扩至 688 后第 43 行 xy(1,43)~(10,43) = 像素 (0,672)~(144,672)
	//（tools/armor_sheet/write_10armors_20261118.py 断言新行全透明后写入，逐像素复核通过）
	private static final int NEW_ARMORS_ROW43 =                             xy(1, 43);  //10 slots
	public static final int GARGOYLE_PLATE_ARMOR          = NEW_ARMORS_ROW43+0;  //石像鬼板甲（3阶）
	public static final int HUNTER_LEATHER_ARMOR          = NEW_ARMORS_ROW43+1;  //猎人皮甲（2阶）
	public static final int HOGWARTS_APPRENTICE_CLOAK     = NEW_ARMORS_ROW43+2;  //霍格莫兹学徒披风（2阶）
	public static final int BARBARIAN_LEATHER_ARMOR       = NEW_ARMORS_ROW43+3;  //蛮族皮甲（2阶）
	public static final int VANGUARD_ARMOR                = NEW_ARMORS_ROW43+4;  //无畏先锋甲（3阶）
	public static final int REVIVAL_ARMOR                 = NEW_ARMORS_ROW43+5;  //复苏甲（3阶）
	public static final int LIFE_CRYSTAL_ARMOR            = NEW_ARMORS_ROW43+6;  //生命结晶甲（3阶）
	public static final int BLAST_ARMOR                   = NEW_ARMORS_ROW43+7;  //自爆铠甲（4阶）
	public static final int HIGH_EXPLOSIVE_ARMOR          = NEW_ARMORS_ROW43+8;  //高爆铠甲（4阶）
	public static final int PERFECT_LIFE_CRYSTAL_ARMOR    = NEW_ARMORS_ROW43+9;  //完美生命结晶甲（3阶）
	static{
		assignItemRect(GARGOYLE_PLATE_ARMOR,       16, 16);
		assignItemRect(HUNTER_LEATHER_ARMOR,       16, 16);
		assignItemRect(HOGWARTS_APPRENTICE_CLOAK,  16, 16);
		assignItemRect(BARBARIAN_LEATHER_ARMOR,    16, 16);
		assignItemRect(VANGUARD_ARMOR,             16, 16);
		assignItemRect(REVIVAL_ARMOR,              16, 16);
		assignItemRect(LIFE_CRYSTAL_ARMOR,         16, 16);
		assignItemRect(BLAST_ARMOR,                16, 16);
		assignItemRect(HIGH_EXPLOSIVE_ARMOR,       16, 16);
		assignItemRect(PERFECT_LIFE_CRYSTAL_ARMOR, 16, 16);
	}

	//空手体系（2026-11-20）：第43行尾部空槽 xy(11,43)~(14,43) = 像素 (160~208,672)
	//（写入前 PIL 实测四格全透明，源码无常量指向；四枚图标已按审核稿写入 items.png）
	public static final int DIAN_XUE_BOOK        = xy(11, 43);  //点穴宝典（饰品）
	public static final int ODD_EVEN_TRINKET     = xy(12, 43);  //奇变偶不变（饰品）
	public static final int TYRANT_BLADE_TRINKET = xy(13, 43);  //暴君之刃（饰品）
	public static final int EMPTINESS_CODEX      = xy(14, 43);  //法典：空即是无（道具）
	static{
		assignItemRect(DIAN_XUE_BOOK,        16, 16);
		assignItemRect(ODD_EVEN_TRINKET,     16, 16);
		assignItemRect(TYRANT_BLADE_TRINKET, 16, 16);
		assignItemRect(EMPTINESS_CODEX,      16, 16);
	}

	//收纳袋（2026-11-20）：第43行尾部空槽 xy(15,43)/xy(16,43) = 像素 (224,672)/(240,672)
	//（写入前 PIL 实测两格全透明，源码无常量指向；图标由 tools/write_pouch_icons_20261120.py 写入并复核邻槽零改动）
	public static final int TRINKET_POUCH = xy(15, 43);  //饰品收纳袋
	public static final int RING_POUCH    = xy(16, 43);  //戒指收纳袋
	static{
		assignItemRect(TRINKET_POUCH, 16, 16);
		assignItemRect(RING_POUCH,    16, 16);
	}

	//女猎手传说皮肤·左轮子弹弹道（2026-12-01）：第41行尾部空槽 xy(16,41) = 像素 (240,640)
	//（写入前 PIL 实测 0 个非透明像素，源码无其它常量指向；10×5 内容贴格子左上）
	public static final int REVOLVER_BULLET = xy(16, 41);
	static{
		assignItemRect(REVOLVER_BULLET, 10, 5);
	}

	//宝石系统（2026-12-19）：第49~50行（768→800），27种宝石 + 宝石拆卸器
	private static final int GEMS_ROW49 = xy(1, 49);
	public static final int GEM_EMERALD        = GEMS_ROW49+0;
	public static final int GEM_RUBY           = GEMS_ROW49+1;
	public static final int GEM_SAPPHIRE       = GEMS_ROW49+2;
	public static final int GEM_TOPAZ          = GEMS_ROW49+3;
	public static final int GEM_AMETHYST       = GEMS_ROW49+4;
	public static final int GEM_WHITE          = GEMS_ROW49+5;
	public static final int GEM_ORANGE         = GEMS_ROW49+6;
	public static final int GEM_WATER          = GEMS_ROW49+7;
	public static final int GEM_WIND           = GEMS_ROW49+8;
	public static final int GEM_FIRE           = GEMS_ROW49+9;
	public static final int GEM_POISON         = GEMS_ROW49+10;
	public static final int GEM_GOLD           = GEMS_ROW49+11;
	public static final int GEM_WOOD           = GEMS_ROW49+12;
	public static final int GEM_EARTH          = GEMS_ROW49+13;
	public static final int GEM_BLOOD          = GEMS_ROW49+14;
	public static final int GEM_JADE           = GEMS_ROW49+15;

	private static final int GEMS_ROW50 = xy(1, 50);
	public static final int GEM_PURE_GOLD      = GEMS_ROW50+0;
	public static final int GEM_CHARGE_CRYSTAL = GEMS_ROW50+1;
	public static final int GEM_HERB_CRYSTAL   = GEMS_ROW50+2;
	public static final int GEM_CALM_CRYSTAL   = GEMS_ROW50+3;
	public static final int GEM_PRISM          = GEMS_ROW50+4;
	public static final int GEM_JINGWEI        = GEMS_ROW50+5;
	public static final int GEM_WOUND          = GEMS_ROW50+6;
	public static final int GEM_WITHER         = GEMS_ROW50+7;
	public static final int GEM_BOOKSHELF      = GEMS_ROW50+8;
	public static final int GEM_SUPREME_CRYSTAL= GEMS_ROW50+9;
	public static final int GEM_RAINBOW        = GEMS_ROW50+10;
	public static final int GEM_REMOVER        = GEMS_ROW50+11;
	//神龙之庵 & 幽默三连飞镖（2026-12-20）：第50行尾部空槽 xy(13,50)/xy(14,50) = 像素 (192,784)/(208,784)
	public static final int DRAGON_BLADE       = GEMS_ROW50+12;
	public static final int HUMOR_TRIPLE_DART  = GEMS_ROW50+13;
	public static final int DEMON_SLAYER_BLADE = GEMS_ROW50+14;
	public static final int REAPER_SCYTHE      = GEMS_ROW50+15;
	static{
		for (int i = 0; i < 16; i++) assignItemRect(GEMS_ROW49+i, 16, 16);
		for (int i = 0; i < 16; i++) assignItemRect(GEMS_ROW50+i, 16, 16);
	}

	//for smaller 8x8 icons that often accompany an item sprite
	public static class Icons {

		private static final int WIDTH = 16;
		public static final int SIZE = 8;

		public static TextureFilm film = new TextureFilm( Assets.Sprites.ITEM_ICONS, SIZE, SIZE );

		private static int xy(int x, int y){
			x -= 1; y -= 1;
			return x + WIDTH*y;
		}

		private static void assignIconRect( int item, int width, int height ){
			int x = (item % WIDTH) * SIZE;
			int y = (item / WIDTH) * SIZE;
			film.add( item, x, y, x+width, y+height);
		}

		private static final int RINGS          =                            xy(1, 1);  //16 slots
		public static final int RING_ACCURACY   = RINGS+0;
		public static final int RING_ARCANA     = RINGS+1;
		public static final int RING_ELEMENTS   = RINGS+2;
		public static final int RING_ENERGY     = RINGS+3;
		public static final int RING_EVASION    = RINGS+4;
		public static final int RING_FORCE      = RINGS+5;
		public static final int RING_FUROR      = RINGS+6;
		public static final int RING_HASTE      = RINGS+7;
		public static final int RING_MIGHT      = RINGS+8;
		public static final int RING_SHARPSHOOT = RINGS+9;
		public static final int RING_TENACITY   = RINGS+10;
		public static final int RING_WEALTH     = RINGS+11;
		public static final int RING_MAGIC      = RINGS+12;  //魔法戒指类型图标（item_icons.png 第0行第13格，像素96,0）
		public static final int RING_SUMMON     = RINGS+13;  //召唤物戒指类型图标（item_icons.png 第0行第14格，像素104,0）

		static{
			assignIconRect( RING_ACCURACY,      7, 7 );
			assignIconRect( RING_ARCANA,        7, 7 );
			assignIconRect( RING_ELEMENTS,      7, 7 );
			assignIconRect( RING_ENERGY,        7, 5 );
			assignIconRect( RING_EVASION,       7, 7 );
			assignIconRect( RING_FORCE,         5, 6 );
			assignIconRect( RING_FUROR,         7, 6 );
			assignIconRect( RING_HASTE,         6, 6 );
			assignIconRect( RING_MIGHT,         7, 7 );
			assignIconRect( RING_SHARPSHOOT,    7, 7 );
			assignIconRect( RING_TENACITY,      6, 6 );
			assignIconRect( RING_WEALTH,        7, 6 );
			assignIconRect( RING_MAGIC,         7, 7 );
			assignIconRect( RING_SUMMON,        8, 8 );
		}

		                                                                                //16 free slots

		private static final int SCROLLS        =                            xy(1, 3);  //16 slots
		public static final int SCROLL_UPGRADE  = SCROLLS+0;
		public static final int SCROLL_IDENTIFY = SCROLLS+1;
		public static final int SCROLL_REMCURSE = SCROLLS+2;
		public static final int SCROLL_MIRRORIMG= SCROLLS+3;
		public static final int SCROLL_RECHARGE = SCROLLS+4;
		public static final int SCROLL_TELEPORT = SCROLLS+5;
		public static final int SCROLL_LULLABY  = SCROLLS+6;
		public static final int SCROLL_MAGICMAP = SCROLLS+7;
		public static final int SCROLL_RAGE     = SCROLLS+8;
		public static final int SCROLL_RETRIB   = SCROLLS+9;
		public static final int SCROLL_TERROR   = SCROLLS+10;
		public static final int SCROLL_TRANSMUTE= SCROLLS+11;
		static {
			assignIconRect( SCROLL_UPGRADE,     7, 7 );
			assignIconRect( SCROLL_IDENTIFY,    4, 7 );
			assignIconRect( SCROLL_REMCURSE,    7, 7 );
			assignIconRect( SCROLL_MIRRORIMG,   7, 5 );
			assignIconRect( SCROLL_RECHARGE,    7, 5 );
			assignIconRect( SCROLL_TELEPORT,    7, 7 );
			assignIconRect( SCROLL_LULLABY,     7, 6 );
			assignIconRect( SCROLL_MAGICMAP,    7, 7 );
			assignIconRect( SCROLL_RAGE,        6, 6 );
			assignIconRect( SCROLL_RETRIB,      5, 6 );
			assignIconRect( SCROLL_TERROR,      5, 7 );
			assignIconRect( SCROLL_TRANSMUTE,   7, 7 );
		}

		private static final int EXOTIC_SCROLLS =                            xy(1, 4);  //16 slots
		public static final int SCROLL_ENCHANT  = EXOTIC_SCROLLS+0;
		public static final int SCROLL_DIVINATE = EXOTIC_SCROLLS+1;
		public static final int SCROLL_ANTIMAGIC= EXOTIC_SCROLLS+2;
		public static final int SCROLL_PRISIMG  = EXOTIC_SCROLLS+3;
		public static final int SCROLL_MYSTENRG = EXOTIC_SCROLLS+4;
		public static final int SCROLL_PASSAGE  = EXOTIC_SCROLLS+5;
		public static final int SCROLL_SIREN    = EXOTIC_SCROLLS+6;
		public static final int SCROLL_FORESIGHT= EXOTIC_SCROLLS+7;
		public static final int SCROLL_CHALLENGE= EXOTIC_SCROLLS+8;
		public static final int SCROLL_PSIBLAST = EXOTIC_SCROLLS+9;
		public static final int SCROLL_DREAD    = EXOTIC_SCROLLS+10;
		public static final int SCROLL_METAMORPH= EXOTIC_SCROLLS+11;
		static {
			assignIconRect( SCROLL_ENCHANT,     7, 7 );
			assignIconRect( SCROLL_DIVINATE,    7, 6 );
			assignIconRect( SCROLL_ANTIMAGIC,   7, 7 );
			assignIconRect( SCROLL_PRISIMG,     5, 7 );
			assignIconRect( SCROLL_MYSTENRG,    7, 5 );
			assignIconRect( SCROLL_PASSAGE,     5, 7 );
			assignIconRect( SCROLL_SIREN,       7, 6 );
			assignIconRect( SCROLL_FORESIGHT,   7, 5 );
			assignIconRect( SCROLL_CHALLENGE,   7, 7 );
			assignIconRect( SCROLL_PSIBLAST,    5, 6 );
			assignIconRect( SCROLL_DREAD,       5, 7 );
			assignIconRect( SCROLL_METAMORPH,   7, 7 );
		}

		                                                                                //16 free slots

		//弹种小图标（可切换武器在物品格右上角显示当前弹种；本行原本空闲，slot 64~70）
		private static final int MODE_ICONS        =                         xy(1, 5);
		public static final int SECT_MODE_DART     = MODE_ICONS+0;  //宗门神器·飞镖
		public static final int SECT_MODE_ELEC     = MODE_ICONS+1;  //宗门神器·电手雷
		public static final int SECT_MODE_BLAST    = MODE_ICONS+2;  //宗门神器·爆炸炸弹
		public static final int SECT_MODE_SMOKE    = MODE_ICONS+3;  //宗门神器·烟雾弹
		public static final int DM300_MODE_HARPOON = MODE_ICONS+4;  //DM300·鱼叉
		public static final int DM300_MODE_FLAME   = MODE_ICONS+5;  //DM300·火焰导弹
		public static final int DM300_MODE_MISSILE = MODE_ICONS+6;  //DM300·导弹发射器
		static {
			assignIconRect( SECT_MODE_DART,     8, 8 );
			assignIconRect( SECT_MODE_ELEC,     8, 8 );
			assignIconRect( SECT_MODE_BLAST,    8, 8 );
			assignIconRect( SECT_MODE_SMOKE,    8, 8 );
			assignIconRect( DM300_MODE_HARPOON, 8, 8 );
			assignIconRect( DM300_MODE_FLAME,   8, 8 );
			assignIconRect( DM300_MODE_MISSILE, 8, 8 );
		}

		private static final int POTIONS        =                            xy(1, 6);  //16 slots
		public static final int POTION_STRENGTH = POTIONS+0;
		public static final int POTION_HEALING  = POTIONS+1;
		public static final int POTION_MINDVIS  = POTIONS+2;
		public static final int POTION_FROST    = POTIONS+3;
		public static final int POTION_LIQFLAME = POTIONS+4;
		public static final int POTION_TOXICGAS = POTIONS+5;
		public static final int POTION_HASTE    = POTIONS+6;
		public static final int POTION_INVIS    = POTIONS+7;
		public static final int POTION_LEVITATE = POTIONS+8;
		public static final int POTION_PARAGAS  = POTIONS+9;
		public static final int POTION_PURITY   = POTIONS+10;
		public static final int POTION_EXP      = POTIONS+11;
		public static final int POTION_BERSERK  = POTIONS+12;   //狂暴药剂（复用狂暴状态图标）
		public static final int POTION_WEAKNESS = POTIONS+14;   //虚弱药水
		public static final int POTION_VULNERABILITY = POTIONS+15;  //易伤药水
		static {
			assignIconRect( POTION_STRENGTH,    7, 7 );
			assignIconRect( POTION_HEALING,     6, 7 );
			assignIconRect( POTION_MINDVIS,     7, 5 );
			assignIconRect( POTION_FROST,       7, 7 );
			assignIconRect( POTION_LIQFLAME,    5, 7 );
			assignIconRect( POTION_TOXICGAS,    7, 7 );
			assignIconRect( POTION_HASTE,       6, 6 );
			assignIconRect( POTION_INVIS,       5, 7 );
			assignIconRect( POTION_LEVITATE,    6, 7 );
			assignIconRect( POTION_PARAGAS,     7, 7 );
			assignIconRect( POTION_PURITY,      5, 7 );
			assignIconRect( POTION_EXP,         7, 7 );
			assignIconRect( POTION_BERSERK,     7, 7 );
			assignIconRect( POTION_WEAKNESS,    7, 7 );
			assignIconRect( POTION_VULNERABILITY, 7, 7 );
		}

		private static final int EXOTIC_POTIONS =                            xy(1, 7);  //16 slots
		public static final int POTION_MASTERY  = EXOTIC_POTIONS+0;
		public static final int POTION_SHIELDING= EXOTIC_POTIONS+1;
		public static final int POTION_MAGISIGHT= EXOTIC_POTIONS+2;
		public static final int POTION_SNAPFREEZ= EXOTIC_POTIONS+3;
		public static final int POTION_DRGBREATH= EXOTIC_POTIONS+4;
		public static final int POTION_CORROGAS = EXOTIC_POTIONS+5;
		public static final int POTION_STAMINA  = EXOTIC_POTIONS+6;
		public static final int POTION_SHROUDFOG= EXOTIC_POTIONS+7;
		public static final int POTION_STRMCLOUD= EXOTIC_POTIONS+8;
		public static final int POTION_EARTHARMR= EXOTIC_POTIONS+9;
		public static final int POTION_CLEANSE  = EXOTIC_POTIONS+10;
		public static final int POTION_DIVINE   = EXOTIC_POTIONS+11;
		static {
			assignIconRect( POTION_MASTERY,     7, 7 );
			assignIconRect( POTION_SHIELDING,   6, 6 );
			assignIconRect( POTION_MAGISIGHT,   7, 5 );
			assignIconRect( POTION_SNAPFREEZ,   7, 7 );
			assignIconRect( POTION_DRGBREATH,   7, 7 );
			assignIconRect( POTION_CORROGAS,    7, 7 );
			assignIconRect( POTION_STAMINA,     6, 6 );
			assignIconRect( POTION_SHROUDFOG,   7, 7 );
			assignIconRect( POTION_STRMCLOUD,   7, 7 );
			assignIconRect( POTION_EARTHARMR,   6, 6 );
			assignIconRect( POTION_CLEANSE,     7, 7 );
			assignIconRect( POTION_DIVINE,      7, 7 );
		}

		                                                                                //16 free slots

	}

}

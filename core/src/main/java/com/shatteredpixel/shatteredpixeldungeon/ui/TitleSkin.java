/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2023 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

/**
 * 主界面皮肤配色与资源路径常量（纯静态，无副作用）。
 * 皮肤 0 = 经典（不使用本类）；1 = 幽窟晶光；2 = 终焉龙焰；3 = 精灵之森（互动皮肤）；4 = 克苏鲁王座。
 */
public class TitleSkin {

	public static final int CLASSIC     = 0;
	public static final int CRYSTAL     = 1;
	public static final int DRAGON      = 2;
	public static final int INTERACTIVE = 3;
	public static final int CTHULHU     = 4;

	/** 皮肤数量（含经典） */
	public static final int COUNT = 5;

	/** A 幽窟晶光：文字/图标 冷白青 */
	private static final int A_TEXT = 0xB2E8EE;
	/** B 终焉龙焰：文字/图标 暖金白 */
	private static final int B_TEXT = 0xF0D08C;
	/** C 精灵之森：文字/图标 青绿白 */
	private static final int C_TEXT = 0xB6F0D8;
	/** D 克苏鲁王座：文字/图标 骨白 */
	private static final int D_TEXT = 0xDBE0CC;

	/** A 辉光：青 */
	private static final int A_GLOW = 0x78D2DC;
	/** B 辉光：琥珀金 */
	private static final int B_GLOW = 0xF0963C;
	/** C 辉光：翠绿 */
	private static final int C_GLOW = 0x62E0B0;
	/** D 辉光：青绿 */
	private static final int D_GLOW = 0x63E8C8;

	/** A 火把：青焰 */
	private static final int A_FLAME = 0x6FD8E4;
	/** B 火把：赤焰 */
	private static final int B_FLAME = 0xFF6A3C;
	/** C 火把：青绿焰 */
	private static final int C_FLAME = 0x7CF0B0;
	/** D 火把：青绿焰 */
	private static final int D_FLAME = 0x63E8C8;

	/** 皮肤背景路径；landscape=true 时使用横屏版本 */
	public static String background( int skin, boolean landscape ){
		switch (skin){
			case CRYSTAL:
				return landscape ? Assets.Splashes.TitleSkins.A_LANDSCAPE : Assets.Splashes.TitleSkins.A_PORTRAIT;
			case DRAGON:
				return landscape ? Assets.Splashes.TitleSkins.B_LANDSCAPE : Assets.Splashes.TitleSkins.B_PORTRAIT;
			case INTERACTIVE:
				return landscape ? Assets.Splashes.TitleSkins.C_LANDSCAPE : Assets.Splashes.TitleSkins.C_PORTRAIT;
			case CTHULHU:
				return landscape ? Assets.Splashes.TitleSkins.D_LANDSCAPE : Assets.Splashes.TitleSkins.D_PORTRAIT;
			default:
				return landscape ? Assets.Splashes.TitleSkins.A_LANDSCAPE : Assets.Splashes.TitleSkins.A_PORTRAIT;
		}
	}

	/** 花园天空：5 个主题各有一张 */
	public static String gardenSky( int skin ){
		switch (skin){
			case CRYSTAL:     return Assets.Sprites.GARDEN_SKY_CRYSTAL;
			case DRAGON:      return Assets.Sprites.GARDEN_SKY_DRAGON;
			case INTERACTIVE: return Assets.Sprites.GARDEN_SKY_ELF;
			case CTHULHU:     return Assets.Sprites.GARDEN_SKY_CTHULHU;
			default:          return Assets.Sprites.GARDEN_SKY;
		}
	}

	/** 花园雨天云层：5 个主题各有一张 */
	public static String gardenClouds( int skin ){
		switch (skin){
			case CRYSTAL:     return Assets.Sprites.GARDEN_CLOUDS_CRYSTAL;
			case DRAGON:      return Assets.Sprites.GARDEN_CLOUDS_DRAGON;
			case INTERACTIVE: return Assets.Sprites.GARDEN_CLOUDS_ELF;
			case CTHULHU:     return Assets.Sprites.GARDEN_CLOUDS_CTHULHU;
			default:          return Assets.Sprites.GARDEN_CLOUDS;
		}
	}

	/**
	 * 商人贴图：皮肤 D 使用亡灵女王模型（24×24/帧，待机帧 0~3），其余沿用原版商店老板（14×14/帧）。
	 * 两套帧尺寸不同，调用方需按返回值自行切帧。
	 * 2026-11-01 玩家口径：克苏鲁皮肤下的商人由黑暗法师改为亡灵女王。
	 */
	public static String merchantSheet( int skin ){
		return skin == CTHULHU ? Assets.Sprites.UNDEAD_QUEEN : Assets.Sprites.KEEPER;
	}

	/**
	 * 营地背景路径：经典沿用原 camp.jpg；A/B 为同一构图的调色版；C 为精灵营地；D 复用克苏鲁横屏背景。
	 * 营地背景只有横屏构图（800×450），竖屏时按原有逻辑横向裁剪。
	 */
	public static String campBackground( int skin ){
		switch (skin){
			case CRYSTAL:     return "splashes/skins/a_camp.jpg";
			case DRAGON:      return "splashes/skins/b_camp.jpg";
			case INTERACTIVE: return "splashes/skins/c_camp.jpg";
			case CTHULHU:     return Assets.Splashes.TitleSkins.D_LANDSCAPE;
			default:          return "splashes/camp.jpg";
		}
	}

	/** 按钮图标 / 文字 / 品牌字 颜色 */
	public static int textColor( int skin ){
		switch (skin){
			case DRAGON:      return B_TEXT;
			case INTERACTIVE: return C_TEXT;
			case CTHULHU:     return D_TEXT;
			default:          return A_TEXT;
		}
	}

	/** 标题辉光颜色（仅着色，不改 LOGO 造型） */
	public static int glowColor( int skin ){
		switch (skin){
			case DRAGON:      return B_GLOW;
			case INTERACTIVE: return C_GLOW;
			case CTHULHU:     return D_GLOW;
			default:          return A_GLOW;
		}
	}

	/** 两侧火把火焰颜色 */
	public static int flameColor( int skin ){
		switch (skin){
			case DRAGON:      return B_FLAME;
			case INTERACTIVE: return C_FLAME;
			case CTHULHU:     return D_FLAME;
			default:          return A_FLAME;
		}
	}

	/** 皮肤中文名（用于皮肤窗） */
	public static String name( int skin ){
		switch (skin){
			case CRYSTAL:     return "幽窟晶光";
			case DRAGON:      return "终焉龙焰";
			case INTERACTIVE: return "精灵之森";
			case CTHULHU:     return "克苏鲁王座";
			default:          return "经典";
		}
	}

	/** 皮肤解锁条件描述 */
	public static String unlockDesc( int skin ){
		switch (skin){
			case CRYSTAL:     return "通关时开启至少 9 个挑战";
			case DRAGON:      return "通关时开启全部 12 个挑战";
			case INTERACTIVE: return "通关时开启全部 12 个挑战";
			case CTHULHU:     return "击败克苏鲁（终焉之地）";
			default:          return "默认可用";
		}
	}

	/** 是否为互动皮肤（隐藏 UI 后可进入小游戏） */
	public static boolean isInteractive( int skin ){
		return skin == INTERACTIVE;
	}

	/**
	 * 王座「坐姿」图路径（90×90，王座已烘焙进图）。
	 * 剑仙无专属坐姿图 → 回退战士；未知职业同样回退，保证不抛异常。
	 */
	public static String seatAsset( HeroClass heroClass ){
		if (heroClass == null){
			return Assets.Sprites.TitleThrone.WARRIOR;
		}
		switch (heroClass){
			case MAGE:          return Assets.Sprites.TitleThrone.MAGE;
			case ROGUE:         return Assets.Sprites.TitleThrone.ROGUE;
			case HUNTRESS:      return Assets.Sprites.TitleThrone.HUNTRESS;
			case DUELIST:       return Assets.Sprites.TitleThrone.DUELIST;
			case CLERIC:        return Assets.Sprites.TitleThrone.CLERIC;
			case STRONGMAN:     return Assets.Sprites.TitleThrone.STRONGMAN;
			case NECROMANCER:   return Assets.Sprites.TitleThrone.NECROMANCER;
			case ZEALOT:        return Assets.Sprites.TitleThrone.ZEALOT;
			case ELEMENTAL_ELF: return Assets.Sprites.TitleThrone.ELEMENTAL_ELF;
			case KNIGHT:        return Assets.Sprites.TitleThrone.KNIGHT;
			case WARRIOR:
			default:            return Assets.Sprites.TitleThrone.WARRIOR;
		}
	}
}

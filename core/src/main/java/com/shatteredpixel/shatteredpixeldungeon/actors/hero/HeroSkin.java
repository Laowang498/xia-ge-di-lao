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
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.utils.GameSettings;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/**
 * 人物皮肤定义表（营地隐士处购买 / 皮肤宝箱解锁）。
 *
 * 图集规格（另有 basicCell > 0 的多阶方格，复用原版 21 帧）：
 *  1) 原生规格（frameSize = 0）：12x15 帧、7 个护甲 tier 行、252x105，只替换贴图，
 *     帧表与原版完全复用（战士两套皮肤）。
 *  2) 高清规格（frameSize > 0）：单张 rows×26 的 60x60 帧图集，由 HeroSprite 建专属帧表，
 *     并叠加 {@link #scale} 渲染缩放（大力士皮肤）。
 */
public class HeroSkin {

	public final String id;
	public final HeroClass heroClass;
	/** 皮肤图集路径（sprites/skins/xxx.png） */
	public final String sheet;
	/** 营地金币价格（0 = 不提供金币购买） */
	public final int goldCost;
	/** 护符价格 */
	public final int charmCost;
	/** 0 = 原生多 tier 规格；>0 = 高清图集，每帧 frameSize×frameSize */
	public final int frameSize;
	/** 渲染缩放（传统 12×15 原生规格恒为 1） */
	public final float scale;
	/** 高清图集每行帧位（深海女仆 26、牧师 24；原生规格无意义，填 0） */
	public final int cols;
	/** 信息栏头像贴图路径（原生规格为 null 时回落原版头像逻辑） */
	public final String avatarSheet;
	/** 皮肤商店缩略图取的图集帧号（深海女仆=26 即待机第 0 帧，牧师=0 即待机第 0 帧） */
	public final int shopPreviewFrame;
	/** 皮肤品质：0 普通 / 1 优秀 / 2 精品 / 3 史诗 / 4 传说（与花园观察者档位序一致，仅影响商店显示） */
	public final int quality;
	/** Multi-tier square cells sharing the original 21-slot animation table; zero for other layouts. */
	public final int basicCell;

	private static final LinkedHashMap<String, HeroSkin> ALL = new LinkedHashMap<>();

	/** 深海女仆图集列数（26 列 × 11 行） */
	public static final int HD_COLS_DEEPSEEK = 26;
	/** 牧师图集列数（24 列 × 7 行） */
	public static final int HD_COLS_PHOEBE = 24;
	/** 女猎手传说皮肤图集列数（30 列 × 10 行） */
	public static final int HD_COLS_HUNTRESS = 30;

	public static final String WARRIOR_ABYSS = "warrior_abyss";
	public static final String ELF_ABYSS = "elf_abyss";
	public static final String CLERIC_RIBBON = "cleric_ribbon";
	public static final String KNIGHT_ORIEL = "knight_oriel";
	public static final String ELF_SUCCUBUS = "elf_succubus";
	public static final String STRONGMAN_SUNRISE = "strongman_sunrise";
	public static final String MAGE_VESPER = "mage_vesper";
	public static final String JIANXIAN_LEGEND = "jianxian_legend";
	private static final String JX_ASCEND = "skin.jianxian_legend.ascend";

	static {
		//两套已过审的战士皮肤，价格统一 10000 营地金币（护符价 2，如需调整改这里即可）
		add(new HeroSkin("ironmask_warden", HeroClass.WARRIOR,
				Assets.Sprites.WARRIOR_SKIN_IRONMASK, 10000, 2));
		add(new HeroSkin("bloodsworn", HeroClass.WARRIOR,
				Assets.Sprites.WARRIOR_SKIN_BLOODSWORN, 10000, 2));
		//大力士皮肤「深海女仆」：2026-11-01 用户口径，5 护符，不开放金币购买
		add(new HeroSkin("deepseek_maid", HeroClass.STRONGMAN,
				Assets.Sprites.STRONGMAN_SKIN_DEEPSEEK, 0, 5, 60, 0.45f,
				HD_COLS_DEEPSEEK, Assets.Sprites.STRONGMAN_SKIN_AVATAR, HD_COLS_DEEPSEEK));
		//牧师皮肤「菲比丘比」：2026-11-02 用户口径，12 护符，不开放金币购买
		add(new HeroSkin("phoebe", HeroClass.CLERIC,
				Assets.Sprites.CLERIC_SKIN_PHOEBE, 0, 12, 60, 0.45f,
				HD_COLS_PHOEBE, Assets.Sprites.CLERIC_SKIN_AVATAR, 0));
		//女猎手传说皮肤：80px 帧保留更多脸部/手部像素，角色有效高度约 68px，使用 0.40 缩放约 27px 显示
		add(new HeroSkin("huntress_legend", HeroClass.HUNTRESS,
				Assets.Sprites.HUNTRESS_SKIN_LEGEND, 0, 12, 80, 0.40f,
				HD_COLS_HUNTRESS, Assets.Sprites.HUNTRESS_SKIN_AVATAR, 0, 4));
		//骑士皮肤「幼年骑士 / 青年骑士」：2026-11-24 用户口径，优秀品质，20000 金币或 4 护符购买。
		//骑士走 HeroSprite 专属 38x32 分支，品质由商店展示；无盾/英灵变体按文件名后缀派生。
		add(new HeroSkin("knight_child", HeroClass.KNIGHT,
				Assets.Sprites.KNIGHT_SKIN_CHILD, 20000, 4, 1));
		add(new HeroSkin("knight_youth", HeroClass.KNIGHT,
				Assets.Sprites.KNIGHT_SKIN_YOUTH, 20000, 4, 1));
		add(new HeroSkin(KNIGHT_ORIEL, HeroClass.KNIGHT,
				"sprites/skins/knight_oriel/sheet.png", 0, 16, 0, 1f, 0,
				"sprites/skins/knight_oriel/avatar.png", 0, 3));
		// 不用金币，品质 4；图集按剑仙独立行表播放，不能套用通用高清三段攻击。
		add(new HeroSkin(JIANXIAN_LEGEND, HeroClass.JIANXIAN,
				"sprites/skins/jianxian_legend/sheet.png", 0, 25, 60, 0.45f, 10, null, 0, 4));
		add(new HeroSkin(MAGE_VESPER, HeroClass.MAGE,
				"sprites/skins/mage_vesper/sheet.png", 0, 20, 60, 0.45f, 16, null, 0, 4));
		addBasic28( "warrior_liongate", HeroClass.WARRIOR );
		addBasic28( "warrior_snowwatch", HeroClass.WARRIOR );
		addBasic28( "duelist_rosefinch", HeroClass.DUELIST );
		addBasic28( "elf_forest", HeroClass.ELEMENTAL_ELF );
		addBasic28( "elf_moon", HeroClass.ELEMENTAL_ELF );
		addBasic28( "zealot_fox", HeroClass.ZEALOT );
		addBasic28( "zealot_oracle", HeroClass.ZEALOT );
		// 史诗档，唯一资格为「色即是空」。保留之前所有皮肤的顺序与定价。
		add(new HeroSkin(ELF_SUCCUBUS, HeroClass.ELEMENTAL_ELF,
				"sprites/skins/elf_succubus/sheet.png", 0, 0, 60, 0.45f, 12, null, 0, 3));
		add(new HeroSkin(STRONGMAN_SUNRISE, HeroClass.STRONGMAN,
				"sprites/skins/strongman_sunrise/sheet.png", 0, 15, 40, 0.55f, 16, null, 0, 3));
		add(new HeroSkin(WARRIOR_ABYSS, HeroClass.WARRIOR,
				"sprites/skins/warrior_abyss.png", 0, 25, 0, 0.5f, 21, null, 0, 3, 32));
		add(new HeroSkin(ELF_ABYSS, HeroClass.ELEMENTAL_ELF,
				"sprites/skins/elf_abyss/sheet.png", 0, 25, 48, 0.5f, 12, null, 0, 3));
		add(new HeroSkin(LittleSkullSkin.ID, HeroClass.NECROMANCER,
				LittleSkullSkin.AVATAR, 0, 0, 0, LittleSkullSkin.SCALE, 1, null, 0, 3, 48));
		add(new HeroSkin(CLERIC_RIBBON, HeroClass.CLERIC,
				"sprites/skins/cleric_ribbon/sheet.png", 0, 15, 60, 0.45f, 12, null, 0, 3));
	}

	public boolean isAbyssSkin() {
		return WARRIOR_ABYSS.equals(id) || ELF_ABYSS.equals(id);
	}

	/** Same frame table, but not the achievement, effect or entitlement. */
	public static boolean usesElfEpicLayout(HeroSkin skin) {
		return skin != null && (ELF_SUCCUBUS.equals(skin.id) || ELF_ABYSS.equals(skin.id)
				|| CLERIC_RIBBON.equals(skin.id));
	}

	private static void addBasic28( String id, HeroClass cls ){
		add(new HeroSkin(id, cls, "sprites/skins/" + id + ".png", 20000, 4,
				0, 16f / 28f, 21, null, 0, 1, 28));
	}

	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost){
		this(id, heroClass, sheet, goldCost, charmCost, 0, 1f, 0, null, 0, 0);
	}

	/** 带品质的注册（品质仅影响商店显示：0 普通 / 1 优秀 / ...） */
	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost, int quality){
		this(id, heroClass, sheet, goldCost, charmCost, 0, 1f, 0, null, 0, quality);
	}

	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost,
	                 int frameSize, float scale){
		this(id, heroClass, sheet, goldCost, charmCost, frameSize, scale, 0, null, 0, 0);
	}

	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost,
	                 int frameSize, float scale, int cols, String avatarSheet, int shopPreviewFrame){
		this(id, heroClass, sheet, goldCost, charmCost, frameSize, scale, cols, avatarSheet, shopPreviewFrame, 0);
	}

	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost,
	                 int frameSize, float scale, int cols, String avatarSheet, int shopPreviewFrame, int quality){
		this(id, heroClass, sheet, goldCost, charmCost, frameSize, scale, cols, avatarSheet, shopPreviewFrame, quality, 0);
	}

	private HeroSkin(String id, HeroClass heroClass, String sheet, int goldCost, int charmCost,
	                 int frameSize, float scale, int cols, String avatarSheet, int shopPreviewFrame, int quality, int basicCell){
		this.basicCell = basicCell;
		this.id = id;
		this.heroClass = heroClass;
		this.sheet = sheet;
		this.goldCost = goldCost;
		this.charmCost = charmCost;
		this.frameSize = frameSize;
		this.scale = scale;
		this.cols = cols;
		this.avatarSheet = avatarSheet;
		this.shopPreviewFrame = shopPreviewFrame;
		this.quality = quality;
	}

	private static void add(HeroSkin skin){
		ALL.put(skin.id, skin);
	}

	public static HeroSkin get(String id){
		return id == null ? null : ALL.get(id);
	}

	public static boolean isKnightOriel(){
		return equippedFor(HeroClass.KNIGHT) == get(KNIGHT_ORIEL);
	}

	public static boolean isElfSuccubus(Hero hero){
		return hero != null && hero == com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero
				&& hero.heroClass == HeroClass.ELEMENTAL_ELF
				&& equippedFor(hero.heroClass) == get(ELF_SUCCUBUS);
	}

	public static boolean isJianXianLegend(Hero hero){
		return hero != null && hero.heroClass == HeroClass.JIANXIAN
				&& equippedFor( HeroClass.JIANXIAN ) == get( JIANXIAN_LEGEND );
	}

	/** 仅用于千万剑诀表现，不写角色存档，不因换装或升级覆盖其他偏好。 */
	public static boolean jianxianAscendEnabled(){
		return GameSettings.getBoolean( JX_ASCEND, false );
	}

	public static void jianxianAscendEnabled(boolean enabled){
		GameSettings.put( JX_ASCEND, enabled );
	}

	/** 是否高清（60x60 单张图集）规格 */
	public boolean isHd(){
		return frameSize > 0;
	}

	/** 全部皮肤（按定义顺序，供购买页展示） */
	public static ArrayList<HeroSkin> all(){
		return new ArrayList<>(ALL.values());
	}

	/** 有皮肤的职业（按定义顺序，供购买页职业切换） */
	public static ArrayList<HeroClass> classesWithSkins(){
		ArrayList<HeroClass> list = new ArrayList<>();
		for (HeroSkin s : ALL.values()){
			if (!list.contains( s.heroClass )){
				list.add( s.heroClass );
			}
		}
		return list;
	}

	/** 某职业可用的皮肤列表（按定义顺序排列，供购买页展示） */
	public static ArrayList<HeroSkin> forClass(HeroClass cls){
		ArrayList<HeroSkin> list = new ArrayList<>();
		for (HeroSkin s : ALL.values()){
			if (s.heroClass == cls){
				list.add( s );
			}
		}
		return list;
	}

	/**
	 * 该职业当前装备的皮肤；未装备或数据无效时返回 null（回落到原版图集）。
	 */
	public static HeroSkin equippedFor(HeroClass cls){
		if (cls == null){
			return null;
		}
		if (LittleSkullSkin.override(cls)) return get(LittleSkullSkin.ID);
		return get( com.shatteredpixel.shatteredpixeldungeon.MetaProgress.equippedHeroSkin( cls.name() ) );
	}

	/**
	 * 该职业当前装备的皮肤贴图路径；未装备或数据无效时返回 null（回落到原版图集）。
	 */
	public static String sheetFor(HeroClass cls){
		HeroSkin skin = equippedFor( cls );
		return skin == null ? null : skin.sheet;
	}

	/**
	 * 女猎手传说皮肤是否已装备（远程弹道/尾痕换左轮视觉用）。
	 * 只判断营地装备状态，不判断当前英雄职业；调用方需自行确认是女猎手。
	 */
	public static boolean huntressLegendEquipped(){
		HeroSkin skin = equippedFor( HeroClass.HUNTRESS );
		return skin != null && "huntress_legend".equals( skin.id );
	}

	/**
	 * 骑士皮肤变体图集路径（仅骑士皮肤使用；其他皮肤原样返回 sheet）。
	 * 骑士图集按「盾牌天赋 × 英灵 buff」实时切换 4 套变体，文件名后缀派生：
	 * 持盾 = sheet 本身；无盾 = _noshield；英灵 = _spirit；无盾英灵 = _noshield_spirit。
	 */
	public String knightVariant( boolean shield, boolean spirit ){
		if (heroClass != HeroClass.KNIGHT || isHd()){
			return sheet;
		}
		String stem = sheet.substring( 0, sheet.length() - 4 );
		if (!shield) stem += "_noshield";
		if (spirit) stem += "_spirit";
		return stem + ".png";
	}
}

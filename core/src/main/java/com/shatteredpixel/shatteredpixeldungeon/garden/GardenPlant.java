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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GardenScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 花园可种植的植物种类。
 * <p>
 * 目前只做框架：每种只给出「种子贴图 + 基础成长时长（真实分钟）」；
 * 成熟后的产出（收获什么、有什么用）尚未定义，等后续需求再补。
 * <p>
 * 新增一种植物 = 在这里加一行 + 在 scenes.properties / scenes_zh.properties
 * 补一条 scenes.gardenscene.plant_&lt;id&gt; 文案，其余代码不用动。
 */
public enum GardenPlant {

	//注意：id 进存档，SUNGRASS 的 "sugrass" 是历史拼写，改名会让旧档的植物失效
	//数字是原版植物贴图在地图上的列号（TerrainFeaturesTilemap 用的 Plant.image），和
	//原版 plants/*.java 里写的 image 一一对应——成熟地块直接复用它当植物模型
	//末列是原版植物类简名（plants.Sungrass 这种），用来反查、以及拼种子类全名
	//阳春草：75 分钟 / 售价 50 / 收成 70——三档都要自个儿标（手册「花园·种子一览」同口径）
	SUNGRASS     ( "sugrass",      ItemSpriteSheet.SEED_SUNGRASS,     75,  3, "Sungrass",   70,  50 ),
	FIREBLOOM    ( "firebloom",    ItemSpriteSheet.SEED_FIREBLOOM,    90,  1, "Firebloom" ),
	ICECAP       ( "icecap",       ItemSpriteSheet.SEED_ICECAP,      120,  4, "Icecap" ),
	//这三种是「获得传说天赋的种子」：成长时长翻倍、卖价另标（见 ctor 注释）
	EARTHROOT    ( "earthroot",    ItemSpriteSheet.SEED_EARTHROOT,   360,  8, "Earthroot",  180, 108 ),
	MAGEROYAL    ( "mageroyal",    ItemSpriteSheet.SEED_MAGEROYAL,    50,  7, "Mageroyal" ),
	SWIFTTHISTLE ( "swiftthistle", ItemSpriteSheet.SEED_SWIFTTHISTLE, 70,  2, "Swiftthistle" ),
	FADELEAF     ( "fadeleaf",     ItemSpriteSheet.SEED_FADELEAF,     80, 10, "Fadeleaf" ),
	BLINDWEED    ( "blindweed",    ItemSpriteSheet.SEED_BLINDWEED,   100, 11, "Blindweed" ),
	STORMVINE    ( "stormvine",    ItemSpriteSheet.SEED_STORMVINE,   110,  5, "Stormvine" ),
	SORROWMOSS   ( "sorrowmoss",   ItemSpriteSheet.SEED_SORROWMOSS,  280,  6, "Sorrowmoss", 160, 104 ),
	STARFLOWER   ( "starflower",   ItemSpriteSheet.SEED_STARFLOWER,  400,  9, "Starflower", 300, 220 ),
	ROTBERRY     ( "rotberry",     ItemSpriteSheet.SEED_ROTBERRY,    240,  0, "Rotberry" ),

	//花园独占三种（2026-10-08，仅花园、不参与地牢；plantClass=null → 不可「带进下一局」）
	//黄金草：复用黄金莲（sprites/lotus.png）模型，plantImage=-1 作为标记；成熟后被动 +2 营地金币/小时
	GOLDGRASS    ( "goldgrass",    ItemSpriteSheet.SEED_GOLDGRASS,   480, -1, null, 1500, 1300, 2 ),
	//露水草：复用结露草模型（terrain_features 第 8 行 col13）；「采摘」额外 +8 露水
	//收成只有 80（2026-10-08 改，原 400）：这两株的价值在「采摘」上，不靠换成金币赚钱
	DEWGRASS     ( "dewgrass",     ItemSpriteSheet.SEED_DEWGRASS,     60, 13, null, 80, 240 ),
	//种子草：复用种子荚模型（terrain_features 第 8 行 col14）；「采摘」额外 +2 随机种子
	SEEDGRASS    ( "seedgrass",    ItemSpriteSheet.SEED_SEEDGRASS,    60, 14, null, 80, 240 ),
	//精灵之树（2026-10-29）：5 天成熟；成熟后每天随机解锁 1 个超*超级饰品
	ELFTREE      ( "elftree",      ItemSpriteSheet.SEED_GOLDGRASS,  7200, -1, null, 0, 0 ),
	//黄金莲种：由精灵首领赠予；成熟后作为普通花园作物收获
	GOLDENLOTUS  ( "goldenlotus",  ItemSpriteSheet.SEED_DEWGRASS,    120, 13, null, 200, 120 );

	/** 收获对话框第二个按钮类型：领悟（现有逻辑） */
	public static final int PICK_WEAPON = 0;
	/** 采摘：露水草 → 额外 +8 露水 */
	public static final int PICK_DEW = 1;
	/** 采摘：种子草 → 额外 +2 随机种子 */
	public static final int PICK_SEEDS = 2;

	/** 持久化 id（进存档，改名会导致旧档失效） */
	public final String id;
	/** 种子图标（ItemSpriteSheet 索引，即原版种子贴图） */
	public final int seedSprite;
	/** 未浇水时的完全成熟时长（真实时间，分钟） */
	public final int growthMinutes;
	/** 长成的植物模型在 terrain_features.png 第 8 行里的列号 */
	public final int plantImage;
	/** 原版植物类的简名（{@code plants.Sungrass} → "Sungrass"） */
	public final String plantClass;
	/** 收获折算的营地金币；默认 = 生长分钟数，个别植物另标（成长时长和卖价解耦） */
	public final int goldValue;
	/** 商店售价；-1 表示仍按金币的 60% 推 */
	private final int priceValue;
	/** 成熟后每小时被动产出的营地金币（黄金草 2；其余 0） */
	public final int passiveGoldPerHour;

	GardenPlant( String id, int seedSprite, int growthMinutes, int plantImage, String plantClass ){
		this( id, seedSprite, growthMinutes, plantImage, plantClass, growthMinutes, -1, 0 );
	}

	/**
	 * 自行标价版：{@code goldValue} 覆盖「收获 = 生长分钟」的默认；
	 * {@code priceValue} 给 -1 表示商店售价仍按金币 60% 推。
	 * <p>
	 * 需要它是因为「获得传说天赋的种子」成长时长翻倍、但金币只加固定值——
	 * 时长和卖价一旦要各自独立，就不能再让 gold() 直接等于 growthMinutes。
	 */
	GardenPlant( String id, int seedSprite, int growthMinutes, int plantImage, String plantClass,
	             int goldValue, int priceValue ){
		this( id, seedSprite, growthMinutes, plantImage, plantClass, goldValue, priceValue, 0 );
	}

	GardenPlant( String id, int seedSprite, int growthMinutes, int plantImage, String plantClass,
	             int goldValue, int priceValue, int passiveGoldPerHour ){
		this.id = id;
		this.seedSprite = seedSprite;
		this.growthMinutes = growthMinutes;
		this.plantImage = plantImage;
		this.plantClass = plantClass;
		this.goldValue = goldValue;
		this.priceValue = priceValue;
		this.passiveGoldPerHour = passiveGoldPerHour;
	}

	/** 收获对话框第二个按钮类型（见 {@link #PICK_WEAPON}/{@link #PICK_DEW}/{@link #PICK_SEEDS}） */
	public int pickKind(){
		switch (this){
			case DEWGRASS:  return PICK_DEW;
			case SEEDGRASS: return PICK_SEEDS;
			default:        return PICK_WEAPON;
		}
	}

	/** 花园独占种子（不参与地牢，「带进下一局」不可用） */
	public boolean gardenOnly(){
		return plantClass == null;
	}

	/**
	 * 品质档：0 普通 / 1 精品 / 2 高级（只用于显示名字的颜色，不参与任何数值）。
	 * <p>
	 * 口径（2026-10-08 定）：高级 = 花园独占三种 + 三种传说天赋种（星辰花 / 地根草 / 悲恸苔）；
	 * 精品 = 有独特机制或成长最久的（腐浆果领悟必给道具、风暴藤管雨天、寒冰帽 120 分钟最长）；
	 * 其余普通。
	 */
	public int tier(){
		switch (this){
			case GOLDGRASS: case DEWGRASS: case SEEDGRASS:
			case STARFLOWER: case EARTHROOT: case SORROWMOSS:
				return 2;
			case ROTBERRY: case STORMVINE: case ICECAP:
				return 1;
			default:
				return 0;
		}
	}

	/** 本地化名字（复用 GardenScene 的文案文件） */
	public String displayName(){
		return Messages.get( GardenScene.class, "plant_" + id );
	}

	/** 基础成熟时长（毫秒） */
	public long growthMillis(){
		return growthMinutes * 60_000L;
	}

	/** 收获折算的营地金币（默认 = 生长分钟数，标了价的按标价） */
	public int gold(){
		return goldValue;
	}

	/**
	 * 商店里的种子售价：默认是收获金币的 60%（下限 5），标了价的按标价。
	 * <p>
	 * 收获仍按 {@link #gold()} 结算，差价就是种一株的净收益；短周期长得快、
	 * 长周期单株赚得多，按分钟折算后净收益率一致，没有「唯一最优解」。
	 */
	public int seedPrice(){
		return (priceValue >= 0) ? priceValue : Math.max( 5, (int)Math.round( goldValue * 0.6 ) );
	}

	/**
	 * 这种种子「领悟」时抽传说天赋的概率：{@code [普通, 稀有]}，剩下的份额就是轮空。
	 * <p>
	 * 返回 {@code null} = 它不是天赋种子，走原来的武器领悟。
	 * 三张表刻意不一样：星辰花均衡且稀有最高、地根草最容易出货但基本只出普通、
	 * 悲恸苔两头都低（它给的是别的补偿）。
	 */
	public float[] talentChance(){
		switch (this){
			case STARFLOWER: return new float[]{ 0.40f, 0.30f };
			case EARTHROOT:  return new float[]{ 0.70f, 0.10f };
			case SORROWMOSS: return new float[]{ 0.20f, 0.05f };
			default:         return null;
		}
	}

	/**
	 * 商店每天最多卖几颗这种种子（本地 0 点换日，口径同 {@link GardenData#today()}）。
	 * <p>
	 * 默认 8 颗；星辰花最稀（一天 2 颗）、地根草次之（4 颗）——
	 * 悲恸苔虽然是天赋种子，但出率本来就低，不额外再压额度。
	 */
	public int buyLimit(){
		switch (this){
			case STARFLOWER: return 2;
			case EARTHROOT:  return 4;
			case GOLDGRASS:  return 1;   //黄金草：每天 1 颗（高价值、被动产金币）
			default:         return 8;
		}
	}

	/**
	 * 种子类的全限定名（{@code ...plants.Sungrass$Seed}）。
	 * <p>
	 * 带进下一局时作为待交付清单的键：种子是嵌套类，12 个植物的种子 {@code getSimpleName()}
	 * 全都叫 "Seed"，唯一简名会撞车，所以这里给全名，由交付端按全名兜底解析。
	 * <p>
	 * 花园独占种（黄金草/露水草/种子草）没有地牢对应种子，返回 {@code null}，
	 * 调用方据此隐藏「带进下一局」选项。
	 */
	public String seedClassName(){
		if (plantClass == null){
			return null;
		}
		return "com.shatteredpixel.shatteredpixeldungeon.plants." + plantClass + "$Seed";
	}

	/** 按持久化 id 反查；未知 id 返回 null（旧档 / 脏数据安全） */
	public static GardenPlant byId( String id ){
		if (id == null){
			return null;
		}
		for (GardenPlant p : values()){
			if (p.id.equals( id )){
				return p;
			}
		}
		return null;
	}

	/**
	 * 按地牢里的植物类简名反查（{@code plants.Sungrass} → SUNGRASS）。
	 * 名字对不上（以后加了新植物但花园没登记）返回 null，调用方跳过就行。
	 */
	public static GardenPlant byClassName( String simpleName ){
		if (simpleName == null){
			return null;
		}
		for (GardenPlant p : values()){
			//花园独占种（黄金草 / 露水草 / 种子草）的 plantClass 是 null，必须先判空：
			//它们排在最末尾，「这一名字没登记过」的种子会一路走到这里，判空之前是抛 NPE
			//（通关选种界面扫背包里的洋莓果 / 露水荚 / 种子荚就会踩到）
			if (p.plantClass != null && p.plantClass.equals( simpleName )){
				return p;
			}
		}
		return null;
	}
}

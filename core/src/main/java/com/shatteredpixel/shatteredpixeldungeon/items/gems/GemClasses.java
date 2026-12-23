package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.HashMap;
import java.util.LinkedHashMap;

public final class GemClasses {

	private GemClasses() {}

	@SuppressWarnings("unchecked")
	public static final Class<? extends Gem>[] NORMAL = new Class[]{
			NormalGems.EmeraldGem.class,
			NormalGems.RubyGem.class,
			NormalGems.SapphireGem.class,
			NormalGems.TopazGem.class,
			NormalGems.AmethystGem.class,
			NormalGems.WhiteGem.class,
			NormalGems.OrangeGem.class,
			NormalGems.WaterGem.class,
			NormalGems.WindGem.class,
			NormalGems.FireGem.class,
			NormalGems.PoisonGem.class,
			NormalGems.GoldGem.class,
			NormalGems.WoodGem.class,
			NormalGems.EarthGem.class,
			NormalGems.BloodGem.class,
			NormalGems.JadeGem.class,
			NormalGems.PureGoldGem.class,
			NormalGems.ChargeCrystalGem.class,
			NormalGems.HerbCrystalGem.class,
			NormalGems.CalmCrystalGem.class
	};

	@SuppressWarnings("unchecked")
	public static final Class<? extends Gem>[] HIGH = new Class[]{
			HighGems.PrismGem.class,
			HighGems.JingweiGem.class,
			HighGems.WoundGem.class,
			HighGems.WitherGem.class,
			HighGems.BookshelfGem.class,
			HighGems.SupremeCrystalGem.class
	};

	@SuppressWarnings("unchecked")
	public static final Class<? extends Gem>[] ULTIMATE = new Class[]{
			HighGems.RainbowGem.class
	};

	@SuppressWarnings("unchecked")
	public static final Class<? extends Gem>[] DROP_POOL = new Class[]{
			NormalGems.EmeraldGem.class,
			NormalGems.RubyGem.class,
			NormalGems.SapphireGem.class,
			NormalGems.TopazGem.class,
			NormalGems.AmethystGem.class,
			NormalGems.WhiteGem.class,
			NormalGems.OrangeGem.class,
			NormalGems.WaterGem.class,
			NormalGems.WindGem.class,
			NormalGems.FireGem.class,
			NormalGems.PoisonGem.class,
			NormalGems.GoldGem.class,
			NormalGems.WoodGem.class,
			NormalGems.EarthGem.class,
			NormalGems.BloodGem.class,
			NormalGems.JadeGem.class,
			NormalGems.PureGoldGem.class,
			NormalGems.ChargeCrystalGem.class,
			NormalGems.HerbCrystalGem.class,
			NormalGems.CalmCrystalGem.class,
			HighGems.PrismGem.class,
			HighGems.JingweiGem.class,
			HighGems.WoundGem.class,
			HighGems.WitherGem.class,
			HighGems.BookshelfGem.class,
			HighGems.SupremeCrystalGem.class
	};

	@SuppressWarnings("unchecked")
	public static final Class<? extends Gem>[] ALL = new Class[]{
			NormalGems.EmeraldGem.class,
			NormalGems.RubyGem.class,
			NormalGems.SapphireGem.class,
			NormalGems.TopazGem.class,
			NormalGems.AmethystGem.class,
			NormalGems.WhiteGem.class,
			NormalGems.OrangeGem.class,
			NormalGems.WaterGem.class,
			NormalGems.WindGem.class,
			NormalGems.FireGem.class,
			NormalGems.PoisonGem.class,
			NormalGems.GoldGem.class,
			NormalGems.WoodGem.class,
			NormalGems.EarthGem.class,
			NormalGems.BloodGem.class,
			NormalGems.JadeGem.class,
			NormalGems.PureGoldGem.class,
			NormalGems.ChargeCrystalGem.class,
			NormalGems.HerbCrystalGem.class,
			NormalGems.CalmCrystalGem.class,
			HighGems.PrismGem.class,
			HighGems.JingweiGem.class,
			HighGems.WoundGem.class,
			HighGems.WitherGem.class,
			HighGems.BookshelfGem.class,
			HighGems.SupremeCrystalGem.class,
			HighGems.RainbowGem.class
	};

	public static final LinkedHashMap<String, Integer> APPEARANCE_MAP = new LinkedHashMap<String, Integer>() {
		{
			put("gem_app_0",  ItemSpriteSheet.GEM_EMERALD);
			put("gem_app_1",  ItemSpriteSheet.GEM_RUBY);
			put("gem_app_2",  ItemSpriteSheet.GEM_SAPPHIRE);
			put("gem_app_3",  ItemSpriteSheet.GEM_TOPAZ);
			put("gem_app_4",  ItemSpriteSheet.GEM_AMETHYST);
			put("gem_app_5",  ItemSpriteSheet.GEM_WHITE);
			put("gem_app_6",  ItemSpriteSheet.GEM_ORANGE);
			put("gem_app_7",  ItemSpriteSheet.GEM_WATER);
			put("gem_app_8",  ItemSpriteSheet.GEM_WIND);
			put("gem_app_9",  ItemSpriteSheet.GEM_FIRE);
			put("gem_app_10", ItemSpriteSheet.GEM_POISON);
			put("gem_app_11", ItemSpriteSheet.GEM_GOLD);
			put("gem_app_12", ItemSpriteSheet.GEM_WOOD);
			put("gem_app_13", ItemSpriteSheet.GEM_EARTH);
			put("gem_app_14", ItemSpriteSheet.GEM_BLOOD);
			put("gem_app_15", ItemSpriteSheet.GEM_JADE);
			put("gem_app_16", ItemSpriteSheet.GEM_PURE_GOLD);
			put("gem_app_17", ItemSpriteSheet.GEM_CHARGE_CRYSTAL);
			put("gem_app_18", ItemSpriteSheet.GEM_HERB_CRYSTAL);
			put("gem_app_19", ItemSpriteSheet.GEM_CALM_CRYSTAL);
			put("gem_app_20", ItemSpriteSheet.GEM_PRISM);
			put("gem_app_21", ItemSpriteSheet.GEM_JINGWEI);
			put("gem_app_22", ItemSpriteSheet.GEM_WOUND);
			put("gem_app_23", ItemSpriteSheet.GEM_WITHER);
			put("gem_app_24", ItemSpriteSheet.GEM_BOOKSHELF);
			put("gem_app_25", ItemSpriteSheet.GEM_SUPREME_CRYSTAL);
			put("gem_app_26", ItemSpriteSheet.GEM_RAINBOW);
		}
	};

	private static final HashMap<String, Class<? extends Gem>> KEY_TO_CLASS = new HashMap<>();
	private static final HashMap<Class<? extends Gem>, Integer> CLASS_TO_SPRITE = new HashMap<>();
	private static final HashMap<String, Integer> KEY_TO_SPRITE = new HashMap<>();
	private static final HashMap<String, String> FALLBACK_NAMES = new HashMap<>();
	private static final HashMap<String, String> FALLBACK_DESCS = new HashMap<>();
	private static final HashMap<String, String> APPEARANCE_NAMES = new HashMap<>();

	static {
		register("emerald",         NormalGems.EmeraldGem.class,       ItemSpriteSheet.GEM_EMERALD,        "绿宝石",   "蕴含生机的翠绿宝石，镶嵌后提升生命上限，并具有较高售价。");
		register("ruby",            NormalGems.RubyGem.class,          ItemSpriteSheet.GEM_RUBY,           "红宝石",   "炽烈耀眼的赤红宝石，镶嵌后提升攻击伤害。");
		register("sapphire",        NormalGems.SapphireGem.class,      ItemSpriteSheet.GEM_SAPPHIRE,       "蓝宝石",   "澄澈宁静的湛蓝宝石，镶嵌后缩短主动技能与神器充能冷却。");
		register("topaz",           NormalGems.TopazGem.class,         ItemSpriteSheet.GEM_TOPAZ,          "黄宝石",   "厚重温润的琥珀黄石，镶嵌后提升防御力。");
		register("amethyst",        NormalGems.AmethystGem.class,      ItemSpriteSheet.GEM_AMETHYST,       "紫宝石",   "流转微光的幽紫宝石，镶嵌后提升魔法伤害。");
		register("white",           NormalGems.WhiteGem.class,         ItemSpriteSheet.GEM_WHITE,          "白宝石",   "纯净无瑕的雪白宝石，镶嵌后强化徒手攻击、吸血与暴击。");
		register("orange",          NormalGems.OrangeGem.class,        ItemSpriteSheet.GEM_ORANGE,         "橙宝石",   "如朝霞般明亮的橙色宝石，提升高阶装备掉落概率。");
		register("water",           NormalGems.WaterGem.class,         ItemSpriteSheet.GEM_WATER,          "水宝石",   "凝聚清泉之力的蓝色宝石，在水面受重创时蒸发水流抵消伤害。");
		register("wind",            NormalGems.WindGem.class,          ItemSpriteSheet.GEM_WIND,           "风宝石",   "轻盈灵动的翠风宝石，主动释放旋风卷飞可见目标。");
		register("fire",            NormalGems.FireGem.class,          ItemSpriteSheet.GEM_FIRE,           "火宝石",   "燃着余烬的炎晶宝石，将部分武器伤害转化为火焰伤害。");
		register("poison",          NormalGems.PoisonGem.class,        ItemSpriteSheet.GEM_POISON,         "毒宝石",   "渗出幽雾的毒晶宝石，将部分武器伤害转化为剧毒伤害。");
		register("gold",            NormalGems.GoldGem.class,          ItemSpriteSheet.GEM_GOLD,           "金宝石",   "闪烁财富光泽的金晶，击杀敌人有概率额外掉落金币。");
		register("wood",            NormalGems.WoodGem.class,          ItemSpriteSheet.GEM_WOOD,           "木宝石",   "散发草木芬芳的灵晶，进入新楼层时永久强化召唤物生命。");
		register("earth",           NormalGems.EarthGem.class,         ItemSpriteSheet.GEM_EARTH,          "土宝石",   "承载大地厚德的岩晶，在地面凝聚浮石抵御或反击远程伤害。");
		register("blood",           NormalGems.BloodGem.class,         ItemSpriteSheet.GEM_BLOOD,          "血色宝石", "宛如凝固鲜血的暗红宝石，提供吸血效果。");
		register("jade",            NormalGems.JadeGem.class,          ItemSpriteSheet.GEM_JADE,           "翡翠宝石", "不可升级。可直接消耗使用，或镶嵌后作为主动技能释放，驻足调息缓慢回复生命。");
		register("pure_gold",       NormalGems.PureGoldGem.class,      ItemSpriteSheet.GEM_PURE_GOLD,      "24k纯金",  "不可升级，且不会受诅咒反噬。携其逃离地牢时额外获得1000营地金币。");
		register("charge_crystal",  NormalGems.ChargeCrystalGem.class, ItemSpriteSheet.GEM_CHARGE_CRYSTAL, "蓄能水晶", "造成伤害或抵挡伤害时积蓄能量，满层后获得急速并回复已损失生命。");
		register("herb_crystal",    NormalGems.HerbCrystalGem.class,   ItemSpriteSheet.GEM_HERB_CRYSTAL,   "蕴药水晶", "唯一生效。饮用药水后短时间内强化下一次魔法伤害或召唤物强度。");
		register("calm_crystal",    NormalGems.CalmCrystalGem.class,   ItemSpriteSheet.GEM_CALM_CRYSTAL,   "冷静水晶", "加快技能武器冷却回复，或为无技能武器提供闪避率。");
		register("prism",           HighGems.PrismGem.class,           ItemSpriteSheet.GEM_PRISM,          "棱镜宝石", "高阶宝石。主动释放彩虹光束，对可见敌人造成三段随机元素伤害。");
		register("jingwei",         HighGems.JingweiGem.class,         ItemSpriteSheet.GEM_JINGWEI,        "精卫宝石", "高阶宝石。召唤一只不会惊醒敌人的精卫飞鸟协助探明迷雾。");
		register("wound",           HighGems.WoundGem.class,           ItemSpriteSheet.GEM_WOUND,          "重伤宝石", "高阶宝石。攻击有概率施加多层重伤，压制目标治疗能力。");
		register("wither",          HighGems.WitherGem.class,          ItemSpriteSheet.GEM_WITHER,         "枯萎宝石", "高阶宝石。目标身上每有一个负面效果，便提升对其造成的物理与魔法伤害。");
		register("bookshelf",       HighGems.BookshelfGem.class,       ItemSpriteSheet.GEM_BOOKSHELF,      "书架宝石", "高阶宝石。焚毁书架时有概率额外掉落一张随机卷轴。");
		register("supreme_crystal", HighGems.SupremeCrystalGem.class,  ItemSpriteSheet.GEM_SUPREME_CRYSTAL,"至臻水晶", "高阶宝石。可直接消耗使用，或镶嵌后作为主动技能展开反弹一切伤害的巨大晶壁。");
		register("rainbow",         HighGems.RainbowGem.class,         ItemSpriteSheet.GEM_RAINBOW,        "彩虹宝石", "终极宝石。汇聚全部普通宝石的被动效果，满级时更可激活全部三级追加效果。");

		String[] labels = {
				"翠纹原石", "赤辉原石", "湛影原石", "琥珀原石", "幽紫原石",
				"霜白原石", "绯橙原石", "涟漪原石", "青风原石", "余烬原石",
				"碧雾原石", "鎏金原石", "苔木原石", "磐岩原石", "绛血原石",
				"温玉原石", "耀金原石", "蓄光晶簇", "药韵晶簇", "静心晶簇",
				"流彩棱晶", "羽纹灵石", "裂痕暗晶", "灰烬枯晶", "卷纹书石",
				"穹光水晶", "虹霓圣晶"
		};
		for (int i = 0; i < labels.length; i++) {
			APPEARANCE_NAMES.put("gem_app_" + i, labels[i]);
		}
	}

	private static void register(String key, Class<? extends Gem> cls, int sprite, String name, String desc) {
		KEY_TO_CLASS.put(key, cls);
		CLASS_TO_SPRITE.put(cls, sprite);
		KEY_TO_SPRITE.put(key, sprite);
		FALLBACK_NAMES.put(key, name);
		FALLBACK_DESCS.put(key, desc);
	}

	public static int realSprite(Class<? extends Gem> cls) {
		Integer sprite = CLASS_TO_SPRITE.get(cls);
		return sprite != null ? sprite : ItemSpriteSheet.GEM_EMERALD;
	}

	public static int defaultSprite(String key) {
		Integer sprite = KEY_TO_SPRITE.get(key);
		return sprite != null ? sprite : ItemSpriteSheet.GEM_EMERALD;
	}

	public static Class<? extends Gem> byKey(String key) {
		return KEY_TO_CLASS.get(key);
	}

	public static boolean isNormal(Class<? extends Gem> cls) {
		for (Class<? extends Gem> c : NORMAL) {
			if (c == cls) return true;
		}
		return false;
	}

	public static boolean isHigh(Class<? extends Gem> cls) {
		for (Class<? extends Gem> c : HIGH) {
			if (c == cls) return true;
		}
		return false;
	}

	public static boolean isUltimate(Class<? extends Gem> cls) {
		for (Class<? extends Gem> c : ULTIMATE) {
			if (c == cls) return true;
		}
		return false;
	}

	public static String fallbackName(String key) {
		String s = FALLBACK_NAMES.get(key);
		return s != null ? s : "宝石";
	}

	public static String fallbackDesc(String key) {
		String s = FALLBACK_DESCS.get(key);
		return s != null ? s : "一枚蕴含魔力的宝石。";
	}

	public static String fallbackAppearanceName(String appLabel) {
		String s = APPEARANCE_NAMES.get(appLabel);
		return s != null ? s : "未鉴定的宝石";
	}
}

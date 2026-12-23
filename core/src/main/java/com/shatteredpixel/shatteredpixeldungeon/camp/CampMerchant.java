/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 营地商人业务层：商品/解锁定义（唯一事实来源）+ 购买/解锁/开局发放/掉落门控。
 * - 上栏「购买初始物品」：固定商品（每个刷新周期内每件只能买一次）；
 * - 上栏下方「随机商品栏」：至多 5 栏，每完成一局刷新一次，每栏只能买一次；
 *   第 1 栏必为符石/炸弹类，其余 4 类（饰品/1~2阶武器/食物x2/法术结晶）各占 1 栏；
 *   随机类别的具体物品在**购买时**抽定并写入待交付清单，开局进入游戏时发放。
 * - 下栏「解锁武器」：默认不进随机掉落池，永久解锁后按原掉落逻辑出现（死亡笔记）；
 * - 本类不依赖 UI，UI 侧只读 GOODS/UNLOCKS/currentSlots 与调用 buy/unlock/buySlot。
 */

package com.shatteredpixel.shatteredpixeldungeon.camp;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SkinningCleaver;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TriangularDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HomesteadGuardSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.AssistCaller;
import com.shatteredpixel.shatteredpixeldungeon.items.EmergencyCaller;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.CurseInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MagicalInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Recycle;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.TelekineticGrab;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.WildEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.ChaosSpecialStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.SpecialStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDeepSleep;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFlock;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.HurricaneWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.BoulderWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoxingGloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SoothingClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondGreatHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RattanWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.IronThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CampMerchant {

	private CampMerchant(){
		//工具类：禁止实例化
	}

	/** 上栏商品：购买后进入待交付清单，在下一局开局背包发放一次 */
	public static class Good {
		/** 物品类简名：同时作为存档键、图鉴/控制台对齐键 */
		public final String key;
		public final Class<? extends Item> cls;
		/** 营地金币价格 */
		public final int price;
		/** 单次购买获得件数 */
		public final int quantity;

		Good( String key, Class<? extends Item> cls, int price, int quantity ){
			this.key = key;
			this.cls = cls;
			this.price = price;
			this.quantity = quantity;
		}
	}

	/** 下栏解锁武器：默认不进随机掉落池，永久解锁后按原掉落逻辑出现 */
	public static class Unlock {
		/** 武器类简名（存档键） */
		public final String key;
		public final Class<?> cls;
		public final int price;
		/** 花园「领悟」解锁时的抽取权重（越大越易抽到；默认 20） */
		public final int gardenWeight;

		Unlock( String key, Class<?> cls, int price ){
			this( key, cls, price, 20 );
		}

		Unlock( String key, Class<?> cls, int price, int gardenWeight ){
			this.key = key;
			this.cls = cls;
			this.price = price;
			this.gardenWeight = gardenWeight;
		}
	}

	/** 上栏商品清单（价格由用户设定） */
	public static final ArrayList<Good> GOODS = new ArrayList<>();
	/** 下栏解锁武器清单 */
	public static final ArrayList<Unlock> UNLOCKS = new ArrayList<>();
	static {
		GOODS.add( new Good( "SmallRation",          SmallRation.class,          150, 1 ) );
		GOODS.add( new Good( "PotionOfSmallHealing", PotionOfSmallHealing.class, 200, 1 ) );
		GOODS.add( new Good( "AssistCaller",         AssistCaller.class,        1000, 1 ) );
		GOODS.add( new Good( "EmergencyCaller",      EmergencyCaller.class,     2000, 1 ) );
		GOODS.add( new Good( "SpecialStone",         SpecialStone.class,          500, 1 ) );
		GOODS.add( new Good( "ChaosSpecialStone",    ChaosSpecialStone.class,     280, 1 ) );

		UNLOCKS.add( new Unlock( "DeathNoteWand", DeathNoteWand.class, 2000 ) );
		UNLOCKS.add( new Unlock( "OstanHeavyArmor", OstanHeavyArmor.class, 500 ) );
		UNLOCKS.add( new Unlock( "MagicPlateArmor", MagicPlateArmor.class, 300 ) );
		UNLOCKS.add( new Unlock( "SmallSickle", SmallSickle.class, 200 ) );
		UNLOCKS.add( new Unlock( "MalaySword", MalaySword.class, 200 ) );
		UNLOCKS.add( new Unlock( "EnergizedWarhammer", EnergizedWarhammer.class, 700 ) );
		UNLOCKS.add( new Unlock( "IronThrowingKnife", IronThrowingKnife.class, 600 ) );
		UNLOCKS.add( new Unlock( "NinjaThrowingKnife", NinjaThrowingKnife.class, 800 ) );
		UNLOCKS.add( new Unlock( "DualHuaMoonBlade", DualHuaMoonBlade.class, 1200 ) );
		UNLOCKS.add( new Unlock( "HuashanAxe", HuashanAxe.class, 1200 ) );   //华山力斧：解锁后进5阶掉落池（权重x0.8）
		UNLOCKS.add( new Unlock( "BombFactory", BombFactory.class, 1500 ) ); //炸弹工厂：解锁后进5阶掉落池
		UNLOCKS.add( new Unlock( "DiamondGreatHammer", DiamondGreatHammer.class, 1100 ) ); //钻石巨锤：解锁后进5阶掉落池
		UNLOCKS.add( new Unlock( "TuningFork", TuningFork.class, 1500 ) ); //音叉：解锁后进4阶掉落池（权重再降50%）
		//2026-11-18 护甲与弓箭手任务：两件充能/耐久甲营地商店 1000 金币解锁
		UNLOCKS.add( new Unlock( "BlastArmor",
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class, 1000 ) ); //自爆铠甲
		UNLOCKS.add( new Unlock( "LifeCrystalArmor",
				com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class, 1000 ) ); //生命结晶甲
		//2026-11-03 六把镰刀/弯刀：锯齿强盗弯刀 1200 / 单手镰刀 1600（解锁后才进对应掉落池）
		UNLOCKS.add( new Unlock( "SawtoothBanditScimitar",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar.class, 1200 ) );
		UNLOCKS.add( new Unlock( "OneHandSickle",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle.class, 1600 ) );
		UNLOCKS.add( new Unlock( "HurricaneWand", HurricaneWand.class, 2000 ) ); //飓风法杖：营地解锁后进法杖掉落池
		UNLOCKS.add( new Unlock( "BoulderWand", BoulderWand.class, 2500 ) ); //巨石法杖：营地解锁后进法杖掉落池
		//沙漠之鹰系（2026-11-02）：营地 1000 金解锁；解锁后只出现在各自指定来源，不进常规武器池
		UNLOCKS.add( new Unlock( "FrostDesertEagle",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class, 1000 ) );
		UNLOCKS.add( new Unlock( "FlameDesertEagle",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class, 1000 ) );
	}

	/**
	 * 花园剑系武器专属解锁清单：**仅**进入花园「领悟」抽取池，不进营地商店解锁栏。
	 * 权重：塞尔达之剑 10、锯刃血剑 10、精钢砍刀 20、一把普通的剑 20、精钢剑 20。
	 */
	public static final ArrayList<Unlock> GARDEN_UNLOCKS = new ArrayList<>();
	static {
		GARDEN_UNLOCKS.add( new Unlock( "ZeldaSword",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.class, 300, 10 ) );
		GARDEN_UNLOCKS.add( new Unlock( "SawtoothBloodSword",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.class, 700, 10 ) );
		GARDEN_UNLOCKS.add( new Unlock( "FineSteelMachete",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.class, 300, 20 ) );
		GARDEN_UNLOCKS.add( new Unlock( "PlainSword",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword.class, 200, 20 ) );
		GARDEN_UNLOCKS.add( new Unlock( "FineSteelSword",
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword.class, 250, 20 ) );
		//两把鞭子：藤条鞭子 / 粘种之鞭子（低权重，较难在花园领悟抽到）
		GARDEN_UNLOCKS.add( new Unlock( "RattanWhip", RattanWhip.class, 250, 5 ) );
		GARDEN_UNLOCKS.add( new Unlock( "SeededWhip", SeededWhip.class, 300, 5 ) );
		//抚慰之爪：花园「领悟」随机抽取（不花金币；price 字段仅留档）
		GARDEN_UNLOCKS.add( new Unlock( "SoothingClaw", SoothingClaw.class, 480, 20 ) );
	}

	/** 花园「领悟」解锁候选池 = 普通解锁清单 + 花园专属清单。 */
	public static ArrayList<Unlock> gardenUnlockPool(){
		ArrayList<Unlock> all = new ArrayList<>( UNLOCKS );
		all.addAll( GARDEN_UNLOCKS );
		return all;
	}

	//*************************** 弓箭手每日任务解锁池（2026-11-18） ***************************

	/** 仅通过弓箭手任务随机解锁、不在营地商店单独售卖的护甲。 */
	public static final ArrayList<Class<?>> TASK_UNLOCKS = new ArrayList<>();
	static{
		TASK_UNLOCKS.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class );
		TASK_UNLOCKS.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class );
		TASK_UNLOCKS.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class );
		TASK_UNLOCKS.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class );
		TASK_UNLOCKS.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class );
		TASK_UNLOCKS.add(SkinningCleaver.class);
		TASK_UNLOCKS.add(TriangularDagger.class);
		TASK_UNLOCKS.add(HomesteadGuardSword.class);
		TASK_UNLOCKS.add(SerpentSpear.class);
	}

	/** 任务随机解锁候选 = 营地解锁清单 + 任务专属护甲，过滤已解锁；不含花园专属。 */
	public static ArrayList<Class<?>> lockedQuestUnlockPool(){
		ArrayList<Class<?>> pool = new ArrayList<>();
		for (Unlock u : UNLOCKS){
			if (u != null && u.cls != null && !isUnlocked( u.cls )){
				pool.add( u.cls );
			}
		}
		for (Class<?> cls : TASK_UNLOCKS){
			if (!isUnlocked( cls )){
				pool.add( cls );
			}
		}
		return pool;
	}

	/** 仅任务专属护甲中的未解锁项（家园基地星星购买用，不包含营地金币解锁清单）。 */
	public static ArrayList<Class<?>> lockedTaskUnlockPool(){
		MetaProgress.loadGlobal();
		ArrayList<Class<?>> pool = new ArrayList<>();
		for (Class<?> cls : TASK_UNLOCKS){
			if (!isUnlocked( cls )){
				pool.add( cls );
			}
		}
		return pool;
	}

	//*************************** 营地商人二期：随机商品栏 ***************************

	/** 第 1 栏：符石/炸弹类（7 选 1）的类简名 */
	public static final String[] RUNE_BOMB_KEYS = {
			"Bomb", "SmokeBomb", "Noisemaker",
			"StoneOfDeepSleep", "StoneOfAggression", "StoneOfFlock", "StoneOfClairvoyance"
	};
	/** 第 1 栏各商品价格（与 RUNE_BOMB_KEYS 一一对应） */
	public static final int[] RUNE_BOMB_PRICES = { 50, 75, 75, 75, 80, 30, 50 };

	/** 第 2~5 栏：随机类别键（4 类各占 1 栏，不重复） */
	public static final String[] RANDOM_KEYS = {
			"RANDOM_TRINKET", "RANDOM_WEAPON", "RANDOM_FOOD", "RANDOM_SPELL"
	};
	/** 第 2~5 栏各随机类别价格 */
	public static final int[] RANDOM_PRICES = { 100, 200, 230, 350 };
	/** 第 2~5 栏各随机类别件数（随机食物为 2 件） */
	public static final int[] RANDOM_QUANTITIES = { 1, 1, 2, 1 };

	/** 各职业初始专属武器：不进营地随机武器池（避免随机买到某职业的初始武器） */
	private static final Class<?>[] CLASS_STARTING_WEAPONS = {
			WornShortsword.class,   //战士
			MagesStaff.class,       //法师
			Dagger.class,           //盗贼
			Gloves.class,           //女猎手/元素精灵
			SpiritBow.class,        //女猎手灵能弓（2026-11-12 根查补漏：艺术家分支显示「大狙」）
			Rapier.class,           //决斗家
			Cudgel.class,           //牧师
			BoxingGloves.class,     //大力士
			DarkStaff.class,        //亡灵法师
			RustedDagger.class,     //狂徒
			BloodChakram.class,     //狂徒开局血滴子×3（2026-11-12 根查补漏）
			JunWangSword.class      //剑仙君王之剑（2026-11-12 根查补漏）
	};

	/** 是否为各职业的初始专属武器（公开：宝库战利品/嬗变之剑等其它随机池同源排除） */
	public static boolean isClassStartingWeapon( Class<?> cls ){
		if (cls == null){
			return false;
		}
		for (Class<?> c : CLASS_STARTING_WEAPONS){
			if (c == cls){
				return true;
			}
		}
		return false;
	}

	/**
	 * 是否为**任意职业的初始物品**（2026-11-08 玩家口径：小恶魔宝库不许出现任何职业的初始物品）。
	 * 初始武器之外还包含开局那件布甲；宝库战利品出口与嬗变武器池都按这条排除。
	 */
	public static boolean isClassStartingItem( Class<?> cls ){
		if (cls == null){
			return false;
		}
		//骑士初始专属甲（2026-11-12 根查补漏：KnightArmor 是骑士开局护甲，宝库甲池同样不得出现）
		return isClassStartingWeapon( cls )
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightArmor.class;
	}

	/** 固定（非随机类别）物品的类简名 → 类：符石/炸弹类 */
	private static final LinkedHashMap<String, Class<? extends Item>> KEY_CLASS = new LinkedHashMap<>();
	static {
		KEY_CLASS.put( "Bomb",                  Bomb.class );
		KEY_CLASS.put( "SmokeBomb",             SmokeBomb.class );
		KEY_CLASS.put( "Noisemaker",            Noisemaker.class );
		KEY_CLASS.put( "StoneOfDeepSleep",      StoneOfDeepSleep.class );
		KEY_CLASS.put( "StoneOfAggression",     StoneOfAggression.class );
		KEY_CLASS.put( "StoneOfFlock",          StoneOfFlock.class );
		KEY_CLASS.put( "StoneOfClairvoyance",   StoneOfClairvoyance.class );
	}

	/** 随机类别抽取池（显式池，避免调用 Generator 卡组产生副作用） */
	private static final ArrayList<Class<? extends Item>> TRINKET_POOL = new ArrayList<>();
	private static final ArrayList<Class<? extends Item>> WEAPON_POOL = new ArrayList<>();
	private static final ArrayList<Class<? extends Item>> FOOD_POOL = new ArrayList<>();
	private static final ArrayList<Class<? extends Item>> SPELL_POOL = new ArrayList<>();
	private static boolean poolsBuilt = false;
	private static Boolean poolsSuperEnabled = null;

	private static void addPool( ArrayList<Class<? extends Item>> pool, Class<?> cls ){
		if (cls == null){
			return;
		}
		@SuppressWarnings("unchecked")
		Class<? extends Item> c = (Class<? extends Item>)cls;
		if (!pool.contains(c)){
			pool.add(c);
		}
	}

	/** 构建随机抽取池（首次使用时构建；此时 Generator.Category 必已初始化） */
	private static void ensurePools(){
		boolean superEnabled = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled();
		if (poolsBuilt && poolsSuperEnabled != null && poolsSuperEnabled == superEnabled){
			return;
		}
		poolsBuilt = true;
		poolsSuperEnabled = superEnabled;
		TRINKET_POOL.clear();
		WEAPON_POOL.clear();
		FOOD_POOL.clear();
		SPELL_POOL.clear();

		for (Class<?> c : Generator.Category.TRINKET.classes){
			//未解锁「大道至简」的罡气护符不进营地随机饰品栏（仅成就解锁后经炼金/饰品产出途径出现）
			if (c == com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman.class
					&& !MetaProgress.isGasTalismanUnlocked()){
				continue;
			}
			//超*石巨人玩偶是进化专属：不进营地随机饰品栏（只能由原版石巨人玩偶升级套件标记 + 炼金 12 能量进化）
			if (c == com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperStoneGolemDoll.class){
				continue;
			}
			//点穴宝典：仅空手状态使用饰品催化剂时出现，不进营地随机饰品栏
			if (c == com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DianXueBook.class){
				continue;
			}
			if (c != null && Trinket.class.isAssignableFrom(c) && c != Trinket.PlaceHolder.class){
				//超级饰品总闸关闭时绝不能从营地商店漏出；开启时也只允许已解锁随机池成员。
				boolean superClass = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.isSuperClass(c);
				if (superClass && (!superEnabled
						|| !com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.isRandomlyAvailable(c))){
					continue;
				}
				addPool( TRINKET_POOL, c );
			}
		}

		for (Class<?> c : Generator.Category.WEP_T1.classes){
			//各职业初始专属武器（破旧短剑/法师之杖/匕首/镶钉手套/细剑/木棒等）不进营地随机武器池
			if (c != null && MeleeWeapon.class.isAssignableFrom(c) && !isClassStartingWeapon(c)){
				addPool( WEAPON_POOL, c );
			}
		}
		for (Class<?> c : Generator.Category.WEP_T2.classes){
			//未解锁的门控武器（小镰刀/马来剑）不进营地随机武器池，避免绕过解锁；职业初始武器同样排除
			if (c != null && MeleeWeapon.class.isAssignableFrom(c) && !isGated(c) && !isClassStartingWeapon(c)){
				addPool( WEAPON_POOL, c );
			}
		}

		addPool( FOOD_POOL, Food.class );
		addPool( FOOD_POOL, Pasty.class );
		addPool( FOOD_POOL, ChargrilledMeat.class );
		addPool( FOOD_POOL, StewedMeat.class );
		addPool( FOOD_POOL, MeatPie.class );
		addPool( FOOD_POOL, FrozenCarpaccio.class );

		addPool( SPELL_POOL, UnstableSpell.class );
		addPool( SPELL_POOL, WildEnergy.class );
		addPool( SPELL_POOL, TelekineticGrab.class );
		addPool( SPELL_POOL, PhaseShift.class );
		addPool( SPELL_POOL, Alchemize.class );
		addPool( SPELL_POOL, CurseInfusion.class );
		addPool( SPELL_POOL, MagicalInfusion.class );
		addPool( SPELL_POOL, Recycle.class );
		addPool( SPELL_POOL, ReclaimTrap.class );
		addPool( SPELL_POOL, SummonElemental.class );
		addPool( SPELL_POOL, BeaconOfReturning.class );
	}

	/** 随机类别键 → 代表类（仅用于 UI 图标/占位展示） */
	private static Class<? extends Item> representativeClass( String key ){
		ensurePools();
		switch (key){
			case "RANDOM_TRINKET":
				return TRINKET_POOL.isEmpty() ? Trinket.PlaceHolder.class : TRINKET_POOL.get(0);
			case "RANDOM_WEAPON":
				return WEAPON_POOL.isEmpty() ? null : WEAPON_POOL.get(0);
			case "RANDOM_FOOD":
				return Food.class;
			case "RANDOM_SPELL":
				return SPELL_POOL.isEmpty() ? null : SPELL_POOL.get(0);
			default:
				return null;
		}
	}

	/** 是否为随机类别键 */
	public static boolean isRandomKey( String key ){
		if (key == null){
			return false;
		}
		for (String k : RANDOM_KEYS){
			if (k.equals(key)){
				return true;
			}
		}
		return false;
	}

	/** 类别键/类简名 → 价格（未知返回 0） */
	public static int priceOfKey( String key ){
		if (key == null){
			return 0;
		}
		for (int i = 0; i < RUNE_BOMB_KEYS.length; i++){
			if (RUNE_BOMB_KEYS[i].equals(key)){
				return RUNE_BOMB_PRICES[i];
			}
		}
		for (int i = 0; i < RANDOM_KEYS.length; i++){
			if (RANDOM_KEYS[i].equals(key)){
				return RANDOM_PRICES[i];
			}
		}
		for (Good g : GOODS){
			if (g.key.equals(key)){
				return g.price;
			}
		}
		return 0;
	}

	private static String encode( String typeKey, String concrete, int quantity, boolean sold ){
		return typeKey + MetaProgress.SLOT_SEP + concrete + MetaProgress.SLOT_SEP
				+ quantity + MetaProgress.SLOT_SEP + (sold ? "1" : "0");
	}

	private static String[] decode( String entry ){
		if (entry == null){
			return null;
		}
		String[] parts = entry.split( "\\" + MetaProgress.SLOT_SEP, -1 );
		return parts.length >= 4 ? parts : null;
	}

	private static int parseInt( String s, int def ){
		try {
			return Integer.parseInt( s );
		} catch (NumberFormatException e){
			return def;
		}
	}

	/** 随机栏展示模型（UI 只读） */
	public static class Slot {
		public final String key;
		/** 固定物品的类简名；随机类别为空串（购买时才抽定） */
		public final String concrete;
		public final int quantity;
		public final int price;
		public final boolean sold;

		Slot( String key, String concrete, int quantity, int price, boolean sold ){
			this.key = key;
			this.concrete = concrete;
			this.quantity = quantity;
			this.price = price;
			this.sold = sold;
		}

		public boolean isRandom(){
			return isRandomKey( key );
		}

		/** 展示名：固定物品用实际物品名；随机类别用通用文案（如「随机饰品」） */
		public String displayName(){
			if (isRandom()){
				return Messages.get( CampScene.class, "slot_" + key.toLowerCase() );
			}
			return Messages.titleCase( sampleName() );
		}

		private String sampleName(){
			Item sample = sample();
			return sample != null ? sample.name() : key;
		}

		/** 展示用物品实例（随机类别返回代表类实例，仅用于图标） */
		public Item sample(){
			Class<? extends Item> cls = KEY_CLASS.get( concrete );
			if (cls == null){
				cls = isRandom() ? representativeClass( key ) : resolveClass( concrete );
			}
			return cls == null ? null : Reflection.newInstance( cls );
		}
	}

	/** 确保随机栏已按当前局数重掷（首次进营地/完成一局后进营地时触发，立即落盘防重复重掷） */
	public static void ensureRolled(){
		if (MetaProgress.shopRolled()){
			return;
		}

		ArrayList<String> slots = new ArrayList<>();

		//第 1 栏：符石/炸弹类（7 选 1）
		int rb = Random.Int( RUNE_BOMB_KEYS.length );
		slots.add( encode( RUNE_BOMB_KEYS[rb], RUNE_BOMB_KEYS[rb], 1, false ) );

		//第 2~5 栏：4 类各占 1 栏（顺序随机，类别不重复）
		int[] order = { 0, 1, 2, 3 };
		for (int i = order.length - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			int tmp = order[i]; order[i] = order[j]; order[j] = tmp;
		}
		for (int idx : order){
			slots.add( encode( RANDOM_KEYS[idx], "", RANDOM_QUANTITIES[idx], false ) );
		}

		MetaProgress.saveShopRoll( slots );
		MetaProgress.saveGlobal( true );
	}

	/** 当前随机栏列表（已确保重掷；含已购状态） */
	public static ArrayList<Slot> currentSlots(){
		ensureRolled();
		ArrayList<Slot> out = new ArrayList<>();
		ArrayList<String> raw = MetaProgress.shopSlots();
		for (int i = 0; i < raw.size(); i++){
			String[] parts = decode( raw.get(i) );
			if (parts == null){
				continue;
			}
			out.add( new Slot( parts[0], parts[1], Math.max( 1, parseInt( parts[2], 1 ) ),
					priceOfKey( parts[0] ), MetaProgress.isSlotSold( i ) ) );
		}
		return out;
	}

	/**
	 * 购买随机栏：扣营地金币 + 抽定具体物品（随机类别）+ 写入待交付清单 + 标记已购 + 落盘。
	 * 已购/越界/余额不足返回 false 且不扣款。
	 */
	public static boolean buySlot( int idx ){
		ensureRolled();
		ArrayList<String> raw = MetaProgress.shopSlots();
		if (idx < 0 || idx >= raw.size() || MetaProgress.isSlotSold( idx )){
			return false;
		}
		String[] parts = decode( raw.get(idx) );
		if (parts == null){
			return false;
		}

		String typeKey = parts[0];
		int price = priceOfKey( typeKey );
		int quantity = Math.max( 1, parseInt( parts[2], 1 ) );
		if (price <= 0 || !canAfford( price )){
			return false;
		}

		String deliverKey;
		if (isRandomKey( typeKey )){
			//随机类别：此时抽定具体物品，写入待交付清单（开局发放，不再重掷）
			Item rolled = rollRandom( typeKey );
			if (rolled == null){
				return false;
			}
			deliverKey = rolled.getClass().getSimpleName();
		} else {
			deliverKey = typeKey;
		}

		if (!MetaProgress.withdraw( price )){
			return false;
		}
		MetaProgress.addPendingItem( deliverKey, quantity );
		MetaProgress.markSlotSold( idx );
		MetaProgress.saveGlobal( true );
		return true;
	}

	/** 按随机类别键抽定一件具体物品（已鉴定） */
	private static Item rollRandom( String typeKey ){
		ensurePools();
		ArrayList<Class<? extends Item>> pool;
		switch (typeKey){
			case "RANDOM_TRINKET": pool = TRINKET_POOL; break;
			case "RANDOM_WEAPON":  pool = WEAPON_POOL;  break;
			case "RANDOM_FOOD":    pool = FOOD_POOL;    break;
			case "RANDOM_SPELL":   pool = SPELL_POOL;   break;
			default: return null;
		}
		if (pool.isEmpty()){
			return null;
		}
		Class<? extends Item> cls = pool.get( Random.Int( pool.size() ) );
		Item item = Reflection.newInstance( cls );
		if (item != null){
			item.identify();
		}
		return item;
	}

	/**
	 * 营地商店「可获得物品」合并池随机抽一类（2026-11-03 土堆额外掉落用）：
	 * 上栏固定商品 + 随机栏第 1 栏的符石/炸弹 + 随机栏四类的具体物品池（饰品/1~2阶武器/食物/法术结晶）。
	 * 池空返回 null。只返回类，不实例化物品。
	 */
	public static Class<? extends Item> randomShopItemClass(){
		ensurePools();
		ArrayList<Class<? extends Item>> pool = new ArrayList<>();
		for (Good g : GOODS){
			if (g.cls != null && !pool.contains( g.cls )){
				pool.add( g.cls );
			}
		}
		pool.addAll( KEY_CLASS.values() );
		pool.addAll( TRINKET_POOL );
		pool.addAll( WEAPON_POOL );
		pool.addAll( FOOD_POOL );
		pool.addAll( SPELL_POOL );
		if (pool.isEmpty()){
			return null;
		}
		return pool.get( Random.Int( pool.size() ) );
	}

	/** 类简名 → 物品类（固定商品/符石炸弹/随机抽取池） */
	private static Class<? extends Item> resolveClass( String key ){
		if (key == null || key.isEmpty()){
			return null;
		}
		Class<? extends Item> c = KEY_CLASS.get( key );
		if (c != null){
			return c;
		}
		for (Good g : GOODS){
			if (g.key.equals( key )){
				return g.cls;
			}
		}
		ensurePools();
		for (Class<? extends Item> p : TRINKET_POOL){
			if (p.getSimpleName().equals( key )){
				return p;
			}
		}
		for (Class<? extends Item> p : WEAPON_POOL){
			if (p.getSimpleName().equals( key )){
				return p;
			}
		}
		//职业初始武器已移出随机池，但旧档待交付清单可能仍有它们：保证开局发放仍能解析
		for (Class<?> p : CLASS_STARTING_WEAPONS){
			if (p.getSimpleName().equals( key )){
				@SuppressWarnings("unchecked")
				Class<? extends Item> c2 = (Class<? extends Item>)p;
				return c2;
			}
		}
		for (Class<? extends Item> p : FOOD_POOL){
			if (p.getSimpleName().equals( key )){
				return p;
			}
		}
		for (Class<? extends Item> p : SPELL_POOL){
			if (p.getSimpleName().equals( key )){
				return p;
			}
		}
		//带点的键按全限定名兜底：嵌套类没有唯一简名（各植物的 Seed 都叫 "Seed"），
		//只能用全名；花园收成的「带进下一局」走的就是这条路
		if (key.indexOf( '.' ) >= 0){
			try {
				Class<?> c3 = Class.forName( key );
				if (Item.class.isAssignableFrom( c3 )){
					@SuppressWarnings("unchecked")
					Class<? extends Item> c4 = (Class<? extends Item>)c3;
					return c4;
				}
			} catch (ClassNotFoundException e){
				return null;
			}
		}
		return null;
	}

	/** 营地金币是否足够支付该价格 */
	public static boolean canAfford( int price ){
		return MetaProgress.bankedGold() >= price;
	}

	/** 购买：扣营地金币 + 待交付清单累加 + 标记本周期已购 + 立即落盘；已购/余额不足返回 false 且不扣款 */
	public static boolean buy( Good good ){
		if (good == null || MetaProgress.isGoodSold( good.key ) || !MetaProgress.withdraw( good.price )){
			return false;
		}
		MetaProgress.addPendingItem( good.key, good.quantity );
		MetaProgress.markGoodSold( good.key );
		MetaProgress.saveGlobal( true );
		return true;
	}

	/** 解锁武器：扣营地金币 + 永久记录 + 立即落盘；已解锁/余额不足返回 false 且不扣款 */
	public static boolean unlock( Unlock unlock ){
		if (unlock == null || isUnlocked( unlock.cls )){
			return false;
		}
		if (!MetaProgress.withdraw( unlock.price )){
			return false;
		}
		MetaProgress.unlockWeapon( unlock.key );
		MetaProgress.saveGlobal( true );
		return true;
	}

	/** 指定武器是否已解锁 */
	public static boolean isUnlocked( Class<?> cls ){
		return cls != null && MetaProgress.isWeaponUnlocked( cls.getSimpleName() );
	}

	/**
	 * 该物品是否被"未解锁"门控（不参与随机掉落 roll）。
	 * 死亡笔记（WAND 池）、小镰刀/马来剑（WEP_T2 池）：未解锁时对应池临时排除它，权重定义不变。
	 */
	public static boolean isGated( Class<?> cls ){
		if (cls == null || isUnlocked( cls )){
			return false;
		}
		return cls == DeathNoteWand.class
				|| cls == SkinningCleaver.class
				|| cls == TriangularDagger.class
				|| cls == HomesteadGuardSword.class
				|| cls == SerpentSpear.class
				|| cls == HurricaneWand.class
				|| cls == BoulderWand.class
				|| cls == SmallSickle.class
				|| cls == MalaySword.class
				|| cls == OstanHeavyArmor.class
				|| cls == MagicPlateArmor.class
				//新增四件武器：未解锁不进任何掉落/嬗变/传说天赋变化池
				|| cls == RattanWhip.class
				|| cls == SeededWhip.class
				|| cls == EnergizedWarhammer.class
				|| cls == IronThrowingKnife.class
				|| cls == NinjaThrowingKnife.class
				|| cls == DualHuaMoonBlade.class
				|| cls == HuashanAxe.class
				//炸弹工厂：营地 1500 金解锁后进 5 阶掉落池
				|| cls == BombFactory.class
				//钻石巨锤（营地 1100 金解锁）/ 抚慰之爪（花园领悟抽取）解锁后才进对应掉落池
				|| cls == DiamondGreatHammer.class
				|| cls == SoothingClaw.class
				//音叉：营地 1500 金解锁后才进 4 阶掉落池 / 嬗变 / 变化池
				|| cls == TuningFork.class
				//2026-11-03：锯齿强盗弯刀 / 单手镰刀进对应掉落池前需营地解锁
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle.class
				//花园剑系武器：未解锁不进任何掉落/嬗变/传说天赋变化池
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword.class
				//沙漠之鹰系（2026-11-02）：未解锁不进任何指定掉落点
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class
				//弓箭手任务护甲（2026-11-18）：任务解锁后才进对应掉落池
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class;
	}

	/**
	 * 成就「终焉霸神」奖励：一次性解锁全部「门控物品」（{@link #isGated} 名单）。
	 * <p>
	 * 仅写 MetaProgress 永久解锁开关并立即落盘，不扣营地金币；幂等。
	 */
	public static void unlockAllGated(){
		boolean changed = false;
		Class<?>[] all = {
				DeathNoteWand.class, HurricaneWand.class, BoulderWand.class,
				SmallSickle.class, MalaySword.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor.class,
				RattanWhip.class, SeededWhip.class, EnergizedWarhammer.class,
				IronThrowingKnife.class, NinjaThrowingKnife.class, DualHuaMoonBlade.class, HuashanAxe.class,
				BombFactory.class, DiamondGreatHammer.class, SoothingClaw.class, TuningFork.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class,
				//弓箭手任务护甲（2026-11-18）
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class,
		};
		for (Class<?> cls : all){
			String name = cls.getSimpleName();
			if (!MetaProgress.isWeaponUnlocked( name )){
				MetaProgress.unlockWeapon( name );
				changed = true;
			}
		}
		if (changed){
			MetaProgress.saveGlobal( true );
		}
	}

	/**
	 * 新局开局发放：把待交付清单里的物品发放到英雄背包（已鉴定），
	 * 随后**立即清空清单并落盘**，保证购买的物品只在下一局出现一次。
	 * 清单条目为类简名（固定商品/符石炸弹/随机抽定物品），单条失败仅跳过，不阻断开局。
	 */
	public static void deliverPending( Hero hero ){
		if (hero == null){
			return;
		}
		LinkedHashMap<String,Integer> pending = MetaProgress.pendingItems();
		if (pending.isEmpty()){
			return;
		}

		for (Map.Entry<String,Integer> e : pending.entrySet()){
			String key = e.getKey();
			Integer count = e.getValue();
			if (key == null || count == null || count <= 0){
				continue;
			}
			Class<? extends Item> cls = resolveClass( key );
			if (cls == null){
				continue;
			}
			try {
				Item first = Reflection.newInstance( cls );
				if (first == null){
					continue;
				}
				if (first.stackable){
					first.identify();
					first.quantity( count );
					first.collect( hero.belongings.backpack );
				} else {
					for (int i = 0; i < count; i++){
						Item one = Reflection.newInstance( cls );
						if (one == null){
							break;
						}
						one.identify();
						one.collect( hero.belongings.backpack );
					}
				}
			} catch (Throwable t){
				com.watabou.noosa.Game.reportException( t );
			}
		}

		MetaProgress.clearPendingItems();
		MetaProgress.saveGlobal( true );
	}
}

/*
 * 虾哥地牢 · 超级饰品中央系统（2026-10-29）
 *
 * 负责：开关/局内快照、解锁池、同类唯一、随机池、原版→超级映射、怪物分类。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWalkerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardPhantom;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public final class SuperTrinketSystem {

	private SuperTrinketSystem() {}

	//*************************** 开关 ***************************

	public static boolean enabled() {
		//宝可梦模式：超级饰品整体禁用（不掉落、不生效）
		return Dungeon.superTrinketsEnabled
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
	}

	public static boolean unlocked() {
		return MetaProgress.isSuperTrinketsUnlocked();
	}

	//*************************** 解锁池 ***************************

	/** 初始核心 13 件。 */
	public static final Class<? extends SuperTrinket>[] CORE = new Class[]{
			SuperBloodBun.class,
			SuperDarkCurse.class,
			SuperBoombox.class,
			SuperLudenEcho.class,
			SuperBloodBag.class,
			SuperGreedyFork.class,
			SuperFlameHeart.class,
			SuperImmortalHeart.class,
			SuperElfStone.class,
			SuperBossChest.class,
			SuperBandage.class,
			SuperChangeTrinket.class,
			SuperAutoFeeder.class
	};

	/** 精灵之树每日随机解锁：超*3。 */
	public static final Class<? extends SuperTrinket>[] TREE = new Class[]{
			SuperEyeOfNewt.class,
			SuperVialOfBlood.class,
			SuperTrapMechanism.class
	};

	/** 仅进化获得，不参与随机/树解锁。 */
	public static final Class<? extends SuperTrinket>[] EVOLUTION_ONLY = new Class[]{
			EnmaHeart.class,
			SuperWhirlTrap.class,
			SuperStoneGolemDoll.class
	};

	/** 终焉霸神解锁。 */
	public static final Class<? extends SuperTrinket>[] LATE = new Class[]{
			DarkAmulet.class,
			CthulhuEyeTrinket.class,
			BloodShieldTrinket.class,
			BlackDragonCrystal.class
	};

	public static boolean isCore(Class<?> c) {
		return contains(CORE, c);
	}

	public static boolean isTree(Class<?> c) {
		return contains(TREE, c);
	}

	public static boolean isEvolutionOnly(Class<?> c) {
		return contains(EVOLUTION_ONLY, c);
	}

	public static boolean isLate(Class<?> c) {
		return contains(LATE, c);
	}

	private static boolean contains(Class<?>[] arr, Class<?> c) {
		if (c == null) return false;
		for (Class<?> x : arr) if (x == c) return true;
		return false;
	}

	public static boolean isSuperClass(Class<?> c) {
		return c != null && SuperTrinket.class.isAssignableFrom(c);
	}

	/** 该超级饰品是否可以进入随机池。 */
	public static boolean isRandomlyAvailable(Class<?> c) {
		if (!isSuperClass(c)) return false;
		if (isCore(c)) return true;
		if (isTree(c)) return MetaProgress.isTreeSuperTrinketUnlocked(c.getName());
		if (isLate(c)) return Badges.isUnlocked(Badges.Badge.FINAL_OVERLORD);
		return false; // 进化专属不随机
	}

	public static boolean isUnlocked(Class<?> c) {
		if (isCore(c)) return true;
		if (isTree(c)) return MetaProgress.isTreeSuperTrinketUnlocked(c.getName());
		if (isLate(c)) return Badges.isUnlocked(Badges.Badge.FINAL_OVERLORD);
		return false;
	}

	/** 精灵之树每日解锁：从未解锁的 TREE 中随机取 1 件，返回是否成功。 */
	public static Class<? extends SuperTrinket> unlockOneFromTree() {
		ArrayList<Class<? extends SuperTrinket>> locked = new ArrayList<>();
		for (Class<? extends SuperTrinket> c : TREE) {
			if (!MetaProgress.isTreeSuperTrinketUnlocked(c.getName())) locked.add(c);
		}
		if (locked.isEmpty()) return null;
		Class<? extends SuperTrinket> c = Random.element(locked);
		MetaProgress.unlockTreeSuperTrinket(c.getName());
		return c;
	}

	public static boolean treeFullyUnlocked() {
		for (Class<? extends SuperTrinket> c : TREE) {
			if (!MetaProgress.isTreeSuperTrinketUnlocked(c.getName())) return false;
		}
		return true;
	}

	public static int treeUnlockedCount() {
		int n = 0;
		for (Class<? extends SuperTrinket> c : TREE) {
			if (MetaProgress.isTreeSuperTrinketUnlocked(c.getName())) n++;
		}
		return n;
	}

	//*************************** 随机池 ***************************

	/**
	 * 超级饰品随机池：已解锁超级饰品权重 1，原版/自制饰品权重 0.5。
	 * 只返回 Class，由调用方 Reflection 实例化。
	 */
	@SuppressWarnings("unchecked")
	public static Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> randomTrinketClass() {
		ArrayList<Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item>> classes = new ArrayList<>();
		ArrayList<Float> weights = new ArrayList<>();

		for (Class<? extends SuperTrinket> c : allSuperClasses()) {
			if (enabled() && isRandomlyAvailable(c)) {
				classes.add((Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item>) c);
				weights.add(1f);
			}
		}

		for (Class<?> c : Generator.Category.TRINKET.classes) {
			if (c == null || isSuperClass(c) || c == Trinket.PlaceHolder.class) continue;
			//点穴宝典仅空手催化剂出现，不进入超级模式随机池
			if (c == DianXueBook.class) continue;
			classes.add((Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item>) c);
			weights.add(0.5f);
		}

		if (classes.isEmpty()) return null;
		float[] w = new float[weights.size()];
		for (int i = 0; i < w.length; i++) w[i] = weights.get(i);
		int idx = Random.chances(w);
		if (idx < 0) idx = 0;
		return (Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item>) classes.get(idx);
	}

	public static Class<? extends SuperTrinket>[] allSuperClasses() {
		return new Class[]{
				SuperBloodBun.class, SuperDarkCurse.class, SuperBoombox.class, SuperLudenEcho.class,
				SuperBloodBag.class, SuperGreedyFork.class, SuperFlameHeart.class, SuperImmortalHeart.class,
				SuperElfStone.class, SuperBossChest.class, SuperBandage.class, SuperChangeTrinket.class,
				SuperAutoFeeder.class, EnmaHeart.class, SuperWhirlTrap.class,
				SuperEyeOfNewt.class, SuperVialOfBlood.class, SuperTrapMechanism.class,
				DarkAmulet.class, CthulhuEyeTrinket.class, BloodShieldTrinket.class, BlackDragonCrystal.class,
				SuperStoneGolemDoll.class
		};
	}

	public static com.shatteredpixel.shatteredpixeldungeon.items.Item randomTrinket() {
		Class<? extends com.shatteredpixel.shatteredpixeldungeon.items.Item> c = randomTrinketClass();
		if (c == null) return new Trinket.PlaceHolder();
		return com.watabou.utils.Reflection.newInstance(c);
	}

	//*************************** 同类唯一 ***************************

	/**
	 * 同一超级饰品类只允许等级最高的一件生效；同等级取背包顺序第一个。
	 * @return 生效等级；没有携带返回 -1。
	 */
	public static int activeLevel(Class<? extends SuperTrinket> type) {
		if (!enabled()) return -1;
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return -1;
		int best = -1;
		boolean found = false;
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : Dungeon.hero.belongings) {
			if (!type.isInstance(it)) continue;
			if (found && best >= ((SuperTrinket) it).buffedLvl()) continue;
			// 第一次遇到同等级：它就是背包顺序第一个
			if (!found || ((SuperTrinket) it).buffedLvl() > best) {
				best = ((SuperTrinket) it).buffedLvl();
				found = true;
			}
		}
		return best;
	}

	/** 该实例是否是本类生效的那一件（最高等级 + 同等级第一个）。 */
	public static boolean isActive(SuperTrinket item) {
		//宝可梦模式：所有超级饰品均不生效
		if (!enabled()) return false;
		if (item == null || Dungeon.hero == null || Dungeon.hero.belongings == null) return false;
		int best = -1;
		SuperTrinket winner = null;
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : Dungeon.hero.belongings) {
			if (!item.getClass().isInstance(it)) continue;
			SuperTrinket st = (SuperTrinket) it;
			if (winner == null || st.buffedLvl() > best) {
				winner = st;
				best = st.buffedLvl();
			}
		}
		return winner == item;
	}

	public static boolean installed(Class<? extends SuperTrinket> type) {
		return activeLevel(type) >= 0;
	}

	//*************************** 原版 → 超级 ***************************

	public static Class<? extends SuperTrinket> superForOriginal(Class<?> original) {
		if (original == EyeOfNewt.class) return SuperEyeOfNewt.class;
		if (original == VialOfBlood.class) return SuperVialOfBlood.class;
		if (original == TrapMechanism.class) return SuperTrapMechanism.class;
		if (original == StoneGolemDoll.class) return SuperStoneGolemDoll.class;
		return null;
	}

	public static boolean canEvolve(Class<?> original) {
		return superForOriginal(original) != null;
	}

	public static final int EVOLVE_COST = 12;
	public static final int WHIRL_COST = 30;

	//*************************** 怪物分类 ***************************

	/** 机械类：免疫黑暗诅咒的恐惧。 */
	public static boolean isMachineMob(Mob m) {
		if (m == null) return false;
		return m instanceof DM100 || m instanceof DM200 || m instanceof DM300
				|| m instanceof DarkBot || m instanceof DarkWalkerBot || m instanceof DarkFlyerBot
				|| m instanceof VaultGuardRobot || m instanceof VaultGuardPhantom
				|| m instanceof RZBBoss;
	}

	/** 黑暗系列：黑暗诅咒提高出现率的目标。 */
	public static boolean isDarkMob(Mob m) {
		if (m == null) return false;
		return m instanceof DarkBot || m instanceof DarkWalkerBot || m instanceof DarkFlyerBot
				|| m instanceof DarkWarArmor || m instanceof DarkShieldArmor || m instanceof DarkOrcSquire
				|| m.getClass().getSimpleName().startsWith("Dark");
	}

	//*************************** 图标占位 ***************************


	public static int iconFor(Class<?> c) {
		if (c == SuperBloodBun.class) return ItemSpriteSheet.SUPER_BLOOD_BUN;
		if (c == SuperDarkCurse.class) return ItemSpriteSheet.SUPER_DARK_CURSE;
		if (c == SuperBoombox.class) return ItemSpriteSheet.SUPER_BOOMBOX;
		if (c == SuperLudenEcho.class) return ItemSpriteSheet.SUPER_LUDEN_ECHO;
		if (c == SuperBloodBag.class) return ItemSpriteSheet.SUPER_BLOOD_BAG;
		if (c == SuperGreedyFork.class) return ItemSpriteSheet.SUPER_GREEDY_FORK;
		if (c == SuperFlameHeart.class) return ItemSpriteSheet.SUPER_FLAME_HEART;
		if (c == SuperImmortalHeart.class) return ItemSpriteSheet.SUPER_IMMORTAL_HEART;
		if (c == SuperElfStone.class) return ItemSpriteSheet.SUPER_ELF_STONE;
		if (c == SuperBossChest.class) return ItemSpriteSheet.SUPER_BOSS_CHEST;
		if (c == SuperBandage.class) return ItemSpriteSheet.SUPER_BANDAGE;
		if (c == SuperChangeTrinket.class) return ItemSpriteSheet.SUPER_CHANGE_TRINKET;
		if (c == SuperAutoFeeder.class) return ItemSpriteSheet.SUPER_AUTO_FEEDER;
		if (c == EnmaHeart.class) return ItemSpriteSheet.SUPER_ENMA_HEART;
		if (c == SuperWhirlTrap.class) return ItemSpriteSheet.SUPER_WHIRL_TRAP;
		if (c == SuperEyeOfNewt.class) return ItemSpriteSheet.SUPER_EYE_OF_NEWT;
		if (c == SuperVialOfBlood.class) return ItemSpriteSheet.SUPER_VIAL_OF_BLOOD;
		if (c == SuperTrapMechanism.class) return ItemSpriteSheet.SUPER_TRAP_MECHANISM;
		if (c == DarkAmulet.class) return ItemSpriteSheet.DARK_AMULET;
		if (c == CthulhuEyeTrinket.class) return ItemSpriteSheet.CTHULHU_EYE_TRINKET;
		if (c == BloodShieldTrinket.class) return ItemSpriteSheet.BLOOD_SHIELD_TRINKET;
		if (c == BlackDragonCrystal.class) return ItemSpriteSheet.BLACK_DRAGON_CRYSTAL;
		if (c == SuperStoneGolemDoll.class) return ItemSpriteSheet.SUPER_STONE_GOLEM_DOLL;
		return ItemSpriteSheet.SOMETHING;
	}
}

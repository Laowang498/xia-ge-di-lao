package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorTier;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 惊天大变（观察者防守）—— 玩家背包里的「放怪」道具。
 *
 * 它不是一件真物品：不进英雄背包、不参与掉落/合成/鉴定/存档，只是玩家背包里的一格。
 * 数量无限 —— SpectatorMode.playerBag 里这几个实例永不消耗，放一次的代价是能量 + 冷却
 * （SpectatorMode.spendEnergy / SpectatorMonsterItem.cooldown）。
 *
 * 这一格在背包界面上的贴图会被换成怪物自己的模型，见 WndSpectatorBag。
 */
public class SpectatorMonsterItem extends Item {

	/** 要放的怪。 */
	public final Class<? extends Mob> mob;

	/** 放一次要几格能量。 */
	public final int cost;

	/** 第几层起能放（1 = 一开局就有）。放怪选格时会再校验一次，界面上的灰显只是提示。 */
	public final int unlockDepth;

	/**
	 * 第几层之后**退场**（不再出现在玩家背包里、也放不出）：0 = 永不退场。
	 * 用途（玩家口径 2026-10-07）：观察者第二阶段（6 层起）怪池整组换新，
	 * 第一阶段（1~5 层）的怪要退场。
	 */
	public final int retireDepth;

	/**
	 * 放置时间（回合）：放下后先亮这么多回合感叹号才现身。默认 1 = 原行为。
	 * 玩家口径 2026-10-07：僵尸狗 / 酸液僵尸 / 装甲僵尸 = 2；其余默认 1。
	 */
	public final int placeTurns;

	/** 两次投放之间的冷却，单位是英雄回合；0 = 无冷却。 */
	public final int cooldown;

	/**
	 * 放置时**额外**给这只怪的最大生命值（玩家口径 2026-10-08）：
	 * 白老鼠 +3、能量史莱姆 +6。落地时把 HT/HP 一起加上去，见 SpectatorSpawn.spawn。
	 * 0 = 不加（绝大多数怪）。
	 */
	public final int bonusHp;

	/**
	 * 品级（玩家设定 2026-10-10）：普通/优秀/精品/史诗。
	 * 目录构建时赋值（默认普通）；影响箱子的掉落难度、演出颜色与解锁体系。
	 */
	public SpectatorTier tier = SpectatorTier.COMMON;

	/**
	 * 放置数量（玩家设定 2026-10-10）：放置时总共会出现的只数。
	 * 2 = 放置时会额外在其 1 格空格处再放 1 只相同怪物（无空格则 2 回合后原样补生成，见 SpectatorSpawn）。
	 * 默认 1（只放一只）。
	 */
	public int placeCount = 1;

	/** 冷却剩余回合。每过一个英雄回合由 SpectatorMode.consumeTurn 统一递减。 */
	private int cooling = 0;

	private final String name;

	public SpectatorMonsterItem( Class<? extends Mob> mob, int cost, String name, int unlockDepth, int cooldown ) {
		this( mob, cost, name, unlockDepth, cooldown, 1, 0, 0 );
	}

	/** 完整构造：placeTurns = 放置时间（回合，≥1）；retireDepth = 退场层（0 = 永不退场）。 */
	public SpectatorMonsterItem( Class<? extends Mob> mob, int cost, String name, int unlockDepth, int cooldown,
								 int placeTurns, int retireDepth ) {
		this( mob, cost, name, unlockDepth, cooldown, placeTurns, retireDepth, 0 );
	}

	/** 完整构造 + 附加最大生命：bonusHp = 放置时额外给的最大生命值（0 = 不加）。 */
	public SpectatorMonsterItem( Class<? extends Mob> mob, int cost, String name, int unlockDepth, int cooldown,
								 int placeTurns, int retireDepth, int bonusHp ) {
		this.mob = mob;
		this.cost = cost;
		this.name = name;
		this.unlockDepth = unlockDepth;
		this.cooldown = cooldown;
		this.placeTurns = Math.max( 1, placeTurns );
		this.retireDepth = retireDepth;
		this.bonusHp = Math.max( 0, bonusHp );
		//占位图。背包界面上紧接着就被怪物模型覆盖掉，这里只要是个合法索引就行。
		image = ItemSpriteSheet.SOMETHING;
	}

	/** 这一层还能不能在背包里看到 / 放出它（已退场恒 false）。 */
	public boolean visible() {
		return retireDepth <= 0 || Dungeon.depth <= retireDepth;
	}

	/**
	 * 深拷贝一份定义相同的实例（冷却状态归零）。
	 * 配装目录里的模板是只读的，真正进玩家背包（playerBag）的是各自独立的副本，
	 * 免得共享同一个 cooling 字段（放一只就影响到目录/界面）。
	 */
	public SpectatorMonsterItem copy() {
		SpectatorMonsterItem c = new SpectatorMonsterItem( mob, cost, name, unlockDepth, cooldown, placeTurns, retireDepth, bonusHp );
		c.tier = tier;
		c.placeCount = placeCount;
		return c;
	}

	@Override
	public String name() {
		return name;
	}

	/** 这一层能不能放这只（已退场或未解锁都 false）。 */
	public boolean unlocked() {
		return visible() && Dungeon.depth >= unlockDepth;
	}

	public int cooldownLeft() {
		return cooling;
	}

	/** 放下的那一刻起算（放怪本身算一回合，紧接着的那次 consumeTurn 就会开始递减）。 */
	public void startCooldown() {
		cooling = Math.max( cooling, cooldown );
	}

	public void tickCooldown() {
		if (cooling > 0) cooling--;
	}

	/**
	 * 格子右下角的数字（借 ItemSlot 那个数量徽章的位置），按状态换含义：
	 * 没解锁 → 显示解锁层数；冷却中 → 显示剩余回合；正常 → 显示能量消耗。
	 */
	@Override
	public String status() {
		if (!unlocked()) return Integer.toString( unlockDepth );
		if (cooling > 0) return Integer.toString( cooling );
		return Integer.toString( cost );
	}

	@Override
	public String desc() {
		String s = name() + "：消耗 " + cost + " 点能量放下一只。"
				+ (placeTurns > 1
					? "落点先出感叹号，" + placeTurns + " 回合后才现身。"
					: "落点要先出感叹号，下一回合才现身。");
		if (unlockDepth > 1) s += "\n\n第 " + unlockDepth + " 层起才能放。";
		if (placeCount > 1) s += "\n\n放置数量 " + placeCount + "：落地时 1 格内的空格处会额外出现 "
				+ (placeCount - 1) + " 只；周围被占则 2 回合后原地补生成。";
		if (bonusHp > 0) s += "\n\n放置时额外获得 " + bonusHp + " 点最大生命值。";
		if (cooldown > 0) s += "\n冷却 " + cooldown + " 回合（从放下的那一刻起算）。";
		if (cooling > 0) s += "\n\n冷却中，还剩 " + cooling + " 回合。";
		return s;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}

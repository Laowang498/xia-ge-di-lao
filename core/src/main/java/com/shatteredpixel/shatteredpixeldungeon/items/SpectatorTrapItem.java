package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorTier;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 惊天大变（观察者防守）—— 玩家背包里的「放陷阱」道具。
 *
 * 和 SpectatorMonsterItem 一个模子：不是真物品，不进英雄背包、不参与掉落/鉴定/存档，
 * 只是玩家背包里的一格；实例永不消耗，代价是能量 + 冷却。
 *
 * 与放怪唯一的区别是多一个「放置时间」：先在那格亮 N 个回合的感叹号，之后陷阱才落地。
 * 以及落地时是「显型」还是「隐形」由「这 N 个回合里 AI 有没有看见那一格」决定，见 SpectatorSpawn。
 */
public class SpectatorTrapItem extends Item {

	/** 要放的陷阱。 */
	public final Class<? extends Trap> trap;

	/** 放一次要几格能量。 */
	public final int cost;

	/** 第几层起能放（1 = 一开局就有）。选格时会再校验一次，界面上的灰显只是提示。 */
	public final int unlockDepth;

	/** 两次投放之间的冷却，单位是英雄回合；0 = 无冷却。 */
	public final int cooldown;

	/**
	 * 放置时间：先亮几个回合的感叹号，之后才落地。
	 * 和放怪的 delay 是同一个刻度（放怪是 1）—— 放怪写死的「先出感叹号，下一回合出现」，
	 * 到了陷阱这儿变成了玩家可配的数字。
	 */
	public final int placeTurns;

	/**
	 * 品级（玩家设定 2026-10-10）：普通/优秀/精品/史诗。目录构建时赋值（默认普通）。
	 */
	public SpectatorTier tier = SpectatorTier.COMMON;

	/**
	 * 仅成就解锁（玩家设定 2026-10-12）：强化飞镖陷阱 / 毒镖陷阱由「陷阱大师」成就解锁。
	 * 置位的陷阱不进箱子掉落池（SpectatorDrop 跳过），解锁判断走 SpectatorUnlock 的成就开关。
	 */
	public boolean achievementOnly = false;

	/**
	 * 全层通用（玩家口径 2026-11-02）：这类陷阱不绑定单一解锁档 ——
	 * 配装界面的四个档位仓库里都会列出它，选中后从该档开始携带。
	 * {@link #unlockDepth} 仍然表示「第几层起能放」，与是否通用无关。
	 */
	public boolean generalTier = false;

	/** 链式标记（目录构建用）。 */
	public SpectatorTrapItem achievementOnly( boolean value ) {
		this.achievementOnly = value;
		return this;
	}

	/** 链式标记（目录构建用）：全层通用陷阱。 */
	public SpectatorTrapItem generalTier( boolean value ) {
		this.generalTier = value;
		return this;
	}

	/** 冷却剩余回合。每过一个英雄回合由 SpectatorMode.consumeTurn 统一递减。 */
	private int cooling = 0;

	private final String name;

	public SpectatorTrapItem( Class<? extends Trap> trap, int cost, String name,
			int unlockDepth, int placeTurns ) {
		this( trap, cost, name, unlockDepth, placeTurns, 0 );
	}

	public SpectatorTrapItem( Class<? extends Trap> trap, int cost, String name,
			int unlockDepth, int placeTurns, int cooldown ) {
		this.trap = trap;
		this.cost = cost;
		this.name = name;
		this.unlockDepth = unlockDepth;
		this.placeTurns = Math.max( 1, placeTurns );
		this.cooldown = cooldown;
		//占位图。背包界面上紧接着就被陷阱贴图覆盖掉，这里只要是个合法索引就行。
		image = ItemSpriteSheet.SOMETHING;
	}

	@Override
	public String name() {
		return name;
	}

	/** 这一层能不能放这个。 */
	public boolean unlocked() {
		return Dungeon.depth >= unlockDepth;
	}

	/** 深拷贝一份定义相同的实例（冷却归零）。理由同 SpectatorMonsterItem.copy()。 */
	public SpectatorTrapItem copy() {
		SpectatorTrapItem c = new SpectatorTrapItem( trap, cost, name, unlockDepth, placeTurns, cooldown );
		c.tier = tier;
		c.achievementOnly = achievementOnly;
		c.generalTier = generalTier;
		return c;
	}

	public int cooldownLeft() {
		return cooling;
	}

	/** 放下的那一刻起算（放陷阱本身算一回合，紧接着的那次 consumeTurn 就会开始递减）。 */
	public void startCooldown() {
		cooling = Math.max( cooling, cooldown );
	}

	public void tickCooldown() {
		if (cooling > 0) cooling--;
	}

	/** 右下角数字：没解锁 → 解锁层数；冷却中 → 剩余回合；正常 → 能量消耗。 */
	@Override
	public String status() {
		if (!unlocked()) return Integer.toString( unlockDepth );
		if (cooling > 0) return Integer.toString( cooling );
		return Integer.toString( cost );
	}

	@Override
	public String desc() {
		String s = name() + "：消耗 " + cost + " 点能量埋下一个陷阱。"
				+ "\n\n埋下后先亮 " + placeTurns + " 回合感叹号才落地；这期间 AI 没看见那一格，"
				+ "陷阱就是隐形的（AI 不会绕开，会直接踩上去）。";
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap.class) {
			s += "\n\n可反复激活：触发后陷阱不会消失，可以再次踩中再次触发。";
		}
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.BossBoostTrap.class) {
			s += "\n\n踩中后本层 BOSS 最大生命 +5；累计额外生命每满 10 点，最大攻击 +1。只能被 AI 踩中触发。";
		}
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.AntiEnergyTrap.class) {
			s += "\n\n踩中后你回 5 点能量，英雄虚弱 10 回合。只能被 AI 踩中触发。";
		}
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyGenTrap.class) {
			s += "\n\n踩中后接下来 2 场战斗里，AI 每用一次道具（药水/卷轴/食物/种子/炸弹）你回 2 点能量。"
					+ "触发时已经在战斗中，当前这场算第 1 场。";
		}
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap.class) {
			s += "\n\n踩中后发出警报，本层所有生物都会被吸引过来。";
		}
		if (trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap.class) {
			s += "\n\n落地即爆，不占格：把 3×3 范围内的水/草地变成普通地面（植物一并拔掉）。";
		}
		if (unlockDepth > 1) s += "\n\n第 " + unlockDepth + " 层起才能放。";
		if (cooldown > 0) s += "\n冷却 " + cooldown + " 回合（从埋下的那一刻起算）。";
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

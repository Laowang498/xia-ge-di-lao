/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨魔锻造师（初始房间事件 NPC）：巨魔铁匠的弟弟（同款造型+圆帽，脾气更好更绅士）。
 * - 每层初始房间 15% 概率出现（与神秘商人二选一）；第 11 层必定出现；
 * - 本局全局最多出现 3 个（含第 11 层必出的一个，见 {@link Quest}）；
 * - 选项1：500 金币升级一个物品；
 * - 选项2：升级一个物品并随机添加 2 个词条（基础价 1000；第 5~14 层 1500，第 15 层起 2000）；
 * - 选项3：选择两个戒指融合为一个融合戒指（基础价 3750；第 5~14 层 5000，第 15 层起 7500）；
 * - 选项4：100 金币重掷一个物品的某条词条数值（仅词条挑战模式，可无限使用）；
 * - 选项1/2/3 各成交一次后该项变灰不可再点（锻造师保留），其余选项照常可用；
 *   选项4（重随词条）不受影响，可无限使用。
 * - 仅在主线（branch==0）出现，支线副本（宝库/挖金矿等）不出现。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixDurabilityHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.FusionRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TrollCraftsmanSprite;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumSet;

public class TrollCraftsman extends NPC {

	{
		spriteClass = TrollCraftsmanSprite.class;

		HP = HT = 1;
		EXP = 0;

		properties.add( Property.IMMOVABLE );
		properties.add( Property.LARGE );
		//无碰撞体积：不阻挡寻路，英雄等可穿过其所在格，避免生成在通道/门口时堵路
		properties.add( Property.NO_COLLISION );

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	/** 探险手册：玩家看见巨魔锻造师时，记录到当前楼层的笔记里（成交/离开后记录仍保留）。 */
	@Override
	public Notes.Landmark landmark() {
		return Notes.Landmark.TROLL_CRAFTSMAN;
	}

	/** 服务价格（**基础价**，即深度 < 5 的价位）。分层涨价只写在 upgradeAffixCost()/fuseCost() 里，常量保持基础价。 */
	//玩家口径 2026-10-28：升级 1200、升级+加词条 2000、融合 3000（基础价），三档按 ×1.5 / ×2 等比换算。
	public static final int COST_UPGRADE = 1200;
	public static final int COST_UPGRADE_AFFIX = 2000;
	public static final int COST_FUSE = 3000;
	public static final int COST_REROLL = 100;

	/** 升级：第 5~14 层 / 第 15 层起的分层价（基础 1200 → ×1.5 = 1800 → ×2 = 2400） */
	private static final int COST_UPGRADE_MID = 1800;
	private static final int COST_UPGRADE_HIGH = 2400;
	/** 加词条：第 5~14 层 / 第 15 层起的分层价（基础 2000 → 3000 → 4000） */
	private static final int COST_UPGRADE_AFFIX_MID = 3000;
	private static final int COST_UPGRADE_AFFIX_HIGH = 4000;
	/** 融合：第 5~14 层 / 第 15 层起的分层价（基础 3000 → 4500 → 6000） */
	private static final int COST_FUSE_MID = 4500;
	private static final int COST_FUSE_HIGH = 6000;

	/** 选项1/2/3 是否已使用（用后该项变灰不可再点，随存档保存）。 */
	public boolean usedUpgrade = false;
	public boolean usedUpgradeAffix = false;
	public boolean usedFuse = false;

	//==== 实际代价（折扣卡：全部代价 5 折；所有入口统一走这里，避免漏折/写死价）====
	public static int upgradeCost() {
		//分层涨价（玩家口径 2026-10-27）：depth >= 15 → 2000；depth >= 5 → 1500；否则基础价 1000
		int base = COST_UPGRADE;
		if (Dungeon.depth >= 15){
			base = COST_UPGRADE_HIGH;
		} else if (Dungeon.depth >= 5){
			base = COST_UPGRADE_MID;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.discountCost( base );
	}
	public static int upgradeAffixCost() {
		//分层涨价（玩家口径 2026-10-23）：depth >= 15 → 2000；depth >= 5 → 1500；否则基础价 1000
		int base = COST_UPGRADE_AFFIX;
		if (Dungeon.depth >= 15){
			base = COST_UPGRADE_AFFIX_HIGH;
		} else if (Dungeon.depth >= 5){
			base = COST_UPGRADE_AFFIX_MID;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.discountCost( base );
	}
	public static int fuseCost() {
		//分层涨价（玩家口径 2026-10-27，三档 ×2.5）：depth >= 15 → 7500；depth >= 5 → 5000；否则基础价 3750
		int base = COST_FUSE;
		if (Dungeon.depth >= 15){
			base = COST_FUSE_HIGH;
		} else if (Dungeon.depth >= 5){
			base = COST_FUSE_MID;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.discountCost( base );
	}
	public static int rerollCost() {
		return com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.discountCost( COST_REROLL );
	}

	//==================== NPC 行为 =====================

	@Override
	protected boolean act() {
		if (sprite != null) sprite.turnTo( pos, Dungeon.hero.pos );
		spend( TICK );
		return true;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//NPC：不受任何伤害
	}

	@Override
	public synchronized boolean add( Buff buff ) {
		if (buff != null && buff.type == Buff.buffType.NEGATIVE) return false;
		return super.add( buff );
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (sprite != null) sprite.turnTo( pos, c.pos );
		//必须切到渲染线程开窗：窗口内含 RenderedText 文本测量，在 Actor 线程会抛
		//"Text measured from the actor thread!"——窗口既不出现，残留的全屏输入拦截器
		//还会吞掉之后所有点击（表现为整个界面点不动）。与本工程其它 NPC 保持同一写法。
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndTrollCraftsman( TrollCraftsman.this ) );
				} catch (Throwable t) {
					reportInteractFailure( t );
				}
			}
		} );
		return true;
	}

	/** 选项4 是否可用（仅词条挑战模式）。 */
	public boolean rerollAvailable() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
	}

	//==================== 服务实现 =====================

	/** 金币是否足够。 */
	public boolean canAfford( int cost ) {
		return Dungeon.gold >= cost;
	}

	public void spend( int cost ) {
		Dungeon.gold -= cost;
	}

	/** 选项1：升级一个物品（等级 +1）。 */
	public void serveUpgrade( Item item ) {
		if (item == null) return;
		item.upgrade();
		usedUpgrade = true;
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateItemLevelAquired( item );
		Item.updateQuickslot();
	}

	/** 精锻词条数：普通模式 1 条；开启词条挑战时 2 条。 */
	public static int upgradeAffixCount() {
		return Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE ) ? 2 : 1;
	}

	/** 选项2：升级一个物品，并随机添加词条（普通 1 条 / 词条挑战 2 条；与已有词条不重复）。 */
	public void serveUpgradeAffix( Item item ) {
		if (item == null) return;
		item.upgrade();
		addRandomAffixes( item, upgradeAffixCount() );
		usedUpgradeAffix = true;
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateItemLevelAquired( item );
		Item.updateQuickslot();
	}

	/** 为物品随机添加 n 条词条（复用词条挑战的池与掷点模型；可跨模式使用）。神器走神器口径（无阶数）。 */
	public static void addRandomAffixes( Item item, int n ) {
		EnumSet<Affix> pool = AffixRoller.poolFor( item );
		if (pool == null || pool.isEmpty()) return;
		boolean artifact = item instanceof Artifact;
		int tier = AffixRoller.tierOf( item );
		if (!artifact && tier <= 0) return;

		ArrayList<Affix> candidates = new ArrayList<>( pool );
		//剔除已有词条，避免重复
		if (item.hasAffixes()) {
			for (int[] a : item.affixes()) {
				Affix ex = Affix.byId( a[0] );
				if (ex != null) candidates.remove( ex );
			}
		}
		//权重/稀有/互斥统一后处理（斧类破甲×3、剑类破盾30%、投掷物穿透30%、破甲↔穿甲互斥）
		AffixRoller.prepareCandidates( item, candidates );
		//词条总数不超过当前上限（默认 5，解锁第 6 词条后为 6；法杖为普通上限-1，见 maxCountFor）
		int room = AffixRoller.maxCountFor( item ) - (item.hasAffixes() ? item.affixes().size() : 0);
		int count = Math.min( Math.min( n, room ), candidates.size() );

		for (int i = 0; i < count && !candidates.isEmpty(); i++) {
			Affix affix = candidates.remove( Random.Int( candidates.size() ) );
			//清除同 id 重复项（加权可能放入重复）并执行互斥（破甲↔穿甲）
			candidates.removeIf( a -> a == affix );
			if (affix == Affix.ARMOR_BREAK) candidates.removeIf( a -> a == Affix.ARMOR_PEN );
			if (affix == Affix.ARMOR_PEN) candidates.removeIf( a -> a == Affix.ARMOR_BREAK );
			//充能速度(17)与充能上限(32)互斥（仅法杖）：同一次加词条内也不共存
			if (AffixRoller.isWandLike( item )) {
				if (affix == Affix.CHARGE_SPEED) candidates.removeIf( a -> a == Affix.CHARGE_CAP );
				if (affix == Affix.CHARGE_CAP) candidates.removeIf( a -> a == Affix.CHARGE_SPEED );
			}
			int value = artifact ? AffixRoller.rollArtifactValue( affix ) : AffixRoller.rollValue( affix, tier );
			item.addAffix( affix.id(), value );
			//额外耐久词条（投掷物16/护甲39）：同步加耐久上限
			if (value > 0 && item instanceof AffixDurabilityHolder
					&& (affix == Affix.THROW_DURABILITY || affix == Affix.ARMOR_DURABILITY)) {
				((AffixDurabilityHolder) item).extendDurabilityByAffix( value );
			}
		}
	}

	/** 选项4：重掷某条词条的数值（保留类型）。返回是否成功（神器走神器口径；失败不扣费）。 */
	public boolean serveReroll( Item item, Affix affix ) {
		if (item == null || affix == null || !item.hasAffixes()) return false;
		//负数模式：负面词条不可被刷新
		if (item.affixValue( affix.id() ) < 0) return false;

		int newValue;
		if (item instanceof Artifact) {
			//神器：走神器口径（无阶数），与生成时一致
			newValue = AffixRoller.rollArtifactValue( affix );
		} else {
			int tier = AffixRoller.tierOf( item );
			if (tier <= 0) return false;
			newValue = AffixRoller.rollValue( affix, tier );
		}

		//重写该 id 的第一条数值（词条不会重复，故仅一条）
		//额外耐久词条（投掷物16/护甲39）：加成直接设为新值（补足或收回差值，避免"显示变小、实际仍是大值"）
		if (item instanceof AffixDurabilityHolder
				&& (affix == Affix.THROW_DURABILITY || affix == Affix.ARMOR_DURABILITY)) {
			((AffixDurabilityHolder) item).setDurabilityAffixBonus( newValue );
		}
		rewriteAffix( item, affix.id(), newValue );
		Item.updateQuickslot();
		return true;
	}

	/** 就地改写词条数值（Item 无公开 setter，用 affixes() 列表直接改）。 */
	private static void rewriteAffix( Item item, int id, int value ) {
		if (!item.hasAffixes()) return;
		for (int[] a : item.affixes()) {
			if (a[0] == id) {
				a[1] = value;
				return;
			}
		}
	}

	/** 选项3：融合两枚戒指。 */
	public FusionRing serveFuse( Ring a, Ring b ) {
		FusionRing fused = new FusionRing( a, b );
		usedFuse = true;
		return fused;
	}

	//==================== 存档 =====================

	private static final String USED1 = "used_upgrade";
	private static final String USED2 = "used_upgrade_affix";
	private static final String USED3 = "used_fuse";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USED1, usedUpgrade );
		bundle.put( USED2, usedUpgradeAffix );
		bundle.put( USED3, usedFuse );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		usedUpgrade = bundle.getBoolean( USED1 );
		usedUpgradeAffix = bundle.getBoolean( USED2 );
		usedFuse = bundle.getBoolean( USED3 );
	}

	//==================== 本局出现次数上限 ====================

	/** 本局全局最多出现 3 个巨魔锻造师（含第 11 层必出的那一个）。 */
	public static class Quest {

		private static final int MAX_SPAWNS = 3;
		private static int spawned = 0;

		/** 本局是否还能再出现一个巨魔锻造师。 */
		public static boolean canSpawn() {
			return spawned < MAX_SPAWNS;
		}

		/** 已成功放置一个，计数 +1。 */
		public static void markSpawned() {
			spawned++;
		}

		public static void reset() {
			spawned = 0;
		}

		private static final String NODE = "troll_craftsman";
		private static final String SPAWNED = "spawned";

		public static void storeInBundle( Bundle bundle ) {
			Bundle node = new Bundle();
			node.put( SPAWNED, spawned );
			bundle.put( NODE, node );
		}

		public static void restoreFromBundle( Bundle bundle ) {
			Bundle node = bundle.getBundle( NODE );
			if (!node.isNull() && node.contains( SPAWNED )) {
				spawned = node.getInt( SPAWNED );
			} else {
				//旧存档没有该节点：从 0 开始计，本局后续最多再出现 3 个
				spawned = 0;
			}
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战士军需官（WarriorQuartermaster）——破败城市 / 11~14 层随机遭遇 NPC（2026-10-15 新增）。
 *
 * 设定：
 *  - 来地牢寻找武器装备、守卫自己家园的军需官，与他的小队走散了；
 *  - 出现在：破败城市楼层 12% 概率、11~14 层 7% 概率（入口房间落位，本局全局至多 1 个）；
 *  - 模型为村民战士（WarriorVillagerSprite）；
 *  - 首次发现玩家时提示「嘿冒险者，过来一下」；
 *  - 与其交互：出售武器（正常价 150%，最多 2 件）/ 用高级装备兑换升级套件或升级卷轴；
 *  - 该单位会攻击敌人、也会被敌人攻击；350 血量；脱战后每回合回复 2 点血量；死亡掉落 300 金币。
 *
 * 阵营 ALLY：原版 Mob.chooseEnemy 的 ALLY 分支自动索敌 ENEMY；敌方单位也会自动把它当目标。
 * 玩家造成的伤害无效（与友军口径一致）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarriorVillagerSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndWarriorQuartermaster;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WarriorQuartermaster extends NPC {

	/** 出售武器上限：只能出售 2 个武器，之后描述文本变为"我现在没有钱了" */
	public static final int MAX_SOLD_WEAPONS = 2;

	/** 脱战判定半径：半径内无 ENEMY 视为脱战（每回合回血） */
	private static final int REGEN_SAFE_RADIUS = 4;
	/** 脱战每回合回血 */
	private static final int REGEN_PER_TURN = 2;

	{
		spriteClass = WarriorVillagerSprite.class;

		HP = HT = 350;
		EXP = 0;

		//同村民：标记 LARGE 避免堵住楼梯口/门缝；无碰撞体积，不阻挡英雄寻路
		properties.add( Property.LARGE );
		properties.add( Property.NO_COLLISION );

		alignment = Alignment.ALLY;
		state = PASSIVE;
	}

	/** 本实例已出售的武器件数（随存档保存） */
	private int soldWeapons = 0;
	/** 是否已用过「用高级装备兑换物品」（只能兑换一次，随存档保存） */
	private boolean usedExchange = false;
	/** 2026-10-25 魅力「谈判」是否已用过（每个军需官一次，随存档保存） */
	private boolean charmBargainUsed = false;
	/** 首次见面提示是否已播报（随存档保存，只播一次） */
	private boolean hinted = false;

	//==================== 属性 =====================

	//近战数值（用户未指定，本工程取值：可后续调整）
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 8, 18 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 22;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 18;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 2, 8 );
	}

	//==================== 探险者手册 / 图鉴 =====================

	/** 探险者手册：玩家看见军需官时记录到当前楼层笔记 */
	@Override
	public Notes.Landmark landmark() {
		return Notes.Landmark.WARRIOR_QUARTERMASTER;
	}

	//==================== 行为 =====================

	@Override
	protected boolean act() {
		//图鉴登记（本类不走 NPC.act 的默认实现，此处补上）
		if (Dungeon.level.heroFOV[pos]) {
			Bestiary.setSeen( getClass() );
		}

		//首次发现玩家：提示一次
		if (!hinted && Dungeon.level.heroFOV[pos]) {
			hinted = true;
			GLog.w( Messages.get( this, "first_meet" ) );
		}

		//脱战每回合回血
		if (HP < HT && !enemyWithin( REGEN_SAFE_RADIUS )) {
			heal( REGEN_PER_TURN );
		}

		//攻击相邻敌人（站桩不追击）
		Char foe = adjacentEnemy();
		if (foe != null) {
			enemy = foe;
			return doAttack( foe );
		}

		if (sprite != null && Dungeon.hero != null) {
			sprite.turnTo( pos, Dungeon.hero.pos );
		}
		spend( TICK );
		return true;
	}

	/** 相邻的可攻击敌人 */
	private Char adjacentEnemy() {
		for (Mob m : Dungeon.level.mobs) {
			if (m != this && m.isAlive() && m.alignment == Alignment.ENEMY
					&& Dungeon.level.adjacent( pos, m.pos )) {
				return m;
			}
		}
		return null;
	}

	/** 半径内是否有敌对单位（ENEMY 阵营） */
	private boolean enemyWithin( int radius ) {
		for (Mob m : Dungeon.level.mobs) {
			if (m != this && m.isAlive() && m.alignment == Alignment.ENEMY
					&& Dungeon.level.distance( pos, m.pos ) <= radius ) {
				return true;
			}
		}
		return false;
	}

	//==================== 玩家伤害免疫（友军口径） =====================

	//限流提示（静态，避免每次攻击刷屏）
	private static float lastWarnTime = -100f;

	@Override
	public void damage( int dmg, Object src ) {
		//玩家造成的伤害对军需官无效：英雄本体、武器附魔附加伤害、牧师法术等
		if (isPlayerCaused( src )) {
			if (Game.elapsed - lastWarnTime > 2f) {
				lastWarnTime = Game.elapsed;
				GLog.w( Messages.get( this, "friendly" ) );
			}
			return;
		}
		super.damage( dmg, src );
	}

	private static boolean isPlayerCaused( Object src ) {
		return src == Dungeon.hero
				|| src instanceof Weapon.Enchantment
				|| src instanceof ClericSpell;
	}

	//==================== 死亡掉落 =====================

	/**
	 * 死亡掉落 300 金币。
	 * 注意：ALLY 阵营单位不进入 {@code Mob.die} 的 ENEMY 分支（rollToDropLoot 在其中），
	 * 故此处直接掉落，不覆写 rollToDropLoot。
	 */
	@Override
	public void die( Object cause ) {
		if (Dungeon.level != null) {
			Dungeon.level.drop( new Gold( 300 ), pos ).sprite.drop();
		}
		super.die( cause );
	}

	//==================== 交互 =====================

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (sprite != null) sprite.turnTo( pos, c.pos );

		//必须在渲染线程开窗（窗口内含文本测量，在 Actor 线程会抛异常）
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					GameScene.show( new WndWarriorQuartermaster( WarriorQuartermaster.this ) );
				} catch (Throwable t) {
					reportInteractFailure( t );
					t.printStackTrace();
				}
			}
		} );
		return true;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//==================== 交易状态 =====================

	/** 已出售武器件数 */
	public int soldWeapons() {
		return soldWeapons;
	}

	/** 是否还能继续出售武器 */
	public boolean canSellMore() {
		return soldWeapons < MAX_SOLD_WEAPONS;
	}

	/** 记录已出售一件武器 */
	public void recordSoldWeapon() {
		soldWeapons++;
	}

	/** 是否还能兑换（「用高级装备兑换物品」只能进行一次，兑换后该项不可再用） */
	public boolean canExchange() {
		return !usedExchange;
	}

	public boolean isExchangeUsed() {
		return usedExchange;
	}

	/** 标记兑换已使用（一次之后无法再兑换） */
	public void markExchangeUsed() {
		usedExchange = true;
	}

	/** 魅力「谈判」是否还能用（每个军需官一次）。 */
	public boolean canCharmBargain() {
		return !charmBargainUsed;
	}

	public void markCharmBargainUsed() {
		charmBargainUsed = true;
	}

	/** 魅力谈判成功的奖励：1~4 阶随机近战武器（已鉴定、无诅咒、无附魔，按词条挑战正常掷词条）。 */
	public MeleeWeapon charmBargainReward() {
		//randomTierWeapon 的入参是 wepTiers 下标：0=1阶 … 3=4阶
		MeleeWeapon w = com.shatteredpixel.shatteredpixeldungeon.items.Generator
				.randomTierWeapon( Random.IntRange( 0, 3 ) );
		w.identify();
		w.cursed = false;
		w.enchant( null );
		com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix( w );
		return w;
	}

	/** 交互描述文本：已成交 2 件武器后改为"没有钱了"版本 */
	public String introText() {
		return Messages.get( this, canSellMore() ? "intro" : "intro_nomoney" );
	}

	//==================== 交易候选（背包内物品） =====================

	/** 军需官的收购价：正常售价（玩家卖给商人）的 150% */
	public static int buyPrice( Item item ) {
		return Math.round( Shopkeeper.playerSellValue( item ) * 1.5f );
	}

	/** 背包（含收纳袋，不含已装备）内可出售的武器：近战武器且有出售价 */
	public ArrayList<Item> sellableWeapons() {
		ArrayList<Item> out = new ArrayList<>();
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return out;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (it instanceof MeleeWeapon && it.value() > 0) {
					out.add( it );
				}
			}
		}
		return out;
	}

	/**
	 * 背包内可用于兑换的装备：武器和防具均适用同一条件——
	 * tier >= 4 任意等级，或 tier <= 3 且升级等级 >= 3；投掷物（MissileWeapon）不可兑换。
	 */
	public ArrayList<Item> exchangeableItems() {
		ArrayList<Item> out = new ArrayList<>();
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return out;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (exchangeEligible( it )) {
					out.add( it );
				}
			}
		}
		return out;
	}

	/** 兑换资格判定（见 exchangeableItems 注释） */
	public static boolean exchangeEligible( Item it ) {
		int tier;
		//投掷物（MissileWeapon 继承 Weapon，但不是 MeleeWeapon）与其它类别一律排除
		if (it instanceof MeleeWeapon) {
			tier = ((MeleeWeapon) it).tier;
		} else if (it instanceof Armor) {
			tier = ((Armor) it).tier;
		} else {
			return false;
		}
		return tier >= 4 || it.trueLevel() >= 3;
	}

	/**
	 * 观察者模式AI专用：**不弹窗**直接用一件装备兑换（玩家口径 2026-10-28「AI 会和军需官互动
	 * 用自己不要的武器兑换升级卷轴」）。
	 *
	 * 与 WndQuartermasterExchange.exchange 同一套结算：移出背包 → 掷奖励（20% 升级套件 /
	 * 80% 升级卷轴）→ 标记「已兑换过」。差别只有两点：
	 *   · 不进渲染线程、不开窗（自动跑局里没人点按钮，开窗就是永久卡死）；
	 *   · 奖励**不走 doPickUp** —— 它内部会 hero.spendAndNext，在 HeroAI 的决策里调 next()
	 *     会清掉 Actor 当前指针；回合由调用方自己过。
	 *
	 * 返回奖励（失败 null）。
	 */
	public Item aiExchange( Item item ) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null || item == null) return null;
		if (!canExchange() || !exchangeEligible( item )) return null;

		Bag bag = bagOf( hero, item );
		if (bag == null) return null;
		item.detach( bag );

		Item reward = Random.Float() < 0.2f
				? new com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit()
				: new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade();
		if (!reward.collect( hero.belongings.backpack )) {
			Dungeon.level.drop( reward, hero.pos ).sprite.drop();
		}

		markExchangeUsed();
		Item.updateQuickslot();

		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.EVOKE );
		GLog.p( Messages.get( com.shatteredpixel.shatteredpixeldungeon.windows.WndQuartermasterExchange.class,
				"traded", item.name(), reward.name() ) );

		return reward;
	}

	/** 物品所属的收纳容器（背包/收纳袋） */
	public static Bag bagOf( Hero hero, Item item ) {

		if (hero == null || hero.belongings == null || item == null) return null;
		for (Bag bag : hero.belongings.getBags()) {
			if (bag.items.contains( item )) return bag;
		}
		return null;
	}

	//==================== 存档 =====================

	private static final String SOLD_WEAPONS = "sold_weapons";
	private static final String USED_EXCHANGE = "used_exchange";
	private static final String CHARM_BARGAIN_USED = "charm_bargain_used";
	private static final String HINTED = "hinted";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SOLD_WEAPONS, soldWeapons );
		bundle.put( USED_EXCHANGE, usedExchange );
		bundle.put( CHARM_BARGAIN_USED, charmBargainUsed );
		bundle.put( HINTED, hinted );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		soldWeapons = bundle.getInt( SOLD_WEAPONS );
		usedExchange = bundle.getBoolean( USED_EXCHANGE );
		charmBargainUsed = bundle.contains( CHARM_BARGAIN_USED ) && bundle.getBoolean( CHARM_BARGAIN_USED );
		hinted = bundle.getBoolean( HINTED );
	}

	//=====================================================
	// 本局唯一性（仿 VillagerRefugee.Quest：静态 + 挂 Dungeon 的 QUESTS bundle）
	//=====================================================
	public static class Quest {

		private static boolean spawned;   //本局是否已放置过军需官

		/** 本局是否还可以放置（本局全局只会出现一个） */
		public static boolean canSpawn() {
			return !spawned;
		}

		/** 标记本局已放置 */
		public static void markSpawned() {
			spawned = true;
		}

		public static void reset() {
			spawned = false;
		}

		private static final String NODE = "warrior_quartermaster";
		private static final String SPAWNED = "spawned";

		public static void storeInBundle( Bundle bundle ) {
			Bundle node = new Bundle();
			node.put( SPAWNED, spawned );
			bundle.put( NODE, node );
		}

		public static void restoreFromBundle( Bundle bundle ) {
			Bundle node = bundle.getBundle( NODE );
			if (!node.isNull() && node.contains( SPAWNED )) {
				spawned = node.getBoolean( SPAWNED );
			} else {
				spawned = false;
			}
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘商人（初始房间事件 NPC）：
 * - 每层初始房间 15% 概率出现（与巨魔锻造师二选一）；第 11 层必定为巨魔锻造师；
 *   仅主线（branch==0）第 4~24 层出现（前 3 层不出现）；
 * - 四个交易选项：前三件为随机商品（以最大生命值**上限**按比例永久支付，见 MerchantBloodPact），
 *   第四项为"血换金币/卷轴"（扣当前生命，固定值）；
 * - 商品在 NPC 生成时一次性掷定并随楼层存档；
 * - 每个交易选项各自只能成交一次：成交后该项变灰不可再点，商人保留不消失、其余选项照常可用；
 * - 选项5（词条挑战模式解锁第 6 词条）无消耗，用后该项变灰；
 * - 不可被攻击、不可移动、不死亡。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MysteriousMerchantSprite;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

@SuppressWarnings({"unchecked"})
public class MysteriousMerchant extends NPC {

	{
		spriteClass = MysteriousMerchantSprite.class;

		HP = HT = 1;
		EXP = 0;

		properties.add( Property.IMMOVABLE );
		//同村民：标记 LARGE 避免堵住楼梯口/门缝
		properties.add( Property.LARGE );
		//无碰撞体积：不阻挡寻路，英雄等可穿过其所在格，避免生成在通道/门口时堵路
		properties.add( Property.NO_COLLISION );

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	/** 探险手册：玩家看见神秘商人时，记录到当前楼层的笔记里（成交/离开后记录仍保留）。 */
	@Override
	public Notes.Landmark landmark() {
		return Notes.Landmark.MYSTERIOUS_MERCHANT;
	}

	//==================== 交易列表（生成时掷定，随存档保存）====================

	/** 前三个商品（选项1~3）。 */
	public Item[] goods = new Item[3];

	/** 选项1/2/3 是否已各自成交（成交后该项变灰不可再点，随存档保存）。 */
	public boolean[] usedGoods = new boolean[3];

	/** 已成交商品的名称（成交后清空 goods 引用避免与背包重复存档，灰显时用此名称，随存档保存）。 */
	public String[] soldGoodNames = new String[3];

	/** 选项4 是否已成交（成交后变灰不可再点，随存档保存）。 */
	public boolean usedOption4 = false;

	/** 第 27 层「知晓 BOSS 词条」是否已成交（随存档保存）。 */
	public boolean usedBossAffixInfo = false;

	/** 选项4：true=扣血换金币；false=扣血换升级卷轴。 */
	public boolean option4IsGold;
	/** 选项4 换得的金币额（随楼层增加，至多 400）。 */
	public int option4GoldAmount;

	/** 生成标记（读档后不重复掷定）。 */
	private boolean stockGenerated = false;

	/** 选项1/2/3 的代价比例：以「最大生命值上限」永久按比例削减（乘算累积，实时变动）。 */
	public static final float COST1_PCT = 0.15f;
	public static final float COST2_PCT = 0.25f;
	public static final float COST3_PCT = 0.35f;
	/** 选项4 的固定扣血（当前生命值）。 */
	public static final int OPTION4_HP_GOLD   = 20;
	public static final int OPTION4_HP_SCROLL = 40;

	/** 代价文案：整数不带小数（15%），打折后带一位小数（7.5%）。 */
	public static String pctText( float pct ) {
		float p = pct * 100f;
		if (Math.abs( p - Math.round( p ) ) < 0.05f) return Math.round( p ) + "%";
		return String.format( java.util.Locale.US, "%.1f", p ) + "%";
	}

	//注意：不在构造里生成商品——读档时反射也会走无参构造，会重复掷定并消耗随机数。
	//改为首次交互时惰性生成一次，随后随存档保存。

	/** 首次交互时生成商品（只生成一次，之后从存档读取）。 */
	public void ensureStock() {
		if (!stockGenerated) generateStock();
	}

	//==================== 商品生成 =====================

	/** 生成 4 个交易选项内容（仅一次；读档后从存档恢复，不重掷）。 */
	public void generateStock() {
		if (stockGenerated) return;
		stockGenerated = true;

		//逐项容错：任一项掷定异常都不应让商人无法交互（异常时退回等价基础物品）
		goods[0] = safeRoll( 0 );
		goods[1] = safeRoll( 1 );
		goods[2] = safeRoll( 2 );

		//选项4：50% 血量换金币，50% 血量换升级卷轴
		option4IsGold = Random.Float() < 0.5f;
		option4GoldAmount = goldForDepth( Dungeon.depth );

		//传奇剑袋：成就「鉴查百剑」解锁后 10% 概率作为商品之一（代价 50% 最大生命值上限，见 WndMysteriousMerchant）
		//剑仙无法使用剑袋（自带悬浮剑），不上架
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isLegendarySwordBagUnlocked()
				&& Dungeon.hero != null
				&& !Dungeon.hero.isClassOrMeta(
						com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN)
				&& Random.Float() < 0.10f) {
			int slot = Random.Int( 3 );
			goods[slot] = new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag();
		}

		//亚托克斯之剑：解锁后 2% 概率作为商品之一上架（+0 已鉴定无诅咒，2026-11-11）
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isWeaponUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class.getSimpleName())
				&& Random.Float() < 0.02f) {
			goods[ Random.Int( 3 ) ] =
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.createForDrop();
		}

		for (Item it : goods) {
			if (it != null) it.identify( false );
		}
	}

	/** 容错掷定：异常时退回等价基础物品，保证商人始终可用。 */
	private Item safeRoll( int idx ) {
		try {
			switch (idx) {
				case 0: return rollOption1();
				case 1: return rollOption2();
				default: return rollOption3();
			}
		} catch (Throwable t) {
			t.printStackTrace();
			Item fallback;
			switch (idx) {
				case 0:  fallback = new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile(); break;
				case 1:  fallback = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword(); break;
				default: fallback = new com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor(); break;
			}
			return clean( fallback, Math.max( 1, Math.min( 3, idx + 1 ) ) );
		}
	}

	/** 选项4 金币额：200 + 20×(层-1)，至多 400。 */
	public static int goldForDepth( int depth ) {
		return Math.min( 400, 200 + 20 * Math.max( 0, depth - 1 ) );
	}

	/** 选项1：仪式匕首（亡灵法师且无）/ 2~5级魔杖（施法职业50%）/ 魔杖或戒指（0~3级）。 */
	private Item rollOption1() {
		Hero hero = Dungeon.hero;

		//亡灵法师且所有背包无仪式匕首 → 必定仪式匕首
		if (hero != null && hero.heroClass == HeroClass.NECROMANCER && !hasRitualDagger( hero )) {
			return clean( new RitualDagger(), 0 );
		}

		//法师/牧师/元素精灵：50% 出 2~5 级魔杖
		if (hero != null && isCasterClass( hero ) && Random.Float() < 0.5f) {
			Wand wand = (Wand) Reflection.newInstance( randomClass( Generator.Category.WAND.classes ) );
			return clean( wand, Random.IntRange( 2, 5 ) );
		}

		//否则：魔杖 / 戒指 各半，等级 0~3
		if (Random.Int( 2 ) == 0) {
			Wand wand = (Wand) Reflection.newInstance( randomClass( Generator.Category.WAND.classes ) );
			return clean( wand, Random.IntRange( 0, 3 ) );
		} else {
			Ring ring = (Ring) Reflection.newInstance( randomClass( Generator.Category.RING.classes ) );
			return clean( ring, Random.IntRange( 0, 3 ) );
		}
	}

	/** 选项2：4~5 阶武器/投掷物，等级 1~3，12% 附魔，必无诅咒。 */
	private Item rollOption2() {
		int tierIdx = Random.Int( 2 ) == 0 ? 3 : 4; //T4 / T5
		if (Random.Int( 2 ) == 0) {
			Item w = Generator.random( Generator.wepTiers[tierIdx] );
			return clean( w, Random.IntRange( 1, 3 ), 0.12f );
		} else {
			Generator.Category mis = tierIdx == 3 ? Generator.Category.MIS_T4 : Generator.Category.MIS_T5;
			Item m = Generator.random( mis );
			return clean( m, Random.IntRange( 1, 3 ), 0.12f );
		}
	}

	/** 选项3：4~5 阶护甲，等级 1~3，12% 刻印，必无诅咒。 */
	private Item rollOption3() {
		int tierIdx = Random.Int( 2 ) == 0 ? 3 : 4; //T4 / T5
		@SuppressWarnings("unchecked")
		Class<? extends Item> cls = (Class<? extends Item>) Generator.pickArmorClass( tierIdx );
		Item a = Reflection.newInstance( cls );
		return clean( a, Random.IntRange( 1, 3 ), 0.12f );
	}

	/** 清洗商品：去诅咒、按需附魔/刻印、设等级、已鉴定。 */
	private static Item clean( Item item, int level ) {
		return clean( item, level, 0f );
	}

	@SuppressWarnings({"unchecked"})
	private static Item clean( Item item, int level, float effectChance ) {
		if (item == null) return null;

		item.cursed = false;
		item.cursedKnown = true;

		if (item instanceof Weapon) {
			Weapon w = (Weapon) item;
			w.enchant( null );
			w.enchantHardened = false;
			if (effectChance > 0f && Random.Float() < effectChance) {
				w.enchant();
			}
		} else if (item instanceof Armor) {
			Armor a = (Armor) item;
			a.inscribe( null );
			a.glyphHardened = false;
			if (effectChance > 0f && Random.Float() < effectChance) {
				a.inscribe( Armor.Glyph.random() );
			}
		}

		item.level( Math.max( 0, level ) );
		if (item instanceof Wand) {
			Wand wand = (Wand) item;
			wand.curCharges = wand.maxCharges;
		}
		item.identify( false );

		//词条挑战：神秘商人出售的武器/护甲/投掷物同样掷词条。
		//统一收口处调用全工程标准入口：非词条挑战自动跳过；已有词条则幂等跳过（不会重复掷点）。
		AffixRoller.tryAffix( item );
		return item;
	}

	/** 随机取池中一个类。 */
	@SuppressWarnings({"unchecked"})
	private static Class<? extends Item> randomClass( Class<?>[] pool ) {
		if (pool == null || pool.length == 0) return null;
		return (Class<? extends Item>) Random.element( pool );
	}

	public static boolean isCasterClass( Hero hero ) {
		return hero != null && (hero.heroClass == HeroClass.MAGE
				|| hero.heroClass == HeroClass.CLERIC
				|| hero.heroClass == HeroClass.ELEMENTAL_ELF);
	}

	/** 所有背包（主背包+收纳袋）与装备栏中是否持有仪式匕首。 */
	public static boolean hasRitualDagger( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (it instanceof RitualDagger) return true;
			}
		}
		if (hero.belongings.weapon instanceof RitualDagger) return true;
		return hero.belongings.secondWep instanceof RitualDagger;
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

		ensureStock();

		//单窗口交互：旁白 + 交易列表同窗（旧版"旁白窗→hide 后再开交易窗"两步在 hide() 内再开窗不稳定，
		//会出现点不动/无法对话；合并为一窗后交互必然可用）。折扣红字紧随旁白/正文之后。
		//必须在渲染线程开窗：窗口内含 RenderedText 文本测量，在 Actor 线程会抛
		//"Text measured from the actor thread!"——窗口既不出现，残留的全屏输入拦截器
		//还会吞掉之后所有点击（表现为整个界面点不动）。与本工程其它 NPC 保持同一写法。
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				try {
					GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndMysteriousMerchant( MysteriousMerchant.this ) );
				} catch (Throwable t) {
					reportInteractFailure( t );
				}
			}
		} );

		return true;
	}

	//==================== 成交状态（各选项独立，成交后变灰）====================

	/** 选项1/2/3 是否已成交。 */
	public boolean isGoodUsed( int idx ) {
		return idx >= 0 && idx < usedGoods.length && usedGoods[idx];
	}

	/** 已成交商品的名称（未成交返回 null）。 */
	public String soldGoodName( int idx ) {
		return idx >= 0 && idx < soldGoodNames.length ? soldGoodNames[idx] : null;
	}

	/**
	 * 标记选项1/2/3 已成交：记下商品名并清空 goods 引用。
	 * 清空引用是为了避免成交后（商人不再消失）该物品同时存在于背包与商人存档中导致读档重复。
	 */
	public void consumeGood( int idx ) {
		if (idx < 0 || idx >= usedGoods.length) return;
		usedGoods[idx] = true;
		if (goods[idx] != null) {
			soldGoodNames[idx] = goods[idx].name();
			goods[idx] = null;
		}
	}

	/** 选项4 是否已成交。 */
	public boolean isOption4Used() {
		return usedOption4;
	}

	/** 标记选项4 已成交。 */
	public void markOption4Used() {
		usedOption4 = true;
	}

	//==================== 选项5：解锁第 6 个词条（仅词条挑战模式）====================

	/** 选项5 是否显示：仅词条挑战模式（已解锁后仍显示，只是变灰不可再点）。 */
	public boolean sixthAffixOptionVisible() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE );
	}

	/**
	 * 达克摩斯之剑（2026-10-29）：背包持有该剑时，商人额外提供一个「消除达克摩斯之剑」的免费选项。
	 * 选项不单独存档 —— 完全由「背包是否持有剑」推导。
	 */
	public boolean damoclesOptionVisible() {
		return Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword.carriedBy( Dungeon.hero ) != null;
	}

	/** 启用「百词斩」时，选项5 改为"解锁第 7 个词条"（神器第 5）；否则为"第 6 个词条"（神器第 4）。 */
	public boolean affixOptionIsSeventh() {
		return com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isHundredAffixActive();
	}

	/** 选项5 是否可点（目标词条未解锁时可点）。 */
	public boolean canUnlockSixthAffix() {
		if (!Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) {
			return false;
		}
		// 两个旧存档标记代表同一次领取，切换百词斩不能再次领取。
		return !Dungeon.affixSixthUnlocked && !Dungeon.affixSeventhUnlocked;
	}

	/**
	 * 选项5：解锁目标词条（第 6 或第 7，取决于是否启用「百词斩」），本局永久生效、不消耗任何代价。
	 * 代价：此后生成的武器/投掷物/防具词条数量上限 +1，且词条可能出现负值。
	 */
	public void unlockSixthAffix() {
		if (!canUnlockSixthAffix()) return;
		if (affixOptionIsSeventh()) {
			Dungeon.affixSeventhUnlocked = true;
		} else {
			Dungeon.affixSixthUnlocked = true;
		}
	}

	//==================== 2026-10-25 魅力：未来 BOSS 预告 ====================

	/** 魅力「告诉我未来的BOSS」是否显示：有魅力、整局未用、且当前在 15 层前。 */
	public boolean charmBossOptionVisible() {
		return com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions.hasCharm()
				&& Dungeon.depth < 15
				&& !Dungeon.charmMysteriousBossUsed;
	}

	/**
	 * 第 27 层「知晓 BOSS 词条」：仅词条挑战模式显示，无魅力也可用（20 点当前生命）；
	 * 有魅力则先判定，成功免血、失败照扣，均给情报。每个商人实例一次。
	 */
	public boolean bossAffixInfoOptionVisible() {
		return Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )
				&& Dungeon.depth == 27
				&& !usedBossAffixInfo;
	}

	/** 下一个关底 BOSS 的楼层：4→5 / 6~9→10 / 11~14→15；第 27 层→30（克苏鲁）。 */
	public static int nextBossDepth( int depth ) {
		if (depth < 5) return 5;
		if (depth < 10) return 10;
		if (depth < 15) return 15;
		return 30;
	}

	/** 下一个关底 BOSS 的实际类（雪原第 5 层为雪山大脚怪，其余主线固定）。 */
	public static Class<?> nextBossClass( int depth ) {
		int d = nextBossDepth( depth );
		if (d == 5) {
			return Dungeon.snowfieldSewers()
					? com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot.class
					: com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo.class;
		}
		if (d == 10) {
			return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu.class;
		}
		if (d == 30) {
			return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu.class;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300.class;
	}

	/** 下一个关底 BOSS 的显示名。 */
	public static String nextBossName( int depth ) {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase(
				com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
						nextBossClass( depth ), "name" ) );
	}

	/** 选项4 换得的奖励物（金币或升级卷轴）。 */
	public Item option4Reward() {
		if (option4IsGold) {
			return new com.shatteredpixel.shatteredpixeldungeon.items.Gold( option4GoldAmount );
		}
		return new ScrollOfUpgrade();
	}

	//==================== 存档 =====================

	private static final String GOODS = "goods";
	private static final String OPT4_GOLD = "opt4_gold";
	private static final String OPT4_AMOUNT = "opt4_amount";
	private static final String GENERATED = "generated";
	private static final String USED_GOODS = "used_goods";
	private static final String USED_OPT4 = "used_opt4";
	private static final String SOLD_NAMES = "sold_names";
	private static final String USED_BOSS_AFFIX_INFO = "used_boss_affix_info";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		Bundle g = new Bundle();
		for (int i = 0; i < goods.length; i++) {
			g.put( "i" + i, goods[i] );
		}
		bundle.put( GOODS, g );
		bundle.put( OPT4_GOLD, option4IsGold );
		bundle.put( OPT4_AMOUNT, option4GoldAmount );
		bundle.put( GENERATED, stockGenerated );
		Bundle ug = new Bundle();
		for (int i = 0; i < usedGoods.length; i++) {
			ug.put( "u" + i, usedGoods[i] );
		}
		bundle.put( USED_GOODS, ug );
		bundle.put( USED_OPT4, usedOption4 );
		bundle.put( USED_BOSS_AFFIX_INFO, usedBossAffixInfo );
		Bundle sn = new Bundle();
		for (int i = 0; i < soldGoodNames.length; i++) {
			sn.put( "n" + i, soldGoodNames[i] );
		}
		bundle.put( SOLD_NAMES, sn );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		Bundle g = bundle.getBundle( GOODS );
		if (!g.isNull()) {
			for (int i = 0; i < goods.length; i++) {
				goods[i] = (Item) g.get( "i" + i );
			}
		}
		option4IsGold = bundle.getBoolean( OPT4_GOLD );
		option4GoldAmount = bundle.getInt( OPT4_AMOUNT );
		stockGenerated = bundle.getBoolean( GENERATED );
		Bundle ug = bundle.getBundle( USED_GOODS );
		if (!ug.isNull()) {
			for (int i = 0; i < usedGoods.length; i++) {
				usedGoods[i] = ug.getBoolean( "u" + i );
			}
		}
		usedOption4 = bundle.getBoolean( USED_OPT4 );
		usedBossAffixInfo = bundle.getBoolean( USED_BOSS_AFFIX_INFO );
		Bundle sn = bundle.getBundle( SOLD_NAMES );
		if (!sn.isNull()) {
			for (int i = 0; i < soldGoodNames.length; i++) {
				String n = sn.getString( "n" + i );
				soldGoodNames[i] = n.isEmpty() ? null : n;
			}
		}
		//若存档里存在"未成交却缺失"的商品（异常/旧档），置回未生成，首次交互时惰性补掷；
		//已成交的商品引用已被清空（其本身即为 null），不算缺失。
		for (int i = 0; i < goods.length; i++) {
			if (goods[i] == null && !usedGoods[i]) {
				stockGenerated = false;
				break;
			}
		}
	}
}

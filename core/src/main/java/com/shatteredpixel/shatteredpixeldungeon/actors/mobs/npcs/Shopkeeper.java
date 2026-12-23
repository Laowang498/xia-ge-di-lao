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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.FoodBag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.CurrencyIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class Shopkeeper extends NPC {

	{
		spriteClass = ShopkeeperSprite.class;

		properties.add(Property.IMMOVABLE);
	}

	public static int MAX_BUYBACK_HISTORY = 3;
	public ArrayList<Item> buybackItems = new ArrayList<>();

	/**
	 * 商店货架槽位记录：本商店生成时的全部在售格子（cell）+ 商品模板（同款新实例）。
	 * 玩家购买后商品堆会被销毁、留下空槽；"刷新商品"依据此记录对空槽补货，
	 * 保证刷新覆盖整个货架而不只是剩余商品。随存档持久化（旧档缺省为空列表，
	 * 缺省时仅刷新现存商品，行为与旧版一致）。
	 */
	public ArrayList<Integer> shopSlotCells = new ArrayList<>();
	public ArrayList<Item> shopSlotItems = new ArrayList<>();

	/** 折扣卡：本商店是否已使用过"刷新商品"（每层商店限一次，随存档保存）。 */
	public boolean discountRefreshUsed = false;

	/** 寄存金币：本商店是否已寄存过（每层商店限一次，随存档保存）。 */
	public boolean depositUsed = false;

	/** 2026-10-25 魅力「讨价还价」：本商店是否已用过（每个商店一次，随存档保存）。 */
	public boolean charmBargainUsed = false;

	/** 货架槽位登记（商店生成时由 ShopRoom 调用）：登记格子与商品模板。 */
	public void addShopSlot( int cell, Item item ) {
		if (item == null) return;
		shopSlotCells.add( cell );
		//只存同款新实例作类目标记：模板不参与世界，避免与在售/已购商品实例相互纠缠
		Item template = (Item) com.watabou.utils.Reflection.newInstance( item.getClass() );
		shopSlotItems.add( template );
	}

	/**
	 * 关卡扩建（地图整体右移 shift 列）时同步平移货架槽位坐标。
	 * 不平移会让"刷新商品/空槽补货"把商品写到错位格，且存档一并保存错误坐标。
	 */
	@Override
	public void onLevelShifted( int oldWidth, int shift ) {
		super.onLevelShifted( oldWidth, shift );
		if (shopSlotCells == null || shopSlotCells.isEmpty()) return;
		int newWidth = oldWidth + shift;
		for (int i = 0; i < shopSlotCells.size(); i++) {
			int c = shopSlotCells.get( i );
			if (c < 0) continue;
			int x = c % oldWidth;
			int y = c / oldWidth;
			shopSlotCells.set( i, (x + shift) + y * newWidth );
		}
	}

	private int turnsSinceHarmed = -1;

	@Override
	public Notes.Landmark landmark() {
		return Notes.Landmark.SHOP;
	}

	@Override
	protected boolean act() {

		if (turnsSinceHarmed >= 0){
			turnsSinceHarmed ++;
		}

		sprite.turnTo( pos, Dungeon.hero.pos );
		spend( TICK );
		return super.act();
	}
	
	@Override
	public void damage( int dmg, Object src ) {
		processHarm();
	}
	
	@Override
	public boolean add( Buff buff ) {
		if (buff.type == Buff.buffType.NEGATIVE){
			processHarm();
		}
		return false;
	}

	public void processHarm(){

		//do nothing if the shopkeeper is out of the hero's FOV
		if (!Dungeon.level.heroFOV[pos]){
			return;
		}

		if (turnsSinceHarmed == -1){
			turnsSinceHarmed = 0;
			yell(Messages.get(this, "warn"));

			//use a new actor as we can't clear the gas while we're in the middle of processing it
			Actor.add(new Actor() {
				{
					actPriority = VFX_PRIO;
				}

				@SuppressWarnings({"rawtypes"})
				@Override
				protected boolean act() {
					//cleanses all harmful blobs in the shop
					ArrayList<Blob> blobs = new ArrayList<>();
					for (Class c : new BlobImmunity().immunities()){
						Blob b = Dungeon.level.blobs.get(c);
						if (b != null && b.volume > 0){
							blobs.add(b);
						}
					}

					PathFinder.buildDistanceMap( pos, BArray.not( Dungeon.level.solid, null ), 4 );

					for (int i=0; i < Dungeon.level.length(); i++) {
						if (PathFinder.distance[i] < Integer.MAX_VALUE) {

							boolean affected = false;
							for (Blob blob : blobs) {
								if (blob.cur[i] > 0) {
									blob.clear(i);
									affected = true;
								}
							}

							if (affected && Dungeon.level.heroFOV[i]) {
								CellEmitter.get( i ).burst( Speck.factory( Speck.DISCOVER ), 2 );
							}

						}
					}
					Actor.remove(this);
					return true;
				}
			});

		//There is a 1 turn buffer before more damage/debuffs make the shopkeeper flee
		//This is mainly to prevent stacked effects from causing an instant flee
		} else if (turnsSinceHarmed >= 1) {
			flee();
		}
	}
	
	public void flee() {
		destroy();

		Notes.remove( landmark() );
		GLog.newLine();
		GLog.n(Messages.get(this, "flee"));

		if (sprite != null) {
			sprite.killAndErase();
			CellEmitter.get(pos).burst(ElmoParticle.FACTORY, 6);
		}
	}
	
	@Override
	public void destroy() {
		super.destroy();
		for (Heap heap: Dungeon.level.heaps.valueList()) {
			if (heap.type == Heap.Type.FOR_SALE) {
				if (ShatteredPixelDungeon.scene() instanceof GameScene) {
					CellEmitter.get(heap.pos).burst(ElmoParticle.FACTORY, 4);
				}
				if (heap.size() == 1) {
					heap.destroy();
				} else {
					heap.items.remove(heap.size()-1);
					heap.type = Heap.Type.HEAP;
				}
			}
		}
	}
	
	@Override
	public boolean reset() {
		return true;
	}

	//shopkeepers are greedy!
	public static int sellPrice(Item item){
		int price;
		//自定义物品：商店售价直接等于物品价值，不随楼层膨胀
		//（武器/护甲 2026-10-31 玩家审核通过，价格已统一进各自的 value()，走下方普通分支）
		//（食物背包固定 50；维护套装固定 150；锁链法杖 300+70×等级）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.FoodBag
				//收纳袋（2026-11-20）：固定售价 250（value=50，不随楼层膨胀）
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.Pouch
				//克苏鲁池五件护甲：value()=0（玩家不可出售），但商店进池时按固定标价卖
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor
					//锁链法杖：买价 = 300 + 70×等级（封顶1000），卖价=value()固定100
					|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.ChainWand
					//维护套装：固定售价150（value=50）
					|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit){
				if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.Pouch){
					price = 250;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit){
					price = item.value() * 3;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.ChainWand){
					int lvl = Math.max( 0, item.level() );
					price = Math.min( 1000, 300 + 70 * lvl );
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor){
					//克苏鲁池护甲 value()=0（玩家不可出售），但商店仍可能进池；
					//给固定标价，避免出现 0 元货品。
					price = 1200;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor){
					price = 1500;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor){
					price = 3000;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor){
					price = 5000;
				} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor){
					price = 5000;
				} else {
					price = item.value();
				}
		} else {
			price = item.value() * 5 * (Dungeon.depth / 5 + 1);
		}
		//2026-11-03 新增投掷武器·开天双刃巨斧：商店标价 = 同阶投掷物标价 ×1.3
		//（竹矛/小投斧的 -15% 已在其 value() 内体现，无需在此处理）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			price = Math.max( 1, Math.round( price * 1.3f ) );
		}
		return price;
	}

	/** 商店标价：免费件显示为 0；魅力讨价还价后的在售堆按 75 折；其余按 sellPrice 计算。 */
	public static int priceFor(com.shatteredpixel.shatteredpixeldungeon.items.Heap heap, Item item){
		if (heap != null && heap.shopFree) return 0;
		int price = sellPrice(item);
		if (heap != null && heap.bargainDiscounted){
			price = Math.max(0, Math.round(price * 0.75f));
		}
		return price;
	}

	/** 魅力「讨价还价」：每个商店一次；成功随机 4 件在售商品 75 折。 */
	private void charmBargain(){
		if (charmBargainUsed) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions.hasCharm()) return;
		charmBargainUsed = true;

		boolean success = com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions.rollSuccess();
		if (success && Dungeon.level != null){
			ArrayList<Heap> stock = new ArrayList<>();
			for (Heap h : Dungeon.level.heaps.valueList()){
				if (h.type == Heap.Type.FOR_SALE && !h.isEmpty()){
					stock.add(h);
				}
			}
			com.watabou.utils.Random.shuffle(stock);
			int discounted = Math.min(4, stock.size());
			for (int i = 0; i < discounted; i++){
				stock.get(i).bargainDiscounted = true;
			}
		}

		boolean male = com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions.isMaleHero();
		String key;
		if (male){
			key = success ? "charm_bargain_male_ok" : "charm_bargain_male_fail";
		} else {
			key = success ? "charm_bargain_female_ok" : "charm_bargain_female_fail";
		}
		GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), Messages.get(this, key)));
	}

	/**
	 * 玩家卖给商人的价格。堆叠物品统一按「单件价格 × 数量」计算，保证界面显示的整堆价格、
	 * 分件出售的价格和实际到账金币一致（倍率商品不能因整堆四舍五入而少/多 1 金）。
	 */
	public static int playerSellValue(Item item){
		if (item == null) return 0;
		int quantity = item.quantity();
		if (item.stackable && quantity > 1){
			//部分原版/自定义 value() 会把数量纳入倍率后的四舍五入；在副本上按单件算，再乘回整堆。
			//不能直接修改原物品：露珠等物品重写 quantity()，恢复数量时会被限制为 1。
			Item unit = item.duplicate();
			if (unit != null){
				unit.quantity(1);
				long total = (long) playerSellValue(unit) * quantity;
				return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
			}
			//极少数无法复制的自定义物品保留原有计算路径，避免阻断出售。
			return playerSellValueSingle(item);
		}
		return playerSellValueSingle(item);
	}

	/** 计算单件物品的出售金额；堆叠物品由 playerSellValue 统一拆成单件后调用。 */
	private static int playerSellValueSingle(Item item){
		//成长之矛：可以出售，但固定 0 金（防止靠成长武器刷金币）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear){
			return 0;
		}
		//武器/防具统一按原版公式定价（无视自定义 value() 覆写），与同阶原版装备卖价一致
		int value = vanillaValueOf(item);
		//2026-11-01 新增武器出售价加成：红宝石璀璨之剑 +50%，肉棒 +20%
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword){
			value = Math.round( value * 1.5f );
		} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick){
			value = Math.round( value * 1.2f );
		}
		//不死之甲（2026-11-03）：出售价比同阶原版护甲高 20%
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor){
			value = Math.round( value * 1.2f );
		}
		//钻石镰刀（2026-11-03）：出售价为常规 4 阶武器的 3 倍
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondSickle){
			value *= 3;
		}
		if (Dungeon.hero != null && Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.DISCOUNT_CARD)){
			int boosted = Math.round(value * 1.5f);
			//商店标价为 0 的自定义装备（如君王之剑）不参与封顶，否则折扣卡会把出售价压成 0
			int cap = sellPrice(item);
			value = cap > 0 ? Math.min( boosted, cap ) : boosted;
		}
		//金前缀装备（升级套件强化所得）：玩家卖出价 ×4（放在折扣封顶之后，保证 ×4 一定生效）
		if (com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit.isGolden(item)){
			value *= 4;
		}
		//2026-11-03 新增投掷武器·开天双刃巨斧：玩家出售价 = 基础价值 ×1.15
		//（竹矛/小投斧的 -15% 已在其 value() 内体现）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			value = Math.round( value * 1.15f );
		}
		return value;
	}
	
	public static WndBag sell() {
		return GameScene.selectItem( itemSelector );
	}

	/** 原版本身就覆写 value() 的武器（法师法杖 0 金、投掷石/飞镖半价）：保留各自定价，不套统一公式。 */
	private static boolean keepsOwnValue(Item item){
		return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
	}

	/** 武器/防具取原版定价，其余取 item.value()。 */
	private static int vanillaValueOf(Item item){
		if (keepsOwnValue(item))           return item.value();
		if (item instanceof MeleeWeapon)   return ((MeleeWeapon)item).vanillaValue();
		if (item instanceof MissileWeapon) return ((MissileWeapon)item).vanillaValue();
		if (item instanceof Armor)         return ((Armor)item).vanillaValue();
		return item.value();
	}

	public static boolean canSell(Item item){
		if (item == null || Dungeon.hero == null) return false;
		//变怪物挑战的形态绑定主武器不可出售，避免从锁定槽移除后形态反复补发武器。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
				.isLockedWeaponSlot(Dungeon.hero, item)){
			return false;
		}
		//机甲变身的临时武器（DM300 发射器 / 终结者钻头）不可出售：
		//它们只在变身期间存在，卖掉会进入商店回购列表，形态结束后仍可被买回。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm
				.isTemporaryMorphWeapon(item)){
			return false;
		}
		//自定义武器/防具里有 value()==0 的（君王之剑、克苏鲁池护甲）：统一出售价后仍允许出售
		boolean zeroValueGear = item.value() <= 0 && !keepsOwnValue(item)
				&& (item instanceof MeleeWeapon || item instanceof MissileWeapon || item instanceof Armor);
		if (!zeroValueGear && item.value() <= 0)                            return false;
		if (!zeroValueGear && item.unique && !item.stackable)               return false;
		if (item instanceof Armor && ((Armor) item).checkSeal() != null)    return false;
		if (item.isEquipped(Dungeon.hero) && item.cursed)                   return false;
		return true;
	}

	private static WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {
		@Override
		public String textPrompt() {
			return Messages.get(Shopkeeper.class, "sell");
		}

		@Override
		public boolean itemSelectable(Item item) {
			return Shopkeeper.canSell(item);
		}

		@Override
		public void onSelect( Item item ) {
			if (item != null && Dungeon.hero != null && Dungeon.hero.isAlive()) {
				WndBag parentWnd = sell();
				GameScene.show( new WndTradeItem( item, parentWnd ) );
			}
		}
	};

	@Override
	public boolean interact(Char c) {
		if (c != Dungeon.hero) {
			return true;
		}
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				//刷新商品：默认功能（所有玩家可用），每个商店限一次
				boolean canRefresh = Dungeon.hero != null && !discountRefreshUsed;
				//折扣卡：每个商店的首次刷新免费（商店本身每层限刷一次）
				final boolean discountFree = canRefresh && Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.DISCOUNT_CARD);
				//2026-10-25 魅力：本商店一次「讨价还价」
				final boolean canCharm = com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions.hasCharm()
						&& !charmBargainUsed;
				int extra = (canRefresh ? 1 : 0) + (canCharm ? 1 : 0);
				final int charmIndex = 3 + buybackItems.size() + (canRefresh ? 1 : 0);
				String[] options = new String[3 + buybackItems.size() + extra];
				int maxLen = PixelScene.landscape() ? 30 : 25;
				int i = 0;
				options[i++] = Messages.get(Shopkeeper.this, "sell");
				options[i++] = Messages.get(Shopkeeper.this, "talk");
				//寄存金币（每层商店限一次）：把局内金币带到营地的唯一途径
				options[i++] = depositUsed
						? Messages.get(Shopkeeper.this, "deposit_used")
						: Dungeon.hiddenGoldPicked
							? Messages.get(Shopkeeper.this, "deposit_banned")
							: Messages.get(Shopkeeper.this, "deposit", depositAmount());
				for (Item item : buybackItems){
					options[i] = Messages.get(Heap.class, "for_sale", playerSellValue(item), Messages.titleCase(item.title()));
					if (options[i].length() > maxLen) options[i] = options[i].substring(0, maxLen-3) + "...";
					i++;
				}
				if (canRefresh){
					options[i++] = discountFree
							? Messages.get(Shopkeeper.this, "refresh_shop_free")
							: Messages.get(Shopkeeper.this, "refresh_shop", 300);
				}
				if (canCharm){
					options[i++] = Messages.get(Shopkeeper.this, "charm_bargain");
				}
				CurrencyIndicator.showGold = true;
				GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), description(), options){
					@Override
					protected void onSelect(int index) {
						super.onSelect(index);
						if (index == 0){
							sell();
						} else if (index == 1){
							GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), chatText()));
						} else if (index == 2){
							//寄存金币到营地
							depositGold();
							hide();
						} else if (index > 2 && index < 3 + buybackItems.size()){
							GLog.i(Messages.get(Shopkeeper.this, "buyback"));
							Item returned = buybackItems.remove(index-3);
							//买回价 = 卖给他时实收的金币（同一条 playerSellValue 公式）。
							//旧写法用 item.value()：武器/护甲 value() 已被自定义定价，与卖价（原版价，金前缀×4、
							//折扣卡×1.5）不对称 → 卖价 > 买回价 → 卖出-买回无限刷金币。
							int buybackPrice = playerSellValue(returned);
							Dungeon.gold -= buybackPrice;
							Statistics.goldCollected -= buybackPrice;
							if (returned instanceof MissileWeapon && returned.isUpgradable()){
								Buff.affect(Dungeon.hero, MissileWeapon.UpgradedSetTracker.class).levelThresholds.put(((MissileWeapon) returned).setID, returned.level());
							}
							if (!returned.doPickUp(Dungeon.hero)){
								Dungeon.level.drop(returned, Dungeon.hero.pos);
							}
						} else if (index == charmIndex){
							charmBargain();
						} else if (index == 3 + buybackItems.size()){
							refreshShop();
							hide();
						}
					}

					@Override
					protected boolean enabled(int index) {
							if (index == 2){
								//寄存金币：本商店限一次，且必须有可寄存的金币；
								//捡过初始房间隐藏金币的局禁止寄存（玩家口径 2026-11-01）
								return !depositUsed && Dungeon.gold > 0 && !Dungeon.hiddenGoldPicked;
							} else if (index > 2 && index < 3 + buybackItems.size()){
								return Dungeon.gold >= playerSellValue(buybackItems.get(index-3));
							} else if (index == charmIndex){
								return canCharm;
							} else if (index == 3 + buybackItems.size()){
								//折扣卡：每个商店的首次刷新免费；其他情况需要 300 金币
								return discountFree || Dungeon.gold >= 300;
							} else {
								return super.enabled(index);
							}
						}

					@Override
					protected boolean hasIcon(int index) {
						return index > 2 && index < 3 + buybackItems.size();
					}

					@Override
					protected Image getIcon(int index) {
						if (index > 2 && index < 3 + buybackItems.size()){
							return new ItemSprite(buybackItems.get(index-3));
						}
						return null;
					}

					@Override
					public void hide() {
						super.hide();
						CurrencyIndicator.showGold = false;
					}
				});
			}
		});
		return true;
	}

	/** 本次可寄存金额 = min(局内金币, 当前深度 × 寄存系数)。 */
	private int depositAmount(){
		if (Dungeon.hero == null) return 0;
		int cap = Dungeon.depth * MetaProgress.BANK_COEFFICIENT;
		return Math.min(Dungeon.gold, cap);
	}

	/** 寄存金币到营地：扣除局内金币并写入全局数据（meta.dat 立即落盘），本商店限一次。 */
	private void depositGold(){
		if (Dungeon.hero == null) return;
		if (depositUsed) return;
		//捡过初始房间隐藏金币：本局禁止寄存（玩家口径 2026-11-01）
		if (Dungeon.hiddenGoldPicked){
			GLog.w(Messages.get(this, "deposit_banned"));
			return;
		}
		int amount = depositAmount();
		if (amount <= 0){
			GLog.w(Messages.get(this, "deposit_none"));
			return;
		}
		Dungeon.gold -= amount;
		//菜鸟模式（2026-11-11）：营地金币入账统一走折扣（×0.75）+ 本局营地金币收集计数
		int credited = Dungeon.rookieGoldDiscount( amount );
		Dungeon.depositRunCampGold( amount );
		MetaProgress.saveGlobal(true);
		depositUsed = true;
		GLog.i(Messages.get(this, "deposit_done", credited, MetaProgress.bankedGold()));
	}

	/** 刷新本商店所有商品（同类目重roll，含已购买的空槽补货），每个商店限一次；折扣卡持有者免费。 */
	private void refreshShop() {
		if (Dungeon.hero == null) return;
		if (discountRefreshUsed) return; //每个商店限一次
		//折扣卡：每个商店的首次刷新免费（商店本身每层限刷一次，故持有折扣卡时刷新永远免费）
		boolean free = Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.DISCOUNT_CARD);
		if (!free){
			if (Dungeon.gold < 300){
				GLog.w(Messages.get(this, "refresh_shop_gold", 300));
				return;
			}
			Dungeon.gold -= 300;
		}
		discountRefreshUsed = true;

		int refreshed = 0;
		//本次刷新已占用的背包类型：避免同一商店出现两个相同背包
		ArrayList<Class<? extends Bag>> usedBags = new ArrayList<>();
		//① 现存商品：同类目重roll
		for (Heap h : Dungeon.level.heaps.valueList().toArray(new Heap[0])){
			if (h.type == Heap.Type.FOR_SALE && !h.isEmpty()){
				if (com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.limitedShopItem(h.peek())) continue;
				Item fresh = refreshItem(h.peek(), usedBags);
				if (fresh != null){
					h.items.clear();
					h.bargainDiscounted = false; //刷新后是新商品，不再沿用旧讨价还价折扣
					h.drop(fresh); //刷新地面堆图标
					refreshed++;
				}
			}
		}
		//② 空槽补货：按生成时登记的货架槽位，已购买（堆已销毁）的格子也补上新商品
		for (int i = 0; i < shopSlotCells.size() && i < shopSlotItems.size(); i++){
			int cell = shopSlotCells.get(i);
			Heap h = Dungeon.level.heaps.get(cell);
			if (h != null && h.type == Heap.Type.FOR_SALE && !h.isEmpty()){
				continue; //该槽仍有商品，已在①中刷新
			}
			if (h != null && h.type != Heap.Type.FOR_SALE){
				continue; //该格已被玩家/怪物放入其他物品，不覆盖
			}
			Item template = shopSlotItems.get(i);
			if (template == null) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.limitedShopItem(template)) continue;
			Item fresh = refreshItem(template, usedBags);
			if (fresh == null){
				//无类目变体的固定商品（维护套装/沙袋等）：原款补新，保证空槽必有货
				fresh = (Item) com.watabou.utils.Reflection.newInstance(template.getClass());
			}
			if (fresh == null) continue;
			if (h != null){
				//防御性分支：空的FOR_SALE堆（正常流程中买空即销毁，不应出现）
				h.bargainDiscounted = false;
				h.drop(fresh);
				h.type = Heap.Type.FOR_SALE;
			} else {
				Dungeon.level.drop(fresh, cell).type = Heap.Type.FOR_SALE;
			}
			refreshed++;
		}
		GLog.p(Messages.get(this, free ? "refresh_shop_done_free" : "refresh_shop_done", refreshed));
	}

	/** 按原商品同类目重新随机生成一个商品；不支持的类目返回 null（保留原商品）。 */
	private Item refreshItem(Item old, ArrayList<Class<? extends Bag>> usedBags){
		int tier;
		switch (Dungeon.depth){
			case 11: tier = 2; break;
			case 16: tier = 3; break;
			case 20: case 21: tier = 4; break;
			default: tier = 1;
		}
		if (old instanceof MeleeWeapon){
			//WEP_T2 池混入投掷物（弹力粘液球），用带保护的取法防止强转为 MeleeWeapon 异常
			MeleeWeapon w = Generator.randomTierWeapon(tier);
			w.enchant(null);
			w.cursed = false;
			w.level(0);
			w.identify(false);
			return w;
		}
		if (old instanceof MissileWeapon){
			MissileWeapon m = (MissileWeapon) Generator.random(Generator.misTiers[tier]);
			m.enchant(null);
			m.cursed = false;
			m.level(0);
			m.identify(false);
			return m;
		}
		if (old instanceof Armor){
			Armor a = (Armor) com.watabou.utils.Reflection.newInstance(old.getClass());
			a.identify(false);
			//词条挑战：防具刷新同样掷词条（武器/投掷物经 Generator 已自带，护甲这条直建路径原先漏掷；
			//tryAffix 内部已做挑战开关与幂等判断，非词条局自动跳过）
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(a);
			return a;
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion){
			return (com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion) Generator.randomUsingDefaults(Generator.Category.POTION);
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll){
			return (com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll) Generator.randomUsingDefaults(Generator.Category.SCROLL);
		}
		if (old instanceof Ring){
			Ring r = (Ring) Generator.randomUsingDefaults(Generator.Category.RING);
			r.level(0);
			return r;
		}
		if (old instanceof Wand){
			Wand w = (Wand) Generator.randomUsingDefaults(Generator.Category.WAND);
			w.level(0);
			return w;
		}
		//补齐商店其余在售类目：无变体的固定类目也同类重放，保证"刷新所有商品"覆盖整个货架
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb){
			return com.watabou.utils.Random.Int(3) == 0
					? new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb()
					: new com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.DoubleBomb();
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.Honeypot){
			return new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot();
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.Ankh){
			return new com.shatteredpixel.shatteredpixeldungeon.items.Ankh();
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation){
			return new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation();
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize){
			com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize a = new com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize();
			a.quantity(com.watabou.utils.Random.IntRange(2, 3));
			return a;
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation){
			//食物刷新：随机在小型/补给食物中二选一
			return com.watabou.utils.Random.Int(2) == 0
					? new com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation()
					: new com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation();
		}
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.Torch){
			return new com.shatteredpixel.shatteredpixeldungeon.items.Torch();
		}
		if (old instanceof Bag){
			//背包槽：只出"玩家未拥有、本店未出现"的商店背包；
			//玩家已拥有该类（或本店已有同类）时不再补同类背包，背包候选耗尽则改刷护甲/武器
			Bag fresh = pickRefreshBag((Bag)old, usedBags);
			if (fresh != null) return fresh;
			return randomShopGear();
		}
		return null; //沙袋等玩家专属类目保留原商品
	}

	/** 商店可售的背包类（与 ShopRoom 货架投放保持一致）。 */
	private static final ArrayList<Class<? extends Bag>> SHOP_BAGS = new ArrayList<>();
	static {
		SHOP_BAGS.add(VelvetPouch.class);
		SHOP_BAGS.add(ScrollHolder.class);
		SHOP_BAGS.add(PotionBandolier.class);
		SHOP_BAGS.add(MagicalHolster.class);
		SHOP_BAGS.add(FoodBag.class);
	}

	/** 玩家背包（含嵌套背包）中是否已实际拥有该类背包。 */
	public static boolean heroHasBag( Class<? extends Bag> bagClass ){
		if (Dungeon.hero == null) return false;
		for (Item i : Dungeon.hero.belongings){
			if (bagClass.isInstance(i)) return true;
		}
		return false;
	}

	/**
	 * 为背包槽挑选一个"玩家未拥有、本店未出现"的商店背包；
	 * 无可选时返回 null（由调用方改刷护甲/武器）。
	 */
	private Bag pickRefreshBag( Bag old, ArrayList<Class<? extends Bag>> usedBags ){
		ArrayList<Class<? extends Bag>> candidates = new ArrayList<>();
		for (Class<? extends Bag> c : SHOP_BAGS){
			if (usedBags.contains(c) || heroHasBag(c)) continue;
			candidates.add(c);
		}
		if (candidates.isEmpty()) return null;
		Class<? extends Bag> chosen = candidates.contains(old.getClass())
				? old.getClass() : com.watabou.utils.Random.element(candidates);
		usedBags.add(chosen);
		return (Bag) com.watabou.utils.Reflection.newInstance(chosen);
	}

	/** 背包候选耗尽时，该货架格改刷护甲/武器（按楼层阶梯档位，与商店货架一致）。 */
	private Item randomShopGear(){
		int tier;
		switch (Dungeon.depth){
			case 11: tier = 2; break;
			case 16: tier = 3; break;
			case 20: case 21: tier = 4; break;
			default: tier = 1; break;
		}
		if (com.watabou.utils.Random.Int(2) == 0){
			MeleeWeapon w = Generator.randomTierWeapon(tier);
			w.enchant(null);
			w.cursed = false;
			w.level(0);
			w.identify(false);
			return w;
		} else {
			Armor a = (Armor) com.watabou.utils.Reflection.newInstance(Generator.pickArmorClass(tier));
			a.identify(false);
			//词条挑战：背包栏改刷护甲时同样掷词条（与 refreshItem 的护甲分支口径一致）
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(a);
			return a;
		}
	}

	public String chatText(){
		if (Dungeon.hero.buff(AscensionChallenge.class) != null){
			return Messages.get(this, "talk_ascent");
		}
		switch (Dungeon.depth){
			case 6: default:
				return Messages.get(this, "talk_prison_intro") + "\n\n" + Messages.get(this, "talk_prison_" + Dungeon.hero.heroClass.name());
			case 11:
				return Messages.get(this, "talk_caves");
			case 16:
				return Messages.get(this, "talk_city");
			case 20:
				return Messages.get(this, "talk_halls");
		}
	}

	public static String BUYBACK_ITEMS = "buyback_items";

	public static String TURNS_SINCE_HARMED = "turns_since_harmed";

	public static String DISCOUNT_REFRESH_USED = "discount_refresh_used";

	public static String DEPOSIT_USED = "deposit_used";

	public static String CHARM_BARGAIN_USED = "charm_bargain_used";

	public static String SHOP_SLOT_CELLS = "shop_slot_cells";

	public static String SHOP_SLOT_ITEMS = "shop_slot_items";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(BUYBACK_ITEMS, buybackItems);
		bundle.put(TURNS_SINCE_HARMED, turnsSinceHarmed);
		bundle.put(DISCOUNT_REFRESH_USED, discountRefreshUsed);
		bundle.put(DEPOSIT_USED, depositUsed);
		bundle.put(CHARM_BARGAIN_USED, charmBargainUsed);
		if (!shopSlotCells.isEmpty()){
			int[] cells = new int[shopSlotCells.size()];
			for (int i = 0; i < cells.length; i++){
				cells[i] = shopSlotCells.get(i);
			}
			bundle.put(SHOP_SLOT_CELLS, cells);
		}
		if (!shopSlotItems.isEmpty()){
			bundle.put(SHOP_SLOT_ITEMS, shopSlotItems);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		buybackItems.clear();
		if (bundle.contains(BUYBACK_ITEMS)){
			for (Bundlable i : bundle.getCollection(BUYBACK_ITEMS)){
				buybackItems.add((Item) i);
			}
		}
		turnsSinceHarmed = bundle.contains(TURNS_SINCE_HARMED) ? bundle.getInt(TURNS_SINCE_HARMED) : -1;
		discountRefreshUsed = bundle.contains(DISCOUNT_REFRESH_USED) && bundle.getBoolean(DISCOUNT_REFRESH_USED);
		//旧档无此记录时缺省为 false（视作尚未寄存过）
		depositUsed = bundle.contains(DEPOSIT_USED) && bundle.getBoolean(DEPOSIT_USED);
		charmBargainUsed = bundle.contains(CHARM_BARGAIN_USED) && bundle.getBoolean(CHARM_BARGAIN_USED);
		//货架槽位（旧档无此记录时保持为空：刷新仅作用于现存商品，与旧行为一致）
		shopSlotCells.clear();
		shopSlotItems.clear();
		if (bundle.contains(SHOP_SLOT_CELLS)){
			for (int c : bundle.getIntArray(SHOP_SLOT_CELLS)){
				shopSlotCells.add(c);
			}
		}
		if (bundle.contains(SHOP_SLOT_ITEMS)){
			for (Bundlable b : bundle.getCollection(SHOP_SLOT_ITEMS)){
				if (b instanceof Item){
					shopSlotItems.add((Item) b);
				}
			}
		}
		//两侧长度裁剪到一致，防止旧档/异常数据导致越界
		int n = Math.min(shopSlotCells.size(), shopSlotItems.size());
		while (shopSlotCells.size() > n) shopSlotCells.remove(shopSlotCells.size()-1);
		while (shopSlotItems.size() > n) shopSlotItems.remove(shopSlotItems.size()-1);
	}
}

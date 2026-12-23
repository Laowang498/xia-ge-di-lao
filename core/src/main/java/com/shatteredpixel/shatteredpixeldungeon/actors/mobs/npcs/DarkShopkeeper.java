/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 至暗商人：位于"至暗领域"中的特殊商人。玩家花费灵魂碎片进入领域后，
 * 可以灵魂碎片购买商品、献祭生命换取金币。每次击杀 BOSS 后全部商品刷新。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkOppression;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CurrencyIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class DarkShopkeeper extends Shopkeeper {

	/** 付费门位置们（-1 表示尚未记录）。 */
	public int[] gateCells = new int[0];

	/** 领域范围（房间 bounds）。 */
	public int realmLeft, realmTop, realmRight, realmBottom;

	/** 击杀主线 BOSS 时领域所在的层未加载：置为挂起，待领域层重新加载后首个行动刷新生效。 */
	public static boolean refreshPending = false;

	private static final String GATE_CELLS = "gate_cells";
	private static final String REALM_LEFT = "realm_left";
	private static final String REALM_TOP = "realm_top";
	private static final String REALM_RIGHT = "realm_right";
	private static final String REALM_BOTTOM = "realm_bottom";

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	//=================================================================
	//领域位置与付费门
	//=================================================================

	/**
	 * 关卡扩建（破败城市第9层地图整体右移 shift 列）时同步平移领域范围与付费门坐标。
	 * 不平移会让 isRealmGate/cellInDomain 等判定全部指向错位区域，导致至暗领域交互异常。
	 */
	@Override
	public void onLevelShifted( int oldWidth, int shift ) {
		super.onLevelShifted( oldWidth, shift );
		realmLeft += shift;
		realmRight += shift;
		if (gateCells != null) {
			int newWidth = oldWidth + shift;
			for (int i = 0; i < gateCells.length; i++) {
				if (gateCells[i] < 0) continue;
				int x = gateCells[i] % oldWidth;
				int y = gateCells[i] / oldWidth;
				gateCells[i] = (x + shift) + y * newWidth;
			}
		}
	}

	private static Level cachedLevel = null;
	private static DarkShopkeeper cachedKeeper = null;

	/** 作废按层缓存（keeper 加入 mobs 等场景调用，防止构建期间缓存到 null）。 */
	public static void invalidateCache(){
		cachedLevel = null;
		cachedKeeper = null;
	}

	/** 当前楼层是否存在至暗商人（按层缓存，避免高频的 mob 全量扫描）。 */
	public static DarkShopkeeper current(){
		if (Dungeon.level != cachedLevel){
			cachedLevel = Dungeon.level;
			cachedKeeper = null;
			if (Dungeon.level != null){
				for (Mob mob : Dungeon.level.mobs){
					if (mob instanceof DarkShopkeeper){
						cachedKeeper = (DarkShopkeeper) mob;
						break;
					}
				}
			}
		}
		return cachedKeeper;
	}

	/** 英雄是否位于至暗领域内（pos 是格子索引，须转 x/y 再与房间 bounds 比较）。 */
	public static boolean heroInDomain(){
		DarkShopkeeper keeper = current();
		if (keeper == null || Dungeon.hero == null || Dungeon.level == null) return false;
		int x = Dungeon.hero.pos % Dungeon.level.width();
		int y = Dungeon.hero.pos / Dungeon.level.width();
		return x >= keeper.realmLeft && x <= keeper.realmRight
				&& y >= keeper.realmTop && y <= keeper.realmBottom;
	}

	/** 指定格子是否在领域 bounds 内。 */
	public static boolean cellInDomain(int cell){
		DarkShopkeeper keeper = current();
		if (keeper == null || Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		int x = cell % Dungeon.level.width();
		int y = cell / Dungeon.level.width();
		return x >= keeper.realmLeft && x <= keeper.realmRight
				&& y >= keeper.realmTop && y <= keeper.realmBottom;
	}

	/** 指定格子是否为至暗领域的付费门。 */
	public static boolean isRealmGate(int cell){
		DarkShopkeeper keeper = current();
		if (keeper == null) return false;
		for (int g : keeper.gateCells){
			if (g == cell) return true;
		}
		return false;
	}

	/** 英雄离开领域后，将付费门复位为上锁状态。 */
	public static void rearmGate(){
		DarkShopkeeper keeper = current();
		if (keeper == null) return;
		for (int g : keeper.gateCells){
			if (g < 0 || g >= Dungeon.level.length()) continue;
			if (Dungeon.level.map[g] == Terrain.DOOR && !heroInDomain()){
				Level.set(g, Terrain.LOCKED_DOOR);
				if (Game.scene() instanceof GameScene){
					GameScene.updateMap(g);
				}
			}
		}
	}

	/** 进入领域的灵魂碎片费用：+1=2、+2=1。 */
	public static int gateCost(Hero hero){
		if (hero == null || !hero.hasTalent(Talent.NC_DARK_CORNER)) return 2;
		return hero.pointsInTalent(Talent.NC_DARK_CORNER) >= 2 ? 1 : 2;
	}

	/** 使用付费门（门保持锁定，作为传送器）：
	 *  外部→碎片足够则扣费传送进领域（每次进入都扣）并施加黑暗压迫；
	 *  内部→免费传送出去并移除黑暗压迫。返回 false 表示失败（不消耗回合）。 */
	public static boolean useGate(Hero hero, int cell){
		if (!isRealmGate(cell)) return false;

		if (heroInDomain()){
			//内部→传送出去
			int out = gateLanding(cell, false);
			if (out == -1){
				GLog.w(Messages.get(DarkShopkeeper.class, "no_exit"));
				return false;
			}
			Buff.detach(hero, DarkOppression.class);
			ScrollOfTeleportation.appear(hero, out);
			GLog.i(Messages.get(DarkShopkeeper.class, "exit_realm"));
			return true;
		}

		//外部→扣费传送进入
		int cost = gateCost(hero);
		if (shardCount(hero) < cost){
			GLog.w(Messages.get(DarkShopkeeper.class, "no_shards", cost));
			return false;
		}
		int in = gateLanding(cell, true);
		if (in == -1){
			GLog.w(Messages.get(DarkShopkeeper.class, "no_exit"));
			return false;
		}
		if (!payShards(hero, cost)) return false;

		ScrollOfTeleportation.appear(hero, in);
		//黑暗压迫：进入开始计时（先重置再加，避免残留旧计时）
		Buff.detach(hero, DarkOppression.class);
		Buff.affect(hero, DarkOppression.class);
		GLog.p(Messages.get(DarkShopkeeper.class, "enter", cost));
		return true;
	}

	/** 找付费门旁的落点：优先门内侧/外侧相邻通道格，找不到则广搜（避开商品堆/怪物/炼金锅格）。 */
	private static int gateLanding(int gate, boolean inside){
		//先试门的四邻格
		for (int n : PathFinder.NEIGHBOURS4){
			int c = gate + n;
			if (Dungeon.level.insideMap(c) && cellInDomain(c) == inside
					&& Dungeon.level.passable[c]
					&& Dungeon.level.map[c] != Terrain.ALCHEMY
					&& (Dungeon.level.heaps.get(c) == null || Dungeon.level.heaps.get(c).type != Heap.Type.FOR_SALE)
					&& Dungeon.level.findMob(c) == null){
				return c;
			}
		}
		//广搜：同侧最近的可站格
		int[] queue = new int[Dungeon.level.length()];
		boolean[] seen = new boolean[Dungeon.level.length()];
		int head = 0, tail = 0;
		queue[tail++] = gate;
		seen[gate] = true;
		while (head < tail){
			int cur = queue[head++];
			for (int n : PathFinder.NEIGHBOURS8){
				int c = cur + n;
				if (!Dungeon.level.insideMap(c) || seen[c] || Dungeon.level.solid[c]) continue;
				seen[c] = true;
				if (cellInDomain(c) == inside
						&& Dungeon.level.map[c] != Terrain.ALCHEMY
						&& (Dungeon.level.heaps.get(c) == null || Dungeon.level.heaps.get(c).type != Heap.Type.FOR_SALE)
						&& Dungeon.level.findMob(c) == null){
					return c;
				}
				queue[tail++] = c;
			}
		}
		return -1;
	}

	//=================================================================
	//灵魂碎片货币
	//=================================================================

	/** 英雄背包中的灵魂碎片总数。 */
	public static int shardCount(Hero hero){
		if (hero == null || hero.belongings == null) return 0;
		ArrayList<Item> shards = new ArrayList<>();
		collectShards( hero.belongings.backpack, shards );
		int count = 0;
		for (Item i : shards){
			count += i.quantity();
		}
		return count;
	}

	/** 递归收集所有背包（含食物袋 FoodBag 等嵌套子背包）中的灵魂碎片。
	 *  灵魂碎片继承 Food，会被自动归入食物袋；只扫顶层背包会导致计数漏算、
	 *  扣费失败从而无法进入至暗领域。 */
	private static void collectShards( Bag bag, ArrayList<Item> out ){
		if (bag == null) return;
		for (Item i : bag.items){
			if (i instanceof SoulShard){
				out.add( i );
			} else if (i instanceof Bag){
				collectShards( (Bag) i, out );
			}
		}
	}

	/** 商品碎片价格：50 金币=1 碎片（向上取整，至少 1）。100 金币商品=2 碎片。 */
	public static int shardPrice(Item item){
		return Math.max(1, (sellPrice(item) + 49) / 50);
	}

	/** 扣除指定数量的灵魂碎片，返回是否足够并扣除成功。 */
	public static boolean payShards(Hero hero, int amount){
		if (amount <= 0) return true;
		if (hero == null || hero.belongings == null) return false;
		ArrayList<Item> shards = new ArrayList<>();
		collectShards( hero.belongings.backpack, shards );

		int left = amount;
		for (Item i : shards){
			if (left <= 0) break;
			int qty = i.quantity();
			int take = Math.min(left, qty);
			if (take >= qty){
				//detachAll 会自行递归嵌套背包定位该物品，传顶层背包即可
				i.detachAll(hero.belongings.backpack);
			} else {
				i.quantity(qty - take);
			}
			left -= take;
		}
		return left <= 0;
	}

	//=================================================================
	//献祭
	//=================================================================

	/** 献血量：+1=10、+2=13。 */
	public static int sacrificeBlood(Hero hero){
		int pts = hero != null ? hero.pointsInTalent(Talent.NC_DARK_CORNER) : 1;
		return 10 + 3 * Math.max(0, pts - 1);
	}

	/** 献祭获得金币：+1=100、+2=130。 */
	public static int sacrificeGold(Hero hero){
		int pts = hero != null ? hero.pointsInTalent(Talent.NC_DARK_CORNER) : 1;
		return 100 + 30 * Math.max(0, pts - 1);
	}

	//=================================================================
	//交互
	//=================================================================

	@Override
	public boolean interact(Char c) {
		if (c != Dungeon.hero) {
			return true;
		}
		Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					//暗之领域+2（新增设定 2026-10-11）：可花 1 灵魂碎片兑换 50 金币
					final boolean canExchange = Dungeon.hero != null
							&& Dungeon.hero.pointsInTalent(Talent.NC_VEIL_DARKNESS) >= 2;

					//选项序号：0=交谈 1=献祭 2=兑换（仅可兑换时） 末位=离开
					final int exchangeIdx = canExchange ? 2 : -1;
					java.util.ArrayList<String> opts = new java.util.ArrayList<>();
					opts.add(Messages.get(DarkShopkeeper.this, "talk"));
					opts.add(Messages.get(DarkShopkeeper.this, "sacrifice",
							sacrificeBlood(Dungeon.hero), sacrificeGold(Dungeon.hero)));
					if (canExchange){
						opts.add(Messages.get(DarkShopkeeper.this, "exchange", 50));
					}
					opts.add(Messages.get(DarkShopkeeper.this, "leave"));

					String[] options = opts.toArray(new String[0]);
					CurrencyIndicator.showGold = true;
					GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), description(), options){
						@Override
						protected void onSelect(int index) {
							super.onSelect(index);
							Hero hero = Dungeon.hero;
							if (hero == null) return;
							if (index == 0){
								GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), chatText()));
							} else if (index == 1){
								int blood = sacrificeBlood(hero);
								//词条挑战：金币增幅
								int gold = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.applyGoldGain( sacrificeGold(hero) );
								hero.HP -= blood;
								Dungeon.gold += gold;
								Statistics.goldCollected += gold;
								GLog.p(Messages.get(DarkShopkeeper.this, "sacrificed", blood, gold));
								//献祭消耗 1 回合
								hero.spendAndNext(1f);
							} else if (index == exchangeIdx){
								//暗之领域+2：1 灵魂碎片兑换 50 金币
								if (payShards(hero, 1)){
									Dungeon.gold += 50;
									Statistics.goldCollected += 50;
									GLog.p(Messages.get(DarkShopkeeper.this, "exchanged", 50));
									hero.spendAndNext(1f);
								} else {
									GLog.w(Messages.get(DarkShopkeeper.this, "exchange_no_shard"));
								}
							}
						}

						@Override
						protected boolean enabled(int index) {
							if (index == 1){
								//血量必须大于献血量，避免自杀
								return Dungeon.hero != null && Dungeon.hero.HP > sacrificeBlood(Dungeon.hero);
							}
							if (index == exchangeIdx){
								//需要至少 1 个灵魂碎片
								return Dungeon.hero != null && shardCount(Dungeon.hero) >= 1;
							}
							return super.enabled(index);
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

	public String chatText(){
		return Messages.get(this, "chat");
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}

	//=================================================================
	//BOSS 击杀刷新全部商品
	//=================================================================

	/** 击杀主线 BOSS 后刷新领域内全部商品（同类目重 roll，价格随之变化）。
	 *  由于领域只生成在非商店/非BOSS层，BOSS 死亡时领域层通常未加载，
	 *  此时记录为挂起，待领域层重新加载后首个行动自动刷新生效。 */
	public static void refreshStockAll(){
		if (Dungeon.level == null) return;
		DarkShopkeeper keeper = current();
		if (keeper != null){
			keeper.doRefreshStock();
		} else {
			refreshPending = true;
		}
	}

	/** 载体行动：领域层重新加载后，首个行动消费挂起的 BOSS 刷新标记。 */
	@Override
	public boolean act(){
		if (refreshPending){
			refreshPending = false;
			doRefreshStock();
		}
		return super.act();
	}

	/** 实际刷新本层领域内全部 FOR_SALE 堆（同类目重 roll）。 */
	protected void doRefreshStock(){
		if (Dungeon.level == null) return;
		int refreshed = 0;
		for (Heap h : Dungeon.level.heaps.valueList().toArray(new Heap[0])){
			if (h.type == Heap.Type.FOR_SALE && !h.isEmpty() && isRealmHeap(h.pos)){
				Item fresh = refreshItem(h.peek());
				if (fresh != null){
					h.items.clear();
					h.drop(fresh);
					refreshed++;
				}
			}
		}
		if (refreshed > 0){
			GLog.p(Messages.get(DarkShopkeeper.class, "refresh_done", refreshed));
		}
	}

	/** 该堆是否位于至暗领域内。 */
	public static boolean isRealmHeap(int p){
		DarkShopkeeper keeper = current();
		if (keeper == null || Dungeon.level == null || p < 0 || p >= Dungeon.level.length()) return false;
		int x = p % Dungeon.level.width();
		int y = p / Dungeon.level.width();
		return x >= keeper.realmLeft && x <= keeper.realmRight
				&& y >= keeper.realmTop && y <= keeper.realmBottom;
	}

	/** 指定格子是否位于至暗领域内部（用于排除刷怪与商品摆放冲突）。 */
	public static boolean isRealmCell(int p){
		DarkShopkeeper keeper = current();
		if (keeper == null || Dungeon.level == null || p < 0 || p >= Dungeon.level.length()) return false;
		int x = p % Dungeon.level.width();
		int y = p / Dungeon.level.width();
		return x >= keeper.realmLeft && x <= keeper.realmRight
				&& y >= keeper.realmTop && y <= keeper.realmBottom;
	}

	/** 按原商品同类目重新随机生成一个商品；不支持的类目返回 null（保留原商品）。 */
	private Item refreshItem(Item old){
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
		//补齐领域在售类目：无变体的固定类目也同类重放，保证"刷新所有商品"覆盖整个货架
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
		if (old instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag){
			return (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag) com.watabou.utils.Reflection.newInstance(old.getClass());
		}
		return null; //沙袋等玩家专属类目保留原商品
	}

	//=================================================================
	//存档
	//=================================================================

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GATE_CELLS, gateCells);
		bundle.put(REALM_LEFT, realmLeft);
		bundle.put(REALM_TOP, realmTop);
		bundle.put(REALM_RIGHT, realmRight);
		bundle.put(REALM_BOTTOM, realmBottom);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(GATE_CELLS)){
			gateCells = bundle.getIntArray(GATE_CELLS);
		}
		realmLeft = bundle.getInt(REALM_LEFT);
		realmTop = bundle.getInt(REALM_TOP);
		realmRight = bundle.getInt(REALM_RIGHT);
		realmBottom = bundle.getInt(REALM_BOTTOM);
	}
}

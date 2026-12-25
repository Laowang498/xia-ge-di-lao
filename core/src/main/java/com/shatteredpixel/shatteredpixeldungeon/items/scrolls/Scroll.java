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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.HomeItemIdentity;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfAntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDeepSleep;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDetectMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFear;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFlock;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

public abstract class Scroll extends Item {
	
	public static final String AC_READ	= "READ";
	
	protected static final float TIME_TO_READ	= 1f;

	private static final LinkedHashMap<String, Integer> runes = new LinkedHashMap<String, Integer>() {
		{
			put("KAUNAN",ItemSpriteSheet.SCROLL_KAUNAN);
			put("SOWILO",ItemSpriteSheet.SCROLL_SOWILO);
			put("LAGUZ",ItemSpriteSheet.SCROLL_LAGUZ);
			put("YNGVI",ItemSpriteSheet.SCROLL_YNGVI);
			put("GYFU",ItemSpriteSheet.SCROLL_GYFU);
			put("RAIDO",ItemSpriteSheet.SCROLL_RAIDO);
			put("ISAZ",ItemSpriteSheet.SCROLL_ISAZ);
			put("MANNAZ",ItemSpriteSheet.SCROLL_MANNAZ);
			put("NAUDIZ",ItemSpriteSheet.SCROLL_NAUDIZ);
			put("BERKANAN",ItemSpriteSheet.SCROLL_BERKANAN);
			put("ODAL",ItemSpriteSheet.SCROLL_ODAL);
			put("TIWAZ",ItemSpriteSheet.SCROLL_TIWAZ);
		}
	};
	
	protected static ItemStatusHandler<Scroll> handler;
	protected static HomeItemIdentity<Scroll> homeHandler;

	protected ItemStatusHandler<Scroll> identityHandler(){
		return handler;
	}
	
	protected String rune;

	//affects how strongly on-scroll talents trigger from this scroll
	public float talentFactor = 1;
	//the chance (0-1) of whether on-scroll talents trigger from this potion
	public float talentChance = 1;
	
	{
		stackable = true;
		defaultAction = AC_READ;
	}
	
	@SuppressWarnings("unchecked")
	public static void initLabels() {
		handler = new ItemStatusHandler<>( (Class<? extends Scroll>[])Generator.Category.SCROLL.classes, runes );
		homeHandler = HomeItemIdentity.create(Scroll.class, runes, null);
	}

	public static void clearLabels(){
		handler = null;
		homeHandler = null;
	}

	/** 回撤防刷：当前状态处理器（未鉴定类别与随机外观映射），供 UndoInfoScramble 读取与重排。 */
	public static ItemStatusHandler<Scroll> statusHandler(){
		return handler;
	}
	
	public static void save( Bundle bundle ) {
		handler.save( bundle );
		homeHandler.save(bundle);
	}

	public static void saveSelectively( Bundle bundle, ArrayList<Item> items ) {
		ArrayList<Class<?extends Item>> classes = new ArrayList<>();
		for (Item i : items){
			if (i instanceof ExoticScroll){
				if (!classes.contains(ExoticScroll.exoToReg.get(i.getClass()))){
					classes.add(ExoticScroll.exoToReg.get(i.getClass()));
				}
			} else if (i instanceof Scroll){
				if (!classes.contains(i.getClass())){
					classes.add(i.getClass());
				}
			}
		}
		handler.saveClassesSelectively( bundle, classes );
		homeHandler.saveSelectively(bundle, items);
	}

	@SuppressWarnings("unchecked")
	public static void restore( Bundle bundle ) {
		handler = new ItemStatusHandler<>( (Class<? extends Scroll>[])Generator.Category.SCROLL.classes, runes, bundle );
		homeHandler = HomeItemIdentity.create(Scroll.class, runes, bundle);
	}
	
	public Scroll() {
		super();
		reset();
	}
	
	//anonymous scrolls are always IDed, do not affect ID status,
	//and their sprite is replaced by a placeholder if they are not known,
	//useful for items that appear in UIs, or which are only spawned for their effects
	protected boolean anonymous = false;
	public void anonymize(){
		if (!isKnown()) image = ItemSpriteSheet.SCROLL_HOLDER;
		anonymous = true;
	}
	
	
	@Override
	public void reset(){
		super.reset();
		if (handler != null && handler.contains(this)) {
			image = handler.image(this);
			rune = handler.label(this);
		} else {
			image = ItemSpriteSheet.SCROLL_KAUNAN;
			rune = "KAUNAN";
		}
	}

	/** 回撤防刷：重读随机外观（只动未鉴定物品；已鉴定的物品外观必须保持原样）。
	 *  与 reset() 的外观取值逻辑保持一致，但不重置其它状态。 */
	public void refreshAppearance(){
		if (!isKnown() && handler != null && handler.contains(this)){
			image = handler.image(this);
			rune = handler.label(this);
		}
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_READ );
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_READ )) {
			
			if (hero.buff(MagicImmune.class) != null){
				GLog.w( Messages.get(this, "no_magic") );
			} else if (hero.buff( Blindness.class ) != null) {
				GLog.w( Messages.get(this, "blinded") );
			} else if (hero.buff(UnstableSpellbook.bookRecharge.class) != null
					&& hero.buff(UnstableSpellbook.bookRecharge.class).isCursed()
					&& !(this instanceof ScrollOfRemoveCurse || this instanceof ScrollOfAntiMagic)){
				GLog.n( Messages.get(this, "cursed") );
			} else if (!anonymous && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksBenefit(hero) && com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.blocksScroll(this)) {
				if (detach(hero.belongings.backpack)==null) return;
				com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.showBlankScroll(hero);
			} else {
				doRead();
			}
			
		}
	}
	
	public abstract void doRead();

	/** 是否可朝被诅咒的回收台投掷以解除诅咒（祛邪卷轴恒为真；全能卷轴天赋下鉴定/升级卷轴亦为真）。 */
	protected boolean canCleanseRecyclingStation() {
		return false;
	}

	@Override
	public int throwPos( Hero user, int dst ) {
		if (canCleanseRecyclingStation() && Dungeon.level != null
				&& RecyclingStationTile.isCursed(Dungeon.level, dst)) {
			Ballistica b = new Ballistica( user.pos, dst, Ballistica.PROJECTILE,
					com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag.ignoredByPlayer() );
			if (b.collisionPos != null && b.collisionPos == dst) {
				return dst;
			}
			// 回收台占 Terrain.CUSTOM_DECO（SOLID），正常弹道会在其前一格停下。
			// 仅当前驱格为起点或无阻挡角色、非实体墙/闭门，且紧邻下一格就是目标回收台时允许直接命中并消耗驱邪。
			if (b.collisionPos != null
					&& (b.collisionPos == user.pos || Actor.findChar(b.collisionPos) == null)
					&& !Dungeon.level.solid[b.collisionPos]
					&& b.dist != null && b.dist + 1 < b.path.size()
					&& b.path.get(b.dist + 1) == dst) {
				return dst;
			}
			return b.collisionPos;
		}
		return super.throwPos( user, dst );
	}

	protected boolean tryCleanseRecyclingStation( int cell ) {
		if (canCleanseRecyclingStation()
				&& Dungeon.level != null
				&& RecyclingStationTile.cleanse(Dungeon.level, cell)) {
			if (!isKnown()) {
				identify();
			}
			Catalog.countUse(getClass());
			GLog.p(Messages.get(RecyclingStationTile.class, "cleansed"));
			try {
				Dungeon.saveRecyclingAttempt();
			} catch (java.io.IOException ignored) {}
			return true;
		}
		return false;
	}

	@Override
	protected void onThrow( int cell ) {
		if (tryCleanseRecyclingStation(cell)) {
			return;
		}
		super.onThrow( cell );
	}

	//破损的宗门秘典：复制卷轴效果时抑制耗时/动画/计数（复制效果不重复计数）
	public static boolean suppressReadAnimation = false;

	//宗门笔记/宗门秘典的延迟重放：重放副本不在背包中，且读档后 curUser 可能为 null
	//（本局尚未使用过任何物品），故 actor 线程重放前必须把 curUser 校正为英雄本人，
	//否则 doRead 内的 curUser.belongings / curUser.sprite 会抛 NPE。curItem 不动：
	//可重放的卷轴均不依赖 curItem（依赖它的 InventoryScroll 子类一律不重放）。
	public static void setReplayUser( Hero hero ){
		curUser = hero;
	}

	public void readAnimation() {
		Invisibility.dispel();
		if (suppressReadAnimation) return;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.onHeroReadScroll( curUser );
		curUser.spend( TIME_TO_READ );
		curUser.busy();
		((HeroSprite)curUser.sprite).read();

		if (!anonymous) {
			Catalog.countUse(getClass());
			//成就「我爱读书」：跨局累计真实阅读的卷轴数（复制/匿名法术不计数）
			Badges.countScrollRead();
			//超级卷轴：所选代理卷轴效果真正结算时，消耗超级卷轴本体（取消选择则不消耗）
			SuperScroll.consumeIfPending(this);
			if (Random.Float() < talentChance) {
				Talent.onScrollUsed(curUser, curUser.pos, talentFactor, getClass());
			}
			//破损的宗门秘典：真实卷轴读取计数/复制/返还（法术与咒书投射为anonymous，不触发）
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onScrollTomeUsed(curUser, getClass());
			//残破的宗门笔记：下次阅读的卷轴效果重复一次（延迟1回合，由SectNoteReplay重放）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TomeNoteBuff.onScrollRead(curUser, getClass());
		}

	}
	
	public boolean isKnown() {
		ItemStatusHandler<Scroll> identity = identityHandler();
		return anonymous || (identity != null && identity.isKnown(this));
	}
	
	public void setKnown() {
		ItemStatusHandler<Scroll> identity = identityHandler();
		if (!anonymous && identity != null) {
			if (!isKnown()) {
				identity.know(this);
				updateQuickslot();
			}
			
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Catalog.setSeen(getClass());
				Statistics.itemTypesDiscovered.add(getClass());
			}
		}
	}
	
	@Override
	public Item identify( boolean byHero ) {
		super.identify(byHero);

		if (!isKnown()) {
			setKnown();
		}
		return this;
	}
	
	@Override
	public String name() {
		return isKnown() ? super.name() : Messages.get(this, rune);
	}

	@Override
	public String info() {
		//skip custom notes if anonymized and un-Ided
		ItemStatusHandler<Scroll> identity = identityHandler();
		return (anonymous && (identity == null || !identity.isKnown(this))) ? desc() : super.info();
	}

	@Override
	public String desc() {
		return isKnown() ? super.desc() : Messages.get(this, "unknown_desc");
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return isKnown();
	}
	
	public static HashSet<Class<? extends Scroll>> getKnown() {
		return handler.known();
	}
	
	public static HashSet<Class<? extends Scroll>> getUnknown() {
		return handler.unknown();
	}
	
	public static boolean allKnown() {
		return handler != null && handler.known().size() == Generator.Category.SCROLL.classes.length;
	}
	
	@Override
	public int value() {
		return 30 * quantity;
	}

	@Override
	public int energyVal() {
		return 6 * quantity;
	}
	
	public static class PlaceHolder extends Scroll {
		
		{
			image = ItemSpriteSheet.SCROLL_HOLDER;
		}
		
		@Override
		public boolean isSimilar(Item item) {
			return ExoticScroll.regToExo.containsKey(item.getClass())
					|| ExoticScroll.regToExo.containsValue(item.getClass());
		}
		
		@Override
		public void doRead() {}
		
		@Override
		public String info() {
			return "";
		}
	}
	
	public static class ScrollToStone extends Recipe {
		
		private static HashMap<Class<?extends Scroll>, Class<?extends Runestone>> stones = new HashMap<>();
		static {
			stones.put(ScrollOfIdentify.class,      StoneOfIntuition.class);
			stones.put(ScrollOfLullaby.class,       StoneOfDeepSleep.class);
			stones.put(ScrollOfMagicMapping.class,  StoneOfClairvoyance.class);
			stones.put(ScrollOfMirrorImage.class,   StoneOfFlock.class);
			stones.put(ScrollOfRetribution.class,   StoneOfBlast.class);
			stones.put(ScrollOfRage.class,          StoneOfAggression.class);
			stones.put(ScrollOfRecharging.class,    StoneOfShock.class);
			stones.put(ScrollOfRemoveCurse.class,   StoneOfDetectMagic.class);
			stones.put(ScrollOfTeleportation.class, StoneOfBlink.class);
			stones.put(ScrollOfTerror.class,        StoneOfFear.class);
			stones.put(ScrollOfTransmutation.class, StoneOfAugmentation.class);
			stones.put(ScrollOfUpgrade.class,       StoneOfEnchantment.class);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 1
					|| !(ingredients.get(0) instanceof Scroll)
					|| !stones.containsKey(ingredients.get(0).getClass())){
				return false;
			}
			
			return true;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 0;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			
			Scroll s = (Scroll) ingredients.get(0);
			
			s.quantity(s.quantity() - 1);
			if (ShatteredPixelDungeon.scene() instanceof AlchemyScene){
				if (!s.isIdentified()){
					((AlchemyScene) ShatteredPixelDungeon.scene()).showIdentify(s);
				}
			} else {
				s.identify();
			}
			
			return Reflection.newInstance(stones.get(s.getClass())).quantity(2);
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			
			Scroll s = (Scroll) ingredients.get(0);

			if (!s.isKnown()){
				return new Runestone.PlaceHolder().quantity(2);
			} else {
				return Reflection.newInstance(stones.get(s.getClass())).quantity(2);
			}
		}
	}
}

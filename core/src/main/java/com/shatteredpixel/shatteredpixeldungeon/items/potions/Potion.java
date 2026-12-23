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

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.HomeItemIdentity;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemStatusHandler;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Starflower;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

public class Potion extends Item {

	public static final String AC_DRINK = "DRINK";
	
	//used internally for potions that can be drunk or thrown
	public static final String AC_CHOOSE = "CHOOSE";

	private static final float TIME_TO_DRINK = 1f;

	private static final LinkedHashMap<String, Integer> colors = new LinkedHashMap<String, Integer>() {
		{
			put("crimson",ItemSpriteSheet.POTION_CRIMSON);
			put("amber",ItemSpriteSheet.POTION_AMBER);
			put("golden",ItemSpriteSheet.POTION_GOLDEN);
			put("jade",ItemSpriteSheet.POTION_JADE);
			put("turquoise",ItemSpriteSheet.POTION_TURQUOISE);
			put("azure",ItemSpriteSheet.POTION_AZURE);
			put("indigo",ItemSpriteSheet.POTION_INDIGO);
			put("magenta",ItemSpriteSheet.POTION_MAGENTA);
			put("bistre",ItemSpriteSheet.POTION_BISTRE);
			put("charcoal",ItemSpriteSheet.POTION_CHARCOAL);
			put("silver",ItemSpriteSheet.POTION_SILVER);
			put("ivory",ItemSpriteSheet.POTION_IVORY);
			put("blazing",ItemSpriteSheet.POTION_CHARCOAL);
			put("verdant",ItemSpriteSheet.POTION_WEAKNESS_SPRITE);
			put("plum",ItemSpriteSheet.POTION_VULNERABILITY_SPRITE);
		}
	};

	protected static final HashSet<Class<?extends Potion>> mustThrowPots = new HashSet<>();
	static{
		mustThrowPots.add(PotionOfToxicGas.class);
		mustThrowPots.add(PotionOfLiquidFlame.class);
		mustThrowPots.add(PotionOfParalyticGas.class);
		mustThrowPots.add(PotionOfFrost.class);
		mustThrowPots.add(PotionOfWeakness.class);
		mustThrowPots.add(PotionOfVulnerability.class);

		//exotic
		mustThrowPots.add(PotionOfCorrosiveGas.class);
		mustThrowPots.add(PotionOfSnapFreeze.class);
		mustThrowPots.add(PotionOfShroudingFog.class);
		mustThrowPots.add(PotionOfStormClouds.class);
		
		//also all brews except unstable, hardcoded
	}
	
	protected static final HashSet<Class<?extends Potion>> canThrowPots = new HashSet<>();
	static{
		canThrowPots.add(PotionOfPurity.class);
		canThrowPots.add(PotionOfLevitation.class);
		
		//exotic
		canThrowPots.add(PotionOfCleansing.class);
		
		//elixirs
		canThrowPots.add(ElixirOfHoneyedHealing.class);
	}
	
	protected static ItemStatusHandler<Potion> handler;
	protected static HomeItemIdentity<Potion> homeHandler;

	protected ItemStatusHandler<Potion> identityHandler(){
		return handler;
	}
	
	protected String color;

	//affects how strongly on-potion talents trigger from this potion
	protected float talentFactor = 1;
	//the chance (0-1) of whether on-potion talents trigger from this potion
	protected float talentChance = 1;
	
	{
		stackable = true;
		defaultAction = AC_DRINK;
	}
	
	@SuppressWarnings("unchecked")
	public static void initColors() {
		handler = new ItemStatusHandler<>( (Class<? extends Potion>[])Generator.Category.POTION.classes, colors );
		homeHandler = HomeItemIdentity.create(Potion.class, colors, null);
	}

	public static void clearColors() {
		handler = null;
		homeHandler = null;
	}

	/** 回撤防刷：当前状态处理器（未鉴定类别与随机外观映射），供 UndoInfoScramble 读取与重排。 */
	public static ItemStatusHandler<Potion> statusHandler(){
		return handler;
	}
	
	public static void save( Bundle bundle ) {
		handler.save( bundle );
		homeHandler.save(bundle);
	}

	public static void saveSelectively( Bundle bundle, ArrayList<Item> items ) {
		ArrayList<Class<?extends Item>> classes = new ArrayList<>();
		for (Item i : items){
			if (i instanceof ExoticPotion){
				if (!classes.contains(ExoticPotion.exoToReg.get(i.getClass()))){
					classes.add(ExoticPotion.exoToReg.get(i.getClass()));
				}
			} else if (i instanceof Potion){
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
		handler = new ItemStatusHandler<>( (Class<? extends Potion>[])Generator.Category.POTION.classes, colors, bundle );
		homeHandler = HomeItemIdentity.create(Potion.class, colors, bundle);
	}
	
	public Potion() {
		super();
		reset();
	}
	
	//anonymous potions are always IDed, do not affect ID status,
	//and their sprite is replaced by a placeholder if they are not known,
	//useful for items that appear in UIs, or which are only spawned for their effects
	protected boolean anonymous = false;
	public void anonymize(){
		if (!isKnown()) image = ItemSpriteSheet.POTION_HOLDER;
		anonymous = true;
	}

	@Override
	public void reset(){
		super.reset();
		if (handler != null && handler.contains(this)) {
			image = handler.image(this);
			color = handler.label(this);
		} else {
			image = ItemSpriteSheet.POTION_CRIMSON;
			color = "crimson";
		}
	}

	/** 回撤防刷：重读随机外观（只动未鉴定物品；已鉴定的物品外观必须保持原样）。
	 *  与 reset() 的外观取值逻辑保持一致，但不重置其它状态。 */
	public void refreshAppearance(){
		if (!isKnown() && handler != null && handler.contains(this)){
			image = handler.image(this);
			color = handler.label(this);
		}
	}

	@Override
	public String defaultAction() {
		if (isKnown() && isHarmfulPotion()) {
			return AC_THROW;
		} else if (isKnown() &&canThrowPots.contains(this.getClass())){
			return AC_CHOOSE;
		} else {
			return AC_DRINK;
		}
	}

	protected boolean isHarmfulPotion(){
		return mustThrowPots.contains(getClass()) || HomePotionCompat.isHarmfulWhenThrown(getClass());
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_DRINK );
		return actions;
	}
	
	@Override
	public void execute( final Hero hero, String action ) {

		super.execute( hero, action );
		
		if (action.equals( AC_CHOOSE )){
			
			GameScene.show(new WndUseItem(null, this) );
			
		} else if (action.equals( AC_DRINK )) {
			
			if (isKnown() && isHarmfulPotion()) {
				
					GameScene.show(
						new WndOptions(new ItemSprite(this),
								Messages.get(Potion.class, "harmful"),
								Messages.get(Potion.class, "sure_drink"),
								Messages.get(Potion.class, "yes"), Messages.get(Potion.class, "no") ) {
							@Override
							protected void onSelect(int index) {
								if (index == 0) {
									drink( hero );
								}
							}
						}
					);
					
				} else {
					drink( hero );
				}
			
		}
	}
	
	@Override
	public void doThrow( final Hero hero ) {

		if (isKnown()
				&& !isHarmfulPotion()
				&& !canThrowPots.contains(this.getClass())) {
		
			GameScene.show(
				new WndOptions(new ItemSprite(this),
						Messages.get(Potion.class, "beneficial"),
						Messages.get(Potion.class, "sure_throw"),
						Messages.get(Potion.class, "yes"), Messages.get(Potion.class, "no") ) {
					@Override
					protected void onSelect(int index) {
						if (index == 0) {
							Potion.super.doThrow( hero );
						}
					}
				}
			);
			
		} else {
			super.doThrow( hero );
		}
	}
	
	/**
	 * 观察者模式：AI 喝药的公开入口，走的是和玩家点「饮用」完全同一条 drink()。
	 * 回合消耗、药水狂欢、精灵/决斗家的附加钩子全都照常结算 —— AI 不占任何便宜。
	 * drink() 是 protected 且本类在 items.potions 包，actors.hero 的 HeroAI 够不着，才需要这层转发。
	 * 调用方（HeroAI）拿到后直接返回 null，把收尾交给 Hero.act()，跟吃东西那条规则一样。
	 */
	public void aiDrink( Hero hero ) {
		drink( hero );
	}

	@SuppressWarnings({"unchecked"})
	protected void drink( Hero hero ) {
		if (!anonymous && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksBenefit(hero) && com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.blocksPotion(this)) {
			if (detach(hero.belongings.backpack)==null) return;
			GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.class,"silenced_item"));
			hero.spend(TIME_TO_DRINK);
			hero.busy();
			hero.sprite.operate(hero.pos);
			return;
		}

		//观察者防守·生能陷阱：AI 每次喝药给观察者回 2 能量（没挂状态时内部直接返回）
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onItemUsed( "药水" );

		detach( hero.belongings.backpack );
		
		hero.spend( TIME_TO_DRINK );
		hero.busy();

		//药水狂欢：记录饮用前已有 buff，用于延长本次新增的 buff 类效果（+50%时长）
		java.util.ArrayList<Buff> preBuffs = null;
		boolean feasting = hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PotionFeastBuff.class) != null;
		if (feasting){
			preBuffs = new java.util.ArrayList<>(hero.buffs());
		}

		//元素精灵·魔液强化：记录饮用前已有 buff（本次新增的正向 buff 时长将增加）
		java.util.ArrayList<Buff> elfPreBuffs = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfArmorFuncs.preDrinkBuffs(hero);

		apply( hero );

		//宝石系统：饮用药水后触发蕴药水晶等效果
		com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.onPotionConsumed( hero );

		//变怪物挑战·鼠王·子子孙孙：使用任意药水时减少黄金卫队/老鼠支援的剩余冷却与召唤剩余（硬门槛在实现内）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onPotionUsed( hero );

	//强化石·决斗家：液蕴机敏（武器大师→攻速；轻功大师→护盾）
		com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.onPotion(hero);

		//元素精灵·液蕴五行：饮用后下次攻击/法杖命中附带随机元素效果
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onPotion(hero);

		//元素精灵·魔液强化：本次饮用新增的正向 buff 时长延长（+20%/50%/80%/110%）
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfArmorFuncs.onPotionDrunk(hero, elfPreBuffs);

	//药水狂欢效果：新增的 buff 类效果 +50% 时长；饮用药水给黑暗权杖 +5 充能
		if (feasting && preBuffs != null){
			for (Buff b : hero.buffs()){
				if (b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff
						&& !preBuffs.contains(b)){
					float resist = hero.resist(b.getClass());
					resist = resist <= 0 ? 1f : resist;
					//延长50%时长
					Buff.prolong(hero, (Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff>) b.getClass(),
							(0.5f * b.cooldown()) / resist);
				}
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onPotionUsed(hero);
		}
		
		Sample.INSTANCE.play( Assets.Sounds.DRINK );
		
		hero.sprite.operate( hero.pos );

		if (!anonymous) {
			Catalog.countUse(getClass());
			if (Random.Float() < talentChance) {
				Talent.onPotionUsed(curUser, curUser.pos, talentFactor);
			}
		}
	}
	
	@Override
	protected void onThrow( int cell ) {
		if (!anonymous && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksBenefit(curUser) && com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.blocksPotion(this)) {
			GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.class,"silenced_item"));
			return;
		}
		boolean supremeSelf = curUser == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs.hasSupremeBarrier(Dungeon.hero);
		if (supremeSelf) {
			cell = Dungeon.hero.pos;
		}
		if (!supremeSelf && (Dungeon.level.map[cell] == Terrain.WELL || Dungeon.level.pit[cell])) {
			
			super.onThrow( cell );
			
		} else  {

			//药水狂欢：挥洒药水给黑暗权杖 +5 充能
			if (curUser != null
					&& curUser.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PotionFeastBuff.class) != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onPotionUsed(curUser);
			}

			//亡灵术士药水大师 +2/+3：扔出任意药水统一触发"下次释放法杖等级+X"（与"使用"一致，不受下方
			// mustThrowPots/canThrowPots 门控限制，治疗/经验等药水扔出也生效）
			if (curUser instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onWitchPotionEmpower((Hero)curUser);
			}

			//强化石·决斗家：液蕴机敏（投掷药水 → 攻速/护盾）
			if (curUser instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.onPotion((Hero)curUser);
			}

			//元素精灵·液蕴五行：投掷后下次攻击/法杖命中附带随机元素效果
			if (curUser instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onPotion((Hero)curUser);
			}

			//女巫子职业被动：扔出雾气类药水时给自己挂"雾气庇护"（雾气不再对自己生效；喝下不受影响）
			if (curUser instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs
						.onWitchGasPotionThrown((Hero)curUser, this);
			}

			//宝可梦模式（2026-11-10）：正向药水落在出战宠物格 → 投喂给宠物，获得药水 buff；
			//负面药水由各 Blob / 直接结算处的 potionWard 免疫，不会进入这里。
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.tryFeed(this, cell)){
				if (!anonymous) {
					Catalog.countUse(getClass());
					if (Random.Float() < talentChance) {
						Talent.onPotionUsed(curUser, cell, talentFactor);
					}
				}
				return;
			}

			// Water brews, including DewBrew, must disarm the trap before it can fire.
			if (!HomePotionCompat.matches(this, AquaBrew.class) && !(this instanceof PotionOfStormClouds)){
				Dungeon.level.pressCell( cell );
			}
			shatter( cell );

			if (!anonymous && (isHarmfulPotion() || canThrowPots.contains(getClass()) || this instanceof Brew
					|| HomePotionCompat.hasThrowEffect(this))) {
				Catalog.countUse(getClass());
				if (Random.Float() < talentChance) {
					Talent.onPotionUsed(curUser, cell, talentFactor);
				}
			}
			
		}
	}
	
	public void apply( Hero hero ) {
		shatter( hero.pos );
	}
	
	public void shatter( int cell ) {
		splash( cell );
		if (Dungeon.level.heroFOV[cell]) {
			GLog.i( Messages.get(Potion.class, "shatter") );
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
	}

	@Override
	public void cast( final Hero user, int dst ) {
			super.cast(user, dst);
	}
	
	public boolean isKnown() {
		ItemStatusHandler<Potion> identity = identityHandler();
		return anonymous || (identity != null && identity.isKnown(this));
	}
	
	public void setKnown() {
		ItemStatusHandler<Potion> identity = identityHandler();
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
	public boolean collect( Bag container ) {
		boolean result = super.collect( container );
		//女巫子职业被动：药水进入背包即自动鉴定（含精华/合剂/灵药；占位用 anonymous 药水除外）
		if (result
				&& !anonymous
				&& Dungeon.hero != null
				&& Dungeon.hero.subClass == HeroSubClass.NECROMANCER_WITCH
				&& !isKnown()){
			identify();
		}
		return result;
	}
	
	@Override
	public String name() {
		return isKnown() ? super.name() : Messages.get(this, color);
	}

	@Override
	public String info() {
		//skip custom notes if anonymized and un-Ided
		ItemStatusHandler<Potion> identity = identityHandler();
		return (anonymous && (identity == null || !identity.isKnown(this))) ? desc() : super.info();
	}

	@Override
	public String desc() {
		return isKnown() ? super.desc() : Messages.get(this, "unknown_desc");
	}
	
	@Override
	public boolean isIdentified() {
		return isKnown();
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	public static HashSet<Class<? extends Potion>> getKnown() {
		return handler.known();
	}
	
	public static HashSet<Class<? extends Potion>> getUnknown() {
		return handler.unknown();
	}
	
	public static boolean allKnown() {
		return handler != null && handler.known().size() == Generator.Category.POTION.classes.length;
	}
	
	protected int splashColor(){
		return anonymous ? 0x00AAFF : ItemSprite.pick( image, 5, 9 );
	}
	
	protected void splash( int cell ) {
		Fire fire = (Fire)Dungeon.level.blobs.get( Fire.class );
		if (fire != null) {
			fire.clear(cell);
		}

		Char ch = Actor.findChar(cell);
		if (ch != null && ch.alignment == Char.Alignment.ALLY) {
			Buff.detach(ch, Burning.class);
			Buff.detach(ch, Ooze.class);
		}

		if (Dungeon.level.heroFOV[cell]) {
			if (ch != null && ch.sprite != null) {
				Splash.at(ch.sprite.center(), splashColor(), 5);
			} else {
				Splash.at(cell, splashColor(), 5);
			}
		}
	}
	
	@Override
	public int value() {
		return 30 * quantity;
	}

	@Override
	public int energyVal() {
		return 6 * quantity;
	}

	public static class PlaceHolder extends Potion {
		
		{
			image = ItemSpriteSheet.POTION_HOLDER;
		}
		
		@Override
		public boolean isSimilar(Item item) {
			Class<?> base = com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat
					.baseClass( item );
			return ExoticPotion.regToExo.containsKey(base)
					|| ExoticPotion.regToExo.containsValue(base);
		}
		
		@Override
		public String info() {
			return "";
		}
	}
	
	public static class SeedToPotion extends Recipe {
		
		public static HashMap<Class<?extends Plant.Seed>, Class<?extends Potion>> types = new HashMap<>();
		static {
			types.put(Blindweed.Seed.class,     PotionOfInvisibility.class);
			types.put(Mageroyal.Seed.class,     PotionOfPurity.class);
			types.put(Earthroot.Seed.class,     PotionOfParalyticGas.class);
			types.put(Fadeleaf.Seed.class,      PotionOfMindVision.class);
			types.put(Firebloom.Seed.class,     PotionOfLiquidFlame.class);
			types.put(Icecap.Seed.class,        PotionOfFrost.class);
			types.put(Rotberry.Seed.class,      PotionOfStrength.class);
			types.put(Sorrowmoss.Seed.class,    PotionOfToxicGas.class);
			types.put(Starflower.Seed.class,    PotionOfExperience.class);
			types.put(Stormvine.Seed.class,     PotionOfLevitation.class);
			types.put(Sungrass.Seed.class,      PotionOfHealing.class);
			types.put(Swiftthistle.Seed.class,  PotionOfHaste.class);
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 3) {
				return false;
			}
			
			for (Item ingredient : ingredients){
				if (!(ingredient instanceof Plant.Seed
						&& ingredient.quantity() >= 1
						&& types.containsKey(ingredient.getClass()))){
					return false;
				}
			}
			return true;
		}
		
		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 0;
		}
		
		@SuppressWarnings({"unchecked"})
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			
			for (Item ingredient : ingredients){
				ingredient.quantity(ingredient.quantity() - 1);
			}
			
			ArrayList<Class<?extends Plant.Seed>> seeds = new ArrayList<>();
			for (Item i : ingredients) {
				if (!seeds.contains(i.getClass())) {
					seeds.add((Class<? extends Plant.Seed>) i.getClass());
				}
			}
			
			Potion result;
			
			if ( (seeds.size() == 2 && Random.Int(4) == 0)
					|| (seeds.size() == 3 && Random.Int(2) == 0)) {
				
				result = (Potion) Generator.randomUsingDefaults( Generator.Category.POTION );
				
			} else {
				result = Reflection.newInstance(types.get(Random.element(ingredients).getClass()));
				
			}
			
			if (seeds.size() == 1){
				result.identify();
			}

			while (result instanceof PotionOfHealing
					&& Random.Int(10) < Dungeon.LimitedDrops.COOKING_HP.count) {

				result = (Potion) Generator.randomUsingDefaults(Generator.Category.POTION);
			}
			
			if (result instanceof PotionOfHealing) {
				Dungeon.LimitedDrops.COOKING_HP.count++;
			}
			
			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			return new WndBag.Placeholder(ItemSpriteSheet.POTION_HOLDER){

				@Override
				public String name() {
					return Messages.get(Potion.SeedToPotion.class, "name");
				}
				
				@Override
				public String info() {
					return "";
				}
			};
		}
	}
}

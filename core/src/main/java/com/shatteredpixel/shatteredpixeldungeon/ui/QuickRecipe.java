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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.GreatWhiteSharkTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.OmnipotentDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.PetFood;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.SlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DefuseArtifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.LightningBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ThunderstormBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Feast;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.TurkeyFeast;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.CurseInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MagicalInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Recycle;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.TelekineticGrab;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.WildEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.items.TimeClock;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ChainWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.TeleportChainWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AggregateRailgun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualElementEagle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GooHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WoodenClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BouncySlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;

public class QuickRecipe extends Component {
	
	private final Recipe recipe;
	private ArrayList<Item> ingredients;
	
	private ArrayList<ItemSlot> inputs;
	private QuickRecipe.arrow arrow;
	private ItemSlot output;
	
	public QuickRecipe(Recipe.SimpleRecipe r){
		this(r, r.getIngredients(), r.sampleOutput(null));
	}
	
	public QuickRecipe(Recipe r, ArrayList<Item> inputs, final Item output) {
		
		recipe = r;
		ingredients = inputs;
		int cost = r.cost(inputs);
		boolean hasInputs = true;
		this.inputs = new ArrayList<>();
		for (final Item in : inputs) {
			anonymize(in);
			ItemSlot curr;
			curr = new ItemSlot(in) {
				{
					hotArea.blockLevel = PointerArea.NEVER_BLOCK;
				}

				@Override
				protected void onClick() {
					ShatteredPixelDungeon.scene().addToFront(new WndInfoItem(in));
				}
			};

			int quantity = 0;
			if (Dungeon.hero != null) {
				for (Item sim : r.findIngredients(Dungeon.hero.belongings, in)) {
					if (sim.getClass() != in.getClass() || sim.isIdentified()) quantity += sim.quantity();
				}
				if (quantity < in.quantity()) {
					curr.sprite.alpha(0.3f);
					hasInputs = false;
				}
			} else {
				hasInputs = false;
			}

			curr.showExtraInfo(false);
			add(curr);
			this.inputs.add(curr);
		}
		
		if (cost > 0) {
			arrow = new arrow(Icons.get(Icons.ARROW), cost);
			arrow.hardlightText(0x44CCFF);
		} else {
			arrow = new arrow(Icons.get(Icons.ARROW));
		}
		if (hasInputs) {
			arrow.icon.tint(1, 1, 0, 1);
			if (!(ShatteredPixelDungeon.scene() instanceof AlchemyScene)) {
				arrow.enable(false);
			}
		} else {
			arrow.icon.color(0, 0, 0);
			arrow.enable(false);
		}
		add(arrow);
		
		anonymize(output);
		this.output = new ItemSlot(output){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.scene().addToFront(new WndInfoItem(output));
			}
		};
		if (Dungeon.hero != null && !hasInputs){
			this.output.sprite.alpha(0.3f);
		}
		this.output.showExtraInfo(false);
		add(this.output);
		
		layout();
	}
	
	@Override
	protected void layout() {
		
		height = 16;
		width = 0;

		int padding = inputs.size() == 1 ? 8 : 0;

		for (ItemSlot item : inputs){
			item.setRect(x + width + padding, y, 16, 16);
			width += 16 + padding;
		}
		
		arrow.setRect(x + width, y, 14, 16);
		width += 14;
		
		output.setRect(x + width, y, 16, 16);
		width += 16;

		width += padding;
	}
	
	//used to ensure that un-IDed items are not spoiled
	private void anonymize(Item item){
		if (item instanceof Potion){
			((Potion) item).anonymize();
		} else if (item instanceof Scroll){
			((Scroll) item).anonymize();
		}
	}
	
	public class arrow extends IconButton {
		
		BitmapText text;
		
		public arrow(){
			super();
		}
		
		public arrow( Image icon ){
			super( icon );
		}
		
		public arrow( Image icon, int count ){
			super( icon );
			hotArea.blockLevel = PointerArea.NEVER_BLOCK;

			text = new BitmapText( Integer.toString(count), PixelScene.pixelFont);
			text.measure();
			add(text);
		}
		
		@Override
		protected void layout() {
			super.layout();
			
			if (text != null){
				text.x = x;
				text.y = y;
				PixelScene.align(text);
			}
		}
		
		@Override
		protected void onPointerUp() {
			icon.brightness(1f);
		}

		@Override
		protected void onClick() {
			super.onClick();
			
			//find the window this is inside of and close it
			Group parent = this.parent;
			while (parent != null){
				if (parent instanceof Window){
					((Window) parent).hide();
					break;
				} else {
					parent = parent.parent;
				}
			}
			
			((AlchemyScene)ShatteredPixelDungeon.scene()).populate(recipe, ingredients, Dungeon.hero.belongings);
		}
		
		public void hardlightText(int color ){
			if (text != null) text.hardlight(color);
		}
	}
	
	//gets recipes for a particular alchemy guide page
	//a null entry indicates a break in section
	public static ArrayList<QuickRecipe> getRecipes( int pageIdx ){
		ArrayList<QuickRecipe> result = new ArrayList<>();
		switch (pageIdx){
			case 0: default:
				result.add(new QuickRecipe( new Potion.SeedToPotion(), new ArrayList<>(Arrays.asList(new Plant.Seed.PlaceHolder().quantity(3))), new WndBag.Placeholder(ItemSpriteSheet.POTION_HOLDER){
					@Override
					public String name() {
						return Messages.get(Potion.SeedToPotion.class, "name");
					}

					@Override
					public String info() {
						return "";
					}
				}));
				return result;
			case 1:
				Recipe r = new Scroll.ScrollToStone();
				for (Class<?> cls : Generator.Category.SCROLL.classes){
					Scroll scroll = (Scroll) Reflection.newInstance(cls);
					if (!scroll.isKnown()) scroll.anonymize();
					ArrayList<Item> in = new ArrayList<Item>(Arrays.asList(scroll));
					result.add(new QuickRecipe( r, in, r.sampleOutput(in)));
				}
				return result;
			case 2:
				result.add(new QuickRecipe( new StewedMeat.oneMeat() ));
				result.add(new QuickRecipe( new StewedMeat.twoMeat() ));
				result.add(new QuickRecipe( new StewedMeat.threeMeat() ));
				//自定义：巨人之心煮熟 / 生火鸡肉煮熟（1个、3个）
				result.add(new QuickRecipe( new GiantHeart.cookGiantHeart() ));
				result.add(new QuickRecipe( new RawTurkeyMeat.oneTurkey() ));
				result.add(new QuickRecipe( new RawTurkeyMeat.threeTurkey() ));
				//自定义：熟大虾（生日彩蛋：大虾 + 1 能量 → 熟大虾）
				result.add(new QuickRecipe( new BigShrimp.CookRecipe() ));
				result.add(null);
				result.add(new QuickRecipe( new MeatPie.Recipe(),
						new ArrayList<Item>(Arrays.asList(new Pasty(), new Food(), new MysteryMeat.PlaceHolder())),
						new MeatPie()));
				result.add(null);
				result.add(new QuickRecipe( new HoneyPie.Recipe() ));
				result.add(new QuickRecipe( new HoneyBeef.Recipe() ));
				result.add(new QuickRecipe( new Feast.Recipe() ));
				//自定义：火鸡大餐（熟火鸡肉+土豆+破碎蜂蜜罐）
				result.add(new QuickRecipe( new TurkeyFeast.Recipe() ));
				result.add(null);
				result.add(new QuickRecipe( new Blandfruit.CookFruit(),
						new ArrayList<>(Arrays.asList(new Blandfruit(), new Plant.Seed.PlaceHolder())),
						new Blandfruit(){

							public String name(){
								return Messages.get(Blandfruit.class, "cooked");
							}
							
							@Override
							public String info() {
								return "";
							}
						}));
				result.add(null);
				//自定义：宠物饲料（粘液球 + 任意食物）
				//占位符必须覆写 name()：WndBag.Placeholder.name() 返回 null，
				//点击输入槽打开 WndInfoItem 时 titleCase(null) 会 NPE 崩溃（BUG 203）
				result.add(new QuickRecipe( new PetFood.Recipe(),
						new ArrayList<Item>(Arrays.asList(new SlimeBall(), new WndBag.Placeholder(ItemSpriteSheet.FOOD_HOLDER){
							@Override
							public String name() {
								return Messages.get(PetFood.class, "recipe_food");
							}

							@Override
							public String info() {
								return "";
							}
						})),
						new PetFood().quantity(2)));
				result.add(null);
				//自定义炼金能量配方：升级套件→升级卷轴；小魔法斗篷(吸满3)→星夜斗篷
				result.add(new QuickRecipe( new UpgradeKit.Recipe() ));
				result.add(new QuickRecipe( new SmallMagicCloak.Recipe(),
						new ArrayList<Item>(Arrays.asList(new SmallMagicCloak())),
						new StarNightCloak()));
				result.add(null);
				//异蛇之眼 +1能量 → 困惑之眼（2026-10-25 蛇王注释需求）
				result.add(new QuickRecipe( new com.shatteredpixel.shatteredpixeldungeon.items.ConfusionEye.Recipe() ));
				return result;
			case 3:
				r = new ExoticPotion.PotionToExotic();
				for (Class<?> cls : Generator.Category.POTION.classes){
					Potion pot = (Potion) Reflection.newInstance(cls);
					ArrayList<Item> in = new ArrayList<>(Arrays.asList(pot));
					Item out = r.sampleOutput(in);
					//无 exotic 映射的药水跳过，避免空输出配方
					if (out != null) result.add(new QuickRecipe( r, in, out));
				}
				return result;
			case 4:
				r = new ExoticScroll.ScrollToExotic();
				for (Class<?> cls : Generator.Category.SCROLL.classes){
					Scroll scroll = (Scroll) Reflection.newInstance(cls);
					ArrayList<Item> in = new ArrayList<>(Arrays.asList(scroll));
					Item out = r.sampleOutput(in);
					if (out != null) result.add(new QuickRecipe( r, in, out));
				}
				return result;
			case 5:
				r = new Bomb.EnhanceBomb();
				int i = 0;
				for (Class<?> cls : Bomb.EnhanceBomb.validIngredients.keySet()){
					if (i == 2){
						result.add(null);
						i = 0;
					}
					Item item = (Item) Reflection.newInstance(cls);
					ArrayList<Item> in = new ArrayList<>(Arrays.asList(new Bomb(), item));
					result.add(new QuickRecipe( r, in, r.sampleOutput(in)));
					i++;
				}
				//闪电炸弹：炸弹 + 电击符石（2 能量，落地当回合爆炸 + 闪电链）
				result.add(null);
				result.add(new QuickRecipe( new LightningBomb.CraftRecipe() ));
				//雷暴炸弹：闪电炸弹 + 雷鸣魔药（5 能量，闪电炸弹强化版）
				result.add(new QuickRecipe( new ThunderstormBomb.CraftRecipe() ));
				return result;
			case 6:
				result.add(new QuickRecipe( new LiquidMetal.Recipe(),
						new ArrayList<Item>(Arrays.asList(new MissileWeapon.PlaceHolder())),
						new LiquidMetal()));
				result.add(new QuickRecipe( new ArcaneResin.Recipe(),
						new ArrayList<Item>(Arrays.asList(new Wand.PlaceHolder())),
						new ArcaneResin()));
				return result;
			case 7:
				result.add(new QuickRecipe(new UnstableBrew.Recipe(), new ArrayList<>(Arrays.asList(new Potion.PlaceHolder(), new  Plant.Seed.PlaceHolder())), new UnstableBrew()));
				result.add(new QuickRecipe(new CausticBrew.Recipe()));
				result.add(new QuickRecipe(new BlizzardBrew.Recipe()));
				result.add(new QuickRecipe(new ShockingBrew.Recipe()));
				result.add(new QuickRecipe(new InfernalBrew.Recipe()));
				result.add(new QuickRecipe(new AquaBrew.Recipe()));
				result.add(null);
				result.add(null);
				result.add(new QuickRecipe(new ElixirOfHoneyedHealing.Recipe()));
				result.add(new QuickRecipe(new ElixirOfAquaticRejuvenation.Recipe()));
				result.add(new QuickRecipe(new ElixirOfArcaneArmor.Recipe()));
				result.add(new QuickRecipe(new ElixirOfIcyTouch.Recipe()));
				result.add(new QuickRecipe(new ElixirOfToxicEssence.Recipe()));
				result.add(new QuickRecipe(new ElixirOfDragonsBlood.Recipe()));
				result.add(new QuickRecipe(new ElixirOfFeatherFall.Recipe()));
				result.add(new QuickRecipe(new ElixirOfMight.Recipe()));
				return result;
			case 8:
				result.add(new QuickRecipe(new UnstableSpell.Recipe(), new ArrayList<>(Arrays.asList(new Scroll.PlaceHolder(), new  Runestone.PlaceHolder())), new UnstableSpell()));
				result.add(new QuickRecipe(new WildEnergy.Recipe()));
				result.add(new QuickRecipe(new TelekineticGrab.Recipe()));
				result.add(new QuickRecipe(new PhaseShift.Recipe()));
				if (!PixelScene.landscape()) result.add(null);
				result.add(null);
				result.add(new QuickRecipe(new Alchemize.Recipe(), new ArrayList<>(Arrays.asList(new Plant.Seed.PlaceHolder(), new Runestone.PlaceHolder())), new Alchemize().quantity(8)));
				result.add(new QuickRecipe(new CurseInfusion.Recipe()));
				result.add(new QuickRecipe(new MagicalInfusion.Recipe()));
				result.add(new QuickRecipe(new Recycle.Recipe()));
				if (!PixelScene.landscape()) result.add(null);
				result.add(null);
				result.add(new QuickRecipe(new ReclaimTrap.Recipe()));
				result.add(new QuickRecipe(new SummonElemental.Recipe()));
				result.add(new QuickRecipe(new BeaconOfReturning.Recipe()));
				return result;
			case 9:
				//模组新增「武器合成」页：全部装备类炼金配方（近战武器 → 法杖/投掷 → 护甲）
				result.add(new QuickRecipe( new HeroHolySword.Recipe(),
						new ArrayList<Item>(Arrays.asList(new BrokenSwordHilt(), new BrokenBlade())),
						new HeroHolySword()));
				result.add(new QuickRecipe( new MeatStick.CraftRecipe(),
						new ArrayList<Item>(Arrays.asList(new WoodenClub(), new ChargrilledMeat().quantity(2))),
						new MeatStick()));
				result.add(new QuickRecipe( new AggregateRailgun.Recipe(),
						new ArrayList<Item>(Arrays.asList(new ElectromagneticGun(), new PinkElectromagneticGun())),
						new AggregateRailgun()));
				//双元素之鹰：冰霜沙漠之鹰 + 火焰沙漠之鹰 + 升级套件（25 能量，等级相加，词条随机）
				result.add(new QuickRecipe( new DualElementEagle.Recipe(),
						new ArrayList<Item>(Arrays.asList(new FrostDesertEagle(), new FlameDesertEagle(), new UpgradeKit())),
						new DualElementEagle()));
				//大白鲨锯齿匕首：大白鲨之牙 + 任意匕首类（20 能量，产物 0 级独立武器）
				//占位符必须覆写 name()：WndBag.Placeholder.name() 返回 null 会 NPE（BUG 203）
				result.add(new QuickRecipe( new GreatWhiteSharkDagger.CraftRecipe(),
						new ArrayList<Item>(Arrays.asList(new GreatWhiteSharkTooth(), new WndBag.Placeholder(ItemSpriteSheet.DAGGER){
							@Override
							public String name() {
								return Messages.get(GreatWhiteSharkDagger.class, "recipe_dagger");
							}

							@Override
							public String info() {
								return "";
							}
						})),
						new GreatWhiteSharkDagger()));
				result.add(new QuickRecipe( new GooHammer.CraftRecipe(),
						new ArrayList<Item>(Arrays.asList(new GooHammer(), new GooBlob())),
						new GooHammer()));
				//全能词典：新华字典 + 超级卷轴（20 能量）
				result.add(new QuickRecipe( new OmnipotentDictionary.Recipe(),
						new ArrayList<Item>(Arrays.asList(new XinhuaDictionary(), new SuperScroll())),
						new OmnipotentDictionary()));
				result.add(null);
				result.add(new QuickRecipe( new TeleportChainWand.Recipe(),
						new ArrayList<Item>(Arrays.asList(new ChainWand(), new StoneOfBlink(), new Fadeleaf.Seed())),
						new TeleportChainWand()));
				result.add(new QuickRecipe( new BouncySlimeBall.Recipe()));
				result.add(null);
				result.add(new QuickRecipe( new SmallMagicCloak.Recipe(),
						new ArrayList<Item>(Arrays.asList(new SmallMagicCloak())),
						new StarNightCloak()));
				result.add(new QuickRecipe( new OmniGemAdaptArmor.Recipe(),
						new ArrayList<Item>(Arrays.asList(new PrismaticArmor(), new UnstableSpell(), new TimeClock())),
						new OmniGemAdaptArmor()));
				//拆包神器：拆弹包 + 水爆魔药 + 升级套件（20 能量）
				result.add(new QuickRecipe( new DefuseArtifact.Recipe(),
						new ArrayList<Item>(Arrays.asList(new DefuseKit(), new AquaBrew(), new UpgradeKit())),
						new DefuseArtifact()));
				return result;
		}
	}
	
}

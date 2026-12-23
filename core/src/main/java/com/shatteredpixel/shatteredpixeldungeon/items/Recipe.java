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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Feast;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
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
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AdaptiveBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.BarrierPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.CorrosionPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.InfernalElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfIncentive;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfLesserClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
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
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BouncySlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public abstract class Recipe {
	
	public abstract boolean testIngredients(ArrayList<Item> ingredients);
	
	public abstract int cost(ArrayList<Item> ingredients);
	
	public abstract Item brew(ArrayList<Item> ingredients);
	
	public abstract Item sampleOutput(ArrayList<Item> ingredients);

	/** Shared by quick recipes, automatic filling and repeat. Keep real stacks distinct. */
	public ArrayList<Item> findIngredients(Belongings inventory, Item input) {
		ArrayList<Item> found = inventory.getAllSimilar(input);
		if (!(input instanceof Potion) || input instanceof Potion.PlaceHolder) return found;

		if (this instanceof ExoticPotion.PotionToExotic) {
			// Repeating an unknown potion chosen by hand must only match that same stack type.
			// The guide anonymizes its templates, so it must only pick known stock.
			if (!input.isIdentified()) return found;
		} else if (!(this instanceof SimpleRecipe || this instanceof Bomb.EnhanceBomb)) {
			return found;
		}
		for (int i = found.size() - 1; i >= 0; i--) {
			if (!found.get(i).isIdentified()) found.remove(i);
		}
		if (this instanceof SimpleRecipe && ((SimpleRecipe) this).strictInputs) return found;

		// Prefer the requested kind. Never expose an unidentified replacement via the guide.
		Class<?> base = HomePotionCompat.baseClass(input);
		for (Item item : inventory) {
			if (item instanceof Potion && item.getClass() != input.getClass() && item.isIdentified()
					&& HomePotionCompat.matches(item, base) && inventory.contains(item) && usableInRecipe(item)) {
				found.add(item);
			}
		}
		return found;
	}
	
	//subclass for the common situation of a recipe with static inputs and outputs
	public static abstract class SimpleRecipe extends Recipe {
		
		//*** These elements must be filled in by subclasses
		protected Class<?extends Item>[] inputs; //each class should be unique
		protected int[] inQuantity;
		
		protected int cost;
		
		protected Class<?extends Item> output;
		protected int outQuantity;
		/** true = 原料必须精确匹配（新药水配方用，避免用新药水再造同类新药水） */
		protected boolean strictInputs = false;
		//***
		
		//gets a simple list of items based on inputs
		public ArrayList<Item> getIngredients() {
			ArrayList<Item> result = new ArrayList<>();
			for (int i = 0; i < inputs.length; i++) {
				Item ingredient = Reflection.newInstance(inputs[i]);
				ingredient.quantity(inQuantity[i]);
				result.add(ingredient);
			}
			return result;
		}
		
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			
			int[] needed = inQuantity.clone();
			
			for (Item ingredient : ingredients){
				if (!ingredient.isIdentified()) return false;
				for (int i = 0; i < inputs.length; i++){
					if (strictInputs ? ingredient.getClass() == inputs[i] : HomePotionCompat.matches(ingredient, inputs[i])){
						needed[i] -= ingredient.quantity();
						break;
					}
				}
			}
			
			for (int i : needed){
				if (i > 0){
					return false;
				}
			}
			
			return true;
		}
		
		public int cost(ArrayList<Item> ingredients){
			return cost;
		}
		
		@Override
		public Item brew(ArrayList<Item> ingredients) {
			//家园 v7 兜底（2026-12-04）：未解锁的家园药水/卷轴禁止在任何路径合成出实体，
			//不消耗材料。正常 UI 流程已被 findRecipes/available() 过滤，此处防其他入口绕过。
			if (outputLocked( this )) return null;
			if (!testIngredients(ingredients)) return null;
			
			int[] needed = inQuantity.clone();
			
			for (Item ingredient : ingredients){
				for (int i = 0; i < inputs.length; i++) {
					if ((strictInputs ? ingredient.getClass() == inputs[i] : HomePotionCompat.matches(ingredient, inputs[i]))
							&& needed[i] > 0) {
						if (needed[i] <= ingredient.quantity()) {
							ingredient.quantity(ingredient.quantity() - needed[i]);
							needed[i] = 0;
						} else {
							needed[i] -= ingredient.quantity();
							ingredient.quantity(0);
						}
					}
				}
			}
			
			//sample output and real output are identical in this case.
			return sampleOutput(null);
		}
		
		//ingredients are ignored, as output doesn't vary
		public Item sampleOutput(ArrayList<Item> ingredients){
			try {
				Item result = Reflection.newInstance(output);
				result.quantity(outQuantity);
				return result;
			} catch (Exception e) {
				ShatteredPixelDungeon.reportException( e );
				return null;
			}
		}
	}
	
	
	//*******
	// Static members
	//*******

	private static Recipe[] variableRecipes = new Recipe[]{
			//none for now
	};

	/**
	 * 家园 v7 兜底判定（2026-12-04）：配方产物是否为「未解锁的家园药水/卷轴」。
	 * true = 禁止合成。SimpleRecipe.brew() 出口与 AlchemyScene.combine() 消耗前均调用，
	 * 确保即使未来出现绕过 findRecipes 的新入口，锁定产物也无法实体化。
	 */
	public static boolean outputLocked( Recipe recipe ){
		return recipe instanceof SimpleRecipe
				&& !com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks
						.isUnlocked( ((SimpleRecipe)recipe).output );
	}
	
	private static Recipe[] oneIngredientRecipes = new Recipe[]{
		new Scroll.ScrollToStone(),
		new ExoticPotion.PotionToExotic(),
		new ExoticScroll.ScrollToExotic(),
		new ArcaneResin.Recipe(),
		new LiquidMetal.Recipe(),
		new BlizzardBrew.Recipe(),
		new InfernalBrew.Recipe(),
		new AquaBrew.Recipe(),
		new ShockingBrew.Recipe(),
		new ElixirOfDragonsBlood.Recipe(),
		new ElixirOfIcyTouch.Recipe(),
		new ElixirOfToxicEssence.Recipe(),
		new ElixirOfMight.Recipe(),
		new ElixirOfFeatherFall.Recipe(),
		new MagicalInfusion.Recipe(),
		new BeaconOfReturning.Recipe(),
		new PhaseShift.Recipe(),
		new Recycle.Recipe(),
		new TelekineticGrab.Recipe(),
		new SummonElemental.Recipe(),
		new StewedMeat.oneMeat(),
		new TrinketCatalyst.Recipe(),
		new Trinket.UpgradeTrinket(),
		new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperEvolutionRecipe(),
		new UpgradeKit.Recipe(),
		new BouncySlimeBall.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak.Recipe(),  //小魔法斗篷(吸满3)+15能量→星夜斗篷
		new GiantHeart.cookGiantHeart(),
		new com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat.oneTurkey(),  //生火鸡肉+2能量→熟火鸡肉
		new com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp.CookRecipe(),  //生日彩蛋：大虾+1能量→熟大虾
		new com.shatteredpixel.shatteredpixeldungeon.items.ConfusionEye.Recipe(),  //异蛇之眼+1能量→困惑之眼（2026-10-25 蛇王注释需求）
		//家园药水配置（2026-11-19）：原版药水+1能量→新药水
		new CorrosionPotion.Recipe(),
		new SwampPotion.Recipe(),
		new AnestheticPotion.Recipe(),
		new BarrierPotion.Recipe(),
		new AdaptiveBrew.Recipe(),
		new InfernalElixir.Recipe(),
		new ToxicRingElixir.Recipe(),
		new MireBrew.Recipe(),
		//火焰护盾合剂：火焰药水 + 8 能量
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.home.FlameShieldBrew.Recipe(),
		//家园沼泽合剂：沼泽药水 + 15 能量 → 沼泽合剂（召唤沼泽巨兽）
		new SwampBrew.Recipe(),
		//家园卷轴：原版卷轴 + 1 能量 → 新卷轴
		new ScrollOfIncentive.Recipe(),
		new ScrollOfLesserClone.Recipe(),
		new ScrollOfPerfectClone.Recipe(),
		//2026-11-23 第四期：冰爆药水（冰霜药水 + 1 能量）、露水魔药（水爆魔药配方，产出 4 个）、钻地卷轴（探地卷轴 + 1 能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.home.IceBlastPotion.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.home.DewBrew.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfDigging.Recipe(),
		//2026-12-02：潜伏药水（隐身药水）、群勃龙药剂（力量药剂）、震地卷轴（探地卷轴）
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfLurking.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfTrenbolone.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfEarthquake.Recipe()
	};
	
	private static Recipe[] twoIngredientRecipes = new Recipe[]{
		// Alchemy detaches one GooBlob per slot. Keep the stacked route above too.
		new BouncySlimeBall.Recipe(),
		new Blandfruit.CookFruit(),
		new Bomb.EnhanceBomb(),
		//闪电炸弹：炸弹 + 电击符石（2 能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.bombs.LightningBomb.CraftRecipe(),
		//雷暴炸弹：闪电炸弹 + 雷鸣魔药（5 能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.bombs.ThunderstormBomb.CraftRecipe(),
		new UnstableBrew.Recipe(),
		new CausticBrew.Recipe(),
		new ElixirOfArcaneArmor.Recipe(),
		new ElixirOfAquaticRejuvenation.Recipe(),
		new ElixirOfHoneyedHealing.Recipe(),
		new UnstableSpell.Recipe(),
		new Alchemize.Recipe(),
		new CurseInfusion.Recipe(),
		new ReclaimTrap.Recipe(),
		new WildEnergy.Recipe(),
		new StewedMeat.twoMeat(),
		new HoneyPie.Recipe(),
		new HoneyBeef.Recipe(),
		new HeroHolySword.Recipe(),
		//肉棒：木棒/普通长矛 + 两个任意熟肉类食品 + 5 炼金能量（自定义判定，可放 2~3 件）
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.CraftRecipe(),
		//宠物饲料：粘液球 + 任意食物（灵魂碎片/巨人之心/熟巨人之心除外）
		new PetFood.Recipe(),
		//全能词典：新华字典 + 超级卷轴（20 炼金能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.OmnipotentDictionary.Recipe(),
		//聚合电磁枪：电磁枪 + 粉色电磁枪（12 炼金能量，等级合并）
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AggregateRailgun.Recipe(),
		//大白鲨锯齿匕首：大白鲨之牙 + 任意匕首类（20 炼金能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger.CraftRecipe(),
		//粘咕重锤 + 粘咕球（2 炼金能量）：降低技能伤害，延长腐蚀淤泥并增加结算回合
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GooHammer.CraftRecipe()
	};

	private static Recipe[] threeIngredientRecipes = new Recipe[]{
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.FusionRecipe(),
		new Potion.SeedToPotion(),
		new StewedMeat.threeMeat(),
		new MeatPie.Recipe(),
		new Feast.Recipe(),
		new com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat.threeTurkey(),  //3生火鸡肉+2能量→3熟火鸡肉
		//肉棒：武器 + 两种各 1 个熟肉（与 twoIngredientRecipes 同一实例，覆盖 3 件放法）
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.CraftRecipe(),
		//火鸡大餐：熟火鸡肉 + 土豆 + 破碎蜂蜜罐
		new com.shatteredpixel.shatteredpixeldungeon.items.food.TurkeyFeast.Recipe(),
		//传送锁链法杖：锁链法杖 + 闪现符石 + 消逝之种（保留原法杖强化等级）
		new com.shatteredpixel.shatteredpixeldungeon.items.wands.TeleportChainWand.Recipe(),
		//万能宝石适应之甲：全能甲 + 无序结晶 + 时间之钟 + 30 能量（需已解锁）
		new com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.Recipe(),
		//双元素之鹰：冰霜沙漠之鹰 + 火焰沙漠之鹰 + 升级套件（25 能量，等级相加，词条随机）
		new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualElementEagle.Recipe(),
		//拆包神器：拆弹包 + 水爆魔药 + 升级套件（20 能量）
		new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DefuseArtifact.Recipe()
	};
	
	public static ArrayList<Recipe> findRecipes(ArrayList<Item> ingredients){

		ArrayList<Recipe> result = new ArrayList<>();

		for (Recipe recipe : variableRecipes){
			if (available(recipe) && recipe.testIngredients(ingredients)){
				result.add(recipe);
			}
		}

		if (ingredients.size() == 1){
			for (Recipe recipe : oneIngredientRecipes){
				if (available(recipe) && recipe.testIngredients(ingredients)){
					result.add(recipe);
				}
			}
			
		} else if (ingredients.size() == 2){
			for (Recipe recipe : twoIngredientRecipes){
				if (available(recipe) && recipe.testIngredients(ingredients)){
					result.add(recipe);
				}
			}
			
		} else if (ingredients.size() == 3){
			for (Recipe recipe : threeIngredientRecipes){
				if (available(recipe) && recipe.testIngredients(ingredients)){
					result.add(recipe);
				}
			}
		}
		
		return result;
	}

	/** 家园 v7：未解锁的新药水/卷轴不显示炼金配方 */
	private static boolean available( Recipe recipe ){
		if (recipe instanceof SimpleRecipe){
			return com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks
					.isUnlocked( ((SimpleRecipe)recipe).output );
		}
		return true;
	}
	
	public static boolean usableInRecipe(Item item){
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre
				&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.LastLyre)) {
			return true;
		}
		//破损剑柄/破损刃：任意状态（未鉴定/诅咒也可）均可入锅，用于合成英雄圣剑
		if (item instanceof BrokenSwordHilt || item instanceof BrokenBlade){
			return true;
		}
		//小魔法斗篷：允许入锅（吸满3根法杖后由 SmallMagicCloak.Recipe 判定转化；需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak){
			return item.cursedKnown && !item.cursed;
		}
		//电磁枪体系：允许入锅（聚合电磁枪配方；需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun){
			return item.cursedKnown && !item.cursed;
		}
		//全能护甲：允许入锅（万能宝石适应之甲配方；需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor){
			return item.cursedKnown && !item.cursed;
		}
		//肉棒炼金配方：木棒 / 普通长矛允许入锅（需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WoodenClub
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSpear){
			return item.cursedKnown && !item.cursed;
		}
		//双元素之鹰配方：冰霜/火焰沙漠之鹰允许入锅（与配方判定一致：需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle){
			return item.isIdentified() && !item.cursed;
		}
		//大白鲨锯齿匕首配方：大白鲨之牙 + 任意匕首类（匕首需已鉴定、未诅咒）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.GreatWhiteSharkTooth){
			return true;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger.isDagger(item)){
			return item.isIdentified() && !item.cursed;
		}
		//only upgradeable thrown weapons and wands allowed among equipment items
		if (item instanceof EquipableItem){
			return item.cursedKnown && !item.cursed &&
					item instanceof MissileWeapon && item.isUpgradable();
		} else if (item instanceof Wand) {
			return item.cursedKnown && !item.cursed;
		} else {
			//other items can be unidentified, but not cursed
			return !item.cursed;
		}
	}
}



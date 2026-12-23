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

package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Honeypot;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.MaintenanceKit;
import com.shatteredpixel.shatteredpixeldungeon.items.SnakeEye;
import com.shatteredpixel.shatteredpixeldungeon.items.Stylus;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ArmorOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.NecromancerArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StrongmanArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ZealotArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyChestArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AssassinLightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.FragileMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.IntactMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DiamondArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.FireAuraArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ArcaneBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Firebomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FlashBangBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.HolyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.LightningBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ShrapnelBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ThunderstormBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.WoollyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.consumables.MechCore;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Berry;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Blandfruit;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Feast;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GreenCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.BlueCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GrayCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RedCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.LimeCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.BlackCapsule;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Potato;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SupplyRation;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.BlackKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfTempStrength;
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
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.VaultBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.BowFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.BrokenElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.BrokenHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.BrokenStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.CloakScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.NecromancerRemains;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.SealShard;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.TornPage;
import com.shatteredpixel.shatteredpixeldungeon.items.remains.TornSectNote;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMystery;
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
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BouncySlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;

//For items, but includes a few item-like effects, such as enchantments
public enum Catalog {

	//EQUIPMENT
	MELEE_WEAPONS,
	ARMOR,
	ENCHANTMENTS,
	GLYPHS,
	THROWN_WEAPONS,
	WANDS,
	RINGS,
	ARTIFACTS,
	TRINKETS,
	GEMS,
	MISC_EQUIPMENT,

	//CONSUMABLES
	POTIONS,
	SEEDS,
	SCROLLS,
	STONES,
	FOOD,
	EXOTIC_POTIONS,
	EXOTIC_SCROLLS,
	BOMBS,
	TIPPED_DARTS,
	BREWS_ELIXIRS,
	SPELLS,
	MISC_CONSUMABLES;

	//tracks whether an item has been collected while identified
	private final LinkedHashMap<Class<?>, Boolean> seen = new LinkedHashMap<>();
	//tracks upgrades spent for equipment, uses for consumables
	private final LinkedHashMap<Class<?>, Integer> useCount = new LinkedHashMap<>();
	
	public Collection<Class<?>> items(){
		return seen.keySet();
	}

	//should only be used when initializing
	private void addItems( Class<?>... items){
		for (Class<?> item : items){
			seen.put(item, false);
			useCount.put(item, 0);
		}
	}

	//should only be used when initializing：剔除因共用掉落池而被连带注册、但归类不属本页的物品
	private void removeItem( Class<?> item){
		seen.remove(item);
		useCount.remove(item);
	}

	/**
	 * 2026-11-03 玩家口径：近战武器图鉴按阶数升序重排（仅初始化时调用一次）。
	 * LinkedHashMap 整体重建 = 稳定排序：同阶武器保持原注册顺序；阶数取自实例化的 MeleeWeapon.tier，
	 * 非近战类/实例化失败的条目排最后（防御性兜底，正常不应出现）。
	 */
	private void sortByTier(){
		java.util.ArrayList<Class<?>> sorted = new java.util.ArrayList<>(seen.keySet());
		sorted.sort( java.util.Comparator.comparingInt( Catalog::meleeTierOf ) );
		LinkedHashMap<Class<?>, Boolean> newSeen = new LinkedHashMap<>();
		LinkedHashMap<Class<?>, Integer> newUse = new LinkedHashMap<>();
		for (Class<?> cls : sorted){
			newSeen.put( cls, seen.get( cls ) );
			newUse.put( cls, useCount.get( cls ) );
		}
		seen.clear();
		seen.putAll( newSeen );
		useCount.clear();
		useCount.putAll( newUse );
	}

	private static int meleeTierOf( Class<?> cls ){
		try {
			Object item = com.watabou.utils.Reflection.newInstance( cls );
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon){
				return ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon) item).tier;
			}
			return 99;
		} catch (Throwable t){
			return 99;
		}
	}

	public String title(){
		return Messages.get(this, name() + ".title");
	}

	public int totalItems(){
		return seen.size();
	}

	public int totalSeen(){
		int seenTotal = 0;
		for (boolean itemSeen : seen.values()){
			if (itemSeen) seenTotal++;
		}
		return seenTotal;
	}

	static {

		MELEE_WEAPONS.addItems(Generator.Category.WEP_T1.classes);
		MELEE_WEAPONS.addItems(Generator.Category.WEP_T2.classes);
		//弹力粘液球为投掷武器（仅落在WEP_T2掉落池），从近战分类剔除，归入投掷武器分类
		MELEE_WEAPONS.removeItem(BouncySlimeBall.class);
		MELEE_WEAPONS.addItems(Generator.Category.WEP_T3.classes);
		//电磁枪 / 粉色电磁枪：远程特殊武器（与灵能弓同列「杂项装备」），从近战分类剔除
		MELEE_WEAPONS.removeItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun.class);
		MELEE_WEAPONS.removeItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun.class);
		MELEE_WEAPONS.addItems(Generator.Category.WEP_T4.classes);
		MELEE_WEAPONS.addItems(Generator.Category.WEP_T5.classes);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.LastLyre.class);
		MELEE_WEAPONS.addItems(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart.class
		);
		//亡灵术士专属武器（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(DarkStaff.class, RitualDagger.class);
		//成长之矛：1阶成长型近战武器（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(GrowthSpear.class);
		//花园剑系武器（塞尔达之剑/一把普通的剑/精钢剑/精钢砍刀/锯刃血剑）：随池自动注册，此处兜底显式登记
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.class);
		//锈蚀小刀：狂热信徒初始武器（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger.class);
		//巨型阔剑：巨剑守卫专属掉落（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantBroadsword.class);
		//巨型双刃斧：刑天专属掉落 + 21~24层宝箱极低概率（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe.class);
		//破损剑柄 + 英雄圣剑：炼金合成/破损系列专属（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword.class); //神圣之剑（传说武器，仅一阶入掉落池，需单独注册）
		//海神三叉戟：不完整的海神三叉戟升阶产物（不在任何掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PoseidonTrident.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword.class); //黑暗之剑（变怪物挑战·黑暗骑士兽人专属，三阶）
		//小水晶盾牌：水晶螃蟹专属掉落（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield.class);
		//盈能火炮：5阶近战（带射程），由"5阶投掷武器点位"10%/女猎手20%改写产出，不在常规近战池
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon.class);
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield.class); //普通小木盾（1阶近战）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword.class); //词缀之剑（达成「新华字典」成就后，BOSS层刷新；不在常规掉落池）
		//双月刃 / 双华月刃：月刃合并与升级套件转化产物（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade.class);
		//终结者钻头（2026-10-14）：终结者变身专属临时武器（不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TerminatorDrill.class);
		//福星剑（2026-10-16）：福星系统专属 1 阶近战（种子判定掉落，每局至多 1 把，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LuckyStarSword.class);
		//亚托克斯之剑（2026-11-11）：克苏鲁武器解锁池专属 6 阶近战（不在任何常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class);
		//忍者刮刀（2026-10-17）：2 阶近战（鼠王宝库金宝箱 5% / 商店 7% 产出；2026-10-21 起所有 2 阶近战掉落点 12% 改写，不在常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NinjaScraper.class);
		//臻冰之棒（2026-10-19）：5 阶近战·变怪物挑战·雪山大脚怪形态专属武器（自带寒霜附魔，不在任何掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod.class);
		//君王之剑（2026-10-25）：剑仙开局主剑，不进掉落池、控制台不可刷（CONSENSUS Q12），图鉴仍需登记
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword.class);
		//工程铲 / 工程斧（2026-11-23）：机关师 M5 初始装备，不进随机掉落池，图鉴需单独登记
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringShovel.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringAxe.class);
		//肉棒（2026-11-01）：仅炼金合成、不参与任何掉落，图鉴需单独注册
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.class);
		//大白鲨锯齿匕首（2026-11-10）：仅炼金合成（牙齿+任意匕首类），不参与任何掉落与嬗变，图鉴需单独注册
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger.class);
		//粘咕重锤：击杀第 5 层BOSS粘咕 50% 专属掉落（已移出 4 阶常规掉落池，需单独注册进图鉴）
		MELEE_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GooHammer.class);
		//2026-11-03 玩家口径：近战武器图鉴按阶数升序排列（1阶→5阶，同阶保持原注册顺序）
		MELEE_WEAPONS.sortByTier();
		ARMOR.addItems(Generator.Category.ARMOR.classes);
		ARMOR.addItems(ArmorOfChange.class); //变化之甲：仅深层低概率生成，需单独注册
		ARMOR.addItems(SlimeArmor.class); //史莱姆护甲：仅超巨型史莱姆BOSS额外掉落
		ARMOR.addItems(LionHelmet.class, RattanArmor.class, KnightPlateArmor.class,
				EnergyChestArmor.class, AssassinLightArmor.class); //新增5件自定义护甲：掉落池/商店等常规出现
		ARMOR.addItems(WitchCloak.class, FragileMail.class, IntactMail.class,
				BloodTyrantArmor.class); //新增4件自定义护甲：魔女斗篷/锁链甲/霸王血铠
		ARMOR.addItems(BoulderArmor.class, DiamondArmor.class); //新增2件5阶自定义护甲：巨石之甲/钻石甲
		ARMOR.addItems(FireAuraArmor.class, ProjectileGuardArmor.class, PrismaticArmor.class); //新增3件自定义护甲：赤炎小甲/反弹射物护甲/全能护甲
		ARMOR.addItems(NecromancerArmor.class, StrongmanArmor.class, ZealotArmor.class); //三职业专属甲：亡灵术士/大力士/狂热信徒（不在常规掉落池，需单独注册）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.ElementalElfArmor.class); //元素精灵专属甲（不在常规掉落池，需单独注册）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightArmor.class); //骑士初始专属甲（不在常规掉落池）
		ARMOR.addItems(SmallMagicCloak.class, StarNightCloak.class, CosmicCloak.class); //魔法斗篷三件套（含炼金/升级套件转化产物）
		//不朽斗篷（4阶，常规掉落/种子判定掉落）与始祖不朽斗篷（5阶，进化形态，不进掉落池）——图鉴需双双登记
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.AncestorImmortalCloak.class);
		ARMOR.addItems(MedievalKnightArmor.class); //中世纪骑士铠甲：3阶常规掉落池
		ARMOR.addItems(OstanHeavyArmor.class); //奥斯坦重甲：营地500金解锁后进5阶掉落池
		ARMOR.addItems(MagicPlateArmor.class); //魔法板甲：营地300金解锁后进3阶掉落池（图鉴常驻可查）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.KarateRobe.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.class); //成就解锁武器系统·空手道布衣/跆拳道黑袍（达成「空手道」后分别进1/5阶掉落池）
		ARMOR.addItems(PaladinArmor.class); //圣骑士铠甲：牧师用升级套件转化中世纪骑士铠甲获得（不在常规掉落池）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor.class); //黑暗骑士之甲：仅黑暗骑士兽人掉落/祭坛1%（不在常规掉落池）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.JianXianArmor.class); //剑仙甲：王冠赋能获得，仅图鉴/控制台（343）可查
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.class); //克苏鲁系五件护甲（2026-10-29）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.class); //三件一阶护甲（2026-11-03）：多兰/水流/寒冰（寒冰为2阶，仅冰原掉落）
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.GhostClothArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.SaviorArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.class); //僵尸线四甲（2026-11-03）：幽魂布甲/救主之甲/僵尸之甲/不死之甲
		ARMOR.addItems(com.shatteredpixel.shatteredpixeldungeon.items.armor.GargoylePlateArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.PerfectLifeCrystalArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class,
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HighExplosiveArmor.class); //护甲与弓箭手任务十件（2026-11-18）

		THROWN_WEAPONS.addItems(Generator.Category.MIS_T1.classes);
		THROWN_WEAPONS.addItems(Generator.Category.MIS_T2.classes);
		THROWN_WEAPONS.addItems(Generator.Category.MIS_T3.classes);
		THROWN_WEAPONS.addItems(Generator.Category.MIS_T4.classes);
		THROWN_WEAPONS.addItems(Generator.Category.MIS_T5.classes);
		//血滴子：狂热信徒专属投掷武器（不在常规掉落池，需单独注册进图鉴）
		THROWN_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram.class);
		//宗门神器：天狗子职业专属（不在常规掉落池，需单独注册进图鉴）
		THROWN_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.class);
		//破损刃：破损系列投掷武器（不在常规掉落池，需单独注册进图鉴）
		THROWN_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade.class);
		//弹力粘液球：2阶投掷武器（落在WEP_T2掉落池，图鉴归类为投掷武器）
		THROWN_WEAPONS.addItems(BouncySlimeBall.class);
		//木灵：5阶投掷武器（地面刷新，不在常规掉落池，需单独注册进图鉴）
		THROWN_WEAPONS.addItems(WoodSpirit.class);
		//雪球：雪原雪人事件房产出（0 伤害、命中施冻伤；不在常规掉落池，需单独注册进图鉴）
		THROWN_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Snowball.class);
		//炸弹弩：5阶特殊投掷武器（本期不进入掉落池，仅图鉴/控制台可获取）
		THROWN_WEAPONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BombCrossbow.class);

		ENCHANTMENTS.addItems(Weapon.Enchantment.common);
		ENCHANTMENTS.addItems(Weapon.Enchantment.uncommon);
		ENCHANTMENTS.addItems(Weapon.Enchantment.rare);
		ENCHANTMENTS.addItems(Weapon.Enchantment.curses);
		ENCHANTMENTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reflect.class); //反弹：仅真盾牌专属
		//寒霜附魔·冰雪结晶形态（冰雪结晶贴敷武器时授予，形似原版寒霜附魔并追加真伤层；不在随机附魔池，需单独注册进图鉴）
		ENCHANTMENTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SnowCrystalChilling.class);
		//投掷物专属附魔/诅咒（幽灵穿透/弱效穿透/德莱文/爆破/滑溜；不在常规随机池，仅投掷物系武器可附，需单独注册进图鉴）
		ENCHANTMENTS.addItems(Weapon.Enchantment.thrownEnchants);
		ENCHANTMENTS.addItems(Weapon.Enchantment.thrownCurses);

		GLYPHS.addItems(Armor.Glyph.common);
		GLYPHS.addItems(Armor.Glyph.uncommon);
		GLYPHS.addItems(Armor.Glyph.rare);
		GLYPHS.addItems(Armor.Glyph.curses);

		WANDS.addItems(Generator.Category.WAND.classes);
		//亡灵灯笼：仅亡灵女王掉落（不在法杖池，需单独注册进图鉴）
		WANDS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern.class);
		//元素魔杖：元素精灵专属（背包施法道具，不在掉落池，需单独注册进图鉴）
		WANDS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.wands.ElementalWand.class);
		//传送锁链法杖：仅炼金合成（不在掉落池，需单独注册进图鉴）
		WANDS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.wands.TeleportChainWand.class);

		RINGS.addItems(Generator.Category.RING.classes);
		//融合戒指：巨魔锻造师合成产物（不在常规戒指池，需单独注册进图鉴）
		RINGS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.rings.FusionRing.class);

		ARTIFACTS.addItems(Generator.Category.ARTIFACT.classes);
		//亡灵法师的水晶球：亡灵术士专属（仅金宝箱/水晶宝库产出），不在全局神器池，需单独注册进图鉴
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.NecromancerCrystalBall.class);
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic.class);
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.RecycleForge.class);
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.class);
		//元素之石：元素精灵专属神器（不在全局神器池，需单独注册进图鉴）
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone.class);
		//全知之眼：异蛇之眼投入觉察之泉进化获得（不在全局神器池，需单独注册进图鉴）
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.OmniscientEye.class);
		//超能传送石：所有掉神器的地方 1% 改写产出（不在全局神器池，需单独注册进图鉴）
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone.class);
		//传奇剑袋：成就「鉴查百剑」解锁奖励（不在全局神器池，需单独注册进图鉴）
		ARTIFACTS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag.class);

		TRINKETS.addItems(Generator.Category.TRINKET.classes);

		GEMS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.gems.GemClasses.ALL);

		MISC_EQUIPMENT.addItems(BrokenSeal.class, SpiritBow.class,
				//围攻事件胜利奖励：强化灵能弓
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow.class,
				//电磁枪 / 粉色电磁枪：远程特殊武器，与灵能弓同列
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun.class,
				//聚合电磁枪：炼金合成武器（不在掉落池）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AggregateRailgun.class,
				//沙漠之鹰系（2026-11-02）：特殊远程武器，与灵能弓/电磁枪同列杂项装备
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualElementEagle.class,
				Waterskin.class, VelvetPouch.class,
				PotionBandolier.class, ScrollHolder.class, MagicalHolster.class, Amulet.class,
				//收纳袋（2026-11-20）：独立物品形态的饰品/戒指收纳容器，不在常规掉落池
				com.shatteredpixel.shatteredpixeldungeon.items.bags.TrinketPouch.class,
				com.shatteredpixel.shatteredpixeldungeon.items.bags.RingPouch.class,
				//达克摩斯之剑（祭坛事件特殊物品，不在常规掉落池）
				com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword.class);



		POTIONS.addItems(Generator.Category.POTION.classes);
		//临时力量药水：自定义药水（不在常规掉落池，需单独注册进图鉴）
		POTIONS.addItems(PotionOfTempStrength.class);
		//小型治疗药水：营地商人/呼救器来源（不在常规掉落池，需单独注册进图鉴）
		POTIONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing.class);
		POTIONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.potions.SoulPotion.class);
		//家园药水配置（2026-11-19）：新药水单独注册进图鉴
		POTIONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.potions.home.CorrosionPotion.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion.class,
				//2026-11-23 第四期：冰爆药水（替换冰霜药水）
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.IceBlastPotion.class,
				//2026-12-02：潜伏药水（替换隐身药水）、群勃龙药剂（替换力量药剂）
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfLurking.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfTrenbolone.class);

		SCROLLS.addItems(Generator.Category.SCROLL.classes);
		//神秘卷轴：自定义卷轴（不在常规掉落池，需单独注册进图鉴）
		SCROLLS.addItems(ScrollOfMystery.class);
		//超级卷轴：成就「我爱读书」解锁奖励（不在常规掉落池，需单独注册进图鉴）
		SCROLLS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll.class);
		//家园卷轴：替换基础卷轴的新卷轴
		SCROLLS.addItems(
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfIncentive.class,
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfLesserClone.class,
				//2026-11-23 第四期：钻地卷轴（替换探地卷轴）
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfDigging.class,
				//2026-12-02：震地卷轴（替换探地卷轴）
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfEarthquake.class);

		SEEDS.addItems(Generator.Category.SEED.classes);

		STONES.addItems(Generator.Category.STONE.classes);

		FOOD.addItems( Food.class, Pasty.class, MysteryMeat.class, ChargrilledMeat.class,
				StewedMeat.class, FrozenCarpaccio.class, SmallRation.class, Berry.class,
				SupplyRation.class, Blandfruit.class, PhantomMeat.class, MeatPie.class,
				GiantHeart.class, CookedGiantHeart.class );
		//口粮（2026-11-14 新增类，恢复上游原版物品）：丰盛地牢天赋小包口粮 15% 概率的替换产物
		FOOD.addItems( com.shatteredpixel.shatteredpixeldungeon.items.food.Ration.class );
		//追补注册的5项自定义食物：宴席/蜜汁牛排/蜜糖派/土豆/灵魂碎片
		FOOD.addItems( Feast.class, HoneyBeef.class, HoneyPie.class, Potato.class, SoulShard.class );
		//神秘胶囊（2026-10-29）：6 种颜色分别登记图鉴条目
		FOOD.addItems( GreenCapsule.class, BlueCapsule.class, GrayCapsule.class,
				RedCapsule.class, LimeCapsule.class, BlackCapsule.class );
		//火鸡派对：生火鸡肉/熟火鸡肉/火鸡大餐
		FOOD.addItems( com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat.class,
				com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat.class,
				com.shatteredpixel.shatteredpixeldungeon.items.food.TurkeyFeast.class );
		//大虾/熟大虾（生日彩蛋）：熟大虾是炼金产物（大虾+1能量），补登记避免图鉴缺条
		FOOD.addItems( com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp.class,
				com.shatteredpixel.shatteredpixeldungeon.items.food.CookedBigShrimp.class );

		EXOTIC_POTIONS.addItems(ExoticPotion.exoToReg.keySet().toArray(new Class[0]));
		//家园药水配置（2026-11-19）：替换合剂的新药水
		EXOTIC_POTIONS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.potions.home.BarrierPotion.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AdaptiveBrew.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.FlameShieldBrew.class);

		EXOTIC_SCROLLS.addItems(ExoticScroll.exoToReg.keySet().toArray(new Class[0]));
		//家园卷轴：替换虹卫秘卷的完美克隆卷轴
		EXOTIC_SCROLLS.addItems(
				com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone.class);

		BOMBS.addItems( Bomb.class, FrostBomb.class, Firebomb.class, SmokeBomb.class, RegrowthBomb.class,
				WoollyBomb.class, Noisemaker.class, FlashBangBomb.class, HolyBomb.class, ArcaneBomb.class, ShrapnelBomb.class,
				LightningBomb.class, ThunderstormBomb.class);

		TIPPED_DARTS.addItems(TippedDart.types.values().toArray(new Class[0]));

		BREWS_ELIXIRS.addItems( UnstableBrew.class, InfernalBrew.class, BlizzardBrew.class,
				ShockingBrew.class, CausticBrew.class, AquaBrew.class, ElixirOfHoneyedHealing.class,
				ElixirOfAquaticRejuvenation.class, ElixirOfArcaneArmor.class, ElixirOfDragonsBlood.class,
				ElixirOfIcyTouch.class, ElixirOfToxicEssence.class, ElixirOfMight.class, ElixirOfFeatherFall.class);
		//家园药水配置（2026-11-19）：替换魔药/秘药的新药水
		BREWS_ELIXIRS.addItems(com.shatteredpixel.shatteredpixeldungeon.items.potions.home.InfernalElixir.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew.class,
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampBrew.class,
				//2026-11-23 第四期：露水魔药（替换水爆魔药）
				com.shatteredpixel.shatteredpixeldungeon.items.potions.home.DewBrew.class);

		SPELLS.addItems( UnstableSpell.class, WildEnergy.class, TelekineticGrab.class, PhaseShift.class,
				Alchemize.class, CurseInfusion.class, MagicalInfusion.class, Recycle.class,
				ReclaimTrap.class, SummonElemental.class, BeaconOfReturning.class);

		//红包（2026-11-21 娱乐挑战「新春快乐」）：击杀/地图刷新的随机奖励容器，注册进图鉴
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.RedEnvelope.class );

		MISC_CONSUMABLES.addItems( Gold.class, EnergyCrystal.class, Dewdrop.class,
				IronKey.class, GoldenKey.class, CrystalKey.class, WornKey.class,
				TrinketCatalyst.class, Stylus.class, Torch.class, Honeypot.class, Ankh.class,
				CorpseDust.class, Embers.class, CeremonialCandle.class, DarkGold.class, EscapeCrystal.class, VaultBeacon.class, DwarfToken.class, ImpStatue.class,
				GooBlob.class, TengusMask.class, MetalShard.class, KingsCrown.class,
				LiquidMetal.class, ArcaneResin.class,
				SealShard.class, BrokenStaff.class, CloakScrap.class, BowFragment.class, BrokenHilt.class, TornPage.class);
		//追补注册的7项自定义消耗品：维护套装/升级套件/机械核心/异蛇之眼/黑钥匙/两种遗骸
		MISC_CONSUMABLES.addItems( MaintenanceKit.class, UpgradeKit.class, MechCore.class, SnakeEye.class,
				BlackKey.class, NecromancerRemains.class, TornSectNote.class,
				//血色露珠（2026-11-04）：传奇天赋·血球掉落物（不在常规掉落池，需单独注册进图鉴）
				com.shatteredpixel.shatteredpixeldungeon.items.BloodDew.class,
				//蛋糕（2026-11-10）：传奇天赋·当心蛋糕刷新的地面道具（拾取即消耗）
				com.shatteredpixel.shatteredpixeldungeon.items.Cake.class,
				com.shatteredpixel.shatteredpixeldungeon.items.ConfusionEye.class );
		//元素精灵遗骸物品：破损的元素之石（上一局精灵死亡后的专属遗骸掉落）
		MISC_CONSUMABLES.addItems( BrokenElementalStone.class,
				com.shatteredpixel.shatteredpixeldungeon.items.remains.SpiritSwordShard.class,
				com.shatteredpixel.shatteredpixeldungeon.items.remains.PortableTripMine.class );
		//破损的超能传送石：传送卷轴/消逝草真实传送时 5% 掉落（消耗品，可用维护套装修复）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.BrokenSuperTeleportStone.class );
		//营地商人商品：协助请求器/紧急救援呼救器
		MISC_CONSUMABLES.addItems(
				com.shatteredpixel.shatteredpixeldungeon.items.AssistCaller.class,
				com.shatteredpixel.shatteredpixeldungeon.items.EmergencyCaller.class );
		//大白鲨之牙（2026-11-10）：大白鲨必掉材料，仅用于炼金合成，图鉴需单独注册
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.GreatWhiteSharkTooth.class );
		//孤注一掷（世界小概率刷新消耗品）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.AllInGamble.class );
		//黄金火药（2026-10-31）：紫宝箱/土堆/普通箱子与普通楼层自然刷新，一局最多 2 个
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.GoldenGunpowder.class );
		//拆弹包（2026-11-05）：普通楼层/土堆/普通箱子/陷阱事件房产出，每层至多 1 个、全局 3 个
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit.class );
		//诸葛连弩：杂物（宝库地面/法师任务奖励/村民护送奖励/女猎手围攻宝箱产出，不在常规掉落池）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.class );
		//粘液球（材料）/宠物饲料（宠物专用消耗品）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.SlimeBall.class,
				com.shatteredpixel.shatteredpixeldungeon.items.PetFood.class );
		//法典：空即是无（2026-11-20）：空手开箱极低概率掉落，不在常规掉落池，需单独注册进图鉴
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.class );
		//冰雪结晶（雪原BOSS「雪山大脚怪」必掉；可贴敷武器获得寒霜附魔，不在常规掉落池，需单独注册进图鉴）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.SnowCrystal.class );
		//新华字典（达成「新华字典」成就后，非BOSS主分支层随机刷新）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary.class );
		//永野一夏的胖次：祭坛束缚事件房奖励（不在常规掉落池，需单独注册进图鉴）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.EinoPanty.class );
		//鼠符咒（2026-10-10）：传说天赋"鼠符咒"发放，复活雕像为随从（消耗品）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.talisman.RatTalisman.class );
		//冰霜法典：雪原雪宝箱专属产出（使用后本局内永久降低主动天赋冷却 10 回合，用后消失）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.FrostCodex.class );
		//时间之钟 / 破损的时间之钟（时间领主掉落物，玩家口径 2026-10-12）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.TimeClock.class,
				com.shatteredpixel.shatteredpixeldungeon.items.BrokenTimeClock.class );
		//终结者机械核心（2026-10-14）：终结者BOSS 50% 掉落（战火形态→+1，代替DM-300形态→普通）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.consumables.TerminatorCore.class );
		//变怪物挑战·粘液增生：绿露珠（粘咕/史莱姆王二阶天赋生成）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew.class );
		//全能词典（新华字典 + 超级卷轴 炼金合成，20 能量）
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.OmnipotentDictionary.class );
		//机关师制作材料与制作物（2026-11-23）：木材/石头/铁由砍伐/挖矿获得，镐子/净水器/捕兽夹/地刺/维修套件由「能工巧匠」制作，需单独登记图鉴
		MISC_CONSUMABLES.addItems(
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.LowMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.MidMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.HighMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.LowEssence.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.MidEssence.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.HighEssence.class,
				com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial.EnchantEssence.class );
		MISC_CONSUMABLES.addItems( com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.IronMaterial.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerPickaxe.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.WaterPurifier.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodenSnare.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.SpikeTrapKit.class,
				com.shatteredpixel.shatteredpixeldungeon.items.engineer.RepairKit.class );
		MISC_CONSUMABLES.addItems(com.shatteredpixel.shatteredpixeldungeon.items.gems.GemRemover.class);
	}

	public static ArrayList<Catalog> equipmentCatalogs = new ArrayList<>();
	static {
		equipmentCatalogs.add(MELEE_WEAPONS);
		equipmentCatalogs.add(ARMOR);
		equipmentCatalogs.add(ENCHANTMENTS);
		equipmentCatalogs.add(GLYPHS);
		equipmentCatalogs.add(THROWN_WEAPONS);
		equipmentCatalogs.add(WANDS);
		equipmentCatalogs.add(RINGS);
		equipmentCatalogs.add(ARTIFACTS);
		equipmentCatalogs.add(TRINKETS);
		equipmentCatalogs.add(GEMS);
		equipmentCatalogs.add(MISC_EQUIPMENT);
	}

	public static ArrayList<Catalog> consumableCatalogs = new ArrayList<>();
	static {
		consumableCatalogs.add(POTIONS);
		consumableCatalogs.add(SCROLLS);
		consumableCatalogs.add(SEEDS);
		consumableCatalogs.add(STONES);
		consumableCatalogs.add(FOOD);
		consumableCatalogs.add(EXOTIC_POTIONS);
		consumableCatalogs.add(EXOTIC_SCROLLS);
		consumableCatalogs.add(BOMBS);
		consumableCatalogs.add(TIPPED_DARTS);
		consumableCatalogs.add(BREWS_ELIXIRS);
		consumableCatalogs.add(SPELLS);
		consumableCatalogs.add(MISC_CONSUMABLES);
	}
	
	public static boolean isSeen(Class<?> cls){
		for (Catalog cat : values()) {
			if (cat.seen.containsKey(cls)) {
				return cat.seen.get(cls);
			}
		}
		return false;
	}
	
	public static void setSeen(Class<?> cls){
		// 独立棋局也初始化职业装备，但不能因此解锁主线图鉴；主线内的对弈事件不受影响。
		if (DungeonChessMode.active) return;
		for (Catalog cat : values()) {
			if (cat.seen.containsKey(cls) && !cat.seen.get(cls)) {
				cat.seen.put(cls, true);
				Journal.saveNeeded = true;
			}
		}
		Badges.validateCatalogBadges();
	}

	//图鉴彩蛋：一次性解锁全部物品图鉴（装备/消耗品）
	public static void unlockAll(){
		for (Catalog cat : values()) {
			for (Class<?> item : cat.items()) {
				if (!cat.seen.get(item)){
					cat.seen.put(item, true);
					Journal.saveNeeded = true;
				}
			}
		}
		Badges.validateCatalogBadges();
	}

	public static int useCount(Class<?> cls){
		for (Catalog cat : values()) {
			if (cat.useCount.containsKey(cls)) {
				return cat.useCount.get(cls);
			}
		}
		return 0;
	}

	public static void countUse(Class<?> cls){
		countUses(cls, 1);
	}

	public static void countUses(Class<?> cls, int uses){
		for (Catalog cat : values()) {
			if (cat.useCount.containsKey(cls) && cat.useCount.get(cls) != Integer.MAX_VALUE) {
				cat.useCount.put(cls, cat.useCount.get(cls)+uses);
				if (cat.useCount.get(cls) < -1_000_000_000){ //to catch cases of overflow
					cat.useCount.put(cls, Integer.MAX_VALUE);
				}
				Journal.saveNeeded = true;
			}
		}
	}

	private static final String CATALOG_CLASSES = "catalog_classes";
	private static final String CATALOG_SEEN    = "catalog_seen";
	private static final String CATALOG_USES    = "catalog_uses";
	
	public static void store( Bundle bundle ){

		ArrayList<Class<?>> classes = new ArrayList<>();
		ArrayList<Boolean> seen = new ArrayList<>();
		ArrayList<Integer> uses = new ArrayList<>();
		
		for (Catalog cat : values()) {
			for (Class<?> item : cat.items()) {
				if (cat.seen.get(item) || cat.useCount.get(item) > 0){
					classes.add(item);
					seen.add(cat.seen.get(item));
					uses.add(cat.useCount.get(item));
				}
			}
		}

		Class<?>[] storeCls = new Class[classes.size()];
		boolean[] storeSeen = new boolean[seen.size()];
		int[] storeUses = new int[uses.size()];

		for (int i = 0; i < storeCls.length; i++){
			storeCls[i] = classes.get(i);
			storeSeen[i] = seen.get(i);
			storeUses[i] = uses.get(i);
		}
		
		bundle.put( CATALOG_CLASSES, storeCls );
		bundle.put( CATALOG_SEEN, storeSeen );
		bundle.put( CATALOG_USES, storeUses );
		
	}
	
	//*************************** 局外数据导入：取并集合并 ***************************

	/**
	 * 把外来 Bundle（别人导出的 journal.dat）里的图鉴记录并按进本机，只增不减。
	 * <p>
	 * 存储格式是三个按下标对齐的平行数组，不能直接做数组并集：
	 * 先按类名归拢成"已见过(取或) + 使用次数(取大)"，再逐条写回。
	 * 逐条写入而非整表替换，本机多出来的记录不受影响。
	 */
	public static void mergeGlobal( Bundle foreign ){

		if (foreign == null || !foreign.contains( CATALOG_CLASSES )){
			return;
		}

		Class<?>[] classes = foreign.getClassArray( CATALOG_CLASSES );
		boolean[] seen = foreign.getBooleanArray( CATALOG_SEEN );
		int[] uses = foreign.getIntArray( CATALOG_USES );

		if (classes == null || seen == null || uses == null){
			return;
		}

		int n = Math.min( classes.length, Math.min( seen.length, uses.length ) );

		for (int i = 0; i < n; i++){
			if (classes[i] == null) continue;

			for (Catalog cat : values()) {
				if (cat.seen.containsKey( classes[i] )) {
					boolean hadSeen = Boolean.TRUE.equals( cat.seen.get( classes[i] ) );
					int hadUses = cat.useCount.containsKey( classes[i] ) ? cat.useCount.get( classes[i] ) : 0;

					cat.seen.put( classes[i], hadSeen || seen[i] );
					cat.useCount.put( classes[i], Math.max( hadUses, uses[i] ) );

					if ((!hadSeen && seen[i]) || uses[i] > hadUses){
						Journal.saveNeeded = true;
					}
					break;
				}
			}
		}
	}

	public static void restore( Bundle bundle ){

		if (bundle.contains(CATALOG_CLASSES)){
			Class<?>[] classes = bundle.getClassArray(CATALOG_CLASSES);
			boolean[] seen = bundle.getBooleanArray(CATALOG_SEEN);
			int[] uses = bundle.getIntArray(CATALOG_USES);

			for (int i = 0; i < classes.length; i++){
				for (Catalog cat : values()) {
					if (cat.seen.containsKey(classes[i])) {
						cat.seen.put(classes[i], seen[i]);
						cat.useCount.put(classes[i], uses[i]);
					}
				}

			}
		}

	}
	
}

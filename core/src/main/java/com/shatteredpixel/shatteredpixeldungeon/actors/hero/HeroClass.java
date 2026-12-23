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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.Trinity;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpectralBlades;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WildMagic;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian.TenMillionSwords;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowSlash;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman.HunkerDown;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman.SkySplitter;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman.ThousandFists;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer.DarkVeil;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer.PotionFeast;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer.UndeadLegion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot.ShadowDupes;
	import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot.Fireball;
	import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot.UltimateBerserk;
	import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf.Bloom;
	import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf.ChaosBurst;
	import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf.StoneColossus;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.CloneTech;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.GoldRush;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.MobileFortress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.HeroicLeap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Shockwave;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ElementalWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoxingGloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EngineeringShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.DeviceCompat;

import java.util.ArrayList;

public enum HeroClass {

	WARRIOR( HeroSubClass.BERSERKER, HeroSubClass.GLADIATOR, HeroSubClass.RAGE_WARRIOR ),
	MAGE( HeroSubClass.BATTLEMAGE, HeroSubClass.WARLOCK, HeroSubClass.EVIL_MAGE ),
	ROGUE( HeroSubClass.ASSASSIN, HeroSubClass.FREERUNNER ),
	HUNTRESS( HeroSubClass.SNIPER, HeroSubClass.WARDEN ),
	DUELIST( HeroSubClass.CHAMPION, HeroSubClass.MONK, HeroSubClass.SWORD_MASTER ),
	CLERIC( HeroSubClass.PRIEST, HeroSubClass.PALADIN ),
	STRONGMAN( HeroSubClass.ONE_PUNCH, HeroSubClass.BOXER ),
	NECROMANCER( HeroSubClass.NECROMANCER_WITCH, HeroSubClass.NECROMANCER_VIKJA ),
	ZEALOT( HeroSubClass.TENGU, HeroSubClass.BLOOD_MADMAN ),
	//元素精灵：木灵专精 / 元素专精
	ELEMENTAL_ELF( HeroSubClass.WOOD_SPIRIT, HeroSubClass.ELEMENT_MASTER ),

	//骑士：圣光骑士（盾牌）/ 无畏骑士（横斩、七进七出、不灭）
	KNIGHT( HeroSubClass.HOLY_KNIGHT, HeroSubClass.FEARLESS_KNIGHT ),

	//剑仙：三层专精二选一，走原生子职业体系（天狗面具选择）
	JIANXIAN( HeroSubClass.JX_FORMATION, HeroSubClass.JX_PANGU ),

	//机关师（2026-11-22）：回合制建造防御塔；首版默认解锁，解锁条件后续再做
	ENGINEER( HeroSubClass.ENGINEER_ARCHITECT, HeroSubClass.ENGINEER_MECHANIC );

	private HeroSubClass[] subClasses;

	HeroClass( HeroSubClass...subClasses ) {
		this.subClasses = subClasses;
	}

	public void initHero( Hero hero ) {

		hero.heroClass = this;
		Talent.initClassTalents(hero);

		Item i = new ClothArmor().identify();
		if (!Challenges.isItemBlocked(i)) hero.belongings.armor = (ClothArmor)i;

		i = new Food();
		//惊天大变（观察者防守）：AI 不会去搜刮食物，开局给 5 份口粮保底。
		//非该模式下 SpectatorMode.active 恒为 false，原版开局仍是 1 份，零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) i.quantity( 5 );
		if (!Challenges.isItemBlocked(i)) i.collect();

		//惊天大变（观察者防守）：AI 也不会走玩家那种「见药就捡、缺了买」的补给路线，
		//开局给 2 瓶治疗药水保底（与上面「口粮 ×5」同一哲学）。
		//背景（2026-10-12 数据）：43 个死亡局里 47% 在濒死现场零保命动作，主因是药尽——
		//开局不带药、全靠捡，后半程（尤其第 6 层后）往往一瓶不剩。
		//非该模式下 SpectatorMode.active 恒为 false，原版开局零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			new PotionOfHealing().identify().quantity( 2 ).collect();
		}

		new VelvetPouch().collect();
		Dungeon.LimitedDrops.VELVET_POUCH.drop();

		Waterskin waterskin = new Waterskin();
		waterskin.collect();

		new ScrollOfIdentify().identify();

		//娱乐挑战「零分挑战」（2026-11-21 玩家口径）：财富戒指加入基本装备，开局自带（已鉴定，直接进背包）
		if (Challenges.funEnabled(Challenges.FUN_ZERO_SCORE)) {
			com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth ring =
					new com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth();
			ring.identify();
			ring.collect();
		}

		switch (this) {
			case WARRIOR:
				initWarrior( hero );
				break;

			case MAGE:
				initMage( hero );
				break;

			case ROGUE:
				initRogue( hero );
				break;

			case HUNTRESS:
				initHuntress( hero );
				break;

			case DUELIST:
				initDuelist( hero );
				break;

			case CLERIC:
				initCleric( hero );
				break;

			case STRONGMAN:
				initStrongman( hero );
				break;

			case NECROMANCER:
				initNecromancer( hero );
				break;

			case ZEALOT:
				initZealot( hero );
				break;

			case ELEMENTAL_ELF:
				initElf( hero );
				break;

			case KNIGHT:
				initKnight( hero );
				break;

			case JIANXIAN:
				initJianXian( hero );
				break;

			case ENGINEER:
				initEngineer( hero );
				break;
		}

		if (SPDSettings.quickslotWaterskin()) {
			for (int s = 0; s < QuickSlot.SIZE; s++) {
				if (Dungeon.quickslot.getItem(s) == null) {
					Dungeon.quickslot.setSlot(s, waterskin);
					break;
				}
			}
		}

		//成就「过激忘词」奖励：解锁后每局开局，初始武器或护甲随机一件 +1 条词条
		grantForgetWordStartingAffix( hero );

		//观察者模式·超级AI（2026-10-31）：开局双倍血量（非本挑战恒为空操作）
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.applyStartingBuffs( hero );

		//娱乐挑战「董卓地牢」（2026-11-21）：开局获得 10000 点生命。
		//Hero.updateHT 里的 +10000 只管后续重算；开局 HP/HT 由各职业初始化直接赋值，这里补一次。
		if (Challenges.funEnabled(Challenges.FUN_DONGZHUO)) {
			hero.HT += 10000;
			hero.HP = hero.HT;
		}
	}

	/**
	 * 成就「过激忘词」奖励：为「初始武器」或「初始护甲」随机取一件，随机添加 1 条词条。
	 * 女猎手特例（用户口径）：若随机到武器，则改为其弓（SpiritBow / EnhancedSpiritBow），而非手套。
	 * 未解锁 / 目标为空 / 无可用词条池 → 静默跳过（不崩溃）。
	 */
	private static void grantForgetWordStartingAffix( Hero hero ){
		if (hero == null || !MetaProgress.isForgetWordUnlocked()) return;

		//随机二选一：武器 / 护甲
		boolean pickWeapon = com.watabou.utils.Random.Int(2) == 0;
		Item target = pickWeapon ? hero.belongings.weapon : hero.belongings.armor;

		//女猎手特例：随机到武器 ⇒ 由弓（而非手套）获得词条
		if (pickWeapon && hero.heroClass == HeroClass.HUNTRESS){
			Item bow = hero.belongings.getItem( SpiritBow.class );
			if (bow != null) target = bow;
		}

		if (target == null) return;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman.addRandomAffixes( target, 1 );
	}

	public Badges.Badge masteryBadge() {
		switch (this) {
			case WARRIOR:
				return Badges.Badge.MASTERY_WARRIOR;
			case MAGE:
				return Badges.Badge.MASTERY_MAGE;
			case ROGUE:
				return Badges.Badge.MASTERY_ROGUE;
			case HUNTRESS:
				return Badges.Badge.MASTERY_HUNTRESS;
			case DUELIST:
				return Badges.Badge.MASTERY_DUELIST;
			case CLERIC:
				return Badges.Badge.MASTERY_CLERIC;
			case STRONGMAN:
				return Badges.Badge.MASTERY_STRONGMAN;
			case NECROMANCER:
				return Badges.Badge.MASTERY_NECROMANCER;
			case ZEALOT:
				return Badges.Badge.MASTERY_ZEALOT;
			case ELEMENTAL_ELF:
				return Badges.Badge.MASTERY_ELEMENTAL_ELF;
			case KNIGHT:
				return Badges.Badge.MASTERY_KNIGHT;
			case JIANXIAN:
				return Badges.Badge.MASTERY_JIANXIAN;
			case ENGINEER:
				return Badges.Badge.MASTERY_ENGINEER;
		}
		return null;
	}

	private static void initWarrior( Hero hero ) {
		(hero.belongings.weapon = new WornShortsword()).identify();
		ThrowingStone stones = new ThrowingStone();
		stones.identify().collect();

		Dungeon.quickslot.setSlot(0, stones);

		if (hero.belongings.armor != null){
			hero.belongings.armor.affixSeal(new BrokenSeal());
			Catalog.setSeen(BrokenSeal.class); //as it's not added to the inventory
		}

		new PotionOfHealing().identify();
		new ScrollOfRage().identify();
	}

	private static void initMage( Hero hero ) {
		MagesStaff staff;

		staff = new MagesStaff(new WandOfMagicMissile());

		(hero.belongings.weapon = staff).identify();
		hero.belongings.weapon.activate(hero);

		Dungeon.quickslot.setSlot(0, staff);

		new ScrollOfUpgrade().identify();
		new PotionOfLiquidFlame().identify();
	}

	private static void initRogue( Hero hero ) {
		(hero.belongings.weapon = new Dagger()).identify();

		CloakOfShadows cloak = new CloakOfShadows();
		(hero.belongings.artifact = cloak).identify();
		hero.belongings.artifact.activate( hero );

		ThrowingKnife knives = new ThrowingKnife();
		knives.identify().collect();

		Dungeon.quickslot.setSlot(0, cloak);
		Dungeon.quickslot.setSlot(1, knives);

		new ScrollOfMagicMapping().identify();
		new PotionOfInvisibility().identify();
	}

	private static void initHuntress( Hero hero ) {

		(hero.belongings.weapon = new Gloves()).identify();
		SpiritBow bow = new SpiritBow();
		bow.identify().collect();

		Dungeon.quickslot.setSlot(0, bow);

		new PotionOfMindVision().identify();
		new ScrollOfLullaby().identify();
	}

	private static void initDuelist( Hero hero ) {

		(hero.belongings.weapon = new Rapier()).identify();
		hero.belongings.weapon.activate(hero);

		ThrowingSpike spikes = new ThrowingSpike();
		spikes.quantity(2).identify().collect(); //set quantity is 3, but Duelist starts with 2

		Dungeon.quickslot.setSlot(0, hero.belongings.weapon);
		Dungeon.quickslot.setSlot(1, spikes);

		new PotionOfStrength().identify();
		new ScrollOfMirrorImage().identify();
	}

	private static void initCleric( Hero hero ) {

		(hero.belongings.weapon = new Cudgel()).identify();
		hero.belongings.weapon.activate(hero);

		HolyTome tome = new HolyTome();
		(hero.belongings.artifact = tome).identify();
		hero.belongings.artifact.activate( hero );

		Dungeon.quickslot.setSlot(0, tome);

		new PotionOfPurity().identify();
		new ScrollOfRemoveCurse().identify();
	}

	private static void initStrongman( Hero hero ) {

		(hero.belongings.weapon = new BoxingGloves()).identify();
		hero.belongings.weapon.activate(hero);

		//大力士力量更高，把通用口粮替换为熟肉
		Item food = hero.belongings.getItem( Food.class );
		if (food != null){
			food.detach( hero.belongings.backpack );
		}
		new ChargrilledMeat().identify().collect();

		//设定基础力量11（初始界面/属性面板生效）
		hero.STR = 11;

		Dungeon.quickslot.setSlot(0, hero.belongings.weapon);

		new PotionOfStrength().identify();
		new ScrollOfRage().identify();
	}

	private static void initNecromancer( Hero hero ) {

		DarkStaff staff = new DarkStaff(new DarkWand());
		(hero.belongings.weapon = staff).identify();
		hero.belongings.weapon.activate(hero);

		//基础力量10（原版默认，黑暗权杖10力量正好裸装可用）
		hero.STR = 10;

		Dungeon.quickslot.setSlot(0, staff);

		//毒液药瓶x2
		PotionOfToxicGas toxic = new PotionOfToxicGas();
		toxic.quantity(2).identify().collect();

		//开局鉴定物品：毒液药剂(毒液药瓶已鉴定)、沉睡卷轴、分身卷轴
		new ScrollOfLullaby().identify();
		new ScrollOfMirrorImage().identify();
	}

	private static void initZealot( Hero hero ) {

		//基础血量25（略高于默认20）：HTBoost=5 使升级公式 20+5*(lvl-1)+5 保持本职业+5
		hero.HTBoost = 5;
		hero.HP = hero.HT = 25;

		//锈蚀小刀（初始武器，含血色领域主动技）
		(hero.belongings.weapon = new RustedDagger()).identify();
		hero.belongings.weapon.activate(hero);

		//血滴子x3
		BloodChakram chakrams = new BloodChakram();
		chakrams.quantity(3).identify().collect();

		Dungeon.quickslot.setSlot(0, hero.belongings.weapon);
		Dungeon.quickslot.setSlot(1, chakrams);

		//开局鉴定物品：狂暴药剂、盛怒卷轴、复仇卷轴
		new PotionOfBerserk().identify().collect();
		new ScrollOfRage().identify().collect();
		new ScrollOfRetribution().identify().collect();
	}

	//元素精灵：传承千年元素魔法；初始武器位镶钉手套，神器位元素之石，元素魔杖放背包只用于施法
	private static void initElf( Hero hero ) {

		//基础力量10（原版默认）
		hero.STR = 10;

		//武器位：镶钉手套
		(hero.belongings.weapon = new Gloves()).identify();
		hero.belongings.weapon.activate(hero);

		//神器位：元素之石（初始为木）
		ElementalStone stone = new ElementalStone();
		(hero.belongings.artifact = stone).identify();
		hero.belongings.artifact.activate( hero );

		//背包：元素魔杖（不装备，只用于施法）
		ElementalWand wand = new ElementalWand();
		wand.identify().collect();

		Dungeon.quickslot.setSlot(0, wand);
		Dungeon.quickslot.setSlot(1, hero.belongings.weapon);

		//《地牢探索指南》：元素之石专属书页随职业开场自动获得并标记已读
		Document.ADVENTURERS_GUIDE.readPage("Elemental_Stone");
		Document.ADVENTURERS_GUIDE.readPage("Elemental_Power");

		//开局不再附带鉴定物品（治疗药剂、驱邪卷轴、催眠卷轴已移除）
	}

	//骑士：1 阶初始护甲 + 破旧短剑；开局只鉴定治疗药剂/复仇卷轴/极速药剂
	private static void initKnight( Hero hero ) {
		hero.STR = 10;

		(hero.belongings.weapon = new WornShortsword()).identify();
		hero.belongings.weapon.activate( hero );

		com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightArmor armor =
				new com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightArmor();
		armor.identify();
		hero.belongings.armor = armor;

		Dungeon.quickslot.setSlot( 0, hero.belongings.weapon );

		//开局鉴定物品（只鉴定类别，不发放实物）
		new PotionOfHealing().identify();
		new ScrollOfRetribution().identify();
		new com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste().identify();
	}

	//剑仙：血量20；初始装备君王之剑（阶段2实装，暂以破旧短剑占位）、布甲（通用逻辑给）、口粮/水袋/绒布袋（通用逻辑给）
	//开局鉴定：灵视药剂、升级卷轴、治疗药剂
	private static void initJianXian( Hero hero ) {

		//基础血量20（默认值，未做 HTBoost 加成）
		hero.HP = hero.HT = 20;

		//初始武器：君王之剑（1阶 2~8 / 需求10力量 / 攻击距离3 / 不可丢弃）
		(hero.belongings.weapon = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword()).identify();
		hero.belongings.weapon.activate( hero );

		//基础力量10（君王之剑需求10，裸装可用）
		hero.STR = 10;

		Dungeon.quickslot.setSlot( 0, hero.belongings.weapon );

		//开局鉴定物品（只鉴定类别，不发放实物）
		new PotionOfMindVision().identify();
		new ScrollOfUpgrade().identify();
		new PotionOfHealing().identify();
	}

	/**
	 * 机关师：回合制建造防御塔。
	 * M5 重制 F0：血量 20、力量 10，主手工程铲、背包工程斧；
	 * 布甲/口粮/水袋/绒布袋仍由 initHero 通用发放，此处不重复。
	 */
	private static void initEngineer( Hero hero ) {

		//基础血量20（Hero 默认值；显式赋值与其它职业初始化保持一致）
		hero.HP = hero.HT = 20;

		hero.STR = 10;
		hero.engineerScrap = 0;
		hero.engineerScrapCap = 20;

		//常驻「建造」按钮 + 零件获取
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
				hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerBuildBuff.class );

		//主手：工程铲
		(hero.belongings.weapon = new EngineeringShovel()).identify();
		hero.belongings.weapon.activate( hero );

		//背包：工程斧
		new EngineeringAxe().identify().collect();

		Dungeon.quickslot.setSlot( 0, hero.belongings.weapon );

		// 开局鉴定物品（只鉴定类别，不发放实物）
		new PotionOfHealing().identify();
		new ScrollOfIdentify().identify();
	}

	public String title() {
		return Messages.get(HeroClass.class, name());
	}
	public String desc(){
		return Messages.get(HeroClass.class, name()+"_desc");
	}

	public String shortDesc(){
		return Messages.get(HeroClass.class, name()+"_desc_short");
	}

	public HeroSubClass[] subClasses() {
		return subClasses;
	}

	public ArmorAbility[] armorAbilities(){
		return armorAbilities(Dungeon.hero);
	}

	/** 按英雄专精过滤后的装甲技三选一（2026-11-27 机甲装甲主动技体系：ArmorAbility.availableFor）。 */
	public ArmorAbility[] armorAbilities(Hero hero){
		ArmorAbility[] all = armorAbilitiesRaw();
		ArrayList<ArmorAbility> filtered = new ArrayList<>();
		for (ArmorAbility ab : all){
			if (ab.availableFor(hero)){
				filtered.add(ab);
			}
		}
		return filtered.toArray(new ArmorAbility[0]);
	}

	/** 未过滤的完整三选一（内部基础列表）。 */
	private ArmorAbility[] armorAbilitiesRaw(){
		switch (this) {
			case WARRIOR: default:
				return new ArmorAbility[]{new HeroicLeap(), new Shockwave(), new Endure()};
			case MAGE:
				//恶魔法师：空间信标被「死亡弹幕」替换（其他法师保留空间信标）
				if (Dungeon.hero != null
						&& Dungeon.hero.heroClass == HeroClass.MAGE
						&& Dungeon.hero.subClass == HeroSubClass.EVIL_MAGE){
					return new ArmorAbility[]{new ElementalBlast(), new WildMagic(),
							new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.DeathBarrage()};
				}
				return new ArmorAbility[]{new ElementalBlast(), new WildMagic(), new WarpBeacon()};
			case ROGUE:
				//强化石·盗贼（已选刺客方向）：暗影映像被暗影斩替换，选择列表同步替换
				if (Dungeon.hero != null && Dungeon.hero.heroClass == ROGUE
						&& Dungeon.hero.stoneDirection == com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.DIR_B){
					return new ArmorAbility[]{new SmokeBomb(), new DeathMark(), new ShadowSlash()};
				}
				return new ArmorAbility[]{new SmokeBomb(), new DeathMark(), new ShadowClone()};
			case HUNTRESS:
				//强化石·女猎手（已选方向）：灵魂飞刃被箭雨替换，选择列表同步替换
				if (Dungeon.hero != null && Dungeon.hero.stoneDirection != 0
						&& Dungeon.hero.heroClass == HeroClass.HUNTRESS){
					return new ArmorAbility[]{new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.ArrowRain(),
							new NaturesPower(), new SpiritHawk()};
				}
				return new ArmorAbility[]{new SpectralBlades(), new NaturesPower(), new SpiritHawk()};
			case DUELIST:
				return new ArmorAbility[]{new Challenge(), new ElementalStrike(), new Feint()};
			case CLERIC:
				return new ArmorAbility[]{new AscendedForm(), new Trinity(), new PowerOfMany()};
			case STRONGMAN:
				return new ArmorAbility[]{new HunkerDown(), new SkySplitter(), new ThousandFists()};
			case NECROMANCER:
				//装甲主动技（黑暗笼罩/亡灵军团/药水狂欢）为占位框架版，完整效果后续迭代实现
				return new ArmorAbility[]{new DarkVeil(), new UndeadLegion(), new PotionFeast()};
			case ZEALOT:
				//装甲主动技（分身/豪火球之术/终极狂暴）在阶段E实现
				return new ArmorAbility[]{new ShadowDupes(), new Fireball(), new UltimateBerserk()};
			case ELEMENTAL_ELF:
		//装甲主动技：混沌爆发（元素之石扔出/立即使用效果全解禁）/ 绽放（3×3眩晕+鞭打+腐莓触手）/ 石巨像（坠入+跟随召唤）
		return new ArmorAbility[]{new ChaosBurst(), new Bloom(), new StoneColossus()};
		case KNIGHT:
			//装甲主动技：圣光之盾（物理免疫+治疗+圣光打击）/ 巨大化 / 圣骑士之英灵
			return new ArmorAbility[]{
					new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight.HolyShieldAbility(),
					new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight.GiantAbility(),
					new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight.PaladinSpiritAbility()};
			case JIANXIAN:
				//阶段6：三个护甲主动技全部实装
				return new ArmorAbility[]{
						new TenMillionSwords(),
						new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian.Demacia(),
						new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian.SpiritBladeAbility()};
			case ENGINEER:
				//2026-11-23 定稿：淘金热 / 克隆技术 / 移动堡垒
				//2026-11-27 机甲装甲主动技体系：机甲驾驶员专精下移动堡垒替换为
				//洪荒巨剑 / 备用机甲两个独立装甲技（用户确认：非双形态、各自独立）；
				//建筑学博士仍可选移动堡垒（MobileFortress.availableFor 双重过滤）
				if (Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.ENGINEER_MECHANIC){
					return new ArmorAbility[]{new GoldRush(), new CloneTech(),
							new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.PrimitiveGiantSword(),
							new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.BackupMecha()};
				}
				return new ArmorAbility[]{new GoldRush(), new CloneTech(), new MobileFortress()};
		}
	}

	public String spritesheet() {
		switch (this) {
			case WARRIOR: default:
				return Assets.Sprites.WARRIOR;
			case MAGE:
				return Assets.Sprites.MAGE;
			case ROGUE:
				return Assets.Sprites.ROGUE;
			case HUNTRESS:
				return Assets.Sprites.HUNTRESS;
			case DUELIST:
				return Assets.Sprites.DUELIST;
			case CLERIC:
				return Assets.Sprites.CLERIC;
			case STRONGMAN:
				return Assets.Sprites.STRONGMAN;
			case NECROMANCER:
				return Assets.Sprites.NECROMANCER;
			case ZEALOT:
				return Assets.Sprites.ZEALOT;
			case ELEMENTAL_ELF:
				return Assets.Sprites.ELEMENTAL_ELF;
			case KNIGHT:
				return Assets.Sprites.KNIGHT;
			case JIANXIAN:
				return Assets.Sprites.JIANXIAN;
			case ENGINEER:
				// TODO(M1 占位)：正式机关师序列帧由用户制作后替换
				return Assets.Sprites.ENGINEER;
		}
	}

	public String splashArt(){
		switch (this) {
			case WARRIOR: default:
				return Assets.Splashes.WARRIOR;
			case MAGE:
				return Assets.Splashes.MAGE;
			case ROGUE:
				return Assets.Splashes.ROGUE;
			case HUNTRESS:
				return Assets.Splashes.HUNTRESS;
			case DUELIST:
				return Assets.Splashes.DUELIST;
			case CLERIC:
				return Assets.Splashes.CLERIC;
			case STRONGMAN:
				return Assets.Splashes.STRONGMAN;
			case NECROMANCER:
				return Assets.Splashes.NECROMANCER;
			case ZEALOT:
				return Assets.Splashes.ZEALOT;
			case ELEMENTAL_ELF:
				return Assets.Splashes.ELEMENTAL_ELF;
			case KNIGHT:
				return Assets.Splashes.KNIGHT;
			case JIANXIAN:
				return Assets.Splashes.JIANXIAN;
			case ENGINEER:
				// TODO(M1 占位)：正式选人背景审核后替换
				return Assets.Splashes.ENGINEER;
		}
	}
	
	public boolean isUnlocked(){
		//always unlock on debug builds
		if (DeviceCompat.isDebug()) return true;

		switch (this){
			case WARRIOR: default:
				return true;
			case MAGE:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_MAGE);
			case ROGUE:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_ROGUE);
			case HUNTRESS:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_HUNTRESS);
			case DUELIST:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_DUELIST);
			case CLERIC:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_CLERIC);
			case STRONGMAN:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_STRONGMAN);
			case NECROMANCER:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_NECROMANCER);
			case ZEALOT:
				return Badges.isUnlocked(Badges.Badge.UNLOCK_ZEALOT);
			case ELEMENTAL_ELF:
				//完成围攻事件即解锁（含在本职业实装前就已完成事件的旧档）
				return MetaProgress.siegeCompleted() || Badges.isUnlocked(Badges.Badge.UNLOCK_ELEMENTAL_ELF);
			case KNIGHT:
				//电脑版直接解锁，便于测试；安卓端仍按护送事件解锁
				return DeviceCompat.isDesktop() || Badges.isUnlocked(Badges.Badge.UNLOCK_KNIGHT);
			case JIANXIAN:
				//营地隐士处 30000 金币或 5 护符购买解锁（手机版同样需要购买）
				return Badges.isUnlocked(Badges.Badge.UNLOCK_JIANXIAN);
			case ENGINEER:
				//首版默认解锁；解锁条件与徽章后续再调整
				return true;
		}
	}
	
	public String unlockMsg() {
		return shortDesc() + "\n\n" + Messages.get(HeroClass.class, name()+"_unlock");
	}

}

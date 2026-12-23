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

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SkinningCleaver;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TriangularDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HomesteadGuardSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.QinggangSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ArmorOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AssassinLightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyChestArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DiamondArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KarateRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.FragileMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.FireAuraArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.GhostClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SaviorArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.IntactMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClericArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DuelistArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.HuntressArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MageArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RogueArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DefuseArtifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SandalsOfNature;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.UnstableSpellbook;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfVulnerability;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfWeakness;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.Elixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.plants.TendrilPlant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfLullaby;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTerror;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Spell;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.ChaosSpecialStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.SpecialStone;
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
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ChaoticCenser;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CrackedSpyglass;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DimensionalSundial;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ExoticCrystals;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EyeOfNewt;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MimicTooth;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MossyClump;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RatSkull;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrapMechanism;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrapConjurer;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ClockworkBoots;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShrimpMask;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VigorGrass;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddMagicBullet;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EmergencyBottle;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBloodBun;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperDarkCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBoombox;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperLudenEcho;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBloodBag;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperImmortalHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperElfStone;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBossChest;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBandage;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperChangeTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperAutoFeeder;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperEyeOfNewt;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperVialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CthulhuEyeTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DianXueBook;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddEvenTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BlackDragonCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperStoneGolemDoll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ChainWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.HurricaneWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.BoulderWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorrosion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfCorruption;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFilter;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cudgel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dirk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DeathBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer;
//并行开发线新增（SmallSickle/MalaySword 池引用已加但缺 import，导致 :core:compileJava 报找不到符号，此处补齐）
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle;
//并行开发线（2026-11-04 盾类）：SmallRoundShield/ColossusShield 池引用已加但缺 import，此处补齐
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallRoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ColossusShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HexShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SoothingClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondGreatHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BarbedSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronNunchaku;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Nunchaku;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SwordOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BanditSaber;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TransmutationSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PagodaRod;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WoodenClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarScythe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Whip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RattanWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ElectromagneticGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PinkElectromagneticGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Bolas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BouncySlimeBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BambooSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SmallThrowingAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BrokenBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ForceCube;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Javelin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Kunai;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.IronThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Trident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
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
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;

@SuppressWarnings({"rawtypes", "unchecked"})
public class Generator {

	@SuppressWarnings({"rawtypes"})
	public enum Category {
		TRINKET ( 0, 0, Trinket.class),

		WEAPON	( 2, 2, MeleeWeapon.class),
		WEP_T1	( 0, 0, MeleeWeapon.class),
		WEP_T2	( 0, 0, MeleeWeapon.class),
		WEP_T3	( 0, 0, MeleeWeapon.class),
		WEP_T4	( 0, 0, MeleeWeapon.class),
		WEP_T5	( 0, 0, MeleeWeapon.class),
		
		ARMOR	( 2, 1, Armor.class ),
		
		MISSILE ( 1, 2, MissileWeapon.class ),
		MIS_T1  ( 0, 0, MissileWeapon.class ),
		MIS_T2  ( 0, 0, MissileWeapon.class ),
		MIS_T3  ( 0, 0, MissileWeapon.class ),
		MIS_T4  ( 0, 0, MissileWeapon.class ),
		MIS_T5  ( 0, 0, MissileWeapon.class ),
		
		WAND	( 1, 1, Wand.class ),
		RING	( 1, 0, Ring.class ),
		ARTIFACT( 0, 1, Artifact.class),
		
		FOOD	( 0, 0, Food.class ),
		
		POTION	( 8, 8, Potion.class ),
		SEED	( 1, 1, Plant.Seed.class ),
		
		SCROLL	( 8, 8, Scroll.class ),
		STONE   ( 1, 1, Runestone.class),
		
		GOLD	( 10, 10,   Gold.class );
		
		public Class<?>[] classes;

		//some item types use a deck-based system, where the probs decrement as items are picked
		// until they are all 0, and then they reset. Those generator classes should define
		// defaultProbs. If defaultProbs is null then a deck system isn't used.
		//Artifacts in particular don't reset, no duplicates!
		public float[] probs;
		public float[] defaultProbs = null;

		//some items types have two decks and swap between them
		// this enforces more consistency while still allowing for better precision
		public float[] defaultProbs2 = null;
		public boolean using2ndProbs = false;
		//but in such cases we still need a reference to the full deck in case of non-deck generation
		public float[] defaultProbsTotal = null;

		//These variables are used as a part of the deck system, to ensure that drops are consistent
		// regardless of when they occur (either as part of seeded levelgen, or random item drops)
		public Long seed = null;
		public int dropped = 0;

		//game has two decks of 35 items for overall category probs
		//one deck has a ring and extra armor, the other has an artifact and extra thrown weapon
		//Note that pure random drops only happen as part of levelgen atm, so no seed is needed here
		public float firstProb;
		public float secondProb;
		public Class<? extends Item> superClass;
		
		private Category( float firstProb, float secondProb, Class<? extends Item> superClass ) {
			this.firstProb = firstProb;
			this.secondProb = secondProb;
			this.superClass = superClass;
		}

		//some generator categories can have ordering within that category as well
		// note that sub category ordering doesn't need to always include items that belong
		// to that categories superclass, e.g. bombs are ordered within thrown weapons
		private static HashMap<Class, ArrayList<Class>> subOrderings = new HashMap<>();
		static {
			subOrderings.put(Trinket.class, new ArrayList<>(Arrays.asList(Trinket.class, TrinketCatalyst.class)));
			subOrderings.put(MissileWeapon.class, new ArrayList<>(Arrays.asList(MissileWeapon.class, Bomb.class)));
			subOrderings.put(Potion.class, new ArrayList<>(Arrays.asList(Waterskin.class, Potion.class, ExoticPotion.class, Brew.class, Elixir.class, LiquidMetal.class)));
			subOrderings.put(Scroll.class, new ArrayList<>(Arrays.asList(Scroll.class, ExoticScroll.class, Spell.class, ArcaneResin.class)));
		}

		//in case there are multiple matches, this will return the latest match
		public static int order( Item item ) {
			int catResult = -1, subResult = 0;
			for (int i=0; i < values().length; i++) {
				ArrayList<Class> subOrdering = subOrderings.get(values()[i].superClass);
				if (subOrdering != null){
					for (int j=0; j < subOrdering.size(); j++){
						if (subOrdering.get(j).isInstance(item)){
							catResult = i;
							subResult = j;
						}
					}
				} else {
					if (values()[i].superClass.isInstance(item)) {
						catResult = i;
						subResult = 0;
					}
				}
			}
			if (catResult != -1) return catResult*100 + subResult;

			//items without a category-defined order are sorted based on the spritesheet
			return Short.MAX_VALUE+item.image();
		}

		static {
			GOLD.classes = new Class<?>[]{
					Gold.class };
			GOLD.probs = new float[]{ 1 };
			
			POTION.classes = new Class<?>[]{
				PotionOfStrength.class, //2 drop every chapter, see Dungeon.posNeeded()
				PotionOfHealing.class,
				PotionOfMindVision.class,
				PotionOfFrost.class,
				PotionOfLiquidFlame.class,
				PotionOfToxicGas.class,
				PotionOfHaste.class,
				PotionOfInvisibility.class,
				PotionOfLevitation.class,
				PotionOfParalyticGas.class,
				PotionOfPurity.class,
				PotionOfExperience.class,
				PotionOfBerserk.class,
				PotionOfWeakness.class,
				PotionOfVulnerability.class};
			POTION.defaultProbs  = new float[]{ 0, 3, 2, 1, 2, 1, 1, 1, 1, 1, 1, 1, 0.5f, 1, 1 };
			POTION.defaultProbs2 = new float[]{ 0, 3, 2, 2, 1, 2, 1, 1, 1, 1, 1, 0, 0.5f, 1, 1 };
			POTION.probs = POTION.defaultProbs.clone();
			
			SEED.classes = new Class<?>[]{
					Rotberry.Seed.class, //quest item
					Sungrass.Seed.class,
					Fadeleaf.Seed.class,
					Icecap.Seed.class,
					Firebloom.Seed.class,
					Sorrowmoss.Seed.class,
					Swiftthistle.Seed.class,
					Blindweed.Seed.class,
					Stormvine.Seed.class,
					Earthroot.Seed.class,
					Mageroyal.Seed.class,
					Starflower.Seed.class,
					//腐莓触手之种：进图鉴登记但不进随机掉落池（仅木灵专精经草丛掉落专属获得）
					TendrilPlant.Seed.class};
			SEED.defaultProbs = new float[]{ 0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 0 };
			SEED.probs = SEED.defaultProbs.clone();
			
			SCROLL.classes = new Class<?>[]{
					ScrollOfUpgrade.class, //3 drop every chapter, see Dungeon.souNeeded()
					ScrollOfIdentify.class,
					ScrollOfRemoveCurse.class,
					ScrollOfMirrorImage.class,
					ScrollOfRecharging.class,
					ScrollOfTeleportation.class,
					ScrollOfLullaby.class,
					ScrollOfMagicMapping.class,
					ScrollOfRage.class,
					ScrollOfRetribution.class,
					ScrollOfTerror.class,
					ScrollOfTransmutation.class
			};
			SCROLL.defaultProbs  = new float[]{ 0, 3, 2, 1, 2, 1, 1, 1, 1, 1, 1, 1 };
			SCROLL.defaultProbs2 = new float[]{ 0, 3, 2, 2, 1, 2, 1, 1, 1, 1, 1, 0 };
			SCROLL.probs = SCROLL.defaultProbs.clone();
			
			STONE.classes = new Class<?>[]{
					StoneOfEnchantment.class,   //1 is guaranteed to drop on floors 6-19
					StoneOfIntuition.class,     //1 additional stone is also dropped on floors 1-3
					StoneOfDetectMagic.class,
					StoneOfFlock.class,
					StoneOfShock.class,
					StoneOfBlink.class,
					StoneOfDeepSleep.class,
					StoneOfClairvoyance.class,
					StoneOfAggression.class,
					StoneOfBlast.class,
					StoneOfFear.class,
					StoneOfAugmentation.class,  //1 is sold in each shop
					//特异强化石（纯净/混沌）：进图鉴登记但不进随机掉落池（probs=0，仅世界唯一生成与营地商店）
					SpecialStone.class,
					ChaosSpecialStone.class
			};
			STONE.defaultProbs = new float[]{ 0, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2, 0, 0, 0 };
			STONE.probs = STONE.defaultProbs.clone();

			WAND.classes = new Class<?>[]{
					WandOfMagicMissile.class,
					WandOfLightning.class,
					WandOfDisintegration.class,
					WandOfFireblast.class,
					WandOfCorrosion.class,
					WandOfBlastWave.class,
					WandOfLivingEarth.class,
					WandOfFrost.class,
					WandOfPrismaticLight.class,
					WandOfWarding.class,
					WandOfTransfusion.class,
					WandOfCorruption.class,
					WandOfRegrowth.class,
					ChainWand.class,
					DeathNoteWand.class,
					HurricaneWand.class,
					BoulderWand.class };
			WAND.defaultProbs = new float[]{ 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 0.5f, 0.5f, 0.5f };
			WAND.probs = WAND.defaultProbs.clone();
			
			//see generator.randomWeapon
			WEAPON.classes = new Class<?>[]{};
			WEAPON.probs = new float[]{};
			
			WEP_T1.classes = new Class<?>[]{
					WornShortsword.class,
					MagesStaff.class,
					Dagger.class,
					Gloves.class,
					Rapier.class,
					Cudgel.class,
					GrowthSpear.class,
					BrokenSwordHilt.class,
					SmallWoodenShield.class,
					TenguMagicSword.class,
					ZeldaSword.class,
					PlainSword.class,
					PlainSpear.class
			};
			WEP_T1.defaultProbs = new float[]{ 2, 0, 2, 2, 2, 2, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 2 };
			WEP_T1.probs = WEP_T1.defaultProbs.clone();
			
			WEP_T2.classes = new Class<?>[]{
					Shortsword.class,
					HandAxe.class,
					Spear.class,
					Quarterstaff.class,
					Dirk.class,
					Sickle.class,
					Pickaxe.class,
					IronShovel.class,
					BouncySlimeBall.class,
					IronTrident.class,
					PirateScimitar.class,
					Nunchaku.class,
					SmallHammer.class,
					GodKingSword.class,
					SmallSickle.class,
					MalaySword.class,
					FineSteelSword.class,
					RattanWhip.class,
					SeededWhip.class,
					IronClaw.class,
					BarbedSpear.class,
					//2026-11-01 新增三把 2 阶武器（肉棒不参与任何掉落，仅炼金合成）
					DoubleHeadedSpear.class,
					RubyRadiantSword.class,
					DorjiaSword.class,
					//2026-11-03 单手镰刀（营地 1600 解锁；权重见 itemWeightMultiplier，全局唯一）
					OneHandSickle.class,
					//2026-11-04 圆形小单手盾（2阶真盾牌系）
					SmallRoundShield.class
			};
			WEP_T2.defaultProbs = new float[]{ 2, 2, 2, 2, 2, 2, 0, 2, 0.5f, 0.5f, 2, 2, 2, 0.5f, 1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2 };
			WEP_T2.probs = WEP_T2.defaultProbs.clone();
			
			WEP_T3.classes = new Class<?>[]{
					Sword.class,
					Mace.class,
					Scimitar.class,
					RoundShield.class,
					Sai.class,
					Whip.class,
					HexShield.class,
					IronNunchaku.class,
					ClawHammer.class,
					SpiritSpear.class,
					FineSteelMachete.class,
					MoonBlade.class,
					MultiClaw.class,
					SoothingClaw.class,
					WoodenClub.class,
					ElectromagneticGun.class,
					PinkElectromagneticGun.class,
					PagodaRod.class,
					TFTBlade.class,
					//2026-11-03 强盗掠刀（3 阶全部掉落点，权重 -15%）
					BanditSaber.class
			};
			//精灵长矛：其他职业约 2%（0.37/(18+0.37)），元素精灵/女猎手由 rollIndex 提升为常规权重
			//电磁枪 / 粉色电磁枪（2026-10-27）：按用户指定「稀有」各 0.37，与精灵长矛同档
			//宝塔铁棒 / 投击者之刃（2026-11-03）：常规权重 2
			WEP_T3.defaultProbs = new float[]{ 2, 2, 2, 2, 2, 2, 2, 2, 2, 0.37f, 1, 2, 2, 2, 2, 0.37f, 0.37f, 2, 2, 2 };
			WEP_T3.probs = WEP_T3.defaultProbs.clone();
			
			WEP_T4.classes = new Class<?>[]{
					Longsword.class,
					BattleAxe.class,
					Flail.class,
					RunicBlade.class,
					AssassinsBlade.class,
					Crossbow.class,
					Katana.class,
					SwordOfChange.class,
					TransmutationSword.class,
					GiantShield.class,
					SilverSpear.class,
					SawtoothBloodSword.class,
					EnergizedWarhammer.class,
					//粘咕重锤：改为击杀第 5 层BOSS粘咕时 50% 概率专属掉落，不再进入常规掉落池
					//音叉：营地 1500 金解锁后进 4 阶池，权重再降 50%（见 itemWeightMultiplier）
					TuningFork.class,
					//2026-11-03 锯齿强盗弯刀（营地 1200 解锁；权重 -15%）
					SawtoothBanditScimitar.class,
					//2026-11-04 不完整的海神三叉戟（4阶近战+投掷，套件+电场升阶为海神三叉戟）
					IncompleteTrident.class
			};
			//锯刃血剑：掉落权重比常规 4 阶低 40%（常规 2 → 1.2）
			WEP_T4.defaultProbs = new float[]{ 2, 2, 2, 2, 2, 2, 2, 0.6f, 0.5f, 2, 0.6f, 1.2f, 2, 2, 2, 2 };
			WEP_T4.probs = WEP_T4.defaultProbs.clone();
			
			WEP_T5.classes = new Class<?>[]{
					Greatsword.class,
					WarHammer.class,
					Glaive.class,
					Greataxe.class,
					Greatshield.class,
					Gauntlet.class,
					WarScythe.class,
					DeathBlade.class,
					HeavyHammer.class,
					HuashanAxe.class,
					BombFactory.class,
					DiamondGreatHammer.class,
					//2026-11-04 巨像之盾（5阶真盾牌系）
					ColossusShield.class,
					//2026-11-04 噬血剑（5阶吸血剑，仅专属掉落；权重0=图鉴/嬗变可得）
					BloodthirstSword.class,
					SkinningCleaver.class,
					TriangularDagger.class,
					HomesteadGuardSword.class,
					SerpentSpear.class,
					QinggangSword.class,
					Lyre.BitterLyre.class,
					Lyre.SighingLyre.class,
					Lyre.ProudLyre.class,
					//地狱十八层5阶武器（常规 5 阶池权重 -80%，黑暗宝箱 -20%；鬼武士/死神各自专属掉落首杀 35%/后续 15% 全局限 1）
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DemonSlayerBlade.class,
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe.class,
					//神龙之庵 & 幽默三连飞镖（2026-12-20：常规 5 阶池 -25%，鼠王宝库/次级 BOSS 房默认权重不变）
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.class,
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart.class
			};
			//噬血剑：不参与常规掉落（权重 0 = 图鉴/嬗变可得；仅吸血鬼/虚空宝箱/次级BOSS金宝箱专属掉落）
			//三把琴：权重由 1.8 调整为 1.75；鬼灭之刃/死神镰刀/神龙之庵/幽默三连飞镖：默认权重 2，经 itemWeightMultiplier 打折
			WEP_T5.defaultProbs = new float[]{ 2, 2, 2, 2, 2, 2, 2, 0.6f, 0.6f, 2, 2, 2, 2, 0,
					2, 2, 2, 2, 2, 1.75f, 1.75f, 1.75f, 2, 2, 2, 2 };
			WEP_T5.probs = WEP_T5.defaultProbs.clone();
			
			//see Generator.randomArmor
			ARMOR.classes = new Class<?>[]{
					ClothArmor.class,
					LeatherArmor.class,
					MailArmor.class,
					ScaleArmor.class,
					PlateArmor.class,
					WarriorArmor.class,
					MageArmor.class,
					RogueArmor.class,
					HuntressArmor.class,
					DuelistArmor.class,
					ClericArmor.class
			};
			ARMOR.probs = new float[]{ 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0 };
			
			//see Generator.randomMissile
			MISSILE.classes = new Class<?>[]{};
			MISSILE.probs = new float[]{};
			
			MIS_T1.classes = new Class<?>[]{
					ThrowingStone.class,
					ThrowingKnife.class,
					ThrowingSpike.class,
					Dart.class
			};
			MIS_T1.defaultProbs = new float[]{ 3, 3, 3, 0 };
			MIS_T1.probs = MIS_T1.defaultProbs.clone();
			
			MIS_T2.classes = new Class<?>[]{
					FishingSpear.class,
					ThrowingClub.class,
					Shuriken.class,
					BrokenBlade.class,
					BambooSpear.class
			};
			MIS_T2.defaultProbs = new float[]{ 3, 3, 3, 0.5f, 3 };
			MIS_T2.probs = MIS_T2.defaultProbs.clone();

			MIS_T3.classes = new Class<?>[]{
					ThrowingSpear.class,
					Kunai.class,
					Bolas.class,
					IronThrowingKnife.class,
					SmallThrowingAxe.class
			};
			MIS_T3.defaultProbs = new float[]{ 3, 3, 3, 3, 3 };
			MIS_T3.probs = MIS_T3.defaultProbs.clone();
			
			MIS_T4.classes = new Class<?>[]{
					Javelin.class,
					Tomahawk.class,
					HeavyBoomerang.class,
					NinjaThrowingKnife.class
			};
			MIS_T4.defaultProbs = new float[]{ 3, 3, 3, 3 };
			MIS_T4.probs = MIS_T4.defaultProbs.clone();
			
			MIS_T5.classes = new Class<?>[]{
					Trident.class,
					ThrowingHammer.class,
					ForceCube.class,
					// 电羊回旋角：仅用于"传说天赋·变化"池（LegendTalentFuncs.allMissileClasses 遍历 classes），
					// 权重 0 使其永不从常规掉落/商店/宝箱出现；来源仅电羊掉落或变化
					ElectricHorn.class,
					SkySplitterAxe.class
			};
			MIS_T5.defaultProbs = new float[]{ 3, 3, 3, 0, 3 };
			MIS_T5.probs = MIS_T5.defaultProbs.clone();
			
			FOOD.classes = new Class<?>[]{
					Food.class,
					Pasty.class,
					MysteryMeat.class };
			FOOD.defaultProbs = new float[]{ 4, 1, 0 };
			FOOD.probs = FOOD.defaultProbs.clone();
			
			RING.classes = new Class<?>[]{
					RingOfAccuracy.class,
					RingOfArcana.class,
					RingOfElements.class,
					RingOfEnergy.class,
					RingOfEvasion.class,
					RingOfForce.class,
					RingOfFuror.class,
					RingOfHaste.class,
					RingOfMight.class,
					RingOfSharpshooting.class,
					RingOfTenacity.class,
					RingOfWealth.class,
					MagicRing.class,
					SummonRing.class};
				RING.defaultProbs = new float[]{ 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3 };
				RING.probs = RING.defaultProbs.clone();
			
			ARTIFACT.classes = new Class<?>[]{
					AlchemistsToolkit.class,
					ChaliceOfBlood.class,
					CloakOfShadows.class,
					DriedRose.class,
					EtherealChains.class,
					HolyTome.class,
					HornOfPlenty.class,
					MasterThievesArmband.class,
					SandalsOfNature.class,
					SkeletonKey.class,
					TalismanOfForesight.class,
					TimekeepersHourglass.class,
					UnstableSpellbook.class,
					DefuseArtifact.class
			};
			ARTIFACT.defaultProbs = new float[]{ 1, 1, 0, 1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1 };
			ARTIFACT.probs = ARTIFACT.defaultProbs.clone();

			//Trinkets are unique like artifacts, but unlike them you can only have one at once
			//So we don't need the same enforcement of uniqueness
			TRINKET.classes = new Class<?>[]{
					RatSkull.class,
					ParchmentScrap.class,
					PetrifiedSeed.class,
					ExoticCrystals.class,
					MossyClump.class,
					DimensionalSundial.class,
					ThirteenLeafClover.class,
					TrapMechanism.class,
					MimicTooth.class,
					WondrousResin.class,
					EyeOfNewt.class,
					SaltCube.class,
					VialOfBlood.class,
					ShardOfOblivion.class,
					ChaoticCenser.class,
					FerretTuft.class,
					CrackedSpyglass.class,
					TrapConjurer.class,
					ClockworkBoots.class,
					GangQiTalisman.class,
					ShrimpMask.class,
					VigorGrass.class,
					OddMagicBullet.class,
					EmergencyBottle.class,
					StoneGolemDoll.class,
					//超级饰品（2026-10-29）：默认权重 0，仅 SuperTrinketSystem 随机池启用
					SuperBloodBun.class,
					SuperDarkCurse.class,
					SuperBoombox.class,
					SuperLudenEcho.class,
					SuperBloodBag.class,
					SuperGreedyFork.class,
					SuperFlameHeart.class,
					SuperImmortalHeart.class,
					SuperElfStone.class,
					SuperBossChest.class,
					SuperBandage.class,
					SuperChangeTrinket.class,
					SuperAutoFeeder.class,
					EnmaHeart.class,
					SuperWhirlTrap.class,
					SuperEyeOfNewt.class,
					SuperVialOfBlood.class,
					SuperTrapMechanism.class,
					DarkAmulet.class,
					CthulhuEyeTrinket.class,
					BloodShieldTrinket.class,
					BlackDragonCrystal.class,
					SuperStoneGolemDoll.class,
					//空手体系（2026-11-20）：点穴宝典仅空手催化剂出现，常规权重 0
					DianXueBook.class,
					OddEvenTrinket.class,
					TyrantBladeTrinket.class
			};
			TRINKET.defaultProbs = new float[]{
					1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1,
					0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
					0, 1, 1
			};
			TRINKET.probs = TRINKET.defaultProbs.clone();

			for (Category cat : Category.values()){
				if (cat.defaultProbs2 != null){
					cat.defaultProbsTotal = new float[cat.defaultProbs.length];
					for (int i = 0; i < cat.defaultProbs.length; i++){
						cat.defaultProbsTotal[i] = cat.defaultProbs[i] + cat.defaultProbs2[i];
					}
				}
			}
		}
	}

	private static final float[][] floorSetTierProbs = new float[][] {
			{0, 75, 20,  4,  1},
			{0, 25, 50, 20,  5},
			{0,  0, 40, 50, 10},
			{0,  0, 20, 40, 40},
			{0,  0,  0, 20, 80}
	};

	/**
	 * 观察者模式：前 2 层不掉「力量需求 > 13」的武器/防具（玩家 2026-10-07 点名）。
	 *
	 * 力量需求 = 8 + 阶*2（Weapon.STRReq），所以 3 阶是 14 > 13 —— 前 2 层等于只出 1~2 阶（10 / 12）。
	 * 放在这里是因为近战武器 / 投掷武器 / 护甲三条产出链的阶层 roll 是同一个出口，
	 * 在这儿夹一刀，常规掉落、宝箱、房间奖品、findPrizeItem 全都自动跟上，不用逐个调用点去补。
	 * 注意 floorSet = depth/5，前 2 层恒为 0，该档 tier1 权重本来就是 0，所以 min(idx,1) 实际就是「只出 2 阶」。
	 */
	private static int effectiveDepth() {
		return com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				? com.shatteredpixel.shatteredpixeldungeon.TrialMode.contentDepth()
				: Dungeon.depth;
	}

	private static int defaultFloorSet() {
		return Math.min( floorSetTierProbs.length - 1, Math.max( 0, effectiveDepth() / 5 ) );
	}

	private static int cappedTierIdx( int floorSet ) {
		floorSet = (int) GameMath.gate( 0, floorSet, floorSetTierProbs.length - 1 );
		int idx = Random.chances( floorSetTierProbs[floorSet] );
		if (Dungeon.hero != null) {
			float gemBoost = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects
					.orangeHighTierEquipChance( Dungeon.hero );
			if (gemBoost > 0f && idx < floorSetTierProbs[floorSet].length - 1 && Random.Float() < gemBoost) {
				idx++;
			}
		}
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& Dungeon.branch == 0 && Dungeon.depth <= 2) {
			idx = Math.min( idx, 1 );
		}
		return idx;
	}

	private static boolean usingFirstDeck = false;
	private static HashMap<Category,Float> defaultCatProbs = new LinkedHashMap<>();
	private static HashMap<Category,Float> categoryProbs = new LinkedHashMap<>();

	public static void fullReset() {
		usingFirstDeck = Random.Int(2) == 0;
		generalReset();
		for (Category cat : Category.values()) {
			cat.using2ndProbs =  cat.defaultProbs2 != null && Random.Int(2) == 0;
			reset(cat);
			if (cat.defaultProbs != null) {
				cat.seed = Random.Long();
				cat.dropped = 0;
			}
		}
	}

	public static void generalReset(){
		for (Category cat : Category.values()) {
			categoryProbs.put( cat, usingFirstDeck ? cat.firstProb : cat.secondProb );
			defaultCatProbs.put( cat, cat.firstProb + cat.secondProb );
		}
	}

	public static void reset(Category cat){
		if (cat.defaultProbs != null) {
			if (cat.defaultProbs2 != null){
				cat.using2ndProbs = !cat.using2ndProbs;
				cat.probs = cat.using2ndProbs ? cat.defaultProbs2.clone() : cat.defaultProbs.clone();
			} else {
				cat.probs = cat.defaultProbs.clone();
			}
		}
	}

	/**
	 * 随机池 roll（含"未解锁武器"门控）。
	 * 未解锁的锁定武器（死亡笔记 / 小镰刀 / 马来剑）在本次 roll 中临时把权重置 0 后抽取，
	 * 抽取后立即还原：池的权重定义不变，只影响本次抽取；非门控情形与 Random.chances 行为完全一致。
	 */
	private static int rollIndex(Category cat, float[] probs){
		return rollIndex(cat, probs, true);
	}

	/**
	 * @param applyItemWeights 是否套用"新武器掉落权重倍率"（见 {@link #itemWeightMultiplier}）。
	 *                         正常掉落/商店走 true；次级 BOSS 库房等"默认权重"路径传 false。
	 */
	private static int rollIndex(Category cat, float[] probs, boolean applyItemWeights){
		//职业权重覆盖：精灵长矛在 3 阶近战池中对元素精灵/女猎手为常规权重，其他职业压低到约 2%
		int overrideIdx = -1;
		float overrideVal = -1f;
		for (int i = 0; i < probs.length && i < cat.classes.length; i++){
			float ov = classWeightOverride( cat, i );
			if (ov >= 0f){
				overrideIdx = i;
				overrideVal = ov;
				break;
			}
		}

		boolean[] gated = null;
		for (int i = 0; i < probs.length; i++){
			if (i < cat.classes.length && (CampMerchant.isGated( cat.classes[i] )
					|| PokemonWeaponPolicy.blocked(cat.classes[i])
					//死亡笔记（2026-11-05）：本局已生成过 → 本次 roll 临时排除（全局每局至多 1 把）
					|| (cat.classes[i] == DeathNoteWand.class && Dungeon.LimitedDrops.DEATH_NOTE.count > 0)
					//成就门控：未解锁「大道至简」时，罡气护符不参与任何饰品抽取（炼金/嬗变/变化等）
					|| (cat == Category.TRINKET && cat.classes[i] == GangQiTalisman.class
						&& !MetaProgress.isGasTalismanUnlocked()))){
				if (gated == null) gated = new boolean[probs.length];
				gated[i] = true;
			}
		}

		//花园剑系武器：按楼层深度调整权重（前 5 层更多、10 层起不出现的武器在此处理）
		float[] depthMul = null;
		boolean[] hasDepth = null;
		for (int i = 0; i < probs.length && i < cat.classes.length; i++){
			float m = depthWeightMultiplier( cat.classes[i] );
			if (m != 1f){
				if (depthMul == null){ depthMul = new float[probs.length]; hasDepth = new boolean[probs.length]; }
				depthMul[i] = m;
				hasDepth[i] = true;
			}
		}

		//新增武器：按物品的掉落权重倍率（藤条/粘种 ×0.4、盈能战锤 ×0.75）
		float[] itemMul = null;
		boolean[] hasItem = null;
		if (applyItemWeights){
			for (int i = 0; i < probs.length && i < cat.classes.length; i++){
				float m = itemWeightMultiplier( cat.classes[i] );
				if (m != 1f){
					if (itemMul == null){ itemMul = new float[probs.length]; hasItem = new boolean[probs.length]; }
					itemMul[i] = m;
					hasItem[i] = true;
				}
			}
		}

		if (gated == null && overrideIdx == -1 && depthMul == null && itemMul == null){
			return Random.chances( probs );
		}

		float[] saved = new float[probs.length];
		boolean[] changed = new boolean[probs.length];
		if (overrideIdx != -1){
			saved[overrideIdx] = probs[overrideIdx];
			probs[overrideIdx] = overrideVal;
			changed[overrideIdx] = true;
		}
		if (gated != null){
			for (int i = 0; i < probs.length; i++){
				if (gated[i]){
					saved[i] = probs[i];
					probs[i] = 0f;
					changed[i] = true;
				}
			}
		}
		if (depthMul != null){
			for (int i = 0; i < probs.length; i++){
				if (hasDepth[i]){
					//与门控重叠时不覆盖已保存的原始权重
					if (!changed[i]){ saved[i] = probs[i]; changed[i] = true; }
					probs[i] = (depthMul[i] <= 0f) ? 0f : probs[i] * depthMul[i];
				}
			}
		}
		if (itemMul != null){
			for (int i = 0; i < probs.length; i++){
				if (hasItem[i]){
					if (!changed[i]){ saved[i] = probs[i]; changed[i] = true; }
					probs[i] = probs[i] * itemMul[i];
				}
			}
		}
		int idx = Random.chances( probs );
		for (int i = 0; i < probs.length; i++){
			if (changed[i]){
				probs[i] = saved[i];
			}
		}
		return idx;
	}

	/** 黑暗宝箱抽取作用域：为 true 时鬼灭之刃/死神镰刀按 -20%（0.8f）倍率计权，否则 -80%（0.2f）。 */
	private static int darkChestRollDepth = 0;

	public static Item randomForDarkChest() {
		darkChestRollDepth++;
		try {
			return random();
		} finally {
			darkChestRollDepth--;
		}
	}

	/**
	 * 新增武器在掉落池中的权重倍率：藤条鞭子/粘种之鞭子 ×0.4、盈能战锤 ×0.75，其余 1。
	 */
	private static float itemWeightMultiplier( Class<?> cls ){
		if (cls == RattanWhip.class || cls == SeededWhip.class) return 0.4f;
		if (cls == EnergizedWarhammer.class) return 0.75f;
		if (cls == HuashanAxe.class) return 0.8f;   //华山力斧：比常规5阶低20%
		if (cls == TuningFork.class) return 0.5f;   //音叉：解锁后进4阶池，概率下降50%
		//2026-11-03 六把镰刀/弯刀：按用户口径在常规权重上打折
		if (cls == BanditSaber.class) return 0.85f;             //强盗掠刀：-15%
		if (cls == SawtoothBanditScimitar.class) return 0.85f;  //锯齿强盗弯刀：-15%
		if (cls == OneHandSickle.class){
			//单手镰刀：掉落率降低 70%，且全局唯一（已掉落后权重归零）（2026-11-14 用户口径：50%→70%）
			return Dungeon.LimitedDrops.ONE_HAND_SICKLE.count > 0 ? 0f : 0.30f;
		}
		//鬼灭之刃 / 死神镰刀：常规 5 阶池 -80%（×0.2），黑暗宝箱 -20%（×0.8）
		if (cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DemonSlayerBlade.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe.class){
			return darkChestRollDepth > 0 ? 0.8f : 0.2f;
		}
		//神龙之庵 / 幽默三连飞镖：常规 5 阶池 -25%（×0.75）；鼠王宝库/次级 BOSS 房走默认权重路径（不受影响）
		if (cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.class
				|| cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart.class){
			return 0.75f;
		}
		//新手保护机制（2026-10-15）：前 3 局神王之剑·一阶（2阶近战池）权重相对提升 15%
		if (cls == GodKingSword.class && MetaProgress.newbieProtectionActive()) return 1.15f;
		return 1f;
	}

	/**
	 * 精灵长矛在 3 阶近战池中的职业权重：元素精灵/女猎手为常规权重(2)，其他职业约 2%(0.37)。
	 * 返回 <0 表示该条目不做覆盖。
	 */
	private static float classWeightOverride( Category cat, int idx ){
		if (cat == Category.WEP_T3
				&& cat.classes[idx] == SpiritSpear.class){
			boolean favored = Dungeon.hero != null
					&& (Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF
						|| Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS);
			return favored ? 2f : 0.37f;
		}
		return -1f;
	}

	/**
	 * 花园剑系武器：按楼层深度调整掉落权重的倍率。
	 * 「一把普通的剑 / 精钢剑」：1~5 层 ×2、6~9 层 ×0.5、10 层起 0（完全不出现）。
	 * 其余武器返回 1（不改动权重、不改变随机流）。
	 */
	private static float depthWeightMultiplier( Class<?> cls ){
		if (cls == PlainSword.class || cls == FineSteelSword.class){
			int d = effectiveDepth();
			if (d >= 10) return 0f;
			if (d <= 5) return 2f;
			return 0.5f;
		}
		return 1f;
	}

	//reverts changes to drop chances generates by this item
	//equivalent of shuffling the card back into the deck, does not preserve order!
	public static void undoDrop(Item item){
		undoDrop(item.getClass());
	}

	@SuppressWarnings({"rawtypes", "unchecked"})
	public static void undoDrop(Class cls){
		for (Category cat : Category.values()){
			if (cls.isAssignableFrom(cat.superClass)){
				undoDrop(cat, cls);
			}
		}
	}

	/** Restore a rerolled card when the caller knows the source deck and original class. */
	public static void undoDrop(Category cat, Class<?> cls){
		if (cat.defaultProbs == null) return;
		for (int i = 0; i < cat.classes.length; i++){
			if (cls == cat.classes[i]){
				cat.probs[i]++;
				return;
			}
		}
	}
	
	public static Item random() {
		Category cat = Random.chances( categoryProbs );
		if (cat == null){
			usingFirstDeck = !usingFirstDeck;
			generalReset();
			cat = Random.chances( categoryProbs );
		}
		categoryProbs.put( cat, categoryProbs.get( cat ) - 1);

		if (cat == Category.SEED) {
			//We specifically use defaults for seeds here because, unlike other item categories
			// their predominant source of drops is grass, not levelgen. This way the majority
			// of seed drops still use a deck, but the few that are spawned by levelgen are consistent
			return randomUsingDefaults(cat);
		} else {
			return random(cat);
		}
	}

	public static Item randomUsingDefaults(){
		return randomUsingDefaults(Random.chances( defaultCatProbs ));
	}
	
	public static Item random( Category cat ) {
		//超级饰品开启时：饰品池统一走超级池（已解锁超级饰品 + 原版饰品 ×0.5）
		if (cat == Category.TRINKET && SuperTrinketSystem.enabled()){
			return SuperTrinketSystem.randomTrinket();
		}
		switch (cat) {
			case ARMOR:
				return randomArmor();
			case WEAPON:
				return randomWeapon();
			case MISSILE:
				//盈能火炮：通用投掷武器掉落出口，5阶时 10%（女猎手 20%）改写
				return com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon
						.maybeDrop(randomMissile());
			case ARTIFACT:
				Item item = randomArtifact();
				//if we're out of artifacts, return a ring instead.
				//do not use decks for that ring, as the # of artifacts genned can vary by gameplay
				return item != null ? item : randomUsingDefaults(Category.RING);
			default:
				if (cat.defaultProbs != null && cat.seed != null){
					Random.pushGenerator(cat.seed);
					for (int i = 0; i < cat.dropped; i++) Random.Long();
				}

				int i;
				//家园系统（2026-11-18）：POTION/SCROLL 按本局白名单过滤；其他分类 allowedMask 返回 null，零行为变化
				HomeFilter.Snapshot homeFilter = HomeFilter.forGeneration();
				boolean[] allowed = homeFilter.allowedMask( cat );
				if (allowed == null){
					i = rollIndex(cat, cat.probs);
					if (i == -1) {
						reset(cat);
						i = rollIndex(cat, cat.probs);
					}
				} else {
					float[] masked = homeFilter.mask( cat, cat.probs );
					i = rollIndex(cat, masked);
					if (i == -1){
						//牌库里允许项被抽空：只给允许项恢复默认权重，再抽一次
						resetFiltered( cat, allowed );
						masked = homeFilter.mask( cat, cat.probs );
						i = rollIndex(cat, masked);
					}
					if (i == -1){
						//兜底：允许项默认权重全为 0（例如只剩力量/升级保底）或配置损坏 → 退回原始池
						reset(cat);
						i = rollIndex(cat, cat.probs);
					}
				}
				if (i == -1){
					//防御：极端情况下（池内全部不可 roll）退回首个条目，避免越界
					i = 0;
				}
				if (cat.defaultProbs != null) cat.probs[i]--;
				Class<?> itemCls = cat.classes[i];

				if (cat.defaultProbs != null && cat.seed != null){
					Random.popGenerator();
					cat.dropped++;
				}

				if (ExoticPotion.regToExo.containsKey(itemCls)){
					if (Random.Float() < ExoticCrystals.consumableExoticChance()){
						Class<?> target = ExoticPotion.regToExo.get(itemCls);
						//家园白名单：合剂未勾选则保留基础药水
						if (homeFilter.isAllowed( target )) itemCls = target;
					}
				} else if (ExoticScroll.regToExo.containsKey(itemCls)){
					if (Random.Float() < ExoticCrystals.consumableExoticChance()){
						Class<?> target = ExoticScroll.regToExo.get(itemCls);
						//家园白名单：异界秘卷未勾选则保留基础卷轴
						if (homeFilter.isAllowed( target )) itemCls = target;
					}
				}

				itemCls = applyHomePotion( itemCls );
				itemCls = applyHomeScroll( itemCls );
				Item result = ((Item) Reflection.newInstance(itemCls)).random();
				//神圣之剑：所有产出 5 阶近战武器处 0.2% 概率改写为一阶神圣之剑（前提背包内无神王之剑）
				if (cat == Category.WEP_T5){
					//新手保护机制（2026-10-15）：前 3 局一阶神圣之剑产出概率相对提升 15%
					float holyChance = 0.002f;
					if (MetaProgress.newbieProtectionActive()) holyChance *= 1.15f;
					result = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword
							.maybeReplaceWeapon(result, holyChance);
				}
				//福星剑（福星系统）：本局种子命中时，1 阶近战掉落按 10% 改写为福星剑（每局至多 1 把）
				if (cat == Category.WEP_T1){
					result = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LuckyStarSword
							.maybeDrop(result);
				}
				//忍者刮刀（2026-10-21）：所有产出 2 阶近战武器处 12% 概率改写
				if (cat == Category.WEP_T2){
					result = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NinjaScraper
							.maybeDrop(result);
					//单手镰刀：全局唯一，首次产出后记账
					result = OneHandSickle.markDrop(result);
				}
				//词条挑战：随机生成出口（含 WEP_T#/MIS_T# 等直接调用）统一尝试附加词条
				AffixRoller.tryAffix(result);
				//死亡笔记（2026-11-05）：全局每局至多 1 把，所有随机池出口统一记账兜底
				result = DeathNoteWand.markDrop(result);
				return PokemonWeaponPolicy.filter(result);
		}
	}

	//overrides any deck systems and always uses default probs
	// except for artifacts, which must always use a deck
	public static Item randomUsingDefaults( Category cat ){
		if (cat == Category.TRINKET && SuperTrinketSystem.enabled()){
			return SuperTrinketSystem.randomTrinket();
		}
		//家园系统（2026-11-18）：POTION/SCROLL 按本局白名单过滤
		HomeFilter.Snapshot homeFilter = HomeFilter.forGeneration();
		boolean[] allowed = homeFilter.allowedMask( cat );
		if (cat == Category.WEAPON){
			return randomWeapon(true);
		} else if (cat == Category.MISSILE){
			//盈能火炮：通用投掷武器掉落出口（默认权重），5阶时 10%（女猎手 20%）改写
			return com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon
					.maybeDrop(randomMissile(true));
		} else if (cat.defaultProbs == null || cat == Category.ARTIFACT) {
			return random(cat);
		} else if (cat.defaultProbsTotal != null){
			//"默认权重"路径（次级 BOSS 库房等）：不套用新武器掉落权重倍率
			int idx;
			if (allowed != null){
				float[] masked = homeFilter.mask( cat, cat.defaultProbsTotal );
				idx = rollIndex(cat, masked, false);
				if (idx == -1) idx = firstAllowed( cat, allowed );
			} else {
				idx = rollIndex(cat, cat.defaultProbsTotal, false);
			}
			if (idx == -1){
				idx = 0;
			}
			Item result = ((Item) Reflection.newInstance( applyHomeScroll( cat.classes[idx] ) )).random();
			AffixRoller.tryAffix(result);
			return PokemonWeaponPolicy.filter(result);
		} else {
			//"默认权重"路径（次级 BOSS 库房等）：不套用新武器掉落权重倍率
			int idx;
			if (allowed != null){
				float[] masked = homeFilter.mask( cat, cat.defaultProbs );
				idx = rollIndex(cat, masked, false);
				if (idx == -1) idx = firstAllowed( cat, allowed );
			} else {
				idx = rollIndex(cat, cat.defaultProbs, false);
			}
			if (idx == -1){
				idx = 0;
			}
			Class<?> itemCls = cat.classes[idx];

			if (ExoticPotion.regToExo.containsKey(itemCls)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					Class<?> target = ExoticPotion.regToExo.get(itemCls);
					//家园白名单：合剂未勾选则保留基础药水
					if (homeFilter.isAllowed( target )) itemCls = target;
				}
			} else if (ExoticScroll.regToExo.containsKey(itemCls)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					Class<?> target = ExoticScroll.regToExo.get(itemCls);
					//家园白名单：异界秘卷未勾选则保留基础卷轴
					if (homeFilter.isAllowed( target )) itemCls = target;
				}
			}

			itemCls = applyHomeScroll( itemCls );
			Item result = ((Item) Reflection.newInstance(itemCls)).random();
				//福星剑（福星系统）：本局种子命中时，1 阶近战掉落按 10% 改写为福星剑（每局至多 1 把）
				if (cat == Category.WEP_T1){
					result = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.LuckyStarSword
							.maybeDrop(result);
				}
				//忍者刮刀（2026-10-21）：所有产出 2 阶近战武器处 12% 概率改写
				if (cat == Category.WEP_T2){
					result = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NinjaScraper
							.maybeDrop(result);
					//单手镰刀：全局唯一，首次产出后记账
					result = OneHandSickle.markDrop(result);
				}
				//词条挑战：随机生成出口（含 WEP_T#/MIS_T# 等直接调用）统一尝试附加词条
				AffixRoller.tryAffix(result);
				//死亡笔记（2026-11-05）：全局每局至多 1 把，所有随机池出口统一记账兜底
				result = DeathNoteWand.markDrop(result);
				return PokemonWeaponPolicy.filter(result);
		}
	}
	
	public static Item random( Class<? extends Item> cl ) {
		Item result = Reflection.newInstance(cl).random();
		AffixRoller.tryAffix(result);
		return result;
	}

	/**
	 * 家园白名单：按默认权重抽一个允许的类。
	 * <p>
	 * 供绕过牌库的随机路径使用（魅魔、天蝎、神秘卷轴、精英掉落），
	 * 不消耗牌库计数，语义与原来的 {@code Random.oneOf(classes)} 一致，只是会跳过被禁用的类。
	 */
	public static Class<?> randomClassFiltered( Category cat ){
		if (cat == null || cat.classes == null || cat.classes.length == 0){
			return null;
		}
		HomeFilter.Snapshot homeFilter = HomeFilter.forGeneration();
		boolean[] allowed = homeFilter.allowedMask( cat );
		float[] base = cat.defaultProbsTotal != null ? cat.defaultProbsTotal : cat.defaultProbs;
		int idx = -1;
		if (base != null){
			float[] weights = allowed == null ? base : homeFilter.mask( cat, base );
			idx = rollIndex( cat, weights, false );
		}
		if (idx == -1 && allowed != null){
			idx = firstAllowed( cat, allowed );
		}
		if (idx == -1){
			idx = 0;
		}
		return applyHomeScroll( applyHomePotion( cat.classes[idx] ) );
	}

	/**
	 * 家园药水格子（v5）：只作用于随机生成出口；固定来源与炼金产出不走这里。
	 */
	private static Class<?> applyHomePotion( Class<?> cls ){
		if (cls != null && Potion.class.isAssignableFrom( cls )){
			return com.shatteredpixel.shatteredpixeldungeon.home.HomePotionConfig
					.forGeneration().replace( cls );
		}
		return cls;
	}

	/**
	 * 家园卷轴格子（v6，图书馆）：只作用于随机生成出口；固定来源与炼金产出不走这里。
	 */
	private static Class<?> applyHomeScroll( Class<?> cls ){
		if (cls != null && com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll.class.isAssignableFrom( cls )){
			return com.shatteredpixel.shatteredpixeldungeon.home.HomeScrollConfig
					.forGeneration().replace( cls );
		}
		return cls;
	}

	/**
	 * 家园白名单：牌库耗尽时只给「允许项」恢复默认权重，禁用项保持 0。
	 * <p>
	 * 会按原版规则切换第一/第二套牌库；若允许项在两套牌库里默认权重都是 0，
	 * 则不切牌库并返回，让调用方走原始池兜底。
	 */
	private static void resetFiltered( Category cat, boolean[] allowed ){
		if (cat.defaultProbs == null) return;

		float[] def;
		boolean nextSecond = cat.defaultProbs2 != null && !cat.using2ndProbs;
		if (cat.defaultProbs2 != null){
			def = nextSecond ? cat.defaultProbs2 : cat.defaultProbs;
		} else {
			def = cat.defaultProbs;
		}

		boolean any = false;
		for (int i = 0; i < def.length && i < allowed.length; i++){
			if (allowed[i] && def[i] > 0f){
				any = true;
				break;
			}
		}
		if (!any) return;

		if (cat.defaultProbs2 != null){
			cat.using2ndProbs = nextSecond;
		}
		float[] out = new float[def.length];
		for (int i = 0; i < def.length; i++){
			out[i] = (i < allowed.length && allowed[i]) ? def[i] : 0f;
		}
		cat.probs = out;
	}

	/** 家园白名单：首个允许项；没有返回 -1 */
	private static int firstAllowed( Category cat, boolean[] allowed ){
		if (allowed == null) return -1;
		for (int i = 0; i < allowed.length && i < cat.classes.length; i++){
			if (allowed[i]) return i;
		}
		return -1;
	}

	public static Armor randomArmor(){
		return randomArmor(defaultFloorSet());
	}
	
	public static Armor randomArmor(int floorSet) {

		floorSet = (int)GameMath.gate(0, floorSet, floorSetTierProbs.length-1);

		//4阶变化之甲：在较深层低概率出现
		if (floorSet >= 3 && Random.Float() < 0.05f){
			ArmorOfChange a = new ArmorOfChange();
			a.random();
			AffixRoller.tryAffix(a);
			return a;
		}

		//三件一阶护甲（2026-11-03）：1~9 层独立衰减通道（基础 20%，第 4 层后线性衰竭为 0）。
		//命中后在多兰/水流/寒冰中按权重抽取；寒冰仅冰原主题局参与（非冰原不掉，用户裁决）。
		Armor earlySpecial = rollEarlyArmorDrop();
		if (earlySpecial != null){
			earlySpecial.random();
			AffixRoller.tryAffix(earlySpecial);
			return earlySpecial;
		}

		//先按常规护甲的阶层概率roll出阶层，再在本阶普通护甲与新增自定义护甲中等权选择
		int tierIdx = cappedTierIdx(floorSet);
		Armor a = (Armor)Reflection.newInstance( pickArmorClass( tierIdx ) );

		//全能护甲：金箱/掉宝等所有5阶护甲产出路径按 0.2% 概率改写
		if (tierIdx == 4 && Random.Float() < 0.002f){
			a = new PrismaticArmor();
		}

		a.random();
		AffixRoller.tryAffix(a);
		return a;
	}

	/**
	 * 三件一阶护甲的早期掉落通道（1~9 层；基础概率 20%，深度衰减：1~4 层 ×1.0，
	 * 5~8 层 ×0.8/0.6/0.4/0.2，9 层 ×0；用户裁决 Q1-A）。
	 * 候选权重：冰原主题局 多兰1:水流1:寒冰2；非冰原局 多兰1:水流1（寒冰非冰原不掉）。
	 * @return 命中返回新甲（未 random()）；未命中返回 null（走常规通道）
	 */
	private static Armor rollEarlyArmorDrop() {
		int depth = effectiveDepth();
		if (depth < 1 || depth > 9){
			return null;
		}
		float decay;
		switch (depth){
			case 5: decay = 0.8f; break;
			case 6: decay = 0.6f; break;
			case 7: decay = 0.4f; break;
			case 8: decay = 0.2f; break;
			case 9: decay = 0f; break;
			default: decay = 1f; break; //1~4 层满概率
		}
		if (decay <= 0f || Random.Float() >= 0.2f * decay){
			return null;
		}
		boolean snowfield = Dungeon.snowfieldThisRun;
		float[] weights = snowfield
				? new float[]{ 1f, 1f, 2f }   //多兰 / 水流 / 寒冰（冰原额外提升）
				: new float[]{ 1f, 1f, 0f };  //非冰原：寒冰不参与
		int idx = Random.chances( weights );
		switch (idx){
			case 0: return new DoranArmor();
			case 1: return new WaterFlowArmor();
			default: return new com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor();
		}
	}

	/**
	 * 词条挑战·商店额外货品：按指定阶位生成一件普通护甲（不诅咒、0级、已鉴定、掷词条）。
	 * tierIdx 对应 ARMOR.classes[0..4]，与 randomTierWeapon 的索引口径一致。
	 */
	public static Armor randomTierArmor( int tierIdx ){
		Armor a = (Armor)Reflection.newInstance( pickArmorClass( tierIdx ) );
		a.cursed = false;
		a.cursedKnown = true;
		a.level( 0 );
		a.identify( false );
		AffixRoller.tryAffix( a );
		return a;
	}

	/**
	 * 空手道双甲（空手道布衣/跆拳道黑袍）在护甲池中的权重：
	 * 常规为普通护甲的 20%（概率降低80%）；玩家未装备武器（空手流派）时为正常值 +20%（1.2 倍）。
	 */
	private static float karateRobeDropWeight(){
		Hero hero = Dungeon.hero;
		if (hero != null && hero.belongings.weapon == null){
			return 1.2f;
		}
		return 0.2f;
	}

	/**
	 * 按阶层返回"普通护甲+该阶自定义护甲"的候选集。tierIdx对应ARMOR.classes[0..4]=cloth..plate。
	 * 加权口径：普通/自定义护甲权重 1；空手道双甲按 {@link #karateRobeDropWeight()}（降低80%，
	 * 玩家未装备武器时为正常值+20%）。无门控条目时全权重为1，与原有等权抽取的随机流一致。
	 */
	public static Class<?> pickArmorClass( int tierIdx ) {
		return pickArmorClass(tierIdx, false);
	}

	private static Class<?> pickArmorClass(int tierIdx, boolean exactTier) {
		ArrayList<Class<?>> pool = new ArrayList<>();
		pool.add( Category.ARMOR.classes[tierIdx] );
		switch (tierIdx){
			case 0: //T1 布衣
				//空手道布衣：解锁「空手道」成就后进入1阶护甲池（未解锁不参与任何掉落/嬗变/传说天赋变化）
				//注：1阶（布甲）在常规护甲生成中的阶层权重恒为0（floorSetTierProbs 首列全0），
				//此分支只服务于直接按0阶调用的路径（持盾守卫掉落/传说天赋变化）；常规掉落见方法尾部追加
				if (MetaProgress.isKarateUnlocked()){
					pool.add( KarateRobe.class );
				}
				//多兰护甲/水流护甲（2026-11-03）：1阶特殊甲，进T1池（持盾守卫/传说天赋变化等0阶路径可出；
				//常规地面掉落走 randomArmor 前置的独立衰减通道）
				pool.add( DoranArmor.class );
				pool.add( WaterFlowArmor.class );
				break;
			case 1: //T2 皮甲
				pool.add( AssassinLightArmor.class );
				pool.add( FragileMail.class );
				pool.add( IntactMail.class );
				pool.add( FireAuraArmor.class );
				//寒冰护甲（2026-11-03）：2阶特殊甲，仅冰原主题局进T2池（非冰原不掉，用户裁决；
				//常规地面掉落走 randomArmor 前置的独立衰减通道）
				if (Dungeon.snowfieldThisRun){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.class );
				}
				//小魔法斗篷：法师/牧师时进入常规 T2 掉落池（地面掉落/嬗变/传说天赋变化同源；null 安全）
				if (isCasterClass()){
					pool.add( SmallMagicCloak.class );
				}
				//幽魂布甲（2026-11-03）：进入全部 2 阶池（无楼层限制，试炼局同样可掉）
				pool.add( GhostClothArmor.class );
				//救主之甲（2026-11-03）：全部 2 阶池，权重 0.94（相对降 6%）
				pool.add( SaviorArmor.class );
				//僵尸之甲（2026-11-03）：仅僵尸层（破败城市主题判定，不按楼层——试炼局无此主题不掉）
				if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel){
					pool.add( ZombieArmor.class );
				}
				//弓箭手任务护甲（2026-11-18）：任务解锁后进入2阶常规掉落池
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class );
				}
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class );
				}
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class );
				}
				break;
			case 2: //T3 链甲
				pool.add( KnightPlateArmor.class );
				pool.add( ProjectileGuardArmor.class );
				//不死之甲（2026-11-03）：仅僵尸层出现（RuinedCityLevel 主题判定，试炼局不掉），全局上限 2 件
				if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel
						&& Dungeon.undyingArmorDropped < 2){
					pool.add( UndyingArmor.class );
				}
				//中世纪骑士铠甲：任意3阶护甲池；牧师职业且未持有时出现概率相对×1.1（=1.1/N精确加权）
				{
					Hero hero = Dungeon.hero;
					boolean priestBoost = hero != null && hero.heroClass == HeroClass.CLERIC
							&& hero.belongings.getItem( MedievalKnightArmor.class ) == null;
					if (priestBoost && Random.Float() < 1.1f / (pool.size() + 1)){
						return MedievalKnightArmor.class;
					}
					if (!priestBoost){
						pool.add( MedievalKnightArmor.class );
					}
				}
				//魔法板甲：营地300金解锁后进入3阶护甲池（未解锁时不参与任何掉落/嬗变/传说天赋变化）
				if (!CampMerchant.isGated( MagicPlateArmor.class )){
					pool.add( MagicPlateArmor.class );
				}
				//克苏鲁普通池：灵魂披风 / 残破的克苏鲁之甲（永久解锁后进入3阶池）
				if (MetaProgress.isArmorUnlocked( com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.class.getSimpleName() )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.class );
				}
				if (MetaProgress.isArmorUnlocked( com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.class.getSimpleName() )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.class );
				}
				//弓箭手任务护甲（2026-11-18）：解锁后进入3阶常规掉落池
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class );
				}
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class );
				}
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor.class );
				}
				//石像鬼板甲（2026-11-18）：常驻3阶池，权重 0.75（同深度3阶护甲权重 -25%）
				pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.GargoylePlateArmor.class );
				break;
			case 3: //T4 鳞甲
				pool.add( RattanArmor.class );
				pool.add( LionHelmet.class );
				//霸王血铠：观察者模式（AI 局）不出（玩家 2026-10-31）
				if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active){
					pool.add( BloodTyrantArmor.class );
				}
				//不朽斗篷：**不进任何掉落池**（2026-10-25 用户裁决：修复其出现在其他地方的问题）。
				//唯一来源 = 坟墓/土堆/紫宝箱（Heap.java：5% 种子判定、本局全局唯一）；
				//其进化形态始祖不朽斗篷同样不进池（只能由装备着不朽斗篷时吸血鬼伯爵死亡获得）。
				//自爆铠甲（2026-11-18）：任务/商店解锁后进入4阶常规掉落池
				if (!CampMerchant.isGated( com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor.class );
				}
				break;
			case 4: //T5 板甲
				pool.add( EnergyChestArmor.class );
				pool.add( WitchCloak.class );
				pool.add( BoulderArmor.class );
				pool.add( DiamondArmor.class );
				//奥斯坦重甲：营地解锁后进入5阶护甲池（未解锁时不参与任何掉落）
				if (!CampMerchant.isGated( OstanHeavyArmor.class )){
					pool.add( OstanHeavyArmor.class );
				}
				//跆拳道黑袍：解锁「空手道」成就后进入5阶护甲池（未解锁不参与任何掉落/嬗变/传说天赋变化）
				if (MetaProgress.isKarateUnlocked()){
					pool.add( TaekwondoRobe.class );
				}
				//克苏鲁普通池：亚特兰蒂斯之甲（永久解锁后进入5阶池）
				if (MetaProgress.isArmorUnlocked( com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.class.getSimpleName() )){
					pool.add( com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.class );
				}
				break;
		}
		//空手道布衣：1阶池在常规护甲生成中不会被roll到（见 case 0 注），
		//2~5阶池追加同一候选，保证解锁后可在"常规掉护甲的地方"产出
		if (tierIdx >= 1 && MetaProgress.isKarateUnlocked()){
			pool.add( KarateRobe.class );
		}
		if (exactTier){
			pool.removeIf(type -> {
				Armor armor = (Armor) Reflection.newInstance(type);
				return armor == null || armor.tier != tierIdx + 1;
			});
			if (pool.isEmpty()) return null;
		}
		//加权抽取：普通/自定义护甲权重1；空手道双甲降低80%（玩家未装备武器时为正常值+20%）；
		//救主之甲权重 0.94（相对降 6%，玩家口径 2026-11-03）
		float robeWeight = karateRobeDropWeight();
		float[] weights = new float[pool.size()];
		for (int i = 0; i < pool.size(); i++){
			Class<?> cl = pool.get(i);
			if (cl == KarateRobe.class || cl == TaekwondoRobe.class){
				weights[i] = robeWeight;
			} else if (cl == SaviorArmor.class){
				weights[i] = 0.94f;
			} else if (cl == com.shatteredpixel.shatteredpixeldungeon.items.armor.GargoylePlateArmor.class){
				weights[i] = 0.75f;
			} else {
				weights[i] = 1f;
			}
		}
		Class<?> result = pool.get( Random.chances( weights ) );
		//不死之甲：被选中即计入全局 2 件上限（roll 中即产出）
		if (result == UndyingArmor.class){
			Dungeon.undyingArmorDropped++;
		}
		return result;
	}

	/** 是否为"法师/牧师"（小魔法斗篷常规掉落限定职业；无英雄时返回 false，保证生成期 null 安全） */
	public static boolean isCasterClass(){
		if (Dungeon.hero == null) return false;
		return Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.MAGE
				|| Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.CLERIC;
	}

	public static final Category[] wepTiers = new Category[]{
			Category.WEP_T1,
			Category.WEP_T2,
			Category.WEP_T3,
			Category.WEP_T4,
			Category.WEP_T5
	};

	public static MeleeWeapon randomWeapon(){
		return randomWeapon(defaultFloorSet());
	}

	public static MeleeWeapon randomWeapon(int floorSet) {
		return randomWeapon(floorSet, false);
	}

	public static MeleeWeapon randomWeapon(boolean useDefaults) {
		return randomWeapon(defaultFloorSet(), useDefaults);
	}
	
	public static MeleeWeapon randomWeapon(int floorSet, boolean useDefaults) {

		floorSet = (int)GameMath.gate(0, floorSet, floorSetTierProbs.length-1);

		Category cat = wepTiers[cappedTierIdx(floorSet)];

		//WEP_T2 池包含投掷物弹力粘液球，roll 到投掷物时重roll（投掷物不出现在近战武器掉落中）
		MeleeWeapon w = null;
		for (int attempts = 0; attempts < 100 && w == null; attempts++){
			Item item = useDefaults ? randomUsingDefaults(cat) : random(cat);
			if (item instanceof MeleeWeapon){
				w = (MeleeWeapon) item;
			}
		}
		//兜底：极小概率下仍未roll到近战武器时，直接生成池中首个近战武器
		if (w == null){
			w = (MeleeWeapon) ((Item) Reflection.newInstance(cat.classes[0])).random();
			AffixRoller.tryAffix(w);
		}
		return w;
	}

	/**
	 * 从指定阶位近战池（wepTiers 索引）取一件近战武器。
	 * 池中可能混入投掷物（如 WEP_T2 的弹力粘液球），此处跳过重roll防止强转 MeleeWeapon 异常。
	 */
	public static MeleeWeapon randomTierWeapon( int tier ){
		Category cat = wepTiers[tier];
		MeleeWeapon w = null;
		for (int attempts = 0; attempts < 100 && w == null; attempts++){
			Item item = random(cat);
			if (item instanceof MeleeWeapon){
				w = (MeleeWeapon) item;
			}
		}
		//兜底：极小概率下仍未roll到近战武器时，直接生成池中首个近战武器
		if (w == null){
			w = (MeleeWeapon) ((Item) Reflection.newInstance(cat.classes[0])).random();
			AffixRoller.tryAffix(w);
		}
		return w;
	}
	
	/** Draws from the unlocked main pools independently of the natural drop decks. */
	public static Item recyclingEquipment( int tier ){
		if (tier < 1 || tier > 5) return null;
		int idx = tier - 1;
		Item item = null;
		if (Random.Int(2) == 0) item = recyclingWeapon(tier);
		if (item == null){
			Class<?> type = pickArmorClass(idx, true);
			item = type == null ? recyclingWeapon(tier) : (Armor) Reflection.newInstance(type);
		}
		if (item == null) return null;
		item.cursed = false;
		item.cursedKnown = true;
		item.level(0);
		item.identify(false);
		AffixRoller.tryAffix(item);
		return item;
	}

	private static MeleeWeapon recyclingWeapon(int tier){
		Category category = wepTiers[tier - 1];
		float[] weights = category.defaultProbs.clone();
		for (int i = 0; i < weights.length; i++){
			Class<?> type = category.classes[i];
			if (weights[i] <= 0 || !MeleeWeapon.class.isAssignableFrom(type)
					|| (type == OneHandSickle.class && Dungeon.LimitedDrops.ONE_HAND_SICKLE.count > 0)){
				weights[i] = 0;
				continue;
			}
			MeleeWeapon weapon = (MeleeWeapon) Reflection.newInstance(type);
			if (weapon == null || weapon.tier != tier || weapon.unique) weights[i] = 0;
		}
		int picked = rollIndex(category, weights);
		if (picked == -1 || weights[picked] <= 0) return null;
		MeleeWeapon result = (MeleeWeapon) Reflection.newInstance(category.classes[picked]);
		if (result instanceof OneHandSickle) OneHandSickle.markDrop(result);
		return result;
	}

	public static final Category[] misTiers = new Category[]{
			Category.MIS_T1,
			Category.MIS_T2,
			Category.MIS_T3,
			Category.MIS_T4,
			Category.MIS_T5
	};
	
	public static MissileWeapon randomMissile(){
		return randomMissile(defaultFloorSet());
	}

	public static MissileWeapon randomMissile(int floorSet) {
		return randomMissile(floorSet, false);
	}

	public static MissileWeapon randomMissile(boolean useDefaults) {
		return randomMissile(defaultFloorSet(), useDefaults);
	}

	public static MissileWeapon randomMissile(int floorSet, boolean useDefaults) {
		
		floorSet = (int)GameMath.gate(0, floorSet, floorSetTierProbs.length-1);

		MissileWeapon w;
		if (useDefaults){
			w = (MissileWeapon)randomUsingDefaults(misTiers[cappedTierIdx(floorSet)]);
		} else {
			w = (MissileWeapon)random(misTiers[cappedTierIdx(floorSet)]);
		}
		return w;
	}

	@SuppressWarnings({"unchecked"})
	//enforces uniqueness of artifacts throughout a run.
	public static Artifact randomArtifact() {

		Category cat = Category.ARTIFACT;

		if (cat.defaultProbs != null && cat.seed != null){
			Random.pushGenerator(cat.seed);
			for (int i = 0; i < cat.dropped; i++) Random.Long();
		}

		int i = Random.chances( cat.probs );

		if (cat.defaultProbs != null && cat.seed != null){
			Random.popGenerator();
			cat.dropped++;
		}

		//if no artifacts are left, return null
		if (i == -1){
			return null;
		}

		cat.probs[i]--;
		Artifact result = (Artifact) Reflection.newInstance((Class<? extends Artifact>) cat.classes[i]).random();
		//超能传送石：所有掉神器的地方 1% 概率改写（本局唯一，已持有则不再产出）
		if (Dungeon.hero != null
				&& Dungeon.hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone.class ) == null
				&& Random.Float() < 0.01f){
			//原神器并未实际产出，归还其名额，避免改写持续消耗其他神器的掉落池
			cat.probs[i]++;
			result = (Artifact) new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone().random();
		}
		//传奇剑袋：成就「鉴查百剑」解锁后，所有掉神器的地方 1% 概率改写（本局唯一，已持有则不再产出）
		else if (Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isLegendarySwordBagUnlocked()
				&& Dungeon.hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag.class ) == null
				&& Random.Float() < 0.01f){
			cat.probs[i]++;
			result = (Artifact) new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag().random();
		}
		//词条挑战：神器生成出口统一尝试附加词条（此前遗漏，导致神器永不携带词条）
		AffixRoller.tryAffix(result);
		return result;

	}

	public static boolean removeArtifact(Class<?extends Artifact> artifact) {
		Category cat = Category.ARTIFACT;
		for (int i = 0; i < cat.classes.length; i++){
			if (cat.classes[i].equals(artifact) && cat.probs[i] > 0) {
				cat.probs[i] = 0;
				return true;
			}
		}
		return false;
	}

	private static final String FIRST_DECK = "first_deck";
	private static final String GENERAL_PROBS = "general_probs";
	private static final String CATEGORY_PROBS = "_probs";
	private static final String CATEGORY_USING_PROBS2 = "_using_probs2";
	private static final String CATEGORY_SEED = "_seed";
	private static final String CATEGORY_DROPPED = "_dropped";

	public static void storeInBundle(Bundle bundle) {
		bundle.put(FIRST_DECK, usingFirstDeck);

		Float[] genProbs = categoryProbs.values().toArray(new Float[0]);
		float[] storeProbs = new float[genProbs.length];
		for (int i = 0; i < storeProbs.length; i++){
			storeProbs[i] = genProbs[i];
		}
		bundle.put( GENERAL_PROBS, storeProbs);

		for (Category cat : Category.values()){
			if (cat.defaultProbs == null) continue;

			bundle.put(cat.name().toLowerCase() + CATEGORY_PROBS, cat.probs);

			if (cat.defaultProbs2 != null){
				bundle.put(cat.name().toLowerCase() + CATEGORY_USING_PROBS2, cat.using2ndProbs);
			}

			if (cat.seed != null) {
				bundle.put(cat.name().toLowerCase() + CATEGORY_SEED, cat.seed);
				bundle.put(cat.name().toLowerCase() + CATEGORY_DROPPED, cat.dropped);
			}
		}
	}

	public static void restoreFromBundle(Bundle bundle) {
		fullReset();

		usingFirstDeck = bundle.getBoolean(FIRST_DECK);

		if (bundle.contains(GENERAL_PROBS)){
			float[] probs = bundle.getFloatArray(GENERAL_PROBS);
			if (probs.length == Category.values().length) {
				for (int i = 0; i < probs.length; i++) {
					categoryProbs.put(Category.values()[i], probs[i]);
				}
			}
		}

		for (Category cat : Category.values()){
			if (bundle.contains(cat.name().toLowerCase() + CATEGORY_PROBS)){
				float[] probs = bundle.getFloatArray(cat.name().toLowerCase() + CATEGORY_PROBS);
				if (cat.defaultProbs != null && probs.length == cat.defaultProbs.length){
					cat.probs = probs;
				} else if (cat == Category.WEP_T5 && (probs.length == 14 || probs.length == 22 || probs.length == 24)) {
					cat.probs = cat.defaultProbs.clone();
					System.arraycopy(probs, 0, cat.probs, 0, probs.length);
				}
				if (bundle.contains(cat.name().toLowerCase() + CATEGORY_USING_PROBS2)){
					cat.using2ndProbs = bundle.getBoolean(cat.name().toLowerCase() + CATEGORY_USING_PROBS2);
				} else {
					cat.using2ndProbs = false;
				}
				if (bundle.contains(cat.name().toLowerCase() + CATEGORY_SEED)){
					cat.seed = bundle.getLong(cat.name().toLowerCase() + CATEGORY_SEED);
					cat.dropped = bundle.getInt(cat.name().toLowerCase() + CATEGORY_DROPPED);
				}

				//pre-v3.3.0 conversion for artifacts (addition of tome and key)
				if (cat == Category.ARTIFACT && probs.length != cat.defaultProbs.length){
					int keyIDX = 9;
					int j = 0;
					for (int i = 0; i < probs.length; i++){
						if (j == keyIDX){
							cat.probs[j] = 1;
							j++;
						}
						cat.probs[j] = probs[i];
						j++;
					}
				}

			}
		}
		
	}
}

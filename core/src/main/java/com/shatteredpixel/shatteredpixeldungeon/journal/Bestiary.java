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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpiritHawk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.SmokeBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Acidic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AlteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bandit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
//死亡洞窟机器人（2026-11-14）
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveBasicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveGiantBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCavePioneer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveRocketBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveAntiMagicRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveDZ101;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cockroach;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeadCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkShieldArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowCentipede;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BlackEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoblinElite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalGuardian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM201;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkFlyerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWalkerBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VampireCount;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VampireCountBat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DewRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Enderman;
		import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PerfectMechaBoss;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EbonyMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EchoBat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrenzyGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSwordGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorShieldBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChargingGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollSapper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollTrickster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoldenMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Golem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkTentacle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeDuelist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticePriest;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MysteriousAssassin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PhantomPiranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Piranha;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LongquanyiDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LongquanyiDragonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LongquanyiDragonling;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatWhiteShark;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatKingAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RottenRatAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMonkAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ClawRipper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotHeart;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RotLasher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Senior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FistMaster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldedGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SmallEnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SteelToothSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpellcallerNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.QueenZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilDwarfWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Raider;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfMagister;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RedEyeGiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.XingTian;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SuperGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StorySkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultLaser;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultSentry;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGhoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultShaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.SummonedSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SentryRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AntiEnergyTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlazingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BossBoostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ChillingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CorrosionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DistortionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EnergyGenTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlashingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FlockTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.FrostTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GatewayTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GuardianTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.OozeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PitfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.StormTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TeleportationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeakeningTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WeedClearTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Starflower;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;

//contains all the game's various entities, mostly enemies, NPCS, and allies, but also traps and plants
public enum Bestiary {

	REGIONAL,
	BOSSES,
	UNIVERSAL,
	RARE,
	QUEST,
	NEUTRAL,
	ALLY,
	TRAP,
	PLANT;

	//tracks whether an entity has been encountered
	private final LinkedHashMap<Class<?>, Boolean> seen = new LinkedHashMap<>();
	//tracks enemy kills, trap activations, plant tramples, or just sets to 1 for seen on allies
	private final LinkedHashMap<Class<?>, Integer> encounterCount = new LinkedHashMap<>();

	//should only be used when initializing
	private void addEntities(Class<?>... classes ){
		for (Class<?> cls : classes){
			seen.put(cls, false);
			encounterCount.put(cls, 0);
		}
	}

	public Collection<Class<?>> entities(){
		return seen.keySet();
	}

	public String title(){
		return Messages.get(this, name() + ".title");
	}

	public int totalEntities(){
		return seen.size();
	}

	public int totalSeen(){
		int seenTotal = 0;
		for (boolean entitySeen : seen.values()){
			if (entitySeen) seenTotal++;
		}
		return seenTotal;
	}

	static {

			REGIONAL.addEntities(Rat.class, Snake.class, Gnoll.class, GnollShieldBearer.class, Swarm.class, SnowCentipede.class, SnowSlime.class, FrostSlime.class, SnowGoblin.class, SnowShieldGoblin.class, SnowSpearGoblin.class, SnowEgg.class, BlackEgg.class, Crab.class, CrystalCrab.class, CrystalScorpion.class, Slime.class, GiantSlime.class, CorrodingSlime.class,
				//食人花/大嘴食人花（2026-11-04）：前15层秘境花园特殊房间怪物，可投喂肉类驯服
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PiranhaPlant.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BigMouthPlant.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JungleHeart.class,
				//观察者模式独占怪物（花园培育/金箱子解锁，仅观察者防守模式登场）
				Cockroach.class, DewRat.class,
				//洞窟蟑螂（2026-11-06）：普通怪——11~14 层刷怪池 / 6~9 层 2% 补位（主蟑螂带 4 只跟随）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CaveCockroach.class,
				//观察者模式独占怪物·批次三（2026-10-10）：小能量史莱姆 / 老鼠守卫（巨人僵尸为原版类，已在稀有区）
				SmallEnergySlime.class, RatGuard.class,
			//鼠王财产事件房（2026-10-12）：皇家老鼠守卫（老鼠守卫金色变体，下水道 1~4 层事件房限定）
			RoyalRatGuard.class,
				//鼠符咒随从（2026-10-10）：鼠王雕像复活的鼠王 / 矮人雕像复活的矮人武僧 / 鼠王召唤的腐臭老鼠
				RatKingAlly.class, DwarfMonkAlly.class, RottenRatAlly.class,
		Skeleton.class, AlteredSkeleton.class, ShieldSkeleton.class, Thief.class, DM100.class, Guard.class, ShieldedGuard.class, MuscleGuard.class, Necromancer.class, ChargingGiantSlime.class,
		Zombie.class, ZombieDog.class, BoomZombie.class, HeavyZombie.class, AcidZombie.class, HardSpikeZombie.class,
				//繁花/战火世界（17~19层）新基础怪
				SpikeTurtle.class, EvilDwarfWarrior.class, EvilArcher.class, Raider.class,
				//矮人魔导师（17~19层基础怪）：远程魔法飞弹 + 法术标记 + 召唤元素
				DwarfMagister.class,
				Bat.class, Brute.class, FullArmorBrute.class, Shaman.RedShaman.class, Shaman.BlueShaman.class, Shaman.PurpleShaman.class, Spinner.class, DM200.class,
				//死亡洞窟机器人（2026-11-14）：11~14 层主题替换怪
				DeathCaveBasicBot.class, DeathCavePioneer.class, DeathCaveRocketBot.class,
				DeathCaveGiantBot.class, DeathCaveMagicBot.class,
				//小熊：3~4 层（除观察者模式外）10% 补位的区域怪
				Bear.class,
				Witch.class,
				Ghoul.class, Elemental.FireElemental.class, Elemental.FrostElemental.class, Elemental.ShockElemental.class, Warlock.class, Monk.class, Golem.class,
				RipperDemon.class, DemonSpawner.class, Succubus.class, Eye.class, Scorpio.class, MysteriousAssassin.class,
				//地狱十八层（21~24层）常规与桥头守卫怪物
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathKnight.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cerberus.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WraithKnight.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyWraith.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HellGargoyle.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AntiMagicGargoyle.class,
				//黑暗机器人（16~19层稀有补位怪，区域敌人）
			DarkWalkerBot.class, DarkFlyerBot.class,
			//最终之地（27~29层）区域敌人
			DarkWarArmor.class, DarkShieldArmor.class,
			//吸血鬼伯爵（16~19层，持有"不朽斗篷"时按种子在某层出现的独特寻仇者）
			VampireCount.class);

		BOSSES.addEntities(Goo.class, SnowMountainBigfoot.class, SuperGiantSlime.class,
				Tengu.class,
				Pylon.class, DM300.class, RZBBoss.class,
				//完美机甲（2026-11-27）：死亡洞窟局 50% / 其余局 15% 替换 15 层 BOSS
				PerfectMechaBoss.class,
				DwarfKing.class,
				TimeLord.class,
				UndeadQueen.class, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.class, QueenZombie.class,
				YogDzewa.Larva.class, YogFist.BurningFist.class, YogFist.SoiledFist.class, YogFist.RottingFist.class, YogFist.RustedFist.class,YogFist.BrightFist.class, YogFist.DarkFist.class, YogDzewa.class, HuYin.class, Pucci.class, LongquanyiDragon.class, LongquanyiDragonEgg.class, LongquanyiDragonling.class,
				//第 30 层最终BOSS
				Cthulhu.class);

		UNIVERSAL.addEntities(Wraith.class, Piranha.class, Mimic.class, GoldenMimic.class, EbonyMimic.class, Statue.class, GuardianTrap.Guardian.class, SentryRoom.Sentry.class);

		RARE.addEntities(Albino.class, GnollExile.class, HermitCrab.class, CausticSlime.class,
				Bandit.class, SpectralNecromancer.class,
				//唤魔法师：生成亡灵法师时 3% 替换的稀有变种（尖刺波 + 白幽魂召唤）
				SpellcallerNecromancer.class,
				ArmoredBrute.class, DM201.class,
				Elemental.ChaosElemental.class, Senior.class,
				//拳法大师（2026-11-04）：武僧大师变种（困难词条挑战/精英强敌下 30% 替换；怒吼 + 识破）
				FistMaster.class,
				Acidic.class,
				//恶魔撕裂者变种（2026-10-29）：恶魔血巢生成时 20% 为利爪撕裂者，其中 7% 为稀有变种精准撕裂者
				ClawRipper.class, PreciseRipper.class,
				TormentedSpirit.class, PhantomPiranha.class, CrystalMimic.class, ArmoredStatue.class,
				//大白鲨（2026-11-10）：巨型食人鱼的稀有变种（1/50 替换；双倍血量 + 25% 攻击 + 3 格跳跃）
				GreatWhiteShark.class,
			LegendaryGolem.class, SnakeKing.class, SniperGuard.class, FullArmorShieldBrute.class, GiantSwordGuard.class,
			GiantZombie.class, RedEyeGiantZombie.class, XingTian.class, HornedSheep.class,
			//狂暴魔像：魔像的远程变种（魔像楼层每个刷怪点 3% 替换；8 格连发 + 红色激光）
			FrenzyGolem.class,
			//猎头蟹：6~19 层稀有怪（躯壳寄生职业头颅的四种变体）
			HeadCrab.class,
			//回声蝙蝠：11~14 层（3%）/ 21~24 层（1%）稀有怪（回声定位 + 3×3 声波）
			EchoBat.class,
			//死亡洞窟精英：独立补位稀有怪
			DeathCaveAntiMagicRobot.class, DeathCaveDZ101.class, DeathCaveStoneBreaker.class,
			//黑暗兽人小骑士：22~24 层稀有怪（12% 补位，同层至多 1 只；吸取 + 物理过量伤害格挡）
			DarkOrcSquire.class,
			//黑暗法师：26~29 层 15% / 20~24 层 1.5% 稀有怪（黑暗护盾 + 锁链拉扯 + 黑暗降临）
			DarkMage.class,
			//地狱十八层稀有精英（双刃鬼武士、黑暗元素、复制体、死神）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DualBladeOni.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkElemental.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Doppelganger.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper.class,
			//钢牙史莱姆：仅词条挑战模式的第4层稀有变体史莱姆
			SteelToothSlime.class,
			//黑暗触手（2026-11-13）：18~19 / 21~24 层 4% 补位稀有怪（三连 AoE + 虚空不灭 + 潜地 + 坠崖增殖）
			DarkTentacle.class,
			//末影人（2026-11-20）：11~14 / 16~19 层 4% 补位稀有怪（中立怪 + 远程免疫 + 濒死闪避 + 绝命精英背刺）
			Enderman.class,
			//哥布林精英：冰原层替换蛇王的稀有怪（2~4层 10% 稀有补位）
			GoblinElite.class,
			//拟态怪：非BOSS非支线层稀有怪（全局至多 0~2 只，5 种伪装形态）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel.class,
			//恶魔与人类事件房（2026-11-04）：恶魔（20~24层钥匙事件房，分裂复活+直击灵魂）与勇敢的小骑士
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonImp.class,
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight.class);

		QUEST.addEntities(FetidRat.class, GnollTrickster.class, GreatCrab.class,
				Elemental.NewbornFireElemental.class, RotLasher.class, RotHeart.class,
				CrystalWisp.class, CrystalGuardian.class, CrystalSpire.class, GnollGuard.class, GnollSapper.class, GnollGeomancer.class,
				VaultSkeleton.class, VaultDM100.class, VaultShaman.class, VaultDM200.class, VaultSentry.class, VaultLaser.class, VaultBossElemental.class,
				//天狗剧情：正义小队（BOSS战敌方部队）与其召唤的骷髅入图鉴
				JusticeWarrior.class, JusticeNecromancer.class, JusticePriest.class,
				JusticeDuelist.class, JusticeMage.class, StorySkeleton.class);

		NEUTRAL.addEntities(Ghost.class, RatKing.class, Shopkeeper.class, DarkShopkeeper.class, Wandmaker.class, Blacksmith.class, Imp.class, Sheep.class, Bee.class,
				//战火世界·木桩挑战房：训练木偶
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrainingDummy.class,
				//战火世界·赌徒房：赌徒商人（决斗双方改为"真怪本体"，不再单独注册决斗者类）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GamblerMerchant.class,
				//火鸡派对：中立逃跑生物·火鸡
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Turkey.class,
			//战士军需官：破败城市/11~14层随机遭遇 NPC（2026-10-15 新增）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster.class,
			//火焰史莱姆：17~19/21~24层中立怪（跳跃移动，不主动攻击玩家）（2026-10-16 新增）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FlameSlime.class,
			//地狱十八层（24层）中立互动单位：革律翁
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Geryon.class);

		ALLY.addEntities(MirrorImage.class, PrismaticImage.class,
				DriedRose.GhostHero.class,
				WandOfWarding.Ward.class, WandOfWarding.Ward.WardSentry.class, WandOfLivingEarth.EarthGuardian.class,
				ShadowClone.ShadowAlly.class, SmokeBomb.NinjaLog.class, SpiritHawk.HawkAlly.class, PowerOfMany.LightAlly.class,
				//强化石·盗贼刺客【完美克隆】镜像（2026-11-05）：暗影斩结束按命中斩击数生成的可指挥镜像
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShadowMirror.class,
				SummonedSkeleton.class, PetSlime.class, PetGululu.class,
				//宠物食人花/宠物大嘴食人花（2026-11-04）：投喂肉类驯服的可指挥宠物
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBigMouthPlant.class,
				//元素精灵·元素之石：「土」扔出召唤的灵壤守卫
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EarthGuard.class,
				//元素精灵·木灵专精：腐莓触手（法杖召唤 / 种子长成）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril.class,
				//炸弹工厂（5阶特殊近战武器）：普攻召唤的炸弹小人
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BombMinion.class,
				//元素精灵·装甲主动技【石巨像】召唤物
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StoneColossus.class,
				//围攻事件（破败城市9层特殊关卡）友方单位
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfLeader.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorVillager.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager.class);

		//ReinforcedDartTrap：观察者防守「陷阱大师」成就解锁的新陷阱（2026-10-13 补登图鉴，BUG 255 修复附属项）。
		//文本键 levels.traps.reinforceddarttrap.*（中英）已就绪；触发时 Trap.trigger 会正常 setSeen/countEncounter。
		TRAP.addEntities(ReinforcedDartTrap.class, WornDartTrap.class, PoisonDartTrap.class, DisintegrationTrap.class, GatewayTrap.class,
				ChillingTrap.class, BurningTrap.class, ShockingTrap.class, AlarmTrap.class, GrippingTrap.class, TeleportationTrap.class, OozeTrap.class,
				FrostTrap.class, BlazingTrap.class, StormTrap.class, GuardianTrap.class, FlashingTrap.class, WarpingTrap.class,
				ConfusionTrap.class, ToxicTrap.class, CorrosionTrap.class,
				FlockTrap.class, SummoningTrap.class, WeakeningTrap.class, CursingTrap.class,
				GeyserTrap.class, ExplosiveTrap.class, RockfallTrap.class, PitfallTrap.class,
				DistortionTrap.class, DisarmingTrap.class, GrimTrap.class,
				//观察者防守 2026-11-01 新增的 5 个全层通用陷阱（图鉴）
				BossBoostTrap.class, AntiEnergyTrap.class, EnergyGenTrap.class, WeedClearTrap.class);

		PLANT.addEntities(Rotberry.class, Sungrass.class, Fadeleaf.class, Icecap.class,
				Firebloom.class, Sorrowmoss.class, Swiftthistle.class, Blindweed.class,
				Stormvine.class, Earthroot.class, Mageroyal.class, Starflower.class,
				BlandfruitBush.class,
				WandOfRegrowth.Dewcatcher.class, WandOfRegrowth.Seedpod.class, WandOfRegrowth.Lotus.class);

	}

	//some mobs and traps have different internal classes in some cases, so need to convert here
	private static final HashMap<Class<?>, Class<?>> classConversions = new HashMap<>();
	static {
		classConversions.put(CorpseDust.DustWraith.class,       Wraith.class);

		classConversions.put(Necromancer.NecroSkeleton.class,   Skeleton.class);

		classConversions.put(TenguDartTrap.class,               PoisonDartTrap.class);
		classConversions.put(GnollRockfallTrap.class,           RockfallTrap.class);

		classConversions.put(VaultGhoul.class,                  Ghoul.class);
		classConversions.put(VaultElemental.Fire.class,         Elemental.FireElemental.class);
		classConversions.put(VaultElemental.Frost.class,        Elemental.FrostElemental.class);
		classConversions.put(VaultElemental.Shock.class,        Elemental.ShockElemental.class);
		classConversions.put(VaultGolem.class,                  Golem.class);

		classConversions.put(DwarfKing.DKGhoul.class,           Ghoul.class);
			classConversions.put(DwarfKing.DKWarlock.class,         Warlock.class);
			classConversions.put(DwarfKing.DKMonk.class,            Monk.class);
			classConversions.put(DwarfKing.DKGolem.class,           Golem.class);

			//时间领主·四维镜像：内部召唤物，映射到时间领主，避免图鉴生成假条目
			classConversions.put(TimeLord.Mirror.class,             TimeLord.class);

			//吸血鬼伯爵·召唤蝙蝠：内部召唤物，映射到伯爵，避免图鉴生成假条目
			classConversions.put(VampireCountBat.class,             VampireCount.class);

		classConversions.put(YogDzewa.YogRipper.class,          RipperDemon.class);
		classConversions.put(YogDzewa.YogEye.class,             Eye.class);
		classConversions.put(YogDzewa.YogScorpio.class,         Scorpio.class);
	}

	public static boolean isSeen(Class<?> cls){
		for (Bestiary cat : values()) {
			if (cat.seen.containsKey(cls)) {
				return cat.seen.get(cls);
			}
		}
		return false;
	}

	public static void setSeen(Class<?> cls){
		if (classConversions.containsKey(cls)){
			cls = classConversions.get(cls);
		}
		for (Bestiary cat : values()) {
			if (cat.seen.containsKey(cls) && !cat.seen.get(cls)) {
				cat.seen.put(cls, true);
				Journal.saveNeeded = true;
			}
		}
		Badges.validateCatalogBadges();
	}

	//图鉴彩蛋：一次性解锁全部单位图鉴（怪物/陷阱/植物/中立/盟友等）
	public static void unlockAll(){
		for (Bestiary cat : values()) {
			for (Class<?> entity : cat.entities()) {
				if (!cat.seen.get(entity)){
					cat.seen.put(entity, true);
					Journal.saveNeeded = true;
				}
			}
		}
		Badges.validateCatalogBadges();
	}

	public static int encounterCount(Class<?> cls) {
		for (Bestiary cat : values()) {
			if (cat.encounterCount.containsKey(cls)) {
				return cat.encounterCount.get(cls);
			}
		}
		return 0;
	}

	//used primarily when bosses are killed and need to clean up their minions
	public static boolean skipCountingEncounters = false;

	public static void countEncounter(Class<?> cls){
		countEncounters(cls, 1);
	}

	public static void countEncounters(Class<?> cls, int encounters){
		if (skipCountingEncounters){
			return;
		}
		if (classConversions.containsKey(cls)){
			cls = classConversions.get(cls);
		}
		for (Bestiary cat : values()) {
			if (cat.encounterCount.containsKey(cls) && cat.encounterCount.get(cls) != Integer.MAX_VALUE){
				cat.encounterCount.put(cls, cat.encounterCount.get(cls)+encounters);
				if (cat.encounterCount.get(cls) < -1_000_000_000){ //to catch cases of overflow
					cat.encounterCount.put(cls, Integer.MAX_VALUE);
				}
				Journal.saveNeeded = true;
			}
		}
	}

	private static final String BESTIARY_CLASSES    = "bestiary_classes";
	private static final String BESTIARY_SEEN       = "bestiary_seen";
	private static final String BESTIARY_ENCOUNTERS = "bestiary_encounters";

	public static void store( Bundle bundle ){

		ArrayList<Class<?>> classes = new ArrayList<>();
		ArrayList<Boolean> seen = new ArrayList<>();
		ArrayList<Integer> encounters = new ArrayList<>();

		for (Bestiary cat : values()) {
			for (Class<?> entity : cat.entities()) {
				if (cat.seen.get(entity) || cat.encounterCount.get(entity) > 0){
					classes.add(entity);
					seen.add(cat.seen.get(entity));
					encounters.add(cat.encounterCount.get(entity));
				}
			}
		}

		Class<?>[] storeCls = new Class[classes.size()];
		boolean[] storeSeen = new boolean[seen.size()];
		int[] storeEncounters = new int[encounters.size()];

		for (int i = 0; i < storeCls.length; i++){
			storeCls[i] = classes.get(i);
			storeSeen[i] = seen.get(i);
			storeEncounters[i] = encounters.get(i);
		}

		bundle.put( BESTIARY_CLASSES, storeCls );
		bundle.put( BESTIARY_SEEN, storeSeen );
		bundle.put( BESTIARY_ENCOUNTERS, storeEncounters );

	}

	//*************************** 局外数据导入：取并集合并 ***************************

	/**
	 * 把外来 Bundle（别人导出的 journal.dat）里的图鉴记录并按进本机，只增不减。
	 * 与 Catalog 同构：平行数组按下标对齐，按类名归拢成"已见过(取或) + 遭遇次数(取大)"。
	 */
	public static void mergeGlobal( Bundle foreign ){

		if (foreign == null || !foreign.contains( BESTIARY_CLASSES )){
			return;
		}

		Class<?>[] classes = foreign.getClassArray( BESTIARY_CLASSES );
		boolean[] seen = foreign.getBooleanArray( BESTIARY_SEEN );
		int[] encounters = foreign.getIntArray( BESTIARY_ENCOUNTERS );

		if (classes == null || seen == null || encounters == null){
			return;
		}

		int n = Math.min( classes.length, Math.min( seen.length, encounters.length ) );

		for (int i = 0; i < n; i++){
			if (classes[i] == null) continue;

			for (Bestiary cat : values()){
				if (cat.seen.containsKey( classes[i] )){
					boolean hadSeen = Boolean.TRUE.equals( cat.seen.get( classes[i] ) );
					int hadEncounters = cat.encounterCount.containsKey( classes[i] ) ? cat.encounterCount.get( classes[i] ) : 0;

					cat.seen.put( classes[i], hadSeen || seen[i] );
					cat.encounterCount.put( classes[i], Math.max( hadEncounters, encounters[i] ) );

					if ((!hadSeen && seen[i]) || encounters[i] > hadEncounters){
						Journal.saveNeeded = true;
					}
					break;
				}
			}
		}
	}

	public static void restore( Bundle bundle ){

		if (bundle.contains(BESTIARY_CLASSES)
				&& bundle.contains(BESTIARY_SEEN)
				&& bundle.contains(BESTIARY_ENCOUNTERS)){
			Class<?>[] classes = bundle.getClassArray(BESTIARY_CLASSES);
			boolean[] seen = bundle.getBooleanArray(BESTIARY_SEEN);
			int[] encounters = bundle.getIntArray(BESTIARY_ENCOUNTERS);

			for (int i = 0; i < classes.length; i++){
				for (Bestiary cat : values()){
					if (cat.seen.containsKey(classes[i])){
						cat.seen.put(classes[i], seen[i]);
						cat.encounterCount.put(classes[i], encounters[i]);
					}
				}
			}
		}

	}

}

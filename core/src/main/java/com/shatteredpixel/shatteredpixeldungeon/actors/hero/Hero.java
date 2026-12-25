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

import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HomesteadGuardSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart;
import com.shatteredpixel.shatteredpixeldungeon.effects.DragonQueenFx;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdrenalineSurge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AftershockCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Awareness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AgileDodgeCounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlitzTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.CrackedClockBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormState;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Foresight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HoldFast;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempStrength;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.AscendedForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HallowedGround;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.IronHide;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CapeOfThorns;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.EtherealChains;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.journal.Guidebook;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.BlackKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.CrystalKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DwarfToken;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ThirteenLeafClover;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PagodaRod;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sai;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ImpSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHero;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRecycling;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDarkRealmTradeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;

@SuppressWarnings({"rawtypes"})
public class Hero extends Char {

	{
		actPriority = HERO_PRIO;
		
		alignment = Alignment.ALLY;
	}
	
	public static final int MAX_LEVEL = 30;

	/** 传奇天赋·升级咯可突破的等级上限。 */
	public static final int LEVEL_UP_TALENT_MAX_LEVEL = 50;

	/** 无尽模式等级上限基数与每循环增量（第 0 层上限 50，之后每层 +30）。 */
	public static final int ENDLESS_BASE_LEVEL = 50;
	public static final int ENDLESS_LEVEL_PER_LOOP = 30;

	/** 当前等级上限：无尽模式按循环层数递增；持有"升级咯"时提升至 50；否则为常规上限。 */
	public int maxLevel() {
		//无尽模式（玩家口径 2026-10-29）：经验无固定上限，每完成 1 次循环上限 +30
		//（第 0 层 50 级、第 1 层 80 级、第 2 层 110 级……）
		if (Dungeon.endless) {
			return ENDLESS_BASE_LEVEL + ENDLESS_LEVEL_PER_LOOP * Math.max(0, Dungeon.endlessLoops);
		}
		if (Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.LEVEL_UP_TIME)) {
			return LEVEL_UP_TALENT_MAX_LEVEL;
		}
		return MAX_LEVEL;
	}

	public static final int STARTING_STR = 10;
	
	private static final float TIME_TO_REST		    = 1f;
	private static final float TIME_TO_SEARCH	    = 2f;
	private static final float HUNGER_FOR_SEARCH	= 6f;
	
	public HeroClass heroClass = HeroClass.ROGUE;
	public HeroSubClass subClass = HeroSubClass.NONE;
	public ArmorAbility armorAbility = null;
	public ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
	public LinkedHashMap<Talent, Talent> metamorphedTalents = new LinkedHashMap<>();

	//特异强化石选定方向：0=未选；战士 1=持盾勇士 / 2=斩将先锋；盗贼 1=忍者 / 2=刺客（本局永久生效）
	public int stoneDirection = 0;

	//变怪物挑战（Challenges.MOB_FORM）：本局形态/怪物天赋/夺魂状态；
	//仅挑战激活且事件路径首次需要时创建（见 actors/mobform/MobForm）；非本挑战恒为 null
	public MobFormState mobForm = null;

	//变怪物挑战·硬甲尖刺僵尸·被动反伤基准（瞬态，不入档）：defenseProc 记录"减防前伤害+攻击者"，damage 消费。
	public transient Char spikeReflectAttacker = null;
	public transient int spikeReflectBase = 0;

	//盾牌（2026-11-04 触发逻辑改造，瞬态，不入档）：本回合英雄是否造成过近战攻击伤害。
	//Char.attack 命中且实际掉血>0（非投掷、非建筑）时置 true；
	//英雄回合结束（Hero.spend）时由 TrueShield.onHeroTurnEnd 判定并复位。
	//读档后默认 false → 首个回合结束即按「未造成近战伤害」处理，语义安全。
	public transient boolean dealtMeleeDamageThisTurn = false;

	/**
	 * 特异强化石（纯净/混沌）"额外天赋点"记账：按层记录强化石白送的天赋等级数。
	 * 用途：强化石给天赋 +1 后，该层 talentPointsAvailable 保持不变，
	 * 不再挤占玩家未分配的天赋点（修复：未点天赋点被强化石吞掉）。
	 */
	private int[] stoneBonusTalentPoints = new int[Talent.MAX_TALENT_TIERS];
	
	private int attackSkill = 10;
	private int defenseSkill = 5;

	public boolean ready = false;
	public boolean damageInterrupt = true;
	public HeroAction curAction = null;
	public HeroAction lastAction = null;

	//reference to the enemy the hero is currently in the process of attacking
	private Char attackTarget;
	
	public boolean resting = false;
	
	public Belongings belongings;
	
	public int STR;
	
	public float awareness;
	
	public int lvl = 1;
	public int exp = 0;
	
	public int HTBoost = 0;

	//机关师（2026-11-22）：建造防御塔用的零件资源；旧档缺键默认 0/20
	public int engineerScrap = 0;
	public int engineerScrapCap = 20;

	//神秘胶囊永久属性（2026-10-29）：旧档缺键一律默认 0，随本局存档保留
	public int capsuleAttackSpeed = 0;  //蓝色胶囊：攻速百分比（±5/颗）
	public int capsuleDefenseMax = 0;   //灰色胶囊：防御上限（±1/颗）
	public int capsuleLuck = 0;         //亮绿色胶囊：幸运百分比（±10/颗）
	public int capsuleMaxDamage = 0;    //红色胶囊：武器最大伤害（±1/颗）

	//英雄未命中累积命中率（玩家 2026-10-07 点名）：攻击未命中 +1 层、命中清零，
	//每层让下次攻击命中率 +10 个百分点，不封顶。结算在 Char.hit / Char.hitChance。
	public int missStreak = 0;

	//冰霜法典：本局内永久降低主动天赋冷却的回合数（可叠加、下限 1；随本局存档，换局重置）
	public int talentCooldownReduce = 0;

	//骑士·维修匠：上次回收时的英雄等级；升到更高等级后恢复 1 次回收机会
	public int knightRecycleLevel = -1;

	//伤害统计（2026-11-21）：最近 100 条造成/承受记录，随本局存档；旧档缺键为空
	// Consumed on damage entry, before reactions can issue a nested hit. Never saved.
	public transient com.shatteredpixel.shatteredpixeldungeon.actors.ledger.HitTrace pendingLedgerHit;
	public com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageLog damageLog =
			new com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageLog();

	private ArrayList<Mob> visibleEnemies;

	//This list is maintained so that some logic checks can be skipped
	// for enemies we know we aren't seeing normally, resulting in better performance
	public ArrayList<Mob> mindVisionEnemies = new ArrayList<>();

	public Hero() {
		super();

		HP = HT = 20;
		STR = STARTING_STR;
		//观察者模式：AI 英雄开局 +1 力量、+5 最大生命值（玩家点名要的）。放在构造函数里是刻意的 ——
		//读档走的是 restoreFromBundle，STR 从存档覆盖回来，不会被二次加，所以只对「新建英雄」生效。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			STR++;
			//这 5 点必须记在 HTBoost 上，不能只加 HT：updateHT()（升级/换装备/增益变动都会调）
			//按 `20 + 5*(lvl-1) + HTBoost` 整个重算 HT，只加 HT 会被下一次重算抹掉。
			//HTBoost 随存取档走（saveToBundle/restoreFromBundle 都带了），所以不会丢。
			HTBoost += 5;
			HT += 5;
			HP += 5;
		}

		belongings = new Belongings( this );

		visibleEnemies = new ArrayList<>();
	}
	
	public void updateHT( boolean boostHP ){
		int curHT = HT;
		
		//变怪物挑战：变形时基础式替换为"怪物基础血量+(等级-1)×(5+成长修正)"；未变形走原式，零影响
		HT = MobFormHooks.baseHT( this, 20 + 5*(lvl-1) ) + HTBoost;
		float multiplier = RingOfMight.HTMultiplier(this);
		HT = Math.round(multiplier * HT);
		//词条挑战：生命增幅（+X 最大生命值）
		HT += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healthBonus();
		//词条挑战·负数模式：最大生命值钳制 ≥1（防除零/崩溃）
		if (HT < 1) HT = 1;

		//受伤诅咒（沉重石板）：最大生命值 -15%
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Wounded.class) != null){
			HT = Math.round(HT * 0.85f);
		}
		
		//禁忌邪术（狂热信徒）：临时最大生命值
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.ForbiddenHTBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.ForbiddenHTBuff.class).boost;
		}

		//力量药水：永久最大生命
		if (buff(ElixirOfMight.HTBoost.class) != null){
			HT += buff(ElixirOfMight.HTBoost.class).boost();
		}

		//大力士【忍耐增幅】：挺住永久提升的最大生命
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmMaxLifeTracker.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmMaxLifeTracker.class).boost();
		}

		//生命结晶甲：损失耐久提供的临时最大生命（30 回合，可叠加）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeCrystalVigor.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeCrystalVigor.class).bonusHT;
		}

		//巨人之心/熟巨人之心：永久最大生命（每个+10）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart.GiantHeartHTBoost.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart.GiantHeartHTBoost.class).boost();
		}

		//剑仙悟性 1「最大生命 +2」：每层 +2。必须走本钩子重算，
		//否则下次 updateHT（升级/换装/其它 buff 变动）会把加点时直接改的 HT 抹掉。
		HT += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.insightMaxHpBonus( this );

		//大力士【战斗先锋】：相邻敌人提供的临时最大生命。
		//必须走本钩子重算：否则升级/换装备等触发 updateHT 时加成被抹掉，
		//而 buff 仍记着 bonus，待其移除时再扣除就会永久亏血上限。
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VanguardBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VanguardBuff.class).bonus;
		}

		//传奇天赋·健康资本：自然回血溢出转化的临时最大生命值（无此 buff 时为 0）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.HealthCapitalBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.HealthCapitalBuff.class).tempHp;
		}
		//传奇天赋·心之钢：命中触发后永久增加的最大生命值
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.HeartsteelBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.HeartsteelBuff.class).htBonus;
		}

		//超级饰品·不灭之心：永久增加的最大生命值（每层最多 +50）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperImmortalHeart.MaxHpBoost.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperImmortalHeart.MaxHpBoost.class).boost;
		}

		//福星系统·4000层赐福：每回合永久 +1 最大生命值（累计上限 +3000）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarBlessing.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LuckyStarBlessing.class).htBonus;
		}

		//霸王血铠：最大生命加成（10+每级3，随装备/升级动态生效）
		if (belongings != null
				&& belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor){
			HT += com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor.HTBoost(
					belongings.armor.buffedLvl() );
		}

		//不朽斗篷（10+每级5）/ 始祖不朽斗篷（20+每级8）：最大生命加成，随装备/升级动态生效
		if (belongings != null
				&& belongings.armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak){
			HT += com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.HTBoost(
					belongings.armor );
		}

		//吸血鬼（狂热信徒BLOOD_MADMAN）：生命上限 -40%/-50%/-60%。
		//置于所有新增生命来源（升级/吞噬/药水/增幅）之后统一削减，
		//使任何新获得的最大生命值都按同样比例动态削减（而非只削减点选瞬间）。
		HT = Math.round( HT * com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.vampireHTFactor( this ) );

		//神秘商人·血契：以最大生命值上限支付的代价。与吸血鬼同口径（置于所有生命来源之后），
		//故此后升级/药水/装备新增的生命上限同样按比例削减（实时变动，而非只扣成交瞬间的数值）。
		HT = Math.round( HT * com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MerchantBloodPact.factorOf( this ) );
		if (HT < 1) HT = 1;

		//黑暗行走机器人·生命吸取：最大生命值临时降低（走 updateHT 钩子，避免被重算覆盖）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.class) != null){
			HT -= buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.class).reducedTotal();
			if (HT < 1) HT = 1;
		}

		//2026-10-25 榨干：每层最大生命值 -5%（乘算，1 - 0.05×层数；5 层 = -25%）。
		//放在其它比例削减之后、临时最大值加成之前，保持"新增生命来源按同比例削减"的既有口径。
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drained.class) != null){
			HT = Math.round(HT * buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drained.class).maxHpFactor());
			if (HT < 1) HT = 1;
		}

		//骑士·绝望之盾：最大生命 -10%/-20%（置于所有生命来源之后统一削减）
		if (heroClass == HeroClass.KNIGHT){
			int desperate = pointsInTalent(Talent.K_DESPERATE_SHIELD);
			if (desperate >= 2){
				HT = Math.round(HT * (desperate >= 3 ? 0.8f : 0.9f));
			}
			//骑士·巨大化：临时最大生命（Buff 结束时由 updateHT 重算还原）
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightGiantBuff giant =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightGiantBuff.class);
			if (giant != null) HT += giant.htBoost;
			if (HT < 1) HT = 1;
		}

		//禁忌邪术·嗜血疯狂者（狂暴）：叠加的临时最大生命值。
		//必须放在所有"减少最大生命"效果（吸血鬼/血契/生命吸取/绝望之盾等）之后相加，
		//否则这部分生命会被按比例削减或直接扣减，与"狂暴叠加的生命值不受减上限影响"的设计不符。
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BerserkHTBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BerserkHTBuff.class).boost;
		}
		//红宝石璀璨之剑·宝石分解：临时最大生命值（5 + 每级2），持续5回合。
		//走 updateHT 钩子重算，避免升级/换装时被抹掉；到期时 buff 移除并重算还原。
		if (buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword.RubyVitalityBuff.class) != null){
			HT += buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword.RubyVitalityBuff.class).bonus;
		}

		//变怪物挑战·吸血蝙蝠：基础+等级成长之外的额外最大生命 ×0.8。
		//只在当前形态为吸血蝙蝠时生效；切到其它形态重算即完整返还，不在追踪器里保存扣除值。
		HT = MobFormHooks.adjustFinalHT( this, HT, MobFormHooks.baseHpForLevel( this ) );
		HT += com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.extraHT(this);

		//娱乐挑战「董卓地牢」（2026-11-21）：固定 +10000 最大生命。
		//放在所有比例削减/临时加成之后，保证升级与换装重算时不会被抹掉。
		if (com.shatteredpixel.shatteredpixeldungeon.Challenges.funEnabled(
				com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_DONGZHUO)){
			HT += 10000;
		}

		HT += GemEffects.emeraldMaxHpBonus(this);

		if (HT < 1) HT = 1;

		if (boostHP){
			HP += Math.max(HT - curHT, 0);
		}
		HP = Math.min(HP, HT);
	}

	public int STR() {
		//大魔法师之帽（传说天赋）：力量永久固定为10——超出部分逐点转为法术增幅（溢出计算见 LegendTalentFuncs）
		if (Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.GREAT_MAGE_HAT)) {
			return com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.GREAT_MAGE_HAT_FIXED_STR;
		}
		return rawSTR();
	}

	/** 力量原始计算链路（未受"大魔法师之帽"固定影响）；溢出力量 = rawSTR() - 固定值10。 */
	public int rawSTR() {
		int strBonus = 0;

		strBonus += RingOfMight.strengthBonus( this );
		//词条挑战：力量增幅
		strBonus += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.strengthBonus();
		
		AdrenalineSurge buff = buff(AdrenalineSurge.class);
		if (buff != null){
			strBonus += buff.boost();
		}

		//临时力量药水：+1 力量持续 200 回合
		if (buff(TempStrength.class) != null){
			strBonus += 1;
		}

		if (hasTalent(Talent.STRONGMAN)){
			strBonus += (int)Math.floor(STR * (0.03f + 0.05f*pointsInTalent(Talent.STRONGMAN)));
		}

		//变怪物挑战：形态力量修正（蝇群 -1）；未变形零影响
		strBonus += MobFormHooks.strMod( this );

		//机关师专精（2026-11-28 用户口径）：本体力量 -1。做成始终生效的偏移而非扣存档 STR，
		//天狗面具换专精后自动恢复，且不会被力量药水「永久补掉」。
		if (subClass == HeroSubClass.ENGINEER_ARCHITECT || subClass == HeroSubClass.ENGINEER_MECHANIC){
			strBonus -= 1;
		}

		return STR + strBonus;
	}

	private static final String CLASS       = "class";
	private static final String SUBCLASS    = "subClass";
	private static final String ABILITY     = "armorAbility";
	private static final String STONE_DIR   = "stoneDirection";
	private static final String STONE_BONUS_TP = "stoneBonusTalentPoints";
	//后加字段：变怪物挑战状态（嵌套 Bundle；旧档 contains 兜底 = null = 未变形）
	private static final String MOB_FORM    = "mobForm";

	private static final String ATTACK		= "attackSkill";
	private static final String DEFENSE		= "defenseSkill";
	private static final String STRENGTH	= "STR";
	private static final String LEVEL		= "lvl";
	private static final String EXPERIENCE	= "exp";
	private static final String HTBOOST     = "htboost";
	//机关师零件：后加字段，旧档缺键默认 0/20
	private static final String ENGINEER_SCRAP = "engineer_scrap";
	private static final String ENGINEER_SCRAP_CAP = "engineer_scrap_cap";
	//神秘胶囊：后加字段，旧档缺键默认 0
	private static final String CAPSULE_ATTACK_SPEED = "capsule_attack_speed";
	private static final String CAPSULE_DEFENSE_MAX = "capsule_defense_max";
	private static final String CAPSULE_LUCK = "capsule_luck";
	private static final String CAPSULE_MAX_DAMAGE = "capsule_max_damage";
	//后加字段：optInt 缺省 0，旧存档不用兜底
	private static final String MISS_STREAK	= "missStreak";
	//后加字段：冰霜法典累计冷却削减（旧档缺键保持 0）
	private static final String TALENT_COOLDOWN_REDUCE	= "talent_cooldown_reduce";
	//后加字段：维修匠上次回收时的英雄等级（旧档缺键保持 -1 = 可回收）
	private static final String KNIGHT_RECYCLE_LEVEL	= "knight_recycle_level";
	//后加字段：伤害统计最近 100 条（旧档缺键为空）
	private static final String DAMAGE_LOG				= "damage_log";
	
	@Override
	public void storeInBundle( Bundle bundle ) {

		super.storeInBundle( bundle );
		bundle.put("ankhs_disabled", ankhsDisabled);
		bundle.put("earth_revival_pending", earthRevivalPending);

		bundle.put( CLASS, heroClass );
		bundle.put( SUBCLASS, subClass );
		bundle.put( ABILITY, armorAbility );
		bundle.put( STONE_DIR, stoneDirection );
		bundle.put( STONE_BONUS_TP, stoneBonusTalentPoints );
		Talent.storeTalentsInBundle( bundle, this );
		
		bundle.put( ATTACK, attackSkill );
		bundle.put( DEFENSE, defenseSkill );
		
		bundle.put( STRENGTH, STR );
		
		bundle.put( LEVEL, lvl );
		bundle.put( EXPERIENCE, exp );
		
		bundle.put( HTBOOST, HTBoost );
		bundle.put( ENGINEER_SCRAP, engineerScrap );
		bundle.put( ENGINEER_SCRAP_CAP, engineerScrapCap );
		bundle.put( CAPSULE_ATTACK_SPEED, capsuleAttackSpeed );
		bundle.put( CAPSULE_DEFENSE_MAX, capsuleDefenseMax );
		bundle.put( CAPSULE_LUCK, capsuleLuck );
		bundle.put( CAPSULE_MAX_DAMAGE, capsuleMaxDamage );
		bundle.put( MISS_STREAK, missStreak );
		bundle.put( TALENT_COOLDOWN_REDUCE, talentCooldownReduce );
		bundle.put( KNIGHT_RECYCLE_LEVEL, knightRecycleLevel );

		//伤害统计：Bundlable 直接写入 Hero 存档
		if (damageLog != null){
			Bundle logBundle = new Bundle();
			damageLog.storeInBundle( logBundle );
			bundle.put( DAMAGE_LOG, logBundle );
		}

		//变怪物挑战状态：仅激活且有状态时写入（非本挑战零写入）
		if (mobForm != null){
			Bundle mobFormBundle = new Bundle();
			mobForm.storeInBundle( mobFormBundle );
			bundle.put( MOB_FORM, mobFormBundle );
		}

		belongings.storeInBundle( bundle );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {

		lvl = bundle.getInt( LEVEL );
		exp = bundle.getInt( EXPERIENCE );

		HTBoost = bundle.getInt(HTBOOST);
		//机关师零件：后加字段，contains 兜底（旧档缺键保持 0/20）
		if (bundle.contains( ENGINEER_SCRAP )){
			engineerScrap = bundle.getInt( ENGINEER_SCRAP );
		}
		if (bundle.contains( ENGINEER_SCRAP_CAP )){
			engineerScrapCap = bundle.getInt( ENGINEER_SCRAP_CAP );
		}
		//夹紧到合法范围，防止旧档/异常数据导致负数或超上限
		engineerScrapCap = Math.max( 1, engineerScrapCap );
		engineerScrap = Math.max( 0, Math.min( engineerScrap, engineerScrapCap ) );
		//神秘胶囊：后加字段，contains 兜底（旧档缺键保持 0）
		if (bundle.contains( CAPSULE_ATTACK_SPEED )){
			capsuleAttackSpeed = bundle.getInt( CAPSULE_ATTACK_SPEED );
		}
		if (bundle.contains( CAPSULE_DEFENSE_MAX )){
			capsuleDefenseMax = bundle.getInt( CAPSULE_DEFENSE_MAX );
		}
		if (bundle.contains( CAPSULE_LUCK )){
			capsuleLuck = bundle.getInt( CAPSULE_LUCK );
		}
		if (bundle.contains( CAPSULE_MAX_DAMAGE )){
			capsuleMaxDamage = bundle.getInt( CAPSULE_MAX_DAMAGE );
		}
		missStreak = bundle.getInt(MISS_STREAK);
		//冰霜法典累计削减：后加字段，contains 兜底（旧档缺键保持 0）
		if (bundle.contains( TALENT_COOLDOWN_REDUCE )){
			talentCooldownReduce = bundle.getInt( TALENT_COOLDOWN_REDUCE );
		}
		//维修匠回收等级：后加字段，旧档缺键保持 -1（当前等级可回收一次）
		if (bundle.contains( KNIGHT_RECYCLE_LEVEL )){
			knightRecycleLevel = bundle.getInt( KNIGHT_RECYCLE_LEVEL );
		}
		//伤害统计：后加字段，旧档缺键保持空日志
		if (bundle.contains( DAMAGE_LOG )){
			damageLog = new com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageLog();
			damageLog.restoreFromBundle( bundle.getBundle( DAMAGE_LOG ) );
		}
		//变怪物挑战状态：后加字段，contains 兜底（旧档=null=未变形）
		if (bundle.contains( MOB_FORM )){
			mobForm = new MobFormState();
			mobForm.restoreFromBundle( bundle.getBundle( MOB_FORM ) );
		}
		super.restoreFromBundle( bundle );
		ankhsDisabled = bundle.getBoolean("ankhs_disabled");
		earthRevivalPending = bundle.getBoolean("earth_revival_pending");

		heroClass = bundle.getEnum( CLASS, HeroClass.class );
		subClass = bundle.getEnum( SUBCLASS, HeroSubClass.class );
		armorAbility = (ArmorAbility)bundle.get( ABILITY );
		stoneDirection = bundle.getInt( STONE_DIR );
		//特异强化石额外天赋点：后加字段，旧存档 contains 兜底 + 长度校验（避免 BUG 078 类读档崩溃）
		if (bundle.contains( STONE_BONUS_TP )){
			int[] arr = bundle.getIntArray( STONE_BONUS_TP );
			if (arr != null && arr.length == stoneBonusTalentPoints.length){
				stoneBonusTalentPoints = arr;
			}
		}
		//剑仙：旧档专精存在 Specialty Buff 里，必须在重建天赋树之前迁移成原生子职业，
		//否则 T3 天赋层是空的，已加的 T3 点数和天赋条目会全部丢失
		if (heroClass == HeroClass.JIANXIAN && subClass == HeroSubClass.NONE){
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.migrateLegacySpecialty( this );
		}
		Talent.restoreTalentsFromBundle( bundle, this );

		//骑士：旧档/天赋先于 Buff 恢复时补挂盾牌状态与子职业战斗 Buff
		//2026-10-22：改用 isClassOrMeta，蜕变秘卷获得的骑士天赋读档后同样补挂
		if (isClassOrMeta(HeroClass.KNIGHT)){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.ensureShield(this);
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.ensureCombatBuffs(this);
		}
		
		attackSkill = bundle.getInt( ATTACK );
		defenseSkill = bundle.getInt( DEFENSE );
		
		STR = bundle.getInt( STRENGTH );

		belongings.restoreFromBundle( bundle );
	}
	
	public static void preview( GamesInProgress.Info info, Bundle bundle ) {
		info.level = bundle.getInt( LEVEL );
		info.str = bundle.getInt( STRENGTH );
		info.exp = bundle.getInt( EXPERIENCE );
		info.hp = bundle.getInt( Char.TAG_HP );
		info.ht = bundle.getInt( Char.TAG_HT );
		info.shld = bundle.getInt( Char.TAG_SHLD );
		info.heroClass = bundle.getEnum( CLASS, HeroClass.class );
		info.subClass = bundle.getEnum( SUBCLASS, HeroSubClass.class );
		Belongings.preview( info, bundle );
	}

	public boolean hasTalent( Talent talent ){
		return pointsInTalent(talent) > 0;
	}

	/** 冰霜法典累计的主动天赋冷却削减量（本局内永久，下限不在这里钳制，由各冷却计算处 Math.max(1, ...)）。 */
	public int talentCooldownReduce(){
		return talentCooldownReduce;
	}

	/**
	 * 是否为本职业，或因"蜕变秘卷"获得了该职业的天赋。
	 * 用于自定义职业天赋效果的跨职业放行（各效果内部仍会按 hasTalent 精确判定）。
	 */
	public boolean isClassOrMeta( HeroClass cls ){
		if (heroClass == cls) return true;
		if (metamorphedTalents.isEmpty()) return false;
		for (Talent t : metamorphedTalents.values()){
			if (Talent.isClassTalentOf( cls, t )) return true;
		}
		return false;
	}

	public int pointsInTalent( Talent talent ){
		for (LinkedHashMap<Talent, Integer> tier : talents){
			for (Talent f : tier.keySet()){
				if (f == talent) return tier.get(f);
			}
		}
		return 0;
	}

	public void upgradeTalent( Talent talent ){
		//变怪物挑战：职业天赋全禁用（硬拦截；hero.talents 结构保留，防直读点越界）
		if (MobForm.isActive()){
			return;
		}
		for (LinkedHashMap<Talent, Integer> tier : talents){
			for (Talent f : tier.keySet()){
				if (f == talent) tier.put(talent, tier.get(talent)+1);
			}
		}
		Talent.onTalentUpgraded(this, talent);
	}

	/**
	 * 特异强化石授予额外天赋点：按天赋所在层记账 +1（先记账，再 upgradeTalent）。
	 * 效果：该层 talentPointsAvailable 保持不变，强化石白送的天赋不吞玩家未分配点数。
	 */
	public void grantStoneBonusTalent( Talent talent ){
		for (int i = 0; i < talents.size() && i < stoneBonusTalentPoints.length; i++){
			if (talents.get( i ).containsKey( talent )){
				stoneBonusTalentPoints[i]++;
				return;
			}
		}
	}

	public int talentPointsSpent(int tier){
		int total = 0;
		for (int i : talents.get(tier-1).values()){
			total += i;
		}
		return total;
	}

	public int talentPointsAvailable(int tier){
		//变怪物挑战：职业天赋全部禁用（怪物天赋独立核算；见 MobForm/MobTalentsPane）
		if (MobForm.isActive()){
			return 0;
		}
		if (lvl < (Talent.tierLevelThresholds[tier] - 1)
			|| (tier == 3 && subClass == HeroSubClass.NONE)
			|| (tier == 4 && armorAbility == null)) {
			return 0;
		} else if (lvl >= Talent.tierLevelThresholds[tier+1]){
			return Talent.tierLevelThresholds[tier+1] - Talent.tierLevelThresholds[tier] - talentPointsSpent(tier) + bonusTalentPoints(tier);
		} else {
			return 1 + lvl - Talent.tierLevelThresholds[tier] - talentPointsSpent(tier) + bonusTalentPoints(tier);
		}
	}

	public int bonusTalentPoints(int tier){
		if (lvl < (Talent.tierLevelThresholds[tier]-1)
				|| (tier == 3 && subClass == HeroSubClass.NONE)
				|| (tier == 4 && armorAbility == null)) {
			return 0;
		}
		int bonus = 0;
		if (buff(PotionOfDivineInspiration.DivineInspirationTracker.class) != null
					&& buff(PotionOfDivineInspiration.DivineInspirationTracker.class).isBoosted(tier)) {
			bonus += 2;
		}
		// 启迪圣典：tier 1~3 时使该层天赋点 +1（可突破该层上限，与神圣灵感药剂叠加）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.EnlightenmentCodex codex =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.EnlightenmentCodex.class);
		if (codex != null && codex.tier() == tier && tier >= 1 && tier <= 3) {
			bonus += 1;
		}
		// 特异强化石：该层额外授予的永久天赋点（不占用正常可分配点）
		if (tier >= 1 && tier <= stoneBonusTalentPoints.length){
			bonus += stoneBonusTalentPoints[tier-1];
		}
		return bonus;
	}
	
	public String className() {
		return subClass == null || subClass == HeroSubClass.NONE ? heroClass.title() : subClass.title();
	}

	@Override
	public String name(){
		if (buff(HeroDisguise.class) != null) {
			return buff(HeroDisguise.class).getDisguise().title();
		} else {
			return className();
		}
	}

	@Override
	public void hitSound(float pitch) {
		if (com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound.Strike.replaceHit(this)) return;
		if (!RingOfForce.fightingUnarmed(this)) {
			belongings.attackingWeapon().hitSound(pitch);
		} else if (RingOfForce.getBuffedBonus(this, RingOfForce.Force.class) > 0) {
			//pitch deepens by 2.5% (additive) per point of strength, down to 75%
			super.hitSound( pitch * GameMath.gate( 0.75f, 1.25f - 0.025f*STR(), 1f) );
		} else {
			super.hitSound(pitch * 1.1f);
		}
	}

	@Override
	public boolean blockSound(float pitch) {
		if ( belongings.weapon() != null && belongings.weapon().defenseFactor(this) >= 4 ){
			Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1, pitch);
			return true;
		}
		return super.blockSound(pitch);
	}

	public void live() {
		for (Buff b : buffs()){
			if (!b.revivePersists) b.detach();
		}
		Buff.affect( this, Regeneration.class );
		Buff.affect( this, Hunger.class );
	}
	
	public int tier() {
		Armor armor = belongings.armor();
		if (armor != null && armor.isHeroic()){
			return 6;
		} else if (armor != null){
			return armor.tier;
		} else {
			return 0;
		}
	}
	
	public boolean shoot( Char enemy, MissileWeapon wep ) {
		return shoot( enemy, wep, 1f, 0f, 1f );
	}

	/**
	 * 投掷命中完整链路（泛化版）：支持任意 KindOfWeapon 与伤害倍率。
	 * 传奇剑袋「千万剑决」用 melee 武器走投掷物判定（突刺/艾黎彗星/橡胶手臂开火等投掷命中触发生效）。
	 */
	public boolean shoot( Char enemy, KindOfWeapon wep, float dmgMulti, float dmgBonus, float accMulti ) {

		attackTarget = enemy;
		boolean wasEnemy = enemy.alignment == Alignment.ENEMY
				|| (enemy instanceof Mimic && enemy.alignment == Alignment.NEUTRAL);

		//temporarily set the hero's weapon to the missile weapon being used
		//TODO improve this!
		belongings.thrownWeapon = wep;
		boolean hit = attack( enemy, dmgMulti, dmgBonus, accMulti );
		//忍者飞刀等"不破隐"的投掷武器：投掷后保留隐身（默认破除）
		if (!(wep instanceof MissileWeapon) || ((MissileWeapon) wep).breaksInvisibility()){
			Invisibility.dispel();
		}
		belongings.thrownWeapon = null;

		//强化石·盗贼方向B【突刺】：投掷武器命中敌人后进入武装状态
		if (hit){
			StoneDirectionFuncs.onHeroThrownHit( this );
		}

		//传奇天赋：艾黎 / 彗星（远程命中追加法伤，含冷却与通用近战效果）
		if (hit && enemy.isAlive()){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRangedHit( this, enemy );
			//传奇天赋：橡胶手臂 / 开火（投掷武器命中敌人后触发）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onThrownWeaponHit( this, enemy );
			//强化石·牧师方向B【暗影法球】：远程攻击命中敌人 → 发射影球（光耀目标则依次发射全部）
			com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.onRangedHit( this, enemy );
		}

		if (hit && subClass == HeroSubClass.GLADIATOR && wasEnemy){
			Buff.affect( this, Combo.class ).hit( enemy );
		}

		if (hit && heroClass == HeroClass.DUELIST && wasEnemy){
			Buff.affect( this, Sai.ComboStrikeTracker.class).addHit( attackTarget );
		}

		attackTarget = null;
		return hit;
	}
	
	/**
	 * 额外攻击段：直接走 Char.attack（独立命中判定，攻击特效由 suppressAttackProc 控制），
	 * 不重入本类的武器/职业特例分支，避免多段攻击自我连锁。
	 * 供「无情连打」追加攻击等外部多段逻辑使用。
	 */
	public boolean attackSegment(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		if (belongings.attackingWeapon() instanceof Lyre
				&& ((Lyre) belongings.attackingWeapon()).isResolving()) {
			return ((Lyre) belongings.attackingWeapon()).queueAdditionalProc(this);
		}
		//沙漠之鹰弹幕进行中：经此入口的多段/连击追加攻击（大力士·无情连打等）转为排队子弹，
		//由命中回调逐发结算（保持先后间隔），不再同帧瞬发伤害；弹幕自身的结算经 resolving 排除。
		//返回 true（按已命中处理）让连击链继续排入子弹；是否真的命中由该子弹的命中判定决定。
		if (enemy != null && belongings != null
				&& belongings.weapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle gun =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle) belongings.weapon();
			if (gun.tryQueueSegment(this, enemy, dmgMulti, suppressAttackProc)){
				return true;
			}
		}
		return super.attack(enemy, dmgMulti, dmgBonus, accMulti);
	}

	public boolean attackLyreWave(Char enemy) {
		return attackLyreWave(enemy, false);
	}

	public boolean attackLyreWave(Char enemy, boolean threeWave) {
		if (!threeWave) {
			return super.attack(enemy, 1f, 0f, 1f);
		}
		float prevProcScale = attackProcScale;
		attackProcScale = 0.5f;
		try {
			return super.attack(enemy, 1f, 0f, 1f);
		} finally {
			attackProcScale = prevProcScale;
		}
	}

	/**
	 * 双月刃/双华月刃：第二刃的完整攻击链路。
	 * 由延迟 0.5s 的第二刃 BUFF（DualMoonBlade.SecondBladeStrike）调用，
	 * 直接走 Char.attack，不再重入本类的 attack(...) 双刃逻辑，避免第二刃又带出第三刃。
	 */
	public boolean attackSecondBlade(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		//变怪物挑战·寄居蟹·缩壳：第二刃同样被封锁（无法进行任何攻击）
		if (MobTalentFuncs.blocksAttacks( this )){
			return false;
		}
		return attackSegment(enemy, dmgMulti, dmgBonus, accMulti);
	}

	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {

		//宝可梦模式（玩家 2026-11-09 口径）：只要还有存活宠物，英雄不能直接攻击怪物
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.blocksHeroAttack()){
			GLog.w( "训练家不能直接攻击，交给你的宠物。" );
			return false;
		}

		//剑术大师：重置免费攻击标记（每次英雄攻击开始时清零，防止跨次残留）
		com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.resetFreeAttack();

		//变怪物挑战·蝇群·急速闪避：虚影状态期间无法使用近战攻击（投掷武器/法杖不受限；内部自判形态/天赋）
		if (MobTalentFuncs.blocksMeleeAttack( this )){
			GLog.w( "急速闪避：虚影状态期间无法使用近战攻击" );
			return false;
		}

		//变怪物挑战·寄居蟹·缩壳：期间无法进行任何攻击（近战/投掷均经此入口；内部自判形态/状态）
		if (MobTalentFuncs.blocksAttacks( this )){
			GLog.w( "缩壳状态：无法进行任何攻击" );
			return false;
		}

		//机甲驾驶员·相位斩（2026-11-27）：下次近战攻击被 1×3 斩击取代
		//（视作普攻：命中/暴击/DR 全管线，伤害由 MechaClaw.damageRoll 按相位斩区间掷出）
		com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.PhaseSlashCharged phaseCharged =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.PhaseSlashCharged.class);
		if (phaseCharged != null && enemy != null
				&& belongings.abilityWeapon == null
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.blocksHeroAttack()){
			return com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
					.executePhaseSlash(this, enemy);
		}

		//沙漠之鹰系（2026-11-02）：普攻不直接结算——扣 1% 充能并发射子弹，
		//伤害与元素效果由子弹视觉命中回调逐颗结算（attackSegment，不消耗回合）；
		//上一颗命中后才发射下一颗，双元素第二发在主弹命中后自动发射。
		//整段跳过 super.attack；返回 false（后续收尾沿用 onAttackComplete：破隐/耗回合等照常）。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）。
		if (enemy != null && belongings.abilityWeapon == null && belongings.attackingWeapon() instanceof Lyre) {
			return ((Lyre) belongings.attackingWeapon()).onAttackFired(this, enemy);
		}
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle desertEagle = null;
		if (enemy != null && belongings.abilityWeapon == null
				&& belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle){
			desertEagle = (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle)
					belongings.attackingWeapon();
		}
		if (desertEagle != null){
			//跳过 Char.attack 会绕过其中的传奇天赋钩子：此处按同口径补调（破碎时钟 / 迅捷步伐）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.crackedClockOnAttack(this, enemy);
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onAttack(this);

			desertEagle.onAttackFired(this, enemy);

			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			//伤害由子弹命中回调结算：返回 false（后续收尾沿用 onAttackComplete：破隐/耗回合等照常）
			return false;
		}

		//剑仙「剑力掌控」：默认只统计**本命主剑发起**的攻击（近战与投掷/飞剑远程都算）；
		//选择「千万剑决」专精后，改为**任何剑类武器**发起的攻击都计入次数
		//（悬浮剑自动齐射的命中由 inSubSwordHit 排除，避免齐射自我连锁）。
		//必须在攻击入口同步判定 attackingWeapon：投掷/飞剑的伤害是精灵动画回调里异步结算的，
		//那时 thrownWeapon 已清空，attackingWeapon() 会回落到装备槽的主剑 → 齐射自我连锁、无限生成
		//（2026-10-25 实机「击败雪原史莱姆卡死」的根因之一）。
		//2026-10-26 用户口径：远程（主剑射出去）也算次数；判定用「主剑实例」而不是
		//attackingWeapon()==weapon()，这样主剑放在背包、手上拿别的武器时同样成立。
		//2026-10-28 用户口径：千万剑决后剑力掌控按「剑类武器攻击」计数。
		boolean swordCtrlCount = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.isMainSwordAttack(this, belongings.attackingWeapon());
		if (!swordCtrlCount
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.hasSpecialty(this, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.SPEC_FORMATION)
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.inSubSwordHit()
				&& belongings.attackingWeapon() instanceof MeleeWeapon
				&& com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag
						.isSwordWeapon((MeleeWeapon) belongings.attackingWeapon())){
			swordCtrlCount = true;
		}
		if (isClassOrMeta(HeroClass.JIANXIAN) && enemy != null && enemy.isAlive()
				&& enemy.alignment == Alignment.ENEMY
				&& swordCtrlCount){
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onSwordHit( this, enemy );
		}

		//炸弹工厂：普攻本身不造成伤害——消耗 1 充能在英雄身旁 1 格空格召唤 1 个炸弹小人（无需命中）。
		//无充能只挥空；无合法空格则不召唤也不扣充能。整段跳过 super.attack（无命中/无伤害/无攻击特效）。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）。
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory bf =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory.equippedBombFactory(this);
		if (bf != null && enemy != null
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			//跳过 Char.attack 会绕过其中的传奇天赋钩子：此处按同口径补调（破碎时钟 / 迅捷步伐）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.crackedClockOnAttack(this, enemy);
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onAttack(this);

			bf.onNormalAttack(this, enemy);

			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			//无伤害：返回 false（后续收尾沿用 onAttackComplete：破隐/耗回合等照常）
			return false;
		}

		//成长之矛[10级]：攻击有 50% 概率造成 3 次伤害，每次只有 34% 的伤害
		//（仅第一段触发攻击特效/附魔，后两段走同一伤害链路但抑制 attackProc）
		//仅普通近战攻击触发（决斗者/冠军等技能攻击走 attackingWeapon=abilityWeapon，不受影响）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear gs =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear.equippedGrowthSpear(this);
		if (gs != null && gs.effLvl() >= 10 && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)
				&& Random.Float() < 0.5f){

			boolean anyHit = false;
			//第一段：完整攻击链（触发攻击特效）
			if (super.attack(enemy, dmgMulti * 0.34f, 0f, accMulti)){
				anyHit = true;
			}
			//后两段：仅造成伤害，不触发攻击特效（抑制 attackProc）
			if (enemy.isAlive()){
				suppressAttackProc = true;
				try {
					for (int i = 0; i < 2 && enemy.isAlive(); i++){
						if (super.attack(enemy, dmgMulti * 0.34f, 0f, accMulti)){
							anyHit = true;
						}
					}
				} finally {
					suppressAttackProc = false;
				}
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null){
					buff(Talent.PreciseAssaultTracker.class).detach();
				}
				return anyHit;
		}

		//变怪物挑战·矮人武僧·双拳模式：空手时每次攻击造成 50%/60% 伤害后再攻击一次（均附带攻击特效）
		float twinPct = MobTalentFuncs.monkTwinFistPct( this );
		if (twinPct > 0f && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& belongings.weapon() == null){

			boolean anyHit = false;
			if (super.attack(enemy, dmgMulti * twinPct, dmgBonus, accMulti)){
				anyHit = true;
			}
			if (enemy.isAlive()){
				if (super.attack(enemy, dmgMulti * twinPct, dmgBonus, accMulti)){
					anyHit = true;
				}
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return anyHit;
		}

		//变怪物挑战·蟹钳攻击：每次进行两次攻击（均附带攻击特效），第二次只造成 30%/50% 伤害。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响；投掷不算近战）
		float crabClawPct = MobTalentFuncs.crabClawSecondHitPct( this );
		if (crabClawPct > 0f && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			boolean anyHit = false;
			//第一段：完整攻击链（触发 100% 攻击特效）
			if (super.attack(enemy, dmgMulti, dmgBonus, accMulti)){
				anyHit = true;
			}
			//第二段：伤害与攻击特效都按 30%/50% 结算（附魔概率、词条附伤/概率、命中特效钩子）。
			//attackProcScale 为瞬态标记，finally 还原，避免污染本次之后的攻击。
			if (enemy.isAlive()){
				float prevProcScale = attackProcScale;
				attackProcScale = crabClawPct;
				try {
					if (super.attack(enemy, dmgMulti * crabClawPct, dmgBonus, accMulti)){
						anyHit = true;
					}
				} finally {
					attackProcScale = prevProcScale;
				}
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return anyHit;
		}

		//爪类[多段撕咬]：每次普通近战命中额外结算 2 段（共 3 段）。
		//后两段不触发攻击特效（suppressAttackProc），其上词条附伤按 20%/30% 结算；主段正常 100%。
		//仅普通近战攻击触发（武技=兽爪连击走 abilityWeapon，不受影响，避免 3x3 段）。
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon cw =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.equippedClaw(this);
		if (cw != null && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			boolean anyHit = false;
			//第一段：完整攻击链（触发攻击特效/附魔，词条附伤 100%）
			if (super.attack(enemy, dmgMulti, dmgBonus, accMulti)){
				anyHit = true;
			}
			//后两段：仅造成伤害，不触发攻击特效；词条附伤按 extraAffixPct 结算
			if (enemy.isAlive()){
				suppressAttackProc = true;
				try {
					com.shatteredpixel.shatteredpixeldungeon.items.Item clawWep = belongings.attackingWeapon();
					for (int i = 0; i < 2 && enemy.isAlive(); i++){
						if (super.attack(enemy, dmgMulti, dmgBonus, accMulti)){
							anyHit = true;
							com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon
									.applyScaledAffix(enemy, clawWep, cw.extraAffixPct());
						}
					}
				} finally {
					suppressAttackProc = false;
				}
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return anyHit;
		}

		//银尖枪[七进七出+龙胆突刺能量]：每两次攻击，下一次攻击变为 3 段伤害（每段 33%，
		//仅第一段触发攻击特效，后两段走同一伤害链路但抑制 attackProc）；
		//每次命中敌人恢复 0.5% 能量（有充能状况则 1%），满 100 可释放龙胆突刺。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear ss =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear.equippedSilverSpear(this);
		if (ss != null && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			ss.swingCount++;
			if (ss.swingCount >= 2){
				ss.swingCount = 0;
				boolean anyHit = false;
				//第一段：完整攻击链（触发攻击特效）
				if (super.attack(enemy, dmgMulti * 0.33f, 0f, accMulti)){
					anyHit = true;
					ss.gainHitCharge(this);
				}
				//后两段：仅造成伤害，不触发攻击特效（抑制 attackProc），命中同样恢复能量
				if (enemy.isAlive()){
					suppressAttackProc = true;
					try {
						for (int i = 0; i < 2 && enemy.isAlive(); i++){
							if (super.attack(enemy, dmgMulti * 0.33f, 0f, accMulti)){
								anyHit = true;
								ss.gainHitCharge(this);
							}
						}
					} finally {
						suppressAttackProc = false;
					}
				}
				if (buff(Talent.PreciseAssaultTracker.class) != null){
					buff(Talent.PreciseAssaultTracker.class).detach();
				}
				return anyHit;
			} else {
				boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
				if (hit){
					ss.gainHitCharge(this);
				}
				if (!(belongings.attackingWeapon() instanceof MissileWeapon)){
					if (buff(Talent.PreciseAssaultTracker.class) != null){
						buff(Talent.PreciseAssaultTracker.class).detach();
					}
				}
				return hit;
			}
		}

		//神王之剑[炽天使之剑·五阶]：攻击范围+2 —— 1格内为正常近战，1格外发射火刃弹道（视为远程攻击）；
		//每次攻击叠加攻速层数（烈焰疾风，层数由 GodKingSword.BladeRush 每2回合衰减1层）。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword gks =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword.equippedGodKingSword(this);
		if (gks != null && gks.form >= com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword.MAX_FORM
				&& enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			//每次攻击 +1 层攻速
			gks.addRushStack(this);

			if (Dungeon.level.distance(pos, enemy.pos) > 1){
				//1格外：火刃弹道 + 完整攻击链（攻击力/攻击特效/命中天赋全部保留）
				gks.spawnBladeVFX(enemy.pos);
				boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
				if (hit && enemy.isAlive()){
					//火刃额外火焰加成伤害（每级+2max / 每2级+1min）
					int fb = Random.NormalIntRange(gks.fireBonusMin(), gks.fireBonusMax());
					if (fb > 0){
						enemy.damage(fb, gks);
					}
					//视为远程攻击：触发远程命中天赋
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRangedHit(this, enemy);
					com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.onRangedHit(this, enemy);
				}
				if (buff(Talent.PreciseAssaultTracker.class) != null){
					buff(Talent.PreciseAssaultTracker.class).detach();
				}
				return hit;
			}
		}

		//神圣之剑[二阶起]：命中计数驱动的圣剑打击（每 6 次命中，下次攻击释放）；
		//羊刀「2 次攻击特效」触发的那次命中计数 +2；命中幽魂时自身 1 范围所有幽魂处连带触发。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）。
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword hsw =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword.equippedHolySword(this);
		if (hsw != null && hsw.form >= 2 && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			boolean goatDouble = false;
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.ComboStrikeBuff csb =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.ComboStrikeBuff.class);
			if (csb != null && csb.isGoatBlade() && csb.pendingDoubleProc){
				goatDouble = true;
			}

			boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
			hsw.onHitResolved(this, enemy, hit, goatDouble);

			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return hit;
		}

		//双月刃/双华月刃：命中后由第二刃「间隔 0.5s」再追加 1 次完整攻击（非同一时间两下）；
		//未命中则转入防守，下回合可格挡不超过 (8 + 2*等级) 点物理伤害。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade dmb =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade.equippedDualMoonBlade(this);
		if (dmb != null && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){

			boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
			dmb.onAttackResolved(hit);
			if (hit){
				if (enemy.isAlive()){
					//第二刃：延迟 0.5s 后再打一次完整攻击（可见的间隔，而不是同一帧两下）
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade.SecondBladeStrike strike =
							Buff.affect(this,
									com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade.SecondBladeStrike.class,
									com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade.SECOND_BLADE_DELAY);
					strike.enemyPos = enemy.pos;
					strike.dmgMulti = dmgMulti;
					strike.dmgBonus = dmgBonus;
					strike.accMulti = accMulti;
				}
			} else {
				//未命中 → 转入防守
				dmb.grantGuard(this);
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return hit;
		}

		//双头槊[双头连击]：每次普通近战攻击后额外追加 1 次攻击，
		//追加攻击造成 100% 伤害、攻击特效按 50% 结算（attackProcScale 与蟹钳第二击同一链路）。
		//仅普通近战攻击触发（技能攻击走 abilityWeapon，投掷不算近战）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear dhs =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear.equippedDoubleHeadedSpear(this);
		if (dhs != null && enemy != null && enemy.isAlive()
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)) {

			boolean anyHit = false;
			//第一段：完整攻击链（100% 伤害 + 100% 攻击特效）
			if (super.attack(enemy, dmgMulti, dmgBonus, accMulti)) {
				anyHit = true;
			}
			//第二段：100% 伤害，攻击特效按 50% 缩放（附魔概率、词条附伤/概率、命中特效钩子）
			if (enemy.isAlive()) {
				float prevProcScale = attackProcScale;
				attackProcScale = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear.SECOND_HIT_PROC_SCALE;
				try {
					if (super.attack(enemy, dmgMulti, dmgBonus, accMulti)) {
						anyHit = true;
					}
				} finally {
					attackProcScale = prevProcScale;
				}
			}
			if (buff(Talent.PreciseAssaultTracker.class) != null) {
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
			return anyHit;
		}

		//盈能火炮：任何距离攻击都发射一颗能量子弹（纯视觉；伤害/命中判定仍走标准攻击链）
		if (enemy != null && belongings.abilityWeapon == null
				&& belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon){
			((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon)
					belongings.attackingWeapon()).spawnBullet(enemy.pos);
		}

		//多历亚剑[越战越勇]：每次普通近战攻击叠加 1 点最大伤害（至多 5+等级），
		//战斗内每回合衰减 1 点，战斗结束后清空。叠加在本次攻击结算前生效。
		//仅普通近战攻击触发（技能攻击走 abilityWeapon，投掷不算近战）
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword dorjia =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword.equippedDorjiaSword(this);
		if (dorjia != null && enemy != null && belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)) {
			dorjia.addStack();
			Buff.affect(this, com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword.DorjiaFocus.class);
		}

		//音叉系武器：普攻计数与红浪准备。仅正常近战计入，额外攻击段/多段攻击特效不会重复计数。
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork tuningFork =
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork.equippedTuningFork(this);
		boolean tuningAttack = tuningFork != null && enemy != null
				&& belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon);
		if (tuningAttack) tuningFork.beginNormalAttack();

		boolean result;
		try {
			result = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		} finally {
			if (tuningAttack) tuningFork.endNormalAttack();
		}
		if (!(belongings.attackingWeapon() instanceof MissileWeapon)){
			if (buff(Talent.PreciseAssaultTracker.class) != null){
				buff(Talent.PreciseAssaultTracker.class).detach();
			}
		}

		//塞尔达之剑[5级]：每 3 次普攻，第 3 次附加一道光刃（最多 3 格；10级穿透、15级回血）。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）。
		if (enemy != null && belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword zs =
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.equippedZeldaSword(this);
			if (zs != null){
				zs.onNormalAttack(this, enemy);
			}
		}

		//粘种之鞭子：每次普攻（无需命中）有概率在目标相邻空格召唤腐莓触手。
		//仅普通近战攻击触发（技能攻击走 attackingWeapon=abilityWeapon，不受影响）。
		if (enemy != null && belongings.abilityWeapon == null
				&& !(belongings.attackingWeapon() instanceof MissileWeapon)){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip sw =
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip.equippedSeededWhip(this);
			if (sw != null){
				sw.onNormalAttack(this, enemy);
			}
		}
		return result;
	}

	@Override
	public int attackSkill( Char target ) {
		KindOfWeapon wep = belongings.attackingWeapon();
		
		float accuracy = 1;
		accuracy *= RingOfAccuracy.accuracyMultiplier( this );
		//词条挑战：精准增幅
		accuracy *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.accuracyMultiplier( wep );
		
		//precise assault
		if (!(wep instanceof MissileWeapon)) {
			if (hasTalent(Talent.PRECISE_ASSAULT)
					//does not trigger on ability attacks
					&& belongings.abilityWeapon != wep && buff(MonkEnergy.MonkAbility.UnarmedAbilityTracker.class) == null){

				//non-duelist benefit for precise assault, can stack with liquid agility
				if (heroClass != HeroClass.DUELIST) {
					//persistent +10%/20%/30% ACC for other heroes
					accuracy *= 1f + 0.1f * pointsInTalent(Talent.PRECISE_ASSAULT);
				}

				if (wep instanceof Flail && buff(Flail.SpinAbilityTracker.class) != null){
					//do nothing, this is not a regular attack so don't consume talent fx
				} else if (wep instanceof Crossbow && buff(Crossbow.ChargedShot.class) != null){
					//do nothing, this is not a regular attack so don't consume talent fx
				} else if (buff(Talent.PreciseAssaultTracker.class) != null) {
					// 2x/5x/inf. ACC for duelist if she just used a weapon ability
					switch (pointsInTalent(Talent.PRECISE_ASSAULT)){
						default: case 1:
							accuracy *= 2; break;
						case 2:
							accuracy *= 5; break;
						case 3:
							accuracy *= Float.POSITIVE_INFINITY; break;
					}
				}
			}
		} else {
			if (buff(Momentum.class) != null && buff(Momentum.class).freerunning()){
				accuracy *= 1f + pointsInTalent(Talent.PROJECTILE_MOMENTUM)/2f;
			}
		}

		if (buff(Scimitar.SwordDance.class) != null){
			accuracy *= 1.50f;
		}

		//传奇天赋：橡胶手臂（投掷命中后，接下来 2 次近战攻击 +50% 命中率）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.RubberArmBuff.class) != null
				&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.RubberArmBuff.class).bonusActive()){
			accuracy *= 1.50f;
		}

		//剑仙·熟练：无视力量需求悬浮剑的代价（精准 -35%/25%/5%）
		accuracy *= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.proficiencyAccuracyMultiplier( this );
		
		if (!RingOfForce.fightingUnarmed(this)) {
			return Math.max(1, Math.round(attackSkill * accuracy * wep.accuracyFactor( this, target )));
		} else {
			return Math.max(1, Math.round(attackSkill * accuracy));
		}
	}
	
	@Override
	public int defenseSkill( Char enemy ) {

		if (buff(Combo.ParryTracker.class) != null){
			if (canAttack(enemy) && !isCharmedBy(enemy)){
				Buff.affect(this, Combo.RiposteTracker.class).enemy = enemy;
			}
			return INFINITE_EVASION;
		}

		if (buff(RoundShield.GuardTracker.class) != null){
			return INFINITE_EVASION;
		}

		//空手道黑袍【会心防守】：未移动期间，每回合至多格挡一次伤害
		com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.FocusedGuard focusedGuard =
				buff(com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.FocusedGuard.class);
		if (focusedGuard != null && !focusedGuard.blockedThisTurn){
			return INFINITE_EVASION;
		}
		
		//变怪物挑战：巨蛇形态闪避基值 5→25（dodgeBaseBonus）；未变形零影响
		float evasion = defenseSkill + MobFormHooks.dodgeBaseBonus( this );
		
		evasion *= RingOfEvasion.evasionMultiplier( this );
		//词条挑战：闪避增幅
		evasion *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.evasionMultiplier();
		//变怪物挑战：形态闪避乘区（蝇群 -15%）；未变形零影响
		evasion *= MobFormHooks.dodgeMultiplier( this );

		if (buff(Quarterstaff.DefensiveStance.class) != null
				|| buff(PagodaRod.DefensiveStance.class) != null){
			evasion *= 3;
		}
		
		if (paralysed > 0) {
			evasion /= 2;
		}

		if (belongings.armor() != null) {
			evasion = belongings.armor().evasionFactor(this, evasion);

			//stone specifically overrides to 0 always, guaranteed hit
			if (belongings.armor().hasGlyph(Stone.class, this) && !Stone.testingEvasion()){
				return 0;
			}
		}

		//大力士天赋
		//2026-10-21：改用 isClassOrMeta；蜕变获得的强壮/恃强凌弱同样带闪避修正（效果完整）
		if (isClassOrMeta(HeroClass.STRONGMAN)){
			//强壮：闪避-15%/-30%
			if (hasTalent(Talent.SM_STRONG)){
				evasion *= pointsInTalent(Talent.SM_STRONG) == 1 ? 0.70f : 0.50f;
			}
			//恃强凌弱：对平均攻击高于自己的敌人 +1/+2 防御
			if (hasTalent(Talent.SM_BULLY) && enemy != null
					&& enemy.alignment == Char.Alignment.ENEMY
					&& enemy.attackSkill(this) > attackSkill(enemy)){
				evasion += pointsInTalent(Talent.SM_BULLY);
			}
			//灵巧：闪避+15%/+30%，每回合至多闪避3/6次
			if (subClass == HeroSubClass.BOXER && hasTalent(Talent.SM_AGILE)){
				AgileDodgeCounter counter = buff(AgileDodgeCounter.class);
				if (counter == null || counter.dodges() < 3*pointsInTalent(Talent.SM_AGILE)){
					evasion *= 1f + 0.15f*pointsInTalent(Talent.SM_AGILE);
				}
			}
		}

		//领域强化·嗜血疯狂者：狂暴期间自身防御加成
		evasion += com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.berserkDomainDefense( this );

		//剑仙·踏剑而行 +3：飞行时闪避 +20%
		evasion *= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.rideEvasionMultiplier( this );

		//剑仙·悟性：灵巧闪避（按悟性等级 +20%/+40%，仅一次）
		evasion *= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.insightEvasionMultiplier( this );

		float gemEva = GemEffects.calmEvasionBonus( this );
		if (gemEva != 0f) {
			evasion *= Math.max(0.1f, 1f + gemEva);
		}

		return Math.max(1, Math.round(evasion));
	}

	@Override
	public String defenseVerb() {
		//闪避特效：读取并清空本次防御结算的瞬态分类（区分闪避/格挡/招架/滑溜）
		boolean slipped = defenseResult == DefenseResult.SLIP;
		int dodgeFromPos = defenseAttackerPos;
		defenseResult = DefenseResult.NONE;
		defenseAttackerPos = -1;

		Combo.ParryTracker parry = buff(Combo.ParryTracker.class);
		if (parry != null){
			parry.parried = true;
			if (buff(Combo.class) == null || buff(Combo.class).getComboCount() < 9 || pointsInTalent(Talent.ENHANCED_COMBO) < 2){
				parry.detach();
			}
			defenseResult = DefenseResult.PARRY;
			return Messages.get(Monk.class, "parried");
		}

		if (buff(RoundShield.GuardTracker.class) != null){
			buff(RoundShield.GuardTracker.class).hasBlocked = true;
			BuffIndicator.refreshHero();
			Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			defenseResult = DefenseResult.BLOCK;
			return Messages.get(RoundShield.GuardTracker.class, "guarded");
		}

		//空手道黑袍【会心防守】：仅当本回合尚未格挡（即此次确为会心防守生效）才置位并显示"格挡"；
		//否则（本回合已格挡过、此次为普通闪避）继续走下方通用闪避文案，避免普通闪避误显示"格挡"
		com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.FocusedGuard focusedGuard =
				buff(com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.FocusedGuard.class);
		if (focusedGuard != null && !focusedGuard.blockedThisTurn){
			focusedGuard.blockedThisTurn = true;
			BuffIndicator.refreshHero();
			Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			defenseResult = DefenseResult.BLOCK;
			return Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe.FocusedGuard.class, "guarded");
		}

		if (buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class) != null){
			buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class).detach();
			if (sprite != null && sprite.visible) {
				Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			}
			defenseResult = DefenseResult.PARRY;
			return Messages.get(Monk.class, "parried");
		}

		//闪避特效：以下为「纯闪避」（「滑溜」已在 Char.hitRoll 标注为 SLIP 而排除）→ 播放闪避特效
		defenseResult = slipped ? DefenseResult.SLIP : DefenseResult.DODGE;
		if (!slipped && dodgeFromPos >= 0 && sprite != null){
			sprite.playDodgeFx( dodgeFromPos );
		}
		//空手专属词条：闪身拳（1 格内反击）与鬼影步（3 回合加速+陷阱免疫）
		if (!slipped){
			if (dodgeFromPos >= 0){
				Char dodgeAttacker = Actor.findChar(dodgeFromPos);
				if (dodgeAttacker != null){
					com.shatteredpixel.shatteredpixeldungeon.items.affix.UnarmedAffixFuncs
							.tryFlashPunch(this, dodgeAttacker);
				}
			}
			com.shatteredpixel.shatteredpixeldungeon.items.affix.UnarmedAffixFuncs
					.onDodgeGhostStep(this);
		}
		return super.defenseVerb();
	}

	@Override
	public int drRoll() {
		//蛇王·蜕皮：禁锢期间防御值为 0
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MoltPose.active( this )){
			return 0;
		}
		//机甲驾驶员·融合机甲（2026-11-27）：防御改为机甲本体区间（2~7 + 等级×0.3），
		//不叠加护甲/武器格挡；开拓者被动的物理加成追加
		if (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.isMechaForm(this)){
			int dr = com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.mechaDrRoll(this);
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff pioneer =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff.class);
			if (pioneer != null){
				dr += pioneer.physBonus();
			}
			return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin.SubmissionDefense.reduce(this, Math.max(0, dr));
		}
		int dr = super.drRoll();

		if (belongings.armor() != null) {
			//刻印·铁皮（2026-10-20）：抵挡值已换算为百分比物理减伤（见 IronHide.proc），
			//此处不再计入护甲固定抵挡值；力量惩罚/余震等只作用于固定抵挡值，故一并跳过
			if (!belongings.armor().hasGlyph(IronHide.class, this)
					&& !belongings.armor().knightPercentConverted()) {
				int armDr = Random.NormalIntRange( belongings.armor().DRMin(), belongings.armor().DRMax());
				if (STR() < belongings.armor().STRReq()){
					armDr -= 2*(belongings.armor().STRReq() - STR());
				}
				//传奇天赋：余震（受击后防御提升 50%，6 回合内线性衰减）
				if (Dungeon.hasLegendTalent(LegendTalent.AFTERSHOCK)){
					AftershockCharge aftershock = buff(AftershockCharge.class);
					if (aftershock != null && aftershock.defenseBonus() > 0f && armDr > 0){
						armDr = Math.round(armDr * (1f + aftershock.defenseBonus()));
					}
				}
				//骑士·护甲提升：盾牌破碎后护甲 DR ×1.08/1.13
				if (armDr > 0){
					armDr = Math.round(armDr * com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
							.brokenArmorMultiplier(this));
				}
				if (armDr > 0) dr += armDr;
			}
			//僵尸之甲：战斗开始的前 4 回合额外抵挡区间 [1+lvl, 4+2×lvl]（战斗 buff，不进面板）
			if (belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ZombieLineTracker zt =
						buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ZombieLineTracker.class );
				if (zt != null && zt.inCombat() && zt.combatTurns() <= com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.SKILL_TURNS){
					dr += Random.NormalIntRange(
							com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMin( belongings.armor().buffedLvl() ),
							com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMax( belongings.armor().buffedLvl() ) );
				}
			}
		}
		if (belongings.weapon() != null && !RingOfForce.fightingUnarmed(this))  {
			//武器格挡投掷：盾牌为 0~DRMax；双节棍系带"最小格挡值"（见 KindOfWeapon.defenseRoll）
			//词条挑战·格挡(71)：叠加武器槽「格挡」词条的随机格挡值（走原版既有武器格挡段，不新增机制）
			int wepDr = belongings.weapon().defenseRoll( this )
					+ Random.NormalIntRange( com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.blockMin(),
							com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.blockMax() );
			int wepStrReq = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.effectiveSTRReq(this, (Weapon) belongings.weapon());
			if (STR() < wepStrReq){
				wepDr -= 2*(wepStrReq - STR());
			}
			if (wepDr > 0) dr += wepDr;
		}

		//剑仙「格挡」：跳过回合后本回合额外格挡 1~5（+2：2~6）点伤害
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.ParryGuard.class) != null){
			dr += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
					.JianXianTalentFuncs.parryGuardAmount( this );
			//悟性属性 3：格挡天赋提升 1~1 点值（每层 +1）
			dr += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
					.JianXianTalentFuncs.insightParryBonus( this );
		}

		//词条挑战：防御力增幅（护甲减免 DR）
		//BUG修复：该词条此前只在 drMaxValue() 里加过，drRoll() 漏加，导致「防御力增幅」对实际减伤完全无效；
		//drMaxValue 的注释即声明它是 drRoll 的上限版本，两处公式必须一致，故此处补回。
		dr += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.defenseBonus();

		//强化石·战士方向A【不灭之盾】：持有盾牌时常驻防御加成（+0~1 / +1~2）
		dr += StoneDirectionFuncs.immortalShieldDrBonus( this );
		dr += GemEffects.topazDefBonus( this );

		//强化石·盗贼刺客【影塑之甲】：暗影映像命中时的防御增幅（护甲DR面板×10%~25%）
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.rogue.RogueStoneFuncs.shadowArmorDrBonus( this );

		//强化石·战士×狂战士【不朽骤雨】：愤怒期间的防御增幅（护甲DR面板×10%~20%）
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs.rageDefenseBonus( this );

		if (buff(HoldFast.class) != null){
			dr += buff(HoldFast.class).armorBonus();
		}

		//传奇天赋·扎根（原根系感知，2026-10-30）：原地不动累积的最大防御加成
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.rootedDrBonus( this );

		//大力士天赋：防守（扎稳下盘期间防御提高）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnchorBuff.class) != null){
			dr += buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnchorBuff.class).bonus;
		}

		//变怪物挑战·蟹·坚硬外壳：周期获得的防御加成（未变形/未获得=0）
		dr += MobTalentFuncs.crabShellDefense( this );

		//变怪物挑战·寄居蟹：最小/最大防御加成（被动最大防御 + 缩壳/强化外壳最小防御；掷点区间注入）
		dr += MobFormHooks.rollDrBonus( this );

		//骑士·护甲提升/不灭
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.drBonus(this);

		//神秘胶囊·灰色：只动"最高防御"——提升时掷 0~+N（下限不变、上限 +N）；
		//降低时把实际掷点钳制到新的防御上限（下限仍不变）。
		int capsuleDef = CapsuleStats.defenseMaxBonus();
		if (capsuleDef > 0){
			dr += Random.IntRange(0, capsuleDef);
		} else if (capsuleDef < 0){
			dr = Math.min(dr, drMaxValue());
		}

		//超级饰品·染煞之血：所有防御/伤害减免效果降低
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.installed(
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.class)){
			int lvl = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket
					.activeLevel(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.class);
			float keep = 1f - com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket
					.defenseReduction(lvl);
			dr = Math.max(0, Math.round(dr * keep));
		}

		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin.SubmissionDefense.reduce(this, dr);
	}

	/**
	 * 最大防御值（drRoll 的最大值版本：装备随机防御部分取上限，buff 部分一致）。
	 * 用于余震充能伤害等"以防御上限为基准"的结算。
	 */
	public int drMaxValue() {
		//蛇王·蜕皮：禁锢期间防御值为 0
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MoltPose.active( this )){
			return 0;
		}
		//机甲驾驶员·融合机甲：上限版本与 drRoll 同源（7 + 等级×0.3 为上限端）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.isMechaForm(this)){
			int adj = com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.drLevelAdj(this);
			int dr = com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.DR_BASE_MAX + adj;
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff pioneer =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff.class);
			if (pioneer != null){
				dr += pioneer.physBonus();
			}
			return Math.max(0, dr);
		}
		int dr = super.drRoll();

		if (belongings.armor() != null) {
			//刻印·铁皮（2026-10-20）：与 drRoll() 同源处理，护甲固定抵挡值不再计入上限
			if (!belongings.armor().hasGlyph(IronHide.class, this)
					&& !belongings.armor().knightPercentConverted()) {
				int armDr = belongings.armor().DRMax();
				if (STR() < belongings.armor().STRReq()){
					armDr -= 2*(belongings.armor().STRReq() - STR());
				}
				//传奇天赋：余震（受击后防御提升 50%，6 回合内线性衰减）
				if (Dungeon.hasLegendTalent(LegendTalent.AFTERSHOCK)){
					AftershockCharge aftershock = buff(AftershockCharge.class);
					if (aftershock != null && aftershock.defenseBonus() > 0f && armDr > 0){
						armDr = Math.round(armDr * (1f + aftershock.defenseBonus()));
					}
				}
				//骑士·护甲提升：盾牌破碎后护甲 DR ×1.08/1.13（上限版本同步）
				if (armDr > 0){
					armDr = Math.round(armDr * com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
							.brokenArmorMultiplier(this));
				}
				if (armDr > 0) dr += armDr;
			}
		}
		if (belongings.weapon() != null && !RingOfForce.fightingUnarmed(this))  {
			//词条挑战·格挡(71)：上限版本叠加词条格挡最大值（与 drRoll 的武器段公式保持同项同序）
			int wepDr = belongings.weapon().defenseFactor( this )
					+ com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.blockMax();
			int wepStrReq = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.effectiveSTRReq(this, (Weapon) belongings.weapon());
			if (STR() < wepStrReq){
				wepDr -= 2*(wepStrReq - STR());
			}
			if (wepDr > 0) dr += wepDr;
		}

		//词条挑战：防御力增幅
		dr += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.defenseBonus();

		//强化石·战士方向A【不灭之盾】：持有盾牌时常驻防御加成上限
		dr += StoneDirectionFuncs.immortalShieldDrMax( this );

		if (buff(HoldFast.class) != null){
			dr += buff(HoldFast.class).armorBonus();
		}

		//传奇天赋·扎根（原根系感知，2026-10-30）：原地不动累积的最大防御加成（上限版本同步）
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.rootedDrBonus( this );

		//大力士天赋：防守（扎稳下盘期间防御提高）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnchorBuff.class) != null){
			dr += buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnchorBuff.class).bonus;
		}

		//变怪物挑战·蟹·坚硬外壳：周期获得的防御加成（上限版本同步；未变形/未获得=0）
		dr += MobTalentFuncs.crabShellDefense( this );

		//变怪物挑战·寄居蟹：最大防御加成上限（被动 + 缩壳/强化外壳的较大者；上限版本同步）
		dr += MobFormHooks.maxDrBonus( this );

		//骑士·护甲提升/不灭（上限版本同步，不掷随机数）
		dr += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.drBonusMax(this);

		//神秘胶囊·灰色：防御上限 ±1（最低 0；不改变掷点下限）
		dr += CapsuleStats.defenseMaxBonus();

		return Math.max(0, dr);
	}

	@Override
	public int damageRoll() {
		KindOfWeapon wep = belongings.attackingWeapon();

		//多段攻击的「额外段」（suppressAttackProc=true：爪/成长之矛/银尖枪的后几段）：
		//武力之戒的武装加伤与空手替代、拳击手的空手被动，统一归为"攻击特效"——只在带特效的主段结算；
		//额外段一律按武器本体伤害（武器自身面板口径，含附魔强化与额外力量）结算。
		boolean extraSegment = suppressAttackProc;
		boolean unarmed = RingOfForce.fightingUnarmed( this );

		int dmg;
		boolean usedWeapon = !unarmed || (extraSegment && wep instanceof Weapon);
		if (usedWeapon) {
			dmg = wep.damageRoll( this );
		} else {
			dmg = RingOfForce.damageRoll( this );
			if (RingOfForce.unarmedGetsWeaponAugment( this )){
				dmg = ((Weapon)belongings.attackingWeapon()).augment.damageFactor( dmg );
			}
		}

		//钝化诅咒：按积累值降低本武器的普通攻击武器伤害（统一攻击力层之前）
		if (usedWeapon && wep instanceof Weapon
				&& ((Weapon) wep).enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting blunting =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blunting) ((Weapon) wep).enchantment;
			dmg = Math.max( 0, Math.round( dmg * blunting.damageMultiplier() ) );
		}

		//电磁枪（2026-11-02）：链伤害是魔法伤害，只取武器面板 + 50% 攻击力增幅——
		//武力之戒·武装 / 霸王血铠 / 形态与攻速乘区 / 骑士近战加伤仍不叠加。
		//AffixStats 内部已按 0.5 折算（含武器词条 + 护甲词条 + 奇妙魔弹）。
		//魔法侧的法术增幅 / 珠光护手 / 魔法戒指由 Char.damage 的魔法钩子另算。
		if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun){
			return Math.max(1, dmg + com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.attackBonus(wep));
		}

		//消耗型临时增益（物理强化"下 N 次攻击"）：不并入统一攻击力层——否则打开一次描述窗就会掉层；
		//仍按原口径在此减层，并作为 ephemeralFlat 传给本次结算。
		int ephemeralFlat = 0;
		PhysicalEmpower emp = buff(PhysicalEmpower.class);
		if (emp != null){
			ephemeralFlat = emp.dmgBoost;
			emp.left--;
			if (emp.left <= 0) {
				emp.detach();
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG, 0.75f, 1.2f);
		}

		//统一攻击力属性（玩家 2026-10-15 设定）：词条·攻击力增幅 / 投掷伤害加成、武力之戒·武装、
		//霸王血铠近战、拳击手空手被动、攻速充能、怪物形态百分比、鼠守卫·矛类专精——全部由 AttackPower 汇总，
		//数值口径与拆分前逐项一致（固定值 → 攻速充能步 → ×形态 → 乘区后固定值 → 钳制 ≥1）。
		int result = AttackPower.apply( dmg, this, wep,
				AttackPower.scopeOf( wep, unarmed ), !extraSegment, ephemeralFlat );

		//骑士近战专属加伤（仅主段，避免多段武器重复放大）
		if (!extraSegment){
			result += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.swordMasteryBonus(this, wep);
			result += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.shieldSpecialtyBonus(this, wep);
			result += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.maintenanceBonus(wep);
			//七进七出：仅近战攻击（文案明确「近战攻击」），投掷物不享受
			if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon){
				result = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.sevenDamage(this, result);
			}
		}

		//恶魔法师：近战攻击伤害 -15%（含法杖近战；投掷/弓不受影响）
		if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.isEvilMage( this )){
			result = Math.round( result * 0.85f );
		}
		result += GemEffects.rubyAtkBonus( this );
		if (GemEffects.hasUnarmedWhiteActive( this )) {
			result += GemEffects.whiteUnarmedDmgBonus( this );
		}
		return Math.max(1, result);
	}

	//damage rolls that come from the hero can have their RNG influenced by clover
	public static int heroDamageIntRange(int min, int max ){
		if (Random.Float() < ThirteenLeafClover.alterHeroDamageChance()){
			return ThirteenLeafClover.alterDamageRoll(min, max);
		} else {
			return Random.NormalIntRange(min, max);
		}
	}
	
	@Override
	public float speed() {

		float speed = super.speed();
		if (belongings.weapon() instanceof HomesteadGuardSword
				&& ((HomesteadGuardSword) belongings.weapon()).hasMoveSpeedBonus()) {
			speed *= com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.itemSpeedMultiplier(1.25f);
		}

		//超级饰品·音响：按游戏音量提升移速（音量 0 时无效果）；枷锁挑战（2026-11-03）下饰品移速封禁
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()){
			speed *= com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.itemSpeedMultiplier(
					com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBoombox.moveSpeedMultiplier() );
		}

		//急速戒指：枷锁挑战（2026-11-03）下戒指移速封禁
		speed *= com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.itemSpeedMultiplier(
				RingOfHaste.speedMultiplier(this) );
		//词条挑战：移速增幅
		speed *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.moveSpeedMultiplier();
		//变怪物挑战：形态移速乘区（蟹水中/蛇行/快速飞行等，脱战类由追踪器判定）；未变形零影响
		speed *= MobFormHooks.moveSpeedMultiplier( this );
		//宝可梦模式·寄居蟹吐泥减速
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MudSlowBuff.speedMultiplier( this );
		
		if (belongings.armor() != null) {
			speed = belongings.armor().speedFactor(this, speed);
		}
		
		Momentum momentum = buff(Momentum.class);
		if (momentum != null){
			((HeroSprite)sprite).sprint( momentum.freerunning() ? 1.5f : 1f );
			speed *= momentum.speedMultiplier();
		} else {
			((HeroSprite)sprite).sprint( 1f );
		}

		NaturesPower.naturesPowerTracker natStrength = buff(NaturesPower.naturesPowerTracker.class);
		if (natStrength != null){
			speed *= (2f + 0.25f*pointsInTalent(Talent.GROWING_POWER));
		}

		speed = AscensionChallenge.modifyHeroSpeed(speed);

		//骑士·无畏骑士：每损失 5% 生命 +5% 移速
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.fearlessSpeed(this);

		//剑仙·反击：完全格挡后短时间提移速
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.counterSpeedMultiplier( this );

		//剑仙·悟性：移速 +1%/层
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.insightSpeedMultiplier( this );

		//传奇天赋·亮剑：移速提升（×（1 + 50% + 10%×已损失距离））
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
				.moveSpeedMultiplier( this );

		//传奇天赋·巨人杀手：移速 +25%
		if (Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.GIANT_SLAYER)){
			speed *= 1.25f;
		}

		//无尽模式：循环时超过 300% 的永久削减乘区（初始 1，每次循环最多 ×0.8）
		speed *= Dungeon.endlessMovePenalty;

		//克苏鲁最终BOSS·速度税：未激活时原值返回，激活时恒为 1
		speed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuSpeedTax.modifySpeed( this, speed );

		//天堂制造时间自动加速：置于速度税之后，不受 BOSS 限速影响
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.timeAccelMultiplier( this );

		//观察者模式·超级AI·盗贼（2026-10-31）：移速 +50%（非本挑战恒为 1 倍）
		speed *= com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAISpeedMultiplier();

		//空手词条·鬼影步：闪避后 3 回合移速 +50% + 等级×2%
		speed *= com.shatteredpixel.shatteredpixeldungeon.items.affix.UnarmedAffixFuncs
				.ghostStepSpeedMultiplier(this);

		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.moveCap(this,speed);
		
	}

	@Override
	public boolean canSurpriseAttack(){
		KindOfWeapon w = belongings.attackingWeapon();
		if (!(w instanceof Weapon))             return true;
		if (RingOfForce.fightingUnarmed(this))  return true;
		if (STR() < com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
				.effectiveSTRReq(this, (Weapon) w))       return false;
		if (w instanceof Flail)                 return false;
		//小水晶盾牌十分笨重，无法用来偷袭
		if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield) return false;
		//巨型双刃斧十分笨重，无法用来偷袭
		if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe) return false;

		return super.canSurpriseAttack();
	}

	public boolean canAttack(Char enemy){
		if (enemy == null || pos == enemy.pos || !Actor.chars().contains(enemy)
				|| enemy.isUntargetable()) {
			return false;
		}

		//can always attack adjacent enemies
		if (Dungeon.level.adjacent(pos, enemy.pos)) {
			return true;
		}

		KindOfWeapon wep = Dungeon.hero.belongings.attackingWeapon();

		if (wep != null){
			//强化石·盗贼方向B【突刺】：投掷命中武装后，下次攻击距离 +1/+2
			return wep.canReach(this, enemy.pos, StoneDirectionFuncs.shadowStrikeReachBonus(this));
		} else if (buff(AscendedForm.AscendBuff.class) != null) {
			//传奇天赋·亮剑：攻击距离固定为 1，空手化身形态同样不能打 2 格以上
			if (Dungeon.hasLegendTalent(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BRIGHT_SWORD)){
				return false;
			}
			boolean[] passable = BArray.not(Dungeon.level.solid, null);
			for (Char ch : Actor.chars()) {
				if (ch != this) passable[ch.pos] = false;
			}

			PathFinder.buildDistanceMap(enemy.pos, passable, 3);

			return PathFinder.distance[pos] <= 3;
		} else {
			return false;
		}
	}
	
	public float attackDelay() {
		//传奇天赋：破碎时钟（首次对每个敌人的攻击不消耗回合）
		if (buff(CrackedClockBuff.class) != null && buff(CrackedClockBuff.class).consumeFreeAttack()){
			return 0;
		}

		//剑术大师：液蕴机敏（击破破绽的攻击不消耗回合）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.consumeFreeAttack()){
			return 0;
		}

		if (buff(Talent.LethalMomentumTracker.class) != null){
			buff(Talent.LethalMomentumTracker.class).detach();
			return 0;
		}

		//大力士天赋：极速/连打（概率本次攻击不消耗回合）
		if (buff(BlitzTracker.class) != null){
			buff(BlitzTracker.class).detach();
			return 0;
		}

		float delay = 1f;

		if (!RingOfForce.fightingUnarmed(this)) {
			
			delay = delay * belongings.attackingWeapon().delayFactor( this );
			
		} else {
			//Normally putting furor speed on unarmed attacks would be unnecessary
			//But there's going to be that one guy who gets a furor+force ring combo
			//This is for that one guy, you shall get your fists of fury!
			float speed = RingOfFuror.attackSpeedMultiplier(this);
			//词条挑战：攻速增幅（徒手/体术同样生效）
			speed *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.attackSpeedMultiplier();

			//ditto for furor + sword dance!
			if (buff(Scimitar.SwordDance.class) != null){
				speed += 0.6f;
			}

			//and augments + brawler's stance! My goodness, so many options now compared to 2014!
			if (RingOfForce.unarmedGetsWeaponAugment(this)){
				delay = ((Weapon)belongings.weapon).augment.delayFactor(delay);
			}

			delay = delay/speed;
		}

		//攻速末端链：形态/狂暴/专精/护甲/剑仙/无尽/盘古/困惑之眼/速度税/艺术家攻速锁
		return applyAttackDelayChain( this, delay );
	}

	/**
	 * 攻速末端统一链（Hero.attackDelay 与属性页攻速显示共用，保证显示与实际结算一致）。
	 * 输入为「基础攻击间隔」（已含武器 delayFactor / 徒手乘区），返回施加全部乘区与末端钳制后的最终间隔。
	 * 新增全局攻速钳制/强制延迟类机制时必须挂在此处（近战路径）与 MissileWeapon.castDelay（射击/投掷路径）两处。
	 */
	public static float applyAttackDelayChain( Hero hero, float delay ){
		//机关师专精攻速上限：入链值即「基础间隔」，末端按 300% 上限钳制（见 clampSubclassAttackSpeedCap）
		float baseDelay = delay;

		//变怪物挑战：形态攻速乘区（灵巧之蛇等）；delay ÷= 本值；未变形零影响
		delay /= MobFormHooks.attackSpeedMultiplier( hero );

		//亡灵术士：军团战意（骷髅死亡赐福每层 +10% 攻速）
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onLegionMightSpeed(hero, delay);

		//嗜血狂暴/终极狂暴：攻速翻倍
		if (com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.inAnyBerserk( hero )){
			delay *= 0.5f;
		}

		//狂暴战士（专精被动）：每损失 5% 生命 +3% 攻速
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.attackDelayMultiplier( hero, delay );

		//强化石·决斗家武器大师：液蕴机敏·攻速（饮用/投掷药水后攻速 +25%/+50%）
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.attackDelayMultiplier(hero, delay);

		//拳击手天赋：眼疾手快（空手/拳套攻击命中叠加攻速，每层 3/4/5%，至多 +100%）
		//攻速加成仅对空手/拳套类攻击生效（玩家 2026-10-10 裁决）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FastHandsSpeedTracker fastHands =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FastHandsSpeedTracker.class );
		if (fastHands != null && fastHands.stacks() > 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.isFistAttack( hero )){
			delay = delay / fastHands.speedMultiplier();
		}

		//空手道护甲：攻速加成（缩短攻击间隔）
		if (hero.belongings.armor() != null){
			delay = hero.belongings.armor().attackDelayFactor(hero, delay);
		}

		//风宝石Lv3落地疾速：+25%攻速
		delay /= com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs.windLandingSpeedMult( hero );

		//剑仙·反击：完全格挡后短时间提攻速（+X% 攻速 = 间隔 ÷ (1+X)）
		delay /= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.counterSpeedMultiplier( hero );

		//剑仙·悟性：攻速 +1%/层（间隔 ÷ 1.01）
		delay /= com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.insightSpeedMultiplier( hero );

		//传奇天赋·亮剑：攻速提升（间隔 ÷（1 + 25% + 10%×已损失距离））
		delay /= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
				.attackSpeedMultiplier( hero );

		//无尽模式：循环时攻速超过 300% 的永久削减乘区（初始 1，每次循环最多 ×1.25 间隔）
		delay *= Dungeon.endlessAtkPenalty;

		//剑仙·盘古重剑专精：本命主剑攻速锁定在「最快 1 回合一次 ~ 最慢 2 回合一次」
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.panguFixedDelay( hero, delay );

		//困惑之眼：攻速强制随机 40%~150%（覆盖以上全部加成；效果结束自动恢复）
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.forcedDelay( hero, delay );

		//克苏鲁最终BOSS·速度税：未激活时原值返回，激活时恒为 1
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuSpeedTax.modifyDelay( hero, delay );

		//天堂制造时间自动加速：置于速度税之后，不受 BOSS 限速影响
		float pucciAccel = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.timeAccelMultiplier( hero );
		if (pucciAccel > 1.001f){
			delay = Math.max( 0.05f, delay / pucciAccel );
		}

		//强化石·女猎手艺术家「4的艺术」：攻速固定为 1（溢出攻速按点数转化为大狙攻击力）
		delay = com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.artistFixedDelay( hero, delay );

		//机关师专精：攻速上限 300%（末端钳制）
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.attackCap(hero, clampSubclassAttackSpeedCap( hero, baseDelay, delay ));
	}

	/**
	 * 机关师专精攻速上限（2026-11-28 用户口径）：攻速不超过 300%，即最终间隔 ≥ 基础间隔 ÷ 3。
	 * 非建筑学博士/机甲驾驶员原值返回。近战走 {@link #applyAttackDelayChain}；
	 * 射击/投掷路径（MissileWeapon.castDelay）也要调用本方法，保持显示与实际一致。
	 */
	public static float clampSubclassAttackSpeedCap( Hero hero, float baseDelay, float delay ){
		if (hero == null
				|| (hero.subClass != HeroSubClass.ENGINEER_ARCHITECT
						&& hero.subClass != HeroSubClass.ENGINEER_MECHANIC)){
			return delay;
		}
		float minDelay = baseDelay / 3f;
		return delay < minDelay ? minDelay : delay;
	}

	@Override
	public void spend( float time ) {
		super.spend(time);
		//盾牌（2026-11-04 触发逻辑改造）：英雄回合结束统一结算——
		//本回合未造成近战攻击伤害 → 获得格挡（刷新为满值，持续到下回合开始，力量不达标不触发）。
		//判定后无论结果都复位标记，保证「每回合独立判定」。
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield.onHeroTurnEnd( this );
		dealtMeleeDamageThisTurn = false;
	}

	@Override
	public void spendConstant(float time) {
		super.spendConstant(time);
	}

	public void spendAndNextConstant(float time ) {
		busy();
		spendConstant( time );
		next();
	}
	
	public void spendAndNext( float time ) {
		if (com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.isFreePickup(this)) return;
		//悟心之拳·无为（2026-11-19）：每 3 次行动后，下一次行动 0 耗时；每场战斗最多 3 次
		if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoAction
				.consumeFreeAction( this )) {
			time = 0f;
		} else {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoAction
					.onActionSpent( this );
		}
		busy();
		spend( time );
		next();
	}
	
	/** 地牢对弈：由事件控制器按真实时间推动英雄时钟，不触发动作/输入。 */
	public void chessClockSpend( float time ) {
		spend( time );
	}

	@Override
	public boolean act() {

		//地牢之弈：英雄回合完全由 DungeonChessMode 接管（准备阶段冻结、战斗阶段按真实时间节流结算）。
		//总闸未开时恒为 false，原逻辑零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()) {
			return com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.heroAct( this );
		}

		//地牢对弈支线：战斗阶段由事件控制器接管英雄回合，按真实时间推动引擎时钟，
		//棋子因此能走原版 AI、寻路与攻击动画。
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
				== com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE) {
			return com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.heroAct( this );
		}

		//沙漠之鹰：弹幕命中回调丢失（精灵不可用/场景切换）导致回合一直没补结算时在这里兜底，
		//否则英雄永远 busy、玩家无法操作（判据见 DesertEagle.DEFER_TIMEOUT_MS）。
		if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle.finishStaleVolley( this )) {
			return false;
		}

		//奇变偶不变（饰品）：确保每场战斗的回合奇偶计数状态存在
		com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddEvenTracker.ensure(this);
		//空手专属词条：确保连续空手回合数状态存在
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UnarmedStreakTracker.ensure(this);
		//空手道具·法典：任何路径装上武器后自动销毁（兜底）
		com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.enforceUnarmed(this);
		GemEffects.ensureTrackers(this);

		//calls to dungeon.observe will also update hero's local FOV.
		fieldOfView = Dungeon.level.heroFOV;

		//12挑战「黑暗降临」：按层累计停留回合（900 预警 / 1000 触发，见 DarknessMode）。
		//Hero.act() 会在同一英雄回合先进入 ready 状态、再被输入唤醒执行动作；
		//两次回调不能重复计数，否则实际 500 回合就会被计成 1000 回合。
		if (!ready){
			com.shatteredpixel.shatteredpixeldungeon.DarknessMode.onHeroTurn();
		}

		//传奇天赋·扎根（原根系感知）：原地不动每回合最大防御 +1（跳过回合该回合 +2，上限 3+等级×0.35），移动清零
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRootedTurn( this );

		//骑士·盾牌精通：英雄回合开始撤销自动格挡（回合结束由 spendAndNext 重新开启）
		com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.onHeroTurnStart(this);

		if (buff(Endure.EndureTracker.class) != null){
			buff(Endure.EndureTracker.class).endEnduring();
		}

		//大力士天赋：回合开始（战斗先锋重算/灵巧闪避计数）
		//2026-10-21：改用 isClassOrMeta，令蜕变秘卷获得的跨职业天赋同样生效
		if (isClassOrMeta(HeroClass.STRONGMAN)){
			com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onHeroAct( this );
		}

		//亡灵术士天赋：回合开始（维嘉骸骨壁垒护盾 / 乌鸦视野被动）
		//2026-10-21：改用 isClassOrMeta，令蜕变秘卷获得的跨职业天赋同样生效
		if (isClassOrMeta(HeroClass.NECROMANCER)){
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onHeroAct( this );
		}

		//元素之石兜底自愈（玩家 2026-10-09 报：不装备时零充能，装备上又恢复）：
		//StoneRecharge 只在装备（activate）/点天赋时挂载；若因复活掉背包（resurrect → LostInventory，
		//拾回前 getItem 为 null）等路径在 act 中自毁 detach，捡回后无人重新挂载 →
		//不装备时永远零充能。这里每回合检查补挂（石头不在身上时 ensureRechargeTicker 内部直接跳过），
		//与 NecromancerTalentFuncs.onHeroAct 对黑暗法杖的同款兜底口径一致。
		com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone.ensureRechargeTicker( this );

		//变怪物挑战：形态追踪器兜底挂载（变形/读档/复活后缺失时补挂；非本挑战/未变形直接跳过）
		MobFormTracker.ensure( this );

		//剑仙：回合追踪器兜底挂载（净心/筑墙每回合检测战斗状态；未点相关天赋时内部直接跳过）
		com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.ensureTurnTracker( this );
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.ensurePassives( this );

		// 鬼灭之刃 / 真*死神镰刀 / 神龙之庵 / 幽默三连飞镖 每回合推进与武器丢失打断检查
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.checkInterruptOnWeaponLoss(this);
		if (belongings != null) {
			if (belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DemonSlayerBlade) {
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DemonSlayerBlade) belongings.weapon).onHeroAct(this);
			}
			if (belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe) {
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe) belongings.weapon).onHeroAct(this);
			}
			if (belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade) {
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade) belongings.weapon).onHeroAct(this);
			}
			if (belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart) {
				((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart) belongings.weapon).onHeroAct(this);
			}
			if (belongings.backpack != null) {
				for (Item bi : belongings.backpack) {
					if (bi instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade) {
						((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade) bi).onHeroAct(this);
					} else if (bi instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart) {
						((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HumorTripleDart) bi).onHeroAct(this);
					}
				}
			}
		}

		if (!ready) {
			//do a full observe (including fog update) if not resting.
			if (!resting || buff(MindVision.class) != null || buff(Awareness.class) != null) {
				Dungeon.observe();
			} else {
				//otherwise just directly re-calculate FOV
				Dungeon.level.updateFieldOfView(this, fieldOfView);
			}
		}
		
		checkVisibleMobs();
		BuffIndicator.refreshHero();
		BuffIndicator.refreshBoss();

		//传奇剑袋：漂浮剑被动（每玩家回合处理冷却/视觉刷新/战斗计数触发；未装备时内部直接跳过）。
		//放在 observe 之后，保证 FOV 为最新（战斗判定用视野内敌人）。
		com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag.onHeroTurn( this );

		//变怪物挑战彩蛋（2026-11-19）：史莱姆王歌词 / 机器人首次遭遇
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormEasterEggs.onHeroTurn( this );

		if (paralysed > 0 || GemBuffs.isInTornado(this)) {
			
			curAction = null;

			spendAndNext( TICK );
			return false;
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinFrenzy frenzy =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinFrenzy.class);
		if (frenzy != null && frenzy.active()) {
			curAction = null;
			Char forced = frenzy.opponent(this::canAttack);
			if (forced != null) attack(forced);
			spendAndNext(TICK);
			return false;
		}

		//原版恐惧 BUFF：玩家被恐惧时自动远离敌人、无法自主操作（2026-11-19）
		//放在麻痹之后：同时麻痹+恐惧时由麻痹优先生效，不移动。
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror.class ) != null) {
			curAction = null;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror.heroFleeTurn( this )) {
				return false;
			}
		}

		//统一狂暴（嗜血狂暴/终极狂暴）：完全接管英雄行动（禁用玩家操作，自动索敌）
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BerserkBuff.class ) != null){
			int drive = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BerserkBuff.driveTurn( this );
			if (drive == 0){
				//本轮已由狂暴逻辑原地处理，直接结束本回合
				return false;
			} else if (drive == 1){
				//已设置curAction，继续执行下方动作处理
			} else {
				//drive == 2：狂暴结束（buff已移除），恢复玩家控制，走正常流程。
				curAction = null;
			}
		//狂暴药剂：和天赋狂暴一样完全接管行动，按剩余回合数驱动
		} else if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.PotionBerserk.class ) != null){
			int drive = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.PotionBerserk.driveTurn( this );
			if (drive == 0){
				return false;
			} else if (drive == 1){
				//已设置curAction，继续执行下方动作处理
			} else {
				//drive == 2：药剂狂暴结束（buff已移除），恢复玩家控制。
				curAction = null;
			}
		}
		
		boolean actResult;

		//惊天大变（观察者防守）：AI 接管英雄的行动决策。
		//放行一次（加速自动，或玩家按了「下一回合」）→ AI 替英雄走这一回合。
		//没放行 → 把 resting 清掉，让下面的分支落到 ready()：英雄原地待命、时间不推进，
		//它就一直是最早的 Actor，别的角色轮不到，整个世界自然停住。这就是回合制的来源。
		//pick() 返回 null 时 curAction 保持 null，回落到原有的 resting / ready() 分支。
		//非该模式下 SpectatorMode.active 恒为 false，本段不执行，原逻辑零变化。
		if (curAction == null && com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.aiTurnReady()) {
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.consumeTurn();
				curAction = HeroAI.pick( this );
				//诊断：每个放行的回合打一行，直接看出 AI 到底拿到什么决策。
				//⚠️也要看 debugLog（2026-10-07 卡顿排查）：这行是**每回合**一行，是这个模式下
				//频率最高的一条同步落盘日志，不挂开关等于没静音。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugLog) {
					com.watabou.utils.DeviceCompat.log("Spectator", "AI turn pick="
							+ (curAction == null ? "null(rest)" : curAction.getClass().getSimpleName())
							+ " " + com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.debugState());
				}
			} else {
				resting = false;
			}
		}

		//拳击手天赋：专注（进行除攻击外的其他操作时层数清零）
		if (heroClass == HeroClass.STRONGMAN){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker focus =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker.class );
			if (focus != null && (curAction == null || !(curAction instanceof HeroAction.Attack))){
				focus.detach();
			}
		}

		if (curAction == null) {
			
			if (resting) {
				spendConstant( TIME_TO_REST );
				//大力士天赋：连续休息每回合结算（防守刷新、认真一拳蓄力）
				//2026-10-21：改用 isClassOrMeta，令蜕变秘卷获得的跨职业天赋同样生效
				if (isClassOrMeta(HeroClass.STRONGMAN)){
					com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onRest( this );
				}
				//传奇天赋：微型帐篷（长按休息每回合计数 +1）
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onHeroRestTurn( this );
				next();
			} else {
				ready();
			}

			//if we just loaded into a level and have a search buff, make sure to process them
			if(Actor.now() == 0){
				if (buff(Foresight.class) != null){
					search(false);
				} else if (buff(TalismanOfForesight.Foresight.class) != null){
					buff(TalismanOfForesight.Foresight.class).checkAwareness();
				}
			}
			
			actResult = false;
			
		} else {
			
			resting = false;
			
			ready = false;
			
			if (curAction instanceof HeroAction.Move) {
				actResult = actMove( (HeroAction.Move)curAction );
				
			} else if (curAction instanceof HeroAction.Interact) {
				actResult = actInteract( (HeroAction.Interact)curAction );
				
			} else if (curAction instanceof HeroAction.Buy) {
				actResult = actBuy( (HeroAction.Buy)curAction );
				
			}else if (curAction instanceof HeroAction.PickUp) {
				actResult = actPickUp( (HeroAction.PickUp)curAction );
				
			} else if (curAction instanceof HeroAction.OpenChest) {
				actResult = actOpenChest( (HeroAction.OpenChest)curAction );
				
			} else if (curAction instanceof HeroAction.Unlock) {
				actResult = actUnlock((HeroAction.Unlock) curAction);

			} else if (curAction instanceof HeroAction.Throw) {
				actResult = actThrow((HeroAction.Throw) curAction);

			} else if (curAction instanceof HeroAction.Mine) {
				actResult = actMine( (HeroAction.Mine)curAction );

			}else if (curAction instanceof HeroAction.LvlTransition) {
				actResult = actTransition( (HeroAction.LvlTransition)curAction );
				
			} else if (curAction instanceof HeroAction.Attack) {
				actResult = actAttack( (HeroAction.Attack)curAction );
				
			} else if (curAction instanceof HeroAction.Alchemy) {
				actResult = actAlchemy( (HeroAction.Alchemy)curAction );
				
			} else {
				actResult = false;
			}
		}
		
		return actResult;
	}
	
	/**
	 * 观察者模式AI：把背包里的一件道具扔到 dst（破障用：火焰药水烧木栅栏、冰冻药水灭永火）。
	 * 结算走 Item.aiThrow（同步、无动画），回合在这里过掉。
	 */
	private boolean actThrow( HeroAction.Throw throwAction ){
		Item item = throwAction.item;
		//药水这类 isEquipped() 恒为 false（Item.java 基类实现），只能问背包。
		//⚠️必须用 Bag.contains（会递归进子背包），不能用 backpack.items.contains（只看扁平表层）：
		//AI 找道具走 Belongings.getItem → backpack.iterator()，而 Bag.iterator() 是进子背包的，
		//种子被 Item.collect 自动收进天鹅绒小袋后就处于「getItem 找得到、items 里没有」的状态。
		//用扁平判断会误判「没带」→ 只 ready 不 spendAndNext → 不消耗回合 → AI 每回合重选同一发
		//投掷、永远投不出去（实测：规则1.2 种冰冠花之种，19+ 回合原地自旋，玩家按到怀疑人生）。
		//detachAll 也是递归进子背包的，所以放行后从袋里取出来扔没问题。
		if (item == null || belongings == null
				|| !belongings.backpack.contains( item )){
			//拒绝路径不消耗回合，一旦被选中就是死循环 —— 打一行日志，别让同类问题再隐身。
			com.watabou.utils.DeviceCompat.log("Spectator",
					"AIDIAG THROW-REFUSED item=" + (item == null ? "null" : item.name())
					+ " dst=" + throwAction.dst);
			ready();
			return false;
		}
		item.aiThrow( this, throwAction.dst );
		ready();
		spendAndNext( 1f );
		return false;
	}

	public void busy() {
		ready = false;
	}
	
	private void ready() {
		if (sprite != null && sprite.looping()) sprite.idle();
		curAction = null;
		damageInterrupt = true;
		waitOrPickup = false;
		ready = true;
		canSelfTrample = true;

		AttackIndicator.updateState();
		
		GameScene.ready();
		//check statistics to see if vault warned?
		//or just used shared prefs?
		if (Dungeon.level instanceof VaultLevel
				&& HP < HT*0.334f
				&& !Statistics.vaultInjureWarned
				&& SPDSettings.vaultInjureWarns() < 3){
			SPDSettings.vaultInjureWarns(SPDSettings.vaultInjureWarns()+1);
			Statistics.vaultInjureWarned = true;
			ShatteredPixelDungeon.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					String text = Messages.get(EscapeCrystal.class, "injure_warning_1");
					if (!Dungeon.level.locked) {
						text += "\n\n" + Messages.get(EscapeCrystal.class, "injure_warning_2");
					}
					text += "\n\n" + Messages.get(EscapeCrystal.class, "injure_warning_3");
					GameScene.show(new WndOptions(new ImpSprite(),
							Messages.titleCase(Messages.get(Imp.class, "name")),
							text,
							//recycling this one
							Messages.get(WelcomeScene.class, "controller_okay")){

						@Override
						protected void onSelect(int index) {
							super.onSelect(index);
						}

						@Override
						public void onBackPressed() {
							//do nothing, must close via button
						}
					});
				}
			});
		}
	}
	
	public void interrupt() {
		if (isAlive() && curAction != null &&
			((curAction instanceof HeroAction.Move && curAction.dst != pos) ||
			(curAction instanceof HeroAction.LvlTransition))) {
			lastAction = curAction;
		}
		curAction = null;
		GameScene.resetKeyHold();
		resting = false;
	}

	public void resume() {
		curAction = lastAction;
		lastAction = null;
		damageInterrupt = false;
		next();
	}

	private boolean canSelfTrample = false;
	public boolean canSelfTrample(){
		return canSelfTrample && !rooted && !flying &&
				//standing in high grass
				(Dungeon.level.map[pos] == Terrain.HIGH_GRASS ||
				//standing in furrowed grass and not huntress
				(heroClass != HeroClass.HUNTRESS && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS) ||
				//standing on a plant
				Dungeon.level.plants.get(pos) != null);
	}
	
	private boolean actMove( HeroAction.Move action ) {

		if (getCloser( action.dst )) {
			canSelfTrample = false;
			//剑仙「悟心剑决」：移动会打断「原地连续跳过回合」的累计
			if (isClassOrMeta(HeroClass.JIANXIAN)){
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.resetSkipTurns( this );
			}
			return true;

		//Hero moves in place if there is grass to trample
		} else if (pos == action.dst && canSelfTrample()){
			canSelfTrample = false;
			Dungeon.level.pressCell(pos);
			spendAndNext( 1 / speed() );
			return false;
		} else {
			//双重困难（2026-10-28 玩家口径「主 AI 可以控制镜像单位的行动或与其交换位置避免堵路」）：
			//本来这一步走不了。若挡路的正是镜像，就直接互换位置 —— 主 AI 继续朝目标走，镜像让开。
			//注意最后一个参数 = false：把"人"当作可通行，才能算出被镜像占住的那一格（堵路格）；
			//若传 true，寻路会绕开镜像，绕不过去就返回 -1，永远换不了位。
			int swapStep = Dungeon.findStep( this, action.dst, Dungeon.level.passable, fieldOfView, false );
			if (swapStep >= 0
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
							.swapWithHero( this, swapStep )) {
				canSelfTrample = false;
				//与正常移动同口径：剑仙「悟心剑决」的原地连跳累计被打断
				if (isClassOrMeta(HeroClass.JIANXIAN)){
					com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
							.resetSkipTurns( this );
				}
				//换位也要吃一次移动时间（getCloser 正常走一步会在里面 spend，
				//换位走的是我们自己写的 swapWithHero，不补 spend 就是白送一步）。
				spend( 1 / speed() );
				return true;
			}
			//观察者模式诊断：英雄选了 Move 却一步没走成，把原因记下来。
			HeroAI.diagMoveFailed( this, action.dst );
			//双重困难：请求镜像让路（走廊中段挡路时两者不相邻，换位用不上，
			//由镜像用自己的回合挪到旁边空位；见 SpectatorMirror.yieldStep）。
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.SpectatorMirror
					.requestYield( action.dst );
			//这里**只能** ready()，绝不能再 spendAndNext 去「替它过掉这一回合」——
			//英雄走完一段路（到达 action.dst）后 actMove 会被再调一次，此时 getCloser 第一行
			//`if (target == pos)` 直接返回 false，必然落到本分支。ready() 把 curAction 置空，
			//下一帧 act() 就落到 curAction==null 分支让时间停住、等玩家放行，这正是回合制的来源
			//（见 Hero.act 上方注释）。若改成 spendAndNext：curAction 不会被清，
			//同一个注定失败的 Move 会一回合接一回合重发 —— 实测刷出 1779 行 MOVE-FAIL、AI 原地不动。
			ready();
			return false;
		}
	}

	private boolean actInteract( HeroAction.Interact action ) {
		
		Char ch = action.ch;

		if (ch.isAlive() && ch.canInteract(this)) {
			
			ready();
			sprite.turnTo( pos, ch.pos );
			return ch.interact(this);
			
		} else {
			
			if ((fieldOfView[ch.pos] || Char.hasProp(ch, Property.OBJECT)) && getCloser( ch.pos )) {

				return true;

			} else {
				ready();
				return false;
			}
			
		}
	}
	
	private boolean actBuy( HeroAction.Buy action ) {
		int dst = action.dst;
		if (pos == dst) {

			ready();
			
			Heap heap = Dungeon.level.heaps.get( dst );
			if (heap != null && heap.type == Type.FOR_SALE && heap.size() == 1) {
				final Heap finalHeap = heap;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						//至暗领域商品：以灵魂碎片购买
						if (DarkShopkeeper.isRealmHeap( finalHeap.pos )){
							GameScene.show( new WndDarkRealmTradeItem( finalHeap ) );
						} else {
							GameScene.show( new WndTradeItem( finalHeap ) );
						}
					}
				});
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actAlchemy( HeroAction.Alchemy action ) {
		int dst = action.dst;
		if (Dungeon.level.distance(dst, pos) <= 1) {

			ready();

			if (action instanceof HeroAction.Recycling) {
				Level level = Dungeon.level;
				if (RecyclingStationTile.isCursed(level, dst)) {
					GLog.n(Messages.get(RecyclingStationTile.class, "cursed_blocked"));
					return false;
				}
				Game.runOnRenderThread(() -> {
					if (Dungeon.level == level && Dungeon.hero == this && ready && isAlive()
							&& level.distance(dst, pos) <= 1 && RecyclingStationTile.at(level, dst)
							&& !RecyclingStationTile.isCursed(level, dst)
							&& Game.scene() instanceof GameScene && !GameScene.showingWindow()) {
						GameScene.show(new WndRecycling(this, level, dst));
					}
				});
				return false;
			}
			
			AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
			if (kit != null && kit.isCursed()){
				GLog.w( Messages.get(AlchemistsToolkit.class, "cursed"));
				return false;
			}

			AlchemyScene.clearToolkit();
			ShatteredPixelDungeon.switchScene(AlchemyScene.class);
			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	//used to keep track if the wait/pickup action was used
	// so that the hero spends a turn even if the fail to pick up an item
	public boolean waitOrPickup = false;

	private boolean actPickUp( HeroAction.PickUp action ) {
		int dst = action.dst;
		if (pos == dst) {
			
			Heap heap = Dungeon.level.heaps.get( pos );
			if (heap != null) {
				Item item = heap.peek();
				//白银锻炉等机制会清空宝箱内容留下空 HEAP，peek() 返回 null，销毁空堆避免 NPE
				//装饰墓碑本来就是空堆（靠类型渲染），踩上去不能把它销毁
				if (item == null){
					if (heap.type != Type.TOMBSTONE) heap.destroy();
					//这里原本只清 curAction 就返回：ready 仍是 false、current 仍是英雄、没人再唤醒引擎，
					//踩上空堆（白银锻炉等会留空 HEAP）必冻死，只能等 5 秒看门狗强解（2026-11-02）。
					ready();
					return false;
				}
				if (item.doPickUp( this )) {
					heap.pickUp();

					//观察者模式（玩家口径「AI 的药水拾取时就被鉴定，AI 不用鉴定」）：
					//AI 不会主动用鉴定卷轴鉴定药水，所以拾取即鉴定，否则规则里的
					//「喝治疗药水」永远匹配不到 isKnown()，AI 捡一整局也一口喝不上。
					//口粮/投掷物同理（玩家 2026-10-08 补）：观察者 AI 的「扔低价值物品激发陷阱」
					//候选池要求 cursedKnown，而这两个类没有别的地方会置位它 —— 不补就永远凑不出可扔物。
					//必须在**背包里**找同类实例来标，不能标地上的那个 item：药水/卷轴是可叠加的，
					//doPickUp 走的背包合并会把地上的实例并进已有堆，那之后 identify() 只改它自己的字段，
					//标错实例等于没标。（非观察者模式恒为 false，本段一行不执行，原逻辑零变化。）
					if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
							&& (item instanceof Potion || item instanceof Scroll
								|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Food
								|| item instanceof MissileWeapon)) {
						Item inBag = belongings.getItem( item.getClass() );
						if (inBag != null) inBag.identify( false );
					}

					//TODO this statement is getting silly, might be better to handle this as a propery of items
					if (item instanceof Dewdrop
							|| (item instanceof DwarfToken && Imp.Quest.mirrorUsed)
							|| item instanceof TimekeepersHourglass.sandBag
							|| item instanceof DriedRose.Petal
							|| item instanceof Key
							|| item instanceof Guidebook
							|| (item instanceof MissileWeapon && !MissileWeapon.UpgradedSetTracker.pickupValid(this, (MissileWeapon) item))) {
						//Do Nothing
					} else if (item instanceof DarkGold) {
						DarkGold existing = belongings.getItem(DarkGold.class);
						if (existing != null){
							if (existing.quantity() >= 40) {
								GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							} else {
								GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
							}
						}
					} else {

						boolean important = item.unique && item.isIdentified() &&
								(item instanceof Scroll || item instanceof Potion);
						if (important) {
							GLog.p( Messages.capitalize(Messages.get(this, "you_now_have", item.name())) );
						} else {
							GLog.i( Messages.capitalize(Messages.get(this, "you_now_have", item.name())) );
						}
					}
					
					curAction = null;
				} else {

					if (waitOrPickup) {
						spendAndNextConstant(TIME_TO_REST);
					}

					//allow the hero to move between levels even if they can't collect the item
					if (Dungeon.level.getTransition(pos) != null){
						throwItems();
					} else {
						heap.sprite.drop();
					}

					if (item instanceof Dewdrop
							|| item instanceof TimekeepersHourglass.sandBag
							|| item instanceof DriedRose.Petal
							|| item instanceof Key) {
						//Do Nothing
					} else {
						GLog.newLine();
						GLog.n(Messages.capitalize(Messages.get(this, "you_cant_have", item.name())));
					}

					ready();
				}
			} else {
				ready();
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}
	
	private boolean actOpenChest( HeroAction.OpenChest action ) {
		int dst = action.dst;
		if (Dungeon.level.adjacent( pos, dst ) || pos == dst) {
			path = null;
			
			Heap heap = Dungeon.level.heaps.get( dst );
			//装饰墓碑（次级BOSS房）不可互动：不消耗回合、不播开箱动画
			if (heap != null && (heap.type != Type.HEAP && heap.type != Type.FOR_SALE
					&& heap.type != Type.TOMBSTONE)) {

				//钥匙按 depth 记账，与 branch 无关：支线/分支层（如战火支线 branch 3~6，depth 归一到19）
				//会正常刷出同层锁箱+钥匙，必须允许开箱。原版硬编码「branch != 0 一律无钥匙」在本 mod
				//支线里会让玩家拿到钥匙也打不开宝箱；与 2026-10-10 门口开门修复口径保持一致，删除 branch 拦截。
				boolean noKey = false;
				//钻石镰刀「点石成金」生成的宝箱无需钥匙
				if (heap.type == Type.LOCKED_CHEST && !heap.keylessChest){
					noKey = Notes.keyCount(new GoldenKey(Dungeon.depth)) < 1;
				} else if (heap.type == Type.CRYSTAL_CHEST && !heap.keylessChest){
					noKey = Notes.keyCount(new CrystalKey(Dungeon.depth)) < 1;
				}

				if (noKey){

						GLog.w( Messages.get(this, "locked_chest") );
						ready();
						return false;

				}

				//带锁房间门未打开时禁止开箱：必须在起手动画前拦截，
				//否则动画完成回调会先扣钥匙、再被 Heap.open 拒绝（钥匙被白扣、箱子没开）
				if (Dungeon.level.isInUnopenedLockedRoom( heap.pos )){
					GLog.w( Messages.get(Level.class, "locked_room_open") );
					ready();
					return false;
				}
				
				switch (heap.type) {
				case TOMB:
					Sample.INSTANCE.play( Assets.Sounds.TOMB );
					PixelScene.shake( 1, 0.5f );
					break;
				case DIRT_MOUND:
					//钻地临时土堆：螃蟹/寄居蟹自身技能生成，不可挖掘
					if (heap.dirtMoundBurrow){
						ready();
						return false;
					}
					//土堆装饰：无铁铲只提示、不消耗回合也不播放挖掘动画（有铲才起手）
					if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.hasShovel( this )){
						GLog.w( Messages.get( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.class, "need_shovel" ) );
						ready();
						return false;
					}
					GLog.p( Messages.get( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.class, "dig_start" ) );
					Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
					break;
				case SKELETON:
				case REMAINS:
					break;
				default:
					Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
				}
				
				sprite.operate( dst );
				
			} else {
				ready();
			}

			return false;

		} else if (getCloser( dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}
	
	private boolean actUnlock( HeroAction.Unlock action ) {
		int doorCell = action.dst;
		if (Dungeon.level.adjacent( pos, doorCell )) {
			path = null;
			
			boolean hasKey = false;
			int door = Dungeon.level.map[doorCell];
			
			if (door == Terrain.LOCKED_DOOR
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper.isRealmGate(doorCell)) {
				//至暗领域付费门：无需铁钥匙，进入后由 onOperateComplete 结算灵魂碎片
				hasKey = true;

			} else if (door == Terrain.LOCKED_DOOR
					&& Dungeon.level.blackLockedDoors.contains( doorCell )
					&& Notes.keyCount(new BlackKey(Dungeon.depth)) > 0) {
				//次级BOSS库房黑锁门：仅黑钥匙可开
				hasKey = true;

			} else if (door == Terrain.LOCKED_DOOR
					&& !Dungeon.level.blackLockedDoors.contains( doorCell )
					&& Notes.keyCount(new IronKey(Dungeon.depth)) > 0) {

				hasKey = true;

			} else if (door == Terrain.HERO_LKD_DR){

				if (belongings.getItem(SkeletonKey.class) != null
						&& !belongings.getItem(SkeletonKey.class).cursed){
					GLog.i(Messages.get(SkeletonKey.class, "locked_with_key"));
					ready();
					return false;
				} else {
					hasKey = true;
				}
				
			} else if (door == Terrain.CRYSTAL_DOOR
					&& Notes.keyCount(new CrystalKey(Dungeon.depth)) > 0) {

				hasKey = true;

			} else if (door == Terrain.LOCKED_EXIT
					&& Notes.keyCount(new WornKey(Dungeon.depth)) > 0) {

				hasKey = true;
				
			}
			
			if (hasKey) {
				
				sprite.operate( doorCell );
				
				Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
				
			} else {
				GLog.w( Messages.get(this, "locked_door") );
				ready();
			}

			return false;

		} else if (getCloser( doorCell )) {

			return true;

		} else {
			ready();
			return false;
		}
	}

	private boolean actMine(HeroAction.Mine action){
		if (Dungeon.level.adjacent(pos, action.dst)){
			path = null;
			if ((Dungeon.level.map[action.dst] == Terrain.WALL
					|| Dungeon.level.map[action.dst] == Terrain.WALL_DECO
					|| Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL
					|| Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER)
				&& Dungeon.level.insideMap(action.dst)){
				sprite.attack(action.dst, new Callback() {
					@Override
					public void call() {

						boolean crystalAdjacent = false;
						for (int i : PathFinder.NEIGHBOURS8) {
							if (Dungeon.level.map[action.dst + i] == Terrain.MINE_CRYSTAL){
								crystalAdjacent = true;
								break;
							}
						}

						//1 hunger spent total
						if (Dungeon.level.map[action.dst] == Terrain.WALL_DECO){
							DarkGold gold = new DarkGold();
							if (gold.doPickUp( Dungeon.hero )) {
								DarkGold existing = Dungeon.hero.belongings.getItem(DarkGold.class);
								if (existing != null && existing.quantity()%5 == 0){
									if (existing.quantity() >= 40) {
										GLog.p(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
									} else {
										GLog.i(Messages.get(DarkGold.class, "you_now_have", existing.quantity()));
									}
								}
								spend(-Actor.TICK); //picking up the gold doesn't spend a turn here
							} else {
								Dungeon.level.drop( gold, pos ).sprite.drop();
							}
							PixelScene.shake(0.5f, 0.5f);
							CellEmitter.center( action.dst ).burst( Speck.factory( Speck.STAR ), 7 );
							Sample.INSTANCE.play( Assets.Sounds.EVOKE );
							Level.set( action.dst, Terrain.EMPTY_DECO );

							//mining gold doesn't break crystals
							crystalAdjacent = false;

						//4 hunger spent total
						} else if (Dungeon.level.map[action.dst] == Terrain.WALL){
							buff(Hunger.class).affectHunger(-3);
							PixelScene.shake(0.5f, 0.5f);
							CellEmitter.get( action.dst ).burst( Speck.factory( Speck.ROCK ), 2 );
							Sample.INSTANCE.play( Assets.Sounds.MINE );
							Level.set( action.dst, Terrain.EMPTY_DECO );

						//1 hunger spent total
						} else if (Dungeon.level.map[action.dst] == Terrain.MINE_CRYSTAL){
							Splash.at(action.dst, 0xFFFFFF, 5);
							Sample.INSTANCE.play( Assets.Sounds.SHATTER );
							Level.set( action.dst, Terrain.EMPTY );

						//1 hunger spent total
						} else if (Dungeon.level.map[action.dst] == Terrain.MINE_BOULDER){
							Splash.at(action.dst, 0x555555, 5);
							Sample.INSTANCE.play( Assets.Sounds.MINE, 0.6f );
							Level.set( action.dst, Terrain.EMPTY_DECO );
						}

						for (int i : PathFinder.NEIGHBOURS9) {
							Dungeon.level.discoverable[action.dst + i] = true;
						}
						for (int i : PathFinder.NEIGHBOURS9) {
							GameScene.updateMap( action.dst+i );
						}

						if (crystalAdjacent){
							sprite.parent.add(new Delayer(0.2f){
								@Override
								protected void onComplete() {
									boolean broke = false;
									for (int i : PathFinder.NEIGHBOURS8) {
										if (Dungeon.level.map[action.dst+i] == Terrain.MINE_CRYSTAL){
											Splash.at(action.dst+i, 0xFFFFFF, 5);
											Level.set( action.dst+i, Terrain.EMPTY );
											broke = true;
										}
									}
									if (broke){
										Sample.INSTANCE.play( Assets.Sounds.SHATTER );
									}

									for (int i : PathFinder.NEIGHBOURS9) {
										GameScene.updateMap( action.dst+i );
									}
									spendAndNext(TICK);
									ready();
								}
							});
						} else {
							spendAndNext(TICK);
							ready();
						}

						Dungeon.observe();
					}
				});
			} else {
				ready();
			}
			return false;
		} else if (getCloser( action.dst )) {

			return true;

		} else {
			ready();
			return false;
		}
	}
	
	private boolean actTransition(HeroAction.LvlTransition action ) {
		int stairs = action.dst;
		LevelTransition transition = Dungeon.level.getTransition(stairs);

		if (rooted) {
			PixelScene.shake(1, 1f);
			ready();
			return false;

		} else if (!Dungeon.level.locked && transition != null && transition.inside(pos)) {

			if (Dungeon.level.activateTransition(this, transition)){
				curAction = null;
			} else {
				ready();
			}

			return false;

		} else if (getCloser( stairs )) {

			return true;

		} else {
			ready();
			return false;
		}
	}
	
	private boolean actAttack( HeroAction.Attack action ) {

		attackTarget = action.target;

		if (isCharmedBy(attackTarget)){
			GLog.w( Messages.get(Charm.class, "cant_attack"));
			//狂暴接管期间玩家无法操作：此处只 ready()（等待输入）会让英雄永远停摆 → 整局卡死
			//（2026-10-15 玩家报：狂暴 + 被魅惑，自动索敌选中魅惑施行者即触发；与 BUG 066「死区3」同源）。
			//此时改为正常过掉本回合；狂暴驱动已保证不再选中魅惑施行者
			//（findNearestEnemy / findReachableEnemy / driveUltimate 均已跳过 isCharmedBy 目标）。
			//观察者模式（2026-10-28 玩家报「AI 被魅惑后时间停止了」）：
			//本模式下英雄由 AI 驱动，只 ready() 等于把世界时间冻住（不消耗回合 → 英雄永远是最早 actor）。
			//与狂暴分支同一处理：清掉当前动作、正常过掉这一回合；HeroAI 侧已同步跳过魅惑施行者，
			//保证下一回合不会再选中它（见 HeroAI.nearestFoe / spectatorPickFoe / weakestAdjacentFoe）。
			if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
					|| buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BerserkBuff.class ) != null
					|| buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.PotionBerserk.class ) != null){
				curAction = null;
				attackTarget = null;
				spendAndNext( TICK );
				return false;
			}
			ready();
			return false;
		}

		if (attackTarget.isAlive() && canAttack(attackTarget) && attackTarget.invisible == 0) {

			if (heroClass != HeroClass.DUELIST
					&& hasTalent(Talent.AGGRESSIVE_BARRIER)
					&& buff(Talent.AggressiveBarrierCooldown.class) == null
					&& (HP / (float)HT) <= 0.5f){
				int shieldAmt = 1 + 2*pointsInTalent(Talent.AGGRESSIVE_BARRIER);
				//飘字显示实际生效值（含治疗护盾词条增幅）
				Barrier aggroBarrier = Buff.affect(this, Barrier.class);
				aggroBarrier.setShield(shieldAmt);
				sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(aggroBarrier.shielding()), FloatingText.SHIELDING);
				Buff.affect(this, Talent.AggressiveBarrierCooldown.class, 50f);

			}
			//剑仙：装备君王之剑且目标距离 >1 → 剑飞出攻击（按投掷口径结算，伤害按距离衰减）
			//复用 shoot(...) 保证走完整命中链路（命中判定 / 暴击 / 词条 / 攻击特效），
			//视觉上是剑自己飞出去，本体只做抬手指引（zap 动画）。
			KindOfWeapon jxWep = belongings != null ? belongings.attackingWeapon() : null;
			//2026-10-25：怪物挑战激活时剑仙「御剑」被动失效——不进入飞剑远程分支，按普通近战结算
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
					&& jxWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword
					&& !Dungeon.level.adjacent( pos, attackTarget.pos )) {

				final Char jxTarget = attackTarget;
				final com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword jxSword =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword) jxWep;
				final float jxMult = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword
						.distanceFalloff( Dungeon.level.distance( pos, jxTarget.pos ) );
				//回合耗时快照：回调里用，避免异步期间被其他计时改动
				final float jxDelay = attackDelay();

				attackTarget = null;
				//飞剑为「点一下打一下」：必须清掉 curAction。近战收尾在 onAttackComplete 里
				//有 curAction=null，本分支不走那条路；不清则 curAction 仍是 Attack，
				//下回合 act() 再次进入本分支 → 每回合自动重发 = 无限发射飞剑（2026-10-25 实机复现）。
				curAction = null;

				//本体不挥剑：抬手指引 + 飞剑出手
				if (sprite != null) sprite.zap( jxTarget.pos );
				jxSword.playAttackSound();

				//2026-10-25 二次加固：伤害与回合结算**同步**完成，飞行只当演出。
				//旧版把 shoot + spendAndNext 挂在「飞剑抵达」回调里（场景组每帧推进）。
				//那个回调一旦丢失（场景组被销毁/不再更新、换层、目标死亡瞬间的场景重建），
				//英雄就停在 busy() 且 Actor.current 仍指着英雄 → processing() 恒真 →
				//渲染线程再也不唤醒 actor 线程 → 左下角 BusyIndicator 永远转圈、整局冻结。
				//同步结算后没有任何游戏逻辑依赖动画，最坏结果只是少一段特效。
				if (jxTarget.isAlive()){
					shoot( jxTarget, jxSword, jxMult, 0f, 1f );
				}
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.playSwordAttackFx( this, jxSword, jxTarget );
				spendAndNext( jxDelay );

				return false;
			}

			//大白鲨锯齿匕首·鲨鱼突袭：潜伏期间攻击远处目标 → 瞬移到目标相邻水格 + 必中 + 追加伤害
			KindOfWeapon rushWep = belongings != null ? belongings.attackingWeapon() : null;
			if (rushWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger
					&& buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger.SharkAmbush.class) != null
					&& !Dungeon.level.adjacent(pos, attackTarget.pos)) {
				final Char rushTarget = attackTarget;
				attackTarget = null;
				curAction = null;
				boolean rushed = ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger) rushWep)
						.sharkRush(this, rushTarget);
				if (!rushed) {
					spendAndNext(1f);
				}
				return false;
			}

			//武器挥击音（长鞭等有专属挥击音的武器）：在挥砍动画发起瞬间播放
			KindOfWeapon atkWep = belongings != null ? belongings.attackingWeapon() : null;
			if (atkWep != null){
				atkWep.playAttackSound();
			}

			//attack target cleared on onAttackComplete
			//【2026-10-08 加固】照抄 BUG 062 怪物侧做法：用**显式回调**收尾，不再依赖
			//`anim == attack` 这个"动画完成事件"本身。观察者模式下实测该事件有概率丢
			//（动画被别的动作覆盖 / idle() 打断 / 残留 animCallback 劫持，见 BUG 066 死区1），
			//一丢英雄就停在 curAction=Attack && ready=false，整局冻结到 8 秒兜底才解开
			//（玩家报「出现灵壤守卫时有极大概率触发」）。
			//带回调后：只要攻击动画的完成回调跑起来，结算就一定收尾；且即便攻击动画被
			//某个**无回调**动画替换（play 覆盖），替换动画播完时也会走这里的回调。
			//骑士·冲锋（2026-10-30 玩家口径）：先把冲刺演出播完再挥击，不再「先砍一刀后瞬移」。
			//startChargeDash 返回 true = 本回合由它接管：普通攻击动画不在这里播，
			//抵达后由回调发起攻击动画（收尾仍走 onAttackComplete，与原逻辑完全一致）。
			final Char chargeFoe = attackTarget;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.startChargeDash(this, chargeFoe, new Callback() {
						@Override
						public void call() {
							if (chargeFoe == null || !chargeFoe.isAlive()) {
								//滑行途中目标没了：不空挥，正常过掉本回合
								attackTarget = null;
								spendAndNext(1f);
								return;
							}
							sprite.attack(chargeFoe.pos, new Callback() {
								@Override
								public void call() {
									if (sprite != null) sprite.idle();
									onAttackComplete();
								}
							});
						}
					})) {
				return false;
			}

			sprite.attack( attackTarget.pos, new Callback() {
				@Override
				public void call() {
					if (sprite != null) sprite.idle();
					onAttackComplete();
				}
			});

			return false;

		} else {

			if (fieldOfView[attackTarget.pos] && getCloser( attackTarget.pos )) {

				attackTarget = null;
				return true;

			} else {
				//观察者模式诊断：敌人看得见却追不上去（同样是「AI 原地不动」的成因，只是发生在攻击动作里）
				HeroAI.diagMoveFailed( this, attackTarget.pos );
				ready();
				attackTarget = null;
				return false;
			}

		}
	}

	public Char attackTarget(){
		return attackTarget;
	}
	
	public void rest( boolean fullRest ) {
		//余震改版后不再需要"跳过回合提前释放"：受击蓄力由 AftershockCharge.act() 下回合自动释放
		//剑仙「格挡」：单次跳过回合即进入格挡姿态（本回合额外格挡 1~5 / 2~6 点伤害）
		//剑仙「悟心剑决」：连续跳过回合累计，达标后回血并获得经验
		if (isClassOrMeta(HeroClass.JIANXIAN) && !fullRest){
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.enterParryGuard( this );
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onRestTurn( this );
		}
		spendAndNextConstant( TIME_TO_REST );
		if (hasTalent(Talent.HOLD_FAST)){
			if (heroClass != HeroClass.WARRIOR || buff(BrokenSeal.WarriorShield.class) != null) {
				Buff.affect(this, HoldFast.class).pos = pos;
			}
		}

		//大力士天赋：防守（等待/休息时扎稳下盘）
		//2026-10-21：改用 isClassOrMeta，令蜕变秘卷获得的跨职业天赋同样生效
		if (isClassOrMeta(HeroClass.STRONGMAN)){
			com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onRest( this );
		}

		//传奇天赋：微型帐篷（跳过/休息 1 回合计数 +1）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onHeroRestTurn( this );

		//时间领主「死亡倒计时」：跳过回合可延迟 3 回合
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCountdown.onHeroWait( this );
		//死亡倒计时挑战·每层倒计时：同样跳过回合 +3（不超过 470）
		com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff.onHeroWait( this );

		if (!fullRest) {
			//传奇天赋·扎根：主动跳过回合该回合改 +2（取代回合开始的 +1）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRootedSkipTurn( this );
			//法典：空即是无——战斗中主动跳过回合（内部自判战斗/法典/次数）
			com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.onHeroWait( this );
			if (sprite != null) {
				sprite.showStatus(CharSprite.DEFAULT, Messages.get(this, "wait"));
			}
		}
		resting = fullRest;
	}
	
	@Override
	public int attackProc( final Char enemy, int damage ) {
		//场景物品（冰块 / 监狱守卫等 Property.BUILDING 单位）：不触发任何攻击特效/物品钩子（2026-11-03）。
		//Char.attack 已跳过本方法；这里兜底直接调用方（骑士横斩侧击 / 震波等）避免绕过门控。
		if (enemy != null && Char.hasProp( enemy, Char.Property.BUILDING )) return damage;
		damage = super.attackProc( enemy, damage );

		//强化石·脱战判定：英雄命中敌人即视为战斗事件
		if (enemy != null && enemy.alignment == Alignment.ENEMY){
			//点穴宝典（饰品）：每场战斗首次命中 → 目标麻痹 1+等级 回合（BOSS/小BOSS免疫）
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DianXueTracker.tryTrigger(this, enemy);
			StoneDirectionFuncs.markCombat();
			//魔法板甲：同源战斗事件（命中敌人）
			com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
					.onHeroCombatEvent( this );
			//克苏鲁系护甲：同源战斗事件（命中敌人）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
					.onHeroCombatEvent( this );
			//黑暗骑士之甲：同源战斗事件（命中敌人）
			com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor
					.onHeroCombatEvent( this );
			//拟态怪：同源事件（装备伪装武器的“攻击三次”计数）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MimicDoppelCombatTracker
					.onHeroAttackLanded( this );
			//变怪物挑战：同源战斗事件（脱战追踪器）
			MobFormTracker.markCombatEvent( this );
			//僵尸之甲/不死之甲：同源战斗事件（造成攻击伤害；用户口径含命中造成伤害）
			if (damage > 0) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ZombieLineTracker
						.onHeroCombatEvent( this );
			}

			//剑仙「武器精通」：装备近战武器命中累计，满 30 次自动鉴定背包中一件近战武器
			//用 isClassOrMeta：蜕变秘卷跨职业拿到该天赋时，鉴定计数同样要累计
			if (isClassOrMeta(HeroClass.JIANXIAN)
					&& belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon) {
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.onMeleeHitForMastery( this );
			}

			//剑仙：攻击属于主动行为 → 悟心剑决的连续跳回合计数清零；造成伤害 → 净心脱战计数清零
			if (isClassOrMeta(HeroClass.JIANXIAN)){
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.resetSkipTurns( this );
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.resetCalmTurns( this );
			}
		}

		KindOfWeapon wep;
		if (RingOfForce.fightingUnarmed(this) && !RingOfForce.unarmedGetsWeaponEnchantment(this)){
			wep = null;
		} else {
			wep = belongings.attackingWeapon();
		}

		damage = Talent.onAttackProc( this, enemy, damage );

		//狂暴战士·血怒（近战攻击特效）：攻击力加成平加 + 命中同一敌人累计（第 6 次触发易伤）
		damage += com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.attackBonus( this );
		com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.onMeleeHit( this, enemy );

		//机关师·挖掘打击：挖掘后的下一次/下两次攻击加伤
		if (enemy != null && enemy.alignment == Alignment.ENEMY && isClassOrMeta(HeroClass.ENGINEER)) {
			damage += com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.onMeleeDamage( this );
			//机关师·协同攻击：近战/投掷命中带标记的敌人时消耗标记，追加魔法伤害
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs
					.onHeroHit( this, enemy, damage );
		}

		if (wep != null) {
			damage = wep.proc( this, enemy, damage );

			//传奇天赋：羊刀（连打变体）——每命中 4 次，下次攻击命中附带 2 次攻击特效（再执行一次武器 proc）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.ComboStrikeBuff combo =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.ComboStrikeBuff.class);
			if (combo != null && combo.isGoatBlade() && combo.pendingDoubleProc && enemy != null && enemy.isAlive()){
				combo.pendingDoubleProc = false;
				damage = wep.proc( this, enemy, damage );
				if (wep instanceof Lyre) ((Lyre) wep).queueAdditionalProc(this);
				//羊刀为纯变体（效果替换连打）：额外攻击特效不再叠加连打的同一目标命中计数
				//沙漠之鹰（2026-11-02）：羊刀额外攻击特效 → 额外 2 颗子弹
				//（上面 proc 内已按“第 2 次 proc”排 1 颗，这里再补 1 颗；两者间隔 0.4s）
				if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle){
					((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle) wep)
							.goatDoubleProc(this, enemy);
				}
				GLog.p("羊刀：本次攻击附带 2 次攻击特效");
				//狂暴战士·血怒：羊刀触发命中的那一次，血怒计数器额外 +1
				com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.onGoatBladeTrigger( this, enemy );
				//2026-10-16：羊刀（附伤/额外攻击特效）不再计入「矮人武僧·格挡+2」的命中计数——
				//该计数只统计真实近战命中（附伤不触发，见 monkCountMeleeHit）。
			}
		} else {

			if (buff(BodyForm.BodyFormBuff.class) != null && buff(BodyForm.BodyFormBuff.class).enchant() != null){
				damage = buff(BodyForm.BodyFormBuff.class).enchant().proc(new WornShortsword(), this, enemy, damage);
			}
			if (enemy.isAlive() && buff(HolyWeapon.HolyWepBuff.class) != null) {
				int dmg = subClass == HeroSubClass.PALADIN ? 6 : 2;
				enemy.damage(Math.round(dmg * Weapon.Enchantment.genericProcChanceMultiplier(this)), HolyWeapon.INSTANCE);
			}
			if (enemy.isAlive() && buff(Smite.SmiteTracker.class) != null) {
				enemy.damage(Smite.bonusDmg(this, enemy), Smite.INSTANCE);
			}
		}
		
		switch (subClass) {
		case SNIPER:
			//spawnedForEffect：仅为触发效果而存在的投掷副本（如海神三叉戟/铁三叉戟/灵矛的 Thrown），
			//属近战武器的临时投掷，不算投掷武器，不参与「联动升级」的狙击标记（否则可用 T5 近战武器等级刷出巨额狙击伤害）
			if (wep instanceof MissileWeapon && !(wep instanceof SpiritBow.SpiritArrow)
					&& !((MissileWeapon) wep).spawnedForEffect && enemy != this) {
				Actor.add(new Actor() {
					
					{
						actPriority = VFX_PRIO;
					}
					
					@Override
					protected boolean act() {
						if (enemy.isAlive()) {
							if (hasTalent(Talent.SHARED_UPGRADES)
										//艺术家「大狙」有独立的按距离增伤体系，联动升级的伤害加成不再叠入其伤害基值
										&& !com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist(Hero.this)){
								int levelBonus = Math.min( 2*pointsInTalent(Talent.SHARED_UPGRADES), wep.buffedLvl() );
								// bonus dmg is 16.67% x weapon level, max of 2/4/6
								float bonusDmg = levelBonus/6f;
								float duration = SnipersMark.DURATION + levelBonus;
								SnipersMark mark = Buff.affect(Hero.this, SnipersMark.class);
								mark.refresh(duration).set(enemy.id(), bonusDmg, duration);
							} else {
								SnipersMark mark = Buff.affect(Hero.this, SnipersMark.class);
								mark.refresh(SnipersMark.DURATION).set(enemy.id(), 0);
							}
						}
						Actor.remove(this);
						return true;
					}
				});
			}
			break;
		default:
		}
		
		//变怪物挑战：新怪物攻击命中天赋（监狱守卫·致残打击/锁链鞭打；寄居蟹·进食狂暴）
		damage = MobTalentFuncs.onHeroAttackProcMobForm( this, enemy, damage );

		//变怪物挑战：近战命中天赋（细菌毒素/毒牙/毒素注入；内部自过滤形态与远程）
		MobTalentFuncs.onHeroMeleeHit( this, enemy );

		//空手专属词条·透体之拳：累计 3 次空手命中后，本次命中追加拳风伤害
		damage = com.shatteredpixel.shatteredpixeldungeon.items.affix.UnarmedAffixFuncs
				.onUnarmedHit( this, enemy, damage );

		return damage;
	}
	
	@Override
	public int defenseProc( Char enemy, int damage ) {

		//神龙之庵 [闪]：正面近战/远程攻击完全格挡并反弹伤害
		if (damage > 0 && com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.tryDeflect(this, enemy, damage)) {
			return -1;
		}

		//变怪物挑战·黑暗骑士兽人·黑暗之铠：物理伤害在 DR 与护盾之前先 ×0.85/×0.70
		//（defenseProc 返回后才由 Char.attack 扣除 DR，故这里是货真价实的"DR 之前"；
		// 非物理来源/非本形态零影响，硬门槛在实现内）
		if (damage > 0){
			damage = MobTalentFuncs.darkArmorReduce( this, damage, enemy );
		}

		//骑士·盾牌：在护甲 DR 之前按老鼠守卫 ShieldPool 口径结算（近战全额 / 远程 50%）
		if (damage > 0){
			damage = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.onKnightDefense( this, enemy, damage );
		}

		//变怪物挑战·硬甲尖刺僵尸·被动反伤：记录本次攻击的"减防前物理伤害"与攻击者（damage() 结算；
		//仅敌方单位攻击会经本方法，法杖飞弹/魔法/毒/陷阱等独立 damage() 路径天然不记录）。
		if (enemy != null && enemy != this && enemy.alignment == Char.Alignment.ENEMY
				&& MobForm.currentKind( this ) == com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.HARD_SPIKE_ZOMBIE){
			spikeReflectAttacker = enemy;
			spikeReflectBase = damage;
		}

		//变怪物挑战·黑暗骑士兽人·进食格挡：进食回合内 100% 格挡物理伤害（至多 1/2 次；硬门槛在实现内）
		if (damage > 0){
			damage = MobTalentFuncs.eatingBlockReduce( this, damage, enemy );
		}

		//传奇天赋：牢笼（非BOSS敌方单位首次攻击命中时缠绕 4 回合）
		if (enemy != null && enemy.isAlive()){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onEnemyAttackHitHero( enemy, this );
		}

		//传奇天赋：船锚（战斗中第 2 次受到近战攻击伤害时触发护盾；相邻判定=近战口径，投掷/法杖不算）
		if (damage > 0 && enemy != null && Dungeon.hasLegendTalent(LegendTalent.ANCHOR)){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.AnchorTracker anchor =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.AnchorTracker.class);
			if (anchor != null && Dungeon.level != null && Dungeon.level.adjacent(pos, enemy.pos)){
				anchor.onMeleeDamageTaken();
			}
		}

		//强化石·战士×狂战士「愤怒」：原版积怒停用（专精效果被击杀驱动的愤怒系统替换）
		if (damage > 0 && subClass == HeroSubClass.BERSERKER
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
						.isBerserkerDirected( this )){
			Berserk berserk = Buff.affect(this, Berserk.class);
			berserk.damage(damage);
		}
		
		if (belongings.armor() != null) {
			damage = belongings.armor().proc( enemy, this, damage );
		} else {
			if (buff(BodyForm.BodyFormBuff.class) != null
				&& buff(BodyForm.BodyFormBuff.class).glyph() != null){
				damage = buff(BodyForm.BodyFormBuff.class).glyph().proc(new ClothArmor(), enemy, this, damage);
			}
			if (buff(HolyWard.HolyArmBuff.class) != null){
				int blocking = subClass == HeroSubClass.PALADIN ? 3 : 1;
				damage -= Math.round(blocking * Armor.Glyph.genericProcChanceMultiplier(enemy));
			}
		}

		WandOfLivingEarth.RockArmor rockArmor = buff(WandOfLivingEarth.RockArmor.class);
		if (rockArmor != null) {
			damage = rockArmor.absorb( damage );
		}

		return super.defenseProc( enemy, damage );
	}

	@Override
	public int glyphLevel(Class<? extends Armor.Glyph> cls) {
		if (belongings.armor() != null && belongings.armor().hasGlyph(cls, this)){
			return Math.max(super.glyphLevel(cls), belongings.armor.buffedLvl());
		} else if (buff(BodyForm.BodyFormBuff.class) != null
				&& buff(BodyForm.BodyFormBuff.class).glyph() != null
				&& buff(BodyForm.BodyFormBuff.class).glyph().getClass() == cls){
			return belongings.armor() != null ? belongings.armor.buffedLvl() : 0;
		} else {
			return super.glyphLevel(cls);
		}
	}

	@Override
	public void damage( int dmg, Object src ) {
		final com.shatteredpixel.shatteredpixeldungeon.actors.ledger.HitTrace logHit =
				com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageStats.takeIncoming(this, src);
		//变怪物挑战·硬甲尖刺僵尸：取出并清空本次攻击的反伤基准（由 defenseProc 记录；避免跨调用误用）
		final Char spikeAttacker = spikeReflectAttacker;
		final int spikeBase = spikeReflectBase;
		spikeReflectAttacker = null;
		spikeReflectBase = 0;
		if (buff(TimekeepersHourglass.timeStasis.class) != null
				|| buff(TimeStasis.class) != null) {
			return;
		}

		//矿洞蜘蛛·缠丝（2026-12-01）：在茧中时伤害全部由茧承担，溢出伤害丢弃
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.SpiderCocoon spiderCocoon =
				MobTalentFuncs.cocoonOf( this );
		if (dmg > 0 && spiderCocoon != null && src != spiderCocoon
				&& !(src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger)){
			spiderCocoon.damage( dmg, src );
			return;
		}

		//宝石·至臻晶壁：吸收并反弹一切伤害
		if (dmg > 0 && GemBuffs.hasSupremeBarrier(this)){
			GemBuffs.SupremeBarrier sb = buff(GemBuffs.SupremeBarrier.class);
			if (sb != null){
				dmg = sb.reflectAndAbsorb(dmg, src instanceof Char ? (Char) src : null);
				if (dmg <= 0) return;
			}
		}

		//机关师·克隆技术 T4「转移」：敌方伤害的一部分转给克隆体
		if (dmg > 0 && src instanceof Char && ((Char) src).alignment == Alignment.ENEMY
				&& heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.CloneTech
					.transferDamage( this, dmg );
		}

		//悟心之拳·无心（2026-11-19）：敌人近战攻击 10% 概率化解并 100% 反弹，播放攻击动作
		if (src instanceof Char && ((Char) src).alignment == Alignment.ENEMY
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker
						.hasInsight( this, com.shatteredpixel.shatteredpixeldungeon.actors.legend
								.MindFistTracker.Insight.WUXIN )
				&& Dungeon.level != null
				&& Dungeon.level.distance( pos, ((Char) src).pos ) <= 1
				&& Random.Float() < 0.10f) {
			Char attacker = (Char) src;
			if (sprite != null) sprite.attack( attacker.pos );
			attacker.damage( dmg, this );
			if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "化解" );
			return;
		}

		//克苏鲁系护甲：敌方攻击即将命中 → 先进入战斗，保证亚特兰蒂斯护盾/科摩罗多无实体先生效
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
					.onHeroIncomingAttack( this );
		}

		//强化石·盗贼方向A【忍者】+2：隐身期间闪避所有敌方攻击（完全免伤，显示闪避）
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY
				&& StoneDirectionFuncs.ninjaDodgesAll(this)){
			if (sprite != null) {
				//闪避特效：记录攻击来源格，供 defenseVerb() 判定为纯闪避时播放
				defenseAttackerPos = ((Char)src).pos;
				sprite.showStatus( CharSprite.NEUTRAL, defenseVerb() );
			}
			//魔法板甲：忍者隐身闪避 → 战斗事件+闪避计数
			com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
					.onHeroDodged( this );
			//克苏鲁系护甲：同源闪避战斗事件
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
					.onHeroDodged( this );
			//变怪物挑战：同源闪避计数（巨蛇衰减等）
			MobFormTracker.markDodge( this );
			return;
		}

		//强化石·战士方向A【不灭之盾】：激活期内完全格挡一次近战/远程攻击
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY
				&& StoneDirectionFuncs.tryImmortalShieldBlock(this, (Char)src)){
			return;
		}

		//regular damage interrupt, triggers on any damage except specific mild DOT effects
		// unless the player recently hit 'continue moving', in which case this is ignored
		if (!(src instanceof Hunger || src instanceof Viscosity.DeferedDamage) && damageInterrupt) {
			interrupt();
		}

		if (this.buff(Drowsy.class) != null){
			Buff.detach(this, Drowsy.class);
			GLog.w( Messages.get(this, "pain_resist") );
		}

		//变怪物挑战：史莱姆形态·伤害软化（仅物理；与 Slime.damage 同式；未变形零影响）
		dmg = MobFormHooks.softenDamage( this, dmg, src );

		//变怪物挑战·史莱姆·格挡：自身可格挡 1~3/1~5 点物理伤害（软化之后结算；魔法/DOT/饥饿不可格挡；未变形零影响）
		dmg = MobTalentFuncs.slimeBlockReduce( this, dmg, src );

		//矿洞蜘蛛·蛛网之下+2（2026-12-01）：网内血量 <50% 且减伤不足 20% 时获得 20% 减伤
		dmg = MobTalentFuncs.spiderUnderWebDamageReduce( this, dmg );

		//temporarily assign to a float to avoid rounding a bunch
		float damage = dmg;

		Endure.EndureTracker endure = buff(Endure.EndureTracker.class);
		if (!(src instanceof Char)){
			//reduce damage here if it isn't coming from a character (if it is we already reduced it)
			if (endure != null){
				damage = endure.adjustDamageTaken(dmg);
			}
			//the same also applies to challenge scroll damage reduction
			if (buff(ScrollOfChallenge.ChallengeArena.class) != null){
				damage *= 0.67f;
			}
			//and to monk meditate damage reduction
			if (buff(MonkEnergy.MonkAbility.Meditate.MeditateResistance.class) != null){
				damage *= 0.2f;
			}
		}

		//unused, could be removed
		CapeOfThorns.Thorns thorns = buff( CapeOfThorns.Thorns.class );
		if (thorns != null) {
			damage = thorns.proc((int)damage, (src instanceof Char ? (Char)src : null),  this);
		}

		if (buff(Talent.WarriorFoodImmunity.class) != null){
			if (pointsInTalent(Talent.IRON_STOMACH) == 1)       damage /= 4f;
			else if (pointsInTalent(Talent.IRON_STOMACH) == 2)  damage = 0;
		}

		dmg = Math.round(damage);

		//we ceil this one to avoid letting the player easily take 0 dmg from tenacity early
		dmg = (int)Math.ceil(dmg * RingOfTenacity.damageMultiplier( this ));

		//强化石·战士方向B【斩将先锋】：受伤蓄能减伤（物理伤害按层数 -1/-2，随后清层）
		dmg = StoneDirectionFuncs.onHeroPhysicalDamage( this, dmg, src );

		//宝石·水宝石：在水上受到 >=10 实际物理伤害时减伤并蒸发水格
		if (dmg > 0 && com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(src)){
			dmg = GemEffects.applyWaterGemDefense(this, dmg);
		}

		//传奇天赋：骸骨镀层（仅物理攻击伤害：近战/远程/投掷；DOT/陷阱/坠落/饥饿/魔法不计、不消耗次数）
		if (dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(src)){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.BonePlating bp =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.BonePlating.class);
			if (bp != null && bp.ready()){
				dmg = bp.block(dmg);
			}
		}

		//传奇天赋：牺牲——生命值低于 50% 时，本次受到的 20% 伤害转移给宠物承担
		if (dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.onHeroPreDamage( this, dmg, src );
		}

		//强化石·女猎手方向1【精灵猎手】：植物庇护（消耗草坪抵挡近战伤害，至多 15/20）
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.plantGuard( this, dmg, src );

		//变怪物挑战：老鼠守卫形态·盾牌格挡（近战/投掷按盾池吸收；远程弹道减伤50%；未变形零影响）
		dmg = MobFormHooks.guardShield( this, dmg, src );

		//变怪物挑战·冰霜史莱姆·冰冰冰：冰冻期间的物理伤害吸收池（未变形/无池零影响）
		if (dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs
					.iceIceAbsorb( this, dmg, src );
		}
		//变怪物挑战·雪山大脚怪·决斗场：角斗场圈内的伤害减免（未变形/不在圈内零影响）
		float arenaReduce = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.arenaDamageReduction( this );
		if (arenaReduce > 0f && dmg > 0){
			dmg = Math.max( 0, Math.round( dmg * (1f - arenaReduce) ) );
		}

		//变怪物挑战·寄居蟹·招架：远程弹道物理攻击概率格挡（未变形/未点/非物理一律零影响）
		dmg = MobTalentFuncs.hermitParryReduce( this, dmg, src );

		//变怪物挑战·僵尸/骷髅·格挡：30%/40% 概率格挡 2~4 / 2~7 点物理伤害（未变形/未点/非物理一律零影响）
		dmg = MobTalentFuncs.mobBlockReduce( this, dmg, src );

		//变怪物挑战·腐臭老鼠·淤泥免疫：受到的腐蚀淤泥（Ooze）伤害转为治疗（未变形/未点零影响；转化后 dmg=0）
		dmg = MobTalentFuncs.sludgeImmuneConvert( this, dmg, src );

		//观察者模式·第二阶段（玩家口径 2026-10-09）：英雄受到的最终伤害 ×0.85（-15%）。
		//口径就是玩家拍的「最终伤害 ×0.85」—— 所以放在**所有**天赋/护甲/减伤都算完之后、
		//真正落到 super.damage() 之前的那一行；上面的 preHeroHP 就是拿它当「受伤前」的基准。
		//不挑来源：饥饿/陷阱/坠落也一样打 85 折（玩家没给这话加条件，就照字面办）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.phase2()) {
			dmg = Math.round( dmg * 0.85f );
		}

		//变怪物挑战·豺狼重盾手·燃尽核心：受到致命物理伤害时获得双倍被动值护盾（由下方 super.damage 吸收）
		MobTalentFuncs.tryShieldbearBurnout( this, dmg, src );

		//强化石·牧师方向B【月光照耀】：所有敌人造成的伤害 -10%/-15%（仅敌方单位来源）
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs
				.moonlightShineReduce( this, dmg, src );

		//万能宝石适应：后续同类型伤害按层数降低（在所有常规减伤之后、最终落地之前）
		if (dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor
					.reduceDamage( this, dmg, src );
		}
		//无实体：单次最终伤害降低至 1（不是无敌归 0）
		if (dmg > 1 && buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm.class ) != null){
			dmg = 1;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulEthereal soulEth =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulEthereal.class );
		if (soulEth != null && dmg > 0){
			soulEth.onDamaged();
			if (dmg > 1) dmg = 1;
		}

		//观察者模式·双重困难（玩家口径 2026-10-31）：主 AI 血量低于 25% 时，
		//敌方角色直接造成的伤害（近战/远程/投掷/BOSS 技能）整击转给镜像；陷阱/毒气/燃烧/饥饿不转。
		//放在这里 = 用上面所有减伤算完的**最终伤害**去转，镜像不会替主 AI 多挨 armour 那一份。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode
				.transferDamageToMirror( this, dmg, src )) {
			return;
		}

		//护甲诅咒「生命转移」：计数/致死锁血必须在 super.damage 之前决定
		dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.LifeTransfer
				.onIncomingDamage( this, dmg, src );

		//变怪物挑战·开拓者机器人·抗性提升：装备词条减伤不足20%/30%时补足差额（独立最终乘区）
		dmg = MobTalentFuncs.pioneerResistanceBoostReduce( this, dmg );

		int preHeroHP = HP;
		int preHP = HP + shielding();
		if (src instanceof Hunger) preHP -= shielding();
		//伤害统计（2026-11-21）：护甲结算前快照
		int incomingDmg = dmg;
		int preShield = shielding();
		if (logHit != null && logHit.preDefense > logHit.afterArmor) {
			GemEffects.onArmorReducedDamage(this, logHit.preDefense - logHit.afterArmor);
		}
		super.damage( dmg, src );
		int postHP = HP + shielding();
		if (src instanceof Hunger) postHP -= shielding();
		int effectiveDamage = preHP - postHP;
		//伤害统计（2026-11-21）：记录英雄承受（生命/护盾前后、护甲削减、来源）
		com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageStats.onHeroDamaged(
				src, incomingDmg, preHeroHP, HP, HT, preShield, shielding(), effectiveDamage, logHit );
		//真实 HP 下降在执行任何后续治疗钩子之前定格
		boolean realHpLoss = HP < preHeroHP;
		if (realHpLoss && belongings.weapon() instanceof SerpentSpear) {
			((SerpentSpear) belongings.weapon()).onHeroHurt(this);
		}

		//变怪物挑战·开拓者机器人·适应性：本场战斗首次受到战斗伤害时按类型获得防御/魔抗
		if (effectiveDamage > 0){
			MobTalentFuncs.pioneerAdaptOnDamage( this, src, effectiveDamage );
		}

		//万能宝石适应：本次实际受到伤害（含护盾吸收）后叠层；本次伤害不吃新层
		if (effectiveDamage > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor
					.onHeroDamaged( this, src, effectiveDamage );
		}

		//超级饰品：记录实际 HP 损失（绷带/染煞之血）
		if (HP < preHeroHP){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
					.onHeroDamage(this, preHeroHP - HP, src);
		}

		//2026-10-25 魅力「榨干」：黑屏期间实际 HP 下降立即打断演出（饥饿/延迟伤害按原版口径不算）
		if (HP < preHeroHP){
			com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.notifyHeroHpLoss( preHeroHP - HP, src );
		}

		//黑暗骑士之甲：敌方单位攻击命中（含被护盾全额吸收）→ 战斗事件 + 夺舍之力判定
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor
					.onHeroHitByEnemy( this, (Char)src );
		}

		if (effectiveDamage <= 0) {
			com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.LifeTransfer
					.onDamageTaken( this, src, realHpLoss );
			return;
		}

		//变怪物挑战·蛇王·蛇群召唤：受到敌方攻击伤害且真实 HP 下降 → 召唤一只蛇（上限3）
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY && HP < preHeroHP){
			MobTalentFuncs.onHeroDamagedByEnemyAttack( this, src );
		}

		//达克摩斯之剑（2026-10-29）：受到怪物攻击且真实掉血 → 低血立刻点亮红色大 ×；
		//另有 0.5% 概率不论当前血量直接进入处决流程（见 DamoclesCurse）
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY && HP < preHeroHP){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamoclesCurse.onHeroHitByEnemy( this );
		}

		//观察者模式·超级AI·盗贼（2026-10-31）：血量 <50% → 隐身 3 回合 + 2 镜像（冷却 150 回合）
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onHeroDamaged( this );

		//变怪物挑战·硬甲尖刺僵尸·被动反伤：仅"实际掉血"（HP 真实下降）触发；护盾全挡不触发。
		//基准为 defenseProc 记录的"减防前物理伤害"，反弹给攻击者（物理，走攻击者 DR）。
		if (spikeAttacker != null && spikeAttacker == src && HP < preHeroHP){
			MobTalentFuncs.spikeReflect( this, spikeAttacker, spikeBase );
		}

		//变怪物挑战：受击类天赋（蝇群·分裂 / 史莱姆与粘咕·粘液喷射 / 粘咕·愤怒与粘液增生）。
		//口径：effectiveDamage>0 才算"受到攻击伤害"（被护盾全额挡下不算；各实现内部自判来源与形态）；
		//粘咕的"损失血量"（粘液增生/愤怒提示）只认真实 HP 下降（不含护盾吸收）
		MobTalentFuncs.onHeroDamagedSwarm( this, effectiveDamage, src );
		MobTalentFuncs.onHeroDamagedMucus( this, effectiveDamage, src );
		MobTalentFuncs.onHeroDamagedGoo( this, Math.max( 0, preHeroHP - HP ), src );
		//监狱守卫·坚韧：战斗中首次受伤 → 获得临时最大生命（战斗结束由追踪器移除）
		MobTalentFuncs.onHeroDamagedTough( this, effectiveDamage, src );

		//变怪物挑战·豺狼重盾手：护盾因攻击被消耗（燃盾打击累计 / 重重护盾补发）
		MobTalentFuncs.onHeroShieldDamaged( this,
				Math.max( 0, (preHP - preHeroHP) - (postHP - HP) ), src );

		//变怪物挑战·腐臭老鼠·强健体魄：物理伤害使血量低于50%时回血（+2 另在3回合内补回另外50%）
		MobTalentFuncs.onHeroDamagedFetidSturdy( this, Math.max( 0, preHeroHP - HP ), src );

		//传奇天赋：牺牲——本次受伤导致生命值从 12% 以上跌破 12% 时，1 个宠物替你倒下、你恢复 10 点生命值
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
				.onHeroLowHpSacrifice( this, preHeroHP, src );

		//观察者模式诊断：AI 实际掉了多少血、被谁打的。放在这一行之后是因为
		//effectiveDamage 才是**真实扣血**（护盾、格挡、减伤都已经算过）；挨打不掉血的
		//情况（被护盾全挡、0 伤害）在这里已经 return，不会刷日志。
		HeroAI.diagHurt( this, src, effectiveDamage );

		//观察者模式：受伤蓄能（每 15 点来自怪物的真实扣血 +1 能量，图标从英雄位置飞向左上角能量条）。
		//口径与下面 AllInCurse 一致（只算敌方 Char）；非观察者模式下 active=false 直接返回，正常游玩零变化。
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onHeroDamaged( src, effectiveDamage );

		//魔法斗篷·星光之力（星夜斗篷）：窗口内受到伤害 → 恢复实际伤害25% + 朝敌人发射魔法飞弹
		com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak
				.onHeroTookDamage( this, effectiveDamage, src );

		//幽魂布甲：受到攻击伤害（实际受损、排除法口径）→ 本场战斗首次则下回合获得 1 回合无实体
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GhostClothTracker
				.onHeroTookAttackDamage( this, src );

		//救主之甲：受到伤害导致血量低于 15% → 限一次随机传送（BOSS 房不触发）
		com.shatteredpixel.shatteredpixeldungeon.items.armor.SaviorArmor.onHeroDamaged( this );

		//僵尸之甲/不死之甲：受到攻击伤害（实际受损）→ 战斗事件（用户口径）
		if (com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs
				.isAttackDamageSource( src )) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ZombieLineTracker
					.onHeroCombatEvent( this );
		}

		//孤注一掷：本层内受到敌方单位攻击伤害导致**生命值实损** → 立刻受到 999 点物理伤害。
		//关键：effectiveDamage 统计的是 (HP+护盾) 的总损失——孤注一掷自带 175 护盾把伤害全挡下时，
		//护盾掉、HP 不掉，effectiveDamage 仍 >0。若据此触发，会把"血根本没掉"也判成赌约失败（BUG）。
		//因此这里额外要求真实 HP 下降（HP < preHeroHP）才触发，与设计口径"导致生命值损失"一致。
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY && HP < preHeroHP){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllInCurse.onHeroAttackHpLoss( this );
		}

		//强化石·脱战判定：受到敌方单位伤害即视为战斗事件（连续 4 回合无战斗事件才视为脱战）
		if (src instanceof Char && ((Char)src).alignment == Alignment.ENEMY){
			StoneDirectionFuncs.markCombat();
			//魔法板甲：同源战斗事件（受到敌方伤害）
			com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
					.onHeroCombatEvent( this );
			//克苏鲁系护甲：同源战斗事件（受到敌方伤害）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
					.onHeroCombatEvent( this );
			//拟态怪：同源事件（装备伪装物的“受击三次”计数）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MimicDoppelCombatTracker
					.onHeroHitTaken( this );
			//变怪物挑战：同源战斗事件（脱战追踪器）
			MobFormTracker.markCombatEvent( this );
		}
		//强化石·战士方向B【斩将先锋】：按实际损失血量蓄能（每 5 点 1 层，15 回合内有效）
		StoneDirectionFuncs.onHeroHpLoss( this, effectiveDamage );

		if (buff(Challenge.DuelParticipant.class) != null){
			buff(Challenge.DuelParticipant.class).addDamage(effectiveDamage);
		}

		//flash red when hit for serious damage.
		float percentDMG = effectiveDamage / (float)preHP; //percent of current HP that was taken
		float percentHP = 1 - ((HT - postHP) / (float)HT); //percent health after damage was taken
		// The flash intensity increases primarily based on damage taken and secondarily on missing HP.
		float flashIntensity = 0.25f * (percentDMG * percentDMG) / percentHP;
		//if the intensity is very low don't flash at all
		if (flashIntensity >= 0.05f){
			flashIntensity = Math.min(1/3f, flashIntensity); //cap intensity at 1/3
			GameScene.flash( (int)(0xFF*flashIntensity) << 16 );
			if (isAlive()) {
				if (flashIntensity >= 1/6f) {
					Sample.INSTANCE.play(Assets.Sounds.HEALTH_CRITICAL, 1/3f + flashIntensity * 2f);
				} else {
					Sample.INSTANCE.play(Assets.Sounds.HEALTH_WARN, 1/3f + flashIntensity * 4f);
				}
				//hero gets interrupted on taking serious damage, regardless of any other factor
				interrupt();
				damageInterrupt = true;
			}
		}

		//传奇天赋：统一受伤钩子（余震触发/生命之泉检查/帐篷计数重置）
		//仅敌方单位伤害触发（陷阱/毒/流血/坠落等非单位来源不触发）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onHeroDamaged( this, effectiveDamage, src );

		//护甲诅咒「生命转移」：所有受伤反应结算完再改写血量，避免影响低血/受伤钩子
		com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.LifeTransfer
				.onDamageTaken( this, src, realHpLoss );
	}
	
	public void checkVisibleMobs() {
		ArrayList<Mob> visible = new ArrayList<>();

		boolean newMob = false;

		Mob target = null;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (fieldOfView[ m.pos ] && m.landmark() != null){
				Notes.add(m.landmark());
			}

			if (fieldOfView[ m.pos ] && m.alignment == Alignment.ENEMY) {
				visible.add(m);
				if (!visibleEnemies.contains( m )) {
					newMob = true;
				}

				//only do a simple check for mind visioned enemies, better performance
				if ((!mindVisionEnemies.contains(m) && QuickSlotButton.autoAim(m) != -1)
						|| (mindVisionEnemies.contains(m) && new Ballistica( pos, m.pos, Ballistica.PROJECTILE ).collisionPos == m.pos)) {
					if (target == null) {
						target = m;
					} else if (distance(target) > distance(m)) {
						target = m;
					}
					if (m instanceof Snake && Dungeon.level.distance(m.pos, pos) <= 4
							&& !Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_EXAMINING)){
						GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_EXAMINING);
						//we set to read here to prevent this message popping up a bunch
						Document.ADVENTURERS_GUIDE.readPage(Document.GUIDE_EXAMINING);
					}
				}
			}
		}

		Char lastTarget = QuickSlotButton.lastTarget;
		if (target != null && (lastTarget == null ||
							!lastTarget.isAlive() || !lastTarget.isActive() ||
							lastTarget.alignment == Alignment.ALLY ||
							!fieldOfView[lastTarget.pos])){
			QuickSlotButton.target(target);
		}
		
		if (newMob) {
			if (resting){
				Dungeon.observe();
			}
			interrupt();
		}

		visibleEnemies = visible;

		//we also scan for blob landmarks here
		for (Blob b : Dungeon.level.blobs.values().toArray(new Blob[0])){
			if (b.volume > 0 && b.landmark() != null && !Notes.contains(b.landmark())){
				int cell;
				boolean found = false;
				//if a single cell within the blob is visible, we add the landmark
				for (int i=b.area.top; i < b.area.bottom; i++) {
					for (int j = b.area.left; j < b.area.right; j++) {
						cell = j + i* Dungeon.level.width();
						if (fieldOfView[cell] && b.cur[cell] > 0) {
							Notes.add( b.landmark() );
							found = true;
							break;
						}
					}
					if (found) break;
				}

				//Clear blobs that only exist for landmarks.
				// Might want to make this a properly if it's used more
				if (found && b instanceof WeakFloorRoom.WellID){
					b.fullyClear();
				}
			}
		}
	}
	
	public int visibleEnemies() {
		return visibleEnemies.size();
	}
	
	public Mob visibleEnemy( int index ) {
		return visibleEnemies.get(index % visibleEnemies.size());
	}

	public ArrayList<Mob> getVisibleEnemies(){
		return new ArrayList<>(visibleEnemies);
	}
	
	private boolean walkingToVisibleTrapInFog = false;
	
	private boolean getCloser( final int target ) {
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksStep(this,target)) {
			GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.class,"blocked"));
			return false;
		}

		if (target == pos)
			return false;

		//矿洞蜘蛛·缠丝（2026-12-01 新设定）：茧中点击移动 → 撑破茧钻出（茧直接消失），随后正常移动
		if (MobTalentFuncs.isInCocoon( this )){
			MobTalentFuncs.breakCocoonOnMove( this );
		}

		if (rooted) {
			PixelScene.shake( 1, 1f );
			return false;
		}
		
		int step = -1;
		
		if (Dungeon.level.adjacent( pos, target )) {

			path = null;

			//无碰撞体积单位（NO_COLLISION，如炸弹小人）不阻挡移动（findBlockingChar 跳过该类单位）
			boolean soulPass = buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulEthereal.class) != null;
			int w = Dungeon.level.width();
			int tx = target % w, ty = target / w;
			boolean insideBorder = tx > 0 && tx < w - 1 && ty > 0 && ty < Dungeon.level.height() - 1;
			if (Actor.findBlockingChar( target ) == null) {
				if (Dungeon.level.passable[target] || Dungeon.level.avoid[target] || (soulPass && insideBorder)) {
					step = target;
				}
				if (walkingToVisibleTrapInFog
						&& Dungeon.level.traps.get(target) != null
						&& Dungeon.level.traps.get(target).visible
						&& Dungeon.level.traps.get(target).active){
					return false;
				}
			}
			
		} else {

			boolean newPath = false;
			if (path == null || path.isEmpty() || !Dungeon.level.adjacent(pos, path.getFirst()))
				newPath = true;
			else if (path.getLast() != target)
				newPath = true;
			else {
				//无碰撞体积单位（NO_COLLISION，如炸弹小人）不阻挡移动（findBlockingChar 跳过该类单位）
				if (!Dungeon.level.passable[path.get(0)] || Actor.findBlockingChar(path.get(0)) != null) {
					newPath = true;
				}
			}

			if (newPath) {

				int len = Dungeon.level.length();
				boolean[] p = Dungeon.level.passable;
				boolean[] v = Dungeon.level.visited;
				boolean[] m = Dungeon.level.mapped;
				boolean[] passable = new boolean[len];
				for (int i = 0; i < len; i++) {
					passable[i] = p[i] && (v[i] || m[i]);
				}

				PathFinder.Path newpath = Dungeon.findPath(this, target, passable, fieldOfView, true);

				//观察者模式（玩家口径「AI 自己不会踩这些负面状态的植物」+ 2026-10-06
				//「学会躲避酸雾/毒雾/火/电场」）：
				//把负面植物那几格，以及所有「有害 blob」盖到的格（火 / 毒雾 / 酸雾 / 电场 / …，
				//清单见 HeroAI.hazardTypes），从可走集合里挖掉，再挑一次路。
				//
				//**硬禁区，但无路可走时放行**：第二遍挑不出路就原样退回第一遍的结果 ——
				//这不是「踩不踩花」的小事：被它们围住的角落会变成走不到的死区，
				//getCloser 一路失败 → actMove 返回 false 且**不消耗回合** → actor 自旋
				//（表现就是 AI 原地不动），比踩一朵花 / 穿一次火严重得多。
				//代价是明知这层意思：火烧满走廊时 AI 会**照样穿过去**（没有第二条路），
				//这是刻意留的兜底，不是 bug。
				//
				//passable 是上面那个 for 刚填的本地数组，改它不会污染 Dungeon.level.passable。
				boolean hazardDetour = false;
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					boolean[] safe = passable.clone();
					boolean blocked = false;
					//没有危险时 hazardMask 返回 null，整段退化成原来的「只看植物」，一格都不多扫
					boolean[] hazard = HeroAI.hazardMask( Dungeon.level );
					for (int i = 0; i < len; i++) {
						if (safe[i] && (HeroAI.badPlantAt( Dungeon.level, i )
								|| (hazard != null && hazard[i]))) {
							safe[i] = false;
							blocked = true;
						}
					}
					if (blocked) {
						PathFinder.Path clean = Dungeon.findPath(this, target, safe, fieldOfView, true);
						if (clean != null) {
							newpath = clean;
							hazardDetour = true;
						}
					}
				}

				//躲危险地形绕出来的路**不受「绕太远就放弃」这条限制**：火和毒雾能盖满一大片，
				//绕出去的路经常不止两倍。放弃它会进 MOVE-FAIL → 那一回合白扔 + 记一次失败目标，
				//比多走几步糟。植物那条走原来的判断不变（单格花，绕不出大圈子）。
				if (!hazardDetour && newpath != null && path != null && newpath.size() > 2*path.size()){
					path = null;
				} else {
					path = newpath;
				}
			}

			if (path == null) return false;
			step = path.removeFirst();

		}

		if (step != -1) {

			float delay = 1;

			if (buff(GreaterHaste.class) != null){
				delay = 0;
			}

			if (Dungeon.level.pit[step] && !Dungeon.level.solid[step]
					&& (!flying || buff(Levitation.class) != null && buff(Levitation.class).detachesWithinDelay(delay / speed()))){
				if (!Chasm.jumpConfirmed){
					Chasm.heroJump(this);
					interrupt();
				} else {
					flying = false;
					remove(buff(Levitation.class)); //directly remove to prevent cell pressing
					Chasm.heroFall(target);
				}
				canSelfTrample = false;
				return false;
			}

			if (buff(GreaterHaste.class) != null){
				buff(GreaterHaste.class).spendMove();
			}

			if (subClass == HeroSubClass.FREERUNNER){
				Buff.affect(this, Momentum.class).gainStack();
			}
			
			//2026-11-20 加固：精灵因场景重建/窗口误挂被销毁时 sprite 会为 null，
			//原实现直接 sprite.move 抛 NPE → 动作收不了尾 → 每帧重试同一动作，整局卡死。
			//这里允许"无精灵移动"（位置照常更新），至少不会把回合焊死。
			if (sprite != null) sprite.move(pos, step);
			move(step);

			//嗜血狂暴/终极狂暴：移速翻倍
			if (com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.inAnyBerserk( this )){
				delay *= 0.5f;
			}

			spend( delay / speed() );
			
			search(false);

			return true;

		} else {

			return false;
			
		}

	}
	
	/**
	 * 传奇天赋·根系感知：草坪上的东西即使旁边有敌人也自动去捡（露珠和物品都算）。
	 * 自己扔出去／放下的那颗不捡——不然走出去两步就自己折回来把刚丢的东西捡回背包。
	 */
	private boolean rootSenseAutoPickup( Heap heap, int cell ) {
		//2026-10-30：根系感知已被「扎根」替换，旧「草坪自动拾取」效果停用
		if (true) return false;
		if (!Dungeon.hasLegendTalent( LegendTalent.ROOT_SENSE )) return false;
		if (heap.type != Type.HEAP) return false;
		int t = Dungeon.level.map[cell];
		if (t != Terrain.GRASS && t != Terrain.FURROWED_GRASS && t != Terrain.HIGH_GRASS) return false;
		//堆里只要有一颗不是自己扔的，就值得过去捡
		for (Item it : heap.items) {
			if (!it.thrownByHero) return true;
		}
		return false;
	}

	public boolean handle( int cell ) {

		if (cell == -1) {
			return false;
		}

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView( this, fieldOfView );
		}

		if (!Dungeon.level.visited[cell] && !Dungeon.level.mapped[cell]
				&& Dungeon.level.traps.get(cell) != null
				&& Dungeon.level.traps.get(cell).visible
				&& Dungeon.level.traps.get(cell).active) {
			walkingToVisibleTrapInFog = true;
		} else {
			walkingToVisibleTrapInFog = false;
		}

		//惊天大变（观察者防守）：玩家不能直接指挥英雄（点地图移动/攻击/拾取/交互等）。
		//AI 是直接写 curAction 的，不走这里，所以不受影响。
		//非该模式下 blocksPlayerInput() 恒为 false，本段不执行，原逻辑零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.blocksPlayerInput()) {
			return false;
		}

		Char ch = Actor.findChar( cell );
		Heap heap = Dungeon.level.heaps.get( cell );

		//不可选取单位：点击其所在格不触发攻击/交互。
		//有碰撞体积的（时间领主镜像本体等）整格点不动；无碰撞体积的（炸弹小人/飓风等召唤物）
		//按空格处理，否则它叠在楼梯/门/物品上时玩家杀不死也点不到 → 卡关（2026-12-10 C1）。
		if (ch != null && ch.isUntargetable()) {
			if (Char.blocksCellInteraction( ch )) {
				return false;
			}
			ch = null;
		}

		boolean recycling = RecyclingStationTile.at(Dungeon.level, cell)
				&& (fieldOfView[cell] || Dungeon.level.visited[cell] || Dungeon.level.mapped[cell]);
		if ((recycling || Dungeon.level.map[cell] == Terrain.ALCHEMY) && cell != pos) {
			if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.isDeflectLockingActions(this)) {
				GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.class, "deflect_only_move"));
				return false;
			}
			
			if (Dungeon.level.isInUnopenedLockedRoom(cell)) {
				GLog.w(recycling ? Messages.get(RecyclingStationTile.class, "locked")
						: Messages.get(Level.class, "locked_room_alchemy"));
			} else if (recycling && RecyclingStationTile.isCursed(Dungeon.level, cell)) {
				GLog.n(Messages.get(RecyclingStationTile.class, "cursed_blocked"));
			} else {
				curAction = recycling ? new HeroAction.Recycling(cell) : new HeroAction.Alchemy(cell);
			}
			
		} else if (ch instanceof Mob && (fieldOfView[cell] || Char.hasProp(ch, Property.OBJECT))) {
			if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.isDeflectLockingActions(this)) {
				GLog.w(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.class, "deflect_only_move"));
				return false;
			}

			if (((Mob) ch).heroShouldInteract()) {
				curAction = new HeroAction.Interact( ch );
			} else {
				curAction = new HeroAction.Attack( ch );
			}

		//TODO perhaps only trigger this if hero is already adjacent? reducing mistaps
		} else if (belongings.getItem(Pickaxe.class) != null
				&& (Dungeon.level instanceof CrystalMineLevel
					? ((CrystalMineLevel) Dungeon.level).canMineTerrain(Dungeon.level.map[cell])
					: Dungeon.level instanceof MiningLevel && (Dungeon.level.map[cell] == Terrain.WALL
						|| Dungeon.level.map[cell] == Terrain.WALL_DECO
						|| Dungeon.level.map[cell] == Terrain.MINE_CRYSTAL
						|| Dungeon.level.map[cell] == Terrain.MINE_BOULDER))){

			curAction = new HeroAction.Mine( cell );

		} else if (heap != null
				//moving to an item doesn't auto-pickup when enemies are near...
				&& (visibleEnemies.size() == 0 || cell == pos ||
				//传奇天赋·根系感知：草坪上的东西照捡不误（旁边有敌人也去）
				rootSenseAutoPickup( heap, cell ) ||
				//...but only for standard heaps. Chests and similar open as normal.
				(heap.type != Type.HEAP && heap.type != Type.FOR_SALE))) {

			switch (heap.type) {
			case HEAP:
				curAction = new HeroAction.PickUp( cell );
				break;
			case FOR_SALE:
				curAction = heap.size() == 1 && heap.peek().value() > 0 ?
					new HeroAction.Buy( cell ) :
					new HeroAction.PickUp( cell );
				break;
			default:
				curAction = new HeroAction.OpenChest( cell );
			}
			
		} else if (Dungeon.level.map[cell] == Terrain.LOCKED_DOOR
				|| Dungeon.level.map[cell] == Terrain.HERO_LKD_DR
				|| Dungeon.level.map[cell] == Terrain.CRYSTAL_DOOR
				|| Dungeon.level.map[cell] == Terrain.LOCKED_EXIT) {
			
			curAction = new HeroAction.Unlock( cell );
			
		} else if (Dungeon.level.getTransition(cell) != null
				//moving to a transition doesn't automatically trigger it when enemies are near
				&& (visibleEnemies.size() == 0 || cell == pos)
				&& !Dungeon.level.locked
				&& !Dungeon.level.plants.containsKey(cell)) {
			//2026-10-26 修复：原先在 depth>=26 只允许 REGULAR_ENTRANCE 触发，
			//导致最终之地 27~30 层楼梯（REGULAR_EXIT）点击无效、30 层古神死亡后出口也下不去。
			//26 层（LastLevel）只有上行入口、31 层（FinaleLevel）也只有回 30 层的入口，
			//放开后不会产生额外出口，原有行为不受影响。

			curAction = new HeroAction.LvlTransition( cell );
			
		}  else {
				
				//亡灵术士天赋：暗影步（就绪时点按范围内落点直接瞬移并消耗冷却）
				if (com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.maybeShadowStepTeleport( this, cell )){
					return true;
				}
				
				curAction = new HeroAction.Move( cell );
				lastAction = null;
				
			}

		return true;
	}
	
	public void earnExp( int exp, Class source ) {

		//词条挑战：经验值获取增幅（"立刻获得"类除外，防叠乘）
		if (source != com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.LevelGrantExp.class){
			exp = Math.round(exp * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.expMultiplier());
			//剑仙悟性属性 10：经验获取 +5%/层
			if (isClassOrMeta(HeroClass.JIANXIAN)){
				exp = Math.round(exp * com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
						.JianXianTalentFuncs.insightExpMultiplier(this));
			}
		}

		//传说天赋·我独自升级（2026-11-19）：武器未满级时，玩家经验完全转为武器经验
		if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker.divertExp( this, exp )) {
			return;
		}

		//传奇天赋：升级咯（每次获得经验额外固定 +2，不参与乘区；2026-10-17 由 +4 下调为 +2）
		if (Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.LEVEL_UP_TIME)
				&& exp > 0){
			exp += 2;
		}

		//xp granted by ascension challenge is only for on-exp gain effects
		if (source != AscensionChallenge.class) {
			this.exp += exp;
			//宠物史莱姆：玩家获得经验时，宠物获得一半(至少1点)
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.gainExpFromHero( exp );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu.gainExpFromHero( exp );
			//宠物熊：同上
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear.gainExpFromHero( exp );
			//宠物食人花/大嘴食人花：同上（2026-11-04）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.gainExpFromHero( exp );
		}
		float percent = exp/(float)maxExp();

		EtherealChains.chainsRecharge chains = buff(EtherealChains.chainsRecharge.class);
		if (chains != null) chains.gainExp(percent);

		HornOfPlenty.hornRecharge horn = buff(HornOfPlenty.hornRecharge.class);
		if (horn != null) horn.gainCharge(percent);
		
		AlchemistsToolkit.kitEnergy kit = buff(AlchemistsToolkit.kitEnergy.class);
		if (kit != null) kit.gainCharge(percent);

		MasterThievesArmband.Thievery armband = buff(MasterThievesArmband.Thievery.class);
		if (armband != null) armband.gainCharge(percent);

		Berserk berserk = buff(Berserk.class);
		if (berserk != null) berserk.recover(percent);
		
		if (source != PotionOfExperience.class) {
			for (Item i : belongings) {
				i.onHeroGainExp(percent, this);
			}
			if (buff(Talent.RejuvenatingStepsFurrow.class) != null){
				buff(Talent.RejuvenatingStepsFurrow.class).countDown(percent*200f);
				if (buff(Talent.RejuvenatingStepsFurrow.class).count() <= 0){
					buff(Talent.RejuvenatingStepsFurrow.class).detach();
				}
			}
			if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class) != null){
				buff(ElementalStrike.ElementalStrikeFurrowCounter.class).countDown(percent*20f);
				if (buff(ElementalStrike.ElementalStrikeFurrowCounter.class).count() <= 0){
					buff(ElementalStrike.ElementalStrikeFurrowCounter.class).detach();
				}
			}
			if (buff(HallowedGround.HallowedFurrowTracker.class) != null){
				buff(HallowedGround.HallowedFurrowTracker.class).countDown(percent*100f);
				if (buff(HallowedGround.HallowedFurrowTracker.class).count() <= 0){
					buff(HallowedGround.HallowedFurrowTracker.class).detach();
				}
			}
		}
		
		boolean levelUp = false;
		while (this.exp >= maxExp()) {
			this.exp -= maxExp();

			if (buff(Talent.WandPreservationCounter.class) != null
				&& pointsInTalent(Talent.WAND_PRESERVATION) == 2){
				buff(Talent.WandPreservationCounter.class).detach();
			}

			if (lvl < maxLevel()) {
				lvl++;
				levelUp = true;
				
				//成长武器：装备中的成长之矛随玩家升级同步 +1 级
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear.onHeroLevelUp(this);
				//成长武器：塞尔达之剑同样随玩家升级同步 +1 级（含背包/快捷栏/装备/副手）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword.onHeroLevelUp(this);
				
				if (buff(ElixirOfMight.HTBoost.class) != null){
					buff(ElixirOfMight.HTBoost.class).onLevelUp();
				}
				
				updateHT( true );
				attackSkill++;
				defenseSkill++;

			} else {
				Buff.prolong(this, Bless.class, Bless.DURATION);
				this.exp = 0;

				GLog.newLine();
				GLog.p( Messages.get(this, "level_cap"));
				Sample.INSTANCE.play( Assets.Sounds.LEVELUP );
			}
			
		}
		
		if (levelUp) {

			//剑仙「悟性」：升级时弹出属性选择（+1 三选一 / +2 五选二）
			//专精不再在这里弹窗：改用天狗面具（原生子职业流程，见 TengusMask.choose）
			if (isClassOrMeta(HeroClass.JIANXIAN)){
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.onHeroLevelUp( this );
			}
			
			if (sprite != null) {
				GLog.newLine();
				GLog.p( Messages.get(this, "new_level") );
				sprite.showStatus( CharSprite.POSITIVE, Messages.get(Hero.class, "level_up") );
				Sample.INSTANCE.play( Assets.Sounds.LEVELUP );
				if (lvl < Talent.tierLevelThresholds[Talent.MAX_TALENT_TIERS+1]){
					GLog.newLine();
					GLog.p( Messages.get(this, "new_talent") );
					StatusPane.talentBlink = 10f;
					WndHero.lastIdx = 1;
				}
			}
			
			Item.updateQuickslot();
			
			Badges.validateLevelReached();

			//变怪物挑战：检查 8/15/30 级变形节点，高阶灵魂不足时保留机会
			MobForm.maybeTriggerNode( this, lvl );

			//悟心之拳：10/20/30/40 级追加领悟
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.onHeroLevelUp( this );
		}
	}
	
	public int maxExp() {
		return maxExp( lvl );
	}
	
	public static int maxExp( int lvl ){
		return 5 + lvl * 5;
	}

	/**
	 * 传奇天赋·经验地牢：立刻提升指定等级数。
	 * 通过补足经验触发标准升级结算（复用升级流程：生命上限/攻防技巧/成长武器/徽章等），
	 * 每级独立结算，并受当前等级上限 {@link #maxLevel()} 约束。
	 */
	public void grantLevels( int levels ) {
		for (int i = 0; i < levels && lvl < maxLevel(); i++) {
			earnExp( maxExp() - exp, com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.LevelGrantExp.class );
		}
	}
	
	public boolean isStarving() {
		return Buff.affect(this, Hunger.class).isStarving();
	}
	
	@Override
	public boolean add( Buff buff ) {

		if (buff.type == Buff.buffType.NEGATIVE &&
				(buff(TimekeepersHourglass.timeStasis.class) != null || buff(TimeStasis.class) != null)) {
			return false;
		}

		boolean added = super.add( buff );

		if (sprite != null && added) {
			String msg = buff.heroMessage();
			if (msg != null){
				GLog.w(msg);
			}

			if (buff instanceof Paralysis || buff instanceof Vertigo) {
				interrupt();
			}
			if (buff instanceof Frost) {
				GemEffects.onHeroFrozen(this);
			}

		}
		
		BuffIndicator.refreshHero();

		return added;
	}
	
	@Override
	public boolean remove( Buff buff ) {
		if (super.remove( buff )) {
			BuffIndicator.refreshHero();
			return true;
		}
		return false;
	}
	
	@Override
	protected synchronized void onRemove() {
		//same as super, except we retain charger for rankings purposes
		for (Buff buff : buffs()) {
			if (buff instanceof MeleeWeapon.Charger){
				Actor.remove(buff);
			} else {
				buff.detach();
			}
		}
	}

	private boolean ankhsDisabled, earthRevivalPending;

	public void completeAnkhRevival() {
		if (!earthRevivalPending) return;
		earthRevivalPending = false;
		ankhsDisabled = true;
		GLog.w(Messages.get(this, "ankhs_disabled"));
	}

	public Ankh availableAnkh() {
		if (ankhsDisabled || belongings == null) return null;
		Ankh candidate = null;
		for (Ankh item : belongings.getAllItems(Ankh.class)) {
			if (item.isBlessed()) return item;
			if (candidate == null) candidate = item;
		}
		return candidate;
	}

	@Override
	public void die( Object cause ) {
		boolean execution = cause instanceof CthulhuExecution;
		boolean earthThrow = execution && ((CthulhuExecution) cause).source() == CthulhuExecution.Source.EARTH_THROW;
		Ankh ankh = earthThrow ? availableAnkh() : null;
		if (earthThrow) {
			// 直接致死，禁止零血触发狂暴。抛飞只改变画面位置。
			Buff.detach(this, Berserk.class);
			berserk = null;
			HP = 0;
			if (sprite != null && ankh != null) sprite.place(pos);
		}
		if (ankh == null) {
			com.shatteredpixel.shatteredpixeldungeon.levels.CthulhuTerrainSnapshot.restore();
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuSpeedTax.end();
		}
		if (execution && ankh == null) {
			Actor.fixTime();
			super.die( cause );
			reallyDie( cause );
			return;
		}

		//2026-10-25 魅力「榨干」：死亡时强制中止黑屏演出，防止 UI 残留
		com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual.abortOnDeath();

		//变身形态（守卫机器人）血尽时"变回"而非死亡
		if (!earthThrow && MorphForm.isActive(this)) {
			MorphForm.endMorph(this);
			return;
		}

		//时间回溯（BOSS 技能3）：英雄死亡即把被临时替换的武器/护甲还原回身上
		//（玩家口径 2026-10-19；避免"死亡时装备被换走、复活后仍穿着第6层旧装备"）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeRewind.restoreIfActive( this );

		//回撤（每层一次）：英雄死亡即作废回撤点 —— 否则可用安卡续命后再回撤，
		//把死亡前那份带着未使用安卡的存档拿回来。放在变身判定之后（变身不触发死亡结算）。
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.discardRestorePoint();

		curAction = null;

		if (!earthThrow) ankh = availableAnkh();
		if (ankh != null) {
			earthRevivalPending = earthThrow;
			interrupt();

			if (ankh.isBlessed()) {
				this.HP = Math.max(1, HT / 4);
				completeAnkhRevival();

				PotionOfHealing.cure(this);
				Buff.prolong(this, Invulnerability.class, Invulnerability.DURATION);

				SpellSprite.show(this, SpellSprite.ANKH);
				GameScene.flash(0x80FFFF40);
				Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
				GLog.w(Messages.get(this, "revive"));
				Statistics.ankhsUsed++;
				Catalog.countUse(Ankh.class);

				ankh.detach(belongings.backpack);

				for (Char ch : Actor.chars()) {
					if (ch instanceof DriedRose.GhostHero) {
						((DriedRose.GhostHero) ch).sayAnhk();
						return;
					}
				}
			} else {

				//this is hacky, basically we want to declare that a wndResurrect exists before
				//it actually gets created. This is important so that the game knows to not
				//delete the run or submit it to rankings, because a WndResurrect is about to exist
				//this is needed because the actual creation of the window is delayed here
				WndResurrect.instance = new Object();
				Ankh finalAnkh = ankh;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						GameScene.show( new WndResurrect(finalAnkh) );
					}
				});

				if (!earthThrow && cause instanceof Hero.Doom) {
					((Hero.Doom)cause).onDeath();
				}

				SacrificialFire.Marked sacMark = buff(SacrificialFire.Marked.class);
				if (sacMark != null){
					sacMark.detach();
				}

			}
			return;
		}
		
		Actor.fixTime();
		super.die( cause );
		reallyDie( cause );
	}
	
	public static void reallyDie( Object cause ) {
		
		int length = Dungeon.level.length();
		int[] map = Dungeon.level.map;
		boolean[] visited = Dungeon.level.visited;
		boolean[] discoverable = Dungeon.level.discoverable;
		
		for (int i=0; i < length; i++) {
			
			int terr = map[i];
			
			if (discoverable[i]) {
				
				visited[i] = true;
				if ((Terrain.flags[terr] & Terrain.SECRET) != 0) {
					Dungeon.level.discover( i );
				}
			}
		}
		
		Bones.leave();
		
		Dungeon.observe();
		GameScene.updateFog();
				
		Dungeon.hero.belongings.identify();

		int pos = Dungeon.hero.pos;

		ArrayList<Integer> passable = new ArrayList<>();
		for (Integer ofs : PathFinder.NEIGHBOURS8) {
			int cell = pos + ofs;
			if ((Dungeon.level.passable[cell] || Dungeon.level.avoid[cell]) && Dungeon.level.heaps.get( cell ) == null) {
				passable.add( cell );
			}
		}
		Collections.shuffle( passable );

		ArrayList<Item> items = new ArrayList<>(Dungeon.hero.belongings.backpack.items);
		for (Integer cell : passable) {
			if (items.isEmpty()) {
				break;
			}

			Item item = Random.element( items );
			Dungeon.level.drop( item, cell ).sprite.drop( pos );
			items.remove( item );
		}

		for (Char c : Actor.chars()){
			if (c instanceof DriedRose.GhostHero){
				((DriedRose.GhostHero) c).sayHeroKilled();
			}
		}

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				//观察者模式：AI 英雄死亡 = 玩家（防守方）胜利。玩家口径 2026-10-06。
				//落在这里是因为它前面有两处早退 —— 变身（守卫机器人血尽变回）、安卡复活 ——
				//只有真死透才走到这一段，挂这儿天然把「死而复生」排除掉了。
				//非该模式 active 恒 false，走原分支，原版零变化。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onHeroDefeated();
				} else {
					GameScene.gameOver();
				}
				Sample.INSTANCE.play( Assets.Sounds.DEATH );
			}
		});

		if (cause instanceof Hero.Doom) {
			((Hero.Doom)cause).onDeath();
		}

		//双重困难（2026-10-28）：主 AI 死了但镜像还在战斗 —— 本局继续，不能删档；
		//删档由最终判胜的 SpectatorMode.winRun → showEnding 统一执行。
		boolean spectatorMirrorAlive = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.doubleHard()
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.mirrorAlive();
		if (spectatorMirrorAlive) {
			//同步置位「主 AI 已阵亡」（不等渲染线程的 onHeroDefeated）：否则这一帧
			//inCombat() 已因英雄不在而返回 false → aiMayAct() 放行 → Actor 线程按 CPU 速度
			//连推镜像好几个回合，实机就是「主 AI 一死镜像瞬移」。
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.markHeroDownSync();
		} else {
			Dungeon.deleteGame( GamesInProgress.curSlot, true );
		}
	}

	//effectively cache this buff to prevent having to call buff(...) a bunch.
	//This is relevant because we call isAlive during drawing, which has both performance
	//and thread coordination implications if that method calls buff(...) frequently
	private Berserk berserk;

	@Override
	public boolean isAlive() {
		
		if (HP <= 0){
			if (berserk == null) berserk = buff(Berserk.class);
			return berserk != null && berserk.berserking();
		} else {
			berserk = null;
			return super.isAlive();
		}
	}

	@Override
	public void move(int step, boolean travelling) {
		int wasPos = pos;   //观察者模式诊断：这一格走之前站在哪
		boolean wasHighGrass = Dungeon.level.map[step] == Terrain.HIGH_GRASS;

		super.move( step, travelling);

		//观察者模式诊断：英雄每移动一格打一行（放 super 之后，读的是真实落点 pos，
		//不能用 step —— 眩晕乱走时 Char.move 会把 step 改成随机邻格）
		HeroAI.diagStep( this, wasPos, pos, travelling );

		//潜伏药水：主动移动立刻解除潜伏隐身（传送/瞬移/击退不解除）
		if (travelling && pos != wasPos){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.onHeroMoved(this, wasPos, pos);
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LurkingInvisibility.breakOnMove( this );
		}

		if (!flying && travelling) {
			if (Dungeon.level.water[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.WATER, 1, Random.Float( 0.8f, 1.25f ) );
			} else if (Dungeon.level.map[pos] == Terrain.EMPTY_SP) {
				Sample.INSTANCE.play( Assets.Sounds.STURDY, 1, Random.Float( 0.96f, 1.05f ) );
			} else if (Dungeon.level.map[pos] == Terrain.GRASS
					|| Dungeon.level.map[pos] == Terrain.EMBERS
					|| Dungeon.level.map[pos] == Terrain.FURROWED_GRASS){
				if (step == pos && wasHighGrass) {
					Sample.INSTANCE.play(Assets.Sounds.TRAMPLE, 1, Random.Float( 0.96f, 1.05f ) );
				} else {
					Sample.INSTANCE.play( Assets.Sounds.GRASS, 1, Random.Float( 0.96f, 1.05f ) );
				}
			} else {
				Sample.INSTANCE.play( Assets.Sounds.STEP, 1, Random.Float( 0.96f, 1.05f ) );
			}
		}

		//盈能火炮：每移动 1 格 +1% 充能（拥有充能 BUFF 时每 3 格额外 +1%）
		if (travelling && belongings != null
				&& belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon){
			((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon) belongings.weapon)
					.onHeroMoved(
							buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class) != null
							|| buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class) != null);
		}

		//午夜惊魂挑战（2026-11-03）：每行走一格扣 0.1% 最大生命（保底 2 点不致死，台账下楼返还）
		if (travelling){
			com.shatteredpixel.shatteredpixeldungeon.challenges.MidnightHooks.onHeroWalkedStep( this );
		}

		//盈能战锤：每移动 1 格 +1% 充能（拥有充能 BUFF 时每 3 格额外 +1%）
		if (travelling && belongings != null
				&& belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer){
			((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer) belongings.weapon)
					.onHeroMoved(
							buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class) != null
							|| buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class) != null);
		}

		//变怪物挑战·蝇群·露珠拾取：踩平脚下草丛 + 自动拾取露珠（内部自判形态/天赋）
		MobTalentFuncs.onHeroMovedSwarm( this, pos, travelling );
		//变怪物挑战·骷髅·急速转移：拥有速度BUFF时经过投掷武器直接拾取（内部自判形态/天赋）
		MobTalentFuncs.onHeroMovedSkeleton( this, pos, travelling );
		//变怪物挑战·硬甲尖刺僵尸·硬化：移动一格重置"连续未移动"计数（层数保留到战斗结束）
		MobTalentFuncs.onHeroMovedSpike( this );
		//变怪物挑战·开拓者机器人：入水立刻结束过载 / 踩进电场立刻过载
		MobTalentFuncs.onHeroMovedPioneer( this );

		//骑士·巨大化：移动压扁周围敌人
		com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
				.onHeroMoved( this, wasPos, pos, travelling );

		//德莱文附魔：踩到绿色标记时收回卡肉斧头 / 自动再投（内部自判标记与条件）
		com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DravenMark.onHeroStep( this );

		//空手词条·鬼影步：加速期间移动留下蓝紫残影
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GhostStepBuff.class) != null){
			com.shatteredpixel.shatteredpixeldungeon.effects.GhostStepFx.onStep(this);
		}
	}
	
	@Override
	public void onAttackComplete() {

		if (attackTarget == null){
			curAction = null;
			super.onAttackComplete();
			return;
		}
		
		AttackIndicator.target(attackTarget);
		boolean wasEnemy = attackTarget.alignment == Alignment.ENEMY
				|| (attackTarget instanceof Mimic && attackTarget.alignment == Alignment.NEUTRAL);

		//强化石·盗贼方向B【突刺】：武装状态与伏击判定须在 attack 之前捕获
		final boolean shadowArmed = StoneDirectionFuncs.isShadowStrikeArmed(this);
		//伏击判定：surprisedBy 仅定义在 Mob 上（Char 无此方法），与 Char.java / LegendTalentFuncs 同款写法
		final boolean shadowAmbush = shadowArmed && attackTarget instanceof Mob
				&& ((Mob) attackTarget).surprisedBy(this, true);

		KindOfWeapon activeWeapon = belongings.attackingWeapon();
		SerpentSpear spear = activeWeapon instanceof SerpentSpear ? (SerpentSpear) activeWeapon : null;
		boolean canSwing = spear != null
				&& !com.shatteredpixel.shatteredpixeldungeon.PokemonMode.blocksHeroAttack()
				&& !MobTalentFuncs.blocksMeleeAttack(this) && !MobTalentFuncs.blocksAttacks(this);
		if (activeWeapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade
				&& buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade.DragonPowerBuff.class) != null) {
			DragonQueenFx.cut(sprite, attackTarget.pos);
		}
		if (activeWeapon instanceof HumorTripleDart) {
			final Char foe = attackTarget;
			((HumorTripleDart) activeWeapon).throwVolley(this, foe, true, hit -> {
				if (attackTarget == foe) finishWeaponAttack(hit, wasEnemy, shadowArmed, shadowAmbush);
			});
			return;
		}
		boolean hit = canSwing && spear.consumeAttack() ? spear.serpentDance(this) : attack(attackTarget);
		finishWeaponAttack(hit, wasEnemy, shadowArmed, shadowAmbush);
	}

	private void finishWeaponAttack(boolean hit, boolean wasEnemy, boolean shadowArmed, boolean shadowAmbush) {

		//深海女仆皮肤：只有铁盆真正命中（attack 返回 true）时才响，挥空不出声
		if (hit && sprite instanceof HeroSprite){
			((HeroSprite) sprite).playHdHitSound();
		}

		//困惑之眼：每次攻击后重掷攻速（下一次攻击起生效）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.onAttack( this );
		
		Invisibility.dispel();

		//强化石·盗贼方向B【突刺】：命中后解除武装并位移到敌人身旁；伏击则眩晕1回合
		if (shadowArmed){
			StoneDirectionFuncs.resolveShadowStrike(this, attackTarget, hit, shadowAmbush);
		}
		//瞬间攻击（快速转移+2）：1回合内攻击不消耗回合（InstantStrikeBuff存在时跳过耗时至）
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.InstantStrikeBuff.class ) != null){
			Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.InstantStrikeBuff.class ).detach();
		} else {
			float delay = attackDelay();
			//沙漠之鹰：子弹还在飞（伤害尚未结算）时先不结束回合，否则英雄回合在两发之间就到点，
			//怪物插进来行动 —— 玩家口径「开一枪要两回合」。改由最后一发射中的回调补 spend
			//（DesertEagle.endVolley → finishDeferredAttack）。
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle gun =
					delay > 0f
					? com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DesertEagle.activeVolley( this )
					: null;
			if (gun != null && gun.deferTurn( this, delay )){
				curAction = null;
				attackTarget = null;
				return;
			}
			spend( delay );
		}

		if (hit && subClass == HeroSubClass.GLADIATOR && wasEnemy){
			Buff.affect( this, Combo.class ).hit(attackTarget);
		}

		if (hit && heroClass == HeroClass.DUELIST && wasEnemy){
			Buff.affect( this, Sai.ComboStrikeTracker.class).addHit( attackTarget );
		}

		curAction = null;
		attackTarget = null;

		super.onAttackComplete();
	}

	/** 沙漠之鹰弹幕收尾：补结算被延迟的攻击回合（DesertEagle.endVolley 调用；渲染线程或 Hero.act 兜底）。 */
	public void finishDeferredAttack( float delay ){
		spend( delay );
		curAction = null;
		attackTarget = null;
		super.onAttackComplete();
	}
	
	@Override
	public void onMotionComplete() {
		GameScene.checkKeyHold();
	}
	
	@Override
	public void onOperateComplete() {
		
		if (curAction instanceof HeroAction.Unlock) {

			int doorCell = ((HeroAction.Unlock)curAction).dst;
			int door = Dungeon.level.map[doorCell];

			SkeletonKey.keyRecharge skele = buff(SkeletonKey.keyRecharge.class);
			SkeletonKey.KeyReplacementTracker keyUseTrack = buff(SkeletonKey.KeyReplacementTracker.class);

			if (skele != null && skele.isCursed() && Random.Int(6) != 0){
				GLog.n(Messages.get(this, "key_distracted"));
				spendAndNext(2*Key.TIME_TO_UNLOCK);
				Buff.affect(this, Hunger.class).affectHunger(-4);
			} else if (Dungeon.level.distance(pos, doorCell) <= 1) {
				boolean hasKey = true;
				if (door == Terrain.LOCKED_DOOR && DarkShopkeeper.isRealmGate(doorCell)) {
					//至暗领域付费门：门保持锁定作为传送器——碎片足够则传送进入（每次进入都扣），领域内互动传送出去
					hasKey = DarkShopkeeper.useGate(this, doorCell);
				} else if (door == Terrain.LOCKED_DOOR) {
					if (Dungeon.level.blackLockedDoors.contains( doorCell )){
						//次级BOSS库房黑锁门：仅黑钥匙可开
						hasKey = Notes.remove(new BlackKey(Dungeon.depth));
					} else {
						hasKey = Notes.remove(new IronKey(Dungeon.depth));
					}
					if (hasKey) {
						if (keyUseTrack != null){
							keyUseTrack.processIronLockOpened();
						}
						Level.set(doorCell, Terrain.DOOR);
					}
				} else if (door == Terrain.HERO_LKD_DR) {
					hasKey = true;
					Level.set(doorCell, Terrain.DOOR);
					GLog.i( Messages.get(SkeletonKey.class, "force_lock"));
				} else if (door == Terrain.CRYSTAL_DOOR) {
					hasKey = Notes.remove(new CrystalKey(Dungeon.depth));
					if (hasKey) {
						if (keyUseTrack != null){
							keyUseTrack.processCrystalLockOpened();
						}
						Level.set(doorCell, Terrain.EMPTY);
						Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
						CellEmitter.get( doorCell ).start( Speck.factory( Speck.DISCOVER ), 0.025f, 20 );
					}
				} else {
					hasKey = Notes.remove(new WornKey(Dungeon.depth));
					if (hasKey) {
						Level.set(doorCell, Terrain.UNLOCKED_EXIT);
					}
				}
				
				if (hasKey) {
					GameScene.updateKeyDisplay();
					GameScene.updateMap(doorCell);
					spend(Key.TIME_TO_UNLOCK);
				}
			}
			
		} else if (curAction instanceof HeroAction.OpenChest) {
			
			Heap heap = Dungeon.level.heaps.get( ((HeroAction.OpenChest)curAction).dst );
			SkeletonKey.keyRecharge skele = buff(SkeletonKey.keyRecharge.class);
			SkeletonKey.KeyReplacementTracker keyUseTrack = buff(SkeletonKey.KeyReplacementTracker.class);

			if (skele != null && skele.isCursed()
					&& (heap.type == Type.LOCKED_CHEST || heap.type == Type.CRYSTAL_CHEST)
					&& Random.Int(6) != 0){
				GLog.n(Messages.get(this, "key_distracted"));
				spend(2*Key.TIME_TO_UNLOCK);
				Buff.affect(this, Hunger.class).affectHunger(-4);
			} else if (Dungeon.level.distance(pos, heap.pos) <= 1){
				boolean hasKey = true;
				if (heap.type == Type.DIRT_MOUND){
					if (heap.dirtMoundBurrow){
						hasKey = false;
					} else {
						//土堆装饰：挖掘（铁铲 3 回合 / 金铁铲 1 回合）。
						//起手时已在 actOpenChest 校验过铁铲；此处再兜底一次（动画期间掉落/换装）
						if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.hasShovel( this )){
							GLog.w( Messages.get( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.class, "need_shovel" ) );
						} else {
							heap.open(this);
							spend( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.digTurns( this ) );
						}
						//挖掘已在上面结算完毕（或已提示无铲）：不走下方通用开箱块
						hasKey = false;
					}
				} else if (heap.type == Type.SKELETON || heap.type == Type.REMAINS) {
					Sample.INSTANCE.play( Assets.Sounds.BONES );
				} else if (heap.type == Type.LOCKED_CHEST){
					//钻石镰刀「点石成金」：无需钥匙
					if (heap.keylessChest){
						hasKey = true;
					} else if (Dungeon.level.isInUnopenedLockedRoom( heap.pos )){
						//锁房间未开时 Heap.open 会拒绝开箱：此处必须先拦截，不能先扣金钥匙
						GLog.w( Messages.get(Level.class, "locked_room_open") );
						hasKey = false;
					} else {
						//钥匙按 depth 记账、与 branch 无关（同 actOpenChest）：支线层同层钥匙必须可用
						hasKey = Notes.remove(new GoldenKey(Dungeon.depth));
						if (hasKey && keyUseTrack != null){
							keyUseTrack.processGoldLockOpened();
						}
					}
				} else if (heap.type == Type.CRYSTAL_CHEST){
					//钻石镰刀「点石成金」：无需钥匙
					if (heap.keylessChest){
						hasKey = true;
					} else if (Dungeon.level.isInUnopenedLockedRoom( heap.pos )){
						//锁房间未开时 Heap.open 会拒绝开箱：此处必须先拦截，不能先扣水晶钥匙
						GLog.w( Messages.get(Level.class, "locked_room_open") );
						hasKey = false;
					} else {
						//钥匙按 depth 记账、与 branch 无关（同 actOpenChest）：支线层同层钥匙必须可用
						hasKey = Notes.remove(new CrystalKey(Dungeon.depth));
						if (hasKey && keyUseTrack != null){
							keyUseTrack.processCrystalLockOpened();
						}
					}
				}

				if (hasKey) {
					GameScene.updateKeyDisplay();
					heap.open(this);
					spend(Key.TIME_TO_UNLOCK);
				}
			}
			
		}
		curAction = null;

		if (!ready) {
			super.onOperateComplete();
		}
	}

	public boolean search( boolean intentional ) {
		
		if (!isAlive()) return false;
		
		boolean smthFound = false;

		boolean circular = pointsInTalent(Talent.WIDE_SEARCH) == 1;
		int distance = heroClass == HeroClass.ROGUE ? 2 : 1;
		if (hasTalent(Talent.WIDE_SEARCH)) distance++;
		//决斗家：破绽打击（持有该天赋且未被强化石方向替换时搜索范围 +1）
		if (heroClass == HeroClass.DUELIST && hasTalent(Talent.PATIENT_STRIKE)
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.patientStrikeReplaced(this)) distance++;
		//剑术大师：快速觉察 +3（搜索范围额外 +1）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.swiftSearchRangeBonus(this)) distance++;
		
		boolean foresight = buff(Foresight.class) != null;
		boolean foresightScan = foresight && !Dungeon.level.mapped[pos];

		if (foresightScan){
			Dungeon.level.mapped[pos] = true;
		}

		if (foresight) {
			distance = Foresight.DISTANCE;
			circular = true;
		}

		Point c = Dungeon.level.cellToPoint(pos);

		TalismanOfForesight.Foresight talisman = buff( TalismanOfForesight.Foresight.class );
		boolean cursed = talisman != null && talisman.isCursed();

		//开局初始金币：主动搜索扫到隐藏格时揭示（显型）
		RegularLevel regLevel = (Dungeon.level instanceof RegularLevel) ? (RegularLevel) Dungeon.level : null;
		boolean hiddenGoldFound = false;

		int[] rounding = ShadowCaster.rounding[distance];

		int left, right;
		int curr;
		for (int y = Math.max(0, c.y - distance); y <= Math.min(Dungeon.level.height()-1, c.y + distance); y++) {
			if (!circular){
				left = c.x - distance;
			} else if (rounding[Math.abs(c.y - y)] < Math.abs(c.y - y)) {
				left = c.x - rounding[Math.abs(c.y - y)];
			} else {
				left = distance;
				while (rounding[left] < rounding[Math.abs(c.y - y)]){
					left--;
				}
				left = c.x - left;
			}
			right = Math.min(Dungeon.level.width()-1, c.x + c.x - left);
			left = Math.max(0, left);
			for (curr = left + y * Dungeon.level.width(); curr <= right + y * Dungeon.level.width(); curr++){

				if ((foresight || fieldOfView[curr]) && curr != pos) {

					if ((foresight && (!Dungeon.level.mapped[curr] || foresightScan))){
						GameScene.checkedCell(curr, foresightScan ? pos : curr);
					} else if (intentional) {
						GameScene.checkedCell(curr, pos);
					}

					if (foresight){
						Dungeon.level.mapped[curr] = true;
					}
					
					//开局初始金币：主动搜索扫到隐藏格时揭示（显型）
					if (intentional && regLevel != null && regLevel.revealHiddenGold( curr )){
						hiddenGoldFound = true;
					}

					//变怪物挑战·长矛哥布林「有备无患」：主动搜索扫到 BOSS 房埋藏雪宝箱 → 显型
					if (intentional){
						Heap buriedHeap = Dungeon.level.heaps.get( curr );
						if (buriedHeap != null && buriedHeap.buriedHidden()){
							buriedHeap.revealBuried();
							if (fieldOfView[curr]) smthFound = true;
						}
					}
					
					if (Dungeon.level.secret[curr]){
						
						Trap trap = Dungeon.level.traps.get( curr );
						float chance;

						//searches aided by foresight always succeed, even if trap isn't searchable
						if (foresight){
							chance = 1f;

						//otherwise if the trap isn't searchable, searching always fails
						} else if (trap != null && !trap.canBeSearched){
							chance = 0f;

						//intentional searches always succeed against regular traps and doors
						} else if (intentional){
							chance = 1f;
						
						//unintentional searches always fail with a cursed talisman
						} else if (cursed) {
							chance = 0f;
							
						//unintentional trap detection scales from 40% at floor 0 to 30% at floor 25
						//玩家（观察者）埋的隐形陷阱例外（玩家口径 2026-11-02）：AI 放置期间没看见的那些，
						//顺带搜索只有 5% 概率现形。按普通 SECRET_TRAP 的 40%~30% 算的话 AI 几乎每步都能
						//提前发现并绕开，陷阱就白埋了。主动搜索（陷阱房 / 探地卷轴）仍然是 100%，不受影响。
						} else if (Dungeon.level.map[curr] == Terrain.SECRET_TRAP) {
							chance = (trap != null && trap.playerLaid)
									? 0.05f
									: 0.4f - (Dungeon.depth / 250f);
							
						//unintentional door detection scales from 20% at floor 0 to 0% at floor 20
						} else {
							chance = 0.2f - (Dungeon.depth / 100f);
						}

						//don't want to let the player search though hidden doors in tutorial
						//BUG 修复（2026-11-13）：菜鸟模式融合后 intro() 整局恒真，旧口径会让菜鸟
						//整局搜索发现暗门概率=0，第 2 层 GUIDE_SEARCHING 教学暗门永远搜不出（软锁）。
						//改为仅教程未结束（introDone=false，即第 1 层教程期）时禁用搜索发现。
						if (SPDSettings.intro() && !Dungeon.introDone){
							chance = 0;
						}
						
						if (Random.Float() < chance) {
						
							int oldValue = Dungeon.level.map[curr];
							
							GameScene.discoverTile( curr, oldValue );
							
							Dungeon.level.discover( curr );
							
							ScrollOfMagicMapping.discover( curr );
							
							if (fieldOfView[curr]) smthFound = true;
	
							if (talisman != null){
								if (oldValue == Terrain.SECRET_TRAP){
									talisman.charge(2);
								} else if (oldValue == Terrain.SECRET_DOOR){
									talisman.charge(10);
								}
							}
						}
					}
				}
			}
		}
		
		if (intentional) {
			//开局初始金币：脚下格也要检查（搜索循环跳过 pos）
			if (regLevel != null && regLevel.revealHiddenGold( pos )){
				hiddenGoldFound = true;
			}
			//决斗家：破绽打击（搜索时在搜索半径内揭露破绽；剑术大师无需破绽打击也可搜索破绽）
			boolean refreshedOpening = false;
			if (heroClass == HeroClass.DUELIST && (hasTalent(Talent.PATIENT_STRIKE)
					|| subClass == HeroSubClass.SWORD_MASTER)){
				refreshedOpening = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistTalentFuncs.onSearch( this, distance );
			}
			//元素精灵·复苏：主动搜索时范围内被踩踏的草丛复苏（+2束缚草丛中的敌人2回合）
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onSearch( this, distance );
			sprite.showStatus( CharSprite.DEFAULT, Messages.get(this, "search") );
			sprite.operate( pos );
			if (!Dungeon.level.locked) {
				if (cursed) {
					GLog.n(Messages.get(this, "search_distracted"));
					Buff.affect(this, Hunger.class).affectHunger(TIME_TO_SEARCH - (2 * HUNGER_FOR_SEARCH));
				} else {
					Buff.affect(this, Hunger.class).affectHunger(TIME_TO_SEARCH - HUNGER_FOR_SEARCH);
				}
			}
			//剑术大师：快速觉察（搜索不消耗回合）；刷新了已有破绽方向/时间时改为消耗1回合（不叠加）
			if (refreshedOpening) {
				spendAndNext(1);
			} else if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.freeSearch(this)) {
				spendAndNext(0);
			} else {
				spendAndNext(TIME_TO_SEARCH);
			}

		}
		
		if (smthFound) {
			GLog.w( Messages.get(this, "noticed_smth") );
			Sample.INSTANCE.play( Assets.Sounds.SECRET );
			interrupt();
		}

		//开局初始金币：搜索扫到隐藏格，给出发现提示
		if (hiddenGoldFound) {
			GLog.p( Messages.get(this, "hidden_item_found") );
			Sample.INSTANCE.play( Assets.Sounds.SECRET );
		}

		if (foresight){
			GameScene.updateFog(pos, Foresight.DISTANCE+1);
		}

		if (talisman != null){
			talisman.checkAwareness();
		}
		
		return smthFound;
	}
	
	public void resurrect() {
		HP = HT;
		live();

		MagicalHolster holster = belongings.getItem(MagicalHolster.class);

		Buff.affect(this, LostInventory.class);
		Buff.affect(this, Invisibility.class, 3f);
		//lost inventory is dropped in interlevelscene

		//activate items that persist after lost inventory
		//FIXME this is very messy, maybe it would be better to just have one buff that
		// handled all items that recharge over time?
		for (Item i : belongings){
			if (i instanceof EquipableItem && i.isEquipped(this)){
				((EquipableItem) i).activate(this);
			} else if (i instanceof CloakOfShadows && i.keptThroughLostInventory() && hasTalent(Talent.LIGHT_CLOAK)) {
				((CloakOfShadows) i).activate(this);
			} else if (i instanceof HolyTome  && i.keptThroughLostInventory() && hasTalent(Talent.LIGHT_READING)) {
				((HolyTome) i).activate(this);
			} else if (i instanceof Wand && i.keptThroughLostInventory()){
				if (holster != null && holster.contains(i)){
					((Wand) i).charge(this, MagicalHolster.HOLSTER_SCALE_FACTOR);
				} else {
					((Wand) i).charge(this);
				}
			} else if (i instanceof MagesStaff && i.keptThroughLostInventory()){
				((MagesStaff) i).applyWandChargeBuff(this);
			}
		}

		updateHT(false);
		//变怪物挑战：复活后保持形态（模型刷新；未变形无动作）
		MobForm.refreshSprite( this );
	}

	@Override
	public void next() {
		if (isAlive()) {
			super.next();
			//骑士·盾牌精通：自动格挡统一挂在「真正结束回合」的唯一出口 next()。
			//攻击/互动的收尾走 Char.onAttackComplete / onOperateComplete → next()，不经过 spendAndNext，
			//旧写法只挂在 spendAndNext 上 → 攻击结束的那一回合不会进入格挡、也看不到举盾动画帧
			//（2026-10-30 玩家反馈「圣光骑士回合结束被动格挡没有动画」）。
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.onHeroTurnEnd(this);
		}
	}

	public static interface Doom {
		public void onDeath();
	}
}

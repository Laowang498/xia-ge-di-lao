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

package com.shatteredpixel.shatteredpixeldungeon.actors;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.QinggangSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SkinningCleaver;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TriangularDagger;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AgileDodgeCounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AttackDownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SeriousPunchCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Fury;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifeLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Shadows;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnipersMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stamina;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardianCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardianShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GourmetHungerCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PainEndurance;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UnyieldingBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageStats;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.HitTrace;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Challenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BeamingRay;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LifeLinkSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ShieldOfLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Brute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGeomancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessNewGear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalVanguard;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Vorpal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ShockingDart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

@SuppressWarnings({"rawtypes"})
public abstract class Char extends Actor {
	
	public int pos = 0;
	
	public CharSprite sprite;
	
	public int HT;
	public int HP;
	
	protected float baseSpeed	= 1;
	protected PathFinder.Path path;

	public int paralysed	    = 0;
	public boolean rooted		= false;
	public boolean flying		= false;
	public int invisible		= 0;

	//these are relative to the hero
	public enum Alignment{
		ENEMY,
		NEUTRAL,
		ALLY
	}
	public Alignment alignment;
	
	public int viewDistance	= 8;
	
	public boolean[] fieldOfView = null;

	//破绽打击：真实伤害飘字时为白色（非序列化，仅本回合有效）
	public boolean trueDamageFloat = false;
	//三味真火等真实伤害通道：跳过抗性、减伤与物理/精英减免（瞬态标记，不入存档）
	public boolean bypassTrueDamageDR = false;

	//娱乐挑战「董卓地牢」反噬进行中（防重入：避免护甲/神器反伤在自扣血过程中再次触发反噬）
	private static boolean dongzhuoReflecting = false;

	//暴击飘字：本次伤害为暴击时置位，damage() 用暴击样式飘字（纯红 + 弹出动画）。
	//瞬态标记：由 attack() 在造成伤害前后设置/复位，不入存档，读档后不残留。
	public boolean critDamageFloat = false;

	//成长之矛[10级]多段攻击：置位时 attack() 跳过 attackProc（仅第一段触发攻击特效）。
	//瞬态标记：由 Hero.attack() 用后立即复位，不入存档，读档后不残留。
	public boolean suppressAttackProc = false;

	//多段攻击的「攻击特效」强度系数（1 = 正常；蟹钳攻击的第二段为 0.3 / 0.5）。
	//与 suppressAttackProc 不同：这里仍会触发附魔/词条/命中钩子，只是按比例缩放。
	//瞬态标记：只在某一段攻击结算期间设置，由 Hero.attack() 用后立即复位，不入存档。
	public float attackProcScale = 1f;

	/** 瞬态：本次受击是否被盾牌/盾池的远程格挡完全吸收（沙漠之鹰元素效果据此跳过）。 */
	public boolean rangedBlocked = false;
	private Char armorPiercingTarget;
	private float armorPiercingFraction = 0f;

	/** 当前这段攻击的攻击特效系数（钳制到 0..1，默认 1）。 */
	public float procScale(){
		return Math.max( 0f, Math.min( 1f, attackProcScale ) );
	}

	/**
	 * 按攻击特效系数缩放「钩子额外增加的伤害」：
	 * before = 调用钩子前的伤害，after = 钩子返回的伤害；返回 before + (after-before)*系数。
	 * 钩子没有增加伤害时原样返回，避免把主伤害误乘。
	 */
	public int scaleProcBonus( int before, int after ){
		float s = procScale();
		if (s >= 1f || after <= before){
			return after;
		}
		return before + Math.max( 0, Math.round( (after - before) * s ) );
	}
	
	private LinkedHashSet<Buff> buffs = new LinkedHashSet<>();
	
	//视野缓存（性能优化 2026-10-12）：阴影投射是 O(视野面积) 的重计算，此前每个怪每回合经
	//Mob.act → super.act 全量重算。仅当"位置 / 可看见状态（致盲、暗影）/ 地图遮挡版本 / 烟雾体积"
	//全部未变时沿用上回合数组；任一变化立即重算 —— 与逐帧重算结果一致，仅省去无变化时的重复计算
	//（上游 Mob 本就只在生成时算一次，此处比上游更精准）。
	private int fovCachePos = -1;        //上次重算时的位置（-1 = 必须重算）
	private int fovCacheSighted = -1;    //上次重算时是否可看见（0/1；-1 = 必须重算）
	private int fovCacheBlockRev = -1;   //上次重算时的地图遮挡版本（Level.losBlockingRev）
	private int fovCacheSmokeVol = -1;   //上次重算时的烟雾体积（SmokeScreen.volume）

	@Override
	protected boolean act() {
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
			fovCachePos = -1; fovCacheSighted = -1; fovCacheBlockRev = -1; fovCacheSmokeVol = -1;
		}
		boolean sighted = buff( Blindness.class ) == null && buff( Shadows.class ) == null;
		int smokeVol = 0;
		com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob smokeBlob =
				Dungeon.level.blobs.get( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen.class );
		if (smokeBlob != null) smokeVol = smokeBlob.volume;
		if (fovCachePos != pos || fovCacheSighted != (sighted ? 1 : 0)
				|| fovCacheBlockRev != Dungeon.level.losBlockingRev || fovCacheSmokeVol != smokeVol){
			Dungeon.level.updateFieldOfView( this, fieldOfView );
			fovCachePos = pos;
			fovCacheSighted = sighted ? 1 : 0;
			fovCacheBlockRev = Dungeon.level.losBlockingRev;
			fovCacheSmokeVol = smokeVol;
		}

		//throw any items that are on top of an immovable char
		if (properties().contains(Property.IMMOVABLE)){
			throwItems();
		}
		return false;
	}

	protected void throwItems(){
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null && heap.type == Heap.Type.HEAP
				&& !(heap.peek() instanceof Tengu.BombAbility.BombItem)
				&& !(heap.peek() instanceof Tengu.ShockerAbility.ShockerItem)) {
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int n : PathFinder.NEIGHBOURS8){
				if (Dungeon.level.passable[pos+n]){
					candidates.add(pos+n);
				}
			}
			if (!candidates.isEmpty()){
				Dungeon.level.drop( heap.pickUp(), Random.element(candidates) ).sprite.drop( pos );
			}
		}
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public boolean canInteract(Char c){
		if (Dungeon.level.adjacent( pos, c.pos )){
			return true;
		} else if (c instanceof Hero
				&& alignment == Alignment.ALLY
				&& !hasProp(this, Property.IMMOVABLE)
				&& Dungeon.level.distance(pos, c.pos) <= 2*Dungeon.hero.pointsInTalent(Talent.ALLY_WARP)){
			return true;
		} else if (c instanceof Hero
				&& alignment == Alignment.ALLY
				&& !hasProp(this, Property.IMMOVABLE)
				&& ((Hero) c).heroClass == HeroClass.ELEMENTAL_ELF
				&& ((Hero) c).pointsInTalent(Talent.EF_SWAP) > 0
				&& Dungeon.level.distance(pos, c.pos) <= ((Hero) c).pointsInTalent(Talent.EF_SWAP)){
			//元素精灵·移形换位：可在 1/2/3 范围内与友军互换位置
			return true;
		} else {
			return false;
		}
	}
	
	//swaps places by default
	public boolean interact(Char c){

		//don't allow char to swap onto hazard unless they're flying
		//you can swap onto a hazard though, as you're not the one instigating the swap
		if (!Dungeon.level.passable[pos] && !c.flying){
			return true;
		}

		//can't swap into a space without room
		if (properties().contains(Property.LARGE) && !Dungeon.level.openSpace[c.pos]
			|| c.properties().contains(Property.LARGE) && !Dungeon.level.openSpace[pos]){
			return true;
		}

		//we do a little raw position shuffling here so that the characters are never
		// on the same cell when logic such as occupyCell() is triggered
		int oldPos = pos;
		int newPos = c.pos;

		//can't swap or ally warp if either char is immovable
		if (hasProp(this, Property.IMMOVABLE) || hasProp(c, Property.IMMOVABLE)){
			return true;
		}

		//warp instantly with allies in this case
		if (c == Dungeon.hero && Dungeon.hero.hasTalent(Talent.ALLY_WARP)){
			PathFinder.buildDistanceMap(c.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null));
			if (PathFinder.distance[pos] == Integer.MAX_VALUE){
				return true;
			}
			pos = newPos;
			c.pos = oldPos;
			//传奇天赋：大地苏醒——盟友换位属于"换位"而非"位移"（已裁决排除），
			//抑制包裹避免 appear() 统一入口把英雄换位误记为位移
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker.suppressBegin();
			try {
				ScrollOfTeleportation.appear(this, newPos);
				ScrollOfTeleportation.appear(c, oldPos);
			} finally {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker.suppressEnd();
			}
			Dungeon.observe();
			GameScene.updateFog();
			return true;
		}

		//can't swap places if one char has restricted movement
		if (paralysed > 0 || c.paralysed > 0 || rooted || c.rooted
				|| buff(Vertigo.class) != null || c.buff(Vertigo.class) != null){
			return true;
		}

		//元素精灵·移形换位：可在 1/2/3 范围内与友军互换位置，且不消耗回合
		boolean elfSwap = c == Dungeon.hero
				&& Dungeon.hero.heroClass == HeroClass.ELEMENTAL_ELF
				&& Dungeon.hero.pointsInTalent(Talent.EF_SWAP) > 0
				&& Dungeon.level.distance(pos, c.pos) <= Dungeon.hero.pointsInTalent(Talent.EF_SWAP);

		//2格及以上：瞬移互换（与"盟友传送"同表现；不消耗回合）
		if (elfSwap && Dungeon.level.distance(pos, c.pos) > 1){
			//与盟友传送相同的可达性校验：目标格必须可从英雄处走到
			PathFinder.buildDistanceMap(c.pos, BArray.or(Dungeon.level.passable, Dungeon.level.avoid, null));
			if (PathFinder.distance[pos] == Integer.MAX_VALUE){
				return true;
			}
			pos = newPos;
			c.pos = oldPos;
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker.suppressBegin();
			try {
				ScrollOfTeleportation.appear(this, newPos);
				ScrollOfTeleportation.appear(c, oldPos);
			} finally {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker.suppressEnd();
			}
			Dungeon.observe();
			GameScene.updateFog();
			return true;
		}

		c.pos = oldPos;
		moveSprite( oldPos, newPos );
		move( newPos );

		c.pos = newPos;
		c.sprite.move( newPos, oldPos );
		c.move( oldPos );
		
		//元素精灵·移形换位：相邻互换也不消耗回合
		if (!elfSwap) {
			c.spend( 1 / c.speed() );
		}

		if (c == Dungeon.hero){
			if (!elfSwap && Dungeon.hero.subClass == HeroSubClass.FREERUNNER){
				Buff.affect(Dungeon.hero, Momentum.class).gainStack();
			}

			//移形换位为即时行动：不置 busy，英雄可立即再次行动
			if (!elfSwap) {
				Dungeon.hero.busy();
			}
		}
		
		return true;
	}
	
	protected boolean moveSprite( int from, int to ) {
		
		//惊天大变（观察者防守）：上帝视角下视野外的移动也走平滑动画，而不是瞬移
		if (sprite.isVisible() && sprite.parent != null
				&& (Dungeon.level.heroFOV[from] || Dungeon.level.heroFOV[to]
					|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(from)
					|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(to))) {
			sprite.move( from, to );
			return true;
		} else {
			sprite.turnTo(from, to);
			sprite.place( to );
			return true;
		}
	}

	public void hitSound( float pitch ){
		Sample.INSTANCE.play(Assets.Sounds.HIT, 1, pitch);
	}

	public boolean blockSound( float pitch ) {
		return false;
	}
	
	protected static final String POS       = "pos";
	protected static final String PREV_POS  = "prev_pos";
	protected static final String TAG_HP    = "HP";
	protected static final String TAG_HT    = "HT";
	protected static final String TAG_SHLD  = "SHLD";
	protected static final String BUFFS	    = "buffs";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		
		super.storeInBundle( bundle );
		
		bundle.put( POS, pos );
		bundle.put( PREV_POS, previousPos );
		bundle.put( TAG_HP, HP );
		bundle.put( TAG_HT, HT );
		bundle.put( BUFFS, buffs );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		
		super.restoreFromBundle( bundle );
		
		pos = bundle.getInt( POS );
		previousPos = bundle.getInt( PREV_POS );
		HP = bundle.getInt( TAG_HP );
		HT = bundle.getInt( TAG_HT );
		
		for (Bundlable b : bundle.getCollection( BUFFS )) {
			if (b != null) {
				((Buff)b).attachTo( this );
			}
		}
	}

	final public boolean attack( Char enemy ){
		//空无之拳（2026-11-19）：标记本次完整近战攻击窗口，供 Char.damage 区分近战/非近战
		boolean prev = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.voidFistMeleeWindow;
		if (this == Dungeon.hero) {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.voidFistMeleeWindow = true;
		}
		try {
			return attack(enemy, 1f, 0f, 1f);
		} finally {
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.voidFistMeleeWindow = prev;
		}
	}
	
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {

		if (enemy == null) return false;
		if (GemBuffs.isInTornado(this) || GemBuffs.isInTornado(enemy)) return false;
		if (GemBuffs.SupremeBarrier.blocksDirectAttack(this)) return false;

		//巨手机器人擒抱：被抓住的单位无法进行任何攻击（近战/远程/普通攻击统一入口）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab.class) != null) {
			return false;
		}

		//牢笼天赋（2026-11-14）：被牢笼禁锢的单位无法释放主动技能——非相邻攻击（远程/技能类）直接取消。
		//相邻普攻不受影响。attack 是全部攻击结算的统一入口（近战/远程 zap/特殊技能攻击均汇聚于此），
		//在此收口可覆盖法师火球、DM-100 电击等绝大多数怪物主动技能；不经过 attack 的纯召唤/地形类
		//技能不受影响（该类技能无统一入口）。
		if (this instanceof Mob
				&& Dungeon.level != null
				&& !Dungeon.level.adjacent( pos, enemy.pos )
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.CageBuff.class ) != null) {
			return false;
		}

		//场景物品（冰块 / 监狱守卫等 Property.BUILDING 单位，2026-11-03 玩家设定）：
		//本次攻击一律按"无攻击特效段"结算——武器/饰品/护甲/附魔等挂在物品上的命中钩子全部不触发。
		final boolean sceneProp = Char.hasProp( enemy, Property.BUILDING );
		final boolean noProcs = suppressAttackProc || sceneProp;
		final ChessKit attackerKit = noProcs ? null : ChessKit.of(this);
		final ChessKit defenderKit = ChessKit.of(enemy);
		final boolean chessMelee = attackerKit != null && (Dungeon.level.adjacent(pos, enemy.pos)
				|| (!com.shatteredpixel.shatteredpixeldungeon.ChessUnit.isRangedKind(((Mob) this).chessUnit.kind)
					&& Dungeon.level.distance(pos, enemy.pos) <= 1 + attackerKit.extraReach((Mob) this)));
		if (attackerKit != null && ((Mob) this).isChessOpponent(enemy)) attackerKit.beforeAttack((Mob) this, enemy);

		//骑士·冲锋：本次近战 +2/+3 距离并冲刺到目标相邻格
		if (this == Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.onAttackStart((Hero)this, enemy);
		}

		//黑暗骑士之甲·夺舍之力：敌方单位"发起攻击"英雄即视为战斗事件（无论命中与否）
		if (enemy instanceof Hero && alignment == Alignment.ENEMY){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor
					.onHeroAttackedByEnemy( (Hero) enemy, this );
		}

		//传奇天赋：破碎时钟（首次对每个敌人的攻击不消耗回合）
		if (this == Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.crackedClockOnAttack( (Hero)this, enemy );
		}

		//传奇天赋：迅捷步伐（发起攻击即叠加 10 层，无论命中与否；覆盖近战与投掷/弓射——shoot 委托 attack）
		if (this == Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onAttack( (Hero)this );
		}
		
		//惊天大变（观察者防守）：上帝视角下全图的战斗都出飘字（sees() 非该模式恒 false）
		boolean visibleFight = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[enemy.pos]
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(pos)
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(enemy.pos);

		//决斗家：破绽打击（正对破绽侧近战攻击必定命中，跳过命中判定）
		boolean openingForcedHit = false;
		if (this == Dungeon.hero){
			openingForcedHit = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistTalentFuncs.isForcedHitOnOpening((Hero)this, enemy);
		}

		//宝可梦模式·啃咬：宠物/野怪下一击必定命中（瞬态标记，只消费一次）
		boolean petForcedHit = (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) this).consumeGuaranteedHit())
				|| (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this).consumePokeGuaranteedHit());

		// Keep this observation local: counter-attacks may resolve before the main packet.
		HitTrace ledger = DamageStats.start(this, enemy);
		if (enemy.isInvulnerable(getClass())) {

			if (visibleFight) {
				enemy.sprite.showStatus( CharSprite.POSITIVE, Messages.get(this, "invulnerable") );

				Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1f, Random.Float(0.96f, 1.05f));
			}

			return false;

		} else if (openingForcedHit || petForcedHit || hit( this, enemy, accMulti, false, ledger, false )) {
			if (ledger != null && (openingForcedHit || petForcedHit)) ledger.reason = HitTrace.FORCED;
			KindOfWeapon activeWeapon = this == Dungeon.hero ? Dungeon.hero.belongings.attackingWeapon() : null;
			boolean qinggang = activeWeapon instanceof QinggangSword;
			boolean sonic = activeWeapon instanceof Lyre && ((Lyre) activeWeapon).isResolving();
			boolean ignoresPhysicalDefense = qinggang || sonic;
			boolean triangular = activeWeapon instanceof TriangularDagger;
			float sharpEdgeIgnore = com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SharpEdge
					.ignoreFraction( this, activeWeapon );

			int drRaw = Math.round(enemy.drRoll() * AscensionChallenge.statModifier(enemy)
					* (enemy instanceof Mob
						? com.shatteredpixel.shatteredpixeldungeon.DarknessMode.defenseMul( ((Mob)enemy).darkStage )
						: 1f));
			//BOSS词条（词条挑战）：更强的免疫——防御翻倍
			drRaw = Math.round(drRaw * com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.drMultiplier( enemy ));
			//怪物词条·防御增幅（普通/稀有怪物：区间下限+a、上限+b；每次受击掷点）
			if (enemy instanceof Mob){
				drRaw += com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.defenseBonusRoll( enemy );
				//绝命精英·稀有怪史诗级加强：最大防御 +1~6（2026-11-08 玩家口径）
				drRaw += ((Mob)enemy).eliteDefenseBonus;
			}
			//宝可梦模式·硬化：只抬高防御上限（原 drRoll + 0~bonus）
			drRaw += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.HardenArmor.rollBonus( enemy );
			//宝可梦模式·等级 DR 上限 + 性格防御乘区
			drRaw += Random.Int( 0,
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
							.levelDrBonus( enemy ) );
			drRaw = Math.round( drRaw * com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
					.defenseMultiplier( enemy ) );
			//永冻深冰：冰冻期间防御 +50%
			drRaw = Math.round( drRaw
					* com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.drMultiplier( enemy ) );
			//家园腐蚀药水：腐蚀暴露期间防御 -30%
			drRaw = Math.round( drRaw
					* com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CorrosiveExposure.drMultiplier( enemy ) );
			//家园沼泽巨兽：攻击无视目标防御
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SwampBeast){
				drRaw = 0;
			}
			int dr = drRaw;
			if (defenderKit != null) dr += defenderKit.armor((Mob) enemy, true);
            if (defenderKit!=null) dr=com.shatteredpixel.shatteredpixeldungeon.ChessFields.armor((Mob)enemy,dr);
			//地牢之弈·青釭剑：攻击无视敌人 50% 防御
			if (attackerKit != null && attackerKit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.QINGGANG_SWORD)) {
				dr = Math.max(0, Math.round(dr * 0.5f));
			}

			if (this == Dungeon.hero || enemy == Dungeon.hero) {
				GemBuffs.notifyCombatActivity(Dungeon.hero);
			}

			//变怪物挑战·蛇王·锐利之牙：空手攻击无视目标 10%/20% 防御（按比例削减 DR）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
				float sharp = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.sharpFangDrMultiplier( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
				if (sharp != 1f){
					dr = Math.max( 0, Math.round( dr * sharp ) );
				}
				if ((((Hero) this).belongings.weapon == null
						|| com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed((Hero) this))
						&& GemEffects.hasWhiteLv3Ignore((Hero) this)) {
					dr = Math.max(0, Math.round(dr * 0.85f));
				}
			}

			//锋刃附魔：攻击无视目标一定比例防御（10% ~ 100%）
			if (sharpEdgeIgnore > 0f && !ignoresPhysicalDefense) {
				dr = Math.max(0, Math.round(dr * (1f - sharpEdgeIgnore)));
			}

			//最终之地·黑暗战甲：近战普攻无视目标 35% 防御（按比例削减目标当次 DR）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor) {
				dr = Math.max(0, Math.round(dr * (1f
						- com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkWarArmor.ARMOR_PIERCE)));
			}

			//精准撕裂者·破甲：本回合内每次命中叠加 20% 破甲（按比例削减目标当次 DR）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper) {
				float mobBreakPct = ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper) this).armorBreakPct();
				if (mobBreakPct > 0f) {
					dr = Math.max(0, Math.round(dr * (1f - mobBreakPct)));
				}
			}

			//成长武器：无防御判定（敌人该轮护甲减免值为0）+ 穿甲
			boolean growthNoDefense = false;
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear gspear = null;
			if (this instanceof Hero){
				gspear = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear.equippedGrowthSpear((Hero)this);
				if (gspear != null){
					growthNoDefense = (drRaw == 0);
					if (gspear.effLvl() >= 5){
						dr = Math.max(0, dr - 2);
					}
				}
			}

			//铁三叉戟[三个尖刺]：无防御判定（同成长之矛：敌人该轮护甲减免值为0）
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident itrid = null;
			boolean tridentNoDefense = false;
			if (this instanceof Hero){
				itrid = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident.attackingTrident((Hero)this);
				if (itrid != null){
					//每次攻击先复位标记，未命中/被拦截时不会残留
					itrid.pendingNoDefense = false;
					tridentNoDefense = (drRaw == 0);
				}
			}

			//马来剑[弯刃折磨]：无防御判定（同成长之矛：敌人该轮护甲减免值为0）
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword malaySword = null;
			boolean malayNoDefense = false;
			if (this instanceof Hero){
				malaySword = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword.attackingMalaySword((Hero)this);
				if (malaySword != null){
					//每次攻击先复位标记，未命中/被拦截时不会残留
					malaySword.pendingNoDefense = false;
					malayNoDefense = (drRaw == 0);
				}
			}

			//锯刃血剑[血刃]：无防御判定（同成长之矛/马来剑：敌人该轮护甲减免值为0）
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword bloodSword = null;
			boolean bloodNoDefense = false;
			if (this instanceof Hero){
				bloodSword = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.attackingBloodSword((Hero)this);
				if (bloodSword != null){
					bloodSword.pendingNoDefense = false;
					bloodNoDefense = (drRaw == 0);
				}
			}
			
			if (this instanceof Hero){
				Hero h = (Hero)this;
				if (h.belongings.attackingWeapon() instanceof MissileWeapon
						&& !((MissileWeapon) h.belongings.attackingWeapon()).spawnedForEffect
						&& h.subClass == HeroSubClass.SNIPER
						&& !Dungeon.level.adjacent(h.pos, enemy.pos)){
					dr = 0;
				}

				//忍者飞刀[暗影猎杀]：隐身状态下投掷该武器时附加 +2 穿甲
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife
						&& h.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class) != null){
					dr = Math.max(0, dr - 2);
				}

				//巨型双刃斧：附带穿甲（忽视目标部分护甲，数值随武器等级成长）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe){
					dr = Math.max(0, dr - ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe)
							h.belongings.attackingWeapon()).armorPierce());
				}

				//金弯刀：附带 +2 穿甲（忽视目标部分护甲，固定值）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar){
					dr = Math.max(0, dr - ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar)
							h.belongings.attackingWeapon()).armorPierce());
				}

				//海盗弯刀：自带穿甲（1点，每3级+1，至多4点）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar){
					dr = Math.max(0, dr - ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar)
							h.belongings.attackingWeapon()).armorPierce());
				}

				//精钢砍刀[破甲锋刃]：无视目标 25% 防御（按比例削减 DR）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete){
					dr = Math.max(0, Math.round(dr * (1f
							- com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.ARMOR_BREAK_PERCENT)));
				}

				//华山力斧：无视目标 80% 防御（按比例削减 DR）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe){
					dr = Math.max(0, Math.round(dr * (1f
							- com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe.ARMOR_BREAK_PERCENT)));
				}

				//电磁枪系（2026-10-27）：链伤害为魔法伤害，完全无视目标护甲（DR 置 0）
				if (h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun){
					dr = 0;
				}

				//强化石·盗贼方向B【刺客】：盗贼直觉替换为破甲（+1/+2，目标生命 <50% 时再额外 +1/+2）
				dr = Math.max(0, dr - com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs
						.assassinArmorPierce(h, enemy));

				//词条挑战：穿甲增幅（忽视目标部分护甲；仅英雄本人的装备）
				if (h == Dungeon.hero){
					dr = Math.max(0, dr - com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
							.armorPen(h.belongings.attackingWeapon()));
				}

				//剑仙·悟性：穿甲 +0.5/层（DR 为整数，按累计值四舍五入）
				if (h == Dungeon.hero){
					dr = Math.max(0, dr - com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
							.JianXianTalentFuncs.insightArmorPierce(h));
				}

				//词条挑战：破甲（按百分比无视目标防御；仅作用于本次武器本体伤害，附伤/法术不受影响）
				if (h == Dungeon.hero){
					int breakPct = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
							.armorBreak(h.belongings.attackingWeapon());
					if (breakPct != 0){
						//比例钳制 [-100%, 100%]：正值削减 DR，负值提升 DR，防异常
						float p = Math.max(-1f, Math.min(1f, breakPct / 100f));
						dr = Math.max(0, Math.round(dr * (1f - p)));
					}
				}

				//开天双刃巨斧：无视50%防御（2026-11-03，在其后追加同口径百分比削减）
				if (h == Dungeon.hero
						&& h.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
					dr = Math.max(0, Math.round(dr * (1f - com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.ARMOR_IGNORE_PCT)));
				}

				if (h.buff(MonkEnergy.MonkAbility.UnarmedAbilityTracker.class) != null){
					dr = 0;
				}
			}
			
			//we use a float here briefly so that we don't have to constantly round while
			// potentially applying various multiplier effects
			float dmg;
			Preparation prep = buff(Preparation.class);
			if (prep != null){
				dmg = prep.damageRoll(this);
				if (this == Dungeon.hero && Dungeon.hero.hasTalent(Talent.BOUNTY_HUNTER)) {
					Buff.affect(Dungeon.hero, Talent.BountyHunterTracker.class, 0.0f);
				}
			} else {
				dmg = sonic ? ((Lyre) activeWeapon).damageRoll(this) : damageRoll();
			}

			//地牢对弈（2026-12-01）：棋子使用原版怪物本体，但普通攻击伤害统一按棋子攻击值结算，
			//保留星级成长；各怪物的原版特性（远程弹道/技能）仍按其自身逻辑运行。
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				com.shatteredpixel.shatteredpixeldungeon.ChessUnit chessUnit =
						((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this).chessUnit;
				if (chessUnit != null && (!(this instanceof ChessBossMob)
						|| !((ChessBossMob) this).usesOriginalStats())){
					int roll = Random.NormalIntRange(
							Math.max(1, chessUnit.attackMin),
							Math.max(1, chessUnit.attackMax));
					roll += Math.max(0, ((Mob) this).chessAttackBonus());
					dmg = Math.max( 1, roll * ((Mob) this).chessAttackMultiplier() );
				}
			}

			if (attackerKit != null) dmg = attackerKit.attackRoll((Mob) this, chessMelee);
			Lyre.SonicWeakness sonicWeakness = buff(Lyre.SonicWeakness.class);
			if (sonicWeakness != null) dmg = Math.max(0, dmg - sonicWeakness.layers());
			int chessAttackRoll = Math.round(dmg);
			if (ledger != null) {
				ledger.strike = true;
				ledger.raw = chessAttackRoll;
			}
			//隐藏设定：BOSS/次级BOSS 随玩家武器成长的攻击加成（Mob.applyBossEquipmentScaling 结算）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m =
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this;
				if (m.bossScaleDmgMax > 0){
					dmg += Random.NormalIntRange( m.bossScaleDmgMin, m.bossScaleDmgMax );
				}
			}

			//超级饰品·黑暗护符：被削弱的怪物攻击力下降
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.NerfBuff nerf =
						buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.NerfBuff.class);
				if (nerf != null && nerf.atk > 0){
					dmg = Math.max(1f, dmg - nerf.atk);
				}
			}

			//新手楼层属性调整（2026-11-05）：新手前3局主线楼层怪物伤害结算削减
			//（BOSS 掷点-3 / 6~9 与 11~14 层全体×0.8 / 次级BOSS×0.7；保底 1，先于 dmgMulti 乘区）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
					&& this.alignment == Alignment.ENEMY){
				dmg = com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.adjustDamage(
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this, dmg );
			}

			dmg = dmg*dmgMulti;

			//宝可梦模式野怪特性：大力士 +15%、蓄能/闪火期间攻击 +10%
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildMonsterTraits
						.attackMultiplier( (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this );
			}

			//宝可梦模式·性格/等级：攻击力乘区 + 野怪等级攻击加成
			dmg += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
					.levelDamageBonus( this );
			dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
					.attackMultiplier( this );

			//传奇天赋·巨人杀手：仅武器攻击（近战/投掷/弓）对敌对怪物按最大生命值差增/减伤
			if (this == Dungeon.hero && dmg > 0f){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.giantSlayerDamageMultiplier( (Hero)this, enemy );
			}

			//变怪物挑战·狙击守卫·远射手：投掷物按距离增伤（相邻=1格无加成；弓/箭不算投掷物）
			if (this == Dungeon.hero && dmg > 0f && Dungeon.hero.belongings != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.isSniperThrownItem( Dungeon.hero.belongings.attackingWeapon() )){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.sniperDistanceDamageMultiplier( Dungeon.hero, enemy );
			}

			//强化石·女猎手艺术家「狙击」：大狙按与目标距离增伤（+1 每2格+1 / +2 每格+2 / +3 每格+10%本次伤害）
			if (this == Dungeon.hero && dmg > 0f
					&& com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist( Dungeon.hero )
					&& Dungeon.hero.belongings != null
					&& Dungeon.hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.SpiritArrow){
				dmg += com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
						.sniperBonus( Dungeon.hero, enemy, dmg );
			}

			//召唤物戒指：召唤物攻击增幅（同时提升最小/最大伤害；先于护甲结算）
			//统一走 AttackPower（攻击力属性统一层）⇒ 与信息面板 WndInfoMob 同源
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.applySummonBonus( this, dmg );

			//词条挑战：暴击（仅近战/投掷武器；倍率 = 1.5 + 暴击倍数）
			if (this instanceof Mob) {
				((Mob) this).chessPrepareAttack(enemy);
			}
			boolean affixCrit = false;
			//地牢之弈·暗杀之刃：近战打破隐身的一击提升 20% 伤害
			if (chessMelee && attackerKit != null && this.invisible > 0
					&& attackerKit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.ASSASSINS_BLADE)) {
				dmg *= 1.20f;
			}
			if (attackerKit != null && attackerKit.critical((Mob) this)) {
				dmg *= attackerKit.criticalMultiplier((Mob) this, defenderKit);
				affixCrit = true;
			}
			if (this == Dungeon.hero && dmg > 0f){
				com.shatteredpixel.shatteredpixeldungeon.items.Item critWep = Dungeon.hero.belongings.attackingWeapon();
				boolean meleeOrThrow = critWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
						|| critWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
				//悟心之拳·无躁（2026-11-22）：空手时 attackingWeapon 为 null，原判定会整段跳过暴击，
				//导致面板显示的 +25% 暴击率不生效；空手且已获得「无躁」时同样进入暴击判定。
				if (!meleeOrThrow && critWep == null
						&& com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce
								.fightingUnarmed( Dungeon.hero )
						&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
								.mindFistCritBonus() > 0f){
					meleeOrThrow = true;
				}
				//潜伏药水：空手近战同样属于「近战攻击」，需进入暴击判定
				if (!meleeOrThrow && critWep == null
						&& Dungeon.hero.invisible > 0
						&& Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LurkingInvisibility.class ) != null
						&& Dungeon.hero.belongings != null
						&& Dungeon.hero.belongings.thrownWeapon == null){
					meleeOrThrow = true;
				}
				if (meleeOrThrow){
					//变怪物挑战·雪原哥布林·敲头：锤类武器在命中判定前掷点（命中则本次必定暴击）
					boolean forcedCrit = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.goblinHammerStunPreRoll( Dungeon.hero );
					//潜伏药水：隐身状态下以近战攻击解除隐身 → 该次近战必定暴击（投掷不触发）
					if (!forcedCrit
							&& Dungeon.hero.invisible > 0
							&& Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LurkingInvisibility.class ) != null
							&& Dungeon.hero.belongings != null
							&& Dungeon.hero.belongings.thrownWeapon == null){
						forcedCrit = true;
					}
					//开天双刃巨斧：本次生效防御（无视50%后）低于5 → 必定暴击（2026-11-03）
					if (!forcedCrit
							&& Dungeon.hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe
							&& dr < com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.CRIT_DR_THRESHOLD){
						forcedCrit = true;
					}
					//强化石·女猎手艺术家「4的艺术」：每3次大狙攻击后下次必定暴击
					if (!forcedCrit && com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
							.consumeArtistCrit( Dungeon.hero )){
						forcedCrit = true;
					}
					//玩家「属性里的暴击」= 武器词条暴击率 + 传奇天赋·种子暴击 +35%（上限 100%）
					float critChance = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
							.playerCritChance(critWep);
					float critMult = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
							.critMultiplier(critWep);
					if (forcedCrit || (critChance > 0f && Random.Float() < critChance)){
						affixCrit = true;
						if (ledger != null) {
							ledger.beforeCrit = Math.round(dmg);
							ledger.critFactor = critMult;
						}
						dmg *= critMult;
						if (ledger != null) ledger.afterCrit = Math.round(dmg);
						//狙击守卫·AWM +2：暴击后清空累计层数（仅投掷物）
						if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
								.isSniperThrownItem( critWep )){
							com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
									.onSniperCrit( Dungeon.hero );
						}
						//狙击守卫·爆头：暴击时 5% 概率超级暴击（暴击倍率翻倍；BOSS +1 无效 / +2 减半）
						int headshotLv = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
								.levelOf( Dungeon.hero,
										com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent.SNIPER_HEADSHOT );
						if (headshotLv > 0
								&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
										.isSniperThrownItem( critWep )
								&& Random.Float() < 0.05f){
							boolean boss = Char.hasProp( enemy, Property.BOSS );
							if (!boss || headshotLv >= 2){
								//“暴击倍率翻倍”：在已结算的暴击伤害上再 ×2；
								//对 BOSS +2 效果降低 50% → 再 ×1.5（= 总暴击倍率 ×1.5 而非 ×2）
								dmg *= boss ? 1.5f : 2f;
								GLog.p( "爆头：超级暴击！" );
							}
						}
					}
				}
				//暴君之刃：非暴击攻击伤害 -10%，每级再 -5%（0~3 级：-10%/-15%/-20%/-25%）
				if (!affixCrit
						&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket.installed()
						&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket.appliesTo( critWep )){
					dmg *= com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket
							.nonCritDamageMultiplier();
				}
			}

			//变怪物挑战·临死温暖「狂暴」：攻击 ×1.25（内部自判 Buff 存在；非本挑战恒 1f）
			float warmthAtk = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.warmthBerserkAttackMultiplier( this );
			if (warmthAtk != 1f){
				dmg *= warmthAtk;
			}
			//观察者模式·超级AI（2026-10-31）：AI 攻击力 +20%（非本挑战恒为 1 倍）
			if (this == Dungeon.hero){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAIAttackMultiplier();
			}
			//强化石：被强化怪物的攻击加成（+3~+6 伤害，随楼层线性至多再 +100%）
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff.applyDamageBonus( this, dmg );

			//黑暗降临：黑暗怪攻击力随本层阶数成长（普通怪 darkStage=0，恒 1 倍）
			if (this instanceof Mob){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.DarknessMode.attackMul( ((Mob)this).darkStage );
			}

			//成长武器[7级]：对无防御（护甲减免值为0）的敌人 +45% 伤害
			if (gspear != null && growthNoDefense && gspear.effLvl() >= 7){
				dmg *= 1.45f;
			}

			//铁三叉戟[三个尖刺]：对无防御的敌人 +10%（每级+5%）；置位标记供 proc 结算流血（金三叉戟）
			if (itrid != null && tridentNoDefense){
				dmg *= itrid.noDefenseMultiplier();
				itrid.pendingNoDefense = true;
			}

			//马来剑[弯刃折磨]：置位标记供 proc 施加流血（原版流血，强度随等级）
			if (malaySword != null && malayNoDefense){
				malaySword.pendingNoDefense = true;
			}

			//锯刃血剑[血刃]：置位标记供 proc 施加流血（无防御命中时）
			if (bloodSword != null && bloodNoDefense){
				bloodSword.pendingNoDefense = true;
			}

			//带盾目标增/减伤：精钢砍刀 +10%、锯刃血剑 -35%
			//（"带盾"=有护盾Buff 或手持盾类武器，二者不叠加；同一武器只判定一次）
			if (this instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.items.Item shieldWep =
						((Hero)this).belongings.attackingWeapon();
				if (shieldWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete
						|| shieldWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword){
					if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.targetShielded(enemy)){
						if (shieldWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete){
							dmg *= 1f + com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete.SHIELD_DAMAGE_BONUS;
						} else {
							dmg *= 1f - com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword.SHIELD_DAMAGE_PENALTY;
						}
					}
				}
			}

			//爪类武器：对持盾单位（拥有实体盾牌池的怪，不含仅有护盾Buff者）减伤；
			//多爪铁琥对无防御敌人 +30% 并标记流血（供 proc 结算）
			if (this instanceof Hero){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon claw =
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.equippedClaw((Hero)this);
				if (claw != null){
					claw.pendingNoDefense = false;
					if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.isShieldBearer(enemy)){
						dmg *= (1f - claw.shieldPenalty());
					}
					float clawNdb = claw.noDefenseBonusPct();
					if (clawNdb > 0f && drRaw == 0){
						dmg *= (1f + clawNdb);
						claw.pendingNoDefense = true;
					}
				}
			}

			//flat damage bonus is affected by multipliers
			dmg += dmgBonus;

			if (enemy.buff(GuidingLight.Illuminated.class) != null){
				enemy.buff(GuidingLight.Illuminated.class).detach();
				if (this == Dungeon.hero && Dungeon.hero.hasTalent(Talent.SEARING_LIGHT)){
					if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.isClericHealer(Dungeon.hero)){
						//强化石·牧师方向A【治愈牧师】：追加固定火焰伤害，并获得护盾（血量<50%改为治疗）
						com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs
								.onSearingLightHit(Dungeon.hero, enemy);
					} else if (!com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.isClericMoonSect(Dungeon.hero)){
						//原版灼热之光（未用强化石 / 其它职业）；方向B【月影教派】下该天赋已被暗影法球替换，不保留此附伤
						dmg += 1 + 2*Dungeon.hero.pointsInTalent(Talent.SEARING_LIGHT);
					}
				}
				if (this != Dungeon.hero && Dungeon.hero.subClass == HeroSubClass.PRIEST){
					enemy.damage(5+Dungeon.hero.lvl, GuidingLight.INSTANCE);
				}
			}

			Berserk berserk = buff(Berserk.class);
			if (berserk != null) dmg = berserk.damageFactor(dmg);

			//强化石·战士×狂战士「愤怒」：击杀叠层的伤害增幅（10%/层，封顶50%）
			if (this == Dungeon.hero){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
						.damageAmp( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
			}

			if (buff( Fury.class ) != null) {
				dmg *= 1.5f;
			}

			if (buff( PowerOfMany.PowerBuff.class) != null){
				if (buff( BeamingRay.BeamingRayBoost.class) != null
					&& buff( BeamingRay.BeamingRayBoost.class).object == enemy.id()){
					dmg *= 1.3f + 0.05f*Dungeon.hero.pointsInTalent(Talent.BEAMING_RAY);
				} else {
					dmg *= 1.25f;
				}
			}

			for (ChampionEnemy buff : buffs(ChampionEnemy.class)){
				dmg *= buff.meleeDamageFactor();
			}

			dmg *= AscensionChallenge.statModifier(this);

			//friendly endure（buff()为精确类匹配，miss时用instanceof兜底以命中mob版忍耐子类）
			Endure.EndureTracker endure = buff(Endure.EndureTracker.class);
			if (endure == null) {
				for (Endure.EndureTracker t : buffs(Endure.EndureTracker.class)) {
					endure = t;
					break;
				}
			}
			if (endure != null) dmg = endure.damageFactor(dmg);

			//enemy endure
			endure = enemy.buff(Endure.EndureTracker.class);
			if (endure == null) {
				for (Endure.EndureTracker t : enemy.buffs(Endure.EndureTracker.class)) {
					endure = t;
					break;
				}
			}
			if (endure != null){
				dmg = endure.adjustDamageTaken(dmg);
			}

			if (enemy.buff(ScrollOfChallenge.ChallengeArena.class) != null){
				dmg *= 0.67f;
			}

			if (Dungeon.hero.alignment == enemy.alignment
					&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
					&& (Dungeon.level.distance(enemy.pos, Dungeon.hero.pos) <= 2 || enemy.buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)){
				dmg *= 0.9f - 0.1f*Dungeon.hero.pointsInTalent(Talent.AURA_OF_PROTECTION);
			}

			if (enemy.buff(MonkEnergy.MonkAbility.Meditate.MeditateResistance.class) != null){
				dmg *= 0.2f;
			}

			//亡灵灯笼[吸取]：被吸取的单位在 2 回合内造成的攻击伤害为 0
			if ( buff( com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern.DrainZero.class ) != null ){
				dmg = 0;
			}

			if ( buff(Weakness.class) != null ){
				dmg *= 0.67f;
			}

			//剑仙·千万剑决「破晓打击」：每层降低目标造成的攻击伤害（至多 10 层 / 80%）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DawnStrike dawnStrike =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DawnStrike.class );
			if (dawnStrike != null){
				dmg *= 1f - dawnStrike.total();
			}

			//黑暗之剑·查理的低语：攻击力减少 20%（与 Weakness 同一结算通道）
			if ( buff(AttackDownBuff.class) != null ){
				dmg *= 0.8f;
			}

			//BOSS词条（词条挑战）：真实刀刃——追加 25% 真实伤害（不经过护甲；护甲只作用于本体的正常伤害）
			int bossTrueBladePart = 0;
			if (this instanceof Mob && dmg > 0f){
				bossTrueBladePart = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.trueBladePart( (Mob)this, dmg );
			}
			//变怪物挑战·狙击守卫·大人时代变了 +2：免费首投伏击 → 追加 20% 真实伤害
			int sniperAmbushPart = 0;
			if (this == Dungeon.hero && dmg > 0f && Dungeon.hero.belongings != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.sniperAmbushEligible( Dungeon.hero, enemy, Dungeon.hero.belongings.attackingWeapon() )){
				sniperAmbushPart = Math.max( 1, Math.round( dmg * 0.2f ) );
			}
			//词条挑战：召唤物增幅——被增幅的召唤物攻击 +50%
			if (this instanceof Mob){
				dmg *= com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.summonDamageMultiplier( this );
			}
			//怪物词条·攻击力增幅（普通/稀有怪物：区间最小/最大端各加一个掷值；伤害已被清零时不再追加）
			if (this instanceof Mob && dmg > 0f){
				dmg += com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.attackBonusRoll( this );
			}

			//词条挑战：砍倒（斧类专属）——命中时附加"持武器者最大生命值 × X%"的伤害
			//计入本次命中：参与护甲减免与格挡（在 defenseProc 与 DR 结算之前）
			if (this == Dungeon.hero && dmg > 0f){
				int fellPct = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
						.fellPercent(Dungeon.hero.belongings.attackingWeapon());
				if (fellPct > 0){
					dmg += Math.round(HT * fellPct / 100f);
				}
			}
			//精准撕裂者·精准打击：命中时额外附带目标 5% 当前生命值的物理伤害
			//（计入本次攻击：参与护甲减免与格挡，与「砍倒」同一结算点）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper && dmg > 0f){
				dmg += Math.round(enemy.HP * 0.05f);
			}

			//持盾单位：每次攻击前重置「本次是否被盾牌完全格挡」标记（附伤判定见 Weapon.proc）
			if (triangular && (ShieldBuff.targetShielded(enemy) || ClawWeapon.isShieldBearer(enemy))) {
				dmg *= 0.5f;
			}
			if (enemy instanceof Mob){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool shieldPool =
						((Mob) enemy).shieldPool();
				if (shieldPool != null) shieldPool.resetMeleeBlockThisAttack();
			}
			//地牢之弈抗伤统计（2026-12-07）：记录防御/护盾结算前的原始伤害
			if (enemy instanceof Mob && ((Mob) enemy).chessUnit != null) {
				com.shatteredpixel.shatteredpixeldungeon.ChessStats.noteRaw(
						(Mob) enemy, Math.round(dmg),
						com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.PHYSICAL);
			}
			if (qinggang) {
				QinggangSword.breakShields(enemy);
				com.shatteredpixel.shatteredpixeldungeon.effects.QinggangCutFx.show(enemy);
			}
			// 实体盾在 defenseProc 就可能全挡，远程盾还会在 damageFromAttack 内格挡。
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool boardShield =
					defenderKit != null && enemy instanceof Mob ? ((Mob) enemy).shieldPool() : null;
			int poolBefore = boardShield == null ? 0 : boardShield.hp();
			if (this == Dungeon.hero && dmg > 0f) {
				dmg = GemEffects.applyWitherMultiplier((Hero) this, enemy, Math.round(dmg));
			}
			int effectiveDamage = sonic ? Math.round(dmg) : enemy.defenseProc( this, Math.round(dmg) );
			if (boardShield != null) ChessNewGear.convertBlock(this, (Mob) enemy, poolBefore - boardShield.hp());
			if (ledger != null) {
				ledger.preDefense = Math.round(dmg);
				ledger.postDefense = ledger.afterArmor = effectiveDamage;
				ledger.rawArmor = drRaw;
				ledger.armor = dr;
				ledger.bypass = ignoresPhysicalDefense;
			}
			//do not trigger on-hit logic if defenseProc returned a negative value
			if (effectiveDamage >= 0) {
				//奥斯坦重甲：被物理攻击命中即损耗1点耐久（含被完全挡下、伤害为0；耐久归零破碎）
				if (!ignoresPhysicalDefense && enemy instanceof Hero){
					com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor.onPhysicalHit( (Hero) enemy );
				}
				//反弹射物护甲：远程弹道（投掷/弓射/非相邻远程）命中时消耗1层充能使伤害无效
				if (ignoresPhysicalDefense) {
					effectiveDamage = Math.round(dmg);
				} else if (effectiveDamage > 0 && enemy instanceof Hero
						&& com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor.tryRangedBlock( (Hero) enemy, this )) {
					effectiveDamage = 0;
					if (ledger != null) ledger.fullBlock = true;
				//宝石·土宝石浮石：远程命中消耗浮石格挡或反击
				} else if (effectiveDamage > 0 && enemy instanceof Hero
						&& !Dungeon.level.adjacent(pos, enemy.pos)
						&& GemEffects.handleEarthRangedHit((Hero) enemy, this)) {
					effectiveDamage = 0;
					if (ledger != null) ledger.fullBlock = true;
				//巨石之甲：力量达标时完全格挡该次物理近战/投掷伤害，按格挡前伤害量消耗耐久
				//(魔法/火焰/毒/陷阱等非物理路径不走attack()的DR路径，天然不格挡也不消耗)
				} else if (effectiveDamage > 0 && enemy instanceof Hero
						&& com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor.tryBlock( (Hero) enemy, effectiveDamage )) {
					effectiveDamage = 0;
					if (ledger != null) ledger.fullBlock = true;
				} else {
					effectiveDamage = Math.max(effectiveDamage - dr, 0);
				}
				if (ledger != null) ledger.afterArmor = effectiveDamage;

				//中世纪骑士铠甲：远程物理攻击额外抵挡1~(3+等级)（护甲DR之后独立追加，最低减到0）
				if (!ignoresPhysicalDefense && effectiveDamage > 0 && enemy instanceof Hero){
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor.applyRangedDR( this, (Hero) enemy, effectiveDamage );
				}

				//黑暗骑士之甲·黑曜石：护甲DR结算后的物理伤害每满20点额外减免10点（不足20不减）
				if (!ignoresPhysicalDefense && effectiveDamage > 0 && enemy instanceof Hero){
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor
							.applyObsidianDR( (Hero) enemy, effectiveDamage );
				}

				if (enemy.buff(Viscosity.ViscosityTracker.class) != null) {
					effectiveDamage = enemy.buff(Viscosity.ViscosityTracker.class).deferDamage(effectiveDamage);
					enemy.buff(Viscosity.ViscosityTracker.class).detach();
				}

				//狂暴战士·忍痛 +1：狂暴期间受到的伤害延迟造成（同粘稠刻印）
				if (enemy instanceof Hero){
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs
							.deferIncomingAttack( (Hero) enemy, effectiveDamage );
				}

				//vulnerable specifically applies after armor reductions
				if (enemy.buff(Vulnerable.class) != null) {
					effectiveDamage *= 1.33f;
				}
				//地牢之弈·藤甲：免疫计算伤害后低于 2 的物理伤害
				if (defenderKit != null
						&& defenderKit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.RATTAN_ARMOR)
						&& effectiveDamage < 2) {
					effectiveDamage = 0;
				}

				//亡灵术士：凋零（维嘉）+ 军团战意（骷髅死亡赐福攻击力）
				if (this == Dungeon.hero){
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onVikjaWitherAttack((Hero)this, enemy, effectiveDamage);
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onLegionMightDmg((Hero)this, effectiveDamage);
					//灾厄打击（传奇天赋）：法杖/仪式匕首近战命中时，诅咒增伤
					effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onDoomStrike((Hero)this, enemy, effectiveDamage);
				}

				//成长之矛[10级]多段攻击：仅第一段触发 attackProc（攻击特效），后两段抑制
				if (!noProcs) {
					effectiveDamage = attackProc(enemy, effectiveDamage);
				} else if (this == Dungeon.hero && !Char.hasProp( enemy, Property.BUILDING )
						&& ((Hero)this).belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
						&& enemy.isAlive()) {
					//武器法术技能（词条 49~53：毁灭陨石/火焰打击(火焰斩)/冰冻斩击/藤蔓打击/嘲讽）例外：
					//属攻击特效但不受多段抑制——每个额外段各自掷概率触发（含内置冷却门控）
					com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.onMeleeProc(
							((Hero)this).belongings.attackingWeapon(), (Hero)this, enemy);
				}
			}
			if (visibleFight) {
				if (effectiveDamage > 0 || !enemy.blockSound(Random.Float(0.96f, 1.05f))) {
					hitSound(Random.Float(0.87f, 1.15f));
				}
			}

			// If the enemy is already dead, interrupt the attack.
			// This matters as defence procs can sometimes inflict self-damage, such as armor glyphs.
			if (!enemy.isAlive()){
				//击杀时原始流程会在此提前返回，导致骑士的横斩计数/七进七出回血/英灵光波
				//全部不触发（用户反馈「技能逻辑不对」的主因之一）。这里补一次击杀分支。
				if (this == Dungeon.hero){
					com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
							.onMeleeHit((Hero)this, enemy, effectiveDamage, !noProcs);
					//超级饰品：致死的那一击同样算真实命中/近战击杀（否则第 6 次命中与
					//贪婪刀叉在击杀时永远不结算）
					com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
							.onMeleeHit((Hero)this, enemy, !noProcs);
					if (!sceneProp){
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
								.onMeleeKill((Hero)this, enemy);
					}
				}
				return true;
			}

			//亡灵术士天赋：恐惧增生（对生命值低于50%的敌人附加额外近战物理伤害，对BOSS无效）
					if (this == Dungeon.hero){
						//破隐打击（传奇天赋）——攻击特效：仅带特效段触发
						//多段攻击的额外段（蟹钳攻击第二击）：只缩放“攻击特效钩子的增量”，主伤害已由 dmgMulti 控制
						if (!noProcs){ int b = effectiveDamage; effectiveDamage = LegendTalentFuncs.onStealthBreakBonus((Hero)this, enemy, effectiveDamage); effectiveDamage = scaleProcBonus(b, effectiveDamage); }
						//恐惧增生（亡灵术士）——攻击特效
						if (!noProcs){ int b = effectiveDamage; effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onFearGrowthBonus((Hero)this, enemy, effectiveDamage); effectiveDamage = scaleProcBonus(b, effectiveDamage); }
						//剑术大师：液蕴机敏额外伤害 + 剑的艺术暴击——攻击特效
						if (!noProcs){ int b = effectiveDamage; effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.onAttackDamageBonus((Hero)this, effectiveDamage); effectiveDamage = scaleProcBonus(b, effectiveDamage); }
						//强化石·决斗家武器大师：炫技——攻击特效
						if (!noProcs){ int b = effectiveDamage; effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.onHeroMeleeAttackBonus((Hero)this, effectiveDamage); effectiveDamage = scaleProcBonus(b, effectiveDamage); }
						//天狗的发条靴（饰品）：不算攻击特效（每段照常）
						effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ClockworkBoots.boostDamage( effectiveDamage );
						//元素精灵·元素之石：金/火附着——攻击特效
						if (!noProcs){ int b = effectiveDamage; effectiveDamage = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.onHeroAttackBonus( (Hero)this, effectiveDamage ); effectiveDamage = scaleProcBonus(b, effectiveDamage); }
					}

			//变怪物挑战（2026-10-19 新形态）：命中时结算「破冰」（独立魔法伤害）与「冰锤」（并入本次主伤害）
			//（放在主伤害之前：破冰若已击杀目标，主伤害会因 damage() 顶部的 isAlive() 检查安全跳过，
			// 不会出现重复死亡处理/重复掉落）
			int mobFormHammerPart = 0;
			if (this == Dungeon.hero && enemy != null && enemy.isAlive()){
				mobFormHammerPart = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.onHeroDealtDamage( Dungeon.hero, enemy );
			}
			//记录命中前敌人生命值，用于计算实际血量损失（护盾吸收的部分不计入吸血）
			int enemyHPBeforeHit = enemy.HP;
			//伤害统计（2026-11-21）：命中前护盾快照
			int enemyShieldBeforeHit = enemy.shielding();
			boolean chessHit = this instanceof Mob && ((Mob) this).isChessOpponent(enemy);
			ChessNewGear.Hit basicHit = chessHit && com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
					? new ChessNewGear.Hit(true, false) : null;
			ChessNewGear.Hit priorPacket = basicHit == null ? null : ((Mob) enemy).chessPacket;
			if (chessHit && defenderKit != null) {
				defenderKit.attacked((Mob) enemy, (Mob) this, effectiveDamage);
			}
			//暴击：标记本次伤害飘字为暴击样式（纯红 + 弹出/弹簧上飘放大/缩小淡出动画）
			enemy.critDamageFloat = affixCrit;
			Char previousPiercingTarget = armorPiercingTarget;
			float previousPiercingFraction = armorPiercingFraction;
			if (qinggang) {
				armorPiercingTarget = enemy;
				armorPiercingFraction = 1f;
			} else if (sharpEdgeIgnore > 0f) {
				armorPiercingTarget = enemy;
				armorPiercingFraction = sharpEdgeIgnore;
			} else {
				armorPiercingTarget = null;
				armorPiercingFraction = 0f;
			}
			//白宝石Lv3：空手攻击额外无视20%物理伤害减免
			if (this instanceof Hero
					&& (((Hero) this).belongings.weapon == null
						|| com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed((Hero) this))
					&& GemEffects.hasWhiteLv3Ignore((Hero) this)
					&& armorPiercingFraction < 1f) {
				armorPiercingTarget = enemy;
				armorPiercingFraction = Math.min(1f, armorPiercingFraction + 0.20f);
			}
			try {
				int baseEffective = effectiveDamage;
				if (this == Dungeon.hero && !sceneProp && !noProcs && enemy.isAlive() && baseEffective > 0) {
					int fireConverted = GemEffects.processFireGem((Hero) this, enemy, baseEffective);
					int poisonConverted = enemy.isAlive() ? GemEffects.processPoisonGem((Hero) this, enemy, baseEffective, baseEffective - fireConverted) : 0;
					effectiveDamage = Math.max(0, effectiveDamage - fireConverted - poisonConverted);
				}
				boolean isHeroMelee = this == Dungeon.hero
						&& Dungeon.level != null
						&& Dungeon.level.adjacent(this.pos, enemy.pos)
						&& !(activeWeapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon);
				int goldBladePart = (isHeroMelee && !sceneProp && effectiveDamage > 0)
						? GemEffects.consumeGoldBladeBonus((Hero) this) : 0;
				int hitDamage = effectiveDamage + bossTrueBladePart + sniperAmbushPart + mobFormHammerPart + goldBladePart;
				if (ledger != null) {
					ledger.packet = hitDamage;
					ledger.crit = affixCrit;
					if (enemy == Dungeon.hero) DamageStats.pending(this, ledger);
				}
				Hero vanguardAttacker = enemy instanceof CrystalVanguard && this instanceof Hero ? (Hero) this : null;
				KindOfWeapon weapon = vanguardAttacker == null ? null : vanguardAttacker.belongings.attackingWeapon();
				if (weapon instanceof Pickaxe && weapon.isEquipped(vanguardAttacker)) {
					((CrystalVanguard) enemy).damageFromPickaxeAttack(hitDamage, vanguardAttacker);
				} else {
					// Only the main strike carries attack provenance. attackProc spells, reflected
					// damage and DOTs can use the very same actor as their damage source.
					boolean magical = sonic || activeWeapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun;
					if (basicHit != null) ((Mob) enemy).chessPacket = basicHit;
					if (boardShield != null) poolBefore = boardShield.hp();
					enemy.damageFromAttack(hitDamage, sonic ? Lyre.MAGIC : this,
							magical ? 0 : effectiveDamage + mobFormHammerPart);
					if (boardShield != null) ChessNewGear.convertBlock(this, (Mob) enemy, poolBefore - boardShield.hp());
				}
			} finally {
				if (ledger != null && enemy == Dungeon.hero && Dungeon.hero.pendingLedgerHit == ledger)
					Dungeon.hero.pendingLedgerHit = null;
				if (basicHit != null) ((Mob) enemy).chessPacket = priorPacket;
				armorPiercingTarget = previousPiercingTarget;
				armorPiercingFraction = previousPiercingFraction;
				enemy.critDamageFloat = false;
			}
			if (chessHit && attackerKit != null && isAlive()) {
				attackerKit.onHit((Mob) this, (Mob) enemy, chessMelee, chessAttackRoll,
						effectiveDamage, basicHit != null && basicHit.settled ? basicHit.hp : Math.max(0, enemyHPBeforeHit - Math.max(0, enemy.HP)));
			}
			//伤害统计（2026-11-21）：记录英雄主攻击伤害（生命/护盾前后、暴击、击杀）
			if (this == Dungeon.hero && enemy != Dungeon.hero){
				DamageStats.onHeroBlow(
						enemy, affixCrit, enemyHPBeforeHit, enemy.HP,
						enemyShieldBeforeHit, enemy.shielding(), ledger );
			}
			//超级饰品：近战真实命中（羊刀额外攻击特效 suppressAttackProc=true，不计数）
			if (this == Dungeon.hero && !sceneProp){
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
						.onMeleeHit((Hero)this, enemy, !noProcs);
				if (!enemy.isAlive()){
					com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
							.onMeleeKill((Hero)this, enemy);
				}
			}
			//狙击守卫·AWM +1：英雄投掷物击杀敌人 → 刷新 1 次穿墙（含穿透击杀；弓/箭不算）
			if (!enemy.isAlive() && this == Dungeon.hero && Dungeon.hero.belongings != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.isSniperThrownItem( Dungeon.hero.belongings.attackingWeapon() )){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.onSniperThrownKill( Dungeon.hero );
			}
			//爪类武器：命中时播放「抓痕」攻击特效（主段/额外段/武技连击均覆盖）
			if (this == Dungeon.hero && !sceneProp && enemy.sprite != null && enemy.sprite.parent != null){
				if (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.equippedClaw((Hero) this) != null){
					com.shatteredpixel.shatteredpixeldungeon.effects.ClawSlashFx.show( enemy );
				}
			}
			//实际血量损失 = 命中前后HP差值；被完全格挡/护盾全吸收时损失为0 → 吸血为0
			int hpLost = Math.max( 0, enemyHPBeforeHit - enemy.HP );

			if (!sceneProp && !noProcs) {
				if (activeWeapon instanceof SkinningCleaver) {
					((SkinningCleaver) activeWeapon).onDamageDealt(enemy, hpLost);
				} else if (triangular && drRaw == 0) {
					((TriangularDagger) activeWeapon).onUnarmoredHit(enemy, hpLost);
				}
			}

			//夜刃附魔：攻击结算后判定「首次将敌人血量打到50%以下」→ 烙上夜之印记（敌人回合结束时结算已损生命伤害）
			if (this == Dungeon.hero && !sceneProp && enemy.isAlive()){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.NightBlade
						.onAttackSettled( (Hero)this, enemy );
			}

			//六把镰刀/弯刀（2026-11-03）：伤害结算后的「收集者」处决 /「撕肉」流血 /「灵魂收割」/「劫掠」
			if (this == Dungeon.hero && !sceneProp){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SickleWeaponFuncs
						.onAttackSettled( (Hero)this, enemy, hpLost );
				if (hpLost > 0) {
					GemEffects.onWeaponActualDamage((Hero) this, hpLost);
				}
				if (enemy.isAlive() && !noProcs) {
					GemEffects.onHitWoundGem((Hero) this, enemy);
				}
				if (enemy.isAlive() && !noProcs
						&& Dungeon.level != null
						&& (!Dungeon.level.adjacent(this.pos, enemy.pos)
							|| activeWeapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)) {
					GemEffects.onHitEarthRanged((Hero) this, enemy);
				}
			}

			//华山力斧：命中持盾单位-> 直接摧毁其盾牌
			if (this == Dungeon.hero && !sceneProp && enemy.isAlive()
					&& ((Hero)this).belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe
					&& com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.isShieldBearer(enemy)){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon.shatterShield(enemy);
			}
			//成就「空手道」：英雄空手近战击杀敌方单位时累计（不含召唤物/友军；环境致死不计）
			if (this == Dungeon.hero && !enemy.isAlive()
					&& enemy.alignment == Alignment.ENEMY
					&& com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed( (Hero)this )){
				com.shatteredpixel.shatteredpixeldungeon.Statistics.unarmedKills++;
				Badges.validateKarate();
			}
			//BOSS词条（词条挑战）：泣血——按实际掉血回复 50%
			if (this instanceof Mob && hpLost > 0){
				com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.onBossLifesteal( (Mob)this, hpLost );
			}
			//怪物词条：命中后效果（元素附伤 / 吸血 / 虚弱·易伤·重伤给予 / 物品击落）
			if (this instanceof Mob){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.onMobHit( (Mob)this, enemy, effectiveDamage, hpLost );
			}

			//拳法大师·识破（2026-11-04）：任意怪物近战命中玩家且方向吻合 → 击破破绽（真实伤害+武僧奖励）
			if (this instanceof Mob && enemy == Dungeon.hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FistMaster.onMobStrikeOpening( (Mob)this, (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)enemy );
			}

			//利爪撕裂者·爪裂：命中「无防御」目标（该次攻击护甲减免值 = 0）时施加 4 回合流血
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ClawRipper
					&& drRaw == 0 && hpLost > 0){
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ClawRipper) this).onClawHit( enemy, hpLost );
			}
			//精准撕裂者·破甲：本次命中 → 本回合内破甲 +20%（作用于后续攻击）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper){
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper) this).onAttackResolved( true );
			}

			//词条挑战：暴击飘字（伤害旁边显示"暴击"）
			if (affixCrit && enemy.sprite != null && visibleFight){
				enemy.sprite.showStatus( CharSprite.POSITIVE, "暴击!" );
				//物理暴击特效：尺寸随本次伤害放大（0.6~1.5 格，1000 伤害封顶）
				com.shatteredpixel.shatteredpixeldungeon.effects.CritFx.show( enemy,
						effectiveDamage + bossTrueBladePart + sniperAmbushPart, false );
			}

			//盾牌（2026-11-04 触发逻辑改造）：旧的「攻击未造成伤害即时格挡」已废弃；
			//改为在此记录英雄本回合是否造成近战攻击伤害（投掷/建筑不算近战），
			//英雄回合结束（Hero.spend）时统一判定：未造成近战伤害 → 获得格挡。
			if (this == Dungeon.hero && hpLost > 0 && !sceneProp
					&& ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this).belongings != null
					&& ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this).belongings.thrownWeapon == null){
				((com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this).dealtMeleeDamageThisTurn = true;
			}

			//传奇天赋：迅捷步伐 / 黑暗收割 / 偷袭
					if (this == Dungeon.hero) {
						//攻击特效（仅带特效段触发）：迅捷步伐/黑暗收割/破败之咒/心之钢
						if (!noProcs) LegendTalentFuncs.onHit( this, enemy );
						//攻击特效（2026-11-04 新增）：暴上加暴叠层 / 饮血剑首攻回血
						if (!noProcs) {
							LegendTalentFuncs.critStackOnHit( this, enemy );
							LegendTalentFuncs.bloodDrinkSwordOnHit( this, enemy );
						}
						//攻击特效：羊刀（连打变体）——每次攻击命中额外附带 1~3 点魔法伤害
						if (!noProcs) LegendTalentFuncs.goatBladeOnHit( this, enemy );
						//连打：本次攻击伤害结算后触发"同一目标 6 次命中"的额外物理伤害与易伤
						LegendTalentFuncs.comboAfterHit( this, enemy );
						//决斗家：破绽打击——不算攻击特效（每段照常）
						com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistTalentFuncs.onOpeningStrike( (Hero)this, enemy );
						//攻击特效：永恒燃烧 / 偷袭 / 偷窃手套
						if (!noProcs) {
							LegendTalentFuncs.eternalFlameOnHit( this, enemy );
							LegendTalentFuncs.ambushOnHit( this, enemy, effectiveDamage );
							LegendTalentFuncs.ambushSteal( this, enemy );
						}

					//攻击特效：大力士（专注 / 认真一拳 / 吸血之拳 / 无情连打 / 眼疾手快 / 挺住系）
					if (!noProcs) {
						com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onFocusHit( (Hero)this, enemy );
						com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onMeleeHit( this, enemy, effectiveDamage );
					}

				//狂热信徒近战命中：狼吞虎咽/流血之殇属攻击特效（仅带特效段）；
				//宽广领域/嗜血疯狂累计/终极狂暴横斩不算攻击特效（每段照常）
				com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onMeleeHit( (Hero)this, enemy, effectiveDamage, !noProcs );

				//吸血（攻击特效，仅带特效段结算）：吸血鬼/嗜血狂暴 + 狂暴药剂
				if (!noProcs) {
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onAttackDealt( (Hero)this, enemy, hpLost );
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onPotionBerserkLifesteal( (Hero)this, hpLost );
				}

				//狂暴战士：生命 < 30% 时 10% 吸血（与词条吸血同一入口，受吸血疲劳限制）
				if (!noProcs) {
					com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.onMeleeLifesteal( (Hero)this, hpLost );
				}

				//词条挑战：吸血——攻击特效（仅带特效段结算）
				if (!noProcs) {
					com.shatteredpixel.shatteredpixeldungeon.items.Item lsWep = ((Hero)this).belongings.attackingWeapon();
					boolean lsValid = lsWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
							|| lsWep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
					//传奇天赋·亮剑：吸血并入既有吸血通道（仅武器类攻击；实际掉血 × 百分比）
					float lsPct = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.lifesteal(lsWep)
							+ com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
									.lifestealPct( (Hero)this );
					boolean gemUnarmed = lsWep == null && com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed((Hero) this);
					float gemLsPct = GemEffects.bloodLifestealPct((Hero) this)
							+ (gemUnarmed ? GemEffects.whiteUnarmedLifestealAndCrit((Hero) this) : 0f);
					if (gemLsPct != 0f) {
						lsPct += gemLsPct;
						lsValid = true;
					}
					if (lsValid && lsPct > 0f && hpLost > 0){
						int lsHeal = Math.round(hpLost * lsPct);
						if (lsHeal > 0){
							//统一吸血入口：受饥饿/吸血疲劳限制，并统计吸血治疗量
							int lsHealed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal( this, lsHeal );
							if (lsHealed > 0){
								((Hero)this).sprite.showStatus( CharSprite.POSITIVE, "+" + lsHealed );
							}
						}
					} else if (lsValid && lsPct < 0f && hpLost > 0){
						//词条挑战·负数模式：吸血为负 = 攻击流失生命；流失量 ≤ 本次伤害且保底 1 HP 不致死
						int lsDrain = Math.min(hpLost, Math.round(hpLost * -lsPct));
						lsDrain = Math.min(lsDrain, Math.max(0, ((Hero)this).HP - 1));
						if (lsDrain > 0){
							((Hero)this).HP -= lsDrain;
							((Hero)this).sprite.showStatus( CharSprite.NEGATIVE, "-" + lsDrain );
						}
					}
				}
				//变怪物挑战·吸血蝙蝠：近战攻击基础15%吸血；目标带流血时按「渴血」额外+10%/15%。
				//与装备吸血叠加；走统一吸血入口（饥饿/吸血疲劳/溢出护盾均生效）。
				if (!noProcs && this == Dungeon.hero && hpLost > 0){
					com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon vw =
							((Hero)this).belongings.attackingWeapon();
					boolean vampireMelee = !(vw instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)
							&& !(vw instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow);
					if (vampireMelee){
						float vPct = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
								.vampireBatLifestealPct( (Hero)this, enemy );
						if (vPct > 0f){
							int vHeal = Math.round( hpLost * vPct );
							if (vHeal > 0){
								int vActual = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue
										.heal( this, vHeal );
								if (vActual > 0){
									((Hero)this).sprite.showStatus( CharSprite.POSITIVE, "+" + vActual );
								}
							}
						}
						//流血打击放在吸血结算之后：本次新施加的流血不会反过来给同一击加成「渴血」
						com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
								.vampireBleedStrikeOnMeleeHit( (Hero)this, enemy );
					}
				}
				//不朽斗篷/始祖不朽斗篷：护甲吸血（原版吸血口径，按实际掉血；始祖斗篷另含低血与等级治疗加成、
				//并把吸血回复量用于缩短「吸血鬼之躯」冷却、清零「不朽之渴」计时）
				if (!noProcs) {
					com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
							.onHeroAttackDealt( (Hero)this, hpLost );
				}

				//攻击特效（仅带特效段）：元素之石金/火/电附着 + 液蕴五行 + 亡灵术士onMeleeHit（诅咒之刃等）
				if (!noProcs) {
					//元素精灵·元素之石：金附着（生成金币）/火附着（灼烧），并消耗附着次数
					com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.onHeroAttackDealt( (Hero)this, enemy, hpLost );
					//变怪物挑战·矿洞蜘蛛·毒液注入（2026-12-01）：空手/匕首命中且实际掉血时概率中毒/加速中毒结算
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.onHeroMeleeDamageDealt( (Hero)this, enemy, hpLost );
					//元素精灵·元素之石：电附着（近战/投掷命中附带魔法伤害；不含法杖）
					com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.onHeroAttackElectric( (Hero)this, enemy );
					//元素精灵·液蕴五行：下次攻击/法杖命中附带随机元素效果
					com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onAttackDealt( (Hero)this, enemy );
					//亡灵术士天赋：诅咒之刃 / 切割诅咒 / 黑暗权杖+2 / 泣血（仅带特效段）
					com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onMeleeHit( (Hero)this, enemy, effectiveDamage );
					//秘术冲拳（新传说天赋）：命中削减主动技能剩余冷却
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.arcaneRushOnHit( (Hero)this );
					//机甲驾驶员·基础矿洞机器人被动：每 6 次攻击（攻击特效段按次数累加）重置相位斩冷却
					com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.onHeroAttackHit( (Hero)this );
					//强化石·女猎手：追加打击副箭（方向1）/ 死亡收割标记 + 4的艺术攻击计数（方向2）
					com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
							.onHeroAttackHit( (Hero)this, enemy, true );
				}
				//强化石·女猎手艺术家「4的艺术」：暴击命中追加已损生命伤害（内部自判挂起标记，每段清一次）
				com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
						.resolveArtistExec( (Hero)this, enemy );
				//亡灵术士天赋：查理的低语——不算攻击特效（每段照常）
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onHitUndetected( (Hero)this, enemy );

				//骑士：冲锋击退/横斩/七进七出/圣光打击/巨大化光波/英灵光波
				com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.onMeleeHit((Hero)this, enemy, effectiveDamage, !noProcs);
			}

			//英雄阵营击杀统一记账已移入 Mob.die()（覆盖近战/投掷/法杖/诅咒/艾黎彗星/召唤物等全部英雄阵营击杀）

			//附魔（火/冰）proc：攻击特效，仅带特效段触发
			if (!noProcs) {
				if (buff(FireImbue.class) != null)  buff(FireImbue.class).proc(enemy);
				if (buff(FrostImbue.class) != null) buff(FrostImbue.class).proc(enemy);
			}

			if (enemy.isAlive() && enemy.alignment != alignment && prep != null && prep.canKO(enemy)){
				enemy.HP = 0;
				for (Buff b : enemy.buffs(Brute.BruteRage.class)){
					b.detach();
				}
				if (!enemy.isAlive()) {
					enemy.die(this);
				} else {
					//helps with triggering any on-damage effects that need to activate
					enemy.damage(-1, this);
					DeathMark.processFearTheReaper(enemy);
				}
				if (enemy.sprite != null) {
					enemy.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(Preparation.class, "assassinated"));
				}
			}

			Talent.CombinedLethalityAbilityTracker combinedLethality = buff(Talent.CombinedLethalityAbilityTracker.class);
			if (combinedLethality != null && this instanceof Hero && ((Hero) this).belongings.attackingWeapon() instanceof MeleeWeapon && combinedLethality.weapon != ((Hero) this).belongings.attackingWeapon()){
				if ( enemy.isAlive() && enemy.alignment != alignment && !Char.hasProp(enemy, Property.BOSS)
						&& !Char.hasProp(enemy, Property.MINIBOSS) &&
						(enemy.HP/(float)enemy.HT) <= 0.4f*((Hero)this).pointsInTalent(Talent.COMBINED_LETHALITY)/3f) {
					enemy.HP = 0;
					for (Buff b : enemy.buffs(Brute.BruteRage.class)){
						b.detach();
					}
					if (!enemy.isAlive()) {
						enemy.die(this);
					} else {
						//helps with triggering any on-damage effects that need to activate
						enemy.damage(-1, this);
						DeathMark.processFearTheReaper(enemy);
					}
					if (enemy.sprite != null) {
						enemy.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(Talent.CombinedLethalityAbilityTracker.class, "executed"));
					}
				}
				combinedLethality.detach();
			}

			if (enemy.sprite != null) {
				enemy.sprite.bloodBurstA(sprite.center(), effectiveDamage);
				enemy.sprite.flash();
			}

			if (!enemy.isAlive() && visibleFight) {
				if (enemy == Dungeon.hero) {
					
					if (this == Dungeon.hero) {
						return true;
					}

					if (this instanceof WandOfLivingEarth.EarthGuardian
							|| this instanceof MirrorImage || this instanceof PrismaticImage){
						Badges.validateDeathFromFriendlyMagic();
					}
					Dungeon.fail( this );
					GLog.n( Messages.capitalize(Messages.get(Char.class, "kill", name())) );
					//强化石：携带强化石的单位击杀玩家时，追加一句提示
					if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
							&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff.class ) != null){
						GLog.n( "该单位携带了强化石" );
					}
					
				} else if (this == Dungeon.hero && !Char.hasProp(enemy, Property.BUILDING)) {
					//建筑物单位（雪原冰块等）：击破它**不播**"击败"提示（需求 N2）。
					//依据：这类单位由 BuildingUnit 打上 Property.BUILDING 语义标记（actors/mobs/BuildingUnit.java:40），
					//它不是"敌人"，不该出现"你击败了冰块"之类的战斗提示；用属性精确限定，不影响其它单位。
					GLog.i( Messages.capitalize(Messages.get(Char.class, "defeat", enemy.name())) );
				}
			}
			
			return true;
			
		} else if (!Char.hasProp(enemy, Property.OBJECT)) {

			if (enemy.sprite != null){
				if (hitMissIcon != -1){
					//dooking is a playful sound Ferrets can make, like low pitched chirping
					// I doubt this will translate, so it's only in English
					if (hitMissIcon == FloatingText.MISS_TUFT && Messages.lang() == Languages.ENGLISH && Random.Int(10) == 0) {
						enemy.sprite.showStatusWithIcon(CharSprite.NEUTRAL, "dooked", hitMissIcon);
					} else {
						enemy.sprite.showStatusWithIcon(CharSprite.NEUTRAL, enemy.defenseVerb(), hitMissIcon);
					}
					hitMissIcon = -1;
				} else {
					enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
				}
			}
			if (visibleFight) {
				//TODO enemy.defenseSound? currently miss plays for monks/crab even when they parry
				Sample.INSTANCE.play(Assets.Sounds.MISS);
			}

			//盾牌（2026-11-04 触发逻辑改造）：未命中不再即时触发格挡，
			//统一由英雄回合结束（Hero.spend）判定「本回合未造成近战伤害 → 格挡」。

			//精准撕裂者·精准：本次未命中 → 本回合内下次攻击 +20% 精准（可叠加）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper){
				((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PreciseRipper) this).onAttackResolved( false );
			}

			//法典：空即是无——英雄攻击被纯闪避（不含格挡/招架/滑溜）
			if (this == Dungeon.hero && enemy.defenseResult == DefenseResult.DODGE){
				com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.onEnemyDodged(enemy);
			}

			return false;
			
		} else {
			return false;
		}

	}

	public static int INFINITE_ACCURACY = 1_000_000;
	public static int INFINITE_EVASION = 1_000_000;

	/** X~U[0,a]、Y~U[0,d] 时 P(X>=Y)：掷点上限谁大公式不一样（连续分布，相等点测度为零）。 */
	private static float hitChance( float a, float d ){
		if (a <= 0) return d <= 0 ? 1f : 0f;
		if (d <= 0) return 1f;
		return a >= d ? 1f - d / (2f * a) : a / (2f * d);
	}

	final public static boolean hit( Char attacker, Char defender, boolean magic ) {
		return hit(attacker, defender, magic ? 2f : 1f, magic);
	}

	/**
	 * 英雄「未命中累积命中率」（玩家 2026-10-07 点名）：未命中 +1 层、命中清零。
	 * 增减层数套在这外面，而不是塞进判定体的各个 return 分支里——里面「命中/未命中」的
	 * return 点有七八个（无限闪避、无限命中、滑溜、诅咒必中、偷袭必中……），逐个补迟早漏一个。
	 */
	//闪避特效：防御结算分类（区分「闪避 / 格挡 / 招架 / 滑溜」），仅驱动表现层，瞬态不入档
	public enum DefenseResult { NONE, DODGE, BLOCK, PARRY, SLIP }
	//本次防御结算分类（瞬态，不入档）：由 hitRoll / Hero.defenseVerb() 写入，供闪避特效判定
	public DefenseResult defenseResult = DefenseResult.NONE;
	//本次攻击来源格（瞬态，不入档）：仅「英雄被敌方攻击且未命中」时记录，供闪避特效用方向
	public int defenseAttackerPos = -1;

	//赌徒房决斗（2026-10-20）：受击方最近一次「命中判定」的攻击者（瞬态，不入档）。
	// 远程怪普遍以"特效占位对象"为伤害源（new CrystalWisp.LightBeam() / new AcidZombie.AcidSpit() …），
	// 此时 src 不是 Mob，Mob.duelDamageBlocked 看不出阵营 → 用本字段补出"这一发伤害是谁打的"。
	// 写入点仅 hit()（命中=攻击者、未命中=null）；消费清空点仅 Char.damage()，避免跨帧残留。
	public Char lastHitAttacker;

	public static boolean hit( Char attacker, Char defender, float accMulti, boolean magic ) {
		return hit(attacker, defender, accMulti, magic, DamageStats.start(attacker, defender), true);
	}

	private static boolean hit(Char attacker, Char defender, float accMulti, boolean magic,
							   HitTrace trace, boolean standalone) {
		if (trace != null) trace.magic = magic;
		//闪避特效：每次命中判定前重置防御结算分类
		defender.defenseResult = DefenseResult.NONE;
		defender.defenseAttackerPos = -1;
		boolean result = hitRoll( attacker, defender, accMulti, magic, trace );
		if (trace != null && !trace.dice) trace.reason = result ? HitTrace.FORCED : HitTrace.EVADED;
		if (!result){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat.onMiss( attacker );
			if (defender instanceof Mob && attacker instanceof Mob && ((Mob) defender).isChessOpponent( attacker )) {
				ChessKit dodgerKit = ChessKit.of( defender );
				if (dodgerKit != null) dodgerKit.onDodge( (Mob) defender );
			}
		}
		if (attacker instanceof Hero){
			Hero h = (Hero) attacker;
			h.missStreak = result ? 0 : h.missStreak + 1;
		}
		//闪避特效：英雄被敌方攻击且未命中 → 记录攻击来源，待 defenseVerb() 判定为纯闪避时播放
		if (!result && defender == Dungeon.hero && attacker.alignment == Alignment.ENEMY){
			defender.defenseAttackerPos = attacker.pos;
			//枷锁挑战（2026-11-03）：所有敌方攻击的闪避统一落点 → 闪避计数（10 次 → 5 次必中）
			com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.onHeroDodged();
		}
		//赌徒房决斗（2026-10-20）：把"本次命中判定的攻击者"记到受击方，供 duelDamageBlocked 归属"特效源"伤害
		defender.lastHitAttacker = result ? attacker : null;
		//伤害统计（2026-11-21）：记录英雄参与的命中掷点（只读，不改变战斗流程）
		DamageStats.onHitRoll( attacker, defender, result, trace, standalone );
		return result;
	}

	private static boolean hitRoll( Char attacker, Char defender, float accMulti, boolean magic, HitTrace trace ) {
		float acuStat = attacker.attackSkill( defender );
		//宝可梦模式·等级命中 + 性格命中（专注叠层也在这里）
		acuStat += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.levelAccEvaBonus( attacker );
		acuStat *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.accuracyMultiplier( attacker );
		//BOSS词条（词条挑战）：精准翻倍
		acuStat *= com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.accuracyMultiplier( attacker );
		float defStat = defender.defenseSkill( attacker );
		//宝可梦模式·等级闪避 + 性格闪避
		defStat += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.levelAccEvaBonus( defender );
		defStat *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.evasionMultiplier( defender );
		//变怪物挑战·雪山大脚怪·寒冷刺骨：处于冻伤的敌人闪避 −30%/−50%（内部自判形态/天赋；非本挑战恒 1f）
		defStat *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.bitingColdDodgeMultiplier( attacker, defender );
		//怪物词条：命中增幅 / 闪避增幅
		acuStat *= com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.accuracyMultiplier( attacker );
		defStat *= com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.evasionMultiplier( defender );
		//无尽循环：敌方怪物命中/闪避按循环数复利增长（统一乘区，覆盖所有覆写 attackSkill/defenseSkill 的子类）
		if (Dungeon.endless && Dungeon.endlessLoops > 0){
			if (attacker instanceof Mob && attacker.alignment == Alignment.ENEMY){
				acuStat *= Dungeon.endlessAccMul();
			}
			if (defender instanceof Mob && defender.alignment == Alignment.ENEMY){
				defStat *= Dungeon.endlessEvaMul();
			}
		}

		//新手楼层属性调整（2026-11-05）：新手前3局主线楼层敌方怪物命中值固定削减
		//（统一减法区，覆盖所有覆写 attackSkill 的子类；仅 1~5 层 -2 / 6~9 与 11~14 层 -4）
		if (attacker instanceof Mob && attacker.alignment == Alignment.ENEMY){
			int newbieAccOff = ((Mob) attacker).newbieAccOffset;
			if (newbieAccOff > 0){
				acuStat = Math.max( 0, acuStat - newbieAccOff );
			}
		}

		//赌徒房决斗：命中/闪避强制统一（抹平双方命中闪避差异；其余属性一律用真怪原值）
		if ((attacker instanceof Mob && ((Mob) attacker).duelTeam >= 0)
				|| (defender instanceof Mob && ((Mob) defender).duelTeam >= 0)){
			acuStat = Mob.DUEL_ACC;
			defStat = Mob.DUEL_EVA;
		}
		ChessKit attackerChessKit = ChessKit.of( attacker );
		if (attackerChessKit != null) {
			acuStat *= attackerChessKit.accuracyMultiplier( (Mob) attacker );
		}
		ChessKit defenderChessKit = ChessKit.of( defender );
		if (defenderChessKit != null) {
			defStat *= defenderChessKit.evasionMultiplier( (Mob) defender );
		}

		//强化石：被强化怪物的命中/闪避加成（+20%，随楼层线性至多再 +100%）
		acuStat = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff.applyAccuracy( attacker, acuStat );
		defStat = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff.applyEvasion( defender, defStat );
		//枷锁挑战（2026-11-03）：英雄闪避等级 -20%
		defStat = com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.evasionMultiplier( defender, defStat );
		//矮人魔导师·激素：被施加激素的召唤物闪避 +25%（同 StoneEmpoweredBuff 的统一结算点写法）
		defStat = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HormoneBuff.applyEvasion( defender, defStat );

		if (!magic && attacker instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin)attacker).deathWhipActive()) {
			if (defender instanceof Hero && ((Hero)defender).damageInterrupt) ((Hero)defender).interrupt();
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, INFINITE_ACCURACY, defender, defStat);
			return true;
		}

		//强化石·决斗家轻功大师：闪避打击（受击命中判定前消耗一次 → 本次未命中 + 回手攻击一次）
		if (defender instanceof Hero && !magic){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.tryGraceDodge((Hero)defender, attacker)){
				hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuStat, defender, defStat);
				//魔法板甲：决斗家闪避打击（受击闪避）→ 战斗事件+闪避计数
				if (attacker.alignment == Alignment.ENEMY){
					com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
							.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
					//克苏鲁系护甲：同源闪避战斗事件
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
							.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
					//变怪物挑战：同源闪避计数（巨蛇衰减等）
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
							.markDodge( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
				}
				return false;
			}
		}

		if (defender instanceof Hero && ((Hero) defender).damageInterrupt){
			((Hero) defender).interrupt();
		}

		//受伤诅咒：上次被闪避后，本次攻击必定命中（覆盖一切闪避判定，命中后消耗标记）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Wounded wounded =
				defender.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Wounded.class );
		if (wounded != null && wounded.consumeForcedHit()){
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, INFINITE_ACCURACY, defender, defStat);
			return true;
		}

		//枷锁挑战（2026-11-03）：每累积闪避 10 次，接下来 5 次敌方攻击必定命中
		//（无视一切闪避含无限闪避，与受伤诅咒同位判定；必中消耗期间闪避不计数）
		if (defender instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
				&& com.shatteredpixel.shatteredpixeldungeon.challenges.ShacklesHooks.consumeForcedHit(
						(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender)){
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, INFINITE_ACCURACY, defender, defStat);
			return true;
		}

		//变怪物挑战：监狱守卫（对残废敌人）/ 锁链鞭打（3次层数）——近战必定命中（内部自判挑战/形态）
		if (attacker instanceof Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.mobFormMeleeForcedHit( (Hero) attacker, defender )){
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, INFINITE_ACCURACY, defender, defStat);
			return true;
		}

		//音叉系武器：该武器的攻击不会落空（视为无限精准；下方「无限闪避优先」规则仍然生效）
		if (attacker instanceof Hero
				&& ((Hero) attacker).belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork){
			acuStat = INFINITE_ACCURACY;
		}

		//invisible chars always hit (for the hero this is surprise attacking)
		if (attacker.invisible > 0 && attacker.canSurpriseAttack()){
			acuStat = INFINITE_ACCURACY;
		}

		if (defender.buff(MonkEnergy.MonkAbility.Focus.FocusBuff.class) != null){
			defStat = INFINITE_EVASION;
		}

		//if accuracy or evasion are large enough, treat them as infinite.
		//note that infinite evasion beats infinite accuracy
		if (defStat >= INFINITE_EVASION){
			hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuStat, defender, INFINITE_EVASION);
			return false;
		} else if (acuStat >= INFINITE_ACCURACY){
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, INFINITE_ACCURACY, defender, defStat);
			return true;
		}

		//⚠️这两条链现在算的是「掷点上限」（原来这里就直接掷点了）。改成上限是为了后面的
		//「英雄未命中累积命中率」——那个要的是概率，不是一次掷点结果。掷点本身挪到链尾。
		float acuMax = acuStat;
		if (attacker.buff(Bless.class) != null) acuMax *= 1.25f;
		if (attacker.buff(  Hex.class) != null) acuMax *= 0.8f;
		if (attacker.buff( Daze.class) != null) acuMax *= 0.5f;
		for (ChampionEnemy buff : attacker.buffs(ChampionEnemy.class)){
			acuMax *= buff.evasionAndAccuracyFactor();
		}
		acuMax *= AscensionChallenge.statModifier(attacker);
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.BLESS)
				&& attacker.alignment == Alignment.ALLY){
			// + 3%/5%
			acuMax *= 1.01f + 0.02f*Dungeon.hero.pointsInTalent(Talent.BLESS);
		}
		acuMax *= accMulti;

		//拳击手天赋：专注（连续命中提升命中率，每层 +10%/+15%/+20%，封顶 +80%/+100%/100%）
		if (attacker instanceof Hero && ((Hero) attacker).hasTalent( Talent.SM_FOCUS )){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker focus =
					((Hero) attacker).buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker.class );
			if (focus != null){
				int pts = ((Hero) attacker).pointsInTalent( Talent.SM_FOCUS );
				float per = pts == 1 ? 0.10f : (pts == 2 ? 0.15f : 0.20f);
				float cap = pts == 1 ? 0.80f : 1.00f;
				acuMax *= 1f + Math.min( cap, per * focus.stacks() );
			}
		}

		float defMax = defStat;
		if (defender.buff(Bless.class) != null) defMax *= 1.25f;
		if (defender.buff(  Hex.class) != null) defMax *= 0.8f;
		if (defender.buff( Daze.class) != null) defMax *= 0.5f;
		for (ChampionEnemy buff : defender.buffs(ChampionEnemy.class)){
			defMax *= buff.evasionAndAccuracyFactor();
		}
		defMax *= AscensionChallenge.statModifier(defender);
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.BLESS)
				&& defender.alignment == Alignment.ALLY){
			// + 3%/5%
			defMax *= 1.01f + 0.02f*Dungeon.hero.pointsInTalent(Talent.BLESS);
		}
		defMax *= FerretTuft.evasionMultiplier();

		//原版口径：两边各掷一个 [0,上限) 的点比大小（飘字、滑溜也要用到这两个掷点，所以照掷）
		float acuRoll = Random.Float( acuMax );
		float defRoll = Random.Float( defMax );
		if (trace != null) trace.dice(acuStat, defStat, accMulti, acuMax, defMax,
				acuRoll, defRoll, hitChance(acuMax, defMax));

		//传奇天赋：偷袭（对未发现/沉睡单位必定命中）
		if (attacker instanceof Hero
				&& Dungeon.hasLegendTalent(LegendTalent.AMBUSH)
				&& defender instanceof Mob && ((Mob) defender).surprisedBy( attacker )){
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, acuRoll, defender, defRoll);
			if (trace != null) trace.reason = HitTrace.AMBUSH;
			return true;
		}

		//大力士天赋：认真一拳（有蓄力层数时必定命中）
		if (attacker instanceof Hero
				&& ((Hero) attacker).subClass == HeroSubClass.ONE_PUNCH
				&& ((Hero) attacker).hasTalent(Talent.SM_SERIOUS_PUNCH)){
			SeriousPunchCharge charge = ((Hero) attacker).buff(SeriousPunchCharge.class);
			if (charge != null && charge.stacks() > 0){
				hitMissIcon = FloatingText.getHitReasonIcon(attacker, acuRoll, defender, defRoll);
				if (trace != null) trace.reason = HitTrace.PUNCH;
				return true;
			}
		}

		//特殊闪避（子类覆写）：火鸡等对特定攻击有固定概率完全闪避。晚于一切"必定命中"效果、
		//早于「未命中累积」分支——保证闪避概率恒定，不被命中累积/命中上限换算影响。
		if (defender.trySpecialDodge( attacker )){
			if (trace != null) trace.reason = HitTrace.SPECIAL;
			defender.defenseResult = DefenseResult.DODGE;
			hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuRoll, defender, defRoll);
			return false;
		}

		//英雄「未命中累积命中率」（玩家 2026-10-07 点名）：每未命中一次，下次攻击命中率 +10 个百分点，
		//可叠加、不封顶，命中后清零（层数的增减在 hit() 那层包着，见上面的注释）。
		//层数为 0 时走原版分支：掷点顺序、判定方式与改动前逐位一致。
		boolean didHit;
		if (attacker instanceof Hero && ((Hero) attacker).missStreak > 0){
			float p = Math.min( 1f, hitChance( acuMax, defMax ) + 0.1f * ((Hero) attacker).missStreak );
			float draw = Random.Float();
			didHit = draw < p;
			if (trace != null) trace.probability(HitTrace.STREAK, p, draw);
		} else if (defender instanceof Snake && ((Snake) defender).chessDodgeBonus() > 0) {
			// 巨蛇升星直接增加闪避概率的百分点，装备仍在上方修正基础闪避属性。
			float base = hitChance(acuMax, defMax);
			float draw = Random.Float();
			float p = Math.max(0f, base - ((Snake) defender).chessDodgeBonus() / 100f);
			didHit = draw < p;
			if (trace != null) trace.probability(HitTrace.SNAKE, p, draw);
		} else {
			didHit = acuRoll >= defRoll;
		}

		//突破*踏雪斩（2026-10-31）：施放踏空斩后 3 回合内，闪避失败时额外再判定 1 次（掷赢即算闪避）
		if (didHit && !magic && defender instanceof Hero
				&& ((Hero) defender).buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
						.JianXianTalentFuncs.SnowSlashBuff.class ) != null){
			float defRoll2 = Random.Float( defMax );
			if (trace != null) trace.snowRoll = defRoll2;
			if (defRoll2 > acuRoll){
				didHit = false;
				hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuRoll, defender, defRoll2);
			}
		}

		if (didHit){
			//史莱姆护甲6级【滑溜】：近战被命中时25%概率再判定一次闪避
			if (defender instanceof Hero
					&& !magic
					&& Dungeon.level.adjacent( attacker.pos, defender.pos )
					&& Random.Float() < 0.25f){
				Hero slipHero = (Hero) defender;
				Armor slipArmor = slipHero.belongings.armor();
				if (slipArmor instanceof SlimeArmor && slipArmor.buffedLvl() >= 6){
					float defRoll2 = Random.Float( defStat );
					if (slipHero.buff(Bless.class) != null) defRoll2 *= 1.25f;
					if (slipHero.buff(  Hex.class) != null) defRoll2 *= 0.8f;
					if (slipHero.buff( Daze.class) != null) defRoll2 *= 0.5f;
					for (ChampionEnemy buff : slipHero.buffs(ChampionEnemy.class)){
						defRoll2 *= buff.evasionAndAccuracyFactor();
					}
					defRoll2 *= AscensionChallenge.statModifier(slipHero);
					defRoll2 *= FerretTuft.evasionMultiplier();
					if (trace != null) trace.slipRoll = defRoll2;
					if (defRoll2 > acuRoll){
						//滑溜生效：本次命中改为闪避
						hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuRoll, defender, defRoll2);
						if (defender.sprite.visible){
							defender.sprite.showStatus( CharSprite.DEFAULT, "滑溜" );
						}
						//闪避特效：此类为「滑溜」而非普通闪避，标记以免播放闪避动画
						defender.defenseResult = DefenseResult.SLIP;
						//受伤诅咒：被闪避时记录标记——下次攻击必定命中
						if (wounded != null){
							wounded.markForcedHit();
						}
						//魔法板甲：滑溜二次闪避成功 → 战斗事件+闪避计数
						if (attacker.alignment == Alignment.ENEMY){
							com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
									.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
							//克苏鲁系护甲：同源闪避战斗事件
							com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
									.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
							//变怪物挑战：同源闪避计数（巨蛇衰减等）
							com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
									.markDodge( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
						}
						return false;
					}
				}
			}
			hitMissIcon = FloatingText.getHitReasonIcon(attacker, acuRoll, defender, defRoll);
			return true;
		} else {
			defender.defenseResult = DefenseResult.DODGE;
			hitMissIcon = FloatingText.getMissReasonIcon(attacker, acuRoll, defender, defRoll);

			//大力士天赋：灵巧（闪避计数，每回合至多3/6次）
			if (defender instanceof Hero && ((Hero) defender).heroClass == HeroClass.STRONGMAN
					&& ((Hero) defender).hasTalent(Talent.SM_AGILE)){
				AgileDodgeCounter counter = ((Hero) defender).buff(AgileDodgeCounter.class);
				if (counter != null) counter.addDodge();
			}

			//魔法板甲：标准命中判定未命中（敌方攻击被闪避，含魔法弹）→ 战斗事件+闪避计数
			if (defender instanceof Hero && attacker.alignment == Alignment.ENEMY){
				com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor
						.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
				//克苏鲁系护甲：同源闪避战斗事件
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker
						.onHeroDodged( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
				//变怪物挑战：同源闪避计数（巨蛇衰减等）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker
						.markDodge( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) defender );
			}

			//受伤诅咒：本次攻击被闪避，记录标记——下次攻击必定命中
			if (wounded != null){
				wounded.markForcedHit();
			}

			//拳击手天赋：专注（未命中则层数清零）
			if (attacker instanceof Hero && ((Hero) attacker).hasTalent( Talent.SM_FOCUS )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker focus =
						((Hero) attacker).buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FocusTracker.class );
				if (focus != null) focus.detach();
			}

			return false;
		}
	}

	private static int hitMissIcon = -1;

	public int attackSkill( Char target ) {
		return 0;
	}
	
	public int defenseSkill( Char enemy ) {
		return 0;
	}

	/**
	 * 特殊闪避钩子：默认不触发。覆写后可在常规命中掷点之外，给防御者一次"完全闪避本次攻击"的机会。
	 * 返回 true = 本次攻击判定为未命中（会走正常的闪避飘字/受伤诅咒等逻辑）。
	 * 注意：该方法在一切"必定命中"效果之后调用，覆写者需自行判断适用的攻击类型。
	 */
	public boolean trySpecialDodge( Char attacker ) {
		return false;
	}

	public String defenseVerb() {
		return Messages.get(this, "def_verb");
	}
	
	public int drRoll() {
		int dr = 0;

		//隐藏设定：BOSS/次级BOSS 的防御成长（下限 +0、上限每级武器 +2）
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
			int scaleDr = ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this).bossScaleDrMax;
			if (scaleDr > 0) dr += Random.NormalIntRange( 0, scaleDr );
		}

		dr += Random.NormalIntRange( 0 , Barkskin.currentLevel(this) );

		//元素之石·木：自然树肤（0~护甲，与树肤同规则，多来源取最强）
		dr += Random.NormalIntRange( 0 , com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NatureBarkBuff.currentLevel(this) );

		//元素精灵·木灵专精：元素之石为木元素时被动提升部分防御（0~护甲，与树肤同规则）
		dr += Random.NormalIntRange( 0 , com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.woodSpiritArmor(this) );

		return dr;
	}
	
	public int damageRoll() {
		return 1;
	}
	
	//TODO it would be nice to have a pre-armor and post-armor proc.
	// atm attack is always post-armor and defence is already pre-armor
	
	public int attackProc( Char enemy, int damage ) {
		for (ChampionEnemy buff : buffs(ChampionEnemy.class)){
			buff.onAttackProc( enemy );
		}

		//传奇天赋：护盾猛击（带有护盾时攻击额外造成 1~5 + 护盾值×0.2 物理伤害）
		//护盾值取总量 shielding()（所有 ShieldBuff 之和）：多护盾并存时只读首个 buff 会漏算/漏触发
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.SHIELD_BASH)
				&& shielding() > 0){
			damage += Random.NormalIntRange( 1, 5 ) + Math.round( shielding() * 0.2f );
		}

		//传奇天赋：金币掠夺者（攻击生命低于50%的目标附加1~5物理伤害）
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.GOLD_LOOTER)
				&& enemy.isAlive() && enemy.HP/(float)enemy.HT < 0.5f){
			damage += Random.NormalIntRange( 1, 5 );
		}

		//传奇天赋：坚毅不倒（拥有坚毅不倒Buff时，伤害增幅15%）——数值统一取自 DamageAmpStats
		if (this == Dungeon.hero){
			float unyielding = com.shatteredpixel.shatteredpixeldungeon.actors.legend.DamageAmpStats
					.unyieldingBonus( Dungeon.hero );
			if (unyielding > 0f) damage = Math.round(damage * (1f + unyielding));
		}

		//传奇天赋：连打（近战同一目标每 3 次命中 +1 伤害，切换目标清零）
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.COMBO_STRIKE)
				&& ((Hero)this).belongings.attackingWeapon() instanceof MeleeWeapon
				&& enemy.isAlive()){
			damage = LegendTalentFuncs.comboOnAttack((Hero) this, enemy, damage);
		}

		//传奇天赋：健康资本（满血时近战伤害 +10%）
		if (this == Dungeon.hero){
			damage = LegendTalentFuncs.healthCapitalMelee(this, damage);
		}

		//传奇天赋：美食家（饕餮之力就绪时，攻击命中额外造成2~5物理伤害并恢复5点血量）
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.GOURMET)
				&& enemy.isAlive()){
			GourmetHungerCharge gourmet = buff(GourmetHungerCharge.class);
			if (gourmet != null && gourmet.isReady()){
				damage += Random.NormalIntRange( 2, 5 );
				//濒死反击护盾存在期间无法获得治疗
				if (!DyingCounterShield.healingBlocked(this)){
					HP = Math.min(HT, HP + 5);
					sprite.showStatus(CharSprite.POSITIVE, Integer.toString(5));
				}
				gourmet.onAttackTriggered();
				GLog.p("美食家：饕餮一击！额外伤害并恢复 5 点血量");
			}
		}

		//超级饰品·烈火之心/阎魔之心：烈焰附魔武器按比例追加火焰伤害
		if (this == Dungeon.hero && enemy.isAlive()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.passiveActive()){
			com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep =
					((Hero) this).belongings.attackingWeapon();
			if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) wep;
				if (weapon.enchantment instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing){
					int lvl = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart
							.activeLevel(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.class);
					if (lvl < 0) lvl = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart
							.activeLevel(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart.class);
					int fire = Math.max(1, Math.round(damage
							* com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.conversion(lvl) / 100f));
					//火焰伤害增幅同样作用于这段转化火焰
					fire = Math.max(1, Math.round(fire
							* (1f + com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.fireBonus(lvl) / 100f)));
					enemy.damage(fire, this);
				}
			}
		}

		return damage;
	}
	
	public int defenseProc( Char enemy, int damage ) {

		Earthroot.Armor armor = buff( Earthroot.Armor.class );
		if (armor != null) {
			damage = armor.absorb( damage );
		}

		ShieldOfLight.ShieldOfLightTracker shield = buff( ShieldOfLight.ShieldOfLightTracker.class);
		if (shield != null && shield.object == enemy.id()){
			int min = 1 + Dungeon.hero.pointsInTalent(Talent.SHIELD_OF_LIGHT);
			damage -= Random.NormalIntRange(min, 2*min);
			damage = Math.max(damage, 0);
		} else if (this == Dungeon.hero
				&& Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.SHIELD_OF_LIGHT)
				&& TargetHealthIndicator.instance.target() == enemy){
			//33/50%
			if (Random.Int(6) < 1+Dungeon.hero.pointsInTalent(Talent.SHIELD_OF_LIGHT)){
				damage -= 1;
			}
		}

		// hero and pris images skip this as they already benefit from hero's armor glyph proc
		if (!(this instanceof Hero || this instanceof PrismaticImage)) {
			if (Dungeon.hero.alignment == alignment && Dungeon.hero.belongings.armor() != null
					&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
					&& (Dungeon.level.distance(pos, Dungeon.hero.pos) <= 2 || buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)) {
				damage = Dungeon.hero.belongings.armor().proc( enemy, this, damage );
			}
		}

		//大力士特性：鬼魂对其造成双倍伤害
		if (this == Dungeon.hero && Dungeon.hero.heroClass == HeroClass.STRONGMAN
				&& (enemy instanceof Wraith || enemy instanceof TormentedSpirit)){
			damage *= 2;
		}

		//传奇天赋：坚毅不倒（受到伤害导致血量低于10%时，该伤害降为1；15%伤害增幅只在血量低于15%时生效）
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.UNYIELDING)
				&& HP >= HT * 0.1f && HP - damage < HT * 0.1f){
			damage = 1;
			GLog.w("坚毅不倒：伤害减免至 1");
			//2026-10-20 修复：只有"减免之后仍在 15% 以下"才挂 Buff（并依赖它给 15% 增幅）。
			//否则一次大伤害在高血量被打成 1 时，也会白挂一回合增幅（该 Buff 的清除要等下一回合 tick）。
			if (HP - 1 < HT * 0.15f){
				Buff.affect(this, UnyieldingBuff.class);
				GLog.p("坚毅不倒：获得 15% 伤害增幅");
			}
		}

		//传奇天赋：大地守护（2026-12-02）——只有本次伤害将要造成实际生命损失时才触发。
		//此处已过 Hero.damage 全部减伤与 defenseProc 自身减伤、护盾吸收之前：
		//damage > shielding() 表示现有护盾不足以完全吸收、会真实掉血；被护盾全挡时不触发。
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.GUARDIAN)
				&& damage > 0 && damage > shielding()
				&& buff(GuardianCooldown.class) == null){
			int guardianShield = 5 + ((Hero)this).lvl * 2;
			GuardianShield gs = Buff.affect(this, GuardianShield.class);
			gs.setShield(guardianShield);
			int guardianCooldown = (int) Math.ceil( 40 + ((Hero)this).lvl * 1.5 );
			GuardianCooldown gcd = Buff.affect(this, GuardianCooldown.class);
			gcd.setCooldown( guardianCooldown );
			GLog.p("大地守护：获得 " + guardianShield + " 点护盾");
		}

		return damage;
	}

	//Returns the level a glyph is at for a char, or -1 if they are not benefitting from that glyph
	//This function is needed as (unlike enchantments) many glyphs trigger in a variety of cases
	public int glyphLevel(Class<? extends Armor.Glyph> cls){
		if (Dungeon.hero != null && Dungeon.level != null
				&& this != Dungeon.hero && Dungeon.hero.alignment == alignment
				&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
				&& (Dungeon.level.distance(pos, Dungeon.hero.pos) <= 2 || buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)) {
			return Dungeon.hero.glyphLevel(cls);
		} else {
			return -1;
		}
	}
	
	public float speed() {
		float speed = baseSpeed;
		if (buff(Lyre.SonicSlow.class) != null) speed *= 0.5f;
		speed *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.gravityFieldSpeedMultiplier( this );
		if ( buff( Cripple.class ) != null ) speed /= 2f;
		if ( buff( Stamina.class ) != null) speed *= 1.5f;
		if ( buff( Adrenaline.class ) != null) speed *= 2f;
		if ( buff( Haste.class ) != null) speed *= 3f;
		if ( buff( Dread.class ) != null) speed *= 2f;
		//空手道精神·饥渴难耐（2026-11-19）：+50% 移速
		if ( buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateThirstBuff.class ) != null)
			speed *= 1.5f;
		//试炼之地·虾哥祝福（2026-10-31）：仅试炼模式挂载且已获得时生效，+50% 移速。
		if ( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrialBlessing.effective(this) ) speed *= 1.5f;

		//强化石·女猎手方向1【精灵猎手】：处于箭雨区域内按「扩大箭雨」点数获得 50%/100% 移速
		if ( this instanceof Hero ){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArrowRainArea area =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArrowRainArea.class );
			if ( area != null && area.inArea( pos ) ){
				int fanPts = ((Hero)this).pointsInTalent( Talent.FAN_OF_BLADES );
				if ( fanPts >= 4 ) speed *= 2f;
				else if ( fanPts >= 2 ) speed *= 1.5f;
			}

			//强化石·战士×狂战士「愤怒」：击杀叠层的移速增幅（15%/层，封顶50%）
			speed *= com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
					.speedAmp( (Hero) this );
		}

		speed *= Swiftness.speedBoost(this, glyphLevel(Swiftness.class));
		speed *= Flow.speedBoost(this, glyphLevel(Flow.class));
		speed *= Bulk.speedBoost(this, glyphLevel(Bulk.class));
		speed *= GemBuffs.windLandingSpeedMult(this);

		//地形移速倍率（雪原冰面 ×1.5，即移动耗时 ÷1.5 = 移动快 50%）。
		//只作用于"移动耗时"（移动结算 = 1/speed()）；攻击耗时走 attackDelay()、技能走 spend(TICK)，均不受影响。
		//局外/无关卡/生成期为 null → 中性 1f，避免 NPE。
		speed *= (Dungeon.level == null ? 1f : Dungeon.level.terrainSpeedMultiplier( this ));

		//矿洞蜘蛛·蜘网铺路（2026-12-01）：桥格上的敌人移速 -50%
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.spiderBridgeSlows( this )){
			speed *= 0.5f;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYinArena.ChainSlow chains =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYinArena.ChainSlow.class);
		if (chains != null) {
			speed = chains.effectiveSpeed(speed);
		}

		ChessKit kit = ChessKit.of(this);
		return kit == null ? speed : speed * kit.moveMultiplier((Mob) this);
	}

	//currently only used by invisible chars, or by the hero
	public boolean canSurpriseAttack(){
		return true;
	}
	
	//used so that buffs(Shieldbuff.class) isn't called every time unnecessarily
	private int cachedShield = 0;
	public boolean needsShieldUpdate = true;
	
	public int shielding(){
		if (!needsShieldUpdate){
			return cachedShield;
		}
		
		cachedShield = 0;
		for (ShieldBuff s : buffs(ShieldBuff.class)){
			cachedShield += s.shielding();
		}
		needsShieldUpdate = false;
		return cachedShield;
	}

	//just as above, used to avoid excess calls to buffs()
	protected int cachedIncomingDOT = 0;
	public boolean needsIncomingDOTUpdate = true;

	public int incomingDOT(){
		if (!needsIncomingDOTUpdate){
			return cachedIncomingDOT;
		}

		cachedIncomingDOT = 0;
		for (Buff b : buffs()){
			if (b instanceof Buff.DOTbuff){
				cachedIncomingDOT += Math.round(resist(b.getClass()) * ((Buff.DOTbuff) b).totalIncomingDMG());
			}
		}
		needsIncomingDOTUpdate = false;
		return cachedIncomingDOT;
	}

	/**
	 * 统一治疗入口：吸血/天赋回血/传说天赋回血等玩家回血统一经由此处，
	 * 套用「重伤(HeavyWound)」治疗削减（单次治疗>1才衰减，层数至多10层）。
	 */
	public void heal( int amount ){
		healFrom(amount, this instanceof Mob ? (Mob) this : null);
	}

	/** 棋局治疗显式传递治疗者，避免把反击、吸血或异步回调记给当前行动者。 */
	public void healFrom(int amount, Mob source) {
		int before = HP;
		applyHealing(amount);
		if (HP > before && source != null && source.chessUnit != null) {
			com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(source, this, HP - before);
		}
	}

	private void applyHealing(int amount) {
		if (!isAlive() || amount <= 0) return;
		ChessKit kit = ChessKit.of(this);
		if (kit != null && HP < HT) amount = kit.amplifyRecovery((Mob) this, amount, true);
		amount = HeavyWound.reduceHeal( this, amount );
		if (amount <= 0) return;
		//词条挑战：治疗护盾增幅（仅英雄本人治疗生效）
		if (this == Dungeon.hero){
			amount = Math.max(1, Math.round(amount * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
		//怪物词条·治疗护盾增幅：怪物治疗生效（含怪物挑战中怪物的回血）
		} else if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
			amount = Math.round(amount * com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.healShieldBoostMultiplier(this));
		}
		HP = Math.min( HT, HP + amount );
		//地牢之弈·注魂法杖：对友军施加治疗时，施法者也获得 50% 效果
		Actor curActor = Actor.currentActor();
		if (curActor instanceof Mob && curActor != this) {
			ChessKit.onAllySupport( (Mob) curActor, this, amount, true );
		}
		if (this instanceof Mob) {
			ChessKit.onRecoveryEvent( curActor instanceof Mob ? (Mob) curActor : null, (Mob) this, amount );
		}
	}

	/** Physical skills which bypass attack(). Keep the original source for modifiers and kill credit. */
	public final void damageFromPhysicalAttack(int damage, Object source) {
		damageFromAttack(damage, source, damage);
	}

	/** A hit may include a separate true-damage bonus. Default to the existing virtual damage path. */
	protected void damageFromAttack(int damage, Object source, int physicalPart) {
		damage(damage, source);
	}

	/** Native limits applied by subclasses before super.damage also cover the Grim part of this hit. */
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		return Math.min(room, bonus);
	}

	/** Adjust damage at the point where it would reduce life, after shields and other reductions. */
	protected int adjustHealthDamage(int damage, Object source) {
		return damage;
	}
	
	@SuppressWarnings({"unchecked"})
	public void damage( int dmg, Object src ) {

			//钥匙房伤害隔离（2026-11-19 玩家设定）：玩家位于未开启的钥匙房内时，无法对房外怪物造成伤害
			if (Mob.lockedRoomDamageBlocked( this, src )) {
				//归属标记已参与本次判定 → 立即清空，避免残留到下一次无关伤害
				lastHitAttacker = null;
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( Mob.class, "locked_room_immune" ) );
				}
				return;
			}

			//地牢对弈（2026-11-24 玩家口径）：对弈场内英雄及其物品无法对场上任何单位造成伤害
			if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.heroDamageBlocked( this, src )) {
				//归属标记已参与本次判定 → 立即清空，避免残留到下一次无关伤害
				lastHitAttacker = null;
				return;
			}

			//宝可梦模式（玩家 2026-11-09 口径）：存在存活宠物时，英雄及其携带/投出的物品不能对怪物造成伤害；
			//无存活宠物时放行英雄/物品伤害；宠物（ALLY）与环境伤害（陷阱/深渊等）照常放行。
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
					&& this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
					&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this).alignment == Alignment.ENEMY
					&& (src == Dungeon.hero || src instanceof com.shatteredpixel.shatteredpixeldungeon.items.Item)) {

				//有存活宠物：英雄不能直接伤害怪物
				if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.hasLivingPet()){
					return;
				}

				//无宠物（玩家口径 2026-11-12）：英雄可以攻击，但伤害下降 50%，最低 1；
				//伏击（目标未察觉/沉睡，见 Mob.surprisedBy）时造成全额伤害
				if ( !((Mob) this).surprisedBy( Dungeon.hero, true ) ){
					dmg = Math.max( 1, Math.round( dmg * 0.5f ) );
				}
			}

			if (!isAlive() || dmg < 0) {
				return;
			}

			//传奇天赋·灵视（2026-12-02）：被灵视削弱过的单位造成的直接伤害 -10%
			//（每单位限一次、不叠加；只作用于该单位作为伤害来源的直接伤害）
			if (dmg > 0 && src instanceof Char && src != this) {
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.TrueSightMark mark =
						((Char) src).buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.TrueSightMark.class);
				if (mark != null && mark.weakened()) {
					dmg = Math.max(1, Math.round(dmg * 0.9f));
				}
			}

			//传奇天赋：永恒燃烧（2026-11-21 方案A）：
			//自身免疫灼烧 BUFF（Burning 无法附着）；受到小于 5 点的火焰伤害时转化为治疗。
			//灼烧 DOT 属于「小于 5 点的灼烧伤害」，直接免疫、不转化为治疗。
			if (this instanceof Hero && dmg > 0
					&& Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ETERNAL_FLAME )
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.isFireSource( src )) {
				if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning) {
					return;
				}
				if (dmg < 5) {
					if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, "+" + dmg );
					heal( dmg );
					return;
				}
			}

			//悟心之拳·无我（2026-11-19）：受到玩家/友方直接伤害立即结束
			if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoSelf.class ) != null
					&& src instanceof Char && Dungeon.hero != null
					&& ((Char) src).alignment == Dungeon.hero.alignment) {
				Buff.detach( this, com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoSelf.class );
			}

			//悟心之拳·空无之拳（2026-11-19）：
			//非近战伤害归零；近战伤害封顶 1；同一敌人 10 回合内累计 12 次（BOSS 100 次）直接死亡。
			if (alignment == Alignment.ENEMY && src == Dungeon.hero && Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker
							.hasVoidFist( Dungeon.hero )) {
				if (!com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.voidFistMeleeWindow) {
					return;
				}
				dmg = Math.min( 1, dmg );
				if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.VoidFistHits.noteMeleeHit( this )) {
					if (this instanceof Mob) {
						((Mob) this).die( Dungeon.hero );
					}
					return;
				}
			}

			//家园屏障合剂：3×3 屏障场优先吸收弹射物伤害
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarrierFieldBuff
					.tryBlock( this, dmg, src );
			if (dmg <= 0){
				return;
			}

			//家园适应性魔药：同类型伤害在短窗口内 -30%，并刷新适应持续时间
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdaptiveResistance
					.reduce( this, dmg, src );

			//宝可梦模式野怪特性：元素减伤 / 柔软 / 蓄水护盾 / 孢子 / 静电
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
					&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildMonsterTraits
						.onDamage( (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this, dmg, src );
			}
			//宝可梦模式·性格：受到伤害乘区（暴躁 +5%）
			dmg = Math.max( 0, Math.round( dmg
					* com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
							.damageTakenMultiplier( this ) ) );

			//超级饰品·超级旋风无敌逆天陷阱元件：所有陷阱伤害增幅
			if (src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
							com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap.class)){
				int lvl = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.activeLevel(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap.class);
				dmg = Math.round(dmg * com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap
						.trapDamageMultiplier(lvl));
			}

			//超级饰品·烈火之心/阎魔之心：火焰伤害 +15%+5%/级（水中失效；只增幅对敌方单位造成的火焰伤害）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob && dmg > 0 && src != null
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.isFireSource(src)
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.passiveActive()){
				int lvl = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.activeLevel(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.class);
				if (lvl >= 0){
					dmg = Math.max(1, Math.round(dmg
							* (1f + com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart.fireBonus(lvl) / 100f)));
				}
			}

			//超级饰品·黑暗护符：被削弱的怪物最大防御下降（仅物理伤害）
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
					&& src != null && !com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(src.getClass())){
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.NerfBuff nerf =
						buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.DarkAmulet.NerfBuff.class);
				if (nerf != null && nerf.def > 0){
					dmg = Math.max(1, dmg - nerf.def);
				}
			}

			//无尽循环：敌方怪物造成的伤害按循环数复利增长。
			//放在统一入口而不是 Char.attack，才能覆盖远程投掷物/法术弹/技能等不走 attack 的伤害。
			//远程/法术/技能常以特效对象（LightBeam/AcidSpit/DarkBolt…）甚至 Buff 作 src，
			//此时用 hit() 记下的本次命中攻击者补出归属；src 是 Char 时不用它，避免覆盖正常来源。
			Char endlessAttacker = null;
			if (src instanceof Char && ((Char) src).alignment == Alignment.ENEMY){
				endlessAttacker = (Char) src;
			} else if (!(src instanceof Char)
					&& lastHitAttacker != null
					&& lastHitAttacker.alignment == Alignment.ENEMY){
				endlessAttacker = lastHitAttacker;
			}
			//只放大对非敌方单位造成的伤害：敌方互殴 / 脚本自伤保持原值
			//克苏鲁不走通用乘区：普攻在 attackProc 按原逻辑接 1.2^循环，技能在各自结算点接专属 1.5^循环
			if (Dungeon.endless && Dungeon.endlessLoops > 0 && dmg > 0
					&& endlessAttacker != null && alignment != Alignment.ENEMY
					&& !(endlessAttacker instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu)){
				long boosted = Math.round(dmg * (double)Dungeon.endlessDmgMul());
				dmg = (int)Math.min(Integer.MAX_VALUE - 1, boosted);
			}

			//恶魔法师·邪恶碎片法阵：阵内敌人攻击力 -10%/-15%（覆盖近战/远程/技能，统一按来源归属）
			if (dmg > 0 && endlessAttacker != null){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.applyMagicCircleEnemyDamage( endlessAttacker, dmg );
			}

			//赌徒房决斗隔离：决斗者与外界互不造成伤害（双向；玩家绝不会被误伤）
			boolean duelBlocked = Mob.duelDamageBlocked( this, src );
			//归属标记已参与本次结算 → 不论后面是否因格挡/免疫提前 return 都立即清空，
			//否则会残留到下一次无关伤害（陷阱/持续伤害）的归属判定
			lastHitAttacker = null;
			if (duelBlocked) {
				return;
			}

			//骑士礼仪：进食期间受伤标记（含被盾牌/格挡完全吸收的伤害）
			if (dmg > 0){
				com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.markMealDamage(this);
			}

			//易碎/完整/钻石锁链甲：耐久计数必须先于骑士盾牌的「0 伤害提前 return」，
			//否则盾牌全额格挡时骑士盔甲永远不会掉耐久（用户反馈）。
			if (this == Dungeon.hero
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.onDamaged(
						(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
			}

			//圣光之盾：持续期间免疫物理伤害；+2 免疫魔法；+3 免疫毒/腐蚀/中毒
			if (this == Dungeon.hero && dmg > 0){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.holyShieldAbsorb((Hero)this, dmg, src);
				if (dmg == 0){
					if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(
							com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.class, "immune"));
					return;
				}
			}

			//剑仙·千万剑决「净化」+2/+3：物理免疫
			if (this == Dungeon.hero && dmg > 0
					&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PurifyShield.class ) != null
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail
							.isPhysicalDamageSource( src )){
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PurifyShield.class ).showImmune();
				return;
			}

			//骑士·因为怕痛：护甲百分比物理减伤
			if (this == Dungeon.hero && dmg > 0){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.applyArmorPercentDR((Hero)this, dmg, src);
			}

			//观察者模式·第二阶段（玩家口径 2026-10-11 调整）：基础伤害增幅 +25%；
			//当前装备武器等级 ≤2（含空手，按 0 级）时进一步提升至 +35%。
			//口径仍是玩家拍的「只判 src == 英雄」—— 法杖/投掷物这些**不把英雄当 src** 的伤害不在此列
			//（这是玩家明确选过的取舍，不是漏写）；反过来英雄挨打时 this == 英雄，也不可能重复计入。
			//位置：放在所有「this == 英雄」的减伤分支**之前**，加的是「打出去的那一刀」的原始伤害。
			if (src == Dungeon.hero && this != Dungeon.hero
					&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.phase2()) {
				com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = Dungeon.hero.belongings.weapon();
				int wLvl = (w == null) ? 0 : w.level();
				dmg = Math.round( dmg * (wLvl <= 2 ? 1.35f : 1.25f) );
			}

			//变怪物挑战·临死温暖「狂暴」：受伤 ×1.15（内部自判 Buff 存在；非本挑战恒 1f）
			float warmthTake = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.warmthBerserkDamageTakenMultiplier( this );
			if (warmthTake != 1f && dmg > 0){
				dmg = Math.round( dmg * warmthTake );
			}

			//剑术大师：防守反击（格挡期间免疫一切伤害并反弹首次攻击）
			if (this == Dungeon.hero){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.onHeroDamaged((Hero)this, dmg, src);
				if (dmg == 0){
					return; //已格挡
				}
			}

			//剑仙：剑阵完全格挡一次物理伤害 / 踏剑而行 +3 近身减伤
			if (this == Dungeon.hero){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.onHeroDamaged( (Hero)this, dmg, src );
				if (dmg == 0){
					return; //剑阵已格挡
				}
			}

			//变怪物挑战·矮人武僧·格挡（每场战斗完全格挡 1/2 次伤害；完美格挡→立刻反击）
			if (this == Dungeon.hero && dmg > 0){
				int monkBlocked = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.monkBlockDamage( (Hero)this, dmg, src );
				if (monkBlocked == 0){
					return; //已格挡
				}
				dmg = monkBlocked;
			}

			//变怪物挑战·巨钳螃蟹：坚不可摧（物理≥20 减伤）+ 被动战斗格挡（含「康住」陷阱格挡）
			if (this == Dungeon.hero && dmg > 0){
				int crabLeft = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.crabBlockDamage( (Hero)this, dmg, src );
				if (crabLeft == 0){
					return; //已格挡
				}
				dmg = crabLeft;
			}

			//变怪物挑战·黑暗骑士兽人·黑暗之铠：物理伤害在 DR 与护盾之前先 ×0.85/×0.70（硬门槛在实现内）。
			//只处理**非 Char 来源**（陷阱/坠落等）：近战/远程/投掷等「Char 攻击」路径的 DR 在 Char.attack
			//内结算，其"DR 之前"的同一减免已由 Hero.defenseProc 承担，此处跳过以避免重复打折。
			if (this == Dungeon.hero && dmg > 0 && !(src instanceof Char)){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.darkArmorReduce( (Hero)this, dmg, src );
			}

			//双节棍武技：乱棍连击期间格挡所有伤害
			if (this == Dungeon.hero && dmg > 0
					&& ((Hero)this).buff(com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.NunchakuGuardBuff.class) != null){
				return; //格挡连击全程所有伤害
			}

		//传奇天赋：弹射物屏障（远程弹道伤害优先由屏障承担）
		if (this == Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onProjectileBarrierBlock((Hero)this, dmg, src);
			if (dmg == 0){
				return; //屏障完全吸收
			}
		}

		//饰品「罡气护符」：气体护盾拦截远程弹道伤害（仅弹道，不挡激光/闪电；与弹射物屏障叠加时由屏障统一承担）
		if (this == Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman.onGasShieldBlock((Hero)this, dmg, src);
			if (dmg == 0){
				return; //护盾完全吸收
			}
		}

		//传奇天赋：净化（状态伤害触发/归零）
		if (this == Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onPurifyDot((Hero)this, dmg, src);
			if (dmg == 0){
				return; //已被净化
			}
		}

		//传奇天赋：健康资本（满血 -5%）+ 地形杀（按当前强度减免）
		if (this == Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.heroDamageTaken((Hero)this, dmg);
		}

		//亡灵术士：黑暗之盾（维嘉子职业，抵挡远程/陷阱伤害与效果）
		if (this == Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onDarkShieldBlock((Hero)this, dmg, src);
			if (dmg == 0){
				return; //完全阻挡
			}
		}

		//大力士：眼疾手快（拳击手，概率格挡远程弹道攻击）
			if (this == Dungeon.hero){
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onFastHandsBlock((Hero)this, dmg, src);
				if (dmg == 0){
					return; //完全格挡
				}
			}

			//小水晶盾牌【坚硬】：装备且力量达标时，1回合内至多受到
			//max(20%, 35%-2%×等级)×最大生命值的伤害，多余伤害无效
			//（仅免疫伤害数值，攻击附带的状态效果不受影响；真实伤害豁免）
			if (this == Dungeon.hero){
				dmg = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield.onHardenedCap((Hero)this, dmg);
				if (dmg == 0){
					return; //本回合额度已耗尽，伤害完全无效
				}
			}

			//藤甲：近战<=1伤害变为0、免伤值额外抵挡、火焰伤害翻倍
			if (this == Dungeon.hero){
				dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor.onDamage((Hero)this, dmg, src);
				if (dmg == 0){
					return; //完全格挡近战攻击
				}
			}

		//BOSS词条（词条挑战）：适应——同类伤害每次累加 -40%，换类归零
		if (this instanceof Mob){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.onBossDamaged( this, dmg, src );
		}

		//BOSS困难词条挑战：魔能屏障——BOSS 受魔法伤害后 4 回合内魔法伤害 -30%（不叠加，仅刷新时长；隐藏 buff）
		if (this instanceof Mob){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.onBossMagicWard( this, dmg, src );
		}

		//困难词条挑战·次级BOSS（MINIBOSS）：额外 20% 物理减免 + 「≥30 点每 5 点 -3」
		//（只对物理伤害生效；真实伤害豁免。详见 BossAffixFuncs.onMiniBossHarderDamage；
		// 新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 按无挑战基准结算，跳过本加成）
		if (this instanceof Mob
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.miniBossBaseline()){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.onMiniBossHarderDamage( this, dmg, src );
		}

		//BOSS词条·适应 ADAPT 累加满 100% = 对该伤害类型"完全免疫"：
		//与 isInvulnerable 走**同一个「无敌」分支**（飘「无敌」+ 整段跳过伤害结算）。
		//原先靠 `Math.round(dmg * 0)` 把伤害静默减到 0 —— 没有语义标记，下游（如矮人王二阶段削盾保底）
		//会把"0 伤害"误当"伤害已结算"而条件恒真、同帧死循环卡死（BUG-20261015-13 / BUG 026 同型）。
		if (isInvulnerable(src.getClass())
				|| (this instanceof Mob
					&& com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.adaptImmune(this, src))){
			if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));
			return;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.tryReverseProjectile(this, dmg, src)){
			return;
		}

		//变怪物挑战·开拓者机器人·铁头+2：免疫中毒伤害（中毒BUFF免疫见 MobFormTracker.immunities）
		if (this == Dungeon.hero && dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.pioneerPoisonDamageImmune( (Hero)this, src )){
			dmg = 0;
		}

		if (!(src instanceof LifeLink || src instanceof Hunger) && buff(LifeLink.class) != null){
			HashSet<LifeLink> links = buffs(LifeLink.class);
			for (LifeLink link : links.toArray(new LifeLink[0])){
				if (Actor.findById(link.object) == null){
					links.remove(link);
					link.detach();
				}
			}
			dmg = (int)Math.ceil(dmg / (float)(links.size()+1));
			for (LifeLink link : links){
				Char ch = (Char)Actor.findById(link.object);
				if (ch != null) {
					ch.damage(dmg, link);
					if (!ch.isAlive()) {
						link.detach();
						if (ch == Dungeon.hero){
							Badges.validateDeathFromFriendlyMagic();
							Dungeon.fail(src);
							GLog.n( Messages.get(LifeLink.class, "ondeath") );
						}
					}
				}
			}
		}

		//传奇天赋：愤怒（战士专属：每损失10%生命值提升5%伤害，作用于英雄造成的所有对敌伤害）
		if (this != Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRageDamage(this, dmg, src);
		}

		//BOSS词条（词条挑战）：愤怒——BOSS 造成的一切伤害随其已损失生命提升（每损失5%生命 +2%）
		if (this == Dungeon.hero && src instanceof Mob){
			dmg = Math.round(dmg * com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.rageMultiplier( (Mob)src ));
		}

		//传奇天赋：第十二期对敌伤害统一钩子（回归基本功 +35%、珠光护手魔法暴击、先攻标记、牢笼 30% 真实伤害）
		if (this != Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onLegendDamageHook(this, dmg, src);
		}

		//魔法装备增幅：魔法戒指倍率 + 魔法斗篷固定加值（英雄对敌魔法伤害；不改动传奇天赋既有逻辑，仅追加）
		if (this != Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.onHeroMagicDamage(this, dmg, src);
		}

		//元素精灵·装甲主动技天赋：魔抗削弱（敌人每有一个负面状态 → 其受到的魔法伤害提升）
		if (this != Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfArmorFuncs.onMagicVulnerability(this, dmg, src);
		}

		//元素精灵·石巨像「冲锋！」：被束缚期间受到英雄与石像的伤害提升
		if (this != Dungeon.hero){
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfColossusFuncs.onChargeVulnerability(this, dmg, src);
		}

		//temporarily assign to a float to avoid rounding a bunch
		float damage = dmg;

		//if dmg is from a character we already reduced it in Char.attack
		if (!(src instanceof Char)) {
				if (Dungeon.hero.alignment == alignment
						&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
						&& (Dungeon.level.distance(pos, Dungeon.hero.pos) <= 2 || buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)) {
				damage *= 0.9f - 0.1f*Dungeon.hero.pointsInTalent(Talent.AURA_OF_PROTECTION);
			}
		}

		if (buff(PowerOfMany.PowerBuff.class) != null){
			if (buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null){
				damage *= 0.70f - 0.05f*Dungeon.hero.pointsInTalent(Talent.LIFE_LINK);
			} else {
				damage *= 0.75f;
			}
		}

		Terror t = buff(Terror.class);
		if (t != null){
			t.recover();
		}
		Dread d = buff(Dread.class);
		if (d != null){
			d.recover();
		}
		Charm c = buff(Charm.class);
		if (c != null){
			c.recover(src);
		}
		if (!(src instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.Bolt) && this.buff(Frost.class) != null){
			Buff.detach( this, Frost.class );
		}
		if (!(src instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.Bolt) && this.buff(MagicalSleep.class) != null){
			Buff.detach(this, MagicalSleep.class);
		}
		if (this.buff(Doom.class) != null && !isImmune(Doom.class)){
			damage *= 1.67f;
		}
		if (alignment != Alignment.ALLY && this.buff(DeathMark.DeathMarkTracker.class) != null){
			damage *= 1.25f;
		}

		//two separate things can convert dmg to bleed, we handle that here
		//we do this before modifiers are applied back to dmg as we don't want to stack them twice (from this and bleed)
		float bleedAmt = 0;
		Class bleedSrc = null;
		if (src instanceof Char && ((Char) src).buff(Sickle.HarvestBleedTracker.class) != null){
			if (!isImmune(Bleeding.class)){
				bleedAmt = dmg;
				bleedSrc = Sickle.HarvestBleedTracker.class;
			}
			((Char) src).buff(Sickle.HarvestBleedTracker.class).detach();
		} else if (src instanceof Char && ((Char) src).buff(Vorpal.VorpalTracker.class) != null){
			if (!isImmune(Bleeding.class)){
				bleedAmt = ((Char) src).buff(Vorpal.VorpalTracker.class).powerMulti*(2+dmg/2f);
				bleedSrc = Vorpal.class;
			}
			((Char) src).buff(Vorpal.VorpalTracker.class).detach();
		}

		Class<?> srcClass = src.getClass();
		if (!bypassTrueDamageDR) {
			if (isImmune( srcClass )) {
				damage = 0;
			} else if (properties().contains(Property.BOSS)
					&& ScrollOfPsionicBlast.class.isAssignableFrom(srcClass)) {
				//灵爆秘卷·BOSS 级单位最终总减免（用户设定 2026-10-22）：
				//默认减免 50%；开启「词条挑战」或「绝命头目」时为 80%（即只承受 20%）。
				//直接覆盖 resist() 的 BOSS 固有 0.5，二者是"最终总减免"口径，不叠加（避免变成 25%/10%）。
				boolean hard = Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE)
						|| Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.STRONGER_BOSSES);
				damage *= hard ? 0.2f : 0.5f;
			} else {
				damage *= resist( srcClass );
			}

			//词条挑战：元素伤害减免（元素类伤害源 ×(1-X%)）
			if (this == Dungeon.hero && damage > 0){
				float affixElemResist = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.elemResist();
				if (affixElemResist > 0f){
					for (Class elemClass : com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements.RESISTS){
						if (elemClass.isAssignableFrom(srcClass)){
							damage *= (1f - Math.min(0.95f, affixElemResist));
							break;
						}
					}
				}
			}

			//怪物词条·元素伤害减免（元素类伤害源 ×(1-X%)，元素集合沿用既有口径）
			if (this instanceof Mob && damage > 0){
				float affixElemMult = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.elemResistMultiplier( this );
				if (affixElemMult != 1f){
					for (Class elemClass : com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements.RESISTS){
						if (elemClass.isAssignableFrom(srcClass)){
							damage *= affixElemMult;
							break;
						}
					}
				}
			}

			//怪物词条·伤害减免（作用于所有伤害类型）
			if (this instanceof Mob && damage > 0){
				damage *= com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.damageReductionMultiplier( this );
			}

			//怪物词条·物理伤害减免（仅物理伤害 ×(1-X%)；与上面的「伤害减免」互斥、不会同时出现）
			float physIgnore = (src instanceof Char && ((Char) src).armorPiercingTarget == this)
					? Math.max(0f, Math.min(1f, ((Char) src).armorPiercingFraction))
					: 0f;
			if (physIgnore < 1f && this instanceof Mob && damage > 0){
				float affixPhysMult = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.physReduceMultiplier( this );
				if (affixPhysMult != 1f
						&& com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource( src )
						&& !(src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SwampBeast)){
					float effectiveMult = 1f - (1f - affixPhysMult) * (1f - physIgnore);
					damage *= effectiveMult;
				}
			}

			//词条挑战：伤害减免（全身合计上限 50%，作用于所有伤害类型；仅英雄本人）
			if (this == Dungeon.hero && damage > 0){
				damage *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.damageReductionMultiplier();
			}

			//狂暴战士·忍痛 +2/+3：狂暴期间伤害减免 10%/20%（作用于所有伤害类型；仅英雄本人）
			if (this == Dungeon.hero && damage > 0){
				damage = com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs
						.applyEndureDR( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, damage );
			}
		}

		dmg = Math.round(damage);

		if (!bypassTrueDamageDR) {
			//we ceil these specifically to favor the player vs. champ dmg reduction
			// most important vs. giant champions in the earlygame
			for (ChampionEnemy buff : buffs(ChampionEnemy.class)){
				dmg = (int) Math.ceil(dmg * buff.damageTakenFactor());
			}
		}

		//连打·易伤：受到所有来源的伤害提高 12%（触发连打的那次伤害本身不放大，避免自我增伤）
		if (dmg > 0 && this instanceof Mob
				&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.ComboVulnerable.class) != null
				&& !(src instanceof LegendTalentFuncs.ComboStrikeDamage)){
			dmg = (int) Math.ceil(dmg * 1.12f);
		}
		
		//反弹射物护甲：魔弹（法杖/法师法杖弹道）命中时消耗1层充能使伤害无效
		if (dmg > 0 && this == Dungeon.hero
				&& (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff)
				&& com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor.tryBlock( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this )){
			dmg = 0;
		}

		//全能护甲 / 地牢之弈（烈火之心 / 全能护甲）：火焰/电流元素免疫与抵挡
		ChessKit elemChessKit = ChessKit.of( this );
		if (elemChessKit != null && elemChessKit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.FLAME_HEART)
				&& ChessKit.isFireDamageSource( src )) {
			return;
		}
		if (dmg > 0 && elemChessKit != null) {
			if (ChessKit.isFireDamageSource( src )) {
				dmg = Math.max( 0, dmg - elemChessKit.fireResistRoll( (Mob) this ) );
			}
			if (dmg > 0 && ChessKit.isShockDamageSource( src )) {
				dmg = Math.max( 0, dmg - elemChessKit.shockResistRoll( (Mob) this ) );
			}
		}
		if (dmg > 0 && (com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.isFireSource( src )
				|| com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.isShockSource( src ))){
			if (com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.isFireSource( src )){
				dmg -= com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.fireDrRoll( this );
			} else {
				dmg -= com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.shockDrRoll( this );
			}
			if (dmg < 0) dmg = 0;
		}

		//TODO improve this when I have proper damage source logic
		boolean mechaPioneerMagic = AntiMagic.RESISTS.contains(src.getClass());
		if (mechaPioneerMagic){
			//机甲驾驶员·开拓者被动（2026-11-27）：受魔法伤 → 魔抗 +1~4（持续到下次不同类型伤害切换）
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff pioneer =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff.class);
			if (pioneer != null){
				pioneer.onDamaged(true);
				dmg -= pioneer.magicBonus();
			}
			dmg -= AntiMagic.drRoll(this, glyphLevel(AntiMagic.class));
			if (buff(ArcaneArmor.class) != null) {
				dmg -= Random.NormalIntRange(0, buff(ArcaneArmor.class).level());
			}
			//魔女斗篷：额外魔法抵挡（独立随机，与秘法护甲/反魔法符文叠加）
			dmg -= com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.drRoll(this);
			//全能护甲：额外魔法抵挡（独立随机，与反魔法符文/魔女斗篷叠加）
			dmg -= com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDrRoll(this);
			//圣骑士铠甲：额外魔法抵挡（独立随机，与反魔法符文/秘法护甲/魔女斗篷/全能护甲叠加）
			dmg -= com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDrRoll(this);
			//词条挑战：魔抗增幅（固定值减魔法伤害；仅英雄本人）
			if (this == Dungeon.hero){
				dmg -= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicResist();
				//变怪物挑战·开拓者机器人·适应性：魔抗固定减伤
				dmg -= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks
						.magicResistBonus( (Hero)this );
			//怪物词条·魔抗增幅（沿用现有魔抗口径；普通/稀有怪物，每次受击区间掷点）
			} else if (this instanceof Mob){
				int magicResist = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.magicResistRoll( this )
						+ ((Mob)this).magicResistRoll()
						+ com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveMagicAuraBuff.value( this )
						//绝命头目/词条挑战：所有 BOSS 随楼层获得魔抗（困难词条挑战基础值额外 +1~3）
						+ com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.bossMagicResistRoll( this );
				if (elemChessKit != null) magicResist += elemChessKit.magicResistRoll( (Mob) this );
				//死亡洞窟·蕴魔机器人死亡爆发：友军临时固定魔抗（与其它魔抗加法叠加，10 回合）
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicResistBoost resistBoost =
						buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicResistBoost.class );
				if (resistBoost != null) magicResist += resistBoost.value();
				//词条挑战：法术穿透（魔杖池 46 号）——固定无视目标魔抗点数（口径同穿甲 6 号；破甲才是百分比）
				int magicPen = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicPen( src );
				if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand && Dungeon.hero != null) {
					magicPen += GemEffects.amethystMagicPen(Dungeon.hero);
				}
				if (magicPen != 0){
					//负值（诅咒）会相应提高目标魔抗，与穿甲 6 号同口径
					magicResist = Math.max(0, magicResist - magicPen);
				}
				dmg -= magicResist;
				if (dmg > 0 && src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand && Dungeon.hero != null) {
					dmg = GemEffects.applyWitherMultiplier(Dungeon.hero, this, dmg);
				}
				if (dmg > 0 && ChessKit.witchBarrier(this)) dmg = Math.round(dmg * 0.6f);
				//反魔巨石机器人·绝命精英光环：25% 魔法伤害减免（替换点数魔抗光环）
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveMagicAuraBuff aura =
						buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveMagicAuraBuff.class );
				if (aura != null && aura.eliteReduction() && dmg > 0){
					dmg = Math.max(0, Math.round(dmg * 0.75f));
				}
				//黑暗降临：黑暗怪魔法减免（每阶 20%，80% 封顶）
				float darkCut = com.shatteredpixel.shatteredpixeldungeon.DarknessMode.magicCut( ((Mob)this).darkStage );
				if (darkCut > 0f && dmg > 0){
					dmg = Math.round( dmg * (1f - darkCut) );
				}
			}
			if (dmg < 0) dmg = 0;
		} else if (this == Dungeon.hero && damage > 0){
			//机甲驾驶员·开拓者被动：受物理伤 → 防御 +2~4（持续到下次不同类型伤害切换）
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff pioneer =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.MechaPioneerBuff.class);
			if (pioneer != null){
				pioneer.onDamaged(false);
			}
		}

		//恶魔法师·邪恶碎片法阵：为站在阵内的英雄完全吸收魔法伤害（过量伤害也不作用自身）
		if (dmg > 0 && this == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.tryAbsorbMagicDamage( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, dmg, src )){
			dmg = 0;
		}
		
		if (!(src instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.Bolt) && buff( Paralysis.class ) != null) {
			buff( Paralysis.class ).processDamage(dmg);
		}

		BrokenSeal.WarriorShield shield = buff(BrokenSeal.WarriorShield.class);
		if (!(src instanceof Hunger)
				&& dmg > 0
				//either HP is already half or below (ignoring shield)
				// or the hit will reduce it to half or below
				&& (HP <= HT/2 || HP + shielding() - dmg <= HT/2)
				&& shield != null && !shield.coolingDown()){
			sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(buff(BrokenSeal.WarriorShield.class).maxShield()), FloatingText.SHIELDING);
			shield.activate();
		}

		//cancel bleed if the vorpal hit is going to kill
		if (bleedSrc == Vorpal.class && dmg > (shielding() + HP)){
			bleedAmt = 0;
		}

		if (bleedAmt > 0){
			Bleeding b = buff(Bleeding.class);
			if (b == null){
				b = new Bleeding();
			}
			b.announced = false;
			b.attachTo(this);
			b.set(bleedAmt, bleedSrc);
			sprite.showStatus(CharSprite.WARNING, Messages.titleCase(b.name()) + " " + dmg);
			Splash.at( sprite.center(), -PointF.PI / 2, PointF.PI / 6, sprite.blood(), 10 );
			return;
		}

		int shielded = dmg;

		//持盾骷髅：索敌时完全格挡远程投掷武器(魔法飞弹不格挡)，完全格挡直接返回跳过后续结算
		//真实伤害为独立 damage() 调用不经过此处防御逻辑，近战格挡见 ShieldSkeleton.defenseProc
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton) this).tryBlockRanged(src, dmg)) {
			return;
		}

		//老鼠守卫：同持盾骷髅口径的远程投掷格挡（12 点盾血池，投掷物仅 20% 伤害作用于盾）
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard) this).tryBlockRanged(src, dmg)) {
			return;
		}

		//老鼠守卫随从/腐臭老鼠（鼠符咒召唤的盟友版）：同口径远程投掷格挡
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuardAlly
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuardAlly) this).tryBlockRanged(src, dmg)) {
			return;
		}

		//真盾牌：记录格挡前的格挡值，用于判断本次伤害是否被盾牌格挡
		int shieldBlockBefore = buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff.class ) != null
				? buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff.class ).shielding() : 0;

		//骑士盾牌：格挡已在 Hero.defenseProc（护甲 DR 之前，老鼠守卫 ShieldPool 口径）结算，
		//这里不再重复扣盾，避免同一次攻击扣两次盾血。

		//亡灵术士：痛苦连锁（维嘉，诅咒单位互相连接，伤害均摊给链上全体）
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onPainLinkDamage(this, dmg, src);

		//词条挑战：护甲「反伤」(59)——受到物理攻击伤害后向攻击者反弹固定物理伤害
		//（经其护甲 DR 减免；近战/远程物理攻击皆算，陷阱/坠落/魔法/元素/持续伤害不触发，见 AffixCombatFuncs）
		if (this == Dungeon.hero && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.onHeroPhysicalHit(
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src );
		}

		//词条挑战·防具技能词条（64 无敌 / 66 电爆 / 67 烈狱海 / 68 毒甲 / 69 落石甲）：统一受击入口
		//（65 愤怒 是常驻伤害增幅、70 负面免疫 走 Buff.attachTo；63 地刺待贴图过审后在 T21 接入）
		if (this == Dungeon.hero && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs.onDamaged(
					this, src, dmg );
		}

		//护盾吸收前的伤害值（羊角锤"破盾"额外伤害按被吸收量计算，需要此快照）
		int dmgBeforeClawShield = dmg;

		int shieldBeforeDeathCave = ShieldBuff.totalShielding(this);
		//食人花对盾牌的 50% 减伤只在实体盾池（ShieldPool）结算；护盾（ShieldBuff）按正常伤害吸收。
		int shieldRemainder = ShieldBuff.processDamage(this, dmg, src);
		if (this instanceof Mob && ((Mob) this).chessImpact != null) {
			((Mob) this).chessImpact.shield = Math.max(0, shieldBeforeDeathCave - ShieldBuff.totalShielding(this));
		}
		dmg = Math.max( 0, shieldRemainder );
		//DZ-101：护盾破碎时的过量伤害不传递到本体。护盾仍按正常优先级吸收，
		//只有该怪物自身的护盾池在本次受击前存在时才拦截溢出。
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveDZ101
				&& shieldBeforeDeathCave > 0 && dmg > 0) {
			dmg = 0;
		}
		shielded -= dmg;

		//羊角锤[破盾] + 词条[破盾]：对护盾额外造成伤害（只扣护盾，绝不溢出到本体）
		//额外量 = min(剩余护盾, round(被护盾吸收量 × 合计加成%))，本体伤害与无加成时完全一致
		{
			float clawPct = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer.shieldDamagePct( src );
			float affixPct = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.shieldBreakPct( src );
			float totalPct = clawPct + affixPct;
			//变怪物挑战·豺狼重盾手·蓝盾：击破护盾的额外伤害减少50%/无效（未变形/非本形态恒 ×1）
			totalPct *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.shieldBreakExtraMultiplier( this );
			if (totalPct > 0f){
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer.applyExtraShieldDamage(
						this, dmgBeforeClawShield - dmg, totalPct );
			}
		}

		//真盾牌格挡+反弹附魔：格挡成功时，将减免前的伤害反弹50%给攻击者
		if (this == Dungeon.hero && shielded > 0 && shieldBlockBefore > 0){
			int shieldBlockAfter = buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff.class ) != null
					? buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff.class ).shielding() : 0;
			if (shieldBlockBefore - shieldBlockAfter > 0){
				com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep = ((com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this).belongings.weapon();
				if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
						&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) wep).hasEnchant( com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reflect.class, this )){
					//减免前的伤害 = 被吸收的量 + 剩余伤害
					int reflected = Math.round( (shielded + dmg) * 0.5f );
					if (reflected > 0 && src instanceof Char && src != this){
						((Char) src).damage( reflected, this );
						((Char) src).sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( reflected ) );
					}
				}
			}
		}

		//金板甲：每受到4点实际伤害，伤害-1（护盾/减免后的真实扣血值按4点一档额外减免，
		//在致死判定之前结算，避免把本不致命的伤害误判为致死而白白消耗免死手段）
		if (this == Dungeon.hero && dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightPlateArmor.applyGoldReduction( (Hero) this, dmg );
		}

		//圣骑士铠甲：守护状态——受伤时消耗1层，伤害-减免值（护盾吸收后、致死判定前，最低减到0）
		if (this == Dungeon.hero && dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.wardReduce( (Hero) this, dmg );
		}

		//传奇天赋：濒死反击（冷却 5 个新楼层；受到致死伤害时抵挡，设血为1并获护盾）
		if (this == Dungeon.hero && Dungeon.hasLegendTalent(LegendTalent.DYING_COUNTER)
				&& Dungeon.legendDyingCounterCooldown <= 0
				&& HP > 0 && dmg >= HP){
			Dungeon.legendDyingCounterUsed = true;
			Dungeon.legendDyingCounterCooldown = 5;
			//净化所有负面状态（不朽之渴是斗篷自带的渴血计时，不属于可净化负面状态）
			for (Buff b : buffs().toArray(new Buff[0])){
				if (b.type == Buff.buffType.NEGATIVE
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)){
					b.detach();
				}
			}
			dmg = 0;
			HP = 1;
			DyingCounterShield shieldBuff = Buff.affect(this, DyingCounterShield.class);
			shieldBuff.setShield( HT );
			GLog.w("濒死反击：抵挡致死伤害，获得 " + HT + " 点护盾");
		}

		//能量胸甲：充能完毕受击掉血获得护盾（护盾=该次伤害值，持续6回合）
		if (this == Dungeon.hero && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyChestArmor.onHit((Hero)this, dmg);
		}
		//白银狮子头：致死且无复活/免死手段时，头盔消失抵挡并恢复10点血量
		if (this == Dungeon.hero && HP > 0 && dmg >= HP){
			if (buff(HunkerDownBuff.class) == null){ //装甲"挺住"优先于头盔，避免重复消耗
				dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet.triggerFatal((Hero)this, dmg);
			}
		}

		//始祖不朽斗篷：技能不在冷却且无自保手段时，受致命伤害自动释放「吸血鬼之躯」，
		//并把本次致命伤害转为治疗（不死；冷却中则照常承受）
		if (this == Dungeon.hero && HP > 0 && dmg >= HP){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
					.triggerFatal( (Hero)this, dmg, src );
		}

		//普奇怪物形态进化：天狗面具受怪攻击HP<10达5次，第6次致死且无其他免死手段时免疫死亡进化「天堂制造」
		if (this == Dungeon.hero && HP > 0 && dmg >= HP){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
					.tryTriggerEvolutionOnFatal( (Hero)this, src )){
				dmg = 0;
			}
		}

		//始祖不朽斗篷·吸血鬼之躯：技能生效期间，受到的非魔法伤害与火焰伤害转为治疗（治疗量＝当次伤害）
		if (this == Dungeon.hero && dmg > 0){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs
					.convertDamageToHeal( (Hero)this, dmg, src );
		}

		// 死神属于这一次命中。先预览普攻的实际掉血量，再将追加伤害与普攻一并送入限伤及转阶段逻辑。
		// 不能递归 damage（会重复护甲、适应与受击事件），也不能在最后直接扣除额外的 HP。
		int stoneCap = this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker
				&& (src == null || !AntiMagic.RESISTS.contains(src.getClass()))
				? Math.round(HT * 0.15f) : Integer.MAX_VALUE;
		Grim.GrimTracker grim = src instanceof Char ? ((Char)src).buff(Grim.GrimTracker.class) : null;
		int baseLoss = dmg;
		if (grim != null) {
			int cap = this instanceof Mob ? Math.min(stoneCap, MobAffixFuncs.availableDamage((Mob)this, src)) : stoneCap;
			if (this instanceof Mob && buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm.class) != null) cap = Math.min(cap, 1);
			baseLoss = Math.min(dmg, cap);
			if (baseLoss < cap && (baseLoss > 0 || shielded == 0)) {
				int extra = grim.bonus(this, baseLoss);
				if (this instanceof Mob && extra > 0) extra = BossAffixFuncs.adaptSameHit(this, extra, src);
				if (extra > 0) dmg += limitGrimBonus(baseLoss, extra, cap - baseLoss, src);
			}
		}
		//怪物词条·限伤（单次限伤 / 水晶限伤；只扣一次回合额度）
		if (this instanceof Mob && dmg > 0) dmg = MobAffixFuncs.applyDamageCaps((Mob)this, dmg, src);
		if (dmg > stoneCap) dmg = stoneCap;

		//超*石巨人玩偶：召唤物防御增幅（每级 10% 减伤） + 3 级致死物理抵挡
		//放在 HP -= dmg 之前，护盾/护甲/其它减伤均已结算完毕；仅作用于玩家阵营召唤物。
		if (this != Dungeon.hero && dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon( this )){
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperStoneGolemDoll
					.reduceIncomingDamage( this, dmg );
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperStoneGolemDoll
					.tryPreventFatalPhysical( this, dmg, src );
		}

		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.limitDamage(this, dmg, src);
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)
			dmg = com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.preventFatal(
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)this, dmg);
		//变怪物挑战·开拓者机器人·立体屏蔽场：领域内友军的远程弹道伤害由护盾池优先吸收
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs
				.pioneerDomeAbsorb( this, dmg, src );
		//无实体（地牢之弈·灵魂披风等）：非英雄单位持有 EtherealForm 时单次最终伤害压至 1（死亡笔记处决除外）
		if (this instanceof Mob && dmg > 1
				&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm.class) != null
				&& !(src instanceof ChessKit.ChessDeathNoteDamage)) {
			dmg = 1;
		}
		dmg = adjustHealthDamage(dmg, src);
		if (elemChessKit != null) dmg = elemChessKit.beforeHealthLoss((Mob) this, dmg);
		applyHealthDamage(dmg, src, shielded, dmg > baseLoss ? grim : null);
	}

	/** Settled damage, such as a delayed tick, must not roll the enchantment again. */
	protected final void applyHealthDamage(int dmg, Object src, int shielded) {
		applyHealthDamage(dmg, src, shielded, null);
	}

	/** Final HP deduction and its observers. Input has already passed all modifiers and shields. */
	private void applyHealthDamage(int dmg, Object src, int shielded, Grim.GrimTracker grim) {
		int funHpBefore = HP;
		if (this instanceof Mob && ((Mob) this).chessImpact != null) {
			((Mob) this).chessImpact.record(Math.max(0, Math.min(HP, dmg)));
		}
		HP -= dmg;
		if (this instanceof Mob && dmg > 0) ChessKit.afterHealthLoss((Mob) this, funHpBefore);
		//地牢之弈·圣骑士铠甲：生命低于 25% 时触发失能并开启 5 回合恢复
		if (this instanceof Mob && isAlive()) {
			ChessKit hpKit = ChessKit.of( this );
			if (hpKit != null) hpKit.onHealthChanged( (Mob) this );
		}

		//娱乐挑战「董卓地牢」（2026-11-21 玩家口径）：每次攻击命中导致敌人损失生命时，
		//自身扣除等量生命。用真实伤害结算（不被护甲/减伤二次削减，可致死）。
		//仅英雄造成的伤害计入；英雄自身受伤、环境伤害、持续伤害不反噬。
		//来源只认英雄本人 / 英雄武器 / 法杖，避免护甲反伤、神器反伤、卷轴与炸弹等 Item 效果被误判为「攻击命中」；
		//重入闸保证自扣血过程中触发的反伤不再二次反噬英雄（否则会连锁扣血）。
		if (!dongzhuoReflecting
				&& com.shatteredpixel.shatteredpixeldungeon.Challenges.funEnabled(
						com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_DONGZHUO)
				&& dmg > 0 && this != Dungeon.hero && Dungeon.hero != null && Dungeon.hero.isAlive()
				&& this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) this).alignment == Alignment.ENEMY
				&& (src == Dungeon.hero
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)) {
			int lost = Math.min( dmg, Math.max( 0, funHpBefore ) );
			if (lost > 0) {
				//走真实伤害通道（trueDamageFloat）：Boss 词条等不再二次削减；护盾仍可吸收，死亡流程复用原版
				dongzhuoReflecting = true;
				try {
					Dungeon.hero.trueDamageFloat = true;
					Dungeon.hero.damage( lost, this );
				} finally {
					Dungeon.hero.trueDamageFloat = false;
					dongzhuoReflecting = false;
				}
			}
		}

		//聚合电磁枪：装备中受到电流伤害时额外充能 15%
		if (this == Dungeon.hero && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AggregateRailgun
					.onHeroTookElectricDamage( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src );
			//变怪物挑战·开拓者机器人：电流累计/电场过载
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onHeroTookElectricDamage( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src );
			//自爆铠甲/高爆铠甲：受到敌方攻击伤害后判定充能爆炸
			com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor
					.onHeroAttackDamage( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src );
		}

		//狂暴战士·重振精神：记录英雄在当前战斗中来自各敌对来源的实际掉血（供击杀该怪物时按比例回血）
		if (this == Dungeon.hero && dmg > 0 && src != null){
			int preHp = Math.max( 0, HP + dmg );
			com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs
					.onHeroHpLost( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src, Math.min( dmg, preHp ) );
		}

		//强化石·战士×狂战士「愤怒」：记录敌人对英雄造成的实际掉血（跨战斗按敌 id 累计，供击杀吸血/低血恢复）
		if (this == Dungeon.hero && dmg > 0 && src != null){
			int preHp = Math.max( 0, HP + dmg );
			com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
					.onEnemyHpLost( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src, Math.min( dmg, preHp ) );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
					.onHeroHitDuringReading( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
					.onHeroDamagedByMob( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, src, HP );
		}

		//剑仙·德玛西亚「大反派」：记录敌人对英雄造成的实际掉血（跨战斗累计）
		if (this == Dungeon.hero && dmg > 0 && src instanceof Char){
			int hpLost = Math.min( dmg, Math.max( 0, HP + dmg ) );
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onEnemyHpLost( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, (Char)src, hpLost );
		}

		//多兰护甲（2026-11-03）：充满 100% 后受到怪物攻击伤害且实际掉血 → 消耗充能触发生命水晶恢复
		//（攻击伤害源统一走 isAttackDamageSource 排除法：环境/DOT/饥饿/陷阱/自身友军不触发；
		//  护盾完全吸收时 dmg==0 不进入本分支）
		if (this == Dungeon.hero && dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs.isAttackDamageSource( src )){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor.onDamagedTrigger(
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
		}

		//变怪物挑战·蕴魔机器人·魔法屏障（2026-12-01）：血量低于 50% 时获得魔法免疫（每场战斗一次）
		if (this == Dungeon.hero && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onHeroHpBelowHalfForBarrier( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this );
		}

		//BOSS词条（词条挑战）：按"实际掉血"结算能量护盾（<50% 受击获盾）与镜像分裂（首次 <50%）
		//注意：HP 已扣除，preHp = HP + dmg；纯护盾吸收（dmg==0）不触发
		if (this instanceof Mob && dmg > 0){
			int preHp = HP + dmg;
			int hpLost = Math.min(dmg, Math.max(0, preHp));
			if (hpLost > 0){
				com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs
						.onBossDamageTaken((Mob)this, hpLost);
			}
		}

		//BOSS困难词条挑战：魔能屏障触发——BOSS（Property.BOSS）受到魔法伤害（实际掉血）后
		//获得/刷新 4 回合魔法减伤 30%（隐藏 buff；触发的那一击本身不减免）
		if (this instanceof Mob && dmg > 0){
			com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs
					.onBossMagicDamageTaken((Mob)this, src);
		}

		//魔法斗篷窗口：按实际掉血结算（宇宙斗篷：无敌期间造成魔法伤害 → 回血100% + 左右飞弹）
		if (dmg > 0 && this != Dungeon.hero){
			int hpBeforeApply = Math.max( 0, HP + dmg );
			com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs
					.onVictimTookActualDamage( this, Math.min( dmg, hpBeforeApply ), src );
			//元素精灵召唤物：实际伤害回调（腐莓触手吸血 / 灵壤守卫金附着金币）
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs
					.onSummonDealtDamage( this, Math.min( dmg, hpBeforeApply ), src );
		}

		if (grim != null) {
			if (sprite != null && sprite.parent != null) sprite.emitter().burst(ShadowParticle.UP, 5);
			if (!isAlive() && grim.qualifiesForBadge) Badges.validateGrimWeapon();
		}

		if (src instanceof Char && ((Char) src).buff(Kinetic.KineticTracker.class) != null){
			int dmgToAdd = 0;
			//hitting an ally can spend conserved dmg, but not build it
			if (HP < 0 && alignment != ((Char) src).alignment){
				dmgToAdd = -HP;
				dmgToAdd -= ((Char) src).buff(Kinetic.KineticTracker.class).conservedDamage;
				dmgToAdd = Math.round(dmgToAdd * Weapon.Enchantment.genericProcChanceMultiplier((Char) src));
			}
			if (dmgToAdd > 0){
				Buff.affect((Char) src, Kinetic.ConservedDamage.class).setBonus(dmgToAdd);
			} else if (((Char) src).buff(Kinetic.ConservedDamage.class) != null){
				((Char) src).buff(Kinetic.ConservedDamage.class).detach();
			}
			((Char) src).buff(Kinetic.KineticTracker.class).detach();
		}
		
		//大力士【苦痛忍耐】：挺住期间存储承受的伤害
		if (this == Dungeon.hero
				&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class) != null
				&& ((Hero)this).hasTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.SM_PAIN_ENDURANCE)
				&& dmg > 0){
			PainEndurance pe = buff(PainEndurance.class);
			if (pe == null || !pe.inWindow()){
				Buff.affect(this, PainEndurance.class).storedDmg += dmg;
			}
		}

		//装甲主动技：挺住（持有buff期间血量最低为1）
		if (this == Dungeon.hero && buff(HunkerDownBuff.class) != null && HP < 1){
			HP = 1;
			dmg = 0;
		}
		
		if (sprite != null) {
			//defaults to normal damage icon if no other ones apply
			int                                                         icon = FloatingText.PHYS_DMG;
			if (NO_ARMOR_PHYSICAL_SOURCES.contains(src.getClass()))     icon = FloatingText.PHYS_DMG_NO_BLOCK;
			if (AntiMagic.RESISTS.contains(src.getClass()))             icon = FloatingText.MAGIC_DMG;
			//电磁枪链伤害：伤害源是英雄本人，但口径是魔法伤害（同 MagicBoostFuncs.isHeroMagicDamage）
			if (src == Dungeon.hero && Dungeon.hero.belongings != null
					&& Dungeon.hero.belongings.attackingWeapon()
					instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun){
				icon = FloatingText.MAGIC_DMG;
			}
			//元素之石火元素直接伤害：显示火焰图标（优先于魔法图标）
			if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.FireDamage)
				icon = FloatingText.BURNING;
			//恶魔·地狱火焰光环直接伤害：显示火焰图标（2026-11-04）
			if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonImp.Hellfire)
				icon = FloatingText.BURNING;
			if (src instanceof Pickaxe)                                 icon = FloatingText.PICK_DMG;

			//special case for sniper when using ranged attacks
			if (src == Dungeon.hero
					&& Dungeon.hero.subClass == HeroSubClass.SNIPER
					&& !Dungeon.level.adjacent(Dungeon.hero.pos, pos)
					&& Dungeon.hero.belongings.attackingWeapon() instanceof MissileWeapon
					&& !((MissileWeapon) Dungeon.hero.belongings.attackingWeapon()).spawnedForEffect){
				icon = FloatingText.PHYS_DMG_NO_BLOCK;
			}

			//special case for monk using unarmed abilities
			if (src == Dungeon.hero
					&& Dungeon.hero.buff(MonkEnergy.MonkAbility.UnarmedAbilityTracker.class) != null){
				icon = FloatingText.PHYS_DMG_NO_BLOCK;
			}

			if (src instanceof Hunger)                                  icon = FloatingText.HUNGER;
			if (src instanceof Burning)                                 icon = FloatingText.BURNING;
			if (src instanceof Chill || src instanceof Frost)           icon = FloatingText.FROST;
			if (src instanceof GeyserTrap || src instanceof StormCloud) icon = FloatingText.WATER;
			if (src instanceof Burning)                                 icon = FloatingText.BURNING;
			if (src instanceof Electricity)                             icon = FloatingText.SHOCKING;
			if (src instanceof Bleeding)                                icon = FloatingText.BLEEDING;
			if (src instanceof ToxicGas)                                icon = FloatingText.TOXIC;
			if (src instanceof Corrosion)                               icon = FloatingText.CORROSION;
			if (src instanceof Poison)                                  icon = FloatingText.POISON;
			if (src instanceof Ooze)                                    icon = FloatingText.OOZE;
			if (src instanceof Viscosity.DeferedDamage)                 icon = FloatingText.DEFERRED;
			if (src instanceof Corruption)                              icon = FloatingText.CORRUPTION;
			if (src instanceof AscensionChallenge)                      icon = FloatingText.AMULET;

			if (this instanceof Mob && ((Mob) this).chessUnit != null) {
				icon = com.shatteredpixel.shatteredpixeldungeon.ChessStats.damageIcon(src, icon);
			}
			if ((icon == FloatingText.PHYS_DMG || icon == FloatingText.PHYS_DMG_NO_BLOCK) && hitMissIcon != -1){
				if (icon == FloatingText.PHYS_DMG_NO_BLOCK) hitMissIcon += 18; //extra row
				icon = hitMissIcon;
			}
			hitMissIcon = -1;

			//伤害飘字：颜色按伤害类型（暴击纯红 / 真实伤害白 / 普通淡红），动画按「伤害显示模式」设置
			//（默认=原样式；RPG=附近随机偏移+随伤害放大上飘；掉落式=上抛落地弹跳后淡出）
			//完全没有伤害（例如骑士盾牌全额格挡，defenseProc 已把伤害清零）时不显示「0」，
			//格挡数值由盾牌自身用 SHIELDING 图标显示。
			int dmgText = dmg + shielded;
			if (dmgText > 0) {
				int dmgColor = critDamageFloat ? CharSprite.DMG_CRIT
						: (trueDamageFloat ? CharSprite.DEFAULT : CharSprite.DMG_NORMAL);
				sprite.showDamageStatusWithIcon(dmgColor, Integer.toString(dmgText), icon, dmgText, critDamageFloat);
			}
			critDamageFloat = false;
		}

		if (HP < 0) HP = 0;
		if (this instanceof Mob && ((Mob) this).chessUnit != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink
					.onHpLost( this, Math.min(dmg, funHpBefore), src );
		}
		if (dmg > 0) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IronChain
					.onHpLost( this, Math.min(dmg, Math.max(0, funHpBefore)), src );
		}

		if (!isAlive()) {
			//强化石·决斗家：夺命余势·方向（英雄击杀敌人 → 速度/瞬间移动）
			if (src == Dungeon.hero && this != Dungeon.hero && alignment == Char.Alignment.ENEMY){
				com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.onKill((Hero)src, this);
			}
			//家园激励卷轴：英雄击杀计数（含法杖弹/投掷物等物品来源）
			if (this != Dungeon.hero && alignment == Char.Alignment.ENEMY
					&& com.shatteredpixel.shatteredpixeldungeon.items.Item.isHeroSource( src )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.IncentiveScrollBuff
						.onKill( Dungeon.hero, this );
			}
			//传奇天赋：先攻——目标在标记期间死亡时立即结算金币（参照标记到期结算）
			if (src == Dungeon.hero && this != Dungeon.hero && alignment == Char.Alignment.ENEMY){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.FirstStrikeMark mark =
						buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.FirstStrikeMark.class);
				if (mark != null) mark.settle();
			}
			die( src );
		} else if (HP == 0 && buff(DeathMark.DeathMarkTracker.class) != null){
			DeathMark.processFearTheReaper(this);
		}
	}

	//these are misc. sources of physical damage which do not apply armor, they get a different icon
	private static HashSet<Class> NO_ARMOR_PHYSICAL_SOURCES = new HashSet<>();
	{
		NO_ARMOR_PHYSICAL_SOURCES.add(CrystalSpire.SpireSpike.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(GnollGeomancer.Boulder.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(GnollGeomancer.GnollRockFall.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(GnollRockfallTrap.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(DwarfKing.KingDamager.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(DwarfKing.Summoning.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(LifeLink.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(Chasm.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(WandOfBlastWave.Knockback.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(Heap.class); //damage from wraiths attempting to spawn from heaps
		NO_ARMOR_PHYSICAL_SOURCES.add(Necromancer.SummoningBlockDamage.class);
		NO_ARMOR_PHYSICAL_SOURCES.add(DriedRose.GhostHero.NoRoseDamage.class);
	}
	
	public void destroy() {
		HP = 0;
		if (this instanceof Mob && ((Mob) this).chessUnit != null) {
			Buff.detach( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.class );
		}
		Actor.remove( this );

		for (Char ch : Actor.chars().toArray(new Char[0])){
			if (ch.buff(Charm.class) != null && ch.buff(Charm.class).object == id()){
				ch.buff(Charm.class).detach();
			}
			if (ch.buff(Dread.class) != null && ch.buff(Dread.class).object == id()){
				ch.buff(Dread.class).detach();
			}
			if (ch.buff(Terror.class) != null && ch.buff(Terror.class).object == id()){
				ch.buff(Terror.class).detach();
			}
			if (ch.buff(SnipersMark.class) != null && ch.buff(SnipersMark.class).object == id()){
				ch.buff(SnipersMark.class).detach();
			}
			if (ch.buff(Talent.FollowupStrikeTracker.class) != null
					&& ch.buff(Talent.FollowupStrikeTracker.class).object == id()){
				ch.buff(Talent.FollowupStrikeTracker.class).detach();
			}
			if (ch.buff(Talent.DeadlyFollowupTracker.class) != null
					&& ch.buff(Talent.DeadlyFollowupTracker.class).object == id()){
				ch.buff(Talent.DeadlyFollowupTracker.class).detach();
			}
		}
	}
	
	public void die( Object src ) {
		//something else is forcing death, so remove death mark to prevent conflicts
		if (buff(DeathMark.DeathMarkTracker.class) != null){
			buff(DeathMark.DeathMarkTracker.class).detachOnDeath();
		}
		destroy();
		if (src != Chasm.class) {
			//无 Sprite 的场景（如后台自动验收）不应因此空指针；正式游戏中 Sprite 总是存在
			if (sprite != null) sprite.die();
			if (!flying && Dungeon.level != null && sprite instanceof MobSprite && Dungeon.level.map[pos] == Terrain.CHASM){
				((MobSprite) sprite).fall();
			}
		}
	}

	//we cache this info to prevent having to call buff(...) in isAlive.
	//This is relevant because we call isAlive during drawing, which has both performance
	//and thread coordination implications
	public boolean deathMarked = false;
	
	public boolean isAlive() {
		return HP > 0 || deathMarked;
	}

	public boolean isActive() {
		return isAlive();
	}

	@Override
	protected void spendConstant(float time) {
		TimekeepersHourglass.timeFreeze freeze = buff(TimekeepersHourglass.timeFreeze.class);
		if (freeze != null) {
			freeze.processTime(time);
			return;
		}

		Swiftthistle.TimeBubble bubble = buff(Swiftthistle.TimeBubble.class);
		if (bubble != null){
			bubble.processTime(time);
			return;
		}

		super.spendConstant(time);
	}

	@Override
	protected void spend( float time ) {

		float timeScale = 1f;
		if (buff( Slow.class ) != null) {
			timeScale *= 0.5f;
			//slowed and chilled do not stack
		} else if (buff( Chill.class ) != null) {
			timeScale *= buff( Chill.class ).speedFactor();
		}
		if (buff( Speed.class ) != null) {
			timeScale *= 2.0f;
		}
		
		super.spend( time / timeScale );
	}
	
	public synchronized LinkedHashSet<Buff> buffs() {
		return new LinkedHashSet<>(buffs);
	}
	
	@SuppressWarnings("unchecked")
	//returns all buffs assignable from the given buff class
	public synchronized <T extends Buff> HashSet<T> buffs( Class<T> c ) {
		HashSet<T> filtered = new HashSet<>();
		for (Buff b : buffs) {
			if (c.isInstance( b )) {
				filtered.add( (T)b );
			}
		}
		return filtered;
	}

	@SuppressWarnings("unchecked")
	//returns an instance of the specific buff class, if it exists. Not just assignable
	public synchronized  <T extends Buff> T buff( Class<T> c ) {
		for (Buff b : buffs) {
			if (b.getClass() == c) {
				return (T)b;
			}
		}
		return null;
	}

	public synchronized boolean isCharmedBy( Char ch ) {
		int chID = ch.id();
		for (Buff b : buffs) {
			if (b instanceof Charm && ((Charm)b).object == chID) {
				return true;
			}
		}
		return false;
	}

	public synchronized boolean add( Buff buff ) {

		if (buff(PotionOfCleansing.Cleanse.class) != null) { //cleansing buff
			if (buff.type == Buff.buffType.NEGATIVE
					&& !(buff instanceof AllyBuff)
					&& !(buff instanceof LostInventory)
					//死亡挑战倒计时不可被免除（2026-11-29 玩家口径）：仅魔法屏障/魔法免疫可挡其伤害
					&& !(buff instanceof com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff)){
				return false;
			}
		}

		//传奇天赋：净化屏障激活期间免疫新负面状态（AllyBuff/LostInventory 不属于可净化的负面状态）
		if (this == Dungeon.hero
				&& buff.type == Buff.buffType.NEGATIVE
				&& !(buff instanceof AllyBuff)
				&& !(buff instanceof LostInventory)
				//死亡挑战倒计时不可被免除（2026-11-29 玩家口径）
				&& !(buff instanceof com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff.active(this)){
			return false;
		}

		//剑术大师：防守反击 / 剑仙：剑阵（格挡期间免疫硬控：麻痹/魅惑/冰冻/缠绕/眩晕/沉睡，并反击眩晕）
		if (this == Dungeon.hero
				&& (buff instanceof Paralysis || buff instanceof Charm || buff instanceof Frost
				|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots
				|| buff instanceof Vertigo || buff instanceof Sleep)
				&& (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.isGuarding((Hero)this)
				|| com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.isFormationGuarding((Hero)this))){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs.isGuarding((Hero)this)
					&& com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs
							.onHardControlBlocked((Hero)this)){
				return false;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onHardControlBlocked((Hero)this)){
				return false;
			}
		}

		//狂热信徒：吞噬·霸体（只免疫控制类负面效果：麻痹/魅惑/冰冻/缠绕/眩晕/沉睡/魔法睡眠，不免疫伤害）
		if (this == Dungeon.hero
				&& (buff instanceof Paralysis || buff instanceof Charm || buff instanceof Frost
				|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots
				|| buff instanceof Vertigo || buff instanceof Sleep || buff instanceof MagicalSleep)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.SuperArmorBuff.active((Hero)this)){
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.SuperArmorBuff.onBlocked((Hero)this);
			return false;
		}

		//元素精灵·元素之石「土」：召唤物霸体（只免疫控制类负面效果，不免疫伤害）
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EarthGuard
				&& (buff instanceof Paralysis || buff instanceof Charm || buff instanceof Frost
				|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots
				|| buff instanceof Vertigo || buff instanceof Sleep || buff instanceof MagicalSleep)
				&& this.buff(com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.GuardSuperArmor.class) != null){
			return false;
		}

		if (sprite != null && buff(Challenge.SpectatorFreeze.class) != null){
			return false; //can't add buffs while frozen and game is loaded
		}

		buffs.add( buff );
		if (Actor.chars().contains(this)) Actor.add( buff );

		//大力士天赋：无畏（获得负面状态时获得护盾；sprite非null排除读档恢复场景）
		if (buff.type == Buff.buffType.NEGATIVE && this == Dungeon.hero && sprite != null){
			com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onNegativeBuff( (Hero)this );
		}

		//亡灵术士天赋：恶性传播 + 诲语（负面效果施加时触发；sprite非null排除读档恢复场景）
		if (buff.type == Buff.buffType.NEGATIVE && sprite != null && Dungeon.hero != null){
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onNegativeBuffApplied( (Hero)Dungeon.hero, this, buff );
		}

		//传奇天赋：净化（受到负面状态时触发净化屏障；AllyBuff/LostInventory 除外；sprite非null排除读档恢复场景）
		if (buff.type == Buff.buffType.NEGATIVE
				&& this == Dungeon.hero
				&& !(buff instanceof AllyBuff)
				&& !(buff instanceof LostInventory)
				&& sprite != null){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onPurifyTrigger( (Hero)this, buff );
		}

		//亡灵术士解锁：单局内对任一非英雄单位身上累计≥3种不同负面效果
		//（sprite非null排除读档恢复场景；不限英雄职业，任何职业达成均解锁）
		if (buff.type == Buff.buffType.NEGATIVE
				&& this != Dungeon.hero
				&& sprite != null
				&& Dungeon.hero != null){
			Set<Class<? extends Buff>> negTypes = new HashSet<>();
			for (Buff b : this.buffs()){
				if (b.type == Buff.buffType.NEGATIVE){
					negTypes.add( b.getClass() );
				}
			}
			if (negTypes.size() >= 3){
				Badges.validateNecromancerUnlock();
			}
		}

		if (sprite != null && sprite.alive && buff.announced) {
			switch (buff.type) {
				case POSITIVE:
					sprite.showStatus(CharSprite.POSITIVE, Messages.titleCase(buff.name()));
					break;
				case NEGATIVE:
					sprite.showStatus(CharSprite.WARNING, Messages.titleCase(buff.name()));
					break;
				case NEUTRAL:
				default:
					sprite.showStatus(CharSprite.NEUTRAL, Messages.titleCase(buff.name()));
					break;
			}
		}

		if (this == Dungeon.hero && buff != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs
					.onHeroControlled( (Hero) this, buff.getClass() );
		}

		return true;

	}
	
	public synchronized boolean remove( Buff buff ) {
		
		buffs.remove( buff );
		Actor.remove( buff );

		return true;
	}
	
	public synchronized void remove( Class<? extends Buff> buffClass ) {
		for (Buff buff : buffs( buffClass )) {
			remove( buff );
		}
	}
	
	@Override
	protected synchronized void onRemove() {
		for (Buff buff : buffs.toArray(new Buff[buffs.size()])) {
			buff.detach();
		}
	}
	
	public synchronized void updateSpriteState() {
		for (Buff buff:buffs) {
			buff.fx( true );
		}
	}
	
	public float stealth() {
		float stealth = 0;

		stealth += Obfuscation.stealthBoost(this, glyphLevel(Obfuscation.class));

		return stealth;
	}

	public final void move( int step ) {
		move( step, true );
	}

	//used in various bits of gameplay logic to determine the direction of movement
	protected int previousPos = -1;

	//travelling may be false when a character is moving instantaneously, such as via teleportation
	public void move( int step, boolean travelling ) {

		//坐标兜底（2026-10-31 修「读档必定崩溃」根因）：目标格非法就整次拒绝。
		//本方法末尾会先写 pos = step 再访问 heroFOV[pos]，非法值写进去会当场越界，
		//pos 被永久污染成负数并进存档 —— 之后读档 addMobSprite / updateFieldOfView 必崩。
		if (Dungeon.level == null || step < 0 || step >= Dungeon.level.length()) {
			com.watabou.utils.DeviceCompat.log( "CharMove", "rejected invalid move "
					+ getClass().getSimpleName() + " " + pos + " -> " + step );
			return;
		}

		//定身：被定住的单位不能主动移动（Roots / 飓风携带 HurricanePinned）。
		//★ 英雄的移动拒绝已在 Hero.getCloser 内处理，这里只补怪物/召唤物的缺口；
		//   travelling=false 是瞬移/被搬运（如飓风拖拽），不算主动移动，照常放行。
		if (rooted && travelling && this != Dungeon.hero) return;

		//快速转移（狂热信徒共有T3）：瞬移buff激活时，移动变瞬移
		if (travelling && this == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.tryBlinkTeleport(
						(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) this, pos, step )){
			return;
		}

		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksStep(this,step)) return;
		if (travelling && Dungeon.level.adjacent( step, pos ) && buff( Vertigo.class ) != null) {
			//精灵可能因场景重建/窗口误挂为 null（2026-11-22 卡死加固）：无精灵时只做逻辑位移
			if (sprite != null) sprite.interruptMotion();
			int newPos = pos + PathFinder.NEIGHBOURS8[Random.Int( 8 )];
			if (!(Dungeon.level.passable[newPos] || Dungeon.level.avoid[newPos])
					|| (properties().contains(Property.LARGE) && !Dungeon.level.openSpace[newPos])
					|| Actor.findChar( newPos ) != null)
				return;
			else {
				if (sprite != null) sprite.move(pos, newPos);
				step = newPos;
			}
		}

		if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) {
			Door.leave( pos );
		}

		if (travelling){
			previousPos = pos;
		} else {
			previousPos = -1;
		}
		pos = step;

		//宝可梦模式·警觉：移动时按概率显型 1 格内隐藏陷阱/埋藏物资
		if (travelling){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat.onMove( this );
		}

		//传奇天赋·当心蛋糕：任何单位踏入蛋糕格即将其吃掉（英雄/怪物/友方召唤物都覆盖）
		if (travelling && Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.CAKE_ALERT)){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.onCharStepOnCake( this, pos );
		}
		
		if (this != Dungeon.hero && sprite != null) {
			//惊天大变（观察者防守）：上帝视角下怪物走到视野外也不隐藏（sees() 非该模式恒 false）
			sprite.visible = Dungeon.level.heroFOV[pos]
					|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees(pos);
		}
		
		//传奇天赋：移动生钱（每移动1格 +1 金币）
		if (this == Dungeon.hero && travelling && Dungeon.hasLegendTalent(LegendTalent.MOVE_CASH)){
			Dungeon.gold++;
			com.shatteredpixel.shatteredpixeldungeon.Statistics.goldCollected++;
		}

		//传奇天赋：迅捷步伐（移动一格 +1 蓄能）
		if (this == Dungeon.hero && travelling){
			LegendTalentFuncs.onMove( Dungeon.hero );
		}

		if (travelling) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYinArena.onNonTeleportMove(this, previousPos, pos);
		}
		if (isAlive()) Dungeon.level.occupyCell(this);
	}
	
	public int distance( Char other ) {
		return Dungeon.level.distance( pos, other.pos );
	}

	public boolean[] modifyPassable( boolean[] passable){
		//do nothing by default, but some chars can pass over terrain that others can't
		return passable;
	}
	
	public void onMotionComplete() {
		//Does nothing by default
		//The main actor thread already accounts for motion,
		// so calling next() here isn't necessary (see Actor.process)
	}
	
	public void onAttackComplete() {
		next();
	}
	
	public void onOperateComplete() {
		next();
	}
	
	protected final HashSet<Class> resistances = new HashSet<>();
	
	@SuppressWarnings({"unchecked"})
	//returns percent effectiveness after resistances
	//TODO currently resistances reduce effectiveness by a static 50%, and do not stack.
	public float resist( Class effect ){
		HashSet<Class> resists = new HashSet<>(resistances);
		for (Property p : properties()){
			resists.addAll(p.resistances());
		}
		for (Buff b : buffs()){
			resists.addAll(b.resistances());
		}
		
		float result = 1f;
		for (Class c : resists){
			if (c.isAssignableFrom(effect)){
				result *= 0.5f;
			}
		}
		return result * RingOfElements.resist(this, effect)
				* com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.debuffDurationFactor( this, effect );
	}
	
	protected final HashSet<Class> immunities = new HashSet<>();
	
	@SuppressWarnings({"unchecked"})
	public boolean isImmune(Class effect ){
		HashSet<Class> immunes = new HashSet<>(immunities);
		for (Property p : properties()){
			immunes.addAll(p.immunities());
		}
		for (Buff b : buffs()){
			immunes.addAll(b.immunities());
		}
		if (glyphLevel(Brimstone.class) >= 0){
			immunes.add(Burning.class);
		}
		ChessKit immuneKit = ChessKit.of(this);
		if (immuneKit != null && immuneKit.isImmuneTo(effect)) {
			return true;
		}
		
		for (Class c : immunes){
			if (c.isAssignableFrom(effect)){
				return true;
			}
		}
		return false;
	}

	//similar to isImmune, but only factors in damage.
	//Is used in AI decision-making
	public boolean isInvulnerable( Class effect ){
		return buff(Challenge.SpectatorFreeze.class) != null || buff(Invulnerability.class) != null
				|| buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanHold.class) != null;
	}

	/**
	 * 是否完全不可被选中（点击其所在格不触发攻击/交互）。
	 * 默认读取可复用属性 {@link Property#UNSELECTABLE}（无该属性的单位恒为 false）；
	 * 时间领主镜像阶段的本体另行覆写为 true。
	 */
	public boolean isUntargetable(){
		return Char.hasProp(this, Property.UNSELECTABLE)
				|| buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin.TendernessSleep.class) != null
				|| buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYinArena.Suspended.class) != null
				//变怪物挑战·南极崩裂斩「跳出地图外」：英雄侧不可选取（挂 MobUntargetable 期间）
				|| buff( com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs.MobUntargetable.class ) != null;
	}

	/**
	 * 不可选取单位是否会「占死」自己所在格（点击该格完全无反应）。
	 * <p>
	 * 2026-12-10 C1：原实现对所有不可选取单位一律让整格点不动，结果无碰撞体积的不可选取单位
	 * （炸弹小人 / 飓风 / 自爆机甲等召唤物）一旦叠在楼梯、门或物品上，玩家既杀不死它、
	 * 也点不到底下的楼梯 → 直接卡关。现在只有「有碰撞体积」的不可选取单位（时间领主镜像本体、
	 * 遁地 / 空中阶段等）才占死格子；无碰撞体积的一律按空格放行（仍不触发攻击/交互）。
	 */
	public static boolean blocksCellInteraction( Char ch ){
		return ch != null && ch.isUntargetable() && !Char.hasProp(ch, Property.NO_COLLISION);
	}

	protected HashSet<Property> properties = new HashSet<>();

	public HashSet<Property> properties() {
		HashSet<Property> props = new HashSet<>(properties);
		//TODO any more of these and we should make it a property of the buff, like with resistances/immunities
		if (buff(ChampionEnemy.Giant.class) != null) {
			props.add(Property.LARGE);
		}
		return props;
	}

	public enum Property{
		BOSS ( new HashSet<Class>( Arrays.asList(Grim.class, GrimTrap.class, ScrollOfRetribution.class, ScrollOfPsionicBlast.class)),
				new HashSet<Class>( Arrays.asList(AllyBuff.class, Dread.class) )),
		MINIBOSS ( new HashSet<Class>(),
				new HashSet<Class>( Arrays.asList(AllyBuff.class, Dread.class) )),
		BOSS_MINION,
		UNDEAD,
		DEMONIC,
		INORGANIC ( new HashSet<Class>(),
				new HashSet<Class>( Arrays.asList(Bleeding.class, ToxicGas.class, Poison.class) )),
		FIERY ( new HashSet<Class>( Arrays.asList(WandOfFireblast.class, Elemental.FireElemental.class)),
				new HashSet<Class>( Arrays.asList(Burning.class, Blazing.class))),
		ICY ( new HashSet<Class>( Arrays.asList(WandOfFrost.class, Elemental.FrostElemental.class)),
				new HashSet<Class>( Arrays.asList(Frost.class, Chill.class))),
		ACIDIC ( new HashSet<Class>( Arrays.asList(Corrosion.class)),
				new HashSet<Class>( Arrays.asList(Ooze.class))),
		ELECTRIC ( new HashSet<Class>( Arrays.asList(WandOfLightning.class, Shocking.class, Potential.class,
										Electricity.class, ShockingDart.class, Elemental.ShockElemental.class,
										com.shatteredpixel.shatteredpixeldungeon.actors.mobform.PioneerElectricDamage.class )),
				new HashSet<Class>()),
		LARGE,
		//无碰撞体积：其他单位寻路时可穿过其所在格（用于初始房间事件NPC，避免生成在通道/门口时堵路）
		NO_COLLISION,
		//不可被选取：点击其所在格不触发任何操作/攻击（默认 isUntargetable() 读取本属性；供后续"不可选取"单位统一复用）
		UNSELECTABLE,
		IMMOVABLE ( new HashSet<Class>(),
				new HashSet<Class>( Arrays.asList(Vertigo.class) )),
		//A character that is functionally an interactable object or piece of scenery
		// (or a mimic that is effectively pretending to be one with the help of a mimic tooth)
		OBJECT,
		//A character that acts in an unchanging manner. immune to AI state debuffs or stuns/slows
		STATIC( new HashSet<Class>(),
				new HashSet<Class>( Arrays.asList(AllyBuff.class, Dread.class, Terror.class, Amok.class, Charm.class, Sleep.class,
									Paralysis.class, Frost.class, Chill.class, Slow.class, Speed.class) )),
		//建筑物单位（雪原冰块等）：只有血量、占格阻挡、不被任何 AI 索敌、不受任何状态。
		//详见 actors/mobs/BuildingUnit；本属性仅作语义标记与索敌过滤兜底（中立阵营本身已落空所有索敌分支）。
		//追加在枚举末尾，保证既有存档按名/按序序列化均不受影响。
		BUILDING;

		private HashSet<Class> resistances;
		private HashSet<Class> immunities;
		
		Property(){
			this(new HashSet<Class>(), new HashSet<Class>());
		}
		
		Property( HashSet<Class> resistances, HashSet<Class> immunities){
			this.resistances = resistances;
			this.immunities = immunities;
		}
		
		public HashSet<Class> resistances(){
			return new HashSet<>(resistances);
		}
		
		public HashSet<Class> immunities(){
			return new HashSet<>(immunities);
		}

	}

	public static boolean hasProp( Char ch, Property p){
		return (ch != null && ch.properties().contains(p));
	}
}

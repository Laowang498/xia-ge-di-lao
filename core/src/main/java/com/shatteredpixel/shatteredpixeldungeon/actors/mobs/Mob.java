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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessNewGear;
import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.ExpertMode;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwarmIntelTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.PowerOfMany;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Stasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Surprise;
import com.shatteredpixel.shatteredpixeldungeon.effects.Wound;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfWealth;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ExoticCrystals;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Lucky;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;

public abstract class Mob extends Char {

	{
		actPriority = MOB_PRIO;
		
		alignment = Alignment.ENEMY;
	}

	public AiState SLEEPING     = new Sleeping();
	public AiState HUNTING		= new Hunting();
	public AiState INVESTIGATING= new Investigating();
	public AiState WANDERING	= new Wandering();
	public AiState FLEEING		= new Fleeing();
	public AiState PASSIVE		= new Passive();
	public AiState state = SLEEPING;
	/** 防止同一死亡流程因多重回调重复触发亡语。 */
	private transient boolean deathEffectTriggered = false;
	
	public Class<? extends CharSprite> spriteClass;

	// ==================== 宝可梦模式：野怪携带的属性/特性 ====================
	public int pokeElement = -1;
	public int pokeTrait1 = -1;
	public int pokeTrait2 = -1;
	public boolean pokeProfiled = false;

	//性格 / 等级 / 专注叠层
	public int pokeNature = -1;
	public int pokeLevel = 1;
	public int pokeBaseHt = 0;
	public int pokeFocusStacks = 0;
	/** 3 级二选一分支（0/1），-1 = 该物种无分支。 */
	public int pokeVariant = -1;
	/** 被动技能 ID（PASSIVE_*），-1 = 无。 */
	public int pokePassive = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.PASSIVE_NONE;
	/** 永冻深冰剩余冷却（回合）。 */
	public int pokePermafrostCd = 0;
	/** 护盾转移剩余冷却（3 级被动，回合）。 */
	public int pokeShieldTransferCd = 0;

	//野怪蓝量与技能（捕获后由 PetData 接管；这里只服务野生怪物）
	public int pokeSkill1 = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
	public int pokeSkill2 = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
	public int pokeSkill3 = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
	public int pokeSkillCd1 = 0;
	public int pokeSkillCd2 = 0;
	public int pokeSkillCd3 = 0;
	public int pokeMana = 10;
	public int pokeManaMax = 20;
	public int pokeManaTick = 0;
	public int pokeReadySkill = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
	public boolean pokeGuaranteedHit = false;
	public boolean pokePierceReady = false;
	/** 当前施法动画对应的技能槽（Buff 类技能结束时设冷却）。 */
	public int pendingPokeSlot = 0;

	public boolean hasPokeTrait( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait t ){
		return pokeTrait1 == t.ordinal() || pokeTrait2 == t.ordinal();
	}

	/**
	 * 孢子特性：不受毒雾（含自身散发的）影响。
	 * 走 isImmune 而不是 attachTo，是因为毒雾是 Blob 的每回合直接伤害，不经过 Buff 挂载。
	 */
	@Override
	public boolean isImmune( Class effect ){
		if (effect != null
				&& hasPokeTrait( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.SPORE )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class.isAssignableFrom( effect )){
			return true;
		}
		return super.isImmune( effect );
	}

	/**
	 * 懒生成野怪宝可梦档案：属性 + 特性（普通 1 条，精英 1~2 条）。
	 * 只在宝可梦模式生效；生成后随 Mob 存档持久化，捕获时直接沿用。
	 */
	public void ensurePokeProfile(){
		if (pokeProfiled){
			//旧档补性格/等级字段
			if (pokeNature < 0 && alignment == Alignment.ENEMY){
				pokeNature = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature
						.roll().ordinal();
			}
			if (pokeLevel <= 0) pokeLevel = 1;
			if (pokeBaseHt <= 0) pokeBaseHt = Math.max( 1, HT );
			//豺狼巡查：必定金属性（旧档同样纠正）
			if (getClass().getSimpleName().equalsIgnoreCase( "Gnoll" )){
				pokeElement = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.METAL.ordinal();
			}
			return;
		}
		pokeProfiled = true;

		if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			pokeElement = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.NORMAL.ordinal();
			pokeTrait1 = -1;
			pokeTrait2 = -1;
			return;
		}

		//只给敌对怪物生成档案；NPC/场景物/中立单位不参与
		if (alignment != Alignment.ENEMY
				|| properties().contains( Char.Property.OBJECT )
				|| properties().contains( Char.Property.STATIC )
				|| properties().contains( Char.Property.IMMOVABLE )
				|| properties().contains( Char.Property.UNSELECTABLE )){
			pokeElement = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.NORMAL.ordinal();
			pokeTrait1 = -1;
			pokeTrait2 = -1;
			return;
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement elem =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.roll();
		//豺狼巡查：必定金属性
		if (getClass().getSimpleName().equalsIgnoreCase( "Gnoll" )){
			elem = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.METAL;
		}
		pokeElement = elem.ordinal();
		boolean elite = properties().contains( Char.Property.MINIBOSS )
				|| buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy.class ) != null;
		int[] tr = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.roll(
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace.of( this ), elem, elite );
		pokeTrait1 = tr[0];
		pokeTrait2 = tr[1];

		//性格
		pokeNature = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature
				.roll().ordinal();

		//等级：非 BOSS / 次级 BOSS / 事件怪才成长
		pokeBaseHt = Math.max( 1, HT );
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel.eligible( this )){
			pokeLevel = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel
					.rollForMob( this );
			HT = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel
					.hpAtLevel( pokeBaseHt, pokeLevel );
			HP = HT;
		} else {
			pokeLevel = 1;
		}

		//3 级二选一分支：生成时定好，等级不足 3 时先存着
		String cls = getClass().getSimpleName();
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.needsVariant( cls )){
			pokeVariant = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.rollVariant();
		} else {
			pokeVariant = -1;
		}

		//技能 / 被动 / 蓝量：与捕获后的宠物共用同一张表
		int[] skills = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
				.skillsFor( cls, pokeVariant, pokeLevel );
		pokeSkill1 = skills[0];
		pokeSkill2 = skills[1];
		pokeSkill3 = skills.length > 2 ? skills[2]
				: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
		pokePassive = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
				.passiveFor( cls, pokeVariant, pokeLevel );
		pokeMana = 10;
		pokeManaMax = 20;
		pokeManaTick = 0;
		pokeSkillCd1 = 0;
		pokeSkillCd2 = 0;
		pokeSkillCd3 = 0;
		pokeReadySkill = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;

		//大力士：最大生命恒定 +15%（至少 +8）
		if (hasPokeTrait( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.STRONG )){
			int bonus = Math.max( 8, Math.round( HT * 0.15f ) );
			int oldHT = HT;
			HT += bonus;
			//生成时满血的怪保持满血；已受伤的怪只提高上限，不额外回血
			if (HP >= oldHT) HP = HT;
		}

		//每回合特性计时器（蓄水/蓄能/闪火/孢子/恐吓）
		//注意：不在这里 attach Buff —— ensurePokeProfile 可能由 speed() 在 Actor 排队时调用，
		//此时向 Actor 队列添加 Buff 有并发风险；由 GameScene.addMobSprite/战斗钩子调用 ensureWildTraitTicker。
	}

	/** 确保野怪特性计时器已挂载（只在宝可梦模式、野怪、且尚未挂载时执行）。 */
	public void ensureWildTraitTicker(){
		if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return;
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) return;
		if (alignment != Alignment.ENEMY) return;
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildTraitBuff.class ) != null) return;
		if (!pokeProfiled) ensurePokeProfile();
		if (pokeTrait1 < 0 && pokeTrait2 < 0) return;
		Buff.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildTraitBuff.class );
	}

	// ==================== 野怪技能 / 蓝量 ====================

	public int pokeSkillAt( int slot ){
		if (slot == 0) return pokeSkill1;
		if (slot == 1) return pokeSkill2;
		if (slot == 2) return pokeSkill3;
		return com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
	}

	public int pokeSkillCdAt( int slot ){
		if (slot == 0) return pokeSkillCd1;
		if (slot == 1) return pokeSkillCd2;
		if (slot == 2) return pokeSkillCd3;
		return 0;
	}

	public void pokeSetCd( int slot, int cd ){
		if (slot == 0) pokeSkillCd1 = Math.max( 0, cd );
		else if (slot == 1) pokeSkillCd2 = Math.max( 0, cd );
		else if (slot == 2) pokeSkillCd3 = Math.max( 0, cd );
	}

	/** 野怪没有宠物等级，用生命值折算一个等价等级（捕获后会换成真实等级）。 */
	public int pokeLevel(){
		return Math.max( 1, HT / 8 );
	}

	public boolean consumePokeGuaranteedHit(){
		boolean b = pokeGuaranteedHit;
		pokeGuaranteedHit = false;
		return b;
	}

	/**
	 * 野怪自动释放技能：冷却好、蓝够、有敌人时使用。
	 * 强化类立即进入“下一次攻击”状态；瞬发类等施法动画结束后生效。
	 */
	public boolean tryCastPokeSkill( int slot ){
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) return false;
		int id = pokeSkillAt( slot );
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE) return false;
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_FLY_SPEED
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.class ) != null) return false;
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_FROST_FIELD
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff.class ) != null) return false;
		if (pokeReadySkill != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE || pokePierceReady) return false;
		if (pokeSkillCdAt( slot ) > 0) return false;

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef def =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.of( id );
		int cost = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.manaCost( this, def.manaCost );
		if (pokeMana < cost) return false;

		Char target = enemyTarget();
		if (target == null || !target.isAlive()) return false;
		//有范围设定的技能：必须等敌人进入范围才释放
		if (def.range > 0 && Dungeon.level.distance( pos, target.pos ) > def.range) return false;
		//盾系/状态类前置条件（无盾不能盾击、无缺口不能重构等）
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
				.canCast( this, id, Math.max( 1, pokeLevel ) )) return false;

		pokeMana -= cost;
		if (!def.cooldownAfter){
			pokeSetCd( slot, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
					.skillCooldown( this, def.cooldown ) );
		}
		pendingPokeSlot = slot;

		if (def.instant){
			final int skillId = id;
			com.shatteredpixel.shatteredpixeldungeon.effects.PetSkillCastFx.play( this, id,
					new com.watabou.utils.Callback(){
						@Override
						public void call(){
							applyInstantPokeSkill( skillId );
						}
					} );
		} else {
			preparePokeSkill( id, target );
			com.shatteredpixel.shatteredpixeldungeon.effects.PetSkillCastFx.play( this, id, null );
		}
		return true;
	}

	private void preparePokeSkill( int id, Char target ){
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SPEAR_PIERCE){
			int dist = Dungeon.level == null ? 0 : Dungeon.level.distance( pos, target.pos );
			if (dist > 2 && this instanceof SnowSpearGoblin){
				((SnowSpearGoblin)this).replenishSpear();
				return;
			}
			pokePierceReady = true;
			return;
		}
		pokeReadySkill = id;
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_BITE
				|| id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_STRONG_BITE){
			pokeGuaranteedHit = true;
		}
	}

	private void applyInstantPokeSkill( int id ){
		if (!isAlive()) return;
		int lvl = Math.max( 1, pokeLevel );
		if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SHELL_DEFENSE){
			int armor = Random.NormalIntRange( 1, 2 ) + pokeLevel();
			Buff.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin.class ).set( armor, 3 );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SNOW_HARDEN){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.HardenArmor
					.apply( this, 2 + pokeLevel(), 3 );
			if (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length() && Dungeon.level.water[pos]){
				int shield = 2 + Math.round( pokeLevel() * 0.7f );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TimedBarrier
						.apply( this, shield, 2 );
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_DISTURB){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects.disturb( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_FLY_SPEED){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.apply( this, pendingPokeSlot );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SLAM){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.slam( this, Math.max( 1, pokeLevel ) );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SLIME_CHARGE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.charge( this, Math.max( 1, pokeLevel ) );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_FROST_FIELD){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff
					.apply( this, Math.max( 1, pokeLevel ), pendingPokeSlot );
			if (pokePassive == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.PASSIVE_FROST_ARMOR){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.HardenArmor
						.apply( this, 3, 3 );
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SWIFT_STEP){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff.apply( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_METAL_STRIKE){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff.metalStrike( this, lvl );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SHIELD_REBUILD){
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.hasUsableShield( this )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff sb =
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
								.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff.class );
				sb.setValue( 12 );
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SHIELD_BURN){
			int cost = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.shieldBurnCost( lvl );
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff
					.totalShielding( this ) >= cost){
				int consumed = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
						.consumeShield( this, cost );
				if (consumed > 0){
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
							.shieldBurn( this, consumed );
				}
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_FLURRY){
			Char target = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.nearestEnemy( this, 1 );
			if (target != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
						.flurry( this, target );
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SHIELD_BASH){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.hasUsableShield( this )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBashStanceBuff.apply( this );
			}
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_VIGOR){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.vigor( this, pendingPokeSlot );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_MIND_DISRUPT){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.mindDisrupt( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_WEAR_ARMOR){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.wearArmor( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_MUD_SPIT){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.mudSpit( this, lvl );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_EARTH_STRIKE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.earthStrike( this, lvl );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_GIANT_SLAM){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.giantSlam( this, lvl, -1, pendingPokeSlot );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_RAT_KING_RALLY){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.ratKingRally( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_RAT_REINFORCE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.ratReinforce( this, pendingPokeSlot );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_BONE_DUST){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.boneDust( this, lvl );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_SEDUCTIVE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.seductive( this );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_CHAIN_PULL){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.chainPull( this, -1 );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_CHAIN_LINK){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.chainLink( this, -1, lvl, pendingPokeSlot );
		} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_GOLD_STRIKE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.goldStrike( this, lvl );
		}
	}

	/** 穿刺：目标正后方一格（沿攻击方向）的敌人。 */
	protected Char pokeBehind( Char enemy ){
		if (enemy == null || Dungeon.level == null) return null;
		int w = Dungeon.level.width();
		int ax = pos % w, ay = pos / w;
		int ex = enemy.pos % w, ey = enemy.pos / w;
		int dx = Integer.compare( ex, ax );
		int dy = Integer.compare( ey, ay );
		if (dx == 0 && dy == 0) return null;
		int behind = enemy.pos + dx + dy * w;
		if (behind < 0 || behind >= Dungeon.level.length()) return null;
		if (!Dungeon.level.passable[behind]) return null;
		Char ch = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( behind );
		if (ch == null || ch == this || !ch.isAlive()) return null;
		if (ch.alignment == alignment) return null;
		return ch;
	}

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ){
		if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) && enemy != null){
			if (pokeReadySkill == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_DOUBLE_CLAW){
				pokeReadySkill = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
				boolean anyHit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
				if (enemy.isAlive()){
					float prev = attackProcScale;
					attackProcScale = 0.5f;
					try {
						if (super.attack( enemy, dmgMulti * 0.5f, dmgBonus, accMulti )) anyHit = true;
					} finally {
						attackProcScale = prev;
					}
				}
				return anyHit;
			}
			if (pokePierceReady){
				pokePierceReady = false;
				//先取身后目标：首击可能击杀并移出关卡，之后再按 pos 计算会取错格
				Char behind = pokeBehind( enemy );
				boolean anyHit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
				if (behind != null && behind.isAlive()){
					if (super.attack( behind, dmgMulti, dmgBonus, accMulti )) anyHit = true;
				}
				return anyHit;
			}
		}
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	@Override
	public int attackProc( Char enemy, int damage ){
		if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)
				&& pokeReadySkill != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE){
			int id = pokeReadySkill;
			pokeReadySkill = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;

			if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_CHARGE){
				//冲撞：基础攻击照常，额外 50% 段吃技能增幅/技能抗性
				int extra = Math.round( damage * 0.5f );
				damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.skillDamage( this, enemy, extra );
			} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_VENOM){
				damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.skillDamage( this, enemy, 4 );
			} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_HARDEN){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.HardenArmor.apply( this, 5, 2 );
			} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_BITE){
				int bonus = 1 + Math.round( pokeLevel() * 0.45f );
				damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.10f){
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed bleed =
							Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed.class );
					bleed.scaleDuration( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
							.debuffDurationFactor( enemy,
									com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed.class ) );
				}
			} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_STRONG_BITE){
				int bonus = 1 + Math.round( pokeLevel() * 0.7f );
				damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.50f){
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed bleed =
							Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed.class );
					bleed.scaleDuration( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
							.debuffDurationFactor( enemy,
									com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetBleed.class ) );
				}
			} else if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_POISON_INJECT){
				int base = Random.NormalIntRange( 1, 3 );
				float mul = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement
						.skillDamageMultiplier(
								com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.POISON,
								com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.ofChar( enemy ) );
				int bonus = Math.max( 1, Math.round( base * mul ) );
				damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
						.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.5f){
					Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class )
							.set( 2f * com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
									.debuffDurationFactor( enemy,
											com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class ) );
				}
			}
		}
		int result = super.attackProc( enemy, damage );
		if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
			//重金打击 / 燃盾打击：命中时结算 3 回合内的一次性附伤
			result = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
					.proc( this, enemy, result );
			//迅捷步伐：命中回血
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff.onHit( this );
		}
		//大力士职业加成：红方坦克单位每次攻击命中额外造成自身最大生命值 2% 的物理伤害
		result += com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.strongmanTankBonusDamage( this );
		return result;
	}
	
	protected int target = -1;
	
	public int defenseSkill = 0;

	/**
	 * 怪物自身魔法抗性（每次受魔法伤害区间掷点）。
	 * 默认 0；由特殊怪物覆写（如死亡洞窟·开拓者的适应性装甲）。
	 */
	public int magicResistRoll() {
		return 0;
	}

	//==================== 隐藏设定：强敌随玩家装备成长（2026-10-27）====================
	//玩家进入 BOSS/次级BOSS 所在楼层时，按当时装备的强化等级一次性结算并固化（之后换装备不重算）。
	/** 攻击加成区间：每级武器 +1 最小 / +4 最大 */
	public int bossScaleDmgMin = 0;
	public int bossScaleDmgMax = 0;
	/** 防御加成上限：下限固定 +0，上限每级武器 +2 */
	public int bossScaleDrMax = 0;
	/** 是否已结算（每只只算一次；随存档保存） */
	public boolean bossScaled = false;

	//==================== 高手专项：五区怪物异层首次发现玩家失明（2026-10-30）====================
	/** 是否已触发过一次失明（每只怪终身一次；随存档保存，防止读档后重复失明）。 */
	public boolean expertRegionFiveBlindApplied = false;

	//==================== 12挑战「黑暗降临」（2026-11-01）====================
	/**
	 * 黑暗成长阶数：刷出时按本层 darkTurns 结算并固化（0 = 普通怪或刚触发）。
	 * 生命上限在刷出时一次性乘算；攻击/防御/魔法减免的倍率在 Char 的结算点读取本字段。
	 * 随存档保存 ⇒ 读档后同样生效、且不会重复叠加生命。
	 */
	public int darkStage = 0;

	//==================== 新手楼层属性调整（2026-11-05）====================
	/**
	 * 新手玩家前 3 局主线楼层（1~5 / 6~9 / 11~14）的怪物属性削减参数：
	 * 首次入库（onAdd）时由 NewbieFloorAdjust.applyOnFirstAdd 一次性写入并随存档持久化。
	 * 命中值在 Char.hitRoll 统一减 newbieAccOffset；伤害在 Char.attack 与次级BOSS 直接伤害点
	 * 经 NewbieFloorAdjust.adjustDamage（dmg × newbieDmgMul - newbieDmgFlat，保底 1）。
	 * 默认 0 / 1f / 0 = 无调整（老手玩家与其他模式恒为默认值）。
	 */
	public int newbieAccOffset = 0;
	public float newbieDmgMul = 1f;
	public int newbieDmgFlat = 0;

	/**
	 * 隐藏设定：按玩家当前装备的强化等级，为本层 BOSS/次级BOSS 结算一次成长。
	 * - 武器每级：最小攻击 +1、最大攻击 +4、防御上限 +2（下限 +0）
	 * - 护甲每级：最大生命 +20
	 * 只在关卡生成（玩家进入该层）时调用；bossScaled 保证同层重进/读档不叠加。
	 */
	public static void applyBossEquipmentScaling( java.util.Collection<Mob> mobs ) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null || mobs == null) return;
		int wep = hero.belongings.weapon() == null ? 0 : Math.max(0, hero.belongings.weapon().buffedLvl());
		int arm = hero.belongings.armor() == null ? 0 : Math.max(0, hero.belongings.armor().buffedLvl());
		if (wep <= 0 && arm <= 0) return;
		for (Mob m : mobs) {
			if (m == null || m.bossScaled || m.chessUnit != null) continue;
			if (!Char.hasProp(m, Char.Property.BOSS) && !Char.hasProp(m, Char.Property.MINIBOSS)) continue;
			m.bossScaled = true;
			if (wep > 0) {
				m.bossScaleDmgMin = wep;
				m.bossScaleDmgMax = wep * 4;
				m.bossScaleDrMax = wep * 2;
			}
			if (arm > 0) {
				m.HT += arm * 20;
				m.HP += arm * 20;
			}
		}
	}
	
	public int EXP = 1;
	public int maxLvl = Hero.MAX_LEVEL-1;

	//==================== 观察者防守·玩家驻守指令（正常游玩恒为默认值，零影响）====================
	//volatile：渲染线程（点击下令）写，actor 线程（act）读，必须跨线程可见。
	/** 是否玩家用放怪道具放下的怪。只有它为 true 的怪才可被观察者选中/指挥。 */
	public volatile boolean playerPlaced = false;
	/** 驻守格：-1 = 未驻守。>=0 时游荡目标固定为此格（不自由游荡；仍会追敌，丢失敌人后走回）。 */
	public volatile int garrisonCell = -1;
	/** 观察者"选中冻结"：true 时本回合完全不行动（不移动/不攻击/不用技能）。 */
	public volatile boolean spectatorFrozen = false;

	//==================== 绝命精英·「史诗级加强」标记（2026-11-06 玩家口径）====================
	/** 本只怪是否吃了绝命精英的史诗级加强（2026-11-08 起：图鉴稀有怪都吃，不再限于坑位替换生成的）。 */
	public boolean eliteBoosted = false;
	/** 绝命精英给的最大防御加成（1~6，按楼层阶段；0 = 无）。 */
	public int eliteDefenseBonus = 0;

	/** 绝命精英：置标记并结算加强数值（幂等）。 */
	public void applyEliteBoost(){
		if (chessUnit != null
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()) {
			return;
		}
		if (eliteBoosted) return;
		eliteBoosted = true;
		//2026-11-08 玩家口径：绝命精英中所有图鉴稀有怪基础生命翻倍 + 最大防御 +1~6（按阶段）
		if (Dungeon.isChallenged( Challenges.ELITE_CHALLENGE )
				&& com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.RARE.entities().contains( getClass() )){
			HT *= 2;
			HP *= 2;
			int stage = Math.max( 1, Math.min( 6, (Dungeon.depth - 1) / 5 + 1 ) );
			eliteDefenseBonus = stage;
		}
		onEliteBoost();
	}

	/** 史诗级加强的具体数值追加（子类覆写；默认无）。 */
	protected void onEliteBoost(){}

	//==================== 地牢之弈（9×9 自动战斗，正常游玩恒为 0）====================
	/** 棋局阵营：0=不属于棋局；1=玩家单位；2=敌方单位。 */
	public int chessSide = 0;
	/** 部署时的初始格：-1 = 未记录。波间修整时玩家存活单位回到此格并回满血。
	 *  运行期字段，不入存档（本模式不支持中途续档）。 */
	public int chessHomeCell = -1;

	//==================== 赌徒房决斗（真怪本体） ====================
	/** 决斗命中/闪避统一值：抹平双方命中闪避差异；其余属性一律用真怪原值（不做镜像）。 */
	public static final int DUEL_ACC = 30;
	public static final int DUEL_EVA = 15;

	/** 决斗阵营：-1=非决斗者；0=蓝方；1=红方。 */
	public int duelTeam = -1;
	/** 是否已开打（下注后由赌徒商人置 true）；未开打时决斗者原地待机。 */
	public boolean dueling = false;

	//==================== 地牢对弈事件（ChessEventLevel）棋子元数据 ====================
	/** 棋子数据；普通怪为 null。真实怪物本体参战时靠它保留棋子数值/阵营/星级。 */
	public ChessUnit chessUnit;
	/** 商店展示态：半透明、不参战。 */
	public boolean chessShopDisplay = false;
	/** 对应的商店槽位（非展示怪为 -1）。 */
	public int chessShopSlot = -1;
	/** 开场演出的展示怪：不参与对弈索敌/阵营判定。 */
	public boolean chessIntro = false;
	/** 由棋子特性生成的召唤/分裂体：只在本场有效，波末清除。 */
	public boolean chessSummon = false;
	/** 棋局 BOSS：不参与商店转换、不吃词条/精英增幅。 */
	public boolean chessBoss = false;
	/** 跳过棋子的词条/精英增幅（棋局 BOSS 与剧情召唤单位用）。 */
	public boolean chessNoAffix = false;
	/** 是否已结算过棋子词条/精英增幅（商店↔战斗形态切换时不重复增幅）。 */
	public boolean chessAffixApplied = false;
	/**
	 * 棋子本回合的动作已经预扣时间、正在等待动画回调。
	 * 远程怪（萨满/术士/元素/DM-200 等）的 doAttack 在可见时只启动弹道动画并返回 false，
	 * 不先 spend；对弈战斗时钟每帧推进时会把它反复选中 → 同一帧连发无数飞弹。
	 * 这里在返回 false 且 time 未推进时先补扣一个攻击间隔，并把动画回调里的那次 spend 吃掉。
	 */
	private volatile boolean chessPreSpentAction = false;
	/** 棋子头顶星级标签（2 星起）。 */
	public com.shatteredpixel.shatteredpixeldungeon.ui.ChessStarIndicator chessStar;

	/** 本次伤害允许友军伤害（BOOM 僵尸亡语等），绕过决斗同队拦截。 */
	public boolean chessIgnoreTeamDamage = false;

	/** 把越界坐标的单位迁回最近的合法空格（优先可通行、非实心、无人占用）。 */
	private void repairInvalidPosition() {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w;
		if (cx < 0) cx += w;
		int cy = pos / w;
		cx = Math.max(0, Math.min(w - 1, cx));
		cy = Math.max(0, Math.min(h - 1, cy));

		int found = -1;
		int maxR = Math.max(w, h);
		for (int r = 0; r <= maxR && found < 0; r++) {
			for (int dy = -r; dy <= r && found < 0; dy++) {
				for (int dx = -r; dx <= r && found < 0; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
					int x = cx + dx;
					int y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= h) continue;
					int cell = x + y * w;
					if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
							&& Actor.findChar(cell) == null) {
						found = cell;
					}
				}
			}
		}
		if (found < 0) found = cx + cy * w;

		com.watabou.utils.DeviceCompat.log("MobRepair",
				"invalid pos " + pos + " -> " + found + " (" + getClass().getSimpleName() + ")");
		pos = found;
		if (sprite != null) sprite.place(pos);
	}

	/**
	 * 把一只原版怪物改造成对弈棋子：生命/攻击取自 {@link ChessUnit}，
	 * AI、寻路、远程弹道与特性（分裂/闪电链/拖拽等）保持原版。
	 */
	public void makeChessUnit( ChessUnit unit ) {
		this.chessUnit = unit;
		if (unit == null) return;
		HT = Math.max( 1, unit.maxHp );
		HP = Math.max( 1, unit.hp );
		EXP = 0;
		loot = null;
		lootChance = 0f;
		alignment = unit.side == ChessUnit.SIDE_RED ? Alignment.ALLY : Alignment.ENEMY;
		duelTeam = unit.side == ChessUnit.SIDE_RED ? 0 : 1;
		spriteClass = ChessUnit.spriteClass( unit );
	}

	/** 已部署棋子的头顶星级图标。 */
	public void ensureChessStar() {
		if (chessUnit == null || chessShopDisplay || chessIntro || (chessSummon && !chessBoss)) return;
		if (chessStar != null && chessStar.parent != null) return;
		//UI 组件必须在渲染线程创建：波末 resetAllies 会在 actor 线程调用本方法，
		//直接 new（内部会测量文本/创建精灵）会触发"Text measured from the actor thread"。
		com.watabou.noosa.Game.runOnRenderThread(() -> {
			if (!isAlive() || chessUnit == null || chessShopDisplay || chessIntro
					|| (chessSummon && !chessBoss)) return;
			if (chessStar == null || chessStar.parent == null) {
				chessStar = new com.shatteredpixel.shatteredpixeldungeon.ui.ChessStarIndicator( this );
			}
		});
	}

	/** 棋子入场错峰：避免同一波所有远程单位在同一帧同时开火（真实秒数，仅棋子生效）。 */
	public void staggerChessAction( float maxDelay ) {
		if (chessUnit == null || maxDelay <= 0f) return;
		postpone( Random.Float( maxDelay ) );
	}

	@Override
	protected void spend( float time ) {
		//预扣过本回合动作时，吃掉动画回调里的那次 spend，避免一回合扣两倍时间
		if (chessPreSpentAction) {
			chessPreSpentAction = false;
			return;
		}
		super.spend( time );
	}

	/** 是否为决斗者。 */
	public boolean isDuelist(){ return duelTeam >= 0; }

	/** 死亡笔记封锁棋子主动技，不添加可驱散的沉默状态，不影响普通攻击和装备。 */
	public final boolean chessSkillsSealed() {
		return chessUnit != null && dueling && !chessShopDisplay && !chessSummon
				&& DungeonChessEventController.standalone()
				&& chessUnit.kit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.DEATH_NOTE);
	}

	/** 仅由装备开战钩子调用。具体单位只推进已有技能计时器，不推进移动、状态或攻击动作。 */
	public void advanceChessOpening(int turns) {
	}

	/** 仅在技能已释放、赋下一次冷却时调用；读档与首发不经过这里。 */
	protected final int chessRepeatCooldown(int turns) {
		return chessUnit == null || chessSummon || chessShopDisplay || !dueling ? turns
				: ChessKit.repeatCooldown(chessUnit, turns);
	}

	/** Only actual casts, never preview, ordinary attacks, or aborted preparations. */
	protected final boolean chessActiveBlocked() {
		return chessSkillsSealed() || (chessUnit != null && dueling && !chessShopDisplay
				&& DungeonChessEventController.standalone()
				&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class) != null);
	}

	protected final int chessCastCooldown(int turns) {
		return com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, turns);
	}

	public int chessRolledCooldown;
	public transient ChessNewGear.Hit chessPacket, chessImpact;
	/** 暗杀之刃击杀获得隐身时，避免 Mob.doAttack/onAttackComplete 在 attack() 返回后立刻破隐。 */
	public transient boolean chessKeepInvisAfterAttack;

	/** 仅限制更换索敌，不改变范围伤害、命中或刺客已被锁定时的可攻击性。 */
	public boolean chessLockBlocks( Char candidate ) {
		if (chessUnit == null || !dueling || enemy == null || enemy == candidate
				|| !(candidate instanceof Mob) || ((Mob) candidate).chessUnit == null
				|| ((Mob) candidate).chessUnit.role() != ChessUnit.Role.ASSASSIN
				|| !DungeonChessEventController.standalone() || Dungeon.level == null
				|| !isChessOpponent(enemy)) return false;
		Mob previous = (Mob) enemy;
		return !previous.chessIntro && !isChessBenchUnit(previous) && Dungeon.level.mobs.contains(previous)
				&& previous.invisible <= 0 && !previous.chessInvulnerable()
				&& (!previous.chessStealthVeiled() || Dungeon.level.distance(pos, previous.pos) <= 1);
	}

	/** 决斗中：返回最近的对方阵营决斗者（含其召唤/分裂出的单位）。 */
	public Mob duelOpponent(){
		if (Dungeon.level == null) return null;
		Mob forced = ChessKit.forcedTarget(this);
		if (forced != null) return forced;
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		//2026-12-09：目标无敌时自动更换攻击目标；场上只剩无敌目标时才允许攻击无敌目标
		Mob fallback = null;
		int fallbackDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs){
			if (m == this || m.duelTeam < 0 || m.duelTeam == duelTeam || !m.isAlive()) continue;
			//备战席单位不参战，不作为决斗目标（仅地牢对弈关卡内生效）
			if (isChessBenchUnit(m)) continue;
			if (chessUnit != null && (!isChessOpponent(m) || chessLockBlocks(m))) continue;
			//隐身单位（暗杀之刃 / 灵魂披风等）不被敌方索敌
			if (m.invisible > 0) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			//2026-12-10 刺客隐匿：1 格以外的敌人无法将隐匿中的单位作为索敌目标（1 格内不受影响）
			if (d > 1 && m.chessStealthVeiled()) continue;
			if (m.chessInvulnerable()){
				if (d < fallbackDist){ fallbackDist = d; fallback = m; }
				continue;
			}
			if (d < bestDist){ bestDist = d; best = m; }
		}
		return best != null ? best : fallback;
	}

	/** 棋局：该单位当前是否无敌（无敌单位不作为索敌目标）。默认否，棋局 BOSS 可覆写。 */
	public boolean chessInvulnerable(){
		return chessUnit != null && dueling && ChessKit.starNightProtected(this);
	}

	/** 棋局：刺客隐匿中——1 格以外的敌人不能将其作为索敌目标（普攻与技能目标列表共用该口径）。默认否。 */
	public boolean chessStealthVeiled(){
		return buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.AssassinVeil.class ) != null;
	}

	/** 决斗者默认免掉落/免经验（真怪本体参与决斗时调用）。 */
	public void clearDuelRewards(){
		loot = null;
		lootChance = 0f;
		EXP = 0;
	}

	/**
	 * 决斗伤害隔离：决斗者只能与"对方阵营的决斗者"互相造成伤害；
	 * 对非决斗者（玩家/其他单位/陷阱/环境）一律无伤——双向生效，玩家绝不会被误伤。
	 */
	public static boolean duelDamageBlocked( Char victim, Object src ){
		// 友军伤害豁免（BOOM 僵尸亡语等）
		if (victim instanceof Mob && ((Mob) victim).chessIgnoreTeamDamage) return false;
		if (src instanceof ChessKit.ChessDamage) {
			return !(victim instanceof Mob) || ((Mob) victim).chessUnit == null || !((Mob) victim).dueling
					|| ((Mob) victim).duelTeam == ((ChessKit.ChessDamage) src).side;
		}
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.MageOpeningMissile) {
			return !(victim instanceof Mob) || ((Mob) victim).chessUnit == null || !((Mob) victim).dueling
					|| ((Mob) victim).chessUnit.side != ChessUnit.SIDE_BLUE;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink.allowsTransfer( victim, src )) {
			return false;
		}
		int vt = (victim instanceof Mob) ? ((Mob) victim).duelTeam : -1;
		int st = (src    instanceof Mob) ? ((Mob) src).duelTeam    : -1;
		if (victim instanceof Mob && src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze) {
			Mob mob = (Mob) victim;
			int sourceSide = ((com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze) src).chessSourceSide;
			if (sourceSide >= 0 && mob.chessUnit != null && mob.dueling) return sourceSide == mob.chessUnit.side;
		}
		if (vt >= 0 && ((Mob) victim).chessUnit != null && ((Mob) victim).dueling
				&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
				&& (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning
				|| (((Mob) victim).chessUnit.kind == ChessUnit.KIND_FETID_RAT
					&& (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas))
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField
				|| (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
						&& (src instanceof com.shatteredpixel.shatteredpixeldungeon.ChessAcidBlast.RedWandGas
						|| src instanceof com.shatteredpixel.shatteredpixeldungeon.ChessAcidBlast.BlueWandGas
						|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion) src).fromChessWand())))
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas)) {
			return false;
		}

		//（2026-10-20 修）远程怪普遍以"特效对象"为伤害源（new LightBeam()/new AcidSpit()/new DarkBolt()…），
		//此时 src 不是 Mob，st 恒为 -1，会把"决斗者打决斗者"误判成"外界伤害"而拦掉。
		//改用受击方记录的"本次命中判定攻击者"补出阵营归属；非 Mob 攻击者（英雄/物品/环境）仍保持 st = -1。
		if (st < 0 && victim != null && victim.lastHitAttacker instanceof Mob){
			st = ((Mob) victim.lastHitAttacker).duelTeam;
		}

		if (vt < 0 && st < 0) return false;               //与决斗无关：正常结算
		if (vt >= 0 && st >= 0 && vt != st) return false; //双方决斗者且互为对方：正常结算
		return true;                                      //其余情况：拦截
	}

	/**
	 * 钥匙房伤害隔离（2026-11-19 玩家设定）：英雄位于"门未打开"的钥匙房内时，
	 * 无法对房外的怪物造成伤害。归属判定与宝可梦模式口径一致：英雄本体、英雄物品，
	 * 或受击方记录的本次命中判定攻击者为英雄（覆盖以特效对象为伤害源的远程/技能）。
	 */
	public static boolean lockedRoomDamageBlocked( Char victim, Object src ){
		if (Dungeon.hero == null || Dungeon.level == null) return false;
		if (!(victim instanceof Mob) || victim.alignment != Alignment.ENEMY) return false;
		if (!Dungeon.level.isInUnopenedLockedRoom( Dungeon.hero.pos )) return false;
		if (Dungeon.level.isInSameUnopenedLockedRoom( Dungeon.hero.pos, victim.pos )) return false;
		return src == Dungeon.hero
				|| src instanceof Item
				|| victim.lastHitAttacker == Dungeon.hero;
	}
	
	protected Char enemy;
	protected int enemyID = -1; //used for save/restore
	protected boolean enemySeen;
	protected boolean alerted = false;

	protected static final float TIME_TO_WAKE_UP = 1f;

	protected boolean firstAdded = true;

	/** 无尽循环生命成长倍率（仅敌方首次入库时应用一次）；子类可覆写为专属成长曲线（如克苏鲁每循环翻倍）。 */
	protected float endlessHealthMul(){
		return Dungeon.endlessHpMul();
	}

	protected void onAdd(){
		//地牢对弈：棋子特性生成的召唤/分裂体（蝇群分裂、死灵法师骷髅等）自动并入最近棋子的阵营，
		//否则它们会回头攻击英雄或原地发呆。
		if (chessUnit == null && !chessIntro
				&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()) {
			adoptChessSummon();
		}
		//棋子数值只由 ChessUnit 决定：全面隔离外部挑战（词条/绝命精英/升层/无尽/新手缩放一律跳过）。
		if (chessUnit != null) {
			if (firstAdded) {
				firstAdded = false;
				chessAffixApplied = true;
			}
			return;
		}
		//开场演出棋子：只做展示，不参与任何数值缩放与对弈结算
		if (chessIntro) {
			firstAdded = false;
			return;
		}
		if (firstAdded) {
			//modify health for ascension challenge if applicable, only on first add
			float percent = HP / (float) HT;
			HT = Math.round(HT * AscensionChallenge.statModifier(this));
			//无尽循环：最大生命按循环数复利增长（与 ascension/词条同属首次入库乘区，读档不重算）
			//只作用于敌方：友方召唤物 / NPC 不随循环变肉
			if (Dungeon.endless && Dungeon.endlessLoops > 0 && alignment == Alignment.ENEMY){
				long grown = Math.round((double)HT * endlessHealthMul());
				HT = (int)Math.max(1, Math.min(Integer.MAX_VALUE - 1, grown));
			}
			HP = Math.round(HT * percent);
			//新手楼层属性调整（2026-11-05）：新手前3局主线楼层一次性削减生命并固化
			//命中/伤害参数（随存档持久化，读档不重算；老手玩家与其他模式零影响）
			com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.applyOnFirstAdd( this );
			//怪物词条：首次入库掷 2~6 条词条并应用生命增幅（词条挑战+设置勾选+普通/稀有资格；
			//读档/往返由 firstAdded 语义保证不重算，词条从存档恢复）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.applyOnFirstAdd(this);
			firstAdded = false;
		}

		//赌徒房决斗：开打后场内新生成的单位（召唤物/分裂体）自动并入"就近决斗者"的阵营，
		//避免它们没被标记而转头攻击玩家/其他单位。
		if (duelTeam < 0 && Dungeon.level != null && !Char.hasProp(this, Property.IMMOVABLE)){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GamblerMerchant gm =
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GamblerMerchant.activeDuel();
			if (gm != null && gm.duelBoundsContains( pos )){
				Mob near = gm.nearestDuelist( pos );
				if (near != null){
					duelTeam = near.duelTeam;
					dueling = true;
					clearDuelRewards();
				}
			}
		}
	}

	/**
	 * 对弈场内新生成的怪物（召唤物/分裂体）并入最近棋子的阵营与棋子元数据。
	 * 只做一次，且仅在双方仍有棋子在场时生效；波末由控制器统一清除。
	 */
	private void adoptChessSummon() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return;
		//仅棋盘战斗格内新生成的召唤/分裂体才并入棋子阵营：
		//严格排除上方准备区（幽魂法师、玩家从主线带入的宠物与友军）与备战席，防止读档时误吞主线宠物
		if (!com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell( pos )) return;
		if (this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly) return;
		//幽魂法师是关卡 NPC，不是棋子；旧存档恢复后 onAdd 也不能把它并入棋盘
		if (pos == com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.WIZARD_CELL) return;
		Mob nearest = null;
		int best = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			if (m == this || m.chessUnit == null || m.chessShopDisplay || !m.isAlive()) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d < best) {
				best = d;
				nearest = m;
			}
		}
		//离棋盘棋子太远的单位不并入，避免误抓关卡里的其它怪
		if (nearest != null && best <= 12) {
			inheritChessFrom( nearest );
			//召唤物也错峰，避免死亡分裂瞬间同帧多只一起开火
			staggerChessAction( 0.4f );
		}
	}

	/**
	 * 继承召唤者的棋子阵营（蝇群分裂、巨型史莱姆分裂、死灵法师骷髅等）。
	 * 必须在这些单位被 Actor 真正加入前调用，onAdd 时会跳过“就近并入”的兜底。
	 */
	public void inheritChessFrom( Mob owner ) {
		inheritChessFrom( owner, false );
	}

	public void inheritChessFrom( Mob owner, boolean growWithStars ) {
		if (owner == null || owner.chessUnit == null || chessUnit != null) return;
		ChessUnit u = new ChessUnit( owner.chessUnit.kind, owner.chessUnit.tier, owner.chessUnit.side );
		u.star = owner.chessUnit.star;
		int attack = damageRoll();
		if (growWithStars && u.star >= 2) {
			int healthMultiplier = u.star >= 3 ? 3 : 2;
			HT *= healthMultiplier;
			HP *= healthMultiplier;
			attack = Math.round( attack * (u.star >= 3 ? 2.25f : 1.5f) );
		}
		//石巨人玩偶：召唤物 +20 最大生命值、+10% 攻击力（同名叠加）
		int golemDolls = owner.chessUnit.kit.count(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.STONE_GOLEM_DOLL);
		if (golemDolls > 0) {
			int hpBonus = 20 * golemDolls;
			HT += hpBonus;
			HP += hpBonus;
			attack = Math.max( 1, Math.round( attack * (1f + 0.10f * golemDolls) ) );
		}
		u.maxHp = Math.max( 1, HT );
		u.hp = Math.max( 1, HP );
		u.attack = Math.max( 1, attack );
		u.attackMin = u.attackMax = u.attack;
		u.owner = owner.chessUnit;
		chessUnit = u;
		chessSummon = true;
		chessAffixApplied = true;
		duelTeam = owner.duelTeam;
		dueling = owner.dueling;
		alignment = u.side == ChessUnit.SIDE_RED ? Alignment.ALLY : Alignment.ENEMY;
		EXP = 0;
		loot = null;
		lootChance = 0f;
		if (state == null) state = HUNTING;
	}

	public float chessAttackMultiplier() {
		return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BearRoar.damageMultiplier(this);
	}

	/** 棋局攻击固定加值（巨型蓄能史莱姆每层 +1 等）。 */
	public int chessAttackBonus() {
		return 0;
	}

	/** 棋局最大攻击力固定加值（活化石像每回合转化护盾 +1 最大攻击力等）。 */
	public int chessMaxAttackBonus() {
		return 0;
	}

	/** 棋局物理伤害判定（排除魔法、真实伤害与非物理持续/元素伤害，供坦克物理减免使用）。 */
	public static boolean isChessPhysicalDamage( Object src ) {
		if (src == null) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.isNonCombatDot(src)) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(src.getClass())) return false;
		if (ChessKit.isFireDamageSource(src) || ChessKit.isShockDamageSource(src)) return false;
		String name = src.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
		if (name.contains("true") || name.contains("poison") || name.contains("corros")
				|| name.contains("acid") || name.contains("burn") || name.contains("fire")
				|| name.contains("lightning") || name.contains("deathnote")) {
			return false;
		}
		return true;
	}

	/** 棋局攻击前钩子（小熊首击麻痹/3 星必暴等）。 */
	public void chessPrepareAttack( Char enemy ) {
	}

	/**
	 * Apply chess growth to the base damage of a skill that bypasses Char.attack.
	 * <p>2026-12-06 玩家口径：对弈棋子技能伤害统一 3~10 点。原实现按攻击/基准攻击倍率
	 * 缩放原版技能伤害（如术士暗弹 12~18、5 阶 ×3.5 = 42~63），导致技能伤害远超预期。
	 * 召唤物（chessSummon）与非棋子怪不受影响，仍走原版数值。
	 */
	public int chessSkillDamage( int damage ) {
		if (chessUnit == null || chessSummon || damage <= 0) return damage;
		int min = Math.max(1, chessUnit.skillMin);
		int max = Math.max(min, chessUnit.skillMax);
		return Random.NormalIntRange( min, max );
	}

	/** Credit indirect chess damage even when the skill does not roll to hit. */
	public void dealChessSkillDamage( Char victim, int damage, Object source ) {
		dealChessSkillDamage( victim, damage, source, false );
	}

	/** 允许友军伤害的版本（BOOM 僵尸亡语等）。 */
	public void dealChessSkillDamage( Char victim, int damage, Object source, boolean allowAllies ) {
		dealChessSkillDamage( victim, damage, source, allowAllies, 0 );
	}

	/**
	 * 2026-12-09：带护甲减免下限的版本（投矛长矛等低基础技能伤害用）。
	 * minDamage > 0 时，物理技能伤害经护甲减免后至少保留 minDamage 点，避免低伤害技能被护甲归零。
	 */
	public void dealChessSkillDamage( Char victim, int damage, Object source, boolean allowAllies, int minDamage ) {
		if (chessUnit == null) {
			victim.damage( damage, source );
			return;
		}
		if (!allowAllies && !isChessOpponent( victim )) return;
		ChessKit kit = ChessKit.of(this);
		// 2026-12-07：统一以 AntiMagic.RESISTS 作为魔法伤害口径（酸液喷吐、唤魔法师尖刺、
		// 棋局 BOSS 魔法弹等全部覆盖），再保留魔法怪自身的兜底判定，确保所有魔法伤害都吃法术增幅。
		boolean magic = (source != null
				&& com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(source.getClass()))
				|| source instanceof Shaman.EarthenBolt || source instanceof Warlock.DarkBolt
				|| source instanceof DM100.LightningBolt || source instanceof Eye.DeathGaze
				|| this instanceof Elemental || this instanceof Witch
				|| this instanceof Cerberus && source instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning
				|| this instanceof SpellcallerNecromancer || this instanceof DeathCaveMagicBot;
		ChessKit defenderKit = ChessKit.of(victim);
		if (defenderKit != null && damage > 0) {
			//地牢之弈抗伤统计：护甲结算前的原始技能伤害
			if (victim instanceof Mob) {
				com.shatteredpixel.shatteredpixeldungeon.ChessStats.noteRaw(
						(Mob) victim, damage,
						magic ? com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.MAGIC
								: com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.PHYSICAL);
			}
			if (!magic) {
				int defArmor = defenderKit.armor((Mob) victim, true);
				if (kit != null && kit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.QINGGANG_SWORD)) {
					defArmor = Math.max(0, Math.round(defArmor * 0.5f));
				}
				damage = Math.max( minDamage, damage - defArmor );
				if (defenderKit.has(com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind.RATTAN_ARMOR) && damage < 2) {
					damage = 0;
				}
			}
			defenderKit.attacked((Mob) victim, this, damage);
		}
		if (victim instanceof Mob) {
			ChessKit.recordCombatDamage(this, (Mob) victim);
		}
		int hpBefore = victim.HP;
		int shieldBefore = victim.shielding();
		Char previous = victim.lastHitAttacker;
		victim.lastHitAttacker = this;
		ChessNewGear.Hit skillHit = victim instanceof Mob && !allowAllies && DungeonChessEventController.standalone()
				? new ChessNewGear.Hit(false, magic) : null;
		ChessNewGear.Hit priorPacket = skillHit == null ? null : ((Mob) victim).chessPacket;
		boolean prevIgnore = false;
		if (allowAllies && victim instanceof Mob) {
			prevIgnore = ((Mob) victim).chessIgnoreTeamDamage;
			((Mob) victim).chessIgnoreTeamDamage = true;
		}
		try {
			if (skillHit != null) ((Mob) victim).chessPacket = skillHit;
			victim.damage( kit != null && magic ? kit.amplifySpell(this, damage) : damage, source );
		} finally {
			if (skillHit != null) ((Mob) victim).chessPacket = priorPacket;
			victim.lastHitAttacker = previous == this ? null : previous;
			if (allowAllies && victim instanceof Mob) {
				((Mob) victim).chessIgnoreTeamDamage = prevIgnore;
			}
		}
		if (kit != null) {
			int healthLost = skillHit != null && skillHit.settled ? skillHit.hp : Math.max(0, hpBefore - Math.max(0, victim.HP));
			kit.lifeSteal(this, healthLost);
			if (magic && (healthLost > 0 || (skillHit != null && skillHit.shield > 0) || victim.shielding() < shieldBefore)) kit.onSpell(this, victim);
			if (!allowAllies && !(source instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflectMagic)) {
				kit.onSkillAttack(this, victim);
			}
		}
	}

	public boolean isChessOpponent( Char other ) {
		if (chessUnit == null || !dueling || duelTeam < 0 || !(other instanceof Mob)) return false;
		Mob opponent = (Mob) other;
		return opponent.chessUnit != null && opponent.dueling && !opponent.chessShopDisplay
				&& opponent.duelTeam >= 0 && opponent.duelTeam != duelTeam && opponent.isAlive();
	}

	public volatile boolean bossIntroSeen;
	private static final String BOSS_INTRO_SEEN = "dungeon_boss_intro_seen";
	private static final String STATE	= "state";
	private static final String SEEN	= "seen";
	private static final String TARGET	= "target";
	private static final String MAX_LVL	= "max_lvl";

	//更难的词条挑战：增幅档位（>0 才写入；老档无键 = 0）
	private static final String ENEMY_ID	= "enemy_id";

	private static final String SWARM_TIME = "swarm_time";

	//for stealth gameplay
	private static final String USING_STEALTH = "using_stealth";
	private static final String INVEST_TURNS = "invest_turns";
	private static final String WANDER_POSITIONS = "wander_positions";
	private static final String WANDER_POS_IDX = "wander_pos_idx";
	private static final String DUEL_TEAM = "duel_team";
	private static final String DUEL_FIGHTING = "duel_fighting";

	//地牢对弈棋子元数据（只有棋子才写键）
	private static final String CHESS_KIND = "chess_kind";
	private static final String CHESS_TIER = "chess_tier";
	private static final String CHESS_STAR = "chess_star";
	private static final String CHESS_SIDE = "chess_side";
	private static final String CHESS_PRICE = "chess_price";
	private static final String CHESS_MAX_HP = "chess_max_hp";
	private static final String CHESS_HP = "chess_hp";
	private static final String CHESS_SCALE_WAVE = "chess_scale_wave";
	private static final String CHESS_ATK = "chess_atk";
	private static final String CHESS_ATK_MIN = "chess_atk_min";
	private static final String CHESS_ATK_MAX = "chess_atk_max";
	private static final String CHESS_DEF_MIN = "chess_def_min";
	private static final String CHESS_DEF_MAX = "chess_def_max";
	private static final String CHESS_POP = "chess_pop";
	private static final String CHESS_SKILL_CHOICE = "chess_skill_choice";
	private static final String CHESS_CRYSTAL_EVOLVED = "chess_crystal_evolved";
	private static final String CHESS_DEGRADED_FROM_STAR = "chess_degraded_from_star";
	private static final String CHESS_SHOP = "chess_shop";
	private static final String CHESS_SLOT = "chess_slot";
	private static final String CHESS_SUMMON = "chess_summon";
	private static final String CHESS_INTRO = "chess_intro";

	//绝命精英：吃了史诗级加强的怪才写键
	private static final String ELITE_BOOSTED = "elite_boosted";
	private static final String ELITE_DEFENSE_BONUS = "elite_defense_bonus";

	//观察者防守：玩家放的怪才有这三个键（缺省 = 普通怪，保持存档精简）
	private static final String PLAYER_PLACED = "player_placed";
	//隐藏设定：强敌成长（只在已结算时写键，普通怪不增加存档体积）
	private static final String BOSS_SCALED = "boss_scaled";
	private static final String BOSS_DMG_MIN = "boss_dmg_min";
	private static final String BOSS_DMG_MAX = "boss_dmg_max";
	private static final String BOSS_DR_MAX = "boss_dr_max";
	private static final String GARRISON_CELL = "garrison_cell";
	private static final String SPECTATOR_FROZEN = "spectator_frozen";
	//高手专项：五区怪物异层首次发现玩家的失明已触发标记（只有已触发的怪才写键，保持存档精简）
	private static final String EXPERT_REGION5_BLIND_APPLIED = "expert_region5_blind_applied";
	private static final String DARK_STAGE = "dark_stage";

	//新手楼层属性调整（2026-11-05）：命中偏移 / 伤害乘区 / 伤害固定减量（仅非默认值写盘）
	private static final String NEWBIE_ACC_OFFSET = "newbie_acc_offset";
	private static final String NEWBIE_DMG_MUL = "newbie_dmg_mul";
	private static final String NEWBIE_DMG_FLAT = "newbie_dmg_flat";

	//宝可梦模式：野怪属性/特性档案（未生成档案的怪不写键）
	private static final String POKE_PROFILED = "poke_profiled";
	private static final String POKE_ELEMENT = "poke_element";
	private static final String POKE_TRAIT1 = "poke_trait1";
	private static final String POKE_TRAIT2 = "poke_trait2";
	private static final String POKE_NATURE = "poke_nature";
	private static final String POKE_LEVEL = "poke_level";
	private static final String POKE_BASE_HT = "poke_base_ht";
	private static final String POKE_FOCUS = "poke_focus";
	private static final String POKE_VARIANT = "poke_variant";
	private static final String POKE_PASSIVE = "poke_passive";
	private static final String POKE_PERMAFROST_CD = "poke_permafrost_cd";
	private static final String POKE_SHIELD_TRANSFER_CD = "poke_shield_transfer_cd";
	private static final String POKE_SKILL1 = "poke_skill1";
	private static final String POKE_SKILL2 = "poke_skill2";
	private static final String POKE_SKILL3 = "poke_skill3";
	private static final String POKE_CD1 = "poke_cd1";
	private static final String POKE_CD2 = "poke_cd2";
	private static final String POKE_CD3 = "poke_cd3";
	private static final String POKE_MANA = "poke_mana";
	private static final String POKE_MANA_MAX = "poke_mana_max";
	private static final String POKE_MANA_TICK = "poke_mana_tick";
	private static final String POKE_READY = "poke_ready";
	private static final String POKE_GUARANTEED = "poke_guaranteed";
	private static final String POKE_PIERCE = "poke_pierce";

	/**
	 * 关卡地图整体平移/扩建时调用（生成期，关卡 build 阶段）：
	 * 调用方已完成本单位的 pos 平移；带"附加坐标数据"的单位（房间范围、门格、领域边界等）
	 * 必须覆写本方法同步自身数据，否则这些数据会停留在旧坐标系，导致范围判定/行为异常。
	 * 注：此时 Dungeon.level 尚未赋值，新宽度请按 oldWidth + shift 计算。
	 *
	 * @param oldWidth 扩建前的地图宽度
	 * @param shift    地图整体右移的列数
	 */
	public void onLevelShifted( int oldWidth, int shift ) {
		//默认无附加坐标需处理（pos 由关卡负责平移）
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		
		super.storeInBundle( bundle );
		if (com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.hasProfile(this)) bundle.put(BOSS_INTRO_SEEN, bossIntroSeen);

		if (state == SLEEPING) {
			bundle.put( STATE, Sleeping.TAG );
		} else if (state == WANDERING) {
			bundle.put( STATE, Wandering.TAG );
		} else if (state == INVESTIGATING) {
			bundle.put( STATE, Investigating.TAG );
		} else if (state == HUNTING) {
			bundle.put( STATE, Hunting.TAG );
		} else if (state == FLEEING) {
			bundle.put( STATE, Fleeing.TAG );
		} else if (state == PASSIVE) {
			bundle.put( STATE, Passive.TAG );
		}
		bundle.put( SEEN, enemySeen );
		bundle.put( TARGET, target );
		bundle.put( MAX_LVL, maxLvl );


		if (enemy != null) {
			bundle.put(ENEMY_ID, enemy.id() );
		}

		bundle.put(SWARM_TIME, timeSeenAt);

		bundle.put( USING_STEALTH, usingStealthGamePlay );
		if (usingStealthGamePlay){
			bundle.put(INVEST_TURNS, investigatingTurns);
			if (wanderPositions != null) {
				bundle.put(WANDER_POSITIONS, wanderPositions);
				bundle.put(WANDER_POS_IDX, wanderPosIdx);
			}
		}

		//赌徒房决斗：阵营与开打状态入档（非决斗者不写键，保持存档精简）
		if (duelTeam >= 0){
			bundle.put( DUEL_TEAM, duelTeam );
			bundle.put( DUEL_FIGHTING, dueling );
		}

		//地牢对弈：真实怪物本体作为棋子时写入棋子元数据（普通怪/旧版 ChessUnitMob 不写键）
		if (chessUnit != null && !(this instanceof com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob)){
			bundle.put( CHESS_KIND, chessUnit.kind );
			bundle.put( CHESS_TIER, chessUnit.tier );
			bundle.put( CHESS_STAR, chessUnit.star );
			if (chessUnit.mimicOriginalStar > 0) bundle.put("mimic_star", chessUnit.mimicOriginalStar);
			bundle.put( CHESS_SIDE, chessUnit.side );
			bundle.put( CHESS_PRICE, chessUnit.pricePaid );
			if (chessUnit.permHpBonus > 0) bundle.put( "chess_perm_hp_bonus", chessUnit.permHpBonus );
			bundle.put( CHESS_MAX_HP, chessUnit.maxHp );
			bundle.put( CHESS_HP, chessUnit.hp );
			bundle.put( CHESS_SCALE_WAVE, chessUnit.scaleWave );
			bundle.put( CHESS_ATK, chessUnit.attack );
			bundle.put( CHESS_ATK_MIN, chessUnit.attackMin );
			bundle.put( CHESS_ATK_MAX, chessUnit.attackMax );
			bundle.put( CHESS_DEF_MIN, chessUnit.defenseMin );
			bundle.put( CHESS_DEF_MAX, chessUnit.defenseMax );
			bundle.put( CHESS_POP, chessUnit.populationCost );
			if (chessUnit.battleStartCell >= 0) bundle.put("chess_start_cell", chessUnit.battleStartCell);
			bundle.put( CHESS_SKILL_CHOICE, chessUnit.skillChoice );
			if (chessRolledCooldown > 0) bundle.put("chess_rolled_cd", chessRolledCooldown);
			if (chessUnit.crystalEvolved) bundle.put( CHESS_CRYSTAL_EVOLVED, true );
			if (chessUnit.degradedFromStar > 0) bundle.put( CHESS_DEGRADED_FROM_STAR, chessUnit.degradedFromStar );
			bundle.put( CHESS_SHOP, chessShopDisplay );
			bundle.put( CHESS_SLOT, chessShopSlot );
			bundle.put( CHESS_SUMMON, chessSummon );
			if (ChessLoot.active()) chessUnit.kit.store(bundle);
		}
		if (chessIntro){
			bundle.put( CHESS_INTRO, true );
		}

		//绝命精英：吃了加强的怪才写键
		if (eliteBoosted){
			bundle.put( ELITE_BOOSTED, true );
			if (eliteDefenseBonus > 0) bundle.put( ELITE_DEFENSE_BONUS, eliteDefenseBonus );
		}

		//观察者防守：玩家放的怪才写这三个键（普通怪不写，保持存档精简）
		if (playerPlaced){
			bundle.put( PLAYER_PLACED, true );
			bundle.put( GARRISON_CELL, garrisonCell );
			bundle.put( SPECTATOR_FROZEN, spectatorFrozen );
		}

		//隐藏设定：强敌成长数值入档（未结算/无加成的怪不写）
		if (bossScaled){
			bundle.put( BOSS_SCALED, true );
			bundle.put( BOSS_DMG_MIN, bossScaleDmgMin );
			bundle.put( BOSS_DMG_MAX, bossScaleDmgMax );
			bundle.put( BOSS_DR_MAX, bossScaleDrMax );
		}

		//高手专项：只有已触发失明的怪才写键（普通怪不增加存档体积）
		if (expertRegionFiveBlindApplied){
			bundle.put( EXPERT_REGION5_BLIND_APPLIED, true );
		}

		//黑暗降临：只有带阶数的黑暗怪才写键
		if (darkStage > 0){
			bundle.put( DARK_STAGE, darkStage );
		}

		//新手楼层属性调整：仅非默认值写盘（普通怪/老手玩家不增加存档体积）
		if (newbieAccOffset != 0){
			bundle.put( NEWBIE_ACC_OFFSET, newbieAccOffset );
		}
		if (newbieDmgMul != 1f){
			bundle.put( NEWBIE_DMG_MUL, newbieDmgMul );
		}
		if (newbieDmgFlat != 0){
			bundle.put( NEWBIE_DMG_FLAT, newbieDmgFlat );
		}

		//宝可梦模式：已生成档案的野怪才写键
		if (pokeProfiled){
			bundle.put( POKE_PROFILED, true );
			bundle.put( POKE_ELEMENT, pokeElement );
			bundle.put( POKE_TRAIT1, pokeTrait1 );
			bundle.put( POKE_TRAIT2, pokeTrait2 );
			bundle.put( POKE_NATURE, pokeNature );
			bundle.put( POKE_LEVEL, pokeLevel );
			bundle.put( POKE_BASE_HT, pokeBaseHt );
			bundle.put( POKE_FOCUS, pokeFocusStacks );
			bundle.put( POKE_VARIANT, pokeVariant );
			bundle.put( POKE_PASSIVE, pokePassive );
			bundle.put( POKE_PERMAFROST_CD, pokePermafrostCd );
			bundle.put( POKE_SHIELD_TRANSFER_CD, pokeShieldTransferCd );
			bundle.put( POKE_SKILL1, pokeSkill1 );
			bundle.put( POKE_SKILL2, pokeSkill2 );
			bundle.put( POKE_SKILL3, pokeSkill3 );
			bundle.put( POKE_CD1, pokeSkillCd1 );
			bundle.put( POKE_CD2, pokeSkillCd2 );
			bundle.put( POKE_CD3, pokeSkillCd3 );
			bundle.put( POKE_MANA, pokeMana );
			bundle.put( POKE_MANA_MAX, pokeManaMax );
			bundle.put( POKE_MANA_TICK, pokeManaTick );
			bundle.put( POKE_READY, pokeReadySkill );
			bundle.put( POKE_GUARANTEED, pokeGuaranteedHit );
			bundle.put( POKE_PIERCE, pokePierceReady );
		}
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		
		super.restoreFromBundle( bundle );
		// Legacy engaged encounters don't restart a cinematic on upgrade.
		bossIntroSeen = bundle.contains(BOSS_INTRO_SEEN) ? bundle.getBoolean(BOSS_INTRO_SEEN)
				: (HP < HT || (Hunting.TAG.equals(bundle.getString(STATE)) && bundle.getBoolean(SEEN)));

		//赌徒房决斗：阵营与开打状态回档
		if (bundle.contains( DUEL_TEAM )){
			duelTeam = bundle.getInt( DUEL_TEAM );
			dueling = bundle.getBoolean( DUEL_FIGHTING );
		}

		//地牢对弈：棋子元数据回档（真实怪物本体在战斗中断档恢复时用；旧档无键 → 普通怪）
		if (bundle.contains( CHESS_KIND ) && !(this instanceof com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob)){
			ChessUnit u = new ChessUnit();
			u.kind = bundle.getInt( CHESS_KIND );
			u.mimicOriginalStar = bundle.getInt("mimic_star");
			u.tier = Math.max( 1, bundle.getInt( CHESS_TIER ) );
			u.star = Math.max( 1, bundle.getInt( CHESS_STAR ) );
			u.side = bundle.getInt( CHESS_SIDE );
			if (u.mimicOriginalStar > 0 || (u.kind >= ChessUnit.KIND_DEATH_KNIGHT && u.kind <= ChessUnit.KIND_REAPER)) {
				alignment = u.side == ChessUnit.SIDE_RED ? Alignment.ALLY : Alignment.ENEMY;
			}
			u.pricePaid = bundle.getInt( CHESS_PRICE );
			u.permHpBonus = bundle.contains( "chess_perm_hp_bonus" ) ? Math.max( 0, bundle.getInt( "chess_perm_hp_bonus" ) ) : 0;
			u.maxHp = Math.max( 1, bundle.getInt( CHESS_MAX_HP ) );
			u.hp = Math.max( 1, bundle.getInt( CHESS_HP ) );
			u.scaleWave = bundle.getInt(CHESS_SCALE_WAVE);
			u.attack = bundle.getInt( CHESS_ATK );
			u.attackMin = bundle.contains( CHESS_ATK_MIN ) ? Math.max( 1, bundle.getInt( CHESS_ATK_MIN ) ) : u.attack;
			u.attackMax = bundle.contains( CHESS_ATK_MAX ) ? Math.max( u.attackMin, bundle.getInt( CHESS_ATK_MAX ) ) : u.attack;
			u.defenseMin = bundle.contains( CHESS_DEF_MIN ) ? Math.max( 0, bundle.getInt( CHESS_DEF_MIN ) ) : 0;
			u.defenseMax = bundle.contains( CHESS_DEF_MAX ) ? Math.max( u.defenseMin, bundle.getInt( CHESS_DEF_MAX ) ) : 0;
			u.battleStartCell = bundle.contains("chess_start_cell") ? bundle.getInt("chess_start_cell") : -1;
			u.populationCost = u.kind == ChessUnit.KIND_ELF_TENDRIL ? 0 : bundle.contains( CHESS_POP ) ? Math.max( 1, bundle.getInt( CHESS_POP ) ) : 1;
			chessRolledCooldown = bundle.contains("chess_rolled_cd") ? Math.max(0, bundle.getInt("chess_rolled_cd")) : 0;
			u.skillChoice = bundle.contains( CHESS_SKILL_CHOICE ) ? bundle.getInt( CHESS_SKILL_CHOICE ) : -1;
			if ( u.skillChoice < 0 && (u.kind == ChessUnit.KIND_ANTI_MAGIC_ROBOT
					|| u.kind == ChessUnit.KIND_STONE_BREAKER) ) u.skillChoice = 0;
			if ( u.skillChoice < 0 && u.kind == ChessUnit.KIND_BAT ) {
				u.skillChoice = com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.batSkillChoice();
			}
			u.crystalEvolved = bundle.getBoolean( CHESS_CRYSTAL_EVOLVED );
			u.degradedFromStar = bundle.contains( CHESS_DEGRADED_FROM_STAR ) ? bundle.getInt( CHESS_DEGRADED_FROM_STAR ) : 0;
			u.rare = ChessUnit.isRareKind( u.kind );
			chessUnit = u;
			//以存档恢复出的实体生命为准（可能含绝命精英/词条增幅）
			if (!u.kit.restore(bundle)) u.maxHp = Math.max( 1, HT );
			u.hp = Math.max( 1, Math.min( HT, HP ) );
			chessShopDisplay = bundle.getBoolean( CHESS_SHOP );
			chessShopSlot = bundle.contains( CHESS_SLOT ) ? bundle.getInt( CHESS_SLOT ) : -1;
			chessSummon = bundle.getBoolean( CHESS_SUMMON );
			if (!chessSummon && u.star >= 2 && u.kind >= 0 && u.kind <= 2
					&& (getClass() == Rat.class || getClass() == Crab.class || getClass() == Slime.class)) {
				spriteClass = ChessUnit.spriteClass( u );
			}
			if (chessShopDisplay) {
				duelTeam = -1;
				dueling = false;
			}
		}
		chessIntro = bundle.getBoolean( CHESS_INTRO );

		//绝命精英：史诗级加强标记回档（老档无键 → 普通怪）。读数即标记，不再重复加数值
		//（加强数值在生成时已固化进 HT/盾池等字段，读档只恢复标记）。
		eliteBoosted = bundle.getBoolean( ELITE_BOOSTED );
		eliteDefenseBonus = bundle.contains( ELITE_DEFENSE_BONUS ) ? bundle.getInt( ELITE_DEFENSE_BONUS ) : 0;

		//观察者防守：玩家放的怪恢复"放置标记/驻守格/冻结"（老档无键 → 默认非玩家怪）
		if (bundle.getBoolean( PLAYER_PLACED )){
			playerPlaced = true;
			garrisonCell = bundle.getInt( GARRISON_CELL );
			spectatorFrozen = bundle.getBoolean( SPECTATOR_FROZEN );
		}

		//隐藏设定：强敌成长数值回档（老档无键 → 未结算）
		if (bundle.getBoolean( BOSS_SCALED )){
			bossScaled = true;
			bossScaleDmgMin = bundle.getInt( BOSS_DMG_MIN );
			bossScaleDmgMax = bundle.getInt( BOSS_DMG_MAX );
			bossScaleDrMax = bundle.getInt( BOSS_DR_MAX );
		}

		//高手专项：失明已触发标记回档（老档无键 → 未触发）
		expertRegionFiveBlindApplied = bundle.getBoolean( EXPERT_REGION5_BLIND_APPLIED );

		//黑暗降临：黑暗怪阶数回档（老档/普通怪无键 → 0）
		darkStage = bundle.getInt( DARK_STAGE );

		//新手楼层属性调整回档（老档/普通怪无键 → 默认 0 / 1f / 0）
		if (bundle.contains( NEWBIE_ACC_OFFSET )){
			newbieAccOffset = bundle.getInt( NEWBIE_ACC_OFFSET );
		}
		if (bundle.contains( NEWBIE_DMG_MUL )){
			newbieDmgMul = bundle.getFloat( NEWBIE_DMG_MUL );
		}
		if (bundle.contains( NEWBIE_DMG_FLAT )){
			newbieDmgFlat = bundle.getInt( NEWBIE_DMG_FLAT );
		}

		//宝可梦模式：野怪属性/特性档案回档（老档无键 → 懒生成）
		if (bundle.contains( POKE_PROFILED ) && bundle.getBoolean( POKE_PROFILED )){
			pokeProfiled = true;
			pokeElement = bundle.getInt( POKE_ELEMENT );
			pokeTrait1 = bundle.getInt( POKE_TRAIT1 );
			pokeTrait2 = bundle.getInt( POKE_TRAIT2 );
			pokeNature = bundle.contains( POKE_NATURE ) ? bundle.getInt( POKE_NATURE ) : -1;
			pokeLevel = bundle.contains( POKE_LEVEL ) ? bundle.getInt( POKE_LEVEL ) : 1;
			pokeBaseHt = bundle.contains( POKE_BASE_HT ) ? bundle.getInt( POKE_BASE_HT ) : 0;
			pokeFocusStacks = bundle.contains( POKE_FOCUS ) ? bundle.getInt( POKE_FOCUS ) : 0;
			pokeVariant = bundle.contains( POKE_VARIANT ) ? bundle.getInt( POKE_VARIANT ) : -1;
			pokePassive = bundle.contains( POKE_PASSIVE ) ? bundle.getInt( POKE_PASSIVE )
					: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.PASSIVE_NONE;
			pokePermafrostCd = bundle.contains( POKE_PERMAFROST_CD ) ? bundle.getInt( POKE_PERMAFROST_CD ) : 0;
			pokeShieldTransferCd = bundle.contains( POKE_SHIELD_TRANSFER_CD ) ? bundle.getInt( POKE_SHIELD_TRANSFER_CD ) : 0;

			pokeSkill1 = bundle.contains( POKE_SKILL1 ) ? bundle.getInt( POKE_SKILL1 )
					: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
			pokeSkill2 = bundle.contains( POKE_SKILL2 ) ? bundle.getInt( POKE_SKILL2 )
					: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
			pokeSkill3 = bundle.contains( POKE_SKILL3 ) ? bundle.getInt( POKE_SKILL3 )
					: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
			pokeSkillCd1 = bundle.contains( POKE_CD1 ) ? bundle.getInt( POKE_CD1 ) : 0;
			pokeSkillCd2 = bundle.contains( POKE_CD2 ) ? bundle.getInt( POKE_CD2 ) : 0;
			pokeSkillCd3 = bundle.contains( POKE_CD3 ) ? bundle.getInt( POKE_CD3 ) : 0;
			pokeMana = bundle.contains( POKE_MANA ) ? bundle.getInt( POKE_MANA ) : 10;
			pokeManaMax = bundle.contains( POKE_MANA_MAX ) ? bundle.getInt( POKE_MANA_MAX ) : 20;
			pokeManaTick = bundle.contains( POKE_MANA_TICK ) ? bundle.getInt( POKE_MANA_TICK ) : 0;
			pokeReadySkill = bundle.contains( POKE_READY ) ? bundle.getInt( POKE_READY )
					: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
			pokeGuaranteedHit = bundle.contains( POKE_GUARANTEED ) && bundle.getBoolean( POKE_GUARANTEED );
			pokePierceReady = bundle.contains( POKE_PIERCE ) && bundle.getBoolean( POKE_PIERCE );

			//旧档兼容：已有档案但没有技能键 / 没有二选一分支的野怪补一次
			String clsName = getClass().getSimpleName();
			if (pokeVariant < 0
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.needsVariant( clsName )){
				pokeVariant = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.rollVariant();
			}
			if (pokePassive < 0){
				pokePassive = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
						.passiveFor( clsName, pokeVariant, pokeLevel );
			}
			if (pokeSkill1 == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE
					&& pokeSkill2 == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE
					&& pokeSkill3 == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE
					&& alignment == Alignment.ENEMY){
				int[] skills = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
						.skillsFor( clsName, pokeVariant, pokeLevel );
				pokeSkill1 = skills[0];
				pokeSkill2 = skills[1];
				pokeSkill3 = skills.length > 2 ? skills[2]
						: com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE;
			}
		}

		if (bundle.getBoolean(USING_STEALTH)) {
			activateSteathGameplayBehaviour();

			investigatingTurns = bundle.getInt(INVEST_TURNS);
			if (bundle.contains(WANDER_POSITIONS)) {
				wanderPositions = bundle.getIntArray(WANDER_POSITIONS);
				wanderPosIdx = bundle.getInt(WANDER_POS_IDX);
			}
		}

		String state = bundle.getString( STATE );
		if (state.equals( Sleeping.TAG )) {
			this.state = SLEEPING;
		} else if (state.equals( Wandering.TAG )) {
			this.state = WANDERING;
		} else if (state.equals( Investigating.TAG )) {
			this.state = INVESTIGATING;
		} else if (state.equals( Hunting.TAG )) {
			this.state = HUNTING;
		} else if (state.equals( Fleeing.TAG )) {
			this.state = FLEEING;
		} else if (state.equals( Passive.TAG )) {
			this.state = PASSIVE;
		}

		enemySeen = bundle.getBoolean( SEEN );

		target = bundle.getInt( TARGET );

		maxLvl = bundle.getInt(MAX_LVL);

		if (bundle.contains(ENEMY_ID)) {
			enemyID = bundle.getInt(ENEMY_ID);
		}

		timeSeenAt = bundle.getFloat( SWARM_TIME );

		//no need to actually save this, must be false
		firstAdded = false;
	}

	//mobs need to remember their targets after every actor is added
	public void restoreEnemy(){
		if (enemyID != -1 && enemy == null) enemy = (Char)Actor.findById(enemyID);
	}
	
	public CharSprite sprite() {
		return Reflection.newInstance(spriteClass);
	}
	
	private boolean gemSummonCombatStarted = false;

	@Override
	protected boolean act() {

		//僵尸怪兜底（2026-11-27）：HP<=0 却仍留在时间轴/关卡里的单位（die() 前置结算抛异常会跳过
		//super.die → 单位未被移除）。表现就是「怪物无敌、血条消失、点击无法攻击」。
		//这里直接走 Char.die 的纯清理路径（不重复结算击杀奖励），保证残留单位一定离场。
		if (!isAlive()){
			try {
				super.die( null );
			} catch (Throwable ignored) {}
			return true;
		}

		//非法坐标兜底（2026-12-08：地牢之弈第 6 波 Crab pos=212 > 208 导致 FOV/AI 越界）：
		//任何外部直接写 pos 的单位先迁回最近的合法空格，避免 ShadowCaster/chooseEnemy 崩溃。
		if (Dungeon.level != null && (pos < 0 || pos >= Dungeon.level.length())) {
			repairInvalidPosition();
		}

		//地牢之弈备战席/商店展示单位不参战：直接在原地推进时间，
		//不跑原版 FOV/AI。备战席位于地图最底行，FOV 向地图下方扫描会越界。
		//必须限定在 ChessEventLevel 关卡内，否则普通地牢 pos∈[197,205] 的怪会被误判为备战席而永久静止。
		if (isChessBenchUnit(this)) {
			spend(TICK);
			return true;
		}

		ChessKit kit = ChessKit.of(this);
		if (dueling && chessSummon) ChessKit.advanceSummon(this);
		if (dueling && kit != null) {
			kit.tick(this);
			if (!isAlive()) return true;
		}
		super.act();

		if (GemBuffs.isInTornado(this)) {
			spend(TICK);
			return true;
		}
		if (alignment == Alignment.ALLY && Dungeon.hero != null) {
			if (state == HUNTING && enemy != null) {
				if (!gemSummonCombatStarted) {
					gemSummonCombatStarted = true;
					GemEffects.onSummonCombatStart(Dungeon.hero, this);
					float herbSummonMult = GemEffects.consumeHerbSummonMult(Dungeon.hero);
					if (herbSummonMult != 1f) {
						HT = Math.max(1, Math.round(HT * herbSummonMult));
						HP = Math.min(HT, Math.max(1, Math.round(HP * herbSummonMult)));
					}
				}
			} else {
				gemSummonCombatStarted = false;
			}
		}

		//悟心之拳·无我（2026-11-19）：每只怪物独立累计行动次数
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistActionCounter.onMobAction( this );

		//超级饰品·精灵魔法石：宠物/召唤物生长追踪
		if (alignment == Alignment.ALLY && com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperElfStone.active()){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
					this, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.PetGrowthTracker.class);
		}

		//地牢之弈：所有怪物（含水晶、玩家布置的怪）不做原版 AI，只推进时间。
		//真正的行动逻辑在 DungeonChessBattle.pump() 里逐单位、逐回合结算，避免原版
		//寻路/AI/技能钩子干扰棋盘。总闸未开时恒为 false，原逻辑零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active
				&& !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()) {
			spend( TICK );
			return true;
		}

		//观察者防守·选中冻结：本回合完全不行动，但仍 spend(TICK) 推进时间（不卡死回合队列）。
		//只有观察者选中的玩家怪会被置 true；非该模式恒 false，原逻辑零变化。
		if (spectatorFrozen) {
			spend( TICK );
			return true;
		}
		
		boolean justAlerted = alerted;
		alerted = false;
		
		if (justAlerted){
			sprite.showAlert();
		} else {
			sprite.hideAlert();
			sprite.hideLost();
			sprite.hideInvestigate();
		}
		
		if (paralysed > 0) {
			enemySeen = false;
			processSwarmIntel(false);
			spend( TICK );
			return true;
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinFrenzy frenzy =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinFrenzy.class);
		if (frenzy != null && frenzy.active()) {
			//地牢之弈棋子（chessUnit != null）绝不能被强制攻击钩子锁定玩家：只允许锁定棋局对手。
			//frenzy.opponent 遍历 Actor.chars()（含英雄）并只用 canAttack 过滤，棋局 BOSS 的
			//canAttack 对相邻/射程内的任意 Char 都可能返回 true，必须在这里加棋局对手判定。
			Char forced = frenzy.opponent(candidate -> (chessUnit == null || (isChessOpponent(candidate) && !chessLockBlocks(candidate)))
					&& canAttack(candidate));
			if (forced != null) {
				attack(forced);
			} else {
				forced = frenzy.opponent(candidate -> (chessUnit == null || (isChessOpponent(candidate) && !chessLockBlocks(candidate)))
						&& fieldOfView != null && candidate.pos >= 0
						&& candidate.pos < fieldOfView.length && fieldOfView[candidate.pos]);
				int oldPos = pos;
				if (forced != null && getCloser(forced.pos)) {
					spend(1 / speed());
					return moveSprite(oldPos, pos);
				}
			}
			spend(TICK);
			return true;
		}

		if (buff(Terror.class) != null || buff(Dread.class) != null ){
			state = FLEEING;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.Lure lure =
				buff(com.shatteredpixel.shatteredpixeldungeon.items.pokemon.Lure.class);
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active && lure != null){
			enemy = null;
			int old = pos;
			if (getCloser(lure.cell)) { spend(1 / speed()); return moveSprite(old, pos); }
			spend(TICK);
			return true;
		}
		
		//赌徒房/地牢之弈决斗者不跑普通索敌（2026-12-07 修对弈卡死）：
		//原实现在决斗分支之前先 chooseEnemy()，棋子会被当普通怪遍历全场目标；地牢之弈
		//底行备战席单位的邻格索引超出 13×16=208 的地图数组（日志 index=211/212/214），
		//act() 抛异常后回合时间不推进，引擎在同一时刻无限重选该单位 → 整局卡死。
		//决斗者目标只由 duelOpponent() 决定，备战席单位本就不参战。
		if (duelTeam < 0) {
			enemy = chooseEnemy();

			//盟友（腐化 Corruption / 其他 AllyBuff 一族）绝不能把玩家当目标（玩家口径 2026-10-16
			//「许多自定义单位被腐化了会攻击玩家」）。基类 chooseEnemy() 本身是对的，但自定义怪常覆写
			//chooseEnemy() 或自定义索敌把 Dungeon.hero 写死（如狙击守卫 SniperGuard）；这里在每回合
			//开局统一复核一次，把"误选为友军"的目标逐出 → 该怪随后按盟友口径重新游荡/索敌。
			if (alignment == Alignment.ALLY && enemy == Dungeon.hero) {
				enemy = null;
			}
			//悟心之拳·无我：无法索敌玩家（自定义 chooseEnemy 写死英雄时也在这里统一过滤）
			if (enemy == Dungeon.hero && buff(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoSelf.class) != null) {
				enemy = null;
			}
		}

		//赌徒房决斗：未开打则原地待机；开打后强制索敌对方阵营（覆盖各怪自定义索敌，其 AI/技能/被动照常运行）
		if (duelTeam >= 0){
			if (!dueling){
				spend( TICK );
				return true;
			}
			enemy = duelOpponent();
			if (enemy == null){
				spend( TICK );
				return true;
			}
			if (chessUnit == null || (state != FLEEING && state != SLEEPING)) {
				state = HUNTING;
			}
		}

		boolean enemyInFOV = enemy != null && enemy.isAlive() && enemy.invisible <= 0
				&& (duelTeam >= 0 || inFov(enemy));

		//高手专项：已经在追猎（例如被召唤即敌对）的五区怪物，首次看到玩家时同样失明。
		//从沉睡/游荡切换到追猎的路径在 noticeEnemy()/awaken() 内即时结算，保证发现当回合就生效。
		if (state == HUNTING){
			applyExpertRegionFiveBlind();
		}
		//prevents action, but still updates enemy seen status
		if (buff(Feint.AfterImage.FeintConfusion.class) != null){
			enemySeen = enemyInFOV;
			spend( TICK );
			return true;
		}

		AiState curState = state;
		float chessCooldownBefore = cooldown();
		boolean result = state.act( enemyInFOV, justAlerted );

		//地牢对弈：远程怪/技能怪在可见时会“先放弹道、返回 false、等动画回调再结算并 spend”。
		//原版靠玩家回合的唤醒节奏不会重入；对弈战斗时钟每帧推进，若不在这里预扣时间，
		//同一单位会在动画完成前被反复选中，出现同一帧无数飞弹。预扣后由 spend() 吃掉回调那次。
		if (chessUnit != null && !result && cooldown() == chessCooldownBefore) {
			chessPreSpentAction = true;
			super.spend( Math.max( 0.5f, attackDelay() ) );
		}

		//if we just swapped into hunting, this gets processed again
		processSwarmIntel(enemyInFOV && state == curState);

		//for updating hero FOV
		if (buff(PowerOfMany.PowerBuff.class) != null){
			Dungeon.level.updateFieldOfView( this, fieldOfView );
			GameScene.updateFog(pos, viewDistance+(int)Math.ceil(speed()));
		}

		return result;
	}

	private float timeSeenAt = Float.MAX_VALUE;

	protected void processSwarmIntel( boolean enemyInFOV ){
		if (alignment == Alignment.ENEMY && state == HUNTING
				&& Dungeon.isChallenged(Challenges.SWARM_INTELLIGENCE)
				&& enemyInFOV && enemy != null && enemy.alignment == Alignment.ALLY) {

			if (timeSeenAt >= now()){
				timeSeenAt = now()-1; //starts at 2
			}

			int range = swarmAlertRange();
			for (Mob mob : Dungeon.level.mobs) {
				if (mob.alignment == Alignment.ENEMY
						&& mob.paralysed <= 0
						&& Dungeon.level.distance(pos, mob.pos) <= range
						&& mob.state != mob.HUNTING) {
					mob.beckon(	enemy.pos);
				}
			}
			Buff.affect( Dungeon.hero, SwarmIntelTracker.class );
		} else {
			timeSeenAt = Float.MAX_VALUE;
		}
	}

	public int swarmAlertRange(){
		int range = 2*(int)Math.max(now() - timeSeenAt, 0);
		return (int)GameMath.gate(0, range, 12);
	}

	@Override
	public void fixTime(float decrement) {
		if (swarmAlertRange() > 0){
			timeSeenAt -= decrement;
		}
		super.fixTime(decrement);
	}

	//FIXME this is sort of a band-aid correction for allies needing more intelligent behaviour
	protected boolean intelligentAlly = false;
	
	/** 供外部模块查询当前索敌目标（enemy 为 protected；亡灵灯笼[亡爆光明]需要读取）。 */
	public Char enemyTarget() {
		return enemy;
	}

	/** 宝可梦模式·石像鬼：每个正在索敌自身的敌人使防御区间上下限各 +1。 */
	@Override
	public int drRoll(){
		int dr = super.drRoll();
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			ensurePokeProfile();
			if (!hasPokeTrait( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.STONE_GARGOYLE )) return dr;
			int bonus = 0;
			if (Dungeon.level != null){
				for (Mob mob : Dungeon.level.mobs){
					if (mob != this && mob.isAlive() && mob.alignment == Alignment.ENEMY
							&& mob.enemyTarget() == this) bonus++;
				}
			}
			dr += bonus;
		}
		return dr;
	}

	/** 视野安全读取：坐标非法/视野未初始化时按不可见处理，避免越界崩溃。 */
	private boolean inFov(Char ch) {
		return ch != null && fieldOfView != null && ch.pos >= 0
				&& ch.pos < fieldOfView.length && fieldOfView[ch.pos];
	}

	protected Char chooseEnemy() {

		//宝可梦模式（玩家 2026-11-09 口径）：只要还有存活宠物，敌方只索敌宠物，绝不选英雄；
		//宠物全部死亡后才回落到原版逻辑（此时英雄可以反击）。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& alignment == Alignment.ENEMY
				&& Dungeon.level != null) {
			Mob pet = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.activePet();
			if (pet != null && pet.isAlive()) {
				if (fieldOfView != null && pet.pos >= 0 && pet.pos < fieldOfView.length
						&& fieldOfView[pet.pos] && pet.invisible <= 0) {
					state = HUNTING;
					return pet;
				}
				//宠物在场但不在视野内：原地游荡，不去打英雄
				return null;
			}
		}

		//克苏鲁召唤物·归巢（T4）：前 3 回合无视英雄，只朝 BOSS 聚拢
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuBeacon.class ) != null) {
			state = WANDERING;
			Cthulhu boss = Cthulhu.find( Dungeon.level );
			if (boss != null && target != boss.pos) {
				target = boss.pos;
				path = null;   //丢弃旧路径，避免沿上一次索敌的路线先跑一段
			}
			return null;
		}

		Dread dread = buff( Dread.class );
		if (dread != null) {
			Char source = (Char)Actor.findById( dread.object );
			if (source != null) {
				return source;
			}
		}

		Terror terror = buff( Terror.class );
		if (terror != null) {
			Char source = (Char)Actor.findById( terror.object );
			if (source != null) {
				return source;
			}
		}
		
		//if we are an alert enemy, auto-hunt a target that is affected by aggression, even another enemy
		if ((alignment == Alignment.ENEMY || buff(Amok.class) != null ) && state != PASSIVE && state != SLEEPING) {
			if (enemy != null && enemy.buff(StoneOfAggression.Aggression.class) != null){
				state = HUNTING;
				return enemy;
			}
			for (Char ch : Actor.chars()) {
				if (ch != this && fieldOfView != null && fieldOfView[ch.pos] &&
						ch.buff(StoneOfAggression.Aggression.class) != null) {
					state = HUNTING;
					return ch;
				}
			}
		}

		//Prison riot: prefer a visible rival faction, preserving fear, aggression and amok above.
		if (state != SLEEPING && state != PASSIVE && state != FLEEING && buff(Amok.class) == null) {
			Mob riotOpponent = com.shatteredpixel.shatteredpixeldungeon.levels.features.PrisonRiot.opponent(this);
			if (riotOpponent != null) {
				state = HUNTING;
				return riotOpponent;
			}
		}

		//find a new enemy if..
		boolean newEnemy = false;
		//we have no enemy, or the current one is dead/missing
		if ( enemy == null || !enemy.isAlive() || !Actor.chars().contains(enemy) || state == WANDERING) {
			newEnemy = true;
		//We are amoked and current enemy is the hero
		} else if (buff( Amok.class ) != null && enemy == Dungeon.hero) {
			newEnemy = true;
		//We are charmed and current enemy is what charmed us
		} else if (buff(Charm.class) != null && buff(Charm.class).object == enemy.id()) {
			newEnemy = true;
		}

		//additionally, if we are an ally, find a new enemy if...
		if (!newEnemy && alignment == Alignment.ALLY){
			//current enemy is also an ally
			if (enemy.alignment == Alignment.ALLY){
				newEnemy = true;
			//current enemy is invulnerable
			} else if (enemy.isInvulnerable(getClass())){
				newEnemy = true;
			}
		}

		//召唤物戒指·重组：当前目标为凝滞中的宠物史莱姆 → 重新选目标（选不到则回待机）
		if (!newEnemy && isReassemblingPetSlime(enemy)){
			newEnemy = true;
		}

		if ( newEnemy ) {

			HashSet<Char> enemies = new HashSet<>();

			//if we are amoked...
			if ( buff(Amok.class) != null) {
				//try to find an enemy mob to attack first.
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ENEMY && mob != this
							&& inFov(mob) && mob.invisible <= 0) {
						enemies.add(mob);
					}
				
				if (enemies.isEmpty()) {
					//try to find ally mobs to attack second.
					for (Mob mob : Dungeon.level.mobs)
						if (mob.alignment == Alignment.ALLY && mob != this
								&& inFov(mob) && mob.invisible <= 0
								&& !isChessBenchUnit(mob)) {
							enemies.add(mob);
						}
					
					if (enemies.isEmpty()) {
						//try to find the hero third
						if (Dungeon.hero != null && inFov(Dungeon.hero) && Dungeon.hero.invisible <= 0) {
							enemies.add(Dungeon.hero);
						}
					}
				}
				
			//if we are an ally...
			} else if ( alignment == Alignment.ALLY ) {
				//look for hostile mobs to attack
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ENEMY && inFov(mob)
							&& mob.invisible <= 0 && !mob.isInvulnerable(getClass()))
						//do not target passive mobs
						//intelligent allies also don't target mobs which are wandering or asleep
						if (mob.state != mob.PASSIVE &&
								(!intelligentAlly || (mob.state != mob.SLEEPING && mob.state != mob.WANDERING))) {
							enemies.add(mob);
						}
				
			//if we are an enemy...
			} else if (alignment == Alignment.ENEMY) {
				//look for ally mobs to attack
				for (Mob mob : Dungeon.level.mobs)
					if (mob.alignment == Alignment.ALLY && inFov(mob) && mob.invisible <= 0
							&& !isReassemblingPetSlime(mob)   //召唤物戒指·重组：不索敌凝滞中的宠物史莱姆
							&& !isChessBenchUnit(mob))        //地牢之弈：备战席单位不参战、不被索敌
						enemies.add(mob);

				//and look for the hero
				if (Dungeon.hero != null && inFov(Dungeon.hero) && Dungeon.hero.invisible <= 0) {
					enemies.add(Dungeon.hero);
				}
				
			}

			//do not target anything that's charming us
			Charm charm = buff( Charm.class );
			if (charm != null){
				Char source = (Char)Actor.findById( charm.object );
				if (source != null && enemies.contains(source) && enemies.size() > 1){
					enemies.remove(source);
				}
			}

			//neutral characters in particular do not choose enemies.
			if (enemies.isEmpty()){
				return null;
			} else {
				//go after the closest potential enemy, preferring enemies that can be reached/attacked, and the hero if two are equidistant
				PathFinder.buildDistanceMap(pos, Dungeon.findPassable(this, pathPassable(), fieldOfView, true));
				Char closest = null;
				int closestDist = Integer.MAX_VALUE;

				for (Char curr : enemies){
					int currDist = Integer.MAX_VALUE;
					//we aren't trying to move into the target, just toward them
					for (int i : PathFinder.NEIGHBOURS8){
						int cell = curr.pos + i;
						//地图边缘（尤其地牢之弈底行备战席）的邻格会超出 PathFinder.distance，
						//越界邻格直接跳过，避免 act() 抛异常导致回合不推进、整局卡死
						if (cell < 0 || cell >= PathFinder.distance.length) continue;
						if (PathFinder.distance[cell] < currDist){
							currDist = PathFinder.distance[cell];
						}
					}
					if (closest == null){
						closest = curr;
						closestDist = currDist;
					} else if (canAttack(closest) && !canAttack(curr)){
						continue;
					} else if ((canAttack(curr) && !canAttack(closest))
							|| (currDist < closestDist)){
						closest = curr;
					} else if ( curr == Dungeon.hero &&
							(currDist == closestDist) || (canAttack(curr) && canAttack(closest))){
						closest = curr;
					}
				}
				//if we were going to target the hero, but an afterimage exists, target that instead
				if (closest == Dungeon.hero){
					for (Char ch : enemies){
						if (ch instanceof Feint.AfterImage){
							closest = ch;
							break;
						}
					}
				}

				return closest;
			}

		} else
			return enemy;
	}

	/** 召唤物戒指·重组：凝滞中的宠物不被索敌。 */
	private static boolean isReassemblingPetSlime( Char ch ){
		return (ch instanceof PetSlime && ((PetSlime) ch).isReassembling())
				|| (ch instanceof PetPiranhaPlant && ((PetPiranhaPlant) ch).isReassembling())
				|| (ch instanceof PetGululu && ((PetGululu) ch).isReassembling());
	}

	/** 地牢之弈备战席单位：只展示/合成、不参战，不能被索敌（底行格子会让邻格索引越界）。 */
	protected static boolean isChessBenchUnit( Mob mob ){
		return mob != null
				&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
				&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell( mob.pos );
	}
	
	@Override
	public boolean add( Buff buff ) {
		//普通决斗免疫负面效果；棋盘战斗保留棋子的控制、毒和灼烧。
		if (duelTeam >= 0 && buff != null && buff.type == Buff.buffType.NEGATIVE) {
			if (chessUnit == null || !dueling
					|| !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
					|| buff instanceof AllyBuff) return false;
		}
		if (super.add( buff )) {
			if (buff instanceof Amok || buff instanceof AllyBuff) {
				state = HUNTING;
			} else if (buff instanceof Terror || buff instanceof Dread) {
				state = FLEEING;
			} else if (buff instanceof Sleep) {
				state = SLEEPING;
				postpone(Sleep.SWS);
			}
			// 小熊 3★：每次受到控制减少 2 回合咆哮剩余冷却
			if (this instanceof Bear && chessUnit != null && chessUnit.star >= 3 && buff != null
					&& (buff instanceof Frost || buff instanceof Paralysis || buff instanceof Roots
					|| buff instanceof Vertigo || buff instanceof Charm || buff instanceof Terror
					|| buff instanceof Dread
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple
					|| buff instanceof Sleep || buff instanceof MagicalSleep || buff instanceof Blindness
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence)) {
				((Bear) this).onChessControlReceived();
			}
			return true;
		}
		return false;
	}
	
	/**
	 * 是否 BOSS / 次级BOSS：沉默对其无效（玩家口径 2026-12-01）。
	 * 主 BOSS 另有 BossHealthBar/CityBoss 兜底，本方法用于没上血条的次级BOSS。
	 */
	public boolean isBossMob() {
		return false;
	}

	/**
	 * 次级BOSS（库房：宝库守卫机器人 / 亡灵女王）特性：
	 * 1 格内无玩家时免疫控制类效果，避免被远程风筝无限控场。
	 * 控制类口径与「霸体」一致：沉睡/魔法睡眠/冰冻/眩晕/魅惑/麻痹/缠绕。
	 * 玩家贴身 1 格内时照常生效（近身控场流仍有空间）。
	 */
	protected boolean vaultMinibossControlImmune( Class effect ) {
		if ( effect == null || Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null ) {
			return false;
		}
		//切比雪夫距离≤1 = 贴身（含斜角）
		if ( Dungeon.level.distance( pos, Dungeon.hero.pos ) <= 1 ) {
			return false;
		}
		return Sleep.class.isAssignableFrom( effect )
				|| MagicalSleep.class.isAssignableFrom( effect )
				|| Frost.class.isAssignableFrom( effect )
				|| Vertigo.class.isAssignableFrom( effect )
				|| Charm.class.isAssignableFrom( effect )
				|| Paralysis.class.isAssignableFrom( effect )
				|| Roots.class.isAssignableFrom( effect );
	}

	/**
	 * 次级BOSS沉睡苏醒（2026-10-28 用户新增）：
	 * 沉睡最多 12 回合自动苏醒；或周围 1 格内察觉到隐身单位时立即醒来。
	 * detected != null 表示察觉到的隐身单位，醒来后直接索敌其位置；否则改为随机游荡。
	 * 由 MagicalSleep.act() 调用（Buff 与 Mob 不同包，无法直接改 state/target）。
	 */
	public void minibossWake( Char detected ) {
		if (state != SLEEPING) return;
		if (detected != null) {
			enemySeen = true;
			state = HUNTING;
			target = detected.pos;
		} else {
			state = WANDERING;
			target = Dungeon.level != null ? Dungeon.level.randomDestination( this ) : -1;
		}
	}

	@Override
	public boolean remove( Buff buff ) {
		if (super.remove( buff )) {
			if (state == FLEEING && ((buff instanceof Terror && buff(Dread.class) == null)
					|| (buff instanceof Dread && buff(Terror.class) == null))) {
				if (enemySeen) {
					sprite.showStatus(CharSprite.WARNING, Messages.get(this, "rage"));
					state = HUNTING;
				} else {
					state = WANDERING;
				}
			}
			return true;
		}
		return false;
	}
	
	protected boolean canAttack( Char enemy ) {
		//悟心之拳·无我：无法索敌/攻击玩家
		if (enemy == Dungeon.hero && buff(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistNoSelf.class) != null) {
			return false;
		}
		if (Dungeon.level.adjacent( pos, enemy.pos )){
			return true;
		}
		int extraReach = chessExtraReach();
		if (extraReach > 0 && Dungeon.level.distance( pos, enemy.pos ) <= 1 + extraReach) {
			com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica ray =
					new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica( pos, enemy.pos,
							com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.STOP_TARGET
									| com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.STOP_SOLID );
			if (ray.collisionPos != null && ray.collisionPos == enemy.pos) {
				return true;
			}
		}
		for (ChampionEnemy buff : buffs(ChampionEnemy.class)){
			if (buff.canAttackWithExtraReach( enemy )){
				return true;
			}
		}
		return false;
	}

	/** 地牢之弈装备提供的额外攻击距离（长鞭 +1 / 盈能火炮 +2）。 */
	protected int chessExtraReach() {
		ChessKit kit = ChessKit.of(this);
		return kit == null ? 0 : kit.extraReach(this);
	}

	/**
	 * 观察者模式：给英雄 AI 的公开转发，只用来判「这只怪是不是远程怪」。
	 *
	 * 口径：基类的 canAttack 要求相邻，远程怪（Scorpio/Eye/Shaman/Warlock…）自己重写成弹道打线。
	 * 所以「不贴脸时还能攻击」== 远程，不用维护怪名单，新怪自动适用。
	 * canAttack 是 protected 且本类在 actors.mobs 包，actors.hero 的 HeroAI 够不着，才需要这一层。
	 */
	public boolean canAttackAtDistance( Char enemy ) {
		return canAttack( enemy );
	}

	/**
	 * 拆包神器布置的陷阱对怪物不可见：该格对敌方怪物当作普通地板。
	 * 只认 active 的陷阱（已激发的陷阱地形已变回 INACTIVE_TRAP，不应再参与判定）。
	 */
	private boolean isHiddenTrapForMobs( int cell ){
		if (alignment != Alignment.ENEMY || Dungeon.level.traps == null) return false;
		Trap t = Dungeon.level.traps.get(cell);
		return t != null && t.active && t.hiddenFromMobs;
	}

	/**
	 * 敌方怪物的寻路掩码：把「对怪物不可见」的陷阱格补回可通行，
	 * 怪物便会直接踩过去（踩中后由 Level.pressCell 正常触发陷阱）。
	 * 没有这类陷阱时直接复用关卡掩码，不产生额外分配；不影响英雄与友军。
	 */
	private boolean[] pathPassable(){
		if (alignment != Alignment.ENEMY || Dungeon.level.traps == null){
			return Dungeon.level.passable;
		}

		boolean[] pass = null;
		for (int cell : Dungeon.level.traps.keyArray()){
			Trap t = Dungeon.level.traps.get(cell);
			if (t != null && t.active && t.hiddenFromMobs){
				if (pass == null) pass = Dungeon.level.passable.clone();
				pass[cell] = true;
			}
		}
		return pass == null ? Dungeon.level.passable : pass;
	}

	private boolean cellIsPathable( int cell ){
		if (!Dungeon.level.passable[cell]){
			if (flying || buff(Amok.class) != null){
				if (!Dungeon.level.avoid[cell]){
					return false;
				}
			} else if (!isHiddenTrapForMobs(cell)){
				return false;
			}
		}
		if (Char.hasProp(this, Char.Property.LARGE) && !Dungeon.level.openSpace[cell]){
			return false;
		}
		//无碰撞体积单位（NO_COLLISION，如炸弹小人）不阻挡移动：与寻路层面 Dungeon.findPassable 口径一致
		//机关师·沙袋建筑（F2）：飞行单位无视沙袋，可直接越过其所在格
		Char blocker = Actor.findBlockingChar(cell);
		if (blocker != null
				&& !(flying && blocker instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag)){
			return false;
		}

		return true;
	}

	protected boolean getCloser( int target ) {
		
		if (rooted || target == pos || !Dungeon.level.insideMap(target)) {
			return false;
		}

		int step = -1;

		if (Dungeon.level.adjacent( pos, target )) {

			path = null;

			if (cellIsPathable(target)) {
				step = target;
			}

		} else {

			boolean newPath = false;
			float longFactor = state == WANDERING ? 2f : 1.33f;
			//scrap the current path if it's empty, no longer connects to the current location
			//or if it's quite inefficient and checking again may result in a much better path
			//mobs are much more tolerant of inefficient paths if wandering
			if (path == null || path.isEmpty()
					|| !Dungeon.level.adjacent(pos, path.getFirst())
					|| path.size() > longFactor*Dungeon.level.distance(pos, target))
				newPath = true;
			else if (path.getLast() != target) {
				//if the new target is adjacent to the end of the path, adjust for that
				//rather than scrapping the whole path.
				if (Dungeon.level.adjacent(target, path.getLast())) {
					int last = path.removeLast();

					if (path.isEmpty()) {

						//shorten for a closer one
						if (Dungeon.level.adjacent(target, pos)) {
							path.add(target);
						//extend the path for a further target
						} else {
							path.add(last);
							path.add(target);
						}

					} else {
						//if the new target is simply 1 earlier in the path shorten the path
						if (path.getLast() == target) {

						//if the new target is closer/same, need to modify end of path
						} else if (Dungeon.level.adjacent(target, path.getLast())) {
							path.add(target);

						//if the new target is further away, need to extend the path
						} else {
							path.add(last);
							path.add(target);
						}
					}

				} else {
					newPath = true;
				}

			}

			//checks if the next cell along the current path can be stepped into
			if (!newPath) {
				int nextCell = path.removeFirst();
				if (!cellIsPathable(nextCell)) {

					newPath = true;
					//If the next cell on the path can't be moved into, see if there is another cell that could replace it
					if (!path.isEmpty()) {
						for (int i : PathFinder.NEIGHBOURS8) {
							if (Dungeon.level.adjacent(pos, nextCell + i) && Dungeon.level.adjacent(nextCell + i, path.getFirst())) {
								if (cellIsPathable(nextCell+i)){
									path.addFirst(nextCell+i);
									newPath = false;
									break;
								}
							}
						}
					}
				} else {
					path.addFirst(nextCell);
				}
			}

			//generate a new path
			if (newPath) {
				boolean[] pathPass = pathPassable();
				//If we aren't hunting, always take a full path
				PathFinder.Path full = Dungeon.findPath(this, target, pathPass, fieldOfView, true);
				if (state != HUNTING && state != INVESTIGATING){
					path = full;
				} else {
					//otherwise, check if other characters are forcing us to take a very slow route
					// and don't try to go around them yet in response, basically assume their blockage is temporary
					PathFinder.Path ignoreChars = Dungeon.findPath(this, target, pathPass, fieldOfView, false);
					if (ignoreChars != null && (full == null || full.size() > 2*ignoreChars.size())){
						//check if first cell of shorter path is valid. If it is, use new shorter path. Otherwise do nothing and wait.
						path = ignoreChars;
						if (!cellIsPathable(ignoreChars.getFirst())) {
							return false;
						}
					} else {
						path = full;
					}
				}
			}

			if (path != null) {
				step = path.removeFirst();
			} else {
				return false;
			}
		}
		if (step != -1) {
			move( step );
			return true;
		} else {
			return false;
		}
	}
	
	protected boolean getFurther( int target ) {
		if (rooted || target == pos) {
			return false;
		}
		
		int step = Dungeon.flee( this, target, pathPassable(), fieldOfView, true );
		if (step != -1) {
			move( step );
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void move(int step, boolean travelling) {
		int prevPos = pos;
		super.move(step, travelling);
		if (pos != prevPos) {
			com.shatteredpixel.shatteredpixeldungeon.ChessNewGear.onMove(this, prevPos);
			com.shatteredpixel.shatteredpixeldungeon.ChessNewGear.onMove(this, pos);
		}
		if (usingStealthGamePlay
				&& travelling
				&& !sprite.visible
				&& Dungeon.level.distance(pos, Dungeon.hero.pos) <= 6){
			if (state == HUNTING){
				WandOfBlastWave.BlastWave.blast(pos, 1f, 0xFF0000);
			} else if (state == INVESTIGATING){
				WandOfBlastWave.BlastWave.blast(pos, 1f, 0xFF8800);
			} else {
				WandOfBlastWave.BlastWave.blast(pos, 1f);
			}
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (Dungeon.hero.buff(TimekeepersHourglass.timeFreeze.class) != null
				|| Dungeon.hero.buff(Swiftthistle.TimeBubble.class) != null)
			sprite.add( CharSprite.State.PARALYSED );
	}
	
	public float attackDelay() {
		float delay = 1f;
		ChessKit kit = ChessKit.of(this);
		if (kit != null) delay /= kit.attackMultiplier(this);
		if ( buff(Adrenaline.class) != null) delay /= 1.5f;
		//矮人魔导师·激素：被施加激素的召唤物攻速 +25%
		if ( buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HormoneBuff.class) != null) delay /= 1.25f;
		//变怪物挑战·吸血蝙蝠·音速攻击：1范围内友军攻速 ×1.5/×2（持续3回合）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.VampireSonicAlly sonic =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.VampireSonicAlly.class);
		if (sonic != null) delay /= Math.max( 1f, sonic.mult );
		//怪物词条·攻速增幅：攻击延迟 ÷倍率
		delay /= com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.attackSpeedMultiplier(this);
		//宝可梦模式·性格攻速
		delay *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.attackDelayMultiplier( this );
		//2026-12-10 地牢之奕·加速时刻：全场棋子攻速 ×2（第 150 回合起，持续到战斗结束）
		if ( buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ChessAccelerated.class) != null) {
			delay /= 2f;
		}
		float pucciField = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.gravityFieldSpeedMultiplier( this );
		if (pucciField < 0.999f) {
			delay /= pucciField;
		}
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.attackCap(this,delay);
	}
	
	protected void spendRangedAttack(float standardDelay) {
		ChessKit kit = ChessKit.of(this);
		spend(kit == null ? standardDelay : standardDelay / kit.attackMultiplier(this));
	}

	protected boolean doAttack( Char enemy ) {
		
		if (sprite != null && sprite.alive && sprite.parent != null
				&& (sprite.visible || (enemy != null && enemy.sprite != null && enemy.sprite.visible))) {
			sprite.attack( enemy.pos );
			return false;
			
		} else {
			chessKeepInvisAfterAttack = false;
			attack( enemy );
			if (!chessKeepInvisAfterAttack) Invisibility.dispel(this);
			chessKeepInvisAfterAttack = false;
			//困惑之眼：每次攻击后重掷攻速；本次攻击后的等待使用强制值
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.onAttack( this );
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.forcedDelay( this, attackDelay() ) );
			return true;
		}
	}
	
	@Override
	public void onAttackComplete() {
		chessKeepInvisAfterAttack = false;
		attack( enemy );
		if (!chessKeepInvisAfterAttack) Invisibility.dispel(this);
		chessKeepInvisAfterAttack = false;
		//困惑之眼：每次攻击后重掷攻速；本次攻击后的等待使用强制值
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.onAttack( this );
		spend( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye.forcedDelay( this, attackDelay() ) );
		super.onAttackComplete();
	}
	
	@Override
	public int defenseSkill( Char enemy ) {
		//牢笼天赋（2026-11-14）：被牢笼禁锢的单位防御值归零（无论是否被偷袭）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.CageBuff.class) != null) {
			return 0;
		}
		if (buff(GuidingLight.Illuminated.class) != null && Dungeon.hero.heroClass == HeroClass.CLERIC){
			//if the attacker is the cleric, they must be using a weapon they have the str for
			if (enemy instanceof Hero){
				Hero h = (Hero) enemy;
				if (!(h.belongings.attackingWeapon() instanceof Weapon)
						|| ((Weapon) h.belongings.attackingWeapon()).STRReq() <= h.STR()){
					return 0;
				}
			} else {
				return 0;
			}
		}

		if ( !surprisedBy(enemy)
				&& paralysed == 0
				&& !(alignment == Alignment.ALLY && enemy == Dungeon.hero)) {
			return this.defenseSkill;
		} else {
			return 0;
		}
	}

	//==================== 灵视属性面板钩子 ====================
	//默认返回 null：属性面板会用"区间捕获"直接调用 damageRoll()/drRoll() 取得精确区间（不消耗随机数）。
	//若某个怪物的 damageRoll()/drRoll() 中带有状态副作用，或返回值分段变化，
	//必须覆写以下方法并给出纯函数的区间实现，避免查看属性时改变战斗行为。
	public int[] displayDamageRange(){
		return null;
	}

	public int[] displayDefenseRange(){
		return null;
	}

	/** 怪物词条·盾牌增幅钩子：使用 ShieldPool 的盾牌单位覆写返回其盾池；默认无。 */
	public ShieldPool shieldPool(){
		return null;
	}

	/**
	 * 本次近战攻击是否被完全格挡（护盾/完美格挡）。
	 * 由 Weapon.proc 读取，用于抑制该次攻击的附魔/词条附伤；
	 * 默认沿用 ShieldPool 的“盾牌完全格挡”标记，特殊格挡怪可覆写。
	 */
	public boolean meleeFullyBlockedThisAttack(){
		ShieldPool pool = shieldPool();
		return pool != null && pool.meleeBlockedThisAttack();
	}
	//========================================================
	
	@Override
	public int defenseProc( Char enemy, int damage ) {
		
		if (enemy instanceof Hero
				&& ((Hero) enemy).belongings.attackingWeapon() instanceof MissileWeapon){
			Statistics.thrownAttacks++;
			Badges.validateHuntressUnlock();
		}
		
		if (surprisedBy(enemy)) {
			Statistics.sneakAttacks++;
			Badges.validateRogueUnlock();
			//TODO this is somewhat messy, it would be nicer to not have to manually handle delays here
			// playing the strong hit sound might work best as another property of weapon?
			if (Dungeon.hero.belongings.attackingWeapon() instanceof SpiritBow.SpiritArrow
				|| Dungeon.hero.belongings.attackingWeapon() instanceof Dart){
				Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_STRONG, 0.125f);
			} else {
				Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
			}
			if (enemy.buff(Preparation.class) != null) {
				Wound.hit(this);
			} else {
				Surprise.hit(this);
			}
		}

		//if attacked by something else than current target, and that thing is closer, switch targets
		//or if attacked by target, simply update target position
		if (state != FLEEING) {
			if (state != HUNTING) {
				aggro(enemy);
				target = enemy.pos;
			} else {
				recentlyAttackedBy.add(enemy);
			}
		}

		if (buff(SoulMark.class) != null) {
			int restoration = Math.min(damage, HP+shielding());
			
			//physical damage that doesn't come from the hero is less effective
			if (enemy != Dungeon.hero){
				restoration = Math.round(restoration * 0.4f*Dungeon.hero.pointsInTalent(Talent.SOUL_SIPHON)/3f);
			}
			if (restoration > 0) {
				Buff.affect(Dungeon.hero, Hunger.class).affectHunger(restoration*Dungeon.hero.pointsInTalent(Talent.SOUL_EATER)/3f);

				if (Dungeon.hero.HP < Dungeon.hero.HT && !DyingCounterShield.healingBlocked(Dungeon.hero)) {
					int heal = (int)Math.ceil(restoration * 0.4f);
					Dungeon.hero.HP = Math.min(Dungeon.hero.HT, Dungeon.hero.HP + heal);
					Dungeon.hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
				}
			}
		}

		return super.defenseProc(enemy, damage);
	}

	@Override
	public float speed() {
		float s = super.speed() * AscensionChallenge.enemySpeedModifier(this)
				* com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.moveSpeedMultiplier(this);
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RoyalRatRallyBuff.speedMultiplier( this );
		//宝可梦模式野怪特性：迟钝/蓄能改变行动速度（宠物走 TamedMob 自己的逻辑）
		if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
			s *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildMonsterTraits.speedMultiplier( this );
		}
		//宝可梦模式·性格移速
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.moveSpeedMultiplier( this );
		//苍蝇·加速飞行
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.speedMultiplier( this );
		//豺狼巡查·迅捷步伐
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff.speedMultiplier( this );
		//吐泥减速
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MudSlowBuff.speedMultiplier( this );
		//临时穿戴护甲·移速词条
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff.speedMultiplier( this );
		//小熊咆哮·移速增幅
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BearRoar.speedMultiplier( this );
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.moveCap(this,s);
	}

	public final boolean surprisedBy( Char enemy ){
		return surprisedBy( enemy, true);
	}

	public boolean surprisedBy( Char enemy, boolean attacking ){
		return enemy == Dungeon.hero
				&& (enemy.invisible > 0 || !enemySeen || (fieldOfView != null && fieldOfView.length == Dungeon.level.length() && !fieldOfView[enemy.pos]))
				&& (!attacking || enemy.canSurpriseAttack());
	}

	//whether the hero should interact with the mob (true) or attack it (false)
	public boolean heroShouldInteract(){
		return alignment != Alignment.ENEMY && buff(Amok.class) == null;
	}

	public void aggro( Char ch ) {
		if (chessLockBlocks(ch)) return;
		enemy = ch;
		if (state != PASSIVE){
			state = HUNTING;
		}
	}

	public void clearEnemy(){
		enemy = null;
		enemySeen = false;
		if (state == HUNTING) state = WANDERING;
	}
	
	public boolean isTargeting( Char ch){
		return enemy == ch;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//2026-12-07：备战席单位不参战，免疫一切伤害（仅地牢对弈关卡内生效，防止误伤普通地牢 pos∈[197,205]）
		if (isChessBenchUnit(this)) return;

		if (dmg > 0 && buff(com.shatteredpixel.shatteredpixeldungeon.items.pokemon.Lure.class) != null)
			buff(com.shatteredpixel.shatteredpixeldungeon.items.pokemon.Lure.class).detach();

		//赌徒房决斗：只承受"对方阵营决斗者"的伤害；被玩家/其他单位攻击则显示"免疫"
		if (duelTeam >= 0 && duelDamageBlocked( this, src )){
			if (src == Dungeon.hero && sprite != null){
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( Mob.class, "duel_immune" ) );
			}
			return;
		}

		if (dmg > 0 && dueling && chessUnit != null && chessUnit.kind == ChessUnit.KIND_FETID_RAT
				&& DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE
				&& FetidRat.absorbs(src)) {
			heal(dmg);
			return;
		}

		//临时穿戴护甲·伤害减免词条
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.reduceDamage( this, dmg );
		if (!isInvulnerable(src.getClass())) {
			if (state == SLEEPING) {
				state = WANDERING;
			}
			if (!(src instanceof Corruption) && state != FLEEING) {
				if (state != HUNTING) {
					alerted = true;
					//assume the hero is hitting us in these common cases
					if (src instanceof Wand || src instanceof ClericSpell || src instanceof ArmorAbility) {
						aggro(Dungeon.hero);
						target = Dungeon.hero.pos;
					}
				} else {
					//护送任务追击怪（当前 enemy 为落难村民）：被任何单位攻击时立即转为反击该攻击者，
					//而不是死盯村民（村民存活时 chooseEnemy 永远返回村民，原逻辑不会换目标）
					if (enemy instanceof VillagerRefugee) {
						Char attacker = null;
						if (src instanceof Char) {
							attacker = (Char) src;
						} else if (src instanceof Wand || src instanceof ClericSpell || src instanceof ArmorAbility) {
							attacker = Dungeon.hero;
						}
						if (attacker != null && attacker != this && attacker != enemy
								&& attacker.isAlive() && alignment != attacker.alignment) {
							aggro(attacker);
							target = attacker.pos;
						}
					} else if (src instanceof Wand || src instanceof ClericSpell || src instanceof ArmorAbility
							|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic) {
						recentlyAttackedBy.add(Dungeon.hero);
					}
				}
			}
		}
		
		//地牢之弈伤害/抗伤统计（2026-12-07）：只统计战斗阶段的棋子
		boolean chessStat = chessUnit != null
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
						== com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE;
		int chessHpBefore = HP;
		int chessShieldBefore = shielding();
		Char chessAttacker = chessStat ? (src instanceof Char ? (Char) src : lastHitAttacker) : null;
		ChessNewGear.Hit impact = null;
		if (chessStat && DungeonChessEventController.standalone()) {
			impact = ChessNewGear.Hit.consume(this, chessAttacker, src);
		}
		if (chessStat) {
			com.shatteredpixel.shatteredpixeldungeon.ChessStats.beginDamage(this, dmg, src);
			dmg = ChessKit.adjustChessHit(this, chessAttacker, src, dmg, impact != null && impact.magic);
			if (impact != null) dmg = impact.modify(this, (Mob) chessAttacker, dmg);
		}

		//2026-12-11 棋局坦克物理伤害减免：2~5 阶坦克基础及升星获得物理伤害减免（仅作用于物理伤害）
		if (chessUnit != null && dmg > 0 && !trueDamageFloat) {
			int tankDrPct = chessUnit.tankPhysicalDamageReductionPct();
			if (tankDrPct > 0 && isChessPhysicalDamage(src)) {
				dmg = Math.max(1, Math.round(dmg * (1f - tankDrPct / 100f)));
			}
		}

		ChessNewGear.Hit outer = chessImpact;
		chessImpact = impact;
		try {
			super.damage( dmg, src );
		} finally {
			chessImpact = outer;
			if (impact != null && impact.crit) critDamageFloat = false;
		}

		if (chessStat) {
			com.shatteredpixel.shatteredpixeldungeon.ChessStats.endDamage(
					this, chessHpBefore, chessShieldBefore, chessAttacker,
					com.shatteredpixel.shatteredpixeldungeon.ChessStats.typeOf(src));
			if (impact != null) impact.finish(this, (Mob) chessAttacker);
		}

		//盾击防反：姿态期间被敌方角色攻击 → 结束后立刻反击并击退
		if (isAlive() && src instanceof Char && ((Char)src).alignment != alignment){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
					.shieldBashCounter( this, (Char)src );
		}
	}
	
	
	@Override
	public void destroy() {
		
		super.destroy();

		//地牢对弈：棋子死亡不走击杀统计/图鉴/经验/掉落等全局结算
		if (chessUnit != null) {
			if (chessStar != null) {
				chessStar.killAndErase();
				chessStar = null;
			}
			if (Dungeon.level != null) {
				Dungeon.level.mobs.remove( this );
			}
			return;
		}
		
		Dungeon.level.mobs.remove( this );

		if (Dungeon.hero.buff(MindVision.class) != null){
			Dungeon.observe();
			GameScene.updateFog(pos, 2);
		}

		if (Dungeon.hero.isAlive()) {
			
			if (alignment == Alignment.ENEMY) {
				Statistics.enemiesSlain++;
				Badges.validateMonstersSlain();
				Statistics.qualifiedForNoKilling = false;
				Bestiary.setSeen(getClass());
				Bestiary.countEncounter(getClass());

				AscensionChallenge.processEnemyKill(this);
				
				//等级上限：经验地牢可突破至 35 级，则越级经验判定同步放宽（maxLvl 为原版每怪上限）
				int expLevelCap = Math.max(maxLvl, Dungeon.hero.maxLevel() - 1);
				int exp = Dungeon.hero.lvl <= expLevelCap ? EXP : 0;

				//during ascent, under-levelled enemies grant 10 xp each until level 30
				// after this enemy kills which reduce the amulet curse still grant 10 effective xp
				// for the purposes of on-exp effects, see AscensionChallenge.processEnemyKill
				if (Dungeon.hero.buff(AscensionChallenge.class) != null &&
						exp == 0 && maxLvl > 0 && EXP > 0 && Dungeon.hero.lvl < Hero.MAX_LEVEL){
					exp = Math.round(10 * spawningWeight());
				}

				//试炼之地（2026-10-31）：击杀额外经验（英雄 1~10 级每杀 +3，10 级以后每杀 +1）。
				//只在本模式生效且仅对实际获得经验的击杀追加，非试炼局恒为 0。
				if (exp > 0) {
					exp += com.shatteredpixel.shatteredpixeldungeon.TrialMode.killBonusExp();
				}

				//楼层切换/场景销毁期间英雄精灵会被置空（CharSprite.destroy → ch.sprite = null），
				//此时清理关卡怪物（如鼠王财产 clearIfExpired 清房）也会走到这里，不能弹经验飘字，
				//否则 showStatusWithIcon 空指针 → 切层失败反复崩溃（2026-11-16 修复）。
				if (exp > 0 && Dungeon.hero.sprite != null) {
					Dungeon.hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(exp), FloatingText.EXPERIENCE);
				}
				Dungeon.hero.earnExp(exp, getClass());
				//in the vault level we manually progress ring IDing. 5 enemies defeated to an ID
				if (exp == 0 && Dungeon.level instanceof VaultLevel){
					Item ring = Dungeon.hero.belongings.ring();
					if (ring != null){
						ring.onHeroGainExp(0.2f, Dungeon.hero);
					}
					Item misc = Dungeon.hero.belongings.misc();
					if (misc instanceof Ring){
						misc.onHeroGainExp(0.2f, Dungeon.hero);
					}
				}

				if (Dungeon.hero.subClass == HeroSubClass.MONK){
					Buff.affect(Dungeon.hero, MonkEnergy.class).gainEnergy(this);
				}
			}
		}
	}
	
	/**
	 * 附伤哨兵伤害源（火/毒元素附伤）归因到英雄本人；其余伤害源原样返回。
	 * 供 {@link #die(Object)} 与其它需要"是否玩家击杀"判定的单位复用。
	 */
	public static Object heroKillCause( Object cause ) {
		if (cause == com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource()
				|| cause == com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonDamageSource()) {
			return Dungeon.hero;
		}
		return cause;
	}

	/**
	 * 是否为"英雄阵营击杀"（归因口径，供击杀类天赋/武器效果/斗篷进化等统一判定）。
	 * <p>含：英雄本人 / 近战武器 / 武器附魔 / 法杖 / 诅咒 / 传奇魔法 / 锁链鞭打魔法
	 *  / **攻击特效伤害源**（词条圣剑打击·激光打击·冰冻斩击·毁灭陨石 / 血色斩击 / 火焰打击）
	 *  / 友方单位（召唤物、宠物等）。
	 * <p>2026-10-19 修复：旧白名单漏了 AffixCombatFuncs 的"攻击特效"伤害源，
	 * 导致圣剑打击等特效击杀时不触发 {@code onHeroAlignedKill} → 福星/心之钢/清晰头脑/黑暗收割等
	 * 全部叠层类天赋不叠层。
	 */
	public static boolean isHeroAlignedKillCause( Object cause ) {
		return cause == Dungeon.hero
				|| cause instanceof Weapon
				|| cause instanceof Weapon.Enchantment
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.LegendMagic
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.SynergyMagic
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.CrystalLaser
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.IceCannonMagic
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.ChainWhipMagic
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixMagicStrike
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixBloodStrike
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource
				|| (cause instanceof Char && ((Char) cause).alignment == Char.Alignment.ALLY);
	}

	@Override
	public void die( Object cause ) {

		//地牢对弈：棋子死亡只做最小清理（跳过掉落/经验/统计/天赋/BOSS 等全部全局钩子）。
		//2026-12-07：先走统一亡语入口（BOOM 僵尸爆炸/蕴魔机器人光幕等），再交给 ChessLoot 结算。
		if (chessUnit != null) {
			// 三星复制体在复制状态死亡时恢复原形态，而非直接阵亡
			if (chessUnit.mimicOriginalStar >= 3 && dueling && Dungeon.level != null && cause != Chasm.class) {
				chessUnit.endImitation();
				Doppelganger original = new Doppelganger();
				original.pos = pos;
				original.makeChessUnit(chessUnit);
				original.HT = original.HP = chessUnit.hp = chessUnit.kit.maxHealth(chessUnit);
				original.duelTeam = duelTeam;
				original.dueling = true;
				original.alignment = alignment;
				original.state = original.HUNTING;
				original.chessAffixApplied = true;
				Actor.remove(this);
				Dungeon.level.mobs.remove(this);
				if (sprite != null) sprite.killAndErase();
				destroy();
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add(original);
				if (original.sprite != null && original.sprite.visible) {
					original.sprite.showStatus(CharSprite.POSITIVE, "恢复原形!");
				}
				return;
			}
			if (!deathEffectTriggered
					&& cause != Chasm.class
					&& !Char.hasProp( this, Property.BOSS )
					&& this instanceof MobDeathEffect){
				deathEffectTriggered = true;
				((MobDeathEffect) this).onDeath( cause );
			}
			ChessKit.onCombatDeath(this, cause);
			ChessLoot.onDeath(this);
			super.die( cause );
			return;
		}

		//变怪物挑战·黑暗骑士兽人·腐化：本次是否为"英雄阵营击杀"（供 super.die 之后结算用）
		boolean mobFormHeroKilled = false;

		//（2026-11-27）以下全部击杀奖励/统计回调用 try 包裹：其中任何一处抛异常都不能阻断末尾的
		//super.die(cause)。否则单位会以 HP=0 的状态留在场上——不显示血条、再受击不掉血、
		//点击也无法攻击，即玩家反馈的「怪物无敌、血条消失、无法被攻击」。
		try {

		//统一亡语入口：BOSS 完全豁免，避免介入其阶段死亡/复活流程；
		//坠落死亡（Chasm）不触发亡语：尸体已坠入深渊，不应在崖边产生爆炸/毒雾/分裂等效果。
		if (!deathEffectTriggered
				&& cause != Chasm.class
				&& !Char.hasProp( this, Property.BOSS )
				&& this instanceof MobDeathEffect){
			deathEffectTriggered = true;
			((MobDeathEffect) this).onDeath( cause );
		}

		//宝可梦模式：宠物击杀时给宠物经验（用于等级/静电伤害）
		if (alignment == Alignment.ENEMY
				&& cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob){
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)cause).gainExp( EXP );
		}

		//词条挑战·陷阱大师：真实 BOSS 死亡后清除其布置的陷阱（镜像复制体死亡不清理）
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror(this)) {
			com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.onBossDeath(this);
		}

		//强化石：被强化怪物死亡时在尸点掉落对应的特异强化石
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.StoneEmpoweredBuff.onMobDied( this );

		//2026-11-03 新增挑战统一死亡挂点：暗星（初始怪传递链/召唤物遗产）+ 死亡倒计时（清怪判定）
		com.shatteredpixel.shatteredpixeldungeon.challenges.ChallengeFloorHooks.onMobDied( this );
		//2026-11-25 家园资源掉落：三模式初始怪低概率掉木/石/食/铁（每日上限只约束此来源）
		com.shatteredpixel.shatteredpixeldungeon.home.HomeDropHooks.onMobDied( this, cause );
		//悟心之拳·空无之拳：记录本层初始怪被击杀
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onMobDiedForVoidFist( this );

		//牢笼天赋（2026-11-14）：被缠绕的单位死亡时，剩余禁锢效果转移到 4 格内最近可见的非BOSS敌人
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.cageTransferOnDeath( this );

		//成就「百战屠神」（2026-11-08 玩家口径）：BOSS 死亡即计数。原来只在下方「英雄阵营击杀来源」
		//白名单里结算，宠物/炸弹/附加伤害/环境致死等路径会漏计；作弊局/观察者/镜像仍在 countBossSlain
		//内部排除（它还要求死者带 BOSS 标签且在目标清单里）。
		if (alignment == Alignment.ENEMY){
			com.shatteredpixel.shatteredpixeldungeon.Badges.countBossSlain( this );
		}

		if (cause == Chasm.class){
			//50% chance to round up, 50% to round down
			if (EXP % 2 == 1) EXP += Random.Int(2);
			EXP /= 2;
		}

		if (alignment == Alignment.ENEMY){
			//弓箭手任务：击杀统计（仅敌方单位；无进行中任务时内部直接返回，开销可忽略）
			//BOSS词条·增援：视作召唤物，不参与任务击杀计数（2026-10-12 用户口径：
			//含玩家击杀与 BOSS 死亡清场两条路径；与"无掉落无经验"口径一致）
			if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossReinforcementTag.class) == null){
				com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onMobKilled(this);
			}

			if (buff(Trap.HazardAssistTracker.class) != null){
				Statistics.hazardAssistedKills++;
				Badges.validateHazardAssists();
			}

			//亡灵术士：诅咒致死有几率掉落灵魂碎片（灵魂吞噬，每层上限）
			if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse.class) != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onCurseKill(this);
			}

			//亡灵术士·纳兹尔维嘉：诅咒的敌人死亡时爆炸（3×3 范围魔法伤害，新增设定 2026-10-11）
			if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse.class) != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onVikjaExplosionDeath(this);
			}

			//亡灵术士：亡灵召唤（维嘉，死于诅咒或黑暗法杖远程攻击时记录死亡点）
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onUndeadSummonDeath(Dungeon.hero, this, cause);

			//亡灵灯笼：3格内敌人死亡时吸收灵魂（+充能进度/+灵魂层数；精英单位翻倍）
			com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern.onEnemyKilled(this);

			//亡灵术士：女巫诅咒（女巫，死于诅咒或黑暗权杖远程攻击时回充能+命中强化）
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onWitchCurseKill(Dungeon.hero, this, cause);

			//传奇天赋：锻造器（击败 BOSS 后额外获得 1 升级卷轴，随后天赋失效）
			//词条挑战·镜像分裂：镜像复制体带 BOSS 属性，但击杀镜像不算击败 BOSS，跳过该结算
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror(this)) {
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onBossKilled(this);
				//超级饰品·BOSS宝箱：任意真实 BOSS 死亡时生成金宝箱 + 钥匙
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onBossDeath(this);
			}

			//亡灵术士：至暗之角（击杀主线 BOSS 后刷新至暗领域全部商品）
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror(this)) {
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onBossKilled(this);
			}

				//狂热信徒：吞噬（狂暴期间击杀敌人恢复锈蚀小刀充能）
				if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ZEALOT){
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onZealotKill(Dungeon.hero, this);
				}

				//狂热信徒：引爆（豪火球之术T4）——单位死于灼烧时在1范围生成火焰
				if (cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning){
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.FireballFuncs.onBurnDeath(this);
				}

				rollToDropLoot();

			//击杀归因：火/毒元素附伤（词条挑战）在武器命中链内直接造成伤害，其伤害源是全局哨兵
			//（AffixStats.FIRE/POISON_DAMAGE_SOURCE，分别为 Burning/Poison 的匿名实例）。
			//附伤击杀视作英雄本人击杀（归因到当前武器），使死亡之刃粹灵、金海盗弯刀、护甲击杀回充等
			//所有「英雄近战击杀」判定正常结算。仅替换本块使用的 killCause，不改原 cause
			//（原 cause 仍需保持为附伤哨兵，供块前「狂热信徒引爆 cause instanceof Burning」等判定使用）。
			Object killCause = heroKillCause( cause );

			//变怪物挑战·粘咕·腐蚀吞噬："敌人死于腐蚀"支路（腐蚀 DoT 致死不在下方英雄阵营白名单内，
			//单独补一条；实现内仅在死因为腐蚀时结算，与下方白名单内的调用不会重复）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onKillGooDevourByCorrosion( this, cause );

			//建筑单位（雪原冰块 / 冰冻食人鱼雕像 / 巨冰等，BuildingUnit 打上 Property.BUILDING）：
			//**整块"英雄阵营击杀"记账一律跳过**（玩家口径 2026-10-18「叠层类天赋不该对冰块生效」）。
			//本块由"伤害来源"判定是否算英雄击杀，**不看受害者的阵营**，所以中立建筑也会走进来：
			//叠层类天赋（心之钢击杀叠层 / 黑暗收割 / 福星 / 清晰头脑）、死亡之刃粹灵、元素精灵生机绽放、
			//亡灵术士乌鸦视野、鬼魂操控、狂暴战士斩首恐惧、原版夺命余势等都会在冰块上错误结算
			//（其中一部分内部自带阵营判定、另一部分是裸调）。冰块不是敌人，一律不计击杀、不记账。
			if (!Char.hasProp(this, Char.Property.BUILDING)
					&& isHeroAlignedKillCause( killCause )){
				//变怪物挑战·黑暗骑士兽人·腐化：标记本次为英雄阵营击杀
				mobFormHeroKilled = true;
				if (Bestiary.RARE.entities().contains(getClass())
						&& buff(com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossReinforcementTag.class) == null
						&& !com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror(this)) {
					Gem bonus = Gem.rareKillBonus();
					if (bonus != null) Dungeon.level.drop(bonus, pos).sprite.drop();
				}
				//观察者模式：AI 英雄击杀敌人回复 2 点生命（玩家点名要的）。
				//挂在这里是因为这段就是引擎自己认定的「英雄阵营击杀」口径（近战/武器/法杖/诅咒都算）。
				//注意：英雄自己的 alignment 就是 ALLY（Hero.java:213），所以不能拿 ALLY 去排除「友军代杀」，
				//那会把英雄本人也一起排掉。这里改成「英雄本人，或非 Char 的伤害源（武器/法杖/投掷物/诅咒）」——
				//也就是玩家要的「英雄自己打死的」，友军代杀不算。只对观察者模式生效，玩家自己玩不受影响。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
						&& Dungeon.hero != null && Dungeon.hero.isAlive()
						&& (killCause == Dungeon.hero || !(killCause instanceof Char))) {
					Dungeon.hero.HP = Math.min( Dungeon.hero.HT, Dungeon.hero.HP + 2 );
				}
				//观察者模式·超级AI·法师（2026-10-31）：击杀后开局法杖回复 1 层充能（同「英雄本人击杀」口径）
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onSuperAIKill( this, killCause );
				//传奇天赋：英雄阵营击杀统一记账（金币掠夺者 + 清晰头脑 + 永恒燃烧余烬）
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onHeroAlignedKill(Dungeon.hero, this);
				GemEffects.onEnemyKilled(Dungeon.hero, this);
				//变怪物挑战：击杀夺魂（与本段"英雄阵营击杀"同口径；词条挑战镜像不计）
				if (!com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror(this)){
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.onMobKilledByHero( this );
				}
				//成就「怪物潜能」：变怪物挑战下击杀主线BOSS计数（跨局；非本挑战/观察者模式自动跳过）
				com.shatteredpixel.shatteredpixeldungeon.Badges.onMobFormBossKilled( this );
				//变怪物挑战·击杀类天赋：蟹·露水汲取（水中敌人概率掉露珠）/ 粘咕·腐蚀吞噬（带腐蚀/死于腐蚀）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onKillCrabDew( this, cause );
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onKillGooDevour( this, cause );
				//矿洞蜘蛛·缠丝 / 蛛网之下+1（2026-12-01）：近战击杀或网内死亡 → 原地生成茧
				//（传原始 cause：英雄/武器才算近战，毒/火等 DOT 不误判）
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.onKillSpiderCocoon( this, cause );
				//死亡之刃：使用该武器近战/附魔/附伤击杀 → 粹灵之利（每击杀一种单位永久+0~2攻击力）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DeathBlade.onBladeKill(Dungeon.hero, this, killCause);
				//夜刃附魔：装备夜刃武器的英雄击杀（近战/投掷/附伤/印记击杀）→ 隐身3回合
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.NightBlade
						.onEnchantKill(Dungeon.hero, this, killCause);
				//登神长阶附魔：用该近战武器击杀非召唤物 → 临时等级 +1（最多 +10，50 回合）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Ascension
						.onEnchantKill(Dungeon.hero, this, killCause);
				//金海盗弯刀：使用该武器击杀时有 15% 概率掉落 20~100 金币
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar.onScimitarKill(Dungeon.hero, this, killCause);
				//词条挑战：56 击杀回充——近战武器/法杖击杀时按概率回复护甲主动技充能
				com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor.onHeroKillChargeRestore(Dungeon.hero, this, killCause);
				//词条挑战：58 击杀回血——本次击杀所用武器/投掷物按词条值回血（含附伤/技能词条；吃治疗增幅）
				com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.onHeroAlignedKill(Dungeon.hero, killCause);
				//传奇天赋：鬼魂操控（击杀任意单位时重新唤起强化鬼魂为你战斗）
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onGhostKilled(Dungeon.hero, this, killCause);
				//亡灵术士：乌鸦视野+2（每次击杀对全图怪物施加虚弱4回合+1点魔法伤害）
				com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onHeroKill(Dungeon.hero, this);
				//强化石·女猎手艺术家「死亡恐惧」：大狙击杀→3回合后死亡位置爆炸（2026-11-06 去掉恐惧）
				com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
						.onSniperKill(Dungeon.hero, this, killCause);
				//元素精灵·生机绽放：击杀敌人在其位置生成随机植物（+2 四周空位生成草丛）
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onHeroKill(Dungeon.hero, this);
				//狂暴战士·重振精神：击杀敌人时移除自身一个负面效果（+2/+3 额外按战斗掉血在 5 回合内回血）
				com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorFuncs.onHeroKill(Dungeon.hero, this);
				//恶魔法师·邪恶碎片：只有法阵内、法杖魔法击杀才永久增加最大法伤
				com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.onHeroKill(Dungeon.hero, this, killCause);
				//强化石·战士×狂战士「愤怒」：击杀叠层（+10%伤害/+3%召唤物/+15%移速）+ 按该敌累计实际伤害回血
				com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs.onHeroKill(Dungeon.hero, this);
				//剑仙·小甜点也爱吃：击杀时概率掉落破损蜂蜜罐
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.onHeroKill(Dungeon.hero, this);
				if (Dungeon.hero.hasTalent(Talent.LETHAL_MOMENTUM)
						&& Random.Float() < 0.34f + 0.33f* Dungeon.hero.pointsInTalent(Talent.LETHAL_MOMENTUM)){
					Buff.affect(Dungeon.hero, Talent.LethalMomentumTracker.class, 0f);
				}
				if (Dungeon.hero.heroClass != HeroClass.DUELIST
						&& Dungeon.hero.hasTalent(Talent.LETHAL_HASTE)
						&& Dungeon.hero.buff(Talent.LethalHasteCooldown.class) == null){
					Buff.affect(Dungeon.hero, Talent.LethalHasteCooldown.class, 100f);
					//夺命余势：瞬间移动 +1=1回合 / +2=2回合
					Buff.affect(Dungeon.hero, GreaterHaste.class).set( (Dungeon.hero.pointsInTalent(Talent.LETHAL_HASTE) == 2 ? 2 : 1) );
				}
			}

		}

		if (Dungeon.hero.isAlive() && !Dungeon.level.heroFOV[pos]
				&& !Char.hasProp(this, Property.BUILDING)) {
			//建筑物单位（雪原冰块等）：**不播**"XX 死了"提示（需求 N2）。
			//依据：与 Char 侧"击败"提示同口径（actors/Char.java:1128），BuildingUnit 以 Property.BUILDING 标记
			//（actors/mobs/BuildingUnit.java:40）。冰块即使被场外火焰波及破坏，也不该刷出死亡提示。
			GLog.i( Messages.get(this, "died") );
		}

		} catch (Throwable t) {
			//任一击杀奖励/统计回调异常都不能阻断下面的 super.die（单位移除）
			com.watabou.utils.DeviceCompat.log( "Mob.die",
					"死前结算异常 " + getClass().getSimpleName() + ": " + t );
		}

		boolean soulMarked = buff(SoulMark.class) != null;

		super.die( cause );

		//变怪物挑战·黑暗骑士兽人·腐化：英雄阵营击杀"可腐化"怪物时按概率将其变成友方（在 super.die
		//之后结算：此刻本怪已从关卡/时间轴移除，复制体不会与原怪冲突；内部自带形态硬门槛与可腐化判定）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.onMobKilledDarkCorruption( this, mobFormHeroKilled, pos );

		if (!(this instanceof Wraith)
				&& soulMarked
				&& Random.Float() < (0.4f*Dungeon.hero.pointsInTalent(Talent.NECROMANCERS_MINIONS)/3f)){
			Wraith w = Wraith.spawnAt(pos, Wraith.class);
			if (w != null) {
				Buff.affect(w, Corruption.class);
				if (Dungeon.level.heroFOV[pos]) {
					CellEmitter.get(pos).burst(ShadowParticle.CURSE, 6);
					Sample.INSTANCE.play(Assets.Sounds.CURSED);
				}
			}
		}
	}

	public float lootChance(){
		float lootChance = this.lootChance;

		//召唤物（矮人王援军、分裂体等）：财富之戒与词条「幸运」不再增幅其基础掉落率
		float dropBonus = 1f;
		if (!SummonTags.isSummoned(this)) {
			dropBonus = RingOfWealth.dropChanceMultiplier( Dungeon.hero );
			//词条挑战：幸运增幅（掉落率乘算）
			dropBonus *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.luckMultiplier();
		}

		Talent.BountyHunterTracker bhTracker = Dungeon.hero.buff(Talent.BountyHunterTracker.class);
		if (bhTracker != null){
			Preparation prep = Dungeon.hero.buff(Preparation.class);
			if (prep != null){
				// 2/4/8/16% per prep level, multiplied by talent points
				float bhBonus = 0.02f * (float)Math.pow(2, prep.attackLevel()-1);
				bhBonus *= Dungeon.hero.pointsInTalent(Talent.BOUNTY_HUNTER);
				dropBonus += bhBonus;
			}
		}

		dropBonus += ShardOfOblivion.lootChanceMultiplier()-1f;

		return lootChance * dropBonus;
	}
	
	public void rollToDropLoot(){
		//词条挑战·BOSS词条「增援」：刷出的召唤怪不掉落任何物品（整体跳过，含财富之戒/幸运/混沌地牢等全部掉落支路）
		if (buff(com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossReinforcementTag.class) != null) return;
		//等级上限：经验地牢可突破至 35 级，则"越级不掉落"判定同步放宽
		int levelCap = Math.max(maxLvl, Dungeon.hero.maxLevel() - 1);
		if (Dungeon.hero.lvl > levelCap + 2) return;

		//混沌地牢（2026-10-18 新设定）：**怪物的召唤物不再产出任何可拾取物**（金币/物品都没有）。
		//判定沿用「召唤怪物」中枢 SummonTags —— 含尸尘幽魂 CorpseDust.DustWraith，以及古神幼虫/教徒/眼/蝎、
		//矮人王召唤物、Pylon、周期召唤、魔导师元素援军、蛇王幻象、陷阱守卫、超巨史莱姆分裂体、
		//词条挑战精英守卫与四角召唤、古神巨手、死灵法师骷髅、亡灵女王与 Boom 僵尸、剧情骷髅、
		//库房幻影矛/混沌元素球、天狗分身等；镜像分裂的镜像同为召唤物，一并停掉落。
		//只关掉"产出物品"的 4 条支路（基础掉落 / 财富之戒 / 幸运附魔 / 混沌 50% 追加），
		//保留经验、击杀统计、心之钢与福星叠层、噬魂师(SoulMark)等非掉落逻辑，把行为差异压到最小。
		boolean summoned = SummonTags.isSummoned(this);
		boolean chaosSummonNoLoot = Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && summoned;

		MasterThievesArmband.StolenTracker stolen = buff(MasterThievesArmband.StolenTracker.class);
		//超*蝾螈魔眼：已觉察掉落的单位击杀时必定掉落
		boolean perceived = buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks
				.PerceivedDrop.class) != null;
		if (!chaosSummonNoLoot && (stolen == null || !stolen.itemWasStolen())) {
			if (perceived || Random.Float() < lootChance()) {
				Item loot = createLoot();
				if (loot != null) {
					Dungeon.level.drop(loot, pos).sprite.drop();
				}
			}
		}
		
		//ring of wealth logic（等效等级：财富之戒 + 词条"幸运"，每20幸运=1级）
		//召唤物不产财富/幸运掉落（矮人王援军等；与混沌地牢口径一致）
		if (!summoned && RingOfWealth.effectiveWealthBonus(Dungeon.hero) > 0) {
			int rolls = 1;
			if (properties.contains(Property.BOSS)) rolls = 15;
			else if (properties.contains(Property.MINIBOSS)) rolls = 5;
			ArrayList<Item> bonus = RingOfWealth.tryForBonusDrop(Dungeon.hero, rolls);
			if (bonus != null && !bonus.isEmpty()) {
				for (Item b : bonus) Dungeon.level.drop(b, pos).sprite.drop();
				RingOfWealth.showFlareForBonusDrop(sprite);
			}
		}

		//娱乐挑战「零分挑战」（2026-11-22 玩家口径）：装备财富戒指时，每次击杀额外判定升级卷轴
		com.shatteredpixel.shatteredpixeldungeon.challenges.FunZeroScoreHooks.onMobKilled(this);
		
		//lucky enchant logic（召唤物不产幸运附魔掉落）
		if (!summoned && buff(Lucky.LuckProc.class) != null){
			Dungeon.level.drop(buff(Lucky.LuckProc.class).genLoot(), pos).sprite.drop();
			Lucky.showFlare(sprite);
		}

		//soul eater talent（非掉落逻辑：召唤物照常触发）
		if (buff(SoulMark.class) != null &&
				Random.Int(10) < Dungeon.hero.pointsInTalent(Talent.SOUL_EATER)){
			Talent.onFoodEaten(Dungeon.hero, 0, null);
		}

		//混沌地牢：每个敌人死亡时35%概率额外掉落一件随机物品（2026-11-08 玩家口径：50% → 35%）
		//（按当前楼层深度生成，保留原版未鉴定/诅咒规则；在原有掉落之外追加，不影响金币/保底等逻辑）
		if (!chaosSummonNoLoot && Dungeon.isChallenged(Challenges.CHAOS_DUNGEON) && Random.Float() < 0.35f){
			Item chaosLoot;
			do {
				chaosLoot = Generator.randomUsingDefaults();
			} while (chaosLoot != null && Challenges.isItemBlocked(chaosLoot));
			if (chaosLoot != null) {
				Dungeon.level.drop(chaosLoot, pos).sprite.drop();
			}
		}
		//娱乐挑战「新春快乐」（2026-11-21 玩家口径）：击杀怪物 25% 概率掉落红包。
		//召唤物不掉落，避免刷怪/召唤流无限产红包。
		if (!summoned && Challenges.funEnabled(Challenges.FUN_SPRING) && Random.Float() < 0.25f){
			Dungeon.level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.RedEnvelope(), pos ).sprite.drop();
		}

	}

	protected Object loot = null;
	protected float lootChance = 0;
	
	@SuppressWarnings("unchecked")
	public Item createLoot() {
		Item item;
		if (loot instanceof Generator.Category) {

			item = Generator.randomUsingDefaults( (Generator.Category)loot );

		} else if (loot instanceof Class<?>) {

			if (ExoticPotion.regToExo.containsKey(loot)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					return Generator.random(ExoticPotion.regToExo.get(loot));
				}
			} else if (ExoticScroll.regToExo.containsKey(loot)){
				if (Random.Float() < ExoticCrystals.consumableExoticChance()){
					return Generator.random(ExoticScroll.regToExo.get(loot));
				}
			}

			item = Generator.random( (Class<? extends Item>)loot );

		} else {

			item = (Item)loot;

		}
		return item;
	}

	/** 偷窃手套：偷走本单位的掉落物后，清空掉落（不再正常掉落）。 */
	public void clearLoot(){
		this.loot = null;
		this.lootChance = 0;
	}

	//how many mobs this one should count as when determining spawning totals
	public float spawningWeight(){
		return 1;
	}
	
	public boolean reset() {
		return false;
	}
	
	public void beckon( int cell ) {
		
		notice();
		
		if (state != HUNTING && state != FLEEING) {
			state = WANDERING;
		}
		target = cell;
	}
	
	public String description() {
		return Messages.get(this, "desc");
	}

	public String info(){
		String desc = description();

		//超*蝾螈魔眼：觉察掉落 → 在生物描述栏显示
		if (buff(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.PerceivedDrop.class) != null){
			try {
				Item loot = createLoot();
				if (loot != null){
					desc += "\n\n" + Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperEyeOfNewt.class,
							"perceived_drop", Messages.titleCase(loot.name()));
				}
			} catch (Exception ignored){}
		}

		for (Buff b : buffs(ChampionEnemy.class)){
			desc += "\n\n_" + Messages.titleCase(b.name()) + "_\n" + b.desc();
		}

		//词条挑战·BOSS词条：追加 3 条词条说明（无词条时为 null）
		String bossAffix = com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.descriptionAddon(this);
		if (bossAffix != null){
			desc += "\n\n" + bossAffix;
		}

		//怪物词条（非BOSS/次级BOSS）：追加 2~6 条词条说明（无词条时为 null）
		String mobAffix = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.descriptionAddon(this);
		if (mobAffix != null){
			desc += "\n\n" + mobAffix;
		}

		return desc;
	}
	
	public void notice() {
		sprite.showAlert();
	}

	/**
	 * 高手专项：五区怪物在非 20~24 层首次发现玩家时获得失明。
	 * 只在怪物已进入追猎状态、且自身视野里能看到玩家时触发；每只怪终身只触发一次，
	 * 并随存档保存标记，读档后不会再次触发。
	 */
	private void applyExpertRegionFiveBlind(){
		if (expertRegionFiveBlindApplied) return;
		if (alignment != Alignment.ENEMY) return;
		if (!MobSpawner.isRegionFiveMob( this )) return;
		if (!ExpertMode.regionFiveBlindApplies( Dungeon.depth )) return;

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || hero.invisible > 0) return;
		if (fieldOfView == null || hero.pos < 0 || hero.pos >= fieldOfView.length || !fieldOfView[hero.pos]) return;

		expertRegionFiveBlindApplied = true;
		Buff.affect( this, Blindness.class, ExpertMode.REGION_FIVE_BLIND_TURNS );
	}
	
	public void yell( String str ) {
		GLog.newLine();
		GLog.n( "%s: \"%s\" ", Messages.titleCase(name()), str );
	}

	//some mobs have an associated landmark entry, which is added when the hero sees them
	//mobs may also remove this landmark in some cases, such as when a quest is complete or they die
	public Notes.Landmark landmark(){
		return null;
	}

	public interface AiState {
		boolean act( boolean enemyInFOV, boolean justAlerted );
	}

	protected class Sleeping implements AiState {

		public static final String TAG	= "SLEEPING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {

			//debuffs cause mobs to wake as well
			for (Buff b : buffs()){
				if (b.type == Buff.buffType.NEGATIVE){
					awaken(enemyInFOV);
					if (state == SLEEPING){
						spend(TICK); //wait if we can't wake up for some reason
					}
					return true;
				}
			}

			//can be awoken by the least stealthy hostile present, not necessarily just our target
			if (enemyInFOV || (enemy != null && enemy.invisible > 0)) {

				float highestChance = Float.POSITIVE_INFINITY;
				Char closestHostile = null;

				for (Char ch : Actor.chars()){
					if (fieldOfView[ch.pos] && ch.invisible == 0 && ch.alignment != alignment && ch.alignment != Alignment.NEUTRAL){
						float bestChance = detectionChance(ch);
						//silent steps rogue talent, which also applies to rogue's shadow clone
						if ((ch instanceof Hero || ch instanceof ShadowClone.ShadowAlly)
								&& Dungeon.hero.hasTalent(Talent.SILENT_STEPS)){
							if (distance(ch) >= 4 - Dungeon.hero.pointsInTalent(Talent.SILENT_STEPS)) {
								bestChance = Float.POSITIVE_INFINITY;
							}
						}
						//flying characters are naturally stealthy
						if (ch.flying && distance(ch) >= 2){
							bestChance = Float.POSITIVE_INFINITY;
						}
						if (bestChance < highestChance){
							highestChance = bestChance;
							closestHostile = ch;
						}
					}
				}

				if (closestHostile != null && Random.Float() < detectionChance(closestHostile)) {
					awaken(enemyInFOV);
					if (state == SLEEPING){
						spend(TICK); //wait if we can't wake up for some reason
					}
					return true;
				}

			}

			enemySeen = false;
			spend( TICK );

			return true;
		}

		//chance is 1 in (distance + stealth)
		protected float detectionChance( Char enemy ){
			return 1 / (distance( enemy ) + enemy.stealth());
		}

		protected void awaken( boolean enemyInFOV ){
			if (enemyInFOV) {
				enemySeen = true;
				notice();
				state = HUNTING;
				target = enemy.pos;
				Mob.this.applyExpertRegionFiveBlind();
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onMobNoticed(Mob.this);
			} else {
				notice();
				state = WANDERING;
				target = Dungeon.level.randomDestination( Mob.this );
			}

			spend(TIME_TO_WAKE_UP);
		}
	}

	protected class Wandering implements AiState {

		public static final String TAG	= "WANDERING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV && (justAlerted || Random.Float() < detectionChance(enemy))) {

				return noticeEnemy();

			} else {

				return continueWandering();

			}
		}

		//chance is 1 in (distance/2 + stealth)
		protected float detectionChance( Char enemy ){
			return 1 / (distance( enemy ) / 2f + enemy.stealth());
		}

		protected boolean noticeEnemy(){
			enemySeen = true;
			
			notice();
			alerted = true;
			state = HUNTING;
			target = enemy.pos;
			Mob.this.applyExpertRegionFiveBlind();
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onMobNoticed(Mob.this);
			
			return true;
		}
		
		protected boolean continueWandering(){
			enemySeen = false;

			//观察者防守·驻守（玩家口径 2026-10-08 修复「标点在门后却绕一大圈」）：
			//玩家下令驻守时只写了 garrisonCell，没有改 mob.target —— 而 target 还是它上一次游荡的旧目标。
			//continueWandering 先 getCloser(旧 target)，只有走到/走不到旧目标之后才会去取 garrisonCell，
			//于是怪先跑一趟旧目的地（常常是另一个房间、隔着门），看着就是「绕一大圈」。
			//这里把游荡目标**钉死**在驻守格上并丢弃旧路径：一有驻守就直奔标点（沿途的普通门由引擎照常推开）。
			if (garrisonCell >= 0 && target != garrisonCell) {
				target = garrisonCell;
				path = null;
			}

			int oldPos = pos;
			if (target != -1 && getCloser( target )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			} else {
				target = randomDestination();
				spend( TICK );
			}
			
			return true;
		}

		protected int randomDestination(){
			//观察者防守·驻守：驻守中的怪不自由游荡，游荡目标恒为驻守格 → 到达即原地待命，
			//追敌跟丢后（Hunting 回 WANDERING 取本目标）会自动走回驻守点。非驻守怪走原逻辑。
			if (garrisonCell >= 0) return garrisonCell;
			return Dungeon.level.randomDestination( Mob.this );
		}
		
	}

	//we keep a list of characters we were recently hit by, so we can switch targets if needed
	protected ArrayList<Char> recentlyAttackedBy = new ArrayList<>();

	protected class Hunting implements AiState {

		public static final String TAG	= "HUNTING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {

				recentlyAttackedBy.clear();
				target = enemy.pos;
				return doAttack( enemy );

			} else {

				//if we cannot attack our target, but were hit by something else that
				// is visible and attackable or closer, swap targets
				if (handleRecentAttackers()){
					return act( true, justAlerted );
				}

				if (enemyInFOV) {
					target = enemy.pos;
				} else if (enemy == null) {
					sprite.showLost();
					state = WANDERING;
					target = ((Mob.Wandering)WANDERING).randomDestination();
					spend( TICK );
					return true;
				}
				
				int oldPos = pos;
				if (target != -1 && getCloser( target )) {
					
					spend( 1 / speed() );
					return moveSprite( oldPos,  pos );

				} else {

					return handleUnreachableTarget(enemyInFOV, justAlerted);
				}
			}
		}

		protected boolean handleRecentAttackers(){
			boolean swapped = false;
			if (!recentlyAttackedBy.isEmpty()){
				for (Char ch : recentlyAttackedBy){
					if (chessUnit != null && dueling && DungeonChessEventController.standalone()
							&& (!isChessOpponent(ch) || chessLockBlocks(ch))) continue;
					if (ch != null && ch.isActive() && Actor.chars().contains(ch) && alignment != ch.alignment && fieldOfView[ch.pos] && ch.invisible == 0 && !isCharmedBy(ch)) {
						if (canAttack(ch) || enemy == null || Dungeon.level.distance(pos, ch.pos) < Dungeon.level.distance(pos, enemy.pos)) {
							enemy = ch;
							target = ch.pos;
							swapped = true;
						}
					}
				}
				recentlyAttackedBy.clear();
			}
			return swapped;
		}

		//prevents rare infinite loop cases
		protected boolean recursing = false;

		//Try to switch targets to another enemy that is closer or reachable
		//unless we have already done that and still can't move toward them, then move on.
		protected boolean handleUnreachableTarget(boolean enemyInFOV, boolean justAlerted){
			if (!recursing) {
				Char oldEnemy = enemy;
				if (chessUnit != null && dueling && DungeonChessEventController.standalone()) {
					// 路被临时挡住时仍需保留旧锁，不能走普通怪物的 chooseEnemy 选到英雄。
					enemy = duelOpponent();
				} else {
					enemy = null;
					enemy = chooseEnemy();
				}
				if (enemy != null && enemy != oldEnemy) {
					recursing = true;
					boolean result = act(enemyInFOV, justAlerted);
					recursing = false;
					return result;
				}
			}

			spend( TICK );
			if (!enemyInFOV) {
				sprite.showLost();
				state = WANDERING;
				target = ((Mob.Wandering)WANDERING).randomDestination();
			}
			return true;
		}
	}

	//essentially a more aggressive version of wandering, where target pos is updated like hunting.
	//not currently used directly by mobs outside of the vault, which also add more behaviour here
	protected class Investigating extends Wandering {

		public static final String TAG	= "INVESTIGATING";

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (enemyInFOV){
				target = enemy.pos;
			} else {
				//we lose our target BEFORE reaching their last known position
				if (Dungeon.level.distance(pos, target) <= 1){
					sprite.showLost();
					state = WANDERING;
					target = ((Mob.Wandering)WANDERING).randomDestination();
					spend( TICK );
					return true;
				}
			}
			return super.act(enemyInFOV, justAlerted);
		}

		//same detection chance as wandering

	}

	protected class Fleeing implements AiState {

		public static final String TAG	= "FLEEING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			//triggers escape logic when 0-dist rolls a 6 or greater.
			if (enemy == null || !enemyInFOV && 1 + Random.Int(Dungeon.level.distance(pos, target)) >= 6){
				escaped();
				if (state != FLEEING){
					spend( TICK );
					return true;
				}
			
			//if enemy isn't in FOV, keep running from their previous position.
			} else if (enemyInFOV) {
				target = enemy.pos;
			}

			int oldPos = pos;
			if (target != -1 && getFurther( target )) {

				spend( 1 / speed() );
				return moveSprite( oldPos, pos );

			} else {

				spend( TICK );
				nowhereToRun();

				return true;
			}
		}

		protected void escaped(){
			//does nothing by default, some enemies have special logic for this
		}

		//enemies will turn and fight if they have nowhere to run and aren't affect by terror
		protected void nowhereToRun() {
			if (buff( Terror.class ) == null && buff( Dread.class ) == null) {
				if (enemySeen) {
					sprite.showStatus(CharSprite.WARNING, Messages.get(Mob.class, "rage"));
					state = HUNTING;
				} else {
					state = WANDERING;
				}
			}
		}
	}

	protected class Passive implements AiState {

		public static final String TAG	= "PASSIVE";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			spend( TICK );
			return true;
		}
	}


	// *** Alternative investigating, wandering, and sleeping behaviour for stealth gameplay ***
	// Currently exclusively used in the dwarven vault

	//swaps AI logic for stealth gameplay.
	// This is persisted over save/load, mobs with custom AI logic may need to override this
	public void activateSteathGameplayBehaviour(){
		if (!usingStealthGamePlay) {
			usingStealthGamePlay = true;
			AiState oldInvestigate = INVESTIGATING;
			INVESTIGATING = new StealthGameplayInvestigating();
			if (state == oldInvestigate) {
				state = INVESTIGATING;
			}

			AiState oldWander = WANDERING;
			WANDERING = new StealthGameplayWandering();
			if (state == oldWander) {
				state = WANDERING;
			}

			AiState oldSleep = SLEEPING;
			SLEEPING = new StealthGameplaySleeping();
			if (state == oldSleep){
				state = SLEEPING;
			}
		}
	}

	private boolean usingStealthGamePlay;

	//detection chance is lower on the first turn of investigating
	private int investigatingTurns;

	protected class StealthGameplayInvestigating extends Investigating {

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (enemyInFOV){
				investigatingTurns++;
			} else {
				investigatingTurns = 0;
			}
			return super.act(enemyInFOV, justAlerted);
		}

		@Override
		//chance is 1 in (distance/2 + stealth) at base (classic wandering), but reduced if enemy was only just seen
		protected float detectionChance( Char enemy ){
			float chance = 1 / (distance( enemy ) / 2f + enemy.stealth());
			if (investigatingTurns == 1 && chance <= 1){
				chance -= 0.33f;
			}
			return chance;
		}
	}

	public void setupStealthGameplayWanderPositions(int[] wanderPositions, int startingIdx){
		this.wanderPositions = wanderPositions;
		wanderPosIdx = startingIdx;
	}

	//in stealth gameplay mobs wander to more consistent pre-determined locations
	private int wanderPosIdx = 0;
	private int[] wanderPositions;

	protected class StealthGameplayWandering extends Wandering {

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			return super.act(enemyInFOV, justAlerted);
		}

		@Override
		protected float detectionChance( Char enemy ){
			//defaults to 1 in (distance + stealth) (classic sleeping detection)
			if (!Dungeon.level.adjacent(pos, previousPos)){
				return 1 / (distance( enemy ) + enemy.stealth());
			}

			float movementDir = PointF.angle(Dungeon.level.cellToPoint(previousPos), Dungeon.level.cellToPoint(pos))/PointF.G2R;;
			float enemyDir = PointF.angle(Dungeon.level.cellToPoint(pos), Dungeon.level.cellToPoint(enemy.pos))/PointF.G2R;
			//classic wandering detection if enemy is touching a 75 degree cone of vision and within 6 tiles
			if (Math.abs(enemyDir - movementDir) <= 37.5f && Dungeon.level.distance(pos, enemy.pos) <= 6){
				return 1 / (distance( enemy ) / 2f + enemy.stealth());
			//classic sleeping (i.e. default) detection if enemy is touching a 150 degree vision cone
			} else if (Math.abs(enemyDir - movementDir) <= 75f){
				return 1 / (distance( enemy ) + enemy.stealth());
			//otherwise uses very low chance detection (1/8 at 2 tiles, 0% at 3+)
			} else {
				float chance = 1 / (float)Math.pow((distance( enemy ) + enemy.stealth()), 3);
				if (chance < 0.1f){
					return 0;
				} else {
					return chance;
				}
			}
		}

		@Override
		protected boolean noticeEnemy() {
			super.noticeEnemy();
			alerted = false;
			state = INVESTIGATING;
			investigatingTurns = 0;
			sprite.showInvestigate();
			spend(TICK);
			//hero must know if they are detected
			if (!Dungeon.level.heroFOV[pos]){
				Buff.affect(Dungeon.hero, TalismanOfForesight.CharAwareness.class, 1f).charID = id();
			}
			return true;
		}

		@Override
		protected int randomDestination() {
			//stay still by default if given no other wandering behaviour
			if (wanderPositions == null){
				wanderPositions = new int[1];
				wanderPositions[0] = pos;
			}

			int wanderPos = wanderPositions[wanderPosIdx];
			if (wanderPos == pos) {
				if (wanderPositions.length > 1) {
					wanderPosIdx++;
					if (wanderPosIdx == wanderPositions.length) {
						wanderPosIdx = 0;
					}
					wanderPos = wanderPositions[wanderPosIdx];
				} else {
					//reset this, representing the mob looking around in place
					previousPos = pos;
					sprite.idle();
				}
			}
			return wanderPos;
		}
	}

	protected class StealthGameplaySleeping extends Sleeping {

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			//stay still by default if given no other wandering behaviour
			if (wanderPositions == null){
				wanderPositions = new int[1];
				wanderPositions[0] = pos;
			}
			return super.act(enemyInFOV, justAlerted);
		}

		protected void awaken(boolean enemyInFOV) {
			super.awaken(enemyInFOV);
			if (state == HUNTING){
				alerted = false;
				state = INVESTIGATING;
				investigatingTurns = 0;
				sprite.showInvestigate();
				//hero must know if they are detected
				if (!Dungeon.level.heroFOV[pos]){
					Buff.affect(Dungeon.hero, TalismanOfForesight.CharAwareness.class, 1f).charID = id();
				}
			}
		}

		//chance is 1 in (distance + stealth)^2
		//set to 0 if below 10% (usually happens at 4+ distance)
		@Override
		protected float detectionChance( Char enemy ){
			float chance = 1 / (float)Math.pow((distance( enemy ) + enemy.stealth()), 2);
			if (chance < 0.1f){
				return 0;
			} else {
				return chance;
			}
		}
	}
	
	private static ArrayList<Mob> heldAllies = new ArrayList<>();

	public static void holdAllies( Level level ){
		holdAllies(level, Dungeon.hero.pos);
	}

	public static void holdAllies( Level level, int holdFromPos ){
		heldAllies.clear();
		for (Mob mob : level.mobs.toArray( new Mob[0] )) {
			//preserve directable allies or empowered intelligent allies no matter where they are
			//（不可跨层盟友如雅克布*克恩除外，留在当前层）
			if ((mob instanceof DirectableAlly
					&& ((DirectableAlly) mob).crossesFloors())
					|| (mob.intelligentAlly && PowerOfMany.getPoweredAlly() == mob)) {
				if (mob instanceof DirectableAlly) {
					((DirectableAlly) mob).clearDefensingPos();
				}
				level.mobs.remove( mob );
				heldAllies.add(mob);

			//preserve other intelligent allies if they are near the hero
			} else if (mob.alignment == Alignment.ALLY
					&& mob.intelligentAlly
					&& (!(mob instanceof DirectableAlly) || ((DirectableAlly) mob).crossesFloors())
					&& Dungeon.level.distance(holdFromPos, mob.pos) <= 5){
				level.mobs.remove( mob );
				heldAllies.add(mob);
			}
		}
	}

	public static void restoreAllies( Level level, int pos ){
		restoreAllies(level, pos, -1);
	}

	/** 是否有指定类型的跨层盟友正处于暂存状态（换层生成新层期间查询，此时 Actor 已被清空）。 */
	public static boolean hasHeldAlly(Class<? extends Mob> cls) {
		if (cls == null) return false;
		for (Mob mob : heldAllies) {
			if (cls.isInstance(mob)) return true;
		}
		return false;
	}

	public static void restoreAllies( Level level, int pos, int gravitatePos ){
		if (!heldAllies.isEmpty()){
			
			ArrayList<Integer> candidatePositions = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8) {
				if (!Dungeon.level.solid[i+pos] && !Dungeon.level.avoid[i+pos] && level.findMob(i+pos) == null){
					candidatePositions.add(i+pos);
				}
			}

			//gravitate pos sets a preferred location for allies to be closer to
			if (gravitatePos == -1) {
				Collections.shuffle(candidatePositions);
			} else {
				Collections.sort(candidatePositions, new Comparator<Integer>() {
					@Override
					public int compare(Integer t1, Integer t2) {
						return Dungeon.level.distance(gravitatePos, t1) -
								Dungeon.level.distance(gravitatePos, t2);
					}
				});
			}

			//can only have one empowered ally at once, prioritize incoming ally
			if (Stasis.getStasisAlly() != null){
				for (Mob mob : level.mobs.toArray( new Mob[0] )) {
					if (mob.buff(PowerOfMany.PowerBuff.class) != null){
						mob.buff(PowerOfMany.PowerBuff.class).detach();
					}
				}
			}
			
			for (Mob ally : heldAllies) {

				//can only have one empowered ally at once, prioritize incoming ally
				if (ally.buff(PowerOfMany.PowerBuff.class) != null){
					for (Mob mob : level.mobs.toArray( new Mob[0] )) {
						if (mob.buff(PowerOfMany.PowerBuff.class) != null){
							mob.buff(PowerOfMany.PowerBuff.class).detach();
						}
					}
				}

				level.mobs.add(ally);
				ally.state = ally.WANDERING;
				
				if (!candidatePositions.isEmpty()){
					ally.pos = candidatePositions.remove(0);
				} else {
					ally.pos = pos;
				}
				if (ally.sprite != null) ally.sprite.place(ally.pos);

				if (ally.fieldOfView == null || ally.fieldOfView.length != level.length()){
					ally.fieldOfView = new boolean[level.length()];
				}
				Dungeon.level.updateFieldOfView( ally, ally.fieldOfView );
				
			}
		}
		heldAllies.clear();
	}
	
	public static void clearHeldAllies(){
		heldAllies.clear();
	}
}


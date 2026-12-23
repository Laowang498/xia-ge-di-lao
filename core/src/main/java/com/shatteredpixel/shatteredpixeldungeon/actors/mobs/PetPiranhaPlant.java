/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetPlantMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PiranhaPlantSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 宠物食人花（2026-11-04）：野生食人花投喂肉驯服后获得。
 * 遵循宠物接口（DirectableAlly：长按指挥 前往/驻守/跟随，跨层随行）。
 * 数值：HP42(每级+1) / 攻击18~40(每级 min+2 max+4) / 闪避12(每级-1，下限0) / 命中100 / 视野1格。
 * 特性：草坪防御2~12、三倍火焰伤害、吞噬 HP<15% 的非BOSS敌人(普通6回合/召唤物戒指4回合消化 30+10%HP)、
 *       脱战 3回合/1%HP(水上1回合)；大嘴变种额外 25%尝试/15%成功吞噬。
 * 等级1~15：升级所需经验与宠物史莱姆一致(玩家同级所需×70%)；
 *       玩家获得经验时宠物获得一半(至少1点)；佩戴召唤物戒指时经验获取 +25%。
 * 召唤物戒指：受非火焰伤害死亡 → 凝滞状态(每回合+5HP, 水上+10)，回满重新加入战斗。
 * 死亡：跨层记忆复活(PetPlantMemory)；投喂肉回15HP。
 */
public class PetPiranhaPlant extends DirectableAlly {

	{
		spriteClass = PiranhaPlantSprite.class;

		HP = HT = baseHT( 1 );
		defenseSkill = 12;     //闪避12
		EXP = 0;               //宠物不提供经验
		viewDistance = 1;      //视野仅1格
	}

	public static final int MAX_LEVEL = 15;
	/** 基础最大生命值（2026-11-08 玩家口径：与普通食人花同步，60 → 42）。 */
	public static final int BASE_HT = 42;
	/** 每级最大生命成长。 */
	public static final int HT_PER_LEVEL = 1;
	/** 野生/驯服食人花基础最小攻击。 */
	public static final int BASE_MIN_ATK = 18;
	/** 每级最小攻击成长。 */
	public static final int MIN_ATK_PER_LEVEL = 2;
	/** 野生/驯服食人花基础最大攻击。 */
	public static final int BASE_MAX_ATK = 40;
	/** 每级最大攻击成长。 */
	public static final int MAX_ATK_PER_LEVEL = 4;

	/** 天赋赠送宠物的基础攻击（野外驯服的仍是 25~45）。 */
	public static final int TALENT_BASE_MIN_ATK = 5, TALENT_BASE_MAX_ATK = 12;
	/** 吞噬成长：每层 +2 最大生命，最多 20 层。 */
	public static final int DEVOUR_HT_GAIN = 2, DEVOUR_ATK_GAIN = 0, DEVOUR_STACK_MAX = 20;

	/** true = 天赋「食人花」赠送的宠物。 */
	protected boolean talentPet = false;
	/** 吞噬成长层数。 */
	protected int devourStacks = 0;

	//等级与经验
	public int petLevel = 1;
	private int petExp = 0;

	//消化期
	protected int digestTurns = 0;
	protected int digestRemaining = 0;

	//脱战回血计数
	protected int idleRegenTurns = 0;

	//召唤物戒指「凝滞」：受非火焰伤害致死时凝滞原地回血复原
	private boolean reassembling = false;
	/** 凝滞每回合恢复量（水上翻倍）。 */
	public static final int REASSEMBLY_HEAL = 5;
	/** 最近一次伤害是否为火焰。 */
	protected boolean lastDamageWasFire = false;

	/** 按等级计算基础最大生命。 */
	public static int baseHT( int level ) {
		return BASE_HT + HT_PER_LEVEL * (level - 1);
	}

	/** 当前等级最小攻击。 */
	public int minAtk() {
		int base = talentPet ? TALENT_BASE_MIN_ATK : BASE_MIN_ATK;
		return base + MIN_ATK_PER_LEVEL * (petLevel - 1);
	}

	/** 当前等级最大攻击（含吞噬成长）。 */
	public int maxAtk() {
		int base = talentPet ? TALENT_BASE_MAX_ATK : BASE_MAX_ATK;
		return base + MAX_ATK_PER_LEVEL * (petLevel - 1) + devourStacks * DEVOUR_ATK_GAIN;
	}

	/** 宠物信息页：天赋「食人花」赠送的宠物显示吞噬成长层数（黄色高亮）。 */
	@Override
	public String info() {
		String info = super.info();
		if (talentPet) {
			info += "\n\n_吞噬层数：" + devourStacks + " / " + DEVOUR_STACK_MAX
					+ "（最大生命 +" + (devourStacks * DEVOUR_HT_GAIN) + "）_";
		}
		return info;
	}

	//======================== 数值 ========================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( minAtk(), maxAtk() );
	}

	@Override
	public int attackSkill( Char target ) {
		return 100;
	}

	@Override
	public int drRoll() {
		//草坪上防御2~12，其余0（与野生一致）
		if (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length()) {
			int t = Dungeon.level.map[pos];
			if (t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.GRASS
					|| t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS
					|| t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.FURROWED_GRASS) {
				return Random.NormalIntRange( 2, 12 );
			}
		}
		return 0;
	}

	//======================== 等级 / 经验 ========================

	//升级所需经验: 玩家同级所需(5+lvl*5)的70%（与宠物史莱姆一致）
	public int maxExp() {
		return Math.round( (5 + petLevel * 5) * 0.7f );
	}

	//获得经验（佩戴召唤物戒指时 +25%）并处理连续升级
	public void gainExp( int amount ) {
		if (amount <= 0) return;
		if (SummonRing.isWorn()) {
			amount = Math.max( 1, Math.round( amount * 1.25f ) );
		}
		petExp += amount;
		while (petLevel < MAX_LEVEL && petExp >= maxExp()) {
			petExp -= maxExp();
			petLevel++;
			defenseSkill = Math.max(0, 12 - (petLevel - 1));
			HT += HT_PER_LEVEL;
			HP = Math.min( HT, HP + HT_PER_LEVEL );
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "levelup" ) );
			}
		}
		//同步成长快照：宠物消失时按最新成长还原
		syncMemoryIfOwned();
	}

	//玩家获得经验时, 宠物获得一半(至少1点)
	public static void gainExpFromHero( int heroExp ) {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetPiranhaPlant) {
				((PetPiranhaPlant) ch).gainExp( Math.max( 1, heroExp / 2 ) );
			}
		}
	}

	//======================== 每回合 ========================

	@Override
	protected boolean act() {

		refreshReassemblyPermission();

		//凝滞中：原地回血，不可进行任何操作
		if (reassembling) {
			int healAmount = (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length()
					&& Dungeon.level.water[pos] && !flying) ? REASSEMBLY_HEAL * 2 : REASSEMBLY_HEAL;
			int healed = 0;
			if (HP < HT) {
				healed = Math.min( healAmount, HT - HP );
				HP += healed;
			}
			if (sprite != null && sprite.visible && healed > 0) {
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
			}
			if (HP >= HT) {
				reassembling = false;
				GLog.p( Messages.get( this, "reassembled" ) );
				if (sprite != null) {
					sprite.alpha( 1f );
					sprite.idle();
				}
			}
			spend( TICK );
			return true;
		}

		//消化期：不可攻击和索敌，逐回合恢复（可被攻击，不反击）
		if (digestTurns > 0) {
			digestTurns--;
			int heal = Math.min( digestRemaining, Math.max( 1, digestRemaining / (digestTurns + 1) ) );
			if (heal > 0) {
				heal = Math.min( heal, HT - HP );
				if (heal > 0) {
					HP += heal;
					digestRemaining -= heal;
					if (sprite != null && sprite.visible) {
						sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
			}
			if (digestTurns <= 0) {
				digestRemaining = 0;
			}
			spend( TICK );
			return true;
		}

		//投喂：脚下的肉堆（扔肉到宠物所在格即回血）
		if (tryFeedHere()) {
			spend( TICK );
			return true;
		}

		boolean result = super.act();

		//脱战恢复：3回合/1%最大HP（水上1回合）
		if (Dungeon.level != null && (enemy == null || !enemy.isAlive())) {
			int regenInterval = (pos >= 0 && pos < Dungeon.level.length()
					&& Dungeon.level.water[pos] && !flying) ? 2 : PiranhaPlant.REGEN_TURNS;
			idleRegenTurns++;
			if (idleRegenTurns >= regenInterval) {
				idleRegenTurns = 0;
				if (HP < HT) {
					int heal = Math.min( Math.max( 1, Math.round( HT * 0.01f ) ), HT - HP );
					HP += heal;
					if (sprite != null && sprite.visible) {
						sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
			}
		} else {
			idleRegenTurns = 0;
		}

		return result;
	}

	/** 吃掉脚下肉堆中的一个肉：恢复15点血量。 */
	protected boolean tryFeedHere() {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return false;
		Heap h = Dungeon.level.heaps.get( pos );
		if (h == null) return false;
		Item consumed = null;
		for (Item it : h.items) {
			if (PiranhaPlant.isMeat( it )) { consumed = it; break; }
		}
		if (consumed == null) return false;

		h.remove( consumed );
		if (sprite != null) {
			sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 8 );
		}
		if (HP < HT) {
			int heal = Math.min( PiranhaPlant.FEED_HEAL, HT - HP );
			HP += heal;
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
			}
		}
		return true;
	}

	//======================== 吞噬 ========================

	/** 宠物吞噬触发到带盾目标时只摧毁盾牌。 */
	protected boolean destroyDevourShield( Char target ) {
		if (!PiranhaPlant.hasDevourShield( target )) return false;
		if (sprite != null && sprite.parent != null) {
			sprite.attack( target.pos );
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.burnShield(
				target, Integer.MAX_VALUE );
		if (target instanceof Mob && ((Mob) target).shieldPool() != null) {
			((Mob) target).shieldPool().shatter();
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "shield_break" ) );
		}
		spend( attackDelay() );
		return true;
	}

	protected int digestDuration() {
		return SummonRing.isWorn()
				? PiranhaPlant.DIGEST_TURNS_WITH_SUMMON_RING
				: PiranhaPlant.DIGEST_TURNS;
	}

	/** 目标是否可被吞噬（非BOSS/次级BOSS，且不是点名的大体型单位）。 */
	protected boolean canDevour( Char target ) {
		return target != null && target.isAlive()
				&& !Char.hasProp( target, Char.Property.BOSS )
				&& !Char.hasProp( target, Char.Property.MINIBOSS )
				&& !PiranhaPlant.isTooLargeToDevour( target );
	}

	/** 直接吞噬：目标走正常死亡路径，自身进入消化期。 */
	protected boolean devour( Char target ) {
		if (!canDevour( target )) return false;
		if (destroyDevourShield( target )) return true;
		if (sprite != null && sprite.parent != null) {
			sprite.attack( target.pos );
		}
		//吞噬音放在目标死亡结算之前：目标若是英雄会切到失败结算，之后再播音效可能被场景切换吞掉
		PiranhaPlant.playDevourSound();
		//宠物吞噬同样不能给英雄结算击杀回血/击杀天赋。
		target.die( new PiranhaPlant.DevourCause( this ) );
		startDigest();
		gainDevourGrowth();
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "devour" ) );
		}
		spend( attackDelay() );
		return true;
	}

	/** 吞噬成长：每次吞噬 +2 最大生命，不再增加攻击力，最多 20 层。 */
	protected void gainDevourGrowth() {
		if (devourStacks >= DEVOUR_STACK_MAX) return;
		devourStacks++;
		HT += DEVOUR_HT_GAIN;
		HP = Math.min( HT, HP + DEVOUR_HT_GAIN );
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.POSITIVE, "+" + DEVOUR_HT_GAIN );
		}
		syncMemoryIfOwned();
	}

	protected void startDigest() {
		digestTurns = digestDuration();
		digestRemaining = PiranhaPlant.DIGEST_BASE_HEAL + Math.round( HT * PiranhaPlant.DIGEST_HT_RATIO );
		enemy = null;
	}

	/** 变种尝试吞噬概率（大嘴 25%，普通 0）。 */
	protected float swallowAttemptChance() {
		return 0f;
	}

	/** 变种尝试吞噬成功概率（15%）。 */
	protected float swallowSuccessChance() {
		return 0.15f;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		//大体型单位（玩家点名名单）无法吞噬：不掷吞噬尝试，直接正常攻击
		if (PiranhaPlant.isTooLargeToDevour( enemy )) {
			return super.doAttack( enemy );
		}
		//特性2：将要攻击 HP<15% 的敌人（BOSS/次级BOSS除外）→ 直接吞噬
		if (canDevour( enemy )
				&& enemy.HP < Math.max( 1, Math.round( enemy.HT * PiranhaPlant.DEVOUR_HP_RATIO ) )) {
			return devour( enemy );
		}
		//变种：25% 概率尝试直接吞噬非BOSS敌人（含次级BOSS）
		float attempt = swallowAttemptChance();
		if (attempt > 0 && Random.Float() < attempt) {
			if (canDevour( enemy ) && Random.Float() < swallowSuccessChance()) {
				return devour( enemy );
			}
			//尝试失败：该次攻击不造成伤害
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "swallow_fail" ) );
			}
			if (sprite != null && sprite.parent != null) {
				sprite.attack( enemy.pos );
			}
			spend( attackDelay() );
			return true;
		}
		return super.doAttack( enemy );
	}

	//======================== 伤害 / 凝滞（召唤物戒指） ========================

	@Override
	public void damage( int dmg, Object src ) {
		refreshReassemblyPermission();
		//凝滞中：免疫一切伤害
		if (reassembling) {
			return;
		}
		lastDamageWasFire = PiranhaPlant.isFireSource( src );
		if (dmg > 0 && lastDamageWasFire) {
			dmg *= 3;          //十分怕火：受到三倍火焰伤害
		}
		super.damage( dmg, src );
	}

	//凝滞中：免疫判定（攻击方显示"无敌"）
	@Override
	public boolean isInvulnerable( Class effect ) {
		refreshReassemblyPermission();
		return reassembling || super.isInvulnerable( effect );
	}

	/** 凝滞只在佩戴戒指期间有效；移除后恢复普通战斗状态。 */
	public void refreshReassemblyPermission() {
		if (reassembling && !SummonRing.isWorn()) {
			reassembling = false;
			if (sprite != null) {
				sprite.alpha(1f);
				sprite.idle();
			}
		}
	}

	public boolean isReassembling() {
		refreshReassemblyPermission();
		return reassembling;
	}

	@Override
	public boolean isAlive() {
		refreshReassemblyPermission();
		//与宠物史莱姆保持同一条致死入口：只有当前确实佩戴召唤物戒指时，
		//非火焰致死才转入凝滞；没有戒指时直接按普通死亡处理。
		if (HP <= 0 && !reassembling && !lastDamageWasFire && SummonRing.isWorn()) {
			enterReassembly();
			return true;
		}
		return super.isAlive();
	}

	@Override
	public void die( Object cause ) {
		refreshReassemblyPermission();
		//兜底：直接走 die() 的致死路径同样先判凝滞（非火焰）
		if (HP <= 0 && !reassembling && !PiranhaPlant.isFireSource(cause) && SummonRing.isWorn()) {
			enterReassembly();
			return;
		}
		//死亡瞬间把成长快照存入英雄身上的静默追踪buff，进入新楼层时满血复活
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			PetPlantMemory mem = Buff.affect( Dungeon.hero, PetPlantMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.leftBehind = false;
			mem.isBig = (this instanceof PetBigMouthPlant);
			mem.level = petLevel;
			mem.exp = petExp;
		}
		GLog.n( Messages.get( this, "die" ) );
		super.die( cause );
	}

	/** 进入「凝滞」：原地静止、清状态与索敌、半透明；之后每回合 +5(水上+10) 直到满血。 */
	private void enterReassembly() {
		HP = 1;
		reassembling = true;
		//卸除自身状态（保留召唤物戒指生命光环，避免HT来回抖动）
		for (Buff b : buffs().toArray( new Buff[0] )) {
			if (b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonRingBoost) {
				continue;
			}
			if (b.type == Buff.buffType.NEGATIVE && !(b instanceof Doom) && !(b instanceof Cripple)) {
				b.detach();
			}
		}
		//清索敌与消化，进入凝滞
		enemy = null;
		digestTurns = 0;
		digestRemaining = 0;
		state = WANDERING;
		if (sprite != null) {
			sprite.alpha( 0.6f );
			sprite.idle();
		}
		GLog.w( Messages.get( this, "reassembling" ) );
	}

	//======================== 记忆 / 进层保底 ========================

	private static int floorKey() {
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	/** 是否存在存活的宠物食人花实例（含凝滞中）。 */
	private static boolean hasLivingPet() {
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof PetPiranhaPlant && m.isAlive()) return true;
			}
		}
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetPiranhaPlant && ch.isAlive()) return true;
		}
		return false;
	}

	private static boolean onDungeonFloor() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return false;
		if (Dungeon.depth <= 0 || Dungeon.hero.pos < 0) return false;
		return com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
	}

	/**
	 * 天赋「食人花」：英雄身边立刻生成 1 只随机宠物（普通/大嘴各 50%）。
	 * 身边没有空格时只登记记忆，交给巡检/换层保底稍后自动补出。
	 */
	public static void spawnTalentPet() {
		if (Dungeon.hero == null) return;

		PetPiranhaPlant pet = Random.Int( 2 ) == 0 ? new PetPiranhaPlant() : new PetBigMouthPlant();
		pet.talentPet = true;

		int cell = -1;
		if (Dungeon.level != null) {
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = Dungeon.hero.pos + n;
				if (Dungeon.level.insideMap( c ) && Dungeon.level.passable[c]
						&& !Dungeon.level.avoid[c] && Actor.findChar( c ) == null) {
					cell = c;
					break;
				}
			}
		}

		if (cell != -1) {
			pet.pos = cell;
			GameScene.add( pet );
			Dungeon.level.occupyCell( pet );
			markOwned( pet );
			GLog.p( "食人花：获得宠物【" + Messages.get( pet, "name" ) + "】" );
			return;
		}

		PetPlantMemory mem = Buff.affect( Dungeon.hero, PetPlantMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.isBig = (pet instanceof PetBigMouthPlant);
		mem.talentPet = true;
		mem.devourStacks = 0;
		mem.level = 1;
		mem.exp = 0;
		mem.lastFloorKey = floorKey();
		GLog.w( "食人花：身边没有空格，宠物将在稍后自动出现" );
	}

	/** 登记"玩家已拥有宠物食人花"（驯服/控制台生成瞬间调用）。 */
	public static void markOwned( PetPiranhaPlant pet ) {
		if (Dungeon.hero == null) return;
		PetPlantMemory mem = Buff.affect( Dungeon.hero, PetPlantMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.lastFloorKey = floorKey();
		captureSnapshot( pet, mem );
	}

	/** 把宠物当前成长写入记忆快照。 */
	private static void captureSnapshot( PetPiranhaPlant pet, PetPlantMemory mem ) {
		mem.isBig = (pet instanceof PetBigMouthPlant);
		mem.talentPet = pet.talentPet;
		mem.devourStacks = pet.devourStacks;
		mem.level = pet.petLevel;
		mem.exp = pet.petExp;
	}

	private void syncMemoryIfOwned() {
		if (Dungeon.hero == null) return;
		PetPlantMemory mem = Dungeon.hero.buff( PetPlantMemory.class );
		if (mem != null && mem.owned) captureSnapshot( this, mem );
	}

	/**
	 * 进层保底（GameScene 每层调用）：
	 * 1) 场上有存活宠物 → 登记/刷新快照；
	 * 2) 已死亡 → 仅在真正的新楼层复活；
	 * 3) 非死亡却不在场上 → 直接还原。
	 */
	public static void ensureOnFloor( boolean newFloorDescend ) {
		if (!onDungeonFloor()) return;
		PetPlantMemory mem = Dungeon.hero.buff( PetPlantMemory.class );

		if (hasLivingPet()) {
			if (mem == null) mem = Buff.affect( Dungeon.hero, PetPlantMemory.class );
			mem.owned = true;
			mem.dead = false;
			mem.leftBehind = false;
			mem.lastFloorKey = floorKey();
			for (Char ch : Actor.chars()) {
				if (ch instanceof PetPiranhaPlant && ch.isAlive()) {
					captureSnapshot( (PetPiranhaPlant) ch, mem );
				}
			}
			return;
		}

		if (mem == null || !mem.owned) return;

		if (mem.dead) {
			if (newFloorDescend && spawnRevived( mem, Integer.MAX_VALUE )) {
				GLog.p( Messages.get( PetPiranhaPlant.class, "revive" ) );
			}
			return;
		}

		if (mem.leftBehind) return;

		if (spawnRevived( mem, Integer.MAX_VALUE )) {
			GLog.w( Messages.get( PetPiranhaPlant.class, "restore" ) );
		}
	}

	/** 本层巡检（PetPlantMemory.act 每3心跳一次）：本层失踪即刻还原。 */
	public static void watchdogSweep() {
		if (!onDungeonFloor()) return;
		PetPlantMemory mem = Dungeon.hero.buff( PetPlantMemory.class );
		if (mem == null || !mem.owned || mem.dead || mem.leftBehind) return;
		if (mem.lastFloorKey != floorKey()) return;
		if (hasLivingPet()) return;
		if (spawnRevived( mem, Integer.MAX_VALUE )) {
			GLog.w( Messages.get( PetPiranhaPlant.class, "restore" ) );
		}
	}

	/** 本次换层刻意不带跨层盟友（金库 branch 切换）时标记：宠物留在原层。 */
	public static void noteLeftBehindOnTransition() {
		if (Dungeon.hero == null) return;
		PetPlantMemory mem = Dungeon.hero.buff( PetPlantMemory.class );
		if (mem != null && mem.owned) mem.leftBehind = true;
	}

	/**
	 * 复活核心：在英雄相邻安全空格生成一只按记忆成长的宠物食人花，HP = min(hp, HT)。
	 * 当前层已存在存活宠物 → 不复活；无空格 → 失败。
	 */
	private static boolean spawnRevived( PetPlantMemory mem, int hp ) {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetPiranhaPlant && ch.isAlive()) {
				return false;
			}
		}

		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = Dungeon.hero.pos + n;
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.passable[c] && !Dungeon.level.avoid[c]
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return false;

		PetPiranhaPlant pet = mem.isBig ? new PetBigMouthPlant() : new PetPiranhaPlant();
		pet.talentPet = mem.talentPet;
		pet.devourStacks = Math.max( 0, Math.min( DEVOUR_STACK_MAX, mem.devourStacks ) );
		pet.petLevel = Math.max( 1, Math.min( MAX_LEVEL, mem.level ) );
		pet.petExp = Math.max( 0, mem.exp );
		pet.defenseSkill = Math.max(0, 12 - (pet.petLevel - 1));
		pet.HT = baseHT( pet.petLevel ) + pet.devourStacks * DEVOUR_HT_GAIN;
		pet.HP = Math.max( 1, Math.min( hp, pet.HT ) );
		pet.pos = Random.element( spots );

		//先乐观清除死亡标记：放置瞬间致死会被 die() 重新置回 true
		mem.dead = false;

		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		if (mem.dead) {
			//放置瞬间即致死：保留死亡标记，下次换层再尝试
			return false;
		}

		mem.owned = true;
		mem.lastFloorKey = floorKey();
		return true;
	}

	//======================== 描述 / 存档 ========================

	@Override
	public String description() {
		//显示与实际普攻同口径：吃召唤物戒指的攻击加成（参考宠物史莱姆）
		int minAtk = Math.max( 0, Math.round( SummonRingFuncs.applyAttackBonus( this, minAtk() ) ) );
		int maxAtk = Math.max( 0, Math.round( SummonRingFuncs.applyAttackBonus( this, maxAtk() ) ) );
		return Messages.get( this, "desc", petLevel, HP, HT, minAtk, maxAtk,
				petExp, maxExp(),
				SummonRing.isWorn()
						? Messages.get( this, "reassembly_on" )
						: Messages.get( this, "reassembly_off" ) );
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		//读档恢复凝滞表现
		if (reassembling && sprite != null) {
			sprite.alpha( 0.6f );
			sprite.idle();
		}
	}

	private static final String PET_LEVEL     = "plantpet_level";
	private static final String PET_EXP       = "plantpet_exp";
	private static final String TALENT_PET    = "plantpet_talent_pet";
	private static final String DEVOUR_STACKS = "plantpet_devour_stacks";
	private static final String DIGEST_TURNS  = "plantpet_digest_turns";
	private static final String DIGEST_LEFT   = "plantpet_digest_left";
	private static final String IDLE_REGEN    = "plantpet_idle_regen";
	private static final String REASSEMBLING  = "plantpet_reassembling";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PET_LEVEL, petLevel );
		bundle.put( PET_EXP, petExp );
		bundle.put( TALENT_PET, talentPet );
		bundle.put( DEVOUR_STACKS, devourStacks );
		bundle.put( DIGEST_TURNS, digestTurns );
		bundle.put( DIGEST_LEFT, digestRemaining );
		bundle.put( IDLE_REGEN, idleRegenTurns );
		bundle.put( REASSEMBLING, reassembling );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		petLevel = Math.max( 1, bundle.getInt( PET_LEVEL ) );
		petExp = Math.max( 0, bundle.getInt( PET_EXP ) );
		talentPet = bundle.contains( TALENT_PET ) && bundle.getBoolean( TALENT_PET );
		devourStacks = bundle.contains( DEVOUR_STACKS )
				? Math.max( 0, Math.min( DEVOUR_STACK_MAX, bundle.getInt( DEVOUR_STACKS ) ) ) : 0;
		digestTurns = bundle.getInt( DIGEST_TURNS );
		digestRemaining = bundle.getInt( DIGEST_LEFT );
		idleRegenTurns = bundle.getInt( IDLE_REGEN );
		reassembling = bundle.contains( REASSEMBLING ) && bundle.getBoolean( REASSEMBLING );
		//按等级重算最大生命（存档中 HT 可能来自旧等级快照），吞噬成长另加
		HT = Math.max(1, baseHT( petLevel ) + devourStacks * DEVOUR_HT_GAIN
				+ com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonRingBoost.bonusOf(this));
		defenseSkill = Math.max(0, 12 - (petLevel - 1));
		if (HP > HT) HP = HT;
	}
}

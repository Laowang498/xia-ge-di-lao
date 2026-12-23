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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.BigShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedBigShrimp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedGiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MeatPie;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.PhantomMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PiranhaPlantSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.noosa.audio.Sample;

/**
 * 食人花（2026-11-04）：前 15 层秘境花园特殊房间 15% 概率出现（75%/25% 分为大嘴变种）。
 * 数值：HP42 / 攻击18~40 / 防御0 / 闪避12 / 命中100 / 视野1格（无视隐身）。
 * （2026-11-08 玩家口径：基础血量 60 → 42；大嘴变种继承同一血量，宠物食人花基础血量同步下调）
 * 掉落：必定掉落随机种子。
 * 未驯服时攻击任何进入范围的单位（含其他怪物/中立怪/玩家）。
 * 特性1：草坪上防御2~12；受到三倍火焰伤害。
 * 特性2：将要攻击 HP<15% 的单位（BOSS/次级BOSS除外）改为直接吞噬，
 *        普通6回合、召唤物戒指4回合内恢复 30+10%最大HP（期间不可攻击和索敌）。
 * 脱战恢复：3回合/1%最大HP（水上1回合）。
 * 驯服：投喂肉类食物（含踩上地上肉堆），15%概率，保底6个；
 *       驯服后转为 PetPiranhaPlant（宠物），已驯服投喂肉回15HP。
 */
public class PiranhaPlant extends Mob {

	{
		spriteClass = PiranhaPlantSprite.class;

		HP = HT = 42;      //2026-11-08 玩家口径：60 → 42
		defenseSkill = 12;     //闪避12
		EXP = 12;
		viewDistance = 1;      //视野仅1格

		alignment = Alignment.ENEMY;
		state = WANDERING;

		//以自定义 act 全权驱动（站桩式行为，不走标准游荡 AI）
		intelligentAlly = false;
	}

	//======================== 常量 ========================

	/** 单次投喂驯服概率。 */
	public static final float TAME_CHANCE = 0.15f;
	/** 保底：累计投喂次数达到该值时必定驯服（第 6 个肉）。 */
	public static final int TAME_GUARANTEE = 6;
	/** 已驯服宠物被投喂肉恢复的血量。 */
	public static final int FEED_HEAL = 15;
	/** 吞噬触发：目标血量低于最大生命值的该比例。 */
	public static final float DEVOUR_HP_RATIO = 0.15f;
	/** 吞噬消化总回复量基础值。 */
	public static final int DIGEST_BASE_HEAL = 30;
	/** 吞噬消化总回复量最大生命比例。 */
	public static final float DIGEST_HT_RATIO = 0.10f;
	/** 普通吞噬消化持续回合。 */
	public static final int DIGEST_TURNS = 6;
	/** 佩戴召唤物戒指时的吞噬消化持续回合。 */
	public static final int DIGEST_TURNS_WITH_SUMMON_RING = 4;
	/** 脱战恢复：每几回合恢复 1% 最大HP（水上为 1 回合）。 */
	public static final int REGEN_TURNS = 3;

	//======================== 状态 ========================

	/** 累计投喂次数（保底用，随存档保存）。 */
	public int feedCount = 0;
	/** 初始出生格（大嘴脱战返回用）。 */
	public int spawnPos = -1;
	/** 消化剩余回合。 */
	protected int digestTurns = 0;
	/** 消化剩余总回复量。 */
	protected int digestRemaining = 0;
	/** 脱战回血计数。 */
	protected int idleRegenTurns = 0;
	/** 最近一次伤害是否为火焰（宠物戒指凝滞判定用）。 */
	protected boolean lastDamageWasFire = false;

	//======================== 数值 ========================

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			viewDistance = 8;
			digestTurns = 0;
			digestRemaining = 0;
		}
	}

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 18, 40 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 100;            //命中100
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		//草坪上防御2~12，其余0
		if (onGrass()) {
			return Random.NormalIntRange( 2, 12 );
		}
		return 0;
	}

	/** 是否站在草坪上（草地/高草/犁过的草）。 */
	protected boolean onGrass() {
		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) return false;
		int t = Dungeon.level.map[pos];
		return t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS;
	}

	//======================== 伤害（火焰三倍） ========================

	/** 火焰类伤害来源判据（沿用 SnowMountainBigfoot/IceBlock 口径）。 */
	public static boolean isFireSource( Object src ) {
		return src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.FireDamage
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
	}

	/** 食人花与其天赋宠物形态的统一伤害来源判据。 */
	public static boolean isPiranhaSource( Object src ) {
		return src instanceof PiranhaPlant || src instanceof PetPiranhaPlant;
	}

	@Override
	public void damage( int dmg, Object src ) {
		lastDamageWasFire = isFireSource( src )
				|| (chessUnit != null && com.shatteredpixel.shatteredpixeldungeon.ChessKit.isFireDamageSource( src ));
		if (dmg > 0 && lastDamageWasFire) {
			dmg *= 3;          //十分怕火：受到三倍火焰伤害
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "fire_weak" ) );
			}
		}
		// 棋局：三星时吞噬（消化）期间具有 30% 伤害减免
		if (chessUnit != null && chessUnit.star >= 3 && digestTurns > 0 && dmg > 0) {
			dmg = Math.max( 1, Math.round( dmg * 0.70f ) );
		}
		super.damage( dmg, src );
	}

	//======================== 每回合 ========================

	@Override
	protected boolean act() {

		if (Dungeon.level == null) {
			diactivate();
			return true;
		}

		// 棋局模式：关闭驯服与吃肉，自由移动索敌；仅保留吞噬消化期
		if (chessUnit != null) {
			if (paralysed > 0) {
				spend( TICK );
				return true;
			}
			if (digestTurns > 0) {
				digestTurns--;
				int heal = Math.min( digestRemaining, Math.max( 1, digestRemaining / (digestTurns + 1) ) );
				if (heal > 0) {
					digestRemaining = Math.max( 0, digestRemaining - heal );
					heal( heal );
				}
				if (digestTurns <= 0) {
					digestRemaining = 0;
				}
				spend( TICK );
				return true;
			}
			return super.act();
		}

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		//1) 消化期：不可攻击和索敌，逐回合恢复（可被攻击，不反击）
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

		//2) 先吃脚下的肉（2026-11-29 修复「丛林之心无法被驯服」）：
		//   丛林之心视野 4 格，玩家几乎总在它的视野内；旧顺序是「有敌人先战斗、脱战才进食」，
		//   于是扔到它身上的肉永远不会被吃、驯服判定永远不触发。
		//   这里只处理**脚下格**的肉（投喂驯服入口）；相邻格的肉仍按脱战后走过去吃，避免战斗中贪吃被风筝。
		if (heapHasMeat( pos )) {
			consumeMeat( pos );
			spend( TICK );
			return true;
		}

		//3) 索敌：视野内任何单位，无视隐身
		Char foe = findFoe();
		if (foe != null) {
			enemy = foe;
			target = foe.pos;
			state = HUNTING;
			if (Dungeon.level.adjacent( pos, foe.pos ) && canAttack( foe )) {
				return doAttack( foe );
			}
			if (!Dungeon.level.adjacent( pos, foe.pos ) && canRangedAttack( foe )) {
				return doRangedAttack( foe );
			}
			spend( TICK );
			return true;
		}
		state = WANDERING;
		//敌人暂时离开视野但仍存活时仍属于战斗中，不能开始脱战回血。
		if (enemy != null && enemy.isAlive()) {
			idleRegenTurns = 0;
			spend( TICK );
			return true;
		}

		//4) 大嘴变种：脱战返回初始位置
		if (returnToSpawn()) {
			return true;
		}

		//5) 进食地上的肉（驯服判定入口）
		if (tryEatMeat()) {
			return true;
		}

		//6) 脱战恢复：3回合/1%最大HP（水上1回合）
		int regenInterval = (Dungeon.level.water[pos] && !flying) ? 2 : REGEN_TURNS;
		idleRegenTurns++;
		if (idleRegenTurns >= regenInterval) {
			idleRegenTurns = 0;
			if (HP < HT) {
				int heal = Math.max( 1, Math.round( HT * 0.01f ) );
				heal = Math.min( heal, HT - HP );
				HP += heal;
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
				}
			}
		}

		spend( TICK );
		return true;
	}

	/** 视野内最近的存活单位（无视隐身；排除自身）。 */
	protected Char findFoe() {
		if (fieldOfView == null) return null;
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			//无视隐身：不跳过 invisible
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestD) {
				bestD = d;
				best = ch;
			}
		}
		return best;
	}

	/** 大嘴变种覆写：脱战后走向初始出生格。返回 true 表示本回合已消耗。 */
	protected boolean returnToSpawn() {
		return false;
	}

	/** 远程变种攻击入口，普通食人花默认关闭。 */
	protected boolean canRangedAttack( Char foe ) {
		return false;
	}

	protected boolean doRangedAttack( Char foe ) {
		return false;
	}

	//======================== 吞噬 ========================

	/**
	 * 大体型单位：无法被食人花/大嘴食人花/宠物食人花吞噬（2026-11-15 玩家口径）。
	 * 名单仅包含玩家点名的单位：黑暗战甲、DM-200/DM-201、蕴魔机器人、黑暗持盾战甲、
	 * 吸血鬼伯爵、魔像/狂暴魔像、黑暗触手、豺狼地卜师、水晶守卫、腐莓核心、巨型元素、
	 * 巨人僵尸/红眼巨人僵尸。
	 * 注意：DM-201 继承 DM200，红眼巨人僵尸继承 GiantZombie，因此父类判定即可覆盖子类。
	 * 玩家明确要求“只用我提到的”，故这里不做通用 Property.LARGE 拦截。
	 */
	public static boolean isTooLargeToDevour( Char target ) {
		return target instanceof DarkWarArmor
				|| target instanceof DM200          // DM-200 / DM-201
				|| target instanceof DeathCaveMagicBot
				|| target instanceof DarkShieldArmor
				|| target instanceof VampireCount
				|| target instanceof Golem           // 魔像（狂暴魔像继承 Golem）
				|| target instanceof FrenzyGolem
				|| target instanceof DarkTentacle
				|| target instanceof GnollGeomancer
				|| target instanceof CrystalGuardian
				|| target instanceof RotHeart
				|| target instanceof VaultBossElemental
				|| target instanceof GiantZombie;   // 巨人僵尸 / 红眼巨人僵尸
	}

	/** 目标是否可被吞噬（非BOSS/次级BOSS，且不是点名的大体型单位）。 */
	protected boolean canDevour( Char target ) {
		if (target == null || !target.isAlive()) return false;
		if (target instanceof Mob) {
			Mob m = (Mob) target;
			if (m.chessBoss || m.chessInvulnerable()) return false;
			// 普通、大嘴及其子类统一按实时星级判断；先于吞噬掷骰和破盾，不限制正常攻击。
			if (chessUnit != null && m.chessUnit != null && m.chessUnit.star > chessUnit.star
					&& DungeonChessEventController.standalone()) return false;
		}
		return !Char.hasProp( target, Char.Property.BOSS )
				&& !Char.hasProp( target, Char.Property.MINIBOSS )
				&& !isTooLargeToDevour( target );
	}

	/** 吞噬消化时长：召唤物戒指会缩短食人花的消化窗口（棋局固定 6 回合）。 */
	protected int digestDuration() {
		if (chessUnit != null) return DIGEST_TURNS;
		return SummonRing.isWorn() ? DIGEST_TURNS_WITH_SUMMON_RING : DIGEST_TURNS;
	}

	/** 目标是否仍有可摧毁的盾牌。 */
	protected static boolean hasDevourShield( Char target ) {
		if (target == null) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding(target) > 0) {
			return true;
		}
		return target instanceof Mob
				&& ((Mob) target).shieldPool() != null
				&& !((Mob) target).shieldPool().broken()
				&& ((Mob) target).shieldPool().hp() > 0;
	}

	/** 吞噬触发到带盾目标时只摧毁盾牌，不进入死亡和消化流程。 */
	protected boolean destroyDevourShield( Char target ) {
		if (!hasDevourShield(target)) return false;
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

	protected static void playDevourSound() {
		Sample.INSTANCE.play( Assets.Sounds.BIGMOUTH_DEVOUR );
	}

	/** 直接吞噬：目标走正常死亡路径，自身进入消化期。 */
	protected boolean devour( Char target ) {
		if (!canDevour( target )) return false;
		if (destroyDevourShield( target )) return true;
		if (sprite != null && sprite.parent != null) {
			sprite.attack( target.pos );      //演出：咬合
		}
		//吞噬音放在目标死亡结算之前：目标若是英雄会切到失败结算，之后再播音效可能被场景切换吞掉
		playDevourSound();
		if (chessUnit != null && target instanceof Mob) {
			int dealt = Math.max( 0, target.HP );
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.recordCombatDamage( this, (Mob) target );
			if (dealt > 0) {
				com.shatteredpixel.shatteredpixeldungeon.ChessStats.addDealt(
						chessUnit, dealt, com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.OTHER );
			}
			target.lastHitAttacker = this;
		}
		//吞噬是食人花自己的击杀，不应被引擎归因成英雄阵营击杀，
		//否则「击杀回血」等玩家词条会在食人花吃人时错误触发。
		target.die( new DevourCause( this ) );
		startDigest();
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "devour" ) );
		}
		spend( attackDelay() );
		return true;
	}

	/** 吞噬击杀标记：保留死亡来源信息，同时阻断英雄击杀奖励归因。 */
	public static final class DevourCause {
		public final Char plant;

		public DevourCause( Char plant ) {
			this.plant = plant;
		}
	}

	/** 进入消化期：普通 6 回合，召唤物戒指下 4 回合，恢复 30+10%最大HP。 */
	protected void startDigest() {
		digestTurns = digestDuration();
		digestRemaining = DIGEST_BASE_HEAL + Math.round( HT * DIGEST_HT_RATIO );
		enemy = null;
	}

	/** 棋局子类调用：跳过普通食人花低血吞噬，直接走标准近战攻击。 */
	protected boolean doNormalChessAttack( Char enemy ) {
		return super.doAttack( enemy );
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessUnit != null) {
			// 棋局食人花：攻击血量低于 20% 的非 BOSS 且非大体型敌人时有 30% 概率吞噬
			if (canDevour( enemy )
					&& enemy.HP < Math.max( 1, Math.round( enemy.HT * 0.20f ) )
					&& Random.Float() < 0.30f) {
				return devour( enemy );
			}
			return super.doAttack( enemy );
		}
		//特性2：将要攻击 HP<15% 的单位（BOSS/次级BOSS除外）→ 直接吞噬
		if (canDevour( enemy )
				&& enemy.HP < Math.max( 1, Math.round( enemy.HT * DEVOUR_HP_RATIO ) )) {
			return devour( enemy );
		}
		return super.doAttack( enemy );
	}

	//======================== 掉落 ========================

	/** 必定掉落随机种子。 */
	@Override
	public void rollToDropLoot() {
		Item seed = Generator.random( Generator.Category.SEED );
		if (seed != null && Dungeon.level != null && pos >= 0) {
			Dungeon.level.drop( seed, pos ).sprite.drop();
		}
	}

	//======================== 投喂 / 驯服 ========================

	/** 肉类食物清单（投喂驯服/回血用；用户已确认全清单）。 */
	public static boolean isMeat( Item it ) {
		return it instanceof MysteryMeat
				|| it instanceof ChargrilledMeat
				|| it instanceof StewedMeat
				|| it instanceof FrozenCarpaccio
				|| it instanceof MeatPie
				|| it instanceof HoneyBeef
				|| it instanceof PhantomMeat
				|| it instanceof GiantHeart
				|| it instanceof CookedGiantHeart
				|| it instanceof RawTurkeyMeat
				|| it instanceof CookedTurkeyMeat
				|| it instanceof BigShrimp
				|| it instanceof CookedBigShrimp;
	}

	/** 脚下(或相邻)是否有肉可吃；有则走向/吃掉。驯服判定入口。 */
	protected boolean tryEatMeat() {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return false;

		//站own格直接吃；否则找相邻 1 格的肉（植物不追肉，视野本就 1 格）
		int meatCell = -1;
		if (heapHasMeat( pos )) {
			meatCell = pos;
		} else {
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
				int c = pos + n;
				if (c >= 0 && c < Dungeon.level.length() && heapHasMeat( c )) {
					meatCell = c;
					break;
				}
			}
		}
		if (meatCell == -1) return false;

		if (meatCell == pos) {
			consumeMeat( meatCell );
			spend( TICK );
			return true;
		}

		//肉在相邻格：走过去吃（不跨视野索肉）
		int old = pos;
		if (getCloser( meatCell )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		return false;
	}

	protected boolean heapHasMeat( int cell ) {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return false;
		Heap h = Dungeon.level.heaps.get( cell );
		if (h == null) return false;
		for (Item it : h.items) {
			if (isMeat( it )) return true;
		}
		return false;
	}

	/** 吃掉肉堆里的一个肉。野生：驯服判定；宠物：回15HP（宠物类覆写 feedEffect）。 */
	protected void consumeMeat( int cell ) {
		Heap h = Dungeon.level.heaps.get( cell );
		if (h == null) return;
		Item consumed = null;
		for (Item it : h.items) {
			if (isMeat( it )) { consumed = it; break; }
		}
		if (consumed == null) return;
		h.remove( consumed );

		feedCount++;
		onFed();
	}

	/** 投喂效果（野生=驯服判定；宠物=回15HP）。 */
	protected void onFed() {
		if (sprite != null) {
			sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 8 );
		}
		//保底：第 6 个肉必定驯服
		if (feedCount >= TAME_GUARANTEE || Random.Float() < TAME_CHANCE) {
			GLog.p( Messages.get( this, "tamed" ) );
			becomePet();
		} else {
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "tame_fail" ) );
			}
		}
	}

	/** 原地驯服为宠物（保留位置与血量比例）；子类按变种生成对应宠物。 */
	protected void becomePet() {
		if (Dungeon.level == null) return;

		PetPiranhaPlant pet = createPet();
		float ratio = HT > 0 ? HP / (float) HT : 1f;
		pet.HP = Math.max( 1, Math.min( pet.HT, Math.round( pet.HT * ratio ) ) );
		int p = pos;

		Dungeon.level.mobs.remove( this );
		if (sprite != null) {
			sprite.killAndErase();
		}
		destroy();

		pet.pos = p;
		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		PetPiranhaPlant.markOwned( pet );
	}

	protected PetPiranhaPlant createPet() {
		return new PetPiranhaPlant();
	}

	//======================== 存档 ========================

	private static final String FEED_COUNT   = "plant_feed_count";
	private static final String SPAWN_POS    = "plant_spawn_pos";
	private static final String DIGEST_TURNS_KEY = "plant_digest_turns";
	private static final String DIGEST_LEFT  = "plant_digest_left";
	private static final String IDLE_REGEN   = "plant_idle_regen";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FEED_COUNT, feedCount );
		bundle.put( SPAWN_POS, spawnPos );
		bundle.put( DIGEST_TURNS_KEY, digestTurns );
		bundle.put( DIGEST_LEFT, digestRemaining );
		bundle.put( IDLE_REGEN, idleRegenTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		feedCount = bundle.getInt( FEED_COUNT );
		spawnPos = bundle.contains( SPAWN_POS ) ? bundle.getInt( SPAWN_POS ) : -1;
		digestTurns = bundle.getInt( DIGEST_TURNS_KEY );
		digestRemaining = bundle.getInt( DIGEST_LEFT );
		idleRegenTurns = bundle.getInt( IDLE_REGEN );
		//读档兜底：出生格无效（如旧档/异常）则视为已在初始位
		//2026-11-05 崩溃修复：loadLevel 流程中 Level.restoreFromBundle 先于 Dungeon.level 赋值执行，
		//此时 Dungeon.level 为 null，直接取 length() 会 NPE 导致下楼读档必崩（日志 debug_20261105_150335）
		if (Dungeon.level == null || spawnPos < 0 || spawnPos >= Dungeon.level.length()) {
			spawnPos = pos;
		}
	}
}

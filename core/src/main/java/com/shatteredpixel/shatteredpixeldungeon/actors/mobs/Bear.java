/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小熊（野生，区域怪）：3~4 层，除观察者模式外每层 10% 补位 1 只（同层至多 1 只）。见 MobSpawner。
 * - 数据：HP50 / 攻击 2~8 / 防御 0 / 命中 11 / 闪避 4 / 攻速 0.5。
 * - 行为：首次发现玩家 → 逃到"离玩家最远、离自身最近"的门后埋伏 → 玩家进门/相邻时打伏击
 *         （伏击=最高伤害 8 且必定命中；词条挑战开启时额外附加 1 回合麻痹）→ 命中 4 次后重复该行为。
 * - 灼烧：自身带灼烧时额外获得恐惧(Terror，持续刷新)并寻找水格灭火（野生/宠物通用）。
 * - 吃肉：视野内地上有肉则优先去吃（原地消耗 2 回合，恢复 20% 最大生命并消耗该肉）。
 * - 掉落：带灼烧死亡 → 必定掉烤肉；否则 15% 掉神秘的肉。
 * - 玩家投掷肉命中 → 25% 概率驯服为宠物熊（见食物 onThrow 钩子）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.ChargrilledMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.StewedMeat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BearSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Bear extends Mob {

	//行为阶段
	private static final int PHASE_WANDER = 0;   // 游荡 / 交回父类状态机
	private static final int PHASE_FLEE   = 1;   // 逃向门后埋伏点
	private static final int PHASE_AMBUSH = 2;   // 埋伏待命
	private static final int PHASE_EAT    = 3;   // 进食中

	private int phase = PHASE_WANDER;
	/** 目标门格与门背对玩家一侧的埋伏格。 */
	private int ambushDoor = -1;
	private int ambushCell = -1;
	/** 已"进入正常战斗"（完成一次伏击后），为 true 时交回父类状态机作战。 */
	private boolean engaged = false;
	/** 本次伏击是否待生效（用于强制最高伤害+必中）。 */
	private boolean ambushStrike = false;
	/** 自上次重置以来已命中次数，达 4 后重新逃跑-埋伏。 */
	private int hitsSinceReset = 0;

	private int eatCell = -1;
	private int eatTurnsLeft = 0;

	/** 棋局：每个敌人首次被小熊攻击时麻痹 1 回合；3 星该次必定暴击。 */
	private final java.util.Set<Char> chessFirstHits =
			java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

	/** 棋局主动技能「咆哮」：冷却 20 回合，初始冷却 8 回合。 */
	public static final int CHESS_ROAR_CD = 20;
	public static final int CHESS_ROAR_INITIAL_CD = 8;
	public static final int CHESS_ROAR_RANGE = 3;
	private int chessRoarCd = CHESS_ROAR_INITIAL_CD;

	public int chessRoarCooldownRemaining() {
		return Math.max(0, chessRoarCd);
	}

	public void onChessControlReceived() {
		if (chessUnit != null && chessUnit.star >= 3 && chessRoarCd > 0) {
			chessRoarCd = Math.max(0, chessRoarCd - 2);
		}
	}

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			chessRoarCd = CHESS_ROAR_INITIAL_CD;
		}
	}

	@Override
	public void advanceChessOpening(int turns) {
		chessRoarCd = Math.max(0, chessRoarCd - turns);
	}

	private void castChessRoar() {
		int star = chessUnit == null ? 1 : Math.max(1, Math.min(3, chessUnit.star));
		// 移除自身控制效果
		Class<?>[] controls = {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class,
				Paralysis.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class,
				Terror.class,
				Dread.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class
		};
		for (Class<?> cls : controls) {
			Buff.detach(this, (Class<? extends Buff>) cls);
		}
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m == null || !m.isAlive() || m.chessUnit == null || m.chessShopDisplay || !m.dueling) continue;
				int dist = Dungeon.level.distance(pos, m.pos);
				if (m.duelTeam == duelTeam && dist <= CHESS_ROAR_RANGE) {
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BearRoar roar =
							Buff.prolong(m, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BearRoar.class, 6f);
					if (roar != null) roar.setStar(star);
				} else if (isChessOpponent(m) && m.HP * 4L < m.HT && !m.chessBoss && !m.isBossMob()) {
					Terror t = Buff.prolong(m, Terror.class, 2f);
					if (t != null) t.object = id();
				}
			}
		}
		chessRoarCd = com.shatteredpixel.shatteredpixeldungeon.ChessActiveSkills.cast(this, CHESS_ROAR_CD);
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.POSITIVE, "咆哮!");
			new Flare(8, 24).color(0xFFD36B, false).show(sprite, 0.75f);
		}
		// 波纹式金色声浪扩散：使用现有 Flare 绘制层，不新增贴图或存档状态。
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m != null && m.isAlive() && m != this && m.chessUnit != null && m.dueling
						&& m.duelTeam == duelTeam && Dungeon.level.distance(pos, m.pos) <= CHESS_ROAR_RANGE
						&& m.sprite != null && m.sprite.visible) {
					new Flare(6, 14).color(0xFFE8A0, false).show(m.sprite, 0.45f);
				}
			}
		}
		spend(TICK);
	}

	@Override
	public void chessPrepareAttack( Char enemy ) {
		if ( chessUnit == null || enemy == null ) return;
		if ( chessFirstHits.add( enemy ) ) {
			if ( chessUnit.star >= 3 ) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
						com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
				if ( kit != null ) kit.forceNextCrit();
			}
			Buff.prolong( enemy, Paralysis.class, 1f );
		}
	}

	{
		spriteClass = BearSprite.class;

		HP = HT = 50;
		defenseSkill = 4;     // 闪避
		baseSpeed = 0.5f;     // 攻速/移速 0.5
		EXP = 5;
		maxLvl = 10;

		alignment = Alignment.ENEMY;
		state = WANDERING;
	}

	/** 可被小熊食用的"肉"集合（野生/宠物通用）。 */
	public static boolean isMeat( Item it ) {
		return it instanceof MysteryMeat || it instanceof ChargrilledMeat
				|| it instanceof StewedMeat || it instanceof CookedTurkeyMeat
				|| it instanceof HoneyBeef;
	}

	@Override
	public int damageRoll() {
		//伏击强制最高伤害
		return ambushStrike ? 8 : Random.NormalIntRange( 2, 8 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 11;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	//======================== 行为 ========================

	@Override
	protected boolean act() {
		// 棋局：咆哮主动技能（初始冷却 8，冷却 20，消耗 1 回合）
		if (chessUnit != null) {
			if (dueling) {
				if (!chessActiveBlocked() && chessRoarCd > 0) {
					chessRoarCd--;
				}
				if (chessRoarCd <= 0 && !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
					castChessRoar();
					return true;
				}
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

		Hero hero = Dungeon.hero;

		//灼烧：额外获得恐惧（持续刷新）并优先寻找水格灭火（原版 Burning 站水里自动熄灭）
		boolean burning = buff( Burning.class ) != null;
		if (burning) {
			Buff.affect( this, Terror.class, Terror.DURATION );
			int water = nearestWaterCell();
			if (water != -1 && pos != water) {
				int old = pos;
				if (stepToward( water )) {
					spend( 1f / speed() );
					return moveSprite( old, pos );
				}
			}
		}

		//被恐惧（含灼烧附加/玩家来源）：中断索敌与埋伏，交回父类状态机（会转入逃跑）
		if (buff( Terror.class ) != null || buff( Dread.class ) != null) {
			return super.act();
		}

		//进食中
		if (phase == PHASE_EAT) {
			eatTurnsLeft--;
			if (eatTurnsLeft <= 0) {
				completeEating();
			}
			spend( TICK );
			return true;
		}

		//吃肉优先：视野内地上有肉 → 走过去吃掉
		int meat = findMeatInFOV();
		if (meat != -1) {
			if (meat == pos) {
				beginEating( meat );
				spend( TICK );
				return true;
			}
			int old = pos;
			if (stepToward( meat )) {
				spend( 1f / speed() );
				return moveSprite( old, pos );
			}
		}

		boolean heroSeen = hero != null && hero.isAlive() && hero.invisible <= 0
				&& hero.pos >= 0 && hero.pos < fieldOfView.length && fieldOfView[hero.pos];

		//埋伏态：看得见玩家就出击（贴脸＝伏击，隔几格＝追上去）；看不见才继续蹲守
		//2026-10-27 修复：此前只有"踩到门格/相邻"才出手，视距内站着不动，玩家在 2 格以外就干瞪眼
		if (phase == PHASE_AMBUSH) {
			if (heroSeen) {
				return ambushAttack( hero );
			}
			spend( TICK );
			return true;
		}

		//逃跑态：奔向埋伏点
		if (phase == PHASE_FLEE) {
			if (ambushCell != -1 && pos == ambushCell) {
				phase = PHASE_AMBUSH;
				spend( TICK );
				return true;
			}
			if (ambushCell != -1) {
				int old = pos;
				if (stepToward( ambushCell )) {
					spend( 1f / speed() );
					return moveSprite( old, pos );
				}
			}
			//无门 / 到不了 → 放弃埋伏，直接进入正常作战
			//（此前只复位 phase：紧接着下面那段会重新制定同一套到不了的埋伏计划 → 每回合原地空耗）
			phase = PHASE_WANDER;
			engaged = true;
		}

		//未进入战斗且发现玩家 → 制定埋伏计划并逃跑；贴身时不搞埋伏，直接打
		//（此前无论计划成功与否都 spend(TICK) 返回：选不到门时永远打不到人）
		if (!engaged && heroSeen && !Dungeon.level.adjacent( pos, hero.pos )) {
			if (startAmbushPlan( hero )) {
				spend( TICK );
				return true;
			}
			engaged = true;
		}

		//交回父类状态机（游荡 / 追击）
		return super.act();
	}

	/** 相邻则伏击（最高伤害+必中），否则走向玩家；不相邻时仅移动、不标记伏击。 */
	private boolean ambushAttack( Char hero ) {
		if (rooted || hero == null) {
			spend( TICK );
			return true;
		}
		if (Dungeon.level.adjacent( pos, hero.pos )) {
			//伏击强制最高伤害+必中：标记后在本次攻击结算中生效（见 attack 覆写）
			ambushStrike = true;
			engaged = true;
			phase = PHASE_WANDER;
			//关键：onAttackComplete 调用的是 enemy 字段，必须先指向英雄，否则伏击会落空
			enemy = hero;
			return doAttack( hero );   //动画/回合消耗/onAttackComplete 全部沿用父类标准链路
		}
		int old = pos;
		if (stepToward( hero.pos )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		//追不过去（隔崖/隔墙）：放弃埋伏，交回父类状态机正常作战
		phase = PHASE_WANDER;
		engaged = true;
		return super.act();
	}

	/** 命中判定钩子：伏击强制必中+最高伤害；统计命中次数，满 4 次重新逃跑-埋伏。 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean isAmbush = ambushStrike;
		if (isAmbush) {
			accMulti = 100f;   // 等效必中
		}
		int hpBefore = enemy != null ? enemy.HP : 0;
		boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		boolean landed = enemy != null && enemy.HP < hpBefore;

		if (isAmbush) {
			ambushStrike = false;
			//词条模式：伏击额外附加 1 回合麻痹
			if (landed && enemy.isAlive() && Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) {
				Buff.affect( enemy, Paralysis.class, 1f );
			}
		}

		if (landed) {
			hitsSinceReset++;
			if (hitsSinceReset >= 4) {
				hitsSinceReset = 0;
				engaged = false;
				phase = PHASE_WANDER;
				ambushDoor = -1;
				ambushCell = -1;
			}
		}
		return result;
	}

	//======================== 逃跑 / 埋伏计划 ========================

	/** 制定埋伏计划：选定门与门后埋伏格，进入逃跑态；无可达门返回 false（由调用方转入正常作战）。 */
	private boolean startAmbushPlan( Char hero ) {
		int[] plan = chooseAmbushDoor( hero.pos );
		if (plan == null) {
			ambushDoor = -1;
			ambushCell = -1;
			phase = PHASE_WANDER;
			return false;
		}
		ambushDoor = plan[0];
		ambushCell = plan[1];
		phase = PHASE_FLEE;
		return true;
	}

	/**
	 * 选门（读法A）：按"门到玩家的寻路距离最远"优先，距离并列时取"离自身最近"的门；
	 * 埋伏点 = 该门相邻可走格中"离玩家最远"的那格（=门背对玩家一侧）。
	 * 返回 {doorCell, ambushCell}；无可达门返回 null。
	 */
	private int[] chooseAmbushDoor( int heroPos ) {
		Level level = Dungeon.level;
		if (level == null || heroPos < 0 || heroPos >= level.length()) return null;

		boolean[] pass = BArray.not( level.solid, null );   // 非实心（含门格）
		PathFinder.buildDistanceMap( heroPos, pass );
		int[] fromHero = PathFinder.distance.clone();

		PathFinder.buildDistanceMap( pos, pass );
		int[] fromSelf = PathFinder.distance.clone();

		int bestDoor = -1, bestCell = -1;
		int bestHeroDist = -1, bestSelfDist = Integer.MAX_VALUE;

		for (int cell = 0; cell < level.length(); cell++) {
			int t = level.map[cell];
			if (t != Terrain.DOOR && t != Terrain.OPEN_DOOR) continue;
			if (fromHero[cell] == Integer.MAX_VALUE) continue;

			//门背对玩家一侧：相邻可走、无单位、离玩家最远的那格
			int farCell = -1, farDist = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c < 0 || c >= level.length()) continue;
				if (!level.passable[c] || level.solid[c]) continue;
				if (Actor.findChar( c ) != null) continue;
				if (fromHero[c] == Integer.MAX_VALUE) continue;
				if (fromHero[c] > farDist) {
					farDist = fromHero[c];
					farCell = c;
				}
			}
			if (farCell == -1) continue;

			int heroDist = fromHero[cell];
			int selfDist = fromSelf[cell] == Integer.MAX_VALUE ? Integer.MAX_VALUE : fromSelf[cell];

			if (heroDist > bestHeroDist || (heroDist == bestHeroDist && selfDist < bestSelfDist)) {
				bestHeroDist = heroDist;
				bestSelfDist = selfDist;
				bestDoor = cell;
				bestCell = farCell;
			}
		}

		return bestDoor == -1 ? null : new int[]{ bestDoor, bestCell };
	}

	/** 走向目标格（全图寻路，不消耗 Random）。 */
	private boolean stepToward( int target ) {
		if (rooted || target == pos) return false;
		int step = Dungeon.findStep( this, target, Dungeon.level.passable, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		return true;
	}

	/** 最近的水格（可站立、无单位）。 */
	private int nearestWaterCell() {
		Level level = Dungeon.level;
		if (level == null) return -1;
		int best = -1, bestD = Integer.MAX_VALUE;
		for (int cell = 0; cell < level.length(); cell++) {
			if (!level.water[cell] || !level.passable[cell] || level.solid[cell]) continue;
			if (Actor.findChar( cell ) != null) continue;
			int d = level.distance( pos, cell );
			if (d < bestD) {
				bestD = d;
				best = cell;
			}
		}
		return best;
	}

	//======================== 吃肉 ========================

	/** 视野内地上最近的肉格（无则 -1）。 */
	private int findMeatInFOV() {
		if (fieldOfView == null || Dungeon.level == null || Dungeon.level.heaps == null) return -1;
		int best = -1, bestD = Integer.MAX_VALUE;
		for (Heap h : Dungeon.level.heaps.valueList()) {
			if (h == null || h.pos < 0 || h.pos >= fieldOfView.length) continue;
			if (!fieldOfView[h.pos]) continue;
			boolean has = false;
			for (Item it : h.items) {
				if (isMeat( it )) { has = true; break; }
			}
			if (!has) continue;
			int d = Dungeon.level.distance( pos, h.pos );
			if (d < bestD) {
				bestD = d;
				best = h.pos;
			}
		}
		return best;
	}

	/** 开始进食：原地消耗 2 回合（本回合 + 下一回合结算）。 */
	private void beginEating( int cell ) {
		eatCell = cell;
		eatTurnsLeft = 1;
		phase = PHASE_EAT;
	}

	/** 进食完成：消耗一块肉并恢复 20% 最大生命。 */
	private void completeEating() {
		Level level = Dungeon.level;
		if (level != null && level.heaps != null) {
			Heap h = level.heaps.get( eatCell );
			if (h != null) {
				Item consumed = null;
				for (Item it : h.items) {
					if (isMeat( it )) { consumed = it; break; }
				}
				if (consumed != null) {
					h.remove( consumed );
				}
			}
		}
		int heal = Math.max( 1, Math.round( HT * 0.20f ) );
		if (HP < HT) {
			int healed = Math.min( heal, HT - HP );
			HP += healed;
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}
		eatCell = -1;
		phase = PHASE_WANDER;
	}

	//======================== 驯服 / 掉落 ========================

	/** 被投喂驯服：原地变为宠物熊（保留位置与当前血量比例），并把自己从场上移除。 */
	public void becomePet() {
		if (Dungeon.level == null) return;
		PetBear pet = new PetBear();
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
		//保底登记：驯服瞬间即写入玩家身上的记忆buff（随存档持久化），此后宠物消失可被保底还原
		PetBear.markOwned( pet );
	}

	/** 本怪掉落统一在 die() 内手动处理，覆写为空避免父类额外掉落。 */
	@Override
	public void rollToDropLoot() {
		// no-op
	}

	@Override
	public void die( Object cause ) {
		if (Dungeon.level != null) {
			boolean burning = buff( Burning.class ) != null;
			Item drop = null;
			if (burning) {
				drop = new ChargrilledMeat();      // 带灼烧死亡 → 必定烤肉
			} else if (Random.Float() < 0.15f) {
				drop = new MysteryMeat();          // 否则 15% 神秘的肉
			}
			if (drop != null) {
				Heap heap = Dungeon.level.drop( drop, pos );
				if (heap != null && heap.sprite != null) {
					heap.sprite.drop();
				}
			}
		}
		super.die( cause );
	}
}

/*
 * 事件跟随单位（成就「精灵救世主」奖励）。
 *
 * 定位：
 * - 每层开局 3% 概率三选一（持盾战士村民 / 战士村民 / 精灵弓箭手），生成于英雄落点（入口）附近空格；
 *   每层最多 1 个；不跟随下楼（换层即随层离场）；存活 500 回合后离场（FollowTimeout）。
 * - 属性与 AI 复用围攻友军基类 SiegeAllyMob（阵营 ALLY、玩家伤害免疫、远程框架等）。
 * - 与围攻友军的关键区别：**不被视作召唤物**（SummonRingFuncs.isSummon 显式排除本类），
 *   即不吃召唤物增幅 / 召唤物戒指。
 *
 * 单类多形态：不额外派生 3 个 mob 类，用一个 Kind 枚举承载三套属性（含持盾格挡 / 弓箭手远程），
 * 降低重复代码；Kind 随存档持久化，读档后按 Kind 复原属性（不覆盖已序列化的生命值）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FollowTimeout;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfArcherSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldVillagerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarriorVillagerSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class EventAllyMob extends SiegeAllyMob {

	/** 三选一形态 */
	public enum Kind {
		SHIELD,   // 持盾战士村民
		WARRIOR,  // 战士村民
		ARCHER    // 精灵弓箭手
	}

	/** 每层生成概率（用户设定 3%） */
	public static final float SPAWN_CHANCE = 0.03f;

	private Kind kind = Kind.SHIELD;

	/** 持盾单位剩余可格挡次数（至多 7 次；仅 SHIELD 有意义） */
	private int blocksLeft = 7;

	/** 无参构造：供反射/读档使用，默认持盾形态 */
	public EventAllyMob() {
		applyKind( Kind.SHIELD, true );
	}

	public EventAllyMob( Kind kind ) {
		applyKind( kind, true );
	}

	/** 按形态套用属性；setHP 为 true 时同时设置满血上限（读档复原时置 false，避免覆盖已存档的生命值）。 */
	private void applyKind( Kind kind, boolean setHP ) {
		this.kind = kind;
		switch (kind) {
			case SHIELD:
				spriteClass = ShieldVillagerSprite.class;
				if (setHP) HP = HT = 70;
				meleeDmgMin = 4; meleeDmgMax = 14; meleeAcc = 17;
				break;
			case WARRIOR:
				spriteClass = WarriorVillagerSprite.class;
				if (setHP) HP = HT = 50;
				meleeDmgMin = 3; meleeDmgMax = 16; meleeAcc = 17;
				break;
			case ARCHER:
				spriteClass = ElfArcherSprite.class;
				if (setHP) HP = HT = 18;
				meleeDmgMin = 3; meleeDmgMax = 8; meleeAcc = 15;
				rangedDmgMin = 3; rangedDmgMax = 12; rangedAcc = 20;
				break;
		}
	}

	//*************************** 行动：无敌人时随机游荡 ***************************

	{
		//跟随单位专用索敌：基类 SiegeHunting 在视野内无敌人时只 spend(TICK) 原地待命
		//（围攻友军需守点、站定是刻意设计），导致跟随单位没敌人时就「站着不动」。
		//这里覆盖为：有敌人沿用原索敌/攻击逻辑；无敌人时随机游荡（全层随机目标点）。
		HUNTING = new FollowerHunting();
		state = HUNTING;
	}

	protected class FollowerHunting extends SiegeHunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;

			if (enemy == null || !enemy.isAlive() || !Actor.chars().contains( enemy )) {
				enemy = chooseEnemy();
			}
			if (enemy != null && enemy.isAlive() && enemy.invisible <= 0) {
				return super.act( enemyInFOV, justAlerted );
			}

			//视野内无敌人：随机游荡；到达目标点后再随机选下一个
			int oldPos = pos;
			if (target != -1 && getCloser( target )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			}
			target = ((Mob.Wandering) WANDERING).randomDestination();
			spend( TICK );
			return true;
		}
	}

	@Override
	protected int rangedRange() {
		return kind == Kind.ARCHER ? 4 : 0;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return kind == Kind.ARCHER ? 13 : 11;
	}

	@Override
	public int drRoll() {
		switch (kind) {
			case SHIELD:
				return Random.NormalIntRange( 2, 12 );
			case ARCHER:
				return Random.NormalIntRange( 0, 4 );
			default:
				return Random.NormalIntRange( 1, 9 );
		}
	}

	//*************************** 持盾格挡（仅 SHIELD） ***************************

	@Override
	public int defenseProc( Char enemy, int damage ) {
		if (kind == Kind.SHIELD && tryShieldBlock()) {
			return 0;
		}
		return super.defenseProc( enemy, damage );
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (kind == Kind.SHIELD && dmg > 0 && src instanceof BoomZombie && tryShieldBlock()) {
			return;
		}
		super.damage( dmg, src );
	}

	private boolean tryShieldBlock() {
		if (blocksLeft <= 0) {
			return false;
		}
		if (Random.Float() < 0.5f) {
			blocksLeft--;
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
			}
			return true;
		}
		return false;
	}

	//*************************** 行动：首次行动挂计时并提示 ***************************

	@Override
	protected boolean act() {
		if (buff( FollowTimeout.class ) == null) {
			//首次行动（关卡已激活，场景就绪）：挂 500 回合计时并提示
			Buff.affect( this, FollowTimeout.class, FollowTimeout.DURATION );
			GLog.p( Messages.get( this, "joined" ) );
		}
		return super.act();
	}

	//*************************** 持久化 ***************************

	private static final String KIND = "kind";
	private static final String BLOCKS_LEFT = "blocks_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( KIND, kind.name() );
		bundle.put( BLOCKS_LEFT, blocksLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		Kind k = Kind.SHIELD;
		if (bundle.contains( KIND )) {
			try {
				k = Kind.valueOf( bundle.getString( KIND ) );
			} catch (Exception e) {
				k = Kind.SHIELD;
			}
		}
		//复原属性，但不覆盖已存档的生命值
		applyKind( k, false );
		if (bundle.contains( BLOCKS_LEFT )) {
			blocksLeft = bundle.getInt( BLOCKS_LEFT );
		}
	}

	//*************************** 生成 ***************************

	/**
	 * 每层开局尝试生成跟随单位：
	 * 未解锁 / BOSS 层 / 非主分支 / 本层已存在 → 直接跳过；否则 3% 概率在入口附近空格生成 1 个。
	 * 由 Level.create() 在关卡创建末尾调用（此时 RNG 已锁定为当前深度种子，跨存档固定）。
	 */
	public static void trySpawnFollower( Level level ) {
		if (level == null) return;
		//地牢之弈：棋盘上不刷任何随机单位（2026-10-29）。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return;
		if (!MetaProgress.isSaviorRewardUnlocked()) return;
		if (Dungeon.bossLevel() || Dungeon.branch != 0) return;

		//每层最多 1 个：本层已有跟随单位则跳过（同时守卫读档/回层重复生成）
		for (Mob m : level.mobs) {
			if (m instanceof EventAllyMob) return;
		}

		if (Random.Float() >= SPAWN_CHANCE) return;

		int entrance = level.entrance();
		PathFinder.buildDistanceMap( entrance, BArray.not( level.solid, null ), 3 );
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] < Integer.MAX_VALUE
					&& level.insideMap( i )
					&& level.passable[i]
					&& !level.pit[i]
					&& level.findMob( i ) == null
					&& level.heaps.get( i ) == null) {
				cells.add( i );
			}
		}
		if (cells.isEmpty()) return;

		int cell = cells.remove( Random.Int( cells.size() ) );
		Kind kind = Kind.values()[Random.Int( Kind.values().length )];
		EventAllyMob mob = new EventAllyMob( kind );
		mob.pos = cell;
		level.mobs.add( mob );
	}
}
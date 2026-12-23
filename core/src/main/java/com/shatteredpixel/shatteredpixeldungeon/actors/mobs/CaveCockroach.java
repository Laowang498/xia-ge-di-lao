/*
 * 洞窟蟑螂（CaveCockroach）—— 2026-11-06 玩家口径新增怪物。
 *
 * 属性：血量 18 / 攻击 9~14 / 命中 22 / 闪避 13（未与敌人相邻时闪避翻倍 → 26）。
 * 刷新：11~14 层普通刷怪池（替换原来的 1 个蝙蝠位）；6~9 层每层另有 2% 概率补位 1 只。
 * 成群：主蟑螂刷出时，在其周围空位上带 4 只同样的蟑螂跟随（跟随者不再生小蟑螂，且优先攻击主蟑螂的敌人）。
 * 顽强：受到物理致命伤害时格挡该伤害，并把血量设置为 1（每只限一次）。
 *
 * 与观察者模式的 {@link Cockroach} 是两个独立类（后者继续沿用 6 血/近战限定顽强的旧口径）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CockroachSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class CaveCockroach extends Mob {

	/** 主蟑螂带出的跟随者数量 */
	public static final int FOLLOWERS = 4;

	{
		spriteClass = CockroachSprite.class;

		HP = HT = 18;
		defenseSkill = 13;

		EXP = 5;
		maxLvl = 20;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 9, 14 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 22;
	}

	/** 未与任何敌人相邻时闪避翻倍（13 → 26）。 */
	@Override
	public int defenseSkill( Char enemy ) {
		int base = super.defenseSkill( enemy );
		return enemyAdjacent() ? base : base * 2;
	}

	private boolean enemyAdjacent() {
		if (Dungeon.level == null) return false;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;
			if (Dungeon.level.adjacent( pos, ch.pos )) return true;
		}
		return false;
	}

	//==================== 顽强 ====================

	/** 「顽强」是否已用掉（一辈子一次）。 */
	private boolean sturdyUsed = false;

	@Override
	public void damage( int dmg, Object src ) {
		if (!sturdyUsed && dmg >= HP && MobAffixFuncs.isPhysicalSource( src )) {
			//顽强：格挡这次致命的物理伤害，并把血量设置为 1
			sturdyUsed = true;
			HP = 1;
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "sturdy" ) );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY );
			return;
		}
		super.damage( dmg, src );
	}

	//==================== 成群 ====================

	/** 是否为跟随者（跟随者不再带小蟑螂）。 */
	public boolean isFollower = false;
	/** 主蟑螂 id（跟随者用；-1 = 无）。 */
	private int leaderId = -1;
	/** 是否已尝试带出跟随者。 */
	private boolean followersSpawned = false;

	@Override
	protected boolean act() {
		//主蟑螂第一次行动时带出 4 只跟随者（此时场景/关卡已完全就绪，可安全 GameScene.add）
		if (!isFollower && !followersSpawned) {
			followersSpawned = true;
			spawnFollowers();
		}
		return super.act();
	}

	/** 在自己周围空位上生成 4 只跟随者。 */
	private void spawnFollowers() {
		if (Dungeon.level == null) return;
		int spawned = 0;
		for (int ofs : PathFinder.NEIGHBOURS8) {
			if (spawned >= FOLLOWERS) break;
			int cell = pos + ofs;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[cell] || Actor.findChar( cell ) != null) continue;

			CaveCockroach follower = new CaveCockroach();
			follower.isFollower = true;
			follower.leaderId = id();
			follower.followersSpawned = true;
			follower.pos = cell;
			GameScene.add( follower );
			spawned++;
		}
	}

	/** 跟随者优先攻击主蟑螂正在打的敌人。 */
	@Override
	protected Char chooseEnemy() {
		if (isFollower) {
			CaveCockroach leader = findLeader();
			if (leader != null && leader.enemy != null && leader.enemy.isAlive()) {
				return leader.enemy;
			}
		}
		return super.chooseEnemy();
	}

	private CaveCockroach findLeader() {
		if (leaderId == -1) return null;
		for (Char ch : Actor.chars()) {
			if (ch instanceof CaveCockroach && ch.id() == leaderId && ch.isAlive()) {
				return (CaveCockroach) ch;
			}
		}
		return null;
	}

	//==================== 持久化 ====================

	private static final String STURDY_USED      = "sturdy_used";
	private static final String IS_FOLLOWER      = "is_follower";
	private static final String LEADER_ID        = "leader_id";
	private static final String FOLLOWERS_SPAWNED = "followers_spawned";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STURDY_USED, sturdyUsed );
		bundle.put( IS_FOLLOWER, isFollower );
		bundle.put( LEADER_ID, leaderId );
		bundle.put( FOLLOWERS_SPAWNED, followersSpawned );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		sturdyUsed = bundle.getBoolean( STURDY_USED );
		isFollower = bundle.getBoolean( IS_FOLLOWER );
		leaderId = bundle.contains( LEADER_ID ) ? bundle.getInt( LEADER_ID ) : -1;
		followersSpawned = bundle.getBoolean( FOLLOWERS_SPAWNED );
	}
}

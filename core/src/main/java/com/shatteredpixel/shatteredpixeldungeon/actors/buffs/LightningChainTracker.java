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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;

/**
 * 闪电炸弹 / 雷暴炸弹的闪电链（2026-10-31）。
 *
 * 规则：
 *  - 每回合每条链最多弹射 perTurn 次，总次数由 remaining 限制（雷暴 3 条链共享 50 次）。
 *  - 优先弹射未弹射的 ENEMY；全部弹过则允许重复。
 *  - 无敌人可打时，可走“导体”：英雄阵营（HERO/ALLY，不受伤）或水格（不受伤）；
 *    导体必须能缩短到最近敌人的距离，避免原地绕圈；每跳都消耗 1 次总弹射次数。
 *  - 墙体阻挡；单跳范围 2。
 *  - 链伤来源 Electricity，每跳吃珠光护手暴击，不吃炸弹增幅。
 */
public class LightningChainTracker extends Buff {

	private static final String GROUPS = "groups";
	private static final String DEPTH = "depth";

	private static final String REMAINING = "remaining";
	private static final String PER_TURN = "per_turn";
	private static final String DMG_MIN = "dmg_min";
	private static final String DMG_MAX = "dmg_max";
	private static final String CHARGE_WANDS = "charge_wands";
	private static final String DAMAGE_MULT = "damage_mult";
	private static final String HIT_IDS = "hit_ids";
	private static final String CHAINS = "chains";
	private static final String NODE_ID = "node_id";
	private static final String NODE_CELL = "node_cell";

	/** 电势刻印 0 级触发率 1/6 的 50%。 */
	private static final float CHARGE_CHANCE = 0.5f / 6f;
	/** 导体寻路的最远搜索距离（超过则链自然消散，避免长距离乱窜）。 */
	private static final int MAX_ROUTE_DISTANCE = 8;

	private final ArrayList<ChainGroup> groups = new ArrayList<>();
	private int attachDepth = -1;

	{
		type = buffType.POSITIVE;
	}

	/**
	 * 在爆炸格生成若干条闪电链。
	 *
	 * @param damageMultiplier 樱桃炸弹残留弹传入 0.5，普通炸弹 1.0。
	 */
	public static void attach( int cell, int chainCount, int totalBounces, int perTurn,
							   int dmgMin, int dmgMax, boolean chargeWands, float damageMultiplier ) {

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || hero.sprite == null) return;
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;
		if (chainCount <= 0 || totalBounces <= 0 || perTurn <= 0) return;

		LightningChainTracker tracker = Buff.affect( hero, LightningChainTracker.class );
		if (tracker == null) return;

		//换层/宝库等场景：旧层的链坐标全部作废
		if (tracker.attachDepth != Dungeon.depth) {
			tracker.groups.clear();
			tracker.attachDepth = Dungeon.depth;
		}

		ChainGroup group = new ChainGroup();
		group.remaining = totalBounces;
		group.perTurn = perTurn;
		group.dmgMin = Math.max( 1, dmgMin );
		group.dmgMax = Math.max( group.dmgMin, dmgMax );
		group.chargeWands = chargeWands;
		group.damageMultiplier = Math.max( 0.1f, damageMultiplier );

		for (int i = 0; i < chainCount; i++) {
			ChainState st = new ChainState();
			st.nodeCell = cell;
			group.chains.add( st );
		}

		tracker.groups.add( group );
	}

	@Override
	public boolean act() {
		if (Dungeon.level == null || attachDepth != Dungeon.depth) {
			detach();
			return true;
		}

		tickGroups();

		if (groups.isEmpty()) {
			detach();
			return true;
		}

		spend( TICK );
		return true;
	}

	private void tickGroups() {
		Iterator<ChainGroup> it = groups.iterator();
		while (it.hasNext()) {
			ChainGroup g = it.next();
			if (g.remaining <= 0 || g.chains.isEmpty()) {
				it.remove();
				continue;
			}
			tickGroup( g );
			if (g.remaining <= 0 || g.chains.isEmpty()) {
				it.remove();
			}
		}
	}

	private void tickGroup( ChainGroup g ) {

		ArrayList<Lightning.Arc> arcs = new ArrayList<>();

		for (ChainState st : g.chains) {
			if (!st.alive) continue;

			for (int i = 0; i < g.perTurn && g.remaining > 0 && st.alive; i++) {

				Step step = nextStep( st, g );
				if (step == null) {
					st.alive = false;
					break;
				}

				g.remaining--;

				Lightning.Arc arc = arcFor( step );
				if (arc != null) arcs.add( arc );

				if (step.target != null) {
					if (step.damage) {
						int dmg = Random.NormalIntRange( g.dmgMin, g.dmgMax );
						//链伤吃「珠光护手」暴击
						dmg = LegendTalentFuncs.applyColossusSkillCrit( step.target, dmg );
						dmg = Math.max( 1, Math.round( dmg * g.damageMultiplier ) );
						step.target.damage( dmg, new Electricity() );
						g.hitIds.add( step.target.id() );
						sparkAt( step.target );
						if (!step.target.isAlive() && st.nodeId == step.target.id()) {
							//目标死亡：继续从尸体格传导
							st.nodeId = -1;
						}
					} else {
						//英雄阵营导体：只传导，不受伤
						sparkAt( step.target );
					}
				} else {
					//水格导体
					CellEmitter.get( step.toCell ).burst( SparkParticle.FACTORY, 2 );
				}

				if (g.chargeWands) {
					tryChargeWand();
				}
			}
		}

		if (!arcs.isEmpty()) {
			addLightningFx( arcs );
		}

		Iterator<ChainState> it = g.chains.iterator();
		while (it.hasNext()) {
			if (!it.next().alive) it.remove();
		}
	}

	private Step nextStep( ChainState st, ChainGroup g ) {

		Char fromChar = null;
		int fromCell = st.nodeCell;

		if (st.nodeId >= 0) {
			Actor a = Actor.findById( st.nodeId );
			if (a instanceof Char) {
				Char ch = (Char) a;
				if (ch.isAlive()) {
					fromChar = ch;
					fromCell = ch.pos;
					st.nodeCell = ch.pos;
				} else {
					st.nodeId = -1;
				}
			} else {
				st.nodeId = -1;
			}
		}

		if (fromCell < 0 || fromCell >= Dungeon.level.length()) {
			return null;
		}

		Char enemy = pickEnemy( g, fromCell );
		if (enemy != null) {
			st.nodeId = enemy.id();
			st.nodeCell = enemy.pos;
			return new Step( fromChar, fromCell, enemy, enemy.pos, true );
		}

		Conductor conductor = pickConductor( fromCell );
		if (conductor == null) {
			return null;
		}

		st.nodeId = conductor.ch != null ? conductor.ch.id() : -1;
		st.nodeCell = conductor.cell;
		return new Step( fromChar, fromCell, conductor.ch, conductor.cell, false );
	}

	private Char pickEnemy( ChainGroup g, int fromCell ) {

		int[] dist = reachableCells( fromCell );

		ArrayList<Char> fresh = new ArrayList<>();
		ArrayList<Char> any = new ArrayList<>();

		for (int i = 0; i < dist.length; i++) {
			if (dist[i] == Integer.MAX_VALUE) continue;
			Char ch = Actor.findChar( i );
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			any.add( ch );
			if (!g.hitIds.contains( ch.id() )) {
				fresh.add( ch );
			}
		}

		ArrayList<Char> pool = fresh.isEmpty() ? any : fresh;
		if (pool.isEmpty()) return null;

		int best = Integer.MAX_VALUE;
		ArrayList<Char> bestList = new ArrayList<>();
		for (Char ch : pool) {
			int d = dist[ch.pos];
			if (d < best) {
				best = d;
				bestList.clear();
				bestList.add( ch );
			} else if (d == best) {
				bestList.add( ch );
			}
		}

		return Random.element( bestList );
	}

	private Conductor pickConductor( int fromCell ) {

		int currentDist = nearestEnemyDistance( fromCell );
		if (currentDist > MAX_ROUTE_DISTANCE) return null;

		int[] dist = reachableCells( fromCell );

		//英雄阵营导体：选最接近敌人的那个
		ArrayList<Conductor> bestChar = new ArrayList<>();
		int bestCharEnemyDist = currentDist;

		//水格导体：优先走近的水格（逐格沿水传导），而不是直接跳到离敌人最近的水格
		Conductor bestWater = null;
		int bestWaterHop = Integer.MAX_VALUE;
		int bestWaterEnemyDist = currentDist;

		for (int i = 0; i < dist.length; i++) {
			if (dist[i] == Integer.MAX_VALUE || i == fromCell) continue;

			Char ch = Actor.findChar( i );
			if (ch != null) {
				if (!ch.isAlive() || ch.alignment != Char.Alignment.ALLY) continue;
				int nd = nearestEnemyDistance( ch.pos );
				if (nd >= currentDist) continue;
				if (nd < bestCharEnemyDist) {
					bestCharEnemyDist = nd;
					bestChar.clear();
					bestChar.add( new Conductor( ch, ch.pos ) );
				} else if (nd == bestCharEnemyDist) {
					bestChar.add( new Conductor( ch, ch.pos ) );
				}
			} else if (Dungeon.level.water[i]) {
				int nd = nearestEnemyDistance( i );
				if (nd >= currentDist) continue;
				if (dist[i] < bestWaterHop
						|| (dist[i] == bestWaterHop && nd < bestWaterEnemyDist)) {
					bestWaterHop = dist[i];
					bestWaterEnemyDist = nd;
					bestWater = new Conductor( null, i );
				}
			}
		}

		if (!bestChar.isEmpty()) return Random.element( bestChar );
		return bestWater;
	}

	private int[] reachableCells( int fromCell ) {
		PathFinder.buildDistanceMap( fromCell, BArray.not( Dungeon.level.solid, null ), 2 );
		return PathFinder.distance;
	}

	private int nearestEnemyDistance( int cell ) {
		int best = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch.alignment == Char.Alignment.ENEMY && ch.isAlive()) {
				best = Math.min( best, Dungeon.level.distance( cell, ch.pos ) );
			}
		}
		return best;
	}

	private Lightning.Arc arcFor( Step step ) {
		//原地重复弹射同一目标：不画零长度弧，只保留火花
		if (step.fromCell == step.toCell && step.target != null) {
			return null;
		}

		PointF from;
		if (step.fromChar != null && step.fromChar.sprite != null) {
			from = step.fromChar.sprite.center();
		} else {
			from = DungeonTilemap.tileCenterToWorld( step.fromCell );
		}

		PointF to;
		if (step.target != null && step.target.sprite != null) {
			to = step.target.sprite.center();
		} else {
			to = DungeonTilemap.tileCenterToWorld( step.toCell );
		}

		return new Lightning.Arc( from, to );
	}

	private void addLightningFx( ArrayList<Lightning.Arc> arcs ) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
		hero.sprite.parent.addToFront( new Lightning( arcs, null ) );
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING, 0.5f );
	}

	private void sparkAt( Char ch ) {
		if (ch.sprite != null) {
			ch.sprite.centerEmitter().burst( SparkParticle.FACTORY, 3 );
			ch.sprite.flash();
		}
		CellEmitter.get( ch.pos ).burst( SparkParticle.FACTORY, 2 );
	}

	private void tryChargeWand() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return;
		if (Random.Float() < CHARGE_CHANCE) {
			if (hero.belongings.charge( 1f ) > 0 && hero.sprite != null) {
				hero.sprite.centerEmitter().burst( EnergyParticle.FACTORY, 2 );
			}
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DEPTH, attachDepth );

		Bundle groupsBundle = new Bundle();
		for (int i = 0; i < groups.size(); i++) {
			groupsBundle.put( Integer.toString( i ), groups.get( i ).toBundle() );
		}
		bundle.put( GROUPS, groupsBundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );

		groups.clear();
		attachDepth = bundle.contains( DEPTH ) ? bundle.getInt( DEPTH ) : -1;

		if (!bundle.contains( GROUPS )) return;

		Bundle groupsBundle = bundle.getBundle( GROUPS );
		for (String key : groupsBundle.getKeys()) {
			ChainGroup g = ChainGroup.fromBundle( groupsBundle.getBundle( key ) );
			if (g != null && g.remaining > 0 && !g.chains.isEmpty()) {
				groups.add( g );
			}
		}
	}

	private static class ChainGroup {

		int remaining;
		int perTurn;
		int dmgMin;
		int dmgMax;
		boolean chargeWands;
		float damageMultiplier = 1f;

		final ArrayList<ChainState> chains = new ArrayList<>();
		final HashSet<Integer> hitIds = new HashSet<>();

		Bundle toBundle() {
			Bundle b = new Bundle();
			b.put( REMAINING, remaining );
			b.put( PER_TURN, perTurn );
			b.put( DMG_MIN, dmgMin );
			b.put( DMG_MAX, dmgMax );
			b.put( CHARGE_WANDS, chargeWands );
			b.put( DAMAGE_MULT, damageMultiplier );

			int[] hits = new int[hitIds.size()];
			int idx = 0;
			for (int id : hitIds) {
				hits[idx++] = id;
			}
			b.put( HIT_IDS, hits );

			Bundle chainsBundle = new Bundle();
			for (int i = 0; i < chains.size(); i++) {
				ChainState st = chains.get( i );
				Bundle s = new Bundle();
				s.put( NODE_ID, st.nodeId );
				s.put( NODE_CELL, st.nodeCell );
				chainsBundle.put( Integer.toString( i ), s );
			}
			b.put( CHAINS, chainsBundle );

			return b;
		}

		static ChainGroup fromBundle( Bundle b ) {
			if (b == null) return null;

			ChainGroup g = new ChainGroup();
			g.remaining = b.getInt( REMAINING );
			g.perTurn = b.getInt( PER_TURN );
			g.dmgMin = b.getInt( DMG_MIN );
			g.dmgMax = b.getInt( DMG_MAX );
			g.chargeWands = b.getBoolean( CHARGE_WANDS );
			g.damageMultiplier = b.contains( DAMAGE_MULT ) ? b.getFloat( DAMAGE_MULT ) : 1f;

			if (b.contains( HIT_IDS )) {
				for (int id : b.getIntArray( HIT_IDS )) {
					g.hitIds.add( id );
				}
			}

			if (b.contains( CHAINS )) {
				Bundle chainsBundle = b.getBundle( CHAINS );
				for (String key : chainsBundle.getKeys()) {
					Bundle s = chainsBundle.getBundle( key );

					ChainState st = new ChainState();
					st.nodeId = s.getInt( NODE_ID );
					st.nodeCell = s.getInt( NODE_CELL );

					if (Dungeon.level == null || st.nodeCell < 0 || st.nodeCell >= Dungeon.level.length()) {
						st.alive = false;
					} else if (st.nodeId >= 0) {
						Actor a = Actor.findById( st.nodeId );
						if (a instanceof Char && ((Char) a).isAlive()) {
							st.nodeCell = ((Char) a).pos;
						} else {
							st.nodeId = -1;
						}
					}

					if (st.alive) {
						g.chains.add( st );
					}
				}
			}

			return g;
		}
	}

	private static class ChainState {
		int nodeId = -1;
		int nodeCell = -1;
		boolean alive = true;
	}

	private static class Conductor {
		final Char ch;
		final int cell;

		Conductor( Char ch, int cell ) {
			this.ch = ch;
			this.cell = cell;
		}
	}

	private static class Step {
		final Char fromChar;
		final int fromCell;
		final Char target;
		final int toCell;
		final boolean damage;

		Step( Char fromChar, int fromCell, Char target, int toCell, boolean damage ) {
			this.fromChar = fromChar;
			this.fromCell = fromCell;
			this.target = target;
			this.toCell = toCell;
			this.damage = damage;
		}
	}
}

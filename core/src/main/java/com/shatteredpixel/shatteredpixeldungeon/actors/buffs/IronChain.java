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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;

/**
 * 铁索（负面状态，可被净化和免疫）：
 * - 命中无锁链单位时产生，自动链接其周围 1 格内其他未链接单位（含友方与英雄）。
 * - 链接建立后只要两端不被障碍物阻挡且未超过 5 回合即保持不断。
 * - 任一被链接单位受到元素伤害时，沿锁链连通分量 BFS 同步传导，每次传导伤害降低 15%，
 *   同一伤害事件内每个单位最多受到一次传导伤害（防止循环与反复传导）。
 */
public class IronChain extends Buff {

	public static final float DURATION = 5f;
	public static final float CONDUCT_DECAY = 0.85f;

	private static final ThreadLocal<Boolean> CONDUCTING = new ThreadLocal<>();

	private final LinkedHashSet<Integer> links = new LinkedHashSet<>();
	private float left = DURATION;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/**
	 * 以 center 为中心，扫描 1 格内其他未链接、未免疫、未被障碍物阻挡的存活单位（含友方与英雄）并建立锁链。
	 * 若找不到任何可链接对象，则不单独挂空锁链。
	 */
	public static boolean linkCluster( Char center ) {
		if (Dungeon.level == null || center == null || !center.isAlive()) return false;
		if (center.buff( IronChain.class ) != null || center.isImmune( IronChain.class )) return false;

		ArrayList<Char> neighbors = new ArrayList<>();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = center.pos + offset;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Char other = Actor.findChar( cell );
			if (other == null || other == center || !other.isAlive()) continue;
			if (other.buff( IronChain.class ) != null || other.isImmune( IronChain.class )) continue;
			if (isLinkBlocked( center.pos, other.pos )) continue;
			neighbors.add( other );
		}

		if (neighbors.isEmpty()) return false;

		IronChain centerBuff = new IronChain();
		if (!centerBuff.attachTo( center )) return false;
		centerBuff.left = centerBuff.chessDuration( center, DURATION );

		ArrayList<IronChain> attached = new ArrayList<>();
		for (Char other : neighbors) {
			IronChain otherBuff = new IronChain();
			if (!otherBuff.attachTo( other )) continue;
			otherBuff.left = otherBuff.chessDuration( other, DURATION );
			centerBuff.links.add( other.id() );
			otherBuff.links.add( center.id() );
			attached.add( otherBuff );
			showChain( center, other );
		}

		if (attached.isEmpty()) {
			centerBuff.detach();
			return false;
		}

		//同一次生成的相邻节点之间若无障碍且距离为 1，也互相连接，形成完整小锁链网
		for (int i = 0; i < attached.size(); i++) {
			IronChain a = attached.get( i );
			for (int j = i + 1; j < attached.size(); j++) {
				IronChain b = attached.get( j );
				if (Dungeon.level.adjacent( a.target.pos, b.target.pos )
						&& !isLinkBlocked( a.target.pos, b.target.pos )) {
					a.links.add( b.target.id() );
					b.links.add( a.target.id() );
				}
			}
		}

		return true;
	}

	public static void onHpLost( Char victim, int damage, Object source ) {
		if (damage <= 0 || victim == null || Boolean.TRUE.equals( CONDUCTING.get() )) return;
		if (!isElementalSource( source )) return;
		IronChain start = victim.buff( IronChain.class );
		if (start == null) return;

		start.pruneInvalidLinks();
		if (start.links.isEmpty()) {
			start.detach();
			return;
		}

		HashSet<Integer> visited = new HashSet<>();
		ArrayDeque<ChainHop> queue = new ArrayDeque<>();
		visited.add( victim.id() );
		queue.add( new ChainHop( victim, start, damage ) );

		CONDUCTING.set( Boolean.TRUE );
		try {
			while (!queue.isEmpty()) {
				ChainHop hop = queue.poll();
				if (hop.chain.target == null) continue;
				int nextDmg = Math.round( hop.damage * CONDUCT_DECAY );
				if (nextDmg <= 0) continue;

				ArrayList<Integer> snapshot = new ArrayList<>( hop.chain.links );
				for (int partnerId : snapshot) {
					Char partner = resolveChar( partnerId );
					if (partner == null || !partner.isAlive()) {
						hop.chain.breakEdgeWith( partnerId );
						continue;
					}
					IronChain partnerChain = partner.buff( IronChain.class );
					if (partnerChain == null) {
						hop.chain.breakEdgeWith( partnerId );
						continue;
					}
					if (isLinkBlocked( hop.unit.pos, partner.pos )) {
						hop.chain.breakEdgeWith( partnerId );
						continue;
					}
					if (!visited.add( partnerId )) {
						continue;
					}

					showChain( hop.unit, partner );
					partner.damage( nextDmg, source );
					if (partner.isAlive() && partner.buff( IronChain.class ) == partnerChain) {
						queue.add( new ChainHop( partner, partnerChain, nextDmg ) );
					}
				}
				if (hop.chain.target != null && hop.chain.links.isEmpty()) {
					hop.chain.detach();
				}
			}
		} finally {
			CONDUCTING.remove();
		}
	}

	public static boolean isElementalSource( Object source ) {
		if (source == null) return false;
		Class<?> srcClass = source.getClass();
		for (Class<?> elemClass : RingOfElements.RESISTS) {
			if (elemClass.isAssignableFrom( srcClass )) {
				return true;
			}
		}
		return false;
	}

	public static boolean isLinkBlocked( int from, int to ) {
		if (Dungeon.level == null || from < 0 || to < 0
				|| from >= Dungeon.level.length() || to >= Dungeon.level.length()) {
			return true;
		}
		if (from == to) return false;
		Ballistica line = new Ballistica( from, to, Ballistica.STOP_SOLID );
		return line.collisionPos != to;
	}

	private static Char resolveChar( int id ) {
		Actor actor = id < 0 ? null : Actor.findById( id );
		return (actor instanceof Char) ? (Char) actor : null;
	}

	private static void showChain( Char first, Char second ) {
		if (first != null && second != null
				&& first.sprite != null && second.sprite != null
				&& first.sprite.parent != null) {
			first.sprite.parent.add(
					new Chains( first.sprite.center(), second.sprite.center(), Effects.Type.CHAIN, null ) );
		}
	}

	private void breakEdgeWith( int partnerId ) {
		links.remove( partnerId );
		Char partner = resolveChar( partnerId );
		if (partner != null) {
			IronChain partnerChain = partner.buff( IronChain.class );
			if (partnerChain != null && target != null) {
				partnerChain.links.remove( target.id() );
				if (partnerChain.links.isEmpty()) {
					partnerChain.detach();
				}
			}
		}
	}

	private void pruneInvalidLinks() {
		if (target == null) return;
		ArrayList<Integer> snapshot = new ArrayList<>( links );
		for (int partnerId : snapshot) {
			Char partner = resolveChar( partnerId );
			IronChain partnerChain = (partner != null && partner.isAlive()) ? partner.buff( IronChain.class ) : null;
			if (partnerChain == null || isLinkBlocked( target.pos, partner.pos )) {
				breakEdgeWith( partnerId );
			}
		}
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}
		spend( TICK );
		left -= TICK;
		pruneInvalidLinks();
		if (left <= 0f || links.isEmpty()) {
			detach();
		}
		return true;
	}

	@Override
	public void detach() {
		if (target != null) {
			int myId = target.id();
			ArrayList<Integer> snapshot = new ArrayList<>( links );
			links.clear();
			for (int partnerId : snapshot) {
				Char partner = resolveChar( partnerId );
				if (partner == null) continue;
				IronChain partnerChain = partner.buff( IronChain.class );
				if (partnerChain != null) {
					partnerChain.links.remove( myId );
					if (partnerChain.links.isEmpty()) {
						partnerChain.detach();
					}
				}
			}
		} else {
			links.clear();
		}
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.ROOTS;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.60f, 0.65f, 0.72f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0f, (DURATION - left) / DURATION );
	}

	@Override
	public String toString() {
		return Messages.get( this, "name" );
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", links.size(), Math.max( 0, (int) Math.ceil( left ) ) );
	}

	private static final String LINKS = "links";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		int[] arr = new int[links.size()];
		int idx = 0;
		for (int id : links) {
			arr[idx++] = id;
		}
		bundle.put( LINKS, arr );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		links.clear();
		if (bundle.contains( LINKS )) {
			int[] arr = bundle.getIntArray( LINKS );
			if (arr != null) {
				for (int id : arr) {
					links.add( id );
				}
			}
		}
		left = bundle.contains( LEFT ) ? bundle.getFloat( LEFT ) : DURATION;
	}

	private static class ChainHop {
		final Char unit;
		final IronChain chain;
		final int damage;

		ChainHop( Char unit, IronChain chain, int damage ) {
			this.unit = unit;
			this.chain = chain;
			this.damage = damage;
		}
	}
}

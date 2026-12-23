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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LightningChainTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 闪电炸弹（2026-10-31）：
 *  - 炼金：炸弹 + 电击符石 → 闪电炸弹；
 *  - 引线 0 回合，落地当回合立即爆炸；
 *  - 爆炸不结算普通炸弹伤害，改为对 1 范围内所有单位（含英雄）造成 5~15 电流伤害；
 *  - 随后产生 1 道闪电链，在 2 范围内弹射，总共 10 跳、每回合最多 5 跳，每跳 2~5 电流。
 *  - 链伤不吃「炸弹增幅」，每跳吃「珠光护手」暴击。
 */
public class LightningBomb extends Bomb {

	{
		image = ItemSpriteSheet.LIGHTNING_BOMB;

		defaultAction = AC_THROW;
		stackable = true;
	}

	// ---- 数值配置：雷暴炸弹通过覆写这些方法来变体 ----

	protected int initialMin(){ return 5; }
	protected int initialMax(){ return 15; }

	protected int chainCount(){ return 1; }
	protected int totalBounces(){ return 10; }
	protected int bouncesPerTurn(){ return 5; }
	protected int chainMin(){ return 2; }
	protected int chainMax(){ return 5; }
	protected boolean chargesWands(){ return false; }

	@Override
	public boolean alwaysIgniteOnThrow(){
		return true;
	}

	@Override
	protected float fuseDelay(){
		return 0f;
	}

	@Override
	protected boolean dealsExplosionDamage(){
		return false;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//引线极短：只保留「投掷」，不再提供「点燃后投掷」
		actions.remove( AC_LIGHTTHROW );
		return actions;
	}

	@Override
	public void explode( int cell ) {

		//父类：音效、地形/物品/连锁引爆、樱桃炸弹残留；不结算普通爆炸伤害
		super.explode( cell );

		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );

		if (Dungeon.level.heroFOV[ cell ]) {
			CellEmitter.center( cell ).burst( SparkParticle.FACTORY, 20 );
		}

		ArrayList<Lightning.Arc> arcs = new ArrayList<>();
		ArrayList<Char> affected = new ArrayList<>();

		PathFinder.buildDistanceMap( cell, BArray.not( Dungeon.level.solid, null ), explosionRange() );
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] == Integer.MAX_VALUE) {
				continue;
			}
			Char ch = Actor.findChar( i );
			if (ch != null && ch.isAlive()) {
				affected.add( ch );
			}
		}

		for (Char ch : affected) {
			int dmg = Random.NormalIntRange( initialMin(), initialMax() );
			//爆炸伤害吃词条 38「炸弹增幅」
			dmg = Math.round( dmg * AffixStats.bombMultiplier() );
			//樱桃炸弹残留弹只造成 50% 伤害
			if (isCherryHalf()) {
				dmg = Math.max( 1, Math.round( dmg * 0.5f ) );
			}

			if (ch.sprite != null) {
				arcs.add( new Lightning.Arc( DungeonTilemap.tileCenterToWorld( cell ), ch.sprite.center() ) );
				ch.sprite.centerEmitter().burst( SparkParticle.FACTORY, 3 );
				ch.sprite.flash();
			}

			ch.damage( dmg, new Electricity() );

			if (ch == Dungeon.hero && !ch.isAlive()) {
				Badges.validateDeathFromFriendlyMagic();
				GLog.n( Messages.get( this, "ondeath" ) );
				Dungeon.fail( this );
			}
		}

		if (!arcs.isEmpty()
				&& Dungeon.hero != null
				&& Dungeon.hero.sprite != null
				&& Dungeon.hero.sprite.parent != null) {
			Dungeon.hero.sprite.parent.addToFront( new Lightning( arcs, null ) );
		}

		//产生闪电链；残留弹的链伤减半
		LightningChainTracker.attach( cell,
				chainCount(), totalBounces(), bouncesPerTurn(),
				chainMin(), chainMax(), chargesWands(),
				isCherryHalf() ? 0.5f : 1f );
	}

	@Override
	public Item random() {
		//不进随机掉落池；避免父类 25% 变 DoubleBomb
		return this;
	}

	@Override
	public int value() {
		return quantity * 50;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc",
				initialMin(), initialMax(), totalBounces(), chainMin(), chainMax(), bouncesPerTurn() );
	}

	/** 炼金：炸弹 + 电击符石 → 闪电炸弹（2 能量）。 */
	public static class CraftRecipe extends Recipe.SimpleRecipe {

		{
			inputs = new Class[]{ Bomb.class, StoneOfShock.class };
			inQuantity = new int[]{ 1, 1 };

			cost = 2;

			output = LightningBomb.class;
			outQuantity = 1;
		}
	}
}

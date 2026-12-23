/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dorya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 箭雨区域状态（女猎手箭雨装甲技）：以目标格为中心的正方形标记区域，
 * 持续 10 回合，每回合对区域内敌人造成 6+攻击力×0.5×法术增幅 的物理伤害
 * （每箭独立命中判定，基于命中率；伤害可暴击）。
 * 英雄处于区域内时按「扩大箭雨」点数获得 50%/100% 移速（方向1）；
 * 箭雨期间按「灵能箭」点数每 8/8/7/6 回合武装一次穿透灵能箭（方向1）。
 * 换层自动失效；全部字段入档，读档后区域还原。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ArrowRainArea extends Buff {

	{
		type = buffType.POSITIVE;
	}

	public int center = -1;
	public int radius = 1;
	public int turnsLeft = 10;
	public int pierceCounter = 0;
	private int depth = 0;
	private int branch = 0;

	public void setup( int cell, int radius ){
		this.center = cell;
		this.radius = radius;
		this.turnsLeft = 10;
		this.pierceCounter = 0;
		this.depth = Dungeon.depth;
		this.branch = Dungeon.branch;
	}

	/** 某格是否在箭雨区域内（正方形） */
	public boolean inArea( int pos ){
		if (center < 0 || Dungeon.level == null) return false;
		int w = Dungeon.level.width();
		int cx = center % w, cy = center / w;
		int px = pos % w, py = pos / w;
		return Math.abs( px - cx ) <= radius && Math.abs( py - cy ) <= radius;
	}

	private ArrayList<Integer> areaCells(){
		ArrayList<Integer> cells = new ArrayList<>();
		if (center < 0 || Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		for (int dy = -radius; dy <= radius; dy++){
			for (int dx = -radius; dx <= radius; dx++){
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				cells.add( x + y * w );
			}
		}
		return cells;
	}

	/** 6 + 自身攻击力×0.5×法术增幅 */
	private float arrowDamage(){
		Hero hero = (Hero) target;
		Item wep = hero.belongings != null ? hero.belongings.weapon() : null;
		int atk = 0;
		if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon){
			int[] r = AttackPower.range( wep, hero, AttackPower.Scope.MELEE );
			if (r != null){
				atk = ( r[0] + r[1] + 1 ) / 2; //面板攻击力取均值
			}
		}
		return 6 + Math.round( atk * 0.5f * AffixStats.magicMultiplier() );
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || Dungeon.level == null || center < 0
				|| depth != Dungeon.depth || branch != Dungeon.branch){
			detach();
			return true;
		}

		turnsLeft--;
		if (turnsLeft <= 0){
			detach();
			return true;
		}

		float base = arrowDamage();
		Item wep = hero.belongings != null ? hero.belongings.attackingWeapon() : null;

		//视觉+音效：区域内飘落箭雨（仅英雄视野内格子），配齐射嗖嗖声
		ArrayList<Integer> fovCells = new ArrayList<>();
		for (int cell : areaCells()){
			if (Dungeon.level.heroFOV[cell]){
				fovCells.add( cell );
			}
		}
		boolean voiced = false;
		if (!fovCells.isEmpty()){
			com.shatteredpixel.shatteredpixeldungeon.effects.ArrowRainFx.rain( fovCells, hero, center, radius );
			float pitch = Random.Float( 0.92f, 1.08f ); // keep the gameplay random stream unchanged
			voiced = LegendArmorSound.play(hero, "h1_wave_" + ((9 - turnsLeft) % 3));
			if (!voiced) com.watabou.noosa.audio.Sample.INSTANCE.play(
					com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ARROW_RAIN, 1f, pitch );
		}

		for (int cell : areaCells()){
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;

			//每箭独立命中判定，基于命中率
			if (Char.hit( hero, ch, false )){
				int dmg = Math.round( base );
				float critChance = LegendTalentFuncs.playerCritChance( wep );
				float critMult = AffixStats.critMultiplier( wep );
				boolean crit = critChance > 0f && Random.Float() < critChance;
				if (crit){
					dmg = Math.round( dmg * critMult );
				}
				ch.damageFromPhysicalAttack( dmg, hero );
				if (ch.sprite != null){
					//命中音效：箭矢击中
					float pitch = Random.Float( 0.9f, 1.1f );
					if (!voiced) com.watabou.noosa.audio.Sample.INSTANCE.play(
							com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.HIT_ARROW, 1f, pitch );
					if (crit){
						ch.sprite.showStatus( CharSprite.POSITIVE, "暴击!" );
					}
				}
			} else if (ch.sprite != null){
				ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
			}
		}

		//灵能箭计数（方向1）
		int pts = hero.pointsInTalent( Talent.PROJECTING_BLADES );
		if (HuntressStoneFuncs.isElfHunter( hero ) && pts > 0){
			int need = pts >= 4 ? 6 : ( pts >= 3 ? 7 : 8 );
			pierceCounter++;
			if (pierceCounter >= need){
				pierceCounter = 0;
				HuntressStoneFuncs.SpiritPierceTracker t =
						Buff.affect( hero, HuntressStoneFuncs.SpiritPierceTracker.class );
				t.arm( pts );
				GLog.p( Messages.get( HuntressStoneFuncs.SpiritPierceTracker.class, "ready" ) );
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	private static final String CENTER = "center";
	private static final String RADIUS = "radius";
	private static final String TURNS = "turns_left";
	private static final String COUNTER = "pierce_counter";
	private static final String DEPTH = "depth";
	private static final String BRANCH = "branch";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CENTER, center );
		bundle.put( RADIUS, radius );
		bundle.put( TURNS, turnsLeft );
		bundle.put( COUNTER, pierceCounter );
		bundle.put( DEPTH, depth );
		bundle.put( BRANCH, branch );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		center = bundle.getInt( CENTER );
		radius = bundle.getInt( RADIUS );
		turnsLeft = bundle.getInt( TURNS );
		pierceCounter = bundle.getInt( COUNTER );
		depth = bundle.getInt( DEPTH );
		branch = bundle.getInt( BRANCH );
	}
}

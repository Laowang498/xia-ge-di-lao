/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom NPC.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 恶魔·灵魂摄取产生的玩家镜像（"恶魔与人类"事件房，2026-11-04 用户口径）。
 *  - 无法移动、无法攻击；
 *  - 无防御、无魔抗（defenseSkill=0，drRoll=0）；
 *  - 血量/当前血量基于玩家（生成时快照）；
 *  - 持续 5 回合后消散；
 *  - 镜像损失的生命值会同步扣除玩家的生命值（镜像被击杀不额外致死玩家，仅同步结算已损失部分）。
 *
 * 阵营为恶魔一方（ENEMY），可被玩家/骑士选中攻击——攻击镜像等于消耗自己的血量。
 */
public class DemonPlayerMirror extends NPC {

	{
		spriteClass = MirrorSprite.class;

		HP = HT = 1;
		defenseSkill = 0;

		alignment = Alignment.ENEMY;
		state = PASSIVE;

		//before other mobs
		actPriority = MOB_PRIO + 1;

		immunities.add( ToxicGas.class );
		immunities.add( CorrosiveGas.class );
		immunities.add( AllyBuff.class );
	}

	private Hero hero;
	private int heroID;
	private int lifeLeft = 5;

	private static final String HEROID    = "hero_id";
	private static final String LIFE_LEFT = "life_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HEROID, heroID );
		bundle.put( LIFE_LEFT, lifeLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		heroID = bundle.getInt( HEROID );
		lifeLeft = bundle.getInt( LIFE_LEFT );
	}

	/** 与玩家建立绑定：血量/当前血量基于玩家当前值。 */
	public void duplicate( Hero hero ) {
		this.hero = hero;
		this.heroID = hero.id();
		this.HT = Math.max( 1, hero.HT );
		this.HP = Math.max( 1, hero.HP );
		if (sprite instanceof MirrorSprite) {
			((MirrorSprite) sprite).updateArmor( hero.tier() );
		}
	}

	@Override
	protected boolean act() {
		if (hero == null) {
			hero = (Hero) Actor.findById( heroID );
			if (hero == null) {
				//玩家不存在（异常兜底）：直接消散
				dissolve();
				return true;
			}
		}

		lifeLeft--;
		if (lifeLeft <= 0 || !hero.isAlive()) {
			dissolve();
			return true;
		}

		return super.act(); //NPC：原地不动，消耗回合
	}

	/** 消散：不触发死亡飘字，仅灵魂粒子。 */
	private void dissolve() {
		if (sprite != null) {
			sprite.emitter().burst( Speck.factory( Speck.BONE ), 6 );
		}
		die( null );
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (dmg <= 0 || HP <= 0) return;

		super.damage( dmg, src );

		//镜像损失的生命值同步扣除玩家
		if (hero != null && hero.isAlive()) {
			hero.damage( dmg, src );
			if (!hero.isAlive()) {
				Dungeon.fail( src instanceof Char ? ((Char) src).getClass() : getClass() );
				GLog.n( Messages.capitalize( Messages.get( Char.class, "kill", name() ) ) );
			}
		}
	}

	@Override
	public int drRoll() {
		return 0; //无防御
	}

	@Override
	public int attackSkill( Char target ) {
		return 0; //不攻击
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		return false; //无法攻击
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public void die( Object cause ) {
		//镜像死亡：伤害已实时同步给玩家，此处不额外结算
		super.die( cause );
		if (sprite != null) {
			sprite.emitter().burst( Speck.factory( Speck.BONE ), 6 );
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 恐怖的黑蛋（BlackEgg）——雪蛋在祭坛事件死亡后生成的野生敌对形态。
 * 数值：HP100 / 攻击 7~20 / 防御 0 / 命中 20 / 闪避 14 / 攻速 1。
 * 行为：主动攻击附近所有可攻击单位（排除任务/商店 NPC；宠物与其他怪照打）。
 * 无经验、无掉落、永久存在直到被击杀。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BlackEggSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public class BlackEgg extends Mob {

	{
		spriteClass = BlackEggSprite.class;

		HP = HT = 100;
		defenseSkill = 14;     //闪避

		EXP = 0;               //无经验
		maxLvl = 0;

		alignment = Alignment.ENEMY;
		state = WANDERING;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 7, 20 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;             //命中
	}

	@Override
	public int drRoll() {
		return 0;
	}

	@Override
	protected boolean act() {
		if (Dungeon.level == null) {
			diactivate();
			return true;
		}
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		Char target = nearestTarget();
		if (target != null) {
			enemy = target;
			this.target = target.pos;
			state = HUNTING;
		} else if (state == HUNTING) {
			enemy = null;
			state = WANDERING;
			this.target = -1;
		}

		return super.act();
	}

	/** 附近所有可攻击单位（同阵营怪、敌人、友军、宠物都打；排除任务/商店 NPC）。 */
	@Override
	protected Char chooseEnemy() {
		return nearestTarget();
	}

	private Char nearestTarget() {
		if (Dungeon.level == null || fieldOfView == null) return null;

		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.invisible > 0) continue;
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			//任务/商店 NPC（非 DirectableAlly 的 NPC）不攻击，避免破坏任务与商店
			if (ch instanceof NPC && !(ch instanceof DirectableAlly)) continue;
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	@Override
	public void rollToDropLoot() {
		// no-op
	}

	/** 生成入口：在指定格创建野生黑蛋。 */
	public static BlackEgg spawnAt( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return null;
		BlackEgg egg = new BlackEgg();
		egg.pos = cell;
		GameScene.add( egg );
		Dungeon.level.occupyCell( egg );
		if (egg.sprite != null && egg.sprite.visible) {
			egg.sprite.showStatus( CharSprite.NEGATIVE, "..." );
		}
		return egg;
	}
}

/*
 * 虾哥地牢 —— 蛇王「蛇群召唤」召唤物（2026-10-25）
 *
 * 口径（用户批复）：
 *  - +1：普通蛇；+2：强化蛇（12 点额外生命，4~12 攻击力）；
 *  - 闪避复制召唤时英雄的 defenseSkill（快照）；
 *  - 视作召唤物：跟随英雄、计入召唤物体系、不掉落/不给经验；持续 50 回合后消散；
 *  - 同时最多 3 只（由召唤入口控制）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class MobAllySnake extends Snake {

	private static final String COPIED_DODGE = "copied_dodge";
	private static final String STRENGTHENED = "strengthened";
	private static final String TURNS_LEFT = "turns_left";

	/** 召唤时复制的英雄闪避（defenseSkill 快照）。 */
	private int copiedDodge = 25;
	/** 是否强化蛇（+12 生命、4~12 攻击）。 */
	private boolean strengthened = false;
	/** 剩余持续回合。 */
	private int turnsLeft = 50;

	{
		spriteClass = SnakeSprite.class;

		alignment = Char.Alignment.ALLY;
		intelligentAlly = true;
		actPriority = MOB_PRIO + 1;

		WANDERING = new FollowWandering();
		state = WANDERING;

		properties.clear();
		EXP = 0;
	}

	/** 召唤时初始化：复制闪避快照 + 强化档位 + 生命。 */
	public void applyScaling(int heroDodge, boolean strong) {
		copiedDodge = Math.max(0, heroDodge);
		strengthened = strong;
		HP = HT = strong ? 16 : 4;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return copiedDodge;
	}

	@Override
	public int damageRoll() {
		return strengthened ? Random.NormalIntRange(4, 12) : super.damageRoll();
	}

	@Override
	public String name() {
		return strengthened ? "强化蛇" : "蛇";
	}

	@Override
	public String description() {
		return "蛇王「蛇群召唤」召唤的跟随随从。它的闪避复制了召唤时你的闪避属性。";
	}

	@Override
	protected boolean act() {
		if (--turnsLeft <= 0) {
			expire();
			return true;
		}
		return super.act();
	}

	/** 持续时间到：消散（无尸体、无掉落）。 */
	public void expire() {
		die(null);
	}

	@Override
	public void die(Object cause) {
		MobTalentFuncs.onSummonDeath(Dungeon.hero);
		destroy();
		if (sprite != null) {
			sprite.die();
		}
	}

	@Override
	public void rollToDropLoot() {
		//no loot
	}

	/** 跟随英雄游荡（与 MobAllyFetidRat 同口径）。 */
	public class FollowWandering extends Mob.Wandering {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (enemyInFOV) {
				enemySeen = true;
				notice();
				alerted = true;
				state = HUNTING;
				target = enemy.pos;
			} else {
				enemySeen = false;
				int oldPos = pos;
				target = Dungeon.hero.pos;
				if (getCloser(target)) {
					spend(1 / speed());
					return moveSprite(oldPos, pos);
				} else {
					spend(TICK);
				}
			}
			return true;
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COPIED_DODGE, copiedDodge);
		bundle.put(STRENGTHENED, strengthened);
		bundle.put(TURNS_LEFT, turnsLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		copiedDodge = bundle.getInt(COPIED_DODGE);
		strengthened = bundle.getBoolean(STRENGTHENED);
		turnsLeft = bundle.getInt(TURNS_LEFT);
	}
}

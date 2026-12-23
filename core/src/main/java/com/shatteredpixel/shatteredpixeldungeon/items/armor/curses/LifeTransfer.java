/*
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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.curses;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 生命转移（护甲诅咒刻印）：
 * 战斗中累计受到 3~7 次敌方真实掉血后，把自身当前生命值改写为攻击者的当前生命值
 * （不超过自身生命上限；对 BOSS 来源无效；每场战斗只触发一次，脱战重置）。
 *
 * 计数与结算挂在 Hero.damage 的「受伤前/受伤后」钩子上，而不是 Glyph.proc：
 * proc 只在物理攻击、且伤害落地之前调用，拿不到护盾吸收后的真实掉血，也挡不住致死。
 * 触发那一击若足以致死，先把本次伤害压到只留 1 血，再在受伤结算完毕后转移。
 */
public class LifeTransfer extends Armor.Glyph {

	private static final ItemSprite.Glowing BLACK = new ItemSprite.Glowing( 0x000000 );

	@Override
	public int proc( Armor armor, Char attacker, Char defender, int damage ) {
		//实际结算在 Hero.damage 中，这里不做任何事
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return BLACK;
	}

	@Override
	public boolean curse() {
		return true;
	}

	// ─────────────────── Hero.damage 钩子 ───────────────────

	/** 受伤前：返回可能被压低的伤害（触发致死锁血时只留 1 血）。 */
	public static int onIncomingDamage( Hero hero, int dmg, Object src ) {
		if (hero == null || !hero.isAlive()) return dmg;
		if (!hasLifeTransfer( hero )) return dmg;
		if (!(src instanceof Char)) return dmg;
		Char enemy = (Char) src;
		if (enemy.alignment != Char.Alignment.ENEMY) return dmg;
		if (Char.hasProp( enemy, Char.Property.BOSS )) return dmg;
		if (!LegendTalentFuncs.inCombat( hero )) return dmg;

		LifeTransferTracker tracker = Buff.affect( hero, LifeTransferTracker.class );
		if (tracker.triggered || tracker.countedThisHit) return dmg;

		//护盾全额吸收的一击不算「真实掉血」，不计数
		int shield = hero.shielding();
		if (dmg <= shield) return dmg;

		if (tracker.threshold <= 0) {
			//每场战斗随机一次 3~7
			tracker.threshold = Random.IntRange( 3, 7 );
		}
		tracker.hits++;
		tracker.countedThisHit = true;

		if (tracker.hits >= tracker.threshold) {
			tracker.pending = true;
			tracker.pendingTarget = enemy;
			//致死先锁 1 血：把本次落地伤害压到「护盾 + 当前血量 - 1」
			if (dmg >= hero.HP + shield) {
				dmg = shield + hero.HP - 1;
				tracker.locked = true;
			}
		}
		return dmg;
	}

	/** 受伤后：确认本次是否真实掉血，并结算待触发的转移。 */
	public static void onDamageTaken( Hero hero, Object src, boolean realHpLoss ) {
		if (hero == null) return;
		LifeTransferTracker tracker = hero.buff( LifeTransferTracker.class );
		if (tracker == null || !tracker.countedThisHit) return;
		tracker.countedThisHit = false;

		if (!realHpLoss && !tracker.locked) {
			//护盾/后续减伤把这一击完全吃掉了，撤销计数，下次再算
			tracker.hits = Math.max( 0, tracker.hits - 1 );
			tracker.pending = false;
			tracker.pendingTarget = null;
			return;
		}

		if (!tracker.pending) return;
		tracker.pending = false;
		tracker.locked = false;
		Char target = tracker.pendingTarget;
		tracker.pendingTarget = null;
		tracker.triggered = true;

		if (!hero.isAlive() || target == null || !target.isAlive() || target.HP <= 0) return;

		hero.HP = Math.min( hero.HT, target.HP );
		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( LifeTransfer.class, "proc" ) );
		}
	}

	private static boolean hasLifeTransfer( Hero hero ) {
		if (hero.belongings == null) return false;
		Armor armor = hero.belongings.armor();
		return armor != null && armor.glyph instanceof LifeTransfer;
	}

	/** 每场战斗的生命转移计数器；无图标，脱战/卸甲即清。 */
	public static class LifeTransferTracker extends Buff {

		{
			revivePersists = true;
		}

		private int hits = 0;
		private int threshold = 0;
		private boolean triggered = false;

		//瞬态：本次伤害内的计数/待触发状态
		private transient boolean countedThisHit = false;
		private transient boolean pending = false;
		private transient boolean locked = false;
		private transient Char pendingTarget = null;

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			if (hero == null || !hasLifeTransfer( hero )) {
				detach();
				return true;
			}
			if (!LegendTalentFuncs.inCombat( hero )) {
				reset();
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private void reset() {
			hits = 0;
			threshold = 0;
			triggered = false;
			countedThisHit = false;
			pending = false;
			locked = false;
			pendingTarget = null;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "hits", hits );
			bundle.put( "threshold", threshold );
			bundle.put( "triggered", triggered );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			hits = bundle.getInt( "hits" );
			threshold = bundle.getInt( "threshold" );
			triggered = bundle.getBoolean( "triggered" );
		}
	}
}

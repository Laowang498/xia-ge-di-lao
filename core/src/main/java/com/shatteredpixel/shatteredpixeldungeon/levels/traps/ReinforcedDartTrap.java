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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 惊天大变（观察者防守）—— 强化飞镖陷阱（2026-10-12 玩家设定）。
 *
 * 第三层「优秀」陷阱、仅「陷阱大师」成就解锁（见 SpectatorLoadout / SpectatorUnlock）。
 * 与老化飞镖陷阱（WornDartTrap）同构，两处不同：
 *   ① 伤害 8-15（老化为 4-8）；
 *   ② disarmedByActivation = false —— 触发后不消失，可以反复激活
 *      （冷却在「放置」侧由 SpectatorTrapItem 管：放置后 8 回合才能再放一个）。
 *
 * 观察者模式下玩家埋的（playerLaid = true）直伤走 SpectatorMode.onHeroDamaged
 * 的 fromPlayerTrap 口径计入受伤蓄能；引擎原生放的同类陷阱不带该标记，一分能量不给。
 */
public class ReinforcedDartTrap extends Trap {

	{
		color = ORANGE;   //橙色准星（与其他准星陷阱同形不同色，好认）
		shape = CROSSHAIR;

		canBeHidden = false;
		avoidsHallways = true;

		//可反复激活（玩家设定 2026-10-12）：触发后不消失，踩一次打一次
		disarmedByActivation = false;
	}

	//===== 激活次数上限（2026-10-28 玩家口径：最多只能激活 3 次）=====
	//第 1~3 次照常打；第 4 次踩上来时先当场废掉这枚陷阱（disarm），不再射。
	private static final int MAX_ACTIVATIONS = 3;
	private int activations = 0;

	private static final String ACTIVATIONS = "activations";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ACTIVATIONS, activations );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		super.restoreFromBundle( bundle );
		activations = bundle.getInt( ACTIVATIONS );
	}

	@Override
	public void activate() {

		if (activations >= MAX_ACTIVATIONS) {
			disarm();
			com.watabou.utils.DeviceCompat.log( "Spectator", "强化飞镖陷阱已用满 " + MAX_ACTIVATIONS + " 次，报废");
			return;
		}
		activations++;

		//we handle this inside of a separate actor as the trap may produce a visual effect we need to pause for
		Actor.add(new Actor() {

			{
				actPriority = VFX_PRIO;
			}

			@Override
			protected boolean act() {
				Actor.remove(this);
				Char target = Actor.findChar(pos);

				//find the closest char that can be aimed at
				//can't target beyond view distance, with a min of 6 (torch range)
				//add 0.5 for better consistency with vision radius shape
				float range = Math.max(6, Dungeon.level.viewDistance)+0.5f;
				if (target == null){
					float closestDist = Float.MAX_VALUE;
					for (Char ch : Actor.chars()){
						if (!ch.isAlive()) continue;
						float curDist = Dungeon.level.trueDistance(pos, ch.pos);
						//invis targets are considered to be at max range
						if (ch.invisible > 0) curDist = Math.max(curDist, range);
						Ballistica bolt = new Ballistica(pos, ch.pos, Ballistica.PROJECTILE);
						if (bolt.collisionPos == ch.pos
								&& ( curDist < closestDist || (curDist == closestDist && target instanceof Hero))){
							target = ch;
							closestDist = curDist;
						}
					}
					if (closestDist > range){
						target = null;
					}
				}

				if (target != null) {
					if (target instanceof Mob){
						Buff.prolong(target, Trap.HazardAssistTracker.class, HazardAssistTracker.DURATION);
					}
					final Char finalTarget = target;
					if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[target.pos]) {
						((MissileSprite) ShatteredPixelDungeon.scene().recycle(MissileSprite.class)).
								reset(pos, finalTarget.sprite, new Dart(), new Callback() {
									@Override
									public void call() {
										//强化飞镖（玩家设定 2026-10-12）：伤害 8-15（老化为 4-8）
										int dmg = Random.NormalIntRange(8, 15) - finalTarget.drRoll();
										finalTarget.damage(dmg, ReinforcedDartTrap.this);
										if (finalTarget == Dungeon.hero && !finalTarget.isAlive()){
											Dungeon.fail( ReinforcedDartTrap.this  );
											GLog.n(Messages.get(ReinforcedDartTrap.class, "ondeath"));
											if (reclaimed) Badges.validateDeathFromFriendlyMagic();
										}
										Sample.INSTANCE.play(Assets.Sounds.HIT, 1, 1, Random.Float(0.8f, 1.25f));
										finalTarget.sprite.bloodBurstA(finalTarget.sprite.center(), dmg);
										finalTarget.sprite.flash();
										next();
									}
								});
						return false;
					} else {
						finalTarget.damage(Random.NormalIntRange(8, 15) - finalTarget.drRoll(), ReinforcedDartTrap.this);
						return true;
					}
				} else {
					return true;
				}
			}

		});
	}
}
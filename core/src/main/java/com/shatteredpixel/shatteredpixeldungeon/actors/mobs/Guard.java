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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GuardSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class Guard extends Mob {

	//they can only use their chains once
	private boolean chainsUsed = false;

	//锁链总开关：供子类（持盾监狱守卫，改为持有巨型盾牌）关闭锁链拉人；原版保持不变
	protected boolean chainsEnabled = true;

	//锁链飞行动画期间置位：本回合 time 尚未推进，引擎会反复重选本守卫，
	//此时必须原地等待，不能再走 Hunting（否则会先一步踩进被拉者的预留落点）。
	private boolean chainAnimating = false;

	{
		spriteClass = GuardSprite.class;

		HP = HT = 40;
		defenseSkill = 10;

		EXP = 7;
		maxLvl = 14;

		loot = Generator.Category.ARMOR;
		lootChance = 0.2f; //by default, see lootChance()

		properties.add(Property.UNDEAD);
		
		HUNTING = new Hunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(4, 12);
	}

	private boolean chain(int target){
		if (chessActiveBlocked() || !chainsEnabled || chainsUsed || enemy == null || enemy.properties().contains(Property.IMMOVABLE))
			return false;

		//2026-11-15 崩溃修复：锁链动画 + 滑行动画是**延迟回调**，期间本守卫的回合还在推进
		//（回调末尾会 next()），Mob.Hunting.act 每回合都会重写 enemy = chooseEnemy()，
		//死亡/逃跑路径还会 clearEnemy() 把 enemy 置空。回调里直接读字段 enemy 会拿到 null
		//→ Guard.placeEnemySprite 空指针（玩家日志 Guard.java:145 / Pushing$Effect.update）。
		//必须在这里把目标钉死成本地变量，后续所有延迟回调只用它。
		final Char victim = enemy;
		if (victim instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) victim)) return false;

		Ballistica chain = new Ballistica(pos, target, Ballistica.PROJECTILE);

		if (chain.collisionPos != victim.pos
				|| chain.path.size() < 2
				|| Dungeon.level.pit[chain.path.get(1)])
			return false;
		else {
			int newPos = -1;
			for (int i : chain.subPath(1, chain.dist)){
				//find the closest position to the guard that's open for the target
				if (!Dungeon.level.solid[i] && Actor.findChar(i) == null
						&& (Dungeon.level.openSpace[i] || !Char.hasProp(victim, Property.LARGE))){
					newPos = i;
					break;
				}
			}

			if (newPos == -1){
				return false;
			} else {
				final int newPosFinal = newPos;
				//被拉者当前所在格：锁链滑行动画的视觉起点（pullEnemy 会先改写逻辑位置，故须提前取）
				final int oldPosFinal = victim.pos;
				this.target = newPos;

				if (sprite.visible || (victim.sprite != null && victim.sprite.visible)) {
					yell(Messages.get(this, "scorpion"));
					new Item().throwSound();
					Sample.INSTANCE.play(Assets.Sounds.CHAINS);
					chainAnimating = true;
					sprite.parent.add(new Chains(sprite.center(),
							victim.sprite.destinationCenter(),
							Effects.Type.CHAIN,
							new Callback() {
						public void call() {
							chainAnimating = false;
							//【2026-10-26 玩家反馈「监狱守卫拉人导致双方模型重叠」】逻辑落位必须早于 next()。
								//原写法先 next()，再等 Pushing 的 0.15s 滑行回调才改被拉者 pos；而 Pushing.act() 里
								//的 Actor.remove(this) 会清空 current，引擎随即继续选人 —— 守卫本回合 time 未推进，
								//会被当场再选中一次：Hunting 朝被拉者旧格走，第一步正好是预留落点格（此刻仍空），
								//守卫先站上去，随后旧回调再把被拉者放到同一格 → 两个模型重叠。
								//先落位即占住该格，守卫下一拍只能就近攻击（cellIsPathable/findBlockingChar 挡住同格）。
								//2026-11-15：只用钉死的 victim，绝不能再读字段 enemy（见方法开头注释）
								pullEnemy(victim, newPosFinal);
								Actor.add(new Pushing(victim, oldPosFinal, newPosFinal, new Callback() {
								public void call() {
									placeEnemySprite(victim);
								}
							}));
							next();
						}
					}));
				} else {
					pullEnemy(victim, newPos);
					placeEnemySprite(victim);
				}
			}
		}
		chainsUsed = true;
		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		return true;
	}

	/** 把贴图对齐到角色当前逻辑位置（逻辑落位后，由滑行动画收尾或立即落地统一摆放）。 */
	private void placeEnemySprite( Char enemy ){
		if (enemy != null && enemy.sprite != null) {
			enemy.sprite.place( enemy.pos );
		}
	}

	private void pullEnemy( Char enemy, int pullPos ){
		if (enemy == null) return;
		if (enemy instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) enemy)) return;
		//传奇天赋：大地苏醒（监狱守卫锁链拖拽英雄属于位移）
		if (enemy == Dungeon.hero) {
			EarthWakeTracker.onHeroDisplaced( enemy.pos, pullPos );
		}
		enemy.pos = pullPos;
		//贴图不在此处摆放：可见分支由锁链滑行动画收尾对齐，不可见分支由 placeEnemySprite() 立即落地
		Dungeon.level.occupyCell(enemy);
		float crippleDur = chessUnit != null
				? (chessUnit.star >= 3 ? 5f : chessUnit.star == 2 ? 3f : 2f)
				: 4f;
		Cripple.prolong(enemy, Cripple.class, crippleDur);
		if (enemy == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else if (enemy.sprite != null) {
			enemy.sprite.visible = Dungeon.level.heroFOV[pullPos];
		}
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 7);
	}

	@Override
	public float lootChance() {
		//each drop makes future drops 1/3 as likely
		// so loot chance looks like: 1/5, 1/15, 1/45, 1/135, etc.
		return super.lootChance() * (float)Math.pow(1/3f, Dungeon.LimitedDrops.GUARD_ARM.count);
	}

	@Override
	public Item createLoot() {
		Dungeon.LimitedDrops.GUARD_ARM.count++;
		return super.createLoot();
	}

	public void startChessChainCooldown() {
		if (hasChessChain()) {
			float delay = ChessChainLink.INITIAL_COOLDOWN
					- com.shatteredpixel.shatteredpixeldungeon.ChessKit.openingProgress(chessUnit);
			if (delay > 0) Buff.prolong(this, ChessChainLink.CastCooldown.class, delay);
		}
	}

	private boolean hasChessChain() {
		return chessUnit != null && chessUnit.kind == ChessUnit.KIND_GUARD && chessUnit.star >= 3 && !chessSummon;
	}

	private boolean castChessChain() {
		if (!hasChessChain() || !dueling || !isChessOpponent(enemy) || isCharmedBy(enemy)
				|| !fieldOfView[enemy.pos] || com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)
				|| enemy.buff(ChessChainLink.class) != null || buff(ChessChainLink.CastCooldown.class) != null) return false;
		Mob second = null;
		int distance = Integer.MAX_VALUE;
		for (Mob candidate : Dungeon.level.mobs) {
			if (candidate == enemy || !isChessOpponent(candidate) || chessLockBlocks(candidate) || candidate.invisible > 0
					|| !fieldOfView[candidate.pos] || candidate.buff(ChessChainLink.class) != null) continue;
			int candidateDistance = Dungeon.level.distance(enemy.pos, candidate.pos);
			if (candidateDistance < distance || (candidateDistance == distance && candidate.id() < second.id())) {
				second = candidate;
				distance = candidateDistance;
			}
		}
		if (second == null || !ChessChainLink.connect(enemy, second)) return false;
		Buff.prolong(this, ChessChainLink.CastCooldown.class, chessCastCooldown((int) ChessChainLink.CAST_COOLDOWN));
		spend(TICK);
		return true;
	}

	private final String CHAINSUSED = "chainsused";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHAINSUSED, chainsUsed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		chainsUsed = bundle.getBoolean(CHAINSUSED);
	}
	
	private class Hunting extends Mob.Hunting{
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;

			//【2026-10-27 玩家反馈「拉人后模型重叠」仍在】锁链动画还没放完时本回合未结算
			//（chain() 返回 false 且没 spend），引擎会立刻重选本守卫。此刻若继续走 Hunting，
			//守卫会朝英雄旧格走一步、正好站进被拉者的预留落点，随后锁链回调把英雄放到同一格。
			//动画期间原地等待，等回调落位并 next() 后再把回合走完。
			if (chainAnimating) {
				return false;
			}

			if (enemyInFOV && castChessChain()) return true;

			if (!chainsUsed
					&& enemyInFOV
					&& !isCharmedBy( enemy )
					&& !canAttack( enemy )
					&& Dungeon.level.distance( pos, enemy.pos ) < 5
					&& chain(enemy.pos)){
				return !(sprite.visible || enemy.sprite.visible);
			} else {
				return super.act( enemyInFOV, justAlerted );
			}
			
		}
	}
}

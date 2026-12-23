/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent mob (enlightened treasure guardian).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 启迪的宝藏：守护金宝箱的活化石象（增强版石魔）。
 * ・属性显著增强；
 * ・不掉落任何物品；
 * ・守护的金宝箱被打开后索敌玩家，且一旦索敌不丢失视野；
 * ・随机一只拥有监狱守卫的一次性锁链技（玩家远离 6 格时使用）。
 */
public class LegendaryGolem extends Golem {

	{
		HP = HT = 220;
		defenseSkill = 18;

		//重设为索敌向行为（不使用原版石魔的传送逻辑）
		WANDERING = new Wandering();
		HUNTING = new Hunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(35, 45);
	}

	@Override
	public int attackSkill(Char target) {
		return 32;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 16);
	}

	//不掉落任何物品
	@Override
	public void rollToDropLoot() {
	}

	@Override
	public float lootChance() {
		return 0f;
	}

	//———— 守护的宝箱 ————

	private int guardedChestPos = -1;
	private boolean chestOpened = false;

	/** 设置守护的金宝箱位置。 */
	public void setGuardedChest(int pos) {
		guardedChestPos = pos;
	}

	/** 检查该宝箱是否由本石象守护（Heap.open 钩子使用）。 */
	public boolean guardsChest(int chestPos) {
		return guardedChestPos == chestPos;
	}

	@Override
	protected boolean act() {
		//宝箱被打开（类型不再是上锁宝箱）时索敌玩家
		if (!chestOpened && enemy == null && guardedChestPos >= 0) {
			Heap h = Dungeon.level.heaps.get(guardedChestPos);
			if (h != null && h.type != Heap.Type.LOCKED_CHEST) {
				chestOpened = true;
				guardedChestPos = -1;
				aggro(Dungeon.hero);
			}
		}
		return super.act();
	}

	//———— 锁链技（一次性，仅随机一只拥有） ————

	private boolean hasChain = false;
	private boolean chainUsed = false;

	public void enableChain() {
		hasChain = true;
	}

	private boolean chain(int target) {
		if (chainUsed || enemy == null || enemy.properties().contains(Property.IMMOVABLE))
			return false;

		//2026-11-15 崩溃修复（与 Guard 同源）：锁链/滑行动画回调是延迟执行的，期间
		//Mob.Hunting.act 会重写 enemy = chooseEnemy()（或 clearEnemy 置空），回调里读字段
		//会拿到 null → placeEnemySprite 空指针。此处把目标钉死为本地变量。
		final Char victim = enemy;

		Ballistica chain = new Ballistica(pos, target, Ballistica.PROJECTILE);

		if (chain.collisionPos != victim.pos
				|| chain.path.size() < 2
				|| Dungeon.level.pit[chain.path.get(1)])
			return false;
		else {
			int newPos = -1;
			for (int i : chain.subPath(1, chain.dist)) {
				//找到离石象最近、可放置玩家的空地
				if (!Dungeon.level.solid[i] && Actor.findChar(i) == null
						&& (Dungeon.level.openSpace[i] || !Char.hasProp(victim, Property.LARGE))){
					newPos = i;
					break;
				}
			}

			if (newPos == -1) {
				return false;
			} else {
				final int newPosFinal = newPos;
				//被拉者当前所在格：锁链滑行动画的视觉起点（pullEnemy 会先改写逻辑位置，故须提前取）
					final int oldPosFinal = victim.pos;
					this.target = newPos;

				if (sprite.visible || (victim.sprite != null && victim.sprite.visible)) {
					new Item().throwSound();
					Sample.INSTANCE.play(Assets.Sounds.CHAINS);
					sprite.parent.add(new Chains(sprite.center(),
							victim.sprite.destinationCenter(),
							Effects.Type.CHAIN,
							new Callback() {
								public void call() {
									//【2026-10-26 同步修复「锁链拉人模型重叠」】逻辑落位必须早于 next()，理由同 Guard.java：
									//Pushing.act() 里的 Actor.remove(this) 会清空 current，石象本回合 time 未推进会被当场
									//再选中并走进预留落点格，随后旧回调再把被拉者塞进同一格 → 模型重叠。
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
		chainUsed = true;
		return true;
	}

	/** 把贴图对齐到角色当前逻辑位置（逻辑落位后，由滑行动画收尾或立即落地统一摆放）。 */
	private void placeEnemySprite(Char enemy) {
		if (enemy != null && enemy.sprite != null) {
			enemy.sprite.place( enemy.pos );
		}
	}

	private void pullEnemy(Char enemy, int pullPos) {
		if (enemy == null) return;
		//传奇天赋：大地苏醒（传奇石象锁链拖拽英雄属于位移）
		if (enemy == Dungeon.hero) {
			EarthWakeTracker.onHeroDisplaced( enemy.pos, pullPos );
		}
		enemy.pos = pullPos;
		//贴图不在此处摆放：可见分支由锁链滑行动画收尾对齐，不可见分支由 placeEnemySprite() 立即落地
		Dungeon.level.occupyCell(enemy);
		if (enemy == Dungeon.hero) {
			Dungeon.hero.interrupt();
			Dungeon.observe();
			GameScene.updateFog();
		} else if (enemy.sprite != null) {
			enemy.sprite.visible = Dungeon.level.heroFOV[pullPos];
		}
	}

	//———— 序列化 ————

	private static final String GUARDED_CHEST = "guarded_chest";
	private static final String CHEST_OPENED = "chest_opened";
	private static final String HAS_CHAIN = "has_chain";
	private static final String CHAIN_USED = "chain_used";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GUARDED_CHEST, guardedChestPos);
		bundle.put(CHEST_OPENED, chestOpened);
		bundle.put(HAS_CHAIN, hasChain);
		bundle.put(CHAIN_USED, chainUsed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		guardedChestPos = bundle.getInt(GUARDED_CHEST);
		chestOpened = bundle.getBoolean(CHEST_OPENED);
		hasChain = bundle.getBoolean(HAS_CHAIN);
		chainUsed = bundle.getBoolean(CHAIN_USED);
	}

	//———— 行为 ————

	private class Wandering extends Mob.Wandering {

		@Override
		protected boolean continueWandering() {
			//守护的宝箱一旦被打开，立即索敌
			if (!chestOpened && guardedChestPos >= 0) {
				Heap h = Dungeon.level.heaps.get(guardedChestPos);
				if (h != null && h.type != Heap.Type.LOCKED_CHEST) {
					chestOpened = true;
					guardedChestPos = -1;
					aggro(Dungeon.hero);
				}
			}
			return super.continueWandering();
		}
	}

	private class Hunting extends Mob.Hunting {

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			//一旦索敌，永不丢失视野：强制保持索敌状态与目标
			if (enemy != null) {
				enemySeen = true;
				target = enemy.pos;
			} else if (chestOpened && Dungeon.hero != null && Dungeon.hero.isAlive()) {
				aggro(Dungeon.hero);
				enemySeen = true;
				target = Dungeon.hero.pos;
			}

			//锁链技：一次性，仅当玩家远离 6 格且无法直接攻击时使用
			if (hasChain && !chainUsed && enemy != null
					&& !canAttack(enemy)
					&& Dungeon.level.distance(pos, enemy.pos) > 6
					&& chain(enemy.pos)){
				return !(sprite.visible || enemy.sprite.visible);
			}

			//enemy 为空时不得强制视为视野内：否则父类 Hunting.act 中 isCharmedBy(null) 触发空指针
			//（普通 mob 在 enemy==null 时会转入 WANDERING 安全回收，此处强制 true 会破坏该回退）
			return super.act(enemyInFOV || (enemy != null && enemySeen), justAlerted);
		}
	}
}
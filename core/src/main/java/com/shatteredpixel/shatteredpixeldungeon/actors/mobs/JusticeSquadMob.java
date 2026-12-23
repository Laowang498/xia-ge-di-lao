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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardBlessBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.HashSet;

/**
 * 天狗剧情（狂热信徒A路线）"正义小队"单位基类。
 * 仅在 PrisonBossLevel 剧情BOSS战（storyFight）中由关卡建场生成，对抗玩家与友军化天狗。
 *
 * 框架职责：
 * - BOSS属性（Property.BOSS）、无经验无掉落、不注册图鉴（类未列入Bestiary，setSeen/countEncounter为空操作）
 * - chooseEnemy：最近的敌方单位（hero 或 ALLY 单位含天狗，含可见性判定）
 * - 技能冷却框架：skillCooldown 持久化、act() 回合递减、useSkill() 施放占用整回合
 * - die() 通知关卡做 squadWipe 检查（结算在 PrisonBossLevel.onSquadMemberDied 实现）
 * - description() 走硬编码中文剧情文案（storyDescription）
 */
public abstract class JusticeSquadMob extends Mob {

	{
		alignment = Alignment.ENEMY;
		properties.add(Property.BOSS);

		EXP = 0;     // 无经验（earnExp(0) 安全，走原版BOSS召唤物同路径）
		maxLvl = 0;
		// loot 保持 null → rollToDropLoot() 无掉落
	}

	//*************************** 技能冷却框架 ***************************

	/** 剩余技能冷却（回合），子类构造时设为初始延迟，随存档持久化 */
	protected int skillCooldown = 0;

	private static final String SKILL_COOLDOWN = "skill_cooldown";

	/** 技能是否就绪（子类AI在行动时判断） */
	protected boolean skillReady() {
		return skillCooldown <= 0;
	}

	/**
	 * 施放技能：执行效果、进入冷却并占用整回合。
	 * 子类AI调用后必须直接 return 本方法返回值，不得再执行移动/攻击等动作。
	 */
	protected boolean useSkill() {
		doSkill();
		skillCooldown = skillMaxCooldown();
		spend( TICK );
		return true;
	}

	/** 子类实现：技能效果本体（不含spend与冷却设置） */
	protected abstract void doSkill();

	/** 子类实现：技能最大冷却（回合） */
	protected abstract int skillMaxCooldown();

	@Override
	protected boolean act() {
		// 回合开始递减冷却；施放技能的当回合已在 useSkill() 中 spend 整回合
		//沉默（2026-12-01）：技能冷却在沉默期间停表（沉默只禁主动技能，普攻/移动不受影响）
		if (skillCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			skillCooldown--;
		}
		return super.act();
	}

	//*************************** 防御祝福 ***************************

	/** 防御（伤害减免）在普通随机之上叠加：每层防御祝福 +1（牧师周期技能施加，至多+5） */
	@Override
	public int drRoll() {
		int dr = super.drRoll();
		GuardBlessBuff bless = buff( GuardBlessBuff.class );
		if (bless != null) {
			dr += bless.stacks();
		}
		return dr;
	}

	//*************************** 敌人选择 ***************************

	/**
	 * 与敌人保持距离（风筝）：敌人贴脸（距离≤1）且可见时，行动改为远离。
	 * 成功远离返回 true（调用方直接 return 本回合结束，参照 Hunting 移动的回合消耗）。
	 */
	protected boolean tryFleeNearEnemy() {
		if (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos]) return false;
		if (Dungeon.level.distance( pos, enemy.pos ) > 1) return false;
		int oldPos = pos;
		if (getFurther( enemy.pos )) {
			spend( 1 / speed() );
			moveSprite( oldPos, pos );
			return true;
		}
		return false;
	}

	/**
	 * 最近的敌方单位：可见的 hero 与可见的 ALLY 单位（友军化天狗、玩家召唤物）。
	 * 可攻击目标优先，同距优先 hero。当前目标仍有效时保持（避免拉扯）。
	 */
	@Override
	protected Char chooseEnemy() {

		//恐惧/绝望来源优先（保险分支，BOSS属性单位通常已免疫）
		Dread dread = buff( Dread.class );
		if (dread != null) {
			Char source = (Char) Actor.findById( dread.object );
			if (source != null) {
				return source;
			}
		}

		Terror terror = buff( Terror.class );
		if (terror != null) {
			Char source = (Char) Actor.findById( terror.object );
			if (source != null) {
				return source;
			}
		}

		//当前目标仍有效则保持
		if (enemy != null && enemy.isAlive() && Actor.chars().contains(enemy)
				&& state != WANDERING && state != SLEEPING) {
			return enemy;
		}

		//候选：可见的 hero + 可见的 ALLY 单位
		HashSet<Char> candidates = new HashSet<>();
		if (fieldOfView[Dungeon.hero.pos] && Dungeon.hero.invisible <= 0) {
			candidates.add( Dungeon.hero );
		}
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment == Alignment.ALLY && mob != this
					&& fieldOfView[mob.pos] && mob.invisible <= 0
					&& mob.isAlive()) {
				candidates.add( mob );
			}
		}

		if (candidates.isEmpty()) {
			return null;
		}

		//选最近：可攻击优先，同距优先 hero（与 Mob 原版选择策略一致）
		PathFinder.buildDistanceMap(pos, Dungeon.findPassable(this, Dungeon.level.passable, fieldOfView, true));
		Char closest = null;
		int closestDist = Integer.MAX_VALUE;

		for (Char curr : candidates) {
			int currDist = Integer.MAX_VALUE;
			//不追求走到目标格，只算向目标方向的距离
			for (int i : PathFinder.NEIGHBOURS8) {
				if (PathFinder.distance[curr.pos + i] < currDist) {
					currDist = PathFinder.distance[curr.pos + i];
				}
			}
			if (closest == null) {
				closest = curr;
				closestDist = currDist;
			} else if (canAttack(closest) && !canAttack(curr)) {
				continue;
			} else if ((canAttack(curr) && !canAttack(closest)) || (currDist < closestDist)) {
				closest = curr;
			} else if (curr == Dungeon.hero &&
					(currDist == closestDist || (canAttack(curr) && canAttack(closest))) ) {
				closest = curr;
			}
		}
		return closest;
	}

	//*************************** 死亡通知 ***************************

	@Override
	public void die( Object cause ) {
		super.die( cause );
		//通知关卡做 squadWipe 检查（T10 实现双结局结算；读档安全：关卡字段随bundle恢复）
		if (Dungeon.level instanceof PrisonBossLevel) {
			((PrisonBossLevel) Dungeon.level).onSquadMemberDied(this);
		}
	}

	//*************************** 剧情文案 ***************************

	@Override
	public String description() {
		return storyDescription();
	}

	/** 子类实现：剧情描述（硬编码中文，含背景故事与狂热信徒对立情绪的文案） */
	protected abstract String storyDescription();

	//*************************** 持久化 ***************************

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SKILL_COOLDOWN, skillCooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺省时保持子类构造函数设置的初始冷却
		if (bundle.contains( SKILL_COOLDOWN )) {
			skillCooldown = bundle.getInt( SKILL_COOLDOWN );
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战火支线BOSS「RZB-YQ60型终结机器人」召唤物：电元素（RZBTeslaElement）
 * - 属性：30 血 / 防御 drRoll 0~5 / 攻击 3~9 / 攻击范围 4 格 / 免疫电元素伤害；
 * - 属性标签：Property.IMMOVABLE（不动，仿 Pylon）+ Property.ELECTRIC（免电口径同 ShockElemental）；
 * - 每回合：
 *     范围内（≤4 格，距离判定、电流无视墙体遮挡）有敌方目标（英雄/其盟友）→ 闪电链攻击（3~9 电元素伤害）；
 *     范围内无敌人 → 若 boss.teslaRotationAllows(this)（按召唤顺序顺时针轮流）→ 向 BOSS 发射闪电链
 *        并调用 boss.receiveTeslaCharge()（BOSS 侧负责回 5 血 + 攻速 buff）；
 *     BOSS 不在场 / 已死亡 → 不动作（原地待机）；
 * - die() → boss.onTeslaElementDeath(this)（BOSS 侧统计本波剩余）；
 * - 存档：持久化 BOSS 引用 id；读档丢失时用"在本层 mobs 中检索 RZBBoss 实例"兜底；
 * - 不入图鉴（召唤物，未注册 Bestiary 即被忽略）。
 *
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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.ShockingDart;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElementalSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class RZBTeslaElement extends Mob {

	/** 攻击范围（格，距离判定、无视墙体遮挡）。 */
	public static final int RANGE = 4;

	/** 电元素伤害区间。 */
	public static final int DMG_MIN = 3;
	public static final int DMG_MAX = 9;

	{
		//贴图复用工程现有电系元素精灵（本次不新增美术资源）
		spriteClass = ElementalSprite.Shock.class;

		HP = HT = 30;
		defenseSkill = 20;

		EXP = 0;
		maxLvl = 0;

		//不动（仿 Pylon：IMMOVABLE，免疫换位/部分陷阱位移）；免电口径同 ShockElemental
		properties.add( Property.IMMOVABLE );
		properties.add( Property.ELECTRIC );

		//免疫电元素伤害：Property.ELECTRIC 仅提供 50% 抗性，这里并入电系伤害类获得完全免疫
		//（与 Property.ELECTRIC 的 resistances 集合保持一致）
		immunities.add( WandOfLightning.class );
		immunities.add( Shocking.class );
		immunities.add( Potential.class );
		immunities.add( Electricity.class );
		immunities.add( ShockingDart.class );
		immunities.add( Elemental.ShockElemental.class );

		//主动敌方单位（供英雄的盟友索敌；本怪 act 自管逻辑，不用 Mob 状态机）
		state = HUNTING;
	}

	//==================== BOSS 引用（存档持久化 + 读档兜底） ====================
	private RZBBoss boss;
	private int bossId = -1;

	/** BOSS 生成时调用（存档持久化引用，见 boss() 兜底）。 */
	public void setBoss( RZBBoss boss ) {
		this.boss = boss;
		this.bossId = (boss != null) ? boss.id() : -1;
	}

	/** 取当前存活的 BOSS；引用丢失时在本层 mobs 中检索 RZBBoss 兜底。 */
	private RZBBoss boss() {
		if (boss != null && boss.isAlive()) {
			return boss;
		}
		RZBBoss found = null;
		if (bossId != -1 && Actor.findById( bossId ) instanceof RZBBoss) {
			found = (RZBBoss) Actor.findById( bossId );
		}
		if (found == null && Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs) {
				if (m instanceof RZBBoss && m.isAlive()) {
					found = (RZBBoss) m;
					break;
				}
			}
		}
		boss = found;
		return boss;
	}

	//==================== 行为 ====================
	@Override
	protected boolean act() {

		//视野数组维护（与 Char.act 同口径；本怪不依赖视野，但保持数据完整）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//不动单位：把落在本格的物品抛出（口径同 Pylon）
		throwItems();

		//范围内有敌方目标 → 闪电链攻击敌人
		Char target = findHostileInRange();
		if (target != null) {
			zapEnemy( target );
		} else {
			//范围内无敌人 → 按召唤顺序轮流向 BOSS 充能
			RZBBoss b = boss();
			if (b != null && b.isAlive() && b.teslaRotationAllows( this )) {
				fireArc( b );
				b.receiveTeslaCharge();
			}
			//BOSS 不在场/已死亡：不动作（原地待机）
		}

		spend( TICK );
		return true;
	}

	/** 范围内（≤4 格，距离判定）最近的敌方目标（英雄/其盟友）；无则 null。 */
	private Char findHostileInRange() {
		if (Dungeon.level == null) {
			return null;
		}
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
			//距离判定：电流无视墙体遮挡
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d <= RANGE && d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	/** 闪电链攻击：主目标满额 3~9，沿电链传导到的敌方单位 40%（沿用 ShockElemental 的 Shocking.arc 口径）。 */
	private void zapEnemy( Char target ) {
		int dmg = damageRoll();

		//电弧与粒子视觉（缺贴图时跳过，仅结算伤害）
		if (sprite != null && sprite.parent != null && target.sprite != null) {
			ArrayList<Char> affected = new ArrayList<>();
			ArrayList<Lightning.Arc> arcs = new ArrayList<>();
			Shocking.arc( this, target, 2, affected, arcs );

			for (Char ch : affected) {
				if (ch == null || ch == this || ch == target || !ch.isAlive()) continue;
				if (ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
				ch.damage( Math.round( dmg * 0.4f ), new Shocking() );
			}

			arcs.add( new Lightning.Arc( sprite.center(), target.sprite.center() ) );
			sprite.parent.addToFront( new Lightning( arcs, null ) );
			Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
		}

		//主目标电元素伤害
		target.damage( dmg, new Shocking() );
	}

	/** 向 BOSS 发射一道闪电链（视觉；充能结算由 boss.receiveTeslaCharge() 负责）。 */
	private void fireArc( Char target ) {
		if (sprite == null || sprite.parent == null || target.sprite == null) {
			return;
		}
		ArrayList<Lightning.Arc> arcs = new ArrayList<>();
		arcs.add( new Lightning.Arc( sprite.center(), target.sprite.center() ) );
		sprite.parent.addToFront( new Lightning( arcs, null ) );
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( DMG_MIN, DMG_MAX );
	}

	@Override
	public int drRoll() {
		//0~5 防（口径同 ShockElemental）
		return super.drRoll() + Random.NormalIntRange( 0, 5 );
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		RZBBoss b = boss();
		if (b != null) {
			b.onTeslaElementDeath( this );
		}
	}

	/** 召唤物名称（无 messages 词条，硬编码中文，避免 !!!NO TEXT FOUND!!!，口径同 TimeLord.Mirror）。 */
	@Override
	public String name() {
		return "电元素";
	}

	@Override
	public String toString() {
		return name();
	}

	//==================== 序列化 ====================
	private static final String BOSS_ID = "boss_id";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BOSS_ID, (boss != null) ? boss.id() : bossId );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( BOSS_ID )) {
			bossId = bundle.getInt( BOSS_ID );
		}
		//boss 引用延迟解析（见 boss()），避免读档顺序导致的丢失
	}
}
/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EnergySlimeSprite;

/**
 * 能量史莱姆（观察者模式专属怪）。玩家口径 2026-10-07：
 *  - 数值和史莱姆一模一样（HP/防御/命中/伤害/EXP/等级上限全部继承，一个字都不改）。
 *  - 只有颜色是蓝的 —— 见 EnergySlimeSprite。
 *  - **不具备史莱姆的特性（伤害软化）** —— 见 damageSoftening。
 *  - 死亡时给玩家（观察者）回 10 点能量。
 *  - 什么都不掉。
 *
 * 继承 Slime 而不是照抄一份：数值口径要跟史莱姆保持一致，抄一份就等于钉死了快照，
 * 以后史莱姆被调数值这里会偷偷跑偏。所以这里只覆写「跟史莱姆不一样的那几件事」。
 */
public class EnergySlime extends Slime implements MobDeathEffect {

	/** 死亡返还给玩家的能量。 */
	public static final int ENERGY_ON_DEATH = 10;

	{
		spriteClass = EnergySlimeSprite.class;
		//不掉落任何战利品。字段和 lootChance() 两处都要写 —— 光写字段挡不住 Slime.lootChance() 里
		//那条 LimitedDrops 的 Math.pow 倍率（它读的是 super.lootChance()，最终会读到字段，但
		//createLoot() 仍会去 roll 武器池并顺手把 SLIME_WEP.count +1），所以下面的 lootChance() 直接返回 0。
		lootChance = 0f;
	}

	/**
	 * 不具备史莱姆的「伤害软化」。覆写这个开关而不是重抄 damage()：
	 * Java 没法从子类跳回 Mob.damage，子类只能把 Mob.damage 的正文复制一份 —— 那种复制迟早跑偏。
	 * （这个开关本身就是为这条需求加在 Slime.java 上的，默认 true，其它史莱姆一格没变。）
	 */
	@Override
	public boolean damageSoftening() {
		return false;
	}

	/** 什么都不掉。返回 0 让 Mob.rollToDropLoot 连 createLoot() 都不会调。 */
	@Override
	public float lootChance() {
		return 0f;
	}

	/** 宠物粘液球的额外掉落也一并关掉（原版史莱姆是 0.10）。 */
	@Override
	public float slimeBallChance() {
		return 0f;
	}

	@Override
	public void onDeath( Object cause ) {
		//口径是「死亡时恢复玩家 10 点能量」，没写「必须英雄亲杀」—— 所以按字面来：只要它在
		//观察者模式里死了就给。能量是玩家侧的资源，不放怪/没开这个模式时这个概念根本不存在，
		//所以要在 active 里判一下。
		if (SpectatorMode.active) {
			SpectatorMode.addEnergy( ENERGY_ON_DEATH, "能量史莱姆死亡" );
		}
	}
}

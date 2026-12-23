/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 过载（RobotOverload）：死亡洞窟机器人的电流超载状态。
 *
 * 口径（用户 2026-11-14 确认）：
 *  - 受到电场伤害立即进入；非电场电流伤害累计 3 次（+过载抗性）后进入；
 *  - 持续 6 回合：攻速、移速翻倍（倍率读取见 DeathCaveRobot）；
 *  - 每个回合结束扣除自身 4 点生命（直接扣血，可致死）；
 *  - 过载期间进入水中：立即结束过载，受到 10% 最大生命真实伤害 + 麻醉 1 回合。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;

public class RobotOverload extends FlavourBuff {

	/** 过载持续回合 */
	public static final float DURATION = 6f;
	/** 每回合结束自损 */
	public static final int SELF_DAMAGE = 4;

	/** 水中电击伤害源（非电系，避免再次计入过载） */
	public static class WaterShock {}

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)) {
			if (target.sprite != null) {
				target.sprite.centerEmitter().burst(SparkParticle.FACTORY, 12);
				target.sprite.flash();
			}
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
			return true;
		}
		return false;
	}

	@Override
	public boolean act() {

		if (!target.isAlive()) {
			detach();
			return true;
		}

		// 过载期间进入水中：立即结束过载，10% 最大生命真实伤害 + 麻醉 1 回合
		if (Dungeon.level != null && Dungeon.level.map[target.pos] == Terrain.WATER) {
			detach();

			int dmg = Math.max(1, Math.round(target.HT * 0.10f));
			target.HP -= dmg;
			if (target.sprite != null) {
				target.sprite.showStatus(CharSprite.DEFAULT, Integer.toString(dmg));
				target.sprite.flash();
			}
			if (target.HP <= 0) {
				target.die(new WaterShock());
				return true;
			}

			Buff.prolong(target, Paralysis.class, 1f);
			return true;
		}

		// 回合结束自损 4 点（直接扣血，可致死）
		target.HP -= SELF_DAMAGE;
		if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(SELF_DAMAGE));
			target.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
		}
		if (target.HP <= 0) {
			target.die(this);
			detach();
			return true;
		}

		spend(TICK);
		if (cooldown() <= 0f) {
			detach();
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HASTE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.85f, 0.45f, 1f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0f, cooldown() / DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int) cooldown());
	}
}

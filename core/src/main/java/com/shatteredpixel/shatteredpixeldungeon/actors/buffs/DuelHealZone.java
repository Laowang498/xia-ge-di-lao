/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师「公平决斗」奖励治疗圈：
 * - 以决斗目标位置为中心的 6×6 区域
 * - 每回合治疗圈内友军（英雄+友方单位）2 点生命，持续 8 回合
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DuelHealZone extends Buff {

	public static final int DURATION = 8;
	public static final int HEAL_PER_TURN = 2;

	//治疗圈中心（决斗目标位置）
	public int centerPos = -1;
	//剩余回合
	public int left = DURATION;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public void begin(int centerPos) {
		this.centerPos = centerPos;
		this.left = DURATION;
	}

	/** 是否位于 6×6 治疗圈内（dx∈[-3,2]、dy∈[-3,2]，共 36 格） */
	private boolean inZone(int pos) {
		int cx = pos % Dungeon.level.width();
		int cy = pos / Dungeon.level.width();
		int ox = centerPos % Dungeon.level.width();
		int oy = centerPos / Dungeon.level.width();
		int dx = cx - ox;
		int dy = cy - oy;
		return dx >= -3 && dx <= 2 && dy >= -3 && dy <= 2;
	}

	@Override
	public boolean act() {
		if (centerPos >= 0 && Dungeon.level != null) {
			for (Char ch : Actor.chars().toArray(new Char[0])) {
				if (ch == null || !ch.isAlive()) continue;
				//英雄（自身为 NEUTRAL）+ 友方单位
				if (ch != target && ch.alignment != Char.Alignment.ALLY) continue;
				if (!inZone(ch.pos)) continue;
				if (ch.HP >= ch.HT) continue;
				//濒死反击：护盾彻底消失前无法获得任何治疗
				if (DyingCounterShield.healingBlocked(ch)) continue;
				ch.HP = Math.min(ch.HT, ch.HP + HEAL_PER_TURN);
				if (ch.sprite != null) {
					ch.sprite.showStatus(CharSprite.POSITIVE, "+" + HEAL_PER_TURN);
					ch.sprite.emitter().burst(Speck.factory(Speck.HEALING), 2);
				}
			}
		}

		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.3f, 1f, 0.4f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - left) / (float) DURATION);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String toString() {
		return "决斗治疗圈";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "剑术治愈之圈：以决斗目标为中心的 6×6 区域内，"
				+ "每回合治疗友军 " + HEAL_PER_TURN + " 点生命，剩余 " + left + " 回合。";
	}

	private static final String CENTER = "center";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CENTER, centerPos);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		centerPos = bundle.getInt(CENTER);
		left = bundle.getInt(LEFT);
	}
}

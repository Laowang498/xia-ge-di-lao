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

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 幽魂碎片：地狱十八层幽魂骑士、重甲幽魂掉落的新食物。
 * 食用后：
 *  - 恢复 10 点饥饿度；
 *  - 自身获得 10 层诅咒，持续 8 回合；
 *  - 在 5 回合内恢复 15% 最大生命值。
 */
public class WraithShard extends Food {

	{
		// 暂复用幽魂肉图标作为占位，待美术正式替换
		image = ItemSpriteSheet.PHANTOM_MEAT;
		energy = 10f;
	}

	@Override
	protected void satisfy(Hero hero) {
		super.satisfy(hero);
		if (hero == null || !hero.isAlive()) return;
		Buff.affect(hero, Curse.class).curse(10, 8f);
		int totalHeal = Math.max(1, Math.round(hero.HT * 0.15f));
		Buff.affect(hero, WraithShardRegen.class).start(totalHeal, 5);
	}

	@Override
	public int value() {
		return 15 * quantity;
	}

	public static class WraithShardRegen extends Buff {

		private int remainingHeal;
		private int turnsLeft;

		{
			type = buffType.POSITIVE;
		}

		public void start(int totalHeal, int turns) {
			this.remainingHeal += Math.max(0, totalHeal);
			this.turnsLeft = Math.max(this.turnsLeft, turns);
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || turnsLeft <= 0 || remainingHeal <= 0) {
				detach();
				return true;
			}
			int step = (int) Math.ceil(remainingHeal / (float) turnsLeft);
			step = Math.min(step, remainingHeal);
			int actual = Math.min(target.HT - target.HP, step);
			if (actual > 0) {
				target.HP += actual;
				if (target.sprite != null) {
					target.sprite.showStatusWithIcon(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
							Integer.toString(actual),
							com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.HEALING);
				}
			}
			remainingHeal -= step;
			turnsLeft--;
			if (turnsLeft <= 0 || remainingHeal <= 0) {
				detach();
			} else {
				spend(TICK);
			}
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public String toString() {
			return Messages.get(WraithShard.class, "regen_name");
		}

		@Override
		public String desc() {
			return Messages.get(WraithShard.class, "regen_desc", remainingHeal, turnsLeft);
		}

		private static final String REMAINING = "remaining_heal";
		private static final String TURNS = "turns_left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(REMAINING, remainingHeal);
			bundle.put(TURNS, turnsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			remainingHeal = bundle.getInt(REMAINING);
			turnsLeft = bundle.getInt(TURNS);
		}
	}
}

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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * 天狗剧情：正义小队·战士的"忍耐"（无天赋基础版，复用 Endure.EndureTracker 钩子体系）。
 *
 * 时序：
 * - 挂载12回合（enduring=true）：期间受到的伤害减半，并将所受伤害一半积蓄为 damageBonus
 * - 到期转反击阶段（enduring=false，hitsLeft=1）：下次攻击附加全部积蓄值
 * - 反击阶段超时（5回合未攻击）则积蓄作废消失
 *
 * 注意：Char.attack() 的忍耐钩子为精确类匹配后置 instanceof 兜底（详见 Char.java），
 * 因此本子类能被钩子正确命中。
 */
public class MobEndureTracker extends Endure.EndureTracker {

	{
		type = buffType.POSITIVE;
	}

	/** 反击阶段（enduring=false）剩余回合，超时积蓄作废 */
	private int postEndureTurns = 0;

	private static final String POST_ENDURE_TURNS = "post_endure_turns";

	@Override
	public float adjustDamageTaken(float damage) {
		if (enduring) {
			//无天赋基础版：固定减半，积蓄所受伤害一半
			damageBonus += damage / 2f;
			return damage * 0.5f;
		}
		return damage;
	}

	@Override
	public void endEnduring() {
		if (!enduring) {
			return;
		}
		enduring = false;
		//无天赋基础版：单次反击，积蓄值全额附加
		hitsLeft = 1;
		postEndureTurns = 5;

		if (damageBonus > 0) {
			target.sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.3f, 3 );
			Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
			SpellSprite.show(target, SpellSprite.BERSERK);
		} else {
			//忍耐期间未受任何伤害：无蓄力，直接结束
			detach();
		}
	}

	@Override
	public float damageFactor(float damage) {
		if (enduring) {
			return damage;
		}
		int bonusDamage = damageBonus;
		hitsLeft--;
		if (hitsLeft <= 0) {
			detach();
		}
		return damage + bonusDamage;
	}

	@Override
	public boolean act() {
		if (enduring) {
			//忍耐期到期：转反击阶段（不消失，等下次攻击附加）
			endEnduring();
		} else {
			//反击阶段：攻击消耗 hitsLeft，此处仅做超时兜底
			postEndureTurns--;
			if (postEndureTurns <= 0) {
				detach();
			}
		}
		spend( TICK );
		return true;
	}

	@Override
	public String desc() {
		if (enduring) {
			return "正义小队的战士正在忍耐：受到的伤害减半，并将所受伤害的一半积蓄起来。"
					+ "忍耐结束后，他的下次攻击将附加全部积蓄（当前积蓄：" + (int) damageBonus + "）。";
		} else {
			return "战士的忍耐已经结束，蓄势待发——他的下次攻击将附加 "
					+ (int) damageBonus + " 点积蓄伤害！";
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(POST_ENDURE_TURNS, postEndureTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(POST_ENDURE_TURNS)) {
			postEndureTurns = bundle.getInt(POST_ENDURE_TURNS);
		}
	}
}

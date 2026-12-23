/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff.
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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonImp;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 小恶魔的恩赐（DemonBoon，2026-11-04 帮助恶魔线）。
 * 挂玩家，随存档序列化。效果（BOSS 战期间）：
 *  - 帮助4：站在小恶魔 1 格内每回合恢复 5 点生命；
 *  - 帮助2（一次性触发）：50 回合内每回合恢复 5% 最大生命（背包无治疗药水时由助手给予）；
 *  - 帮助5：总法术加成 +15%（AffixStats.magicMultiplier 同一乘区）。
 */
public class DemonBoon extends Buff {

	/** 法术加成（百分比，供 AffixStats.magicMultiplier 调用）。 */
	public static float magicBonusPercent() {
		if (Dungeon.hero == null) return 0f;
		return Dungeon.hero.buff( DemonBoon.class ) != null ? 15f : 0f;
	}

	/** 帮助2：开启 50 回合的 5%/回合 恢复。 */
	public void startRegen( int turns ) {
		regenLeft = turns;
	}

	private int regenLeft = 0;

	private static final String REGEN_LEFT = "regen_left";

	@Override
	public boolean act() {
		Char hero = target;
		if (hero == null || !hero.isAlive()) {
			detach();
			return true;
		}

		//帮助4：小恶魔 1 格内每回合恢复 5 点
		DemonImp assistant = findAssistant();
		if (assistant != null && Dungeon.level.distance( hero.pos, assistant.pos ) <= 1 && hero.HP < hero.HT) {
			hero.HP = Math.min( hero.HT, hero.HP + 5 );
			if (hero.sprite != null && hero.sprite.visible) {
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "5", FloatingText.HEALING );
			}
		}

		//帮助2：50 回合 5%/回合
		if (regenLeft > 0) {
			regenLeft--;
			int heal = Math.max( 1, Math.round( hero.HT * 0.05f ) );
			if (hero.HP < hero.HT) {
				hero.HP = Math.min( hero.HT, hero.HP + heal );
				if (hero.sprite != null && hero.sprite.visible) {
					hero.sprite.showStatusWithIcon( CharSprite.POSITIVE,
							Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}

		spend( TICK );
		return true;
	}

	private DemonImp findAssistant() {
		for (Char ch : Actor.chars()) {
			if (ch instanceof DemonImp && ch.isAlive() && ((DemonImp) ch).isAssistant()) {
				return (DemonImp) ch;
			}
		}
		return null;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE; //静默恩赐（描述走文案，不加指示图标）
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( REGEN_LEFT, regenLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		regenLeft = bundle.getInt( REGEN_LEFT );
	}
}

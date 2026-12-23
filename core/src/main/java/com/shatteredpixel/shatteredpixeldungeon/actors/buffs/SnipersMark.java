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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.utils.Bundle;

public class SnipersMark extends FlavourBuff implements ActionIndicator.Action {

	public int object = 0;
	public float percentDmgBonus = 0;

	private static final String OBJECT    = "object";
	private static final String BONUS    = "bonus";
	private static final String DURATION_SET = "durationSet";

	public static final float DURATION = 4f;

	//本次标记的实际总时长（联动升级会延长）；仅用于图标渐隐显示，不参与战斗结算
	public float durationSet = DURATION;

	{
		type = buffType.POSITIVE;
	}

	public void set(int object, float bonus){
		set(object, bonus, DURATION);
	}

	public void set(int object, float bonus, float duration){
		this.object = object;
		this.percentDmgBonus = bonus;
		this.durationSet = Math.max(DURATION, duration);
		SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);
		if (bow != null) {
			ActionIndicator.setAction(this);
		}
	}

	/**
	 * Refreshes the mark to exactly this duration instead of extending its
	 * current remaining time.  Sniper attacks can apply the mark repeatedly;
	 * using Buff.prolong for that path would make the duration grow without a
	 * bound and keep the special-shot damage bonus active indefinitely.
	 */
	public SnipersMark refresh(float duration){
		timeToNow();
		spend(duration * target.resist(SnipersMark.class));
		return this;
	}

	@Override
	public void detach() {
		super.detach();
		ActionIndicator.clearAction(this);
	}
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OBJECT, object );
		bundle.put( BONUS, percentDmgBonus );
		bundle.put( DURATION_SET, durationSet );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		object = bundle.getInt( OBJECT );
		percentDmgBonus = bundle.getFloat( BONUS );
		durationSet = bundle.contains( DURATION_SET ) ? bundle.getFloat( DURATION_SET ) : DURATION;
	}

	@Override
	public int icon() {
		return BuffIndicator.MARK;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (durationSet - visualcooldown()) / durationSet);
	}

	@Override
	public String actionName() {
		SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);

		if (bow == null) return null;

		switch (bow.augment){
			case NONE: default:
				return Messages.get(this, "action_name_snapshot");
			case SPEED:
				return Messages.get(this, "action_name_volley");
			case DAMAGE:
				return Messages.get(this, "action_name_sniper");
		}
	}

	@Override
	public int actionIcon() {
		return HeroIcon.SNIPERS_MARK;
	}

	@Override
	public int indicatorColor() {
		return 0x444444;
	}

	@Override
	public void doAction() {
		
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		
		SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
		if (bow == null) return;
		
		SpiritBow.SpiritArrow arrow = bow.knockArrow();
		if (arrow == null) return;
		
		Char ch = (Char) Actor.findById(object);
		if (ch == null) return;
		
		int cell = QuickSlotButton.autoAim(ch, arrow);
		if (cell == -1) return;
		
		//标记箭显式打标：出箭入口据此区分「本次是狙击标记箭」与「残留状态」
		arrow.markShot = true;
		bow.sniperSpecial = true;
		bow.sniperSpecialBonusDamage = percentDmgBonus;
		
		arrow.cast(hero, cell);
		detach();
		
	}
}

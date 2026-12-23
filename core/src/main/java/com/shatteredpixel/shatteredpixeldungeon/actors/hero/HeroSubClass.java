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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.noosa.Game;

public enum HeroSubClass {

	NONE(HeroIcon.NONE),

	BERSERKER(HeroIcon.BERSERKER),
	GLADIATOR(HeroIcon.GLADIATOR),
	//战士第三专精·狂暴战士（图标暂用狂战士图标占位，待专属图标审核后替换）
	RAGE_WARRIOR(HeroIcon.BERSERKER),

	BATTLEMAGE(HeroIcon.BATTLEMAGE),
	WARLOCK(HeroIcon.WARLOCK),
	//法师第三专精·恶魔法师（图标暂用术士图标占位，待专属图标审核后替换）
	EVIL_MAGE(HeroIcon.WARLOCK),
	
	ASSASSIN(HeroIcon.ASSASSIN),
	FREERUNNER(HeroIcon.FREERUNNER),
	
	SNIPER(HeroIcon.SNIPER),
	WARDEN(HeroIcon.WARDEN),

	CHAMPION(HeroIcon.CHAMPION),
	MONK(HeroIcon.MONK),

	PRIEST(HeroIcon.PRIEST),
	PALADIN(HeroIcon.PALADIN),

	ONE_PUNCH(HeroIcon.CHAMPION),
	BOXER(HeroIcon.MONK),

	NECROMANCER_WITCH(HeroIcon.CHAMPION),
	NECROMANCER_VIKJA(HeroIcon.WARLOCK),

	SWORD_MASTER(HeroIcon.CHAMPION),

	TENGU(HeroIcon.CHAMPION),
	BLOOD_MADMAN(HeroIcon.BERSERKER),

	//元素精灵子职业（图标暂用原版帧占位：木灵=守望者/元素=战斗法师，待专属图标审核后替换）
	WOOD_SPIRIT(HeroIcon.WARDEN),
	ELEMENT_MASTER(HeroIcon.BATTLEMAGE),

	//骑士子职业：圣光骑士（盾牌）/ 无畏骑士（横斩、七进七出、不灭）
	//无畏骑士图标暂用狂战士帧占位，待专属图标审核后替换
	HOLY_KNIGHT(HeroIcon.KNIGHT_HOLY_KNIGHT),
	FEARLESS_KNIGHT(HeroIcon.BERSERKER),

	//剑仙子职业：千万剑决 / 盘古重剑（用对应护甲主动技的图标，与专精一一对应）
	JX_FORMATION(HeroIcon.JX_TEN_MILLION_SWORDS),
	JX_PANGU(HeroIcon.JX_DEMACIA),

	//机关师专精（M1 占位图标，待专属图标审核后替换）
	ENGINEER_ARCHITECT(HeroIcon.SHOCKWAVE),
	ENGINEER_MECHANIC(HeroIcon.ENDURE);

	int icon;

	HeroSubClass(int icon){
		this.icon = icon;
	}
	
	public String title() {
		return Messages.get(this, name());
	}

	public String shortDesc() {
		//强化石·战士（任一方向）：狂战士专精被「愤怒」系统替换，短描述同步替换（选职业窗/信息窗用）
		if (this == BERSERKER
				&& Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR
				&& Dungeon.hero.stoneDirection != 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
						.isBerserkerDirected( Dungeon.hero )){
			return Messages.get( this, name() + "_short_desc_stone" );
		}
		return Messages.get(this, name()+"_short_desc");
	}

	public String desc() {
		//强化石·战士（任一方向）：狂战士专精效果被「愤怒」系统替换，描述同步替换
		if (this == BERSERKER
				&& Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR
				&& Dungeon.hero.stoneDirection != 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
						.isBerserkerDirected( Dungeon.hero )){
			return Messages.get( this, name() + "_desc_stone" );
		}
		//Include the staff effect description in the battlemage's desc if possible
		if (this == BATTLEMAGE){
			String desc = Messages.get(this, name() + "_desc");
			if (Game.scene() instanceof GameScene){
				MagesStaff staff = Dungeon.hero.belongings.getItem(MagesStaff.class);
				if (staff != null && staff.wandClass() != null){
					desc += "\n\n" + Messages.get(staff.wandClass(), "bmage_desc");
					desc = desc.replaceAll("_", "");
				}
			}
			return desc;
		} else {
			return Messages.get(this, name() + "_desc");
		}
	}

	public int icon(){
		return icon;
	}

}

/*
 * 虾哥地牢 —— 机关师护甲主动技【淘金热】（2026-11-23 定稿，替换旧「超载核心」）。
 *
 * 基础：所有建筑攻速翻倍、攻击力 +15%，持续 10 回合；消耗充能 70。
 *
 * T4 词条：
 *  - 无敌：建筑无敌 2 回合 / 射程翻倍 / 攻击力再 +25% / 回血并补给 15 木材 10 石材 5 炼金能量。
 *  - 联动攻击：依赖水晶塔（未实装）。
 *  - 超级炮弹：依赖冰炮塔（未实装）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.TowerGoldRushBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class GoldRush extends ArmorAbility {

	public static final int DURATION = 10;

	{
		baseChargeUse = 70f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		int invincible = hero.pointsInTalent(Talent.EN_GOLD_INVINCIBLE);
		int towers = 0;

		for (Char c : Actor.chars()) {
			if (!(c instanceof Tower) || !c.isAlive()) continue;
			Tower tower = (Tower) c;
			towers++;

			TowerGoldRushBuff buff = Buff.affect(tower, TowerGoldRushBuff.class, DURATION);
			buff.damagePct = 0.15f + (invincible >= 3 ? 0.25f : 0f);
			buff.rangeDouble = invincible >= 2;

			if (invincible >= 1) {
				Buff.affect(tower, Invulnerability.class, 2f);
			}
			if (invincible >= 4) {
				tower.HP = tower.HT;
			}
		}

		if (invincible >= 4) {
			new WoodMaterial().quantity(15).collect();
			new StoneMaterial().quantity(10).collect();
			Dungeon.energy += 5;
		}

		GLog.p("淘金热：所有建筑攻速翻倍、攻击力提升，" + DURATION + " 回合（建筑 " + towers + " 座）");
	}

	@Override
	public int icon() {
		return HeroIcon.COMBO; // 占位：专属图标审核后替换
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EN_GOLD_INVINCIBLE, Talent.EN_GOLD_LINK, Talent.EN_GOLD_SHELL, Talent.HEROIC_ENERGY};
	}
}

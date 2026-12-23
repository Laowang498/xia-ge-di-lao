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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SlimeSprite;
import com.watabou.utils.Random;

public class Slime extends Mob {
	
	{
		spriteClass = SlimeSprite.class;
		
		HP = HT = 20;
		defenseSkill = 5;
		
		EXP = 4;
		maxLvl = 9;
		
		lootChance = 0.2f; //by default, see lootChance()
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 5 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 12;
	}
	
	/**
	 * 「伤害软化」特性是否生效。玩家口径 2026-10-07：能量史莱姆不具备这个特性，覆写成 false。
	 *
	 * 为什么在这里开个开关，而不是让子类自己覆写 damage()：Java 没法从子类跳回爷爷类（Mob）的实现，
	 * 子类能做的最多就是把 Mob.damage 的主体重抄一遍 —— 那种复制迟早跟原版跑偏。
	 * 默认 true，所以现有史莱姆（巨型/腐蚀/蓄能/宠物）行为一字不变。
	 */
	public boolean damageSoftening() {
		return true;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (!damageSoftening()) {
			super.damage(dmg, src);   //不软化：原样进 Mob.damage
			return;
		}
		float scaleFactor = AscensionChallenge.statModifier(this);
		float scaledDmg = dmg/scaleFactor;
		if (scaledDmg >= 5){
			//takes 5/6/7/8/9/10 dmg at 5/7/10/14/19/25 incoming dmg
			scaledDmg = 4 + (float)(Math.sqrt(8*(scaledDmg - 4) + 1) - 1)/2;
		}
		dmg = (int)(scaledDmg*AscensionChallenge.statModifier(this));
		super.damage(dmg, src);
	}

	@Override
	public float lootChance(){
		//each drop makes future drops 1/4 as likely
		// so loot chance looks like: 1/5, 1/20, 1/80, 1/320, etc.
		return super.lootChance() * (float)Math.pow(1/4f, Dungeon.LimitedDrops.SLIME_WEP.count);
	}
	
	@Override
	public Item createLoot() {
		Dungeon.LimitedDrops.SLIME_WEP.count++;
		//WEP_T2 池含投掷物弹力粘液球，roll 到投掷物时重roll
		MeleeWeapon w = null;
		for (int attempts = 0; attempts < 100 && w == null; attempts++){
			Item item = Generator.randomUsingDefaults(Generator.Category.WEP_T2);
			if (item instanceof MeleeWeapon){
				w = (MeleeWeapon) item;
			}
		}
		if (w == null){
			w = new Shortsword();
		}
		w.level(0);
		return w;
	}

	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		super.rollToDropLoot();

		//拥有宠物史莱姆（无论死活）时，额外掉落粘液球（不占用原有战利品）
		tryDropSlimeBall( this, slimeBallChance() );
	}

	/** 额外掉落粘液球的概率。子类可覆写（巨型/巨型蓄能史莱姆为 0.35）。 */
	public float slimeBallChance() {
		return 0.10f;
	}

	/**
	 * 拥有宠物史莱姆（无论死活）时，史莱姆在原有掉落之外额外掉落 1 个粘液球。
	 * @param mob    死亡怪物（用于定位掉落点）
	 * @param chance 掉落概率
	 */
	public static void tryDropSlimeBall( Mob mob, float chance ) {
		if (mob == null || Dungeon.hero == null || Dungeon.level == null) return;
		if (mob.pos < 0 || mob.pos >= Dungeon.level.length()) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.hasPet()) return;
		if (Random.Float() >= chance) return;
		Dungeon.level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.SlimeBall(), mob.pos ).sprite.drop();
	}
}

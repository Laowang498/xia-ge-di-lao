/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机甲爪 | 机甲驾驶员变身的专属临时近战武器（变身期间装备，变身结束丢弃）。
 *
 * 数值（用户 2026-11-27 口径：不再受玩家等级加成）：
 *   · 攻击力固定 10~30（+ 机甲增幅天赋每级 +2 最大攻击力）
 *   · 攻速 1（力量需求取玩家当前力量，永不惩罚）
 *   · 命中/闪避由英雄本体结算（Hero.attackSkill / defenseSkill），本武器不干预
 *   · 图标暂用 GLAIVE 占位，正式图标待美术审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechaClaw extends MeleeWeapon {

	{
		image = ItemSpriteSheet.GLAIVE;   //占位贴图，正式图标待美术替换
		tier = 5;
		levelKnown = true;
		usesTargeting = false;
	}

	/** 机甲增幅升级加成：每级 +2 最大攻击力（最小不变；机甲驾驶员「构造物解析→机甲增幅」天赋）。 */
	public int upgradeMaxAtkBonus(){
		Hero hero = Dungeon.hero;
		return hero == null ? 0
				: com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.UPGRADE_MAXATK_PER
				* com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.mechaUpgradeLevel(hero);
	}

	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	@Override
	public boolean isUpgradable(){
		return false;
	}

	@Override
	public int STRReq(int lvl){
		//力量需求取玩家当前力量：机甲不因力量不足而降攻速
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.STR();
	}

	@Override
	public int min(int lvl){
		return 10;
	}

	@Override
	public int max(int lvl){
		return 30 + upgradeMaxAtkBonus();
	}

	@Override
	public int damageRoll(Char owner){
		//相位斩伤害替换：下次近战攻击被相位斩区间取代（MechaSkills.executePhaseSlash 置位）
		if (owner instanceof Hero && com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.phaseSlashDamageActive){
			Hero hero = (Hero) owner;
			return com.watabou.utils.Random.NormalIntRange(
					com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.phaseSlashMin(hero),
					com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.phaseSlashMax(hero));
		}
		if (owner instanceof Hero){
			return Hero.heroDamageIntRange(min(), max());
		} else {
			return Random.NormalIntRange(min(), max());
		}
	}

	@Override
	public ArrayList<String> actions(Hero hero){
		ArrayList<String> actions = super.actions(hero);
		//变身期间武器锁定：不允许摘下
		actions.remove(AC_UNEQUIP);
		//去掉决斗者能力与盘龙决入口
		actions.remove(MeleeWeapon.AC_ABILITY);
		actions.remove(MeleeWeapon.AC_PANLONG);
		return actions;
	}

	@Override
	public String info(){
		String info = super.info();
		int upg = upgradeMaxAtkBonus();
		info += "\n\n机甲驾驶员的融合机甲本体。攻击力 " + min() + "~" + max()
				+ "（固定 10~30" + (upg > 0 ? " + 机甲增幅" + upg : "")
				+ "），攻速与移速 1，命中与闪避沿用你的本体数值。";
		return info;
	}
}

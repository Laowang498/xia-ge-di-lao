/*
 * 虾哥地牢 —— 机甲驾驶员护甲主动技【洪荒巨剑】（2026-11-27 机甲装甲主动技体系）。
 *
 * 仅机甲状态可用；消耗充能 85；无冷却（仅充能）。
 *
 * 效果：选择一个地标，机甲跳起变为一把巨剑，每 0.5s 蓄力一次共 4 次（伤害越高剑越大，
 *       纯演出），最后向下一劈：对自身到标记点的直线路径 + 左右各扩 2 格（总宽 5 格）
 *       上的所有单位造成物理伤害（无视盾牌和护盾，绕过护盾吸收与格挡直接扣血）。
 *       路径中心线全额伤害，其余两排各 50%。
 *
 * 伤害（实时更新）：+10+[25% 玩家本体攻击下限] ~ +20+[50% 玩家本体攻击上限]；
 *       开天辟地天赋逐级提升加成（35%/70% → 45%/80% → 50%/90% → 50%/110%）。
 *
 * T4 词条：开天辟地（EN_SWORD_HEAVEN）/ 充能加速（EN_CHARGE_REFUND）/ HEROIC_ENERGY。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class PrimitiveGiantSword extends ArmorAbility {

	{
		baseChargeUse = 85f;
	}

	@Override
	public void use(Armor armor, Hero hero) {
		//仅机甲状态可用（用户 2026-11-27 确认口径）
		if (!MechaTransform.isMechaForm(hero)){
			GLog.w("洪荒巨剑仅机甲状态可用");
			return;
		}
		super.use(armor, hero);
	}

	@Override
	public boolean availableFor(Hero hero) {
		//仅机甲驾驶员可选（替换移动堡垒的专精，2026-11-27 用户确认）
		return hero == null || hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ENGINEER_MECHANIC;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		//取消选格 / 落点选在脚下：不消耗（自查修复：原版本脚下落点会白扣 85 充能且无任何效果）
		if (target == null || target == hero.pos){
			if (target != null){
				GLog.w("洪荒巨剑的落点不能选在自己脚下");
			}
			return;
		}

		float used = chargeUse(hero);
		armor.charge -= used;
		com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();

		MechaSkills.executePrimitiveSword(hero, target, armor, used);
	}

	@Override
	public String targetingPrompt() {
		return "选择洪荒巨剑的落点";
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.COMBO; //占位：专属图标审核后替换
	}

	@Override
	public Talent[] talents() {
		//2026-11-28 用户口径：天赋按装甲技归属，洪荒巨剑只挂自己的词条 ——
		//开天辟地 / 充能加速，加通用核能与英雄能量。自爆/全能模块/轨道炮归「备用机甲」。
		return new Talent[]{Talent.EN_SWORD_HEAVEN, Talent.EN_CHARGE_REFUND,
				Talent.EN_NUCLEAR, Talent.HEROIC_ENERGY};
	}
}

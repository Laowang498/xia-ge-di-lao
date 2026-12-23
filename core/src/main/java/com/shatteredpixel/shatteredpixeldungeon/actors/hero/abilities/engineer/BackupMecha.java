/*
 * 虾哥地牢 —— 机甲驾驶员护甲主动技【备用机甲】（2026-11-27 机甲装甲主动技体系）。
 *
 * 仅未变身时可用；消耗充能 70；无冷却（仅充能）。
 *
 * 效果：立刻重置自身机甲变身冷却（清除「机甲重组」Buff），但下次变身机甲的
 *       持续时间 -25 回合（一次性标记 BackupMechaPenalty，在核能延长与传说天赋
 *       倍率之后结算，变身时消耗）。
 *
 * T4 词条：仅 HEROIC_ENERGY。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class BackupMecha extends ArmorAbility {

	{
		baseChargeUse = 70f;
	}

	@Override
	public void use(Armor armor, Hero hero) {
		//仅未变身时可用（用户 2026-11-27 确认口径）
		if (MorphForm.isActive(hero)){
			GLog.w("备用机甲仅未变身时可用");
			return;
		}
		if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.TransformCooldown.class) == null){
			GLog.w("机甲重组尚未开始冷却，无需整备备用机甲");
			return;
		}
		super.use(armor, hero);
	}

	@Override
	public boolean availableFor(Hero hero) {
		//仅机甲驾驶员可选（2026-11-27 用户确认）
		return hero == null || hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ENGINEER_MECHANIC;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		armor.charge -= chargeUse(hero);
		com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();

		MechaSkills.castBackupMecha(hero);
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon.COMBO; //占位：专属图标审核后替换
	}

	@Override
	public Talent[] talents() {
		//2026-11-28 用户口径：天赋按装甲技归属，备用机甲只挂自己的词条 ——
		//核能 / 自爆 / 全能模块 / 轨道炮，加通用英雄能量。开天辟地/充能加速归「洪荒巨剑」。
		return new Talent[]{Talent.EN_NUCLEAR, Talent.EN_SELF_DESTRUCT,
				Talent.EN_OMNI_MODULE, Talent.EN_ORBITAL_CANNON, Talent.HEROIC_ENERGY};
	}
}

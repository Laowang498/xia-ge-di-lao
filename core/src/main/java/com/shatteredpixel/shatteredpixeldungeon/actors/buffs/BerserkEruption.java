/*
 * 天狗剧情（狂热信徒第10层A路线）：狂暴爆发 debuff。
 * 选中"帮助天狗脱困"后立即挂载，代表狂热血脉彻底失控。
 * 该程序是自由软件，遵循 GNU GPL v3 许可证。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

/**
 * 狂暴爆发：每回合流失最大生命值 5% 的生命（至少 1 点），直接扣血不致死（生命值最低保留 1 点）。
 * 持续期间无法饮用狂暴药剂（PotionOfBerserk.drink 入口拦截，提示"你饮用后会直接死亡"）。
 * 唯一清除方式：天狗剧情演出中的治疗药水（回满 HP 并移除本 buff）。
 */
public class BerserkEruption extends Buff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 当前每回合流失的生命值（最大生命值的 5%，至少 1 点）。 */
	public int damagePerTurn() {
		return Math.max(1, Math.round(target.HT * 0.05f));
	}

	@Override
	public boolean act() {
		if (target.isAlive() && target.HP > 1) {
			int dmg = Math.min(damagePerTurn(), target.HP - 1);
			//直接扣血：不经过 damage()，避免触发死亡流程与各类受击回调
			target.HP -= dmg;
			if (target.sprite.visible) {
				target.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
			}
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BERSERK;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.6f, 0.1f, 0.15f);
	}

	//图标右上角显示每回合流失的生命值
	@Override
	public String iconTextDisplay() {
		return Integer.toString(damagePerTurn());
	}

	@Override
	public String toString() {
		return "狂暴爆发";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "体内的狂暴血脉彻底失控，生命力正在被不断吞噬。" +
				"\n每回合流失最大生命值 5% 的生命（至少 1 点），但不会因此死亡（生命值最低保留 1 点）。" +
				"\n期间无法饮用狂暴药剂——那会直接要了你的命。" +
				"\n\n唯有天狗的治疗药水能够平息这场爆发。";
	}
}

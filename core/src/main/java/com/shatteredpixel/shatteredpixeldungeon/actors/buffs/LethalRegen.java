/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 夺命余势（决斗家天赋）击破破绽后的恢复效果：
 * - 与瞬间移动(GreaterHaste)同时施加，持续相同回合数
 * - 每回合恢复 1 点生命值；装备剑姬的遗物时恢复 2 点
 * - 受传奇天赋「濒死反击」的治疗封锁影响（护盾未消前无法治疗）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class LethalRegen extends Buff {

	{
		revivePersists = true;
	}

	private int left = 0;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		if (target instanceof Hero){
			Hero hero = (Hero) target;
			int amt = (hero.belongings.getItem(FencersRelic.class) != null) ? 2 : 1;
			//词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
			amt = Math.max(1, Math.round(amt * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
			//濒死反击：护盾彻底消失前无法获得任何治疗
			if (hero.HP < hero.HT && !DyingCounterShield.healingBlocked(hero)){
				int heal = Math.min(amt, hero.HT - hero.HP);
				hero.HP += heal;
				if (hero.sprite != null){
					hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
			}
		}

		left--;
		if (left <= 0){
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	/** 设置持续回合数（与瞬间移动保持一致）。 */
	public void set(int turns){
		left = turns;
	}

	@Override
	public int icon() {
		return BuffIndicator.LETHAL_REGEN;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.3f, 0.3f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, left / (float)Math.max(1, 5));
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", left);
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
	}
}
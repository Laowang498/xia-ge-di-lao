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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public abstract class ArmorAbility implements Bundlable {

	protected float baseChargeUse = 35;

	public void use( Armor armor, Hero hero ){
		//传奇天赋：回归基本功——无法使用护甲主动技（已穿护甲被动保留）
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BACK_TO_BASICS)) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("回归基本功：无法使用护甲主动技");
			return;
		}
		if (targetingPrompt() == null){
			activateAndMaybeRefresh(armor, hero, hero.pos);
		} else {
			GameScene.selectCell(new CellSelector.Listener() {
				@Override
				public void onSelect(Integer cell) {
					activateAndMaybeRefresh(armor, hero, cell);
				}

				@Override
				public String prompt() {
					return targetingPrompt();
				}
			});
		}
	}

	/**
	 * 传奇天赋·终极刷新：装甲主动技释放后立刻重置冷却（每层限 1 次）。
	 * 实现口径：快照释放前充能 → 调用 activate → 若充能确实被扣减（释放成立），
	 * 则返还至释放前水平并标记本层已用；若目标选择取消/释放失败（充能未变）则不消耗次数。
	 */
	private void activateAndMaybeRefresh( Armor armor, Hero hero, Integer target ){
		float chargeBefore = armor.charge;
		boolean eligible = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ULTIMATE_REFRESH);
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.UltimateRefreshTracker tracker
				= eligible ? hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.UltimateRefreshTracker.class) : null;
		if (eligible && tracker == null){
			tracker = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
					hero, com.shatteredpixel.shatteredpixeldungeon.actors.legend.UltimateRefreshTracker.class);
		}
		activate(armor, hero, target);
		if (tracker != null && !tracker.usedThisFloor() && armor.charge < chargeBefore - 0.001f){
			armor.charge = Math.min(100f, Math.max(armor.charge, chargeBefore));
			tracker.markUsed();
			Item.updateQuickslot();
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p("终极刷新：装甲主动技冷却已重置（本层已生效 1 次）");
		}
	}

	//leave null for no targeting
	public String targetingPrompt(){
		return null;
	}

	/**
	 * 该装甲技对当前英雄是否可选（专精过滤，2026-11-27 机甲装甲主动技体系）。
	 * 三选一窗口/信息窗按此过滤；已存储在旧档护甲上的实例不受影响（保留可用）。
	 */
	public boolean availableFor( Hero hero ){
		return true;
	}

	public boolean useTargeting(){
		return targetingPrompt() != null;
	}

	public int targetedPos( Char user, int dst ){
		return new Ballistica( user.pos, dst, Ballistica.PROJECTILE ).collisionPos;
	}

	public float chargeUse( Hero hero ){
		float chargeUse = baseChargeUse;
		if (hero.hasTalent(Talent.HEROIC_ENERGY)){
			//reduced charge use by 12%/23%/32%/40%
			switch (hero.pointsInTalent(Talent.HEROIC_ENERGY)){
				case 1: default:
					chargeUse *= 0.88f;
					break;
				case 2:
					chargeUse *= 0.77f;
					break;
				case 3:
					chargeUse *= 0.68f;
					break;
				case 4:
					chargeUse *= 0.6f;
					break;
			}
		}
		return chargeUse;
	}

	protected abstract void activate( Armor armor, Hero hero, Integer target );

	public String name(){
		return Messages.get(this, "name");
	}

	public String shortDesc(){
		return Messages.get(this, "short_desc");
	}

	public String desc(){
		return Messages.get(this, "desc") + "\n\n" + Messages.get(this, "cost", (int)baseChargeUse);
	}

	public int icon(){
		return HeroIcon.NONE;
	}

	public abstract Talent[] talents();

	@Override
	public void storeInBundle(Bundle bundle) {
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
	}
}

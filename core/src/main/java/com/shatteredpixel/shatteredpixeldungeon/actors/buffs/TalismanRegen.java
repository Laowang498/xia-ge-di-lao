/*
 * Shattered Pixel Dungeon
 *
 * 急速恢复（TalismanRegen）：马符咒的持续恢复部分。
 *  - 释放模式：立刻回复 50% 最大生命（由 HorseTalisman 完成）后，8 回合内再恢复 50%。
 *  - 护甲模式：贴附护甲后，生命低于 15% 时触发并消耗符咒：清负面 + 立刻 50% + 8 回合 50%。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class TalismanRegen extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	private static final float DURATION = 8f;

	private float left = DURATION;

	//护甲模式
	private boolean armorMode = false;
	private Armor armor;

	/** 护甲模式初始化：等待生命低于 15% 触发。 */
	public void setupArmor( Armor armor ){
		this.armorMode = true;
		this.armor = armor;
		this.left = 0f;
	}

	public void setArmor( Armor armor ){
		this.armor = armor;
	}

	/** 释放模式：开始 8 回合恢复。 */
	public void beginRegen(){
		this.left = DURATION;
	}

	@Override
	public int icon() {
		if (left <= 0f) return BuffIndicator.NONE;
		return BuffIndicator.HEALING;
	}

	@Override
	public boolean act() {
		if (armorMode){
			//护甲脱下：结束
			if (armor == null || !(target instanceof Hero) || !armor.isEquipped((Hero)target)){
				detach();
				return true;
			}
			//等待触发条件：生命低于 15%
			if (left <= 0f){
				if (target.HP < target.HT * 0.15f){
					//消耗护甲上的符咒
					armor.detachTalisman();
					triggerFullEffect();
				} else {
					spend( TICK );
					return true;
				}
			}
		}

		if (left > 0f){
			if (target.HP < target.HT){
				int heal = Math.max(1, (int)(target.HT * 0.5f / DURATION));
				target.HP = Math.min(target.HT, target.HP + heal);
				if (target.sprite != null) {
					target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
				}
			}
			left--;
			if (left <= 0f){
				detach();
				return true;
			}
		}
		spend( TICK );
		return true;
	}

	/** 触发/释放时的即时效果：清负面 + 立刻回复 50% 最大生命，并开启 8 回合恢复。 */
	public void triggerFullEffect(){
		//移除常见负面效果
		Class<?>[] debuffs = {
				Burning.class, Poison.class, Bleeding.class, Slow.class, Weakness.class,
				Cripple.class, Vulnerable.class, Hex.class, Chill.class, Frost.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze.class,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class
		};
		for (Class<?> c : debuffs){
			@SuppressWarnings("unchecked")
			Class<? extends Buff> bc = (Class<? extends Buff>) c;
			Buff.detach(target, bc);
		}

		int heal = Math.max(1, Math.round(target.HT * 0.5f));
		target.HP = Math.min(target.HT, target.HP + heal);
		if (target.sprite != null) target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);

		left = DURATION;
		if (target instanceof Hero) {
			GLog.p(Messages.get(TalismanRegen.class, "trigger"));
		}
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)left);
	}

	private static final String LEFT = "left";
	private static final String ARMOR = "armor";
	private static final String ARMOR_MODE = "armor_mode";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( ARMOR_MODE, armorMode );
		if (armor != null) bundle.put( ARMOR, armor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
		armorMode = bundle.getBoolean( ARMOR_MODE );
		armor = bundle.contains(ARMOR) ? (Armor)bundle.get(ARMOR) : null;
	}
}

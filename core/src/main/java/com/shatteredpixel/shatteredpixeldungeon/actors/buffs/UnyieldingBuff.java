/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇天赋「坚毅不倒」的持续效果 Buff。
 * 当血量高于 15% 时自动移除，提供 15% 伤害增幅。
 * 角色身上散发红色粒子。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class UnyieldingBuff extends Buff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public boolean act() {
		//血量恢复到 15% 以上时自动移除
		if (target.HP >= target.HT * 0.15f) {
			detach();
			return true;
		}
		//必须 spend(TICK)：diactivate() 会把本 Buff 停摆（time=Float.MAX_VALUE），
		//之后永不再 act → 血量回到 15% 以上时也没人移除它，增幅会一直挂着。
		//（同理不能"不 spend 直接 return"：会被引擎在同一帧反复 act → 卡死，见 Curse.java 同款注释。）
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.BERSERK;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0f, 0f);
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.add(CharSprite.State.UNYIELDING);
		} else {
			target.sprite.remove(CharSprite.State.UNYIELDING);
		}
	}

	@Override
	public String toString() {
		return "坚毅不倒";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "血量低于 10% 时受到的伤害降为 1。" +
				"\n当前获得 15% 伤害增幅，血量恢复到 15% 以上时自动移除。";
	}
}

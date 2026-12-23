/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗机器人的出场护盾（MachineShieldBuff）
 * - 出场即满值（行走 40 / 飞行 30）、不随时间衰减、**被打空即永久失去**
 *   （宿主 DarkBot 在被打空后置 shieldBroken，此后不再补挂，见 DarkBot.ensureSpawnShield）
 * - 采用原版 ShieldBuff 机制：先于血量吸收伤害；真实伤害与诅咒走独立通道，天然穿透护盾
 * - 护盾存在期间显示原版 SHIELDED 光环
 * 说明：现有 ArmorShieldBuff 是"2 回合后消失/衰减"、CrystalShield 是"每回合衰减 1"，
 *       均不符合"永久不衰减"的需求，故新增本类（act() 仅占位计时）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkBot;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class MachineShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
	}

	//不衰减：仅占位计时；护盾被打空时由 ShieldBuff.absorbDamage 自动 detach
	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	//被打空 → 回调宿主（宿主持久记住"护盾已失去"，不再补挂）
	@Override
	public int absorbDamage( int dmg ) {
		int left = super.absorbDamage( dmg );
		if ( shielding() <= 0 && target instanceof DarkBot ) {
			((DarkBot) target).onShieldBroken();
		}
		return left;
	}

	@Override
	public void fx( boolean on ) {
		if (on) {
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( ShieldBuff.class ) == null) {
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		//钢蓝色调，与黑暗机器的机体冷光一致
		icon.hardlight( 0.45f, 0.62f, 0.78f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", shielding() );
	}
}
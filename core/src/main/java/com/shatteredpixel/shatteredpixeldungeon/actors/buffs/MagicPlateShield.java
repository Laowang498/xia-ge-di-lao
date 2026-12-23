/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 魔法板甲护盾：战斗中闪避 3 次伤害后由魔法板甲展开的护盾。
 * - 不随回合衰减（act() 仅空转），直到战斗结束由 MagicPlateArmor.MagicPlateTracker 移除
 * - 独立护盾：与元素精灵魔法屏障等其它护盾互不合并，按原版护盾优先级依次吸收
 * - 被消耗至 0 立即消失（detachesAtZero）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class MagicPlateShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	//不衰减：仅按回合空转，等待战斗结束时由跟踪器移除
	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.62f, 0.52f, 1f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ) {
		if (on) {
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (ShieldBuff.totalShielding( target ) == 0) {
			//仅当已无任何护盾时才移除护盾光效（避免误关其它护盾的视觉）
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", shielding() );
	}
}
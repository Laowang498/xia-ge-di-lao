/*
 * 亚特兰蒂斯能量护盾（2026-10-29）
 *
 * - 战斗中由亚特兰蒂斯之甲展开，数值 = 当前能量；
 * - 不随时间衰减，战斗结束由护甲回收剩余值转回能量；
 * - 原始写入，绕过传奇天赋/词条挑战的护盾增幅（玩家口径：不吃任何增幅）；
 * - 与其它护盾独立，按原版护盾优先级吸收。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class AtlantisShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	public static void grantRaw( Hero hero, int amount ){
		if (hero == null || amount <= 0) return;
		AtlantisShield shield = Buff.affect( hero, AtlantisShield.class );
		if (shield != null){
			shield.setShieldRaw( amount );
		}
	}

	@Override
	public boolean act() {
		if (shielding() <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.25f, 0.85f, 1f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ) {
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (ShieldBuff.totalShielding( target ) == 0){
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", shielding() );
	}
}

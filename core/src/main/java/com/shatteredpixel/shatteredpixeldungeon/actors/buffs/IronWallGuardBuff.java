/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗持盾战甲【铜墙铁壁】的百分比减伤：
 * 复用 Endure.EndureTracker 的受击钩子（Char.attack 会走 buffs(EndureTracker) 兜底），
 * 只做伤害乘算，不积蓄、不反击。到期由 FlavourBuff 自动解除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.warrior.Endure;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class IronWallGuardBuff extends Endure.EndureTracker {

	{
		type = buffType.POSITIVE;
	}

	/** 伤害乘数：自身 0.5（减伤50%），友军 0.75（减伤25%）。 */
	private float factor = 0.75f;

	public void setFactor( float factor ) {
		this.factor = Math.max( 0.05f, Math.min( 1f, factor ) );
	}

	public float factor() {
		return factor;
	}

	@Override
	public float adjustDamageTaken( float damage ) {
		return damage * factor;
	}

	@Override
	public float damageFactor( float damage ) {
		return damage;
	}

	@Override
	public void endEnduring() {
		detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.62f, 0.68f, 0.86f );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", Math.round( (1f - factor) * 100f ), (int)Math.ceil( visualcooldown() ) );
	}

	private static final String FACTOR = "factor";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FACTOR, factor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		factor = bundle.contains( FACTOR ) ? bundle.getFloat( FACTOR ) : 0.75f;
	}
}

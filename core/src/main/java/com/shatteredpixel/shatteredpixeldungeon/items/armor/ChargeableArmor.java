/*
 * 充能护甲接口（2026-11-18）
 *
 * 复苏甲 / 自爆铠甲 / 高爆铠甲共用：护甲自身携带 0~100% 充能，
 * 由 ArmorChargeTracker 每 3 回合恢复 1%（受 RingOfEnergy 充能速度增幅）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

public interface ChargeableArmor {

	int CHARGE_MAX = 100;

	float charge();

	void addCharge( float amount );

	default boolean isFullyCharged(){
		return charge() >= CHARGE_MAX;
	}

	void consumeCharge();

}

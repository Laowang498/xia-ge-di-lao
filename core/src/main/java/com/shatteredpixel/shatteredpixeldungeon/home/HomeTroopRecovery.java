package com.shatteredpixel.shatteredpixeldungeon.home;

/** Whole-point recovery and the slime cooldown, shared by both home battle simulations. */
public final class HomeTroopRecovery {
	private double timeToHeal = 1d;
	private double slimeRecovery, slimeCooldown;
	/** 老鹰：距上次受伤累计秒数（2026-12-10，6 秒未受伤每秒回 1 血）。 */
	private double sinceHurt = HomeTroop.EAGLE_REGEN_DELAY_SECONDS;

	/** 老鹰受到任何伤害时调用：重置回血计时。 */
	public void onDamaged(){
		sinceHurt = 0d;
		timeToHeal = 1d;
	}

	public float update( HomeTroop troop, boolean inWater, float hp, float maxHp, float dt ){
		if (troop == HomeTroop.CRAB){
			if (inWater) return heal( hp, maxHp, dt );
			timeToHeal = 1d;
		} else if (troop == HomeTroop.SLIME){
			slimeCooldown = Math.max( 0d, slimeCooldown - dt );
			if (hp < maxHp / 2f && slimeCooldown == 0d){
				slimeRecovery = 10d;
				slimeCooldown = 50d;
				timeToHeal = 1d;
			}
			double active = Math.min( slimeRecovery, dt );
			slimeRecovery -= active;
			return heal( hp, maxHp, active );
		} else if (troop == HomeTroop.EAGLE){
			//老鹰（2026-12-10）：6 秒未受伤后每秒恢复 1 血量
			sinceHurt += dt;
			if (sinceHurt >= HomeTroop.EAGLE_REGEN_DELAY_SECONDS) return heal( hp, maxHp, dt );
		}
		return hp;
	}

	private float heal( float hp, float maxHp, double elapsed ){
		timeToHeal -= elapsed;
		while (timeToHeal <= 1e-7){
			timeToHeal += 1d;
			hp = Math.min( maxHp, hp + 1f );
		}
		return hp;
	}
}

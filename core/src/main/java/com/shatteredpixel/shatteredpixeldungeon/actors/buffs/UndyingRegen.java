/*
 * 不死之甲·低血恢复（2026-11-03）
 *
 * 逻辑（由 act() 每回合驱动，战斗状态读 ZombieLineTracker）：
 *  - 战斗中 armed 且 HP < 12% 最大生命 → 触发：立刻恢复 burstHeal(lvl) 点（≤12%HT 封顶），
 *    开启 regen 模式，armed=false，衰减层数 +1（每层独立 200 回合窗口）；
 *  - regen 模式中每回合恢复 (regenBase(lvl) + 5% 已损生命) × 衰减乘数（≤12%HT 封顶），
 *    飘字显示实际恢复值；
 *  - 脱战：regen 关闭、armed 重置（下次进战斗若仍低血会立刻再触发并再叠一层）；
 *  - 极度饥饿（STARVING）不恢复；不受治疗增幅影响（直接 HP 写入，不走 hero.heal）；
 *  - 自检：护甲不再穿戴即卸载；所有字段随存档持久化。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class UndyingRegen extends Buff {

	//触发armed：脱战重置；触发一次后需脱战才能再次触发
	private boolean armed = true;
	//regen 模式（触发后开启，脱战关闭）
	private boolean regenMode = false;
	//每层衰减的独立窗口（下标即槽位；非 0 为活跃层，每回合 -1，归 0 该层过期）
	private int[] decayWindows = new int[8];

	private static final String ARMED = "ua_armed";
	private static final String REGEN_MODE = "ua_regen_mode";
	private static final String DECAY_WINDOWS = "ua_decay_windows";

	{
		type = buffType.POSITIVE;
	}

	/** 当前活跃衰减层数。 */
	public int decayStacks() {
		int n = 0;
		for (int w : decayWindows) {
			if (w > 0) n++;
		}
		return n;
	}

	/** 装甲僵尸复用：外部触发一次 burst（HeavyZombie 自管状态，不走本 Buff）。 */
	public static int burstAmount( int lvl, int maxHP ) {
		return UndyingArmor.capHeal( UndyingArmor.burstHeal( lvl ), maxHP );
	}

	/** 装甲僵尸复用：按衰减层数折算后的每回合恢复量（≤12%HT 封顶）。 */
	public static int regenAmount( int lvl, int maxHP, int curHP, int stacks ) {
		if (UndyingArmor.decayMultiplier( stacks ) <= 0f) return 0;
		int missing = Math.max( 0, maxHP - curHP );
		float amount = (UndyingArmor.regenBase( lvl ) + missing * UndyingArmor.MISSING_HP_FRACTION)
				* UndyingArmor.decayMultiplier( stacks );
		return UndyingArmor.capHeal( Math.round( amount ), maxHP );
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof UndyingArmor)) {
			detach();
			return true;
		}
		UndyingArmor armor = (UndyingArmor) hero.belongings.armor();
		int lvl = armor.buffedLvl();

		//衰减窗口推进（无论战斗与否都走 200 回合自然过期）
		advanceDecay();

		ZombieLineTracker tracker = hero.buff( ZombieLineTracker.class );
		boolean inCombat = tracker != null && tracker.inCombat();

		if (!inCombat) {
			//脱战：停止恢复，重置 armed（下场战斗低血可再触发）
			regenMode = false;
			armed = true;
		} else {
			float triggerHP = hero.HT * UndyingArmor.TRIGGER_HP_FRACTION;
			if (armed && hero.HP > 0 && hero.HP < triggerHP) {
				//触发：立刻恢复 + 开启 regen + 叠一层衰减
				armed = false;
				regenMode = true;
				stackDecay();
				int amount = burstAmount( lvl, hero.HT );
				if (amount > 0) {
					hero.HP = Math.min( hero.HT, hero.HP + amount );
					hero.sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
				}
			}
			if (regenMode && hero.HP < hero.HT) {
				int amount = regenAmount( lvl, hero.HT, hero.HP, decayStacks() );
				if (amount > 0) {
					//极度饥饿：不恢复
					Hunger hunger = hero.buff( Hunger.class );
					boolean starving = hunger != null && hunger.isStarving();
					if (!starving) {
						hero.HP = Math.min( hero.HT, hero.HP + amount );
						//每回合恢复显示实际值
						hero.sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
					}
				}
			}
		}

		spend( TICK );
		return true;
	}

	private void advanceDecay() {
		for (int i = 0; i < decayWindows.length; i++) {
			if (decayWindows[i] > 0) {
				decayWindows[i]--;
			}
		}
	}

	private void stackDecay() {
		for (int i = 0; i < decayWindows.length; i++) {
			if (decayWindows[i] <= 0) {
				decayWindows[i] = UndyingArmor.DECAY_TURNS;
				return;
			}
		}
		//槽位满（8 层，乘数早已为 0）：忽略多余层
	}

	@Override
	public int icon() {
		return regenMode ? BuffIndicator.HEALING : BuffIndicator.NONE;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ARMED, armed );
		bundle.put( REGEN_MODE, regenMode );
		bundle.put( DECAY_WINDOWS, decayWindows );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		armed = bundle.getBoolean( ARMED );
		regenMode = bundle.getBoolean( REGEN_MODE );
		int[] arr = bundle.getIntArray( DECAY_WINDOWS );
		if (arr != null && arr.length == decayWindows.length) {
			decayWindows = arr;
		}
	}
}

/*
 * 克苏鲁系护甲·战斗开始/结束跟踪器（2026-10-29）
 *
 * 口径与 MagicPlateArmor.MagicPlateTracker 同源：
 *  - 战斗事件 = 英雄命中敌人 ∪ 受到敌方伤害 ∪ 完全闪避敌方攻击；
 *  - 连续 4 回合无战斗事件 = 脱战；
 *  - 进入战斗的第一时间触发一次 onCombatStart，脱战触发一次 onCombatEnd。
 *
 * 只服务残破的克苏鲁之甲 / 亚特兰蒂斯之甲 / 科摩罗多创世之甲 / 无畏先锋甲 / 复苏甲。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor;
import com.watabou.utils.Bundle;

public class CthulhuArmorCombatTracker extends Buff {

	//战斗中状态
	private boolean inCombat = false;
	//连续无战斗事件回合数（达到 4 视为脱战）
	private int sinceCombat = 0;
	//本次战斗已进行的英雄回合数
	private int combatTurns = 0;

	//瞬态标记：本回合内是否发生战斗事件（不参与存档）
	private transient boolean eventThisTurn = false;

	public void markCombatEvent() {
		eventThisTurn = true;
		Hero hero = target instanceof Hero ? (Hero) target : null;
		Armor armor = hero == null || hero.belongings == null ? null : hero.belongings.armor();
		if (hero != null && supported( armor ) && !inCombat){
			inCombat = true;
			sinceCombat = 0;
			combatTurns = 0;
			//立即开战：亚特兰蒂斯护盾/科摩罗多无实体必须在首次受击结算前生效
			onCombatStart( hero, armor );
		}
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		Armor armor = hero == null || hero.belongings == null ? null : hero.belongings.armor();

		if (hero == null || !hero.isAlive() || !supported( armor )){
			detach();
			return true;
		}

		if (eventThisTurn){
			eventThisTurn = false;
			if (!inCombat){
				inCombat = true;
				combatTurns = 0;
				onCombatStart( hero, armor );
			}
			sinceCombat = 0;
		} else if (inCombat){
			sinceCombat++;
			if (sinceCombat >= 4){
				inCombat = false;
				combatTurns = 0;
				onCombatEnd( hero, armor );
			}
		}

		if (inCombat){
			combatTurns++;
		}

		spend( TICK );
		return true;
	}

	private static boolean supported( Armor armor ){
		return armor instanceof BrokenCthulhuArmor
				|| armor instanceof AtlantisArmor
				|| armor instanceof KomorodoArmor
				|| armor instanceof VanguardArmor
				|| armor instanceof RevivalArmor;
	}

	private static void onCombatStart( Hero hero, Armor armor ){
		if (armor instanceof BrokenCthulhuArmor){
			BrokenCthulhuArmor.onCombatStart( hero );
		} else if (armor instanceof AtlantisArmor){
			AtlantisArmor.onCombatStart( hero );
		} else if (armor instanceof KomorodoArmor){
			KomorodoArmor.onCombatStart( hero );
		} else if (armor instanceof VanguardArmor){
			VanguardArmor.onCombatStart( hero );
		} else if (armor instanceof RevivalArmor){
			RevivalArmor.onCombatStart( hero );
		}
	}

	private static void onCombatEnd( Hero hero, Armor armor ){
		if (armor instanceof BrokenCthulhuArmor){
			BrokenCthulhuArmor.onCombatEnd( hero );
		} else if (armor instanceof AtlantisArmor){
			AtlantisArmor.onCombatEnd( hero );
		} else if (armor instanceof VanguardArmor){
			VanguardArmor.onCombatEnd( hero );
		}
	}

	/** 取（或惰性挂载）跟踪器；未穿三件克苏鲁甲之一时返回 null。 */
	private static CthulhuArmorCombatTracker tracker( Hero hero ){
		if (hero == null || hero.belongings == null) return null;
		Armor armor = hero.belongings.armor();
		if (!supported( armor )) return null;
		return Buff.affect( hero, CthulhuArmorCombatTracker.class );
	}

	/** 英雄命中敌人 / 受到敌方伤害 */
	public static void onHeroCombatEvent( Hero hero ){
		CthulhuArmorCombatTracker tracker = tracker( hero );
		if (tracker != null) tracker.markCombatEvent();
	}

	/** 敌方即将命中英雄（在伤害结算前调用，保证开战效果先生效） */
	public static void onHeroIncomingAttack( Hero hero ){
		CthulhuArmorCombatTracker tracker = tracker( hero );
		if (tracker != null) tracker.markCombatEvent();
	}

	/** 英雄完全闪避敌方攻击（标准/滑溜/闪避打击/忍者等） */
	public static void onHeroDodged( Hero hero ){
		CthulhuArmorCombatTracker tracker = tracker( hero );
		if (tracker != null) tracker.markCombatEvent();
	}

	private static final String IN_COMBAT = "ca_in_combat";
	private static final String SINCE_COMBAT = "ca_since_combat";
	private static final String COMBAT_TURNS = "ca_combat_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( IN_COMBAT, inCombat );
		bundle.put( SINCE_COMBAT, sinceCombat );
		bundle.put( COMBAT_TURNS, combatTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		inCombat = bundle.getBoolean( IN_COMBAT );
		sinceCombat = bundle.getInt( SINCE_COMBAT );
		combatTurns = bundle.getInt( COMBAT_TURNS );
	}
}

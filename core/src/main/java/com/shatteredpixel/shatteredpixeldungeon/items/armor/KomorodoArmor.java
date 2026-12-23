/*
 * 科摩罗多创世之甲（2026-10-29）
 *
 * 6 阶护甲：抵挡 5+2×lvl ~ 12+5×lvl，力量 22（每 2 级 -1）。
 * - 每场战斗开始获得 3 回合「无实体」（单次伤害降低至 1）；
 * - 3 回合后正常吃 DR；
 * - 不进入常规 T1~T5 掉落池；12 挑战击败克苏鲁时从高级池随机获得实体。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class KomorodoArmor extends Armor {

	/** 每场战斗开场的无实体回合数。 */
	public static final int ETHEREAL_TURNS = 3;

	{
		image = ItemSpriteSheet.KOMORODO_ARMOR;
	}

	public KomorodoArmor() {
		super( 6 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 12 + 5 * Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return 5 + 2 * Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//22；每 2 级 -1（最低 1，避免负数）
		int req = Math.max( 1, 22 - Math.max( 0, lvl ) / 2 );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", ETHEREAL_TURNS );
		return info;
	}

	/** 每场战斗开始：3 回合无实体（由战斗跟踪器保证一场只触发一次）。 */
	public static void onCombatStart( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof KomorodoArmor)) return;
		Buff.prolong( hero, EtherealForm.class, (float) ETHEREAL_TURNS );
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, CthulhuArmorCombatTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}
}

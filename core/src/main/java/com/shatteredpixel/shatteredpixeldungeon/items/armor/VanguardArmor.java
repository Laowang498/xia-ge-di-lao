/*
 * 无畏先锋甲（2026-11-18）
 *
 * 3 阶：抵挡 floor(lvl/2) ~ 4 + 2×lvl，力量 14（+1 级 -1、每 2 级再 -1）。
 * 战斗开始且不在冷却：最小抵挡 +roll(1+floor(lvl/2) ~ 4+2×lvl)，持续 10 回合；
 * 战斗结束：移除加成并冷却 20 回合（按英雄回合计）。加成同时计入实际抵挡与面板最大抵挡。
 * 获取：弓箭手每日任务随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VanguardArmorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class VanguardArmor extends Armor {

	{
		image = ItemSpriteSheet.VANGUARD_ARMOR;
	}

	public VanguardArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 4 + 2*lvl + VanguardArmorBuff.bonus( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero );
	}

	@Override
	public int DRMin( int lvl ) {
		lvl = Math.max( 0, lvl );
		return lvl/2 + VanguardArmorBuff.bonus( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero );
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		int req = 14 - (lvl >= 1 ? 1 : 0) - lvl/2;
		return applyMasteryPotion( Math.max( 1, req ) );
	}

	/** 战斗开始：触发最小抵挡增益（由 CthulhuArmorCombatTracker 调用）。 */
	public static void onCombatStart( Hero hero ) {
		VanguardArmorBuff.trigger( hero );
	}

	/** 战斗结束：移除加成并进入冷却。 */
	public static void onCombatEnd( Hero hero ) {
		VanguardArmorBuff.endCombat( hero );
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, CthulhuArmorCombatTracker.class );
			Buff.affect( (Hero) ch, VanguardArmorBuff.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, CthulhuArmorCombatTracker.class );
			Buff.affect( hero, VanguardArmorBuff.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, VanguardArmorBuff.class );
			Buff.detach( hero, CthulhuArmorCombatTracker.class );
		}
		return ok;
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		info += "\n" + Messages.get( this, "effect",
				1 + lvl/2, 4 + 2*lvl,
				VanguardArmorBuff.bonus( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero ) );
		return info;
	}
}

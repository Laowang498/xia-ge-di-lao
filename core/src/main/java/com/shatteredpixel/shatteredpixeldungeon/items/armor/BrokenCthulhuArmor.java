/*
 * 残破的克苏鲁之甲（2026-10-29）
 *
 * 3 阶护甲：抵挡 1+lvl ~ 7+2×lvl，力量 14（首次升级 -1，每 2 次升级再 -1）。
 * - 战斗开始时若脚下是水：获得 (5+等级) 点地缚根护甲，持续到战斗结束；
 * - 离水不取消（只判开战瞬间）；
 * - 每级 +1 点水中护甲（5+lvl）。
 * - 来源：击败克苏鲁后从未解锁的普通克苏鲁池随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuArmorCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuWaterBarkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BrokenCthulhuArmor extends Armor {

	{
		image = ItemSpriteSheet.BROKEN_CTHULHU_ARMOR;
	}

	public BrokenCthulhuArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 7 + 2 * Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return 1 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级 -1，此后每 2 级再 -1（最低 1，避免负数）
		int req = lvl <= 0 ? 14 : Math.max( 1, 13 - lvl / 2 );
		return applyMasteryPotion( req );
	}

	/** 水中护甲值 = 5 + 等级。 */
	public static int waterArmor( int lvl ) {
		return 5 + Math.max( 0, lvl );
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", waterArmor( buffedLvl() ) );
		return info;
	}

	/** 战斗开始：仅当开战瞬间脚下是水，挂 5+lvl 地缚根护甲。 */
	public static void onCombatStart( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof BrokenCthulhuArmor)) return;
		if (Dungeon.level == null || hero.pos < 0 || !Dungeon.level.water[hero.pos]) return;

		BrokenCthulhuArmor armor = (BrokenCthulhuArmor) hero.belongings.armor();
		CthulhuWaterBarkskin.grant( hero, waterArmor( armor.buffedLvl() ) );
	}

	/** 脱战：只移除本甲的水下护甲，不动其它 Barkskin。 */
	public static void onCombatEnd( Hero hero ) {
		if (hero == null) return;
		Buff.detach( hero, CthulhuWaterBarkskin.class );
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
			Buff.detach( hero, CthulhuWaterBarkskin.class );
		}
		return ok;
	}
}

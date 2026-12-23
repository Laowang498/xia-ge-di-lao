/*
 * 灵魂披风（2026-10-29）
 *
 * 3 阶护甲：+0 抵挡 0~0，力量需求 10。
 * - 非无实体状态：闪避倍率 ×min(1.20 + 0.05×等级, 1.50)；
 * - 每 4 回合（5 级起 3 回合）在英雄回合结束获得 1 回合「无实体」；
 * - 无实体 = 单次伤害降低至 1（EtherealForm）。
 * - 来源：击败克苏鲁后从未解锁的普通克苏鲁池随机解锁。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulCloakTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SoulCloakArmor extends Armor {

	{
		image = ItemSpriteSheet.SOUL_CLOAK_ARMOR;
	}

	public SoulCloakArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 0;
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 10 );
	}

	@Override
	public int value() {
		return 0;
	}

	/** 闪避百分比（描述/升级界面共用）：20% + 5%/级，至多 150%。 */
	public static int evasionPercent( int lvl ) {
		return Math.min( 150, 20 + 5 * Math.max( 0, lvl ) );
	}

	/** 闪避倍率：×min(1.20 + 0.05×等级, 1.50)。 */
	public static float evasionMultiplier( int lvl ) {
		return Math.min( 1.50f, 1.20f + 0.05f * Math.max( 0, lvl ) );
	}

	/** 无实体间隔：5 级起 3 回合，否则 4 回合。 */
	public static int etherealInterval( int lvl ) {
		return lvl >= 5 ? 3 : 4;
	}

	@Override
	public float evasionFactor( Char owner, float evasion ) {
		evasion = super.evasionFactor( owner, evasion );
		if (owner instanceof Hero
				&& owner.buff( EtherealForm.class ) == null){
			evasion *= evasionMultiplier( buffedLvl() );
		}
		return evasion;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				evasionPercent( buffedLvl() ), etherealInterval( buffedLvl() ) );
		return info;
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, SoulCloakTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, SoulCloakTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, SoulCloakTracker.class );
		}
		return ok;
	}
}

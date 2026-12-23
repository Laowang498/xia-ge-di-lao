/*
 * 拟态怪化身的“武器”包装类。
 * 外观/名称/阶级/力量需求全部委托内嵌的真武器（disguise），但伤害恒为该武器的最低值（min(0)~min(0)）。
 * 默认未鉴定（与地面拾取的常规武器一致）；鉴定 / 卸下 / 战斗第 3 回合 → 显型。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mimic;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MimicDoppelCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.watabou.utils.Bundle;

public class MimicWeapon extends MeleeWeapon implements MimicDisguise {

	public MeleeWeapon disguise;
	public MimicPayload payload;

	private static final String DISGUISE = "disguise";
	private static final String PAYLOAD  = "payload";

	public static MimicWeapon create(MeleeWeapon real, int depth) {
		MimicWeapon w = new MimicWeapon();
		w.disguise = real;
		w.payload = new MimicPayload(depth);
		w.applyDisguise();
		return w;
	}

	private void applyDisguise() {
		if (disguise == null) return;
		disguise.levelKnown = false;
		disguise.cursedKnown = false;
		level(disguise.level());
		image = disguise.image;
		tier = disguise.tier;
		levelKnown = false;
		cursedKnown = false;
	}

	@Override
	public MimicPayload mimicPayload() {
		return payload;
	}

	//*************************** 委托显示与数值 ***************************

	@Override
	public int min(int lvl) {
		return disguise != null ? disguise.min(0) : 1;
	}

	@Override
	public int max(int lvl) {
		return disguise != null ? disguise.min(0) : 1;
	}

	@Override
	public int STRReq(int lvl) {
		return disguise != null ? disguise.STRReq(lvl) : 10;
	}

	@Override
	public String name() {
		return disguise != null ? disguise.name() : super.name();
	}

	@Override
	public String desc() {
		return disguise != null ? disguise.desc() : "";
	}

	@Override
	public String info() {
		return disguise != null ? disguise.info() : desc();
	}

	@Override
	public int value() {
		return disguise != null ? disguise.value() : 0;
	}

	//*************************** 触发器 ***************************

	@Override
	public boolean doEquip(Hero hero) {
		boolean ok = super.doEquip(hero);
		if (ok) {
			Buff.affect(hero, MimicDoppelCombatTracker.class);
		}
		return ok;
	}

	/** 副手装备同样算“装备”，需挂同一套战斗回合追踪器。 */
	@Override
	public boolean equipSecondary(Hero hero) {
		boolean ok = super.equipSecondary(hero);
		if (ok) {
			Buff.affect(hero, MimicDoppelCombatTracker.class);
		}
		return ok;
	}

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		boolean ok = super.doUnequip(hero, collect, single);
		if (ok) {
			Buff.detach(hero, MimicDoppelCombatTracker.class);
			if (payload != null && !payload.revealed) {
				triggerReveal(hero, -1);
			}
		}
		return ok;
	}

	@Override
	public Item identify(boolean byHero) {
		if (payload != null && !payload.revealed) {
			triggerReveal(Dungeon.hero, -1);
			return this;
		}
		return super.identify(byHero);
	}

	/** 丢弃≈卸下：装备中被丢弃时先走正常卸下（清空装备槽），既避免幽灵装备又触发显型。 */
	@Override
	public void doDrop(Hero hero) {
		if (isEquipped(hero)) {
			doUnequip(hero, true, false);
			return;
		}
		super.doDrop(hero);
	}

	//*************************** 持久化 ***************************

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DISGUISE, disguise);
		if (payload != null) {
			payload.storeInBundle(bundle);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		disguise = (MeleeWeapon) bundle.get(DISGUISE);
		payload = MimicPayload.restoreFromBundle(bundle);
		applyDisguise();
	}
}

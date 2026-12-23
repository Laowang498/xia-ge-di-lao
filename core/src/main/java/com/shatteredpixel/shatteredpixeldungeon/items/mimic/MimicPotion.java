/*
 * 拟态怪化身的“药水”包装类。
 * 外观/名称/鉴定态全部委托内嵌的真药水（disguise）；使用（喝下）或扔出时立刻显型，且不产生原效果。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mimic;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.watabou.utils.Bundle;

public class MimicPotion extends Potion implements MimicDisguise {

	public Potion disguise;
	public MimicPayload payload;

	private static final String DISGUISE = "disguise";
	private static final String PAYLOAD  = "payload";

	{
		//不可堆叠：不同拟态怪化身的伪装不同，堆叠合并会丢失载荷
		stackable = false;
	}

	public static MimicPotion create(Potion real, int depth) {
		MimicPotion p = new MimicPotion();
		p.disguise = real;
		p.payload = new MimicPayload(depth);
		p.applyDisguise();
		return p;
	}

	private void applyDisguise() {
		if (disguise == null) return;
		disguise.reset();
		image = disguise.image;
	}

	@Override
	public MimicPayload mimicPayload() {
		return payload;
	}

	//*************************** 委托显示 ***************************

	@Override
	public void reset() {
		if (disguise != null) {
			disguise.reset();
			image = disguise.image;
		} else {
			super.reset();
		}
	}

	@Override
	public void refreshAppearance() {
		if (disguise != null) {
			disguise.refreshAppearance();
			image = disguise.image;
		} else {
			super.refreshAppearance();
		}
	}

	@Override
	public boolean isKnown() {
		return disguise != null ? disguise.isKnown() : super.isKnown();
	}

	@Override
	public boolean isIdentified() {
		return disguise != null ? disguise.isIdentified() : super.isIdentified();
	}

	@Override
	public String name() {
		return disguise != null ? disguise.name() : super.name();
	}

	@Override
	public String desc() {
		return disguise != null ? disguise.desc() : super.desc();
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

	/** 拟态怪：喝下不产生原效果（只显型，由 execute 拦截真正入口）。 */
	@Override
	public void apply(Hero hero) {
		// no-op
	}

	@Override
	public void execute(Hero hero, String action) {
		if (payload != null && !payload.revealed
				&& (action.equals(AC_DRINK) || action.equals(AC_CHOOSE))) {
			triggerReveal(hero, -1);
			return;
		}
		super.execute(hero, action);
	}

	/** 扔出：在落点格显型，不产生原效果。 */
	@Override
	public void cast(Hero user, int dst) {
		if (payload != null && !payload.revealed) {
			triggerReveal(user, throwPos(user, dst));
			return;
		}
		super.cast(user, dst);
	}

	@Override
	public Item identify(boolean byHero) {
		if (payload != null && !payload.revealed) {
			triggerReveal(Dungeon.hero, -1);
			return this;
		}
		return super.identify(byHero);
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
		disguise = (Potion) bundle.get(DISGUISE);
		payload = MimicPayload.restoreFromBundle(bundle);
		applyDisguise();
	}
}

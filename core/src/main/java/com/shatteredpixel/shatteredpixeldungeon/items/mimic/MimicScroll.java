/*
 * 拟态怪化身的“卷轴”包装类。
 * 外观/名称/鉴定态全部委托内嵌的真卷轴（disguise）；阅读或扔出时立刻显型，且不产生原效果。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mimic;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.watabou.utils.Bundle;

public class MimicScroll extends Scroll implements MimicDisguise {

	public Scroll disguise;
	public MimicPayload payload;

	private static final String DISGUISE = "disguise";
	private static final String PAYLOAD  = "payload";

	{
		//不可堆叠：不同拟态怪化身的伪装不同，堆叠合并会丢失载荷
		stackable = false;
	}

	public static MimicScroll create(Scroll real, int depth) {
		MimicScroll s = new MimicScroll();
		s.disguise = real;
		s.payload = new MimicPayload(depth);
		s.applyDisguise();
		return s;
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

	/** 抽象实现：真正入口由 execute 拦截为“显型”，本方法不会被调用。 */
	@Override
	public void doRead() {
		// no-op
	}

	@Override
	public void execute(Hero hero, String action) {
		if (payload != null && !payload.revealed && action.equals(AC_READ)) {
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
		disguise = (Scroll) bundle.get(DISGUISE);
		payload = MimicPayload.restoreFromBundle(bundle);
		applyDisguise();
	}
}

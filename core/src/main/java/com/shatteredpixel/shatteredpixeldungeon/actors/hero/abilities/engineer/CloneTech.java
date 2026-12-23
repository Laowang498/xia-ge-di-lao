/*
 * 虾哥地牢 —— 机关师护甲主动技【克隆技术】（2026-11-23 定稿，替换旧「机械军团」）。
 *
 * 基础：选择一个可见单位，克隆其为自身战斗，只会普攻，持续 40 回合（BOSS 20 回合），
 *       不会跨层跟随，不算召唤物；消耗充能 70。
 *
 * T4 词条：
 *  - 延时：到期后不死，每回合受最大生命 8%/7%/6%/4% 饥饿伤害。
 *  - 转移：15/20/20/25% 伤害转给克隆体；+3 起克隆体跨层跟随；+4 持续 +50 回合。
 *  - 跨越伦理：可克隆自己，攻击 50%/60%/70%/100%、武器特效 50%/60%/70%/70%，
 *    +2 起复制英雄的持续性增益状态。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class CloneTech extends ArmorAbility {

	public static final int ENEMY_DURATION = 40;
	public static final int BOSS_DURATION = 20;

	{
		baseChargeUse = 70f;
	}

	@Override
	public String targetingPrompt() {
		return "选择要克隆的单位";
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		if (target == null) return;

		if (!Dungeon.level.heroFOV[target]) {
			GLog.w("目标不可见");
			return;
		}

		Char dst = Actor.findChar(target);
		if (dst == null || !dst.isAlive()) {
			GLog.w("该位置没有可克隆的单位");
			return;
		}

		boolean self = dst == hero;
		int ethics = hero.pointsInTalent(Talent.EN_CLONE_ETHICS);
		if (self && ethics < 1) {
			GLog.w("学会「跨越伦理」后才能克隆自己");
			return;
		}

		int delay = hero.pointsInTalent(Talent.EN_CLONE_DELAY);
		int delayPct = delay <= 0 ? 0 : (delay >= 4 ? 4 : 9 - delay); // 8/7/6/4
		int duration = Char.hasProp(dst, Char.Property.BOSS) ? BOSS_DURATION : ENEMY_DURATION;

		EngineerClone clone = new EngineerClone();
		if (self) {
			int[] pct = {0, 50, 60, 70, 100};
			clone.initSelfClone(hero, duration + (hero.pointsInTalent(Talent.EN_CLONE_TRANSFER) >= 4 ? 50 : 0),
					delayPct, pct[Math.min(4, ethics)], ethics);
		} else {
			clone.initClone(dst, duration + (hero.pointsInTalent(Talent.EN_CLONE_TRANSFER) >= 4 ? 50 : 0), delayPct);
		}

		//找目标附近可站立格（优先英雄相邻）
		int pos = cloneCell(hero, dst);
		if (pos < 0) {
			GLog.w("附近没有可放置克隆体的位置");
			return;
		}
		//放置成功后才扣充能，避免无空位时白扣
		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();
		clone.pos = pos;
		GameScene.add(clone);
		Dungeon.level.occupyCell(clone);
		syncTracker(clone);

		GLog.p("克隆技术：复制了 " + dst.name() + "，持续 " + duration + " 回合");
	}

	private static int cloneCell(Hero hero, Char target) {
		//先试英雄相邻，再试目标相邻
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (canPlace(c)) return c;
		}
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int c = target.pos + n;
			if (canPlace(c)) return c;
		}
		return -1;
	}

	private static boolean canPlace(int cell) {
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.solid[cell]
				&& !Dungeon.level.pit[cell]
				&& Actor.findChar(cell) == null
				&& Dungeon.level.traps.get(cell) == null;
	}

	/**
	 * T4「转移」：英雄受击时把 15/20/20/25% 伤害转给场上的克隆体。
	 * 返回扣减后的伤害值；没有克隆体或未点天赋时原样返回。
	 * +3 的跨层跟随由 CloneTracker + GameScene 新楼层入口实现。
	 */
	public static int transferDamage( Hero hero, int dmg ) {
		int level = hero.pointsInTalent( Talent.EN_CLONE_TRANSFER );
		if (level <= 0 || dmg <= 0) {
			return dmg;
		}
		EngineerClone clone = null;
		for (Char c : Actor.chars()) {
			if (c instanceof EngineerClone && c.isAlive() && c.alignment == Char.Alignment.ALLY) {
				clone = (EngineerClone) c;
				break;
			}
		}
		if (clone == null) {
			return dmg;
		}
		float ratio = level >= 4 ? 0.25f : level >= 2 ? 0.20f : 0.15f;
		int moved = Math.round( dmg * ratio );
		if (moved <= 0) {
			return dmg;
		}
		clone.damage( moved, hero );
		return dmg - moved;
	}

	// ==================== T4「转移」+3：跨层跟随 ====================

	/** 克隆体存续追踪：+3 起跨层携带最近一次克隆体状态。 */
	public static class CloneTracker extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff {
		{
			revivePersists = true;
			type = buffType.NEUTRAL;
		}

		public boolean active = false;
		/** 克隆体最近一次存档数据；换层时据此重建。 */
		public com.watabou.utils.Bundle data = null;

		@Override
		public boolean act() {
			if (!active || data == null) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		private static final String ACTIVE = "active";
		private static final String DATA = "data";

		@Override
		public void storeInBundle(com.watabou.utils.Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ACTIVE, active);
			if (data != null) bundle.put(DATA, data);
		}

		@Override
		public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
			super.restoreFromBundle(bundle);
			active = bundle.getBoolean(ACTIVE);
			data = bundle.contains(DATA) ? bundle.getBundle(DATA) : null;
		}
	}

	/** 克隆体每回合同步自身状态到追踪器（仅转移 +3 及以上需要）。 */
	public static void syncTracker(EngineerClone clone) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.pointsInTalent(Talent.EN_CLONE_TRANSFER) < 3) return;
		CloneTracker t = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
				.affect(hero, CloneTracker.class);
		com.watabou.utils.Bundle b = new com.watabou.utils.Bundle();
		clone.storeInBundle(b);
		t.active = true;
		t.data = b;
	}

	public static void clearTracker() {
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		CloneTracker t = hero.buff(CloneTracker.class);
		if (t != null) {
			t.active = false;
			t.data = null;
			t.detach();
		}
	}

	/** 进入任意楼层：转移 +3 起保证克隆体跟随（本层已有则沿用）。 */
	public static void onFloorEnter(Hero hero) {
		if (hero == null || Dungeon.level == null) return;
		if (hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) return;
		if (hero.pointsInTalent(Talent.EN_CLONE_TRANSFER) < 3) return;

		CloneTracker t = hero.buff(CloneTracker.class);
		if (t == null || !t.active || t.data == null) return;

		for (Char c : Actor.chars()) {
			if (c instanceof EngineerClone) return;
		}

		int pos = -1;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int c = hero.pos + n;
			if (canPlace(c)) {
				pos = c;
				break;
			}
		}
		if (pos < 0) return;

		EngineerClone clone = new EngineerClone();
		clone.restoreFromBundle(t.data);
		clone.pos = pos;
		GameScene.add(clone);
		Dungeon.level.occupyCell(clone);
	}

	@Override
	public int icon() {
		return HeroIcon.COMBO; // 占位：专属图标审核后替换
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EN_CLONE_DELAY, Talent.EN_CLONE_TRANSFER, Talent.EN_CLONE_ETHICS, Talent.HEROIC_ENERGY};
	}
}

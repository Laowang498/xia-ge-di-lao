package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 染煞之血：主动使用（冷却 100 回合）激活 5 回合窗口——期间损失生命转护盾、
 * 脱战时护盾 -2 并等量回血；窗口结束效果终止。持有代价：防御/减伤降低（常驻）。
 * 护盾转化走原始写入通道，不吃任何治疗/护盾增幅（含传奇天赋与词条）。
 */
public class BloodShieldTrinket extends SuperTrinket {

	{
		image = ItemSpriteSheet.BLOOD_SHIELD_TRINKET;
		makeActive();
	}

	private int cooldown = 0;

	public static float conversion(int level) {
		return 0.50f + 0.10f * Math.max(0, level);
	}

	public static float defenseReduction(int level) {
		return 0.20f + 0.05f * Math.max(0, level);
	}

	public static int cooldownTurns() {
		return 100;
	}

	public static int activeTurns() {
		return 5;
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					(int) (conversion(lvl) * 100), (int) (defenseReduction(lvl) * 100),
					(int) (conversion(lvl + 1) * 100), (int) (defenseReduction(lvl + 1) * 100));
		}
		return Messages.get(this, "typical_stats_desc", (int) (conversion(0) * 100), (int) (defenseReduction(0) * 100));
	}

	@Override
	protected void useSuper(Hero hero) {
		if (!isActiveCopy()) return;
		if (hero.buff(BloodShieldActive.class) != null) {
			GLog.w(Messages.get(this, "already"));
			return;
		}
		if (cooldown > 0) {
			GLog.w(Messages.get(this, "cooldown", cooldown));
			return;
		}
		Buff.append(hero, BloodShieldActive.class, activeTurns());
		cooldown = cooldownTurns();
		GLog.p(Messages.get(this, "used", activeTurns()));
		hero.spendAndNext(1f);
	}

	/** 受伤转护盾：仅激活窗口内生效；原始写入，不吃任何增幅。 */
	public static void onDamage(Hero hero, int lost) {
		if (hero == null || lost <= 0) return;
		if (hero.buff(BloodShieldActive.class) == null) return;
		BloodShieldTrinket t = hero.belongings.getItem(BloodShieldTrinket.class);
		if (t == null || !SuperTrinketSystem.enabled() || !t.isActiveCopy()) return;
		int add = Math.round(lost * conversion(t.buffedLvl()));
		if (add <= 0) return;
		int cap = hero.HT * 2;
		Barrier barrier = Buff.affect(hero, Barrier.class);
		int cur = barrier.shielding();
		if (cur >= cap) return;
		add = Math.min(add, cap - cur);
		barrier.incShieldRaw(add);
		if (hero.sprite != null) {
			hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + add);
		}
	}

	/** 脱战护盾转回血：仅激活窗口内生效。 */
	public static class BloodShieldTracker extends Buff {
		@Override
		public boolean act() {
			BloodShieldTrinket t = Dungeon.hero == null ? null : Dungeon.hero.belongings.getItem(BloodShieldTrinket.class);
			if (t == null || !SuperTrinketSystem.enabled() || !t.isActiveCopy()) {
				detach();
				return true;
			}
			if (Dungeon.hero.buff(BloodShieldActive.class) != null
					&& !StoneDirectionFuncs.inCombat(Dungeon.hero)) {
				Barrier barrier = Dungeon.hero.buff(Barrier.class);
				if (barrier != null && barrier.shielding() > 0) {
					int take = Math.min(2, barrier.shielding());
					barrier.setShield(barrier.shielding() - take);
					Dungeon.hero.heal(take);
					if (Dungeon.hero.sprite != null) {
						Dungeon.hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + take);
					}
				}
			}
			spend(1f);
			return true;
		}
	}

	/** 主动冷却递减（每回合 -1，模式同音响 CooldownTracker）。 */
	public static class CooldownTracker extends Buff {
		@Override
		public boolean act() {
			if (Dungeon.hero == null || !SuperTrinketSystem.enabled()
					|| !SuperTrinketSystem.installed(BloodShieldTrinket.class)) {
				detach();
				return true;
			}
			BloodShieldTrinket t = Dungeon.hero.belongings.getItem(BloodShieldTrinket.class);
			if (t != null && t.cooldown > 0) t.cooldown--;
			spend(1f);
			return true;
		}
	}

	/** 激活窗口（5 回合，到时自动消失）。 */
	public static class BloodShieldActive extends FlavourBuff {
		@Override
		public void detach() {
			if (target instanceof Hero && target.isAlive()) {
				GLog.i(Messages.get(BloodShieldTrinket.class, "expired"));
			}
			super.detach();
		}
	}

	private static final String COOLDOWN = "cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.getInt(COOLDOWN);
		if (cooldown < 0) cooldown = 0;
	}

}

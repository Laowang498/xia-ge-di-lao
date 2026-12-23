/*
 * 虾哥地牢 · 法典：空即是无（空手专属道具，2026-11-20）
 *
 * - 普通背包道具，唯一，不占饰品位；
 * - 仅空手（主手/副手均无武器）可使用；再次使用可关闭；
 * - 激活期间金色高亮；
 * - 主手/副手装备武器时永久销毁；
 * - 丢弃/出售/收纳时失效，拾回后可重新激活；
 * - 每局最多掉落 1 本（掉落入口见 Heap.open）；
 * - 四种“空”判定各获得 1 回合无实体（EtherealForm），每场战斗共享 3 次上限：
 *   攻击被纯闪避 / 敌人坠崖 / 战斗中主动跳过回合 / 饮用浮空药水。
 */
package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CodexCombatTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class EmptinessCodex extends Item {

	public static final String AC_USE = "USE";

	public boolean activated = false;

	{
		image = ItemSpriteSheet.EMPTINESS_CODEX;
		unique = true;
		stackable = false;
		levelKnown = true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_USE.equals(action)) {
			return activated
					? Messages.get(this, "action_deactivate")
					: Messages.get(this, "action_activate");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_USE.equals(action)) return;

		if (!hero.belongings.contains(this)) return;
		if (KarateSpiritTracker.hasWeapon(hero)) {
			GLog.w(Messages.get(this, "need_unarmed"));
			return;
		}

		activated = !activated;
		if (activated) {
			Buff.affect(hero, CodexCombatTracker.class);
			GLog.p(Messages.get(this, "activated"));
		} else {
			GLog.i(Messages.get(this, "deactivated"));
		}
		updateQuickslot();
		hero.spendAndNext(1f);
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, activated ? "status_active" : "status_inactive");
		return info;
	}

	/** 激活时物品图标金色描边 / 信息页标题金色。 */
	@Override
	public ItemSprite.Glowing glowing() {
		return activated ? new ItemSprite.Glowing(0xFFD24A, 1f) : null;
	}

	@Override
	public int infoTitleColor() {
		return activated ? 0xFFD24A : -1;
	}

	@Override
	protected void onDetach() {
		//离开背包：效果自动失效（物品本身保留）
		activated = false;
	}

	/** 主手/副手装备武器时永久销毁法典。 */
	public static void onWeaponEquipped(Hero hero) {
		if (hero == null || hero.belongings == null) return;
		EmptinessCodex codex = hero.belongings.getItem(EmptinessCodex.class);
		if (codex == null) return;
		codex.detachAll(hero.belongings.backpack);
		codex.quantity(0);
		GLog.n(Messages.get(EmptinessCodex.class, "destroyed"));
	}

	/** 每回合兜底：任何路径装上武器后，法典都不会残留。 */
	public static void enforceUnarmed(Hero hero) {
		if (hero == null || hero.belongings == null) return;
		if (KarateSpiritTracker.hasWeapon(hero)) {
			onWeaponEquipped(hero);
		}
	}

	/** 四种“空”判定统一入口。 */
	public static void tryTrigger(Hero hero, String reason) {
		tryTrigger(hero, reason, true);
	}

	private static void tryTrigger(Hero hero, String reason, boolean requireCombat) {
		if (hero == null || hero.belongings == null || !hero.isAlive()) return;
		EmptinessCodex codex = hero.belongings.getItem(EmptinessCodex.class);
		if (codex == null || !codex.activated) return;
		if (KarateSpiritTracker.hasWeapon(hero)) return;
		if (requireCombat && !LegendTalentFuncs.inCombat(hero)) return;

		CodexCombatTracker tracker = Buff.affect(hero, CodexCombatTracker.class);
		if (tracker.triggersThisBattle >= 3) return;

		tracker.triggersThisBattle++;
		Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm.class, 1f);
		GLog.p(Messages.get(EmptinessCodex.class, "trigger", reason));
		if (hero.sprite != null) {
			CellEmitter.get(hero.pos).burst(Speck.factory(Speck.BLUE_LIGHT), 5);
			new Flare(6, 18).color(0xB9A8FF, true).show(hero.sprite, 0.2f);
		}
	}

	/** 英雄攻击被纯闪避（DODGE，不含格挡/招架/滑溜）。 */
	public static void onEnemyDodged(Char enemy) {
		tryTrigger(Dungeon.hero, Messages.get(EmptinessCodex.class, "reason_dodged"));
	}

	/** 敌人坠崖。坠崖往往发生在最后一名敌人死亡后，此时 inCombat 已为 false，故不做战斗门槛。 */
	public static void onEnemyFell(Char enemy) {
		if (enemy != null && enemy.alignment == Char.Alignment.ENEMY) {
			tryTrigger(Dungeon.hero, Messages.get(EmptinessCodex.class, "reason_chasm"), false);
		}
	}

	/** 战斗中主动跳过回合。 */
	public static void onHeroWait(Hero hero) {
		tryTrigger(hero, Messages.get(EmptinessCodex.class, "reason_wait"));
	}

	/** 饮用浮空药水。 */
	public static void onLevitationPotion(Hero hero) {
		tryTrigger(hero, Messages.get(EmptinessCodex.class, "reason_levitation"));
	}

	private static final String ACTIVATED = "codex_activated";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ACTIVATED, activated);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		activated = bundle.contains(ACTIVATED) && bundle.getBoolean(ACTIVATED);
	}
}

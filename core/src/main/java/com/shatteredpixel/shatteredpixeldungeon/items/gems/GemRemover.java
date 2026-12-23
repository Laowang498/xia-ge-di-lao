package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class GemRemover extends Item {

	public static final String AC_USE = "USE";

	{
		image = ItemSpriteSheet.GEM_REMOVER;
		stackable = true;
		bones = false;
		defaultAction = AC_USE;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 40 * quantity;
	}

	@Override
	public String name() {
		return Gem.msg("remover_name", "宝石起子");
	}

	@Override
	public String desc() {
		return Gem.msg("remover_desc", "精密的卸嵌工具。可从装备上安全取下一枚非诅咒宝石并放回背包，消耗1个宝石起子。无法撬动被诅咒的宝石。");
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (hero.belongings.backpack.contains(this)) {
			actions.add(AC_USE);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_USE.equals(action)) {
			return Gem.msg("ac_remover_use", "拆卸宝石");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_USE.equals(action)) {
			curUser = hero;
			curItem = this;
			GameScene.selectItem(equipSelector);
		}
	}

	private final WndBag.ItemSelector equipSelector = new WndBag.ItemSelector() {
		@Override
		public String textPrompt() {
			return Gem.msg("remover_prompt", "选择一件镶有非诅咒宝石的装备");
		}

		@Override
		public boolean itemSelectable(Item item) {
			if (!GemSlots.supportsGems(item)) return false;
			GemSlots slots = GemSlots.of(item);
			return slots != null && slots.hasNonCursedGem();
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || !GemSlots.supportsGems(item)) return;
			GemSlots slots = GemSlots.of(item);
			if (slots == null || !slots.hasAnyGem()) return;

			if (!slots.hasNonCursedGem()) {
				GLog.w(Gem.msg("remover_only_cursed", "该装备上仅镶嵌着被诅咒的宝石，无法取下！"));
				return;
			}
			openGemChoiceWindow(curUser, item, slots);
		}
	};

	private void openGemChoiceWindow(final Hero hero, final Item equip, final GemSlots slots) {
		ArrayList<String> labels = new ArrayList<>();
		final ArrayList<Integer> indices = new ArrayList<>();

		for (int i = 0; i < slots.gems.size(); i++) {
			Gem g = slots.gems.get(i);
			if (g == null) continue;
			String gemName = g.isKnown() ? g.name() : Gem.msg("slot_unknown_short", "未知宝石");
			String lvText = (g.isKnown() && g.levelKnown && g.level() > 0) ? " +" + g.level() : "";
			if (g.cursed && g.cursedKnown) {
				labels.add("[#" + (i + 1) + "] " + gemName + lvText + " " + Gem.msg("slot_cursed_tag", "[诅咒]"));
			} else {
				labels.add("[#" + (i + 1) + "] " + gemName + lvText);
			}
			indices.add(i);
		}

		String[] options = labels.toArray(new String[0]);
		GameScene.show(new WndOptions(
				new ItemSprite(equip),
				Gem.msg("remover_title", "选择要取下的宝石"),
				Gem.msg("remover_body", "请选择要从 %s 上卸下的宝石（诅咒宝石不可取下）：", equip.name()),
				options
		) {
			@Override
			protected void onSelect(int optionIndex) {
				if (optionIndex < 0 || optionIndex >= indices.size()) return;
				int slotIndex = indices.get(optionIndex);
				if (slotIndex < 0 || slotIndex >= slots.gems.size()) return;
				Gem target = slots.gems.get(slotIndex);
				if (target == null) return;
				if (target.cursed) {
					GLog.w(Gem.msg("remover_refuse_cursed", "这枚宝石已被诅咒，宝石起子无法将其撬下！"));
					return;
				}
				removeGemWithTool(hero, slots, slotIndex);
			}
		});
	}

	private void removeGemWithTool(Hero hero, GemSlots slots, int slotIndex) {
		if (hero == null || quantity <= 0) return;
		Gem removed = slots.removeAt(slotIndex);
		if (removed == null) return;

		detach(hero.belongings.backpack);
		if (!removed.collect(hero.belongings.backpack)) {
			if (Dungeon.level != null) {
				Dungeon.level.drop(removed, hero.pos);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p(Gem.msg("remover_success", "已成功取下 %s。", removed.name()));
		hero.updateHT(false);
		GemEffects.ensureTrackers(hero);
		hero.spendAndNext(1f);
		Item.updateQuickslot();
	}
}

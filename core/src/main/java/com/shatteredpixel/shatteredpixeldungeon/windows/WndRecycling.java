package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.items.recycling.EquipmentRecycling;
import com.shatteredpixel.shatteredpixeldungeon.items.recycling.RecyclingMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.RecyclingStationTile;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Reflection;

import java.io.IOException;

public class WndRecycling extends Window {

	private static final int WIDTH = 140;
	private static final int HEIGHT = 158;
	private static final int OFFSET_X = (WIDTH - 124) / 2;
	private static final int SLOT = 22;
	private static final int CENTER_X = 62 + OFFSET_X;
	private static final int CENTER_Y = 80;
	private static final int TOP_Y = 49;
	private static final float FLOW_DURATION = 0.9f;
	private static final float RESULT_DURATION = 0.55f;
	private static final String TEXTURE = "interfaces/recycling_window.png";

	private enum Page {
		RECYCLE,
		FUSION,
		SOCKET,
		GEM_UPGRADE,
		GEM_RECYCLE
	}

	private final Hero hero;
	private final Level level;
	private final int station;
	private final StyledButton recycleTab;
	private final StyledButton fusionTab;
	private final StyledButton socketTab;
	private final StyledButton gemUpgradeTab;
	private final StyledButton gemRecycleTab;
	private final StyledButton modeButton;
	private final StyledButton tierButton;
	private final StyledButton action;
	private final RenderedTextBlock status;
	private final RenderedTextBlock[] captions = new RenderedTextBlock[4];
	private final Slot center;
	private final Slot top;
	private final Slot left;
	private final Slot right;
	private final Arrow[] arrows = new Arrow[3];

	private Page page = Page.RECYCLE;
	private boolean upgrade;
	private int tier = 1;
	private Item selected;
	private Gem selectedGem;
	private Item[] recycled;
	private Item result;
	private String notice;
	private boolean running;
	private boolean willSucceed;
	private boolean resultSuccess;
	private long revision;
	private float elapsed;

	public WndRecycling(Hero hero, Level level, int station) {
		super(WIDTH, HEIGHT);
		this.hero = hero;
		this.level = level;
		this.station = station;

		Image panel = new Image(TEXTURE, 0, 0, 116, 116);
		panel.x = 4 + OFFSET_X;
		panel.y = 30;
		add(panel);

		for (int i = 0; i < arrows.length; i++) arrows[i] = new Arrow();
		center = new Slot(() -> {
			switch (page) {
				case FUSION:
					showItem(result);
					break;
				case SOCKET:
					chooseSocketEquip();
					break;
				case GEM_UPGRADE:
					chooseGemForUpgrade();
					break;
				case GEM_RECYCLE:
					chooseGemForRecycle();
					break;
				default:
					chooseWeaponOrArmor();
					break;
			}
		});
		top = new Slot(() -> showItem(topItem()));
		left = new Slot(() -> {
			if (page == Page.FUSION && upgrade) chooseWeaponOrArmor();
			else if (page == Page.SOCKET) chooseGemForSocket();
			else if (page == Page.RECYCLE && recycled != null) showItem(recycled[0]);
			else if (page == Page.GEM_RECYCLE && selectedGem != null) showItem(gemRefundPreview(0));
		});
		right = new Slot(() -> {
			if (page == Page.RECYCLE && recycled != null) showItem(recycled[2]);
			else if (page == Page.GEM_RECYCLE && selectedGem != null) showItem(gemRefundPreview(2));
		});

		recycleTab = button(msg("recycle"), 1, 0, 26, 16, () -> changePage(Page.RECYCLE));
		fusionTab = button(msg("fusion"), 29, 0, 26, 16, () -> changePage(Page.FUSION));
		socketTab = button(Gem.msg("tab_socket", "嵌入"), 57, 0, 26, 16, () -> changePage(Page.SOCKET));
		gemUpgradeTab = button(Gem.msg("tab_upgrade", "升级"), 85, 0, 26, 16, () -> changePage(Page.GEM_UPGRADE));
		gemRecycleTab = button(Gem.msg("tab_recycle", "拆宝"), 113, 0, 26, 16, () -> changePage(Page.GEM_RECYCLE));
		modeButton = button("", OFFSET_X, 17, 61, 14, () -> {
			upgrade = !upgrade;
			resetSelection();
			refresh();
		});
		tierButton = button("", OFFSET_X + 63, 17, 61, 14, this::chooseTier);
		action = button("", OFFSET_X + 26, 118, 72, 16, this::perform);
		status = PixelScene.renderTextBlock(6);
		status.maxWidth(WIDTH);
		add(status);
		for (int i = 0; i < captions.length; i++) {
			captions[i] = PixelScene.renderTextBlock(6);
			captions[i].hardlight(i == 0 ? 0xFFCC70 : 0xFFE0A4);
			add(captions[i]);
		}
		refresh();
	}

	private StyledButton button(String text, int x, int y, int width, int height, Runnable click) {
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON, text, 6) {
			{
				bg.tint(0xA76735, 0.52f);
			}

			@Override
			public void enable(boolean value) {
				super.enable(value);
				if (y == 0) {
					bg.tint(value ? 0x514650 : 0xD48938, 0.68f);
					text.alpha(1f);
				}
			}

			@Override
			protected void onClick() { click.run(); }

			@Override
			protected void onPointerUp() { if (y == 0) enable(active); else bg.tint(0xA76735, 0.52f); }
		};
		button.setRect(x, y, width, height);
		add(button);
		return button;
	}

	private String msg(String key, Object... args) {
		return Messages.get(WndRecycling.class, key, args);
	}

	private boolean usable() {
		return parent != null && Dungeon.hero == hero && Dungeon.level == level && hero.isAlive()
				&& hero.ready && level.distance(station, hero.pos) <= 1
				&& RecyclingStationTile.at(level, station) && !RecyclingStationTile.isCursed(level, station);
	}

	private void showItem(Item item) {
		if (!running && item != null) GameScene.show(new WndInfoItem(item));
	}

	private void chooseWeaponOrArmor() {
		if (running || !usable()) return;
		final boolean selectingUpgrade = page == Page.FUSION;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() { return msg(selectingUpgrade ? "choose_weapon" : "choose_equipment"); }

			@Override
			public boolean itemSelectable(Item item) {
				return selectingUpgrade ? EquipmentRecycling.canUpgrade(hero, item) : EquipmentRecycling.canRecycle(hero, item);
			}

			@Override
			public void onSelect(Item item) {
				if (item == null || !usable() || !itemSelectable(item)) return;
				resetSelection();
				selected = item;
				refresh();
			}
		});
	}

	private void chooseSocketEquip() {
		if (running || !usable()) return;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Gem.msg("socket_choose_equip", "选择一件拥有空宝石槽的装备");
			}

			@Override
			public boolean itemSelectable(Item item) {
				if (!GemSlots.supportsGems(item)) return false;
				GemSlots slots = GemSlots.of(item);
				return slots != null && slots.canSocket();
			}

			@Override
			public void onSelect(Item item) {
				if (item == null || !usable() || !itemSelectable(item)) return;
				selected = item;
				notice = null;
				refresh();
			}
		});
	}

	private void chooseGemForSocket() {
		if (running || !usable()) return;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Gem.msg("socket_choose_gem", "选择一枚要嵌入的宝石（允许未鉴定）");
			}

			@Override
			public boolean itemSelectable(Item item) {
				return item instanceof Gem && hero.belongings.backpack.contains(item);
			}

			@Override
			public void onSelect(Item item) {
				if (!(item instanceof Gem) || !usable() || !itemSelectable(item)) return;
				selectedGem = (Gem) item;
				notice = null;
				refresh();
			}
		});
	}

	private void chooseGemForUpgrade() {
		if (running || !usable()) return;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Gem.msg("gem_upgrade_choose", "选择一枚可升级的宝石");
			}

			@Override
			public boolean itemSelectable(Item item) {
				return item instanceof Gem
						&& hero.belongings.backpack.contains(item)
						&& ((Gem) item).canUpgradeAtStation();
			}

			@Override
			public void onSelect(Item item) {
				if (!(item instanceof Gem) || !usable() || !itemSelectable(item)) return;
				selectedGem = (Gem) item;
				notice = null;
				refresh();
			}
		});
	}

	private void chooseGemForRecycle() {
		if (running || !usable()) return;
		GameScene.selectItem(new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Gem.msg("gem_recycle_choose", "选择一枚已升级的宝石进行拆解");
			}

			@Override
			public boolean itemSelectable(Item item) {
				return item instanceof Gem
						&& hero.belongings.backpack.contains(item)
						&& item.level() > 0;
			}

			@Override
			public void onSelect(Item item) {
				if (!(item instanceof Gem) || !usable() || !itemSelectable(item)) return;
				selectedGem = (Gem) item;
				notice = null;
				refresh();
			}
		});
	}

	private void chooseTier() {
		GameScene.show(new WndOptions(msg("craft"), "",
				msg("tier", 1), msg("tier", 2), msg("tier", 3), msg("tier", 4), msg("tier", 5)) {
			@Override
			protected void onSelect(int index) {
				resetSelection();
				tier = index + 1;
				refresh();
			}
		});
	}

	private void changePage(Page next) {
		page = next;
		resetSelection();
		refresh();
	}

	private void resetSelection() {
		running = false;
		elapsed = 0;
		selected = null;
		selectedGem = null;
		recycled = null;
		result = null;
		notice = null;
	}

	private Item gemRefundPreview(int idx) {
		if (selectedGem == null || selectedGem.level() <= 0) return null;
		int[] refund = selectedGem.recycleRefundCounts();
		if (idx < 0 || idx >= refund.length || refund[idx] <= 0) return null;
		if (idx == 0) return new RecyclingMaterial.LowEssence().quantity(refund[0]);
		if (idx == 1) return new RecyclingMaterial.MidEssence().quantity(refund[1]);
		return new RecyclingMaterial.HighEssence().quantity(refund[2]);
	}

	private int activeTier() {
		return upgrade ? EquipmentRecycling.tier(selected) : tier;
	}

	private RecyclingMaterial inputMaterial() {
		int activeTier = activeTier();
		if (activeTier <= 0) return null;
		RecyclingMaterial material = RecyclingMaterial.forTier(activeTier, upgrade);
		material.quantity(EquipmentRecycling.cost(activeTier, upgrade));
		return material;
	}

	private Item topItem() {
		if (page == Page.FUSION) {
			RecyclingMaterial material = inputMaterial();
			if (material == null) return null;
			int held = EquipmentRecycling.materialCount(hero.belongings.backpack, material.getClass());
			//顶部输入格展示实际持有量；融合后立即反映被消耗后的剩余（没有则清空），避免仍显示配方所需数量
			return held <= 0 ? null : material.quantity(held);
		}
		if (page == Page.GEM_UPGRADE) {
			if (selectedGem == null || !selectedGem.canUpgradeAtStation()) return null;
			Class<? extends RecyclingMaterial> ess = selectedGem.nextUpgradeEssence();
			if (ess == null) return null;
			int held = EquipmentRecycling.materialCount(hero.belongings.backpack, ess);
			if (held <= 0) return null;
			RecyclingMaterial mat = Reflection.newInstance(ess);
			return mat != null ? mat.quantity(held) : null;
		}
		if (page == Page.GEM_RECYCLE) {
			return gemRefundPreview(1);
		}
		if (page == Page.SOCKET) {
			return null;
		}
		if (recycled != null) return recycled[1];
		if (selected == null || !selected.isIdentified()) return null;
		int quantity = EquipmentRecycling.essenceYield(selected.trueLevel());
		return quantity == 0 ? null : RecyclingMaterial.forTier(EquipmentRecycling.tier(selected), true).quantity(quantity);
	}

	private void caption(int index, String label, int x) {
		RenderedTextBlock block = captions[index];
		block.visible = true;
		block.text(label);
		block.setPos(Math.round(x - block.width() / 2f), index == 0 ? 20 : 91);
	}

	private void refresh() {
		for (RenderedTextBlock block : captions) block.visible = false;
		for (Arrow arrow : arrows) arrow.hide();
		boolean isFusion = page == Page.FUSION;
		recycleTab.enable(page != Page.RECYCLE);
		fusionTab.enable(page != Page.FUSION);
		socketTab.enable(page != Page.SOCKET);
		gemUpgradeTab.enable(page != Page.GEM_UPGRADE);
		gemRecycleTab.enable(page != Page.GEM_RECYCLE);
		modeButton.visible = modeButton.active = isFusion && !running;
		tierButton.visible = tierButton.active = isFusion && !upgrade && !running;
		modeButton.text(msg(upgrade ? "upgrade" : "craft"));
		tierButton.text(msg("tier", tier));
		top.place(CENTER_X, TOP_Y, topItem(), !running);
		String details = notice;

		if (page == Page.FUSION) {
			action.text(msg("fusion"));
			center.place(CENTER_X, CENTER_Y, result, !running && result != null);
			left.place(OFFSET_X + 30, 104, upgrade ? selected : null, upgrade && !running);
			right.place(OFFSET_X + 94, 104, null, false);
			arrows[0].place(top, center, topItem() != null);
			arrows[1].place(left, center, upgrade && selected != null);
			arrows[2].place(right, center, false);
			RecyclingMaterial material = inputMaterial();
			int count = material == null ? 0
					: EquipmentRecycling.materialCount(hero.belongings.backpack, material.getClass());
			action.enable(!running && material != null && count >= material.quantity());
			if (details == null) {
				if (running) details = msg("fusing");
				else if (material == null) details = msg("choose_weapon");
				else if (upgrade) details = msg("upgrade_cost", count, material.quantity(),
						EquipmentRecycling.successChance(selected.trueLevel()));
				else details = msg("craft_cost", material.name(), count, material.quantity());
			}
		} else if (page == Page.SOCKET) {
			GemSlots slots = (selected != null && GemSlots.supportsGems(selected)) ? GemSlots.of(selected) : null;
			boolean validEquip = slots != null && slots.canSocket();
			boolean validGem = selectedGem != null && hero.belongings.backpack.contains(selectedGem);
			top.hideSlot();
			right.hideSlot();
			left.place(54, 76, selectedGem, !running);
			center.place(86, 76, selected, !running);
			String title = Gem.msg("station_socket", "嵌入宝石");
			action.text(title);
			caption(0, slots == null ? title : title + " · " + Gem.msg("station_empty", "空槽 %d/%d", slots.emptyCount(), slots.capacity), CENTER_X);
			caption(1, Gem.msg("station_gem", "宝石"), 54);
			caption(2, Gem.msg("station_equip", "装备"), 86);
			action.enable(!running && validEquip && validGem);
			if (details == null) {
				if (!validEquip) details = Gem.msg("socket_hint_equip", "点击右侧选择有空槽的装备");
				else if (!validGem) details = Gem.msg("socket_hint_gem", "点击左侧选择背包宝石");
				else details = Gem.msg("socket_ready", "嵌入 %s -> %s", selectedGem.name(), selected.name());
			}
		} else if (page == Page.GEM_UPGRADE) {
			boolean validGem = selectedGem != null && hero.belongings.backpack.contains(selectedGem)
					&& selectedGem.canUpgradeAtStation();
			Class<? extends RecyclingMaterial> ess = validGem ? selectedGem.nextUpgradeEssence() : null;
			int held = ess != null ? EquipmentRecycling.materialCount(hero.belongings.backpack, ess) : 0;
			int cost = Gem.UPGRADE_ESSENCE_COST;
			left.hideSlot();
			right.hideSlot();
			center.place(39, 76, selectedGem, !running);
			top.place(101, 76, topItem(), false);
			String title = Gem.msg("station_upgrade", "升级宝石");
			action.text(title);
			caption(0, validGem ? title + " · +" + selectedGem.level() + " → +" + (selectedGem.level()+1) : title, CENTER_X);
			caption(1, Gem.msg("station_gem", "宝石"), 39);
			caption(2, Gem.msg("station_essence", "精粹"), 101);
			action.enable(!running && validGem && held >= cost);
			if (details == null) {
				if (!validGem) details = Gem.msg("gem_upgrade_hint", "点击左侧选择可升级宝石");
				else {
					RecyclingMaterial mat = ess != null ? Reflection.newInstance(ess) : null;
					String matName = mat != null ? mat.name() : "精华";
					details = Gem.msg("gem_upgrade_cost", "需 %s %d/%d", matName, held, cost);
				}
			}
		} else if (page == Page.GEM_RECYCLE) {
			boolean validGem = selectedGem != null && hero.belongings.backpack.contains(selectedGem)
					&& selectedGem.level() > 0;
			Item r0 = validGem ? gemRefundPreview(0) : null;
			Item r1 = validGem ? gemRefundPreview(1) : null;
			Item r2 = validGem ? gemRefundPreview(2) : null;
			center.place(CENTER_X, 49, selectedGem, !running);
			left.place(34, 76, r0, r0 != null);
			top.place(CENTER_X, 76, r1, r1 != null);
			right.place(106, 76, r2, r2 != null);
			action.text(Gem.msg("station_recycle", "拆解宝石"));
			caption(0, Gem.msg("station_preview", "拆解预览 · 返还50%"), CENTER_X);
			caption(1, Gem.msg("station_low", "低级"), 34);
			caption(2, Gem.msg("station_mid", "中级"), CENTER_X);
			caption(3, Gem.msg("station_high", "高级"), 106);
			action.enable(!running && validGem);
			if (details == null) {
				if (!validGem) details = Gem.msg("gem_recycle_hint", "点击上方选择已升级宝石");
				else {
					int[] counts = selectedGem.recycleRefundCounts();
					details = Gem.msg("station_counts", "返还精华 %d / %d / %d", counts[0], counts[1], counts[2]);
				}
			}
		} else {
			action.text(msg("recycle"));
			center.place(CENTER_X, CENTER_Y, selected, true);
			int sourceTier = EquipmentRecycling.tier(selected);
			boolean identified = selected != null && selected.isIdentified();
			Item base = sourceTier == 0 ? null : RecyclingMaterial.forTier(sourceTier, false);
			Item enchant = identified && EquipmentRecycling.yieldsEnchantEssence(selected)
					? new RecyclingMaterial.EnchantEssence() : null;
			left.place(OFFSET_X + 22, CENTER_Y, recycled == null ? base : recycled[0], recycled != null);
			right.place(OFFSET_X + 102, CENTER_Y, recycled == null ? enchant : recycled[2], recycled != null);
			arrows[0].place(center, top, topItem() != null);
			arrows[1].place(center, left, base != null || recycled != null);
			arrows[2].place(center, right, recycled == null ? enchant != null : recycled[2] != null);
			action.enable(selected != null);
			if (details == null) {
				if (sourceTier == 0) details = msg("choose_equipment");
				else if (!identified) details = msg("unidentified_range",
						EquipmentRecycling.materialMin(sourceTier), EquipmentRecycling.materialMax(sourceTier));
				else details = msg(enchant == null ? "material_range" : "enchant_range",
						EquipmentRecycling.materialMin(sourceTier), EquipmentRecycling.materialMax(sourceTier));
			}
		}
		status.text(details);
		status.setPos(Math.round((WIDTH - status.width()) / 2f), 135);
		updateAnimation();
	}

	private void perform() {
		if (!usable() || running) return;
		long currentRevision = EquipmentRecycling.focusRevision();
		if (!EquipmentRecycling.canSettle(currentRevision)) return;
		if (page == Page.SOCKET) {
			if (selected == null || selectedGem == null || !GemSlots.supportsGems(selected)) return;
			GemSlots slots = GemSlots.of(selected);
			if (slots == null || !slots.canSocket() || !hero.belongings.backpack.contains(selectedGem)) return;
			if (!hero.belongings.contains(selected) || selectedGem.detach(hero.belongings.backpack) != selectedGem) return;
			if (slots.socket(selectedGem)) {
				Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
				notice = Gem.msg("socket_success", "已成功嵌入 %s", selectedGem.name());
				selectedGem = null;
				hero.updateHT(false);
				com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.ensureTrackers(hero);
				Item.updateQuickslot();
				saveSettlement();
			} else {
				selectedGem.collect(hero.belongings.backpack);
				notice = msg("invalid");
			}
			refresh();
			return;
		}
		if (page == Page.GEM_UPGRADE) {
			if (selectedGem == null || !hero.belongings.backpack.contains(selectedGem)) return;
			if (selectedGem.upgradeWithEssence(hero)) {
				Sample.INSTANCE.play(Assets.Sounds.EVOKE);
				notice = Gem.msg("gem_upgrade_success", "升级成功：+%d", selectedGem.level());
				if (!selectedGem.canUpgradeAtStation()) {
					selectedGem = null;
				}
				hero.updateHT(false);
				com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.ensureTrackers(hero);
				saveSettlement();
			} else {
				notice = Gem.msg("gem_upgrade_fail", "精华不足或无法升级");
			}
			refresh();
			return;
		}
		if (page == Page.GEM_RECYCLE) {
			if (selectedGem == null || !hero.belongings.backpack.contains(selectedGem) || selectedGem.level() <= 0) return;
			Item[] refunded = selectedGem.recycleAtStation(hero);
			if (refunded != null) {
				Sample.INSTANCE.play(Assets.Sounds.SHATTER);
				notice = Gem.msg("gem_recycle_success", "已拆解并返还精华");
				selectedGem = null;
				hero.updateHT(false);
				com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.ensureTrackers(hero);
				saveSettlement();
			} else {
				notice = msg("invalid");
			}
			refresh();
			return;
		}
		if (page == Page.RECYCLE) {
			EquipmentRecycling.RecycleOutcome outcome;
			synchronized (EquipmentRecycling.class) {
				if (!EquipmentRecycling.canSettle(currentRevision)) return;
				outcome = EquipmentRecycling.recycleAtStation(hero, level, station, selected);
			}
			selected = null;
			if (!outcome.valid) {
				recycled = null;
				notice = msg("invalid");
				refresh();
				return;
			}
			if (outcome.cursed) {
				recycled = null;
				saveSettlement();
				GLog.n(Messages.get(RecyclingStationTile.class, "cursed_triggered"));
				hide();
				return;
			}
			recycled = outcome.products;
			saveSettlement();
			notice = msg("recycled");
			refresh();
			return;
		}

		RecyclingMaterial material = inputMaterial();
		if (material == null || EquipmentRecycling.materialCount(hero.belongings.backpack, material.getClass())
				< material.quantity() || (upgrade && !EquipmentRecycling.canUpgrade(hero, selected))) return;
		try {
			willSucceed = !upgrade || EquipmentRecycling.prepareUpgrade((MeleeWeapon) selected);
		} catch (IOException error) {
			ShatteredPixelDungeon.reportException(error);
			notice = msg("save_failed");
			refresh();
			return;
		}
		running = true;
		revision = currentRevision;
		elapsed = 0;
		result = null;
		notice = null;
		refresh();
	}

	@Override
	public void update() {
		if (running && (!EquipmentRecycling.canSettle(revision) || !usable())) cancelFusion();
		super.update();
		if (!running) return;
		elapsed += Game.elapsed;
		if (elapsed >= FLOW_DURATION + RESULT_DURATION) settle();
		else updateAnimation();
	}

	private void cancelFusion() {
		resetSelection();
		notice = msg("cancelled");
		refresh();
	}

	private void settle() {
		synchronized (EquipmentRecycling.class) {
			if (!EquipmentRecycling.canSettle(revision) || !usable()) {
				cancelFusion();
				return;
			}
			running = false;
			if (upgrade) {
				MeleeWeapon weapon = (MeleeWeapon) selected;
				if (EquipmentRecycling.upgrade(hero, weapon)) result = weapon;
			} else {
				result = EquipmentRecycling.craft(hero, tier);
			}
		}
		resultSuccess = willSucceed && result != null;
		notice = msg(result == null ? "invalid" : resultSuccess ? "success" : "failure");
		if (result != null) saveSettlement();
		refresh();
	}

	private void saveSettlement() {
		try {
			Dungeon.saveRecyclingAttempt();
		} catch (IOException error) {
			ShatteredPixelDungeon.reportException(error);
		}
	}

	private void updateAnimation() {
		float flow = running ? Math.min(1, elapsed / FLOW_DURATION) : 0;
		for (Arrow arrow : arrows) arrow.fill(flow);
		float color = running ? Math.max(0, (elapsed - FLOW_DURATION) / RESULT_DURATION) : result == null ? 0 : 1;
		center.glow(running ? willSucceed : resultSuccess, color);
	}

	@Override
	public void destroy() {
		running = false;
		super.destroy();
	}

	private class Slot extends ItemSlot {
		private final ColorBlock rim;
		private final ColorBlock inset;
		private final ColorBlock outcome;
		private final Runnable click;

		Slot(Runnable click) {
			this.click = click;
			rim = new ColorBlock(SLOT, SLOT, 0xFF95633A);
			outcome = new ColorBlock(SLOT, SLOT, 0xFFFFFFFF);
			inset = new ColorBlock(SLOT - 2, SLOT - 2, 0xFF201A19);
			WndRecycling.this.add(rim);
			WndRecycling.this.add(outcome);
			WndRecycling.this.add(inset);
			WndRecycling.this.add(this);
		}

		void hideSlot() {
			active = visible = rim.visible = inset.visible = outcome.visible = false;
		}

		void place(int x, int y, Item item, boolean clickable) {
			visible = rim.visible = inset.visible = true;
			rim.color(page == Page.FUSION || page == Page.RECYCLE ? 0x95633A : 0xDAA54B);
			rim.x = outcome.x = x - SLOT / 2f;
			rim.y = outcome.y = y - SLOT / 2f;
			inset.x = rim.x + 1;
			inset.y = rim.y + 1;
			setRect(rim.x, rim.y, SLOT, SLOT);
			item(item);
			sprite.visible(item != null);
			enable(item != null || clickable);
			active = clickable;
			glow(false, 0);
		}

		void glow(boolean success, float alpha) {
			outcome.color(success ? 0x9FE84A : 0xFA554D);
			outcome.alpha(alpha);
			outcome.visible = alpha > 0;
		}

		@Override
		protected void onClick() { click.run(); }
	}

	private class Arrow {
		private final Image track = new Image(TEXTURE, 0, 116, 16, 8);
		private final Image light = new Image(TEXTURE, 0, 116, 16, 8);
		private boolean available;

		Arrow() {
			add(track);
			add(light);
			track.color(0x6C513A);
			light.color(0xFFCA44);
		}

		void hide() {
			available = track.visible = light.visible = false;
		}

		void place(Slot from, Slot to, boolean available) {
			track.visible = true;
			this.available = available;
			float dx = to.centerX() - from.centerX();
			float dy = to.centerY() - from.centerY();
			float margin = (SLOT / 2f + 1) / Math.max(Math.abs(dx), Math.abs(dy));
			float length = (float) Math.hypot(dx, dy) * (1 - margin * 2);
			for (Image image : new Image[]{track, light}) {
				image.x = from.centerX() + dx * margin;
				image.y = from.centerY() + dy * margin - 4;
				image.origin.set(0, 4);
				image.angle = (float) Math.toDegrees(Math.atan2(dy, dx));
				image.scale.x = length / 16;
			}
			track.alpha(available ? 1f : 0.55f);
		}

		void fill(float progress) {
			light.visible = available && progress > 0;
			if (light.visible) light.frame(0, 116, Math.max(1, (int) Math.ceil(progress * 16)), 8);
		}
	}
}

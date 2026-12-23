/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨魔锻造师·服务窗（价格以 TrollCraftsman 的常量为准，按楼层分三档）：
 *  1) 1200 金币起：升级一个物品；
 *  2) 2000 金币起：升级一个物品并随机添加 2 个词条；
 *  3) 3000 金币起：融合两枚戒指（不可选已融合戒指）；
 *  4) 100 金币：重掷一个物品的某条词条数值（仅词条挑战模式，可无限使用）。
 * 选项1/2/3 各成交一次后该项变灰（不可再点），锻造师不消失、其余选项照常可用；
 * 选项4（重随词条）不受影响，可无限使用。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.FusionRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class WndTrollCraftsman extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 180;
	private static final int GAP = 2;

	private final TrollCraftsman troll;

	public WndTrollCraftsman( final TrollCraftsman troll ) {
		super();
		this.troll = troll;

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( troll.sprite() );
		titlebar.label( Messages.titleCase( troll.name() ) );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		RenderedTextBlock message = PixelScene.renderTextBlock( Messages.get( this, "prompt" ), 6 );
		message.maxWidth( width );
		message.setPos( 0, titlebar.bottom() + GAP );
		add( message );

		float bodyBottom = message.bottom();

		//折扣卡：在对话正下方追加红色提示
		if (LegendTalentFuncs.hasDiscountCard()) {
			RenderedTextBlock red = PixelScene.renderTextBlock( Messages.get( this, "discount_notice" ), 6 );
			red.hardlight( 0xFF0000 );
			red.maxWidth( width );
			red.setPos( 0, bodyBottom + GAP );
			add( red );
			bodyBottom = red.bottom();
		}

		ArrayList<RedButton> buttons = new ArrayList<>();

		//选项1/2/3 始终显示：已成交过的项变灰且不可再点（锻造师不再消失，其余选项照常可用）。
		{
			RedButton b = new RedButton( Messages.get( this, "option_upgrade", TrollCraftsman.upgradeCost() ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.selectItem( new UpgradeSelector() );
				}
			};
			b.enable( !troll.usedUpgrade && troll.canAfford( TrollCraftsman.upgradeCost() ) );
			buttons.add( b );
		}

		{
			RedButton b = new RedButton( Messages.get( this, "option_affix", TrollCraftsman.upgradeAffixCost(), TrollCraftsman.upgradeAffixCount() ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.selectItem( new UpgradeAffixSelector() );
				}
			};
			b.enable( !troll.usedUpgradeAffix && troll.canAfford( TrollCraftsman.upgradeAffixCost() ) );
			buttons.add( b );
		}

		{
			RedButton b = new RedButton( Messages.get( this, "option_fuse", TrollCraftsman.fuseCost() ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.show( new WndRingFuse( troll, WndTrollCraftsman.this ) );
				}
			};
			b.enable( !troll.usedFuse && troll.canAfford( TrollCraftsman.fuseCost() ) );
			buttons.add( b );
		}

		if (troll.rerollAvailable()) {
			RedButton b = new RedButton( Messages.get( this, "option_reroll", TrollCraftsman.rerollCost() ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.selectItem( new RerollSelector() );
				}
			};
			b.enable( troll.canAfford( TrollCraftsman.rerollCost() ) );
			buttons.add( b );
		}

		//2026-10-25 魅力：整局一次，按魅力掷成功率，免费为一件「可加词条且当前无词条」的物品添加 1 个词条。
		//仅新增选项，不改动上面 1/2/3/4 号选项的任何规则。
		if (CharmInteractions.hasCharm() && !Dungeon.charmTrollAffixUsed) {
			RedButton b = new RedButton( Messages.get( this, "option_charm_affix" ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.selectItem( new CharmAffixSelector() );
				}
			};
			buttons.add( b );
		}

		//免费拆卸宝石（无金币消耗、可重复使用、可拆诅咒宝石）
		{
			RedButton b = new RedButton( Gem.msg( "troll_remove_gem", "免费拆卸宝石" ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.selectItem( new RemoveGemSelector() );
				}
			};
			buttons.add( b );
		}

		float pos = bodyBottom + 3 * GAP;
		for (RedButton b : buttons) {
			b.leftJustify = true;
			b.multiline = true;
			b.setSize( width, b.reqHeight() );
			b.setRect( 0, pos, width, b.reqHeight() );
			b.enable( b.active );
			add( b );
			pos = b.bottom() + GAP;
		}

		resize( width, (int) pos );
	}

	/** 选项1/2/3 完成后：关闭窗口并延迟一帧重开（对应选项变灰，锻造师保留、其余选项照常可用）。 */
	private void reopenAfterUse() {
		hide();
		final TrollCraftsman t = troll;
		//延迟一帧重开：避开背包选择窗在同一帧关闭导致的窗口叠加问题
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndTrollCraftsman( t ) );
			}
		} );
	}

	private static boolean isServable( Item item ) {
		return item != null && item.isIdentified() && !item.cursed && item.isUpgradable();
	}

	/** 是否含至少一条可刷新的词条（负数模式：负面词条不可刷新）。 */
	private static boolean hasRerollableAffix( Item item ) {
		if (item == null || !item.hasAffixes()) return false;
		for (int[] a : item.affixes()) {
			if (a[1] >= 0) return true;
		}
		return false;
	}

	//==================== 选项1：升级 =====================

	private class UpgradeSelector extends WndBag.ItemSelector {
		@Override
		public String textPrompt() {
			return Messages.get( WndTrollCraftsman.class, "prompt_upgrade" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return isServable( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null || !isServable( item )) return;
			if (!troll.canAfford( TrollCraftsman.upgradeCost() )) return;
			troll.spend( TrollCraftsman.upgradeCost() );
			troll.serveUpgrade( item );
			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			GLog.p( Messages.get( WndTrollCraftsman.class, "done_upgrade", item.name() ) );
			reopenAfterUse();
		}
	}

	//==================== 选项2：升级 + 2 词条 =====================

	private class UpgradeAffixSelector extends WndBag.ItemSelector {
		@Override
		public String textPrompt() {
			return Messages.get( WndTrollCraftsman.class, "prompt_affix" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return isServable( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null || !isServable( item )) return;
			if (!troll.canAfford( TrollCraftsman.upgradeAffixCost() )) return;
			troll.spend( TrollCraftsman.upgradeAffixCost() );
			troll.serveUpgradeAffix( item );
			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			GLog.p( Messages.get( WndTrollCraftsman.class, "done_affix", item.name() ) );
			reopenAfterUse();
		}
	}

	//==================== 魅力：无词条物品 +1 词条 =====================

	/**
	 * 魅力选项可选范围（用户口径 2026-10-25）：
	 *  - 当前没有任何词条；
	 *  - 属于「能添加词条」的类型（武器/投掷物/护甲/法杖/神器；poolFor 有池且阶数有效）。
	 * 不限制近战武器，也不改动选项 2/4 的原有加词条规则。
	 */
	private static boolean canCharmAffix( Item item ) {
		if (item == null || item.hasAffixes()) return false;
		if (AffixRoller.poolFor( item ) == null) return false;
		return item instanceof Artifact || AffixRoller.tierOf( item ) > 0;
	}

	private class CharmAffixSelector extends WndBag.ItemSelector {
		@Override
		public String textPrompt() {
			return Messages.get( WndTrollCraftsman.class, "prompt_charm_affix" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return canCharmAffix( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null || !canCharmAffix( item )) return;
			if (Dungeon.charmTrollAffixUsed || !CharmInteractions.hasCharm()) return;
			//整局一次：无论成败都消耗这次机会
			Dungeon.charmTrollAffixUsed = true;

			boolean success = CharmInteractions.rollSuccess();
			if (success) {
				TrollCraftsman.addRandomAffixes( item, 1 );
				Sample.INSTANCE.play( Assets.Sounds.EVOKE );
				GLog.p( Messages.get( WndTrollCraftsman.class, "done_charm_affix", item.name() ) );
			} else {
				GLog.w( Messages.get( WndTrollCraftsman.class, "charm_affix_fail" ) );
			}
			reopenAfterUse();
		}
	}

	//==================== 选项4：刷新词条 =====================

	private class RerollSelector extends WndBag.ItemSelector {
		@Override
		public String textPrompt() {
			return Messages.get( WndTrollCraftsman.class, "prompt_reroll" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return item != null && item.isIdentified() && !item.cursed && hasRerollableAffix( item );
		}

		@Override
		public void onSelect( final Item item ) {
			showRerollPicker( item );
		}
	}

	/**
	 * 刷新词条选择窗：刷新成功后在下一帧重开本窗（显示刷新后的数值），
	 * 保持在词条选择界面、可连续刷新（每次 100 金币），而非刷新后直接退回背包页。
	 */
	private void showRerollPicker( final Item item ) {
		if (item == null || !item.hasAffixes()) return;

		//负数模式：负面词条不可刷新，列表中排除
		final ArrayList<Affix> affixes = new ArrayList<>();
		for (int[] a : item.affixes()) {
			Affix af = Affix.byId( a[0] );
			if (af != null && a[1] >= 0) affixes.add( af );
		}
		if (affixes.isEmpty()) return;

		final String[] labels = new String[affixes.size()];
		for (int i = 0; i < affixes.size(); i++) {
			Affix af = affixes.get( i );
			labels[i] = af.displayName() + " " + af.valueText( item.affixValue( af.id() ) );
		}

		GameScene.show( new WndOptions( troll.sprite(), Messages.titleCase( troll.name() ),
				Messages.get( WndTrollCraftsman.class, "reroll_pick" ), labels ) {
			@Override
			protected void onSelect( int index ) {
				if (index < 0 || index >= affixes.size()) return;
				if (!troll.canAfford( TrollCraftsman.rerollCost() )) return;
				final Affix af = affixes.get( index );
				//先判定成功再扣费：不适用（如少数无法掷词条的类型）不扣钱
				if (!troll.serveReroll( item, af )) return;
				troll.spend( TrollCraftsman.rerollCost() );
				Sample.INSTANCE.play( Assets.Sounds.EVOKE );
				GLog.p( Messages.get( WndTrollCraftsman.class, "done_reroll",
						af.displayName(), af.valueText( item.affixValue( af.id() ) ) ) );
				//保持在词条选择界面：延迟一帧重开本窗，显示刷新后的数值（可继续刷新）
				Game.runOnRenderThread( new Callback() {
					@Override
					public void call() {
						showRerollPicker( item );
					}
				} );
			}
		} );
	}

	//==================== 免费拆卸宝石（含诅咒宝石） =====================

	private class RemoveGemSelector extends WndBag.ItemSelector {
		@Override
		public String textPrompt() {
			return Gem.msg( "troll_remove_prompt", "选择一件镶有宝石的装备" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			if (!GemSlots.supportsGems( item )) return false;
			GemSlots slots = GemSlots.of( item );
			return slots != null && slots.hasAnyGem();
		}

		@Override
		public void onSelect( final Item item ) {
			if (item == null || !GemSlots.supportsGems( item )) return;
			final GemSlots slots = GemSlots.of( item );
			if (slots == null || !slots.hasAnyGem()) return;

			ArrayList<String> labels = new ArrayList<>();
			final ArrayList<Integer> indices = new ArrayList<>();
			for (int i = 0; i < slots.gems.size(); i++) {
				Gem g = slots.gems.get( i );
				if (g == null) continue;
				String gName = g.isKnown() ? g.name() : Gem.msg( "slot_unknown_short", "未知宝石" );
				String lvText = (g.isKnown() && g.levelKnown && g.level() > 0) ? " +" + g.level() : "";
				String curseText = (g.cursed && g.cursedKnown) ? " " + Gem.msg( "slot_cursed_tag", "[诅咒]" ) : "";
				labels.add( "[#" + (i + 1) + "] " + gName + lvText + curseText );
				indices.add( i );
			}

			GameScene.show( new WndOptions(
					new ItemSprite( item ),
					Gem.msg( "troll_remove_title", "免费拆卸宝石" ),
					Gem.msg( "troll_remove_body", "请选择要从 %s 免费拆下的宝石（含诅咒宝石）：", item.name() ),
					labels.toArray( new String[0] )
			) {
				@Override
				protected void onSelect( int optionIndex ) {
					if (optionIndex < 0 || optionIndex >= indices.size()) return;
					int slotIdx = indices.get( optionIndex );
					Gem removed = slots.removeAt( slotIdx );
					if (removed == null) return;
					Hero hero = Dungeon.hero;
					if (!removed.collect( hero.belongings.backpack )) {
						if (Dungeon.level != null) {
							Dungeon.level.drop( removed, hero.pos );
						}
					}
					hero.updateHT(false);
					com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects.ensureTrackers(hero);
					Item.updateQuickslot();
					Sample.INSTANCE.play( Assets.Sounds.UNLOCK );
					GLog.p( Gem.msg( "troll_remove_done", "巨魔锻造师免费帮你拆下了 %s。", removed.name() ) );
					reopenAfterUse();
				}
			} );
		}
	}

	//==================== 选项3：戒指融合 =====================

	public static class WndRingFuse extends Window {

		private static final int WIDTH = 120;
		private static final int BTN_SIZE = 32;
		private static final float GAPf = 2;
		private static final float BTN_GAP = 5;

		private final TrollCraftsman troll;
		private final Window parent;

		private ItemButton btnPressed;
		private final ItemButton btnItem1;
		private final ItemButton btnItem2;
		private final RedButton btnFuse;

		public WndRingFuse( final TrollCraftsman troll, Window parent ) {
			super();
			this.troll = troll;
			this.parent = parent;

			IconTitle titlebar = new IconTitle();
			titlebar.icon( troll.sprite() );
			titlebar.label( Messages.titleCase( troll.name() ) );
			titlebar.setRect( 0, 0, WIDTH, 0 );
			add( titlebar );

			RenderedTextBlock message = PixelScene.renderTextBlock( Messages.get( this, "message" ), 6 );
			message.maxWidth( WIDTH );
			message.setPos( 0, titlebar.bottom() + GAPf );
			add( message );

			btnItem1 = new ItemButton() {
				@Override
				protected void onClick() {
					btnPressed = btnItem1;
					GameScene.selectItem( ringSelector );
				}
			};
			btnItem1.setRect( (WIDTH - BTN_GAP) / 2 - BTN_SIZE, message.top() + message.height() + BTN_GAP, BTN_SIZE, BTN_SIZE );
			add( btnItem1 );

			btnItem2 = new ItemButton() {
				@Override
				protected void onClick() {
					btnPressed = btnItem2;
					GameScene.selectItem( ringSelector );
				}
			};
			btnItem2.setRect( btnItem1.right() + BTN_GAP, btnItem1.top(), BTN_SIZE, BTN_SIZE );
			add( btnItem2 );

			btnFuse = new RedButton( Messages.get( this, "fuse", TrollCraftsman.fuseCost() ) ) {
				@Override
				protected void onClick() {
					doFuse();
				}
			};
			btnFuse.enable( false );
			btnFuse.setRect( 0, btnItem1.bottom() + BTN_GAP, WIDTH, 20 );
			add( btnFuse );

			resize( WIDTH, (int) btnFuse.bottom() );
		}

		private final WndBag.ItemSelector ringSelector = new WndBag.ItemSelector() {
			@Override
			public String textPrompt() {
				return Messages.get( WndRingFuse.class, "prompt" );
			}

			@Override
			public Class<? extends Bag> preferredBag() {
				return Belongings.Backpack.class;
			}

			@Override
			public boolean itemSelectable( Item item ) {
				return item instanceof Ring
						&& !(item instanceof FusionRing)
						&& item.isIdentified() && !item.cursed;
			}

			@Override
			public void onSelect( Item item ) {
				if (item == null || btnPressed == null || btnPressed.parent == null) return;
				btnPressed.item( item );

				Item a = btnItem1.item();
				Item b = btnItem2.item();
				if (a == null || b == null || a == b) {
					btnFuse.enable( false );
				} else {
					btnFuse.enable( troll.canAfford( TrollCraftsman.fuseCost() ) );
				}
			}
		};

		private void doFuse() {
			Item a = btnItem1.item();
			Item b = btnItem2.item();
			if (!(a instanceof Ring) || !(b instanceof Ring) || a == b) return;
			if (!troll.canAfford( TrollCraftsman.fuseCost() )) return;

			Hero hero = Dungeon.hero;
			troll.spend( TrollCraftsman.fuseCost() );

			Ring r1 = (Ring) a;
			Ring r2 = (Ring) b;
			//戒指选择界面会显示装备栏，融合前可能有一枚或两枚正戴着
			boolean wasEquipped = r1.isEquipped( hero ) || r2.isEquipped( hero );

			//脱下并移出原位置（可能在戒指/饰品装备槽）
			if (r1.isEquipped( hero )) ((EquipableItem) r1).doUnequip( hero, false );
			if (r2.isEquipped( hero )) ((EquipableItem) r2).doUnequip( hero, false );
			r1.detachAll( hero.belongings.backpack );
			r2.detachAll( hero.belongings.backpack );

			FusionRing fused = troll.serveFuse( r1, r2 );
			Sample.INSTANCE.play( Assets.Sounds.EVOKE );
			Item.updateQuickslot();

			hide();
			if (parent != null) parent.hide();

			//原戒指戴着时，融合产物自动戴回，否则效果看起来像消失
			if (wasEquipped) {
				fused.doEquip( hero );
			} else if (!fused.collect()) {
				Dungeon.level.drop( fused, hero.pos ).sprite.drop();
			}
			GLog.p( Messages.get( WndRingFuse.class, "done", fused.name() ) );

			//选项3 用后：延迟一帧重开服务窗，该项变灰，锻造师保留
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndTrollCraftsman( troll ) );
				}
			} );
		}
	}
}

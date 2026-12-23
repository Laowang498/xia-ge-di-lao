/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom window. Same layout as WndSadGhost (weapon/armor choice + confirm).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/** 落难村民·奖励窗（与悲伤幽灵同款：武器/护甲二选一+确认，另加固定升级套件选项）。 */
public class WndVillagerReward extends Window {

	private static final int WIDTH		= 120;
	private static final int BTN_SIZE	= 32;
	private static final int BTN_GAP	= 5;
	private static final int GAP		= 2;

	VillagerRefugee villager;

	/** 传奇剑袋：成就「鉴查百剑」解锁后，护送村民奖励 0.5% 概率额外提供（随窗开启时掷定）。 */
	private final boolean offerSwordBag;

	public WndVillagerReward( final VillagerRefugee villager ) {

		super();

		this.villager = villager;

		offerSwordBag = com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isLegendarySwordBagUnlocked()
				&& com.watabou.utils.Random.Float() < 0.005f;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( new ShopkeeperSprite() );
		titlebar.label( Messages.get( this, "title" ) );
		//必须 setRect 触发 layout：否则 titlebar.bottom() 恒为 0，
		//描述文本会被放到 y≈2 压住村民名字（标题与描述重叠）
		titlebar.setRect( 0, 0, WIDTH, 0 );
		add( titlebar );

		//描述：问候 + 武器说明；若所有背包（主背包+收纳袋）中存在可被升级套件升级的物品，
		//追加一段黄色提示（_..._ 为高亮标记，配合 setHightlighting 染成黄色）
		String messageText = Messages.get( VillagerRefugee.class, "quest_thanks" )
				+ "\n\n" + Messages.get( this, "give_item" );
		if ( UpgradeKit.anyUpgradableInBags( Dungeon.hero ) ) {
			messageText += "\n\n_" + Messages.get( this, "hint_upgrade_kit" ) + "_";
		}
		//传奇剑袋：解锁后 0.5% 概率额外提供，描述文本新增黄色字
		if ( offerSwordBag ) {
			messageText += "\n\n_" + Messages.get( this, "swordbag_flavor" ) + "_";
		}

		RenderedTextBlock message = PixelScene.renderTextBlock( messageText, 6 );
		message.setHightlighting( true, 0xFFFF00 );
		message.maxWidth( WIDTH );
		message.setPos( 0, titlebar.bottom() + GAP );
		add( message );

		ItemButton btnWeapon = new ItemButton(){
			@Override
			protected void onClick() {
				GameScene.show( new RewardWindow( item() ) );
			}
		};
		btnWeapon.item( VillagerRefugee.Quest.weapon );
		btnWeapon.setRect( 0, message.top() + message.height() + BTN_GAP, BTN_SIZE, BTN_SIZE );
		add( btnWeapon );

		ItemButton btnArmor = new ItemButton(){
			@Override
			protected void onClick() {
				GameScene.show( new RewardWindow( item() ) );
			}
		};
		btnArmor.item( VillagerRefugee.Quest.armor );
		btnArmor.setRect( btnWeapon.right() + BTN_GAP, btnWeapon.top(), BTN_SIZE, BTN_SIZE );
		add( btnArmor );

		//第三个选项：升级套件 1 个（点击直接领取；原固定 300 金币已替换）
		ItemButton btnKit = new ItemButton(){
			@Override
			protected void onClick() {
				WndVillagerReward.this.selectReward( new UpgradeKit() );
			}
		};
		btnKit.item( new UpgradeKit() );
		btnKit.setRect( btnArmor.right() + BTN_GAP, btnWeapon.top(), BTN_SIZE, BTN_SIZE );
		add( btnKit );

		//传奇剑袋：解锁后 0.5% 概率，额外一行按钮供领取（点击直接领取）
		ItemButton btnBag = null;
		if ( offerSwordBag ) {
			btnBag = new ItemButton(){
				@Override
				protected void onClick() {
					WndVillagerReward.this.selectReward(
							new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag().random() );
				}
			};
			btnBag.item( new com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag() );
			btnBag.setRect( 0, btnWeapon.bottom() + BTN_GAP, BTN_SIZE, BTN_SIZE );
			add( btnBag );
		}

		resize( WIDTH, (int) ( offerSwordBag ? btnBag.bottom() : btnKit.bottom() ) + BTN_GAP );
	}

	private void selectReward( Item reward ) {

		hide();

		if (reward == null) return;

		if (reward instanceof Weapon && VillagerRefugee.Quest.enchant != null){
			((Weapon) reward).enchant( VillagerRefugee.Quest.enchant );
		} else if (reward instanceof Armor && VillagerRefugee.Quest.glyph != null){
			((Armor) reward).inscribe( VillagerRefugee.Quest.glyph );
		}

		reward.identify(false);
		if (reward.doPickUp( Dungeon.hero )) {
			GLog.i( Messages.capitalize( Messages.get( Dungeon.hero, "you_now_have", reward.name() ) ) );
		} else {
			Dungeon.level.drop( reward, villager.pos ).sprite.drop();
		}

		villager.yell( Messages.get( VillagerRefugee.class, "farewell" ) );
		villager.startLeaving();

		//诸葛连弩：村民护送任务奖励额外获得（40%；女猎手 50%）
		float zhugeChance = (Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS)
				? 0.50f : 0.40f;
		if (com.watabou.utils.Random.Float() < zhugeChance){
			Item bonus = new com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow();
			bonus.identify(false);
			if (!bonus.doPickUp( Dungeon.hero )) {
				Dungeon.level.drop( bonus, villager.pos ).sprite.drop();
			}
			GLog.p( Messages.capitalize( Messages.get( Dungeon.hero, "you_now_have", bonus.name() ) ) );
		}
	}

	private class RewardWindow extends WndInfoItem {

		public RewardWindow( Item item ) {
			super(item);

			RedButton btnConfirm = new RedButton(Messages.get(WndVillagerReward.this, "confirm")){
				@Override
				protected void onClick() {
					RewardWindow.this.hide();

					WndVillagerReward.this.selectReward( item );
				}
			};
			btnConfirm.setRect(0, height+2, width/2-1, 16);
			add(btnConfirm);

			RedButton btnCancel = new RedButton(Messages.get(WndVillagerReward.this, "cancel")){
				@Override
				protected void onClick() {
					RewardWindow.this.hide();
				}
			};
			btnCancel.setRect(btnConfirm.right()+2, height+2, btnConfirm.width(), 16);
			add(btnCancel);

			resize(width, (int)btnCancel.bottom());
		}
	}
}

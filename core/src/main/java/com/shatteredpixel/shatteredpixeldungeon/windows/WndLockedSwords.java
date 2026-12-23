/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 成就「鉴查百剑」（Badges.Badge.SWORD_COLLECTOR）的**未解锁剑清单**弹窗。
 * 用户口径（2026-10-19）：点击成就页里该徽章图标弹出本窗，**只列当前尚未收集的剑**，带物品图标。
 * 数据来源：Badges.isSwordCollected（按类简名，与拾取计数 countSwordPickup 同口径）；
 * 本窗只读展示，不实例化入背包（Reflection.newInstance 仅用于取贴图）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantBroadsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SwordOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TransmutationSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class WndLockedSwords extends Window {

	private static final int WIDTH   = 144;
	private static final float GAP    = 2;
	private static final int ROW_H    = 20;
	private static final float ICON_SCALE = 1.25f;

	/**
	 * 目标剑清单的**展示顺序**（按阶数 T1→T5，再排特殊/传说剑）。
	 * 与 {@code Badges.SWORD_COLLECTOR_TARGETS} 是同一批 18 把；进度判定仍走
	 * {@link Badges#isSwordCollected(Class)} 的"类简名"口径，本列表只负责顺序与图标。
	 */
	private static final Class<? extends Item>[] SWORD_ORDER = new Class[]{
			WornShortsword.class, Shortsword.class, Sword.class, Longsword.class, Greatsword.class,   //1~2阶
			Rapier.class, GiantBroadsword.class, MalaySword.class,                                    //3~4阶
			PlainSword.class, FineSteelSword.class, SawtoothBloodSword.class, TenguMagicSword.class,   //新增剑
			WordSword.class, ZeldaSword.class, SwordOfChange.class, TransmutationSword.class,
			HeroHolySword.class, GodKingSword.class };                                                 //特殊/传说

	public WndLockedSwords(){
		super();

		RenderedTextBlock title = PixelScene.renderTextBlock( Messages.get( this, "title",
				Badges.swordsCollectedCount(), Badges.swordsTargetCount() ), 6 );
		title.hardlight( TITLE_COLOR );
		title.setPos( (WIDTH - title.width()) / 2f, 0 );
		PixelScene.align( title );
		add( title );

		float y = title.bottom() + GAP;

		ArrayList<Class<? extends Item>> locked = new ArrayList<>();
		for (Class<? extends Item> cls : SWORD_ORDER){
			if (!Badges.isSwordCollected( cls )) locked.add( cls );
		}

		if (locked.isEmpty()){
			//已集齐：只给一行提示（徽章已解锁、传奇剑袋已发放）
			RenderedTextBlock done = PixelScene.renderTextBlock( Messages.get( this, "empty" ), 6 );
			done.maxWidth( WIDTH - 4 );
			done.align( RenderedTextBlock.CENTER_ALIGN );
			done.hardlight( 0x88FF88 );
			done.setPos( 2, y );
			PixelScene.align( done );
			add( done );
			resize( WIDTH, (int)(done.bottom() + 4) );
		} else {
			ScrollPane pane = new ScrollPane( new Component() );
			add( pane );

			float pos = 0;
			for (Class<? extends Item> cls : locked){
				SwordRow row = new SwordRow( cls );
				row.setRect( 0, pos, WIDTH, ROW_H );
				pane.content().add( row );
				pos = row.bottom();
			}
			pane.content().setSize( WIDTH, (int)pos );

			float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
					: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
			float viewH = Math.min( pos, Math.max( ROW_H * 2, minHeight - y - 8 ) );

			//先确定窗口尺寸（resize 会重定位窗口相机），再设定滚动区，顺序反了列表会整体偏移（同 WndChooseMobForm 口径）
			resize( WIDTH, (int)(y + viewH + GAP) );
			pane.setRect( 0, y, WIDTH, viewH );
		}

		//点窗外/返回键关闭（同 WndBadge 口径）
		PointerArea blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add( blocker );
	}

	/** 单行：物品图标 + 中文名（只读展示，实例仅用于取贴图） */
	private static class SwordRow extends Component {

		private final Image icon;
		private final RenderedTextBlock name;

		SwordRow( Class<? extends Item> cls ){
			Item item = Reflection.newInstance( cls );
			icon = new ItemSprite( item );
			icon.scale.set( ICON_SCALE );
			add( icon );

			name = PixelScene.renderTextBlock( Messages.get( cls, "name" ), 6 );
			add( name );
		}

		@Override
		protected void layout(){
			super.layout();

			icon.x = x + 3;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align( icon );

			name.setPos( icon.x + icon.width() + 4, y + (height - name.height()) / 2f );
			PixelScene.align( name );
		}
	}
}

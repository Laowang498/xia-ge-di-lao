/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;

public class WndJournalItem extends WndTitledMessage {

	/**
	 * 探险者手册「词条详解」6 页最上方统一显示的词条规则提示（2026-11-14 修正位置：
	 * 不再出现在图鉴物品/怪物详情上，仅在手册词条介绍页显示，见 WndDocumentPage.isAffixIntroPage）。
	 */
	public static final String AFFIX_COUNT_WARNING = "只要词条超过5个就有概率出现负词条";

	public WndJournalItem(Image icon, String title, String message ) {
		this( icon, title, message, -1, null );
	}

	/**
	 * 图鉴详情重载：支持标题着色与描述顶部红字（「掉落方式未解锁」提示）。
	 * @param titleColor 标题颜色；-1 = 默认标题色
	 * @param lockLine   描述顶部红字；null = 不显示
	 */
	public WndJournalItem(Image icon, String title, String message, int titleColor, String lockLine ) {
		this( icon, title, message, titleColor, lockLine, null );
	}

	/**
	 * 图鉴详情重载：upgrades 非空时，右上角显示「!」按钮，点击可查看该武器的进阶形态。
	 * @param upgrades 下一进阶形态的展示实例数组（多形态如多齿镰刀 → 暗影/钻石镰刀）；null/空 = 不可进阶
	 */
	public WndJournalItem(Image icon, String title, String message, int titleColor, String lockLine, Item[] upgrades ) {
		this( icon, title, message, titleColor, lockLine, upgrades, null, null );
	}

	/**
	 * 图鉴详情全参重载：
	 * @param upgrades      下一进阶形态的展示实例数组（多形态如多齿镰刀 → 暗影/钻石镰刀）；null/空 = 不可进阶
	 * @param upgradeHeader 「!」弹窗的进阶方式标题行；null = 默认「使用【升级套件】可进阶为：」
	 * @param specialNote   特殊进阶说明，黄色显示在描述下方（仅图鉴，不写入物品 info()/desc()）；null = 不显示
	 */
	public WndJournalItem(Image icon, String title, String message, int titleColor, String lockLine,
	                      Item[] upgrades, String upgradeHeader, String specialNote ) {
		//图鉴详情：超长描述（>110 字）用 5 号字，默认 6 号不变
		super( makeTitle(icon, title, titleColor), lockLine, message,
				message != null && message.length() > 110 ? 5 : 6, specialNote );

		this.upgradeHeader = upgradeHeader;
		this.specialNote = specialNote;

		PointerArea blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add(blocker);

		if (upgrades != null && upgrades.length > 0){
			final Item[] next = upgrades;
			IconButton btn = new IconButton( Icons.get(Icons.WARNING) ){
				@Override
				protected void onClick() {
					showUpgradeName(next);
				}
			};
			add(btn);
			btn.setRect(width - 18, 0, 16, 16);
		}
	}

	/** 「!」弹窗的进阶方式标题行（null = 默认升级套件文案）。 */
	private final String upgradeHeader;
	/** 特殊进阶说明（黄色，正文下方）；经由「!」跳转到进阶形态详情时随行透传。 */
	private final String specialNote;

	/** 点击「!」：弹出进阶形态名称，再点击名称查看进阶形态的完整信息。多个形态时逐个列出。 */
	private void showUpgradeName(final Item[] upgrades){
		String[] names = new String[upgrades.length];
		for (int i = 0; i < upgrades.length; i++){
			names[i] = Messages.titleCase( upgrades[i].name() );
		}
		WndOptions wnd = new WndOptions(
				new ItemSprite(upgrades[0].image, upgrades[0].glowing()),
				"进阶形态",
				upgradeHeader != null ? upgradeHeader : "使用【升级套件】可进阶为：",
				names ){
			@Override
			protected void onSelect( int index ) {
				Item upgradeTo = upgrades[index];
				Image sprite = new ItemSprite(upgradeTo.image, upgradeTo.glowing());
				//进阶形态详情底部随行透传来源的特殊进阶说明（仅图鉴显示）
				WndJournalItem detail = new WndJournalItem(sprite, names[index], upgradeTo.info(), -1, null,
						WndJournal.nextUpgrades(upgradeTo), null, specialNote);
				if (ShatteredPixelDungeon.scene() instanceof GameScene){
					GameScene.show(detail);
				} else {
					ShatteredPixelDungeon.scene().addToFront(detail);
				}
			}
		};
		if (ShatteredPixelDungeon.scene() instanceof GameScene){
			GameScene.show(wnd);
		} else {
			ShatteredPixelDungeon.scene().addToFront(wnd);
		}
	}

	private static Component makeTitle(Image icon, String title, int titleColor ){
		return titleColor == -1 ? new IconTitle(icon, title) : new IconTitle(icon, title, titleColor);
	}

}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 调试控制台·传说天发放窗：
 * - 滚动列表展示全部传说天赋（WndChooseMobForm 同款 ScrollPane 结构），
 *   每行 = 编码 + 图标 + 天赋名（编码 = LegendTalent 枚举声明顺序 1..N，与
 *   《调试传说天赋编码表.txt》一致）；已拥有/已消费的灰显并标注。
 * - 点击行 → WndOptions 确认（内含天赋描述，取消返回本窗）→ 经 Dungeon.grantLegendTalent
 *   统一闸门发放（控制台豁免「每层硬上限」）。
 *   注意：滚动列表内的行不可加长按（拖动滚动会误触长按弹窗，见 TalentRow 内注释）；
 *   「长按查看信息」仅用于控制台主网格的功能格（非滚动容器）。
 * - 宝可梦模式下禁止发放（chooseLegendTalent 静默拒绝，必须提前挡下，
 *   否则出现「效果生效但集合未记录」的错位）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * 调试控制台「获得传说天赋」列表窗。
 * 列表内点击行确认发放；「再想想」保留本窗（GameScene.show 只叠加不隐藏旧窗，
 * 与 WndChooseMobForm.confirm 同口径，绝不能 new 新实例替换，否则旧窗残留）。
 */
public class WndLegendTalentList extends Window {

	private static final int WIDTH     = 130;
	private static final int GAP       = 2;
	private static final int ROW_H     = 14;
	/** 行内图标缩放上限（天赋专属高清图与通用图标统一尺寸）。 */
	private static final float ICON_MAX = 12;

	public WndLegendTalentList(){
		super();
		build();

		if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
			//无英雄时只展示不可发放，避免空指针
			GLog.w("控制台：当前无英雄，仅可浏览天赋列表。");
		}
	}

	private void build(){

		RenderedTextBlock titleBlock = PixelScene.renderTextBlock( 9 );
		titleBlock.text( "获得传说天赋" );
		titleBlock.hardlight( TITLE_COLOR );
		titleBlock.setPos( (WIDTH - titleBlock.width()) / 2f, 0 );
		PixelScene.align( titleBlock );
		add( titleBlock );

		RenderedTextBlock hint = PixelScene.renderTextBlock( 6 );
		hint.text( "编码与《调试传说天赋编码表》一致；点击行弹确认窗（内含天赋说明）后发放，豁免每层上限；灰字为已拥有。" );
		hint.maxWidth( WIDTH );
		hint.setPos( 0, titleBlock.bottom() + 2 );
		add( hint );

		float y = hint.bottom() + GAP;

		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );

		LegendTalent[] all = LegendTalent.values();
		float pos = 0;
		for (int i = 0; i < all.length; i++){
			TalentRow row = new TalentRow( all[i], i + 1 );
			row.setRect( 0, pos, WIDTH, ROW_H );
			pane.content().add( row );
			pos = row.bottom() + GAP;
		}
		pane.content().setSize( WIDTH, (int)pos );

		//与挑战列表/变形选择窗同口径：滚动区高度按最小屏幕预留（先 resize 再 setRect，防列表偏移）
		float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
				: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
		float avail = minHeight - y - chrome.marginVer() - 4;
		float viewH = Math.min( pos, Math.max( ROW_H * 4, avail ) );

		resize( WIDTH, (int)(y + viewH) );
		pane.setRect( 0, y, WIDTH, viewH );
	}

	/** 单行：编码 + 图标 + 天赋名；点击弹确认窗（含描述）后发放（滚动容器内不吞指针，允许拖动滚动） */
	private class TalentRow extends RedButton {

		private final LegendTalent talent;
		private final RenderedTextBlock nameBlock;
		private final Image icon;
		private final boolean owned;

		TalentRow( LegendTalent talent, int code ){
			super( "", 6 );
			this.talent = talent;
			//滚动容器内行按钮不吞指针事件，否则手机端从行上拖动无法滚动（TalentButton / MobSlot 同款）
			allowScrollDrag();

			this.owned = !Dungeon.canChooseLegendTalent( talent );

			//天赋专属图标（生成的高清图）；图还没画的天赋用通用天赋图标兜底，
			//直接 new Image(不存在的路径) 会抛异常（WndChooseTalent 同款守卫）
			Image img;
			if (talent.hasArt()){
				img = new Image( talent.image() );
				float fit = Math.min( ICON_MAX / img.width(), ICON_MAX / img.height() );
				img.scale.set( fit );
			} else {
				img = Icons.get( Icons.TALENT );
			}
			this.icon = img;
			add( img );

			nameBlock = PixelScene.renderTextBlock( 6 );
			nameBlock.text( code + "  " + talent.title() + (owned ? "（已拥有）" : "") );
			if (owned){
				//已拥有/已消费：灰显（不可再获得）
				nameBlock.hardlight( 0x999999 );
			}
			add( nameBlock );
		}

		@Override
		protected void layout(){
			super.layout();
			icon.x = x + 4;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align( icon );
			nameBlock.setPos( icon.x + ICON_MAX + 4, y + (height - nameBlock.height()) / 2f );
			PixelScene.align( nameBlock );
		}

		@Override
		protected void onClick(){
			confirm();
		}

		//注意：本行按钮位于 ScrollPane 内，不能加 onLongClick——
		//拖动滚动时 pressedButton 不会被清除（PointerArea 仅在 UP/CANCEL 清除），
		//按住拖动超过 0.5 秒必误触长按弹窗，干扰列表滚动主操作。
		//信息查看走 onClick → 确认窗（WndOptions 内含天赋描述，取消即返回本窗）。

		private void confirm(){
			Hero h = Dungeon.hero;
			if (h == null || !h.isAlive()){
				GLog.w( "控制台：当前无英雄，无法发放。" );
				return;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
				GLog.w( "控制台：宝可梦模式下无法获得传说天赋。" );
				return;
			}
			if (owned){
				GLog.w( "控制台：已拥有该传说天赋（" + talent.title() + "），无法重复获得。" );
				return;
			}
			GameScene.show( new WndOptions( Icons.get( Icons.WARNING ),
					talent.title(),
					"确定通过控制台获得该传说天赋？\n" + talent.desc(),
					"确定", "取消" ){
				@Override
				protected void onSelect( int index ){
					if (index == 0){
						//统一发放闸门：控制台调试用途豁免「每层硬上限 1 次」；已拥有/已消费仍被去重拒绝
						if (Dungeon.grantLegendTalent( talent, true, "CONSOLE" )){
							try{
								//立即触发「立刻获得」类效果挂钩（与天赋选择窗 finish 同口径）
								LegendTalentFuncs.onTalentChosen( Dungeon.hero, talent );
							} finally {
								GLog.p( "控制台：已获得传说天赋【" + talent.title() + "】。" );
							}
							//发放成功即关窗（发放后列表状态已过期，下次打开重新构建）
							WndLegendTalentList.this.hide();
						} else {
							GLog.w( "控制台：发放失败（已拥有 / 已消费 / 本层限制）。" );
						}
					}
					//「取消」：本窗自 confirm 起一直保留在场景中，沿用当前实例即可
				}
			} );
		}
	}
}

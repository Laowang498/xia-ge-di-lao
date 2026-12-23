/*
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

import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 变怪物挑战——变形选择窗（D6/§9.2）。
 *
 * 纵向 ≤3 槽；每槽：左列=名字+怪物动画帧（循环 idle），右列=属性/被动/天赋名字。
 * 点击槽位 → WndOptions 确认 → 回调 onChosen；「再想想」保留本窗（不新建实例）。
 * 首次选择为必选窗：返回键/点窗外一律屏蔽（不可取消）。
 * 节点选择（8/15/30）可放弃：allowAbandon=true 时底部显示「放弃选择」按钮，点击即关窗、
 * 不回调 onChosen（不变形，保留当前怪物）；返回键/点窗外仍屏蔽（防误触造成永久放弃）。
 */
public class WndChooseMobForm extends Window {

	/** 选中回调（由 MobForm 侧的调用方传入：初始选择 / 8·15·30 节点）。 */
	public interface ChoiceListener {
		void onChosen( MobKind kind );
		default void onAbandoned(){}
	}

	/** 当前已在场景中的选择窗实例（防止重复弹窗叠加残留；destroy 时清空）。 */
	private static WndChooseMobForm shown;

	/** 是否已有变形选择窗在场景中（MobForm.maybeShowInitial 防重入用）。 */
	public static boolean isShown(){
		return shown != null;
	}

	@Override
	public void destroy(){
		if (shown == this){
			shown = null;
		}
		super.destroy();
	}

	private static final int WIDTH		= 144;
	private static final float GAP		= 2;
	private static final int SLOT_MIN_H	= 58;
	/** 左列宽度（名字 + 动画帧）。 */
	private static final int LEFT_W		= 46;
	/** 动画帧展示上限（保证史莱姆王 2x 也能放下）。 */
	private static final float SPRITE_MAX_W = 42;
	private static final float SPRITE_MAX_H = 38;
	/** 「放弃选择」按钮高度（仅节点窗显示）。 */
	private static final int ABANDON_BTN_H = 16;

	private final String title;
	private final List<MobKind> options;
	private final ChoiceListener listener;
	/** 是否允许放弃选择（仅 8/15/30 节点窗为 true；首次选择必选）。 */
	private final boolean allowAbandon;

	public WndChooseMobForm( List<MobKind> options, ChoiceListener listener ){
		this( "选择变形怪物", options, false, listener );
	}

	public WndChooseMobForm( String title, List<MobKind> options, ChoiceListener listener ){
		this( title, options, false, listener );
	}

	public WndChooseMobForm( String title, List<MobKind> options, boolean allowAbandon, ChoiceListener listener ){
		super();
		this.title = title;
		this.options = new ArrayList<>( options );
		this.allowAbandon = allowAbandon;
		this.listener = listener;
		build();
		//登记为当前选择窗（防重复叠加；由 destroy 清空）
		shown = this;
	}

	private void build(){

		RenderedTextBlock titleBlock = PixelScene.renderTextBlock( 6 );
		titleBlock.text( title, WIDTH );
		titleBlock.hardlight( TITLE_COLOR );
		titleBlock.setPos( (WIDTH - titleBlock.width()) / 2f, 0 );
		PixelScene.align( titleBlock );
		add( titleBlock );

		float y = titleBlock.bottom() + GAP;

		//3 槽内容放入滚动容器：横屏下限（160px）也不会溢出（与挑战列表同口径）
		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );

		float pos = 0;
		for (MobKind kind : options){
			MobSlot slot = new MobSlot( kind );
			slot.setRect( 0, pos, WIDTH, slot.slotHeight() );
			pane.content().add( slot );
			pos = slot.bottom() + GAP;
		}
		pane.content().setSize( WIDTH, (int)pos );

		float minHeight = SPDSettings.interfaceSize() > 0 ? PixelScene.MIN_HEIGHT_FULL
				: (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P);
		//放弃按钮占位（含其上方间距）；首次选择为 0，布局与原实现一致
		float abandonH = allowAbandon ? (GAP + ABANDON_BTN_H) : 0f;
		float avail = minHeight - y - chrome.marginVer() - 4 - abandonH;
		float viewH = Math.min( pos, Math.max( SLOT_MIN_H, avail ) );

		//先确定窗口尺寸（resize 会重定位窗口相机），再设定滚动区：
		//ScrollPane.layout 会用窗口相机把内容相机定位到屏幕坐标，顺序反了会让列表整体偏移、溢出窗口（同 BUG 048/WndChallenges 口径）
		resize( WIDTH, (int)(y + viewH + abandonH) );
		pane.setRect( 0, y, WIDTH, viewH );

		if (allowAbandon){
			RedButton abandonBtn = new RedButton( "放弃选择", 6 ){
				@Override
				protected void onClick(){
					abandon();
				}
			};
			abandonBtn.setRect( 0, y + viewH + GAP, WIDTH, ABANDON_BTN_H );
			add( abandonBtn );
		}
	}

	/** 单个怪物槽位：红按钮底板 + 左列（名字/动画帧）+ 右列（属性/被动/天赋名）。 */
	private class MobSlot extends RedButton {

		private final MobKind kind;
		private final RenderedTextBlock nameBlock;
		private final RenderedTextBlock infoBlock;
		private final MovieClip clip;
		private final float slotH;

		MobSlot( MobKind kind ){
			super( "", 5 );
			this.kind = kind;
			//滚动容器内槽位按钮不吞指针事件，否则手机端从槽位上拖动无法滚动（TalentButton 同款）
			allowScrollDrag();

			nameBlock = PixelScene.renderTextBlock( 6 );
			nameBlock.text( kind.cnName );
			nameBlock.hardlight( TITLE_COLOR );
			add( nameBlock );

			//动画帧：按怪物自身缩放（史莱姆王 2x），超出槽位再等比压缩
			clip = MobFormModels.idleClip( kind );
			float s0 = MobFormModels.displayScale( kind );
			float fit = Math.min( 1f, Math.min(
					SPRITE_MAX_W / (MobFormModels.filmW(kind) * s0),
					SPRITE_MAX_H / (MobFormModels.filmH(kind) * s0) ) );
			clip.scale.set( s0 * fit );
			add( clip );

			//右列：属性 / 被动 / 天赋名字（天赋名顿号连排，一/二阶都列出；骷髅被动达成时显示德莱文替代格挡）
			StringBuilder tal = new StringBuilder();
			for (MobTalent t : MobTalent.displayTreeFor(
					com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero, kind )){
				if (tal.length() > 0){
					tal.append( "、" );
				}
				tal.append( t.cnName );
			}
			infoBlock = PixelScene.renderTextBlock( 5 );
			infoBlock.text( "属性：" + kind.attributeText()
					+ "\n被动：" + kind.passive
					+ "\n天赋：" + tal, WIDTH - LEFT_W - 6 );
			add( infoBlock );

			//槽高：容得下右列文本与左列内容
			slotH = Math.max( SLOT_MIN_H, Math.max(
					infoBlock.height() + 8,
					3 + nameBlock.height() + 2 + clip.height() + 4 ) );
		}

		float slotHeight(){
			return slotH;
		}

		@Override
		protected void layout(){
			super.layout();

			//左列：名字在上、动画帧在下，水平居中
			nameBlock.setPos( x + (LEFT_W - nameBlock.width()) / 2f, y + 3 );
			PixelScene.align( nameBlock );

			clip.x = x + (LEFT_W - clip.width()) / 2f;
			clip.y = y + slotH - 4 - clip.height();
			PixelScene.align( clip );

			//右列
			infoBlock.setPos( x + LEFT_W + 2, y + 3 );
			PixelScene.align( infoBlock );
		}

		@Override
		protected void onClick(){
			confirm( kind );
		}
	}

	private void confirm( final MobKind kind ){
		GameScene.show( new WndOptions( "确认变形",
				"确定变身为「" + kind.cnName + "」？\n属性：" + kind.attributeText() + "\n被动：" + kind.passive,
				"确定", "再想想" ){
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					finish( kind );
				}
				//「再想想」：本窗自 confirm 起一直保留在场景中（GameScene.show 只叠加不隐藏旧窗），
				//直接沿用当前实例即可 —— 绝不能再 new 一个新窗，否则旧实例残留在屏（选完页面不消失）。
			}
		} );
	}

	private void finish( MobKind kind ){
		hide();
		if (listener != null){
			listener.onChosen( kind );
		}
		GameScene.ready();
	}

	/** 主动放弃时通知调用方消费档位，保留当前形态。 */
	private void abandon(){
		hide();
		if (listener != null){
			listener.onAbandoned();
		}
		GameScene.ready();
	}

	@Override
	public void onBackPressed(){
		//返回键/点窗外一律屏蔽：首次选择必选；节点窗同理（避免误触永久放弃），只有「放弃选择」按钮可放弃
	}
}

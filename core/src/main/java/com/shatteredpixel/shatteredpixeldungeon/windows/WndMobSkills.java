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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.MobSkillItem;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.List;

/**
 * 变怪物挑战·怪物技能窗（界面与交互参照牧师神圣法典 WndClericSpells / 跆拳道黑袍 WndTaekwondoSkills：
 * 标题行 + 信息切换按钮 + 说明文字 + 技能图标按钮行；TOAST 底板、冷却置灰、点击施放、
 * 长按查看说明、桌面右键菜单、手机端窗口下移）。
 * 展示当前形态已解锁的主动天赋技能（含就绪/冷却/持续状态）；点击按钮施放。
 * 注：技能按钮必须 add() 入窗组件树，仅创建不入窗时按钮不会渲染（曾导致"技能书无技能按钮"）。
 */
public class WndMobSkills extends Window {

	private static final int WIDTH    = 120;
	private static final int BTN_SIZE = 20;

	private final MobSkillItem item;
	private final Hero hero;
	private final boolean info;

	public WndMobSkills( MobSkillItem item, Hero hero, boolean info ){

		this.item = item;
		this.hero = hero;
		this.info = info;

		IconTitle title;
		if (!info){
			title = new IconTitle( new ItemSprite( item ), "施放怪物技能" );
		} else {
			title = new IconTitle( Icons.INFO.get(), "技能说明" );
		}
		title.setRect( 0, 0, WIDTH, 0 );
		add( title );

		//右上角信息/物品图标切换（WndClericSpells 同款）
		IconButton btnInfo = new IconButton( info ? new ItemSprite( item ) : Icons.INFO.get() ){
			@Override
			protected void onClick() {
				GameScene.show( new WndMobSkills( item, hero, !info ) );
				hide();
			}
		};
		btnInfo.setRect( WIDTH - 16, 0, 16, 16 );
		add( btnInfo );

		RenderedTextBlock msg;
		if (info){
			msg = PixelScene.renderTextBlock( item.info(), 6 );
		} else if (DeviceCompat.isDesktop()){
			msg = PixelScene.renderTextBlock(
					"点击技能图标施放；悬停/右键查看说明。\n灰色图标表示冷却中或持续中，无法施放。", 6 );
		} else {
			msg = PixelScene.renderTextBlock(
					"点击技能图标施放；长按查看说明。\n灰色图标表示冷却中或持续中，无法施放。", 6 );
		}
		msg.maxWidth( WIDTH );
		msg.setPos( 0, title.bottom() + 4 );
		add( msg );

		int top = (int) msg.bottom() + 4;

		List<MobTalent> talents = MobTalentFuncs.activeTalents( hero );

		if (talents.isEmpty()){
			//空状态引导：主动技能需在怪物天赋页加点解锁（避免"点天赋名查看≠解锁"的误解）
			RenderedTextBlock empty = PixelScene.renderTextBlock(
					"当前形态尚未解锁任何主动技能。\n先在怪物天赋页为「解锁/获得主动技能」的天赋加点，即可在此施放。", 6 );
			empty.maxWidth( WIDTH );
			empty.setPos( 0, top );
			add( empty );
			top += empty.height() + 2;
		} else {
			ArrayList<IconButton> skillBtns = new ArrayList<>();
			for (MobTalent t : talents){
				IconButton btn = new SkillButton( t );
				//入窗组件树：缺此句按钮不会渲染（对照 WndClericSpells/WndTaekwondoSkills 的同款写法）
				add( btn );
				skillBtns.add( btn );
			}

			int left = 2 + (WIDTH - skillBtns.size() * (BTN_SIZE + 4)) / 2;
			for (IconButton btn : skillBtns){
				btn.setRect( left, top, BTN_SIZE, BTN_SIZE );
				left += btn.width() + 4;
			}
			top += BTN_SIZE;
		}

		resize( WIDTH, top + 2 );

		//手机端下移窗口，正好位于快捷栏上方（WndClericSpells/WndTaekwondoSkills 同款）
		if (SPDSettings.interfaceSize() != 2){
			offset( 0, (int)( GameScene.uiCamera.height/2 - 30 - height/2 ) );
		}
	}

	public class SkillButton extends IconButton {

		private final MobTalent talent;

		/** 按钮底板（WndClericSpells / WndTaekwondoSkills 同款 TOAST 底）。 */
		private NinePatch bg;

		public SkillButton( MobTalent talent ){
			super( new TalentIcon( talent.icon() ) );
			this.talent = talent;

			//冷却中/持续中置灰（WndClericSpells.canCast 置灰同款视觉）
			icon.alpha( castable() ? 1f : 0.3f );

			bg = Chrome.get( Chrome.Type.TOAST );
			addToBack( bg );
		}

		private int cooldownTurns(){
			int cd = MobFormTracker.cooldownOf( hero, talent );
			int pucciCd = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobPucciFuncs.cooldownOf( hero, talent );
			return Math.max( cd, pucciCd );
		}

		/** 是否可施放：就绪（非冷却、非持续中）；缩壳为开关型——持续中仍可点击取消。 */
		private boolean castable(){
			int cd = cooldownTurns();
			if (cd > 0){
				return false;
			}
			//缩壳：处于缩壳状态时再次点击=取消（不算"持续中"受阻）
			if (talent == MobTalent.HERMIT_SHELL){
				return true;
			}
			return !MobTalentFuncs.isChanneling( hero, talent );
		}

		/** 状态后缀（就绪/冷却 N 回合/持续中/缩壳·可取消/锁链鞭打剩余次数）。 */
		private String stateSuffix(){
			int cd = cooldownTurns();
			if (cd > 0){
				return "（冷却 " + cd + " 回合）";
			} else if (MobTalentFuncs.isChanneling( hero, talent )){
				if (talent == MobTalent.HERMIT_SHELL){
					return "（持续中·点击取消）";
				}
				if (talent == MobTalent.PRISON_CHAIN_WHIP){
					return "（持续中·剩余 " + MobTalentFuncs.chainWhipCharges( hero ) + " 次）";
				}
				return "（持续中）";
			}
			return "（就绪）";
		}

		/** 查看技能说明（信息模式点击 / 长按 / 右键菜单共用）。 */
		private void showInfo(){
			GameScene.show( new WndTitledMessage(
					new TalentIcon( talent.icon() ),
					talent.cnName + stateSuffix(),
					"+1档：" + talent.desc1 + "\n\n+2档：" + talent.desc2 ) );
		}

		/** 施放（先隐藏窗口；冷却/持续中改为提示）。 */
		private void cast(){
			hide();
			if (!castable()){
				GLog.w( talent.cnName + "：当前无法施放" + stateSuffix() );
			} else {
				MobTalentFuncs.useActiveSkill( hero, talent );
			}
		}

		@Override
		protected void layout() {
			super.layout();

			if (bg != null){
				bg.size( width, height );
				bg.x = x;
				bg.y = y;
			}
		}

		@Override
		protected void onPointerUp() {
			super.onPointerUp();
			icon.alpha( castable() ? 1f : 0.3f );
		}

		@Override
		protected void onClick() {
			if (info){
				showInfo();
			} else {
				cast();
			}
		}

		@Override
		protected boolean onLongClick() {
			//长按=查看说明（WndTaekwondoSkills 同款：施展模式长按也只查看、不施放）
			showInfo();
			return true;
		}

		@Override
		protected void onRightClick() {
			super.onRightClick();
			//桌面右键菜单（WndClericSpells / WndTaekwondoSkills 同款交互）
			RightClickMenu r = new RightClickMenu( new Image(icon), talent.cnName,
					"施放", "查看说明" ){
				@Override
				public void onSelect( int index ){
					switch (index){
						default:
							break;
						case 0:
							cast();
							break;
						case 1:
							showInfo();
							break;
					}
				}
			};
			parent.addToFront( r );
			r.camera = camera();
			PointF mousePos = PointerEvent.currentHoverPos();
			mousePos = camera.screenToCamera( (int)mousePos.x, (int)mousePos.y );
			r.setPos( mousePos.x - 3, mousePos.y - 3 );
		}

		@Override
		protected String hoverText() {
			return "_" + talent.cnName + "_\n" + talent.desc1;
		}
	}
}

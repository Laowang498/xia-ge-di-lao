/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者钻头·技能窗（界面与交互完全参照牧师神圣法典 WndClericSpells / 跆拳道黑袍 WndTaekwondoSkills /
 * 变怪物挑战 WndMobSkills：标题行 + 信息切换按钮 + 说明文字 + 技能图标按钮行；TOAST 底板、冷却置灰、
 * 点击施放、长按查看说明、桌面右键菜单、手机端窗口下移）。
 *
 * 显示当前可用的技能（普通核心缺「闪电场」，仅 +1 核心拥有全部 4 个）；点击按钮释放。
 * 注：技能按钮必须 add() 入窗组件树，仅创建不入窗时按钮不会渲染（曾导致"技能书无技能按钮"）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TerminatorSkillTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.term.TerminatorSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TerminatorDrill;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.RightClickMenu;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class WndTerminatorSkills extends Window {

	private static final int WIDTH    = 120;
	private static final int BTN_SIZE = 20;

	//技能展示顺序与文案 / 图标 / 冷却对应表
	private static final String[] KEYS  = {
			TerminatorSkillTracker.SK_BOMBS,
			TerminatorSkillTracker.SK_FIELD,
			TerminatorSkillTracker.SK_CRASH,
			TerminatorSkillTracker.SK_CHAIN
	};
	private static final String[] NAMES = { "炸弹小人", "闪电场", "死亡冲撞", "跳频闪电" };
	private static final String[] DESCS = {
			"在自身周围 3 格内随机锁定 4 个空位，下回合各召唤 1 个炸弹小人扑向敌人并爆炸。\n冷却：50 回合",
			"选择 8 格内的一个可见地点，以该点为中心锁定 5×5 区域，下回合降下 12~25 点电流。\n冷却：60 回合",
			"选择一个方向，沿该方向锁定一条冲撞带（下回合扩宽为 3 格宽），再下回合冲撞沿途敌人（5~15 点物理并击退 2 格），撞墙则引发地震落石。\n冷却：120 回合",
			"选择 8 格内的一个可见地点，下回合降下落雷（8~12 点电流），随后 2 回合向十字方向扩散电场（每回合 5~10 点电流）。\n冷却：6 回合"
	};
	private static final int[] ICONS = {
			HeroIcon.SMOKE_BOMB,
			HeroIcon.WALL_OF_LIGHT,
			HeroIcon.SHOCKWAVE,
			HeroIcon.FLASH
	};

	private final Hero hero;
	private final TerminatorDrill drill;
	private final boolean info;

	public WndTerminatorSkills( Hero hero, TerminatorDrill drill, boolean info ){

		this.hero = hero;
		this.drill = drill;
		this.info = info;

		IconTitle title;
		if (!info){
			title = new IconTitle( new ItemSprite( drill ), "释放终结者技能" );
		} else {
			title = new IconTitle( Icons.INFO.get(), "技能说明" );
		}
		title.setRect( 0, 0, WIDTH, 0 );
		add( title );

		//右上角信息/物品图标切换（WndClericSpells 同款）
		IconButton btnInfo = new IconButton( info ? new ItemSprite( drill ) : Icons.INFO.get() ){
			@Override
			protected void onClick() {
				GameScene.show( new WndTerminatorSkills( hero, drill, !info ) );
				hide();
			}
		};
		btnInfo.setRect( WIDTH - 16, 0, 16, 16 );
		add( btnInfo );

		RenderedTextBlock msg;
		if (info){
			msg = PixelScene.renderTextBlock(
					"终结者钻头的主动技能。技能为「标记→下回合结算」：点击后先选定目标（部分技能需要在地图上选点），"
							+ "下一回合生效。\n灰色图标表示冷却中或正在结算，无法施放。", 6 );
		} else if (DeviceCompat.isDesktop()){
			msg = PixelScene.renderTextBlock(
					"点击技能图标施放；悬停/右键查看说明。\n灰色图标表示冷却中或正在结算，无法施放。", 6 );
		} else {
			msg = PixelScene.renderTextBlock(
					"点击技能图标施放；长按查看说明。\n灰色图标表示冷却中或正在结算，无法施放。", 6 );
		}
		msg.maxWidth( WIDTH );
		msg.setPos( 0, title.bottom() + 4 );
		add( msg );

		int top = (int) msg.bottom() + 4;

		ArrayList<SkillButton> skillBtns = new ArrayList<>();
		int coreLevel = MorphForm.coreLevelOf( hero );
		for (int i = 0; i < KEYS.length; i++){
			//普通核心（level 0）没有「闪电场」
			if (TerminatorSkillTracker.SK_FIELD.equals( KEYS[i] ) && coreLevel < 1){
				continue;
			}
			SkillButton btn = new SkillButton( i );
			//入窗组件树：缺此句按钮不会渲染
			add( btn );
			skillBtns.add( btn );
		}

		int left = 2 + (WIDTH - skillBtns.size() * (BTN_SIZE + 4)) / 2;
		for (SkillButton btn : skillBtns){
			btn.setRect( left, top, BTN_SIZE, BTN_SIZE );
			left += btn.width() + 4;
		}
		top += BTN_SIZE;

		resize( WIDTH, top + 2 );

		//手机端下移窗口，正好位于快捷栏上方（WndClericSpells/WndTaekwondoSkills 同款）
		if (SPDSettings.interfaceSize() != 2){
			offset( 0, (int)( GameScene.uiCamera.height/2 - 30 - height/2 ) );
		}
	}

	public class SkillButton extends IconButton {

		private final int index;

		/** 按钮底板（WndClericSpells / WndTaekwondoSkills 同款 TOAST 底）。 */
		private NinePatch bg;

		public SkillButton( int index ){
			super( new HeroIcon( ICONS[index] ) );
			this.index = index;

			//冷却中/正在结算置灰
			icon.alpha( castable() ? 1f : 0.3f );

			bg = Chrome.get( Chrome.Type.TOAST );
			addToBack( bg );
		}

		private String key(){
			return KEYS[index];
		}

		/** 是否可施放：就绪（非冷却、非结算中）。 */
		private boolean castable(){
			if (hero == null || !hero.isAlive()){
				return false;
			}
			if (!MorphForm.isTerminator( hero )){
				return false;
			}
			if (TerminatorSkillTracker.cooldownOf( hero, key() ) > 0){
				return false;
			}
			return !TerminatorSkillTracker.hasPending( hero );
		}

		/** 状态后缀（就绪/冷却 N 回合/结算中）。 */
		private String stateSuffix(){
			int cd = TerminatorSkillTracker.cooldownOf( hero, key() );
			if (cd > 0){
				return "（冷却 " + cd + " 回合）";
			}
			if (TerminatorSkillTracker.hasPending( hero )){
				return "（结算中）";
			}
			return "（就绪）";
		}

		/** 查看技能说明（信息模式点击 / 长按 / 右键菜单共用）。 */
		private void showInfo(){
			GameScene.show( new WndTitledMessage(
					new HeroIcon( ICONS[index] ),
					NAMES[index] + stateSuffix(),
					DESCS[index] ) );
		}

		/** 施放（先隐藏窗口；不可施放时只提示）。 */
		private void cast(){
			hide();
			if (!castable()){
				GLog.w( NAMES[index] + "：当前无法施放" + stateSuffix() );
				return;
			}
			TerminatorSkillFuncs.cast( hero, key() );
		}

		@Override
		protected void layout(){
			super.layout();

			if (bg != null){
				bg.size( width, height );
				bg.x = x;
				bg.y = y;
			}
		}

		@Override
		protected void onPointerUp(){
			super.onPointerUp();
			icon.alpha( castable() ? 1f : 0.3f );
		}

		@Override
		protected void onClick(){
			if (info){
				showInfo();
			} else {
				cast();
			}
		}

		@Override
		protected boolean onLongClick(){
			//长按=查看说明（WndTaekwondoSkills 同款：施展模式长按也只查看、不施放）
			showInfo();
			return true;
		}

		@Override
		protected void onRightClick(){
			super.onRightClick();
			//桌面右键菜单（WndClericSpells / WndTaekwondoSkills 同款交互）
			RightClickMenu r = new RightClickMenu( new Image(icon), NAMES[index],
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
		protected String hoverText(){
			return "_" + NAMES[index] + "_\n" + DESCS[index];
		}
	}
}

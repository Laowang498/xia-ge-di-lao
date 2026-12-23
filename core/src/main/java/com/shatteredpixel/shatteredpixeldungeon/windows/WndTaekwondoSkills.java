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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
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

/**
 * 跆拳道黑袍技能窗（牧师法术窗样式）：3 个主动技图标按钮（千拳万语 / 回旋踢 / 会心防守）。
 *
 * 交互（对齐 WndClericSpells）：
 *  · 点击图标 → 施展（冷却中图标置灰并提示"冷却中"）；
 *  · 长按 / 桌面右键 → 查看技能详情；
 *  · 顶部信息按钮在"施展 / 信息"两种模式间切换（信息模式点击图标查看详情）。
 *
 * 注：护甲技能无"快捷施法"体系，故牧师长按"设快捷施法"在此改为"查看详情"（见 CONSENSUS D2）。
 */
public class WndTaekwondoSkills extends Window {

	protected static final int WIDTH    = 120;

	public static int BTN_SIZE = 20;

	//技能展示顺序与文案 / 图标 / 冷却对应表（顺序：千拳万语 → 回旋踢 → 会心防守）
	private static final String[] NAME_KEYS = { "skill_fist", "skill_kick", "skill_guard" };
	private static final String[] DESC_KEYS = { "skill_fist_desc", "skill_kick_desc", "skill_guard_desc" };
	private static final int[] ICONS = { HeroIcon.TAEKWONDO_FIST, HeroIcon.TAEKWONDO_KICK, HeroIcon.TAEKWONDO_GUARD };

	public WndTaekwondoSkills( TaekwondoRobe robe, boolean info ) {

		IconTitle title;
		if (!info){
			title = new IconTitle(new ItemSprite(robe), Messages.titleCase(robe.name()));
		} else {
			title = new IconTitle(Icons.INFO.get(), Messages.titleCase(Messages.get(this, "info_title")));
		}

		title.setRect(0, 0, WIDTH, 0);
		add(title);

		IconButton btnInfo = new IconButton(info ? new ItemSprite(robe) : Icons.INFO.get()){
			@Override
			protected void onClick() {
				GameScene.show(new WndTaekwondoSkills(robe, !info));
				hide();
			}
		};
		btnInfo.setRect(WIDTH-16, 0, 16, 16);
		add(btnInfo);

		RenderedTextBlock msg;
		if (info){
			msg = PixelScene.renderTextBlock( Messages.get( this, "info_desc"), 6);
		} else if (DeviceCompat.isDesktop()){
			msg = PixelScene.renderTextBlock( Messages.get( this, "cast_desc_desktop"), 6);
		} else {
			msg = PixelScene.renderTextBlock( Messages.get( this, "cast_desc_mobile"), 6);
		}
		msg.maxWidth(WIDTH);
		msg.setPos(0, title.bottom()+4);
		add(msg);

		int top = (int)msg.bottom()+4;

		ArrayList<IconButton> skillBtns = new ArrayList<>();
		for (int i = 0; i < ICONS.length; i++){
			IconButton btn = new SkillButton(robe, i, info);
			add(btn);
			skillBtns.add(btn);
		}

		int left = 2 + (WIDTH - skillBtns.size() * (BTN_SIZE + 4)) / 2;
		for (IconButton btn : skillBtns){
			btn.setRect(left, top, BTN_SIZE, BTN_SIZE);
			left += btn.width() + 4;
		}

		resize(WIDTH, top + BTN_SIZE);

		//if we are on mobile, offset the window down to just above the toolbar
		if (SPDSettings.interfaceSize() != 2){
			offset(0, (int) (GameScene.uiCamera.height/2 - 30 - height/2));
		}

	}

	public class SkillButton extends IconButton {

		TaekwondoRobe robe;
		int index;
		boolean info;

		NinePatch bg;

		public SkillButton( TaekwondoRobe robe, int index, boolean info ) {
			super( new HeroIcon( ICONS[index] ) );

			this.robe = robe;
			this.index = index;
			this.info = info;

			if (onCooldown()){
				icon.alpha( 0.3f );
			}

			bg = Chrome.get(Chrome.Type.TOAST);
			addToBack(bg);
		}

		//冷却中的技能无法使用（与旧版按钮置灰口径一致）
		private boolean onCooldown(){
			Hero hero = Dungeon.hero;
			if (hero == null) return true;
			switch (index){
				case 0: return hero.buff( TaekwondoRobe.FistCooldown.class ) != null;
				case 1: return hero.buff( TaekwondoRobe.KickCooldown.class ) != null;
				case 2: return hero.buff( TaekwondoRobe.GuardCooldown.class ) != null;
				default: return false;
			}
		}

		private void perform(){
			Hero hero = Dungeon.hero;
			if (hero == null) return;
			if (robe == null || !robe.isEquipped( hero )){
				GLog.w( Messages.get( TaekwondoRobe.class, "need_equip" ) );
				return;
			}
			switch (index){
				case 0: robe.useFist( hero ); break;
				case 1: robe.useKick( hero ); break;
				case 2: robe.useGuard( hero ); break;
				default: break;
			}
		}

		private void showInfo(){
			GameScene.show( new WndTitledMessage(
					new HeroIcon( ICONS[index] ),
					Messages.titleCase( Messages.get( WndTaekwondoSkills.class, NAME_KEYS[index] ) ),
					Messages.get( WndTaekwondoSkills.class, DESC_KEYS[index] ) ) );
		}

		@Override
		protected void onPointerUp() {
			super.onPointerUp();
			icon.alpha( onCooldown() ? 0.3f : 1f );
		}

		@Override
		protected void layout() {
			super.layout();

			if (bg != null) {
				bg.size(width, height);
				bg.x = x;
				bg.y = y;
			}
		}

		@Override
		protected void onClick() {
			if (info){
				showInfo();
			} else {
				hide();
				perform();
			}
		}

		@Override
		protected boolean onLongClick() {
			//护甲技能无快捷施法体系，长按改为查看详情（CONSENSUS D2）
			showInfo();
			return true;
		}

		@Override
		protected void onRightClick() {
			super.onRightClick();
			RightClickMenu r = new RightClickMenu(new Image(icon),
					Messages.titleCase( Messages.get( WndTaekwondoSkills.class, NAME_KEYS[index] ) ),
					Messages.get(WndTaekwondoSkills.class, "cast"),
					Messages.get(WndTaekwondoSkills.class, "info")){
				@Override
				public void onSelect(int menuIndex) {
					switch (menuIndex){
						default:
							break;
						case 0:
							hide();
							perform();
							break;
						case 1:
							showInfo();
							break;
					}
				}
			};
			parent.addToFront(r);
			r.camera = camera();
			PointF mousePos = PointerEvent.currentHoverPos();
			mousePos = camera.screenToCamera((int)mousePos.x, (int)mousePos.y);
			r.setPos(mousePos.x-3, mousePos.y-3);
		}

		@Override
		protected String hoverText() {
			return "_" + Messages.titleCase( Messages.get( WndTaekwondoSkills.class, NAME_KEYS[index] ) ) + "_";
		}
	}
}
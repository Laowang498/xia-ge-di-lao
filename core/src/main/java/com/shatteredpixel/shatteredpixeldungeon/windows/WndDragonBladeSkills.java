package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.NinePatch;

import java.util.ArrayList;

/**
 * 神龙之庵双技能窗（参考 WndTaekwondoSkills / 牧师神圣法典）：[神龙之力] / [闪]。
 */
public class WndDragonBladeSkills extends Window {

	protected static final int WIDTH = 120;
	public static int BTN_SIZE = 24;

	private static final String[] NAME_KEYS = { "skill_power", "skill_deflect" };
	private static final String[] DESC_KEYS = { "skill_power_desc", "skill_deflect_desc" };
	private static final int[] ICONS = { HeroIcon.COMBO, HeroIcon.TAEKWONDO_GUARD };

	public WndDragonBladeSkills(DragonBlade blade, boolean info) {
		IconTitle title = !info
				? new IconTitle(new ItemSprite(blade), Messages.titleCase(blade.name()))
				: new IconTitle(Icons.INFO.get(), Messages.titleCase(Messages.get(this, "info_title")));
		title.setRect(0, 0, WIDTH, 0);
		add(title);

		IconButton btnInfo = new IconButton(info ? new ItemSprite(blade) : Icons.INFO.get()) {
			@Override
			protected void onClick() {
				GameScene.show(new WndDragonBladeSkills(blade, !info));
				hide();
			}
		};
		btnInfo.setRect(WIDTH - 16, 0, 16, 16);
		add(btnInfo);

		RenderedTextBlock msg = PixelScene.renderTextBlock(
				Messages.get(this, info ? "info_desc" : "cast_desc"), 6);
		msg.maxWidth(WIDTH);
		msg.setPos(0, title.bottom() + 4);
		add(msg);

		int top = (int) msg.bottom() + 6;
		ArrayList<IconButton> btns = new ArrayList<>();
		for (int i = 0; i < ICONS.length; i++) {
			SkillButton btn = new SkillButton(blade, i, info);
			add(btn);
			btns.add(btn);
		}

		int gap = 12;
		int totalW = btns.size() * BTN_SIZE + (btns.size() - 1) * gap;
		int left = (WIDTH - totalW) / 2;
		for (IconButton btn : btns) {
			btn.setRect(left, top, BTN_SIZE, BTN_SIZE);
			left += BTN_SIZE + gap;
		}

		int labelY = top + BTN_SIZE + 2;
		for (int i = 0; i < btns.size(); i++) {
			IconButton btn = btns.get(i);
			float cd = i == 0 ? blade.powerCd : blade.deflectCd;
			String txt = cd > 0f ? ((int) Math.ceil(cd)) + "t" : Messages.get(this, NAME_KEYS[i]);
			RenderedTextBlock lbl = PixelScene.renderTextBlock(txt, 6);
			lbl.setPos(btn.left() + (BTN_SIZE - lbl.width()) / 2f, labelY);
			add(lbl);
		}

		resize(WIDTH, labelY + 10);
		if (SPDSettings.interfaceSize() != 2) {
			offset(0, (int) (GameScene.uiCamera.height / 2 - 30 - height / 2));
		}
	}

	private class SkillButton extends IconButton {
		final DragonBlade blade;
		final int index;
		final boolean info;
		NinePatch bg;

		SkillButton(DragonBlade blade, int index, boolean info) {
			super(new HeroIcon(ICONS[index]));
			this.blade = blade;
			this.index = index;
			this.info = info;
			if (onCooldown()) {
				icon.alpha(0.35f);
			}
			bg = Chrome.get(Chrome.Type.TOAST);
			addToBack(bg);
		}

		private boolean onCooldown() {
			return (index == 0 ? blade.powerCd : blade.deflectCd) > 0f;
		}

		private void showInfo() {
			int bonus = blade.dragonPowerBonus(blade.levelKnown ? blade.buffedLvl() : 0);
			String desc = index == 0
					? Messages.get(WndDragonBladeSkills.class, DESC_KEYS[index], bonus)
					: Messages.get(WndDragonBladeSkills.class, DESC_KEYS[index]);
			GameScene.show(new WndTitledMessage(
					new HeroIcon(ICONS[index]),
					Messages.titleCase(Messages.get(WndDragonBladeSkills.class, NAME_KEYS[index])),
					desc));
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
			if (info) {
				showInfo();
				return;
			}
			Hero hero = Dungeon.hero;
			hide();
			if (hero == null) return;
			if (index == 0) {
				blade.castDragonPower(hero);
			} else {
				blade.castDeflect(hero);
			}
		}

		@Override
		protected boolean onLongClick() {
			showInfo();
			return true;
		}
	}
}

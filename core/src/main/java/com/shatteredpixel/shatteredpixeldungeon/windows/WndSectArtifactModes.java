/*
 * 虾哥地牢 · 宗门神器弹种选择窗口（2026-11-20）
 *
 * 快捷栏长按/右键打开：
 *  - 4 个弹种按钮，当前弹种高亮；
 *  - 显示各弹种冷却剩余；
 *  - 点选立即切换，不消耗回合。
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

public class WndSectArtifactModes extends Window {

	private static final int WIDTH = 148;
	private static final int BTN_W = 30;
	private static final int BTN_H = 22;
	private static final int GAP = 6;

	public WndSectArtifactModes(SectArtifact artifact) {

		IconTitle title = new IconTitle(new ItemSprite(artifact),
				Messages.titleCase(Messages.get(SectArtifact.class, "switch_title")));
		title.setRect(0, 0, WIDTH, 0);
		add(title);

		RenderedTextBlock desc = PixelScene.renderTextBlock(
				Messages.get(SectArtifact.class, "switch_desc"), 6);
		desc.maxWidth(WIDTH);
		desc.hardlight(0x999999);
		desc.setPos(0, title.bottom() + 4);
		add(desc);

		RenderedTextBlock current = PixelScene.renderTextBlock(
				Messages.get(SectArtifact.class, "current_mode", artifact.modeName()), 6);
		current.hardlight(TITLE_COLOR);
		current.maxWidth(WIDTH);
		current.setPos(0, desc.bottom() + 3);
		add(current);

		int top = (int) current.bottom() + 6;
		int left = (WIDTH - (4 * BTN_W + 3 * GAP)) / 2;
		float contentBottom = top + BTN_H;

		Hero hero = Dungeon.hero;

		for (int i = 0; i < 4; i++) {
			final int mode = i;
			int x = left + i * (BTN_W + GAP);

			// 当前弹种高亮底
			if (mode == artifact.mode()) {
				ColorBlock hl = new ColorBlock(BTN_W, BTN_H, 0x55FFD94A);
				hl.x = x;
				hl.y = top;
				add(hl);
			}

			Image icon = new Image(Assets.Sprites.ITEM_ICONS);
			icon.frame(ItemSpriteSheet.Icons.film.get(modeIcon(mode)));

			IconButton btn = new IconButton(icon) {
				@Override
				protected void onClick() {
					hide();
					artifact.setMode(mode);
				}
			};
			btn.setRect(x, top, BTN_W, BTN_H);
			add(btn);

			RenderedTextBlock name = PixelScene.renderTextBlock(modeName(mode), 6);
			name.hardlight(mode == artifact.mode() ? TITLE_COLOR : 0xCCCCCC);
			name.maxWidth(BTN_W);
			name.setPos(x + (BTN_W - name.width()) / 2f, top + BTN_H + 2);
			PixelScene.align(name);
			add(name);

			RenderedTextBlock cd = PixelScene.renderTextBlock(cooldownText(hero, mode), 5);
			cd.maxWidth(BTN_W);
			cd.hardlight(isReady(hero, mode) ? 0x77CC77 : 0xCC8866);
			cd.setPos(x + (BTN_W - cd.width()) / 2f, name.bottom());
			PixelScene.align(cd);
			add(cd);

			contentBottom = Math.max(contentBottom, cd.bottom());
		}

		int height = (int) contentBottom + 4;
		resize(WIDTH, height);

		// 移动端：窗口下移到工具栏上方（与 WndClericSpells 同口径）
		if (SPDSettings.interfaceSize() != 2) {
			offset(0, (int) (GameScene.uiCamera.height / 2 - 30 - height / 2f));
		}
	}

	private static int modeIcon(int mode) {
		switch (mode) {
			case SectArtifact.MODE_ELEC:  return ItemSpriteSheet.Icons.SECT_MODE_ELEC;
			case SectArtifact.MODE_BLAST: return ItemSpriteSheet.Icons.SECT_MODE_BLAST;
			case SectArtifact.MODE_SMOKE: return ItemSpriteSheet.Icons.SECT_MODE_SMOKE;
			default:                      return ItemSpriteSheet.Icons.SECT_MODE_DART;
		}
	}

	private static String modeName(int mode) {
		switch (mode) {
			case SectArtifact.MODE_ELEC:  return Messages.get(SectArtifact.class, "mode_elec");
			case SectArtifact.MODE_BLAST: return Messages.get(SectArtifact.class, "mode_blast");
			case SectArtifact.MODE_SMOKE: return Messages.get(SectArtifact.class, "mode_smoke");
			default:                      return Messages.get(SectArtifact.class, "mode_dart");
		}
	}

	private static float cooldown(Hero hero, int mode) {
		if (hero == null) return 0f;
		switch (mode) {
			case SectArtifact.MODE_ELEC:
				return hero.buff(SectArtifact.ElecCooldown.class) == null
						? 0f : hero.buff(SectArtifact.ElecCooldown.class).cooldown();
			case SectArtifact.MODE_BLAST:
				return hero.buff(SectArtifact.BlastCooldown.class) == null
						? 0f : hero.buff(SectArtifact.BlastCooldown.class).cooldown();
			case SectArtifact.MODE_SMOKE:
				return hero.buff(SectArtifact.SmokeCooldown.class) == null
						? 0f : hero.buff(SectArtifact.SmokeCooldown.class).cooldown();
			default:
				return 0f;
		}
	}

	private static boolean isReady(Hero hero, int mode) {
		return cooldown(hero, mode) <= 0f;
	}

	private static String cooldownText(Hero hero, int mode) {
		float cd = cooldown(hero, mode);
		if (cd <= 0f) {
			return Messages.get(SectArtifact.class, "cooldown_ready");
		}
		return Messages.get(SectArtifact.class, "cooldown_left", Math.round(cd));
	}
}

/*
 * Pixel Dungeon, Copyright (C) 2012-2015 Oleg Dolya
 * Shattered Pixel Dungeon, Copyright (C) 2014-2026 Evan Debenham
 * Warped Pixel Dungeon, Copyright (C) 2026 Gabriel Duarte Guerra (gabriwar)
 * Adapted for 虾哥地牢 from WarpedPD v26.0.4-build11391 (3d5540b7).
 * Licensed under the GNU GPL, version 3 or later. See LICENSE.txt.
 * Distributed without any warranty of merchantability or fitness.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.DamageSummary;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.HitRecord;
import com.shatteredpixel.shatteredpixeldungeon.actors.ledger.HitTrace;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Read-only page in WndHero. Adapts WarpedPD's plate, source strip and
 * expandable ledger to this game's snapshots. Only the pane owns a separate
 * camera; ordinary Noosa components do NOT translate their children.
 */
public class DamageTab extends Component {

	private static final String KEY = "windows.wndhero$damagetab.";
	static final int DEALT = 0, TAKEN = 1;
	private static final int SWITCH_H = 16, PLATE_Y = 19, PLATE_H = 34;
	private static final int LIST_Y = PLATE_Y + PLATE_H + 3, ROW_H = 18;
	private static final int GOLD = 0xF4C964, RED = 0xFF5854, GREEN = 0x7CE888;
	private static final int GREY = 0xB6B5B3, TEXT = 0xEEEEEE, BLUE = 0x7FC6FF;
	private static final int[] SHARES = {0xEAC260, 0x60A8E8, 0xC060C0, 0x797977};

	// Identity matters: a loaded record can have the same serial as a new hit.
	private static WeakReference<DamageLog> owner = new WeakReference<>(null);
	static int view = DEALT;
	private static final float[] scrolls = new float[2];
	private static final HitRecord[] opened = new HitRecord[2];

	private RedButton[] switches;
	private CleanContent plate, content;
	private ScrollPane pane;
	private DamageSummary summary;
	private final ArrayList<Row> rows = new ArrayList<>();

	private static final class Row {
		final HitRecord hit;
		final float y;
		Row(HitRecord hit, float y) { this.hit = hit; this.y = y; }
		boolean contains(float point) { return point >= y && point < y + ROW_H; }
	}

	@Override
	protected void createChildren() {
		super.createChildren();
		switches = new RedButton[2];
		for (int i = 0; i < 2; i++) {
			final int v = i;
			switches[i] = new RedButton(txt(i == DEALT ? "dealt" : "taken"), 8) {
				@Override
				protected void onClick() {
					super.onClick();
					if (view == v) return;
					keepScroll();
					view = v;
					build();
				}
			};
			switches[i].icon(cellImage(i == DEALT ? FloatingText.PHYS_DMG : FloatingText.HIT_ARM));
			add(switches[i]);
		}
		plate = new CleanContent();
		add(plate);
		content = new CleanContent();
		pane = new ScrollPane(content) {
			@Override
			protected void onTap(float x, float y, float startX, float startY) {
				if (x < 0 || x >= width() || startX < 0 || startX >= width()) return;
				for (Row row : rows) {
					if (row.contains(y) && row.contains(startY)) {
						boolean closing = opened[view] == row.hit;
						keepScroll();
						opened[view] = closing ? null : row.hit;
						// Resolve against NEW row coordinates after any older detail collapses.
						if (!closing) scrolls[view] = rows.indexOf(row) * ROW_H;
						build();
						return;
					}
				}
			}
		};
		add(pane);
	}

	@Override
	protected void layout() {
		super.layout();
		float half = (width - 2) / 2;
		switches[DEALT].setRect(x, y, half, SWITCH_H);
		switches[TAKEN].setRect(x + half + 2, y, half, SWITCH_H);
		plate.setRect(x, y + PLATE_Y, width, PLATE_H);
		if (summary != null) buildPlate(summary);
		pane.setRect(x, y + LIST_Y, width, Math.max(1, height - LIST_Y));
	}

	private void keepScroll() {
		if (summary != null && content.camera != null) scrolls[view] = content.camera.scroll.y;
	}

	@Override
	public void destroy() {
		keepScroll();
		super.destroy();
	}

	public void build() {
		Hero hero = Dungeon.hero;
		DamageLog log = hero == null ? null : hero.damageLog;
		if (owner.get() != log) {
			owner = new WeakReference<>(log);
			view = DEALT;
			scrolls[DEALT] = scrolls[TAKEN] = 0;
			opened[DEALT] = opened[TAKEN] = null;
		}
		List<HitRecord> records = log == null ? new ArrayList<HitRecord>()
				: (view == DEALT ? log.dealt() : log.taken());
		if (opened[view] != null && !records.contains(opened[view])) {
			opened[view] = null;
			scrolls[view] = 0;
		}
		for (int i = 0; i < 2; i++) {
			switches[i].textColor(i == view ? Window.TITLE_COLOR : GREY);
			switches[i].icon().alpha(i == view ? 1f : 0.6f);
		}

		content.wipe();
		rows.clear();
		int w = Math.max(1, (int) width);
		float bottom = 0;
		if (records.isEmpty()) {
			bottom = buildEmpty(w);
			scrolls[view] = 0;
		} else {
			for (HitRecord r : records) {
				rows.add(new Row(r, bottom));
				addRow(r, bottom, w);
				bottom += ROW_H;
				if (opened[view] == r) bottom = new Details(r, bottom, w).draw();
			}
			RenderedTextBlock foot = label(txt("only_last"), 5, GREY);
			foot.maxWidth(w - 6);
			foot.align(RenderedTextBlock.CENTER_ALIGN);
			place(content, foot, (w - foot.width()) / 2f, bottom + 4);
			bottom = foot.bottom() + 4;
		}
		content.setSize(w, Math.max(bottom, height - LIST_Y));
		summary = new DamageSummary(records);
		layout(); // content height precedes thumb placement, including after a collapse
		pane.scrollTo(0, Math.max(0, Math.min(scrolls[view], content.height() - pane.height())));
	}

	private void buildPlate(DamageSummary s) {
		plate.wipe();
		final float px = plate.left(), py = plate.top();
		int w = (int) plate.width();
		boolean dealt = view == DEALT;
		int edge = dealt ? 0x8E7037 : 0x8D3333;
		block(plate, px, py, w, PLATE_H, edge);
		block(plate, px + 1, py + 1, w - 2, PLATE_H - 2, 0x26231F);

		// "Worst" taken means the largest loss, not the smallest amount.
		String[] values = {
				s.landed == 0 ? "-" : number(s.average, 1),
				s.best == null ? "-" : String.valueOf(s.best.amount),
				pct(dealt ? s.crits : s.blocked), pct(dealt ? s.hits : 1 - s.hits)
		};
		String[] names = {"average", dealt ? "best" : "worst", dealt ? "crits" : "blocked",
				dealt ? "hits" : "dodged"};
		int[] colors = {TEXT, dealt ? GREEN : RED, dealt ? RED : GREEN, dealt ? TEXT : GREEN};
		float cell = w / 4f;
		for (int i = 0; i < 4; i++) {
			float mid = px + (i + 0.5f) * cell;
			if (i > 0) block(plate, px + i * cell, py + 2, 1, 14, edge);
			center(plate, fitted(values[i], 8, cell - 3, "-".equals(values[i]) ? GREY : colors[i]), mid, py + 6);
			center(plate, fitted(txt(names[i]), 5, cell - 3, GREY), mid, py + 13.5f);
		}

		// The original game also shows a total. Give it its own space, never over the tabs.
		int span = w - 8, n = s.sourceIcons.length;
		float slot = (span - 34) / 3f;
		for (int i = 0; i < n; i++) {
			float left = px + 4 + i * slot;
			putImage(plate, cellImage(s.sourceIcons[i]), left + 3.5f, py + 22, 8);
			RenderedTextBlock value = fitted(pct(s.sourceShares[i]), 6, slot - 9, SHARES[i]);
			place(plate, value, left + 8, py + 22 - value.height() / 2);
		}
		if (n == 0) place(plate, label(txt("none"), 5, GREY), px + 4, py + 19);
		RenderedTextBlock total = fitted(txt("total", s.total), 5, span - n * slot, dealt ? GOLD : 0xFFA39B);
		place(plate, total, px + w - 4 - total.width(), py + 22 - total.height() / 2);

		// Rounded cumulative endpoints leave no cracks or double counted pixels.
		block(plate, px + 4, py + 28, span, 3, n == 0 ? 0x484440 : SHARES[3]);
		int prev = 0;
		float sum = 0;
		for (int i = 0; i < n; i++) {
			sum += s.sourceShares[i];
			int end = Math.min(span, Math.round(sum * span));
			block(plate, px + 4 + prev, py + 28, end - prev, 3, SHARES[i]);
			prev = end;
		}
	}

	private void addRow(HitRecord r, float top, int w) {
		boolean open = opened[view] == r;
		float mid = top + ROW_H / 2f;
		block(content, 0, top, w - 2, ROW_H, open ? 0x484741 : rows.size() % 2 == 0 ? 0x393A34 : 0x41423A);
		block(content, 0, top, w - 2, 1, 0x252620);
		for (int i = 0; i < 3; i++) {
			if (open) block(content, 1 + i, mid - 1 + i, 5 - 2 * i, 1, Window.TITLE_COLOR);
			else block(content, 2 + i, mid - 2 + i, 1, 5 - 2 * i, GREY);
		}
		block(content, 7, top + 2, 14, 14, open ? (view == DEALT ? 0x8E7037 : 0x8D3333) : 0x686962);
		block(content, 8, top + 3, 12, 12, 0x262722);
		Image sprite = portrait(r);
		putImage(content, sprite != null ? sprite : cellImage(r.icon), 14, mid, 12);

		boolean miss = r.outcome == HitRecord.MISS;
		int color = miss ? GREY : view == DEALT ? GREEN : RED;
		RenderedTextBlock num = fitted(miss ? txt("missed") : String.valueOf(r.amount), miss ? 6 : 8, 30, color);
		float right = w - 4 - num.width();
		place(content, num, right, mid - num.height() / 2);
		if (!miss) {
			if (sprite != null) putImage(content, cellImage(r.icon), (right -= 9) + 3.5f, mid, 8);
			if (r.crit) putImage(content, cellImage(FloatingText.CRIT), (right -= 9) + 3.5f, mid, 8);
			if (r.kill) putImage(content, Icons.get(Icons.SKULL), (right -= 10) + 4, mid, 8);
		}
		RenderedTextBlock name = fitted(displayName(r), 6, right - 25, open ? 0xFFFFFF : TEXT);
		place(content, name, 24, mid - name.height() / 2);
	}

	private float buildEmpty(int w) {
		Image icon = cellImage(view == DEALT ? FloatingText.PHYS_DMG : FloatingText.HIT_ARM);
		icon.scale.set(2);
		icon.alpha(0.35f);
		RenderedTextBlock t = label(txt(view == DEALT ? "empty_dealt" : "empty_taken"), 6, GREY);
		t.maxWidth(w - 12);
		t.align(RenderedTextBlock.CENTER_ALIGN);
		float top = Math.max(2, (height - LIST_Y - icon.height() - 5 - t.height()) / 2);
		putImage(content, icon, w / 2f, top + icon.height() / 2, 16);
		place(content, t, (w - t.width()) / 2, top + icon.height() + 5);
		return t.bottom() + 2;
	}

	/** One dynamic-height disclosure. All numbers come from this record alone. */
	private final class Details {
		private final HitRecord r;
		private final HitTrace t;
		private final int w;
		private float line;
		Details(HitRecord hit, float top, int width) {
			r = hit;
			t = hit.trace;
			w = width;
			line = top;
		}

		float draw() {
			float top = line;
			ColorBlock bg = block(content, 0, top, w - 2, 1, 0x25221F);
			ColorBlock rule = block(content, 3, top, 1, 1, r.dealt ? 0x927239 : 0x903636);
			line += 2;
			boolean miss = r.outcome == HitRecord.MISS;
			if (r.rolled || (t != null && t.reason == HitTrace.FORCED)) {
				section("check");
				if (t != null) {
					if (t.dice) {
						pair(txt("accuracy"), number(t.accuracy, 2));
						if (t.aim != 1) pair(txt("aim"), "x" + number(t.aim, 2), GOLD);
						pair(txt("roll", number(t.accMax, 2)), number(t.accRoll, 2));
						pair(txt("evasion"), number(t.evasion, 2));
						pair(txt("roll", number(t.defMax, 2)), number(t.defRoll, 2));
						if (t.chanceRoll >= 0) {
							pair(txt(t.reason == HitTrace.STREAK ? "streak" : "snake"), pct(t.chance), GOLD);
							pair(txt("draw"), number(t.chanceRoll * 100, 2) + "%");
						}
						if (t.snowRoll >= 0) pair(txt("snow"), number(t.snowRoll, 2), BLUE);
						if (t.slipRoll >= 0) pair(txt("slip"), number(t.slipRoll, 2), BLUE);
					}
				}
				boolean good = r.dealt != miss;
				String title = txt("verdict");
				if (t != null) {
					switch (t.reason) {
						case HitTrace.FORCED: title = txt("forced"); break;
						case HitTrace.EVADED: title = txt("evaded"); break;
						case HitTrace.SPECIAL: title = txt("special"); break;
						case HitTrace.AMBUSH: title = txt("ambush"); break;
						case HitTrace.PUNCH: title = txt("punch"); break;
						case HitTrace.NORMAL:
							if (t.dice) title = txt("chance", pct(t.chance));
							break;
					}
				}
				divider();
				pair(title, txt(miss ? "missed" : "hit"), good ? GREEN : RED);
			}
			if (!miss) {
				section("damage");
				if (t != null && t.strike) {
					pair(txt("initial"), String.valueOf(t.raw));
					if (t.critFactor > 0) {
						pair(txt("crit") + " x" + number(t.critFactor, 2), change(t.beforeCrit, t.afterCrit), GOLD);
					}
					if (t.raw != t.preDefense || t.critFactor > 0) pair(txt("before"), String.valueOf(t.preDefense));
					if (t.postDefense != t.preDefense) pair(txt("def_proc"), String.valueOf(t.postDefense));
					if (t.bypass) pair(txt("armor"), txt("bypass"), GOLD);
					else if (t.fullBlock) pair(txt("armor"), txt("full"), BLUE);
					else if (t.postDefense >= 0 && (t.rawArmor != 0 || t.armor != 0)) {
						pair(txt("armor"), t.rawArmor == t.armor ? String.valueOf(t.armor) : change(t.rawArmor, t.armor), BLUE);
						pair(txt("after_armor"), String.valueOf(t.afterArmor));
					}
					if (t.packet != t.afterArmor || t.packet != r.amount) pair(txt("packet"), String.valueOf(t.packet));
				}
				if (r.kind == HitRecord.DOT) pair(txt("dot"), r.ticks > 1 ? "x" + r.ticks : displayName(r));
				if (r.armorCut > 0) pair(txt("net_loss"), String.valueOf(r.armorCut), BLUE);
				divider();
				pair(txt("sum"), String.valueOf(r.amount), r.dealt ? GREEN : RED);
			}
			section("result");
			pair(txt(r.dealt ? "target" : "source"), displayName(r));
			if (r.shieldBefore != 0 || r.shieldAfter != 0)
				pair(txt("shield"), change(r.shieldBefore, r.shieldAfter), BLUE);
			pair(txt("health"), change(r.hpBefore, r.hpAfter) + " / " + r.hpMax, r.kill ? RED : TEXT);
			String status = r.kill ? txt(r.dealt ? "kill" : "death") : "";
			if (r.crit) status = txt("crit") + (status.isEmpty() ? "" : "  " + status);
			pair(txt("turn_depth", String.valueOf(r.turn), r.depth), status, GOLD);
			line += 3;
			bg.size(w - 2, line - top);
			rule.size(1, line - top);
			return line;
		}

		private void pair(String key, String value) { pair(key, value, TEXT); }

		private void pair(String key, String value, int color) {
			RenderedTextBlock k = label(key, 6, 0xD2CFCA);
			RenderedTextBlock v = value.isEmpty() ? null : label(value, 6, color);
			boolean split = v != null && k.width() + v.width() + 4 > w - 17;
			if (k.width() > w - 17) k.maxWidth(w - 17);
			block(content, 8, line + 3, 1, 1, 0x797672);
			place(content, k, 11, line);
			float end = k.bottom();
			if (v != null) {
				if (v.width() > w - 17) {
					v.maxWidth(w - 17);
					if (v.width() > w - 17) {
						v.destroy();
						v = fitted(value, 5, w - 17, color);
					}
				}
				place(content, v, w - 6 - v.width(), split ? end + 2 : line);
				end = Math.max(end, v.bottom());
			}
			line = Math.max(line + 8, end + 2);
		}

		private void section(String key) {
			RenderedTextBlock title = label(txt(key), 6, Window.TITLE_COLOR);
			place(content, title, 7, line + 2);
			block(content, title.right() + 4, title.top() + title.height() / 2, w - 10 - title.right(), 1, 0x716534);
			line = title.bottom() + 4;
		}

		private void divider() {
			block(content, 7, line, w - 13, 1, 0x534F48);
			line += 3;
		}
	}

	private static String change(int from, int to) {
		// ASCII is available even when the selected pixel font lacks U+2192.
		return from + " > " + to;
	}

	private static String pct(float value) {
		return DamageSummary.known(value) ? DamageSummary.percent(value) + "%" : "-";
	}

	private static String number(float value, int places) {
		if (value == (int) value) return String.valueOf((int) value);
		return String.format(Locale.ROOT, places == 1 ? "%.1f" : "%.2f", value);
	}

	private static String displayName(HitRecord r) {
		return r.name == null || r.name.trim().isEmpty() ? "?" : r.name.replace('\n', ' ').replace('\r', ' ');
	}

	private static RenderedTextBlock label(String s, int size, int color) {
		RenderedTextBlock t = PixelScene.renderTextBlock(s, size);
		if (s.indexOf('_') >= 0) t.setHightlighting(false);
		t.hardlight(color);
		return t;
	}

	private static RenderedTextBlock fitted(String s, int size, float room, int color) {
		RenderedTextBlock t = label(s, size, color);
		while (t.width() > room && size > 5) {
			t.destroy();
			t = label(s, --size, color);
		}
		if (t.width() > room) {
			int end = Math.min(30, s.codePointCount(0, s.length()));
			do {
				t.text(s.substring(0, s.offsetByCodePoints(0, --end)) + "...");
			} while (end > 0 && t.width() > room);
			t.hardlight(color);
		}
		return t;
	}

	private static void place(Component parent, RenderedTextBlock t, float left, float top) {
		t.setPos(left, top);
		PixelScene.align(t);
		parent.add(t);
	}

	private static void center(Component parent, RenderedTextBlock t, float cx, float cy) {
		place(parent, t, cx - t.width() / 2, cy - t.height() / 2);
	}

	private static ColorBlock block(Component parent, float x, float y, float w, float h, int rgb) {
		if (w <= 0 || h <= 0) return null;
		ColorBlock b = new ColorBlock(w, h, 0xFF000000 | rgb);
		b.x = x;
		b.y = y;
		PixelScene.align(b);
		parent.add(b);
		return b;
	}

	private static void putImage(Component parent, Image img, float cx, float cy, float max) {
		float side = Math.max(img.width(), img.height());
		if (side > max) img.scale.set(max / side);
		img.x = cx - img.width() / 2;
		img.y = cy - img.height() / 2;
		PixelScene.align(img);
		parent.add(img);
	}

	private static Image portrait(HitRecord r) {
		int[] f = r.crop;
		String sheet = r.portrait;
		if (f == null || f.length != 4 || sheet == null || sheet.length() > 180 || sheet.contains("..")
				|| !sheet.matches("sprites/[A-Za-z0-9_./-]+\\.png") || !Gdx.files.internal(sheet).exists()
				|| f[0] < 0 || f[1] < 0 || f[2] < 1 || f[3] < 1) return null;
		Image img = new Image(sheet);
		if (f[0] > img.texture.width - f[2] || f[1] > img.texture.height - f[3]) {
			img.destroy();
			return null;
		}
		img.frame(f[0], f[1], f[2], f[3]);
		return img;
	}

	private static Image cellImage(int index) {
		Image img = new Image(Assets.Effects.TEXT_ICONS);
		if (FloatingText.iconFilm.get(index) == null) index = FloatingText.PHYS_DMG;
		img.frame(FloatingText.iconFilm.get(index));
		return img;
	}

	private static String txt( String key, Object... args ){
		return Messages.get( (Class<?>)null, KEY + key, args );
	}

	/** 可销毁子成员的容器：重建前 destroy 掉旧行，避免相机/纹理泄漏。 */
	private static class CleanContent extends Component {
		void wipe(){
			if (members != null){
				for (Gizmo g : members){
					if (g != null){
						g.destroy();
					}
				}
			}
			clear();
		}
	}
}

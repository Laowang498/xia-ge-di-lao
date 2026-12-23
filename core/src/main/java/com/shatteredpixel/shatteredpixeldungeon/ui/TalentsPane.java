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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public class TalentsPane extends ScrollPane {

	ArrayList<TalentTierPane> panes = new ArrayList<>();
	ArrayList<ColorBlock> separators = new ArrayList<>();

	ColorBlock sep;
	ColorBlock blocker;
	RenderedTextBlock blockText;

	public TalentsPane( TalentButton.Mode mode ) {
		this( mode, Dungeon.hero.talents );
	}

	public TalentsPane( TalentButton.Mode mode, ArrayList<LinkedHashMap<Talent, Integer>> talents ) {
		super(new Component());

		Ratmogrify.useRatroicEnergy = Dungeon.hero != null && Dungeon.hero.armorAbility instanceof Ratmogrify;

		//第四阶（护甲主动技天赋）的名单只在「用王冠赋能 / 读档」时注入；若某条路径漏了，
		//这一层就是空的，下面 `talents.get(i).isEmpty()` 会把整行默默跳过。
		//这里按需补一次（initArmorTalents 现在是 putIfAbsent，不会清掉已投入的点数）。
		if (Dungeon.hero != null && Dungeon.hero.armorAbility != null
				&& talents == Dungeon.hero.talents
				&& (talents.size() < Talent.MAX_TALENT_TIERS || talents.get(3).isEmpty())){
			Talent.initArmorTalents(Dungeon.hero);
		}

		int tiersAvailable = 1;

		if (mode == TalentButton.Mode.INFO){
			if (!Badges.isUnlocked(Badges.Badge.LEVEL_REACHED_1)){
				tiersAvailable = 1;
			} else if (!Badges.isUnlocked(Badges.Badge.LEVEL_REACHED_2) || !Badges.isUnlocked(Badges.Badge.BOSS_SLAIN_2)){
				tiersAvailable = 2;
			} else if (!Badges.isUnlocked(Badges.Badge.BOSS_SLAIN_4)){
				tiersAvailable = 3;
			} else {
				tiersAvailable = Talent.MAX_TALENT_TIERS;
			}
			//2026-10-25：英雄本人已经拿到护甲主动技时，第四阶（主动技天赋）一律显示。
			//原判据只看徽章（要打过第 4 个 BOSS），自己的 T4 会被整行藏掉。
			if (Dungeon.hero != null && Dungeon.hero.armorAbility != null){
				tiersAvailable = Math.max(tiersAvailable, Talent.MAX_TALENT_TIERS);
			}
		} else {
			while (tiersAvailable < Talent.MAX_TALENT_TIERS
					&& Dungeon.hero.lvl+1 >= Talent.tierLevelThresholds[tiersAvailable+1]){
				tiersAvailable++;
			}
			if (tiersAvailable > 2 && Dungeon.hero.subClass == HeroSubClass.NONE){
				tiersAvailable = 2;
			} else if (tiersAvailable > 3 && Dungeon.hero.armorAbility == null){
				tiersAvailable = 3;
			}
		}

		tiersAvailable = Math.min(tiersAvailable, talents.size());

		for (int i = 0; i < Math.min(tiersAvailable, talents.size()); i++){
			if (talents.get(i).isEmpty()) continue;

			TalentTierPane pane = new TalentTierPane(talents.get(i), i+1, mode);
			panes.add(pane);
			content.add(pane);

			ColorBlock sep = new ColorBlock(0, 1, 0xFF000000);
			separators.add(sep);
			content.add(sep);
		}

		sep = new ColorBlock(0, 1, 0xFF000000);
		content.add(sep);

		blocker = new ColorBlock(0, 0, 0xFF222222);
		content.add(blocker);

		if (tiersAvailable == 1) {
			blockText = PixelScene.renderTextBlock(Messages.get(this, "unlock_tier2"), 6);
			content.add(blockText);
		} else if (tiersAvailable == 2) {
			blockText = PixelScene.renderTextBlock(Messages.get(this, "unlock_tier3"), 6);
			content.add(blockText);
		} else if (tiersAvailable == 3) {
			blockText = PixelScene.renderTextBlock(Messages.get(this, "unlock_tier4"), 6);
			content.add(blockText);
		} else {
			blockText = null;
		}

		for (int i = panes.size()-1; i >= 0; i--){
			content.bringToFront(panes.get(i));
		}
	}

	@Override
	protected void layout() {
		super.layout();

		float top = 0;
		for (int i = 0; i < panes.size(); i++){
			top += 2;
			panes.get(i).setRect(x, top, width, 0);
			top = panes.get(i).bottom();

			separators.get(i).x = 0;
			separators.get(i).y = top + 2;
			separators.get(i).size(width, 1);

			top += 3;

		}

		float bottom;
		if (blockText != null) {
			bottom = Math.max(height, top + 20);

			blocker.x = 0;
			blocker.y = top;
			blocker.size(width, bottom - top);

			blockText.maxWidth((int) width);
			blockText.align(RenderedTextBlock.CENTER_ALIGN);
			blockText.setPos((width - blockText.width()) / 2f, blocker.y + (bottom - blocker.y - blockText.height()) / 2);
		} else {
			bottom = Math.max(height, top);

			blocker.visible = false;
		}

		content.setSize(width, bottom);
	}

	public static class TalentTierPane extends Component {

		private int tier;
		//本层天赋表（用于判断是否仍有可加点的天赋，避免额外天赋点导致死循环）
		private LinkedHashMap<Talent, Integer> tierTalents;

		public RenderedTextBlock title;
		ArrayList<TalentButton> buttons;

		ArrayList<Image> stars = new ArrayList<>();
		IconButton random;

		public TalentTierPane(LinkedHashMap<Talent, Integer> talents, int tier, TalentButton.Mode mode){
			super();

			this.tier = tier;
			this.tierTalents = talents;

			title = PixelScene.renderTextBlock(Messages.titleCase(Messages.get(TalentsPane.class, "tier", tier)), 9);
			title.hardlight(Window.TITLE_COLOR);
			add(title);

			if (mode == TalentButton.Mode.UPGRADE) {
				setupStars();
				if (Dungeon.hero.talentPointsAvailable(tier) > 0 && hasUpgradableTalent()){

					random = new IconButton(Icons.SHUFFLE.get()){
						@Override
						protected void onClick() {
							super.onClick();
							GameScene.show(new WndOptions(
									Icons.SHUFFLE.get(),
									Messages.get(TalentsPane.class, "random_title"),
									Messages.get(TalentsPane.class, "random_sure"),
									Messages.get(TalentsPane.class, "random_yes"),
									Messages.get(TalentsPane.class, "random_one"),
									Messages.get(TalentsPane.class, "random_no")) {
								@Override
								protected void onSelect(int index) {
									super.onSelect(index);
									//safety check to ensure previous UI is still there
									if (TalentTierPane.this.parent == null){
										return;
									}
									if (index == 0 || index == 1){
										//仅在本层仍有可加点的天赋时才随机；额外天赋点（强化石/启迪圣典/灵感药剂等）
										//可能使 available>0 而全层天赋已满，若不判空会 while 死循环导致游戏卡死。
										ArrayList<TalentButton> upgradable = new ArrayList<>();
										for (TalentButton button : buttons){
											if (Dungeon.hero.pointsInTalent(button.talent) < button.talent.maxPoints()){
												upgradable.add(button);
											}
										}
										//guard 为兜底上限，防止任何意外情况下的无限循环
										int guard = 0;
										while (!upgradable.isEmpty()
												&& Dungeon.hero.talentPointsAvailable(tier) > 0
												&& guard++ < 500){
											TalentButton button = Random.element(upgradable);
											button.upgradeTalent();
											if (Dungeon.hero.pointsInTalent(button.talent) >= button.talent.maxPoints()){
												upgradable.remove(button);
											}
											if (index == 1){
												break;
											}
										}
										setupStars();
										TalentTierPane.this.layout();
									}
								}
							});
						};

						@Override
						public void update() {
							if (Dungeon.hero.lvl >= 3 && Statistics.qualifiedForRandomVictoryBadge){
								icon.tint(1, 1, 1, (float)Math.abs(Math.cos(1.5f*Math.PI*Game.timeTotal)/2f));
							}
							super.update();
						}
					};
					add(random);
				}
			}

			buttons = new ArrayList<>();
			for (Talent talent : talents.keySet()){
				TalentButton btn = new TalentButton(tier, talent, talents.get(talent), mode){
					@Override
					public void upgradeTalent() {
						super.upgradeTalent();
						if (parent != null) {
							setupStars();
							TalentTierPane.this.layout();
						}
					}
				};
				//蜕变选择：未投入天赋点的天赋置灰且不可点击（避免蜕变后新天赋 0 点、完全无法使用）
				if (mode == TalentButton.Mode.METAMORPH_CHOOSE && talents.get(talent) <= 0){
					btn.enable(false);
				}
				buttons.add(btn);
				add(btn);
			}

		}

		private void setupStars(){
			if (!stars.isEmpty()){
				for (Image im : stars){
					im.killAndErase();
				}
				stars.clear();
			}

			int totStars = Talent.tierLevelThresholds[tier+1] - Talent.tierLevelThresholds[tier] + Dungeon.hero.bonusTalentPoints(tier);
			int openStars = Dungeon.hero.talentPointsAvailable(tier);
			int usedStars = Dungeon.hero.talentPointsSpent(tier);
			for (int i = 0; i < totStars; i++){
				Image im = new Speck().image(Speck.STAR);
				stars.add(im);
				add(im);
				if (i >= openStars && i < (openStars + usedStars)){
					im.tint(0.75f, 0.75f, 0.75f, 0.9f);
				} else if (i >= (openStars + usedStars)){
					im.tint(0f, 0f, 0f, 0.9f);
				}
			}

			//无可加点天赋时同样移除「随机」按钮（额外天赋点导致 openStars>0 但全层已满的情况）
			if (random != null && (openStars == 0 || !hasUpgradableTalent())){
				random.killAndErase();
				random.destroy();
				random = null;
			}
		}

		/** 本层是否仍有可继续加点的天赋（未达 maxPoints） */
		private boolean hasUpgradableTalent(){
			if (tierTalents == null || Dungeon.hero == null){
				return false;
			}
			for (Talent t : tierTalents.keySet()){
				if (Dungeon.hero.pointsInTalent(t) < t.maxPoints()){
					return true;
				}
			}
			return false;
		}

		@Override
		protected void layout() {
			super.layout();

			int regStars = Talent.tierLevelThresholds[tier+1] - Talent.tierLevelThresholds[tier];

			float titleWidth = title.width();
			titleWidth += 2 + Math.min(stars.size(), regStars)*6;
			title.setPos(x + (width - titleWidth)/2f, y);

			float left = title.right() + 2;

			float starTop = title.top();
			if (regStars < stars.size()) starTop -= 2;

			for (Image star : stars){
				star.x = left;
				star.y = starTop;
				PixelScene.align(star);
				left += 6;
				regStars--;
				if (regStars == 0){
					starTop += 6;
					left = title.right() + 2;
				}
			}

			if (random != null){
				random.setRect(width - 16, y-2, 16, 14);
			}

			//一行能放下的按钮数（宽度含 2px 间隔）。骑士 T3 有 10 个天赋，单行会超出窗口，
			//超过容量时自动换行成网格，避免按钮互相重叠/被裁掉。
			int perRow = Math.max(1, (int)((width + 2) / (TalentButton.WIDTH + 2)));
			//能一行排开就一行（用户口径：剑仙 T3 六个天赋要一行，不要两行）。
			//按 2px 间隔只算得下 5 个，此时允许不留间隔铺满整行。
			if (buttons.size() > perRow && buttons.size() * TalentButton.WIDTH <= width){
				perRow = buttons.size();
			}
			if (buttons.size() <= perRow){
				float gap = (width - buttons.size()*TalentButton.WIDTH)/(buttons.size()+1);
				left = x + gap;
				for (TalentButton btn : buttons){
					btn.setPos(left, title.bottom() + 4);
					PixelScene.align(btn);
					left += btn.width() + gap;
				}
				height = buttons.get(0).bottom() - y;
			} else {
					float top = title.bottom() + 4;
					//多行时按「行数优先」均分：6 个天赋排 3+3，而不是 5+1。
					//每行内部沿用单行的动态间距，让图标像其它职业专精页一样铺开，
					//而不是挤在中间（用户反馈的「排版不正确」）。
					int rowCountTotal = (buttons.size() + perRow - 1) / perRow;
					int perRowBalanced = (buttons.size() + rowCountTotal - 1) / rowCountTotal;
					int idx = 0;
					while (idx < buttons.size()){
						int rowCount = Math.min(perRowBalanced, buttons.size() - idx);
						float gap = (width - rowCount*TalentButton.WIDTH) / (rowCount + 1f);
						if (gap < 2) gap = 2;
						float rowX = x + gap;
						for (int i = 0; i < rowCount; i++){
							TalentButton btn = buttons.get(idx + i);
							btn.setPos(rowX, top);
							PixelScene.align(btn);
							rowX += btn.width() + gap;
						}
						idx += rowCount;
						top += TalentButton.HEIGHT + 4;
					}
					height = top - 4 - y;
				}

		}

	}
}

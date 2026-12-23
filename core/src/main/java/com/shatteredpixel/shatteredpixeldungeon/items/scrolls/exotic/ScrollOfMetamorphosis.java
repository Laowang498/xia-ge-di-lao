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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Transmuting;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;

public class ScrollOfMetamorphosis extends ExoticScroll {
	
	{
		icon = ItemSpriteSheet.Icons.SCROLL_METAMORPH;

		talentFactor = 2f;
	}

	protected static boolean identifiedByUse = false;

	/**
	 * 蜕变秘卷的跨职业候选池（白名单）。
	 *
	 * 口径（2026-11-16）：只放「任何职业拿到后都有实际效果」的天赋；
	 * 依赖职业专属神器/主动技入口/专属资源的天赋一律不进池子，避免"变出来却不生效"。
	 * 白名单外的职业天赋（含原版职业 T1~T3 与全部自定义职业天赋）都不会出现在候选里。
	 *
	 * 审计要点：
	 *  - 食物/药水/卷轴通用收益：HEARTY_MEAL、EMPOWERING_MEAL、SATIATED_SPELLS（非牧师给护盾兜底）等；
	 *  - 通用战斗数值：IRON_WILL、AGGRESSIVE_BARRIER、PRECISE_ASSAULT（非决斗家有附伤兜底）等；
	 *  - 通用探索/投掷：WIDE_SEARCH、Z_RETURN、DEADLY_FOLLOWUP 等；
	 *    注意 FOLLOWUP_STRIKE 已排除：其触发强制要求 SpiritBow.SpiritArrow（女猎手专属弓），
	 *    其他职业即使获得天赋也无法触发副箭。
	 *    K_ENERGY_ABSORB / K_ARMOR_BOOST 也排除：骑士护盾 Buff 只在拥有
	 *    K_SHIELD/K_CHARGE 时创建，单独拿到这两项没有任何护盾可吸收/加成。
	 *  - 自定义职业天赋：均经 isClassOrMeta 放行，且效果本身不依赖专属神器/专属按钮。
	 *  - 原版职业天赋：只保留有「非本职业兜底」或纯通用 Hook 的条目；
	 *    例如 SUNRAY（非牧师法杖命中致盲）、BLESS（非牧师友军命中/闪避加成）、
	 *    DIVINE_SENSE（非牧师法杖/神器触发灵视）、CLEANSE（非牧师法杖/神器概率净化）、
	 *    RECALL_INSCRIPTION（非牧师符文石概率返还）。
	 *  - 明确排除：LIGHT_READING（只强化牧师圣典）、盗贼暗影斗篷（LIGHT_CLOAK）、
	 *    决斗家破绽链（PATIENT_STRIKE/LIQUID_AGILITY/LETHAL_HASTE）、
	 *    剑仙本命主剑/主动技、亡灵诅咒/黑暗法杖、狂热血色领域/宗门神器、
	 *    元素之石/元素魔杖等。
	 */
	private static final Set<Talent> CROSS_CLASS_TALENTS = new HashSet<>(Arrays.asList(
			// ---- Tier 1 ----
			Talent.HEARTY_MEAL, Talent.VETERANS_INTUITION, Talent.PROVOKED_ANGER, Talent.IRON_WILL,
			Talent.EMPOWERING_MEAL, Talent.SCHOLARS_INTUITION, Talent.LINGERING_MAGIC, Talent.BACKUP_BARRIER,
			Talent.CACHED_RATIONS, Talent.THIEFS_INTUITION, Talent.SUCKER_PUNCH, Talent.PROTECTIVE_SHADOWS,
			Talent.NATURES_BOUNTY, Talent.SURVIVALISTS_INTUITION, Talent.NATURES_AID,
			Talent.STRENGTHENING_MEAL, Talent.ADVENTURERS_INTUITION, Talent.AGGRESSIVE_BARRIER,
			Talent.SATIATED_SPELLS, Talent.HOLY_INTUITION, Talent.SEARING_LIGHT, Talent.SHIELD_OF_LIGHT,
			Talent.SM_BULLY, Talent.SM_POTATO, Talent.SM_VITALITY, Talent.SM_WEAPONRY,
			Talent.NC_FEAR_GROWTH, Talent.NC_RAVEN_SIGHT,
			Talent.Z_GORGE, Talent.Z_RETURN, Talent.Z_BLEED_WOE,
			Talent.EF_FLIGHT, Talent.EF_FIVE_ELEMENTS, Talent.EF_REGROWTH, Talent.EF_VEGGIE,
			Talent.K_CHIVALRY, Talent.K_ARMOR_MASTERY, Talent.K_FEARLESS, Talent.K_SWORD_MASTERY,
			Talent.JX_WEAPON_MASTERY, Talent.JX_PARRY, Talent.JX_TRANSMUTE,
			// ---- Tier 2 ----
			Talent.IRON_STOMACH, Talent.LIQUID_WILLPOWER, Talent.RUNIC_TRANSFERENCE,
			Talent.LETHAL_MOMENTUM, Talent.IMPROVISED_PROJECTILES,
			Talent.ENERGIZING_MEAL, Talent.INSCRIBED_POWER, Talent.WAND_PRESERVATION,
			Talent.ARCANE_VISION, Talent.SHIELD_BATTERY,
			Talent.MYSTICAL_MEAL, Talent.INSCRIBED_STEALTH, Talent.WIDE_SEARCH,
			Talent.SILENT_STEPS, Talent.ROGUES_FORESIGHT,
			Talent.INVIGORATING_MEAL, Talent.LIQUID_NATURE, Talent.REJUVENATING_STEPS,
			Talent.HEIGHTENED_SENSES, Talent.DURABLE_PROJECTILES,
			Talent.FOCUSED_MEAL, Talent.SWIFT_EQUIP, Talent.ENLIGHTENING_MEAL,
			Talent.RECALL_INSCRIPTION, Talent.SUNRAY, Talent.DIVINE_SENSE, Talent.BLESS,
			Talent.WEAPON_RECHARGING,
			Talent.SM_STRONG, Talent.SM_FEARLESS, Talent.SM_VANGUARD, Talent.SM_SLEDGE,
			Talent.NC_MALIGN_SPREAD, Talent.NC_SHADOW_STEP, Talent.NC_CHARLIES_WHISPER, Talent.NC_WHISPERS,
			Talent.Z_BLOOD_SHIELD, Talent.Z_EXSANGUINE,
			Talent.EF_BLOOM, Talent.EF_JUNGLE, Talent.EF_NECTAR,
			Talent.K_SHIELD, Talent.K_REPAIRMAN,
			Talent.K_CHARGE,
			Talent.JX_MEDITATION, Talent.JX_CALM_MIND,
			// ---- Tier 3（自定义职业无职业 T3，候选只有原版 12 项）----
			Talent.HOLD_FAST, Talent.STRONGMAN,
			Talent.DESPERATE_POWER, Talent.ALLY_WARP,
			Talent.ENHANCED_RINGS,
			Talent.POINT_BLANK, Talent.SEER_SHOT,
			Talent.PRECISE_ASSAULT, Talent.DEADLY_FOLLOWUP, Talent.CLEANSE
	));
	
	@Override
	public void doRead() {
		if (!isKnown()) {
			identify();
			curItem = detach(curUser.belongings.backpack);
			identifiedByUse = true;
		} else {
			identifiedByUse = false;
		}
		GameScene.show(new WndMetamorphChoose());
	}

	public static void onMetamorph( Talent oldTalent, Talent newTalent ){
		if (curItem instanceof ScrollOfMetamorphosis) {
			((ScrollOfMetamorphosis) curItem).readAnimation();
			Sample.INSTANCE.play(Assets.Sounds.READ);
		}
		curUser.sprite.emitter().start(Speck.factory(Speck.CHANGE), 0.2f, 10);
		Transmuting.show(curUser, oldTalent, newTalent);

		if (Dungeon.hero.hasTalent(newTalent)) {
			Talent.onTalentUpgraded(Dungeon.hero, newTalent);
		}
	}

	private void confirmCancelation( Window chooseWindow, boolean byID ) {
		GameScene.show( new WndOptions(new ItemSprite(this),
				Messages.titleCase(name()),
				byID ? Messages.get(InventoryScroll.class, "warning") : Messages.get(ScrollOfMetamorphosis.class, "cancel_warn"),
				Messages.get(InventoryScroll.class, "yes"),
				Messages.get(InventoryScroll.class, "no") ) {
			@Override
			protected void onSelect( int index ) {
				switch (index) {
					case 0:
						curUser.spendAndNext( TIME_TO_READ );
						identifiedByUse = false;
						chooseWindow.hide();
						break;
					case 1:
						//do nothing
						break;
				}
			}
			public void onBackPressed() {}
		} );
	}

	public static class WndMetamorphChoose extends Window {

		public static WndMetamorphChoose INSTANCE;

		TalentsPane pane;

		public WndMetamorphChoose(){
			super();

			INSTANCE = this;

			float top = 0;

			IconTitle title = new IconTitle( curItem );
			title.color( TITLE_COLOR );
			title.setRect(0, 0, 120, 0);
			add(title);

			top = title.bottom() + 2;

			RenderedTextBlock text = PixelScene.renderTextBlock(Messages.get(ScrollOfMetamorphosis.class, "choose_desc"), 6);
			text.maxWidth(120);
			text.setPos(0, top);
			add(text);

			top = text.bottom() + 2;

			ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
			Talent.initClassTalents(Dungeon.hero.heroClass, talents, Dungeon.hero.metamorphedTalents);

			for (LinkedHashMap<Talent, Integer> tier : talents){
				for (Talent talent : tier.keySet()){
					tier.put(talent, Dungeon.hero.pointsInTalent(talent));
				}
			}

			pane = new TalentsPane(TalentButton.Mode.METAMORPH_CHOOSE, talents);
			add(pane);
			pane.setPos(0, top);
			pane.setSize(120, pane.content().height());
			resize((int)pane.width(), (int)pane.bottom());
			pane.setPos(0, top);
		}

		@Override
		public void hide() {
			super.hide();
			INSTANCE = null;
		}

		@Override
		public void onBackPressed() {

			if (identifiedByUse){
				((ScrollOfMetamorphosis)curItem).confirmCancelation(this, true);
			} else {
				super.onBackPressed();
			}
		}

		@Override
		public void offset(int xOffset, int yOffset) {
			super.offset(xOffset, yOffset);
			pane.setPos(pane.left(), pane.top()); //triggers layout
		}
	}

	public static class WndMetamorphReplace extends Window {

		public static WndMetamorphReplace INSTANCE;

		public Talent replacing;
		public int tier;
		LinkedHashMap<Talent, Integer> replaceOptions;

		//for window restoring
		public WndMetamorphReplace(){
			super();

			if (INSTANCE != null){
				replacing = INSTANCE.replacing;
				tier = INSTANCE.tier;
				replaceOptions = INSTANCE.replaceOptions;
				INSTANCE = this;
				setup(replacing, tier, replaceOptions);
			} else {
				hide();
			}
		}

		public WndMetamorphReplace(Talent replacing, int tier){
			super();

			if (!identifiedByUse && curItem instanceof ScrollOfMetamorphosis) {
				curItem.detach(curUser.belongings.backpack);
			}
			identifiedByUse = false;

			INSTANCE = this;

			this.replacing = replacing;
			this.tier = tier;

			LinkedHashMap<Talent, Integer> options = new LinkedHashMap<>();
			Set<Talent> curTalentsAtTier = Dungeon.hero.talents.get(tier-1).keySet();

			for (HeroClass cls : HeroClass.values()){

				ArrayList<LinkedHashMap<Talent, Integer>> clsTalents = new ArrayList<>();
				Talent.initClassTalents(cls, clsTalents);

				Set<Talent> clsTalentsAtTier = clsTalents.get(tier-1).keySet();
				//白名单：只保留确认「任意职业拿到后都有实际效果」的天赋（见 CROSS_CLASS_TALENTS）
				for (Talent talent : clsTalentsAtTier.toArray(new Talent[0])){
					if (!CROSS_CLASS_TALENTS.contains(talent)){
						clsTalentsAtTier.remove(talent);
					}
				}
				boolean replacingIsInSet = false;
				for (Talent talent : clsTalentsAtTier.toArray(new Talent[0])){
					if (talent == replacing){
						replacingIsInSet = true;
						break;
					} else {
						if (curTalentsAtTier.contains(talent)){
							clsTalentsAtTier.remove(talent);
						}
					}
				}
				if (!replacingIsInSet && !clsTalentsAtTier.isEmpty()) {
					options.put(Random.element(clsTalentsAtTier), Dungeon.hero.pointsInTalent(replacing));
				}
			}

			replaceOptions = options;
			setup(replacing, tier, options);
		}

		private void setup(Talent replacing, int tier, LinkedHashMap<Talent, Integer> replaceOptions){
			float top = 0;

			IconTitle title = new IconTitle( curItem );
			title.color( TITLE_COLOR );
			title.setRect(0, 0, 120, 0);
			add(title);

			top = title.bottom() + 2;

			RenderedTextBlock text = PixelScene.renderTextBlock(Messages.get(ScrollOfMetamorphosis.class, "replace_desc"), 6);
			text.maxWidth(120);
			text.setPos(0, top);
			add(text);

			top = text.bottom() + 2;

			TalentsPane.TalentTierPane optionsPane = new TalentsPane.TalentTierPane(replaceOptions, tier, TalentButton.Mode.METAMORPH_REPLACE);
			add(optionsPane);
			optionsPane.title.text(" ");
			optionsPane.setPos(0, top);
			optionsPane.setSize(120, optionsPane.height());
			resize((int)optionsPane.width(), (int)optionsPane.bottom());

			resize(120, (int)optionsPane.bottom());
		}

		@Override
		public void hide() {
			super.hide();
			if (INSTANCE == this) {
				INSTANCE = null;
			}
		}

		@Override
		public void onBackPressed() {
			if (curItem instanceof ScrollOfMetamorphosis) {
				((ScrollOfMetamorphosis) curItem).confirmCancelation(this, false);
			} else {
				super.onBackPressed();
			}
		}
	}
}

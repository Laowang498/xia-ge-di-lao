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

import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MagicalInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Reflection;

public class WndUpgrade extends Window {

	private static final int WIDTH = 120;

	private static final float COL_1 = WIDTH/4f;
	private static final float COL_2 = 5*WIDTH/8f;
	private static final float COL_3 = 7*WIDTH/8f;

	private static final int GAP	= 2;
	private static final int ITEMSLOT_SIZE = 18;

	private Item upgrader;
	private boolean force;

	private RedButton btnUpgrade;
	private RedButton btnCancel;

	public WndUpgrade( Item upgrader, Item toUpgrade, boolean force){

		this.upgrader = upgrader;
		this.force = force;

		IconTitle title = new IconTitle( new ItemSprite(upgrader), Messages.get(this, "title") );

		title.setRect(0, 0, WIDTH, 0);
		add(title);

		int quantity = upgrader.quantity();
		Item moreUpgradeItem = Dungeon.hero.belongings.getItem(upgrader.getClass());

		if (moreUpgradeItem != null && moreUpgradeItem != upgrader){
			quantity += moreUpgradeItem.quantity();
		}

		String mainText = Messages.get(this, "desc");
		if (quantity > 1){
			mainText += "\n" + Messages.get(this, "remaining", quantity);
		}

		RenderedTextBlock message = PixelScene.renderTextBlock( 6 );
		message.text( mainText, WIDTH);
		message.setPos(0, title.bottom()+GAP);
		add(message);

		// *** Computing current and next level to display ***

		int levelFrom = toUpgrade.isIdentified() ? toUpgrade.level() : 0;
		int levelTo = levelFrom + 1;

		if (toUpgrade instanceof Wand && ((Wand) toUpgrade).resinBonus > 0){
			levelTo--;
		}

		boolean curseInfused = (toUpgrade instanceof Weapon && ((Weapon) toUpgrade).curseInfusionBonus)
				|| (toUpgrade instanceof Armor && ((Armor) toUpgrade).curseInfusionBonus)
				|| (toUpgrade instanceof Wand && ((Wand) toUpgrade).curseInfusionBonus);

		if (curseInfused){
			if (toUpgrade.trueLevel()/6 < (toUpgrade.trueLevel()+1)/6){
				//new level bracket for curse infusion bonus
				levelTo++;
			}
		}

		// *** Sprites, showing item at current level and with +1 ***

		ColorBlock bg1 = new ColorBlock(ITEMSLOT_SIZE, ITEMSLOT_SIZE, 0x9953564D);
		bg1.x = COL_2 - ITEMSLOT_SIZE/2f;
		bg1.y = message.bottom() + 2*GAP;
		add(bg1);

		ColorBlock bg2 = new ColorBlock(ITEMSLOT_SIZE, ITEMSLOT_SIZE, 0x9953564D);
		bg2.x = COL_3 - ITEMSLOT_SIZE/2f;
		bg2.y = message.bottom() + 2*GAP;
		add(bg2);

		if (!toUpgrade.isIdentified()){
			if (!toUpgrade.cursed && toUpgrade.cursedKnown){
				bg1.hardlight(1f, 1, 2f);
				bg2.hardlight(1f, 1, 2f);
			} else {
				bg1.hardlight(2f, 1, 2f);
				bg2.hardlight(2f, 1, 2f);
			}
		} else if (toUpgrade.cursed && toUpgrade.cursedKnown){
			bg1.hardlight(2f, 0.5f, 1f);
			bg2.hardlight(2f, 0.5f, 1f);
		}

		ItemSprite i1 = new ItemSprite();
		add(i1);
		i1.view(toUpgrade);
		i1.x = COL_2 - i1.width()/2f;
		i1.y = bg1.y + (ITEMSLOT_SIZE-i1.height())/2f;
		PixelScene.align(i1);
		add(i1);

		ItemSprite i2 = new ItemSprite();
		add(i2);
		i2.view(toUpgrade);
		i2.x = COL_3 - i2.width()/2f;
		i2.y = i1.y;
		PixelScene.align(i2);
		add(i2);

		BitmapText t1 = new BitmapText(PixelScene.pixelFont);
		BitmapText t2 = new BitmapText(PixelScene.pixelFont);
		if (toUpgrade.isIdentified()){
			if (levelFrom > 0){
				t1.text("+" + levelFrom);
			} else {
				t1.text("");
			}
			t1.hardlight(ItemSlot.UPGRADED);
			t2.text("+" + levelTo);
			t2.hardlight(ItemSlot.UPGRADED);

			if (curseInfused){
				t1.hardlight(ItemSlot.CURSE_INFUSED);
				t2.hardlight(ItemSlot.CURSE_INFUSED);
			}

		} else {
			t1.text("?");
			t2.text("+1?");
			t2.hardlight(ItemSlot.UPGRADED);
		}
		t1.measure();
		t1.x = COL_2 + ITEMSLOT_SIZE/2f - t1.width();
		t1.y = bg1.y + ITEMSLOT_SIZE - t1.baseLine() - 1;
		add(t1);

		t2.measure();
		t2.x = COL_3 + ITEMSLOT_SIZE/2f - t2.width();
		t2.y = bg2.y + ITEMSLOT_SIZE - t2.baseLine() - 1;
		add(t2);

		float bottom = i1.y + ITEMSLOT_SIZE;

		// *** Various lines for stats, highlighting differences between current level and +1 ***

		//physical damage
		if (toUpgrade instanceof Weapon){
			Weapon.Augment aug = ((Weapon) toUpgrade).augment;
			bottom = fillFields(Messages.get(this, "damage"),
					aug.damageFactor(((Weapon) toUpgrade).min(levelFrom)) + "-" + aug.damageFactor(((Weapon) toUpgrade).max(levelFrom)),
					aug.damageFactor(((Weapon) toUpgrade).min(levelTo)) + "-" + aug.damageFactor(((Weapon) toUpgrade).max(levelTo)),
					bottom);
		}

		if (toUpgrade instanceof Crossbow){
			bottom = fillFields(Messages.get(this, "dart_damage"),
					((Crossbow) toUpgrade).dartMin(levelFrom) + "-" + ((Crossbow) toUpgrade).dartMax(levelFrom),
					((Crossbow) toUpgrade).dartMin(levelTo) + "-" + ((Crossbow) toUpgrade).dartMax(levelTo),
					bottom);
		}

		//宗门神器：电手雷/爆炸炸弹伤害（升级时显示变化，爆炸含天狗[Z_BLAST]天赋）
		if (toUpgrade instanceof SectArtifact){
			SectArtifact art = (SectArtifact) toUpgrade;
			bottom = fillFields(Messages.get(this, "elec_damage"),
					art.elecMin(levelFrom) + "-" + art.elecMax(levelFrom),
					art.elecMin(levelTo) + "-" + art.elecMax(levelTo),
					bottom);
			bottom = fillFields(Messages.get(this, "blast_damage"),
					art.blastMin(levelFrom) + "-" + art.blastMax(levelFrom),
					art.blastMin(levelTo) + "-" + art.blastMax(levelTo),
					bottom);
		}

		//英雄圣剑：闪电电流伤害（每级+1min/+4max，与近战伤害同步成长）
		if (toUpgrade instanceof HeroHolySword){
			HeroHolySword holySword = (HeroHolySword) toUpgrade;
			bottom = fillFields(Messages.get(this, "lightning_damage"),
					holySword.lightMin(levelFrom) + "-" + holySword.lightMax(levelFrom),
					holySword.lightMin(levelTo) + "-" + holySword.lightMax(levelTo),
					bottom);
		}

		//神王之剑：火刃火焰伤害（四阶：固定区间随等级成长；五阶：额外火焰加成）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword gk =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword) toUpgrade;
			if (gk.form == 4){
				bottom = fillFields(Messages.get(this, "fire_blade_damage"),
						gk.fireMin(levelFrom) + "-" + gk.fireMax(levelFrom),
						gk.fireMin(levelTo) + "-" + gk.fireMax(levelTo),
						bottom);
			} else if (gk.form >= com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword.MAX_FORM){
				bottom = fillFields(Messages.get(this, "fire_bonus_damage"),
						gk.fireBonusMin(levelFrom) + "-" + gk.fireBonusMax(levelFrom),
						gk.fireBonusMin(levelTo) + "-" + gk.fireBonusMax(levelTo),
						bottom);
			}
		}

		//神圣之剑：圣剑打击真实伤害 / 3 回合回血（二阶起）；圣光护盾 / 圣光魔法伤害（三阶·圣光）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword hs =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword) toUpgrade;
			if (hs.form >= 2){
				bottom = fillFields(Messages.get(this, "holy_strike_damage"),
						hs.strikeMin(levelFrom) + "-" + hs.strikeMax(levelFrom),
						hs.strikeMin(levelTo) + "-" + hs.strikeMax(levelTo),
						bottom);
				bottom = fillFields(Messages.get(this, "holy_heal"),
						Integer.toString(hs.healAmount(levelFrom)),
						Integer.toString(hs.healAmount(levelTo)),
						bottom);
			}
			if (hs.form == 4){
				bottom = fillFields(Messages.get(this, "holy_shield"),
						Integer.toString(hs.lightShield(levelFrom)),
						Integer.toString(hs.lightShield(levelTo)),
						bottom);
				bottom = fillFields(Messages.get(this, "magic_damage"),
						hs.lightMagicMin(levelFrom) + "-" + hs.lightMagicMax(levelFrom),
						hs.lightMagicMin(levelTo) + "-" + hs.lightMagicMax(levelTo),
						bottom);
			}
		}

		//bleeding (tomahawk)
		if (toUpgrade instanceof Tomahawk){
			bottom = fillFields(Messages.get(this, "bleeding"),
					Math.round(((Tomahawk) toUpgrade).minBleed(levelFrom)) + "-" + Math.round(((Tomahawk) toUpgrade).maxBleed(levelFrom)),
					Math.round(((Tomahawk) toUpgrade).minBleed(levelTo)) + "-" + Math.round(((Tomahawk) toUpgrade).maxBleed(levelTo)),
					bottom);
		}

		//铁三叉戟：对无防御敌人的伤害加成（每级+5%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident){
			bottom = fillFields(Messages.get(toUpgrade, "no_defense_name"),
					noDefensePct(levelFrom), noDefensePct(levelTo), bottom);
		}

		//噬血剑：吸血比例（每级+3%，至多40%）/ 溢出护盾上限（每级+5，至多80）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword sword =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword) toUpgrade;
			bottom = fillFields(Messages.get(sword, "vamp_name"),
					sword.vampPct(levelFrom) + "%", sword.vampPct(levelTo) + "%", bottom);
			bottom = fillFields(Messages.get(sword, "blood_shield_name"),
					Integer.toString(sword.shieldCap(levelFrom)),
					Integer.toString(sword.shieldCap(levelTo)), bottom);
		}

		//大白鲨锯齿匕首：鲨鱼突袭技能伤害（每级 +2 最小 / +7 最大）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger dagger =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger) toUpgrade;
			bottom = fillFields(Messages.get(this, "shark_rush_damage"),
					dagger.skillMin(levelFrom) + "-" + dagger.skillMax(levelFrom),
					dagger.skillMin(levelTo) + "-" + dagger.skillMax(levelTo),
					bottom);
		}

		//盈能火炮：满充能附加电流伤害（2~6，每级+1/+2）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon ec =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergyCannon) toUpgrade;
			bottom = fillFields(Messages.get(this, "lightning_damage"),
					ec.lightMin(levelFrom) + "-" + ec.lightMax(levelFrom),
					ec.lightMin(levelTo) + "-" + ec.lightMax(levelTo),
					bottom);
		}

		//电羊回旋角：满充能附加电流伤害（5~10，每级+1/+2）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn eh =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn) toUpgrade;
			bottom = fillFields(Messages.get(this, "lightning_damage"),
					eh.lightMin(levelFrom) + "-" + eh.lightMax(levelFrom),
					eh.lightMin(levelTo) + "-" + eh.lightMax(levelTo),
					bottom);
		}

		//盈能战锤：满充能附加魔法伤害（3~12，每级 +1 最小 / +3 最大）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer ew =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer) toUpgrade;
			bottom = fillFields(Messages.get(this, "magic_damage"),
					ew.magicMin(levelFrom) + "-" + ew.magicMax(levelFrom),
					ew.magicMin(levelTo) + "-" + ew.magicMax(levelTo),
					bottom);
		}

		//诸葛连弩：充能上限 / 充能回合 / 连发数（均随等级成长）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow){
			bottom = fillFields(Messages.get(this, "zhuge_charges"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.maxChargesForLevel(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.maxChargesForLevel(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "zhuge_charge_turns"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.chargeRegenTurnsForLevel(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.chargeRegenTurnsForLevel(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "zhuge_shots"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.shotCountForLevel(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow.shotCountForLevel(levelTo)),
					bottom);
		}

		//沙漠之鹰系（2026-11-02）：注释里的每条成长都在升级页显示
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "magic_damage"),
					"1-" + (2 + levelFrom), "1-" + (2 + levelTo), bottom);
			bottom = fillFields(Messages.get(this, "freeze_chance"),
					Math.min(12, 7 + levelFrom) + "%",
					Math.min(12, 7 + levelTo) + "%",
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "fire_damage"),
					"1-" + (2 + levelFrom), "1-" + (2 + levelTo), bottom);
			bottom = fillFields(Messages.get(this, "explosion_chance"),
					Math.min(12, 7 + levelFrom) + "%",
					Math.min(12, 7 + levelTo) + "%",
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualElementEagle){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "fire_damage"),
					"1-" + (2 + levelFrom), "1-" + (2 + levelTo), bottom);
			bottom = fillFields(Messages.get(this, "magic_damage"),
					"1-" + (2 + levelFrom), "1-" + (2 + levelTo), bottom);
			bottom = fillFields(Messages.get(this, "explosion_chance"),
					Math.min(12, 7 + levelFrom) + "%",
					Math.min(12, 7 + levelTo) + "%",
					bottom);
			bottom = fillFields(Messages.get(this, "freeze_chance"),
					Math.min(12, 7 + levelFrom) + "%",
					Math.min(12, 7 + levelTo) + "%",
					bottom);
		}

		//亚托克斯之剑（2026-11-11）：力量需求（每 2 级 -1）+ 黄昏三连斩三段伤害成长（每级 +3/+8）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword aatrox =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword) toUpgrade;
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(aatrox.STRReq(levelFrom)),
					Integer.toString(aatrox.STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(aatrox, "seg1_damage"),
					aatrox.segMin(1, levelFrom) + "-" + aatrox.segMax(1, levelFrom),
					aatrox.segMin(1, levelTo) + "-" + aatrox.segMax(1, levelTo),
					bottom);
			bottom = fillFields(Messages.get(aatrox, "seg2_damage"),
					aatrox.segMin(2, levelFrom) + "-" + aatrox.segMax(2, levelFrom),
					aatrox.segMin(2, levelTo) + "-" + aatrox.segMax(2, levelTo),
					bottom);
			bottom = fillFields(Messages.get(aatrox, "seg3_damage"),
					aatrox.segMin(3, levelFrom) + "-" + aatrox.segMax(3, levelFrom),
					aatrox.segMin(3, levelTo) + "-" + aatrox.segMax(3, levelTo),
					bottom);
		}

		//新增两武器（2026-11-03）：注释里的每条成长都在升级页显示
		//宝塔铁棒：力量需求（伤害区间走上方通用行；命中+15%/击退不随级成长）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PagodaRod){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelTo)),
					bottom);
		}
		//投击者之刃：力量需求 / 金币掉落区间 / 金币概率 / 词条附伤结算比例
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade tft =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade) toUpgrade;
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(tft.STRReq(levelFrom)),
					Integer.toString(tft.STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "gold_drop_name"),
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.GOLD_MIN_BASE + 5 * levelFrom)
							+ "-" + (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.GOLD_MAX_BASE + 10 * levelFrom),
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.GOLD_MIN_BASE + 5 * levelTo)
							+ "-" + (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.GOLD_MAX_BASE + 10 * levelTo),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "gold_chance_name"),
					Math.round(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.coinChanceForLevel(levelFrom) * 100f) + "%",
					Math.round(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.coinChanceForLevel(levelTo) * 100f) + "%",
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "affix_settle_name"),
					Math.round(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.affixSettleForLevel(levelFrom) * 100f) + "%",
					Math.round(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TFTBlade.affixSettleForLevel(levelTo) * 100f) + "%",
					bottom);
		}

		//鞭系武器 / 炸弹工厂：攻击距离（固定值，展示武器特性）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RattanWhip
				|| toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip
				|| toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory){
			bottom = fillFields(Messages.get(this, "reach"),
					Integer.toString(((Weapon) toUpgrade).RCH),
					Integer.toString(((Weapon) toUpgrade).RCH),
					bottom);
		}

		//巨型双刃斧：穿甲（基础2，随等级成长；5级起每级+1）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe){
			bottom = fillFields(Messages.get(this, "pierce"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe.armorPierce(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe.armorPierce(levelTo)),
					bottom);
		}

		//银尖枪：龙胆突刺伤害（基础 10~20，每级 +3/+4）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear ss =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear) toUpgrade;
			bottom = fillFields(Messages.get(this, "charge_stab_damage"),
					ss.stabMin(levelFrom) + "-" + ss.stabMax(levelFrom),
					ss.stabMin(levelTo) + "-" + ss.stabMax(levelTo),
					bottom);
		}

		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear spear =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear) toUpgrade;
			bottom = fillFields(Messages.get(spear, "dance_label"),
					spear.dancePercent(levelFrom) + "%", spear.dancePercent(levelTo) + "%", bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre lyre =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre) toUpgrade;
			if (lyre.hasGrowingStackLimit()){
				bottom = fillFields(Messages.get(lyre, "stack_label"),
						Integer.toString(lyre.stackLimit(levelFrom)),
						Integer.toString(lyre.stackLimit(levelTo)), bottom);
			}
		}

		//双头槊：额外攻击次数（固定 1 次，展示武器特性）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear){
			bottom = fillFields(Messages.get(toUpgrade, "extra_attack_name"), "1", "1", bottom);
		}

		//红宝石璀璨之剑：分解提供的临时最大生命值（基础 5，每级 +2）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword ruby =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RubyRadiantSword) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "temp_hp_name"),
					Integer.toString(ruby.tempHpBonus(levelFrom)),
					Integer.toString(ruby.tempHpBonus(levelTo)),
					bottom);
		}

		//肉棒：食用次数（固定 4 次，展示武器特性）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick){
			bottom = fillFields(Messages.get(toUpgrade, "eat_times_name"), "4", "4", bottom);
		}

		//多历亚剑：最大伤害叠加上限（基础 5，每级 +1）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword){
			bottom = fillFields(Messages.get(toUpgrade, "stack_cap_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword.maxStacksForLevel(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DorjiaSword.maxStacksForLevel(levelTo)),
					bottom);
		}

		//重锤：力量增幅倍数（3 倍；10 级起提升为 4 倍）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer){
			bottom = fillFields(Messages.get(this, "str_amp"),
					"×" + heavyHammerStrAmp(levelFrom),
					"×" + heavyHammerStrAmp(levelTo),
					bottom);
		}

		//海盗弯刀：穿甲（自带1，每3级+1，至多4）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar){
			bottom = fillFields(Messages.get(toUpgrade, "pierce_name"),
					Integer.toString(scimitarPierce(levelFrom)),
					Integer.toString(scimitarPierce(levelTo)),
					bottom);
		}

		//锯刃血剑：对流血目标的吸血比例（基础15%，每级+2%，至多50%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword){
			bottom = fillFields(Messages.get(toUpgrade, "lifesteal_name"),
					Math.min(50, 15 + 2 * levelFrom) + "%",
					Math.min(50, 15 + 2 * levelTo) + "%",
					bottom);
		}

		//双节棍系：格挡值区间（每级+2最大、每3级+1最小）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Nunchaku){
			bottom = fillFields(Messages.get(this, "blocking"),
					(levelFrom / 3) + "-" + (2 + 2 * levelFrom),
					(levelTo / 3) + "-" + (2 + 2 * levelTo),
					bottom);
		} else if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronNunchaku){
			bottom = fillFields(Messages.get(this, "blocking"),
					(levelFrom / 3) + "-" + (4 + 2 * levelFrom),
					(levelTo / 3) + "-" + (4 + 2 * levelTo),
					bottom);
		}

		//羊角锤：对护盾伤害加成（基础20%，每级+4%，至多100%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer){
			bottom = fillFields(Messages.get(toUpgrade, "shield_name"),
					shieldPctText(levelFrom), shieldPctText(levelTo), bottom);
		}

		//爪类武器：对持盾单位减伤；多爪铁琥：对无防御加成 / 流血回合（固定值，展示武器特性）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon claw = (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon) toUpgrade;
			String reduce = Math.round(claw.shieldPenalty() * 100f) + "%";
			bottom = fillFields(Messages.get(this, "shield_reduce"), reduce, reduce, bottom);
			if (claw.noDefenseBonusPct() > 0f){
				String ndb = Math.round(claw.noDefenseBonusPct() * 100f) + "%";
				bottom = fillFields(Messages.get(this, "no_defense_bonus"), ndb, ndb, bottom);
			}
			if (claw.bleedTurns() > 0f){
				String bt = Integer.toString(Math.round(claw.bleedTurns()));
				bottom = fillFields(Messages.get(this, "bleed_turns"), bt, bt, bottom);
			}
		}

		//华山力斧：无视防御比例（固定 80%，展示武器特性）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe){
			String ab = Math.round(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe.ARMOR_BREAK_PERCENT * 100f) + "%";
			bottom = fillFields(Messages.get(this, "armor_break"), ab, ab, bottom);
		}

		//小镰刀：横扫伤害比例（25% + 5%/级，至多40%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle){
			bottom = fillFields(Messages.get(toUpgrade, "sweep_name"),
					sweepPctText(levelFrom), sweepPctText(levelTo), bottom);
		}

		//马来剑：流血强度（基础3，每级+1，至多10）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword){
			bottom = fillFields(Messages.get(toUpgrade, "bleed_name"),
					malayBleedText(levelFrom), malayBleedText(levelTo), bottom);
		}

		//天狗的魔术剑：耐久上限（25+2×等级）与损坏后"获得武器"档位
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword magicSword =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(magicSword.durabilityMax(levelFrom)),
					Integer.toString(magicSword.durabilityMax(levelTo)),
					bottom);
			//"获得武器"行：左列恒"随机"，右列按升级后等级 <5→"随机"、5~9→"3阶"、≥10→"4阶"
			String obtainTo;
			if (levelTo < com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword.TIER3_LEVEL){
				obtainTo = Messages.get(this, "obtain_random");
			} else if (levelTo < com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TenguMagicSword.TIER4_LEVEL){
				obtainTo = Messages.get(this, "obtain_tier3");
			} else {
				obtainTo = Messages.get(this, "obtain_tier4");
			}
			bottom = fillFields(Messages.get(this, "obtain_weapon"),
					Messages.get(this, "obtain_random"), obtainTo, bottom);
		}

		//狂热信徒·锈蚀小刀：血色领域伤害（升级时显示变化）
		if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ZEALOT
				&& toUpgrade instanceof RustedDagger){
			bottom = fillFields(Messages.get(toUpgrade, "upgrade_ability_stat_name"),
					((RustedDagger) toUpgrade).upgradeAbilityStat(levelFrom),
					((RustedDagger) toUpgrade).upgradeAbilityStat(levelTo),
					bottom);
		}

		//决斗者：武器技能数值（升级时显示变化）
		if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.DUELIST
				&& toUpgrade instanceof MeleeWeapon && ((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelFrom) != null
				&& !(toUpgrade instanceof RustedDagger)
				&& !(toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade)){
			bottom = fillFields(Messages.get(toUpgrade, "upgrade_ability_stat_name"),
					((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelFrom),
					((MeleeWeapon) toUpgrade).upgradeAbilityStat(levelTo),
					bottom);
		}

		//月刃·双月刃 / 双华月刃：格挡值（未命中转防守）随等级变化（全职业显示）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade dmb =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade) toUpgrade;
			bottom = fillFields(Messages.get(this, "block_value"),
					Integer.toString(dmb.blockMax(levelFrom)),
					Integer.toString(dmb.blockMax(levelTo)),
					bottom);
		}

		//双华月刃：双华斩击的击退伤害与技能基础伤害随等级变化（全职业显示）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade hua =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade) toUpgrade;
			bottom = fillFields(Messages.get(this, "knock_damage"),
					hua.knockMin(levelFrom) + "-" + hua.knockMax(levelFrom),
					hua.knockMin(levelTo) + "-" + hua.knockMax(levelTo),
					bottom);
			bottom = fillFields(Messages.get(this, "ability_damage"),
					Integer.toString(hua.targetFlat(levelFrom)),
					Integer.toString(hua.targetFlat(levelTo)),
					bottom);
		}

		//忍者飞刀（4阶投掷武器）：耐久上限随等级 +4
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife nk =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(Math.round(nk.maxDurability(levelFrom))),
					Integer.toString(Math.round(nk.maxDurability(levelTo))),
					bottom);
		}

		//blocking (armor and shields)
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor){
			//巨石之甲：力量达标时格挡所有物理伤害，格挡行显示"所有"而非数字区间
			bottom = fillFields(Messages.get(this, "blocking"),
					Messages.get(toUpgrade, "block_all"),
					Messages.get(toUpgrade, "block_all"),
					bottom);
			//巨石之甲：耐久上限（每级+5）
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor) toUpgrade).durabilityMax(levelFrom)),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.BoulderArmor) toUpgrade).durabilityMax(levelTo)),
					bottom);
		} else if (toUpgrade instanceof Armor){
			bottom = fillFields(Messages.get(this, "blocking"),
					((Armor) toUpgrade).DRMin(levelFrom) + "-" + (((Armor) toUpgrade).DRMax(levelFrom)),
					((Armor) toUpgrade).DRMin(levelTo) + "-" +  (((Armor) toUpgrade).DRMax(levelTo)),
					bottom);
		} else if (toUpgrade instanceof RoundShield){
			bottom = fillFields(Messages.get(this, "blocking"),
					0 + "-" + ((RoundShield) toUpgrade).DRMax(levelFrom),
					0 + "-" + ((RoundShield) toUpgrade).DRMax(levelTo),
					bottom);
		} else if (toUpgrade instanceof Greatshield){
			bottom = fillFields(Messages.get(this, "blocking"),
					0 + "-" + ((Greatshield) toUpgrade).DRMax(levelFrom),
					0 + "-" + ((Greatshield) toUpgrade).DRMax(levelTo),
					bottom);
		} else if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield){
			//六边形木盾 / 巨型盾牌 / 圆形小单手盾 / 巨像之盾（真盾牌系）：
			//回合结束未造成近战伤害时获得的固定格挡值（2026-11-04 触发逻辑改造）
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield ts =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield) toUpgrade;
			bottom = fillFields(Messages.get(this, "blocking"),
					Integer.toString(ts.blockValue(levelFrom)),
					Integer.toString(ts.blockValue(levelTo)),
					bottom);
		} else if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield){
			//普通小木盾：回合结束未造成近战伤害时获得的格挡量（基础3，每级+1）
			bottom = fillFields(Messages.get(this, "blocking"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield.blockValue(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield.blockValue(levelTo)),
					bottom);
		}

		//盾牌系新增（2026-11-04）：圆形小单手盾 / 巨像之盾——力量需求成长
		//（首升-1、每2次升级-1、最少10）；格挡值行走上方真盾牌通用分支
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallRoundShield
				|| toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ColossusShield){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Weapon) toUpgrade).STRReq(levelTo)),
					bottom);
		}

		//克苏鲁系五件护甲（2026-10-29）：注释里的每一条成长都要在升级页显示
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Armor) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Armor) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "evasion_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.evasionPercent(levelFrom) + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.evasionPercent(levelTo) + "%",
					bottom);
			bottom = fillFields(Messages.get(this, "interval_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.etherealInterval(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.etherealInterval(levelTo)),
					bottom);
		}

		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Armor) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Armor) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "water_armor_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.waterArmor(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.waterArmor(levelTo)),
					bottom);
		}

		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Armor) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Armor) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "energy_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.energyMax(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.energyMax(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "shield_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.energyMax(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.energyMax(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "regen_name"),
					Messages.get(this, "regen_value"),
					Messages.get(this, "regen_value"),
					bottom);
			bottom = fillFields(Messages.get(this, "charge_name"),
					Messages.get(this, "charge_value"),
					Messages.get(this, "charge_value"),
					bottom);
			bottom = fillFields(Messages.get(this, "buff_charge_name"),
					Messages.get(this, "buff_charge_value"),
					Messages.get(this, "buff_charge_value"),
					bottom);
		}

		//僵尸线四甲（2026-11-03）：升级页成长行，数值走各类 public static 函数（与 info() 单一来源）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor){
			//技能抵挡（战斗开始前 4 回合的额外抵挡区间）
			bottom = fillFields(Messages.get(toUpgrade, "skill_name",
							com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.SKILL_TURNS),
					"+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMin(levelFrom)
							+ "/+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMax(levelFrom),
					"+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMin(levelTo)
							+ "/+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.ZombieArmor.skillMax(levelTo),
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor){
			//触发立刻恢复（5+3×lvl，触发阈值恒 12%）
			bottom = fillFields(Messages.get(toUpgrade, "burst_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.burstHeal(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.burstHeal(levelTo)),
					bottom);
			//每回合恢复基础值（3+lvl）
			bottom = fillFields(Messages.get(toUpgrade, "regen_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.regenBase(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.regenBase(levelTo)),
					bottom);
		}

		//三件一阶护甲（2026-11-03）：升级页成长行，数值走各类 public static 函数（与 info() 单一来源）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor){
			bottom = fillFields(Messages.get(toUpgrade, "regen_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor.regenTurns(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor.regenTurns(levelTo)),
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor){
			bottom = fillFields(Messages.get(toUpgrade, "water_dr_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.drMaxOnWater(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.drMaxOnWater(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "water_speed_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.speedPct(levelFrom) + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.speedPct(levelTo) + "%",
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "hunger_slow_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.hungerSlowPct(levelFrom) + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor.hungerSlowPct(levelTo) + "%",
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor){
			bottom = fillFields(Messages.get(toUpgrade, "ice_name"),
					"+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.iceMinBonus(levelFrom)
							+ "/+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.iceMaxBonus(levelFrom),
					"+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.iceMinBonus(levelTo)
							+ "/+" + com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor.iceMaxBonus(levelTo),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor) toUpgrade).durabilityMax(levelFrom)),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor) toUpgrade).durabilityMax(levelTo)),
					bottom);
		}

		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Armor) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Armor) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "ethereal_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor.ETHEREAL_TURNS),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor.ETHEREAL_TURNS),
					bottom);
		}

		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor){
			bottom = fillFields(Messages.get(this, "str_req_name"),
					Integer.toString(((Armor) toUpgrade).STRReq(levelFrom)),
					Integer.toString(((Armor) toUpgrade).STRReq(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(this, "adapt_reduction_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_REDUCTION + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_REDUCTION + "%",
					bottom);
			bottom = fillFields(Messages.get(this, "adapt_max_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_MAX_STACKS),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_MAX_STACKS),
					bottom);
			bottom = fillFields(Messages.get(this, "adapt_turns_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_TURNS),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.ADAPT_TURNS),
					bottom);
		}

		//小水晶盾牌：【坚硬】每回合受伤封顶（35% - 每级2%，至多减至20%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield cs =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "harden_name"),
					Math.round(cs.hardenPercent(levelFrom) * 100f) + "%",
					Math.round(cs.hardenPercent(levelTo) * 100f) + "%",
					bottom);
		}

		//藤甲：免伤值（每2级+1，至多3点）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor){
			bottom = fillFields(Messages.get(toUpgrade, "immune_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor.immuneValue(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.RattanArmor.immuneValue(levelTo)),
					bottom);
		}

		//赤炎小甲：灼烧回合（1+每4级+1至多3；+每50点生命+1，随等级提升）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.FireAuraArmor){
			bottom = fillFields(Messages.get(toUpgrade, "burn_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.FireAuraArmor.burnTurnsAt( Dungeon.hero, levelFrom )),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.FireAuraArmor.burnTurnsAt( Dungeon.hero, levelTo )),
					bottom);
		}

		//反弹射物护甲：充能上限（初始2，每3级+1至多+4；升级回满）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor pg =
					(com.shatteredpixel.shatteredpixeldungeon.items.armor.ProjectileGuardArmor) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "charge_name"),
					Integer.toString(pg.chargeMax(levelFrom)),
					Integer.toString(pg.chargeMax(levelTo)),
					bottom);
		}

		//全能护甲：魔法/火焰/电流抵挡（随等级提升）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor){
			bottom = fillFields(Messages.get(toUpgrade, "magic_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMax(levelTo),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "fire_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.elementDRMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.elementDRMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.elementDRMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.elementDRMax(levelTo),
					bottom);
		}

		//魔女斗篷：魔法抵挡（每级min+1、max+2）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak){
			bottom = fillFields(Messages.get(toUpgrade, "magic_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMax(levelTo),
					bottom);
		}

		//锁链甲：耐久上限（易碎+3/完整+5）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail){
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail) toUpgrade).durabilityMax(levelFrom)),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail) toUpgrade).durabilityMax(levelTo)),
					bottom);
		}

		//霸王血铠：生命加成（每级+3）与生命恢复（每5级+1）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor){
			bottom = fillFields(Messages.get(toUpgrade, "ht_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor.HTBoost(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor.HTBoost(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "regen_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor.regenAmount(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor.regenAmount(levelTo)),
					bottom);
		}

		//不朽斗篷：最大生命值（每级+5）与吸血（每30点最大生命+2%，上限50%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak){
			bottom = fillFields(Messages.get(toUpgrade, "ht_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostImmortal(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostImmortal(levelTo)),
					bottom);
			//吸血随最大生命变化：以"扣除本甲当前加成后的基础生命"为基准折算升级前后
			int baseHT = (Dungeon.hero != null ? Dungeon.hero.HT : 0)
					- com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostImmortal(levelFrom);
			bottom = fillFields(Messages.get(toUpgrade, "lifesteal_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.lifestealPctForHT(
							baseHT + com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostImmortal(levelFrom)) + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.lifestealPctForHT(
							baseHT + com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostImmortal(levelTo)) + "%",
					bottom);
		}

		//始祖不朽斗篷：最大生命值（每级+8）、吸血（每30点最大生命+2%，上限50%）、吸血额外治疗量（每级+2%，至多+35%）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.AncestorImmortalCloak){
			bottom = fillFields(Messages.get(toUpgrade, "ht_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostAncestor(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostAncestor(levelTo)),
					bottom);
			int baseHT2 = (Dungeon.hero != null ? Dungeon.hero.HT : 0)
					- com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostAncestor(levelFrom);
			bottom = fillFields(Messages.get(toUpgrade, "lifesteal_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.lifestealPctForHT(
							baseHT2 + com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostAncestor(levelFrom)) + "%",
					com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.lifestealPctForHT(
							baseHT2 + com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs.htBoostAncestor(levelTo)) + "%",
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "heal_bonus_name"),
					"+" + Math.min(35, 2 * Math.max(0, levelFrom)) + "%",
					"+" + Math.min(35, 2 * Math.max(0, levelTo)) + "%",
					bottom);
		}

		//魔法斗篷三件套：魔法伤害提升（每次伤害 roll 的区间）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak){
			bottom = fillFields(Messages.get(toUpgrade, "magic_bonus_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak.magicBonusMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak.magicBonusMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak.magicBonusMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.SmallMagicCloak.magicBonusMax(levelTo),
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak){
			bottom = fillFields(Messages.get(toUpgrade, "magic_bonus_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak.magicBonusMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak.magicBonusMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak.magicBonusMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak.magicBonusMax(levelTo),
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak){
			bottom = fillFields(Messages.get(toUpgrade, "magic_bonus_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak.magicBonusMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak.magicBonusMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak.magicBonusMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak.magicBonusMax(levelTo),
					bottom);
		}

		//奥斯坦重甲：耐久上限（每级+5；抵挡随耐久下降，不随等级变化）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor){
			bottom = fillFields(Messages.get(toUpgrade, "durability_name"),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor) toUpgrade).durabilityMax(levelFrom)),
					Integer.toString(((com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor) toUpgrade).durabilityMax(levelTo)),
					bottom);
		}

		//中世纪骑士铠甲：远程物理额外抵挡（每级上限+1）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor){
			bottom = fillFields(Messages.get(toUpgrade, "ranged_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor.rangedDRMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor.rangedDRMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor.rangedDRMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor.rangedDRMax(levelTo),
					bottom);
		}

		//魔法板甲：护盾值（12+每级4；金形态每级+5）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor mp =
					(com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor) toUpgrade;
			bottom = fillFields(Messages.get(toUpgrade, "shield_name"),
					Integer.toString(mp.shieldValueAt(levelFrom)),
					Integer.toString(mp.shieldValueAt(levelTo)),
					bottom);
		}

		//圣骑士铠甲：魔法抵挡（每级上限+1）/守护减伤（每3级+1）/赐福恢复（每级+1）
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor){
			bottom = fillFields(Messages.get(toUpgrade, "magic_name"),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMin(levelFrom) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMax(levelFrom),
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMin(levelTo) + "-" + com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMax(levelTo),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "ward_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.wardReduction(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.wardReduction(levelTo)),
					bottom);
			bottom = fillFields(Messages.get(toUpgrade, "blessing_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.blessingHeal(levelFrom)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.blessingHeal(levelTo)),
					bottom);
		}

		//十件新护甲（2026-11-18）：升级页成长行；防御/力量/耐久由通用行显示，此处只列专属数值
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "throw_bonus_name"),
					"1~" + (2 + lf/2), "1~" + (2 + lt/2), bottom);
			bottom = fillFields(Messages.get(toUpgrade, "kill_repair_name"),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.throwKillRepair(lf)),
					Integer.toString(com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.throwKillRepair(lt)),
					bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "magic_bonus_name"),
					(lf/3) + "~" + (2 + lf), (lt/3) + "~" + (2 + lt), bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "melee_bonus_name"),
					(lf/2) + "~" + (2 + lf), (lt/2) + "~" + (2 + lt), bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "combat_bonus_name"),
					(1 + lf/2) + "~" + (4 + 2*lf), (1 + lt/2) + "~" + (4 + 2*lt), bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "heal_name"),
					Math.round((0.50f + 0.10f*lf) * 100f) + "%",
					Math.round((0.50f + 0.10f*lt) * 100f) + "%", bottom);
		}
		if (toUpgrade instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor){
			int lf = Math.max(0, levelFrom), lt = Math.max(0, levelTo);
			bottom = fillFields(Messages.get(toUpgrade, "blast_name"),
					(10 + 2*lf) + "~" + (20 + 5*lf), (10 + 2*lt) + "~" + (20 + 5*lt), bottom);
		}

		//weight (i.e. strength requirement)
		if (toUpgrade instanceof Weapon){
			bottom = fillFields(Messages.get(this, "weight"),
					Integer.toString((((Weapon) toUpgrade).STRReq(levelFrom))),
					Integer.toString((((Weapon) toUpgrade).STRReq(levelTo))),
					bottom);
		} else if (toUpgrade instanceof Armor) {
			bottom = fillFields(Messages.get(this, "weight"),
					Integer.toString((((Armor) toUpgrade).STRReq(levelFrom))),
					Integer.toString((((Armor) toUpgrade).STRReq(levelTo))),
					bottom);
		}

		//durability
		if (toUpgrade instanceof MissileWeapon){
			int uses1, uses2;
			//基准取实际耐久上限（含"投掷物额外耐久"词条加成），与物品详情"剩余使用次数"同步
			float maxDura = ((MissileWeapon) toUpgrade).maxDurability();
			uses1 = (int) Math.ceil(maxDura / ((MissileWeapon) toUpgrade).durabilityPerUse(levelFrom));
			//上限随真实等级成长的投掷物（竹矛/小投斧/开天双刃巨斧）：to 行按升级后的新上限计算
			int targetTrueLvl = toUpgrade.isIdentified() ? Math.max(0, toUpgrade.trueLevel()) + 1 : 1;
			uses2 = (int) Math.ceil(((MissileWeapon) toUpgrade).maxDurability(targetTrueLvl)
					/ ((MissileWeapon) toUpgrade).durabilityPerUse(levelTo));
			bottom = fillFields(Messages.get(this, "durability"),
					uses1 > 100 ? "∞" : Integer.toString(uses1),
					uses2 > 100 ? "∞" : Integer.toString(uses2),
					bottom);

			bottom = fillFields(Messages.get(this, "quantity"),
					Integer.toString(toUpgrade.quantity()),
					Integer.toString(((MissileWeapon) toUpgrade).defaultQuantity()),
					bottom);

		}

		//we use a separate reference for wand properties so that mage's staff can include them
		Item wand = toUpgrade;
		if (toUpgrade instanceof MagesStaff && ((MagesStaff) toUpgrade).wandClass() != null){
			wand = Reflection.newInstance(((MagesStaff) toUpgrade).wandClass());
		}

		//Various wand stats (varies by wand)
		if (wand instanceof Wand){
			if (((Wand) wand).upgradeStat1(levelFrom) != null){
				bottom = fillFields(Messages.get(wand, "upgrade_stat_name_1"),
						((Wand) wand).upgradeStat1(levelFrom),
						((Wand) wand).upgradeStat1(levelTo),
						bottom);
			}
			if (((Wand) wand).upgradeStat2(levelFrom) != null){
				bottom = fillFields(Messages.get(wand, "upgrade_stat_name_2"),
						((Wand) wand).upgradeStat2(levelFrom),
						((Wand) wand).upgradeStat2(levelTo),
						bottom);
			}
			if (((Wand) wand).upgradeStat3(levelFrom) != null){
				bottom = fillFields(Messages.get(wand, "upgrade_stat_name_3"),
						((Wand) wand).upgradeStat3(levelFrom),
						((Wand) wand).upgradeStat3(levelTo),
						bottom);
			}
		}

		//max charges
		if (wand instanceof Wand){
			int chargeboost = levelFrom + (toUpgrade instanceof MagesStaff ? 1 : 0);
			int chargeCap = ((Wand) wand).maxChargeCap();
			bottom = fillFields(Messages.get(this, "charges"),
					Integer.toString(Math.min(chargeCap, ((Wand) wand).initialCharges() + chargeboost)),
					Integer.toString(Math.min(chargeCap, ((Wand) wand).initialCharges() + chargeboost + 1)),
					bottom);
		}

		//laser curse layers (黑暗权杖专属：灌注激光附加诅咒，每级下限+1、上限+2)
		if (toUpgrade instanceof DarkStaff){
			bottom = fillFields(Messages.get(this, "curse"),
					DarkWand.curseMin(levelFrom) + "-" + DarkWand.curseMax(levelFrom),
					DarkWand.curseMin(levelTo) + "-" + DarkWand.curseMax(levelTo),
					bottom);
		}

		//Various ring stats (varies by ring)
		if (toUpgrade instanceof Ring){
			if (((Ring) toUpgrade).isKnown()) {
				if (((Ring) toUpgrade).upgradeStat1(levelFrom) != null) {
					bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_1"),
							((Ring) toUpgrade).upgradeStat1(levelFrom),
							((Ring) toUpgrade).upgradeStat1(levelTo),
							bottom);
				}
				if (((Ring) toUpgrade).upgradeStat2(levelFrom) != null) {
					bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_2"),
							((Ring) toUpgrade).upgradeStat2(levelFrom),
							((Ring) toUpgrade).upgradeStat2(levelTo),
							bottom);
				}
				if (((Ring) toUpgrade).upgradeStat3(levelFrom) != null) {
					bottom = fillFields(Messages.get(toUpgrade, "upgrade_stat_name_3"),
							((Ring) toUpgrade).upgradeStat3(levelFrom),
							((Ring) toUpgrade).upgradeStat3(levelTo),
							bottom);
				}
			}
		}

		//visual separators for each column
		ColorBlock sep = new ColorBlock(1, 1, 0xFF222222);
		sep.size(1, bottom - message.bottom());
		sep.x = WIDTH/2f;
		sep.y = message.bottom() + GAP;
		add(sep);

		sep = new ColorBlock(1, 1, 0xFF222222);
		sep.size(1, bottom - message.bottom());
		sep.x = 3*WIDTH/4f;
		sep.y = message.bottom() + GAP;
		add(sep);

		// *** Various extra info texts that can appear underneath stats ***

		//warning relating to identification
		if (!toUpgrade.isIdentified()){
			if (toUpgrade instanceof Ring && !((Ring) toUpgrade).isKnown()){
				bottom = addMessage(Messages.get(this, "unknown_ring"), CharSprite.WARNING, bottom);
			} else {
				bottom = addMessage(Messages.get(this, "unided"), CharSprite.WARNING, bottom);
			}
		}

		// various messages relating to enchantments and curses
		if (!(upgrader instanceof MagicalInfusion)) {

			if ((toUpgrade instanceof Weapon && ((Weapon) toUpgrade).hasGoodEnchant())
					|| (toUpgrade instanceof Armor && ((Armor) toUpgrade).hasGoodGlyph())) {
				int lossChance;
				if ((toUpgrade instanceof Weapon && ((Weapon) toUpgrade).enchantHardened)
						|| (toUpgrade instanceof Armor && ((Armor) toUpgrade).glyphHardened)) {
					lossChance = Math.min(100, 10 * (int) Math.pow(2, levelFrom - 6));
				} else {
					lossChance = Math.min(100, 10 * (int) Math.pow(2, levelFrom - 4));
					if (Dungeon.hero != null && Dungeon.hero.heroClass != HeroClass.WARRIOR && Dungeon.hero.hasTalent(Talent.RUNIC_TRANSFERENCE)){
						if (levelFrom < 5+Dungeon.hero.pointsInTalent(Talent.RUNIC_TRANSFERENCE)){
							lossChance = 0;
						}
					}
				}

				if (lossChance >= 10) {
					String warn;
					if (toUpgrade instanceof Weapon) {
						if (((Weapon) toUpgrade).enchantHardened) {
							warn = Messages.get(this, "harden", lossChance);
						} else {
							warn = Messages.get(this, "enchant", lossChance);
						}
					} else {
						if (((Armor) toUpgrade).glyphHardened) {
							warn = Messages.get(this, "harden", lossChance);
						} else {
							warn = Messages.get(this, "glyph", lossChance);
						}
					}
					bottom = addMessage(warn, CharSprite.WARNING, bottom);
				}
			}

			if ((toUpgrade.cursed
					|| (toUpgrade instanceof Weapon && ((Weapon) toUpgrade).hasCurseEnchant())
					|| (toUpgrade instanceof Armor && ((Armor) toUpgrade).hasCurseGlyph()))
					&& toUpgrade.cursedKnown) {

				if (toUpgrade.cursed && (toUpgrade instanceof MeleeWeapon && ((Weapon) toUpgrade).hasCurseEnchant())
						|| (toUpgrade instanceof Armor && ((Armor) toUpgrade).hasCurseGlyph())){
					bottom = addMessage(Messages.get(this, "cursed_weaken"), CharSprite.POSITIVE, bottom);
				} else {
					bottom = addMessage(Messages.get(this, "cursed"), CharSprite.POSITIVE, bottom);
				}

				if (curseInfused) {
					bottom = addMessage(Messages.get(this, "curse_infusion"), CharSprite.WARNING, bottom);
				}
			}
		}

		//warning relating to arcane resin
		if (toUpgrade instanceof Wand && ((Wand) toUpgrade).resinBonus > 0){
			bottom = addMessage(Messages.get(this, "resin"), CharSprite.WARNING, bottom);
		}

		if (toUpgrade instanceof MissileWeapon && ((MissileWeapon) toUpgrade).extraThrownLeft){
			bottom = addMessage(Messages.get(this, "thrown_dust"), CharSprite.WARNING, bottom);
		}

		// *** Buttons for confirming/cancelling ***

		btnUpgrade = new RedButton(Messages.get(this, "upgrade")){
			@Override
			protected void onClick() {
				super.onClick();

				ScrollOfUpgrade.upgrade(Dungeon.hero);

				Item upgraded = toUpgrade;
				if (upgrader instanceof ScrollOfUpgrade){
					((ScrollOfUpgrade) upgrader).readAnimation();
					upgraded = ((ScrollOfUpgrade) upgrader).upgradeItem(toUpgrade);
					Sample.INSTANCE.play( Assets.Sounds.READ );
				} else if (upgrader instanceof MagicalInfusion){
					((MagicalInfusion) upgrader).useAnimation();
					upgraded = ((MagicalInfusion) upgrader).upgradeItem(toUpgrade);
				}

				if (!force) upgrader.detach(Dungeon.hero.belongings.backpack);
				Item moreUpgradeItem = Dungeon.hero.belongings.getItem(upgrader.getClass());

				hide();

				if (moreUpgradeItem != null && toUpgrade.isUpgradable()
						&& (!(toUpgrade instanceof Gem) || ((Gem)toUpgrade).canGainLevel())){
					GameScene.show(new WndUpgrade(moreUpgradeItem, upgraded, false));
				}
			}
		};
		btnUpgrade.setRect(0, bottom+2*GAP, WIDTH/2f, 16);
		add(btnUpgrade);

		btnCancel = new RedButton(Messages.get(this, "back")){
			@Override
			protected void onClick() {
				super.onClick();
				hide();
				if (upgrader instanceof ScrollOfUpgrade) {
					((ScrollOfUpgrade) upgrader).reShowSelector(force);
				} else if (upgrader instanceof MagicalInfusion){
					((MagicalInfusion)upgrader).reShowSelector();
				}
			}

		};
		btnCancel.setRect(btnUpgrade.right()+1, bottom+2*GAP, WIDTH/2f, 16);
		add(btnCancel);

		btnUpgrade.enable(Dungeon.hero.ready);

		btnUpgrade.icon(new ItemSprite(upgrader));
		btnCancel.icon(Icons.EXIT.get());

		bottom = (int)btnCancel.bottom();

		resize(WIDTH, (int)bottom);

	}

	@Override
	public synchronized void update() {
		super.update();
		if (!btnUpgrade.active && Dungeon.hero.ready){
			btnUpgrade.enable(true);
		}
	}

	@Override
	public void onBackPressed() {
		super.onBackPressed();
		if (upgrader instanceof ScrollOfUpgrade) {
			((ScrollOfUpgrade) upgrader).reShowSelector(force);
		} else if (upgrader instanceof MagicalInfusion){
			((MagicalInfusion)upgrader).reShowSelector();
		}
	}

	public WndBag.ItemSelector getItemSelector(){
		if (upgrader instanceof ScrollOfUpgrade) {
			return ((ScrollOfUpgrade) upgrader).getSelector(force);
		} else if (upgrader instanceof MagicalInfusion){
			return ((MagicalInfusion)upgrader).getSelector();
		}
		return null;
	}

	//===== 新增武器的成长数值文本（升级界面行） =====

	//铁三叉戟：对无防御敌人的伤害加成（10% + 5%/级）
	private static String noDefensePct(int level){
		int pct = Math.round((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident.NO_DEFENSE_BASE
				+ com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident.NO_DEFENSE_PER_LEVEL * Math.max(0, level)) * 100f);
		return pct + "%";
	}

	//重锤：力量增幅倍数（等级 ≥10 时提升为 4，否则 3）
	private static int heavyHammerStrAmp(int level){
		return level >= com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer.STR_AMP_UPGRADE_LEVEL
				? com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer.STR_AMP_MAX
				: com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer.STR_AMP;
	}

	//海盗弯刀：穿甲（自带1，每3级+1，至多4）
	private static int scimitarPierce(int level){
		return Math.min(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar.MAX_PIERCE,
				1 + Math.max(0, level) / 3);
	}

	//羊角锤：对护盾伤害加成（20% + 4%/级，至多100%）
	private static String shieldPctText(int level){
		float pct = Math.min(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer.SHIELD_PCT_CAP,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer.SHIELD_BASE_PCT
						+ com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer.SHIELD_PCT_PER_LEVEL * Math.max(0, level));
		return Math.round(pct * 100f) + "%";
	}

	//小镰刀：横扫伤害比例（25% + 5%/级，至多40%）
	private static String sweepPctText(int level){
		float pct = Math.min(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle.SWEEP_MAX,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle.SWEEP_BASE
						+ com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle.SWEEP_PER_LEVEL * Math.max(0, level));
		return Math.round(pct * 100f) + "%";
	}

	//马来剑：流血强度（基础3，每级+1，至多10；金马来剑额外+1由武器自身处理）
	private static String malayBleedText(int level){
		return Integer.toString(Math.min(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword.BLEED_MAX,
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword.BLEED_BASE + Math.max(0, level)));
	}

	private float fillFields(String title, String msg1, String msg2, float bottom){

		//the ~ symbol is more commonly used in Chinese
		if (Messages.lang() == Languages.CHI_SMPL || Messages.lang() == Languages.CHI_TRAD){
			msg1 = msg1.replace('-', '~');
			msg2 = msg2.replace('-', '~');
		}

		RenderedTextBlock ttl = PixelScene.renderTextBlock(6);
		ttl.align(RenderedTextBlock.CENTER_ALIGN);
		ttl.text(title, WIDTH/2);
		ttl.setPos(COL_1 - ttl.width() / 2f, bottom + GAP);
		PixelScene.align(ttl);
		add(ttl);

		RenderedTextBlock m1 = PixelScene.renderTextBlock(msg1, 6);
		m1.setPos(COL_2 - m1.width() / 2f, ttl.top());
		PixelScene.align(m1);
		add(m1);

		RenderedTextBlock m2 = PixelScene.renderTextBlock(msg2, 6);
		m2.setPos(COL_3 - m2.width() / 2f, ttl.top());
		PixelScene.align(m2);
		add(m2);

		return ttl.bottom() + GAP;

	}

	private float addMessage(String text, int color, float bottom){
		RenderedTextBlock message = PixelScene.renderTextBlock(6);
		message.text(text, WIDTH);
		message.setPos(0, bottom + GAP);
		message.hardlight(color);
		add(message);

		return message.bottom();
	}
}

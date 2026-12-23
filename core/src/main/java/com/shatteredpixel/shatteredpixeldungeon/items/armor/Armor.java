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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.AuraOfProtection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.BodyForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.LifeLinkSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EinoPanty;
import com.shatteredpixel.shatteredpixeldungeon.items.talisman.Talisman;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemActiveSkill;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Displacement;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.LifeTransfer;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Overgrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Stench;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Affection;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Camouflage;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Entanglement;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Flow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.IronHide;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Obfuscation;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Potential;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Repulsion;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Thorns;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundlable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;

public class Armor extends EquipableItem implements GemSlots.HasGemSlots {

	protected static final String AC_DETACH       = "DETACH";
	public static final String AC_GEM_SKILL       = "GEM_SKILL";

	private static final String GEM_SLOTS = "gem_slots";
	public final GemSlots gemSlots = new GemSlots();

	@Override
	public GemSlots gemSlots() {
		return gemSlots;
	}
	
	public enum Augment {
		EVASION (2f , -1f),
		DEFENSE (-2f, 1f),
		NONE	(0f   ,  0f);
		
		private float evasionFactor;
		private float defenceFactor;
		
		Augment(float eva, float df){
			evasionFactor = eva;
			defenceFactor = df;
		}
		
		public int evasionFactor(int level){
			return Math.round((2 + level) * evasionFactor);
		}
		
		public int defenseFactor(int level){
			return Math.round((2 + level) * defenceFactor);
		}
	}
	
	public Augment augment = Augment.NONE;
	
	public Glyph glyph;
	public boolean glyphHardened = false;
	public boolean curseInfusionBonus = false;
	public boolean masteryPotionBonus = false;
	
	protected BrokenSeal seal;

	//永野一夏的胖次：贴在护甲上的第二类贴附物（与战士纹章互斥）
	protected EinoPanty panty;

	//符咒：贴在护甲上的第三类贴附物（与纹章/胖次/其他符咒互斥）
	protected Talisman talisman;

	/** 拆卸符咒的动作名。 */
	public static final String AC_DETACH_TALISMAN = "DETACH_TALISMAN";

	/** 「贴膜」效果：每次受到物理伤害恢复的生命值（再经治疗增幅）。 */
	public static final int PANTY_ARMOR_HEAL = 2;

	/** 拆卸胖次的动作名。 */
	public static final String AC_DETACH_PANTY = "DETACH_PANTY";

	public int tier;

	//异蛇之眼：强制力量需求(0表示正常计算)
	public int forcedSTR = 0;

	//==================== 英雄甲：王冠赋能 ====================
	//王冠不再把护甲替换成通用英雄甲，而是给当前护甲就地打上"英雄甲"标记：
	//护甲本体（等级/阶/刻印/纹章/词条/自身特效/自身充能）全部保留，只新增主动技与外观变化。
	/** 是否为英雄甲（王冠赋能）。 */
	public boolean heroic = false;
	/** 英雄甲主动技充能（0~100）。 */
	public float charge = 0f;
	/** 回充 buff 句柄（非静态内部类不入档，读档时由 activate() 重挂）。 */
	private Charger charger;

	//==================== 骑士「因为怕痛所以全点了防御」 ====================
	//无耐久护甲经维护套装转化后，抵挡值改为百分比物理减伤（0~1，0 表示未转化）。
	public float knightPctMin = 0f;
	public float knightPctMax = 0f;

	/** 是否已转化为百分比减伤护甲（每件护甲只能转化一次）。 */
	public boolean knightPercentConverted(){
		return knightPctMax > 0f;
	}

	/** 英雄甲主动技的动作名。 */
	public static final String AC_ABILITY = "ABILITY";

	/**
	 * 英雄甲「转移」的动作名：把英雄甲的能力转移到另一件护甲（原先的护甲会被销毁）。
	 * 与 {@link ClassArmor} 共用同一实现（ClassArmor.transferAbility）。
	 */
	public static final String AC_TRANSFER = "TRANSFER";

	private static final int USES_TO_ID = 10;
	private float usesLeftToID = USES_TO_ID;
	private float availableUsesToID = USES_TO_ID/2f;
	
	public Armor( int tier ) {
		this.tier = tier;
	}
	
	private static final String USES_LEFT_TO_ID = "uses_left_to_id";
	private static final String AVAILABLE_USES  = "available_uses";
	private static final String GLYPH			= "glyph";
	private static final String GLYPH_HARDENED	= "glyph_hardened";
	private static final String CURSE_INFUSION_BONUS = "curse_infusion_bonus";
	private static final String MASTERY_POTION_BONUS = "mastery_potion_bonus";
	private static final String SEAL            = "seal";
	private static final String PANTY           = "eino_panty";
	private static final String TALISMAN        = "talisman";
	private static final String AUGMENT			= "augment";
	private static final String FORCED_STR      = "forced_str";
	private static final String HEROIC          = "heroic";
	private static final String CHARGE          = "charge";
	private static final String KNIGHT_PCT_MIN  = "knight_pct_min";
	private static final String KNIGHT_PCT_MAX  = "knight_pct_max";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES_LEFT_TO_ID, usesLeftToID );
		bundle.put( AVAILABLE_USES, availableUsesToID );
		bundle.put( GLYPH, glyph );
		bundle.put( GLYPH_HARDENED, glyphHardened );
		bundle.put( CURSE_INFUSION_BONUS, curseInfusionBonus );
		bundle.put( MASTERY_POTION_BONUS, masteryPotionBonus );
		bundle.put( SEAL, seal);
		bundle.put( PANTY, panty);
		bundle.put( TALISMAN, talisman);
		bundle.put( AUGMENT, augment);
		bundle.put( FORCED_STR, forcedSTR );
		bundle.put( HEROIC, heroic );
		bundle.put( CHARGE, charge );
		bundle.put( KNIGHT_PCT_MIN, knightPctMin );
		bundle.put( KNIGHT_PCT_MAX, knightPctMax );
		if (gemSlots.capacity > 0 || !gemSlots.gems.isEmpty()) {
			Bundle gBundle = new Bundle();
			gemSlots.storeInBundle(gBundle);
			bundle.put(GEM_SLOTS, gBundle);
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		usesLeftToID = bundle.getInt( USES_LEFT_TO_ID );
		availableUsesToID = bundle.getInt( AVAILABLE_USES );
		inscribe((Glyph) bundle.get(GLYPH));
		glyphHardened = bundle.getBoolean(GLYPH_HARDENED);
		curseInfusionBonus = bundle.getBoolean( CURSE_INFUSION_BONUS );
		masteryPotionBonus = bundle.getBoolean( MASTERY_POTION_BONUS );
		seal = (BrokenSeal)bundle.get(SEAL);
		panty = bundle.contains(PANTY) ? (EinoPanty)bundle.get(PANTY) : null;
		talisman = bundle.contains(TALISMAN) ? (Talisman)bundle.get(TALISMAN) : null;
		forcedSTR = bundle.getInt( FORCED_STR );
		heroic = bundle.getBoolean( HEROIC );
		charge = bundle.getFloat( CHARGE );
		knightPctMin = bundle.getFloat( KNIGHT_PCT_MIN );
		knightPctMax = bundle.getFloat( KNIGHT_PCT_MAX );
		if (bundle.contains(GEM_SLOTS)) {
			gemSlots.restoreFromBundle(bundle.getBundle(GEM_SLOTS));
		} else {
			gemSlots.capacity = 0;
			gemSlots.gems.clear();
		}
		//旧档英雄甲：defaultAction 未随存档保存（构造时也不设置），读档后补上，
		//否则快捷栏「选择物品」会因 defaultAction()==null 把它过滤掉、无法放入快捷栏。
		if (heroic) defaultAction = AC_ABILITY;
		
		augment = bundle.getEnum(AUGMENT, Augment.class);
	}

	@Override
	public void reset() {
		super.reset();
		usesLeftToID = USES_TO_ID;
		availableUsesToID = USES_TO_ID/2f;
		//armor can be kept in bones between runs, the seal cannot.
		seal = null;
		//胖次同为贴附物，也不随骸骨保留
		panty = null;
		//符咒同为贴附物，不随骸骨保留
		talisman = null;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//英雄甲：装备中时可施展主动技
		if (isHeroic() && isEquipped(hero)) actions.add(AC_ABILITY);
		if (isEquipped(hero)){
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)){
				actions.add(AC_GEM_SKILL);
			}
		}
		//英雄甲「转移」：王冠赋能后的护甲是**普通护甲本体**（不再是 ClassArmor 子类），
		//该动作原先只在 ClassArmor.actions() 注册 → 普通英雄甲上「转移」按钮消失（2026-10-19 修复）。
		//此处按"英雄甲标记"统一注册（旧档的 ClassArmor 亦为 true，两边都可用，不会重复）。
		if (isHeroic()) actions.add(AC_TRANSFER);
		if (seal != null) actions.add(AC_DETACH);
		if (panty != null) actions.add(AC_DETACH_PANTY);
		if (talisman != null) actions.add(AC_DETACH_TALISMAN);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_GEM_SKILL.equals(action)){
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)){
				int rem = GemActiveSkill.cooldownRemaining(hero, activeGem);
				return rem > 0 ? activeGem.activeActionName() + " (" + rem + ")" : activeGem.activeActionName();
			}
			return Gem.msg("ac_active", "激活宝石");
		}
		if (hero != null && hero.armorAbility != null && action.equals(AC_ABILITY)){
			return Messages.upperCase(hero.armorAbility.name());
		} else {
			return super.actionName(action, hero);
		}
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (AC_GEM_SKILL.equals(action)){
			GemActiveSkill.triggerActiveGem(hero);
			return;
		}

		if (action.equals(AC_ABILITY) && isHeroic()){

			//变怪物挑战·寄居蟹·缩壳：无法使用护甲主动效果（内部自判形态/状态）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksAttacks( hero )){
				GLog.w( "缩壳状态：无法使用护甲主动效果" );
				return;
			}

			//沉默：无法使用装备主动技（完美机甲口径）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( hero )){
				GLog.w( Messages.get( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class, "no_skill" ) );
				return;
			}

			if (hero.armorAbility == null){
				GameScene.show(new WndChooseAbility(null, this, hero));
			} else if (!isEquipped( hero )) {
				usesTargeting = false;
				GLog.w( Messages.get(ClassArmor.class, "not_equipped") );
			} else if (charge < hero.armorAbility.chargeUse(hero)) {
				usesTargeting = false;
				GLog.w( Messages.get(ClassArmor.class, "low_charge") );
			} else {
				usesTargeting = hero.armorAbility.useTargeting();
				//决斗装甲主动技：破除全场敌人的破绽免疫状态及计数，使技能后续效果得以继续
				if (hero.heroClass == HeroClass.DUELIST){
					com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistTalentFuncs.onArmorAbilityUsed();
				}
				hero.armorAbility.use(this, hero);

				//词条挑战：55 充能重置——使用护甲主动技后按 X% 概率把充能补满（词条只在神器上、且仅第 15 层刷出）
				//放在 use() 之后：充能是 use() 里扣掉的，此处重掷等于"这次消耗白给"
				if (com.watabou.utils.Random.Float()
						< com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.chargeResetChance()){
					charge = 100f;
					updateQuickslot();
					GLog.p( Messages.get(ClassArmor.class, "affix_charge_reset") );
				}
			}

		} else if (action.equals(AC_TRANSFER) && isHeroic()){
			//英雄甲「转移」：能力转移到另一件护甲（原先的护甲被销毁）。
			//2026-10-19：实现已整体上移到本基类 transferAbility(Hero)；旧代码误调 ClassArmor 的静态方法 → 编译失败，现改为调用本类实现
			transferAbility( hero );
		} else if (action.equals(AC_DETACH) && seal != null){
			BrokenSeal detaching = detachSeal();
			GLog.i( Messages.get(Armor.class, "detach_seal") );
			hero.sprite.operate(hero.pos);
			if (!detaching.collect()){
				Dungeon.level.drop(detaching, hero.pos);
			}
			updateQuickslot();
		} else if (action.equals(AC_DETACH_PANTY) && panty != null){
			EinoPanty detaching = detachPanty();
			GLog.i( Messages.get(EinoPanty.class, "detach") );
			hero.sprite.operate(hero.pos);
			if (detaching != null && !detaching.collect()){
				Dungeon.level.drop(detaching, hero.pos);
			}
			updateQuickslot();
		} else if (action.equals(AC_DETACH_TALISMAN) && talisman != null){
			Talisman detaching = detachTalisman();
			GLog.i( Messages.get(Talisman.class, "detach") );
			hero.sprite.operate(hero.pos);
			if (detaching != null && !detaching.collect()){
				Dungeon.level.drop(detaching, hero.pos);
			}
			updateQuickslot();
		}
	}

	@Override
	public boolean collect(Bag container) {
		if(super.collect(container)){
			if (Dungeon.hero != null && Dungeon.hero.isAlive() && isIdentified() && glyph != null){
				Catalog.setSeen(glyph.getClass());
				Statistics.itemTypesDiscovered.add(glyph.getClass());
			}
			return true;
		} else {
			return false;
		}
	}

	@Override
	public Item identify(boolean byHero) {
		if (glyph != null && byHero && Dungeon.hero != null && Dungeon.hero.isAlive()){
			Catalog.setSeen(glyph.getClass());
			Statistics.itemTypesDiscovered.add(glyph.getClass());
		}
		return super.identify(byHero);
	}

	public void setIDReady(){
		usesLeftToID = -1;
	}

	public boolean readyToIdentify(){
		return !isIdentified() && usesLeftToID <= 0;
	}

	@Override
	public boolean doEquip( Hero hero ) {

		// 回归基本功：4~5 阶护甲拒绝装备
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BACK_TO_BASICS)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.isRestrictedGear(this)) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("回归基本功：无法装备 4~5 阶护甲");
			return false;
		}

		// 15/25% chance
		if (hero.heroClass != HeroClass.CLERIC && hero.hasTalent(Talent.HOLY_INTUITION)
				&& cursed && !cursedKnown
				&& Random.Int(20) < 1 + 2*hero.pointsInTalent(Talent.HOLY_INTUITION)){
			cursedKnown = true;
			GLog.p(Messages.get(this, "curse_detected"));
			return false;
		}

		detach(hero.belongings.backpack);

		Armor oldArmor = hero.belongings.armor;
		if (hero.belongings.armor == null || hero.belongings.armor.doUnequip( hero, true, false )) {
			
			hero.belongings.armor = this;
			//词条挑战：生命增幅随穿脱重算
			hero.updateHT( false );
			
			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(Armor.class, "equip_cursed") );
				//回撤防刷：诅咒护甲已穿上（无法取下），作废回撤记录，禁止用回撤把它脱下来
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.clearForCursedEquip();
			}
			
			((HeroSprite)hero.sprite).updateArmor();
			activate(hero);
			Talent.onItemEquipped(hero, this);
			hero.spend( timeToEquip( hero ) );

			if (Dungeon.hero.heroClass == HeroClass.WARRIOR && checkSeal() == null){
				BrokenSeal seal = oldArmor != null ? oldArmor.checkSeal() : null;
				if (seal != null && (!cursed || (seal.getGlyph() != null && seal.getGlyph().curse()))){

					GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.SEAL),
							Messages.titleCase(seal.trueName()),
							Messages.get(Armor.class, "seal_transfer"),
							Messages.get(Armor.class, "seal_transfer_yes"),
							Messages.get(Armor.class, "seal_transfer_no")){
						@Override
						protected void onSelect(int index) {
							super.onSelect(index);
							if (index == 0){
								seal.affixToArmor(Armor.this, oldArmor);
								updateQuickslot();
							}
							super.hide();
						}

						@Override
						public void hide() {
							//do nothing, must press button
						}
					});
				} else {
					hero.next();
				}
			} else {
				hero.next();
			}
			return true;
			
		} else {
			
			collect( hero.belongings.backpack );
			return false;
			
		}
	}

	@Override
	public void activate(Char ch) {
		if (seal != null) Buff.affect(ch, BrokenSeal.WarriorShield.class).setArmor(this);
		//马符咒贴甲：装备时挂载触发 BUFF（生命低于 15% 触发并消耗符咒）
		if (talisman instanceof com.shatteredpixel.shatteredpixeldungeon.items.talisman.HorseTalisman) {
			Buff.affect(ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanRegen.class).setupArmor(this);
		}
		//英雄甲：装备/读档时挂载主动技回充
		if (isHeroic()) ensureCharger(ch);
	}

	/** 英雄甲标记：王冠赋能置位（旧档的 ClassArmor 构造时亦置位）。 */
	public boolean isHeroic() {
		return heroic;
	}

	/**
	 * 护甲是否已经拥有自身的主动释放技能。
	 * 王冠的英雄甲能力与这些技能共用同一个护甲主动入口，不能叠加。
	 */
	public boolean hasIntrinsicActiveAbility() {
		return false;
	}

	/**
	 * 王冠赋能：给当前护甲就地打上英雄甲标记，给初始充能并挂载回充。
	 * 护甲本体与自身特效/充能均不改变。
	 */
	public void makeHeroic( Hero hero ) {
		heroic = true;
		charge = 50f;
		//英雄甲放入快捷栏：普通护甲的 defaultAction 为 null，会被快捷栏「选择物品」的判据
		//（itemSelectable: defaultAction() != null）过滤掉 → 英雄甲无法放进快捷栏。
		//这里补一个非空默认动作（与 ClassArmor 同款），使其可放入快捷栏；点击即施放主动技。
		defaultAction = AC_ABILITY;
		if (hero != null && isEquipped(hero)) ensureCharger(hero);
		updateQuickslot();
	}

	private void ensureCharger( Char ch ) {
		if (charger == null) {
			charger = new Charger();
			charger.attachTo(ch);
		}
	}

	/**
	 * 英雄甲「转移」：把英雄甲的能力转移到另一件护甲（原先的护甲会被销毁）。
	 *
	 * 2026-10-19 修复：本模组重构后「英雄甲」= **王冠赋能的普通护甲本体**（见 {@link #makeHeroic}），
	 * 不再是 ClassArmor 子类；而「转移」动作原先只在 ClassArmor.actions() / execute() 里注册与实现，
	 * 于是普通英雄甲上「转移」按钮消失（ClassArmor 子类不会出现在新局里）。
	 * 现与"主动技/充能已上移到基类"同向，把动作与实现一并上移到基类；ClassArmor 保留壳子时改为调用本方法，
	 * 两边共用同一份实现（行为与改动前完全一致）。
	 *
	 * 2026-10-21 修复：方向和对象搞反了。原实现把**目标甲**销毁、把其数值抄进旧甲本体；
	 * 现按文案改为「旧英雄甲销毁、能力与充能转移到目标甲本体」，目标甲保持自身类型与专属机制。
	 */
	public void transferAbility( Hero hero ) {

		GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.CROWN),
				Messages.get(ClassArmor.class, "transfer_title"),
				Messages.get(ClassArmor.class, "transfer_desc"),
				Messages.get(ClassArmor.class, "transfer_prompt"),
				Messages.get(ClassArmor.class, "transfer_cancel")){
			@Override
			protected void onSelect(int index) {
				if (index == 0){
					GameScene.selectItem(new WndBag.ItemSelector() {
						@Override
						public String textPrompt() {
							return Messages.get(ClassArmor.class, "transfer_prompt");
						}

						@Override
						public boolean itemSelectable(Item item) {
							//只能选择另一件普通护甲：排除自身，也排除其它英雄甲（英雄甲之间不能互相吞并）
							if (!(item instanceof Armor)) return false;
							Armor candidate = (Armor) item;
							return item != Armor.this && !candidate.isHeroic();
						}

						@Override
						public void onSelect(Item item) {
							if (item == null || item == Armor.this) return;

							Armor target = (Armor)item;
							Armor old = Armor.this;

							//旧英雄甲（Armor.this）在转移完成后销毁；王冠能力（充能）转移到目标甲。
							//2026-10-21 修复：旧实现把"目标甲"销毁、把其数值抄进旧甲本体 ——
							//与文案「原先的护甲会被销毁」相反，且目标甲的专属机制（钻石甲/巨石甲/
							//能量胸甲/星夜斗篷等）会丢失。现改为真正的"能力转移"。
							boolean oldEquipped = hero.belongings.armor == old;
							boolean targetEquipped = hero.belongings.armor == target;
							float oldCharge = old.charge;

							if (oldEquipped){
								//目标甲在背包：先赋能力再 doEquip（成功后 activate 会挂回充并刷新外观）
								boolean prevHeroic = target.heroic;
								float prevCharge = target.charge;
								String prevAction = target.defaultAction;
								target.heroic = true;
								target.charge = oldCharge;
								target.defaultAction = AC_ABILITY;
								if (!target.doEquip(hero)){
									//装备失败（回归基本功 / 诅咒鉴定等）：回滚，旧甲与目标甲都保持原样
									target.heroic = prevHeroic;
									target.charge = prevCharge;
									target.defaultAction = prevAction;
									updateQuickslot();
									return;
								}
								//旧甲已被换下并收进背包 → 销毁（连同其纹章/刻印）
								old.detachAll(hero.belongings.backpack);
							} else {
								target.heroic = true;
								target.charge = oldCharge;
								target.defaultAction = AC_ABILITY;
								if (targetEquipped){
									//目标甲正装备：补挂主动技回充并刷新外观
									target.activate(hero);
									if (hero.sprite instanceof HeroSprite) {
										((HeroSprite) hero.sprite).updateArmor();
									}
								}
								//旧甲不在身上（背包/容器内）→ 直接销毁
								old.detachAll(hero.belongings.backpack);
							}

							updateQuickslot();
							GLog.p( Messages.get(ClassArmor.class, "transfer_complete") );
							hero.sprite.operate(hero.pos);
							hero.sprite.emitter().burst( Speck.factory( Speck.CROWN), 12 );
							Sample.INSTANCE.play( Assets.Sounds.EVOKE );
							hero.spend(Actor.TICK);
							hero.busy();

						}
					});
				}
			}
		});

	}

	public void affixSeal(BrokenSeal seal){
		//与「永野一夏的胖次」互斥：已有胖次时拒绝贴纹章
		if (panty != null){
			GLog.w( Messages.get(EinoPanty.class, "seal_conflict") );
			return;
		}
		this.seal = seal;
		if (seal.level() > 0){
			//doesn't trigger upgrading logic such as affecting curses/glyphs
			int newLevel = trueLevel()+1;
			level(newLevel);
			Badges.validateItemLevelAquired(this);
		}
		if (seal.getGlyph() != null){
			inscribe(seal.getGlyph());
		}
		if (isEquipped(Dungeon.hero)){
			Buff.affect(Dungeon.hero, BrokenSeal.WarriorShield.class).setArmor(this);
		}
	}

	public BrokenSeal detachSeal(){
		if (seal != null){

			if (isEquipped(Dungeon.hero)) {
				BrokenSeal.WarriorShield sealBuff = Dungeon.hero.buff(BrokenSeal.WarriorShield.class);
				if (sealBuff != null) sealBuff.setArmor(null);
			}

			BrokenSeal detaching = seal;
			seal = null;

			if (detaching.level() > 0){
				degrade();
			}
			if (detaching.canTransferGlyph()){
				inscribe(null);
			} else {
				detaching.setGlyph(null);
			}
			return detaching;
		} else {
			return null;
		}
	}

	public BrokenSeal checkSeal(){
		return seal;
	}

	/**
	 * 护甲因耐久耗尽/破碎而消失前调用：自动卸下贴附的纹章并交还英雄（背包满则掉落原地）。
	 * 必须在 hero.belongings.armor 置空前调用，以正确解除 WarriorShield 绑定。
	 */
	public void detachSealOnBreak( Hero hero ){
		if (seal == null) return;
		BrokenSeal detaching = detachSeal();
		if (detaching == null) return;
		GLog.i( Messages.get(Armor.class, "detach_seal") );
		if (!detaching.collect()){
			Dungeon.level.drop( detaching, hero.pos );
		}
	}

	//==================== 永野一夏的胖次：贴附 / 拆卸 / 查询 ====================

	/** 贴附胖次（调用前须自行保证与纹章互斥）。 */
	public void affixPanty(EinoPanty panty){
		this.panty = panty;
	}

	/** 拆卸胖次：解除绑定并返回被拆下的胖次。 */
	public EinoPanty detachPanty(){
		EinoPanty detaching = panty;
		panty = null;
		return detaching;
	}

	public EinoPanty checkPanty(){
		return panty;
	}

	//==================== 符咒：贴附 / 拆卸 / 查询 ====================

	/** 贴附符咒（调用前须自行保证互斥）。 */
	public void affixTalisman(Talisman talisman){
		this.talisman = talisman;
	}

	/** 拆卸符咒：解除绑定并返回被拆下的符咒。 */
	public Talisman detachTalisman(){
		Talisman detaching = talisman;
		talisman = null;
		return detaching;
	}

	public Talisman checkTalisman(){
		return talisman;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )) {

			//英雄甲：卸下时解除主动技回充
			if (charger != null){
				charger.detach();
				charger = null;
			}
			hero.belongings.armor = null;
			((HeroSprite)hero.sprite).updateArmor();
			//词条挑战：生命增幅随穿脱重算
			hero.updateHT( false );

			BrokenSeal.WarriorShield sealBuff = hero.buff(BrokenSeal.WarriorShield.class);
			if (sealBuff != null) sealBuff.setArmor(null);

			return true;

		} else {

			return false;

		}
	}
	
	@Override
	public boolean isEquipped( Hero hero ) {
		return hero != null && hero.belongings.armor() == this;
	}

	public final int DRMax(){
		//变怪物挑战·巨钳螃蟹·坚硬护甲：背包无任何装备时装备防具抵挡面板最高值加成（其它情况 0）
		//传奇天赋·双重麻烦：与背包同款护甲成对时提升最大抵挡值（面板与实战同源）
		return DRMax(buffedLvl())
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.crabArmorPanelBonus( this, false )
				+ (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroublePaired( this )
					? com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroubleBonusMax() : 0);
	}

	public int DRMax(int lvl){
		if (Dungeon.isChallenged(Challenges.NO_ARMOR)){
			return 1 + tier + lvl + augment.defenseFactor(lvl);
		}

		int max = tier * (2 + lvl) + augment.defenseFactor(lvl);
		if (lvl > max){
			return ((lvl - max)+1)/2;
		} else {
			return max;
		}
	}

	public final int DRMin(){
		//变怪物挑战·巨钳螃蟹·坚硬护甲：背包无任何装备时装备防具抵挡面板最低值加成（其它情况 0）
		//传奇天赋·双重麻烦：与背包同款护甲成对时提升最小抵挡值（面板与实战同源）
		return DRMin(buffedLvl())
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.crabArmorPanelBonus( this, true )
				+ (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroublePaired( this )
					? com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroubleBonusMin() : 0);
	}

	public int DRMin(int lvl){
		if (Dungeon.isChallenged(Challenges.NO_ARMOR)){
			return 0;
		}

		int max = DRMax(lvl);
		if (lvl >= max){
			return (lvl - max);
		} else {
			return lvl;
		}
	}

	//This exists so we can test what a char's base evasion would be without armor affecting it
	//more ugly static vars yaaay~
	public static boolean testingNoArmDefSkill = false;
	
	public float evasionFactor( Char owner, float evasion ){
		if (testingNoArmDefSkill) return evasion;
		
		if (hasGlyph(Stone.class, owner) && !Stone.testingEvasion()){
			return 0;
		}
		
		if (owner instanceof Hero){
			int aEnc = STRReq() - ((Hero) owner).STR();
			if (aEnc > 0) evasion /= Math.pow(1.5, aEnc);
			
			Momentum momentum = owner.buff(Momentum.class);
			if (momentum != null){
				evasion += momentum.evasionBonus(((Hero) owner).lvl, Math.max(0, -aEnc));
			}
		}
		
		return evasion + augment.evasionFactor(buffedLvl());
	}
	
	public float speedFactor( Char owner, float speed ){
		
		if (owner instanceof Hero) {
			int aEnc = STRReq() - ((Hero) owner).STR();
			if (aEnc > 0) speed /= Math.pow(1.2, aEnc);
		}
		
		return speed;
		
	}

	//空手道护甲：攻速加成钩子（默认不干预，返回原攻击间隔）
	public float attackDelayFactor( Char owner, float delay ){
		return delay;
	}

	//空手道护甲：空手基础伤害区间；返回 null 表示不干预默认口径
	public int[] unarmedBaseDamage( int lvl ){
		return null;
	}
	
	@Override
	public int level() {
		int level = super.level();
		//TODO warrior's seal upgrade should probably be considered here too
		// instead of being part of true level
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}
	
	@Override
	public Item upgrade() {
		return upgrade( false );
	}
	
	@SuppressWarnings({"unchecked"})
	public Item upgrade( boolean inscribe ) {

		if (inscribe){
			if (glyph == null){
				inscribe( Glyph.random() );
			}
		} else if (glyph != null) {
			//chance to lose harden buff is 10/20/40/80/100% when upgrading from +6/7/8/9/10
			if (glyphHardened) {
				if (level() >= 6 && Random.Float(10) < Math.pow(2, level()-6)){
					glyphHardened = false;
				}

			//chance to remove curse is a static 33%
			} else if (hasCurseGlyph()){
				if (Random.Int(3) == 0) inscribe(null);

			//otherwise chance to lose glyph is 10/20/40/80/100% when upgrading from +4/5/6/7/8
			} else {

				//the chance from +4/5, and then +6 can be set to 0% with metamorphed runic transference
				int lossChanceStart = 4;
				if (Dungeon.hero != null && Dungeon.hero.heroClass != HeroClass.WARRIOR && Dungeon.hero.hasTalent(Talent.RUNIC_TRANSFERENCE)){
					lossChanceStart += 1+Dungeon.hero.pointsInTalent(Talent.RUNIC_TRANSFERENCE);
				}

				if (level() >= lossChanceStart && Random.Float(10) < Math.pow(2, level()-4)) {
					inscribe(null);
				}
			}
		}
		
		cursed = false;

		if (seal != null && seal.level() == 0)
			seal.upgrade();

		return super.upgrade();
	}
	
	public int proc( Char attacker, Char defender, int damage ) {

		//本次是否为"有效物理攻击"（进入护甲结算即物理路径；魔法伤害不走 proc）
		int incoming = damage;

		if (defender.buff(MagicImmune.class) == null) {
			Glyph trinityGlyph = null;
			//only when it's the hero or a char that uses the hero's armor
			if (Dungeon.hero.buff(BodyForm.BodyFormBuff.class) != null
					&& (defender == Dungeon.hero || defender instanceof PrismaticImage || defender instanceof ShadowClone.ShadowAlly)){
				trinityGlyph = Dungeon.hero.buff(BodyForm.BodyFormBuff.class).glyph();
				if (glyph != null && trinityGlyph != null && trinityGlyph.getClass() == glyph.getClass()){
					trinityGlyph = null;
				}
			}

			if (defender instanceof Hero && isEquipped((Hero) defender)
					&& defender.buff(HolyWard.HolyArmBuff.class) != null){
				if (glyph != null &&
						(((Hero) defender).subClass == HeroSubClass.PALADIN || hasCurseGlyph())){
					damage = glyph.proc( this, attacker, defender, damage );
				}
				if (trinityGlyph != null){
					damage = trinityGlyph.proc( this, attacker, defender, damage );
				}
				int blocking = ((Hero) defender).subClass == HeroSubClass.PALADIN ? 3 : 1;
				damage -= Math.round(blocking * Glyph.genericProcChanceMultiplier(defender));

			} else {
				if (glyph != null) {
					damage = glyph.proc(this, attacker, defender, damage);
				}
				if (trinityGlyph != null){
					damage = trinityGlyph.proc( this, attacker, defender, damage );
				}
				//so that this effect procs for allies using this armor via aura of protection
				if (defender.alignment == Dungeon.hero.alignment
						&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
						&& (Dungeon.level.distance(defender.pos, Dungeon.hero.pos) <= 2 || defender.buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)
						&& Dungeon.hero.buff(HolyWard.HolyArmBuff.class) != null) {
					int blocking = Dungeon.hero.subClass == HeroSubClass.PALADIN ? 3 : 1;
					damage -= Math.round(blocking * Glyph.genericProcChanceMultiplier(defender));
				}
			}
			damage = Math.max(damage, 0);
		}
		
		if (!levelKnown && defender == Dungeon.hero) {
			float uses = Math.min( availableUsesToID, Talent.itemIDSpeedFactor(Dungeon.hero, this) );
			availableUsesToID -= uses;
			usesLeftToID -= uses;
			if (usesLeftToID <= 0) {
				if (ShardOfOblivion.passiveIDDisabled()){
					if (usesLeftToID > -1){
						GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), name());
					}
					setIDReady();
				} else {
					identify();
					GLog.p(Messages.get(Armor.class, "identify"));
					Badges.validateItemLevelAquired(this);
				}
			}
		}
		
		//「永野一夏的胖次」贴膜效果：每次受到物理攻击后恢复生命（受治疗增幅）
		if (panty != null && incoming > 0 && defender.isAlive()
				&& defender instanceof Hero && isEquipped((Hero)defender)) {
			int heal = LegendTalentFuncs.ampHeal( (Hero)defender, PANTY_ARMOR_HEAL );
			if (heal > 0 && defender.HP < defender.HT) {
				defender.HP = Math.min( defender.HT, defender.HP + heal );
				if (defender.sprite != null) {
					defender.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}

		return damage;
	}

	@Override
	public void onHeroGainExp(float levelPercent, Hero hero) {
		levelPercent *= Talent.itemIDSpeedFactor(hero, this);
		if (!levelKnown && isEquipped(hero) && availableUsesToID <= USES_TO_ID/2f) {
			//gains enough uses to ID over 0.5 levels
			availableUsesToID = Math.min(USES_TO_ID/2f, availableUsesToID + levelPercent * USES_TO_ID);
		}
	}
	
	@Override
	public String name() {
		if (isEquipped(Dungeon.hero) && !hasCurseGlyph() && Dungeon.hero.buff(HolyWard.HolyArmBuff.class) != null
			&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || glyph == null)){
				return Messages.get(HolyWard.class, "glyph_name", super.name());
			} else {
				return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.name( super.name() ) : super.name();

		}
	}

	/**
	 * 护甲自身的状态角标。子类若有自身充能/进度显示，请覆写本方法，不要直接覆写 {@link #status()}，
	 * 以便英雄甲主动技充能与护甲自身充能并存显示。
	 */
	protected String ownStatus() {
		return super.status();
	}

	@Override
	public String status() {
		String own = ownStatus();
		if (isHeroic()){
			String ability = Messages.format( "%.0f%%", Math.floor(charge) );
			if (own != null && !own.equals("")){
				return Messages.get(Armor.class, "status_both", ability, own);
			}
			return ability;
		}
		return own;
	}

	/**
	 * 英雄甲图标：按英雄职业取对应职业英雄甲贴图；自定义职业或无英雄时退回护甲本体图标。
	 */
	protected int heroicIcon() {
		Hero h = Dungeon.hero;
		if (h != null && h.heroClass != null){
			switch (h.heroClass){
				case WARRIOR:   return ItemSpriteSheet.ARMOR_WARRIOR;
				case ROGUE:     return ItemSpriteSheet.ARMOR_ROGUE;
				case MAGE:      return ItemSpriteSheet.ARMOR_MAGE;
				case HUNTRESS:  return ItemSpriteSheet.ARMOR_HUNTRESS;
				case DUELIST:   return ItemSpriteSheet.ARMOR_DUELIST;
				case CLERIC:    return ItemSpriteSheet.ARMOR_CLERIC;
				//自定义职业：暂用对应职业英雄甲的占位图标（与 ClassArmor 子类保持一致）
				case STRONGMAN:      return ItemSpriteSheet.ARMOR_WARRIOR;
				case NECROMANCER:    return ItemSpriteSheet.ARMOR_MAGE;
				case ZEALOT:         return ItemSpriteSheet.ARMOR_ROGUE;
				case ELEMENTAL_ELF:  return ItemSpriteSheet.ARMOR_HUNTRESS;
				case KNIGHT:         return ItemSpriteSheet.ARMOR_MAIL;
				case JIANXIAN:       return ItemSpriteSheet.JIANXIAN_ARMOR;
				default:        break;
			}
		}
		return super.image();
	}

	@Override
	public int image() {
		return heroic ? heroicIcon() : super.image();
	}

	@Override
	public String desc() {
		String desc = super.desc();

		if (isHeroic() && Dungeon.hero != null && Dungeon.hero.belongings.contains(this)) {
			ArmorAbility ability = Dungeon.hero.armorAbility;
			if (ability != null) {
				desc += "\n\n" + ability.shortDesc();
				float chargeUse = ability.chargeUse(Dungeon.hero);
				//trinity has variable charge cost
				if (!(ability instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cleric.Trinity)) {
					desc += " " + Messages.get(ClassArmor.class, "charge_use", Messages.decimalFormat("#.##", chargeUse));
				}
			} else {
				desc += "\n\n" + "_" + Messages.get(ClassArmor.class, "no_ability") + "_";
			}
		}

		return desc;
	}
	
	@Override
	public String info() {
		String info = super.info();
		
		if (isIdentified()) {
			//词条挑战·装备描述统一化（T6）：鉴定后该行数值改为「实际防御」
			//（基础 DR + 本甲「防御力增幅」词条 - 力量不足惩罚；与 Hero.drRoll 同源）
			int affix = affixValue( com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix.DEFENSE.id() );
			int strPenalty = 0;
			if (Dungeon.hero != null && STRReq() > Dungeon.hero.STR()){
				strPenalty = 2 * (STRReq() - Dungeon.hero.STR());
			}
			int drMin = Math.max(0, DRMin() + affix - strPenalty);
			int drMax = Math.max(0, DRMax() + affix - strPenalty);

			//刻印·铁皮（2026-10-20）：抵挡值已被换算为百分比物理减伤，该行同步显示百分比区间
			if (glyph instanceof IronHide) {
				int[] drPct = IronHide.pctRange(DRMin(), DRMax());
				info += "\n\n" + Messages.get(Armor.class, "curr_absorb_percent", tier, drPct[0], drPct[1], STRReq());
			} else {
				info += "\n\n" + Messages.get(Armor.class, "curr_absorb", tier, drMin, drMax, STRReq());
			}

			//骑士·因为怕痛：显示百分比物理减伤
			if (knightPercentConverted()){
				info += "\n" + Messages.get(Armor.class, "knight_percent",
						Math.round(knightPctMin * 100), Math.round(knightPctMax * 100));
			}

			if (Dungeon.hero != null && STRReq() > Dungeon.hero.STR()) {
				info += " " + Messages.get(Armor.class, "too_heavy");
			}
		} else {
			//未鉴定：只显示 0 级（基础）数值，不泄露等级与词条
			//刻印·铁皮：基础抵挡值同样按公式换算为百分比显示
			if (glyph instanceof IronHide) {
				int[] drPct = IronHide.pctRange(DRMin(0), DRMax(0));
				info += "\n\n" + Messages.get(Armor.class, "avg_absorb_percent", tier, drPct[0], drPct[1], STRReq(0));
			} else {
				info += "\n\n" + Messages.get(Armor.class, "avg_absorb", tier, DRMin(0), DRMax(0), STRReq(0));
			}

			if (Dungeon.hero != null && STRReq(0) > Dungeon.hero.STR()) {
				info += " " + Messages.get(Armor.class, "probably_too_heavy");
			}
		}

		switch (augment) {
			case EVASION:
				info += " " + Messages.get(Armor.class, "evasion");
				break;
			case DEFENSE:
				info += " " + Messages.get(Armor.class, "defense");
				break;
			case NONE:
		}

		if (isEquipped(Dungeon.hero) && !hasCurseGlyph() && Dungeon.hero.buff(HolyWard.HolyArmBuff.class) != null
				&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || glyph == null)){
			info += "\n\n" + Messages.capitalize(Messages.get(Armor.class, "inscribed", Messages.get(HolyWard.class, "glyph_name", Messages.get(Glyph.class, "glyph"))));
			info += " " + Messages.get(HolyWard.class, "glyph_desc");
		} else if (glyph != null  && (cursedKnown || !glyph.curse())) {
			info += "\n\n" +  Messages.capitalize(Messages.get(Armor.class, "inscribed", glyph.name()));
			if (glyphHardened) info += " " + Messages.get(Armor.class, "glyph_hardened");
			info += " " + glyph.desc();
		} else if (glyphHardened){
			info += "\n\n" + Messages.get(Armor.class, "hardened_no_glyph");
		}
		
		//「永野一夏的胖次」贴膜：额外效果描述
		if (panty != null) {
			info += "\n\n" + Messages.get(EinoPanty.class, "armor_effect", PANTY_ARMOR_HEAL);
		}

		if (cursed && isEquipped( Dungeon.hero )) {
			info += "\n\n" + Messages.get(Armor.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Armor.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			if (glyph != null && glyph.curse()) {
				info += "\n\n" + Messages.get(Armor.class, "weak_cursed");
			} else {
				info += "\n\n" + Messages.get(Armor.class, "not_cursed");
			}
		}

		if (seal != null) {
			info += "\n\n" + Messages.get(Armor.class, "seal_attached", seal.maxShield(tier, level()));
		}

		//词条挑战：鉴定后追加词条行
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		
		return info;
	}

	@Override
	public Emitter emitter() {
		if (seal == null) return super.emitter();
		Emitter emitter = new Emitter();
		emitter.pos(ItemSpriteSheet.film.width(image)/2f + 2f, ItemSpriteSheet.film.height(image)/3f);
		emitter.fillTarget = false;
		emitter.pour(Speck.factory( Speck.RED_LIGHT ), 0.6f);
		return emitter;
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public Item random() {
		//+0: 75% (3/4)
		//+1: 20% (4/20)
		//+2: 5%  (1/20)
		int n = 0;
		if (Random.Int(4) == 0) {
			n++;
			if (Random.Int(5) == 0) {
				n++;
			}
		}
		level(n);

		//we use a separate RNG here so that variance due to things like parchment scrap
		//does not affect levelgen
		Random.pushGenerator(Random.Long());

			//30% chance to be cursed
			//15% chance to be inscribed
			float effectRoll = Random.Float();
			//观察者模式设定（2026-10-07）：出现的物品都不带诅咒 —— 跳过随机诅咒掷点，铭文掷点照旧
			if (!SpectatorMode.active && effectRoll < baseCursedChance() * ParchmentScrap.curseChanceMultiplier()) {
				inscribe(Glyph.randomCurse());
				cursed = true;
			} else if (effectRoll >= 1f - (0.15f * ParchmentScrap.enchantChanceMultiplier())){
				inscribe();
			}

		Random.popGenerator();

		gemSlots.initRandom();

		return this;
	}

	/**
	 * 生成时的基础携带诅咒概率（默认 30%）。
	 * 幽魂布甲（GhostClothArmor）覆写为 0.45f（+15 个百分点，玩家口径 2026-11-03）。
	 */
	protected float baseCursedChance() {
		return 0.3f;
	}

	public int STRReq() {
		if (forcedSTR > 0) return forcedSTR; //异蛇之眼：强制力量需求
		return STRReq( level() );
	}

	public int STRReq(int lvl){
		return applyMasteryPotion( STRReq(tier, lvl) );
	}

	/**
	 * 肌肉记忆合剂：已服用时力量需求 -2（最低 1）。
	 * 所有重写 STRReq(int) 的子类统一在返回处套用本方法，避免基类与子类重复扣减。
	 */
	protected int applyMasteryPotion(int req){
		return masteryPotionBonus ? Math.max( 1, req - 2 ) : req;
	}

	protected static int STRReq(int tier, int lvl){
		lvl = Math.max(0, lvl);

		//strength req decreases at +1,+3,+6,+10,etc.
		return (8 + Math.round(tier * 2)) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
	}
	
	@Override
	public int value() {
		return vanillaValue();
	}

	/**
	 * 原版护甲定价公式（无视子类覆写）。
	 * 玩家出售价统一用这个值，保证自定义护甲和同阶原版护甲卖价一致（见 Shopkeeper.playerSellValue）。
	 */
	public int vanillaValue() {
		if (seal != null) return 0;

		int price = 20 * tier;
		if (hasGoodGlyph()) {
			price *= 1.5;
		}
		if (cursedKnown && (cursed || hasCurseGlyph())) {
			price /= 2;
		}
		if (levelKnown && level() > 0) {
			price *= (level() + 1);
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}

	public Armor inscribe( Glyph glyph ) {
		if (glyph == null || !glyph.curse()) curseInfusionBonus = false;
		this.glyph = glyph;
		updateQuickslot();
		//the hero needs runic transference to actually transfer, but we still attach the glyph here
		// in case they take that talent in the future
		if (seal != null){
			seal.setGlyph(glyph);
		}
		if (glyph != null && isIdentified() && Dungeon.hero != null
				&& Dungeon.hero.isAlive() && Dungeon.hero.belongings.contains(this)){
			Catalog.setSeen(glyph.getClass());
			Statistics.itemTypesDiscovered.add(glyph.getClass());
		}
		return this;
	}

	@SuppressWarnings({"unchecked"})
	public Armor inscribe() {

		Class<? extends Glyph> oldGlyphClass = glyph != null ? glyph.getClass() : null;
		Glyph gl = Glyph.random( oldGlyphClass );

		return inscribe( gl );
	}

	public boolean hasGlyph(Class<?extends Glyph> type, Char owner) {
		if (owner.buff(MagicImmune.class) != null) {
			return false;
		} else if (glyph != null
				&& !glyph.curse()
				&& owner instanceof Hero
				&& isEquipped((Hero) owner)
				&& owner.buff(HolyWard.HolyArmBuff.class) != null
				&& ((Hero) owner).subClass != HeroSubClass.PALADIN){
			return false;
		} else if (owner.buff(BodyForm.BodyFormBuff.class) != null
				&& owner.buff(BodyForm.BodyFormBuff.class).glyph() != null
				&& owner.buff(BodyForm.BodyFormBuff.class).glyph().getClass().equals(type)){
			return true;
		} else if (glyph != null) {
			return glyph.getClass() == type;
		} else {
			return false;
		}
	}

	//these are not used to process specific glyph effects, so magic immune doesn't affect them
	public boolean hasGoodGlyph(){
		return glyph != null && !glyph.curse();
	}

	public boolean hasCurseGlyph(){
		return glyph != null && glyph.curse();
	}

	private static ItemSprite.Glowing HOLY = new ItemSprite.Glowing( 0xFFFF00 );

	@Override
	public ItemSprite.Glowing glowing() {
		if (isEquipped(Dungeon.hero) && !hasCurseGlyph() && Dungeon.hero.buff(HolyWard.HolyArmBuff.class) != null
				&& (Dungeon.hero.subClass != HeroSubClass.PALADIN || glyph == null)){
			return HOLY;
		} else {
			return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.glowing() : null;
		}
	}
	
	/**
	 * 英雄甲主动技回充：每回合按 1/500 速度回充（约 500 回合回满），受能量之戒增幅。
	 * 非静态内部类：存档系统会跳过，读档时由 {@link #activate(Char)} 重挂。
	 */
	public class Charger extends Buff {

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				//if we're loading in and the hero has partially spent a turn, delay for 1 turn
				if (target instanceof Hero && Dungeon.hero == null && cooldown() == 0 && target.cooldown() > 0) {
					spend(TICK);
				}
				return true;
			}
			return false;
		}

		@Override
		public boolean act() {
			if (Regeneration.regenOn()) {
				float chargeGain = 100 / 500f; //500 turns to full charge
				chargeGain *= RingOfEnergy.armorChargeMultiplier(target);
				charge += chargeGain;
				updateQuickslot();
				if (charge > 100) {
					charge = 100;
				}
			}
			spend(TICK);
			return true;
		}
	}

	public static abstract class Glyph implements Bundlable {
		
		public static final Class<?>[] common = new Class<?>[]{
				Obfuscation.class, Swiftness.class, Viscosity.class, Potential.class };

		public static final Class<?>[] uncommon = new Class<?>[]{
				Brimstone.class, Stone.class, Entanglement.class,
				Repulsion.class, Camouflage.class, Flow.class, IronHide.class };

		public static final Class<?>[] rare = new Class<?>[]{
				Affection.class, AntiMagic.class, Thorns.class };

		public static final float[] typeChances = new float[]{
				50, //12.5% each
				40, //6.67% each
				10  //3.33% each
		};

		public static final Class<?>[] curses = new Class<?>[]{
				AntiEntropy.class, Corrosion.class, Displacement.class, LifeTransfer.class, Metabolism.class,
				Multiplicity.class, Stench.class, Overgrowth.class, Bulk.class
		};
		
		public abstract int proc( Armor armor, Char attacker, Char defender, int damage );

		protected float procChanceMultiplier( Char defender ){
			return genericProcChanceMultiplier( defender );
		}

		public static float genericProcChanceMultiplier( Char defender ){
			float multi = RingOfArcana.enchantPowerMultiplier(defender)
					* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.enchantBoostArmor();

			if (Dungeon.hero.alignment == defender.alignment
					&& Dungeon.hero.buff(AuraOfProtection.AuraBuff.class) != null
					&& (Dungeon.level.distance(defender.pos, Dungeon.hero.pos) <= 2 || defender.buff(LifeLinkSpell.LifeLinkSpellBuff.class) != null)){
				multi += 0.25f + 0.25f*Dungeon.hero.pointsInTalent(Talent.AURA_OF_PROTECTION);
			}

			return multi;
		}
		
		public String name() {
			if (!curse())
				return name( Messages.get(this, "glyph") );
			else
				return name( Messages.get(Item.class, "curse"));
		}
		
		public String name( String armorName ) {
			return Messages.get(this, "name", armorName);
		}

		public String desc() {
			return Messages.get(this, "desc");
		}

		public boolean curse() {
			return false;
		}
		
		@Override
		public void restoreFromBundle( Bundle bundle ) {
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
		}
		
		public abstract ItemSprite.Glowing glowing();

		@SuppressWarnings("unchecked")
		public static Glyph random( Class<? extends Glyph> ... toIgnore ) {
			switch(Random.chances(typeChances)){
				case 0: default:
					return randomCommon( toIgnore );
				case 1:
					return randomUncommon( toIgnore );
				case 2:
					return randomRare( toIgnore );
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Glyph randomCommon( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(common));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Glyph randomUncommon( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(uncommon));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Glyph randomRare( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(rare));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}
		
		@SuppressWarnings("unchecked")
		public static Glyph randomCurse( Class<? extends Glyph> ... toIgnore ){
			ArrayList<Class<?>> glyphs = new ArrayList<>(Arrays.asList(curses));
			glyphs.removeAll(Arrays.asList(toIgnore));
			if (glyphs.isEmpty()) {
				return random();
			} else {
				return (Glyph) Reflection.newInstance(Random.element(glyphs));
			}
		}
		
	}
}

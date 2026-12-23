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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

/**
 * 升级套件：稀有消耗品。
 * 使用：将装备强化为金形态（等级/附魔/刻印/打磨/能量全部保留，仅模型改变与原效果解锁）：
 *  - 银尖枪 → 金尖枪（解锁龙胆突刺护盾额外效果）
 *  - 铁铲 → 金铁铲（挖掘1回合、墓碑不出鬼魂、伤害提升）
 *  - 链枷 → 金链枷（攻击命中时20%概率麻痹敌人1回合）
 *  - 弯刀 → 金弯刀（攻击附带+2穿甲）
 *  - 板甲 → 金板甲（每受到4点实际伤害，伤害-1）
 *  - 魔法板甲 → 魔法金板甲（抵挡上限+1、护盾每级+5点、战斗前3回合+20%闪避率）
 *  - 铁三叉戟 → 金三叉戟（伤害+2~3、升级曲线改+1/+3，命中无防御敌人50%流血3回合）
 *  - 不完整的海神三叉戟 → 充能（primed）：扔进电场后升阶为海神三叉戟（保留等级/附魔/词条等一切）
 *  - 海盗弯刀 → 金海盗弯刀（伤害+3~4，击杀敌人15%概率掉落20~100金币）
 *  - 小镰刀 → 金小镰刀（伤害+3~6、升级曲线改+1/+3）
 *  - 马来剑 → 金马来剑（伤害+1~3、升级曲线改+1/+3，流血强度+1）
 *  - 水流护甲 → 寒冰护甲（2026-11-14 新增：保留等级/附魔/刻印/词条/诅咒/鉴定；与冰场自动转化路径并存）
 * 其他用途：售出价 300 金币；可放入炼金釜，消耗 2 炼金能量变为升级卷轴。
 */
@SuppressWarnings({"unchecked"})
public class UpgradeKit extends Item {

	{
		image = ItemSpriteSheet.UPGRADE_KIT;

		stackable = true;

		defaultAction = AC_USE;

		bones = true;
	}

	private static final String AC_USE = "USE";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_USE)) {

			curUser = hero;
			GameScene.selectItem(itemSelector);

		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//售出价 300 金币
	@Override
	public int value() {
		return 300;
	}

	/**
	 * 该物品是否可被升级套件强化（选择器与村民护送奖励窗共用同一判定，避免两处逻辑漂移）。
	 * 仅未强化的银尖枪/铁铲/链枷/弯刀/板甲/铁三叉戟/海盗弯刀/小镰刀/马来剑可被强化为金形态；
	 * 神王之剑可逐级进阶（1~4阶 → 下一阶）；
	 * 中世纪骑士铠甲：仅牧师（Cleric职业）可转化为圣骑士铠甲。
	 */
	public static boolean canUpgrade(Item item) {
		if (item == null) return false;
		return (item instanceof SilverSpear && !((SilverSpear) item).golden)
				|| (item instanceof SerpentSpear && !((SerpentSpear) item).isGolden())
				|| (item instanceof IronShovel && !((IronShovel) item).golden)
				|| (item instanceof Flail && !((Flail) item).golden)
				|| (item instanceof Scimitar && !((Scimitar) item).golden)
				|| (item instanceof KnightPlateArmor && !((KnightPlateArmor) item).golden)
				|| (item instanceof MagicPlateArmor && !((MagicPlateArmor) item).golden)
				|| (item instanceof IronTrident && !((IronTrident) item).golden)
			|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident
				&& !((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident) item).primed)
				|| (item instanceof PirateScimitar && !((PirateScimitar) item).golden)
				|| (item instanceof SmallSickle && !((SmallSickle) item).golden)
				|| (item instanceof MalaySword && !((MalaySword) item).golden)
				|| (item instanceof SpiritSpear && !((SpiritSpear) item).upgraded)
				|| (item instanceof TuningFork && ((TuningFork) item).form < TuningFork.MAX_FORM)
				|| (item instanceof GodKingSword && ((GodKingSword) item).form < GodKingSword.MAX_FORM)
				|| (item instanceof DarkKnightSword && ((DarkKnightSword) item).form < DarkKnightSword.MAX_FORM)
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword) item).form == 1)
				|| item instanceof StarNightCloak  //星夜斗篷 → 宇宙斗篷
				|| item instanceof WaterFlowArmor  //水流护甲 → 寒冰护甲（2026-11-14 新增；冰场特殊转化路径并存，见 IceArmorFuncs）
				//自爆铠甲 → 高爆铠甲；生命结晶甲 → 完美生命结晶甲（2026-11-18）
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HighExplosiveArmor))
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PerfectLifeCrystalArmor))
				//双月刃 → 双华月刃（须先在营地商人处解锁双华月刃）
				|| (item instanceof DualMoonBlade && !(item instanceof DualHuaMoonBlade)
					&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(DualHuaMoonBlade.class))
				|| (item instanceof MedievalKnightArmor
					&& Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.CLERIC)  //中世纪骑士铠甲 → 圣骑士铠甲（牧师限定）
				//超级饰品（2026-10-29）：原版饰品用升级套件只标记「可进化」，不消耗套件
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.canEvolve(item.getClass())
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket) item).superEligible)
				//超级旋风陷阱：超*陷阱元件已标记 → 允许二次进阶标记
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap)
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism) item).superEligible)
				//烈火之心 → 阎魔之心（升级套件直接进阶，消耗 1 个套件）
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart))
				//死神镰刀 → 真*死神镰刀（升级套件就地进阶，保留等级/附魔/词条/打磨/诅咒）
				|| (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe) item).trueForm);
	}

	/**
	 * 英雄所有背包（主背包 + 各种收纳袋）中是否存在可被升级套件升级的物品。
	 * 村民护送奖励窗用它决定是否追加黄色提示文本。
	 */
	public static boolean anyUpgradableInBags(Hero hero) {
		if (hero == null || hero.belongings == null) return false;
		for (Bag bag : hero.belongings.getBags()) {
			for (Item it : bag.items) {
				if (canUpgrade(it)) return true;
			}
		}
		return false;
	}

	/**
	 * 该装备是否为升级套装强化出的「金形态」（带"金"前缀）。
	 * 金形态装备在商店的玩家卖出价 ×4（见 Shopkeeper.playerSellValue）。
	 */
	public static boolean isGolden(Item item) {
		if (item == null) return false;
		if (item instanceof SilverSpear      && ((SilverSpear) item).golden)      return true; //金尖枪
		if (item instanceof SerpentSpear     && ((SerpentSpear) item).isGolden()) return true;
		if (item instanceof IronShovel       && ((IronShovel) item).golden)       return true; //金铁铲
		if (item instanceof Flail            && ((Flail) item).golden)            return true; //金链枷
		if (item instanceof Scimitar         && ((Scimitar) item).golden)         return true; //金弯刀
		if (item instanceof KnightPlateArmor && ((KnightPlateArmor) item).golden) return true; //金板甲
		if (item instanceof MagicPlateArmor  && ((MagicPlateArmor) item).golden)  return true; //魔法金板甲
		if (item instanceof IronTrident      && ((IronTrident) item).golden)      return true; //金三叉戟
		if (item instanceof PirateScimitar   && ((PirateScimitar) item).golden)   return true; //金海盗弯刀
		if (item instanceof SmallSickle      && ((SmallSickle) item).golden)      return true; //金小镰刀
		if (item instanceof MalaySword       && ((MalaySword) item).golden)       return true; //金马来剑
		if (item instanceof SpiritSpear      && ((SpiritSpear) item).upgraded)    return true; //金尖枪(成长之矛进阶)
		return false;
	}

	private final WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(UpgradeKit.class, "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return canUpgrade(item);
		}

		@Override
		public void onSelect(Item item) {
			//超级饰品：原版饰品只标记「可进化」，不消耗升级套件
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket
					&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.canEvolve(item.getClass())
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket) item).superEligible){
				((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket) item).superEligible = true;
				GLog.p(Messages.get(UpgradeKit.class, "trinket_marked", item.name()));
				Item.updateQuickslot();
				return;
			}
			//超*陷阱元件：只标记「可二次进阶」，不消耗升级套件
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperWhirlTrap)
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism) item).superEligible){
				((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrapMechanism) item).superEligible = true;
				GLog.p(Messages.get(UpgradeKit.class, "trap_marked", item.name()));
				Item.updateQuickslot();
				return;
			}

			//烈火之心 → 阎魔之心（消耗 1 个升级套件）
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart)) {
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart old =
						(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperFlameHeart) item;
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart enma =
						new com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart();
				enma.level(old.level());
				enma.transmuted = old.transmuted;
				old.detach(curUser.belongings.backpack);
				if (!enma.collect()) {
					Dungeon.level.drop(enma, curUser.pos);
				}
				Item.updateQuickslot();
				consumeOne(enma.name());
				return;
			}

			if (item instanceof SerpentSpear && !((SerpentSpear) item).isGolden()) {
				((SerpentSpear) item).gild();
				applyGold(item, ItemSpriteSheet.GOLDEN_SERPENT_SPEAR);
			} else if (item instanceof SilverSpear && !((SilverSpear) item).golden) {
				((SilverSpear) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_SPEAR );
			} else if (item instanceof IronShovel && !((IronShovel) item).golden) {
				((IronShovel) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLDEN_SHOVEL );
			} else if (item instanceof Flail && !((Flail) item).golden) {
				((Flail) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_FLAIL );
			} else if (item instanceof Scimitar && !((Scimitar) item).golden) {
				((Scimitar) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_SCIMITAR );
			} else if (item instanceof KnightPlateArmor && !((KnightPlateArmor) item).golden) {
				((KnightPlateArmor) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_KNIGHT_PLATE );
			} else if (item instanceof MagicPlateArmor && !((MagicPlateArmor) item).golden) {
				((MagicPlateArmor) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_MAGIC_PLATE );
			} else if (item instanceof IronTrident && !((IronTrident) item).golden) {
				((IronTrident) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_TRIDENT );
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident) item).primed) {
				//不完整的海神三叉戟：套件充能（primed 标记持久化），扔进电场完成升阶仪式（消耗 1 个升级套件）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident trident =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident) item;
				trident.primed = true;
				Item.updateQuickslot();
				GLog.p( Messages.get( trident, "primed_log" ) );
				consumeOne( trident.name() );
			} else if (item instanceof PirateScimitar && !((PirateScimitar) item).golden) {
				((PirateScimitar) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_PIRATE_SCIMITAR );
			} else if (item instanceof SmallSickle && !((SmallSickle) item).golden) {
				((SmallSickle) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_SMALL_SICKLE );
			} else if (item instanceof MalaySword && !((MalaySword) item).golden) {
				((MalaySword) item).golden = true;
				applyGold( item, ItemSpriteSheet.GOLD_MALAY_SWORD );
			} else if (item instanceof SpiritSpear && !((SpiritSpear) item).upgraded) {
				((SpiritSpear) item).upgraded = true;
				applyGold( item, ItemSpriteSheet.TREE_SPEAR );
			} else if (item instanceof GodKingSword && ((GodKingSword) item).form < GodKingSword.MAX_FORM) {
				GodKingSword sword = (GodKingSword) item;
				sword.form++;
				sword.syncForm();
				//火刃充能：进阶后重新充满
				sword.charges = GodKingSword.MAX_CHARGES;
				sword.partialCharge = 0f;
				//形态4 需要充能追踪器，其它形态移除（避免残留）
				if (Dungeon.hero != null){
					GodKingSword.BladeCharge bc = Dungeon.hero.buff(GodKingSword.BladeCharge.class);
					if (sword.form == 4 && sword.isEquipped(Dungeon.hero)){
						Buff.affect(Dungeon.hero, GodKingSword.BladeCharge.class);
					} else if (bc != null){
						bc.detach();
					}
				}
				Item.updateQuickslot();
				//成就「神王降临」：本局内进阶到第 5 阶（炽天使之剑）
				if (sword.form >= GodKingSword.MAX_FORM) {
					com.shatteredpixel.shatteredpixeldungeon.Badges.validateGodkingDescent();
				}
				consumeGodKing( sword.name() );
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword) item).form == 1) {
				//神圣之剑：一阶 → 二阶（就地改 form，保留等级/词条/附魔/刻印/打磨/诅咒；消耗 1 个升级套件）
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword holy =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword) item;
				holy.upgradeByKit();
				Item.updateQuickslot();
				consumeOne( holy.name() );
			} else if (item instanceof StarNightCloak) {
				//星夜斗篷 → 宇宙斗篷（保留等级/刻印/充能；消耗 1 个升级套件）
				StarNightCloak star = (StarNightCloak) item;
				CosmicCloak cosmic = new CosmicCloak();
				cosmic.level( star.level() );
				cosmic.glyph = star.glyph;
				cosmic.glyphHardened = star.glyphHardened;
				cosmic.curseInfusionBonus = star.curseInfusionBonus;
				cosmic.chargePct = star.chargePct;
				cosmic.chargePartial = star.chargePartial;
				cosmic.cursed = star.cursed;
				cosmic.cursedKnown = star.cursedKnown;
				cosmic.identify();

				//词条挑战：继承星夜斗篷的既有词条；若没有则在升级产出时掷点（参考英雄圣剑）
				if (star.hasAffixes()){
					for (int[] a : star.affixes()){
						cosmic.addAffix( a[0], a[1] );
					}
				}
				AffixRoller.tryAffix( cosmic );

				if (star.isEquipped( curUser )){
					//装备中：脱下旧斗篷 → 穿上新斗篷（保持护甲槽）
					star.cursed = false; //允许脱下
					star.doUnequip( curUser, false, false );
					cosmic.doEquip( curUser );
				} else {
					//背包中：原容器移除 → 新斗篷入包（放不下则掉落脚下）
					star.detach( curUser.belongings.backpack );
					if (!cosmic.collect()){
						Dungeon.level.drop( cosmic, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumeOne( cosmic.name() );
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HighExplosiveArmor)) {
				//自爆铠甲 → 高爆铠甲（2026-11-18：保留等级/附魔/刻印/词条/诅咒/充能；消耗 1 个升级套件）
				com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor blast =
						(com.shatteredpixel.shatteredpixeldungeon.items.armor.BlastArmor) item;
				com.shatteredpixel.shatteredpixeldungeon.items.armor.HighExplosiveArmor high =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.HighExplosiveArmor();
				high.level( blast.trueLevel() );
				high.glyph = blast.glyph;
				high.glyphHardened = blast.glyphHardened;
				high.curseInfusionBonus = blast.curseInfusionBonus;
				high.copyChargeFrom( blast );
				high.cursed = blast.cursed;
				high.cursedKnown = blast.cursedKnown;
				high.identify();
				if (blast.hasAffixes()){
					for (int[] a : blast.affixes()){
						high.addAffix( a[0], a[1] );
					}
				}

				if (blast.isEquipped( curUser )){
					blast.cursed = false;
					blast.doUnequip( curUser, false, false );
					high.doEquip( curUser );
				} else {
					blast.detach( curUser.belongings.backpack );
					if (!high.collect()){
						Dungeon.level.drop( high, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumeOne( high.name() );
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor
					&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PerfectLifeCrystalArmor)) {
				//生命结晶甲 → 完美生命结晶甲（2026-11-18：保留等级/附魔/刻印/词条/耐久/诅咒；消耗 1 个升级套件）
				com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor crystal =
						(com.shatteredpixel.shatteredpixeldungeon.items.armor.LifeCrystalArmor) item;
				com.shatteredpixel.shatteredpixeldungeon.items.armor.PerfectLifeCrystalArmor perfect =
						new com.shatteredpixel.shatteredpixeldungeon.items.armor.PerfectLifeCrystalArmor();
				perfect.level( crystal.trueLevel() );
				perfect.glyph = crystal.glyph;
				perfect.glyphHardened = crystal.glyphHardened;
				perfect.curseInfusionBonus = crystal.curseInfusionBonus;
				perfect.copyDurabilityFrom( crystal );
				perfect.cursed = crystal.cursed;
				perfect.cursedKnown = crystal.cursedKnown;
				perfect.identify();
				if (crystal.hasAffixes()){
					for (int[] a : crystal.affixes()){
						perfect.addAffix( a[0], a[1] );
					}
				}

				if (crystal.isEquipped( curUser )){
					crystal.cursed = false;
					crystal.doUnequip( curUser, false, false );
					perfect.doEquip( curUser );
				} else {
					crystal.detach( curUser.belongings.backpack );
					if (!perfect.collect()){
						Dungeon.level.drop( perfect, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumeOne( perfect.name() );
			} else if (item instanceof WaterFlowArmor) {
				//水流护甲 → 寒冰护甲（2026-11-14 新增：保留等级/附魔/刻印/词条/诅咒/鉴定；消耗 1 个升级套件）
				//字段转移口径与冰场自动转化（IceArmorFuncs.transformWaterFlow）完全一致，两条进阶路径并存
				WaterFlowArmor water = (WaterFlowArmor) item;
				IceArmor ice = new IceArmor();
				ice.level( water.trueLevel() );
				ice.glyph = water.glyph;
				ice.glyphHardened = water.glyphHardened;
				ice.curseInfusionBonus = water.curseInfusionBonus;
				ice.cursed = water.cursed;
				ice.cursedKnown = water.cursedKnown;
				ice.identify();
				//词条挑战：继承水流护甲的既有词条（不变；不重掷）
				if (water.hasAffixes()){
					for (int[] a : water.affixes()){
						ice.addAffix( a[0], a[1] );
					}
				}

				if (water.isEquipped( curUser )){
					//装备中：脱下旧甲 → 穿上新甲（保持护甲槽）
					water.cursed = false; //允许脱下
					water.doUnequip( curUser, false, false );
					ice.doEquip( curUser );
				} else {
					//背包中：原容器移除 → 新甲入包（放不下则掉落脚下）
					water.detach( curUser.belongings.backpack );
					if (!ice.collect()){
						Dungeon.level.drop( ice, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumeOne( ice.name() );
			} else if (item instanceof MedievalKnightArmor
					&& Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.CLERIC) {
				//中世纪骑士铠甲 → 圣骑士铠甲（牧师专属；保留等级/刻印，不继承诅咒；消耗 1 个升级套件）
				MedievalKnightArmor medieval = (MedievalKnightArmor) item;
				PaladinArmor paladin = new PaladinArmor();
				paladin.level( medieval.trueLevel() );
				paladin.glyph = medieval.glyph;
				paladin.glyphHardened = medieval.glyphHardened;
				paladin.curseInfusionBonus = medieval.curseInfusionBonus;
				paladin.cursed = false;
				paladin.cursedKnown = true;
				paladin.identify();

				if (medieval.isEquipped( curUser )){
					//装备中：脱下旧甲 → 穿上新甲（保持护甲槽）
					medieval.cursed = false; //允许脱下
					medieval.doUnequip( curUser, false, false );
					paladin.doEquip( curUser );
				} else {
					//背包中：原容器移除 → 新甲入包（放不下则掉落脚下）
					medieval.detach( curUser.belongings.backpack );
					if (!paladin.collect()){
						Dungeon.level.drop( paladin, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumePaladin( paladin.name() );
			} else if (item instanceof DarkKnightSword && ((DarkKnightSword) item).form < DarkKnightSword.MAX_FORM) {
				//黑暗之剑：就地进阶（保留等级/附魔/刻印/打磨/词条，以及黑暗之魂的累积攻击力加成；消耗 1 个升级套件）
				DarkKnightSword sword = (DarkKnightSword) item;
				sword.form++;
				sword.syncForm();
				Item.updateQuickslot();
				consumeDarkSword();
			} else if (item instanceof DualMoonBlade && !(item instanceof DualHuaMoonBlade)) {
				//双月刃 → 双华月刃（须已解锁；保留等级/附魔/词条；产出即满充能；消耗 1 个升级套件）
				DualMoonBlade dual = (DualMoonBlade) item;
				DualHuaMoonBlade hua = new DualHuaMoonBlade();
				hua.level( dual.level() );
				hua.enchantment = dual.enchantment;
				hua.enchantHardened = dual.enchantHardened;
				hua.curseInfusionBonus = dual.curseInfusionBonus;
				hua.masteryPotionBonus = dual.masteryPotionBonus;
				hua.augment = dual.augment;
				hua.cursed = dual.cursed;
				hua.cursedKnown = dual.cursedKnown;
				hua.levelKnown = dual.levelKnown;
				hua.identify();

				//词条挑战：继承双月刃的既有词条；若没有则在升级产出时掷点（参考星夜斗篷）
				if (dual.hasAffixes()){
					for (int[] a : dual.affixes()){
						hua.addAffix( a[0], a[1] );
					}
				}
				AffixRoller.tryAffix( hua );

				//双华月刃产出时充能拉满，避免升级后仍需漫长等待
				hua.curCharges = DualHuaMoonBlade.MAX_CHARGE;
				hua.partialCharge = 0f;

				if (dual.isEquipped( curUser )){
					//装备中：脱下双月刃 → 穿上双华月刃（保持主手槽）
					dual.cursed = false; //允许脱下
					dual.doUnequip( curUser, false, false );
					hua.doEquip( curUser );
				} else {
					//背包中：原容器移除 → 双华月刃入包（放不下则掉落脚下）
					dual.detach( curUser.belongings.backpack );
					if (!hua.collect()){
						Dungeon.level.drop( hua, curUser.pos );
					}
				}
				Item.updateQuickslot();
				consumeOne( hua.name() );
			} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe
					&& !((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe) item).trueForm) {
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe scythe =
						(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReaperScythe) item;
				scythe.upgradeToTrueForm();
				Item.updateQuickslot();
				consumeOne( scythe.name() );
			} else if (item instanceof TuningFork && ((TuningFork) item).form < TuningFork.MAX_FORM) {
				//音叉系武器：音叉 → 高能音叉 → 毁灭共振音叉（就地进阶，保留等级/附魔/刻印/打磨/诅咒）
				TuningFork fork = (TuningFork) item;
				fork.upgradeByKit();
				Item.updateQuickslot();
				consumeTuningFork( fork.name() );
			}
		}

		//消耗 1 个升级套件（神王之剑进阶分支）
		//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
		//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
		private void consumeGodKing(String targetName){
			if (quantity() > 1) {
				quantity(quantity() - 1);
				updateQuickslot();
			} else {
				detach(curUser.belongings.backpack);
			}

			Sample.INSTANCE.play(Assets.Sounds.ITEM);
			GLog.p(Messages.get(UpgradeKit.class, "godking_upgrade", targetName));
			curUser.spendAndNext(1f);
		}

		//金形态强化收尾：换图标 → 刷新快捷栏 → 消耗 1 个升级套件
		//（原 7 个分支各自重复这 3 行；同时删掉了 spear/shovel 两个纯转发包装方法）
		private void applyGold( Item item, int image ){
			item.image = image;
			Item.updateQuickslot();
			consumeOne( item.name() );
		}

		//消耗 1 个升级套件（叠放数量减一，减到 0 则从背包移除）
		//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
		//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
		private void consumeOne(String targetName){
			if (quantity() > 1) {
				quantity(quantity() - 1);
				updateQuickslot();
			} else {
				detach(curUser.belongings.backpack);
			}

			Sample.INSTANCE.play(Assets.Sounds.ITEM);
			GLog.p(Messages.get(UpgradeKit.class, "convert", targetName));
			curUser.spendAndNext(1f);
		}

		//消耗 1 个升级套件（黑暗之剑进阶分支）
		//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
		//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
		private void consumeDarkSword(){
			if (quantity() > 1) {
				quantity(quantity() - 1);
				updateQuickslot();
			} else {
				detach(curUser.belongings.backpack);
			}

			Sample.INSTANCE.play(Assets.Sounds.ITEM);
			GLog.p(Messages.get(UpgradeKit.class, "upgraded_darksword"));
			curUser.spendAndNext(1f);
		}

		//消耗 1 个升级套件（音叉系武器进阶专属文案）
		//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
		//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
		private void consumeTuningFork(String targetName){
			if (quantity() > 1) {
				quantity(quantity() - 1);
				updateQuickslot();
			} else {
				detach(curUser.belongings.backpack);
			}

			Sample.INSTANCE.play(Assets.Sounds.ITEM);
			GLog.p(Messages.get(UpgradeKit.class, "tuningfork_upgrade", targetName));
			curUser.spendAndNext(1f);
		}

		//消耗 1 个升级套件（中世纪骑士铠甲 → 圣骑士铠甲专属文案）
		//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
		//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
		private void consumePaladin(String targetName){
			if (quantity() > 1) {
				quantity(quantity() - 1);
				updateQuickslot();
			} else {
				detach(curUser.belongings.backpack);
			}

			Sample.INSTANCE.play(Assets.Sounds.ITEM);
			GLog.p(Messages.get(UpgradeKit.class, "convert_paladin", targetName));
			curUser.spendAndNext(1f);
		}
	};

	//炼金配方：升级套件(1) + 2 炼金能量 → 升级卷轴(1)
	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {

		{
			inputs = new Class[]{UpgradeKit.class};
			inQuantity = new int[]{1};

			cost = 2;

			output = ScrollOfUpgrade.class;
			outQuantity = 1;
		}
	}
}

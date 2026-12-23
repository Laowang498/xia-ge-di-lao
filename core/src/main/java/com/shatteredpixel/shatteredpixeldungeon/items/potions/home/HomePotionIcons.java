/*
 * 家园药水配置：固定图标映射。
 *
 * 背景：原版药水未鉴定外观由 ItemStatusHandler 随机分配，配置面板直接读 item.icon
 * 会出现同一药水在不同存档显示不同颜色，甚至把 8x8 角标索引当主图集索引用。
 * 本类给配置面板/图鉴提供稳定图标，给新药水提供“物品栏显示原版图标”的落点。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfTempStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfVulnerability;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfWeakness;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCleansing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDivineInspiration;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMastery;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfSnapFreeze;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.LinkedHashMap;
import java.util.Map;

public final class HomePotionIcons {

	private static final Map<Class<?>, Integer> CANONICAL = new LinkedHashMap<>();
	private static final Map<Class<?>, Integer> CONFIG = new LinkedHashMap<>();

	static {
		//15 个基础药水：固定色系（与配置页顺序一致）
		CANONICAL.put( PotionOfStrength.class,       ItemSpriteSheet.POTION_CRIMSON );
		CANONICAL.put( PotionOfHealing.class,        ItemSpriteSheet.POTION_AMBER );
		CANONICAL.put( PotionOfMindVision.class,     ItemSpriteSheet.POTION_GOLDEN );
		CANONICAL.put( PotionOfFrost.class,          ItemSpriteSheet.POTION_JADE );
		CANONICAL.put( PotionOfLiquidFlame.class,    ItemSpriteSheet.POTION_TURQUOISE );
		CANONICAL.put( PotionOfToxicGas.class,       ItemSpriteSheet.POTION_AZURE );
		CANONICAL.put( PotionOfHaste.class,          ItemSpriteSheet.POTION_INDIGO );
		CANONICAL.put( PotionOfInvisibility.class,   ItemSpriteSheet.POTION_MAGENTA );
		CANONICAL.put( PotionOfLevitation.class,     ItemSpriteSheet.POTION_BISTRE );
		CANONICAL.put( PotionOfParalyticGas.class,   ItemSpriteSheet.POTION_CHARCOAL );
		CANONICAL.put( PotionOfPurity.class,         ItemSpriteSheet.POTION_SILVER );
		CANONICAL.put( PotionOfExperience.class,     ItemSpriteSheet.POTION_IVORY );
		CANONICAL.put( PotionOfBerserk.class,        ItemSpriteSheet.POTION_BERSERK );
		CANONICAL.put( PotionOfWeakness.class,       ItemSpriteSheet.POTION_WEAKNESS_SPRITE );
		CANONICAL.put( PotionOfVulnerability.class,  ItemSpriteSheet.POTION_VULNERABILITY_SPRITE );
		//池外自定义药水
		CANONICAL.put( PotionOfSmallHealing.class,   ItemSpriteSheet.POTION_SMALL_HEAL );
		CANONICAL.put( PotionOfTempStrength.class,   ItemSpriteSheet.POTION_AMBER );

		//12 个合剂
		CANONICAL.put( PotionOfMastery.class,            ItemSpriteSheet.EXOTIC_CRIMSON );
		CANONICAL.put( PotionOfShielding.class,          ItemSpriteSheet.EXOTIC_AMBER );
		CANONICAL.put( PotionOfMagicalSight.class,       ItemSpriteSheet.EXOTIC_GOLDEN );
		CANONICAL.put( PotionOfSnapFreeze.class,         ItemSpriteSheet.EXOTIC_JADE );
		CANONICAL.put( PotionOfDragonsBreath.class,      ItemSpriteSheet.EXOTIC_TURQUOISE );
		CANONICAL.put( PotionOfCorrosiveGas.class,       ItemSpriteSheet.EXOTIC_AZURE );
		CANONICAL.put( PotionOfStamina.class,            ItemSpriteSheet.EXOTIC_INDIGO );
		CANONICAL.put( PotionOfShroudingFog.class,       ItemSpriteSheet.EXOTIC_MAGENTA );
		CANONICAL.put( PotionOfStormClouds.class,        ItemSpriteSheet.EXOTIC_BISTRE );
		CANONICAL.put( PotionOfEarthenArmor.class,       ItemSpriteSheet.EXOTIC_CHARCOAL );
		CANONICAL.put( PotionOfCleansing.class,          ItemSpriteSheet.EXOTIC_SILVER );
		CANONICAL.put( PotionOfDivineInspiration.class,  ItemSpriteSheet.EXOTIC_IVORY );

		//6 个魔药
		CANONICAL.put( InfernalBrew.class,  ItemSpriteSheet.BREW_INFERNAL );
		CANONICAL.put( BlizzardBrew.class,  ItemSpriteSheet.BREW_BLIZZARD );
		CANONICAL.put( ShockingBrew.class,  ItemSpriteSheet.BREW_SHOCKING );
		CANONICAL.put( CausticBrew.class,   ItemSpriteSheet.BREW_CAUSTIC );
		CANONICAL.put( AquaBrew.class,      ItemSpriteSheet.BREW_AQUA );
		CANONICAL.put( UnstableBrew.class,  ItemSpriteSheet.BREW_UNSTABLE );

		//8 个秘药
		CANONICAL.put( ElixirOfHoneyedHealing.class,     ItemSpriteSheet.ELIXIR_HONEY );
		CANONICAL.put( ElixirOfAquaticRejuvenation.class,ItemSpriteSheet.ELIXIR_AQUA );
		CANONICAL.put( ElixirOfMight.class,              ItemSpriteSheet.ELIXIR_MIGHT );
		CANONICAL.put( ElixirOfDragonsBlood.class,       ItemSpriteSheet.ELIXIR_DRAGON );
		CANONICAL.put( ElixirOfToxicEssence.class,       ItemSpriteSheet.ELIXIR_TOXIC );
		CANONICAL.put( ElixirOfIcyTouch.class,           ItemSpriteSheet.ELIXIR_ICY );
		CANONICAL.put( ElixirOfArcaneArmor.class,        ItemSpriteSheet.ELIXIR_ARCANE );
		CANONICAL.put( ElixirOfFeatherFall.class,        ItemSpriteSheet.ELIXIR_FEATHER );

		//8 个新药水：配置面板/图鉴专用图标
		CONFIG.put( CorrosionPotion.class,  ItemSpriteSheet.HOME_POTION_CORROSION );
		CONFIG.put( SwampPotion.class,      ItemSpriteSheet.HOME_POTION_SWAMP );
		CONFIG.put( AnestheticPotion.class, ItemSpriteSheet.HOME_POTION_ANESTHETIC );
		CONFIG.put( BarrierPotion.class,    ItemSpriteSheet.HOME_POTION_BARRIER );
		CONFIG.put( InfernalElixir.class,   ItemSpriteSheet.HOME_POTION_HELL );
		CONFIG.put( ToxicRingElixir.class,  ItemSpriteSheet.HOME_POTION_TOXIC_RING );
		CONFIG.put( MireBrew.class,         ItemSpriteSheet.HOME_POTION_MIRE );
		CONFIG.put( AdaptiveBrew.class,     ItemSpriteSheet.HOME_POTION_ADAPTIVE );
		CONFIG.put( FlameShieldBrew.class,  ItemSpriteSheet.HOME_POTION_FLAME_SHIELD );
		//2026-11-23 第四期：露水魔药 / 冰爆药水 / 沼泽合剂
		CONFIG.put( DewBrew.class,          ItemSpriteSheet.HOME_POTION_DEW );
		CONFIG.put( IceBlastPotion.class,    ItemSpriteSheet.HOME_POTION_ICE_BLAST );
		CONFIG.put( SwampBrew.class,         ItemSpriteSheet.HOME_POTION_SWAMP_BREW );
		//2026-12-02：潜伏药水 / 群勃龙药剂（正式图标审核通过前复用原版药瓶图标，避免递归实例化）
		CONFIG.put( PotionOfLurking.class,    ItemSpriteSheet.POTION_MAGENTA );
		CONFIG.put( PotionOfTrenbolone.class, ItemSpriteSheet.POTION_CRIMSON );
	}

	private HomePotionIcons(){}

	/** 物品栏/快捷栏：原版固定图标（新药水取对应原版） */
	public static int canonical( Class<?> cls ){
		if (cls == null) return ItemSpriteSheet.SOMETHING;
		if (HomePotionVariant.class.isAssignableFrom( cls )){
			Class<?> base = HomePotionCompat.baseClass( cls );
			Integer icon = CANONICAL.get( base );
			if (icon != null) return icon;
		}
		Integer icon = CANONICAL.get( cls );
		return icon == null ? ItemSpriteSheet.SOMETHING : icon;
	}

	/** 配置面板/图鉴：新药水用新图标，原版用固定图标 */
	public static int display( Class<?> cls ){
		if (cls == null) return ItemSpriteSheet.SOMETHING;
		Integer icon = CONFIG.get( cls );
		if (icon != null) return icon;
		return canonical( cls );
	}

	/** 固定主图集图标；供 Potion.reset() 使用 */
	public static int forPotion( Class<? extends Potion> cls ){
		return canonical( cls );
	}
}

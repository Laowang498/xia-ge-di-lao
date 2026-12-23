/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dorya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·女猎手方向1【精灵猎手】：强化灵能弓「种子灌注」运行时逻辑集合。
 *
 * 规格（CONSENSUS_精灵分支种子灌注，2026-11-05 批准）：
 *  - 弓详情窗「灌注种子」→ WndBag 选择背包中的可灌注种子；同时仅 1 个灌注，
 *    再次灌注旧种子退还背包；灌注不花费回合；
 *  - 下一箭或下一次箭雨（先发生者）消耗灌注；
 *  - 增益种子：箭命中友军（含自己）不造成伤害并施加效果；箭雨释放瞬间为区域内友军施加一次；
 *  - 负面种子：箭命中敌人施加对应植物效果；
 *  - 所有种子效果一律不对地图物品（Property.BUILDING：冰块/大冰块/堵门肌肉监狱守卫等）生效；
 *  - 隐雾草（传送草）不可灌注。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.huntress;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArrowRainArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Starflower;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Reflection;

public final class SeedInfusionFuncs {

	private SeedInfusionFuncs(){
		//工具类：禁止实例化
	}

	//======================================================================
	// 种子注册表（显式映射：种子类 → 植物类；未列入 = 不可灌注）
	//======================================================================

	private static final Class<? extends Plant.Seed>[] BENEFICIAL_SEEDS = new Class[]{
			Sungrass.Seed.class,      //阳光草：持续回血
			Earthroot.Seed.class,     //大力根：护甲
			Swiftthistle.Seed.class,  //疾风蓟：时停气泡
			Starflower.Seed.class,    //星花：祝福
			Mageroyal.Seed.class      //法力花：净化
	};

	private static final Class<? extends Plant.Seed>[] HARMFUL_SEEDS = new Class[]{
			Firebloom.Seed.class,     //火焰花：火焰Blob灼烧
			Icecap.Seed.class,        //冰帽：冻结周围9格
			Sorrowmoss.Seed.class,    //哀苔：中毒
			Blindweed.Seed.class,     //致盲草：致盲+残废
			Stormvine.Seed.class,     //风暴藤：踉跄眩晕
			Rotberry.Seed.class       //腐莓：剧毒气体Blob
	};
	//隐雾草（Fadeleaf，传送）明确不可灌注；花园独占5种无地牢植物类天然排除

	public static boolean isBeneficialSeed( Class<? extends Plant.Seed> seedClass ){
		for (Class<? extends Plant.Seed> c : BENEFICIAL_SEEDS){
			if (c == seedClass) return true;
		}
		return false;
	}

	public static boolean isHarmfulSeed( Class<? extends Plant.Seed> seedClass ){
		for (Class<? extends Plant.Seed> c : HARMFUL_SEEDS){
			if (c == seedClass) return true;
		}
		return false;
	}

	/** 是否可灌注（增益或负面列表内；隐雾草等不在列表 = 不可灌注） */
	public static boolean isInfusable( Class<? extends Plant.Seed> seedClass ){
		return isBeneficialSeed( seedClass ) || isHarmfulSeed( seedClass );
	}

	/** 由简单类名反查种子类（存档恢复用） */
	public static Class<? extends Plant.Seed> seedBySimpleName( String simpleName ){
		if (simpleName == null) return null;
		for (Class<? extends Plant.Seed> c : BENEFICIAL_SEEDS){
			if (c.getSimpleName().equals( simpleName )) return c;
		}
		for (Class<? extends Plant.Seed> c : HARMFUL_SEEDS){
			if (c.getSimpleName().equals( simpleName )) return c;
		}
		return null;
	}

	//======================================================================
	// 灌注入口（EnhancedSpiritBow 详情窗「灌注种子」按钮调用）
	//======================================================================

	/** 灌注按钮是否可用：女猎手·精灵猎手方向 */
	public static boolean canShowInfuse( Hero hero ){
		return HuntressStoneFuncs.isElfHunter( hero );
	}

	/**
	 * 执行灌注：旧灌注退还背包 → 消耗 1 颗新种子 → 写入弓上灌注状态。
	 * 不花费回合。背包满（旧种子退还失败）则灌注失败不消耗新种子。
	 */
	public static boolean performInfusion( Hero hero, EnhancedSpiritBow bow, Plant.Seed chosen ){
		if (hero == null || bow == null || chosen == null) return false;
		if (!canShowInfuse( hero )) return false;
		if (!isInfusable( chosen.getClass() )){
			GLog.n( Messages.get( SeedInfusionFuncs.class, "not_infusable" ) );
			return false;
		}
		if (bow.infusedSeed == chosen.getClass() && hero.belongings != null
				&& hero.belongings.getItem( chosen.getClass() ) == chosen
				&& chosen.quantity() == 1){
			//已灌注同一种子且背包中仅剩这颗：重复灌注无意义
			GLog.i( Messages.get( SeedInfusionFuncs.class, "same_seed" ) );
			return false;
		}

		//旧灌注退还背包（背包满 → 灌注失败）
		if (bow.infusedSeed != null){
			Item old = Reflection.newInstance( bow.infusedSeed );
			old.quantity( 1 );
			if (!old.collect( hero.belongings.backpack )){
				GLog.w( Messages.get( SeedInfusionFuncs.class, "backpack_full" ) );
				return false;
			}
		}

		//消耗 1 颗新种子
		if (chosen.quantity() <= 1){
			chosen.detach( hero.belongings.backpack );
		} else {
			chosen.quantity( chosen.quantity() - 1 );
		}

		bow.infusedSeed = chosen.getClass();
		Item.updateQuickslot();

		String seedName = Reflection.newInstance( chosen.getClass() ).name();
		if (isBeneficialSeed( bow.infusedSeed )){
			GLog.p( Messages.get( SeedInfusionFuncs.class, "infused_beneficial", seedName ) );
		} else {
			GLog.p( Messages.get( SeedInfusionFuncs.class, "infused_harmful", seedName ) );
		}
		return true;
	}

	//======================================================================
	// 箭命中结算（EnhancedSpiritBow.EnhancedArrow.onThrow 调用；灌注已先行消耗）
	//======================================================================

	/**
	 * 灌注箭命中结算。
	 * @param target 命中格上的角色（可为 null = 落空）
	 *               增益+友军（含自己）→ 不造成伤害、施加效果（返回 true = 本次箭不再走伤害流程）
	 *               增益+敌人/落空 → 无种子效果
	 *               负面+敌人 → 施加植物效果
	 *               负面+友军/自己 → 无种子效果（绝不用毒箭毒友军）
	 *               BUILDING 地图物品 → 永不施加任何种子效果
	 */
	public static boolean onArrowHit( Hero hero, Char target, int cell, Class<? extends Plant.Seed> seedClass ){
		if (seedClass == null || Dungeon.level == null) return false;
		if (!isInfusable( seedClass )) return false;

		boolean beneficial = isBeneficialSeed( seedClass );

		if (beneficial){
			if (target != null && target.isAlive()
					&& !Char.hasProp( target, Char.Property.BUILDING )
					&& (target == hero || target.alignment == Char.Alignment.ALLY)){
				applySeed( seedClass, target, cell );
				if (target.sprite != null){
					target.sprite.emitter().burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle.GENERAL, 8 );
				}
				GLog.p( Messages.get( SeedInfusionFuncs.class, "ally_infused",
						Reflection.newInstance( seedClass ).name(),
						target == hero ? Messages.get( SeedInfusionFuncs.class, "self_name" ) : target.name() ) );
				return true; //不造成伤害
			}
			return false; //敌人/落空：正常伤害流程，无种子效果
		} else {
			if (target != null && target != hero && target.isAlive()
					&& target.alignment == Char.Alignment.ENEMY
					&& !Char.hasProp( target, Char.Property.BUILDING )){
				applySeed( seedClass, target, cell );
			}
			return false; //负面种子照常走伤害流程
		}
	}

	/** 按种子类施加植物效果（复用 Plant.activate，锚点=目标格） */
	private static void applySeed( Class<? extends Plant.Seed> seedClass, Char target, int cell ){
		Plant plant = Reflection.newInstance( plantOf( seedClass ) );
		if (plant == null) return;
		plant.pos = cell;
		plant.activate( target );
	}

	private static Class<? extends Plant> plantOf( Class<? extends Plant.Seed> seedClass ){
		if (seedClass == Sungrass.Seed.class) return Sungrass.class;
		if (seedClass == Earthroot.Seed.class) return Earthroot.class;
		if (seedClass == Swiftthistle.Seed.class) return Swiftthistle.class;
		if (seedClass == Starflower.Seed.class) return Starflower.class;
		if (seedClass == Mageroyal.Seed.class) return Mageroyal.class;
		if (seedClass == Firebloom.Seed.class) return Firebloom.class;
		if (seedClass == Icecap.Seed.class) return Icecap.class;
		if (seedClass == Sorrowmoss.Seed.class) return Sorrowmoss.class;
		if (seedClass == Blindweed.Seed.class) return Blindweed.class;
		if (seedClass == Stormvine.Seed.class) return Stormvine.class;
		if (seedClass == Rotberry.Seed.class) return Rotberry.class;
		return null;
	}

	//======================================================================
	// 箭雨结算（ArrowRain.activate 调用）
	//======================================================================

	/**
	 * 灌注箭雨：释放箭雨瞬间消耗强化灵能弓上的灌注。
	 * 增益种子 → 区域内的友军（含玩家本人）各施加一次效果；
	 * 负面种子 → 不做额外处理（区域敌人伤害由箭雨本身承担）。
	 */
	public static void onArrowRain( Hero hero, ArrowRainArea area, Class<? extends Plant.Seed> seedClass ){
		if (hero == null || area == null || seedClass == null || Dungeon.level == null) return;
		if (!isBeneficialSeed( seedClass )) return;

		for (Char ch : Actor.chars()){
			if (!ch.isAlive()) continue;
			if (!area.inArea( ch.pos )) continue;
			if (Char.hasProp( ch, Char.Property.BUILDING )) continue;
			if (ch != hero && ch.alignment != Char.Alignment.ALLY) continue;

			applySeed( seedClass, ch, ch.pos );
			if (ch.sprite != null){
				ch.sprite.emitter().burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle.GENERAL, 8 );
			}
		}
		GLog.p( Messages.get( SeedInfusionFuncs.class, "rain_infused",
				Reflection.newInstance( seedClass ).name() ) );
	}
}

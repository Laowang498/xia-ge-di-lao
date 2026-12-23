/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小镰刀：2 阶近战武器（营地解锁后进二阶武器全部来源）。
 * 基础伤害 2~11、力量需求 12；每级 +1 最小 / +2 最大，首次升级 -1 力量需求。
 * 精准较低（ACC 0.68，-32%，与原版短柄镰同档）。
 *
 * 特性[宽阔的刀刃]：命中后对目标周围 1 格内的 1 名敌人造成 本次伤害 × 比例 的伤害
 *   （比例 = 25% + 5%/级，上限 40%），走正常伤害结算（过护甲）并附带攻击特效（附魔）。
 *
 * 升级套件金化 → 金小镰刀：伤害 +3~+6（直接加到面板、不额外显示），
 *   升级曲线改为每级 +1 最小 / +3 最大（同样不显示）；名称与图标变化。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class SmallSickle extends MeleeWeapon {

	{
		image = ItemSpriteSheet.SMALL_SICKLE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;

		ACC = 0.68f; //不太精准（-32%），与原版短柄镰同档
	}

	//金小镰刀形态（升级套件强化，仅模型/面板数值改变）
	public boolean golden = false;

	//横扫比例：基础 25%，每级 +5%，上限 40%
	public static final float SWEEP_BASE = 0.25f;
	public static final float SWEEP_PER_LEVEL = 0.05f;
	public static final float SWEEP_MAX = 0.40f;

	@Override
	public int min( int lvl ) {
		//金化直接 +3（不额外显示）
		return (golden ? 5 : 2) + lvl;
	}

	@Override
	public int max( int lvl ) {
		//金化直接 +6，且升级曲线改为每级 +3（不额外显示）
		return (golden ? 17 : 11) + (golden ? 3 : 2) * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//12，首次升级 -1
		int req = 12 - (lvl >= 1 ? 1 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	//武技：原版Sickle类「收割」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//replaces damage with 15+2.5*lvl bleed, roughly 138% avg base dmg, 125% avg scaling
		int bleedAmt = augment.damageFactor(Math.round(15f + 2.5f*buffedLvl()));
		Sickle.harvestAbility(hero, target, 0f, bleedAmt, this);
	}

	@Override
	public String abilityInfo() {
		int bleedAmt = levelKnown ? Math.round(15f + 2.5f*buffedLvl()) : 15;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(bleedAmt));
		} else {
			return Messages.get(this, "typical_ability_desc", bleedAmt);
		}
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Integer.toString(augment.damageFactor(Math.round(15f + 2.5f*level)));
	}

	/** 当前横扫伤害比例（25% + 5%/级，上限 40%）。 */
	public float sweepRatio(){
		return Math.min( SWEEP_MAX, SWEEP_BASE + SWEEP_PER_LEVEL * Math.max(0, level()) );
	}

	//金小镰刀名称（保留附魔前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	//金小镰刀使用专属风味描述
	@Override
	public String desc() {
		return golden ? Messages.get( this, "desc_gold" ) : super.desc();
	}

	/**
	 * 宽阔的刀刃：命中后对目标周围 1 格内的 1 名敌人造成 本次伤害 × 比例 的伤害。
	 * 走正常伤害结算（过护甲），并附带攻击特效（对该目标触发一次附魔 proc）。
	 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );

		if (attacker == null || defender == null) {
			return damage;
		}

		//候选：目标周围 8 格内、与攻击者敌对、且非攻击者/主目标的存活单位
		ArrayList<Char> candidates = new ArrayList<>();
		int len = Dungeon.level.length();
		for (int n : PathFinder.NEIGHBOURS8) {
			int p = defender.pos + n;
			if (p < 0 || p >= len) {
				continue;
			}
			Char ch = Actor.findChar( p );
			if (ch == null || ch == attacker || ch == defender) {
				continue;
			}
			if (!ch.isAlive() || ch.alignment == attacker.alignment) {
				continue;
			}
			candidates.add( ch );
		}
		if (candidates.isEmpty()) {
			return damage;
		}

		Char splash = candidates.get( Random.Int( candidates.size() ) );
		int splashDmg = Math.round( damage * sweepRatio() );
		if (splashDmg <= 0) {
			return damage;
		}

		//附带攻击特效：对该目标触发一次附魔效果（与 Weapon.proc 同口径）
		if (enchantment != null && attacker.buff(MagicImmune.class) == null) {
			splashDmg = enchantment.proc( this, attacker, splash, splashDmg );
		}
		if (splashDmg > 0 && splash.isAlive()) {
			splash.damageFromPhysicalAttack( splashDmg, attacker );
		}
		return damage;
	}

	//信息栏：速度/精准行 + 横扫比例行（数值随等级）+ 金化新增效果
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n" + Messages.get(this, "sweep_desc", Math.round( sweepRatio() * 100f ));
		} else {
			info += "\n" + Messages.get(this, "typical_sweep_desc", Math.round( SWEEP_BASE * 100f ));
		}
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.4f );
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金小镰刀形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_SMALL_SICKLE;
		}
	}
}
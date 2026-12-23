/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 魔法增幅中枢：统一处理"英雄对敌魔法伤害"的加值与增幅。
 * - 魔法戒指：倍率 = 1 + 10% × 戒指加成（基础 +10%，诅咒为负；见 MagicRing.magicMultiplier）
 * - 魔法斗篷（小魔法斗篷/星夜斗篷/宇宙斗篷）：每次伤害独立 roll 的固定加值（护甲自身实现 MagicDamageBonusProvider）
 * 叠加顺序（已定稿）：(基础伤害 + 斗篷固定加值) × 戒指倍率，四舍五入。
 * 口径：法杖 / 一切 AntiMagic.RESISTS 魔法源 / 传奇魔法标记；不含 DOT、陷阱与敌方魔法弹道；
 *       斗篷飞弹自身用专属标记类（CloakBolt）排除，防止"造成魔法伤害→发射飞弹"无限连锁。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.watabou.utils.Random;

public final class MagicBoostFuncs {

	private MagicBoostFuncs(){
		//工具类：禁止实例化
	}

	/** 琴波（四把琴）：法术增幅只按 33% 计入伤害。 */
	private static final float LYRE_SPELL_AMP = 0.33f;

	/** 斗篷飞弹专属伤害源标记：不触发"造成魔法伤害→发射飞弹"的连锁。 */
	public static class CloakBolt {
	}

	/** 护甲魔法固定加值接口：小魔法斗篷/星夜斗篷/宇宙斗篷实现（值为当前装备等级的成长区间）。 */
	public interface MagicDamageBonusProvider {
		int magicBonusMin();
		int magicBonusMax();
	}

	/** 敌方魔法弹道源（AntiMagic.RESISTS 中以敌方为发射者的魔法源，须排除出"英雄魔法伤害"口径）。 */
	private static boolean isEnemyMagicSource( Object src ){
		if (src == null) return false;
		Class<?> c = src.getClass();
		return c == DM100.LightningBolt.class
				|| c == HornedSheep.LightningBolt.class
				|| c == Shaman.EarthenBolt.class
				|| c == AcidZombie.AcidSpit.class
				|| c == Witch.Magic.class
				|| c == CrystalScorpion.CrystalLaser.class
				|| c == CrystalWisp.LightBeam.class
				|| c == Warlock.DarkBolt.class
				|| c == Eye.DeathGaze.class
				|| c == YogFist.BrightFist.LightBeam.class
				|| c == YogFist.DarkFist.DarkBolt.class
				|| c == UndeadQueen.QueenMagic.class;
	}

	/**
	 * 是否为"英雄造成的魔法伤害"（用于戒指倍率与斗篷加值、斗篷窗口触发）。
	 * 排除：斗篷飞弹自身、DOT、陷阱、敌方魔法弹道源。
	 */
	public static boolean isHeroMagicDamage( Object src ){
		if (src == null) return false;
		if (src instanceof CloakBolt) return false;
		//死亡弹幕魔弹：每发只吃 20% 法术增幅（由 EvilMageFuncs 手动结算），不走本处 100% 增幅通道
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic) return false;
		//火焰打击(50)：火焰元素源（Burning 子类）——须先于 DOTbuff 排除判定，才能同时吃"法术增幅"
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource) return true;
		if (src instanceof Buff.DOTbuff) return false;
		if (src instanceof Trap) return false;
		if (isEnemyMagicSource( src )) return false;
		//第三期词条（火焰打击/冰冻斩击/毁灭陨石）的"受法术增幅"伤害源（机制 M5）
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixMagicStrike) return true;
		//电磁枪（2026-10-27）：链伤害的伤害源是英雄本人（attackSegment 里 src=hero），口径按魔法伤害算。
		//链伤害自带护甲置 0（Char.attack），所以只在这里补魔法判定即可，不会连带影响普攻。
		if (src == Dungeon.hero && Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun) return true;
		if (src instanceof Wand) return true;
		if (src instanceof MagesStaff) return true;
		if (src.getClass() == LegendTalentFuncs.LegendMagic.class) return true;
		if (src.getClass() == UndeadLantern.LanternMagic.class) return true;
		return AntiMagic.RESISTS.contains( src.getClass() );
	}

	/** 当前装备护甲提供的魔法固定加值（每次伤害独立 roll；无 → 0）。 */
	public static int armorMagicFlatBonus(){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return 0;
		Armor armor = hero.belongings.armor;
		if (armor instanceof MagicDamageBonusProvider){
			int mn = ((MagicDamageBonusProvider) armor).magicBonusMin();
			int mx = ((MagicDamageBonusProvider) armor).magicBonusMax();
			if (mx <= 0) return 0;
			if (mn >= mx) return mn;
			//Random.Int 为 [min,max) 上限排除，须用 IntRange 才含上界（BUG 058 教训）
			return Random.IntRange( mn, mx );
		}
		return 0;
	}

	/** 当前英雄的魔法伤害倍率（魔法戒指 × 词条法术增幅；未佩戴 → 1）。 */
	public static float magicMultiplier(){
		Hero hero = Dungeon.hero;
		if (hero == null) return 1f;
		float mult = MagicRing.magicMultiplier( hero )
				* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicMultiplier();
		if (hero.belongings != null && hero.belongings.armor() != null){
			Armor armor = hero.belongings.armor();
			//蛮族皮甲（2026-11-18）：法术增幅 -10%，最低 0
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
				mult = Math.max( 0f, mult -
						com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.MAGIC_MULT_PENALTY );
			}
			//霍格莫兹学徒披风（2026-11-18）：总倍率不足 1.10 时按 1.10 结算
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak
					&& mult < com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.MIN_MAGIC_MULT){
				mult = com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.MIN_MAGIC_MULT;
			}
		}
		return mult;
	}

	/**
	 * 英雄对敌魔法伤害统一钩子（由 Char.damage 在传奇钩子之后调用）。
	 * 顺序：(伤害 + 斗篷固定加值) × 戒指倍率，四舍五入；无加成时原样返回。
	 */
	public static int onHeroMagicDamage( Char victim, int dmg, Object src ){
		if (dmg <= 0) return dmg;
		if (victim == null || victim.alignment != Char.Alignment.ENEMY) return dmg;
		if (Dungeon.hero == null) return dmg;
		if (!isHeroMagicDamage( src )) return dmg;

		int flat = armorMagicFlatBonus();
		float mult = magicMultiplier();
		//琴类武器的琴波/余音：法术增幅效果按 33% 结算
		if (src == com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Lyre.MAGIC){
			mult = 1f + (mult - 1f) * LYRE_SPELL_AMP;
		}
		if (flat <= 0 && mult == 1f) return dmg;
		int result = Math.max( 0, Math.round( (dmg + flat) * mult ) );
		//蛮族皮甲（2026-11-18）：法术削弱后最终魔法伤害最低 1
		if (result > 0 && Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.armor() instanceof
						com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
			result = Math.max( 1, result );
		}
		return result;
	}

	// ==================== 斗篷窗口辅助（星夜/宇宙） ====================

	/** 反击目标：伤害来源单位（敌方优先）；来源非单位时取最近的可见敌人；无 → null */
	public static Char pickCounterTarget( Hero hero, Object src ){
		if (hero == null) return null;
		if (src instanceof Char){
			Char c = (Char) src;
			if (c != hero && c.isAlive() && c.alignment == Char.Alignment.ENEMY) return c;
		}
		if (Dungeon.level == null) return null;
		Char best = null;
		float bestDist = Float.MAX_VALUE;
		for (Char c : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()){
			if (c == hero || !c.isAlive()) continue;
			if (c.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[c.pos]) continue;
			float d = Dungeon.level.trueDistance( hero.pos, c.pos );
			if (d < bestDist){
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/**
	 * 发射一枚斗篷魔法飞弹：视觉用 MagicMissile，命中后结算随机伤害。
	 * 伤害源为 CloakBolt 标记（不触发"造成魔法伤害→发射飞弹"的连锁，也不吃戒指/斗篷增幅）。
	 */
	public static void fireCloakBolt( final Hero hero, final Char target, final int dmgMin, final int dmgMax ){
		if (hero == null || hero.sprite == null || target == null) return;
		com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
				hero.sprite.parent,
				com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.MAGIC_MISSILE,
				hero.sprite,
				target.pos,
				new com.watabou.utils.Callback(){
					@Override
					public void call(){
						if (target == null || !target.isAlive()) return;
						int dmg = (dmgMin >= dmgMax) ? dmgMin : Random.IntRange( dmgMin, dmgMax );
						target.damage( dmg, new CloakBolt() );
						if (target.sprite != null) target.sprite.burst( 0xCCCCFF, 4 );
					}
				});
		com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ZAP );
	}

	/** 敌人实际掉血后的回调（Char.damage 扣血结算处调用）：转发宇宙斗篷窗口结算 */
	public static void onVictimTookActualDamage( Char victim, int actual, Object src ){
		if (victim == null || actual <= 0) return;
		if (victim.alignment != Char.Alignment.ENEMY) return;
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		//恶魔法师·奥数护盾：统计英雄魔法伤害（实际掉血）
		if (isHeroMagicDamage( src )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.onHeroMagicActualDamage( hero, actual );
		}
		com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak
				.onHeroDealtActualMagic( hero, victim, actual, src );
	}
}
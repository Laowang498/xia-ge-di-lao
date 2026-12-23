/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 投矛哥布林（SnowSpearGoblin）：雪原层（下水道主题变体）替换「豺狼巡查」。
 * 美术：与雪原哥布林同体 + 细木柄长矛。
 *
 * 数值（用户口径）：血量 13 / 攻击 1~6 / 防御 0~2 / 闪避 4 / 命中 10 / 经验 2；
 *   上限与掉落沿用被替换的豺狼巡查口径（maxLvl 8、50% 金币）。
 * 特性（用户口径）：**首次战斗发现单位时，下一回合**若其可见且在自身 ≥2 格处 → **投掷一矛**：
 *   1~7 点**远程弹道物理**伤害、**带命中判定**（命中 10，按距离衰减）；需直线视线（弹道被墙挡则不投）。
 *   2026-11-30 追加：距离越近越难命中 —— 3 格（含贴脸 2 格）命中 ×0.8、4 格 ×0.9、5 格及以上不衰减；
 *   投矛最大伤害 8 → 7。
 *   **每只哥布林一局只投一次矛**（用户 2026-10-19 修正：原先"每次交战一次、脱战复位"，
 *   玩家实测"投完矛脱离视野、再回视野又能投"⇒ 现改为脱战/失去敌人均**不再复位**）。
 * 投射物用 ThrowingSpear（MissileWeapon）作伤害源 → 持盾单位可正常格挡、可被闪避、玩家护甲正常减伤。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowSpearGoblinSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class SnowSpearGoblin extends SnowGoblin {

	/** 投矛最小距离（用户口径：自身 ≥2 格） */
	public static final int SPEAR_MIN_RANGE = 2;
	/** 投矛伤害区间（用户口径：1~8 → 2026-11-30 最大伤害 -1 → 1~7） */
	public static final int SPEAR_DMG_MIN = 1;
	public static final int SPEAR_DMG_MAX = 7;

	/** 剩余投矛次数，棋局三星无限，脱战或失去视野不复位。 */
	private int spearCharges = 1;
	/** 兼容旧存档：2026-12-09 之前的"是否已投矛"标记。 */
	private boolean spearUsed = false;

	{
		spriteClass = SnowSpearGoblinSprite.class;

		HP = HT = 13;
		defenseSkill = 4;      //闪避

		EXP = 2;
		maxLvl = 8;            //沿用被替换的豺狼巡查

		loot = Gold.class;     //50% 金币
		lootChance = 0.5f;

		//覆写索敌状态：接入"首次发现 → 下回合投矛"状态机
		HUNTING = new SpearHunting();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 6 );      //近战攻击力
	}

	@Override
	public int attackSkill( Char target ) {
		return 10;                                 //命中
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 2 );      //防御
	}

	/** 补充 1 根矛：宝可梦技能「投矛/穿刺」在 2 格外使用。 */
	public void replenishSpear(){
		spearCharges++;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) resetChessSpears();
	}

	// ThrowingSpear 用于弹道。棋局禁止玩家物品造成伤害，因此命中使用独立的物理技能来源。
	public static final class ChessSpearDamage {}

	public static final float CHESS_SPEAR_RATIO = 0.5f;
	public static final int CHESS_MIN = 3, CHESS_MAX = 6;

	public static int chessSpearCount(int star) {
		return star >= 3 ? Integer.MAX_VALUE : star == 2 ? 5 : 3;
	}

	public void resetChessSpears() {
		spearCharges = chessSpearCount(chessUnit.star);
	}

	public int spearsRemaining() {
		if (chessUnit == null) return spearCharges;
		if (chessUnit.star >= 3) return Integer.MAX_VALUE;
		return Math.max(0, Math.min(spearCharges, chessSpearCount(chessUnit.star)));
	}

	// ---------------- 首次发现 → 下回合投矛 ----------------

	/**
	 * enemySeen 在 super.act 内才被更新，故本方法开头读到的是**上一回合**的可见状态：
	 * 「发现」那一回合 enemySeen 仍为 false → 不投；下一回合 enemySeen 为 true → 判定投矛。
	 */
	private class SpearHunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {

			int remaining = spearsRemaining();
			if (!chessSkillsSealed() && enemyInFOV && enemySeen && remaining > 0
					&& !isCharmedBy( enemy )) {             //被魅惑时不得攻击魅惑来源（同基类 Hunting/狙击守卫口径）
				Char e = enemy;
				if (e != null && e.isAlive()
						&& Dungeon.level.distance( pos, e.pos ) >= SPEAR_MIN_RANGE
						&& new Ballistica( pos, e.pos, Ballistica.PROJECTILE ).collisionPos == e.pos) {
					//只有"距离+视线都满足、这一矛真投出去了"才消耗次数（用户 2026-10-19）
					if (remaining != Integer.MAX_VALUE) spearCharges = remaining - 1;
					if (doSpearThrow( e )) {
						return true;                        //已消耗本回合
					}
					return false;                           //交给精灵弹道回调收尾
				}
			}

			return super.act( enemyInFOV, justAlerted );
		}
	}

	/** 投矛：可见时走实体弹道（MissileSprite）+ 攻击动画，弹道结束回调结算。 */
	private boolean doSpearThrow( final Char enemy ) {
		spend( attackDelay() );
		//投掷瞬间的掷矛距离决定命中衰减（弹道飞行期间目标即便移动也按起手距离结算）
		final int throwDist = Dungeon.level.distance( pos, enemy.pos );

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			try {
				((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
						.reset( sprite, enemy.pos, new ThrowingSpear(), new Callback() {
							@Override
							public void call() {
								resolveSpearThrow( enemy, throwDist );
								next();
							}
						} );
			} catch (Throwable e) {
				Game.reportException( e );
				resolveSpearThrow( enemy, throwDist );
				return true;
			}
			if (sprite != null) {
				sprite.zap( enemy.pos );
			}
			return false;
		} else {
			resolveSpearThrow( enemy, throwDist );
			return true;
		}
	}

	/**
	 * 2026-11-30 玩家口径：距离敌人越近，投矛命中率越低。
	 * 3 格（含贴脸的 2 格）-20%，4 格 -10%，5 格及以上不衰减。
	 */
	private static float spearAccuracyMultiplier( int throwDist ){
		if (throwDist <= 3) return 0.8f;
		if (throwDist == 4) return 0.9f;
		return 1f;
	}

	/** 结算：命中判定（命中 10 × 距离衰减，非魔法）→ 1~7 远程弹道物理伤害。 */
	private void resolveSpearThrow( Char enemy, int throwDist ) {
		if (enemy == null || !enemy.isAlive()) return;

		Invisibility.dispel( this );

		//与近战同口径：只在"这场战斗玩家看得见"时才播命中/未命中音效（避免隔着黑雾泄漏情报）
		boolean visibleFight = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[enemy.pos]
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees( pos )
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.sees( enemy.pos );

		if (hit( this, enemy, spearAccuracyMultiplier( throwDist ), false )) {
			if (visibleFight) {
				//投矛命中音：沿用 ThrowingSpear 自身的命中音（Char.attack 管线才会播，这里是直接结算需补）
				Sample.INSTANCE.play( Assets.Sounds.HIT_STAB, 1f, Random.Float( 0.96f, 1.05f ) );
			}
			if (chessUnit != null) {
				int damage = Random.NormalIntRange(CHESS_MIN, CHESS_MAX)
						+ chessUnit.kit.stats(chessUnit, this, false).rollExtraAttackBonus(
								chessUnit, chessAttackBonus(), chessMaxAttackBonus(), CHESS_SPEAR_RATIO);
				dealChessSkillDamage(enemy, damage, new ChessSpearDamage(), false, 1);
			} else {
				int damage = Random.NormalIntRange(SPEAR_DMG_MIN, SPEAR_DMG_MAX);
				dealChessSkillDamage( enemy, chessSkillDamage( damage ), new ThrowingSpear() );
			}
			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Dungeon.fail( this );
			}
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
			if (visibleFight) {
				Sample.INSTANCE.play( Assets.Sounds.MISS );      //未命中（原版 Char.attack 的未命中音）
			}
		}
	}

	// ---------------- 存档 ----------------

	private static final String SPEAR_USED = "spear_used";
	private static final String SPEAR_CHARGES = "spear_charges";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SPEAR_CHARGES, spearCharges );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		spearUsed = bundle.getBoolean( SPEAR_USED );
		if (bundle.contains( SPEAR_CHARGES )) {
			spearCharges = bundle.getInt( SPEAR_CHARGES );
		} else {
			// 旧档可能直接恢复棋子字段，未经过 makeChessUnit。
			if (spearUsed) spearCharges = 0;
			else if (chessUnit != null) resetChessSpears();
		}
	}
}

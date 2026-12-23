/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰霜史莱姆（FrostSlime）：冰原层（SnowfieldLevel）3 层 1 只 / 4 层 2 只，替换「螃蟹」槽的区域怪。
 * 属性（用户口径）：HP23 / 攻1~6 / 防0~1 / 闪避9 / 命中12 / 经验2；等级上限 9、掉落沿用被替换的螃蟹。
 * 特性·寒冰地带（用户口径 2026-10-18，见 FrozenZoneBuff）：
 *   · 发现目标且首次有目标进入自身 ≤2 格 → 下回合释放环绕自身的 3×3 地带 3 回合（随自身移动，只触发一次）；
 *   · 每回合对范围内敌人施加冻伤（Chill）3 回合；站在水面的敌人每回合 35% 概率被冰冻（Frost）2 回合；
 *   · 困难词条挑战（词条挑战 + 设置勾选「更难的词条挑战」）下释放时自身额外获得 DR+4，持续 8 回合。
 * 外观：复用雪原史莱姆身形（Tiny Fantasy Slime），重上「冰块+雪」色阶 + 双眼，攻击段取素材第 5 排。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrozenEssenceArmorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrozenZoneBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FrostSlimeSprite;
import com.watabou.utils.Random;

public class FrostSlime extends Mob {

	/** 寒冰地带持续回合。 */
	public static final int ZONE_TURNS = 3;
	/** 触发判定距离（自身 ≤2 格）。 */
	public static final int ARM_DISTANCE = 2;
	/** 冻伤（Chill）回合数。 */
	public static final float CHILL_TURNS = 3f;
	/** 站在水面时的冰冻概率。 */
	public static final float FROST_CHANCE = 0.35f;
	/** 冰冻（Frost）回合数。 */
	public static final float FROST_TURNS = 2f;
	/** 困难词条下的护甲持续回合。 */
	public static final float ARMOR_TURNS = 8f;

	{
		spriteClass = FrostSlimeSprite.class;

		HP = HT = 23;
		defenseSkill = 9;      //闪避

		EXP = 2;
		maxLvl = 9;            //沿用被替换的螃蟹

		loot = MysteryMeat.class;   //沿用螃蟹掉落
		lootChance = 0.167f;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 6 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;             //命中
	}

	@Override
	public int drRoll() {
		int dr = super.drRoll() + Random.NormalIntRange( 0, 1 );   //防御 0~1
		if (buff( FrozenEssenceArmorBuff.class ) != null) {
			dr += FrozenEssenceArmorBuff.DR_BONUS;                 //困难词条：护甲 +4
		}
		return dr;
	}

	//寒冰地带状态机：本怪只作为承载者，逐回合逻辑由 FrozenZoneBuff 驱动（每回合恰好一次）
	//宝可梦模式下改用主动技能「冰霜场」（ID 14），不再自动挂旧被动，避免双领域。
	@Override
	protected boolean act() {
		if (!com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& buff( FrozenZoneBuff.class ) == null) {
			Buff.affect( this, FrozenZoneBuff.class );
		}
		return super.act();
	}

	/** 寒冰地带持续回合（棋局按星级 3/4/7；主线固定 3）。 */
	public int chessZoneTurns() {
		if (chessUnit == null) return ZONE_TURNS;
		return chessUnit.star >= 3 ? 7 : chessUnit.star == 2 ? 4 : 3;
	}

	/** 触发判定：已发现目标（enemySeen）且目标进入自身 ≤2 格。 */
	public boolean canArmZone() {
		return enemy != null && enemy.isAlive() && enemySeen
				&& Dungeon.level != null
				&& Dungeon.level.distance( pos, enemy.pos ) <= ARM_DISTANCE;
	}

	/** 释放瞬间：提示 + 困难词条护甲 + 粒子涌现。 */
	public void onZoneStart() {
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "zone" ) );
		}
		if (BossAffixFuncs.harderAffixChallenge()) {
			Buff.affect( this, FrozenEssenceArmorBuff.class, ARMOR_TURNS );
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "armor_gain" ) );
			}
		}
		burstZone();
	}

	/** 地带每回合结算：粒子 + 冻伤（Chill）+ 水面冰冻（Frost）。 */
	public void tickZone() {
		forEachZoneCell( true );
	}

	private void burstZone() {
		forEachZoneCell( false );
	}

	/**
	 * 遍历以自身为中心的 3×3：绘制寒冰粒子；（visualOnly=false 时）对范围内敌人施加冻伤/冰冻。
	 * 敌人口径 = 与本怪阵营相对的一方（本怪为 ENEMY 时即英雄及其盟友）。
	 */
	private void forEachZoneCell( boolean applyEffect ) {
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = pos % w, cy = pos / w;
		Char.Alignment foeAlign = (alignment == Char.Alignment.ALLY)
				? Char.Alignment.ENEMY : Char.Alignment.ALLY;

		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int nx = cx + dx, ny = cy + dy;
				if (nx < 0 || nx >= w || ny < 0 || ny >= h) continue;
				int cell = ny * w + nx;

				if (Dungeon.level.heroFOV[cell] && !Dungeon.level.solid[cell]) {
					CellEmitter.get( cell ).burst( SnowParticle.FACTORY, 3 );
				}
				if (!applyEffect) continue;

				Char ch = Actor.findChar( cell );
				boolean hostile = chessUnit != null ? isChessOpponent( ch )
						: (ch != null && ch != this && ch.alignment == foeAlign && ch.isAlive());
				if (hostile) {
					float chillTurns = chessUnit == null ? CHILL_TURNS
							: (chessUnit.star >= 3 ? 6f : chessUnit.star == 2 ? 4f : 3f);
					float freezeChance = chessUnit == null ? FROST_CHANCE
							: (chessUnit.star >= 3 ? 0.75f : chessUnit.star == 2 ? 0.50f : 0.35f);
					Buff.prolong( ch, Chill.class, chillTurns );
					// 2026-12-11：地牢之奕 2★ 及以上冰霜史莱姆寒冰地带施加冻伤的同时造成 1～3 点魔法伤害（受法术增幅）
					if (chessUnit != null && chessUnit.star >= 2 && ch.isAlive()) {
						dealChessSkillDamage( ch, Random.NormalIntRange( 1, 3 ),
								new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FrostZoneMagic() );
					}
					if (ch.isAlive() && Dungeon.level.water[cell] && Random.Float() < freezeChance) {
						Buff.prolong( ch, Frost.class, FROST_TURNS );
					}
				}
			}
		}
	}
}

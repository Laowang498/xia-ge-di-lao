package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;

/**
 * 暗星挑战运行期逻辑（玩家口径 2026-11-03）：
 *
 * 1) 死亡传递链：初始怪死亡时，其 8% 最大生命（当前血同步等量回复，前女友除外）与 1 点最大攻击
 *    传递给「离玩家最近的剩余初始怪」（不含刚死者），逐次叠加。增幅烙印进怪物字段
 *    （HT/HP 直接累加 + MobAffixBuff ATTACK 最大端），随怪物 bundle 天然持久化，
 *    且只随本层生成的怪物实例存在 —— 下楼后旧层怪物销毁，天然"仅本层有效"。
 * 2) 召唤物遗产：玩家召唤物死亡 → 其余玩家召唤物获得 SummonLegacyBuff（见该类）。
 *
 * 统一入口 onMobDeath 由 ChallengeFloorHooks.onMobDied 调用（Mob.die 内）。
 * 选怪按距离判定，不消耗随机数（不扰动主随机流）。
 */
public class DarkStarHooks {

	/** Mob.die() 调用：处理传递链与召唤物遗产。dead 为刚死亡的单位（可能仍在 level.mobs 中）。 */
	public static void onMobDeath( Mob dead ){
		if (dead == null) return;

		//1) 初始怪传递链（死者必须是 ENEMY 初始怪；被转化成友方的标记单位死亡不传递）
		if (FloorInitialMark.isMarked( dead ) && dead.alignment == Char.Alignment.ENEMY){
			Mob next = nearestInitialExcluding( dead.pos, dead );
			if (next != null){
				// 前女友的特殊生命池不外溢，原有的攻击上限传递仍照常结算。
				if (!(dead instanceof Succubus && ((Succubus) dead).isExGirlfriend())){
					int hpBonus = Math.max( 1, Math.round( dead.HT * 0.08f ) );
					next.HT += hpBonus;
					next.HP += hpBonus;
				}
				Buff.affect( next, MobAffixBuff.class ).addAttackMax( 1 );
			}
		}

		//2) 召唤物遗产
		if (com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon( dead )){
			SummonLegacyBuff.applyToOthers( dead );
		}
	}

	/** 离指定坐标最近、且不是刚死单位的存活初始怪。 */
	private static Mob nearestInitialExcluding( int fromPos, Mob exclude ){
		Mob best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob m : com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m == null || m == exclude) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( m, Char.Property.BUILDING )) continue;
			if (m.buff( FloorInitialMark.class ) == null) continue;
			int d = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance( fromPos, m.pos );
			if (d < bestD){
				bestD = d;
				best = m;
			}
		}
		return best;
	}
}

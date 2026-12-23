/*
 * 伤害统计（2026-11-21）
 * 对最近 100 条记录做纯算术汇总：平均、最高/最低、暴击率、命中率、格挡率、来源前三。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.ledger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class DamageSummary {

	public static final int TOP = 3;

	public final int count, landed, rolled;
	/** 落地伤害总和（含护盾吸收，不含被护甲挡下的部分）。 */
	public final int total;
	public final float average, crits, hits, blocked;
	public final HitRecord best;
	public final HitRecord worst;
	public final int[] sourceIcons;
	public final float[] sourceShares;
	public final float otherShare;

	public DamageSummary( List<HitRecord> records ){
		int n = 0, land = 0, roll = 0, hitRolls = 0, blows = 0, critBlows = 0, sum = 0;
		int armorSum = 0, shieldSum = 0;
		HitRecord bestRec = null, worstRec = null;
		Map<Integer, Integer> byIcon = new HashMap<>();

		for (HitRecord r : records){
			if (r == null){
				continue;
			}
			n++;
			if (r.rolled){
				roll++;
				if (r.outcome == HitRecord.HIT){
					hitRolls++;
				}
			}
			if (r.outcome != HitRecord.HIT){
				continue;
			}
			land++;
			sum += Math.max( 0, r.amount );
			if (r.kind == HitRecord.BLOW){
				blows++;
				if (r.crit){
					critBlows++;
				}
			}
			if (bestRec == null || r.amount > bestRec.amount){
				bestRec = r;
			}
			if (worstRec == null || r.amount < worstRec.amount){
				worstRec = r;
			}
			Integer had = byIcon.get( r.icon );
			byIcon.put( r.icon, (had == null ? 0 : had) + Math.max( 0, r.amount ) );

			if (!r.dealt){
				armorSum += Math.max( 0, r.armorCut );
				shieldSum += Math.max( 0, r.shieldBefore - r.shieldAfter );
			}
		}

		count = n;
		landed = land;
		rolled = roll;
		total = sum;
		best = bestRec;
		worst = worstRec;
		average = land == 0 ? Float.NaN : sum / (float)land;
		crits = blows == 0 ? Float.NaN : critBlows / (float)blows;
		hits = roll == 0 ? Float.NaN : hitRolls / (float)roll;
		int denom = armorSum + sum;
		blocked = denom <= 0 ? Float.NaN : (armorSum + shieldSum) / (float)denom;

		List<Map.Entry<Integer, Integer>> entries = new ArrayList<>( byIcon.entrySet() );
		entries.removeIf( e -> e.getValue() <= 0 );
		Collections.sort( entries, ( a, b ) -> {
			int c = Integer.compare( b.getValue(), a.getValue() );
			return c != 0 ? c : Integer.compare( a.getKey(), b.getKey() );
		} );

		int k = Math.min( TOP, entries.size() );
		sourceIcons = new int[k];
		sourceShares = new float[k];
		float named = 0f;
		for (int i = 0; i < k; i++){
			sourceIcons[i] = entries.get( i ).getKey();
			sourceShares[i] = sum == 0 ? 0f : entries.get( i ).getValue() / (float)sum;
			named += sourceShares[i];
		}
		otherShare = sum == 0 || k == 0 ? 0f : Math.max( 0f, 1f - named );
	}

	public static boolean known( float ratio ){
		return !Float.isNaN( ratio );
	}

	public static int percent( float ratio ){
		return Math.round( ratio * 100f );
	}

	/** 伤害数值：整数显示（本项目的伤害都是整数）。 */
	public static String value( int v ){
		return Integer.toString( v );
	}
}

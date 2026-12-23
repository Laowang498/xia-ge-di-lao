/*
 * 家园药水配置：新药水公共效果工具。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

public final class HomePotionEffects {

	public interface CharEffect {
		void apply( Char ch );
	}

	/** 家园药水火焰伤害标记：供适应分桶识别为 fire。 */
	public static final class HomeFireSource {}

	private HomePotionEffects(){}

	/** 半径内敌方单位（含中心，跳过玩家宠物/召唤物保护目标） */
	public static void forEachEnemy( int cell, int radius, CharEffect effect ){
		forEach( cell, 0, radius, Boolean.TRUE, effect );
	}

	/** 半径内友方单位（含英雄自身） */
	public static void forEachAlly( int cell, int radius, CharEffect effect ){
		forEach( cell, 0, radius, Boolean.FALSE, effect );
	}

	/** 半径内所有单位（方形范围，不区分阵营；仍跳过宝可梦模式保护目标） */
	public static void forEachAll( int cell, int radius, CharEffect effect ){
		if (Dungeon.level == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = cell % w;
		int cy = cell / w;
		for (int y = cy - radius; y <= cy + radius; y++){
			for (int x = cx - radius; x <= cx + radius; x++){
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int i = y * w + x;
				Char ch = Actor.findChar( i );
				if (ch == null || !ch.isAlive()) continue;
				if (PokemonMode.potionWard( ch )) continue;
				effect.apply( ch );
			}
		}
	}

	/** 环形范围：距离 [minDist, maxDist] 内的敌方单位 */
	public static void forEachEnemyRing( int cell, int minDist, int maxDist, CharEffect effect ){
		forEach( cell, Math.max(1, minDist), maxDist, Boolean.TRUE, effect );
	}

	/** 方形范围：半径内敌方单位（含中心，跳过宝可梦保护目标） */
	public static void forEachEnemySquare( int cell, int radius, CharEffect effect ){
		if (Dungeon.level == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = cell % w;
		int cy = cell / w;
		for (int y = cy - radius; y <= cy + radius; y++){
			for (int x = cx - radius; x <= cx + radius; x++){
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int i = y * w + x;
				Char ch = Actor.findChar( i );
				if (ch == null || !ch.isAlive()) continue;
				if (PokemonMode.potionWard( ch )) continue;
				if (ch.alignment != Char.Alignment.ENEMY) continue;
				effect.apply( ch );
			}
		}
	}

	private static void forEach( int cell, int minDist, int maxDist, Boolean enemy, CharEffect effect ){
		if (Dungeon.level == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;
		PathFinder.buildDistanceMap( cell, BArray.not( Dungeon.level.solid, null ), maxDist );
		for (int i = 0; i < PathFinder.distance.length; i++){
			int d = PathFinder.distance[i];
			if (d == Integer.MAX_VALUE || d < minDist || d > maxDist) continue;
			Char ch = Actor.findChar( i );
			if (ch == null || !ch.isAlive()) continue;
			if (PokemonMode.potionWard( ch )) continue;
			if (enemy != null && enemy && ch.alignment != Char.Alignment.ENEMY) continue;
			if (enemy != null && !enemy && ch.alignment != Char.Alignment.ALLY) continue;
			effect.apply( ch );
		}
	}

	/** BOSS 负面时长减半 */
	public static float bossHalf( Char ch, float duration ){
		return ch.properties().contains( Char.Property.BOSS ) ? Math.max( 1f, duration / 2f ) : duration;
	}

	/** 机器单位判定：死亡洞机器人、炮台、无人机等。 */
	public static boolean isMachine( Char ch ){
		if (ch == null) return false;
		String n = ch.getClass().getSimpleName().toLowerCase();
		return n.contains( "robot" ) || n.contains( "bot" ) || n.contains( "drone" )
				|| n.contains( "turret" ) || n.contains( "dm100" )
				|| n.startsWith( "deathcave" );
	}

	/** 药水词条增幅 × 女巫被动（毒气/麻痹/腐蚀类沿用现有口径） */
	public static float potionMultiplier(){
		return AffixStats.potionMultiplier() * NecromancerTalentFuncs.witchPotionMult();
	}
}

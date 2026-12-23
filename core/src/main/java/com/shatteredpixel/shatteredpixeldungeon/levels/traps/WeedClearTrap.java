package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

/*
 * 惊天大变（观察者防守）—— 除草生地器（玩家口径 2026-11-01）。
 *
 * 消耗 5 能量、放置 2 回合、冷却 10 回合。
 * 它**不是**埋在路上的陷阱：落地的那一刻就原地爆炸，把 3×3 范围内的水/草地块变成普通地面，
 * 顺手拔掉长在上面的植物。所以 SpectatorSpawn 见到这个类不会 setTrap，直接调 explodeNow()。
 */
public class WeedClearTrap extends Trap {

	{
		color = GREEN;
		shape = WAVES;
	}

	/** 爆炸清地。落地（SpectatorSpawn）和真的被踩到（activate）走同一条路。 */
	public void explodeNow( int cell ) {
		Level lvl = Dungeon.level;
		if (lvl == null) return;

		for (int ofs : PathFinder.NEIGHBOURS9) {
			int c = cell + ofs;
			if (c < 0 || c >= lvl.length()) continue;
			if (!isWaterOrGrass( lvl.map[c] )) continue;

			lvl.uproot( c );                 //草上长着的植物一并拔掉
			Level.set( c, Terrain.EMPTY, lvl );
			GameScene.updateMap( c );
		}

		CellEmitter.get( cell ).burst( Speck.factory( Speck.STEAM ), 10 );
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		Dungeon.observe();
	}

	private static boolean isWaterOrGrass( int terrain ) {
		return terrain == Terrain.WATER
				|| terrain == Terrain.GRASS
				|| terrain == Terrain.HIGH_GRASS
				|| terrain == Terrain.FURROWED_GRASS;
	}

	@Override
	public void activate() {
		explodeNow( pos );
	}
}

/*
 * 家园进攻系统：进攻场景的地形数据。
 *
 * 只读快照里的地形 Bundle，复制成独立数组；绝不调用 HomeTerrain.decode()，
 * 避免覆盖本地家园的静态地形。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.watabou.utils.Bundle;

public final class RaidTerrain {

	public static final int TILES = HomeData.MAP_TILES;
	public static final int SIZE = TILES * TILES;

	private static final HomeTerrain.Ground[] VALUES = HomeTerrain.Ground.values();

	private final byte[] cells = new byte[SIZE];
	private final com.shatteredpixel.shatteredpixeldungeon.home.HomeMine mine;

	public RaidTerrain( Bundle terrain ){
		this( terrain, null );
	}

	static RaidTerrain forMine( com.shatteredpixel.shatteredpixeldungeon.home.HomeMine mine ){
		return new RaidTerrain( null, mine );
	}

	private RaidTerrain( Bundle terrain, com.shatteredpixel.shatteredpixeldungeon.home.HomeMine mine ){
		this.mine = mine;
		boolean ok = false;
		if (terrain != null && terrain.contains( HomeTerrain.KEY_TERRAIN )){
			byte[] raw = fromHex( terrain.getString( HomeTerrain.KEY_TERRAIN ) );
			if (raw != null && raw.length == SIZE){
				System.arraycopy( raw, 0, cells, 0, SIZE );
				ok = true;
			}
		}
		if (!ok){
			for (int i = 0; i < SIZE; i++){
				cells[i] = (byte) HomeTerrain.Ground.LAWN.ordinal();
			}
		}
		for (int i = 0; i < SIZE; i++){
			if (cells[i] < 0 || cells[i] >= VALUES.length){
				cells[i] = (byte) HomeTerrain.Ground.LAWN.ordinal();
			}
		}
	}

	public boolean inBounds( int x, int y ){
		return x >= 0 && y >= 0 && x < tiles() && y < tiles();
	}

	int tiles(){ return mine == null ? TILES : com.shatteredpixel.shatteredpixeldungeon.home.HomeMine.SIZE; }

	public HomeTerrain.Ground get( int x, int y ){
		if (!inBounds( x, y )) return HomeTerrain.Ground.LAWN;
		return get( y * TILES + x );
	}

	public HomeTerrain.Ground get( int index ){
		if (index < 0 || index >= SIZE) return HomeTerrain.Ground.LAWN;
		return VALUES[cells[index]];
	}

	/** 高草挡视线（与 HomeTerrain 口径一致）；水面/土地/草坪不挡。 */
	public boolean blocksSight( int x, int y ){
		return mine == null ? get( x, y ) == HomeTerrain.Ground.TALL_GRASS : mine.wall( x, y );
	}

	/** 地形本身都可通行；阻挡来自建筑。 */
	public boolean walkable( int x, int y ){
		return mine == null ? inBounds( x, y ) : !mine.wall( x, y );
	}

	//*************************** 十六进制 ***************************

	private static byte[] fromHex( String s ){
		if (s == null || s.length() != SIZE * 2) return null;
		byte[] out = new byte[SIZE];
		for (int i = 0; i < SIZE; i++){
			int hi = hex( s.charAt( i * 2 ) );
			int lo = hex( s.charAt( i * 2 + 1 ) );
			if (hi < 0 || lo < 0) return null;
			out[i] = (byte) ((hi << 4) | lo);
		}
		return out;
	}

	private static int hex( char c ){
		if (c >= '0' && c <= '9') return c - '0';
		if (c >= 'a' && c <= 'f') return c - 'a' + 10;
		if (c >= 'A' && c <= 'F') return c - 'A' + 10;
		return -1;
	}
}

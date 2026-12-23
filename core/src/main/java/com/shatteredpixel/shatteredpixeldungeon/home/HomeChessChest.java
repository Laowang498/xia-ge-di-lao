package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 家园中的地牢之奕每日首胜奖励宝箱（2026-12-10）。
 *
 * 占地固定 2×2 格，点击后开启并销毁，随机抽取 1~3 种家园资源入账：
 * 木头(至多100)、石头(至多100)、铁(至多5)、黄金(至多50)、炼金能量(至多50)，
 * 每种数量随机且不低于上限的 20%。
 */
public class HomeChessChest {

	public static final int SIZE = 2;

	public static final class ResourceSpec {
		public final String key;
		public final String label;
		public final int minAmount;
		public final int maxAmount;

		ResourceSpec( String key, String label, int maxAmount ){
			this.key = key;
			this.label = label;
			this.maxAmount = maxAmount;
			// 不低于上限的 20%（向下取整至少为 1）
			this.minAmount = Math.max( 1, (int)Math.ceil( maxAmount * 0.20f ) );
		}
	}

	public static final ResourceSpec[] REWARD_POOL = new ResourceSpec[]{
			new ResourceSpec( "wood", "木头", 100 ),
			new ResourceSpec( "stone", "石头", 100 ),
			new ResourceSpec( "iron", "铁", 5 ),
			new ResourceSpec( "gold", "黄金", 50 ),
			new ResourceSpec( HomeData.ALCHEMY_ENERGY, "炼金能量", 50 )
	};

	public static final class RollEntry {
		public final String key;
		public final String label;
		public final int rolled;
		public final int gained;

		public RollEntry( String key, String label, int rolled, int gained ){
			this.key = key;
			this.label = label;
			this.rolled = rolled;
			this.gained = gained;
		}
	}

	/** 左上角格坐标。 */
	public int x;
	public int y;

	public HomeChessChest( int x, int y ){
		this.x = x;
		this.y = y;
	}

	public boolean containsCell( int cx, int cy ){
		return cx >= x && cx < x + SIZE && cy >= y && cy < y + SIZE;
	}

	public boolean overlaps( int ox, int oy, int ow, int oh ){
		return ox < x + SIZE && ox + ow > x && oy < y + SIZE && oy + oh > y;
	}

	public float centerWorldX(){
		return x * 16f + SIZE * 8f;
	}

	public float centerWorldY(){
		return y * 16f + SIZE * 8f;
	}

	public String encode(){
		return x + "|" + y;
	}

	public static HomeChessChest decode( String raw ){
		if (raw == null || raw.isEmpty()) return null;
		String[] parts = raw.split( "\\|" );
		if (parts.length < 2) return null;
		try {
			int x = Integer.parseInt( parts[0] );
			int y = Integer.parseInt( parts[1] );
			if (x < 0 || y < 0 || x + SIZE > HomeData.MAP_TILES || y + SIZE > HomeData.MAP_TILES){
				return null;
			}
			return new HomeChessChest( x, y );
		} catch (NumberFormatException e){
			return null;
		}
	}

	/** 随机抽取 1~3 种资源并向 HomeData 入账。 */
	public static List<RollEntry> rollAndGrant(){
		ArrayList<ResourceSpec> specs = new ArrayList<>();
		Collections.addAll( specs, REWARD_POOL );
		for (int i = specs.size() - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			ResourceSpec tmp = specs.get( i );
			specs.set( i, specs.get( j ) );
			specs.set( j, tmp );
		}
		int count = Random.IntRange( 1, 3 );
		ArrayList<RollEntry> results = new ArrayList<>( count );
		for (int i = 0; i < count; i++){
			ResourceSpec spec = specs.get( i );
			int rolled = Random.IntRange( spec.minAmount, spec.maxAmount );
			int gained = HomeData.gain( spec.key, rolled );
			results.add( new RollEntry( spec.key, spec.label, rolled, gained ) );
		}
		return results;
	}
}

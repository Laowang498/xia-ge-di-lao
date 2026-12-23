/*
 * 家园系统：资源节点（树 / 石头堆）。
 *
 * 2026-11-23 家园革新：家园附近随机散落森林群与石头堆，首次进入家园时生成一次并写入存档，
 * 之后永久固定。节点是「有限资源池」：树 200 木头、石头堆 400 石头，
 * 采集到 0 后从地图与存档中永久删除。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public class HomeResourceNode {

	public enum Type {
		/** 树：产出木头。 */
		TREE( "wood", 200, 2 ),
		/** 石头堆：产出石头。 */
		ROCK( "stone", 400, 2 ),
		/** 黄金矿：产出黄金，严格 1 格。 */
		GOLD( "gold", 100, 1 ),
		/** 铁矿：产出铁，1 格、总量 15（2026-12-04）；每日刷新 1~2 个，全图上限 4，矿工 10 次挖掘采 1 铁。 */
		IRON( "iron", 15, 1 );

		public final String resourceKey;
		/** 初始资源总量。 */
		public final int maxAmount;
		/** 占地边长（格）。 */
		public final int size;

		Type( String resourceKey, int maxAmount, int size ){
			this.resourceKey = resourceKey;
			this.maxAmount = maxAmount;
			this.size = size;
		}

		public static Type byName( String name ){
			if (name == null) return null;
			for (Type t : values()) if (t.name().equals( name )) return t;
			return null;
		}
	}

	/** 节点占位边长（格）：树与石头堆 2×2，黄金矿 1×1。 */
	public int size(){
		return type == null ? 2 : type.size;
	}

	public Type type;
	/** 左上角格坐标。 */
	public int x, y;
	/** 剩余资源量。 */
	public int amount;

	public HomeResourceNode( Type type, int x, int y ){
		this.type = type;
		this.x = x;
		this.y = y;
		this.amount = type == null ? 0 : type.maxAmount;
	}

	public HomeResourceNode( Type type, int x, int y, int amount ){
		this.type = type;
		this.x = x;
		this.y = y;
		this.amount = Math.max( 0, amount );
	}

	/** 是否已被采空。 */
	public boolean exhausted(){
		return amount <= 0;
	}

	/** 中心世界坐标（像素）。 */
	public float centerWorldX(){ return x * 16f + size() * 8f; }

	public float centerWorldY(){ return y * 16f + size() * 8f; }

	/** 编码 "TYPE|x|y|amount"。 */
	public String encode(){
		if (type == null) return null;
		return type.name() + "|" + x + "|" + y + "|" + amount;
	}

	/** 解码；非法条目返回 null。 */
	public static HomeResourceNode decode( String s ){
		if (s == null || s.isEmpty()) return null;
		String[] p = s.split( "\\|" );
		if (p.length < 4) return null;
		Type type = Type.byName( p[0] );
		if (type == null) return null;
		try {
			int x = Integer.parseInt( p[1] );
			int y = Integer.parseInt( p[2] );
			int amount = Math.max( 0, Integer.parseInt( p[3] ) );
			return new HomeResourceNode( type, x, y, amount );
		} catch (NumberFormatException e){
			return null;
		}
	}
}

/*
 * 家园系统：牲畜（猪 / 牛）。
 *
 * 2026-11-23 家园革新：家园附近随机散落猪群与牛群，首次进入家园时生成一次并写入存档。
 * 击杀后由士兵携肉回大本营换取食物：猪肉 5 点、牛肉 10 点。吃完不刷新。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public class HomeLivestock {

	public enum Type {
		/** 猪：肉量 5 食物。 */
		PIG( "pig", 12, 5 ),
		/** 牛：肉量 10 食物。 */
		COW( "cow", 24, 10 );

		public final String key;
		/** 生命值（云端可覆盖）。 */
		public int maxHp;
		/** 击杀后可换取的食物（云端可覆盖）。 */
		public int foodValue;

		Type( String key, int maxHp, int foodValue ){
			this.key = key;
			this.maxHp = maxHp;
			this.foodValue = foodValue;
		}

		public static Type byName( String name ){
			if (name == null) return null;
			for (Type t : values()) if (t.name().equals( name )) return t;
			return null;
		}
	}

	public Type type;
	/** 格坐标。 */
	public int x, y;
	/** 当前生命值。 */
	public int hp;

	public HomeLivestock( Type type, int x, int y ){
		this.type = type;
		this.x = x;
		this.y = y;
		this.hp = type == null ? 1 : type.maxHp;
	}

	public HomeLivestock( Type type, int x, int y, int hp ){
		this.type = type;
		this.x = x;
		this.y = y;
		this.hp = Math.max( 1, hp );
	}

	public boolean alive(){
		return hp > 0;
	}

	public float centerWorldX(){ return x * 16f + 8f; }

	public float centerWorldY(){ return y * 16f + 8f; }

	/** 编码 "TYPE|x|y|hp"。 */
	public String encode(){
		if (type == null) return null;
		return type.name() + "|" + x + "|" + y + "|" + hp;
	}

	/** 解码；非法条目返回 null。 */
	public static HomeLivestock decode( String s ){
		if (s == null || s.isEmpty()) return null;
		String[] p = s.split( "\\|" );
		if (p.length < 4) return null;
		Type type = Type.byName( p[0] );
		if (type == null) return null;
		try {
			int x = Integer.parseInt( p[1] );
			int y = Integer.parseInt( p[2] );
			int hp = Integer.parseInt( p[3] );
			return new HomeLivestock( type, x, y, hp );
		} catch (NumberFormatException e){
			return null;
		}
	}
}

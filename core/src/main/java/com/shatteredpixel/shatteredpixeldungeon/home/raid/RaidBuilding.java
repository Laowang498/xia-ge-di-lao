/*
 * 家园进攻系统：快照建筑的战斗态。
 *
 * 快照里的 HomeBuilding 只读；战斗血量、摧毁标记全部放在本类，
 * 场景结束后直接丢弃，不会写回本地家园。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleTech;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;

public final class RaidBuilding {

	public final HomeBuilding data;

	/** 在快照 buildings 列表中的下标（战报/调试用）。 */
	public final int index;

	public final int maxHp;
	private final float defenseRate;
	public int hp;

	/** 战斗中被摧毁（或快照时已损坏）。 */
	public boolean destroyed;
	float disruption;

	public RaidBuilding( HomeBuilding data, int index, HomeBattleTech research ){
		this.data = data;
		this.index = index;
		this.maxHp = data.damaged ? 0 : research.buildingHp( data );
		this.defenseRate = research.buildingDefense( data );
		this.hp = maxHp;
		this.destroyed = maxHp <= 0;
	}

	/** 是否快照时就已损坏（不计星级、不可再摧毁）。 */
	public boolean preDamaged(){
		return data != null && data.damaged;
	}

	public boolean alive(){
		return !destroyed && hp > 0;
	}

	public boolean tower(){
		return data != null && data.tower() && alive();
	}

	public boolean storage(){
		return data != null && data.storage();
	}

	public boolean camp(){
		return data != null && data.type == HomeBuilding.Type.CAMP;
	}

	/** 建筑占地格是否包含 (x,y)。 */
	public boolean occupied( int x, int y ){
		if (data == null) return false;
		return x >= data.x && y >= data.y && x < data.x + data.w && y < data.y + data.h;
	}

	/** 世界坐标（像素）中心。 */
	public float centerX(){
		return (data.x + data.w / 2f) * DungeonTilemap.SIZE;
	}

	public float centerY(){
		return (data.y + data.h / 2f) * DungeonTilemap.SIZE;
	}

	public float worldW(){
		return data.w * (float) DungeonTilemap.SIZE;
	}

	public float worldH(){
		return data.h * (float) DungeonTilemap.SIZE;
	}

	/** 返回实际扣血量；已摧毁返回 0。 */
	public int damage( int raw, boolean ignoreDefense ){
		if (!alive() || raw <= 0) return 0;
		int real = ignoreDefense ? raw : Math.max( 0, (int) (raw * (1f - defenseRate)) );
		if (real <= 0) return 0;
		hp = Math.max( 0, hp - real );
		if (hp <= 0) destroyed = true;
		return real;
	}
}

/*
 * 家园进攻系统：战斗结算（星级 + 仓库掠夺）。
 *
 * 规则见 docs/ALIGNMENT_家园进攻系统.md 2.5：
 *  - 星级基数 = 快照中完好建筑数（含墙/大本营）；
 *  - ≥30% / ≥60% / ≥90% → 1/2/3 星；大本营摧毁直接 3 星；
 *  - 每座被摧毁仓库扣容量加成 25%，同类叠加，扣到 0 为止，进攻方拿实际扣除量。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public final class RaidResult {

	/** 0~3 星。 */
	public int stars;

	public boolean campDestroyed;
	boolean extendedLosses;

	/** 快照中完好建筑总数（星级分母）。 */
	public int totalIntact;

	/** 本次摧毁的建筑数（去重后）。 */
	public int destroyedCount;

	/** 被摧毁的建筑（去重后）。 */
	public final ArrayList<HomeBuilding> destroyed = new ArrayList<>();

	/** 防守方损失（下标同 HomeSnapshot.RES_*）。 */
	public final int[] loss = new int[HomeSnapshot.RES_KEYS.length];

	/** 进攻方获得（= 实际扣除量；进攻方上限由发放方钳制）。 */
	public final int[] loot = new int[HomeSnapshot.RES_KEYS.length];

	final int[] campLoss = new int[HomeSnapshot.RES_KEYS.length];
	final int[] plunderBalance = new int[HomeSnapshot.RES_KEYS.length];
	int[] plunderStock;

	/** 防守方阵亡单位在快照 units 列表中的索引。 */
	public final ArrayList<Integer> troopDeaths = new ArrayList<>();

	private RaidResult(){}

	/**
	 * 结算。
	 *
	 * @param snapshot       开战时的防守方快照
	 * @param destroyed      场景确认摧毁的建筑（可重复，内部去重）
	 * @param campDestroyed  大本营是否被摧毁
	 * @param troopDeaths    防守方阵亡单位索引（快照 units 下标）
	 */
	public static RaidResult compute( HomeSnapshot snapshot, List<HomeBuilding> destroyed,
			boolean campDestroyed, List<Integer> troopDeaths ){
		return compute( snapshot, destroyed, campDestroyed, troopDeaths, false );
	}

	static RaidResult compute( HomeSnapshot snapshot, List<HomeBuilding> destroyed,
			boolean campDestroyed, List<Integer> troopDeaths, boolean plunder ){
		RaidResult r = new RaidResult();
		r.campDestroyed = campDestroyed;
		r.extendedLosses = snapshot != null && snapshot.version >= 16;
		if (snapshot != null){
			for (HomeBuilding hb : snapshot.buildings){
				if (hb != null && !hb.damaged) r.totalIntact++;
			}
		}

		HashSet<String> seen = new HashSet<>();
		if (destroyed != null){
			for (HomeBuilding hb : destroyed){
				if (hb == null || hb.damaged || hb.type == null) continue;
				String key = hb.type.name() + "@" + hb.x + "," + hb.y;
				if (!seen.add( key )) continue;
				r.destroyed.add( hb );
			}
		}
		r.destroyedCount = r.destroyed.size();

		if (campDestroyed){
			r.stars = 3;
		} else {
			r.stars = stars( r.destroyedCount, r.totalIntact );
		}

		for (HomeBuilding hb : r.destroyed) addWarehouseLoss( r.loss, hb );

		if (snapshot != null){
			for (int i = 0; i < r.loss.length; i++){
				int warehouse = Math.min( r.loss[i], Math.max( 0, snapshot.resources[i] ) );
				if (campDestroyed && i != HomeSnapshot.RES_DIAMOND){
					r.campLoss[i] = Math.max( 0, snapshot.resources[i] - warehouse ) / 5;
				}
				int actual = warehouse + r.campLoss[i];
				r.loss[i] = actual;
				r.loot[i] = actual;
			}
		}
		if (r.extendedLosses){
			for (HomeBuilding hb : r.destroyed){
				int index = resourceIndex( hb.resourceKey() );
				if (index >= 0 && (hb.operational() || hb.blockaded())) r.loot[index] += HomeData.buildingStockLoss( hb, hb.stored );
			}
		}
		if (plunder && snapshot != null) r.applyPlunder( snapshot );

		if (troopDeaths != null){
			for (Integer idx : troopDeaths){
				if (idx != null && idx >= 0 && !r.troopDeaths.contains( idx )){
					r.troopDeaths.add( idx );
				}
			}
		}

		return r;
	}

	private void applyPlunder( HomeSnapshot snapshot ){
		plunderStock = new int[destroyed.size()];
		for (int resource = 0; resource < loot.length; resource++){
			if (resource == HomeSnapshot.RES_DIAMOND) continue;
			int extra = loot[resource] / 20;
			if (extra <= 0) continue;
			int balance = loss[resource] > 0 ? Math.max( 0, snapshot.resources[resource] - loss[resource] ) : 0;
			plunderBalance[resource] = Math.min( extra, balance );
			int remaining = extra - plunderBalance[resource];
			for (int i = 0; extendedLosses && i < destroyed.size() && remaining > 0; i++){
				HomeBuilding building = destroyed.get( i );
				if ((!building.operational() && !building.blockaded()) || resourceIndex( building.resourceKey() ) != resource) continue;
				int base = HomeData.buildingStockLoss( building, building.stored );
				if (base <= 0) continue;
				plunderStock[i] = Math.min( remaining, Math.max( 0, building.stored - base ) );
				remaining -= plunderStock[i];
			}
			loot[resource] += extra - remaining;
		}
	}

	/** 星级判定：大本营摧毁由调用方直接传 3 星。 */
	public static int stars( int destroyed, int totalIntact ){
		if (totalIntact <= 0) return 0;
		if (destroyed * 100 >= totalIntact * 90) return 3;
		if (destroyed * 100 >= totalIntact * 60) return 2;
		if (destroyed * 100 >= totalIntact * 30) return 1;
		return 0;
	}

	static void addWarehouseLoss( int[] losses, HomeBuilding building ){
		if (!building.storage()) return;
		int index = resourceIndex( building.storageKey() );
		if (index >= 0) losses[index] += building.storageBonus() / 4;
	}

	static int balanceLoss( int index, int warehouse, int balance, boolean camp ){
		int fromWarehouses = Math.min( warehouse, Math.max( 0, balance ) );
		// Every capped base resource is eligible. Diamond has no capacity limit.
		int fromCamp = camp && index != HomeSnapshot.RES_DIAMOND ? Math.max( 0, balance - fromWarehouses ) / 4 : 0;
		return fromWarehouses + fromCamp;
	}

	static int resourceIndex( String key ){
		if (key == null) return -1;
		for (int i = 0; i < HomeSnapshot.RES_KEYS.length; i++){
			if (HomeSnapshot.RES_KEYS[i].equals( key )) return i;
		}
		return -1;
	}
}

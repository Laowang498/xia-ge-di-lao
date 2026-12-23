/*
 * 家园进攻系统：家园总战力（对齐文档 4.3.1）。
 *
 * 客户端与服务端必须使用同一套系数；服务端（FC）会在上传时按快照重算，
 * 客户端只用于搜索请求与 UI 展示。调参只改这里，不改协议。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;

/**
 * 家园总战力 = 建筑战力 + 驻军战力。
 *
 * <p>建筑：完好建筑计 {@code defenseHp}，塔额外加单发伤害×10，
 * 兵营加人口×5，仓库加容量加成×0.3；已损坏计 0。
 *
 * <p>驻军：{@code (hp×10 + 平均伤害×20 + hp×防御率×10) × (1 + 0.15×(等级-1))}。
 */
public final class HomePower {

	private HomePower(){}

	/** 当前本地家园的总战力（用于搜索请求）。 */
	public static int ofHome(){
		int total = 0;
		for (HomeBuilding hb : HomeData.buildings()){
			total += buildingPower( hb );
		}
		for (HomeData.TroopUnit unit : HomeData.troopUnits()){
			if (unit == null || unit.troop == null) continue;
			total += unitPower( unit.troop, unit.level );
		}
		return total;
	}

	/** 快照基地的总战力（服务端上传时重算用同一公式）。 */
	public static int ofSnapshot( HomeSnapshot snapshot ){
		if (snapshot == null) return 0;
		int total = 0;
		for (HomeBuilding hb : snapshot.buildings){
			total += buildingPower( hb );
		}
		for (HomeSnapshot.UnitEntry unit : snapshot.units){
			if (unit == null || unit.troop == null) continue;
			total += unitPower( unit.troop, unit.level );
		}
		return total;
	}

	/** 单座建筑战力；已损坏或未知类型计 0。 */
	public static int buildingPower( HomeBuilding hb ){
		if (hb == null || hb.type == null || hb.damaged) return 0;

		float power = hb.defenseHp();

		if (hb.tower()){
			switch (hb.type){
				case TOWER:
					power += hb.towerDamage() * 10f;
					break;
				case CRYSTAL_TOWER:
					power += hb.crystalLaserDamage() * 10f;
					break;
				case SPEAR_TOWER:
					power += (hb.spearDamageMin() + hb.spearDamageMax()) / 2f * 10f;
					break;
				case ARCHER_TOWER:
					power += (hb.archerDamageMin() + hb.archerDamageMax()) / 2f
							* hb.archerCount() * 10f;
					break;
				case CANNON_TOWER:
					power += (hb.cannonDamageMin() + hb.cannonDamageMax()) / 2f * 10f;
					break;
				default:
					break;
			}
		} else if (hb.type == HomeBuilding.Type.BARRACKS){
			power += hb.populationCap() * 5f;
		} else if (hb.storage()){
			power += hb.storageBonus() * 0.3f;
		}

		return Math.round( power );
	}

	/** 单个驻军单位战力。 */
	public static int unitPower( HomeTroop troop, int level ){
		if (troop == null) return 0;
		float avgDamage = (troop.minDamage + troop.maxDamage) / 2f;
		float base = troop.hp * 10f + avgDamage * 20f + troop.hp * troop.defenseRate * 10f;
		float scale = 1f + 0.15f * (Math.max( 1, level ) - 1);
		return Math.round( base * scale );
	}
}

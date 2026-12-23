/*
 * 家园进攻系统：防守方基地快照。
 *
 * 只保存进攻需要的数据，且全部是副本——快照与本地 HomeData 完全解耦，
 * 战斗场景对快照的任何修改都不会写回本地存档。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFarmPlot;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeLivestock;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceNode;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.EnumSet;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;

/**
 * 基地快照。
 *
 * <p>地形直接嵌套 {@link HomeTerrain#encode(Bundle)} 的结果，避免复制 4096 格数组口径；
 * 建筑/资源点/农田/牲畜复用各自的 {@code encode()/decode()}，未知条目解码时跳过。
 */
public final class HomeSnapshot {

	/** 资源下标（与 HomeData.amount 的键一致）。 */
	public static final int RES_WOOD = 0, RES_STONE = 1, RES_FOOD = 2,
			RES_DIAMOND = 3, RES_IRON = 4, RES_GOLD = 5, RES_ENERGY = 6;

	public static final String[] RES_KEYS = {"wood", "stone", "food", "diamond", "iron", "gold", HomeData.ALCHEMY_ENERGY};

	/** 家园数据版本（HomeData.HOME_VERSION），用于跨版本判定。 */
	public int version;

	/** 游戏版本（Game.versionCode），用于跨版本判定。 */
	public int gameVersion;

	/** 家园名（展示用；服务端以 owner 设备码为键，允许同名）。 */
	public String name = "";

	/** 防守方设备码（战报投递与本地合并的判定依据）。 */
	public String owner = "";

	/** 大本营等级。 */
	public int campLevel;

	/** 快照生成时刻（毫秒）。 */
	public long createdMs;

	/** 家园总战力（按 HomePower 4.3.1 计算）。 */
	public int power;

	/** 世界种子（树/矿生成参考；战斗以 nodes 为准）。 */
	public int worldSeed;

	/** 地形 Bundle（HomeTerrain.KEY_TERRAIN / KEY_GRASS_AT）。 */
	public Bundle terrain;

	/** 六种资源量：木/石/食物/钻石/铁/黄金。 */
	public final int[] resources = new int[RES_KEYS.length];

	public final ArrayList<HomeBuilding> buildings = new ArrayList<>();
	public final ArrayList<HomeBuilding> traps = new ArrayList<>();
	public final ArrayList<HomeResourceNode> nodes = new ArrayList<>();
	public final ArrayList<HomeFarmPlot> farms = new ArrayList<>();
	public final ArrayList<HomeLivestock> livestock = new ArrayList<>();
	public final ArrayList<UnitEntry> units = new ArrayList<>();
	public final EnumSet<HomeTechnology> technologies = EnumSet.noneOf( HomeTechnology.class );
	String[] brewingOrders = new String[0];

	boolean requiresBattlePotionCombat(){
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.BATTLE_POTION_ROOM) return true;
		}
		return false;
	}

	boolean requiresGarrisonCombat(){
		for (UnitEntry unit : units) if (unit.garrisonId != null) return true;
		return false;
	}

	public HomeSnapshot(){}

	public String displayName(){
		if (name != null && !name.isEmpty()) return name;
		String number = owner == null ? "" : owner;
		if (number.length() > 12) number = number.substring( number.length() - 12 );
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(
				com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene.class, "raid_unnamed", number );
	}

	boolean requiresTrainingCombat(){
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.TRAINING_GROUND
					|| building.type == HomeBuilding.Type.BARRACKS && (building.level >= 5
					|| building.construction != null && building.construction.targetLevel >= 5)) return true;
		}
		for (UnitEntry unit : units) if (unit.troop.unlockDurationMs > 0) return true;
		return false;
	}

	boolean requiresFlyAndSpearCombat(){
		for (UnitEntry unit : units){
			if (unit.troop == HomeTroop.FLY || unit.troop == HomeTroop.SPEAR_GOBLIN) return true;
		}
		return false;
	}

	boolean requiresAdvancedCombat(){
		if (!technologies.isEmpty()) return true;
		for (HomeBuilding building : buildings){
			if (building.type == HomeBuilding.Type.UNIVERSITY
					|| building.type == HomeBuilding.Type.BARRACKS && (building.level >= 4
					|| building.construction != null && building.construction.targetLevel >= 4)) return true;
		}
		for (UnitEntry unit : units) if (unit.troop.airborne()) return true;
		return false;
	}

	/** 从当前本地家园生成快照（深拷贝）。 */
	public static HomeSnapshot capture( String name ){
		HomeSnapshot s = new HomeSnapshot();
		s.version = HomeData.HOME_VERSION;
		s.gameVersion = Game.versionCode;
		s.name = name == null ? "" : name;
		s.owner = GardenData.deviceId();
		s.campLevel = HomeData.campLevel();
		s.createdMs = System.currentTimeMillis();
		s.brewingOrders = HomeData.battlePotions().snapshotOrders( HomeData.battlePotionRoom(), s.createdMs );
		s.worldSeed = HomeData.worldSeed();
		s.technologies.addAll( HomeData.research().technologies() );

		if (HomeTerrain.isInitialized()){
			Bundle tb = new Bundle();
			HomeTerrain.encode( tb );
			s.terrain = tb;
		}

		for (HomeBuilding hb : HomeData.buildings()){
			if (hb == null) continue;
			String encoded = hb.encode();
			if (encoded == null) continue;
			HomeBuilding copy = HomeBuilding.decode( encoded );
			if (copy != null){
				if (hb.produces() && hb.operational()){
					copy.stored = hb.pending( s.createdMs );
					copy.lastCollectAt = s.createdMs;
				}
				if (copy.type.trap()) s.traps.add( copy );
				else s.buildings.add( copy );
			}
		}

		for (HomeResourceNode node : HomeData.nodes()){
			if (node == null) continue;
			HomeResourceNode copy = HomeResourceNode.decode( node.encode() );
			if (copy != null) s.nodes.add( copy );
		}

		for (HomeFarmPlot plot : HomeData.farmPlots()){
			if (plot == null) continue;
			HomeFarmPlot copy = HomeFarmPlot.decode( plot.encode() );
			if (copy != null) s.farms.add( copy );
		}

		for (HomeLivestock live : HomeData.livestock()){
			if (live == null) continue;
			HomeLivestock copy = HomeLivestock.decode( live.encode() );
			if (copy != null) s.livestock.add( copy );
		}

		for (HomeData.TroopUnit unit : HomeData.troopUnits()){
			if (unit == null || unit.troop == null) continue;
			s.units.add( new UnitEntry( unit.troop, unit.level, unit.xp, unit.id,
					unit.garrisonId() == null ? "" : unit.garrisonId(), unit.garrisonSince() ) );
		}

		for (int i = 0; i < RES_KEYS.length; i++){
			s.resources[i] = HomeData.amount( RES_KEYS[i] );
		}

		s.power = HomePower.ofSnapshot( s );
		return s;
	}

	/** 按资源键取快照资源量；未知键返回 0。 */
	public int resource( String key ){
		if (key == null) return 0;
		for (int i = 0; i < RES_KEYS.length; i++){
			if (RES_KEYS[i].equals( key )) return resources[i];
		}
		return 0;
	}

	/** 驻军单位条目。旧快照没有持久编号。 */
	public static final class UnitEntry {

		public final HomeTroop troop;
		public final int level;
		public final int xp;
		public final long id;
		public final String garrisonId;
		public final long garrisonSince;

		public UnitEntry( HomeTroop troop, int level, int xp ){
			this( troop, level, xp, 0, null, 0 );
		}

		private UnitEntry( HomeTroop troop, int level, int xp, long id, String garrisonId, long garrisonSince ){
			this.troop = troop;
			this.level = Math.max( 1, Math.min( HomeData.MAX_TROOP_LEVEL, level ) );
			this.xp = Math.max( 0, xp );
			this.id = Math.max( 0, id );
			this.garrisonId = garrisonId;
			this.garrisonSince = Math.max( 0L, garrisonSince );
		}

		public String encode(){
			return troop == null ? "" : troop.key + "|" + level + "|" + xp + "|" + id
					+ (garrisonId == null ? "" : "|" + garrisonId + "|" + garrisonSince);
		}

		public static UnitEntry decode( String s ){
			if (s == null || s.isEmpty()) return null;
			String[] parts = s.split( "\\|" );
			if (parts.length < 1) return null;
			HomeTroop troop = HomeTroop.byKey( parts[0] );
			if (troop == null) return null;
			int level = 1, xp = 0;
			try {
				if (parts.length >= 2) level = Integer.parseInt( parts[1] );
				if (parts.length >= 3) xp = Integer.parseInt( parts[2] );
			} catch (NumberFormatException ignored){
				//脏数据兜底：等级 1 / 经验 0，不抛异常
			}
			long id = 0;
			if (parts.length >= 4){
				try {
					id = Long.parseLong( parts[3] );
				} catch (NumberFormatException ignored){
					// Preserve the legacy troop entry if its optional ID is malformed.
				}
			}
			String garrisonId = parts.length >= 6 ? parts[4] : null;
			long garrisonSince = 0L;
			if (garrisonId != null){
				try {
					garrisonSince = Long.parseLong( parts[5] );
				} catch (NumberFormatException ignored) {}
			}
			return new UnitEntry( troop, level, xp, id, garrisonId, garrisonSince );
		}
	}
}

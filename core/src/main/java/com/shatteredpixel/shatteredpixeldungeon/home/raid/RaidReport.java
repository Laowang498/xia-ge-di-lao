/*
 * 家园进攻系统：战报。
 *
 * 进攻方在正常结算时生成，上传服务器后由防守方下次进入家园时合并：
 *  - destroyed：被摧毁建筑的 "类型@x,y"（与快照坐标一致，玩家搬迁过则匹配不到、忽略）；
 *  - troopDeaths：阵亡单位的兵种 key，和可选的持久编号一一对应；
 *  - loss：防守方损失（= 进攻方掠夺量）。
 *
 * 编码与快照同口径：Bundle → gzip → Base64（gzip 自带 CRC，不再额外加盐）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.watabou.utils.Bundle;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.charset.Charset;
import java.nio.charset.CharacterCodingException;
import java.nio.ByteBuffer;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RaidReport {

	public static final int FORMAT = 1;

	public int format = FORMAT;
	public String attacker = "";
	public String defender = "";
	/** 防守方设备码（投递键与合并判定）。 */
	public String defenderId = "";
	public long time;
	private long snapshotTime;
	private String[] buildingIds;
	private String utf8Replacement;
	public int stars;
	public int totalIntact;
	public int destroyedCount;
	public boolean campDestroyed;
	private boolean extendedLosses;
	private int[] campLoss;
	private int[] snapshotInventoryLoss;
	private int[] plunderBalance, plunderStock;
	boolean totemRepair;
	final LinkedHashSet<String> blockadedProducers = new LinkedHashSet<>();
	static final int MAX_BLOCKADES = 2;
	private String destroyedUniversityId;
	public final int[] loss = new int[HomeSnapshot.RES_KEYS.length];
	public final ArrayList<String> destroyed = new ArrayList<>();
	final Map<String, HomeBuilding.Type> triggeredTraps = new LinkedHashMap<>();
	public final ArrayList<String> troopDeaths = new ArrayList<>();
	private long[] troopDeathIds;
	/** Missing in older reports. An empty list means the attacker lost no units. */
	public List<String> attackerDeaths;
	private String reportId;
	long brewingDestroyedAt;
	private String brewingRoomId;
	private List<String> brewingOrders = Collections.emptyList();
	private int brewingLoot;
	String receiptKey;
	boolean settlementV2;

	public RaidReport(){}

	/** 由结算结果生成战报。 */
	public static RaidReport of( HomeSnapshot snapshot, RaidResult r, String attackerName ){
		RaidReport rep = new RaidReport();
		rep.attacker = attackerName == null ? "" : attackerName;
		rep.defender = snapshot == null ? "" : snapshot.displayName();
		rep.defenderId = snapshot == null ? "" : snapshot.owner;
		rep.time = System.currentTimeMillis();
		if (snapshot != null) rep.snapshotTime = snapshot.createdMs;
		rep.reportId = UUID.randomUUID().toString();
		if (r != null){
			rep.stars = r.stars;
			rep.totalIntact = r.totalIntact;
			rep.destroyedCount = r.destroyedCount;
			rep.campDestroyed = r.campDestroyed;
			rep.extendedLosses = r.extendedLosses;
			rep.campLoss = r.campLoss.clone();
			if (r.plunderStock != null){
				rep.plunderBalance = r.plunderBalance.clone();
				rep.plunderStock = r.plunderStock.clone();
			}
			System.arraycopy( r.loss, 0, rep.loss, 0, rep.loss.length );
			if (rep.extendedLosses) rep.snapshotInventoryLoss = new int[r.destroyed.size()];
			rep.buildingIds = new String[r.destroyed.size()];
			for (int i = 0; i < r.destroyed.size(); i++){
				HomeBuilding hb = r.destroyed.get( i );
				rep.buildingIds[i] = hb.raidBuildingId() == null ? "" : hb.raidBuildingId();
				rep.destroyed.add( hb.type.name() + "@" + hb.x + "," + hb.y );
				if (hb.type == HomeBuilding.Type.UNIVERSITY) rep.destroyedUniversityId = hb.universityId();
				if (rep.snapshotInventoryLoss != null && (hb.operational() || hb.blockaded())){
					rep.snapshotInventoryLoss[i] = HomeData.buildingStockLoss( hb, hb.stored );
				}
			}
			if (snapshot != null){
				long[] ids = new long[r.troopDeaths.size()];
				for (Integer idx : r.troopDeaths){
					if (idx == null || idx < 0 || idx >= snapshot.units.size()) continue;
					HomeSnapshot.UnitEntry u = snapshot.units.get( idx );
					if (u != null && u.troop != null){
						ids[rep.troopDeaths.size()] = u.id;
						rep.troopDeaths.add( u.troop.key );
					}
				}
				if (!rep.troopDeaths.isEmpty()) rep.troopDeathIds = Arrays.copyOf( ids, rep.troopDeaths.size() );
			}
		}
		return rep;
	}

	String reportId(){ return reportId; }

	int settleLocalBrewing( HomeSnapshot snapshot, long time ){
		if (time <= 0) return 0;
		for (HomeBuilding building : snapshot.buildings){
			if (building.type == HomeBuilding.Type.BATTLE_POTION_ROOM && building.productionId() != null
					&& destroyed.contains( building.type.name() + "@" + building.x + "," + building.y )){
				brewingRoomId = building.productionId();
				break;
			}
		}
		if (brewingRoomId == null) return 0;
		int energy = 0;
		ArrayList<String> ids = new ArrayList<>();
		for (String row : snapshot.brewingOrders){
			com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing.Order order =
					com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing.Order.decode( row );
			if (order == null || order.startsAt() <= 0 || order.startsAt() > time
					|| time >= order.completesAt() || ids.contains( order.id() )) continue;
			ids.add( order.id() );
			energy += order.paidEnergy();
		}
		brewingOrders = ids;
		return brewingLoot = energy / 5;
	}

	void selectProductionBlockades( HomeSnapshot snapshot ){
		if (stars != 3) return;
		LinkedHashSet<String> candidates = new LinkedHashSet<>();
		for (HomeBuilding building : snapshot.buildings){
			if (building.produces() && building.productionId() != null && !building.underConstruction() && !building.blockaded()){
				candidates.add( building.productionId() );
			}
		}
		ArrayList<String> shuffled = new ArrayList<>( candidates );
		Collections.shuffle( shuffled );
		blockadedProducers.addAll( shuffled.subList( 0, Math.min( MAX_BLOCKADES, shuffled.size() ) ) );
	}

	public String encode(){
		Bundle b = new Bundle();
		b.put( "f", format );
		if (settlementV2) b.put( "settlementV2", true );
		if (reportId != null) b.put( "id", reportId );
		b.put( "atk", attacker );
		b.put( "def", defender );
		b.put( "defId", defenderId );
		b.put( "time", time );
		if (snapshotTime > 0) b.put( "snapshotTime", snapshotTime );
		if (buildingIds != null) b.put( "buildingIds", buildingIds );
		b.put( "stars", stars );
		b.put( "total", totalIntact );
		b.put( "dc", destroyedCount );
		b.put( "camp", campDestroyed );
		if (extendedLosses) b.put( "lossV2", true );
		if (snapshotInventoryLoss != null) b.put( "stockLoss", snapshotInventoryLoss );
		if (plunderBalance != null) b.put( "plunderBalance", plunderBalance );
		if (plunderStock != null) b.put( "plunderStock", plunderStock );
		if (totemRepair) b.put( "totemRepair", true );
		if (!blockadedProducers.isEmpty()) b.put( "blockadedProducers", blockadedProducers.toArray( new String[0] ) );
		b.put( "loss", loss );
		if (campLoss != null) b.put( "campLoss", campLoss );
		b.put( "dest", destroyed.toArray( new String[0] ) );
		if (destroyedUniversityId != null) b.put( "universityDestroyed", destroyedUniversityId );
		if (brewingDestroyedAt > 0) b.put( "brewAt", brewingDestroyedAt );
		if (brewingRoomId != null){
			b.put( "brewRoom", brewingRoomId );
			b.put( "brewOrders", brewingOrders.toArray( new String[0] ) );
			b.put( "brewLoot", brewingLoot );
		}
		if (!triggeredTraps.isEmpty()){
			ArrayList<String> traps = new ArrayList<>();
			triggeredTraps.forEach( (id, type) -> traps.add( type.name() + "|" + id ) );
			b.put( "traps", traps.toArray( new String[0] ) );
		}
		b.put( "deaths", troopDeaths.toArray( new String[0] ) );
		if (troopDeathIds != null) b.put( "deathIds", troopDeathIds );
		if (attackerDeaths != null) b.put( "atkDeaths", attackerDeaths.toArray( new String[0] ) );
		try { return wireEncode( b.toString().getBytes( StandardCharsets.UTF_8 ) ); }
		catch (IOException e){ return ""; }
	}

	private static String wireEncode( byte[] json ) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPOutputStream gzip = new GZIPOutputStream( out )){
			gzip.write( json );
		}
		return HomeSnapshotCodec.base64Encode( out.toByteArray() );
	}

	/** A UTF-8 retry is byte-identical. Only rewrap legacy, non-UTF-8 JSON, preserving unknown fields. */
	String deliveryBody( String original ){
		return utf8Replacement == null ? original : utf8Replacement;
	}

	private static byte[] readWire( byte[] bytes ) throws IOException {
		if (bytes.length < 2 || bytes[0] != 0x1f || bytes[1] != (byte)0x8b) return bytes;
		try (GZIPInputStream gzip = new GZIPInputStream( new ByteArrayInputStream( bytes ) )){
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] block = new byte[4096];
			int n;
			while ((n = gzip.read( block )) > 0){
				if (out.size() + n > 1024 * 1024) throw new IOException( "Report too large" );
				out.write( block, 0, n );
			}
			return out.toByteArray();
		}
	}

	public static RaidReport decode( String code ){
		if (code == null) return null;
		String s = code.trim();
		if (s.isEmpty()) return null;
		try {
			byte[] raw = readWire( HomeSnapshotCodec.base64Decode( s ) );
			String normalized = null;
			try {
				StandardCharsets.UTF_8.newDecoder().decode( ByteBuffer.wrap( raw ) );
			} catch (CharacterCodingException oldCharset){
				Charset legacy = Charset.defaultCharset();
				if (legacy.equals( StandardCharsets.UTF_8 )) legacy = Charset.forName( "GBK" );
				raw = legacy.newDecoder().decode( ByteBuffer.wrap( raw ) ).toString().getBytes( StandardCharsets.UTF_8 );
				normalized = wireEncode( raw );
			}
			Bundle b = Bundle.read( new ByteArrayInputStream( raw ), StandardCharsets.UTF_8 );
			if (b == null) return null;
			RaidReport r = new RaidReport();
			r.settlementV2 = b.contains( "settlementV2" ) && b.getBoolean( "settlementV2" );
			r.utf8Replacement = normalized;
			if (b.contains( "snapshotTime" )) r.snapshotTime = b.getLong( "snapshotTime" );
			if (b.contains( "buildingIds" )) r.buildingIds = b.getStringArray( "buildingIds" );
			r.format = b.contains( "f" ) ? b.getInt( "f" ) : FORMAT;
			if (r.format != FORMAT) return null;
			r.reportId = b.contains( "id" ) ? b.getString( "id" ) : legacyId( s );
			r.attacker = b.contains( "atk" ) ? b.getString( "atk" ) : "";
			r.defender = b.contains( "def" ) ? b.getString( "def" ) : "";
			r.defenderId = b.contains( "defId" ) ? b.getString( "defId" ) : "";
			r.time = b.contains( "time" ) ? b.getLong( "time" ) : 0L;
			r.stars = b.getInt( "stars" );
			r.totalIntact = b.getInt( "total" );
			r.destroyedCount = b.getInt( "dc" );
			r.campDestroyed = b.getBoolean( "camp" );
			r.extendedLosses = b.contains( "lossV2" ) && b.getBoolean( "lossV2" );
			if (b.contains( "universityDestroyed" )) r.destroyedUniversityId = b.getString( "universityDestroyed" );
			if (b.contains( "brewAt" )) r.brewingDestroyedAt = b.getLong( "brewAt" );
			if (b.contains( "brewRoom" )) r.brewingRoomId = b.getString( "brewRoom" );
			if (b.contains( "brewOrders" )){
				String[] orders = b.getStringArray( "brewOrders" );
				if (orders != null && orders.length <= 7) r.brewingOrders = Arrays.asList( orders );
			}
			if (b.contains( "brewLoot" )) r.brewingLoot = Math.min( 231, Math.max( 0, b.getInt( "brewLoot" ) ) );
			if (b.contains( "stockLoss" )) r.snapshotInventoryLoss = b.getIntArray( "stockLoss" );
			if (b.contains( "plunderBalance" )) r.plunderBalance = b.getIntArray( "plunderBalance" );
			if (b.contains( "plunderStock" )) r.plunderStock = b.getIntArray( "plunderStock" );
			r.totemRepair = b.contains( "totemRepair" ) && b.getBoolean( "totemRepair" );
			if (r.stars == 3 && b.contains( "blockadedProducers" )){
				String[] ids = b.getStringArray( "blockadedProducers" );
				if (ids != null && ids.length <= MAX_BLOCKADES){
					for (String id : ids){
						if (id != null && UUID.fromString( id ).toString().equals( id )) r.blockadedProducers.add( id );
					}
				}
			}
			if (b.contains( "campLoss" )) r.campLoss = b.getIntArray( "campLoss" );
			if (b.contains( "loss" )){
				int[] loss = b.getIntArray( "loss" );
				if (loss != null) System.arraycopy( loss, 0, r.loss, 0,
						Math.min( loss.length, r.loss.length ) );
			}
			if (b.contains( "dest" )){
				String[] arr = b.getStringArray( "dest" );
				if (arr != null) for (String line : arr) if (line != null) r.destroyed.add( line );
			}
			if (b.contains( "deaths" )){
				String[] arr = b.getStringArray( "deaths" );
				if (arr != null) for (String line : arr) if (line != null) r.troopDeaths.add( line );
			}
			if (b.contains( "traps" )){
				String[] entries = b.getStringArray( "traps" );
				if (entries != null){
					for (String entry : entries){
						if (entry == null) continue;
						int separator = entry.indexOf( '|' );
						if (separator < 1 || entry.length() - separator != 37) continue;
						HomeBuilding.Type type = HomeBuilding.Type.byName( entry.substring( 0, separator ) );
						if (type != null && type.trap()) r.triggeredTraps.put( entry.substring( separator + 1 ), type );
						if (r.triggeredTraps.size() >= HomeData.TRAP_LIMIT) break;
					}
				}
			}
			if (b.contains( "deathIds" )) r.troopDeathIds = b.getLongArray( "deathIds" );
			if (b.contains( "atkDeaths" )){
				String[] deaths = b.getStringArray( "atkDeaths" );
				if (deaths != null) r.attackerDeaths = Arrays.asList( deaths );
			}
			return r;
		} catch (IOException | RuntimeException e){
			return null;
		}
	}

	/**
	 * 合并到本地家园：建筑损坏、单位阵亡、资源损失。
	 * 只处理发给本机的战报；调用方负责 {@link HomeData#saveNow()}。
	 */
	public boolean applyLocally(){
		return applyAndRecord() != null;
	}

	/**
	 * 人机家园防御成功：构造一条零损失防守条目并计入防守历史（Q7 夺回由调用方完成资源回补）。
	 * 仅由 home.raid.bot 包调用；真人战报链路不经过此方法。
	 */
	public static RaidHistory.Entry recordBotDefenseWin( String attackerName, long time ){
		RaidHistory.Entry entry = new RaidHistory.Entry( attackerName == null ? "" : attackerName, time, 0, 0,
				Collections.emptyList(), Collections.emptyList(),
				Collections.emptyList(), Collections.emptyList(), new int[HomeSnapshot.RES_KEYS.length] );
		RaidHistory.recordDefense( entry, "BOTWIN-" + attackerName + "-" + time );
		return entry;
	}

	private static String legacyId( String code ){
		return UUID.nameUUIDFromBytes( code.getBytes( StandardCharsets.UTF_8 ) ).toString();
	}

	private String id(){
		if ((settlementV2 || !blockadedProducers.isEmpty()) && receiptKey != null) return receiptKey;
		return reportId == null ? legacyId( encode() ) : reportId;
	}

	boolean wasApplied(){ return RaidHistory.received( id() ); }

	RaidHistory.Entry applyAndRecord(){
		if (settlementV2 && (receiptKey == null || receiptKey.isEmpty())) return null;
		//设备码优先（改名不影响）；旧协议没有设备码时退回名字
		String me = GardenData.deviceId();
		if (!defenderId.isEmpty()){
			if (!defenderId.equals( me )) return null;
		} else if (!defender.equals( GardenData.playerName() )){
			return null;
		}
		if (wasApplied()) return null;

		ArrayList<String> damaged = new ArrayList<>();
		int[] matchedLoss = new int[loss.length];
		int[] stockLoss = new int[loss.length];
		int[] stockBonusBudget = new int[loss.length];
		Map<Integer, HomeBuilding> stockClaims = new LinkedHashMap<>();
		int brewDebit = 0;
		boolean matchedCamp = false;
		long now = System.currentTimeMillis();
		if (stars == 3 && !blockadedProducers.isEmpty()){
			HomeData.applyProductionBlockades( blockadedProducers, time, now );
		}
		HomeBuilding liveCamp = HomeData.camp();
		boolean applyTotem = totemRepair && stars == 3 && campDestroyed && liveCamp != null && !liveCamp.damaged
			&& findBuilding( destroyed.indexOf( "CAMP@" + liveCamp.x + "," + liveCamp.y ) ) == liveCamp;
		// Old reports were paid from their estimate. Never recalculate or claw back historic awards.
		if (!settlementV2 && plunderStock != null && snapshotInventoryLoss != null){
			for (int i = 0; i < Math.min( snapshotInventoryLoss.length, destroyed.size() ); i++){
				int separator = destroyed.get( i ).indexOf( '@' );
				if (separator <= 0) continue;
				HomeBuilding.Type type = HomeBuilding.Type.byName( destroyed.get( i ).substring( 0, separator ) );
				if (type == null || !type.produces()) continue;
				HomeBuilding building = findBuilding( i );
				if (building == null || !building.operational()) continue;
				int index = RaidResult.resourceIndex( building.resourceKey() );
				if (index >= 0){
					int base = Math.min( Math.max( 0, snapshotInventoryLoss[i] ),
							HomeData.buildingStockLoss( building, building.pending( now ) ) );
					stockBonusBudget[index] += base;
				}
			}
		}
		if (!settlementV2 && plunderBalance != null){
			for (int i = 0; i < stockBonusBudget.length; i++){
				int total = (int)Math.min( Integer.MAX_VALUE, (long)stockBonusBudget[i] + Math.max( 0, loss[i] ) );
				stockBonusBudget[i] = i == HomeSnapshot.RES_DIAMOND ? 0 : total / 20;
			}
		}
		for (int i = 0; i < destroyed.size(); i++){
			String entry = destroyed.get( i );
			HomeBuilding hb;
			if (entry.startsWith( "UNIVERSITY@" )){
				HomeBuilding university = HomeData.university();
				hb = university != null && university.universityId().equals( destroyedUniversityId ) ? university : null;
			} else if (entry.startsWith( "BATTLE_POTION_ROOM@" )){
				HomeBuilding room = HomeData.battlePotionRoom();
				hb = room != null && brewingRoomId != null && brewingRoomId.equals( room.productionId() ) ? room : null;
			} else hb = findBuilding( i );
			if (hb != null && !hb.damaged){
				RaidResult.addWarehouseLoss( matchedLoss, hb );
				matchedCamp |= hb.type == HomeBuilding.Type.CAMP;
				int cap = snapshotInventoryLoss != null && i < snapshotInventoryLoss.length
						? snapshotInventoryLoss[i] : Integer.MAX_VALUE;
				int index = RaidResult.resourceIndex( hb.resourceKey() );
				int requested = index >= 0 && plunderStock != null && i < plunderStock.length
						? Math.min( stockBonusBudget[index], Math.max( 0, plunderStock[i] ) ) : 0;
				int stock = hb.blockaded() ? hb.stored : hb.pending( now );
				int base = requested > 0 ? Math.min( Math.max( 0, cap ), HomeData.buildingStockLoss( hb, stock ) ) : 0;
				int brewLoss = brewingLoot;
				if (settlementV2 && hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM){
					// Progress can already have completed locally. Count only jobs actually interrupted,
					// capped by the server's original order receipt, not an extra debit to the balance.
					long cutoff = brewingDestroyedAt > 0 ? Math.min( brewingDestroyedAt, now ) : now;
					HomeData.battlePotions().settle( hb, cutoff );
					int interrupted = 0;
					for (com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing.Order order
							: HomeData.battlePotions().orders()){
						if (order.startsAt() > 0 && brewingOrders.contains( order.id() )) interrupted += order.paidEnergy();
					}
					brewLoss = Math.min( brewLoss, interrupted / 5 );
				}
				int lost = HomeData.damageBuilding( hb, now, cap, requested, brewingOrders, brewingDestroyedAt );
				if (requested > 0) stockBonusBudget[index] -= Math.max( 0, lost - base );
				if (applyTotem) hb.raidTotemRepair = true;
				if (index >= 0) stockLoss[index] += lost;
				if (hb.type == HomeBuilding.Type.BATTLE_POTION_ROOM) brewDebit += brewLoss;
				if (settlementV2 && lost > 0 && index >= 0 && plunderStock != null
						&& i < plunderStock.length && plunderStock[i] > 0) stockClaims.put( i, hb );
				damaged.add( entry );
			}
		}

		ArrayList<String> casualties = new ArrayList<>();
		for (int i = 0; i < troopDeaths.size(); i++){
			String key = troopDeaths.get( i );
			long id = troopDeathIds != null && i < troopDeathIds.length ? troopDeathIds[i] : 0;
			HomeData.TroopUnit target = null;
			for (HomeData.TroopUnit u : HomeData.troopUnits()){
				if (u == null || u.troop == null || !u.troop.key.equals( key )) continue;
				if (id > 0){
					if (u.id != id) continue;
					target = u;
					break;
				}
				if (target == null || u.level < target.level) target = u;
			}
			if (target != null){
				HomeData.troopUnitDied( target );
				casualties.add( key );
			}
		}

		int[] deducted = new int[loss.length];
		for (int i = 0; i < loss.length; i++){
			String key = HomeSnapshot.RES_KEYS[i];
			int allowed;
			if (campLoss == null){
				allowed = RaidResult.balanceLoss( i, matchedLoss[i], HomeData.amount( key ),
						extendedLosses && campDestroyed && matchedCamp );
			} else {
				int camp = i < campLoss.length ? Math.max( 0, Math.min( campLoss[i], loss[i] ) ) : 0;
				allowed = Math.min( matchedLoss[i], Math.max( 0, loss[i] - camp ) );
				if (campDestroyed && matchedCamp && i != HomeSnapshot.RES_DIAMOND){
					int currentRemainder = Math.max( 0, HomeData.amount( key ) - allowed );
					allowed += Math.min( camp, currentRemainder / 5 );
				}
			}
			int bankLoss = HomeData.lose( key, Math.min( loss[i], allowed ) );
			if (settlementV2 && i != HomeSnapshot.RES_DIAMOND){
				// One 5% budget per resource, rounded down AFTER the real balance and stock debits.
				// Order interruption is a separate award and is never a second plunder base.
				stockBonusBudget[i] = (int)(((long)bankLoss + stockLoss[i]) / 20L);
			}
			if (bankLoss > 0 && i != HomeSnapshot.RES_DIAMOND && plunderBalance != null && i < plunderBalance.length){
				int bonus = Math.min( Math.max( 0, plunderBalance[i] ), stockBonusBudget[i] );
				int paid = HomeData.lose( key, bonus );
				bankLoss += paid;
				stockBonusBudget[i] -= paid;
			}
			deducted[i] = bankLoss + stockLoss[i];
		}
		for (Map.Entry<Integer,HomeBuilding> claim : stockClaims.entrySet()){
			HomeBuilding source = claim.getValue();
			int index = RaidResult.resourceIndex( source.resourceKey() );
			int bonus = Math.min( stockBonusBudget[index], Math.min( plunderStock[claim.getKey()], source.stored ) );
			if (bonus <= 0) continue;
			source.stored -= bonus;
			stockBonusBudget[index] -= bonus;
			deducted[index] += bonus;
		}
		deducted[HomeSnapshot.RES_ENERGY] += brewDebit;
		ArrayList<String> spentTraps = HomeData.consumeTraps( triggeredTraps );
		//防守数据真的变了才强制重传快照：毁坏/阵亡/陷阱被消耗/资源被掠
		boolean changed = !damaged.isEmpty() || !casualties.isEmpty() || !spentTraps.isEmpty();
		if (!changed){
			for (int amount : deducted){
				if (amount > 0){
					changed = true;
					break;
				}
			}
		}
		if (changed) HomeData.markDefenseUpdatePending();
		RaidHistory.Entry entry = new RaidHistory.Entry( attacker, time, stars, totalIntact, damaged, spentTraps,
				casualties, attackerDeaths, deducted );
		if (settlementV2) RaidSettlements.recordDebit( receiptKey, deducted );
		RaidHistory.recordDefense( entry, id() );
		return entry;
	}

	private HomeBuilding findBuilding( int index ){
		if (index < 0 || index >= destroyed.size()) return null;
		if (buildingIds != null && buildingIds.length != destroyed.size()) return null;
		String expected = buildingIds == null ? "" : buildingIds[index];
		String entry = destroyed.get( index );
		if (entry == null) return null;
		int at = entry.indexOf( '@' );
		if (at <= 0) return null;
		String typeName = entry.substring( 0, at );
		int comma = entry.indexOf( ',', at );
		if (comma < 0) return null;
		int x, y;
		try {
			x = Integer.parseInt( entry.substring( at + 1, comma ).trim() );
			y = Integer.parseInt( entry.substring( comma + 1 ).trim() );
		} catch (NumberFormatException e){
			return null;
		}
		for (HomeBuilding hb : HomeData.buildings()){
			if (hb == null || hb.type == null || hb.type.trap()) continue;
			if (hb.x != x || hb.y != y || !hb.type.name().equals( typeName )) continue;
			if (expected != null && !expected.isEmpty()){
				if (expected.equals( hb.raidBuildingId() )) return hb;
			} else if (hb.matchesLegacyRaid( snapshotTime )) return hb;
		}
		return null;
	}
}

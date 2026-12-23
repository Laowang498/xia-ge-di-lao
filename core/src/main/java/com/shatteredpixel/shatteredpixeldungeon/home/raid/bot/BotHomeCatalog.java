/*
 * 家园系统：人机家园管理器。
 *
 * 20 座人机家园的加载、生成、持久化、每日重生成与成长、库存扣减、查询。
 * 持久化与游戏存档完全解耦：Gdx.files.local("raid/bots.txt")，
 * 第 1 行头部 "BOTSFMT\t<lastGenDay>\t<genPlayerPower>"，随后每行一条 HomeSnapshotCodec 快照码。
 *
 * 成长规则（已批准）：每日重生成时布局建筑与陷阱不变（蓝图固定），仅资源回满 + 驻军重算；
 * growthPct = clamp((玩家战力 - 档位) × 5%, 0, 25)（百分点），powerTarget = 档位 × (1 + growthPct/100)
 * ——只有落后于玩家的人机向上追。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid.bot;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshotCodec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class BotHomeCatalog {

	private BotHomeCatalog(){}

	/** 人机 owner 前缀；owner 键 = BOT-01 ~ BOT-20。 */
	public static final String BOT_OWNER_PREFIX = "BOT-";
	public static final int COUNT = BotHomeBlueprints.COUNT;

	/** 已批准 20 档目标战力。 */
	public static final int[] TARGET_POWER = {
			10000, 14000, 18000, 22000, 26000, 30000, 35000, 40000, 45000, 50000,
			55000, 60000, 65000, 70000, 75000, 80000, 85000, 90000, 95000, 100000 };

	/** 成长上限（百分点）。 */
	private static final int GROWTH_CAP = 25;

	private static final String FILE = "raid/bots.txt";
	private static final String HEADER = "BOTSFMT";

	private static boolean loaded;
	private static final HomeSnapshot[] snapshots = new HomeSnapshot[COUNT];
	private static int lastGenDay;
	private static int genPlayerPower;

	//*************************** 查询 ***************************

	public static boolean isBot( String owner ){
		return owner != null && owner.startsWith( BOT_OWNER_PREFIX );
	}

	/** owner 键 → 蓝图下标（BOT-01 → 0）；非法返回 -1。 */
	public static int indexOf( String owner ){
		if (!isBot( owner )) return -1;
		try {
			int idx = Integer.parseInt( owner.substring( BOT_OWNER_PREFIX.length() ) );
			return idx >= 1 && idx <= COUNT ? idx - 1 : -1;
		} catch (NumberFormatException e){
			return -1;
		}
	}

	public static String ownerOf( int index ){
		return String.format( BOT_OWNER_PREFIX + "%02d", index + 1 );
	}

	/** 档位差绝对值最小的人机快照，取 {@code count} 个（同距按下标优先）。 */
	public static synchronized List<HomeSnapshot> searchCandidates( int power, int count ){
		ensureLoaded();
		Integer[] order = new Integer[COUNT];
		for (int i = 0; i < COUNT; i++) order[i] = i;
		Arrays.sort( order, ( a, b ) -> {
			int pa = snapshots[a] != null ? snapshots[a].power : TARGET_POWER[a];
			int pb = snapshots[b] != null ? snapshots[b].power : TARGET_POWER[b];
			int da = Math.abs( pa - power );
			int db = Math.abs( pb - power );
			return da != db ? Integer.compare( da, db ) : Integer.compare( a, b );
		} );
		List<HomeSnapshot> out = new ArrayList<>();
		for (Integer i : order){
			if (out.size() >= count) break;
			HomeSnapshot s = snapshots[i];
			if (s != null) out.add( s );
		}
		return out;
	}

	public static synchronized HomeSnapshot snapshotOf( String owner ){
		ensureLoaded();
		int idx = indexOf( owner );
		return idx < 0 ? null : snapshots[idx];
	}

	//*************************** 生命周期 ***************************

	/** 读档或首建；只在进家园时调用（同步，20 份快照生成量级 <50ms）。 */
	public static synchronized void ensureLoaded(){
		if (loaded) return;
		loaded = true;
		lastGenDay = 0;
		genPlayerPower = 0;
		try {
			FileHandle f = Gdx.files.local( FILE );
			if (f.exists()) parse( f.readString() );
		} catch (Throwable t){
			//读档失败：按无文件处理，等待每日重建（不崩溃、不打断家园流程）
		}
	}

	/**
	 * 进家园时机调用：加载 + 每日重生成判定。
	 *
	 * @param playerPower 当前玩家家园战力（HomePower.ofHome()）
	 */
	public static synchronized void onEnterHome( int playerPower ){
		ensureLoaded();
		int today = GardenData.today();
		if (today == lastGenDay && allPresent()) return;
		regenerate( playerPower, today );
	}

	/** 版本升级 / 蓝图变更时全量重建。 */
	public static synchronized void invalidate(){
		loaded = false;
		Arrays.fill( snapshots, null );
		lastGenDay = 0;
		genPlayerPower = 0;
		try {
			Gdx.files.local( FILE ).delete();
		} catch (Throwable ignored){
			//删档失败不致命：lastGenDay 已清零，下次进家园仍会重建
		}
	}

	//*************************** 每日重生成与成长 ***************************

	/** 档位成长后的目标战力：落后于玩家的档位向上追，最多 +25%。 */
	public static int powerTarget( int index, int playerPower ){
		int base = TARGET_POWER[index];
		int growthPct = (int) Math.min( GROWTH_CAP, Math.max( 0, (playerPower - base) * 0.05 ) );
		return Math.round( base * (1f + growthPct / 100f) );
	}

	private static void regenerate( int playerPower, int today ){
		long now = System.currentTimeMillis();
		for (int i = 0; i < COUNT; i++){
			snapshots[i] = BotHomeBlueprints.build( i, ownerOf( i ), BotHomeNames.of( i ),
					now, powerTarget( i, playerPower ), 20261209 + i );
		}
		lastGenDay = today;
		genPlayerPower = playerPower;
		saveFile();
	}

	//*************************** 掠夺扣减 ***************************

	/** 玩家攻破人机家园后扣其库存并立即回写（查不到该 owner 则放弃扣减）。 */
	public static synchronized void applyPlunder( String owner, int[] loot ){
		ensureLoaded();
		int idx = indexOf( owner );
		if (idx < 0 || loot == null) return;
		HomeSnapshot s = snapshots[idx];
		if (s == null) return;
		for (int i = 0; i < Math.min( loot.length, s.resources.length ); i++){
			s.resources[i] = Math.max( 0, s.resources[i] - Math.max( 0, loot[i] ) );
		}
		saveFile();
	}

	//*************************** 持久化 ***************************

	private static void parse( String text ){
		String[] lines = text.split( "\n" );
		if (lines.length < 1 + COUNT) return;
		String[] head = lines[0].split( "\t" );
		if (head.length < 3 || !HEADER.equals( head[0] )) return;
		try {
			lastGenDay = Integer.parseInt( head[1].trim() );
			genPlayerPower = Integer.parseInt( head[2].trim() );
		} catch (NumberFormatException e){
			return;
		}
		boolean broken = false;
		for (int i = 0; i < COUNT; i++){
			try {
				HomeSnapshot s = HomeSnapshotCodec.decode( lines[1 + i] );
				if (s != null && ownerOf( i ).equals( s.owner ) && powerWithinTarget( s, i )){
					snapshots[i] = s;
				}
			} catch (Throwable t){
				//单条解码失败走重建（E2）
			}
			if (snapshots[i] == null) broken = true;
		}
		if (broken) repairMissing();   //E1：只重建缺失条目并回写
	}

	/** 加载校验（E10）：快照战力与生成时目标偏差 ≤ max(2%, 1000)——布置图贪心收敛在 3 万档实测 -928。 */
	private static boolean powerWithinTarget( HomeSnapshot s, int index ){
		int expected = powerTarget( index, genPlayerPower );
		int tolerance = Math.max( expected / 50, 1000 );
		return Math.abs( s.power - expected ) <= tolerance;
	}

	private static boolean allPresent(){
		for (int i = 0; i < COUNT; i++){
			if (snapshots[i] == null) return false;
		}
		return true;
	}

	private static void repairMissing(){
		long now = System.currentTimeMillis();
		for (int i = 0; i < COUNT; i++){
			if (snapshots[i] != null) continue;
			snapshots[i] = BotHomeBlueprints.build( i, ownerOf( i ), BotHomeNames.of( i ),
					now, powerTarget( i, genPlayerPower ), 20261209 + i );
		}
		saveFile();
	}

	private static void saveFile(){
		StringBuilder sb = new StringBuilder();
		sb.append( HEADER ).append( '\t' ).append( lastGenDay ).append( '\t' ).append( genPlayerPower ).append( '\n' );
		for (int i = 0; i < COUNT; i++){
			HomeSnapshot s = snapshots[i];
			if (s == null) continue;
			try {
				sb.append( HomeSnapshotCodec.encode( s ) ).append( '\n' );
			} catch (Throwable t){
				//编码失败条目跳过；下次进家园重建
			}
		}
		try {
			FileHandle dir = Gdx.files.local( "raid" );
			if (!dir.exists()) dir.mkdirs();
			Gdx.files.local( FILE ).writeString( sb.toString(), false, "UTF-8" );
		} catch (Throwable t){
			//写盘失败静默：内存态仍可用，下次进家园重试（E1）
		}
	}
}

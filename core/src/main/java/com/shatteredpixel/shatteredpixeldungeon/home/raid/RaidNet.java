/*
 * 家园进攻系统：网络层（阶段 2/3）。
 *
 * 协议是纯文本，服务器只需要一个薄壳（阿里云函数计算 + OSS）：
 *   POST /base?name=<家园名>      body = 快照码            → 上传自己的基地
 *   POST /raid/search、/raid/search/exact、/raid/start    → 真人搜索、刷新和开战均携带当前游戏版本码 gver
 *   POST /report?to=<防守方家园名> body = 战报码            → 投递战报
 *   GET  /report?name=<本机家园名>                         → 返回未读战报码，每行一条；服务端取走即删
 *
 * BASE_URL 为空时走本地文件后端（raid/ 目录），可以离线跑通完整闭环、也方便先做单机试玩。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RaidNet {

	private RaidNet(){}

	/** 部署完函数计算后填这里，例如 "https://xxx.cn-hangzhou.fcapp.run"。空 = 本地试玩。 */
	public static final String BASE_URL = "https://fuwuqi-twatxxjrqp.cn-chengdu.fcapp.run";

	/** 在线模式下基地快照上传间隔（4 小时）。 */
	public static final long UPLOAD_INTERVAL_MS = 4L * 60L * 60L * 1000L;

	private static final String LOCAL_DIR = "raid/";
	private static final String LOCAL_BASE = LOCAL_DIR + "base.code";
	private static final String LOCAL_INBOX = LOCAL_DIR + "inbox.txt";
	private static final String LOCAL_STAMP = LOCAL_DIR + "upload.stamp";
	private static boolean uploading;
	private static String uploadedOwner = "";
	private static long uploadedAt;
	private static boolean sendingReport;
	private static boolean pollingSettlements, sendingDebits;
	private static boolean settlementPaused;
	private static long settlementGeneration;

	/** A receipt query is read-only. Drop late replies rather than backdate a credit into offline time. */
	public static void pauseSettlementPolling(){
		if (!settlementPaused){
			settlementPaused = true;
			settlementGeneration++;
			pollingSettlements = false;
		}
	}

	public static void resumeSettlementPolling(){
		if (!settlementPaused) return;
		settlementPaused = false;
		flushReports();
		pollSettlements();
	}
	private static boolean creditRefresh;

	public static boolean takeCreditRefresh(){
		boolean changed = creditRefresh;
		creditRefresh = false;
		return changed;
	}
	private static long nextRecovery;
	private static String failedOwner, failedDelivery;

	/** Render-thread notice; rejected entries also remain visible in attack history. */
	public static String takeDeliveryNotice(){
		if (failedDelivery == null) return null;
		String notice = GardenData.deviceId().equals( failedOwner ) ? failedDelivery : null;
		failedDelivery = failedOwner = null;
		return notice;
	}

	static void notice( String reason ){
		failedOwner = GardenData.deviceId();
		failedDelivery = reason;
	}
	private static long nextResearchUploadAttempt;
	private static final ArrayList<Cb<Void>> uploadWaiters = new ArrayList<>();

	public static boolean uploading(){ return uploading; }

	/** 所有上传入口共享冷却；成功记录绑定快照所属设备，避免换档串用。 */
	public static long uploadRemainingMs(){
		String owner = GardenData.deviceId();
		long at = owner.equals( uploadedOwner ) ? uploadedAt : 0;
		try {
			FileHandle f = Gdx.files.local( LOCAL_STAMP );
			if (f.exists()){
				String[] p = f.readString( "UTF-8" ).trim().split( "\\r?\\n" );
				if (p.length == 2 && owner.equals( p[0] )) at = Math.max( at, Long.parseLong( p[1] ) );
			}
		} catch (RuntimeException ignored){}
		long now = System.currentTimeMillis();
		if (at <= 0 || at > now) return 0; //损坏记录或设备时钟回拨不造成长期隐藏
		return Math.max( 0L, UPLOAD_INTERVAL_MS - (now - at) );
	}

	private static void recordUpload( String owner ){
		uploadedOwner = owner;
		uploadedAt = System.currentTimeMillis();
		FileHandle f = Gdx.files.local( LOCAL_STAMP );
		try { f.parent().mkdirs(); f.writeString( owner + "\n" + uploadedAt, false, "UTF-8" ); }
		catch (RuntimeException ignored){} //已确认服务器成功，本次会话仍保留冷却
	}

	public interface Cb<T> {
		void ok( T value );
		void fail( String error );
	}

	public static final class AttackPermit {
		public final String ticket;
		public final boolean blockades;
		public final boolean sync;
		public final boolean lease;

		private AttackPermit( String ticket, boolean blockades ){
			this( ticket, blockades, false );
		}

		private AttackPermit( String ticket, boolean blockades, boolean sync ){
			this( ticket, blockades, sync, sync );
		}
		private AttackPermit( String ticket, boolean blockades, boolean sync, boolean lease ){
			this.ticket = ticket;
			this.blockades = blockades;
			this.sync = sync;
			this.lease = lease;
		}
	}

	/** 搜索结果：3 个候选 + 次数/价格。 */
	public static final class SearchResult {
		public boolean sync;
		public final ArrayList<HomeSnapshot> candidates = new ArrayList<>();
		/** 剩余进攻次数（每 4 小时 2 次）。 */
		public int attacksLeft = 2;
		/** 今日剩余免费搜索次数。 */
		public int freeLeft = 3;
		/** 下次付费刷新的价格（黄金）。 */
		public int price = 10;
		/** 本次请求实际扣掉的黄金。 */
		public int chargedGold;
	}

	public static boolean online(){
		return !BASE_URL.isEmpty();
	}

	//*************************** 基地快照 ***************************

	/** 上传自己的基地；在线模式按 4 小时节流，失败静默（下次进入家园再传）。 */
	public static void uploadBase( HomeSnapshot snapshot ){
		uploadBase( snapshot, null );
	}

	/** 手动/自动入口共用：只有明确成功才开始冷却，失败由调用方展示。 */
	public static void uploadBase( HomeSnapshot snapshot, final Cb<Void> cb ){
		if (snapshot == null || !GardenData.deviceId().equals( snapshot.owner ) || snapshot.owner.isEmpty()){
			if (cb != null) cb.fail( "BAD_OWNER" );
			return;
		}
		if (uploading){ if (cb != null) cb.fail( "UPLOAD_BUSY" ); return; }
		final com.shatteredpixel.shatteredpixeldungeon.home.HomeResearch research = HomeData.research();
		final int revision = research.defenseRevision();
		boolean researchUpdate = research.defenseUpdatePending();
		if (!researchUpdate && uploadRemainingMs() > 0){ if (cb != null) cb.fail( "UPLOAD_COOLDOWN" ); return; }
		final String owner = snapshot.owner;
		final long profileRevision = RaidProfile.revision();
		String code;
		try {
			code = HomeSnapshotCodec.encode( snapshot );
		} catch (HomeSnapshotException e){
			if (cb != null) cb.fail( "BAD_SNAPSHOT" );
			return;
		}

		if (!online()){
			try {
				FileHandle f = Gdx.files.local( LOCAL_BASE );
				f.parent().mkdirs();
				f.writeString( code, false, "UTF-8" );
				recordUpload( owner );
				if (researchUpdate && research == HomeData.research()) research.acknowledgeDefenseUpdate( revision );
				if (cb != null) cb.ok( null );
			} catch (RuntimeException e){ if (cb != null) cb.fail( "LOCAL_SAVE_FAILED" ); }
			return;
		}
		uploading = true;

		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/base?device=" + enc( owner )
				+ "&name=" + enc( snapshot.name )
				+ "&power=" + snapshot.power
			+ "&sync=2&camp=" + snapshot.campLevel );
		req.setHeader( "Content-Type", "text/plain; charset=utf-8" );
		req.setContent( code );
		send( req, new Cb<String>() {
			@Override
			public void ok( String value ){
				if (!owner.equals( GardenData.deviceId() )){
					finishUpload( cb, "BAD_OWNER" );
					return;
				}
				if (!"OK".equals( value == null ? "" : value.trim() )){
					finishUpload( cb, "BAD_RESPONSE" );
					return;
				}
				recordUpload( owner );
				if (researchUpdate && research == HomeData.research()) research.acknowledgeDefenseUpdate( revision );
				finishUpload( cb, null );
			}
			@Override
			public void fail( String error ){
				if (nameConflict( error ) && !RaidProfile.name().equals( snapshot.name )){
					error = "STALE_UPLOAD";
				} else error = resolveNameConflict( owner, profileRevision, error );
				finishUpload( cb, error );
			}
		} );
	}

	private static void finishUpload( Cb<Void> caller, String error ){
		uploading = false;
		ArrayList<Cb<Void>> listeners = new ArrayList<>( uploadWaiters );
		uploadWaiters.clear();
		if (caller != null) listeners.add( caller );
		for (Cb<Void> listener : listeners){
			if (error == null) listener.ok( null );
			else listener.fail( error );
		}
	}

	/** Matchmaking and tickets use the server's last acknowledged research revision. */
	private static boolean awaitResearchUpload( Runnable resume, Cb<?> request ){
		if (!online() || !HomeData.research().defenseUpdatePending()) return false;
		String owner = GardenData.deviceId();
		Cb<Void> callback = new Cb<Void>() {
			@Override public void ok( Void value ){
				if (owner.equals( GardenData.deviceId() )) resume.run();
				else request.fail( "BAD_OWNER" );
			}
			@Override public void fail( String error ){
				if ("STALE_UPLOAD".equals( error ) && owner.equals( GardenData.deviceId() )) resume.run();
				else request.fail( error );
			}
		};
		if (uploading) uploadWaiters.add( callback );
		else uploadBase( HomeSnapshot.capture( RaidProfile.name() ), callback );
		return true;
	}

	/**
	 * 进家园时发布自己的基地：允许无名防守，过了 4 小时节流才抓快照（capture 是整份深拷贝，别每次进家园都做）。
	 * 上传不再只挂在「进攻」按钮上 —— 只靠进攻触发时，池子里只有点过进攻的玩家，
	 * 第一个点进攻的人必然搜不到任何人。
	 */
	public static void publish(){
		if (uploading) return;
		if (HomeData.research().defenseUpdatePending()){
			long now = System.currentTimeMillis();
			if (now < nextResearchUploadAttempt && nextResearchUploadAttempt - now <= 60_000L) return;
			nextResearchUploadAttempt = now + 60_000L;
		} else if (uploadRemainingMs() > 0) return;
		uploadBase( HomeSnapshot.capture( RaidProfile.name() ) );
	}

	private static String raidCapabilities(){
		return "&gver=" + Game.versionCode + "&sync=2&requireReceipt=1&combat=2&training=1"
				+ "&flySpear=1&garrison=1&battlePotions=1&universityCombat=1";
	}

	/**
	 * 搜索 3 个候选基地（按战力差最近）。
	 * 刷新：本地免费；在线由服务器按每日 3 次免费 + 黄金递增计费。
	 * 返回的 chargedGold 由调用方扣本地黄金（客户端无权威账户，服务器只记账）。
	 */
	public static void search( int power, boolean refresh, final Cb<SearchResult> cb ){
		search( power, refresh, java.util.Collections.emptyList(), HomeData.amount( "gold" ), cb );
	}

	public static void search( int power, boolean refresh, java.util.List<String> excluded, int gold, final Cb<SearchResult> cb ){
		if (awaitResearchUpload( () -> search( power, refresh, excluded, gold, cb ), cb )) return;
		SearchResult r = new SearchResult();

		if (!online()){
			FileHandle f = Gdx.files.local( LOCAL_BASE );
			if (f.exists()){
				try {
					HomeSnapshot s = HomeSnapshotCodec.decode( f.readString( "UTF-8" ) );
					//本地后端只有自己的基地：允许打自己，用于单人验收
					if (s != null && (!refresh || (s.power == power && !excluded.contains( s.owner )))) r.candidates.add( s );
				} catch (HomeSnapshotException ignored){
				}
			}
			cb.ok( r );
			return;
		}

		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		String owner = GardenData.deviceId();
		long profileRevision = RaidProfile.revision();
		String path = refresh ? "/raid/search/exact" : "/raid/search";
		req.setUrl( BASE_URL + path + "?device=" + enc( owner ) + "&power=" + power + raidCapabilities()
				+ (refresh ? "&exclude=" + enc( String.join( ",", excluded ) ) + "&gold=" + Math.max( 0, gold ) : "") );
		send( req, new Cb<String>() {
			@Override
			public void ok( String body ){
				SearchResult out = new SearchResult();
				String[] lines = body == null ? new String[0] : body.split( "\\r?\\n" );
				String[] quota = lines.length == 0 ? new String[0] : lines[0].trim().split( "\\s+" );
				out.sync = quota.length == 6 && "sync2".equals( quota[5] );
				if ((!out.sync && quota.length != 5) || !"Q".equals( quota[0] )){
					cb.fail( "BAD_RESPONSE" );
					return;
				}
				try {
					out.attacksLeft = Integer.parseInt( quota[1] );
					out.freeLeft = Integer.parseInt( quota[2] );
					out.price = Integer.parseInt( quota[3] );
					out.chargedGold = Integer.parseInt( quota[4] );
				} catch (NumberFormatException invalid){
					cb.fail( "BAD_RESPONSE" );
					return;
				}
				if (out.attacksLeft < 0 || out.freeLeft < 0 || out.price < 0 || out.chargedGold < 0
						|| out.chargedGold > (refresh ? Math.max( 0, gold ) : 0)){
					cb.fail( "BAD_RESPONSE" );
					return;
				}
				for (int i = 1; i < lines.length && out.candidates.size() < 3; i++){
					try {
						HomeSnapshot candidate = HomeSnapshotCodec.decode( lines[i].trim() );
						if (candidate != null && !owner.equals( candidate.owner )) out.candidates.add( candidate );
					} catch (HomeSnapshotException ignored){}
				}
				if (out.candidates.isEmpty() && out.chargedGold > 0) cb.fail( "BAD_RESPONSE" );
				else cb.ok( out );
			}
			@Override public void fail( String error ){
				cb.fail( resolveNameConflict( owner, profileRevision, error ) );
			}
		} );
	}

	/** 开战扣次数，服务端返回本场结算票据。 */
	public static void beginAttack( HomeSnapshot target, final Cb<AttackPermit> cb ){
		if (!online()){
			cb.ok( new AttackPermit( "", false ) );
			return;
		}
		if (awaitResearchUpload( () -> beginAttack( target, cb ), cb )) return;
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		String owner = GardenData.deviceId();
		long profileRevision = RaidProfile.revision();
		req.setUrl( BASE_URL + "/raid/start?device=" + enc( owner ) + "&name=" + enc( RaidProfile.name() )
			+ "&target=" + enc( target.owner ) + "&tickets=1" + raidCapabilities() + "&blockade=1&snapshot=" + target.createdMs );
		send( req, new Cb<String>() {
			@Override
			public void ok( String body ){
				String[] response = body == null ? new String[0] : body.trim().split( "\\s+" );
				// 旧版函数已扣次数，只返回剩余次数，不带战报票据。
				if (response.length == 1 && ("0".equals( response[0] ) || "1".equals( response[0] ))){
					cb.ok( new AttackPermit( "", false ) );
					return;
				}
				boolean sync = response.length >= 3 && "sync2".equals( response[response.length-1] );
				boolean lease = sync || response.length >= 3 && "lease".equals( response[response.length-1] );
				int fields = response.length - (lease ? 1 : 0);
				if (fields < 2 || fields > 3 || !response[0].matches( "[01]" )
						|| !response[1].matches( "[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}" )
						|| (fields == 3 && !"blockade".equals( response[2] ))){
					cb.fail( "BAD_RESPONSE" );
					return;
				}
				cb.ok( new AttackPermit( response[1], fields == 3, sync, lease ) );
			}
			@Override public void fail( String error ){
				cb.fail( resolveNameConflict( owner, profileRevision, error ) );
			}
		} );
	}

	/** A cancelled battle never refunds quota. A lost release can only retain the bounded lease. */
	public static void releaseAttack( String owner, AttackPermit permit ){
		if (permit != null && permit.lease) releaseTicket( owner, permit.ticket );
	}

	static void releaseTicket( String owner, String ticket ){
		if (!online() || owner == null || owner.isEmpty() || ticket == null || ticket.isEmpty()) return;
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/raid/release?device=" + enc( owner ) + "&ticket=" + enc( ticket ) );
		send( req, new Cb<String>(){
			@Override public void ok( String ignored ){}
			@Override public void fail( String ignored ){}
		} );
	}

	private static String resolveNameConflict( String owner, long revision, String error ){
		if (!owner.equals( GardenData.deviceId() )) return "BAD_OWNER";
		if (!nameConflict( error )) return error;
		if (revision != RaidProfile.revision()) return "STALE_UPLOAD";
		if (error.startsWith( "NAME_MISMATCH\t" )){
			if (adoptResponse( error ) == null) return "BAD_RESPONSE";
		} else if ("NEED_NAME".equals( error ) && RaidProfile.valid( RaidProfile.name() )){
			// Only an explicit missing registration invalidates a local profile.
			RaidProfile.clear();
		}
		return error;
	}

	public static boolean nameConflict( String error ){
		return "NEED_NAME".equals( error ) || "NAME_MISMATCH".equals( error )
				|| (error != null && error.startsWith( "NAME_MISMATCH\t" ));
	}

	/** 只接受完整档案，不得把网关页面、截断的名字或损坏的时间戳写入本地。 */
	private static String adoptResponse( String body ){
		String[] parts = body.split( "\t", -1 );
		if (parts.length != 3 || !RaidProfile.valid( parts[1] )) return null;
		long at;
		try { at = Long.parseLong( parts[2] ); }
		catch (NumberFormatException ignored){ return null; }
		if (at < 0) return null;
		String name = parts[1].trim();
		RaidProfile.adopt( name, at );
		return name;
	}

	/** 首次登记只恢复或创建，只有明确改名才显示改名冷却。 */
	public static void claimName( String homeName, final Cb<String> cb ){
		if (!RaidProfile.valid( homeName )){
			cb.fail( "BAD_NAME" );
			return;
		}
		String owner = GardenData.deviceId();
		String previous = RaidProfile.name();
		boolean initial = !RaidProfile.valid( previous );
		long revision = RaidProfile.revision();
		if (!online()){
			RaidProfile.set( homeName, System.currentTimeMillis() );
			cb.ok( homeName );
			return;
		}
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/raid/name?device=" + enc( owner )
				+ "&name=" + enc( homeName ) + (initial ? "&mode=initial" : "&mode=rename") );
		send( req, new Cb<String>() {
			private boolean stale(){
				if (!owner.equals( GardenData.deviceId() )){
					cb.fail( "BAD_OWNER" );
					return true;
				}
				if (revision == RaidProfile.revision()) return false;
				String current = RaidProfile.name();
				if (initial && RaidProfile.valid( current )) cb.ok( current );
				else cb.fail( "STALE_PROFILE" );
				return true;
			}

			@Override public void ok( String body ){
				if (stale()) return;
				String response = body == null ? "" : body.trim();
				String confirmed = null;
				if ("OK".equals( response )){
					// 旧版函数只返回 OK。
					RaidProfile.set( homeName, System.currentTimeMillis() );
					confirmed = RaidProfile.name();
				} else if (response.startsWith( "OK\t" )){
					confirmed = adoptResponse( response );
				}
				if (confirmed == null){
					cb.fail( "BAD_RESPONSE" );
					return;
				}
				if (!confirmed.equals( previous )){
					// 无名基地可能刚上传过，必须让新名字绕过旧快照的四小时节流。
					HomeData.markDefenseUpdatePending();
					HomeData.saveNow();
				}
				cb.ok( confirmed );
			}

			@Override public void fail( String error ){
				if (stale()) return;
				if (error != null && error.startsWith( "COOLDOWN\t" )){
					String existing = adoptResponse( error );
					if (existing == null) cb.fail( "BAD_RESPONSE" );
					else if (initial || existing.equals( homeName )) cb.ok( existing );
					else cb.fail( "COOLDOWN" );
				} else if (initial && "COOLDOWN".equals( error )){
					cb.fail( "RESTORE_NAME" );
				} else cb.fail( error );
			}
		} );
	}

	//*************************** 战报 ***************************

	/**
	 * 发送已持久化的战报，得到服务端确认后移出待发送队列。
	 *
	 * 确定拒收的战报隔离并提示，不能发放奖励；网络/5xx 保留队列以便重试。
	 */
	static void flushReports(){
		if (sendingReport) return;
		while (true){
			String message = RaidHistory.nextOutgoingReport();
			if (message == null) return;
			if (MetaProgress.hasPendingSave()){
				HomeData.saveNow();
				if (MetaProgress.hasPendingSave()) return;
			}
			int split = message.indexOf( '\t' );
			RaidReport report = split < 0 ? null : RaidReport.decode( message.substring( split + 1 ) );
			if (split < 0 || report == null || report.defenderId == null || report.defenderId.isEmpty()){
				if (!RaidHistory.removeOutgoingReport( message )) return;
				RaidSettlements.reject( split < 0 ? "" : message.substring( 0, split ), message, "BAD_REPORT" );
				notice( "BAD_REPORT" );
				HomeData.saveNow();
				continue;
			}
			String ticket = message.substring( 0, split );
			// The only old-format payout still outstanding is the server-confirmed brewing bonus.
			if (settlementPaused && !report.settlementV2 && report.brewingDestroyedAt > 0) return;
			String code = report.deliveryBody( message.substring( split + 1 ) );

			if (!online()){
				FileHandle f = Gdx.files.local( LOCAL_INBOX );
				f.parent().mkdirs();
				f.writeString( code + "\n", true, "UTF-8" );
				if (!RaidHistory.removeOutgoingReport( message )) return;
				HomeData.saveNow();
				continue;
			}

			Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
			req.setUrl( BASE_URL + "/report?to=" + enc( report.defenderId )
					+ (ticket.isEmpty() ? "" : "&ticket=" + enc( ticket )) );
			req.setHeader( "Content-Type", "text/plain; charset=utf-8" );
			req.setContent( code );
			String owner = GardenData.deviceId();
			sendingReport = true;
			try {
				send( req, new Cb<String>() {
					@Override
					public void ok( String value ){
						sendingReport = false;
						if (!owner.equals( GardenData.deviceId() ) || value == null) return;
						String response = value.trim();
						int brewingLoot = 0;
						if (report.brewingDestroyedAt > 0 && response.matches( "OK [0-9]{1,3}" )){
							brewingLoot = Math.min( 231, Integer.parseInt( response.substring( 3 ) ) );
							response = "OK";
						}
						if (settlementPaused && !report.settlementV2 && brewingLoot > 0) return;
						if ("OK".equals( response )
								&& RaidHistory.removeOutgoingReport( message )){
							RaidSettlements.accepted( ticket, report, brewingLoot );
							HomeData.saveNow();
							flushReports();
						}
					}
					@Override
					public void fail( String error ){
						sendingReport = false;
						if (!owner.equals( GardenData.deviceId() )) return;
						if (!permanentReportError( error )) return;
						if (RaidHistory.removeOutgoingReport( message )){
							RaidSettlements.reject( ticket, message, error );
							notice( error );
							HomeData.saveNow();
							if (report.settlementV2 && !MetaProgress.hasPendingSave()) releaseTicket( owner, ticket );
							flushReports();
						}
					}
				} );
			} catch (RuntimeException e){
				sendingReport = false;
			}
			return;
		}
	}

	/** 服务端明确拒绝（格式/票据/收件人错误）时重试没有意义。 */
	private static boolean permanentReportError( String error ){
		if (error == null) return false;
		switch (error){
			case "BAD_DEVICE":
			case "BAD_REPORT":
			case "BAD_TICKET":
			case "BAD_BLOCKADE":
			case "BAD_BREW_ROOM":
			case "BAD_BODY":
			case "TICKET_EXPIRED":
			case "TICKET_RELEASED":
				return true;
			default:
				return false; // 网关限流、超时或无错误码的响应不足以判定战报永久无效。
		}
	}

	/** 拉取本机未读战报，等待本地落盘后确认。 */
	public static void fetchReports( final Cb<ArrayList<RaidReport>> cb ){
		if (!online()){
			FileHandle f = Gdx.files.local( LOCAL_INBOX );
			ArrayList<RaidReport> out = new ArrayList<>();
			if (f.exists()){
				String text = f.readString( "UTF-8" );
				for (String line : text.split( "\\r?\\n" )){
					RaidReport r = RaidReport.decode( line );
					if (r != null) out.add( r );
				}
			}
			cb.ok( out );
			return;
		}

		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.GET );
		req.setUrl( BASE_URL + "/report?name=" + enc( GardenData.deviceId() ) + "&durable=1&sync=2" );
		req.setTimeOut( 15000 );
		send( req, new Cb<String>() {
			@Override
			public void ok( String body ){
				ArrayList<RaidReport> out = new ArrayList<>();
				if (body != null){
					for (String line : body.split( "\\r?\\n" )){
						int split = line.indexOf( '\t' );
						RaidReport r = RaidReport.decode( split < 0 ? line : line.substring( split + 1 ) );
						if (r != null){
							if (split >= 0) r.receiptKey = line.substring( 0, split );
							out.add( r );
						}
					}
				}
				cb.ok( out );
			}
			@Override
			public void fail( String error ){
				cb.fail( error );
			}
		} );
	}

	static void acknowledgeReports( String owner, ArrayList<RaidReport> reports ){
		if (!owner.equals( GardenData.deviceId() ) || MetaProgress.hasPendingSave()) return;
		if (!online()){
			if (!reports.isEmpty()) Gdx.files.local( LOCAL_INBOX ).delete();
			return;
		}
		acknowledgeDebits( owner );
		ArrayList<String> ids = new ArrayList<>();
		for (RaidReport report : reports) if (!report.settlementV2 && report.receiptKey != null) ids.add( report.receiptKey );
		if (ids.isEmpty()) return;
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/report/ack?name=" + enc( owner ) );
		req.setContent( String.join( "\n", ids ) );
		try {
			send( req, new Cb<String>() {
				@Override public void ok( String ignored ){}
				@Override public void fail( String error ){}
			} );
		} catch (RuntimeException e){
			Game.reportException( e );
		}
	}

	/** Retry the same debit after lost ACKs, even when the server already removed the inbox row. */
	private static void acknowledgeDebits( String owner ){
		if (sendingDebits || !RaidSettlements.hasDebits() || MetaProgress.hasPendingSave()) return;
		Map<String,String> batch = RaidSettlements.debitBatch();
		ArrayList<String> rows = new ArrayList<>();
		batch.forEach( (ticket, amounts) -> rows.add( ticket + "\t" + amounts ) );
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/report/ack?name=" + enc( owner ) + "&sync=2" );
		req.setContent( String.join( "\n", rows ) );
		sendingDebits = true;
		send( req, new Cb<String>(){
			@Override public void ok( String response ){
				sendingDebits = false;
				if (!owner.equals( GardenData.deviceId() ) || response == null || !"OK".equals( response.trim() )) return;
				if (RaidSettlements.acknowledged( batch )) HomeData.saveNow();
				acknowledgeDebits( owner );
			}
			@Override public void fail( String error ){ sendingDebits = false; }
		} );
	}

	public static void retrySettlements(){
		long now = System.currentTimeMillis();
		if (!online() || now < nextRecovery && nextRecovery - now <= 60_000L) return;
		nextRecovery = now + 60_000L;
		flushReports();
		if (RaidSettlements.hasDebits()){
			if (MetaProgress.hasPendingSave()) HomeData.saveNow();
			acknowledgeDebits( GardenData.deviceId() );
		}
		pollSettlements();
	}

	static void pollSettlements(){
		if (!online() || settlementPaused || pollingSettlements) return;
		List<String> due = RaidSettlements.pending();
		if (due.isEmpty()) return;
		pollingSettlements = true;
		readReceipts( GardenData.deviceId(), due, 0, settlementGeneration );
	}

	private static void readReceipts( String owner, List<String> due, int start, long generation ){
		int end = Math.min( start + 32, due.size() );
		List<String> batch = due.subList( start, end );
		Net.HttpRequest req = new Net.HttpRequest( Net.HttpMethods.POST );
		req.setUrl( BASE_URL + "/raid/settlements?device=" + enc( owner ) );
		req.setContent( String.join( "\n", batch ) );
		send( req, new Cb<String>(){
			@Override public void ok( String body ){
				if (generation != settlementGeneration) return;
				if (!owner.equals( GardenData.deviceId() )) { pollingSettlements = false; return; }
				boolean changed = false;
				if (body != null) for (String line : body.split( "\\r?\\n" )){
					int pos = line.indexOf( '\t' );
					if (pos <= 0) continue;
					String ticket = line.substring( 0, pos );
					if (batch.contains( ticket )) changed |= RaidSettlements.credit( ticket, line.substring( pos+1 ) );
				}
				if (changed){
					HomeData.saveNow();
					creditRefresh = true;
				}
				if (end < due.size()) readReceipts( owner, due, end, generation );
				else pollingSettlements = false;
			}
			@Override public void fail( String error ){
				if (generation == settlementGeneration) pollingSettlements = false;
			}
		} );
	}

	//*************************** 工具 ***************************

	/**
	 * libGDX 的 HTTP 回调跑在 NetThread 上，回调里一旦碰 UI（toast/新建窗口/换场景）就会在
	 * 非 GL 线程建纹理 —— 桌面端直接 JVM abort（Thread[NetThread0] No context is current），
	 * Android 端同样崩。统一投递回渲染线程再执行。
	 */
	private static void onRender( final Cb<String> cb, final boolean ok, final String payload ){
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call(){
				if (ok) cb.ok( payload );
				else cb.fail( payload );
			}
		} );
	}

	private static void send( Net.HttpRequest req, final Cb<String> cb ){
		req.setTimeOut( 15000 );
		// Android HttpURLConnection/OkHttp omits Content-Length on empty POST bodies unless set explicitly,
		// causing HTTP 411/network rejection on serverless gateways.
		String method = req.getMethod();
		if ((Net.HttpMethods.POST.equals( method ) || Net.HttpMethods.PUT.equals( method )
				|| Net.HttpMethods.PATCH.equals( method ))
				&& req.getContent() == null && req.getContentStream() == null){
			req.setContent( "" );
			if (req.getHeaders().get( "Content-Type" ) == null){
				req.setHeader( "Content-Type", "text/plain; charset=utf-8" );
			}
		}
		// 同步抛错、取消和异步失败共用一次性完成路径，避免场景一直等待或重复结算。
		java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
		Net.HttpResponseListener listener = new Net.HttpResponseListener() {
			private void complete( boolean ok, String payload ){
				if (done.compareAndSet( false, true )) onRender( cb, ok, payload );
			}

			@Override
			public void handleHttpResponse( Net.HttpResponse response ){
				int status;
				String body;
				try {
					status = response.getStatus().getStatusCode();
					body = response.getResultAsString();
				} catch (RuntimeException e){
					logFailure( req.getUrl(), "READ_ERROR", e );
					complete( false, "NETWORK" );
					return;
				}
				if (status / 100 == 2){
					complete( true, body );
				} else {
					String reason = body == null ? "" : body.trim();
					// 网关 5xx、无正文的 429 或异常消息不能伪装成业务错误。
					if (status / 100 != 4 || reason.isEmpty()
							|| (status != 409 && nameConflict( reason ))
							|| (status != 429 && reason.startsWith( "COOLDOWN" ))){
						reason = "HTTP_" + status;
					}
					logFailure( req.getUrl(), "status=" + status + " reason=" + reason, null );
					complete( false, reason );
				}
			}
			@Override public void failed( Throwable t ){
				logFailure( req.getUrl(), "FAILED", t );
				complete( false, "NETWORK" );
			}
			@Override public void cancelled(){ complete( false, "CANCELLED" ); }
		};
		try {
			Gdx.net.sendHttpRequest( req, listener );
		} catch (RuntimeException e){
			if (done.get()) throw e;
			listener.failed( e );
		}
	}

	private static void logFailure( String url, String detail, Throwable t ){
		try {
			String route = url == null ? "" : url.replaceFirst( "^https?://[^/]+", "" ).split( "\\?", 2 )[0];
			com.watabou.utils.DeviceCompat.log( "RaidNet",
					route + " -> " + detail + (t == null ? "" : " (" + t + ")") );
		} catch (Throwable ignored){
			// Headless test harnesses may not initialize platform logging.
		}
	}

	private static String enc( String s ){
		try {
			return URLEncoder.encode( s == null ? "" : s, "UTF-8" ).replace( "+", "%20" );
		} catch (UnsupportedEncodingException e){
			return "";
		}
	}
}

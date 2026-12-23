/*
 * 家园进攻系统：防守方收件箱（阶段 3）。
 *
 * HomeScene 在离线收益结算与绘制家园之前调用，先按时间顺序合并战报。
 * 合并结果同时写入家园战绩，跨场景切换后由 HomeScene 展示受袭日志。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public final class RaidInbox {

	private RaidInbox(){}

	private static final ArrayList<RaidHistory.Entry> pending = new ArrayList<>();
	private static String pendingOwner;
	/** Calls ready on the render thread when it is safe to settle offline production. */
	public static void poll( Consumer<Boolean> ready ){
		RaidNet.pauseSettlementPolling();
		String owner = GardenData.deviceId();
		RaidNet.fetchReports( new RaidNet.Cb<ArrayList<RaidReport>>() {
			@Override
			public void ok( ArrayList<RaidReport> list ){
				if (!owner.equals( GardenData.deviceId() )){
					ready.accept( false );
					return;
				}
				list.sort( Comparator.comparingLong( report -> report.time ) );
				ArrayList<RaidHistory.Entry> applied = new ArrayList<>();
				ArrayList<RaidReport> readyToAcknowledge = new ArrayList<>();
				for (RaidReport r : list){
					RaidHistory.Entry entry = r.applyAndRecord();
					if (entry != null) applied.add( entry );
					if (entry != null || r.wasApplied()) readyToAcknowledge.add( r );
				}
				if (!readyToAcknowledge.isEmpty() || RaidSettlements.hasDebits()){
					HomeData.saveNow();
					if (!MetaProgress.hasPendingSave()) RaidNet.acknowledgeReports( owner, readyToAcknowledge );
				}
				if (!applied.isEmpty()){
					if (!owner.equals( pendingOwner )) pending.clear();
					pendingOwner = owner;
					pending.addAll( applied );
					pending.sort( (a, b) -> Long.compare( b.time, a.time ) );
				}
				ready.accept( !applied.isEmpty() );
			}
			@Override
			public void fail( String error ){
				ready.accept( false );
			}
		} );
	}

	/** A newly credited resource must never travel on a conveyor during the previous offline period. */
	public static HomeData.OfflineReport settleAndResume( long now ){
		HomeData.OfflineReport report = HomeData.settleOffline( now );
		RaidNet.resumeSettlementPolling();
		return report;
	}

	public static List<RaidHistory.Entry> takePending(){
		List<RaidHistory.Entry> result = GardenData.deviceId().equals( pendingOwner )
				? new ArrayList<>( pending ) : Collections.emptyList();
		pending.clear();
		pendingOwner = null;
		return result;
	}
}

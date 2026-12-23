/*
 * 伤害统计（2026-11-21）
 * 英雄最近 100 条造成 / 承受记录，最新在前，随 Hero 存档。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.ledger;

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.List;

public final class DamageLog implements Bundlable {

	public static final int KEEP = 100;

	private final ArrayList<HitRecord> dealt = new ArrayList<>();
	private final ArrayList<HitRecord> taken = new ArrayList<>();

	public synchronized List<HitRecord> dealt(){
		return new ArrayList<>( dealt );
	}

	public synchronized List<HitRecord> taken(){
		return new ArrayList<>( taken );
	}

	public synchronized void clear(){
		dealt.clear();
		taken.clear();
	}

	public synchronized void add( HitRecord r ){
		ArrayList<HitRecord> list = r.dealt ? dealt : taken;
		list.add( 0, r );
		while (list.size() > KEEP){
			list.remove( list.size() - 1 );
		}
	}

	/**
	 * 连续同源持续伤害合并为一条：仅当最新一条是 DOT 且来源相同、回合相邻。
	 * 返回 true 表示已合并。
	 */
	public synchronized boolean mergeNewestDot( HitRecord r ){
		ArrayList<HitRecord> list = r.dealt ? dealt : taken;
		if (list.isEmpty()){
			return false;
		}
		HitRecord last = list.get( 0 );
		if (last.kind != HitRecord.DOT || r.kind != HitRecord.DOT){
			return false;
		}
		if (last.srcClass == null || !last.srcClass.equals( r.srcClass )){
			return false;
		}
		if (Math.abs( last.turn - r.turn ) > 2){
			return false;
		}
		// Copy on write: a tab may still be displaying the previous tick's snapshot.
		r.serial = last.serial;
		r.amount += last.amount;
		r.armorCut += last.armorCut;
		r.ticks += last.ticks;
		r.hpBefore = last.hpBefore;
		r.shieldBefore = last.shieldBefore;
		r.hpMax = last.hpMax;
		r.depth = last.depth;
		list.set(0, r);
		return true;
	}

	// ------------------------------------------------------------------ bundle
	private static final String DEALT = "dealt";
	private static final String TAKEN = "taken";
	private static final String COUNT = "n";

	@Override
	public synchronized void storeInBundle( Bundle bundle ){
		bundle.put( DEALT, write( dealt ) );
		bundle.put( TAKEN, write( taken ) );
	}

	private static Bundle write( ArrayList<HitRecord> list ){
		Bundle out = new Bundle();
		out.put( COUNT, list.size() );
		for (int i = 0; i < list.size(); i++){
			Bundle r = new Bundle();
			list.get( i ).storeInBundle( r );
			out.put( Integer.toString( i ), r );
		}
		return out;
	}

	@Override
	public synchronized void restoreFromBundle( Bundle bundle ){
		dealt.clear();
		taken.clear();
		read( bundle, DEALT, dealt, true );
		read( bundle, TAKEN, taken, false );
	}

	private static void read( Bundle bundle, String key, ArrayList<HitRecord> into, boolean ofDealt ){
		if (!bundle.contains( key )){
			return;
		}
		Bundle list = bundle.getBundle( key );
		int n = Math.min( KEEP, list.getInt( COUNT ) );
		for (int i = 0; i < n; i++){
			String k = Integer.toString( i );
			if (!list.contains( k )){
				continue;
			}
			HitRecord r = new HitRecord();
			r.restoreFromBundle( list.getBundle( k ) );
			r.dealt = ofDealt;
			into.add( r );
		}
	}
}

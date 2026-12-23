package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/**
 * 地牢之奕独立模式排行榜（2026-12-10）。
 *
 * 参照 SpectatorRankings / TrialRankings 的独立存档做法，与主线 rankings.dat 完全隔离。
 * 保留 Top 20；排序：通关优先 → 到达波次（高者优先）→ 用时（短者优先）→ 剩余生命（高者优先）。
 */
public class ChessRankings {

	public static final int TABLE_SIZE = 20;

	private static final String FILE = "chess_rankings.dat";
	private static final String KEY_RECORDS = "records";

	/** 已排序（名次从 1 开始）。 */
	public static final ArrayList<Record> records = new ArrayList<>();

	/** 最近一次提交的名次（1 起；未上榜为 -1），供结算窗展示。 */
	public static int lastRank = -1;

	private ChessRankings() {}

	private static final Comparator<Record> ORDER = new Comparator<Record>() {
		@Override
		public int compare( Record a, Record b ) {
			if (a.win != b.win) return a.win ? -1 : 1;
			if (a.wave != b.wave) return b.wave - a.wave;
			if (a.seconds != b.seconds) return a.seconds - b.seconds;
			if (a.hp != b.hp) return b.hp - a.hp;
			return Long.compare( b.time, a.time );
		}
	};

	public static void submit( boolean win, int wave, int level, HeroClass heroClass, int hp, int hpMax,
			int gold, int seconds, String reason, String lineup ) {
		Record rec = new Record();
		rec.win = win;
		rec.wave = wave;
		rec.level = level;
		rec.heroClass = heroClass;
		rec.hp = Math.max(0, hp);
		rec.hpMax = Math.max(1, hpMax);
		rec.gold = gold;
		rec.seconds = Math.max(0, seconds);
		rec.reason = reason == null ? "" : reason;
		rec.lineup = lineup == null ? "" : lineup;
		rec.time = System.currentTimeMillis();

		load();
		records.add( rec );
		Collections.sort( records, ORDER );
		lastRank = records.indexOf( rec ) + 1;
		while (records.size() > TABLE_SIZE) {
			records.remove( records.size() - 1 );
		}
		if (lastRank > TABLE_SIZE) lastRank = -1;
		save();
		DeviceCompat.log( "ChessRank", "record " + (win ? "WIN" : "LOSE") + " wave=" + wave
				+ " rank=" + lastRank );
	}

	public static void load() {
		records.clear();
		try {
			Bundle bundle = FileUtils.bundleFromFile( FILE );
			for (Bundlable b : bundle.getCollection( KEY_RECORDS )) {
				records.add( (Record) b );
			}
			Collections.sort( records, ORDER );
		} catch (IOException e) {
			//读不到就当没有：排行榜不是关键数据，不能让它崩菜单
		}
	}

	private static void save() {
		Bundle bundle = new Bundle();
		bundle.put( KEY_RECORDS, records );
		try {
			FileUtils.bundleToFile( FILE, bundle );
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException( e );
		}
	}

	public static String formatDuration( int seconds ) {
		int h = seconds / 3600;
		int m = (seconds % 3600) / 60;
		int s = seconds % 60;
		return h > 0
				? String.format( Locale.ROOT, "%d:%02d:%02d", h, m, s )
				: String.format( Locale.ROOT, "%02d:%02d", m, s );
	}

	public static class Record implements Bundlable {

		public boolean win;
		public int wave;
		public int level;
		public HeroClass heroClass;
		public int hp;
		public int hpMax = 1;
		public int gold;
		public int seconds;
		public long time;
		public String reason = "";
		/** 终局阵容摘要（多行文本）。 */
		public String lineup = "";

		public String date() {
			return new SimpleDateFormat( "yyyy-MM-dd HH:mm", Locale.ROOT ).format( new Date( time ) );
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			bundle.put( "win", win );
			bundle.put( "wave", wave );
			bundle.put( "level", level );
			bundle.put( "class", heroClass != null ? heroClass.name() : "" );
			bundle.put( "hp", hp );
			bundle.put( "hp_max", hpMax );
			bundle.put( "gold", gold );
			bundle.put( "seconds", seconds );
			bundle.put( "time", time );
			bundle.put( "reason", reason );
			bundle.put( "lineup", lineup );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			win = bundle.getBoolean( "win" );
			wave = bundle.getInt( "wave" );
			level = bundle.getInt( "level" );
			String cls = bundle.getString( "class" );
			heroClass = cls == null || cls.isEmpty() ? null : HeroClass.valueOf( cls );
			hp = bundle.getInt( "hp" );
			hpMax = Math.max( 1, bundle.getInt( "hp_max" ) );
			gold = bundle.getInt( "gold" );
			seconds = bundle.getInt( "seconds" );
			time = bundle.getLong( "time" );
			reason = bundle.getString( "reason" );
			lineup = bundle.getString( "lineup" );
		}
	}
}

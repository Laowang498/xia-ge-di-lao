package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * 惊天大变（观察者防守）—— 模式专属排行榜（玩家口径 2026-10-10）。
 *
 * 「以后该模式的对局记录只统计在这里」：
 *   · 判负不再提交主排行榜（Dungeon.fail 按 SpectatorMode.active 截断 Rankings.submit）；
 *   · 判胜原先完全不记录，现在也写进这里（SpectatorMode.finishEnding 是唯一写入点）。
 *
 * 每条记录：胜负 / 到达层数 / 职业 / 日期时间 / 累积战损。
 * 「累积战损」= 本局 AI 英雄受到的全部有效伤害累计（SpectatorMode.onHeroDamaged 每笔累加，
 * 含怪物 / 玩家陷阱 / 酸雾等特殊来源 —— 只要是真实扣血都算战损）。
 *
 * 存档：独立文件 spectator/rankings.dat（与第 99 槽存档同在 spectator/ 目录下，物理隔离），
 * 与主排行榜（rankings.dat）互不读写。保留 20 条，最新在前。
 */
public class SpectatorRankings {

	public static final int TABLE_SIZE = 20;

	private static final String FILE       = "spectator/rankings.dat";
	private static final String KEY_RECORDS = "records";

	/** 最新在前。 */
	public static final ArrayList<Record> records = new ArrayList<>();

	private SpectatorRankings() {}

	/** 写入一条对局记录（唯一调用点：SpectatorMode.finishEnding，胜/负都走这里）。 */
	public static void record( boolean win, int depth, HeroClass heroClass, int damage ) {
		Record rec = new Record();
		rec.win       = win;
		rec.depth     = depth;
		rec.heroClass = heroClass;
		rec.time      = Game.realTime;
		rec.damage    = damage;

		load();
		records.add( 0, rec );
		while (records.size() > TABLE_SIZE) {
			records.remove( records.size() - 1 );
		}
		save();
		DeviceCompat.log( "Spectator", "RANK record " + (win ? "WIN" : "LOSE")
				+ " depth=" + depth + " dmg=" + damage + " total=" + records.size() );
	}

	public static void load() {
		records.clear();
		try {
			Bundle bundle = FileUtils.bundleFromFile( FILE );
			for (Bundlable b : bundle.getCollection( KEY_RECORDS )) {
				records.add( (Record) b );
			}
		} catch (IOException e) {
			//读不到就当没有：排行榜不是关键数据，绝不能让它崩菜单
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

	public static class Record implements Bundlable {

		public boolean win;
		public int depth;
		public HeroClass heroClass;
		public long time;
		/** 本局累积战损（AI 英雄受到的有效伤害合计）。 */
		public int damage;

		/** 展示用日期时间。 */
		public String date() {
			return new SimpleDateFormat( "yyyy-MM-dd HH:mm", Locale.ROOT ).format( new Date( time ) );
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			bundle.put( "win", win );
			bundle.put( "depth", depth );
			bundle.put( "class", heroClass != null ? heroClass.name() : "" );
			bundle.put( "time", time );
			bundle.put( "damage", damage );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			win    = bundle.getBoolean( "win" );
			depth  = bundle.getInt( "depth" );
			String cls = bundle.getString( "class" );
			heroClass = cls == null || cls.isEmpty() ? null : HeroClass.valueOf( cls );
			time   = bundle.getLong( "time" );
			damage = bundle.getInt( "damage" );
		}
	}
}

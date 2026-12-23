package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/**
 * 试炼之地独立排行榜。
 *
 * 与主线 Rankings 完全分离：文件为 trial_rankings.dat，不写 rankings.dat，
 * 也不参与主线分数/成就/营地结算。记录每次通关或阵亡的试炼结果。
 */
public class TrialRankings {

	public static final int TABLE_SIZE = 10;
	public static final String RANKINGS_FILE = "trial_rankings.dat";

	private static final String RECORDS = "records";
	private static final String TOTAL = "total";
	private static final String WON = "won";

	public static ArrayList<Record> records = new ArrayList<>();
	public static int totalNumber = 0;
	public static int wonNumber = 0;

	private static boolean loaded = false;

	private TrialRankings() {
	}

	public static void load() {
		if (loaded) return;
		records = new ArrayList<>();
		totalNumber = 0;
		wonNumber = 0;
		try {
			Bundle bundle = FileUtils.bundleFromFile(RANKINGS_FILE);
			if (bundle != null) {
				for (Bundlable record : bundle.getCollection(RECORDS)) {
					if (record instanceof Record) {
						records.add((Record) record);
					}
				}
				totalNumber = bundle.getInt(TOTAL);
				wonNumber = bundle.getInt(WON);
			}
		} catch (Exception ignored) {
		}
		Collections.sort(records, RECORD_COMPARATOR);
		while (records.size() > TABLE_SIZE) {
			records.remove(records.size() - 1);
		}
		loaded = true;
	}

	public static void save() {
		Bundle bundle = new Bundle();
		bundle.put(RECORDS, records);
		bundle.put(TOTAL, totalNumber);
		bundle.put(WON, wonNumber);
		try {
			FileUtils.bundleToFile(RANKINGS_FILE, bundle);
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
		}
	}

	/** 记录一局试炼结果。调用前由 TrialMode.runRecorded 保证每局只记一次。 */
	public static void submit(boolean win) {
		if (Dungeon.hero == null) return;

		load();

		Record rec = new Record();
		rec.win = win;
		rec.heroClass = Dungeon.hero.heroClass;
		rec.heroLevel = Dungeon.hero.lvl;
		rec.depth = Math.max(1, Dungeon.deepestFloorReached);
		rec.kills = Statistics.enemiesSlain;
		rec.duration = Statistics.duration;
		rec.homeDropWood = Dungeon.homeDropWood;
		rec.homeDropStone = Dungeon.homeDropStone;
		rec.homeDropFood = Dungeon.homeDropFood;
		rec.homeDropIron = Dungeon.homeDropIron;
		DateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
		rec.date = format.format(new Date(Game.realTime));

		records.add(rec);
		Collections.sort(records, RECORD_COMPARATOR);
		while (records.size() > TABLE_SIZE) {
			records.remove(records.size() - 1);
		}

		totalNumber++;
		if (win) wonNumber++;

		save();
	}

	public static String formatDuration(float seconds) {
		int total = Math.max(0, (int) Math.ceil(seconds));
		return String.format(Locale.ROOT, "%02d:%02d", total / 60, total % 60);
	}

	private static final Comparator<Record> RECORD_COMPARATOR = new Comparator<Record>() {
		@Override
		public int compare(Record a, Record b) {
			//通关优先；其次最深楼层、击杀数；最后用时短者优先
			if (a.win != b.win) return a.win ? -1 : 1;
			int c = Integer.compare(b.depth, a.depth);
			if (c != 0) return c;
			c = Integer.compare(b.kills, a.kills);
			if (c != 0) return c;
			c = Float.compare(a.duration, b.duration);
			if (c != 0) return c;
			return b.date.compareTo(a.date);
		}
	};

	public static class Record implements Bundlable {

		public boolean win;
		public HeroClass heroClass = HeroClass.WARRIOR;
		public int heroLevel;
		public int depth;
		public int kills;
		public float duration;
		public int homeDropWood = -1;
		public int homeDropStone = -1;
		public int homeDropFood = -1;
		public int homeDropIron = -1;
		public String date = "";

		private static final String WIN = "win";
		private static final String CLASS = "class";
		private static final String LEVEL = "level";
		private static final String DEPTH = "depth";
		private static final String KILLS = "kills";
		private static final String DURATION = "duration";
		private static final String DATE = "date";
		private static final String HOME_DROP_WOOD = "home_drop_wood";
		private static final String HOME_DROP_STONE = "home_drop_stone";
		private static final String HOME_DROP_FOOD = "home_drop_food";
		private static final String HOME_DROP_IRON = "home_drop_iron";

		@Override
		public void storeInBundle(Bundle bundle) {
			bundle.put(WIN, win);
			bundle.put(CLASS, heroClass == null ? "" : heroClass.name());
			bundle.put(LEVEL, heroLevel);
			bundle.put(DEPTH, depth);
			bundle.put(KILLS, kills);
			bundle.put(DURATION, duration);
			bundle.put(DATE, date);
			bundle.put(HOME_DROP_WOOD, homeDropWood);
			bundle.put(HOME_DROP_STONE, homeDropStone);
			bundle.put(HOME_DROP_FOOD, homeDropFood);
			bundle.put(HOME_DROP_IRON, homeDropIron);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			win = bundle.getBoolean(WIN);
			try {
				heroClass = HeroClass.valueOf(bundle.getString(CLASS));
			} catch (Exception e) {
				heroClass = HeroClass.WARRIOR;
			}
			heroLevel = bundle.getInt(LEVEL);
			depth = bundle.getInt(DEPTH);
			kills = bundle.getInt(KILLS);
			duration = bundle.getFloat(DURATION);
			date = bundle.getString(DATE);
			homeDropWood = bundle.contains(HOME_DROP_WOOD) ? bundle.getInt(HOME_DROP_WOOD) : -1;
			homeDropStone = bundle.contains(HOME_DROP_STONE) ? bundle.getInt(HOME_DROP_STONE) : -1;
			homeDropFood = bundle.contains(HOME_DROP_FOOD) ? bundle.getInt(HOME_DROP_FOOD) : -1;
			homeDropIron = bundle.contains(HOME_DROP_IRON) ? bundle.getInt(HOME_DROP_IRON) : -1;
		}
	}
}

/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum Rankings {
	
	INSTANCE;
	
	public static final int TABLE_SIZE	= 11;
	
	public static final String RANKINGS_FILE = "rankings.dat";
	
	public ArrayList<Record> records;
	public int lastRecord;
	public int totalNumber;
	public int wonNumber;

	//The number of runs which are only present locally, not in the cloud
	public int localTotal;
	public int localWon;

	public Record latestDaily;
	public Record latestDailyReplay = null; //not stored, only meant to be temp
	public LinkedHashMap<Long, Integer> dailyScoreHistory = new LinkedHashMap<>();

	@SuppressWarnings({"rawtypes"})
	public void submit( boolean win, Object cause ) {

		load();
		
		Record rec = new Record();

		//we trim version to just the numbers, ignoring alpha/beta, etc.
		Pattern p = Pattern.compile("\\d+\\.\\d+\\.\\d+");
		Matcher m = p.matcher(ShatteredPixelDungeon.version);
		if (m.find()) {
			rec.version = "v" + m.group();
		} else {
			rec.version = "";
		}

		EscapeCrystal crystal = Dungeon.hero.belongings.getItem(EscapeCrystal.class);
		EscapeCrystal tempStore = new EscapeCrystal(); //yes we just use a second crystal to store current belongings lmao
		if (crystal != null){
			crystal.detachAll(Dungeon.hero.belongings.backpack);
			tempStore.storeHeroBelongings(Dungeon.hero);
			crystal.restoreHeroBelongings(Dungeon.hero, null);
			tempStore.collect();
		}

		DateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
		rec.date = format.format(new Date(Game.realTime));

		rec.cause = cause instanceof Class ? (Class)cause : cause.getClass();
		rec.win		= win;
		rec.heroClass	= Dungeon.hero.heroClass;
		rec.armorTier	= Dungeon.hero.tier();
		rec.herolevel	= Dungeon.hero.lvl;
		if (Statistics.highestAscent == 0){
			rec.depth = Statistics.deepestFloor;
			rec.ascending = false;
		} else {
			rec.depth = Statistics.highestAscent;
			rec.ascending = true;
		}
		rec.score       = calculateScore();
		//娱乐挑战（2026-11-21 玩家口径）：本局不产生排名分数
		if (Dungeon.funMode){
			rec.score = 0;
		//菜鸟模式（2026-11-21 玩家口径新增）：排行榜排名分数 -50%（向下取整）
		} else if (Dungeon.rookie){
			rec.score = rec.score / 2;
		}
		rec.customSeed  = Dungeon.customSeedText;
		rec.daily       = Dungeon.daily;
		rec.endlessLoops = Dungeon.endlessLoops;
		//菜鸟模式配套（2026-11-11）：本局收集的总营地金币（商店寄存 + 结算入账之和，折扣后口径）
		//胜利结算先于排行榜写入；读取结算快照可避免终局过场清理局内字段后显示 0。
		rec.campGold    = Math.max( Dungeon.campGoldGained, Dungeon.settledCampGoldGained );
		rec.homeDropWood = Dungeon.homeDropWood;
		rec.homeDropStone = Dungeon.homeDropStone;
		rec.homeDropFood = Dungeon.homeDropFood;
		rec.homeDropIron = Dungeon.homeDropIron;
		//排行榜详情·传说天赋（2026-11-21）：把本局所选传说天赋枚举名随记录保存，
		//Dungeon.chosenLegendTalents 只存在于局内存档，不写进记录的话旧局详情无法还原。
		StringBuilder legendNames = new StringBuilder();
		for (String talentName : Dungeon.chosenLegendTalents){
			if (legendNames.length() > 0) legendNames.append(',');
			legendNames.append(talentName);
		}
		rec.legendTalents = legendNames.toString();

		Badges.validateHighScore( rec.score );
		
		INSTANCE.saveGameData(rec);

		rec.gameID = UUID.randomUUID().toString();

		if (rec.daily){
			if (Dungeon.dailyReplay){
				latestDailyReplay = rec;
				return;
			}

			latestDaily = rec;
			if (Dungeon.seed <= DungeonSeed.TOTAL_SEEDS) {
				dailyScoreHistory.put(Dungeon.seed, rec.score);
			} else {
				dailyScoreHistory.put(Dungeon.seed - DungeonSeed.TOTAL_SEEDS, rec.score);
			}
			save();
			return;
		}

		records.add( rec );
		
		Collections.sort( records, scoreComparator );
		
		lastRecord = records.indexOf( rec );
		int size = records.size();
		while (size > TABLE_SIZE) {

			if (lastRecord == size - 1) {
				records.remove( size - 2 );
				lastRecord--;
			} else {
				records.remove( size - 1 );
			}

			size = records.size();
		}

		if (rec.customSeed.isEmpty()) {
			totalNumber++;
			if (win) {
				wonNumber++;
			}
		}

		Badges.validateGamesPlayed();
		
		save();

		if (crystal != null){
			tempStore.restoreHeroBelongings(Dungeon.hero, null);
		}
	}


	//assumes a ranking is loaded, or game is ending
	public int calculateScore(){

		if (Dungeon.initialVersion > ShatteredPixelDungeon.v1_2_3){
			Statistics.progressScore = Dungeon.hero.lvl * Statistics.deepestFloor * 65;
			Statistics.progressScore = Math.min(Statistics.progressScore, 50_000);

			if (Statistics.heldItemValue == 0) {
				EscapeCrystal crystal = Dungeon.hero.belongings.getItem(EscapeCrystal.class);
				if (crystal != null && crystal.storedItems != null){
					Belongings stored = new Belongings(Dungeon.hero);
					stored.restoreFromBundle(crystal.storedItems.getBundle(EscapeCrystal.BELONGINGS));

					for (Item i : stored) {

					}
				}
				for (Item i : Dungeon.hero.belongings) {
					Statistics.heldItemValue += i.value();
					if (i instanceof CorpseDust && Statistics.deepestFloor >= 10){
						// in case player kept the corpse dust, for a necromancer run
						//we also override the score here, ignoring penalties
						Statistics.questScores[1] = 2000;
					}
				}
			}
			Statistics.treasureScore = Statistics.goldCollected + Statistics.heldItemValue;
			Statistics.treasureScore = Math.min(Statistics.treasureScore, 20_000);

			Statistics.exploreScore = 0;
			int scorePerFloor = Statistics.floorsExplored.size * 50;
			for (float percentExplored : Statistics.floorsExplored.valueList()){
				Statistics.exploreScore += Math.round(percentExplored*scorePerFloor);
			}

			Statistics.totalBossScore = 0;
			for (int i : Statistics.bossScores){
				if (i > 0) Statistics.totalBossScore += i;
			}

			Statistics.totalQuestScore = 0;
			for (int i : Statistics.questScores){
				if (i > 0) Statistics.totalQuestScore += i;
			}

			Statistics.winMultiplier = 1f;
			if (Statistics.gameWon)         Statistics.winMultiplier += 1f;
			if (Statistics.ascended)        Statistics.winMultiplier += 0.5f;

		//pre v1.3.0 runs have different score calculations
		//only progress and treasure score, and they are each up to 50% bigger
		//win multiplier is a simple 2x if run was a win, challenge multi is the same as 1.3.0
		} else {
			Statistics.progressScore = Dungeon.hero.lvl * Statistics.deepestFloor * 100;
			Statistics.treasureScore = Math.min(Statistics.goldCollected, 30_000);

			Statistics.exploreScore = Statistics.totalBossScore = Statistics.totalQuestScore = 0;

			Statistics.winMultiplier = Statistics.gameWon ? 2 : 1;

		}

		Statistics.chalMultiplier = (float)Math.pow(1.25, Challenges.activeChallenges());
		Statistics.chalMultiplier = Math.round(Statistics.chalMultiplier*20f)/20f;

		Statistics.totalScore = Statistics.progressScore + Statistics.treasureScore + Statistics.exploreScore
					+ Statistics.totalBossScore + Statistics.totalQuestScore;

		//无尽模式：每完成 1 次循环 +3000 分，最多计 300 次（+900,000 上限），与胜利/挑战倍率同乘
		Statistics.totalScore += Math.min(Dungeon.endlessLoops, 300) * 3000;

		Statistics.totalScore *= Statistics.winMultiplier * Statistics.chalMultiplier;

		return Statistics.totalScore;
	}

	public static final String HERO         = "hero";
	public static final String STATS        = "stats";
	public static final String BADGES       = "badges";
	public static final String HANDLERS     = "handlers";
	public static final String CHALLENGES   = "challenges";
	public static final String GAME_VERSION = "game_version";
	public static final String SEED         = "seed";
	public static final String CUSTOM_SEED	= "custom_seed";
	public static final String DAILY	    = "daily";
	public static final String DAILY_REPLAY	= "daily_replay";

	@SuppressWarnings({"unchecked"})
	public void saveGameData(Record rec){
		if (Dungeon.hero == null){
			rec.gameData = null;
			return;
		}

		rec.gameData = new Bundle();

		Belongings belongings = Dungeon.hero.belongings;

		//save the hero and belongings
		ArrayList<Item> allItems = (ArrayList<Item>) belongings.backpack.items.clone();
		//remove items that won't show up in the rankings screen
		for (Item item : belongings.backpack.items.toArray( new Item[0])) {
			if (item instanceof Bag){
				for (Item bagItem : ((Bag) item).items.toArray( new Item[0])){
					if (Dungeon.quickslot.contains(bagItem)
							&& !Dungeon.quickslot.contains(item)){
						belongings.backpack.items.add(bagItem);
					}
				}
			}
			if (!(item instanceof Trinket)
					&& !(item instanceof EscapeCrystal)
					&& !Dungeon.quickslot.contains(item)) {
				belongings.backpack.items.remove(item);
			}
		}

		//remove all buffs (ones tied to equipment will be re-applied)
		for(Buff b : Dungeon.hero.buffs()){
			//except Duelist's melee weapon charge buff
			if (!(b instanceof MeleeWeapon.Charger)) {
				Dungeon.hero.remove(b);
			}
		}

		rec.gameData.put( HERO, Dungeon.hero );

		//save stats
		Bundle stats = new Bundle();
		Statistics.storeInBundle(stats);
		rec.gameData.put( STATS, stats);

		//save badges
		Bundle badges = new Bundle();
		Badges.saveLocal(badges);
		rec.gameData.put( BADGES, badges);

		//save handler information
		Bundle handler = new Bundle();
		Scroll.saveSelectively(handler, belongings.backpack.items);
		Potion.saveSelectively(handler, belongings.backpack.items);
		//include potentially worn rings
		if (belongings.misc != null)        belongings.backpack.items.add(belongings.misc);
		if (belongings.ring != null)        belongings.backpack.items.add(belongings.ring);
		Ring.saveSelectively(handler, belongings.backpack.items);
		Gem.saveSelectively(handler, belongings.backpack.items);
		rec.gameData.put( HANDLERS, handler);

		//restore items now that we're done saving
		belongings.backpack.items = allItems;
		
		//save challenges
		rec.gameData.put( CHALLENGES, Dungeon.challenges );

		rec.gameData.put( GAME_VERSION, Dungeon.initialVersion );

		rec.gameData.put( SEED, Dungeon.seed );
		rec.gameData.put( CUSTOM_SEED, Dungeon.customSeedText );
		rec.gameData.put( DAILY, Dungeon.daily );
		rec.gameData.put( DAILY_REPLAY, Dungeon.dailyReplay );
	}

	public void loadGameData(Record rec){
		Bundle data = rec.gameData;

		Actor.clear();
		Dungeon.hero = null;
		Dungeon.level = null;
		Generator.fullReset();
		Notes.reset();
		Dungeon.quickslot.reset();
		QuickSlotButton.reset();
		Toolbar.swappedQuickslots = false;

		if (data == null) return;

		Bundle handler = data.getBundle(HANDLERS);
		Scroll.restore(handler);
		Potion.restore(handler);
		Ring.restore(handler);
		Gem.restore(handler);

		Badges.loadLocal(data.getBundle(BADGES));

		Dungeon.hero = (Hero)data.get(HERO);
		Dungeon.hero.belongings.identify();

		Statistics.restoreFromBundle(data.getBundle(STATS));

		//无尽模式：详情页重算分数时临时使用该记录存档里的无尽层数；算完立即还原全局值，
		//避免查看排行榜把当前局的无尽层数/HUD/怪物倍率改掉。
		int prevEndlessLoops = Dungeon.endlessLoops;
		Dungeon.endlessLoops = data.contains("endless_loops") ? data.getInt("endless_loops") : 0;

		Dungeon.challenges = data.getInt(CHALLENGES);

		Dungeon.initialVersion = data.getInt(GAME_VERSION);

		if (Dungeon.initialVersion <= ShatteredPixelDungeon.v1_2_3){
			Statistics.gameWon = rec.win;
		}
		rec.score = calculateScore();
		Dungeon.endlessLoops = prevEndlessLoops;

		if (rec.gameData.contains(SEED)){
			Dungeon.seed = rec.gameData.getLong(SEED);
			Dungeon.customSeedText = rec.gameData.getString(CUSTOM_SEED);
			Dungeon.daily = rec.gameData.getBoolean(DAILY);
			Dungeon.dailyReplay = rec.gameData.getBoolean(DAILY_REPLAY);
		} else {
			Dungeon.seed = -1;
			Dungeon.customSeedText = "";
			Dungeon.daily = Dungeon.dailyReplay = false;
		}
	}
	
	private static final String RECORDS	= "records";
	private static final String LATEST	= "latest";
	private static final String TOTAL	= "total";
	private static final String WON     = "won";

	public static final String LATEST_DAILY	        = "latest_daily";
	public static final String DAILY_HISTORY_DATES  = "daily_history_dates";
	public static final String DAILY_HISTORY_SCORES = "daily_history_scores";

	public void save() {
		Bundle bundle = new Bundle();
		bundle.put( RECORDS, records );
		bundle.put( LATEST, lastRecord );
		bundle.put( TOTAL, totalNumber );
		bundle.put( WON, wonNumber );

		bundle.put(LATEST_DAILY, latestDaily);

		long[] dates = new long[dailyScoreHistory.size()];
		int[] scores = new int[dailyScoreHistory.size()];
		int i = 0;
		for (Long l : dailyScoreHistory.keySet()){
			dates[i] = l;
			scores[i] = dailyScoreHistory.get(l);
			i++;
		}
		bundle.put(DAILY_HISTORY_DATES, dates);
		bundle.put(DAILY_HISTORY_SCORES, scores);

		try {
			FileUtils.bundleToFile( RANKINGS_FILE, bundle);
		} catch (IOException e) {
			ShatteredPixelDungeon.reportException(e);
		}

	}
	
	public void load() {
		
		if (records != null) {
			return;
		}
		
		records = new ArrayList<>();
		
		try {
			Bundle bundle = FileUtils.bundleFromFile( RANKINGS_FILE );
			
			for (Bundlable record : bundle.getCollection( RECORDS )) {
				records.add( (Record)record );
			}
			lastRecord = bundle.getInt( LATEST );
			
			totalNumber = bundle.getInt( TOTAL );
			if (totalNumber == 0) {
				totalNumber = records.size();
			}

			wonNumber = bundle.getInt( WON );
			if (wonNumber == 0) {
				for (Record rec : records) {
					if (rec.win) {
						wonNumber++;
					}
				}
			}

			if (bundle.contains(LATEST_DAILY)){
				latestDaily = (Record) bundle.get(LATEST_DAILY);

				dailyScoreHistory.clear();
				int[] scores = bundle.getIntArray(DAILY_HISTORY_SCORES);
				int i = 0;
				long latestDate = 0;
				for (long date : bundle.getLongArray(DAILY_HISTORY_DATES)){
					dailyScoreHistory.put(date, scores[i]);
					if (date > latestDate) latestDate = date;
					i++;
				}
				if (latestDate > SPDSettings.lastDaily()){
					SPDSettings.lastDaily(latestDate);
				}
			}

		} catch (IOException e) {
		}
	}
	
	/**
	 * 合并另一份排行榜（局外数据导入用）。
	 * <p>
	 * 每局按 gameID 去重取并集，再按分数排序截到 TABLE_SIZE，和游戏自己结算时的口径一致；
	 * 局数/胜场取较大值，避免两边各存一份累加翻倍；每日赛局历史按日期取较大分数。
	 */
	public void mergeGlobal( Bundle foreign ){
		if (foreign == null){
			return;
		}
		load();

		String lastID = (lastRecord >= 0 && lastRecord < records.size())
				? records.get( lastRecord ).gameID : null;

		ArrayList<Record> all = new ArrayList<>( records );
		HashSet<String> ids = new HashSet<>();
		for (Record rec : records){
			ids.add( rec.gameID );
		}
		if (foreign.contains( RECORDS )){
			for (Bundlable b : foreign.getCollection( RECORDS )){
				Record rec = (Record)b;
				if (ids.add( rec.gameID )){
					all.add( rec );
				}
			}
		}
		Collections.sort( all, scoreComparator );
		while (all.size() > TABLE_SIZE){
			all.remove( all.size() - 1 );
		}
		records = all;

		//"最新一局"高亮跟着本机原来那局走，被挤出榜单就落到第一名
		lastRecord = 0;
		if (lastID != null){
			for (int i = 0; i < records.size(); i++){
				if (lastID.equals( records.get( i ).gameID )){
					lastRecord = i;
					break;
				}
			}
		}

		totalNumber = Math.max( totalNumber, foreign.getInt( TOTAL ) );
		wonNumber = Math.max( wonNumber, foreign.getInt( WON ) );

		if (foreign.contains( LATEST_DAILY )){
			Record other = (Record)foreign.get( LATEST_DAILY );
			if (latestDaily == null || (other.date != null
					&& (latestDaily.date == null || other.date.compareTo( latestDaily.date ) > 0))){
				latestDaily = other;
			}
		}

		if (foreign.contains( DAILY_HISTORY_DATES ) && foreign.contains( DAILY_HISTORY_SCORES )){
			long[] dates = foreign.getLongArray( DAILY_HISTORY_DATES );
			int[] scores = foreign.getIntArray( DAILY_HISTORY_SCORES );
			if (dates != null && scores != null){
				int n = Math.min( dates.length, scores.length );
				for (int i = 0; i < n; i++){
					Integer local = dailyScoreHistory.get( dates[i] );
					if (local == null || scores[i] > local){
						dailyScoreHistory.put( dates[i], scores[i] );
					}
				}
			}
		}
	}

	@SuppressWarnings({"rawtypes"})
	public static class Record implements Bundlable {

		private static final String CAUSE   = "cause";
		private static final String WIN		= "win";
		private static final String SCORE	= "score";
		private static final String CLASS	= "class";
		private static final String TIER	= "tier";
		private static final String LEVEL	= "level";
		private static final String DEPTH	= "depth";
		private static final String ASCEND	= "ascending";
		private static final String DATA	= "gameData";
		private static final String ID      = "gameID";
		private static final String SEED    = "custom_seed";
		private static final String DAILY   = "daily";
		private static final String ENDLESS_LOOPS = "endless_loops";
		//菜鸟模式配套（2026-11-11）：本局收集的总营地金币（商店寄存 + 结算入账之和）
		private static final String CAMP_GOLD = "camp_gold";
		//排行榜详情·传说天赋（2026-11-21）：本局所选传说天赋枚举名，逗号分隔；旧档缺键 = 空
		private static final String LEGEND_TALENTS = "legend_talents";
		//家园资源（2026-11-25）：本局怪物掉落的木/石/食/铁；旧档缺键 = -1
		private static final String HOME_DROP_WOOD = "home_drop_wood";
		private static final String HOME_DROP_STONE = "home_drop_stone";
		private static final String HOME_DROP_FOOD = "home_drop_food";
		private static final String HOME_DROP_IRON = "home_drop_iron";

		private static final String DATE    = "date";
		private static final String VERSION = "version";

		public Class cause;
		public boolean win;

		public HeroClass heroClass;
		public int armorTier;
		public int herolevel;
		public int depth;
		public boolean ascending;

		public Bundle gameData;
		public String gameID;

		//Note this is for summary purposes, visible score should be re-calculated from game data
		public int score;

		public String customSeed;
		public boolean daily;
		//无尽模式：该局完成的无尽循环数（旧档缺键 = 0）
		public int endlessLoops;

		//菜鸟模式配套（2026-11-11）：本局收集的总营地金币；旧档缺键 = -1（排行榜显示「-」）
		public int campGold = -1;

		//排行榜详情·传说天赋（2026-11-21）：本局所选传说天赋枚举名（逗号分隔）；旧档/无天赋 = 空串
		public String legendTalents = "";

		//家园资源（2026-11-25）：本局怪物掉落的木/石/食/铁；旧档缺键 = -1
		public int homeDropWood = -1;
		public int homeDropStone = -1;
		public int homeDropFood = -1;
		public int homeDropIron = -1;

		public String date;
		public String version;

		public String desc(){
			if (win){
				if (ascending){
					return Messages.get(this, "ascended");
				} else {
					return Messages.get(this, "won");
				}
			} else if (cause == null) {
				return Messages.get(this, "something");
			} else {
				String result = Messages.get(cause, "rankings_desc", (Messages.get(cause, "name")));
				if (result.contains(Messages.NO_TEXT_FOUND)){
					return Messages.get(this, "something");
				} else {
					return result;
				}
			}
		}
		
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			
			if (bundle.contains( CAUSE )) {
				cause = bundle.getClass( CAUSE );
			} else {
				cause = null;
			}
			
			win		    = bundle.getBoolean( WIN );
			score	    = bundle.getInt( SCORE );
			customSeed  = bundle.getString( SEED );
			daily       = bundle.getBoolean( DAILY );
			endlessLoops = bundle.contains( ENDLESS_LOOPS ) ? bundle.getInt( ENDLESS_LOOPS ) : 0;
			//菜鸟模式配套：本局收集的总营地金币（纯新增键，旧档缺键 = -1 显示「-」）
			campGold    = bundle.contains( CAMP_GOLD ) ? bundle.getInt( CAMP_GOLD ) : -1;
			//排行榜详情·传说天赋（纯新增键，旧档缺键 = 空串 → 详情页不显示该页签）
			legendTalents = bundle.contains( LEGEND_TALENTS ) ? bundle.getString( LEGEND_TALENTS ) : "";
			homeDropWood = bundle.contains( HOME_DROP_WOOD ) ? bundle.getInt( HOME_DROP_WOOD ) : -1;
			homeDropStone = bundle.contains( HOME_DROP_STONE ) ? bundle.getInt( HOME_DROP_STONE ) : -1;
			homeDropFood = bundle.contains( HOME_DROP_FOOD ) ? bundle.getInt( HOME_DROP_FOOD ) : -1;
			homeDropIron = bundle.contains( HOME_DROP_IRON ) ? bundle.getInt( HOME_DROP_IRON ) : -1;

			heroClass	= bundle.getEnum( CLASS, HeroClass.class );
			armorTier	= bundle.getInt( TIER );
			herolevel   = bundle.getInt( LEVEL );
			depth       = bundle.getInt( DEPTH );
			ascending   = bundle.getBoolean( ASCEND );

			if (bundle.contains( DATE )){
				date = bundle.getString( DATE );
				version = bundle.getString( VERSION );
			} else {
				date = version = null;
			}

			if (bundle.contains(DATA))  gameData = bundle.getBundle(DATA);
			if (bundle.contains(ID))   gameID = bundle.getString(ID);
			
			if (gameID == null) gameID = UUID.randomUUID().toString();

		}
		
		@Override
		public void storeInBundle( Bundle bundle ) {
			
			if (cause != null) bundle.put( CAUSE, cause );

			bundle.put( WIN, win );
			bundle.put( SCORE, score );
			bundle.put( SEED, customSeed );
			bundle.put( DAILY, daily );
			bundle.put( ENDLESS_LOOPS, endlessLoops );
			//菜鸟模式配套：本局收集的总营地金币（-1 = 旧档无数据）
			bundle.put( CAMP_GOLD, campGold );
			//排行榜详情·传说天赋：旧档读出来是空串，详情页据此隐藏页签
			bundle.put( LEGEND_TALENTS, legendTalents );
			bundle.put( HOME_DROP_WOOD, homeDropWood );
			bundle.put( HOME_DROP_STONE, homeDropStone );
			bundle.put( HOME_DROP_FOOD, homeDropFood );
			bundle.put( HOME_DROP_IRON, homeDropIron );

			bundle.put( CLASS, heroClass );
			bundle.put( TIER, armorTier );
			bundle.put( LEVEL, herolevel );
			bundle.put( DEPTH, depth );
			bundle.put( ASCEND, ascending );

			bundle.put( DATE, date );
			bundle.put( VERSION, version );

			if (gameData != null) bundle.put( DATA, gameData );
			bundle.put( ID, gameID );
		}
	}

	public static final Comparator<Record> scoreComparator = new Comparator<Rankings.Record>() {
		@Override
		public int compare( Record lhs, Record rhs ) {
			//this covers custom seeded runs and dailies
			if (rhs.customSeed.isEmpty() && !lhs.customSeed.isEmpty()){
				return +1;
			} else if (lhs.customSeed.isEmpty() && !rhs.customSeed.isEmpty()){
				return -1;
			}

			int result = (int)Math.signum( rhs.score - lhs.score );
			if (result == 0) {
				return (int)Math.signum( rhs.gameID.hashCode() - lhs.gameID.hashCode());
			} else {
				return result;
			}
		}
	};
}

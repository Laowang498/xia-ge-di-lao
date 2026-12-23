/*
 * 宝可梦模式·独立排行榜（玩家口径 2026-11-10）
 *
 * 与主排行榜 / 观察者排行榜完全隔离：独立文件 pokemon/rankings.dat。
 * 记录字段严格按玩家口径：
 *   得分 / 游戏时长 / 最高层数 / 地牢种子 / 怪物击杀数 / 宠物总等级 / 宠物最高伤害
 * 另存：胜负、日期、职业、结算时携带的宠物快照（供详情窗「宠物」页展示）。
 *
 * 写入点：Dungeon.fail / Dungeon.win 且 PokemonMode.active（死亡与胜利都记录）。
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class PokemonRankings {

	public static final int TABLE_SIZE = 50;

	private static final String FILE       = "pokemon/rankings.dat";
	private static final String KEY_RECORDS = "records";

	/** 最新在前。 */
	public static final ArrayList<Record> records = new ArrayList<>();

	private PokemonRankings(){}

	/** 写入一条对局记录（Dungeon.fail / Dungeon.win 调用，胜/负都写）。 */
	public static void record( boolean win ){
		Record rec = new Record();
		rec.win       = win;
		rec.score     = Rankings.INSTANCE.calculateScore();
		rec.depth     = Statistics.deepestFloor;
		rec.seed      = Dungeon.seed;
		rec.kills     = Statistics.enemiesSlain;
		rec.time      = Game.realTime;
		rec.heroClass = Dungeon.hero != null ? Dungeon.hero.heroClass : null;

		//游戏时长：优先用真实时间（队伍容器里记录的本局开始时间）；
		//旧档没有开始时间时，退回游戏内时长（Statistics.duration，单位≈分钟）。
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TamedPartyMemory mem = PokemonMode.memory();
		if (mem != null && mem.runStartMs > 0){
			rec.durationSec = (int)Math.max( 0L, (Game.realTime - mem.runStartMs) / 1000L );
		} else {
			rec.durationSec = Math.max( 0, Math.round( Statistics.duration * 60f ) );
		}

		//宠物快照 + 总等级 + 单次最高伤害
		rec.pets = collectPets();
		for (PokemonMode.PetData p : rec.pets){
			rec.petTotalLevel += Math.max( 1, p.level );
		}
		rec.petMaxDamage = PokemonMode.runPetMaxDamage();
		rec.homeDropWood = Dungeon.homeDropWood;
		rec.homeDropStone = Dungeon.homeDropStone;
		rec.homeDropFood = Dungeon.homeDropFood;
		rec.homeDropIron = Dungeon.homeDropIron;

		load();
		records.add( 0, rec );
		while (records.size() > TABLE_SIZE){
			records.remove( records.size() - 1 );
		}
		save();
	}

	/** 出战 + 待命 + 球内全部宠物（按 uid 去重）。 */
	private static ArrayList<PokemonMode.PetData> collectPets(){
		ArrayList<PokemonMode.PetData> result = new ArrayList<>();
		ArrayList<Integer> seen = new ArrayList<>();

		for (PokemonMode.PetData p : PokemonMode.party()){
			if (p == null) continue;
			int uid = p.uid;
			if (uid != 0 && seen.contains( uid )) continue;
			if (uid != 0) seen.add( uid );
			result.add( p );
		}

		for (Pokeball b : PokemonMode.storedBalls()){
			PokemonMode.PetData p = b.storedPet;
			if (p == null) continue;
			int uid = p.uid;
			if (uid != 0 && seen.contains( uid )) continue;
			if (uid != 0) seen.add( uid );
			result.add( p );
		}
		return result;
	}

	public static void load(){
		records.clear();
		try {
			Bundle bundle = FileUtils.bundleFromFile( FILE );
			for (Bundlable b : bundle.getCollection( KEY_RECORDS )){
				records.add( (Record) b );
			}
		} catch (IOException e){
			//读不到就当没有：排行榜不是关键数据，绝不能让它崩菜单
		}
	}

	private static void save(){
		Bundle bundle = new Bundle();
		bundle.put( KEY_RECORDS, records );
		try {
			FileUtils.bundleToFile( FILE, bundle );
		} catch (IOException e){
			ShatteredPixelDungeon.reportException( e );
		}
	}

	public static class Record implements Bundlable {

		public boolean win;
		public int score;
		/** 真实游戏时长（秒）。 */
		public int durationSec;
		public int depth;
		public long seed;
		public int kills;
		public int petTotalLevel;
		public int petMaxDamage;
		public int homeDropWood = -1;
		public int homeDropStone = -1;
		public int homeDropFood = -1;
		public int homeDropIron = -1;
		public HeroClass heroClass;
		public long time;
		public ArrayList<PokemonMode.PetData> pets = new ArrayList<>();

		public String date(){
			return new SimpleDateFormat( "yyyy-MM-dd HH:mm", Locale.ROOT ).format( new Date( time ) );
		}

		/** 时长文本：H:MM:SS / M:SS。 */
		public String durationText(){
			int s = Math.max( 0, durationSec );
			int h = s / 3600;
			int m = (s % 3600) / 60;
			int sec = s % 60;
			if (h > 0) return String.format( Locale.ROOT, "%d:%02d:%02d", h, m, sec );
			return String.format( Locale.ROOT, "%d:%02d", m, sec );
		}

		public String seedText(){
			return Long.toString( seed );
		}

		@Override
		public void storeInBundle( Bundle bundle ){
			bundle.put( "win", win );
			bundle.put( "score", score );
			bundle.put( "duration_sec", durationSec );
			bundle.put( "depth", depth );
			bundle.put( "seed", seed );
			bundle.put( "kills", kills );
			bundle.put( "pet_total_level", petTotalLevel );
			bundle.put( "pet_max_damage", petMaxDamage );
			bundle.put( "home_drop_wood", homeDropWood );
			bundle.put( "home_drop_stone", homeDropStone );
			bundle.put( "home_drop_food", homeDropFood );
			bundle.put( "home_drop_iron", homeDropIron );
			bundle.put( "class", heroClass != null ? heroClass.name() : "" );
			bundle.put( "time", time );
			bundle.put( "pet_count", pets.size() );
			for (int i = 0; i < pets.size(); i++){
				pets.get( i ).store( bundle, i );
			}
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			win        = bundle.getBoolean( "win" );
			score      = bundle.getInt( "score" );
			durationSec = bundle.getInt( "duration_sec" );
			depth      = bundle.getInt( "depth" );
			seed       = bundle.getLong( "seed" );
			kills      = bundle.getInt( "kills" );
			petTotalLevel = bundle.getInt( "pet_total_level" );
			petMaxDamage  = bundle.getInt( "pet_max_damage" );
			homeDropWood = bundle.contains( "home_drop_wood" ) ? bundle.getInt( "home_drop_wood" ) : -1;
			homeDropStone = bundle.contains( "home_drop_stone" ) ? bundle.getInt( "home_drop_stone" ) : -1;
			homeDropFood = bundle.contains( "home_drop_food" ) ? bundle.getInt( "home_drop_food" ) : -1;
			homeDropIron = bundle.contains( "home_drop_iron" ) ? bundle.getInt( "home_drop_iron" ) : -1;
			String cls = bundle.getString( "class" );
			heroClass  = cls == null || cls.isEmpty() ? null : HeroClass.valueOf( cls );
			time       = bundle.getLong( "time" );

			int count = bundle.getInt( "pet_count" );
			pets = new ArrayList<>();
			for (int i = 0; i < count; i++){
				PokemonMode.PetData p = new PokemonMode.PetData();
				p.restore( bundle, i );
				pets.add( p );
			}
		}
	}
}

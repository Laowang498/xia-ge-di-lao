/*
 * 宝可梦模式·开放地图主题
 *
 * 只做“阶段 -> 图集/水面/音乐/主题标记”的映射，不生成地形。
 * 主题判定沿用 Dungeon 现有的种子结果，保证同存档/同种子稳定。
 * 音乐复用各原版关卡已有的 track list，不新增任何音频/图片资源。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.FlowerWorldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RuinedCityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarWorldLevel;
import com.watabou.noosa.audio.Music;

public final class PokemonTheme {

	public enum Family {
		SEWER,
		PRISON,
		CAVES,
		CITY,
		HALLS,
		FINALE
	}

	private final int stage;
	private final Family family;
	private final boolean snowfield;
	private final boolean ruinedCity;
	private final boolean deathCave;
	private final boolean flowerWar;
	/** 繁花/战火同属“新城”主题；原版 18~19 层使用战火外观。 */
	private final boolean warWorld;

	private PokemonTheme( int stage, Family family,
			boolean snowfield, boolean ruinedCity, boolean deathCave,
			boolean flowerWar, boolean warWorld ){
		this.stage = stage;
		this.family = family;
		this.snowfield = snowfield;
		this.ruinedCity = ruinedCity;
		this.deathCave = deathCave;
		this.flowerWar = flowerWar;
		this.warWorld = warWorld;
	}

	public static PokemonTheme forStage( int stage ){
		stage = Math.max( 1, Math.min( PokemonMapRoute.STAGES, stage ) );

		Family family;
		switch (stage){
			case 1:
				family = Family.SEWER;
				break;
			case 2:
				family = Family.PRISON;
				break;
			case 3:
				family = Family.CAVES;
				break;
			case 4:
				family = Family.CITY;
				break;
			case 5:
				family = Family.HALLS;
				break;
			default:
				family = Family.FINALE;
				break;
		}

		boolean snow = family == Family.SEWER && Dungeon.snowfieldSewers();
		boolean ruined = family == Family.PRISON && Dungeon.ruinedCityPrison();
		boolean death = family == Family.CAVES && Dungeon.deathCaveThisRun;
		boolean flowerWar = family == Family.CITY && Dungeon.flowerWarCity();
		//繁花/战火是同一张开放地图：在 16 层创建时用繁花外观；
		//若后续在 18 层以后重建该图，则自动切换为战火外观，与原版 16~17/18~19 的划分一致。
		boolean war = flowerWar && Dungeon.depth >= 18;

		return new PokemonTheme( stage, family, snow, ruined, death, flowerWar, war );
	}

	public int stage(){
		return stage;
	}

	public Family family(){
		return family;
	}

	public boolean snowfield(){
		return snowfield;
	}

	public boolean ruinedCity(){
		return ruinedCity;
	}

	public boolean deathCave(){
		return deathCave;
	}

	public boolean flowerWar(){
		return flowerWar;
	}

	/** 包内可见：地形装饰用它区分繁花/战火。 */
	boolean warWorld(){
		return warWorld;
	}

	public String tilesTex(){
		switch (family){
			case SEWER:
				return snowfield ? Assets.Environment.TILES_SNOWFIELD : Assets.Environment.TILES_SEWERS;
			case PRISON:
				return ruinedCity ? Assets.Environment.TILES_RUINED_CITY : Assets.Environment.TILES_PRISON;
			case CAVES:
				//死亡洞窟沿用死洞的豺狼洞窟图集，其余阶段 3 用普通洞穴图集
				return deathCave ? Assets.Environment.TILES_CAVES_GNOLL : Assets.Environment.TILES_CAVES;
			case CITY:
				if (warWorld) return Assets.Environment.TILES_WAR;
				return flowerWar ? Assets.Environment.TILES_FLOWER : Assets.Environment.TILES_CITY;
			case HALLS:
				return Assets.Environment.TILES_HALLS;
			case FINALE:
			default:
				return Assets.Environment.TILES_FINALE;
		}
	}

	public String waterTex(){
		switch (family){
			case SEWER:
				return snowfield ? Assets.Environment.WATER_SNOWFIELD : Assets.Environment.WATER_SEWERS;
			case PRISON:
				return ruinedCity ? Assets.Environment.WATER_RUINED_CITY : Assets.Environment.WATER_PRISON;
			case CAVES:
				return Assets.Environment.WATER_CAVES;
			case CITY:
				if (warWorld) return Assets.Environment.WATER_WAR;
				return flowerWar ? Assets.Environment.WATER_FLOWER : Assets.Environment.WATER_CITY;
			case HALLS:
				return Assets.Environment.WATER_HALLS;
			case FINALE:
			default:
				//与 FinaleDepthsLevel 一致：最终之地使用暗浊血褐水贴图
				return Assets.Environment.WATER_WAR;
		}
	}

	public void playMusic(){
		switch (family){
			case SEWER:
				if (snowfield){
					Music.INSTANCE.playTracks(
							new String[]{ Assets.Music.SNOWFIELD_1 }, new float[]{ 1f }, false );
				} else {
					Music.INSTANCE.playTracks(
							SewerLevel.SEWER_TRACK_LIST, SewerLevel.SEWER_TRACK_CHANCES, false );
				}
				break;
			case PRISON:
				if (ruinedCity){
					Music.INSTANCE.playTracks(
							RuinedCityLevel.RUINED_CITY_TRACK_LIST,
							RuinedCityLevel.RUINED_CITY_TRACK_CHANCES, false );
				} else {
					Music.INSTANCE.playTracks(
							PrisonLevel.PRISON_TRACK_LIST, PrisonLevel.PRISON_TRACK_CHANCES, false );
				}
				break;
			case CAVES:
				Music.INSTANCE.playTracks(
						CavesLevel.CAVES_TRACK_LIST, CavesLevel.CAVES_TRACK_CHANCES, false );
				break;
			case CITY:
				if (warWorld){
					Music.INSTANCE.playTracks(
							WarWorldLevel.WAR_TRACK_LIST, WarWorldLevel.WAR_TRACK_CHANCES, false );
				} else if (flowerWar){
					Music.INSTANCE.playTracks(
							FlowerWorldLevel.FLOWER_TRACK_LIST,
							FlowerWorldLevel.FLOWER_TRACK_CHANCES, false );
				} else {
					Music.INSTANCE.playTracks(
							CityLevel.CITY_TRACK_LIST, CityLevel.CITY_TRACK_CHANCES, false );
				}
				break;
			case HALLS:
				Music.INSTANCE.playTracks(
						HallsLevel.HALLS_TRACK_LIST, HallsLevel.HALLS_TRACK_CHANCES, false );
				break;
			case FINALE:
			default:
				Music.INSTANCE.play( Assets.Music.FINALE_AMBIENT, true );
				break;
		}
	}

	// ==================== MobSpawner 用的静态判定 ====================

	public static boolean snowfield( Level level ){
		return level instanceof PokemonOpenLevel && ((PokemonOpenLevel)level).theme().snowfield();
	}

	public static boolean ruinedCity( Level level ){
		return level instanceof PokemonOpenLevel && ((PokemonOpenLevel)level).theme().ruinedCity();
	}

	public static boolean deathCave( Level level ){
		return level instanceof PokemonOpenLevel && ((PokemonOpenLevel)level).theme().deathCave();
	}

	public static boolean flowerWar( Level level ){
		return level instanceof PokemonOpenLevel && ((PokemonOpenLevel)level).theme().flowerWar();
	}
}

/*
 * 虾哥地牢：自定义音乐资源包
 *
 * 背景：模组新增的音乐（雪原/破败城市/繁花/战火/家园/最终之地氛围）体积较大，
 * 为了缩小安装包，把这些曲目外置成一个可单独导入的资源包。
 * 未安装资源包时，Music 会把白名单内的曲目回退成对应章节的原版音乐。
 */

package com.watabou.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.watabou.noosa.Game;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

public final class MusicPack {

	private MusicPack(){}

	/** 基础必选曲目（18 首）；旧版资源包只要这 18 首齐全即可兼容。 */
	private static final String[] REQUIRED_TRACKS = new String[]{
			"snowfield_1.ogg",
			"ruined_city_theme.ogg",
			"village_ruins.ogg",
			"village_in_ashes.ogg",
			"flower_1.ogg", "flower_2.ogg", "flower_3.ogg",
			"flower_4.ogg", "flower_5.ogg", "flower_6.ogg",
			"war_1.ogg", "war_2.ogg", "war_3.ogg", "war_4.ogg", "war_5.ogg",
			"garden.ogg",
			"rain.ogg",
			"finale_ambient.ogg"
	};

	/** 扩展可选曲目（缺失时按 FALLBACK 回退，不破坏旧版 18 首资源包兼容性）。 */
	private static final String[] OPTIONAL_TRACKS = new String[]{
			"pucci_heaven.ogg",
			"hell_18.ogg"
	};

	/** 扩展可选技能音效（存放于 music_pack/sounds/）。 */
	private static final String[] OPTIONAL_SOUNDS = new String[]{
			"pucci_gravity_cast.ogg",
			"pucci_gravity_slam.ogg",
			"pucci_meteor_fall.ogg",
			"pucci_meteor_impact.ogg",
			"pucci_ascend.ogg",
			"pucci_mih_slash.ogg"
	};

	/** 未安装资源包时的回退曲目（相对 assets 的完整路径）。 */
	private static final HashMap<String, String> FALLBACK = new HashMap<>();
	static {
		FALLBACK.put( "snowfield_1.ogg",      "music/sewers_1.ogg" );
		FALLBACK.put( "ruined_city_theme.ogg","music/prison_1.ogg" );
		FALLBACK.put( "village_ruins.ogg",    "music/prison_2.ogg" );
		FALLBACK.put( "village_in_ashes.ogg", "music/prison_3.ogg" );

		//繁花/战火 16~19 层：矮人层（City）正常音乐
		FALLBACK.put( "flower_1.ogg", "music/city_1.ogg" );
		FALLBACK.put( "flower_2.ogg", "music/city_2.ogg" );
		FALLBACK.put( "flower_3.ogg", "music/city_3.ogg" );
		FALLBACK.put( "flower_4.ogg", "music/city_1.ogg" );
		FALLBACK.put( "flower_5.ogg", "music/city_2.ogg" );
		FALLBACK.put( "flower_6.ogg", "music/city_3.ogg" );

		FALLBACK.put( "war_1.ogg", "music/city_1.ogg" );
		FALLBACK.put( "war_2.ogg", "music/city_2.ogg" );
		FALLBACK.put( "war_5.ogg", "music/city_3.ogg" );
		//war_3/war_4 只在机甲 BOSS 一/二阶段使用 → 回退矮人层 BOSS
		FALLBACK.put( "war_3.ogg", "music/city_boss.ogg" );
		FALLBACK.put( "war_4.ogg", "music/city_boss_finale.ogg" );

		FALLBACK.put( "garden.ogg", "music/theme_1.ogg" );
		//雨天环境声：原版没有对应音源 → 静音（不写入映射）
		//finale_ambient：最终之地氛围 → 第五阶段（Halls）地图音乐
		FALLBACK.put( "finale_ambient.ogg", "music/halls_1.ogg" );
		//普奇二阶段「天堂制造」：未安装资源包或旧包缺少该曲时回退第五阶段 BOSS 决战音乐
		FALLBACK.put( "pucci_heaven.ogg", "music/halls_boss_finale.ogg" );
		//五阶段「地狱十八层」专属音乐：未安装资源包或旧包缺少该曲时回退第五阶段（Halls）地图音乐
		FALLBACK.put( "hell_18.ogg", "music/halls_1.ogg" );
	}

	private static final String DIR        = "music_pack/";
	private static final String MUSIC_DIR  = DIR + "music/";
	private static final String SOUNDS_DIR = DIR + "sounds/";

	private static final HashSet<String> WHITELIST = new HashSet<>();
	private static final HashSet<String> SOUND_WHITELIST = new HashSet<>();
	static {
		for (String name : REQUIRED_TRACKS){
			WHITELIST.add( name );
		}
		for (String name : OPTIONAL_TRACKS){
			WHITELIST.add( name );
		}
		for (String name : OPTIONAL_SOUNDS){
			SOUND_WHITELIST.add( name );
		}
	}

	private static Boolean installed = null;
	private static long installedBytes = 0;
	private static int installedTracks = 0;
	private static int generation = 0;
	private static boolean autoTried = false;

	/**
	 * 启动时自动迁移：覆盖安装新版本后，尽量沿用旧版本的音乐，效果等同「已添加资源包」。
	 *
	 * 查找顺序：
	 * 1. 常见位置的资源包 zip（桌面工作目录/游戏目录、安卓应用目录）；
	 * 2. 桌面端：同目录旧版 jar 内仍带有完整自定义音乐 → 直接迁移；
	 * 3. 桌面端：旧版播放缓存（旧版每播放一首都会在系统临时目录留一份）。
	 *
	 * 安卓旧 APK 在覆盖安装后会被系统删除，无法读取，因此安卓端优先依赖第 1 步。
	 */
	public static synchronized boolean tryAutoInstall(){
		if (isInstalled()){
			return true;
		}
		if (autoTried){
			return false;
		}
		autoTried = true;

		for (String packName : new String[]{ "虾哥地牢-扩展音乐包.zip", "music_pack.zip" }){
			for (FileHandle candidate : packCandidates( packName )){
				if (installFromZip( candidate ) == Result.OK){
					return true;
				}
			}
		}

		if (DeviceCompat.isDesktop()){
			if (installFromLegacyJars()){
				return true;
			}
			if (installFromLegacyCache()){
				return true;
			}
		}

		return false;
	}

	private static ArrayList<FileHandle> packCandidates( String name ){
		ArrayList<FileHandle> list = new ArrayList<>();
		HashSet<String> seen = new HashSet<>();

		addCandidate( list, seen, FileUtils.getFileHandle( name ) );
		try {
			addCandidate( list, seen, Gdx.files.local( name ) );
		} catch (Exception ignored){}
		try {
			addCandidate( list, seen, Gdx.files.external( name ) );
		} catch (Exception ignored){}

		java.io.File dir = gameDir();
		if (dir != null){
			addCandidate( list, seen, new FileHandle( new java.io.File( dir, name ) ) );
		}

		return list;
	}

	private static void addCandidate( ArrayList<FileHandle> list, HashSet<String> seen, FileHandle file ){
		try {
			if (file != null && file.exists() && file.length() > 0){
				String path = file.file().getCanonicalPath();
				if (seen.add( path )){
					list.add( file );
				}
			}
		} catch (Exception ignored){}
	}

	private static Result installFromZip( FileHandle file ){
		try {
			return install( file.readBytes() );
		} catch (Throwable t){
			Game.reportException( t );
			return Result.INVALID;
		}
	}

	/** 桌面端游戏所在目录（jar 同目录）。 */
	private static java.io.File gameDir(){
		if (!DeviceCompat.isDesktop()){
			return null;
		}
		try {
			java.io.File location = new java.io.File(
					MusicPack.class.getProtectionDomain().getCodeSource().getLocation().toURI() );
			return location.isFile() ? location.getParentFile() : location;
		} catch (Exception e){
			return null;
		}
	}

	/** 从同目录旧版 jar 中提取完整曲目（覆盖安装时旧 jar 往往仍留在目录里）。 */
	private static boolean installFromLegacyJars(){
		java.io.File dir = gameDir();
		if (dir == null){
			return false;
		}
		java.io.File[] files = dir.listFiles();
		if (files == null){
			return false;
		}

		for (java.io.File jar : files){
			if (!jar.isFile() || !jar.getName().toLowerCase().endsWith( ".jar" )){
				continue;
			}
			try {
				ZipFile zip = new ZipFile( jar );
				try {
					boolean complete = true;
					for (String name : REQUIRED_TRACKS){
						if (zip.getEntry( "music/" + name ) == null){
							complete = false;
							break;
						}
					}
					if (!complete){
						continue;
					}

					FileHandle outDir = FileUtils.getFileHandle( MUSIC_DIR );
					if (outDir.exists()){
						outDir.deleteDirectory();
					}
					outDir.mkdirs();

					for (String name : REQUIRED_TRACKS){
						ZipEntry entry = zip.getEntry( "music/" + name );
						java.io.InputStream in = zip.getInputStream( entry );
						try {
							FileUtils.getFileHandle( MUSIC_DIR + name ).write( in, false );
						} finally {
							in.close();
						}
					}

					invalidate();
					if (isInstalled()){
						return true;
					}
				} finally {
					zip.close();
				}
			} catch (Throwable ignored){}
		}
		return false;
	}

	/** 桌面端旧版播放缓存：%TEMP%/xiaoge_music_cache/music_xxx.ogg。 */
	private static boolean installFromLegacyCache(){
		java.io.File cache = new java.io.File( System.getProperty( "java.io.tmpdir" ), "xiaoge_music_cache" );
		if (!cache.isDirectory()){
			return false;
		}
		for (String name : REQUIRED_TRACKS){
			if (!new java.io.File( cache, "music_" + name ).isFile()){
				return false;
			}
		}

		try {
			FileHandle outDir = FileUtils.getFileHandle( MUSIC_DIR );
			if (outDir.exists()){
				outDir.deleteDirectory();
			}
			outDir.mkdirs();

			for (String name : REQUIRED_TRACKS){
				java.io.InputStream in = new java.io.FileInputStream( new java.io.File( cache, "music_" + name ) );
				try {
					FileUtils.getFileHandle( MUSIC_DIR + name ).write( in, false );
				} finally {
					in.close();
				}
			}

			invalidate();
			return isInstalled();
		} catch (Throwable t){
			Game.reportException( t );
			return false;
		}
	}

	/** 资源包是否完整安装（18 首基础曲目齐全且非空，支持附加扩展曲目与音效）。 */
	public static boolean isInstalled(){
		if (installed == null){
			boolean ok = true;
			long bytes = 0;
			int count = 0;
			for (String name : REQUIRED_TRACKS){
				FileHandle f = FileUtils.getFileHandle( MUSIC_DIR + name );
				if (!f.exists() || f.length() <= 0){
					ok = false;
					break;
				}
				bytes += f.length();
				count++;
			}
			if (ok){
				for (String name : OPTIONAL_TRACKS){
					FileHandle f = FileUtils.getFileHandle( MUSIC_DIR + name );
					if (f.exists() && f.length() > 0){
						bytes += f.length();
						count++;
					}
				}
				for (String name : OPTIONAL_SOUNDS){
					FileHandle f = FileUtils.getFileHandle( SOUNDS_DIR + name );
					if (f.exists() && f.length() > 0){
						bytes += f.length();
						count++;
					}
				}
			}
			installed = ok;
			installedBytes = ok ? bytes : 0;
			installedTracks = ok ? count : 0;
		}
		return installed;
	}

	/** 已安装时资源包占用的字节数；未安装返回 0。 */
	public static long installedBytes(){
		isInstalled();
		return installedBytes;
	}

	public static int trackCount(){
		if (isInstalled() && installedTracks > 0){
			return installedTracks;
		}
		return REQUIRED_TRACKS.length;
	}

	public static synchronized int generation(){
		return generation;
	}

	/** 资源包内对应曲目的真实文件；未安装、不在白名单或文件缺失时返回 null。 */
	public static FileHandle resolve( String asset ){
		if (asset == null || !isInstalled()){
			return null;
		}
		String name = trackName( asset );
		if (name == null){
			return null;
		}
		FileHandle file = FileUtils.getFileHandle( MUSIC_DIR + name );
		if (file.exists() && file.length() > 0){
			return file;
		}
		return null;
	}

	/** 资源包内对应扩展音效的真实文件；未安装、不在白名单或文件缺失时返回 null。 */
	public static FileHandle resolveSound( String asset ){
		if (asset == null || !isInstalled()){
			return null;
		}
		String name = soundName( asset );
		if (name == null){
			return null;
		}
		FileHandle file = FileUtils.getFileHandle( SOUNDS_DIR + name );
		if (file.exists() && file.length() > 0){
			return file;
		}
		return null;
	}

	/** 未安装资源包时该曲目应回退到的原版路径；无对应原版曲目返回 null。 */
	public static String fallback( String asset ){
		if (asset == null){
			return null;
		}
		String name = trackName( asset );
		return name == null ? null : FALLBACK.get( name );
	}

	public enum Result {
		OK,        //安装成功
		INVALID,   //不是合法资源包（格式错误/含白名单外文件）
		INCOMPLETE //缺少基础 18 首必需曲目，不安装半包
	}

	/**
	 * 从 zip 字节安装资源包。至少需 18 首基础曲目齐全才会落盘；附加扩展曲目与技能音效按白名单同步提取。
	 * 失败时不会破坏已有资源包。
	 */
	public static synchronized Result install( byte[] zip ){
		if (zip == null || zip.length == 0){
			return Result.INVALID;
		}

		HashSet<String> foundMusic = new HashSet<>();
		HashSet<String> foundSounds = new HashSet<>();
		try {
			ZipInputStream in = new ZipInputStream( new ByteArrayInputStream(zip) );
			try {
				ZipEntry entry;
				while ((entry = in.getNextEntry()) != null){
					if (entry.isDirectory()){
						continue;
					}
					String musicName = musicEntryName( entry.getName() );
					if (musicName != null){
						foundMusic.add( musicName );
						continue;
					}
					String soundName = soundEntryName( entry.getName() );
					if (soundName != null){
						foundSounds.add( soundName );
					}
				}
			} finally {
				in.close();
			}
		} catch (Exception e){
			Game.reportException( e );
			return Result.INVALID;
		}

		if (foundMusic.isEmpty() && foundSounds.isEmpty()){
			return Result.INVALID;
		}
		for (String required : REQUIRED_TRACKS){
			if (!foundMusic.contains( required )){
				return Result.INCOMPLETE;
			}
		}

		//先清空旧包再解压；中途失败时 isInstalled() 会因缺文件自动回到未安装状态
		FileHandle musicDir = FileUtils.getFileHandle( MUSIC_DIR );
		FileHandle soundsDir = FileUtils.getFileHandle( SOUNDS_DIR );
		try {
			if (musicDir.exists()){
				musicDir.deleteDirectory();
			}
			if (soundsDir.exists()){
				soundsDir.deleteDirectory();
			}
			musicDir.mkdirs();
			if (!foundSounds.isEmpty()){
				soundsDir.mkdirs();
			}

			ZipInputStream in = new ZipInputStream( new ByteArrayInputStream(zip) );
			try {
				ZipEntry entry;
				while ((entry = in.getNextEntry()) != null){
					if (entry.isDirectory()){
						continue;
					}
					String musicName = musicEntryName( entry.getName() );
					FileHandle out = null;
					if (musicName != null){
						out = FileUtils.getFileHandle( MUSIC_DIR + musicName );
					} else {
						String soundName = soundEntryName( entry.getName() );
						if (soundName != null){
							out = FileUtils.getFileHandle( SOUNDS_DIR + soundName );
						}
					}
					if (out == null){
						continue;
					}
					FileHandle parent = out.parent();
					if (parent != null){
						parent.mkdirs();
					}
					//不能用 FileHandle.write(InputStream)：libGDX 会在复制完成后关闭输入流，
					//导致 ZipInputStream 在下一首曲目 getNextEntry() 时抛 "Stream closed"。
					java.io.OutputStream os = out.write( false );
					try {
						byte[] buffer = new byte[8192];
						int read;
						while ((read = in.read( buffer )) > 0){
							os.write( buffer, 0, read );
						}
					} finally {
						os.close();
					}
				}
			} finally {
				in.close();
			}
		} catch (Exception e){
			Game.reportException( e );
			try {
				if (musicDir.exists()){
					musicDir.deleteDirectory();
				}
				if (soundsDir.exists()){
					soundsDir.deleteDirectory();
				}
			} catch (Exception ignored){}
			invalidate();
			return Result.INVALID;
		}

		invalidate();
		return isInstalled() ? Result.OK : Result.INVALID;
	}

	public static synchronized void invalidate(){
		installed = null;
		installedBytes = 0;
		installedTracks = 0;
		generation++;
	}

	private static String trackName( String asset ){
		if (!asset.startsWith( "music/" )){
			return null;
		}
		String name = asset.substring( "music/".length() );
		return WHITELIST.contains( name ) ? name : null;
	}

	private static String soundName( String asset ){
		if (!asset.startsWith( "sounds/" )){
			return null;
		}
		String name = asset.substring( "sounds/".length() );
		return SOUND_WHITELIST.contains( name ) ? name : null;
	}

	private static String cleanEntryName( String entry, String folderPrefix ){
		if (entry == null){
			return null;
		}
		String n = entry.replace( '\\', '/' );
		if (n.contains( "__MACOSX/" ) || n.startsWith( "." ) || n.contains( "/." )){
			return null;
		}
		String name;
		int idx = n.lastIndexOf( folderPrefix );
		if (idx >= 0){
			name = n.substring( idx + folderPrefix.length() );
		} else {
			int slash = n.lastIndexOf( '/' );
			name = slash >= 0 ? n.substring( slash + 1 ) : n;
		}
		if (name.indexOf( '/' ) >= 0 || name.indexOf( ".." ) >= 0){
			return null;
		}
		return name.toLowerCase( java.util.Locale.ROOT );
	}

	/** zip 条目 → 音乐文件名；只接受音乐白名单曲目。 */
	private static String musicEntryName( String entry ){
		String name = cleanEntryName( entry, "music/" );
		return name != null && WHITELIST.contains( name ) ? name : null;
	}

	/** zip 条目 → 扩展音效文件名；只接受音效白名单条目。 */
	private static String soundEntryName( String entry ){
		String name = cleanEntryName( entry, "sounds/" );
		return name != null && SOUND_WHITELIST.contains( name ) ? name : null;
	}
}

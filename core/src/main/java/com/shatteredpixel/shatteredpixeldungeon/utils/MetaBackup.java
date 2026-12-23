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

package com.shatteredpixel.shatteredpixeldungeon.utils;

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeDropMark;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.FileUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 局外数据导出/导入。
 * <p>
 * 导出 = 把 meta.dat（营地/护符/花园）/ badges.dat（成就与职业解锁）/ journal.dat（图鉴）
 * 与排行榜、主存档槽打成一个 zip。家园仅本机保存；旧包导入走相同过滤。
 * <p>
 * 导入 = 解包后交给各归属类做 {@code mergeGlobal}，一律"取并集合并"，
 * 不覆盖本机已有进度。合并语义由各归属类定义（见 MetaProgress / Badges / Journal）。
 * <p>
 * 导入不校验版本号：按需求"目前不卡版本号，直到后续更新局外培养系统再说"，
 * manifest 里的版本信息先只写不读，将来要加校验时不用改包格式。
 */
public final class MetaBackup {

	/** zip 内清单条目名 */
	public static final String MANIFEST = "manifest";

	/** 导出文件名后缀。用 zip 是为了玩家能自己解开看，跨设备传也最省事。 */
	public static final String ZIP_EXT = ".zip";

	/** 参与导出/导入的局外数据文件（顺序即 UI 展示顺序） */
	private static final String[] DATA_FILES = {
			MetaProgress.META_FILE,
			Badges.BADGES_FILE,
			Journal.JOURNAL_FILE,
			Rankings.RANKINGS_FILE,
	};

	/** 局内存档：zip 内统一放在 games/ 下，后接存档槽目录名（game1、game2…）。 */
	private static final String GAME_PREFIX = "games/";

	/** 导入包上限：正常备份只有几百 KB，超量基本是选错文件，直接拒绝，别把内存撑爆。 */
	private static final long MAX_UNZIP_BYTES = 64L * 1024 * 1024;
	private static final int MAX_UNZIP_ENTRIES = 4096;

	private MetaBackup(){}

	/** 建议的导出文件名，带本地时间戳 */
	public static String suggestedFileName(){
		Calendar c = Calendar.getInstance(TimeZone.getDefault());
		return String.format( Locale.ROOT, "dilao_meta_%04d%02d%02d_%02d%02d%s",
				c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
				c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), ZIP_EXT );
	}

	/**
	 * 打包当前局外数据。
	 * <p>
	 * 会先把三个类的内存态落盘（脏则写），保证导出的是玩家看到的最新进度，
	 * 而不是上一次落盘的旧快照。
	 */
	public static byte[] exportData() throws IOException {
		// Badge rechecks can award meta unlocks. Flush them before taking the snapshot.
		MetaProgress.loadGlobal();
		Badges.saveGlobal();
		MetaProgress.saveGlobal();
		if (MetaProgress.hasPendingSave()) throw new IOException("meta progress not saved");
		Journal.saveGlobal();

		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		ZipOutputStream zos = new ZipOutputStream( bos );
		try {
			for (String name : DATA_FILES){
				FileHandle file = FileUtils.getFileHandle( name );
				if (file == null || !file.exists() || file.isDirectory() || file.length() == 0){
					//本机还没产生过这个文件（例如从没进过图鉴）→ 跳过，导入端按缺失处理
					continue;
				}
				zos.putNextEntry( new ZipEntry( name ) );
				zos.write( portableBytes(name, file.readBytes()) );
				zos.closeEntry();
			}

			putGameSaves( zos );

			zos.putNextEntry( new ZipEntry( MANIFEST ) );
			zos.write( manifestText().getBytes( StandardCharsets.UTF_8 ) );
			zos.closeEntry();
		} finally {
			zos.close();
		}
		return bos.toByteArray();
	}

	/**
	 * 解包并合并。
	 * <p>
	 * 单个文件损坏只跳过该文件，不拖垮其它文件；所有文件都不可用时抛 IOException。
	 *
	 * @return 实际参与合并的文件名（给 UI 展示）
	 */
	public static ImportResult importData( byte[] zip ) throws IOException {
		Map<String, byte[]> entries = unzip( zip );

		ImportResult result = new ImportResult();

		Bundle meta = readBundle( entries, MetaProgress.META_FILE );
		if (meta != null){
			MetaProgress.mergeGlobal( meta );
			result.merged.add( MetaProgress.META_FILE );
		}

		Bundle badges = readBundle( entries, Badges.BADGES_FILE );
		if (badges != null){
			Badges.mergeGlobal( badges );
			result.merged.add( Badges.BADGES_FILE );
		}

		Bundle journal = readBundle( entries, Journal.JOURNAL_FILE );
		if (journal != null){
			Journal.mergeGlobal( journal );
			result.merged.add( Journal.JOURNAL_FILE );
		}

		Bundle rankings = readBundle( entries, Rankings.RANKINGS_FILE );
		if (rankings != null){
			Rankings.INSTANCE.mergeGlobal( rankings );
			result.merged.add( Rankings.RANKINGS_FILE );
		}

		importGames( entries, result );

		if (result.merged.isEmpty() && result.skippedSlots.isEmpty()){
			throw new IOException( "no recognizable meta data in the archive" );
		}

		//合并只置脏不落盘，这里统一写回；非 force 写入，没变化就不写
		Badges.saveGlobal();
		MetaProgress.saveGlobal();
		if (MetaProgress.hasPendingSave()) throw new IOException("meta progress not saved");
		Journal.saveGlobal();
		//排行榜没有脏标记，只有真的合并过才写回，避免无谓重写
		if (rankings != null){
			Rankings.INSTANCE.save();
		}

		return result;
	}

	/** Never fall back to copying raw bytes: legacy saves mix the home into other data. */
	private static Bundle portableBundle( String name, byte[] data ) throws IOException {
		Bundle copy = Bundle.read( new ByteArrayInputStream( data ) );
		if (MetaProgress.META_FILE.equals(name)) MetaProgress.filterPortableMeta(copy);
		if (isGameFile(name)){
			String root = "game.dat".equals(name) ? "hero" : "level";
			if (copy.getBundle(root).isNull()) throw new IOException("missing " + root);
		}
		// Run snapshots, per-monster resource tags, and nested ranking records are
		// independent of garden_data. Keep actual dungeon inventory, not home settings.
		copy.removeFromTree( key -> key.startsWith("home_") || key.startsWith("bot_raid_")
				|| key.equals("raid_attack_log") || key.equals("snapshot_prod_limit_pending"),
				HomeDropMark.class );
		return copy;
	}

	private static byte[] portableBytes( String name, byte[] data ) throws IOException {
		Bundle copy = portableBundle(name, data);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		if (!Bundle.write(copy, out)) throw new IOException("cannot encode " + name);
		return out.toByteArray();
	}

	private static boolean isGameFile( String name ){
		return "game.dat".equals(name) || name.matches("depth-?[0-9]+(-branch-?[0-9]+)?\\.dat");
	}

	/** 导入结果：merged = 参与合并的条目（含 meta 文件与槽名），imported/skippedSlots = 存档槽明细。 */
	public static final class ImportResult {
		public final ArrayList<String> merged = new ArrayList<>();
		/** 实际写入的存档槽（gameN） */
		public final ArrayList<String> importedSlots = new ArrayList<>();
		/** 本机已有存档、被整槽跳过的槽（gameN） */
		public final ArrayList<String> skippedSlots = new ArrayList<>();
		/** 包里有、但写不进去的槽条目（槽号超出本机范围 / 缺 game.dat / 名字不规范），要报出来，别静默丢 */
		public final ArrayList<String> ignoredSlots = new ArrayList<>();
	}

	/**
	 * 打包全部主存档槽（game1..gameN）里的局内存档。
	 * <p>
	 * 只扫 1..MAX_SLOTS，独立模式的存档不进主进度包。
	 * 槽目录里就是 game.dat + 各层 depth*.dat，整套一起走，保证导入后能接着打。
	 */
	private static void putGameSaves( ZipOutputStream zos ) throws IOException {
		for (int slot = 1; slot <= GamesInProgress.MAX_SLOTS; slot++){
			if (!GamesInProgress.gameExists( slot )){
				continue;
			}
			String folder = GamesInProgress.gameFolder( slot );
			FileHandle dir = FileUtils.getFileHandle( folder );
			for (FileHandle file : dir.list()){
				if (file.isDirectory() || file.length() == 0 || !isGameFile(file.name())){
					continue;
				}
				zos.putNextEntry( new ZipEntry( GAME_PREFIX + folder + "/" + file.name() ) );
				zos.write( portableBytes(file.name(), file.readBytes()) );
				zos.closeEntry();
			}
		}
	}

	/**
	 * 还原局内存档：只填本机空槽。
	 * <p>
	 * 本机该槽已有 game.dat 就整槽跳过，绝不顶掉本机正在打的局；空槽才写入。
	 * 条目名来自外部文件，这里只接受 games/gameN/文件名，槽名和文件名都校验，坏包写不到存档目录外。
	 */
	private static void importGames( Map<String, byte[]> entries, ImportResult result ){
		Map<String, Map<String, byte[]>> slots = new LinkedHashMap<>();
		for (Map.Entry<String, byte[]> entry : entries.entrySet()){
			String name = entry.getKey();
			if (!name.startsWith( GAME_PREFIX )){
				continue;
			}
			String rest = name.substring( GAME_PREFIX.length() );
			int slash = rest.indexOf( '/' );
			if (slash <= 0 || slash == rest.length() - 1){
				continue;
			}
			String slotDir = rest.substring( 0, slash );
			String fileName = rest.substring( slash + 1 );

			// Skip unrecognized sidecars, not the whole slot that contains them.
			if (!isGameFile(fileName)) continue;
			if (!slotDir.startsWith( "game" )){
				result.ignoredSlots.add( slotDir );
				continue;
			}
			int slot;
			try {
				slot = Integer.parseInt( slotDir.substring( 4 ) );
			} catch (NumberFormatException e){
				result.ignoredSlots.add( slotDir );
				continue;
			}
			if (slot < 1 || slot > GamesInProgress.MAX_SLOTS
					|| !slotDir.equals( GamesInProgress.gameFolder( slot ) )){
				result.ignoredSlots.add( slotDir );
				continue;
			}

			Map<String, byte[]> files = slots.get( slotDir );
			if (files == null){
				files = new LinkedHashMap<>();
				slots.put( slotDir, files );
			}
			files.put( fileName, entry.getValue() );
		}

		for (Map.Entry<String, Map<String, byte[]>> slotEntry : slots.entrySet()){
			String slotDir = slotEntry.getKey();
			int slot = Integer.parseInt( slotDir.substring( 4 ) );
			//没有 game.dat 的半截槽一律不写，免得往存档目录里留一堆没用的层文件
			if (!slotEntry.getValue().containsKey( "game.dat" )){
				result.ignoredSlots.add( slotDir );
				continue;
			}
			//本机已有存档：按需求整槽跳过，但要让 UI 报出来，否则玩家以为导入没生效
			if (GamesInProgress.gameExists( slot )){
				result.skippedSlots.add( slotDir );
				continue;
			}
			try {
				// Validate and filter the whole slot before writing even the first depth.
				for (Map.Entry<String, byte[]> part : slotEntry.getValue().entrySet()){
					part.setValue( portableBytes(part.getKey(), part.getValue()) );
				}
				FileHandle dir = FileUtils.getFileHandle( GamesInProgress.gameFolder( slot ) );
				dir.mkdirs();
				//game.dat 最后写：中途失败时槽里没有 game.dat，标题页只会当空槽，不会显示一个打不开的档
				for (Map.Entry<String, byte[]> file : slotEntry.getValue().entrySet()){
					if (file.getKey().equals( "game.dat" )) continue;
					dir.child( file.getKey() ).writeBytes( file.getValue(), false );
				}
				dir.child( "game.dat" ).writeBytes( slotEntry.getValue().get( "game.dat" ), false );
				//刚写进去的槽要让标题页重新读盘，否则可能还命中"空槽"的旧缓存
				GamesInProgress.setUnknown( slot );
				result.importedSlots.add( slotDir );
				result.merged.add( slotDir );
			} catch (Exception e){
				//单个槽损坏或写失败只丢这一槽，不影响其它数据
				result.ignoredSlots.add( slotDir );
				ShatteredPixelDungeon.reportException( e );
			}
		}
	}

	/** 读 zip 内的字节条目；损坏/不是 zip 时抛 IOException */
	private static Map<String, byte[]> unzip( byte[] zip ) throws IOException {
		Map<String, byte[]> result = new LinkedHashMap<>();
		ZipInputStream zis = new ZipInputStream( new ByteArrayInputStream( zip ) );
		long total = 0;
		try {
			ZipEntry entry;
			while ((entry = zis.getNextEntry()) != null){
				if (entry.isDirectory()){
					continue;
				}
				if (result.size() >= MAX_UNZIP_ENTRIES){
					throw new IOException( "archive has too many entries" );
				}
				ByteArrayOutputStream bos = new ByteArrayOutputStream();
				byte[] buf = new byte[4096];
				int n;
				while ((n = zis.read( buf )) > 0){
					total += n;
					//解压后总量上限：防压缩炸弹，超了立刻停，别等 OOM
					if (total > MAX_UNZIP_BYTES){
						throw new IOException( "archive is too large" );
					}
					bos.write( buf, 0, n );
				}
				result.put( entry.getName(), bos.toByteArray() );
			}
		} catch (Exception e){
			throw new IOException( "not a valid archive", e );
		} finally {
			zis.close();
		}

		if (result.isEmpty()){
			throw new IOException( "archive is empty" );
		}
		return result;
	}

	/** 解析单个 .dat 条目为 Bundle；缺失或损坏返回 null（调用方跳过该文件） */
	private static Bundle readBundle( Map<String, byte[]> entries, String name ){
		byte[] data = entries.get(name);
		if (data == null || data.length == 0){
			return null;
		}
		try {
			return portableBundle( name, data );
		} catch (IOException e){
			ShatteredPixelDungeon.reportException( e );
			return null;
		}
	}

	private static String manifestText(){
		return "app=" + Game.version + "\n"
				+ "code=" + Game.versionCode + "\n"
				+ "home=excluded\n"
				+ "exported=" + System.currentTimeMillis() + "\n";
	}
}

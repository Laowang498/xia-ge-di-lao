package com.watabou.utils;

import com.badlogic.gdx.files.FileHandle;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Optional high-resolution hero splashes, animations, sprites and skin sounds. */
public final class PosterPack {

	private static final String DIR = "poster_pack/";
	private static final String POSTER_DIR = DIR + "posters/";
	private static final String[] SKINS = { "phoebe", "deepseek_maid" };
	private static final int FRAME_COUNT = 20;
	private static final String HUNTRESS_SKIN = "huntress_legend";
	// 静态可选条目，不计入必需的动图组，也不改变两个版本女猎手的完整性判断。
	private enum OptionalPoster {
		JIANXIAN("jianxian_legend.jpg", 847602, 0xbe64ada9L),
		VESPER("mage_vesper.jpg", 806604, 0x1fca6273L),
		VESPER_PORTRAIT("mage_vesper_portrait.jpg", 938139, 0x56a60acdL);

		final String entry;
		final int bytes;
		final long crc;
		OptionalPoster(String name, int bytes, long crc) {
			this.entry = "posters/" + name;
			this.bytes = bytes;
			this.crc = crc;
		}

		static OptionalPoster find(String entry) {
			for (OptionalPoster p : values()) if (p.entry.equals(entry)) return p;
			return null;
		}
	}

	private static final int HUNTRESS_ORIGINAL_FRAMES = 102;
	private static final int HUNTRESS_REPLACEMENT_FRAMES = 121;
	private static final HashSet<String> REQUIRED_FILES = new HashSet<>();
	private static final HashSet<String> HUNTRESS_FILES = new HashSet<>();
	private static final HashSet<String> HUNTRESS_EXTENDED_FILES = new HashSet<>();
	private static Boolean installed;
	private static long installedBytes;
	private static boolean autoTried;

	static {
		for (String skin : SKINS) {
			REQUIRED_FILES.add("posters/" + skin + ".jpg");
			REQUIRED_FILES.add("posters/" + skin + "_anim.gif");
			for (int i = 0; i < FRAME_COUNT; i++) {
				REQUIRED_FILES.add("posters/" + frameName(skin, i));
			}
		}
		HUNTRESS_FILES.add("posters/" + HUNTRESS_SKIN + ".jpg");
		for (int i = 0; i < HUNTRESS_REPLACEMENT_FRAMES; i++) {
			HashSet<String> files = i < HUNTRESS_ORIGINAL_FRAMES ? HUNTRESS_FILES : HUNTRESS_EXTENDED_FILES;
			files.add("posters/" + frameName(HUNTRESS_SKIN, i));
		}
	}

	private PosterPack() {
	}

	/** Migrates a pack placed beside the game or in the normal local file area. */
	public static synchronized boolean tryAutoInstall() {
		if (isInstalled()) return true;
		if (autoTried) return false;
		autoTried = true;
		for (String name : new String[]{"虾哥地牢-高清海报包.zip", "poster_pack.zip"}) {
			for (FileHandle candidate : candidates(name)) {
				try {
					if (install(candidate.readBytes(), false) == Result.OK) return true;
				} catch (Throwable ignored) {
				}
			}
		}
		return false;
	}

	private static ArrayList<FileHandle> candidates(String name) {
		ArrayList<FileHandle> result = new ArrayList<>();
		HashSet<String> seen = new HashSet<>();
		addCandidate(result, seen, FileUtils.getFileHandle(name));
		try { addCandidate(result, seen, com.badlogic.gdx.Gdx.files.local(name)); } catch (Exception ignored) { }
		try { addCandidate(result, seen, com.badlogic.gdx.Gdx.files.external(name)); } catch (Exception ignored) { }
		return result;
	}

	private static void addCandidate(ArrayList<FileHandle> result, HashSet<String> seen, FileHandle file) {
		try {
			if (file != null && file.exists() && file.length() > 0 && seen.add(file.file().getCanonicalPath())) {
				result.add(file);
			}
		} catch (Exception ignored) {
		}
	}

	public static boolean isInstalled() {
		if (installed == null) {
			boolean ok = true;
			long bytes = 0;
			for (String name : REQUIRED_FILES) {
				FileHandle file = FileUtils.getFileHandle(DIR + name);
				if (!file.exists() || file.length() <= 0) {
					ok = false;
					break;
				}
				bytes += file.length();
			}
			if (ok) {
				for (OptionalPoster p : OptionalPoster.values()) {
					bytes += FileUtils.getFileHandle(DIR + p.entry).length();
				}
				for (String name : HUNTRESS_FILES) {
					bytes += FileUtils.getFileHandle(DIR + name).length();
				}
				for (String name : HUNTRESS_EXTENDED_FILES) {
					bytes += FileUtils.getFileHandle(DIR + name).length();
				}
			}
			installed = ok;
			installedBytes = ok ? bytes + LegendSoundPack.installedBytes() + HdSprites.installedBytes() : 0;
		}
		return installed;
	}

	public static long installedBytes() {
		isInstalled();
		return installedBytes;
	}

	public static int frameCount() {
		return FRAME_COUNT;
	}

	/** Returns an imported high-resolution poster for a logical internal asset. */
	public static FileHandle resolve(String asset) {
		if (asset == null || !isInstalled()) return null;
		String name;
		if (asset.endsWith("phoebe.jpg")) name = "phoebe.jpg";
		else if (asset.endsWith("deepseek_maid.jpg")) name = "deepseek_maid.jpg";
		else if (asset.endsWith(HUNTRESS_SKIN + ".jpg")) name = HUNTRESS_SKIN + ".jpg";
		else {
			OptionalPoster poster = OptionalPoster.find("posters/" + asset.substring(asset.lastIndexOf('/') + 1));
			if (poster == null) return null;
			FileHandle optional = FileUtils.getFileHandle(DIR + poster.entry);
			if (!optional.exists() || optional.length() != poster.bytes) return null;
			try (InputStream in = optional.read()) {
				return validOptional(in, poster) ? optional : null;
			} catch (IOException | RuntimeException damaged) {
				return null;
			}
		}
		FileHandle file = FileUtils.getFileHandle(POSTER_DIR + name);
		return file.exists() && file.length() > 0 ? file : null;
	}

	// Verify the reviewed static file before handing it to the native image decoder.
	private static boolean validOptional(InputStream in, OptionalPoster poster) throws IOException {
		CRC32 crc = new CRC32();
		byte[] buf = new byte[8192];
		int total = 0, n;
		while ((n = in.read(buf)) > 0) {
			total += n;
			if (total > poster.bytes) return false;
			crc.update(buf, 0, n);
		}
		return total == poster.bytes && crc.getValue() == poster.crc;
	}

	/** Returns imported animation frames. The GIF is shipped for pack preview and sharing. */
	public static ArrayList<FileHandle> resolveAnimation(String skinId) {
		ArrayList<FileHandle> frames = new ArrayList<>();
		boolean huntress = HUNTRESS_SKIN.equals(skinId);
		if (!isInstalled() || !(huntress || "phoebe".equals(skinId) || "deepseek_maid".equals(skinId))) return frames;
		int frameCount = FRAME_COUNT;
		if (huntress) {
			FileHandle lastExtendedFrame = FileUtils.getFileHandle(POSTER_DIR + frameName(skinId, HUNTRESS_REPLACEMENT_FRAMES - 1));
			frameCount = lastExtendedFrame.exists() ? HUNTRESS_REPLACEMENT_FRAMES : HUNTRESS_ORIGINAL_FRAMES;
		}
		for (int i = 0; i < frameCount; i++) {
			FileHandle file = FileUtils.getFileHandle(POSTER_DIR + frameName(skinId, i));
			if (!file.exists() || file.length() <= 0) return new ArrayList<>();
			frames.add(file);
		}
		if (huntress) {
			//The exact static HD image is the last frame of the video.
			FileHandle poster = resolve(HUNTRESS_SKIN + ".jpg");
			if (poster == null) return new ArrayList<>();
			frames.add(poster);
		}
		return frames;
	}

	/** The legacy Huntress clip was sampled at 20 FPS. The replacement uses its native 24 FPS. */
	public static int huntressFrameRate(int videoFrameCount) {
		return videoFrameCount == HUNTRESS_REPLACEMENT_FRAMES ? 24 : 20;
	}

	private static String frameName(String skinId, int index) {
		return String.format(Locale.ROOT, "%s_anim_%02d.jpg", skinId, index);
	}

	public enum Result { OK, INVALID, INCOMPLETE }

	public static synchronized Result install(byte[] zip) {
		return install(zip, true);
	}

	private static Result install(byte[] zip, boolean explicitImport) {
		HashSet<String> sounds = new HashSet<>();
		if (zip == null || zip.length == 0) return Result.INVALID;
		HashSet<String> found = new HashSet<>();
		HashSet<String> optionalSeen = new HashSet<>(), included = new HashSet<>();
		try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
			ZipEntry entry;
			while ((entry = in.getNextEntry()) != null) {
				if (entry.isDirectory()) continue;
				String raw = entry.getName();
				if (raw.startsWith(HdSprites.PREFIX)) {
					if (!optionalSeen.add(raw)) return Result.INVALID;
					if (HdSprites.verify(raw, in)) included.add(raw);
					continue;
				}
				if (raw.startsWith(LegendSoundPack.PREFIX)) {
					if (explicitImport && (!sounds.add(raw) || !LegendSoundPack.verify(raw, in))) return Result.INVALID;
					continue;
				}
				String name = posterEntryName(raw);
				if (name == null) continue; //README/Thumbs.db/__MACOSX 等非海报条目直接忽略
				OptionalPoster poster = OptionalPoster.find(name);
				if (poster != null) {
					if (!optionalSeen.add(name)) return Result.INVALID;
					if (validOptional(in, poster)) included.add(name);
					continue;
				}
				if (in.read() < 0) return Result.INCOMPLETE;
				found.add(name);
			}
		} catch (Exception e) {
			return Result.INVALID;
		}
		if (found.isEmpty()) return Result.INVALID;
		if (!sounds.isEmpty() && sounds.size() != LegendSoundPack.count()) return Result.INCOMPLETE;
		//The Huntress set is optional, and either complete version of it can be imported.
		int extra = found.size() - REQUIRED_FILES.size();
		boolean originalHuntress = extra == HUNTRESS_FILES.size() && found.containsAll(HUNTRESS_FILES);
		boolean replacementHuntress = extra == HUNTRESS_FILES.size() + HUNTRESS_EXTENDED_FILES.size()
				&& found.containsAll(HUNTRESS_FILES) && found.containsAll(HUNTRESS_EXTENDED_FILES);
		if (!found.containsAll(REQUIRED_FILES) || (extra != 0 && !originalHuntress && !replacementHuntress)) {
			return Result.INCOMPLETE;
		}

		FileHandle dir = FileUtils.getFileHandle(DIR);
		FileHandle staged = dir.sibling("poster_pack_incoming");
		FileHandle backup = dir.sibling("poster_pack_previous");
		try {
			if (backup.exists()) {
				if (dir.exists()) {
					backup.deleteDirectory();
				} else if (!backup.file().renameTo(dir.file())) {
					return Result.INVALID;
				}
			}
			if (staged.exists()) staged.deleteDirectory();
			staged.mkdirs();
			try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
				byte[] buffer = new byte[8192];
				ZipEntry entry;
				while ((entry = in.getNextEntry()) != null) {
					if (entry.isDirectory()) continue;
					String raw = entry.getName();
					String name;
					if (raw.startsWith(HdSprites.PREFIX)) {
						if (!included.contains(raw)) continue;
						name = raw;
					} else if (raw.startsWith(LegendSoundPack.PREFIX)) {
						if (!sounds.contains(raw)) continue;
						name = raw;
					} else {
						name = posterEntryName(raw);
					}
					if (name == null || (OptionalPoster.find(name) != null && !included.contains(name))) continue;
					FileHandle out = staged.child(name);
					out.parent().mkdirs();
					//不能用 FileHandle.write(InputStream)：libGDX 复制完会关闭输入流，
					//导致 ZipInputStream 处理下一个条目时抛 "Stream closed"。
					try (OutputStream os = out.write(false)) {
						int read;
						while ((read = in.read(buffer)) > 0) {
							os.write(buffer, 0, read);
						}
					}
				}
			}
			if (dir.exists() && !dir.file().renameTo(backup.file())) throw new IOException("Cannot back up poster pack");
			if (!staged.file().renameTo(dir.file())) {
				backup.file().renameTo(dir.file());
				throw new IOException("Cannot activate poster pack");
			}
			if (backup.exists()) backup.deleteDirectory();
		} catch (Exception e) {
			invalidate();
			return Result.INVALID;
		} finally {
			if (staged.exists()) staged.deleteDirectory();
		}
		invalidate();
		return isInstalled() ? Result.OK : Result.INVALID;
	}

	/** zip 条目 → 白名单里的标准名；支持 posters/ 前缀，也兼容直接压缩 posters 目录内容。 */
	private static String posterEntryName(String entry) {
		if (entry == null) return null;
		String normalized = entry.replace('\\', '/');
		//macOS 打包会附带 __MACOSX/._xxx 元数据条目，不是海报资源，忽略而不是判为非法包
		if (normalized.contains("__MACOSX/") || normalized.startsWith(".") || normalized.contains("/.")) return null;
		if (normalized.contains("../")) return null;
		String candidate;
		int index = normalized.lastIndexOf("posters/");
		if (index >= 0) {
			candidate = normalized.substring(index);
		} else {
			int slash = normalized.lastIndexOf('/');
			candidate = "posters/" + (slash >= 0 ? normalized.substring(slash + 1) : normalized);
		}
		candidate = candidate.toLowerCase(Locale.ROOT);
		return OptionalPoster.find(candidate) != null || REQUIRED_FILES.contains(candidate)
				|| HUNTRESS_FILES.contains(candidate) || HUNTRESS_EXTENDED_FILES.contains(candidate)
				? candidate : null;
	}

	private static void invalidate() {
		LegendSoundPack.release();
		installed = null;
		installedBytes = 0;
	}
}

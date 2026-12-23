package com.watabou.utils;

import com.badlogic.gdx.files.FileHandle;
import com.watabou.noosa.audio.Sample;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;

/** Optional C sound bank. Names, byte limits and digests are all compiled in. */
public final class LegendSoundPack {
	static final String PREFIX = "legend_c/";
	private static final String ROOT = "poster_pack/";
	private static final String CREDITS = PREFIX + "credits.txt";
	private static final HashMap<String, LegendSoundPack> files = new HashMap<>();
	private static final HashMap<String, Long> loaded = new HashMap<>();
	private static long revision;

	static { LegendSoundIndex.fill(); }

	private final int size;
	private final byte[] digest = new byte[32];

	private LegendSoundPack(int size, String hex) {
		this.size = size;
		for (int i = 0; i < digest.length; i++)
			digest[i] = (byte) Integer.parseInt(hex.substring(2*i, 2*i+2), 16);
	}

	static void register(String name, int size, String digest) {
		files.put(PREFIX + name, new LegendSoundPack(size, digest));
	}

	static int count() { return files.size(); }

	static long installedBytes() {
		long size = 0;
		for (String key : files.keySet()) size += FileUtils.getFileHandle(ROOT + key).length();
		return size;
	}

	static boolean verify(String key, InputStream in) throws IOException {
		LegendSoundPack expected = files.get(key);
		if (expected == null) return false;
		try {
			MessageDigest hash = MessageDigest.getInstance("SHA-256");
			byte[] buf = new byte[8192];
			int n, size = 0;
			while ((n = in.read(buf)) > 0) {
				if ((size += n) > expected.size) return false;
				hash.update(buf, 0, n);
			}
			return size == expected.size && MessageDigest.isEqual(hash.digest(), expected.digest);
		} catch (NoSuchAlgorithmException e) {
			return false;
		}
	}

	private static boolean checked(String key, FileHandle file) throws IOException {
		if (file.length() != files.get(key).size) return false;
		try (InputStream in = file.read()) { return verify(key, in); }
	}

	/** Render-thread warmup, just the selected skin. Never decode an unverified file. */
	public static synchronized void prepare(char group) {
		release();
		if (group == 0 || !PosterPack.isInstalled()) return;
		try {
			if (!checked(CREDITS, FileUtils.getFileHandle(ROOT + CREDITS))) return;
			for (String key : files.keySet()) {
				if (!key.startsWith(PREFIX + group)) continue;
				FileHandle file = FileUtils.getFileHandle(ROOT + key);
				if (checked(key, file) && Sample.INSTANCE.loadOptional(key, file))
					loaded.put(key, file.lastModified());
			}
		} catch (IOException | RuntimeException unavailable) {
			release();
		}
	}

	public static synchronized long revision() { return revision; }

	public static synchronized void release() {
		revision++;
		for (String key : loaded.keySet()) {
			try { Sample.INSTANCE.unload(key); } catch (RuntimeException ignored) { }
		}
		loaded.clear();
	}

	public static synchronized boolean play(String cue, float gain) {
		String key = PREFIX + cue + ".wav";
		Long stamp = loaded.get(key);
		if (stamp == null || !Sample.INSTANCE.isEnabled()) return false;
		try {
			FileHandle file = FileUtils.getFileHandle(ROOT + key);
			if (file.length() != files.get(key).size || stamp != file.lastModified()
					|| !FileUtils.getFileHandle(ROOT + CREDITS).exists()) return false;
			return Sample.INSTANCE.play(key, Math.min(1f, gain * .65f)) >= 0;
		} catch (RuntimeException unavailable) {
			return false;
		}
	}
}

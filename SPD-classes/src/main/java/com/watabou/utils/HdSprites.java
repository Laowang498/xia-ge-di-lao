package com.watabou.utils;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Optional sprites in the poster pack. Only the base game supplies the trusted index. */
public final class HdSprites {
	static final String PREFIX = "hd/";
	private static final String INDEX = "sprites/hd_sprites.tsv";
	private static final String ROOT = "poster_pack/" + PREFIX;

	private HdSprites() {}

	private static final class Entry {
		final int size;
		final byte[] digest = new byte[32];

		Entry(String bytes, String sha256) {
			size = Integer.parseInt(bytes);
			for (int i = 0; i < digest.length; i++) {
				digest[i] = (byte) Integer.parseInt(sha256.substring(2*i, 2*i+2), 16);
			}
		}

		// Bound the read to the reviewed length and decode only the bytes we checked.
		byte[] checkedBytes(InputStream in) throws IOException {
			byte[] bytes = new byte[size];
			try {
				new DataInputStream(in).readFully(bytes);
			} catch (EOFException truncated) {
				return null;
			}
			if (in.read() != -1) return null;
			try {
				byte[] actual = MessageDigest.getInstance("SHA-256").digest(bytes);
				return MessageDigest.isEqual(actual, digest) ? bytes : null;
			} catch (NoSuchAlgorithmException unavailable) {
				return null;
			}
		}
	}

	private static final class Index {
		static final Map<String, Entry> entries = readIndex();

		private static Map<String, Entry> readIndex() {
			Map<String, Entry> entries = new HashMap<>();
			try (BufferedReader reader = new BufferedReader(Gdx.files.internal(INDEX).reader("UTF-8"))) {
				String line;
				while ((line = reader.readLine()) != null) {
					String[] fields = line.split("\t");
					entries.put(fields[0], new Entry(fields[1], fields[2]));
				}
			} catch (IOException | RuntimeException missingIndex) {
				return Collections.emptyMap();
			}
			return entries;
		}
	}

	static boolean verify(String name, InputStream in) throws IOException {
		Entry entry = Index.entries.get(name.substring(PREFIX.length()));
		return entry != null && entry.checkedBytes(in) != null;
	}

	static long installedBytes() {
		if (!FileUtils.getFileHandle(ROOT).isDirectory()) return 0;
		long bytes = 0;
		for (String path : Index.entries.keySet()) {
			bytes += FileUtils.getFileHandle(ROOT + path).length();
		}
		return bytes;
	}

	/** Called once per cache miss. A missing or damaged optional image uses the internal sprite. */
	public static Pixmap load(String asset) {
		if (!asset.startsWith("sprites/")) return null;
		Entry entry = Index.entries.get(asset);
		if (entry == null) return null;
		try {
			if (!PosterPack.isInstalled()) return null;
			FileHandle file = FileUtils.getFileHandle(ROOT + asset);
			if (file.length() != entry.size) return null;
			try (InputStream in = file.read()) {
				byte[] bytes = entry.checkedBytes(in);
				if (bytes != null) return new Pixmap(bytes, 0, bytes.length);
			}
		} catch (IOException | RuntimeException unavailable) {
			// A failed optional decode must not prevent the built-in image from loading.
		}
		return null;
	}
}

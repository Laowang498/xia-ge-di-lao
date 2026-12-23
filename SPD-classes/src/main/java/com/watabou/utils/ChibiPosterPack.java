package com.watabou.utils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Optional high-resolution posters for two specific skins; independent of the legacy poster pack.
 * Store only in the existing app-private poster directory, never a user-selectable lookup directory.
 * No archive entry is written to disk. The archive is published only after validating all four images.
 */
public final class ChibiPosterPack {
    private static final String CLERIC = "cleric_ribbon";
    private static final String NECROMANCER = "necromancer_little_skull";
    private static final String ARCHIVE = "chibi_scene_posters_v1.zip";
    private static final String DEFAULT_ROOT = "splashes/skins/";
    private static final long MAX_ARCHIVE = 12L * 1024L * 1024L;
    private static final byte[] PNG = {(byte)137, 80, 78, 71, 13, 10, 26, 10};
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private static final Poster[] POSTERS = {
        new Poster(CLERIC, false, 1672, 941, 2959180, 0xffee5a69L,
            "c28199b5a26a66233890689c84ee43741eb92f6867e164f55f2ff647c1e3dcf2"),
        new Poster(CLERIC, true, 1024, 1536, 2962583, 0x14b02ac7L,
            "f6af74fcbd14ff71ee915c1e798f44c261725a8b164434184bf6473099036968"),
        new Poster(NECROMANCER, false, 1672, 941, 2661019, 0x16fa1c84L,
            "c11a78a0d2d94f02aa9925e0930c5d882dce7af11c07adc0f38b0bb8a568c799"),
        new Poster(NECROMANCER, true, 1024, 1536, 2853091, 0xc64cdd40L,
            "3164926d08c457faee0b8c4f4c5d36c2f8de5ceab337c29c3926dc865406c4e1")
    };

    private ChibiPosterPack() {}

    // A sibling, not a child of poster_pack: legacy installation swaps that entire tree.
    private static File storage() {
        return FileUtils.getFileHandle("chibi_posters").file();
    }

    public static synchronized boolean installed() {
        return isValid(new File(storage(), ARCHIVE));
    }

    public static boolean uninstall() { return uninstall(storage()); }

    public static byte[] readHighRes(String skin, boolean portrait) {
        return readHighRes(storage(), skin, portrait);
    }

    /** Only explicitly selected, recognized four-art ZIPs may install a sidecar. */
    public static boolean recognizes(byte[] data) {
        if (data == null || data.length == 0 || data.length > MAX_ARCHIVE) return false;
        try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(
                new java.io.ByteArrayInputStream(data))) {
            ZipEntry first = in.getNextEntry();
            return first != null && find(first.getName()) != null;
        } catch (IOException | RuntimeException malformed) {
            return false;
        }
    }

    public static InstallResult install(byte[] data) {
        if (!recognizes(data)) return InstallResult.INVALID_ARCHIVE;
        return install(storage(), new java.io.ByteArrayInputStream(data));
    }

    public enum InstallResult { INSTALLED, ALREADY_INSTALLED, INVALID_ARCHIVE, IO_ERROR }

    private static final class Poster {
        final String skin;
        final boolean portrait;
        final String filename;
        final int width, height, bytes;
        final long crc;
        final String sha256;

        Poster(String skin, boolean portrait, int width, int height, int bytes, long crc, String sha256) {
            this.skin = skin;
            this.portrait = portrait;
            this.filename = skin + (portrait ? "_portrait" : "") + ".png";
            this.width = width;
            this.height = height;
            this.bytes = bytes;
            this.crc = crc;
            this.sha256 = sha256;
        }
    }

    private static Poster find(String skin, boolean portrait) {
        for (Poster item : POSTERS) if (item.skin.equals(skin) && item.portrait == portrait) return item;
        return null;
    }

    private static Poster find(String path) {
        for (Poster item : POSTERS) if (("posters/" + item.filename).equals(path)) return item;
        return null;
    }

    /** Null means the caller must use its existing non-Chibi image path. */
    public static String defaultAsset(String skin, boolean portrait) {
        Poster item = find(skin, portrait);
        return item == null ? null : DEFAULT_ROOT + item.filename;
    }

    public static boolean portrait(int viewportWidth, int viewportHeight) {
        return viewportHeight > viewportWidth;
    }

    /** A centred, aspect-preserving fit, fully on screen. Coordinates are x, y, width, height. */
    public static float[] fitBox(int imageWidth, int imageHeight, float boxWidth, float boxHeight) {
        if (imageWidth <= 0 || imageHeight <= 0 || !(boxWidth > 0f) || !(boxHeight > 0f)
                || Float.isInfinite(boxWidth) || Float.isInfinite(boxHeight)) {
            throw new IllegalArgumentException("Poster image and viewport must have positive finite dimensions");
        }
        float scale = Math.min(boxWidth / imageWidth, boxHeight / imageHeight);
        float width = Math.min(boxWidth, imageWidth * scale);
        float height = Math.min(boxHeight, imageHeight * scale);
        return new float[]{(boxWidth - width) / 2f, (boxHeight - height) / 2f, width, height};
    }

    /**
     * Null is deliberately a normal answer: no installed pack, unrelated ID, inaccessible/malformed pack.
     * Use at a scene/view change rather than per frame. The caller owns the returned bytes.
     * Each resolution validates the current archive, not a stale cached mutable external pathname.
     */
    public static synchronized byte[] readHighRes(File privatePosterDir, String skin, boolean portrait) {
        Poster requested = find(skin, portrait);
        if (privatePosterDir == null || requested == null) return null;
        try {
            return validate(new File(privatePosterDir, ARCHIVE), requested);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Copy bounded bytes from the user-selected stream to app-private staging, verify them, then
     * publish via a same-directory rename. Caller retains ownership of the supplied stream.
     * Invalid input cannot alter either working pack. The legacy pack is never opened for writing here.
     */
    public static synchronized InstallResult install(File privatePosterDir, InputStream source) {
        if (source == null || privatePosterDir == null) return InstallResult.IO_ERROR;
        File staged = null;
        try {
            if (!privatePosterDir.isDirectory() && !privatePosterDir.mkdirs()) return InstallResult.IO_ERROR;
            staged = File.createTempFile("chibi_poster_", ".tmp", privatePosterDir);
            try (FileOutputStream target = new FileOutputStream(staged)) {
                byte[] buffer = new byte[65536];
                long total = 0;
                while (true) {
                    int n = source.read(buffer, 0, buffer.length);
                    if (n < 0) break;
                    if (n == 0) throw new IOException("Unexpected zero-length stream read");
                    total += n;
                    if (total > MAX_ARCHIVE) return InstallResult.INVALID_ARCHIVE;
                    target.write(buffer, 0, n);
                }
                target.getFD().sync();
            }
            if (!isValid(staged)) return InstallResult.INVALID_ARCHIVE;
            File installed = new File(privatePosterDir, ARCHIVE);
            if (isValid(installed)) return InstallResult.ALREADY_INSTALLED;
            // File.renameTo does not portably replace a target on Windows. Only a bad file is removed.
            if (installed.exists() && (!installed.isFile() || !installed.delete())) return InstallResult.IO_ERROR;
            return staged.renameTo(installed) ? InstallResult.INSTALLED : InstallResult.IO_ERROR;
        } catch (IOException | RuntimeException e) {
            return InstallResult.IO_ERROR;
        } finally {
            if (staged != null) {
                try { if (staged.exists()) staged.delete(); } catch (SecurityException ignored) {}
            }
        }
    }

    /** Removes only this sidecar. No file from the legacy pack may be deleted by this method. */
    public static synchronized boolean uninstall(File privatePosterDir) {
        if (privatePosterDir == null) return false;
        try {
            File installed = new File(privatePosterDir, ARCHIVE);
            return !installed.exists() || (installed.isFile() && installed.delete());
        } catch (SecurityException e) {
            return false;
        }
    }

    private static boolean isValid(File file) {
        try {
            validate(file, null);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    private static byte[] validate(File file, Poster requested) throws IOException {
        if (!file.isFile() || file.length() < 22 || file.length() > MAX_ARCHIVE)
            throw new IOException("Missing or oversized poster archive");
        try (ZipFile zip = new ZipFile(file)) {
            if (zip.size() != POSTERS.length) throw new IOException("Expected four entries");
            Set<String> names = new HashSet<>();
            byte[] selected = null;
            for (Enumeration<? extends ZipEntry> entries = zip.entries(); entries.hasMoreElements();) {
                ZipEntry entry = entries.nextElement();
                Poster poster = find(entry.getName());
                int method = entry.getMethod();
                if (poster == null || entry.isDirectory() || !names.add(entry.getName())
                        || (method != ZipEntry.STORED && method != ZipEntry.DEFLATED)
                        || entry.getSize() != poster.bytes || entry.getCrc() != poster.crc
                        || entry.getCompressedSize() <= 0 || entry.getCompressedSize() > MAX_ARCHIVE) {
                    throw new IOException("Unexpected poster entry");
                }
                byte[] current = readAndCheck(zip, entry, poster, poster == requested);
                if (current != null) selected = current;
            }
            if (names.size() != POSTERS.length || (requested != null && selected == null))
                throw new IOException("Incomplete poster archive");
            return selected;
        }
    }

    private static byte[] readAndCheck(ZipFile zip, ZipEntry entry, Poster poster, boolean keep) throws IOException {
        byte[] selected = keep ? new byte[poster.bytes] : null;
        byte[] buffer = new byte[32768], header = new byte[33];
        CRC32 crc = new CRC32();
        MessageDigest sha;
        try { sha = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException e) { throw new IOException(e); }

        int total = 0;
        try (InputStream stream = zip.getInputStream(entry)) {
            if (stream == null) throw new IOException("Missing poster payload");
            for (int n; (n = stream.read(buffer)) != -1; ) {
                if (n == 0 || n > poster.bytes - total) throw new IOException("Unexpected image length");
                if (total < header.length) System.arraycopy(buffer, 0, header, total, Math.min(n, header.length - total));
                if (keep) System.arraycopy(buffer, 0, selected, total, n);
                crc.update(buffer, 0, n);
                sha.update(buffer, 0, n);
                total += n;
            }
        }
        if (total != poster.bytes || crc.getValue() != poster.crc || !poster.sha256.equals(hex(sha.digest())))
            throw new IOException("Poster content does not match the release");
        for (int i = 0; i < PNG.length; i++) if (header[i] != PNG[i]) throw new IOException("Not a PNG");
        if (intAt(header, 8) != 13 || intAt(header, 12) != 0x49484452
                || intAt(header, 16) != poster.width || intAt(header, 20) != poster.height)
            throw new IOException("Unexpected poster dimensions");
        return selected;
    }

    private static int intAt(byte[] bytes, int start) {
        return ((bytes[start] & 255) << 24) | ((bytes[start + 1] & 255) << 16)
                | ((bytes[start + 2] & 255) << 8) | (bytes[start + 3] & 255);
    }

    private static String hex(byte[] bytes) {
        char[] out = new char[2 * bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            out[2 * i] = HEX[(bytes[i] & 255) >>> 4];
            out[(2 * i) + 1] = HEX[bytes[i] & 15];
        }
        return new String(out);
    }
}

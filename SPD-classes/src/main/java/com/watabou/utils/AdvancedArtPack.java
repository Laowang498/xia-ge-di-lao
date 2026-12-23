package com.watabou.utils;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.*;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Explicit import only. Pin the reviewed manifest (including exact image and recording hashes). */
public final class AdvancedArtPack {
    public static final String PREFIX = "advanced_art/";
    private static final String DIGEST = "7266f10fb5dd718a819dd876d918ac0df21b826949fafffb83792b59c13b79ab";
    private static final String HOME_DIGEST = "0af6b77ab4f5fa755765ac27bf44e4e754b273435fb9cab4c082fbb88e052066";
    private static final String BOSS_VISUAL_DIGEST = "6f1688cc7825f446d9b2d2a0165d964c5208aca43dee083d0810b749c76dc11a";
    private static final String SLOT = "advanced_art_slot";
    private static final String BOSS_ASSET = "boss_(bigfoot|crystal_spire|crystal_vanguard|cthulhu|dm300|dwarf_king|fungal_core|geomancer|giant_slime|goo|huyin|justice|mecha|quest_spire|rzb|tengu|time_lord|undead_queen|vault_elemental|vault_guard|yog)(_actor)?[.]png";
    private static volatile boolean activeBoss;
    private static final int MAX_FILE = 512 * 1024;
    private static boolean started;
    private static FileHandle active;

    private AdvancedArtPack() {}

    private static FileHandle slot(int i) {
        return FileUtils.getFileHandle("advanced_art/" + (i < 3 ? "v1_" : i < 6 ? "v2_" : "v3_") + i%3);
    }

    private static int selected() {
        return GameSettings.getInt(SLOT, -1, -1, 8);
    }

    public static boolean installed() {
        int i = selected();
        return i >= 0 && valid(slot(i), i/3 + 1);
    }

    // A process owns one snapshot, including across Activity and scene recreation.
    public static synchronized boolean start(boolean requested) {
        if (!started) {
            started = true;
            if (requested && installed()) {
                active = slot(selected());
                activeBoss = selected() >= 6;
            }
        }
        return active != null;
    }

    public static FileHandle activeDirectory() {
        return active;
    }

    public static boolean replacementPending() {
        return active != null && selected() >= 0 && !active.equals(slot(selected()));
    }

    public static void disableSession() {
        activeBoss = false;
        active = null;
    }

    /** File auth is checked again at use; damage to one optional take does not break combat. */
    public static FileHandle reviewedBossFile(String name) {
        FileHandle dir = active;
        if (!activeBoss || dir == null || name == null || !name.matches(BOSS_ASSET)) return null;
        try {
            FileHandle manifest = dir.child("manifest.json");
            String hash = digest(manifest);
            if (!BOSS_VISUAL_DIGEST.equals(hash)) return null;
            JsonValue item = new JsonReader().parse(manifest).get("files").get(name);
            FileHandle file = dir.child(name);
            return item != null && item.asString().equals(digest(file)) ? file : null;
        } catch (Exception invalid) {
            return null;
        }
    }

    private static String digest(FileHandle file) throws Exception {
        if (!file.exists() || file.length() < 1 || file.length() > MAX_FILE) return "";
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = file.read()) {
            byte[] block = new byte[16384];
            int count;
            while ((count = in.read(block)) != -1) digest.update(block,0,count);
        }
        byte[] hash = digest.digest();
        StringBuilder result = new StringBuilder(64);
        for (byte b : hash) result.append(Integer.toHexString(256 + (b & 255)), 1, 3);
        return result.toString();
    }

    private static boolean valid(FileHandle dir, int version) {
        try {
            FileHandle manifest = dir.child("manifest.json");
            String hash = digest(manifest);
            if (version == 3 ? !BOSS_VISUAL_DIGEST.equals(hash)
                    : !(version == 2 ? HOME_DIGEST : DIGEST).equals(hash)) return false;
            JsonValue data = new JsonReader().parse(manifest);
            if (data.getInt("version") != version) return false;
            for (JsonValue item : data.get("files")) {
                if (!item.asString().equals(digest(dir.child(item.name)))) return false;
            }
            return true;
        } catch (Exception invalid) {
            return false;
        }
    }

    public static synchronized boolean install(byte[] bytes) {
        if (bytes == null || bytes.length < 22 || bytes.length > 12 * 1024 * 1024) return false;
        // The generated ZIP has no comment. ZipInputStream alone accepts a missing central directory.
        int end = bytes.length - 22;
        if (bytes[end] != 80 || bytes[end+1] != 75 || bytes[end+2] != 5 || bytes[end+3] != 6
                || bytes[end+11] != 0 || bytes[end+9] != 0 || bytes[end+8]!=bytes[end+10]) return false;
        int entries = bytes[end+10];
        if (entries != 12 && entries != 48 && entries != 90) return false;
        int version = entries == 12 ? 1 : entries == 48 ? 2 : 3;
        boolean home = version >= 2;
        int first = (version - 1) * 3;
        int current = selected();
        int next = first + (current + 1) % 3;
        if (slot(next).equals(active)) next = first + (next + 1) % 3;
        FileHandle target = slot(next);
        int total = 0;
        String allowed = home
                ? "advanced_art/(manifest[.]json|routes[.]json|edits[.]json|credits[.]md|surface[.]png|home[.]png"
                    + "|(map(0[1-9]|1[0-9]|2[01]|3[1-8])|water|hearth|trees|drops|insects|lava|workshop"
                    + "|chain|forge|ore|rail|crystal|wood)[.]ogg" + (version == 3 ? "|"+BOSS_ASSET : "") + ")"
                : "advanced_art/(manifest[.]json|surface[.]png|(bed|cue)[0-4][.]wav)";
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(allowed);
        // Only write exact flat names into the inactive slot. Commit after rereading from disk.
        HashSet<String> seen = new HashSet<>();
        byte[] buffer = new byte[8192];
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String path = entry.getName();
                if (!pattern.matcher(path).matches()
                        || !seen.add(path) || seen.size() > entries) return false;
                int length = 0;
                try (OutputStream out = target.child(path.substring(path.indexOf('/') + 1)).write(false)) {
                    int n;
                    while ((n = zip.read(buffer)) != -1) {
                        length += n;
                        total += n;
                        if (length > MAX_FILE || total > 12 * 1024 * 1024) return false;
                        out.write(buffer, 0, n);
                    }
                }
            }
            if (seen.size() != entries || !seen.contains(PREFIX+"manifest.json")
                    || !valid(target,version)) return false;
            JsonValue files = new JsonReader().parse(target.child("manifest.json")).get("files");
            for (JsonValue file : files) if (!seen.contains(PREFIX+file.name)) return false;
            GameSettings.put(SLOT, next);
            return true;
        } catch (Exception failure) {
            return false;
        }
    }
}

package com.shatteredpixel.shatteredpixeldungeon.services.sponsors;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.utils.GameSettings;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashSet;

/** Public, read-only sponsor list; network errors always retain the last usable list. */
public final class SponsorList {
    public static final String URL = "https://gengxing11.oss-cn-chengdu.aliyuncs.com/sponsors.json";
    private static final String CACHE_KEY = "sponsors_json_v1";
    private static final String[] DEFAULT_NAMES = {
        "永野一夏", "元始", "清风笑", "L狗", "新渊", "舞秋风", "艾尔莉亚", "睹目（玩家）"
    };
    private static String[] current;
    private static volatile boolean fetching;
    private static long lastAttempt;
    private SponsorList() {}

    public static String[] names() {
        if (current == null) {
            current = DEFAULT_NAMES.clone();
            try { current = parse(GameSettings.getString(CACHE_KEY, "")); }
            catch (Exception ignored) { /* No valid cache: use bundled names. */ }
        }
        return current.clone();
    }

    public static String[] parse(String body) {
        if (body == null || body.length() > 65536) throw new IllegalArgumentException("Invalid sponsor data size");
        JsonValue root = new JsonReader().parse(body);
        if (!root.isObject() || root.getInt("version", 0) != 1) throw new IllegalArgumentException("Unsupported sponsor format");
        JsonValue list = root.get("sponsors");
        if (list == null || !list.isArray() || list.size == 0 || list.size > 100) throw new IllegalArgumentException("Invalid sponsor count");
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (JsonValue entry : list) {
            if (!entry.isString()) throw new IllegalArgumentException("Sponsor must be a name");
            String name = entry.asString().trim();
            if (name.isEmpty() || name.codePointCount(0, name.length()) > 40) throw new IllegalArgumentException("Invalid sponsor name");
            for (int i = 0; i < name.length(); i++) if (Character.isISOControl(name.charAt(i))) throw new IllegalArgumentException("Invalid name character");
            names.add(name);
        }
        return names.toArray(new String[0]);
    }

    /** Called on entering the page. HTTP work is asynchronous and bounded to five seconds. */
    public static void refresh() {
        if (Gdx.net == null || Gdx.app == null || fetching) return;
        long now = System.currentTimeMillis();
        if (now - lastAttempt < 30000L) return;
        lastAttempt = now;
        fetching = true;
        Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.GET);
        request.setUrl(URL + "?t=" + now);
        request.setHeader("Cache-Control", "no-cache");
        request.setTimeOut(5000);
        try {
            Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
                public void handleHttpResponse(Net.HttpResponse response) {
                    try {
                        if (response.getStatus().getStatusCode() != 200) { fetching = false; return; }
                        byte[] bytes = response.getResult();
                        if (bytes == null || bytes.length > 65536) { fetching = false; return; }
                        final String body = new String(bytes, StandardCharsets.UTF_8);
                        final String[] names = parse(body);
                        Gdx.app.postRunnable(() -> {
                            try {
                                if (!Arrays.equals(current, names)) current = names;
                                try { GameSettings.put(CACHE_KEY, body); }
                                catch (Exception ignored) { /* Cache failure must not break the page. */ }
                            } finally { fetching = false; }
                        });
                    } catch (Exception ignored) { fetching = false; }
                }
                public void failed(Throwable error) { fetching = false; }
                public void cancelled() { fetching = false; }
            });
        } catch (Exception ignored) { fetching = false; }
    }
}

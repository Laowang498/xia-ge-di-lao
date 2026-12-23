package com.shatteredpixel.shatteredpixeldungeon.actors.necromancer;

import java.lang.ref.WeakReference;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.SurfaceScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.Holiday;
import com.watabou.noosa.Game;
import com.watabou.utils.GameSettings;

/** Session-scoped, cosmetic selection; never grants permanent ownership. */
public final class LittleSkullSkin {
    public static final String ID = "necromancer_little_skull";
    public static final String DIR = "sprites/skins/necromancer_little_skull/";
    public static final String AVATAR = DIR + "avatar.png";
    public static final String COMBAT = DIR + "combat.png";
    public static final String VICTORY = DIR + "victory.png";
    public static final int COMBAT_W = 128, COMBAT_H = 64, VICTORY_W = 110, VICTORY_H = 66;
    public static final int RUN_FPS = 20, VICTORY_FPS = 24, INTRO = 30, DANCE = 64;
    public static final int FOOT_ROW = 56;
    public static final float SCALE = 0.5f;

    private static final String BORROWED = "necromancer_little_skull_seasonal_choice";
    private static final TimeZone ZONE = TimeZone.getTimeZone("Asia/Shanghai");
    private static WeakReference<Hero> sessionHero = new WeakReference<>(null);
    private static boolean sessionWears;
    private LittleSkullSkin() {}

    /** Day 1 00:00 inclusive to day 16 00:00 exclusive in China; no invented future dates. */
    public static int trialYear(long millis) {
        GregorianCalendar date = new GregorianCalendar(ZONE);
        date.setTimeInMillis(millis);
        for (int days = 0; days < 15; days++) {
            if (Holiday.isExactLunarNewYear(date.get(Calendar.YEAR), date.get(Calendar.DAY_OF_YEAR))) return date.get(Calendar.YEAR);
            date.add(Calendar.DATE, -1);
        }
        return 0;
    }
    public static boolean trialOpen(long millis) { return trialYear(millis)>0; }
    public static boolean trialOpen() { return trialOpen(System.currentTimeMillis()); }
    public static boolean borrowedChoice() {
        int year=trialYear(System.currentTimeMillis());
        return year>0 && GameSettings.getInt(BORROWED,0)==year;
    }
    public static void setBorrowed(boolean enable) {
        int year=trialYear(System.currentTimeMillis());
        if (!enable || year>0) GameSettings.put(BORROWED, enable?year:0);
    }
    public static boolean ownsOrMayBorrow() { return MetaProgress.heroSkinOwned(ID) || trialOpen(); }
    public static boolean is(HeroSkin skin) { return skin != null && ID.equals(skin.id); }
    public static synchronized boolean override(HeroClass cls) {
        if (cls != HeroClass.NECROMANCER) return false;
        Hero h = Dungeon.hero;
        Object scene = Game.scene();
        if (h != null && h.heroClass == cls && (scene instanceof GameScene || scene instanceof SurfaceScene)) {
            if (sessionHero.get() != h) {
                sessionHero = new WeakReference<>(h);
                sessionWears = borrowedChoice();
            }
            return sessionWears;
        }
        return borrowedChoice();
    }
    public static boolean playing(Hero hero) {
        return hero != null && hero == Dungeon.hero && hero.heroClass == HeroClass.NECROMANCER
                && is(HeroSkin.equippedFor(hero.heroClass));
    }
    public static Integer[] frames(int offset, int count) {
        Integer[] range = new Integer[count];
        for (int i = 0; i < count; i++) range[i] = offset+i;
        return range;
    }
}

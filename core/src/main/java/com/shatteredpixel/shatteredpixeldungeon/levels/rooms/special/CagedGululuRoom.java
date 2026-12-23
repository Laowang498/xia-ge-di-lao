package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveAntiMagicRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveDZ101;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveStoneBreaker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 死亡洞窟咕璐璐囚禁房，替换普通钥匙房。 */
public class CagedGululuRoom extends SpecialRoom {

    private static boolean syncingGuards;

    private boolean announced;
    private boolean guardsSpawned;
    private boolean rescued;

    public static boolean shouldSpawn() {
        // 囚禁事件已删除：咕璐璐改为第 14 层事件房 NPC，旧档房间仅保留地形不刷守卫。
        return false;
    }

    @Override public int minWidth() { return 11; }
    @Override public int maxWidth() { return 11; }
    @Override public int minHeight() { return 11; }
    @Override public int maxHeight() { return 11; }

    @Override public void paint(Level level) {
        Painter.fill(level, this, Terrain.WALL);
        Painter.fill(level, this, 1, Terrain.EMPTY);
        entrance().set(Door.Type.LOCKED);
        int center = centerCell(level);
        for (int dy=-1; dy<=1; dy++) for (int dx=-1; dx<=1; dx++) {
            if (dx == 0 && dy == 0) continue;
            int x = center % level.width() + dx, y = center / level.width() + dy;
            if (x > left && x < right && y > top && y < bottom) level.map[x + y * level.width()] = Terrain.BARRICADE;
        }
        if (!PetGululu.existsAnywhere()) {
            PetGululu pet = new PetGululu();
            pet.pos = center;
            pet.setCaptive(true);
            level.mobs.add(pet);
        }
        level.addItemToSpawn(new IronKey(Dungeon.depth));
        MetaProgress.markGululuEventSeen();
    }

    private int centerCell(Level level) {
        return (left + right) / 2 + ((top + bottom) / 2) * level.width();
    }

    public void onHeroEnter() {
        if (!announced) {
            announced = true;
            GLog.i("小家伙被路障困在中间——先击败看守它的两只稀有机器人！");
        }
    }

    /**
     * 守卫刷新在同房间内、距咕璐璐至少 4 格的位置；
     * 从死亡洞窟 3 种稀有机器人里随机抽 2 种（互不相同），都死了才解除路障。
     */
    public void spawnGuards(RegularLevel level) {
        if (guardsSpawned || rescued) return;
        int center = centerCell(level);
        ArrayList<Integer> cells = new ArrayList<>();
        for (int y = top + 1; y < bottom; y++) for (int x = left + 1; x < right; x++) {
            int cell = x + y * level.width();
            if (!level.insideMap(cell) || !level.passable[cell] || level.solid[cell]) continue;
            if (level.map[cell] != Terrain.EMPTY) continue;
            if (level.heaps.get(cell) != null || level.findMob(cell) != null) continue;
            if (level.distance(center, cell) < 4) continue;
            cells.add(cell);
        }
        if (cells.size() < 2) return;
        Random.shuffle(cells);
        int first = cells.remove(cells.size() - 1);
        int second = -1;
        for (int cell : cells) {
            if (level.distance(first, cell) <= 3) { second = cell; break; }
        }
        if (second < 0) second = cells.remove(cells.size() - 1);

        Class<? extends Mob>[] pool = new Class[]{
                DeathCaveAntiMagicRobot.class, DeathCaveDZ101.class, DeathCaveStoneBreaker.class};
        Random.shuffle(pool);
        markCageGuard(level, newGuard(pool[0]), first);
        markCageGuard(level, newGuard(pool[1]), second);
        guardsSpawned = true;
    }

    private static Mob newGuard(Class<? extends Mob> cls) {
        return com.watabou.utils.Reflection.newInstance(cls);
    }

    private static void markCageGuard(RegularLevel level, Mob mob, int cell) {
        mob.pos = cell;
        mob.state = mob.SLEEPING;
        if (mob instanceof DeathCaveAntiMagicRobot) ((DeathCaveAntiMagicRobot) mob).cageGuard = true;
        else if (mob instanceof DeathCaveDZ101) ((DeathCaveDZ101) mob).cageGuard = true;
        else if (mob instanceof DeathCaveStoneBreaker) ((DeathCaveStoneBreaker) mob).cageGuard = true;
        level.mobs.add(mob);
    }

    public static void onGuardDeath(Level level) {
        CagedGululuRoom room = null;
        if (level instanceof RegularLevel) {
            Room candidate = ((RegularLevel) level).room(CagedGululuRoom.class);
            if (candidate instanceof CagedGululuRoom) room = (CagedGululuRoom) candidate;
        }
        if (room == null || room.rescued || !room.guardsSpawned) return;
        for (Mob mob : level.mobs) {
            if (mob != null && isCageGuard(mob) && mob.isAlive()) return;
        }
        room.rescue(level);
    }

    private static boolean isCageGuard(Mob mob) {
        if (mob instanceof DeathCaveAntiMagicRobot) return ((DeathCaveAntiMagicRobot) mob).cageGuard;
        if (mob instanceof DeathCaveDZ101) return ((DeathCaveDZ101) mob).cageGuard;
        if (mob instanceof DeathCaveStoneBreaker) return ((DeathCaveStoneBreaker) mob).cageGuard;
        return false;
    }

    public static void syncGuards(Mob source, Char target) {
        if (syncingGuards || source == null || target == null || Dungeon.level == null) return;
        syncingGuards = true;
        try {
            for (Mob mob : Dungeon.level.mobs) {
                if (mob == null || mob == source || !mob.isAlive()) continue;
                if (isCageGuard(mob)) {
                    mob.aggro(target);
                    mob.beckon(target.pos);
                }
            }
        } finally {
            syncingGuards = false;
        }
    }

    private void rescue(Level level) {
        rescued = true;
        int center = centerCell(level);
        for (int dy=-1; dy<=1; dy++) for (int dx=-1; dx<=1; dx++) {
            if (dx == 0 && dy == 0) continue;
            int cell = center + dx + dy * level.width();
            if (level.map[cell] == Terrain.BARRICADE) {
                Level.set(cell, Terrain.EMPTY, level);
                GameScene.updateMap(cell);
            }
        }
        PetGululu kept = null;
        for (Mob mob : level.mobs.toArray(new Mob[0])) if (mob instanceof PetGululu) {
            PetGululu pet = (PetGululu) mob;
            if (!pet.isCaptive()) { kept = pet; continue; }
            if (kept == null) {
                pet.release(); pet.pos = center; level.occupyCell(pet);
                com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned(pet);
                kept = pet;
            } else {
                //防御：旧档/异常路径留下的多余囚禁体直接清理，避免救出第二只咕璐璐
                level.mobs.remove(pet);
                com.shatteredpixel.shatteredpixeldungeon.actors.Actor.remove(pet);
                if (pet.sprite != null) pet.sprite.killAndErase();
            }
        }
        if (kept != null) {
            GLog.p("小家伙得救了");
            //机器人拯救者（2026-11-18）：推进弓箭手救援任务
            com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager.onGululuRescued();
        }
    }

    private static final String ANNOUNCED="announced", GUARDS="guards", RESCUED="rescued";
    @Override public void storeInBundle(Bundle bundle) { super.storeInBundle(bundle); bundle.put(ANNOUNCED,announced); bundle.put(GUARDS,guardsSpawned); bundle.put(RESCUED,rescued); }
    @Override public void restoreFromBundle(Bundle bundle) { super.restoreFromBundle(bundle); announced=bundle.getBoolean(ANNOUNCED); guardsSpawned=bundle.getBoolean(GUARDS); rescued=bundle.getBoolean(RESCUED); }
}

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMinecart;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GululuNpc;
import com.shatteredpixel.shatteredpixeldungeon.items.MinecartRail;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.DeathCaveEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.GululuEventRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;

/**
 * 死亡洞窟（11~14层主线主题替换）。
 *
 * 这层保留 CavesLevel 的房间/任务/刷怪骨架，只追加：
 *  - 始终广袤规格；
 *  - 矿车点→矿尾点的可通行铁轨路径（长度至少 6）；
 *  - 可被炸毁的矿车 NPC；
 *  - 脆弱地块（英雄累计经过 8 次后坍塌）；
 *  - 第 14 层（死亡洞窟最后一段）地图中心的咕璐璐事件房（50/50 分流到水晶矿洞 / 地牢对弈支线）。
 */
public class DeathCavesLevel extends CavesLevel {

    private static final String FRAGILE_CELLS = "death_fragile_cells";
    private static final String FRAGILE_STEPS = "death_fragile_steps";
    private static final String RAIL_CELLS = "death_rail_cells";
    private static final String SPECIAL_CELLS = "death_special_cells";
    private static final String GULULU_ROOM_LEFT = "death_gululu_room_left";
    private static final String GULULU_ROOM_TOP = "death_gululu_room_top";
    private static final String GULULU_ROOM_WIDTH = "death_gululu_room_width";
    private static final String GULULU_ROOM_HEIGHT = "death_gululu_room_height";

    /** 第14层咕璐璐事件房的默认外框尺寸（含墙）；空间不足/接管小房间时按实际尺寸记录。 */
    public static final int GULULU_ROOM_SIZE = 11;

    private int gululuRoomLeft = -1;
    private int gululuRoomTop = -1;
    private int gululuRoomWidth = GULULU_ROOM_SIZE;
    private int gululuRoomHeight = GULULU_ROOM_SIZE;

    private final HashMap<Integer, Integer> fragileSteps = new HashMap<>();
    private final HashSet<Integer> fragileCells = new HashSet<>();
    private final HashSet<Integer> railCells = new HashSet<>();
    private final HashSet<Integer> specialCells = new HashSet<>();
    private final ArrayList<int[]> cartRoutes = new ArrayList<>();
    /** 防止连续踩踏脆弱地块时重复排队重建渲染层。 */
    private volatile boolean customTileRefreshPending;
    /** 诊断计数：本实例最近一次 create() 触发地形自检重试的次数（正常应为 0）。 */
    int lastBuildValidationRetries = 0;

    @Override
    protected boolean largeLevel() {
        return true;
    }

    @Override
    protected boolean wantsBlacksmithQuest() {
        return false;
    }

    @Override
    protected ArrayList<Room> initRooms() {
        ArrayList<Room> initRooms = super.initRooms();
        if (Dungeon.depth == 14) {
            initRooms.add(new GululuEventRoom());
        }
        return initRooms;
    }

    /** 死亡洞窟使用豺狼洞窟变体（骨骼/碎石/矿洞感），再叠加矿洞地板覆盖层。 */
    @Override
    public String tilesTex() {
        return Assets.Environment.TILES_CAVES_GNOLL;
    }

    @Override
    protected boolean build() {
        if (!super.build()) return false;
        fragileCells.clear();
        fragileSteps.clear();
        railCells.clear();
        specialCells.clear();
        cartRoutes.clear();
        //重建重试时必须清掉上一次的事件房记录，避免用过期坐标刷咕璐璐/入口
        gululuRoomLeft = -1;
        gululuRoomTop = -1;
        gululuRoomWidth = GULULU_ROOM_SIZE;
        gululuRoomHeight = GULULU_ROOM_SIZE;

        if (Dungeon.depth == 14 && !registerGululuRoom()) {
            lastBuildValidationRetries++;
            return false;
        }
        markSpecialRoomCells();
        clearGrassOutsideSpecialRooms();
        buildMinecartRoutes();
        buildFragileGround();
        rebuildDeathCaveVisuals();
        rebuildDeathCaveWalls();
        if (!validateGeneratedTerrain()) {
            lastBuildValidationRetries++;
            return false;
        }
        return true;
    }

    /**
     * 登记第 14 层原生生成的咕璐璐事件房（GululuEventRoom）。
     *
     * 2026-12-24 根因修复：
     * 此前两版方案（先在地图中心硬抠 11×11，后改为 super.build() 后接管一间普通房间并把非门边格全部改回墙）
     * 都会在事后改写已绘制地形：当载体普通房与邻居发生了 RegularPainter.mergeRooms 合并，或与走廊/路障房通过
     * TUNNEL/EMPTY/WATER/BARRICADE 相连时，事后刷墙会把通道彻底封死，造成整片区域、出口或事件房不可达及走廊截断。
     * 现改为在 initRooms() 中原生加入 GululuEventRoom（同原版 BlacksmithRoom），禁用 merge/水/草/陷阱/随机刷怪掉物，
     * 由 Builder 与 Painter 一次性完成布局与绘门，build() 仅登记其坐标范围并纳入 specialCells 保护。
     */
    private boolean registerGululuRoom() {
        if (rooms == null) return false;
        GululuEventRoom eventRoom = null;
        for (Room room : rooms) {
            if (room instanceof GululuEventRoom) {
                eventRoom = (GululuEventRoom) room;
                break;
            }
        }
        if (eventRoom == null) return false;

        gululuRoomLeft = eventRoom.left;
        gululuRoomTop = eventRoom.top;
        gululuRoomWidth = eventRoom.width();
        gululuRoomHeight = eventRoom.height();
        for (int y = eventRoom.top; y <= eventRoom.bottom; y++) {
            for (int x = eventRoom.left; x <= eventRoom.right; x++) {
                if (x >= 0 && x < width && y >= 0 && y < height) {
                    specialCells.add(x + y * width);
                }
            }
        }
        return true;
    }

    @Override
    public boolean activateTransition(Hero hero, LevelTransition transition) {
        if (transition.type == LevelTransition.Type.BRANCH_EXIT
                && (transition.destBranch == CrystalMineLevel.BRANCH
                        || transition.destBranch == ChessEventLevel.BRANCH)) {
            //事件已完成后不再开放旧入口，避免重进失败实例/重复刷金币与奖励
            if (Dungeon.deathCaveGululuEventDone) {
                GLog.p("这里的事情已经了结了。");
                return false;
            }
            if (!Dungeon.deathCaveGululuQuestAccepted) {
                GLog.w("入口被某种力量封住了。先和房间里的咕璐璐谈谈吧。");
                return false;
            }
        }
        return super.activateTransition(hero, transition);
    }

    private boolean transitionAt(int x, int y) {
        for (LevelTransition t : transitions) {
            if (x >= t.left && x <= t.right && y >= t.top && y <= t.bottom) return true;
        }
        return false;
    }

    /** 该格是否落在任何既有房间（含外框）内。生成期与读档修复共用。 */
    private boolean roomAtCell(int cell) {
        if (rooms == null || cell < 0 || cell >= length()) return false;
        int x = cell % width, y = cell / width;
        for (Room r : rooms) {
            if (r != null && x >= r.left && x <= r.right && y >= r.top && y <= r.bottom) return true;
        }
        return false;
    }

    private static boolean isDoorTerrain(int t) {
        return t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.LOCKED_DOOR
                || t == Terrain.SECRET_DOOR || t == Terrain.CRYSTAL_DOOR || t == Terrain.HERO_LKD_DR;
    }

    /** 从入口做一次地形连通性 flood fill（读档修复用；正确支持水格、8 向行走与门格）。 */
    private boolean[] computeReachableCells() {
        int start = -1;
        for (LevelTransition t : transitions) {
            if (t.type == LevelTransition.Type.REGULAR_ENTRANCE) {
                start = t.cell();
                break;
            }
        }
        if (start < 0 || start >= length() || !isFreeVisibleTerrain(start)) {
            start = -1;
            for (LevelTransition t : transitions) {
                int c = t.cell();
                if (c >= 0 && c < length() && isFreeVisibleTerrain(c)) {
                    start = c;
                    break;
                }
            }
        }
        if (start < 0) start = entrance();
        return flood8Terrain(start, false, null);
    }

    private boolean isFreeVisibleTerrain(int cell) {
        if (cell < 0 || cell >= length()) return false;
        int t = map[cell];
        if (t == Terrain.CHASM) return false;
        if (t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.TRAP || t == Terrain.WELL) {
            return true;
        }
        return (Terrain.flags[t] & Terrain.PASSABLE) != 0;
    }

    private boolean isAllDoorsTerrain(int cell) {
        if (cell < 0 || cell >= length()) return false;
        int t = map[cell];
        if (t == Terrain.CHASM) return false;
        if (isDoorTerrain(t) || t == Terrain.BARRICADE || t == Terrain.BOOKSHELF) {
            return true;
        }
        return isFreeVisibleTerrain(cell);
    }

    /** 仅基于 map[] 的 8 向 BFS（可在 buildFlagMaps 之前安全调用）。 */
    private boolean[] flood8Terrain(int start, boolean allowAllDoors, HashSet<Integer> blocked) {
        boolean[] vis = new boolean[length()];
        if (start < 0 || start >= vis.length) return vis;
        if (blocked != null && blocked.contains(start)) return vis;
        boolean startOk = allowAllDoors ? isAllDoorsTerrain(start) : isFreeVisibleTerrain(start);
        if (!startOk) return vis;
        ArrayDeque<Integer> q = new ArrayDeque<>();
        vis[start] = true;
        q.addLast(start);
        int[] dx = {-1, 0, 1, -1, 1, -1, 0, 1};
        int[] dy = {-1, -1, -1, 0, 0, 1, 1, 1};
        while (!q.isEmpty()) {
            int cur = q.removeFirst();
            int cx = cur % width, cy = cur / width;
            for (int i = 0; i < 8; i++) {
                int nx = cx + dx[i], ny = cy + dy[i];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                int next = nx + ny * width;
                if (vis[next]) continue;
                if (blocked != null && blocked.contains(next)) continue;
                boolean ok = allowAllDoors ? isAllDoorsTerrain(next) : isFreeVisibleTerrain(next);
                if (!ok) continue;
                vis[next] = true;
                q.addLast(next);
            }
        }
        return vis;
    }

    private int countFlood8Terrain(int start, boolean allowAllDoors, HashSet<Integer> blocked) {
        boolean[] vis = flood8Terrain(start, allowAllDoors, blocked);
        int count = 0;
        for (boolean b : vis) if (b) count++;
        return count;
    }

    private boolean[] flood8TerrainWithChasm(int start) {
        boolean[] vis = new boolean[length()];
        if (start < 0 || start >= vis.length) return vis;
        ArrayDeque<Integer> q = new ArrayDeque<>();
        vis[start] = true;
        q.addLast(start);
        int[] dx = {-1, 0, 1, -1, 1, -1, 0, 1};
        int[] dy = {-1, -1, -1, 0, 0, 1, 1, 1};
        while (!q.isEmpty()) {
            int cur = q.removeFirst();
            int cx = cur % width, cy = cur / width;
            for (int i = 0; i < 8; i++) {
                int nx = cx + dx[i], ny = cy + dy[i];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                int next = nx + ny * width;
                if (vis[next]) continue;
                if (!isAllDoorsTerrain(next) && map[next] != Terrain.CHASM) continue;
                vis[next] = true;
                q.addLast(next);
            }
        }
        return vis;
    }

    /**
     * 生成期严格地形与连通性校验门禁：
     * 确保入口/出口、第14层事件房与支线入口、全部房间连接、全部非深渊可行走区域、门格几何与铁轨均无错误。
     * 任一条件不满足即返回 false，由 Level.create() 整层重试。
     */
    private boolean validateGeneratedTerrain() {
        if (map == null || width <= 2 || height <= 2) return false;
        int ent = entrance();
        int ex = exit();
        if (!isFreeVisibleTerrain(ent) || !isFreeVisibleTerrain(ex)) return false;

        boolean[] freeVis = flood8Terrain(ent, false, null);
        boolean[] allDoors = flood8Terrain(ent, true, null);
        if (!freeVis[ex]) return false;

        for (LevelTransition tr : transitions) {
            int c = tr.cell();
            if (!isFreeVisibleTerrain(c) || !freeVis[c]) return false;
        }

        if (Dungeon.depth == 14) {
            if (gululuRoomLeft < 0 || gululuRoomTop < 0) return false;
            int gc = gululuRoomCenter();
            if (!isFreeVisibleTerrain(gc) || !freeVis[gc]) return false;
            boolean hasBranchExit = false;
            for (LevelTransition tr : transitions) {
                if (tr.type == LevelTransition.Type.BRANCH_EXIT
                        && (tr.destBranch == CrystalMineLevel.BRANCH || tr.destBranch == ChessEventLevel.BRANCH)) {
                    int bc = tr.cell();
                    if (bc < 0 || bc >= length() || map[bc] != Terrain.EXIT || !freeVis[bc]) return false;
                    hasBranchExit = true;
                    break;
                }
            }
            if (!hasBranchExit) return false;
        }

        if (rooms != null) {
            for (Room r : rooms) {
                if (r == null) continue;
                int walkableCount = 0;
                boolean anyAll = false;
                boolean anyFreeVis = false;
                for (int y = r.top + 1; y < r.bottom; y++) {
                    for (int x = r.left + 1; x < r.right; x++) {
                        if (x < 0 || y < 0 || x >= width || y >= height) continue;
                        int c = x + y * width;
                        if (isFreeVisibleTerrain(c)) {
                            walkableCount++;
                            if (allDoors[c]) anyAll = true;
                            if (freeVis[c]) anyFreeVis = true;
                        }
                    }
                }
                String rName = r.getClass().getSimpleName();
                boolean levitationPuzzle = rName.equals("TrapsRoom") || rName.equals("SecretChestChasmRoom");
                if (walkableCount > 0 && !levitationPuzzle && !anyAll) return false;
                if (walkableCount > 0 && r instanceof StandardRoom && feeling != Feeling.SECRETS && !anyFreeVis) {
                    return false;
                }

                for (Map.Entry<Room, Room.Door> e : r.connected.entrySet()) {
                    Room n = e.getKey();
                    Room.Door d = e.getValue();
                    if (n == null || d == null || d.type == Room.Door.Type.WALL) continue;
                    if (System.identityHashCode(r) > System.identityHashCode(n)) continue;
                    Rect inter = r.intersect(n);
                    boolean hasCrossing = false;
                    boolean vertWall = (inter.left == inter.right);
                    for (int y = inter.top; y <= inter.bottom && !hasCrossing; y++) {
                        for (int x = inter.left; x <= inter.right; x++) {
                            if (x < 0 || y < 0 || x >= width || y >= height) continue;
                            int c = x + y * width;
                            if (!isAllDoorsTerrain(c)) continue;
                            if (vertWall) {
                                if (x > 0 && x + 1 < width
                                        && (isAllDoorsTerrain(c - 1) || map[c - 1] == Terrain.CHASM)
                                        && (isAllDoorsTerrain(c + 1) || map[c + 1] == Terrain.CHASM)) {
                                    hasCrossing = true;
                                    break;
                                }
                            } else {
                                if (y > 0 && y + 1 < height
                                        && (isAllDoorsTerrain(c - width) || map[c - width] == Terrain.CHASM)
                                        && (isAllDoorsTerrain(c + width) || map[c + width] == Terrain.CHASM)) {
                                    hasCrossing = true;
                                    break;
                                }
                            }
                        }
                    }
                    if (!hasCrossing) return false;
                }
            }
        }

        // 不允许存在被墙体完全封死的不可达可行走地块
        boolean[] withChasm = null;
        for (int c = 0; c < length(); c++) {
            if (isFreeVisibleTerrain(c) && !allDoors[c]) {
                if (withChasm == null) withChasm = flood8TerrainWithChasm(ent);
                if (!withChasm[c]) return false;
            }
        }

        // 不允许存在角落门/死路门（门两侧必须至少有一对相对非实心格）
        for (int c = 0; c < length(); c++) {
            if (!isDoorTerrain(map[c])) continue;
            int x = c % width, y = c / width;
            if (x <= 0 || y <= 0 || x >= width - 1 || y >= height - 1) return false;
            boolean horiz = (isAllDoorsTerrain(c - 1) || map[c - 1] == Terrain.CHASM)
                    && (isAllDoorsTerrain(c + 1) || map[c + 1] == Terrain.CHASM);
            boolean vert = (isAllDoorsTerrain(c - width) || map[c - width] == Terrain.CHASM)
                    && (isAllDoorsTerrain(c + width) || map[c + width] == Terrain.CHASM);
            if (!horiz && !vert) return false;
        }

        // 铁轨格不得落在门/墙/水/深渊/不可达区
        for (int rc : railCells) {
            if (rc < 0 || rc >= length()) return false;
            int t = map[rc];
            if (!walkable(rc) || isDoorTerrain(t) || !allDoors[rc]) return false;
        }

        return true;
    }

    /** 事件房外墙上可开门的格子（排除四角：角落门没有正交室内邻居，开了也进不去）。 */
    private ArrayList<int[]> gululuBorderStarts() {
        int left = gululuRoomLeft, top = gululuRoomTop;
        int right = left + gululuRoomWidth - 1;
        int bottom = top + gululuRoomHeight - 1;
        ArrayList<int[]> starts = new ArrayList<>();
        for (int x = left + 1; x < right; x++) {
            addGululuStart(starts, x, top, x, top - 1);
            addGululuStart(starts, x, bottom, x, bottom + 1);
        }
        for (int y = top + 1; y < bottom; y++) {
            addGululuStart(starts, left, y, left - 1, y);
            addGululuStart(starts, right, y, right + 1, y);
        }
        return starts;
    }

    private void addGululuStart(ArrayList<int[]> starts, int wallX, int wallY, int outX, int outY) {
        if (outX < 1 || outY < 1 || outX >= width - 1 || outY >= height - 1) return;
        starts.add(new int[]{ wallX + wallY * width, outX + outY * width });
    }

    /**
     * 规划事件房入口：优先在非角落外墙上找“门外已连通且不在任何房间内”的格子直接开门；
     * 否则从门外格 BFS 穿墙（不穿任何房间/特殊房/楼梯）挖一条 1 格走廊接到主连通区。
     * 返回 {门格, 走廊格...}；失败返回 null。
     */
    private int[] planGululuConnection(boolean[] reachable) {
        ArrayList<int[]> starts = gululuBorderStarts();
        if (starts.isEmpty()) return null;

        for (int[] s : starts) {
            int out = s[1];
            if (reachable[out] && isWalkableTerrain(out) && !roomAtCell(out)) {
                return new int[]{ s[0] };
            }
        }

        int[] prev = new int[length()];
        Arrays.fill(prev, -2);
        int[] doorOf = new int[length()];
        Arrays.fill(doorOf, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int[] s : starts) {
            int out = s[1];
            if (prev[out] != -2 || roomAtCell(out)) continue;
            prev[out] = -1;
            doorOf[out] = s[0];
            queue.addLast(out);
        }

        int[] dirs = {-1, 1, -width, width};
        while (!queue.isEmpty()) {
            int cur = queue.removeFirst();
            if (reachable[cur] && isWalkableTerrain(cur) && !roomAtCell(cur)) {
                ArrayList<Integer> corridor = new ArrayList<>();
                for (int c = cur; c != -1; c = prev[c]) {
                    if (!isWalkableTerrain(c)) corridor.add(c);
                }
                int[] plan = new int[1 + corridor.size()];
                plan[0] = doorOf[cur];
                for (int i = 0; i < corridor.size(); i++) plan[1 + i] = corridor.get(i);
                return plan;
            }
            int x = cur % width, y = cur / width;
            for (int d : dirs) {
                int next = cur + d;
                if (next < width || next >= length() - width) continue;
                if ((d == -1 || d == 1) && next / width != cur / width) continue;
                if (prev[next] != -2) continue;
                int nx = next % width, ny = next / width;
                if (nx < 1 || ny < 1 || nx >= width - 1 || ny >= height - 1) continue;
                if (isGululuRoomCell(next)) continue;
                if (roomAtCell(next) || specialCells.contains(next)) continue;
                if (transitionAt(nx, ny)) continue;
                int t = map[next];
                if (t == Terrain.WATER || t == Terrain.CHASM) continue;
                prev[next] = cur;
                doorOf[next] = doorOf[cur];
                queue.addLast(next);
            }
        }
        return null;
    }

    private void carveGululuPath(int[] plan) {
        if (plan == null || plan.length == 0) return;
        for (int i = 1; i < plan.length; i++) {
            int cell = plan[i];
            map[cell] = Terrain.EMPTY;
            traps.remove(cell);
            plants.remove(cell);
            specialCells.add(cell);
        }
        openRoomDoor(plan[0] % width, plan[0] / width);
        specialCells.add(plan[0]);
    }

    private boolean isGululuRoomCell(int cell) {
        int x = cell % width, y = cell / width;
        return x >= gululuRoomLeft && x < gululuRoomLeft + gululuRoomWidth
                && y >= gululuRoomTop && y < gululuRoomTop + gululuRoomHeight;
    }

    /**
     * 旧档修复：旧版硬抠中心房会压掉房间，并把门开在四角。
     * 读档时若事件房内部不可达：封掉死路门，另开一扇合法门（必要时挖 1 格走廊）。
     * 只修连通性，不还原已被旧版覆盖掉的房间地形。
     */
    private void repairGululuRoomOnLoad() {
        if (Dungeon.depth != 14 || gululuRoomLeft < 0 || gululuRoomTop < 0) return;
        if (map == null || passable == null || width <= 0) return;
        if (rooms == null) rooms = new ArrayList<>();

        int right = gululuRoomLeft + gululuRoomWidth - 1;
        int bottom = gululuRoomTop + gululuRoomHeight - 1;
        if (right >= width || bottom >= height) return;

        boolean changed = false;

        // 1) 先封掉非法死路门/角落门（门两侧必须至少有一对相对可通行格：左右或上下）
        for (int y = gululuRoomTop; y <= bottom; y++) {
            for (int x = gululuRoomLeft; x <= right; x++) {
                if (x != gululuRoomLeft && x != right && y != gululuRoomTop && y != bottom) continue;
                int cell = x + y * width;
                if (!isDoorTerrain(map[cell])) continue;
                boolean horiz = x > 0 && x + 1 < width
                        && isAllDoorsTerrain(cell - 1) && isAllDoorsTerrain(cell + 1);
                boolean vert = y > 0 && y + 1 < height
                        && isAllDoorsTerrain(cell - width) && isAllDoorsTerrain(cell + width);
                if (!horiz && !vert) {
                    map[cell] = Terrain.WALL;
                    changed = true;
                }
            }
        }

        boolean[] reachable = computeReachableCells();
        boolean interiorReachable = false;
        for (int y = gululuRoomTop + 1; y < bottom && !interiorReachable; y++) {
            for (int x = gululuRoomLeft + 1; x < right; x++) {
                if (reachable[x + y * width]) {
                    interiorReachable = true;
                    break;
                }
            }
        }
        if (interiorReachable) {
            if (changed) {
                buildFlagMaps();
                relocateMobsOffWalls();
            }
            return;
        }

        // 2) 在非角落外墙上找一扇“门外已连通”的门；优先门外不在任何房间内
        int door = -1;
        int fallbackDoor = -1;
        for (int[] s : gululuBorderStarts()) {
            int out = s[1];
            if (out < 0 || out >= length() || !reachable[out] || !passable[out]) continue;
            if (!roomAtCell(out)) {
                door = s[0];
                break;
            }
            if (fallbackDoor < 0) fallbackDoor = s[0];
        }
        if (door < 0) door = fallbackDoor;

        if (door < 0) {
            // 3) 四面都没有直达门：挖一条 1 格走廊接到主连通区
            int[] plan = planGululuConnection(reachable);
            if (plan != null) {
                carveGululuPath(plan);
                door = plan[0];
                changed = true;
            }
        } else {
            map[door] = Terrain.DOOR;
            changed = true;
        }
        if (door >= 0) specialCells.add(door);

        if (changed) {
            buildFlagMaps();
            relocateMobsOffWalls();
        }
    }

    /** 修复后如果某只单位被我们改到了墙里，就近挪到可站立格（例如旧档里踩在角落门上的事件 NPC）。 */
    private void relocateMobsOffWalls() {
        for (Mob mob : new ArrayList<>(mobs)) {
            if (mob == null || mob.pos < 0 || mob.pos >= length()) continue;
            if (!solid[mob.pos]) continue;
            int found = -1;
            int fallback = -1;
            for (int r = 1; r <= 8 && found < 0; r++) {
                for (int dy = -r; dy <= r && found < 0; dy++) {
                    for (int dx = -r; dx <= r; dx++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                        int nx = mob.pos % width + dx, ny = mob.pos / width + dy;
                        if (nx < 1 || ny < 1 || nx >= width - 1 || ny >= height - 1) continue;
                        int n = nx + ny * width;
                        if (!passable[n] || solid[n] || findMob(n) != null) continue;
                        //优先留在事件房外（别把别的房间的事件 NPC 吸进咕璐璐房）
                        if (isGululuRoomCell(n)) {
                            if (fallback < 0) fallback = n;
                            continue;
                        }
                        found = n;
                        break;
                    }
                }
            }
            if (found < 0) found = fallback;
            if (found >= 0) mob.pos = found;
        }
    }

    private boolean isWalkableTerrain(int cell) {
        if (cell < 0 || cell >= length()) return false;
        int t = map[cell];
        if (t == Terrain.WATER || t == Terrain.CHASM) return false;
        return (Terrain.flags[t] & Terrain.PASSABLE) != 0;
    }

    private void openRoomDoor(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return;
        map[x + y * width] = Terrain.DOOR;
    }

    /** 房间外框（含墙）的格子范围；未生成时返回 -1。 */
    public int gululuRoomLeft() {
        return gululuRoomLeft;
    }

    public int gululuRoomTop() {
        return gululuRoomTop;
    }

    /** 房间中心格（咕璐璐站立点）；未生成时回退到地图中心。 */
    public int gululuRoomCenter() {
        if (gululuRoomLeft < 0 || gululuRoomTop < 0) {
            return width / 2 + (height / 2) * width;
        }
        return gululuRoomLeft + gululuRoomWidth / 2
                + (gululuRoomTop + gululuRoomHeight / 2) * width;
    }

    /** 记录所有非普通房间与咕璐璐事件房的格子，轨道与脆弱地块不得落入这些区域。 */
    private void markSpecialRoomCells() {
        if (rooms == null) return;
        for (Room room : rooms) {
            if (room instanceof StandardRoom && !(room instanceof GululuEventRoom)) continue;
            for (int y = room.top; y <= room.bottom; y++) {
                for (int x = room.left; x <= room.right; x++) {
                    if (x >= 0 && x < width && y >= 0 && y < height) {
                        specialCells.add(x + y * width);
                    }
                }
            }
        }
    }

    /** 死亡洞窟不长草：普通房间/走廊的草丛改为普通地面，避免矿洞里出现草丛精灵；
     *  特殊房间（花园/草药等）保持原样，避免破坏房间机制。 */
    private void clearGrassOutsideSpecialRooms() {
        for (int i = 0; i < length(); i++) {
            if (specialCells.contains(i)) continue;
            int t = map[i];
            if (t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) {
                map[i] = Terrain.EMPTY;
            }
        }
    }

    private boolean walkable(int cell) {
        return cell >= 0 && cell < length()
                && (Terrain.flags[map[cell]] & Terrain.PASSABLE) != 0
                && map[cell] != Terrain.WATER;
    }

    /**
     * 为每层生成通往地图边缘的矿车轨道：
     *  1) BFS 在可通行格/普通门之间找一条干净连接段；
     *  2) 从可达格向最近地图边缘直线掘进，直到边界内 1 格；
     *  3) 路线上的门全部改成 EMPTY，保证轨道上绝不出现门。
     */
    private void buildMinecartRoutes() {
        int[] route = buildEdgeRoute();
        if (route == null) route = findStraightRoute();
        if (route != null) {
            clearRailPath(route);
            cartRoutes.add(route);
            for (int c : route) railCells.add(c);
        }

        // 铁轨需要干净道床：草/装饰不压在轨道下，避免贴图互相穿插
        for (int c : railCells) {
            int t = map[c];
            if (t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS
                    || t == Terrain.EMPTY_DECO) {
                map[c] = Terrain.EMPTY;
            }
        }
    }

    /**
     * 边缘轨道：优先选择连接段足够长、边缘掘进段较短的干净路线。
     * 返回 route[0] 为房间侧起点（矿车停放点），route[last] 为地图边缘内 1 格。
     */
    private int[] buildEdgeRoute() {
        ArrayList<Integer> starts = new ArrayList<>();
        for (int c = 0; c < length(); c++) {
            if (validRailEndpoint(c) && openForCart(c)) starts.add(c);
        }
        if (starts.isEmpty()) return null;
        // 先尝试离边缘较远的起点，轨道更长；失败后再向后尝试
        starts.sort((a, b) -> edgeDistance(b) - edgeDistance(a));

        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        int attempts = Math.min(16, starts.size());
        for (int i = 0; i < attempts; i++) {
            int start = starts.get(i);
            int[] prev = routeBfs(start);
            for (int target = 0; target < length(); target++) {
                if (target == start || prev[target] == -1) continue;
                if (!railCompatible(target)) continue;
                // 掘进段过长会破坏太多房间，只考虑离边缘较近的可达格
                if (edgeDistance(target) > 24) continue;
                int[] path = reconstructRoute(prev, start, target);
                if (path == null || path.length < 6) continue;
                int[] extension = carveExtension(target);
                if (extension == null) continue;
                int total = path.length + extension.length;
                if (total < 12 || total > 220) continue;
                int[] route = new int[total];
                System.arraycopy(path, 0, route, 0, path.length);
                System.arraycopy(extension, 0, route, path.length, extension.length);
                if (!cleanRoute(route)) continue;
                // 优先少挖墙（extension 短），其次路线更长
                int score = total * 10 - extension.length * 20;
                if (score > bestScore) {
                    bestScore = score;
                    best = route;
                }
            }
        }
        return best;
    }

    /** BFS：允许普通门作为连接点，但排除特殊房间/楼梯/水/深渊/上锁门/隐藏门。 */
    private int[] routeBfs(int start) {
        int[] prev = new int[length()];
        Arrays.fill(prev, -1);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        prev[start] = start;
        q.add(start);
        int[] dirs = {-1, 1, -width, width};
        while (!q.isEmpty()) {
            int cur = q.removeFirst();
            for (int d : dirs) {
                int next = cur + d;
                if (next < 0 || next >= length()) continue;
                if ((d == -1 || d == 1) && next / width != cur / width) continue;
                if (prev[next] != -1 || !routeSearchCell(next)) continue;
                if (next != start && touchesRail(next)) continue;
                prev[next] = cur;
                q.addLast(next);
            }
        }
        return prev;
    }

    private int[] reconstructRoute(int[] prev, int start, int target) {
        ArrayList<Integer> cells = new ArrayList<>();
        for (int c = target; ; c = prev[c]) {
            cells.add(c);
            if (c == start) break;
            if (prev[c] == -1) return null;
        }
        int[] route = new int[cells.size()];
        for (int i = 0; i < route.length; i++) route[i] = cells.get(cells.size() - i - 1);
        return route;
    }

    /** BFS 可经过的格子：普通地面；不含特殊房间、楼梯、水、深渊、任何门（确保轨道绝不压门）及单位/物品格。 */
    private boolean routeSearchCell(int cell) {
        if (cell < 0 || cell >= length() || specialCells.contains(cell)) return false;
        if (isInUnopenedLockedRoom(cell)) return false;
        if (heaps.get(cell) != null || findMob(cell) != null) return false;
        int t = map[cell];
        if (t == Terrain.WATER || t == Terrain.CHASM) return false;
        if (t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP || t == Terrain.EXIT
                || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT) return false;
        if (isDoorTerrain(t) || t == Terrain.BARRICADE || t == Terrain.BOOKSHELF) return false;
        if (t == Terrain.MINE_CRYSTAL || t == Terrain.MINE_BOULDER
                || t == Terrain.STATUE || t == Terrain.STATUE_SP
                || t == Terrain.PEDESTAL || t == Terrain.ALCHEMY
                || t == Terrain.WELL || t == Terrain.EMPTY_WELL
                || t == Terrain.CUSTOM_DECO || t == Terrain.CUSTOM_DECO_EMPTY
                || t == Terrain.CUSTOM_DECO_WTR) return false;
        return (Terrain.flags[t] & Terrain.PASSABLE) != 0;
    }

    /** 从 target 向最近的地图边缘直线掘进；返回不含 target 的延伸段，失败返回 null。 */
    private int[] carveExtension(int target) {
        int x = target % width, y = target / width;
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        int[] best = null;
        for (int[] d : dirs) {
            ArrayList<Integer> line = new ArrayList<>();
            int cx = x + d[0], cy = y + d[1];
            boolean ok = true;
            while (cx > 0 && cx < width - 1 && cy > 0 && cy < height - 1) {
                int cell = cx + cy * width;
                if (!carvableRailCell(cell)) {
                    ok = false;
                    break;
                }
                line.add(cell);
                cx += d[0];
                cy += d[1];
            }
            if (!ok) continue;
            if (line.isEmpty()) {
                // 起点本身就在边界内 1 格：无需掘进
                if (edgeDistance(target) > 1) continue;
            } else if (edgeDistance(line.get(line.size() - 1)) > 1) {
                continue;
            }
            int[] ext = new int[line.size()];
            for (int i = 0; i < ext.length; i++) ext[i] = line.get(i);
            if (best == null || ext.length < best.length) best = ext;
        }
        return best;
    }

    /** 边缘掘进可清理的格子：墙体/门/植被/普通地面；特殊房间、既有房间、楼梯、水、深渊、矿脉不可动。 */
    private boolean carvableRailCell(int cell) {
        if (cell < 0 || cell >= length()) return false;
        if (specialCells.contains(cell) || railCells.contains(cell)) return false;
        //2026-11-24：掘进段不得穿过任何既有房间（含普通房/连接房），否则会在房间墙上打出无门缺口
        if (roomAtCell(cell)) return false;
        if (isInUnopenedLockedRoom(cell)) return false;
        if (heaps.get(cell) != null || findMob(cell) != null) return false;
        if (touchesDoorOrTransition(cell)) return false;
        int t = map[cell];
        if (t == Terrain.WATER || t == Terrain.CHASM
                || t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP || t == Terrain.EXIT
                || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT
                || t == Terrain.STATUE || t == Terrain.STATUE_SP
                || t == Terrain.PEDESTAL || t == Terrain.ALCHEMY
                || t == Terrain.WELL || t == Terrain.EMPTY_WELL
                || t == Terrain.MINE_CRYSTAL || t == Terrain.MINE_BOULDER
                || t == Terrain.LOCKED_DOOR || t == Terrain.CRYSTAL_DOOR
                || t == Terrain.SECRET_DOOR
                || t == Terrain.CUSTOM_DECO || t == Terrain.CUSTOM_DECO_EMPTY
                || t == Terrain.CUSTOM_DECO_WTR) {
            return false;
        }
        if (t == Terrain.WALL || t == Terrain.WALL_DECO
                || t == Terrain.DOOR || t == Terrain.OPEN_DOOR
                || t == Terrain.GRASS || t == Terrain.HIGH_GRASS
                || t == Terrain.FURROWED_GRASS || t == Terrain.EMPTY_DECO
                || t == Terrain.EMBERS) {
            return true;
        }
        return (Terrain.flags[t] & Terrain.PASSABLE) != 0;
    }

    /** 把路线上的墙/门/植被清成普通地面，确保矿道上没有门，也不会被墙挡住。 */
    private void clearRailPath(int[] route) {
        for (int c : route) {
            int t = map[c];
            //2026-11-24：房间的门是房间连通的一部分，矿道不得把它改成空地（否则房间会被开成无门洞）
            if ((t == Terrain.DOOR || t == Terrain.OPEN_DOOR) && roomAtCell(c)) {
                traps.remove(c);
                plants.remove(c);
                continue;
            }
            if (t == Terrain.WALL || t == Terrain.WALL_DECO
                    || t == Terrain.DOOR || t == Terrain.OPEN_DOOR
                    || t == Terrain.GRASS || t == Terrain.HIGH_GRASS
                    || t == Terrain.FURROWED_GRASS || t == Terrain.EMPTY_DECO
                    || t == Terrain.REGION_DECO || t == Terrain.REGION_DECO_ALT
                    || t == Terrain.EMBERS
                    || t == Terrain.TRAP || t == Terrain.SECRET_TRAP || t == Terrain.INACTIVE_TRAP) {
                map[c] = Terrain.EMPTY;
                //build() 阶段 solid/passable 尚未由 buildFlagMaps 重建，不能在这里 updateCellFlags
                //（updateOpenSpace 会按全 false 的 solid 越界）。运行期改动才即时刷新。
            }
            // 矿道上不保留陷阱/植物，避免矿车与玩家被无预警伤害
            traps.remove(c);
            plants.remove(c);
        }
    }

    private int edgeDistance(int cell) {
        int x = cell % width, y = cell / width;
        return Math.min(Math.min(x, y), Math.min(width - 1 - x, height - 1 - y));
    }

    /** 铁轨可铺设的地格：可行走、非门/楼梯/出入口，且不落在特殊房间。 */
    private boolean railCompatible(int cell) {
        if (cell < 0 || cell >= length() || specialCells.contains(cell)) return false;
        if (isInUnopenedLockedRoom(cell)) return false;
        if (heaps.get(cell) != null) return false;
        if (!walkable(cell)) return false;
        int t = map[cell];
        return t != Terrain.DOOR && t != Terrain.OPEN_DOOR
                && t != Terrain.LOCKED_DOOR && t != Terrain.CRYSTAL_DOOR
                && t != Terrain.SECRET_DOOR
                && t != Terrain.ENTRANCE && t != Terrain.ENTRANCE_SP
                && t != Terrain.EXIT
                && t != Terrain.LOCKED_EXIT && t != Terrain.UNLOCKED_EXIT
                && t != Terrain.MINE_CRYSTAL && t != Terrain.MINE_BOULDER
                && t != Terrain.STATUE && t != Terrain.STATUE_SP
                && t != Terrain.PEDESTAL && t != Terrain.ALCHEMY
                && t != Terrain.WELL && t != Terrain.EMPTY_WELL
                && t != Terrain.CUSTOM_DECO && t != Terrain.CUSTOM_DECO_EMPTY
                && t != Terrain.CUSTOM_DECO_WTR;
    }

    /** 端点还要求不属于既有轨道、且不与既有轨道正交相邻（避免两条轨道视觉上粘成假岔路）。 */
    private boolean validRailEndpoint(int cell) {
        return railCompatible(cell) && cell != entrance() && cell != exit()
                && !railCells.contains(cell) && !touchesRail(cell);
    }

    /** 该格是否与既有铁轨正交相邻。 */
    private boolean touchesRail(int cell) {
        int x = cell % width, y = cell / width;
        if (y > 0 && railCells.contains(cell - width)) return true;
        if (y + 1 < height && railCells.contains(cell + width)) return true;
        if (x > 0 && railCells.contains(cell - 1)) return true;
        if (x + 1 < width && railCells.contains(cell + 1)) return true;
        return false;
    }

    /** 3×3 范围内有 6 格以上可铺轨 = 开阔地；避免矿车停在 1 格宽走廊里堵路。 */
    private boolean openForCart(int cell) {
        int x = cell % width, y = cell / width;
        int open = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                if (railCompatible(nx + ny * width)) open++;
            }
        }
        return open >= 6;
    }

    /**
     * 路线洁净度：本路线内只允许前后相邻的格子相接；与既有轨道不得正交相邻。
     * 否则 BFS 的发夹弯会让两条平行轨贴在一起，自动连接位会画出并不存在的岔路。
     */
    private boolean cleanRoute(int[] route) {
        HashSet<Integer> own = new HashSet<>();
        for (int c : route) own.add(c);
        for (int i = 0; i < route.length; i++) {
            int c = route[i];
            int x = c % width, y = c / width;
            if (y > 0) {
                int n = c - width;
                if (own.contains(n) && !isRouteNeighbour(route, i, n)) return false;
                if (railCells.contains(n)) return false;
            }
            if (y + 1 < height) {
                int n = c + width;
                if (own.contains(n) && !isRouteNeighbour(route, i, n)) return false;
                if (railCells.contains(n)) return false;
            }
            if (x > 0) {
                int n = c - 1;
                if (own.contains(n) && !isRouteNeighbour(route, i, n)) return false;
                if (railCells.contains(n)) return false;
            }
            if (x + 1 < width) {
                int n = c + 1;
                if (own.contains(n) && !isRouteNeighbour(route, i, n)) return false;
                if (railCells.contains(n)) return false;
            }
        }
        return true;
    }

    private boolean isRouteNeighbour(int[] route, int i, int cell) {
        return (i > 0 && route[i - 1] == cell) || (i + 1 < route.length && route[i + 1] == cell);
    }

    private void reverse(int[] route) {
        for (int i = 0, j = route.length - 1; i < j; i++, j--) {
            int tmp = route[i];
            route[i] = route[j];
            route[j] = tmp;
        }
    }

    /** 兜底路径：扫描整层，取最长的一条直线轨道（至少 6 格），优先把矿车放在开阔端。 */
    private int[] findStraightRoute() {
        int[] best = null;
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int[] run = scanRun(x, y, 1, 0);
                if (run != null && (best == null || run.length > best.length)) best = run;
            }
        }
        for (int x = 1; x < width - 1; x++) {
            for (int y = 1; y < height - 1; y++) {
                int[] run = scanRun(x, y, 0, 1);
                if (run != null && (best == null || run.length > best.length)) best = run;
            }
        }
        return best;
    }

    private int[] scanRun(int x, int y, int dx, int dy) {
        ArrayList<Integer> run = new ArrayList<>();
        int cx = x, cy = y;
        while (cx > 0 && cy > 0 && cx < width - 1 && cy < height - 1) {
            int cell = cx + cy * width;
            if (!validRailEndpoint(cell)) break;
            run.add(cell);
            cx += dx;
            cy += dy;
        }
        if (run.size() < 6) return null;
        int[] route = new int[run.size()];
        for (int i = 0; i < route.length; i++) route[i] = run.get(i);
        if (!openForCart(route[0]) && !openForCart(route[route.length - 1])) return null;
        if (!openForCart(route[0])) reverse(route);
        return route;
    }

    /** 脆弱地块：任意五格距离范围内最多放两格，且全局坍塌后保证所有原本可达区域依然完全连通。 */
    private void buildFragileGround() {
        int ent = entrance();
        boolean[] baseFreeVis = flood8Terrain(ent, false, null);
        boolean[] baseAllDoors = flood8Terrain(ent, true, null);
        int baseFreeVisCount = 0;
        int baseAllDoorsCount = 0;
        for (boolean b : baseFreeVis) if (b) baseFreeVisCount++;
        for (boolean b : baseAllDoors) if (b) baseAllDoorsCount++;
        if (baseFreeVisCount <= 1) return;

        int desired = 12 + Random.Int(7);
        for (int attempt = 0; attempt < desired * 80 && fragileCells.size() < desired; attempt++) {
            int cell = Random.Int(length());
            if (!fragileAllowed(cell)) continue;
            if (!baseFreeVis[cell]) continue;
            if (touchesDoorOrTransition(cell)) continue;
            boolean tooClose = false;
            int nearby = 0;
            for (int other : fragileCells) {
                int dx = Math.abs(cell % width - other % width);
                int dy = Math.abs(cell / width - other / width);
                if (Math.max(dx, dy) <= 1) {
                    tooClose = true;
                    break;
                }
                if (dx + dy <= 5) nearby++;
            }
            if (tooClose || nearby >= 2) continue;

            // 精确割集校验：把全部已选脆弱地块 + 当前候选格同时视作深渊，
            // 校验所有原本可达的非脆弱格仍 100% 连通，从数学上杜绝“踩塌断路”。
            fragileCells.add(cell);
            boolean preserves = countFlood8Terrain(ent, false, fragileCells) == baseFreeVisCount - fragileCells.size()
                    && countFlood8Terrain(ent, true, fragileCells) == baseAllDoorsCount - fragileCells.size();
            if (!preserves) {
                fragileCells.remove(cell);
                continue;
            }
            fragileSteps.put(cell, 0);
        }
    }

    private boolean touchesDoorOrTransition(int cell) {
        int x = cell % width, y = cell / width;
        if (transitionAt(x, y)) return true;
        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : dirs) {
            int nx = x + d[0], ny = y + d[1];
            if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
            int n = nx + ny * width;
            if (isDoorTerrain(map[n]) || transitionAt(nx, ny)) return true;
        }
        return false;
    }

    /**
     * 脆弱地块只能放在开阔普通地面上：
     * 不能是门/楼梯/井/祭坛/雕像/特殊房间/锁房/矿脉/陷阱/物品/单位，且 3×3 内至少 6 格普通地面。
     * 这样坍塌后不会把唯一通道、楼梯或房门变成深渊。
     */
    private boolean fragileAllowed(int cell) {
        if (!fragileShapeOk(cell)) return false;
        //生成时避免压在物品/植物/陷阱/单位上；读档清洗不检查这些（它们可能是后来生成的）
        return plants.get(cell) == null && traps.get(cell) == null
                && heaps.get(cell) == null && findMob(cell) == null;
    }

    /** 脆弱地块的地形/空间形状校验（不含物品检查，读档清洗也复用）。 */
    private boolean fragileShapeOk(int cell) {
        if (cell < 0 || cell >= length()) return false;
        if (specialCells.contains(cell) || railCells.contains(cell)) return false;
        if (isInUnopenedLockedRoom(cell)) return false;
        if (cell == entrance() || cell == exit()) return false;
        if (!isFloorOverlayCell(cell)) return false;
        int x = cell % width, y = cell / width;
        int open = 0;
        int ortho = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                int n = nx + ny * width;
                if (!isFloorOverlayCell(n) || railCells.contains(n)) continue;
                open++;
                if (Math.abs(dx) + Math.abs(dy) == 1) ortho++;
            }
        }
        //至少 3 个正交邻格：排除 1 格宽走廊，坍塌后不会把唯一通道堵死
        return open >= 6 && ortho >= 3;
    }

    public void onDeathCaveStep(Char ch) {
        boolean steppedFragile = false;
        if (ch == Dungeon.hero && fragileCells.contains(ch.pos)) {
            int next = fragileSteps.containsKey(ch.pos) ? fragileSteps.get(ch.pos) + 1 : 1;
            fragileSteps.put(ch.pos, next);
            steppedFragile = true;
        }
        // 坍塌只发生在无人占用的格子：英雄站在上面时不塌，离开后立刻塌，
        // 否则地图会变成「人悬在深渊上」的非法状态。
        boolean collapsed = false;
        for (int cell : fragileCells) {
            if (map[cell] == Terrain.CHASM) continue;
            int steps = fragileSteps.containsKey(cell) ? fragileSteps.get(cell) : 0;
            if (steps < 8 || Actor.findChar(cell) != null || heaps.get(cell) != null) continue;
            map[cell] = Terrain.CHASM;
            updateCellFlags(cell);
            GameScene.updateMap(cell);
            collapsed = true;
        }
        if (collapsed) GLog.w("脆弱地块坍塌了！");
        if (steppedFragile || collapsed) {
            //重建了 level.customTiles 后必须同步当前场景，否则运行期放置/拆除轨道会更新到不可见的旧图层。
            //onDeathCaveStep 在 Actor 线程执行，销毁 Tilemap 会删除 OpenGL Vertexbuffer，必须排到渲染线程。
            queueCustomTileRefresh();
        }
    }

    private void queueCustomTileRefresh() {
        if (customTileRefreshPending) return;
        customTileRefreshPending = true;
        final DeathCavesLevel level = this;
        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                try {
                    if (Dungeon.level == level
                            && com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene) {
                        //customTiles 由场景线程重建，避免与 Actor 线程同时修改 ArrayList。
                        level.rebuildDeathCaveVisuals();
                        GameScene.refreshCustomTiles();
                    }
                } finally {
                    customTileRefreshPending = false;
                }
            }
        });
    }

    @Override
    protected void createMobs() {
        // 矿车先入场：常规刷怪会在 findMob 检查时自动避开矿车格，避免怪物与矿车叠在同一格。
        for (int i = 0; i < cartRoutes.size(); i++) {
            DeathCaveMinecart cart = new DeathCaveMinecart();
            cart.route = cartRoutes.get(i);
            cart.pos = cart.route[0];
            mobs.add(cart);
        }
        // 第14层中心事件房：咕璐璐 NPC 先入场，常规刷怪会避开该格
        if (Dungeon.depth == 14 && gululuRoomLeft >= 0) {
            GululuNpc npc = new GululuNpc();
            npc.pos = gululuRoomCenter();
            mobs.add(npc);
        }
        super.createMobs();
    }

    @Override
    protected void createItems() {
        super.createItems();
        //buildFlagMaps 之后补一次视觉重建：使用最终 water[] 与陷阱表，避免地板覆盖层压住水体/陷阱
        rebuildDeathCaveVisuals();
        rebuildDeathCaveWalls();
    }

    /** 矿洞岩壁覆盖层：把原版洞窟墙体替换成 MinesCaves 蓝灰石墙。 */
    private void rebuildDeathCaveWalls() {
        if (customWalls == null) return;
        customWalls.removeIf(v -> v instanceof DeathCaveWallOverlay);
        int[] data = new int[length()];
        Arrays.fill(data, -1);
        for (int c = 0; c < length(); c++) {
            if (!isWallCell(c)) continue;
            data[c] = wallFrameFor(c);
        }
        customWalls.add(new DeathCaveWallOverlay(width, height, data));
    }

    private boolean isWallCell(int cell) {
        int t = map[cell];
        //隐藏门也盖上岩壁，避免蓝灰石墙中间露出一块原版墙体而暴露秘密
        return t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.SECRET_DOOR;
    }

    private int wallFrameFor(int cell) {
        int mask = wallMask(cell);
        //没有任何正交墙邻格时用完整岩壁帧，避免孤立石柱被画成地板
        return (mask & 0x55) == 0 ? 46 : WALL_FRAMES[mask];
    }

    /** 运行期任意地形改写（炸墙/挖墙/烧门/注水/陷阱显形/坍塌等）同步刷新岩壁与矿洞地板覆盖层。 */
    @Override
    public void updateCellFlags(int cell) {
        super.updateCellFlags(cell);
        refreshWallArea(cell);
        refreshFloorCell(cell);
    }

    /** 隐藏门被发现/墙体变化后，只刷新该格与 8 邻格的岩壁连接。 */
    @Override
    public void discover(int cell) {
        super.discover(cell);
        refreshWallArea(cell);
        refreshFloorCell(cell);
    }

    private void refreshFloorCell(int cell) {
        if (customTiles == null || customTiles.isEmpty() || cell < 0 || cell >= length()) return;
        int value = (isFloorOverlayCell(cell) && (traps == null || traps.get(cell) == null))
                ? Math.abs((cell % width) * 7 + (cell / width) * 13) % 3
                : -1;
        for (CustomTilemap v : new ArrayList<>(customTiles)) {
            if (v instanceof DeathCaveOverlay && ((DeathCaveOverlay) v).isFloor()) {
                ((DeathCaveOverlay) v).setCell(cell, value);
                return;
            }
        }
    }

    private void refreshWallArea(int cell) {
        if (customWalls == null || customWalls.isEmpty()) return;
        int x = cell % width, y = cell / width;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= width || ny >= height) continue;
                int n = nx + ny * width;
                for (CustomTilemap v : new ArrayList<>(customWalls)) {
                    if (v instanceof DeathCaveWallOverlay) {
                        ((DeathCaveWallOverlay) v).setCell(n, isWallCell(n) ? wallFrameFor(n) : -1);
                        break;
                    }
                }
            }
        }
    }

    /** 8 邻域岩壁掩码：N=1, NE=2, E=4, SE=8, S=16, SW=32, W=64, NW=128；图外按墙处理。 */
    private int wallMask(int cell) {
        int x = cell % width, y = cell / width;
        int mask = 0;
        if (wallAt(x, y - 1)) mask |= 1;
        if (wallAt(x + 1, y - 1)) mask |= 2;
        if (wallAt(x + 1, y)) mask |= 4;
        if (wallAt(x + 1, y + 1)) mask |= 8;
        if (wallAt(x, y + 1)) mask |= 16;
        if (wallAt(x - 1, y + 1)) mask |= 32;
        if (wallAt(x - 1, y)) mask |= 64;
        if (wallAt(x - 1, y - 1)) mask |= 128;
        return mask;
    }

    private boolean wallAt(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return true;
        return isWallCell(x + y * width);
    }

    /**
     * MinesCaves 47 格岩壁（stone_wall.tsx）的 8 邻域 Wang 查表。
     * 角位规则与 Tiled wangid 一致：仅当两个正交邻格与对角邻格同时为墙时才连角。
     */
    private static final int[] WALL_FRAMES = {
            47, 1, 47, 1, 2, 3, 2, 4, 47, 1, 47, 1, 2, 3, 2, 4,
            5, 6, 5, 6, 7, 8, 7, 9, 5, 6, 5, 6, 10, 11, 10, 12,
            47, 1, 47, 1, 2, 3, 2, 4, 47, 1, 47, 1, 2, 3, 2, 4,
            5, 6, 5, 6, 7, 8, 7, 9, 5, 6, 5, 6, 10, 11, 10, 12,
            13, 14, 13, 14, 15, 16, 15, 17, 13, 14, 13, 14, 15, 16, 15, 17,
            18, 19, 18, 19, 20, 21, 20, 22, 18, 19, 18, 19, 23, 24, 23, 25,
            13, 14, 13, 14, 15, 16, 15, 17, 13, 14, 13, 14, 15, 16, 15, 17,
            26, 27, 26, 27, 28, 29, 28, 30, 26, 27, 26, 27, 31, 32, 31, 33,
            47, 1, 47, 1, 2, 3, 2, 4, 47, 1, 47, 1, 2, 3, 2, 4,
            5, 6, 5, 6, 7, 8, 7, 9, 5, 6, 5, 6, 10, 11, 10, 12,
            47, 1, 47, 1, 2, 3, 2, 4, 47, 1, 47, 1, 2, 3, 2, 4,
            5, 6, 5, 6, 7, 8, 7, 9, 5, 6, 5, 6, 10, 11, 10, 12,
            13, 34, 13, 34, 15, 35, 15, 36, 13, 34, 13, 34, 15, 35, 15, 36,
            18, 37, 18, 37, 20, 38, 20, 39, 18, 37, 18, 37, 23, 40, 23, 41,
            13, 34, 13, 34, 15, 35, 15, 36, 13, 34, 13, 34, 15, 35, 15, 36,
            26, 42, 26, 42, 28, 43, 28, 44, 26, 42, 26, 42, 31, 45, 31, 46
    };

    public boolean hasRail(int cell) {
        return railCells.contains(cell);
    }

    /** 玩家放置轨道前的校验；返回 null 表示可放置，否则返回提示文案 key。 */
    public String railPlaceError(int cell) {
        if (cell < 0 || cell >= length()) return "bad_cell";
        if (railCells.contains(cell)) return "already_rail";
        if (specialCells.contains(cell) || isInUnopenedLockedRoom(cell)) return "bad_cell";
        int t = map[cell];
        if (t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.LOCKED_DOOR
                || t == Terrain.CRYSTAL_DOOR || t == Terrain.SECRET_DOOR
                || t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP || t == Terrain.EXIT
                || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT
                || t == Terrain.WATER || t == Terrain.CHASM
                || t == Terrain.MINE_CRYSTAL || t == Terrain.MINE_BOULDER
                || t == Terrain.STATUE || t == Terrain.STATUE_SP
                || t == Terrain.PEDESTAL || t == Terrain.ALCHEMY
                || t == Terrain.WELL || t == Terrain.EMPTY_WELL
                || t == Terrain.CUSTOM_DECO || t == Terrain.CUSTOM_DECO_EMPTY
                || t == Terrain.CUSTOM_DECO_WTR) {
            return "bad_cell";
        }
        if (!passable[cell]) return "bad_cell";
        if (Actor.findChar(cell) != null) return "occupied";
        if (plants.get(cell) != null || traps.get(cell) != null) return "bad_cell";
        if (!touchesRail(cell)) return "need_connect";
        return null;
    }

    /** 放置轨道：加入 railCells 并局部刷新该格与四邻的连接贴图。 */
    public void placeRail(int cell) {
        int t = map[cell];
        if (t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS
                || t == Terrain.EMPTY_DECO || t == Terrain.REGION_DECO
                || t == Terrain.REGION_DECO_ALT || t == Terrain.EMBERS) {
            map[cell] = Terrain.EMPTY;
            updateCellFlags(cell);
            GameScene.updateMap(cell);
        }
        railCells.add(cell);
        refreshRailCell(cell);
        int x = cell % width, y = cell / width;
        if (y > 0) refreshRailCell(cell - width);
        if (y + 1 < height) refreshRailCell(cell + width);
        if (x > 0) refreshRailCell(cell - 1);
        if (x + 1 < width) refreshRailCell(cell + 1);
        GLog.i("轨道已连接。");
    }

    /** 移除轨道并刷新连接（不掉落；掉落由调用方处理）。 */
    public boolean removeRail(int cell) {
        if (!railCells.remove(cell)) return false;
        refreshRailCell(cell);
        int x = cell % width, y = cell / width;
        if (y > 0) refreshRailCell(cell - width);
        if (y + 1 < height) refreshRailCell(cell + width);
        if (x > 0) refreshRailCell(cell - 1);
        if (x + 1 < width) refreshRailCell(cell + 1);
        return true;
    }

    private void refreshRailCell(int cell) {
        if (cell < 0 || cell >= length()) return;
        for (CustomTilemap v : new ArrayList<>(customTiles)) {
            if (v instanceof DeathCaveOverlay && ((DeathCaveOverlay) v).kind == DeathCaveOverlay.RAILS) {
                ((DeathCaveOverlay) v).setCell(cell, railCells.contains(cell) ? railFrameFor(cell) : -1);
                return;
            }
        }
    }

    /** 拆除/炸毁轨道并原地掉回可拾取物品。 */
    public boolean digRail(int cell) {
        if (!removeRail(cell)) return false;
        drop(new MinecartRail(), cell);
        return true;
    }

    /** 爆炸炸毁轨道：移除并原地掉回可拾取的轨道物品。 */
    public void blastRail(int cell) {
        if (!digRail(cell)) return;
        if (heroFOV != null && cell < heroFOV.length && heroFOV[cell]) {
            GLog.w("矿车轨道被炸毁了！");
        }
    }

    private void rebuildDeathCaveVisuals() {
        if (customTiles == null) return;
        customTiles.removeIf(v -> v instanceof DeathCaveOverlay);

        //矿洞地板覆盖层：只盖普通可站立地面，楼梯/井/祭坛/门/水面/深渊保留原视觉。
        //三张 16×16 地板变体按坐标散列，避免整层重复同一块。
        int[] floor = new int[length()];
        Arrays.fill(floor, -1);
        for (int c = 0; c < length(); c++) {
            //陷阱格不铺地板：避免覆盖层压住可见陷阱（2026-11-19 修复）
            if (isFloorOverlayCell(c) && (traps == null || traps.get(c) == null)) {
                floor[c] = Math.abs((c % width) * 7 + (c / width) * 13) % 3;
            }
        }
        customTiles.add(new DeathCaveOverlay(DeathCaveOverlay.FLOOR, width, height, floor));

        int[] rails = new int[length()];
        Arrays.fill(rails, -1);
        for (int c : railCells) rails[c] = railFrameFor(c);
        customTiles.add(new DeathCaveOverlay(DeathCaveOverlay.RAILS, width, height, rails));

        int[] fragile = new int[length()];
        Arrays.fill(fragile, -1);
        for (int c : fragileCells) {
            int steps = fragileSteps.containsKey(c) ? fragileSteps.get(c) : 0;
            if (map[c] != Terrain.CHASM) fragile[c] = Math.min(3, Math.max(0, steps / 3));
        }
        customTiles.add(new DeathCaveOverlay(DeathCaveOverlay.FRAGILE, width, height, fragile));

    }

    /** 该格是否铺矿洞地板覆盖层；特殊地面（楼梯/井/祭坛/门/火堆/矿脉/陷阱等）一律保留原版视觉。 */
    private boolean isFloorOverlayCell(int cell) {
        //最终水体标记优先：buildFlagMaps 后再重建时，避免地板覆盖层压住水体（2026-11-19 修复）
        if (water != null && cell >= 0 && cell < water.length && water[cell]) {
            return false;
        }
        int t = map[cell];
        switch (t) {
            case Terrain.CHASM:
            case Terrain.WATER:
            case Terrain.TRAP:
            case Terrain.SECRET_TRAP:
            case Terrain.INACTIVE_TRAP:
            case Terrain.ENTRANCE:
            case Terrain.ENTRANCE_SP:
            case Terrain.EXIT:
            case Terrain.WELL:
            case Terrain.EMPTY_WELL:
            case Terrain.PEDESTAL:
            case Terrain.STATUE:
            case Terrain.STATUE_SP:
            case Terrain.ALCHEMY:
            case Terrain.CUSTOM_DECO:
            case Terrain.CUSTOM_DECO_EMPTY:
            case Terrain.CUSTOM_DECO_WTR:
            case Terrain.MINE_CRYSTAL:
            case Terrain.MINE_BOULDER:
            case Terrain.DOOR:
            case Terrain.OPEN_DOOR:
            case Terrain.LOCKED_DOOR:
            case Terrain.CRYSTAL_DOOR:
            case Terrain.SECRET_DOOR:
            case Terrain.LOCKED_EXIT:
            case Terrain.UNLOCKED_EXIT:
            case Terrain.EMBERS:
                return false;
            default:
                return (Terrain.flags[t] & Terrain.PASSABLE) != 0;
        }
    }

    /**
     * 铁轨图集（rail_autotile_16x16.png）是 Tiled edge Wang 排布，帧号与四向连接掩码并非同一套编号：
     * 0=N、1=E、2=NE、3=S、4=NS、5=ES、6=NES、7=W、8=NW、9=EW、10=NEW、
     * 11=SW、12=NSW、13=ESW、14=NESW、15=NS(破损)。
     * 掩码位：北=1、东=2、南=4、西=8；孤立轨（掩码 0）图集无对应块，用破损直轨兜底。
     */
    private static final int[] RAIL_FRAMES = {
            15, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14
    };

    /** 铁轨图集按四向连接位查表选择 0~15 帧，避免转角/端点/十字错位。 */
    private int railFrameFor(int cell) {
        int mask = 0;
        int x = cell % width, y = cell / width;
        if (y > 0 && railCells.contains(cell - width)) mask |= 1;
        if (x + 1 < width && railCells.contains(cell + 1)) mask |= 2;
        if (y + 1 < height && railCells.contains(cell + width)) mask |= 4;
        if (x > 0 && railCells.contains(cell - 1)) mask |= 8;
        return RAIL_FRAMES[mask & 15];
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        fragileCells.clear();
        fragileSteps.clear();
        railCells.clear();
        specialCells.clear();
        cartRoutes.clear();
        int[] cells = bundle.contains(FRAGILE_CELLS) ? bundle.getIntArray(FRAGILE_CELLS) : new int[0];
        int[] steps = bundle.contains(FRAGILE_STEPS) ? bundle.getIntArray(FRAGILE_STEPS) : new int[0];
        for (int i = 0; i < cells.length; i++) {
            fragileCells.add(cells[i]);
            fragileSteps.put(cells[i], i < steps.length ? steps[i] : 0);
        }
        for (int c : bundle.contains(RAIL_CELLS) ? bundle.getIntArray(RAIL_CELLS) : new int[0]) railCells.add(c);
        for (int c : bundle.contains(SPECIAL_CELLS) ? bundle.getIntArray(SPECIAL_CELLS) : new int[0]) specialCells.add(c);
        gululuRoomLeft = bundle.contains(GULULU_ROOM_LEFT) ? bundle.getInt(GULULU_ROOM_LEFT) : -1;
        gululuRoomTop = bundle.contains(GULULU_ROOM_TOP) ? bundle.getInt(GULULU_ROOM_TOP) : -1;
        //旧档没有尺寸键：旧版事件房固定 11×11
        gululuRoomWidth = bundle.contains(GULULU_ROOM_WIDTH) ? bundle.getInt(GULULU_ROOM_WIDTH) : GULULU_ROOM_SIZE;
        gululuRoomHeight = bundle.contains(GULULU_ROOM_HEIGHT) ? bundle.getInt(GULULU_ROOM_HEIGHT) : GULULU_ROOM_SIZE;
        if (gululuRoomWidth < 5 || gululuRoomHeight < 5) {
            gululuRoomWidth = gululuRoomHeight = GULULU_ROOM_SIZE;
        }
        //旧档修复：旧版硬抠中心房可能把事件房封死（角落门），这里补一扇合法门
        repairGululuRoomOnLoad();
        //旧档清洗：旧版可能把脆弱地块放在门/楼梯/井/1格宽走廊或关键割点上，坍塌会断路，直接移除
        int ent = entrance();
        boolean[] baseFreeVis = flood8Terrain(ent, false, null);
        boolean[] baseAllDoors = flood8Terrain(ent, true, null);
        int baseFreeVisCount = 0;
        int baseAllDoorsCount = 0;
        for (boolean b : baseFreeVis) if (b) baseFreeVisCount++;
        for (boolean b : baseAllDoors) if (b) baseAllDoorsCount++;
        HashSet<Integer> keptFragile = new HashSet<>();
        Iterator<Integer> fit = fragileCells.iterator();
        while (fit.hasNext()) {
            int c = fit.next();
            if (!fragileShapeOk(c) || touchesDoorOrTransition(c) || heaps.get(c) != null
                    || plants.get(c) != null || traps.get(c) != null
                    || !baseFreeVis[c]) {
                fit.remove();
                fragileSteps.remove(c);
                continue;
            }
            keptFragile.add(c);
            boolean preserves = countFlood8Terrain(ent, false, keptFragile) == baseFreeVisCount - keptFragile.size()
                    && countFlood8Terrain(ent, true, keptFragile) == baseAllDoorsCount - keptFragile.size();
            if (!preserves) {
                keptFragile.remove(c);
                fit.remove();
                fragileSteps.remove(c);
            }
        }
        rebuildDeathCaveVisuals();
        rebuildDeathCaveWalls();

        //兼容旧档：房间已生成但咕璐璐 NPC 缺失（T05~T06 过渡期存档），补一个
        if (Dungeon.depth == 14 && gululuRoomLeft >= 0) {
            boolean hasNpc = false;
            for (Mob m : mobs) {
                if (m instanceof GululuNpc) {
                    hasNpc = true;
                    break;
                }
            }
            if (!hasNpc) {
                GululuNpc npc = new GululuNpc();
                npc.pos = gululuRoomCenter();
                mobs.add(npc);
            }
        }
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        int[] cells = new int[fragileCells.size()];
        int[] steps = new int[fragileCells.size()];
        int i = 0;
        for (int c : fragileCells) {
            cells[i] = c;
            steps[i] = fragileSteps.containsKey(c) ? fragileSteps.get(c) : 0;
            i++;
        }
        bundle.put(FRAGILE_CELLS, cells);
        bundle.put(FRAGILE_STEPS, steps);
        bundle.put(RAIL_CELLS, toArray(railCells));
        bundle.put(SPECIAL_CELLS, toArray(specialCells));
        bundle.put(GULULU_ROOM_LEFT, gululuRoomLeft);
        bundle.put(GULULU_ROOM_TOP, gululuRoomTop);
        bundle.put(GULULU_ROOM_WIDTH, gululuRoomWidth);
        bundle.put(GULULU_ROOM_HEIGHT, gululuRoomHeight);
    }

    private int[] toArray(HashSet<Integer> set) {
        int[] arr = new int[set.size()];
        int i = 0;
        for (int c : set) arr[i++] = c;
        return arr;
    }

    /** 下载素材的 16×16 图集覆盖层。 */
    public static class DeathCaveOverlay extends CustomTilemap {
        public static final int RAILS = 0;
        public static final int FRAGILE = 1;
        public static final int CHASM = 2;
        public static final int FLOOR = 3;
        private int kind;
        private int[] data;

        public DeathCaveOverlay() {}

        public boolean isFloor() { return kind == FLOOR; }

        public DeathCaveOverlay(int kind, int width, int height, int[] data) {
            this.kind = kind;
            this.data = data;
            setRect(0, 0, width, height);
        }

        private String texturePath() {
            switch (kind) {
                case FRAGILE: return Assets.Environment.DEATH_CAVE_FRAGILE;
                case CHASM: return Assets.Environment.DEATH_CAVE_CHASM;
                case FLOOR: return Assets.Environment.DEATH_CAVE_FLOOR;
                default: return Assets.Environment.DEATH_CAVE_RAILS;
            }
        }

        @Override
        public Tilemap create() {
            texture = texturePath();
            Tilemap v = super.create();
            if (data != null) v.map(data, tileW);
            return v;
        }

        /** 运行期局部更新（轨道放置/拆除/爆炸），只刷新该格顶点。 */
        public void setCell(int cell, int value) {
            if (data == null || cell < 0 || cell >= data.length) return;
            data[cell] = value;
            if (vis != null) vis.updateMapCell(cell);
        }

        @Override
        public Image image(int tileX, int tileY) {
            return null;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("kind", kind);
            if (data != null) bundle.put("data", data);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            kind = bundle.getInt("kind");
            data = bundle.getIntArray("data");
        }
    }

    /** 矿洞岩壁覆盖层：只画墙格，贴图来自 MinesCaves 47 格透明石墙图集。 */
    public static class DeathCaveWallOverlay extends CustomTilemap {

        private int[] data;

        public DeathCaveWallOverlay() {
            texture = Assets.Environment.DEATH_CAVE_WALLS;
        }

        public DeathCaveWallOverlay(int width, int height, int[] data) {
            this();
            this.data = data;
            setRect(0, 0, width, height);
        }

        @Override
        public Tilemap create() {
            Tilemap v = super.create();
            if (data != null) v.map(data, tileW);
            return v;
        }

        /** 隐藏门被发现等墙体变化时局部刷新。 */
        public void setCell(int cell, int value) {
            if (data == null || cell < 0 || cell >= data.length) return;
            data[cell] = value;
            if (vis != null) vis.updateMapCell(cell);
        }

        @Override
        public Image image(int tileX, int tileY) {
            return null;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            if (data != null) bundle.put("data", data);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            data = bundle.contains("data") ? bundle.getIntArray("data") : null;
        }
    }
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者形态·4 个主动技能的玩家侧实现（数值与结算口径同 RZBBoss，目标选择改为玩家侧）。
 *
 * 技能（键）：
 *   · 炸弹小人 bombs（冷却 50）：自身周围 3 格内随机 4 个空格标记 → 下回合各召唤 1 个炸弹小人（友军）
 *   · 闪电场   field（冷却 60）：选 8 格内可见地点 → 以该点为中心 5×5 标记（同BOSS算法）→ 下回合 12~25 电流
 *   · 死亡冲撞 crash（冷却120）：选一格取主方向 → 1格宽→3格宽→冲撞→地震（逐回合推进）
 *   · 跳频闪电 chain（冷却 6）  ：选 8 格内可见地点 → 目标格+前方2格 → 下回合 8~12 电流
 *
 * 所有技能均为"标记（T）→ 下回合结算（T+1）"，冷却仅在成功施放时设置。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.term;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TerminatorSkillTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BombMinion;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

public class TerminatorSkillFuncs {

    // ==================== 冷却 ====================
    public static final int CD_BOMBS = 50;
    public static final int CD_FIELD = 60;
    public static final int CD_CRASH = 120;
    public static final int CD_CHAIN = 6;   //与BOSS常规冷却一致

    /** 选点范围（8 格内可见地点）。 */
    public static final int RANGE = 8;

    // ==================== 施放入口 ====================

    /**
     * 按技能键施放（由技能窗调用）。仅在成功施放时设置冷却；取消/超范围/非法目标不消耗。
     */
    public static void cast(Hero hero, String key){
        if (hero == null || key == null) return;
        if (!TerminatorSkillTracker.isReady(hero, key)){
            GLog.w("技能冷却中");
            return;
        }
        switch (key){
            case TerminatorSkillTracker.SK_BOMBS:
                castBombs(hero);
                break;
            case TerminatorSkillTracker.SK_FIELD:
                castAtCell(hero, key, CD_FIELD, "闪电场：选择 8 格内的可见地点释放");
                break;
            case TerminatorSkillTracker.SK_CHAIN:
                castAtCell(hero, key, CD_CHAIN, "跳频闪电：选择 8 格内的可见地点释放");
                break;
            case TerminatorSkillTracker.SK_CRASH:
                castCrash(hero);
                break;
            default:
                break;
        }
    }

    // ==================== ① 炸弹小人 ====================

    /** 自身周围 3 格内随机 4 个空格标记（同BOSS castBombs）。 */
    private static void castBombs(Hero hero){
        ArrayList<Integer> pool = new ArrayList<>();
        int w = Dungeon.level.width();
        for (int dy = -3; dy <= 3; dy++){
            for (int dx = -3; dx <= 3; dx++){
                if (dx == 0 && dy == 0) continue;
                if (Math.max(Math.abs(dx), Math.abs(dy)) > 3) continue;
                int x = (hero.pos % w) + dx, y = (hero.pos / w) + dy;
                if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) continue;
                if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
                if (Actor.findChar(c) != null) continue;
                pool.add(c);
            }
        }
        if (pool.isEmpty()){
            GLog.w("炸弹小人：附近没有可用空位");
            return;
        }
        Collections.shuffle(pool);
        ArrayList<Integer> chosen = new ArrayList<>();
        for (int c : pool){
            if (chosen.size() >= 4) break;
            chosen.add(c);
        }
        TerminatorSkillTracker.markBombs(hero, toArray(chosen));
        TerminatorSkillTracker.setCooldown(hero, TerminatorSkillTracker.SK_BOMBS, CD_BOMBS);
        hero.spendAndNext(Actor.TICK);
    }

    /** 标记结算：召唤炸弹小人（友军）。 */
    public static void resolveBombs(Hero hero, int[] cells){
        for (int c : cells){
            if (c < 0 || c >= Dungeon.level.length()) continue;
            if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
            if (Actor.findChar(c) != null) continue;
            BombMinion.spawn(hero, c, null, null);
        }
    }

    // ==================== ② 闪电场 / ④ 跳频闪电（选点） ====================

    private static void castAtCell(Hero hero, final String key, final int cooldown, String prompt){
        GameScene.selectCell(new CellSelector.Listener(){
            @Override
            public void onSelect(Integer cell){
                if (cell == null) return;   //取消：不消耗
                if (!validTargetCell(hero, cell)){
                    GLog.w("目标超出 8 格范围或不可见");
                    return;
                }
                int[] cells;
                if (TerminatorSkillTracker.SK_FIELD.equals(key)){
                    cells = fieldCells(hero, cell);
                } else {
                    cells = chainSpots(hero, cell);
                }
                if (cells.length == 0){
                    GLog.w("该位置无法释放");
                    return;
                }
                TerminatorSkillTracker.markCells(hero, key, cells);
                TerminatorSkillTracker.setCooldown(hero, key, cooldown);
                hero.spendAndNext(Actor.TICK);
            }

            @Override
            public String prompt(){
                return prompt;
            }
        });
    }

    /** 合法目标：在图内、8 格内、可见（heroFOV）。 */
    private static boolean validTargetCell(Hero hero, int cell){
        if (cell < 0 || cell >= Dungeon.level.length()) return false;
        if (!Dungeon.level.insideMap(cell)) return false;
        if (Dungeon.level.distance(hero.pos, cell) > RANGE) return false;
        return Dungeon.level.heroFOV[cell];
    }

    /** 电场格：以 center 为中心的 5×5 可通行格，至多 20 格，且每格周围至少留 1 格未标记（同BOSS castField）。 */
    private static int[] fieldCells(Hero hero, int center){
        int w = Dungeon.level.width();
        int cx = center % w, cy = center / w;

        ArrayList<Integer> pool = new ArrayList<>();
        for (int dy = -2; dy <= 2; dy++){
            for (int dx = -2; dx <= 2; dx++){
                int x = cx + dx, y = cy + dy;
                if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) continue;
                if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
                pool.add(c);
            }
        }
        Collections.shuffle(pool);

        HashSet<Integer> poolSet = new HashSet<>(pool);
        boolean[] marked = new boolean[Dungeon.level.length()];
        ArrayList<Integer> chosen = new ArrayList<>();
        for (int c : pool){
            if (chosen.size() >= 20) break;
            if (allNeighboursMarked(c, marked, poolSet)) continue;
            marked[c] = true;
            chosen.add(c);
        }
        return toArray(chosen);
    }

    private static boolean allNeighboursMarked(int c, boolean[] marked, HashSet<Integer> pool){
        int count = 0;
        for (int n : PathFinder.NEIGHBOURS8){
            int nb = c + n;
            if (nb < 0 || nb >= marked.length) continue;
            if (!pool.contains(nb)) continue;
            count++;
            if (!marked[nb]) return false;
        }
        return count > 0;
    }

    /** 标记结算：每格 12~25 电流（命中自己改为回复 10 血，同BOSS resolveField）。 */
    public static void resolveField(Hero hero, int[] cells){
        for (int c : cells){
            if (c == hero.pos){
                //词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
                int heal = Math.round(10f * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier());
                heal = Math.min(heal, hero.HT - hero.HP);
                if (heal > 0){
                    hero.HP += heal;
                    if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
                }
                continue;
            }
            drawLightning(hero, c);
            Char ch = Actor.findChar(c);
            if (ch != null && ch.isAlive() && ch.alignment != hero.alignment){
                ch.damage(Random.NormalIntRange(12, 25), new WandOfLightning());
            }
        }
    }

    /** 跳频闪电标记格：目标格 + 沿英雄→目标方向间隔 1 格的 2 处前方可通行格（同BOSS chainSpots）。 */
    private static int[] chainSpots(Hero hero, int target){
        ArrayList<Integer> spots = new ArrayList<>();
        spots.add(target);

        int w = Dungeon.level.width();
        int dx = Integer.compare(target % w, hero.pos % w);
        int dy = Integer.compare(target / w, hero.pos / w);
        int step = dy * w + dx;
        if (step == 0) return toArray(spots);

        int c = target;
        for (int i = 0; i < 2; i++){
            c += step;
            if (!Dungeon.level.insideMap(c)) break;
            if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
            spots.add(c);
        }
        //本轮标记的也把中间格补上（同BOSS：目标格与前方 2 格之间不寻求连续）
        return toArray(spots);
    }

    /** 标记结算：8~12 电流。 */
    public static void resolveChainStrike(Hero hero, int[] cells){
        for (int c : cells){
            drawLightning(hero, c);
            Char ch = Actor.findChar(c);
            if (ch != null && ch.isAlive() && ch.alignment != hero.alignment){
                ch.damage(Random.NormalIntRange(8, 12), new WandOfLightning());
            }
        }
    }

    // ==================== ③ 死亡冲撞（选方向） ====================

    /** 选一格取主方向（上下左右），随后逐阶段推进。 */
    private static void castCrash(Hero hero){
        GameScene.selectCell(new CellSelector.Listener(){
            @Override
            public void onSelect(Integer cell){
                if (cell == null) return;   //取消：不消耗
                if (!validTargetCell(hero, cell)){
                    GLog.w("死亡冲撞：目标超出 8 格范围或不可见");
                    return;
                }
                int w = Dungeon.level.width();
                int dx = (cell % w) - (hero.pos % w);
                int dy = (cell / w) - (hero.pos / w);
                if (dx == 0 && dy == 0){
                    GLog.w("死亡冲撞：请选择一个方向");
                    return;
                }
                boolean horizontal = Math.abs(dx) >= Math.abs(dy);
                int dir = horizontal ? Integer.compare(dx, 0) : Integer.compare(dy, 0);
                if (dir == 0) dir = 1;
                TerminatorSkillTracker.markCrash(hero, horizontal, dir);
                TerminatorSkillTracker.setCooldown(hero, TerminatorSkillTracker.SK_CRASH, CD_CRASH);
                hero.spendAndNext(Actor.TICK);
            }

            @Override
            public String prompt(){
                return "死亡冲撞：选择一个方向（点选该方向上的格子）";
            }
        });
    }

    /** 冲撞线：沿方向从 casterPos 起到边界，1 格宽；offset 为垂直方向偏移。 */
    public static int[] crashLine(int casterPos, boolean horizontal, int dir, int offset){
        ArrayList<Integer> cells = new ArrayList<>();
        int w = Dungeon.level.width();
        int h = Dungeon.level.height();
        int bx = casterPos % w, by = casterPos / w;
        if (horizontal){
            int y = by + offset;
            if (y < 0 || y >= h) return new int[0];
            for (int x = bx + dir; x >= 0 && x < w; x += dir){
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) break;
                if (Dungeon.level.solid[c]) break;
                cells.add(c);
            }
        } else {
            int x = bx + offset;
            if (x < 0 || x >= w) return new int[0];
            for (int y = by + dir; y >= 0 && y < h; y += dir){
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) break;
                if (Dungeon.level.solid[c]) break;
                cells.add(c);
            }
        }
        return toArray(cells);
    }

    /**
     * 冲撞：沿方向推进，撞到的敌对目标 2 格击退 + 5~15 物理；撞墙则返回"地震落石"标记格（否则返回 null）。
     */
    public static ArrayList<Integer> resolveCrashCharge(Hero hero, boolean horizontal, int dir){
        int w = Dungeon.level.width();
        int step = horizontal ? (dir > 0 ? 1 : -1) : (dir > 0 ? w : -w);
        boolean hitWall = false;
        int guard = 0;

        while (guard++ < 100){
            int next = hero.pos + step;
            if (next < 0 || next >= Dungeon.level.length()){ hitWall = true; break; }
            if (horizontal && (next / w) != (hero.pos / w)){ hitWall = true; break; }
            if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]){ hitWall = true; break; }

            Char occupant = Actor.findChar(next);
            if (occupant != null && occupant != hero){
                applyChargeHit(hero, occupant, dir, horizontal);
                //目标仍挡路（不可击退）→ 停下（非墙，不触发地震）
                if (Actor.findChar(next) != null){ hitWall = false; break; }
            }
            hero.move(next);
        }

        return hitWall ? earthquakeCells(hero.pos) : null;
    }

    /** 单目标冲撞结算：2 格击退 + 5~15 物理；撞墙追加 10%HT 与眩晕 2 回合。 */
    private static void applyChargeHit(Hero hero, Char target, int dir, boolean horizontal){
        if (target == null || !target.isAlive() || target == hero) return;
        if (target.alignment == hero.alignment) return;

        boolean wall = knockBack(target, dir, horizontal, 2);
        target.damageFromPhysicalAttack(Random.NormalIntRange(5, 15), hero);
        if (wall && target.isAlive()){
            int extra = Math.max(1, Math.round(target.HT * 0.10f));
            target.damageFromPhysicalAttack(extra, hero);
            com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(
                    target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, 2f);
        }
    }

    /** 击退目标最多 power 格；返回 true 表示途中被墙/单位阻挡（撞墙）。 */
    private static boolean knockBack(Char target, int dir, boolean horizontal, int power){
        int w = Dungeon.level.width();
        int step = horizontal ? (dir > 0 ? 1 : -1) : (dir > 0 ? w : -w);
        int dest = target.pos;
        boolean hitWall = false;
        for (int i = 0; i < power; i++){
            int next = dest + step;
            if (next < 0 || next >= Dungeon.level.length()){ hitWall = true; break; }
            if (horizontal && (next / w) != (dest / w)){ hitWall = true; break; }
            if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]){ hitWall = true; break; }
            if (Char.hasProp(target, Char.Property.LARGE) && !Dungeon.level.openSpace[next]){ hitWall = true; break; }
            if (Actor.findChar(next) != null){ hitWall = true; break; }
            dest = next;
        }
        if (dest != target.pos){
            ScrollOfTeleportation.appear(target, dest);
        }
        return hitWall;
    }

    /** 地震：以英雄为中心 35% 空格标记（越近概率越高；不封死英雄周围格；同BOSS口径的非挑战值）。 */
    private static ArrayList<Integer> earthquakeCells(int heroPos){
        float pct = 0.35f;

        int len = Dungeon.level.length();
        boolean[] excluded = new boolean[len];
        int w = Dungeon.level.width();
        excluded[heroPos] = true;
        for (int n : PathFinder.NEIGHBOURS8){
            int c = heroPos + n;
            if (c >= 0 && c < len && Dungeon.level.insideMap(c)
                    && Math.abs((c % w) - (heroPos % w)) <= 1){
                excluded[c] = true;
            }
        }

        ArrayList<int[]> scored = new ArrayList<>();
        for (int c = 0; c < len; c++){
            if (excluded[c]) continue;
            if (!Dungeon.level.insideMap(c)) continue;
            if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) continue;
            float d = Dungeon.level.trueDistance(heroPos, c);
            scored.add(new int[]{ c, Math.round(Random.Float() * (1 + d) * 1000f) });
        }
        scored.sort((a, b) -> Integer.compare(a[1], b[1]));

        int count = Math.round(scored.size() * pct);
        ArrayList<Integer> chosen = new ArrayList<>();
        for (int i = 0; i < count && i < scored.size(); i++){
            chosen.add(scored.get(i)[0]);
        }
        return chosen;
    }

    /** 地震结算：范围内敌对单位各 14 点物理。 */
    public static void resolveEarthquake(Hero hero, int[] cells){
        for (int c : cells){
            Char ch = Actor.findChar(c);
            if (ch == null || !ch.isAlive() || ch == hero) continue;
            if (ch.alignment == hero.alignment) continue;
            ch.damageFromPhysicalAttack(14, hero);
        }
        PixelScene.shake(3, 0.7f);
        Sample.INSTANCE.play(Assets.Sounds.ROCKS);
    }

    // ==================== 工具 ====================

    /** 标记格格子（1 回合地面预警）。 */
    public static void markCells(int[] cells, float dur){
        for (int c : cells){
            GameScene.targetedCell(c, dur);
        }
    }

    /** 闪电表现（英雄侧）。 */
    private static void drawLightning(Hero hero, int cell){
        if (hero.sprite != null && hero.sprite.parent != null){
            hero.sprite.parent.addToFront(new Lightning(hero.pos, cell, null));
            CellEmitter.get(cell).burst(SmokeParticle.FACTORY, 3);
        }
    }

    public static int[] toArray(List<Integer> list){
        int[] a = new int[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return a;
    }
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者形态·技能追踪器（隐藏 Buff，终结者变身期间挂在英雄身上，每英雄回合 tick）。
 *
 * 职责：
 *   ① 4 个主动技能的冷却（键 → 剩余回合，随存档持久）；
 *   ② "标记→下回合结算" 状态机（同 RZBBoss 技能口径：标记在 T，结算在 T+1 行动开始）；
 *   ③ 形态不符/死亡/非英雄一律自毁并清理标记。
 *
 * 挂载：MorphForm.beginMorph（终结者形态）挂上；doEndMorph 摘下。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.term.TerminatorSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class TerminatorSkillTracker extends Buff {

    //技能冷却键
    public static final String SK_BOMBS = "bombs";
    public static final String SK_FIELD = "field";
    public static final String SK_CHAIN = "chain";
    public static final String SK_CRASH = "crash";

    /** 冷却（技能键 → 剩余回合；缺省/0 = 就绪）。 */
    private LinkedHashMap<String,Integer> cooldowns = new LinkedHashMap<>();

    /** 下回合结算状态机：技能键（null=无）、阶段、标记格、中心、冲撞方向。 */
    private String pending = null;
    private int pendingStage = 0;
    private int[] pendingCells = new int[0];
    private int pendingCenter = -1;
    private boolean pendingHorizontal = true;
    private int pendingDir = 1;

    // ==================== 静态入口（内建硬门槛：必须是终结者形态） ====================

    /** 取追踪器；非终结者形态返回 null（只读路径，不产生副作用）。 */
    public static TerminatorSkillTracker tracker(Hero hero){
        if (hero == null || !MorphForm.isTerminator(hero)){
            return null;
        }
        return hero.buff(TerminatorSkillTracker.class);
    }

    /** 冷却剩余回合（0=就绪）。 */
    public static int cooldownOf(Hero hero, String key){
        TerminatorSkillTracker t = tracker(hero);
        if (t == null || key == null) return 0;
        Integer v = t.cooldowns.get(key);
        return v == null ? 0 : Math.max(0, v);
    }

    /** 是否就绪（可施放）。 */
    public static boolean isReady(Hero hero, String key){
        return cooldownOf(hero, key) <= 0;
    }

    /** 设置冷却（仅成功施放时调用，口径同 MobFormTracker.setCooldown）。 */
    public static void setCooldown(Hero hero, String key, int turns){
        TerminatorSkillTracker t = tracker(hero);
        if (t == null || key == null) return;
        t.cooldowns.put(key, Math.max(0, turns));
    }

    /** 炸弹小人：标记格 → 下回合召唤。 */
    public static void markBombs(Hero hero, int[] cells){
        TerminatorSkillTracker t = tracker(hero);
        if (t == null) return;
        t.pending = SK_BOMBS;
        t.pendingStage = 1;
        t.pendingCells = cells == null ? new int[0] : cells;
        TerminatorSkillFuncs.markCells(t.pendingCells, 1f);
    }

    /** 电场/跳频闪电：标记格 → 下回合结算。 */
    public static void markCells(Hero hero, String key, int[] cells){
        TerminatorSkillTracker t = tracker(hero);
        if (t == null) return;
        t.pending = key;
        t.pendingStage = 1;
        t.pendingCells = cells == null ? new int[0] : cells;
        TerminatorSkillFuncs.markCells(t.pendingCells, 1f);
    }

    /** 死亡冲撞：选定方向 → 逐阶段推进。 */
    public static void markCrash(Hero hero, boolean horizontal, int dir){
        TerminatorSkillTracker t = tracker(hero);
        if (t == null) return;
        t.pending = SK_CRASH;
        t.pendingStage = 1;
        t.pendingHorizontal = horizontal;
        t.pendingDir = dir == 0 ? 1 : dir;
        t.pendingCells = TerminatorSkillFuncs.crashLine(hero.pos, horizontal, t.pendingDir, 0);
        TerminatorSkillFuncs.markCells(t.pendingCells, 1f);
    }

    /** 是否有未完成的标记结算（供技能窗/描述读取）。 */
    public static boolean hasPending(Hero hero){
        TerminatorSkillTracker t = tracker(hero);
        return t != null && t.pending != null;
    }

    /** 清空未完成标记与状态（变身结束时调用）。 */
    public static void clearAll(Hero hero){
        TerminatorSkillTracker t = hero == null ? null : hero.buff(TerminatorSkillTracker.class);
        if (t == null) return;
        t.pending = null;
        t.pendingStage = 0;
        t.pendingCells = new int[0];
        t.pendingCenter = -1;
    }

    // ==================== Buff 本体 ====================

    @Override
    public boolean act(){
        Hero hero = target instanceof Hero ? (Hero) target : null;

        //自检兜底：非英雄/死亡/非终结者形态 → 清理状态并自毁
        if (hero == null || !hero.isAlive() || !MorphForm.isTerminator(hero)){
            clearPendingLocal();
            detach();
            return true;
        }

        //冷却递减
        if (!cooldowns.isEmpty()){
            Iterator<Map.Entry<String,Integer>> it = cooldowns.entrySet().iterator();
            while (it.hasNext()){
                Map.Entry<String,Integer> e = it.next();
                int left = e.getValue() - 1;
                if (left <= 0){
                    it.remove();
                } else {
                    e.setValue(left);
                }
            }
        }

        //推进"上回合标记"的结算
        if (pending != null){
            advancePending(hero);
        }

        spend(TICK);
        return true;
    }

    /** 推进标记结算（每英雄回合一次）。 */
    private void advancePending(Hero hero){
        switch (pending){
            case SK_BOMBS:
                TerminatorSkillFuncs.resolveBombs(hero, pendingCells);
                clearPendingLocal();
                break;
            case SK_FIELD:
                TerminatorSkillFuncs.resolveField(hero, pendingCells);
                clearPendingLocal();
                break;
            case SK_CHAIN:
                TerminatorSkillFuncs.resolveChainStrike(hero, pendingCells);
                clearPendingLocal();
                break;
            case SK_CRASH:
                //阶段1：1格宽已标记 → 阶段2：3格宽 → 阶段3：冲撞 → 阶段4：地震
                if (pendingStage == 1){
                    java.util.ArrayList<Integer> band = new java.util.ArrayList<>();
                    for (int off : new int[]{ -1, 0, 1 }){
                        for (int c : TerminatorSkillFuncs.crashLine(hero.pos, pendingHorizontal, pendingDir, off)){
                            if (!band.contains(c)) band.add(c);
                        }
                    }
                    pendingCells = TerminatorSkillFuncs.toArray(band);
                    TerminatorSkillFuncs.markCells(pendingCells, 1f);
                    pendingStage = 2;
                } else if (pendingStage == 2){
                    java.util.ArrayList<Integer> quake = TerminatorSkillFuncs.resolveCrashCharge(hero, pendingHorizontal, pendingDir);
                    if (quake != null && !quake.isEmpty()){
                        pendingCells = TerminatorSkillFuncs.toArray(quake);
                        pendingCenter = hero.pos;
                        TerminatorSkillFuncs.markCells(pendingCells, 1f);
                        pendingStage = 3;
                    } else {
                        clearPendingLocal();
                    }
                } else {
                    TerminatorSkillFuncs.resolveEarthquake(hero, pendingCells);
                    clearPendingLocal();
                }
                break;
            default:
                clearPendingLocal();
                break;
        }
    }

    private void clearPendingLocal(){
        pending = null;
        pendingStage = 0;
        pendingCells = new int[0];
        pendingCenter = -1;
    }

    // ==================== 存档 ====================

    private static final String COOLDOWNS   = "tcd_cooldowns";
    private static final String PEND        = "tcd_pend";
    private static final String PEND_STAGE  = "tcd_pend_stage";
    private static final String PEND_CELLS  = "tcd_pend_cells";
    private static final String PEND_CENTER = "tcd_pend_center";
    private static final String PEND_HORIZ  = "tcd_pend_horiz";
    private static final String PEND_DIR    = "tcd_pend_dir";

    @Override
    public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        Bundle cd = new Bundle();
        for (String key : cooldowns.keySet()){
            cd.put(key, cooldowns.get(key));
        }
        bundle.put(COOLDOWNS, cd);
        if (pending != null) bundle.put(PEND, pending);
        bundle.put(PEND_STAGE, pendingStage);
        bundle.put(PEND_CELLS, pendingCells);
        bundle.put(PEND_CENTER, pendingCenter);
        bundle.put(PEND_HORIZ, pendingHorizontal);
        bundle.put(PEND_DIR, pendingDir);
    }

    @Override
    public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        if (bundle.contains(COOLDOWNS)){
            Bundle cd = bundle.getBundle(COOLDOWNS);
            for (String key : cd.getKeys()){
                cooldowns.put(key, cd.getInt(key));
            }
        }
        pending = bundle.contains(PEND) ? bundle.getString(PEND) : null;
        pendingStage = bundle.contains(PEND_STAGE) ? bundle.getInt(PEND_STAGE) : 0;
        pendingCells = bundle.contains(PEND_CELLS) ? bundle.getIntArray(PEND_CELLS) : new int[0];
        pendingCenter = bundle.contains(PEND_CENTER) ? bundle.getInt(PEND_CENTER) : -1;
        pendingHorizontal = !bundle.contains(PEND_HORIZ) || bundle.getBoolean(PEND_HORIZ);
        pendingDir = bundle.contains(PEND_DIR) ? bundle.getInt(PEND_DIR) : 1;
    }
}

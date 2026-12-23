/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者机械核心·"机甲降临"多回合演出追踪器（隐藏 Buff，挂英雄，每英雄回合推进）。
 *
 * 节奏（用户口径 2026-10-14）：
 *   使用当回合 → 标记自身所在格（1 格）
 *   第 1 回合   → 扩大至 3×3
 *   第 2 回合   → 扩大至 5×5
 *   第 3 回合   → 机甲坠落：5×5 内敌人各受 10~30 物理；机甲延迟 0.5s 后跑到玩家当前格 → 变身
 *
 * 提前坠落：机甲落下前若玩家血量 < 15%（本体 HT）→ 立即坠落。
 * 取消召唤：机甲落下前玩家已死亡 → 直接结束（核心已消耗，不返还）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechDescentEffect;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TerminatorSummonTracker extends Buff {

    //阶段：0=已标记1格（使用当回合）→ 1：3×3 → 2：5×5 → 3：坠落
    private int stage = 0;
    //核心等级：0=普通（150血/15~25/无闪电场） 1=+1（350血/10~32/有闪电场）
    private int coreLevel = 0;
    //标记中心（使用核心时玩家所在格）
    private int center = -1;
    private boolean landing = false;

    {
        type = buffType.NEUTRAL;
    }

    /** 启动召唤演出（由 TerminatorCore 使用核心时调用）。 */
    public static void begin(Hero hero, int coreLevel){
        if (hero == null) return;
        TerminatorSummonTracker t = Buff.affect(hero, TerminatorSummonTracker.class);
        t.coreLevel = coreLevel;
        t.stage = 0;
        t.center = hero.pos;
        t.landing = false;
        //使用当回合：标记自身所在格
        t.markSquare(0);
        GLog.p(Messages.get(TerminatorSummonTracker.class, "begin"));
    }

    /** 是否正在等待机甲降临。 */
    public static boolean pending(Hero hero){
        return hero != null && hero.buff(TerminatorSummonTracker.class) != null;
    }

    // ==================== Buff 本体 ====================

    @Override
    public boolean act(){
        Hero hero = target instanceof Hero ? (Hero) target : null;

        //玩家死亡：取消召唤（不变身）
        if (hero == null || !hero.isAlive()){
            detach();
            return true;
        }

        //已完成坠落演出：兜底确保变身（读档/延迟回调丢失时也不会卡住；startMorph 幂等）
        if (landing){
            MorphForm.startMorph(hero, MorphForm.KIND_TERMINATOR, coreLevel);
            detach();
            return true;
        }

        //提前坠落：血量低于 15%（本体 HT）
        boolean lowHp = hero.HT > 0 && hero.HP <= Math.max(1, Math.round(hero.HT * 0.15f));
        if (lowHp){
            GLog.w(Messages.get(TerminatorSummonTracker.class, "early"));
            land(hero);
            spend(TICK);
            return true;
        }

        stage++;
        if (stage == 1){
            markSquare(1);
            GLog.i(Messages.get(TerminatorSummonTracker.class, "expand3"));
        } else if (stage == 2){
            markSquare(2);
            GLog.i(Messages.get(TerminatorSummonTracker.class, "expand5"));
        } else {
            land(hero);
        }

        spend(TICK);
        return true;
    }

    /** 以 center 为心的 (2r+1)×(2r+1) 标记（r=0 时即中心格）。 */
    private void markSquare(int r){
        if (Dungeon.level == null || center < 0) return;
        int w = Dungeon.level.width();
        int cx = center % w, cy = center / w;
        for (int dy = -r; dy <= r; dy++){
            for (int dx = -r; dx <= r; dx++){
                int x = cx + dx, y = cy + dy;
                if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) continue;
                GameScene.targetedCell(c, 1f);
            }
        }
    }

    /** 坠落：范围伤害 + 坠落演出 + 延迟 0.5s 跑到玩家格 → 变身。 */
    private void land(final Hero hero){
        landing = true;

        int damageCenter = center < 0 ? hero.pos : center;

        //范围伤害：5×5 内敌对单位各 10~30 物理（不伤自身/友军）
        int w = Dungeon.level.width();
        int cx = damageCenter % w, cy = damageCenter / w;
        ArrayList<Integer> hitCells = new ArrayList<>();
        for (int dy = -2; dy <= 2; dy++){
            for (int dx = -2; dx <= 2; dx++){
                int x = cx + dx, y = cy + dy;
                if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
                int c = y * w + x;
                if (!Dungeon.level.insideMap(c)) continue;
                hitCells.add(c);
            }
        }
        for (int c : hitCells){
            Char ch = Actor.findChar(c);
            if (ch == null || !ch.isAlive() || ch == hero) continue;
            if (ch.alignment == hero.alignment) continue;
            ch.damageFromPhysicalAttack(Random.NormalIntRange(10, 30), hero);
        }

        //坠落表现
        CellEmitter.get(damageCenter).burst(SmokeParticle.FACTORY, 30);
        PixelScene.shake(6, 1f);
        Sample.INSTANCE.play(Assets.Sounds.ROCKS);
        hero.busy();

        final int level = coreLevel;
        //true = 终结者形态（RZB-YQ60 贴图）
        boolean started = MechDescentEffect.start(damageCenter, true, new Callback(){
            @Override
            public void call(){
                //机甲延迟 0.5s 后跑到玩家所在格并变身
                Actor.addDelayed(new Actor(){
                    @Override
                    public boolean act(){
                        //必须先把自己从 actor 队列摘除再返回 true：
                        //本延迟 Actor 的 time 在 addDelayed 时被固定为"当刻+0.5"，若只 return false 而不摘除，
                        //它既不 spend 也不回收，time 永不推进 → Actor.process 恒选 time 最小者，它此后永远是
                        //最早被选中的 actor，英雄的回合被它永久饿死（＝变身后无法进行任何操作、左上角一直转圈）。
                        //同项目既有写法见 items/affix/AffixCombatFuncs、items/ZhugeCrossbow。
                        Actor.remove(this);
                        Hero h = Dungeon.hero;
                        detach();
                        if (h != null && h.isAlive()){
                            MorphForm.startMorph(h, MorphForm.KIND_TERMINATOR, level);
                        }
                        return true;
                    }
                }, 0.5f);
            }
        });
        if (!started){
            //不在游戏场景（理论上不会发生）：直接变身
            detach();
            MorphForm.startMorph(hero, MorphForm.KIND_TERMINATOR, level);
        }
    }

    // ==================== 存档 ====================

    private static final String STAGE  = "tst_stage";
    private static final String LEVEL  = "tst_level";
    private static final String CENTER = "tst_center";
    private static final String LANDING= "tst_landing";

    @Override
    public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        bundle.put(STAGE, stage);
        bundle.put(LEVEL, coreLevel);
        bundle.put(CENTER, center);
        bundle.put(LANDING, landing);
    }

    @Override
    public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        stage = bundle.getInt(STAGE);
        coreLevel = bundle.getInt(LEVEL);
        center = bundle.getInt(CENTER);
        landing = bundle.contains(LANDING) && bundle.getBoolean(LANDING);
    }
}

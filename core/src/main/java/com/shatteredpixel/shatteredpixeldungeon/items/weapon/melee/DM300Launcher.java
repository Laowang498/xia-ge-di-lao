/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * DM-300 守卫机器人发射器（变身专属 5 阶武器）。
 * 支持三档弹药：鱼叉 / 火焰导弹 / 导弹发射器（仅升级核心+1的发射器拥有）。
 * 等级档位 level：0=普通（近战4~24），1=+1（近战6~28、解锁导弹发射器弹药）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DM300Launcher extends MeleeWeapon {

    public static final String AC_SWITCH = "SWITCH_MODE";
    public static final String AC_FIRE   = "FIRE";

    public static final int HARPOON_MODE = 0;
    public static final int FLAME_MODE   = 1;
    public static final int MISSILE_MODE = 2; //升级发射器（level>=1）独有

    //火焰导弹充能参数（200 回合/次，上限 1 层）
    public static final int FLAME_CHARGE_TIME = 200;
    public static final int FLAME_CHARGE_MAX  = 1;

    //鱼叉充能参数（40 回合/层，至多 2 层）
    public static final int HARPOON_CHARGE_TIME = 40;
    public static final int HARPOON_CHARGE_MAX  = 2;

    //导弹发射器充能参数（40 回合/层，至多 2 层；一次使用消耗全部2层齐射2矛）
    public static final int MISSILE_CHARGE_TIME = 40;
    public static final int MISSILE_CHARGE_MAX  = 2;

    {
        image = ItemSpriteSheet.GLAIVE; //占位贴图，后续美术替换
        tier = 5;
        levelKnown = true;
        usesTargeting = true; //宗门神器式：战斗点击/快捷栏点击直接发射当前弹种

        mode = HARPOON_MODE;
        flameProgress = 0;
        flameReady = false;
        harpoonCharge = 0;
        harpoonProgress = 0;
        missileCharge = 0;
        missileProgress = 0;
        pendingCellA = -1;
    }

    //武器等级档位：0=普通（4~24），1=+1（6~28，解锁导弹发射器）
    public int level = 0;

    //设置等级档位（变身时由 MorphForm 传入核心等级）
    public void setVariant(int lvl) {
        this.level = lvl;
    }

    //本武器不提供决斗家武技：避免出现点了没反应的无效武技按钮
    @Override
    public boolean hasDuelistAbility(){
        return false;
    }

    //盘龙决口径：近战+发射弹种的混合武器，不属于纯近战
    @Override
    public boolean isPureMelee(){
        return false;
    }

    //当前弹药模式
    public int mode = HARPOON_MODE;

    {
        //初始弹种图标（物品格右上角小图标）：必须放在 mode 声明之后（实例初始化块按文本顺序执行）
        syncIcon();
    }

    /** 物品格右上角弹种小图标：随当前弹药刷新 */
    private void syncIcon(){
        if (mode == FLAME_MODE)             icon = ItemSpriteSheet.Icons.DM300_MODE_FLAME;
        else if (mode == MISSILE_MODE)      icon = ItemSpriteSheet.Icons.DM300_MODE_MISSILE;
        else                                icon = ItemSpriteSheet.Icons.DM300_MODE_HARPOON;
    }

    //火焰导弹：进度 0..FLAME_CHARGE_TIME，满后 ready
    public int flameProgress = 0;
    public boolean flameReady = false;

    //鱼叉：层数 0..2，进度 0..HARPOON_CHARGE_TIME
    public int harpoonCharge = 0;
    public int harpoonProgress = 0;

    //导弹发射器：层数 0..2，进度 0..MISSILE_CHARGE_TIME（升级发射器独有）
    public int missileCharge = 0;
    public int missileProgress = 0;

    //两点火焰导弹的第一点暂存
    public int pendingCellA = -1;

    //变身获得武器时初始为满充能：火焰导弹满 1 层、鱼叉满 2 层、导弹满 2 层
    public void setFullCharge() {
        flameProgress = 0;
        flameReady = true;
        harpoonCharge = HARPOON_CHARGE_MAX;
        harpoonProgress = 0;
        missileCharge = MISSILE_CHARGE_MAX;
        missileProgress = 0;
    }

    //固定武器、不可升级（等级档位由变身核心决定）
    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public int STRReq(int lvl) {
        return 10; //机甲武器力量需求 10（避免变身时因力量惩罚削弱玩家命中/闪避）
    }

    @Override
    public int min(int lvl) {
        return 4 + 2 * level;   //普通 4，+1 = 6
    }

    @Override
    public int max(int lvl) {
        return 24 + 4 * level;  //普通 24，+1 = 28
    }

    @Override
    public String name() {
        String base = super.name();
        return level >= 1 ? base + " +1" : base;
    }

    //固定按档位范围，不叠加多余力量加成
    @Override
    public int damageRoll(Char owner) {
        if (owner instanceof Hero){
            return Hero.heroDamageIntRange(min(), max());
        } else {
            return Random.NormalIntRange(min(), max());
        }
    }

    @Override
    public String defaultAction() {
        return AC_FIRE; //宗门神器式：快捷栏/战斗点击默认发射当前弹种，邻近敌人仍走近战
    }

    @Override
    public String switchAction() {
        return AC_SWITCH;   //可切换弹药：快捷栏对同一槽位的第二次点击执行切换（见 QuickSlotButton）
    }

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        //变身期间武器锁定：不允许摘下
        actions.remove(KindOfWeapon.AC_UNEQUIP);
        //去掉决斗者能力
        actions.remove(MeleeWeapon.AC_ABILITY);
        if (isEquipped(hero)){
            actions.add(AC_FIRE);
            actions.add(AC_SWITCH);
        }
        return actions;
    }

    @Override
    public String actionName(String action, Hero hero) {
        if (AC_SWITCH.equals(action))   return "切换弹药";
        if (AC_FIRE.equals(action))     return "发射当前弹药";
        return super.actionName(action, hero);
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);

        if (AC_SWITCH.equals(action)){
            switchMode(hero);
        } else if (AC_FIRE.equals(action)){
            fire(hero);
        }
    }

    private void switchMode(Hero hero){
        int modeCount = (level >= 1) ? 3 : 2; //升级发射器多一档：导弹发射器
        mode = (mode + 1) % modeCount;
        switch (mode){
            case FLAME_MODE:
                GLog.i("弹药切换到：火焰导弹");
                break;
            case MISSILE_MODE:
                GLog.i("弹药切换到：导弹发射器（消耗2层充能齐射2矛）");
                break;
            default:
                GLog.i("弹药切换到：鱼叉");
                break;
        }
        syncIcon();
        updateQuickslot();
        //切换弹药不消耗回合（宗门神器式）
    }

    //发射当前弹种（宗门神器式：进入选格，按 mode 分派）
    private void fire(final Hero hero){
        if (mode == FLAME_MODE){
            fireFlame(hero);
        } else if (mode == MISSILE_MODE){
            fireMissile(hero);
        } else {
            fireHarpoon(hero);
        }
    }

    //导弹发射器：需要蓄满2层充能，向6格内地块选点，齐射2支矛（各3~15物理伤害）；使用一次消耗全部2层
    private void fireMissile(final Hero hero){
        if (missileCharge < MISSILE_CHARGE_MAX){
            GLog.w("导弹发射器尚未充能完成（需要 " + MISSILE_CHARGE_MAX + "/" + MISSILE_CHARGE_MAX + " 层）");
            return;
        }
        final DM300Launcher launcher = this;
        GameScene.selectCell(new CellSelector.Listener() {
            @Override
            public void onSelect(Integer cell) {
                if (cell == null) return;
                //范围限制：只能选6格内地块
                if (Dungeon.level.distance(hero.pos, cell) > 6){
                    GLog.w("导弹只能射向6格以内的地块");
                    hero.spendAndNext(1f);
                    return;
                }
                //消耗全部2层充能
                launcher.missileCharge = 0;
                launcher.missileProgress = 0;
                updateQuickslot();
                hero.sprite.operate(hero.pos);

                //发射2支矛：弹道视觉 + 音效
                if (hero.sprite != null && hero.sprite.parent != null){
                    Sample.INSTANCE.play(Assets.Sounds.BLAST);
                    for (int s = 0; s < 2; s++){
                        MissileSprite m = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
                        m.reset(hero.pos, cell, new ThrowingSpear(), new Callback() {
                            @Override
                            public void call() {
                                //命中落点音效
                                if (Dungeon.level.heroFOV[cell]){
                                    Sample.INSTANCE.play(Assets.Sounds.HIT);
                                }
                            }
                        });
                    }
                }

                //2支矛分别造成3~15物理伤害（落点存在敌对单位才结算）
                Char target = Actor.findChar(cell);
                if (target == null || target == hero || !target.isAlive() || target.alignment == hero.alignment){
                    GLog.i("导弹射空了！");
                } else {
                    int total = 0;
                    for (int s = 0; s < 2; s++){
                        total += Random.NormalIntRange(3, 15);
                    }
                    target.damageFromPhysicalAttack(total, launcher);
                    GLog.p("导弹齐射命中！造成 " + total + " 点物理伤害");
                }
                hero.spendAndNext(1f);
            }

            @Override
            public String prompt() {
                return "选择导弹落点（6格内）";
            }
        });
    }

    private void fireHarpoon(final Hero hero){
        if (harpoonCharge <= 0){
            GLog.w("鱼叉尚未充能完成");
            return;
        }
        final DM300Launcher launcher = this;
        GameScene.selectCell(new CellSelector.Listener() {
            @Override
            public void onSelect(Integer cell) {
                if (cell == null) return;
                Ballistica shot = new Ballistica(hero.pos, cell, Ballistica.PROJECTILE);
                Char target = Actor.findChar(shot.collisionPos);
                if (target == null || target == hero || target.alignment == hero.alignment){
                    GLog.i("鱼叉没有击中任何敌人");
                    hero.spendAndNext(1f);
                    return;
                }
                launcher.harpoonCharge--;
                updateQuickslot();
                hero.sprite.operate(hero.pos);

                //发射音效 + 弹道视觉（鱼叉）
                if (hero.sprite != null && hero.sprite.parent != null){
                    Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW);
                    MissileSprite m = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
                    m.reset(hero.pos, shot.collisionPos, new ThrowingSpear(), new Callback() {
                        @Override
                        public void call() {
                            //命中时音效
                            if (Dungeon.level.heroFOV[shot.collisionPos]){
                                Sample.INSTANCE.play(Assets.Sounds.HIT);
                            }
                        }
                    });
                }

                if (Random.Float() < 0.8f){
                    int dmg = Random.NormalIntRange(4, 10);
                    target.damageFromPhysicalAttack(dmg, launcher);
                    Buff.prolong(target, Cripple.class, 5f);
                    GLog.p("鱼叉命中！造成 " + dmg + " 点伤害并使其减速");
                } else {
                    GLog.i("鱼叉射偏了");
                }
                hero.spendAndNext(1f);
            }

            @Override
            public String prompt() {
                return "选择鱼叉目标";
            }
        });
    }

    //火焰导弹：两段选点——先选起点 A（标记"!"），自动进入终点选择，再选终点 B 释放；
    //任意时刻取消（X/其他界面操作）技能取消、充能保留；选点必须是空地（非墙非水），无距离限制
    private void fireFlame(final Hero hero){
        if (!flameReady){
            GLog.w("火焰导弹尚未充能完成");
            return;
        }
        final DM300Launcher launcher = this;
        //读档/中断续接：已有起点时补显"!"标记，直接进入终点选择
        if (launcher.pendingCellA != -1){
            showFlameMark(launcher.pendingCellA);
        }

        GameScene.selectCell(new CellSelector.Listener() {

            //成功选格后 CellSelector.select 会调 GameScene.ready() 立即以 null 回调本监听器（引擎重置），
            //用此标记把该次 null 吞掉、不当作用户取消
            boolean stepHandled = false;

            @Override
            public void onSelect(Integer cell) {
                if (cell != null){
                    //变身已结束或武器已不在手上：本次选择直接作废
                    if (hero.buff(MorphForm.class) == null || hero.belongings.weapon != launcher){
                        return;
                    }
                    //起点/终点都必须是空地（非墙非水）
                    if (Dungeon.level.solid[cell] || Dungeon.level.map[cell] == Terrain.WATER){
                        GLog.w("只能选择空地（非水面）作为火焰导弹的落点");
                        rearm();
                        return;
                    }
                    if (launcher.pendingCellA == -1){
                        //第一步：记录起点并标记"!"，下一帧自动进入终点选择
                        launcher.pendingCellA = cell;
                        showFlameMark(cell);
                        GLog.i("起点已标记，请选择终点");
                        rearm();
                    } else {
                        //第二步：释放（从起点逐渐蔓延到终点）
                        int a = launcher.pendingCellA;
                        launcher.pendingCellA = -1;
                        launcher.flameReady = false;
                        launcher.flameProgress = 0;
                        clearFlameMarkVisual();
                        updateQuickslot();
                        hero.sprite.operate(hero.pos);
                        stepHandled = true;

                        //计算路径，仅保留非墙、非水的地格（空格和非水地形）
                        Ballistica shot = new Ballistica(a, cell, Ballistica.STOP_SOLID);
                        final ArrayList<Integer> path = new ArrayList<>();
                        int endIdx = Math.min(shot.dist, shot.path.size() - 1);
                        for (int i = 0; i <= endIdx; i++){
                            int c = shot.path.get(i);
                            if (Dungeon.level.solid[c]) continue;
                            if (Dungeon.level.map[c] == Terrain.WATER) continue; //水面不点火
                            path.add(c);
                        }
                        if (path.isEmpty()){
                            GLog.w("路径上没有可点火的地块");
                            hero.spendAndNext(1f);
                            return;
                        }

                        //从 A 向 B 逐格蔓延（一次行动内）：每格由 MissileSprite 回调链逐个点燃
                        final int[] index = {0};
                        igniteNextCell(hero, path, index);
                        GLog.p("烈焰从起点逐渐蔓延！");
                        hero.spendAndNext(1f);
                    }
                } else {
                    //null 回调：吞掉引擎在成功选格后的自动重置
                    if (stepHandled){
                        stepHandled = false;
                        return;
                    }
                    //用户主动取消（X/其他界面操作）：技能取消、起点标记清除、充能保留
                    if (launcher.pendingCellA != -1){
                        launcher.pendingCellA = -1;
                        clearFlameMarkVisual();
                        GLog.i("已取消火焰导弹释放");
                    }
                }
            }

            //重新挂载本监听器。必须延迟到下一帧：本帧结束时 CellSelector.select 会调用
            //GameScene.ready() 把监听器重置为默认，嵌套/本帧内 selectCell 都会被立即清掉
            private void rearm(){
                stepHandled = true;
                final CellSelector.Listener self = this;
                Game.runOnRenderThread(new Callback() {
                    @Override
                    public void call() {
                        if (Dungeon.hero.buff(MorphForm.class) != null
                                && Dungeon.hero.belongings.weapon == launcher
                                && Dungeon.hero.ready){
                            GameScene.selectCell(self);
                        }
                    }
                });
            }

            @Override
            public String prompt() {
                return launcher.pendingCellA == -1
                        ? "选择火焰导弹起点（任意空地）"
                        : "选择火焰导弹终点（任意空地）";
            }

            //自由选格：不吸附英雄/怪物/物品，任意距离可选
            @Override
            public boolean freeTileMode() {
                return true;
            }
        });
    }

    //===== 火焰导弹起点"!"标记（场景特效） =====

    private static BitmapText flameMark = null;

    //在起点格上方显示黄色"!"标记
    private static void showFlameMark(int cell){
        clearFlameMarkVisual();
        if (PixelScene.pixelFont == null) return;
        BitmapText mark = new BitmapText("!", PixelScene.pixelFont);
        mark.scale.set(2f);
        mark.hardlight(0xFFFF00); //黄色警示
        PointF p = DungeonTilemap.tileCenterToWorld(cell);
        mark.x = p.x - mark.width() * mark.scale.x / 2;
        mark.y = p.y - mark.height() * mark.scale.y / 2 - 2;
        GameScene.effect(mark);
        flameMark = mark;
    }

    //移除"!"标记（场景切换后旧对象擦除是安全的：Group.erase 只操作自身子列表）
    private static void clearFlameMarkVisual(){
        if (flameMark != null){
            BitmapText m = flameMark;
            flameMark = null;
            m.active = false;
            m.visible = false;
            if (m.parent != null) m.parent.erase(m);
        }
    }

    //公开清理入口（变身结束时调用）：移除选点标记
    public static void clearPendingFlameSelection(){
        clearFlameMarkVisual();
    }

    //逐格点燃下一格（从 A 向 B 蔓延）：用 MissileSprite 投掷一颗火弹到该格，命中回调后点燃并递归下一格
    private void igniteNextCell(final Hero hero, final ArrayList<Integer> path, final int[] index){
        if (index[0] >= path.size()){
            //全部蔓延完毕：整体燃烧音效
            Sample.INSTANCE.play(Assets.Sounds.BURNING);
            return;
        }
        final int c = path.get(index[0]++);
        igniteCell(c);

        //投掷火弹视觉：从上一格（或英雄）飞向当前格，命中后触发下一格
        if (hero.sprite != null && hero.sprite.parent != null){
            int from = hero.pos;
            if (index[0] > 1){
                from = path.get(index[0] - 2);
            }
            MissileSprite m = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
            m.reset(from, c, new ThrowingSpear(), new Callback() {
                @Override
                public void call() {
                    //命中当前格后继续蔓延到下一格
                    igniteNextCell(hero, path, index);
                }
            });
        } else {
            //无精灵（罕见）：直接递归，不等待动画
            igniteNextCell(hero, path, index);
        }
    }

    //点燃单个地格：地面火焰 + 点燃站位单位
    private void igniteCell(int c){
        GameScene.add(Blob.seed(c, 3, Fire.class));
        Char ch = Actor.findChar(c);
        if (ch != null && ch.isAlive()){
            Buff.affect(ch, Burning.class).reignite(ch, 5f);
        }
    }

    //每回合自动为装备的发射器充能
    public static class LauncherCharger extends Buff {
        @Override
        public boolean act() {
            if (target.buff(MorphForm.class) == null){
                detach();
                return true;
            }
            Hero hero = (Hero) target;
            if (hero != null && hero.belongings.weapon instanceof DM300Launcher){
                DM300Launcher launcher = (DM300Launcher) hero.belongings.weapon;

                //火焰导弹充能
                if (!launcher.flameReady){
                    launcher.flameProgress++;
                    if (launcher.flameProgress >= FLAME_CHARGE_TIME){
                        launcher.flameProgress = FLAME_CHARGE_TIME;
                        launcher.flameReady = true;
                    }
                }

                //鱼叉充能
                if (launcher.harpoonCharge < HARPOON_CHARGE_MAX){
                    launcher.harpoonProgress++;
                    if (launcher.harpoonProgress >= HARPOON_CHARGE_TIME){
                        launcher.harpoonProgress = 0;
                        launcher.harpoonCharge++;
                    }
                } else {
                    launcher.harpoonProgress = 0;
                }

                //导弹发射器充能（仅升级发射器拥有该弹药，仍无条件蓄能）
                if (launcher.missileCharge < MISSILE_CHARGE_MAX){
                    launcher.missileProgress++;
                    if (launcher.missileProgress >= MISSILE_CHARGE_TIME){
                        launcher.missileProgress = 0;
                        launcher.missileCharge++;
                    }
                } else {
                    launcher.missileProgress = 0;
                }

                Item.updateQuickslot();
            }
            spend(TICK);
            return true;
        }
    }

    private static final String MODE             = "mode";
    private static final String FLAME_PROGRESS   = "flameProgress";
    private static final String FLAME_READY      = "flameReady";
    private static final String HARPOON_CHARGE   = "harpoonCharge";
    private static final String HARPOON_PROGRESS = "harpoonProgress";
    private static final String PENDING_A        = "pendingCellA";
    private static final String LEVEL            = "level";
    private static final String MISSILE_CHARGE   = "missileCharge";
    private static final String MISSILE_PROGRESS = "missileProgress";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(MODE, mode);
        bundle.put(FLAME_PROGRESS, flameProgress);
        bundle.put(FLAME_READY, flameReady);
        bundle.put(HARPOON_CHARGE, harpoonCharge);
        bundle.put(HARPOON_PROGRESS, harpoonProgress);
        bundle.put(PENDING_A, pendingCellA);
        bundle.put(LEVEL, level);
        bundle.put(MISSILE_CHARGE, missileCharge);
        bundle.put(MISSILE_PROGRESS, missileProgress);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        mode          = bundle.getInt(MODE);
        flameProgress = bundle.getInt(FLAME_PROGRESS);
        flameReady    = bundle.getBoolean(FLAME_READY);
        harpoonCharge = bundle.getInt(HARPOON_CHARGE);
        harpoonProgress = bundle.getInt(HARPOON_PROGRESS);
        pendingCellA  = bundle.getInt(PENDING_A);
        level         = bundle.getInt(LEVEL);
        missileCharge = bundle.getInt(MISSILE_CHARGE);
        missileProgress = bundle.getInt(MISSILE_PROGRESS);
        //读档后按当前弹药同步右上角小图标
        syncIcon();
    }

    @Override
    public int value() {
        return 0; //专属武器，无售价
    }

    //物品格状态：显示当前弹种与充能（鱼叉层数/火焰进度或就绪/导弹层数）
    @Override
    public String status() {
        if (mode == FLAME_MODE){
            return flameReady ? "火" : Math.round(this.flameProgress * 100f / FLAME_CHARGE_TIME) + "%";
        } else if (mode == MISSILE_MODE){
            return this.missileCharge + "/" + MISSILE_CHARGE_MAX;
        } else {
            return this.harpoonCharge + "/" + HARPOON_CHARGE_MAX;
        }
    }
}
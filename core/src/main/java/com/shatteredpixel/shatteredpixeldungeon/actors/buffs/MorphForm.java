/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机甲变身形（变身 buff）——支持三种形态：
 *   · GUARD（宝库守卫机器人）：机械核心驱动，DM-300 发射器，血槽 150/220，时长 100
 *   · TERMINATOR（终结者机器人）：终结者机械核心驱动，终结者钻头，血槽 150/350，时长 130
 *   · MECHA（机甲驾驶员融合机甲）：天赋主动按钮驱动，机甲爪，血槽 100+等级×3，时长 100（2026-11-27）
 * 本体不变：保留 Hero 身份 / 位置 / 精灵（HeroSprite），仅改变数值 + 武器 + 视觉提示。
 *
 * 天赋「机甲变身」选中后，两种形态时长翻倍（见 LegendTalentFuncs.legendMorphDurationFactor）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechExitEffect;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechaShiftFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DM300Launcher;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MechaClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TerminatorDrill;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

public class MorphForm extends Buff {

    // ==================== 形态 ====================
    public static final int KIND_GUARD      = 0;
    public static final int KIND_TERMINATOR = 1;
    /** 机甲驾驶员·融合机甲（天赋主动按钮，2026-11-27）。 */
    public static final int KIND_MECHA      = 2;

    //持续回合（基础值）
    public static final int DURATION_GUARD      = 100;
    public static final int DURATION_TERMINATOR = 130;
    /** 机甲形态：持续 100 回合（受传说天赋「机甲变身」时长加成）。 */
    public static final int DURATION_MECHA      = 100;

    //形态独立血槽（复用 hero.HT/HP）
    public static final int MORPH_HT       = 150;   //守卫·普通核心
    public static final int MORPH_HT_ELITE = 220;   //守卫·升级核心（19层精英守卫掉落）
    public static final int TERM_HT        = 150;   //终结者·普通核心（代替DM-300形态掉落）
    public static final int TERM_HT_PLUS   = 350;   //终结者·+1（战火第20关掉落）

    protected int timeLeft = DURATION_GUARD;
    protected int backHT;
    protected int backHP;

    //形态与核心等级：守卫(0/1)；终结者(0/1 → 150/350 血)
    protected int morphKind = KIND_GUARD;
    protected int coreLevel = 0;

    //正在播放退出演出（闪红3次），避免重复触发退出
    protected boolean dying = false;
    // 属于这一次机甲变身，不依赖进程级标记，也不串角色/存档。
    private boolean grantExitInvulnerability;
    private boolean finalizingExit;
    //低血量提示是否已弹过（每次变身只弹一次）
    protected boolean lowHpWarned = false;

    //变身前的主武器备份（可能为 null = 赤手空拳）
    protected KindOfWeapon backupWeapon = null;
    //副手武器（champion）备份，变身后隐藏以防绕过武器锁定
    protected KindOfWeapon backupSecondWep = null;

    {
        type = buffType.NEUTRAL;
        announced = true;
    }

    //是否处于变身状态
    public static boolean isActive(Hero hero){
        return hero != null && hero.buff(MorphForm.class) != null;
    }

    /**
     * 机甲变身的临时武器（DM300 发射器 / 终结者钻头 / 机甲爪）。
     * 只在 MorphForm.startMorph 中创建，脱离形态时由 doEndMorph 统一销毁，
     * 不属于玩家正常装备，禁止出售、丢弃、投掷与手动卸下。
     */
    public static boolean isTemporaryMorphWeapon(Object item){
        return item instanceof DM300Launcher || item instanceof TerminatorDrill
                || item instanceof MechaClaw;
    }

    /** 当前形态（未变身返回 -1）。 */
    public static int kindOf(Hero hero){
        if (hero == null) return -1;
        MorphForm m = hero.buff(MorphForm.class);
        return m == null ? -1 : m.morphKind;
    }

    /** 是否处于终结者形态。 */
    public static boolean isTerminator(Hero hero){
        return kindOf(hero) == KIND_TERMINATOR;
    }

    /** 是否处于机甲驾驶员融合机甲形态。 */
    public static boolean isMecha(Hero hero){
        return kindOf(hero) == KIND_MECHA;
    }

    /** 机甲剩余持续回合（自爆伤害快照用；未变身返回 0）。 */
    /** 当前形态的核心等级（未变身返回 -1）。终结者：0=普通（无闪电场），1=+1（全技能）。 */
    public static int coreLevelOf(Hero hero){
        if (hero == null) return -1;
        MorphForm m = hero.buff(MorphForm.class);
        return m == null ? -1 : m.coreLevel;
    }

    /** 当前形态剩余回合（未变身返回 0）。 */
    public static int timeLeftOf(Hero hero){
        if (hero == null) return 0;
        MorphForm m = hero.buff(MorphForm.class);
        return m == null ? 0 : m.timeLeft;
    }

    /** 变身前备份的本体武器（未变身/无备份返回 null）。机甲技能「玩家攻击力」取此面板。 */
    public static KindOfWeapon backupWeaponOf(Hero hero){
        if (hero == null) return null;
        MorphForm m = hero.buff(MorphForm.class);
        return m == null ? null : m.backupWeapon;
    }

    //启动变身的入口（由 MechCore 调用，守卫形态）
    public static void startMorph(Hero hero){
        startMorph(hero, KIND_GUARD, 0);
    }

    //启动变身的入口（守卫形态传入 level=0/1）
    public static void startMorph(Hero hero, int level){
        startMorph(hero, KIND_GUARD, level);
    }

    //启动变身的入口（通用：形态 + 核心等级）
    public static void startMorph(Hero hero, int kind, int level){
        if (hero == null || isActive(hero)) return;
        MorphForm m = Buff.affect(hero, MorphForm.class);
        m.morphKind = kind;
        m.coreLevel = level;
        m.beginMorph();
    }

    //结束变身（静态可访问，供 Hero.die 在血尽时调用以免真正死亡）
    public static void endMorph(Hero hero){
        MorphForm m = (hero == null) ? null : hero.buff(MorphForm.class);
        if (m == null) return;
        m.stopMorph();
    }

    /** 演出本身不入档；退甲若被切场或读档打断，在新场景第一次行动前补结算，不重复操作。 */
    public static void resumePendingMechaExit(Hero hero) {
        if (hero == null || hero != Dungeon.hero || Dungeon.level == null || hero.sprite == null) return;
        MorphForm m = hero.buff(MorphForm.class);
        if (m != null && m.morphKind == KIND_MECHA && m.dying) m.doEndMorph(true);
    }

    /** 形态基础时长（未计天赋翻倍）。 */
    private int baseDuration(){
        if (morphKind == KIND_TERMINATOR) return DURATION_TERMINATOR;
        if (morphKind == KIND_MECHA)      return DURATION_MECHA;
        return DURATION_GUARD;
    }

    /** 形态血槽（未计天赋）。机甲形态：100 + 玩家等级×3 + 机甲增幅等级×10（2026-11-27）。 */
    private int morphHt(){
        if (morphKind == KIND_MECHA){
            Hero hero = (Hero) target;
            int lvl = hero == null ? 0 : hero.lvl;
            return 100 + lvl * 3
                    + com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.UPGRADE_HP_PER
                    * com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.mechaUpgradeLevel(hero);
        }
        if (morphKind == KIND_TERMINATOR){
            return (coreLevel >= 1) ? TERM_HT_PLUS : TERM_HT;
        }
        return (coreLevel >= 1) ? MORPH_HT_ELITE : MORPH_HT;
    }

    //退出演出：机甲贴图闪红 3 次（间隔 0.1s），演出结束后再真正退出变身
    private void stopMorph(){
        if (dying) return;
        if (morphKind == KIND_MECHA) {
            grantExitInvulnerability = MechaTransform.mechaUpgradeLevel((Hero)target) >= MechaTransform.UPGRADE_MAX;
        }
        dying = true;

        Hero hero = (Hero) target;
        if (hero == null){
            doEndMorph();
            return;
        }

        //演出期间锁定操作（doEndMorph 内的 operate 动画播完后会解除 busy）
        hero.busy();
        if (morphKind != KIND_MECHA) Sample.INSTANCE.play(Assets.Sounds.MECH_SHUTDOWN);

        //先把本体血量还原，避免闪红演出期间 HP=0 触发重复死亡结算（doEndMorph 会再还原一次，幂等）
        hero.HT = backHT;
        hero.HP = Math.max(1, Math.min(backHP, hero.HT));

        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                final Hero h = (Hero) target;
                // 旧场景已离开时让下一次 GameScene.create 补结算，不能在其它场景提前弹宠。
                if (morphKind == KIND_MECHA && (h == null || h != Dungeon.hero
                        || h.buff(MorphForm.class) != MorphForm.this || h.sprite == null
                        || Dungeon.level == null || !(Game.scene() instanceof GameScene))) return;
                if (h != null && h.sprite != null && Game.scene() instanceof GameScene){
                    if (morphKind == KIND_MECHA) MechaShiftFx.show(h, true);
                    GameScene.effect(new MechExitEffect(h.sprite, morphKind == KIND_MECHA, new Callback() {
                        @Override
                        public void call() {
                            doEndMorph();
                        }
                    }));
                } else {
                    doEndMorph();
                }
            }
        });
    }

    //真正的变身初始化
    private void beginMorph(){
        Hero hero = (Hero) target;
        if (hero == null) return;

        backHT = hero.HT;
        backHP = hero.HP;

        //备份并替换武器
        backupWeapon = hero.belongings.weapon;
        backupSecondWep = hero.belongings.secondWep;

        hero.belongings.secondWep = null; //隐藏副手，防止绕过武器锁定

        if (morphKind == KIND_TERMINATOR){
            //终结者形态：钻头武器（档位随核心等级：0→15~25，1→10~32）
            TerminatorDrill drill = new TerminatorDrill();
            drill.setVariant(coreLevel);
            hero.belongings.weapon = drill;
            drill.activate(hero);
            //技能冷却/结算追踪器（形态存续期间挂载）
            Buff.affect(hero, TerminatorSkillTracker.class);
        } else if (morphKind == KIND_MECHA){
            //机甲驾驶员融合机甲：机甲爪（固定 10~30 + 机甲增幅，攻速1，命中闪避用玩家本体）
            MechaClaw claw = new MechaClaw();
            hero.belongings.weapon = claw;
            claw.activate(hero);
            //技能授予/机器人融合状态由 MechaTransform 主控（在 startMorph 前已处理）
        } else {            DM300Launcher launcher = new DM300Launcher();
            launcher.setVariant(coreLevel);      //升级核心=+1（近战6~28）+导弹弹药，普通核心=4~24无导弹
            launcher.setFullCharge(); //变身后武器初始为满充能（火焰满1层、鱼叉满2层、导弹满2层）
            hero.belongings.weapon = launcher;
            launcher.activate(hero);
            //每回合推进发射器充能
            Buff.affect(hero, DM300Launcher.LauncherCharger.class);
        }

        //独立血槽 + 时长（2026-11-27 结算链：基础 + 核能延长 → ×传说倍率 → 备用机甲 -25）
        float factor = LegendTalentFuncs.legendMorphDurationFactor(hero);
        int duration = baseDuration();
        if (morphKind == KIND_MECHA){
            duration += com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.nuclearDurationBonus(hero);
        }
        duration = Math.max(1, Math.round(duration * factor));
        if (morphKind == KIND_MECHA){
            com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.BackupMechaPenalty penalty
                    = hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.BackupMechaPenalty.class);
            if (penalty != null){
                penalty.detach();
                duration = Math.max(1, duration - 25);
                com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p("备用机甲：本次机甲持续时间 -25 回合");
            }
        }
        timeLeft = duration;
        hero.HT = morphHt();
        hero.HP = hero.HT;
        lowHpWarned = false;

        //变身：刷新玩家模型（HeroSprite.updateArmor 内按 Morph 形态分支）
        if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
            com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite hs =
                    (com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite;
            hs.updateArmor();
            //机甲形态：接下来的 operate 播 3 帧变身动画（单播，播完自动 ready）
            if (morphKind == KIND_MECHA){
                hs.place(hero.pos);
                hs.playMechaTransformAnim();
                Game.runOnRenderThread(() -> {
                    if (!dying && hero.sprite == hs && hero.buff(MorphForm.class) == MorphForm.this) {
                        MechaShiftFx.show(hero, false);
                    }
                });
            }
        }

        Item.updateQuickslot();
        hero.sprite.operate(hero.pos);
        GLog.p(Messages.get(MorphForm.class, onMorphMsgKey()));
    }

    /** 形态对应的消息键前缀（morph/end/name/desc 四段）。 */
    private String kindKey(){
        if (morphKind == KIND_TERMINATOR) return "term_";
        if (morphKind == KIND_MECHA)      return "mecha_";
        return "";
    }

    private String onMorphMsgKey(){
        return kindKey() + "on_morph";
    }

    //真正的变身结束逻辑
    private void doEndMorph(){
        doEndMorph(false);
    }

    private void doEndMorph(boolean resumed){
        Hero hero = (Hero) target;
        if (hero == null) return;
        // 已切换存档或旧回调晚到时，不能再次弹宠、还装、加盾。
        if (morphKind == KIND_MECHA) {
            if (finalizingExit || hero != Dungeon.hero || hero.buff(MorphForm.class) != this) return;
            finalizingExit = true;
        }

        //机甲驾驶员形态：先弹出融合的机器人（在还原本体血量之前，便于放置）
        if (morphKind == KIND_MECHA){
            MechaTransform.onMorphEnd(hero, grantExitInvulnerability);
        }

        //先移除变身 buff（必须在刷新模型之前，否则 HeroSprite.updateArmor 仍按 Morph 分支渲染成机器人）
        this.detach();

        //移除守卫形态的发射器充能推进者
        Buff.detach(hero, DM300Launcher.LauncherCharger.class);
        //移除终结者形态的技能追踪器（并清理未完成标记）
        TerminatorSkillTracker.clearAll(hero);
        Buff.detach(hero, TerminatorSkillTracker.class);

        //丢弃当前装备的形态临时武器（临时对象，不进入背包）
        if (hero.belongings.weapon instanceof DM300Launcher
                || hero.belongings.weapon instanceof TerminatorDrill
                || hero.belongings.weapon instanceof MechaClaw){
            hero.belongings.weapon = null;
        }

        //还原武器
        hero.belongings.weapon = backupWeapon;
        if (backupWeapon != null) backupWeapon.activate(hero);
        hero.belongings.secondWep = backupSecondWep;
        if (backupSecondWep != null) backupSecondWep.activate(hero);

        //还原本体血量：变身槽为独立资源，血尽/时间到一律把本体血量恢复到变身前（本体不承担变身期间伤害）
        hero.HT = backHT;
        hero.HP = Math.max(1, Math.min(backHP, hero.HT));

        //变身结束：必须用 disguise() 恢复——updateArmor() 默认路径只重建动画帧、不重设 texture，
        //直接调用会沿用机器人贴图渲染成错误切片（死亡/超时变回模型异常的根因）
        if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
            ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).disguise(hero.heroClass);
            if (morphKind == KIND_MECHA) hero.sprite.place(hero.pos);
        }

        //清理未完成的火焰导弹选点"!"标记（守卫形态专属）
        DM300Launcher.clearPendingFlameSelection();

        Item.updateQuickslot();
        if (!resumed) hero.sprite.operate(hero.pos);
        GLog.p(Messages.get(MorphForm.class, kindKey() + "on_end"));
    }

    @Override
    public boolean act() {
        //正在播放退出演出（闪红3次），不再重复结算
        if (dying){
            spend(TICK);
            return true;
        }

        Hero hero = (Hero) target;

        //血尽变回（正常情况下 Hero.die 已拦截，这里兜底）
        if (hero.HP <= 0){
            endMorph(hero);
            return true;
        }

        //血量过低提示：屏幕中央提示一次（能量不足提示见下方 timeLeft==5）
        if (!lowHpWarned && hero.HT > 0 && hero.HP <= Math.max(1, Math.round(hero.HT * 0.15f))){
            lowHpWarned = true;
            Game.runOnRenderThread(new Callback() {
                @Override
                public void call() {
                    GameScene.showMechDepletedWarning();
                }
            });
        }

        timeLeft--;

        //结束前5回合：屏幕中央提示"能量将耗尽"（淡红横线 + 大字闪烁3次）
        if (timeLeft == 5){
            Game.runOnRenderThread(new Callback() {
                @Override
                public void call() {
                    GameScene.showMechDepletedWarning();
                }
            });
        }

        if (timeLeft <= 0){
            endMorph(hero);
            return true;
        }

        spend(TICK);
        return true;
    }

    @Override
    public int icon() {
        return BuffIndicator.ARMOR;
    }

    //状态栏（桌面大图标）显示剩余回合数：Buff 默认返回空串 -> 图标不显示数字
    @Override
    public String iconTextDisplay() {
        return Integer.toString(Math.max(0, timeLeft));
    }

    @Override
    public String name() {
        return Messages.get(MorphForm.class, kindKey() + "name");
    }

    @Override
    public String desc() {
        return Messages.get(MorphForm.class, kindKey() + "desc");
    }

    private static final String EXIT_PENDING = "mecha_exit_pending";
    private static final String EXIT_INVULN = "mecha_exit_invuln";
    private static final String TIME_LEFT     = "timeLeft";
    private static final String BACK_HT       = "backHT";
    private static final String BACK_HP       = "backHP";
    private static final String BACKUP_WEAPON = "backupWeapon";
    private static final String BACKUP_SECOND = "backupSecondWep";
    private static final String LEVEL         = "level";
    private static final String MORPH_KIND    = "morphKind";
    private static final String LOW_HP_WARNED = "lowHpWarned";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(TIME_LEFT, timeLeft);
        bundle.put(BACK_HT, backHT);
        bundle.put(BACK_HP, backHP);
        //null 的 weapon 不写入（避免空 Bundlable 存档异常）
        if (backupWeapon != null) bundle.put(BACKUP_WEAPON, backupWeapon);
        if (backupSecondWep != null) bundle.put(BACKUP_SECOND, backupSecondWep);
        bundle.put(LEVEL, coreLevel);
        bundle.put(MORPH_KIND, morphKind);
        bundle.put(LOW_HP_WARNED, lowHpWarned);
        if (morphKind == KIND_MECHA && dying) {
            bundle.put(EXIT_PENDING, true);
            bundle.put(EXIT_INVULN, grantExitInvulnerability);
        }
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        timeLeft     = bundle.getInt(TIME_LEFT);
        backHT       = bundle.getInt(BACK_HT);
        backHP       = bundle.getInt(BACK_HP);
        backupWeapon = bundle.contains(BACKUP_WEAPON) ? (KindOfWeapon) bundle.get(BACKUP_WEAPON) : null;
        backupSecondWep = bundle.contains(BACKUP_SECOND) ? (KindOfWeapon) bundle.get(BACKUP_SECOND) : null;
        coreLevel    = bundle.getInt(LEVEL);
        morphKind    = bundle.contains(MORPH_KIND) ? bundle.getInt(MORPH_KIND) : KIND_GUARD;
        dying = morphKind == KIND_MECHA && bundle.contains(EXIT_PENDING) && bundle.getBoolean(EXIT_PENDING);
        grantExitInvulnerability = dying && bundle.contains(EXIT_INVULN) && bundle.getBoolean(EXIT_INVULN);
        lowHpWarned  = bundle.contains(LOW_HP_WARNED) && bundle.getBoolean(LOW_HP_WARNED);
    }
}

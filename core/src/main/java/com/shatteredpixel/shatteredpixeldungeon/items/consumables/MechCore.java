/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 机械核心｜宝库守卫机器人的必掉物。右键（使用）触发"变身为守卫机器人"。
 * 贴图暂用 IRON_KEY 占位，图标/src 后续美术替换。
 * 等级 0 = 普通核心（19层以前守卫掉落）：变身 150 血、发射器 4~24、无导弹弹药；
 * 等级 1 = 升级核心（仅19层精英守卫掉落）：变身 220 血、DM-300发射器+1（6~28）、可切换导弹发射器弹药。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.consumables;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechDescentEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class MechCore extends Item {

    public static final String AC_USE = "USE";
    /** 升级机甲（机甲增幅天赋：消耗 1 个任意变身钥匙，2026-11-27）。 */
    public static final String AC_UPGRADE_MECHA = "UPGRADE_MECHA";

    //核心等级：0=普通，1=升级（19层精英守卫掉落，变身属性更高）
    public int level = 0;

    {
        stackable = true;
        image = ItemSpriteSheet.IRON_KEY;
        defaultAction = AC_USE;
    }

    public void setLevel(int lvl) {
        this.level = lvl;
    }

    public int getLevel() {
        return level;
    }

    //同类判定：仅同等级核心可堆叠
    @Override
    public boolean isSimilar(Item item) {
        return super.isSimilar(item) && ((MechCore) item).level == level;
    }

    @Override
    public boolean isUpgradable() {
        return false;
    }

    @Override
    public boolean isIdentified() {
        return true;
    }

    @Override
    public String name() {
        String base = super.name();
        return level >= 1 ? base + " +1" : base;
    }

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        actions.add(AC_USE);
        //机甲增幅：机甲驾驶员点了天赋且机甲未满级时显示「升级机甲」动作
        if (hero != null && com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.canUpgradeMecha(hero)){
            actions.add(AC_UPGRADE_MECHA);
        }
        return actions;
    }

    @Override
    public String actionName(String action, Hero hero) {
        if (AC_USE.equals(action)){
            return "使用";
        }
        if (AC_UPGRADE_MECHA.equals(action)){
            return "升级机甲";
        }
        return super.actionName(action, hero);
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);

        if (AC_UPGRADE_MECHA.equals(action)){
            //升级机甲：消耗本核心（任意等级均可），不触发变身
            if (!com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.canUpgradeMecha(hero)){
                GLog.w("当前无法升级机甲");
                return;
            }
            detach(hero.belongings.backpack);
            com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.doUpgradeMecha(hero);
            return;
        }

        if (AC_USE.equals(action)){

            //变怪物挑战：形态已锁定，与机器人变身互斥，禁用机械核心（拒绝+提示；T11/DESIGN §10）
            if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks.blockMorphCore(hero)){
                GLog.w("变怪物挑战：形态已锁定，无法使用机械核心");
                return;
            }

            if (MorphForm.isActive(hero)){
                GLog.w("你已处于机器人变身状态");
                return;
            }

            //从背包消耗一个机械核心
            detach(hero.belongings.backpack);

            hero.spend(1f);
            hero.busy();
            hero.sprite.operate(hero.pos);

            GLog.p(level >= 1 ? "升级机械核心启动：正在变身为强化守卫机器人！" : "机械核心启动：正在变身为守卫机器人！");

            //机甲从地图上方降临到玩家所在格，落地后再真正变身
            final int morphLevel = level;
            //false = 宝库守卫形态（DM-300 贴图）
            boolean started = MechDescentEffect.start(hero.pos, false, new Callback() {
                @Override
                public void call() {
                    MorphForm.startMorph(hero, morphLevel);
                }
            });
            if (!started){
                MorphForm.startMorph(hero, morphLevel);
            }
        }
    }

    @Override
    public String info() {
        String info = super.info();
        if (level >= 1){
            info += "\n\n这是一枚经过强化的升级机械核心。使用后你将临时变身为强化守卫机器人：独立血槽220、DM-300发射器+1（近战6~28），并额外解锁「导弹发射器」弹药（充能2层，向6格内地块齐射2支矛，各造成3~15物理伤害）。";
        } else {
            info += "\n\n使用后你将临时变身为宝库守卫机器人：拥有独立血槽150、DM-300发射器（近战4~24），持续100回合。";
        }
        return info;
    }

    private static final String LEVEL = "level";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(LEVEL, level);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        level = bundle.getInt(LEVEL);
    }
}
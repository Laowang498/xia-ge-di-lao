/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者机械核心｜终结者BOSS的掉落物。右键（使用）触发"机甲降临→变身为终结者机器人"。
 * 图标暂用 IRON_KEY 占位，正式图标待美术审核后替换。
 *
 * 等级 0 = 普通核心（代替 DM-300 生成的终结者掉落）：变身 150 血、攻击 15~25、无「闪电场」技能；
 * 等级 1 = 升级核心「+1」（战火第20关终结者掉落）：变身 350 血、攻击 10~32、拥有全部 4 技能。
 * 两档的攻/血差异由终结者钻头的档位（TerminatorDrill.setVariant）与 MorphForm 的形态血槽共同体现。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.consumables;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TerminatorSummonTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class TerminatorCore extends Item {

    public static final String AC_USE = "USE";
    /** 升级机甲（机甲增幅天赋：消耗 1 个任意变身钥匙，2026-11-27）。 */
    public static final String AC_UPGRADE_MECHA = "UPGRADE_MECHA";

    //核心等级：0=普通（代替DM-300掉落），1=+1（战火第20关掉落）
    public int level = 0;

    {
        stackable = true;
        image = ItemSpriteSheet.IRON_KEY;   //占位贴图，正式图标待美术替换
        defaultAction = AC_USE;
    }

    public void setLevel(int lvl){
        this.level = lvl;
    }

    public int getLevel(){
        return level;
    }

    //同类判定：仅同等级核心可堆叠
    @Override
    public boolean isSimilar(Item item){
        return super.isSimilar(item) && ((TerminatorCore) item).level == level;
    }

    @Override
    public boolean isUpgradable(){
        return false;
    }

    @Override
    public boolean isIdentified(){
        return true;
    }

    @Override
    public String name(){
        String base = super.name();
        return level >= 1 ? base + " +1" : base;
    }

    @Override
    public ArrayList<String> actions(Hero hero){
        ArrayList<String> actions = super.actions(hero);
        actions.add(AC_USE);
        //机甲增幅：机甲驾驶员点了天赋且机甲未满级时显示「升级机甲」动作（2026-11-27）
        if (hero != null && com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.canUpgradeMecha(hero)){
            actions.add(AC_UPGRADE_MECHA);
        }
        return actions;
    }

    @Override
    public String actionName(String action, Hero hero){
        if (AC_USE.equals(action)){
            return "使用";
        }
        if (AC_UPGRADE_MECHA.equals(action)){
            return "升级机甲";
        }
        return super.actionName(action, hero);
    }

    @Override
    public void execute(Hero hero, String action){
        super.execute(hero, action);

        //升级机甲：消耗本核心（任意等级均可），不触发变身（2026-11-27）
        if (AC_UPGRADE_MECHA.equals(action)){
            if (!com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.canUpgradeMecha(hero)){
                GLog.w("当前无法升级机甲");
                return;
            }
            detach(hero.belongings.backpack);
            com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.doUpgradeMecha(hero);
            return;
        }

        if (AC_USE.equals(action)){

            //变怪物挑战：形态已锁定，与机器人变身互斥，禁用机械核心（与 MechCore 同口径）
            if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks.blockMorphCore(hero)){
                GLog.w("变怪物挑战：形态已锁定，无法使用机械核心");
                return;
            }

            if (MorphForm.isActive(hero)){
                GLog.w("你已处于机器人变身状态");
                return;
            }

            if (TerminatorSummonTracker.pending(hero)){
                GLog.w("终结者机甲正在降临中");
                return;
            }

            //从背包消耗一个核心
            detach(hero.belongings.backpack);

            hero.spend(1f);

            GLog.p(level >= 1
                    ? "升级终结者核心启动：机甲正在锁定你的位置！"
                    : "终结者核心启动：机甲正在锁定你的位置！");

            //多回合坠落演出（标记 1 格 → 3×3 → 5×5 → 坠落），落地后变身
            TerminatorSummonTracker.begin(hero, level);
        }
    }

    @Override
    public String info(){
        String info = super.info();
        if (level >= 1){
            info += "\n\n这是一枚经过强化的终结者机械核心。使用后你将临时变身为终结者机器人：独立血槽350、"
                    + "终结者钻头（近战10~32），并解锁全部四个技能（炸弹小人 / 闪电场 / 死亡冲撞 / 跳频闪电）。\n\n"
                    + "使用后机甲并不会立刻降临：先在原地锁定 1 格，随后逐回合扩大到 3×3、5×5，"
                    + "最后机甲坠落，对范围内敌人造成 10~30 点物理伤害。";
        } else {
            info += "\n\n使用后你将临时变身为终结者机器人：独立血槽150、终结者钻头（近战15~25），"
                    + "可使用三个技能（炸弹小人 / 死亡冲撞 / 跳频闪电，不含闪电场）。\n\n"
                    + "使用后机甲并不会立刻降临：先在原地锁定 1 格，随后逐回合扩大到 3×3、5×5，"
                    + "最后机甲坠落，对范围内敌人造成 10~30 点物理伤害。";
        }
        return info;
    }

    private static final String LEVEL = "level";

    @Override
    public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        bundle.put(LEVEL, level);
    }

    @Override
    public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        level = bundle.getInt(LEVEL);
    }
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 终结者钻头｜终结者变身的专属 5 阶近战武器（临时武器：变身期间装备，变身结束丢弃）。
 *
 *   · 档位 variant（由核心等级决定）：
 *       0 = 普通核心 → 近战 15~25
 *       1 = 升级核心(+1) → 近战 10~32
 *   · 力量需求 11；不可升级、不进入掉落池/商店。
 *   · 快捷栏/背包点击 → 打开技能窗（WndTerminatorSkills）：炸弹小人 / 闪电场 / 死亡冲撞 / 跳频闪电。
 *   · 图标暂用 GLAIVE 占位，正式图标待美术审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTerminatorSkills;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TerminatorDrill extends MeleeWeapon {

    public static final String AC_CAST = "CAST";

    //武器档位：0=普通（15~25），1=+1（10~32）
    public int variant = 1;

    {
        image = ItemSpriteSheet.GLAIVE;   //占位贴图，正式图标待美术替换
        tier = 5;
        levelKnown = true;
        usesTargeting = false;
    }

    /** 设置档位（变身时由 MorphForm 传入核心等级）。 */
    public void setVariant(int v){
        this.variant = v;
    }

    //本武器不提供决斗家武技：避免出现点了没反应的无效武技按钮
    @Override
    public boolean hasDuelistAbility(){
        return false;
    }

    @Override
    public boolean isUpgradable(){
        return false;
    }

    @Override
    public int STRReq(int lvl){
        return 11;   //力量需求 11
    }

    @Override
    public int min(int lvl){
        return variant >= 1 ? 10 : 15;
    }

    @Override
    public int max(int lvl){
        return variant >= 1 ? 32 : 25;
    }

    @Override
    public String name(){
        return super.name();
    }

    @Override
    public int damageRoll(Char owner){
        if (owner instanceof Hero){
            return Hero.heroDamageIntRange(min(), max());
        } else {
            return Random.NormalIntRange(min(), max());
        }
    }

    @Override
    public String defaultAction(){
        return AC_CAST;   //快捷栏/背包点击 = 打开技能窗
    }

    @Override
    public ArrayList<String> actions(Hero hero){
        ArrayList<String> actions = super.actions(hero);
        //变身期间武器锁定：不允许摘下
        actions.remove(KindOfWeapon.AC_UNEQUIP);
        //去掉决斗者能力
        actions.remove(MeleeWeapon.AC_ABILITY);
        //盘龙决：变身临时武器同样锁定，不提供（2026-11-11）
        actions.remove(MeleeWeapon.AC_PANLONG);
        if (isEquipped(hero)){
            actions.add(AC_CAST);
        }
        return actions;
    }

    @Override
    public String actionName(String action, Hero hero){
        if (AC_CAST.equals(action)){
            return "释放终结者技能";
        }
        return super.actionName(action, hero);
    }

    @Override
    public void execute(Hero hero, String action){
        super.execute(hero, action);

        if (AC_CAST.equals(action)){
            GameScene.show(new WndTerminatorSkills(hero, this, false));
        }
    }

    private static final String VARIANT = "variant";

    @Override
    public void storeInBundle(Bundle bundle){
        super.storeInBundle(bundle);
        bundle.put(VARIANT, variant);
    }

    @Override
    public void restoreFromBundle(Bundle bundle){
        super.restoreFromBundle(bundle);
        variant = bundle.contains(VARIANT) ? bundle.getInt(VARIANT) : 1;
    }
}

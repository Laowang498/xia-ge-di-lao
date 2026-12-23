package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DungeonChessCrystalSprite;

/**
 * 地牢之弈的红色水晶（敌方基地）。
 *
 * 固定 1000 HP、不可移动、不参与引擎的伤害/掉落流程：
 * 战斗结算由 DungeonChessBattle 直接处理，这里只负责“站在棋盘上”和撑住精灵。
 */
public class DungeonChessCrystal extends Mob {

    {
        spriteClass = DungeonChessCrystalSprite.class;
        HT = DungeonChessMode.CRYSTAL_MAX_HP;
        HP = HT;
        defenseSkill = 0;
        EXP = 0;
        maxLvl = -1;
        state = PASSIVE;
    }

    public DungeonChessCrystal() {
        chessSide = 2;
    }

    @Override
    public boolean act() {
        spend(Actor.TICK);
        return true;
    }

    @Override
    public int defenseSkill(Char enemy) {
        return 0;
    }

    @Override
    public String description() {
        return "地牢之弈的红色水晶（敌方基地），1000 点生命。每回合向最近的玩家单位发射激光。";
    }
}

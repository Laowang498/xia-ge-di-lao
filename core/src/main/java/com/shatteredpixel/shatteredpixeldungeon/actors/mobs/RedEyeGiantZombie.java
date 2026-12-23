/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 红眼巨人僵尸（RedEyeGiantZombie）：巨人僵尸的红眼变种。
 * - 与普通版共享全部行为(普攻蓄力砸/践踏/一次性扔僵尸)，仅数值与配色不同：
 *   生命与攻击翻倍(生命200、攻击20~44)，眼睛和皮肤略红。
 * - 独立刷怪，概率低于普通版(破败城市2%/监狱1%)，与普通版共享"全局仅2个"巨人之心掉落上限。
 * 帧布局与 GiantZombie 一致（480x24，24x24/帧，20帧），配色镜像调整。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RedEyeGiantZombieSprite;
import com.watabou.utils.Random;

public class RedEyeGiantZombie extends GiantZombie {

    {
        //子类初始化块在父类之后执行, 覆盖生命与精灵
        HP = HT = 200;
        spriteClass = RedEyeGiantZombieSprite.class;
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange( 20, 44 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 15;
    }
}

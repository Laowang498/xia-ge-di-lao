package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

/**
 * 旧版矿车骑行 Buff 的兼容占位。
 *
 * 1.2.48 上一版把骑行状态存在这个 Buff 上；新实现已改为矿车自身驱动 + DeathCaveRideLock。
 * 保留这个空 Buff 只用于旧存档读档时不因类缺失而报错，首次 act 立即自行移除。
 */
@Deprecated
public class DeathCaveRide extends Buff {

    {
        type = buffType.NEUTRAL;
        announced = false;
    }

    @Override
    public boolean act() {
        detach();
        return true;
    }

    @Override
    public String desc() {
        return "旧版矿车骑行状态，正在清理。";
    }
}

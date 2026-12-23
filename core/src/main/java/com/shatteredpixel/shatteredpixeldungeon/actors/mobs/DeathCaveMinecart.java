package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveRideLock;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveMinecartSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 死亡洞窟矿车：点击后英雄站上矿车，矿车在一个回合内沿铁轨连续驶到终点。
 *
 * 移动由矿车自身的 act() 驱动；Actor 线程会等待矿车精灵的移动补间结束再走下一格，
 * 因此画面是连续的逐格动画，而不是每按一次键才动一格。
 * 骑行期间英雄被 DeathCaveRideLock 锁住，无法移动/操作，并与矿车保持同一格。
 */
public class DeathCaveMinecart extends Mob {

    private static final String ROUTE = "death_cart_route";
    private static final String HP_KEY = "death_cart_hp";
    private static final String RIDING = "death_cart_riding";
    private static final String RIDE_ROUTE = "death_cart_ride_route";
    private static final String RIDE_INDEX = "death_cart_ride_index";
    private static final String RIDER_ID = "death_cart_rider_id";

    public int[] route = new int[0];

    private boolean riding = false;
    private int[] rideRoute = new int[0];
    private int rideIndex = 0;
    private int riderId = -1;

    {
        spriteClass = DeathCaveMinecartSprite.class;
        HP = HT = 12;
        EXP = 0;
        alignment = Alignment.NEUTRAL;
        state = PASSIVE;
        properties.add(Property.IMMOVABLE);

        //与训练木偶同口径（2026-12-01 玩家口径）：矿车是固定设施，不接受任何卷轴/Buff 影响。
        //狂乱/恐惧/魅惑/睡眠/麻痹/冰冻/减速/定身/致盲等一律挡在接收端（Buff.attachTo 通用拦截），
        //避免恐惧卷轴把矿车赶走、催眠卷轴让矿车停下等"卷轴能操控矿车"的问题。
        //刻意不加 Property.STATIC：那会连带影响连锁/传送等选中逻辑，矿车仍需被正常点击交互。
        immunities.add(Amok.class);
        immunities.add(Terror.class);
        immunities.add(Dread.class);
        immunities.add(Charm.class);
        immunities.add(Sleep.class);
        immunities.add(Paralysis.class);
        immunities.add(Frost.class);
        immunities.add(Chill.class);
        immunities.add(Slow.class);
        immunities.add(Speed.class);
        immunities.add(Vertigo.class);
        immunities.add(Roots.class);
        immunities.add(Daze.class);
        immunities.add(Blindness.class);
        immunities.add(Cripple.class);
    }

    /** 矿车免疫一切 Buff/状态效果（覆盖所有卷轴施加的控制、增益与减益），照常承受直接伤害。 */
    @Override
    public boolean isImmune(Class effect) {
        return (effect != null && Buff.class.isAssignableFrom(effect)) || super.isImmune(effect);
    }

    public boolean isRiding() {
        return riding;
    }

    @Override
    public boolean interact(Char c) {
        if (riding) return true;
        if (!(c instanceof Hero) || c != Dungeon.hero || route == null || route.length < 2) return true;
        if (!Dungeon.hero.isAlive()) return true;
        if (Dungeon.hero.buff(DeathCaveRideLock.class) != null) return true;
        if (Dungeon.level instanceof DeathCavesLevel
                && !((DeathCavesLevel) Dungeon.level).hasRail(pos)) {
            GLog.w("矿车下方没有铁轨，无法启动。");
            return true;
        }
        int[] ride = rideRouteFrom(pos);
        if (ride == null) {
            GLog.w("矿车不在铁轨上，无法启动。");
            return true;
        }

        riding = true;
        rideRoute = ride;
        rideIndex = 0;
        riderId = Dungeon.hero.id();

        //英雄站上矿车（同一格），而不是跟在矿车旁边
        Dungeon.hero.pos = pos;
        if (Dungeon.hero.sprite != null) Dungeon.hero.sprite.place(pos);
        DeathCaveRideLock lock = Buff.affect(Dungeon.hero, DeathCaveRideLock.class);
        lock.setCartId(id());

        //整段骑行是一回合内的连续动画：缩短移动补间，让逐格位移足够快
        CharSprite.setMoveInterval(0.03f);
        Dungeon.hero.spend(1f);
        GLog.i("矿车启动，沿铁轨疾驰。");
        Dungeon.observe();
        return true;
    }

    @Override
    public boolean act() {
        if (!riding) {
            return super.act();
        }
        Hero hero = Dungeon.hero;
        if (hero == null || !hero.isAlive() || (riderId != -1 && hero.id() != riderId)) {
            finishRide(null);
            return true;
        }
        //读档续骑时也保持快速补间
        CharSprite.setMoveInterval(0.03f);
        if (rideRoute == null || rideRoute.length < 2 || rideIndex >= rideRoute.length - 1) {
            finishRide("矿车抵达矿尾点。");
            return true;
        }

        int from = rideRoute[rideIndex];
        int to = rideRoute[rideIndex + 1];
        if (from < 0 || from >= Dungeon.level.length()
                || to < 0 || to >= Dungeon.level.length()
                || !Dungeon.level.passable[to] || Dungeon.level.pit[to]) {
            finishRide("铁轨被阻塞，矿车停下了。");
            return true;
        }
        if (Dungeon.level instanceof DeathCavesLevel
                && !((DeathCavesLevel) Dungeon.level).hasRail(to)) {
            finishRide("前方铁轨已被破坏，矿车停下了。");
            return true;
        }

        //先结算目标格敌人，再让矿车驶入
        Char blocker = Actor.findChar(to);
        if (blocker != null && blocker != this && blocker != hero) {
            if (blocker instanceof Mob && blocker.alignment == Alignment.ENEMY) {
                hitByCart((Mob) blocker, from, to);
                blocker = Actor.findChar(to);
            }
            if (blocker != null && blocker != this && blocker != hero) {
                finishRide("矿车被挡住了。");
                return true;
            }
        }

        //英雄与矿车同格移动，两个精灵同时播放补间
        pos = to;
        if (sprite != null) sprite.move(from, to);
        hero.pos = to;
        if (hero.sprite != null) hero.sprite.move(from, to);

        rideIndex++;
        Dungeon.observe();

        if (rideIndex >= rideRoute.length - 1) {
            finishRide("矿车抵达矿尾点。");
        } else {
            //实际节奏由“等待矿车精灵移动补间结束”控制；只推进极小游戏时间，
            //让整段骑行落在英雄这一回合内，而不是每格都让世界多走一回合。
            spend(0.001f);
        }
        return true;
    }

    /** 矿车撞击：10~20 物理伤害 + 沿行进方向 1 格击退 + 1 回合麻痹。 */
    private void hitByCart(Mob enemy, int from, int to) {
        int dmg = Random.NormalIntRange(10, 20);
        enemy.damage(dmg, this);
        if (!enemy.isAlive()) {
            return;
        }
        int dest = enemy.pos + (to - from);
        if (dest >= 0 && dest < Dungeon.level.length()
                && Dungeon.level.passable[dest] && !Dungeon.level.pit[dest]
                && Actor.findChar(dest) == null) {
            int old = enemy.pos;
            enemy.pos = dest;
            if (enemy.sprite != null) enemy.sprite.move(old, dest);
        }
        Buff.affect(enemy, Paralysis.class, 1f);
        if (Dungeon.level.heroFOV != null && to < Dungeon.level.heroFOV.length && Dungeon.level.heroFOV[to]) {
            GLog.i("矿车撞飞了" + enemy.name() + "！");
        }
    }

    private void finishRide(String message) {
        riding = false;
        rideRoute = new int[0];
        rideIndex = 0;
        riderId = -1;
        CharSprite.setMoveInterval(CharSprite.DEFAULT_MOVE_INTERVAL);

        Hero hero = Dungeon.hero;
        if (hero != null) {
            DeathCaveRideLock lock = hero.buff(DeathCaveRideLock.class);
            if (lock != null) lock.detach();
            hero.pos = pos;
            if (hero.sprite != null) hero.sprite.place(pos);
        }
        if (message != null) GLog.i(message);
        Dungeon.observe();
    }

    /** 从矿车当前格出发：在终点则反向，在中途则朝剩余格数更多的一端继续。 */
    private int[] rideRouteFrom(int fromCell) {
        int index = -1;
        for (int i = 0; i < route.length; i++) {
            if (route[i] == fromCell) {
                index = i;
                break;
            }
        }
        if (index < 0) return null;
        int last = route.length - 1;
        if (index == 0) return route.clone();
        if (index == last) return reversed(route);
        if (last - index >= index) {
            int[] r = new int[last - index + 1];
            System.arraycopy(route, index, r, 0, r.length);
            return r;
        } else {
            int[] r = new int[index + 1];
            for (int i = 0; i < r.length; i++) r[i] = route[index - i];
            return r;
        }
    }

    private int[] reversed(int[] src) {
        int[] r = new int[src.length];
        for (int i = 0; i < r.length; i++) r[i] = src[src.length - 1 - i];
        return r;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ROUTE, route);
        bundle.put(HP_KEY, HP);
        bundle.put(RIDING, riding);
        bundle.put(RIDE_ROUTE, rideRoute);
        bundle.put(RIDE_INDEX, rideIndex);
        bundle.put(RIDER_ID, riderId);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        route = bundle.contains(ROUTE) ? bundle.getIntArray(ROUTE) : new int[0];
        HP = bundle.contains(HP_KEY) ? bundle.getInt(HP_KEY) : HP;
        riding = bundle.contains(RIDING) && bundle.getBoolean(RIDING);
        rideRoute = bundle.contains(RIDE_ROUTE) ? bundle.getIntArray(RIDE_ROUTE) : new int[0];
        rideIndex = bundle.contains(RIDE_INDEX) ? bundle.getInt(RIDE_INDEX) : 0;
        riderId = bundle.contains(RIDER_ID) ? bundle.getInt(RIDER_ID) : -1;
        //旧档/异常状态兜底：骑行路线与当前位置对不上时放弃骑行，交给 RideLock 自行解除
        if (riding && (rideRoute == null || rideRoute.length < 2
                || rideIndex < 0 || rideIndex >= rideRoute.length
                || rideRoute[rideIndex] != pos)) {
            riding = false;
            rideRoute = new int[0];
            rideIndex = 0;
            riderId = -1;
        }
    }
}

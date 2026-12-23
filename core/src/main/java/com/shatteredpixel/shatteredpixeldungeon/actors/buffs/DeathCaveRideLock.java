package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMinecart;
import com.watabou.utils.Bundle;

/**
 * 矿车骑行锁定：骑行期间让英雄无法移动/操作。
 *
 * 不显示麻痹图标（announced=false），只借用 Char.paralysed 的输入封锁；
 * 矿车结束骑行或消失时自动解除，避免读档后永久锁死。
 */
public class DeathCaveRideLock extends Buff {

    private static final String CART_ID = "death_ride_lock_cart";
    private int cartId = -1;
    private boolean applied = false;

    {
        type = buffType.NEUTRAL;
        announced = false;
    }

    public void setCartId(int cartId) {
        this.cartId = cartId;
    }

    @Override
    public boolean attachTo(Char target) {
        if (super.attachTo(target)) {
            target.paralysed++;
            applied = true;
            return true;
        }
        return false;
    }

    @Override
    public void detach() {
        if (applied) {
            if (target != null) target.paralysed--;
            applied = false;
        }
        super.detach();
    }

    @Override
    public boolean act() {
        Actor cart = Actor.findById(cartId);
        if (!(cart instanceof DeathCaveMinecart) || !((DeathCaveMinecart) cart).isRiding()) {
            detach();
            return true;
        }
        spend(TICK);
        return true;
    }

    @Override
    public String desc() {
        return "矿车骑行中，无法移动。";
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(CART_ID, cartId);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        cartId = bundle.contains(CART_ID) ? bundle.getInt(CART_ID) : -1;
    }
}

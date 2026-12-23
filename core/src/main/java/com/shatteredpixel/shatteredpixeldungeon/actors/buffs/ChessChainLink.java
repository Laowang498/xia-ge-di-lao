package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class ChessChainLink extends FlavourBuff {

    public static final float DURATION = 5f;
    public static final float INITIAL_COOLDOWN = 5f;
    public static final float CAST_COOLDOWN = 15f;

    private static final ThreadLocal<ChessChainLink> RECEIVING = new ThreadLocal<>();
    private int partnerId = -1;
    private Object transferredSource;

    {
        type = buffType.NEGATIVE;
    }

    public static boolean connect(Char first, Char second) {
        if (first == second || first.buff(ChessChainLink.class) != null
                || second.buff(ChessChainLink.class) != null) return false;
        ChessChainLink firstLink = new ChessChainLink();
        ChessChainLink secondLink = new ChessChainLink();
        if (!firstLink.attachTo(first)) return false;
        if (!secondLink.attachTo(second)) {
            firstLink.detach();
            return false;
        }
        firstLink.partnerId = second.id();
        secondLink.partnerId = first.id();
        firstLink.postpone(DURATION);
        secondLink.postpone(DURATION);
        showChain(first, second);
        return true;
    }

    private static void showChain(Char first, Char second) {
        if (first.sprite != null && second.sprite != null && first.sprite.parent != null) {
            first.sprite.parent.add(new Chains(first.sprite.center(), second.sprite.center(), Effects.Type.CHAIN, null));
        }
    }

    private ChessChainLink partnerLink() {
        Actor partner = partnerId < 0 ? null : Actor.findById(partnerId);
        if (!(partner instanceof Char)) return null;
        ChessChainLink link = ((Char) partner).buff(ChessChainLink.class);
        return link != null && link.partnerId == target.id() ? link : null;
    }

    @Override
    public void detach() {
        ChessChainLink other = partnerLink();
        partnerId = -1;
        Buff.detach(target, TransferCooldown.class);
        super.detach();
        if (other != null) {
            other.partnerId = -1;
            other.detach();
        }
    }

    public static void onHpLost(Char victim, int damage, Object source) {
        if (damage <= 0 || RECEIVING.get() != null
                || DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        ChessChainLink link = victim.buff(ChessChainLink.class);
        if (link == null || victim.buff(TransferCooldown.class) != null || !eligibleDamage(source)) return;
        ChessChainLink other = link.partnerLink();
        if (other == null || !other.target.isAlive() || other.target.buff(TransferCooldown.class) != null) return;
        Buff.prolong(victim, TransferCooldown.class, TICK);
        Buff.prolong(other.target, TransferCooldown.class, TICK);
        showChain(victim, other.target);
        other.transferredSource = source;
        RECEIVING.set(other);
        try {
            other.target.damage(damage, source);
        } finally {
            other.transferredSource = null;
            RECEIVING.remove();
        }
    }

    /** The transfer has already been authorized by the active link. Keep its original damage type. */
    public static boolean allowsTransfer(Char victim, Object source) {
        ChessChainLink transfer = RECEIVING.get();
        return transfer != null && transfer.target == victim && transfer.transferredSource == source;
    }

    private static boolean eligibleDamage(Object source) {
        return source instanceof Burning || source instanceof Fire
                || source instanceof Poison || source instanceof ToxicGas
                || source instanceof Electricity || source instanceof ElectricField
                || source instanceof DM100.LightningBolt || source instanceof Shocking
                || source instanceof DeathCaveMagicBot.MagicBolt || BossAffixFuncs.isMagicDamageSrc(source);
    }

    @Override
    public int icon() {
        return BuffIndicator.CORRUPT;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("partner", partnerId);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        partnerId = bundle.contains("partner") ? bundle.getInt("partner") : -1;
    }

    public static class CastCooldown extends FlavourBuff {}
    public static class TransferCooldown extends FlavourBuff {}
}

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RotLasherSprite;

/** The elf's permanent board unit. It has no dungeon summon timer or hero talent hooks. */
public final class ChessTendril extends Mob {
    public static final int RANGE = 4;

    {
        spriteClass = RotLasherSprite.class;
        properties.add(Property.IMMOVABLE);
        HUNTING = new Hunting() {
            @Override public boolean act(boolean visible, boolean alerted) {
                if (visible && !isCharmedBy(enemy) && canAttack(enemy)) return doAttack(enemy);
                spend(TICK);
                return true;
            }
        };
    }

    @Override public int attackSkill(Char target) {
        return 12 + DungeonChessEventController.wave();
    }

    @Override public int defenseSkill(Char attacker) { return 0; }
    @Override public int drRoll() { return 0; }
    @Override protected boolean getCloser(int cell) { return false; }
    @Override protected boolean getFurther(int cell) { return false; }

    @Override protected boolean canAttack(Char target) {
        return target != null && Dungeon.level.distance(pos, target.pos) <= RANGE + chessExtraReach();
    }

    @Override protected boolean doAttack(Char target) {
        if (!Dungeon.level.adjacent(pos, target.pos) && sprite != null && sprite.parent != null
                && target.sprite != null && (sprite.visible || target.sprite.visible)) {
            ((MissileSprite) sprite.parent.recycle(MissileSprite.class))
                    .reset(sprite, target.sprite, new ThrowingSpike(), () -> {});
        }
        return super.doAttack(target);
    }

    private void regenerate() {
        if (dueling && isAlive() && chessUnit != null && HP < HT) heal(2 * chessUnit.star);
    }

    @Override protected boolean act() {
        boolean complete = super.act();
        if (complete) regenerate();
        return complete;
    }

    @Override public void onAttackComplete() {
        super.onAttackComplete();
        regenerate();
    }
}

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfLeaderSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 水晶矿洞的精灵首领：不攻击敌人，玩家靠近 4 格后开始协助挖掘水晶尖塔。
 * 每 2 回合对尖塔造成 4 点挖掘伤害。
 */
public class ElfLeaderQuest extends NPC {

    private static final String KEY_ANNOUNCED = "announced";
    private static final String KEY_DIG = "dig_timer";

    {
        spriteClass = ElfLeaderSprite.class;
        HP = HT = 180;
        properties.add(Property.IMMOVABLE);
    }

    private boolean announced;
    private int digTimer;

    public void warnAboutVanguard() {
        GLog.i(Messages.get(this, "vanguard_hint"));
    }

    @Override
    protected boolean act() {
        if (!announced && Dungeon.hero != null && Dungeon.hero.isAlive()
                && Dungeon.level.distance(pos, Dungeon.hero.pos) <= 4) {
            announced = true;
            CutsceneDirector.floatText(pos, "我需要你的帮助！这个水晶对我们很重要！",
                    CutsceneDirector.COLOR_ELF);
        }

        if (announced) {
            QuestCrystalSpire spire = findSpire();
            if (spire != null && spire.isAlive()) {
                digTimer++;
                if (digTimer % 2 == 0) {
                    sprite.turnTo(pos, spire.pos);
                    spire.damage(4, new Pickaxe());
                }
            }
        }

        spend(TICK);
        return true;
    }

    private QuestCrystalSpire findSpire() {
        for (Mob m : Dungeon.level.mobs) {
            if (m instanceof QuestCrystalSpire) return (QuestCrystalSpire) m;
        }
        return null;
    }

    @Override
    public boolean interact(Char c) {
        if (c == Dungeon.hero && announced) {
            CutsceneDirector.floatText(pos, "挖掉它！别让水晶落到它们手里！", CutsceneDirector.COLOR_ELF);
        }
        return true;
    }

    @Override
    public boolean reset() {
        return true;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(KEY_ANNOUNCED, announced);
        bundle.put(KEY_DIG, digTimer);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        announced = bundle.contains(KEY_ANNOUNCED) && bundle.getBoolean(KEY_ANNOUNCED);
        digTimer = bundle.contains(KEY_DIG) ? bundle.getInt(KEY_DIG) : 0;
    }
}

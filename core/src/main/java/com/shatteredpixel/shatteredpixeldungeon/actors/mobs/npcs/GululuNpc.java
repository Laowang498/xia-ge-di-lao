package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.DeathCaveEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GululuSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndGululuReward;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 死亡洞窟第14层中心的咕璐璐 NPC（任务发布者，不跟随、不参战）。
 * 首次对话接取任务并固定本局事件类型（水晶矿洞 / 地牢对弈）。
 */
public class GululuNpc extends NPC {

    {
        spriteClass = GululuSprite.class;
        properties.add(Property.IMMOVABLE);
    }

    @Override
    public boolean interact(Char c) {
        sprite.turnTo(pos, c.pos);
        if (c != Dungeon.hero) return true;

        if (!Dungeon.deathCaveGululuQuestAccepted) {
            Game.runOnRenderThread(new Callback() {
                @Override
                public void call() {
                    GameScene.show(new WndOptions("咕璐璐",
                            "咕璐璐！呜呜呜咕咕咕！10100001100011\n\n"
                                    + "（你听不懂他说啥，但知道他有麻烦了。）\n\n"
                                    + "可以帮助一下他。",
                            "帮助它", "离开") {
                        @Override
                        protected void onSelect(int index) {
                            if (index == 0) acceptQuest();
                        }
                    });
                }
            });
        } else if (Dungeon.deathCaveGululuEventDone && !Dungeon.deathCaveGululuRewardClaimed) {
            Game.runOnRenderThread(new Callback() {
                @Override
                public void call() {
                    if (!Dungeon.deathCaveGululuRewardClaimed) {
                        GameScene.show(new WndGululuReward(GululuNpc.this));
                    }
                }
            });
        } else if (Dungeon.deathCaveGululuEventDone) {
            showText("咕璐璐！咕咕咕。（它看起来很满足。）");
        } else {
            showText("咕璐璐！呜呜呜。（它在催你快去帮忙。）");
        }
        return true;
    }

    private void showText(final String text) {
        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                GameScene.show(new WndQuest(GululuNpc.this, text));
            }
        });
    }

    private void acceptQuest() {
        Dungeon.deathCaveGululuQuestAccepted = true;
        if (Dungeon.deathCaveGululuEventType == DeathCaveEventLevel.EVENT_NONE) {
            Dungeon.deathCaveGululuEventType = Random.Int(2) == 0
                    ? DeathCaveEventLevel.EVENT_MINE : DeathCaveEventLevel.EVENT_CHESS;
        }

        if (Dungeon.deathCaveGululuEventType == DeathCaveEventLevel.EVENT_MINE
                && Dungeon.hero.belongings.getItem(Pickaxe.class) == null) {
            Item pick = new Pickaxe();
            if (pick.doPickUp(Dungeon.hero)) {
                GLog.i("你获得了" + pick.name() + "。");
            } else {
                Dungeon.level.drop(pick, Dungeon.hero.pos).sprite.drop();
            }
        }
        if (Dungeon.deathCaveGululuEventType == DeathCaveEventLevel.EVENT_MINE) {
            GLog.i(Messages.get(CrystalMineLevel.class, "accepted"));
        } else {
            GLog.i("房间角落的入口不再被封住了。");
        }
    }
}

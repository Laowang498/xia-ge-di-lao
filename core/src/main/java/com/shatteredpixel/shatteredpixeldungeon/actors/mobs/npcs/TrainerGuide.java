package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShopkeeperSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

public class TrainerGuide extends NPC {
    { spriteClass=ShopkeeperSprite.class; properties.add(Property.IMMOVABLE); properties.add(Property.STATIC); }
    @Override public String name() { return "游历训练家"; }
    @Override public String info() { return "他在地牢中救助训练家。每五层阶段，你可以向他领取一份训练补给。"; }
    @Override public void damage(int amount, Object source) {}
    @Override public boolean interact(Char character) {
        if (character != Dungeon.hero || !PokemonMode.active) return true;
        final int stage=PokemonLoot.stage();
        final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero=Dungeon.hero;
        if (PokemonLoot.eventClaimed(stage)) { GLog.i("本阶段的训练补给已经领取过了。祝你和伙伴旅途平安。"); return true; }
        if (hero.visibleEnemies()>0) { GLog.w("先处理附近的敌人，再来领取补给。"); return true; }
        GameScene.show(new WndOptions(name(), "从以下奖励中选择一份，每五层阶段仅限一次。救援训练服只在这个事件中获得。",
                "救援训练服", "束缚球", "暮色球") {
            @Override protected void onSelect(int choice) {
                if (hero != Dungeon.hero || !hero.ready || hero.visibleEnemies()>0 || !Dungeon.level.mobs.contains(TrainerGuide.this)) return;
                Item reward=PokemonLoot.claimEvent(stage,choice);
                if (reward == null) return;
                if (!reward.collect()) Dungeon.level.drop(reward,hero.pos).sprite.drop();
                GLog.p("领取了 " + reward.name() + "。");
                hero.spendAndNext(1);
            }
        });
        return true;
    }
}

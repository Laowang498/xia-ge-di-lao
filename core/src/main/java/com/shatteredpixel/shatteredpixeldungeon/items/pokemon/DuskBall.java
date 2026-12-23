package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;

public class DuskBall extends Pokeball {
    { image = com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.POKEMON_DUSK_BALL; }
    @Override public float captureBonus(Mob target) { return Dungeon.level != null && Dungeon.level.feeling == Level.Feeling.DARK ? 0.15f : 0f; }
    @Override public String name() { return storedPet == null ? "暮色球" : "暮色球（" + storedPet.name + "）"; }
    @Override public String desc() { return "在黑暗主题楼层使用时，捕获率额外增加15个百分点。\n" + super.desc(); }
}

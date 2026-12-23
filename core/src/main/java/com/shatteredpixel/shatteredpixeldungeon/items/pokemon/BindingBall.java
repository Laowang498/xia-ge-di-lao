package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;

public class BindingBall extends Pokeball {
    { image = com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.POKEMON_BINDING_BALL; }
    @Override public float captureBonus(Mob target) { return PetCapture.statusBonus(target) >= 0.12f ? 0.15f : 0f; }
    @Override public String name() { return storedPet == null ? "束缚球" : "束缚球（" + storedPet.name + "）"; }
    @Override public String desc() { return "目标处于麻痹、睡眠或冰冻时，捕获率额外增加15个百分点。\n" + super.desc(); }
}

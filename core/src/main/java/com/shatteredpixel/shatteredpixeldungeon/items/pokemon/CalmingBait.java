package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class CalmingBait extends PokemonSupply {
    { image = ItemSpriteSheet.POKEMON_CALMING_BAIT; }
    @Override public String name() { return "安抚香饵"; }
    @Override public String desc() { return "投到空地，引导3格内最近的一只可捕获普通生物靠近，持续4回合；受伤立即解除。同一目标10回合内不能重复引诱。"; }
}

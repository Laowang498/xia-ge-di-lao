package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class RelayBerry extends PokemonSupply {
    { image = ItemSpriteSheet.POKEMON_RELAY_BERRY; }
    @Override public String name() { return "接力树果"; }
    @Override public String desc() { return "用于出战宠物：下一次换下时，将自身最多3点蓝量交给接替宠物。不能超过接收者的蓝量上限。"; }
}

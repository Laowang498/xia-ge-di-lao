package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class GentlePowder extends PokemonSupply {
    { image = ItemSpriteSheet.POKEMON_GENTLE_POWDER; }
    @Override public String name() { return "留手粉"; }
    @Override public String desc() { return "用于出战宠物：下一次直接攻击最多将可捕获目标打至1点生命。已有持续伤害仍可能致死。"; }
}

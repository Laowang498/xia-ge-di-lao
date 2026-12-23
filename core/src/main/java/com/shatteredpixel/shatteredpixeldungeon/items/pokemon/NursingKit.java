package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class NursingKit extends PokemonSupply {
    { image = ItemSpriteSheet.POKEMON_NURSING_KIT; }
    @Override public String name() { return "野营护理包"; }
    @Override public String desc() { return "在安全环境护理一只未出战宠物，3回合后恢复25%最大生命；濒死宠物需要5回合。移动、受伤或发现敌人会中断，护理包仍会消耗。"; }
}

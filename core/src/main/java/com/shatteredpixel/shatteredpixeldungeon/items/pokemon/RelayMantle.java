package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class RelayMantle extends Armor {
    public RelayMantle() { super(1); image = ItemSpriteSheet.POKEMON_RELAY_MANTLE; }
    @Override public String name() { return "接力披风"; }
    @Override public String desc() { return "主动换宠时，转移旧宠物当前临时护盾的25%，最多8点，持续3回合。只在接收者无临时护盾时生效，不转移实体盾牌；训练家共享10回合冷却。\n专属效果仅在宝可梦模式生效。"; }
}

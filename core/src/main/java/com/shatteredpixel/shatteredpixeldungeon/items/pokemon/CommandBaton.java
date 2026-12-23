package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NoAbilityWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class CommandBaton extends NoAbilityWeapon {
    { tier = 2; image = ItemSpriteSheet.POKEMON_COMMAND_BATON; }
    @Override public String name() { return "驯兽指挥杖"; }
    @Override public String desc() { return "指定集火目标后，宠物对该目标命中提高15%。武器基础伤害较低，适合指挥作战。\n专属效果仅在宝可梦模式生效。"; }
    @Override public int min(int level) { return 1 + level; }
    @Override public int max(int level) { return 4 + 2 * level; }
}

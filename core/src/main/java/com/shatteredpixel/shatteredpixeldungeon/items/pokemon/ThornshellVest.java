package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class ThornshellVest extends Armor {
    public ThornshellVest() { super(2); image = ItemSpriteSheet.POKEMON_THORNSHELL_VEST; }
    @Override public String name() { return "棘壳背心"; }
    @Override public String desc() { return "宠物受到相邻敌人直接命中后，使其虚弱2回合；共享4回合冷却。宠物移动速度降低10%。\n专属效果仅在宝可梦模式生效。"; }
}

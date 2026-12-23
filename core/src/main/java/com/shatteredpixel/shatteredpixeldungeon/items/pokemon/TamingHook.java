package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NoAbilityWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class TamingHook extends NoAbilityWeapon {
    { tier = 3; image = ItemSpriteSheet.POKEMON_TAMING_HOOK; }
    @Override public String name() { return "缚兽钩枪"; }
    @Override public String desc() { return "命中可捕获普通生物后，施加2回合减速和4回合追踪；追踪使捕获率增加5个百分点。共享6回合冷却。\n专属效果仅在宝可梦模式生效。"; }
    @Override public int min(int level) { return 1 + level; }
    @Override public int max(int level) { return 4 + 2 * level; }
}

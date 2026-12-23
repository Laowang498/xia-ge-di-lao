package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NoAbilityWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class RelayFlag extends NoAbilityWeapon {
    { tier = 2; image = ItemSpriteSheet.POKEMON_RELAY_FLAG; }
    @Override public String name() { return "接力短旗"; }
    @Override public String desc() { return "主动换宠后，新宠物下一次命中伤害提高20%。训练家共享10回合冷却，换装备不能刷新。\n专属效果仅在宝可梦模式生效。"; }
    @Override public int min(int level) { return 1 + level; }
    @Override public int max(int level) { return 4 + 2 * level; }
}

package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NoAbilityWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class ResonanceFork extends NoAbilityWeapon {
    { tier = 2; image = ItemSpriteSheet.POKEMON_RESONANCE_FORK; }
    @Override public String name() { return "共鸣音叉"; }
    @Override public String desc() { return "宠物每完成3次命中行动恢复1点蓝量；多段攻击每次行动只计数一次。\n专属效果仅在宝可梦模式生效。"; }
    @Override public int min(int level) { return 1 + level; }
    @Override public int max(int level) { return 4 + 2 * level; }
}

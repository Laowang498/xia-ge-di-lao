package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class TidalScaleArmor extends Armor {
    public TidalScaleArmor() { super(2); image = ItemSpriteSheet.POKEMON_TIDAL_SCALE_ARMOR; }
    @Override public String name() { return "潮汐鳞甲"; }
    @Override public String desc() { return "宠物站在水面时，每3回合获得少量护盾，与蓄水特性共用上限；陆地上不生成护盾。\n专属效果仅在宝可梦模式生效。"; }
}

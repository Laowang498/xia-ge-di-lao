package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** Approved trainer-mode equipment. */
public class RescueTrainingSuit extends Armor {
    public RescueTrainingSuit() { super(1); image = ItemSpriteSheet.POKEMON_RESCUE_TRAINING_SUIT; }
    @Override public String name() { return "救援训练服"; }
    @Override public String desc() { return "宠物遭到致命伤害时保留1点生命并立即回球。每个楼层仅一次，穿脱和读档不刷新；需要消耗1回合手动放出下一只宠物。\n专属效果仅在宝可梦模式生效。"; }
}

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class QinggangSword extends QuestArms {

	public QinggangSword() {
		super(5, ItemSpriteSheet.QINGGANG_SWORD, 5, 28, 1, 5, 16);
	}

	public static void breakShields(Char target) {
		ClawWeapon.shatterShield(target);
		ShieldBuff.burnShield(target, target.shielding());
	}
}

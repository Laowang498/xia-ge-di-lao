/*
 * 宝可梦模式·特性图标（16×16，来源 interfaces/traits.png，8 列 × 2 行）。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.watabou.noosa.Image;

public class TraitIcon extends Image {

	public TraitIcon( PetTrait trait ){
		super( Assets.Interfaces.TRAITS,
				(trait.ordinal() % 8) * 16,
				(trait.ordinal() / 8) * 16,
				16, 16 );
	}
}

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class SkinningCleaver extends QuestArms {

	public SkinningCleaver() {
		super(3, ItemSpriteSheet.SKINNING_CLEAVER, 3, 20, 1, 3, 14);
	}

	public void onDamageDealt(Char target, int damage) {
		if (damage <= 0 || !target.isAlive() || target.alignment != Char.Alignment.ENEMY
				|| target.buff(HeavyWound.class) != null) return;
		DamageTracker tracker = Buff.affect(target, DamageTracker.class);
		if (tracker.target == null) return;
		tracker.damage += damage;
		if (tracker.damage >= 25) {
			tracker.detach();
			Buff.affect(target, HeavyWound.class).wound(3, 5);
		}
	}

	public static class DamageTracker extends Buff {
		private int damage;

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("damage", damage);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			damage = bundle.getInt("damage");
		}
	}
}

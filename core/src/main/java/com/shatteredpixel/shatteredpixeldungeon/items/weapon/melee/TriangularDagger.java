package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff.BleedingImmunity;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class TriangularDagger extends QuestArms {

	public TriangularDagger() {
		super(3, ItemSpriteSheet.TRIANGULAR_DAGGER, 3, 9, 1, 3, 13);
		DLY = 0.5f;
	}

	public void onUnarmoredHit(Char target, int damage) {
		if (!target.isAlive() || target.alignment != Char.Alignment.ENEMY
				|| target.buff(BleedingImmunity.class) != null) return;
		DaggerBleed own = target.buff(DaggerBleed.class);
		BloodCutBuff cut = target.buff(BloodCutBuff.class);
		Bleeding bleeding = target.buff(Bleeding.class);
		if (own != null || cut != null || bleeding != null) {
			if (own != null) own.settleRemainingDamage();
			if (cut != null && target.isAlive()) cut.settleRemainingDamage();
			if (bleeding != null && target.isAlive()) bleeding.settleRemainingDamage();
			return;
		}
		if (damage > 0) {
			DaggerBleed bleed = Buff.affect(target, DaggerBleed.class);
			if (bleed.target != null) bleed.damage = Math.max(1, damage / 2);
		}
	}

	public static class DaggerBleed extends BloodCutBuff {
		private int damage;

		@Override
		public boolean attachTo(Char target) {
			if (!super.attachTo(target)) return false;
			setLeft(4);
			return true;
		}

		@Override
		protected int damagePerTurn() {
			return damage;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", damage, Math.round(left()));
		}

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

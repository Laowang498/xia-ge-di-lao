package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class HomesteadGuardSword extends QuestArms {

	public HomesteadGuardSword() {
		super(2, ItemSpriteSheet.HOMESTEAD_GUARD_SWORD, 1, 5, 0, 1, 13);
	}

	public int bonusMin() {
		return Math.min(10, (int) (alchemyEnergy() * 6L / 1000));
	}

	public int bonusMax() {
		return Math.min(25, alchemyEnergy() / 50);
	}

	private int alchemyEnergy() {
		GardenData.ensureInitialized();
		return HomeData.amount(HomeData.ALCHEMY_ENERGY);
	}

	public boolean hasMoveSpeedBonus() {
		return bonusMin() == 10 && bonusMax() == 25;
	}

	@Override
	public int min(int level) {
		return super.min(level) + bonusMin();
	}

	@Override
	public int max(int level) {
		return Math.max(min(level), 5 + level + bonusMax());
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "energy_bonus", bonusMin(), bonusMax(),
				hasMoveSpeedBonus() ? 25 : 0);
	}
}

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.SerpentDanceFx;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class SerpentSpear extends QuestArms {

	private static final int ROAR_COOLDOWN = 150;
	private boolean golden;
	private int attacks;

	public SerpentSpear() {
		super(5, ItemSpriteSheet.SERPENT_SPEAR, 10, 40, 2, 6, 19);
	}

	public boolean isGolden() {
		return golden;
	}

	public void gild() {
		golden = true;
		image = ItemSpriteSheet.GOLDEN_SERPENT_SPEAR;
	}

	public int dancePercent(int level) {
		return 70 + 5 * Math.min(6, Math.max(0, level));
	}

	public boolean consumeAttack() {
		if (++attacks < 4) return false;
		attacks = 0;
		return true;
	}

	public boolean serpentDance(Hero hero) {
		SerpentDanceFx.show(hero, golden);
		float scale = dancePercent(buffedLvl()) / 100f;
		float previousScale = hero.attackProcScale;
		int hits = 0;
		int origin = hero.pos;
		try {
			hero.attackProcScale = previousScale * scale;
			for (Mob enemy : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (!hero.isAlive()) break;
				if (enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.adjacent(origin, enemy.pos)
						&& hero.attackSegment(enemy, scale, 0, 1f)) {
					hits++;
				}
			}
		} finally {
			hero.attackProcScale = previousScale;
		}
		if (golden && hits > 0 && hero.isAlive()) {
			int heal = HeavyWound.reduceHeal(hero, Math.max(1, Math.round(hero.HT * hits / 100f)));
			hero.HP = Math.min(hero.HT, hero.HP + heal);
		}
		return hits > 0;
	}

	public void onHeroHurt(Hero hero) {
		if (!golden || !hero.isAlive() || hero.HP * 5L >= hero.HT
				|| hero.buff(RoarCooldown.class) != null || Dungeon.level == null) return;
		Buff.affect(hero, RoarCooldown.class, ROAR_COOLDOWN);
		for (Mob enemy : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY && enemy.enemyTarget() == hero) {
				Terror terror = Buff.prolong(enemy, Terror.class, 3f);
				if (terror.target != null) terror.object = hero.id();
			}
		}
	}

	@Override
	public String name() {
		if (!golden) return super.name();
		String base = Messages.get(this, "name_gold");
		return enchantment != null && (cursedKnown || !enchantment.curse()) ? enchantment.name(base) : base;
	}

	@Override
	public String desc() {
		return golden ? Messages.get(this, "desc_gold") : super.desc();
	}

	@Override
	public String statsInfo() {
		String info = Messages.get(this, "dance", dancePercent(buffedLvl()));
		if (golden) {
			RoarCooldown cooldown = Dungeon.hero == null ? null : Dungeon.hero.buff(RoarCooldown.class);
			info += "\n\n" + Messages.get(this, "roar", ROAR_COOLDOWN,
					cooldown == null ? 0 : Math.max(0, (int) Math.ceil(cooldown.cooldown())));
		}
		return info;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("golden", golden);
		bundle.put("attacks", attacks);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.getBoolean("golden")) gild();
		attacks = bundle.getInt("attacks");
	}

	public static class RoarCooldown extends FlavourBuff {
	}
}

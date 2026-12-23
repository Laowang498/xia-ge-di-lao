package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class GemEffects {

	private GemEffects() {}

	/** Collects all gems socketed across hero's weapon, armor, and artifact. */
	static Item[] equippedHosts(Hero hero) {
		if (hero == null || hero.belongings == null) return new Item[0];
		return new Item[]{hero.belongings.weapon(), hero.belongings.armor(),
				hero.belongings.artifact(), hero.belongings.misc()};
	}

	public static ArrayList<Gem> equippedGems(Hero hero) {
		ArrayList<Gem> result = new ArrayList<>();
		if (hero == null || hero.belongings == null) return result;
		for (Item item : equippedHosts(hero)) {
			GemSlots slots = GemSlots.of(item);
			if (slots == null) continue;
			for (Gem g : slots.gems) {
				if (g != null) result.add(g);
			}
		}
		return result;
	}

	public static ArrayList<Gem> gemsOnItem(Item item) {
		GemSlots slots = GemSlots.of(item);
		return slots != null ? slots.gems : new ArrayList<Gem>();
	}

	private static boolean matches(Gem g, Class<? extends Gem> cls) {
		if (g == null) return false;
		if (g.getClass() == cls) return true;
		return g instanceof HighGems.RainbowGem && GemClasses.isNormal(cls);
	}

	private static boolean isLv3Active(Gem g) {
		return g != null && !g.cursed && g.effectTier() >= 3;
	}

	private static int sign(Gem g) {
		return (g.cursed && g.isCurseInverted()) ? -1 : 1;
	}

	// ---- Emerald (Max HP, Lv3 out-of-combat regen) ----

	public static int emeraldMaxHpBonus(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.EmeraldGem.class)) {
				int lv = g.effectTier();
				int val = lv == 1 ? 5 : (lv == 2 ? 10 : 15);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static boolean hasEmeraldLv3(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.EmeraldGem.class) && isLv3Active(g)) {
				return true;
			}
		}
		return false;
	}

	// ---- Ruby (Attack dmg, Lv3 weapon +15% crit) ----

	public static int rubyAtkBonus(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.RubyGem.class)) {
				int lv = g.effectTier();
				int val = lv == 1 ? 2 : (lv == 2 ? 3 : 5);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static float weaponCritBonus(Item weapon) {
		float total = 0f;
		for (Gem g : gemsOnItem(weapon)) {
			if (matches(g, NormalGems.RubyGem.class) && isLv3Active(g)) {
				total += 0.15f;
			}
		}
		return total;
	}

	// ---- Sapphire (Active skill CD -3/5/8, Lv3 10% weapon CD refund non-stacking) ----

	public static int sapphireCdReduction(Item host) {
		int total = 0;
		for (Gem g : gemsOnItem(host)) {
			if (matches(g, NormalGems.SapphireGem.class)) {
				int lv = g.effectTier();
				int val = lv == 1 ? 3 : (lv == 2 ? 5 : 8);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static boolean hasSapphireLv3WeaponRefund(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.SapphireGem.class) && isLv3Active(g)) {
				return true;
			}
		}
		return false;
	}

	public static int refundWeaponSkillCooldown(Hero hero, int originalCd) {
		if (originalCd <= 0 || !hasSapphireLv3WeaponRefund(hero)) return 0;
		return Math.max(1, Math.round(originalCd * 0.10f));
	}

	// ---- Topaz (Defense +1/2/3, Lv3 out-of-combat 3t -> 5% maxHP shield) ----

	public static int topazDefBonus(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.TopazGem.class)) {
				int lv = g.effectTier();
				total += sign(g) * lv;
			}
		}
		return total;
	}

	public static boolean hasTopazLv3(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.TopazGem.class) && isLv3Active(g)) {
				return true;
			}
		}
		return false;
	}

	// ---- Amethyst (Magic dmg +1~3/2~5/3~7, Lv3 +3 magic pen) ----

	public static int rollAmethystMagicBonus(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.AmethystGem.class)) {
				int lv = g.effectTier();
				int min = lv == 1 ? 1 : (lv == 2 ? 2 : 3);
				int max = lv == 1 ? 3 : (lv == 2 ? 5 : 7);
				total += sign(g) * Random.NormalIntRange(min, max);
			}
		}
		return total;
	}

	public static int amethystMagicPen(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.AmethystGem.class) && isLv3Active(g)) {
				total += 3;
			}
		}
		return total;
	}

	// ---- White (Unarmed dmg/lifesteal/crit, Lv3 ignores 15% def & 20% phys resist) ----

	public static boolean hasUnarmedWhiteActive(Hero hero) {
		return hero != null && hero.belongings != null
				&& (hero.belongings.weapon == null || RingOfForce.fightingUnarmed(hero));
	}

	public static int whiteUnarmedDmgBonus(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WhiteGem.class)) {
				int lv = g.effectTier();
				int val = lv == 1 ? 2 : (lv == 2 ? 4 : 6);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static float whiteUnarmedLifestealAndCrit(Hero hero) {
		float total = 0f;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WhiteGem.class)) {
				int lv = g.effectTier();
				float val = lv == 1 ? 0.04f : (lv == 2 ? 0.08f : 0.12f);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static boolean hasWhiteLv3Ignore(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WhiteGem.class) && isLv3Active(g)) {
				return true;
			}
		}
		return false;
	}

	// ---- Orange (High-tier equip drop chance +2%/3%/4%, Lv3 high-level gem chance up) ----

	public static float orangeHighTierEquipChance(Hero hero) {
		float total = 0f;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.OrangeGem.class)) {
				int lv = g.effectTier();
				float val = lv == 1 ? 0.02f : (lv == 2 ? 0.03f : 0.04f);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static boolean hasOrangeLv3HighGemChance(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.OrangeGem.class) && isLv3Active(g)) {
				return true;
			}
		}
		return false;
	}

	// ---- Water (On water, >=10 actual phys dmg -> resist up to 8/12/18 & evaporate water) ----

	public static int applyWaterGemDefense(Hero hero, int actualPhysDmg) {
		if (hero == null || Dungeon.level == null || actualPhysDmg < 10) return actualPhysDmg;
		if (!Dungeon.level.water[hero.pos]) return actualPhysDmg;
		int block = 0;
		boolean hasPositive = false;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WaterGem.class)) {
				int lv = g.effectTier();
				int val = lv == 1 ? 8 : (lv == 2 ? 12 : 18);
				if (g.cursed) {
					block -= val;
				} else {
					block += val;
					hasPositive = true;
				}
			}
		}
		if (block == 0) return actualPhysDmg;
		if (hasPositive) {
			Level.set(hero.pos, Terrain.EMPTY);
			GameScene.updateMap(hero.pos);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.NEUTRAL, Gem.msg("water_evaporate", "水汽蒸发"));
			}
		}
		return Math.max(0, actualPhysDmg - block);
	}

	// ---- Fire (8%/10%/12% weapon dmg -> fire dmg; Lv3 15% burning 3t) ----

	public static int processFireGem(Hero hero, Char defender, int baseDmg) {
		if (hero == null || defender == null || baseDmg <= 0 || !defender.isAlive()) return 0;
		int fireDmg = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.FireGem.class)) {
				int lv = g.effectTier();
				float pct = lv == 1 ? 0.08f : (lv == 2 ? 0.10f : 0.12f);
				if (g.cursed) {
					if (Random.Float() < pct) {
						Buff.affect(hero, Burning.class).reignite(hero, 3f);
					}
				} else {
					fireDmg += Math.round(baseDmg * pct);
					if (isLv3Active(g) && Random.Float() < 0.15f) {
						Buff.affect(defender, Burning.class).reignite(defender, 3f);
					}
				}
			}
		}
		fireDmg = Math.min(fireDmg, baseDmg);
		if (fireDmg > 0 && defender.isAlive()) {
			defender.damage(fireDmg, Burning.class);
			return fireDmg;
		}
		return 0;
	}

	// ---- Poison (12%/15%/20% weapon dmg -> poison; Lv3 25% poison 3t; poisoned -> true dmg) ----

	public static int processPoisonGem(Hero hero, Char defender, int baseDmg, int remaining) {
		if (hero == null || defender == null || baseDmg <= 0 || remaining <= 0 || !defender.isAlive()) return 0;
		int poisonDmg = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.PoisonGem.class)) {
				int lv = g.effectTier();
				float pct = lv == 1 ? 0.12f : (lv == 2 ? 0.15f : 0.20f);
				if (g.cursed) {
					if (Random.Float() < pct) {
						Buff.affect(hero, Poison.class).set(3f);
					}
				} else {
					poisonDmg += Math.round(baseDmg * pct);
					if (isLv3Active(g) && Random.Float() < 0.25f) {
						Buff.affect(defender, Poison.class).set(3f);
					}
				}
			}
		}
		poisonDmg = Math.min(poisonDmg, remaining);
		if (poisonDmg > 0 && defender.isAlive()) {
			if (defender.buff(Poison.class) != null) {
				defender.HP = Math.max(0, defender.HP - poisonDmg);
				if (defender.sprite != null) {
					defender.sprite.showStatus(CharSprite.POSITIVE, Integer.toString(poisonDmg));
				}
				if (defender.HP <= 0) {
					defender.die(Poison.class);
				}
			} else {
				defender.damage(poisonDmg, Poison.class);
			}
			return poisonDmg;
		}
		return 0;
	}

	// ---- Gold (on kill 50% drop 5~10/10~20/15~30; Lv3 next melee hit 50% true dmg) ----

	public static void onEnemyKilled(Hero hero, Mob mob) {
		if (hero == null || mob == null || Dungeon.level == null) return;
		for (Gem g : equippedGems(hero)) {
			if (!matches(g, NormalGems.GoldGem.class)) continue;
			if (Random.Float() >= 0.5f) continue;
			int lv = g.effectTier();
			int min = lv == 1 ? 5 : (lv == 2 ? 10 : 15);
			int max = lv == 1 ? 10 : (lv == 2 ? 20 : 30);
			int gold = Random.NormalIntRange(min, max);
			if (g.cursed) {
				Dungeon.gold = Math.max(0, Dungeon.gold - gold);
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.NEGATIVE, "-" + gold + "g");
				}
			} else {
				Dungeon.level.drop(new Gold(gold), mob.pos).sprite.drop();
				if (isLv3Active(g)) {
					Buff.affect(hero, GemBuffs.GoldBlade.class).arm(gold);
				}
			}
		}
	}

	public static int consumeGoldBladeBonus(Hero hero) {
		if (hero == null) return 0;
		GemBuffs.GoldBlade gb = hero.buff(GemBuffs.GoldBlade.class);
		return gb != null ? gb.consumeBonusDamage() : 0;
	}

	// ---- Wood (new floor -> all summons +10 maxHP permanent; Lv3 Barkskin 4t) ----

	public static void onEnterNewFloor(Hero hero) {
		if (hero == null || Dungeon.level == null) return;
		int delta = 0;
		boolean barkskin = false;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WoodGem.class)) {
				delta += g.cursed ? -10 : 10;
				if (isLv3Active(g)) barkskin = true;
			}
		}
		if (delta != 0 || barkskin) {
			for (Mob m : Dungeon.level.mobs) {
				if (m != null && m.isAlive() && m.alignment == Char.Alignment.ALLY) {
					if (delta != 0) {
						GemBuffs.WoodFloorBonus tracker = Buff.affect(m, GemBuffs.WoodFloorBonus.class);
						if (tracker.tryApplyForFloor(Dungeon.depth)) {
							m.HT = Math.max(1, m.HT + delta);
							m.HP = Math.min(m.HT, Math.max(1, m.HP + Math.max(0, delta)));
						}
					}
					if (barkskin) {
						Buff.append(m, Barkskin.class).set(4, 1);
					}
				}
			}
		}
		ensureTrackers(hero);
	}

	public static void onSummonCombatStart(Hero hero, Mob summon) {
		if (hero == null || summon == null || summon.alignment != Char.Alignment.ALLY) return;
		int delta = 0;
		boolean barkskin = false;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.WoodGem.class)) {
				delta += g.cursed ? -10 : 10;
				if (isLv3Active(g)) barkskin = true;
			}
		}
		if (delta != 0) {
			GemBuffs.WoodFloorBonus tracker = Buff.affect(summon, GemBuffs.WoodFloorBonus.class);
			if (tracker.tryApplyForFloor(Dungeon.depth)) {
				summon.HT = Math.max(1, summon.HT + delta);
				summon.HP = Math.min(summon.HT, Math.max(1, summon.HP + Math.max(0, delta)));
			}
		}
		if (barkskin) {
			Buff.append(summon, Barkskin.class).set(4, 1);
		}
	}

	// ---- Earth ----

	public static int earthGemLevel(Hero hero) {
		int best = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.EarthGem.class) && !g.cursed) {
				best = Math.max(best, g.effectTier());
			}
		}
		return best;
	}

	public static boolean hasCursedEarthGem(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.EarthGem.class) && g.cursed) {
				return true;
			}
		}
		return false;
	}

	public static int cursedEarthGemLevel(Hero hero) {
		int best = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.EarthGem.class) && g.cursed) {
				best = Math.max(best, g.effectTier());
			}
		}
		return best;
	}

	public static boolean handleEarthRangedHit(Hero hero, Char attacker) {
		if (hero == null) return false;
		GemBuffs.EarthStones es = hero.buff(GemBuffs.EarthStones.class);
		return es != null && es.tryCounterOrBlock(attacker);
	}

	public static boolean onHitEarthRanged(Hero hero, Char target) {
		if (hero == null || target == null || !target.isAlive()) return false;
		GemBuffs.EarthStones es = hero.buff(GemBuffs.EarthStones.class);
		return es != null && es.fireOnHeroRangedHit(target);
	}

	// ---- Blood (+5%/7%/9% lifesteal, Lv3 lifesteal CD limit -5t) ----

	public static float bloodLifestealPct(Hero hero) {
		float total = 0f;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.BloodGem.class)) {
				int lv = g.effectTier();
				float pct = lv == 1 ? 0.05f : (lv == 2 ? 0.07f : 0.09f);
				total += sign(g) * pct;
			}
		}
		return total;
	}

	public static int bloodLifestealCdReduction(Hero hero) {
		int total = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.BloodGem.class) && isLv3Active(g)) {
				total += 5;
			}
		}
		return total;
	}

	// ---- PureGold (+1000 camp gold on escaping dungeon) ----

	public static int pureGoldEscapeBonus(Hero hero) {
		int bonus = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.PureGoldGem.class)) {
				bonus += 1000;
			}
		}
		if (hero != null && hero.belongings != null && hero.belongings.backpack != null) {
			for (Item item : hero.belongings.backpack) {
				if (item instanceof NormalGems.PureGoldGem) {
					bonus += 1000;
				}
			}
		}
		return bonus;
	}

	// ---- ChargeCrystal ----

	public static void onWeaponActualDamage(Hero hero, int actualDmg) {
		if (hero == null || actualDmg <= 0) return;
		Gem chosen = findBestGem(hero, NormalGems.ChargeCrystalGem.class);
		if (chosen == null) return;
		GemBuffs.ChargeBuff cb = Buff.affect(hero, GemBuffs.ChargeBuff.class);
		cb.addWeaponDamage(actualDmg, chosen.effectTier(), chosen.cursed, isLv3Active(chosen));
	}

	public static void onArmorReducedDamage(Hero hero, int reducedDmg) {
		if (hero == null || reducedDmg <= 0) return;
		Gem chosen = findBestGem(hero, NormalGems.ChargeCrystalGem.class);
		if (chosen == null) return;
		GemBuffs.ChargeBuff cb = Buff.affect(hero, GemBuffs.ChargeBuff.class);
		cb.addArmorBlocked(reducedDmg, chosen.effectTier(), chosen.cursed, isLv3Active(chosen));
	}

	// ---- HerbCrystal (UNIQUE: only one active) ----

	public static void onPotionConsumed(Hero hero) {
		if (hero == null) return;
		Gem chosen = findBestGem(hero, NormalGems.HerbCrystalGem.class);
		if (chosen == null) return;
		Buff.affect(hero, GemBuffs.HerbPower.class).arm(chosen.effectTier(), chosen.cursed);
	}

	public static float consumeHerbMagicMult(Hero hero) {
		if (hero == null) return 1f;
		GemBuffs.HerbPower hp = hero.buff(GemBuffs.HerbPower.class);
		return hp != null ? hp.consumeMagicMult() : 1f;
	}

	public static float consumeHerbSummonMult(Hero hero) {
		if (hero == null) return 1f;
		GemBuffs.HerbPower hp = hero.buff(GemBuffs.HerbPower.class);
		return hp != null ? hp.consumeSummonMult() : 1f;
	}

	// ---- CalmCrystal (skill weapon CD speed +3%/5%/7%, non-skill weapon +3%/5%/10% evasion, Lv3 freeze -> -5t CD) ----

	private static boolean isSkillWeapon(Hero hero) {
		if (hero == null || hero.belongings == null || hero.belongings.weapon == null) {
			return false;
		}
		if (hero.belongings.weapon instanceof MeleeWeapon) {
			MeleeWeapon mw = (MeleeWeapon) hero.belongings.weapon;
			if (mw.hasDuelistAbility() && hero.heroClass == HeroClass.DUELIST) {
				return true;
			}
			if (mw.hasPanlongAbility(hero)) {
				return true;
			}
			ArrayList<String> acts = mw.actions(hero);
			if (acts != null && (acts.contains(MeleeWeapon.AC_ABILITY) || acts.contains(MeleeWeapon.AC_PANLONG))) {
				return true;
			}
		}
		return false;
	}

	public static float calmSkillCdSpeedBonus(Hero hero) {
		if (!isSkillWeapon(hero)) return 0f;
		float total = 0f;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.CalmCrystalGem.class)) {
				int lv = g.effectTier();
				float val = lv == 1 ? 0.03f : (lv == 2 ? 0.05f : 0.07f);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static float calmEvasionBonus(Hero hero) {
		if (isSkillWeapon(hero)) return 0f;
		float total = 0f;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.CalmCrystalGem.class)) {
				int lv = g.effectTier();
				float val = lv == 1 ? 0.03f : (lv == 2 ? 0.05f : 0.10f);
				total += sign(g) * val;
			}
		}
		return total;
	}

	public static void onHeroFrozen(Hero hero) {
		if (hero == null) return;
		int count = 0;
		for (Gem g : equippedGems(hero)) {
			if (matches(g, NormalGems.CalmCrystalGem.class) && isLv3Active(g)) {
				count++;
			}
		}
		if (count <= 0) return;
		int turns = 5 * count;
		if (hero.belongings != null && hero.belongings.weapon instanceof MeleeWeapon) {
			MeleeWeapon.Charger charger = hero.buff(MeleeWeapon.Charger.class);
			if (charger != null && charger.charges < charger.chargeCap()) {
				float denom = 60f - 1.5f * (charger.chargeCap() - charger.charges);
				float perTurn = 1f / Math.max(10f, denom);
				if (hero.subClass == HeroSubClass.CHAMPION) {
					perTurn *= 1.5f;
				}
				charger.gainCharge(perTurn * turns);
			}
		}
		GemBuffs.GemCooldowns cds = hero.buff(GemBuffs.GemCooldowns.class);
		if (cds != null) {
			cds.reduceAll(turns);
		}
	}

	// ---- High: Jingwei ----

	/** Returns 0 = not equipped, 1 = normal, -1 = cursed. */
	public static int jingweiState(Hero hero) {
		for (Gem g : equippedGems(hero)) {
			if (g instanceof HighGems.JingweiGem) {
				return g.cursed ? -1 : 1;
			}
		}
		return 0;
	}

	// ---- High: Wound (50% apply 2/3/4 stacks HeavyWound for 4/6/10t) ----

	public static void onHitWoundGem(Hero hero, Char defender) {
		if (hero == null || defender == null) return;
		for (Gem g : equippedGems(hero)) {
			if (!(g instanceof HighGems.WoundGem)) continue;
			if (Random.Float() >= 0.5f) continue;
			int lv = g.effectTier();
			int stacks = lv == 1 ? 2 : (lv == 2 ? 3 : 4);
			float turns = lv == 1 ? 4f : (lv == 2 ? 6f : 10f);
			Char target = g.cursed ? hero : defender;
			Buff.affect(target, HeavyWound.class).wound(stacks, turns);
		}
	}

	// ---- High: Wither (+4%/6%/8% phys/magic dmg per debuff on target) ----

	public static int applyWitherMultiplier(Hero hero, Char target, int dmg) {
		if (hero == null || target == null || dmg <= 0) return dmg;
		int debuffs = 0;
		for (Buff b : target.buffs()) {
			if (b != null && b.type == Buff.buffType.NEGATIVE) {
				debuffs++;
			}
		}
		if (debuffs <= 0) return dmg;
		float bonus = 0f;
		for (Gem g : equippedGems(hero)) {
			if (!(g instanceof HighGems.WitherGem)) continue;
			int lv = g.effectTier();
			float pct = lv == 1 ? 0.04f : (lv == 2 ? 0.06f : 0.08f);
			bonus += sign(g) * pct * debuffs;
		}
		if (bonus == 0f) return dmg;
		return Math.max(1, Math.round(dmg * Math.max(0.2f, 1f + bonus)));
	}

	// ---- High: Bookshelf (burning bookshelf 10%/15%/20% drop random scroll) ----

	public static void onBookshelfBurned(Hero hero, int pos) {
		if (hero == null || Dungeon.level == null) return;
		for (Gem g : equippedGems(hero)) {
			if (!(g instanceof HighGems.BookshelfGem)) continue;
			int lv = g.effectTier();
			float chance = lv == 1 ? 0.10f : (lv == 2 ? 0.15f : 0.20f);
			if (Random.Float() >= chance) continue;
			if (g.cursed) {
				ArrayList<Item> scrolls = new ArrayList<>();
				for (Item it : hero.belongings.backpack) {
					if (it instanceof Scroll) scrolls.add(it);
				}
				if (!scrolls.isEmpty()) {
					Item victim = Random.element(scrolls);
					victim.detach(hero.belongings.backpack);
					GLog.w(Gem.msg("bookshelf_burn_cursed", "书架宝石的诅咒焚毁了你背包中的 %s！", victim.name()));
				}
			} else {
				Item scroll = Generator.random(Generator.Category.SCROLL);
				if (scroll != null) {
					Dungeon.level.drop(scroll, pos).sprite.drop();
				}
			}
		}
	}

	// ---- Tracker synchronization ----

	public static void ensureTrackers(Hero hero) {
		if (hero == null) return;
		Buff.affect(hero, GemBuffs.GemCooldowns.class);
		if (hasEmeraldLv3(hero) || hasTopazLv3(hero)) {
			Buff.affect(hero, GemBuffs.OutOfCombatTracker.class);
		}
		if (earthGemLevel(hero) > 0 || hasCursedEarthGem(hero)) {
			Buff.affect(hero, GemBuffs.EarthStones.class);
		}
		if (jingweiState(hero) != 0) {
			Buff.affect(hero, GemBuffs.JingweiTracker.class);
		}
	}

	private static Gem findBestGem(Hero hero, Class<? extends Gem> cls) {
		Gem best = null;
		for (Gem g : equippedGems(hero)) {
			if (!matches(g, cls)) continue;
			if (best == null || g.effectTier() > best.effectTier()) {
				best = g;
			}
		}
		return best;
	}
}

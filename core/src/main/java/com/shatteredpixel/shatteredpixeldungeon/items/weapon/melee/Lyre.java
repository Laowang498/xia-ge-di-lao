package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.LegendMagic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.effects.LyreWaveFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public abstract class Lyre extends QuestArms {

	public static final LegendMagic MAGIC = new LegendMagic();
	private static final int SIGH = 0;
	private static final int BITTER = 1;
	private static final int PROUD = 2;
	private static final int RANGE = 3;
	private final int firstPhase;
	private int nextPhase;
	private transient Volley resolving;

	private Lyre(int tier, int image, int min, int max, int phase) {
		super(tier, image, min, max, 1, 3, 14);
		firstPhase = nextPhase = phase;
		RCH = RANGE;
		ACC = 2f;
	}

	@Override
	protected boolean nonMelee() {
		return true;
	}

	@Override
	public int damageRoll(Char owner) {
		int[] range = infoDamage();
		return Random.NormalIntRange(range[0], range[1]);
	}

	@Override
	protected int[] infoDamage() {
		//琴：法伤词条只按 35% 计入武器伤害（四把琴统一口径）
		int min = min() + Math.round(AffixStats.magicDamageMin(this) * 0.35f);
		int max = Math.max(min, max() + Math.round(AffixStats.magicDamageMax(this) * 0.35f));
		return new int[]{augment.damageFactor(min), augment.damageFactor(max)};
	}

	private int takePhase() {
		int phase = nextPhase;
		if (this instanceof LastLyre) nextPhase = (nextPhase + 1) % 3;
		return phase;
	}

	public int stackLimit(int level) {
		return 3 + Math.min(10, Math.max(0, level));
	}

	public boolean hasGrowingStackLimit() {
		return this instanceof BitterLyre || this instanceof LastLyre;
	}

	@Override
	public String desc() {
		return super.desc() + "\n\n" + Messages.get(Lyre.class, "wave_area");
	}

	@Override
	public String statsInfo() {
		return hasGrowingStackLimit() ? Messages.get(this, "stack_limit", stackLimit(buffedLvl())) : "";
	}

	public boolean onAttackFired(Hero hero, Char enemy) {
		if (!canReach(hero, enemy.pos, 0)) return false;
		Volley volley = Buff.append(hero, Volley.class);
		if (volley.target == null) return false;
		volley.depth = Dungeon.depth;
		volley.branch = Dungeon.branch;
		volley.origin = hero.pos;
		volley.aim = enemy.pos;
		volley.instrument = firstPhase + tier * 3;
		volley.setPhase(takePhase());
		return volley.fire(this, hero);
	}

	@Override
	public boolean canReach(Char owner, int target, int extraReach) {
		return owner.pos != target && Dungeon.level.trueDistance(owner.pos, target) <= RANGE
				&& canReachThroughTerrain(owner.pos, target);
	}

	private static boolean canReachThroughTerrain(int origin, int cell) {
		if (Dungeon.level.solid[cell]) return false;
		Ballistica ray = new Ballistica(origin, cell, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		return ray.collisionPos != null && ray.collisionPos == cell;
	}

	public boolean isResolving() {
		return resolving != null;
	}

	public boolean queueAdditionalProc(Char hero) {
		if (this instanceof BitterLyre || resolving == null || resolving.extra
				|| hero.suppressAttackProc || hero.procScale() < 1f) return false;
		resolving.repeat = true;
		return true;
	}

	private boolean hitWave(Volley volley, Hero hero, Char enemy, boolean last) {
		resolving = volley;
		boolean hit;
		try {
			//隐藏设定：发射三道音波的琴（phase != SIGH）每道音波只触发 50% 的攻击特效
			hit = hero.attackLyreWave(enemy, volley.phase != SIGH);
		} finally {
			resolving = null;
		}
		if (hit && enemy.isAlive() && !enemy.isUntargetable() && !Char.hasProp(enemy, Char.Property.BUILDING)) {
			if (volley.phase == SIGH) {
				SonicSlow slow = Buff.affect(enemy, SonicSlow.class);
				if (slow.target != null) slow.refresh(this instanceof LastLyre);
			} else if (volley.phase == BITTER) {
				SonicWeakness weakness = Buff.prolong(enemy, SonicWeakness.class, 2f);
				if (weakness.target != null) weakness.addStack(stackLimit(buffedLvl()));
			} else if (last && !Char.hasProp(enemy, Char.Property.BOSS)) {
				knockBack(volley.origin, enemy);
			}
		}
		return hit;
	}

	private void knockBack(int origin, Char enemy) {
		if (Char.hasProp(enemy, Char.Property.IMMOVABLE) || enemy.rooted) return;
		Ballistica ray = new Ballistica(origin, enemy.pos, Ballistica.STOP_SOLID);
		int next = ray.path.indexOf(enemy.pos) + 1;
		if (next > 0 && next < ray.path.size() && next <= ray.dist) {
			Ballistica push = new Ballistica(enemy.pos, ray.path.get(next), Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(enemy, push, 1, false, false, this);
		}
	}

	public static Item maybeReplaceEquipment(Item loot, float chance) {
		if (!(loot instanceof MeleeWeapon) && !(loot instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)) {
			return loot;
		}
		if (loot instanceof Lyre || Random.Float() >= chance) return loot;
		Lyre lyre;
		switch (Random.Int(3)) {
			case 0: lyre = new BitterLyre(); break;
			case 1: lyre = new SighingLyre(); break;
			default: lyre = new ProudLyre(); break;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.items.PokemonWeaponPolicy.blocked(lyre.getClass())) return loot;
		lyre.level(loot.trueLevel());
		lyre.cursed = loot.cursed;
		lyre.cursedKnown = loot.cursedKnown;
		AffixRoller.tryAffix(lyre);
		return lyre;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("next_phase", nextPhase);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (this instanceof LastLyre) nextPhase = Math.floorMod(bundle.getInt("next_phase"), 3);
	}

	public static class BitterLyre extends Lyre {
		public BitterLyre() { super(4, ItemSpriteSheet.BITTER_LYRE, 2, 5, BITTER); }
	}

	public static class SighingLyre extends Lyre {
		public SighingLyre() { super(4, ItemSpriteSheet.SIGHING_LYRE, 4, 13, SIGH); }
	}

	public static class ProudLyre extends Lyre {
		public ProudLyre() { super(4, ItemSpriteSheet.PROUD_LYRE, 2, 5, PROUD); }
	}

	public static class LastLyre extends Lyre {
		public LastLyre() { super(5, ItemSpriteSheet.LAST_LYRE, 5, 7, SIGH); }
	}

	public static class FusionRecipe extends Recipe {
		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients.size() != 3) return false;
			int types = 0;
			for (Item item : ingredients) {
				if (item.quantity() <= 0) return false;
				if (item instanceof BitterLyre) types |= 1;
				if (item instanceof SighingLyre) types |= 2;
				if (item instanceof ProudLyre) types |= 4;
			}
			return types == 7;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 0;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			Item output = sampleOutput(ingredients);
			if (output == null) return null;
			for (Item item : ingredients) item.quantity(item.quantity() - 1);
			AffixRoller.tryAffix(output);
			return output;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			LastLyre result = new LastLyre();
			int level = 0;
			for (Item item : ingredients) level += item.trueLevel();
			result.level(level);
			return result.identify(false);
		}
	}

	public static class Volley extends Buff {
		private int depth, branch, origin, aim, instrument, phase, remaining, radius;
		private boolean extra, repeat;
		private transient long nextWaveVisual;
		private final HashSet<Integer> processed = new HashSet<>();

		public Volley() {
			actPriority = VFX_PRIO;
		}

		void setPhase(int phase) {
			this.phase = phase;
			remaining = phase == SIGH ? 1 : 3;
			radius = 0;
			processed.clear();
		}

		boolean fire(Lyre lyre, Hero hero) {
			boolean hit = false;
			if (radius == 0) {
				long now = System.nanoTime();
				long start = Math.max(now, nextWaveVisual);
				nextWaveVisual = start + 180_000_000L;
				LyreWaveFx.show(origin, (start - now) / 1_000_000_000f);
			}
			radius++;
			for (Char enemy : Actor.chars().toArray(new Char[0])) {
				if (!hero.isAlive()) break;
				if (enemy.isAlive() && (enemy.alignment == Char.Alignment.ENEMY
						|| enemy.pos == aim && enemy instanceof Mimic && enemy.alignment == Char.Alignment.NEUTRAL)
						&& Dungeon.level.trueDistance(origin, enemy.pos) <= radius
						&& canReachThroughTerrain(origin, enemy.pos) && processed.add(enemy.id())) {
					hit |= lyre.hitWave(this, hero, enemy, remaining == 1);
				}
			}
			if (radius >= RANGE) {
				radius = 0;
				processed.clear();
				if (--remaining == 0 && repeat && !extra) {
					extra = true;
					setPhase(lyre.takePhase());
				}
				if (remaining == 0) detach();
				else spend(0.12f);
			} else {
				spend(0.04f);
			}
			return hit;
		}

		@Override
		public boolean act() {
			Hero hero = (Hero) target;
			Item weapon = hero.belongings.weapon();
			if (!hero.isAlive() || Dungeon.depth != depth || Dungeon.branch != branch
					|| hero.pos != origin || !(weapon instanceof Lyre)
					|| ((Lyre) weapon).firstPhase + ((Lyre) weapon).tier * 3 != instrument) {
				detach();
			} else {
				fire((Lyre) weapon, hero);
			}
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("volley", new int[]{depth, branch, origin, aim, instrument, phase, remaining});
			bundle.put("extra", extra);
			bundle.put("repeat", repeat);
			bundle.put("radius", radius);
			int[] ids = new int[processed.size()];
			int index = 0;
			for (int id : processed) ids[index++] = id;
			bundle.put("processed", ids);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			int[] data = bundle.getIntArray("volley");
			depth = data[0];
			branch = data[1];
			origin = data[2];
			aim = data[3];
			instrument = data[4];
			phase = data[5];
			remaining = data[6];
			extra = bundle.getBoolean("extra");
			repeat = bundle.getBoolean("repeat");
			radius = bundle.getInt("radius");
			if (bundle.contains("processed")) {
				for (int id : bundle.getIntArray("processed")) processed.add(id);
			}
		}
	}

	public static class SonicWeakness extends FlavourBuff {
		private int layers;

		public SonicWeakness() {
			type = buffType.NEGATIVE;
		}

		void addStack(int cap) {
			if (layers < cap) layers++;
		}

		public int layers() { return layers; }

		@Override
		public int icon() {
			return BuffIndicator.WEAKNESS;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", layers, dispTurns());
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("layers", layers);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			layers = bundle.getInt("layers");
		}
	}

	public static class SonicSlow extends Buff {
		private int turns;
		private boolean damaging;

		public SonicSlow() {
			type = buffType.NEGATIVE;
		}

		void refresh(boolean damaging) {
			turns = 2;
			this.damaging |= damaging;
		}

		public void beforeTurn() {
			if (damaging && target.isAlive()) {
				float ratio = Char.hasProp(target, Char.Property.BOSS) ? 0.015f : 0.03f;
				target.damage(Math.round(target.HT * ratio), MAGIC);
			}
		}

		public void afterTurn() {
			if (--turns <= 0 || !target.isAlive()) detach();
		}

		@Override
		public int icon() {
			return BuffIndicator.CRIPPLE;
		}

		@Override
		public String desc() {
			return Messages.get(this, damaging ? "desc_damaging" : "desc", turns);
		}

		@Override
		public boolean act() {
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("turns", turns);
			bundle.put("damaging", damaging);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turns = bundle.getInt("turns");
			damaging = bundle.getBoolean("damaging");
		}
	}
}

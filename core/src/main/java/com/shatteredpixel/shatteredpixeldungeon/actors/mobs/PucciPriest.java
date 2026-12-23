package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PucciSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/** A second target for the same boss. Only the guardian owns HP, adaptation and rewards. */
public class PucciPriest extends Mob {
	private static final int DISTANCE = 4;
	int ownerId = -1;
	private transient Pucci owner;
	private float gravityAt, meteorAt, warningAt;

	public PucciPriest() {
		spriteClass = PucciSprite.PriestBodySprite.class;
		EXP = 0;
		// The guardian has already applied first-spawn and endless-mode multipliers.
		firstAdded = false;
		pokeProfiled = true;
		bossIntroSeen = true;
		properties.add(Property.BOSS);
		HUNTING = new Hunting() {
			@Override public boolean act(boolean inFOV, boolean alerted) {
				return priestTurn(inFOV);
			}
		};
		state = HUNTING;
	}

	void bind(Pucci guardian) {
		owner = guardian;
		ownerId = guardian.id();
		defenseSkill = guardian.defenseSkill;
		pokeNature = guardian.pokeNature;
		syncHealth();
	}

	void syncHealth() {
		if (owner != null) {
			HP = owner.HP;
			HT = owner.HT;
		}
	}

	boolean linked() {
		return owner != null && owner.isPhase2() && owner.isAlive() && HP > 0;
	}

	// Deadlines use the same timeline as Actor, not an action count or wall clock.
	void startClock(int gravity, int meteor) {
		gravityAt = Actor.now() + Math.max(0, gravity);
		meteorAt = Actor.now() + Math.max(0, meteor);
	}
	boolean gravityReady() { return Actor.now() >= gravityAt; }
	boolean meteorReady() { return Actor.now() >= meteorAt; }
	boolean warningReady() { return Actor.now() >= warningAt; }
	void resetGravity(int turns) { gravityAt = Actor.now() + turns; }
	void resetMeteor(int turns) { meteorAt = Actor.now() + turns; warnForTurn(); }
	void warnForTurn() { warningAt = Actor.now() + TICK; }

	@Override public void fixTime(float decrement) {
		super.fixTime(decrement);
		gravityAt -= decrement;
		meteorAt -= decrement;
		warningAt -= decrement;
	}

	@Override public void storeInBundle(Bundle b) {
		syncHealth();
		super.storeInBundle(b);
		b.put("guardian", ownerId);
		b.put("gravity_at", gravityAt);
		b.put("meteor_at", meteorAt);
		b.put("warning_at", warningAt);
	}

	@Override public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		ownerId = b.getInt("guardian");
		gravityAt = b.getFloat("gravity_at");
		meteorAt = b.getFloat("meteor_at");
		warningAt = b.getFloat("warning_at");
	}

	private static boolean free(Level l, int cell) {
		return l.insideMap(cell) && l.passable[cell] && !l.solid[cell] && !l.pit[cell]
				&& cell != l.entrance() && cell != l.exit() && l.traps.get(cell) == null
				&& (Dungeon.hero == null || cell != Dungeon.hero.pos)
				&& Actor.findChar(cell) == null && l.findMob(cell) == null;
	}

	// Prefer moves that improve the smaller distance. Break ties by clearing the other threat.
	private static int score(Level l, int cell, Pucci guardian) {
		int hero = Dungeon.hero == null ? DISTANCE : Math.min(DISTANCE, l.distance(cell, Dungeon.hero.pos));
		int stand = Math.min(DISTANCE, l.distance(cell, guardian.pos));
		return Math.min(hero, stand) * (DISTANCE+1) + hero + stand;
	}

	static int spawnCell(Pucci guardian) {
		Level l = Dungeon.level;
		int best = -1, chosen = -1, ties = 0;
		for (int c=0; c<l.length(); c++) {
			if (c == guardian.pos || !free(l, c)) continue;
			int s = score(l, c, guardian);
			if (s > best) { best = s; ties = 0; }
			if (s == best && Random.Int(++ties) == 0) chosen = c;
		}
		return chosen;
	}

	int retreatStep() {
		Level l = Dungeon.level;
		int best = score(l, pos, owner), chosen = pos;
		int closest = Dungeon.hero == null ? 0 : l.distance(pos, Dungeon.hero.pos);
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = pos + off;
			if (!free(l, c)) continue;
			int s = score(l, c, owner);
			int distance = Dungeon.hero == null ? 0 : l.distance(c, Dungeon.hero.pos);
			// A distant spawn should come into casting range, without giving up safe spacing.
			if (s > best || (s == best && closest > DISTANCE+2 && distance < closest
					&& l.distance(c, owner.pos) >= DISTANCE)) {
				chosen = c;
				best = s;
				closest = distance;
			}
		}
		return chosen;
	}

	private boolean priestTurn(boolean inFOV) {
		enemySeen = inFOV;
		if (owner.priestCast(this, inFOV && enemy == Dungeon.hero)) {
			spendConstant(TICK);
			return true;
		}
		int next = rooted ? pos : retreatStep();
		if (next != pos) {
			int old = pos;
			move(next);
			spend(1f / Math.max(.05f, speed()));
			return sprite == null || moveSprite(old, pos);
		}
		if (inFOV && enemy != null && !isCharmedBy(enemy) && canAttack(enemy)) return doAttack(enemy);
		spendConstant(TICK);
		return true;
	}

	@Override protected boolean act() {
		if (!linked()) {
			dismiss();
			return true;
		}
		syncHealth();
		if (state == WANDERING || state == INVESTIGATING) state = HUNTING;
		return super.act();
	}

	@Override public String name() { return Messages.get(Pucci.class, "name"); }
	@Override public String description() { return Messages.get(Pucci.class, "priest_desc"); }
	@Override public boolean isBossMob() { return true; }
	@Override public int damageRoll() { return owner == null ? 0 : owner.damageRoll(); }
	@Override public int drRoll() { return 0; }
	@Override public int attackSkill(Char target) { return owner == null ? 0 : owner.attackSkill(target); }
	@Override public int defenseSkill(Char attacker) { return owner == null ? 0 : owner.defenseSkill(attacker); }
	@Override public int shielding() { return owner == null ? 0 : owner.shielding(); }
	@Override public float speed() { return owner == null ? 1f : owner.speed(); }
	@Override public float attackDelay() { return owner == null ? 1f : owner.attackDelay(); }
	@Override public float resist(Class effect) {
		return owner == null ? super.resist(effect) : owner.resist(effect);
	}
	@Override public int attackProc(Char target, int damage) {
		return owner == null ? damage : owner.attackProc(target, damage);
	}
	@Override public boolean isImmune(Class effect) {
		return owner == null ? super.isImmune(effect) : owner.isImmune(effect);
	}
	@Override public boolean isInvulnerable(Class effect) {
		return owner != null && owner.isTransitioning();
	}
	@Override public boolean add(Buff buff) {
		boolean added = super.add(buff);
		if (added && owner != null) owner.priestControlled(buff);
		return added;
	}
	public void onForcedDisplacement() {
		if (linked()) owner.onForcedDisplacement();
	}
	@Override public void damage(int amount, Object source) {
		if (!linked()) return;
		Pucci guardian = owner;
		boolean old = guardian.trueDamageFloat;
		try {
			guardian.trueDamageFloat |= trueDamageFloat;
			guardian.damageFromPriest(amount, source);
		} finally {
			guardian.trueDamageFloat = old;
		}
	}
	@Override public void healFrom(int amount, Mob source) {
		if (linked()) owner.healFrom(amount, source);
	}
	@Override public void die(Object cause) {
		if (owner != null && owner.isAlive()) owner.die(cause);
		else dismiss();
	}

	// Never call Mob.die/destroy for the secondary target (kill credit, loot, boss completion).
	void dismiss() {
		HP = 0;
		owner = null;
		if (Dungeon.hero != null) {
			Pucci.GravityLiftBuff lift = Dungeon.hero.buff(Pucci.GravityLiftBuff.class);
			if (lift != null && lift.bossId == id()) lift.detach();
		}
		if (Dungeon.level != null) Dungeon.level.mobs.remove(this);
		Actor.remove(this);
		if (sprite != null) sprite.killAndErase();
	}
}

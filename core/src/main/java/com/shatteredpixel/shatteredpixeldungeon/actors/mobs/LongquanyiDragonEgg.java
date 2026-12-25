package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SmallThrowingAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingHammer;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LongquanyiDragonEggSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

/** 龙泉驿巨龙地图上的 2×2 龙蛋。现阶段复用黑蛋精灵作为占位图。 */
public class LongquanyiDragonEgg extends Mob {
	private int hatchAt = Random.IntRange(50, 55);
	private int turnsAlive;
	private boolean hatched;

	private static final String HATCH_AT = "dragon_egg_hatch_at";
	private static final String TURNS_ALIVE = "dragon_egg_turns";
	private static final String HATCHED = "dragon_egg_hatched";

	{
		spriteClass = LongquanyiDragonEggSprite.class;
		HP = HT = 500;
		defenseSkill = 8;
		EXP = 0;
		maxLvl = 0;
		state = PASSIVE;
		properties.add(Property.LARGE);
		immunities.add(Poison.class);
		immunities.add(Burning.class);
	}

	@Override
	public String name() {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(this, "name");
	}

	@Override
	public String description() {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(this, "desc");
	}

	@Override
	protected boolean act() {
		if (!isAlive()) return super.act();
		turnsAlive++;
		if (sprite instanceof LongquanyiDragonEggSprite) {
			((LongquanyiDragonEggSprite) sprite).setCracked(HP * 2 < HT || hatchAt - turnsAlive <= 10);
		}
		if (turnsAlive >= hatchAt) {
			forceHatch();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg > 0 && src != null) {
			if (src instanceof Bomb || src.getClass().getSimpleName().toLowerCase().contains("explosion")) {
				dmg = Math.max(1, dmg * 3);
			} else if (isAxeOrHammer(src)) {
				dmg = Math.max(1, dmg * 2);
			}
		}
		super.damage(dmg, src);
		if (isAlive() && HP * 2 < HT) {
			if (sprite instanceof LongquanyiDragonEggSprite) {
				((LongquanyiDragonEggSprite) sprite).setCracked(true);
			}
			if (Dungeon.level instanceof HallsBossLevel
					&& !((HallsBossLevel) Dungeon.level).isBossBattleStarted()) {
				((HallsBossLevel) Dungeon.level).sealFromEgg();
			}
		}
	}

	private boolean isAxeOrHammer(Object src) {
		if (src instanceof HandAxe || src instanceof BattleAxe || src instanceof GiantDoubleAxe
				|| src instanceof SmallThrowingAxe || src instanceof ClawHammer || src instanceof HeavyHammer
				|| src instanceof WarHammer || src instanceof ThrowingHammer) return true;
		String name = src.getClass().getSimpleName().toLowerCase();
		return name.contains("axe") || name.contains("hammer");
	}

	public void forceHatch() {
		if (hatched || !isAlive() || Dungeon.level == null) return;
		hatched = true;
		int cell = pos;
		for (int offset : PathFinder.NEIGHBOURS8) {
			int candidate = pos + offset;
			if (candidate >= 0 && candidate < Dungeon.level.length() && Dungeon.level.passable[candidate]
					&& Actor.findChar(candidate) == null && Dungeon.level.openSpace[candidate]) {
				cell = candidate;
				break;
			}
		}
		LongquanyiDragonling ling = new LongquanyiDragonling();
		ling.pos = cell;
		ling.state = HUNTING;
		ling.aggro(Dungeon.hero);
		BossAffixFuncs.onSummon(findDragon(), ling);
		HP = 0;
		super.die(this);
		GameScene.add(ling);
	}

	private LongquanyiDragon findDragon() {
		if (Dungeon.level == null) return null;
		for (Mob mob : Dungeon.level.mobs) if (mob instanceof LongquanyiDragon) return (LongquanyiDragon) mob;
		return null;
	}

	@Override
	public void rollToDropLoot() {}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HATCH_AT, hatchAt);
		bundle.put(TURNS_ALIVE, turnsAlive);
		bundle.put(HATCHED, hatched);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hatchAt = bundle.contains(HATCH_AT) ? bundle.getInt(HATCH_AT) : 50;
		turnsAlive = bundle.contains(TURNS_ALIVE) ? bundle.getInt(TURNS_ALIVE) : 0;
		hatched = bundle.contains(HATCHED) && bundle.getBoolean(HATCHED);
	}
}

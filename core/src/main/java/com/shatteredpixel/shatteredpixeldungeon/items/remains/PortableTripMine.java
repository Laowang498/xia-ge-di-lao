/* Shattered Pixel Dungeon — GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTrapActions;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

/** 机关师遗骸。独立于多功能陷阱天赋，仅命中实际开门者，不破坏地形。 */
public class PortableTripMine extends RemainsItem {

	{
		image = ItemSpriteSheet.TRAP_MECHANISM;
		stackable = true;
		chooseTarget = true;
	}

	@Override
	public int value() {
		return quantity() * super.value();
	}

	@Override
	protected void doEffect(Hero hero) {
		GameScene.selectCell(selector(hero));
	}

	static boolean canPlace(Hero hero, int cell) {
		Level level = Dungeon.level;
		if (level == null || hero != Dungeon.hero || hero == null || cell < 0 || cell >= level.length()
				|| !level.adjacent(hero.pos, cell) || !level.heroFOV[cell] || level.hasTripMine(cell)
				|| EngineerTrapActions.hasDoorTrap(hero, cell)) return false;
		int tile = level.map[cell];
		return tile == Terrain.DOOR || tile == Terrain.HERO_LKD_DR
				|| (tile == Terrain.LOCKED_DOOR && !DarkShopkeeper.isRealmGate(cell));
	}

	CellSelector.Listener selector(final Hero hero) {
		final Level level = Dungeon.level;
		return new CellSelector.Listener() {
			private boolean resolved;

			@Override
			public String prompt() {
				return Messages.get(PortableTripMine.class, "prompt");
			}

			@Override
			public void onSelect(Integer cell) {
				if (resolved) return;
				resolved = true;
				if (cell == null || level != Dungeon.level || hero != Dungeon.hero) return;
				if (!canPlace(hero, cell)) {
					GLog.w(Messages.get(PortableTripMine.class, "invalid"));
					return;
				}
				applyChoice(hero, cell, () -> {
					level.armTripMine(cell);
					GameScene.updateMap(cell);
					GLog.p(Messages.get(PortableTripMine.class, "placed"));
				});
			}
		};
	}

	/** Door.enter 已先清除单次标记；只走一次炸弹增幅和物理防御。 */
	public static void trigger(int cell, Char opener) {
		if (opener == null || !opener.isAlive()) return;
		if (Dungeon.level.heroFOV[cell] || opener == Dungeon.hero) {
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			GLog.w(Messages.get(PortableTripMine.class, "triggered", opener.name()));
		}
		int damage = Math.round(Random.NormalIntRange(10, 20) * AffixStats.bombMultiplier()) - opener.drRoll();
		if (damage <= 0) return;
		PortableTripMine source = new PortableTripMine();
		opener.damage(damage, source);
		if (opener == Dungeon.hero && !opener.isAlive()) {
			GLog.n(Messages.get(source, "ondeath"));
			Dungeon.fail(source);
		}
	}
}

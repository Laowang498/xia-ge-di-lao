package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

/**
 * 音响：2 格内友军按游戏音量获得移速；主动放置治疗领域。
 * 游戏音量取 SFX/音乐音量的较大值（0~10）；0 = 无效。
 */
public class SuperBoombox extends SuperTrinket {

	private int cooldown = 0;

	{
		image = ItemSpriteSheet.SUPER_BOOMBOX;
		makeActive();
		usesTargeting = true;
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 0;
	}

	@Override
	public boolean canUpgradeInAlchemy() {
		return false;
	}

	public static int volume() {
		return Math.max(0, Math.min(10, Math.max(SPDSettings.SFXVol(), SPDSettings.musicVol())));
	}

	/** 被动移速倍率：音量 0 时 1；1→1.16，10→1.70。 */
	public static float moveSpeedMultiplier() {
		if (!SuperTrinketSystem.installed(SuperBoombox.class)) return 1f;
		int v = volume();
		if (v <= 0) return 1f;
		return 1f + 0.10f + 0.06f * v;
	}

	public static int areaDuration() {
		int v = volume();
		if (v <= 0) return 0;
		return Math.min(5, (v + 1) / 2);
	}

	public static boolean inRange(Char hero, Char other) {
		return hero != null && other != null && Dungeon.level != null
				&& Dungeon.level.distance(hero.pos, other.pos) <= 2;
	}

	@Override
	public String statsDesc() {
		int v = volume();
		int bonus = v <= 0 ? 0 : (int) (60 + 6 * v);
		return Messages.get(this, "stats_desc", bonus, areaDuration());
	}

	@Override
	public void execute(Hero hero, String action) {
		if (AC_USE.equals(action) && activeUse()) {
			if (!SuperTrinketSystem.enabled() || !isActiveCopy()) return;
			if (cooldown > 0) {
				GLog.w(Messages.get(this, "cooldown", cooldown));
				return;
			}
			if (volume() <= 0) {
				GLog.w(Messages.get(this, "no_volume"));
				return;
			}
			curUser = hero;
			GameScene.selectCell(new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener() {
				@Override
				public void onSelect(Integer cell) {
					if (cell == null) return;
					if (Dungeon.level == null || !Dungeon.level.heroFOV[cell]
							|| Dungeon.level.distance(hero.pos, cell) > 4) {
						GLog.w(Messages.get(SuperBoombox.class, "invalid"));
						return;
					}
					Buff.affect(hero, BoomboxArea.class).set(cell, areaDuration());
					cooldown = 20;
					GLog.p(Messages.get(SuperBoombox.class, "placed", areaDuration()));
					hero.spendAndNext(1f);
				}

				@Override
				public String prompt() {
					return Messages.get(SuperBoombox.class, "prompt");
				}
			});
			return;
		}
		super.execute(hero, action);
	}

	public static class CooldownTracker extends Buff {
		@Override
		public boolean act() {
			if (Dungeon.hero == null || !SuperTrinketSystem.enabled()
					|| !SuperTrinketSystem.installed(SuperBoombox.class)) {
				detach();
				return true;
			}
			SuperBoombox box = Dungeon.hero.belongings.getItem(SuperBoombox.class);
			if (box != null && box.cooldown > 0) box.cooldown--;
			spend(1f);
			return true;
		}
	}

	/** 领域：每回合治疗范围内所有单位 2% 已损生命（含敌人）。 */
	public static class BoomboxArea extends Buff {
		private int cell = -1;
		private int turns = 0;

		public void set(int cell, int turns) {
			this.cell = cell;
			this.turns = turns;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || cell < 0 || turns <= 0) {
				detach();
				return true;
			}
			if (Dungeon.level != null && cell < Dungeon.level.length()) {
				for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
					if (ch == null || !ch.isAlive()) continue;
					if (Dungeon.level.distance(cell, ch.pos) > 2) continue;
					int missing = ch.HT - ch.HP;
					if (missing <= 0) continue;
					int heal = Math.max(1, Math.round(missing * 0.02f));
					ch.heal(heal);
					if (ch.sprite != null) {
						ch.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
					}
				}
			}
			turns--;
			if (turns <= 0) {
				detach();
				return true;
			}
			spend(1f);
			return true;
		}

		private static final String CELL = "cell";
		private static final String TURNS = "turns";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CELL, cell);
			bundle.put(TURNS, turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			cell = bundle.getInt(CELL);
			turns = bundle.getInt(TURNS);
		}
	}

	private static final String COOLDOWN = "cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.getInt(COOLDOWN);
		if (cooldown < 0) cooldown = 0;
	}
}

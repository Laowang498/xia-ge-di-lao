package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Hell18Vfx;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 幽默三连飞镖（5 阶特殊远程武器）：
 * - 伤害 5~10，力量 17，射程 5，每次攻击额外发射 2 枚飞镖（弹道/远程，可被盾牌阻挡）；
 * - 隐藏：每 50% 攻击特效（attackProcScale）额外发射 1 枚飞镖；
 * - 成长：每级 +1 最小 / +2 最大伤害，首次升级 -1 力量、后续每 2 级 -1，[瞬斩] 每级 +2/+5 伤害；
 * - [瞬斩]（CD 55）：选择 6 格内地块/敌人，位移至目标（选敌人则穿至其身后 1 格，阻挡则取身旁最近空格），
 *   对途径敌人造成物理伤害，击杀时冷却重置，位移触发大地苏醒；
 * - 快捷栏：已装备点击进入 [瞬斩]（双击自动选取最近可见敌人）；未装备点击选取可见目标发射飞镖。
 * - 掉落：所有 5 阶武器掉落池权重 -25%，鼠王宝库/次级 BOSS 房默认权重不变。
 */
public class HumorTripleDart extends MeleeWeapon implements SpecialRangedWeapon {

	public static final String AC_QUICK = "QUICK";
	public static final int SWIFT_CD = 55;
	public static final int SWIFT_RANGE = 6;
	public static final int DART_RANGE = 5;

	public float swiftCd = 0f;

	private transient Volley activeVolley;
	private transient long lastQuickClickMs = 0L;

	{
		image = ItemSpriteSheet.HUMOR_TRIPLE_DART;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.25f;

		tier = 5;
		RCH = DART_RANGE;
		defaultAction = AC_QUICK;
	}

	@Override
	public float attackBonusFactor() {
		return 1f;
	}

	@Override
	protected boolean nonMelee() {
		return true;
	}

	@Override
	public boolean isPureMelee() {
		return false;
	}

	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0x82F4FF, 0.8f);
	}

	@Override
	public int min(int lvl) {
		return 5 + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 10 + 2 * Math.max(0, lvl);
	}

	public int swiftMin(int lvl) {
		return 10 + 2 * Math.max(0, lvl);
	}

	public int swiftMax(int lvl) {
		return 20 + 5 * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) return 17;
		return Math.max(10, 17 - (lvl + 1) / 2);
	}

	public interface VolleyEnd {
		void finish(boolean firstHit);
	}

	// Each missile owns exactly one impact. The caller settles the action once,
	// after the last hit (or as soon as the original target disappears).
	public void throwVolley(Hero hero, Char target, boolean equipped, VolleyEnd end) {
		// A discarded scene cannot deliver its old missile callback.
		if (activeVolley != null && activeVolley.level == Dungeon.level
				&& activeVolley.group != null && hero.sprite != null
				&& activeVolley.group == hero.sprite.parent) return;
		activeVolley = new Volley(hero, target, equipped, end);
		hero.busy();
		activeVolley.launch();
	}

	private final class Volley {
		final Hero hero;
		final Char target;
		final Level level = Dungeon.level;
		final com.watabou.noosa.Group group;
		final boolean equipped;
		final VolleyEnd end;
		final int count;
		int fired;
		boolean firstHit;

		Volley(Hero hero, Char target, boolean equipped, VolleyEnd end) {
			this.hero = hero;
			group = hero.sprite == null ? null : hero.sprite.parent;
			this.target = target;
			this.equipped = equipped;
			this.end = end;
			// procScale() caps effects at 100%. Bonus projectiles use only the excess.
			count = 3 + (equipped ? Math.max(0, (int) Math.floor((hero.attackProcScale - 1f) * 2f)) : 0);
		}

		boolean valid() {
			return level != null && level == Dungeon.level && hero == Dungeon.hero && hero.isAlive()
					&& target.isAlive() && Actor.findChar(target.pos) == target
					&& (!equipped || hero.belongings.attackingWeapon() == HumorTripleDart.this);
		}

		void launch() {
			while (fired < count && valid()) {
				final int shot = ++fired;
				if (hero.sprite != null && hero.sprite.parent != null) {
					Sample.INSTANCE.play(Assets.Sounds.MISS, 1f, 1.3f);
					MissileSprite dart = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
					dart.reset(hero.sprite, target.pos, HumorTripleDart.this, () -> {
						if (activeVolley != this || shot != fired) return;
						if (valid()) impact();
						launch();
					});
					return;
				}
				// No renderer (e.g. simulation). Never leave the hero busy waiting for a sprite.
				impact();
			}
			activeVolley = null;
			if (level == Dungeon.level && hero == Dungeon.hero) end.finish(firstHit);
		}

		void impact() {
			if (!equipped) {
				int damage = Math.max(1, damageRoll(hero) - target.drRoll());
				target.damage(damage, hero);
				if (target.sprite != null && target.sprite.visible) {
					target.sprite.showStatus(CharSprite.NEUTRAL, Integer.toString(damage));
				}
			} else if (fired == 1) {
				firstHit = hero.attack(target);
			} else {
				float previous = hero.attackProcScale;
				try {
					hero.attackProcScale = 0.5f;
					hero.attack(target, 1f, 0f, 1f);
				} finally {
					hero.attackProcScale = previous;
				}
			}
		}
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_QUICK);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_QUICK.equals(action)) {
			Hero h = hero != null ? hero : Dungeon.hero;
			return Messages.get(this, h != null && isEquipped(h) ? "ac_swift_strike" : "ac_throw_dart");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_QUICK.equals(action)) return;
		if (hero == null || !hero.isAlive()) return;
		if (DragonBlade.isDeflectLockingActions(hero)) {
			GLog.w(Messages.get(DragonBlade.class, "deflect_only_move"));
			return;
		}
		curUser = hero;
		curItem = this;

		if (isEquipped(hero)) {
			if (!DragonBlade.canCastActiveSkill(hero, this)) return;
			if (swiftCd > 0f) {
				GLog.w(Messages.get(this, "on_cooldown", (int) Math.ceil(swiftCd)));
				return;
			}
			long now = System.currentTimeMillis();
			boolean doubleClick = (now - lastQuickClickMs) <= 700L;
			lastQuickClickMs = now;
			if (doubleClick) {
				lastQuickClickMs = 0L;
				Mob nearest = findNearestVisibleEnemy(hero, SWIFT_RANGE);
				if (nearest != null) {
					performSwiftStrike(hero, nearest.pos);
					return;
				}
			}
			GameScene.selectCell(swiftSelector);
		} else {
			if (DragonBlade.isHeroControlled(hero)) {
				GLog.w(Messages.get(DragonBlade.class, "controlled"));
				return;
			}
			GameScene.selectCell(dartSelector);
		}
	}

	private Mob findNearestVisibleEnemy(Hero hero, int maxRange) {
		if (Dungeon.level == null) return null;
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos]) {
				int d = Dungeon.level.distance(hero.pos, m.pos);
				if (d <= maxRange && d < bestDist) {
					bestDist = d;
					best = m;
				}
			}
		}
		return best;
	}

	private final CellSelector.Listener dartSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer cell) {
			if (cell == null || curUser == null || Dungeon.level == null) return;
			Char target = Actor.findChar(cell);
			if (target == null || target == curUser || !target.isAlive() || !Dungeon.level.heroFOV[cell]) {
				GLog.w(Messages.get(HumorTripleDart.class, "no_target"));
				return;
			}
			if (Dungeon.level.distance(curUser.pos, cell) > DART_RANGE) {
				GLog.w(Messages.get(HumorTripleDart.class, "out_of_range", DART_RANGE));
				return;
			}
			final Hero hero = curUser;
			throwVolley(hero, target, false, hit -> hero.spendAndNext(1f));
		}

		@Override
		public String prompt() {
			return Messages.get(HumorTripleDart.class, "prompt_dart");
		}
	};

	private final CellSelector.Listener swiftSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer cell) {
			if (cell == null || curUser == null || Dungeon.level == null) return;
			performSwiftStrike(curUser, cell);
		}

		@Override
		public String prompt() {
			return Messages.get(HumorTripleDart.class, "prompt_swift");
		}
	};

	private void performSwiftStrike(Hero hero, int selectedCell) {
		if (!DragonBlade.canCastActiveSkill(hero, this)) return;
		if (swiftCd > 0f) {
			GLog.w(Messages.get(this, "on_cooldown", (int) Math.ceil(swiftCd)));
			return;
		}
		if (Dungeon.level == null || selectedCell < 0 || selectedCell >= Dungeon.level.length()
				|| selectedCell == hero.pos) {
			return;
		}
		if (Dungeon.level.distance(hero.pos, selectedCell) > SWIFT_RANGE) {
			GLog.w(Messages.get(this, "out_of_range", SWIFT_RANGE));
			return;
		}

		int from = hero.pos;
		Char target = Actor.findChar(selectedCell);
		int dest = -1;
		if (target != null && target != hero && target.isAlive()) {
			dest = findLandingBehind(from, selectedCell);
		} else if (Dungeon.level.passable[selectedCell] && Actor.findChar(selectedCell) == null) {
			dest = selectedCell;
		}
		if (dest == -1) {
			GLog.w(Messages.get(this, "blocked_dest"));
			return;
		}

		Ballistica path = new Ballistica(from, dest, Ballistica.STOP_SOLID);
		int lvl = buffedLvl();
		int sMin = swiftMin(lvl);
		int sMax = swiftMax(lvl);
		boolean killedAny = false;
		ArrayList<Integer> hitList = new ArrayList<>();

		for (int cell : path.subPath(1, path.dist)) {
			Char victim = Actor.findChar(cell);
			if (victim != null && victim != hero && victim.isAlive()
					&& victim.alignment != hero.alignment && victim.alignment != Char.Alignment.NEUTRAL) {
				int dmg = Math.max(1, Random.NormalIntRange(sMin, sMax) - victim.drRoll());
				boolean aliveBefore = victim.isAlive();
				victim.damage(dmg, hero);
				hitList.add(cell);
				if (aliveBefore && !victim.isAlive()) {
					killedAny = true;
				}
			}
		}

		// 若目标不在直线上（如穿过后拐至身旁），确保目标本人也吃到瞬斩伤害
		if (target != null && target.isAlive() && !hitList.contains(target.pos)
				&& target.alignment != hero.alignment && target.alignment != Char.Alignment.NEUTRAL) {
			int dmg = Math.max(1, Random.NormalIntRange(sMin, sMax) - target.drRoll());
			boolean aliveBefore = target.isAlive();
			target.damage(dmg, hero);
			hitList.add(target.pos);
			if (aliveBefore && !target.isAlive()) {
				killedAny = true;
			}
		}

		// 位移并触发大地苏醒
		hero.pos = dest;
		if (hero.sprite != null) {
			hero.sprite.move(from, dest);
		}
		DragonBlade.onHeroMoved(hero, from, dest);
		EarthWakeTracker.onHeroDisplaced(from, dest);
		Dungeon.observe();
		GameScene.updateFog();

		int[] hitArr = new int[hitList.size()];
		for (int i = 0; i < hitList.size(); i++) hitArr[i] = hitList.get(i);
		Hell18Vfx.swiftStrike(from, dest, hitArr);
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1.0f, 1.4f);

		if (killedAny) {
			swiftCd = 0f;
			GLog.p(Messages.get(this, "swift_reset"));
		} else {
			swiftCd = SWIFT_CD;
		}
		hero.spendAndNext(1f);
		updateQuickslot();
	}

	private int findLandingBehind(int from, int enemyPos) {
		int w = Dungeon.level.width();
		int dx = Integer.compare(enemyPos % w, from % w);
		int dy = Integer.compare(enemyPos / w, from / w);
		int bx = (enemyPos % w) + dx;
		int by = (enemyPos / w) + dy;
		if (bx >= 0 && bx < w && by >= 0 && by < Dungeon.level.height()) {
			int behind = by * w + bx;
			if (Dungeon.level.passable[behind] && Actor.findChar(behind) == null) {
				return behind;
			}
		}
		// 退回身旁最近的可通行空格（距英雄最近）
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = enemyPos + off;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (Dungeon.level.passable[c] && Actor.findChar(c) == null) {
				int d = Dungeon.level.distance(from, c);
				if (d < bestDist) {
					bestDist = d;
					best = c;
				}
			}
		}
		return best;
	}

	public void onHeroAct(Hero hero) {
		if (swiftCd > 0f) {
			swiftCd = Math.max(0f, swiftCd - 1f);
			updateQuickslot();
		}
	}

	@Override
	public String status() {
		if (swiftCd > 0f) {
			return (int) Math.ceil(swiftCd) + "";
		}
		return super.status();
	}

	@Override
	public String statsInfo() {
		int lvl = levelKnown ? buffedLvl() : 0;
		return Messages.get(this, "stats_desc", swiftMin(lvl), swiftMax(lvl));
	}

	private static final String KEY_CD = "htd_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_CD, swiftCd);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		swiftCd = bundle.contains(KEY_CD) ? bundle.getFloat(KEY_CD) : 0f;
	}
}

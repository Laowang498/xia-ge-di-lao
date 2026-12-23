package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Displacement;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BuzzDisturb;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HurricanePinned;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MudSlowBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSwordGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.effects.PucciVfx;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LionHelmet;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;

/**
 * 变怪物挑战「普奇 / 天堂制造」形态专属机制实现。
 */
public final class MobPucciFuncs {

	private MobPucciFuncs() {}

	// ------------------------------------------------------------------
	// 常量
	// ------------------------------------------------------------------
	public static final int GRAVITY_CD_L1 = 125;
	public static final int GRAVITY_CD_L2 = 60;
	public static final int WEIGHT_REV_CD_L1 = 75;
	public static final int WEIGHT_REV_CD_L2 = 70;
	public static final int WEIGHT_REV_DUR_L1 = 8;
	public static final int WEIGHT_REV_DUR_L2 = 10;
	public static final int METEOR_CD = 55;
	public static final int SELF_LIFT_TURNS = 2;

	public static final int EVOLVE_LOW_HP_THRESHOLD = 10;
	public static final int EVOLVE_REQUIRED_HITS = 5;

	public static final float ACCEL_NORMAL_STEP = 0.05f;
	public static final float ACCEL_NORMAL_CAP = 5.0f; // +500%
	public static final float ACCEL_BOSS_STEP = 0.03f;
	public static final int ACCEL_BOSS_RESET_TURNS = 3;

	/** 当前是否处于普奇或天堂制造形态。 */
	public static boolean isPucciOrMih(Hero hero) {
		MobKind k = MobForm.currentKind(hero);
		return k == MobKind.PUCCI || k == MobKind.MADE_IN_HEAVEN;
	}

	public static boolean isMadeInHeaven(Hero hero) {
		return MobForm.currentKind(hero) == MobKind.MADE_IN_HEAVEN;
	}

	public static int talentLvl(Hero hero, MobTalent t) {
		if (hero == null || hero.mobForm == null || t == null) return 0;
		return hero.mobForm.levelOf(t);
	}

	/** 二阶被动「真谛」：法术增幅加成（+1: 10%，+2: 20%）。 */
	public static float truthSpellAmpBonus(Hero hero) {
		if (!isPucciOrMih(hero)) return 0f;
		int lvl = talentLvl(hero, MobTalent.PUCCI_TRUTH);
		if (lvl >= 2) return 0.20f;
		if (lvl == 1) return 0.10f;
		return 0f;
	}

	/** 标记本次伤害为装饰物/陨石等弹道物理伤害。 */
	public static final class GravityProjectileSource {
		public final boolean meteor;
		public GravityProjectileSource(boolean meteor) { this.meteor = meteor; }
	}

	// ------------------------------------------------------------------
	// 魔法增幅 / 珠光护手暴击统一结算
	// ------------------------------------------------------------------
	public static int rollScaledSpellPhysical(Hero hero, int min, int max, Char victim) {
		int base = Random.NormalIntRange(min, max);
		int flat = MagicBoostFuncs.armorMagicFlatBonus();
		float mult = MagicBoostFuncs.magicMultiplier() + truthSpellAmpBonus(hero);
		int dmg = Math.max(1, Math.round((base + flat) * mult));
		if (hero != null && Dungeon.hasLegendTalent(LegendTalent.PEARL_GAUNTLET)) {
			float critChance = LegendTalentFuncs.pearlGauntletCritChance(hero);
			if (Random.Float() < critChance) {
				dmg = Math.round(dmg * 1.5f);
				if (victim != null && victim.sprite != null) {
					victim.sprite.showStatus(CharSprite.POSITIVE, "暴击!");
				}
			}
		}
		return dmg;
	}

	// ------------------------------------------------------------------
	// 1 阶技能 1：重力操控 — 装饰物重量表与校验
	// ------------------------------------------------------------------
	public static final class GravityObject {
		public final int terrain;
		public final String name;
		public final int weight;
		public final int minDmg;
		public final int maxDmg;
		public final int radius;

		GravityObject(int terrain, String name, int weight, int minDmg, int maxDmg, int radius) {
			this.terrain = terrain;
			this.name = name;
			this.weight = weight;
			this.minDmg = minDmg;
			this.maxDmg = maxDmg;
			this.radius = radius;
		}
	}

	public static GravityObject objectForTerrain(int terrain) {
		switch (terrain) {
			case Terrain.BARRICADE:       return new GravityObject(terrain, "路障木栅", 2, 10, 18, 0);
			case Terrain.BOOKSHELF:       return new GravityObject(terrain, "书架", 3, 14, 24, 1);
			case Terrain.REGION_DECO:     return new GravityObject(terrain, "区域装饰", 3, 14, 24, 1);
			case Terrain.REGION_DECO_ALT: return new GravityObject(terrain, "区域装饰", 3, 14, 24, 1);
			case Terrain.ALCHEMY:         return new GravityObject(terrain, "炼金釜", 4, 18, 30, 1);
			case Terrain.PEDESTAL:        return new GravityObject(terrain, "基座", 4, 18, 30, 1);
			case Terrain.MINE_CRYSTAL:    return new GravityObject(terrain, "矿洞水晶", 4, 18, 30, 1);
			case Terrain.STATUE:          return new GravityObject(terrain, "石像", 5, 24, 38, 1);
			case Terrain.STATUE_SP:       return new GravityObject(terrain, "石像", 5, 24, 38, 1);
			case Terrain.MINE_BOULDER:    return new GravityObject(terrain, "矿洞巨石", 6, 30, 46, 1);
			default:                      return null;
		}
	}

	/** 禁止抓取正在堵门的监狱守卫。 */
	public static boolean isBlockingDoorGuard(Char ch) {
		if (ch == null || Dungeon.level == null) return false;
		boolean isGuard = ch instanceof Guard
				|| ch instanceof GiantSwordGuard
				|| ch instanceof SniperGuard;
		if (!isGuard) return false;
		if (isDoorTerrain(Dungeon.level.map[ch.pos])) return true;
		for (int off : PathFinder.NEIGHBOURS8) {
			int n = ch.pos + off;
			if (Dungeon.level.insideMap(n) && isDoorTerrain(Dungeon.level.map[n])) {
				return true;
			}
		}
		return false;
	}

	private static boolean isDoorTerrain(int t) {
		return t == Terrain.DOOR
				|| t == Terrain.OPEN_DOOR
				|| t == Terrain.LOCKED_DOOR
				|| t == Terrain.HERO_LKD_DR
				|| t == Terrain.SECRET_DOOR
				|| t == Terrain.CRYSTAL_DOOR;
	}

	public static boolean canLiftChar(Hero hero, Char ch) {
		if (ch == null || !ch.isAlive()) return false;
		if (ch == hero) return true;
		if (Char.hasProp(ch, Char.Property.BOSS) || ch.isUntargetable()) return false;
		if (ch.isImmune(Paralysis.class) || ch.isImmune(Roots.class)) return false;
		if (isBlockingDoorGuard(ch)) return false;
		return true;
	}

	public static boolean canLiftTerrain(Level level, int cell) {
		if (level == null || !level.insideMap(cell)) return false;
		int t = level.map[cell];
		if (objectForTerrain(t) == null) return false;
		Heap h = level.heaps.get(cell);
		if (h != null && h.items != null && !h.items.isEmpty()) return false;
		return true;
	}

	public static int gravityCooldown(Hero hero) {
		return talentLvl(hero, MobTalent.PUCCI_GRAVITY) >= 2 ? GRAVITY_CD_L2 : GRAVITY_CD_L1;
	}

	public static int weightRevCooldown(Hero hero) {
		return talentLvl(hero, MobTalent.PUCCI_WEIGHT_REV) >= 2 ? WEIGHT_REV_CD_L2 : WEIGHT_REV_CD_L1;
	}

	public static int weightRevDuration(Hero hero) {
		return talentLvl(hero, MobTalent.PUCCI_WEIGHT_REV) >= 2 ? WEIGHT_REV_DUR_L2 : WEIGHT_REV_DUR_L1;
	}

	// ------------------------------------------------------------------
	// 两段式「重力操控」状态 Buff
	// ------------------------------------------------------------------
	public static class PucciGravityHold extends Buff {

		public static final int MODE_NONE = 0;
		public static final int MODE_SELF = 1;
		public static final int MODE_UNIT = 2;
		public static final int MODE_DECO = 3;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		public int mode = MODE_NONE;
		public int heldCharId = -1;
		public int heldTerrain = Terrain.EMPTY;
		public int baseTerrain = Terrain.EMPTY;
		public int originCell = -1;
		public int selfTurns = 0;
		private boolean waitedOneTurn = false;

		public boolean isHoldingExternal() {
			return mode == MODE_UNIT || mode == MODE_DECO;
		}

		public boolean isSelfFlying() {
			return mode == MODE_SELF && selfTurns > 0;
		}

		public void beginSelf(Hero hero) {
			mode = MODE_SELF;
			selfTurns = SELF_LIFT_TURNS;
			hero.flying = true;
			Buff.affect(hero, MobFormSkillFuncs.MobUntargetable.class);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, "浮空 2 回合");
			}
			GLog.p("重力操控：你悬浮至半空，进入飞行与不可选取状态（2回合）。");
		}

		public void beginUnit(Hero hero, Char victim) {
			mode = MODE_UNIT;
			heldCharId = victim.id();
			originCell = victim.pos;
			waitedOneTurn = false;
			Buff.affect(victim, MobFormSkillFuncs.MobUntargetable.class);
			victim.rooted = true;
			if (victim.sprite != null) {
				victim.sprite.showStatus(CharSprite.WARNING, "重力抬起");
			}
			GLog.i("重力操控：已抬起 " + victim.name() + "！再次施放可掷出，跳过回合则在原地落下。");
		}

		public void beginDeco(Hero hero, int cell) {
			Level lvl = Dungeon.level;
			if (lvl == null) return;
			mode = MODE_DECO;
			originCell = cell;
			heldTerrain = lvl.map[cell];
			baseTerrain = (heldTerrain == Terrain.STATUE_SP) ? Terrain.EMPTY_SP : Terrain.EMPTY;
			waitedOneTurn = false;
			Level.set(cell, baseTerrain, lvl);
			GameScene.updateMap(cell);
			if (Game.scene() != null) Dungeon.observe();
			GravityObject obj = objectForTerrain(heldTerrain);
			GLog.i("重力操控：已抬起「" + (obj != null ? obj.name : "装饰物") + "」！再次施放可掷出，跳过回合则在原地落下。");
		}

		/** 掷出至目标格（消耗 1 回合并启动冷却）。 */
		public void releaseAt(Hero hero, int destCell) {
			if (Dungeon.level == null) {
				detach();
				return;
			}
			if (mode == MODE_UNIT) {
				resolveUnitDrop(hero, destCell);
			} else if (mode == MODE_DECO) {
				resolveDecoDrop(hero, destCell);
			}
			startGravityCooldown(hero);
			detach();
		}

		/** 跨层、跳过回合或死亡时强制原地落下结算。 */
		public void forceDrop(Hero hero) {
			if (mode == MODE_SELF) {
				endSelf(hero);
			} else if (mode == MODE_UNIT) {
				resolveUnitDrop(hero, hero.pos);
				startGravityCooldown(hero);
			} else if (mode == MODE_DECO) {
				resolveDecoDrop(hero, hero.pos);
				startGravityCooldown(hero);
			}
			detach();
		}

		private void resolveUnitDrop(Hero hero, int destCell) {
			Actor a = Actor.findById(heldCharId);
			heldCharId = -1;
			if (!(a instanceof Char)) return;
			Char thrown = (Char) a;
			Buff.detach(thrown, MobFormSkillFuncs.MobUntargetable.class);
			if (thrown.buff(Roots.class) == null) thrown.rooted = false;
			if (!thrown.isAlive() || Dungeon.level == null) return;

			if (!Dungeon.level.insideMap(destCell)) destCell = hero.pos;
			Char occupant = Actor.findChar(destCell);
			if (occupant != null && occupant != thrown && occupant != hero && occupant.isAlive()) {
				// 落点有单位：双方 12~25 物理伤害（吃法增/法伤/珠光），落点单位击退 1 格，双方麻痹 1 回合
				int dmgThrown = rollScaledSpellPhysical(hero, 12, 25, thrown);
				int dmgOcc = rollScaledSpellPhysical(hero, 12, 25, occupant);
				thrown.damage(dmgThrown, hero);
				occupant.damage(dmgOcc, hero);
				if (occupant.isAlive()) {
					knockbackOne(occupant, hero.pos);
					Buff.affect(occupant, Paralysis.class, 1f);
				}
				if (thrown.isAlive()) {
					Buff.affect(thrown, Paralysis.class, 1f);
				}
				int free = findNearestFreeCell(destCell, thrown);
				if (free >= 0) {
					int old = thrown.pos;
					thrown.pos = free;
					if (thrown.sprite != null) thrown.sprite.place(free);
					Displacement.notify(thrown, old, free);
				}
				GLog.p("重力撞击！" + thrown.name() + " 与 " + occupant.name() + " 碰撞并双双麻痹！");
			} else {
				// 落点为空：最大生命值 20% 物理伤害
				int dmg = Math.max(1, Math.round(thrown.HT * 0.20f));
				thrown.damage(dmg, hero);
				int free = (Actor.findChar(destCell) == null && Dungeon.level.passable[destCell])
						? destCell : findNearestFreeCell(destCell, thrown);
				if (free >= 0 && thrown.isAlive()) {
					int old = thrown.pos;
					thrown.pos = free;
					if (thrown.sprite != null) thrown.sprite.place(free);
					Displacement.notify(thrown, old, free);
				}
				GLog.p("重力摔落：" + thrown.name() + " 承受 " + dmg + " 点物理伤害！");
			}
			PucciVfx.playGravitySlam(destCell);
			Game.runOnRenderThread(() -> PixelScene.shake(3.5f, 0.35f));
		}

		private void resolveDecoDrop(Hero hero, int destCell) {
			Level lvl = Dungeon.level;
			GravityObject obj = objectForTerrain(heldTerrain);
			int t = heldTerrain;
			heldTerrain = Terrain.EMPTY;
			if (lvl == null || obj == null) return;
			if (!lvl.insideMap(destCell)) destCell = hero.pos;

			// 装饰物掷出视为弹道伤害，受「重量反转」影响
			Char impactCenterTarget = Actor.findChar(destCell);
			if (hero.buff(WeightReversalBuff.class) != null && destCell != hero.pos) {
				GLog.w("重量反转！掷出的" + obj.name + "反弹向了你自己！");
				destCell = hero.pos;
			}

			PucciVfx.playGravitySlam(destCell);
			Game.runOnRenderThread(() -> PixelScene.shake(3f + obj.weight * 0.3f, 0.4f));

			GravityProjectileSource src = new GravityProjectileSource(false);
			for (Char ch : Actor.chars().toArray(new Char[0])) {
				if (ch == null || !ch.isAlive()) continue;
				if (lvl.distance(ch.pos, destCell) <= obj.radius) {
					if (ch == hero && hero.buff(WeightReversalBuff.class) == null) continue;
					int dmg = rollScaledSpellPhysical(hero, obj.minDmg, obj.maxDmg, ch);
					dmg = Math.max(0, dmg - ch.drRoll());
					ch.damage(dmg, src);
				}
			}

			// 将装饰物还原落位至目标周围最近空格
			int land = findNearestDecoSpot(lvl, destCell);
			if (land >= 0) {
				Level.set(land, t, lvl);
				GameScene.updateMap(land);
			}
			if (Game.scene() != null) Dungeon.observe();
			GLog.p("重力投掷：「" + obj.name + "」（重量 " + obj.weight + "）砸落！");
		}

		private void endSelf(Hero hero) {
			mode = MODE_NONE;
			selfTurns = 0;
			if (hero != null) {
				hero.flying = false;
				Buff.detach(hero, MobFormSkillFuncs.MobUntargetable.class);
				GLog.i("重力操控：浮空结束，你落回地面。");
			}
			startGravityCooldown(hero);
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (mode == MODE_SELF) {
				selfTurns--;
				if (selfTurns <= 0) {
					endSelf(hero);
					detach();
				} else {
					spend(TICK);
				}
				return true;
			}
			if (isHoldingExternal()) {
				if (waitedOneTurn) {
					forceDrop(hero);
				} else {
					waitedOneTurn = true;
					spend(TICK);
				}
				return true;
			}
			detach();
			return true;
		}

		@Override
		public void detach() {
			if (target instanceof Hero && mode == MODE_SELF) {
				Hero hero = (Hero) target;
				hero.flying = false;
				Buff.detach(hero, MobFormSkillFuncs.MobUntargetable.class);
			}
			super.detach();
		}

		@Override
		public int icon() {
			return BuffIndicator.LEVITATION;
		}

		@Override
		public String toString() {
			return "重力操控";
		}

		@Override
		public String desc() {
			if (mode == MODE_SELF) return "悬浮空中，处于飞行与不可选取状态（剩余 " + selfTurns + " 回合）。";
			if (mode == MODE_UNIT) return "已通过重力抬起单位，再次施放可掷出；跳过回合则于原地落下。";
			if (mode == MODE_DECO) return "已通过重力抬起装饰物，再次施放可掷出；跳过回合则于原地落下。";
			return "重力操控进行中。";
		}

		private static final String KEY_MODE = "mode";
		private static final String KEY_CHAR = "held_char";
		private static final String KEY_TERR = "held_terr";
		private static final String KEY_BASE = "base_terr";
		private static final String KEY_ORIG = "orig_cell";
		private static final String KEY_SELF = "self_turns";
		private static final String KEY_WAIT = "waited";

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put(KEY_MODE, mode);
			b.put(KEY_CHAR, heldCharId);
			b.put(KEY_TERR, heldTerrain);
			b.put(KEY_BASE, baseTerrain);
			b.put(KEY_ORIG, originCell);
			b.put(KEY_SELF, selfTurns);
			b.put(KEY_WAIT, waitedOneTurn);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			mode = b.getInt(KEY_MODE);
			heldCharId = b.getInt(KEY_CHAR);
			heldTerrain = b.getInt(KEY_TERR);
			baseTerrain = b.getInt(KEY_BASE);
			originCell = b.getInt(KEY_ORIG);
			selfTurns = b.getInt(KEY_SELF);
			waitedOneTurn = b.getBoolean(KEY_WAIT);
		}
	}

	private static void startGravityCooldown(Hero hero) {
		if (hero == null) return;
		Buff.affect(hero, PucciGravityCooldown.class, gravityCooldown(hero));
	}

	public static class PucciGravityCooldown extends FlavourBuff {
		{ type = buffType.NEUTRAL; }
		@Override public int icon() { return BuffIndicator.TIME; }
		@Override public String iconTextDisplay() { return Integer.toString((int) Math.ceil(visualcooldown())); }
		@Override public String toString() { return "重力操控冷却"; }
		@Override public String desc() { return "剩余冷却 " + (int) Math.ceil(visualcooldown()) + " 回合。"; }
	}

	private static void knockbackOne(Char victim, int fromPos) {
		if (victim == null || Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int dx = Integer.signum((victim.pos % w) - (fromPos % w));
		int dy = Integer.signum((victim.pos / w) - (fromPos / w));
		if (dx == 0 && dy == 0) return;
		int next = victim.pos + dx + dy * w;
		if (Dungeon.level.insideMap(next) && Dungeon.level.passable[next]
				&& !Dungeon.level.solid[next] && Actor.findChar(next) == null) {
			int old = victim.pos;
			victim.pos = next;
			if (victim.sprite != null) victim.sprite.move(old, next);
			Displacement.notify(victim, old, next);
		}
	}

	private static int findNearestFreeCell(int center, Char ch) {
		Level lvl = Dungeon.level;
		if (lvl == null) return -1;
		int maxR = 4;
		for (int r = 0; r <= maxR; r++) {
			for (int c = 0; c < lvl.length(); c++) {
				if (lvl.insideMap(c) && lvl.passable[c] && !lvl.solid[c]
						&& lvl.distance(center, c) == r
						&& (Actor.findChar(c) == null || Actor.findChar(c) == ch)) {
					return c;
				}
			}
		}
		return -1;
	}

	private static int findNearestDecoSpot(Level lvl, int center) {
		for (int r = 0; r <= 4; r++) {
			for (int c = 0; c < lvl.length(); c++) {
				if (!lvl.insideMap(c) || lvl.distance(center, c) != r) continue;
				int t = lvl.map[c];
				if ((t == Terrain.EMPTY || t == Terrain.EMPTY_SP || t == Terrain.EMPTY_DECO)
						&& Actor.findChar(c) == null
						&& c != lvl.entrance() && c != lvl.exit()) {
					return c;
				}
			}
		}
		return -1;
	}

	// ------------------------------------------------------------------
	// 1 阶技能 2：术式反转（重量反转）
	// ------------------------------------------------------------------
	public static class WeightReversalBuff extends FlavourBuff {
		{
			type = buffType.POSITIVE;
			announced = true;
		}
		@Override public int icon() { return BuffIndicator.INVERT_MARK; }
		@Override public String iconTextDisplay() { return Integer.toString((int) Math.ceil(visualcooldown())); }
		@Override public String toString() { return "重量反转"; }
		@Override public String desc() { return "弹道类攻击（含自身，陨石除外）反弹作用于攻击者自身。"; }
	}

	public static class WeightReversalCooldown extends FlavourBuff {
		{ type = buffType.NEUTRAL; }
		@Override public int icon() { return BuffIndicator.TIME; }
		@Override public String iconTextDisplay() { return Integer.toString((int) Math.ceil(visualcooldown())); }
		@Override public String toString() { return "重量反转冷却"; }
		@Override public String desc() { return "剩余冷却 " + (int) Math.ceil(visualcooldown()) + " 回合。"; }
	}

	public static boolean isWeightReversalActive() {
		return Dungeon.hero != null && Dungeon.hero.buff(WeightReversalBuff.class) != null;
	}

	private static boolean reversingProjectile = false;

	/**
	 * 术式反转·重量反转：8/10 回合内所有弹道类攻击（含自身，陨石除外）反弹作用于攻击者自身。
	 * @return true 表示本次伤害已被反弹结算，调用方应跳过原目标扣血。
	 */
	public static boolean tryReverseProjectile(Char target, int dmg, Object src) {
		if (reversingProjectile || !isWeightReversalActive() || dmg <= 0 || src == null || target == null) {
			return false;
		}
		if (src instanceof GravityProjectileSource && ((GravityProjectileSource) src).meteor) {
			return false;
		}
		boolean isMissile = src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
		boolean isHeroRanged = (target != Dungeon.hero && src == Dungeon.hero
				&& Dungeon.hero != null && Dungeon.level != null
				&& Dungeon.level.distance(Dungeon.hero.pos, target.pos) > 1);
		if (!isMissile && !isHeroRanged) {
			return false;
		}
		Char rebound = (target != Dungeon.hero) ? Dungeon.hero : (src instanceof Char ? (Char) src : null);
		if (rebound == null || !rebound.isAlive() || rebound == target) {
			return false;
		}
		reversingProjectile = true;
		try {
			GLog.w("重量反转！弹道攻击反弹作用于 " + rebound.name() + "！");
			rebound.damage(dmg, src);
		} finally {
			reversingProjectile = false;
		}
		return true;
	}

	// ------------------------------------------------------------------
	// 1 阶技能 3：虔诚（进战祝福，脱战按剩余回合回血）
	// ------------------------------------------------------------------
	public static class PucciDevotionTracker extends Buff {
		private boolean inCombat = false;
		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !isPucciOrMih((Hero) target)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			int lvl = talentLvl(hero, MobTalent.PUCCI_DEVOTION);
			if (lvl <= 0) {
				detach();
				return true;
			}
			boolean fighting = JianXianTalentFuncs.enemyInSight(hero);
			if (fighting && !inCombat) {
				inCombat = true;
				int dur = lvl >= 2 ? 8 : 5;
				Buff.prolong(hero, Bless.class, dur);
				GLog.p("虔诚：进入战斗，获得 " + dur + " 回合祝福！");
			} else if (!fighting && inCombat) {
				inCombat = false;
				Bless bless = hero.buff(Bless.class);
				if (bless != null) {
					int healAmt = Math.max(0, (int) Math.ceil(bless.visualcooldown()));
					if (healAmt > 0) {
						hero.HP = Math.min(hero.HT, hero.HP + healAmt);
						if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + healAmt);
						GLog.p("虔诚：战斗结束，祝福余韵为你恢复了 " + healAmt + " 点生命！");
					}
					bless.detach();
				}
			}
			spend(TICK);
			return true;
		}
	}

	// ------------------------------------------------------------------
	// 1 阶技能 4：神圣阅读（阅读卷轴后 10 回合内共回 3/6 血量，未受击减重力 CD 1/3）
	// ------------------------------------------------------------------
	public static void onHeroReadScroll(Hero hero) {
		if (!isPucciOrMih(hero)) return;
		int lvl = talentLvl(hero, MobTalent.PUCCI_SACRED_READING);
		if (lvl <= 0) return;
		PucciSacredReadingBuff buff = Buff.affect(hero, PucciSacredReadingBuff.class);
		buff.reset(lvl >= 2 ? 6 : 3, lvl >= 2 ? 3 : 1);
	}

	public static void onHeroHitDuringReading(Hero hero) {
		if (hero == null) return;
		PucciSacredReadingBuff b = hero.buff(PucciSacredReadingBuff.class);
		if (b != null) b.damaged = true;
	}

	public static class PucciSacredReadingBuff extends Buff {
		{ type = buffType.POSITIVE; }
		private int turnsLeft = 10;
		private int totalHeal = 3;
		private int cdReduce = 1;
		private float accum = 0f;
		public boolean damaged = false;

		void reset(int heal, int reduce) {
			this.turnsLeft = 10;
			this.totalHeal = heal;
			this.cdReduce = reduce;
			this.accum = 0f;
			this.damaged = false;
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			accum += totalHeal / 10f;
			if (accum >= 0.999f) {
				int h = (int) Math.floor(accum + 0.001f);
				accum -= h;
				hero.HP = Math.min(hero.HT, hero.HP + h);
				if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+" + h);
			}
			turnsLeft--;
			if (turnsLeft <= 0) {
				if (!damaged) {
					PucciGravityCooldown cd = hero.buff(PucciGravityCooldown.class);
					if (cd != null) {
						cd.reduceCooldownBy(cdReduce);
					}
					GLog.p("神圣阅读：诵读期间未受伤害，重力操控冷却减少 " + cdReduce + " 回合！");
				}
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override public int icon() { return BuffIndicator.HEALING; }
		@Override public String iconTextDisplay() { return Integer.toString(turnsLeft); }
		@Override public String toString() { return "神圣阅读"; }
		@Override public String desc() { return "剩余 " + turnsLeft + " 回合（累计治疗 " + totalHeal + " 点，期间未受攻击减少重力操控冷却 " + cdReduce + " 回合）。"; }

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("turns", turnsLeft);
			b.put("heal", totalHeal);
			b.put("reduce", cdReduce);
			b.put("accum", accum);
			b.put("dmg", damaged);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			turnsLeft = b.getInt("turns");
			totalHeal = b.getInt("heal");
			cdReduce = b.getInt("reduce");
			accum = b.getFloat("accum");
			damaged = b.getBoolean("dmg");
		}
	}

	// ------------------------------------------------------------------
	// 2 阶技能 1：陨石坠（3×3 -> 7×7 -> 落地 30~45，+2 中心+50%、1格+30%，弹道可格挡，不吃重量反转）
	// ------------------------------------------------------------------
	public static class PucciMeteorCooldown extends FlavourBuff {
		{ type = buffType.NEUTRAL; }
		@Override public int icon() { return BuffIndicator.TIME; }
		@Override public String iconTextDisplay() { return Integer.toString((int) Math.ceil(visualcooldown())); }
		@Override public String toString() { return "陨石坠冷却"; }
		@Override public String desc() { return "剩余冷却 " + (int) Math.ceil(visualcooldown()) + " 回合。"; }
	}

	public static class PucciMeteorBuff extends Buff {
		{ type = buffType.POSITIVE; }
		public int center = -1;
		public int stage = 0; // 1 = 3x3, 2 = 7x7

		public void start(int cell) {
			this.center = cell;
			this.stage = 1;
			mark(cell, 1);
			spend(TICK);
		}

		private static void mark(int c, int r) {
			if (Dungeon.level == null || c < 0 || c >= Dungeon.level.length()) return;
			for (int i = 0; i < Dungeon.level.length(); i++) {
				if (Dungeon.level.insideMap(i) && !Dungeon.level.solid[i] && Dungeon.level.distance(c, i) <= r) {
					GameScene.targetedCell(i, 1.0f);
				}
			}
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero) || Dungeon.level == null) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (stage == 1) {
				stage = 2;
				mark(center, 3);
				spend(TICK);
				return true;
			}
			// 落地结算（所有单位含友方，弹道伤害但不触发重量反转）
			PucciVfx.playMeteor(center);
			Game.runOnRenderThread(() -> {
				PixelScene.shake(5f, 0.55f);
				PucciVfx.playPackSound(Assets.Sounds.PUCCI_METEOR_IMPACT, Assets.Sounds.BLAST, 0.90f, 0.95f);
			});
			int lvl = talentLvl(hero, MobTalent.PUCCI_METEOR);
			GravityProjectileSource src = new GravityProjectileSource(true);
			for (Char ch : Actor.chars().toArray(new Char[0])) {
				if (ch == null || !ch.isAlive()) continue;
				int dist = Dungeon.level.distance(ch.pos, center);
				if (dist > 3) continue;
				int dmg = rollScaledSpellPhysical(hero, 30, 45, ch);
				if (lvl >= 2 && ch.alignment == Char.Alignment.ENEMY) {
					if (dist == 0) dmg = Math.round(dmg * 1.50f);
					else if (dist == 1) dmg = Math.round(dmg * 1.30f);
				}
				dmg = Math.max(0, dmg - ch.drRoll());
				ch.damage(dmg, src);
			}
			Buff.affect(hero, PucciMeteorCooldown.class, METEOR_CD);
			detach();
			return true;
		}

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("center", center);
			b.put("stage", stage);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			center = b.getInt("center");
			stage = b.getInt("stage");
		}
	}

	// ------------------------------------------------------------------
	// 2 阶技能 3：重力立场（2 格 -20%，+2 1 格 -50%，BOSS 减半）
	// ------------------------------------------------------------------
	public static float gravityFieldSpeedMultiplier(Char ch) {
		Hero hero = Dungeon.hero;
		if (hero == null || ch == null || ch == hero || ch.alignment != Char.Alignment.ENEMY) return 1f;
		if (Dungeon.level == null || !isPucciOrMih(hero)) return 1f;
		int lvl = talentLvl(hero, MobTalent.PUCCI_GRAVITY_FIELD);
		if (lvl <= 0) return 1f;
		int dist = Dungeon.level.distance(hero.pos, ch.pos);
		float slow = 0f;
		if (lvl >= 2 && dist <= 1) slow = 0.50f;
		else if (dist <= 2) slow = 0.20f;
		if (slow <= 0f) return 1f;
		if (Char.hasProp(ch, Char.Property.BOSS)) slow *= 0.5f;
		return Math.max(0.1f, 1f - slow);
	}

	// ------------------------------------------------------------------
	// 2 阶技能 4：月光（夜晚脱战 5 回合后每 5/4 回合回 1 点血量）
	// ------------------------------------------------------------------
	public static boolean isNightNow() {
		Calendar cal = GregorianCalendar.getInstance();
		int hour = cal.get(Calendar.HOUR_OF_DAY);
		return hour < 8 || hour > 19;
	}

	public static class PucciMoonlightBuff extends Buff {
		private int calmTurns = 0;
		private int healTurns = 0;

		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !isPucciOrMih((Hero) target)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			int lvl = talentLvl(hero, MobTalent.PUCCI_MOONLIGHT);
			if (lvl <= 0) {
				detach();
				return true;
			}
			if (isNightNow() && !JianXianTalentFuncs.enemyInSight(hero)) {
				if (calmTurns < 5) {
					calmTurns++;
				} else {
					healTurns++;
					int need = lvl >= 2 ? 4 : 5;
					if (healTurns >= need) {
						healTurns = 0;
						if (hero.HP < hero.HT) {
							hero.HP = Math.min(hero.HT, hero.HP + 1);
							if (hero.sprite != null) hero.sprite.showStatus(CharSprite.POSITIVE, "+1");
						}
					}
				}
			} else {
				calmTurns = 0;
				healTurns = 0;
			}
			spend(TICK);
			return true;
		}
	}

	// ------------------------------------------------------------------
	// 被动：天堂制造时间自动加速（场上存在敌人时叠加；无敌人每回合 -3%；跨层清零）
	// ------------------------------------------------------------------
	public static final float ACCEL_DECAY_STEP = 0.03f;

	/** 当前楼层是否存在存活敌人（供时间自动加速判定）。 */
	public static boolean hasAliveEnemyOnFloor() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m != null && m.isAlive() && m.alignment == Char.Alignment.ENEMY) {
				return true;
			}
		}
		return false;
	}

	/** 供下楼层或事件主动重置时间自动加速层数。 */
	public static void resetTimeAccel(Hero hero) {
		if (hero == null) return;
		PucciTimeAccelBuff b = hero.buff(PucciTimeAccelBuff.class);
		if (b != null) {
			b.reset();
			b.syncFloor();
		}
	}

	/** 查询普奇专属主动技能剩余冷却回合（供 WndMobSkills 展示与置灰）。 */
	public static int cooldownOf(Hero hero, MobTalent talent) {
		if (hero == null || talent == null) return 0;
		FlavourBuff cd = null;
		if (talent == MobTalent.PUCCI_GRAVITY) cd = hero.buff(PucciGravityCooldown.class);
		else if (talent == MobTalent.PUCCI_WEIGHT_REV) cd = hero.buff(WeightReversalCooldown.class);
		else if (talent == MobTalent.PUCCI_METEOR) cd = hero.buff(PucciMeteorCooldown.class);
		if (cd == null) return 0;
		return Math.max(0, (int) Math.ceil(cd.visualcooldown()));
	}

	/** 秘术冲拳：按剩余比例削减普奇 3 个专属主动技能冷却。 */
	public static void reduceCooldowns(Hero hero, float pct) {
		if (hero == null || pct <= 0f) return;
		reduceFlavourByPct(hero.buff(PucciGravityCooldown.class), pct);
		reduceFlavourByPct(hero.buff(WeightReversalCooldown.class), pct);
		reduceFlavourByPct(hero.buff(PucciMeteorCooldown.class), pct);
	}

	/** 冰霜法典：按固定回合数削减普奇 3 个专属主动技能冷却。 */
	public static void reduceCooldownsBy(Hero hero, int turns) {
		if (hero == null || turns <= 0) return;
		reduceFlavourByTurns(hero.buff(PucciGravityCooldown.class), turns);
		reduceFlavourByTurns(hero.buff(WeightReversalCooldown.class), turns);
		reduceFlavourByTurns(hero.buff(PucciMeteorCooldown.class), turns);
	}

	private static void reduceFlavourByPct(FlavourBuff cd, float pct) {
		if (cd == null) return;
		float left = cd.visualcooldown();
		if (left > 0f) cd.reduceCooldownBy(left * pct);
	}

	private static void reduceFlavourByTurns(FlavourBuff cd, int turns) {
		if (cd == null) return;
		float left = cd.visualcooldown();
		if (left > 0f) cd.reduceCooldownBy(Math.min(turns, left));
	}

	public static class PucciTimeAccelBuff extends Buff {
		{ type = buffType.POSITIVE; }
		public float bonus = 0f; // 0.05 = +5%
		private int outOfBossCombat = 0;
		private int floorDepth = -1;
		private int floorBranch = -1;

		public float speedMultiplier() {
			return 1f + bonus;
		}

		public void reset() {
			bonus = 0f;
			outOfBossCombat = 0;
		}

		void syncFloor() {
			floorDepth = Dungeon.depth;
			floorBranch = Dungeon.branch;
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !isMadeInHeaven((Hero) target)) {
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (floorDepth != Dungeon.depth || floorBranch != Dungeon.branch) {
				if (floorDepth >= 0 && bonus > 0f) {
					GLog.i("进入新楼层，时间加速层数已重置。");
				}
				reset();
				syncFloor();
			}
			boolean hasEnemy = hasAliveEnemyOnFloor();
			if (!hasEnemy) {
				outOfBossCombat = 0;
				bonus = Math.max(0f, bonus - ACCEL_DECAY_STEP);
			} else if (Dungeon.bossLevel()) {
				if (JianXianTalentFuncs.enemyInSight(hero)) {
					outOfBossCombat = 0;
					bonus += ACCEL_BOSS_STEP;
				} else {
					outOfBossCombat++;
					if (outOfBossCombat >= ACCEL_BOSS_RESET_TURNS) {
						bonus = 0f;
					}
				}
			} else {
				outOfBossCombat = 0;
				bonus = Math.min(ACCEL_NORMAL_CAP, bonus + ACCEL_NORMAL_STEP);
			}
			spend(TICK);
			return true;
		}

		@Override public int icon() { return BuffIndicator.HASTE; }
		@Override public String iconTextDisplay() { return Math.round(bonus * 100f) + "%"; }
		@Override public String toString() { return "时间自动加速"; }
		@Override public String desc() {
			return "当前时间加速：+" + Math.round(bonus * 100f) + "%（需场上有敌人方可加速，无敌人时每回合衰减3%；下楼层或受任意控制打断清零；不受 BOSS 限速影响）。";
		}

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("bonus", bonus);
			b.put("ooc", outOfBossCombat);
			b.put("fdepth", floorDepth);
			b.put("fbranch", floorBranch);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			bonus = b.getFloat("bonus");
			outOfBossCombat = b.getInt("ooc");
			floorDepth = b.contains("fdepth") ? b.getInt("fdepth") : Dungeon.depth;
			floorBranch = b.contains("fbranch") ? b.getInt("fbranch") : Dungeon.branch;
		}
	}

	public static float timeAccelMultiplier(Hero hero) {
		if (!isMadeInHeaven(hero)) return 1f;
		PucciTimeAccelBuff b = hero.buff(PucciTimeAccelBuff.class);
		return b == null ? 1f : b.speedMultiplier();
	}

	/** 供 Char.add 调用：任意控制效果打断时间自动加速。 */
	public static void onHeroControlled(Hero hero, Class<?> buffClass) {
		if (!isMadeInHeaven(hero) || buffClass == null) return;
		if (Pucci.isControlEffect(buffClass)) {
			PucciTimeAccelBuff b = hero.buff(PucciTimeAccelBuff.class);
			if (b != null && b.bonus > 0f) {
				b.reset();
				GLog.w("时间加速被打断，加速层数已清零！");
			}
		}
	}

	/** 每回合确保普奇 / 天堂制造被动追踪器挂载。 */
	public static void ensurePassives(Hero hero) {
		if (!isPucciOrMih(hero)) return;
		if (talentLvl(hero, MobTalent.PUCCI_DEVOTION) > 0 && hero.buff(PucciDevotionTracker.class) == null) {
			Buff.affect(hero, PucciDevotionTracker.class);
		}
		if (talentLvl(hero, MobTalent.PUCCI_MOONLIGHT) > 0 && hero.buff(PucciMoonlightBuff.class) == null) {
			Buff.affect(hero, PucciMoonlightBuff.class);
		}
		if (isMadeInHeaven(hero) && hero.buff(PucciTimeAccelBuff.class) == null) {
			Buff.affect(hero, PucciTimeAccelBuff.class);
		}
	}

	// ------------------------------------------------------------------
	// 进化条件：天狗面具受怪攻击 HP<10 达 5 次 -> 第 6 次无其他免死手段时免疫死亡进化
	// ------------------------------------------------------------------
	private static boolean hasTenguMask(Hero hero) {
		if (hero == null || hero.belongings == null) return false;
		return hero.belongings.getItem(TengusMask.class) != null;
	}

	private static boolean hasOtherDeathPrevention(Hero hero) {
		if (hero == null) return false;
		if (hero.availableAnkh() != null) return true;
		if (hero.belongings != null && hero.belongings.getItem(LionHelmet.class) != null) return true;
		if (hero.belongings != null && hero.belongings.armor instanceof LionHelmet) return true;
		if (ImmortalCloakFuncs.carryingImmortalCloak(hero)) return true;
		if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class) != null) return true;
		if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanHold.class) != null) return true;
		if (Dungeon.hasLegendTalent(LegendTalent.DYING_COUNTER)) return true;
		return false;
	}

	/**
	 * 受击结算后（未死亡）：若持有天狗面具且被怪物攻击导致 HP < 10，累计进化计数。
	 */
	public static void onHeroDamagedByMob(Hero hero, Object src, int hpAfter) {
		if (hero == null || hero.mobForm == null) return;
		if (MobForm.currentKind(hero) != MobKind.PUCCI || hero.mobForm.pucciEvolved) return;
		if (!(src instanceof Mob)) return;
		if (!hasTenguMask(hero)) return;
		if (hpAfter > 0 && hpAfter < EVOLVE_LOW_HP_THRESHOLD) {
			hero.mobForm.pucciLowHpCount++;
			int c = hero.mobForm.pucciLowHpCount;
			if (c >= EVOLVE_REQUIRED_HITS) {
				GLog.h("天狗面具与你的灵魂共鸣已达极限（" + c + "/5）——下次死亡将触及天堂！");
			} else {
				GLog.i("天狗面具微微震颤（" + c + "/" + EVOLVE_REQUIRED_HITS + "）。");
			}
		}
	}

	/**
	 * 致命伤害拦截：第 6 次（pucciLowHpCount >= 5）无任何其他免死手段时免疫死亡并进化「天堂制造」。
	 * @return true 表示已免疫此次死亡并完成进化。
	 */
	public static boolean tryTriggerEvolutionOnFatal(Hero hero, Object src) {
		if (hero == null || hero.mobForm == null) return false;
		if (MobForm.currentKind(hero) != MobKind.PUCCI || hero.mobForm.pucciEvolved) return false;
		if (!(src instanceof Mob)) return false;
		if (!hasTenguMask(hero)) return false;
		if (hero.mobForm.pucciLowHpCount < EVOLVE_REQUIRED_HITS) return false;
		if (hasOtherDeathPrevention(hero)) return false;

		evolveToMadeInHeaven(hero);
		return true;
	}

	public static void evolveToMadeInHeaven(Hero hero) {
		if (hero == null || hero.mobForm == null) return;
		hero.mobForm.pucciEvolved = true;
		// 保留一阶已点天赋，仅切换形态与模型！
		hero.mobForm.kind = MobKind.MADE_IN_HEAVEN.name();
		hero.HP = hero.HT;
		for (Buff b : hero.buffs().toArray(new Buff[0])) {
			if (b != null && (b.type == Buff.buffType.NEGATIVE
					|| b instanceof Curse || b instanceof Doom)) {
				b.detach();
			}
		}
		MobForm.refreshSprite(hero);
		Buff.affect(hero, PucciTimeAccelBuff.class);

		PucciVfx.playHeavenAscension(hero.pos);
		Game.runOnRenderThread(() -> {
			PixelScene.shake(5f, 0.7f);
			try {
				Music.INSTANCE.play(Assets.Music.PUCCI_PHASE2, false);
			} catch (RuntimeException ignored) {
			}
			PucciVfx.playPackSound(Assets.Sounds.PUCCI_ASCEND, Assets.Sounds.BLAST, 0.95f, 1.1f);
		});
		GLog.h("光芒从你体内迸裂——你已超越天堂，进化为「天堂制造」！生命全满并清除所有负面效果！");
	}
}

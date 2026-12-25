package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LongquanyiDragonScale;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.LongquanyiDragonSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 第五阶段 BOSS「龙泉驿巨龙」。
 *
 * 龙身、龙鳞掉落和技能演出先复用现有精灵与粒子特效，
 * 正式 gpt-image-2.6-flare 素材接入后替换 spriteClass 即可。
 */
public class LongquanyiDragon extends Mob {

	private int fireballCooldown = 5;
	private int breathCooldown = 3;
	private int earthquakeCooldown = 12;
	private int flightCooldown = 7;

	private int fireballCharge;
	private int breathCharge;
	private int earthquakeCharge;
	private int flightTurns;

	private ArrayList<Integer> fireballTargets = new ArrayList<>();
	private int breathTargetPos = -1;
	private ArrayList<Integer> rockTargets = new ArrayList<>();
	private int rockPendingTurns;

	// 开场演出状态（0=已完成, 1=龙吼后等待3回合标记, 2=标记三排准备扫射）
	private int introStage;
	private int introTimer;
	private boolean introEggTriggered;
	private ArrayList<Integer> introRows = new ArrayList<>();

	// 龙族血脉
	private boolean bloodlineTriggered;
	private boolean bloodlineRoarPending;
	private boolean bloodlineArmorActive;
	private int bloodlinePauseTurns;
	private int hatchCursor;

	// 龙鳞被动
	private int scaleDamage;
	private int scaleMaxStacks;
	private int scaleStacks;
	private int scaleDefenseBonus;
	private int scaleLostCount;

	// 绝命头目/词条模式：受控时获得25%可叠加韧性，持续5回合
	private int tenacityStacks;
	private int tenacityTurns;

	private boolean finished;

	private static final String FIREBALL_CD = "dragon_fireball_cd";
	private static final String BREATH_CD = "dragon_breath_cd";
	private static final String EARTHQUAKE_CD = "dragon_earthquake_cd";
	private static final String FLIGHT_CD = "dragon_flight_cd";
	private static final String FIREBALL_CHARGE = "dragon_fireball_charge";
	private static final String BREATH_CHARGE = "dragon_breath_charge";
	private static final String EARTHQUAKE_CHARGE = "dragon_earthquake_charge";
	private static final String FLIGHT_TURNS = "dragon_flight_turns";
	private static final String FIREBALL_TARGETS = "dragon_fireball_targets";
	private static final String BREATH_TARGET = "dragon_breath_target";
	private static final String ROCK_TARGETS = "dragon_rock_targets";
	private static final String ROCK_PENDING = "dragon_rock_pending";
	private static final String INTRO_STAGE = "dragon_intro_stage";
	private static final String INTRO_TIMER = "dragon_intro_timer";
	private static final String INTRO_EGG = "dragon_intro_egg";
	private static final String INTRO_ROWS = "dragon_intro_rows";
	private static final String BLOODLINE_TRIGGERED = "dragon_bloodline_triggered";
	private static final String BLOODLINE_ROAR = "dragon_bloodline_roar";
	private static final String BLOODLINE_ARMOR = "dragon_bloodline_armor";
	private static final String BLOODLINE_PAUSE = "dragon_bloodline_pause";
	private static final String HATCH_CURSOR = "dragon_hatch_cursor";
	private static final String SCALE_DAMAGE = "dragon_scale_damage";
	private static final String SCALE_MAX_STACKS = "dragon_scale_max_stacks";
	private static final String SCALE_STACKS = "dragon_scale_stacks";
	private static final String SCALE_DEFENSE = "dragon_scale_defense";
	private static final String SCALE_LOST = "dragon_scale_lost";
	private static final String TENACITY_STACKS = "dragon_tenacity_stacks";
	private static final String TENACITY_TURNS = "dragon_tenacity_turns";

	{
		spriteClass = LongquanyiDragonSprite.class;
		HP = HT = BossAffixFuncs.bossHp(7000, 0);
		defenseSkill = 40;
		EXP = 50;
		properties.add(Property.BOSS);
		properties.add(Property.LARGE);
		immunities.add(Fire.class);
		immunities.add(Burning.class);

		HUNTING = new Hunting() {
			@Override
			public boolean act(boolean enemyInFOV, boolean justAlerted) {
				tickSkillTimers();

				// 开场剧情推进
				if (introStage > 0) {
					advanceIntro();
					spend(TICK);
					return true;
				}

				// 龙族血脉暂停/怒吼
				if (bloodlinePauseTurns > 0) {
					bloodlinePauseTurns--;
					spend(TICK);
					return true;
				}
				if (bloodlineRoarPending) {
					roarBloodline();
					spend(TICK);
					return true;
				}

				// 龙族血脉触发后：每回合自动按顺序孵化1枚龙蛋（不占巨龙行动回合）
				advanceHatchQueue();

				// 绝命头目/词条模式：震地后的落石结算
				if (rockPendingTurns > 0) {
					rockPendingTurns--;
					if (rockPendingTurns <= 0) {
						resolveFallingRocks();
					}
				}

				// 蓄力技能结算
				if (fireballCharge > 0) {
					fireballCharge--;
					if (fireballCharge <= 0) {
						castFireballBurst();
						fireballCooldown = 7;
					} else {
						telegraphFireballTargets();
					}
					spend(TICK);
					return true;
				}
				if (breathCharge > 0) {
					breathCharge--;
					if (breathCharge <= 0) {
						castFlameBreath();
						breathCooldown = 9;
					} else {
						telegraphBreathCone();
					}
					spend(TICK);
					return true;
				}
				if (earthquakeCharge > 0 && flightTurns <= 0) {
					earthquakeCharge--;
					if (earthquakeCharge == 1) {
						telegraphEarthquake(4);
					} else if (earthquakeCharge <= 0) {
						castEarthquake();
						earthquakeCooldown = 20;
					}
					spend(TICK);
					return true;
				}

				if (enemyInFOV && enemy == Dungeon.hero) {
					Hero hero = (Hero) enemy;
					if (flightCooldown <= 0 && flightTurns <= 0) {
						flightTurns = 6;
						flying = true;
						flightCooldown = 15;
						if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playFlyAnim();
						if (sprite != null) sprite.showStatus(CharSprite.NEUTRAL, Messages.get(LongquanyiDragon.class, "flight"));
						spend(TICK);
						return true;
					}
					if (fireballCooldown <= 0) {
						fireballCharge = 1;
						prepareFireballTargets(hero);
						telegraphFireballTargets();
						if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(LongquanyiDragon.class, "fireball_charge"));
						spend(TICK);
						return true;
					}
					if (breathCooldown <= 0) {
						breathCharge = 1;
						breathTargetPos = hero.pos;
						telegraphBreathCone();
						if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(LongquanyiDragon.class, "breath_charge"));
						spend(TICK);
						return true;
					}
					if (earthquakeCooldown <= 0 && flightTurns <= 0) {
						earthquakeCharge = 2;
						telegraphEarthquake(2);
						if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(LongquanyiDragon.class, "earthquake_charge"));
						spend(TICK);
						return true;
					}
				}
				return super.act(enemyInFOV, justAlerted);
			}
		};
	}

	public void startHallsEncounter(Hero hero) {
		startHallsEncounter(hero, false);
	}

	public void startHallsEncounter(Hero hero, boolean triggeredByEgg) {
		BossAffixFuncs.applyToBoss(this);
		refreshScales();
		introStage = 1;
		introTimer = 3;
		introEggTriggered = triggeredByEgg;
		introRows.clear();
		BossHealthBar.setRevealProgress(0f);
		if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playRoarAnim();
		if (sprite != null) sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "roar"));
		Sample.INSTANCE.play(Assets.Sounds.BOSS, 0.8f, 0.7f);
		if (hero != null) {
			aggro(hero);
			target = hero.pos;
		}
	}

	private void refreshScales() {
		scaleMaxStacks = Random.IntRange(4, 9);
		scaleStacks = scaleMaxStacks;
		scaleDefenseBonus = scaleMaxStacks;
		scaleLostCount = 0;
		scaleDamage = 0;
	}

	private void advanceIntro() {
		if (Dungeon.level == null) {
			introStage = 0;
			BossHealthBar.setRevealProgress(1f);
			return;
		}
		if (introStage == 1) {
			introTimer--;
			float progress = Math.max(0f, Math.min(0.6f, (3 - introTimer) * 0.2f));
			BossHealthBar.setRevealProgress(progress);
			if (introTimer <= 0) {
				pickIntroRows();
				telegraphIntroRows();
				introStage = 2;
			}
		} else if (introStage == 2) {
			executeIntroSweep();
			introStage = 0;
			BossHealthBar.setRevealProgress(1f);
		}
	}

	private void pickIntroRows() {
		introRows.clear();
		int height = Dungeon.level.height();
		Hero hero = Dungeon.hero;
		boolean hasSmoke = false;
		if (hero != null && Dungeon.level.blobs.get(SmokeScreen.class) != null) {
			hasSmoke = Dungeon.level.blobs.get(SmokeScreen.class).cur[hero.pos] > 0;
		}
		if (introEggTriggered && hero != null && !hasSmoke) {
			int hy = hero.pos / Dungeon.level.width();
			for (int dy = -1; dy <= 1; dy++) {
				int r = hy + dy;
				if (r >= 1 && r < height - 1) introRows.add(r);
			}
		}
		while (introRows.size() < 3) {
			int r = Random.IntRange(1, Math.max(1, height - 2));
			if (!introRows.contains(r)) introRows.add(r);
		}
	}

	private void telegraphIntroRows() {
		int width = Dungeon.level.width();
		for (int row : introRows) {
			for (int x = 1; x < width - 1; x++) {
				int cell = x + row * width;
				if (Dungeon.level.passable[cell]) {
					CellEmitter.get(cell).burst(FlameParticle.FACTORY, 2);
				}
			}
		}
		PixelScene.shake(2f, 0.4f);
	}

	private void executeIntroSweep() {
		int width = Dungeon.level.width();
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.9f, 0.85f);
		PixelScene.shake(4f, 0.7f);
		for (int row : introRows) {
			for (int x = 1; x < width - 1; x++) {
				int cell = x + row * width;
				if (!Dungeon.level.passable[cell]) continue;
				GameScene.add(Blob.seed(cell, 10, Fire.class));
				CellEmitter.get(cell).burst(FlameParticle.FACTORY, 3);
				Char ch = Actor.findChar(cell);
				if (ch != null && ch != this && ch.isAlive()) {
					ch.damage(Random.NormalIntRange(15, 20), ElementalStoneFuncs.FIRE_DAMAGE);
				}
			}
		}
		introRows.clear();
	}

	private void tickSkillTimers() {
		if (fireballCooldown > 0) fireballCooldown--;
		if (breathCooldown > 0) breathCooldown--;
		// 震地仅在非飞行状态冷却
		if (flightTurns <= 0 && earthquakeCooldown > 0) earthquakeCooldown--;
		if (flightCooldown > 0) flightCooldown--;
		if (flightTurns > 0) {
			flightTurns--;
			if (flightTurns == 0) {
				flying = false;
				if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playIdleAnim();
			}
		}
		if (tenacityTurns > 0) {
			tenacityTurns--;
			if (tenacityTurns == 0) tenacityStacks = 0;
		}
		if (bloodlineArmorActive && isAlive()) {
			int heal = Math.max(1, Math.round(HT * (BossAffixFuncs.harderAffixChallenge() ? 0.05f : 0.03f)));
			HP = Math.min(HT, HP + heal);
		}
	}

	@Override
	public boolean isBossMob() {
		return true;
	}

	@Override
	public CharSprite sprite() {
		return new LongquanyiDragonSprite();
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(30, 40);
	}

	@Override
	public int attackSkill(Char target) {
		return 60;
	}

	@Override
	public int defenseSkill(Char enemy) {
		int base = super.defenseSkill(enemy);
		if (flightTurns > 0) {
			// 飞行状态对非弹道攻击闪避值提升 100%
			boolean ranged = enemy != null && Dungeon.level != null && !Dungeon.level.adjacent(pos, enemy.pos);
			return ranged ? base : base * 2;
		}
		return base;
	}

	@Override
	public int drRoll() {
		float defMul = Math.max(0f, 1f - 0.05f * scaleLostCount);
		int scaleDr = Math.round(Math.max(0, scaleDefenseBonus) * defMul);
		return super.drRoll() + scaleDr;
	}

	private float physicalReduction() {
		// 基础 25% + 龙鳞 25% - 每掉1鳞 2%（最低回到基础 25%）
		float scaleBonus = scaleStacks > 0 ? Math.max(0f, 0.25f - 0.02f * scaleLostCount) : 0f;
		return 0.25f + scaleBonus;
	}

	private float magicReduction() {
		float scaleBonus = scaleStacks > 0 ? Math.max(0f, 0.25f - 0.02f * scaleLostCount) : 0f;
		return 0.25f + scaleBonus;
	}

	@Override
	public float resist(Class effect) {
		if (BossAffixFuncs.harderAffixChallenge() && tenacityStacks > 0
				&& (effect == Paralysis.class || effect == Terror.class
				|| effect == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class
				|| effect == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow.class
				|| effect == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class
				|| effect == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness.class
				|| effect == com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class)) {
			return Math.max(0.25f, 1f - tenacityStacks * 0.25f) * super.resist(effect);
		}
		return super.resist(effect);
	}

	@Override
	public boolean add(Buff buff) {
		boolean added = super.add(buff);
		if (added && buff != null && buff.type == Buff.buffType.NEGATIVE
				&& BossAffixFuncs.harderAffixChallenge()) {
			if (buff instanceof Paralysis || buff instanceof Terror
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness
					|| buff instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo) {
				tenacityStacks = Math.min(4, tenacityStacks + 1);
				tenacityTurns = 5;
				if (sprite != null) {
					sprite.showStatus(CharSprite.NEUTRAL,
							Messages.get(this, "tenacity", tenacityStacks * 25));
				}
			}
		}
		return added;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (src instanceof WandOfBlastWave.Knockback) return;
		if (dmg > 0 && !trueDamageFloat) {
			boolean phys = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(src);
			boolean magic = BossAffixFuncs.isMagicDamageSrc(src);
			if (phys || magic) {
				int raw = dmg;
				float red = phys ? physicalReduction() : magicReduction();
				dmg = Math.max(1, Math.round(dmg * (1f - red)));
				scaleDamage += raw;
				boolean explosion = src != null && (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
						|| src.getClass().getSimpleName().toLowerCase().contains("explosion"));
				if (explosion) dropScale();
				while (scaleDamage >= 100) {
					scaleDamage -= 100;
					dropScale();
				}
			}
		}
		super.damage(dmg, src);
	}

	@Override
	protected int adjustHealthDamage(int damage, Object source) {
		if (!bloodlineTriggered && HP >= HT / 2 && HP - damage < HT / 2) {
			bloodlineTriggered = true;
			bloodlinePauseTurns = 1;
			bloodlineRoarPending = true;
			clearNegativeBuffs();
			hatchCursor = 0;
			if (sprite != null) sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "bloodline"));
			return 0;
		}
		if (bloodlineArmorActive) {
			if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource(source)) {
				return 0;
			}
			return Math.min(damage, Math.max(1, Math.round(HT * 0.10f)));
		}
		return super.adjustHealthDamage(damage, source);
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return bloodlinePauseTurns > 0 || bloodlineRoarPending || super.isInvulnerable(effect);
	}

	private void clearNegativeBuffs() {
		for (Buff b : buffs().toArray(new Buff[0])) {
			if (b.type == Buff.buffType.NEGATIVE) b.detach();
		}
	}

	private void roarBloodline() {
		bloodlineRoarPending = false;
		bloodlineArmorActive = true;
		clearNegativeBuffs();
		Sample.INSTANCE.play(Assets.Sounds.BOSS, 1f, 0.6f);
		PixelScene.shake(5f, 0.8f);
		if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playRoarAnim();
		if (sprite != null) sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "roar"));
		// 恐惧全场非玩家敌人 5 回合
		for (Char ch : Actor.chars()) {
			if (ch != this && ch != Dungeon.hero && ch.isAlive() && ch.alignment == Alignment.ENEMY) {
				Terror terror = Buff.affect(ch, Terror.class, 5f);
				if (terror != null) terror.object = id();
			}
		}
		// 绝命头目/词条模式：对玩家造成 5 回合眩晕（麻痹）
		if (Dungeon.hero != null && Dungeon.hero.isAlive()
				&& BossAffixFuncs.harderAffixChallenge()) {
			Buff.affect(Dungeon.hero, Paralysis.class, 5f);
		}
		hatchCursor = 0;
	}

	private void advanceHatchQueue() {
		if (!bloodlineTriggered || hatchCursor >= 4 || Dungeon.level == null) return;
		ArrayList<LongquanyiDragonEgg> eggs = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof LongquanyiDragonEgg && mob.isAlive()) eggs.add((LongquanyiDragonEgg) mob);
		}
		eggs.sort((a, b) -> Integer.compare(a.pos, b.pos));
		if (hatchCursor < eggs.size()) eggs.get(hatchCursor).forceHatch();
		hatchCursor++;
	}

	private void prepareFireballTargets(Hero hero) {
		fireballTargets.clear();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int c = hero.pos + offset;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c] && c != hero.pos) {
				fireballTargets.add(c);
				break;
			}
		}
		int count = BossAffixFuncs.harderAffixChallenge() ? 5 : 3;
		int guard = 0;
		while (fireballTargets.size() < count && guard++ < 500) {
			int c = Random.Int(Dungeon.level.length());
			if (Dungeon.level.passable[c] && c != hero.pos && !fireballTargets.contains(c)) {
				fireballTargets.add(c);
			}
		}
	}

	private void telegraphFireballTargets() {
		for (int center : fireballTargets) {
			CellEmitter.get(center).burst(FlameParticle.FACTORY, 4);
			for (int offset : PathFinder.NEIGHBOURS8) {
				int c = center + offset;
				if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c]) {
					CellEmitter.get(c).burst(FlameParticle.FACTORY, 1);
				}
			}
		}
	}

	private void castFireballBurst() {
		if (fireballTargets.isEmpty() && Dungeon.hero != null) prepareFireballTargets(Dungeon.hero);
		int bonus = BossAffixFuncs.harderAffixChallenge() ? 10 : 0;
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.8f, 0.9f);
		for (int center : fireballTargets) {
			CellEmitter.get(center).burst(FlameParticle.FACTORY, 8);
			for (Char ch : Actor.chars()) {
				if (ch == this || !ch.isAlive() || Dungeon.level.distance(center, ch.pos) > 1) continue;
				int physical = Random.NormalIntRange(15 + bonus, 25 + bonus);
				int fire = Random.NormalIntRange(5 + bonus, 12 + bonus);
				if (ch.pos == center) {
					physical = Math.round(physical * 1.35f);
					fire = Math.round(fire * 1.35f);
				}
				ch.damage(physical, this);
				ch.damage(fire, ElementalStoneFuncs.FIRE_DAMAGE);
				if (Dungeon.level.flamable[ch.pos]) GameScene.add(Blob.seed(ch.pos, 10, Fire.class));
			}
		}
		fireballTargets.clear();
	}

	private void telegraphBreathCone() {
		if (breathTargetPos < 0 || Dungeon.level == null) return;
		int width = Dungeon.level.width();
		int sx = pos % width, sy = pos / width;
		int hx = breathTargetPos % width, hy = breathTargetPos / width;
		float vx = hx - sx, vy = hy - sy;
		float len = Math.max(1f, (float) Math.sqrt(vx * vx + vy * vy));
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (!Dungeon.level.passable[c]) continue;
			int cx = c % width, cy = c / width;
			float dx = cx - sx, dy = cy - sy;
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d <= 4f && d > 0f && (dx * vx + dy * vy) / (d * len) >= 0.707f) {
				CellEmitter.get(c).burst(FlameParticle.FACTORY, 2);
			}
		}
	}

	private void castFlameBreath() {
		if (breathTargetPos < 0 && Dungeon.hero != null) breathTargetPos = Dungeon.hero.pos;
		if (breathTargetPos < 0 || Dungeon.level == null) return;
		int width = Dungeon.level.width();
		int sx = pos % width, sy = pos / width;
		int hx = breathTargetPos % width, hy = breathTargetPos / width;
		float vx = hx - sx, vy = hy - sy;
		float len = Math.max(1f, (float) Math.sqrt(vx * vx + vy * vy));
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.9f, 0.8f);
		if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playBreathAnim();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			int cx = c % width, cy = c / width;
			float dx = cx - sx, dy = cy - sy;
			float d = (float) Math.sqrt(dx * dx + dy * dy);
			if (d > 4f || d == 0f || (dx * vx + dy * vy) / (d * len) < 0.707f) continue;
			if (Dungeon.level.passable[c]) {
				GameScene.add(Blob.seed(c, 10, Fire.class));
				CellEmitter.get(c).burst(FlameParticle.FACTORY, 3);
			}
			Char ch = Actor.findChar(c);
			if (ch != null && ch != this && ch.isAlive()) {
				ch.damage(Random.NormalIntRange(12, 22), ElementalStoneFuncs.FIRE_DAMAGE);
				Burning burn = Buff.affect(ch, Burning.class);
				if (burn != null) burn.reignite(ch, 6f);
			}
		}
		breathTargetPos = -1;
	}

	private void telegraphEarthquake(int range) {
		if (Dungeon.level == null) return;
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.passable[c] && Dungeon.level.distance(pos, c) <= range) {
				CellEmitter.get(c).burst(Speck.factory(Speck.ROCK), 1);
			}
		}
	}

	private void castEarthquake() {
		PixelScene.shake(5f, 0.7f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.9f, 0.8f);
		if (sprite instanceof LongquanyiDragonSprite) ((LongquanyiDragonSprite) sprite).playSlamAnim();
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.flying) continue;
			int distance = Dungeon.level.distance(pos, ch.pos);
			if (distance > 5) continue;
			int damage = Random.NormalIntRange(10, 20);
			float para = 2f;
			if (distance > 2) {
				damage = Math.max(1, damage / 2);
				para = 1f;
			}
			ch.damage(damage, this);
			Buff.affect(ch, Paralysis.class, para);
		}
		// 震地刷新龙鳞效果
		refreshScales();
		if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "scale_refresh"));

		// 绝命头目/词条模式：震击后标记4范围60%空格，下回合落石造成20~40物理伤害（含友方）
		if (BossAffixFuncs.harderAffixChallenge() && Dungeon.level != null) {
			rockTargets.clear();
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int c = 0; c < Dungeon.level.length(); c++) {
				if (Dungeon.level.passable[c] && Dungeon.level.distance(pos, c) <= 4) {
					candidates.add(c);
				}
			}
			int pickCount = Math.round(candidates.size() * 0.6f);
			Random.shuffle(candidates);
			for (int i = 0; i < Math.min(pickCount, candidates.size()); i++) {
				int cell = candidates.get(i);
				rockTargets.add(cell);
				CellEmitter.get(cell).burst(Speck.factory(Speck.ROCK), 2);
			}
			if (!rockTargets.isEmpty()) {
				rockPendingTurns = 1;
				if (sprite != null) sprite.showStatus(CharSprite.WARNING, Messages.get(this, "earthquake_rocks"));
			}
		}
	}

	private void resolveFallingRocks() {
		Sample.INSTANCE.play(Assets.Sounds.ROCKS, 1f, 0.7f);
		PixelScene.shake(4f, 0.5f);
		for (int cell : rockTargets) {
			CellEmitter.get(cell).burst(Speck.factory(Speck.ROCK), 5);
			Char ch = Actor.findChar(cell);
			if (ch != null && ch.isAlive()) {
				ch.damage(Random.NormalIntRange(20, 40), this);
			}
		}
		rockTargets.clear();
	}

	private void dropScale() {
		if (scaleStacks <= 0 || Dungeon.level == null) return;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.distance(pos, c) <= 2 && Dungeon.level.passable[c]
					&& Actor.findChar(c) == null && Dungeon.level.heaps.get(c) == null) cells.add(c);
		}
		if (!cells.isEmpty()) {
			int cell = Random.element(cells);
			Item scale = new LongquanyiDragonScale();
			Heap heap = Dungeon.level.drop(scale, cell);
			if (heap != null && heap.sprite != null) {
				heap.sprite.drop(pos);
			}
		}
		scaleStacks--;
		scaleLostCount++;
		scaleDefenseBonus = Math.max(0, scaleDefenseBonus - 1);
	}

	@Override
	public void die(Object cause) {
		if (finished) return;
		finished = true;
		BossHealthBar.setRevealProgress(1f);
		HallsBossLevel deathLevel = Dungeon.level instanceof HallsBossLevel ? (HallsBossLevel) Dungeon.level : null;
		super.die(cause);
		if (deathLevel != null) deathLevel.finishDragonFight(this, cause);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FIREBALL_CD, fireballCooldown);
		bundle.put(BREATH_CD, breathCooldown);
		bundle.put(EARTHQUAKE_CD, earthquakeCooldown);
		bundle.put(FLIGHT_CD, flightCooldown);
		bundle.put(FIREBALL_CHARGE, fireballCharge);
		bundle.put(BREATH_CHARGE, breathCharge);
		bundle.put(EARTHQUAKE_CHARGE, earthquakeCharge);
		bundle.put(FLIGHT_TURNS, flightTurns);
		bundle.put(FIREBALL_TARGETS, toIntArray(fireballTargets));
		bundle.put(BREATH_TARGET, breathTargetPos);
		bundle.put(ROCK_TARGETS, toIntArray(rockTargets));
		bundle.put(ROCK_PENDING, rockPendingTurns);
		bundle.put(INTRO_STAGE, introStage);
		bundle.put(INTRO_TIMER, introTimer);
		bundle.put(INTRO_EGG, introEggTriggered);
		bundle.put(INTRO_ROWS, toIntArray(introRows));
		bundle.put(BLOODLINE_TRIGGERED, bloodlineTriggered);
		bundle.put(BLOODLINE_ROAR, bloodlineRoarPending);
		bundle.put(BLOODLINE_ARMOR, bloodlineArmorActive);
		bundle.put(BLOODLINE_PAUSE, bloodlinePauseTurns);
		bundle.put(HATCH_CURSOR, hatchCursor);
		bundle.put(SCALE_DAMAGE, scaleDamage);
		bundle.put(SCALE_MAX_STACKS, scaleMaxStacks);
		bundle.put(SCALE_STACKS, scaleStacks);
		bundle.put(SCALE_DEFENSE, scaleDefenseBonus);
		bundle.put(SCALE_LOST, scaleLostCount);
		bundle.put(TENACITY_STACKS, tenacityStacks);
		bundle.put(TENACITY_TURNS, tenacityTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		fireballCooldown = bundle.contains(FIREBALL_CD) ? bundle.getInt(FIREBALL_CD) : 5;
		breathCooldown = bundle.contains(BREATH_CD) ? bundle.getInt(BREATH_CD) : 3;
		earthquakeCooldown = bundle.contains(EARTHQUAKE_CD) ? bundle.getInt(EARTHQUAKE_CD) : 12;
		flightCooldown = bundle.contains(FLIGHT_CD) ? bundle.getInt(FLIGHT_CD) : 7;
		fireballCharge = bundle.contains(FIREBALL_CHARGE) ? bundle.getInt(FIREBALL_CHARGE) : 0;
		breathCharge = bundle.contains(BREATH_CHARGE) ? bundle.getInt(BREATH_CHARGE) : 0;
		earthquakeCharge = bundle.contains(EARTHQUAKE_CHARGE) ? bundle.getInt(EARTHQUAKE_CHARGE) : 0;
		flightTurns = bundle.contains(FLIGHT_TURNS) ? bundle.getInt(FLIGHT_TURNS) : 0;
		flying = flightTurns > 0;
		fireballTargets = fromIntArray(bundle.getIntArray(FIREBALL_TARGETS));
		breathTargetPos = bundle.contains(BREATH_TARGET) ? bundle.getInt(BREATH_TARGET) : -1;
		rockTargets = fromIntArray(bundle.getIntArray(ROCK_TARGETS));
		rockPendingTurns = bundle.contains(ROCK_PENDING) ? bundle.getInt(ROCK_PENDING) : 0;
		introStage = bundle.contains(INTRO_STAGE) ? bundle.getInt(INTRO_STAGE) : 0;
		introTimer = bundle.contains(INTRO_TIMER) ? bundle.getInt(INTRO_TIMER) : 0;
		introEggTriggered = bundle.contains(INTRO_EGG) && bundle.getBoolean(INTRO_EGG);
		introRows = fromIntArray(bundle.getIntArray(INTRO_ROWS));
		bloodlineTriggered = bundle.contains(BLOODLINE_TRIGGERED) && bundle.getBoolean(BLOODLINE_TRIGGERED);
		bloodlineRoarPending = bundle.contains(BLOODLINE_ROAR) && bundle.getBoolean(BLOODLINE_ROAR);
		bloodlineArmorActive = bundle.contains(BLOODLINE_ARMOR) && bundle.getBoolean(BLOODLINE_ARMOR);
		bloodlinePauseTurns = bundle.contains(BLOODLINE_PAUSE) ? bundle.getInt(BLOODLINE_PAUSE) : 0;
		hatchCursor = bundle.contains(HATCH_CURSOR) ? bundle.getInt(HATCH_CURSOR) : 0;
		scaleDamage = bundle.contains(SCALE_DAMAGE) ? bundle.getInt(SCALE_DAMAGE) : 0;
		scaleMaxStacks = bundle.contains(SCALE_MAX_STACKS) ? bundle.getInt(SCALE_MAX_STACKS) : 4;
		scaleStacks = bundle.contains(SCALE_STACKS) ? bundle.getInt(SCALE_STACKS) : scaleMaxStacks;
		scaleDefenseBonus = bundle.contains(SCALE_DEFENSE) ? bundle.getInt(SCALE_DEFENSE) : scaleStacks;
		scaleLostCount = bundle.contains(SCALE_LOST) ? bundle.getInt(SCALE_LOST) : 0;
		tenacityStacks = bundle.contains(TENACITY_STACKS) ? bundle.getInt(TENACITY_STACKS) : 0;
		tenacityTurns = bundle.contains(TENACITY_TURNS) ? bundle.getInt(TENACITY_TURNS) : 0;
		BossHealthBar.assignBoss(this);
		if (introStage == 0) BossHealthBar.setRevealProgress(1f);
	}

	private static int[] toIntArray(ArrayList<Integer> list) {
		int[] arr = new int[list.size()];
		for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
		return arr;
	}

	private static ArrayList<Integer> fromIntArray(int[] arr) {
		ArrayList<Integer> list = new ArrayList<>();
		if (arr != null) for (int v : arr) list.add(v);
		return list;
	}
}

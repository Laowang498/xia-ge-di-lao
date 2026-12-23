package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.HuYinRemains;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixSuppress;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinDescent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinFrenzy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HuYinSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class HuYin extends Mob implements Viscosity.SettledDamageTarget {

	private static final int MERCY = 1;
	private static final int WRATH = 2;
	private static final int DEMON = 3;

	private volatile int phase = MERCY;
	private boolean resolvingDeath;
	private int transitionHealing;
	private double physicalShare;

	{
		spriteClass = HuYinSprite.class;
		HP = HT = BossAffixFuncs.bossHp(7000, 0);
		defenseSkill = 40;
		properties.add(Property.BOSS);
		properties.add(Property.DEMONIC);
		HUNTING = new Hunting() {
			@Override
			public boolean act(boolean enemyInFOV, boolean justAlerted) {
				CombatTiming timer = Buff.affect(HuYin.this, CombatTiming.class);
				if (enemyInFOV && timer.restTurns == 0) {
					if (phase == MERCY && enemy == Dungeon.hero && canTargetHero()
							&& timer.tendernessCooldown == 0) {
						timer.tendernessCooldown = timer.turnsFromNextTick(15);
						timer.awaitingChoice = true;
						showTenderness();
						return false;
					}
					if (phase == WRATH && timer.screechCooldown == 0) {
						castScreech(timer);
						return true;
					}
					if (phase == WRATH && timer.waterCooldown == 0 && !isCharmedBy(enemy)) {
						markWater(timer, enemy.pos);
						return true;
					}
					if (phase == WRATH && timer.submissionCooldown == 0 && canTargetHero()) {
						castSubmission(timer, Dungeon.hero);
						return true;
					}
					if (phase == DEMON && canTargetHero()) {
						if (timer.fenceCooldown == 0) {
							timer.fenceCooldown = timer.turnsFromNextTick(23);
							timer.fenceCenter = Dungeon.hero.pos;
							HuYinArena.markFence(timer.fenceCenter);
							spendConstant(TICK);
							return true;
						}
						if (timer.throwCooldown == 0) {
							timer.throwCooldown = timer.turnsFromNextTick(26);
							Buff.affect(HuYin.this, HuYinArena.AerialRush.class).markNextAttempt(Dungeon.hero);
							spendConstant(TICK);
							return true;
						}
					}
					if (timer.loveCooldown == 0 && HP * 2L != HT) {
						castLove(timer);
						return true;
					}
				}
				return super.act(enemyInFOV, justAlerted);
			}
		};
	}

	public void startHallsEncounter(Hero hero) {
		// Only the actual spawn enters here. A load constructs a fresh mob before restoring its buffs.
		BossAffixFuncs.applyToBoss(this);
		aggro(hero);
		target = hero.pos;
		Buff.affect(this, CombatTiming.class);
	}

	private boolean canTargetHero() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.isAlive() && !hero.isUntargetable() && !isCharmedBy(hero);
	}

	@Override
	public boolean isBossMob() {
		return true;
	}

	public boolean isInFinalPhase() {
		return phase == DEMON;
	}

	public int phase() {
		return phase;
	}

	@Override
	public CharSprite sprite() {
		return new HuYinSprite(phase);
	}

	@Override
	public String info() {
		String description = super.info();
		if (Dungeon.level == null || !Dungeon.level.heroMindVisionActive || !isAlive()) {
			return description;
		}

		CombatTiming timing = buff(CombatTiming.class);
		if (timing == null) timing = new CombatTiming();
		StringBuilder cooldowns = new StringBuilder(Messages.get(this, "cooldowns"));
		if (phase != DEMON) {
			appendCooldown(cooldowns, "skill_whip", timing.whipCooldown);
		}
		if (phase == MERCY) {
			appendCooldown(cooldowns, "tenderness", timing.tendernessCooldown);
		} else if (phase == WRATH) {
			appendCooldown(cooldowns, "skill_screech", timing.screechCooldown);
			appendCooldown(cooldowns, "skill_water", timing.waterCooldown);
			appendCooldown(cooldowns, "skill_submission", timing.submissionCooldown);
		} else {
			appendCooldown(cooldowns, "skill_fence", timing.fenceCooldown);
			appendCooldown(cooldowns, "skill_throw", timing.throwCooldown);
		}
		long twiceHealth = 2L * HP;
		if (twiceHealth != HT) {
			appendCooldown(cooldowns, twiceHealth > HT ? "skill_love" : "skill_frenzy", timing.loveCooldown);
		}
		return cooldowns + "\n\n" + description;
	}

	private void appendCooldown(StringBuilder description, String skill, int turns) {
		description.append('\n').append(Messages.get(this, "cooldown_turns",
				Messages.get(this, skill), Math.max(0, turns)));
	}

	private static boolean strongerBosses() {
		return Dungeon.isChallenged(Challenges.STRONGER_BOSSES);
	}

	private static boolean affixChallenge() {
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE);
	}

	private static boolean highRecoveryChallenge() {
		return Challenges.activeChallenges() >= 12
				&& (Dungeon.legendTalentsEnabled || Dungeon.superTrinketsEnabled);
	}

	@Override
	public void ensurePokeProfile() {
		if (PokemonMode.active) super.ensurePokeProfile();
	}

	@Override
	public int attackSkill(Char enemy) {
		return deathWhipActive() ? INFINITE_ACCURACY : 50;
	}

	@Override
	public int damageRoll() {
		boolean protectedRun = MetaProgress.newbieProtectionActive();
		if (phase != DEMON) return protectedRun ? Random.NormalIntRange(10, 36) : Random.NormalIntRange(13, 45);
		CombatTiming timer = buff(CombatTiming.class);
		int bonus = timer == null ? 0 : Math.max(0, timer.demonTurns - 3);
		return protectedRun ? Random.NormalIntRange(6 + bonus, 22 + bonus)
				: Random.NormalIntRange(8 + bonus, 27 + bonus);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 20);
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() / (phase == DEMON ? 3f : 1f);
	}

	@Override
	protected boolean canAttack(Char enemy) {
		CombatTiming timer = buff(CombatTiming.class);
		if (timer != null && timer.restTurns > 0) return false;
		if (phase == DEMON) return Dungeon.level.adjacent(pos, enemy.pos);
		return Dungeon.level.distance(pos, enemy.pos) <= 2
				&& new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
	}

	@Override
	public void damage(int damage, Object source) {
		// An attacker alone is not evidence of an attack: fire procs and reflections
		// retain their owner as source. Some projectiles still pass the missile itself.
		boolean projectile = source instanceof MissileWeapon && !(source instanceof ElectricHorn);
		damageFromAttack(damage, source, projectile ? damage : 0);
	}

	@Override
	protected void damageFromAttack(int damage, Object source, int physicalPart) {
		CombatTiming timer = buff(CombatTiming.class);
		if (timer != null && timer.headPatTurns > 0 && Dungeon.hero != null
				&& (source == Dungeon.hero || source instanceof Item || lastHitAttacker == Dungeon.hero)) {
			lastHitAttacker = null;
			return;
		}
		int rawDamage = damage;
		if (damage > 0 && !trueDamageFloat
				&& (PrismaticArmor.isFireSource(source) || source instanceof WandOfFireblast)) {
			damage = damage > Integer.MAX_VALUE - 2 ? Integer.MAX_VALUE : damage + 2;
		}
		if (damage > 0 && phase >= WRATH && !trueDamageFloat
				&& BreakableMail.isPhysicalDamageSource(source)) {
			damage = Math.round(damage * 0.8f);
		}
		// Keep a mixed hit intact (one set of shields/modifiers) and attribute only
		// its physical fraction of the actual loss. Nested effects open their own scope.
		double previousShare = physicalShare;
		physicalShare = rawDamage > 0 && physicalPart > 0 && !trueDamageFloat
				&& source != this && BreakableMail.isPhysicalDamageSource(source)
				? (double)Math.min(rawDamage, physicalPart) / rawDamage : 0;
		int previousHealing = transitionHealing;
		transitionHealing = 0;
		try {
			super.damage(damage, source);
			if (transitionHealing > 0) heal(transitionHealing);
		} finally {
			physicalShare = previousShare;
			transitionHealing = previousHealing;
		}
	}

	private int physicalLoss(int amount) {
		return (int)Math.round(amount * physicalShare);
	}

	@Override
	protected int adjustHealthDamage(int damage, Object source) {
		if (damage <= 0) return damage;
		if (phase == DEMON && !(source instanceof Viscosity.DeferedDamage)) {
			Viscosity.DeferedDamage deferred = buff(Viscosity.DeferedDamage.class);
			if (deferred == null) {
				deferred = new Viscosity.DeferedDamage();
				if (!deferred.attachTo(this)) deferred = null;
			}
			if (deferred != null) {
				deferred.extendSettled(damage, physicalLoss(damage),
						!trueDamageFloat && BossAffixFuncs.isMagicDamageSrc(source));
				return 0;
			}
			// A blocked pool means immediate HP loss, still eligible for physical recovery.
		}

		int applied = damage;
		if (phase == MERCY && (HP - (long)damage) * 2 < HT) {
			phase = WRATH;
			applied = Math.max(0, HP - (HT - 1) / 2);
			CombatTiming timer = Buff.affect(this, CombatTiming.class);
			timer.summonCooldown = timer.turnsFromNextTick(waveInterval());
		} else if (phase == WRATH && (HP - (long)damage) * 10 < HT) {
			phase = DEMON;
			if (BossHealthBar.assignedBoss() == this && Dungeon.level instanceof HallsBossLevel) {
				BossHealthBar.bleed(true);
				Level fightLevel = Dungeon.level;
				Game.runOnRenderThread(() -> {
					if (Dungeon.level == fightLevel && fightLevel.locked) fightLevel.playLevelMusic();
				});
			}
			applied = Math.max(0, HP - (HT - 1) / 10);
			CombatTiming timer = Buff.affect(this, CombatTiming.class);
			timer.whipTurns = 0;
			if (!trueDamageFloat) {
				int cap = 200 + (affixChallenge() ? 200 : 0)
						+ (strongerBosses() ? 100 : 0)
						+ (BossAffixFuncs.harderAffixChallenge() ? 100 : 0);
				transitionHealing = Math.min(cap, Math.max(0, damage - applied));
			}
		}
		if (applied < HP) queueRecovery(physicalLoss(applied));
		return applied;
	}

	private void queueRecovery(int lost) {
		if (lost <= 0) return;
		RecoveryCooldown cooldown = buff(RecoveryCooldown.class);
		if (cooldown != null && cooldown.cooldown() > 0f) return;
		int recovery = MetaProgress.newbieProtectionActive() ? (int)Math.round(lost * 0.2)
				: highRecoveryChallenge() ? lost : (int)Math.round(lost * 0.5);
		Buff.prolong(this, RecoveryCooldown.class, 2f);
		Buff.affect(this, WoundRecovery.class).queue(recovery);
	}

	@Override
	public void settleDamage(Viscosity.DeferedDamage source, int amount, int physical, int magic) {
		// The pool contains post-shield HP damage. Do not run reductions, Doom or shields twice.
		if (amount < HP) queueRecovery(physical);
		applyHealthDamage(amount, source, 0);
		if (magic > 0) BossAffixFuncs.onBossMagicDamageTaken(this);
	}

	@Override
	protected boolean act() {
		CombatTiming timer = buff(CombatTiming.class);
		HuYinArena.AerialRush rush = buff(HuYinArena.AerialRush.class);
		if (rush != null) {
			rush.resolve(Dungeon.hero);
			spendConstant(TICK);
			return true;
		}
		if (timer != null && timer.awaitingChoice) {
			showTenderness();
			return false;
		}
		if (currentEmbrace() != null) {
			spend(TICK);
			return true;
		}
		if (timer != null && paralysed <= 0 && state != SLEEPING && state != FLEEING && timer.restTurns == 0) {
			if (timer.fenceCenter >= 0) {
				HuYinArena.raiseFence(this, timer.fenceCenter);
				timer.fenceCenter = -1;
				spendConstant(TICK);
				return true;
			}
			if (timer.waterPrimary >= 0) {
				int primary = timer.waterPrimary;
				int secondary = timer.waterSecondary;
				timer.waterPrimary = timer.waterSecondary = -1;
				if (phase == WRATH) {
					HuYinProjectiles.fireWater(this, primary);
					HuYinProjectiles.fireWater(this, secondary);
					spend(TICK);
					return true;
				}
			}
			if (timer.lovePending) {
				timer.lovePending = false;
				for (Char victim : Actor.chars().toArray(new Char[0])) {
					if (victim != this && victim.isAlive() && !victim.isUntargetable()
							&& !blocksSpellControl(victim)) HuYinFrenzy.apply(this, victim);
				}
				spend(TICK);
				return true;
			}
		}
		if (timer != null && (paralysed > 0 || state == SLEEPING || state == FLEEING)) interruptFence();
		return super.act();
	}

	@Override
	public boolean isUntargetable() {
		HuYinArena.AerialRush rush = buff(HuYinArena.AerialRush.class);
		return (rush != null && rush.airborne()) || super.isUntargetable();
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		HuYinArena.AerialRush rush = buff(HuYinArena.AerialRush.class);
		return (rush != null && rush.airborne()) || super.isInvulnerable(effect);
	}

	@Override
	protected boolean doAttack(Char enemy) {
		CombatTiming timer = Buff.affect(this, CombatTiming.class);
		if (phase != DEMON && timer.whipCooldown <= 0) {
			timer.whipTurns = timer.turnsFromNextTick(4);
			timer.whipCooldown = timer.turnsFromNextTick(20);
			timer.whipHits = 0;
			spend(TICK);
			return true;
		}
		return super.doAttack(enemy);
	}

	private void castScreech(CombatTiming timer) {
		timer.screechCooldown = timer.turnsFromNextTick(9);
		for (Char target : Actor.chars().toArray(new Char[0])) {
			if (target.isAlive() && target.alignment != alignment
					&& target.alignment != Alignment.NEUTRAL && !blocksSpellControl(target)) {
				Buff.prolong(target, Weakness.class, 3);
				Buff.prolong(target, Vertigo.class, 4);
			}
		}
		spend(TICK);
	}

	static boolean blocksSpellControl(Char target) {
		return target.buff(MagicImmune.class) != null || target.buff(ArmorShieldBuff.class) != null
				|| PurifyBarrierBuff.active(target);
	}

	private void markWater(CombatTiming timer, int cell) {
		timer.waterCooldown = timer.turnsFromNextTick(5);
		timer.waterPrimary = cell;
		timer.waterSecondary = HuYinProjectiles.secondaryWaterTarget(cell);
		GameScene.targetedCell(timer.waterPrimary, 1f);
		if (timer.waterSecondary != timer.waterPrimary) GameScene.targetedCell(timer.waterSecondary, 1f);
		spendConstant(TICK);
	}

	private void castLove(CombatTiming timer) {
		timer.loveCooldown = timer.turnsFromNextTick(40);
		if (HP * 2L > HT) {
			HuYinProjectiles.healWithKisses(this);
			spend(TICK);
		} else {
			timer.lovePending = true;
			spendConstant(TICK);
		}
	}

	private void castSubmission(CombatTiming timer, Hero hero) {
		timer.submissionCooldown = timer.turnsFromNextTick(16);
		if (!blocksSpellControl(hero) && !hero.isUntargetable()) {
			Buff.prolong(hero, Weakness.class, 4);
			Buff.prolong(hero, Blindness.class, 1);
			Buff.prolong(hero, Vulnerable.class, 4);
			Buff.prolong(hero, SubmissionDefense.class, 8);
			Charm charm = Buff.prolong(hero, Charm.class, 4);
			if (hero.buff(Charm.class) == charm) {
				charm.object = id();
				charm.ignoreNextHit = true;
			}
		}
		spend(TICK);
	}

	public void interruptFence() {
		CombatTiming timer = buff(CombatTiming.class);
		if (timer != null) timer.fenceCenter = -1;
	}

	@Override
	public synchronized boolean add(Buff buff) {
		if (!super.add(buff)) return false;
		if (phase == DEMON && (buff instanceof Paralysis || buff instanceof Frost
				|| buff instanceof Sleep || buff instanceof MagicalSleep || buff instanceof TimeStasis)) {
			interruptFence();
		}
		return true;
	}

	private void showTenderness() {
		Game.runOnRenderThread(() -> {
			CombatTiming timer = buff(CombatTiming.class);
			Hero hero = Dungeon.hero;
			if (!(Game.scene() instanceof GameScene)
					|| timer == null || !timer.awaitingChoice || hero == null || !hero.isAlive()
					|| !isAlive() || Dungeon.level == null || !Dungeon.level.mobs.contains(this)) {
				if (timer != null) timer.awaitingChoice = false;
				spend(TICK);
				next();
				return;
			}
			GameScene.show(new WndOptions(Messages.get(HuYin.class, "tenderness"),
					Messages.get(HuYin.class, "tenderness_desc"),
					Messages.get(HuYin.class, "tenderness_sleep"),
					Messages.get(HuYin.class, "tenderness_hug"),
					Messages.get(HuYin.class, "tenderness_pat"),
					Messages.get(HuYin.class, "tenderness_rest")) {
				@Override
				public void onBackPressed() {
					// The player must select one of the available responses.
				}

				@Override
				protected boolean enabled(int index) {
					return index != 3 || CharmInteractions.hasCharm();
				}

				@Override
				protected void onSelect(int index) {
					if (!timer.awaitingChoice) return;
					timer.awaitingChoice = false;
					try {
						if (hero == Dungeon.hero && hero.isAlive() && HuYin.this.isAlive()
								&& Dungeon.level != null && Dungeon.level.mobs.contains(HuYin.this)) {
							resolveTenderness(hero, index, timer);
						}
					} finally {
						HuYin.this.spend(TICK);
						HuYin.this.next();
					}
				}
			});
		});
	}

	private void resolveTenderness(Hero hero, int choice, CombatTiming timer) {
		switch (choice) {
			case 0:
				pullCloser(hero);
				if (!hero.isAlive()) return;
				if (strongerBosses()) {
					putInBackpack(hero, hero.belongings.weapon());
					putInBackpack(hero, hero.belongings.armor());
				}
				TendernessSleep embrace = new TendernessSleep();
				embrace.bossId = id();
				embrace.start(hero);
				break;
			case 1:
				pullCloser(hero);
				if (!hero.isAlive()) return;
				hero.damage(Math.max(0, Math.round(hero.HP * 0.35f) - hero.drRoll()), this);
				if (hero.isAlive()) Buff.prolong(hero, Cripple.class, 7);
				break;
			case 2:
				timer.headPatTurns = timer.turnsFromNextTick(2);
				HuYinDescent.apply(hero, 5, 5);
				break;
			case 3:
				if (CharmInteractions.rollSuccess()) {
					timer.restTurns = timer.turnsFromNextTick(3);
				} else {
					GLog.w(Messages.get(this, "tenderness_rest_failed"));
				}
				break;
			default:
				break;
		}
	}

	private void pullCloser(Hero hero) {
		if (Dungeon.level.adjacent(pos, hero.pos)) return;
		int destination = -1;
		int closest = Integer.MAX_VALUE;
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = pos + offset;
			if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell]
					|| Dungeon.level.pit[cell] || Actor.findChar(cell) != null) continue;
			int distance = Dungeon.level.distance(hero.pos, cell);
			if (distance < closest) {
				destination = cell;
				closest = distance;
			}
		}
		if (destination >= 0) {
			hero.interrupt();
			hero.move(destination, false);
			if (hero.sprite != null) {
				hero.sprite.interruptMotion();
				hero.sprite.place(hero.pos);
			}
		}
	}

	private static void putInBackpack(Hero hero, EquipableItem gear) {
		if (gear == null || !hero.belongings.backpack.canHold(gear)) return;
		boolean wasCursed = gear.cursed;
		float before = hero.cooldown();
		try {
			gear.cursed = false;
			gear.doUnequip(hero, true, false);
		} finally {
			gear.cursed = wasCursed;
			hero.spendConstant(before - hero.cooldown());
		}
	}

	private TendernessSleep currentEmbrace() {
		TendernessSleep embrace = Dungeon.hero == null ? null : Dungeon.hero.buff(TendernessSleep.class);
		return embrace != null && embrace.bossId == id() ? embrace : null;
	}

	public boolean deathWhipActive() {
		CombatTiming timer = buff(CombatTiming.class);
		return phase != DEMON && timer != null && timer.whipTurns > 0;
	}

	@Override
	public boolean attack(Char enemy, float damageMultiplier, float damageBonus, float accuracyMultiplier) {
		boolean wrathBonus = wrathBonus(enemy);
		boolean hit = super.attack(enemy, damageMultiplier, damageBonus, accuracyMultiplier);
		if (!hit || !isAlive() || !enemy.isAlive()) return hit;

		applyWrathMagic(enemy, wrathBonus);
		if (!isAlive() || !enemy.isAlive()) return true;
		if (enemy instanceof Hero && affixChallenge()) {
			CombatTiming timer = Buff.affect(this, CombatTiming.class);
			if (timer.affixCooldown <= 0) {
				AffixSuppress.applyTo(enemy, 5);
				timer.affixCooldown = timer.turnsFromNextTick(5);
			}
		}
		if (phase != DEMON && enemy instanceof Hero) {
			HuYinDescent.apply((Hero)enemy, 1, strongerBosses() || affixChallenge() ? 8 : 6);
		}
		if (!enemy.isAlive()) return true;

		if (deathWhipActive()) {
			applyWhipHit(enemy);
			boolean followUpBonus = wrathBonus(enemy);
			if (isAlive() && enemy.isAlive()
					&& super.attack(enemy, damageMultiplier * 0.5f, damageBonus * 0.5f, accuracyMultiplier)
					&& enemy.isAlive()) {
				applyWrathMagic(enemy, followUpBonus);
				if (isAlive() && enemy.isAlive()) applyWhipHit(enemy);
			}
		} else if (phase == DEMON && HP * 10L < HT) {
			applyDeathWhipBonus(enemy);
		}
		return true;
	}

	private boolean wrathBonus(Char enemy) {
		return phase == WRATH && enemy instanceof Hero
				&& (enemy.buff(HuYinDescent.class) != null || enemy.buff(Charm.class) != null);
	}

	private static void applyWrathMagic(Char enemy, boolean apply) {
		if (apply) enemy.damage(Math.round(enemy.HT * 0.04f), new WrathMagic());
	}

	public static class WrathMagic {}

	private void applyWhipHit(Char enemy) {
		Buff.affect(enemy, HeavyWound.class).wound(strongerBosses() ? 2 : 1, strongerBosses() ? 5 : 3);
		if (enemy.HP > 300) applyDeathWhipBonus(enemy);
		CombatTiming timer = buff(CombatTiming.class);
		if (++timer.whipHits % 3 == 0 && enemy.isAlive() && Dungeon.level.adjacent(pos, enemy.pos)) {
			Ballistica knockback = new Ballistica(pos, enemy.pos, Ballistica.STOP_SOLID);
			Ballistica away = new Ballistica(enemy.pos, knockback.collisionPos, Ballistica.STOP_SOLID);
			WandOfBlastWave.throwChar(enemy, away, 1, false, false, getClass());
		}
	}

	private void applyDeathWhipBonus(Char enemy) {
		Buff.affect(enemy, HeavyWound.class).wound(5, 5);
		boolean previous = enemy.trueDamageFloat;
		try {
			enemy.trueDamageFloat = true;
			enemy.damage(Math.round(enemy.HT * 0.03f), this);
		} finally {
			enemy.trueDamageFloat = previous;
		}
	}

	private static int waveInterval() {
		if (Challenges.activeChallenges() >= 12) return 20;
		return strongerBosses() || affixChallenge() ? 9 : 10;
	}

	private void summonWave() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null || !Dungeon.level.insideMap(pos)
				|| !Dungeon.level.mobs.contains(this)) return;
		PathFinder.buildDistanceMap(pos, Dungeon.level.passable);
		for (int direction = 0; direction < 4; direction++) {
			int chosen = -1;
			int best = Integer.MAX_VALUE;
			int width = Dungeon.level.width();
			int height = Dungeon.level.height();
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell]
						|| Dungeon.level.pit[cell] || Actor.findChar(cell) != null
						|| PathFinder.distance[cell] == Integer.MAX_VALUE) continue;
				int x = cell % width;
				int y = cell / width;
				int edgeDistance = direction == 0 ? x : direction == 1 ? width - 1 - x
						: direction == 2 ? y : height - 1 - y;
				int offset = direction < 2 ? Math.abs(y - height / 2) : Math.abs(x - width / 2);
				int score = edgeDistance * Math.max(width, height) + offset;
				if (score < best) {
					best = score;
					chosen = cell;
				}
			}
			if (chosen >= 0) {
				ExGirlfriend summon = new ExGirlfriend();
				summon.ownerId = id();
				summon.pos = chosen;
				BossAffixFuncs.onSummon(this, summon);
				GameScene.add(summon);
				summon.beckon(Dungeon.hero.pos);
			}
		}
	}

	@Override
	public void die(Object cause) {
		if (resolvingDeath) return;
		resolvingDeath = true;
		Level deathLevel = Dungeon.level;
		int deathCell = pos;
		boolean leaveRemains = phase == DEMON && deathLevel != null && deathLevel.mobs.contains(this);
		TendernessSleep embrace = currentEmbrace();
		if (embrace != null) embrace.detach();
		Buff.detach(this, HuYinArena.AerialRush.class);
		if (Dungeon.level != null) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob instanceof ExGirlfriend && ((ExGirlfriend)mob).ownerId == id()) {
					mob.destroy();
					if (mob.sprite != null) mob.sprite.killAndErase();
				}
			}
		}
		super.die(cause);
		if (leaveRemains && !deathLevel.mobs.contains(this)) {
			HuYinRemains.place(deathLevel, deathCell);
		}
		if (deathLevel instanceof HallsBossLevel) {
			((HallsBossLevel) deathLevel).finishHuYinFight(this, cause);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("phase", phase);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		phase = bundle.contains("phase") ? bundle.getInt("phase") : MERCY;
	}

	public static class CombatTiming extends Buff {
		private int whipTurns;
		private int whipCooldown = 5;
		private int whipHits;
		private int demonTurns;
		private int screechCooldown = 4;
		private int tendernessCooldown = 10;
		private int restTurns;
		private int headPatTurns;
		private boolean awaitingChoice;
		private int affixCooldown = 5;
		private int summonCooldown;
		private int summonWaves;
		private int waterCooldown = 9;
		private int waterPrimary = -1;
		private int waterSecondary = -1;
		private int loveCooldown = 20;
		private boolean lovePending;
		private int submissionCooldown = 7;
		private int fenceCooldown = 2;
		private int fenceCenter = -1;
		private int throwCooldown = 5;

		private int turnsFromNextTick(int turns) {
			return turns + (cooldown() <= 0f ? 1 : 0);
		}

		@Override
		public boolean act() {
			HuYin boss = (HuYin)target;
			if (boss.phase == DEMON) {
				demonTurns++;
				if (fenceCooldown > 0) fenceCooldown--;
				if (throwCooldown > 0) throwCooldown--;
			} else {
				if (boss.phase == WRATH && screechCooldown > 0) screechCooldown--;
				if (boss.phase == WRATH && waterCooldown > 0) waterCooldown--;
				if (boss.phase == WRATH && submissionCooldown > 0) submissionCooldown--;
				if (whipTurns > 0) whipTurns--;
				if (whipCooldown > 0) whipCooldown--;
			}
			if (boss.phase >= WRATH && summonCooldown > 0 && --summonCooldown == 0) {
				boss.summonWave();
				summonWaves++;
				if (strongerBosses() || affixChallenge() || summonWaves < 2) {
					summonCooldown = waveInterval();
				}
			}
			if (tendernessCooldown > 0) tendernessCooldown--;
			if (affixCooldown > 0) affixCooldown--;
			if (loveCooldown > 0) loveCooldown--;
			if (restTurns > 0) restTurns--;
			if (headPatTurns > 0) headPatTurns--;
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("whip_turns", whipTurns);
			bundle.put("whip_cooldown", whipCooldown);
			bundle.put("whip_hits", whipHits);
			bundle.put("demon_turns", demonTurns);
			bundle.put("screech_cooldown", screechCooldown);
			bundle.put("tenderness_cooldown", tendernessCooldown);
			bundle.put("rest_turns", restTurns);
			bundle.put("head_pat_turns", headPatTurns);
			bundle.put("awaiting_choice", awaitingChoice);
			bundle.put("affix_cooldown", affixCooldown);
			bundle.put("summon_cooldown", summonCooldown);
			bundle.put("summon_waves", summonWaves);
			bundle.put("water_cooldown", waterCooldown);
			bundle.put("water_primary", waterPrimary);
			bundle.put("water_secondary", waterSecondary);
			bundle.put("love_cooldown", loveCooldown);
			bundle.put("love_pending", lovePending);
			bundle.put("submission_cooldown", submissionCooldown);
			bundle.put("fence_cooldown", fenceCooldown);
			bundle.put("fence_center", fenceCenter);
			bundle.put("throw_cooldown", throwCooldown);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			whipTurns = bundle.getInt("whip_turns");
			whipCooldown = bundle.getInt("whip_cooldown");
			whipHits = bundle.getInt("whip_hits");
			demonTurns = bundle.getInt("demon_turns");
			screechCooldown = bundle.getInt("screech_cooldown");
			tendernessCooldown = bundle.getInt("tenderness_cooldown");
			restTurns = bundle.getInt("rest_turns");
			headPatTurns = bundle.getInt("head_pat_turns");
			awaitingChoice = bundle.getBoolean("awaiting_choice");
			affixCooldown = bundle.contains("affix_cooldown") ? bundle.getInt("affix_cooldown") : 5;
			summonCooldown = bundle.getInt("summon_cooldown");
			summonWaves = bundle.getInt("summon_waves");
			waterCooldown = bundle.contains("water_cooldown") ? bundle.getInt("water_cooldown") : 9;
			waterPrimary = bundle.contains("water_primary") ? bundle.getInt("water_primary") : -1;
			waterSecondary = bundle.contains("water_secondary") ? bundle.getInt("water_secondary") : -1;
			loveCooldown = bundle.contains("love_cooldown") ? bundle.getInt("love_cooldown") : 20;
			lovePending = bundle.getBoolean("love_pending");
			submissionCooldown = bundle.contains("submission_cooldown") ? bundle.getInt("submission_cooldown") : 7;
			fenceCooldown = bundle.contains("fence_cooldown") ? bundle.getInt("fence_cooldown") : 2;
			fenceCenter = bundle.contains("fence_center") ? bundle.getInt("fence_center") : -1;
			throwCooldown = bundle.contains("throw_cooldown") ? bundle.getInt("throw_cooldown") : 5;
		}
	}

	public static class RecoveryCooldown extends FlavourBuff {}

	public static class SubmissionDefense extends FlavourBuff {
		{
			type = buffType.NEGATIVE;
		}

		public static int reduce(Hero hero, int defense) {
			return hero.buff(SubmissionDefense.class) == null ? defense : Math.round(defense * 0.8f);
		}
	}

	public static class ExGirlfriend extends Succubus {
		private int ownerId;

		{
			exGirlfriend = true;
			HP = HT = 15000;
			EXP = 0;
			lootChance = 0f;
			state = HUNTING;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("owner_id", ownerId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			ownerId = bundle.getInt("owner_id");
		}
	}

	public static class TendernessSleep extends Buff {
		private int bossId;
		private int turns = 3;

		private void start(Hero hero) {
			if (attachTo(hero)) postpone(TICK);
		}

		@Override
		public boolean attachTo(Char target) {
			if (!super.attachTo(target)) return false;
			target.paralysed++;
			target.invisible++;
			return true;
		}

		@Override
		public boolean act() {
			Actor owner = Actor.findById(bossId);
			if (!(owner instanceof HuYin) || !((HuYin)owner).isAlive() || !target.isAlive()) {
				detach();
				return true;
			}
			target.heal(18);
			HuYinDescent.applyDuringTenderness((Hero)target);
			if (target.buff(TendernessSleep.class) == this && --turns == 0) detach();
			spend(TICK);
			return true;
		}

		@Override
		public void detach() {
			if (target.buff(TendernessSleep.class) == this) {
				target.paralysed--;
				if (target.invisible > 0) target.invisible--;
			}
			super.detach();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("boss_id", bossId);
			bundle.put("turns", turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bossId = bundle.getInt("boss_id");
			turns = bundle.getInt("turns");
		}
	}

	public static class WoundRecovery extends Buff {
		private final int[] healing = new int[5];

		{
			type = buffType.POSITIVE;
		}

		private void queue(int amount) {
			if (amount <= 0) return;
			boolean empty = !hasHealing();
			for (int i = 0; i < healing.length; i++) {
				healing[i] += amount / healing.length + (i < amount % healing.length ? 1 : 0);
			}
			if (empty) postpone(TICK);
		}

		private boolean hasHealing() {
			for (int amount : healing) {
				if (amount > 0) return true;
			}
			return false;
		}

		@Override
		public boolean act() {
			int scheduled = healing[0];
			System.arraycopy(healing, 1, healing, 0, healing.length - 1);
			healing[healing.length - 1] = 0;
			if (scheduled > 0 && target.isAlive() && target.HP < target.HT) {
				// Each slot is already budgeted from physical HP lost. Only reductions
				// apply to this refund; generic healing modifiers must not amplify it.
				int recovery = HeavyWound.reduceHeal(target, scheduled);
				target.HP += Math.min(scheduled, Math.min(recovery, target.HT - target.HP));
			}
			if (!hasHealing()) detach();
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("healing", healing);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			int[] saved = bundle.getIntArray("healing");
			if (saved != null && saved.length == healing.length) {
				System.arraycopy(saved, 0, healing, 0, healing.length);
			}
		}
	}
}

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.AnestheticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.BossToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DarkFogField;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DeathCaveStunGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DeathCaveToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidMistGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidSprayGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SwampToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnestheticDrowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BuzzDisturb;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FeintGuardBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HurricanePinned;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MudSlowBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryStanceBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnowfieldCold;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanHold;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TimeStasis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.PucciVfx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PucciSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 第五阶段 BOSS「普奇（一阶段）/ 天堂制造（二阶段）」。
 */
public class Pucci extends Mob {

	public static final int PHASE_1 = 1;
	public static final int PHASE_2 = 2;

	private static final int GRAVITY_CD = 9;
	private static final int METEOR_INIT_CD = 8;
	private static final int METEOR_CD = 15;
	private static final int METEOR_SHIELD = 100;
	private static final int METEOR_SHIELD_HOLD = 3;
	private static final int METEOR_SHIELD_DECAY = 5;
	private static final int ADAPT_MAX_TURNS = 4;

	private volatile int phase = PHASE_1;
	private volatile boolean transitioning = false;

	private transient PucciPriest priest;
	private boolean finished;
	private boolean lowHpSplitTriggered = false;
	private transient boolean selfTeleporting = false;
	private int gravityCd = 0;
	private int meteorCd = METEOR_INIT_CD;
	private int meteorStage = 0; // 0 idle, 1 3x3 marked, 2 7x7 expanded
	private int meteorCenter = -1;

	private int timeAccelStacks = 0;

	private String adaptType = null;
	private float adaptReduction = 0f;
	private int adaptTurns = 0;

	private transient boolean restoring = false;
	private transient boolean routingPriestDamage = false;

	{
		spriteClass = PucciSprite.class;
		HP = HT = BossAffixFuncs.bossHp(4500, 0);
		defenseSkill = 40;
		EXP = 50;

		properties.add(Property.BOSS);

		HUNTING = new Hunting() {
			@Override
			public boolean act(boolean enemyInFOV, boolean justAlerted) {
				if (phase == PHASE_1 && !transitioning) {
					if (meteorStage > 0) {
						advanceMeteorSkill(Pucci.this);
						spend(TICK);
						return true;
					}
					if (enemyInFOV && enemy == Dungeon.hero && canTargetHero()) {
						if (gravityCd <= 0 && enemy.buff(GravityLiftBuff.class) == null) {
							castGravityControl((Hero) enemy, Pucci.this);
							spend(TICK);
							return true;
						}
						if (meteorCd <= 0) {
							startMeteorSkill(enemy.pos, Pucci.this);
							spend(TICK);
							return true;
						}
					}
				}
				return super.act(enemyInFOV, justAlerted);
			}
		};
	}

	public static int phase2MaxHp() {
		int base = 4500;
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) base += 100;
		if (BossAffixFuncs.harderAffixChallenge()) base += 100;
		return BossAffixFuncs.bossHp(base, 0);
	}

	public int phase() {
		return phase;
	}

	public boolean isPhase2() {
		return phase == PHASE_2;
	}

	public boolean lowHpSplitTriggered() {
		return lowHpSplitTriggered;
	}

	public boolean isStealthed() {
		return invisible > 0 || buff(LowHpStealthBuff.class) != null;
	}

	@Override
	public boolean isUntargetable() {
		return transitioning || isStealthed() || super.isUntargetable();
	}

	public void onForcedDisplacement() {
		if (selfTeleporting || restoring || !isAlive() || transitioning) return;
		if (phase == PHASE_1 && meteorStage > 0) {
			meteorStage = 0;
			meteorCenter = -1;
		}
		if (phase == PHASE_2 && buff(ControlImmunityBuff.class) == null) interruptAcceleration();
	}

	public boolean isTransitioning() {
		return transitioning;
	}

	public int timeAccelStacks() {
		return phase == PHASE_2 ? timeAccelStacks : 0;
	}

	public float timeAccelMultiplier() {
		return phase == PHASE_2 ? 1f + 0.15f * timeAccelStacks : 1f;
	}

	public String adaptType() {
		return adaptType;
	}

	public float adaptReduction() {
		return adaptReduction;
	}

	public int adaptTurns() {
		return adaptTurns;
	}

	/** 供关卡/环境/视觉读取当前存活二阶段普奇的时间加速倍率。 */
	public static float activeTimeAccelMultiplier() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return 1f;
		float max = 1f;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof Pucci && m.isAlive() && ((Pucci) m).phase == PHASE_2) {
				max = Math.max(max, ((Pucci) m).timeAccelMultiplier());
			}
		}
		return max;
	}

	/** 视觉加速上限钳制，防止极高层数导致天体闪烁。 */
	public static float visualTimeAccel() {
		return Math.min(18f, activeTimeAccelMultiplier());
	}

	/** 环境类伤害与气体步进延时缩放（设 0.1f 安全下限防死循环）。 */
	public static float envTickDelay(float baseDelay) {
		float mult = activeTimeAccelMultiplier();
		if (mult <= 1.001f) return baseDelay;
		return Math.max(0.1f, baseDelay / Math.min(mult, 10f));
	}

	public void startHallsEncounter(Hero hero) {
		BossAffixFuncs.applyToBoss(this);
		if (hero != null) {
			aggro(hero);
			target = hero.pos;
		}
	}

	private boolean canTargetHero() {
		Hero hero = Dungeon.hero;
		return hero != null && hero.isAlive() && !hero.isUntargetable() && !isCharmedBy(hero);
	}

	@Override
	public boolean isBossMob() {
		return true;
	}

	@Override
	public CharSprite sprite() {
		return new PucciSprite(phase);
	}

	@Override
	public String name() {
		return Messages.get(this, phase == PHASE_2 ? "name_p2" : "name");
	}

	@Override
	public String description() {
		return Messages.get(this, phase == PHASE_2 ? "desc_p2" : "desc");
	}

	@Override
	public int damageRoll() {
		if (phase == PHASE_2) {
			int bonus = Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) ? 10 : 0;
			return Random.NormalIntRange(15 + bonus, 40 + bonus);
		}
		return Random.NormalIntRange(18, 45);
	}

	@Override
	public int drRoll() {
		if (phase == PHASE_2) {
			return 0;
		}
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	@Override
	public int attackSkill(Char target) {
		if (phase == PHASE_2) {
			return INFINITE_ACCURACY;
		}
		return 60;
	}

	@Override
	public int defenseSkill(Char enemy) {
		int base = super.defenseSkill(enemy);
		if (phase == PHASE_2 && base > 0) {
			return Math.round(base * timeAccelMultiplier());
		}
		return base;
	}

	@Override
	public float speed() {
		float s = super.speed();
		if (phase == PHASE_2) {
			s *= timeAccelMultiplier();
		}
		return s;
	}

	@Override
	public float attackDelay() {
		float d = super.attackDelay();
		if (phase == PHASE_2) {
			d = Math.max(0.05f, d / timeAccelMultiplier());
		}
		return d;
	}

	@Override
	protected void spend(float time) {
		if (phase == PHASE_2 && time > 0f) {
			super.spend(Math.max(0.05f, time));
		} else {
			super.spend(time);
		}
	}

	@Override
	protected boolean act() {
		// 极端兜底：避免 Curse / 真实伤害直接扣穿至 <= 0 后僵死在一阶段
		if (phase == PHASE_1 && HP <= 0) {
			clearAllDebuffs();
			HP = 1;
			if (!transitioning) {
				beginPhase2Transition();
			}
			spend(TICK);
			return true;
		}

		if (phase == PHASE_2) {
			ensurePriest();
			tickIntrinsicAdapt();
		}

		if (transitioning) {
			spend(TICK);
			return true;
		}

		if (phase == PHASE_1) {
			if (gravityCd > 0) gravityCd--;
			if (meteorCd > 0 && meteorStage == 0) meteorCd--;
		} else if (phase == PHASE_2 && paralysed <= 0) {
			int add = isHeroFasterThanBoss() ? 2 : 1;
			timeAccelStacks += add;
			Buff.affect(this, TimeAccelBuff.class);
		}

		return super.act();
	}

	private boolean isHeroFasterThanBoss() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return false;
		float bossMove = speed();
		float bossAtkRate = 1f / Math.max(0.05f, attackDelay());

		float heroMove;
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
			heroMove = hero.speed();
		} else {
			heroMove = 1f;
			if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class) != null) heroMove *= 3f;
			if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stamina.class) != null) heroMove *= 1.5f;
		}

		float baseAtkDelay = 1f;
		if (!com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed(hero)) {
			baseAtkDelay = hero.belongings.attackingWeapon().delayFactor(hero);
		} else {
			float spd = com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror.attackSpeedMultiplier(hero)
					* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.attackSpeedMultiplier();
			baseAtkDelay = baseAtkDelay / Math.max(0.05f, spd);
		}
		float heroAtkDelay = Hero.applyAttackDelayChain(hero, baseAtkDelay);
		float heroAtkRate = 1f / Math.max(0.05f, heroAtkDelay);
		return heroMove > bossMove || heroAtkRate > bossAtkRate;
	}

	// ==================================================================
	// 一阶段技能 1：重力操控
	// ==================================================================

	private void castGravityControl(Hero hero, Mob caster) {
		gravityCd = GRAVITY_CD;
		if (caster.sprite != null) caster.sprite.zap(hero.pos);
		Game.runOnRenderThread(() ->
				PucciVfx.playPackSound(Assets.Sounds.PUCCI_GRAVITY_CAST, Assets.Sounds.CURSED, 0.85f, 0.85f));

		if (isImmuneToGravityControl(hero)) {
			if (ZealotTalentFuncs.SuperArmorBuff.active(hero)) {
				ZealotTalentFuncs.SuperArmorBuff.onBlocked(hero);
			} else if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "gravity_immune"));
			}
			return;
		}

		GravityLiftBuff lift = Buff.affect(hero, GravityLiftBuff.class);
		if (lift != null) {
			lift.setup(caster.id());
		}
		GLog.w(Messages.get(this, "gravity_warn"));
	}

	public static boolean hasMagicBarrier(Char ch) {
		if (ch == null) return false;
		return ch.buff(ArmorShieldBuff.class) != null
				|| ch.buff(MagicImmune.class) != null
				|| ch.buff(PurifyBarrierBuff.class) != null;
	}

	public static boolean isImmuneToGravityControl(Char ch) {
		if (ch == null) return false;
		return hasMagicBarrier(ch)
				|| ch.isUntargetable()
				|| ch.buff(ElementalStoneFuncs.GuardSuperArmor.class) != null
				|| ch.buff(EtherealForm.class) != null
				|| ch.buff(TimeStasis.class) != null
				|| ch.buff(TalismanHold.class) != null
				|| (ch instanceof Hero && ZealotTalentFuncs.SuperArmorBuff.active((Hero) ch));
	}

	// ==================================================================
	// 一阶段技能 2：陨石坠落
	// ==================================================================

	private void startMeteorSkill(int centerCell, Mob caster) {
		meteorCenter = centerCell;
		meteorStage = 1;
		meteorCd = METEOR_CD;
		if (caster.sprite != null) caster.sprite.zap(centerCell);
		Game.runOnRenderThread(() ->
				PucciVfx.playPackSound(Assets.Sounds.PUCCI_METEOR_FALL, Assets.Sounds.BURNING, 0.72f, 0.85f));
		markMeteorZone(centerCell, 1);
		GLog.w(Messages.get(this, "meteor_warn"));
	}

	private void advanceMeteorSkill(Mob caster) {
		if (meteorStage == 1) {
			meteorStage = 2;
			markMeteorZone(meteorCenter, 3);
			if (caster.sprite != null) caster.sprite.zap(meteorCenter);
			Game.runOnRenderThread(() ->
					PucciVfx.playPackSound(Assets.Sounds.PUCCI_METEOR_FALL, Assets.Sounds.BURNING, 0.85f, 0.95f));
		} else if (meteorStage >= 2) {
			int center = meteorCenter;
			meteorStage = 0;
			meteorCenter = -1;
			resolveMeteorImpact(center, caster);
		}
	}

	private static void markMeteorZone(int center, int radius) {
		if (Dungeon.level == null || center < 0 || center >= Dungeon.level.length()) return;
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (Dungeon.level.insideMap(c) && !Dungeon.level.solid[c]
					&& Dungeon.level.distance(center, c) <= radius) {
				GameScene.targetedCell(c, 1.0f);
			}
		}
	}

	private void resolveMeteorImpact(int center, Mob caster) {
		if (Dungeon.level == null || center < 0 || center >= Dungeon.level.length()) return;

		PucciVfx.playMeteor(center);
		Game.runOnRenderThread(() -> {
			PixelScene.shake(5f, 0.6f);
			PucciVfx.playPackSound(Assets.Sounds.PUCCI_METEOR_IMPACT, Assets.Sounds.BLAST, 0.92f, 0.95f);
		});

		Mob sourceMob = caster != null ? caster : this;
		if (Dungeon.level.distance(sourceMob.pos, center) <= 3) {
			PucciMeteorShield shield = Buff.affect(this, PucciMeteorShield.class);
			if (shield != null) {
				shield.grantShield();
			}
		}

		boolean hard = Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
				|| Dungeon.isChallenged(Challenges.STRONGER_BOSSES);

		for (Char ch : Actor.chars().toArray(new Char[0])) {
			if (ch == null || ch == this || ch == sourceMob || !ch.isAlive() || ch.alignment == alignment) continue;
			if (Dungeon.level.distance(ch.pos, center) <= 3) {
				int roll = hard ? Random.NormalIntRange(40, 80) : Random.NormalIntRange(20, 40);
				if (ch instanceof Hero && tryReflectMeteor((Hero) ch, sourceMob, roll)) {
					continue;
				}
				int dmg = Math.max(0, roll - ch.drRoll());
				ch.damage(dmg, this);
			}
		}
	}

	private static boolean tryReflectMeteor(Hero hero, Mob caster, int roll) {
		if (hero == null || !hero.isAlive()) return false;
		boolean matched = false;
		boolean doReflect = false;

		ParryStanceBuff parry = hero.buff(ParryStanceBuff.class);
		if (parry == null) parry = hero.buff(FeintGuardBuff.class);
		if (parry != null) {
			matched = true;
			parry.lastAttacker = caster;
			if (!parry.reflected) {
				parry.reflected = true;
				doReflect = true;
			}
		} else {
			RoundShield.GuardTracker guard = hero.buff(RoundShield.GuardTracker.class);
			if (guard != null && !guard.hasBlocked) {
				matched = true;
				guard.hasBlocked = true;
				doReflect = true;
			} else if (JianXianTalentFuncs.interceptStatusProjectile(hero, caster)) {
				matched = true;
				doReflect = true;
			}
		}

		if (!matched) return false;

		Game.runOnRenderThread(() -> Sample.INSTANCE.play(Assets.Sounds.DUELIST_BLOCK));
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, "格挡!");
		}

		if (doReflect && caster != null && caster.isAlive()) {
			PucciVfx.playMeteor(caster.pos);
			Game.runOnRenderThread(() -> {
				PixelScene.shake(4f, 0.45f);
				PucciVfx.playPackSound(Assets.Sounds.PUCCI_METEOR_IMPACT, Assets.Sounds.BLAST, 0.85f, 1.05f);
			});
			int reflectDmg = Math.max(1, roll - caster.drRoll());
			GLog.p(Messages.get(Pucci.class, "meteor_reflected", caster.name(), reflectDmg));
			caster.damage(reflectDmg, hero);
		}
		return true;
	}

	// ==================================================================
	// 受伤、适应、魔抗与阶段演化
	// ==================================================================

	@Override
	public boolean isInvulnerable(Class effect) {
		if (transitioning || (!routingPriestDamage && isStealthed())) return true;
		return super.isInvulnerable(effect);
	}

	@Override
	public void damage(int dmg, Object src) {
		applyDamage(dmg, src, false);
	}

	void damageFromPriest(int dmg, Object src) {
		applyDamage(dmg, src, true);
	}

	private void applyDamage(int dmg, Object src, boolean fromPriest) {
		if (transitioning || (!fromPriest && isStealthed())) {
			if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));
			return;
		}

		if (phase == PHASE_2 && dmg > 0 && !trueDamageFloat) {
			if (BossAffixFuncs.isMagicDamageSrc(src)) {
				dmg = Math.max(1, Math.round(dmg * 0.5f));
			}
			int adapted = applyIntrinsicAdapt(dmg, src);
			if (adapted < 0) {
				if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "invulnerable"));
				return;
			}
			dmg = adapted;
		}

		int splitThreshold = Math.max(1, (int) Math.ceil(HT * 0.10f) - 1);
		if (phase == PHASE_2 && !lowHpSplitTriggered && dmg > 0) {
			int preShield = shielding();
			int hpDmg = Math.max(0, dmg - preShield);
			if (HP - hpDmg <= splitThreshold) {
				dmg = Math.min(dmg, preShield + Math.max(0, HP - splitThreshold));
			}
		}

		if (fromPriest) routingPriestDamage = true;
		try {
			super.damage(dmg, src);
		} finally {
			routingPriestDamage = false;
		}

		if (phase == PHASE_2 && !lowHpSplitTriggered && HP <= splitThreshold) {
			HP = splitThreshold;
			triggerLowHpSplit();
		}

		if (priest != null) priest.syncHealth();
	}

	@Override
	public void die(Object cause) {
		if (phase == PHASE_1 || transitioning) {
			clearAllDebuffs();
			HP = Math.max(HP, 1);
			if (!transitioning && phase == PHASE_1) {
				beginPhase2Transition();
			}
			return;
		}
		if (phase == PHASE_2 && !lowHpSplitTriggered && !finished) {
			HP = Math.max(1, (int) Math.ceil(HT * 0.10f) - 1);
			triggerLowHpSplit();
			if (priest != null) priest.syncHealth();
			return;
		}
		if (finished) return;
		finished = true;
		if (priest != null) {
			priest.dismiss();
			priest = null;
		}
		dismissMirrorClones();
		super.die(cause);
		if (Dungeon.level instanceof HallsBossLevel) {
			com.shatteredpixel.shatteredpixeldungeon.Badges.validateBeyondHeaven();
			((HallsBossLevel) Dungeon.level).finishPucciFight(this, cause);
		}
	}

	private void triggerLowHpSplit() {
		if (lowHpSplitTriggered || finished) return;
		lowHpSplitTriggered = true;

		Buff.affect(this, LowHpStealthBuff.class, 2f);
		teleportForLowHpSplit();

		int cloneCount = (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)
				|| Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) ? 2 : 1;
		spawnMirrorClones(cloneCount);

		GLog.h(Messages.get(this, "low_hp_split", cloneCount));
		if (Dungeon.hero != null && Game.scene() != null) {
			Dungeon.observe();
		}
	}

	private void teleportForLowHpSplit() {
		if (Dungeon.level == null) return;
		ArrayList<Integer> farCells = new ArrayList<>();
		ArrayList<Integer> anyCells = new ArrayList<>();
		int heroPos = Dungeon.hero != null ? Dungeon.hero.pos : -1;
		for (int c = 0; c < Dungeon.level.length(); c++) {
			if (!Dungeon.level.insideMap(c) || !Dungeon.level.passable[c]
					|| Dungeon.level.solid[c] || Dungeon.level.pit[c]
					|| c == pos || Actor.findChar(c) != null) {
				continue;
			}
			anyCells.add(c);
			if (heroPos < 0 || Dungeon.level.distance(c, heroPos) >= 5) {
				farCells.add(c);
			}
		}
		Integer dest = !farCells.isEmpty() ? Random.element(farCells) : Random.element(anyCells);
		if (dest == null) return;

		selfTeleporting = true;
		try {
			pos = dest;
			if (sprite != null) {
				sprite.place(pos);
			}
		} finally {
			selfTeleporting = false;
		}
	}

	private void spawnMirrorClones(int count) {
		if (Dungeon.level == null || count <= 0) return;
		int anchor = Dungeon.hero != null ? Dungeon.hero.pos : pos;
		ArrayList<Integer> candidates = new ArrayList<>();
		int maxRadius = Math.max(Dungeon.level.width(), Dungeon.level.height());
		for (int r = 1; r <= maxRadius && candidates.size() < count * 3; r++) {
			for (int c = 0; c < Dungeon.level.length(); c++) {
				if (!Dungeon.level.insideMap(c) || !Dungeon.level.passable[c]
						|| Dungeon.level.solid[c] || Dungeon.level.pit[c]
						|| Actor.findChar(c) != null || candidates.contains(c)) {
					continue;
				}
				if (Dungeon.level.distance(anchor, c) == r) {
					candidates.add(c);
				}
			}
		}
		int spawned = 0;
		for (int i = 0; i < count && !candidates.isEmpty(); i++) {
			int cell = candidates.remove(0);
			MirrorClone clone = new MirrorClone();
			clone.pos = cell;
			clone.bind(this);
			GameScene.add(clone);
			if (Game.scene() == null && !Actor.all().contains(clone)) {
				Actor.add(clone);
			}
			spawned++;
		}
	}

	private void dismissMirrorClones() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return;
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob instanceof MirrorClone && ((MirrorClone) mob).ownerId == id()) {
				((MirrorClone) mob).dismiss();
			}
		}
	}

	public void beginPhase2Transition() {
		if (phase >= PHASE_2 || transitioning) return;
		// 先清除所有负面状态（含诅咒/破灭/流血/延迟伤害），再进入转阶段流程
		clearAllDebuffs();
		transitioning = true;
		meteorStage = 0;
		meteorCenter = -1;

		if (Dungeon.hero != null) {
			Buff.detach(Dungeon.hero, GravityLiftBuff.class);
		}
		GLog.h(Messages.get(this, "phase2_start"));

		// 无界面或无精灵（如无头测试）不阻塞真实时间，由调用方直接推演或立刻完成
		if (sprite == null || Game.scene() == null) {
			completePhase2Transition();
			return;
		}

		Game.runOnRenderThread(() -> {
			if (sprite instanceof PucciSprite) {
				((PucciSprite) sprite).playAscend();
			}
			PucciVfx.playPackSound(Assets.Sounds.PUCCI_ASCEND, Assets.Sounds.BLAST, 0.95f, 1.10f);
		});

		Actor.scheduleRealtime(1.0f, () -> {
			if (!isAlive() || phase >= PHASE_2) return;
			PucciVfx.playHeavenAscension(pos);
			Game.runOnRenderThread(() -> {
				PixelScene.shake(5f, 0.8f);
				Sample.INSTANCE.play(Assets.Sounds.BLAST, 1f, 1.15f);
			});
		});

		Actor.scheduleRealtime(1.55f, this::completePhase2Transition);
	}

	public void completePhase2Transition() {
		if (phase == PHASE_2) return;
		clearAllDebuffs();
		phase = PHASE_2;
		transitioning = false;
		HT = HP = phase2MaxHp();
		defenseSkill = 40;
		timeAccelStacks = 0;
		adaptType = null;
		adaptReduction = 0f;
		adaptTurns = 0;
		Buff.affect(this, TimeAccelBuff.class);

		if (Dungeon.level instanceof HallsBossLevel) {
			((HallsBossLevel) Dungeon.level).activateStarryArena(pos);
			if (!restoring) ensurePriest();
		}

		Game.runOnRenderThread(() -> {
			BossHealthBar.assignBoss(this, true);
			BossHealthBar.bleed(true);
			if (sprite instanceof PucciSprite) {
				((PucciSprite) sprite).switchToPhase2();
			}
			if (Dungeon.level != null) {
				Dungeon.level.playLevelMusic();
			}
		});
	}

	@Override
	public void healFrom(int amount, Mob source) {
		super.healFrom(amount, source);
		if (priest != null) priest.syncHealth();
	}

	/** Reconnect only after the level has deserialized every mob. */
	public void linkPriest(HallsBossLevel level) {
		if (!isPhase2() || !isAlive()) return;
		for (Mob mob : level.mobs.toArray(new Mob[0])) {
			if (!(mob instanceof PucciPriest)) continue;
			PucciPriest body = (PucciPriest) mob;
			if (priest == body) continue;
			if (priest == null && body.ownerId == id()) {
				priest = body;
				body.bind(this);
			} else {
				level.mobs.remove(body);
			}
		}
	}

	private void ensurePriest() {
		if (!(Dungeon.level instanceof HallsBossLevel) || !isPhase2() || finished
				|| !isAlive() || !Dungeon.level.mobs.contains(this)) return;
		if (priest != null && Dungeon.level.mobs.contains(priest)) {
			priest.syncHealth();
			return;
		}
		priest = null;
		linkPriest((HallsBossLevel) Dungeon.level);
		if (priest != null) return;
		int cell = PucciPriest.spawnCell(this);
		if (cell < 0) return;
		priest = new PucciPriest();
		priest.pos = cell;
		priest.bind(this);
		priest.startClock(gravityCd, meteorCd);
		GameScene.add(priest);
		if (Game.scene() == null) Actor.add(priest);
	}

	boolean priestCast(PucciPriest caster, boolean seesHero) {
		if (meteorStage > 0) {
			if (caster.warningReady()) {
				advanceMeteorSkill(caster);
				caster.warnForTurn();
			}
			return true;
		}
		if (!seesHero || Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.isUntargetable()
				|| caster.isCharmedBy(Dungeon.hero)) return false;
		if (caster.gravityReady() && Dungeon.hero.buff(GravityLiftBuff.class) == null) {
			caster.resetGravity(GRAVITY_CD);
			castGravityControl(Dungeon.hero, caster);
			return true;
		}
		if (caster.meteorReady()) {
			caster.resetMeteor(METEOR_CD);
			startMeteorSkill(Dungeon.hero.pos, caster);
			return true;
		}
		return false;
	}

	void priestControlled(Buff effect) {
		if (effect == null) return;
		if (isControlEffect(effect.getClass()) && phase == PHASE_2 && !transitioning && !restoring && isAlive()
				&& buff(ControlImmunityBuff.class) == null) {
			interruptAcceleration();
		}
	}

	private void clearAllDebuffs() {
		for (Buff b : buffs().toArray(new Buff[0])) {
			if (b == null) continue;
			if (b.type == Buff.buffType.NEGATIVE
					|| b instanceof Curse
					|| b instanceof Doom
					|| b instanceof Bleeding
					|| b instanceof Viscosity.DeferedDamage
					|| b instanceof SoulBind) {
				b.detach();
			}
		}
	}

	// ==================================================================
	// 二阶段特性：适应 + 气体免疫 + 受控打断 + 每5层真伤
	// ==================================================================

	private void tickIntrinsicAdapt() {
		if (adaptType != null) {
			adaptTurns++;
			if (adaptTurns >= ADAPT_MAX_TURNS) {
				adaptType = null;
				adaptReduction = 0f;
				adaptTurns = 0;
			}
		}
	}

	private int applyIntrinsicAdapt(int dmg, Object src) {
		String type = damageType(src);
		if (type.equals(adaptType)) {
			adaptReduction = Math.min(1f, adaptReduction + 0.4f);
		} else {
			adaptType = type;
			adaptReduction = 0f;
			adaptTurns = 0;
		}
		if (adaptReduction >= 1f) return -1;
		if (adaptReduction > 0f) return Math.max(1, Math.round(dmg * (1f - adaptReduction)));
		return dmg;
	}

	private static String damageType(Object src) {
		if (src == null) return "other";
		if (src instanceof Burning) return "fire";
		if (src instanceof Poison || src instanceof Corrosion) return "poison";
		if (src instanceof WandOfLightning) return "shock";
		if (src instanceof WandOfFrost) return "ice";
		if (AntiMagic.RESISTS.contains(src.getClass())) return "magic";
		if (src instanceof Char || src instanceof MissileWeapon) return "physical";
		return "other";
	}

	@Override
	public boolean isImmune(Class effect) {
		if (transitioning || (!routingPriestDamage && isStealthed())) return true;
		if (phase == PHASE_2) {
			if (isGasEffect(effect)) return true;
			if (isControlEffect(effect) && buff(ControlImmunityBuff.class) != null) return true;
		}
		return super.isImmune(effect);
	}

	private static boolean isGasEffect(Class effect) {
		if (effect == null) return false;
		return effect == ToxicGas.class
				|| effect == CorrosiveGas.class
				|| effect == ParalyticGas.class
				|| effect == ConfusionGas.class
				|| effect == StenchGas.class
				|| effect == SmokeScreen.class
				|| effect == StormCloud.class
				|| effect == Electricity.class
				|| effect == Blizzard.class
				|| effect == Inferno.class
				|| effect == BossToxicGas.class
				|| effect == AnestheticGas.class
				|| effect == FetidMistGas.class
				|| effect == FetidSprayGas.class
				|| effect == SwampToxicGas.class
				|| effect == DeathCaveStunGas.class
				|| effect == DeathCaveToxicGas.class
				|| effect == ChessCorrosiveGas.class
				|| effect == DarkFogField.class;
	}

	public static boolean isControlEffect(Class effect) {
		if (effect == null) return false;
		return Paralysis.class.isAssignableFrom(effect)
				|| Frost.class.isAssignableFrom(effect)
				|| Sleep.class.isAssignableFrom(effect)
				|| MagicalSleep.class.isAssignableFrom(effect)
				|| TimeStasis.class.isAssignableFrom(effect)
				|| Roots.class.isAssignableFrom(effect)
				|| Daze.class.isAssignableFrom(effect)
				|| Charm.class.isAssignableFrom(effect)
				|| Slow.class.isAssignableFrom(effect)
				|| Chill.class.isAssignableFrom(effect)
				|| Blindness.class.isAssignableFrom(effect)
				|| Cripple.class.isAssignableFrom(effect)
				|| Terror.class.isAssignableFrom(effect)
				|| Dread.class.isAssignableFrom(effect)
				|| SoulBind.class.isAssignableFrom(effect)
				|| Vertigo.class.isAssignableFrom(effect)
				|| Amok.class.isAssignableFrom(effect)
				|| Silence.class.isAssignableFrom(effect)
				|| MudSlowBuff.class.isAssignableFrom(effect)
				|| SnowfieldCold.class.isAssignableFrom(effect)
				|| PermafrostBuff.class.isAssignableFrom(effect)
				|| HurricanePinned.class.isAssignableFrom(effect)
				|| GiantHandGrab.class.isAssignableFrom(effect)
				|| ConfusionEye.class.isAssignableFrom(effect)
				|| BuzzDisturb.class.isAssignableFrom(effect)
				|| AnestheticDrowsy.class.isAssignableFrom(effect)
				|| Drowsy.class.isAssignableFrom(effect);
	}

	public static boolean isActionLock(Class effect) {
		if (effect == null) return false;
		return Paralysis.class.isAssignableFrom(effect)
				|| Frost.class.isAssignableFrom(effect)
				|| Sleep.class.isAssignableFrom(effect)
				|| MagicalSleep.class.isAssignableFrom(effect)
				|| TimeStasis.class.isAssignableFrom(effect)
				|| Silence.class.isAssignableFrom(effect);
	}

	@Override
	public synchronized boolean add(Buff buff) {
		if ((transitioning || isStealthed()) && buff != null
				&& (buff.type == Buff.buffType.NEGATIVE || buff instanceof Curse || buff instanceof Doom)) {
			return false;
		}
		boolean added = super.add(buff);
		if (added && !restoring) {
			if (phase == PHASE_1 && isActionLock(buff.getClass()) && meteorStage > 0) {
				meteorStage = 0;
				meteorCenter = -1;
			}
			if (phase == PHASE_2
					&& isControlEffect(buff.getClass())
					&& buff(ControlImmunityBuff.class) == null) {
				interruptAcceleration();
			}
		}
		return added;
	}

	private void interruptAcceleration() {
		timeAccelStacks = 0;
		Buff.affect(this, ControlImmunityBuff.class, 10f);
		Buff.affect(this, TimeAccelBuff.class);
		GLog.w(Messages.get(this, "accel_interrupted"));
		if (sprite != null) {
			sprite.showStatus(CharSprite.WARNING, Messages.get(this, "accel_interrupted_tag"));
		}
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (phase == PHASE_2) {
			PucciVfx.playMihSlash(pos, enemy != null ? enemy.pos : pos);
			Game.runOnRenderThread(() ->
					PucciVfx.playPackSound(Assets.Sounds.PUCCI_MIH_SLASH, Assets.Sounds.HIT_SLASH, 0.80f, 1.15f));
			int tiers = timeAccelStacks / 5;
			if (tiers > 0 && enemy != null && enemy.isAlive()) {
				int extraTrue = Math.max(1, Math.round(tiers * (enemy.HT * 0.01f + damage * 0.10f)));
				boolean prev = enemy.trueDamageFloat;
				try {
					enemy.trueDamageFloat = true;
					enemy.damage(extraTrue, this);
				} finally {
					enemy.trueDamageFloat = prev;
				}
			}
		}
		return damage;
	}

	// ==================================================================
	// 序列化
	// ==================================================================

	private static final String KEY_PHASE = "phase";
	private static final String KEY_TRANSITIONING = "transitioning";
	private static final String KEY_GRAVITY_CD = "gravity_cd";
	private static final String KEY_METEOR_CD = "meteor_cd";
	private static final String KEY_METEOR_STAGE = "meteor_stage";
	private static final String KEY_METEOR_CENTER = "meteor_center";
	private static final String KEY_ACCEL_STACKS = "accel_stacks";
	private static final String KEY_ADAPT_TYPE = "adapt_type";
	private static final String KEY_ADAPT_REDUCTION = "adapt_reduction";
	private static final String KEY_ADAPT_TURNS = "adapt_turns";
	private static final String KEY_LOW_HP_SPLIT = "low_hp_split";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_PHASE, phase);
		bundle.put(KEY_TRANSITIONING, transitioning);
		bundle.put(KEY_GRAVITY_CD, gravityCd);
		bundle.put(KEY_METEOR_CD, meteorCd);
		bundle.put(KEY_METEOR_STAGE, meteorStage);
		bundle.put(KEY_METEOR_CENTER, meteorCenter);
		bundle.put(KEY_ACCEL_STACKS, timeAccelStacks);
		if (adaptType != null) bundle.put(KEY_ADAPT_TYPE, adaptType);
		bundle.put(KEY_ADAPT_REDUCTION, adaptReduction);
		bundle.put(KEY_ADAPT_TURNS, adaptTurns);
		bundle.put(KEY_LOW_HP_SPLIT, lowHpSplitTriggered);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		restoring = true;
		try {
			super.restoreFromBundle(bundle);
			phase = bundle.contains(KEY_PHASE) ? bundle.getInt(KEY_PHASE) : PHASE_1;
			transitioning = bundle.getBoolean(KEY_TRANSITIONING);
			gravityCd = bundle.getInt(KEY_GRAVITY_CD);
			meteorCd = bundle.contains(KEY_METEOR_CD) ? bundle.getInt(KEY_METEOR_CD) : METEOR_INIT_CD;
			meteorStage = bundle.getInt(KEY_METEOR_STAGE);
			meteorCenter = bundle.contains(KEY_METEOR_CENTER) ? bundle.getInt(KEY_METEOR_CENTER) : -1;
			timeAccelStacks = bundle.getInt(KEY_ACCEL_STACKS);
			adaptType = bundle.contains(KEY_ADAPT_TYPE) ? bundle.getString(KEY_ADAPT_TYPE) : null;
			adaptReduction = bundle.getFloat(KEY_ADAPT_REDUCTION);
			adaptTurns = bundle.getInt(KEY_ADAPT_TURNS);
			lowHpSplitTriggered = bundle.getBoolean(KEY_LOW_HP_SPLIT);

			if (transitioning) {
				completePhase2Transition();
			}
		} finally {
			restoring = false;
		}
	}

	// ==================================================================
	// 专属 Buff：重力浮空 / 陨石护盾 / 时间加速显示 / 控制免疫
	// ==================================================================

	public static class GravityLiftBuff extends Buff {

		{
			type = buffType.NEGATIVE;
			announced = true;
			actPriority = HERO_PRIO + 1;
		}

		int bossId = -1;
		private int stage = 0; // 0 locked, 1 lift-low, 2 lift-high, 3 slam

		void setup(int bossId) {
			this.bossId = bossId;
			this.stage = 0;
			if (target != null) target.rooted = true;
		}

		public int stage() {
			return stage;
		}

		@Override
		public boolean attachTo(Char target) {
			if (target == null || isImmuneToGravityControl(target)) return false;
			if (!super.attachTo(target)) return false;
			target.rooted = true;
			return true;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || isImmuneToGravityControl(target)) {
				detach();
				return true;
			}
			Actor owner = Actor.findById(bossId);
			boolean valid = owner instanceof PucciPriest && ((PucciPriest) owner).linked()
					|| owner instanceof Pucci && ((Pucci) owner).isAlive()
					&& ((Pucci) owner).phase() == PHASE_1 && !((Pucci) owner).isTransitioning();
			if (!valid) {
				detach();
				return true;
			}

			target.rooted = true;
			stage++;
			if (stage == 1) {
				liftVisual(target, -12f);
				spend(TICK);
				return true;
			} else if (stage == 2) {
				liftVisual(target, -24f);
				spend(TICK);
				return true;
			} else {
				slamAndSettle(target);
				detach();
				return true;
			}
		}

		private static void liftVisual(final Char victim, final float dy) {
			Game.runOnRenderThread(() -> {
				if (victim.sprite == null) return;
				PointF base = DungeonTilemap.tileToWorld(victim.pos);
				victim.sprite.point(new PointF(base.x, base.y + dy));
			});
		}

		private static void slamAndSettle(final Char victim) {
			Game.runOnRenderThread(() -> {
				if (victim.sprite != null) {
					SpriteAnim.snapToCell(victim);
				}
				PixelScene.shake(4f, 0.5f);
				PucciVfx.playPackSound(Assets.Sounds.PUCCI_GRAVITY_SLAM, Assets.Sounds.ROCKS, 0.90f, 0.90f);
			});
			PucciVfx.playGravitySlam(victim.pos);

			ElixirOfFeatherFall.FeatherBuff feather = victim.buff(ElixirOfFeatherFall.FeatherBuff.class);
			if (feather != null) {
				com.watabou.noosa.particles.Emitter e = victim.sprite != null ? victim.sprite.emitter() : null;
				if (e != null) {
					e.burst(Speck.factory(Speck.JET), 18);
				}
				feather.processFall();
				return;
			}
			if (victim.isImmune(Chasm.class)) {
				return;
			}

			int low = Math.min(victim.HP / 2, victim.HT / 4);
			int high = Math.max(victim.HP / 2, victim.HT / 4);
			int baseFall = Math.max(victim.HP / 2, Random.NormalIntRange(low, high));
			int dmg = Math.max(1, Math.round(baseFall * 0.5f));
			victim.damage(dmg, new Chasm());
		}

		@Override
		public void detach() {
			if (target != null) {
				if (target.buff(Roots.class) == null) {
					target.rooted = false;
				}
				Game.runOnRenderThread(() -> {
					if (target.sprite != null) SpriteAnim.snapToCell(target);
				});
			}
			super.detach();
		}

		@Override
		public int icon() {
			return BuffIndicator.LEVITATION;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", Math.max(0, 3 - stage));
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("boss_id", bossId);
			bundle.put("stage", stage);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bossId = bundle.getInt("boss_id");
			stage = bundle.getInt("stage");
		}
	}

	public static class PucciMeteorShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
		}

		private int holdTurns = METEOR_SHIELD_HOLD;

		void grantShield() {
			setShield(METEOR_SHIELD);
			holdTurns = METEOR_SHIELD_HOLD;
		}

		public int holdTurns() {
			return holdTurns;
		}

		@Override
		public boolean act() {
			if (shielding() <= 0) {
				detach();
				return true;
			}
			if (holdTurns > 0) {
				holdTurns--;
			} else {
				absorbDamage(METEOR_SHIELD_DECAY);
				if (shielding() <= 0) {
					detach();
					return true;
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(shielding());
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", shielding(), holdTurns);
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("hold_turns", holdTurns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			holdTurns = bundle.getInt("hold_turns");
		}
	}

	public static class TimeAccelBuff extends Buff {

		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.HASTE;
		}

		@Override
		public String iconTextDisplay() {
			int stacks = target instanceof Pucci ? ((Pucci) target).timeAccelStacks() : 0;
			return Integer.toString(stacks);
		}

		@Override
		public String desc() {
			int stacks = target instanceof Pucci ? ((Pucci) target).timeAccelStacks() : 0;
			int pct = stacks * 15;
			return Messages.get(this, "desc", stacks, pct, stacks / 5);
		}
	}

	public static class ControlImmunityBuff extends FlavourBuff {

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public int icon() {
			return BuffIndicator.IMMUNITY;
		}
	}

	/** 二阶段首次低于 10% 生命触发的 2 回合隐身与不可选取状态。 */
	public static class LowHpStealthBuff extends FlavourBuff {

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean attachTo(Char target) {
			if (!super.attachTo(target)) return false;
			target.invisible++;
			if (target.sprite != null) {
				Game.runOnRenderThread(() -> {
					if (target.sprite != null) {
						target.sprite.visible = false;
						target.sprite.alpha(0f);
					}
				});
			}
			if (Dungeon.hero != null && Game.scene() != null) {
				Dungeon.observe();
			}
			return true;
		}

		@Override
		public void detach() {
			if (target != null) {
				target.invisible = Math.max(0, target.invisible - 1);
				if (target.invisible <= 0 && target.sprite != null) {
					Game.runOnRenderThread(() -> {
						if (target.sprite != null) {
							target.sprite.visible = true;
							target.sprite.resetColor();
						}
					});
				}
			}
			super.detach();
			if (Dungeon.hero != null && Game.scene() != null) {
				Dungeon.observe();
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.INVISIBLE;
		}
	}

	/**
	 * 天堂制造二阶段低于 10% 生命时在玩家附近生成的镜像复制体：
	 * - 无主动技能（仅近战追击）；
	 * - 继承天堂制造全部二阶段属性与时间加速加成（血量与攻击力为 35%）。
	 */
	public static class MirrorClone extends Mob {

		int ownerId = -1;
		private transient Pucci owner;
		private String adaptType = null;
		private float adaptReduction = 0f;
		private int adaptTurns = 0;
		private transient boolean quietDismiss = false;

		{
			spriteClass = PucciSprite.CloneSprite.class;
			defenseSkill = 40;
			EXP = 0;
			firstAdded = false;
			pokeProfiled = true;
			bossIntroSeen = true;
			properties.add(Property.BOSS_MINION);
			state = HUNTING;
		}

		public void bind(Pucci master) {
			owner = master;
			if (master == null) return;
			ownerId = master.id();
			HT = HP = Math.max(1, Math.round(master.HT * 0.35f));
			defenseSkill = master.defenseSkill;
			pokeNature = master.pokeNature;
			state = HUNTING;
			if (Dungeon.hero != null) {
				aggro(Dungeon.hero);
				target = Dungeon.hero.pos;
			}
		}

		private Pucci findOwner() {
			if (owner != null) {
				if (owner.isAlive() && owner.isPhase2()) return owner;
				return null;
			}
			if (ownerId != -1) {
				Actor a = Actor.findById(ownerId);
				if (a instanceof Pucci) {
					owner = (Pucci) a;
					if (owner.isAlive() && owner.isPhase2()) return owner;
					return null;
				}
			}
			if (Dungeon.level != null && Dungeon.level.mobs != null) {
				for (Mob m : Dungeon.level.mobs) {
					if (m instanceof Pucci && m.id() == ownerId && m.isAlive() && ((Pucci) m).isPhase2()) {
						owner = (Pucci) m;
						return owner;
					}
				}
			}
			return null;
		}

		public int timeAccelStacks() {
			Pucci m = findOwner();
			return m != null ? m.timeAccelStacks() : 0;
		}

		public float timeAccelMultiplier() {
			Pucci m = findOwner();
			return m != null ? m.timeAccelMultiplier() : 1f;
		}

		@Override
		public int damageRoll() {
			Pucci m = findOwner();
			int base = m != null ? m.damageRoll() : Random.NormalIntRange(15, 40);
			return Math.max(1, Math.round(base * 0.35f));
		}

		@Override
		public int drRoll() {
			return 0;
		}

		@Override
		public int attackSkill(Char target) {
			return INFINITE_ACCURACY;
		}

		@Override
		public int defenseSkill(Char enemy) {
			int base = super.defenseSkill(enemy);
			if (base > 0) {
				return Math.round(base * timeAccelMultiplier());
			}
			return base;
		}

		@Override
		public float speed() {
			return super.speed() * timeAccelMultiplier();
		}

		@Override
		public float attackDelay() {
			return Math.max(0.05f, super.attackDelay() / timeAccelMultiplier());
		}

		@Override
		protected void spend(float time) {
			if (time > 0f) {
				super.spend(Math.max(0.05f, time));
			} else {
				super.spend(time);
			}
		}

		@Override
		protected boolean act() {
			Pucci m = findOwner();
			if (m == null || !m.isAlive()) {
				dismiss();
				return true;
			}
			if (adaptType != null) {
				adaptTurns++;
				if (adaptTurns >= ADAPT_MAX_TURNS) {
					adaptType = null;
					adaptReduction = 0f;
					adaptTurns = 0;
				}
			}
			return super.act();
		}

		@Override
		public boolean isImmune(Class effect) {
			if (isGasEffect(effect)) return true;
			Pucci m = findOwner();
			if (m != null && isControlEffect(effect) && m.buff(ControlImmunityBuff.class) != null) {
				return true;
			}
			return super.isImmune(effect);
		}

		@Override
		public void damage(int dmg, Object src) {
			if (quietDismiss) return;
			if (dmg > 0 && !trueDamageFloat) {
				if (BossAffixFuncs.isMagicDamageSrc(src)) {
					dmg = Math.max(1, Math.round(dmg * 0.5f));
				}
				String type = damageType(src);
				if (type.equals(adaptType)) {
					adaptReduction = Math.min(1f, adaptReduction + 0.4f);
				} else {
					adaptType = type;
					adaptReduction = 0f;
					adaptTurns = 0;
				}
				if (adaptReduction >= 1f) {
					if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, Messages.get(Pucci.class, "invulnerable"));
					return;
				}
				if (adaptReduction > 0f) {
					dmg = Math.max(1, Math.round(dmg * (1f - adaptReduction)));
				}
			}
			super.damage(dmg, src);
		}

		@Override
		public int attackProc(Char enemy, int damage) {
			damage = super.attackProc(enemy, damage);
			PucciVfx.playMihSlash(pos, enemy != null ? enemy.pos : pos);
			Game.runOnRenderThread(() ->
					PucciVfx.playPackSound(Assets.Sounds.PUCCI_MIH_SLASH, Assets.Sounds.HIT_SLASH, 0.72f, 1.20f));
			int tiers = timeAccelStacks() / 5;
			if (tiers > 0 && enemy != null && enemy.isAlive()) {
				int extraTrue = Math.max(1, Math.round(tiers * (enemy.HT * 0.01f + damage * 0.10f)));
				boolean prev = enemy.trueDamageFloat;
				try {
					enemy.trueDamageFloat = true;
					enemy.damage(extraTrue, this);
				} finally {
					enemy.trueDamageFloat = prev;
				}
			}
			return damage;
		}

		void dismiss() {
			quietDismiss = true;
			HP = 0;
			owner = null;
			if (Dungeon.level != null && Dungeon.level.mobs != null) {
				Dungeon.level.mobs.remove(this);
			}
			Actor.remove(this);
			if (sprite != null) {
				sprite.killAndErase();
			}
		}

		private static final String KEY_OWNER_ID = "owner_id";
		private static final String KEY_CLONE_ADAPT_TYPE = "adapt_type";
		private static final String KEY_CLONE_ADAPT_REDUCTION = "adapt_reduction";
		private static final String KEY_CLONE_ADAPT_TURNS = "adapt_turns";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(KEY_OWNER_ID, ownerId);
			if (adaptType != null) bundle.put(KEY_CLONE_ADAPT_TYPE, adaptType);
			bundle.put(KEY_CLONE_ADAPT_REDUCTION, adaptReduction);
			bundle.put(KEY_CLONE_ADAPT_TURNS, adaptTurns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			ownerId = bundle.contains(KEY_OWNER_ID) ? bundle.getInt(KEY_OWNER_ID) : -1;
			adaptType = bundle.contains(KEY_CLONE_ADAPT_TYPE) ? bundle.getString(KEY_CLONE_ADAPT_TYPE) : null;
			adaptReduction = bundle.getFloat(KEY_CLONE_ADAPT_REDUCTION);
			adaptTurns = bundle.getInt(KEY_CLONE_ADAPT_TURNS);
		}
	}
}

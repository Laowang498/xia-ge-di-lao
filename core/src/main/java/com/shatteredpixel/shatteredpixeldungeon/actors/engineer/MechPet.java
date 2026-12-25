/*
 * 虾哥地牢 —— 机关师·机甲驾驶员：死亡洞窟机器人宠物（2026-11-23）。
 *
 * 口径（用户确认 M5）：
 *  - 选择机甲驾驶员时随机召唤 3 个死亡洞窟机器人（不做合体技能）。
 *  - 机体强化：+1 生命 +15；+2 生命 +25、最低伤害 +2 / 最高伤害 +4；+3 死亡延迟 1 回合爆炸（1 格 30% 最大生命物理）。
 *  - 超级进化：+1 可扔升级卷轴进化（5 回合不可选取）；+2 死亡留残骸，3 个维修套件复活；+3 主动躲开敌人技能预警格。
 *  - 维修：扔维修套件治疗，见 RepairKit / MechPilotFuncs.MechRepair。
 *
 * 继承 DirectableAlly：自动跟随英雄、自动索敌、跨层携带。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveMagicOrbFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveRocketFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.*;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechPet extends DirectableAlly {

	/** 死亡洞窟机器人类型（与静态表一一对应）。 */
	public static final int TYPES = 7;

	//类型常量（机甲融合技能绑定用）
	public static final int TYPE_BASIC  = 0;  //基础矿洞机器人
	public static final int TYPE_GIANT  = 1;  //巨手机器人
	public static final int TYPE_MAGIC  = 2;  //蕴魔机器人
	public static final int TYPE_ROCKET = 3;  //集束火箭-蹦蹦
	public static final int TYPE_ANTI   = 4;  //反魔巨石机器人
	public static final int TYPE_DZ101  = 5;  //DZ-101
	public static final int TYPE_STONE  = 6;  //巨石破碎者

	private static final Class<? extends CharSprite>[] SPRITES = new Class[]{
			DeathCaveBasicBotSprite.class,
			DeathCaveGiantBotSprite.class,
			DeathCaveMagicBotSprite.class,
			DeathCaveRocketBotSprite.class,
			DeathCaveAntiMagicBotSprite.class,
			DeathCaveHealerBotSprite.class,
			DeathCaveStoneBreakerSprite.class
	};
	private static final String[] NAMES = {
			"基础矿洞机器人", "巨手机器人", "蕴魔机器人", "集束火箭-蹦蹦",
			"反魔巨石机器人", "DZ-101", "巨石破碎者"
	};
	private static final int[] HTS   = {48, 45, 40, 30, 120, 50, 170};
	private static final int[] DEFS  = {13, 16, 12, 13, 12, 13, 10};
	private static final int[] ACCS  = {17, 30, 60, 30, 60, 27, 26};
	private static final int[] DMIN  = {7, 5, 3, 7, 18, 7, 5};
	private static final int[] DMAX  = {20, 13, 8, 10, 22, 27, 25};
	private static final int[] DRMAX = {7, 0, 0, 4, 0, 0, 0};

	private int type;
	/** 进化次数：每次 +20% 基础生命、+2 最低 / +4 最高伤害。 */
	private int evolveLevel;
	/** 维修 +3 脱战回血计数（每 2 回合 +1）。 */
	private int regenTicks;

	// ==================== 远程攻击（2026-11-27 修复：召唤机器人无法远程攻击） ====================
	//原版死亡洞窟机器人（蕴魔/蹦蹦/反魔/DZ-101）都有 6 格远程攻击 AI，
	//MechPet 之前只套用了贴图与数值表，导致召唤版全部只能近战。此处按原版口径补齐。

	/** 远程射程（与原版蕴魔/蹦蹦/反魔/DZ-101 一致）。 */
	public static final int PET_RANGE = 6;
	/** 蕴魔机器人：魔法球上限（原版 2）。 */
	private static final int ORB_CAP = 2;
	/** 蹦蹦：单轮连发火箭数（原版 4）与换弹回合（原版 2）。 */
	private static final int ROCKETS = 4;
	private static final int RELOAD_TURNS = 2;
	/** 蕴魔：当前魔法球数（随档）。 */
	private int orbCount = ORB_CAP;
	/** 蹦蹦：连发进行中（真实时间演出，不入档）。 */
	private boolean volleyActive = false;
	/** 蹦蹦：换弹剩余回合。 */
	private int reloadTurns = 0;

	private static final String ORBS = "mech_pet_orbs";

	private static final String TYPE = "mech_type";
	private static final String EVOLVE = "mech_evolve";

	{
		EXP = 0;
		maxLvl = 0;
		intelligentAlly = true;

		immunities.add(Poison.class);
		properties.add(Property.INORGANIC);
	}

	public void initType(int type) {
		this.type = Math.max(0, Math.min(TYPES - 1, type));
		spriteClass = SPRITES[this.type];
		HT = HP = HTValue();
		//远程单位需要更远的视野才能索敌（原版蕴魔机器人同口径：RANGE+1）
		if (isRangedType()) {
			viewDistance = PET_RANGE + 1;
		}
	}

	/** 蕴魔/蹦蹦/反魔/DZ-101 四型具备 6 格远程攻击（与原版死亡洞窟机器人一致）。 */
	public boolean isRangedType() {
		return type == TYPE_MAGIC || type == TYPE_ROCKET || type == TYPE_ANTI || type == TYPE_DZ101;
	}

	/** 复活时保留进化次数；必须在 initType 之前调用（HT 按进化后的值计算）。 */
	public void initEvolution(int evolveLevel) {
		this.evolveLevel = Math.max(0, evolveLevel);
	}

	public int type() {
		return type;
	}

	public int evolveLevel() {
		return evolveLevel;
	}

	private int armorLevel() {
		return MechPilotFuncs.armorLevel();
	}

	private int evolveTalent() {
		return MechPilotFuncs.evolveLevel();
	}

	/** 当前基础生命：机器人基础值 + 机体强化 + 进化。 */
	private int HTValue() {
		int hp = HTS[type];
		int armor = armorLevel();
		if (armor >= 2) hp += 25;
		else if (armor >= 1) hp += 15;
		return hp + Math.round(HTS[type] * 0.2f * evolveLevel);
	}

	@Override
	public String name() {
		return NAMES[type];
	}

	@Override
	public int damageRoll() {
		int armor = armorLevel();
		int mn = DMIN[type] + (armor >= 2 ? 2 : 0) + evolveLevel * 2;
		int mx = DMAX[type] + (armor >= 2 ? 4 : 0) + evolveLevel * 4;
		return Random.NormalIntRange(mn, mx);
	}

	@Override
	public int attackSkill(Char target) {
		return ACCS[type];
	}

	@Override
	public int defenseSkill(Char enemy) {
		return DEFS[type];
	}

	@Override
	public int drRoll() {
		return super.drRoll() + (DRMAX[type] > 0 ? Random.NormalIntRange(0, DRMAX[type]) : 0);
	}

	@Override
	protected boolean act() {
		//进化中：原地不动（Invisibility 使敌人无法选取）
		if (buff(MechEvolving.class) != null) {
			spend(TICK);
			return true;
		}

		//天赋可能在召唤后才加点：每回合同步一次机体的最大生命
		int target = HTValue();
		if (HT != target) {
			int missing = Math.max(0, HT - HP);
			HT = target;
			HP = Math.max(1, Math.min(HT, HT - missing));
		}

		maybeRegen();

		//远程单位回合推进：蹦蹦换弹递减；蕴魔每回合补 1 颗魔法球
		if (reloadTurns > 0) {
			reloadTurns--;
		}
		if (type == TYPE_MAGIC && orbCount < ORB_CAP) {
			orbCount++;
			syncOrbs();
		}

		//超级进化 +3：站在敌人技能预警格上时主动躲避
		if (evolveTalent() >= 3 && dodgeTargeted()) {
			return true;
		}

		return super.act();
	}

	// ==================== 远程攻击 AI（按原版死亡洞窟机器人口径） ====================

	@Override
	protected boolean canAttack(Char enemy) {
		if (enemy == null) return false;
		if (Dungeon.level.adjacent(pos, enemy.pos)) return true;
		return rangedClearShot(enemy);
	}

	@Override
	protected boolean doAttack(Char enemy) {
		//近身走普通近战
		if (Dungeon.level.adjacent(pos, enemy.pos)) {
			return super.doAttack(enemy);
		}
		if (!rangedClearShot(enemy)) {
			return super.doAttack(enemy);
		}
		switch (type) {
			case TYPE_MAGIC:
				fireOrbs(enemy);
				return true;
			case TYPE_ROCKET:
				beginVolley();
				spend(0.1f);
				return true;
			case TYPE_ANTI:
				firePurpleOrb(enemy);
				return true;
			default:
				firePoisonRay(enemy);
				return true;
		}
	}

	/** 远程可打击（决定要不要开始新一轮攻击）：弹道可达 + 不在换弹/连发中。 */
	private boolean rangedClearShot(Char enemy) {
		if (type == TYPE_ROCKET && (reloadTurns > 0 || volleyActive)) return false;
		return canReachWithProjectile(enemy);
	}

	/**
	 * 纯弹道可达判定：射程内 + 对应弹道视线可达（蹦蹦用 PROJECTILE，其余用 MAGIC_BOLT）。
	 * 2026-11-28 修复：连发逐枚取目标时不能再走 rangedClearShot —— 连发期间 volleyActive=true
	 * 会把所有目标判成不可达，结果蹦蹦一枚火箭都射不出来、还白吃 2 回合换弹。
	 */
	private boolean canReachWithProjectile(Char enemy) {
		if (!isRangedType() || enemy == null || !enemy.isAlive()) return false;
		if (Dungeon.level.distance(pos, enemy.pos) > PET_RANGE) return false;
		int flag = type == TYPE_ROCKET ? Ballistica.PROJECTILE : Ballistica.MAGIC_BOLT;
		return new Ballistica(pos, enemy.pos, flag).collisionPos == enemy.pos;
	}

	/** 蕴魔机器人：所有魔法球飞向敌人（原版口径： PURPLE_CONE 弹道，每球独立命中）。 */
	private void fireOrbs(Char target) {
		int shots = Math.max(1, orbCount);
		if (sprite != null && sprite.parent != null && target.sprite != null) {
			for (int i = 0; i < shots; i++) {
				MagicMissile missile = (MagicMissile) sprite.parent.recycle(MagicMissile.class);
				PointF from = sprite.center();
				from.x += (i % 2 == 0 ? -6 : 6);
				from.y -= 6;
				missile.reset(MagicMissile.PURPLE_CONE, from, target.sprite.destinationCenter(), null);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
		for (int i = 0; i < shots; i++) {
			if (!target.isAlive()) break;
			if (hit(this, target, true)) {
				target.damage(damageRoll(), new DeathCaveMagicBot.MagicBolt());
				if (target.sprite != null) target.sprite.flash();
			} else if (target.sprite != null) {
				target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
			}
		}
		orbCount = 0;
		syncOrbs();
		spend(attackDelay());
	}

	/** 反魔巨石机器人：紫色反魔球远程轰击（复用 DeathCaveMagicOrbFx 弹道）。 */
	private void firePurpleOrb(Char target) {
		if (sprite != null) sprite.attack(target.pos);
		try {
			if (sprite != null && sprite.parent != null && target.sprite != null) {
				sprite.parent.add(new DeathCaveMagicOrbFx(
						sprite.center(), target.sprite.destinationCenter()));
			}
		} catch (Throwable ignored) {
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
		if (hit(this, target, true)) {
			target.damage(damageRoll(), new DeathCaveMagicBot.MagicBolt());
			if (target.sprite != null) target.sprite.flash();
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
		spend(attackDelay());
	}

	/** DZ-101：毒雾射线（绿色光束 + 物理伤害，50% 附毒，原版口径简化）。 */
	private void firePoisonRay(Char target) {
		if (sprite != null) sprite.attack(target.pos);
		try {
			if (sprite != null && sprite.parent != null && target.sprite != null) {
				Beam.LightRay ray = new Beam.LightRay(sprite.center(), target.sprite.destinationCenter());
				ray.hardlight(0x66E07A);
				sprite.parent.add(ray);
			}
		} catch (Throwable ignored) {
		}
		Sample.INSTANCE.play(Assets.Sounds.RAY);
		if (hit(this, target, true)) {
			target.damage(damageRoll(), this);
			if (target.isAlive() && Random.Int(2) == 0) {
				Buff.affect(target, Poison.class).set(5f);
			}
			if (target.sprite != null) target.sprite.flash();
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
		spend(attackDelay());
	}

	// ---- 蹦蹦连发（真实时间逐枚发射，参照 DeathCaveRocketVolleyFx 修复口径） ----

	/** 开始一轮连发：由真实时间特效逐枚调度，避免同一帧全部射出。 */
	private void beginVolley() {
		if (volleyActive) return;
		volleyActive = true;
		if (sprite != null && sprite.parent != null) {
			sprite.parent.add(new VolleyFx(this, ROCKETS));
		} else {
			for (int i = 0; i < ROCKETS; i++) {
				if (!fireVolleyShot()) break;
			}
			onVolleyFinished();
		}
	}

	/** 特效按真实时间调用：把单枚发射排进 Actor 线程，伤害结算仍在引擎线程执行。 */
	public void enqueueVolleyShot() {
		Actor.add(new Actor() {
			@Override
			protected boolean act() {
				Actor.remove(this);
				if (!fireVolleyShot()) {
					onVolleyFinished();
				}
				return true;
			}
		});
	}

	public boolean isVolleyActive() {
		return volleyActive;
	}

	public void onVolleyFinished() {
		if (!volleyActive) return;
		volleyActive = false;
		reloadTurns = RELOAD_TURNS;
	}

	/** 发射一枚火箭弹：随机选取可打击目标，独立命中/伤害，附带弹道视觉。 */
	public boolean fireVolleyShot() {
		if (!isAlive() || Dungeon.level == null || sprite == null || sprite.parent == null) {
			return false;
		}
		Char target = pickVolleyTarget();
		if (target == null) {
			return false;
		}
		//发射瞬间枪口火焰（原版口径）
		new Flare(6, 18).color(0xFFB040, true).show(sprite, 1.5f);
		try {
			if (target.sprite != null) {
				sprite.parent.add(new DeathCaveRocketFx(sprite.center(), target.sprite.destinationCenter()));
			}
		} catch (Throwable ignored) {
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
		if (hit(this, target, true)) {
			target.damage(damageRoll(), this);
			if (target.sprite != null) target.sprite.flash();
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
		return true;
	}

	/** 连发目标：射程内、弹道可达的所有敌方单位随机一个。 */
	private Char pickVolleyTarget() {
		ArrayList<Char> candidates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m == null || !m.isAlive() || m.alignment != Alignment.ENEMY) continue;
			if (!canReachWithProjectile(m)) continue;
			candidates.add(m);
		}
		return candidates.isEmpty() ? null : Random.element(candidates);
	}

	/** 连发演出：挂世界层用真实时间逐枚调用发射（复用 2026-11-15 修复口径）。 */
	public static class VolleyFx extends Group {
		private static final float SHOT_INTERVAL = 0.15f;
		private final MechPet pet;
		private int shotsLeft;
		private float countdown = 0f;

		VolleyFx(MechPet pet, int shots) {
			this.pet = pet;
			this.shotsLeft = shots;
		}

		@Override
		public void update() {
			super.update();
			if (pet == null || !pet.isAlive() || pet.sprite == null || pet.sprite.parent == null
					|| !pet.isVolleyActive()) {
				if (pet != null) pet.onVolleyFinished();
				killAndErase();
				return;
			}
			countdown -= Game.elapsed;
			if (shotsLeft > 0 && countdown <= 0f) {
				pet.enqueueVolleyShot();
				shotsLeft--;
				countdown += SHOT_INTERVAL;
			}
			if (shotsLeft <= 0) {
				pet.onVolleyFinished();
				killAndErase();
			}
		}
	}

	/** 蕴魔悬浮球贴图同步（复用 DeathCaveMagicBotSprite 的挂球绘制）。 */
	private void syncOrbs() {
		if (sprite instanceof DeathCaveMagicBotSprite) {
			((DeathCaveMagicBotSprite) sprite).setOrbCount(orbCount);
		}
	}

	/** 维修 +3：脱战（5 格内无敌人）每 2 回合恢复 1 点生命。 */
	private void maybeRegen() {
		// ponytail: 脱战按 5 格内无敌人判定，需要更精确仇恨判定时再改
		if (MechPilotFuncs.repairLevel() < 3) return;
		if (enemyNearby()) {
			regenTicks = 0;
		} else if (++regenTicks >= 2) {
			regenTicks = 0;
			if (HP < HT) HP++;
		}
	}

	private boolean enemyNearby() {
		if (Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs) {
			if (m.alignment == Alignment.ENEMY && m.isAlive()
					&& Dungeon.level.distance(pos, m.pos) <= 5) {
				return true;
			}
		}
		return false;
	}

	/** 当前格被敌人技能标记时，尝试移动到相邻的安全空格。 */
	private boolean dodgeTargeted() {
		if (Dungeon.level == null) return false;
		TargetedCell here = TargetedCell.cells.get(pos);
		if (here == null || here.time < Actor.now()) return false;

		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell]
					|| !Dungeon.level.passable[cell] || Actor.findChar(cell) != null) {
				continue;
			}
			TargetedCell there = TargetedCell.cells.get(cell);
			if (there != null && there.time >= Actor.now()) continue;

			int oldPos = pos;
			pos = cell;
			Dungeon.level.occupyCell(this);
			spend(1 / speed());
			//后台验收场景没有 Sprite，跳过动画但位移已生效
			return sprite == null || moveSprite(oldPos, pos);
		}
		return false;
	}

	/** 扔升级卷轴触发进化：5 回合不可选取后完成。 */
	public boolean startEvolve() {
		if (!isAlive()) return false;
		if (evolveTalent() < 1) {
			GLog.w("需要「超级进化」天赋才能让机器人进化");
			return false;
		}
		if (buff(MechEvolving.class) != null) {
			GLog.i(name() + " 已经在进化中");
			return false;
		}
		Buff.affect(this, MechEvolving.class, 5f);
		Buff.affect(this, Invisibility.class, 5f);
		GLog.p(name() + " 开始进化，5 回合内不可选取");
		return true;
	}

	public void finishEvolve() {
		evolveLevel++;
		HT = HTValue();
		HP = HT;
		GLog.p(name() + " 进化完成");
	}

	@Override
	public void die(Object cause) {
		int diedPos = pos;
		super.die(cause);

		if (cause == Chasm.class || Dungeon.level == null) return;

		//机体强化 +3：延迟 1 回合爆炸（自身 30% 最大生命，1 格物理）
		if (armorLevel() >= 3) {
			Actor.addDelayed(new MechExplosion(diedPos, Math.max(1, Math.round(HT * 0.3f)), this), 1f);
		}
		//超级进化 +2：原地留下残骸，可用 3 个维修套件复活
		if (evolveTalent() >= 2) {
			MechWreck wreck = new MechWreck();
			wreck.init(type, evolveLevel);
			wreck.pos = diedPos;
			GameScene.add(wreck);
			Dungeon.level.occupyCell(wreck);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TYPE, type);
		bundle.put(EVOLVE, evolveLevel);
		bundle.put(ORBS, orbCount);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		type = bundle.getInt(TYPE);
		evolveLevel = bundle.getInt(EVOLVE);
		spriteClass = SPRITES[type];
		//蕴魔魔法球随档；连发/换弹为临时状态，读档复位
		orbCount = bundle.contains(ORBS) ? Math.min(ORB_CAP, bundle.getInt(ORBS)) : ORB_CAP;
		volleyActive = false;
		reloadTurns = 0;
		if (isRangedType()) {
			viewDistance = PET_RANGE + 1;
		}
		syncOrbs();
	}

	// ==================== 进化标记 ====================

	public static class MechEvolving extends FlavourBuff {
		{
			type = buffType.NEUTRAL;
		}

		@Override
		public int icon() {
			return BuffIndicator.UPGRADE;
		}

		@Override
		public void detach() {
			if (target instanceof MechPet && ((MechPet) target).isAlive()) {
				((MechPet) target).finishEvolve();
			}
			super.detach();
		}
	}

	// ==================== 死亡爆炸 ====================

	/** 机体强化 +3：1 回合后以自身 30% 最大生命轰炸 1 格内敌人。 */
	public static class MechExplosion extends Actor {
		private int cell = -1;
		private int damage = 0;
		private Char source;

		public MechExplosion() {
		}

		public MechExplosion(int cell, int damage, Char source) {
			this.cell = cell;
			this.damage = damage;
			this.source = source;
		}

		@Override
		protected boolean act() {
			if (damage > 0 && Dungeon.level != null && cell >= 0) {
				for (int c = 0; c < Dungeon.level.length(); c++) {
					if (Dungeon.level.distance(cell, c) > 1) continue;
					Char ch = Actor.findChar(c);
					if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
					ch.damage(damage, source != null ? source : Dungeon.hero);
				}
			}
			Actor.remove(this);
			return true;
		}
	}
}

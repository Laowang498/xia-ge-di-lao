/*
 * 虾哥地牢 · 音叉系武器（2026-11-01）
 *
 * 单类三形态，用【升级套件】逐级进阶（就地改 form，保留等级/附魔/刻印/打磨/诅咒）：
 *   1 音叉            4阶  1~3   每级最大+1   STR14
 *   2 高能音叉        4阶  1~4   每级最大+1   STR14  战斗中每5次攻击+1音波半径（上限+3）
 *   3 毁灭共振音叉    5阶  1~5   每级最大+2   STR14  继承高能效果 + 自带+2近战攻击距离（可打3格） + [毁灭音波]次级音波
 *
 * 音波：每次攻击由自身发出，半径 = 有效攻击距离（基础1，毁灭自带+2）+ 战斗叠层；
 *       脱战后每 5 回合衰减 1 层半径，战斗计数立即清零；
 *       对范围内所有敌对单位各掷一次武器伤害；攻击特效按 20% 结算（附魔同样按20%）；
 *       攻击距离正常生效，音波半径与近战有效攻击距离同步（毁灭自带+2，可打3格）。
 * 质变：每 3 次普攻后的下一击为红色音浪：眩晕1回合 + 虚弱2回合 + 击退1格 +
 *       目标当前生命 5% 额外魔法伤害（BOSS 2%）。
 * 必中：该武器普攻视为无限精准（无限闪避仍优先）。
 * 音量：每 20% 游戏音量（音量设置 2 点）使最低/最高伤害 +1，取音效/音乐较大值。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.TuningForkWave;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TuningFork extends NoAbilityWeapon {

	public static final int MAX_FORM = 3;

	/** 各形态基础值（等级 0、音量 0） */
	public static final int BASE_MIN = 1;
	public static final int BASE_MAX_1 = 3;
	public static final int BASE_MAX_2 = 4;
	public static final int BASE_MAX_3 = 5;

	public static final int BASE_STR = 14;

	/** 战斗中每 5 次攻击 +1 音波半径 */
	public static final int ATTACKS_PER_RANGE = 5;
	/** 高能音叉最多叠 3 层（基础1 + 3 = 最高4格） */
	public static final int MAX_RANGE_STACKS = 3;
	/** 高能音叉音波半径上限（格） */
	public static final int MAX_WAVE_RADIUS_HIGH = 4;
	/** 毁灭共振音叉音波半径上限（格）：基础3 + 最多2层 = 5格 */
	public static final int MAX_WAVE_RADIUS_DESTROY = 5;

	/** 每 3 次攻击后的下一击为红色音浪 */
	public static final int ATTACKS_PER_RED = 3;

	/** 音波攻击特效系数（附魔同样按此系数缩放） */
	public static final float SONIC_PROC_SCALE = 0.2f;
	/** 毁灭音波：次级音波伤害比例 / 攻击特效系数 */
	public static final float SECONDARY_RATIO = 0.25f;
	public static final float SECONDARY_PROC_SCALE = 0.15f;

	/** 普攻命中眩晕概率与时长 */
	public static final float STUN_CHANCE = 0.05f;
	public static final float STUN_TURNS = 1f;

	/** 红浪：虚弱回合、目标当前生命百分比（BOSS 用 2%） */
	public static final float RED_WEAKNESS_TURNS = 2f;
	public static final float RED_HP_PCT = 0.05f;
	public static final float RED_BOSS_HP_PCT = 0.02f;

	public int form = 1;

	/** 战斗内累积的音波半径加成（0~MAX_RANGE_STACKS） */
	public int rangeStacks = 0;
	private int attackCounter = 0;
	private int redCounter = 0;
	private boolean redReady = false;

	/** 本次普攻是否为红浪（瞬态） */
	private transient boolean redThisAttack = false;
	/** 本次普攻的红浪是否已消耗（瞬态，保证一次攻击只红一次） */
	private transient boolean redConsumed = true;

	{
		image = ItemSpriteSheet.TUNING_FORK;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1f;

		tier = 4;
		ACC = 1f;   //实际必中由 Char.hitRoll 的强制精准处理
	}

	//--------------------------------------------------------------
	// 形态同步 / 数值
	//--------------------------------------------------------------

	public void syncForm() {
		if (form < 1) form = 1;
		if (form > MAX_FORM) form = MAX_FORM;
		switch (form) {
			case 1: default:
				tier = 4;
				image = ItemSpriteSheet.TUNING_FORK;
				break;
			case 2:
				tier = 4;
				image = ItemSpriteSheet.HIGH_ENERGY_TUNING_FORK;
				break;
			case 3:
				tier = 5;
				image = ItemSpriteSheet.DESTRUCTION_TUNING_FORK;
				break;
		}
	}

	/** 游戏音量：取音效/音乐音量的较大值（0~10）。 */
	public static int volume() {
		return Math.max(0, Math.min(10, Math.max(SPDSettings.SFXVol(), SPDSettings.musicVol())));
	}

	/** 每 20% 游戏音量（2 点音量）使最低/最高伤害 +1。 */
	public static int volumeBonus() {
		return volume() / 2;
	}

	@Override
	public int min(int lvl) {
		return BASE_MIN + volumeBonus();
	}

	@Override
	public int max(int lvl) {
		int lvl0 = Math.max(0, lvl);
		int bonus = volumeBonus();
		switch (form) {
			case 2: return BASE_MAX_2 + lvl0 + bonus;
			case 3: return BASE_MAX_3 + 2 * lvl0 + bonus;
			case 1: default: return BASE_MAX_1 + lvl0 + bonus;
		}
	}

	/** 14；首次升级 -1，此后每 2 次升级再 -1（至少 10） */
	@Override
	public int STRReq(int lvl) {
		int lvl0 = Math.max(0, lvl);
		int req = BASE_STR - (lvl0 >= 1 ? 1 : 0) - lvl0 / 2;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	/** 当前近战可攻击距离（不含音波叠层）：基础1 + 各种攻击距离加成。 */
	public int meleeReach(Char owner) {
		if (owner != null) {
			return Math.max(1, effectiveReach(owner, 0));
		}
		return form >= 3 ? 3 : 1;
	}

	/** 当前形态的音波半径上限（格）。 */
	public int maxWaveRadius() {
		if (form >= 3) return MAX_WAVE_RADIUS_DESTROY;
		if (form == 2) return MAX_WAVE_RADIUS_HIGH;
		return Integer.MAX_VALUE; //音叉本体不设总上限（外部攻击距离照常生效）
	}

	/** 当前形态最多可叠几层（按“总半径上限 - 当前近战距离”计算）。 */
	public int maxRangeStacks(Char owner) {
		if (form < 2) return 0;
		int base = meleeReach(owner);
		return Math.max(0, maxWaveRadius() - base);
	}

	/** 当前音波半径：近战有效攻击距离 + 战斗叠层，并受形态总半径上限约束。 */
	public int waveRadius(Char owner) {
		int radius = meleeReach(owner);
		if (form >= 2) {
			radius += Math.min(maxRangeStacks(owner), rangeStacks);
			radius = Math.min(radius, maxWaveRadius());
		}
		return radius;
	}

	/** 毁灭共振音叉自带 +2 近战攻击距离：form3 可攻击 3 格内敌人。 */
	@Override
	public int reachFactor(Char owner) {
		int reach = super.reachFactor(owner);
		if (form >= 3) {
			reach += 2;
		}
		return reach;
	}

	//--------------------------------------------------------------
	// 名称 / 描述
	//--------------------------------------------------------------

	@Override
	public String name() {
		String base = Messages.get(this, "name_" + form);
		if (enchantment != null && (cursedKnown || !enchantment.curse())) {
			return enchantment.name(base);
		}
		return base;
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc_" + form);
	}

	@Override
	public String statsInfo() {
		int radius = waveRadius(Dungeon.hero);
		String info = Messages.get(this, "stats_desc", radius, volumeBonus());
		if (form >= 3) {
			info += "\n" + Messages.get(this, "reach_desc", meleeReach(Dungeon.hero));
		}
		if (form >= 2) {
			info += "\n" + Messages.get(this, "high_desc",
					ATTACKS_PER_RANGE, rangeStacks, maxWaveRadius());
		}
		if (form >= 3) {
			info += "\n" + Messages.get(this, "destroy_desc");
		}
		return info;
	}

	@Override
	public int value() {
		return Pricing.unified(this, tier, 1.6f);
	}

	//--------------------------------------------------------------
	// 普攻计数 / 红浪准备（由 Hero.attack 调用，仅正常近战）
	//--------------------------------------------------------------

	public static TuningFork equippedTuningFork(Hero hero) {
		if (hero == null || hero.belongings == null) return null;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof TuningFork ? (TuningFork) wep : null;
	}

	/** 主手/副手任意槽位是否装备音叉（战斗叠层追踪用，不受武技临时武器影响）。 */
	public static TuningFork equippedAnySlot(Hero hero) {
		if (hero == null || hero.belongings == null) return null;
		if (hero.belongings.weapon() instanceof TuningFork) {
			return (TuningFork) hero.belongings.weapon();
		}
		if (hero.belongings.secondWep() instanceof TuningFork) {
			return (TuningFork) hero.belongings.secondWep();
		}
		return null;
	}

	/** 普攻开始：决定本次是否红浪，但只有真正触发音波时才消耗红浪。 */
	public void beginNormalAttack() {
		redThisAttack = form >= 2 && redReady;
		redConsumed = false;
	}

	/** 普攻结束：累计“5 次 +1 范围”与“3 次准备红浪”，多段攻击特效不会多次调用。 */
	public void endNormalAttack() {
		if (form < 2) return;

		attackCounter++;
		if (attackCounter >= ATTACKS_PER_RANGE) {
			attackCounter = 0;
			if (rangeStacks < maxRangeStacks(Dungeon.hero)) {
				rangeStacks++;
			}
		}

		redCounter++;
		if (redCounter >= ATTACKS_PER_RED) {
			redCounter = 0;
			redReady = true;
		}

		updateQuickslot();
		if (Dungeon.hero != null) {
			Buff.affect(Dungeon.hero, TuningForkFocus.class);
		}
	}

	/**
	 * 脱战：立即清空战斗计数（5次叠层进度 / 红浪准备），保留已获得的音波半径层数。
	 * 半径层数由 TuningForkFocus 在脱战后每 5 回合衰减 1 层。
	 */
	public void clearCombatCounters() {
		boolean changed = attackCounter != 0 || redCounter != 0 || redReady;
		attackCounter = 0;
		redCounter = 0;
		redReady = false;
		redThisAttack = false;
		redConsumed = true;
		if (changed) updateQuickslot();
	}

	/** 脱战衰减 1 层音波半径。 */
	public void decayRangeStack() {
		if (rangeStacks > 0) {
			rangeStacks--;
			updateQuickslot();
		}
	}

	/** 换武器 / 进阶时清空全部战斗状态（含音波半径层数）。 */
	public void resetCombatState() {
		boolean changed = rangeStacks != 0;
		rangeStacks = 0;
		clearCombatCounters();
		if (changed) updateQuickslot();
	}

	/** 进阶：升一阶并保留等级/附魔/刻印/打磨/诅咒。 */
	public void upgradeByKit() {
		if (form >= MAX_FORM) return;
		form++;
		syncForm();
		resetCombatState();
		updateQuickslot();
	}

	@Override
	public boolean doUnequip(Hero owner, boolean collect, boolean single) {
		boolean result = super.doUnequip(owner, collect, single);
		if (result) {
			resetCombatState();
		}
		return result;
	}

	//--------------------------------------------------------------
	// 音波结算
	//--------------------------------------------------------------

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);

		if (attacker == null || defender == null) {
			return damage;
		}

		//本次攻击是否为红浪：一次普攻只在第一段 proc 触发红色
		boolean red = form >= 2 && redThisAttack && !redConsumed;
		if (red) {
			redConsumed = true;
			redReady = false;
		}

		emitWave(attacker, red);

		//普攻主目标：5% 概率眩晕 1 回合
		if (defender.isAlive() && Random.Float() < STUN_CHANCE) {
			Buff.affect(defender, Vertigo.class, STUN_TURNS);
		}

		return damage;
	}

	private void emitWave(Char attacker, boolean red) {
		if (Dungeon.level == null) return;

		int radius = waveRadius(attacker);
		TuningForkWave.show(attacker.pos, radius, red);
		if (red) {
			Sample.INSTANCE.play(Assets.Sounds.BLAST, 0.7f, 1.05f);
		}

		ArrayList<Char> waveHits = new ArrayList<>();

		for (Char ch : Actor.chars()) {
			if (ch == null || ch == attacker || !ch.isAlive()) continue;
			if (ch.alignment == attacker.alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;
			if (Dungeon.level.distance(attacker.pos, ch.pos) > radius) continue;

			int waveDmg = damageRoll(attacker);
			waveDmg = applyProcScale(attacker, ch, waveDmg, SONIC_PROC_SCALE);

			if (waveDmg > 0 && ch.isAlive()) {
				ch.damage(waveDmg, attacker);
				waveHits.add(ch);
			}

			if (red) {
				applyRedWave(attacker, ch);
			}
		}

		//毁灭共振音叉：主音波每命中一个敌人，以该敌人为中心再释放一次 1 格次级音波
		if (form >= 3) {
			for (Char ch : waveHits) {
				if (ch != null && ch.isAlive()) {
					emitSecondaryWave(attacker, ch);
				}
			}
		}
	}

	private void emitSecondaryWave(Char attacker, Char center) {
		if (Dungeon.level == null || center == null || !center.isAlive()) return;

		TuningForkWave.show(center.pos, 1, false);

		for (Char ch : Actor.chars()) {
			if (ch == null || ch == attacker || !ch.isAlive()) continue;
			if (ch.alignment == attacker.alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;
			if (Dungeon.level.distance(center.pos, ch.pos) > 1) continue;

			int dmg = Math.max(1, Math.round(damageRoll(attacker) * SECONDARY_RATIO));
			dmg = applyProcScale(attacker, ch, dmg, SECONDARY_PROC_SCALE);

			if (dmg > 0 && ch.isAlive()) {
				ch.damage(dmg, attacker);
			}
		}
	}

	/** 以指定攻击特效系数结算一次武器 proc（附魔/词条/命中特效统一缩放），并还原原系数。 */
	private int applyProcScale(Char attacker, Char target, int damage, float scale) {
		float oldScale = attacker.attackProcScale;
		try {
			attacker.attackProcScale = scale;
			return super.proc(attacker, target, damage);
		} finally {
			attacker.attackProcScale = oldScale;
		}
	}

	private void applyRedWave(Char attacker, Char target) {
		if (target == null || !target.isAlive()) return;

		Buff.affect(target, Vertigo.class, STUN_TURNS);
		Buff.affect(target, Weakness.class, RED_WEAKNESS_TURNS);

		//击退：trajectory 必须以「目标自身格」为起点，否则相邻目标会被推向攻击者并重叠
		if (!Char.hasProp(target, Char.Property.IMMOVABLE) && !target.rooted) {
			Ballistica away = new Ballistica(attacker.pos, target.pos, Ballistica.MAGIC_BOLT);
			int dest = target.pos;
			if (away.path.size() > away.dist + 1) {
				dest = away.path.get(away.dist + 1);
			}
			if (dest != target.pos && target.isAlive()) {
				WandOfBlastWave.throwChar(target,
						new Ballistica(target.pos, dest, Ballistica.MAGIC_BOLT),
						1, false, false, this);
			}
		}

		if (!target.isAlive()) return;

		float pct = Char.hasProp(target, Char.Property.BOSS) ? RED_BOSS_HP_PCT : RED_HP_PCT;
		int magic = Math.max(1, Math.round(target.HP * pct));
		target.damage(magic, new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EchoBat.SonicMagic());
	}

	//--------------------------------------------------------------
	// 战斗状态追踪：战斗中保持；脱战后每 5 回合衰减 1 层音波半径
	//--------------------------------------------------------------

	public static class TuningForkFocus extends Buff {

		/** 脱战后多少回合衰减 1 层 */
		public static final int DECAY_TURNS = 5;

		private int outOfCombatTurns = 0;
		private boolean countersCleared = false;

		{
			type = buffType.POSITIVE;
			//跨复活/宝库保留，保证脱战后仍能继续衰减，不会把残留层数卡死
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			TuningFork fork = equippedAnySlot(hero);

			if (fork == null) {
				detach();
				return true;
			}

			if (StoneDirectionFuncs.inCombat(hero)) {
				//战斗中：重置脱战计时；战斗计数继续累计
				outOfCombatTurns = 0;
				countersCleared = false;
				spend(TICK);
				return true;
			}

			//脱战：先清空战斗计数（不影响已获得的半径层数）
			if (!countersCleared) {
				fork.clearCombatCounters();
				countersCleared = true;
			}

			outOfCombatTurns++;
			if (outOfCombatTurns >= DECAY_TURNS) {
				outOfCombatTurns = 0;
				fork.decayRangeStack();
			}

			if (fork.rangeStacks <= 0) {
				detach();
				return true;
			}

			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public void fx(boolean on) {
			//无持续特效
		}

		private static final String OUT_TURNS = "out_turns";
		private static final String CLEARED = "cleared";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(OUT_TURNS, outOfCombatTurns);
			bundle.put(CLEARED, countersCleared);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			outOfCombatTurns = bundle.contains(OUT_TURNS) ? bundle.getInt(OUT_TURNS) : 0;
			countersCleared = bundle.contains(CLEARED) && bundle.getBoolean(CLEARED);
		}
	}

	//--------------------------------------------------------------
	// 序列化
	//--------------------------------------------------------------

	private static final String FORM          = "form";
	private static final String RANGE_STACKS  = "range_stacks";
	private static final String ATTACK_COUNT  = "attack_count";
	private static final String RED_COUNT     = "red_count";
	private static final String RED_READY     = "red_ready";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FORM, form);
		bundle.put(RANGE_STACKS, rangeStacks);
		bundle.put(ATTACK_COUNT, attackCounter);
		bundle.put(RED_COUNT, redCounter);
		bundle.put(RED_READY, redReady);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		form = bundle.contains(FORM) ? bundle.getInt(FORM) : 1;
		syncForm();
		rangeStacks = Math.max(0, Math.min(maxRangeStacks(null),
				bundle.contains(RANGE_STACKS) ? bundle.getInt(RANGE_STACKS) : 0));
		attackCounter = Math.max(0, bundle.contains(ATTACK_COUNT) ? bundle.getInt(ATTACK_COUNT) : 0);
		redCounter = Math.max(0, bundle.contains(RED_COUNT) ? bundle.getInt(RED_COUNT) : 0);
		redReady = bundle.contains(RED_READY) && bundle.getBoolean(RED_READY);
		redThisAttack = false;
		redConsumed = true;
	}
}

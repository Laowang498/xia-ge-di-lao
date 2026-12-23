/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 双华月刃：5 阶近战武器，需先在营地商人处花费 1200 金币解锁，
 * 之后用升级套件把「双月刃」升级得到（保留双月刃全部机制）。
 *   - 基础伤害 5~17、力量需求 13；略快（+10% 攻速）。
 *   - 百分比充能 0~100：每回合 +1%，每 2 次攻击命中 +1%（受充能速度属性增幅）。
 *   - 保留双月刃机制（命中追加第二刃 / 未命中转防守格挡）。
 *   - [双华斩击]（满充能）：选取 6 格内 1 个敌人攻击两次并标记，随后自身后退 2 格结束回合；
 *     下回合冲刺到目标地块并越过 2 格，除目标外路径上的敌人被击退 1 格并受到击退伤害；
 *     目标额外受到「20 + 已损生命值 20%」物理伤害，并附带 3 秒蓝色光带斩击特效。
 *   - 每级：击退伤害 +2~5、技能基础伤害 +5、格挡值 +2。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DualHuaMoonBlade extends DualMoonBlade {

	public static final String AC_HUA_SLASH = "HUA_SLASH";

	/** 双华斩击：最大选取距离 */
	public static final int SLASH_RANGE = 6;
	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;
	/** 组合攻击两次 */
	public static final int DOUBLE_STRIKES = 2;
	/** 越过目标后的额外格数 */
	public static final int OVERSHOOT = 2;

	{
		image = ItemSpriteSheet.DUAL_HUA_MOON_BLADE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.15f;

		tier = 5;

		DLY = 10f / 11f;

		usesTargeting = true;
	}

	//充能（随档持久化）
	public int curCharges = 0;
	public float partialCharge = 0f;
	//每 2 次命中回 1% 充能的计数
	private int hitsSinceCharge = 0;

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//======================================================================
	// 数值
	//======================================================================

	@Override
	public int min(int lvl) {
		return 5 + Math.max(0, lvl - 5);
	}

	@Override
	public int max(int lvl) {
		return 17 + 3 * lvl;
	}

	/** 击退伤害下限：5，每级 +2。 */
	public int knockMin(int lvl) {
		return 5 + 2 * lvl;
	}

	/** 击退伤害上限：12，每级 +5。 */
	public int knockMax(int lvl) {
		return 12 + 5 * lvl;
	}

	/** 技能对目标的基础伤害：20，每级 +5。 */
	public int targetFlat(int lvl) {
		return 20 + 5 * lvl;
	}

	/** 技能对目标的额外伤害：已损生命值的 20%。 */
	public int targetMissingPct(Char enemy) {
		if (enemy == null) {
			return 0;
		}
		int missing = Math.max(0, enemy.HT - enemy.HP);
		return Math.round(missing * 0.2f);
	}

	//======================================================================
	// 动作 / 按钮
	//======================================================================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_HUA_SLASH);
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_HUA_SLASH;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_HUA_SLASH)) {
			curUser = hero;
			curItem = this;
			GameScene.selectCell(slasher);
		}
	}

	protected CellSelector.Listener slasher = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof DualHuaMoonBlade) {
				((DualHuaMoonBlade) curItem).castHuaSlash(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(DualHuaMoonBlade.class, "prompt");
		}
	};

	//======================================================================
	// 充能
	//======================================================================

	public boolean fullyCharged() {
		return curCharges >= MAX_CHARGE;
	}

	@Override
	public String status() {
		if (isEquipped(Dungeon.hero)) {
			return curCharges + "%";
		}
		return super.status();
	}

	/** 装备时挂上每回合充能追踪器。 */
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, HuaCharge.class);
		}
	}

	/** 每回合 +1%（受充能速度属性增幅）。 */
	public void tickTurnCharge() {
		gainCharge(1f, true);
	}

	@Override
	protected void onHit() {
		hitsSinceCharge++;
		if (hitsSinceCharge >= 2) {
			hitsSinceCharge = 0;
			gainCharge(1f, true);
		}
	}

	/** 增加充能：base 为百分比，chargeSpeed=true 时受「充能速度」属性与充能 BUFF 增幅。 */
	public void gainCharge(float base, boolean chargeSpeed) {
		if (curCharges >= MAX_CHARGE) {
			return;
		}
		float gain = base;
		if (chargeSpeed) {
			gain *= AffixStats.chargeMultiplier();
			if (Dungeon.hero != null
					&& (Dungeon.hero.buff(Recharging.class) != null
						|| Dungeon.hero.buff(ArtifactRecharge.class) != null)) {
				gain *= 1.25f;
			}
		}
		partialCharge += gain;
		while (partialCharge >= 1f && curCharges < MAX_CHARGE) {
			curCharges++;
			partialCharge--;
		}
		if (curCharges >= MAX_CHARGE) {
			curCharges = MAX_CHARGE;
			partialCharge = 0f;
		}
		updateQuickslot();
	}

	/** 当前英雄近战是否使用双华月刃。 */
	public static DualHuaMoonBlade equippedHuaMoonBlade(Hero hero) {
		if (hero == null || hero.belongings == null) {
			return null;
		}
		if (hero.belongings.attackingWeapon() instanceof DualHuaMoonBlade) {
			return (DualHuaMoonBlade) hero.belongings.attackingWeapon();
		}
		return null;
	}

	//======================================================================
	// 双华斩击（两段式）
	//======================================================================

	/** 第一段：攻击目标两次 + 标记 + 自身后退 2 格，结束回合。 */
	public void castHuaSlash(final Hero hero, final int target) {

		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			return;
		}
		if (curCharges < MAX_CHARGE) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}
		if (target == hero.pos || Dungeon.level.distance(hero.pos, target) > SLASH_RANGE) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}

		Char enemy = Actor.findChar(target);
		if (enemy == null || enemy == hero || !enemy.isAlive()) {
			GLog.w(Messages.get(this, "no_target"));
			return;
		}

		beforeAbilityUsed(hero, enemy);

		//消耗全部充能
		curCharges = 0;
		partialCharge = 0f;
		updateQuickslot();

		//冲刺方向（英雄 → 目标）
		final int dirOffset = directionOffset(hero.pos, target);

		//攻击两次并标记
		for (int i = 0; i < DOUBLE_STRIKES; i++) {
			if (!enemy.isAlive()) {
				break;
			}
			int dmg = Random.NormalIntRange(min(), max());
			enemy.damageFromPhysicalAttack(dmg, this);
			Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, Random.Float(0.95f, 1.15f));
			if (enemy.sprite != null) {
				enemy.sprite.flash();
			}
		}

		//自身后退 2 格（后方被阻挡则原地蓄力）
		retreat(hero, dirOffset);

		//标记：下回合开始时冲刺
		HuaDash dash = Buff.affect(hero, HuaDash.class, 1f);
		dash.targetPos = target;
		dash.dirOffset = dirOffset;

		afterAbilityUsed(hero);
		hero.spendAndNext(Actor.TICK);
	}

	/** 若后退格可通行则后退 2 格；被阻挡则原地不动。 */
	private void retreat(Hero hero, int dirOffset) {
		if (dirOffset == 0) {
			return;
		}
		int from = hero.pos;
		int cur = hero.pos;
		for (int i = 0; i < OVERSHOOT; i++) {
			int next = cur - dirOffset;
			if (!freeCell(hero, next)) {
				break;
			}
			cur = next;
		}
		if (cur != from) {
			moveHero(hero, from, cur);
		}
	}

	/**
	 * 第二段：从当前位置冲刺，穿过后标记地块并越过 2 格；
	 * 路径上（除目标外）的敌人被击退 1 格并受击退伤害；目标受「基础 + 已损生命 20%」伤害。
	 */
	public void executeDash(final Hero hero, HuaDash state) {
		if (state.targetPos < 0) {
			return;
		}

		int dirOffset = state.dirOffset;
		Ballistica ball = new Ballistica(hero.pos, state.targetPos, Ballistica.STOP_TARGET);
		ArrayList<Integer> path = ball.path;

		//路径终点（可越过的最终落点）
		int landing = state.targetPos;
		for (int i = 0; i < OVERSHOOT; i++) {
			int next = landing + dirOffset;
			if (!freeCell(hero, next)) {
				break;
			}
			landing = next;
		}

		Char target = Actor.findChar(state.targetPos);

		//路径上的敌人（不含目标）击退 1 格 + 击退伤害
		ArrayList<Char> hit = new ArrayList<>();
		for (int i = 1; i < path.size(); i++) {
			Char ch = Actor.findChar(path.get(i));
			if (ch == null || ch == hero || ch == target || !ch.isAlive() || hit.contains(ch)) {
				continue;
			}
			hit.add(ch);
			int dmg = Random.NormalIntRange(knockMin(level()), knockMax(level()));
			ch.damageFromPhysicalAttack(dmg, this);
			knockBack(ch, dirOffset);
		}

		//冲刺落点（先给目标结算伤害）
		if (target != null && target != hero && target.isAlive()) {
			int total = targetFlat(level()) + targetMissingPct(target);
			if (total > 0) {
				target.damageFromPhysicalAttack(total, this);
			}
			//3 秒蓝色光带斩击特效（0.5 秒一跳，共 6 跳）
			HuaSlashVfx vfx = Buff.affect(target, HuaSlashVfx.class);
			vfx.start(Math.max(1, total / HuaSlashVfx.TICKS));
		}

		//英雄移动到最终落点
		moveHero(hero, hero.pos, landing);
		Dungeon.observe();
	}

	/** 击退 1 格（沿冲刺方向）；被阻挡则原地。 */
	private void knockBack(Char ch, int dirOffset) {
		if (dirOffset == 0 || ch == null) {
			return;
		}
		int from = ch.pos;
		int next = ch.pos + dirOffset;
		if (!freeCell(ch, next)) {
			return;
		}
		ch.pos = next;
		Dungeon.level.occupyCell(ch);
		if (ch.sprite != null) {
			ch.sprite.jump(from, next, 0, 0.15f, null);
		}
	}

	/** 该格是否可作为落点（不实心、可通行、且无其它单位占据）。 */
	private boolean freeCell(Char mover, int cell) {
		if (cell < 0 || cell >= Dungeon.level.length()) {
			return false;
		}
		if (Dungeon.level.solid[cell]) {
			return false;
		}
		if (!(Dungeon.level.passable[cell] || (Dungeon.level.avoid[cell] && mover.flying))) {
			return false;
		}
		Char occupant = Actor.findChar(cell);
		return occupant == null || occupant == mover;
	}

	/** 移动英雄到目标格（逻辑位置立即更新，精灵跳跃仅作视觉表现）。 */
	private void moveHero(Hero hero, int from, int to) {
		if (from == to) {
			return;
		}
		if (Dungeon.level.map[from] == Terrain.OPEN_DOOR) {
			Door.leave(from);
		}
		hero.pos = to;
		Dungeon.level.occupyCell(hero);
		if (hero.sprite != null) {
			hero.sprite.jump(from, to, 0, 0.15f, null);
		}
		Dungeon.observe();
	}

	/** 从 a 到 b 的主方向偏移（取 8 邻格中朝向最接近的一格）。 */
	private int directionOffset(int a, int b) {
		int diff = b - a;
		int w = Dungeon.level.width();
		int dx = Math.abs(b % w - a % w);
		int dy = Math.abs(b / w - a / w);
		if (dx >= dy && dx > 0) {
			return (b % w > a % w) ? 1 : -1;
		}
		if (dy > 0) {
			return (b / w > a / w) ? w : -w;
		}
		return diff == 0 ? 0 : (diff > 0 ? 1 : -1);
	}

	//======================================================================
	// 文本 / 升级页面
	//======================================================================

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get(this, "ability_desc",
				knockMin(level()), knockMax(level()),
				targetFlat(level()), SLASH_RANGE);
		info += "\n\n" + Messages.get(this, "charge_desc", curCharges, MAX_CHARGE);
		return info;
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Messages.get(this, "upgrade_stat",
				blockMax(level),
				(knockMin(level) + "-" + knockMax(level)),
				targetFlat(level));
	}

	/** 物品描述中的机制行：格挡值 + 充能恢复规则。 */
	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", blockMax());
	}

	//======================================================================
	// 序列化
	//======================================================================

	private static final String CUR_CHARGES    = "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";
	private static final String HITS_SINCE     = "hits_since_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
		bundle.put(HITS_SINCE, hitsSinceCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		curCharges = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CUR_CHARGES)));
		partialCharge = Math.max(0f, bundle.getFloat(PARTIAL_CHARGE));
		hitsSinceCharge = Math.max(0, bundle.getInt(HITS_SINCE));
	}

	//======================================================================
	// 每回合充能追踪器
	//======================================================================

	public static class HuaCharge extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			DualHuaMoonBlade wep = equippedHuaMoonBlade(hero);
			//未装备则自动移除
			if (wep == null) {
				detach();
				return true;
			}
			wep.tickTurnCharge();
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.RECHARGING;
		}
	}

	//======================================================================
	// 冲刺标记（挂在英雄身上，下回合开始时发动）
	//======================================================================

	public static class HuaDash extends FlavourBuff {

		{
			type = buffType.POSITIVE;
			//在英雄行动之前发动（下回合冲刺）
			actPriority = HERO_PRIO + 1;
		}

		public int targetPos = -1;
		public int dirOffset = 0;

		@Override
		public boolean act() {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			DualHuaMoonBlade wep = equippedHuaMoonBlade(hero);
			if (hero == null || wep == null) {
				detach();
				return true;
			}
			wep.executeDash(hero, this);
			detach();
			return true;
		}

		private static final String TARGET_POS = "target_pos";
		private static final String DIR_OFFSET = "dir_offset";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TARGET_POS, targetPos);
			bundle.put(DIR_OFFSET, dirOffset);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			targetPos = bundle.getInt(TARGET_POS);
			dirOffset = bundle.getInt(DIR_OFFSET);
		}
	}

	//======================================================================
	// 蓝色光带斩击特效（3 秒，0.5 秒一跳）
	//======================================================================

	public static class HuaSlashVfx extends Buff {

		public static final int TICKS = 6;
		private static final float TICK_TIME = 0.5f;

		{
			//纯视觉特效：设为中性，避免被「负面状态免疫」词条拦截
			type = buffType.NEUTRAL;
			actPriority = BUFF_PRIO - 2;
		}

		private int ticksLeft = TICKS;
		private int tickDamage = 1;

		public void start(int perTick) {
			ticksLeft = TICKS;
			tickDamage = Math.max(1, perTick);
		}

		@Override
		public boolean act() {
			if (ticksLeft <= 0 || target == null || !target.isAlive()) {
				detach();
				return true;
			}
			ticksLeft--;
			if (target.sprite != null) {
				//蓝色细光带穿过目标闪一下
				target.sprite.flash();
				target.sprite.burst(0x66CCFF, 8);
				target.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(tickDamage));
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 1.25f);
			if (ticksLeft <= 0) {
				detach();
				return true;
			}
			spend(TICK_TIME);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String TICKS_LEFT = "ticks_left";
		private static final String TICK_DMG   = "tick_dmg";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TICKS_LEFT, ticksLeft);
			bundle.put(TICK_DMG, tickDamage);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			ticksLeft = bundle.getInt(TICKS_LEFT);
			tickDamage = bundle.getInt(TICK_DMG);
		}
	}
}
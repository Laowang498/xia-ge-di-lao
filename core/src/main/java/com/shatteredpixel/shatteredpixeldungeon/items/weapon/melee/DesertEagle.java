/*
 * 虾哥地牢 · 沙漠之鹰系特殊远程武器基类（2026-11-02）
 *
 * 设计口径（已由用户批准，见 docs/新增三把沙漠之鹰/CONSENSUS）：
 *  - 继承 MeleeWeapon，攻击接口仍是「点 3 格内单位 → 标准攻击链」，但结算按投掷作用域；
 *  - nonMelee()=true（详情页显示“特殊武器”，不显示额外力量）；
 *  - 百分比充能 0~100，物品格显示 N%；攻击开始时充能 ≥1 则扣 1% 并发射元素弹，
 *    充能 0 时发射普通黄色子弹（仅视觉，无元素效果）；
 *  - “灌装”动作：从背包选已鉴定的指定药水，普通药剂 +50%、魔药 +100%，不消耗回合；
 *  - 元素弹命中效果由子类实现；火焰伤害源走 Burning，魔法伤害源走自定义 FrostMagicDamage。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CritBoomFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.DesertEagleBulletFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.Brew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;

public abstract class DesertEagle extends MeleeWeapon implements SpecialRangedWeapon {

	/** 充能上限（百分比） */
	public static final int MAX_CHARGE = 100;

	/** 灌装动作 */
	public static final String AC_FILL = "FILL";

	/** 子弹类型 */
	public enum ShotElement {
		NORMAL,
		FROST,
		FIRE
	}

	{
		// 3 格射程；攻击接口仍是近战
		RCH = 3;
		levelKnown = true;
	}

	/** 当前充能（0~100，随档持久化） */
	public int charge = 0;

	/** 本次攻击是否充能弹（瞬态，不入档） */
	protected boolean shotCharged = false;
	/** 本次攻击的子弹元素（瞬态，不入档） */
	protected ShotElement shotElement = ShotElement.NORMAL;

	/** 本次攻击内的武器 proc 次数：1 = 首段，>1 = 额外攻击特效 */
	protected int procCount = 0;
	/** 当前正在结算的子弹是否允许再触发额外子弹（额外子弹本身不允许，防递归） */
	protected boolean currentShotAllowsExtra = true;

	/** 待发射的子弹队列：主弹 → 双元素第二弹 → 额外攻击特效子弹；上一颗命中后才发下一颗 */
	protected final ArrayDeque<Shot> shotQueue = new ArrayDeque<>();
	/** 开火批次（每次 onAttackFired 递增；飞行中的旧子弹回调据此作废） */
	protected int shotGen = 0;
	/** 本批次目标（子弹命中回调使用发射时捕获的目标） */
	protected Hero shotHero = null;
	protected Char shotEnemy = null;
	protected int shotDepth = 0;
	protected int shotBranch = 0;

	/** 当前正在 resolveShot 结算中（attackSegment 调用栈内）：拦截多段攻击时排除自身 */
	private boolean resolving = false;

	// ==================== 回合延迟（2026-11-06：一次攻击只算一回合）====================
	//子弹伤害按设计在视觉命中时结算，第二发要等第一发命中后才发射 —— 若 onAttackComplete
	//照常 spend(attackDelay())，英雄回合会在子弹还在飞时就结束，怪物在两发之间行动，
	//玩家看到的就是「开一枪要两回合」。改为：弹幕没打完就先不结算回合（英雄保持 busy、
	//输入锁住），最后一发命中回调里再 spend，怪物只能在整轮齐射之后行动。
	/** 弹幕是否还在飞（有子弹未打完） */
	protected boolean volleyActive = false;
	/** 被延迟结算的英雄 / 该结算的耗时 / 延迟起始时刻 */
	protected Hero deferredHero = null;
	protected float deferredDelay = 0f;
	protected long deferredAt = 0L;
	/** 兜底：命中回调丢失（精灵不可用、场景切换）时超过该真实时长仍未收尾 → Hero.act 里强制结算 */
	protected static final long DEFER_TIMEOUT_MS = 2000L;

	/** 本次元素弹的待结算目标（等基础伤害真正落到 HP 后再施加，盾牌完全格挡则不施加） */
	protected Char pendingElementTarget = null;
	protected int pendingElementHp = 0;
	protected ShotElement pendingElement = ShotElement.NORMAL;
	protected float pendingElementScale = 1f;

	// ==================== 子类契约 ====================

	/** 单发武器的主子弹元素；双元素首段为 FIRE */
	protected abstract ShotElement primaryElement();

	/** 该武器接受哪些药水（冰霜/火焰/双元素各不相同） */
	protected abstract boolean acceptsPotion(Item item);

	/** 命中时元素附伤/触发概率的成长口径（每级 +1 最大、+1% 概率，封顶 12%） */
	protected int elementMin() {
		return 1;
	}

	protected int elementMax() {
		return 2 + level();
	}

	protected float elementChance() {
		return Math.min(0.12f, 0.07f + 0.01f * level());
	}

	// ==================== 特殊武器接口 ====================

	@Override
	public float attackBonusFactor() {
		return 1f;
	}

	@Override
	protected boolean nonMelee() {
		return true;
	}

	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	//盘龙决口径：近战+发射魔弹的混合武器，不属于纯近战（见 MeleeWeapon.isPureMelee）
	@Override
	public boolean isPureMelee() {
		return false;
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}

	/**
	 * 特殊远程武器不吃「双持强化」等近战专属等级共享。
	 * 复制 Item.buffedLvl 的降级/临时等级逻辑，但不走 MeleeWeapon 的双持分支。
	 */
	@Override
	public int buffedLvl() {
		int lvl;
		if (Dungeon.hero != null && Dungeon.hero.buff(Degrade.class) != null
				&& (isEquipped(Dungeon.hero) || Dungeon.hero.belongings.contains(this))) {
			lvl = Degrade.reduceLevel(level());
		} else {
			lvl = level();
		}
		if (tempLevelBonus != 0) lvl += tempLevelBonus;
		if (ascensionLevelBonus != 0) lvl += ascensionLevelBonus;
		return lvl;
	}

	/** 只取面板伤害，不叠加 MeleeWeapon 的额外力量伤害。 */
	@Override
	public int damageRoll(Char owner) {
		return augment.damageFactor(Random.NormalIntRange(min(), max()));
	}

	// ==================== 灌装 ====================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (hero != null && (isEquipped(hero) || hero.belongings.contains(this))) {
			actions.add(AC_FILL);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_FILL.equals(action)) {
			return Messages.get(DesertEagle.class, "ac_fill");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (!AC_FILL.equals(action)) {
			return;
		}
		if (hero == null || Dungeon.hero == null) {
			return;
		}
		if (charge >= MAX_CHARGE) {
			GLog.i(Messages.get(DesertEagle.class, "charge_full"));
			return;
		}
		curUser = hero;
		curItem = this;
		GameScene.show(new WndBag(hero.belongings.backpack, fillSelector));
	}

	/** 普通药剂 +50%，魔药 +100% */
	protected int chargeForPotion(Item item) {
		return Brew.class.isAssignableFrom(HomePotionCompat.baseClass(item)) ? 100 : 50;
	}

	public void addCharge(int amount) {
		if (amount <= 0 || charge >= MAX_CHARGE) {
			return;
		}
		charge = Math.min(MAX_CHARGE, charge + amount);
		updateQuickslot();
	}

	private final WndBag.ItemSelector fillSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(DesertEagle.class, "fill_prompt");
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item != null && item.isIdentified() && acceptsPotion(item);
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || Dungeon.hero == null) {
				return;
			}
			int amount = chargeForPotion(item);
			addCharge(amount);
			item.detach(Dungeon.hero.belongings.backpack);
			Sample.INSTANCE.play(Assets.Sounds.DRINK, 0.8f);
			GLog.i(Messages.get(DesertEagle.class, "fill_result", amount, charge));
		}
	};

	// ==================== 开火（子弹命中驱动） ====================

	/** 一次待发射的子弹。 */
	protected static class Shot {
		final ShotElement element;
		final boolean charged;
		final float dmgMulti;
		final float procScale;
		final boolean allowExtra;
		final boolean sound;
		/** 结算本发时是否抑制攻击特效（多段逻辑传入的 suppressAttackProc 快照） */
		final boolean suppressProc;
		/** 是否由多段/连击攻击转化的子弹（异步结算时沿用「不再触发无情连打」守卫） */
		final boolean converted;

		Shot(ShotElement element, boolean charged, float dmgMulti, float procScale, boolean allowExtra, boolean sound) {
			this(element, charged, dmgMulti, procScale, allowExtra, sound, false, false);
		}

		Shot(ShotElement element, boolean charged, float dmgMulti, float procScale, boolean allowExtra, boolean sound,
				boolean suppressProc, boolean converted) {
			this.element = element;
			this.charged = charged;
			this.dmgMulti = dmgMulti;
			this.procScale = procScale;
			this.allowExtra = allowExtra;
			this.sound = sound;
			this.suppressProc = suppressProc;
			this.converted = converted;
		}
	}

	/**
	 * 由 Hero.attack 在普通攻击入口调用（该分支跳过常规攻击链）：
	 * 扣 1% 充能 → 组装本次子弹队列 → 逐发射击。
	 * 每颗子弹命中（视觉抵达目标）时才结算伤害与元素效果；上一颗命中后才发射下一颗。
	 */
	public final void onAttackFired(Hero hero, Char enemy) {
		if (hero == null || enemy == null || !enemy.isAlive()) {
			return;
		}

		boolean charged = charge > 0;
		if (charged) {
			charge--;
			updateQuickslot();
		}

		// 新批次：作废仍在飞行中的旧子弹回调
		shotGen++;
		shotQueue.clear();
		clearPendingElement();
		shotHero = hero;
		shotEnemy = enemy;
		shotDepth = Dungeon.depth;
		shotBranch = Dungeon.branch;

		// 主弹（充能 → 元素弹；未充能 → 普通黄弹）
		shotQueue.add(new Shot(charged ? primaryElement() : ShotElement.NORMAL,
				charged, 1f, 1f, true, true));
		// 子类追加（双元素：寒冰弹在火焰弹命中后发射）
		appendSecondary(hero, enemy, charged);

		volleyActive = true;
		spawnNext();
	}

	/** 子类在主弹之后追加子弹；单发武器空实现。 */
	protected void appendSecondary(Hero hero, Char enemy, boolean charged) {
		// single-shot weapons do nothing here
	}

	/** 发射队列中的下一颗子弹；上一颗命中（回调）后才发射下一颗。 */
	protected void spawnNext() {
		Shot shot = shotQueue.poll();
		if (shot == null) {
			shotHero = null;
			shotEnemy = null;
			endVolley();
			return;
		}
		final Hero fHero = shotHero;
		final Char fEnemy = shotEnemy;
		if (fHero == null || fEnemy == null || !fEnemy.isAlive()) {
			// 目标已消失：后续子弹全部作废
			shotHero = null;
			shotEnemy = null;
			shotQueue.clear();
			endVolley();
			return;
		}
		if (shot.sound) {
			Sample.INSTANCE.play(Assets.Sounds.DESERT_EAGLE_SHOT, 0.9f, 1.0f);
		}
		final int gen = shotGen;
		final Shot fShot = shot;
		if (!spawnBullet(fHero, fEnemy.pos, shot.element, () -> {
			if (gen != shotGen) {
				return; // 过期子弹（期间进行了新的开火）：直接消失，不结算
			}
			resolveShot(fHero, fEnemy, fShot);
			spawnNext();
		})) {
			//精灵/场景不可用：弹道与回调都发不出去 —— 作废本轮剩余子弹，别把回合一直挂着
			shotHero = null;
			shotEnemy = null;
			shotQueue.clear();
			endVolley();
		}
	}

	// ==================== 回合延迟 ====================

	/** 当前在飞的弹幕武器（没有则为 null）：Hero.onAttackComplete 据此延迟本回合结算。 */
	public static DesertEagle activeVolley( Hero hero ) {
		if (hero == null || hero.belongings == null) {
			return null;
		}
		Item w = hero.belongings.weapon();
		return (w instanceof DesertEagle && ((DesertEagle) w).volleyActive) ? (DesertEagle) w : null;
	}

	/** 本回合暂不结算，等最后一发子弹命中回调里再 spend；返回 true = 已延迟。 */
	public boolean deferTurn( Hero hero, float delay ) {
		if (!volleyActive || hero == null) {
			return false;
		}
		deferredHero = hero;
		deferredDelay = delay;
		deferredAt = System.currentTimeMillis();
		return true;
	}

	/** 兜底（Hero.act 每回合检查）：命中回调丢失、弹幕超时未收尾时强制结算回合。 */
	public static boolean finishStaleVolley( Hero hero ) {
		if (hero == null || hero.belongings == null) {
			return false;
		}
		Item w = hero.belongings.weapon();
		if (!(w instanceof DesertEagle)) {
			return false;
		}
		DesertEagle gun = (DesertEagle) w;
		if (gun.deferredHero != hero || System.currentTimeMillis() - gun.deferredAt < DEFER_TIMEOUT_MS) {
			return false;
		}
		gun.endVolley();
		return true;
	}

	/** 弹幕收尾：结束延迟并补结算英雄回合（渲染线程命中回调 / Hero.act 兜底调用）。 */
	protected void endVolley() {
		volleyActive = false;
		Hero hero = deferredHero;
		float delay = deferredDelay;
		deferredHero = null;
		deferredDelay = 0f;
		deferredAt = 0L;
		if (hero != null) {
			hero.finishDeferredAttack( delay );
		}
	}

	/**
	 * 子弹命中：走完整命中链路结算伤害（attackSegment，不消耗回合），随后施加元素效果。
	 * 换武器 / 换场景 / 目标死亡时该发作废。
	 */
	protected void resolveShot(Hero hero, Char enemy, Shot shot) {
		clearPendingElement();
		if (hero == null || enemy == null || !enemy.isAlive()
				|| Dungeon.depth != shotDepth || Dungeon.branch != shotBranch
				|| hero.belongings == null || hero.belongings.abilityWeapon != null
				|| hero.belongings.weapon() != this) {
			return;
		}
		shotCharged = shot.charged;
		shotElement = shot.element;
		procCount = 0;
		currentShotAllowsExtra = shot.allowExtra;
		float oldScale = hero.attackProcScale;
		boolean oldSuppress = hero.suppressAttackProc;
		boolean oldGuard = com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.isRelentlessGuard();
		resolving = true;
		try {
			hero.attackProcScale = shot.procScale;
			//多段逻辑（无情连打等）传入的特效抑制快照，按原语义作用于该发
			hero.suppressAttackProc = shot.suppressProc;
			//转子弹的连击段：异步结算时原同步守卫早已还原，这里沿用「追加攻击不再触发无情连打」
			if (shot.converted) {
				com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.setRelentlessGuard(true);
			}
			// 完整命中链路：命中判定 / 暴击 / 附魔 / 词条 / 传奇天赋全部生效，不消耗回合
			hero.attackSegment(enemy, shot.dmgMulti, 0f, 1f);
		} finally {
			hero.attackProcScale = oldScale;
			hero.suppressAttackProc = oldSuppress;
			com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.setRelentlessGuard(oldGuard);
			resolving = false;
		}
		// 元素效果：本次伤害真正扣血后施加（盾牌完全格挡则跳过）
		applyPendingElement();
	}

	/**
	 * 元素弹效果延迟到基础伤害结算之后：只有目标实际掉血才施加。
	 * 盾牌完全格挡（Char.damage 提前 return，HP 不变）时不会施加冻伤/灼烧/爆炸/冰冻。
	 */
	protected void applyPendingElement() {
		Char target = pendingElementTarget;
		int hpBefore = pendingElementHp;
		ShotElement element = pendingElement;
		float scale = pendingElementScale;
		boolean blocked = target != null && target.rangedBlocked;
		if (target != null) {
			target.rangedBlocked = false;
		}
		clearPendingElement();

		if (target == null || element == ShotElement.NORMAL || blocked) {
			return;
		}
		if (!target.isAlive() || target.HP >= hpBefore) {
			return;
		}
		if (element == ShotElement.FIRE) {
			applyFireElement(target, scale);
		} else if (element == ShotElement.FROST) {
			applyFrostElement(target, scale);
		}
	}

	protected void clearPendingElement() {
		pendingElementTarget = null;
		pendingElementHp = 0;
		pendingElement = ShotElement.NORMAL;
		pendingElementScale = 1f;
	}

	/** 追加一颗额外子弹（伤害/攻击特效 50%，继承当前子弹元素；由额外武器 proc 触发）。 */
	protected void queueExtraShot() {
		if (!currentShotAllowsExtra) {
			return; // 额外子弹不再触发新的额外子弹，防递归
		}
		currentShotAllowsExtra = false;
		shotQueue.add(new Shot(shotElement, shotCharged, 0.5f, 0.5f, false, false));
	}

	/**
	 * 羊刀额外一击：额外子弹。由 Hero.attackProc 在羊刀分支调用。
	 * proc 内已按「第 2 次 proc」排 1 颗，这里无视守卫再补 1 颗（羊刀共 2 颗）。
	 */
	public void goatDoubleProc(Hero hero, Char enemy) {
		if (shotHero == null || shotEnemy == null) {
			return;
		}
		shotQueue.add(new Shot(shotElement, shotCharged, 0.5f, 0.5f, false, false));
	}

	/**
	 * 多段/连击类追加攻击（大力士·无情连打等经 Hero.attackSegment 的调用）转为排队子弹：
	 * 弹幕进行中（弹幕自身结算除外）返回 true 表示已入队，调用方按「已命中」继续链路，
	 * 伤害由该子弹命中回调时按原倍率（dmgMulti）结算；不在弹幕中返回 false，照常立即结算。
	 */
	public boolean tryQueueSegment(Hero hero, Char enemy, float dmgMulti, boolean suppressProc) {
		if (resolving || shotHero == null || shotEnemy != enemy || !enemy.isAlive()
				|| Dungeon.depth != shotDepth || Dungeon.branch != shotBranch) {
			return false;
		}
		//继承当前子弹的元素/充能；倍率按调用方传入；该发仍可触发攻击特效追加
		shotQueue.add(new Shot(shotElement, shotCharged, dmgMulti, 1f, true, true, suppressProc, true));
		return true;
	}

	public void spawnBullet(Hero hero, int cell, ShotElement element) {
		spawnBullet(hero, cell, element, null);
	}

	/** 返回 false = 精灵/场景不可用，弹道及命中回调都发不出去（调用方需自行收尾）。 */
	public boolean spawnBullet(Hero hero, int cell, ShotElement element, com.watabou.utils.Callback onArrive) {
		if (hero == null || hero.sprite == null || hero.sprite.parent == null) {
			return false;
		}
		//发射点/落点统一用格中心（抬升后）：同一坐标系，不受 HD 皮肤等缩放精灵的 center 偏移影响
		PointF from = DungeonTilemap.raisedTileCenterToWorld(hero.pos);
		PointF to = DungeonTilemap.raisedTileCenterToWorld(cell);
		DesertEagleBulletFx fx = new DesertEagleBulletFx(element.ordinal());
		fx.reset(from, to, onArrive);
		GameScene.effect(fx);
		return true;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		int result = super.proc(attacker, defender, damage);

		if (attacker == Dungeon.hero && defender != null && defender.isAlive()) {
			//本次命中重新判定盾牌格挡标记（盾池在 Char.damage 内会置 true）
			defender.rangedBlocked = false;
			//元素弹登记：等本发子弹的伤害落完后，在 resolveShot 尾部统一施加
			if (shotCharged) {
				pendingElementTarget = defender;
				pendingElementHp = defender.HP;
				pendingElement = shotElement;
				pendingElementScale = Math.max(0f, Math.min(1f, elementScale()));
				shotCharged = false;
			}
			//第 2 次及以后的武器 proc（羊刀等额外攻击特效）→ 排队追加 1 颗额外子弹
			procCount++;
			if (procCount > 1) {
				queueExtraShot();
			}
		}
		return result;
	}

	/** 当前这段攻击的攻击特效系数（主段 1，额外子弹 0.5）。 */
	protected float elementScale() {
		return Dungeon.hero != null ? Dungeon.hero.procScale() : 1f;
	}

	// ==================== 元素命中 ====================

	/** 火焰：先判旧灼烧 → 施加灼烧 3 回合 → 火焰附伤 → 旧灼烧才可触发爆炸 */
	protected void applyFireElement(Char defender, float scale) {
		scale = Math.max(0f, Math.min(1f, scale));
		boolean alreadyBurning = defender.buff(Burning.class) != null;

		Buff.affect(defender, Burning.class).reignite(defender, 3f * scale);

		int dmg = Math.max(1, Math.round(Random.NormalIntRange(elementMin(), elementMax()) * scale));
		if (dmg > 0) {
			defender.damage(dmg, AffixStats.fireDamageSource());
			if (defender.sprite != null) {
				defender.sprite.centerEmitter().burst(FlameParticle.FACTORY, 6);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.6f);

		if (alreadyBurning && defender.isAlive() && Random.Float() < elementChance() * scale) {
			fireExplosion(defender, scale);
		}
	}

	/** 冰霜：先判旧冻伤 → 施加冻伤 3.2 回合 → 魔法附伤 → 旧冻伤才可触发冰冻 */
	protected void applyFrostElement(Char defender, float scale) {
		scale = Math.max(0f, Math.min(1f, scale));
		boolean alreadyChilled = defender.buff(Chill.class) != null;

		Buff.prolong(defender, Chill.class, 3.2f * scale);

		int dmg = Math.max(1, Math.round(Random.NormalIntRange(elementMin(), elementMax()) * scale));
		if (dmg > 0) {
			defender.damage(dmg, FROST_MAGIC_SOURCE);
			if (defender.sprite != null) {
				defender.sprite.centerEmitter().burst(SnowParticle.FACTORY, 6);
			}
		}

		if (alreadyChilled && defender.isAlive() && Random.Float() < elementChance() * scale) {
			Buff.prolong(defender, Frost.class, 1.5f * scale);
			Sample.INSTANCE.play(Assets.Sounds.ICE_BREAK, 0.6f);
		}
	}

	/**
	 * 火焰爆炸：主目标 10% 最大生命值（BOSS/次级BOSS 5%、克苏鲁 2%，2026-11-02 用户口径）；
	 * 3×3 范围内其他敌人受爆炸值 50%；播放暴击爆炸特效（6 帧缩至 3×3 格大小）。
	 */
	protected void fireExplosion(Char main, float scale) {
		if (main == null || !main.isAlive()) {
			return;
		}
		float hpPct;
		if (main instanceof Cthulhu) {
			hpPct = 0.02f;
		} else if (Char.hasProp(main, Char.Property.BOSS) || Char.hasProp(main, Char.Property.MINIBOSS)) {
			hpPct = 0.05f;
		} else {
			hpPct = 0.10f;
		}
		int explosion = Math.max(1, Math.round(main.HT * hpPct * scale));
		main.damage(explosion, AffixStats.fireDamageSource());

		int cx = Dungeon.level != null ? main.pos % Dungeon.level.width() : 0;
		int cy = Dungeon.level != null ? main.pos / Dungeon.level.width() : 0;
		for (Char ch : Actor.chars()) {
			if (ch == main || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) {
				continue;
			}
			if (Dungeon.level == null) {
				continue;
			}
			//3×3 范围（含斜角）：切比雪夫距离 ≤1
			int dx = Math.abs((ch.pos % Dungeon.level.width()) - cx);
			int dy = Math.abs((ch.pos / Dungeon.level.width()) - cy);
			if (dx > 1 || dy > 1) {
				continue;
			}
			int splash = Math.max(1, Math.round(explosion * 0.5f));
			ch.damage(splash, AffixStats.fireDamageSource());
			if (ch.sprite != null) {
				ch.sprite.centerEmitter().burst(FlameParticle.FACTORY, 4);
			}
		}

		//爆炸特效：6 帧像素爆炸 + 火焰粒子
		GameScene.effect(new CritBoomFx(DungeonTilemap.raisedTileCenterToWorld(main.pos)));
		CellEmitter.get(main.pos).burst(FlameParticle.FACTORY, 14);
		Sample.INSTANCE.play(Assets.Sounds.BURNING);
	}

	// ==================== 魔法伤害源 ====================

	/** 冰霜子弹的魔法伤害源：登记进 AntiMagic.RESISTS，吃魔抗/法术增幅，不吃物理护甲。 */
	public static class FrostMagicDamage {
		private FrostMagicDamage() {
		}
	}

	public static final Object FROST_MAGIC_SOURCE = new FrostMagicDamage();

	static {
		AntiMagic.RESISTS.add(FrostMagicDamage.class);
	}

	// ==================== 显示 / 存档 ====================

	@Override
	public String status() {
		return charge + "%";
	}

	private static final String CHARGE = "charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, charge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charge = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CHARGE)));
	}

	@Override
	public void reset() {
		super.reset();
		charge = 0;
		shotCharged = false;
		shotElement = ShotElement.NORMAL;
		//清空飞行中的子弹状态：新批次作废旧回调
		shotGen++;
		shotQueue.clear();
		shotHero = null;
		shotEnemy = null;
		//换层/复位：丢弃延迟结算（新关卡回合状态由引擎重建，不能在这里替英雄过回合）
		volleyActive = false;
		deferredHero = null;
		deferredDelay = 0f;
		deferredAt = 0L;
		clearPendingElement();
	}
}

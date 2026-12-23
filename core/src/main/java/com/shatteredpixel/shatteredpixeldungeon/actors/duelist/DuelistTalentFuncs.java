/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 决斗家专属功能函数（破绽打击、夺命余势增强、剑姬的遗物被动）：
 * - onSearch：搜索时在搜索半径内随机揭露敌人的破绽（快速觉察可额外揭露/刷新已有破绽）
 * - facingOpeningDir：判定英雄正对敌怪破绽侧的方向索引（-1 表示无）
 * - isForcedHitOnOpening：正对破绽侧近战攻击必定命中（跳过命中判定）
 * - onOpeningStrike：击破破绽（必定命中由 Char.attack 强制），追加真实伤害 + 夺命余势 + 剑术大师效果
 * - relicReveal：剑姬的遗物被动，周期性自动揭露 4 格内可见单位
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.duelist;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BossGapCounter;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BossGapImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LethalRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.OpeningBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Point;

import java.util.ArrayList;
import java.util.Collections;

public class DuelistTalentFuncs {

	/**
	 * 破绽打击/快速觉察：使用搜索时（按下搜索按钮），在搜索半径内随机揭露敌人的破绽。
	 * 快速觉察（剑术大师）：额外揭露目标，且对已有破绽的敌人刷新方向与时间。
	 * @return 本次搜索是否刷新了任一已有破绽（刷新时搜索将消耗1回合，不叠加）
	 */
	public static boolean onSearch(Hero hero, int distance) {
		if (hero.heroClass != HeroClass.DUELIST || !SwordMasterFuncs.hasOpeningPower(hero)) return false;
		if (Dungeon.level == null) return false;

		//快速觉察：+2 额外 1 敌 / +3 额外 2 敌
		int targets = 1 + SwordMasterFuncs.swiftSearchTargets(hero);
		boolean swift = hero.subClass == HeroSubClass.SWORD_MASTER
				&& hero.hasTalent(Talent.DU_SWIFT_AWARENESS);

		ArrayList<Mob> candidates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			//BOSS 破绽免疫期间不揭露/刷新破绽
			if (isBossOpeningImmune(m)) continue;
			//快速觉察：已有破绽的敌人也可选中（用于刷新方向与时间）
			if (!swift && m.buff(OpeningBuff.class) != null) continue;
			if (Dungeon.level.heroFOV[m.pos] && Dungeon.level.distance(hero.pos, m.pos) <= distance) {
				candidates.add(m);
			}
		}
		if (candidates.isEmpty()) return false;

		Collections.shuffle(candidates);
		int revealed = 0;
		int refreshed = 0;
		for (int i = 0; i < Math.min(targets, candidates.size()); i++) {
			Mob target = candidates.get(i);
			OpeningBuff ob = target.buff(OpeningBuff.class);
			if (ob != null) {
				//快速觉察：刷新破绽方向与持续时间
				ob.set(OpeningBuff.SEARCH_DURATION, OpeningBuff.randomDirection(target));
				refreshed++;
			} else {
				Buff.affect(target, OpeningBuff.class).set(OpeningBuff.SEARCH_DURATION, OpeningBuff.randomDirection(target));
				revealed++;
			}
		}
		if (revealed > 0) {
			GLog.p("破绽打击：揭露了 " + revealed + " 个敌人的破绽！");
		}
		if (refreshed > 0) {
			GLog.p("快速觉察：刷新了 " + refreshed + " 个敌人的破绽方向与时间！");
		}
		//刷新了任一已有破绽 → 本次搜索消耗1回合（不叠加，仅固定1回合）
		return refreshed > 0;
	}

	/**
	 * 强制命中判定（Char.attack 中命中判定前调用）：
	 * 决斗家近战攻击且正对敌怪破绽侧时必定命中（跳过命中判定）。
	 */
	public static boolean isForcedHitOnOpening(Hero hero, Char enemy) {
		if (hero.heroClass != HeroClass.DUELIST || !SwordMasterFuncs.hasOpeningPower(hero)) return false;
		if (enemy.buff(OpeningBuff.class) == null) return false;
		if (!Dungeon.level.adjacent(hero.pos, enemy.pos)) return false;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep instanceof MissileWeapon) return false;
		return facingOpeningDir(hero, enemy) >= 0;
	}

	/**
	 * 判定英雄正对敌怪破绽侧的方向索引（需相邻）。
	 * 返回 0~7 的方向索引，无破绽侧朝向时返回 -1。
	 */
	public static int facingOpeningDir(Hero hero, Char enemy) {
		OpeningBuff ob = enemy.buff(OpeningBuff.class);
		if (ob == null) return -1;
		if (!Dungeon.level.adjacent(hero.pos, enemy.pos)) return -1;

		Point hp = Dungeon.level.cellToPoint(hero.pos);
		Point ep = Dungeon.level.cellToPoint(enemy.pos);
		int hx = hp.x - ep.x;
		int hy = hp.y - ep.y;
		for (int i = 0; i < 8; i++) {
			if (OpeningBuff.DIRV[i][0] == hx && OpeningBuff.DIRV[i][1] == hy) {
				return ob.hasDir(i) ? i : -1;
			}
		}
		return -1;
	}

	/**
	 * 击破破绽（近战命中结算后调用）：
	 * 击破该方向破绽 → 追加最大生命值百分比真实伤害（BOSS 降低档）→ 触发夺命余势 → 剑术大师效果。
	 * 真实伤害为独立 damage() 调用，飘字为白色。
	 */
	public static void onOpeningStrike(Hero hero, Char enemy) {
		if (hero.heroClass != HeroClass.DUELIST || !SwordMasterFuncs.hasOpeningPower(hero)) return;
		OpeningBuff ob = enemy.buff(OpeningBuff.class);
		if (ob == null) return;
		if (!Dungeon.level.adjacent(hero.pos, enemy.pos)) return;

		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep instanceof MissileWeapon) return; //仅近战可击破

		int dir = facingOpeningDir(hero, enemy);
		if (dir < 0) return;

		//击破该方向（返回剩余方向数，0 = 全部击破）
		int remaining = ob.breakDir(dir);

		//BOSS：累计击破3次破绽 → 触发6回合破绽免疫，免疫期间不再显露破绽
		if (Char.hasProp(enemy, Char.Property.BOSS)) {
			onBossOpeningBreak(hero, enemy);
		}

		int pts = SwordMasterFuncs.openingPts(hero);
		boolean boss = Char.hasProp(enemy, Char.Property.BOSS);
		float pct = boss ? (pts == 1 ? 0.05f : 0.08f) : (pts == 1 ? 0.15f : 0.25f);
		int extra = Math.round(enemy.HT * pct);

		//真实伤害：独立 damage() 调用（英雄源，无视护甲/抗性），飘字为白色
		if (enemy.isAlive() && extra > 0) {
			enemy.trueDamageFloat = true;
			try {
				enemy.damage(extra, hero);
			} finally {
				enemy.trueDamageFloat = false;
			}
		}

		//夺命余势：击破破绽时获得瞬间移动 + 每回合恢复（保留原有武技击杀触发）；瞬移持续 +1=1回合 / +2=2回合
		//强化石·决斗家方向：夺命余势改为“击杀敌人→速度/瞬移”，击破破绽不再触发
		if (hero.hasTalent(Talent.LETHAL_HASTE) && hero.isAlive()
				&& !DuelistStoneFuncs.directionChosen(hero)) {
			int turns = hero.pointsInTalent(Talent.LETHAL_HASTE) == 2 ? 2 : 1;
			Buff.affect(hero, GreaterHaste.class).set(turns);
			Buff.affect(hero, LethalRegen.class).set(turns);
		}

		//剑术大师：液蕴机敏（免费回合+加伤）/ 剑的艺术（暴击）/ 公平决斗（全部击破→治疗圈）
		if (hero.isAlive()) {
			SwordMasterFuncs.onOpeningBroken(hero, enemy, remaining <= 0);
		}

		GLog.w("破绽被击破！对 " + enemy.name() + " 造成 " + extra + " 点真实伤害");
	}

	/** 剑姬的遗物被动：自动揭露英雄 4 格内可见敌人的破绽（5 回合），并按揭露次数升级。 */
	public static void relicReveal(Hero hero, FencersRelic relic) {
		if (Dungeon.level == null) return;

		int count = Math.min(1 + relic.level(), 3);
		ArrayList<Mob> candidates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			//BOSS 破绽免疫期间不揭露破绽
			if (isBossOpeningImmune(m)) continue;
			if (m.buff(OpeningBuff.class) != null) continue;
			if (Dungeon.level.heroFOV[m.pos] && Dungeon.level.distance(hero.pos, m.pos) <= 4) {
				candidates.add(m);
			}
		}
		if (candidates.isEmpty()) return;

		Collections.shuffle(candidates);
		int exposed = 0;
		for (Mob target : candidates) {
			if (exposed >= count) break;
			//破绽只会刷在可通行且没有其他单位占据的相邻格；无合法方向则本次跳过该敌人
			int dir = OpeningBuff.randomRelicDirection(target);
			if (dir < 0) continue;
			Buff.affect(target, OpeningBuff.class).set(OpeningBuff.RELIC_DURATION, dir);
			exposed++;
		}
		if (exposed > 0) {
			relic.onReveal(exposed);
			GLog.p("剑姬的遗物：揭露了 " + exposed + " 个敌人的破绽");
		}
	}

	/** 该单位当前是否处于破绽免疫（BOSS 免疫时不揭露/刷新任何破绽）。 */
	public static boolean isBossOpeningImmune(Char c) {
		return c != null && c.buff(BossGapImmunity.class) != null;
	}

	/** BOSS 被击破一次破绽时调用：累计计数，满 3 次触发 6 回合破绽免疫。 */
	public static void onBossOpeningBreak(Hero hero, Char enemy) {
		if (enemy == null) return;
		BossGapCounter counter = enemy.buff(BossGapCounter.class);
		if (counter == null) {
			counter = Buff.affect(enemy, BossGapCounter.class);
			//目标免疫计数/已死亡/阶段转换会拒绝附加（返回实例target为null），此时detach()亦会因target为空崩，直接放弃本次计数
			if (counter.target == null) return;
		}
		int broken = counter.count() + 1; //当前累计击破数
		if (counter.onBreak()) {
			counter.detach(); //清除计数，清除当前残留破绽，进入新一轮
			OpeningBuff ob = enemy.buff(OpeningBuff.class);
			if (ob != null) ob.detach();
			Buff.affect(enemy, BossGapImmunity.class, BossGapImmunity.IMMUNITY_DURATION);
			GLog.w("BOSS 已累计被击破 " + broken + " 次破绽，进入 6 回合破绽免疫！");
		}
	}

	/** 决斗装甲主动技发动时调用：移除全场敌人的破绽免疫状态及计数，使后续技能效果可继续。 */
	public static void onArmorAbilityUsed() {
		boolean cleared = false;
		if (Dungeon.level != null) {
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m == null) continue;
				BossGapImmunity im = m.buff(BossGapImmunity.class);
				if (im != null) {
					im.detach();
					cleared = true;
				}
				BossGapCounter ctr = m.buff(BossGapCounter.class);
				if (ctr != null) ctr.detach();
			}
		}
		if (cleared) {
			GLog.p("决斗装甲主动技破除了敌人的破绽免疫状态！");
		}
	}
}

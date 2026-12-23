/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 决斗家强化石方向运行时逻辑集合（按 hero.stoneDirection 分支实现被改造天赋的效果）。
 * 方向：BUELIST 1=武器大师 / 2=轻功大师。
 *
 * 武器大师：炫技(使用武技后下次近战加伤)、夺命余势·方向(击杀速度/瞬移)、液蕴机敏·攻速(喝药攻速)。
 * 轻功大师：闪避打击(使用武技后闪避+回手攻击)、夺命余势·方向(同左)、液蕴机敏·护盾(喝药护盾)。
 *
 * 设计约束：
 *  - 未使用强化石(stoneDirection==0)或非决斗家时，所有函数均为无副作用直通，原版天赋不受影响。
 *  - 轨迹 tracker 一律 revivePersists=true、icon()=-1，避免多余UI。
 *  - 判空防 NPE：Dungeon.hero / Dungeon.level / target。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.duelist;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronNunchaku;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Nunchaku;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;

public class DuelistStoneFuncs {

	private DuelistStoneFuncs(){
		//工具类：禁止实例化
	}

	//======================================================================
	// 方向判定（供原版天赋逻辑分流用）
	//======================================================================

	/** 决斗家是否已用强化石选定方向（0=未选，此时原版天赋行为完全保留） */
	public static boolean directionChosen(Hero hero){
		return hero != null && hero.heroClass == HeroClass.DUELIST
				&& hero.stoneDirection != StoneDirectionFuncs.NONE;
	}

	/**
	 * 破绽打击是否已被方向替换（炫技/闪避打击）：
	 * 选中方向后该天赋不再提供破绽能力，原版揭露/必中/真伤全部关闭；
	 * 剑术大师子职业自身的破绽本体不受影响（由 hasOpeningPower 单独保留）。
	 */
	public static boolean patientStrikeReplaced(Hero hero){
		return directionChosen(hero) && hero.hasTalent(Talent.PATIENT_STRIKE);
	}

	//======================================================================
	// 双节棍：充能上限加成
	//======================================================================

	/** 手持双节棍/铁柄双节棍时，武技充能上限加成（每2级+1，至多5）。 */
	public static int nunchakuChargeBonus(){
		if (Dungeon.hero == null) return 0;
		KindOfWeapon wep = Dungeon.hero.belongings.weapon();
		if (wep instanceof Nunchaku || wep instanceof IronNunchaku){
			return Math.min(5, wep.level() / 2);
		}
		return 0;
	}

	/** 当前武器的武技伤害比例：0.35 + 0.05×每级，封顶 0.50。 */
	public static float nunchakuRatio(MeleeWeapon weapon){
		return Math.min(0.50f, 0.35f + 0.05f * weapon.buffedLvl());
	}

	/** 在攻击范围内寻找最近且可见的 ENEMY；无则返回 null。 */
	public static Mob nearestNunchakuTarget(Hero hero, MeleeWeapon weapon){
		if (hero == null || Dungeon.level == null || weapon == null) return null;
		int reach = Math.max(1, Math.round(weapon.reachFactor(hero)));
		Mob best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[m.pos]) continue;
			int d = Dungeon.level.distance(hero.pos, m.pos);
			if (d <= reach && d < bestD){
				bestD = d;
				best = m;
			}
		}
		return best;
	}

	/** 执行双节棍武技连击（4 段 + 格挡全程 + 末段击退）。由武器 du 决斗武技在 before/afterAbilityUsed 之间调用。 */
	public static void runNunchakuCombo(Hero hero, MeleeWeapon weapon, Char enemy){
		if (hero == null || enemy == null || weapon == null || Dungeon.level == null) return;

		float ratio = nunchakuRatio(weapon);
		//格挡所有伤害 buff：覆盖连击全程
		NunchakuGuardBuff guard = Buff.affect(hero, NunchakuGuardBuff.class);

		//必须 try/finally：该 buff 存在时 Char.damage 会直接 return（格挡全部伤害），
		//一旦中途抛异常又没解挂，英雄将永久免伤。buff 侧另有 safetyTurns 兜底自毁。
		try {
			if (hero.sprite != null) {
				hero.sprite.operate(hero.pos);
			}

			//连续攻击 4 次，每次伤害 = round(武器基础伤害 × ratio)，必定命中
			for (int i = 0; i < 4; i++){
				//连击中途目标死亡即停止
				if (!enemy.isAlive() || !hero.isAlive()) break;

				int raw = Math.round(weapon.damageRoll(hero) * ratio);
				if (raw <= 0) continue;

				int dr = enemy.drRoll();
				int proc = enemy.defenseProc(hero, raw);
				int eff = Math.max(0, proc - dr);
				if (eff > 0){
					enemy.damageFromPhysicalAttack(eff, hero);
				} else if (enemy.sprite != null){
					enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
				}
			}

			//最后一次命中后若目标存活，沿「英雄→目标」背向击退 1 格（落点不可达则不位移，伤害保留）
			if (enemy.isAlive()){
				knockbackByOne(hero, enemy);
			}
		} finally {
			if (guard != null){
				guard.detach();
			}
			BuffIndicatorRefresh(hero);
		}
	}

	private static void BuffIndicatorRefresh(Hero hero){
		com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.refreshHero();
	}

	/** 沿「英雄→目标」背向方向击退 1 格；落点不可通行/有单位则不位移。 */
	private static void knockbackByOne(Hero hero, Char enemy){
		Point h = Dungeon.level.cellToPoint(hero.pos);
		Point e = Dungeon.level.cellToPoint(enemy.pos);
		int dx = Integer.compare(e.x, h.x);
		int dy = Integer.compare(e.y, h.y);
		if (dx == 0 && dy == 0) return;
		int nx = e.x + dx;
		int ny = e.y + dy;
		if (nx < 0 || ny < 0) return;
		int ncell = Dungeon.level.pointToCell(new Point(nx, ny));
		if (ncell < 0 || ncell >= Dungeon.level.length()) return;
		if (!Dungeon.level.passable[ncell]) return;
		if (Actor.findChar(ncell) != null) return;

		enemy.pos = ncell;
		Dungeon.level.occupyCell(enemy);
		if (enemy.sprite != null){
			enemy.sprite.place(enemy.pos);
			enemy.sprite.idle();
		}
	}

	//======================================================================
	// 武技结束钩子：炫技 / 闪避打击（于 MeleeWeapon.afterAbilityUsed 统一调用）
	//======================================================================

	/** 武技使用结束后触发：武器大师→炫技；轻功大师→闪避打击。 */
	public static void onAbilityEnd(Hero hero){
		if (hero == null || Dungeon.level == null) return;

		if (StoneDirectionFuncs.isDuelistWeaponMaster(hero)){
			if (hero.hasTalent(Talent.PATIENT_STRIKE)){
				int pts = hero.pointsInTalent(Talent.PATIENT_STRIKE);
				//3回合内有效：用 hero.cooldown()+3 计时（与既有武技天赋写法一致），3回合内再放武技会重置覆盖
				ShowoffTracker st = Buff.affect(hero, ShowoffTracker.class, hero.cooldown() + 3f);
				st.boostPct = pts >= 2 ? 0.30f : 0.15f;
				st.boostMin = pts >= 2 ? 3 : 2;
			}
		} else if (StoneDirectionFuncs.isDuelistGraceMaster(hero)){
			if (hero.hasTalent(Talent.PATIENT_STRIKE)){
				int pts = hero.pointsInTalent(Talent.PATIENT_STRIKE);
				//下一回合内有效；刷新覆盖而非叠加（次数重置为 1/2，持续1回合）
				GraceDodgeTracker gt = Buff.affect(hero, GraceDodgeTracker.class, 1f);
				gt.remain = pts >= 2 ? 2 : 1;
			}
		}
	}

	/** 炫技：近战攻击命中时附加一次性比例伤害并清零。 */
	public static int onHeroMeleeAttackBonus(Hero hero, int dmg){
		if (hero == null || dmg <= 0) return dmg;
		ShowoffTracker st = hero.buff(ShowoffTracker.class);
		if (st == null) return dmg;
		int bonus = Math.max(Math.round(dmg * st.boostPct), st.boostMin);
		st.detach();
		return dmg + bonus;
	}

	//======================================================================
	// 夺命余势·方向（击杀触发）
	//======================================================================

	/** 击杀敌人后：+1 速度 2 回合；+2 瞬间移动 2 回合。 */
	public static void onKill(Hero hero, Char killed){
		if (hero == null || Dungeon.level == null) return;
		if (!StoneDirectionFuncs.isDuelistWeaponMaster(hero)
				&& !StoneDirectionFuncs.isDuelistGraceMaster(hero)) return;
		if (!hero.hasTalent(Talent.LETHAL_HASTE)) return;

		if (hero.pointsInTalent(Talent.LETHAL_HASTE) >= 2){
			Buff.affect(hero, GreaterHaste.class).set(2);
		} else {
			Buff.affect(hero, Haste.class, 2f);
		}
	}

	//======================================================================
	// 药水钩子：液蕴机敏（武器大师→攻速；轻功大师→护盾）
	//======================================================================

	/** 饮用/投掷药水后触发：武器大师→攻速 tracker；轻功大师→Barrier 护盾。 */
	public static void onPotion(Hero hero){
		if (hero == null || Dungeon.level == null) return;

		if (StoneDirectionFuncs.isDuelistWeaponMaster(hero)){
			if (hero.hasTalent(Talent.LIQUID_AGILITY)){
				int pts = hero.pointsInTalent(Talent.LIQUID_AGILITY);
				float amp = pts >= 2 ? 0.50f : 0.25f;
				Buff.affect(hero, PotionAlacrityTracker.class, 4f).attackPct = amp;
			}
		} else if (StoneDirectionFuncs.isDuelistGraceMaster(hero)){
			if (hero.hasTalent(Talent.LIQUID_AGILITY)){
				int pts = hero.pointsInTalent(Talent.LIQUID_AGILITY);
				int amt = pts >= 2 ? 18 : 12;
				Barrier b = Buff.affect(hero, Barrier.class);
				//不叠加：只有当前护盾低于档位时才补齐到 12/18
				int before = b.shielding();
				if (before < amt){
					b.setShield(amt);
				}
				//持续4回合：记录本次实际补足量，到期只回收这些护盾（不误删其它来源的护盾）
				PotionShieldTracker t = Buff.affect(hero, PotionShieldTracker.class, 4f);
				t.granted = Math.max(t.granted, Math.max(0, b.shielding() - before));
			}
		}
	}

	//======================================================================
	// 受击：闪避打击（命中判定前消耗一次 → 未命中 + 回手攻击）
	//======================================================================

	/**
	 * 英雄受击时的闪避打击判定（由 Char.hit 命中判定阶段调用，仅物理攻击）。
	 * 成功闪避时自动对敌人进行 1 次额外攻击（不消耗回合）。
	 */
	public static boolean tryGraceDodge(Hero hero, Char attacker){
		if (hero == null || attacker == null || Dungeon.level == null) return false;
		if (attacker.alignment != Char.Alignment.ENEMY) return false;
		if (attacker == hero) return false;

		GraceDodgeTracker t = hero.buff(GraceDodgeTracker.class);
		if (t == null || t.remain <= 0){
			if (t != null) t.detach();
			return false;
		}
		t.remain--;
		if (t.remain <= 0) t.detach();

		//自动对敌人进行 1 次额外攻击（不消耗回合）
		counterAttack(hero, attacker);

		if (hero.sprite != null){
			hero.sprite.showStatus(CharSprite.POSITIVE,
					Messages.get(DuelistStoneFuncs.class, "grace_dodge"));
		}
		return true;
	}

	/** 闪避后的回手攻击：普通近战命中判定 + 伤害（不耗时）。 */
	private static void counterAttack(Hero hero, Char attacker){
		if (attacker == null || !attacker.isAlive()) return;
		if (hero == null || !hero.isAlive()) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.Char.hit(hero, attacker, false)) return;

		int dmg = hero.damageRoll();
		int dr = attacker.drRoll();
		int eff = Math.max(0, dmg - dr);
		if (eff > 0){
			attacker.damageFromPhysicalAttack(eff, hero);
		}
	}

	//======================================================================
	// 攻速减免（接入 Hero.attackDelay）
	//======================================================================

	/** 液蕴机敏·攻速：攻击间隔按百分比减免。 */
	public static float attackDelayMultiplier(Hero hero, float delay){
		if (hero == null) return delay;
		PotionAlacrityTracker alac = hero.buff(PotionAlacrityTracker.class);
		if (alac != null){
			return delay * (1f - alac.attackPct);
		}
		return delay;
	}

	//======================================================================
	// 方向切换时的清理（保证不叠加、不残留）
	//======================================================================

	/** 切换方向或天赋升级时清理本方向所有 tracker。 */
	public static void clearTrackers(Hero hero){
		if (hero == null) return;
		Buff.detach(hero, ShowoffTracker.class);
		Buff.detach(hero, GraceDodgeTracker.class);
		Buff.detach(hero, PotionAlacrityTracker.class);
		Buff.detach(hero, NunchakuGuardBuff.class);
	}

	//======================================================================
	// tracker buff 类
	//======================================================================

	/**
	 * 炫技：使用武技后 3 回合内，下次近战攻击加成（+1 +15%至少2 / +2 +30%至少3）。
	 * FlavourBuff：到点自动 detach；3回合内再放武技 → 重置覆盖计时。
	 */
	public static class ShowoffTracker extends FlavourBuff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
			announced = true;
		}

		public float boostPct = 0.15f;
		public int boostMin = 2;

		@Override
		public int icon() {
			//本模组 BuffIndicator.NONE = 127（不是 -1）：必须返回 NONE 才会被状态栏跳过，
			//返回 -1 会被当作真实图标索引渲染出乱图（BUG 062）
			return BuffIndicator.NONE;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", Math.round(boostPct * 100f), boostMin);
		}

		private static final String BOOSTPCT  = "boostPct";
		private static final String BOOSTMIN  = "boostMin";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BOOSTPCT, boostPct);
			bundle.put(BOOSTMIN, boostMin);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			boostPct = bundle.getFloat(BOOSTPCT);
			boostMin = bundle.getInt(BOOSTMIN);
		}
	}

	/**
	 * 闪避打击：使用武技后【下一回合】内可闪避 1/2 次攻击，闪避成功时自动额外攻击一次。
	 * FlavourBuff：1 回合后自动 detach（未被打中也不会长期残留）。
	 */
	public static class GraceDodgeTracker extends FlavourBuff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
		}

		public int remain = 1;

		@Override
		public int icon() {
			//本模组 BuffIndicator.NONE = 127（不是 -1）：必须返回 NONE 才会被状态栏跳过，
			//返回 -1 会被当作真实图标索引渲染出乱图（BUG 062）
			return BuffIndicator.NONE;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", remain);
		}

		private static final String REMAIN = "remain";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(REMAIN, remain);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			remain = bundle.getInt(REMAIN);
		}
	}

	/**
	 * 液蕴机敏·护盾计时（轻功大师）：药水护盾持续 4 回合，
	 * 到期回收本次赐予的护盾量（不叠加，重复饮用只刷新计时并按档位补足）。
	 */
	public static class PotionShieldTracker extends FlavourBuff {

		{
			revivePersists = false;
			type = buffType.POSITIVE;
		}

		/** 本次由药水赐予的护盾量（到期回收上限） */
		public int granted = 0;

		@Override
		public int icon() {
			//本模组 BuffIndicator.NONE = 127（不是 -1）：必须返回 NONE 才会被状态栏跳过，
			//返回 -1 会被当作真实图标索引渲染出乱图（BUG 062）
			return BuffIndicator.NONE;
		}

		@Override
		public void detach() {
			//到期回收：只拿走本次赐予的量（护盾若已被打光/自然衰减，最多清空当前剩余）
			if (target != null) {
				Barrier b = target.buff(Barrier.class);
				if (b != null && b.shielding() > 0) {
					int take = Math.min(granted, b.shielding());
					if (take > 0) {
						b.absorbDamage(take);
					}
				}
			}
			super.detach();
		}

		private static final String GRANTED = "granted";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(GRANTED, granted);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			granted = bundle.getInt(GRANTED);
		}
	}

	/**
	 * 液蕴机敏·攻速：饮用/投掷药水后攻速 +25%/+50%，持续 4 回合。
	 */
	public static class PotionAlacrityTracker extends FlavourBuff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
		}

		public float attackPct = 0.25f;

		@Override
		public int icon() {
			//本模组 BuffIndicator.NONE = 127（不是 -1）：必须返回 NONE 才会被状态栏跳过，
			//返回 -1 会被当作真实图标索引渲染出乱图（BUG 062）
			return BuffIndicator.NONE;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", Math.round(attackPct * 100f), dispTurns());
		}

		private static final String ATTACK_PCT = "attackPct";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ATTACK_PCT, attackPct);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			attackPct = bundle.getFloat(ATTACK_PCT);
		}
	}

	/**
	 * 双节棍武技施放期间的格挡 buff：格挡所有伤害，覆盖连击全程。
	 */
	public static class NunchakuGuardBuff extends Buff {

		{
			revivePersists = false;
			type = buffType.POSITIVE;
		}

		//兜底自毁：正常流程由 runNunchakuCombo 的 finally 显式 detach；
		//此计数仅用于异常路径下防止 buff 泄漏（泄漏=英雄被 Char.damage 永久免伤）
		private int safetyTurns = 2;

		@Override
		public int icon() {
			//本模组 BuffIndicator.NONE = 127（不是 -1）：必须返回 NONE 才会被状态栏跳过，
			//返回 -1 会被当作真实图标索引渲染出乱图（BUG 062）
			return BuffIndicator.NONE;
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (--safetyTurns <= 0) {
				detach();
			}
			return true;
		}
	}
}
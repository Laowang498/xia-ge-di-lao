/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 银尖枪：4 阶近战武器。
 * 基础伤害 1~7、力量需求 15（首次升级 -1，每 3 级 -1，至少 10）；每级 +1min/+2max。
 *
 * [七进七出] 每两次攻击，下一次攻击变为 3 段伤害，每段 33%（仅第一段触发攻击特效）。
 * [龙胆突刺]（能量 0~100）每次命中敌人恢复 1% 能量；
 *   该恢复量受「充能」「神器充能」BUFF（默认 +25%）与「充能速度」属性增幅（隐藏机制，不在描述中显示）；
 *   满能量可释放：位移（可穿墙）到 6 格内选定区域，对十字范围敌人造成 10~20（每级+3~4）点物理伤害；
 *   若落点有敌人，先将其击退 1 格（远离英雄）；释放不消耗攻击回合数之外的额外回合。
 *
 * 使用【升级套件】可强化为金尖枪（仅模型改变）：龙胆突刺每命中 1 个敌人，
 * 为英雄提供 4 点护盾（持续 3 回合）。
 */
public class SilverSpear extends MeleeWeapon {

	public static final String AC_CHARGE_STAB = "CHARGE_STAB";

	//龙胆突刺：最大位移距离与十字范围
	public static final int CHARGE_RANGE = 6;

	//能量上限（百分比）
	public static final int MAX_CHARGE = 100;

	{
		image = ItemSpriteSheet.SILVER_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.2f;

		tier = 4;

		usesTargeting = true;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//金尖枪形态（使用升级套件强化，仅模型改变 + 龙胆突刺解锁护盾额外效果）
	public boolean golden = false;

	//三段攻击计数：每两次攻击后，下次攻击变为 3 段 33% 伤害（随档持久化）
	public int swingCount = 0;

	//龙胆突刺能量：0~100（每次命中 +1%，受充能/神器充能BUFF与充能速度属性增幅），满 100 可释放
	public int curCharges = 0;
	public float partialCharge = 0f;

	//基础伤害 1~7，每级 +1~2（min+1/max+2）
	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 7 + 2 * lvl;
	}

	//力量需求 15；首次升级 -1，每 3 级 -1（至少 10）
	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) {
			return 15;
		}
		return Math.max(10, 15 - 1 - lvl / 3);
	}

	//龙胆突刺伤害：基础 10~20，每级 +3~4
	public int stabMin(int lvl) {
		return augment.damageFactor(10 + 3 * lvl);
	}

	public int stabMax(int lvl) {
		return augment.damageFactor(20 + 4 * lvl);
	}

	//金尖枪名称（升级套件强化后）
	@Override
	public String name() {
		if (golden) {
			return Messages.get(this, "name_gold");
		}
		return super.name();
	}

	//能量显示在物品格状态位（装备时），如 "43%"
	@Override
	public String status() {
		if (isEquipped(Dungeon.hero)) {
			return curCharges + "%";
		}
		return super.status();
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_CHARGE_STAB);
		return actions;
	}

	//默认动作=龙胆突刺：放入快捷栏后点击直接进入选格
	@Override
	public String defaultAction() {
		return AC_CHARGE_STAB;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_CHARGE_STAB)) {
			curUser = hero;
			curItem = this;
			GameScene.selectCell(zapper);
		}
	}

	protected CellSelector.Listener zapper = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof SilverSpear) {
				((SilverSpear) curItem).castChargeStab(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(SilverSpear.class, "prompt");
		}
	};

	/**
	 * 龙胆突刺：校验（装备/能量/距离/落点）→ 落点有敌人先击退 1 格 →
	 * 消耗全部能量 → 位移（可穿墙）到落点 → 十字范围（中心+上下左右）结算伤害 →
	 * 金尖枪形态每命中 1 个敌人 +4 护盾（3 回合）。消耗 1 回合。
	 */
	public void castChargeStab(final Hero hero, final int target) {

		if (!isEquipped(hero)) {
			GLog.w(Messages.get(this, "need_equip"));
			return;
		}
		if (curCharges < MAX_CHARGE) {
			GLog.w(Messages.get(this, "no_charge"));
			return;
		}
		if (target == hero.pos
				|| Dungeon.level.distance(hero.pos, target) > CHARGE_RANGE
				|| Dungeon.level.solid[target]
				|| !(Dungeon.level.passable[target] || (Dungeon.level.avoid[target] && hero.flying))) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}

		//落点若有敌人：先将其击退 1 格（远离英雄），腾出落点
		final Char enemy = Actor.findChar(target);
		if (enemy != null && enemy.isAlive()) {
			if (enemy.rooted) {
				GLog.w(Messages.get(this, "no_knock"));
				return;
			}
			int knock = knockBackCell(hero, target, enemy);
			if (knock == -1) {
				GLog.w(Messages.get(this, "no_knock"));
				return;
			}
			enemy.pos = knock;
			enemy.sprite.jump(target, knock, 0, 0.1f, null);
			Dungeon.level.occupyCell(enemy);
		}

		//消耗全部能量
		curCharges = 0;
		partialCharge = 0f;
		updateQuickslot();

		hero.busy();
		Sample.INSTANCE.play(Assets.Sounds.MISS);
		hero.sprite.jump(hero.pos, target, 0, 0.2f, new Callback() {
			@Override
			public void call() {
				if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
					Door.leave(hero.pos);
				}
				//传奇天赋：大地苏醒（龙胆突刺跳跃属于位移）
				EarthWakeTracker.onHeroDisplaced( hero.pos, target );
				hero.pos = target;
				Dungeon.level.occupyCell(hero);
				Dungeon.observe();

				//十字范围（中心 + 上下左右）结算物理伤害
				HashSet<Char> hit = new HashSet<>();
				strikeCell(hero, target, hit);
				for (int i : PathFinder.NEIGHBOURS4) {
					strikeCell(hero, target + i, hit);
				}

				hero.spendAndNext(1f);
			}
		});
	}

	/** 对指定格结算龙胆突刺伤害；金尖枪形态每命中 1 个敌人 +4 护盾（3 回合）。 */
	private void strikeCell(Hero hero, int cell, HashSet<Char> hit) {
		Char ch = Actor.findChar(cell);
		if (ch == null || ch == hero || !ch.isAlive() || !hit.add(ch)) {
			return;
		}
		int dmg = Random.NormalIntRange(stabMin(level()), stabMax(level()));
		ch.damageFromPhysicalAttack(dmg, this);
		Sample.INSTANCE.play(Assets.Sounds.HIT_STAB);
		if (ch.sprite != null) {
			ch.sprite.burst(0xDDDDFF, 4); //物理突刺白色粒子
		}
		//金尖枪：每个命中敌人 +4 护盾（持续 3 回合，刷新持续窗口）
		if (golden) {
			SpearShield shield = Buff.affect(hero, SpearShield.class);
			shield.grant(4);
		}
	}

	/** 从落点 8 邻格（不含自身）中选取离英雄最远的可通行格作为击退落点；找不到返回 -1。 */
	private int knockBackCell(Hero hero, int target, Char enemy) {
		int best = -1;
		float bestDist = -1f;
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = target + i;
			if (c == hero.pos || c == target) {
				continue;
			}
			if (!(Dungeon.level.passable[c] || (Dungeon.level.avoid[c] && enemy.flying))) {
				continue;
			}
			if (Actor.findChar(c) != null) {
				continue;
			}
			float dist = Dungeon.level.trueDistance(c, hero.pos);
			if (best == -1 || dist > bestDist) {
				best = c;
				bestDist = dist;
			}
		}
		return best;
	}

	/**
	 * 每次命中敌人时恢复能量：基础 1%/命中。
	 * 隐藏加成（不在武器描述中显示）：
	 *  - 「充能」「神器充能」BUFF 任一存在：×1.25（默认 +25%）；
	 *  - 「充能速度」属性：× AffixStats.chargeMultiplier()。
	 */
	public void gainHitCharge(Hero hero) {
		if (curCharges >= MAX_CHARGE) {
			return;
		}
		float gain = 1f; // 每次命中 +1%
		boolean recharging = hero.buff(Recharging.class) != null || hero.buff(ArtifactRecharge.class) != null;
		if (recharging) {
			gain *= 1.25f; // 充能BUFF：默认 +25%
		}
		gain *= AffixStats.chargeMultiplier(); // 充能速度属性增幅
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

	/** 当前英雄近战是否使用银尖枪（含金尖枪形态）。 */
	public static SilverSpear equippedSilverSpear(Hero hero) {
		if (hero.belongings.attackingWeapon() instanceof SilverSpear) {
			return (SilverSpear) hero.belongings.attackingWeapon();
		}
		return null;
	}

	@Override
	public String info() {
		String info = super.info();

		info += "\n\n" + Messages.get(this, "triple_desc");
		info += "\n\n" + Messages.get(this, "energy_desc", stabMin(level()), stabMax(level()));
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}

		return info;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	private static final String GOLDEN         = "golden";
	private static final String SWING_COUNT    = "swing_count";
	private static final String CUR_CHARGES    = "cur_charges";
	private static final String PARTIAL_CHARGE = "partial_charge";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GOLDEN, golden);
		bundle.put(SWING_COUNT, swingCount);
		bundle.put(CUR_CHARGES, curCharges);
		bundle.put(PARTIAL_CHARGE, partialCharge);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		golden = bundle.getBoolean(GOLDEN);
		swingCount = bundle.getInt(SWING_COUNT);
		curCharges = Math.max(0, Math.min(MAX_CHARGE, bundle.getInt(CUR_CHARGES)));
		partialCharge = Math.max(0f, bundle.getFloat(PARTIAL_CHARGE));
		//金尖枪形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_SPEAR;
		}
	}

	/**
	 * 金尖枪护盾（挂在英雄身上）：每次获得时叠加护盾值并刷新 3 回合；
	 * 第 3 回合结束时消失；期间按 ShieldBuff 机制吸收后续伤害。
	 */
	public static class SpearShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
			shieldUsePriority = 1;
		}

		private int left = 3;

		public void grant(int amt) {
			incShield(amt);
			left = 3;
		}

		@Override
		public boolean act() {
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.DUEL_GUARD;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.85f, 0.3f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(shielding());
		}

		private static final String LEFT = "left";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LEFT, left);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			left = bundle.getInt(LEFT);
		}
	}
}
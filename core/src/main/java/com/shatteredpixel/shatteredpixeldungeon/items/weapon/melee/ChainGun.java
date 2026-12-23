/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 电磁枪体系（2026-10-27 新增，3 阶特殊武器）：
 *   - 装备后点「发射闪电链」→ 选链接范围内可见敌人 → 建立闪电链（消耗 1 回合）
 *   - 之后英雄每回合结束时，对主目标 + 建立时锁定的连锁目标（主目标 1 格内）各结算一次链伤害；
 *     链未断开期间电弧一直亮着跟随双方移动（不是每回合闪一下）
 *   - 链伤害 = 纯魔法掷点（电磁枪 1~3，粉色 1~4；每级 +1 最大；每 3 级 +1 最小 +2 最大），
 *     不走 MeleeWeapon 的额外力量 / augment 折算 ⇒「额外力量不会增幅伤害」
 *   - 每跳走 Hero.attackSegment（完整命中判定、暴击、全部命中类词条与传奇天赋，不消耗回合）；
 *     但**不吃近战武器加强**（Hero.damageRoll 对 ChainGun 只取面板 + 50% 攻击力增幅；武力之戒·武装 /
 *     霸王血铠 / 骑士近战加伤等一律不加）；改吃魔法口径（法术增幅 / 珠光护手 / 魔法戒指），
 *     护甲在 Char.attack 内对本武器置 0（魔法伤害不吃护甲，口径同精钢砍刀/华山力斧）
 *   - 链接范围：基础 4 格，蓝色电磁枪 +1（5），粉色电磁枪 +2（6）
 *   - 断链：切换/卸下武器、自身麻痹/冰霜/眩晕/缠绕、主目标死亡或每回合结算时不在链接范围内/不可见
 *
 * 代码层面：链伤害的「算命中」不能自己拼 Char.attack 里的百余处钩子，故复用官方给多段武器
 * 准备的 attackSegment（双月刃第二刃同款入口）。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class ChainGun extends MeleeWeapon {

	/** 基础链接 / 维持距离（蓝枪 +1、粉枪 +2，见 linkRange()） */
	public static final int LINK_RANGE = 4;

	public static final String AC_FIRE = "FIRE";

	{
		tier = 3;
		levelKnown = true;
	}

	/** 该枪的连锁目标上限（不含主目标） */
	public abstract int chainMax();

	/** 基础最大伤害（3 = 电磁枪，4 = 粉色电磁枪） */
	protected abstract int baseMax();

	/** 基础力量需求（13 / 13） */
	protected abstract int baseStr();

	/** 闪电链颜色（Lightning.Arc.tint） */
	public abstract int fxColor();

	/** 链接建立 / 维持距离：默认 4 格，子类按枪种加 */
	public int linkRange() {
		return LINK_RANGE;
	}

	/** 连锁目标的搜索半径（默认 1 格；聚合电磁枪为 2 格） */
	protected int chainRadius() {
		return 1;
	}

	// ==================== 数值 ====================

	// 基础 1~3 / 1~4；每级 +1 最大；每 3 级 +1 最小 +2 最大
	@Override
	public int min(int lvl) {
		return 1 + lvl / 3;
	}

	@Override
	public int max(int lvl) {
		return baseMax() + lvl + 2 * (lvl / 3);
	}

	// 力量需求随等级按原版「+1/+3/+6/+10 各 -1」递减，最低 10
	@Override
	public int STRReq(int lvl) {
		int dec = (int)(Math.sqrt(8 * Math.max(0, lvl) + 1) - 1) / 2;
		return Math.max(10, baseStr() - dec);
	}

	/**
	 * 链伤害掷点：只取面板区间（不走 MeleeWeapon 的 augment 折算与额外力量）。
	 * Hero.damageRoll 对 ChainGun 返回本掷点 + 50% 攻击力增幅（其余形态百分比等不叠加），命中类效果照常生效。
	 */
	@Override
	public int damageRoll(Char owner) {
		return Random.NormalIntRange(min(), max());
	}

	// 电磁枪不属于近战武器（远程特殊武器，图鉴与灵能弓同列）：详情页不写「近战武器」、不显示额外力量加成
	@Override
	protected boolean nonMelee() {
		return true;
	}

	// 决斗家武技未实装：隐藏武技按钮，避免 NO TEXT FOUND / 点击无反应（口径同盈能火炮）
	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	//盘龙决口径：近战+发射魔弹的混合武器（含聚合轨道炮等子类），不属于纯近战
	@Override
	public boolean isPureMelee() {
		return false;
	}

	// ==================== 发射 / 链接 ====================

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_FIRE);
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_FIRE;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (!action.equals(AC_FIRE)) {
			return;
		}
		if (!isEquipped(hero)) {
			GLog.w("需要先装备" + name());
			return;
		}
		curUser = hero;
		curItem = this;
		GameScene.selectCell(fireSelector);
	}

	protected CellSelector.Listener fireSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer cell) {
			if (cell != null && curItem instanceof ChainGun && curUser != null) {
				((ChainGun) curItem).fireLink(curUser, cell);
			}
		}

		@Override
		public String prompt() {
			return "选择链接目标（" + linkRange() + " 格内可见的敌人）";
		}
	};

	/** 建立闪电链：选中的必须是链接范围内、可见、存活的敌人。 */
	public void fireLink(Hero hero, int cell) {
		Char main = Actor.findChar(cell);
		if (main == null || !main.isAlive() || main.alignment != Char.Alignment.ENEMY) {
			GLog.w("闪电链只能链接敌人");
			return;
		}
		if (Dungeon.level.distance(hero.pos, cell) > linkRange() || !Dungeon.level.heroFOV[cell]) {
			GLog.w("目标超出链接范围（" + linkRange() + " 格）或不可见");
			return;
		}

		// 重新发射 = 换目标：先断掉旧链
		Buff.detach(hero, ChainLink.class);

		ChainLink link = Buff.affect(hero, ChainLink.class);
		link.bind(this);
		link.mainId = main.id();
		link.chainIds.clear();
		for (Char ch : chainCandidates(hero, main)) {
			link.chainIds.add(ch.id());
		}
		link.showFx();

		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING, 0.6f);
		GLog.i("闪电链已链接 " + main.name());

		hero.spendAndNext(1f);
	}

	/** 连锁目标：主目标 chainRadius() 格内（含斜角）最近的至多 chainMax() 个敌人；建立时锁定。 */
	protected ArrayList<Char> chainCandidates(Hero hero, Char main) {
		ArrayList<Char> out = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch == main || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) {
				continue;
			}
			if (Dungeon.level.distance(main.pos, ch.pos) <= chainRadius()) {
				out.add(ch);
			}
		}
		out.sort((a, b) -> Dungeon.level.distance(main.pos, a.pos) - Dungeon.level.distance(main.pos, b.pos));
		while (out.size() > chainMax()) {
			out.remove(out.size() - 1);
		}
		return out;
	}

	/**
	 * 每回合结算链接命中（可被子类包住整轮命中）。
	 * 默认：对每个仍存活的目标走一次 attackSegment（完整命中判定，不消耗回合）。
	 */
	protected void onLinkTick(Hero hero, ArrayList<Char> hit) {
		for (Char ch : hit) {
			if (ch.isAlive()) {
				// 完整「额外攻击段」：命中判定 / 暴击 / 命中类词条与传奇天赋全部生效，不消耗回合
				hero.attackSegment(ch, 1f, 0f, 1f);
			}
		}
	}

	/**
	 * 常亮闪电链：英雄 → 主目标 → 已锁定目标之间各一条电弧。
	 * <p>
	 * 链未断开时每帧按双方当前位置重画（Arc.update 每帧抖动中点 ⇒ 电弧一直在噼啪闪），
	 * 不再走 Lightning 那个 0.3 秒就消失的一次性特效。节点数变化（目标死亡/离场）时重建弧线。
	 */
	public static class ChainFx extends Group {

		private final Hero hero;
		private final int color;
		private final ArrayList<Integer> ids = new ArrayList<>();
		private final ArrayList<Lightning.Arc> arcs = new ArrayList<>();

		public ChainFx( Hero hero, int color, ArrayList<Integer> ids ) {
			this.hero = hero;
			this.color = color;
			this.ids.addAll( ids );
		}

		/** 存活且在场的节点：英雄 + 仍存在的目标 */
		private ArrayList<Char> nodes() {
			ArrayList<Char> out = new ArrayList<>();
			if (hero.sprite == null) {
				return out;
			}
			out.add( hero );
			for (int id : ids) {
				Actor a = Actor.findById( id );
				if (a instanceof Char && ((Char) a).isAlive() && ((Char) a).sprite != null) {
					out.add( (Char) a );
				}
			}
			return out;
		}

		private void clearArcs() {
			for (Lightning.Arc arc : arcs) {
				arc.killAndErase();
			}
			arcs.clear();
		}

		@Override
		public void update() {
			ArrayList<Char> nodes = nodes();
			if (nodes.size() < 2) {
				clearArcs();
				return;
			}
			if (arcs.size() == nodes.size() - 1) {
				//人数没变：只把端点挪到当前位置
				for (int i = 0; i < arcs.size(); i++) {
					arcs.get( i ).retarget( nodes.get( i ).sprite.center(), nodes.get( i + 1 ).sprite.center() );
				}
			} else {
				clearArcs();
				for (int i = 1; i < nodes.size(); i++) {
					Lightning.Arc arc = new Lightning.Arc( nodes.get( i - 1 ).sprite.center(), nodes.get( i ).sprite.center() );
					arc.tint( color );
					add( arc );
					arcs.add( arc );
				}
			}
			super.update();
		}

		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}

	// ==================== 链接状态（英雄侧 Buff） ====================

	/**
	 * 闪电链：挂在英雄身上，每回合结算一次链伤害。
	 * 只在「武器仍装备中 + 英雄未被控制 + 主目标仍在链接范围内且可见」时继续；否则整条链断开。
	 */
	public static class ChainLink extends Buff {

		/** 建立链接的那把枪的类名（存档只存名字；恢复后按手上装备重新绑定实例） */
		public String gunClass;
		/** 当前生效的枪实例（每次 act 从装备槽重新绑定，避免读档后实例不一致） */
		private ChainGun gun;
		public int mainId = -1;
		/** 建立时锁定的连锁目标 id（不含主目标） */
		public ArrayList<Integer> chainIds = new ArrayList<>();
		/** 常亮电弧（不进存档；换场景后由 showFx 重建） */
		private ChainFx fx;

		{
			type = buffType.POSITIVE;
		}

		public void bind(ChainGun gun) {
			this.gun = gun;
			this.gunClass = gun.getClass().getName();
		}

		/** 手上（主手或副手）的电磁枪；换枪 / 卸下 / 读档后按类名重新绑定，类名不一致视为换枪 → 断链 */
		private ChainGun equipped(Hero hero) {
			ChainGun eq = null;
			if (hero.belongings.weapon() instanceof ChainGun) {
				eq = (ChainGun) hero.belongings.weapon();
			} else if (hero.belongings.secondWep() instanceof ChainGun) {
				eq = (ChainGun) hero.belongings.secondWep();
			}
			if (eq == null || gunClass == null || !eq.getClass().getName().equals(gunClass)) {
				return null;
			}
			gun = eq;
			return eq;
		}

		/** 建/复用常亮电弧：场景没变就沿用它，换层后组已销毁则重建 */
		public void showFx() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || hero.sprite == null || hero.sprite.parent == null || gun == null) {
				return;
			}
			if (fx != null && fx.parent != null) {
				return;
			}
			ArrayList<Integer> ids = new ArrayList<>();
			ids.add( mainId );
			ids.addAll( chainIds );
			fx = new ChainFx( hero, gun.fxColor(), ids );
			hero.sprite.parent.addToFront( fx );
		}

		private void removeFx() {
			if (fx != null) {
				fx.killAndErase();
				fx = null;
			}
		}

		@Override
		public void detach() {
			removeFx();
			super.detach();
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || equipped(hero) == null) {
				detach();
				return true;
			}
			// 自身被控制 → 断链
			if (hero.buff(Paralysis.class) != null || hero.buff(Frost.class) != null
					|| hero.buff(Vertigo.class) != null || hero.buff(Roots.class) != null) {
				detach();
				return true;
			}

			Char main = resolve(mainId);
			if (!linked(hero, main)) {
				detach();
				return true;
			}

			ArrayList<Char> hit = new ArrayList<>();
			hit.add(main);
			for (int id : chainIds) {
				Char ch = resolve(id);
				// 连锁目标：建立时锁定名单，死亡/不再是敌人的跳过（不补位）
				if (ch != null && ch != main && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY) {
					hit.add(ch);
				}
			}

			//电弧常亮：每回合确认一次（换层/被清掉时自愈），不再是每回合闪一下
			showFx();
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING, 0.35f);

			// 子类可在此包住整轮链接命中（聚合电磁枪：满充能时本轮每个被命中的目标都吃一次爆发）
			gun.onLinkTick(hero, hit);

			// 主目标被这一跳打死 → 整条链断开
			if (!main.isAlive()) {
				detach();
				return true;
			}

			spend(TICK);
			return true;
		}

		/** 维持条件：存活 / 敌对 / 链接范围内 / 可见 */
		private boolean linked(Hero hero, Char ch) {
			return ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
					&& Dungeon.level.distance(hero.pos, ch.pos) <= gun.linkRange()
					&& Dungeon.level.heroFOV[ch.pos];
		}

		private Char resolve(int id) {
			Actor a = Actor.findById(id);
			return a instanceof Char ? (Char) a : null;
		}

		@Override
		public int icon() {
			return BuffIndicator.LIGHT;
		}

		private static final String GUN_CLASS = "gun_class";
		private static final String MAIN_ID = "main_id";
		private static final String CHAIN_IDS = "chain_ids";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(GUN_CLASS, gunClass);
			bundle.put(MAIN_ID, mainId);
			int[] ids = new int[chainIds.size()];
			for (int i = 0; i < ids.length; i++) {
				ids[i] = chainIds.get(i);
			}
			bundle.put(CHAIN_IDS, ids);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			gunClass = bundle.getString(GUN_CLASS);
			mainId = bundle.getInt(MAIN_ID);
			chainIds.clear();
			for (int id : bundle.getIntArray(CHAIN_IDS)) {
				chainIds.add(id);
			}
		}
	}
}

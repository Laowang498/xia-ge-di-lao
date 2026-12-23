/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全能词典（OmnipotentDictionary）：
 *  由「新华字典 + 超级卷轴」在炼金釜中熔铸而成（20 炼金能量）。
 *
 *  使用（三级窗口）：
 *   1) 选物（GameScene.selectItem）：武器 / 护甲 / 法杖 / 神器，且已鉴定、**且已有≥1条词条**
 *      （本词典只做「替换」，不提供「添加」——目标无词条时不可选）；
 *   2) 二级窗口列出目标**现有**词条，选中一条（=要顶替掉的那条）；
 *   3) 三级窗口列出「词条池里的可替换词条」（**排除目标当前全部词条种类**，数值已预掷、所见即所得），
 *      由玩家**自己挑**一条生效。
 *  每本可用 5 次（玩家口径 2026-11-01）：每次消耗 1 回合并扣 1 次，名字后跟当前剩余次数；
 *  次数见底才真正消耗掉这一本（叠堆里还有下一本则重新充满 5 次）。
 *
 *  词条池 / 数值口径与「新华字典重随」完全一致（神器走神器口径、法杖走法杖口径），
 *  候选构建见 {@link #candidates}（复用 AffixRoller.poolFor / prepareCandidates / rollValue）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOmnipotentDictionary;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;
import java.util.EnumSet;

public class OmnipotentDictionary extends Item {

	{
		image = ItemSpriteSheet.OMNIPOTENT_DICT;

		stackable = true;

		defaultAction = AC_USE;
	}

	public static final String AC_USE = "USE";

	/** 每本词典可用次数（玩家口径 2026-11-01：一本 5 次）。 */
	public static final int USES = 5;

	/** 当前这本剩余次数；归零时才消耗一本，叠堆里还有下一本就重新充满。 */
	private int usesLeft = USES;

	@Override
	public String name() {
		return super.name() + "(" + Math.max(0, usesLeft) + ")";
	}

	//*************************** 使用次数持久化 ***************************

	private static final String USES_LEFT = "uses_left";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES_LEFT, usesLeft );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		super.restoreFromBundle( bundle );
		usesLeft = bundle.contains( USES_LEFT ) ? bundle.getInt( USES_LEFT ) : USES;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_USE)) {
			curUser = hero;
			//一级：选物；二级：由 WndOmnipotentDictionary 列出词条供顶替
			GameScene.selectItem(new WndOmnipotentDictionary.Selector(this));
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//售出价
	@Override
	public int value() {
		return 400;
	}

	/** 词典可作用的目标：与新华字典一致（武器 / 护甲 / 法杖 / 神器）。 */
	public static boolean isApplicable(Item item) {
		if (item == null) return false;
		return item instanceof Weapon || item instanceof Armor
				|| item instanceof Wand || item instanceof Artifact;
	}

	/** 目标是否已有≥1条词条（本词典只做替换，空词条目标不可选）。 */
	public static boolean hasAffix(Item item) {
		return item != null && item.hasAffixes() && !item.affixes().isEmpty();
	}

	/**
	 * 可替换词条候选（含**预掷数值**，供二级选择窗逐条列出、玩家自己挑）。
	 * 候选池口径与新华字典「整体重随」一致：词条池去掉目标当前全部词条种类（避免种类重复）；
	 * 池被占满时退化为仅去掉被替换的那一条；权重/稀有/互斥走 AffixRoller.prepareCandidates；
	 * 数值按阶数预掷（神器走神器口径），选择即生效——所见即所得。
	 */
	public static class Candidate {
		public final Affix affix;
		public final int value;
		Candidate( Affix affix, int value ){
			this.affix = affix;
			this.value = value;
		}
	}

	/** 列出目标上可顶替 old 的全部候选词条（每种一次，数值已预掷）；无候选返回空表。 */
	public static ArrayList<Candidate> candidates( Item item, Affix old ) {
		ArrayList<Candidate> list = new ArrayList<>();
		if (item == null || old == null || !item.hasAffixes()) return list;

		boolean artifact = item instanceof Artifact;
		int tier = AffixRoller.tierOf(item);
		if (!artifact && tier <= 0) return list;

		EnumSet<Affix> pool = AffixRoller.poolFor(item);
		if (pool == null || pool.isEmpty()) return list;

		//候选 = 池 - 目标当前全部词条种类
		ArrayList<Affix> cand = new ArrayList<>(pool);
		for (int[] a : item.affixes()) {
			Affix ex = Affix.byId(a[0]);
			if (ex != null) cand.remove(ex);
		}
		//池被占满时退而求其次：仅排除被替换的那一条
		if (cand.isEmpty()) {
			cand = new ArrayList<>(pool);
			cand.remove(old);
		}
		AffixRoller.prepareCandidates(item, cand);
		if (cand.isEmpty()) return list;

		//去重：prepareCandidates 会因权重把部分词条重复入列（如斧类破甲×3）；选择窗每种只需一条
		ArrayList<Affix> unique = new ArrayList<>();
		for (Affix af : cand) {
			if (!unique.contains(af)) unique.add(af);
		}

		for (Affix af : unique) {
			int value = artifact ? AffixRoller.rollArtifactValue(af) : AffixRoller.rollValue(af, tier);
			list.add(new Candidate(af, value));
		}
		return list;
	}

	/**
	 * 就地把目标上的 old 词条替换为指定词条 + 指定数值（槽位数不变）。
	 * 与新华字典重随共用同一套「就地改写 + 投掷物耐久同步」口径。
	 */
	public static boolean applyCandidate( Item item, Affix old, Affix fresh, int value ) {
		if (item == null || old == null || fresh == null || !item.hasAffixes()) return false;
		for (int[] a : item.affixes()) {
			if (a[0] == old.id()) {
				a[0] = fresh.id();
				a[1] = value;
				//投掷物额外耐久：新词条为耐久时同步扩展上限
				if (fresh == Affix.THROW_DURABILITY && item instanceof MissileWeapon && value > 0) {
					((MissileWeapon) item).extendDurabilityByAffix(value);
				}
				Item.updateQuickslot();
				return true;
			}
		}
		return false;
	}

	/**
	 * 使用后消耗 1 件（数量−1，减到 0 从背包移除）并结算 1 回合。
	 * 注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 不做事。
	 */
	public void consumeOne(Hero hero) {
		if (hero == null) hero = Dungeon.hero;
		if (hero == null) return;

		//一本 5 次：次数没见底就只扣次数；见底了才消耗这一本，叠堆还有下一本就重新充满
		usesLeft--;
		if (usesLeft <= 0) {
			if (quantity() > 1) {
				quantity(quantity() - 1);
				usesLeft = USES;
			} else {
				usesLeft = 0;
				detach(hero.belongings.backpack);
			}
		}
		updateQuickslot();

		Sample.INSTANCE.play(Assets.Sounds.ITEM);
		hero.spendAndNext(1f);
	}

	// ==================== 炼金配方：新华字典 + 超级卷轴 + 20能量 → 全能词典 ====================

	/** 固定输入输出配方（不含状态，可用 SimpleRecipe）。 */
	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			inputs = new Class[]{ XinhuaDictionary.class, SuperScroll.class };
			inQuantity = new int[]{ 1, 1 };

			cost = 20;

			output = OmnipotentDictionary.class;
			outQuantity = 1;
		}
	}
}

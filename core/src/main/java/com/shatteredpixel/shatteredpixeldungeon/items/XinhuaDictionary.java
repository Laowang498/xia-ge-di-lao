/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新华字典（XinhuaDictionary）：成就「新华字典」（开启词条挑战并通关）解锁后，
 * 于非 BOSS 层 2% 概率随机刷出的稀有消耗品。
 *
 * 使用（二级窗口，范式同巨魔锻造师「刷新词条」）：
 *   1) 选物（GameScene.selectItem）：武器 / 护甲 / 法杖 / 神器，且已鉴定
 *      （法杖走法杖口径：无阶数、按升级等级掷值、独立魔杖池；神器走神器口径：无阶数、专属词条池）；
 *   2) 若目标仍有词条空位（< maxCountFor()）→ 直接随机添加 1 条词条（D10）；
 *      若目标词条已满 → 打开 WndXinhuaDictionary 列出其词条，选中后整体重随该条（D9）。
 * 使用消耗 1 件 + 1 回合（D11）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndXinhuaDictionary;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumSet;

public class XinhuaDictionary extends Item {

	{
		image = ItemSpriteSheet.XINHUA_DICT;

		stackable = true;

		defaultAction = AC_USE;

		bones = true;
	}

	public static final String AC_USE = "USE";

	/** 普通层全层随机空位的生成概率（用户设定 2%）。 */
	public static final float SPAWN_CHANCE = 0.02f;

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
			//一级：选物；二级：满词条时由 WndXinhuaDictionary 列出词条
			GameScene.selectItem(new WndXinhuaDictionary.Selector(this));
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
		return 300;
	}

	/**
	 * 字典可作用的目标：武器 / 护甲 / 法杖 / 神器。
	 * 2026-10-10 修复：补充法杖（纯魔杖 Wand；法师之杖/黑暗权杖是武器子类本已覆盖）——
	 * 词条系统的法杖口径（独立魔杖池 / 上限4 / 按升级等级掷值）早已就绪，仅此处漏了入口。
	 * 神器词条与生成、巨魔锻造师口径一致（BUG 158）。
	 */
	public static boolean isApplicable(Item item) {
		if (item == null) return false;
		return item instanceof Weapon || item instanceof Armor
				|| item instanceof Wand || item instanceof Artifact;
	}

	/** 目标是否仍有词条空位（数量上限见 AffixRoller.maxCountFor()：普通 5 / 第 6 词条 6；法杖 4；神器 3）。 */
	public static boolean hasRoom(Item item) {
		if (item == null) return false;
		int count = item.hasAffixes() ? item.affixes().size() : 0;
		return count < AffixRoller.maxCountFor(item);
	}

	/**
	 * 整体重随：用「全新种类 + 新数值」替换被选中的那条词条（D9）。
	 * - 候选池 = AffixRoller.poolFor(item) 去掉目标当前全部词缀种类（含被替换者）→ 保证种类不重复；
	 * - 极端情况下（池被占满）退化为仅排除被替换的那一条；
	 * - 数值按目标阶数走 AffixRoller.rollValue（非负模型）；
	 * - 就地改写该条的 [编号, 数值]，槽位数不变。
	 *
	 * @return 是否发生替换（成功 true）
	 */
	public static boolean rerollAffixKind(Item item, Affix old) {
		if (item == null || old == null || !item.hasAffixes()) return false;
		//神器无阶数：走神器口径（专属词条不减半；普通词条仅减最大值）
		boolean artifact = item instanceof Artifact;
		int tier = AffixRoller.tierOf(item);
		if (!artifact && tier <= 0) return false;

		EnumSet<Affix> pool = AffixRoller.poolFor(item);
		if (pool == null || pool.isEmpty()) return false;

		//候选 = 池 - 目标当前全部词缀种类
		ArrayList<Affix> candidates = new ArrayList<>(pool);
		for (int[] a : item.affixes()) {
			Affix ex = Affix.byId(a[0]);
			if (ex != null) candidates.remove(ex);
		}
		//池被占满时退而求其次：仅排除被替换的那一条
		if (candidates.isEmpty()) {
			candidates = new ArrayList<>(pool);
			candidates.remove(old);
		}
		//权重/稀有/互斥统一后处理（斧类破甲×3、剑类破盾30%、投掷物穿透30%、破甲↔穿甲互斥）
		AffixRoller.prepareCandidates(item, candidates);
		if (candidates.isEmpty()) return false;

		Affix fresh = candidates.get(Random.Int(candidates.size()));
		int value = artifact ? AffixRoller.rollArtifactValue(fresh) : AffixRoller.rollValue(fresh, tier);

		//就地替换该条（槽位数不变）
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
	 * 使用后消耗 1 件（数量−1，减到 0 从背包移除）并结算 1 回合（D11）。
	 * 注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 不做事（BUG 056 教训）。
	 */
	public void consumeOne(Hero hero) {
		if (hero == null) hero = Dungeon.hero;
		if (hero == null) return;

		if (quantity() > 1) {
			quantity(quantity() - 1);
			updateQuickslot();
		} else {
			detach(hero.belongings.backpack);
		}

		Sample.INSTANCE.play(Assets.Sounds.ITEM);
		hero.spendAndNext(1f);
	}

	/**
	 * 每层开局尝试生成新华字典：
	 * 未解锁 / BOSS 层 / 非主分支 / 深度 ≤0 → 跳过；否则 2% 概率在全层随机空格掉落 1 本。
	 * 由 Level.create() 在关卡创建末尾调用（此时 RNG 已锁定为当前深度种子，跨存档固定）。
	 */
	public static void trySpawnOnLevel( Level level ) {
		if (level == null) return;
		//地牢之弈：棋盘上不生成随机掉落（2026-10-29）。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return;
		if (!MetaProgress.isXinhuaDictUnlocked()) return;
		if (Dungeon.bossLevel() || Dungeon.branch != 0 || Dungeon.depth <= 0) return;
		if (Random.Float() >= SPAWN_CHANCE) return;

		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < level.length(); i++) {
			if (level.insideMap( i )
					&& level.passable[i]
					&& !level.pit[i]
					&& level.findMob( i ) == null
					&& level.heaps.get( i ) == null) {
				cells.add( i );
			}
		}
		if (cells.isEmpty()) return;

		level.drop( new XinhuaDictionary(), cells.remove( Random.Int( cells.size() ) ) );
	}
}
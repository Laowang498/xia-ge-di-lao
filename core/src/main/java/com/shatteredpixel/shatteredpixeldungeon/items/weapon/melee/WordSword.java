/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词缀之剑（WordSword）：成就「新华字典」（开启词条挑战并通关）解锁后，
 * 于 BOSS 层入口 3% 概率随机空位刷出的 6 阶近战武器。
 *
 * - 基础伤害 3~20；每升 1 级 +1 min / +3 max；
 * - 力量需求 = max(10, 15 - ⌈lvl/2⌉)（+0→15、+1→14、+2→14、+3→13、+4→13…，下限 10）；
 * - 出生即固定携带 6 条互不重复词缀（池 = AffixRoller.poolFor：近战武器池，普通非负数值模型；
 *   不受词条挑战开关影响，也不进入负数模式；词条模式下每条词条必定取理论最高值）；
 * - 生成/升级不产生诅咒，也不带随机附魔（D5）；不进普通武器随机池（D7）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumSet;

public class WordSword extends MeleeWeapon {

	/** 固定词缀条数（D4：6 条互不重复）。 */
	public static final int AFFIX_COUNT = 6;

	/** BOSS 层入口附近的生成概率（用户设定 3%）。 */
	public static final float SPAWN_CHANCE = 0.03f;

	{
		image = ItemSpriteSheet.WORD_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 6;
	}

	/** 出生即固定掷 6 条词缀。 */
	public WordSword() {
		super();
		rollSixAffixes(this);
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//伤害：基础 3~20，每升 1 级 +1 min / +3 max
	@Override
	public int min(int lvl) {
		return 3 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 20 + 3 * lvl;
	}

	//力量需求：max(10, 15 - ⌈lvl/2⌉)（用户裁决：+0→15、+1→14、+2→14、+3→13、+4→13…，下限 10）
	@Override
	public int STRReq(int lvl) {
		return Math.max(10, 15 - (lvl + 1) / 2);
	}

	//升级仅提升等级与伤害/力量，不产生诅咒与随机附魔（D5）
	@Override
	public Item upgrade() {
		return upgrade(false);
	}

	/**
	 * 固定为一件物品掷 6 条互不重复的词缀（普通非负数值模型）。
	 * 池取自 AffixRoller.poolFor(近战武器池)；池不足 6 条时按可用数量尽力而为（不崩溃）。
	 * 词条模式（Challenges.AFFIX_CHALLENGE）下每条词条必定取理论最高值（用户设定 2026-11-11）；
	 * 普通模式仍按阶数概率正常掷点。
	 */
	public static void rollSixAffixes(Item item){
		if (item == null) return;
		EnumSet<Affix> pool = AffixRoller.poolFor(item);
		if (pool == null || pool.isEmpty()) return;

		boolean maxRoll = Dungeon.isChallenged(com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE);
		ArrayList<Affix> candidates = new ArrayList<>(pool);
		int count = Math.min(AFFIX_COUNT, candidates.size());
		for (int i = 0; i < count; i++){
			Affix affix = candidates.remove(Random.Int(candidates.size()));
			int value = maxRoll ? AffixRoller.maxValue(affix) : AffixRoller.rollValue(affix, 6);
			item.addAffix(affix.id(), value);
		}
	}

	/**
	 * 每层开局尝试生成词缀之剑：
	 * 未解锁 / 非 BOSS 层 → 跳过；否则 3% 概率在入口附近（PathFinder 距离 ≤3）的空格掉落 1 把。
	 * 由 Level.create() 在关卡创建末尾调用（此时 RNG 已锁定为当前深度种子，跨存档固定）。
	 */
	public static void trySpawnOnLevel( Level level ) {
		if (level == null) return;
		//地牢之弈：棋盘上不生成随机掉落（2026-10-29）。
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return;
		if (!MetaProgress.isWordSwordUnlocked()) return;
		if (!Dungeon.bossLevel()) return;
		if (Random.Float() >= SPAWN_CHANCE) return;

		int entrance = level.entrance();
		PathFinder.buildDistanceMap( entrance, BArray.not( level.solid, null ), 3 );
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < PathFinder.distance.length; i++) {
			if (PathFinder.distance[i] < Integer.MAX_VALUE
					&& level.insideMap( i )
					&& level.passable[i]
					&& !level.pit[i]
					&& level.findMob( i ) == null
					&& level.heaps.get( i ) == null) {
				cells.add( i );
			}
		}
		if (cells.isEmpty()) return;

		level.drop( new WordSword(), cells.remove( Random.Int( cells.size() ) ) );
	}
}
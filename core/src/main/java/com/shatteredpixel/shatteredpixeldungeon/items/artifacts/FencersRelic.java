/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑姬的遗物（决斗家专属神器，仅金宝箱中以低概率出现）：
 * - 被动神器，携带即生效（无需主动按钮）
 * - 每 20 - 2×等级 回合自动揭露英雄 4 格内可见单位的破绽（至多 3 只，持续 5 回合）
 * - 揭露单位数 = min(1+等级, 3)
 * - 按揭露次数自然升级：need = 3 + 2×等级
 * - 同时使夺命余势的治疗效果翻倍（每回合 2 点）
 * - 物品信息窗口仅显示一句话；完整技能说明仅在图鉴中展示（codexInfo）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class FencersRelic extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_FENCERS_RELIC;

		levelCap = 10;

		unique = true;
		bones = false;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new RelicTick();
	}

	@Override
	public String info() {
		//物品信息窗口：仅一句话描述（技能说明只显示在图鉴中）
		String info = Messages.get(this, "desc");
		//词条挑战：鉴定后追加词条行（与武器/护甲/其它神器口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		return info;
	}

	/** 图鉴完整说明：一句话描述 + 技能说明（仅在物品图鉴中显示）。 */
	public String codexInfo() {
		return info() + "\n\n" + Messages.get(this, "codex");
	}

	/** 揭露计数：每次成功揭露 count 个单位的破绽时累加经验并尝试升级。 */
	public void onReveal(int count) {
		exp += count;
		tryLevelUp();
	}

	/** 升级：need = 3 + 2×等级（仿水晶球）。 */
	private void tryLevelUp() {
		if (level() >= levelCap) return;
		int need = 3 + 2 * level();
		if (exp >= need) {
			exp -= need;
			upgrade();
			GLog.p(Messages.get(this, "levelup", level()));
			updateQuickslot();
		}
	}

	/** 剑姬的遗物生成判定：仅决斗家职业 10% 概率（金宝箱 / 水晶宝库共用）。 */
	public static boolean shouldRollForHero() {
		return Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.DUELIST
				&& Random.Float() < 0.1f;
	}

	/**
	 * 被动冷却 BUFF：挂在英雄身上，每回合递减；归零时自动揭露 4 格内可见破绽。
	 * 冷却 = max(2, 20 - 2×等级)；目标数 = min(1+等级, 3)。
	 */
	public class RelicTick extends ArtifactBuff {

		private int left = 0; //剩余冷却回合数，<=0 则本回合结算

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			//未装备时自动移除
			if (!(target instanceof Hero)){
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			FencersRelic relic = hero.belongings.getItem(FencersRelic.class);
			if (relic == null || !relic.isEquipped(hero)){
				detach();
				return true;
			}

			if (left <= 0){
				DuelistTalentFuncs.relicReveal(hero, relic);
				left = Math.max(2, 20 - 2 * relic.level());
			} else {
				left--;
			}

			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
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
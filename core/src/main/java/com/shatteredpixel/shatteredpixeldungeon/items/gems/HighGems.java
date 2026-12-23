package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public final class HighGems {

	private HighGems() {}

	public static class PrismGem extends Gem {
		{ image = ItemSpriteSheet.GEM_PRISM; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0xFF70A6; }
		@Override public String gemKey() { return "prism"; }
		@Override public boolean isActiveGem() { return true; }
		@Override public int activeCooldown() { return 60; }
		@Override public String activeActionName() { return msg("ac_prism", "棱镜射线"); }
		@Override public String effectDesc(int lv, boolean cursed) {
			int min = lv == 1 ? 3 : (lv == 2 ? 4 : 5);
			int max = lv == 1 ? 6 : (lv == 2 ? 7 : 8);
			return cursed
					? "诅咒扭曲，改为释放一道随机咒语。"
					: "向可见敌人发射彩虹光束，造成3段 " + min + "~" + max + " 随机元素伤害。";
		}
	}

	public static class JingweiGem extends Gem {
		{ image = ItemSpriteSheet.GEM_JINGWEI; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0x5DADE2; }
		@Override public String gemKey() { return "jingwei"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			return cursed
					? "召唤一只幽影精卫，死亡冷却100回合。"
					: "召唤一只飞行精卫（生命5），不会惊醒沉睡敌人并照亮周围1格迷雾；死亡后45回合自动重新召唤。";
		}
	}

	public static class WoundGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WOUND; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0xB03A2E; }
		@Override public String gemKey() { return "wound"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int stacks = lv == 1 ? 2 : (lv == 2 ? 3 : 4);
			int turns = lv == 1 ? 4 : (lv == 2 ? 6 : 10);
			return cursed
					? "命中时50%概率对自身施加 " + stacks + " 层重伤，持续 " + turns + " 回合。"
					: "命中时50%概率对目标施加 " + stacks + " 层重伤，持续 " + turns + " 回合。";
		}
	}

	public static class WitherGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WITHER; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0x566573; }
		@Override public String gemKey() { return "wither"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 4 : (lv == 2 ? 6 : 8);
			return cursed
					? "目标每有1个负面效果，对其造成的物理与魔法伤害 -" + pct + "%。"
					: "目标每有1个负面效果，对其造成的物理与魔法伤害 +" + pct + "%。";
		}
	}

	public static class BookshelfGem extends Gem {
		{ image = ItemSpriteSheet.GEM_BOOKSHELF; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0xD4AC0D; }
		@Override public String gemKey() { return "bookshelf"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 10 : (lv == 2 ? 15 : 20);
			return cursed
					? "焚毁书架时有" + pct + "%概率烧毁背包中一张随机卷轴。"
					: "焚毁书架时有" + pct + "%概率掉落一张随机卷轴。";
		}
	}

	public static class SupremeCrystalGem extends Gem {
		{ image = ItemSpriteSheet.GEM_SUPREME_CRYSTAL; }
		@Override public Tier gemTier() { return Tier.HIGH; }
		@Override public int gemColor() { return 0xE8DAEF; }
		@Override public String gemKey() { return "supreme_crystal"; }
		@Override public boolean isActiveGem() { return true; }
		@Override public int activeCooldown() { return 250; }
		@Override public String activeActionName() { return msg("ac_supreme", "至臻晶壁"); }
		@Override public boolean canUseInBag() { return true; }
		@Override public void useFromBag(Hero hero) {
			GemActiveSkill.triggerSupreme(hero, this, true);
		}
		@Override public String effectDesc(int lv, boolean cursed) {
			return cursed
					? "诅咒状态下晶壁脆弱且无法有效反弹伤害。"
					: "可在背包直接使用（消耗）或镶嵌后主动释放（250回合冷却）：展开2回合巨大晶壁（生命99999），反弹一切伤害。期间无法对外造成直接伤害，投掷药水会在自身碎裂（卷轴与范围效果仍可波及外部）；结束时驱散周围3格毒气与烟雾。";
		}
	}

	public static class RainbowGem extends Gem {
		{ image = ItemSpriteSheet.GEM_RAINBOW; }
		@Override public Tier gemTier() { return Tier.ULTIMATE; }
		@Override public int gemColor() { return 0xFFFFFF; }
		@Override public String gemKey() { return "rainbow"; }
		@Override public int value() {
			int lv = Math.max(0, Math.min(MAX_LEVEL, level()));
			return lv == 0 ? 150 : (lv == 1 ? 300 : (lv == 2 ? 450 : 600));
		}
		@Override public String effectDesc(int lv, boolean cursed) {
			String s = cursed
					? "终极宝石。诅咒状态下，所有普通宝石的被动增益被大幅压制。"
					: "终极宝石。汇聚全部普通宝石的被动属性加成（随当前等级同步成长）。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：同时激活全部普通宝石的三级追加效果。";
			}
			return s;
		}
	}
}

package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public final class NormalGems {

	private NormalGems() {}

	public static class EmeraldGem extends Gem {
		{ image = ItemSpriteSheet.GEM_EMERALD; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x2ECC71; }
		@Override public String gemKey() { return "emerald"; }
		@Override public int value() {
			int lv = Math.max(0, Math.min(MAX_LEVEL, level()));
			if (lv == 0) return 50;
			if (lv == 1) return 100;
			if (lv == 2) return 150;
			return 200;
		}
		@Override public String effectDesc(int lv, boolean cursed) {
			int hp = lv == 1 ? 5 : (lv == 2 ? 10 : 15);
			String s = cursed
					? "生命上限 -" + hp + "。"
					: "生命上限 +" + hp + "。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：非饥饿且脱战时，每5回合恢复1点生命。";
			}
			s += "\n售价较高（100/150/200）。";
			return s;
		}
	}

	public static class RubyGem extends Gem {
		{ image = ItemSpriteSheet.GEM_RUBY; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xE74C3C; }
		@Override public String gemKey() { return "ruby"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int atk = lv == 1 ? 2 : (lv == 2 ? 3 : 5);
			String s = cursed
					? "攻击伤害 -" + atk + "。"
					: "攻击伤害 +" + atk + "。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：该武器暴击率 +15%。";
			}
			return s;
		}
	}

	public static class SapphireGem extends Gem {
		{ image = ItemSpriteSheet.GEM_SAPPHIRE; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x3498DB; }
		@Override public String gemKey() { return "sapphire"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int cd = lv == 1 ? 3 : (lv == 2 ? 5 : 8);
			String s = cursed
					? "主动技能与神器充能冷却延长 " + cd + " 回合。"
					: "主动技能冷却 -" + cd + " 回合（最低1回合），或缩短神器充能冷却。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：释放武器技能时返还10%冷却（不可叠加）。";
			}
			return s;
		}
	}

	public static class TopazGem extends Gem {
		{ image = ItemSpriteSheet.GEM_TOPAZ; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xF1C40F; }
		@Override public String gemKey() { return "topaz"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int def = lv == 1 ? 1 : (lv == 2 ? 2 : 3);
			String s = cursed
					? "防御力 -" + def + "。"
					: "防御力 +" + def + "。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：脱战3回合后获得最大生命5%的护盾。";
			}
			return s;
		}
	}

	public static class AmethystGem extends Gem {
		{ image = ItemSpriteSheet.GEM_AMETHYST; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x9B59B6; }
		@Override public String gemKey() { return "amethyst"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int min = lv == 1 ? 1 : (lv == 2 ? 2 : 3);
			int max = lv == 1 ? 3 : (lv == 2 ? 5 : 7);
			String s = cursed
					? "魔法伤害 -" + min + "~" + max + "。"
					: "魔法伤害 +" + min + "~" + max + "。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：魔法穿透 +3。";
			}
			return s;
		}
	}

	public static class WhiteGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WHITE; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xECF0F1; }
		@Override public String gemKey() { return "white"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int dmg = lv == 1 ? 2 : (lv == 2 ? 4 : 6);
			int pct = lv == 1 ? 4 : (lv == 2 ? 8 : 12);
			String s = cursed
					? "徒手伤害 -" + dmg + "，徒手吸血与暴击 -" + pct + "%。"
					: "徒手伤害 +" + dmg + "，徒手吸血与暴击 +" + pct + "%。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：徒手攻击无视15%防御与20%物理抗性。";
			}
			return s;
		}
	}

	public static class OrangeGem extends Gem {
		{ image = ItemSpriteSheet.GEM_ORANGE; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xE67E22; }
		@Override public String gemKey() { return "orange"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 2 : (lv == 2 ? 3 : 4);
			String s = cursed
					? "高阶装备掉落率 -" + pct + "%。"
					: "高阶装备掉落率 +" + pct + "%。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：提升高等级宝石掉落概率。";
			}
			return s;
		}
	}

	public static class WaterGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WATER; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x5DADE2; }
		@Override public String gemKey() { return "water"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int block = lv == 1 ? 8 : (lv == 2 ? 12 : 18);
			return cursed
					? "位于水面时受到的物理伤害额外增加，最高 +" + block + "。"
					: "位于水面且受到至少10点实际物理伤害时，抵消最多 " + block + " 点伤害并蒸发脚下积水。";
		}
	}

	public static class WindGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WIND; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xA3E4D7; }
		@Override public String gemKey() { return "wind"; }
		@Override public boolean isActiveGem() { return true; }
		@Override public int activeCooldown() { return 125; }
		@Override public String activeActionName() { return msg("ac_wind", "旋风吹飞"); }
		@Override public String effectDesc(int lv, boolean cursed) {
			int turns = lv == 1 ? 5 : (lv == 2 ? 7 : 9);
			String s = cursed
					? "旋风失控，将自己卷飞 " + turns + " 回合。"
					: "选择一名可见单位（含自身），以旋风吹飞 " + turns + " 回合；期间脱离战斗、不可选中且飞行定身（首领与免疫单位无效）。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：落地后2回合内攻击与移动速度 +25%。";
			}
			return s;
		}
	}

	public static class FireGem extends Gem {
		{ image = ItemSpriteSheet.GEM_FIRE; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xFF5722; }
		@Override public String gemKey() { return "fire"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 8 : (lv == 2 ? 10 : 12);
			String s = cursed
					? "攻击时有" + pct + "%概率反噬自身并引发灼烧。"
					: "将 " + pct + "% 武器伤害转化为火焰伤害。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：命中15%概率附加3回合燃烧。";
			}
			return s;
		}
	}

	public static class PoisonGem extends Gem {
		{ image = ItemSpriteSheet.GEM_POISON; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x8E44AD; }
		@Override public String gemKey() { return "poison"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 12 : (lv == 2 ? 15 : 20);
			String s = cursed
					? "攻击时有" + pct + "%概率令自身中毒。"
					: "将 " + pct + "% 武器伤害转化为剧毒伤害；对中毒目标改为真实伤害。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：命中25%概率附加3回合中毒。";
			}
			return s;
		}
	}

	public static class GoldGem extends Gem {
		{ image = ItemSpriteSheet.GEM_GOLD; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xF39C12; }
		@Override public String gemKey() { return "gold"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int min = lv == 1 ? 5 : (lv == 2 ? 10 : 15);
			int max = lv == 1 ? 10 : (lv == 2 ? 20 : 30);
			String s = cursed
					? "击杀敌人时50%概率损失 " + min + "~" + max + " 金币。"
					: "击杀敌人时50%概率额外掉落 " + min + "~" + max + " 金币。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：3回合内的下一次近战命中附加掉落金币50%的真实伤害。";
			}
			return s;
		}
	}

	public static class WoodGem extends Gem {
		{ image = ItemSpriteSheet.GEM_WOOD; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x27AE60; }
		@Override public String gemKey() { return "wood"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			String s = cursed
					? "进入新楼层时，所有召唤物生命上限永久 -10。"
					: "进入新楼层时，所有召唤物生命上限永久 +10。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：召唤物进入战斗时获得4回合树肤。";
			}
			return s;
		}
	}

	public static class EarthGem extends Gem {
		{ image = ItemSpriteSheet.GEM_EARTH; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xA0522D; }
		@Override public String gemKey() { return "earth"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int interval = lv == 1 ? 40 : (lv == 2 ? 30 : 20);
			int dMin = 4 + 3 * lv;
			int dMax = 10 + 6 * lv;
			return cursed
					? "在地面时会碎裂岩屑，受到远程伤害小幅增加。"
					: "在地面时每 " + interval + " 回合凝聚1枚浮石；受远程攻击时消耗浮石格挡伤害或反击造成 " + dMin + "~" + dMax + " 物理伤害。";
		}
	}

	public static class BloodGem extends Gem {
		{ image = ItemSpriteSheet.GEM_BLOOD; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xC0392B; }
		@Override public String gemKey() { return "blood"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int pct = lv == 1 ? 5 : (lv == 2 ? 7 : 9);
			String s = cursed
					? "攻击反噬，损失相当于伤害 " + pct + "% 的生命。"
					: "吸血 +" + pct + "%。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：吸血冷却限制 -5 回合。";
			}
			return s;
		}
	}

	public static class JadeGem extends Gem {
		{ image = ItemSpriteSheet.GEM_JADE; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x1ABC9C; }
		@Override public String gemKey() { return "jade"; }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isActiveGem() { return true; }
		@Override public int activeCooldown() { return 500; }
		@Override public String activeActionName() { return msg("ac_jade", "翡翠调息"); }
		@Override public boolean canUseInBag() { return true; }
		@Override public void useFromBag(Hero hero) {
			GemActiveSkill.triggerJade(hero, this, true);
		}
		@Override public String effectDesc(int lv, boolean cursed) {
			return cursed
					? "不可升级。诅咒状态下调息反噬缓慢流逝生命。"
					: "不可升级。可在背包直接使用（消耗）或镶嵌后主动释放（500回合冷却）：50回合内恢复200点生命，移动时立即中断。";
		}
	}

	public static class PureGoldGem extends Gem {
		{ image = ItemSpriteSheet.GEM_PURE_GOLD; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0xFFD700; }
		@Override public String gemKey() { return "pure_gold"; }
		@Override public boolean isUpgradable() { return false; }
		@Override public boolean isCurseInverted() { return false; }
		@Override public int value() { return 500; }
		@Override public String effectDesc(int lv, boolean cursed) {
			return "不可升级，不受诅咒反噬。携其逃离地牢时额外获得1000营地金币。";
		}
	}

	public static class ChargeCrystalGem extends Gem {
		{ image = ItemSpriteSheet.GEM_CHARGE_CRYSTAL; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x00BCD4; }
		@Override public String gemKey() { return "charge_crystal"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int haste = lv == 1 ? 8 : (lv == 2 ? 9 : 10);
			int healPct = lv == 1 ? 6 : (lv == 2 ? 7 : 9);
			String s = cursed
					? "满层蓄能时触发迟缓并损失少量生命。"
					: "武器造成20点实际伤害或防具减免10点伤害时+1层蓄能；满10层释放急速 " + haste + " 回合，并回复已损失生命的 " + healPct + "%。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：释放时电击所有可见敌人，造成2~4点闪电伤害。";
			}
			return s;
		}
	}

	public static class HerbCrystalGem extends Gem {
		{ image = ItemSpriteSheet.GEM_HERB_CRYSTAL; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x58D68D; }
		@Override public String gemKey() { return "herb_crystal"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int magPct = lv == 1 ? 15 : (lv == 2 ? 20 : 25);
			int sumPct = lv == 1 ? 10 : (lv == 2 ? 15 : 20);
			return cursed
					? "唯一生效。饮用药水后3回合内魔法伤害与召唤物强度小幅下降。"
					: "唯一生效。饮用药水后3回合内，下一次魔法伤害 +" + magPct + "%，或下一个召唤物强度 +" + sumPct + "%。";
		}
	}

	public static class CalmCrystalGem extends Gem {
		{ image = ItemSpriteSheet.GEM_CALM_CRYSTAL; }
		@Override public Tier gemTier() { return Tier.NORMAL; }
		@Override public int gemColor() { return 0x85C1E9; }
		@Override public String gemKey() { return "calm_crystal"; }
		@Override public String effectDesc(int lv, boolean cursed) {
			int cdPct = lv == 1 ? 3 : (lv == 2 ? 5 : 7);
			int evaPct = lv == 1 ? 3 : (lv == 2 ? 5 : 10);
			String s = cursed
					? "武器冷却速度 -" + cdPct + "%，无技能武器闪避率 -" + evaPct + "%。"
					: "技能武器冷却速度 +" + cdPct + "%；无技能武器闪避率 +" + evaPct + "%。";
			if (lv >= 3 && !cursed) {
				s += "\n三级效果：陷入冰冻时立即缩短武器冷却5回合。";
			}
			return s;
		}
	}
}

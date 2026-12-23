package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ChessStats;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 地牢之奕棋子主动/被动技能共用状态集合（2026-12-10）。
 * 均只由棋局内棋子挂载，波末随实体复位或召唤物清理自动清除。
 */
public final class ChessSkillBuffs {

	private ChessSkillBuffs() {
	}

	/** 水晶螃蟹「水晶反射」反弹魔法伤害标记（注册至 AntiMagic.RESISTS，且防止双反射死循环）。 */
	public static class CrystalReflectMagic {}

	/** 冰霜史莱姆 2★+ 寒冰地带魔法伤害标记（注册至 AntiMagic.RESISTS，吃法术增幅与魔抗）。 */
	public static class FrostZoneMagic {}

	static {
		AntiMagic.RESISTS.add(CrystalReflectMagic.class);
		AntiMagic.RESISTS.add(FrostZoneMagic.class);
	}

	/** 豺狼暴徒「愤怒」：攻速 +50%/75%/150% 持续 3/4/5 回合，期间受物理伤害 +20%/15%/10%。 */
	public static class BruteFury extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public float attackSpeedMultiplier() {
			return star >= 3 ? 2.5f : star == 2 ? 1.75f : 1.5f;
		}

		public float physicalDamageTakenMultiplier() {
			return star >= 3 ? 1.10f : star == 2 ? 1.15f : 1.20f;
		}

		@Override
		public int icon() {
			return BuffIndicator.FURY;
		}

		@Override
		public String name() {
			return "愤怒";
		}

		@Override
		public String desc() {
			int spd = star >= 3 ? 150 : star == 2 ? 75 : 50;
			int vuln = star >= 3 ? 10 : star == 2 ? 15 : 20;
			return "攻速提升 " + spd + "%，受到的物理伤害增加 " + vuln + "%。剩余 " + dispTurns() + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}

	/** 全甲暴徒「防御增幅」：防御 +2/4/7 持续 5 回合。 */
	public static class FullArmorDefBoost extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		private int bonus = 2;
		private static final String BONUS = "bonus";

		public void setBonus(int bonus) {
			this.bonus = Math.max(0, bonus);
		}

		public int bonus() {
			return bonus;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public String name() {
			return "防御增幅";
		}

		@Override
		public String desc() {
			return "防御提升 " + bonus + " 点。剩余 " + dispTurns() + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BONUS, bonus);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bonus = Math.max(0, bundle.getInt(BONUS));
		}
	}

	/** 吸血蝙蝠「音速」：攻速 +100%，移速 +50%/100%/300%，持续 3 回合。 */
	public static class BatSonic extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public float attackSpeedMultiplier() {
			return 2f;
		}

		public float moveSpeedMultiplier() {
			return star >= 3 ? 4f : star == 2 ? 2f : 1.5f;
		}

		@Override
		public int icon() {
			return BuffIndicator.HASTE;
		}

		@Override
		public String name() {
			return "音速";
		}

		@Override
		public String desc() {
			int move = star >= 3 ? 300 : star == 2 ? 100 : 50;
			return "攻速 +100%，移速 +" + move + "%。剩余 " + dispTurns() + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}

	/** 吸血蝙蝠「虹吸」：下次攻击治疗自身相当于实际伤害 100%/150%/300% 的血量。 */
	public static class BatSiphon extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public float healRatio() {
			return star >= 3 ? 3.0f : star == 2 ? 1.5f : 1.0f;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.95f, 0.2f, 0.35f);
		}

		@Override
		public String name() {
			return "虹吸";
		}

		@Override
		public String desc() {
			int pct = star >= 3 ? 300 : star == 2 ? 150 : 100;
			return "下次攻击将治疗自身相当于实际伤害 " + pct + "% 的生命。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}

	/** 水晶螃蟹「水晶反射」：2 回合内反弹所受 50% 魔法伤害，自身其余伤害无效。 */
	public static class CrystalReflect extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.PROT_AURA;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.45f, 0.9f, 1f);
		}

		@Override
		public String name() {
			return "水晶反射";
		}

		@Override
		public String desc() {
			return "免疫所受伤害，并将 50% 伤害以魔法伤害反弹给攻击者。剩余 " + dispTurns() + " 回合。";
		}
	}

	/** 基础矿洞机器人低血护盾（棋局内不自然衰减，直至被击破或战斗结束）。 */
	public static class BasicBotShield extends ShieldBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			if (shielding() <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.4f, 0.85f, 1f);
		}

		@Override
		public String name() {
			return "紧急护盾";
		}

		@Override
		public String desc() {
			return "当前护盾值：" + shielding() + "。";
		}
	}

	/** 基础矿洞机器人低血强化：攻击命中额外附带 1~3 / 2~6 / 4~9 真实伤害持续到战斗结束。 */
	public static class BasicBotOverdrive extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public int minTrueDamage() {
			return star >= 3 ? 4 : star == 2 ? 2 : 1;
		}

		public int maxTrueDamage() {
			return star >= 3 ? 9 : star == 2 ? 6 : 3;
		}

		@Override
		public int icon() {
			return BuffIndicator.WEAPON;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.55f, 0.2f);
		}

		@Override
		public String name() {
			return "超载攻击";
		}

		@Override
		public String desc() {
			return "攻击命中额外造成 " + minTrueDamage() + "～" + maxTrueDamage() + " 点真实伤害，持续到战斗结束。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}

	/** 僵尸被动「腐化」：限时友军，时间归零时死亡（3 星 turnsLeft < 0 持续至回合结束）。 */
	public static class ZombieCorrupted extends Buff {
		{
			type = buffType.NEGATIVE;
		}

		private int turnsLeft = 6;
		private static final String TURNS = "turns";

		public void setTurns(int turns) {
			this.turnsLeft = turns;
		}

		@Override
		public boolean act() {
			if (turnsLeft > 0) {
				turnsLeft--;
				if (turnsLeft <= 0 && target != null && target.isAlive()) {
					target.die(this);
					detach();
					return true;
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (target != null && target.sprite != null) {
				if (on) target.sprite.add(CharSprite.State.DARKENED);
				else target.sprite.remove(CharSprite.State.DARKENED);
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.CORRUPT;
		}

		@Override
		public String name() {
			return "腐化";
		}

		@Override
		public String desc() {
			return turnsLeft < 0
					? "被僵尸腐化并作为友军战斗，直到本回合结束。"
					: "被僵尸腐化并作为友军战斗，剩余 " + turnsLeft + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = bundle.getInt(TURNS);
		}
	}

	/** 矮人术士「降级」标记：同一棋子本波内不会再次受到降级效果。 */
	public static class WarlockDegraded extends Buff {
		{
			type = buffType.NEGATIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.DEGRADE;
		}

		@Override
		public String name() {
			return "降级";
		}

		@Override
		public String desc() {
			return "星级在本波战斗中被降低 1 级，战后恢复。";
		}
	}

	/** 辅助判断：是否为无来源或非攻击性 DOT，不触发防御/格挡等攻击响应。 */
	public static boolean isNonCombatDot(Object src) {
		return src == null
				|| src instanceof Buff
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
	}

	/** 加速时刻（2026-12-10 用户需求）：第 150 回合起全场攻速 ×2，持续到战斗结束（波末由控制器统一卸除）。 */
	public static class ChessAccelerated extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.HASTE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.85f, 0.2f);
		}

		@Override
		public String name() {
			return "加速时刻";
		}

		@Override
		public String desc() {
			return "加速时刻：攻击速度翻倍，持续到战斗结束。";
		}
	}

	/** 刺客隐匿（2026-12-10 用户需求）：开战切入后排后 2 个自身回合内，1 格以外的敌人无法将其作为索敌目标。 */
	public static class AssassinVeil extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.INVISIBLE;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.6f, 0.6f, 1f);
		}

		@Override
		public String name() {
			return "刺客隐匿";
		}

		@Override
		public String desc() {
			return "隐匿中：1 格以外的敌人无法将其作为索敌目标，剩余 " + dispTurns() + " 回合。";
		}
	}

	/** 活化石像转化护盾（不自然衰减，护盾耗尽或被击破后解除并进入战斗）。 */
	public static class StatueTransformShield extends ShieldBuff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			if (shielding() <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.75f, 0.78f, 0.85f);
		}

		@Override
		public String name() {
			return "石化蓄能";
		}

		@Override
		public String desc() {
			return "不行动且免疫控制；每回合消耗 5 点护盾转化为最大生命与 +1 最大攻击力。当前护盾：" + shielding() + "。";
		}
	}

	/** 刺龟缩壳护盾（不自然衰减，严格封顶于基础护盾值，避免无限累加）。 */
	public static class TurtleShellShield extends ShieldBuff {
		{
			type = buffType.POSITIVE;
		}

		private int cap = 40;
		private static final String CAP = "cap";

		public void setCap(int cap) {
			this.cap = Math.max(1, cap);
			if (shielding() > this.cap) {
				setShield(this.cap);
			}
		}

		public int cap() {
			return cap;
		}

		public void addCappedShield(int amount) {
			if (amount <= 0) return;
			int next = Math.min(cap, shielding() + amount);
			setShield(next);
		}

		@Override
		public boolean act() {
			if (shielding() <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.55f, 0.85f, 0.45f);
		}

		@Override
		public String name() {
			return "尖刺龟壳";
		}

		@Override
		public String desc() {
			return "龟壳护盾：" + shielding() + "/" + cap + "；存在期间反弹所受物理伤害。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CAP, cap);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			cap = Math.max(1, bundle.getInt(CAP));
		}
	}

	/** 棋局持续治疗药水状态（邪恶弓箭手 5 回合 30/40/50；神秘人 3 回合 15/25/35）。 */
	public static class ChessTimedHeal extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int turnsLeft = 0;
		private int totalRemaining = 0;
		private static final String TURNS = "turns";
		private static final String REMAINING = "remaining";

		// 多瓶药仍按原有合并总量和时长结算，保留每位施法者尚未生效的份额。
		private static class Dose {
			int id, remaining;
			Mob caster;

			Dose(int id, int remaining, Mob caster) {
				this.id = id;
				this.remaining = remaining;
				this.caster = caster;
			}
		}

		private final ArrayList<Dose> doses = new ArrayList<>();

		public void addHeal(Mob source, int totalAmount, int turns) {
			if (totalAmount <= 0 || turns <= 0) return;
			doses.add(new Dose(source.id(), totalAmount, source));
			totalRemaining += totalAmount;
			turnsLeft = Math.max(turnsLeft, turns);
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || turnsLeft <= 0 || totalRemaining <= 0) {
				detach();
				return true;
			}
			int step = (totalRemaining + turnsLeft - 1) / turnsLeft;
			step = Math.min(totalRemaining, Math.max(1, step));
			int before = target.HP;
			target.healFrom(step, null);
			int actual = Math.max(0, target.HP - before);
			int pool = totalRemaining, left = step, fromAllies = 0;
			for (Dose dose : doses) {
				if (left == 0) break;
				int used = Math.round((float) left * dose.remaining / pool);
				pool -= dose.remaining;
				dose.remaining -= used;
				if (used == 0) continue;
				int gain = Math.round((float) actual * used / left);
				left -= used;
				actual -= gain;
				if (dose.caster == null && dose.id > 0) {
					Actor actor = Actor.findById(dose.id);
					if (actor instanceof Mob) dose.caster = (Mob) actor;
				}
				if (dose.caster != null && target instanceof Mob && ((Mob) target).dueling) {
					ChessStats.addHealing(dose.caster.chessUnit, gain);
				}
				if (dose.id != target.id()) fromAllies += gain;
			}
			doses.removeIf(dose -> dose.remaining <= 0);
			if (fromAllies > 0 && target.sprite != null) target.sprite.showStatus(CharSprite.POSITIVE, "+" + fromAllies);
			totalRemaining -= step;
			turnsLeft--;
			if (turnsLeft <= 0 || totalRemaining <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public String name() {
			return "药水治疗";
		}

		@Override
		public String desc() {
			return "持续恢复生命，剩余 " + totalRemaining + " 点（" + turnsLeft + " 回合）。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
			bundle.put(REMAINING, totalRemaining);
			int[] sources = new int[doses.size() * 2];
			int index = 0;
			for (Dose dose : doses) {
				sources[index++] = dose.id;
				sources[index++] = dose.remaining;
			}
			bundle.put("heal_sources", sources);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = Math.max(0, bundle.getInt(TURNS));
			totalRemaining = Math.max(0, bundle.getInt(REMAINING));
			doses.clear();
			int pending = totalRemaining;
			if (bundle.contains("heal_sources")) {
				int[] sources = bundle.getIntArray("heal_sources");
				for (int i = 0; i + 1 < sources.length && pending > 0; i += 2) {
					int count = Math.min(pending, sources[i + 1]);
					if (count <= 0) continue;
					doses.add(new Dose(sources[i], count, null));
					pending -= count;
				}
			}
			// 旧档缺少施法者，继续治疗但不冒记为受疗者的自疗。
			if (pending > 0) doses.add(new Dose(-1, pending, null));
		}
	}

	/** 劫掠者「隐匿」破隐增伤标记：2 回合隐身期间下次攻击命中造成 20%/35%/60% 额外伤害（计算 2 次防御）。 */
	public static class RaiderAmbush extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public float bonusRatio() {
			return star >= 3 ? 0.60f : star == 2 ? 0.35f : 0.20f;
		}

		@Override
		public int icon() {
			return BuffIndicator.PREPARATION;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.85f, 0.35f, 0.95f);
		}

		@Override
		public String name() {
			return "隐匿伏击";
		}

		@Override
		public String desc() {
			int pct = star >= 3 ? 60 : star == 2 ? 35 : 20;
			return "下次攻击打破隐身命中时额外造成 " + pct + "% 伤害（计算两次敌人防御）。剩余 " + dispTurns() + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}

	/** 寄居蟹「缩壳」：3 回合自身不行动，期间基础防御力提升至 3～5（2★/3★ 寄居蟹专属，水晶螃蟹无此技能）。 */
	public static class HermitShell extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int turnsLeft = 3;
		private static final String TURNS = "turns";

		public void setTurnsLeft(int turns) {
			this.turnsLeft = Math.max(0, turns);
		}

		public int turnsLeft() {
			return turnsLeft;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.88f, 0.72f, 0.45f);
		}

		@Override
		public String name() {
			return "缩壳";
		}

		@Override
		public String desc() {
			return "缩入壳中无法行动，期间基础防御力提升至 3～5。剩余 " + Math.max(1, turnsLeft) + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = Math.max(0, bundle.getInt(TURNS));
		}
	}

	/** 战士职业加成：战斗开始时 15 回合内每回合结束恢复 1~5 点生命（基于阶段）。 */
	public static class WarriorRegen extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int turnsLeft = 15;
		private int amount = 1;
		private static final String TURNS = "turns";
		private static final String AMOUNT = "amount";

		public void setup(int turns, int amount) {
			this.turnsLeft = Math.max(0, turns);
			this.amount = Math.max(1, amount);
		}

		@Override
		public boolean act() {
			if (target != null && target.isAlive() && turnsLeft > 0) {
				target.heal(amount);
				turnsLeft--;
			}
			if (turnsLeft <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public String name() {
			return "战意复苏";
		}

		@Override
		public String desc() {
			return "每回合结束恢复 " + amount + " 点生命。剩余 " + Math.max(1, turnsLeft) + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
			bundle.put(AMOUNT, amount);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = Math.max(0, bundle.getInt(TURNS));
			amount = Math.max(1, bundle.getInt(AMOUNT));
		}
	}

	/**
	 * 牧师职业加成「圣愈微光」：命中时在 5 回合内总计恢复 5~20 点生命值（基于阶段）。
	 * 将剩余总治疗量均匀分配到剩余回合（余数优先补前几回合），确保总治疗量精确。
	 */
	public static class PriestRegen extends Buff {
		{
			type = buffType.POSITIVE;
		}

		private int turnsLeft = 5;
		private int totalRemaining = 5;
		private static final String TURNS = "turns";
		private static final String TOTAL = "total";

		public void setup(int turns, int totalHeal) {
			this.turnsLeft = Math.max(1, turns);
			this.totalRemaining = Math.max(1, totalHeal);
		}

		@Override
		public boolean act() {
			if (target != null && target.isAlive() && turnsLeft > 0 && totalRemaining > 0) {
				int step = totalRemaining / turnsLeft;
				if (totalRemaining % turnsLeft > 0) step++;
				step = Math.min(step, totalRemaining);
				target.heal(step);
				totalRemaining -= step;
				turnsLeft--;
			}
			if (turnsLeft <= 0 || totalRemaining <= 0) {
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public String name() {
			return "圣愈微光";
		}

		@Override
		public String desc() {
			return "在接下来 " + Math.max(1, turnsLeft) + " 回合内合计恢复 " + Math.max(0, totalRemaining) + " 点生命。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turnsLeft);
			bundle.put(TOTAL, totalRemaining);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turnsLeft = Math.max(0, bundle.getInt(TURNS));
			totalRemaining = Math.max(0, bundle.getInt(TOTAL));
		}
	}

	/** 小熊「咆哮」：友军移速 +10%/25%/50%、伤害增幅 +5%/10%/20%，持续 6 回合。 */
	public static class BearRoar extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}

		private int star = 1;
		private static final String STAR = "star";

		public void setStar(int star) {
			this.star = Math.max(1, Math.min(3, star));
		}

		public float moveSpeedMult() {
			return star >= 3 ? 1.50f : star == 2 ? 1.25f : 1.10f;
		}

		public float damageMult() {
			return star >= 3 ? 1.20f : star == 2 ? 1.10f : 1.05f;
		}

		public static float speedMultiplier(Char ch) {
			BearRoar b = ch == null ? null : ch.buff(BearRoar.class);
			return b == null ? 1f : b.moveSpeedMult();
		}

		public static float damageMultiplier(Char ch) {
			BearRoar b = ch == null ? null : ch.buff(BearRoar.class);
			return b == null ? 1f : b.damageMult();
		}

		@Override
		public int icon() {
			return BuffIndicator.FURY;
		}

		@Override
		public String name() {
			return "咆哮";
		}

		@Override
		public String desc() {
			int spd = star >= 3 ? 50 : star == 2 ? 25 : 10;
			int dmg = star >= 3 ? 20 : star == 2 ? 10 : 5;
			return "移速提升 " + spd + "%，造成伤害提升 " + dmg + "%。剩余 " + dispTurns() + " 回合。";
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STAR, star);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			star = Math.max(1, Math.min(3, bundle.getInt(STAR)));
		}
	}
}

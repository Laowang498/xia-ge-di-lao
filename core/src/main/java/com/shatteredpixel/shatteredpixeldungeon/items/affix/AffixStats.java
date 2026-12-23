/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条属性统一调取入口（AffixStats）：
 * - 全项目所有"词条属性"的读取都走这里，不再产生第二套计算（统一做成属性值、同一调取）；
 * - 装备类词条：手持武器 + 护甲（装备中生效，多件叠加）；
 * - 攻击类词条：按"本次攻击所用物品 + 护甲"求和（投掷=投掷物本体；可投掷武器的 Thrown 子体解析到本体）；
 * - 暴击/吸血：仅取自本次攻击所用武器（21/22/23 只在武器/投掷物池）；
 * - 全部方法仅对英雄生效（其他单位返回 0 / 1，不做任何改变）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.CapsuleStats;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;

public final class AffixStats {

	private AffixStats(){
		//工具类：禁止实例化
	}

	private static Hero hero(){
		Hero h = Dungeon.hero;
		if (h == null || h.belongings == null) return null;
		return h;
	}

	private static Item weapon(){
		Hero h = hero();
		return h == null ? null : h.belongings.weapon();
	}

	private static Item armor(){
		Hero h = hero();
		return h == null ? null : h.belongings.armor();
	}

	/** 神器位（含第二个 KindofMisc 位）。 */
	private static Item artifactItem(){
		Hero h = hero();
		return h == null ? null : h.belongings.artifact;
	}

	private static Item miscItem(){
		Hero h = hero();
		return h == null ? null : h.belongings.misc;
	}

	private static int val(Item item, Affix affix){
		//「词条限制」读时抑制（时间领主第二次战斗 / 古神困难词条模式）：
		//不改任何物品数据，仅在此统一返回 0；buff 消失即精确还原，天然覆盖读档/换装等所有情况。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixSuppress.active()) return 0;
		return item == null ? 0 : item.affixValue(affix.id());
	}

	/** 装备中（手持武器 + 护甲 + 神器位）合计。 */
	private static int equipped(Affix affix){
		int sum = val(weapon(), affix) + val(armor(), affix);
		Item artifact = artifactItem();
		Item misc = miscItem();
		if (artifact != null) sum += val(artifact, affix);
		if (misc != null && misc != artifact) sum += val(misc, affix);
		return sum;
	}

	/** 可投掷武器的 Thrown 子体：解析到本体，避免子体无词条导致失效。 */
	private static Item resolve(Item used){
		if (used instanceof MissileWeapon && ((MissileWeapon) used).parent != null){
			return ((MissileWeapon) used).parent;
		}
		//女猎手之弓（用户 2026-10-16）：射击命中时 attackingWeapon 是内部类 `SpiritBow.SpiritArrow`，
		//它的 parent 恒为 null，而弓本体（SpiritBow extends Weapon）**不是** MissileWeapon、装不进 parent 字段
		//⇒ 在此把"箭"解析回英雄身上的弓，使弓上的投掷物词条（15 投掷伤害加成 / 44 穿透）在射击结算里正常生效。
		if (used instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.SpiritArrow){
			Hero h = hero();
			Item bow = (h == null) ? null
					: h.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.class );
			return bow != null ? bow : used;
		}
		return used;
	}

	/**
	 * 本次攻击所用物品（近战=手持武器；投掷=投掷物本体/被投出的武器；没有则回退手持武器）。
	 * 末尾统一过 wandCarrier：法师之杖/黑暗权杖释放时传入的是内嵌魔杖，而词条记在法杖本体上。
	 */
	private static Item used(Item attacking){
		Item u = resolve(attacking);
		return wandCarrier(u != null ? u : weapon());
	}

	/** 本次攻击所用物品 + 护甲的合计（攻击力/穿甲/精准/攻速/攻击距离等全局属性）。 */
	private static int usedPlusArmor(Item attacking, Affix affix){
		return val(used(attacking), affix) + val(armor(), affix);
	}

	private static boolean noHero(){
		return hero() == null;
	}

	/**
	 * 法杖词条载体解析：MagesStaff / DarkStaff 的**内嵌魔杖不是独立物品**——
	 * 掷词条时记在法杖本体上（poolFor 把整支法杖当"法杖"处理），
	 * 而伤害、充能、释放全部在内嵌魔杖上结算。
	 * 故凡"以法杖本体为入参"的读取都要经过这里反查回法杖本体；非此类情况原样返回。
	 */
	public static Item wandCarrier(Item wand){
		if (wand == null) return null;
		if (!(wand instanceof Wand)) return wand;
		Wand inner = (Wand) wand;
		Item held = weapon();
		if (carries(held, inner)) return held;
		//副手：本作有 secondWep 副手槽，法杖放副手照样能施放，
		//只查主手会让 45/46/47/48/17 等法杖词条整组失效，故两个装备位都要反查。
		Hero h = hero();
		Item off = (h == null) ? null : h.belongings.secondWep();
		if (carries(off, inner)) return off;
		return wand;
	}

	/** 该装备位上的法杖是否内嵌着 wand。 */
	private static boolean carries(Item staff, Wand wand){
		if (staff instanceof MagesStaff) return ((MagesStaff) staff).getWand() == wand;
		if (staff instanceof DarkStaff) return ((DarkStaff) staff).getWand() == wand;
		return false;
	}

	/** 词条读取：入参为法杖/法杖内的魔杖时先解析载体（其余物品原样）。 */
	private static Item wandItem(Object src){
		return wandCarrier(src instanceof Item ? (Item) src : null);
	}

	//=============== 战斗属性 ===============

	/** ① 攻击力增幅：本次攻击 +X（同时作用于最小与最大伤害）。
	 *  爪类武器每次普通近战结算 3 段（多段撕咬），本词条会被按段数成倍放大：
	 *  故爪类武器本体上的该词条效果降至 20%、且上限 +2（护甲/神器位的该词条不受影响）。
	 *  另叠加「奇妙的魔弹」饰品：每件已穿戴诅咒物品 +X 攻击力。 */
	public static int attackBonus(Item attacking){
		if (noHero()) return 0;
		Item usedItem = used(attacking);
		int weaponVal = val(usedItem, Affix.ATTACK);
		if (usedItem instanceof ClawWeapon){
			weaponVal = Math.min(2, Math.round(weaponVal * 0.2f));
		}
		int total = weaponVal + val(armor(), Affix.ATTACK)
				+ com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddMagicBullet.attackBonus();
		//电磁枪系只吃 50%、音叉系（含进阶形态）只吃 35%：按玩家口径是「全部攻击力增幅来源」一起打折
		//（武器词条 + 护甲词条 + 奇妙魔弹），不是只打武器那一份。
		//沙漠之鹰系（2026-11-02）走 SpecialRangedWeapon 接口：冰霜 100%、火焰/双元素 50%。
		if (usedItem instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpecialRangedWeapon) {
			float factor = ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpecialRangedWeapon) usedItem)
					.attackBonusFactor();
			return factor == 1f ? total : Math.round(total * factor);
		}
		if (usedItem instanceof ChainGun) return Math.round(total * 0.5f);
		if (usedItem instanceof TuningFork) return Math.round(total * 0.35f);
		return total;
	}

	/** ② 防御力增幅：+X 护甲减免（DR）。 */
	public static int defenseBonus(){
		return noHero() ? 0 : equipped(Affix.DEFENSE);
	}

	/**
	 * 71 格挡·最小值 / 最大值：仅取**武器槽**上的「格挡」词条（打包 value = 最小*100 + 最大）。
	 * - 只出现在近战武器上，故只看 weapon()；
	 * - 若该武器**自带格挡**（defenseFactor(owner) > 0：圆盾/双节棍/武士刀/长棍/细剑/巨型盾牌等）则该词条值 ×1.25；
	 * - 实际减伤不在此结算：由 Hero.drRoll() / drMaxValue() 的武器格挡段调用，走**原版既有**格挡管线（不新增机制）。
	 */
	public static int blockMin(){
		int v = packedBlockAffix();
		return v <= 0 ? 0 : v / 100;
	}

	/** 71 格挡·最大值（打包值低两位）。 */
	public static int blockMax(){
		int v = packedBlockAffix();
		return v <= 0 ? 0 : v % 100;
	}

	/** 武器槽「格挡」打包值（自带格挡武器 ×1.25）；无词条 / 抑制中 / 负值 一律 0。 */
	private static int packedBlockAffix(){
		Item w = weapon();
		if (w == null) return 0;
		int v = val(w, Affix.BLOCK);
		if (v <= 0) return 0;
		if (w instanceof KindOfWeapon && ((KindOfWeapon) w).defenseFactor(hero()) > 0){
			int mn = Math.round((v / 100) * 1.25f);
			int mx = Math.round((v % 100) * 1.25f);
			return mn * 100 + mx;
		}
		return v;
	}

	/** ③ 法术增幅：魔法伤害 ×(1+X/100)。 */
	public static float magicMultiplier(){
		if (noHero()) return 1f;
		//大魔法师之帽（传说天赋）：每 1 点溢出力量 +12% 法术增幅（与词条同一乘区，属性页同步显示）
		//奇妙的魔弹（饰品）：每件已穿戴诅咒物品 +5%/级 法术增幅（同一乘区）
		float mult = 1f + equipped(Affix.MAGIC) / 100f
				+ com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.greatMageHatAmpPercent() / 100f
				+ com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddMagicBullet.magicBonusPercent() / 100f
				//观察者模式·超级AI·法师（2026-10-31）：+25% 法术增幅（同一乘区，未开启时恒为 0）
				+ com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAIMagicBonus()
				//小恶魔的恩赐（2026-11-04 帮助恶魔线）：BOSS 战期间 +15% 总法术加成（同一乘区）
				+ com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonBoon.magicBonusPercent() / 100f;
		return Math.max(0f, mult);
	}

	/** ④ 生命增幅：+X 最大生命值（随穿脱实时重算）。 */
	public static int healthBonus(){
		return noHero() ? 0 : equipped(Affix.HEALTH);
	}

	/** 72 魅力：神器位 + 副手位上的「魅力」词条合计（仅神器可出现；不消耗）。
	 *  另叠加「虾哥面罩」饰品：基础 20 点 + 每级 10 点（0 级 +20，3 级 +50）。 */
	public static int charmPoints(){
		if (noHero()) return 0;
		return Math.max(0, equipped(Affix.CHARM)
				+ com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShrimpMask.charmBonus());
	}

	/** 魅力成功率：直接按 点数/100，夹取 0~100%。 */
	public static float charmChance(){
		return Math.min(1f, charmPoints() / 100f);
	}

	/** 是否拥有魅力点数（解锁全部魅力互动的唯一条件）。 */
	public static boolean hasCharm(){
		return charmPoints() > 0;
	}

	/** ⑤ 魔抗增幅：受到魔法伤害额外 -X（固定值，同秘法护甲符文口径）。 */
	public static int magicResist(){
		return noHero() ? 0 : equipped(Affix.MAGIC_RESIST);
	}

	/** ⑥ 穿甲增幅：本次攻击无视目标 X 点护甲。 */
	public static int armorPen(Item attacking){
		return noHero() ? 0 : usedPlusArmor(attacking, Affix.ARMOR_PEN);
	}

	/** ⑧ 召唤物增幅：+X/100（攻击与生命同值；与召唤物戒指统一调取）。 */
	public static float summonBoost(){
		return noHero() ? 0f : Math.max(0f, equipped(Affix.SUMMON) / 100f);
	}

	/** ⑨ 元素伤害减免：元素类伤害 ×(1-X/100)。 */
	public static float elemResist(){
		return noHero() ? 0f : Math.max(0f, equipped(Affix.ELEM_RESIST) / 100f);
	}

	/** ⑩ 幸运：掉落率 ×(1+X/100)，额外叠加神秘胶囊（亮绿色）永久幸运。 */
	public static float luckMultiplier(){
		if (noHero()) return 1f;
		int v = equipped(Affix.LUCK) + CapsuleStats.luckPercent();
		//幸运最低 0%（不出现负掉落率）
		return Math.max(0f, 1f + v / 100f);
	}

	/** ⑩ 幸运输的原始数值（装备中的武器+护甲合计；供"财富之戒额外掉落"换算等效等级用）。 */
	public static int luckValue(){
		return noHero() ? 0 : equipped(Affix.LUCK);
	}

	/** ⑪ 移速：速度 ×(1+X/100)。 */
	public static float moveSpeedMultiplier(){
		//底数强制 >0（负数模式防"永不行动"）
		return noHero() ? 1f : Math.max(0.1f, 1f + equipped(Affix.MOVE_SPEED) / 100f);
	}

	/** ⑫ 攻速：攻击延迟 ÷(1+X/100)（倍率越大越快），额外叠加神秘胶囊（蓝色）永久攻速。 */
	public static float attackSpeedMultiplier(){
		if (noHero()) return 1f;
		int v = equipped(Affix.ATTACK_SPEED) + CapsuleStats.attackSpeedPercent();
		//底数强制 >0（负数模式防除零/攻击延迟无限大）
		return Math.max(0.1f, 1f + v / 100f);
	}

	/** ⑬ 精准：命中 ×(1+X/100)。 */
	public static float accuracyMultiplier(Item attacking){
		return noHero() ? 1f : Math.max(0f, 1f + usedPlusArmor(attacking, Affix.ACCURACY) / 100f);
	}

	/** ⑭ 攻击距离：近战额外 +X 格。 */
	public static int reachBonus(Item attacking){
		return noHero() ? 0 : usedPlusArmor(attacking, Affix.REACH);
	}

	/** ⑮ 投掷物额外伤害：该投掷物本体 +X（同时作用于最小/最大伤害）。 */
	public static int throwDamageBonus(Item thrown){
		return noHero() ? 0 : val(resolve(thrown), Affix.THROW_DMG);
	}

	/** ⑯ 投掷物额外耐久：该投掷物耐久上限 +X。 */
	public static int durabilityBonus(Item missile){
		return val(missile, Affix.THROW_DURABILITY);
	}

	/** ⑰ 充能速度：充能 ×(1+X/100)（法杖/神器/护甲主动技统一）。 */
	public static float chargeMultiplier(){
		return chargeMultiplier(null);
	}

	/**
	 * ⑰ 充能速度（带额外物品版）。
	 * 法杖不在装备槽（belongings.weapon 是 KindOfWeapon），equipped() 看不到它，
	 * 因此由调用方（Wand.Charger）把法杖本体传进来参与合算；extra 为 null 时与无参版本等价。
	 */
	public static float chargeMultiplier(Item extra){
		if (noHero()) return 1f;
		int v = equipped(Affix.CHARGE_SPEED) + val(wandCarrier(extra), Affix.CHARGE_SPEED);
		//底数强制 >0（负数模式防充能倒扣/除零）
		return Math.max(0.1f, 1f + v / 100f);
	}

	/** ⑱ 力量：+X STR。 */
	public static int strengthBonus(){
		return noHero() ? 0 : equipped(Affix.STRENGTH);
	}

	/** ⑲ 闪避：闪避 ×(1+X/100)。 */
	public static float evasionMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.EVASION) / 100f);
	}

	/** ⑳ 空手伤害·最小增量（2026-10-13 双区间打包值高两位）：护甲+神器位逐件解析后求和（打包值不可直接相加）。 */
	public static int unarmedMinBonus(){
		return noHero() ? 0 : packedUnarmed() / 100;
	}

	/** ⑳ 空手伤害·最大增量（打包值低两位）：护甲+神器位逐件解析后求和。 */
	public static int unarmedMaxBonus(){
		return noHero() ? 0 : packedUnarmed() % 100;
	}

	/** 空手伤害打包值合计：护甲 + 神器位（副槽与神器位为同一实例时不重复计，与 equipped() 同口径）。 */
	private static int packedUnarmed(){
		Item artifact = artifactItem();
		Item misc = miscItem();
		int v = Math.max(0, val(armor(), Affix.UNARMED))
				+ Math.max(0, val(artifact, Affix.UNARMED));
		if (misc != artifact){
			v += Math.max(0, val(misc, Affix.UNARMED));
		}
		return v;
	}

	/** ㉑ 原始词条暴击率（0~1；不含暴君之刃、不含 70% 上限）。 */
	public static float rawCritChance(Item attacking){
		if (noHero()) return 0f;
		return Math.max(0f, val(used(attacking), Affix.CRIT_CHANCE) / 100f);
	}

	/** ㉑ 暴击率（0~1；词条 + 暴君之刃加成，封顶 100%；超出 100% 的部分由暴君之刃转化）。 */
	public static float critChance(Item attacking){
		if (noHero()) return 0f;
		float raw = rawCritChance(attacking);
		if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket.installed()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket.appliesTo(attacking)){
			raw += com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TyrantBladeTrinket.critChanceBonus();
		}
		return Math.max(0f, Math.min(1f, raw));
	}

	/** ㉒ 暴击伤害倍率 = 1.5 + 暴击倍数/100（词条部分上限 50%）+ 暴君之刃溢出转化；负数模式钳制 ≥1.0。
	 *  另叠加「变怪物挑战·黑暗骑士兽人·黑暗之锤」的暴击率溢出转换（非本形态/无溢出=0）
	 *  与剑仙·悟性「暴击伤害 +4%/层」。 */
	public static float critMultiplier(Item attacking){
		if (noHero()) return 1.5f;
		float affixMult = Math.max(0f, Math.min(0.50f, val(used(attacking), Affix.CRIT_MULT) / 100f));
		float overflow = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
				.attackCritOverflow(attacking);
		return Math.max(1f, 1.5f + affixMult + overflow
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.darkHammerCritMultiplierBonus( Dungeon.hero, attacking )
				+ com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.insightCritDamageBonus( Dungeon.hero ));
	}

	/** ㉓ 吸血：按敌人实际血量损失 ×(X/100)（仅取自本次攻击所用武器）。 */
	public static float lifesteal(Item attacking){
		if (noHero()) return 0f;
		return val(used(attacking), Affix.LIFESTEAL) / 100f;
	}

	//=============== 空手专属词条（79~81，仅护甲）===============

	/** 79 透体之拳等级（护甲词条值；无词条=0）。 */
	public static int piercingFistLevel(){
		return noHero() ? 0 : Math.max(0, val(armor(), Affix.PIERCING_FIST));
	}

	/** 80 闪身拳等级（护甲词条值；无词条=0）。 */
	public static int flashPunchLevel(){
		return noHero() ? 0 : Math.max(0, val(armor(), Affix.FLASH_PUNCH));
	}

	/** 81 鬼影步等级（护甲词条值；无词条=0）。 */
	public static int ghostStepLevel(){
		return noHero() ? 0 : Math.max(0, val(armor(), Affix.GHOST_STEP));
	}

	/** ㉔ 经验值获取：经验 ×(1+X/100)。 */
	public static float expMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.EXP_GAIN) / 100f);
	}

	/** ㉕ 金币增幅：局内金币 ×(1+X/100)。 */
	public static float goldMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.GOLD_GAIN) / 100f);
	}

	/** ㉕ 金币增幅：把一笔局内金币收入折算为实际获得值（至少 1）。 */
	public static int applyGoldGain(int gold){
		if (gold <= 0) return 0;
		return Math.max(1, Math.round(gold * goldMultiplier()));
	}

	/** ㉖ 投掷物返回概率（0~1）：本次投掷物本体 + 护甲 合计，上限 100%。 */
	public static float throwReturnChance(Item thrown){
		if (noHero()) return 0f;
		int v = val(resolve(thrown), Affix.THROW_RETURN) + val(armor(), Affix.THROW_RETURN);
		//猎人皮甲（2026-11-18）：投掷物返回概率 +10%
		if (hero() != null && hero().belongings != null
				&& hero().belongings.armor() instanceof
						com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
			v += com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.RETURN_CHANCE_BONUS;
		}
		return Math.max(0f, Math.min(1f, v / 100f));
	}

	//=============== 新增词条（27~38）===============

	/** ㉗ 火元素附伤：本次攻击所用武器/投掷物附加的火元素伤害值。 */
	public static int fireBonus(Item attacking){
		return noHero() ? 0 : val(used(attacking), Affix.FIRE_BONUS);
	}

	/** ㉘ 毒元素附伤：本次攻击所用武器/投掷物附加的毒元素伤害值。 */
	public static int poisonBonus(Item attacking){
		return noHero() ? 0 : val(used(attacking), Affix.POISON_BONUS);
	}

	/** ㉙ 伤害减免倍率：全身合计上限 50%（作用于所有伤害类型）。 */
	public static float damageReductionMultiplier(){
		if (noHero()) return 1f;
		//正向：最多减伤 50%；负向：受伤增加，最多 +100%（钳制防崩溃）
		float v = equipped(Affix.DMG_REDUCE) / 100f;
		v = Math.max(-1f, Math.min(0.5f, v));
		//振奋草（饰品）：受到的伤害额外 ×(1+5%/级)（作用于所有对英雄伤害）
		return (1f - v) * com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VigorGrass.damageTakenMultiplier();
	}

	/** ㉙ 装备词条「伤害减免」合计百分比（-100~50；供变怪物挑战·抗性提升判定）。 */
	public static int damageReductionPercent(){
		if (noHero()) return 0;
		return Math.max(-100, Math.min(50, equipped(Affix.DMG_REDUCE)));
	}

	/** ㊾ 反伤（59）：受到物理攻击伤害后向攻击者反弹的固定伤害值（护甲+神器位合计；见 AffixCombatFuncs.onHeroPhysicalHit）。 */
	public static int thornsValue(){
		return noHero() ? 0 : equipped(Affix.THORNS);
	}

	/** ㉚ 附魔刻印增幅倍率（武器附魔）：手持武器自身 + 神器的该词条合计。 */
	public static float enchantBoostWeapon(){
		if (noHero()) return 1f;
		return Math.max(0f, 1f + (val(weapon(), Affix.ENCHANT_BOOST) + val(artifactItem(), Affix.ENCHANT_BOOST)) / 100f);
	}

	/** ㉚ 附魔刻印增幅倍率（护甲刻印）：护甲自身 + 神器的该词条合计。 */
	public static float enchantBoostArmor(){
		if (noHero()) return 1f;
		return Math.max(0f, 1f + (val(armor(), Affix.ENCHANT_BOOST) + val(artifactItem(), Affix.ENCHANT_BOOST)) / 100f);
	}

	/** ㉛ 治疗护盾增幅倍率：治疗量与护盾获取 ×(1+X/100)。
	 *  振奋草（饰品）：英雄生命值严格低于 50% 时再 ×(1+10%/级)。 */
	public static float healShieldMultiplier(){
		if (noHero()) return 1f;
		return Math.max(0f, 1f + equipped(Affix.HEAL_SHIELD_BOOST) / 100f)
				* com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VigorGrass.healMultiplier();
	}

	/** ㉜ 充能上限加成（神器位上的该词条值）。 */
	public static int chargeCapBonus(){
		return noHero() ? 0 : val(artifactItem(), Affix.CHARGE_CAP);
	}

	/** ㉝ 诅咒附加层数（本次攻击所用武器；0 表示无）。 */
	public static int curseMagnitude(Item attacking){
		if (noHero()) return 0;
		return val(used(attacking), Affix.CURSE_ON_HIT) / 100;
	}

	/** ㉝ 诅咒附加持续回合（本次攻击所用武器）。 */
	public static int curseDuration(Item attacking){
		if (noHero()) return 0;
		return val(used(attacking), Affix.CURSE_ON_HIT) % 100;
	}

	/** ㉞ 露水掉落率倍率：×(1+X/100)。 */
	public static float dewDropMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.DEW_DROP) / 100f);
	}

	/** ㉟ 药水效果增幅倍率：×(1+X/100)（力量药水与合剂除外）。 */
	public static float potionMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.POTION_BOOST) / 100f);
	}

	/** ㉟ 药水增幅是否达到满值（50%，用于经验药水额外 +1 天赋点判定）。 */
	public static boolean potionAtMax(){
		return !noHero() && equipped(Affix.POTION_BOOST) >= Affix.POTION_BOOST.mixMax();
	}

	/** ㊱ 饥饿速率倍率：×(1-X/100)，下限 5%（即最多降低 95%）。 */
	public static float hungerSlowMultiplier(){
		if (noHero()) return 1f;
		return Math.max(0f, 1f - Math.min(0.95f, equipped(Affix.HUNGER_SLOW) / 100f));
	}

	/** ㊲ 自然生命恢复效率倍率：×(1+X/100)。 */
	public static float naturalRegenMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.NATURAL_REGEN) / 100f);
	}

	/** ㊳ 炸弹增幅倍率：×(1+X/100)。 */
	public static float bombMultiplier(){
		return noHero() ? 1f : Math.max(0f, 1f + equipped(Affix.BOMB_BOOST) / 100f);
	}

	//=============== 新增词条（40~44）===============

	/** ㊵ 破甲：本次武器攻击按 X% 无视目标防御（负值 = 目标防御提升；仅取自本次攻击所用武器）。 */
	public static int armorBreak(Item attacking){
		return noHero() ? 0 : val(used(attacking), Affix.ARMOR_BREAK);
	}

	/** ㊶ 砍倒：本次命中附加"持武器者最大生命值 × X%"（斧类专属；仅取自本次攻击所用武器）。 */
	public static int fellPercent(Item attacking){
		return noHero() ? 0 : val(used(attacking), Affix.FELL);
	}

	/** ㊷ 破盾：本次英雄攻击对被护盾吸收量的额外扣减比例（0~1；仅英雄本人作为伤害来源时有效）。 */
	public static float shieldBreakPct(Object src){
		Hero h = hero();
		if (h == null || src != h) return 0f;
		int v = val(h.belongings.attackingWeapon(), Affix.SHIELD_BREAK);
		return Math.max(0f, Math.min(1f, v / 100f));
	}

	/** ㊸ 眩晕：本次攻击的麻痹概率（0~1；锤类专属）。 */
	public static float stunChance(Item attacking){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, val(used(attacking), Affix.STUN) / 100f));
	}

	/** ㊹ 穿透：该投掷物可额外穿透的目标数（0~3）。
	 *  2026-10-18 追加：变怪物挑战·雪原哥布林·长矛形态的「穿透」天赋在此叠加（+1/+2）。 */
	public static int pierceCount(Item thrown){
		if (noHero()) return 0;
		return Math.max(0, val(resolve(thrown), Affix.PIERCE))
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.spearPierceBonus( thrown );
	}

	//火/毒元素附伤的伤害来源：复用燃烧/中毒 Buff 类，使伤害走既有元素减免/免疫通道（不 attach，仅作来源标识）。
	private static final Object FIRE_DAMAGE_SOURCE = new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning();
	private static final Object POISON_DAMAGE_SOURCE = new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison();

	/** 火元素附伤的伤害来源。 */
	public static Object fireDamageSource(){ return FIRE_DAMAGE_SOURCE; }

	/** 毒元素附伤的伤害来源。 */
	public static Object poisonDamageSource(){ return POISON_DAMAGE_SOURCE; }

	//=============== 法杖词条 / 新增战斗词条（第一期：46 法术穿透、57 鞭打） ===============

	/**
	 * ㊻ 法术穿透：本次法术伤害固定无视目标 X 点魔抗（口径同穿甲 6 号；与百分比破甲区分）。
	 * 伤害源即施法法杖本体（Wand），故直接从 src 解析——法杖不在装备槽，equipped() 看不到它。
	 * 仅对「反魔法符文」通道（AntiMagic.RESISTS）的魔法伤害生效，见 Char.damage。
	 * <p>
	 * 死亡弹幕（EvilMageFuncs.DeathBarrageMagic）：技能凝聚全部法杖充能，没有单一施法杖，
	 * 故按全法杖统计口径取英雄携带法杖中最高的法术穿透值。
	 * <p>
	 * 恶魔法师·邪恶碎片法阵：英雄站在阵内时额外 +3 点（与法杖词条加法叠加）。
	 */
	public static int magicPen(Object src){
		if (noHero()) return 0;
		int pen;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic){
			pen = maxCarriedMagicPen();
		} else {
			Item wand = wandItem(src);
			//非英雄法杖来源不参与法术穿透（法阵加成也只给英雄本人的法杖法术）
			if (wand == null) return 0;
			pen = val(wand, Affix.MAGIC_PEN);
		}
		//恶魔法师·邪恶碎片法阵：英雄站在阵内时额外 +3 点法术穿透（与法杖词条加法叠加）
		return pen + com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
				.magicCircleMagicPen(hero());
	}

	/** 英雄携带的全部法杖（背包/收纳袋/装备栏）中最高的法术穿透；非正数按 0 处理。 */
	private static int maxCarriedMagicPen(){
		Hero h = hero();
		if (h == null || h.belongings == null) return 0;
		int max = 0;
		for (Bag bag : h.belongings.getBags()){
			for (Item it : bag.items){
				if (!isWandLike(it)) continue;
				max = Math.max(max, val(wandCarrier(it), Affix.MAGIC_PEN));
			}
		}
		if (isWandLike(h.belongings.weapon())){
			max = Math.max(max, val(wandCarrier(h.belongings.weapon()), Affix.MAGIC_PEN));
		}
		if (isWandLike(h.belongings.secondWep())){
			max = Math.max(max, val(wandCarrier(h.belongings.secondWep()), Affix.MAGIC_PEN));
		}
		return Math.max(0, max);
	}

	/** 法杖类载体：普通魔杖 / 法师之杖 / 黑暗权杖。 */
	private static boolean isWandLike(Item it){
		return it instanceof Wand || it instanceof MagesStaff || it instanceof DarkStaff;
	}

	/** ㊼ 鞭打：命中时造成目标最大生命值 × X% 的真实伤害比例（内部 ×10 存储，故 /1000）。 */
	public static float whipLashPercent(Item attacking){
		if (noHero()) return 0f;
		return Math.max(0f, val(used(attacking), Affix.WHIP_LASH) / 1000f);
	}

	/** ㊽ 击杀回血：本次击杀所用武器/投掷物的回血量（点数，尚未乘治疗增幅）。
	 *  击杀归因不是物品时（附伤哨兵 / 技能型词条 / 直接归因给英雄），退回到当前主手武器，
	 *  与「含附伤和技能型词条」的玩家口径一致。 */
	public static int killHealAmount(Object killCause){
		if (noHero()) return 0;
		Item src = (killCause instanceof Item) ? (Item) killCause : null;
		if (src == null && Dungeon.hero != null){
			src = Dungeon.hero.belongings.weapon();
		}
		return Math.max(0, val(used(src), Affix.KILL_HEAL));
	}

	/**
	 * 英雄阵营击杀结算入口（Mob.die 统一钩子调用）：
	 * 击杀回血——基础值先吃「统一治疗增幅」（艾黎/回归基本功），再走 Hero.heal
	 * （同时吃重伤削减与治疗护盾增幅）。附伤/技能词条击杀同样走本入口（killCause 已归因到英雄）。
	 */
	public static void onHeroAlignedKill(Hero hero, Object killCause){
		if (hero == null || !hero.isAlive()) return;
		int heal = killHealAmount(killCause);
		if (heal <= 0) return;
		heal = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.ampHeal(hero, heal);
		if (heal <= 0) return;
		hero.heal(heal);
		if (hero.sprite != null){
			hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
		}
	}

	//=============== 法杖词条 / 新增战斗词条（第二期：45 法伤、47 双重飞弹、48 双重施法、55/56 装甲充能） ===============

	/** ㊺ 法伤·最小值（打包 value 高两位；src = 施法法杖本体）。 */
	public static int magicDamageMin(Object src){
		int v = packedMagicDamage(src);
		return v <= 0 ? 0 : v / 100;
	}

	/** ㊺ 法伤·最大值（打包 value 低两位）。 */
	public static int magicDamageMax(Object src){
		int v = packedMagicDamage(src);
		int mx = v <= 0 ? 0 : v % 100;
		//蛮族皮甲（2026-11-18）：最大法伤 -2（最低 0）
		if (mx > 0 && hero() != null && hero().belongings != null
				&& hero().belongings.armor() instanceof
						com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
			mx = Math.max( 0, mx -
					com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.MAGIC_FLAT_MAX_PENALTY );
		}
		return mx;
	}

	/** 法伤打包值（value = 最小*100 + 最大；非法/负数一律当 0，取负会让高低位解析全错）。 */
	private static int packedMagicDamage(Object src){
		if (noHero()) return 0;
		return Math.max(0, val(wandItem(src), Affix.MAGIC_DAMAGE));
	}

	/** ㊼ 双重飞弹：追加一发魔法飞弹的概率（0~1；src = 施法法杖本体）。 */
	public static float doubleBoltChance(Object src){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, val(wandItem(src), Affix.DOUBLE_BOLT) / 100f));
	}

	/** ㊽ 双重施法：法术效果再施放一次的概率（0~1；src = 施法法杖本体）。 */
	public static float doubleCastChance(Object src){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, val(wandItem(src), Affix.DOUBLE_CAST) / 100f));
	}

	/** 55 充能重置：使用护甲主动技时重置其充能的概率（0~1；仅神器词条）。 */
	public static float chargeResetChance(){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, equipped(Affix.CHARGE_RESET) / 100f));
	}

	/** 56 击杀回充：击杀时回复护甲主动技充能的概率（0~1；仅近战武器与法杖）。 */
	public static float chargeOnKillChance(Item attacking){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, val(used(attacking), Affix.CHARGE_ON_KILL) / 100f));
	}

	//=============== 精灵魔法石词条（76~78，2026-10-29） ===============

	public static float growthMagicChance(){
		return Math.max(0f, Math.min(1f, equipped(Affix.GROWTH_MAGIC) / 100f));
	}

	public static float natureHealingChance(){
		return Math.max(0f, Math.min(1f, equipped(Affix.NATURE_HEALING) / 100f));
	}

	public static float petGrowthChance(){
		return Math.max(0f, Math.min(1f, equipped(Affix.PET_GROWTH) / 100f));
	}

	//=============== 神器稀有词条（73~75，2026-10-25） ===============

	/** 73 套娃宝箱：开启普通宝箱后触发子宝箱的概率（0~1；神器位 + 副槽合计）。 */
	public static float matryoshkaChance(){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, equipped(Affix.MATRYOSHKA) / 100f));
	}

	/** 74 更好词条：之后新掷词条的高值区间概率 +X 个百分点、稀有词条保留权重 +X 个百分点（0~1）。 */
	public static float betterAffixBoost(){
		if (noHero()) return 0f;
		return Math.max(0f, Math.min(1f, equipped(Affix.BETTER_AFFIX) / 100f));
	}

	/** 75 昆虫标本：进入 BOSS 战时造成 BOSS 最大生命值 X% 的物理伤害（0~100）。 */
	public static int insectSpecimenPercent(){
		if (noHero()) return 0;
		return Math.max(0, Math.min(100, equipped(Affix.INSECT_SPECIMEN)));
	}

	//=============== 防具技能词条（63~70，2026-10-16） ===============

	/**
	 * 防具技能词条数值（护甲位 + 神器位合计）。
	 * 这 8 条只出现在这两处（63~69 护甲专属、70 另可出现在神器位；武器/投掷/法杖池均已排除），
	 * 故无需再按作用域区分。负数模式白名单已排除这 8 条，负值不可能出现，故取 ≥0。
	 */
	public static int armorSkillValue( Affix affix ){
		return noHero() ? 0 : Math.max( 0, equipped( affix ) );
	}

	/** 65 愤怒：每损失 5% 生命 → 全来源对敌伤害 +值%（值 = 词条数值）。 */
	public static int angerPercent(){
		return armorSkillValue( Affix.ANGER );
	}
}
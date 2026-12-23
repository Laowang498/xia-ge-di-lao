package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 惊天大变（观察者防守）—— AI 的成长自动化。
 *
 * 为什么必须单独有这一层：AI 不会点界面。玩家升级后要自己开天赋界面花点数、戴天狗面具选子职业、
 * 戴国王王冠选护甲能力；AI 走不了这些窗口，点数会一直堆着。而
 * {@code Hero.talentPointsAvailable(3)} 在 {@code subClass == NONE} 时、{@code (4)} 在
 * {@code armorAbility == null} 时**直接返回 0** —— 不解决那两个「先决条件」，第 3、4 层天赋
 * 永远是锁着的。
 *
 * 设计约束 —— **不送任何东西**。子职业必须背包里真躺着天狗面具、护甲能力必须真躺着国王王冠，
 * 走的是和玩家点界面完全相同的两个结算方法（{@link TengusMask#choose} /
 * {@link KingsCrown#upgradeArmor}），连副作用（天狗子职业送宗门神器、王冠换掉护甲）都一模一样。
 * 道具没打到就什么都不做，第 3/4 层就空着 —— 这是玩家同样要面对的限制，AI 不该有特权。
 *
 * 调用点：{@code HeroAI.decide()} 每回合开头一次。幂等；没东西可选时开销只是几次数组/背包扫描。
 */
public class SpectatorProgression {

	private SpectatorProgression(){}

	/**
	 * 每回合调一次。顺序不能反：先戴道具解锁层数，再花点数 ——
	 * 否则「这一级刚够到第 3 层、同一回合又正好捡到面具」的那一瞬间，条件已经满足却要等下回合。
	 */
	public static void tick( Hero hero ) {
		useProgressionItems( hero );
		spendTalentPoints( hero );
	}

	/** 天狗面具 → 随机子职业；国王王冠 → 随机护甲能力。对应道具不在背包里就什么都不做。 */
	private static void useProgressionItems( Hero hero ) {

		if (hero.subClass == HeroSubClass.NONE) {
			TengusMask mask = hero.belongings.getItem( TengusMask.class );
			HeroSubClass[] ways = hero.heroClass.subClasses();
			if (mask != null && ways != null && ways.length > 0) {
				HeroSubClass way = preferredSubClass( hero.heroClass, ways );
				//choose() 内部读 Item.curUser，而那是 protected static —— 跨包赋不了值。
				//setCurrent(hero) 是它的公开入口（玩家走 execute() 时也设的是同一个字段）。
				mask.setCurrent( hero );
				mask.choose( way );
				HeroAI.diag( "PROG", hero, "戴上" + mask.name() + " -> 子职业 " + way.name() );
			}
		}

		if (hero.armorAbility == null) {
			KingsCrown crown = hero.belongings.getItem( KingsCrown.class );
			Armor armor = hero.belongings.armor();
			ArmorAbility[] abilities = hero.heroClass.armorAbilities(hero);
			//没穿甲时 WndChooseAbility 也是直接拦下（crown 的 "naked" 提示），这里保持一致
			if (crown != null && armor != null && abilities != null && abilities.length > 0) {
				ArmorAbility ability = abilities[Random.Int( abilities.length )];
				crown.upgradeArmor( hero, armor, ability );
				HeroAI.diag( "PROG", hero, "戴上" + crown.name() + " -> 护甲能力 " + ability.name() );
			}
		}
	}

	/**
	 * 观察者 AI 子职定向（玩家口径 2026-10-07）：盗贼 → 刺客（刺客的 Preparation 与斗篷伏击契合）、
	 * 法师 → 术士（法杖命中挂灵魂印记）。其余职业（含战士）回退随机，保持原行为不变。
	 */
	private static HeroSubClass preferredSubClass( HeroClass cls, HeroSubClass[] ways ) {
		HeroSubClass want = null;
		if (cls == HeroClass.ROGUE)      want = HeroSubClass.ASSASSIN;
		else if (cls == HeroClass.MAGE)  want = HeroSubClass.WARLOCK;
		if (want != null) {
			for (HeroSubClass w : ways) if (w == want) return want;
		}
		return ways[Random.Int( ways.length )];
	}

	/** 把每一层「已解锁、还有未花点数、且有天赋能继续升」的点数随机花完。 */
	private static void spendTalentPoints( Hero hero ) {
		int spent = 0;
		//上限纯属防呆：满级 31 级总共也就 30 点，不可能一回合花掉 64。
		//真触发上限说明 upgradeTalent 没能把点数减下去（重复选中同一个已满天赋之类），
		//那种时候宁可少花也不能在这个循环里挂死。
		for (int guard = 0; guard < 64; guard++) {
			Talent t = pickUpgradable( hero );
			if (t == null) break;
			hero.upgradeTalent( t );
			spent++;
		}
		if (spent > 0) {
			HeroAI.diag( "PROG", hero, "自动花掉 " + spent + " 点天赋" );
		}
	}

	/** 随机挑一个能升的天赋；一个都没有返回 null。 */
	private static Talent pickUpgradable( Hero hero ) {
		ArrayList<Talent> pool = new ArrayList<>();
		for (int tier = 1; tier <= Talent.MAX_TALENT_TIERS; tier++) {
			//tier 是 1-based：Hero.talentPointsAvailable(tier) 内部走 talents.get(tier-1)，
			//传 0 会 ArrayList.get(-1) 直接抛（这个坑踩过一次，别再改回去）。
			if (tier - 1 >= hero.talents.size()) break;
			if (hero.talentPointsAvailable( tier ) <= 0) continue;
			for (Talent t : hero.talents.get( tier - 1 ).keySet()) {
				if (hero.pointsInTalent( t ) < t.maxPoints()) pool.add( t );
			}
		}
		if (pool.isEmpty()) return null;
		return pool.get( Random.Int( pool.size() ) );
	}
}

/*
 * 宝可梦模式·性格/等级结算中心
 *
 * 统一提供攻击、防御、命中、闪避、攻速、移速、技能增幅/抗性、
 * 冷却/耗蓝/回蓝、受伤、治疗护盾、负面时长、察觉、等级加成等乘区。
 * 非宝可梦单位一律返回中性值。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.watabou.utils.Random;

import java.util.Arrays;
import java.util.HashSet;

public final class PokemonCombat {

	private PokemonCombat(){}

	private static final HashSet<String> NEGATIVE_BUFFS = new HashSet<>(Arrays.asList(
			"Poison", "Bleeding", "Burning", "Corrosion", "Acid", "Weakness", "Slow",
			"Paralysis", "Chill", "Frozen", "Dazed", "Blindness", "Vertigo", "Terror",
			"Amok", "Charm", "Sleep", "MagicalSleep", "Doom", "Hex", "PetBleed", "Shock", "Wither"
	));

	public static PokemonNature nature( Char ch ){
		if (!(ch instanceof Mob)) return null;
		Mob m = (Mob)ch;
		if (m.pokeNature < 0 && !(m instanceof TamedMob)){
			m.ensurePokeProfile();
		}
		return PokemonNature.of( m.pokeNature );
	}

	public static boolean inCombat( Char ch ){
		return ch instanceof Mob && ((Mob)ch).enemyTarget() != null;
	}

	private static boolean wildLeveled( Char ch ){
		return ch instanceof Mob && !(ch instanceof TamedMob);
	}

	// ==================== 等级加成（只作用于野怪；宠物在捕获/升级时已烘焙） ====================

	public static int levelDamageBonus( Char ch ){
		return wildLeveled( ch ) ? Math.max( 0, ((Mob)ch).pokeLevel - 1 ) : 0;
	}

	public static int levelAccEvaBonus( Char ch ){
		return wildLeveled( ch ) ? PokemonLevel.accEvaBonus( ((Mob)ch).pokeLevel ) : 0;
	}

	public static int levelDrBonus( Char ch ){
		return wildLeveled( ch ) ? PokemonLevel.drBonus( ((Mob)ch).pokeLevel ) : 0;
	}

	// ==================== 基础属性 ====================

	public static float attackMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null) return 1f;
		float pct = n.attackPct;
		//血性：每损失 5% 生命 +2% 攻击
		if (n.hpLossAttackPer5Pct > 0f && ch.HT > 0){
			float lost = Math.max( 0f, (ch.HT - ch.HP) / (float)ch.HT );
			int stacks = (int)(lost / 0.05f);
			pct += n.hpLossAttackPer5Pct * stacks;
		}
		return Math.max( 0.1f, 1f + pct );
	}

	public static float defenseMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		return n == null ? 1f : Math.max( 0f, 1f + n.defensePct );
	}

	public static float accuracyMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		float base = 1f;
		if (n != null){
			if (ch instanceof Mob){
				Mob m = (Mob)ch;
				//专注：脱战重置
				if (m.enemyTarget() == null) m.pokeFocusStacks = 0;
				if (n.focusPerMissPct > 0f && m.pokeFocusStacks > 0){
					base = Math.max( 0.2f, 1f + n.accuracyPct + n.focusPerMissPct * m.pokeFocusStacks );
				} else {
					base = Math.max( 0.2f, 1f + n.accuracyPct );
				}
			} else {
				base = Math.max( 0.2f, 1f + n.accuracyPct );
			}
		}
		//苍蝇·扰乱：每层 -10%，最多 10 层（可压到 0%）
		return Math.max( 0f, base
				* com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BuzzDisturb.accuracyMultiplier( ch ) );
	}

	public static float evasionMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		return n == null ? 1f : Math.max( 0.2f, 1f + n.evasionPct );
	}

	/** 返回“攻击间隔倍率”（越大越慢）。 */
	public static float attackDelayMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null) return 1f;
		float pct = n.attackSpeedPct;
		if (inCombat( ch )) pct += n.inCombatSpeedPct;
		return 1f / Math.max( 0.2f, 1f + pct );
	}

	public static float moveSpeedMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null) return 1f;
		float pct = n.moveSpeedPct;
		if (inCombat( ch )){
			pct += n.inCombatSpeedPct;
		} else {
			pct += n.outOfCombatMovePct;
		}
		return Math.max( 0.2f, 1f + pct );
	}

	public static float damageTakenMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		return n == null ? 1f : Math.max( 0f, 1f + n.damageTakenPct );
	}

	// ==================== 技能五属性 ====================

	public static float skillAmpMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		return n == null ? 1f : Math.max( 0f, 1f + n.skillAmpPct );
	}

	public static float skillResistMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null || n.skillResistPct == 0f) return 1f;
		float r = n.skillResistPct;
		float effective = r;
		if (r > 0.5f){
			//超过 50% 的部分按一半折算
			effective = 0.5f + (r - 0.5f) * 0.5f;
		}
		return 1f - effective;
	}

	/** 技能直接伤害：攻击方技能增幅 × 目标技能抗性。DOT 不调用此方法。 */
	public static int skillDamage( Char attacker, Char target, int amount ){
		if (amount <= 0) return 0;
		//宠物技能伤害：波涌余威附伤 / 奥术感知标记敌人
		amount = PetTalentSupport.onPetSkillDamage( attacker, target, amount );
		float mul = skillAmpMultiplier( attacker ) * skillResistMultiplier( target );
		return Math.max( 0, Math.round( amount * mul ) );
	}

	/** 技能冷却：学霸 -10% 冷却速度 → 更长；勇敢 +1 回合。 */
	public static int skillCooldown( Char ch, int base ){
		if (base <= 0) return 0;
		PokemonNature n = nature( ch );
		if (n == null) return base;
		float speed = Math.max( 0.1f, 1f + n.cooldownSpeedPct );
		int cd = Math.max( 1, Math.round( base / speed ) );
		cd += n.cooldownFlat;
		return Math.max( 1, cd );
	}

	/** 技能耗蓝：预留给“蓝量缩减”来源；当前性格不修改。 */
	public static int manaCost( Char ch, int base ){
		return Math.max( 0, base );
	}

	/** 蓝量恢复间隔：蓝量恢复 -50% → 间隔翻倍。 */
	public static int manaRegenInterval( Char ch, int base ){
		return manaRegenInterval( nature( ch ), base );
	}

	/** 精灵球内宠物没有 Char，直接按性格计算蓝量恢复间隔。 */
	public static int manaRegenInterval( PokemonNature n, int base ){
		if (n == null || n.manaRegenPct == 0f) return Math.max( 1, base );
		float speed = Math.max( 0.1f, 1f + n.manaRegenPct );
		return Math.max( 1, Math.round( base / speed ) );
	}

	// ==================== 原版魔抗 / 治疗护盾 ====================

	/** 爽朗：+1~4 原版魔抗（加入 AntiMagic.RESISTS 的固定区间掷点）。 */
	public static int magicResistRoll( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null || n.magicResistMax <= 0) return 0;
		int lo = Math.min( n.magicResistMin, n.magicResistMax );
		int hi = Math.max( n.magicResistMin, n.magicResistMax );
		return Random.NormalIntRange( lo, hi );
	}

	/** 慈爱/仁爱/慈悲：只作用于对自己施加的治疗/护盾。 */
	public static float healShieldMultiplier( Char ch ){
		PokemonNature n = nature( ch );
		return n == null ? 1f : Math.max( 0f, 1f + n.healShieldPct );
	}

	// ==================== 负面效果时长 ====================

	public static float debuffDurationFactor( Char ch, Class<?> effect ){
		PokemonNature n = nature( ch );
		if (n == null || n.negativeDurationPct == 0f || effect == null) return 1f;
		if (!isNegative( effect )) return 1f;
		return Math.max( 0.1f, 1f + n.negativeDurationPct );
	}

	public static boolean isNegative( Class<?> c ){
		Class<?> k = c;
		while (k != null){
			if (NEGATIVE_BUFFS.contains( k.getSimpleName() )) return true;
			k = k.getSuperclass();
		}
		return false;
	}

	// ==================== 专注 / 警觉 ====================

	public static void onMiss( Char attacker ){
		PokemonNature n = nature( attacker );
		if (n == null || n.focusPerMissPct <= 0f || !(attacker instanceof Mob)) return;
		Mob m = (Mob)attacker;
		int maxStacks = Math.max( 1, Math.round( n.focusMaxPct / n.focusPerMissPct ) );
		m.pokeFocusStacks = Math.min( maxStacks, m.pokeFocusStacks + 1 );
	}

	/** 警觉：移动时按概率显型 1 格内隐藏陷阱/埋藏物资。 */
	public static void onMove( Char ch ){
		PokemonNature n = nature( ch );
		if (n == null || n.awarenessPct <= 0f || Dungeon.level == null) return;
		if (Random.Float() >= n.awarenessPct) return;

		int w = Dungeon.level.width();
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int cell = ch.pos + dx + dy * w;
				if (cell < 0 || cell >= Dungeon.level.length()) continue;
				Trap trap = Dungeon.level.traps.get( cell );
				if (trap != null && trap.active && !trap.visible){
					trap.reveal();
				}
				Heap heap = Dungeon.level.heaps.get( cell );
				if (heap != null){
					heap.revealBuried();
				}
			}
		}
	}

	// ==================== 显示 ====================

	public static String signedPct( float v ){
		int p = Math.round( v * 100f );
		return (p >= 0 ? "+" : "" ) + p + "%";
	}

	/** 五属性一行（技能缩减/蓝量缩减预留给后续来源，性格不修改）。 */
	public static String fiveStatLine( Char ch ){
		return fiveStatLine( nature( ch ) );
	}

	public static String fiveStatLine( PokemonNature n ){
		if (n == null) return "";
		StringBuilder sb = new StringBuilder();
		sb.append( "技能增幅 " ).append( signedPct( n.skillAmpPct ) );
		sb.append( "　技能缩减 " ).append( signedPct( 0f ) );
		sb.append( "　蓝量缩减 " ).append( signedPct( 0f ) );
		sb.append( "　技能抗性 " ).append( signedPct( n.skillResistPct ) );
		sb.append( "　蓝量恢复 " ).append( signedPct( n.manaRegenPct ) );
		if (n.magicResistMax > 0){
			sb.append( "　魔抗 +" ).append( Math.min( n.magicResistMin, n.magicResistMax ) )
					.append( "~" ).append( Math.max( n.magicResistMin, n.magicResistMax ) );
		}
		return sb.toString();
	}
}

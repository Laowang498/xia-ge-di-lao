/*
 * 不死之甲（2026-11-03）
 *
 * 3 阶链甲：抵挡 0 ~ 5+2×lvl，力量 14（三角数衰减）。
 * - 战斗中生命低于 12% 时立刻恢复 5+3×lvl 点，然后每回合恢复 (3+1×lvl) + 5% 已损生命；
 * - 每次触发叠加 1 层衰减：后续恢复量 ×max(0, 1−0.2×层数)，每层独立 200 回合后过期
 *   （见 UndyingRegen；血量回升后再次跌破 12% 会重新触发并再叠一层）；
 * - 限制：极度饥饿不恢复；单次恢复 ≤ 12% 当前最大生命；不受治疗增幅影响（直接 HP 写入）；
 *   每回合恢复飘字显示实际值；
 * - 掉落（全部受全局 2 件计数约束，Dungeon.undyingArmorDropped）：
 *   仅僵尸层（RuinedCityLevel 主题判定，试炼局不掉）的 3 阶池；
 *   6 层商店 2% 概率替换护甲位；亡灵女王死亡 15% 概率掉落；
 *   装甲僵尸（HeavyZombie）10% 概率携带并正常触发效果（首次致命伤害无效化，限一次）；
 * - 购买价比同阶原版护甲高 15%（value() = vanillaValue×1.15）；
 *   出售价比同阶原版高 20%（Shopkeeper.playerSellValue 特判）。
 * 开发注释（不入游戏文案）：每级+2最大抵挡值，+3立刻恢复血量值，+1每回合恢复基础值。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class UndyingArmor extends Armor {

	/** 低血触发阈值：12% 最大生命。 */
	public static final float TRIGGER_HP_FRACTION = 0.12f;
	/** 单次恢复上限：12% 当前最大生命。 */
	public static final float HEAL_CAP_FRACTION = 0.12f;
	/** 每层衰减幅度：-20%。 */
	public static final float DECAY_PER_STACK = 0.2f;
	/** 每层衰减持续回合数。 */
	public static final int DECAY_TURNS = 200;
	/** 每回合恢复中「已损生命」的百分比。 */
	public static final float MISSING_HP_FRACTION = 0.05f;

	{
		image = ItemSpriteSheet.UNDYING_ARMOR;
	}

	public UndyingArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 5 + 2 * Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		int req = Math.max( 1, 14 - (int) ((Math.sqrt( 8 * Math.max( 0, lvl ) + 1 ) - 1) / 2) );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		return Math.max( 1, Math.round( vanillaValue() * 1.15f ) );
	}

	//==================== 技能数值（单一来源：info / WndUpgrade / UndyingRegen 共用） ====================

	/** 触发时立刻恢复量：5 + 3×lvl。 */
	public static int burstHeal( int lvl ) {
		return 5 + 3 * Math.max( 0, lvl );
	}

	/** 每回合恢复基础值：3 + lvl。 */
	public static int regenBase( int lvl ) {
		return 3 + Math.max( 0, lvl );
	}

	/** 衰减乘数：max(0, 1 − 0.2×层数)。 */
	public static float decayMultiplier( int stacks ) {
		return Math.max( 0f, 1f - DECAY_PER_STACK * stacks );
	}

	/** 单次恢复值封顶：≤ 12% 当前最大生命。 */
	public static int capHeal( int amount, int maxHP ) {
		return Math.min( amount, Math.round( maxHP * HEAL_CAP_FRACTION ) );
	}

	@Override
	public String info() {
		return super.info() + "\n" + Messages.get( this, "effect",
				Math.round( TRIGGER_HP_FRACTION * 100 ),
				burstHeal( 0 ), regenBase( 0 ),
				Math.round( MISSING_HP_FRACTION * 100 ) );
	}

	//==================== Buff 生命周期（UndyingRegen） ====================

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok) {
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UndyingRegen.class );
		}
		return ok;
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		//读档兜底：装备位恢复时补挂恢复 Buff（act 内有 instanceof 自检）
		if (ch instanceof Hero && ((Hero) ch).belongings != null
				&& ((Hero) ch).belongings.armor() == this) {
			Buff.affect( (Hero) ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UndyingRegen.class );
		}
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok && single) {
			Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UndyingRegen.class );
		}
		return ok;
	}
}

/*
 * 宝可梦模式·图鉴说明文案
 *
 * 只服务于「说明 → 属性 / 特性」两段：
 *  - 属性克制表直接由 PetElement.beats() 反推，保证与实战结算一致；
 *  - 特性说明按 TamedMob / WildMonsterTraits 的当前实现口径编写。
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;

public final class PokemonCodexText {

	private PokemonCodexText(){}

	/** 特性实际作用（与当前战斗实现一致）。 */
	public static String traitDesc( PetTrait t ){
		switch (t){
			case SOFT:
				return "单次受到的物理伤害超过 10 时，减免 6 点（最低 1）。";
			case POISON_IMMUNE:
				return "免疫中毒。";
			case SLEEP_IMMUNE:
				return "免疫睡眠。";
			case SLOW:
				return "移动速度 -30%，攻击间隔 +25%；免疫魅惑、狂暴与恐惧。";
			case WATER_GUARD:
				return "水属性伤害 -40%；站在水面每回合 +1 护盾（上限 8 + 15% 最大生命），离水每回合 -2。";
			case CHARGE_GUARD:
				return "电属性伤害 -40%；受到电伤后 6 回合内攻击 +10%、攻速 +30%、蓝量回复提升。";
			case FIRE_GUARD:
				return "火属性伤害 -40%，免疫灼烧。";
			case INTIMIDATE:
				return "进入战斗时，3 格内敌人虚弱 2 回合（每场战斗一次）。";
			case SILENCE:
				return "展示用：使敌人的主动技能进入冷却，暂未实装。";
			case RUSH:
				return "展示用：进入战斗时获得短距闪现，暂未实装。";
			case SPORE:
				return "受到伤害后向周围 1 格散发毒雾（2 回合内置冷却）。";
			case STATIC:
				return "受到伤害时 25% 概率释放十字闪电链，造成 3~7 + 等级 的雷属性伤害。";
			case STRONG:
				return "攻击 +15%；最大生命 +15%（至少 +8）。";
			case MAGE:
				return "蓝量上限 +10；每 4 回合恢复 1 点蓝量（普通为 5 回合）。";
			case STONE_GARGOYLE:
				return "每有 1 个敌人正在索敌自身，防御区间的最小值与最大值各 +1。";
			case ADAPTABLE:
				return "宠物在场上每 2 倍精灵球恢复间隔恢复 1 点生命；野怪脱战 3 回合后每 2 回合恢复 1 点生命。";
			default:
				return "暂无说明。";
		}
	}

	/** 是否已实装（沉默/冲锋只展示）。 */
	public static boolean traitImplemented( PetTrait t ){
		return t != PetTrait.SILENCE && t != PetTrait.RUSH;
	}

	/** 该属性克制的属性列表，如「木、土」。 */
	public static String beatsText( PetElement e ){
		StringBuilder sb = new StringBuilder();
		for (PetElement o : PetElement.values()){
			if (PetElement.beats( e, o )){
				if (sb.length() > 0) sb.append( "、" );
				sb.append( o.cn );
			}
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}

	/** 克制该属性的属性列表，如「金、毒」。 */
	public static String beatenByText( PetElement e ){
		StringBuilder sb = new StringBuilder();
		for (PetElement o : PetElement.values()){
			if (PetElement.beats( o, e )){
				if (sb.length() > 0) sb.append( "、" );
				sb.append( o.cn );
			}
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 孤注一掷赌约：使用「孤注一掷」后立下的负面标记（独立于护盾存在）。
 * - 本层内受到敌方单位攻击伤害且实际损失生命值 → 立刻受到 999 点物理伤害（一次性，随后赌约解除）；
 * - 换层（Dungeon.depth 变化）→ 赌约与护盾一同解除；
 * - 持续 150 回合到期未触发 → 赌注赢下，安然解除。
 * 999 伤害为直接结算：不吃护甲减免、不走 attack() 格挡路径（巨石之甲/不灭之盾均拦不住）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class AllInCurse extends Buff {

	/** 赌约持续回合（与护盾一致） */
	public static final float CURSE_TURNS = 150f;
	/** 触发惩罚：999 点物理伤害 */
	public static final int PENALTY_DAMAGE = 999;

	{
		type = buffType.NEGATIVE;
	}

	private int boundFloor;
	private float left = CURSE_TURNS;

	/** 使用「孤注一掷」时挂载（重复使用会重置） */
	public static void attach( Hero hero ){
		AllInCurse c = Buff.affect( hero, AllInCurse.class );
		c.boundFloor = Dungeon.depth;
		c.left = CURSE_TURNS;
	}

	/**
	 * Hero.damage 钩子：受到敌方单位攻击且**真实生命值下降**（HP 比受伤前低）时调用。
	 * 注意：不能用 effectiveDamage&gt;0 判定——孤注一掷自带护盾挡下伤害时护盾掉、HP 不掉，
	 * effectiveDamage 仍 &gt;0，会把"血没掉"也误判为赌约失败（见 Hero.damage 调用处）。
	 * 楼层不匹配（理论不会发生，双保险）→ 静默解除；匹配 → 触发惩罚。
	 */
	public static void onHeroAttackHpLoss( Hero hero ){
		AllInCurse c = hero.buff( AllInCurse.class );
		if (c == null) return;

		if (Dungeon.depth != c.boundFloor){
			c.detach();
			return;
		}

		//赌约与护盾一并解除，随后立刻结算惩罚
		AllInShield s = hero.buff( AllInShield.class );
		if (s != null) s.detach();
		c.detach();

		GLog.w( "孤注一掷：你的生命值因攻击而流失，赌注输了！" );
		Sample.INSTANCE.play( Assets.Sounds.CURSED );
		//直接伤害调用：src 非 Char（不进 attack 路径，护甲/格挡天然不生效），基本必死
		hero.damage( PENALTY_DAMAGE, AllInCurse.class );
	}

	@Override
	public boolean act() {
		//换层解除：离开使用楼层时赌约立刻消失
		if (Dungeon.depth != boundFloor){
			GLog.i( "孤注一掷：你离开了本层，赌约解除。" );
			detach();
			return true;
		}
		left -= TICK;
		if (left <= 0){
			GLog.p( "孤注一掷：赌约到期，你安然无恙地赢下了赌注。" );
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.3f, 0.25f );
	}

	@Override
	public String toString() {
		return "孤注一掷(赌约)";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "使用孤注一掷时立下的赌约：本层内你受到攻击伤害导致生命值损失时，"
				+ "将立刻受到 " + PENALTY_DAMAGE + " 点物理伤害（基本必死）。\n"
				+ "剩余 " + (int)Math.ceil(left) + " 回合；离开本层即解除。";
	}

	private static final String BOUND_FLOOR = "bound_floor";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BOUND_FLOOR, boundFloor );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		boundFloor = bundle.getInt( BOUND_FLOOR );
		left = bundle.getFloat( LEFT );
	}
}

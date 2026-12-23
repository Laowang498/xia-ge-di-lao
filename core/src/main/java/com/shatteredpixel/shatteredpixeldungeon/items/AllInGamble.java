/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 孤注一掷：世界小概率刷新的稀有消耗品（RegularLevel，4%，占用一个随机物品位）。
 * 使用：获得 175 点护盾，持续 150 回合（不衰减），同时在状态栏立下可见的"赌约"——
 *   本层内受到敌方单位攻击伤害且实际损失生命值时，立刻受到 999 点物理伤害（基本必死）；
 *   护盾与赌约绑定使用楼层，换层即整体解除；150 回合到期未触发则安然赢下赌注。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllInCurse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllInShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class AllInGamble extends Item {

	{
		image = ItemSpriteSheet.ALL_IN_GAMBLE;

		stackable = true;

		defaultAction = AC_USE;

		bones = false;
	}

	private static final String AC_USE = "USE";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_USE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_USE )) {

			curUser = hero;

			//1) 175 点护盾（不衰减，绑定本层）
			AllInShield shield = Buff.affect( hero, AllInShield.class );
			shield.setup( Dungeon.depth );

			//2) 赌约（负面标记，绑定本层）
			AllInCurse.attach( hero );

			GLog.p( "孤注一掷：获得 " + AllInShield.SHIELD_VALUE + " 点护盾，持续 "
					+ (int)AllInShield.SHIELD_TURNS + " 回合。但赌约已立下——本层内若因攻击伤害损失生命值，将立刻受到 "
					+ AllInCurse.PENALTY_DAMAGE + " 点物理伤害！" );
			Sample.INSTANCE.play( Assets.Sounds.EVOKE );

			consumeOne( hero );
		}
	}

	/** 消耗 1 件（叠放数量减一，减到 0 则从背包移除）并消耗 1 回合 */
	//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事（BUG 056 教训）
	private void consumeOne( Hero hero ){
		if (quantity() > 1){
			quantity( quantity() - 1 );
			updateQuickslot();
		} else {
			detach( hero.belongings.backpack );
		}
		hero.spendAndNext( 1f );
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//售出价 300 金币（与升级套件一致）
	@Override
	public int value() {
		return 300 * quantity;
	}
}

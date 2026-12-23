/*
 * 虾哥地牢 - 魅力「谈判」窗（魅魔 / 前女友，2026-10-25）
 *
 * 用户口径：
 *  - 仅男角色 + 有魅力点数时可长按魅魔/前女友打开；
 *  - 失败可重试（每次尝试消耗 1 回合），成功后魅魔/前女友消失；
 *  - 永野一夏事件中的前女友成功后改为「女友」随从；
 *  - 榨干 5 层时不再回血，改为直接扣除 15% 最大生命值。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drained;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EinoExGirlfriend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

public class WndSuccubusTalk extends WndOptions {

	private final Succubus succubus;

	private WndSuccubusTalk( Succubus succubus ){
		super( succubus.sprite(),
				Messages.titleCase( succubus.name() ),
				Messages.get( WndSuccubusTalk.class, "body" ),
				Messages.get( WndSuccubusTalk.class, "option_negotiate" ),
				Messages.get( WndSuccubusTalk.class, "option_cancel" ) );
		this.succubus = succubus;
	}

	/** 长按入口：条件由调用方先筛过，这里再兜底一次。 */
	public static void show( Succubus succubus ){
		if (succubus == null || !succubus.isAlive()) return;
		if (Dungeon.hero == null || !Dungeon.hero.ready) return;
		if (!CharmInteractions.canCharmMaleInteraction()) return;
		GameScene.show( new WndSuccubusTalk( succubus ) );
	}

	@Override
	protected void onSelect( int index ){
		if (index != 0) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || succubus == null || !succubus.isAlive()) return;
		if (!CharmInteractions.canCharmMaleInteraction()) return;

		boolean success = CharmInteractions.rollSuccess();
		boolean eventEx = succubus instanceof EinoExGirlfriend;

		if (!success){
			// 失败：保持敌对/中立现状，可再次长按重试；每次尝试消耗 1 回合
			hero.spendAndNext( 1f );
			if (!hero.isAlive() || !succubus.isAlive()) return;
			GameScene.show( new WndTitledMessage( succubus.sprite(),
					Messages.titleCase( succubus.name() ),
					Messages.get( WndSuccubusTalk.class, "fail" ) ) );
			return;
		}

		int stacks = hero.buff( Drained.class ) == null ? 0 : hero.buff( Drained.class ).stacks();
		if (stacks >= Drained.MAX_STACKS){
			// 5 层：不再回血，直接扣 15% 最大生命值
			DrainRitual.applyOverflowPenalty( hero );
			if (hero.isAlive()) hero.spendAndNext( 1f );
			// 交给 Actor 线程移除/转换，避免渲染线程直接改 NPC 队列；玩家已死则不再生成随从
			if (hero.isAlive()) DrainRitual.resolveCharmSource( succubus, true, eventEx, false );
			return;
		}

		// 1~4 层：进入黑屏演出；结束后 +1 层榨干（500 回合）
		DrainRitual.begin( succubus, eventEx, false );
	}
}

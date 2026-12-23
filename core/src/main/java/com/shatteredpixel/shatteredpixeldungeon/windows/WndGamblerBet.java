/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 赌徒房下注窗（输入式，基于 WndTextInput 先例）：
 * - 正文显示双方怪名（蓝方在上半场 / 红方在下半场）与当前金币；
 * - 输入框填写押注金额；正按钮=押蓝方赢、负按钮=押红方赢；
 * - 金额交给 GamblerMerchant 校验并扣款开局（非法金额仅提示、不扣款）。
 * 注：WndTextInput 的键盘回车键固定触发正按钮（押蓝方），与既有死亡笔记等窗口行为一致。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GamblerMerchant;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class WndGamblerBet extends WndTextInput {

	private final GamblerMerchant merchant;

	public WndGamblerBet( GamblerMerchant merchant ) {
		super( Messages.get( WndGamblerBet.class, "title" ),
				Messages.get( WndGamblerBet.class, "body",
						merchant.duelistName( GamblerMerchant.TEAM_BLUE ),
						merchant.duelistName( GamblerMerchant.TEAM_RED ),
						Dungeon.gold ),
				"", 8, false,
				Messages.get( WndGamblerBet.class, "bet_blue",
						merchant.duelistName( GamblerMerchant.TEAM_BLUE ) ),
				Messages.get( WndGamblerBet.class, "bet_red",
						merchant.duelistName( GamblerMerchant.TEAM_RED ) ),
				7, 5, 7 );

		this.merchant = merchant;
	}

	//允许点击窗口外的空白处（或返回键）关闭下注窗，不影响已下注状态
	@Override
	public void onBackPressed() {
		hide();
	}

	@Override
	public void onSelect( boolean positive, String text ) {
		if (merchant == null) return;

		int amount;
		try {
			amount = Integer.parseInt( text.trim() );
		} catch (NumberFormatException e) {
			amount = -1;
		}

		merchant.placeBet( positive ? GamblerMerchant.TEAM_BLUE : GamblerMerchant.TEAM_RED, amount );
	}
}
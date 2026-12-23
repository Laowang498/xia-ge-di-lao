/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom event coordinator.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;

/**
 * 「恶魔与人类」事件房编排器（2026-11-04）。
 *
 * 事件角色（挂在骑士/恶魔身上，随存档序列化）：
 *   ROLE_NONE=0 控制台刷出等非事件单位；ROLE_DUEL=1 决斗对峙；ROLE_ASSISTED=2 被帮助方；
 *   ROLE_HOSTILE=3 被玩家攻击（对玩家敌对，奖励作废）。
 *
 * 编排规则（用户口径）：
 *  - 玩家进入事件房 → 双方对话 + 「帮助谁？」选项（可关闭，关闭后双方继续互斗）；
 *  - A 帮骑士 → 骑士 ALLY 协助；B 帮恶魔 → 恶魔 ALLY 协助；另一方保持 ENEMY；
 *  - 玩家攻击任意一方 → 被攻击方转为对玩家敌对（ROLE_HOSTILE），
 *    若事件尚未表态则视同选择帮助另一方（D14）；
 *  - 帮骑士且恶魔全灭 → 骑士随从化；帮恶魔且骑士死亡 → 恶魔转为 BOSS 战助手。
 */
public class DemonHumanEvent {

	//===================== 对话与选择 =====================

	/** 检查是否触发开场对话（由骑士/恶魔每回合调用，一次性）。 */
	public static boolean tryTriggerIntro( BraveKnight knight, DemonImp demon ) {
		if (knight == null || demon == null) return false;
		if (knight.introShown || demon.introShown) return false;
		if (knight.eventRole != BraveKnight.ROLE_DUEL || demon.eventRole != DemonImp.ROLE_DUEL) return false;
		if (!knight.heroInDuelBounds()) return false; // 玩家进入房间才触发

		knight.introShown = true;
		demon.introShown = true;
		showIntro( knight, demon );
		return true;
	}

	private static void showIntro( final BraveKnight knight, final DemonImp demon ) {
		final String text = Messages.get( DemonHumanEvent.class, "intro" );
		com.watabou.noosa.Game.runOnRenderThread( new com.watabou.utils.Callback() {
			@Override
			public void call() {
				GameScene.show( new WndOptions(
						Messages.get( DemonHumanEvent.class, "title" ),
						text,
						Messages.get( DemonHumanEvent.class, "choice_knight" ),
						Messages.get( DemonHumanEvent.class, "choice_demon" )
				) {
					private boolean applied = false;

					@Override
					protected void onSelect( int index ) {
						applied = true;
						applyChoice( index, knight, demon );
					}

					@Override
					public void hide() {
						super.hide();
						//【2026-11-05 修复】关闭窗口（不表态）也必须正式开打——原口径注释
						//"关闭后双方继续互斗"未实现，窗口一关双方永久 PASSIVE 站桩成死房。
						//选择按钮的 hide() 先于 onSelect 触发，此时 applied 仍为 false，
						//这里提前开打一次是幂等操作，随后 applyChoice 照常兑现表态。
						if (!applied) {
							applyChoice( -1, knight, demon );
						}
					}
				} );
			}
		} );
	}

	/** 选项兑现：A 帮骑士 / B 帮恶魔；index=-1 表示玩家关闭窗口（不表态，双方直接互斗）。 */
	public static void applyChoice( int index, BraveKnight knight, DemonImp demon ) {
		if (knight == null || demon == null) return;
		if (index != -1 && knight.duelBegun) return; //幂等：已兑现过则跳过（hide 先于 onSelect 的重复触发）

		//对话结束后决斗正式开始（无论是否表态）
		knight.duelBegun = true;
		demon.duelBegun = true;

		if (index == 0) {
			knight.setEventRole( BraveKnight.ROLE_ASSISTED );
			knight.alignment = Char.Alignment.ALLY;
			GLog.n( Messages.get( DemonHumanEvent.class, "help_knight" ) );
		} else if (index == 1) {
			demon.setEventRole( DemonImp.ROLE_ASSISTED );
			demon.alignment = Char.Alignment.ALLY;
			GLog.n( Messages.get( DemonHumanEvent.class, "help_demon" ) );
		}

		//互相锁定对手，立即开打
		knight.aggro( demon );
		demon.aggro( knight );
	}

	//===================== 玩家介入（D14） =====================

	/** 玩家对事件单位造成伤害时的角色联动（由骑士/恶魔 damage 覆写调用）。 */
	public static void onHeroAttack( BraveKnight knight, DemonImp demon, Char victim ) {
		if (victim == knight) {
			if (knight.eventRole == BraveKnight.ROLE_DUEL) {
				knight.setEventRole( BraveKnight.ROLE_HOSTILE );
				knight.duelBegun = true;
				//介入即视同帮助恶魔（若恶魔尚在决斗）
				if (demon != null && demon.eventRole == DemonImp.ROLE_DUEL) {
					demon.setEventRole( DemonImp.ROLE_ASSISTED );
					demon.alignment = Char.Alignment.ALLY;
					demon.duelBegun = true;
					GLog.n( Messages.get( DemonHumanEvent.class, "intervene_demon" ) );
				}
			} else if (knight.eventRole == BraveKnight.ROLE_ASSISTED) {
				//攻击被帮方：奖励作废，转为敌对
				knight.setEventRole( BraveKnight.ROLE_HOSTILE );
				knight.alignment = Char.Alignment.ENEMY;
				GLog.n( Messages.get( DemonHumanEvent.class, "betray_knight" ) );
			}
		} else if (victim == demon) {
			if (demon.eventRole == DemonImp.ROLE_DUEL) {
				demon.setEventRole( DemonImp.ROLE_HOSTILE );
				demon.duelBegun = true;
				//介入即视同帮助骑士（若骑士尚在决斗）
				if (knight != null && knight.eventRole == BraveKnight.ROLE_DUEL) {
					knight.setEventRole( BraveKnight.ROLE_ASSISTED );
					knight.alignment = Char.Alignment.ALLY;
					knight.duelBegun = true;
					GLog.n( Messages.get( DemonHumanEvent.class, "intervene_knight" ) );
				}
			} else if (demon.eventRole == DemonImp.ROLE_ASSISTED) {
				demon.setEventRole( DemonImp.ROLE_HOSTILE );
				demon.alignment = Char.Alignment.ENEMY;
				GLog.n( Messages.get( DemonHumanEvent.class, "betray_demon" ) );
			}
		}
	}

	//===================== 胜负结算 =====================

	/**
	 * 每回合胜负检查（由骑士/恶魔 act 调用）。
	 * 帮骑士且恶魔全灭 → 骑士随从化；帮恶魔且骑士死亡 → 恶魔转 BOSS 战助手。
	 */
	public static void checkOutcome( BraveKnight knight, DemonImp demon ) {
		if (knight != null && knight.eventRole == BraveKnight.ROLE_ASSISTED && !knight.allyConverted) {
			if (!anyAlive( DemonImp.class, knight )) {
				knight.becomeAlly();
			}
		}
		if (demon != null && demon.eventRole == DemonImp.ROLE_ASSISTED && !demon.assistantConverted) {
			if (!anyAlive( BraveKnight.class, demon )) {
				demon.becomeAssistant();
			}
		}
	}

	/** 场上是否还有该类型、与本事件相关（eventRole>0）且存活的单位。 */
	private static boolean anyAlive( Class<? extends Char> type, Char exclude ) {
		for (Char ch : Actor.chars()) {
			if (ch == exclude || !type.isInstance( ch )) continue;
			if (!ch.isAlive()) continue;
			if (ch instanceof BraveKnight && ((BraveKnight) ch).eventRole > BraveKnight.ROLE_NONE) return true;
			if (ch instanceof DemonImp && ((DemonImp) ch).eventRole > DemonImp.ROLE_NONE) return true;
		}
		return false;
	}
}

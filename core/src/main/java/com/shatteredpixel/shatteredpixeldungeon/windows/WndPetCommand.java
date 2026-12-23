/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宠物指挥窗（长按宠物史莱姆 / 宠物熊弹出）：三个选项
 *   - 前往一个地点：走到玩家指定的格子，之后恢复跟随（战斗状态下不可用，按钮置灰）；
 *   - 原地驻守：留在当前格，只攻击攻击范围内的敌人，不追击；
 *   - 跟随：清除驻守/前往指令，重新跟随玩家。
 * 复用 DirectableAlly 的 moveToCell / defendPos / followHero 指令底座。
 *
 * ⚠ 防复发（BUG 2026-10-18「三个按钮全部置灰、整窗不可用」根因）：
 * WndOptions 在**构造期（super() 内部）**就会调用 enabled(index) 初始化按钮可用状态，
 * 而具名子类的实例字段要等 super() 返回后才赋值（pet 此时仍为 null）
 * → enabled() 恒返回 false → 三个按钮全被 disable（文字 0.3 透明且不响应点击）。
 * 所以本窗不能用「具名子类 + 实例字段」，必须用「静态工厂 + 匿名子类」：
 * javac 会把匿名子类捕获的局部变量赋给合成字段并放在 super() **之前**执行，
 * 因此 enabled(index) 读到的 pet 一定有效。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class WndPetCommand {

	private static final String BODY =
			"指挥你的宠物：\n"
					+ "· 前往一个地点：走到你指定的格子，之后恢复跟随（战斗中不可用）\n"
					+ "· 原地驻守：留在原地，只攻击攻击范围内的敌人，不追击\n"
					+ "· 跟随：清除驻守/前往指令，重新跟随你";

	private WndPetCommand() {}

	/** 构建指挥窗（由 CellSelector 长按宠物史莱姆 / 宠物熊时调用）。 */
	public static Window create( DirectableAlly pet ) {
		if (pet instanceof PetGululu) return createGululuMovement((PetGululu) pet);
		if (pet instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob
				&& com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			final com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob tamed =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)pet;
			return new WndOptions(pet.name(),
					"捕获指令会消耗 1 回合，并随换宠保留。留手只保护可捕获目标免受宠物直接伤害；已有中毒、灼烧仍可能致死。",
					"正常战斗", "留手捕获", "停止攻击", "移动与驻守"){
				@Override protected boolean enabled(int index){
					return com.shatteredpixel.shatteredpixeldungeon.PokemonMode.canIssuePartyAction() && tamed.isAlive();
				}
				@Override protected void onSelect(int index){
					if (!enabled(index)) return;
					if (index == 3){ GameScene.show(createMovement(pet)); return; }
					tamed.setCaptureOrders(index == 2, index == 1);
					tamed.showPetTag(index == 2 ? "停手" : index == 1 ? "留手" : "战斗");
					Dungeon.hero.spendAndNext(com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK);
				}
			};
		}
		return createMovement(pet);
	}

	private static Window createGululuMovement(final PetGululu pet){
		return new WndOptions(pet.name(),
				"咕璐璐会离开你自行行动。探索会拾取可见物品，除草会踩草并收集露珠和种子。",
				"探索", "除草", "前往一个地点", "原地驻守", "跟随") {
			@Override protected boolean enabled(int index){
				return pet != null && pet.isAlive() && (index != 2 || !pet.inCombat());
			}
			@Override protected void onSelect(int index){
				if (!enabled(index)) return;
				switch(index){
					case 0: pet.setCommandMode(PetGululu.MODE_EXPLORE); pet.showPetTag("探索"); break;
					case 1: pet.setCommandMode(PetGululu.MODE_WEED); pet.showPetTag("除草"); break;
					case 2:
						GameScene.selectCell(new CellSelector.Listener(){
							@Override public void onSelect(Integer cell){
								if (cell == null || !pet.isAlive()) return;
								if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]){
									GLog.w("宠物无法前往那一格。"); return;
								}
								pet.setCommandMode(PetGululu.MODE_FOLLOW); pet.moveToCell(cell); pet.showPetTag("前往");
							}
							@Override public String prompt(){ return "选择一个格子作为目的地"; }
						});
						break;
					case 3: pet.setCommandMode(PetGululu.MODE_FOLLOW); pet.defendPos(pet.pos); pet.showPetTag("驻守"); break;
					default: pet.setCommandMode(PetGululu.MODE_FOLLOW); pet.followHero(); pet.showPetTag("跟随"); break;
				}
			}
		};
	}

	private static Window createMovement(DirectableAlly pet){
		return new WndOptions( pet.name(), BODY, "前往一个地点", "原地驻守", "跟随" ) {

			@Override
			protected boolean enabled( int index ) {
				if (pet == null || !pet.isAlive()) return false;
				//战斗状态下无法执行「前往一个地点」
				if (index == 0) return !pet.inCombat();
				return true;
			}

			@Override
			protected void onSelect( int index ) {
				if (pet == null || !pet.isAlive()) return;

				//执行指令前清除宠物史莱姆的「等待」态（否则「跟随」会被等待态挡住）
				if (pet instanceof PetSlime) {
					((PetSlime) pet).clearWaitForCommand();
				}

				switch (index) {
					case 0:
						//前往一个地点：进入选格模式，点地图一格作为目的地
						if (pet.inCombat()) {
							GLog.w( "宠物正在战斗中，无法执行「前往一个地点」。" );
							return;
						}
						GameScene.selectCell( new CellSelector.Listener() {
							@Override
							public void onSelect( Integer cell ) {
								if (cell == null || !pet.isAlive()) return;
								if (cell < 0 || cell >= Dungeon.level.length()
										|| !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
										|| Dungeon.level.avoid[cell]) {
									GLog.w( "宠物无法前往那一格。" );
									return;
								}
								pet.moveToCell( cell );
								GLog.i( "宠物：前往指定地点，到达后恢复跟随。" );
								pet.showPetTag( "前往" );
							}

							@Override
							public String prompt() {
								return "选择一个格子作为宠物的目的地";
							}
						} );
						break;

					case 1:
						//原地驻守：以当前格为驻守点，只攻击攻击范围内的敌人
						pet.defendPos( pet.pos );
						GLog.i( "宠物：原地驻守（只攻击攻击范围内的敌人，不追击）。" );
						pet.showPetTag( "驻守" );
						break;

					case 2:
						//跟随：清除驻守/前往指令
						pet.followHero();
						GLog.i( "宠物：跟随你。" );
						pet.showPetTag( "跟随" );
						break;
				}
			}
		};
	}
}

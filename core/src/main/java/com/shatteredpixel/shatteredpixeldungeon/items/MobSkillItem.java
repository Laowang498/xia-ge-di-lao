/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMobSkills;

import java.util.ArrayList;

/**
 * 变怪物挑战·主动技能装置（DESIGN §9.4；界面参照牧师神圣法典 HolyTome/WndClericSpells）。
 *
 * 变形时由 MobForm.ensureSkillItem 自动放入背包；不可丢弃/投掷；可放入快捷栏（defaultAction 已配置，
 * WndQuickBag 按 defaultAction!=null 过滤）。点击（背包/快捷栏/快捷袋）→ 施放动作 → 打开技能窗
 * （WndMobSkills：技能图标按钮 + 就绪/冷却/持续状态 + 说明）；选择技能后由 MobTalentFuncs.useActiveSkill 结算。
 */
public class MobSkillItem extends Item {

	public static final String AC_CAST = "cast";

	{
		image = ItemSpriteSheet.ARTIFACT_TOME;

		stackable = false;
		unique = true;
		bones = false;

		//变怪物挑战的关键装置：不可被怪物词条「物品击落」击落 / 被怪物偷取（否则会被 MobForm 兜底补发，
		//导致地面上留下被击落的一本、背包里又刷出一本，凭空多出技能书）
		protectedFromLooting = true;

		//默认动作=施放（HolyTome 同款字段写法）：背包单击直接开技能窗，
		//快捷栏/快捷袋（WndQuickBag 按 defaultAction()!=null 过滤）也能放置与执行
		defaultAction = AC_CAST;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		actions.remove( AC_DROP );
		actions.remove( AC_THROW );
		actions.add( AC_CAST );
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ){
		if (action.equals( AC_CAST )){
			return "施放技能";
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ){
		super.execute( hero, action );

		if (action.equals( AC_CAST )){

			//与技能释放前置校验同口径：非本挑战/未变形时装置不应存在，兜底提示
			if (!MobForm.isActive()){
				GLog.w( "怪物技能书：当前没有可用的怪物形态" );
				return;
			}

			GameScene.show( new WndMobSkills( this, hero, false ) );

		}
	}

	@Override
	public boolean isUpgradable(){
		return false;
	}

	@Override
	public boolean isIdentified(){
		return true;
	}

	@Override
	public String name(){
		return "怪物技能书";
	}

	@Override
	public String info(){
		return "变怪物挑战的主动技能装置。\n\n"
				+ "点击此物品（或快捷栏按钮）可打开技能窗：图标按钮列出当前形态已解锁的主动技能，"
				+ "名称后显示就绪/冷却/持续状态；选择技能后按其说明结算。\n\n"
				+ "变形后技能树更换，本装置内容随之更新。";
	}

	@Override
	public int value(){
		return 0;
	}
}

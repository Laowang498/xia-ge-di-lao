/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Preparation;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseSubclass;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;

public class TengusMask extends Item {
	
	private static final String AC_WEAR	= "WEAR";
	
	{
		stackable = false;
		image = ItemSpriteSheet.MASK;

		defaultAction = AC_WEAR;

		unique = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//无子职业的职业（如元素精灵）暂不可使用面具；避免进入空列表选择窗口
		if (hero.heroClass.subClasses().length > 0){
			actions.add( AC_WEAR );
		}
		return actions;
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_WEAR )) {

			//变怪物挑战：子职业禁用（拒绝+提示；T11/DESIGN §10）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks.blockSubclass( hero )){
				GLog.w( "变怪物挑战：无法选择子职业" );
				return;
			}

			if (hero.heroClass.subClasses().length == 0){
				GLog.w( Messages.get(this, "no_subclass") );
				return;
			}

			curUser = hero;

			GameScene.show( new WndChooseSubclass( this, hero ) );
			
		}
	}
	
	@Override
	public boolean doPickUp(Hero hero, int pos) {
		Badges.validateMastery();
		return super.doPickUp( hero, pos );
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	public void choose( HeroSubClass way ) {
		
		detach( curUser.belongings.backpack );
		Catalog.countUse( getClass() );
		
		curUser.spend( Actor.TICK );
		curUser.busy();
		
		curUser.subClass = way;
		Talent.initSubclassTalents(curUser);
		com.shatteredpixel.shatteredpixeldungeon.services.telemetry.Telemetry
				.recordSubclass(curUser.heroClass, way);

		//女巫子职业被动：立刻鉴定所有药剂（之后拾取的由 Potion.collect 自动鉴定）
		if (way == HeroSubClass.NECROMANCER_WITCH){
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs
					.onWitchChosen(curUser);
		}

		//机关师·机甲驾驶员：立刻召唤 3 个死亡洞窟机器人宠物
		if (way == HeroSubClass.ENGINEER_MECHANIC){
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPilotFuncs
					.onSubclassChosen(curUser);
		}

		//骑士子职业被动/Buff 挂载（无畏骑士移速层数、七进七出、不灭）
		if (curUser.heroClass == HeroClass.KNIGHT){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.onSubclassChosen(curUser);
		}

		//恶魔法师：被动追踪 Buff 挂载（邪恶碎片/珠光魔杖/奥数护盾）
		if (way == HeroSubClass.EVIL_MAGE){
			com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.ensurePassiveBuffs(curUser);
		}

		if (way == HeroSubClass.ASSASSIN && curUser.invisible > 0){
			Buff.affect(curUser, Preparation.class);
		}

		//剑仙专精：子职业就是专精，额外把专精状态写进 Specialty Buff
		//（hasSpecialty 全项目都在读它：剑阵/飞剑/踏剑/盘古三件套/护甲技可用性）
		if (way == HeroSubClass.JX_FORMATION || way == HeroSubClass.JX_PANGU){
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onSubclassChosen( curUser, way );
		}

		//天狗子职业：获得宗门神器（若有血滴子则失去），神器初始等级+1
		if (way == HeroSubClass.TENGU){
			//移除背包中的血滴子
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram chakrams =
					curUser.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram.class);
			if (chakrams != null) chakrams.detachAll( curUser.belongings.backpack );

			com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact artifact =
					new com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact();
			artifact.upgrade().identify(); //初始等级+1
			if (!artifact.collect()){
				Dungeon.level.drop( artifact, curUser.pos ).sprite.drop();
			}
			GLog.p( Messages.get(this, "got_artifact") );
		}

		//选择子职业立即刷新英雄精灵外观（天狗子职业专属模型即时生效）
		if (curUser.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) curUser.sprite).updateArmor();
		}

		curUser.sprite.operate( curUser.pos );
		Sample.INSTANCE.play( Assets.Sounds.MASTERY );
		
		Emitter e = curUser.sprite.centerEmitter();
		e.pos(e.x-2, e.y-6, 4, 4);
		e.start(Speck.factory(Speck.MASK), 0.05f, 20);
		GLog.p( Messages.get(this, "used"));
		
	}
}

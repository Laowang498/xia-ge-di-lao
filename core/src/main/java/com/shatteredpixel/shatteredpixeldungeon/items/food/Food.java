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

package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public class Food extends Item {

	public static final float TIME_TO_EAT	= 3f;
	
	public static final String AC_EAT	= "EAT";
	
	public float energy = Hunger.HUNGRY;
	
	{
		stackable = true;
		image = ItemSpriteSheet.RATION;

		defaultAction = AC_EAT;

		bones = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_EAT );
		//肉棒：装备该武器时，熟肉类食物额外提供「修复肉棒」按钮
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick
				.addRepairAction( hero, this, actions );
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		//「修复肉棒」按钮文本：统一取肉棒的命名空间，避免每个熟肉子类都补一份 ac_ 键
		if (action.equals( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.AC_REPAIR )){
			return Messages.get( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.class, "ac_repair" );
		}
		return super.actionName( action, hero );
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_EAT )) {
			
			detach( hero.belongings.backpack );
			Catalog.countUse(getClass());
			
			satisfy(hero);
			GLog.i( Messages.get(this, "eat_msg") );
			
			//高清皮肤（大力士·深海女仆）：进食改用 26 帧专属演出；其它皮肤照旧走通用 operate
			boolean hdAte = false;
			if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
				hdAte = ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playHdEat();
			}
			if (!hdAte) {
				hero.sprite.operate( hero.pos );
			}
			hero.busy();
			//骑士礼仪：记录进食期间是否受伤
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.onFoodEaten(hero);
			SpellSprite.show( hero, SpellSprite.FOOD );
			eatSFX();
			
			//变怪物挑战·雪山大脚怪·食肉者：食用肉类食物只花费 1 回合（内部自判形态/天赋/肉类白名单）
			float eatTime = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.meatEaterEatTime( hero, this, eatingTime() );
			//机关师·干劲十足：进食固定 1 回合
			eatTime = com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs
					.eatTime( hero, eatTime );
			hero.spend( eatTime );
			//机关师·干劲十足：开启下次挖掘/建筑免回合窗口
			com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs
					.onFoodEaten( hero );

			//变怪物挑战·黑暗骑士兽人·进食格挡：开始进食时挂 1 回合状态（期间物理伤害 100% 格挡 1/2 次）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEatStart( hero );
			//变怪物挑战·雪原哥布林·吃饱了就打人：登记"下 2/3 次攻击额外附伤"
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEatStartGoblin( hero );

			Talent.onFoodEaten(hero, energy, this);
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onFoodEaten(hero);
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onFoodEaten( hero );
			//变怪物挑战·超爱吃甜：食用含蜂蜜制品的食物（蜂蜜馅饼/蜜汁牛肉；内部自过滤形态）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEaten( hero, this );
			//变怪物挑战·雪山大脚怪·食肉者：食用肉类额外回血 10/15（内部自判形态/天赋/肉类白名单）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEatMeatEater( hero, this );
			//剑仙·小甜点也爱吃：蜂蜜食物回血 + 滋润
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.onFoodEaten( hero, this );
			
			Statistics.foodEaten++;
			Badges.validateFoodEaten();
			
		}

		//肉棒：装备肉棒时，熟肉类食物的「修复肉棒」按钮（消耗 1 个熟肉，恢复 1 次食用次数）
		if (action.equals( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick.AC_REPAIR )) {
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeatStick
					.tryRepair( hero, this );
		}
	}

	/**
	 * 超级饰品·自动喂食机：不消耗回合的进食。
	 * 与 execute(AC_EAT) 共用同一套进食效果与天赋钩子，但不调用 hero.spend/hero.busy。
	 */
	public void eatByFeeder(Hero hero) {
		detach(hero.belongings.backpack);
		Catalog.countUse(getClass());
		//自动喂食：不触发挑战惩罚（NO_FOOD 等），直接按完整食物值恢复
		Hunger hunger = Buff.affect(hero, Hunger.class);
		//贪婪刀叉净化后：自动喂食同样享受食物恢复 +50%
		float foodVal = energy;
		com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork fork =
				hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork.class);
		if (fork != null && fork.purified() && fork.isActiveCopy()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()){
			foodVal *= 1.5f;
		}
		float excess = hunger.satisfyWithExcess(foodVal);
		if (excess > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onFoodSatisfy(hero, excess);
		}
		GLog.i(Messages.get(this, "eat_msg"));

		SpellSprite.show(hero, SpellSprite.FOOD);
		eatSFX();
		com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.onFoodEaten(hero);
		Talent.onFoodEaten(hero, energy, this);
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onFoodEaten(hero);
		com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onFoodEaten(hero);
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEaten(hero, this);
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onFoodEatMeatEater(hero, this);
		com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.onFoodEaten(hero, this);
		Statistics.foodEaten++;
		Badges.validateFoodEaten();
	}

	/**
	 * 投喂驯服：把"肉"（神秘的肉/烤肉/炖肉/熟火鸡肉/蜜汁牛肉）扔向熊类
	 * （落点=熊格或其相邻格）→ 熊吃掉，该肉不落地。
	 * 2026-10-10：优先喂宠物熊（吃肉回复 20% 最大生命）；其次野生小熊（回复 20% 生命 + 25% 概率驯服）。
	 * 命中时冒黑烟上飘，驯服成功改为冒爱心。
	 */
	@Override
	protected void onThrow( int cell ) {
		//雪原BOSS·雪山大脚怪：肉扔中它（投掷落点=它所在格）→ 交给 BOSS 处理（喂食/驯服），
		//命中即消耗：此处不调用 super.onThrow，该肉便不落地。
		com.shatteredpixel.shatteredpixeldungeon.actors.Char bigfoot =
				com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( cell );
		if (bigfoot instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot.isMeat( this )) {
			((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot) bigfoot)
					.onMeatThrown( Dungeon.hero, this );
			return;
		}

		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear.isMeat( this )
				&& tryFeedBear( cell )) {
			return;
		}
		super.onThrow( cell );
	}

	/** @return true=已喂给熊（该肉不落地） */
	private boolean tryFeedBear( int cell ) {
		if (Dungeon.level == null) return false;

		//落点 1 格内找熊类：宠物熊优先（主人的肉先喂自家宠物），其次最近的野生小熊
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear pet = null;
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear bear = null;
		int petBest = Integer.MAX_VALUE, bearBest = Integer.MAX_VALUE;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
			if (!ch.isAlive()) continue;
			int d = Dungeon.level.distance( ch.pos, cell );
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear){
				if (d <= 1 && d < petBest) {
					petBest = d;
					pet = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear) ch;
				}
			} else if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear){
				if (d <= 1 && d < bearBest) {
					bearBest = d;
					bear = (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear) ch;
				}
			}
		}
		if (pet != null) {
			pet.feedMeat();
			return true;
		}
		if (bear == null) return false;

		//被投中：黑烟向上飘
		if (bear.sprite != null) {
			bear.sprite.centerEmitter().start(
					com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
							com.shatteredpixel.shatteredpixeldungeon.effects.Speck.SMOKE ), 0.05f, 10 );
		}

		boolean tamed = com.watabou.utils.Random.Float() < 0.25f;
		if (tamed) {
			if (bear.sprite != null) {
				bear.sprite.centerEmitter().start(
						com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
								com.shatteredpixel.shatteredpixeldungeon.effects.Speck.HEART ), 0.2f, 6 );
			}
			GLog.p( Messages.get( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bear.class, "tamed" ) );
			bear.becomePet();
		} else {
			//吃下并回复 20% 最大生命
			int heal = Math.max( 1, Math.round( bear.HT * 0.20f ) );
			if (bear.HP < bear.HT) {
				int healed = Math.min( heal, bear.HT - bear.HP );
				bear.HP += healed;
				if (bear.sprite != null && bear.sprite.visible) {
					bear.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + healed );
				}
			}
		}
		return true;
	}

	protected void eatSFX(){
		Sample.INSTANCE.play( Assets.Sounds.EAT );
	}

	protected float eatingTime(){
		//狂热信徒-狼吞虎咽：食用食物只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.gorgeQuickEat( Dungeon.hero )){
			return 1f;
		}
		//元素精灵-素食之胃 +2：食用食物也只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.veggieQuickEat( Dungeon.hero )){
			return 1f;
		}
		//变怪物挑战·监狱守卫·贪婪进食：食用食物只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.prisonQuickEat( Dungeon.hero )){
			return 1f;
		}
		//变怪物挑战·腐臭老鼠·生食：食用生食物（神秘的肉/生火鸡肉）只花费1回合（其他食物不受影响）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.fetidRawFoodQuickEat( Dungeon.hero, this )){
			return 1f;
		}
		//变怪物挑战·僵尸·生食：食用生食物只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.zombieRawFoodQuickEat( Dungeon.hero, this )){
			return 1f;
		}
		//变怪物挑战·黑暗骑士兽人·进食格挡：食用食物只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.eatingBlockQuickEat( Dungeon.hero )){
			return 1f;
		}
		//变怪物挑战·雪原哥布林·吃饱了就打人：食用食物只花费1回合
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.goblinQuickEat( Dungeon.hero )){
			return 1f;
		}
		if (Dungeon.hero.hasTalent(Talent.IRON_STOMACH)
			|| Dungeon.hero.hasTalent(Talent.ENERGIZING_MEAL)
			|| Dungeon.hero.hasTalent(Talent.MYSTICAL_MEAL)
			|| Dungeon.hero.hasTalent(Talent.INVIGORATING_MEAL)
			|| Dungeon.hero.hasTalent(Talent.FOCUSED_MEAL)
			|| Dungeon.hero.hasTalent(Talent.ENLIGHTENING_MEAL)){
			return TIME_TO_EAT - 2;
		} else {
			return TIME_TO_EAT;
		}
	}
	
	protected void satisfy( Hero hero ){
		float foodVal = energy;
		if (Dungeon.isChallenged(Challenges.NO_FOOD)){
			foodVal /= 3f;
		}

		Artifact.ArtifactBuff buff = hero.buff( HornOfPlenty.hornRecharge.class );
		if (buff != null && buff.isCursed()){
			foodVal *= 0.67f;
			GLog.n( Messages.get(Hunger.class, "cursedhorn") );
		}

		//超级饰品·贪婪刀叉（净化后）：食物恢复饥饿值 +50%
		com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork fork =
				hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork.class);
		if (fork != null && fork.purified() && fork.isActiveCopy()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()){
			foodVal *= 1.5f;
		}

		Hunger hunger = Buff.affect(hero, Hunger.class);
		float excess = hunger.satisfyWithExcess(foodVal);
		if (excess > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onFoodSatisfy(hero, excess);
		}
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}
	
	@Override
	public int value() {
		return 10 * quantity;
	}
}

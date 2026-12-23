/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 特异强化石使用裁决：
 *  - 战士 / 盗贼：纯净版弹「方向选择」界面，混沌版随机方向 → 写 hero.stoneDirection（本局永久生效）。
 *  - 其他职业（"已足够强"）：纯净版指定某天赋 +1 点，混沌版随机某天赋 +1 点。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.stones;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public final class SpecialStoneUse {

	private SpecialStoneUse(){
		//工具类：禁止实例化
	}

	public static void use( SpecialStone stone, Hero hero, boolean chaos ){
		if (hero == null) return;

		//变怪物挑战：职业天赋全禁用，特异强化石（方向改造/天赋+1）一并禁用（拒绝+提示，不消耗）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			GLog.w( "变怪物挑战：职业天赋已禁用，无法使用特异强化石" );
			return;
		}

		//可"选方向"的职业：战士 / 盗贼 / 决斗家 / 牧师 / 女猎手
		boolean directionClass = hero.heroClass == HeroClass.WARRIOR || hero.heroClass == HeroClass.ROGUE
				|| hero.heroClass == HeroClass.DUELIST || hero.heroClass == HeroClass.CLERIC
				|| hero.heroClass == HeroClass.HUNTRESS;

		if (directionClass && hero.stoneDirection == 0){
			if (chaos){
				//Random.Int 为 [min,max) 上限排除，须用 IntRange 才含 2
				applyDirection( stone, hero, Random.IntRange(1, 2) );
			} else {
				final String[] opts = { directionName( hero, 1 ), directionName( hero, 2 ) };
				GameScene.show( new WndOptions( new ItemSprite( stone ),
						Messages.get( SpecialStone.class, "select_dir" ),
						Messages.get( SpecialStone.class, "select_dir_desc" ),
						opts ) {
					@Override
					protected void onSelect( int index ) {
						if (index != -1){
							applyDirection( stone, hero, index + 1 );
						}
					}
				} );
			}
			return;
		}

		//"已足够强"：+1 天赋点
		if (chaos){
			Talent t = randomUnmaxedTalent( hero );
			if (t != null){
				applyTalentPoint( stone, hero, t );
			} else {
				GLog.w( Messages.get( SpecialStone.class, "no_talent" ) );
			}
		} else {
			showTalentChoice( stone, hero );
		}
	}

	//*************************** 战士 / 盗贼：方向选择 ***************************

	private static void applyDirection( SpecialStone stone, Hero hero, int dir ){
		hero.stoneDirection = dir;
		consume( stone, hero );

		StoneDirectionFuncs.onDirectionChosen( hero );
		//战士：把初始武器（磨损短剑）替换为普通小木盾；找不到则直接获得一把（两方向均触发）
		replaceWarriorInitialWeapon( hero );
		//女猎手：方向1【精灵猎手】灵能弓替换为强化灵能弓（保留附魔/词条）；两方向均把灵魂飞刃主动技替换为箭雨
		if (hero.heroClass == HeroClass.HUNTRESS){
			com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.onDirectionChosen( hero );
		}
		//盗贼：方向2【刺客】装甲主动技「暗影映像」替换为「暗影斩」
		if (hero.heroClass == HeroClass.ROGUE){
			com.shatteredpixel.shatteredpixeldungeon.actors.rogue.RogueStoneFuncs.onDirectionChosen( hero );
		}
		new Flare( 6, 32 ).color( 0xFFD700, true ).show( hero.sprite, 2f );
		Sample.INSTANCE.play( Assets.Sounds.DRINK );
		Sample.INSTANCE.playDelayed( Assets.Sounds.LEVELUP, 0.3f, 0.7f, 1.2f );
		GLog.p( Messages.get( SpecialStone.class, "direction_done", directionName( hero, dir ) ) );
		//决斗家/牧师/女猎手/盗贼：列出被改造天赋的方向版名称（方向改造后天赋名/效果都会替换，便于玩家确认已生效）
		if (hero.heroClass == HeroClass.DUELIST){
			GLog.p( Messages.get( SpecialStone.class, dir == 1 ? "duelist_dir_a" : "duelist_dir_b" ) );
		} else if (hero.heroClass == HeroClass.CLERIC){
			GLog.p( Messages.get( SpecialStone.class, dir == 1 ? "cleric_dir_a" : "cleric_dir_b" ) );
		} else if (hero.heroClass == HeroClass.HUNTRESS){
			GLog.p( Messages.get( SpecialStone.class, dir == 1 ? "huntress_dir_a" : "huntress_dir_b" ) );
		} else if (hero.heroClass == HeroClass.ROGUE){
			GLog.p( Messages.get( SpecialStone.class, dir == 1 ? "rogue_dir_a" : "rogue_dir_b" ) );
		}
	}

	/**
	 * 战士使用强化石（两方向均触发）：
	 * 优先把装备中/背包中的"磨损短剑"替换为普通小木盾（保留原武器等级）；
	 * 若都不存在（卖掉/丢失/已换装），则直接获得一把 0 级小木盾（背包放不下则掉落脚下）。
	 */
	private static void replaceWarriorInitialWeapon( Hero hero ){
		if (hero == null || hero.heroClass != HeroClass.WARRIOR) return;

		//1) 装备中的磨损短剑 → 原位置替换（保留等级）
		if (hero.belongings.weapon instanceof WornShortsword){
			int lvl = hero.belongings.weapon.level();
			SmallWoodenShield shield = new SmallWoodenShield();
			shield.level( lvl );
			shield.identify();
			hero.belongings.weapon = shield;
			Item.updateQuickslot();
			GLog.p( Messages.get( SpecialStone.class, "shield_forged" ) );
			return;
		}

		//2) 背包中的磨损短剑 → 替换（保留等级）
		for (Item item : hero.belongings.backpack.items.toArray( new Item[0] )){
			if (item instanceof WornShortsword){
				int lvl = item.level();
				item.detach( hero.belongings.backpack );
				SmallWoodenShield shield = new SmallWoodenShield();
				shield.level( lvl );
				shield.identify();
				if (!shield.collect( hero.belongings.backpack )){
					Dungeon.level.drop( shield, hero.pos );
				}
				Item.updateQuickslot();
				GLog.p( Messages.get( SpecialStone.class, "shield_forged" ) );
				return;
			}
		}

		//3) 没有初始武器 → 直接获得一把（0级）
		SmallWoodenShield shield = new SmallWoodenShield();
		shield.identify();
		if (!shield.collect( hero.belongings.backpack )){
			Dungeon.level.drop( shield, hero.pos );
		}
		Item.updateQuickslot();
		GLog.p( Messages.get( SpecialStone.class, "shield_granted" ) );
	}

	private static String directionName( Hero hero, int dir ){
		if (hero.heroClass == HeroClass.WARRIOR){
			return Messages.get( SpecialStone.class, dir == 1 ? "dir_warrior_a" : "dir_warrior_b" );
		} else if (hero.heroClass == HeroClass.ROGUE){
			return Messages.get( SpecialStone.class, dir == 1 ? "dir_rogue_a" : "dir_rogue_b" );
		} else if (hero.heroClass == HeroClass.CLERIC){
			return Messages.get( SpecialStone.class, dir == 1 ? "dir_cleric_a" : "dir_cleric_b" );
		} else if (hero.heroClass == HeroClass.HUNTRESS){
			return Messages.get( SpecialStone.class, dir == 1 ? "dir_huntress_a" : "dir_huntress_b" );
		} else {
			//决斗家
			return Messages.get( SpecialStone.class, dir == 1 ? "dir_duelist_a" : "dir_duelist_b" );
		}
	}

	//*************************** 其他职业：+1 天赋点 ***************************

	private static void showTalentChoice( final SpecialStone stone, final Hero hero ){
		final ArrayList<String> labels = new ArrayList<>();
		final ArrayList<ArrayList<Talent>> lists = new ArrayList<>();

		for (int tier = 1; tier <= hero.talents.size(); tier++){
			ArrayList<Talent> list = new ArrayList<>();
			for (Talent t : hero.talents.get( tier - 1 ).keySet()){
				if (hero.pointsInTalent( t ) < t.maxPoints()){
					list.add( t );
				}
			}
			if (!list.isEmpty()){
				lists.add( list );
				labels.add( Messages.titleCase( Messages.get( TalentsPane.class, "tier", tier ) ) );
			}
		}

		if (labels.isEmpty()){
			GLog.w( Messages.get( SpecialStone.class, "no_talent" ) );
			return;
		}

		GameScene.show( new WndOptions( new ItemSprite( stone ),
				Messages.get( SpecialStone.class, "select_talent" ),
				Messages.get( SpecialStone.class, "select_talent_desc" ),
				labels.toArray( new String[0] ) ) {
			@Override
			protected void onSelect( int index ) {
				if (index == -1) return;
				final ArrayList<Talent> list = lists.get( index );
				String[] names = new String[list.size()];
				for (int i = 0; i < list.size(); i++){
					names[i] = list.get( i ).title();
				}
				GameScene.show( new WndOptions( new ItemSprite( stone ),
						Messages.get( SpecialStone.class, "select_talent" ),
						Messages.get( SpecialStone.class, "select_talent_desc" ),
						names ) {
					@Override
					protected void onSelect( int index ) {
						if (index != -1){
							applyTalentPoint( stone, hero, list.get( index ) );
						}
					}
				} );
			}
		} );
	}

	private static void applyTalentPoint( SpecialStone stone, Hero hero, Talent t ){
		//先记"强化石额外天赋点"（该层可分配点数保持不变），再升级天赋：
		//修复：强化石加天赋时吞掉玩家该层未分配的天赋点（未点天赋点直接消失）
		hero.grantStoneBonusTalent( t );
		hero.upgradeTalent( t );
		consume( stone, hero );

		new Flare( 6, 32 ).color( 0xFFD700, true ).show( hero.sprite, 2f );
		Sample.INSTANCE.play( Assets.Sounds.DRINK );
		Sample.INSTANCE.playDelayed( Assets.Sounds.LEVELUP, 0.3f, 0.7f, 1.2f );
		GLog.p( Messages.get( SpecialStone.class, "talent_done", t.title() ) );
	}

	private static Talent randomUnmaxedTalent( Hero hero ){
		ArrayList<Talent> pool = new ArrayList<>();
		for (LinkedHashMap<Talent, Integer> tier : hero.talents){
			for (Talent t : tier.keySet()){
				if (hero.pointsInTalent( t ) < t.maxPoints()){
					pool.add( t );
				}
			}
		}
		if (pool.isEmpty()) return null;
		return Random.element( pool );
	}

	//*************************** 通用 ***************************

	private static void consume( SpecialStone stone, Hero hero ){
		stone.detach( hero.belongings.backpack );
		hero.sprite.operate( hero.pos );
		hero.busy();
		hero.spendAndNext( 1f );
	}
}
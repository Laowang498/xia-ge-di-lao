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

package com.shatteredpixel.shatteredpixeldungeon.plants;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public abstract class Plant implements Bundlable {
	
	public int image;
	public int pos;

	/**
	 * 传奇天赋·再生种子：由英雄扔出的种子长成的植物，被触发后 1 回合在原点再生一次。
	 * 再生出来的植物该标记为 false（不再连锁再生）。
	 */
	public boolean regrowOnTrigger = false;

	protected Class<? extends Plant.Seed> seedClass;

	public void trigger(){
		triggerFor( Actor.findChar(pos) );
	}

	/** 植物对指定角色触发（元素精灵·木灵专精：法杖命中敌人时，其周围1格的植物直接对其触发）。 */
	public void triggerFor( Char ch ){

		//精灵长矛·神树长矛「植物侵染」：英雄本人触发植物时为其装备中的神树长矛充能
		if (ch instanceof Hero){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear
					.onHeroActivatedPlant( (Hero) ch );
		}

		//元素精灵·复苏：3格内植物被触发时，复苏冷却 -10 回合
		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onPlantTriggered( pos );

		if (ch instanceof Hero){
			((Hero) ch).interrupt();
			if(((Hero) ch).hasTalent(Talent.BARKSKIN)){
				Barkskin.conditionallyAppend(ch, (((Hero) ch).lvl* ((Hero) ch).pointsInTalent(Talent.BARKSKIN))/3, 1 );
			}
		}

		if (Dungeon.level.heroFOV[pos] && Dungeon.hero.hasTalent(Talent.NATURES_AID)){
			// 3/5 turns based on talent points spent
			Barkskin.conditionallyAppend(Dungeon.hero, 2, 1 + 2*(Dungeon.hero.pointsInTalent(Talent.NATURES_AID)));
		}

		wither();
		activate( ch );
		Bestiary.setSeen(getClass());
		Bestiary.countEncounter(getClass());

	}
	
	public abstract void activate( Char ch );
	
	public void wither() {
		Dungeon.level.uproot( pos );

		if (Dungeon.level.heroFOV[pos]) {
			CellEmitter.get( pos ).burst( LeafParticle.GENERAL, 6 );
		}

		float seedChance = 0f;
		for (Char c : Actor.chars()){
			if (c instanceof WandOfRegrowth.Lotus){
				WandOfRegrowth.Lotus l = (WandOfRegrowth.Lotus) c;
				if (l.inRange(pos)){
					seedChance = Math.max(seedChance, l.seedPreservation());
				}
			}
		}

		if (Random.Float() < seedChance){
			if (seedClass != null && seedClass != Rotberry.Seed.class) {
				Dungeon.level.drop(Reflection.newInstance(seedClass), pos).sprite.drop();
			}
		}
		
	}
	
	/**
	 * 种子版本：返回该植物对应的种子物品（铁铲「挖掘」使用；无种子产出的植物返回 null）。
	 * seedClass 为 protected，供跨包调用需公开此方法。
	 */
	public Seed seedVersion(){
		if (seedClass == null){
			return null;
		}
		return Reflection.newInstance( seedClass );
	}

	/**
	 * 传奇天赋·再生种子：延时 1 回合在原点重新生成同一株植物。
	 * 若该格已有其它植物则跳过（不覆盖）。
	 */
	public static class Regrower extends Actor {

		{
			actPriority = BLOB_PRIO + 1;
		}

		private int pos;
		private Class<? extends Plant> plantClass;
		private Class<? extends Plant.Seed> seedClass;

		public Regrower set( int pos, Class<? extends Plant> plantClass, Class<? extends Plant.Seed> seedClass ){
			this.pos = pos;
			this.plantClass = plantClass;
			this.seedClass = seedClass;
			return this;
		}

		@Override
		protected boolean act() {
			if (Dungeon.level != null
					&& plantClass != null
					&& pos >= 0 && pos < Dungeon.level.length()
					&& Dungeon.level.plants.get( pos ) == null){
				Plant plant = Reflection.newInstance( plantClass );
				if (plant != null){
					plant.pos = pos;
					plant.seedClass = seedClass;
					plant.regrowOnTrigger = false; //再生体不再连锁再生
					Dungeon.level.plants.put( pos, plant );
					GameScene.plantSeed( pos );
				}
			}
			return true;
		}
	}

	private static final String POS	= "pos";
	private static final String REGROW = "regrow";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		regrowOnTrigger = bundle.getBoolean( REGROW );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		bundle.put( REGROW, regrowOnTrigger );
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public String desc() {
		String desc = Messages.get(this, "desc");
		if (Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.WARDEN){
			desc += "\n\n" + Messages.get(this, "warden_desc");
		}
		return desc;
	}
	
	public static class Seed extends Item {

		public static final String AC_PLANT	= "PLANT";

		/** 元素精灵·素食之胃：食用种子 */
		public static final String AC_EAT	= "EAT";

		private static final float TIME_TO_PLANT = 1f;
		
		{
			stackable = true;
			defaultAction = AC_THROW;
		}
		
		protected Class<? extends Plant> plantClass;
		
		@Override
		public ArrayList<String> actions( Hero hero ) {
			ArrayList<String> actions = super.actions( hero );
			actions.add( AC_PLANT );
			//食用：元素精灵·素食之胃 和 传奇天赋·食用种子 共用同一个按钮，
			//两个同时满足只能加一次（否则详情窗里会出现两个「食用」，点了效果还只算一份）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.canEatSeed( hero )
					|| com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.canEatSeed( hero )) {
				actions.add( AC_EAT );
			}
			return actions;
		}
		
		@Override
		protected void onThrow( int cell ) {
			if (Dungeon.level.map[cell] == Terrain.ALCHEMY
					|| Dungeon.level.pit[cell]
					|| Dungeon.level.traps.get(cell) != null
					|| Dungeon.isChallenged(Challenges.NO_HERBALISM)) {
				super.onThrow( cell );
			} else {
				Catalog.countUse(getClass());
				Plant planted = Dungeon.level.plant( this, cell );
				//传奇天赋·惊喜种子：种下一颗也算「用掉一个种子」
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onSeedUsed( Dungeon.hero );
				if (Dungeon.hero.subClass == HeroSubClass.WARDEN) {
					for (int i : PathFinder.NEIGHBOURS8) {
						int c = Dungeon.level.map[cell + i];
						if ( c == Terrain.EMPTY || c == Terrain.EMPTY_DECO
								|| c == Terrain.EMBERS || c == Terrain.GRASS){
							Level.set(cell + i, Terrain.FURROWED_GRASS);
							GameScene.updateMap(cell + i);
							CellEmitter.get( cell + i ).burst( LeafParticle.LEVEL_SPECIFIC, 4 );
						}
					}
				}
			}
		}
		
		@Override
		public void execute( Hero hero, String action ) {

			super.execute (hero, action );

			if (action.equals( AC_PLANT )) {

				hero.busy();
				curUser = hero; //onThrow 里的天赋钩子（再生种子）需要
				((Seed)detach( hero.belongings.backpack )).onThrow( hero.pos );
				hero.spend( TIME_TO_PLANT );

				hero.sprite.operate( hero.pos );
				
			} else if (action.equals( AC_EAT )) {

				//元素精灵·素食之胃：食用种子恢复少量饥饿度并获得种子的附加效果；
				//+2 时食用种子不花费回合，否则只花费1回合
				hero.busy();

				Seed eaten = (Seed)detach( hero.belongings.backpack );
				if (eaten != null) {
					hero.spend( com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs
							.veggieFreeSeed( hero ) ? 0f : 1f );
					hero.sprite.operate( hero.pos );

					//恢复 100 点饥饿度（精灵走素食之胃那套；传奇天赋·食用种子走自己那套，别重复加）
					if (com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.canEatSeed( hero )) {
						com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onSeedEaten( hero );
					} else {
						com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onSeedEaten( hero );
					}

					//传奇天赋·惊喜种子：吃掉也算「用掉一个种子」
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onSeedUsed( hero );

					//获得种子的附加效果（以自身为触发者）
					Plant plant = Reflection.newInstance( eaten.plantClass );
					if (plant != null) {
						plant.pos = hero.pos;
						plant.activate( hero );
					}
				}
			}
		}
		
		public Plant couch( int pos, Level level ) {
			if (level != null && level.heroFOV != null && level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.PLANT);
			}
			Plant plant = Reflection.newInstance(plantClass);
			plant.pos = pos;
			return plant;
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

		@Override
		public int energyVal() {
			return 2 * quantity;
		}

		@Override
		public String desc() {
			String desc = Messages.get(plantClass, "desc");
			if (Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.WARDEN){
				desc += "\n\n" + Messages.get(plantClass, "warden_desc");
			}
			return desc;
		}

		@Override
		public String info() {
			return Messages.get( Seed.class, "info", super.info() );
		}
		
		public static class PlaceHolder extends Seed {
			
			{
				image = ItemSpriteSheet.SEED_HOLDER;
			}
			
			@Override
			public boolean isSimilar(Item item) {
				return item instanceof Plant.Seed;
			}
			
			@Override
			public String info() {
				return "";
			}
		}
	}
}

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

package com.shatteredpixel.shatteredpixeldungeon.items.bombs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.MetalShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

public class Bomb extends Item {
	
	{
		image = ItemSpriteSheet.BOMB;

		defaultAction = AC_LIGHTTHROW;
		usesTargeting = true;

		stackable = true;
	}

	public Fuse fuse;

	/**
	 * 伤害抑制开关（炸弹弩专用）：为 true 时 {@link #explode(int)} 只结算地形/物品/陷阱/融雪等
	 * 附加效果，不结算普通爆炸伤害。由炸弹弩自行结算固定 1 格范围伤害后置位调用，
	 * 避免特殊炸弹的附加效果把主伤害重复结算一遍。默认 false，普通炸弹/陷阱炸弹行为不变。
	 */
	public boolean suppressDamage = false;

	/** 传奇天赋·樱桃炸弹：该炸弹是否为英雄本人投出（爆炸后原地留下 1 个同类炸弹）。 */
	private boolean cherryThrownByHero = false;
	/** 传奇天赋·樱桃炸弹：该炸弹是"残留炸弹"，爆炸只造成 50% 伤害，且不再产生残留。 */
	private boolean cherryHalf = false;
	/** 友方单位投掷的炸弹：爆炸时跳过同阵营单位。 */
	private Char friendlyOwner;

	public Bomb setFriendlyOwner(Char owner) {
		friendlyOwner = owner;
		return this;
	}

	/** 是否为友方投掷者的同阵营单位（含投掷者自己）。所有伤害与效果都应跳过这些单位。 */
	protected boolean isFriendly(Char ch) {
		return friendlyOwner != null && ch != null && ch.alignment == friendlyOwner.alignment;
	}

	//FIXME using a static variable for this is kinda gross, should be a better way
	private static boolean lightingFuse = false;

	protected static final String AC_LIGHTTHROW = "LIGHTTHROW";

	/**
	 * 观察者模式AI专用：AI 投掷物品走的是 {@link Item#aiThrow}（直接 onThrow），**不经过**
	 * execute(AC_LIGHTTHROW) → 静态开关 lightingFuse 一直保持默认的 false → onThrow 不点引信 →
	 * 炸弹落地后只是躺在地上的一件普通物品、永不爆炸（玩家报的「AI 直接扔出炸弹」）。
	 * 这里在 AI 投出一件物品前把开关置好：炸弹=true（点燃后投掷），其它物品=false，
	 * 语义与玩家手动「点燃后投掷」完全一致。
	 */
	public static void prepareAiThrow( Item thrown ) {
		lightingFuse = thrown instanceof Bomb;
	}

	@Override
	public boolean isSimilar(Item item) {
		return super.isSimilar(item) && this.fuse == ((Bomb) item).fuse;
	}
	
	public boolean explodesDestructively(){
		return true;
	}

	protected int explosionRange(){
		return 1;
	}

	/** 引信延迟（回合）。默认 2；闪电炸弹等“落地即爆”的子类覆写为 0。 */
	protected float fuseDelay(){
		return 2f;
	}

	/** 是否无论是否点过引信，落地都自动点火（默认否，保持原版炸弹行为）。 */
	protected boolean alwaysIgniteOnThrow(){
		return false;
	}

	/** 是否结算普通爆炸伤害。默认是；闪电炸弹由子类自己结算电流伤害。 */
	protected boolean dealsExplosionDamage(){
		return true;
	}

	/** 樱桃炸弹残留弹（只造成 50% 伤害）。 */
	protected boolean isCherryHalf(){
		return cherryHalf;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		actions.add ( AC_LIGHTTHROW );
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		if (action.equals(AC_LIGHTTHROW)) {
			lightingFuse = true;
			action = AC_THROW;
		} else
			lightingFuse = false;

		super.execute(hero, action);
	}

	protected Fuse createFuse(){
		return new Fuse();
	}

	@Override
	protected void onThrow( int cell ) {
		if (!Dungeon.level.pit[ cell ] && (lightingFuse || alwaysIgniteOnThrow())) {
			Actor.addDelayed(fuse = createFuse().ignite(this), fuseDelay());
		}
		//传奇天赋·樱桃炸弹：记录该炸弹是否为英雄本人投出（决定爆炸后是否留下残留炸弹）
		cherryThrownByHero = (curUser == Dungeon.hero && Dungeon.hero != null);
		super.onThrow( cell );
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (fuse != null) {
			GLog.w( Messages.get(this, "snuff_fuse") );
			fuse.snuff();
			fuse = null;
		}
		return super.doPickUp(hero, pos);
	}

	public void explode(int cell){
		//We're blowing up, so no need for a fuse anymore.
		if (fuse != null) {
			fuse.snuff();
			this.fuse = null;
		}

		Sample.INSTANCE.play( Assets.Sounds.BLAST );

		if (explodesDestructively()) {

			ArrayList<Integer> affectedCells = new ArrayList<>();
			ArrayList<Char> affectedChars = new ArrayList<>();
			
			if (Dungeon.level.heroFOV[cell]) {
				CellEmitter.center(cell).burst(BlastParticle.FACTORY, 30);
			}
			
			boolean terrainAffected = false;
			boolean[] explodable = new boolean[Dungeon.level.length()];
			BArray.not( Dungeon.level.solid, explodable);
			BArray.or( Dungeon.level.flamable, explodable, explodable);
			PathFinder.buildDistanceMap( cell, explodable, explosionRange() );
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] != Integer.MAX_VALUE) {
					affectedCells.add(i);
					Char ch = Actor.findChar(i);
					if (ch != null) {
						affectedChars.add(ch);
					}
				}
			}

			for (int i : affectedCells){
				//雪原：爆炸同样会融化"附雪木板"上的积雪（玩家口径 2026-10-18：炸弹也融雪）
				SnowfieldLevel.meltAt( i );
				if (Dungeon.level.heroFOV[i]) {
					CellEmitter.get(i).burst(SmokeParticle.FACTORY, 4);
				}

				if (Dungeon.level.flamable[i]) {
					Dungeon.level.destroy(i);
					GameScene.updateMap(i);
					terrainAffected = true;
				}

				//destroys items / triggers bombs caught in the blast.
				Heap heap = Dungeon.level.heaps.get(i);
				if (heap != null) {
					if (heap.type == Heap.Type.DIRT_MOUND){
						//土堆装饰：炸弹爆炸直接炸开并结算奖励（不消耗玩家回合；埋藏物不会被爆炸销毁）
						com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound.blastOpen( heap );
					} else {
						heap.explode();
					}
				}

				//死亡洞窟：爆炸炸毁矿车轨道。放在同格物品爆炸之后，避免刚掉落的轨道被自己的爆炸销毁
				if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel){
					((com.shatteredpixel.shatteredpixeldungeon.levels.DeathCavesLevel) Dungeon.level).blastRail( i );
				}
			}
			
			//子类自行结算伤害时（闪电炸弹）跳过普通爆炸伤害，但保留上面的地形/物品/引爆逻辑
			//炸弹弩：suppressDamage 时同样跳过，伤害由炸弹弩自己按固定 1 格结算
			if (dealsExplosionDamage() && !suppressDamage) {
			for (Char ch : affectedChars){

				//if they have already been killed by another bomb
				if(!ch.isAlive()){
					continue;
				}
				if (isFriendly(ch)){
					continue;
				}

				int dmg = Random.NormalIntRange(4 + Dungeon.scalingDepth(), 12 + 3*Dungeon.scalingDepth());
				//词条挑战：炸弹增幅（仅神器可刷）。
				//⚠️ 只增幅"玩家自己的炸弹"：地图上的爆炸陷阱（ExplosiveTrap.TrapBomb）是 Bomb 子类，
				//   其爆炸同样走本方法，但它是地牢的一部分、与玩家装备无关，不能吃玩家的词条
				//   （玩家 2026-10-19 报：站在陷阱旁时陷阱的爆炸伤害被自己的词条放大）。
				if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.TrapBomb)){
					dmg = Math.round(dmg * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.bombMultiplier());
				}
				//传奇天赋：樱桃炸弹——残留炸弹只造成 50% 伤害
				if (cherryHalf) dmg = Math.max(1, Math.round(dmg * 0.5f));
				dmg -= ch.drRoll();

				if (dmg > 0) {
					ch.damage(dmg, this);
				}
				
				if (ch == Dungeon.hero && !ch.isAlive()) {
					if (this instanceof ConjuredBomb){
						Badges.validateDeathFromFriendlyMagic();
					}
					GLog.n(Messages.get(this, "ondeath"));
					Dungeon.fail(this);
				}
			}
			}
			
			if (terrainAffected) {
				Dungeon.observe();
			}
		}

		//传奇天赋·樱桃炸弹：英雄本人扔出的炸弹爆炸后，原地留下 1 个相同类型的炸弹——
		//只造成 50% 伤害，且残留炸弹本身不再产生残留（防止无限连锁）。
		if (!cherryHalf
				&& cherryThrownByHero
				&& Dungeon.level != null
				&& cell >= 0 && cell < Dungeon.level.length()
				&& !Dungeon.level.pit[cell]
				&& Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.CHERRY_BOMB)){
			Bomb clone = Reflection.newInstance(getClass());
			if (clone != null){
				clone.cherryHalf = true;
				clone.cherryThrownByHero = false;
				clone.quantity(1);
				Heap heap = Dungeon.level.drop(clone, cell);
				if (!heap.isEmpty()){
					heap.sprite.drop(cell);
				}
				//点燃引信：2 回合后残留炸弹再次爆炸
				clone.fuse = clone.createFuse().ignite(clone);
				Actor.addDelayed(clone.fuse, 2);
			}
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
	public Item random() {
		switch(Random.Int( 4 )){
			case 0:
				return new DoubleBomb();
			default:
				return this;
		}
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return fuse != null ? new ItemSprite.Glowing( 0xFF0000, 0.6f) : null;
	}

	@Override
	public int value() {
		return 15 * quantity;
	}
	
	@Override
	public String desc() {
		int depth = Dungeon.hero == null ? 1 : Dungeon.scalingDepth();
		String desc = Messages.get(this, "desc", 4+depth, 12+3*depth);
		if (fuse == null) {
			return desc + "\n\n" + Messages.get(this, "desc_fuse");
		} else {
			return desc + "\n\n" + Messages.get(this, "desc_burning");
		}
	}

	private static final String FUSE = "fuse";
	private static final String CHERRY_HALF = "cherry_half";
	private static final String CHERRY_THROWN = "cherry_thrown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( FUSE, fuse );
		bundle.put( CHERRY_HALF, cherryHalf );
		bundle.put( CHERRY_THROWN, cherryThrownByHero );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cherryHalf = bundle.getBoolean( CHERRY_HALF );
		cherryThrownByHero = bundle.getBoolean( CHERRY_THROWN );
		if (bundle.contains( FUSE ))
			Actor.add( fuse = ((Fuse)bundle.get(FUSE)).ignite(this) );
	}

	//used to track the death from friendly magic badge, if an explosion was conjured by magic
	public static class ConjuredBomb extends Bomb{};

	public static class Fuse extends Actor{

		{
			actPriority = BLOB_PRIO+1; //after hero, before other actors
		}

		protected Bomb bomb;

		public Fuse ignite(Bomb bomb){
			this.bomb = bomb;
			return this;
		}

		@Override
		protected boolean act() {

			//something caused our bomb to explode early, or be defused. Do nothing.
			if (bomb.fuse != this){
				snuff();
				return true;
			}

			//look for our bomb, remove it from its heap, and blow it up.
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.items.contains(bomb)) {

					trigger(heap);
					return true;
				}
			}

			//can't find our bomb, something must have removed it, do nothing.
			bomb.fuse = null;
			snuff();
			return true;
		}

		protected void trigger(Heap heap){
			heap.remove(bomb);
			Catalog.countUse(bomb.getClass());
			bomb.explode(heap.pos);
			snuff();
		}

		public boolean freeze(){
			bomb.fuse = null;
			snuff();
			return true;
		}

		public void snuff(){
			Actor.remove( this );
		}
	}


	public static class DoubleBomb extends Bomb{

		{
			image = ItemSpriteSheet.DBL_BOMB;
			stackable = false;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			Bomb bomb = new Bomb();
			bomb.quantity(2);
			if (bomb.doPickUp(hero, pos)) {
				//isaaaaac.... (don't bother doing this when not in english)
				if (SPDSettings.language() == Languages.ENGLISH)
					hero.sprite.showStatus(CharSprite.NEUTRAL, "1+1 free!");
				return true;
			}
			return false;
		}
	}
	
	public static class EnhanceBomb extends Recipe {
		
		public static final LinkedHashMap<Class<?extends Item>, Class<?extends Bomb>> validIngredients = new LinkedHashMap<>();
		static {
			validIngredients.put(PotionOfFrost.class,           FrostBomb.class);
			validIngredients.put(ScrollOfMirrorImage.class,     WoollyBomb.class);
			
			validIngredients.put(PotionOfLiquidFlame.class,     Firebomb.class);
			validIngredients.put(ScrollOfRage.class,            Noisemaker.class);
			
			validIngredients.put(PotionOfInvisibility.class,    SmokeBomb.class);
			validIngredients.put(ScrollOfRecharging.class,      FlashBangBomb.class);
			
			validIngredients.put(PotionOfHealing.class,         RegrowthBomb.class);
			validIngredients.put(ScrollOfRemoveCurse.class,     HolyBomb.class);
			
			validIngredients.put(GooBlob.class,                 ArcaneBomb.class);
			validIngredients.put(MetalShard.class,              ShrapnelBomb.class);
		}
		
		private static final HashMap<Class<?extends Bomb>, Integer> bombCosts = new HashMap<>();
		static {
			bombCosts.put(FrostBomb.class,      0);
			bombCosts.put(WoollyBomb.class,     0);
			
			bombCosts.put(Firebomb.class,       1);
			bombCosts.put(Noisemaker.class,     1);
			
			bombCosts.put(SmokeBomb.class,      2);
			bombCosts.put(FlashBangBomb.class,      2);

			bombCosts.put(RegrowthBomb.class,   3);
			bombCosts.put(HolyBomb.class,       3);
			
			bombCosts.put(ArcaneBomb.class,     6);
			bombCosts.put(ShrapnelBomb.class,   6);
		}
		
		private Class<? extends Bomb> outputType(ArrayList<Item> ingredients) {
			if (ingredients == null || ingredients.size() != 2) return null;
			for (Item i : ingredients) {
				Class<? extends Bomb> type = validIngredients.get(HomePotionCompat.baseClass(i));
				if (type != null) return type;
			}
			return null;
		}

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients == null || ingredients.size() != 2) return false;
			boolean bomb = false;
			for (Item i : ingredients) {
				if (i == null || !i.isIdentified() || i.quantity() <= 0) return false;
				if (i.getClass() == Bomb.class) bomb = true;
			}
			return bomb && outputType(ingredients) != null;
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			Integer cost = bombCosts.get(outputType(ingredients));
			return cost == null ? 0 : cost;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;
			Item result = sampleOutput(ingredients);
			if (result == null) return null;
			for (Item i : ingredients) i.quantity(i.quantity()-1);

			if (result instanceof ArcaneBomb){
				Catalog.countUse(GooBlob.class);
			} else if (result instanceof ShrapnelBomb){
				Catalog.countUse(MetalShard.class);
			}

			return result;
		}
		
		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			Class<? extends Bomb> type = outputType(ingredients);
			return type == null ? null : Reflection.newInstance(type);
		}
	}
}

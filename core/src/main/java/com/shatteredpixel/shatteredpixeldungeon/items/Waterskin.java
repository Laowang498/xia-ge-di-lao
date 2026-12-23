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
 * but WITHOUT ANY WARRANTY; even without the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TeaBrewing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.DewMissileDOT;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Fadeleaf;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Starflower;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Iterator;

public class Waterskin extends Item {

	private static final int MAX_VOLUME	= 20;
	/** 生命之水天赋下额外 +20 容量。 */
	private static final int WAT_OF_LIFE_BONUS = 20;
	/** 露珠神器天赋下额外 +20 容量。 */
	private static final int DEW_ARTIFACT_BONUS = 20;

	private static final String AC_DRINK	= "DRINK";
	private static final String AC_PURIFY	= "PURIFY";
	/** 传奇天赋·露珠飞弹：发射一颗露水打人。 */
	private static final String AC_FIRE		= "FIRE";
	/** 传奇天赋·露珠神器：把地图上的露珠全吸过来。 */
	private static final String AC_ABSORB	= "ABSORB";
	/** 传奇天赋·露珠神器：花 40 露水给武器 +1 级。 */
	private static final String AC_BLESS	= "BLESS";
	/** 宝可梦模式：消耗露水喂养当前宠物（每滴恢复宠物 5% 最大生命）。 */
	private static final String AC_FEED		= "FEED";
	/** 机关师天赋·泡茶：选一粒种子放进水袋。 */
	private static final String AC_BREW_TEA	= "BREW_TEA";

	/** 泡茶基础所需回合数。 */
	private static final int TEA_BREW_TURNS = 300;

	/** 露珠神器·祝福的露水消耗 */
	private static final int BLESS_COST = 40;
	/** 露珠神器·祝福的武器等级上限（8 级以下才能祝福） */
	private static final int BLESS_MAX_LV = 8;

	/**
	 * 荒芜之地挑战（2026-10-30 玩家口径）：生命之水击杀不再掉露水，改为直接注入水袋。
	 * 返回实际加入的露水量（水袋已满/未携带时为 0）。
	 */
	public static int addWaterDirect( Hero hero, int amount ) {
		if (hero == null || amount <= 0) return 0;
		Waterskin skin = hero.belongings.getItem( Waterskin.class );
		if (skin == null) return 0;
		int room = Math.max( 0, skin.maxVolume(hero) - skin.volume );
		int added = Math.min( amount, room );
		if (added <= 0) return 0;
		skin.volume += added;
		skin.updateQuickslot();
		return added;
	}

	/** 荒芜之地挑战：露珠飞弹选取时直接把水袋充满（返回加入量）。 */
	public static int fillWater( Hero hero ) {
		if (hero == null) return 0;
		Waterskin skin = hero.belongings.getItem( Waterskin.class );
		if (skin == null) return 0;
		int added = Math.max( 0, skin.maxVolume(hero) - skin.volume );
		if (added <= 0) return 0;
		skin.volume += added;
		skin.updateQuickslot();
		return added;
	}

	private static final float TIME_TO_DRINK = 1f;

	private static final String TXT_STATUS	= "%d/%d";

	{
		image = ItemSpriteSheet.WATERSKIN;

		defaultAction = AC_DRINK;

		unique = true;
	}

	private int volume = 0;

	//=========== 机关师天赋·泡茶 ===========
	/** 正在泡的种子类名（null = 没有在泡茶）。存档只存类名并做容错。 */
	private String teaSeed = null;
	/** 剩余回合：-1 = 未泡茶，0 = 已泡好，>0 = 还需多少回合。 */
	private int teaTurns = -1;


	private static final String VOLUME	= "volume";
	private static final String TEA_SEED	= "tea_seed";
	private static final String TEA_TURNS	= "tea_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VOLUME, volume );
		if (teaSeed != null) {
			bundle.put( TEA_SEED, teaSeed );
			bundle.put( TEA_TURNS, teaTurns );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		volume	= bundle.getInt( VOLUME );
		teaSeed = null;
		teaTurns = -1;
		if (bundle.contains( TEA_SEED )) {
			String name = bundle.getString( TEA_SEED );
			//种子类不存在（换版本/删模组）时直接丢弃泡茶状态，避免读档崩溃
			if (seedClassFromName(name) != null) {
				teaSeed = name;
				teaTurns = Math.max( 0, bundle.getInt( TEA_TURNS ) );
			}
		}
	}

	/** 当前水袋容量上限（生命之水 +20、露珠神器 +20）。 */
	public int maxVolume( Hero hero ) {
		int max = MAX_VOLUME;
		if (hero != null && Dungeon.hasLegendTalent(LegendTalent.WATER_OF_LIFE)) {
			max += WAT_OF_LIFE_BONUS;
		}
		if (hero != null && Dungeon.hasLegendTalent(LegendTalent.DEW_ARTIFACT)) {
			max += DEW_ARTIFACT_BONUS;
		}
		return max;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//泡茶：读档/拾取后补挂计时 Buff（幂等），缺少它泡茶就不会推进
		if (hero != null && hasTea() && hero.buff(TeaBrewing.class) == null) {
			Buff.affect( hero, TeaBrewing.class );
		}
		if (volume > 0) {
			actions.add( AC_DRINK );
		}
		//机关师天赋·泡茶：尚未泡茶且背包里有可用种子时出现按钮
		if (hero != null && teaSeed == null) {
			int teaLvl = teaTalentLevel( hero );
			if (teaLvl >= 1 && hasEligibleTeaSeed( hero, teaLvl )) {
				actions.add( AC_BREW_TEA );
			}
		}
		//宝可梦模式：当前宠物存在且未满血时提供「喂养」按钮
		if (hero != null && volume > 0
				&& com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.canFeed()){
			actions.add( AC_FEED );
		}
		//生命之水天赋 + 水袋满（40/40）时出现"净化"按钮
		if (hero != null && Dungeon.hasLegendTalent(LegendTalent.WATER_OF_LIFE)
				&& isFullForPurify(hero)) {
			actions.add( AC_PURIFY );
		}
		//传奇天赋·露珠飞弹：有露水就能发射
		if (hero != null && volume > 0 && Dungeon.hasLegendTalent(LegendTalent.DEW_MISSILE)) {
			actions.add( AC_FIRE );
		}
		//传奇天赋·露珠神器：吸取（有露水可吸时给按钮）+ 祝福（满 40 露水）
		if (hero != null && Dungeon.hasLegendTalent(LegendTalent.DEW_ARTIFACT)) {
			if (dewOnLevel() > 0) {
				actions.add( AC_ABSORB );
			}
			if (volume >= BLESS_COST) {
				actions.add( AC_BLESS );
			}
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (action.equals(AC_BREW_TEA)) return "泡茶";
		if (action.equals(AC_PURIFY)) return "净化";
		if (action.equals(AC_FIRE)) return "发射";
		if (action.equals(AC_ABSORB)) return "吸取";
		if (action.equals(AC_BLESS)) return "祝福";
		if (action.equals(AC_FEED)) return "喂养";
		return super.actionName(action, hero);
	}

	/** 地图上（地面上，不含在售商品）一共有多少点露水。 */
	private int dewOnLevel() {
		if (Dungeon.level == null) return 0;
		int n = 0;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			if (heap.type != Heap.Type.HEAP) continue;
			for (Item it : heap.items) {
				if (it instanceof Dewdrop) n += it.quantity;
			}
		}
		return n;
	}

	@Override
	public void execute( final Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_BREW_TEA )) {

			//机关师天赋·泡茶：选一粒种子消耗并开始计时（1 粒）
			if (teaSeed != null) {
				GLog.w("水袋里已经在泡茶了");
				return;
			}
			final int teaLvl = teaTalentLevel( hero );
			if (teaLvl < 1) {
				GLog.w("你没有学会泡茶");
				return;
			}
			GameScene.selectItem(new WndBag.ItemSelector() {
				@Override
				public String textPrompt() {
					return "选择一粒种子泡茶（" + TEA_BREW_TURNS + " 回合）";
				}

				@Override
				public Class<? extends Bag> preferredBag() {
					return Bag.class;
				}

				@Override
				public boolean itemSelectable(Item item) {
					return isTeaSeedUsable( item, teaLvl );
				}

				@Override
				public void onSelect(Item item) {
					if (item == null) return; //取消
					Plant.Seed consumed = item instanceof Plant.Seed
							? (Plant.Seed)item.detach( hero.belongings.backpack )
							: null;
					if (consumed == null) return;

					teaSeed = consumed.getClass().getName();
					teaTurns = TEA_BREW_TURNS;
					Buff.affect( hero, TeaBrewing.class );
					updateQuickslot();
					GLog.p("泡茶：放进" + consumed.title() + "，还需 " + TEA_BREW_TURNS + " 回合");
					hero.spendAndNext( 1f );
				}
			});

		} else if (action.equals( AC_DRINK )) {

			if (volume > 0) {

				float missingHealthPercent = 1f - (hero.HP / (float)hero.HT);

				//each drop is worth 5% of total health
				float dropsNeeded = missingHealthPercent / 0.05f;

				//we are getting extra heal value, scale back drops needed accordingly
				if (dropsNeeded > 1.01f && VialOfBlood.delayBurstHealing()){
					dropsNeeded /= VialOfBlood.totalHealMultiplier();
				}

				//add extra drops if we can gain shielding
				int curShield = 0;
				if (hero.buff(Barrier.class) != null) curShield = hero.buff(Barrier.class).shielding();
				int maxShield = Math.round(hero.HT *0.2f*hero.pointsInTalent(Talent.SHIELDING_DEW));
				if (hero.hasTalent(Talent.SHIELDING_DEW)){
					float missingShieldPercent = 1f - (curShield / (float)maxShield);
					missingShieldPercent *= 0.2f*hero.pointsInTalent(Talent.SHIELDING_DEW);
					if (missingShieldPercent > 0){
						dropsNeeded += missingShieldPercent / 0.05f;
					}
				}

				//trimming off 0.01 drops helps with floating point errors
				int dropsToConsume = (int)Math.ceil(dropsNeeded - 0.01f);
				dropsToConsume = (int)GameMath.gate(1, dropsToConsume, volume);

				if (Dewdrop.consumeDew(dropsToConsume, hero, true)){
					volume -= dropsToConsume;
					Catalog.countUses(Dewdrop.class, dropsToConsume);

					hero.spend(TIME_TO_DRINK);
					hero.busy();

					Sample.INSTANCE.play(Assets.Sounds.DRINK);
					//高清皮肤（深海女仆）：喝水与吃东西共用同一套进食动画
					boolean hdDrank = false;
					if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
						hdDrank = ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playHdEat();
					}
					if (!hdDrank) hero.sprite.operate(hero.pos);

					updateQuickslot();

					//泡茶天赋：茶已泡好时，这一口额外获得所选种子的效果
					if (isTeaReady()) applyTea(hero);
				}


			} else {
				GLog.w( Messages.get(this, "empty") );
			}

		} else if (action.equals( AC_FEED )) {
			//宝可梦模式：喂养当前宠物（每滴露水恢复宠物 5% 最大生命，一次性补满）
			if (volume <= 0){
				GLog.w( Messages.get(this, "empty") );
				return;
			}
			int[] fhp = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.feedTargetHp();
			if (fhp == null || fhp[0] >= fhp[1]){
				GLog.w("宠物状态良好，无需喂养");
				return;
			}
			int missing = fhp[1] - fhp[0];
			int perDrop = Math.max(1, Math.round(fhp[1] * 0.05f));
			int drops = Math.min((int)Math.ceil(missing / (float)perDrop), volume);
			if (drops <= 0) return;

			int healed = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.feedDew(drops);
			if (healed <= 0) return;

			volume -= drops;
			Catalog.countUses(Dewdrop.class, drops);

			hero.spend(TIME_TO_DRINK);
			hero.busy();
			Sample.INSTANCE.play(Assets.Sounds.DRINK);
			//高清皮肤（深海女仆）：喂食与喝水共用同一套进食动画
			boolean hdFed = false;
			if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
				hdFed = ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playHdEat();
			}
			if (!hdFed) hero.sprite.operate(hero.pos);

			updateQuickslot();
			GLog.p("消耗 " + drops + " 滴露水，宠物恢复了 " + healed + " 点生命。");

		} else if (action.equals( AC_PURIFY )) {
			//生命之水天赋 + 水袋满时启用：选择背包/装备栏一件物品 → 消耗全部水 → 鉴定 + 清除诅咒
			if (!isFullForPurify(hero)) {
				GLog.w("生命之水：水袋未满，无法使用净化");
				return;
			}
			GameScene.selectItem(new WndBag.ItemSelector() {
				@Override
				public String textPrompt() {
					return "选择一件物品进行鉴定与清诅咒";
				}

				@Override
				public Class<? extends Bag> preferredBag() {
					return Bag.class;
				}

				@Override
				public boolean itemSelectable(Item item) {
					return item != null && (item instanceof EquipableItem
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact
							|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket);
				}

				@Override
				public void onSelect(Item item) {
					if (item == null) return; //取消
					//消耗全部水
					volume = 0;
					updateQuickslot();
					//鉴定 + 清除诅咒（复用驱邪卷轴流程；无诅咒则仅鉴定，同样消耗水）
					item.identify(); //完整鉴定（等级与诅咒一并已知；仅设 cursedKnown 不算鉴定）
					ScrollOfRemoveCurse.uncurse(hero, item);
					GLog.p("生命之水：净化完成，已鉴定并清除诅咒");
					hero.spend(TIME_TO_DRINK);
					hero.busy();
					Sample.INSTANCE.play(Assets.Sounds.DRINK);
					hero.sprite.operate(hero.pos);
				}
			});

		} else if (action.equals( AC_FIRE )) {

			//传奇天赋·露珠飞弹：消耗 1 露水，选一名敌人发射
			if (volume <= 0) {
				GLog.w( Messages.get(this, "empty") );
				return;
			}
			GameScene.selectCell(new CellSelector.Listener() {
				@Override
				public void onSelect(Integer cell) {
					if (cell == null) return; //取消
					//按弹道取实际命中格，点到敌人旁边一格也能打中
					int dst = new Ballistica(hero.pos, cell, Ballistica.PROJECTILE).collisionPos;
					Char target = Actor.findChar(dst);
					if (target == null || target == hero) {
						GLog.w("露珠飞弹：请选择一名敌人");
						return;
					}
					boolean friendly = target.alignment == hero.alignment;
					//机关师泡茶：水袋里的种子会附在露珠上一起发射（只消耗一次）
					Plant.Seed teaCarry = null;
					if (teaSeed != null && teaTalentLevel(hero) >= 1) {
						Plant.Seed candidate = teaSeedInstance();
						if (friendly && (candidate == null || !isPositiveSeed(candidate))) {
							GLog.w("露珠飞弹：茶里放的不是增益种子，无法对友军使用");
							return;
						}
						teaCarry = consumeTeaSeed();
					}
					if (friendly && teaCarry == null) {
						GLog.w("露珠飞弹：请选择一名敌人");
						return;
					}
					fireDewMissile(hero, dst, target, teaCarry, friendly);
				}

				@Override
				public String prompt() {
					return "选择一名敌人发射露珠飞弹";
				}
			});

		} else if (action.equals( AC_ABSORB )) {

			//传奇天赋·露珠神器：地图上所有露珠飞向英雄（水袋装不下的留在原地）
			int room = Math.max(0, maxVolume(hero) - volume);
			if (room <= 0) {
				GLog.w("露珠神器：水袋已满");
				return;
			}
			int gained = 0;
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.type != Heap.Type.HEAP) continue;
				boolean any = false;
				Iterator<Item> it = heap.items.iterator();
				while (it.hasNext()) {
					Item item = it.next();
					if (!(item instanceof Dewdrop)) continue;
					any = true;
					int take = Math.min(item.quantity, room);
					if (take <= 0) break;
					room -= take;
					gained += take;
					if (take < item.quantity) {
						item.quantity -= take;
					} else {
						it.remove();
					}
				}
				if (any && gained > 0) {
					//每堆飞一颗水珠过去（纯视觉）
					((MissileSprite)hero.sprite.parent.recycle(MissileSprite.class))
							.reset(heap.pos, hero.sprite, new Dewdrop(), new Callback() {
								@Override
								public void call() {
								}
							});
					if (heap.items.isEmpty()) heap.destroy();
				}
			}
			if (gained > 0) {
				volume = Math.min(maxVolume(hero), volume + gained);
				updateQuickslot();
				GLog.p("露珠神器：吸取了 " + gained + " 点露水");
				hero.spendAndNext(1f);
			} else {
				GLog.w("露珠神器：地图上没有露珠");
			}

		} else if (action.equals( AC_BLESS )) {

			//传奇天赋·露珠神器：花 40 露水，把一把 8 级以下的武器 +1 级
			if (volume < BLESS_COST) {
				GLog.w("露珠神器：露水不足 " + BLESS_COST);
				return;
			}
			GameScene.selectItem(new WndBag.ItemSelector() {
				@Override
				public String textPrompt() {
					return "选择一把武器进行祝福（+" + BLESS_MAX_LV + " 级以下，消耗 " + BLESS_COST + " 露水）";
				}

				@Override
				public Class<? extends Bag> preferredBag() {
					return Bag.class;
				}

				@Override
				public boolean itemSelectable(Item item) {
					return item instanceof Weapon && item.level() < BLESS_MAX_LV;
				}

				@Override
				public void onSelect(Item item) {
					if (item == null) return; //取消
					if (volume < BLESS_COST) {
						GLog.w("露珠神器：露水不足 " + BLESS_COST);
						return;
					}
					volume -= BLESS_COST;
					updateQuickslot();
					item.upgrade();
					GLog.p("露珠神器：祝福「" + item.title() + "」，等级 +1");
					hero.spendAndNext(TIME_TO_DRINK);
				}
			});
		}
	}

	/**
	 * 露珠飞弹的单次发射：扣 1 露水、水珠飞过去、命中 1~5+英雄等级 点物理伤害，
	 * 并让敌人在 3 回合内持续受到 8 点魔法伤害。
	 * <p>机关师泡茶：teaCarry 非空时，露珠额外附带该种子的效果；
	 * 命中友军（friendly=true）不造成伤害，只给友军施加增益种子效果。
	 */
	private void fireDewMissile( final Hero hero, int cell, final Char target,
			final Plant.Seed teaCarry, final boolean friendly ) {
		volume--;
		updateQuickslot();

		hero.busy();
		hero.sprite.operate(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.MISS);

		((MissileSprite)hero.sprite.parent.recycle(MissileSprite.class))
				.reset(hero.sprite, cell, new Dewdrop(), new Callback() {
					@Override
					public void call() {
						if (hero.isAlive() && target.isAlive()) {
							if (friendly) {
								//友军：不受伤，只获得增益种子效果
								if (teaCarry != null) {
									applySeedToChar(teaCarry, target);
									GLog.p("露珠飞弹：为友军附加" + teaCarry.title() + "的效果");
								}
							} else {
								//[等级] = 英雄等级，和彗星（2+等级）同一套口径
								int dmg = Random.IntRange(1, 5) + hero.lvl;
								target.damage(dmg, hero);
								//露珠命中：摧毁目标格及相邻格的完美机甲魔法光球
								com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PerfectMechaOrb.destroyAtCell( target.pos );
								GLog.p("露珠飞弹：造成 " + dmg + " 点物理伤害"
										+ (target.isAlive() ? "，3 回合内持续受到魔法伤害" : ""));
								if (teaCarry != null) {
									//负面种子直接作用于敌人；增益种子也按原始效果生效
									applySeedToChar(teaCarry, target);
									GLog.p("露珠飞弹：附带" + teaCarry.title() + "的效果");
								}
								if (target.isAlive()) Buff.affect(target, DewMissileDOT.class).refresh();
							}
						}
						hero.spendAndNext(1f);
					}
				});
	}

	/** 把种子效果施加到目标身上（与吃种子同一入口，不额外种植物）。 */
	private void applySeedToChar( Plant.Seed seed, Char target ){
		if (seed == null || target == null || Dungeon.level == null) return;
		Plant plant = seed.couch( target.pos, Dungeon.level );
		if (plant != null) plant.activate( target );
	}

	/** 取出并清空水袋里的茶种（发射带种子的露珠或饮茶时调用）。 */
	private Plant.Seed consumeTeaSeed(){
		Plant.Seed seed = teaSeedInstance();
		teaSeed = null;
		teaTurns = -1;
		updateQuickslot();
		return seed;
	}

	@Override
	public String info() {
		String info = super.info();

		if (volume == 0){
			info += "\n\n" + Messages.get(this, "desc_water");
		} else {
			info += "\n\n" + Messages.get(this, "desc_heal");
		}

		if (isFull()){
			info += "\n\n" + Messages.get(this, "desc_full");
		}

		if (teaSeed != null) {
			String seedName = teaSeedName();
			if (teaTurns > 0) {
				info += "\n\n泡茶中：" + seedName + "，还需 " + teaTurns + " 回合";
			} else {
				info += "\n\n茶已泡好：" + seedName + "（饮用时额外获得其效果）";
			}
		}

		return info;
	}

	public void empty() {
		volume = 0;
		updateQuickslot();
	}

	/** 观察者模式 AI 用：袋里还剩几滴露水（volume 是私有的，AI 那边读不到）。 */
	public int dewLeft() {
		return volume;
	}

	/**
	 * 观察者模式 AI 用：直接喝一口露水，跳过动作菜单。
	 *
	 * 返回**是否真的喝掉了**，返回值不是装饰 —— execute 的 DRINK 分支只在
	 * Dewdrop.consumeDew(...) 成功的那个 if 里 hero.spend(TIME_TO_DRINK)，
	 * 没喝成就是一分钱回合都没花。调用方（HeroAI）拿到 false 必须继续往下走别的规则，
	 * 要是当成「这一回合已经处理了」直接 return，AI 就会原地卡死在这条规则上。
	 */
	public boolean aiDrink( Hero hero ) {
		int before = volume;
		execute( hero, AC_DRINK );
		return volume < before;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	public boolean isFull() {
		//按"实际容量上限"判定（生命之水天赋下为 40）：露水收集/安卡祝福/泉水填充同口径，
		//否则 20 滴即判满 → 露水不再入袋而是直接回血（BUG：上限 +20 形同虚设）
		return volume >= maxVolume(Dungeon.hero);
	}

	public boolean isFullForPurify( Hero hero ) {
		return volume >= maxVolume(hero);
	}

	public void collectDew( Dewdrop dew ) {

		GLog.i( Messages.get(this, "collected") );
		volume += dew.quantity;
		int max = maxVolume(Dungeon.hero);
		if (volume >= max) {
			volume = max;
			GLog.p( Messages.get(this, "full") );
		}

		updateQuickslot();
	}

	public void fill() {
		volume = maxVolume(Dungeon.hero);
		updateQuickslot();
	}

	@Override
	public String status() {
		return Messages.format( TXT_STATUS, volume, maxVolume(Dungeon.hero) );
	}

	//=========== 机关师天赋·泡茶 ===========

	/**
	 * 泡茶天赋等级。
	 * TODO F5：Talent 尚未登记「泡茶」，这里先写死为 +2，F5 接入真实天赋查询后只需改本方法。
	 */
	private static int teaTalentLevel( Hero hero ) {
		if (hero == null || hero.heroClass != HeroClass.ENGINEER) return 0;
		return hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_TEA );
	}

	/** 水袋里是否有茶（泡制中或已泡好）。 */
	public boolean hasTea() {
		return teaSeed != null;
	}

	/** 茶是否已经泡好（热量把泡茶时间减到 0 也算煮好）。 */
	public boolean isTeaReady() {
		return teaSeed != null && teaTurns <= 0;
	}

	/**
	 * 每英雄回合推进泡茶计时（由 TeaBrewing 驱动）。
	 * 水袋在背包里每回合 -1；被扔到地上时按落点加热：火焰 -50、祭坛/余烬 -30。
	 * @return 本次找到的水袋；当前层找不到时返回 null（由 Buff 继续等待）
	 */
	public static Waterskin tickTea( Hero hero ) {
		if (hero == null) return null;

		Waterskin carried = hero.belongings.getItem( Waterskin.class );
		if (carried != null) {
			carried.advanceTea( 1 );
			return carried;
		}

		if (Dungeon.level == null) return null;
		for (Heap heap : Dungeon.level.heaps.valueList()) {
			Waterskin onGround = null;
			for (Item item : heap.items) {
				if (item instanceof Waterskin) {
					onGround = (Waterskin)item;
					break;
				}
			}
			if (onGround == null) continue;

			int heat = 1;
			if (Blob.volumeAt( heap.pos, Fire.class ) > 0) {
				heat = 50;
			} else if (Blob.volumeAt( heap.pos, SacrificialFire.class ) > 0
					|| Dungeon.level.map[heap.pos] == Terrain.EMBERS) {
				heat = 30;
			}
			onGround.advanceTea( heat );
			return onGround;
		}
		return null;
	}

	/** 推进泡茶计时（amount 为普通回合，或加热折算的回合数）。 */
	public void advanceTea( int amount ) {
		if (teaSeed == null || teaTurns <= 0) return;
		teaTurns = Math.max( 0, teaTurns - amount );
	}

	/** 饮用整袋水时附加的茶效果（一次性，泡好后只生效一次）。 */
	private void applyTea( Hero hero ) {
		if (hero == null) return;
		Plant.Seed seed = teaSeedInstance();
		teaSeed = null;
		teaTurns = -1;
		updateQuickslot();
		if (seed == null) return;

		if (teaTalentLevel( hero ) >= 2 && reverseNegativeSeed( seed, hero )) {
			return;
		}
		//正面种子：直接复用植物自身效果（与「食用种子」同一入口）
		Plant plant = seed.couch( hero.pos, Dungeon.level );
		if (plant != null) {
			plant.activate( hero );
		}
	}

	/** +2：负面种子煮熟后逆转；返回 true 表示已按逆转表处理（不再触发原效果）。 */
	private boolean reverseNegativeSeed( Plant.Seed seed, Hero hero ) {
		if (seed instanceof Sorrowmoss.Seed) {
			Buff.detach( hero, Poison.class );
			GLog.p("茶香清除了中毒");
			return true;
		}
		if (seed instanceof Firebloom.Seed) {
			Buff.detach( hero, Chill.class );
			Buff.detach( hero, Frost.class );
			GLog.p("茶香清除了冻伤与冰冻");
			return true;
		}
		if (seed instanceof Icecap.Seed) {
			Buff.detach( hero, Burning.class );
			GLog.p("茶香清除了灼烧");
			return true;
		}
		if (seed instanceof Stormvine.Seed) {
			clearToxicGas( hero );
			GLog.p("茶香驱散了附近的毒云");
			return true;
		}
		return false;
	}

	/** 风暴藤逆转：清除英雄周围 2 格内的毒云。 */
	private void clearToxicGas( Hero hero ) {
		if (Dungeon.level == null) return;
		ToxicGas gas = (ToxicGas)Dungeon.level.blobs.get( ToxicGas.class );
		if (gas == null || gas.volume <= 0 || gas.cur == null) return;

		int len = Math.min( Dungeon.level.length(), gas.cur.length );
		for (int i = 0; i < len; i++) {
			if (gas.cur[i] > 0 && Dungeon.level.distance( hero.pos, i ) <= 2) {
				gas.clear( i );
				if (Dungeon.level.heroFOV[i]) {
					CellEmitter.get( i ).burst( Speck.factory( Speck.DISCOVER ), 2 );
				}
			}
		}
	}

	//=========== 泡茶·种子筛选 ===========

	/** 背包（含袋子）里是否有当前天赋等级可用的种子。 */
	private static boolean hasEligibleTeaSeed( Hero hero, int teaLvl ) {
		if (hero == null) return false;
		for (Item item : hero.belongings) {
			if (isTeaSeedUsable( item, teaLvl )) return true;
		}
		return false;
	}

	/**
	 * 可泡茶的种子：+1 只允许正面种子；+2 额外开放 4 种可逆转的负面种子。
	 * 腐莓（毒气且唯一）、盲草（逆转表未定义）、触手幼苗（无效果）、蓝果丛（不掉种子）全部过滤。
	 */
	private static boolean isTeaSeedUsable( Item item, int teaLvl ) {
		if (!(item instanceof Plant.Seed)) return false;
		if (item.getClass() == Plant.Seed.PlaceHolder.class) return false;
		if (isPositiveSeed( item )) return true;
		return teaLvl >= 2 && isReversibleNegativeSeed( item );
	}

	private static boolean isPositiveSeed( Item item ) {
		return item instanceof Sungrass.Seed
				|| item instanceof Earthroot.Seed
				|| item instanceof Mageroyal.Seed
				|| item instanceof Starflower.Seed
				|| item instanceof Swiftthistle.Seed
				|| item instanceof Fadeleaf.Seed;
	}

	private static boolean isReversibleNegativeSeed( Item item ) {
		return item instanceof Sorrowmoss.Seed
				|| item instanceof Firebloom.Seed
				|| item instanceof Icecap.Seed
				|| item instanceof Stormvine.Seed;
	}

	/** 按类名解析种子类；类不存在时返回 null（读档容错）。 */
	private static Class<? extends Plant.Seed> seedClassFromName( String name ) {
		if (name == null) return null;
		try {
			Class<?> c = Class.forName( name );
			if (Plant.Seed.class.isAssignableFrom( c )) {
				return c.asSubclass( Plant.Seed.class );
			}
		} catch (ClassNotFoundException e) {
			//种子类不存在：视为无效泡茶状态
		}
		return null;
	}

	private Plant.Seed teaSeedInstance() {
		Class<? extends Plant.Seed> c = seedClassFromName( teaSeed );
		return c == null ? null : Reflection.newInstance( c );
	}

	private String teaSeedName() {
		Plant.Seed seed = teaSeedInstance();
		return seed == null ? "未知种子" : seed.title();
	}

}

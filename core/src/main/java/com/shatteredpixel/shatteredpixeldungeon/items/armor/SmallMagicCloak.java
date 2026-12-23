/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小魔法斗篷：2阶护甲。
 * - 抵挡 0~5（每级 +1 最大、每 2 级 +1 最小），力量需求 12（首次升级 -1 后恒为 11）
 * - 穿着时提升魔法伤害：0~1 起步（每 2 级 +1 最大、每 3 级 +1 最小），每次魔法伤害独立 roll
 * - 吸能：点击「吸收」消耗一根已鉴定法杖，计数 0/3；吸满 3 根后可放入炼金釜，
 *   用 15 炼金能量转化为「星夜斗篷」（保留等级/刻印）
 * - 掉落（按职业）：法师/牧师进 T2 常规池（含商店 25% 替换）；
 *   其他职业仅在次级BOSS库房地面散落与金宝箱各 10% 额外追加（不占原本掉落物池）
 */
package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class SmallMagicCloak extends Armor implements MagicBoostFuncs.MagicDamageBonusProvider {

	/** 吸能上限：3 根法杖 */
	public static final int MAX_ABSORB = 3;

	/** 已吸取法杖数（0~3，持久化） */
	public int absorbed = 0;

	/** 累计已吸收法杖的等级余数：每累计 2 级，斗篷 +1 等级（持久化） */
	public int absorbLvlProgress = 0;

	{
		image = ItemSpriteSheet.SMALL_MAGIC_CLOAK;
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	public SmallMagicCloak() {
		super( 2 );
	}

	// ==================== 面板数值 ====================

	@Override
	public int DRMax( int lvl ) {
		return 5 + lvl;      //每级 +1 最大抵挡
	}

	@Override
	public int DRMin( int lvl ) {
		return Math.max( 0, lvl ) / 2;   //每 2 级 +1 最小抵挡（向下取整）
	}

	@Override
	public int STRReq( int lvl ) {
		//仅首次升级 -1 力量需求，此后锁 11；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 12 : 11 );
	}

	// ==================== 魔法伤害提升（每次伤害独立 roll） ====================

	public static int magicBonusMin( int lvl ){
		return Math.max( 0, lvl ) / 3;        //每 3 级 +1 最小
	}

	public static int magicBonusMax( int lvl ){
		return 1 + Math.max( 0, lvl ) / 2;    //基础 1，每 2 级 +1 最大（0 级即 0~1）
	}

	@Override
	public int magicBonusMin(){
		return magicBonusMin( buffedLvl() );
	}

	@Override
	public int magicBonusMax(){
		return magicBonusMax( buffedLvl() );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.3f );
	}

	// ==================== 吸收法杖 ====================

	private static final String AC_ABSORB = "ABSORB";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (absorbed < MAX_ABSORB){
			actions.add( AC_ABSORB );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_ABSORB )) {
			curUser = hero;
			GameScene.selectItem( itemSelector );
		}
	}

	private final WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(SmallMagicCloak.class, "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			//可吸收：背包中已鉴定的法杖（Wand 类；不含法师魔杖等近战武器类）
			return item instanceof Wand && item.isIdentified();
		}

		@Override
		public void onSelect(Item item) {
			if (item == null) return;
			if (!(item instanceof Wand) || !item.isIdentified()) return;
			if (absorbed >= MAX_ABSORB) {
				GLog.w( Messages.get(SmallMagicCloak.class, "absorb_full") );
				return;
			}
			//每吸收 2 级的法杖（总等级）就使斗篷 +1 等级，余数累积保留
			int wandLvl = Math.max( 0, item.level() );
			absorbLvlProgress += wandLvl;
			int lvlGain = 0;
			while (absorbLvlProgress >= 2){
				absorbLvlProgress -= 2;
				upgrade( 1 );
				lvlGain++;
			}

			//消耗整根法杖（注意 BUG 056：先判数量再处理，避免残留背包）
			if (item.quantity() > 1){
				item.quantity( item.quantity() - 1 );
			} else {
				item.detach( curUser.belongings.backpack );
			}
			absorbed++;
			Sample.INSTANCE.play( Assets.Sounds.DRINK );
			GLog.p( Messages.get(SmallMagicCloak.class,
					absorbed >= MAX_ABSORB ? "absorb_ready" : "absorb_ok", absorbed, MAX_ABSORB) );
			if (lvlGain > 0){
				GLog.p( Messages.get(SmallMagicCloak.class, "absorb_levelup", lvlGain) );
			}
			Item.updateQuickslot();
			curUser.spendAndNext( 1f );
		}
	};

	// ==================== 描述 ====================

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				magicBonusMin( buffedLvl() ), magicBonusMax( buffedLvl() ) );
		info += "\n" + Messages.get( this, "absorb_state", absorbed, MAX_ABSORB );
		if (absorbed >= MAX_ABSORB){
			info += "\n" + Messages.get( this, "absorb_ready_hint" );
		}
		return info;
	}

	// ==================== 持久化 ====================

	private static final String ABSORBED = "absorbed";
	private static final String ABSORB_LVL = "absorb_lvl_progress";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ABSORBED, absorbed );
		bundle.put( ABSORB_LVL, absorbLvlProgress );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		absorbed = Math.max( 0, Math.min( MAX_ABSORB, bundle.getInt( ABSORBED ) ) );
		absorbLvlProgress = Math.max( 0, bundle.getInt( ABSORB_LVL ) );
	}

	// ==================== 炼金配方：小魔法斗篷(吸满3) + 15能量 → 星夜斗篷 ====================

	/**
	 * 自定义配方（不能用 SimpleRecipe：会 new 新实例丢失斗篷的等级/刻印状态）。
	 * 注入炼金釜的斗篷即 ingredients 中的实例；brew 只把数量归零，由炼金界面清理。
	 */
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			if (ingredients == null || ingredients.size() != 1) return false;
			Item i = ingredients.get(0);
			return i instanceof SmallMagicCloak
					&& ((SmallMagicCloak) i).absorbed >= MAX_ABSORB
					&& i.isIdentified();
		}

		@Override
		public int cost(ArrayList<Item> ingredients) {
			return 15;
		}

		@Override
		public Item sampleOutput(ArrayList<Item> ingredients) {
			StarNightCloak out = new StarNightCloak();
			if (ingredients != null && !ingredients.isEmpty() && ingredients.get(0) instanceof SmallMagicCloak){
				out.level( ((SmallMagicCloak) ingredients.get(0)).level() );
			}
			return out;
		}

		@Override
		public Item brew(ArrayList<Item> ingredients) {
			if (!testIngredients(ingredients)) return null;

			SmallMagicCloak cloak = null;
			for (Item i : ingredients){
				if (i instanceof SmallMagicCloak){
					cloak = (SmallMagicCloak) i;
					break;
				}
			}
			if (cloak == null) return null;

			StarNightCloak out = new StarNightCloak();
			//继承等级与刻印（经验口径：与"升级套件金化"保状态一致）
			out.level( cloak.level() );
			if (cloak.glyph != null){
				out.inscribe( cloak.glyph );
				out.glyphHardened = cloak.glyphHardened;
			}
			out.cursed = cloak.cursed;
			out.cursedKnown = cloak.cursedKnown;
			out.identify();

			//词条挑战：继承来源斗篷的既有词条；若没有则在产出时掷点（参考英雄圣剑，预览 sampleOutput 不掷点）
			if (cloak.hasAffixes()){
				for (int[] a : cloak.affixes()){
					out.addAffix( a[0], a[1] );
				}
			}
			AffixRoller.tryAffix( out );

			//斗篷若在快捷栏，数量归零后会被当作“占位物品”写入存档，重进游戏时多出一件，
			//因此消耗前必须先解除快捷栏引用
			Dungeon.quickslot.clearItem( cloak );

			//消耗斗篷（数量归零后由炼金界面移除）
			cloak.quantity( cloak.quantity() - 1 );
			return out;
		}
	}
}

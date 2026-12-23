/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小型治疗药水：治疗药水的缩小版（同款瓶型，仅更小）。
 * 效果：治疗量为治疗药水的一半（(int)(0.4*HT+7)，含艾黎天赋 +10%），不清除任何负面状态。
 * 来源：营地商人「购买初始物品」、紧急救援呼救器生成、控制台；不进入常规随机药水池。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class PotionOfSmallHealing extends Potion {

	{
		//治疗药水瓶同款造型缩小版（独立槽位；非随机颜色）
		image = ItemSpriteSheet.POTION_SMALL_HEAL;
	}

	//不走随机颜色识别，固定为小瓶治疗药水图标（读档/重置后仍保持，复刻 PotionOfTempStrength 范式）
	@Override
	public void reset(){
		super.reset();
		image = ItemSpriteSheet.POTION_SMALL_HEAL;
	}

	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public void apply( Hero hero ) {
		identify();

		//传奇天赋（2026-11-14）：吸血之牙——喝下治疗药水（含小瓶治疗药水）时重置本层次数
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.vampiricFangResetOnPotion( hero );

		//治疗量为治疗药水的一半；不清除中毒/流血/虚弱等负面状态
		if (Dungeon.isChallenged(Challenges.NO_HEALING)){
			PotionOfHealing.pharmacophobiaProc( hero );
		} else if (hero.buff(DyingCounterShield.class) != null){
			//传奇天赋：濒死反击护盾存在期间无法获得治疗
			GLog.w("濒死反击：护盾存在，无法获得治疗");
		} else {
			int healAmt = (int) (0.4f * hero.HT + 7);
			//词条挑战：药水效果增幅（治疗类）
			healAmt = Math.round(healAmt * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionMultiplier());
			//传奇天赋：统一治疗增幅由 Healing.setHeal 内部调用 ampHeal 处理，此处不再单独加成
			Healing healing = Buff.affect(hero, Healing.class);
			healing.setHeal(healAmt, 0.25f, 0, true);
			GLog.p( Messages.get(this, "heal") );
		}
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}

	// ==================== 宝可梦模式：喂养宠物（2026-11-11） ====================
	public static final String AC_FEED = "FEED";

	@Override
	public java.util.ArrayList<String> actions( Hero hero ) {
		java.util.ArrayList<String> actions = super.actions( hero );
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.canFeed()){
			actions.add( AC_FEED );
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (action.equals( AC_FEED )) return "喂养";
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ) {
		if (action.equals( AC_FEED )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetPotionEffects.feedFromItem( this, hero );
			return;
		}
		super.execute( hero, action );
	}
}
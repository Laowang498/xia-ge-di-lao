/*
 * 宝可梦模式·宠物投喂药水
 *
 * 玩家口径（2026-11-10）：
 *  1. 可以对宠物投出药水，让宠物获得这瓶药水的 buff；
 *  2. 宠物免疫玩家投出的负面药水（含毒雾类）。
 *
 * 本类只处理「正向、对宠物有意义」的药水；负面药水的免疫在各自 Blob / 直接结算处处理。
 * 只有投掷落点正好是出战宠物所在格时才会接管，避免普通投掷药水误触。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Stamina;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ToxicImbue;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLevitation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfMindVision;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfMagicalSight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStamina;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public final class PetPotionEffects {

	private PetPotionEffects(){}

	/**
	 * 尝试把落在 cell 的药水喂给该格的宠物。
	 * @return true = 已被宠物接收（药水不落地、不再走原版碎裂结算）。
	 */
	public static boolean tryFeed( Potion potion, int cell ){
		if ( !PokemonMode.active || potion == null || Dungeon.level == null ) return false;

		Char ch = Actor.findChar( cell );
		if ( !(ch instanceof TamedMob) || !ch.isAlive() ) return false;
		TamedMob pet = (TamedMob)ch;

		if ( !isFeedable( potion ) ) return false;

		potion.identify();
		String tag = apply( potion, pet );

		// 漂浮药水的碎裂会生成混乱毒雾，投喂给宠物时只保留增益，不铺雾。
		if ( potion instanceof PotionOfLevitation ){
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			if ( pet.sprite != null ) Splash.at( pet.sprite.center(), 0x00AAFF, 5 );
		} else {
			// 其余正向药水沿用原版碎裂表现；净化药水会顺便清掉宠物周围的毒雾。
			potion.shatter( cell );
		}

		if ( tag.length() > 0 ) pet.showPetTag( tag );
		GLog.p( pet.name() + " 获得了「" + potion.name() + "」的效果。" );
		return true;
	}

	// ==================== 物品窗口直接喂养（2026-11-11） ====================

	/**
	 * 当前喂养目标（与 HUD 顶部信息栏同一只）：出战宠物 > 待战/收回/球内恢复。
	 * @return {当前血量, 最大血量}；无可喂养目标返回 null。
	 */
	public static int[] feedTargetHp(){
		if ( !PokemonMode.active ) return null;
		TamedMob pet = PokemonMode.activePet();
		if ( pet != null && pet.isAlive() && pet.HT > 0 ){
			return new int[]{ pet.HP, pet.HT };
		}
		PokemonMode.PetData data = PokemonMode.activeData();
		if ( data != null && data.hpMax > 0 ){
			//与队伍面板/详情页同一口径：基础 HP + 玩家生命加成
			return new int[]{ data.effectiveHp(), data.effectiveHpMax() };
		}
		return null;
	}

	/** 物品窗口「喂养」按钮是否可用：宝可梦模式 + 当前宠物存在 + 未满血。 */
	public static boolean canFeed(){
		int[] hp = feedTargetHp();
		return hp != null && hp[0] < hp[1];
	}

	/**
	 * 露水喂养：按「每滴恢复目标 5% 最大生命」结算（与玩家喝水同口径）。
	 * 出战宠物直接加 HP；球内/待战宠物直接写回 PetData.hp。
	 * @return 实际恢复量（0 = 无效）。
	 */
	public static int feedDew( int drops ){
		if ( !PokemonMode.active || drops <= 0 ) return 0;
		int[] fhp = feedTargetHp();
		if ( fhp == null || fhp[0] >= fhp[1] ) return 0;

		int perDrop = Math.max( 1, Math.round( fhp[1] * 0.05f ) );
		int heal = drops * perDrop;

		TamedMob pet = PokemonMode.activePet();
		if ( pet != null && pet.isAlive() ){
			int before = pet.HP;
			pet.HP = Math.min( pet.HT, pet.HP + heal );
			int healed = pet.HP - before;
			if ( healed > 0 ) pet.showPetTag( "+" + healed );
			return healed;
		}

		PokemonMode.PetData data = PokemonMode.activeData();
		if ( data != null ){
			int before = data.hp;
			data.hp = Math.min( data.hpMax, data.hp + heal );
			return data.hp - before;
		}
		return 0;
	}

	/**
	 * 物品窗口喂养（治疗药水/小治疗药水）：消耗药水 1 瓶 + 1 回合，把治疗效果施加给当前宠物。
	 * 出战宠物走完整效果（渐回+解控，复用投掷喂药同一套 apply）；球内/待战宠物直接写回 PetData
	 * （球内没有 Char 实体，不能挂渐回 buff，按满额治疗量一次性结算）。
	 * @return true = 喂养成功（药水已消耗）。
	 */
	public static boolean feedFromItem( Potion potion, com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero ){
		if ( !canFeed() || potion == null
				|| !(potion instanceof PotionOfHealing || potion instanceof PotionOfSmallHealing) ) return false;
		potion.identify();

		String targetName;
		TamedMob pet = PokemonMode.activePet();
		PokemonMode.PetData data = null;
		if ( pet != null && pet.isAlive() ){
			targetName = pet.name();
			String tag = apply( potion, pet );
			if ( tag.length() > 0 ) pet.showPetTag( tag );
		} else {
			data = PokemonMode.activeData();
			if ( data == null ) return false;
			targetName = data.name;

			float potionMult = AffixStats.potionMultiplier();
			float witchMult = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs
					.witchPotionMult();
			int healAmt;
			if ( potion instanceof PotionOfHealing ){
				//与 PotionOfHealing.heal 同口径（0.8×HT+14，含词条/法系/传奇天赋倍率）
				healAmt = Math.round( (0.8f * data.hpMax + 14) * potionMult * witchMult );
				healAmt = Math.round( healAmt * com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.healingPotionMult( null ) );
			} else {
				//与 PotionOfSmallHealing / 投掷喂宠同口径（0.4×HT+7）
				healAmt = Math.round( (0.4f * data.hpMax + 7) * potionMult );
			}
			int before = data.hp;
			data.hp = Math.min( data.hpMax, data.hp + Math.max( 1, healAmt ) );
			GLog.p( "球内结算：+" + (data.hp - before) + "（共 " + healAmt + " 点治疗量）" );
		}

		//消耗药水与回合（与玩家喝药同口径：detach → spend(1) → busy → 音效/动画）
		potion.detach( hero.belongings.backpack );
		hero.spend( 1f );
		hero.busy();
		Sample.INSTANCE.play( Assets.Sounds.DRINK );
		if ( hero.sprite != null ) hero.sprite.operate( hero.pos );

		GLog.p( targetName + " 获得了「" + potion.name() + "」的效果。" );
		return true;
	}

	/** 是否属于「可以投喂给宠物」的正向药水。 */
	public static boolean isFeedable( Potion potion ){
		return potion instanceof PotionOfHealing
				|| potion instanceof PotionOfSmallHealing
				|| potion instanceof PotionOfHaste
				|| potion instanceof PotionOfInvisibility
				|| potion instanceof PotionOfLevitation
				|| potion instanceof PotionOfPurity
				|| potion instanceof PotionOfMindVision
				|| potion instanceof PotionOfExperience
				|| potion instanceof PotionOfShielding
				|| potion instanceof PotionOfEarthenArmor
				|| potion instanceof PotionOfStamina
				|| potion instanceof PotionOfMagicalSight
				|| potion instanceof ElixirOfAquaticRejuvenation
				|| potion instanceof ElixirOfArcaneArmor
				|| potion instanceof ElixirOfFeatherFall
				|| potion instanceof ElixirOfDragonsBlood
				|| potion instanceof ElixirOfIcyTouch
				|| potion instanceof ElixirOfToxicEssence;
	}

	/** 把药水效果套到宠物身上，返回飘字文本（空字符串=不显示）。 */
	private static String apply( Potion potion, TamedMob pet ){
		float potionMult = AffixStats.potionMultiplier();
		float witchMult = com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs
				.witchPotionMult();

		if ( potion instanceof PotionOfHealing ){
			PotionOfHealing.cure( pet );
			PotionOfHealing.heal( pet );
			return "治疗";

		} else if ( potion instanceof PotionOfSmallHealing ){
			int healAmt = (int)(0.4f * pet.HT + 7);
			healAmt = Math.round( healAmt * potionMult );
			Buff.affect( pet, Healing.class ).setHeal( healAmt, 0.25f, 0, false );
			return "治疗";

		} else if ( potion instanceof PotionOfHaste ){
			Buff.prolong( pet, Haste.class, Haste.DURATION * potionMult * witchMult );
			return "加速";

		} else if ( potion instanceof PotionOfInvisibility ){
			Buff.prolong( pet, Invisibility.class, Invisibility.DURATION * potionMult * witchMult );
			return "隐身";

		} else if ( potion instanceof PotionOfLevitation ){
			Buff.prolong( pet, Levitation.class, Levitation.DURATION * potionMult * witchMult );
			return "漂浮";

		} else if ( potion instanceof PotionOfPurity ){
			Buff.prolong( pet, BlobImmunity.class, BlobImmunity.DURATION * potionMult * witchMult );
			return "净化";

		} else if ( potion instanceof PotionOfMindVision ){
			float duration = MindVision.DURATION * potionMult * witchMult;
			Buff.prolong( pet, MindVision.class, duration );
			// 心灵视界是训练家的视野效果：宠物把视野共享给英雄，否则挂在宠物身上没有任何作用。
			if ( Dungeon.hero != null ) Buff.prolong( Dungeon.hero, MindVision.class, duration );
			Dungeon.observe();
			return "视界";

		} else if ( potion instanceof PotionOfMagicalSight ){
			float duration = MagicalSight.DURATION * potionMult * witchMult;
			Buff.prolong( pet, MagicalSight.class, duration );
			if ( Dungeon.hero != null ) Buff.prolong( Dungeon.hero, MagicalSight.class, duration );
			Dungeon.observe();
			return "法视";

		} else if ( potion instanceof PotionOfExperience ){
			int before = pet.level;
			pet.gainExp( pet.expToNext() );
			return pet.level > before ? "Lv." + pet.level : "经验";

		} else if ( potion instanceof PotionOfShielding ){
			Barrier barrier = Buff.affect( pet, Barrier.class );
			barrier.setShield( Math.round( 0.6f * pet.HT + 10 ) );
			return "护盾";

		} else if ( potion instanceof PotionOfEarthenArmor ){
			Barkskin.conditionallyAppend( pet, Math.round( (2 + pet.level / 3) * witchMult ), 50 );
			return "树肤";

		} else if ( potion instanceof PotionOfStamina ){
			Buff.prolong( pet, Stamina.class, Stamina.DURATION * witchMult );
			return "耐力";

		} else if ( potion instanceof ElixirOfAquaticRejuvenation ){
			Buff.affect( pet, ElixirOfAquaticRejuvenation.AquaHealing.class )
					.set( Math.round( pet.HT * 1.5f ) );
			return "回春";

		} else if ( potion instanceof ElixirOfArcaneArmor ){
			Buff.affect( pet, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor.class )
					.set( 5 + pet.level / 2, 80 );
			return "奥盾";

		} else if ( potion instanceof ElixirOfFeatherFall ){
			Buff.append( pet, ElixirOfFeatherFall.FeatherBuff.class,
					ElixirOfFeatherFall.FeatherBuff.DURATION );
			return "轻羽";

		} else if ( potion instanceof ElixirOfDragonsBlood ){
			Buff.affect( pet, FireImbue.class ).set( FireImbue.DURATION );
			return "火附";

		} else if ( potion instanceof ElixirOfIcyTouch ){
			Buff.prolong( pet, FrostImbue.class, FrostImbue.DURATION );
			return "冰附";

		} else if ( potion instanceof ElixirOfToxicEssence ){
			Buff.affect( pet, ToxicImbue.class ).set( ToxicImbue.DURATION );
			return "毒附";
		}

		return "";
	}
}

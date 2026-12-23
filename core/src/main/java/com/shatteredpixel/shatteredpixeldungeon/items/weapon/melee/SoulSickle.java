/*
 * 收割系镰刀基类（2026-11-03）：
 * - 记录灵魂数（[灵魂收割] 击杀非幽灵单位 +1）
 * - 武技沿用原版镰刀 Sickle 的「收割」
 * - 进阶/进化时复制等级、附魔、打磨、词条、诅咒与鉴定状态
 * - [收集者] 由 SickleWeaponFuncs 在伤害结算后调用
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

public abstract class SoulSickle extends MeleeWeapon {

	public int souls = 0;

	public abstract int soulCap();

	/** 收集者：无则返回 -1。 */
	public boolean hasCollector(){
		return collectorGoldMin() >= 0;
	}

	public int collectorGoldMin(){
		return -1;
	}

	public int collectorGoldMax(){
		return -1;
	}

	public void addSoul( int amount ){
		if (amount <= 0) return;
		souls = Math.min( soulCap(), souls + amount );
		onSoulsChanged();
		Item.updateQuickslot();
	}

	/** 灵魂数变化后的结算（进阶/进化判定）。 */
	protected void onSoulsChanged(){
		//默认无
	}

	//--------------------------------------------------------------
	// 武技：收割（同原版 Sickle）
	//--------------------------------------------------------------

	@Override
	public String targetingPrompt(){
		return Messages.get( this, "prompt" );
	}

	@Override
	protected void duelistAbility( Hero hero, Integer target ){
		int bleedAmt = augment.damageFactor( Math.round( 15f + 2.5f * buffedLvl() ) );
		Sickle.harvestAbility( hero, target, 0f, bleedAmt, this );
	}

	@Override
	public String abilityInfo(){
		int bleedAmt = levelKnown ? Math.round( 15f + 2.5f * buffedLvl() ) : 15;
		if (levelKnown){
			return Messages.get( this, "ability_desc", augment.damageFactor( bleedAmt ) );
		} else {
			return Messages.get( this, "typical_ability_desc", bleedAmt );
		}
	}

	@Override
	public String upgradeAbilityStat( int level ){
		//进化后没有武技：升级页不要显示武技成长行
		if (!hasDuelistAbility()) return null;
		return Integer.toString( augment.damageFactor( Math.round( 15f + 2.5f * level ) ) );
	}

	//--------------------------------------------------------------
	// 描述
	//--------------------------------------------------------------

	@Override
	public String statsInfo(){
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n\n" + Messages.get( this, "soul_status", souls, soulCap() );
		}
		return info;
	}

	//--------------------------------------------------------------
	// 进阶 / 进化：替换武器对象并保留全部养成状态
	//--------------------------------------------------------------

	protected void replaceWith( SoulSickle next, Hero hero ){
		boolean equipped = isEquipped( hero );
		copyStateTo( next );

		if (equipped){
			cursed = false;
			doUnequip( hero, false, false );
			next.doEquip( hero );
		} else {
			detach( hero.belongings.backpack );
			next.collect( hero.belongings.backpack );
		}
		Item.updateQuickslot();
	}

	private void copyStateTo( SoulSickle next ){
		next.level( level() );
		next.enchantment = enchantment;
		next.enchantHardened = enchantHardened;
		next.curseInfusionBonus = curseInfusionBonus;
		next.masteryPotionBonus = masteryPotionBonus;
		next.augment = augment;
		next.cursed = cursed;
		next.cursedKnown = cursedKnown;
		next.levelKnown = levelKnown;
		if (hasAffixes()){
			for (int[] a : affixes()){
				next.addAffix( a[0], a[1] );
			}
		}
	}

	//--------------------------------------------------------------
	// 存档
	//--------------------------------------------------------------

	private static final String SOULS = "souls";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( SOULS, souls );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		souls = bundle.getInt( SOULS );
	}

	/** 供子类判空用（避免重复 import Char）。 */
	protected static boolean alive( Char ch ){
		return ch != null && ch.isAlive();
	}
}

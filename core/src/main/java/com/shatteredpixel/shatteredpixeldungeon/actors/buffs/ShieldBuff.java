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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public abstract class ShieldBuff extends Buff {
	
	private int shielding;

	//higher priority shielding buffs are consumed first if multiple exist
	//currently we have the following:
	// 2: relatively weak and short term shields like blocking buff
	// 1: larger but still short-term shields from Cleric's ascended form
	// 0: everything else, mostly the various sources of generic barrier
	protected int shieldUsePriority = 0;
	protected boolean detachesAtZero = true;
	
	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)) {
			target.needsShieldUpdate = true;
			return true;
		} else {
			return false;
		}
	}
	
	@Override
	public void detach() {
		target.needsShieldUpdate = true;
		super.detach();
	}
	
	public int shielding(){
		return shielding;
	}
	
	public void setShield( int shield ) {
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(target);
		if (kit != null && shield > shielding()) {
			shield = shielding() + kit.amplifyRecovery(
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target, shield - shielding(), false);
		}
		//传奇天赋：统一护盾增幅（艾黎 +3 固定值；回归基本功 +35%）；仅英雄本人，按本次新增量计算避免重复增幅
		if (shield > shielding() && target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
			int inc = shield - shielding();
			inc = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.ampShield(
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target, inc);
			//词条挑战：治疗护盾增幅（仅英雄本人；按新增量乘算，所有护盾来源统一挂载，药水等不得再单独乘算）
			if (inc > 0){
				inc = Math.max(1, Math.round(inc * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
			}
			shield = shielding() + inc;
		//怪物词条：护盾获取倍率（盾牌增幅 × 治疗护盾增幅），怪物获得护盾时按倍率放大新增量
		} else if (shield > shielding() && target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
			float m = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.shieldAcquireMultiplier(target);
			if (m != 1f){
				shield = shielding() + Math.round((shield - shielding()) * m);
			}
		}
		//护盾削弱（回声蝙蝠声波）：期间新获得的护盾减半
		if (shield > this.shielding){
			shield = this.shielding + ShieldWeakness.apply( target, shield - this.shielding );
		}
		int oldShield = this.shielding;
		if (this.shielding <= shield) this.shielding = shield;
		if (target != null) target.needsShieldUpdate = true;
		int gained = this.shielding - oldShield;
        countChessShield(gained);
		if (gained > 0 && target != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.Actor cur =
					com.shatteredpixel.shatteredpixeldungeon.actors.Actor.currentActor();
			if (cur instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob && cur != target) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport(
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) cur, target, gained, false );
			}
			if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onRecoveryEvent(
						cur instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob ? (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) cur : null,
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target, gained );
			}
		}
	}

	/**
	 * 原始护盾写入：跳过传奇天赋/词条挑战的一切护盾增幅。
	 * 仅供亚特兰蒂斯之甲使用（其机制明确要求“不吃任何增幅”），
	 * 不改变其它护盾来源的既有 setShield/incShield 行为。
	 */
	protected void setShieldRaw( int shield ){
		countChessShield(Math.max(0,shield)-this.shielding);
        this.shielding = Math.max( 0, shield );
		if (target != null) target.needsShieldUpdate = true;
	}

	private void countChessShield(int gained){
        if(gained<=0 || !com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone() || !(target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)) return;
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob recipient=(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)target;
        if(!recipient.dueling || recipient.chessUnit==null) return;
        com.shatteredpixel.shatteredpixeldungeon.actors.Actor actor=com.shatteredpixel.shatteredpixeldungeon.actors.Actor.currentActor();
        com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob source=actor instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob ? (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob)actor : recipient;
        if(source.chessUnit==null || source.chessUnit.side!=recipient.chessUnit.side) source=recipient;
        com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(source,recipient,gained);
    }

    public void incShield(){
		incShield(1);
	}

	public void incShield( int amt ){
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(target);
		if (kit != null && amt > 0) {
			amt = kit.amplifyRecovery((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target, amt, false);
		}
		//传奇天赋：统一护盾增幅（艾黎 +3 固定值；回归基本功 +35%）；仅英雄本人
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
			amt = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.ampShield(
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) target, amt);
			//词条挑战：治疗护盾增幅（仅英雄本人；所有护盾来源统一挂载）
			if (amt > 0){
				amt = Math.max(1, Math.round(amt * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
			}
		//怪物词条：护盾获取倍率（盾牌增幅 × 治疗护盾增幅）
		} else if (amt > 0 && target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
			amt = Math.round(amt * com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.shieldAcquireMultiplier(target));
		}
		//护盾削弱（回声蝙蝠声波）：期间新获得的护盾减半
		amt = ShieldWeakness.apply( target, amt );
		//护盾脆弱（水晶先锋分子重构）：每层 -10% 新护盾
		amt = CrystalFragility.apply( target, amt );
		shielding += amt;
        countChessShield(amt);
		if (target != null) target.needsShieldUpdate = true;
		if (amt > 0 && target != null) {
			com.shatteredpixel.shatteredpixeldungeon.actors.Actor cur =
					com.shatteredpixel.shatteredpixeldungeon.actors.Actor.currentActor();
			if (cur instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob && cur != target) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport(
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) cur, target, amt, false );
			}
			if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onRecoveryEvent(
						cur instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob ? (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) cur : null,
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target, amt );
			}
		}
	}

	/**
	 * 原始护盾追加：跳过传奇天赋/词条挑战的一切护盾增幅（含治疗护盾增幅）。
	 * 仅供明确设计为「不吃任何增幅」的来源使用（亚特兰蒂斯之甲 setShieldRaw、染煞之血转化）。
	 */
	public void incShieldRaw( int amt ){
		if (amt <= 0) return;
		shielding += amt;
        countChessShield(amt);
		if (target != null) target.needsShieldUpdate = true;
	}

	//doesn't add shield, but postpones it detereorating
	public void delay( float value ){
		spend(value);
	}
	
	public void decShield(){
		decShield(1);
	}

	public void decShield( int amt ){
		shielding -= amt;
		if (target != null) target.needsShieldUpdate = true;
	}
	
	//returns the amount of damage leftover
	public int absorbDamage( int dmg ){
		if (shielding >= dmg){
			shielding -= dmg;
			dmg = 0;
		} else {
			dmg -= shielding;
			shielding = 0;
		}
		if (shielding <= 0 && detachesAtZero){
			detach();
		}
		if (target != null) target.needsShieldUpdate = true;
		return dmg;
	}

	public static int processDamage( Char target, int damage, Object src ){
		//hunger damage is not affected by shielding
		if (src instanceof Hunger){
			return damage;
		}

		//洪荒巨剑/穿透型伤害（2026-11-27）：无视盾牌和护盾，直接扣生命（MechaSkills 置位标记）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.pierceShieldDamageActive){
			return damage;
		}

		ArrayList<ShieldBuff> buffs = new ArrayList<>(target.buffs(ShieldBuff.class));
		if (!buffs.isEmpty()){
			//sort in descending order based on shield use priority
			Collections.sort(buffs, new Comparator<ShieldBuff>() {
				@Override
				public int compare(ShieldBuff a, ShieldBuff b) {
					return b.shieldUsePriority - a.shieldUsePriority;
				}
			});
			for (ShieldBuff buff : buffs){
				if (buff.shielding() <= 0) continue;
				damage = buff.absorbDamage(damage);
				if (buff.shielding() <= 0){
					if (target instanceof Hero && ((Hero) target).hasTalent(Talent.PROVOKED_ANGER)){
						Buff.affect(target, Talent.ProvokedAngerTracker.class, 5f);
					//宝可梦模式·受衅怒火：宠物护盾破碎，同样给英雄挂上怒火 Tracker
					} else if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob
							&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null
							&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.hasTalent(Talent.PROVOKED_ANGER)){
						Buff.affect(com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero,
								Talent.ProvokedAngerTracker.class, 5f);
					}
				}
				if (damage == 0) break;
			}
		}

		return damage;
	}

	/** 当前护盾总量（所有 ShieldBuff 子类之和）。 */
	public static int totalShielding( Char target ){
		int total = 0;
		for (ShieldBuff buff : target.buffs(ShieldBuff.class)){
			if (buff.shielding() > 0) total += buff.shielding();
		}
		return total;
	}

	/**
	 * 额外扣除护盾（羊角锤"对护盾额外伤害"用）：
	 * 只消耗护盾，绝不溢出到本体；消耗顺序与 processDamage 一致（优先级高的先扣）。
	 */
	public static void burnShield( Char target, int amount ){
		if (amount <= 0) return;

		ArrayList<ShieldBuff> buffs = new ArrayList<>(target.buffs(ShieldBuff.class));
		if (buffs.isEmpty()) return;
		Collections.sort(buffs, new Comparator<ShieldBuff>() {
			@Override
			public int compare(ShieldBuff a, ShieldBuff b) {
				return b.shieldUsePriority - a.shieldUsePriority;
			}
		});
		for (ShieldBuff buff : buffs){
			if (buff.shielding() <= 0) continue;
			amount = buff.absorbDamage(amount);
			if (amount <= 0) break;
		}
	}
	
	/**
	 * 目标是否"带盾"（花园剑系武器判定用：精钢砍刀对盾 +10%、锯刃血剑对盾 -35%）：
	 * 身上存在护盾值 &gt;0 的护盾类 Buff，或（英雄）手持盾类近战武器。
	 * 二者满足其一即为"带盾"，不叠加。
	 */
	public static boolean targetShielded( Char target ){
		if (target == null) return false;
		for (ShieldBuff b : target.buffs(ShieldBuff.class)){
			if (b.shielding() > 0) return true;
		}
		if (target instanceof Hero){
			com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w =
					((Hero) target).belongings.attackingWeapon();
			return w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantShield
					|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HexShield
					|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield
					|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield
					|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield;
		}
		return false;
	}

	private static final String SHIELDING = "shielding";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHIELDING, shielding);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		shielding = bundle.getInt( SHIELDING );
	}
	
}

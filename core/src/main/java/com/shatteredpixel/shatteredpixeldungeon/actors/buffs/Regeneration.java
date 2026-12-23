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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.SpiritForm;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ChaoticCenser;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrapConjurer;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Regeneration extends Buff {
	
	{
		//unlike other buffs, this one acts after the hero and takes priority against other effects
		//healing is much more useful if you get some of it off before taking damage
		actPriority = HERO_PRIO - 1;
	}

	private float partialRegen = 0f;

	//超恢复：每4回合才进行一次概率判定
	private int hyperregenCooldown = 0;

	private static final float REGENERATION_DELAY = 10; //1HP every 10 turns
	
	@Override
	public boolean act() {
		if (target.isAlive()) {

			//if other trinkets ever get buffs like this should probably make the buff attaching
			// behaviour more like wands/rings/artifacts
			if (ChaoticCenser.averageTurnsUntilGas() != -1){
				Buff.affect(Dungeon.hero, ChaoticCenser.CenserGasTracker.class);
			}

			//陷阱饰品：随身携带时挂载计数 Buff（按饰品等级 300/260/220/180 回合，于新发现敌人脚下生成陷阱）
			if (TrapConjurer.installed()){
				Buff.affect(Dungeon.hero, TrapConjurer.TrapConjurerTracker.class);
			}

			//罡气护符：随身携带时挂载气体护盾 Buff（不在冷却中即自动生成护盾）
			if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman.installed()){
				Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GangQiTalisman.GasShieldTracker.class);
			}

			//超级饰品：自动喂食机 / 变化饰品 / 无用战斗绷带充能
			if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()){
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperAutoFeeder.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperAutoFeeder.FeederTracker.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperChangeTrinket.hasChangingTrinket(Dungeon.hero)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperChangeTrinket.ChangeTracker.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBandage.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.BandageRecharge.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.BloodShieldTracker.class);
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.BloodShieldTrinket.CooldownTracker.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CthulhuEyeTrinket.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CthulhuEyeTrinket.CthulhuEyeTracker.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBoombox.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBoombox.CooldownTracker.class);
				}
				if (com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperEyeOfNewt.class)){
					Buff.affect(Dungeon.hero, com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperEyeOfNewt.SenseTracker.class);
				}
			}

			//健康资本：满血时也继续走自然回血流程，把「溢出」转化为临时最大生命值
			boolean healthCapital = Dungeon.hasLegendTalent(LegendTalent.HEALTH_CAPITAL);
			if (regenOn() && (target.HP < regencap() || healthCapital) && !((Hero)target).isStarving()
				&& !DyingCounterShield.healingBlocked(target)
				&& !DarkOppression.inRealm()
				//传奇天赋：狂徒之心（持有该天赋时屏蔽原版自然恢复，改为按档位缓慢回复）
				&& !Dungeon.hasLegendTalent(LegendTalent.BERSERKER_HEART)) {
				Hero hero = (Hero) target;
				boolean chaliceCursed = false;
				int chaliceLevel = -1;
				if (target.buff(MagicImmune.class) == null) {
					if (Dungeon.hero.buff(ChaliceOfBlood.chaliceRegen.class) != null) {
						chaliceCursed = Dungeon.hero.buff(ChaliceOfBlood.chaliceRegen.class).isCursed();
						chaliceLevel = Dungeon.hero.buff(ChaliceOfBlood.chaliceRegen.class).itemLevel();
					} else if (Dungeon.hero.buff(SpiritForm.SpiritFormBuff.class) != null
							&& Dungeon.hero.buff(SpiritForm.SpiritFormBuff.class).artifact() instanceof ChaliceOfBlood) {
						chaliceLevel = SpiritForm.artifactLevel();
					}
				}

				float delay = REGENERATION_DELAY;
				if (chaliceLevel != -1 && target.buff(MagicImmune.class) == null) {
					if (chaliceCursed) {
						delay *= 1.5f;
					} else {
						//15% boost at +0, scaling to a 500% boost at +10
						delay -= 1.33f + chaliceLevel*0.667f;
						delay /= RingOfEnergy.artifactChargeMultiplier(target);
					}
				}

				//salt cube is turned off while regen is disabled.
				if (target.buff(LockedFloor.class) == null) {
					delay /= SaltCube.healthRegenMultiplier();
				}

				//词条挑战：自然生命恢复效率（仅神器可刷）
				delay /= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.naturalRegenMultiplier();

				//试炼之地·虾哥祝福（2026-10-31）：自然恢复速度 +25%（仅祝福生效时；其它模式恒不进入）
				if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TrialBlessing.effective(target)){
					delay /= 1.25f;
				}

				//受伤诅咒（沉重石板）：自然恢复效率 -25%
				if (target.buff(Wounded.class) != null) {
					delay *= 1.25f;
				}

				// 健康体魄：大力士自然恢复速度+50%/+100%（蜕变秘卷：其他职业获得该天赋后同样放行）
				if (hero.isClassOrMeta( HeroClass.STRONGMAN )
						&& hero.hasTalent(Talent.SM_VITALITY)){
					delay /= 1f + 0.5f*hero.pointsInTalent(Talent.SM_VITALITY);
				}

				//变怪物挑战·史莱姆·复生：血量低于50%时自然生命恢复提升50%/100%（未变形零影响）
				delay /= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.slimeReviveRegenMultiplier( hero );

				//变怪物挑战·硬甲尖刺僵尸·超强再生：自然恢复效率 +50%/+100%（未变形/未点零影响）
				delay /= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.spikeRegenMultiplier( hero );

				//变怪物挑战·黑暗骑士兽人·形态被动：自然回血效率 +50%（形态固有；未变形/非该形态零影响）
				if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( hero )
						== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.DARK_KNIGHT_ORC){
					delay /= 1.5f;
				}

				partialRegen += 1f / delay;

				if (partialRegen >= 1) {
					target.HP += (int)partialRegen;
					partialRegen -= (int)partialRegen;
					if (target.HP >= regencap()) {
						int overflow = target.HP - regencap();
						target.HP = regencap();
						((Hero) target).resting = false;
						//健康资本：自然回血溢出 → 临时最大生命值
						if (overflow > 0 && healthCapital) {
							com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
									.onNaturalRegenOverflow( (Hero) target, overflow );
						}
					}
				}

				// 超恢复：未饥饿时每4回合15%/30%概率恢复1%最大生命
				if (hero.subClass == HeroSubClass.ONE_PUNCH
						&& hero.hasTalent(Talent.SM_HYPERREGEN)
						&& target.HP < regencap()){
					if (hyperregenCooldown > 0){
						hyperregenCooldown--;
					} else {
						hyperregenCooldown = 4;
						if (Random.Int(100) < 15*hero.pointsInTalent(Talent.SM_HYPERREGEN)){
							int heal = Math.max(1, Math.round(target.HT*0.01f));
							target.HP = Math.min(regencap(), target.HP + heal);
							if (hero.sprite != null){
								hero.sprite.showStatus(CharSprite.POSITIVE, Integer.toString(heal));
							}
						}
					}
				}

			}

			spend( TICK );
			
		} else {
			
			diactivate();
			
		}
		
		return true;
	}
	
	public int regencap(){
		return target.HT;
	}

	public static boolean regenOn(){
		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !lock.regenOn()){
			return false;
		}
		return true;
	}

	public static final String PARTIAL_REGEN = "partial_regen";
	public static final String HYPERREGEN_COOLDOWN = "hyperregen_cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PARTIAL_REGEN, partialRegen);
		bundle.put(HYPERREGEN_COOLDOWN, hyperregenCooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		partialRegen = bundle.getFloat(PARTIAL_REGEN);
		hyperregenCooldown = bundle.getInt(HYPERREGEN_COOLDOWN);
	}
}

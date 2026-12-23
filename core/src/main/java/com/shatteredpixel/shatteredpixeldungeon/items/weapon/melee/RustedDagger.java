/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 锈蚀小刀：狂热信徒初始武器（1阶近战）。
 * - 基础伤害 2~7，力量需求 10
 * - 具有百分比能量（0~100%），每10回合恢复 4%+等级%（背包中持有同样恢复）
 * - 主动技【血色领域】：背包/身上任意位置均可开启/关闭，且开关不消耗回合；
 *   开启后自身周围1格方形领域，每回合消耗10点能量对所有敌人造成 1~3+领域伤害 点物理伤害；
 *   无能量时可消耗生命代替，每回合扣除 5% 最大生命（至少3），血量不足自动终止；
 *   领域内敌人流血状态保底至少1回合（不因回合自然消失）
 * - 升级成长：每级攻击 +1~2（min+1/max+2）；前3级领域伤害 +0~1、之后 +1~2
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodDomainBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class RustedDagger extends MeleeWeapon {

	{
		image = ItemSpriteSheet.RUSTED_DAGGER;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;

		tier = 1;

		bones = false;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//能量系统：0~100，百分比显示
	public float charge = 0;
	public static final float CHARGE_CAP = 100;

	//血色领域伤害永久累积加成（每次升级累加；前3级+0~1、之后+1~2）
	public int domainDamageBonus = 0;

	//血色领域开启
	public static final String AC_BLOOD_DOMAIN = "BLOOD_DOMAIN";
	//嗜血狂暴（嗜血疯狂者子职业专属，替代血色领域）
	public static final String AC_BLOODTHIRST = "BLOODTHIRST";

	//能量恢复间隔（回合）
	public static final int CHARGE_TICK = 10;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//锈蚀小刀背包/快捷栏中即可使用主动技，无需装备
		//嗜血疯狂者点出吸血鬼之殇后：主动技替换为嗜血狂暴（狂暴中无法主动停止，不显示动作）
		if (ZealotTalentFuncs.isBloodMadman( hero ) && hero.hasTalent( Talent.Z_BLOODTHIRST )){
			if (hero.buff( ZealotTalentFuncs.BerserkBuff.class ) == null){
				actions.add( AC_BLOODTHIRST );
			}
		} else {
			actions.add( AC_BLOOD_DOMAIN );
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接触发主动技（背包/身上任意位置均可使用，无需装备）
		if (Dungeon.hero != null && ZealotTalentFuncs.isBloodMadman( Dungeon.hero )
				&& Dungeon.hero.hasTalent( Talent.Z_BLOODTHIRST )
				&& Dungeon.hero.buff( ZealotTalentFuncs.BerserkBuff.class ) == null){
			return AC_BLOODTHIRST;
		}
		return AC_BLOOD_DOMAIN;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals( AC_BLOODTHIRST )) {
			if (charge <= 0f){
				GLog.w( Messages.get( this, "no_energy" ) );
				updateQuickslot();
				return;
			}
			//狂暴期间血色领域自动关闭
			BloodDomainBuff domain = hero.buff(BloodDomainBuff.class);
			if (domain != null) {
				domain.detach();
			}
			ZealotTalentFuncs.BerserkBuff.activate( hero, 0 );
			//确保能量恢复追踪器在背包中使用时也生效
			Buff.affect( hero, RustedDaggerTracker.class );
			updateQuickslot();
			hero.spendAndNext( 1f );

		} else if (action.equals(AC_BLOOD_DOMAIN)) {
			//切换血色领域（开启/关闭均不消耗回合）
			BloodDomainBuff domain = hero.buff(BloodDomainBuff.class);
			if (domain != null) {
				domain.detach();
				GLog.i(Messages.get(this, "domain_off"));
			} else {
				Buff.affect(hero, BloodDomainBuff.class);
				//确保能量恢复追踪器在背包中使用时也生效
				Buff.affect( hero, RustedDaggerTracker.class );
				GLog.p(Messages.get(this, "domain_on"));
			}
			updateQuickslot();
		}
	}

	//切换武器栏时保持能量恢复计时：装备/持有即恢复
	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (ch instanceof Hero) {
			Buff.affect(ch, RustedDaggerTracker.class);
		}
	}

	//能量百分比显示（参考神器的 status() 模式）
	@Override
	public String status() {
		if (!isIdentified() || cursed) {
			return null;
		}
		return Messages.format("%.0f%%", charge);
	}

	public void gainCharge(float amount) {
		charge = Math.min(CHARGE_CAP, charge + amount);
		updateQuickslot();
	}

	public static final String CHARGE = "charge";
	public static final String DOMAIN_BONUS = "domain_damage_bonus";

	//升级成长：领域伤害加成永久累积（前3级+0~1、之后每级+1~2，按升级前等级判定）
	@Override
	public Item upgrade() {
		int oldLvl = level();
		super.upgrade();
		if (oldLvl < 3) {
			domainDamageBonus += Random.IntRange(0, 1);
		} else {
			domainDamageBonus += Random.IntRange(1, 2);
		}
		return this;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGE, charge);
		bundle.put(DOMAIN_BONUS, domainDamageBonus);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charge = bundle.getFloat(CHARGE);
		domainDamageBonus = bundle.getInt(DOMAIN_BONUS);
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		return 2 + lvl; //每级 +1 下限
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		return 7 + 2 * lvl; //每级 +2 上限
	}

	//升级页面显示：血色领域伤害加成变化（累积区间：前3级+0~1、之后每级+1~2）
	@Override
	public String upgradeAbilityStat(int level) {
		level = Math.max(0, level);
		int bonusMin = Math.max(0, level - 3);            //累积下限
		int bonusMax = Math.min(level, 3) + 2 * bonusMin; //累积上限
		return (1 + bonusMin) + "-" + (3 + bonusMax);
	}

	@Override
	public int STRReq(int lvl) {
		return 10;
	}

	@Override
	public String info() {
		String info = super.info();
		//嗜血疯狂者点出吸血鬼之殇后：主动技说明替换为嗜血狂暴
		if (Dungeon.hero != null && ZealotTalentFuncs.isBloodMadman( Dungeon.hero )
				&& Dungeon.hero.hasTalent( Talent.Z_BLOODTHIRST )){
			info += "\n\n" + Messages.get(this, "berserk_desc");
		} else {
			info += "\n\n" + Messages.get(this, "domain_desc");
		}
		return info;
	}

	//血色领域追踪：每10回合恢复能量
	public static class RustedDaggerTracker extends Buff {

		private int tickCounter = 0;

		@Override
		public boolean act() {
			tickCounter++;
			if (tickCounter >= CHARGE_TICK) {
				tickCounter = 0;
				if (target instanceof Hero) {
					//背包/身上任意位置的锈蚀小刀均可恢复能量（无需装备）
					RustedDagger dagger = ((Hero) target).belongings.getItem( RustedDagger.class );
					if (dagger != null) {
						dagger.gainCharge(4f + dagger.level());
					}
				}
			}
			spend(Actor.TICK);
			return true;
		}

		private static final String TICK = "tick";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TICK, tickCounter);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			tickCounter = bundle.getInt(TICK);
		}
	}
}
/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战·吸血蝙蝠「蝙蝠支援」召唤物（2026-11-16）。
 *
 * 口径（用户确认）：
 *  - 在英雄相邻8格召唤2只；持续20/30回合，冷却120（持续结束后开始）；
 *  - 继承英雄召唤时最大生命的50%；攻击区间 = 英雄当前攻击区间 ×35%（+2 ×50%）；
 *  - 继承基础被动：永久飞行 + 近战15%吸血；
 *  - 跟随英雄（DirectableAlly），不掉落、无经验，到期消散。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public class MobAllyVampireBat extends DirectableAlly {

	private int atkMin = 1;
	private int atkMax = 3;

	{
		spriteClass = BatSprite.class;

		HP = HT = 10;
		defenseSkill = 15;
		baseSpeed = 2f;
		flying = true;

		EXP = 0;
		maxLvl = 0;
	}

	/** 召唤时按英雄属性初始化：50%最大生命、35%/50%攻击区间。 */
	public void applyScaling( Hero hero, int lv ){
		if (hero == null){
			return;
		}
		HP = HT = Math.max( 1, Math.round( hero.HT * 0.5f ) );
		float pct = (lv >= 2) ? 0.5f : 0.35f;
		int[] range;
		try {
			range = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.range(
					hero.belongings == null ? null : hero.belongings.attackingWeapon(),
					hero,
					com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.scopeOf(
							hero.belongings == null ? null : hero.belongings.attackingWeapon(),
							com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce
									.fightingUnarmed( hero ) ) );
		} catch (RuntimeException e){
			range = new int[]{ 1, 3 };
		}
		if (range == null || range.length < 2){
			range = new int[]{ 1, 3 };
		}
		atkMin = Math.max( 1, Math.round( range[0] * pct ) );
		atkMax = Math.max( atkMin, Math.round( range[1] * pct ) );
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange( atkMin, atkMax );
	}

	@Override
	public int attackSkill( Char target ){
		return 20;
	}

	@Override
	public int drRoll(){
		return 0;
	}

	/** 继承被动：近战15%吸血。 */
	@Override
	public int attackProc( Char enemy, int damage ){
		damage = super.attackProc( enemy, damage );
		if (damage > 0 && HP < HT){
			int heal = Math.max( 1, Math.round( damage * 0.15f ) );
			heal = Math.min( heal, HT - HP );
			if (heal > 0){
				HP += heal;
				if (sprite != null){
					sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}
		return damage;
	}

	@Override
	public String name(){
		return "吸血蝙蝠";
	}

	@Override
	public String description(){
		return "变怪物挑战「蝙蝠支援」召唤的吸血蝙蝠。\n\n"
				+ "继承你召唤时的50%最大生命、部分攻击力，以及飞行与近战15%吸血；"
				+ "它会跟随你战斗，持续时间结束后消散。";
	}

	/** 持续时间到：消散（无尸体、无掉落）。 */
	public void expire(){
		die( null );
	}

	@Override
	public void rollToDropLoot(){
		// 召唤物不掉落
	}

	private static final String ATK_MIN = "vampireBatAtkMin";
	private static final String ATK_MAX = "vampireBatAtkMax";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( ATK_MIN, atkMin );
		bundle.put( ATK_MAX, atkMax );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
		super.restoreFromBundle( bundle );
		if (bundle.contains( ATK_MIN )){
			atkMin = bundle.getInt( ATK_MIN );
		}
		if (bundle.contains( ATK_MAX )){
			atkMax = bundle.getInt( ATK_MAX );
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋·鼠符咒：矮人雕像复活的矮人武僧随从（DirectableAlly 跨层友军，吃召唤物增幅/召唤物戒指）。
 *
 * 数值（玩家设定 2026-10-10）：双倍基础血量（140），其余数值与技能与原版武僧（Monk）一致：
 *   攻击 12~25 / 命中 30 / 闪避 30 / 防御 0~2 / 攻速×0.5 / 专注（Focus 弹反）。
 * 持有召唤物戒指时：血量低于 50% 后每次攻击命中恢复 3% 已损生命值（最少 1），且获得 20% 精准加成。
 * 始终驱散自身 2 格黑雾（LegendTalentFuncs.revealFogAround2）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MonkSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class DwarfMonkAlly extends DirectableAlly {

	{
		spriteClass = MonkSprite.class;

		HP = HT = 140;      //双倍基础血量（原版武僧 70）
		defenseSkill = 30;
		EXP = 0;
		maxLvl = 0;
	}

	//======================== 数值（对敌 = 原版武僧） ========================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 12, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		int base = 30;
		//召唤物戒指：血量低于 50% 时获得 20% 精准加成
		if (SummonRing.isWorn() && HP < HT * 0.5f) {
			base = Math.round( base * 1.2f );
		}
		return base;
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() * 0.5f;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	//======================== 专注/弹反（与原版武僧同口径） ========================

	protected float focusCooldown = 0;

	@Override
	protected boolean act() {
		boolean result = super.act();
		if (result && isAlive()) {
			LegendTalentFuncs.revealFogAround2( this );
			if (buff( Monk.Focus.class ) == null && state == HUNTING && focusCooldown <= 0) {
				Buff.affect( this, Monk.Focus.class );
			}
		}
		return result;
	}

	@Override
	protected void spend( float time ) {
		focusCooldown -= time;
		super.spend( time );
	}

	@Override
	public void move( int step, boolean travelling) {
		if (travelling) focusCooldown -= 0.67f;
		super.move( step, travelling);
	}

	@Override
	public int defenseSkill( Char enemy ) {
		if (buff( Monk.Focus.class ) != null && paralysed == 0 && state != SLEEPING){
			return INFINITE_EVASION;
		}
		return super.defenseSkill( enemy );
	}

	@Override
	public String defenseVerb() {
		Monk.Focus f = buff( Monk.Focus.class );
		if (f == null) {
			return super.defenseVerb();
		} else {
			f.detach();
			if (sprite != null && sprite.visible) {
				Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.HIT_PARRY, 1, Random.Float( 0.96f, 1.05f ) );
			}
			focusCooldown = Random.NormalFloat( 6, 7 );
			return Messages.get( Monk.class, "parried" );
		}
	}

	//======================== 召唤物戒指：命中吸血 ========================

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		//召唤物戒指：血量低于 50% 时每次攻击命中恢复 3% 已损生命值（最少 1）
		if (damage > 0 && isAlive() && SummonRing.isWorn() && HP < HT * 0.5f) {
			int heal = Math.max( 1, Math.round( (HT - HP) * 0.03f ) );
			HP = Math.min( HT, HP + heal );
			if (sprite != null) {
				sprite.emitter().start( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.HEALING ), 0.4f, 1 );
			}
		}
		return damage;
	}

	//======================== 玩家伤害免疫（工程友军规则） ========================

	@Override
	public void damage( int dmg, Object src ) {
		//玩家造成的伤害对友军无效（英雄本体 / 武器附魔 / 牧师法术），沿用工程友军规则
		if (src == Dungeon.hero
				|| src instanceof Weapon.Enchantment
				|| src instanceof ClericSpell) {
			return;
		}
		super.damage( dmg, src );
		if (!isAlive()) {
			GLog.w("矮人武僧倒下了。");
		}
	}

	//======================== 死亡石化（新设定 2026-11-27） ========================

	@Override
	public void die( Object src ) {
		super.die( src );
		//鼠符咒/重生十字章复活的矮人武僧死亡后原地石化回矮人雕像（可再用鼠符咒/重生十字章复活）
		if (com.shatteredpixel.shatteredpixeldungeon.items.talisman.RatTalisman.restoreDwarfStatue( pos )) {
			GLog.w( "矮人武僧重新化为矮人雕像。" );
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 护盾（全甲暴徒/全甲持盾暴徒被动）：受击触发，护盾值 = 受到的实际伤害值。
 * - 持续2回合（护盾同时吸收后续伤害，原版护盾机制）
 * - 护盾不叠加：已有护盾时再次受击不刷新/不加值
 * - 全甲暴徒：2回合期满整体消失；全甲持盾暴徒：期满后每回合衰减1点
 * - 诅咒无视护盾（诅咒致死走 die() 直接处决，天然绕过护盾）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ArmorShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	//满值持续回合（初始2），到期后 decayAfter=true 进入每回合衰减 decayStep 点，否则整体消失
	private float left = 2f;
	private boolean decayAfter = false;
	/** 到期后每回合衰减量（默认 1；紧急救援呼救器为 2） */
	protected int decayStep = 1;

	//设置护盾值并重置满值持续回合（decayAfter=true 时期满后改为每回合衰减1点）
	public void setBlock( int value, boolean decayAfter ){
		setBlock( value, decayAfter, 2f );
	}

	//同上，支持自定义满值持续回合（巨剑守卫：15点护盾持续6回合）
	public void setBlock( int value, boolean decayAfter, float turns ){
		setBlock( value, decayAfter, turns, 1 );
	}

	//同上，支持自定义到期后每回合衰减量（紧急救援呼救器：200点护盾4回合后每回合衰减2点）
	public void setBlock( int value, boolean decayAfter, float turns, int decayStep ){
		setShield( value );
		left = turns;
		this.decayAfter = decayAfter;
		this.decayStep = Math.max( 1, decayStep );
	}

	/**
	 * 叠加护盾并刷新满值持续回合（元素精灵「魔法屏障」：可叠加，每次触发刷新5回合）。
	 * 与 setBlock 不同：护盾值在原值上累加，而不是取较大值。
	 */
	public void addBlock( int value, boolean decayAfter, float turns, int decayStep ){
		incShield( value );
		left = Math.max( left, turns );
		this.decayAfter = decayAfter;
		this.decayStep = Math.max( 1, decayStep );
	}

	@Override
	public boolean act() {
		if (left > 0f){
			left -= TICK;
			if (left <= 0f){
				if (decayAfter){
					left = 0f; //进入衰减期：每回合衰减1点
					spend( TICK );
					return true;
				} else {
					detach(); //全甲暴徒：2回合期满整体消失
					return true;
				}
			}
			spend( TICK );
			return true;
		}

		//衰减期：每回合衰减 decayStep 点
		decShield( decayStep );
		if (shielding() <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.5f, 0.72f, 1f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ){
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( Barrier.class ) == null){
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public String desc(){
		//玩家（英雄）身上的护盾使用玩家版文案，避免引用怪物专属说明（攻击力加成/全甲持盾暴徒衰减）
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
			return Messages.get( this, "desc_hero", shielding() );
		}
		return Messages.get( this, "desc", shielding() );
	}

	private static final String LEFT = "left";
	private static final String DECAY_AFTER = "decay_after";
	private static final String DECAY_STEP = "decay_step";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( DECAY_AFTER, decayAfter );
		bundle.put( DECAY_STEP, decayStep );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
		decayAfter = bundle.getBoolean( DECAY_AFTER );
		decayStep = bundle.contains( DECAY_STEP ) ? bundle.getInt( DECAY_STEP ) : 1;
	}
}
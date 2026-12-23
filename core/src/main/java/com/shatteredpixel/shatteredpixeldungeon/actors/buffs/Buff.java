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

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class Buff extends Actor {
	
	public Char target;

	//whether this buff was already extended by the mnemonic prayer spell
	public boolean mnemonicExtended = false;

	{
		actPriority = BUFF_PRIO; //low priority, towards the end of a turn
	}

	//determines how the buff is announced when it is shown.
	public enum buffType {POSITIVE, NEGATIVE, NEUTRAL}
	public buffType type = buffType.NEUTRAL;
	
	//whether or not the buff announces its name
	public boolean announced = false;

	//whether a buff should persist through revive effects or similar (e.g. transmogrify)
	public boolean revivePersists = false;
	
	protected HashSet<Class> resistances = new HashSet<>();
	
	public HashSet<Class> resistances() {
		return new HashSet<>(resistances);
	}
	
	protected HashSet<Class> immunities = new HashSet<>();
	
	public HashSet<Class> immunities() {
		return new HashSet<>(immunities);
	}
	
	protected final float chessDuration(Char recipient, float duration) {
		return type == buffType.NEGATIVE
				? com.shatteredpixel.shatteredpixeldungeon.ChessNewGear.duration(recipient, duration) : duration;
	}

	public boolean attachTo( Char target ) {

		if (target.isImmune( getClass() ) || com.shatteredpixel.shatteredpixeldungeon.ChessNewGear.rejects(target, this)) {
			return false;
		}

		//宝可梦模式宠物特性免疫：免毒 / 不眠 / 迟钝（魅惑/嘲讽/恐惧）/ 闪火（灼烧）
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) target).blocksBuff( getClass() )){
			return false;
		}

		//宝可梦模式野怪特性免疫：与宠物同口径
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& !(target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.WildMonsterTraits
						.blocksBuff( (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target, getClass() )){
			return false;
		}

		//BOSS词条·水银：战斗开始前 20 回合内免疫大部分负面效果（死亡笔记/灵魂束缚不可免除；直接 attachTo 的调用方同样被拦截）
		if (type == buffType.NEGATIVE
				&& com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.immuneNegative(target, getClass())) {
			return false;
		}

		//词条挑战·防具「负面效果免疫」(70)：英雄受到原版负面 BUFF 时按值% 概率免疫
		//（与上面水银同口径：直接 attachTo 的调用方同样被拦截；返回 false = 本次未附着）
		if (type == buffType.NEGATIVE
				&& target == com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs.tryImmuneNegative( target )) {
			return false;
		}

		//骑士天赋·无畏：负面状态概率免疫（按已损失生命提升概率）
		if (type == buffType.NEGATIVE
				&& com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.tryImmuneNegative(target)) {
			return false;
		}
		
		this.target = target;

		if (target.add( this )){
			if (target.sprite != null) fx( true );
			return true;
		} else {
			this.target = null;
			return false;
		}
	}
	
	public void detach() {
		if (target.remove( this ) && target.sprite != null) fx( false );
	}
	
	@Override
	public boolean act() {
		diactivate();
		return true;
	}
	
	public int icon() {
		return BuffIndicator.NONE;
	}

	//some buffs may want to tint the base texture color of their icon
	public void tintIcon( Image icon ){
		//do nothing by default
	}

	//percent (0-1) to fade out out the buff icon, usually if buff is expiring
	public float iconFadePercent(){
		return 0;
	}

	//text to display on large buff icons in the desktop UI
	public String iconTextDisplay(){
		return "";
	}

	//visual effect usually attached to the sprite of the character the buff is attacked to
	public void fx(boolean on) {
		//do nothing by default
	}

	public String heroMessage(){
		String msg = Messages.get(this, "heromsg");
		if (msg.isEmpty()) {
			return null;
		} else {
			return msg;
		}
	}

	public String name() {
		return Messages.get(this, "name");
	}

	public String desc(){
		return Messages.get(this, "desc");
	}

	//to handle the common case of showing how many turns are remaining in a buff description.
	protected String dispTurns(float input){
		return Messages.decimalFormat("#.##", input);
	}

	//buffs act after the hero, so it is often useful to use cooldown+1 when display buff time remaining
	public float visualcooldown(){
		return cooldown()+1f;
	}

	private static final String MNEMONIC_EXTENDED    = "mnemonic_extended";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (mnemonicExtended) bundle.put(MNEMONIC_EXTENDED, mnemonicExtended);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(MNEMONIC_EXTENDED)) {
			mnemonicExtended = bundle.getBoolean(MNEMONIC_EXTENDED);
		}
	}

	//creates a fresh instance of the buff and attaches that, this allows duplication.
	public static<T extends Buff> T append( Char target, Class<T> buffClass ) {
		T buff = Reflection.newInstance(buffClass);
		//怪物词条·负面状态免疫：负面状态按概率免疫（不附加，但返回实例以避免调用方空指针）
		//BOSS词条·水银：战斗开始前 20 回合内免疫大部分负面效果（死亡笔记/灵魂束缚不可免除；同一防崩溃范式）
		if (buff.type == buffType.NEGATIVE
				&& (com.shatteredpixel.shatteredpixeldungeon.ChessNewGear.rejects(target, buff)
				|| com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.tryResistDebuff(target)
					|| com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.immuneNegative(target, buffClass))) {
			//只设 target 字段、不加入 buff 列表：调用方拿到返回实例后访问 target 不再 NPE
			//（BUG：Buff.affect 返回该实例，调用方再调 setLeft 等访问 target 字段会崩）
			buff.target = target;
			return buff;
		}
		if (buff.attachTo( target )) com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.onControl(target,buff);
		return buff;
	}

	public static<T extends FlavourBuff> T append( Char target, Class<T> buffClass, float duration ) {
		T buff = append( target, buffClass );
		buff.spend( buff.chessDuration(target, duration * target.resist(buffClass)) );
		return buff;
	}

	//same as append, but prevents duplication.
	public static<T extends Buff> T affect( Char target, Class<T> buffClass ) {
		T buff = target.buff( buffClass );
		if (buff != null) {
			return buff;
		} else {
			return append( target, buffClass );
		}
	}
	
	public static<T extends FlavourBuff> T affect( Char target, Class<T> buffClass, float duration ) {
		T buff = affect( target, buffClass );
		buff.spend( buff.chessDuration(target, duration * target.resist(buffClass)) );
		return buff;
	}

	//postpones an already active buff, or creates & attaches a new buff and delays that.
	public static<T extends FlavourBuff> T prolong( Char target, Class<T> buffClass, float duration ) {
		T existing=target.buff(buffClass);
		float before=existing==null?0f:existing.cooldown();
		T buff = affect( target, buffClass );
		buff.postpone( buff.chessDuration(target, duration * target.resist(buffClass)) );
		if (existing==buff && buff.cooldown()>before) com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.onControl(target,buff);
		return buff;
	}

	public static<T extends CounterBuff> T count( Char target, Class<T> buffclass, float count ) {
		T buff = affect( target, buffclass );
		buff.countUp( count );
		return buff;
	}
	
	public static void detach( Char target, Class<? extends Buff> cl ) {
		for ( Buff b : target.buffs( cl )){
			b.detach();
		}
	}

	//Buffs which declare their total incoming damage over time (even an average)
	// This is used in health bar visuals to show total incoming damage
	public interface DOTbuff {
		int totalIncomingDMG();
	}
}

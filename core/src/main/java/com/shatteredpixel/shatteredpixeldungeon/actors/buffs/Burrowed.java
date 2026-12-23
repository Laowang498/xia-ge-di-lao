/*
 * 钻入地下（2026-11-23，家园第四期钻地卷轴）。
 *
 * 效果口径（用户确认）：
 *  - 期间完全免疫任何伤害（复用 Invulnerability，经 Char.isInvulnerable 在 Char.damage 全额免伤）；
 *  - 不可选取（MobFormSkillFuncs.MobUntargetable，经 Char.isUntargetable 生效）；
 *  - 不可见（Invisibility + 隐藏英雄精灵）；
 *  - 不能移动 / 攻击 / 使用物品（每回合维持 paralysed，见 Hero.act 的麻痹分支）；
 *  - 至多 10 回合，BOSS 战 5 回合；到期解除并恢复精灵显示。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.watabou.utils.Bundle;

public class Burrowed extends Buff {

	/** 普通层持续回合 */
	public static final int DURATION = 10;
	/** BOSS 层持续回合 */
	public static final int BOSS_DURATION = 5;

	private int turns = DURATION;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	/** 钻地入口：turns 为剩余回合数，配套效果按同一时长附加。 */
	public static Burrowed burrow( Char target, int turns ){
		Burrowed b = Buff.affect( target, Burrowed.class );
		b.turns = Math.max( 1, turns );
		Buff.affect( target, Invulnerability.class, b.turns + 1 );
		Buff.affect( target, Invisibility.class );
		Buff.affect( target, MobFormSkillFuncs.MobUntargetable.class );
		b.applyVisuals();
		return b;
	}

	@Override
	public boolean attachTo( Char target ){
		if (!super.attachTo( target )){
			return false;
		}
		//读档恢复：Invulnerability / Invisibility / MobUntargetable 各自随存档恢复，
		//这里只补「隐藏精灵 + 定身」两项即时表现
		applyVisuals();
		return true;
	}

	private void applyVisuals(){
		if (target == null || !target.isAlive()){
			return;
		}
		target.paralysed = Math.max( target.paralysed, 1 );
		if (target.sprite != null){
			target.sprite.visible = false;
		}
	}

	@Override
	public boolean act(){
		if (target == null || !target.isAlive() || turns <= 0){
			detach();
			return true;
		}
		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		applyVisuals();
		spend( TICK );
		return true;
	}

	@Override
	public void detach(){
		Char t = target;
		if (t != null){
			Buff.detach( t, Invulnerability.class );
			Buff.detach( t, Invisibility.class );
			Buff.detach( t, MobFormSkillFuncs.MobUntargetable.class );
			if (t.sprite != null){
				t.sprite.visible = true;
			}
			//解除本 BUFF 自己维持的定身；钻地期间 Invulnerability 已屏蔽其它麻痹来源
			t.paralysed = 0;
		}
		super.detach();
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}

/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士天赋【暗影步】状态：
 * - 冷却结束进入就绪（ready）。点击背包上方的暗影步按钮可「武装」（armed），武装后下一次移动瞬移
 * - 已武装再次点击该按钮可取消武装
 * - 武装中，下一次移动点击在范围内(5/8格)落点即瞬移；超出范围的移动不吞武装状态
 * - 瞬移后进入冷却(50/45回合)，冷却结束重新就绪
 * - 瞬移播放过场动画与音效，且不消耗回合
 * 黑暗笼罩期间，暗影传送（NC_VEIL_BLINK）会减少冷却(30/40/50%)并扩大范围(+2)。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ShadowStep extends Buff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
	}

	private boolean ready = true;
	private int cooldown = 0;

	//武装状态：双击主角进入，下次移动触发瞬移；再次双击取消
	private boolean armed = false;

	public boolean ready(){
		return ready;
	}

	public boolean armed(){
		return armed;
	}

	public void setArmed(boolean armed){
		this.armed = armed;
		if (target != null && target.sprite != null){
			target.sprite.setShadowStep(armed);
		}
	}

	//位移范围：1级 5格 / 2级 8格；黑暗笼罩期间且暗影传送满3档再 +2
	public int radius(Hero h){
		int r = h.pointsInTalent(Talent.NC_SHADOW_STEP) >= 2 ? 8 : 5;
		if (h.buff(DarkVeilBuff.class) != null && h.pointsInTalent(Talent.NC_VEIL_BLINK) >= 3){
			r += 2;
		}
		return r;
	}

	//瞬移后进入冷却；暗影传送按档位减少冷却 30/40/50%
	public void consume(Hero h){
		setArmed(false); //瞬移后清除武装状态
		ready = false;
		//冰霜法典：先减基值（下限1，reduce==0 时与原版一致），再乘 DarkVeil 系数
		int base = h.pointsInTalent(Talent.NC_SHADOW_STEP) >= 2 ? 45 : 50;
		cooldown = Math.max(1, base - h.talentCooldownReduce());
		if (h.buff(DarkVeilBuff.class) != null){
			int pts = h.pointsInTalent(Talent.NC_VEIL_BLINK);
			if (pts >= 3) cooldown = (int)(cooldown * 0.5f);
			else if (pts >= 2) cooldown = (int)(cooldown * 0.6f);
			else if (pts >= 1) cooldown = (int)(cooldown * 0.7f);
		}
	}

	@Override
	public boolean act() {
		spend( TICK );
		if (!ready){
			cooldown--;
			if (cooldown <= 0){
				ready = true;
				cooldown = 0;
			}
		}
		return true;
	}

	//就绪状态显示"光"(LIGHT)图标；冷却期间改为沙漏(TIME)图标并在 tintIcon 中变暗，
	//配合 iconTextDisplay 的倒计时数字，形成明确的冷却状态图标
	@Override
	public int icon() {
		return ready ? BuffIndicator.LIGHT : BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		if (!ready){
			icon.hardlight(0.45f, 0.1f, 0.75f);
		} else if (armed){
			icon.hardlight(0.55f, 0.15f, 0.9f);
		}
	}

	@Override
	public String iconTextDisplay() {
		return ready ? "" : Integer.toString(cooldown);
	}

	/** 冷却剩余回合（供天赋快捷按钮读取；就绪时 0） */
	public int cooldownTurns() {
		return ready ? 0 : cooldown;
	}

	/** 秘术冲拳（传说天赋）：直接削减剩余冷却（按回合数），减到 0 立即就绪。 */
	public void reduceCooldown( int turns ) {
		if (ready || turns <= 0) return;
		cooldown -= turns;
		if (cooldown <= 0) {
			cooldown = 0;
			ready = true;
		}
	}

	@Override
	public String toString() {
		return "暗影步";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (armed){
			return Messages.get(this, "desc_armed", radius(Dungeon.hero));
		} else if (ready){
			return Messages.get(this, "desc_ready", radius(Dungeon.hero));
		} else {
			return Messages.get(this, "desc_cd", cooldown);
		}
	}

	private static final String READY = "ready";
	private static final String COOLDOWN = "cooldown";
	private static final String ARMED = "armed";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(READY, ready);
		bundle.put(COOLDOWN, cooldown);
		bundle.put(ARMED, armed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		ready = bundle.getBoolean(READY);
		cooldown = bundle.getInt(COOLDOWN);
		armed = bundle.getBoolean(ARMED);
		//读档后恢复武装粒子表现
		if (target != null && target.sprite != null){
			target.sprite.setShadowStep(armed);
		}
	}
}
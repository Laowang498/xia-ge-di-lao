/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗之盾（女巫/维嘉共用天赋 NC_VIKJA_DARK_SHIELD）：
 * - 武装时周身持续漂浮黑色粒子（由 sprite 的 DARKSHIELD 状态发射），可阻挡 1/2/3 次远程/陷阱伤害和效果；
 * - 触发一次后进入冷却（+1/+2=70回合，+3=65回合），冷却结束自动重新武装；
 * - 状态栏图标参考暗影步：武装=护甲图标+剩余次数，冷却=沙漏图标+剩余回合；
 * - 触发时播放暗紫粒子与震击反馈。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DarkShieldBuff extends Buff {

	{
		revivePersists = true;
	}

	//冷却：+1/+2=70回合，+3=65回合
	public float cooldown(){
		if (Dungeon.hero != null && Dungeon.hero.pointsInTalent(Talent.NC_VIKJA_DARK_SHIELD) >= 3){
			return 65f;
		}
		return 70f;
	}

	private int charges = 0;      //当前可用阻挡次数
	private float cooldown = 0;   //剩余冷却
	private boolean tempMode = false; //元素之石「暗」：临时盾（挡完即结束，无冷却、不重新武装）

	{
		type = buffType.POSITIVE;
	}

	public int maxCharges(){
		if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.NC_VIKJA_DARK_SHIELD)){
			int pts = Dungeon.hero.pointsInTalent(Talent.NC_VIKJA_DARK_SHIELD);
			return pts >= 3 ? 3 : pts >= 2 ? 2 : 1;
		}
		return 1;
	}

	public boolean hasCharges(){
		return charges > 0;
	}

	/** 首次挂载时立即武装（已武装/冷却中时不改变状态）。 */
	public void ensureArmed(){
		if (charges <= 0 && cooldown <= 0){
			charges = maxCharges();
			syncSpriteState();
		}
	}

	/** 元素之石「暗」：临时盾（抵挡 N 次远程/陷阱伤害后直接结束，无冷却、不重新武装）。 */
	public void armTemp( int charges ){
		tempMode = true;
		this.charges = Math.max( this.charges, charges );
		cooldown = 0;
		syncSpriteState();
	}

	public boolean isTempMode(){
		return tempMode;
	}

	//被远程/陷阱伤害命中时调用：成功阻挡则返回 true
	public boolean blockAndConsume(){
		if (charges <= 0) return false;
		charges--;
		cooldown = cooldown();
		syncSpriteState(); //次数用尽进入冷却后停止周身粒子
		if (target != null && target.sprite != null){
			target.sprite.burst(0xFF2A0A35, 8);
		}
		return true;
	}

	@Override
	public boolean act() {
		if (charges <= 0){
			if (tempMode){
				//元素之石「暗」：临时盾挡完即结束（无冷却、不重新武装）
				detach();
				return true;
			}
			cooldown -= TICK;
			if (cooldown <= 0){
				charges = maxCharges(); //冷却结束重新武装
				syncSpriteState();      //恢复周身黑色粒子
			}
		}
		spend(TICK);
		return true;
	}

	/** 武装粒子同步：武装时周身持续漂浮黑色粒子，冷却时停止（见 CharSprite 的 DARKSHIELD 状态）。 */
	private void syncSpriteState(){
		if (target != null && target.sprite != null){
			target.sprite.setDarkShield(charges > 0);
		}
	}

	@Override
	public void fx(boolean on) {
		//sprite 挂接/卸载时按当前武装状态同步粒子
		if (target != null && target.sprite != null){
			target.sprite.setDarkShield(on && charges > 0);
		}
	}

	@Override
	public int icon() {
		//参考暗影步：武装时用护甲图标，冷却时用沙漏图标
		return charges > 0 ? BuffIndicator.ARMOR : BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		if (charges > 0){
			icon.hardlight(0.45f, 0.1f, 0.8f);
		} else {
			icon.hardlight(0.3f, 0.05f, 0.5f); //冷却中变暗
		}
	}

	@Override
	public String iconTextDisplay() {
		//武装时显示剩余阻挡次数；冷却时显示剩余冷却回合（参考暗影步）
		return charges > 0 ? Integer.toString(charges)
				: Integer.toString(Math.max(0, (int)Math.ceil(cooldown)));
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, cooldown / cooldown());
	}

	@Override
	public String toString() {
		return "黑暗护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		if (charges > 0){
			return Messages.get(this, "desc_on", charges);
		} else {
			return Messages.get(this, "desc_cd", (int)cooldown);
		}
	}

	private static final String CHARGES = "charges";
	private static final String COOLD_BUNDLE = "cooldown";
	private static final String TEMP_MODE = "temp_mode";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CHARGES, charges);
		bundle.put(COOLD_BUNDLE, cooldown);
		bundle.put(TEMP_MODE, tempMode);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		charges = bundle.getInt(CHARGES);
		cooldown = bundle.getFloat(COOLD_BUNDLE);
		tempMode = bundle.getBoolean(TEMP_MODE);
		//读档后恢复武装粒子表现（sprite 尚未挂接时 no-op，由 fx(true) 兜底）
		syncSpriteState();
	}
}
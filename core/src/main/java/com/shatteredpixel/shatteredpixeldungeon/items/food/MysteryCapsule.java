/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊（2026-10-29，玩家设定）：
 * - 6 种颜色：绿=最大生命、蓝=攻速、灰=防御上限、红=最大伤害、亮绿=幸运、黑=随机属性；
 * - 彩色胶囊的属性固定，提升/降低方向在物品实例生成时固定（随存档保存）；
 * - 黑色胶囊在使用瞬间随机一项彩色属性，并随机提升/降低；
 * - 食品：食用固定恢复 1 点饥饿；不叠加、不进骸骨堆、不可炼金。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.food;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.Locale;

public abstract class MysteryCapsule extends Food {

	public enum CapsuleColor {
		GREEN, BLUE, GRAY, RED, LIME, BLACK;

		public boolean isColored(){
			return this != BLACK;
		}
	}

	/** 彩色胶囊：生成时固定的提升(true)/降低(false)方向。黑色胶囊使用时重新随机。 */
	protected boolean increased = Random.Int(2) == 0;

	/** 本次食用结果（由 satisfy 写入，execute 结束后输出，保证 eat_msg 在前）。 */
	private String lastResult;
	private boolean lastPositive;

	private static final String INCREASED = "increased";

	{
		stackable = false;
		energy = 1f;
		bones = false;
		defaultAction = AC_EAT;
	}

	public abstract CapsuleColor capsuleColor();

	/** 胶囊房刷新用：6 色等概率随机。 */
	public static MysteryCapsule randomCapsule(){
		switch (Random.Int(6)){
			case 0: return new GreenCapsule();
			case 1: return new BlueCapsule();
			case 2: return new GrayCapsule();
			case 3: return new RedCapsule();
			case 4: return new LimeCapsule();
			default: return new BlackCapsule();
		}
	}

	@Override
	protected void satisfy( Hero hero ) {
		//玩家明确：恢复饥饿就是 1 点。直接走 Hunger，不受 NO_FOOD 挑战/诅咒号角折减。
		Buff.affect(hero, Hunger.class).satisfy(1f);

		CapsuleColor color = capsuleColor();
		boolean up;
		if (color == CapsuleColor.BLACK){
			//黑色：使用瞬间随机属性 + 随机方向
			color = CapsuleColor.values()[Random.Int(5)];
			up = Random.Int(2) == 0;
		} else {
			up = increased;
		}

		applyEffect(hero, color, up);

		lastPositive = up;
		String attr = Messages.get(MysteryCapsule.class, "attr_" + color.name().toLowerCase(Locale.ENGLISH));
		String value = valueText(color);
		lastResult = Messages.get(MysteryCapsule.class, up ? "result_up" : "result_down", attr, value);
		if (capsuleColor() == CapsuleColor.BLACK){
			lastResult += Messages.get(MysteryCapsule.class, "random_suffix");
		}
	}

	@Override
	public void execute( Hero hero, String action ) {
		lastResult = null;
		super.execute(hero, action);
		if (action.equals(AC_EAT) && lastResult != null){
			if (lastPositive){
				GLog.p(lastResult);
			} else {
				GLog.n(lastResult);
			}
		}
	}

	/** 应用一次永久属性变化。 */
	private void applyEffect( Hero hero, CapsuleColor color, boolean up ) {
		int sign = up ? 1 : -1;
		switch (color){
			case GREEN:
				//最大生命：走 HTBoost（updateHT 会整算并保证 HT>=1、HP<=HT）
				hero.HTBoost += sign * 5;
				hero.updateHT(up);
				break;
			case BLUE:
				hero.capsuleAttackSpeed += sign * 5;
				break;
			case GRAY:
				hero.capsuleDefenseMax += sign * 1;
				break;
			case RED:
				hero.capsuleMaxDamage += sign * 1;
				break;
			case LIME:
				hero.capsuleLuck += sign * 10;
				break;
			default:
				break;
		}
	}

	private String valueText( CapsuleColor color ){
		//单位走本地化，避免英文界面出现中文"点"
		String point = Messages.get(MysteryCapsule.class, "unit_point");
		String percent = Messages.get(MysteryCapsule.class, "unit_percent");
		switch (color){
			case GREEN: return "5" + point;
			case BLUE:  return "5" + percent;
			case GRAY:  return "1" + point;
			case RED:   return "1" + point;
			case LIME:  return "10" + percent;
			default:    return "";
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 30 * quantity;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(INCREASED, increased);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(INCREASED)){
			increased = bundle.getBoolean(INCREASED);
		}
	}
}

/*
 * Shattered Pixel Dungeon
 * 天狗剧情扩展（GPL v3）
 * 正义小队·牧师的"防御祝福"：防御（物理伤害减免的上限与下限）每次+1，
 * 可叠加至多 5 层，无限持续（战斗内不衰减）。
 * 由 JusticePriest 的每10回合周期防御技能施加给所有友军（正义小队成员+骷髅）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class GuardBlessBuff extends Buff {

	/** 叠加上限 */
	public static final int MAX_STACKS = 5;

	{
		type = buffType.POSITIVE;
	}

	private int stacks = 1;

	/** 再叠一层（至多+5） */
	public void stack() {
		stacks = Math.min( MAX_STACKS, stacks + 1 );
	}

	public int stacks() {
		return stacks;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight( 1f, 0.9f, 0.3f );
	}

	@Override
	public String desc() {
		return "防御祝福正在庇护着这个单位：物理伤害减免的上限与下限各 +"
				+ stacks + "（至多 +5，永久持续）。";
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains( STACKS )) {
			stacks = bundle.getInt( STACKS );
		}
	}
}
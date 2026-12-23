/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑曜石之柱
 *
 * 古神死后从台子四角升起的可交互建筑：
 *  - 继承 BuildingUnit：中立、IMMOVABLE、免 Buff、不索敌、不反击；
 *  - 与冰块/木偶不同，柱子是"交互"而非"攻击"：点击后由 HallsBossLevel 点燃；
 *  - 不受伤：任何伤害来源一律忽略，避免被炸弹/法术误毁导致流程卡死；
 *  - 每根柱只点燃一次；四根全亮由关卡统一判定。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ObsidianPillarSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class ObsidianPillar extends BuildingUnit {

	public static final String INDEX = "pillar_index";
	public static final String LIT   = "pillar_lit";

	private int index = 0;
	private boolean lit = false;

	{
		spriteClass = ObsidianPillarSprite.class;
		HP = HT = 1;
	}

	public ObsidianPillar() {
		super();
	}

	public ObsidianPillar(int index) {
		this();
		this.index = index;
	}

	public int index() {
		return index;
	}

	public void setIndex(int index) {
		this.index = index;
	}

	public boolean isLit() {
		return lit;
	}

	public void setLit(boolean lit) {
		this.lit = lit;
		if (sprite instanceof ObsidianPillarSprite) {
			((ObsidianPillarSprite) sprite).setLit(lit);
		}
	}

	@Override
	public boolean heroShouldInteract() {
		return true;
	}

	@Override
	public boolean interact(Char c) {
		if (!(c instanceof Hero) || Dungeon.level == null || !(Dungeon.level instanceof HallsBossLevel)) {
			return true;
		}

		HallsBossLevel level = (HallsBossLevel) Dungeon.level;

		if (!level.pillarsReady()) {
			GLog.w(Messages.get(this, "not_ready"));
			return true;
		}

		if (lit) {
			GLog.i(Messages.get(this, "already_lit"));
			return true;
		}

		level.lightPillar(index);
		return true;
	}

	@Override
	public void damage(int dmg, Object src) {
		//最终演出的关键建筑：不可被破坏
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(INDEX, index);
		bundle.put(LIT, lit);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		index = bundle.getInt(INDEX);
		lit = bundle.getBoolean(LIT);
	}
}

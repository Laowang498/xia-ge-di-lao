/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 血滴子：3阶投掷武器（狂热信徒初始武器附带x3）。
 * - 基础伤害1~3，每级 +1~3（下限+1/上限+3）；力量需求13
 * - [切割]：命中时 85% 概率施加流血，持续6回合
 * - 每使用12次损坏1件（baseUses=12）
 * - 狂热信徒使用时视为1阶，力量需求降至10
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class BloodChakram extends MissileWeapon {

	{
		image = ItemSpriteSheet.BLOOD_CHAKRAM;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.2f;

		//3阶投掷武器（狂热信徒使用时STRReq降至10，伤害公式由覆盖的min/max决定）
		tier = 3;

		//每使用12次损坏1件
		baseUses = 12;
	}

	//狂热信徒视角：视为1阶武器
	private boolean zealotMode() {
		return Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ZEALOT;
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		return 1 + lvl; //每级 +1 下限
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		return 3 + 3 * lvl; //每级 +3 上限
	}

	@Override
	public int STRReq(int lvl) {
		//狂热信徒使用时视为1阶，力量需求降至10
		if (zealotMode()) return 10;
		return 13;
	}

	//[切割]：命中时85%概率施加流血6回合；滋养：命中流血/击杀敌人恢复耐久并给护盾
	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		if (attacker == Dungeon.hero && Random.Float() < 0.85f && defender.isAlive()){
			Buff.affect(defender, BloodCutBuff.class);
		}
		//滋养：命中流血敌人30%概率恢复耐久；击杀恢复耐久+返回护盾
		if (attacker == Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onChakramHit( defender, this );
		}
		return damage;
	}

	@Override
	public String info() {
		String info = super.info();
		if (zealotMode()) {
			info += "\n\n" + Messages.get(this, "zealot_desc");
		}
		return info;
	}
}
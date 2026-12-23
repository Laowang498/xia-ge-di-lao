/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 基础矿洞机器人（DeathCaveBasicBot）：死亡洞窟替换吸血蝙蝠的普通机器人。
 *
 * 属性（用户 2026-11-14 口径）：生命48 / 攻击7~20 / 命中17 / 闪避13 / 防御0~7 / 经验7。
 * 掉落：治疗药水——本局首次击杀 16.67%，后续 2%，本局该类型至多 2 瓶。
 * 无过载抗性；免疫中毒、可被电流过载（见 DeathCaveRobot）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveBasicBotSprite;
import com.watabou.utils.Random;

public class DeathCaveBasicBot extends DeathCaveRobot {

	{
		spriteClass = DeathCaveBasicBotSprite.class;

		HP = HT = 48;
		defenseSkill = 13;

		EXP = 7;
		lootChance = 0f;	//掉落全部由 die() 自行判定
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(7, 20);
	}

	@Override
	public int attackSkill(Char target) {
		return 17;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 7);
	}

	private boolean chessOverdriveTriggered = false;

	@Override
	public void damage(int dmg, Object src) {
		super.damage(dmg, src);
		if (chessUnit != null && dueling && !chessOverdriveTriggered && isAlive() && HP * 2 < HT) {
			chessOverdriveTriggered = true;
			int star = Math.max(1, Math.min(3, chessUnit.star));
			int shield = star >= 3 ? 50 : star == 2 ? 25 : 15;
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotShield sb =
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
							this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotShield.class);
			sb.setShield(shield);
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotOverdrive od =
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
							this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotOverdrive.class);
			od.setStar(star);
			if (sprite != null) {
				sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "护盾+" + shield);
			}
		}
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (chessUnit != null && enemy != null && enemy.isAlive() && isChessOpponent(enemy)) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotOverdrive od =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BasicBotOverdrive.class);
			if (od != null) {
				int trueDmg = Random.NormalIntRange(od.minTrueDamage(), od.maxTrueDamage());
				boolean prevTrue = enemy.trueDamageFloat;
				Char prevAttacker = enemy.lastHitAttacker;
				enemy.trueDamageFloat = true;
				enemy.lastHitAttacker = this;
				try {
					enemy.damage(trueDmg, this);
				} finally {
					enemy.trueDamageFloat = prevTrue;
					enemy.lastHitAttacker = prevAttacker == this ? null : prevAttacker;
				}
			}
		}
		return damage;
	}

	private static final String CHESS_OVERDRIVE = "chess_overdrive";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		if (chessUnit != null) bundle.put(CHESS_OVERDRIVE, chessOverdriveTriggered);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		chessOverdriveTriggered = bundle.getBoolean(CHESS_OVERDRIVE);
	}

	/**
	 * 治疗药水：本局首次击杀 16.67%，后续 2%，本局至多 2 瓶。
	 * 计数入 Statistics（随存档持久化），与其它掉落互不影响。
	 */
	@Override
	public void die(Object cause) {
		super.die(cause);

		if (Statistics.deathCaveBotPotionDrops < 2
				&& Random.Float() < (Statistics.deathCaveBotKills == 0 ? 0.1667f : 0.02f)) {
			Statistics.deathCaveBotPotionDrops++;
			Dungeon.level.drop(new PotionOfHealing(), pos).sprite.drop();
		}
		Statistics.deathCaveBotKills++;
	}
}

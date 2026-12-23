/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 僵尸（Zombie）：破败城市村民僵尸，不死、无智、只剩本能的近战怪。
 * 帧布局（16x16 帧，16 帧横排 256x16，像素画）：
 *   0-3 = 待机（僵立微晃） 4-7 = 拖步行走 8-11 = 前扑抓挠 12-15 = 死亡
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.watabou.utils.Random;

public class Zombie extends NaturalZombie {

	{
		spriteClass = ZombieSprite.class;

		HP = HT = 36;
		defenseSkill = 7;

		EXP = 4;
		maxLvl = 9;

		properties.add(Property.UNDEAD);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 13 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 5 );
	}

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean wasAlive = enemy != null && enemy.isAlive();
		int targetPos = enemy != null ? enemy.pos : -1;
		boolean hit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (chessUnit != null && dueling && wasAlive && enemy instanceof Mob && !enemy.isAlive()) {
			tryChessCorrupt( (Mob) enemy, targetPos );
		}
		return hit;
	}

	/** 棋局被动「腐化」：击杀非最后一个敌人时将其腐化为友军（保留 50% 血量），持续 6/9/直到回合结束；禁止腐化 BOSS。 */
	private void tryChessCorrupt( Mob victim, int targetPos ) {
		if (Dungeon.level == null || victim == null || victim.chessBoss || victim.chessUnit == null) return;
		if (victim.chessUnit.side == chessUnit.side) return;
		if (victim.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ZombieCorrupted.class ) != null) return;
		// 仅当对方阵营仍有其他存活单位（非最后一个敌人）时触发
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattleRunner.countAlive( victim.chessUnit.side ) <= 0) {
			return;
		}
		int spawnCell = findCorruptCell( targetPos );
		if (spawnCell < 0) return;

		com.shatteredpixel.shatteredpixeldungeon.ChessUnit src = victim.chessUnit;
		com.shatteredpixel.shatteredpixeldungeon.ChessUnit copy =
				new com.shatteredpixel.shatteredpixeldungeon.ChessUnit( src.kind, src.tier, chessUnit.side );
		copy.star = src.star;
		copy.crystalEvolved = src.crystalEvolved;
		copy.skillChoice = src.skillChoice;
		copy.scaleWave = src.scaleWave;
		copy.recomputeStats();
		copy.owner = chessUnit;

		Mob ally = copy.createCombatMob();
		if (ally == null) return;
		ally.makeChessUnit( copy );
		ally.HT = Math.max( 1, copy.maxHp );
		ally.HP = Math.max( 1, Math.round( ally.HT * 0.5f ) );
		copy.hp = ally.HP;
		ally.chessSummon = true;
		ally.chessAffixApplied = true;
		ally.dueling = true;
		ally.state = ally.HUNTING;
		ally.pos = spawnCell;
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( ally );
		Dungeon.level.occupyCell( ally );
		ally.ensureChessStar();

		int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
		int dur = star >= 3 ? -1 : star == 2 ? 9 : 6;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ZombieCorrupted buff =
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
						ally, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ZombieCorrupted.class );
		buff.setTurns( dur );
		if (ally.sprite != null) {
			ally.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.WARNING, "腐化!" );
		}
	}

	private int findCorruptCell( int preferred ) {
		if (Dungeon.level == null) return -1;
		if (preferred >= 0 && preferred < Dungeon.level.length()
				&& Dungeon.level.passable[preferred] && !Dungeon.level.solid[preferred]
				&& com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( preferred ) == null) {
			return preferred;
		}
		for (int off : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int cell = preferred + off;
			if (cell >= 0 && cell < Dungeon.level.length()
					&& Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
					&& com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( cell ) == null) {
				return cell;
			}
		}
		return -1;
	}

	/** 新增设定 2026-10-15：僵尸有 25% 概率掉落 60~125 金币。 */
	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		if (Random.Float() < 0.25f) {
			Dungeon.level.drop( new Gold( Random.NormalIntRange( 60, 125 ) ), pos ).sprite.drop();
		}
	}
}
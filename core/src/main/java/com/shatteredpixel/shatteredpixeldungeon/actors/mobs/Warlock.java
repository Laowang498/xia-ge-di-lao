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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WarlockSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class Warlock extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessDegradeCd = Math.max(0, chessDegradeCd - turns);
	}
	
	private static final float TIME_TO_ZAP	= 1f;
	public static final int CHESS_DEGRADE_CD = 11;
	private int chessDegradeCd = 0;

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		//2026-12-10 冷却语义统一：无初始冷却的主动技能开局也进入正常冷却（原开局 0 立即施放 → 首释发生在 11 回合后）
		if (unit != null) chessDegradeCd = CHESS_DEGRADE_CD;
	}

	public int chessDegradeCooldownRemaining() {
		return Math.max(0, chessDegradeCd);
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling && chessDegradeCd > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			chessDegradeCd--;
		}
		return super.act();
	}
	
	{
		spriteClass = WarlockSprite.class;
		
		HP = HT = 70;
		defenseSkill = 18;
		
		EXP = 11;
		maxLvl = 21;
		
		loot = Generator.Category.POTION;
		lootChance = 0.5f;

		properties.add(Property.UNDEAD);
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 12, 18 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 25;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 8);
	}
	
	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack(enemy)) return true;
		//沉默（2026-12-01）：暗影弹属于主动施法，被沉默时不得远程施法；改为靠近或近战普攻
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
		return new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
	}
	
	protected boolean doAttack( Char enemy ) {

		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {
			
			return super.doAttack( enemy );
			
		} else {
			
			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}
	
	//used so resistances can differentiate between melee and magical attacks
	public static class DarkBolt{}
	
	protected void zap() {
		spendRangedAttack(TIME_TO_ZAP);

		Invisibility.dispel(this);
		Char enemy = this.enemy;
		//飞弹飞行途中目标可能已死亡/引用被清空；此时直接收招，避免 hit() 对 null 受击方崩溃
		if (enemy == null || !enemy.isAlive()) {
			return;
		}
		if (hit( this, enemy, true )) {
			boolean castChessDegrade = chessUnit != null && dueling && chessDegradeCd <= 0
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
			if (castChessDegrade) {
				chessDegradeCd = chessCastCooldown(CHESS_DEGRADE_CD);
			}
			//TODO would be nice for this to work on ghost/statues too
			if (enemy == Dungeon.hero && Random.Int( 2 ) == 0) {
				Buff.prolong( enemy, Degrade.class, Degrade.DURATION );
				Sample.INSTANCE.play( Assets.Sounds.DEGRADE );
			}
			
			int dmg = Random.NormalIntRange( 12, 18 );
			dmg = Math.round(dmg * AscensionChallenge.statModifier(this));

			dealChessSkillDamage( enemy, chessSkillDamage(dmg), new DarkBolt() );

			if (castChessDegrade && enemy instanceof Mob && enemy.isAlive()) {
				applyChessDegrade( (Mob) enemy );
			}
			
			if (enemy == Dungeon.hero && !enemy.isAlive()) {
				Badges.validateDeathFromEnemyMagic();
				Dungeon.fail( this );
				GLog.n( Messages.get(this, "bolt_kill") );
			}
		} else {
			if (chessUnit != null && dueling && chessDegradeCd <= 0
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
				chessDegradeCd = chessCastCooldown(CHESS_DEGRADE_CD);
			}
			enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
		}
	}

	/** 棋局主动技能「降级」：命中使敌人临时降低 1 星（同一敌人不重复生效，最低 1 星，战后恢复）。 */
	private void applyChessDegrade( Mob target ) {
		if (target == null || target.chessBoss || target.chessUnit == null || !isChessOpponent(target)) return;
		if (com.shatteredpixel.shatteredpixeldungeon.ChessKit.quicksilverBarrier(target)) return;
		if (target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.WarlockDegraded.class) != null) return;
		if (target.chessUnit.star <= 1) return;

		if (target.chessUnit.degradedFromStar <= 0) {
			target.chessUnit.degradedFromStar = target.chessUnit.star;
		}
		float hpRatio = target.HP / (float) Math.max(1, target.HT);
		target.chessUnit.star = Math.max(1, target.chessUnit.star - 1);
		target.chessUnit.recomputeStats();
		int newMax = com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active()
				? target.chessUnit.kit.maxHealth(target.chessUnit) : target.chessUnit.maxHp;
		target.HT = Math.max(1, newMax);
		target.HP = Math.max(1, Math.min(target.HT, Math.round(target.HT * hpRatio)));
		target.chessUnit.hp = target.HP;
		Buff.affect(target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.WarlockDegraded.class);
		Sample.INSTANCE.play(Assets.Sounds.DEGRADE);
		if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEGATIVE, "降级!");
		}
	}

	private static final String CHESS_DEGRADE_CD_KEY = "chess_degrade_cd";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		if (chessUnit != null) bundle.put(CHESS_DEGRADE_CD_KEY, chessDegradeCd);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(CHESS_DEGRADE_CD_KEY)) chessDegradeCd = bundle.getInt(CHESS_DEGRADE_CD_KEY);
	}
	
	public void onZapComplete() {
		zap();
		next();
	}

	@Override
	public Item createLoot(){

		// 1/6 chance for healing, scaling to 0 over 8 drops
		if (Random.Int(3) == 0 && Random.Int(8) > Dungeon.LimitedDrops.WARLOCK_HP.count ){
			Dungeon.LimitedDrops.WARLOCK_HP.count++;
			return new PotionOfHealing();
		} else {
			Item i;
			do {
				i = Generator.randomUsingDefaults(Generator.Category.POTION);
			} while (i instanceof PotionOfHealing);
			return i;
		}

	}
}

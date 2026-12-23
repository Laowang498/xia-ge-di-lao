/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Boom僵尸（BoomZombie）：胸口嵌有爆炸符石的不死僵尸，笨重迟缓。
 * - 移速 1（baseSpeed=1f，与普通怪一致，仅占回合不动）
 * - 死亡后引爆符石：对十字方向（上下左右）造成 15~24 点爆炸伤害（命中 20），
 *   DR 按正常规则减免一次；落崖/越界死亡不引爆。
 * - 15% 掉落爆裂符文石（StoneOfBlast）。
 * 帧布局：0-3 待机（符石脉亮） 4-7 笨重行走 8-11 头槌（后仰蓄力→低头冲撞→撞到底） 12-15 死亡（膨胀爆闪残骸）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ChessAcidBlast;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BoomZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class BoomZombie extends NaturalZombie implements MobDeathEffect {

	//亡灵女王强化同步：女王每次「攻击力提升」会为自身召唤物叠加的额外攻击力。
	//其它来源（围攻事件等）生成的 Boom僵尸该值恒为 0，攻击力不受影响。
	public int queenAtkBonus = 0;

	{
		spriteClass = BoomZombieSprite.class;

		HP = HT = 50;
		defenseSkill = 4;

		EXP = 5;
		maxLvl = 10;

		lootChance = 0f; //掉落概率由 createLoot 内部控制

		properties.add(Property.UNDEAD);
	}

	/** 亡灵女王「攻击力提升」时同步叠加（可累加）。 */
	public void addQueenAtkBonus( int amount ) {
		queenAtkBonus += amount;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 4, 12 ) + queenAtkBonus;
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	@Override
	public float lootChance() {
		return 1f; //总是进入 createLoot 判定，由 createLoot 内部随机出/不出
	}

	@Override
	public Item createLoot() {
		if (Random.Float() < 0.15f) {
			return new StoneOfBlast();
		}
		return null;
	}

	@Override
	public void onDeath( Object cause ) {
		explode( cause );
	}

	/** 爆炸伤害源（排行榜归为“其他”白色）。 */
	public static class BoomDamage {}

	//死亡十字爆炸：对自身十字方向（上下左右）造成 15~24 点爆炸伤害。
	//命中判定与 Char.hit() 完全同款（命中 20，公闪避两侧均乘升阶缩放），DR 正常减免一次。
	protected void explode( Object cause ) {
		if (!Dungeon.level.insideMap( pos )) return;

		boolean heroKilled = false;
		float statMod = AscensionChallenge.statModifier( this );
		//正交 4 邻格：按坐标枚举，避免 pos±1 在左右贴边时环绕到邻行的错误格
		int w = Dungeon.level.width();
		int sx = pos % w, sy = pos / w;
		int radius = ChessAcidBlast.blastRadius(chessUnit);
		int bonus = ChessAcidBlast.blastBonus(chessUnit);
		boolean spareAllies = ChessAcidBlast.safeBlast(chessUnit);
		for (int i = 0; i < 4 * radius; i++) {
			int k = i % 4, distance = i / 4 + 1;
			int nx = sx + (k == 0 ? -distance : k == 1 ? distance : 0);
			int ny = sy + (k == 2 ? -distance : k == 3 ? distance : 0);
			if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) continue;

			Char ch = findChar( ny * w + nx );
			if (ch == null || ch == this || !ch.isAlive()) continue;
			//棋局：命中所有相邻棋子（敌我双方），玩家口径“亡语也会对友军产生效果”
			if (chessUnit != null) {
				if (!(ch instanceof Mob) || ((Mob) ch).chessUnit == null) continue;
				if (bonus > 0 && !ChessAcidBlast.combatant(ch)) continue;
				if (spareAllies && ((Mob) ch).chessUnit.side == chessUnit.side) continue;
			}

			int damage;
			if (chessUnit != null) {
				int star = Math.max(1, chessUnit.star);
				damage = chessSkillDamage(Math.round(Random.NormalIntRange(20 * star, 50 * star) * statMod));
				if (bonus > 0) damage = Math.round(damage * (100 + bonus) / 100f);
			} else {
				damage = Math.round( Random.NormalIntRange( 15, 24 ) * statMod );
			}

			//与 Char.hit() 同款骰法：acuRoll = Random.Float(命中) × statMod(攻击者)
			// defRoll = Random.Float(闪避) × statMod(目标)，acuRoll >= defRoll 即命中
			float acuRoll = Random.Float( 20f ) * statMod;
			if (acuRoll >= Random.Float( ch.defenseSkill( this ) ) * AscensionChallenge.statModifier( ch )) {
				if (chessUnit != null) {
					dealChessSkillDamage( ch, damage, new BoomDamage(), true );
				} else {
					damage = Math.max( 0, damage - ch.drRoll() );
					ch.damage( damage, this );
				}
				if (ch == Dungeon.hero && !ch.isAlive()) {
					heroKilled = true;
				}
			}
		}

		showBlast();

		if (heroKilled) {
			Dungeon.fail( this );
			GLog.n( Messages.get( this, "kill" ) );
		}
	}

	protected void showBlast() {
		CellEmitter.center( pos ).burst( BlastParticle.FACTORY, 20 );
		if (Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BLAST );
		}
	}

	//=========== 序列化（后加字段用 contains 兜底，避免旧存档读档崩溃，见 BUG 078） ===========
	private static final String QUEEN_ATK_BONUS = "queen_atk_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( QUEEN_ATK_BONUS, queenAtkBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		queenAtkBonus = bundle.contains( QUEEN_ATK_BONUS ) ? bundle.getInt( QUEEN_ATK_BONUS ) : 0;
	}
}

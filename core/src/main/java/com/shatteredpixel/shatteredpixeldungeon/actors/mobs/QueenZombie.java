/*
 * 亡灵女王四角召唤物：QueenZombie（孱弱的亡灵僵尸）
 * - 以常规僵尸 Zombie 为基准下调：HP/HT=22（36×0.6≈21.6 四舍五入）；
 *   攻击 2~9（基准 3~13，最小-1、最大-4）＋ queenAtkBonus；防御 super+0~5、命中14、闪避7、EXP4、maxLvl9、UNDEAD。
 * - 精灵复用 ZombieSprite（无新增美术）。
 * - 初始行为：出生后 state=WANDERING 且游走目标设为亡灵女王，朝其靠近；
 *   距女王 ≤1 格或女王死亡后恢复常规 Mob AI（仍会正常索敌/攻击英雄）。
 * - queenAtkBonus：亡灵女王每次「攻击力提升」为其召唤物同步叠加的额外攻击力（出生时继承女王当前累计值）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class QueenZombie extends Mob {

	//亡灵女王强化同步：叠加的额外攻击力
	public int queenAtkBonus = 0;
	//召唤来源女王（不序列化：读档后为 null，僵尸转为常规AI）
	public UndeadQueen queen = null;
	//初始行为标记：true=朝女王靠近
	private boolean seeking = true;

	{
		spriteClass = ZombieSprite.class;

		HP = HT = 22; //基准 36 × 0.6 ≈ 21.6 → 22
		defenseSkill = 7;

		EXP = 4;
		maxLvl = 9;

		properties.add(Property.UNDEAD);
	}

	/** 亡灵女王「攻击力提升」时同步叠加（可累加）。 */
	public void addQueenAtkBonus( int amount ) {
		queenAtkBonus += amount;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 9 ) + queenAtkBonus; //基准3~13：最小-1、最大-4
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 5 );
	}

	//初始行为：朝女王靠近；仅在女王死亡后恢复常规AI（可正常对英雄索敌/攻击）。
	//关键：绝不在此处把 state 强制重置为 WANDERING。
	//本工程 Mob.act() 已无"状态切换后再处理一次"的回环，Wandering.noticeEnemy() 返回 true 且
	//不消耗时间，正常靠下一次处理进入 HUNTING 补 spend()；若每回合都被重置回 WANDERING，
	//HUNTING 永远接管不了 → act() 恒 true 且 time 不推进 → actor 自旋 → 引擎空转 → 游戏卡死。
	@Override
	protected boolean act() {
		if (seeking) {
			if (queen == null || !queen.isAlive()) {
				//女王死亡（或引用丢失）后，才恢复正常 Mob AI
				seeking = false;
			} else if (state == WANDERING) {
				//仅在游荡态设定"朝女王靠近"的游走目标；HUNTING 交给常规战斗 AI（不覆盖状态/目标）
				target = queen.pos;
			}
		}
		return super.act();
	}

	//=========== 序列化（后加字段用 contains 兜底，避免旧存档读档崩溃，见 BUG 078） ===========
	private static final String QUEEN_ATK_BONUS = "queen_atk_bonus";
	private static final String SEEKING = "seeking";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( QUEEN_ATK_BONUS, queenAtkBonus );
		bundle.put( SEEKING, seeking );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		queenAtkBonus = bundle.contains( QUEEN_ATK_BONUS ) ? bundle.getInt( QUEEN_ATK_BONUS ) : 0;
		seeking = bundle.contains( SEEKING ) && bundle.getBoolean( SEEKING );
	}
}
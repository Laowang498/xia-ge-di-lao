package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.watabou.utils.Bundle;

/**
 * 暗星挑战·召唤物遗产（玩家口径 2026-11-03）：
 * 玩家召唤物死亡时，场上其余玩家召唤物各获得 ——
 *   · 最大生命 +(死者最大生命的 10%)（烙印进 HT/HP，Detach 时如数回退）
 *   · 最大攻击 +1（走 MobAffixBuff ATTACK 区间最大端：最小端 +0 / 最大端 +1，面板与结算同源）
 * 持续到「战斗结束后 6 回合」：周围无敌方（可视/相邻）时开始 6 回合倒数，期间再遇敌重置为战斗态。
 *
 * 生命烙印在 addStack 时即时写进 target.HT/HP 并累计在本 buff 字段里；
 * 读档时 buff 与怪物属性一起原样恢复，不会重复烙印（无 attach 钩子）。
 */
public class SummonLegacyBuff extends Buff {

	{
		announced = false;
		type = buffType.POSITIVE;
	}

	/** 累计已烙印的最大生命加成（Detach 时如数回退）。 */
	private int hpBonus = 0;
	/** 累计攻击最大端加成层数（每层 +1）。 */
	private int atkBonus = 0;
	/** 脱战倒数剩余回合；-1 = 战斗中。 */
	private int calmLeft = -1;

	/** 追加一层遗产（死者最大生命 → 10% 生命烙印 + 攻击最大端 +1）。 */
	public void addStack( int deadMaxHP ){
		int hp = Math.max( 1, Math.round( deadMaxHP * 0.10f ) );
		hpBonus += hp;
		atkBonus += 1;
		if (target != null){
			target.HT += hp;
			target.HP += hp;
			Buff.affect( target, MobAffixBuff.class ).addAttackMax( 1 );
		}
		calmLeft = -1;   //新遗产到手，回到战斗态
	}

	/** 玩家召唤物死亡 → 其余玩家召唤物各叠一层遗产（SummonRingFuncs.isSummon 为玩家战斗型召唤物统一口径）。 */
	public static void applyToOthers( Mob deadSummon ){
		if (deadSummon == null || Dungeon.level == null) return;
		int deadMax = deadSummon.HT;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m == null || m == deadSummon || !m.isAlive()) continue;
			if (!SummonRingFuncs.isSummon( m )) continue;
			SummonLegacyBuff b = m.buff( SummonLegacyBuff.class );
			if (b == null) b = Buff.affect( m, SummonLegacyBuff.class );
			b.addStack( deadMax );
		}
	}

	@Override
	public boolean act() {
		if (enemiesNearby()){
			calmLeft = -1;   //战斗中
		} else {
			if (calmLeft < 0) calmLeft = 6;   //战斗刚结束：开始 6 回合倒数
			else calmLeft--;
			if (calmLeft <= 0){
				detach();
				return true;
			}
		}
		spend( TICK );
		return true;
	}

	/** 周围是否存在战斗中的敌方单位（相邻或处于持有者视野内）。 */
	private boolean enemiesNearby(){
		if (target == null || Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp( m, Char.Property.BUILDING )) continue;
			if (Dungeon.level.adjacent( target.pos, m.pos )) return true;
			if (target.fieldOfView != null && target.fieldOfView[m.pos]) return true;
		}
		return false;
	}

	@Override
	public void detach() {
		//回退烙印：生命上限/当前血与攻击最大端
		if (target != null){
			target.HT = Math.max( 1, target.HT - hpBonus );
			target.HP = Math.min( target.HP, target.HT );
			if (atkBonus > 0){
				Buff.affect( target, MobAffixBuff.class ).addAttackMax( -atkBonus );
			}
		}
		super.detach();
	}

	private static final String HP_BONUS = "hp_bonus";
	private static final String ATK_BONUS = "atk_bonus";
	private static final String CALM_LEFT = "calm_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HP_BONUS, hpBonus );
		bundle.put( ATK_BONUS, atkBonus );
		bundle.put( CALM_LEFT, calmLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hpBonus = bundle.getInt( HP_BONUS );
		atkBonus = bundle.getInt( ATK_BONUS );
		calmLeft = bundle.getInt( CALM_LEFT );
	}
}

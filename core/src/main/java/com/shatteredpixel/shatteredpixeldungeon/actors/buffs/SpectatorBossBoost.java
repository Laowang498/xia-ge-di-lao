package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffix;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Bundle;

/**
 * 首领强化陷阱的本层 BOSS 增幅记账（玩家口径 2026-11-01）。
 *
 * 每踩一次：BOSS 最大生命 +5；累计额外生命每满 10 点，最大攻击 +1。
 * 生命直接加在 HT/HP 上；攻击走引擎现成的「怪物词条」ATTACK 区间，
 * 这样怪物信息面板和实际伤害都认这笔加成。
 *
 * 挂成 buff 只为把「已经加了多少生命」存进档 —— 切层回来还能接着累加。
 */
public class SpectatorBossBoost extends Buff {

	public static final int HP_PER_STEP = 5;
	public static final int HP_PER_ATK = 10;

	public int hpBonus = 0;
	private int appliedAtk = 0;

	{
		type = buffType.POSITIVE;
	}

	/** 踩一次陷阱。调用方负责挑出本层真正的 BOSS。 */
	public static void step( Mob boss ) {
		SpectatorBossBoost b = Buff.affect( boss, SpectatorBossBoost.class );
		b.hpBonus += HP_PER_STEP;
		boss.HT += HP_PER_STEP;
		boss.HP += HP_PER_STEP;

		int wantAtk = b.hpBonus / HP_PER_ATK;
		if (wantAtk > b.appliedAtk) {
			b.appliedAtk = wantAtk;
			applyAtkBonus( boss, wantAtk );
		}
	}

	/** 合并进已有的 MobAffixBuff（别把 BOSS 原有的词条覆盖掉），只改 ATTACK 的区间上限。 */
	private static void applyAtkBonus( Mob boss, int wantAtk ) {
		MobAffixBuff old = boss.buff( MobAffixBuff.class );
		int[] ids;
		int[] v1;
		int[] v2;
		if (old == null) {
			ids = new int[0]; v1 = new int[0]; v2 = new int[0];
		} else {
			int[] oldIds = old.ids();
			ids = oldIds.clone();
			v1 = new int[oldIds.length];
			v2 = new int[oldIds.length];
			for (int i = 0; i < oldIds.length; i++) {
				v1[i] = old.value1( MobAffix.byId( oldIds[i] ) );
				v2[i] = old.value2( MobAffix.byId( oldIds[i] ) );
			}
		}

		int atkId = MobAffix.ATTACK.id();
		int at = -1;
		for (int i = 0; i < ids.length; i++) if (ids[i] == atkId) { at = i; break; }
		if (at < 0) {
			int n = ids.length + 1;
			int[] nIds = java.util.Arrays.copyOf( ids, n );
			int[] nv1 = java.util.Arrays.copyOf( v1, n );
			int[] nv2 = java.util.Arrays.copyOf( v2, n );
			nIds[n - 1] = atkId;
			nv1[n - 1] = 0;
			nv2[n - 1] = wantAtk;
			ids = nIds; v1 = nv1; v2 = nv2;
		} else {
			v1[at] = Math.min( v1[at], 0 );
			v2[at] = Math.max( v2[at], wantAtk );
		}

		MobAffixBuff b = Buff.affect( boss, MobAffixBuff.class );
		b.set( ids, v1, v2, old == null ? 1f : old.scale() );
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	private static final String HP_BONUS = "hp_bonus";
	private static final String APPLIED_ATK = "applied_atk";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HP_BONUS, hpBonus );
		bundle.put( APPLIED_ATK, appliedAtk );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hpBonus = bundle.getInt( HP_BONUS );
		appliedAtk = bundle.getInt( APPLIED_ATK );
	}
}

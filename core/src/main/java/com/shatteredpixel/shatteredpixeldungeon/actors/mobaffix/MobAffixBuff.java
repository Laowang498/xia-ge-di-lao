/*
 * 怪物词条承载 Buff：挂在普通/稀有怪物身上，记录其随机到的 2~6 条词条 id
 * 与已按楼层缩放后的实际生效值（双值词条记录两个值），以及部分词条的运行时状态。
 * 不显示图标（沿用 Buff 默认 icon() = NONE），仅在怪物「查看描述」与灵视面板中呈现。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class MobAffixBuff extends Buff {

	private int[] ids = new int[0];
	private int[] vals1 = new int[0];
	private int[] vals2 = new int[0];
	private float scale = 1f;

	//水晶限伤：本回合已承受的伤害累计（每次 Buff 行动即"该单位回合"开始时清零）
	private int crystalUsed = 0;
	//盾牌增幅：是否已发放（防止重复放大护盾）
	private boolean shieldBoosted = false;

	{
		type = buffType.NEUTRAL;
	}

	public void set(int[] ids, int[] vals1, int[] vals2, float scale){
		this.ids = ids != null ? ids : new int[0];
		this.vals1 = vals1 != null ? vals1 : new int[0];
		this.vals2 = vals2 != null ? vals2 : new int[0];
		this.scale = scale;
	}

	public int[] ids(){ return ids; }

	public float scale(){ return scale; }

	public boolean has(MobAffix a){
		if (a == null) return false;
		for (int id : ids){
			if (id == a.id()) return true;
		}
		return false;
	}

	private int indexOf(MobAffix a){
		if (a == null) return -1;
		for (int i = 0; i < ids.length; i++){
			if (ids[i] == a.id()) return i;
		}
		return -1;
	}

	/** 该词条的生效值（单值词条即 v1；双值词条的区间下限端）。无该词条返回 0。 */
	public int value1(MobAffix a){
		int i = indexOf(a);
		return i < 0 || i >= vals1.length ? 0 : vals1[i];
	}

	/** 该词条的生效值（双值词条的区间上限端）。 */
	public int value2(MobAffix a){
		int i = indexOf(a);
		return i < 0 || i >= vals2.length ? 0 : vals2[i];
	}

	/**
	 * 追加/回退"攻击力增幅"最大端（最小端保持不变）：已有 ATTACK 词条则只改其上限，否则追加一条 ATTACK（下限 0）。
	 * delta>0 增加最大端，delta<0 回退（下限 0 钳制）；无 ATTACK 词条时负值忽略。
	 * 2026-11-03 为挑战系统新增（可叠加版本：set() 是整表覆盖，
	 * 与词条挑战共存时会清掉怪物原有词条，这里改为只动 ATTACK 端）。
	 */
	public void addAttackMax( int delta ){
		if (delta == 0) return;
		int i = indexOf( MobAffix.ATTACK );
		if (i < 0){
			if (delta < 0) return;
			int[] nIds = new int[ids.length + 1];
			int[] nV1 = new int[ids.length + 1];
			int[] nV2 = new int[ids.length + 1];
			for (int k = 0; k < ids.length; k++){
				nIds[k] = ids[k];
				nV1[k] = k < vals1.length ? vals1[k] : 0;
				nV2[k] = k < vals2.length ? vals2[k] : 0;
			}
			nIds[ids.length] = MobAffix.ATTACK.id();
			nV1[ids.length] = 0;
			nV2[ids.length] = delta;
			set( nIds, nV1, nV2, scale );
		} else {
			if (i >= vals2.length){
				int[] nV2 = new int[i + 1];
				for (int k = 0; k < vals2.length; k++) nV2[k] = vals2[k];
				vals2 = nV2;
			}
			vals2[i] = Math.max( 0, vals2[i] + delta );
		}
	}

	public int crystalUsed(){ return crystalUsed; }

	public void addCrystalUsed(int dmg){
		if (dmg > 0) crystalUsed += dmg;
	}

	public boolean shieldBoosted(){ return shieldBoosted; }

	public void markShieldBoosted(){ shieldBoosted = true; }

	/** 每次"该单位回合"开始时清零水晶限伤的回合累计。 */
	@Override
	public boolean act(){
		crystalUsed = 0;
		spend(TICK);
		return true;
	}

	private static final String IDS = "m_affix_ids";
	private static final String V1 = "m_affix_v1";
	private static final String V2 = "m_affix_v2";
	private static final String SCALE = "m_affix_scale";
	private static final String CRYSTAL = "m_affix_crystal";
	private static final String SHIELD = "m_affix_shield";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(IDS, ids);
		bundle.put(V1, vals1);
		bundle.put(V2, vals2);
		bundle.put(SCALE, scale);
		bundle.put(CRYSTAL, crystalUsed);
		bundle.put(SHIELD, shieldBoosted);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		ids = bundle.contains(IDS) ? bundle.getIntArray(IDS) : new int[0];
		vals1 = bundle.contains(V1) ? bundle.getIntArray(V1) : new int[0];
		vals2 = bundle.contains(V2) ? bundle.getIntArray(V2) : new int[0];
		scale = bundle.contains(SCALE) ? bundle.getFloat(SCALE) : 1f;
		crystalUsed = bundle.contains(CRYSTAL) ? bundle.getInt(CRYSTAL) : 0;
		shieldBoosted = bundle.contains(SHIELD) && bundle.getBoolean(SHIELD);
	}
}

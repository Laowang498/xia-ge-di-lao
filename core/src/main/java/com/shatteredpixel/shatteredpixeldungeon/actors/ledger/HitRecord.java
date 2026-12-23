/*
 * 伤害统计（2026-11-21，参考 Warped Pixel Dungeon 的 DamageLog/HitRecord）
 * 单条记录只保留展示所需的快照，不持有 Char / Buff 等运行时对象，避免读档残留。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.ledger;

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public final class HitRecord implements Bundlable {

	public static final int BLOW = 0;    // 武器攻击（近战/投掷/弓/法杖 zap 等统一攻击入口）
	public static final int DIRECT = 1;  // 非攻击入口的直接伤害
	public static final int DOT = 2;     // 持续伤害（毒/燃烧/流血等）

	public static final int HIT = 0;
	public static final int MISS = 1;

	public boolean dealt;          // true=造成，false=承受
	public int kind = BLOW;
	public int outcome = HIT;
	public boolean crit;
	public boolean kill;
	public boolean rolled;         // 是否经过 Char.hit 掷点（用于命中率）
	public int serial;
	public int turn;
	public int depth;

	/** 造成：目标名；承受：来源名（攻击者或持续伤害来源）。 */
	public String name = "";
	/** 与飘字图标同一命名空间（FloatingText 索引），-1 表示无。 */
	public int icon = -1;
	/** DOT 合并用的来源类名。 */
	public String srcClass = null;

	/** 实际展示的伤害（生命损失 + 护盾损失）。 */
	public int amount;
	public int hpBefore;
	public int hpAfter;
	public int hpMax;
	public int shieldBefore;
	public int shieldAfter;
	/** 护甲/其它减免在落地前削掉的量（承受视图的“格挡”口径）。 */
	public int armorCut;

	/** Optional since 1.2.6: absent on legacy hits, never reconstructed from current stats. */
	public HitTrace trace;
	public int ticks = 1;
	public String portrait;
	public int[] crop;

	@Override
	public void storeInBundle( Bundle bundle ){
		bundle.put( "dealt", dealt );
		bundle.put( "kind", kind );
		bundle.put( "outcome", outcome );
		bundle.put( "crit", crit );
		bundle.put( "kill", kill );
		bundle.put( "rolled", rolled );
		bundle.put( "serial", serial );
		bundle.put( "turn", turn );
		bundle.put( "depth", depth );
		bundle.put( "name", name );
		bundle.put( "icon", icon );
		bundle.put( "amount", amount );
		bundle.put( "hpB", hpBefore );
		bundle.put( "hpA", hpAfter );
		bundle.put( "hpM", hpMax );
		bundle.put( "shB", shieldBefore );
		bundle.put( "shA", shieldAfter );
		bundle.put( "armor", armorCut );
		if (trace != null) {
			Bundle b = new Bundle();
			trace.store(b);
			bundle.put("trace1", b);
		}
		if (ticks > 1) bundle.put("ticks", ticks);
		if (portrait != null && crop != null) {
			bundle.put("portrait", portrait);
			bundle.put("crop", crop);
		}
		if (srcClass != null){
			bundle.put( "srcClass", srcClass );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		dealt = bundle.getBoolean( "dealt" );
		kind = bundle.getInt( "kind" );
		outcome = bundle.getInt( "outcome" );
		crit = bundle.getBoolean( "crit" );
		kill = bundle.getBoolean( "kill" );
		rolled = bundle.getBoolean( "rolled" );
		serial = bundle.getInt( "serial" );
		turn = bundle.getInt( "turn" );
		depth = bundle.getInt( "depth" );
		name = bundle.getString( "name" );
		icon = bundle.getInt( "icon" );
		amount = bundle.getInt( "amount" );
		hpBefore = bundle.getInt( "hpB" );
		hpAfter = bundle.getInt( "hpA" );
		hpMax = bundle.getInt( "hpM" );
		shieldBefore = bundle.getInt( "shB" );
		shieldAfter = bundle.getInt( "shA" );
		armorCut = bundle.getInt( "armor" );
		ticks = Math.max(1, bundle.getInt("ticks"));
		trace = bundle.contains("trace1") ? HitTrace.restore(bundle.getBundle("trace1")) : null;
		portrait = bundle.contains("portrait") ? bundle.getString("portrait") : null;
		crop = bundle.contains("crop") ? bundle.getIntArray("crop") : null;
		srcClass = bundle.contains( "srcClass" ) ? bundle.getString( "srcClass" ) : null;
	}
}

/*
 * 拟态怪：化身物品的纯数据载荷。
 * 随宿主物品一起序列化，读档不依赖对象身份（避免“读档后找不到拟态怪”的经典坑）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mimic;

import com.watabou.utils.Bundle;

public class MimicPayload {

	/** 生成层（决定拟态怪属性）。 */
	public int depth = 1;

	/** 是否已显型：防止重复触发（鉴定/卸下/使用多路径同时命中只生效一次）。 */
	public boolean revealed = false;

	private static final String DEPTH    = "mimic_depth";
	private static final String REVEALED = "mimic_revealed";

	public MimicPayload() {
	}

	public MimicPayload(int depth) {
		this.depth = depth;
	}

	public void storeInBundle(Bundle bundle) {
		bundle.put(DEPTH, depth);
		bundle.put(REVEALED, revealed);
	}

	/** 无载荷数据时返回 null。 */
	public static MimicPayload restoreFromBundle(Bundle bundle) {
		if (bundle == null || !bundle.contains(DEPTH)) {
			return null;
		}
		MimicPayload p = new MimicPayload();
		p.depth = bundle.getInt(DEPTH);
		p.revealed = bundle.getBoolean(REVEALED);
		return p;
	}
}

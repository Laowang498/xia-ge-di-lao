/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【挺住】专属天赋【忍耐增幅】的永久最大生命提升追踪。
 * 每次使用挺住永久增加最大生命，读档后保留。
 * 同一层（depth + branch）最多提升 CAP_PER_FLOOR 点；上下楼回到同一层不重置额度，
 * 防止反复上下楼反复刷最大生命。按层记账随存档持久化。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

import java.util.HashMap;

public class SmMaxLifeTracker extends Buff {

	/** 同一层最多可提升的最大生命点数（上下楼不重置）。2026-10-26 用户口径：每层至多 25 点。 */
	public static final int CAP_PER_FLOOR = 25;

	{
		type = buffType.POSITIVE;
		//永久最大生命与按层额度都是整局成长：进宝库（Hero.live()）/安卡复活不能清，
		//否则累计的生命上限会永久丢失，且本层额度会被重置成可刷。
		revivePersists = true;
	}

	private int left;

	/** 按层记账：键 = depth + 1000*branch，值 = 该层已提升的点数。必须持久化，防上下楼刷新额度。 */
	private final HashMap<Integer,Integer> floorGain = new HashMap<>();

	public int boost(){
		return left;
	}

	/** 当前层已提升的点数。 */
	public int floorGain(){
		return floorGain.containsKey( floorKey() ) ? floorGain.get( floorKey() ) : 0;
	}

	/** 当前层还能提升的点数（0 = 已达本层上限）。 */
	public int floorRemaining(){
		return Math.max( 0, CAP_PER_FLOOR - floorGain() );
	}

	/**
	 * 尝试提升最大生命：受本层剩余额度限制。
	 * @return 实际提升的点数（0 = 本层已达上限，未提升）
	 */
	public int add( int amt ){
		int grant = Math.min( amt, floorRemaining() );
		if (grant <= 0){
			return 0;
		}
		floorGain.put( floorKey(), floorGain() + grant );
		left += grant;
		return grant;
	}

	/** 无尽循环（2026-11-16）：清空按层额度，新循环同层号可重新提升；永久最大生命 left 保留。 */
	public void onEndlessLoop(){
		floorGain.clear();
	}

	private static int floorKey(){
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.4f, 0.9f, 0.4f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(left);
	}

	@Override
	public String toString() {
		return "忍耐增幅";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "你的最大生命因【挺住】的锤炼而永久提升了 " + left + " 点。"
				+ "（本层已提升 " + floorGain() + "/" + CAP_PER_FLOOR + " 点）";
	}

	private static final String LEFT = "left";
	private static final String FLOOR_KEYS = "floor_keys";
	private static final String FLOOR_VALUES = "floor_values";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		int[] keys = new int[floorGain.size()];
		int[] vals = new int[floorGain.size()];
		int i = 0;
		for (HashMap.Entry<Integer,Integer> e : floorGain.entrySet()){
			keys[i] = e.getKey();
			vals[i] = e.getValue();
			i++;
		}
		bundle.put(FLOOR_KEYS, keys);
		bundle.put(FLOOR_VALUES, vals);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
		floorGain.clear();
		//旧档没有按层记账：从本版本起按层限额，历史累计值原样保留
		if (bundle.contains(FLOOR_KEYS) && bundle.contains(FLOOR_VALUES)){
			int[] keys = bundle.getIntArray(FLOOR_KEYS);
			int[] vals = bundle.getIntArray(FLOOR_VALUES);
			for (int i = 0; i < keys.length && i < vals.length; i++){
				floorGain.put(keys[i], vals[i]);
			}
		}
	}
}

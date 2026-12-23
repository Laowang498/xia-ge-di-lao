/*
 * 冰爆药水的 1 回合冰霜场（2026-11-23，家园第四期）。
 *
 * 只做「冰面视觉覆盖层」：破裂当回合刷新 FrostFieldIceOverlay，下一回合自动清空；
 * 不施加额外 debuff（冻伤由冰爆药水本体结算），不改变地块，不生成 Freezing 毒雾场。
 * 让位规则与 IceArmorField 一致：英雄身上有形态冰场（FrostField）时由其接管覆盖层。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay;

import java.util.ArrayList;

public class IceBlastField extends Buff {

	public int[] cells = new int[0];

	private int fieldDepth = Dungeon.depth;
	private boolean refreshed = false;

	{
		type = buffType.POSITIVE;
	}

	public static IceBlastField show( Char target, ArrayList<Integer> cells ){
		IceBlastField f = Buff.affect( target, IceBlastField.class );
		f.cells = new int[cells.size()];
		for (int i = 0; i < f.cells.length; i++){
			f.cells[i] = cells.get( i );
		}
		f.fieldDepth = Dungeon.depth;
		f.refreshed = false;
		return f;
	}

	@Override
	public boolean act(){
		if (target == null || cells.length == 0 || fieldDepth != Dungeon.depth){
			detach();
			return true;
		}
		if (!refreshed){
			//破裂当回合：显示冰面
			refreshed = true;
			refreshOverlay();
			spend( TICK );
			return true;
		}
		//显示 1 回合后收起
		detach();
		return true;
	}

	private void refreshOverlay(){
		if (Dungeon.level == null){
			return;
		}
		if (target.buff( MobFormSkillFuncs.FrostField.class ) != null){
			return;   //形态冰场占用覆盖层，让位
		}
		ArrayList<Integer> list = new ArrayList<>();
		for (int c : cells){
			if (c >= 0 && c < Dungeon.level.length()){
				list.add( c );
			}
		}
		if (!list.isEmpty()){
			FrostFieldIceOverlay.refresh( list );
		}
	}

	@Override
	public void detach(){
		releaseOverlay();
		super.detach();
	}

	private void releaseOverlay(){
		if (Dungeon.level == null || target == null){
			return;
		}
		//还有其它冰场在生效：把覆盖层还给它们，避免误清
		IceArmorField armorField = target.buff( IceArmorField.class );
		if (armorField != null && armorField.cells != null && armorField.cells.length > 0){
			ArrayList<Integer> list = new ArrayList<>();
			for (int c : armorField.cells){
				if (c >= 0 && c < Dungeon.level.length()){
					list.add( c );
				}
			}
			if (!list.isEmpty()){
				FrostFieldIceOverlay.refresh( list );
				return;
			}
		}
		MobFormSkillFuncs.FrostField ff = target.buff( MobFormSkillFuncs.FrostField.class );
		if (ff != null && Dungeon.depth < 20){
			ArrayList<Integer> list = new ArrayList<>();
			if (ff.cells != null && ff.cells.length > 0){
				for (int c : ff.cells){
					if (c >= 0 && c < Dungeon.level.length()){
						list.add( c );
					}
				}
			}
			if (!list.isEmpty()){
				FrostFieldIceOverlay.refresh( list );
				return;
			}
		}
		FrostFieldIceOverlay.clear();
	}
}

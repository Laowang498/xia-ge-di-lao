/*
 * 家园/掠夺/矿洞通用 Y-sort 渲染层。
 *
 * 按实体底边世界 Y 坐标稳定升序排列成员：
 *  - 地面陷阱使用 Float.NEGATIVE_INFINITY，始终画在建筑与单位下方；
 *  - 建筑使用占格底边 worldY + worldH；
 *  - 单位使用脚底/位置 y。
 * 每帧先做一遍 O(n) 有序检查，顺序未变化时不分配、不重排。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;

import java.util.ArrayList;
import java.util.IdentityHashMap;

public class HomeYSortGroup extends Group {

	public interface Key {
		float y();
	}

	private final IdentityHashMap<Gizmo, Key> keys = new IdentityHashMap<>();
	private final ArrayList<Gizmo> live = new ArrayList<>();

	public synchronized Gizmo add( Gizmo g, Key key ){
		if (g != null && key != null) keys.put( g, key );
		return super.add( g );
	}

	public static Gizmo addSorted( Group group, Gizmo g, Key key ){
		if (group instanceof HomeYSortGroup){
			return ((HomeYSortGroup) group).add( g, key );
		}
		return group.add( g );
	}

	public static void sortIfNeeded( Group group ){
		if (group instanceof HomeYSortGroup){
			((HomeYSortGroup) group).sortNow();
		}
	}

	@Override
	public synchronized Gizmo erase( Gizmo g ){
		keys.remove( g );
		return super.erase( g );
	}

	@Override
	public synchronized Gizmo remove( Gizmo g ){
		keys.remove( g );
		return super.remove( g );
	}

	@Override
	public synchronized void clear(){
		keys.clear();
		super.clear();
	}

	@Override
	public synchronized void destroy(){
		keys.clear();
		live.clear();
		super.destroy();
	}

	private float keyOf( Gizmo g ){
		Key k = keys.get( g );
		if (k != null) return k.y();
		return g instanceof Visual ? ((Visual) g).y : 0f;
	}

	public synchronized void sortNow(){
		if (members == null) return;
		int n = members.size();
		if (n <= 1) return;

		boolean needSort = false;
		boolean hasHole = false;
		float prev = Float.NEGATIVE_INFINITY;
		for (int i = 0; i < n; i++){
			Gizmo g = members.get( i );
			if (g == null){
				hasHole = true;
				continue;
			}
			float k = keyOf( g );
			if (k < prev) needSort = true;
			prev = k;
		}
		if (!needSort && !hasHole) return;

		live.clear();
		for (int i = 0; i < n; i++){
			Gizmo g = members.get( i );
			if (g != null) live.add( g );
		}
		live.sort( (a, b) -> Float.compare( keyOf( a ), keyOf( b ) ) );
		members.clear();
		members.addAll( live );
		length = live.size();
	}
}

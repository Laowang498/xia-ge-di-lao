/*
 * 家园系统：统一单位操作控制器（2026-11-24 单位操作系统重构）。
 *
 * 家园场景中所有单位指令（选中、取消、框选、移动、打断）的唯一入口：
 * - 维护单位注册表与选中集合，跨端一致（电脑/手机同一套语义）；
 * - 框选按单位脚下中心点闭区间命中判定；
 * - issueMove 对全部选中单位分发移动指令并触发行为打断，
 *   多单位共同目标点加 ±6px 散布，避免到达后完全重叠；
 * - 控制器不依赖场景内部类，通过 HomeUnit 接口调度单位。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeUnitOps {

	/** 移动指令回调：场景层用来渲染目标标记等反馈。 */
	public interface MoveListener {
		void onMoveIssued( float wx, float wy, int count );
	}

	private final List<HomeUnit> units = new ArrayList<>();
	private final List<HomeUnit> selected = new ArrayList<>();
	private MoveListener moveListener;

	public void setMoveListener( MoveListener listener ){
		this.moveListener = listener;
	}

	/** 注册单位（进入家园或训练完成时调用）。 */
	public void register( HomeUnit u ){
		if (!units.contains( u )) units.add( u );
	}

	/** 注销单位（阵亡回收、场景重建时调用），同时移出选中集合。 */
	public void unregister( HomeUnit u ){
		units.remove( u );
		if (selected.remove( u )) u.onDeselected();
	}

	public boolean isSelected( HomeUnit u ){
		return selected.contains( u );
	}

	public int selectionCount(){
		return selected.size();
	}

	/** 当前选中集合（只读）。 */
	public List<HomeUnit> selectedUnits(){
		return Collections.unmodifiableList( selected );
	}

	/**
	 * 跨端统一的选中/取消语义：
	 * 点未选中单位 → 单选替换；点已选中单位 → 仅取消该单位（多选时不影响其他单位）。
	 */
	public void toggleSelect( HomeUnit u ){
		if (selected.contains( u )){
			selected.remove( u );
			u.onDeselected();
		} else {
			clearSelection();
			selected.add( u );
			u.onSelected();
		}
	}

	/** 取消全部选中。 */
	public void clearSelection(){
		for (HomeUnit u : new ArrayList<>( selected )){
			u.onDeselected();
		}
		selected.clear();
	}

	/**
	 * 清空注册表与选中集合（场景重建士兵时调用），
	 * 避免已销毁的旧单位残留在框选命中列表里。
	 */
	public void clear(){
		clearSelection();
		units.clear();
	}

	/**
	 * 框选：世界坐标闭区间，单位脚下中心点落框即选中。
	 * 空框（无命中）清空选中，符合 RTS 惯例。返回本次选中数量。
	 */
	public int boxSelect( float x0, float y0, float x1, float y1 ){
		clearSelection();
		float left = Math.min( x0, x1 ), right = Math.max( x0, x1 );
		float top = Math.min( y0, y1 ), bottom = Math.max( y0, y1 );
		for (HomeUnit u : units){
			if (!u.selectable()) continue;
			float cx = u.centerX(), cy = u.centerY();
			if (cx >= left && cx <= right && cy >= top && cy <= bottom){
				selected.add( u );
				u.onSelected();
			}
		}
		return selected.size();
	}

	/** 对全部选中单位下达移动指令（触发行为打断 + 目标散布 + 标记回调）。 */
	public void issueMove( float wx, float wy ){
		if (selected.isEmpty()) return;
		int count = selected.size();
		for (HomeUnit u : new ArrayList<>( selected )){
			u.commandMove(
					wx + (Random.Float() * 12f - 6f),
					wy + (Random.Float() * 12f - 6f) );
		}
		if (moveListener != null) moveListener.onMoveIssued( wx, wy, count );
	}
}

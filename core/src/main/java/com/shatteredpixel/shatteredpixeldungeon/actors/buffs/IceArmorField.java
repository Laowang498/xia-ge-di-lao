/*
 * 寒冰护甲·破碎冰场（2026-11-03）
 *
 * 寒冰护甲耐久破碎时以破碎位置为中心创造的 3×3 固定格冰场，持续 5 回合：
 *  - 每回合对范围内敌人施加冻伤（Chill，3 回合，同形态冰场口径）+ 雪花粒子；
 *  - 冰场格同时参与「水流护甲进阶 / 寒冰护甲掉落激活」判定（见 IceArmorFuncs.onIceFieldTick）；
 *  - 冰水视觉沿用 FrostFieldIceOverlay（单例）：英雄身上有形态冰场（FrostField）时让位，
 *    自己到期/换层时若有形态冰场则把覆盖层还给对方；
 *  - 换层即消散（固定格集合跨层无意义，避免把旧层格集合套到新地图）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class IceArmorField extends Buff {

	/** 冰场持续回合。 */
	public static final int FIELD_TURNS = 5;
	/** 冰场施加的冻伤回合数（同形态冰场口径）。 */
	private static final float FIELD_CHILL_TURNS = 3f;

	/** 固定冰场格（破碎位置周围 1 格 = 3×3）。 */
	public int[] cells = new int[0];
	/** 剩余回合。 */
	public int left = FIELD_TURNS;
	/** 冰水覆盖层所属层数（换层时清空旧层覆盖）。 */
	private int fieldDepth = Dungeon.depth;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive() || left <= 0 || cells == null || cells.length == 0){
			detach();
			return true;
		}
		if (fieldDepth != Dungeon.depth){
			//离开关卡：冰场消散并清空上一层的冰水覆盖，避免旧格集合套到新地图
			releaseOverlay();
			detach();
			return true;
		}
		left--;

		tickField();

		if (left <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	/** 本回合冰场结算：敌人冻伤 + 粒子 + 冰水覆盖（让位规则见类注释）。 */
	private void tickField(){
		if (Dungeon.level == null){
			return;
		}
		ArrayList<Integer> list = new ArrayList<>();
		for (int c : cells){
			list.add( c );
		}

		//覆盖层：英雄身上没有形态冰场时由本冰场接管；有则让位（FrostField 单例覆盖层）
		if (target.buff( MobFormSkillFuncs.FrostField.class ) == null && Dungeon.depth < 20){
			FrostFieldIceOverlay.refresh( list );
		}

		//雪花粒子（投递渲染线程，同 FrostField 口径）
		burstFieldParticles( list );

		//寒冰护甲系冰场结算：水流护甲进阶 / 掉落寒冰护甲激活 100 回合（2026-11-03）
		com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmorFuncs.onIceFieldTick( list );

		for (int cell : list){
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			Char ch = Actor.findChar( cell );
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			Buff.prolong( ch, Chill.class, FIELD_CHILL_TURNS );
		}
	}

	@Override
	public void detach() {
		releaseOverlay();
		super.detach();
	}

	/** 释放冰水覆盖层：有形态冰场时把覆盖层还给对方，否则清空。 */
	private void releaseOverlay(){
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (Dungeon.level != null && hero != null){
			MobFormSkillFuncs.FrostField ff = hero.buff( MobFormSkillFuncs.FrostField.class );
			if (ff != null && Dungeon.depth < 20){
				//把覆盖层还给仍在生效的形态冰场
				ArrayList<Integer> ffCells = new ArrayList<>();
				if (ff.cells != null && ff.cells.length > 0){
					for (int c : ff.cells){
						ffCells.add( c );
					}
				} else if (hero.isAlive()){
					int p = hero.pos;
					for (int dy = -1; dy <= 1; dy++){
						for (int dx = -1; dx <= 1; dx++){
							int c = p + dy * Dungeon.level.width() + dx;
							ffCells.add( c );
						}
					}
				}
				FrostFieldIceOverlay.refresh( ffCells );
				return;
			}
		}
		FrostFieldIceOverlay.clear();
	}

	/**
	 * 冰冻地带表现：在给定格上补一小簇雪花粒子（纯表现、不占格、不参与结算）。
	 * 必须投递到渲染线程（同 FrostField.burstFieldParticles 口径）。
	 */
	private static void burstFieldParticles( final ArrayList<Integer> cells ){
		final int[] snap = new int[cells.size()];
		for (int i = 0; i < cells.size(); i++){
			snap[i] = cells.get( i );
		}
		Game.runOnRenderThread( new Callback(){
			@Override
			public void call(){
				if (Dungeon.level == null){
					return;
				}
				for (int c : snap){
					if (c < 0 || c >= Dungeon.level.length()){
						continue;
					}
					CellEmitter.get( c ).burst(
							com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle.FACTORY, 3 );
				}
			}
		} );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", left );
	}

	private static final String CELLS = "cells";
	private static final String LEFT = "left";
	private static final String DEPTH = "field_depth";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CELLS, cells );
		bundle.put( LEFT, left );
		bundle.put( DEPTH, fieldDepth );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		cells = bundle.getIntArray( CELLS );
		left = bundle.getInt( LEFT );
		fieldDepth = bundle.contains( DEPTH ) ? bundle.getInt( DEPTH ) : Dungeon.depth;
	}
}

/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.keys;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournal;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public abstract class Key extends Item {

	public static final float TIME_TO_UNLOCK = 1f;
	
	{
		stackable = true;
		unique = true;
	}

	//TODO currently keys can only appear on branch = 0, add branch support here if that changes
	public int depth;
	
	/**
	 * 入册幂等标记（不入档）：同一把钥匙实例只允许进钥匙栏一次。
	 * 【2026-10-26 最终之地「捡钥匙瞬间获得几千万把」】
	 * 旧档的 KeyReplacementTracker 数组只有 26 长度，27 层拾取钥匙时 doPickUp 末尾的
	 * processExcessKeys() 会数组越界抛异常 ⇒ 本方法后半段中断，外部 Hero.actPickUp 拿不到返回值、
	 * 也就不执行 heap.pickUp()，钥匙仍留在地上；玩家每再捡一次同一实例，
	 * Notes.add 就把「这把钥匙自己的数量」再加一遍 ⇒ 1、2、4……2^n 膨胀到几千万。
	 * 这里给实例本身打标，无论后续流程怎么失败，都只入册一次。
	 */
	private boolean journaled = false;
	
	@Override
	public boolean isSimilar( Item item ) {
		return super.isSimilar(item) && ((Key)item).depth == depth;
	}

	/**
	 * 入册到钥匙栏（幂等）：同一把钥匙实例只允许进 Notes 一次。
	 * 供宠物代拾取等路径复用，避免钥匙被当成普通物品塞进背包。
	 */
	public void journal() {
		Catalog.setSeen(getClass());
		Statistics.itemTypesDiscovered.add(getClass());
		//只入册一次：见 journaled 字段注释（避免重复拾取同一实例时数量翻倍膨胀）
		if (!journaled){
			journaled = true;
			Notes.add(this);
		}
		GameScene.updateKeyDisplay();
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		GameScene.pickUpJournal(this, pos);
		WndJournal.last_index = 0;
		journal();
		Sample.INSTANCE.play( Assets.Sounds.ITEM );
		hero.spendAndNext( pickupDelay() );
		GameScene.updateKeyDisplay();

		if (hero.buff(SkeletonKey.KeyReplacementTracker.class) != null){
			hero.buff(SkeletonKey.KeyReplacementTracker.class).processExcessKeys();
		}

		return true;
	}

	private static final String DEPTH = "depth";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DEPTH, depth );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		depth = bundle.getInt( DEPTH );
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	@Override
	public boolean isIdentified() {
		return true;
	}

}
